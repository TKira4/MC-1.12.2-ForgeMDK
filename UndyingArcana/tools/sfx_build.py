"""Builds layered sound effects from recipes (see SO_TAY_SFX.md, sections 2 and 7).

    python tools/sfx_build.py slash_heavy [--recipes tools/sfx_recipes.json] [--out audio_raw/build] [--variants N]

A recipe lists layers (whoosh, transient, body, sub, tail...). Each layer has one or more sources:
  {"synth": "tick" | "sub" | "whoosh" | "ring", ...params}   made here in numpy
  {"ai": "lay_hit", "exclude": ["s123"]}                     every take in audio_raw/lay_hit/*.wav ("take": n = only the nth), minus
                                                             files whose name contains an "exclude" part
Every variant takes a different source per layer (round robin over a shuffled list) plus random pitch,
gain and timing jitter inside the recipe's ranges, so no two variants share the same transient, body and
tail. Times are in ms relative to the impact point; a negative "at" starts the layer before the impact
(a whoosh leading in). The file starts at the earliest layer, so there is no silence before the sound.

Per layer: "at", "gain" (dB), "onset" (0-1, see ai_cut), "hp"/"lp" (Hz, 2nd-order slopes), "pitch" [lo, hi], "len" (ms, cut from the
source), "attack"/"decay" (ms, envelope applied after the cut), "jitter_ms". For voices (section 3.4) also "glide"
[start, end] (the pitch slides over the layer), "reverse" (played backwards, drawing in), "ring" {"hz": [lo, hi],
"mix": 0-1} (ring modulation: no throat makes that) and "trem" {"hz": [lo, hi], "mix": 0-1} (a rattle).
"verb" on the recipe {"ms", "gain" (dB), "lp", "pre" (ms)} puts the whole sound in a big room.
Mix: sum -> soft saturation ("drive", dB) -> level to "loud_db" (RMS of the loudest 50 ms) -> peak
limited to "peak_db" -> "fade_out" ms fade (default 20). Writes <out>/<name>/<name>_<n>.ogg and .wav (for audio_score.py),
and <name>_build.json with every choice made, so any variant can be rebuilt.
"""
import argparse
import glob
import json
import os
import wave

import numpy as np

import audio_post as ap

SR = ap.SR
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


# ---------- synth sources ----------

def _t(sec):
    return np.arange(int(sec * SR)) / SR


def synth_tick(rng, freq=4500.0, ms=14.0):
    """Very short bright click: high-passed noise burst plus a metallic FM blip."""
    t = _t(ms / 1000.0 * 3)
    env = np.exp(-t / (ms / 1000.0 / 3))
    nz = rng.standard_normal(len(t))
    nz = filt(nz, hp=freq * 0.6, lp=16000)
    blip = np.sin(2 * np.pi * freq * t + 3.0 * np.exp(-t * 300) * np.sin(2 * np.pi * freq * 1.41 * t))
    return (nz * 0.8 + blip * 0.5) * env


def synth_sub(rng, f0=110.0, f1=48.0, ms=200.0):
    """Short pitch-dropping sine thump for weight; ends tight so fast hits do not blur."""
    t = _t(ms / 1000.0)
    f = f1 + (f0 - f1) * np.exp(-t / 0.035)
    ph = 2 * np.pi * np.cumsum(f) / SR
    env = np.minimum(1.0, t / 0.002) * np.exp(-t / (ms / 1000.0 / 3.5))
    return np.sin(ph) * env


def synth_whoosh(rng, lo=350.0, hi=3200.0, ms=160.0):
    """Air swish: noise through a resonant band-pass whose centre sweeps up as the blade speeds up."""
    n = int(ms / 1000.0 * SR)
    x = rng.standard_normal(n)
    u = np.linspace(0, 1, n)
    fc = lo * (hi / lo) ** (u ** 1.6)
    q = 2.2
    y = np.zeros(n)
    low = band = 0.0
    for i in range(n):  # Chamberlin state-variable filter
        f = 2 * np.sin(np.pi * fc[i] / SR)
        low += f * band
        high = x[i] - low - band / q
        band += f * high
        y[i] = band
    env = u ** 2.2  # swells into the impact
    return y * env


