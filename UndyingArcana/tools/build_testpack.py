"""Builds a client resource pack that swaps in candidate sounds for listening tests in game.

    python tools/build_testpack.py [--src audio_raw/pack_src] [--out audio_raw/UndyingArcana_AmThanhThu.zip]

Takes every <prefix>_<n>.ogg in --src for the prefixes in EVENTS or in the mod's sounds.json, and writes "replace" entries so the game
picks one at random each time. Each file is listed at several pitches and volumes (PITCHES, VOLUMES), so a
hit repeated in a combo does not sound the same twice in a row. Music files (music_*.ogg) are added as
plain events undyingarcana:uatest_music_<name> for /playsound tests; they replace nothing.
"""
import argparse
import glob
import json
import os
import zipfile

# prefix in --src -> (domain, event, subtitle). Every other prefix that names an event in the mod's own
# sounds.json replaces that event with the mod's subtitle (see mod_events()).
EVENTS = {
    "zombie": ("minecraft", "entity.zombie.ambient", "subtitles.entity.zombie.ambient"),
    "explode": ("minecraft", "entity.generic.explode", "subtitles.entity.generic.explode"),
    # called by the mod but missing from its sounds.json until now
    "rift_pulse": ("undyingarcana", "rift_pulse", "Rift pulse"),
    "meteor_whistle": ("undyingarcana", "meteor_whistle", "Meteor falls"),
    "eclipse_bell": ("undyingarcana", "eclipse_bell", "Eclipse bell tolls"),
    "turret_beam": ("undyingarcana", "turret_beam", "Energy beam fires"),
}
MOD_SOUNDS_JSON = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                               "src", "main", "resources", "assets", "undyingarcana", "sounds.json")
# small spreads (SO_TAY_SFX 4): the variants already differ, the mod passes its own pitch for its sounds,
# and vanilla already jitters zombie and explosion pitch by up to 20 %. Long one-off sounds (bell, whistle,
# boss, gate) get almost none.
DEFAULT_PITCH, DEFAULT_VOLUME = [0.97, 1.0, 1.03], [0.9, 1.0]
PITCHES = {"explode": [0.97, 1.03], "magic_fire": [0.96, 1.0, 1.04], "zombie": [0.96, 1.04],
           "boss_awaken": [0.98, 1.02], "gate_open": [0.98, 1.02], "eclipse_bell": [1.0],
           "meteor_whistle": [0.98, 1.02], "meteor_impact": [0.98, 1.02]}
VOLUMES = {"explode": [1.0, 0.92], "zombie": [1.0, 0.85], "boss_awaken": [1.0], "gate_open": [1.0],
           "eclipse_bell": [1.0], "meteor_whistle": [1.0]}


def mod_events():
    with open(MOD_SOUNDS_JSON, encoding="utf-8") as fh:
        j = json.load(fh)
    return {k: ("undyingarcana", k, v.get("subtitle", k)) for k, v in j.items()}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--src", default="audio_raw/pack_src")
    ap.add_argument("--out", default="audio_raw/UndyingArcana_AmThanhThu.zip")
    a = ap.parse_args()
    files = {}
    with zipfile.ZipFile(a.out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("pack.mcmeta", json.dumps({"pack": {"pack_format": 3, "description": "Undying Arcana: thu am thanh Stable Audio 3"}}, indent=2))
        jsons = {"undyingarcana": {}, "minecraft": {}}
        events = dict(mod_events(), **EVENTS)
        for prefix, (dom, ev, sub) in events.items():
            entries = []
            for f in sorted(glob.glob(os.path.join(a.src, f"{prefix}_*.ogg"))):
                name = os.path.splitext(os.path.basename(f))[0]
                z.write(f, f"assets/{dom}/sounds/uatest/{name}.ogg")
                for i, p in enumerate(PITCHES.get(prefix, DEFAULT_PITCH)):
                    vols = VOLUMES.get(prefix, DEFAULT_VOLUME)
                    entries.append({"name": f"{dom}:uatest/{name}", "pitch": p, "volume": vols[i % len(vols)]})
            if entries:
                jsons[dom][ev] = {"replace": True, "subtitle": sub, "sounds": entries}
                files[ev] = len(glob.glob(os.path.join(a.src, f"{prefix}_*.ogg")))
        for f in sorted(glob.glob(os.path.join(a.src, "music_*.ogg"))):
            name = os.path.splitext(os.path.basename(f))[0]
            z.write(f, f"assets/undyingarcana/sounds/uatest/{name}.ogg")
            jsons["undyingarcana"][f"uatest_{name}"] = {"sounds": [{"name": f"undyingarcana:uatest/{name}", "stream": True}]}
            files[name] = 1
        for dom, j in jsons.items():
            if j:
                z.writestr(f"assets/{dom}/sounds.json", json.dumps(j, indent=2))
    for k, n in files.items():
        print(f"{k}: {n} file(s)")
    print(f"{a.out}: {os.path.getsize(a.out) // 1024} KB")


if __name__ == "__main__":
    main()
