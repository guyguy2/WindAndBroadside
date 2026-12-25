package com.happypuppy.windandbroadside.sim

/**
 * Pure-Kotlin registry of Wind & Broadside (Art of War: High Seas) icon controls
 * per common_ui/STANDARDS.md Section 2.4. Zero android.* or com.badlogic.gdx.* imports.
 */
enum class NavalControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
}

enum class NavalControlScreen {
    HUD_TOP,
    CHART_RAIL,
    TITLE,
    CAMPAIGN_SELECT,
    CUSTOM_GENERATOR,
    PAUSE,
    OUTCOME,
    OPTIONS_SHOPPE,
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

object NavalUiLayout {
    const val WORLD_W: Float = 960f
    const val WORLD_H: Float = 540f
    const val BUTTON_ICON_W: Float = 18f
    const val BUTTON_ICON_GAP: Float = 8f

    // Top HUD bar controls
    val btnSpeedPause = SimRect(584f, 490f, 52f, 48f)
    val btnPauseTop = SimRect(892f, 490f, 56f, 48f)

    // Strategic Chart bottom rail
    val btnChartShoppe = SimRect(822f, 14f, 122f, 48f)

    // Title screen
    val btnTitleShoppe = SimRect(240f, 94f, 232f, 52f)
    val btnTitleAbout = SimRect(488f, 94f, 232f, 52f)

    // Campaign Select
    val btnCampPrevPage = SimRect(88f, 40f, 140f, 48f)
    val btnCampNextPage = SimRect(240f, 40f, 140f, 48f)
    val btnCampBack = SimRect(736f, 40f, 140f, 48f)

    // Custom Sea Generator
    val btnCustomBack = SimRect(140f, 56f, 200f, 56f)

    // Pause modal
    val btnPauseShoppe = SimRect(310f, 252f, 340f, 52f)
    val btnPauseRestart = SimRect(310f, 188f, 340f, 52f)
    val btnPauseMenu = SimRect(310f, 124f, 340f, 52f)

    // Victory / Defeat modal
    val btnOutcomeSecondary = SimRect(290f, 120f, 380f, 52f)

    // Ye Olde Options Shoppe
    val shoppeCard = SimRect(60f, 20f, 840f, 500f)
    val btnShoppeClose = SimRect(824f, 456f, 52f, 48f)
    val btnOptMusic = SimRect(88f, 356f, 182f, 48f)
    val btnOptSfx = SimRect(278f, 356f, 182f, 48f)
    val btnOptAmbience = SimRect(88f, 300f, 182f, 48f)
    val btnOptHaptics = SimRect(278f, 300f, 182f, 48f)
    val btnOptReducedMotion = SimRect(88f, 198f, 372f, 48f)
    val btnOptAbout = SimRect(278f, 108f, 182f, 48f)

    // About modal
    val aboutCard = SimRect(210f, 52f, 540f, 436f)
    val btnAboutTopClose = SimRect(690f, 428f, 48f, 48f)
    val btnAboutPrivacy = SimRect(256f, 148f, 218f, 48f)
    val btnAboutRate = SimRect(486f, 148f, 218f, 48f)
}

object NavalUiControls {
    const val MIN_TOUCH_TARGET: Float = 48f
    const val MIN_GAP: Float = 8f

    val ALL: List<NavalIconControlSpec> = listOf(
        // Top HUD bar (Tier 1 icon-only fleet-clock pause & pause-menu icon)
        NavalIconControlSpec("hud_speed_pause", NavalControlScreen.HUD_TOP, "Pause fleet clock", NavalControlTier.ICON_ONLY, NavalUiLayout.btnSpeedPause),
        NavalIconControlSpec("hud_menu", NavalControlScreen.HUD_TOP, "Open pause menu", NavalControlTier.ICON_ONLY, NavalUiLayout.btnPauseTop),

        // Strategic chart bottom rail
        NavalIconControlSpec("chart_shoppe", NavalControlScreen.CHART_RAIL, "Open options shoppe", NavalControlTier.ICON_AND_LABEL, NavalUiLayout.btnChartShoppe),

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
}
