package com.happypuppy.windandbroadside.input

import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.Viewport
import com.happypuppy.windandbroadside.audio.NavalAudioController
import com.happypuppy.windandbroadside.render.TacticalAndBoardingRenderer
import com.happypuppy.windandbroadside.sim.AdmiralId
import com.happypuppy.windandbroadside.sim.BoardingStance
import com.happypuppy.windandbroadside.sim.CannonMode
import com.happypuppy.windandbroadside.sim.DeckBoardingSystem
import com.happypuppy.windandbroadside.sim.Faction
import com.happypuppy.windandbroadside.sim.GamePhase
import com.happypuppy.windandbroadside.sim.NavalEngine
import com.happypuppy.windandbroadside.sim.Ruleset
import com.happypuppy.windandbroadside.sim.SailTrim
import com.happypuppy.windandbroadside.sim.SeaCampaignCatalog
import com.happypuppy.windandbroadside.sim.ShotType
import com.happypuppy.windandbroadside.sim.SplitMix64
import com.happypuppy.windandbroadside.sim.SquadronOrder
import com.happypuppy.windandbroadside.sim.StrategicSeaSystem
import com.happypuppy.windandbroadside.sim.SupplyMode
import com.happypuppy.windandbroadside.sim.TacticalBroadsideSystem
import com.happypuppy.windandbroadside.sim.WindAndSailingPhysics
import com.happypuppy.windandbroadside.ui.NavalHudAndModals
import com.happypuppy.windandbroadside.ui.StartupSplashController
import kotlin.math.atan2
import kotlin.math.sqrt

