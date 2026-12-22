"""Generates custom Ogg Vorbis SFX files and sounds.json for Undying Arcana.

Uses numpy for multi-layered synthesis (FM metallic partials, bandpass noise bursts,
sub-bass sweeps, harmonic chimes) and imageio_ffmpeg's bundled ffmpeg (libvorbis)
to encode mono 44.1 kHz .ogg files suitable for Minecraft 1.12.2 3D positional audio.
"""
import io
import json
import os
import subprocess
import wave
import numpy as np
import imageio_ffmpeg

SR = 44100
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "undyingarcana")
SOUNDS_DIR = os.path.join(RES_DIR, "sounds")
SOUNDS_JSON = os.path.join(RES_DIR, "sounds.json")
FFMPEG = imageio_ffmpeg.get_ffmpeg_exe()
RNG = np.random.default_rng(20261214)


def t_arr(dur):
    return np.linspace(0.0, dur, max(1, int(SR * dur)), endpoint=False, dtype=np.float64)


def env_exp(t, attack=0.005, decay=0.2):
    a = np.clip(t / max(1e-4, attack), 0.0, 1.0)
    d = np.exp(-np.maximum(0.0, t - attack) / max(1e-4, decay))
    return a * d


def env_trap(t, attack=0.01, hold=0.1, release=0.1):
    dur = t[-1] + 1.0 / SR
    a = np.clip(t / max(1e-4, attack), 0.0, 1.0)
    r = np.clip((dur - t) / max(1e-4, release), 0.0, 1.0)
    return np.minimum(a, r)


def sweep(t, f0, f1, curve=1.0):
    u = np.clip(t / max(1e-4, t[-1]), 0.0, 1.0) ** curve
    freq = f0 + (f1 - f0) * u
    phase = 2.0 * np.pi * np.cumsum(freq) / SR
    return np.sin(phase)


def fm(t, fc, fm_freq, idx, decay=0.2):
    mod = idx * np.exp(-t / max(1e-4, decay * 0.6)) * np.sin(2.0 * np.pi * fm_freq * t)
    return np.sin(2.0 * np.pi * fc * t + mod)


def fft_bandpass(sig, f_lo, f_hi):
    spec = np.fft.rfft(sig)
    freqs = np.fft.rfftfreq(len(sig), 1.0 / SR)
    lo_mask = np.clip((freqs - f_lo * 0.7) / max(1.0, f_lo * 0.3), 0.0, 1.0) if f_lo > 0 else 1.0
    hi_mask = np.clip((f_hi * 1.3 - freqs) / max(1.0, f_hi * 0.3), 0.0, 1.0) if f_hi < SR * 0.49 else 1.0
    return np.fft.irfft(spec * lo_mask * hi_mask, n=len(sig))


def noise(n, lo=80.0, hi=12000.0):
    raw = RNG.standard_normal(n)
    return fft_bandpass(raw, lo, hi)


def normalize(sig, peak=0.88):
    sig = np.tanh(sig * 1.15)
    m = np.max(np.abs(sig))
    if m > 1e-6:
        sig = sig * (peak / m)
    return np.clip(sig, -1.0, 1.0)


def encode_ogg(sig, out_path):
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    pcm = (normalize(sig) * 32767.0).astype(np.int16)
    buf = io.BytesIO()
    with wave.open(buf, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())
    proc = subprocess.run(
        [FFMPEG, "-y", "-f", "wav", "-i", "pipe:0", "-c:a", "libvorbis", "-q:a", "4", out_path],
        input=buf.getvalue(),
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
    )
    if proc.returncode != 0:
        raise RuntimeError(f"ffmpeg failed for {out_path}: {proc.stderr.decode(errors='ignore')}")


# --------------------------------------------------------------------------- sound definitions
def s_parry_clang():
    t = t_arr(0.42)
    ring = fm(t, 1280, 1910, 4.5, 0.16) * 0.65 + fm(t, 2440, 3620, 3.0, 0.11) * 0.45
    click = noise(len(t), 1800, 9000) * env_exp(t, 0.001, 0.018) * 0.8
    body = sweep(t, 220, 75, 0.5) * env_exp(t, 0.002, 0.07) * 0.5
    return ring * env_exp(t, 0.002, 0.16) + click + body


def s_parry_perfect():
    t = t_arr(0.65)
    ring = (
        fm(t, 1480, 2220, 5.0, 0.25) * 0.55
        + np.sin(2 * np.pi * 2220 * t) * env_exp(t, 0.002, 0.28) * 0.4
        + np.sin(2 * np.pi * 2960 * t) * env_exp(t, 0.004, 0.34) * 0.35
    )
    sub = sweep(t, 160, 48, 0.4) * env_exp(t, 0.003, 0.14) * 0.75
    spark = noise(len(t), 3000, 12000) * env_exp(t, 0.001, 0.035) * 0.6
    return ring * env_exp(t, 0.002, 0.26) + sub + spark


