package com.happypuppy.windandbroadside.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.windandbroadside.render.NavalSprites
import com.happypuppy.windandbroadside.sim.BoardingStance
import com.happypuppy.windandbroadside.sim.CannonMode
import com.happypuppy.windandbroadside.sim.Faction
import com.happypuppy.windandbroadside.sim.GamePhase
import com.happypuppy.windandbroadside.sim.HudSafeLayout
import com.happypuppy.windandbroadside.sim.NavalEngine
import com.happypuppy.windandbroadside.sim.NavalUiLayout
import com.happypuppy.windandbroadside.sim.Ruleset
import com.happypuppy.windandbroadside.sim.SafeAreaInsets
import com.happypuppy.windandbroadside.sim.SailTrim
import com.happypuppy.windandbroadside.sim.SeaCampaignCatalog
import com.happypuppy.windandbroadside.sim.ShotType
import com.happypuppy.windandbroadside.sim.SimRect
import com.happypuppy.windandbroadside.sim.SquadronOrder
import com.happypuppy.windandbroadside.sim.SupplyMode
import com.happypuppy.windandbroadside.sim.TacticalBroadsideSystem
import com.happypuppy.windandbroadside.sim.WindAndSailingPhysics
import kotlin.math.sin

/**
 * Option A Dark-First HUD, Contextual Helm/Gunnery Rail, and Modal Overlays.
 * All interactive buttons meet >= 64 virtual unit touch targets (>= 48.7dp on Pixel_10) with >= 8u gaps,
 * honor display-cutout / gesture safe-area insets, anchor cleanly on tablets, and stay allocation-free in render().
 */
