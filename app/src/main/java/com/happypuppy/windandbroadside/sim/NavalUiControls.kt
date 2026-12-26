package com.happypuppy.windandbroadside.sim

/**
 * Pure-Kotlin registry of Wind & Broadside (Art of War: High Seas) interactive controls,
 * safe-area HUD layout math, and text-fit scaling per common_ui/STANDARDS.md Section 2.4.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
enum class NavalControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
    TEXT_ONLY,
    ZONE,
}

enum class NavalControlScreen {
    HUD_TOP,
    CHART_RAIL,
    TACTICAL_RAIL,
    BOARDING_RAIL,
    BOARDING_ZONES,
    TITLE,
    CAMPAIGN_SELECT,
    CUSTOM_GENERATOR,
    PAUSE,
    OUTCOME,
    OPTIONS_SHOPPE,
    RESET_CONFIRM,
    ABOUT,
}

data class NavalIconControlSpec(
    val id: String,
    val screen: NavalControlScreen,
    val contentDescription: String,
    val tier: NavalControlTier,
    val bounds: SimRect,
    val hasToggleVisualState: Boolean = false,
)

/**
 * Mutable pixel inset holder updated from platform WindowInsets with zero per-frame allocations.
 */
class SafeAreaPixelInsets(
    var leftPx: Int = 0,
    var rightPx: Int = 0,
    var topPx: Int = 0,
    var bottomPx: Int = 0,
) {
    fun set(left: Int, right: Int, top: Int, bottom: Int) {
        leftPx = left
        rightPx = right
        topPx = top
        bottomPx = bottom
    }
}

/**
 * Platform-independent provider for pixel safe-area insets (display cutouts + mandatory gestures).
 */
fun interface SafeAreaInsetsSource {
    fun readPixelInsets(out: SafeAreaPixelInsets)
}

/**
 * World-space safe-area insets converted from physical screen pixels.
 */
class SafeAreaInsets(
    var left: Float = 0f,
    var right: Float = 0f,
    var top: Float = 0f,
    var bottom: Float = 0f,
) {
    fun setFromPixels(
        px: SafeAreaPixelInsets,
        screenW: Int,
        screenH: Int,
        worldW: Float,
        worldH: Float,
    ) {
        if (screenW <= 0 || screenH <= 0) {
            left = 0f
            right = 0f
            top = 0f
            bottom = 0f
            return
        }
        val scaleX = worldW / screenW.toFloat()
        val scaleY = worldH / screenH.toFloat()
        left = (px.leftPx * scaleX).coerceIn(0f, MAX_HORIZ_INSET)
        right = (px.rightPx * scaleX).coerceIn(0f, MAX_HORIZ_INSET)
        top = (px.topPx * scaleY).coerceIn(0f, MAX_VERT_INSET)
        bottom = (px.bottomPx * scaleY).coerceIn(0f, MAX_VERT_INSET)
    }

    companion object {
        const val MAX_HORIZ_INSET = 80f
        const val MAX_VERT_INSET = 44f
    }
}

/**
 * Pre-allocated, zero-GC viewport + safe-area HUD layout calculator.
 * Anchors top/bottom HUD bars cleanly to screen edges across 4:3, 3:2, 16:9, and 20:9 displays
 * and shifts controls inward from display cutouts and mandatory gesture insets.
 */
class HudSafeLayout {
    var leftX: Float = 0f
        private set
    var bottomY: Float = 0f
        private set
    var worldW: Float = NavalUiLayout.WORLD_W
        private set
    var worldH: Float = NavalUiLayout.WORLD_H
        private set

    var safeLeft: Float = 0f
        private set
    var safeRight: Float = NavalUiLayout.WORLD_W
        private set
    var safeBottom: Float = 0f
        private set
    var safeTop: Float = NavalUiLayout.WORLD_H
        private set

    var topBarY: Float = NavalUiLayout.WORLD_H - NavalUiLayout.TOP_BAR_H
        private set
    var topBarVisualHeight: Float = NavalUiLayout.TOP_BAR_H
        private set
    var topBarDy: Float = 0f
        private set

