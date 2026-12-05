package com.happypuppy.windandbroadside.sim

import kotlin.math.abs
import kotlin.math.roundToInt

object DeckBoardingSystem {
    // Zone topology:
    // RAILING(0) <-> MAIN_DECK(1) <-> QUARTERDECK(2) <-> POOP_DECK(3)
    // RIGGING(4) overlooks MAIN_DECK(1) and QUARTERDECK(2)
    private val ADJACENCY: Map<DeckZone, List<DeckZone>> = mapOf(
        DeckZone.RAILING to listOf(DeckZone.MAIN_DECK),
        DeckZone.MAIN_DECK to listOf(DeckZone.RAILING, DeckZone.QUARTERDECK, DeckZone.RIGGING),
        DeckZone.QUARTERDECK to listOf(DeckZone.MAIN_DECK, DeckZone.POOP_DECK, DeckZone.RIGGING),
        DeckZone.POOP_DECK to listOf(DeckZone.QUARTERDECK),
        DeckZone.RIGGING to listOf(DeckZone.MAIN_DECK, DeckZone.QUARTERDECK),
    )

    fun adjacentZones(zone: DeckZone): List<DeckZone> = ADJACENCY[zone].orEmpty()

    fun areConnected(a: DeckZone, b: DeckZone): Boolean = b in ADJACENCY[a].orEmpty()

    fun createBoarding(attacker: ShipRecord, defender: ShipRecord): BoardingState {
        val pTotal = attacker.crew.coerceAtLeast(1)
        val pMarines = (pTotal * 0.35f).roundToInt().coerceIn(0, pTotal)
        val pSailors = pTotal - pMarines

        val eTotal = defender.crew.coerceAtLeast(1)
        val eMarines = (eTotal * 0.35f).roundToInt().coerceIn(0, eTotal)
        val eSailors = eTotal - eMarines

        val zones = mutableListOf(
            BoardingZoneState(
                zone = DeckZone.RAILING,
                playerSailors = (pSailors * 0.65f).roundToInt(),
                playerMarines = (pMarines * 0.40f).roundToInt(),
                enemySailors = (eSailors * 0.25f).roundToInt(),
                enemyMarines = 0,
            ),
            BoardingZoneState(
                zone = DeckZone.MAIN_DECK,
                playerSailors = pSailors - (pSailors * 0.65f).roundToInt(),
                playerMarines = 0,
                enemySailors = (eSailors * 0.50f).roundToInt(),
                enemyMarines = (eMarines * 0.30f).roundToInt(),
            ),
            BoardingZoneState(
                zone = DeckZone.QUARTERDECK,
                playerSailors = 0,
                playerMarines = pMarines - (pMarines * 0.40f).roundToInt(),
                enemySailors = eSailors - (eSailors * 0.25f).roundToInt() - (eSailors * 0.50f).roundToInt(),
                enemyMarines = (eMarines * 0.40f).roundToInt(),
            ),
            BoardingZoneState(
                zone = DeckZone.POOP_DECK,
                playerSailors = 0,
                playerMarines = 0,
                enemySailors = 0,
                enemyMarines = eMarines - (eMarines * 0.30f).roundToInt() - (eMarines * 0.40f).roundToInt(),
            ),
            BoardingZoneState(
                zone = DeckZone.RIGGING,
                playerSailors = 0,
                playerMarines = 0,
                enemySailors = 0,
                enemyMarines = 0,
            ),
        )
        // Ensure at least a Marine lookout in Rigging when crew >= 20
        if (pMarines >= 6) {
            val r = zones[DeckZone.RIGGING.index]
            val q = zones[DeckZone.QUARTERDECK.index]
            val move = minOf(4, q.playerMarines)
            q.playerMarines -= move
            r.playerMarines += move
        }

        return BoardingState(
            attackerShipId = attacker.id,
            defenderShipId = defender.id,
            defenderClass = defender.shipClass,
            zones = zones,
            selectedZone = DeckZone.MAIN_DECK,
            playerStance = BoardingStance.CHARGE,
        )
    }

    fun movePlayerCrewToward(boarding: BoardingState, targetZone: DeckZone) {
        boarding.selectedZone = targetZone
        val target = boarding.zones[targetZone.index]
        for (src in boarding.zones) {
            if (src.zone == targetZone) continue
            if (src.playerTotal <= 0) continue
            if (areConnected(src.zone, targetZone)) {
                val moveSailors = (src.playerSailors + 1) / 2
                val moveMarines = if (src.zone == DeckZone.RIGGING) 0 else src.playerMarines / 2
                src.playerSailors -= moveSailors
                target.playerSailors += moveSailors
                src.playerMarines -= moveMarines
                target.playerMarines += moveMarines
            }
        }
    }