def s_guard_block():
    t = t_arr(0.24)
    thud = sweep(t, 260, 70, 0.5) * env_exp(t, 0.002, 0.06) * 0.9
    clank = fm(t, 640, 990, 2.5, 0.06) * env_exp(t, 0.002, 0.055) * 0.55
    return thud + clank


def s_posture_break():
    t = t_arr(0.75)
    shatter = noise(len(t), 900, 10000) * env_exp(t, 0.002, 0.18) * 0.85
    glass = sum(
        np.sin(2 * np.pi * f * np.maximum(0.0, t - i * 0.015)) * env_exp(np.maximum(0.0, t - i * 0.015), 0.002, 0.12)
        for i, f in enumerate([1650, 2180, 2890, 1320, 3410])
    ) * 0.28
    boom = sweep(t, 140, 36, 0.5) * env_exp(t, 0.005, 0.35) * 0.95
    return shatter + glass + boom


def s_glint_amber():
    t = t_arr(0.28)
    s1 = np.sin(2 * np.pi * 1980 * t) * env_exp(t, 0.004, 0.12)
    s2 = np.sin(2 * np.pi * 2970 * t) * env_exp(t, 0.006, 0.10) * 0.6
    shing = noise(len(t), 4000, 11000) * env_exp(t, 0.002, 0.04) * 0.35
    return s1 + s2 + shing


def s_glint_red():
    t = t_arr(0.36)
    horn = (sweep(t, 440, 280, 0.7) + 0.6 * sweep(t, 660, 410, 0.7)) * env_exp(t, 0.006, 0.16)
    edge = fm(t, 880, 1310, 3.8, 0.12) * env_exp(t, 0.004, 0.14) * 0.5
    return horn * 0.65 + edge


def s_dodge_whoosh():
    t = t_arr(0.22)
    air = noise(len(t), 350, 2600) * env_trap(t, 0.02, 0.05, 0.12)
    low = sweep(t, 280, 90, 0.6) * env_exp(t, 0.01, 0.08) * 0.35
    return air * 0.85 + low


def s_execute_leap():
    t = t_arr(0.36)
    air = noise(len(t), 500, 4500) * env_trap(t, 0.04, 0.1, 0.18)
    rise = sweep(t, 220, 740, 1.3) * env_trap(t, 0.02, 0.12, 0.15) * 0.45
    return air * 0.8 + rise


def s_execute_impact():
    t = t_arr(0.62)
    boom = sweep(t, 180, 34, 0.45) * env_exp(t, 0.002, 0.28)
    crunch = noise(len(t), 220, 5200) * env_exp(t, 0.002, 0.14) * 0.85
    steel = fm(t, 920, 1430, 4.0, 0.18) * env_exp(t, 0.002, 0.16) * 0.45
    return boom + crunch + steel


def s_slash_light():
    t = t_arr(0.18)
    air = noise(len(t), 1200, 7500) * env_exp(t, 0.006, 0.065)
    whip = sweep(t, 900, 260, 0.6) * env_exp(t, 0.003, 0.045) * 0.4
    return air * 0.9 + whip


def s_slash_heavy():
    t = t_arr(0.34)
    air = noise(len(t), 280, 3200) * env_trap(t, 0.018, 0.06, 0.18)
    sub = sweep(t, 260, 58, 0.5) * env_exp(t, 0.008, 0.16) * 0.75
    return air * 0.9 + sub


def s_slash_iai():
    t = t_arr(0.32)
    sheath = fm(t, 2800, 4100, 3.2, 0.07) * env_exp(t, 0.001, 0.075) * 0.75
    slice_air = noise(len(t), 2200, 12000) * env_exp(t, 0.004, 0.08) * 0.8
    snap = sweep(t, 1200, 190, 0.4) * env_exp(t, 0.002, 0.06) * 0.5
    return sheath + slice_air + snap


def s_thrust_pierce():
    t = t_arr(0.22)
    zip_air = noise(len(t), 1600, 9500) * env_exp(t, 0.003, 0.07)
    needle = sweep(t, 1400, 340, 0.4) * env_exp(t, 0.002, 0.065) * 0.65
    return zip_air * 0.8 + needle


def s_blunt_slam():
    t = t_arr(0.45)
    thud = sweep(t, 155, 34, 0.45) * env_exp(t, 0.002, 0.22)
    gravel = noise(len(t), 120, 2600) * env_exp(t, 0.002, 0.16) * 0.85
    return thud + gravel


