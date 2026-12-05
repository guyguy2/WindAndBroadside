package com.happypuppy.windandbroadside.sim

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class AdmiralProfile(
    val id: AdmiralId,
    val erraticFlipChance: Float,
    val formationDiscipline: Float,
    val merchantRaidPriority: Float,
    val weatherGaugeWeight: Float,
    val shoalCaution: Float,
    val boardingPreference: Float,
    val rakingPriority: Float,
    val preferredShot: ShotType,
)

object AdmiralAiSystem {
    fun profileFor(admiral: AdmiralId): AdmiralProfile = when (admiral) {
        AdmiralId.THOR_FOOTE -> AdmiralProfile(
            id = admiral,
            erraticFlipChance = 0.34f,
            formationDiscipline = 0.15f,
            merchantRaidPriority = 0.15f,
            weatherGaugeWeight = 0.10f,
            shoalCaution = 0.10f,
            boardingPreference = 0.25f,
            rakingPriority = 0.15f,
            preferredShot = ShotType.ROUND_SHOT,
        )
        AdmiralId.MEDINA_SIDONIA -> AdmiralProfile(
            id = admiral,
            erraticFlipChance = 0.04f,
            formationDiscipline = 0.95f,
            merchantRaidPriority = 0.20f,
            weatherGaugeWeight = 0.45f,
            shoalCaution = 0.70f,
            boardingPreference = 0.20f,
            rakingPriority = 0.50f,
            preferredShot = ShotType.ROUND_SHOT,
        )
        AdmiralId.BLACKBEARD -> AdmiralProfile(
            id = admiral,
            erraticFlipChance = 0.14f,
            formationDiscipline = 0.45f,
            merchantRaidPriority = 0.95f,
            weatherGaugeWeight = 0.62f,
            shoalCaution = 0.65f,
            boardingPreference = 0.88f,
            rakingPriority = 0.55f,
            preferredShot = ShotType.CHAIN_SHOT,
        )
        AdmiralId.MAARTEN_TROMP -> AdmiralProfile(
            id = admiral,
            erraticFlipChance = 0.05f,
            formationDiscipline = 0.88f,
            merchantRaidPriority = 0.40f,
            weatherGaugeWeight = 0.92f,
            shoalCaution = 0.85f,
            boardingPreference = 0.40f,
            rakingPriority = 0.80f,
            preferredShot = ShotType.ROUND_SHOT,
        )
        AdmiralId.JOHN_PAUL_JONES -> AdmiralProfile(
            id = admiral,
            erraticFlipChance = 0.08f,
            formationDiscipline = 0.60f,
            merchantRaidPriority = 0.55f,
            weatherGaugeWeight = 0.78f,
            shoalCaution = 0.72f,
            boardingPreference = 0.95f,
            rakingPriority = 0.72f,
            preferredShot = ShotType.GRAPE_SHOT,
        )
        AdmiralId.HORATIO_NELSON -> AdmiralProfile(
            id = admiral,
            erraticFlipChance = 0.02f,
            formationDiscipline = 0.92f,
            merchantRaidPriority = 0.60f,
            weatherGaugeWeight = 0.98f,
            shoalCaution = 0.94f,
            boardingPreference = 0.70f,
            rakingPriority = 0.96f,
            preferredShot = ShotType.ROUND_SHOT,
        )
    }

