package com.happypuppy.windandbroadside.sim

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

object WindAndSailingPhysics {
    const val IN_IRONS_THRESHOLD_DEG = 32f
    const val CLOSE_HAULED_MAX_DEG = 65f
    const val OPTIMAL_REACH_MAX_DEG = 135f
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    fun normalizeDegrees(deg: Float): Float {
        var r = deg % 360f
        if (r < 0f) r += 360f
        return r
    }

    fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
        var diff = (toDeg - fromDeg + 180f) % 360f
        if (diff < 0f) diff += 360f
        return diff - 180f
    }

    /**
     * Angle between a ship's bow heading and the direction the wind is blowing FROM.
     * 0 deg = sailing dead into the wind (IN IRONS); 180 deg = running dead downwind.
     */
    fun angleOffWindDeg(headingDeg: Float, windFromDeg: Float): Float {
        return abs(shortestAngleDeltaDeg(headingDeg, windFromDeg))
    }

    fun classifyWindArc(thetaDeg: Float): WindArcZone {
        val t = thetaDeg.coerceIn(0f, 180f)
        return when {
            t < IN_IRONS_THRESHOLD_DEG -> WindArcZone.IN_IRONS
            t < CLOSE_HAULED_MAX_DEG -> WindArcZone.CLOSE_HAULED
            t <= OPTIMAL_REACH_MAX_DEG -> WindArcZone.OPTIMAL_REACH
            else -> WindArcZone.RUNNING
        }
    }

    fun polarSpeedMultiplier(thetaDeg: Float, realisticWind: Boolean = true): Float {
        if (!realisticWind) return 0.90f
        val t = thetaDeg.coerceIn(0f, 180f)
        return when {
            t < IN_IRONS_THRESHOLD_DEG -> 0f
            t < CLOSE_HAULED_MAX_DEG -> {
                val u = (t - IN_IRONS_THRESHOLD_DEG) / (CLOSE_HAULED_MAX_DEG - IN_IRONS_THRESHOLD_DEG)
                0.55f + (0.78f - 0.55f) * u
            }
            t <= OPTIMAL_REACH_MAX_DEG -> 1.00f
            else -> {
                val u = (t - OPTIMAL_REACH_MAX_DEG) / (180f - OPTIMAL_REACH_MAX_DEG)
                1.00f + (0.82f - 1.00f) * u
            }
        }
    }

    fun sailConditionMultiplier(record: ShipRecord): Float {
        val ratio = (record.sails / record.shipClass.maxSails).coerceIn(0.12f, 1f)
        return 0.25f + 0.75f * ratio
    }

    fun stepWind(
        wind: WindState,
        dt: Float,
        rng: SplitMix64,
        realisticWind: Boolean,
        variability: Float,
    ): Boolean {
        if (!realisticWind) {
            wind.strength = 1.0f
            return false
        }
        wind.shiftTimer -= dt
        if (wind.shiftTimer <= 0f) {
            wind.shiftTimer = rng.nextRange(12f, 22f)
            val maxShift = 18f + 34f * variability.coerceIn(0f, 1f)
            wind.fromDeg = normalizeDegrees(wind.fromDeg + rng.nextRange(-maxShift, maxShift))
            val deltaStrength = rng.nextRange(-0.18f, 0.18f) * (0.4f + variability)
            wind.strength = (wind.strength + deltaStrength).coerceIn(0.60f, 1.40f)
            return true
        }
        return false
    }

    fun stepTacticalShip(
        ship: TacticalShipState,
        wind: WindState,
        dt: Float,
        realisticWind: Boolean,
        arenaLeft: Float,
        arenaRight: Float,
        arenaBottom: Float,
        arenaTop: Float,
        obstacles: List<TacticalObstacle>,
        onShoalDamage: (TacticalShipState, Float, Boolean) -> Unit = { _, _, _ -> },
    ) {
        if (!ship.isAlive) return

        val record = ship.record
        val sc = record.shipClass
        val currentSpeed = sqrt(ship.vx * ship.vx + ship.vy * ship.vy)
        val turnAuthority = (0.45f + 0.55f * (currentSpeed / sc.maxSpeed).coerceIn(0f, 1f)) *
            ship.sailTrim.turnMultiplier
        val maxTurn = sc.turnRateDegPerSec * turnAuthority * dt
        val deltaAngle = shortestAngleDeltaDeg(ship.headingDeg, ship.targetHeadingDeg)
        val appliedTurn = deltaAngle.coerceIn(-maxTurn, maxTurn)
        ship.headingDeg = normalizeDegrees(ship.headingDeg + appliedTurn)

        val theta = angleOffWindDeg(ship.headingDeg, wind.fromDeg)
        val polarMult = polarSpeedMultiplier(theta, realisticWind)
        ship.inIrons = realisticWind && theta < IN_IRONS_THRESHOLD_DEG && ship.sailTrim != SailTrim.FURL
        if (ship.inIrons) {
            ship.inIronsTime += dt
        } else {
            ship.inIronsTime = 0f
        }

        val windScale = if (realisticWind) (0.75f + 0.25f * wind.strength) else 1f
        val targetSpeed = sc.maxSpeed *
            polarMult *
            ship.sailTrim.speedFactor *
            sailConditionMultiplier(record) *
            windScale

        val rad = ship.headingDeg * DEG_TO_RAD
        val dirX = cos(rad)
        val dirY = sin(rad)
        val desiredVx = dirX * targetSpeed
        val desiredVy = dirY * targetSpeed

        // Frame-rate-independent exponential inertia toward target vector
        val accelRate = if (ship.sailTrim == SailTrim.FURL) 1.35f else 1.85f
        val blend = 1f - exp((-accelRate * dt).toDouble()).toFloat()
        ship.vx += (desiredVx - ship.vx) * blend
        ship.vy += (desiredVy - ship.vy) * blend

        if (ship.inIrons) {
            // Downwind drift when stalled in irons so ships are slowly pushed backward/off-wind
            val downwindRad = normalizeDegrees(wind.fromDeg + 180f) * DEG_TO_RAD
            val driftSpeed = 10f * wind.strength
            ship.vx += (cos(downwindRad) * driftSpeed - ship.vx) * (1f - exp((-1.6f * dt).toDouble()).toFloat())
            ship.vy += (sin(downwindRad) * driftSpeed - ship.vy) * (1f - exp((-1.6f * dt).toDouble()).toFloat())
        }

        ship.x += ship.vx * dt
        ship.y += ship.vy * dt

        // Obstacle and draft hazard checks
        for (obs in obstacles) {
            val dx = ship.x - obs.x
            val dy = ship.y - obs.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < obs.radius) {
                when (obs.tileType) {
                    SeaTileType.LAND -> {
                        val nx = if (dist > 0.001f) dx / dist else 1f
                        val ny = if (dist > 0.001f) dy / dist else 0f
                        ship.x = obs.x + nx * (obs.radius + 2f)
                        ship.y = obs.y + ny * (obs.radius + 2f)
                        ship.vx *= 0.25f
                        ship.vy *= 0.25f
                        val dmg = 9f * sc.draftFactor * dt
                        record.hull = (record.hull - dmg).coerceAtLeast(0f)
                        onShoalDamage(ship, dmg, true)
                    }
                    SeaTileType.REEF -> {
                        // Reefs halt momentum and deal heavier draft-scaled hull damage
                        ship.vx *= 0.40f
                        ship.vy *= 0.40f
                        val dmg = 14f * sc.draftFactor * dt
                        record.hull = (record.hull - dmg).coerceAtLeast(0f)
                        onShoalDamage(ship, dmg, true)
                    }
                    SeaTileType.SHOAL -> {
                        val dmg = 7.5f * sc.draftFactor * dt
                        record.hull = (record.hull - dmg).coerceAtLeast(0f)
                        onShoalDamage(ship, dmg, false)
                    }
                    SeaTileType.ROUGH_SEA -> {
                        val dmg = 2.5f * sc.draftFactor * dt
                        record.hull = (record.hull - dmg).coerceAtLeast(0f)
                    }
                    SeaTileType.DEEP_WATER -> Unit
                }
            }
        }

        // Keep inside tactical arena unless explicitly retreating off edge
        if (!ship.retreating) {
            val margin = 20f
            if (ship.x < arenaLeft + margin) {
                ship.x = arenaLeft + margin
                if (ship.vx < 0f) ship.vx = 0f
            } else if (ship.x > arenaRight - margin) {
                ship.x = arenaRight - margin
                if (ship.vx > 0f) ship.vx = 0f
            }
            if (ship.y < arenaBottom + margin) {
                ship.y = arenaBottom + margin
                if (ship.vy < 0f) ship.vy = 0f
            } else if (ship.y > arenaTop - margin) {
                ship.y = arenaTop - margin
                if (ship.vy > 0f) ship.vy = 0f
            }
        }

        // Cooldowns
        if (ship.portReload > 0f) ship.portReload = (ship.portReload - dt).coerceAtLeast(0f)
        if (ship.starboardReload > 0f) ship.starboardReload = (ship.starboardReload - dt).coerceAtLeast(0f)
        ship.wakeTimer += dt
    }
}
