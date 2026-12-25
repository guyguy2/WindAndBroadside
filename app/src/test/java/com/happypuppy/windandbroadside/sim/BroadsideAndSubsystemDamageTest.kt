package com.happypuppy.windandbroadside.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BroadsideAndSubsystemDamageTest {

    @Test
    fun `round shot focuses hull damage`() {
        val target = TacticalShipState(ShipRecord(1, "Target", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY), 300f, 300f)
        val res = TacticalBroadsideSystem.applyShotDamage(target, ShotType.ROUND_SHOT, 40f, isRaking = false, manualLeadBonus = false, distance = 150f)
        assertEquals(40f, res.hullDamage, 0.01f)
        assertTrue(res.hullDamage > res.sailDamage * 2f)
    }

    @Test
    fun `chain shot deals 1_5x sail rigging damage`() {
        val target = TacticalShipState(ShipRecord(1, "Target", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY), 300f, 300f, sailTrim = SailTrim.FULL)
        val res = TacticalBroadsideSystem.applyShotDamage(target, ShotType.CHAIN_SHOT, 40f, isRaking = false, manualLeadBonus = false, distance = 150f)
        assertEquals(60f, res.sailDamage, 0.01f)
        assertTrue(res.sailDamage > res.hullDamage * 4f)
    }

    @Test
    fun `grape shot deals heavy crew casualties at close range without sinking hull`() {
        val target = TacticalShipState(ShipRecord(1, "Target", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY), 300f, 300f)
        val res = TacticalBroadsideSystem.applyShotDamage(target, ShotType.GRAPE_SHOT, 40f, isRaking = false, manualLeadBonus = false, distance = 90f)
        assertTrue(res.crewLoss >= 50)
        assertTrue(res.hullDamage < 10f)
    }

    @Test
    fun `crossing the T raking shot deals 1_45x multiplier`() {
        assertTrue(TacticalBroadsideSystem.isRakingShot(shotHeadingDeg = 0f, targetHeadingDeg = 0f))
        assertTrue(TacticalBroadsideSystem.isRakingShot(shotHeadingDeg = 180f, targetHeadingDeg = 0f))
        assertFalse(TacticalBroadsideSystem.isRakingShot(shotHeadingDeg = 90f, targetHeadingDeg = 0f))

        val normalTarget = TacticalShipState(ShipRecord(1, "A", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY), 300f, 300f)
        val rakedTarget = TacticalShipState(ShipRecord(2, "B", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY), 300f, 300f)
        val rNormal = TacticalBroadsideSystem.applyShotDamage(normalTarget, ShotType.ROUND_SHOT, 20f, isRaking = false, manualLeadBonus = false, distance = 150f)
        val rRaked = TacticalBroadsideSystem.applyShotDamage(rakedTarget, ShotType.ROUND_SHOT, 20f, isRaking = true, manualLeadBonus = false, distance = 150f)
        assertEquals(rNormal.hullDamage * 1.45f, rRaked.hullDamage, 0.01f)
    }

    @Test
    fun `manual lead fire grants 20 percent bonus over auto fire`() {
        val autoTarget = TacticalShipState(ShipRecord(1, "Auto", ShipClass.FRIGATE, Faction.ENEMY), 300f, 300f)
        val leadTarget = TacticalShipState(ShipRecord(2, "Lead", ShipClass.FRIGATE, Faction.ENEMY), 300f, 300f)
        val rAuto = TacticalBroadsideSystem.applyShotDamage(autoTarget, ShotType.ROUND_SHOT, 20f, isRaking = false, manualLeadBonus = false, distance = 150f)
        val rLead = TacticalBroadsideSystem.applyShotDamage(leadTarget, ShotType.ROUND_SHOT, 20f, isRaking = false, manualLeadBonus = true, distance = 150f)
        assertEquals(rAuto.hullDamage * 1.20f, rLead.hullDamage, 0.01f)
    }

    @Test
    fun `broadside cone detects port and starboard targets accurately`() {
        val shooter = TacticalShipState(ShipRecord(1, "Shooter", ShipClass.FRIGATE, Faction.PLAYER), 300f, 300f, headingDeg = 0f)
        // Port is +90 deg (North, higher Y); Starboard is -90 deg (South, lower Y)
        assertTrue(TacticalBroadsideSystem.isInBroadsideCone(shooter, 300f, 420f, isPort = true, maxRange = 250f))
        assertFalse(TacticalBroadsideSystem.isInBroadsideCone(shooter, 300f, 420f, isPort = false, maxRange = 250f))
        assertTrue(TacticalBroadsideSystem.isInBroadsideCone(shooter, 300f, 180f, isPort = false, maxRange = 250f))
        // Dead ahead is not in broadside cone
        assertFalse(TacticalBroadsideSystem.isInBroadsideCone(shooter, 420f, 300f, isPort = true, maxRange = 250f))
    }

    @Test
    fun `port and starboard broadsides enforce independent reload cooldowns`() {
        val settings = ShoppeSettings(supplyMode = SupplyMode.REALISTIC)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(1), settings)
        val battle = TacticalBroadsideSystem.createBattle(map.squadrons[0], map.squadrons[2], map, SplitMix64(1L))
        val shooter = battle.ships.first { it.record.faction == Faction.PLAYER }
        val events = mutableListOf<NavalEvent>()

        assertTrue(TacticalBroadsideSystem.fireBroadside(battle, shooter, isPort = true, isManualLead = true, settings, SplitMix64(2L), events))
        // Immediate port refire fails, but starboard succeeds
        assertFalse(TacticalBroadsideSystem.fireBroadside(battle, shooter, isPort = true, isManualLead = true, settings, SplitMix64(3L), events))
        assertTrue(TacticalBroadsideSystem.fireBroadside(battle, shooter, isPort = false, isManualLead = true, settings, SplitMix64(4L), events))
    }

    @Test
    fun `grapple eligibility requires close distance and matched relative speed`() {
        val a = TacticalShipState(ShipRecord(1, "A", ShipClass.FRIGATE, Faction.PLAYER), 300f, 300f, vx = 15f, vy = 0f)
        val bCloseSlow = TacticalShipState(ShipRecord(2, "B", ShipClass.FRIGATE, Faction.ENEMY), 330f, 300f, vx = 10f, vy = 0f)
        val bCloseFast = TacticalShipState(ShipRecord(3, "C", ShipClass.FRIGATE, Faction.ENEMY), 330f, 300f, vx = -45f, vy = 0f)
        val bFarSlow = TacticalShipState(ShipRecord(4, "D", ShipClass.FRIGATE, Faction.ENEMY), 420f, 300f, vx = 15f, vy = 0f)

        assertTrue(TacticalBroadsideSystem.canGrapple(a, bCloseSlow))
        assertFalse(TacticalBroadsideSystem.canGrapple(a, bCloseFast))
        assertFalse(TacticalBroadsideSystem.canGrapple(a, bFarSlow))
    }

    @Test
    fun `coastal batteries fire in ADMIRAL_16BIT when enabled and stay silent in CLASSIC_1987`() {
        val admiralSettings = ShoppeSettings(ruleset = Ruleset.ADMIRAL_16BIT, coastalBatteriesEnabled = true)
        val mapA = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(8), admiralSettings)
        val batteryA = mapA.ports.first { it.kind == PortKind.COASTAL_BATTERY }
        val pSqA = mapA.squadrons.first { it.faction == Faction.PLAYER }
        pSqA.x = batteryA.x - 40f
        pSqA.y = batteryA.y
        val hullBeforeA = pSqA.leadShip!!.hull
        StrategicSeaSystem.stepStrategicMap(mapA, 0.1f, admiralSettings, SplitMix64(9L), mutableListOf())
        assertTrue(pSqA.leadShip!!.hull < hullBeforeA)

        val classicSettings = ShoppeSettings(ruleset = Ruleset.CLASSIC_1987, coastalBatteriesEnabled = true)
        val mapC = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(8), classicSettings)
        val batteryC = mapC.ports.first { it.kind == PortKind.COASTAL_BATTERY }
        val pSqC = mapC.squadrons.first { it.faction == Faction.PLAYER }
        pSqC.x = batteryC.x - 40f
        pSqC.y = batteryC.y
        val hullBeforeC = pSqC.leadShip!!.hull
        StrategicSeaSystem.stepStrategicMap(mapC, 0.1f, classicSettings, SplitMix64(9L), mutableListOf())
        assertEquals(hullBeforeC, pSqC.leadShip!!.hull, 0.001f)
    }

    @Test
    fun `furl sail trim reduces sail hitbox exposure`() {
        assertTrue(SailTrim.FURL.sailHitboxFactor < SailTrim.BATTLE.sailHitboxFactor)
        assertTrue(SailTrim.BATTLE.sailHitboxFactor < SailTrim.FULL.sailHitboxFactor)
    }

    @Test
    fun `selecting second friendly ship preserves direct helm and assigns distinct wingman slots`() {
        val settings = ShoppeSettings(realisticWind = false)
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(3), settings)
        val pSq = map.squadrons.first { it.faction == Faction.PLAYER } // 3 ships
        val eSq = map.squadrons.first { it.faction == Faction.ENEMY }
        pSq.order = SquadronOrder.LINE_AHEAD
        val battle = TacticalBroadsideSystem.createBattle(pSq, eSq, map, SplitMix64(42L))
        battle.aiWingmanHelmEnabled = true
        battle.selectedPlayerShipIndex = 1

        val playerShips = battle.ships.filter { it.record.faction == Faction.PLAYER }
        assertEquals(3, playerShips.size)
        val selectedShip = playerShips[1]
        selectedShip.headingDeg = 90f
        selectedShip.targetHeadingDeg = 90f
        selectedShip.sailTrim = SailTrim.FURL

        // Position both wingmen at identical coordinates so distinct slot indices produce distinct target headings
        playerShips[0].x = selectedShip.x + 80f
        playerShips[0].y = selectedShip.y
        playerShips[2].x = selectedShip.x + 80f
        playerShips[2].y = selectedShip.y

        TacticalBroadsideSystem.stepBattle(battle, map, 1f / 60f, settings, SplitMix64(43L), mutableListOf())

        assertEquals(90f, selectedShip.targetHeadingDeg, 0.01f)
        assertEquals(SailTrim.FURL, selectedShip.sailTrim)
        assertTrue(
            "Wingmen must target distinct formation slots (${playerShips[0].targetHeadingDeg} vs ${playerShips[2].targetHeadingDeg})",
            kotlin.math.abs(playerShips[0].targetHeadingDeg - playerShips[2].targetHeadingDeg) > 5f,
        )
    }
}
