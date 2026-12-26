package com.happypuppy.windandbroadside.sim

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiTextFitAndLayoutTest {

    private fun resolveFile(relPath: String): File {
        val candidates = listOf(File(relPath), File("app/$relPath"))
        return candidates.firstOrNull { it.exists() }
            ?: error("$relPath not found from ${File(".").absolutePath}")
    }

    private fun parseFontAdvances(): Map<Int, Int> {
        val fnt = resolveFile("src/main/assets/fonts/arcade_ui.fnt").readText()
        val regex = Regex("""char id=(\d+)\b.*?\bxadvance=(-?\d+)""")
        val map = mutableMapOf<Int, Int>()
        for (m in regex.findAll(fnt)) {
            map[m.groupValues[1].toInt()] = m.groupValues[2].toInt()
        }
        assertTrue("arcade_ui.fnt must parse >= 90 ASCII glyphs", map.size >= 90)
        return map
    }

    private fun measureRawWidth(advances: Map<Int, Int>, text: String): Float {
        var total = 0f
        for (ch in text) {
            total += (advances[ch.code] ?: advances[32] ?: 10).toFloat()
        }
        return total
    }

    private fun rectGap(a: SimRect, b: SimRect): Float {
        val dx = maxOf(0f, b.x - (a.x + a.w), a.x - (b.x + b.w))
        val dy = maxOf(0f, b.y - (a.y + a.h), a.y - (b.y + b.h))
        return maxOf(dx, dy)
    }

    @Test
    fun allInteractiveControlsMeetPhysical48dpOnPixel10AndMaintain8UnitGaps() {
        val controls = NavalUiControls.ALL_INTERACTIVE_CONTROLS
        assertEquals("Expected all 80 interactive controls registered", 80, controls.size)
        val ids = controls.map { it.id }
        assertEquals("All 80 control IDs must be unique", ids.size, ids.toSet().size)

        // Pixel_10 landscape height = 411dp mapped over 540 virtual units
        val dpPerUnit = 411f / NavalUiLayout.WORLD_H
        for (spec in controls) {
            val r = spec.bounds
            val physW = r.w * dpPerUnit
            val physH = r.h * dpPerUnit
            assertTrue("${spec.id} physical width ${"%.1f".format(physW)}dp < 48dp (w=${r.w}u)", physW >= 48.0f)
            assertTrue("${spec.id} physical height ${"%.1f".format(physH)}dp < 48dp (h=${r.h}u)", physH >= 48.0f)
            assertTrue(
                "${spec.id} out of 960x540 bounds: $r",
                r.x >= 0f && r.x + r.w <= NavalUiLayout.WORLD_W && r.y >= 0f && r.y + r.h <= NavalUiLayout.WORLD_H,
            )
        }

        val byScreen = controls.groupBy { it.screen }
        for ((screen, items) in byScreen) {
            for (i in items.indices) {
                for (j in i + 1 until items.size) {
                    val a = items[i]
                    val b = items[j]
                    val gap = rectGap(a.bounds, b.bounds)
                    assertTrue(
                        "$screen: ${a.id} vs ${b.id} overlap/tight gap=$gap < ${NavalUiControls.MIN_GAP}",
                        gap >= NavalUiControls.MIN_GAP - 0.01f,
                    )
                }
            }
        }
    }

    @Test
    fun allHudModalAndBoardingLabelsFitInsideContainerBoundsUsingFontMetrics() {
        val advances = parseFontAdvances()

        data class LabelCase(val name: String, val text: String, val baseScale: Float, val maxWidth: Float)

        val cases = listOf(
            // Strategic bottom info strip (before DETACH at x=510, left x=16, 10u margin -> 484u)
            LabelCase("strategic_info_worst", "SQ #102 [FLG+SOL+FRG] HULL:600", 0.64f, 484f),
            LabelCase("strategic_info_empty", "Tap a friendly Squadron and drag to set course", 0.64f, 484f),
            // Boarding RAILING zone (w=130u, 10u padding -> 120u)
            LabelCase("railing_crew_worst", "Y:170 F:170", 0.56f, 120f),
            LabelCase("railing_label", "RAILING", 0.64f, 120f),
            // Boarding header (worldW - 24 = 936u)
            LabelCase("boarding_header_worst", "BOARDING: Ship of the Line - Crew: You 170 vs Enemy 170", 0.70f, 936f),
            // Banner toasts (480u box, 24u padding -> 456u)
            LabelCase("banner_quick_resolve", "Need 2:1 crew superiority for Quick Resolve", 0.68f, 456f),
            LabelCase("banner_battle_stations", "Battle Stations! John Paul Jones engaged", 0.68f, 456f),
            // Outcome summary (460u card, 32u padding -> 428u)
            LabelCase("outcome_summary_worst", "Commerce Blockade: Captured 10 ships, Lost 2", 0.60f, 428f),
            // Reset card (420u card -> 388u; cancel button 176u -> 164u)
            LabelCase("reset_subtitle", "Clears campaign stars & unlocked theaters.", 0.58f, 388f),
            LabelCase("reset_cancel", "CANCEL (SAFE)", 0.66f, 164f),
            // Strategic Chart Tier-2 icon+label rail buttons (stacked micro-labels)
            LabelCase("chart_detach", "DETACH", 0.44f, NavalUiLayout.btnChartDetach.w - 10f),
            LabelCase("chart_attach", "ATTACH", 0.44f, NavalUiLayout.btnChartAttach.w - 10f),
            LabelCase("chart_next_sq", "NEXT SQ", 0.44f, NavalUiLayout.btnChartNextSq.w - 10f),
            // Tactical Sea Tier-2 icon+label rail buttons (stacked micro-labels + ammo count)
            LabelCase("tac_intercept", "INTERCEPT", 0.44f, NavalUiLayout.btnOrderCycle.w - 8f),
            LabelCase("tac_ai_helm", "AI HELM", 0.44f, NavalUiLayout.btnAiHelm.w - 8f),
            LabelCase("tac_manual", "MANUAL", 0.44f, NavalUiLayout.btnAiHelm.w - 8f),
            LabelCase("tac_ammo_worst", "999", 0.48f, NavalUiLayout.btnFirePort.w - 8f),
            // Deck Boarding Tier-2 icon+label rail buttons (leading icon + label)
            LabelCase("board_charge", "CHARGE", 0.54f, NavalUiLayout.btnStanceCharge.w - NavalUiLayout.BUTTON_ICON_W - NavalUiLayout.BUTTON_ICON_GAP - 14f),
            LabelCase("board_retreat", "RETREAT", 0.54f, NavalUiLayout.btnStanceRetreat.w - NavalUiLayout.BUTTON_ICON_W - NavalUiLayout.BUTTON_ICON_GAP - 14f),
            LabelCase("board_quick_resolve", "QUICK RESOLVE", 0.54f, NavalUiLayout.btnQuickResolve.w - NavalUiLayout.BUTTON_ICON_W - NavalUiLayout.BUTTON_ICON_GAP - 14f),
            LabelCase("board_tap_zones", "TAP DECK ZONES", 0.54f, NavalUiLayout.btnQuickResolve.w - NavalUiLayout.BUTTON_ICON_W - NavalUiLayout.BUTTON_ICON_GAP - 14f),
            // Title CTA
            LabelCase("title_campaigns", "CAMPAIGNS (1-10)", 0.72f, NavalUiLayout.btnTitleCampaign.w - 16f),
            // Shoppe system reduced motion
            LabelCase("shoppe_sys_motion", "Reduced Motion: SYSTEM", 0.58f, NavalUiLayout.btnOptReducedMotion.w - NavalUiLayout.BUTTON_ICON_W - NavalUiLayout.BUTTON_ICON_GAP - 14f),
        )

        for (c in cases) {
            val rawW = measureRawWidth(advances, c.text)
            val fittedScale = NavalUiLayout.fitTextScale(rawW, c.baseScale, c.maxWidth)
            val renderedW = rawW * fittedScale
            assertTrue(
                "${c.name}: fitted width $renderedW exceeds maxWidth ${c.maxWidth}",
                renderedW <= c.maxWidth + 0.05f,
            )
            assertTrue(
                "${c.name}: fitted scale $fittedScale dropped below readable floor 0.34f",
                fittedScale >= 0.34f,
            )
        }
    }

    @Test
    fun hudLayoutAnchorsFlushToScreenEdgesAcrossAspectRatiosAndPreventsFlashOverlap() {
        val layout = HudSafeLayout()

        // 1. 4:3 tablet (worldW=960, worldH=720, leftX=0, bottomY=-90)
        layout.update(leftX = 0f, bottomY = -90f, worldW = 960f, worldH = 720f)
        assertEquals(630f, layout.topBarY + layout.topBarVisualHeight, 0.01f)
        assertEquals(-90f, layout.bottomBarY, 0.01f)
        assertTrue("Top bar must anchor above 540u on 4:3 tablet", layout.topBarY > 540f)
        assertTrue("Bottom bar must anchor below 0u on 4:3 tablet", layout.bottomBarTopY < 0f)
        assertEquals(layout.bottomBarTopY, layout.playfieldBottomY, 0.01f)
        assertEquals(layout.topBarY, layout.playfieldTopY, 0.01f)

        // 2. 3:2 foldable (worldW=960, worldH=640, leftX=0, bottomY=-50)
        layout.update(leftX = 0f, bottomY = -50f, worldW = 960f, worldH = 640f)
        assertEquals(590f, layout.topBarY + layout.topBarVisualHeight, 0.01f)
        assertEquals(-50f, layout.bottomBarY, 0.01f)
        assertEquals(layout.bottomBarTopY, layout.playfieldBottomY, 0.01f)
        assertEquals(layout.topBarY, layout.playfieldTopY, 0.01f)

        // 3. 20:9 Pixel_10 (worldW=1212, worldH=540, leftX=-126, bottomY=0)
        layout.update(leftX = -126f, bottomY = 0f, worldW = 1212f, worldH = 540f)
        assertEquals(540f, layout.topBarY + layout.topBarVisualHeight, 0.01f)
        assertEquals(0f, layout.bottomBarY, 0.01f)
        assertTrue(layout.playfieldBottomY >= layout.bottomBarTopY)
        assertTrue(layout.playfieldTopY <= layout.topBarY)
    }

    @Test
    fun safeAreaInsetsShiftHudControlsInwardAndAreWiredInAndroidLauncher() {
        val px = SafeAreaPixelInsets(leftPx = 96, rightPx = 48, topPx = 24, bottomPx = 40)
        val insets = SafeAreaInsets()
        insets.setFromPixels(px, screenW = 1920, screenH = 1080, worldW = 960f, worldH = 540f)
        assertEquals(48f, insets.left, 0.01f)
        assertEquals(24f, insets.right, 0.01f)
        assertEquals(12f, insets.top, 0.01f)
        assertEquals(20f, insets.bottom, 0.01f)

        // 16:9 display with cutouts on all edges
        val layout = HudSafeLayout()
        layout.update(leftX = 0f, bottomY = 0f, worldW = 960f, worldH = 540f, insets = insets)

        assertTrue("Left HUD inset must shift >= safeLeft", layout.hudLeftDx >= 48f)
        assertTrue("Right HUD inset must shift <= -safeRight", layout.hudRightDx <= -24f)
        assertTrue("Top bar buttons must shift below top inset", layout.topBtnY(NavalUiLayout.btnPauseTop) + NavalUiLayout.btnPauseTop.h <= 540f - 12f)
        assertTrue("Bottom bar buttons must shift above bottom inset", layout.chartBtnY(NavalUiLayout.btnChartShoppe) >= 20f)
        assertTrue("Tactical left button must clear left cutout", layout.tacticalBtnX(NavalUiLayout.btnSailFurl) >= 48f)
        assertTrue(
            "Tactical right button must clear right cutout",
            layout.tacticalBtnX(NavalUiLayout.btnGrappleBoard) + layout.tacticalBtnW(NavalUiLayout.btnGrappleBoard) <= 960f - 24f,
        )
        // Top and bottom HUD skirts still cover all the way to screen edges (no ocean gap under cutout/gesture bar)
        assertEquals(540f, layout.topBarY + layout.topBarVisualHeight, 0.01f)
        assertEquals(0f, layout.bottomBarY, 0.01f)

        val launcherSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/AndroidLauncher.kt").readText()
        assertTrue("AndroidLauncher must install OnApplyWindowInsetsListener", launcherSrc.contains("setOnApplyWindowInsetsListener"))
        assertTrue("AndroidLauncher must read displayCutout insets", launcherSrc.contains("displayCutout"))
    }

    @Test
    fun renderLoopAndHotQueriesAvoidPerFrameHeapAllocations() {
        val hudSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/ui/NavalHudAndModals.kt").readText()
        val chartSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/render/StrategicChartRenderer.kt").readText()
        val tacSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/render/TacticalAndBoardingRenderer.kt").readText()
        val gameSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/WindBroadsideGdxGame.kt").readText()

        assertFalse("NavalHudAndModals must not call .filter { in render", hudSrc.contains(".filter {"))
        assertFalse("NavalHudAndModals must not call joinToString in render", hudSrc.contains("joinToString("))
        assertFalse("NavalHudAndModals must not allocate listOf(...) in render", hudSrc.contains("listOf("))
        assertFalse("NavalHudAndModals must not allocate subList in render", hudSrc.contains(".subList("))
        assertFalse("StrategicChartRenderer must not call .filter { in render", chartSrc.contains(".filter {"))
        assertFalse("TacticalAndBoardingRenderer must not call .filter { in render", tacSrc.contains(".filter {"))
        assertTrue("WindBroadsideGdxGame must drain events into reusable eventsBuffer", gameSrc.contains("engine.drainEvents(eventsBuffer)"))

        // Verify zero-GC drainEvents(out) populates caller buffer and empties queue
        val engine = NavalEngine(seed = 808L)
        engine.startCampaign(1)
        val out = mutableListOf<NavalEvent>()
        engine.drainEvents(out)
        assertTrue(out.isNotEmpty())
        engine.drainEvents(out)
        assertTrue(out.isEmpty())

        // Verify GameUiPrimitives sets font.color BEFORE GlyphLayout.setText in fitted text helpers
        val primitivesSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/ui/GameUiPrimitives.kt").readText()
        for (fn in listOf("fun drawFittedCenteredText", "fun drawFittedLeftText", "fun drawFittedRightText")) {
            val start = primitivesSrc.indexOf(fn)
            assertTrue("$fn missing from GameUiPrimitives.kt", start >= 0)
            val body = primitivesSrc.substring(start, minOf(primitivesSrc.length, start + 650))
            val colorIdx = body.indexOf("font.color = color")
            val scaleIdx = body.indexOf("computeFittedScale(")
            assertTrue("$fn must set font.color before computeFittedScale/layout.setText", colorIdx in 0 until scaleIdx)
        }
    }
}
