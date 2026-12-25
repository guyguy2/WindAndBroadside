package com.happypuppy.windandbroadside.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckBoardingAndCaptureTest {

    @Test
    fun `five cutaway deck zones follow valid ship topology`() {
        assertEquals(5, DeckZone.entries.size)
        assertTrue(DeckBoardingSystem.areConnected(DeckZone.RAILING, DeckZone.MAIN_DECK))
        assertTrue(DeckBoardingSystem.areConnected(DeckZone.MAIN_DECK, DeckZone.QUARTERDECK))
        assertTrue(DeckBoardingSystem.areConnected(DeckZone.QUARTERDECK, DeckZone.POOP_DECK))
        assertTrue(DeckBoardingSystem.areConnected(DeckZone.RIGGING, DeckZone.MAIN_DECK))
        assertTrue(DeckBoardingSystem.areConnected(DeckZone.RIGGING, DeckZone.QUARTERDECK))
        assertFalse(DeckBoardingSystem.areConnected(DeckZone.RAILING, DeckZone.POOP_DECK))
    }

    @Test
    fun `createBoarding splits crew into sailors and marines across deck zones`() {
        val attacker = ShipRecord(1, "Attacker", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER)
        val defender = ShipRecord(2, "Defender", ShipClass.FRIGATE, Faction.ENEMY)
        val boarding = DeckBoardingSystem.createBoarding(attacker, defender)

        assertEquals(attacker.crew, boarding.totalPlayerCrew)
        assertEquals(defender.crew, boarding.totalEnemyCrew)
        assertTrue(boarding.zones.sumOf { it.playerMarines } > 0)
        assertTrue(boarding.zones.sumOf { it.playerSailors } > boarding.zones.sumOf { it.playerMarines })
    }

    @Test
    fun `quick resolve requires at least 2 to 1 crew superiority`() {
        val equalAttacker = ShipRecord(1, "A", ShipClass.FRIGATE, Faction.PLAYER, crew = 65)
        val equalDefender = ShipRecord(2, "D", ShipClass.FRIGATE, Faction.ENEMY, crew = 50)
        val eqBoarding = DeckBoardingSystem.createBoarding(equalAttacker, equalDefender)
        assertFalse(eqBoarding.canQuickResolve)

        val strongAttacker = ShipRecord(3, "S", ShipClass.FLAGSHIP, Faction.PLAYER, crew = 140)
        val weakDefender = ShipRecord(4, "W", ShipClass.FRIGATE, Faction.ENEMY, crew = 35)
        val strongBoarding = DeckBoardingSystem.createBoarding(strongAttacker, weakDefender)
        assertTrue(strongBoarding.canQuickResolve)
        assertTrue(DeckBoardingSystem.quickResolve(strongBoarding, SplitMix64(1L), mutableListOf()))
        assertTrue(strongBoarding.captured)
    }

    @Test
    fun `charge stance advances sailors toward selected zone and boosts melee`() {
        val attacker = ShipRecord(1, "A", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER, crew = 110)
        val defender = ShipRecord(2, "D", ShipClass.FRIGATE, Faction.ENEMY, crew = 40)
        val boarding = DeckBoardingSystem.createBoarding(attacker, defender)
        boarding.selectedZone = DeckZone.QUARTERDECK
        boarding.playerStance = BoardingStance.CHARGE
        val railingBefore = boarding.zones[DeckZone.RAILING.index].playerSailors

        DeckBoardingSystem.resolveSkirmishRound(boarding, SplitMix64(5L), mutableListOf())
        assertTrue(boarding.zones[DeckZone.RAILING.index].playerSailors < railingBefore)
    }

    @Test
    fun `volley stance fires marines across deck zones and emits musket sfx`() {
        val attacker = ShipRecord(1, "A", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER, crew = 100)
        val defender = ShipRecord(2, "D", ShipClass.FRIGATE, Faction.ENEMY, crew = 45)
        val boarding = DeckBoardingSystem.createBoarding(attacker, defender)
        boarding.playerStance = BoardingStance.VOLLEY
        val events = mutableListOf<NavalEvent>()
        val enemyBefore = boarding.totalEnemyCrew

        DeckBoardingSystem.resolveSkirmishRound(boarding, SplitMix64(6L), events)
        assertTrue(boarding.totalEnemyCrew < enemyBefore)
        assertTrue(events.any { it is NavalEvent.PlaySfx && it.name == "musket_volley_crack" })
    }

    @Test
    fun `retreat stance pulls crew back toward boarding railing`() {
        val attacker = ShipRecord(1, "A", ShipClass.SHIP_OF_THE_LINE, Faction.PLAYER, crew = 90)
        val defender = ShipRecord(2, "D", ShipClass.SHIP_OF_THE_LINE, Faction.ENEMY, crew = 90)
        val boarding = DeckBoardingSystem.createBoarding(attacker, defender)
        DeckBoardingSystem.movePlayerCrewToward(boarding, DeckZone.QUARTERDECK)
        val qBefore = boarding.zones[DeckZone.QUARTERDECK.index].playerTotal
        boarding.playerStance = BoardingStance.RETREAT

        DeckBoardingSystem.resolveSkirmishRound(boarding, SplitMix64(7L), mutableListOf())
        assertTrue(boarding.zones[DeckZone.QUARTERDECK.index].playerTotal < qBefore)
    }

    @Test
    fun `capturing vessel transfers intact hull and splits prize crew to player fleet`() {
        val settings = ShoppeSettings()
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(1), settings)
        val pSq = map.squadrons.first { it.faction == Faction.PLAYER }
        val eSq = map.squadrons.first { it.faction == Faction.ENEMY }
        val attacker = pSq.ships.first { it.shipClass == ShipClass.FLAGSHIP }
        val defender = eSq.ships.first()
        defender.hull = 62f // Partially damaged intact prize
        defender.crew = 18

        val boarding = DeckBoardingSystem.createBoarding(attacker, defender)
        assertTrue(DeckBoardingSystem.quickResolve(boarding, SplitMix64(8L), mutableListOf()))
        assertTrue(boarding.captured)

        DeckBoardingSystem.applyCaptureOutcome(boarding, attacker, defender, pSq, eSq, map)
        assertEquals(Faction.PLAYER, defender.faction)
        assertEquals(62f, defender.hull, 0.01f)
        assertTrue(defender.crew >= 1)
        assertTrue(attacker.crew >= 1)
        assertTrue(pSq.ships.contains(defender))
        assertFalse(eSq.ships.contains(defender))
        assertEquals(1, map.shipsCaptured)
    }

    @Test
    fun `capturing prize when squadron already has 3 ships creates adjacent prize squadron`() {
        val settings = ShoppeSettings()
        val map = SeaCampaignCatalog.buildStrategicMap(SeaCampaignCatalog.byId(3), settings)
        val pSq = map.squadrons.first { it.faction == Faction.PLAYER } // 3 ships already
        val eSq = map.squadrons.first { it.faction == Faction.ENEMY }
        val attacker = pSq.ships.first()
        val defender = eSq.ships.first()
        defender.crew = 16
        val countBefore = map.squadrons.count { it.faction == Faction.PLAYER }

        val boarding = DeckBoardingSystem.createBoarding(attacker, defender)
        DeckBoardingSystem.quickResolve(boarding, SplitMix64(9L), mutableListOf())
        DeckBoardingSystem.applyCaptureOutcome(boarding, attacker, defender, pSq, eSq, map)

        assertEquals(3, pSq.ships.size)
        assertEquals(countBefore + 1, map.squadrons.count { it.faction == Faction.PLAYER })
    }

    @Test
    fun `losing all player squadrons triggers campaign defeat`() {
        val engine = NavalEngine(seed = 100L)
        engine.startCampaign(1)
        val map = engine.strategicMap!!
        for (sq in map.squadrons.filter { it.faction == Faction.PLAYER }) {
            for (s in sq.ships) {
                s.hull = 0f
            }
        }
        engine.step(0.05f)
        assertEquals(GamePhase.DEFEAT, engine.phase)
    }

    @Test
    fun `grapple approach assist steers alongside enemy and enters deck boarding`() {
        val engine = NavalEngine(seed = 200L)
        engine.settings.autoPauseOnEncounter = false
        engine.startCampaign(1)
        val map = engine.strategicMap!!
        val pSq = map.squadrons.first { it.faction == Faction.PLAYER }
        val eSq = map.squadrons.first { it.faction == Faction.ENEMY }
        engine.enterTacticalBattle(pSq, eSq, map)
        assertEquals(GamePhase.TACTICAL_SEA, engine.phase)

        engine.tacticalBattle!!.grappleApproachActive = true
        repeat(600) {
            if (engine.phase == GamePhase.DECK_BOARDING) return@repeat
            engine.step(1f / 60f)
        }
        assertEquals(GamePhase.DECK_BOARDING, engine.phase)
    }

    @Test
    fun `repelled boarding persists enemy crew casualties and marks mutual wipeout defender dead`() {
        // Case 1: Repelled boarding with surviving enemy casualties
        val engine = NavalEngine(seed = 300L)
        engine.settings.autoPauseOnEncounter = false
        engine.startCampaign(1)
        val map = engine.strategicMap!!
        val pSq = map.squadrons.first { it.faction == Faction.PLAYER }
        val eSq = map.squadrons.first { it.faction == Faction.ENEMY }
        engine.enterTacticalBattle(pSq, eSq, map)
        val battle = engine.tacticalBattle!!
        val attacker = battle.ships.first { it.record.faction == Faction.PLAYER }
        val defender = battle.ships.first { it.record.faction == Faction.ENEMY }
        defender.x = attacker.x + 15f
        defender.y = attacker.y
        defender.vx = attacker.vx
        defender.vy = attacker.vy
        assertTrue(engine.triggerGrappleBoarding())

        val boarding = engine.boardingState!!
        for (z in boarding.zones) {
            z.playerSailors = 0
            z.playerMarines = 0
            z.enemySailors = 0
            z.enemyMarines = 0
        }
        boarding.zones[DeckZone.MAIN_DECK.index].enemySailors = 12
        boarding.finished = true
        boarding.repelled = true

        engine.finishBoardingAction()
        assertEquals(0, attacker.record.crew)
        assertEquals(12, defender.record.crew)

        // Case 2: Mutual wipeout (0 surviving enemy crew) sinks/eliminates defender and increments enemy counter
        val engine2 = NavalEngine(seed = 301L)
        engine2.settings.autoPauseOnEncounter = false
        engine2.startCampaign(1)
        val map2 = engine2.strategicMap!!
        val pSq2 = map2.squadrons.first { it.faction == Faction.PLAYER }
        val eSq2 = map2.squadrons.first { it.faction == Faction.ENEMY }
        engine2.enterTacticalBattle(pSq2, eSq2, map2)
        val battle2 = engine2.tacticalBattle!!
        val attacker2 = battle2.ships.first { it.record.faction == Faction.PLAYER }
        val defender2 = battle2.ships.first { it.record.faction == Faction.ENEMY }
        defender2.x = attacker2.x + 15f
        defender2.y = attacker2.y
        defender2.vx = attacker2.vx
        defender2.vy = attacker2.vy
        assertTrue(engine2.triggerGrappleBoarding())

        val boarding2 = engine2.boardingState!!
        for (z in boarding2.zones) {
            z.playerSailors = 0
            z.playerMarines = 0
            z.enemySailors = 0
            z.enemyMarines = 0
        }
        boarding2.finished = true
        boarding2.repelled = true
        val enemySunkBefore = map2.enemyShipsSunkOrCaptured

        engine2.finishBoardingAction()
        assertEquals(0, defender2.record.crew)
        assertFalse(defender2.record.isAlive)
        assertEquals(enemySunkBefore + 1, map2.enemyShipsSunkOrCaptured)
    }
}