def s_whip_crack():
    t = t_arr(0.24)
    whoosh = noise(len(t), 600, 3200) * env_trap(t, 0.01, 0.03, 0.08) * 0.45
    t_snap = np.maximum(0.0, t - 0.06)
    crack = (noise(len(t), 2200, 13000) + sweep(t, 1800, 400, 0.5) * 0.5) * env_exp(t_snap, 0.001, 0.025) * (t >= 0.06)
    return whoosh + crack * 1.1


def s_bow_release():
    t = t_arr(0.24)
    twang = (np.sin(2 * np.pi * 185 * t) + 0.5 * np.sin(2 * np.pi * 370 * t)) * env_exp(t, 0.002, 0.085) * 0.7
    arrow = noise(len(t), 2200, 9000) * env_exp(t, 0.005, 0.06) * 0.65
    return twang + arrow


def s_gun_pistol():
    t = t_arr(0.28)
    crack = noise(len(t), 400, 11000) * env_exp(t, 0.001, 0.055)
    punch = sweep(t, 280, 52, 0.35) * env_exp(t, 0.001, 0.08)
    tail = noise(len(t), 180, 1800) * env_exp(t, 0.01, 0.14) * 0.35
    return crack + punch * 0.9 + tail


def s_gun_heavy():
    t = t_arr(0.55)
    blast = noise(len(t), 140, 8000) * env_exp(t, 0.002, 0.16)
    boom = sweep(t, 160, 28, 0.4) * env_exp(t, 0.002, 0.28) * 1.1
    echo = noise(len(t), 100, 1200) * env_exp(t, 0.04, 0.26) * 0.45
    return blast + boom + echo


def s_skill_charge():
    t = t_arr(0.45)
    hum = sweep(t, 180, 420, 1.2) * env_trap(t, 0.04, 0.2, 0.18) * 0.65
    shimmer = np.sin(2 * np.pi * 840 * t) * env_trap(t, 0.05, 0.15, 0.2) * 0.25
    return hum + shimmer


def s_skill_tier():
    t = t_arr(0.30)
    tone = (np.sin(2 * np.pi * 784 * t) + 0.55 * np.sin(2 * np.pi * 1175 * t) + 0.3 * np.sin(2 * np.pi * 1568 * t))
    return tone * env_exp(t, 0.003, 0.13)


def s_skill_art():
    t = t_arr(0.40)
    coil = sweep(t, 240, 820, 1.35) * env_trap(t, 0.02, 0.18, 0.12) * 0.6
    steel = fm(t, 1120, 1680, 3.0, 0.16) * env_trap(t, 0.02, 0.14, 0.14) * 0.35
    air = noise(len(t), 500, 4800) * env_trap(t, 0.04, 0.15, 0.15) * 0.65
    return coil + steel + air


def s_magic_fire():
    t = t_arr(0.48)
    roar = noise(len(t), 160, 3200) * env_exp(t, 0.02, 0.20)
    whoosh = sweep(t, 260, 70, 0.6) * env_exp(t, 0.01, 0.18) * 0.75
    return roar * 0.9 + whoosh


def s_magic_ice():
    t = t_arr(0.46)
    chime = (
        np.sin(2 * np.pi * 1760 * t) * 0.4
        + np.sin(2 * np.pi * 2640 * t) * 0.35
        + fm(t, 3520, 5200, 2.0, 0.14) * 0.3
    ) * env_exp(t, 0.003, 0.18)
    crisp = noise(len(t), 3500, 13000) * env_exp(t, 0.002, 0.09) * 0.55
    return chime + crisp


def s_magic_lightning():
    t = t_arr(0.44)
    snap = noise(len(t), 1400, 13000) * env_exp(t, 0.001, 0.06)
    zap = sweep(t, 1800, 120, 0.35) * env_exp(t, 0.001, 0.12) * 0.7
    rumble = noise(len(t), 60, 500) * env_exp(t, 0.02, 0.22) * 0.7
    return snap + zap + rumble


def s_magic_wind():
    t = t_arr(0.42)
    gust = noise(len(t), 380, 4200) * env_trap(t, 0.03, 0.12, 0.22)
    whistle = sweep(t, 640, 1180, 0.8) * env_trap(t, 0.04, 0.08, 0.2) * 0.25
    return gust + whistle


def s_magic_earth():
    t = t_arr(0.52)
    quake = sweep(t, 110, 28, 0.5) * env_exp(t, 0.005, 0.30)
    rocks = noise(len(t), 80, 1600) * env_exp(t, 0.004, 0.22) * 0.9
    return quake + rocks


