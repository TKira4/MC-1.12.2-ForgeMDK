"""Installs the layered sound effects and the music into the mod's resources.

    python tools/install_sounds.py [--dry-run]

Effects: every recipe in tools/sfx_recipes.json whose build exists (audio_raw/build/<name>/<name>_1..N.ogg) is
copied to assets/undyingarcana/sounds/<dir>/<name>_<n>.ogg. Its sounds.json entry then lists every variant
at a few pitches and volumes (the same spreads as the test pack, tools/build_testpack.py). The old single file
<dir>/<name>.ogg made by gen_sounds.py is deleted. Recipe "zombie" becomes event "zombie_ambient".
Music: audio_raw/music_mod/music_<scene>_<n>.ogg is copied to sounds/music/ and gets one streamed event
per track (category music), for MusicDirector.
Every other sounds.json entry is kept as it is. gen_sounds.py skips the names installed here (see LAYERED in
that file), so re-running it does not undo this.
"""
import argparse
import glob
import json
import os
import shutil

import build_testpack as tp

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources", "assets", "undyingarcana")
SOUNDS = os.path.join(RES, "sounds")
SOUNDS_JSON = os.path.join(RES, "sounds.json")
BUILD = os.path.join(ROOT, "audio_raw", "build")
MUSIC = os.path.join(ROOT, "audio_raw", "music_mod")

# recipe name -> (event name, folder, subtitle) for sounds the mod did not have before
NEW = {
    "zombie": ("zombie_ambient", "mob", "Zombie groans"),
    "explode": ("explode", "world", "Explosion"),
    "rift_pulse": ("rift_pulse", "world", "Rift pulse"),
    "meteor_whistle": ("meteor_whistle", "world", "Meteor falls"),
    "eclipse_bell": ("eclipse_bell", "world", "Eclipse bell tolls"),
    "turret_beam": ("turret_beam", "weapon", "Energy beam fires"),
    "blink_rift": ("blink_rift", "boss", "Something steps through space"),
    "flesh_squelch": ("flesh_squelch", "boss", "Flesh squelches"),
    "venom_splash": ("venom_splash", "boss", "Venom splashes"),
    "frost_gather": ("frost_gather", "boss", "Ice grows"),
    "light_gather": ("light_gather", "boss", "Light gathers"),
    "rift_open": ("rift_open", "boss", "A rift opens"),
}
# recipe boss_<short>_<kind> -> event boss_<boss id>_<kind> (ModSounds.voice)
BOSSES = {
    "king": ("undying_king", "Undying King"), "brute": ("infernal_brute", "Infernal Brute"), "frost": ("frost_lich", "Frost Lich"),
    "void": ("void_stalker", "Void Stalker"), "colossus": ("bone_colossus", "Bone Colossus"), "plague": ("plague_mother", "Plague Mother"),
    "thunder": ("thunder_warden", "Thunder Warden"), "crimson": ("crimson_matriarch", "Crimson Matriarch"),
    "gale": ("gale_sovereign", "Gale Sovereign"), "seraph": ("fallen_seraph", "Fallen Seraph"), "mirror": ("mirror_lich", "Mirror Lich"),
    "astral": ("astral_calamity", "Astral Calamity"), "warlord": ("zombie_warlord", "Zombie Warlord"),
}
KINDS = {"warn": "readies a heavy blow", "voice": "growls", "roar": "roars", "die": "dies"}
for _s, (_id, _name) in BOSSES.items():
    for _k, _what in KINDS.items():
        NEW[f"boss_{_s}_{_k}"] = (f"boss_{_id}_{_k}", "boss", f"{_name} {_what}")


def main():
    a = argparse.ArgumentParser()
    a.add_argument("--dry-run", action="store_true")
    args = a.parse_args()
    with open(SOUNDS_JSON, encoding="utf-8") as fh:
        sj = json.load(fh)
    with open(os.path.join(ROOT, "tools", "sfx_recipes.json"), encoding="utf-8") as fh:
        recipes = json.load(fh)
    ops = []
    for name in recipes:
        files = sorted(glob.glob(os.path.join(BUILD, name, f"{name}_*.ogg")),
                       key=lambda f: int(os.path.splitext(f)[0].rsplit("_", 1)[1]))
        if not files:
            print(f"skip {name}: not built")
            continue
        if name in NEW:
            event, folder, subtitle = NEW[name]
            old = None
        else:
            event = name
            entry = sj[name]
            rel = entry["sounds"][0] if isinstance(entry["sounds"][0], str) else entry["sounds"][0]["name"]
            rel = rel.split(":", 1)[1]
            if "/" not in rel:
                raise SystemExit(f"{name}: unexpected sound path {rel}")
            folder = rel.rsplit("/", 1)[0]
            if os.path.basename(rel) == name:
                old = os.path.join(SOUNDS, rel.replace("/", os.sep) + ".ogg")
            else:  # already installed: the entry points at <name>_<n>
                old = None
            subtitle = entry.get("subtitle", name)
        pitches = tp.PITCHES.get(name, tp.DEFAULT_PITCH)
        vols = tp.VOLUMES.get(name, tp.DEFAULT_VOLUME)
        if folder == "boss" and name.startswith("boss_"):
            # a warning never changes, so it is learned; the other calls only a little
            pitches, vols = ([1.0], [1.0]) if name.endswith("_warn") else ([0.98, 1.02], [1.0])
        sounds = []
        for f in files:
            base = os.path.splitext(os.path.basename(f))[0]
            ops.append((f, os.path.join(SOUNDS, folder, base + ".ogg")))
            for i, p in enumerate(pitches):
                sounds.append({"name": f"undyingarcana:{folder}/{base}", "pitch": p, "volume": vols[i % len(vols)]})
        sj[event] = {"category": "player", "subtitle": subtitle, "sounds": sounds}
        if old and os.path.exists(old):
            ops.append((None, old))
        print(f"{event}: {len(files)} variants x {len(pitches)} pitches -> {folder}/")
    for f in sorted(glob.glob(os.path.join(MUSIC, "music_*.ogg"))):
        base = os.path.splitext(os.path.basename(f))[0]
        ops.append((f, os.path.join(SOUNDS, "music", base + ".ogg")))
        sj[base] = {"category": "music", "sounds": [{"name": f"undyingarcana:music/{base}", "stream": True}]}
        print(f"{base}: music")
    if args.dry_run:
        return
    for src, dst in ops:
        if src is None:
            os.remove(dst)
        else:
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copyfile(src, dst)
    with open(SOUNDS_JSON, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(sj, fh, indent=2)
    print(f"wrote {SOUNDS_JSON} ({len(sj)} events)")


if __name__ == "__main__":
    main()
