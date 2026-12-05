#!/usr/bin/env python3
"""
Deterministic 22050 Hz 16-bit mono PCM WAV synthesizer for Wind & Broadside.
Generates:
- 5 original 16-bit nautical music tracks in app/src/main/assets/music/ (-6.0 dB peak).
- 2 seamless ocean/wind ambient loops in app/src/main/assets/sfx/ (-5.0 dB / -4.5 dB peak).
- 26 original 16-bit naval SFX in app/src/main/assets/sfx/ (-0.7 dB peak).
"""

from __future__ import annotations

import os
import wave
import numpy as np
from scipy import signal

SR = 22050
SFX_PEAK = 10.0 ** (-0.7 / 20.0)
LOOP_OCEAN_PEAK = 10.0 ** (-5.0 / 20.0)
LOOP_WIND_PEAK = 10.0 ** (-4.5 / 20.0)
BGM_PEAK = 10.0 ** (-6.0 / 20.0)

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SFX_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sfx")
MUSIC_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "music")


def t_axis(dur_sec: float) -> np.ndarray:
    return np.arange(int(round(dur_sec * SR)), dtype=np.float64) / SR


def bandpass(x: np.ndarray, lo_hz: float, hi_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    lo = max(20.0, min(lo_hz, nyq - 150.0)) / nyq
    hi = max(lo + 0.005, min(hi_hz, nyq - 50.0) / nyq)
    sos = signal.butter(order, [lo, hi], btype="bandpass", output="sos")
    return signal.sosfilt(sos, x)


def lowpass(x: np.ndarray, cutoff_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    c = max(20.0, min(cutoff_hz, nyq - 50.0)) / nyq
    sos = signal.butter(order, c, btype="lowpass", output="sos")
    return signal.sosfilt(sos, x)


def highpass(x: np.ndarray, cutoff_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    c = max(20.0, min(cutoff_hz, nyq - 50.0)) / nyq
    sos = signal.butter(order, c, btype="highpass", output="sos")
    return signal.sosfilt(sos, x)


def sine_sweep(f_start: float, f_end: float, dur_sec: float, exp_curve: bool = True) -> np.ndarray:
    t = t_axis(dur_sec)
    u = t / max(dur_sec, 1e-6)
    freq = f_start * ((f_end / f_start) ** u) if exp_curve else (f_start + (f_end - f_start) * u)
    phase = 2.0 * np.pi * np.cumsum(freq) / SR
    return np.sin(phase)


def pulse_wave(freq: float, dur_sec: float, duty: float = 0.28) -> np.ndarray:
    t = t_axis(dur_sec)
    return np.where(((t * freq) % 1.0) < duty, 1.0, -1.0)


def triangle_wave(freq: float, dur_sec: float) -> np.ndarray:
    t = t_axis(dur_sec)
    return 2.0 * np.abs(2.0 * ((t * freq) % 1.0) - 1.0) - 1.0


def fm_horn(freq: float, dur_sec: float, mod_index: float = 1.6) -> np.ndarray:
    t = t_axis(dur_sec)
    env = np.minimum(1.0, t / 0.015) * np.exp(-2.8 * t)
    mod = mod_index * np.exp(-3.5 * t) * np.sin(2.0 * np.pi * freq * 2.0 * t)
    return np.sin(2.0 * np.pi * freq * t + mod) * env


def white_noise(dur_sec: float, seed: int) -> np.ndarray:
    rng = np.random.default_rng(seed)
    return rng.uniform(-1.0, 1.0, int(round(dur_sec * SR)))


def adsr(n: int, attack_s: float = 0.01, decay_s: float = 0.06, sustain: float = 0.7, release_s: float = 0.04) -> np.ndarray:
    a = min(n, max(1, int(round(attack_s * SR))))
    d = min(n - a, max(1, int(round(decay_s * SR))))
    r = min(n - a - d, max(1, int(round(release_s * SR))))
    s = max(0, n - a - d - r)
    parts = [
        np.linspace(0.0, 1.0, a, endpoint=False),
        np.linspace(1.0, sustain, d, endpoint=False),
        np.full(s, sustain, dtype=np.float64),
        np.linspace(sustain, 0.0, r, endpoint=True),
    ]
    return np.concatenate(parts)[:n]


def fade_edges(x: np.ndarray, fade_ms: float = 4.0) -> np.ndarray:
    n = min(len(x) // 2, max(1, int(round(SR * fade_ms / 1000.0))))
    out = x.copy()
    out[:n] *= np.linspace(0.0, 1.0, n)
    out[-n:] *= np.linspace(1.0, 0.0, n)
    return out


def write_wav(path: str, samples: np.ndarray, peak: float, loop_crossfade: bool = False) -> None:
    arr = samples.astype(np.float64)
    if loop_crossfade:
        cf = min(len(arr) // 6, int(round(0.25 * SR)))
        if cf > 10:
            w = np.linspace(0.0, 1.0, cf)
            head = arr[:cf].copy()
            tail = arr[-cf:].copy()
            arr[:cf] = head * w + tail * (1.0 - w)
            arr[-cf:] = tail * (1.0 - w) + head * w
    else:
        arr = fade_edges(arr, 3.0)
    mx = float(np.max(np.abs(arr)))
    if mx > 1e-9:
        arr = arr * (peak / mx)
    pcm = np.clip(np.round(arr * 32767.0), -32768, 32767).astype(np.int16)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())


def note_hz(midi: int) -> float:
    return 440.0 * (2.0 ** ((midi - 69) / 12.0))


def synth_music_track(
    filename: str,
    bpm: float,
    melody: list[tuple[int, float]],
    bass: list[tuple[int, float]],
    lead_kind: str,
    seed: int,
) -> None:
    sec_per_beat = 60.0 / bpm
    total_beats = sum(d for _, d in melody)
    total_n = int(round(total_beats * sec_per_beat * SR))
    mix = np.zeros(total_n, dtype=np.float64)
    rng = np.random.default_rng(seed)

    # Lead instrument (fife, concertina, brass)
    pos = 0
    for m_note, beats in melody:
        n = min(total_n - pos, int(round(beats * sec_per_beat * SR)))
        if n <= 0:
            break
        if m_note > 0:
            dur = n / SR
            f = note_hz(m_note)
            t = np.arange(n, dtype=np.float64) / SR
            if lead_kind == "hornpipe":
                sig = 0.65 * pulse_wave(f, dur, 0.30)[:n] + 0.35 * np.sin(2.0 * np.pi * f * 2.0 * t)
                sig = lowpass(sig, 2800.0)
            elif lead_kind == "brass":
                sig = 0.7 * fm_horn(f, dur, 1.8)[:n] + 0.3 * triangle_wave(f, dur)[:n]
            else:
                sig = 0.6 * triangle_wave(f, dur)[:n] + 0.4 * pulse_wave(f, dur, 0.22)[:n]
                sig = lowpass(sig, 2400.0)
            env = adsr(n, 0.012, 0.06, 0.72, 0.04)
            mix[pos:pos + n] += 0.52 * sig * env
        pos += n

    # Bass / plucked strings
    pos = 0
    while pos < total_n:
        for b_note, beats in bass:
            n = min(total_n - pos, int(round(beats * sec_per_beat * SR)))
            if n <= 0:
                break
            if b_note > 0:
                dur = n / SR
                f = note_hz(b_note)
                sig = triangle_wave(f, dur)[:n] + 0.3 * np.sin(2.0 * np.pi * f * 0.5 * (np.arange(n) / SR))
                env = adsr(n, 0.008, 0.08, 0.55, 0.04)
                mix[pos:pos + n] += 0.38 * sig * env
            pos += n

    # Naval snare & kick pulse on beats
    step_samples = int(round(0.5 * sec_per_beat * SR))
    idx = 0
    step_i = 0
    while idx < total_n:
        if step_i % 2 == 0:
            kn = min(total_n - idx, int(0.09 * SR))
            kick = sine_sweep(125.0, 42.0, kn / SR)[:kn] * np.exp(-28.0 * (np.arange(kn) / SR))
            mix[idx:idx + kn] += 0.42 * kick
        else:
            sn = min(total_n - idx, int(0.07 * SR))
            nz = rng.uniform(-1.0, 1.0, sn)
            snare = bandpass(nz, 900.0, 4200.0) * np.exp(-36.0 * (np.arange(sn) / SR))
            mix[idx:idx + sn] += 0.24 * snare
        idx += step_samples
        step_i += 1

    write_wav(os.path.join(MUSIC_DIR, filename), mix, BGM_PEAK, loop_crossfade=True)


def generate_all_music() -> None:
    # 1. Title Hornpipe Shanty (D Dorian / Sea Shanty jig)
    synth_music_track(
        "title_hornpipe_shanty.wav",
        bpm=132.0,
        melody=[
            (62, 0.5), (65, 0.5), (69, 1.0), (67, 0.5), (65, 0.5), (62, 1.0),
            (64, 0.5), (67, 0.5), (72, 1.0), (71, 0.5), (69, 0.5), (67, 1.0),
            (69, 0.5), (72, 0.5), (74, 1.0), (72, 0.5), (69, 0.5), (65, 1.0),
            (67, 0.5), (65, 0.5), (64, 0.5), (62, 0.5), (62, 2.0),
        ],
        bass=[(38, 1.0), (45, 1.0), (41, 1.0), (45, 1.0), (43, 1.0), (40, 1.0), (38, 2.0)],
        lead_kind="hornpipe",
        seed=101,
    )
    # 2. Strategic Voyage
    synth_music_track(
        "strategic_voyage.wav",
        bpm=104.0,
        melody=[
            (60, 1.0), (64, 0.5), (67, 0.5), (69, 1.5), (67, 0.5),
            (65, 1.0), (64, 1.0), (62, 2.0),
            (67, 1.0), (71, 0.5), (72, 0.5), (74, 1.5), (72, 0.5),
            (69, 1.0), (67, 1.0), (64, 2.0),
        ],
        bass=[(36, 2.0), (41, 2.0), (38, 2.0), (43, 2.0)],
        lead_kind="voyage",
        seed=202,
    )
    # 3. Broadside Thunder
    synth_music_track(
        "broadside_thunder.wav",
        bpm=140.0,
        melody=[
            (57, 0.5), (57, 0.5), (60, 0.5), (64, 0.5), (65, 1.0), (64, 1.0),
            (62, 0.5), (64, 0.5), (65, 0.5), (69, 0.5), (67, 1.0), (64, 1.0),
            (69, 0.5), (72, 0.5), (71, 0.5), (69, 0.5), (67, 1.0), (65, 1.0),
            (64, 0.5), (62, 0.5), (60, 0.5), (59, 0.5), (57, 2.0),
        ],
        bass=[(33, 0.5), (33, 0.5), (40, 1.0), (36, 0.5), (36, 0.5), (43, 1.0)],
        lead_kind="brass",
        seed=303,
    )
    # 4. Boarding Cutlass Clash
    synth_music_track(
        "boarding_cutlass_clash.wav",
        bpm=156.0,
        melody=[
            (64, 0.5), (67, 0.5), (71, 0.5), (72, 0.5), (71, 0.5), (67, 0.5), (64, 1.0),
            (66, 0.5), (69, 0.5), (72, 0.5), (74, 0.5), (72, 0.5), (69, 0.5), (66, 1.0),
            (71, 0.5), (74, 0.5), (76, 1.0), (74, 0.5), (72, 0.5), (71, 1.0),
            (69, 0.5), (67, 0.5), (66, 0.5), (64, 0.5), (64, 2.0),
        ],
        bass=[(40, 0.5), (47, 0.5), (40, 0.5), (47, 0.5), (38, 0.5), (45, 0.5), (38, 0.5), (45, 0.5)],
        lead_kind="hornpipe",
        seed=404,
    )
    # 5. Victory Salvo Fanfare
    synth_music_track(
        "victory_salvo_fanfare.wav",
        bpm=120.0,
        melody=[
            (60, 0.5), (64, 0.5), (67, 1.0), (72, 1.5), (71, 0.5),
            (72, 1.0), (76, 1.0), (74, 2.0),
            (72, 0.5), (74, 0.5), (76, 1.0), (79, 2.0),
            (76, 1.0), (72, 3.0),
        ],
        bass=[(36, 1.0), (43, 1.0), (41, 1.0), (43, 1.0), (36, 2.0), (43, 2.0)],
        lead_kind="brass",
        seed=505,
    )


def generate_loops_and_sfx() -> None:
    def save_sfx(name: str, x: np.ndarray) -> None:
        write_wav(os.path.join(SFX_DIR, name), x, SFX_PEAK, loop_crossfade=False)

    # 2 Ambient Loops
    dur = 3.2
    t = t_axis(dur)
    ocean_nz = lowpass(white_noise(dur, 11), 650.0)
    surf_mod = 0.55 + 0.45 * np.sin(2.0 * np.pi * (t / dur) * 2.0)
    ocean = ocean_nz * surf_mod + 0.20 * bandpass(white_noise(dur, 12), 700.0, 1800.0) * (surf_mod ** 2)
    write_wav(os.path.join(SFX_DIR, "loop_ocean_waves.wav"), ocean, LOOP_OCEAN_PEAK, loop_crossfade=True)

    wind_nz = bandpass(white_noise(dur, 13), 240.0, 1100.0)
    gust_mod = 0.50 + 0.50 * np.sin(2.0 * np.pi * (t / dur) * 1.0 + 0.8)
    write_wav(os.path.join(SFX_DIR, "loop_wind_gust.wav"), wind_nz * gust_mod, LOOP_WIND_PEAK, loop_crossfade=True)

    # Naval Gunnery & Damage (9)
    # 1. broadside_salvo
    d = 0.58
    ts = t_axis(d)
    salvo = np.zeros_like(ts)
    for off in (0.0, 0.045, 0.095, 0.14):
        idx = int(off * SR)
        rem = len(ts) - idx
        boom = sine_sweep(130.0, 34.0, rem / SR)[:rem] * np.exp(-9.0 * (np.arange(rem) / SR))
        blast = lowpass(white_noise(rem / SR, 20 + idx), 950.0) * np.exp(-7.5 * (np.arange(rem) / SR))
        salvo[idx:] += 0.65 * boom + 0.70 * blast
    save_sfx("broadside_salvo.wav", salvo)

    # 2. cannon_pop_single
    d = 0.34
    t = t_axis(d)
    pop = sine_sweep(170.0, 42.0, d) * np.exp(-13.0 * t) + 0.65 * lowpass(white_noise(d, 21), 1100.0) * np.exp(-11.0 * t)
    save_sfx("cannon_pop_single.wav", pop)

    # 3. chain_shot_whirr
    d = 0.42
    t = t_axis(d)
    whirr = (0.5 + 0.5 * np.sin(2.0 * np.pi * 24.0 * t)) * bandpass(white_noise(d, 22), 900.0, 3400.0) * np.exp(-4.5 * t)
    whirr += 0.5 * sine_sweep(680.0, 320.0, d) * np.exp(-7.0 * t)
    save_sfx("chain_shot_whirr.wav", whirr)

    # 4. grape_shot_blast
    d = 0.36
    t = t_axis(d)
    grape = bandpass(white_noise(d, 23), 650.0, 4600.0) * np.exp(-10.5 * t) + 0.55 * sine_sweep(220.0, 58.0, d) * np.exp(-14.0 * t)
    save_sfx("grape_shot_blast.wav", grape)

    # 5. hull_timber_splinter
    d = 0.38
    t = t_axis(d)
    splinter = bandpass(white_noise(d, 24), 450.0, 3200.0) * np.exp(-9.0 * t) + 0.5 * sine_sweep(340.0, 95.0, d) * np.exp(-15.0 * t)
    save_sfx("hull_timber_splinter.wav", splinter)

    # 6. sail_rigging_tear
    d = 0.34
    t = t_axis(d)
    tear = highpass(white_noise(d, 25), 1400.0) * np.exp(-8.0 * t) + 0.35 * sine_sweep(900.0, 260.0, d) * np.exp(-9.0 * t)
    save_sfx("sail_rigging_tear.wav", tear)

    # 7. water_splash_plume
    d = 0.44
    t = t_axis(d)
    splash = bandpass(white_noise(d, 26), 350.0, 2600.0) * np.minimum(1.0, t / 0.025) * np.exp(-6.5 * t)
    save_sfx("water_splash_plume.wav", splash)

    # 8. ship_sink_groan
    d = 0.85
    t = t_axis(d)
    groan = sine_sweep(145.0, 46.0, d) * np.exp(-2.8 * t) + 0.45 * lowpass(white_noise(d, 27), 500.0) * np.exp(-3.2 * t)
    save_sfx("ship_sink_groan.wav", groan)

    # 9. coastal_battery_boom
    d = 0.62
    t = t_axis(d)
    cboom = sine_sweep(110.0, 28.0, d) * np.exp(-6.0 * t) + 0.75 * lowpass(white_noise(d, 28), 750.0) * np.exp(-5.5 * t)
    save_sfx("coastal_battery_boom.wav", cboom)

    # Sailing & Strategic Chart (9)
    # 10. sail_unfurl_snap
    d = 0.24
    t = t_axis(d)
    snap = bandpass(white_noise(d, 30), 600.0, 2800.0) * np.exp(-14.0 * t) + 0.4 * sine_sweep(190.0, 85.0, d) * np.exp(-16.0 * t)
    save_sfx("sail_unfurl_snap.wav", snap)

    # 11. rigging_creak
    d = 0.36
    t = t_axis(d)
    creak = pulse_wave(210.0, d, 0.16) * (0.5 + 0.5 * np.sin(2.0 * np.pi * 11.0 * t)) * np.exp(-6.0 * t)
    save_sfx("rigging_creak.wav", bandpass(creak, 280.0, 1400.0))

    # 12. in_irons_flap
    d = 0.35
    t = t_axis(d)
    flap = bandpass(white_noise(d, 31), 350.0, 1900.0) * (0.4 + 0.6 * np.abs(np.sin(2.0 * np.pi * 9.0 * t))) * np.exp(-4.5 * t)
    save_sfx("in_irons_flap.wav", flap)

    # 13. bosun_whistle
    d = 0.45
    t = t_axis(d)
    trill = 2200.0 + 180.0 * np.sin(2.0 * np.pi * 24.0 * t)
    bosun = np.sin(2.0 * np.pi * np.cumsum(trill) / SR) * adsr(len(t), 0.02, 0.04, 0.85, 0.08)
    save_sfx("bosun_whistle.wav", bosun)

    # 14. wind_shift_whoosh
    d = 0.42
    t = t_axis(d)
    whoosh = bandpass(white_noise(d, 32), 280.0, 1800.0) * np.sin(np.pi * t / d)
    save_sfx("wind_shift_whoosh.wav", whoosh)

    # 15. reef_scrape_crunch
    d = 0.38
    t = t_axis(d)
    scrape = bandpass(white_noise(d, 33), 260.0, 1600.0) * np.exp(-7.5 * t) + 0.5 * pulse_wave(95.0, d, 0.25) * np.exp(-9.0 * t)
    save_sfx("reef_scrape_crunch.wav", scrape)

    # 16. repair_hammer_clink
    d = 0.28
    t = t_axis(d)
    clink = (np.sin(2.0 * np.pi * 1380.0 * t) + 0.6 * np.sin(2.0 * np.pi * 2120.0 * t)) * np.exp(-14.0 * t)
    save_sfx("repair_hammer_clink.wav", clink)

    # 17. merchant_supply_chime
    d = 0.36
    t = t_axis(d)
    half = len(t) // 2
    chime = np.concatenate([
        triangle_wave(660.0, d * 0.5)[:half] * np.exp(-9.0 * t[:half]),
        triangle_wave(990.0, d * 0.5)[:len(t) - half] * np.exp(-7.5 * t[:len(t) - half]),
    ])
    save_sfx("merchant_supply_chime.wav", chime)

    # 18. crown_captured_bell
    d = 0.72
    t = t_axis(d)
    bell = (
        np.sin(2.0 * np.pi * 523.25 * t)
        + 0.55 * np.sin(2.0 * np.pi * 1046.5 * t)
        + 0.35 * np.sin(2.0 * np.pi * 1567.9 * t)
    ) * np.exp(-3.8 * t)
    save_sfx("crown_captured_bell.wav", bell)

    # Boarding & UI (8)
    # 19. grapple_hook_clank
    d = 0.30
    t = t_axis(d)
    clank = (
        np.sin(2.0 * np.pi * 880.0 * t)
        + 0.7 * np.sin(2.0 * np.pi * 1490.0 * t)
        + 0.4 * bandpass(white_noise(d, 40), 1200.0, 4400.0)
    ) * np.exp(-13.0 * t)
    save_sfx("grapple_hook_clank.wav", clank)

    # 20. cutlass_clash
    d = 0.26
    t = t_axis(d)
    clash = (
        np.sin(2.0 * np.pi * 1950.0 * t)
        + 0.6 * np.sin(2.0 * np.pi * 3120.0 * t)
        + 0.5 * highpass(white_noise(d, 41), 2200.0)
    ) * np.exp(-16.0 * t)
    save_sfx("cutlass_clash.wav", clash)

    # 21. musket_volley_crack
    d = 0.34
    t = t_axis(d)
    musket = bandpass(white_noise(d, 42), 700.0, 5200.0) * np.exp(-15.0 * t) + 0.45 * sine_sweep(260.0, 65.0, d) * np.exp(-18.0 * t)
    save_sfx("musket_volley_crack.wav", musket)

    # 22. ship_captured_cheer
    d = 0.55
    t = t_axis(d)
    q = len(t) // 3
    cheer = np.concatenate([
        fm_horn(523.25, d / 3.0)[:q],
        fm_horn(659.25, d / 3.0)[:q],
        fm_horn(783.99, d - 2 * (d / 3.0))[:len(t) - 2 * q],
    ])
    save_sfx("ship_captured_cheer.wav", cheer)

    # 23. encounter_horn
    d = 0.52
    t = t_axis(d)
    horn = fm_horn(220.0, d, 2.2) * adsr(len(t), 0.03, 0.1, 0.85, 0.12)
    save_sfx("encounter_horn.wav", horn)

    # 24. pause_toggle
    d = 0.14
    t = t_axis(d)
    ptog = triangle_wave(520.0, d) * np.exp(-18.0 * t)
    save_sfx("pause_toggle.wav", ptog)

    # 25. ui_compass_tap
    d = 0.08
    t = t_axis(d)
    tap = (np.sin(2.0 * np.pi * 920.0 * t) + 0.4 * np.sin(2.0 * np.pi * 1380.0 * t)) * np.exp(-32.0 * t)
    save_sfx("ui_compass_tap.wav", tap)

    # 26. defeat_bell
    d = 0.78
    t = t_axis(d)
    dbell = (np.sin(2.0 * np.pi * 196.0 * t) + 0.5 * np.sin(2.0 * np.pi * 293.66 * t)) * np.exp(-3.4 * t)
    save_sfx("defeat_bell.wav", dbell)


def main() -> None:
    generate_all_music()
    generate_loops_and_sfx()
    print(f"Synthesized 5 music tracks -> {MUSIC_DIR}")
    print(f"Synthesized 28 SFX & loops -> {SFX_DIR}")


if __name__ == "__main__":
    main()
