package com.happypuppy.windandbroadside.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdmiralAiAndCampaignFairnessTest {

    @Test
    fun `all six admirals are ordered easiest to hardest with distinct profiles`() {
        val admirals = AdmiralId.entries
        assertEquals(6, admirals.size)
        for (i in 0 until admirals.size - 1) {
            assertTrue(admirals[i].difficulty < admirals[i + 1].difficulty)
        }
        val profiles = admirals.map { AdmiralAiSystem.profileFor(it) }
        assertTrue(profiles.first().erraticFlipChance > profiles.last().erraticFlipChance)
        assertTrue(profiles.last().weatherGaugeWeight > profiles.first().weatherGaugeWeight)
    }

    @Test
    fun `blackbeard profile prioritizes merchant raiding and boarding`() {
        val bb = AdmiralAiSystem.profileFor(AdmiralId.BLACKBEARD)
        assertTrue(bb.merchantRaidPriority >= 0.90f)
        assertTrue(bb.boardingPreference >= 0.85f)
        assertEquals(ShotType.CHAIN_SHOT, bb.preferredShot)
    }

    @Test
    fun `nelson and tromp strongly value weather gauge and shoal caution`() {
        val tromp = AdmiralAiSystem.profileFor(AdmiralId.MAARTEN_TROMP)
        val nelson = AdmiralAiSystem.profileFor(AdmiralId.HORATIO_NELSON)
        assertTrue(tromp.weatherGaugeWeight > 0.85f)
        assertTrue(nelson.weatherGaugeWeight > 0.95f)
        assertTrue(nelson.shoalCaution > 0.90f)
        assertTrue(nelson.rakingPriority > 0.90f)
    }

    @Test
    fun `john paul jones exhibits highest boarding aggression`() {
        val jpj = AdmiralAiSystem.profileFor(AdmiralId.JOHN_PAUL_JONES)
        assertEquals(ShotType.GRAPE_SHOT, jpj.preferredShot)
        assertTrue(jpj.boardingPreference >= 0.95f)
    }

    @Test
    fun `medina sidonia prioritizes defensive formation discipline`() {
        val medina = AdmiralAiSystem.profileFor(AdmiralId.MEDINA_SIDONIA)
        assertTrue(medina.formationDiscipline >= 0.90f)
    }

    @Test
    fun `all 10 campaigns load cleanly and have BFS navigable paths to black crown`() {
        assertEquals(10, SeaCampaignCatalog.CAMPAIGNS.size)
        val settings = ShoppeSettings()
        for (def in SeaCampaignCatalog.CAMPAIGNS) {
            val map = SeaCampaignCatalog.buildStrategicMap(def, settings)
            val white = map.ports.first { it.kind == PortKind.WHITE_CROWN }
            val black = map.ports.first { it.kind == PortKind.BLACK_CROWN }
            assertTrue(
                "Campaign ${def.id} (${def.title}) lacks navigable water path",
                SeaCampaignCatalog.hasNavigableWaterPath(map.tiles, white.tileCol, white.tileRow, black.tileCol, black.tileRow),
            )
            assertTrue(map.squadrons.any { it.faction == Faction.PLAYER && it.isAlive })
            assertTrue(map.squadrons.any { it.faction == Faction.ENEMY && it.isAlive })
        }
    }

    @Test
    fun `campaign 10 North Sea Chase includes enemy dreadnought flagship`() {
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(10), ShoppeSettings())
        val dreadnought = map.squadrons
            .flatMap { it.ships }
            .firstOrNull { it.isDreadnought }
        assertTrue(dreadnought != null && dreadnought.maxHullScaled > ShipClass.FLAGSHIP.maxHull)
    }

    @Test
    fun `custom sea generator is deterministic for identical seeds`() {
        val cfg = CustomSeaConfig(seed = 7777L, admiral = AdmiralId.HORATIO_NELSON, islandDensity = 0.25f)
        val def1 = SeaCampaignCatalog.generateCustomCampaign(cfg)
        val def2 = SeaCampaignCatalog.generateCustomCampaign(cfg)
        val map1 = SeaCampaignCatalog.buildStrategicMap(def1, ShoppeSettings())
        val map2 = SeaCampaignCatalog.buildStrategicMap(def2, ShoppeSettings())

        for (r in 0 until StrategicSeaSystem.GRID_ROWS) {
            for (c in 0 until StrategicSeaSystem.GRID_COLS) {
                assertEquals(map1.tiles[r][c], map2.tiles[r][c])
            }
        }
    }

    @Test
    fun `custom sea generator produces different maps across distinct seeds and guarantees pathing`() {
        val seeds = listOf(101L, 202L, 303L, 404L, 505L, 606L, 707L, 808L, 909L, 1805L)
        var diffFound = false
        var prevGrid: Array<Array<SeaTileType>>? = null
        for (seed in seeds) {
            val def = SeaCampaignCatalog.generateCustomCampaign(CustomSeaConfig(seed = seed, islandDensity = 0.30f))
            val map = SeaCampaignCatalog.buildStrategicMap(def, ShoppeSettings())
            val white = map.ports.first { it.kind == PortKind.WHITE_CROWN }
            val black = map.ports.first { it.kind == PortKind.BLACK_CROWN }
            assertTrue(
                "Seed $seed lacked navigable path",
                SeaCampaignCatalog.hasNavigableWaterPath(map.tiles, white.tileCol, white.tileRow, black.tileCol, black.tileRow),
            )
            if (prevGrid != null) {
                outer@ for (r in 0 until StrategicSeaSystem.GRID_ROWS) {
                    for (c in 0 until StrategicSeaSystem.GRID_COLS) {
                        if (prevGrid!![r][c] != map.tiles[r][c]) {
                            diffFound = true
                            break@outer
                        }
                    }
                }
            }
            prevGrid = map.tiles
        }
        assertTrue(diffFound)
    }

    @Test
    fun `strategic ai steers blackbeard toward player merchant ships`() {
        val settings = ShoppeSettings(supplyMode = SupplyMode.REALISTIC, fogOfWar = false)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(2), settings)
        val m = StrategicSeaSystem.spawnMerchantForFaction(map, Faction.PLAYER, SplitMix64(5L))!!
        val enemy = map.squadrons.first { it.faction == Faction.ENEMY }
        enemy.aiRoleTimer = 0f

        AdmiralAiSystem.updateStrategicAi(map, 0.1f, SplitMix64(6L))
        assertEquals(m.x, enemy.waypointX!!, 0.01f)
        assertEquals(m.y, enemy.waypointY!!, 0.01f)
    }

    @Test
    fun `tactical ai avoids in irons stall for disciplined admirals`() {
        val settings = ShoppeSettings(realisticWind = true)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(7), settings) // Nelson
        map.wind.fromDeg = 90f
        val battle = TacticalBroadsideSystem.createBattle(map.squadrons[0], map.squadrons[2], map, SplitMix64(1L))
        AdmiralAiSystem.updateTacticalAi(battle, map, settings, SplitMix64(2L), mutableListOf())
        val nelsonShip = battle.ships.first { it.record.faction == Faction.ENEMY }
        val theta = WindAndSailingPhysics.angleOffWindDeg(nelsonShip.targetHeadingDeg, map.wind.fromDeg)
        assertNotEquals(WindArcZone.IN_IRONS, WindAndSailingPhysics.classifyWindArc(theta))
    }

    @Test
    fun `custom sea toggles override global shoppe settings for supply, fog, and batteries`() {
        // Global settings opposite of Custom Sea toggles
        val save = NavalSaveData(
            unlockedCampaign = 1,
            settings = ShoppeSettings(
                ruleset = Ruleset.CLASSIC_1987,
                supplyMode = SupplyMode.REALISTIC,
                fogOfWar = true,
                coastalBatteriesEnabled = false,
            ),
        )
        val engine = NavalEngine(initialSave = save, seed = 555L)
        engine.customConfig = CustomSeaConfig(
            seed = 555L,
            supplyMode = SupplyMode.UNLIMITED,
            fogOfWar = false,
            coastalBatteries = true,
        )
        engine.startCustomSea()
        val map = engine.strategicMap!!

        // Fog of War OFF in Custom Sea must reveal the entire map despite global fogOfWar = true
        assertTrue("Custom Sea fogOfWar=false should reveal all tiles", map.fogVisible.all { row -> row.all { it } })

        // Supply UNLIMITED in Custom Sea must refill ammo even at 0 port stock despite global supplyMode = REALISTIC
        val supplyPort = map.ports.first { it.owner == Faction.PLAYER && it.kind == PortKind.SUPPLY_PORT }
        supplyPort.stock = 0
        val playerSq = map.squadrons.first { it.faction == Faction.PLAYER }
        playerSq.x = supplyPort.x
        playerSq.y = supplyPort.y
        playerSq.ships.first().ammo = 0

        // Coastal Batteries ON in Custom Sea must fire despite global coastalBatteriesEnabled = false & CLASSIC_1987
        val battery = map.ports.first { it.kind == PortKind.COASTAL_BATTERY }
        val scoutSq = map.squadrons.last { it.faction == Faction.PLAYER }
        scoutSq.x = battery.x - 40f
        scoutSq.y = battery.y
        val scoutHullBefore = scoutSq.leadShip!!.hull

        engine.step(0.05f)

        assertEquals(
            "Custom Sea UNLIMITED supply should refill ammo at 0 port stock",
            playerSq.ships.first().shipClass.maxAmmo,
            playerSq.ships.first().ammo,
        )
        assertTrue(
            "Custom Sea coastalBatteries=true should fire even when global toggle is false",
            scoutSq.leadShip!!.hull < scoutHullBefore,
        )
    }

    @Test
    fun `winning custom sea does not unlock or launch locked campaign 2`() {
        val engine = NavalEngine(initialSave = NavalSaveData(unlockedCampaign = 1), seed = 556L)
        engine.startCustomSea()
        val map = engine.strategicMap!!
        for (sq in map.squadrons.filter { it.faction == Faction.ENEMY }) {
            for (s in sq.ships) {
                s.hull = 0f
            }
        }
        engine.step(0.05f)
        assertEquals(GamePhase.VICTORY, engine.phase)
        assertEquals(1, engine.saveData.unlockedCampaign)

        engine.advanceAfterOutcome()
        assertEquals(GamePhase.CUSTOM_GENERATOR, engine.phase)
        assertEquals(1, engine.saveData.unlockedCampaign)
    }
}