def s_magic_shadow():
    t = t_arr(0.54)
    void = (sweep(t, 190, 55, 0.8) + 0.5 * sweep(t, 285, 82, 0.8)) * env_exp(t, 0.02, 0.28)
    whisper = noise(len(t), 700, 3800) * env_trap(t, 0.04, 0.12, 0.28) * 0.5
    return void + whisper


def s_magic_light():
    t = t_arr(0.50)
    chord = (
        np.sin(2 * np.pi * 880 * t) * 0.4
        + np.sin(2 * np.pi * 1320 * t) * 0.35
        + np.sin(2 * np.pi * 1760 * t) * 0.3
        + np.sin(2 * np.pi * 2640 * t) * 0.2
    ) * env_exp(t, 0.015, 0.24)
    return chord


def s_magic_poison():
    t = t_arr(0.45)
    hiss = noise(len(t), 1200, 7000) * env_exp(t, 0.015, 0.18) * 0.65
    bubble = np.sin(2 * np.pi * (320 + 180 * np.sin(2 * np.pi * 18 * t)) * t) * env_exp(t, 0.01, 0.2) * 0.5
    return hiss + bubble


def s_magic_reaction():
    t = t_arr(0.55)
    pulse = sweep(t, 320, 960, 0.7) * env_exp(t, 0.005, 0.22) * 0.6
    bell = fm(t, 1320, 1980, 3.0, 0.22) * env_exp(t, 0.003, 0.25) * 0.55
    boom = sweep(t, 150, 42, 0.45) * env_exp(t, 0.003, 0.20) * 0.65
    return pulse + bell + boom


def s_domain_open():
    t = t_arr(1.25)
    sub = sweep(t, 140, 30, 0.4) * env_exp(t, 0.01, 0.65)
    swell = (np.sin(2 * np.pi * 220 * t) + 0.5 * np.sin(2 * np.pi * 330 * t)) * env_trap(t, 0.05, 0.3, 0.7) * 0.5
    shimmer = fm(t, 1080, 1620, 2.5, 0.55) * env_exp(t, 0.02, 0.6) * 0.35
    rush = noise(len(t), 200, 4200) * env_trap(t, 0.02, 0.15, 0.6) * 0.45
    return sub + swell + shimmer + rush


def s_domain_clash():
    t = t_arr(0.70)
    crackle = noise(len(t), 900, 9000) * env_trap(t, 0.02, 0.25, 0.35) * 0.7
    tension = fm(t, 440, 655, 5.0, 0.35) * env_trap(t, 0.02, 0.25, 0.3) * 0.65
    return crackle + tension


def s_domain_break():
    t = t_arr(0.95)
    shatter = noise(len(t), 700, 12000) * env_exp(t, 0.002, 0.32) * 0.95
    shards = sum(
        np.sin(2 * np.pi * f * np.maximum(0.0, t - i * 0.02)) * env_exp(np.maximum(0.0, t - i * 0.02), 0.002, 0.16)
        for i, f in enumerate([1920, 2540, 3180, 1480, 3890, 2240])
    ) * 0.25
    drop = sweep(t, 180, 26, 0.4) * env_exp(t, 0.004, 0.55) * 1.0
    return shatter + shards + drop


def s_ult_activate():
    t = t_arr(0.80)
    sub = sweep(t, 160, 32, 0.35) * env_exp(t, 0.003, 0.45)
    ring = (
        fm(t, 1180, 1770, 4.5, 0.38) * 0.5
        + np.sin(2 * np.pi * 1760 * t) * env_exp(t, 0.01, 0.42) * 0.35
    )
    flash = noise(len(t), 1800, 11000) * env_exp(t, 0.004, 0.16) * 0.55
    return sub + ring + flash


def s_ult_riser():
    t = t_arr(1.05)
    rise = sweep(t, 180, 1120, 1.8) * env_trap(t, 0.05, 0.75, 0.15) * 0.65
    harm = sweep(t, 270, 1680, 1.8) * env_trap(t, 0.05, 0.75, 0.15) * 0.45
    air = noise(len(t), 400, 6000) * np.clip(t / 1.0, 0.0, 1.0) * env_trap(t, 0.1, 0.7, 0.15) * 0.55
    return rise + harm + air


def s_ult_slash_flurry():
    t = t_arr(0.68)
    out = np.zeros_like(t)
    for idx, off in enumerate([0.0, 0.11, 0.21, 0.31, 0.41, 0.50]):
        dt = np.maximum(0.0, t - off)
        mask = t >= off
        f = 1500 + (idx % 3) * 420
        cut = (fm(dt, f, f * 1.48, 3.0, 0.06) * 0.5 + noise(len(t), 2200, 11000) * 0.7) * env_exp(dt, 0.001, 0.055)
        out += cut * mask * 0.55
    return out


