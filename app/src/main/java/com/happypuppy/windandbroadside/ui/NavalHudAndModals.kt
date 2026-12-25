package com.happypuppy.windandbroadside.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.windandbroadside.render.NavalSprites
import com.happypuppy.windandbroadside.sim.AdmiralId
import com.happypuppy.windandbroadside.sim.BoardingStance
import com.happypuppy.windandbroadside.sim.CannonMode
import com.happypuppy.windandbroadside.sim.Faction
import com.happypuppy.windandbroadside.sim.GamePhase
import com.happypuppy.windandbroadside.sim.NavalEngine
import com.happypuppy.windandbroadside.sim.NavalUiLayout
import com.happypuppy.windandbroadside.sim.Ruleset
import com.happypuppy.windandbroadside.sim.SailTrim
import com.happypuppy.windandbroadside.sim.SeaCampaignCatalog
import com.happypuppy.windandbroadside.sim.ShotType
import com.happypuppy.windandbroadside.sim.SimRect
import com.happypuppy.windandbroadside.sim.SquadronOrder
import com.happypuppy.windandbroadside.sim.SupplyMode
import com.happypuppy.windandbroadside.sim.TacticalBroadsideSystem
import com.happypuppy.windandbroadside.sim.WindAndSailingPhysics

/**
 * Option A Dark-First HUD, Contextual Helm/Gunnery Rail, and Modal Overlays.
 * All interactive buttons meet >= 48 virtual unit touch targets with >= 8 unit gaps.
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
    private var bannerText: String = ""
    private var bannerTimer: Float = 0f
    private var bannerWarn: Boolean = false

    var campaignPage: Int = 0 // 0 = Campaigns 1..5, 1 = Campaigns 6..10

    // Top HUD bar controls (y = 488..540)
    val btnSpeedPause = NavalUiLayout.btnSpeedPause
    val btnSpeedHalf = SimRect(644f, 490f, 52f, 48f)
    val btnSpeedOne = SimRect(704f, 490f, 52f, 48f)
    val btnSpeedTwo = SimRect(764f, 490f, 52f, 48f)
    val btnSpeedFour = SimRect(824f, 490f, 52f, 48f)
    val btnPauseTop = NavalUiLayout.btnPauseTop

    // Bottom Contextual Rail (y = 0..76, buttons height >= 48)
    val btnChartDetach = SimRect(510f, 14f, 96f, 48f)
    val btnChartAttach = SimRect(614f, 14f, 96f, 48f)
    val btnChartNextSq = SimRect(718f, 14f, 96f, 48f)
    val btnChartShoppe = NavalUiLayout.btnChartShoppe

    // Tactical Left Rail: Sail Trim + Squadron Order
    val btnSailFurl = SimRect(16f, 14f, 64f, 48f)
    val btnSailBattle = SimRect(88f, 14f, 76f, 48f)
    val btnSailFull = SimRect(172f, 14f, 64f, 48f)
    val btnOrderCycle = SimRect(244f, 14f, 108f, 48f)
    val btnAiHelm = SimRect(360f, 14f, 92f, 48f)

    // Tactical Right Rail: Shot Selector, Port/Stbd Broadsides, Grapple/Board
    val btnShotRound = SimRect(468f, 14f, 70f, 48f)
    val btnShotChain = SimRect(546f, 14f, 70f, 48f)
    val btnShotGrape = SimRect(624f, 14f, 70f, 48f)
    val btnFirePort = SimRect(702f, 14f, 76f, 48f)
    val btnFireStbd = SimRect(786f, 14f, 76f, 48f)
    val btnGrappleBoard = SimRect(870f, 14f, 78f, 48f)

    // Boarding Bottom Rail
    val btnStanceCharge = SimRect(16f, 14f, 116f, 48f)
    val btnStanceHold = SimRect(140f, 14f, 116f, 48f)
    val btnStanceVolley = SimRect(264f, 14f, 116f, 48f)
    val btnStanceRetreat = SimRect(388f, 14f, 116f, 48f)
    val btnQuickResolve = SimRect(752f, 14f, 192f, 48f)

    // Title Screen (READY)
    val titleCard = SimRect(200f, 46f, 560f, 448f)
    val btnTitleCampaign = SimRect(240f, 244f, 232f, 56f)
    val btnTitleCustom = SimRect(488f, 244f, 232f, 56f)
    val btnTitleRuleset = SimRect(240f, 170f, 480f, 52f)
    val btnTitleShoppe = SimRect(240f, 94f, 232f, 52f)
    val btnTitleAbout = SimRect(488f, 94f, 232f, 52f)

    // Campaign Select Screen
    val campaignCard = SimRect(60f, 24f, 840f, 492f)
    val btnCampPrevPage = SimRect(88f, 40f, 140f, 48f)
    val btnCampNextPage = SimRect(240f, 40f, 140f, 48f)
    val btnCampBack = SimRect(736f, 40f, 140f, 48f)
    val campaignRowRects: List<SimRect> = (0 until 5).map { i ->
        SimRect(88f, 368f - i * 66f, 784f, 58f)
    }

    // Custom Sea Generator Screen
    val customCard = SimRect(110f, 28f, 740f, 484f)
    val btnCustomAdmiral = SimRect(140f, 344f, 326f, 48f)
    val btnCustomSeed = SimRect(494f, 344f, 326f, 48f)
    val btnCustomIslands = SimRect(140f, 280f, 326f, 48f)
    val btnCustomWind = SimRect(494f, 280f, 326f, 48f)
    val btnCustomSupply = SimRect(140f, 216f, 326f, 48f)
    val btnCustomFog = SimRect(494f, 216f, 326f, 48f)
    val btnCustomBatteries = SimRect(140f, 152f, 680f, 48f)
    val btnCustomLaunch = SimRect(494f, 56f, 326f, 56f)
    val btnCustomBack = SimRect(140f, 56f, 200f, 56f)

    // Pause Modal
    val pauseCard = SimRect(270f, 108f, 420f, 324f)
    val btnPauseResume = SimRect(310f, 316f, 340f, 52f)
    val btnPauseShoppe = SimRect(310f, 252f, 340f, 52f)
    val btnPauseRestart = SimRect(310f, 188f, 340f, 52f)
    val btnPauseMenu = SimRect(310f, 124f, 340f, 52f)

    // Victory / Defeat Modal
    val outcomeCard = SimRect(250f, 104f, 460f, 332f)
    val btnOutcomePrimary = SimRect(290f, 186f, 380f, 54f)
    val btnOutcomeSecondary = SimRect(290f, 120f, 380f, 52f)

    // Ye Olde Options Shoppe Modal (Option A grouped cards, <= 840 wide)
    val shoppeCard = NavalUiLayout.shoppeCard
    val btnShoppeClose = NavalUiLayout.btnShoppeClose
    // Audio & Feedback (Left col)
    val btnOptMusic = NavalUiLayout.btnOptMusic
    val btnOptSfx = NavalUiLayout.btnOptSfx
    val btnOptAmbience = NavalUiLayout.btnOptAmbience
    val btnOptHaptics = NavalUiLayout.btnOptHaptics
    // Accessibility & Data (Left col bottom)
    val btnOptReducedMotion = NavalUiLayout.btnOptReducedMotion
    val btnOptResetProgress = SimRect(88f, 108f, 182f, 48f)
    val btnOptAbout = NavalUiLayout.btnOptAbout
    // Naval Realism & Gameplay (Right col)
    val btnOptRuleset = SimRect(490f, 356f, 386f, 48f)
    val btnOptWind = SimRect(490f, 300f, 189f, 48f)
    val btnOptSupply = SimRect(687f, 300f, 189f, 48f)
    val btnOptFog = SimRect(490f, 244f, 189f, 48f)
    val btnOptCannons = SimRect(687f, 244f, 189f, 48f)
    val btnOptBatteries = SimRect(490f, 188f, 189f, 48f)
    val btnOptAutoPause = SimRect(687f, 188f, 189f, 48f)

    // Reset Confirmation Modal (Cancel safe default)
    val resetCard = SimRect(270f, 150f, 420f, 240f)
    val btnResetCancel = SimRect(298f, 174f, 176f, 52f)
    val btnResetConfirm = SimRect(486f, 174f, 176f, 52f)

    // About Modal
    val aboutCard = NavalUiLayout.aboutCard
    val btnAboutTopClose = NavalUiLayout.btnAboutTopClose
    val btnAboutPrivacy = NavalUiLayout.btnAboutPrivacy
    val btnAboutRate = NavalUiLayout.btnAboutRate
    val btnAboutClose = SimRect(350f, 78f, 260f, 50f)

    private fun measureButtonWithIconStartX(rect: SimRect, label: String, scale: Float): Float {
        sprites.font.data.setScale(scale)
        layout.setText(sprites.font, label)
        val totalW = NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP + layout.width
        return rect.centerX - totalW * 0.5f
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
    ) {
        // 1. Gameplay Top HUD + Contextual Bottom Rail during active/paused naval views
        val inWorld = engine.phase == GamePhase.STRATEGIC_CHART ||
            engine.phase == GamePhase.TACTICAL_SEA ||
            engine.phase == GamePhase.DECK_BOARDING ||
            engine.phase == GamePhase.PAUSED
        if (inWorld) {
            renderTopAndBottomHud(batch, shapes, engine, leftX, worldW)
        }

        // 2. Transient Banner Toast
        if (bannerTimer > 0f && inWorld && !engine.showOptionsShoppe && !engine.showAboutModal && engine.phase != GamePhase.PAUSED) {
            GameUiPrimitives.enableAlphaBlend()
            shapes.begin(ShapeRenderer.ShapeType.Filled)
            GameUiPrimitives.drawRoundedRectFilled(shapes, 240f, 444f, 480f, 34f, 10f, bannerColor)
            shapes.end()
            batch.begin()
            GameUiPrimitives.drawCenteredText(
                batch,
                sprites.font,
                layout,
                bannerText,
                480f,
                461f,
                scale = 0.68f,
                color = if (bannerWarn) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_PRIMARY,
            )
            batch.end()
        }

        // 3. Full-Screen Menus & Modals
        when (engine.phase) {
            GamePhase.READY -> renderTitleScreen(batch, shapes, engine, leftX, bottomY, worldW, worldH)
            GamePhase.CAMPAIGN_SELECT -> renderCampaignSelect(batch, shapes, engine, leftX, bottomY, worldW, worldH)
            GamePhase.CUSTOM_GENERATOR -> renderCustomGenerator(batch, shapes, engine, leftX, bottomY, worldW, worldH)
            GamePhase.PAUSED -> if (!engine.showOptionsShoppe && !engine.showAboutModal && !engine.showResetConfirm) {
                renderPauseModal(batch, shapes, engine, leftX, bottomY, worldW, worldH)
            }
            GamePhase.VICTORY -> renderOutcomeModal(batch, shapes, engine, victory = true, leftX, bottomY, worldW, worldH)
            GamePhase.DEFEAT -> renderOutcomeModal(batch, shapes, engine, victory = false, leftX, bottomY, worldW, worldH)
            else -> Unit
        }

        // 4. Stacked Modals: Options Shoppe -> About -> Reset Confirmation
        if (engine.showOptionsShoppe) {
            renderOptionsShoppe(batch, shapes, engine, leftX, bottomY, worldW, worldH)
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
    ) {
        val map = engine.strategicMap
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        // Top HUD bar (52 u tall, y = 488..540)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, 488f, worldW, 52f)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, 486f, worldW, 2f)

        // Speed buttons (only relevant on strategic/tactical; still visible as fleet clock)
        fun speedBtn(r: SimRect, targetScale: Float) {
            val active = engine.timeScale == targetScale
            GameUiPrimitives.drawButtonFilled(
                shapes,
                r,
                if (active) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED,
                radius = 8f,
            )
        }
        speedBtn(btnSpeedPause, 0f)
        NavalUiIcons.drawPauseIcon(
            shapes, btnSpeedPause.centerX, btnSpeedPause.centerY,
            if (engine.timeScale == 0f) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
            scale = 0.92f,
        )
        speedBtn(btnSpeedHalf, 0.5f)
        speedBtn(btnSpeedOne, 1.0f)
        speedBtn(btnSpeedTwo, 2.0f)
        speedBtn(btnSpeedFour, 4.0f)
        GameUiPrimitives.drawButtonFilled(shapes, btnPauseTop, GameUiPalette.SURFACE_ELEVATED, radius = 8f)
        NavalUiIcons.drawMenuBarsIcon(shapes, btnPauseTop.centerX, btnPauseTop.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        // Bottom Contextual Rail (y = 0..76)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, 0f, worldW, 76f)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, 76f, worldW, 2f)

        val chartShoppeStartX = measureButtonWithIconStartX(btnChartShoppe, "SHOPPE", 0.52f)
        when (engine.phase) {
            GamePhase.STRATEGIC_CHART, GamePhase.PAUSED -> {
                if (engine.tacticalBattle == null && engine.boardingState == null) {
                    GameUiPrimitives.drawButtonFilled(shapes, btnChartDetach, GameUiPalette.SURFACE_ELEVATED, 10f)
                    GameUiPrimitives.drawButtonFilled(shapes, btnChartAttach, GameUiPalette.SURFACE_ELEVATED, 10f)
                    GameUiPrimitives.drawButtonFilled(shapes, btnChartNextSq, GameUiPalette.SURFACE_ELEVATED, 10f)
                    GameUiPrimitives.drawButtonFilled(shapes, btnChartShoppe, GameUiPalette.ACCENT_PRIMARY, 10f)
                    if (engine.phase == GamePhase.STRATEGIC_CHART) {
                        NavalUiIcons.drawSettingsGearIcon(
                            shapes,
                            chartShoppeStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f,
                            btnChartShoppe.centerY,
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
                val canGrapple = ship != null && battle != null &&
                    TacticalBroadsideSystem.findGrappleCandidate(battle, ship) != null

                GameUiPrimitives.drawButtonFilled(shapes, btnSailFurl, if (trim == SailTrim.FURL) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED, 8f)
                GameUiPrimitives.drawButtonFilled(shapes, btnSailBattle, if (trim == SailTrim.BATTLE) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED, 8f)
                GameUiPrimitives.drawButtonFilled(shapes, btnSailFull, if (trim == SailTrim.FULL) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED, 8f)
                GameUiPrimitives.drawButtonFilled(shapes, btnOrderCycle, GameUiPalette.SURFACE_ELEVATED, 8f)
                val aiHelm = battle?.aiWingmanHelmEnabled ?: true
                GameUiPrimitives.drawButtonFilled(shapes, btnAiHelm, if (aiHelm) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.SURFACE_ELEVATED, 8f)

                GameUiPrimitives.drawButtonFilled(shapes, btnShotRound, if (shot == ShotType.ROUND_SHOT) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED, 8f)
                GameUiPrimitives.drawButtonFilled(shapes, btnShotChain, if (shot == ShotType.CHAIN_SHOT) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED, 8f)
                GameUiPrimitives.drawButtonFilled(shapes, btnShotGrape, if (shot == ShotType.GRAPE_SHOT) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED, 8f)

                val portReady = ship != null && ship.portReload <= 0f
                val stbdReady = ship != null && ship.starboardReload <= 0f
                val approaching = battle?.grappleApproachActive == true
                GameUiPrimitives.drawButtonFilled(shapes, btnFirePort, if (portReady) GameUiPalette.ACCENT_DANGER else GameUiPalette.SURFACE_ELEVATED, 8f)
                GameUiPrimitives.drawButtonFilled(shapes, btnFireStbd, if (stbdReady) GameUiPalette.ACCENT_DANGER else GameUiPalette.SURFACE_ELEVATED, 8f)
                GameUiPrimitives.drawButtonFilled(
                    shapes,
                    btnGrappleBoard,
                    when {
                        canGrapple -> GameUiPalette.ACCENT_SUCCESS
                        approaching -> GameUiPalette.ACCENT_WARN
                        else -> GameUiPalette.SURFACE_ELEVATED
                    },
                    8f,
                )
            }
            GamePhase.DECK_BOARDING -> {
                val b = engine.boardingState
                val st = b?.playerStance ?: BoardingStance.CHARGE
                GameUiPrimitives.drawButtonFilled(shapes, btnStanceCharge, if (st == BoardingStance.CHARGE) GameUiPalette.ACCENT_DANGER else GameUiPalette.SURFACE_ELEVATED, 10f)
                GameUiPrimitives.drawButtonFilled(shapes, btnStanceHold, if (st == BoardingStance.HOLD) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED, 10f)
                GameUiPrimitives.drawButtonFilled(shapes, btnStanceVolley, if (st == BoardingStance.VOLLEY) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED, 10f)
                GameUiPrimitives.drawButtonFilled(shapes, btnStanceRetreat, if (st == BoardingStance.RETREAT) GameUiPalette.TEXT_SECONDARY else GameUiPalette.SURFACE_ELEVATED, 10f)
                val qr = b?.canQuickResolve == true
                GameUiPrimitives.drawButtonFilled(shapes, btnQuickResolve, if (qr) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.SURFACE_ELEVATED, 10f)
            }
            else -> Unit
        }
        shapes.end()

        // Top HUD & Bottom Rail Text + Wind Cherub Gauge
        batch.begin()
        val pCount = map?.squadrons?.filter { it.faction == Faction.PLAYER && it.isAlive }?.sumOf { it.ships.size } ?: 0
        val eCount = map?.squadrons?.filter { it.faction == Faction.ENEMY && it.isAlive }?.sumOf { it.ships.size } ?: 0
        val capCount = map?.shipsCaptured ?: 0
        GameUiPrimitives.drawLeftText(
            batch,
            sprites.font,
            layout,
            "FLEET $pCount vs $eCount  |  PRIZES $capCount",
            18f,
            514f,
            scale = 0.68f,
            color = GameUiPalette.TEXT_PRIMARY,
        )

        // Rotated Wind Cherub Compass Gauge at center of Top Bar
        val windTex = sprites.sprite("wind_cherub_compass")
        val windPushDeg = WindAndSailingPhysics.normalizeDegrees((map?.wind?.fromDeg ?: 90f) + 180f)
        val compassRot = windPushDeg - 90f
        batch.draw(windTex, 392f, 493f, 21f, 21f, 42f, 42f, 1f, 1f, compassRot, 0, 0, windTex.width, windTex.height, false, false)
        val windKt = ((map?.wind?.strength ?: 1f) * 14f).toInt()
        GameUiPrimitives.drawLeftText(
            batch,
            sprites.font,
            layout,
            "WIND ${windKt}KT",
            440f,
            514f,
            scale = 0.62f,
            color = GameUiPalette.ACCENT_PRIMARY,
        )

        fun speedTxt(r: SimRect, lbl: String, target: Float) {
            GameUiPrimitives.drawCenteredText(
                batch,
                sprites.font,
                layout,
                lbl,
                r.centerX,
                r.centerY,
                scale = 0.62f,
                color = if (engine.timeScale == target) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
            )
        }
        speedTxt(btnSpeedHalf, "0.5x", 0.5f)
        speedTxt(btnSpeedOne, "1x", 1.0f)
        speedTxt(btnSpeedTwo, "2x", 2.0f)
        speedTxt(btnSpeedFour, "4x", 4.0f)

        // Bottom Rail labels
        when (engine.phase) {
            GamePhase.STRATEGIC_CHART -> {
                val sel = engine.selectedStrategicSquadron()
                val info = if (sel != null) {
                    val names = sel.ships.joinToString("+") { it.shipClass.shortCode }
                    val hp = sel.ships.sumOf { it.hull.toInt() }
                    "SQ #${sel.id} [$names] HULL:$hp  |  ${map?.campaign?.title.orEmpty()}"
                } else {
                    "Tap a friendly Squadron and drag to set course"
                }
                GameUiPrimitives.drawLeftText(batch, sprites.font, layout, info, 18f, 38f, 0.64f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "DETACH", btnChartDetach.centerX, btnChartDetach.centerY, 0.60f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ATTACH", btnChartAttach.centerX, btnChartAttach.centerY, 0.60f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "NEXT SQ", btnChartNextSq.centerX, btnChartNextSq.centerY, 0.60f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawLeftText(
                    batch, sprites.font, layout, "SHOPPE",
                    chartShoppeStartX + NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP,
                    btnChartShoppe.centerY, 0.52f, GameUiPalette.BG_CANVAS,
                )
            }
            GamePhase.TACTICAL_SEA -> {
                val ship = engine.selectedTacticalPlayerShip()
                val trim = ship?.sailTrim ?: SailTrim.BATTLE
                val shot = ship?.activeShot ?: ShotType.ROUND_SHOT
                val battle = engine.tacticalBattle
                val order = map?.squadrons?.firstOrNull { it.id == battle?.playerSquadronId }?.order ?: SquadronOrder.LINE_AHEAD
                val canGrapple = ship != null && battle != null &&
                    TacticalBroadsideSystem.findGrappleCandidate(battle, ship) != null

                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "FURL", btnSailFurl.centerX, btnSailFurl.centerY, 0.58f, if (trim == SailTrim.FURL) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "BATTLE", btnSailBattle.centerX, btnSailBattle.centerY, 0.58f, if (trim == SailTrim.BATTLE) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "FULL", btnSailFull.centerX, btnSailFull.centerY, 0.58f, if (trim == SailTrim.FULL) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, order.label, btnOrderCycle.centerX, btnOrderCycle.centerY, 0.56f, GameUiPalette.TEXT_PRIMARY)
                val aiHelm = battle?.aiWingmanHelmEnabled ?: true
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, if (aiHelm) "AI HELM" else "MANUAL", btnAiHelm.centerX, btnAiHelm.centerY, 0.54f, if (aiHelm) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)

                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ROUND", btnShotRound.centerX, btnShotRound.centerY, 0.54f, if (shot == ShotType.ROUND_SHOT) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CHAIN", btnShotChain.centerX, btnShotChain.centerY, 0.54f, if (shot == ShotType.CHAIN_SHOT) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "GRAPE", btnShotGrape.centerX, btnShotGrape.centerY, 0.54f, if (shot == ShotType.GRAPE_SHOT) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)

                val ammo = ship?.record?.ammo ?: 0
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "PORT", btnFirePort.centerX, btnFirePort.centerY + 7f, 0.54f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "$ammo", btnFirePort.centerX, btnFirePort.centerY - 9f, 0.48f, GameUiPalette.TEXT_SECONDARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "STBD", btnFireStbd.centerX, btnFireStbd.centerY + 7f, 0.54f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "$ammo", btnFireStbd.centerX, btnFireStbd.centerY - 9f, 0.48f, GameUiPalette.TEXT_SECONDARY)
                val approaching = battle?.grappleApproachActive == true
                GameUiPrimitives.drawCenteredText(
                    batch,
                    sprites.font,
                    layout,
                    if (approaching) "CLOSING" else "BOARD",
                    btnGrappleBoard.centerX,
                    btnGrappleBoard.centerY,
                    0.54f,
                    if (canGrapple || approaching) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                )
            }
            GamePhase.DECK_BOARDING -> {
                val b = engine.boardingState
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CHARGE", btnStanceCharge.centerX, btnStanceCharge.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HOLD", btnStanceHold.centerX, btnStanceHold.centerY, 0.62f, if (b?.playerStance == BoardingStance.HOLD) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "VOLLEY", btnStanceVolley.centerX, btnStanceVolley.centerY, 0.62f, if (b?.playerStance == BoardingStance.VOLLEY) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RETREAT", btnStanceRetreat.centerX, btnStanceRetreat.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(
                    batch,
                    sprites.font,
                    layout,
                    if (b?.canQuickResolve == true) "QUICK RESOLVE" else "TAP DECK ZONES",
                    btnQuickResolve.centerX,
                    btnQuickResolve.centerY,
                    0.56f,
                    if (b?.canQuickResolve == true) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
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
        val shoppeStartX = measureButtonWithIconStartX(btnTitleShoppe, "OPTIONS SHOPPE", 0.56f)
        val aboutStartX = measureButtonWithIconStartX(btnTitleAbout, "ABOUT", 0.66f)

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
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ART OF WAR: HIGH SEAS", 480f, 384f, 0.98f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "16-Bit Age of Sail Naval Strategy", 480f, 352f, 0.70f, GameUiPalette.TEXT_SECONDARY)
        val totalStars = engine.saveData.campaignStars.values.sum()
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            "Campaigns Cleared: ${engine.saveData.totalVictories}  |  Stars: $totalStars/30  |  Prizes: ${engine.saveData.totalCapturedShips}",
            480f,
            326f,
            0.55f,
            GameUiPalette.ACCENT_SUCCESS,
        )

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CAMPAIGNS (1-10)", btnTitleCampaign.centerX, btnTitleCampaign.centerY, 0.72f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CUSTOM SEA", btnTitleCustom.centerX, btnTitleCustom.centerY, 0.74f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            "RULESET: ${engine.settings.ruleset.label.uppercase()} (TAP TO SWITCH)",
            btnTitleRuleset.centerX,
            btnTitleRuleset.centerY,
            0.56f,
            GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "OPTIONS SHOPPE", shoppeStartX + iconAndGap, btnTitleShoppe.centerY, 0.56f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "ABOUT", aboutStartX + iconAndGap, btnTitleAbout.centerY, 0.66f, GameUiPalette.TEXT_PRIMARY)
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
        val slice = SeaCampaignCatalog.CAMPAIGNS.subList(startIdx, minOf(startIdx + 5, SeaCampaignCatalog.CAMPAIGNS.size))

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for ((i, def) in slice.withIndex()) {
            val row = campaignRowRects[i]
            val unlocked = def.id <= engine.saveData.unlockedCampaign || def.id == 1
            GameUiPrimitives.drawButtonFilled(
                shapes,
                row,
                if (unlocked) GameUiPalette.SURFACE_ELEVATED else GameUiPalette.BG_CANVAS,
                10f,
            )
        }
        GameUiPrimitives.drawButtonFilled(shapes, btnCampPrevPage, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnCampNextPage, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnCampBack, GameUiPalette.ACCENT_PRIMARY, 10f)
        val campBackStartX = measureButtonWithIconStartX(btnCampBack, "BACK", 0.68f)
        NavalUiIcons.drawChevronIcon(shapes, btnCampPrevPage.x + 22f, btnCampPrevPage.centerY, pointingRight = false, color = GameUiPalette.TEXT_PRIMARY, scale = 0.90f)
        NavalUiIcons.drawChevronIcon(shapes, btnCampNextPage.x + btnCampNextPage.w - 22f, btnCampNextPage.centerY, pointingRight = true, color = GameUiPalette.TEXT_PRIMARY, scale = 0.90f)
        NavalUiIcons.drawBackArrowIcon(shapes, campBackStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f, btnCampBack.centerY, GameUiPalette.BG_CANVAS, scale = 0.90f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            "SELECT NAVAL CAMPAIGN (PAGE ${campaignPage + 1}/2)",
            480f,
            480f,
            0.92f,
            GameUiPalette.TEXT_PRIMARY,
        )
        for ((i, def) in slice.withIndex()) {
            val row = campaignRowRects[i]
            val unlocked = def.id <= engine.saveData.unlockedCampaign || def.id == 1
            val portrait = sprites.admiralPortrait(def.admiral)
            batch.setColor(1f, 1f, 1f, if (unlocked) 1f else 0.45f)
            batch.draw(portrait, row.x + 8f, row.y + 5f, 48f, 48f)
            batch.setColor(1f, 1f, 1f, 1f)

            val stars = engine.saveData.campaignStars[def.id] ?: 0
            val titleCol = if (unlocked) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY
            GameUiPrimitives.drawLeftText(
                batch,
                sprites.font,
                layout,
                "${def.id}. ${def.title}  -  vs ${def.admiral.displayName}",
                row.x + 68f,
                row.centerY + 11f,
                0.58f,
                titleCol,
            )
            GameUiPrimitives.drawLeftText(
                batch,
                sprites.font,
                layout,
                "${def.theaterName}: ${def.summary}",
                row.x + 68f,
                row.centerY - 12f,
                0.42f,
                GameUiPalette.TEXT_SECONDARY,
            )
            val badge = if (unlocked) "SET SAIL [$stars*]" else "LOCKED"
            GameUiPrimitives.drawRightText(
                batch,
                sprites.font,
                layout,
                badge,
                row.x + row.w - 14f,
                row.centerY + 11f,
                0.56f,
                if (unlocked) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            )
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "PAGE 1", btnCampPrevPage.centerX + 8f, btnCampPrevPage.centerY, 0.64f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "PAGE 2", btnCampNextPage.centerX - 8f, btnCampNextPage.centerY, 0.64f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout, "BACK",
            campBackStartX + NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP,
            btnCampBack.centerY, 0.68f, GameUiPalette.BG_CANVAS,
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
        for (r in listOf(btnCustomAdmiral, btnCustomSeed, btnCustomIslands, btnCustomWind, btnCustomSupply, btnCustomFog, btnCustomBatteries, btnCustomBack)) {
            GameUiPrimitives.drawButtonFilled(shapes, r, GameUiPalette.SURFACE_ELEVATED, 10f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, btnCustomLaunch, GameUiPalette.ACCENT_SUCCESS, 12f)
        val customBackStartX = measureButtonWithIconStartX(btnCustomBack, "BACK", 0.70f)
        NavalUiIcons.drawBackArrowIcon(shapes, customBackStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f, btnCustomBack.centerY, GameUiPalette.TEXT_PRIMARY, scale = 0.90f)
        shapes.end()

        val cfg = engine.customConfig
        batch.begin()
        val portrait = sprites.admiralPortrait(cfg.admiral)
        batch.draw(portrait, 455f, 404f, 50f, 50f)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CUSTOM SEA GENERATOR", 480f, 482f, 0.84f, GameUiPalette.ACCENT_WARN)

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ADMIRAL: ${cfg.admiral.displayName}", btnCustomAdmiral.centerX, btnCustomAdmiral.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SEED: ${cfg.seed} (TAP ROLL)", btnCustomSeed.centerX, btnCustomSeed.centerY, 0.62f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ISLANDS & REEFS: ${(cfg.islandDensity * 100).toInt()}%", btnCustomIslands.centerX, btnCustomIslands.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "WIND VARIABILITY: ${(cfg.windVariability * 100).toInt()}%", btnCustomWind.centerX, btnCustomWind.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SUPPLY: ${cfg.supplyMode.label}", btnCustomSupply.centerX, btnCustomSupply.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "FOG OF WAR: ${if (cfg.fogOfWar) "ON" else "OFF"}", btnCustomFog.centerX, btnCustomFog.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "COASTAL HARBOR BATTERIES: ${if (cfg.coastalBatteries) "ON" else "OFF"}", btnCustomBatteries.centerX, btnCustomBatteries.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout, "BACK",
            customBackStartX + NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP,
            btnCustomBack.centerY, 0.70f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "LAUNCH CUSTOM SEA", btnCustomLaunch.centerX, btnCustomLaunch.centerY, 0.76f, GameUiPalette.BG_CANVAS)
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
        val shoppeStartX = measureButtonWithIconStartX(btnPauseShoppe, "OPTIONS SHOPPE", 0.68f)
        val restartStartX = measureButtonWithIconStartX(btnPauseRestart, "RESTART CAMPAIGN", 0.68f)
        val menuStartX = measureButtonWithIconStartX(btnPauseMenu, "MAIN MENU", 0.68f)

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
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, title, pauseCard.centerX, 396f, 0.88f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESUME", btnPauseResume.centerX, btnPauseResume.centerY, 0.76f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "OPTIONS SHOPPE", shoppeStartX + iconAndGap, btnPauseShoppe.centerY, 0.68f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "RESTART CAMPAIGN", restartStartX + iconAndGap, btnPauseRestart.centerY, 0.68f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "MAIN MENU", menuStartX + iconAndGap, btnPauseMenu.centerY, 0.68f, GameUiPalette.TEXT_PRIMARY)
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
        val menuStartX = measureButtonWithIconStartX(btnOutcomeSecondary, "MAIN MENU", 0.68f)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, outcomeCard, border)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, btnOutcomePrimary, border)
        GameUiPrimitives.drawButtonFilled(shapes, btnOutcomeSecondary, GameUiPalette.SURFACE_ELEVATED)
        NavalUiIcons.drawHomeIcon(
            shapes, menuStartX + NavalUiLayout.BUTTON_ICON_W * 0.5f, btnOutcomeSecondary.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.88f,
        )
        shapes.end()

        batch.begin()
        val heading = if (victory) "VICTORY AT SEA!" else "FLEET LOST"
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, heading, outcomeCard.centerX, 396f, 0.96f, border)
        if (victory) {
            val stars = "*".repeat(engine.lastVictoryStars.coerceIn(1, 3))
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ADMIRALTY RATING: $stars", outcomeCard.centerX, 344f, 0.74f, GameUiPalette.ACCENT_WARN)
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, engine.lastOutcomeSummary, outcomeCard.centerX, 290f, 0.60f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            if (victory) "NEXT CAMPAIGN" else "RETRY CAMPAIGN",
            btnOutcomePrimary.centerX,
            btnOutcomePrimary.centerY,
            0.74f,
            GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout, "MAIN MENU",
            menuStartX + NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP,
            btnOutcomeSecondary.centerY, 0.68f, GameUiPalette.TEXT_PRIMARY,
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
    ) {
        val s = engine.settings
        val iconAndGap = NavalUiLayout.BUTTON_ICON_W + NavalUiLayout.BUTTON_ICON_GAP
        val halfIcon = NavalUiLayout.BUTTON_ICON_W * 0.5f
        val musicText = "Music: ${onOff(s.musicEnabled)}"
        val sfxText = "SFX: ${onOff(s.sfxEnabled)}"
        val seaText = "Sea: ${onOff(s.ambienceEnabled)}"
        val hapticsText = "Haptics: ${onOff(s.hapticsEnabled)}"
        val motionText = "Reduced Motion: ${onOff(s.reducedMotion)}"
        val musicStartX = measureButtonWithIconStartX(btnOptMusic, musicText, 0.54f)
        val sfxStartX = measureButtonWithIconStartX(btnOptSfx, sfxText, 0.54f)
        val seaStartX = measureButtonWithIconStartX(btnOptAmbience, seaText, 0.54f)
        val hapticsStartX = measureButtonWithIconStartX(btnOptHaptics, hapticsText, 0.54f)
        val motionStartX = measureButtonWithIconStartX(btnOptReducedMotion, motionText, 0.58f)
        val aboutStartX = measureButtonWithIconStartX(btnOptAbout, "ABOUT GAME", 0.52f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, shoppeCard, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        fun toggleBg(on: Boolean): Color = if (on) GameUiPalette.SURFACE_ELEVATED else GameUiPalette.BG_CANVAS
        fun toggleBtn(r: SimRect, on: Boolean) {
            GameUiPrimitives.drawButtonFilled(shapes, r, toggleBg(on), 10f)
            shapes.color = if (on) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE
            shapes.rect(r.x, r.y, 4f, r.h)
        }
        toggleBtn(btnOptMusic, s.musicEnabled)
        toggleBtn(btnOptSfx, s.sfxEnabled)
        toggleBtn(btnOptAmbience, s.ambienceEnabled)
        toggleBtn(btnOptHaptics, s.hapticsEnabled)
        toggleBtn(btnOptReducedMotion, s.reducedMotion)
        GameUiPrimitives.drawButtonFilled(shapes, btnOptResetProgress, GameUiPalette.ACCENT_DANGER, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, btnOptAbout, GameUiPalette.SURFACE_ELEVATED, 10f)

        toggleBtn(btnOptRuleset, s.ruleset == Ruleset.ADMIRAL_16BIT)
        toggleBtn(btnOptWind, s.realisticWind)
        toggleBtn(btnOptSupply, s.supplyMode == SupplyMode.REALISTIC)
        toggleBtn(btnOptFog, s.fogOfWar)
        toggleBtn(btnOptCannons, s.cannonMode == CannonMode.MANUAL_LEAD)
        toggleBtn(btnOptBatteries, s.coastalBatteriesEnabled)
        toggleBtn(btnOptAutoPause, s.autoPauseOnEncounter)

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
            if (s.reducedMotion) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            reduced = s.reducedMotion, scale = 0.90f,
        )
        NavalUiIcons.drawInfoIcon(
            shapes, aboutStartX + halfIcon, btnOptAbout.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.86f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "YE OLDE OPTIONS SHOPPE", 88f, 480f, 0.88f, GameUiPalette.ACCENT_WARN)

        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "AUDIO & FEEDBACK", 88f, 424f, 0.64f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, musicText, musicStartX + iconAndGap, btnOptMusic.centerY, 0.54f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, sfxText, sfxStartX + iconAndGap, btnOptSfx.centerY, 0.54f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, seaText, seaStartX + iconAndGap, btnOptAmbience.centerY, 0.54f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, hapticsText, hapticsStartX + iconAndGap, btnOptHaptics.centerY, 0.54f, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "ACCESSIBILITY & DATA", 88f, 268f, 0.64f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, motionText, motionStartX + iconAndGap, btnOptReducedMotion.centerY, 0.58f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESET PROGRESS", btnOptResetProgress.centerX, btnOptResetProgress.centerY, 0.48f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "ABOUT GAME", aboutStartX + iconAndGap, btnOptAbout.centerY, 0.52f, GameUiPalette.TEXT_PRIMARY)

        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "NAVAL REALISM & GAMEPLAY", 490f, 424f, 0.64f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Ruleset: ${s.ruleset.label}", btnOptRuleset.centerX, btnOptRuleset.centerY, 0.60f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Wind: ${onOff(s.realisticWind)}", btnOptWind.centerX, btnOptWind.centerY, 0.56f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Supply: ${s.supplyMode.label}", btnOptSupply.centerX, btnOptSupply.centerY, 0.46f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Fog: ${onOff(s.fogOfWar)}", btnOptFog.centerX, btnOptFog.centerY, 0.56f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Aim: ${s.cannonMode.label}", btnOptCannons.centerX, btnOptCannons.centerY, 0.50f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Batteries: ${onOff(s.coastalBatteriesEnabled)}", btnOptBatteries.centerX, btnOptBatteries.centerY, 0.52f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Auto-Pause: ${onOff(s.autoPauseOnEncounter)}", btnOptAutoPause.centerX, btnOptAutoPause.centerY, 0.52f, GameUiPalette.TEXT_PRIMARY)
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
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESET ALL PROGRESS?", resetCard.centerX, 344f, 0.80f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Clears campaign stars & unlocked theaters.", resetCard.centerX, 294f, 0.58f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CANCEL (SAFE)", btnResetCancel.centerX, btnResetCancel.centerY, 0.66f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESET", btnResetConfirm.centerX, btnResetConfirm.centerY, 0.66f, GameUiPalette.BG_CANVAS)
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
        val privacyStartX = measureButtonWithIconStartX(btnAboutPrivacy, "PRIVACY POLICY", 0.58f)
        val rateStartX = measureButtonWithIconStartX(btnAboutRate, "RATE ON PLAY", 0.58f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, aboutCard, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, btnAboutTopClose, GameUiPalette.SURFACE_ELEVATED, 10f)
        NavalUiIcons.drawCloseIcon(shapes, btnAboutTopClose.centerX, btnAboutTopClose.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        GameUiPrimitives.drawRoundedRectFilled(shapes, aboutCard.centerX - 220f, 250f, 440f, 28f, 14f, GameUiPalette.SURFACE_ELEVATED)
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
        batch.draw(logo, aboutCard.centerX - lw * 0.5f, 412f - lh * 0.5f, lw, lh)

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Art of War: High Seas", aboutCard.centerX, 330f, 0.80f, GameUiPalette.TEXT_PRIMARY)
        val versionText = "v${buildInfo.versionName} (${buildInfo.versionCode}) - Happy Puppy Apps - MIT (c) 2026 guyguy2"
        val baseVerScale = 0.49f
        sprites.font.data.setScale(baseVerScale)
        layout.setText(sprites.font, versionText)
        val verScale = if (layout.width > aboutCard.w - 40f && layout.width > 0f) {
            baseVerScale * ((aboutCard.w - 40f) / layout.width)
        } else {
            baseVerScale
        }
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            versionText,
            aboutCard.centerX,
            296f,
            verScale,
            GameUiPalette.TEXT_SECONDARY,
        )
        val trustText = "Offline - Ad-free - No data collected"
        val baseTrustScale = 0.62f
        sprites.font.data.setScale(baseTrustScale)
        layout.setText(sprites.font, trustText)
        val trustScale = if (layout.width > 416f && layout.width > 0f) baseTrustScale * (416f / layout.width) else baseTrustScale
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            trustText,
            aboutCard.centerX,
            264f,
            trustScale,
            GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawCenteredText(
            batch,
            sprites.font,
            layout,
            "Spiritual successor to The Ancient Art of War at Sea (1987)",
            aboutCard.centerX,
            234f,
            0.50f,
            GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "PRIVACY POLICY", privacyStartX + iconAndGap, btnAboutPrivacy.centerY, 0.58f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "RATE ON PLAY", rateStartX + iconAndGap, btnAboutRate.centerY, 0.58f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CLOSE", btnAboutClose.centerX, btnAboutClose.centerY, 0.70f, GameUiPalette.BG_CANVAS)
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
