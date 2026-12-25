package com.happypuppy.windandbroadside

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.windandbroadside.audio.NavalAudioController
import com.happypuppy.windandbroadside.data.GameRepository
import com.happypuppy.windandbroadside.input.NavalInputController
import com.happypuppy.windandbroadside.render.NavalSprites
import com.happypuppy.windandbroadside.render.StrategicChartRenderer
import com.happypuppy.windandbroadside.render.TacticalAndBoardingRenderer
import com.happypuppy.windandbroadside.sim.GamePhase
import com.happypuppy.windandbroadside.sim.NavalEngine
import com.happypuppy.windandbroadside.sim.NavalEvent
import com.happypuppy.windandbroadside.sim.SafeAreaInsets
import com.happypuppy.windandbroadside.sim.SafeAreaInsetsSource
import com.happypuppy.windandbroadside.sim.SafeAreaPixelInsets
import com.happypuppy.windandbroadside.ui.AppBuildInfo
import com.happypuppy.windandbroadside.ui.GameUiPalette
import com.happypuppy.windandbroadside.ui.NavalHudAndModals
import com.happypuppy.windandbroadside.ui.StartupSplashController
import kotlin.math.cos
import kotlin.math.sin

class WindBroadsideGdxGame(
    private val buildInfo: AppBuildInfo,
    private val safeAreaInsetsSource: SafeAreaInsetsSource = SafeAreaInsetsSource { it.set(0, 0, 0, 0) },
    private val onRateApp: () -> Unit,
    private val onOpenPrivacy: () -> Unit,
    private val onFirstFrameRendered: () -> Unit,
) : ApplicationAdapter() {

    private lateinit var camera: OrthographicCamera
    private lateinit var viewport: ExtendViewport
    private lateinit var batch: SpriteBatch
    private lateinit var shapes: ShapeRenderer

    private lateinit var repository: GameRepository
    private lateinit var engine: NavalEngine
    private lateinit var sprites: NavalSprites
    private lateinit var audio: NavalAudioController
    private lateinit var chartRenderer: StrategicChartRenderer
    private lateinit var tacRenderer: TacticalAndBoardingRenderer
    private lateinit var hud: NavalHudAndModals
    private lateinit var splash: StartupSplashController
    private lateinit var inputController: NavalInputController

    private var animTime: Float = 0f
    private var lastSavedPhase: GamePhase = GamePhase.INTRO
    private var firstFrameNotified: Boolean = false
    private val eventsBuffer = mutableListOf<NavalEvent>()
    private val pixelInsets = SafeAreaPixelInsets()
    private val worldSafeInsets = SafeAreaInsets()

    override fun create() {
        camera = OrthographicCamera()
        viewport = ExtendViewport(WORLD_W, WORLD_H, camera)
        viewport.update(Gdx.graphics.width, Gdx.graphics.height, true)

        batch = SpriteBatch()
        shapes = ShapeRenderer()

        repository = GameRepository()
        val loaded = repository.load()
        engine = NavalEngine(initialSave = loaded)
        sprites = NavalSprites()
        audio = NavalAudioController()
        chartRenderer = StrategicChartRenderer(sprites)
        tacRenderer = TacticalAndBoardingRenderer(sprites)
        hud = NavalHudAndModals(sprites, buildInfo)
        splash = StartupSplashController()

        inputController = NavalInputController(
            viewport = viewport,
            engine = engine,
            hud = hud,
            tacRenderer = tacRenderer,
            audio = audio,
            splash = splash,
            systemReducedMotionProvider = buildInfo.systemReducedMotionProvider,
            onSaveRequested = { repository.save(engine.saveData) },
            onOpenPrivacy = onOpenPrivacy,
            onRateApp = onRateApp,
        )
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.inputProcessor = inputController
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, true)
    }

    override fun render() {
        val rawDt = Gdx.graphics.deltaTime
        val dt = rawDt.coerceIn(0f, 0.05f)
        animTime += dt

        val systemReduced = buildInfo.systemReducedMotionProvider()
        val effectiveReduced = engine.isEffectiveReducedMotion(systemReduced)
        if (splash.isActive) {
            splash.step(dt, effectiveReduced)
            if (!splash.isActive && engine.phase == GamePhase.INTRO) {
                engine.finishIntro()
            }
        } else if (engine.phase == GamePhase.INTRO) {
            engine.finishIntro()
        }

        engine.step(dt)
        hud.update(dt)
        audio.decayTrauma(dt)

        engine.drainEvents(eventsBuffer)
        for (i in eventsBuffer.indices) {
            val ev = eventsBuffer[i]
            if (ev is NavalEvent.BannerMessage) {
                hud.showBanner(ev.text, ev.isWarning)
            }
        }
        audio.handleEvents(eventsBuffer, engine.settings, engine.phase, effectiveReduced)

        if (engine.phase != lastSavedPhase) {
            if (engine.phase == GamePhase.VICTORY || engine.phase == GamePhase.DEFEAT || engine.phase == GamePhase.PAUSED) {
                repository.save(engine.saveData)
            }
            lastSavedPhase = engine.phase
        }

        // Trauma camera shake (zero-GC)
        val shake = audio.currentTrauma(effectiveReduced)
        val shakeAmp = shake * shake * 7f
        val shakeX = if (shakeAmp > 0.05f) cos(animTime * 47f) * shakeAmp else 0f
        val shakeY = if (shakeAmp > 0.05f) sin(animTime * 59f) * shakeAmp else 0f
        camera.position.set(WORLD_W * 0.5f + shakeX, WORLD_H * 0.5f + shakeY, 0f)
        camera.update()

        Gdx.gl.glClearColor(
            GameUiPalette.BG_CANVAS.r,
            GameUiPalette.BG_CANVAS.g,
            GameUiPalette.BG_CANVAS.b,
            1f,
        )
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        batch.projectionMatrix = camera.combined
        shapes.projectionMatrix = camera.combined

        val leftX = camera.position.x - viewport.worldWidth * 0.5f
        val bottomY = camera.position.y - viewport.worldHeight * 0.5f
        val worldW = viewport.worldWidth
        val worldH = viewport.worldHeight

        safeAreaInsetsSource.readPixelInsets(pixelInsets)
        worldSafeInsets.setFromPixels(
            px = pixelInsets,
            screenW = viewport.screenWidth,
            screenH = viewport.screenHeight,
            worldW = worldW,
            worldH = worldH,
        )
        hud.updateLayout(leftX, bottomY, worldW, worldH, worldSafeInsets)

        val playBottomY = hud.hudLayout.playfieldBottomY
        val playTopY = hud.hudLayout.playfieldTopY

        when (engine.phase) {
            GamePhase.STRATEGIC_CHART -> {
                engine.strategicMap?.let {
                    chartRenderer.render(batch, shapes, engine, it, leftX, bottomY, worldW, worldH, animTime, effectiveReduced)
                }
            }
            GamePhase.TACTICAL_SEA -> {
                engine.tacticalBattle?.let {
                    tacRenderer.renderTactical(batch, shapes, engine, it, leftX, bottomY, worldW, worldH, animTime, effectiveReduced)
                }
            }
            GamePhase.DECK_BOARDING -> {
                engine.boardingState?.let {
                    tacRenderer.renderBoarding(batch, shapes, engine, it, leftX, bottomY, worldW, worldH, animTime, effectiveReduced, playBottomY, playTopY)
                }
            }
            GamePhase.PAUSED -> {
                when (engine.prePausePhase) {
                    GamePhase.TACTICAL_SEA -> engine.tacticalBattle?.let {
                        tacRenderer.renderTactical(batch, shapes, engine, it, leftX, bottomY, worldW, worldH, animTime, effectiveReduced)
                    }
                    GamePhase.DECK_BOARDING -> engine.boardingState?.let {
                        tacRenderer.renderBoarding(batch, shapes, engine, it, leftX, bottomY, worldW, worldH, animTime, effectiveReduced, playBottomY, playTopY)
                    }
                    else -> engine.strategicMap?.let {
                        chartRenderer.render(batch, shapes, engine, it, leftX, bottomY, worldW, worldH, animTime, effectiveReduced)
                    }
                }
            }
            GamePhase.VICTORY, GamePhase.DEFEAT -> {
                engine.strategicMap?.let {
                    chartRenderer.render(batch, shapes, engine, it, leftX, bottomY, worldW, worldH, animTime, effectiveReduced)
                }
            }
            else -> Unit
        }

        hud.render(batch, shapes, engine, splash, leftX, bottomY, worldW, worldH, systemReduced)

        if (!firstFrameNotified) {
            firstFrameNotified = true
            onFirstFrameRendered()
        }
    }

    override fun pause() {
        engine.onSystemPause()
        audio.pauseAll()
        repository.save(engine.saveData)
    }

    override fun resume() {
        audio.resumeAudio(engine.phase, engine.settings)
    }

    override fun dispose() {
        repository.save(engine.saveData)
        batch.dispose()
        shapes.dispose()
        sprites.dispose()
        audio.dispose()
    }

    companion object {
        const val WORLD_W = 960f
        const val WORLD_H = 540f
    }
}
