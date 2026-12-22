"""Generates takes of the prompts in tools/audio_prompts.json with Stable Audio 3 (local, CPU or GPU).

Run with the Stable Audio 3 environment (https://github.com/Stability-AI/stable-audio-3, after `uv sync`):

    <sa3>/.venv/Scripts/python tools/sa3_generate.py --set trial [--takes 4] [--only magic_fire,gate_open]

Writes audio_raw/<id>/<id>_st<steps>_s<seed>.wav (outside the jar, git-ignored) and appends one JSON line per take to
audio_raw/generation_log.jsonl: model, prompt, duration, steps, seed, date. The log is the source for
CREDITS_AUDIO.md, so any kept sound can be made again.

Small-SFX turns out clipped white noise when asked for a very short clip (1.2-2.2 s, every seed tried on
2026-12-21), so every clip is generated at least MIN_SECONDS long and cut later by audio_post.py --max.
A take that still comes out mostly clipped is dropped and made again with a new seed (at most 3 tries).
"""
import argparse
import datetime
import json
import os
import random
import sys
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "audio_raw")
MIN_SECONDS = 3.0
MAX_CLIPPED = 0.05  # share of samples at full scale that marks a broken take


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--set", default="trial")
    ap.add_argument("--takes", type=int, default=4)
    ap.add_argument("--steps", type=int, default=8)
    ap.add_argument("--only", default="", help="comma-separated ids")
    ap.add_argument("--device", default=None, help="cpu / cuda (auto if omitted)")
    a = ap.parse_args()

    import torch
    import torchaudio
    from stable_audio_3 import StableAudioModel

    with open(os.path.join(ROOT, "tools", "audio_prompts.json"), encoding="utf-8") as f:
        entries = json.load(f)[a.set]
    only = {s for s in a.only.split(",") if s}
    entries = [e for e in entries if not only or e["id"] in only]
    os.makedirs(RAW, exist_ok=True)
    log = open(os.path.join(RAW, "generation_log.jsonl"), "a", encoding="utf-8")

    models = {}
    for e in entries:
        name = e["model"]
        if name not in models:
            t0 = time.time()
            models.clear()  # keep one model in memory at a time
            models[name] = StableAudioModel.from_pretrained(name, device=a.device)
            print(f"loaded {name} in {time.time() - t0:.0f}s", flush=True)
        m = models[name]
        out_dir = os.path.join(RAW, e["id"])
        os.makedirs(out_dir, exist_ok=True)
        gen_seconds = max(MIN_SECONDS, float(e["duration"]))
        for _ in range(a.takes):
            for attempt in range(3):
                seed = random.randint(0, 2 ** 31 - 1)
                t0 = time.time()
                audio = m.generate(prompt=e["prompt"], duration=gen_seconds, steps=a.steps, seed=seed)
                wav = audio[0].detach().float().cpu()
                clipped = float((wav.abs() > 0.98).float().mean())
                if clipped <= MAX_CLIPPED:
                    break
                print(f"{e['id']}: seed {seed} came out broken ({clipped:.0%} clipped), trying again", flush=True)
            else:
                print(f"{e['id']}: three broken takes in a row, skipped", flush=True)
                continue
            sr = m.model.sample_rate
            wav = wav / max(float(wav.abs().max()), 1e-9)
            path = os.path.join(out_dir, f"{e['id']}_st{a.steps}_s{seed}.wav")
            torchaudio.save(path, (wav * 32767).to(torch.int16), sr)
            took = time.time() - t0
            log.write(json.dumps({
                "id": e["id"], "file": os.path.relpath(path, ROOT).replace("\\", "/"), "model": f"stable-audio-3 {name}",
                "prompt": e["prompt"], "duration": e["duration"], "generated_seconds": gen_seconds, "steps": a.steps, "seed": seed,
                "date": datetime.date.today().isoformat(), "seconds_to_generate": round(took, 1)}) + "\n")
            log.flush()
            print(f"{e['id']}: seed {seed}, {e['duration']}s audio in {took:.1f}s -> {os.path.relpath(path, ROOT)}", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
