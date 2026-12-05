package com.happypuppy.windandbroadside.sim

import com.happypuppy.windandbroadside.ui.StartupSplashController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveCodecAndContrastTest {

    @Test
    fun `save codec round-trips campaign stars, captures, and all Shoppe settings`() {
        val original = NavalSaveData(
            unlockedCampaign = 6,
            campaignStars = mapOf(1 to 3, 2 to 2, 3 to 1, 5 to 3),
            totalCapturedShips = 14,
            totalVictories = 7,
            settings = ShoppeSettings(
                musicEnabled = false,
                sfxEnabled = true,
                ambienceEnabled = false,
                hapticsEnabled = false,
                ruleset = Ruleset.CLASSIC_1987,
                realisticWind = false,
                supplyMode = SupplyMode.UNLIMITED,
                fogOfWar = false,
                cannonMode = CannonMode.AUTO_FIRE,
                coastalBatteriesEnabled = true,
                autoPauseOnEncounter = false,
                reducedMotion = true,
            ),
        )
        val encoded = NavalSaveCodec.encode(original)
        val decoded = NavalSaveCodec.decode(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `save codec safely falls back on blank, truncated, or corrupt payloads`() {
        assertEquals(NavalSaveData(), NavalSaveCodec.decode(null))
        assertEquals(NavalSaveData(), NavalSaveCodec.decode(""))
        assertEquals(NavalSaveData(), NavalSaveCodec.decode("corrupt;;;garbage=??"))
        val partial = NavalSaveCodec.decode("unlocked=999;stars=1:9,bad:entry;rule=BOGUS;music=false")
        assertEquals(10, partial.unlockedCampaign)
        assertEquals(3, partial.campaignStars[1])
        assertEquals(Ruleset.ADMIRAL_16BIT, partial.settings.ruleset)
        assertFalse(partial.settings.musicEnabled)
    }

    @Test
    fun `option a surface palette meets wcag contrast thresholds`() {
        val surfaces = listOf("#0B1020", "#11182C", "#18223D")
        for (bg in surfaces) {
            val primaryContrast = NavalSaveCodec.contrastRatioHex("#F8FAFC", bg)
            val secondaryContrast = NavalSaveCodec.contrastRatioHex("#94A3B8", bg)
            assertTrue("Primary text contrast $primaryContrast on $bg < 4.5", primaryContrast >= 4.5)
            assertTrue("Secondary text contrast $secondaryContrast on $bg < 4.5", secondaryContrast >= 4.5)
        }
        val accents = listOf("#22D3EE", "#F59E0B", "#FB7185", "#34D399")
        for (accent in accents) {
            val ratio = NavalSaveCodec.contrastRatioHex(accent, "#11182C")
            assertTrue("Accent $accent contrast $ratio < 3.0", ratio >= 3.0)
        }
    }

    @Test
    fun `ruleset preset classic 1987 enforces strict historical toggles`() {
        val engine = NavalEngine()
        engine.settings.coastalBatteriesEnabled = true
        engine.settings.supplyMode = SupplyMode.UNLIMITED
        engine.applyRulesetPreset(Ruleset.CLASSIC_1987)

        assertEquals(Ruleset.CLASSIC_1987, engine.settings.ruleset)
        assertTrue(engine.settings.realisticWind)
        assertEquals(SupplyMode.REALISTIC, engine.settings.supplyMode)
        assertTrue(engine.settings.fogOfWar)
        assertFalse(engine.settings.coastalBatteriesEnabled)
        assertEquals(CannonMode.MANUAL_LEAD, engine.settings.cannonMode)
    }

    @Test
    fun `engine system pause and back button transition active play safely`() {
        val engine = NavalEngine()
        engine.startCampaign(1)
        assertEquals(GamePhase.STRATEGIC_CHART, engine.phase)

        assertTrue(engine.onBackPressed())
        assertEquals(GamePhase.PAUSED, engine.phase)

        assertTrue(engine.onBackPressed())
        assertEquals(GamePhase.STRATEGIC_CHART, engine.phase)

        engine.onSystemPause()
        assertEquals(GamePhase.PAUSED, engine.phase)
    }

    @Test
    fun `engine fixed timestep accumulator caps substeps on large dt spikes`() {
        val engine = NavalEngine()
        engine.startCampaign(1)
        val sq = engine.selectedStrategicSquadron()!!
        sq.waypointX = sq.x + 150f
        sq.waypointY = sq.y
        val xStart = sq.x
        engine.step(2.0f) // Clamped to MAX_DT (0.05f), max 4 substeps
        val xAfter = sq.x
        assertTrue(xAfter > xStart && (xAfter - xStart) < 5f)
    }

    @Test
    fun `startup splash controller fades, supports skip, and honors reduced motion`() {
        val splash = StartupSplashController()
        assertTrue(splash.isActive)
        splash.step(0.05f, reducedMotion = false)
        assertTrue(splash.contentAlpha > 0f)
        assertTrue(splash.skip())
        assertFalse(splash.isActive)

        val reduced = StartupSplashController()
        reduced.step(0.05f, reducedMotion = true)
        assertEquals(1f, reduced.contentAlpha, 0.001f)
        assertEquals(1f, reduced.contentScale, 0.001f)
    }

    @Test
    fun `reset progress preserves settings while clearing campaign stars`() {
        val initial = NavalSaveData(
            unlockedCampaign = 5,
            campaignStars = mapOf(1 to 3, 2 to 2),
            totalCapturedShips = 8,
            totalVictories = 4,
            settings = ShoppeSettings(musicEnabled = false, hapticsEnabled = false),
        )
        val engine = NavalEngine(initialSave = initial)
        engine.resetProgress()
        assertEquals(1, engine.saveData.unlockedCampaign)
        assertTrue(engine.saveData.campaignStars.isEmpty())
        assertFalse(engine.saveData.settings.musicEnabled)
        assertFalse(engine.saveData.settings.hapticsEnabled)
    }
}