    var bottomBarY: Float = 0f
        private set
    var bottomBarTopY: Float = NavalUiLayout.BOTTOM_BAR_H
        private set
    var bottomBarVisualHeight: Float = NavalUiLayout.BOTTOM_BAR_H
        private set
    var bottomBarDy: Float = 0f
        private set

    var hudLeftDx: Float = 0f
        private set
    var hudRightDx: Float = 0f
        private set

    var tacticalRailLeft: Float = BASE_TACTICAL_LEFT
        private set
    var tacticalRailScale: Float = 1f
        private set

    var playfieldBottomY: Float = NavalUiLayout.BOTTOM_BAR_H
        private set
    var playfieldTopY: Float = NavalUiLayout.WORLD_H - NavalUiLayout.TOP_BAR_H
        private set
    val playfieldHeight: Float
        get() = (playfieldTopY - playfieldBottomY).coerceAtLeast(0f)

    fun update(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        insets: SafeAreaInsets,
    ) {
        update(leftX, bottomY, worldW, worldH, insets.left, insets.right, insets.top, insets.bottom)
    }

    fun update(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        insetLeft: Float = 0f,
        insetRight: Float = 0f,
        insetTop: Float = 0f,
        insetBottom: Float = 0f,
    ) {
        this.leftX = leftX
        this.bottomY = bottomY
        this.worldW = worldW
        this.worldH = worldH

        val clampedLeft = insetLeft.coerceIn(0f, SafeAreaInsets.MAX_HORIZ_INSET)
        val clampedRight = insetRight.coerceIn(0f, SafeAreaInsets.MAX_HORIZ_INSET)
        val clampedTop = insetTop.coerceIn(0f, SafeAreaInsets.MAX_VERT_INSET)
        val clampedBottom = insetBottom.coerceIn(0f, SafeAreaInsets.MAX_VERT_INSET)

        val topEdge = bottomY + worldH
        val rightEdge = leftX + worldW

        safeLeft = leftX + clampedLeft
        safeRight = rightEdge - clampedRight
        safeBottom = bottomY + clampedBottom
        safeTop = topEdge - clampedTop

        topBarY = safeTop - NavalUiLayout.TOP_BAR_H
        topBarVisualHeight = topEdge - topBarY
        topBarDy = topBarY - (NavalUiLayout.WORLD_H - NavalUiLayout.TOP_BAR_H)

        bottomBarY = bottomY
        bottomBarTopY = safeBottom + NavalUiLayout.BOTTOM_BAR_H
        bottomBarVisualHeight = bottomBarTopY - bottomY
        bottomBarDy = safeBottom

        hudLeftDx = maxOf(0f, safeLeft)
        hudRightDx = minOf(NavalUiLayout.WORLD_W, safeRight) - NavalUiLayout.WORLD_W

        val railLeft = maxOf(BASE_TACTICAL_LEFT, safeLeft + 8f)
        val railRight = minOf(BASE_TACTICAL_RIGHT, safeRight - 8f)
        val availSpan = (railRight - railLeft).coerceAtLeast(BASE_TACTICAL_SPAN * 0.72f)
        tacticalRailLeft = railLeft
        tacticalRailScale = (availSpan / BASE_TACTICAL_SPAN).coerceIn(0.72f, 1f)

        playfieldBottomY = bottomBarTopY
        playfieldTopY = topBarY
    }

    fun topBtnX(base: SimRect): Float = base.x + hudRightDx
    fun topBtnY(base: SimRect): Float = base.y + topBarDy

    fun chartBtnX(base: SimRect): Float = base.x + hudRightDx
    fun chartBtnY(base: SimRect): Float = base.y + bottomBarDy

    fun boardingLeftBtnX(base: SimRect): Float = base.x + hudLeftDx
    fun boardingRightBtnX(base: SimRect): Float = base.x + hudRightDx
    fun boardingBtnY(base: SimRect): Float = base.y + bottomBarDy

    fun tacticalBtnX(base: SimRect): Float =
        tacticalRailLeft + (base.x - BASE_TACTICAL_LEFT) * tacticalRailScale

    fun tacticalBtnW(base: SimRect): Float = base.w * tacticalRailScale
    fun tacticalBtnY(base: SimRect): Float = base.y + bottomBarDy

