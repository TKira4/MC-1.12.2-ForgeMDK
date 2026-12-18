# Undying Arcana v0.26.0 — Graphics/Performance Settings UI & Complete GuideBook Overhaul

## In-Game Graphics, Performance & HUD Settings (`GuiClientSettings` + `client.json`)
- Added a dedicated **`Config`** tab right on the unified Character Hub top bar (`HubNav` across `[K]` Stats, `[U]` Journal, `[J]` Weapon, Domain, Bestiary, Guide).
- **1-Click Quality Presets:** **`AUTO`** (dynamic FPS governor keeping smooth 45–60+ FPS), **`LOW`** (35% VFX, camera shake off, Boss Phase II aura & ambient particles off for low-spec PCs), **`MEDIUM`** (65% VFX, 50% subtle shake), **`HIGH`** (90% VFX), and **`ULTRA`** (100% VFX).
- **Live Telemetry Pill:** Real-time **FPS & VFX Frame Cost (`ms`)** monitor directly in the settings header.
- **12 Instant Real-Time Controls** (auto-saved to `config/undyingarcana/client.json`, zero restart needed):
  - **Graphics & Visual FX:** `VFX Density`, `Camera Shake` (`Off 0% / Subtle 50% / Full 100%`), `Boss Phase II 3D Aura`, `3D Damage Numbers`, `Dungeon & Gate Ambient Particles`, and `Dungeon Theme Ambient SFX`.
  - **HUD & Diagnostics:** `Power & Stamina HUD`, `Weapon Skill Bar`, `Ally & Party HUD`, `Gate Map HUD` position (`Top-Left / Bottom-Left / Compact / Hidden`, synced with `[O]`), `Quick-Start Guide Card`, and `Live VFX Profiler (F3)`.
- **Bilingual EN / VI Interface:** Automatically displays clean Vietnamese labels when Minecraft is set to `vi_vn` and English otherwise.

## Complete GuideBook & Onboarding Overhaul (Synced to v0.26.0)
- Updated **Quick Start**, **Domain Expansion**, **Relics & Relic Altar**, **Bandits/Factions/Lairs**, **Gates & Gate Dungeons**, and **Bosses & World Events** chapters in `GuideBook.java` to accurately document every system introduced through v0.26.0:
  - 10 Unified Realms, Elemental World Physics, Relic Altar Tab 5 `Breakthrough` (Tier II/III), and Interactive `Domain Clash 2.0`.
  - 8 non-flat multi-level Gate room styles, 3 Traps, 4 Puzzles, `Mysterious Peddler Alcove`, `Hidden Secret Walls`, and `Endless Abyssal Tower` (`Abyssal Key`).
  - `Boss Phase II Awakening` 3D Halo, `Boss Echoes` (`Echo Vessel`), rebuilt Bandit Camps & 4 Faction Lairs, 3 Overworld Exploration Structures (`Ancient Wayshrine`, `Sunken Arcane Ruin`, `Astral Monolith`), and all 5 Living Overworld World Events (`Rift Storm`, `Traveling Arcane Merchant`, `Meteor Fall`, `Arcane Obelisk Trial`, `Abyssal Eclipse`).
- Added 1-time contextual `Onboarding` milestone hints for `Gate Key`, `Echo Vessel`, and `Abyssal Key`, plus a welcome note pointing to the `Config` tab.