    fun stepBoarding(
        boarding: BoardingState,
        dt: Float,
        rng: SplitMix64,
        events: MutableList<NavalEvent>,
    ) {
        if (boarding.finished) return
        if (boarding.flashTimer > 0f) {
            boarding.flashTimer = (boarding.flashTimer - dt).coerceAtLeast(0f)
        }
        boarding.skirmishTimer += dt
        if (boarding.skirmishTimer < 0.85f) return
        boarding.skirmishTimer -= 0.85f

        resolveSkirmishRound(boarding, rng, events)
    }

    fun quickResolve(
        boarding: BoardingState,
        rng: SplitMix64,
        events: MutableList<NavalEvent>,
    ): Boolean {
        if (!boarding.canQuickResolve) return false
        var guard = 0
        while (!boarding.finished && guard < 40) {
            resolveSkirmishRound(boarding, rng, events)
            guard++
        }
        return boarding.finished
    }

    fun resolveSkirmishRound(
        boarding: BoardingState,
        rng: SplitMix64,
        events: MutableList<NavalEvent>,
    ) {
        if (boarding.finished) return

        // 1. Advance forces based on stance
        if (boarding.playerStance == BoardingStance.CHARGE) {
            val targetIdx = boarding.selectedZone.index
            for (z in boarding.zones) {
                if (z.zone.index < targetIdx && z.playerSailors > 0) {
                    val stepZone = boarding.zones[z.zone.index + 1]
                    val adv = (z.playerSailors * 0.55f).roundToInt().coerceAtLeast(1).coerceAtMost(z.playerSailors)
                    z.playerSailors -= adv
                    stepZone.playerSailors += adv
                }
            }
        } else if (boarding.playerStance == BoardingStance.RETREAT) {
            for (i in boarding.zones.indices.reversed()) {
                val z = boarding.zones[i]
                if (i > 0 && z.playerTotal > 0) {
                    val prev = boarding.zones[i - 1]
                    val backS = (z.playerSailors / 2).coerceAtLeast(if (z.playerSailors > 0) 1 else 0)
                    val backM = (z.playerMarines / 2).coerceAtLeast(if (z.playerMarines > 0) 1 else 0)
                    z.playerSailors -= backS
                    prev.playerSailors += backS
                    z.playerMarines -= backM
                    prev.playerMarines += backM
                }
            }
        }

        // Enemy AI shifts toward contested decks
        val contested = boarding.zones.firstOrNull { it.playerTotal > 0 && it.enemyTotal > 0 }
            ?: boarding.zones.firstOrNull { it.playerTotal > 0 }
        if (contested != null && boarding.enemyStance != BoardingStance.HOLD) {
            for (z in boarding.zones) {
                if (z.zone != contested.zone && z.enemySailors > 2 && areConnected(z.zone, contested.zone)) {
                    val shift = (z.enemySailors * 0.35f).roundToInt().coerceAtLeast(1)
                    z.enemySailors -= shift
                    contested.enemySailors += shift
                }
            }
        }

        // 2. Melee clashes inside shared zones (Sailors gain 1.4x charge power)
        var anyMelee = false
        var anyVolley = false
        for (z in boarding.zones) {
            if (z.playerTotal > 0 && z.enemyTotal > 0) {
                anyMelee = true
                val pChargeMult = if (boarding.playerStance == BoardingStance.CHARGE) 1.40f else 1.0f
                val pDefMult = if (boarding.playerStance == BoardingStance.HOLD) 0.72f else 1.0f
                val eChargeMult = if (boarding.enemyStance == BoardingStance.CHARGE) 1.25f else 1.0f
                val eDefMult = if (boarding.enemyStance == BoardingStance.HOLD) 0.80f else 1.0f

                val pPower = (z.playerSailors * 1.4f * pChargeMult + z.playerMarines * 0.9f)
                val ePower = (z.enemySailors * 1.4f * eChargeMult + z.enemyMarines * 0.9f)

                val eLoss = ((pPower * 0.18f * eDefMult) + rng.nextRange(0.5f, 2.0f)).roundToInt().coerceAtLeast(1)
                val pLoss = ((ePower * 0.16f * pDefMult) + rng.nextRange(0.3f, 1.6f)).roundToInt().coerceAtLeast(1)

                applyZoneLoss(z, isPlayer = false, loss = eLoss)
                applyZoneLoss(z, isPlayer = true, loss = pLoss)
            }
        }

        // 3. Marine ranged musket volleys across adjacent/overlooking zones
        for (z in boarding.zones) {
            if (z.playerMarines > 0) {
                val target = findMarineTarget(boarding, z.zone, targetEnemy = true)
                if (target != null) {
                    anyVolley = true
                    val stanceBonus = if (boarding.playerStance == BoardingStance.VOLLEY) 1.45f else 1.0f
                    val elevationBonus = if (z.zone == DeckZone.RIGGING || z.zone == DeckZone.QUARTERDECK) 1.35f else 1.0f
                    val dmg = (z.playerMarines * 0.22f * stanceBonus * elevationBonus + rng.nextRange(0f, 1.5f))
                        .roundToInt().coerceAtLeast(1)
                    applyZoneLoss(target, isPlayer = false, loss = dmg)
                }
            }
            if (z.enemyMarines > 0) {
                val target = findMarineTarget(boarding, z.zone, targetEnemy = false)
                if (target != null) {
                    anyVolley = true
                    val elevationBonus = if (z.zone == DeckZone.POOP_DECK || z.zone == DeckZone.QUARTERDECK) 1.25f else 1.0f
                    val dmg = (z.enemyMarines * 0.18f * elevationBonus + rng.nextRange(0f, 1.2f))
                        .roundToInt().coerceAtLeast(1)
                    applyZoneLoss(target, isPlayer = true, loss = dmg)
                }
            }
        }

        if (anyMelee) events += NavalEvent.PlaySfx("cutlass_clash", 0.8f)
        if (anyVolley) events += NavalEvent.PlaySfx("musket_volley_crack", 0.85f)
        if (anyMelee || anyVolley) boarding.flashTimer = 0.22f

        val pRemaining = boarding.totalPlayerCrew
        val eRemaining = boarding.totalEnemyCrew
        if (eRemaining <= 0 && pRemaining > 0) {
            boarding.finished = true
            boarding.captured = true
            boarding.lastClashText = "${boarding.defenderClass.displayName} captured!"
            events += NavalEvent.PlaySfx("ship_captured_cheer", 1f)
            events += NavalEvent.HapticPulse(50)
        } else if (pRemaining <= 0) {
            boarding.finished = true
            boarding.repelled = true
            boarding.lastClashText = "Boarding party repelled!"
            events += NavalEvent.PlaySfx("defeat_bell", 0.9f)
        } else {
            boarding.lastClashText = "Crew: You $pRemaining vs Enemy $eRemaining"
        }
    }