    fun topContains(base: SimRect, wx: Float, wy: Float): Boolean {
        val x = topBtnX(base)
        val y = topBtnY(base)
        return wx >= x && wx <= x + base.w && wy >= y && wy <= y + base.h
    }

    fun chartBottomContains(base: SimRect, wx: Float, wy: Float): Boolean {
        val x = chartBtnX(base)
        val y = chartBtnY(base)
        return wx >= x && wx <= x + base.w && wy >= y && wy <= y + base.h
    }

    fun tacticalBottomContains(base: SimRect, wx: Float, wy: Float): Boolean {
        val x = tacticalBtnX(base)
        val w = tacticalBtnW(base)
        val y = tacticalBtnY(base)
        return wx >= x && wx <= x + w && wy >= y && wy <= y + base.h
    }

    fun boardingLeftContains(base: SimRect, wx: Float, wy: Float): Boolean {
        val x = boardingLeftBtnX(base)
        val y = boardingBtnY(base)
        return wx >= x && wx <= x + base.w && wy >= y && wy <= y + base.h
    }

    fun boardingRightContains(base: SimRect, wx: Float, wy: Float): Boolean {
        val x = boardingRightBtnX(base)
        val y = boardingBtnY(base)
        return wx >= x && wx <= x + base.w && wy >= y && wy <= y + base.h
    }

    companion object {
        private const val BASE_TACTICAL_LEFT = 16f
        private const val BASE_TACTICAL_RIGHT = 948f
        private const val BASE_TACTICAL_SPAN = BASE_TACTICAL_RIGHT - BASE_TACTICAL_LEFT
    }
}

object NavalUiLayout {
    const val WORLD_W: Float = 960f
    const val WORLD_H: Float = 540f
    const val TOP_BAR_H: Float = 68f
    const val BOTTOM_BAR_H: Float = 76f
    const val BUTTON_ICON_W: Float = 18f
    const val BUTTON_ICON_GAP: Float = 8f

    /**
     * Pure-Kotlin proportional text-fit scale helper matching GameUiPrimitives.computeFittedScale.
     */
    fun fitTextScale(
        rawWidthAtUnitScale: Float,
        baseScale: Float,
        maxWidth: Float,
        minScale: Float = 0.28f,
    ): Float {
        val scaledWidth = rawWidthAtUnitScale * baseScale
        return if (maxWidth > 0f && scaledWidth > maxWidth) {
            (baseScale * (maxWidth / scaledWidth)).coerceAtLeast(minScale)
        } else {
            baseScale
        }
    }

    // Top HUD bar controls (base y = 472..540; all >= 64x64u -> >= 48.7dp on 411dp Pixel_10)
    val btnSpeedPause = SimRect(528f, 474f, 64f, 64f)
    val btnSpeedHalf = SimRect(600f, 474f, 64f, 64f)
    val btnSpeedOne = SimRect(672f, 474f, 64f, 64f)
    val btnSpeedTwo = SimRect(744f, 474f, 64f, 64f)
    val btnSpeedFour = SimRect(816f, 474f, 64f, 64f)
    val btnPauseTop = SimRect(888f, 474f, 64f, 64f)

    // Strategic Chart bottom rail (base y = 0..76; buttons y = 6..70, h = 64)
    val btnChartDetach = SimRect(510f, 6f, 96f, 64f)
    val btnChartAttach = SimRect(614f, 6f, 96f, 64f)
    val btnChartNextSq = SimRect(718f, 6f, 96f, 64f)
    val btnChartShoppe = SimRect(822f, 6f, 122f, 64f)

    // Tactical Sea bottom rail (11 buttons, all w >= 64, h = 64, gap >= 8)
    val btnSailFurl = SimRect(16f, 6f, 64f, 64f)
    val btnSailBattle = SimRect(88f, 6f, 76f, 64f)
    val btnSailFull = SimRect(172f, 6f, 64f, 64f)
    val btnOrderCycle = SimRect(244f, 6f, 108f, 64f)
    val btnAiHelm = SimRect(360f, 6f, 92f, 64f)
    val btnShotRound = SimRect(468f, 6f, 70f, 64f)
    val btnShotChain = SimRect(546f, 6f, 70f, 64f)
    val btnShotGrape = SimRect(624f, 6f, 70f, 64f)
    val btnFirePort = SimRect(702f, 6f, 76f, 64f)
    val btnFireStbd = SimRect(786f, 6f, 76f, 64f)
    val btnGrappleBoard = SimRect(870f, 6f, 78f, 64f)

