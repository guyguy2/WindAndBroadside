package com.happypuppy.windandbroadside.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UiIconControlsTest {

    private fun resolveFile(relPath: String): File {
        val candidates = listOf(File(relPath), File("app/$relPath"))
        return candidates.firstOrNull { it.exists() }
            ?: error("$relPath not found from ${File(".").absolutePath}")
    }

    private fun rectGap(a: SimRect, b: SimRect): Float {
        val dx = maxOf(0f, b.x - (a.x + a.w), a.x - (b.x + b.w))
        val dy = maxOf(0f, b.y - (a.y + a.h), a.y - (b.y + b.h))
        return maxOf(dx, dy)
    }

    @Test
    fun registryIsPureKotlinWithNoAndroidOrGdxImports() {
        val src = resolveFile("src/main/java/com/happypuppy/windandbroadside/sim/NavalUiControls.kt").readText()
        assertFalse("NavalUiControls.kt must not import android.*", src.contains("import android."))
        assertFalse("NavalUiControls.kt must not import com.badlogic.gdx.*", src.contains("import com.badlogic.gdx."))
    }

    @Test
    fun allControlsHaveUniqueIdsContentDescriptionsAndTouchTargetFloor() {
        val controls = NavalUiControls.ALL
        val ids = controls.map { it.id }
        assertEquals("Control IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("Registry must cover all icon-based screens and gameplay rails", controls.size >= 42)

        for (spec in controls) {
            val r = spec.bounds
            assertTrue("${spec.id} contentDescription must be non-blank", spec.contentDescription.isNotBlank())
            assertTrue("${spec.id} width ${r.w} >= ${NavalUiControls.MIN_TOUCH_TARGET}", r.w >= NavalUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} height ${r.h} >= ${NavalUiControls.MIN_TOUCH_TARGET}", r.h >= NavalUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} inside 960x540 world", r.x >= 0f && r.x + r.w <= NavalUiLayout.WORLD_W && r.y >= 0f && r.y + r.h <= NavalUiLayout.WORLD_H)
        }
    }

    @Test
    fun toggleButtonsDeclareVisualToggleStateAndSiblingControlsMaintain8UnitGap() {
        val toggleIds = NavalUiControls.ALL.filter { it.hasToggleVisualState }.map { it.id }.toSet()
        assertEquals(
            setOf("tac_ai_helm", "shoppe_music", "shoppe_sfx", "shoppe_ambience", "shoppe_haptics", "shoppe_reduced_motion"),
            toggleIds,
        )

        val byScreen = NavalUiControls.ALL.groupBy { it.screen }
        for ((screen, items) in byScreen) {
            for (i in items.indices) {
                for (j in i + 1 until items.size) {
                    val a = items[i]
                    val b = items[j]
                    val gap = rectGap(a.bounds, b.bounds)
                    assertTrue(
                        "$screen: ${a.id} vs ${b.id} gap=$gap must be >= ${NavalUiControls.MIN_GAP}",
                        gap >= NavalUiControls.MIN_GAP - 0.01f,
                    )
                }
            }
        }
    }

    @Test
    fun all19GameplayContextualRailControlsAreIconBasedWithNoTextOnlyControlsRemaining() {
        val railScreens = setOf(
            NavalControlScreen.CHART_RAIL,
            NavalControlScreen.TACTICAL_RAIL,
            NavalControlScreen.BOARDING_RAIL,
        )
        val railControls = NavalUiControls.ALL_INTERACTIVE_CONTROLS.filter { it.screen in railScreens }
        assertEquals("Expected 20 total rail controls (4 chart + 11 tactical + 5 boarding)", 20, railControls.size)
        assertTrue(
            "No gameplay rail control may remain TEXT_ONLY",
            railControls.none { it.tier == NavalControlTier.TEXT_ONLY },
        )

        val expectedIconOnly = setOf(
            "tac_sail_furl",
            "tac_sail_battle",
            "tac_sail_full",
            "tac_shot_round",
            "tac_shot_chain",
            "tac_shot_grape",
            "tac_grapple_board",
        )
        val actualIconOnly = railControls.filter { it.tier == NavalControlTier.ICON_ONLY }.map { it.id }.toSet()
        assertEquals(expectedIconOnly, actualIconOnly)

        val expectedIconAndLabel = setOf(
            "chart_detach",
            "chart_attach",
            "chart_next_sq",
            "chart_shoppe",
            "tac_order_cycle",
            "tac_ai_helm",
            "tac_fire_port",
            "tac_fire_stbd",
            "board_charge",
            "board_hold",
            "board_volley",
            "board_retreat",
            "board_quick_resolve",
        )
        val actualIconAndLabel = railControls.filter { it.tier == NavalControlTier.ICON_AND_LABEL }.map { it.id }.toSet()
        assertEquals(expectedIconAndLabel, actualIconAndLabel)

        val dpPerUnit = 411f / NavalUiLayout.WORLD_H
        for (spec in railControls) {
            val r = spec.bounds
            assertTrue("${spec.id} width ${r.w}u < 64u", r.w >= NavalUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} height ${r.h}u < 64u", r.h >= NavalUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} physical width < 48dp", r.w * dpPerUnit >= 48.0f)
            assertTrue("${spec.id} physical height < 48dp", r.h * dpPerUnit >= 48.0f)
        }
    }

    @Test
    fun hudAndPagersUseVectorIconsInsteadOfAsciiFallbacksOrMenuText() {
        val hudSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/ui/NavalHudAndModals.kt").readText()
        val iconsSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/ui/NavalUiIcons.kt").readText()
        assertFalse("Top HUD must draw vector pause bars instead of raw '||'", hudSrc.contains("\"||\""))
        assertFalse("Top HUD must draw vector menu icon instead of 'MENU'", hudSrc.contains("\"MENU\""))
        assertFalse("Campaign pager must use chevron instead of '< PAGE 1'", hudSrc.contains("\"< PAGE 1\""))
        assertFalse("Campaign pager must use chevron instead of 'PAGE 2 >'", hudSrc.contains("\"PAGE 2 >\""))
        assertFalse("Campaign select must draw vector stars instead of ASCII '*'", hudSrc.contains("SET SAIL ["))
        assertFalse("Outcome modal must draw vector stars instead of ASCII '*'", hudSrc.contains("append('*')"))

        for (removedText in listOf("\"FURL\"", "\"BATTLE\"", "\"FULL\"", "\"ROUND\"", "\"CHAIN\"", "\"GRAPE\"", "\"PORT\"", "\"STBD\"", "\"CLOSING\"", "\"BOARD\"")) {
            assertFalse("Tactical rail must not render text-only $removedText", hudSrc.contains(removedText))
        }

        val requiredIconCalls = listOf(
            "NavalUiIcons.drawPauseIcon",
            "NavalUiIcons.drawMenuBarsIcon",
            "NavalUiIcons.drawDetachIcon",
            "NavalUiIcons.drawAttachIcon",
            "NavalUiIcons.drawNextSquadronIcon",
            "NavalUiIcons.drawSailIcon",
            "NavalUiIcons.drawFormationIcon",
            "NavalUiIcons.drawHelmIcon",
            "NavalUiIcons.drawRoundShotIcon",
            "NavalUiIcons.drawChainShotIcon",
            "NavalUiIcons.drawGrapeShotIcon",
            "NavalUiIcons.drawCannonIcon",
            "NavalUiIcons.drawGrappleHookIcon",
            "NavalUiIcons.drawCrossedSwordsIcon",
            "NavalUiIcons.drawShieldIcon",
            "NavalUiIcons.drawVolleyBurstIcon",
            "NavalUiIcons.drawRetreatIcon",
            "NavalUiIcons.drawQuickResolveIcon",
            "NavalUiIcons.drawStarIcon",
        )
        for (call in requiredIconCalls) {
            assertTrue("HUD must call $call", hudSrc.contains(call))
        }

        assertFalse("NavalUiIcons must avoid listOf allocations", iconsSrc.contains("listOf("))
        assertFalse("NavalUiIcons must avoid arrayOf allocations", iconsSrc.contains("arrayOf("))
        assertFalse("NavalUiIcons must avoid Color(...) allocations", iconsSrc.contains("Color("))
    }
}
