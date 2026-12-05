package com.happypuppy.windandbroadside.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MerchantAndSupplyEconomyTest {

    @Test
    fun `merchant speed is strictly 0_75x undamaged frigate speed`() {
        assertEquals(ShipClass.FRIGATE.maxSpeed * 0.75f, ShipClass.MERCHANT.maxSpeed, 0.001f)
        val frigBase = ShipClass.FRIGATE.maxSpeed * StrategicSeaSystem.MERCHANT_SPEED_SCALE
        assertEquals(frigBase * 0.75f, StrategicSeaSystem.merchantChartSpeed(), 0.001f)
    }

    @Test
    fun `merchant arrival adds 50 stock to destination port in realistic supply mode`() {
        val settings = ShoppeSettings(supplyMode = SupplyMode.REALISTIC, fogOfWar = false)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(1), settings)
        val supplyPort = map.ports.first { it.owner == Faction.PLAYER && it.kind == PortKind.SUPPLY_PORT }
        supplyPort.stock = 20
        map.merchants.add(
            MerchantShipState(
                id = 999,
                faction = Faction.PLAYER,
                x = supplyPort.x - 4f,
                y = supplyPort.y,
                headingDeg = 0f,
                targetPortId = supplyPort.id,
            ),
        )
        val events = mutableListOf<NavalEvent>()
        StrategicSeaSystem.stepStrategicMap(map, 0.05f, settings, SplitMix64(1L), events)
        assertEquals(70, supplyPort.stock)
    }

    @Test
    fun `intercepting enemy merchant destroys convoy and boosts raider ammo`() {
        val settings = ShoppeSettings(supplyMode = SupplyMode.REALISTIC, fogOfWar = false)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(6), settings)
        val raider = map.squadrons.first { it.faction == Faction.PLAYER }
        raider.ships.first().ammo = 5
        val enemySupply = map.ports.first { it.owner == Faction.ENEMY && it.kind == PortKind.SUPPLY_PORT }
        val stockBefore = enemySupply.stock
        map.merchants.add(
            MerchantShipState(
                id = 888,
                faction = Faction.ENEMY,
                x = raider.x + 6f,
                y = raider.y,
                headingDeg = 180f,
                targetPortId = enemySupply.id,
            ),
        )
        StrategicSeaSystem.stepStrategicMap(map, 0.05f, settings, SplitMix64(2L), mutableListOf())
        assertEquals(1, map.merchantsIntercepted)
        assertTrue(raider.ships.first().ammo > 5)
        assertEquals(stockBefore, enemySupply.stock)
    }

    @Test
    fun `unlimited supply mode refills ships even when port stock is zero`() {
        val settings = ShoppeSettings(supplyMode = SupplyMode.UNLIMITED, fogOfWar = false)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(1), settings)
        val supplyPort = map.ports.first { it.owner == Faction.PLAYER && it.kind == PortKind.SUPPLY_PORT }
        supplyPort.stock = 0
        val playerSq = map.squadrons.first { it.faction == Faction.PLAYER }
        playerSq.x = supplyPort.x
        playerSq.y = supplyPort.y
        playerSq.ships.first().ammo = 0

        StrategicSeaSystem.stepStrategicMap(map, 0.05f, settings, SplitMix64(3L), mutableListOf())
        assertEquals(playerSq.ships.first().shipClass.maxAmmo, playerSq.ships.first().ammo)
    }

    @Test
    fun `repair port restores hull and sails when docked`() {
        val settings = ShoppeSettings(supplyMode = SupplyMode.REALISTIC, fogOfWar = false)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(1), settings)
        val repairPort = map.ports.first { it.owner == Faction.PLAYER && it.kind == PortKind.REPAIR_PORT }
        val sq = map.squadrons.first { it.faction == Faction.PLAYER }
        sq.x = repairPort.x
        sq.y = repairPort.y
        sq.ships.first().hull = 40f
        sq.ships.first().sails = 30f

        StrategicSeaSystem.stepStrategicMap(map, 0.5f, settings, SplitMix64(4L), mutableListOf())
        assertTrue(sq.ships.first().hull > 40f)
        assertTrue(sq.ships.first().sails > 30f)
    }

    @Test
    fun `white crown repairs and supplies simultaneously`() {
        val settings = ShoppeSettings(supplyMode = SupplyMode.REALISTIC, fogOfWar = false)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(1), settings)
        val whiteCrown = map.ports.first { it.kind == PortKind.WHITE_CROWN }
        val sq = map.squadrons.first { it.faction == Faction.PLAYER }
        sq.x = whiteCrown.x
        sq.y = whiteCrown.y
        sq.ships.first().hull = 50f
        sq.ships.first().ammo = 2

        StrategicSeaSystem.stepStrategicMap(map, 0.25f, settings, SplitMix64(5L), mutableListOf())
        assertTrue(sq.ships.first().hull > 50f)
        assertEquals(sq.ships.first().shipClass.maxAmmo, sq.ships.first().ammo)
    }

    @Test
    fun `attach squadrons enforces max 3 ships limit and detach splits cleanly`() {
        val settings = ShoppeSettings()
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(1), settings)
        val sq1 = map.squadrons[0] // 2 ships
        val sq2 = map.squadrons[1] // 1 ship
        sq2.x = sq1.x + 12f
        sq2.y = sq1.y
        assertTrue(StrategicSeaSystem.attachSquadrons(map, sq2.id, sq1.id))
        assertEquals(3, sq1.ships.size)

        // Adding a 4th ship via extra squadron must fail
        val sqExtra = SquadronState(
            id = 777,
            faction = Faction.PLAYER,
            x = sq1.x + 10f,
            y = sq1.y,
            ships = mutableListOf(ShipRecord(900, "Extra", ShipClass.FRIGATE, Faction.PLAYER)),
        )
        map.squadrons.add(sqExtra)
        assertFalse(StrategicSeaSystem.attachSquadrons(map, sqExtra.id, sq1.id))

        // Detach splits back to <= 3
        val detached = StrategicSeaSystem.detachShip(map, sq1.id)
        assertNotNull(detached)
        assertEquals(2, sq1.ships.size)
        assertEquals(1, detached!!.ships.size)
    }

    @Test
    fun `squadron speed is limited by its slowest vessel`() {
        val fastOnly = SquadronState(
            id = 1,
            faction = Faction.PLAYER,
            x = 100f,
            y = 100f,
            headingDeg = 0f,
            ships = mutableListOf(ShipRecord(1, "F", ShipClass.FRIGATE, Faction.PLAYER)),
        )
        val mixed = SquadronState(
            id = 2,
            faction = Faction.PLAYER,
            x = 100f,
            y = 100f,
            headingDeg = 0f,
            ships = mutableListOf(
                ShipRecord(2, "F", ShipClass.FRIGATE, Faction.PLAYER),
                ShipRecord(3, "Flag", ShipClass.FLAGSHIP, Faction.PLAYER),
            ),
        )
        val wind = WindState(fromDeg = 90f)
        val sFast = StrategicSeaSystem.squadronEffectiveSpeed(fastOnly, wind, realisticWind = true)
        val sMixed = StrategicSeaSystem.squadronEffectiveSpeed(mixed, wind, realisticWind = true)
        assertTrue(sFast > sMixed)
    }

    @Test
    fun `fog of war grants frigate greater sight radius than ship of the line`() {
        assertTrue(ShipClass.FRIGATE.sightTiles > ShipClass.SHIP_OF_THE_LINE.sightTiles)
        val settings = ShoppeSettings(fogOfWar = true)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(2), settings)
        // Put a lone Ship of the Line vs Frigate on separate maps at center
        val solMap = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(2), settings)
        solMap.ports.clear()
        solMap.squadrons.clear()
        solMap.squadrons.add(
            SquadronState(1, Faction.PLAYER, StrategicSeaSystem.tileCenterX(12), StrategicSeaSystem.tileCenterY(7), ships = mutableListOf(ShipRecord(1, "SOL", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER))),
        )
        StrategicSeaSystem.updateFogOfWar(solMap, fogEnabled = true)
        val solVisible = solMap.fogVisible.sumOf { row -> row.count { it } }

        map.ports.clear()
        map.squadrons.clear()
        map.squadrons.add(
            SquadronState(2, Faction.PLAYER, StrategicSeaSystem.tileCenterX(12), StrategicSeaSystem.tileCenterY(7), ships = mutableListOf(ShipRecord(2, "Frig", ShipClass.FRIGATE, Faction.PLAYER))),
        )
        StrategicSeaSystem.updateFogOfWar(map, fogEnabled = true)
        val frigVisible = map.fogVisible.sumOf { row -> row.count { it } }
        assertTrue("Frigate visible ($frigVisible) > SOL visible ($solVisible)", frigVisible > solVisible)
    }

    @Test
    fun `no ship construction exists during strategic campaign steps`() {
        val settings = ShoppeSettings(supplyMode = SupplyMode.UNLIMITED)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(1), settings)
        val initialPlayerShips = map.squadrons.filter { it.faction == Faction.PLAYER }.sumOf { it.ships.size }
        repeat(120) {
            StrategicSeaSystem.stepStrategicMap(map, 0.25f, settings, SplitMix64(11L), mutableListOf())
        }
        val finalPlayerShips = map.squadrons.filter { it.faction == Faction.PLAYER }.sumOf { it.ships.size }
        assertEquals(initialPlayerShips, finalPlayerShips)
        assertNull(StrategicSeaSystem.detachShip(map, 99999))
    }
}