    // Boarding bottom rail (5 buttons, all w >= 116, h = 64, gap >= 8)
    val btnStanceCharge = SimRect(16f, 6f, 116f, 64f)
    val btnStanceHold = SimRect(140f, 6f, 116f, 64f)
    val btnStanceVolley = SimRect(264f, 6f, 116f, 64f)
    val btnStanceRetreat = SimRect(388f, 6f, 116f, 64f)
    val btnQuickResolve = SimRect(752f, 6f, 192f, 64f)

    // 5 tappable cutaway deck zone bounds in virtual world coordinates (all >= 96u, >= 8u gaps)
    val boardingZoneRects: Map<DeckZone, SimRect> = mapOf(
        DeckZone.RAILING to SimRect(44f, 186f, 130f, 136f),
        DeckZone.MAIN_DECK to SimRect(184f, 182f, 326f, 140f),
        DeckZone.QUARTERDECK to SimRect(520f, 204f, 200f, 128f),
        DeckZone.POOP_DECK to SimRect(730f, 232f, 182f, 128f),
        DeckZone.RIGGING to SimRect(240f, 342f, 440f, 96f),
    )

    // Title screen (READY)
    val titleCard = SimRect(200f, 28f, 560f, 484f)
    val btnTitleCampaign = SimRect(240f, 200f, 232f, 64f)
    val btnTitleCustom = SimRect(488f, 200f, 232f, 64f)
    val btnTitleRuleset = SimRect(240f, 126f, 480f, 64f)
    val btnTitleShoppe = SimRect(240f, 52f, 232f, 64f)
    val btnTitleAbout = SimRect(488f, 52f, 232f, 64f)

    // Campaign Select
    val campaignCard = SimRect(60f, 16f, 840f, 508f)
    val btnCampPrevPage = SimRect(88f, 26f, 140f, 64f)
    val btnCampNextPage = SimRect(240f, 26f, 140f, 64f)
    val btnCampBack = SimRect(736f, 26f, 140f, 64f)
    val campaignRowRects: List<SimRect> = (0 until 5).map { i ->
        SimRect(88f, 386f - i * 72f, 784f, 64f)
    }

    // Custom Sea Generator
    val customCard = SimRect(110f, 14f, 740f, 512f)
    val btnCustomAdmiral = SimRect(140f, 318f, 326f, 64f)
    val btnCustomSeed = SimRect(494f, 318f, 326f, 64f)
    val btnCustomIslands = SimRect(140f, 246f, 326f, 64f)
    val btnCustomWind = SimRect(494f, 246f, 326f, 64f)
    val btnCustomSupply = SimRect(140f, 174f, 326f, 64f)
    val btnCustomFog = SimRect(494f, 174f, 326f, 64f)
    val btnCustomBatteries = SimRect(140f, 102f, 680f, 64f)
    val btnCustomBack = SimRect(140f, 26f, 200f, 64f)
    val btnCustomLaunch = SimRect(494f, 26f, 326f, 64f)

    // Pause modal
    val pauseCard = SimRect(270f, 66f, 420f, 408f)
    val btnPauseResume = SimRect(310f, 308f, 340f, 64f)
    val btnPauseShoppe = SimRect(310f, 234f, 340f, 64f)
    val btnPauseRestart = SimRect(310f, 160f, 340f, 64f)
    val btnPauseMenu = SimRect(310f, 86f, 340f, 64f)

    // Victory / Defeat modal
    val outcomeCard = SimRect(250f, 80f, 460f, 380f)
    val btnOutcomePrimary = SimRect(290f, 176f, 380f, 64f)
    val btnOutcomeSecondary = SimRect(290f, 100f, 380f, 64f)

