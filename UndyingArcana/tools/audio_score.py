"""Rough "punch" numbers for generated hits, to shortlist takes before anyone listens.

    python tools/audio_score.py audio_raw/slash_v1 audio_raw/slash_v2 ... [--top 3]

Per file: attack (ms from 10 % to 90 % of the loudest 2 ms window: shorter = sharper), crest (peak / RMS
of the first 150 ms after the onset, dB: higher = more snap), low (share of energy under 150 Hz in the
first 300 ms: more = more weight), flat (spectral flatness of the whole clip: closer to 1 = more like
plain noise, i.e. smeared). Score ranks the four together; it cannot tell whether a take sounds like the
prompt, so a person still picks from the shortlist.
"""
import argparse
import glob
import os
import wave

import numpy as np


def load(path):
    w = wave.open(path)
    ch, sr, n = w.getnchannels(), w.getframerate(), w.getnframes()
    a = np.frombuffer(w.readframes(n), np.int16).reshape(-1, ch).astype(np.float64).mean(axis=1) / 32767.0
    return a, sr


def measure(x, sr):
    win = max(1, int(0.002 * sr))
    env = np.sqrt(np.convolve(x * x, np.ones(win) / win, mode="same"))
    pk = int(np.argmax(env))
    top = env[pk]
    before = env[:pk + 1]
    i10 = int(np.argmax(before >= 0.1 * top))
    i90 = int(np.argmax(before >= 0.9 * top))
    attack = (i90 - i10) / sr * 1000.0
    on = i10
    seg = x[on:on + int(0.15 * sr)]
    crest = 20 * np.log10(np.abs(seg).max() / max(np.sqrt(np.mean(seg ** 2)), 1e-9)) if seg.size else 0.0
    seg3 = x[on:on + int(0.3 * sr)]
    sp = np.abs(np.fft.rfft(seg3)) ** 2
    f = np.fft.rfftfreq(seg3.size, 1.0 / sr)
    low = float(sp[f < 150].sum() / max(sp.sum(), 1e-12))
    spa = np.abs(np.fft.rfft(x)) + 1e-12
    flat = float(np.exp(np.mean(np.log(spa))) / np.mean(spa))
    return attack, crest, low, flat


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("dirs", nargs="+")
    ap.add_argument("--top", type=int, default=3)
    a = ap.parse_args()
    rows = []
    for d in a.dirs:
        for p in sorted(glob.glob(os.path.join(d, "*.wav"))):
            x, sr = load(p)
            rows.append([p] + list(measure(x, sr)))
    if not rows:
        raise SystemExit("no wav files")
    m = np.array([r[1:] for r in rows])
    # rank: low attack, high crest, high low, low flat
    ranks = (np.argsort(np.argsort(m[:, 0])) + np.argsort(np.argsort(-m[:, 1]))
             + np.argsort(np.argsort(-m[:, 2])) + np.argsort(np.argsort(m[:, 3])))
    order = np.argsort(ranks)
    print(f"{'file':52} {'attack':>7} {'crest':>6} {'low':>5} {'flat':>5}")
    for k, i in enumerate(order):
        p, att, cr, lo, fl = rows[i]
        mark = "*" if k < a.top else " "
        print(f"{mark}{os.path.relpath(p):51} {att:6.1f}ms {cr:5.1f} {lo:5.2f} {fl:5.2f}")


if __name__ == "__main__":
    main()