    private fun findMarineTarget(
        boarding: BoardingState,
        fromZone: DeckZone,
        targetEnemy: Boolean,
    ): BoardingZoneState? {
        val candidates = boarding.zones.filter { z ->
            val count = if (targetEnemy) z.enemyTotal else z.playerTotal
            count > 0 && (z.zone == fromZone || areConnected(fromZone, z.zone) || abs(z.zone.index - fromZone.index) <= 2)
        }
        return candidates.firstOrNull { it.zone == boarding.selectedZone } ?: candidates.firstOrNull()
    }

    private fun applyZoneLoss(zone: BoardingZoneState, isPlayer: Boolean, loss: Int) {
        var remaining = loss
        if (isPlayer) {
            val sLoss = minOf(zone.playerSailors, remaining)
            zone.playerSailors -= sLoss
            remaining -= sLoss
            if (remaining > 0) {
                zone.playerMarines = (zone.playerMarines - remaining).coerceAtLeast(0)
            }
        } else {
            val sLoss = minOf(zone.enemySailors, remaining)
            zone.enemySailors -= sLoss
            remaining -= sLoss
            if (remaining > 0) {
                zone.enemyMarines = (zone.enemyMarines - remaining).coerceAtLeast(0)
            }
        }
    }

    /**
     * Transfers captured prize ship to PLAYER faction intact, splitting surviving boarding crew cleanly.
     */
    fun applyCaptureOutcome(
        boarding: BoardingState,
        attacker: ShipRecord,
        defender: ShipRecord,
        playerSquadron: SquadronState,
        enemySquadron: SquadronState,
        map: StrategicMapState,
    ) {
        val totalSurviving = boarding.totalPlayerCrew.coerceAtLeast(1)
        val prizeCrew = (totalSurviving * 0.35f).roundToInt().coerceAtLeast(minOf(12, totalSurviving / 2)).coerceAtLeast(1)
        val attackerCrew = (totalSurviving - prizeCrew).coerceAtLeast(1)

        attacker.crew = attackerCrew
        defender.crew = prizeCrew
        defender.faction = Faction.PLAYER

        enemySquadron.ships.remove(defender)
        if (playerSquadron.ships.size < StrategicSeaSystem.MAX_SHIPS_PER_SQUADRON) {
            playerSquadron.ships.add(defender)
        } else {
            // Spawn adjacent prize squadron so captured ship is never lost
            val prizeSq = SquadronState(
                id = map.nextId++,
                faction = Faction.PLAYER,
                x = (playerSquadron.x + 28f).coerceIn(StrategicSeaSystem.CHART_LEFT + 16f, StrategicSeaSystem.CHART_RIGHT - 16f),
                y = (playerSquadron.y + 20f).coerceIn(StrategicSeaSystem.CHART_BOTTOM + 16f, StrategicSeaSystem.CHART_TOP - 16f),
                headingDeg = playerSquadron.headingDeg,
                ships = mutableListOf(defender),
            )
            map.squadrons.add(prizeSq)
        }
        map.shipsCaptured += 1
        map.enemyShipsSunkOrCaptured += 1
    }
}