    // Ye Olde Options Shoppe
    val shoppeCard = SimRect(60f, 12f, 840f, 516f)
    val btnShoppeClose = SimRect(820f, 452f, 64f, 64f)
    val btnOptMusic = SimRect(88f, 348f, 182f, 64f)
    val btnOptSfx = SimRect(278f, 348f, 182f, 64f)
    val btnOptAmbience = SimRect(88f, 276f, 182f, 64f)
    val btnOptHaptics = SimRect(278f, 276f, 182f, 64f)
    val btnOptReducedMotion = SimRect(88f, 164f, 372f, 64f)
    val btnOptResetProgress = SimRect(88f, 92f, 182f, 64f)
    val btnOptAbout = SimRect(278f, 92f, 182f, 64f)
    val btnOptRuleset = SimRect(490f, 348f, 386f, 64f)
    val btnOptWind = SimRect(490f, 276f, 189f, 64f)
    val btnOptSupply = SimRect(687f, 276f, 189f, 64f)
    val btnOptFog = SimRect(490f, 204f, 189f, 64f)
    val btnOptCannons = SimRect(687f, 204f, 189f, 64f)
    val btnOptBatteries = SimRect(490f, 132f, 189f, 64f)
    val btnOptAutoPause = SimRect(687f, 132f, 189f, 64f)

    // Reset Confirmation modal
    val resetCard = SimRect(270f, 134f, 420f, 272f)
    val btnResetCancel = SimRect(298f, 158f, 176f, 64f)
    val btnResetConfirm = SimRect(486f, 158f, 176f, 64f)

    // About modal
    val aboutCard = SimRect(210f, 28f, 540f, 484f)
    val btnAboutTopClose = SimRect(674f, 436f, 64f, 64f)
    val btnAboutPrivacy = SimRect(256f, 122f, 218f, 64f)
    val btnAboutRate = SimRect(486f, 122f, 218f, 64f)
    val btnAboutClose = SimRect(350f, 46f, 260f, 64f)
}

object NavalUiControls {
    // 64 virtual units = 48.7dp on a 411dp-tall landscape phone (Pixel_10), exceeding the 48dp floor
    const val MIN_TOUCH_TARGET: Float = 64f
    const val MIN_GAP: Float = 8f