def synth_ring(rng, f0=2400.0, ms=420.0):
    """Steel blade ring: a few inharmonic partials with their own decays."""
    t = _t(ms / 1000.0)
    out = np.zeros(len(t))
    for ratio, amp, dec in ((1.0, 1.0, 1.0), (2.76, 0.55, 0.6), (5.40, 0.35, 0.4), (8.93, 0.2, 0.25)):
        f = f0 * ratio * (1 + rng.uniform(-0.01, 0.01))
        if f > 17000:
            continue
        out += amp * np.sin(2 * np.pi * f * t + rng.uniform(0, 6.28)) * np.exp(-t / (ms / 1000.0 * dec / 3))
    return out * np.minimum(1.0, t / 0.001)


def synth_growl(rng, f0=42.0, ms=900.0, rough=0.35):
    """A chest under a voice: uneven glottal pulses, far lower than any recorded animal."""
    n = int(ms / 1000.0 * SR)
    f = f0 * (1.0 + rough * 0.4 * np.interp(np.arange(n), np.linspace(0, n, 24), rng.uniform(-1, 1, 24)))
    ph = np.cumsum(f) / SR
    amp = np.interp(np.arange(n), np.linspace(0, n, 60), rng.uniform(1 - rough, 1, 60))
    y = (np.exp(-6.0 * (ph % 1.0)) - 0.16) * amp
    u = np.linspace(0, 1, n)
    return y * np.minimum(1.0, u / 0.12) * np.minimum(1.0, (1 - u) / 0.45)


SYNTHS = {"growl": synth_growl, "tick": synth_tick, "sub": synth_sub, "whoosh": synth_whoosh, "ring": synth_ring}


# ---------- helpers ----------

def filt(x, hp=0.0, lp=0.0):
    """Zero-phase high/low pass in the FFT domain, 12 dB/oct slopes."""
    if not hp and not lp:
        return x
    n = len(x)
    spec = np.fft.rfft(x, n=2 * n)
    f = np.fft.rfftfreq(2 * n, 1.0 / SR)
    g = np.ones_like(f)
    if hp:
        g *= 1.0 / np.sqrt(1.0 + (hp / np.maximum(f, 1e-3)) ** 4)
    if lp:
        g *= 1.0 / np.sqrt(1.0 + (f / lp) ** 4)
    return np.fft.irfft(spec * g, n=2 * n)[:n]


def repitch(x, ratio):
    if abs(ratio - 1.0) < 1e-4:
        return x
    n = int(len(x) / ratio)
    return np.interp(np.arange(n) * ratio, np.arange(len(x)), x)


def ai_cut(path, kind, len_ms, pre_ms, onset=0.1):
    """Cuts the useful part of an AI take. kind 'hit'/'tail': from the onset; 'whoosh': the pre_ms before
    its loudest point (that point is lined up with the impact). onset: the cut starts where the take first
    reaches this share of its peak; 0.5 skips a slow swell so an impact layer hits at once."""
    x = ap.decode(path, 1)[0].astype(np.float64)
    win = int(0.002 * SR)
    env = np.sqrt(np.convolve(x * x, np.ones(win) / win, mode="same"))
    if kind == "whoosh":
        sm = np.convolve(env, np.ones(int(0.03 * SR)) / int(0.03 * SR), mode="same")
        pk = int(np.argmax(sm))
        s = max(0, pk - int(pre_ms / 1000 * SR))
        return x[s:s + int(len_ms / 1000 * SR)], pk - s
    top = env.max()
    on = int(np.argmax(env > top * onset))
    s = max(0, on - int(0.002 * SR))
    y = x[s:s + int(len_ms / 1000 * SR)].copy()
    k = min(len(y), int(0.002 * SR))
    y[:k] *= np.linspace(0, 1, k)
    return y, on - s


def glide(x, start, end):
    """Resamples with a speed that slides from start to end: a voice giving out (or winding up)."""
    if not len(x):
        return x
    n = int(len(x) * 2 / (start + end))
    pos = np.cumsum(np.linspace(start, end, n))
    return np.interp(pos[pos < len(x) - 1], np.arange(len(x)), x)


