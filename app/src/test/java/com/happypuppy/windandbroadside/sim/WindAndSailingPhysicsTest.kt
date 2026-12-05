package com.happypuppy.windandbroadside.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindAndSailingPhysicsTest {

    @Test
    fun `angleOffWindDeg treats heading directly into wind as zero`() {
        assertEquals(0f, WindAndSailingPhysics.angleOffWindDeg(90f, 90f), 0.01f)
        assertEquals(180f, WindAndSailingPhysics.angleOffWindDeg(270f, 90f), 0.01f)
        assertEquals(90f, WindAndSailingPhysics.angleOffWindDeg(0f, 90f), 0.01f)
    }

    @Test
    fun `polar curve classifies all four wind arc zones accurately`() {
        assertEquals(WindArcZone.IN_IRONS, WindAndSailingPhysics.classifyWindArc(0f))
        assertEquals(WindArcZone.IN_IRONS, WindAndSailingPhysics.classifyWindArc(31.9f))
        assertEquals(WindArcZone.CLOSE_HAULED, WindAndSailingPhysics.classifyWindArc(32f))
        assertEquals(WindArcZone.CLOSE_HAULED, WindAndSailingPhysics.classifyWindArc(64.9f))
        assertEquals(WindArcZone.OPTIMAL_REACH, WindAndSailingPhysics.classifyWindArc(65f))
        assertEquals(WindArcZone.OPTIMAL_REACH, WindAndSailingPhysics.classifyWindArc(135f))
        assertEquals(WindArcZone.RUNNING, WindAndSailingPhysics.classifyWindArc(136f))
        assertEquals(WindArcZone.RUNNING, WindAndSailingPhysics.classifyWindArc(180f))
    }

    @Test
    fun `in irons produces zero forward polar thrust`() {
        assertEquals(0f, WindAndSailingPhysics.polarSpeedMultiplier(10f, realisticWind = true), 0.001f)
        assertEquals(0f, WindAndSailingPhysics.polarSpeedMultiplier(31f, realisticWind = true), 0.001f)
    }

    @Test
    fun `beam and broad reach yield peak 1_0x speed while running downwind yields 0_82x`() {
        assertEquals(1.00f, WindAndSailingPhysics.polarSpeedMultiplier(90f, realisticWind = true), 0.001f)
        assertEquals(1.00f, WindAndSailingPhysics.polarSpeedMultiplier(135f, realisticWind = true), 0.001f)
        assertEquals(0.82f, WindAndSailingPhysics.polarSpeedMultiplier(180f, realisticWind = true), 0.001f)
        val close = WindAndSailingPhysics.polarSpeedMultiplier(48f, realisticWind = true)
        assertTrue(close in 0.55f..0.78f)
    }

    @Test
    fun `tactical ship pointing into wind enters in irons and drifts downwind`() {
        val ship = TacticalShipState(
            record = ShipRecord(1, "HMS Test", ShipClass.FRIGATE, Faction.PLAYER),
            x = 400f,
            y = 300f,
            vx = 40f,
            vy = 0f,
            headingDeg = 90f,
            targetHeadingDeg = 90f,
            sailTrim = SailTrim.FULL,
        )
        val wind = WindState(fromDeg = 90f, strength = 1.0f)
        repeat(90) {
            WindAndSailingPhysics.stepTacticalShip(
                ship = ship,
                wind = wind,
                dt = 1f / 60f,
                realisticWind = true,
                arenaLeft = 0f,
                arenaRight = 960f,
                arenaBottom = 0f,
                arenaTop = 540f,
                obstacles = emptyList(),
            )
        }
        assertTrue(ship.inIrons)
        // Wind blows FROM 90 (North), so downwind drift pushes South (negative vy)
        assertTrue("Expected downwind drift South, got vy=${ship.vy}", ship.vy < -2f)
    }

    @Test
    fun `turning off wind recovers cleanly from in irons onto optimal reach`() {
        val ship = TacticalShipState(
            record = ShipRecord(1, "HMS Recovery", ShipClass.FRIGATE, Faction.PLAYER),
            x = 400f,
            y = 300f,
            headingDeg = 90f,
            targetHeadingDeg = 0f,
            sailTrim = SailTrim.BATTLE,
        )
        val wind = WindState(fromDeg = 90f, strength = 1.0f)
        repeat(150) {
            WindAndSailingPhysics.stepTacticalShip(ship, wind, 1f / 60f, true, 0f, 960f, 0f, 540f, emptyList())
        }
        assertFalse(ship.inIrons)
        assertTrue(ship.speed > 45f)
    }

    @Test
    fun `sail trim FURL stops thrust and maximizes turn rate while FULL reaches peak speed`() {
        assertEquals(0f, SailTrim.FURL.speedFactor, 0.001f)
        assertEquals(0.70f, SailTrim.BATTLE.speedFactor, 0.001f)
        assertEquals(1.00f, SailTrim.FULL.speedFactor, 0.001f)
        assertTrue(SailTrim.FURL.turnMultiplier > SailTrim.BATTLE.turnMultiplier)
        assertTrue(SailTrim.BATTLE.turnMultiplier > SailTrim.FULL.turnMultiplier)
    }

    @Test
    fun `sail damage reduces effective speed proportionally`() {
        val intact = ShipRecord(1, "Intact", ShipClass.FRIGATE, Faction.PLAYER)
        val shredded = ShipRecord(2, "Shredded", ShipClass.FRIGATE, Faction.PLAYER, sails = 18f)
        val intactMult = WindAndSailingPhysics.sailConditionMultiplier(intact)
        val shreddedMult = WindAndSailingPhysics.sailConditionMultiplier(shredded)
        assertEquals(1.0f, intactMult, 0.01f)
        assertTrue(shreddedMult < 0.45f)
    }

    @Test
    fun `shoal damage scales strictly with vessel draft factor`() {
        val frigate = TacticalShipState(ShipRecord(1, "Frig", ShipClass.FRIGATE, Faction.PLAYER), 300f, 250f)
        val line = TacticalShipState(ShipRecord(2, "SOL", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER), 300f, 250f)
        val flagship = TacticalShipState(ShipRecord(3, "Flag", ShipClass.FLAGSHIP, Faction.PLAYER), 300f, 250f)
        val shoal = listOf(TacticalObstacle(300f, 250f, 60f, SeaTileType.SHOAL))
        val wind = WindState(fromDeg = 90f, strength = 1.0f)

        repeat(60) {
            WindAndSailingPhysics.stepTacticalShip(frigate, wind, 1f / 60f, true, 0f, 960f, 0f, 540f, shoal)
            WindAndSailingPhysics.stepTacticalShip(line, wind, 1f / 60f, true, 0f, 960f, 0f, 540f, shoal)
            WindAndSailingPhysics.stepTacticalShip(flagship, wind, 1f / 60f, true, 0f, 960f, 0f, 540f, shoal)
        }
        val frigLoss = ShipClass.FRIGATE.maxHull - frigate.record.hull
        val lineLoss = ShipClass.SHIP_OF_THE_LINE.maxHull - line.record.hull
        val flagLoss = ShipClass.FLAGSHIP.maxHull - flagship.record.hull
        assertTrue(frigLoss > 0f)
        assertTrue("Flagship loss ($flagLoss) should exceed Line ($lineLoss) > Frigate ($frigLoss)", flagLoss > lineLoss && lineLoss > frigLoss)
    }

    @Test
    fun `reef obstacle slows momentum and damages hull`() {
        val ship = TacticalShipState(
            record = ShipRecord(1, "Reef Test", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER),
            x = 300f,
            y = 250f,
            vx = 60f,
            vy = 0f,
            headingDeg = 0f,
            targetHeadingDeg = 0f,
            sailTrim = SailTrim.FULL,
        )
        val reef = listOf(TacticalObstacle(300f, 250f, 50f, SeaTileType.REEF))
        val wind = WindState(fromDeg = 90f)
        WindAndSailingPhysics.stepTacticalShip(ship, wind, 0.05f, true, 0f, 960f, 0f, 540f, reef)
        assertTrue(ship.record.hull < ShipClass.SHIP_OF_THE_LINE.maxHull)
        assertTrue(ship.vx < 35f)
    }

    @Test
    fun `stepWind shifts direction and strength deterministically when realisticWind is on`() {
        val wind = WindState(fromDeg = 90f, strength = 1.0f, shiftTimer = 0.01f)
        val rng = SplitMix64(42L)
        val shifted = WindAndSailingPhysics.stepWind(wind, 0.05f, rng, realisticWind = true, variability = 0.8f)
        assertTrue(shifted)
        assertTrue(wind.strength in 0.60f..1.40f)
    }

    @Test
    fun `non realistic wind mode skips in irons stall`() {
        assertEquals(0.90f, WindAndSailingPhysics.polarSpeedMultiplier(0f, realisticWind = false), 0.001f)
        assertEquals(0.90f, WindAndSailingPhysics.polarSpeedMultiplier(180f, realisticWind = false), 0.001f)
    }
}