    val ALL: List<NavalIconControlSpec> = listOf(
        // Top HUD bar (Tier 1 icon-only fleet-clock pause & pause-menu icon)
        NavalIconControlSpec("hud_speed_pause", NavalControlScreen.HUD_TOP, "Pause fleet clock", NavalControlTier.ICON_ONLY, NavalUiLayout.btnSpeedPause),
        NavalIconControlSpec("hud_menu", NavalControlScreen.HUD_TOP, "Open pause menu", NavalControlTier.ICON_ONLY, NavalUiLayout.btnPauseTop),

        // Strategic chart bottom rail (4 icon-based controls)
        NavalIconControlSpec("chart_detach", NavalControlScreen.CHART_RAIL, "Detach ship", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnChartDetach),
        NavalIconControlSpec("chart_attach", NavalControlScreen.CHART_RAIL, "Attach squadron", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnChartAttach),
        NavalIconControlSpec("chart_next_sq", NavalControlScreen.CHART_RAIL, "Next squadron", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnChartNextSq),
        NavalIconControlSpec("chart_shoppe", NavalControlScreen.CHART_RAIL, "Open options shoppe", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnChartShoppe),

        // Tactical Sea bottom rail (11 icon-based controls)
        NavalIconControlSpec("tac_sail_furl", NavalControlScreen.TACTICAL_RAIL, "Furl sails", NavalControlTier.ICON_ONLY, NavalUiLayout.btnSailFurl),
        NavalIconControlSpec("tac_sail_battle", NavalControlScreen.TACTICAL_RAIL, "Battle sails", NavalControlTier.ICON_ONLY, NavalUiLayout.btnSailBattle),
        NavalIconControlSpec("tac_sail_full", NavalControlScreen.TACTICAL_RAIL, "Full sails", NavalControlTier.ICON_ONLY, NavalUiLayout.btnSailFull),
        NavalIconControlSpec("tac_order_cycle", NavalControlScreen.TACTICAL_RAIL, "Cycle squadron order", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnOrderCycle),
        NavalIconControlSpec("tac_ai_helm", NavalControlScreen.TACTICAL_RAIL, "Toggle AI wingman helm", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnAiHelm, hasToggleVisualState = true),
        NavalIconControlSpec("tac_shot_round", NavalControlScreen.TACTICAL_RAIL, "Select round shot", NavalControlTier.ICON_ONLY, NavalUiLayout.btnShotRound),
        NavalIconControlSpec("tac_shot_chain", NavalControlScreen.TACTICAL_RAIL, "Select chain shot", NavalControlTier.ICON_ONLY, NavalUiLayout.btnShotChain),
        NavalIconControlSpec("tac_shot_grape", NavalControlScreen.TACTICAL_RAIL, "Select grape shot", NavalControlTier.ICON_ONLY, NavalUiLayout.btnShotGrape),
        NavalIconControlSpec("tac_fire_port", NavalControlScreen.TACTICAL_RAIL, "Fire port broadside", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnFirePort),
        NavalIconControlSpec("tac_fire_stbd", NavalControlScreen.TACTICAL_RAIL, "Fire starboard broadside", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnFireStbd),
        NavalIconControlSpec("tac_grapple_board", NavalControlScreen.TACTICAL_RAIL, "Grapple and board", NavalControlTier.ICON_ONLY, NavalUiLayout.btnGrappleBoard),

        // Deck Boarding bottom rail (5 icon-based controls)
        NavalIconControlSpec("board_charge", NavalControlScreen.BOARDING_RAIL, "Charge stance", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnStanceCharge),
        NavalIconControlSpec("board_hold", NavalControlScreen.BOARDING_RAIL, "Hold stance", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnStanceHold),
        NavalIconControlSpec("board_volley", NavalControlScreen.BOARDING_RAIL, "Volley stance", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnStanceVolley),
        NavalIconControlSpec("board_retreat", NavalControlScreen.BOARDING_RAIL, "Retreat stance", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnStanceRetreat),
        NavalIconControlSpec("board_quick_resolve", NavalControlScreen.BOARDING_RAIL, "Quick resolve boarding", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnQuickResolve),

        // Title screen
        NavalIconControlSpec("title_shoppe", NavalControlScreen.TITLE, "Open options shoppe", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnTitleShoppe),
        NavalIconControlSpec("title_about", NavalControlScreen.TITLE, "About Art of War: High Seas", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnTitleAbout),

        // Campaign select
        NavalIconControlSpec("campaign_prev_page", NavalControlScreen.CAMPAIGN_SELECT, "Previous campaign page", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnCampPrevPage),
        NavalIconControlSpec("campaign_next_page", NavalControlScreen.CAMPAIGN_SELECT, "Next campaign page", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnCampNextPage),
        NavalIconControlSpec("campaign_back", NavalControlScreen.CAMPAIGN_SELECT, "Back to title", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnCampBack),

        // Custom generator
        NavalIconControlSpec("custom_back", NavalControlScreen.CUSTOM_GENERATOR, "Back to title", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnCustomBack),

        // Pause modal
        NavalIconControlSpec("pause_shoppe", NavalControlScreen.PAUSE, "Open options shoppe", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnPauseShoppe),
        NavalIconControlSpec("pause_restart", NavalControlScreen.PAUSE, "Restart campaign", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnPauseRestart),
        NavalIconControlSpec("pause_menu", NavalControlScreen.PAUSE, "Return to main menu", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnPauseMenu),

        // Victory / Defeat modal
        NavalIconControlSpec("outcome_menu", NavalControlScreen.OUTCOME, "Return to main menu", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnOutcomeSecondary),

        // Ye Olde Options Shoppe
        NavalIconControlSpec("shoppe_close", NavalControlScreen.OPTIONS_SHOPPE, "Close options shoppe", NavalControlTier.ICON_ONLY, NavalUiLayout.btnShoppeClose),
        NavalIconControlSpec("shoppe_music", NavalControlScreen.OPTIONS_SHOPPE, "Toggle music", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnOptMusic, hasToggleVisualState = true),
        NavalIconControlSpec("shoppe_sfx", NavalControlScreen.OPTIONS_SHOPPE, "Toggle sound effects", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnOptSfx, hasToggleVisualState = true),
        NavalIconControlSpec("shoppe_ambience", NavalControlScreen.OPTIONS_SHOPPE, "Toggle ocean ambience loops", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnOptAmbience, hasToggleVisualState = true),
        NavalIconControlSpec("shoppe_haptics", NavalControlScreen.OPTIONS_SHOPPE, "Toggle haptic feedback", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnOptHaptics, hasToggleVisualState = true),
        NavalIconControlSpec("shoppe_reduced_motion", NavalControlScreen.OPTIONS_SHOPPE, "Toggle reduced motion", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnOptReducedMotion, hasToggleVisualState = true),
        NavalIconControlSpec("shoppe_about", NavalControlScreen.OPTIONS_SHOPPE, "About Art of War: High Seas", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnOptAbout),

        // About modal
        NavalIconControlSpec("about_close", NavalControlScreen.ABOUT, "Close about modal", NavalControlTier.ICON_ONLY, NavalUiLayout.btnAboutTopClose),
        NavalIconControlSpec("about_privacy", NavalControlScreen.ABOUT, "Open privacy policy", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnAboutPrivacy),
        NavalIconControlSpec("about_rate", NavalControlScreen.ABOUT, "Rate on Google Play", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnAboutRate),
    )