def verb(x, rng, ms, gain, lp=3500.0, pre=12.0):
    """A big dark room: decaying noise with its highs dying first, mixed under the dry sound."""
    n = int(ms / 1000.0 * SR * 1.3)
    t = np.arange(n) / SR
    ir = filt(rng.standard_normal(n), hp=120, lp=lp) * np.exp(-6.9 * t / (ms / 1000.0))
    dark = filt(rng.standard_normal(n), hp=60, lp=lp * 0.3) * np.exp(-4.6 * t / (ms / 1000.0))
    ir = ir / np.sqrt(np.sum(ir ** 2)) + dark / np.sqrt(np.sum(dark ** 2)) * 0.8
    p = int(pre / 1000.0 * SR)
    m = len(x) + n + p
    size = 1 << int(np.ceil(np.log2(m)))
    wet = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)[: len(x) + n]
    out = np.zeros(m)
    out[: len(x)] = x
    out[p:p + len(wet)] += wet * 10 ** (gain / 20)
    return out


def envelope(x, attack_ms, decay_ms):
    t = np.arange(len(x)) / SR
    e = np.ones(len(x))
    if attack_ms:
        e *= np.minimum(1.0, t / (attack_ms / 1000.0))
    if decay_ms:
        e *= np.exp(-t / (decay_ms / 1000.0))
    tail = min(len(x), int(0.004 * SR))
    if tail:
        e[-tail:] *= np.linspace(1, 0, tail)
    return x * e


def loud_rms_db(x):
    w = int(0.05 * SR)
    if len(x) < w:
        return ap.db(np.sqrt(np.mean(x * x)))
    r = np.sqrt(np.convolve(x * x, np.ones(w) / w, mode="valid"))
    return ap.db(r.max())


def sources(layer, rng):
    out = []
    for s in layer["src"]:
        if "ai" in s:
            files = sorted(glob.glob(os.path.join(ROOT, "audio_raw", s["ai"], "*.wav")))
            files = [f for f in files if not any(x in os.path.basename(f) for x in s.get("exclude", []))]
            if "take" in s:  # always this one, for a sound the player has to learn
                files = files[s["take"]:s["take"] + 1]
            out += [dict(s, file=os.path.relpath(f, ROOT)) for f in files]
        else:
            out += [dict(s)] * s.get("copies", 1)
    order = list(rng.permutation(len(out)))
    return [out[i] for i in order]


def render_layer(layer, src, rng):
    """Returns (samples, offset of the layer's own impact point inside them, choices)."""
    pitch = float(rng.uniform(*layer.get("pitch", [1.0, 1.0])))
    if "synth" in src:
        params = {k: v for k, v in src.items() if k not in ("synth", "copies")}
        for k, v in list(params.items()):
            if isinstance(v, list):
                params[k] = float(rng.uniform(*v))
        x = SYNTHS[src["synth"]](rng, **params)
        anchor = len(x) if src["synth"] == "whoosh" else 0
        choice = {"synth": src["synth"], **params}
    else:
        kind = layer.get("cut", "hit")
        x, anchor = ai_cut(os.path.join(ROOT, src["file"]), kind, layer.get("len", 400), layer.get("pre", 120),
                           layer.get("onset", 0.1))
        choice = {"ai": src["file"]}
    x = repitch(x, pitch)
    anchor = int(anchor / pitch)
    if "glide" in layer:
        x = glide(x, *layer["glide"])
    if layer.get("reverse"):
        x = x[::-1].copy()
    for k in ("ring", "trem"):
        if k in layer:
            hz = float(rng.uniform(*layer[k]["hz"]))
            w = np.sin(2 * np.pi * hz * np.arange(len(x)) / SR + rng.uniform(0, 6.28))
            w = w if k == "ring" else 0.5 + 0.5 * w
            x = x * (1 - layer[k]["mix"]) + x * w * layer[k]["mix"]
            choice[k] = round(hz, 1)
    x = filt(x, layer.get("hp", 0), layer.get("lp", 0))
    x = envelope(x, layer.get("attack", 0), layer.get("decay", 0))
    gain = layer.get("gain", 0.0) + float(rng.uniform(-1, 1) * layer.get("gain_jitter", 1.5))
    x = x / (np.abs(x).max() + 1e-9) * 10 ** (gain / 20)
    choice.update(pitch=round(pitch, 3), gain=round(gain, 2))
    return x, anchor, choice


