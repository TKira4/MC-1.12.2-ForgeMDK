"""Turns a raw generated clip (wav/flac/ogg, any rate) into a Minecraft-ready Ogg Vorbis file.

    python tools/audio_post.py in.wav out.ogg --kind sfx [--peak -1] [--max 2.5]
    python tools/audio_post.py in.wav out.ogg --kind music --loop [--xfade 2] [--bpm 90]

sfx:   mono 44.1 kHz (so Minecraft plays it at a position), leading and trailing silence trimmed,
       a 3 ms fade-in and a short fade-out, peak normalised.
--punch / --layer / --bass (sfx): a transient shaper that lifts the attack, a synthesized hit from
       gen_sounds.py mixed in at the onset (e.g. --layer s_blunt_slam), a low boost under 150 Hz and a soft
       clip, for generated hits that come out smeared.
music: stereo 44.1 kHz. With --loop the script measures the tempo, then looks for the pair of points
       (start in the first 8 s, end in the last 20 s) whose next 3 s sound most alike, longer loops
       preferred, and crossfades the end into the start so the file loops without a jump.
       --bpm gives a tempo hint (the measured tempo near it wins); --bpm-strict uses it as is.

Uses the ffmpeg bundled with imageio_ffmpeg, like gen_sounds.py. Prints one summary line.
"""
import argparse
import os
import subprocess
import sys

import imageio_ffmpeg
import numpy as np

SR = 44100
FFMPEG = imageio_ffmpeg.get_ffmpeg_exe()