    /**
     * Complete registry of all 80 interactive controls across every screen/modal/zone
     * for automated physical 48dp touch-target and non-overlap verification.
     */
    val ALL_INTERACTIVE_CONTROLS: List<NavalIconControlSpec> = ALL + listOf(
        // Remaining Top HUD speed controls
        NavalIconControlSpec("hud_speed_half", NavalControlScreen.HUD_TOP, "0.5x fleet speed", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnSpeedHalf),
        NavalIconControlSpec("hud_speed_one", NavalControlScreen.HUD_TOP, "1x fleet speed", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnSpeedOne),
        NavalIconControlSpec("hud_speed_two", NavalControlScreen.HUD_TOP, "2x fleet speed", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnSpeedTwo),
        NavalIconControlSpec("hud_speed_four", NavalControlScreen.HUD_TOP, "4x fleet speed", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnSpeedFour),

        // Deck Boarding zones (5 zones)
        NavalIconControlSpec("zone_railing", NavalControlScreen.BOARDING_ZONES, "Railing deck zone", NavalControlTier.ZONE, NavalUiLayout.boardingZoneRects.getValue(DeckZone.RAILING)),
        NavalIconControlSpec("zone_main_deck", NavalControlScreen.BOARDING_ZONES, "Main deck zone", NavalControlTier.ZONE, NavalUiLayout.boardingZoneRects.getValue(DeckZone.MAIN_DECK)),
        NavalIconControlSpec("zone_quarterdeck", NavalControlScreen.BOARDING_ZONES, "Quarterdeck zone", NavalControlTier.ZONE, NavalUiLayout.boardingZoneRects.getValue(DeckZone.QUARTERDECK)),
        NavalIconControlSpec("zone_poop_deck", NavalControlScreen.BOARDING_ZONES, "Poop deck zone", NavalControlTier.ZONE, NavalUiLayout.boardingZoneRects.getValue(DeckZone.POOP_DECK)),
        NavalIconControlSpec("zone_rigging", NavalControlScreen.BOARDING_ZONES, "Rigging zone", NavalControlTier.ZONE, NavalUiLayout.boardingZoneRects.getValue(DeckZone.RIGGING)),

        // Remaining Title screen
        NavalIconControlSpec("title_campaign", NavalControlScreen.TITLE, "Select campaign", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnTitleCampaign),
        NavalIconControlSpec("title_custom", NavalControlScreen.TITLE, "Open custom sea generator", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnTitleCustom),
        NavalIconControlSpec("title_ruleset", NavalControlScreen.TITLE, "Switch ruleset preset", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnTitleRuleset),

        // Campaign rows (5)
        NavalIconControlSpec("campaign_row_0", NavalControlScreen.CAMPAIGN_SELECT, "Campaign row 1", NavalControlTier.TEXT_ONLY, NavalUiLayout.campaignRowRects[0]),
        NavalIconControlSpec("campaign_row_1", NavalControlScreen.CAMPAIGN_SELECT, "Campaign row 2", NavalControlTier.TEXT_ONLY, NavalUiLayout.campaignRowRects[1]),
        NavalIconControlSpec("campaign_row_2", NavalControlScreen.CAMPAIGN_SELECT, "Campaign row 3", NavalControlTier.TEXT_ONLY, NavalUiLayout.campaignRowRects[2]),
        NavalIconControlSpec("campaign_row_3", NavalControlScreen.CAMPAIGN_SELECT, "Campaign row 4", NavalControlTier.TEXT_ONLY, NavalUiLayout.campaignRowRects[3]),
        NavalIconControlSpec("campaign_row_4", NavalControlScreen.CAMPAIGN_SELECT, "Campaign row 5", NavalControlTier.TEXT_ONLY, NavalUiLayout.campaignRowRects[4]),

        // Remaining Custom Sea Generator
        NavalIconControlSpec("custom_admiral", NavalControlScreen.CUSTOM_GENERATOR, "Cycle admiral", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnCustomAdmiral),
        NavalIconControlSpec("custom_seed", NavalControlScreen.CUSTOM_GENERATOR, "Roll sea seed", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnCustomSeed),
        NavalIconControlSpec("custom_islands", NavalControlScreen.CUSTOM_GENERATOR, "Cycle island density", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnCustomIslands),
        NavalIconControlSpec("custom_wind", NavalControlScreen.CUSTOM_GENERATOR, "Cycle wind variability", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnCustomWind),
        NavalIconControlSpec("custom_supply", NavalControlScreen.CUSTOM_GENERATOR, "Toggle supply mode", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnCustomSupply),
        NavalIconControlSpec("custom_fog", NavalControlScreen.CUSTOM_GENERATOR, "Toggle fog of war", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnCustomFog),
        NavalIconControlSpec("custom_batteries", NavalControlScreen.CUSTOM_GENERATOR, "Toggle coastal batteries", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnCustomBatteries),
        NavalIconControlSpec("custom_launch", NavalControlScreen.CUSTOM_GENERATOR, "Launch custom sea", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnCustomLaunch),

        // Remaining Pause & Outcome
        NavalIconControlSpec("pause_resume", NavalControlScreen.PAUSE, "Resume active play", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnPauseResume),
        NavalIconControlSpec("outcome_primary", NavalControlScreen.OUTCOME, "Continue or retry", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOutcomePrimary),

        // Remaining Options Shoppe
        NavalIconControlSpec("shoppe_reset_progress", NavalControlScreen.OPTIONS_SHOPPE, "Reset campaign progress", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOptResetProgress),
        NavalIconControlSpec("shoppe_ruleset", NavalControlScreen.OPTIONS_SHOPPE, "Switch ruleset", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOptRuleset),
        NavalIconControlSpec("shoppe_wind", NavalControlScreen.OPTIONS_SHOPPE, "Toggle realistic wind", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOptWind),
        NavalIconControlSpec("shoppe_supply", NavalControlScreen.OPTIONS_SHOPPE, "Toggle supply mode", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOptSupply),
        NavalIconControlSpec("shoppe_fog", NavalControlScreen.OPTIONS_SHOPPE, "Toggle fog of war", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOptFog),
        NavalIconControlSpec("shoppe_cannons", NavalControlScreen.OPTIONS_SHOPPE, "Toggle cannon aim mode", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOptCannons),
        NavalIconControlSpec("shoppe_batteries", NavalControlScreen.OPTIONS_SHOPPE, "Toggle coastal batteries", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOptBatteries),
        NavalIconControlSpec("shoppe_auto_pause", NavalControlScreen.OPTIONS_SHOPPE, "Toggle auto-pause on encounter", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnOptAutoPause),

        // Reset confirm modal
        NavalIconControlSpec("reset_cancel", NavalControlScreen.RESET_CONFIRM, "Cancel progress reset", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnResetCancel),
        NavalIconControlSpec("reset_confirm", NavalControlScreen.RESET_CONFIRM, "Confirm progress reset", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnResetConfirm),

        // Remaining About modal
        NavalIconControlSpec("about_bottom_close", NavalControlScreen.ABOUT, "Close about dialog", NavalControlTier.TEXT_ONLY, NavalUiLayout.btnAboutClose),
    )
}
