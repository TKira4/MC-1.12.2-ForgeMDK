# Audio credits

## Music (CC0)

All tracks below are released under CC0 1.0 (public domain dedication); no attribution is required. We credit the composers anyway. Licences were checked on each track's page on 2026-12-21.

Files were cut and processed for the mod: loop point, level, Ogg Vorbis.

| In the mod | Track | Composer | Source |
|---|---|---|---|
| Boss battle (`music_boss_1`) | Epic Boss Battle [Seamlessly Looping] | Juhani Junkala (SubspaceAudio) | https://opengameart.org/content/boss-battle-music |
| Final boss (`music_final_1`) | Fall of Nightmares [Epic, Orchestral] | nene | https://opengameart.org/content/fall-of-nightmares-epic-orchestral |
| Blood Moon night (`music_bloodmoon_1`) | Night of the Streets [Horror/Suspense] | nene | https://opengameart.org/content/night-of-the-streets-horrorsuspense |
| Gate / dungeon (`music_gate_1`) | Ancient Caverns (horror ambient loop) | congusbongus | https://opengameart.org/content/ancient-caverns-horror-ambient-loop |
| Boss victory (`music_victory_1`) | Victory Fanfare (short) | cynicmusic | https://opengameart.org/content/victory-fanfare-short |
| Boss battle 2 (`music_boss_2`) | QaziJamJam (orchestral battle theme) | Emma_MA | https://opengameart.org/content/qazijamjam-orchestral-battle-theme |
| Boss battle 3 (`music_boss_3`) | The Fire Dragon (loop v2) | Umplix | https://opengameart.org/content/the-fire-dragon |
| Final boss 2 (`music_final_2`) | Bloody Tribute | Eldritch Grim | https://opengameart.org/content/bloody-tribute |
| Final boss 3 (`music_final_3`) | Epic Version – Toccata and Fugue (arrangement of J. S. Bach) | Eldritch Grim | https://opengameart.org/content/epic-version-toccata-and-fugue |
| Blood Moon 2 (`music_bloodmoon_2`) | Hunter-Class Lifeform | vitalezzz | https://opengameart.org/content/hunter-class-lifeform |
| Blood Moon 3 (`music_bloodmoon_3`) | Zombies March | yd | https://opengameart.org/content/zombies-march |
| Gate 2 (`music_gate_2`) | When the Shadows Gather | Tsorthan Grove | https://opengameart.org/content/when-the-shadows-gather |
| Gate 3 (`music_gate_3`) | Echoes of the Past | isaiah658 | https://opengameart.org/content/echoes-of-the-past |
| Victory 2 (`music_victory_2`) | Just a Random Fanfare | Spring Spring | https://opengameart.org/content/just-a-random-fanfare |
| Victory 3 (`music_victory_3`) | Victory (fanfare) | Umplix | https://opengameart.org/content/victory-4 |

## Sound effects

### Layered effects
- **Effects:** `slash_heavy`, `slash_light`, `thrust_pierce`, `blunt_slam`, `slash_iai`, `whip_crack`, `parry_clang`, `guard_block`, `dodge_whoosh`, `magic_fire`, `magic_ice`, `magic_lightning`, `magic_wind`, `magic_earth`, `bow_release`, `gun_pistol`, `gun_heavy`, `turret_beam`, `explode`, `meteor_impact`, `meteor_whistle`, `ult_finisher`, `rift_pulse`, `eclipse_bell`, `zombie`, `boss_awaken`, `gate_open`.
- **Boss sounds:** the voices of the 13 bosses (`boss_<boss>_voice`, `_warn`, `_roar`, `_die`) and `blink_rift`, `flesh_squelch`, `venom_splash`, `frost_gather`, `light_gather`, `rift_open`.
- **How they are built:** `tools/sfx_build.py` builds them from the recipes in `tools/sfx_recipes.json`. Each build writes a `<name>_build.json` that records which source takes went into which variant.
- **Synthesized layers:** made in numpy by the mod's own tools.
- **AI source layers:** generated with Stable Audio 3 Small-SFX by Stability AI, used under the Stability AI Community License. The prompts, seeds and dates are in `audio_raw/generation_log.jsonl`.

### Other effects
All other sound effects are synthesized by `tools/gen_sounds.py`.
