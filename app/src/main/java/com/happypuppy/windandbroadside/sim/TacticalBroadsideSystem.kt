package com.happypuppy.windandbroadside.sim

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object TacticalBroadsideSystem {
    const val ARENA_LEFT = 16f
    const val ARENA_RIGHT = 944f
    const val ARENA_BOTTOM = 80f
    const val ARENA_TOP = 468f

    const val BROADSIDE_CONE_HALF_DEG = 32f
    const val RAKING_BOW_STERN_DEG = 35f
    const val RAKING_MULTIPLIER = 1.45f
    const val MANUAL_LEAD_BONUS = 1.20f
    const val GRAPPLE_MAX_DISTANCE = 42f
    const val GRAPPLE_MAX_REL_SPEED = 28f
    const val PROJECTILE_SPEED = 360f

    fun createBattle(
        playerSq: SquadronState,
        enemySq: SquadronState,
        map: StrategicMapState,
        rng: SplitMix64,
    ): TacticalBattleState {
        val battle = TacticalBattleState(
            playerSquadronId = playerSq.id,
            enemySquadronId = enemySq.id,
        )
        // Spawn up to 3 ships per squadron facing each other across the arena
        val playerAlive = playerSq.ships.filter { it.isAlive }.take(3)
        val enemyAlive = enemySq.ships.filter { it.isAlive }.take(3)

        val centerY = (ARENA_BOTTOM + ARENA_TOP) * 0.5f
        for ((idx, ship) in playerAlive.withIndex()) {
            val yOff = (idx - (playerAlive.size - 1) * 0.5f) * 84f
            battle.ships.add(
                TacticalShipState(
                    record = ship,
                    x = ARENA_LEFT + 145f - idx * 24f,
                    y = (centerY + yOff).coerceIn(ARENA_BOTTOM + 48f, ARENA_TOP - 48f),
                    headingDeg = 0f,
                    targetHeadingDeg = 0f,
                    sailTrim = SailTrim.BATTLE,
                    isPlayerDirectHelm = idx == 0,
                ),
            )
        }
        for ((idx, ship) in enemyAlive.withIndex()) {
            val yOff = (idx - (enemyAlive.size - 1) * 0.5f) * 84f
            battle.ships.add(
                TacticalShipState(
                    record = ship,
                    x = ARENA_RIGHT - 145f + idx * 24f,
                    y = (centerY + yOff).coerceIn(ARENA_BOTTOM + 48f, ARENA_TOP - 48f),
                    headingDeg = 180f,
                    targetHeadingDeg = 180f,
                    sailTrim = SailTrim.BATTLE,
                ),
            )
        }

        // Translate nearby strategic shoals/islands around the encounter into tactical hazards
        val encounterCol = StrategicSeaSystem.colAt((playerSq.x + enemySq.x) * 0.5f)
        val encounterRow = StrategicSeaSystem.rowAt((playerSq.y + enemySq.y) * 0.5f)
        for (dr in -1..1) {
            for (dc in -1..1) {
                val r = (encounterRow + dr).coerceIn(0, StrategicSeaSystem.GRID_ROWS - 1)
                val c = (encounterCol + dc).coerceIn(0, StrategicSeaSystem.GRID_COLS - 1)
                val tile = map.tiles[r][c]
                if (tile == SeaTileType.SHOAL || tile == SeaTileType.REEF || tile == SeaTileType.LAND) {
                    val ox = (ARENA_LEFT + ARENA_RIGHT) * 0.5f + dc * 180f + rng.nextRange(-35f, 35f)
                    val oy = centerY + dr * 115f + rng.nextRange(-25f, 25f)
                    // Keep spawn corridors clear
                    if (ox > ARENA_LEFT + 220f && ox < ARENA_RIGHT - 220f) {
                        battle.obstacles.add(
                            TacticalObstacle(
                                x = ox,
                                y = oy.coerceIn(ARENA_BOTTOM + 56f, ARENA_TOP - 56f),
                                radius = if (tile == SeaTileType.LAND) 36f else 44f,
                                tileType = tile,
                            ),
                        )
                    }
                }
            }
        }
        // Pre-allocate pools for zero-GC updates
        repeat(48) { battle.projectiles.add(ProjectileState(active = false)) }
        repeat(40) { battle.fxBursts.add(FxBurstState(active = false)) }
        return battle
    }

    fun isInBroadsideCone(
        shooter: TacticalShipState,
        targetX: Float,
        targetY: Float,
        isPort: Boolean,
        maxRange: Float,
    ): Boolean {
        val dx = targetX - shooter.x
        val dy = targetY - shooter.y
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > maxRange || dist < 4f) return false
        val bearingToTarget = WindAndSailingPhysics.normalizeDegrees(
            atan2(dy, dx) * WindAndSailingPhysics.RAD_TO_DEG,
        )
        // Port is +90 deg (left of bow in Y-up CCW degrees), Starboard is -90 deg
        val broadsideCenter = WindAndSailingPhysics.normalizeDegrees(
            shooter.headingDeg + if (isPort) 90f else -90f,
        )
        val angleDelta = abs(WindAndSailingPhysics.shortestAngleDeltaDeg(broadsideCenter, bearingToTarget))
        return angleDelta <= BROADSIDE_CONE_HALF_DEG
    }

    fun isRakingShot(shotHeadingDeg: Float, targetHeadingDeg: Float): Boolean {
        val bowDelta = abs(WindAndSailingPhysics.shortestAngleDeltaDeg(shotHeadingDeg, targetHeadingDeg))
        val sternDelta = abs(WindAndSailingPhysics.shortestAngleDeltaDeg(shotHeadingDeg, targetHeadingDeg + 180f))
        return bowDelta <= RAKING_BOW_STERN_DEG || sternDelta <= RAKING_BOW_STERN_DEG
    }

    fun canGrapple(attacker: TacticalShipState, defender: TacticalShipState): Boolean {
        if (!attacker.isAlive || !defender.isAlive) return false
        if (attacker.record.faction == defender.record.faction) return false
        val dx = attacker.x - defender.x
        val dy = attacker.y - defender.y
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > GRAPPLE_MAX_DISTANCE) return false
        val dvx = attacker.vx - defender.vx
        val dvy = attacker.vy - defender.vy
        val relSpeed = sqrt(dvx * dvx + dvy * dvy)
        return relSpeed < GRAPPLE_MAX_REL_SPEED
    }

    fun resolveLeadPlayerShip(battle: TacticalBattleState): TacticalShipState? {
        var firstAlive: TacticalShipState? = null
        var aliveOrdinal = 0
        for (i in battle.ships.indices) {
            val s = battle.ships[i]
            if (s.isAlive && s.record.faction == Faction.PLAYER) {
                if (firstAlive == null) firstAlive = s
                if (aliveOrdinal == battle.selectedPlayerShipIndex) return s
                aliveOrdinal++
            }
        }
        return firstAlive
    }

    fun findGrappleCandidate(battle: TacticalBattleState, attacker: TacticalShipState): TacticalShipState? {
        var best: TacticalShipState? = null
        var bestDistSq = Float.MAX_VALUE
        for (i in battle.ships.indices) {
            val s = battle.ships[i]
            if (!s.isAlive || s.record.faction == attacker.record.faction) continue
            if (!canGrapple(attacker, s)) continue
            val dx = s.x - attacker.x
            val dy = s.y - attacker.y
            val d2 = dx * dx + dy * dy
            if (d2 < bestDistSq) {
                bestDistSq = d2
                best = s
            }
        }
        return best
    }

    fun fireBroadside(
        battle: TacticalBattleState,
        shooter: TacticalShipState,
        isPort: Boolean,
        isManualLead: Boolean,
        settings: ShoppeSettings,
        rng: SplitMix64,
        events: MutableList<NavalEvent>,
    ): Boolean {
        if (!shooter.isAlive) return false
        val reload = if (isPort) shooter.portReload else shooter.starboardReload
        if (reload > 0f) return false
        if (settings.supplyMode == SupplyMode.REALISTIC && shooter.record.ammo <= 0) {
            if (shooter.record.faction == Faction.PLAYER) {
                events += NavalEvent.BannerMessage("Out of shot! Return to Supply Port", true)
            }
            return false
        }

        if (isPort) {
            shooter.portReload = shooter.record.shipClass.reloadSeconds
        } else {
            shooter.starboardReload = shooter.record.shipClass.reloadSeconds
        }
        if (settings.supplyMode == SupplyMode.REALISTIC) {
            shooter.record.ammo = (shooter.record.ammo - 1).coerceAtLeast(0)
        }

        val broadsideDeg = WindAndSailingPhysics.normalizeDegrees(
            shooter.headingDeg + if (isPort) 90f else -90f,
        )
        val maxConeRange = shooter.activeShot.optimalRange * 1.15f
        var inConeTarget: TacticalShipState? = null
        var bestDistSq = Float.MAX_VALUE
        for (i in battle.ships.indices) {
            val s = battle.ships[i]
            if (!s.isAlive || s.record.faction == shooter.record.faction) continue
            if (!isInBroadsideCone(shooter, s.x, s.y, isPort, maxConeRange)) continue
            val dx = s.x - shooter.x
            val dy = s.y - shooter.y
            val d2 = dx * dx + dy * dy
            if (d2 < bestDistSq) {
                bestDistSq = d2
                inConeTarget = s
            }
        }

        val aimDeg = if (inConeTarget != null) {
            // Lead target slightly when manual lead is active
            val leadSec = if (isManualLead) 0.25f else 0.08f
            val tx = inConeTarget.x + inConeTarget.vx * leadSec
            val ty = inConeTarget.y + inConeTarget.vy * leadSec
            val direct = WindAndSailingPhysics.normalizeDegrees(
                atan2(ty - shooter.y, tx - shooter.x) * WindAndSailingPhysics.RAD_TO_DEG,
            )
            // Clamp inside cone
            val delta = WindAndSailingPhysics.shortestAngleDeltaDeg(broadsideDeg, direct)
                .coerceIn(-BROADSIDE_CONE_HALF_DEG, BROADSIDE_CONE_HALF_DEG)
            WindAndSailingPhysics.normalizeDegrees(broadsideDeg + delta)
        } else {
            broadsideDeg
        }

        val gunFactor = shooter.record.shipClass.broadsideGuns / 16f
        val crewEfficiency = (shooter.record.crew.toFloat() / shooter.record.shipClass.maxCrew).coerceIn(0.30f, 1f)
        val baseSalvoDamage = 14f * gunFactor * crewEfficiency
        val volleyCount = if (shooter.activeShot == ShotType.GRAPE_SHOT) 4 else 3
        val spreadDeg = if (isManualLead) 4.5f else 8.5f

        for (i in 0 until volleyCount) {
            val proj = battle.projectiles.firstOrNull { !it.active } ?: break
            val offsetAngle = (i - (volleyCount - 1) * 0.5f) * spreadDeg + rng.nextRange(-2f, 2f)
            val rad = WindAndSailingPhysics.normalizeDegrees(aimDeg + offsetAngle) * WindAndSailingPhysics.DEG_TO_RAD
            proj.active = true
            proj.faction = shooter.record.faction
            proj.shotType = shooter.activeShot
            proj.x = shooter.x + cos(rad) * 14f
            proj.y = shooter.y + sin(rad) * 14f
            proj.vx = cos(rad) * PROJECTILE_SPEED
            proj.vy = sin(rad) * PROJECTILE_SPEED
            proj.life = (shooter.activeShot.optimalRange * 1.18f) / PROJECTILE_SPEED
            proj.damage = baseSalvoDamage / volleyCount.toFloat()
            proj.isRakingEligible = true
            proj.manualLeadBonus = isManualLead
        }

        spawnFx(
            battle = battle,
            kind = "fx_cannon_smoke",
            x = shooter.x + cos(broadsideDeg * WindAndSailingPhysics.DEG_TO_RAD) * 16f,
            y = shooter.y + sin(broadsideDeg * WindAndSailingPhysics.DEG_TO_RAD) * 16f,
            duration = 0.55f,
            scale = 1.0f,
        )

        battle.shotsFired += 1
        val sfx = when (shooter.activeShot) {
            ShotType.ROUND_SHOT -> "broadside_salvo"
            ShotType.CHAIN_SHOT -> "chain_shot_whirr"
            ShotType.GRAPE_SHOT -> "grape_shot_blast"
        }
        events += NavalEvent.PlaySfx(sfx, 0.9f)
        events += NavalEvent.CameraShake(if (shooter.record.shipClass == ShipClass.FRIGATE) 0.25f else 0.40f)
        if (shooter.record.faction == Faction.PLAYER) {
            events += NavalEvent.HapticPulse(22)
        }
        return true
    }

    fun applyShotDamage(
        target: TacticalShipState,
        shotType: ShotType,
        baseDamage: Float,
        isRaking: Boolean,
        manualLeadBonus: Boolean,
        distance: Float,
    ): SubsystemDamageResult {
        val rakeMult = if (isRaking) RAKING_MULTIPLIER else 1.0f
        val leadMult = if (manualLeadBonus) MANUAL_LEAD_BONUS else 1.0f
        val closeGrapeBonus = if (shotType == ShotType.GRAPE_SHOT && distance <= 125f) 1.25f else 1.0f
        val effective = baseDamage * rakeMult * leadMult * closeGrapeBonus

        val hullDmg = effective * shotType.hullMult
        val sailDmg = effective * shotType.sailMult * target.sailTrim.sailHitboxFactor
        val crewDmg = (effective * shotType.crewMult * 0.85f).toInt().coerceAtLeast(if (shotType == ShotType.GRAPE_SHOT) 2 else 0)

        target.record.hull = (target.record.hull - hullDmg).coerceAtLeast(0f)
        target.record.sails = (target.record.sails - sailDmg).coerceAtLeast(0f)
        target.record.crew = (target.record.crew - crewDmg).coerceAtLeast(0)
        return SubsystemDamageResult(hullDmg, sailDmg, crewDmg)
    }

    data class SubsystemDamageResult(
        val hullDamage: Float,
        val sailDamage: Float,
        val crewLoss: Int,
    )

    fun stepBattle(
        battle: TacticalBattleState,
        map: StrategicMapState,
        dt: Float,
        settings: ShoppeSettings,
        rng: SplitMix64,
        events: MutableList<NavalEvent>,
    ): TacticalOutcome? {
        battle.elapsedSeconds += dt
        if (battle.boardingAttemptCooldown > 0f) {
            battle.boardingAttemptCooldown = (battle.boardingAttemptCooldown - dt).coerceAtLeast(0f)
        }

        if (WindAndSailingPhysics.stepWind(
                wind = map.wind,
                dt = dt,
                rng = rng,
                realisticWind = settings.realisticWind,
                variability = map.campaign.windVariability,
            )
        ) {
            events += NavalEvent.PlaySfx("wind_shift_whoosh", 0.7f)
        }

        val playerSq = map.squadrons.firstOrNull { it.id == battle.playerSquadronId }
        val playerOrder = playerSq?.order ?: SquadronOrder.LINE_AHEAD
        val leadPlayer = resolveLeadPlayerShip(battle)

        // Step ships
        for (ship in battle.ships) {
            if (!ship.isAlive) continue
            if (ship.record.faction == Faction.PLAYER) {
                if (ship !== leadPlayer && battle.aiWingmanHelmEnabled && leadPlayer != null) {
                    guideWingman(ship, leadPlayer, playerOrder, battle.ships)
                }
                if (settings.cannonMode == CannonMode.AUTO_FIRE) {
                    tryAutoFireBroadside(battle, ship, isManualLead = false, settings = settings, rng = rng, events = events)
                }
            }
            val wasInIrons = ship.inIrons
            WindAndSailingPhysics.stepTacticalShip(
                ship = ship,
                wind = map.wind,
                dt = dt,
                realisticWind = settings.realisticWind,
                arenaLeft = ARENA_LEFT,
                arenaRight = ARENA_RIGHT,
                arenaBottom = ARENA_BOTTOM,
                arenaTop = ARENA_TOP,
                obstacles = battle.obstacles,
                onShoalDamage = { damagedShip, dmg, isReef ->
                    if (dmg > 0.05f && damagedShip.record.faction == Faction.PLAYER && rng.nextFloat() < 0.08f) {
                        events += NavalEvent.PlaySfx("reef_scrape_crunch", 0.6f)
                        if (isReef) {
                            events += NavalEvent.BannerMessage("${damagedShip.record.shipClass.displayName} struck reef!", true)
                        }
                    }
                },
            )
            if (!wasInIrons && ship.inIrons && ship.record.faction == Faction.PLAYER) {
                events += NavalEvent.PlaySfx("in_irons_flap", 0.75f)
            }
            if (ship.retreating) {
                // Retreat exits battle if near edge
                if (ship.x <= ARENA_LEFT + 28f || ship.x >= ARENA_RIGHT - 28f) {
                    // Ship leaves tactical arena safely
                }
            }
        }

        // Step projectiles
        for (proj in battle.projectiles) {
            if (!proj.active) continue
            proj.x += proj.vx * dt
            proj.y += proj.vy * dt
            proj.life -= dt

            var hitTarget: TacticalShipState? = null
            for (ship in battle.ships) {
                if (!ship.isAlive || ship.record.faction == proj.faction) continue
                val hitR = when (ship.record.shipClass) {
                    ShipClass.FRIGATE -> 20f
                    ShipClass.SHIP_OF_THE_LINE -> 25f
                    ShipClass.FLAGSHIP -> 28f
                    ShipClass.MERCHANT -> 18f
                }
                val dx = ship.x - proj.x
                val dy = ship.y - proj.y
                if (dx * dx + dy * dy <= hitR * hitR) {
                    hitTarget = ship
                    break
                }
            }
            if (hitTarget != null) {
                proj.active = false
                battle.hitsLanded += 1
                val shotHeading = WindAndSailingPhysics.normalizeDegrees(
                    atan2(proj.vy, proj.vx) * WindAndSailingPhysics.RAD_TO_DEG,
                )
                val raking = proj.isRakingEligible && isRakingShot(shotHeading, hitTarget.headingDeg)
                val distFromImpact = 95f
                val wasAlive = hitTarget.record.isAlive
                applyShotDamage(
                    target = hitTarget,
                    shotType = proj.shotType,
                    baseDamage = proj.damage,
                    isRaking = raking,
                    manualLeadBonus = proj.manualLeadBonus,
                    distance = distFromImpact,
                )
                spawnFx(battle, "fx_cannon_smoke", proj.x, proj.y, 0.45f, 0.9f)
                events += NavalEvent.PlaySfx(
                    if (proj.shotType == ShotType.CHAIN_SHOT) "sail_rigging_tear" else "hull_timber_splinter",
                    0.75f,
                )
                if (raking && proj.faction == Faction.PLAYER) {
                    events += NavalEvent.BannerMessage("Raking Broadside! 1.45x")
                }
                if (wasAlive && !hitTarget.record.isAlive) {
                    events += NavalEvent.PlaySfx("ship_sink_groan", 1f)
                    events += NavalEvent.CameraShake(0.6f)
                    if (hitTarget.record.faction == Faction.ENEMY) {
                        map.enemyShipsSunkOrCaptured += 1
                    } else {
                        map.shipsLost += 1
                    }
                }
            } else if (proj.life <= 0f) {
                proj.active = false
                spawnFx(battle, "fx_water_plume", proj.x, proj.y, 0.42f, 0.85f)
                events += NavalEvent.PlaySfx("water_splash_plume", 0.35f)
            }
        }

        // Step FX bursts
        for (fx in battle.fxBursts) {
            if (!fx.active) continue
            fx.age += dt
            if (fx.age >= fx.duration) {
                fx.active = false
            }
        }

        var playerAlive = 0
        var enemyAlive = 0
        for (i in battle.ships.indices) {
            val s = battle.ships[i]
            if (!s.isAlive) continue
            if (s.record.faction == Faction.PLAYER) playerAlive++ else enemyAlive++
        }
        return when {
            enemyAlive == 0 && playerAlive > 0 -> TacticalOutcome.PLAYER_VICTORY
            playerAlive == 0 -> TacticalOutcome.PLAYER_DEFEAT
            else -> null
        }
    }

    fun tryAutoFireBroadside(
        battle: TacticalBattleState,
        ship: TacticalShipState,
        isManualLead: Boolean,
        settings: ShoppeSettings,
        rng: SplitMix64,
        events: MutableList<NavalEvent>,
    ) {
        val range = ship.activeShot.optimalRange
        if (ship.portReload <= 0f) {
            for (i in battle.ships.indices) {
                val s = battle.ships[i]
                if (s.isAlive && s.record.faction != ship.record.faction && isInBroadsideCone(ship, s.x, s.y, true, range)) {
                    fireBroadside(battle, ship, isPort = true, isManualLead = isManualLead, settings = settings, rng = rng, events = events)
                    return
                }
            }
        }
        if (ship.starboardReload <= 0f) {
            for (i in battle.ships.indices) {
                val s = battle.ships[i]
                if (s.isAlive && s.record.faction != ship.record.faction && isInBroadsideCone(ship, s.x, s.y, false, range)) {
                    fireBroadside(battle, ship, isPort = false, isManualLead = isManualLead, settings = settings, rng = rng, events = events)
                    return
                }
            }
        }
    }

    private fun guideWingman(
        ship: TacticalShipState,
        lead: TacticalShipState,
        order: SquadronOrder,
        allShips: List<TacticalShipState>,
    ) {
        var slotIndex = 1
        for (i in allShips.indices) {
            val s = allShips[i]
            if (s === ship) break
            if (s.isAlive && s.record.faction == Faction.PLAYER && s !== lead) {
                slotIndex++
            }
        }
        val leadRad = lead.headingDeg * WindAndSailingPhysics.DEG_TO_RAD
        var targetX = lead.x
        var targetY = lead.y
        when (order) {
            SquadronOrder.LINE_AHEAD -> {
                targetX = lead.x - cos(leadRad) * (64f * slotIndex)
                targetY = lead.y - sin(leadRad) * (64f * slotIndex)
            }
            SquadronOrder.LINE_ABREAST -> {
                val sideRad = (lead.headingDeg + 90f) * WindAndSailingPhysics.DEG_TO_RAD
                val sign = if (slotIndex % 2 == 1) 1f else -1f
                targetX = lead.x + cos(sideRad) * 68f * sign
                targetY = lead.y + sin(sideRad) * 68f * sign
            }
            SquadronOrder.ESCORT -> {
                targetX = lead.x - cos(leadRad) * 48f
                targetY = lead.y + (if (slotIndex % 2 == 1) 48f else -48f)
            }
            SquadronOrder.INTERCEPT -> {
                var nearestEnemy: TacticalShipState? = null
                var bestDistSq = Float.MAX_VALUE
                for (i in allShips.indices) {
                    val s = allShips[i]
                    if (!s.isAlive || s.record.faction != Faction.ENEMY) continue
                    val dx = s.x - ship.x
                    val dy = s.y - ship.y
                    val d2 = dx * dx + dy * dy
                    if (d2 < bestDistSq) {
                        bestDistSq = d2
                        nearestEnemy = s
                    }
                }
                if (nearestEnemy != null) {
                    targetX = nearestEnemy.x
                    targetY = nearestEnemy.y
                }
            }
        }
        val dx = targetX - ship.x
        val dy = targetY - ship.y
        if (dx * dx + dy * dy > 32f * 32f) {
            ship.targetHeadingDeg = WindAndSailingPhysics.normalizeDegrees(
                atan2(dy, dx) * WindAndSailingPhysics.RAD_TO_DEG,
            )
            ship.sailTrim = SailTrim.FULL
        } else {
            ship.targetHeadingDeg = lead.headingDeg
            ship.sailTrim = lead.sailTrim
        }
    }

    fun spawnFx(
        battle: TacticalBattleState,
        kind: String,
        x: Float,
        y: Float,
        duration: Float,
        scale: Float,
    ) {
        val slot = battle.fxBursts.firstOrNull { !it.active } ?: return
        slot.active = true
        slot.kind = kind
        slot.x = x
        slot.y = y
        slot.age = 0f
        slot.duration = duration
        slot.scale = scale
    }

    enum class TacticalOutcome {
        PLAYER_VICTORY,
        PLAYER_DEFEAT,
    }
}