def s_ult_finisher():
    t = t_arr(1.15)
    boom = sweep(t, 190, 26, 0.35) * env_exp(t, 0.002, 0.65) * 1.15
    crunch = noise(len(t), 200, 9000) * env_exp(t, 0.002, 0.25) * 0.85
    bell = fm(t, 880, 1320, 3.2, 0.55) * env_exp(t, 0.004, 0.55) * 0.45
    tail = noise(len(t), 80, 900) * env_exp(t, 0.04, 0.55) * 0.45
    return boom + crunch + bell + tail


def s_boss_phase():
    t = t_arr(1.10)
    horn = (sweep(t, 110, 82, 0.7) + 0.6 * sweep(t, 165, 123, 0.7)) * env_trap(t, 0.05, 0.4, 0.55) * 0.8
    sub = sweep(t, 90, 28, 0.5) * env_exp(t, 0.01, 0.65) * 0.9
    crackle = noise(len(t), 600, 5000) * env_exp(t, 0.02, 0.35) * 0.45
    return horn + sub + crackle


def s_boss_death():
    t = t_arr(1.35)
    implode = sweep(t, 420, 60, 1.5) * env_trap(t, 0.02, 0.25, 0.15) * 0.55
    dt = np.maximum(0.0, t - 0.28)
    burst = (sweep(dt, 180, 24, 0.35) * env_exp(dt, 0.003, 0.75) + noise(len(t), 150, 8000) * env_exp(dt, 0.003, 0.4) * 0.8) * (t >= 0.28)
    chord = (np.sin(2 * np.pi * 440 * dt) + 0.5 * np.sin(2 * np.pi * 660 * dt)) * env_exp(dt, 0.02, 0.7) * 0.35 * (t >= 0.28)
    return implode + burst + chord


def s_gate_open():
    t = t_arr(1.05)
    hum = (np.sin(2 * np.pi * 110 * t) + 0.5 * np.sin(2 * np.pi * 165 * t)) * env_trap(t, 0.06, 0.3, 0.6) * 0.65
    chime = fm(t, 740, 1110, 2.5, 0.45) * env_exp(t, 0.02, 0.55) * 0.5
    whoosh = noise(len(t), 250, 3200) * env_trap(t, 0.05, 0.2, 0.55) * 0.45
    return hum + chime + whoosh


def s_gate_break():
    t = t_arr(1.00)
    alarm = (sweep(t, 520, 260, 0.6) + 0.5 * sweep(t, 780, 390, 0.6)) * env_exp(t, 0.01, 0.45) * 0.6
    shatter = noise(len(t), 500, 10000) * env_exp(t, 0.003, 0.35) * 0.85
    sub = sweep(t, 130, 32, 0.45) * env_exp(t, 0.005, 0.5) * 0.85
    return alarm + shatter + sub


def s_level_up():
    t = t_arr(0.65)
    notes = [(0.0, 587.33), (0.09, 783.99), (0.18, 1174.66)]
    out = np.zeros_like(t)
    for off, f in notes:
        dt = np.maximum(0.0, t - off)
        mask = t >= off
        out += (np.sin(2 * np.pi * f * dt) + 0.35 * np.sin(2 * np.pi * f * 2 * dt)) * env_exp(dt, 0.003, 0.22) * mask * 0.5
    return out


# --------------------------------------------------------------------------- v0.25.0 world, dungeon & boss SFX
def s_gate_door_open():
    t = t_arr(1.35)
    grind = noise(len(t), 70, 520) * env_trap(t, 0.08, 0.9, 0.35) * 0.55
    rumble = sweep(t, 58, 92, 0.7) * env_trap(t, 0.05, 0.85, 0.4) * 0.50
    chime = (
        np.sin(2 * np.pi * 440.0 * t) * 0.30
        + np.sin(2 * np.pi * 659.25 * t) * 0.22
        + np.sin(2 * np.pi * 880.0 * t) * 0.16
    ) * env_exp(np.maximum(0.0, t - 0.18), 0.04, 0.55) * (t >= 0.18)
    return grind + rumble + chime


def s_gate_door_close():
    t = t_arr(0.85)
    scrape = noise(len(t), 90, 900) * env_exp(t, 0.01, 0.16) * 0.55
    dt = np.maximum(0.0, t - 0.16)
    mask = t >= 0.16
    slam = sweep(dt, 145, 34, 0.45) * env_exp(dt, 0.004, 0.26) * mask * 1.15
    latch = fm(dt, 310, 480, 3.2, 0.12) * env_exp(dt, 0.003, 0.16) * mask * 0.65
    return scrape + slam + latch