    fun updateStrategicAi(
        map: StrategicMapState,
        dt: Float,
        rng: SplitMix64,
    ) {
        val profile = profileFor(map.campaign.admiral)
        val playerSquadrons = map.squadrons.filter { it.faction == Faction.PLAYER && it.isAlive }
        val playerCrown = map.ports.firstOrNull { it.kind == PortKind.WHITE_CROWN || it.owner == Faction.PLAYER }
        val enemyCrown = map.ports.firstOrNull { it.kind == PortKind.BLACK_CROWN || it.owner == Faction.ENEMY }
        val playerMerchants = map.merchants.filter { it.alive && it.faction == Faction.PLAYER }

        for (sq in map.squadrons) {
            if (sq.faction != Faction.ENEMY || !sq.isAlive) continue
            sq.aiRoleTimer -= dt
            if (sq.aiRoleTimer > 0f) continue
            sq.aiRoleTimer = rng.nextRange(1.4f, 2.4f)

            val avgHullPct = sq.ships.filter { it.isAlive }.map { it.hull / it.maxHullScaled }.average().toFloat()
            if (profile.erraticFlipChance > 0.25f && rng.nextFloat() < profile.erraticFlipChance) {
                sq.aiRetreating = !sq.aiRetreating
            } else if (avgHullPct < 0.35f && enemyCrown != null) {
                sq.aiRetreating = true
            } else if (avgHullPct > 0.65f) {
                sq.aiRetreating = false
            }

            if (sq.aiRetreating && enemyCrown != null) {
                sq.waypointX = enemyCrown.x
                sq.waypointY = enemyCrown.y
                continue
            }

            // Blackbeard prioritizes player Merchant ships
            if (profile.merchantRaidPriority >= 0.80f && playerMerchants.isNotEmpty()) {
                val nearestM = playerMerchants.minByOrNull { StrategicSeaSystem.distSq(sq.x, sq.y, it.x, it.y) }
                if (nearestM != null) {
                    sq.waypointX = nearestM.x
                    sq.waypointY = nearestM.y
                    continue
                }
            }

            // Medina Sidonia guards enemy Crown / Repair ports tightly
            if (profile.formationDiscipline >= 0.90f && enemyCrown != null && playerSquadrons.isNotEmpty()) {
                val nearestThreat = playerSquadrons.minByOrNull {
                    StrategicSeaSystem.distSq(enemyCrown.x, enemyCrown.y, it.x, it.y)
                }
                if (nearestThreat != null && StrategicSeaSystem.distSq(enemyCrown.x, enemyCrown.y, nearestThreat.x, nearestThreat.y) < 280f * 280f) {
                    sq.waypointX = (enemyCrown.x + nearestThreat.x) * 0.5f
                    sq.waypointY = (enemyCrown.y + nearestThreat.y) * 0.5f
                    continue
                }
            }

            // Otherwise hunt nearest player squadron or advance toward White Crown
            val targetSq = playerSquadrons.minByOrNull { StrategicSeaSystem.distSq(sq.x, sq.y, it.x, it.y) }
            if (targetSq != null) {
                var destX = targetSq.x
                var destY = targetSq.y
                // High weatherGaugeWeight Admirals bias slightly upwind of target
                if (profile.weatherGaugeWeight > 0.70f) {
                    val windRad = map.wind.fromDeg * WindAndSailingPhysics.DEG_TO_RAD
                    destX = (destX + cos(windRad) * 42f).coerceIn(StrategicSeaSystem.CHART_LEFT + 20f, StrategicSeaSystem.CHART_RIGHT - 20f)
                    destY = (destY + sin(windRad) * 42f).coerceIn(StrategicSeaSystem.CHART_BOTTOM + 20f, StrategicSeaSystem.CHART_TOP - 20f)
                }
                sq.waypointX = destX
                sq.waypointY = destY
            } else if (playerCrown != null) {
                sq.waypointX = playerCrown.x
                sq.waypointY = playerCrown.y
            }
        }
    }