class NavalInputController(
    private val viewport: Viewport,
    private val engine: NavalEngine,
    private val hud: NavalHudAndModals,
    private val tacRenderer: TacticalAndBoardingRenderer,
    private val audio: NavalAudioController,
    private val splash: StartupSplashController,
    private val systemReducedMotionProvider: () -> Boolean,
    private val onSaveRequested: () -> Unit,
    private val onOpenPrivacy: () -> Unit,
    private val onRateApp: () -> Unit,
) : InputAdapter() {
    private val scratchVec = Vector2()
    private val rng = SplitMix64(777L)
    private var chartDragPointer: Int = -1
    private var helmDragPointer: Int = -1

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        viewport.unproject(scratchVec.set(screenX.toFloat(), screenY.toFloat()))
        val wx = scratchVec.x
        val wy = scratchVec.y

        if (splash.isActive) {
            splash.skip()
            engine.finishIntro()
            return true
        }

        // Strict modal input isolation
        if (engine.showResetConfirm) {
            return handleResetConfirmTap(wx, wy)
        }
        if (engine.showAboutModal) {
            return handleAboutTap(wx, wy)
        }
        if (engine.showOptionsShoppe) {
            return handleShoppeTap(wx, wy)
        }

        return when (engine.phase) {
            GamePhase.INTRO -> {
                engine.finishIntro()
                true
            }
            GamePhase.READY -> handleTitleTap(wx, wy)
            GamePhase.CAMPAIGN_SELECT -> handleCampaignSelectTap(wx, wy)
            GamePhase.CUSTOM_GENERATOR -> handleCustomGeneratorTap(wx, wy)
            GamePhase.PAUSED -> handlePauseTap(wx, wy)
            GamePhase.VICTORY, GamePhase.DEFEAT -> handleOutcomeTap(wx, wy)
            GamePhase.STRATEGIC_CHART -> handleStrategicTap(wx, wy, pointer)
            GamePhase.TACTICAL_SEA -> handleTacticalTap(wx, wy, pointer)
            GamePhase.DECK_BOARDING -> handleBoardingTap(wx, wy)
        }
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        if (splash.isActive || engine.showOptionsShoppe || engine.showAboutModal || engine.showResetConfirm) {
            return true
        }
        viewport.unproject(scratchVec.set(screenX.toFloat(), screenY.toFloat()))
        val wx = scratchVec.x
        val wy = scratchVec.y

        if (engine.phase == GamePhase.STRATEGIC_CHART && pointer == chartDragPointer) {
            val map = engine.strategicMap ?: return true
            val sel = engine.selectedStrategicSquadron() ?: return true
            if (wy in StrategicSeaSystem.CHART_BOTTOM..StrategicSeaSystem.CHART_TOP) {
                sel.waypointX = wx.coerceIn(StrategicSeaSystem.CHART_LEFT, StrategicSeaSystem.CHART_RIGHT)
                sel.waypointY = wy.coerceIn(StrategicSeaSystem.CHART_BOTTOM, StrategicSeaSystem.CHART_TOP)
            }
            return true
        }
        if (engine.phase == GamePhase.TACTICAL_SEA && pointer == helmDragPointer) {
            val battle = engine.tacticalBattle
            val ship = engine.selectedTacticalPlayerShip() ?: return true
            val dx = wx - ship.x
            val dy = wy - ship.y
            if (dx * dx + dy * dy > 16f * 16f) {
                battle?.grappleApproachActive = false
                ship.targetHeadingDeg = WindAndSailingPhysics.normalizeDegrees(
                    atan2(dy, dx) * WindAndSailingPhysics.RAD_TO_DEG,
                )
            }
            return true
        }
        return false
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer == chartDragPointer) {
            viewport.unproject(scratchVec.set(screenX.toFloat(), screenY.toFloat()))
            val map = engine.strategicMap
            val sel = engine.selectedStrategicSquadron()
            if (map != null && sel != null) {
                // If dropped near another friendly squadron, attempt Attach (<= 3 ships)
                val other = map.squadrons.firstOrNull {
                    it.id != sel.id && it.faction == Faction.PLAYER && it.isAlive &&
                        StrategicSeaSystem.distSq(scratchVec.x, scratchVec.y, it.x, it.y) <= 28f * 28f
                }
                if (other != null && StrategicSeaSystem.attachSquadrons(map, sel.id, other.id)) {
                    hud.showBanner("Squadrons attached!")
                    audio.playUiTap(engine.settings)
                }
            }
            chartDragPointer = -1
        }
        if (pointer == helmDragPointer) {
            helmDragPointer = -1
        }
        return true
    }

    override fun keyDown(keycode: Int): Boolean {
        if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
            if (engine.onBackPressed()) {
                audio.playUiTap(engine.settings)
                return true
            }
            return false
        }
        if (keycode == Input.Keys.P || keycode == Input.Keys.SPACE) {
            if (engine.phase == GamePhase.PAUSED) engine.resumeFromPause() else engine.pauseActivePlay()
            return true
        }
        if (engine.phase == GamePhase.TACTICAL_SEA) {
            val ship = engine.selectedTacticalPlayerShip() ?: return false
            when (keycode) {
                Input.Keys.A, Input.Keys.LEFT -> {
                    ship.targetHeadingDeg = WindAndSailingPhysics.normalizeDegrees(ship.targetHeadingDeg + 20f)
                    return true
                }
                Input.Keys.D, Input.Keys.RIGHT -> {
                    ship.targetHeadingDeg = WindAndSailingPhysics.normalizeDegrees(ship.targetHeadingDeg - 20f)
                    return true
                }
                Input.Keys.W, Input.Keys.UP -> {
                    ship.sailTrim = when (ship.sailTrim) {
                        SailTrim.FURL -> SailTrim.BATTLE
                        SailTrim.BATTLE -> SailTrim.FULL
                        SailTrim.FULL -> SailTrim.FULL
                    }
                    return true
                }
                Input.Keys.S, Input.Keys.DOWN -> {
                    ship.sailTrim = when (ship.sailTrim) {
                        SailTrim.FULL -> SailTrim.BATTLE
                        SailTrim.BATTLE -> SailTrim.FURL
                        SailTrim.FURL -> SailTrim.FURL
                    }
                    return true
                }
                Input.Keys.NUM_1 -> {
                    ship.activeShot = ShotType.ROUND_SHOT
                    return true
                }
                Input.Keys.NUM_2 -> {
                    ship.activeShot = ShotType.CHAIN_SHOT
                    return true
                }
                Input.Keys.NUM_3 -> {
                    ship.activeShot = ShotType.GRAPE_SHOT
                    return true
                }
                Input.Keys.Q -> {
                    val b = engine.tacticalBattle ?: return false
                    val activeSettings = engine.effectiveSettings()
                    TacticalBroadsideSystem.fireBroadside(b, ship, true, activeSettings.cannonMode == CannonMode.MANUAL_LEAD, activeSettings, rng, mutableListOf())
                    return true
                }
                Input.Keys.E -> {
                    val b = engine.tacticalBattle ?: return false
                    val activeSettings = engine.effectiveSettings()
                    TacticalBroadsideSystem.fireBroadside(b, ship, false, activeSettings.cannonMode == CannonMode.MANUAL_LEAD, activeSettings, rng, mutableListOf())
                    return true
                }
                Input.Keys.B -> {
                    engine.triggerGrappleBoarding()
                    return true
                }
            }
        }
        return false
    }

    private fun handleTitleTap(wx: Float, wy: Float): Boolean {
        when {
            hud.btnTitleCampaign.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.openCampaignSelect()
            }
            hud.btnTitleCustom.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.openCustomGenerator()
            }
            hud.btnTitleRuleset.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                val next = if (engine.settings.ruleset == Ruleset.ADMIRAL_16BIT) Ruleset.CLASSIC_1987 else Ruleset.ADMIRAL_16BIT
                engine.applyRulesetPreset(next)
                onSaveRequested()
            }
            hud.btnTitleShoppe.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.showOptionsShoppe = true
            }
            hud.btnTitleAbout.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.showAboutModal = true
            }
        }
        return true
    }

    private fun handleCampaignSelectTap(wx: Float, wy: Float): Boolean {
        when {
            hud.btnCampPrevPage.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                hud.campaignPage = 0
                return true
            }
            hud.btnCampNextPage.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                hud.campaignPage = 1
                return true
            }
            hud.btnCampBack.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.openMainMenu()
                return true
            }
        }
        val startIdx = hud.campaignPage * 5
        for (i in 0 until 5) {
            if (hud.campaignRowRects[i].contains(wx, wy)) {
                val idx = startIdx + i
                if (idx in SeaCampaignCatalog.CAMPAIGNS.indices) {
                    val def = SeaCampaignCatalog.CAMPAIGNS[idx]
                    val unlocked = def.id <= engine.saveData.unlockedCampaign || def.id == 1
                    if (unlocked) {
                        audio.playUiTap(engine.settings)
                        engine.startCampaign(def.id)
                    }
                }
                return true
            }
        }
        return true
    }

    private fun handleCustomGeneratorTap(wx: Float, wy: Float): Boolean {
        val cfg = engine.customConfig
        when {
            hud.btnCustomAdmiral.contains(wx, wy) -> {
                val all = AdmiralId.entries
                cfg.admiral = all[(cfg.admiral.ordinal + 1) % all.size]
                audio.playUiTap(engine.settings)
            }
            hud.btnCustomSeed.contains(wx, wy) -> {
                cfg.seed = ((cfg.seed * 6364136223846793005L + 1442695040888963407L) ushr 16) and 0xFFFFFL
                audio.playUiTap(engine.settings)
            }
            hud.btnCustomIslands.contains(wx, wy) -> {
                cfg.islandDensity = when {
                    cfg.islandDensity < 0.15f -> 0.22f
                    cfg.islandDensity < 0.28f -> 0.34f
                    else -> 0.10f
                }
                audio.playUiTap(engine.settings)
            }
            hud.btnCustomWind.contains(wx, wy) -> {
                cfg.windVariability = when {
                    cfg.windVariability < 0.30f -> 0.50f
                    cfg.windVariability < 0.70f -> 0.85f
                    else -> 0.20f
                }
                audio.playUiTap(engine.settings)
            }
            hud.btnCustomSupply.contains(wx, wy) -> {
                cfg.supplyMode = if (cfg.supplyMode == SupplyMode.REALISTIC) SupplyMode.UNLIMITED else SupplyMode.REALISTIC
                audio.playUiTap(engine.settings)
            }
            hud.btnCustomFog.contains(wx, wy) -> {
                cfg.fogOfWar = !cfg.fogOfWar
                audio.playUiTap(engine.settings)
            }
            hud.btnCustomBatteries.contains(wx, wy) -> {
                cfg.coastalBatteries = !cfg.coastalBatteries
                audio.playUiTap(engine.settings)
            }
            hud.btnCustomBack.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.openMainMenu()
            }
            hud.btnCustomLaunch.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.startCustomSea()
            }
        }
        return true
    }

    private fun handlePauseTap(wx: Float, wy: Float): Boolean {
        when {
            hud.btnPauseResume.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.resumeFromPause()
            }
            hud.btnPauseShoppe.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.showOptionsShoppe = true
            }
            hud.btnPauseRestart.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.restartCurrentCampaign()
            }
            hud.btnPauseMenu.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.openMainMenu()
            }
        }
        return true
    }

    private fun handleOutcomeTap(wx: Float, wy: Float): Boolean {
        when {
            hud.btnOutcomePrimary.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.advanceAfterOutcome()
            }
            hud.btnOutcomeSecondary.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.openMainMenu()
            }
        }
        return true
    }

    private fun handleShoppeTap(wx: Float, wy: Float): Boolean {
        val s = engine.settings
        var changed = true
        when {
            hud.btnShoppeClose.contains(wx, wy) -> {
                engine.showOptionsShoppe = false
            }
            hud.btnOptMusic.contains(wx, wy) -> s.musicEnabled = !s.musicEnabled
            hud.btnOptSfx.contains(wx, wy) -> s.sfxEnabled = !s.sfxEnabled
            hud.btnOptAmbience.contains(wx, wy) -> s.ambienceEnabled = !s.ambienceEnabled
            hud.btnOptHaptics.contains(wx, wy) -> s.hapticsEnabled = !s.hapticsEnabled
            hud.btnOptReducedMotion.contains(wx, wy) -> {
                if (systemReducedMotionProvider()) {
                    changed = false
                } else {
                    s.reducedMotion = !s.reducedMotion
                }
            }
            hud.btnOptResetProgress.contains(wx, wy) -> {
                engine.showResetConfirm = true
                changed = false
            }
            hud.btnOptAbout.contains(wx, wy) -> {
                engine.showAboutModal = true
                changed = false
            }
            hud.btnOptRuleset.contains(wx, wy) -> {
                val next = if (s.ruleset == Ruleset.ADMIRAL_16BIT) Ruleset.CLASSIC_1987 else Ruleset.ADMIRAL_16BIT
                engine.applyRulesetPreset(next)
            }
            hud.btnOptWind.contains(wx, wy) -> s.realisticWind = !s.realisticWind
            hud.btnOptSupply.contains(wx, wy) -> s.supplyMode = if (s.supplyMode == SupplyMode.REALISTIC) SupplyMode.UNLIMITED else SupplyMode.REALISTIC
            hud.btnOptFog.contains(wx, wy) -> {
                s.fogOfWar = !s.fogOfWar
                engine.strategicMap?.let { StrategicSeaSystem.updateFogOfWar(it, engine.effectiveSettings(it).fogOfWar) }
            }
            hud.btnOptCannons.contains(wx, wy) -> s.cannonMode = if (s.cannonMode == CannonMode.MANUAL_LEAD) CannonMode.AUTO_FIRE else CannonMode.MANUAL_LEAD
            hud.btnOptBatteries.contains(wx, wy) -> s.coastalBatteriesEnabled = !s.coastalBatteriesEnabled
            hud.btnOptAutoPause.contains(wx, wy) -> s.autoPauseOnEncounter = !s.autoPauseOnEncounter
            else -> changed = false
        }
        audio.playUiTap(engine.settings)
        if (changed) {
            audio.syncPhaseAudio(engine.phase, engine.settings)
            onSaveRequested()
        }
        return true
    }

    private fun handleResetConfirmTap(wx: Float, wy: Float): Boolean {
        when {
            hud.btnResetCancel.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.showResetConfirm = false
            }
            hud.btnResetConfirm.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.resetProgress()
                onSaveRequested()
            }
        }
        return true
    }

    private fun handleAboutTap(wx: Float, wy: Float): Boolean {
        when {
            hud.btnAboutPrivacy.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                onOpenPrivacy()
            }
            hud.btnAboutRate.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                onRateApp()
            }
            hud.btnAboutClose.contains(wx, wy) || hud.btnAboutTopClose.contains(wx, wy) || !hud.aboutCard.contains(wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.showAboutModal = false
            }
        }
        return true
    }

    private fun handleTopBarTap(wx: Float, wy: Float): Boolean {
        val hl = hud.hudLayout
        when {
            hl.topContains(hud.btnSpeedPause, wx, wy) -> {
                engine.timeScale = 0f
                audio.playUiTap(engine.settings)
                return true
            }
            hl.topContains(hud.btnSpeedHalf, wx, wy) -> {
                engine.timeScale = 0.5f
                audio.playUiTap(engine.settings)
                return true
            }
            hl.topContains(hud.btnSpeedOne, wx, wy) -> {
                engine.timeScale = 1.0f
                audio.playUiTap(engine.settings)
                return true
            }
            hl.topContains(hud.btnSpeedTwo, wx, wy) -> {
                engine.timeScale = 2.0f
                audio.playUiTap(engine.settings)
                return true
            }
            hl.topContains(hud.btnSpeedFour, wx, wy) -> {
                engine.timeScale = 4.0f
                audio.playUiTap(engine.settings)
                return true
            }
            hl.topContains(hud.btnPauseTop, wx, wy) -> {
                engine.pauseActivePlay()
                return true
            }
        }
        return false
    }

    private fun handleStrategicTap(wx: Float, wy: Float, pointer: Int): Boolean {
        if (handleTopBarTap(wx, wy)) return true
        val map = engine.strategicMap ?: return true
        val hl = hud.hudLayout

        when {
            hl.chartBottomContains(hud.btnChartShoppe, wx, wy) -> {
                audio.playUiTap(engine.settings)
                engine.showOptionsShoppe = true
                return true
            }
            hl.chartBottomContains(hud.btnChartNextSq, wx, wy) -> {
                val playerSqs = map.squadrons.filter { it.faction == Faction.PLAYER && it.isAlive }
                if (playerSqs.isNotEmpty()) {
                    val idx = playerSqs.indexOfFirst { it.id == map.selectedSquadronId }
                    val next = playerSqs[(idx + 1) % playerSqs.size]
                    map.selectedSquadronId = next.id
                    audio.playUiTap(engine.settings)
                }
                return true
            }
            hl.chartBottomContains(hud.btnChartDetach, wx, wy) -> {
                val sel = engine.selectedStrategicSquadron()
                if (sel != null) {
                    val spawned = StrategicSeaSystem.detachShip(map, sel.id)
                    if (spawned != null) {
                        map.selectedSquadronId = spawned.id
                        hud.showBanner("Detached ${spawned.leadShip?.shipClass?.displayName}")
                        audio.playSfx("bosun_whistle", 0.7f, engine.settings)
                    } else {
                        hud.showBanner("Need >1 ship to detach", true)
                    }
                }
                return true
            }
            hl.chartBottomContains(hud.btnChartAttach, wx, wy) -> {
                val sel = engine.selectedStrategicSquadron()
                if (sel != null) {
                    val partner = map.squadrons.firstOrNull {
                        it.id != sel.id && it.faction == Faction.PLAYER && it.isAlive &&
                            StrategicSeaSystem.distSq(sel.x, sel.y, it.x, it.y) <= StrategicSeaSystem.ATTACH_DISTANCE * StrategicSeaSystem.ATTACH_DISTANCE
                    }
                    if (partner != null && StrategicSeaSystem.attachSquadrons(map, partner.id, sel.id)) {
                        hud.showBanner("Squadrons attached!")
                        audio.playSfx("bosun_whistle", 0.7f, engine.settings)
                    } else {
                        hud.showBanner("Move squadrons closer (max 3 ships)", true)
                    }
                }
                return true
            }
        }

        // Chart area tap/drag
        if (wy in StrategicSeaSystem.CHART_BOTTOM..StrategicSeaSystem.CHART_TOP) {
            val tappedSq = map.squadrons.firstOrNull {
                it.faction == Faction.PLAYER && it.isAlive &&
                    StrategicSeaSystem.distSq(wx, wy, it.x, it.y) <= 26f * 26f
            }
            if (tappedSq != null) {
                map.selectedSquadronId = tappedSq.id
                chartDragPointer = pointer
                audio.playUiTap(engine.settings)
            } else {
                val sel = engine.selectedStrategicSquadron()
                if (sel != null) {
                    sel.waypointX = wx.coerceIn(StrategicSeaSystem.CHART_LEFT, StrategicSeaSystem.CHART_RIGHT)
                    sel.waypointY = wy.coerceIn(StrategicSeaSystem.CHART_BOTTOM, StrategicSeaSystem.CHART_TOP)
                    chartDragPointer = pointer
                    audio.playUiTap(engine.settings)
                }
            }
        }
        return true
    }

    private fun handleTacticalTap(wx: Float, wy: Float, pointer: Int): Boolean {
        if (handleTopBarTap(wx, wy)) return true
        val battle = engine.tacticalBattle ?: return true
        val ship = engine.selectedTacticalPlayerShip() ?: return true
        val map = engine.strategicMap
        val hl = hud.hudLayout
        val activeSettings = engine.effectiveSettings(map)
        val effectiveReduced = engine.isEffectiveReducedMotion(systemReducedMotionProvider())

        when {
            hl.tacticalBottomContains(hud.btnSailFurl, wx, wy) -> {
                ship.sailTrim = SailTrim.FURL
                audio.playSfx("sail_unfurl_snap", 0.7f, engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnSailBattle, wx, wy) -> {
                ship.sailTrim = SailTrim.BATTLE
                audio.playSfx("sail_unfurl_snap", 0.8f, engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnSailFull, wx, wy) -> {
                ship.sailTrim = SailTrim.FULL
                audio.playSfx("sail_unfurl_snap", 0.9f, engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnOrderCycle, wx, wy) -> {
                val sq = map?.squadrons?.firstOrNull { it.id == battle.playerSquadronId }
                if (sq != null) {
                    val all = SquadronOrder.entries
                    sq.order = all[(sq.order.ordinal + 1) % all.size]
                    hud.showBanner("Order: ${sq.order.label}")
                }
                audio.playUiTap(engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnAiHelm, wx, wy) -> {
                battle.aiWingmanHelmEnabled = !battle.aiWingmanHelmEnabled
                audio.playUiTap(engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnShotRound, wx, wy) -> {
                ship.activeShot = ShotType.ROUND_SHOT
                audio.playUiTap(engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnShotChain, wx, wy) -> {
                ship.activeShot = ShotType.CHAIN_SHOT
                audio.playUiTap(engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnShotGrape, wx, wy) -> {
                ship.activeShot = ShotType.GRAPE_SHOT
                audio.playUiTap(engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnFirePort, wx, wy) -> {
                val evs = mutableListOf<com.happypuppy.windandbroadside.sim.NavalEvent>()
                val ok = TacticalBroadsideSystem.fireBroadside(
                    battle = battle,
                    shooter = ship,
                    isPort = true,
                    isManualLead = activeSettings.cannonMode == CannonMode.MANUAL_LEAD,
                    settings = activeSettings,
                    rng = rng,
                    events = evs,
                )
                audio.handleEvents(evs, engine.settings, engine.phase, effectiveReduced)
                if (!ok) audio.playUiTap(engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnFireStbd, wx, wy) -> {
                val evs = mutableListOf<com.happypuppy.windandbroadside.sim.NavalEvent>()
                val ok = TacticalBroadsideSystem.fireBroadside(
                    battle = battle,
                    shooter = ship,
                    isPort = false,
                    isManualLead = activeSettings.cannonMode == CannonMode.MANUAL_LEAD,
                    settings = activeSettings,
                    rng = rng,
                    events = evs,
                )
                audio.handleEvents(evs, engine.settings, engine.phase, effectiveReduced)
                if (!ok) audio.playUiTap(engine.settings)
                return true
            }
            hl.tacticalBottomContains(hud.btnGrappleBoard, wx, wy) -> {
                if (!engine.triggerGrappleBoarding()) {
                    battle.grappleApproachActive = !battle.grappleApproachActive
                    if (battle.grappleApproachActive) {
                        hud.showBanner("Closing alongside to grapple!")
                        audio.playSfx("bosun_whistle", 0.8f, engine.settings)
                    } else {
                        audio.playUiTap(engine.settings)
                    }
                }
                return true
            }
        }

        // Tap another friendly ship to take direct helm, or drag touch-vector steering arc
        if (wy in TacticalBroadsideSystem.ARENA_BOTTOM..TacticalBroadsideSystem.ARENA_TOP) {
            val players = battle.ships.filter { it.isAlive && it.record.faction == Faction.PLAYER }
            val tappedPlayerIdx = players.indexOfFirst {
                val dx = it.x - wx
                val dy = it.y - wy
                sqrt(dx * dx + dy * dy) <= 28f
            }
            if (tappedPlayerIdx >= 0 && tappedPlayerIdx != battle.selectedPlayerShipIndex) {
                battle.selectedPlayerShipIndex = tappedPlayerIdx
                audio.playUiTap(engine.settings)
            } else {
                val dx = wx - ship.x
                val dy = wy - ship.y
                if (dx * dx + dy * dy > 16f * 16f) {
                    battle.grappleApproachActive = false
                    ship.targetHeadingDeg = WindAndSailingPhysics.normalizeDegrees(
                        atan2(dy, dx) * WindAndSailingPhysics.RAD_TO_DEG,
                    )
                }
            }
            helmDragPointer = pointer
        }
        return true
    }

    private fun handleBoardingTap(wx: Float, wy: Float): Boolean {
        if (handleTopBarTap(wx, wy)) return true
        val boarding = engine.boardingState ?: return true
        val hl = hud.hudLayout

        when {
            hl.boardingLeftContains(hud.btnStanceCharge, wx, wy) -> {
                boarding.playerStance = BoardingStance.CHARGE
                audio.playSfx("bosun_whistle", 0.7f, engine.settings)
                return true
            }
            hl.boardingLeftContains(hud.btnStanceHold, wx, wy) -> {
                boarding.playerStance = BoardingStance.HOLD
                audio.playUiTap(engine.settings)
                return true
            }
            hl.boardingLeftContains(hud.btnStanceVolley, wx, wy) -> {
                boarding.playerStance = BoardingStance.VOLLEY
                audio.playUiTap(engine.settings)
                return true
            }
            hl.boardingLeftContains(hud.btnStanceRetreat, wx, wy) -> {
                boarding.playerStance = BoardingStance.RETREAT
                audio.playUiTap(engine.settings)
                return true
            }
            hl.boardingRightContains(hud.btnQuickResolve, wx, wy) -> {
                if (!engine.quickResolveBoarding()) {
                    hud.showBanner("Need 2:1 crew superiority for Quick Resolve", true)
                    audio.playUiTap(engine.settings)
                }
                return true
            }
        }

        for ((zone, rect) in tacRenderer.boardingZoneRects) {
            if (rect.contains(wx, wy)) {
                DeckBoardingSystem.movePlayerCrewToward(boarding, zone)
                audio.playSfx("bosun_whistle", 0.6f, engine.settings)
                return true
            }
        }
        return true
    }
}