def s_boss_awaken():
    t = t_arr(1.80)
    sub = sweep(t, 44, 118, 0.8) * env_trap(t, 0.12, 0.95, 0.65) * 0.85
    roar = (
        fm(t, 110, 165, 5.5, 0.9) * 0.55
        + fm(t, 220, 331, 4.0, 0.75) * 0.40
    ) * env_trap(t, 0.08, 0.85, 0.8)
    crack = noise(len(t), 400, 4200) * env_exp(np.maximum(0.0, t - 0.25), 0.02, 0.38) * (t >= 0.25) * 0.7
    choir = (
        np.sin(2 * np.pi * 329.63 * t)
        + 0.7 * np.sin(2 * np.pi * 493.88 * t)
        + 0.5 * np.sin(2 * np.pi * 659.25 * t)
    ) * env_trap(np.maximum(0.0, t - 0.3), 0.2, 0.6, 0.65) * (t >= 0.3) * 0.28
    return sub + roar + crack + choir


def s_rift_storm_start():
    t = t_arr(1.90)
    crack = noise(len(t), 700, 10000) * env_exp(t, 0.004, 0.18) * 0.9
    thunder = noise(len(t), 40, 380) * env_exp(t, 0.05, 0.95) * 0.85
    void_hum = (
        sweep(t, 92, 62, 0.6) * 0.6
        + fm(t, 185, 278, 3.8, 1.1) * 0.35
    ) * env_trap(t, 0.15, 0.9, 0.75)
    return crack + thunder + void_hum


def s_rift_spire_break():
    t = t_arr(1.05)
    glass = (
        fm(t, 2400, 3780, 6.0, 0.18) * 0.55
        + fm(t, 1620, 2510, 4.5, 0.22) * 0.45
        + noise(len(t), 2200, 12000) * env_exp(t, 0.002, 0.12) * 0.75
    ) * env_exp(t, 0.002, 0.28)
    implode = sweep(t, 380, 42, 0.42) * env_exp(t, 0.02, 0.45) * 0.95
    return glass + implode


def s_merchant_bell():
    t = t_arr(1.25)
    notes = [(0.00, 659.25), (0.11, 783.99), (0.22, 987.77), (0.34, 1318.51)]
    out = np.zeros_like(t)
    for off, f in notes:
        dt = np.maximum(0.0, t - off)
        mask = t >= off
        bell = (
            np.sin(2 * np.pi * f * dt) * 0.60
            + np.sin(2 * np.pi * f * 2.0 * dt) * 0.25
            + np.sin(2 * np.pi * f * 3.01 * dt) * 0.12
        )
        out += bell * env_exp(dt, 0.003, 0.42) * mask * 0.48
    return out


def s_meteor_impact():
    t = t_arr(1.85)
    whistle = sweep(t, 1450, 210, 0.55) * env_exp(t, 0.02, 0.36) * 0.45
    dt = np.maximum(0.0, t - 0.32)
    mask = t >= 0.32
    boom = sweep(dt, 140, 26, 0.38) * env_exp(dt, 0.005, 0.78) * mask * 1.25
    debris = noise(len(t), 80, 3200) * env_exp(dt, 0.006, 0.62) * mask * 0.85
    return whistle + boom + debris


def s_eclipse_horn():
    t = t_arr(2.30)
    env = env_trap(t, 0.25, 1.25, 0.75)
    f0 = 73.42  # deep D2 warhorn
    brass = (
        np.sin(2 * np.pi * f0 * t) * 0.75
        + np.sin(2 * np.pi * f0 * 2.0 * t) * 0.48
        + np.sin(2 * np.pi * f0 * 3.0 * t) * 0.26
        + np.sin(2 * np.pi * f0 * 1.498 * t) * 0.22  # eerie fifth drone
    ) * (1.0 + 0.06 * np.sin(2 * np.pi * 4.5 * t))
    air = noise(len(t), 120, 750) * 0.14
    return (brass + air) * env


def s_obelisk_chime():
    t = t_arr(1.20)
    notes = [(0.00, 440.0), (0.14, 554.37), (0.28, 659.25), (0.42, 880.0)]
    out = np.zeros_like(t)
    for off, f in notes:
        dt = np.maximum(0.0, t - off)
        mask = t >= off
        out += fm(dt, f, f * 1.5, 1.8, 0.35) * env_exp(dt, 0.006, 0.38) * mask * 0.42
    sub = sweep(t, 120, 88, 0.6) * env_exp(t, 0.02, 0.55) * 0.35
    return out + sub