    fun updateTacticalAi(
        battle: TacticalBattleState,
        map: StrategicMapState,
        settings: ShoppeSettings,
        rng: SplitMix64,
        events: MutableList<NavalEvent>,
    ) {
        val profile = profileFor(map.campaign.admiral)
        val players = battle.ships.filter { it.isAlive && it.record.faction == Faction.PLAYER }
        if (players.isEmpty()) return

        for (ship in battle.ships) {
            if (!ship.isAlive || ship.record.faction != Faction.ENEMY) continue
            val target = players.minByOrNull {
                val dx = it.x - ship.x
                val dy = it.y - ship.y
                dx * dx + dy * dy
            } ?: continue

            val dx = target.x - ship.x
            val dy = target.y - ship.y
            val dist = sqrt(dx * dx + dy * dy)
            val bearingToTarget = WindAndSailingPhysics.normalizeDegrees(
                atan2(dy, dx) * WindAndSailingPhysics.RAD_TO_DEG,
            )

            // Shot selection by tactical profile
            ship.activeShot = when {
                profile.boardingPreference >= 0.85f && dist < 130f -> ShotType.GRAPE_SHOT
                profile.boardingPreference >= 0.85f && target.record.sails > target.record.shipClass.maxSails * 0.55f -> ShotType.CHAIN_SHOT
                else -> profile.preferredShot
            }

            // Steering decision
            var desiredHeading = if (profile.erraticFlipChance > 0.25f && ((battle.elapsedSeconds * 0.4f).toInt() % 3 == 2)) {
                WindAndSailingPhysics.normalizeDegrees(bearingToTarget + 165f)
            } else if (profile.boardingPreference >= 0.85f || dist > 195f) {
                // Close in or approach
                val upwindOffset = profile.weatherGaugeWeight * 25f
                val windDelta = WindAndSailingPhysics.shortestAngleDeltaDeg(bearingToTarget, map.wind.fromDeg)
                WindAndSailingPhysics.normalizeDegrees(bearingToTarget + (if (windDelta >= 0f) upwindOffset else -upwindOffset))
            } else {
                // Turn broadside toward target while prioritizing weather gauge
                val optA = WindAndSailingPhysics.normalizeDegrees(bearingToTarget + 85f)
                val optB = WindAndSailingPhysics.normalizeDegrees(bearingToTarget - 85f)
                val thetaA = WindAndSailingPhysics.angleOffWindDeg(optA, map.wind.fromDeg)
                val thetaB = WindAndSailingPhysics.angleOffWindDeg(optB, map.wind.fromDeg)
                val scoreA = WindAndSailingPhysics.polarSpeedMultiplier(thetaA, settings.realisticWind)
                val scoreB = WindAndSailingPhysics.polarSpeedMultiplier(thetaB, settings.realisticWind)
                if (scoreA >= scoreB) optA else optB
            }

            // Avoid "in irons" unless Thor Foote (who ignores wind discipline)
            if (profile.weatherGaugeWeight > 0.30f && settings.realisticWind) {
                val theta = WindAndSailingPhysics.angleOffWindDeg(desiredHeading, map.wind.fromDeg)
                if (theta < WindAndSailingPhysics.IN_IRONS_THRESHOLD_DEG + 6f) {
                    val delta = WindAndSailingPhysics.shortestAngleDeltaDeg(map.wind.fromDeg, desiredHeading)
                    val side = if (delta >= 0f) 44f else -44f
                    desiredHeading = WindAndSailingPhysics.normalizeDegrees(map.wind.fromDeg + side)
                }
            }

            // Shoal avoidance scaled by shoalCaution
            if (profile.shoalCaution > 0.45f) {
                val aheadX = ship.x + cos(desiredHeading * WindAndSailingPhysics.DEG_TO_RAD) * 65f
                val aheadY = ship.y + sin(desiredHeading * WindAndSailingPhysics.DEG_TO_RAD) * 65f
                val hazardAhead = battle.obstacles.any { obs ->
                    val hx = obs.x - aheadX
                    val hy = obs.y - aheadY
                    hx * hx + hy * hy < (obs.radius + 24f) * (obs.radius + 24f)
                }
                if (hazardAhead) {
                    desiredHeading = WindAndSailingPhysics.normalizeDegrees(desiredHeading + 65f)
                }
            }

            ship.targetHeadingDeg = desiredHeading
            ship.sailTrim = if (dist < 130f && profile.boardingPreference < 0.85f) SailTrim.BATTLE else SailTrim.FULL

            // Broadside firing
            TacticalBroadsideSystem.tryAutoFireBroadside(
                battle = battle,
                ship = ship,
                isManualLead = false,
                settings = settings,
                rng = rng,
                events = events,
            )
        }
    }

    fun updateBoardingAi(boarding: BoardingState, admiral: AdmiralId) {
        val profile = profileFor(admiral)
        boarding.enemyStance = when {
            profile.boardingPreference >= 0.85f -> BoardingStance.CHARGE
            boarding.totalEnemyCrew < boarding.totalPlayerCrew -> BoardingStance.HOLD
            else -> BoardingStance.VOLLEY
        }
    }
}
