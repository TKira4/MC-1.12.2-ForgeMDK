# Undying Arcana — Consolidated Changelog (`v0.22.0` → `v0.30.0`)

Complete release notes covering all 9 major updates from **`v0.22.0`** through **`v0.30.0` — The Grand Arcana Update** (`undyingarcana-1.12.2-0.30.0.jar`).

---

## Table of Contents
1. [v0.22.0 — Gate Architecture Overhaul, Domain Sanctuary, Boss Echoes & Abyssal Tower](#v0220--gate-architecture-overhaul-domain-sanctuary-boss-echoes--abyssal-tower)
2. [v0.23.0 — Gate Dungeon Traps, Puzzles & Exploration Overhaul](#v0230--gate-dungeon-traps-puzzles--exploration-overhaul)
3. [v0.24.0 — Living Overworld Structures & World Events](#v0240--living-overworld-structures--world-events)
4. [v0.25.0 — World Events Expansion, Exploration Structures, Custom Audio & Boss Awakening](#v0250--world-events-expansion-exploration-structures-custom-audio--boss-awakening)
5. [v0.26.0 — Graphics/Performance Settings UI & Complete GuideBook Overhaul](#v0260--graphicsperformance-settings-ui--complete-guidebook-overhaul)
6. [v0.27.0 — Clan Fortress Defenses, Arcane Turrets & Tactical Ally Commands](#v0270--clan-fortress-defenses-arcane-turrets--tactical-ally-commands)
7. [v0.28.0 — Ultimate Endgame Expansion: Astral Calamity, Elixirs & Relic Awakening](#v0280--ultimate-endgame-expansion-astral-calamity-elixirs--relic-awakening)
8. [v0.29.0 — Blueprint Icon Overhaul & Ultimate Mythic Expansion](#v0290--blueprint-icon-overhaul--ultimate-mythic-expansion)
9. [v0.30.0 — The Grand Arcana Update: Boss Pantheon, Boss Trophies, Companions & 12 Enchantments](#v0300--the-grand-arcana-update-boss-pantheon-boss-trophies-companions--12-enchantments)

---

## v0.22.0 — Gate Architecture Overhaul, Domain Sanctuary, Boss Echoes & Abyssal Tower

### 1. 3D Overworld Gate Archway & 8-Style Multi-Level Gate Dungeons
- Replaced flat Overworld portals with sculpted **3D Gate Archways** (`gate_archway.uam`) featuring arch-clipped Rift magic circles (zero frame spillover).
- Added animated hinged **3D Double Dungeon Doors** (`gate_door_wing.uam`), **3D Sanctuary Fountains**, **3D Cursed Altars**, **3D Dungeon Braziers**, and 20 custom dark-fantasy `16×16` textures.
- Introduced **8 non-repeating, non-flat room architectures** per Gate run: *Octagonal Rotunda*, *Amphitheater*, *Chasm Bridge*, *Two-Story Nave*, *Split Canyon*, *Temple Ziggurat*, *Vaulted Cloister*, and *Suspension Arena*.

### 2. Domain Sanctuary UI v2 & Relic Altar Weapon Breakthrough
- Redesigned **`GuiDomain`** with a clean `UiKit` layout featuring a **Top 10-Realm Weapon Icon Ribbon**, a **live rotating 3D `.uam` Monument showcase**, 4 slim stat bars, a tinted **World Physics** callout, 3 unified **Innate Authority** rules, and a `I ── II ── III` Breakthrough rail.
- Moved **Physical Weapon Breakthrough** into the **Relic Altar (`GuiForge` Tab 5 — `Breakthrough`)**:
  - **Tier I (`Awakened`):** Unlocked by default at Weapon Lv 10 / Max Mastery.
  - **Tier II (`Ascended`):** `2 Mythic Cores + 6 Relic Shards + 200 Soul Coins` → permanent **`+10%` weapon damage** and Domain upgrade (`+3` radius, `+2s` duration, `-8s` CD, `+15%` Clash Power).
  - **Tier III (`Sovereign`):** `4 Mythic Cores + 12 Relic Shards + 500 Soul Coins + ≥3 Boss kills` → permanent **`+20%` weapon damage** and full Domain upgrade (`+5` radius, `+4s` duration, `-14s` CD, `+25%` Clash Power).
- Unified all **10 Innate Realms** with realistic `ElementalWorld` physics (shatter bursts & flash-frozen water, projectile stasis/reflection, sustained burning & chain detonation, wet/metal electro-conduction, shared pain & undead smiting, inverted gravity slams, tectonic sundering, corrosive clouds & 18% lifesteal, prey marks & stamina refund, and sure-hit spatial cleaves).

### 3. Interactive Domain Clash 2.0 & Active Domain HUD
- Colliding Player and Boss Domains now trigger a **high-stakes Tug-of-War Clash** with a **3D dual-color spatial fissure wall** & crackling lightning arcs:
  - Press **`[Y]` Clash Surge** (`20 Mana + 15 Stamina`, `0.5s` CD) for **`+10%`** push; land hits/skills for **`+4%..+7%`**; execute a **Perfect Parry** for **`+18%`**; taking Boss hits pulls **`-8%`**.
  - **Victory:** Shatters Boss Domain, deals **`10%` Boss Max HP** armor-piercing backlash, stuns Boss for **`5s`**, and expands your Domain (`+3` radius, `+6s`).
  - **Defeat:** Shatters your Domain, doubles cooldown, deals non-lethal **`-20%` Max HP** backlash, and inflicts **`6s` Spell Silence**.

### 4. Boss Echoes (`echo_vessel`)
- Craft an **`Echo Vessel`** (`4 Relic Shards + 1 Mythic Core + 4 Obsidian`, or `120 Soul Coins` in Shop).
- Defeating Bestiary Bosses unlocks and upgrades their spectral **Boss Echo**: **1 kill → Tier I** (`25s`, `45%` HP), **3 kills → Tier II** (`32s`, `65%` HP, `+30%` dmg), **6 kills → Tier III Sovereign** (`40s`, `85%` HP, `+55%` dmg).
- **Right-Click (`60 Mana`)** summons 1 spectral Boss Echo (zero friendly-fire, bespoke signature mini-abilities); **Shift + Right-Click** or click **`[BIND ECHO]`** in the Bestiary to switch.

### 5. Endless Abyssal Tower (`abyssal_key`)
- Craft an **`Abyssal Key`** (`1 Gate Key + 2 Mythic Cores + 4 Relic Shards + 2 Eyes of Ender`), buy in Shop (`350c`), or loot from **S-Rank Gate chests (`25%`)**.
- Endless climbing gauntlet across all 8 multi-level room styles with a **Boss Cathedral every 5th floor** (`5, 10, 15...`) unlocking permanent **Checkpoints** (`Shift + Right-Click` to select starting checkpoint + receive up to 3 Starter Roguelike Boons).
- After each floor, choose a Boon and either **Ascend** (higher multiplier) or **Extract** (`100%` banked loot). Dying keeps `100%` of your gear & XP and salvages `50%` of banked loot. Tracks best floor on `za_lb_tower` scoreboard. Added `/uagate tower [floor]` and `/uagate ascend`.

### 6. Hybrid Vietnamese Localization (`vi_vn.lang`)
- Added complete `vi_vn.lang` with 100% key parity alongside `en_us.lang`.

---

## v0.23.0 — Gate Dungeon Traps, Puzzles & Exploration Overhaul

### 1. Three Non-Combat Trap Rooms (No Repeats Per Run)
- **Flame Rune Gauntlet (`TRAP_FLAME_GRID`):** Dodge telegraphed `3×3` floor rune eruptions to step on the central Golden Disarm Plate.
- **Arcane Laser Gauntlet (`TRAP_LASER_SWEEP`):** Central Crystal Obelisk sweeps twin rotating arcane beams blocked by 4 cover pillars (and jumpable); pull **both opposite corner disarm levers** to claim the chest.
- **Crumbling Abyss Crossing (`TRAP_COLLAPSE_RUN`):** Sprint across a floating `9×9` Cracked Stone grid (tiles collapse `0.9s` after stepping, reform in `5s`) to trigger **both opposite Gold Seals**; falling safely updrafts you back to the rim.

### 2. Four Survival-Solvable Puzzle Rooms
- **Astral Chime Pillars (`PUZ_SIMON_PILLARS`):** 4-pillar memory sequence with chimes and light beams.
- **Runic Alignment Grid (`PUZ_LIGHTS_OUT`):** `3×3` clickable Runic Pads toggling orthogonal neighbors (generated backward from solved state so 100% solvable, with a **Reset Lever**).
- **Sky-Step Ascent (`PUZ_STEPPING_STONES`):** Spiral floating stone ascent to a `+5` block Golden Crown Beacon with safe wind-updraft rescue.
- **Memory Rune Pairs (`PUZ_RUNE_PAIRS`):** Six veiled plinths hiding 3 Elemental Gem pairs (*Emerald*, *Lapis*, *Gold*); every 3rd mismatch wakes minor guardians.

### 3. Discovery & Secret Rooms
- **Mysterious Peddler Alcove (`MERCHANT`, teal `P` on minimap):** Safe side-branch room with 3 mid-run `Soul Coin` pedestals (*Crimson Elixir* `40c`, *Extra Arcane Boon* `90c`, *Mystery Relic Cache* `150c`).
- **Hidden Cracked Secret Wall Alcoves:** `65%` chance per Gate run for a subtle sparking cracked outer wall that dissolves on Right-Click to reveal a **Secret Vault Chest** (`+1` rank loot rolls, Shards & Coins).

---

## v0.24.0 — Living Overworld Structures & World Events

### 1. Overworld Structures Architectural Overhaul
- **Bandit Camps (`L1–L3`):** Rebuilt with spiked palisade walls, fortified southern gateway arch, hearth & field forge, Command Pavilion, raider tent, and an iron-bar Captive Cage. `L2–L3` camps add a climbable **Watchtower**; `L3` adds a flaming signal brazier and a hidden **Bonus Supply Chest** beneath the stilts.
- **All 4 Faction Lairs Rebuilt:**
  - **Undying Sanctum (`Cult`):** Sunken circular obsidian/nether-brick amphitheater with glowing crimson rune ring, 4 flaming obelisks, gothic vault arch & Blood Altar.
  - **Legion Fort (`Bone Legion`):** Crenellated 13×13 stone-brick bastion with 4 flaming corner turrets, portcullis gatehouse, armory props & Commander's Shrine.
  - **Mutant Den (`Mutants`):** Vaulted mossy cavern mound framed by a giant **Bone Ribcage Archway**, toxic floor pits, cobwebs & bone nest.
  - **Renegade Tower (`Rogue Mages`):** 3-story Gothic Wizard Spire with lancet stained-glass windows, arcane library, summoner study, battlement roof arena & floating **Arcane Astrarium Halo**.

### 2. Living Overworld World Events (`/uaevent`)
- **⚡ Rift Storm (`/uaevent rift`):** Raises **3 Obsidian & Purpur Rift Spires** firing converging Ender Crystal sky beams for 3 minutes (Boss Bar, non-griefing purple lightning, Rift Defenders). Shattering all 3 awards **`+180c`** and a **Rift Vault Chest** (`1–2 Mythic Cores`, `6–10 Shards`, Rank `C–A` Gate Key).
- **✦ Traveling Arcane Merchant (`/uaevent merchant`):** Pitches a glowing lantern awning for 5 minutes with an invulnerable wandering merchant and sleek **`GuiTravelMerchant` 2×2 Showcase UI** offering **4 rotating discounted rare deals** (Gate Keys C–S, Abyssal Key, Echo Vessel, Mythic Core, Quality 3–4 Relics, Rare Gems, Scrolls & Manuals).

---

## v0.25.0 — World Events Expansion, Exploration Structures, Custom Audio & Boss Awakening

### 1. Three New World Events (5 Total · Lively 1–2 Day Cadence)
- **☄️ Meteor Fall (`/uaevent meteor`):** Blazing Astral Meteorite crashes without griefing, guarded by 4 Starfall Guardians; unseal the **Starfall Core** for `1–2 Mythic Cores`, `5–9 Shards`, `4–8 Diamonds`, 1 Rare Gem & `+160c`.
- **🌑 Abyssal Eclipse (`/uaevent eclipse`):** Summons a **Roaming Eclipse Sovereign** boss for 4 minutes → awards `+300c`, `2 Mythic Cores`, Rank B–S Gate Key & Quality 3–4 Relic.
- **🔷 Arcane Obelisk Trial (`/uaevent obelisk`):** Right-click the risen Obelisk for an escalating **3-Wave Gauntlet** → **Obelisk Reliquary Chest** & `+200c`.

### 2. Three New Overworld Exploration Structures (`/uastruct`)
- **⛩️ Ancient Wayshrine:** Right-click crystal pedestal for full **HP/Mana/Focus** restore, a **10-minute Wayshrine Blessing**, and `+50c` first-discovery reward (reusable daily).
- **🏚️ Sunken Arcane Ruin:** Surface ruins descending into a subterranean vault guarded by a live **Venom Floor Pressure-Plate Trap**.
- **🗿 Astral Monolith:** 12-block split floating obsidian monolith; right-click to challenge an **Astral Warden** Elite for a **Monolith Reliquary Chest** & `+120c`.

### 3. Custom Synthesized Audio (14 New `.ogg` SFX) & Boss Phase II Awakening 3D Aura
- Synthesized and registered **14 new `.ogg` sound effects** (dungeon doors, 4 theme-matched dungeon ambient stingers, Boss Phase 2 Awakening, and all World Event & Structure audio cues).
- **3D Boss Phase II Awakening (`LayerBossAwakening`):** Every Boss entering Phase II (`≤50%` HP) triggers a shockwave dome and manifests a counter-rotating **3D Dual Arcane Halo** + **4 rising orbital energy ribbons** in its signature element color.
- **Quest Pack v5:** Added 8 Living World progression quests + 3 Daily Bounties.

---

## v0.26.0 — Graphics/Performance Settings UI & Complete GuideBook Overhaul

- **In-Game `Config` Tab (`GuiClientSettings` + `client.json`):** Accessible directly on the Character Hub top bar (`[K]`):
  - **5 One-Click Presets:** `AUTO` (dynamic FPS governor targeting smooth 45–60+ FPS), `LOW`, `MEDIUM`, `HIGH`, `ULTRA`.
  - **Live FPS & VFX Frame Cost (`ms`) Telemetry** in the header.
  - **12 Real-Time Controls** (saved immediately, zero restart): VFX Density, Camera Shake (`0% / 50% / 100%`), Boss Phase II 3D Aura, 3D Damage Numbers, Dungeon Ambient Particles, Dungeon Ambient SFX, Power/Stamina HUD, Weapon Skill Bar, Ally HUD, Gate Map HUD position, Quick-Start Card, and Live VFX Profiler (F3). Full EN/VI bilingual support.
- **Complete GuideBook & Onboarding Overhaul:** Updated all core GuideBook chapters to match every system and added one-time contextual Onboarding hints for `Gate Key`, `Echo Vessel`, and `Abyssal Key`.

---

## v0.27.0 — Clan Fortress Defenses, Arcane Turrets & Tactical Ally Commands

- **Arcane Defense Turret (`undyingarcana:arcane_turret`, craftable or `260c`):**
  - Sculpted 4-tier 3D block model; **Right-Click** cycles 3 modes: **Arcane Beam** (`1.15×` armor-piercing), **Frost Nova** (`3.5b` Slowness II splash), and **Solar Flame** (`2.6b` burn burst).
  - LOS-verified smart targeting prioritizing Bandit Raiders & Base Core threats, zero friendly-fire, supercharged by Clan Base Core level & `Turret Conduit` upgrades (`4–12` linked turrets).
- **Clan Fortress Upgrades (`GuiShrine` Fortress Tab — 4 Permanent Tracks Lv 0 → III):**
  - **Aegis Ward:** Core Max HP `+25/50/80%`, siege damage taken `-15/28/40%`, passive out-of-siege regen.
  - **Turret Conduit:** Linked turrets gain `+20/40/65%` damage, `+3/6/9b` range, and faster fire rate.
  - **Garrison Armory:** Clan NPCs & Mercenaries gain `+25/50/80%` HP, `+20/40/65%` damage, and visual Diamond gear upgrades at Lv II–III.
  - **Sanctuary Hearth:** Passive in-base Fortress Aura (Regen I → Speed I + Mana/Focus regen → Strength I + Resistance I during Blood Moons & Raids).
  - **⚔ Call to Arms / Rally Defenders (`100` Treasury Coins, 3m CD, or `/clan rally`):** Recalls all living Guards/Archers/Healers to the Core, heals Core `+25%`, buffs allies (`Strength I + Absorption II 30s`), and repels hostiles.
- **Tactical Ally Stances (`Follow [F]` / `Guard [G]` / `Aggressive [A]`) & Upgraded `AllyHud`:** Command Mercenaries & Clan NPCs individually or group-wide (`/clan stance`); sleek dark-stone & antique-gold `AllyHud` tracks Clanmates, Allies, Mercenaries, following Clan NPCs, and active Boss Echoes with HP bars, distance & directional arrows (even solo).

---

## v0.28.0 — Ultimate Endgame Expansion: Astral Calamity, Elixirs & Relic Awakening

- **Hidden 3-Phase Cosmic Superboss — `Astral Calamity` (`1,400` base HP, `20` base Damage):**
  - Summoned via **`sigil_astral_calamity`** at night under the open Overworld sky (`4 Mythic Cores + End Crystal + 2 Shards + Nether Star + Abyssal Key`).
  - Bespoke 3D celestial silhouette (5-spire Star Crown, golden Halo Ring, animated Celestial Void Wings, Star-Mantle Cape) and 7 escalating cosmic moves across 3 phases (`100% / 66% / 33%`).
  - Guaranteed drops: **`2–3 Calamity Essences`**, `3 Mythic Cores`, `16–20 Shards`, S-Rank Gate Key, Abyssal Key, Nether Star, Blueprint, Tome & `240–300c`. Adds **Boss Bestiary #13** & **Boss Echo #13** (*Cosmic Starfall Nova*).
  - **Alternate Calamity Essence Route:** Clearing **Abyssal Tower Boss Floors `10, 15, 20...`** banks `+1 Calamity Essence` per Boss Floor.
- **4 Stackable 15-Minute Alchemical Elixirs (`ArcaneElixirs`, plus `-35%` 2-packs at Traveling Merchant):**
  - **Elixir of Titan's Blood (`elixir_titan`):** `-15%` damage taken, `+6` Max HP, Regen I, `+8` Stamina / 2s.
  - **Elixir of Astral Mind (`elixir_astral`):** `+25%` Magic/Spell damage, `-10%` cooldowns, `+14` Mana / 2s.
  - **Elixir of the Berserker (`elixir_fury`):** `+20%` Weapon/Melee damage, `+10%` Crit (`×1.5`), Speed I & Haste I.
  - **Elixir of Starlight Fortune (`elixir_fortune`):** `+30%` Soul Coins, `+30%` XP, Luck II & Night Vision.
- **Mythic Relic Awakening (`Relic Altar` Breakthrough Tab):**
  - **Tier I — Awakened (`✦`):** `1 Mythic Core + 5 Shards + 150c` → `+25%` Base Relic Stats, `+4 Max HP`, `+25 Max Mana`, `+3% All Dmg`.
  - **Tier II — Transcendent (`✦`):** `2 Cores + 10 Shards + 350c + 1 Calamity Essence` → `+55%` Base Relic Stats, `+8 Max HP`, `+60 Max Mana`, `+7% All Dmg`, `+5% Crit` (capped cleanly across 18 Relic slots at `+24 HP / +180 Mana / +25% Dmg / +15% Crit`).
- **Quest Pack v6 (`59` Quests):** Added 3 Endgame quests (*Alchemical Mastery*, *Mythic Relic Awakening*, *Beyond the Stars*).

---

## v0.29.0 — Blueprint Icon Overhaul & Ultimate Mythic Expansion

- **30 Bespoke Blueprint Icons (`32×32`):** Redesigned all **24 Legendary Blueprints** into royal-blue arcane engineering scrolls featuring each weapon's exact silhouette & elemental glow, plus **6 Imperial Purple & Gold Mythic Blueprints**.
- **6 Sculpted 3D Mythic Weapons (Tier Above Legendary — full Weapon Levels 1–10, Talents, Breakthrough, Domain Expansion & 6 Mythic Weapon Arts):**
  - **Astral Cleaver (`mythic_astral_blade` — Katana):** `+15%` Crit (`×1.55`), every 3rd hit calls a Starfall Beam AoE; Art: *Astral Severance*.
  - **Worldbreaker Maul (`mythic_worldbreaker` — Warhammer):** `+6%` target Max HP bonus damage (cap `24`), seismic launch AoE; Art: *Cataclysmic Quake*.
  - **Eclipse Scythe (`mythic_soul_reaper` — Halberd):** `18%` lifesteal, Wither III, kills trigger Soul Detonation AoE; Art: *Eclipse Harvest*.
  - **Starweaver Longbow (`mythic_celestial_bow` — Longbow, 3D pull states):** Hits summon 3 Starlight Bolts + `40%` ammo save; Art: *Celestial Barrage*.
  - **Sovereign's Astral Staff (`mythic_void_staff` — Staff):** `+35%` Spell Dmg, `-20%` Mana cost, spell hits echo Void AoE & restore `+8` Mana; Art: *Astral Singularity*.
  - **Hypernova Rail-Cannon (`mythic_nova_cannon` — Rail-Cannon):** `+2` Mag, `+35%` Plasma Dmg, `4.5b` blast radius, pierces 2 foes; Art: *Hypernova Orbital Strike*.
  - *Forging & Drops:* Mythic Blueprints drop from Astral Calamity (`100%`), Undying King (`40%`), Eclipse Boss (`35%`), and Abyssal Tower Floor 10+ (`50%`). Forged at the **Relic Altar** with `2 Mythic Cores + 1 Calamity Essence + 12 Shards`.
- **2 New Sculpted 3D Mythic Armor Sets (5 Total, `512×512` 4× textures & animated 3D geometry):**
  - **Shadow Sovereign (`mythic_assassin_*`):** Ascended from Assassin Diamond Armor; 4pc grants Speed II, `15%` Dodge → Invisibility + `+35%` Phantom Ambush, `+18%` Crit.
  - **Dawnforged Aegis (`mythic_paladin_*`):** Ascended from Guardian Diamond Armor; 4pc grants `+10 Max HP`, Fire/KB immunity, Ally Heal Aura (`1.5 HP / 4s`), and automatic low-HP **Absorption IV + Resistance II** shockwave shield (60s CD).
- **4 Craftable Mythic Artifacts/Tools & 4 Mythic Relics:**
  - **Starforged World-Breaker Pickaxe (`mythic_pickaxe`):** `6,000` durability, **3×3 mining** (Shift for 1×1) & **Auto-Smelt**.
  - **Aegis of Eternity (`mythic_aegis_talisman`):** Active `4s` Resistance IV + Absorption IV dome, debuff cleanse & knockback burst (45s CD).
  - **Astral Waystone Mirror (`mythic_rift_mirror`):** Reusable point-to-point dimension anchor & teleport (30s CD).
  - **Heart of the Cosmos (`mythic_heart_stone`):** Permanent `+2 Max HP & +20 Max Mana` consumable (up to 5× per player).
  - **4 Mythic Relics:** *Crown of the Astral Sovereign*, *Mantle of the Eclipse*, *Signet of Infinity*, and *Calamity Core Relic* (Active: 6-beam Astral Nova).

---

## v0.30.0 — The Grand Arcana Update: Boss Pantheon, Boss Trophies, Companions & 12 Enchantments

### 1. Boss Pantheon Gauntlet (4-Tier Boss Rush), 13 Boss Trophies & 4 Missing Boss Relics
- **Chalice of the Pantheon (`pantheon_chalice`, craftable or `250c`, OP command `/uapantheon <start 1-4|stop|best>`):**
  - **Shift + Right-Click** cycles Tiers **I–IV** (*Pantheon of the Wilds*, *Pantheon of Elements*, *Pantheon of Sovereigns*, and the 5-Boss *Pantheon of Calamity*).
  - **Right-Click** launches an escalating timed Boss Rush with Boss Bar tracking, `50%` HP + full Mana intermission heals, persistent **Best Clear Time** records, and guaranteed Boss Trophies, Arcane Enchanted Books, Calamity Essence & Mythic Blueprints.
- **13 Collectible 3D Boss Trophy Pedestals (`boss_trophy`):** Every Boss has a `30%` drop chance (guaranteed on Pantheon clear) for its 3D gilded obsidian pedestal. Placing one in your base or Clan Fortress renders a hovering rotating 3D Boss Sigil and radiates a tailored **16-block Sanctuary Aura** buff.
- **4 New Boss Legendary Relics (Completes All 13 Bosses → 26 Legendary/Mythic Relics Total):**
  - **Refractive Prism Shard (`mirror_shard`, Mirror Lich):** `+35` Max Mana, `+12%` Spell Dmg, `+8%` Reflect.
  - **Sanguine Goblet (`crimson_chalice`, Crimson Matriarch):** `+10%` Lifesteal, `+10%` Melee Dmg, `+4` Max HP.
  - **Tempest Pinion (`gale_crest`, Gale Sovereign):** `+16%` Move Speed, `+10%` Dodge, `+10%` Ranged Dmg.
  - **Radiant Halo (`seraph_halo`, Fallen Seraph):** `+8%` Crit Chance, `+15%` Boss Dmg, `+0.25 HP/s` Regen.

### 2. Arcane Mounts & Familiar Companions (Reusable, Zero Permadeath)
- **Spectral Steed (`spectral_steed_whistle`, craftable or `420c`):** Summons & auto-mounts an ethereal stallion with high speed & jump height, smooth **water & lava surface gliding**, and fire/fall immunity (vanishes cleanly 6s after dismount or on toggle).
- **Arcane Wisp Familiar (`wisp_lantern`, craftable or `380c`):** Invulnerable rotating 3D starlight crystal orbiting your shoulder — magnetically pulls items & XP within `8` blocks, grants Night Vision in dark areas, restores `+4 Mana / 2s`, and zaps nearby hostiles with Starlight Bolts (`6 dmg`).
- **Shadow Hound (`shadow_hound_charm`, craftable or `380c`):** `400 HP` shadow direwolf combat companion with zero friendly-fire, auto-assisting your targets, inflicting Wither and a `5s` **Hunter's Mark** (`+15%` owner damage taken). Retreats to the Umbral Veil for `30s` if defeated — charm is never lost.

### 3. 12 Custom Undying Arcana Enchantments (Native Forge Registration)
Available via **Enchanting Tables, Anvil Books, Boss Drops (`30%`), Pantheon Rewards, and Traveling Arcane Merchant (`-35%` deals)**:
- **Soulbound I** *(All gear)* — Keeps enchanted item safely on death.
- **Vampiric I–III** *(Weapons)* — Lifesteals `4% / 8% / 12%` of weapon damage dealt.
- **Giant Slayer I–III** *(Weapons)* — `+12% / 24% / 36%` bonus damage vs Bosses & high-HP mobs (`≥80 HP`).
- **Arcane Conduit I–III** *(Weapons)* — Restores `+3 / +6 / +9` Mana on every weapon hit.
- **Executioner I–III** *(Weapons)* — `+15% / 30% / 45%` bonus damage vs targets below `30% HP`.
- **Frostbite I–II** *(Weapons)* — Inflicts Slowness II–III & Weakness.
- **Thunderstrike I–II** *(Weapons)* — `10% / 20%` chance to arc chain lightning to 2 nearby foes.
- **Aegis Ward I–III** *(Armor)* — Reduces incoming magic & boss damage by `5% / 10% / 15%` per piece (cap `45%`).
- **Vitality I–III** *(Chestplate)* — `+4 / +8 / +12` Max HP.
- **Featherstride I–II** *(Boots)* — `+8% / 16%` Move Speed and `-40% / -80%` fall damage.
- **Swift Draw I–III** *(Bows)* — Faster bow draw & boosted arrow velocity.
- **Soul Harvester I–III** *(Weapons)* — `+15% / 30% / 45%` bonus Soul Coins & Skill XP from kills.