def s_wayshrine_bless():
    t = t_arr(1.65)
    chord = [261.63, 329.63, 392.00, 523.25, 659.25, 783.99]
    out = np.zeros_like(t)
    for idx, f in enumerate(chord):
        off = idx * 0.06
        dt = np.maximum(0.0, t - off)
        mask = t >= off
        shimmer = np.sin(2 * np.pi * f * dt) + 0.25 * np.sin(2 * np.pi * (f * 2.0) * dt)
        out += shimmer * env_exp(dt, 0.03, 0.72) * mask * (0.24 if idx < 4 else 0.16)
    return out


def s_ambient_crypt():
    t = t_arr(3.00)
    env = env_trap(t, 0.7, 1.4, 0.85)
    wind = noise(len(t), 90, 480) * 0.35
    tone = (np.sin(2 * np.pi * 98.0 * t) * 0.30 + np.sin(2 * np.pi * 146.83 * t) * 0.16) * (0.7 + 0.3 * np.sin(2 * np.pi * 0.4 * t))
    return (wind + tone) * env * 0.55


def s_ambient_inferno():
    t = t_arr(3.00)
    env = env_trap(t, 0.6, 1.6, 0.75)
    rumble = noise(len(t), 35, 220) * 0.70
    crackle = noise(len(t), 1800, 7500) * (np.sin(2 * np.pi * 6.5 * t) > 0.85) * 0.18
    return (rumble + crackle) * env * 0.55


def s_ambient_frost():
    t = t_arr(3.00)
    env = env_trap(t, 0.6, 1.5, 0.85)
    breeze = noise(len(t), 600, 2400) * 0.22
    crystal = (
        np.sin(2 * np.pi * 1046.5 * t) * env_exp(np.maximum(0.0, t - 0.5), 0.05, 0.8) * (t >= 0.5) * 0.22
        + np.sin(2 * np.pi * 1567.98 * t) * env_exp(np.maximum(0.0, t - 1.3), 0.05, 0.9) * (t >= 1.3) * 0.18
    )
    return (breeze + crystal) * env * 0.55


def s_ambient_void():
    t = t_arr(3.20)
    env = env_trap(t, 0.8, 1.5, 0.85)
    drone = (
        np.sin(2 * np.pi * 82.41 * t) * 0.35
        + fm(t, 246.94, 123.47, 1.4, 2.5) * 0.22
        + np.sin(2 * np.pi * 369.99 * t) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.6 * t)) * 0.15
    )
    return drone * env * 0.55


