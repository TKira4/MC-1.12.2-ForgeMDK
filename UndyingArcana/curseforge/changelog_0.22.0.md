# Undying Arcana v0.22.0 — Gate Architecture Overhaul, Domain Sanctuary & Endgame Expansion

## Highlights

### 1. Domain Sanctuary UI v2 & Relic Altar Weapon Breakthrough
- **Redesigned `GuiDomain` (Sanctuary UI):** Replaced the cramped 5-Law / Weave grid with a clean, airy `UiKit` layout featuring a **Top 10-Realm Weapon Icon Ribbon**, a **live rotating 3D `.uam` Monument showcase**, 4 slim stat bars, a tinted **World Physics** callout, 3 unified **Innate Authority** bullets, and a `I ── II ── III` Breakthrough progress rail.
- **Physical Weapon Breakthrough at the Relic Altar (`GuiForge` Tab 5 — `Breakthrough`):**
  - **Tier I (`Awakened`):** Default upon reaching Weapon Lv 10 / Max Mastery.
  - **Tier II (`Ascended`):** Costs `2 Mythic Cores + 6 Relic Shards + 200 Soul Coins` → grants **permanent `+10%` weapon damage** (`✦ Ascended` tooltip) and upgrades the linked Domain to **Tier II** (`+3` radius, `+2s` duration, `-8s` cooldown, `+15%` Clash Power, stronger `ElementalWorld` physics).
  - **Tier III (`Sovereign`):** Costs `4 Mythic Cores + 12 Relic Shards + 500 Soul Coins + ≥ 3 Boss kills` → grants **permanent `+20%` weapon damage** (`✦ Sovereign` tooltip) and upgrades the linked Domain to **Tier III** (`+5` radius, `+4s` duration, `-14s` cooldown, `+25%` Clash Power, full `ElementalWorld` physics).
- **10-Realm Unified Innate Effects & Realistic `ElementalWorld` Physics:** Merged the signature rules of the old 5 Laws cleanly into each of the 10 Innate Realms and wired real environmental physics via `ElementalWorld` (Shatter Bursts & flash-frozen water in Frost, projectile stasis/reflection in Astral Orrery, sustained burning aftermath & chain detonation in Ashen Forge, wet/metal-armor electro-conduction in Astral Tempest, shared pain & undead smiting in Fallen Seraph, inverted gravity & crash slams in Emerald Zephyrs, tectonic sundering in Atlas Monolith, corrosive clouds & 18% lifesteal in Blighted Silk, glowing prey marks & stamina refund in Silver Eclipse, and sure-hit spatial cleaves in Undying Sovereign).

### 2. Interactive High-Stakes Domain Clash 2.0 & Active Domain HUD
- **Active Tug-of-War Combat Clash:** Colliding Player and Boss Domains now open a high-stakes interactive Clash!
  - Press **`[Y]` Clash Surge** (`20 Mana + 15 Stamina`, `0.5s` CD) to push **`+10%`**.
  - Land attacks/skills on the Boss for **`+4%..+7%`**; execute a **Perfect Parry** against the Boss for a massive **`+18%`** surge! Taking Boss hits pulls **`-8%`**.
- **High-Stakes Outcomes:**
  - **Victory:** Shatters the Boss Domain, deals an instant **`10%` Boss Max HP** armor-piercing Arcane Backlash, stuns the Boss for **`5s`**, and expands your Domain (`+3` radius, `+6s`).
  - **Defeat:** Shatters your Domain, doubles Domain cooldown, inflicts **Arcane Backlash (`-20%` Max HP, non-lethal min 2 HP)** and **`6s` Spell Silence**.
- **3D Spatial Fissure Wall & HUDs:** Renders a live shifting 3D two-color fissure curtain + crackling lightning arcs between colliding domains, an interactive Clash Tug-of-War HUD, and a sleek non-intrusive Active Domain timer pill.

### 3. Boss Echoes via `Echo Vessel`
- Craft an **`Echo Vessel`** (`4 Relic Shards + 1 Mythic Core + 4 Obsidian`, or purchase at the Soul Exchange Shop for `120 Soul Coins`).
- Defeating any of the **12 Bestiary Bosses** automatically unlocks and upgrades their spectral **Boss Echo**:
  - **1 kill → Tier I** (`25s`, `45%` HP, `75s` CD)
  - **3 kills → Tier II** (`32s`, `65%` HP, `+30%` dmg, `68s` CD)
  - **6 kills → Tier III Sovereign** (`40s`, `85%` HP, `+55%` dmg, `60s` CD)
- **Right-Click (`60 Mana`)** summons **1 active spectral Boss Echo** (`EntityBossEcho` with translucent elemental `RenderBossEcho`, zero friendly-fire, and **12 bespoke signature mini-abilities**).
- **Shift + Right-Click** or click **`[BIND ECHO]`** in the **Boss Bestiary** to switch your bound Boss.

### 4. Endless Abyssal Tower via `Abyssal Key`
- Craft an **`Abyssal Key`** (`1 Gate Key + 2 Mythic Cores + 4 Relic Shards + 2 Eyes of Ender`), purchase in the Shop (`350 Soul Coins`), or loot from **S-Rank Gate reward chests (`25%` chance)**.
- **8 Non-Flat Room Architectures + 23-Block Boss Cathedral:** Every floor cycles across all 8 sculpted multi-level room styles (`Octagonal Rotunda`, `Amphitheater`, `Chasm Bridge`, `Two-Story Nave`, `Split Canyon`, `Temple Ziggurat`, `Vaulted Cloister`, `Suspension Arena`), culminating in a **Boss Cathedral every 5th floor** (`Floor 5, 10, 15...`).
- **Permanent 5-Floor Checkpoints:** Clearing each Boss Floor unlocks a permanent starting Checkpoint (`Floor 6, 11, 16...`). **Shift + Right-Click `Abyssal Key`** to select your starting Checkpoint — skipping floors automatically grants **Starter Roguelike Boons** (`1` per 5 floors skipped, max `3`).
- **Risk/Reward Banking:** Each cleared floor banks escalating `Soul Coins`, `Relic Shards`, and `Mythic Cores` + spawns a **Sanctuary Fountain** (full heal + Boon choice), a **North Gold Ascend Pad** (`/uagate ascend`), and a **South Emerald Extract Pad** (`/uagate leave`) to extract with **100% banked loot**. Falling inside the Tower keeps **100% of your gear & XP safely** and salvages **50% of your banked loot**, while tracking your best floor on the `za_lb_tower` scoreboard!
- Added op/test command `/uagate tower [floor]` and `/uagate ascend`.

### 5. 3D Overworld Gate Archway & 8-Style Multi-Level Gate Dungeon Overhaul (Included in 0.22.0)
- Replaced flat Overworld portals with sculpted 3D **Gate Archways** (`gate_archway.uam`), strictly arch-clipped Rift magic circles (zero frame spillover), animated hinged **3D double dungeon doors** (`gate_door_wing.uam`), **3D Sanctuary Fountains**, **3D Cursed Altars**, **3D Dungeon Braziers**, 20 custom dark-fantasy `16×16` textures, and 8 non-repeating non-flat room architectures per Gate run.

### 6. Hybrid Vietnamese Localization (`vi_vn.lang`)
- Added full `vi_vn.lang` localization with 100% key parity alongside `en_us.lang` (retaining iconic English RPG proper nouns such as *Domain Expansion*, *Frost Lich*, *Gate Key*, *Echo Vessel*, *Abyssal Key*, *Relic Altar*, and *Soul Coin*, while translating descriptions, equipment types, categories, and keybindings cleanly into Vietnamese).
