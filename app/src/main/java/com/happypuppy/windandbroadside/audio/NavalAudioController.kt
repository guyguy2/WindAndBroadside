package com.happypuppy.windandbroadside.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.happypuppy.windandbroadside.sim.GamePhase
import com.happypuppy.windandbroadside.sim.NavalEvent
import com.happypuppy.windandbroadside.sim.ShoppeSettings

class NavalAudioController {
    private val sfxMap = mutableMapOf<String, Sound>()
    private val lastPlayMs = mutableMapOf<String, Long>()
    private val musicMap = mutableMapOf<String, Music>()

    private var oceanLoop: Sound? = null
    private var windLoop: Sound? = null
    private var oceanLoopId: Long = -1L
    private var windLoopId: Long = -1L

    private var activeMusicKey: String? = null
    private var trauma: Float = 0f

    init {
        val sfxNames = listOf(
            "broadside_salvo",
            "cannon_pop_single",
            "chain_shot_whirr",
            "grape_shot_blast",
            "hull_timber_splinter",
            "sail_rigging_tear",
            "water_splash_plume",
            "ship_sink_groan",
            "coastal_battery_boom",
            "sail_unfurl_snap",
            "rigging_creak",
            "in_irons_flap",
            "bosun_whistle",
            "wind_shift_whoosh",
            "reef_scrape_crunch",
            "repair_hammer_clink",
            "merchant_supply_chime",
            "crown_captured_bell",
            "grapple_hook_clank",
            "cutlass_clash",
            "musket_volley_crack",
            "ship_captured_cheer",
            "encounter_horn",
            "pause_toggle",
            "ui_compass_tap",
            "defeat_bell",
        )
        for (name in sfxNames) {
            sfxMap[name] = Gdx.audio.newSound(Gdx.files.internal("sfx/$name.wav"))
        }
        oceanLoop = Gdx.audio.newSound(Gdx.files.internal("sfx/loop_ocean_waves.wav"))
        windLoop = Gdx.audio.newSound(Gdx.files.internal("sfx/loop_wind_gust.wav"))

        val musicNames = listOf(
            "title_hornpipe_shanty",
            "strategic_voyage",
            "broadside_thunder",
            "boarding_cutlass_clash",
            "victory_salvo_fanfare",
        )
        for (name in musicNames) {
            musicMap[name] = Gdx.audio.newMusic(Gdx.files.internal("music/$name.wav")).apply {
                isLooping = name != "victory_salvo_fanfare"
                volume = 0.55f
            }
        }
    }

    fun currentTrauma(reducedMotion: Boolean): Float = if (reducedMotion) 0f else trauma

    fun decayTrauma(dt: Float) {
        trauma = (trauma - dt * 1.9f).coerceAtLeast(0f)
    }

    fun playUiTap(settings: ShoppeSettings) {
        playSfx("ui_compass_tap", 0.65f, settings)
    }

    fun playSfx(name: String, intensity: Float, settings: ShoppeSettings) {
        if (!settings.sfxEnabled) return
        val sound = sfxMap[name] ?: return
        val now = System.currentTimeMillis()
        val prev = lastPlayMs[name] ?: 0L
        if (now - prev < SFX_COOLDOWN_MS) return
        lastPlayMs[name] = now
        sound.play(intensity.coerceIn(0.15f, 1.0f))
    }

    fun handleEvents(
        events: List<NavalEvent>,
        settings: ShoppeSettings,
        phase: GamePhase,
        effectiveReducedMotion: Boolean = settings.reducedMotion,
    ) {
        for (i in events.indices) {
            when (val ev = events[i]) {
                is NavalEvent.PlaySfx -> playSfx(ev.name, ev.intensity, settings)
                is NavalEvent.HapticPulse -> {
                    if (settings.hapticsEnabled) {
                        Gdx.input.vibrate(ev.millis.coerceIn(10, 80))
                    }
                }
                is NavalEvent.CameraShake -> {
                    if (!effectiveReducedMotion) {
                        trauma = (trauma + ev.trauma).coerceAtMost(1.0f)
                    }
                }
                is NavalEvent.PhaseChanged -> syncPhaseAudio(ev.newPhase, settings)
                is NavalEvent.BannerMessage -> Unit
            }
        }
        syncPhaseAudio(phase, settings)
    }

    fun syncPhaseAudio(phase: GamePhase, settings: ShoppeSettings) {
        val isActivePlay = phase == GamePhase.STRATEGIC_CHART ||
            phase == GamePhase.TACTICAL_SEA ||
            phase == GamePhase.DECK_BOARDING

        // Ambient ocean/wind loops run ONLY during active play when ambience is enabled
        if (isActivePlay && settings.ambienceEnabled) {
            if (oceanLoopId == -1L) {
                oceanLoopId = oceanLoop?.loop(0.32f) ?: -1L
            }
            if (windLoopId == -1L) {
                windLoopId = windLoop?.loop(0.24f) ?: -1L
            }
        } else {
            stopAmbientLoops()
        }

        val desiredMusic = when {
            !settings.musicEnabled -> null
            phase == GamePhase.INTRO -> null
            phase == GamePhase.READY || phase == GamePhase.CAMPAIGN_SELECT || phase == GamePhase.CUSTOM_GENERATOR -> "title_hornpipe_shanty"
            phase == GamePhase.STRATEGIC_CHART -> "strategic_voyage"
            phase == GamePhase.TACTICAL_SEA -> "broadside_thunder"
            phase == GamePhase.DECK_BOARDING -> "boarding_cutlass_clash"
            phase == GamePhase.VICTORY -> "victory_salvo_fanfare"
            else -> null // PAUSED, DEFEAT -> stop music cleanly
        }

        if (desiredMusic != activeMusicKey) {
            activeMusicKey?.let { musicMap[it]?.stop() }
            activeMusicKey = desiredMusic
            if (desiredMusic != null) {
                musicMap[desiredMusic]?.apply {
                    volume = 0.55f
                    play()
                }
            }
        }
    }

    fun stopAmbientLoops() {
        if (oceanLoopId != -1L) {
            oceanLoop?.stop(oceanLoopId)
            oceanLoopId = -1L
        }
        if (windLoopId != -1L) {
            windLoop?.stop(windLoopId)
            windLoopId = -1L
        }
    }

    fun pauseAll() {
        stopAmbientLoops()
        activeMusicKey?.let { musicMap[it]?.pause() }
    }

    fun resumeAudio(phase: GamePhase, settings: ShoppeSettings) {
        syncPhaseAudio(phase, settings)
        activeMusicKey?.let { key ->
            val m = musicMap[key]
            if (m != null && settings.musicEnabled && !m.isPlaying) {
                m.play()
            }
        }
    }

    fun dispose() {
        stopAmbientLoops()
        oceanLoop?.dispose()
        windLoop?.dispose()
        for (s in sfxMap.values) s.dispose()
        for (m in musicMap.values) m.dispose()
        sfxMap.clear()
        musicMap.clear()
    }

    companion object {
        private const val SFX_COOLDOWN_MS = 48L
    }
}
