package com.happypuppy.windandbroadside.sim

/**
 * Pure-Kotlin fixed-timestep Naval Engine governing all 3 combat scales:
 * Strategic Sea Chart <-> Top-Down Tactical Sailing & Broadsides <-> Cutaway Deck Boarding.
 */
class NavalEngine(
    initialSave: NavalSaveData = NavalSaveData(),
    seed: Long = 1805L,
) {
    companion object {
        const val FIXED_STEP = 1f / 60f
        const val MAX_DT = 0.05f
        const val MAX_SUBSTEPS = 4
    }

    var saveData: NavalSaveData = initialSave
        private set

    var phase: GamePhase = GamePhase.INTRO
        private set

    var prePausePhase: GamePhase = GamePhase.STRATEGIC_CHART
        private set

    var showOptionsShoppe: Boolean = false
    var showAboutModal: Boolean = false
    var showResetConfirm: Boolean = false

    var selectedCampaignId: Int = 1
    var customConfig: CustomSeaConfig = CustomSeaConfig()
    var timeScale: Float = 1.0f

    var strategicMap: StrategicMapState? = null
        private set

    var tacticalBattle: TacticalBattleState? = null
        private set

    var boardingState: BoardingState? = null
        private set

    var lastVictoryStars: Int = 0
        private set
    var lastOutcomeSummary: String = ""
        private set

    private var accumulator: Float = 0f
    private var rng = SplitMix64(seed)
    private val pendingEvents = mutableListOf<NavalEvent>()
    private val effectiveSettingsScratch = ShoppeSettings()

    val settings: ShoppeSettings get() = saveData.settings

    fun isEffectiveReducedMotion(systemReducedMotion: Boolean): Boolean =
        systemReducedMotion || saveData.settings.reducedMotion

    fun effectiveSettings(map: StrategicMapState? = strategicMap): ShoppeSettings {
        val s = saveData.settings
        val cfg = if (map?.campaign?.isCustom == true) map.campaign.customConfig else null
        if (cfg == null) return s
        effectiveSettingsScratch.musicEnabled = s.musicEnabled
        effectiveSettingsScratch.sfxEnabled = s.sfxEnabled
        effectiveSettingsScratch.ambienceEnabled = s.ambienceEnabled
        effectiveSettingsScratch.hapticsEnabled = s.hapticsEnabled
        effectiveSettingsScratch.ruleset = s.ruleset
        effectiveSettingsScratch.realisticWind = s.realisticWind
        effectiveSettingsScratch.supplyMode = cfg.supplyMode
        effectiveSettingsScratch.fogOfWar = cfg.fogOfWar
        effectiveSettingsScratch.cannonMode = s.cannonMode
        effectiveSettingsScratch.coastalBatteriesEnabled = cfg.coastalBatteries
        effectiveSettingsScratch.autoPauseOnEncounter = s.autoPauseOnEncounter
        effectiveSettingsScratch.reducedMotion = s.reducedMotion
        return effectiveSettingsScratch
    }

    fun drainEvents(out: MutableList<NavalEvent>) {
        out.clear()
        if (pendingEvents.isEmpty()) return
        for (i in pendingEvents.indices) {
            out.add(pendingEvents[i])
        }
        pendingEvents.clear()
    }

    fun drainEvents(): List<NavalEvent> {
        if (pendingEvents.isEmpty()) return emptyList()
        val copy = pendingEvents.toList()
        pendingEvents.clear()
        return copy
    }

    fun finishIntro() {
        if (phase == GamePhase.INTRO) {
            setPhase(GamePhase.READY)
        }
    }

    fun openCampaignSelect() {
        showOptionsShoppe = false
        showAboutModal = false
        showResetConfirm = false
        setPhase(GamePhase.CAMPAIGN_SELECT)
    }

    fun openCustomGenerator() {
        showOptionsShoppe = false
        showAboutModal = false
        showResetConfirm = false
        setPhase(GamePhase.CUSTOM_GENERATOR)
    }

    fun openMainMenu() {
        showOptionsShoppe = false
        showAboutModal = false
        showResetConfirm = false
        accumulator = 0f
        tacticalBattle = null
        boardingState = null
        strategicMap = null
        setPhase(GamePhase.READY)
    }

    fun applyRulesetPreset(ruleset: Ruleset) {
        val s = saveData.settings
        s.ruleset = ruleset
        if (ruleset == Ruleset.CLASSIC_1987) {
            s.realisticWind = true
            s.supplyMode = SupplyMode.REALISTIC
            s.fogOfWar = true
            s.coastalBatteriesEnabled = false
            s.cannonMode = CannonMode.MANUAL_LEAD
        } else {
            s.autoPauseOnEncounter = true
        }
    }

    fun startCampaign(campaignId: Int) {
        selectedCampaignId = campaignId
        val def = SeaCampaignCatalog.byId(campaignId)
        startDefinition(def)
    }

    fun startCustomSea() {
        val def = SeaCampaignCatalog.generateCustomCampaign(customConfig)
        startDefinition(def)
    }

    fun restartCurrentCampaign() {
        val current = strategicMap?.campaign
        if (current != null) {
            startDefinition(current)
        } else {
            startCampaign(selectedCampaignId)
        }
    }

    fun advanceAfterOutcome() {
        if (phase == GamePhase.VICTORY) {
            if (strategicMap?.campaign?.isCustom == true) {
                openCustomGenerator()
            } else {
                val maxUnlocked = saveData.unlockedCampaign.coerceIn(1, SeaCampaignCatalog.CAMPAIGNS.size)
                val nextId = (selectedCampaignId + 1).coerceAtMost(maxUnlocked)
                startCampaign(nextId)
            }
        } else {
            restartCurrentCampaign()
        }
    }

    private fun startDefinition(def: CampaignDef) {
        showOptionsShoppe = false
        showAboutModal = false
        showResetConfirm = false
        accumulator = 0f
        rng = SplitMix64(def.mapSeed)
        timeScale = 1.0f
        tacticalBattle = null
        boardingState = null
        strategicMap = SeaCampaignCatalog.buildStrategicMap(def, saveData.settings)
        setPhase(GamePhase.STRATEGIC_CHART)
        pendingEvents += NavalEvent.BannerMessage("${def.title} - vs ${def.admiral.displayName}")
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, MAX_DT)
        if (phase != GamePhase.STRATEGIC_CHART && phase != GamePhase.TACTICAL_SEA && phase != GamePhase.DECK_BOARDING) {
            return
        }
        if (showOptionsShoppe || showAboutModal || showResetConfirm) {
            return
        }
        val effectiveScale = if (phase == GamePhase.STRATEGIC_CHART) timeScale else minOf(timeScale, 2.0f)
        if (effectiveScale <= 0f) return

        accumulator += dt * effectiveScale
        var substeps = 0
        while (accumulator >= FIXED_STEP && substeps < MAX_SUBSTEPS) {
            stepFixed(FIXED_STEP)
            accumulator -= FIXED_STEP
            substeps++
            if (phase != GamePhase.STRATEGIC_CHART && phase != GamePhase.TACTICAL_SEA && phase != GamePhase.DECK_BOARDING) {
                accumulator = 0f
                break
            }
        }
        if (substeps == MAX_SUBSTEPS && accumulator > FIXED_STEP) {
            accumulator = 0f
        }
    }

    private fun stepFixed(dt: Float) {
        val map = strategicMap ?: return
        val activeSettings = effectiveSettings(map)
        when (phase) {
            GamePhase.STRATEGIC_CHART -> {
                AdmiralAiSystem.updateStrategicAi(map, dt, rng)
                val encounter = StrategicSeaSystem.stepStrategicMap(map, dt, activeSettings, rng, pendingEvents)
                if (encounter != null) {
                    enterTacticalBattle(encounter.playerSquadron, encounter.enemySquadron, map)
                    return
                }
                checkStrategicCampaignResult(map)
            }
            GamePhase.TACTICAL_SEA -> {
                val battle = tacticalBattle ?: return
                if (battle.grappleApproachActive) {
                    stepGrappleApproach(battle, map, dt)
                }
                AdmiralAiSystem.updateTacticalAi(battle, map, activeSettings, rng, pendingEvents)
                val outcome = TacticalBroadsideSystem.stepBattle(battle, map, dt, activeSettings, rng, pendingEvents)
                if (outcome != null) {
                    finishTacticalBattle(outcome)
                } else if (battle.grappleApproachActive) {
                    val ship = selectedTacticalPlayerShip()
                    if (ship != null && TacticalBroadsideSystem.findGrappleCandidate(battle, ship) != null) {
                        battle.grappleApproachActive = false
                        triggerGrappleBoarding()
                    }
                }
            }
            GamePhase.DECK_BOARDING -> {
                val boarding = boardingState ?: return
                AdmiralAiSystem.updateBoardingAi(boarding, map.campaign.admiral)
                DeckBoardingSystem.stepBoarding(boarding, dt, rng, pendingEvents)
                if (boarding.finished) {
                    finishBoardingAction()
                }
            }
            else -> Unit
        }
    }

    fun enterTacticalBattle(
        playerSq: SquadronState,
        enemySq: SquadronState,
        map: StrategicMapState,
    ) {
        accumulator = 0f
        tacticalBattle = TacticalBroadsideSystem.createBattle(playerSq, enemySq, map, rng)
        pendingEvents += NavalEvent.PlaySfx("encounter_horn", 0.95f)
        pendingEvents += NavalEvent.BannerMessage("Battle Stations! ${map.campaign.admiral.displayName} engaged")
        if (saveData.settings.autoPauseOnEncounter) {
            prePausePhase = GamePhase.TACTICAL_SEA
            setPhase(GamePhase.PAUSED)
        } else {
            setPhase(GamePhase.TACTICAL_SEA)
        }
    }

    fun triggerGrappleBoarding(): Boolean {
        if (phase != GamePhase.TACTICAL_SEA) return false
        val battle = tacticalBattle ?: return false
        val attacker = selectedTacticalPlayerShip() ?: return false
        val defender = TacticalBroadsideSystem.findGrappleCandidate(battle, attacker) ?: return false

        accumulator = 0f
        battle.grappleApproachActive = false
        boardingState = DeckBoardingSystem.createBoarding(attacker.record, defender.record)
        pendingEvents += NavalEvent.PlaySfx("grapple_hook_clank", 0.95f)
        pendingEvents += NavalEvent.BannerMessage("Grapples fast! Board ${defender.record.name}")
        setPhase(GamePhase.DECK_BOARDING)
        return true
    }

    private fun stepGrappleApproach(
        battle: TacticalBattleState,
        map: StrategicMapState,
        dt: Float,
    ) {
        val ship = selectedTacticalPlayerShip() ?: run {
            battle.grappleApproachActive = false
            return
        }
        var enemy: TacticalShipState? = null
        var bestDistSq = Float.MAX_VALUE
        for (i in battle.ships.indices) {
            val s = battle.ships[i]
            if (!s.isAlive || s.record.faction != Faction.ENEMY) continue
            val ddx = s.x - ship.x
            val ddy = s.y - ship.y
            val d2 = ddx * ddx + ddy * ddy
            if (d2 < bestDistSq) {
                bestDistSq = d2
                enemy = s
            }
        }
        if (enemy == null) {
            battle.grappleApproachActive = false
            return
        }

        val dx = enemy.x - ship.x
        val dy = enemy.y - ship.y
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        var desiredHeading = WindAndSailingPhysics.normalizeDegrees(
            kotlin.math.atan2(dy, dx) * WindAndSailingPhysics.RAD_TO_DEG,
        )
        if (saveData.settings.realisticWind) {
            val theta = WindAndSailingPhysics.angleOffWindDeg(desiredHeading, map.wind.fromDeg)
            if (theta < WindAndSailingPhysics.IN_IRONS_THRESHOLD_DEG + 4f) {
                val delta = WindAndSailingPhysics.shortestAngleDeltaDeg(map.wind.fromDeg, desiredHeading)
                desiredHeading = WindAndSailingPhysics.normalizeDegrees(
                    map.wind.fromDeg + (if (delta >= 0f) 40f else -40f),
                )
            }
        }

        if (dist > 46f) {
            ship.targetHeadingDeg = desiredHeading
            ship.sailTrim = if (dist > 90f) SailTrim.FULL else SailTrim.BATTLE
        } else {
            ship.targetHeadingDeg = enemy.headingDeg
            ship.sailTrim = SailTrim.FURL
            val blend = (3.5f * dt).coerceIn(0f, 1f)
            ship.vx += (enemy.vx - ship.vx) * blend
            ship.vy += (enemy.vy - ship.vy) * blend
        }
    }

    fun quickResolveBoarding(): Boolean {
        val boarding = boardingState ?: return false
        val ok = DeckBoardingSystem.quickResolve(boarding, rng, pendingEvents)
        if (ok && boarding.finished) {
            finishBoardingAction()
        }
        return ok
    }

    fun finishBoardingAction() {
        val boarding = boardingState ?: return
        val map = strategicMap ?: return
        val battle = tacticalBattle ?: return

        val pSq = map.squadrons.firstOrNull { it.id == battle.playerSquadronId }
        val eSq = map.squadrons.firstOrNull { it.id == battle.enemySquadronId }
        val attacker = battle.ships.firstOrNull { it.record.id == boarding.attackerShipId }?.record
        val defender = battle.ships.firstOrNull { it.record.id == boarding.defenderShipId }?.record

        if (boarding.captured && attacker != null && defender != null && pSq != null && eSq != null) {
            DeckBoardingSystem.applyCaptureOutcome(boarding, attacker, defender, pSq, eSq, map)
            pendingEvents += NavalEvent.BannerMessage("Captured ${defender.name} intact!")
        } else if (boarding.repelled && attacker != null) {
            attacker.crew = 0
            map.shipsLost += 1
            if (defender != null) {
                val wasAlive = defender.isAlive
                defender.crew = boarding.totalEnemyCrew.coerceAtLeast(0)
                if (wasAlive && !defender.isAlive) {
                    map.enemyShipsSunkOrCaptured += 1
                }
            }
        }

        accumulator = 0f
        boardingState = null
        val playerAlive = battle.ships.count { it.isAlive && it.record.faction == Faction.PLAYER }
        val enemyAlive = battle.ships.count { it.isAlive && it.record.faction == Faction.ENEMY }
        when {
            enemyAlive == 0 && playerAlive > 0 -> finishTacticalBattle(TacticalBroadsideSystem.TacticalOutcome.PLAYER_VICTORY)
            playerAlive == 0 -> finishTacticalBattle(TacticalBroadsideSystem.TacticalOutcome.PLAYER_DEFEAT)
            else -> setPhase(GamePhase.TACTICAL_SEA)
        }
    }

    private fun finishTacticalBattle(outcome: TacticalBroadsideSystem.TacticalOutcome) {
        val map = strategicMap ?: return
        val battle = tacticalBattle ?: return

        val pSq = map.squadrons.firstOrNull { it.id == battle.playerSquadronId }
        val eSq = map.squadrons.firstOrNull { it.id == battle.enemySquadronId }

        pSq?.ships?.removeAll { !it.isAlive }
        eSq?.ships?.removeAll { !it.isAlive }
        map.squadrons.removeAll { !it.isAlive }

        // Push apart slightly if both survived via retreat
        if (pSq != null && eSq != null && pSq.isAlive && eSq.isAlive) {
            pSq.x = (pSq.x - 38f).coerceIn(StrategicSeaSystem.CHART_LEFT + 14f, StrategicSeaSystem.CHART_RIGHT - 14f)
            eSq.x = (eSq.x + 38f).coerceIn(StrategicSeaSystem.CHART_LEFT + 14f, StrategicSeaSystem.CHART_RIGHT - 14f)
        }

        accumulator = 0f
        tacticalBattle = null
        setPhase(GamePhase.STRATEGIC_CHART)
        if (outcome == TacticalBroadsideSystem.TacticalOutcome.PLAYER_VICTORY) {
            pendingEvents += NavalEvent.BannerMessage("Tactical Victory!")
        } else {
            pendingEvents += NavalEvent.BannerMessage("Squadron defeated!", true)
        }
        checkStrategicCampaignResult(map)
    }

    private fun checkStrategicCampaignResult(map: StrategicMapState) {
        var playerCount = 0
        var enemyCount = 0
        var playerHasFlagship = false
        var enemyFlagshipsAlive = false
        var dreadnoughtAlive = false
        for (i in map.squadrons.indices) {
            val sq = map.squadrons[i]
            if (!sq.isAlive) continue
            if (sq.faction == Faction.PLAYER) {
                playerCount++
                if (sq.hasFlagship) playerHasFlagship = true
            } else {
                enemyCount++
                if (sq.hasFlagship) enemyFlagshipsAlive = true
                for (j in sq.ships.indices) {
                    val sh = sq.ships[j]
                    if (sh.isAlive && sh.isDreadnought) dreadnoughtAlive = true
                }
            }
        }
        var whiteCrown: PortState? = null
        var blackCrown: PortState? = null
        for (i in map.ports.indices) {
            val p = map.ports[i]
            if (p.id == 1) whiteCrown = p else if (p.id == 4) blackCrown = p
        }

        val playerLostAll = playerCount == 0 || (whiteCrown != null && whiteCrown.owner == Faction.ENEMY && !playerHasFlagship)

        val playerWon = when (map.campaign.victoryCondition) {
            VictoryCondition.CATCH_DREADNOUGHT -> !dreadnoughtAlive || enemyCount == 0
            VictoryCondition.SINK_OR_CAPTURE_FLAGSHIP -> !enemyFlagshipsAlive || enemyCount == 0
            VictoryCondition.INTERCEPT_CONVOYS_OR_CROWN ->
                (blackCrown != null && blackCrown.owner == Faction.PLAYER) ||
                    enemyCount == 0 ||
                    map.merchantsIntercepted >= 3
            VictoryCondition.CAPTURE_CROWN_OR_DESTROY_FLEET ->
                (blackCrown != null && blackCrown.owner == Faction.PLAYER) || enemyCount == 0
        }

        if (playerWon) {
            val stars = when {
                map.shipsLost == 0 && map.shipsCaptured >= 1 -> 3
                map.shipsLost <= 1 -> 2
                else -> 1
            }
            lastVictoryStars = stars
            lastOutcomeSummary = "${map.campaign.title}: Captured ${map.shipsCaptured} ships, Lost ${map.shipsLost}"
            val updatedStars = saveData.campaignStars.toMutableMap()
            if (!map.campaign.isCustom) {
                updatedStars[map.campaign.id] = maxOf(updatedStars[map.campaign.id] ?: 0, stars)
            }
            val nextUnlock = if (!map.campaign.isCustom) {
                maxOf(saveData.unlockedCampaign, (map.campaign.id + 1).coerceAtMost(SeaCampaignCatalog.CAMPAIGNS.size))
            } else {
                saveData.unlockedCampaign
            }
            saveData = saveData.copy(
                unlockedCampaign = nextUnlock,
                campaignStars = updatedStars,
                totalCapturedShips = saveData.totalCapturedShips + map.shipsCaptured,
                totalVictories = saveData.totalVictories + 1,
            )
            setPhase(GamePhase.VICTORY)
            pendingEvents += NavalEvent.PlaySfx("crown_captured_bell", 1f)
        } else if (playerLostAll) {
            lastVictoryStars = 0
            lastOutcomeSummary = "Your fleet was lost in ${map.campaign.theaterName}."
            setPhase(GamePhase.DEFEAT)
            pendingEvents += NavalEvent.PlaySfx("defeat_bell", 1f)
        }
    }

    fun selectedStrategicSquadron(): SquadronState? {
        val map = strategicMap ?: return null
        return map.squadrons.firstOrNull { it.id == map.selectedSquadronId && it.faction == Faction.PLAYER && it.isAlive }
            ?: map.squadrons.firstOrNull { it.faction == Faction.PLAYER && it.isAlive }
    }

    fun selectedTacticalPlayerShip(): TacticalShipState? {
        val battle = tacticalBattle ?: return null
        return TacticalBroadsideSystem.resolveLeadPlayerShip(battle)
    }

    fun pauseActivePlay() {
        if (phase == GamePhase.STRATEGIC_CHART || phase == GamePhase.TACTICAL_SEA || phase == GamePhase.DECK_BOARDING) {
            accumulator = 0f
            prePausePhase = phase
            setPhase(GamePhase.PAUSED)
            pendingEvents += NavalEvent.PlaySfx("pause_toggle", 0.8f)
        }
    }

    fun resumeFromPause() {
        if (phase == GamePhase.PAUSED) {
            showOptionsShoppe = false
            showAboutModal = false
            showResetConfirm = false
            setPhase(prePausePhase)
            pendingEvents += NavalEvent.PlaySfx("pause_toggle", 0.8f)
        }
    }

    fun onSystemPause() {
        if (phase == GamePhase.STRATEGIC_CHART || phase == GamePhase.TACTICAL_SEA || phase == GamePhase.DECK_BOARDING) {
            accumulator = 0f
            prePausePhase = phase
            setPhase(GamePhase.PAUSED)
        }
    }

    fun onBackPressed(): Boolean {
        when {
            showResetConfirm -> {
                showResetConfirm = false
                return true
            }
            showAboutModal -> {
                showAboutModal = false
                return true
            }
            showOptionsShoppe -> {
                showOptionsShoppe = false
                return true
            }
            phase == GamePhase.STRATEGIC_CHART || phase == GamePhase.TACTICAL_SEA || phase == GamePhase.DECK_BOARDING -> {
                pauseActivePlay()
                return true
            }
            phase == GamePhase.PAUSED -> {
                resumeFromPause()
                return true
            }
            phase == GamePhase.CAMPAIGN_SELECT || phase == GamePhase.CUSTOM_GENERATOR -> {
                setPhase(GamePhase.READY)
                return true
            }
            phase == GamePhase.VICTORY || phase == GamePhase.DEFEAT -> {
                openMainMenu()
                return true
            }
            else -> return false
        }
    }

    fun resetProgress() {
        saveData = NavalSaveData(settings = saveData.settings.copy())
        showResetConfirm = false
    }

    fun updateSaveData(updated: NavalSaveData) {
        saveData = updated
    }

    private fun setPhase(newPhase: GamePhase) {
        if (phase != newPhase) {
            phase = newPhase
            pendingEvents += NavalEvent.PhaseChanged(newPhase)
        }
    }
}