class NavalHudAndModals(
    private val sprites: NavalSprites,
    private val buildInfo: AppBuildInfo,
) {
    private val layout = GlyphLayout()
    private val bannerColor = Color(0.067f, 0.094f, 0.173f, 0.90f)
    private val splashBackdropColor = Color(0.043f, 0.063f, 0.125f, 1f)
    private val splashTextColor = Color(0.97f, 0.98f, 0.99f, 1f)
    private val splashAccentColor = Color(0.13f, 0.83f, 0.93f, 1f)
    private val splashHintColor = Color(0.58f, 0.64f, 0.72f, 1f)
    private val splashTrackColor = Color(0.17f, 0.23f, 0.36f, 1f)

    // Pre-allocated zero-GC string buffers and cached ammo count strings for per-frame text
    private val sbPrimary = StringBuilder(96)
    private val sbSecondary = StringBuilder(96)
    private val cachedCounts = Array(1000) { it.toString() }
    private val grapplePulseColor = Color(0.97f, 0.98f, 0.99f, 0.65f)
    private val aboutVersionText = "v${buildInfo.versionName} (${buildInfo.versionCode}) - Happy Puppy Apps - MIT (c) 2026 guyguy2"

    private var bannerText: String = ""
    private var bannerTimer: Float = 0f
    private var bannerWarn: Boolean = false
    private var hudPulseTimer: Float = 0f

    var campaignPage: Int = 0 // 0 = Campaigns 1..5, 1 = Campaigns 6..10
    val hudLayout = HudSafeLayout()

    // Top HUD bar controls
    val btnSpeedPause = NavalUiLayout.btnSpeedPause
    val btnSpeedHalf = NavalUiLayout.btnSpeedHalf
    val btnSpeedOne = NavalUiLayout.btnSpeedOne
    val btnSpeedTwo = NavalUiLayout.btnSpeedTwo
    val btnSpeedFour = NavalUiLayout.btnSpeedFour
    val btnPauseTop = NavalUiLayout.btnPauseTop

    // Bottom Contextual Rail (Strategic Chart)
    val btnChartDetach = NavalUiLayout.btnChartDetach
    val btnChartAttach = NavalUiLayout.btnChartAttach
    val btnChartNextSq = NavalUiLayout.btnChartNextSq
    val btnChartShoppe = NavalUiLayout.btnChartShoppe

    // Tactical Left Rail: Sail Trim + Squadron Order
    val btnSailFurl = NavalUiLayout.btnSailFurl
    val btnSailBattle = NavalUiLayout.btnSailBattle
    val btnSailFull = NavalUiLayout.btnSailFull
    val btnOrderCycle = NavalUiLayout.btnOrderCycle
    val btnAiHelm = NavalUiLayout.btnAiHelm

    // Tactical Right Rail: Shot Selector, Port/Stbd Broadsides, Grapple/Board
    val btnShotRound = NavalUiLayout.btnShotRound
    val btnShotChain = NavalUiLayout.btnShotChain
    val btnShotGrape = NavalUiLayout.btnShotGrape
    val btnFirePort = NavalUiLayout.btnFirePort
    val btnFireStbd = NavalUiLayout.btnFireStbd
    val btnGrappleBoard = NavalUiLayout.btnGrappleBoard

    // Boarding Bottom Rail
    val btnStanceCharge = NavalUiLayout.btnStanceCharge
    val btnStanceHold = NavalUiLayout.btnStanceHold
    val btnStanceVolley = NavalUiLayout.btnStanceVolley
    val btnStanceRetreat = NavalUiLayout.btnStanceRetreat
    val btnQuickResolve = NavalUiLayout.btnQuickResolve

    // Title Screen (READY)
    val titleCard = NavalUiLayout.titleCard
    val btnTitleCampaign = NavalUiLayout.btnTitleCampaign
    val btnTitleCustom = NavalUiLayout.btnTitleCustom
    val btnTitleRuleset = NavalUiLayout.btnTitleRuleset
    val btnTitleShoppe = NavalUiLayout.btnTitleShoppe
    val btnTitleAbout = NavalUiLayout.btnTitleAbout

    // Campaign Select Screen
    val campaignCard = NavalUiLayout.campaignCard
    val btnCampPrevPage = NavalUiLayout.btnCampPrevPage
    val btnCampNextPage = NavalUiLayout.btnCampNextPage
    val btnCampBack = NavalUiLayout.btnCampBack
    val campaignRowRects: List<SimRect> = NavalUiLayout.campaignRowRects

    // Custom Sea Generator Screen
    val customCard = NavalUiLayout.customCard
    val btnCustomAdmiral = NavalUiLayout.btnCustomAdmiral
    val btnCustomSeed = NavalUiLayout.btnCustomSeed
    val btnCustomIslands = NavalUiLayout.btnCustomIslands
    val btnCustomWind = NavalUiLayout.btnCustomWind
    val btnCustomSupply = NavalUiLayout.btnCustomSupply
    val btnCustomFog = NavalUiLayout.btnCustomFog
    val btnCustomBatteries = NavalUiLayout.btnCustomBatteries
    val btnCustomLaunch = NavalUiLayout.btnCustomLaunch
    val btnCustomBack = NavalUiLayout.btnCustomBack
    private val customSecondaryButtons = arrayOf(
        btnCustomAdmiral,
        btnCustomSeed,
        btnCustomIslands,
        btnCustomWind,
        btnCustomSupply,
        btnCustomFog,
        btnCustomBatteries,
        btnCustomBack,
    )

    // Pause Modal
    val pauseCard = NavalUiLayout.pauseCard
    val btnPauseResume = NavalUiLayout.btnPauseResume
    val btnPauseShoppe = NavalUiLayout.btnPauseShoppe
    val btnPauseRestart = NavalUiLayout.btnPauseRestart
    val btnPauseMenu = NavalUiLayout.btnPauseMenu

    // Victory / Defeat Modal
    val outcomeCard = NavalUiLayout.outcomeCard
    val btnOutcomePrimary = NavalUiLayout.btnOutcomePrimary
    val btnOutcomeSecondary = NavalUiLayout.btnOutcomeSecondary

    // Ye Olde Options Shoppe Modal
    val shoppeCard = NavalUiLayout.shoppeCard
    val btnShoppeClose = NavalUiLayout.btnShoppeClose
    val btnOptMusic = NavalUiLayout.btnOptMusic
    val btnOptSfx = NavalUiLayout.btnOptSfx
    val btnOptAmbience = NavalUiLayout.btnOptAmbience
    val btnOptHaptics = NavalUiLayout.btnOptHaptics
    val btnOptReducedMotion = NavalUiLayout.btnOptReducedMotion
    val btnOptResetProgress = NavalUiLayout.btnOptResetProgress
    val btnOptAbout = NavalUiLayout.btnOptAbout
    val btnOptRuleset = NavalUiLayout.btnOptRuleset
    val btnOptWind = NavalUiLayout.btnOptWind
    val btnOptSupply = NavalUiLayout.btnOptSupply
    val btnOptFog = NavalUiLayout.btnOptFog
    val btnOptCannons = NavalUiLayout.btnOptCannons
    val btnOptBatteries = NavalUiLayout.btnOptBatteries
    val btnOptAutoPause = NavalUiLayout.btnOptAutoPause

    // Reset Confirmation Modal
    val resetCard = NavalUiLayout.resetCard
    val btnResetCancel = NavalUiLayout.btnResetCancel
    val btnResetConfirm = NavalUiLayout.btnResetConfirm

    // About Modal
    val aboutCard = NavalUiLayout.aboutCard
    val btnAboutTopClose = NavalUiLayout.btnAboutTopClose
    val btnAboutPrivacy = NavalUiLayout.btnAboutPrivacy
    val btnAboutRate = NavalUiLayout.btnAboutRate
    val btnAboutClose = NavalUiLayout.btnAboutClose

    fun updateLayout(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        safeInsets: SafeAreaInsets,
    ) {
        hudLayout.update(leftX, bottomY, worldW, worldH, safeInsets)
    }

    private fun fittedScaleForIconButton(rectW: Float, label: CharSequence, baseScale: Float): Float {
        val maxTextW = (rectW - NavalUiLayout.BUTTON_ICON_W - NavalUiLayout.BUTTON_ICON_GAP - 14f).coerceAtLeast(24f)
        return GameUiPrimitives.computeFittedScale(sprites.font, layout, label, baseScale, maxTextW)
    }

    private fun measureButtonWithIconStartX(centerX: Float, rectW: Float, label: CharSequence, baseScale: Float): Float {
        val fitted = fittedScaleForIconButton(rectW, label, baseScale)
        sprites.font.data.setScale(fitted)
        layout.setText(sprites.font, label)
        val totalW = NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP + layout.width
        return centerX - totalW * 0.5f
    }

    private fun measureButtonWithIconStartX(rect: SimRect, label: CharSequence, baseScale: Float): Float =
        measureButtonWithIconStartX(rect.centerX, rect.w, label, baseScale)

    private fun drawSpeedButton(shapes: ShapeRenderer, base: SimRect, active: Boolean) {
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            hudLayout.topBtnX(base),
            hudLayout.topBtnY(base),
            base.w,
            base.h,
            8f,
            if (active) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED,
        )
    }

    private fun drawSpeedLabel(batch: SpriteBatch, base: SimRect, lbl: CharSequence, active: Boolean) {
        val x = hudLayout.topBtnX(base)
        val y = hudLayout.topBtnY(base)
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            lbl,
            x + base.w * 0.5f,
            y + base.h * 0.5f,
            scale = 0.62f,
            maxWidth = base.w - 8f,
            color = if (active) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
        )
    }

    private fun drawTacticalButton(shapes: ShapeRenderer, base: SimRect, bg: Color) {
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            hudLayout.tacticalBtnX(base),
            hudLayout.tacticalBtnY(base),
            hudLayout.tacticalBtnW(base),
            base.h,
            8f,
            bg,
        )
    }

    private fun drawTacticalLabel(
        batch: SpriteBatch,
        base: SimRect,
        text: CharSequence,
        yOffset: Float,
        scale: Float,
        color: Color,
    ) {
        val x = hudLayout.tacticalBtnX(base)
        val w = hudLayout.tacticalBtnW(base)
        val y = hudLayout.tacticalBtnY(base)
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            text,
            x + w * 0.5f,
            y + base.h * 0.5f + yOffset,
            scale = scale,
            maxWidth = (w - 8f).coerceAtLeast(20f),
            color = color,
        )
    }

    private fun ammoCountText(ammo: Int): CharSequence {
        if (ammo in cachedCounts.indices) return cachedCounts[ammo]
        sbPrimary.setLength(0)
        sbPrimary.append(ammo)
        return sbPrimary
    }

    private fun resolveActiveOrder(engine: NavalEngine): SquadronOrder {
        val map = engine.strategicMap ?: return SquadronOrder.LINE_AHEAD
        val battle = engine.tacticalBattle ?: return SquadronOrder.LINE_AHEAD
        for (i in map.squadrons.indices) {
            val sq = map.squadrons[i]
            if (sq.id == battle.playerSquadronId) return sq.order
        }
        return SquadronOrder.LINE_AHEAD
    }

    private fun drawTacticalReloadBar(shapes: ShapeRenderer, base: SimRect, progress: Float) {
        val w = (hudLayout.tacticalBtnW(base) - 8f).coerceAtLeast(8f)
        val fillW = w * progress.coerceIn(0f, 1f)
        if (fillW < 1f) return
        val x = hudLayout.tacticalBtnX(base) + 4f
        val y = hudLayout.tacticalBtnY(base) + 3f
        GameUiPrimitives.drawRoundedRectFilled(shapes, x, y, fillW, 4f, 2f, GameUiPalette.ACCENT_WARN)
    }

    private fun toggleBg(on: Boolean): Color =
        if (on) GameUiPalette.SURFACE_ELEVATED else GameUiPalette.BG_CANVAS

    private fun drawToggleBtn(shapes: ShapeRenderer, r: SimRect, on: Boolean) {
        GameUiPrimitives.drawButtonFilled(shapes, r, toggleBg(on), 10f)
        shapes.color = if (on) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE
        shapes.rect(r.x, r.y, 4f, r.h)
    }

    fun showBanner(text: String, warn: Boolean = false) {
        bannerText = text
        bannerWarn = warn
        bannerTimer = 2.6f
    }

    fun update(dt: Float) {
        if (bannerTimer > 0f) {
            bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
        }
        hudPulseTimer = (hudPulseTimer + dt) % 6.2831855f
    }

    fun render(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        splash: StartupSplashController,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        systemReducedMotion: Boolean = false,
    ) {
        // 1. Gameplay Top HUD + Contextual Bottom Rail during active/paused naval views
        val inWorld = engine.phase == GamePhase.STRATEGIC_CHART ||
            engine.phase == GamePhase.TACTICAL_SEA ||
            engine.phase == GamePhase.DECK_BOARDING ||
            engine.phase == GamePhase.PAUSED
        if (inWorld) {
            renderTopAndBottomHud(
                batch,
                shapes,
                engine,
                leftX,
                worldW,
                effectiveReducedMotion = systemReducedMotion || engine.settings.reducedMotion,
            )
        }

        // 2. Transient Banner Toast (anchored cleanly below top HUD bar across all aspect ratios)
        if (bannerTimer > 0f && inWorld && !engine.showOptionsShoppe && !engine.showAboutModal && engine.phase != GamePhase.PAUSED) {
            val bannerY = hudLayout.topBarY - 40f
            GameUiPrimitives.enableAlphaBlend()
            shapes.begin(ShapeRenderer.ShapeType.Filled)
            GameUiPrimitives.drawRoundedRectFilled(shapes, 240f, bannerY, 480f, 34f, 10f, bannerColor)
            shapes.end()
            batch.begin()
            GameUiPrimitives.drawFittedCenteredText(
                batch,
                sprites.font,
                layout,
                bannerText,
                480f,
                bannerY + 17f,
                scale = 0.68f,
                maxWidth = 456f,
                color = if (bannerWarn) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_PRIMARY,
            )
            batch.end()
        }

        // 3. Full-Screen Menus & Modals (including underlying Title reveal during splash fade-out)
        when {
            engine.phase == GamePhase.READY || (engine.phase == GamePhase.INTRO && splash.isRevealingUnderlying) ->
                renderTitleScreen(batch, shapes, engine, leftX, bottomY, worldW, worldH)
            engine.phase == GamePhase.CAMPAIGN_SELECT ->
                renderCampaignSelect(batch, shapes, engine, leftX, bottomY, worldW, worldH)
            engine.phase == GamePhase.CUSTOM_GENERATOR ->
                renderCustomGenerator(batch, shapes, engine, leftX, bottomY, worldW, worldH)
            engine.phase == GamePhase.PAUSED -> if (!engine.showOptionsShoppe && !engine.showAboutModal && !engine.showResetConfirm) {
                renderPauseModal(batch, shapes, engine, leftX, bottomY, worldW, worldH)
            }
            engine.phase == GamePhase.VICTORY ->
                renderOutcomeModal(batch, shapes, engine, victory = true, leftX, bottomY, worldW, worldH)
            engine.phase == GamePhase.DEFEAT ->
                renderOutcomeModal(batch, shapes, engine, victory = false, leftX, bottomY, worldW, worldH)
        }

        // 4. Stacked Modals: Options Shoppe -> About -> Reset Confirmation
        if (engine.showOptionsShoppe) {
            renderOptionsShoppe(batch, shapes, engine, leftX, bottomY, worldW, worldH, systemReducedMotion)
        }
        if (engine.showAboutModal) {
            renderAboutModal(batch, shapes, leftX, bottomY, worldW, worldH)
        }
        if (engine.showResetConfirm) {
            renderResetConfirmModal(batch, shapes, leftX, bottomY, worldW, worldH)
        }

        // 5. Happy Puppy Studio Intro Splash (covers everything until dismissed)
        if (splash.isActive) {
            renderIntroSplash(batch, shapes, splash, leftX, bottomY, worldW, worldH)
        }
    }

    private fun renderTopAndBottomHud(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        leftX: Float,
        worldW: Float,
        effectiveReducedMotion: Boolean,
    ) {
        val map = engine.strategicMap
        val topBarY = hudLayout.topBarY
        val bottomBarY = hudLayout.bottomBarY
        val bottomBarTopY = hudLayout.bottomBarTopY

        val shoppeX = hudLayout.chartBtnX(btnChartShoppe)
        val shoppeY = hudLayout.chartBtnY(btnChartShoppe)
        val chartShoppeStartX = measureButtonWithIconStartX(shoppeX + btnChartShoppe.w * 0.5f, btnChartShoppe.w, "SHOPPE", 0.52f)

        val boarding = engine.boardingState
        val quickResolveReady = boarding?.canQuickResolve == true
        val quickResolveLabel = if (quickResolveReady) "QUICK RESOLVE" else "TAP DECK ZONES"
        val chargeX = hudLayout.boardingLeftBtnX(btnStanceCharge)
        val holdX = hudLayout.boardingLeftBtnX(btnStanceHold)
        val volleyX = hudLayout.boardingLeftBtnX(btnStanceVolley)
        val retreatX = hudLayout.boardingLeftBtnX(btnStanceRetreat)
        val quickX = hudLayout.boardingRightBtnX(btnQuickResolve)
        val boardingY = hudLayout.boardingBtnY(btnStanceCharge)
        var chargeScale = 0.54f
        var holdScale = 0.54f
        var volleyScale = 0.54f
        var retreatScale = 0.54f
        var quickScale = 0.54f
        var chargeStartX = chargeX
        var holdStartX = holdX
        var volleyStartX = volleyX
        var retreatStartX = retreatX
        var quickStartX = quickX
        if (engine.phase == GamePhase.DECK_BOARDING) {
            chargeScale = fittedScaleForIconButton(btnStanceCharge.w, "CHARGE", 0.54f)
            holdScale = fittedScaleForIconButton(btnStanceHold.w, "HOLD", 0.54f)
            volleyScale = fittedScaleForIconButton(btnStanceVolley.w, "VOLLEY", 0.54f)
            retreatScale = fittedScaleForIconButton(btnStanceRetreat.w, "RETREAT", 0.54f)
            quickScale = fittedScaleForIconButton(btnQuickResolve.w, quickResolveLabel, 0.54f)
            chargeStartX = measureButtonWithIconStartX(chargeX + btnStanceCharge.w * 0.5f, btnStanceCharge.w, "CHARGE", chargeScale)
            holdStartX = measureButtonWithIconStartX(holdX + btnStanceHold.w * 0.5f, btnStanceHold.w, "HOLD", holdScale)
            volleyStartX = measureButtonWithIconStartX(volleyX + btnStanceVolley.w * 0.5f, btnStanceVolley.w, "VOLLEY", volleyScale)
            retreatStartX = measureButtonWithIconStartX(retreatX + btnStanceRetreat.w * 0.5f, btnStanceRetreat.w, "RETREAT", retreatScale)
            quickStartX = measureButtonWithIconStartX(quickX + btnQuickResolve.w * 0.5f, btnQuickResolve.w, quickResolveLabel, quickScale)
        }

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        // Top HUD bar (extends flush to screen top edge on tablets and cutout devices)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, topBarY, worldW, hudLayout.topBarVisualHeight)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, topBarY - 2f, worldW, 2f)

        // Speed buttons + Pause menu icon
        drawSpeedButton(shapes, btnSpeedPause, engine.timeScale == 0f)
        NavalUiIcons.drawPauseIcon(
            shapes,
            hudLayout.topBtnX(btnSpeedPause) + btnSpeedPause.w * 0.5f,
            hudLayout.topBtnY(btnSpeedPause) + btnSpeedPause.h * 0.5f,
            if (engine.timeScale == 0f) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
            scale = 0.96f,
        )
        drawSpeedButton(shapes, btnSpeedHalf, engine.timeScale == 0.5f)
        drawSpeedButton(shapes, btnSpeedOne, engine.timeScale == 1.0f)
        drawSpeedButton(shapes, btnSpeedTwo, engine.timeScale == 2.0f)
        drawSpeedButton(shapes, btnSpeedFour, engine.timeScale == 4.0f)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            hudLayout.topBtnX(btnPauseTop),
            hudLayout.topBtnY(btnPauseTop),
            btnPauseTop.w,
            btnPauseTop.h,
            8f,
            GameUiPalette.SURFACE_ELEVATED,
        )
        NavalUiIcons.drawMenuBarsIcon(
            shapes,
            hudLayout.topBtnX(btnPauseTop) + btnPauseTop.w * 0.5f,
            hudLayout.topBtnY(btnPauseTop) + btnPauseTop.h * 0.5f,
            GameUiPalette.TEXT_PRIMARY,
            scale = 1.05f,
        )

        // Bottom Contextual Rail (extends flush to screen bottom edge on tablets and gesture-bar phones)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, bottomBarY, worldW, hudLayout.bottomBarVisualHeight)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, bottomBarTopY, worldW, 2f)

        when (engine.phase) {
            GamePhase.STRATEGIC_CHART, GamePhase.PAUSED -> {
                if (engine.tacticalBattle == null && engine.boardingState == null) {
                    val detachX = hudLayout.chartBtnX(btnChartDetach)
                    val attachX = hudLayout.chartBtnX(btnChartAttach)
                    val nextSqX = hudLayout.chartBtnX(btnChartNextSq)
                    val chartY = hudLayout.chartBtnY(btnChartDetach)
                    GameUiPrimitives.drawRoundedRectFilled(shapes, detachX, chartY, btnChartDetach.w, btnChartDetach.h, 10f, GameUiPalette.SURFACE_ELEVATED)
                    GameUiPrimitives.drawRoundedRectFilled(shapes, attachX, chartY, btnChartAttach.w, btnChartAttach.h, 10f, GameUiPalette.SURFACE_ELEVATED)
                    GameUiPrimitives.drawRoundedRectFilled(shapes, nextSqX, chartY, btnChartNextSq.w, btnChartNextSq.h, 10f, GameUiPalette.SURFACE_ELEVATED)
                    GameUiPrimitives.drawRoundedRectFilled(shapes, shoppeX, shoppeY, btnChartShoppe.w, btnChartShoppe.h, 10f, GameUiPalette.ACCENT_PRIMARY)
                    if (engine.phase == GamePhase.STRATEGIC_CHART) {
                        val iconCy = chartY + 41f
                        NavalUiIcons.drawDetachIcon(shapes, detachX + btnChartDetach.w * 0.5f, iconCy, GameUiPalette.TEXT_PRIMARY, scale = 0.96f)
                        NavalUiIcons.drawAttachIcon(shapes, attachX + btnChartAttach.w * 0.5f, iconCy, GameUiPalette.TEXT_PRIMARY, scale = 0.96f)
                        NavalUiIcons.drawNextSquadronIcon(shapes, nextSqX + btnChartNextSq.w * 0.5f, iconCy, GameUiPalette.TEXT_PRIMARY, scale = 0.96f)
                        NavalUiIcons.drawSettingsGearIcon(
                            shapes,
                            chartShoppeStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f,
                            shoppeY + btnChartShoppe.h * 0.5f,
                            GameUiPalette.BG_CANVAS,
                            GameUiPalette.ACCENT_PRIMARY,
                            scale = 0.80f,
                        )
                    }
                }
            }
            GamePhase.TACTICAL_SEA -> {
                val ship = engine.selectedTacticalPlayerShip()
                val trim = ship?.sailTrim ?: SailTrim.BATTLE
                val shot = ship?.activeShot ?: ShotType.ROUND_SHOT
                val battle = engine.tacticalBattle
                val order = resolveActiveOrder(engine)
                val canGrapple = ship != null && battle != null &&
                    TacticalBroadsideSystem.findGrappleCandidate(battle, ship) != null
                val railScale = hudLayout.tacticalRailScale.coerceIn(0.78f, 1.0f)
                val centerY = hudLayout.tacticalBtnY(btnSailFurl) + btnSailFurl.h * 0.5f
                val upperIconY = hudLayout.tacticalBtnY(btnSailFurl) + 41f

                // 3 Tier-1 icon-only Sail Trim buttons
                val furlActive = trim == SailTrim.FURL
                val battleActive = trim == SailTrim.BATTLE
                val fullActive = trim == SailTrim.FULL
                drawTacticalButton(shapes, btnSailFurl, if (furlActive) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED)
                NavalUiIcons.drawSailIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnSailFurl) + hudLayout.tacticalBtnW(btnSailFurl) * 0.5f,
                    centerY,
                    level = 0,
                    color = if (furlActive) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    scale = 1.24f * railScale,
                )
                drawTacticalButton(shapes, btnSailBattle, if (battleActive) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED)
                NavalUiIcons.drawSailIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnSailBattle) + hudLayout.tacticalBtnW(btnSailBattle) * 0.5f,
                    centerY,
                    level = 1,
                    color = if (battleActive) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    scale = 1.24f * railScale,
                )
                drawTacticalButton(shapes, btnSailFull, if (fullActive) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED)
                NavalUiIcons.drawSailIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnSailFull) + hudLayout.tacticalBtnW(btnSailFull) * 0.5f,
                    centerY,
                    level = 2,
                    color = if (fullActive) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    scale = 1.24f * railScale,
                )

                // Squadron Formation Order (Tier 2: dynamic formation diagram + concise label)
                drawTacticalButton(shapes, btnOrderCycle, GameUiPalette.SURFACE_ELEVATED)
                NavalUiIcons.drawFormationIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnOrderCycle) + hudLayout.tacticalBtnW(btnOrderCycle) * 0.5f,
                    upperIconY,
                    orderIndex = order.ordinal,
                    color = GameUiPalette.TEXT_PRIMARY,
                    scale = 0.96f * railScale,
                )

                // AI Wingman Helm toggle (Tier 2: ship's wheel + active state label)
                val aiHelm = battle?.aiWingmanHelmEnabled ?: true
                val aiHelmBg = if (aiHelm) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.SURFACE_ELEVATED
                drawTacticalButton(shapes, btnAiHelm, aiHelmBg)
                NavalUiIcons.drawHelmIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnAiHelm) + hudLayout.tacticalBtnW(btnAiHelm) * 0.5f,
                    upperIconY,
                    color = if (aiHelm) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    bgCutout = aiHelmBg,
                    scale = 0.94f * railScale,
                )

                // 3 Tier-1 icon-only Ammunition selector buttons
                val roundActive = shot == ShotType.ROUND_SHOT
                val chainActive = shot == ShotType.CHAIN_SHOT
                val grapeActive = shot == ShotType.GRAPE_SHOT
                val roundBg = if (roundActive) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED
                drawTacticalButton(shapes, btnShotRound, roundBg)
                NavalUiIcons.drawRoundShotIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnShotRound) + hudLayout.tacticalBtnW(btnShotRound) * 0.5f,
                    centerY,
                    color = if (roundActive) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    bgCutout = roundBg,
                    scale = 1.20f * railScale,
                )
                drawTacticalButton(shapes, btnShotChain, if (chainActive) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED)
                NavalUiIcons.drawChainShotIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnShotChain) + hudLayout.tacticalBtnW(btnShotChain) * 0.5f,
                    centerY,
                    color = if (chainActive) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    scale = 1.20f * railScale,
                )
                drawTacticalButton(shapes, btnShotGrape, if (grapeActive) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED)
                NavalUiIcons.drawGrapeShotIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnShotGrape) + hudLayout.tacticalBtnW(btnShotGrape) * 0.5f,
                    centerY,
                    color = if (grapeActive) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    scale = 1.20f * railScale,
                )

                // Port & Starboard directional cannon buttons + reload progress bars
                val portReady = ship != null && ship.portReload <= 0f
                val stbdReady = ship != null && ship.starboardReload <= 0f
                val maxReload = (ship?.record?.shipClass?.reloadSeconds ?: 1f).coerceAtLeast(0.1f)
                val portBg = if (portReady) GameUiPalette.ACCENT_DANGER else GameUiPalette.SURFACE_ELEVATED
                val stbdBg = if (stbdReady) GameUiPalette.ACCENT_DANGER else GameUiPalette.SURFACE_ELEVATED
                drawTacticalButton(shapes, btnFirePort, portBg)
                if (ship != null && !portReady) {
                    drawTacticalReloadBar(shapes, btnFirePort, 1f - ship.portReload / maxReload)
                }
                NavalUiIcons.drawCannonIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnFirePort) + hudLayout.tacticalBtnW(btnFirePort) * 0.5f,
                    upperIconY,
                    facingLeft = true,
                    ready = portReady,
                    color = if (portReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                    bgCutout = portBg,
                    scale = 1.02f * railScale,
                )

                drawTacticalButton(shapes, btnFireStbd, stbdBg)
                if (ship != null && !stbdReady) {
                    drawTacticalReloadBar(shapes, btnFireStbd, 1f - ship.starboardReload / maxReload)
                }
                NavalUiIcons.drawCannonIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnFireStbd) + hudLayout.tacticalBtnW(btnFireStbd) * 0.5f,
                    upperIconY,
                    facingLeft = false,
                    ready = stbdReady,
                    color = if (stbdReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                    bgCutout = stbdBg,
                    scale = 1.02f * railScale,
                )

                // Tier-1 icon-only Grapple / Board button with pulsing halo when grapple is ready
                val approaching = battle?.grappleApproachActive == true
                val grappleBg = when {
                    canGrapple -> GameUiPalette.ACCENT_SUCCESS
                    approaching -> GameUiPalette.ACCENT_WARN
                    else -> GameUiPalette.SURFACE_ELEVATED
                }
                if (canGrapple) {
                    val pulse = if (effectiveReducedMotion) 0.72f else 0.45f + 0.45f * (0.5f + 0.5f * sin(hudPulseTimer * 5.5f))
                    grapplePulseColor.a = pulse
                    GameUiPrimitives.drawRoundedRectFilled(
                        shapes,
                        hudLayout.tacticalBtnX(btnGrappleBoard) - 2.5f,
                        hudLayout.tacticalBtnY(btnGrappleBoard) - 2.5f,
                        hudLayout.tacticalBtnW(btnGrappleBoard) + 5f,
                        btnGrappleBoard.h + 5f,
                        10f,
                        grapplePulseColor,
                    )
                }
                drawTacticalButton(shapes, btnGrappleBoard, grappleBg)
                NavalUiIcons.drawGrappleHookIcon(
                    shapes,
                    hudLayout.tacticalBtnX(btnGrappleBoard) + hudLayout.tacticalBtnW(btnGrappleBoard) * 0.5f,
                    centerY,
                    color = if (canGrapple || approaching) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                    bgCutout = grappleBg,
                    scale = 1.20f * railScale,
                )
            }
            GamePhase.DECK_BOARDING -> {
                val st = boarding?.playerStance ?: BoardingStance.CHARGE
                val halfIcon = NavalUiLayout.BUTTON_ICON_W * 0.5f
                val iconCy = boardingY + btnStanceCharge.h * 0.5f

                val chargeBg = if (st == BoardingStance.CHARGE) GameUiPalette.ACCENT_DANGER else GameUiPalette.SURFACE_ELEVATED
                val holdBg = if (st == BoardingStance.HOLD) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED
                val volleyBg = if (st == BoardingStance.VOLLEY) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED
                val retreatBg = if (st == BoardingStance.RETREAT) GameUiPalette.TEXT_SECONDARY else GameUiPalette.SURFACE_ELEVATED
                val quickBg = if (quickResolveReady) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.SURFACE_ELEVATED

                GameUiPrimitives.drawRoundedRectFilled(shapes, chargeX, boardingY, btnStanceCharge.w, btnStanceCharge.h, 10f, chargeBg)
                GameUiPrimitives.drawRoundedRectFilled(shapes, holdX, boardingY, btnStanceHold.w, btnStanceHold.h, 10f, holdBg)
                GameUiPrimitives.drawRoundedRectFilled(shapes, volleyX, boardingY, btnStanceVolley.w, btnStanceVolley.h, 10f, volleyBg)
                GameUiPrimitives.drawRoundedRectFilled(shapes, retreatX, boardingY, btnStanceRetreat.w, btnStanceRetreat.h, 10f, retreatBg)
                GameUiPrimitives.drawRoundedRectFilled(shapes, quickX, boardingY, btnQuickResolve.w, btnQuickResolve.h, 10f, quickBg)

                NavalUiIcons.drawCrossedSwordsIcon(
                    shapes,
                    chargeStartX + halfIcon,
                    iconCy,
                    if (st == BoardingStance.CHARGE) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    scale = 0.88f,
                )
                NavalUiIcons.drawShieldIcon(
                    shapes,
                    holdStartX + halfIcon,
                    iconCy,
                    if (st == BoardingStance.HOLD) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    holdBg,
                    scale = 0.88f,
                )
                NavalUiIcons.drawVolleyBurstIcon(
                    shapes,
                    volleyStartX + halfIcon,
                    iconCy,
                    if (st == BoardingStance.VOLLEY) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    scale = 0.88f,
                )
                NavalUiIcons.drawRetreatIcon(
                    shapes,
                    retreatStartX + halfIcon,
                    iconCy,
                    if (st == BoardingStance.RETREAT) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                    scale = 0.88f,
                )
                NavalUiIcons.drawQuickResolveIcon(
                    shapes,
                    quickStartX + halfIcon,
                    iconCy,
                    if (quickResolveReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                    scale = 0.86f,
                )
            }
            else -> Unit
        }
        shapes.end()

        // Top HUD & Bottom Rail Text + Wind Cherub Gauge (zero-GC)
        batch.begin()
        var pCount = 0
        var eCount = 0
        if (map != null) {
            for (i in map.squadrons.indices) {
                val sq = map.squadrons[i]
                if (!sq.isAlive) continue
                if (sq.faction == Faction.PLAYER) {
                    pCount += sq.ships.size
                } else {
                    eCount += sq.ships.size
                }
            }
        }
        val capCount = map?.shipsCaptured ?: 0
        sbPrimary.setLength(0)
        sbPrimary.append("FLEET ").append(pCount).append(" vs ").append(eCount).append(" | PRIZES ").append(capCount)
        val topTextY = topBarY + NavalUiLayout.TOP_BAR_H * 0.5f
        val fleetX = 16f + hudLayout.hudLeftDx
        val speedPauseX = hudLayout.topBtnX(btnSpeedPause)
        val compassX = (speedPauseX - 186f).coerceAtLeast(fleetX + 180f)
        val maxFleetW = (compassX - fleetX - 10f).coerceAtLeast(80f)
        GameUiPrimitives.drawFittedLeftText(
            batch,
            sprites.font,
            layout,
            sbPrimary,
            fleetX,
            topTextY,
            scale = 0.66f,
            maxWidth = maxFleetW,
            color = GameUiPalette.TEXT_PRIMARY,
        )

        // Rotated Wind Cherub Compass Gauge inside Top Bar
        val windTex = sprites.sprite("wind_cherub_compass")
        val windPushDeg = WindAndSailingPhysics.normalizeDegrees((map?.wind?.fromDeg ?: 90f) + 180f)
        val compassRot = windPushDeg - 90f
        batch.draw(windTex, compassX, topTextY - 21f, 21f, 21f, 42f, 42f, 1f, 1f, compassRot, 0, 0, windTex.width, windTex.height, false, false)
        val windKt = ((map?.wind?.strength ?: 1f) * 14f).toInt()
        sbSecondary.setLength(0)
        sbSecondary.append("WIND ").append(windKt).append("KT")
        val windTextX = compassX + 48f
        val maxWindW = (speedPauseX - windTextX - 8f).coerceAtLeast(48f)
        GameUiPrimitives.drawFittedLeftText(
            batch,
            sprites.font,
            layout,
            sbSecondary,
            windTextX,
            topTextY,
            scale = 0.60f,
            maxWidth = maxWindW,
            color = GameUiPalette.ACCENT_PRIMARY,
        )

        drawSpeedLabel(batch, btnSpeedHalf, "0.5x", engine.timeScale == 0.5f)
        drawSpeedLabel(batch, btnSpeedOne, "1x", engine.timeScale == 1.0f)
        drawSpeedLabel(batch, btnSpeedTwo, "2x", engine.timeScale == 2.0f)
        drawSpeedLabel(batch, btnSpeedFour, "4x", engine.timeScale == 4.0f)

        // Bottom Rail labels (only Tier 2 icon+label controls draw concise labels)
        when (engine.phase) {
            GamePhase.STRATEGIC_CHART -> {
                val sel = engine.selectedStrategicSquadron()
                sbPrimary.setLength(0)
                if (sel != null) {
                    sbPrimary.append("SQ #").append(sel.id).append(" [")
                    var hp = 0
                    for (i in sel.ships.indices) {
                        if (i > 0) sbPrimary.append('+')
                        val sh = sel.ships[i]
                        sbPrimary.append(sh.shipClass.shortCode)
                        hp += sh.hull.toInt()
                    }
                    sbPrimary.append("] HULL:").append(hp)
                } else {
                    sbPrimary.append("Tap a friendly Squadron and drag to set course")
                }
                val infoX = 16f + hudLayout.hudLeftDx
                val detachX = hudLayout.chartBtnX(btnChartDetach)
                val maxInfoW = (detachX - infoX - 10f).coerceAtLeast(120f)
                val chartBtnY = hudLayout.chartBtnY(btnChartDetach)
                val chartBtnCenterY = chartBtnY + btnChartDetach.h * 0.5f
                val chartSubLabelY = chartBtnY + 14f
                GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, sbPrimary, infoX, chartBtnCenterY, 0.64f, maxInfoW, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "DETACH", detachX + btnChartDetach.w * 0.5f, chartSubLabelY, 0.44f, btnChartDetach.w - 10f, GameUiPalette.TEXT_SECONDARY)
                GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "ATTACH", hudLayout.chartBtnX(btnChartAttach) + btnChartAttach.w * 0.5f, chartSubLabelY, 0.44f, btnChartAttach.w - 10f, GameUiPalette.TEXT_SECONDARY)
                GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "NEXT SQ", hudLayout.chartBtnX(btnChartNextSq) + btnChartNextSq.w * 0.5f, chartSubLabelY, 0.44f, btnChartNextSq.w - 10f, GameUiPalette.TEXT_SECONDARY)
                val shoppeScale = fittedScaleForIconButton(btnChartShoppe.w, "SHOPPE", 0.52f)
                GameUiPrimitives.drawLeftText(
                    batch,
                    sprites.font,
                    layout,
                    "SHOPPE",
                    chartShoppeStartX + NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP,
                    chartBtnCenterY,
                    shoppeScale,
                    GameUiPalette.BG_CANVAS,
                )
            }
            GamePhase.TACTICAL_SEA -> {
                val ship = engine.selectedTacticalPlayerShip()
                val battle = engine.tacticalBattle
                val order = resolveActiveOrder(engine)
                val aiHelm = battle?.aiWingmanHelmEnabled ?: true

                drawTacticalLabel(batch, btnOrderCycle, order.label, -18f, 0.44f, GameUiPalette.TEXT_SECONDARY)
                drawTacticalLabel(batch, btnAiHelm, if (aiHelm) "AI HELM" else "MANUAL", -18f, 0.44f, if (aiHelm) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)

                val portReady = ship != null && ship.portReload <= 0f
                val stbdReady = ship != null && ship.starboardReload <= 0f
                val ammoLabel = ammoCountText(ship?.record?.ammo ?: 0)
                drawTacticalLabel(batch, btnFirePort, ammoLabel, -17f, 0.48f, if (portReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY)
                drawTacticalLabel(batch, btnFireStbd, ammoLabel, -17f, 0.48f, if (stbdReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY)
            }
            GamePhase.DECK_BOARDING -> {
                val st = boarding?.playerStance ?: BoardingStance.CHARGE
                val iconAndGap = NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP
                val by = boardingY + btnStanceCharge.h * 0.5f
                GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "CHARGE", chargeStartX + iconAndGap, by, chargeScale, if (st == BoardingStance.CHARGE) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "HOLD", holdStartX + iconAndGap, by, holdScale, if (st == BoardingStance.HOLD) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "VOLLEY", volleyStartX + iconAndGap, by, volleyScale, if (st == BoardingStance.VOLLEY) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "RETREAT", retreatStartX + iconAndGap, by, retreatScale, if (st == BoardingStance.RETREAT) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawLeftText(
                    batch,
                    sprites.font,
                    layout,
                    quickResolveLabel,
                    quickStartX + iconAndGap,
                    by,
                    quickScale,
                    if (quickResolveReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                )
            }
            else -> Unit
        }
        batch.end()
    }

    private fun renderTitleScreen(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        batch.begin()
        val bg = sprites.backdrop("bg_sea_trafalgar_sunset")
        val sc = maxOf(worldW / bg.width.toFloat(), worldH / bg.height.toFloat())
        val dw = bg.width * sc
        val dh = bg.height * sc
        batch.draw(bg, leftX + (worldW - dw) * 0.5f, bottomY + (worldH - dh) * 0.5f, dw, dh)
        batch.end()

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, titleCard, GameUiPalette.ACCENT_PRIMARY)

        val iconAndGap = NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP
        val shoppeScale = fittedScaleForIconButton(btnTitleShoppe.w, "OPTIONS SHOPPE", 0.56f)
        val aboutScale = fittedScaleForIconButton(btnTitleAbout.w, "ABOUT", 0.66f)
        val shoppeStartX = measureButtonWithIconStartX(btnTitleShoppe, "OPTIONS SHOPPE", shoppeScale)
        val aboutStartX = measureButtonWithIconStartX(btnTitleAbout, "ABOUT", aboutScale)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, btnTitleCampaign, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, btnTitleCustom, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawButtonFilled(shapes, btnTitleRuleset, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, btnTitleShoppe, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, btnTitleAbout, GameUiPalette.SURFACE_ELEVATED)
        NavalUiIcons.drawSettingsGearIcon(
            shapes, shoppeStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f, btnTitleShoppe.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.88f,
        )
        NavalUiIcons.drawInfoIcon(
            shapes, aboutStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f, btnTitleAbout.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.90f,
        )
        shapes.end()

        batch.begin()
        val flagship = sprites.sprite("ship_flagship_blue")
        batch.draw(flagship, 456f, 412f, 48f, 64f)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "ART OF WAR: HIGH SEAS", 480f, 376f, 0.96f, titleCard.w - 32f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "16-Bit Age of Sail Naval Strategy", 480f, 342f, 0.68f, titleCard.w - 32f, GameUiPalette.TEXT_SECONDARY)
        var totalStars = 0
        for (v in engine.saveData.campaignStars.values) totalStars += v
        sbPrimary.setLength(0)
        sbPrimary.append("Campaigns Cleared: ").append(engine.saveData.totalVictories)
            .append("  |  Stars: ").append(totalStars).append("/30  |  Prizes: ")
            .append(engine.saveData.totalCapturedShips)
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            sbPrimary,
            480f,
            306f,
            0.55f,
            titleCard.w - 32f,
            GameUiPalette.ACCENT_SUCCESS,
        )

        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "CAMPAIGNS (1-10)", btnTitleCampaign.centerX, btnTitleCampaign.centerY, 0.72f, btnTitleCampaign.w - 16f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "CUSTOM SEA", btnTitleCustom.centerX, btnTitleCustom.centerY, 0.74f, btnTitleCustom.w - 16f, GameUiPalette.BG_CANVAS)
        sbSecondary.setLength(0)
        sbSecondary.append("RULESET: ").append(
            if (engine.settings.ruleset == Ruleset.ADMIRAL_16BIT) "ADMIRAL 16-BIT" else "CLASSIC 1987",
        ).append(" (TAP TO SWITCH)")
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            sbSecondary,
            btnTitleRuleset.centerX,
            btnTitleRuleset.centerY,
            0.56f,
            btnTitleRuleset.w - 20f,
            GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "OPTIONS SHOPPE", shoppeStartX + iconAndGap, btnTitleShoppe.centerY, shoppeScale, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "ABOUT", aboutStartX + iconAndGap, btnTitleAbout.centerY, aboutScale, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderCampaignSelect(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        batch.begin()
        val bg = sprites.backdrop("bg_sea_azure")
        val sc = maxOf(worldW / bg.width.toFloat(), worldH / bg.height.toFloat())
        batch.draw(bg, leftX + (worldW - bg.width * sc) * 0.5f, bottomY + (worldH - bg.height * sc) * 0.5f, bg.width * sc, bg.height * sc)
        batch.end()

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, campaignCard, GameUiPalette.ACCENT_PRIMARY)

        val startIdx = campaignPage * 5
        val campaigns = SeaCampaignCatalog.CAMPAIGNS
        val endCount = minOf(5, campaigns.size - startIdx)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in 0 until endCount) {
            val def = campaigns[startIdx + i]
            val row = campaignRowRects[i]
            val unlocked = def.id <= engine.saveData.unlockedCampaign || def.id == 1
            GameUiPrimitives.drawButtonFilled(
                shapes,
                row,
                if (unlocked) GameUiPalette.SURFACE_ELEVATED else GameUiPalette.BG_CANVAS,
                10f,
            )
            if (unlocked) {
                val stars = (engine.saveData.campaignStars[def.id] ?: 0).coerceIn(0, 3)
                for (s in 0 until 3) {
                    NavalUiIcons.drawStarIcon(
                        shapes,
                        row.x + row.w - 50f + s * 16f,
                        row.centerY + 12f,
                        if (s < stars) GameUiPalette.ACCENT_WARN else GameUiPalette.BORDER_SUBTLE,
                        scale = 0.56f,
                    )
                }
            }
        }
        GameUiPrimitives.drawButtonFilled(shapes, btnCampPrevPage, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnCampNextPage, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnCampBack, GameUiPalette.ACCENT_PRIMARY, 10f)
        val campBackScale = fittedScaleForIconButton(btnCampBack.w, "BACK", 0.68f)
        val campBackStartX = measureButtonWithIconStartX(btnCampBack, "BACK", campBackScale)
        NavalUiIcons.drawChevronIcon(shapes, btnCampPrevPage.x + 22f, btnCampPrevPage.centerY, pointingRight = false, color = GameUiPalette.TEXT_PRIMARY, scale = 0.90f)
        NavalUiIcons.drawChevronIcon(shapes, btnCampNextPage.x + btnCampNextPage.w - 22f, btnCampNextPage.centerY, pointingRight = true, color = GameUiPalette.TEXT_PRIMARY, scale = 0.90f)
        NavalUiIcons.drawBackArrowIcon(shapes, campBackStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f, btnCampBack.centerY, GameUiPalette.BG_CANVAS, scale = 0.90f)
        shapes.end()

        batch.begin()
        sbPrimary.setLength(0)
        sbPrimary.append("SELECT NAVAL CAMPAIGN (PAGE ").append(campaignPage + 1).append("/2)")
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            sbPrimary,
            480f,
            486f,
            0.90f,
            campaignCard.w - 40f,
            GameUiPalette.TEXT_PRIMARY,
        )
        for (i in 0 until endCount) {
            val def = campaigns[startIdx + i]
            val row = campaignRowRects[i]
            val unlocked = def.id <= engine.saveData.unlockedCampaign || def.id == 1
            val portrait = sprites.admiralPortrait(def.admiral)
            batch.setColor(1f, 1f, 1f, if (unlocked) 1f else 0.45f)
            batch.draw(portrait, row.x + 8f, row.y + 8f, 48f, 48f)
            batch.setColor(1f, 1f, 1f, 1f)

            val titleCol = if (unlocked) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY
            sbPrimary.setLength(0)
            sbPrimary.append(def.id).append(". ").append(def.title).append("  -  vs ").append(def.admiral.displayName)
            GameUiPrimitives.drawFittedLeftText(
                batch,
                sprites.font,
                layout,
                sbPrimary,
                row.x + 68f,
                row.centerY + 12f,
                0.58f,
                row.w - 230f,
                titleCol,
            )
            sbSecondary.setLength(0)
            sbSecondary.append(def.theaterName).append(": ").append(def.summary)
            GameUiPrimitives.drawFittedLeftText(
                batch,
                sprites.font,
                layout,
                sbSecondary,
                row.x + 68f,
                row.centerY - 12f,
                0.42f,
                row.w - 86f,
                GameUiPalette.TEXT_SECONDARY,
            )
            if (unlocked) {
                GameUiPrimitives.drawFittedRightText(
                    batch,
                    sprites.font,
                    layout,
                    "SET SAIL",
                    row.x + row.w - 64f,
                    row.centerY + 12f,
                    0.56f,
                    92f,
                    GameUiPalette.ACCENT_PRIMARY,
                )
            } else {
                GameUiPrimitives.drawFittedRightText(
                    batch,
                    sprites.font,
                    layout,
                    "LOCKED",
                    row.x + row.w - 14f,
                    row.centerY + 12f,
                    0.56f,
                    148f,
                    GameUiPalette.TEXT_SECONDARY,
                )
            }
        }
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "PAGE 1", btnCampPrevPage.centerX + 8f, btnCampPrevPage.centerY, 0.64f, btnCampPrevPage.w - 36f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "PAGE 2", btnCampNextPage.centerX - 8f, btnCampNextPage.centerY, 0.64f, btnCampNextPage.w - 36f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout, "BACK",
            campBackStartX + NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP,
            btnCampBack.centerY, campBackScale, GameUiPalette.BG_CANVAS,
        )
        batch.end()
    }

    private fun renderCustomGenerator(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        batch.begin()
        val bg = sprites.backdrop("bg_sea_caribbean_reef")
        val sc = maxOf(worldW / bg.width.toFloat(), worldH / bg.height.toFloat())
        batch.draw(bg, leftX + (worldW - bg.width * sc) * 0.5f, bottomY + (worldH - bg.height * sc) * 0.5f, bg.width * sc, bg.height * sc)
        batch.end()

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, customCard, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in customSecondaryButtons.indices) {
            GameUiPrimitives.drawButtonFilled(shapes, customSecondaryButtons[i], GameUiPalette.SURFACE_ELEVATED, 10f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, btnCustomLaunch, GameUiPalette.ACCENT_SUCCESS, 12f)
        val customBackScale = fittedScaleForIconButton(btnCustomBack.w, "BACK", 0.70f)
        val customBackStartX = measureButtonWithIconStartX(btnCustomBack, "BACK", customBackScale)
        NavalUiIcons.drawBackArrowIcon(shapes, customBackStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f, btnCustomBack.centerY, GameUiPalette.TEXT_PRIMARY, scale = 0.90f)
        shapes.end()

        val cfg = engine.customConfig
        batch.begin()
        val portrait = sprites.admiralPortrait(cfg.admiral)
        batch.draw(portrait, 455f, 396f, 50f, 50f)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "CUSTOM SEA GENERATOR", 480f, 492f, 0.84f, customCard.w - 32f, GameUiPalette.ACCENT_WARN)

        sbPrimary.setLength(0)
        sbPrimary.append("ADMIRAL: ").append(cfg.admiral.displayName)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnCustomAdmiral.centerX, btnCustomAdmiral.centerY, 0.62f, btnCustomAdmiral.w - 16f, GameUiPalette.TEXT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("SEED: ").append(cfg.seed).append(" (TAP ROLL)")
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnCustomSeed.centerX, btnCustomSeed.centerY, 0.62f, btnCustomSeed.w - 16f, GameUiPalette.ACCENT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("ISLANDS & REEFS: ").append((cfg.islandDensity * 100).toInt()).append('%')
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnCustomIslands.centerX, btnCustomIslands.centerY, 0.62f, btnCustomIslands.w - 16f, GameUiPalette.TEXT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("WIND VARIABILITY: ").append((cfg.windVariability * 100).toInt()).append('%')
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnCustomWind.centerX, btnCustomWind.centerY, 0.62f, btnCustomWind.w - 16f, GameUiPalette.TEXT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("SUPPLY: ").append(cfg.supplyMode.label)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnCustomSupply.centerX, btnCustomSupply.centerY, 0.62f, btnCustomSupply.w - 16f, GameUiPalette.TEXT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("FOG OF WAR: ").append(onOff(cfg.fogOfWar))
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnCustomFog.centerX, btnCustomFog.centerY, 0.62f, btnCustomFog.w - 16f, GameUiPalette.TEXT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("COASTAL HARBOR BATTERIES: ").append(onOff(cfg.coastalBatteries))
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnCustomBatteries.centerX, btnCustomBatteries.centerY, 0.62f, btnCustomBatteries.w - 20f, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout, "BACK",
            customBackStartX + NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP,
            btnCustomBack.centerY, customBackScale, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "LAUNCH CUSTOM SEA", btnCustomLaunch.centerX, btnCustomLaunch.centerY, 0.74f, btnCustomLaunch.w - 16f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderPauseModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val iconAndGap = NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP
        val shoppeScale = fittedScaleForIconButton(btnPauseShoppe.w, "OPTIONS SHOPPE", 0.68f)
        val restartScale = fittedScaleForIconButton(btnPauseRestart.w, "RESTART CAMPAIGN", 0.68f)
        val menuScale = fittedScaleForIconButton(btnPauseMenu.w, "MAIN MENU", 0.68f)
        val shoppeStartX = measureButtonWithIconStartX(btnPauseShoppe, "OPTIONS SHOPPE", shoppeScale)
        val restartStartX = measureButtonWithIconStartX(btnPauseRestart, "RESTART CAMPAIGN", restartScale)
        val menuStartX = measureButtonWithIconStartX(btnPauseMenu, "MAIN MENU", menuScale)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, pauseCard, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, btnPauseResume, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButtonFilled(shapes, btnPauseShoppe, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, btnPauseRestart, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, btnPauseMenu, GameUiPalette.SURFACE_ELEVATED)

        val halfIcon = NavalUiLayout.BUTTON_ICON_W * 0.5f
        NavalUiIcons.drawSettingsGearIcon(shapes, shoppeStartX + halfIcon, btnPauseShoppe.centerY, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.88f)
        NavalUiIcons.drawRestartIcon(shapes, restartStartX + halfIcon, btnPauseRestart.centerY, GameUiPalette.ACCENT_WARN, scale = 0.90f)
        NavalUiIcons.drawHomeIcon(shapes, menuStartX + halfIcon, btnPauseMenu.centerY, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.88f)
        shapes.end()

        batch.begin()
        val title = if (engine.prePausePhase == GamePhase.TACTICAL_SEA) "BATTLE STATIONS READY" else "FLEET PAUSED"
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, title, pauseCard.centerX, 424f, 0.86f, pauseCard.w - 32f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESUME", btnPauseResume.centerX, btnPauseResume.centerY, 0.76f, btnPauseResume.w - 20f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "OPTIONS SHOPPE", shoppeStartX + iconAndGap, btnPauseShoppe.centerY, shoppeScale, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "RESTART CAMPAIGN", restartStartX + iconAndGap, btnPauseRestart.centerY, restartScale, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "MAIN MENU", menuStartX + iconAndGap, btnPauseMenu.centerY, menuScale, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderOutcomeModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        victory: Boolean,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val border = if (victory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
        val menuScale = fittedScaleForIconButton(btnOutcomeSecondary.w, "MAIN MENU", 0.68f)
        val menuStartX = measureButtonWithIconStartX(btnOutcomeSecondary, "MAIN MENU", menuScale)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, outcomeCard, border)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, btnOutcomePrimary, border)
        GameUiPrimitives.drawButtonFilled(shapes, btnOutcomeSecondary, GameUiPalette.SURFACE_ELEVATED)
        NavalUiIcons.drawHomeIcon(
            shapes, menuStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f, btnOutcomeSecondary.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.88f,
        )
        if (victory) {
            val stars = engine.lastVictoryStars.coerceIn(1, 3)
            for (s in 0 until 3) {
                NavalUiIcons.drawStarIcon(
                    shapes,
                    outcomeCard.centerX + (s - 1) * 34f,
                    332f,
                    if (s < stars) GameUiPalette.ACCENT_WARN else GameUiPalette.BORDER_SUBTLE,
                    scale = 1.12f,
                )
            }
        }
        shapes.end()

        batch.begin()
        val heading = if (victory) "VICTORY AT SEA!" else "FLEET LOST"
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, heading, outcomeCard.centerX, 404f, 0.94f, outcomeCard.w - 32f, border)
        if (victory) {
            GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "ADMIRALTY RATING", outcomeCard.centerX, 366f, 0.62f, outcomeCard.w - 32f, GameUiPalette.ACCENT_WARN)
        }
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, engine.lastOutcomeSummary, outcomeCard.centerX, 282f, 0.60f, outcomeCard.w - 32f, GameUiPalette.TEXT_PRIMARY)
        val primaryLabel = when {
            !victory -> "RETRY CAMPAIGN"
            engine.strategicMap?.campaign?.isCustom == true -> "CUSTOM SEA"
            else -> "NEXT CAMPAIGN"
        }
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            primaryLabel,
            btnOutcomePrimary.centerX,
            btnOutcomePrimary.centerY,
            0.74f,
            btnOutcomePrimary.w - 20f,
            GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout, "MAIN MENU",
            menuStartX + NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP,
            btnOutcomeSecondary.centerY, menuScale, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun renderOptionsShoppe(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: NavalEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        systemReducedMotion: Boolean,
    ) {
        val s = engine.settings
        val iconAndGap = NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP
        val halfIcon = NavalUiLayout.BUTTON_ICON_W * 0.5f
        val effectiveReduced = systemReducedMotion || s.reducedMotion

        val musicText = if (s.musicEnabled) "Music: ON" else "Music: OFF"
        val sfxText = if (s.sfxEnabled) "SFX: ON" else "SFX: OFF"
        val seaText = if (s.ambienceEnabled) "Sea: ON" else "Sea: OFF"
        val hapticsText = if (s.hapticsEnabled) "Haptics: ON" else "Haptics: OFF"
        val motionText = when {
            systemReducedMotion -> "Reduced Motion: SYSTEM"
            s.reducedMotion -> "Reduced Motion: ON"
            else -> "Reduced Motion: OFF"
        }

        val musicScale = fittedScaleForIconButton(btnOptMusic.w, musicText, 0.54f)
        val sfxScale = fittedScaleForIconButton(btnOptSfx.w, sfxText, 0.54f)
        val seaScale = fittedScaleForIconButton(btnOptAmbience.w, seaText, 0.54f)
        val hapticsScale = fittedScaleForIconButton(btnOptHaptics.w, hapticsText, 0.54f)
        val motionScale = fittedScaleForIconButton(btnOptReducedMotion.w, motionText, 0.58f)
        val aboutScale = fittedScaleForIconButton(btnOptAbout.w, "ABOUT GAME", 0.52f)

        val musicStartX = measureButtonWithIconStartX(btnOptMusic, musicText, musicScale)
        val sfxStartX = measureButtonWithIconStartX(btnOptSfx, sfxText, sfxScale)
        val seaStartX = measureButtonWithIconStartX(btnOptAmbience, seaText, seaScale)
        val hapticsStartX = measureButtonWithIconStartX(btnOptHaptics, hapticsText, hapticsScale)
        val motionStartX = measureButtonWithIconStartX(btnOptReducedMotion, motionText, motionScale)
        val aboutStartX = measureButtonWithIconStartX(btnOptAbout, "ABOUT GAME", aboutScale)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, shoppeCard, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        drawToggleBtn(shapes, btnOptMusic, s.musicEnabled)
        drawToggleBtn(shapes, btnOptSfx, s.sfxEnabled)
        drawToggleBtn(shapes, btnOptAmbience, s.ambienceEnabled)
        drawToggleBtn(shapes, btnOptHaptics, s.hapticsEnabled)
        drawToggleBtn(shapes, btnOptReducedMotion, effectiveReduced)
        GameUiPrimitives.drawButtonFilled(shapes, btnOptResetProgress, GameUiPalette.ACCENT_DANGER, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnOptAbout, GameUiPalette.SURFACE_ELEVATED, 10f)

        drawToggleBtn(shapes, btnOptRuleset, s.ruleset == Ruleset.ADMIRAL_16BIT)
        drawToggleBtn(shapes, btnOptWind, s.realisticWind)
        drawToggleBtn(shapes, btnOptSupply, s.supplyMode == SupplyMode.REALISTIC)
        drawToggleBtn(shapes, btnOptFog, s.fogOfWar)
        drawToggleBtn(shapes, btnOptCannons, s.cannonMode == CannonMode.MANUAL_LEAD)
        drawToggleBtn(shapes, btnOptBatteries, s.coastalBatteriesEnabled)
        drawToggleBtn(shapes, btnOptAutoPause, s.autoPauseOnEncounter)

        // Top-right Tier 1 icon-only close button
        GameUiPrimitives.drawButtonFilled(shapes, btnShoppeClose, GameUiPalette.SURFACE_ELEVATED, 10f)
        NavalUiIcons.drawCloseIcon(shapes, btnShoppeClose.centerX, btnShoppeClose.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        // Leading icons with clear ON/OFF state indicators
        NavalUiIcons.drawMusicNoteIcon(
            shapes, musicStartX + halfIcon, btnOptMusic.centerY,
            if (s.musicEnabled) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            muted = !s.musicEnabled, scale = 0.88f,
        )
        NavalUiIcons.drawSpeakerIcon(
            shapes, sfxStartX + halfIcon, btnOptSfx.centerY,
            if (s.sfxEnabled) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            muted = !s.sfxEnabled, scale = 0.88f,
        )
        NavalUiIcons.drawSeaWavesIcon(
            shapes, seaStartX + halfIcon, btnOptAmbience.centerY,
            if (s.ambienceEnabled) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            muted = !s.ambienceEnabled, scale = 0.88f,
        )
        NavalUiIcons.drawHapticsIcon(
            shapes, hapticsStartX + halfIcon, btnOptHaptics.centerY,
            if (s.hapticsEnabled) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            toggleBg(s.hapticsEnabled), muted = !s.hapticsEnabled, scale = 0.88f,
        )
        NavalUiIcons.drawMotionIcon(
            shapes, motionStartX + halfIcon, btnOptReducedMotion.centerY,
            if (effectiveReduced) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            reduced = effectiveReduced, scale = 0.90f,
        )
        NavalUiIcons.drawInfoIcon(
            shapes, aboutStartX + halfIcon, btnOptAbout.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.86f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, "YE OLDE OPTIONS SHOPPE", 88f, 486f, 0.86f, 710f, GameUiPalette.ACCENT_WARN)

        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "AUDIO & FEEDBACK", 88f, 432f, 0.62f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, musicText, musicStartX + iconAndGap, btnOptMusic.centerY, musicScale, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, sfxText, sfxStartX + iconAndGap, btnOptSfx.centerY, sfxScale, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, seaText, seaStartX + iconAndGap, btnOptAmbience.centerY, seaScale, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, hapticsText, hapticsStartX + iconAndGap, btnOptHaptics.centerY, hapticsScale, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "ACCESSIBILITY & DATA", 88f, 250f, 0.62f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, motionText, motionStartX + iconAndGap, btnOptReducedMotion.centerY, motionScale, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESET PROGRESS", btnOptResetProgress.centerX, btnOptResetProgress.centerY, 0.48f, btnOptResetProgress.w - 12f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "ABOUT GAME", aboutStartX + iconAndGap, btnOptAbout.centerY, aboutScale, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "NAVAL REALISM & GAMEPLAY", 490f, 432f, 0.62f, GameUiPalette.ACCENT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("Ruleset: ").append(s.ruleset.label)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnOptRuleset.centerX, btnOptRuleset.centerY, 0.60f, btnOptRuleset.w - 16f, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, if (s.realisticWind) "Wind: ON" else "Wind: OFF", btnOptWind.centerX, btnOptWind.centerY, 0.56f, btnOptWind.w - 14f, GameUiPalette.TEXT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("Supply: ").append(s.supplyMode.label)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnOptSupply.centerX, btnOptSupply.centerY, 0.46f, btnOptSupply.w - 14f, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, if (s.fogOfWar) "Fog: ON" else "Fog: OFF", btnOptFog.centerX, btnOptFog.centerY, 0.56f, btnOptFog.w - 14f, GameUiPalette.TEXT_PRIMARY)

        sbPrimary.setLength(0)
        sbPrimary.append("Aim: ").append(s.cannonMode.label)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, sbPrimary, btnOptCannons.centerX, btnOptCannons.centerY, 0.50f, btnOptCannons.w - 14f, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, if (s.coastalBatteriesEnabled) "Batteries: ON" else "Batteries: OFF", btnOptBatteries.centerX, btnOptBatteries.centerY, 0.52f, btnOptBatteries.w - 14f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, if (s.autoPauseOnEncounter) "Auto-Pause: ON" else "Auto-Pause: OFF", btnOptAutoPause.centerX, btnOptAutoPause.centerY, 0.52f, btnOptAutoPause.w - 14f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderResetConfirmModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, resetCard, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, btnResetCancel, GameUiPalette.ACCENT_PRIMARY, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnResetConfirm, GameUiPalette.ACCENT_DANGER, 10f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESET ALL PROGRESS?", resetCard.centerX, 346f, 0.80f, resetCard.w - 32f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "Clears campaign stars & unlocked theaters.", resetCard.centerX, 274f, 0.58f, resetCard.w - 32f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "CANCEL (SAFE)", btnResetCancel.centerX, btnResetCancel.centerY, 0.66f, btnResetCancel.w - 12f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESET", btnResetConfirm.centerX, btnResetConfirm.centerY, 0.66f, btnResetConfirm.w - 12f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderAboutModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val iconAndGap = NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP
        val halfIcon = NavalUiLayout.BUTTON_ICON_W * 0.5f
        val privacyScale = fittedScaleForIconButton(btnAboutPrivacy.w, "PRIVACY POLICY", 0.58f)
        val rateScale = fittedScaleForIconButton(btnAboutRate.w, "RATE ON PLAY", 0.58f)
        val privacyStartX = measureButtonWithIconStartX(btnAboutPrivacy, "PRIVACY POLICY", privacyScale)
        val rateStartX = measureButtonWithIconStartX(btnAboutRate, "RATE ON PLAY", rateScale)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, aboutCard, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, btnAboutTopClose, GameUiPalette.SURFACE_ELEVATED, 10f)
        NavalUiIcons.drawCloseIcon(shapes, btnAboutTopClose.centerX, btnAboutTopClose.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        GameUiPrimitives.drawRoundedRectFilled(shapes, aboutCard.centerX - 220f, 232f, 440f, 28f, 14f, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, btnAboutPrivacy, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnAboutRate, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnAboutClose, GameUiPalette.ACCENT_PRIMARY, 12f)

        NavalUiIcons.drawShieldIcon(shapes, privacyStartX + halfIcon, btnAboutPrivacy.centerY, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.88f)
        NavalUiIcons.drawStarIcon(shapes, rateStartX + halfIcon, btnAboutRate.centerY, GameUiPalette.ACCENT_WARN, scale = 0.88f)
        shapes.end()

        batch.begin()
        val logo = sprites.happyPuppyLogo
        val lw = 108f
        val lh = lw * (logo.height.toFloat() / maxOf(1, logo.width))
        batch.draw(logo, aboutCard.centerX - lw * 0.5f, 414f - lh * 0.5f, lw, lh)

        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "Art of War: High Seas", aboutCard.centerX, 320f, 0.80f, aboutCard.w - 40f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            aboutVersionText,
            aboutCard.centerX,
            284f,
            0.49f,
            aboutCard.w - 40f,
            GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            "Offline - Ad-free - No data collected",
            aboutCard.centerX,
            246f,
            0.62f,
            416f,
            GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            "Spiritual successor to The Ancient Art of War at Sea (1987)",
            aboutCard.centerX,
            210f,
            0.50f,
            aboutCard.w - 36f,
            GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "PRIVACY POLICY", privacyStartX + iconAndGap, btnAboutPrivacy.centerY, privacyScale, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "RATE ON PLAY", rateStartX + iconAndGap, btnAboutRate.centerY, rateScale, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "CLOSE", btnAboutClose.centerX, btnAboutClose.centerY, 0.70f, btnAboutClose.w - 20f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderIntroSplash(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        splash: StartupSplashController,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        splashBackdropColor.a = splash.backdropAlpha
        shapes.color = splashBackdropColor
        shapes.rect(leftX, bottomY, worldW, worldH)
        shapes.end()

        val ca = splash.contentAlpha
        if (ca > 0.01f) {
            batch.begin()
            val logo = sprites.happyPuppyLogo
            val lw = 156f * splash.contentScale
            val lh = lw * (logo.height.toFloat() / maxOf(1, logo.width))
            batch.setColor(1f, 1f, 1f, ca)
            batch.draw(logo, 480f - lw * 0.5f, 352f - lh * 0.5f, lw, lh)
            batch.setColor(1f, 1f, 1f, 1f)

            splashTextColor.a = ca
            splashAccentColor.a = ca
            splashHintColor.a = ca
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HAPPY PUPPY APPS PRESENTS", 480f, 232f, 0.72f, splashAccentColor)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ART OF WAR: HIGH SEAS", 480f, 190f, 0.92f, splashTextColor)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "TAP TO SKIP", 480f, 92f, 0.60f, splashHintColor)
            batch.end()

            GameUiPrimitives.enableAlphaBlend()
            shapes.begin(ShapeRenderer.ShapeType.Filled)
            splashTrackColor.a = ca
            shapes.color = splashTrackColor
            shapes.rect(340f, 130f, 280f, 8f)
            shapes.color = splashAccentColor
            shapes.rect(340f, 130f, 280f * splash.progress, 8f)
            shapes.end()
        }
    }

    private fun onOff(v: Boolean): String = if (v) "ON" else "OFF"
}
