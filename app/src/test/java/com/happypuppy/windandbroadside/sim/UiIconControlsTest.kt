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
        assertTrue("Registry must cover all screens", controls.size >= 22)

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
            setOf("shoppe_music", "shoppe_sfx", "shoppe_ambience", "shoppe_haptics", "shoppe_reduced_motion"),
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
    fun hudAndPagersUseVectorIconsInsteadOfAsciiFallbacksOrMenuText() {
        val hudSrc = resolveFile("src/main/java/com/happypuppy/windandbroadside/ui/NavalHudAndModals.kt").readText()
        assertFalse("Top HUD must draw vector pause bars instead of raw '||'", hudSrc.contains("\"||\""))
        assertFalse("Top HUD must draw vector menu icon instead of 'MENU'", hudSrc.contains("\"MENU\""))
        assertFalse("Campaign pager must use chevron instead of '< PAGE 1'", hudSrc.contains("\"< PAGE 1\""))
        assertFalse("Campaign pager must use chevron instead of 'PAGE 2 >'", hudSrc.contains("\"PAGE 2 >\""))
        assertTrue("HUD must call NavalUiIcons.drawPauseIcon", hudSrc.contains("NavalUiIcons.drawPauseIcon"))
        assertTrue("HUD must call NavalUiIcons.drawMenuBarsIcon", hudSrc.contains("NavalUiIcons.drawMenuBarsIcon"))
    }
}