def build(name, recipe, n, out_dir, seed):
    rng = np.random.default_rng(seed)
    pools = [sources(l, rng) for l in recipe["layers"]]
    log = []
    os.makedirs(out_dir, exist_ok=True)
    for v in range(n):
        parts = []
        for li, layer in enumerate(recipe["layers"]):
            src = pools[li][v % len(pools[li])]
            x, anchor, choice = render_layer(layer, src, rng)
            at = layer.get("at", 0) + float(rng.uniform(-1, 1) * layer.get("jitter_ms", 0))
            start = int(at / 1000 * SR) - anchor  # sample index relative to the impact
            parts.append((start, x))
            choice.update(layer=layer["name"], at=round(at, 1))
            log.append(dict(choice, variant=v + 1))
        first = min(s for s, _ in parts)
        total = max(s + len(x) for s, x in parts) - first
        if "verb" in recipe:
            total = max(s + len(x) for s, x in parts) - first
        else:
            total = min(total, int(recipe.get("max_len", 1.2) * SR))
        mix = np.zeros(total)
        for s, x in parts:
            s -= first
            seg = x[: max(0, total - s)]
            mix[s:s + len(seg)] += seg
        if "verb" in recipe:
            mix = verb(mix / (np.abs(mix).max() + 1e-9), rng, **recipe["verb"])[: int(recipe.get("max_len", 1.2) * SR)]
        drive = 10 ** (recipe.get("drive", 0.0) / 20)
        mix = np.tanh(mix / (np.abs(mix).max() + 1e-9) * drive)
        mix *= 10 ** ((recipe.get("loud_db", -12.0) - loud_rms_db(mix)) / 20)
        lim = 10 ** (recipe.get("peak_db", -1.0) / 20)
        over = np.abs(mix) > lim * 0.7
        if over.any():  # soft knee from 70 % of the ceiling up
            k = lim * 0.7
            mix = np.where(over, np.sign(mix) * (k + (lim - k) * np.tanh((np.abs(mix) - k) / (lim - k))), mix)
        f = min(len(mix), int(recipe.get("fade_out", 20) / 1000 * SR))
        mix[-f:] *= np.linspace(1, 0, f) ** 2
        base = os.path.join(out_dir, f"{name}_{v + 1}")
        ap.encode(mix[None, :].astype(np.float32), base + ".ogg", 5)
        with wave.open(base + ".wav", "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes((np.clip(mix, -1, 1) * 32767).astype(np.int16).tobytes())
        imp = -first
        w2 = int(0.002 * SR)
        env = np.sqrt(np.convolve(mix * mix, np.ones(w2) / w2, mode="same"))
        pk = imp + int(np.argmax(env[imp:imp + int(0.1 * SR)]))
        rise = pk - (imp + int(np.argmax(env[imp:pk + 1] > env[pk] * 0.5))) if pk > imp else 0
        print(f"{name}_{v + 1}: {len(mix) / SR:.2f}s, impact at {imp / SR * 1000:.0f} ms, peak +{(pk - imp) / SR * 1000:.0f} ms "
              f"(50->100 % in {rise / SR * 1000:.1f} ms), "
              f"loud {loud_rms_db(mix):.1f} dB, peak {ap.db(np.abs(mix).max()):.1f} dB")
    with open(os.path.join(out_dir, f"{name}_build.json"), "w", encoding="utf-8") as fh:
        json.dump({"recipe": recipe, "seed": seed, "choices": log}, fh, indent=1)


def main():
    a = argparse.ArgumentParser()
    a.add_argument("name")
    a.add_argument("--recipes", default=os.path.join(ROOT, "tools", "sfx_recipes.json"))
    a.add_argument("--out", default=os.path.join(ROOT, "audio_raw", "build"))
    a.add_argument("--variants", type=int, default=0)
    a.add_argument("--seed", type=int, default=0)
    args = a.parse_args()
    with open(args.recipes, encoding="utf-8") as fh:
        recipe = json.load(fh)[args.name]
    build(args.name, recipe, args.variants or recipe.get("variants", 6),
          os.path.join(args.out, args.name), args.seed or recipe.get("seed", 1))


if __name__ == "__main__":
    main()