SPECS = [
    # (sound_id, relative_ogg_path, generator, subtitle)
    ("parry_clang", "combat/parry_clang", s_parry_clang, "Weapon parried"),
    ("parry_perfect", "combat/parry_perfect", s_parry_perfect, "Perfect parry!"),
    ("guard_block", "combat/guard_block", s_guard_block, "Attack guarded"),
    ("posture_break", "combat/posture_break", s_posture_break, "Posture broken"),
    ("glint_amber", "combat/glint_amber", s_glint_amber, "Enemy winds up attack"),
    ("glint_red", "combat/glint_red", s_glint_red, "Unparryable attack warning"),
    ("dodge_whoosh", "combat/dodge_whoosh", s_dodge_whoosh, "Dodge roll"),
    ("execute_leap", "combat/execute_leap", s_execute_leap, "Execution leap"),
    ("execute_impact", "combat/execute_impact", s_execute_impact, "Execution strike"),

    ("slash_light", "weapon/slash_light", s_slash_light, "Light weapon slash"),
    ("slash_heavy", "weapon/slash_heavy", s_slash_heavy, "Heavy weapon cleave"),
    ("slash_iai", "weapon/slash_iai", s_slash_iai, "Iaido draw slash"),
    ("thrust_pierce", "weapon/thrust_pierce", s_thrust_pierce, "Piercing thrust"),
    ("blunt_slam", "weapon/blunt_slam", s_blunt_slam, "Crushing impact"),
    ("whip_crack", "weapon/whip_crack", s_whip_crack, "Chain whip crack"),
    ("bow_release", "weapon/bow_release", s_bow_release, "Bow loosed"),
    ("gun_pistol", "weapon/gun_pistol", s_gun_pistol, "Firearm shot"),
    ("gun_heavy", "weapon/gun_heavy", s_gun_heavy, "Heavy cannon blast"),
    ("skill_charge", "weapon/skill_charge", s_skill_charge, "Charging weapon skill"),
    ("skill_tier", "weapon/skill_tier", s_skill_tier, "Skill charge tier up"),
    ("skill_art", "weapon/skill_art", s_skill_art, "Weapon Art wind-up"),

    ("magic_fire", "magic/magic_fire", s_magic_fire, "Fire spell"),
    ("magic_ice", "magic/magic_ice", s_magic_ice, "Ice spell"),
    ("magic_lightning", "magic/magic_lightning", s_magic_lightning, "Lightning spell"),
    ("magic_wind", "magic/magic_wind", s_magic_wind, "Wind spell"),
    ("magic_earth", "magic/magic_earth", s_magic_earth, "Earth spell"),
    ("magic_shadow", "magic/magic_shadow", s_magic_shadow, "Shadow spell"),
    ("magic_light", "magic/magic_light", s_magic_light, "Light spell"),
    ("magic_poison", "magic/magic_poison", s_magic_poison, "Poison spell"),
    ("magic_reaction", "magic/magic_reaction", s_magic_reaction, "Elemental reaction"),

    ("domain_open", "domain/domain_open", s_domain_open, "Domain Expansion"),
    ("domain_clash", "domain/domain_clash", s_domain_clash, "Domain clash"),
    ("domain_break", "domain/domain_break", s_domain_break, "Domain shattered"),
    ("ult_activate", "domain/ult_activate", s_ult_activate, "Weapon Ultimate unleashed"),
    ("ult_riser", "domain/ult_riser", s_ult_riser, "Ultimate energy surges"),
    ("ult_slash_flurry", "domain/ult_slash_flurry", s_ult_slash_flurry, "Dimensional flurry"),
    ("ult_finisher", "domain/ult_finisher", s_ult_finisher, "Ultimate finisher"),

    ("boss_phase", "world/boss_phase", s_boss_phase, "Boss phase shifts"),
    ("boss_death", "world/boss_death", s_boss_death, "Boss defeated"),
    ("gate_open", "world/gate_open", s_gate_open, "Gate rift opens"),
    ("gate_break", "world/gate_break", s_gate_break, "Gate breaks open"),
    ("level_up", "world/level_up", s_level_up, "Weapon leveled up"),
    ("gate_door_open", "world/gate_door_open", s_gate_door_open, "Dungeon gate unseals"),
    ("gate_door_close", "world/gate_door_close", s_gate_door_close, "Dungeon gate seals shut"),
    ("boss_awaken", "world/boss_awaken", s_boss_awaken, "Boss awakens Phase II"),
    ("rift_storm_start", "world/rift_storm_start", s_rift_storm_start, "Rift Storm erupts"),
    ("rift_spire_break", "world/rift_spire_break", s_rift_spire_break, "Rift Spire shatters"),
    ("merchant_bell", "world/merchant_bell", s_merchant_bell, "Arcane Merchant arrives"),
    ("meteor_impact", "world/meteor_impact", s_meteor_impact, "Astral Meteor strikes"),
    ("eclipse_horn", "world/eclipse_horn", s_eclipse_horn, "Abyssal Eclipse begins"),
    ("obelisk_chime", "world/obelisk_chime", s_obelisk_chime, "Arcane Obelisk awakens"),
    ("wayshrine_bless", "world/wayshrine_bless", s_wayshrine_bless, "Ancient Wayshrine blesses"),
    ("ambient_crypt", "ambient/ambient_crypt", s_ambient_crypt, "Dungeon crypt echoes"),
    ("ambient_inferno", "ambient/ambient_inferno", s_ambient_inferno, "Volcanic magma rumbles"),
    ("ambient_frost", "ambient/ambient_frost", s_ambient_frost, "Glacial winds chime"),
    ("ambient_void", "ambient/ambient_void", s_ambient_void, "Astral void hums"),
]


# Sounds now built from layers by tools/sfx_build.py and installed by tools/install_sounds.py (every recipe
# in tools/sfx_recipes.json). main() leaves their files and sounds.json entries alone, and keeps every other
# entry it does not generate (music, new events).
def layered_names():
    path = os.path.join(ROOT, "tools", "sfx_recipes.json")
    if not os.path.exists(path):
        return set()
    with open(path, encoding="utf-8") as f:
        return set(json.load(f))


def main():
    layered = layered_names()
    manifest = {}
    if os.path.exists(SOUNDS_JSON):
        with open(SOUNDS_JSON, encoding="utf-8") as f:
            manifest = json.load(f)
    for sid, rel, fn, sub in SPECS:
        if sid in layered:
            continue
        out_path = os.path.join(SOUNDS_DIR, rel.replace("/", os.sep) + ".ogg")
        encode_ogg(fn(), out_path)
        manifest[sid] = {
            "category": "player",
            "subtitle": sub,
            "sounds": [f"undyingarcana:{rel}"],
        }
    os.makedirs(RES_DIR, exist_ok=True)
    with open(SOUNDS_JSON, "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=2)
    print(f"Generated {len([1 for sid, *_ in SPECS if sid not in layered])} sounds (skipped {len(layered)} layered) and wrote {SOUNDS_JSON}")


if __name__ == "__main__":
    main()