def decode(path, channels):
    """Returns float32 samples shaped (channels, n) at 44.1 kHz."""
    proc = subprocess.run(
        [FFMPEG, "-v", "error", "-i", path, "-f", "f32le", "-acodec", "pcm_f32le", "-ac", str(channels), "-ar", str(SR), "pipe:1"],
        stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if proc.returncode != 0:
        raise SystemExit(f"ffmpeg could not read {path}: {proc.stderr.decode(errors='ignore').strip()}")
    a = np.frombuffer(proc.stdout, dtype=np.float32)
    return a.reshape(-1, channels).T.copy()


def encode(sig, path, quality):
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    ch = sig.shape[0]
    pcm = np.clip(sig.T, -1.0, 1.0).astype(np.float32).tobytes()
    proc = subprocess.run(
        [FFMPEG, "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", str(ch), "-i", "pipe:0",
         "-c:a", "libvorbis", "-q:a", str(quality), path],
        input=pcm, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if proc.returncode != 0:
        raise SystemExit(f"ffmpeg could not write {path}: {proc.stderr.decode(errors='ignore').strip()}")


def db(x):
    return 20.0 * np.log10(max(float(x), 1e-9))


def trim(sig, floor_db):
    """Cuts leading and trailing audio quieter than floor_db below the peak (5 ms kept before the onset)."""
    env = np.max(np.abs(sig), axis=0)
    peak = float(env.max()) if env.size else 0.0
    if peak <= 0.0:
        raise SystemExit("the clip is silent")
    loud = np.nonzero(env >= peak * 10.0 ** (floor_db / 20.0))[0]
    start = max(0, int(loud[0]) - int(0.005 * SR))
    end = min(sig.shape[1], int(loud[-1]) + 1)
    return sig[:, start:end]


def fade(sig, fade_in, fade_out):
    n = sig.shape[1]
    i = min(n, int(fade_in * SR))
    o = min(n, int(fade_out * SR))
    if i > 0:
        sig[:, :i] *= np.linspace(0.0, 1.0, i, dtype=np.float32)
    if o > 0:
        sig[:, n - o:] *= np.linspace(1.0, 0.0, o, dtype=np.float32) ** 2
    return sig


def smooth(x, ms):
    """One-pole follower of |x| with the same time constant up and down."""
    a = np.exp(-1.0 / max(1.0, ms * 0.001 * SR))
    out = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc = a * acc + (1.0 - a) * v
        out[i] = acc
    return out


def onset(sig):
    env = np.abs(sig).max(axis=0)
    return int(np.argmax(env >= 0.3 * env.max()))


def punch(sig, amount):
    """Transient shaper: gain = (fast envelope / slow envelope) ** amount, capped at 4x."""
    env = np.abs(sig).max(axis=0).astype(np.float64)
    fast = smooth(env, 1.0)
    slow = smooth(env, 40.0)
    gain = np.clip((fast + 1e-6) / (slow + 1e-6), 1.0, 8.0) ** amount
    gain = np.minimum(gain, 4.0)
    return (sig * gain.astype(np.float32)).astype(np.float32)


def bass(sig, gain_db):
    spec = np.fft.rfft(sig, axis=1)
    f = np.fft.rfftfreq(sig.shape[1], 1.0 / SR)
    shelf = 1.0 + (10.0 ** (gain_db / 20.0) - 1.0) / (1.0 + (f / 150.0) ** 4)
    return np.fft.irfft(spec * shelf, n=sig.shape[1], axis=1).astype(np.float32)


def layer(sig, name, gain_db):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import gen_sounds  # only its synth functions; never main(), which rewrites sounds.json
    hit = np.asarray(getattr(gen_sounds, name)(), dtype=np.float32)
    hit = hit / max(float(np.abs(hit).max()), 1e-9) * float(np.abs(sig).max()) * 10.0 ** (gain_db / 20.0)
    at = onset(sig)
    n = min(len(hit), sig.shape[1] - at)
    sig = sig.copy()
    sig[:, at:at + n] += hit[:n]
    return sig


HOP = 512


def bands(mono):
    """Log energy in 24 bands per 512-sample frame."""
    n = (len(mono) - 2048) // HOP
    idx = np.arange(2048)[None, :] + HOP * np.arange(n)[:, None]
    spec = np.abs(np.fft.rfft(mono[idx] * np.hanning(2048), axis=1)) ** 2
    edges = np.unique(np.geomspace(2, spec.shape[1] - 1, 25).astype(int))
    b = np.stack([spec[:, edges[i]:edges[i + 1]].sum(axis=1) for i in range(len(edges) - 1)], axis=1)
    return np.log1p(b * 1e3)


def tempo(feat, hint):
    """BPM from the autocorrelation of spectral flux, 60-180 BPM; a hint pulls toward it."""
    flux = np.maximum(0.0, np.diff(feat, axis=0)).sum(axis=1)
    flux = flux - flux.mean()
    ac = np.correlate(flux, flux, mode="full")[len(flux) - 1:]
    fps = SR / HOP
    lags = np.arange(int(fps * 60 / 180), int(fps * 60 / 60) + 1)
    score = ac[lags] / ac[0]
    if hint:
        score = score * np.exp(-0.5 * (np.log2((60 * fps / lags) / hint) / 0.15) ** 2)
    lag = lags[int(np.argmax(score))]
    # parabolic refinement
    if 1 <= lag < len(ac) - 1:
        y0, y1, y2 = ac[lag - 1], ac[lag], ac[lag + 1]
        lag = lag + 0.5 * (y0 - y2) / max(y0 - 2 * y1 + y2, -1e12) if (y0 - 2 * y1 + y2) != 0 else lag
    return 60.0 * fps / lag


def find_loop(sig, bpm, xfade, start_max=8.0, end_window=20.0):
    """Best (start, end) sample pair: alike 3 s windows. Starts in the first start_max s, ends in the last
    end_window s; windows more than 20 dB below the loudest are skipped (an intro or outro in silence would
    otherwise match itself). Returns start, end, bpm, similarity."""
    mono = sig.mean(axis=0).astype(np.float64)
    feat = bands(mono)
    feat = (feat - feat.mean(axis=0)) / (feat.std(axis=0) + 1e-6)
    fps = SR / HOP
    win = int(3.0 * fps)
    nf = feat.shape[0]
    beat = 60.0 / bpm * fps
    fr = np.sqrt(np.maximum(0.0, np.diff(np.concatenate([[0.0], np.cumsum(mono * mono)]))[:nf * HOP]
                            .reshape(nf, HOP).mean(axis=1)))
    c = np.concatenate([[0.0], np.cumsum(fr)])
    wrms = (c[win:] - c[:-win]) / win  # mean frame level of each 3 s window
    loud = wrms >= wrms.max() * 0.1
    starts = np.arange(0, min(int(start_max * fps), nf - win - 1), 2)
    starts = starts[loud[starts]]
    if not len(starts):
        raise SystemExit("no loud enough start point; raise --loop-start-max")
    lo = max(int(starts[0] + 8 * beat), nf - int(end_window * fps))
    ends = np.arange(lo, nf - win - int(xfade * fps) - 1)
    ends = ends[loud[ends]]
    if not len(ends):
        raise SystemExit("clip too short to search for a loop")
    def mat(ix):
        m = np.stack([feat[i:i + win].ravel() for i in ix]).astype(np.float32)
        return m / (np.linalg.norm(m, axis=1, keepdims=True) + 1e-9)
    sim = mat(ends) @ mat(starts).T  # ends x starts
    span = ends[:, None] - starts[None, :]
    # no whole-beat filter: a 0.2 % tempo error is several frames after 50 beats and would throw out the
    # right pairs; the 3 s band windows only match when the beats line up anyway
    # a longer loop repeats less in game: +0.01 per 10 s of loop on top of the match, so a clearly
    # better seam still wins over a few extra seconds
    score = sim + 0.001 * span / fps
    i, j = np.unravel_index(int(np.argmax(score)), score.shape)
    best = (float(sim[i, j]), int(starts[j]), int(ends[i]))
    simv, st, en = best
    s0, e0 = st * HOP, en * HOP
    # fine-align the end to the start within one frame by waveform correlation
    ref = mono[s0:s0 + 4096]
    seg = mono[e0 - HOP:e0 + HOP + 4096]
    c = np.correlate(seg, ref, mode="valid")
    e0 = e0 - HOP + int(np.argmax(c))
    return s0, e0, bpm, simv


def smart_loop(sig, xfade, bpm_hint, strict, start_max=8.0, end_window=20.0):
    mono = sig.mean(axis=0).astype(np.float64)
    bpm = bpm_hint if (strict and bpm_hint) else tempo(bands(mono), bpm_hint)
    s0, e0, bpm, simv = find_loop(sig, bpm, xfade, start_max, end_window)
    L = int(xfade * SR)
    body = sig[:, s0:e0].copy()
    t = np.linspace(0.0, np.pi / 2, L, dtype=np.float32)
    body[:, :L] = sig[:, e0:e0 + L] * np.cos(t) + sig[:, s0:s0 + L] * np.sin(t)
    print(f"  loop: tempo {bpm:.1f} BPM, start {s0 / SR:.2f}s, end {e0 / SR:.2f}s, "
          f"{(e0 - s0) / SR / (60.0 / bpm):.2f} beats, match {simv:.2f}")
    return body


def make_loop(sig, xfade, bpm):
    """out[0:L] = tail * fade-out + head * fade-in, then the middle: the last sample runs straight into out[0]."""
    n = sig.shape[1]
    L = int(xfade * SR)
    if n < 3 * L:
        raise SystemExit(f"clip too short ({n / SR:.1f} s) for a {xfade} s crossfade loop")
    body = n - L
    if bpm:
        bar = int(round(4 * 60.0 / bpm * SR))
        body = (body // bar) * bar
        if body < 2 * L:
            raise SystemExit("clip too short for one whole bar plus the crossfade")
        sig = sig[:, :body + L]
    t = np.linspace(0.0, np.pi / 2, L, dtype=np.float32)
    out = sig[:, :body].copy()
    out[:, :L] = sig[:, body:body + L] * np.cos(t) + sig[:, :L] * np.sin(t)
    return out


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("src")
    ap.add_argument("dst")
    ap.add_argument("--kind", choices=["sfx", "music"], required=True)
    ap.add_argument("--peak", type=float, default=-1.0, help="peak level in dBFS after processing (default -1)")
    ap.add_argument("--max", type=float, default=0.0, help="cut the clip to at most this many seconds")
    ap.add_argument("--floor", type=float, default=-45.0, help="trim threshold in dB below the peak (sfx, default -45)")
    ap.add_argument("--fade-out", type=float, default=0.0, help="fade-out seconds (default 0.03 sfx, 1.5 music without --loop)")
    ap.add_argument("--loop", action="store_true", help="music: crossfade the end into the start")
    ap.add_argument("--xfade", type=float, default=2.0, help="loop crossfade seconds (default 2)")
    ap.add_argument("--bpm", type=float, default=0.0, help="tempo hint for --loop")
    ap.add_argument("--seamless", action="store_true", help="music that already loops: no fades, no loop search")
    ap.add_argument("--avg-db", type=float, default=0.0, help="turn down to this average (RMS) level, dBFS")
    ap.add_argument("--loop-start-max", type=float, default=8.0, help="loop start searched in the first S seconds")
    ap.add_argument("--loop-end-window", type=float, default=20.0, help="loop end searched in the last S seconds")
    ap.add_argument("--bpm-strict", action="store_true", help="use --bpm as the tempo instead of measuring")
    ap.add_argument("--simple-loop", action="store_true", help="old loop: crossfade the very end into the very start")
    ap.add_argument("--punch", type=float, default=0.0, help="sfx: transient shaper amount, 0-1 (try 0.6)")
    ap.add_argument("--layer", default="", help="sfx: gen_sounds.py synth function to mix in at the onset, e.g. s_blunt_slam")
    ap.add_argument("--layer-db", type=float, default=-6.0, help="level of --layer against the clip's peak (default -6 dB)")
    ap.add_argument("--bass", type=float, default=0.0, help="sfx: boost in dB below 150 Hz")
    ap.add_argument("--drive", type=float, default=0.0, help="soft clip drive in dB before the final level (try 4)")
    ap.add_argument("--quality", type=float, default=0.0, help="Vorbis -q:a (default 4 sfx, 3 music)")
    a = ap.parse_args(argv)

    sfx = a.kind == "sfx"
    sig = decode(a.src, 1 if sfx else 2)
    raw_len = sig.shape[1] / SR
    if sfx:
        sig = trim(sig, a.floor)
    if a.max > 0:
        sig = sig[:, :int(a.max * SR)]
    if a.layer:
        sig = layer(sig, a.layer, a.layer_db)
    if a.punch > 0:
        sig = punch(sig, a.punch)
    if a.bass:
        sig = bass(sig, a.bass)
    if a.drive > 0:
        g = 10.0 ** (a.drive / 20.0)
        sig = (np.tanh(sig / max(float(np.abs(sig).max()), 1e-9) * g) / np.tanh(g)).astype(np.float32)
    if a.loop:
        if sfx:
            raise SystemExit("--loop is for music")
        sig = make_loop(sig, a.xfade, a.bpm) if a.simple_loop else smart_loop(sig, a.xfade, a.bpm, a.bpm_strict, a.loop_start_max, a.loop_end_window)
    elif not a.seamless:
        sig = fade(sig, 0.003 if sfx else 0.01, a.fade_out or (0.03 if sfx else 1.5))
    sig -= sig.mean(axis=1, keepdims=True)
    peak = float(np.max(np.abs(sig)))
    sig *= 10.0 ** (a.peak / 20.0) / max(peak, 1e-9)
    if a.avg_db:
        # only turn down: matching average level across a set of tracks (music sits under the effects)
        sig *= min(1.0, 10.0 ** (a.avg_db / 20.0) / max(float(np.sqrt(np.mean(sig ** 2))), 1e-9))
    encode(sig, a.dst, a.quality or (4 if sfx else 3))
    rms = float(np.sqrt(np.mean(sig ** 2)))
    print(f"{os.path.basename(a.dst)}: {'mono' if sfx else 'stereo'} {raw_len:.2f}s -> {sig.shape[1] / SR:.2f}s, "
          f"peak {db(np.abs(sig).max()):.1f} dBFS, rms {db(rms):.1f} dBFS{', loop' if a.loop else ''}, {os.path.getsize(a.dst) // 1024} KB")


if __name__ == "__main__":
    sys.exit(main())
