package com.happypuppy.windandbroadside.sim

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object StrategicSeaSystem {
    const val GRID_COLS = 24
    const val GRID_ROWS = 14
    const val CHART_LEFT = 24f
    const val CHART_BOTTOM = 82f
    const val CHART_RIGHT = 936f
    const val CHART_TOP = 468f
    const val TILE_W = (CHART_RIGHT - CHART_LEFT) / GRID_COLS
    const val TILE_H = (CHART_TOP - CHART_BOTTOM) / GRID_ROWS

    const val MAX_SHIPS_PER_SQUADRON = 3
    const val ATTACH_DISTANCE = 48f
    const val ENCOUNTER_RADIUS = 34f
    const val MERCHANT_SPEED_SCALE = 0.24f // Scales tactical u/s into strategic chart u/s cleanly while keeping 0.75x Frigate ratio
    const val PORT_RESUPPLY_AMOUNT = 50
    const val MERCHANT_INTERCEPT_SUPPLY = 35
    const val COASTAL_BATTERY_RANGE = 115f

    fun tileCenterX(col: Int): Float = CHART_LEFT + (col + 0.5f) * TILE_W
    fun tileCenterY(row: Int): Float = CHART_BOTTOM + (row + 0.5f) * TILE_H

    fun colAt(x: Float): Int = ((x - CHART_LEFT) / TILE_W).toInt().coerceIn(0, GRID_COLS - 1)
    fun rowAt(y: Float): Int = ((y - CHART_BOTTOM) / TILE_H).toInt().coerceIn(0, GRID_ROWS - 1)

    fun tileAt(map: StrategicMapState, x: Float, y: Float): SeaTileType {
        val c = colAt(x)
        val r = rowAt(y)
        return map.tiles[r][c]
    }

    fun squadronEffectiveSpeed(
        squadron: SquadronState,
        wind: WindState,
        realisticWind: Boolean,
    ): Float {
        val alive = squadron.ships.filter { it.isAlive }
        if (alive.isEmpty()) return 0f
        var slowest = Float.MAX_VALUE
        for (ship in alive) {
            val sailMult = WindAndSailingPhysics.sailConditionMultiplier(ship)
            val s = ship.shipClass.maxSpeed * sailMult
            if (s < slowest) slowest = s
        }
        val theta = WindAndSailingPhysics.angleOffWindDeg(squadron.headingDeg, wind.fromDeg)
        val polar = WindAndSailingPhysics.polarSpeedMultiplier(theta, realisticWind).coerceAtLeast(0.28f)
        return slowest * polar * MERCHANT_SPEED_SCALE
    }

    fun merchantChartSpeed(): Float = ShipClass.MERCHANT.maxSpeed * MERCHANT_SPEED_SCALE

    fun pathHasDraftHazard(
        map: StrategicMapState,
        squadron: SquadronState,
        destX: Float,
        destY: Float,
    ): Boolean {
        val hasHeavy = squadron.ships.any { it.isAlive && it.shipClass.draftFactor >= 1.0f }
        val steps = 12
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val px = squadron.x + (destX - squadron.x) * t
            val py = squadron.y + (destY - squadron.y) * t
            val tile = tileAt(map, px, py)
            if (tile == SeaTileType.REEF || (hasHeavy && tile == SeaTileType.SHOAL)) {
                return true
            }
        }
        return false
    }

    fun attachSquadrons(
        map: StrategicMapState,
        sourceId: Int,
        targetId: Int,
    ): Boolean {
        if (sourceId == targetId) return false
        val src = map.squadrons.firstOrNull { it.id == sourceId && it.isAlive } ?: return false
        val dst = map.squadrons.firstOrNull { it.id == targetId && it.isAlive } ?: return false
        if (src.faction != dst.faction) return false
        val dx = src.x - dst.x
        val dy = src.y - dst.y
        if (sqrt(dx * dx + dy * dy) > ATTACH_DISTANCE) return false
        val srcAlive = src.ships.filter { it.isAlive }
        val dstAlive = dst.ships.filter { it.isAlive }
        if (srcAlive.size + dstAlive.size > MAX_SHIPS_PER_SQUADRON) return false

        dst.ships.clear()
        dst.ships.addAll(dstAlive)
        dst.ships.addAll(srcAlive)
        map.squadrons.removeAll { it.id == sourceId }
        if (map.selectedSquadronId == sourceId) {
            map.selectedSquadronId = dst.id
        }
        return true
    }

    fun detachShip(
        map: StrategicMapState,
        squadronId: Int,
        shipIndex: Int = -1,
    ): SquadronState? {
        val src = map.squadrons.firstOrNull { it.id == squadronId && it.isAlive } ?: return null
        val alive = src.ships.filter { it.isAlive }
        if (alive.size <= 1) return null
        val idxToSplit = if (shipIndex in alive.indices) shipIndex else alive.lastIndex
        val splitShip = alive[idxToSplit]
        src.ships.remove(splitShip)
        val offsetX = (src.x + 26f).coerceIn(CHART_LEFT + 16f, CHART_RIGHT - 16f)
        val offsetY = (src.y - 18f).coerceIn(CHART_BOTTOM + 16f, CHART_TOP - 16f)
        val spawned = SquadronState(
            id = map.nextId++,
            faction = src.faction,
            x = offsetX,
            y = offsetY,
            headingDeg = src.headingDeg,
            ships = mutableListOf(splitShip),
        )
        map.squadrons.add(spawned)
        return spawned
    }

    fun updateFogOfWar(map: StrategicMapState, fogEnabled: Boolean) {
        if (!fogEnabled) {
            for (r in 0 until GRID_ROWS) {
                for (c in 0 until GRID_COLS) {
                    map.fogVisible[r][c] = true
                    map.fogExplored[r][c] = true
                }
            }
            return
        }
        for (r in 0 until GRID_ROWS) {
            for (c in 0 until GRID_COLS) {
                map.fogVisible[r][c] = false
            }
        }
        val revealCircle = { wx: Float, wy: Float, radiusTiles: Int ->
            val cc = colAt(wx)
            val cr = rowAt(wy)
            val r2 = radiusTiles * radiusTiles
            for (r in (cr - radiusTiles).coerceAtLeast(0)..(cr + radiusTiles).coerceAtMost(GRID_ROWS - 1)) {
                for (c in (cc - radiusTiles).coerceAtLeast(0)..(cc + radiusTiles).coerceAtMost(GRID_COLS - 1)) {
                    val dr = r - cr
                    val dc = c - cc
                    if (dr * dr + dc * dc <= r2) {
                        map.fogVisible[r][c] = true
                        map.fogExplored[r][c] = true
                    }
                }
            }
        }
        for (sq in map.squadrons) {
            if (sq.faction == Faction.PLAYER && sq.isAlive) {
                val bestSight = sq.ships.filter { it.isAlive }.maxOfOrNull { it.shipClass.sightTiles } ?: 4
                revealCircle(sq.x, sq.y, bestSight)
            }
        }
        for (port in map.ports) {
            if (port.owner == Faction.PLAYER) {
                revealCircle(port.x, port.y, 4)
            }
        }
    }

    data class EncounterPair(val playerSquadron: SquadronState, val enemySquadron: SquadronState)

    fun stepStrategicMap(
        map: StrategicMapState,
        dt: Float,
        settings: ShoppeSettings,
        rng: SplitMix64,
        events: MutableList<NavalEvent>,
    ): EncounterPair? {
        map.elapsedSeconds += dt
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

        // Move squadrons along waypoints
        for (sq in map.squadrons) {
            if (!sq.isAlive) continue
            val wx = sq.waypointX
            val wy = sq.waypointY
            if (wx != null && wy != null) {
                val dx = wx - sq.x
                val dy = wy - sq.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist <= 6f) {
                    sq.waypointX = null
                    sq.waypointY = null
                } else {
                    val targetHeading = WindAndSailingPhysics.normalizeDegrees(
                        atan2(dy, dx) * WindAndSailingPhysics.RAD_TO_DEG,
                    )
                    sq.headingDeg = targetHeading
                    val spd = squadronEffectiveSpeed(sq, map.wind, settings.realisticWind)
                    val step = minOf(dist, spd * dt)
                    val nx = sq.x + (dx / dist) * step
                    val ny = sq.y + (dy / dist) * step
                    if (tileAt(map, nx, ny) != SeaTileType.LAND) {
                        sq.x = nx.coerceIn(CHART_LEFT + 12f, CHART_RIGHT - 12f)
                        sq.y = ny.coerceIn(CHART_BOTTOM + 12f, CHART_TOP - 12f)
                    } else {
                        // Slide along coast if blocked
                        if (tileAt(map, nx, sq.y) != SeaTileType.LAND) {
                            sq.x = nx
                        } else if (tileAt(map, sq.x, ny) != SeaTileType.LAND) {
                            sq.y = ny
                        } else {
                            sq.waypointX = null
                            sq.waypointY = null
                        }
                    }
                }
            }

            // Draft-scaled shoal / reef / rough water attrition
            val tile = tileAt(map, sq.x, sq.y)
            if (tile == SeaTileType.SHOAL || tile == SeaTileType.REEF || tile == SeaTileType.ROUGH_SEA) {
                val baseRate = when (tile) {
                    SeaTileType.SHOAL -> 1.8f
                    SeaTileType.REEF -> 3.6f
                    SeaTileType.ROUGH_SEA -> 0.8f
                    else -> 0f
                }
                for (ship in sq.ships) {
                    if (!ship.isAlive) continue
                    val dmg = baseRate * ship.shipClass.draftFactor * dt
                    ship.hull = (ship.hull - dmg).coerceAtLeast(0f)
                }
            }
        }

        // Merchant spawning & convoy economy (0.75x undamaged Frigate speed)
        if (settings.supplyMode == SupplyMode.REALISTIC) {
            map.merchantSpawnTimer -= dt
            if (map.merchantSpawnTimer <= 0f) {
                map.merchantSpawnTimer = map.campaign.merchantIntervalSec
                spawnMerchantForFaction(map, Faction.PLAYER, rng)
                spawnMerchantForFaction(map, Faction.ENEMY, rng)
            }
        }
        stepMerchants(map, dt, settings, events)

        // Port repair, supply, crown capture, and optional coastal batteries
        stepPorts(map, dt, settings, events)

        // Prune dead squadrons
        val beforePlayer = map.squadrons.count { it.faction == Faction.PLAYER && it.isAlive }
        map.squadrons.removeAll { !it.isAlive }
        val afterPlayer = map.squadrons.count { it.faction == Faction.PLAYER && it.isAlive }
        if (afterPlayer < beforePlayer) {
            map.shipsLost += (beforePlayer - afterPlayer)
        }

        updateFogOfWar(map, settings.fogOfWar)

        // Check squadron-to-squadron tactical encounter
        for (p in map.squadrons) {
            if (p.faction != Faction.PLAYER || !p.isAlive) continue
            for (e in map.squadrons) {
                if (e.faction != Faction.ENEMY || !e.isAlive) continue
                val dx = p.x - e.x
                val dy = p.y - e.y
                if (sqrt(dx * dx + dy * dy) <= ENCOUNTER_RADIUS) {
                    return EncounterPair(p, e)
                }
            }
        }
        return null
    }

    fun spawnMerchantForFaction(map: StrategicMapState, faction: Faction, rng: SplitMix64): MerchantShipState? {
        val activeForFaction = map.merchants.count { it.alive && it.faction == faction }
        if (activeForFaction >= 3) return null
        val targetPorts = map.ports.filter {
            it.owner == faction && (it.kind == PortKind.REPAIR_PORT || it.kind == PortKind.SUPPLY_PORT)
        }
        val destination = if (targetPorts.isNotEmpty()) {
            targetPorts[rng.nextInt(targetPorts.size)]
        } else {
            map.ports.firstOrNull { it.owner == faction }
        } ?: return null

        val spawnX = if (faction == Faction.PLAYER) CHART_LEFT + 14f else CHART_RIGHT - 14f
        val spawnY = rng.nextRange(CHART_BOTTOM + 36f, CHART_TOP - 36f)
        val heading = WindAndSailingPhysics.normalizeDegrees(
            atan2(destination.y - spawnY, destination.x - spawnX) * WindAndSailingPhysics.RAD_TO_DEG,
        )
        val merchant = MerchantShipState(
            id = map.nextId++,
            faction = faction,
            x = spawnX,
            y = spawnY,
            headingDeg = heading,
            targetPortId = destination.id,
        )
        map.merchants.add(merchant)
        return merchant
    }

    private fun stepMerchants(
        map: StrategicMapState,
        dt: Float,
        settings: ShoppeSettings,
        events: MutableList<NavalEvent>,
    ) {
        val mSpeed = merchantChartSpeed()
        for (m in map.merchants) {
            if (!m.alive) continue
            val dest = map.ports.firstOrNull { it.id == m.targetPortId }
            if (dest == null || dest.owner != m.faction) {
                m.alive = false
                continue
            }
            val dx = dest.x - m.x
            val dy = dest.y - m.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist <= 18f) {
                m.alive = false
                if (settings.supplyMode == SupplyMode.REALISTIC) {
                    dest.stock = (dest.stock + PORT_RESUPPLY_AMOUNT).coerceAtMost(250)
                }
                if (m.faction == Faction.PLAYER) {
                    events += NavalEvent.PlaySfx("merchant_supply_chime", 0.7f)
                }
                continue
            }
            m.headingDeg = WindAndSailingPhysics.normalizeDegrees(atan2(dy, dx) * WindAndSailingPhysics.RAD_TO_DEG)
            m.x += (dx / dist) * mSpeed * dt
            m.y += (dy / dist) * mSpeed * dt

            // Warship raiding interception
            for (sq in map.squadrons) {
                if (!sq.isAlive || sq.faction == m.faction) continue
                val sdx = sq.x - m.x
                val sdy = sq.y - m.y
                if (sqrt(sdx * sdx + sdy * sdy) <= 24f) {
                    m.alive = false
                    for (s in sq.ships) {
                        if (s.isAlive) {
                            s.ammo = (s.ammo + MERCHANT_INTERCEPT_SUPPLY / sq.ships.size)
                                .coerceAtMost(s.shipClass.maxAmmo)
                        }
                    }
                    if (sq.faction == Faction.PLAYER) {
                        map.merchantsIntercepted += 1
                        events += NavalEvent.PlaySfx("merchant_supply_chime", 0.9f)
                        events += NavalEvent.BannerMessage("Enemy Merchant raided! +Ammo")
                    }
                    break
                }
            }
        }
        map.merchants.removeAll { !it.alive }
    }

    private fun stepPorts(
        map: StrategicMapState,
        dt: Float,
        settings: ShoppeSettings,
        events: MutableList<NavalEvent>,
    ) {
        val batteriesActive = if (map.campaign.isCustom) {
            settings.coastalBatteriesEnabled
        } else {
            settings.ruleset == Ruleset.ADMIRAL_16BIT && settings.coastalBatteriesEnabled
        }
        for (port in map.ports) {
            if (port.fireCooldown > 0f) port.fireCooldown = (port.fireCooldown - dt).coerceAtLeast(0f)

            if (port.kind == PortKind.COASTAL_BATTERY && batteriesActive) {
                val target = map.squadrons.firstOrNull { sq ->
                    sq.isAlive && sq.faction != port.owner &&
                        distSq(sq.x, sq.y, port.x, port.y) <= COASTAL_BATTERY_RANGE * COASTAL_BATTERY_RANGE
                }
                if (target != null && port.fireCooldown <= 0f) {
                    port.fireCooldown = 4.5f
                    target.leadShip?.let { lead ->
                        lead.hull = (lead.hull - 8f).coerceAtLeast(0f)
                    }
                    events += NavalEvent.PlaySfx("coastal_battery_boom", 0.8f)
                }
                continue
            }

            // Friendly repair & supply when docked
            val dockedFriendly = map.squadrons.filter {
                it.isAlive && it.faction == port.owner && distSq(it.x, it.y, port.x, port.y) <= 28f * 28f
            }
            for (sq in dockedFriendly) {
                for (ship in sq.ships) {
                    if (!ship.isAlive) continue
                    val canRepair = port.kind == PortKind.REPAIR_PORT ||
                        port.kind == PortKind.WHITE_CROWN ||
                        port.kind == PortKind.BLACK_CROWN
                    val canSupply = port.kind == PortKind.SUPPLY_PORT ||
                        port.kind == PortKind.WHITE_CROWN ||
                        port.kind == PortKind.BLACK_CROWN
                    val hasStock = settings.supplyMode == SupplyMode.UNLIMITED || port.stock > 0

                    if (canRepair && hasStock && (ship.hull < ship.maxHullScaled || ship.sails < ship.shipClass.maxSails)) {
                        val beforeHull = ship.hull
                        ship.hull = (ship.hull + 8f * dt).coerceAtMost(ship.maxHullScaled)
                        ship.sails = (ship.sails + 10f * dt).coerceAtMost(ship.shipClass.maxSails)
                        if (settings.supplyMode == SupplyMode.REALISTIC && ship.hull > beforeHull && (map.elapsedSeconds % 1f) < dt) {
                            port.stock = (port.stock - 1).coerceAtLeast(0)
                            if (port.owner == Faction.PLAYER) events += NavalEvent.PlaySfx("repair_hammer_clink", 0.5f)
                        }
                    }
                    if (canSupply && hasStock && ship.ammo < ship.shipClass.maxAmmo) {
                        ship.ammo = ship.shipClass.maxAmmo
                        if (settings.supplyMode == SupplyMode.REALISTIC) {
                            port.stock = (port.stock - 5).coerceAtLeast(0)
                        }
                    }
                }
            }

            // Crown / Port capture when enemy squadron stands on port with no friendly defender nearby
            if (port.kind != PortKind.COASTAL_BATTERY) {
                val attacker = map.squadrons.firstOrNull {
                    it.isAlive && it.faction != port.owner && distSq(it.x, it.y, port.x, port.y) <= 22f * 22f
                }
                val defenderNearby = map.squadrons.any {
                    it.isAlive && it.faction == port.owner && distSq(it.x, it.y, port.x, port.y) <= 44f * 44f
                }
                if (attacker != null && !defenderNearby) {
                    port.owner = attacker.faction
                    if (port.kind == PortKind.BLACK_CROWN && attacker.faction == Faction.PLAYER) {
                        port.kind = PortKind.WHITE_CROWN
                        events += NavalEvent.PlaySfx("crown_captured_bell", 1f)
                        events += NavalEvent.BannerMessage("${port.name} captured!")
                    } else if (port.kind == PortKind.WHITE_CROWN && attacker.faction == Faction.ENEMY) {
                        port.kind = PortKind.BLACK_CROWN
                        events += NavalEvent.PlaySfx("defeat_bell", 1f)
                    }
                }
            }
        }
    }

    fun distSq(ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = ax - bx
        val dy = ay - by
        return dx * dx + dy * dy
    }
}
