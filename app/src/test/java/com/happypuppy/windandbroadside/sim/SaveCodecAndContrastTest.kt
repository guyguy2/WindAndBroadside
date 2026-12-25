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
            val darkOnAccent = NavalSaveCodec.contrastRatioHex("#0B1020", accent)
            assertTrue("Dark text #0B1020 on accent $accent contrast $darkOnAccent < 4.5", darkOnAccent >= 4.5)
        }
        val darkOnSecondary = NavalSaveCodec.contrastRatioHex("#0B1020", "#94A3B8")
        assertTrue("Dark text #0B1020 on secondary #94A3B8 contrast $darkOnSecondary < 4.5", darkOnSecondary >= 4.5)
    }

    @Test
    fun `active combat buttons use dark canvas text on light accent fills for wcag contrast`() {
        val hudFile = listOf(
            java.io.File("src/main/java/com/happypuppy/windandbroadside/ui/NavalHudAndModals.kt"),
            java.io.File("app/src/main/java/com/happypuppy/windandbroadside/ui/NavalHudAndModals.kt"),
        ).first { it.exists() }.readText()

        assertFalse(
            "PORT label must not hardcode TEXT_PRIMARY on active ACCENT_DANGER fill",
            hudFile.contains("\"PORT\", btnFirePort.centerX, btnFirePort.centerY + 7f, 0.54f, GameUiPalette.TEXT_PRIMARY"),
        )
        assertFalse(
            "CHARGE label must not hardcode TEXT_PRIMARY on active ACCENT_DANGER fill",
            hudFile.contains("\"CHARGE\", btnStanceCharge.centerX, btnStanceCharge.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY"),
        )
        assertFalse(
            "RETREAT label must not hardcode TEXT_PRIMARY on active TEXT_SECONDARY fill",
            hudFile.contains("\"RETREAT\", btnStanceRetreat.centerX, btnStanceRetreat.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY"),
        )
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
    fun `engine 4x accumulator caps debt spiral and clears across restart`() {
        val engine = NavalEngine(seed = 101L)
        engine.startCampaign(1)
        engine.timeScale = 4.0f
        repeat(20) {
            engine.step(0.05f)
        }
        // Dropping back to 1x should advance by at most 1 substep (not fast-forward banked debt)
        engine.timeScale = 1.0f
        val elapsedBefore = engine.strategicMap!!.elapsedSeconds
        engine.step(NavalEngine.FIXED_STEP)
        val delta = engine.strategicMap!!.elapsedSeconds - elapsedBefore
        assertTrue("Expected <= 1 substep after slowing from 4x, got delta=$delta", delta <= NavalEngine.FIXED_STEP * 1.5f)

        // Bank debt again and restart campaign; first 1x step must advance by at most 1 substep
        engine.timeScale = 4.0f
        repeat(20) {
            engine.step(0.05f)
        }
        engine.restartCurrentCampaign()
        engine.step(NavalEngine.FIXED_STEP)
        assertTrue(
            "Restarted campaign carried over accumulator debt: elapsed=${engine.strategicMap!!.elapsedSeconds}",
            engine.strategicMap!!.elapsedSeconds <= NavalEngine.FIXED_STEP * 1.5f,
        )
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

        // Verify splash transitions through isRevealingUnderlying while still active
        val revealSplash = StartupSplashController()
        var sawReveal = false
        repeat(60) {
            revealSplash.step(0.03f, reducedMotion = false)
            if (revealSplash.isActive && revealSplash.isRevealingUnderlying) {
                sawReveal = true
                assertTrue(revealSplash.backdropAlpha in 0f..1f)
            }
        }
        assertTrue("Splash controller must expose isRevealingUnderlying while active", sawReveal)

        val hudFile = listOf(
            java.io.File("src/main/java/com/happypuppy/windandbroadside/ui/NavalHudAndModals.kt"),
            java.io.File("app/src/main/java/com/happypuppy/windandbroadside/ui/NavalHudAndModals.kt"),
        ).first { it.exists() }.readText()
        assertTrue(
            "NavalHudAndModals must render underlying title screen when splash.isRevealingUnderlying is true",
            hudFile.contains("splash.isRevealingUnderlying"),
        )
    }

    @Test
    fun `system reduced motion overrides shoppe preference and renderers avoid reading raw setting`() {
        val engine = NavalEngine()
        engine.settings.reducedMotion = false
        assertTrue(engine.isEffectiveReducedMotion(systemReducedMotion = true))
        assertFalse(engine.isEffectiveReducedMotion(systemReducedMotion = false))
        engine.settings.reducedMotion = true
        assertTrue(engine.isEffectiveReducedMotion(systemReducedMotion = false))

        fun readSrc(rel: String): String = listOf(
            java.io.File(rel),
            java.io.File("app/$rel"),
        ).first { it.exists() }.readText()

        val chartSrc = readSrc("src/main/java/com/happypuppy/windandbroadside/render/StrategicChartRenderer.kt")
        val tacSrc = readSrc("src/main/java/com/happypuppy/windandbroadside/render/TacticalAndBoardingRenderer.kt")
        val audioSrc = readSrc("src/main/java/com/happypuppy/windandbroadside/audio/NavalAudioController.kt")

        assertFalse("StrategicChartRenderer must use effectiveReducedMotion, not engine.settings.reducedMotion", chartSrc.contains("engine.settings.reducedMotion"))
        assertFalse("TacticalAndBoardingRenderer must use effectiveReducedMotion, not engine.settings.reducedMotion", tacSrc.contains("engine.settings.reducedMotion"))
        assertFalse("NavalAudioController must use effectiveReducedMotion, not settings.reducedMotion", audioSrc.contains("!settings.reducedMotion"))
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
