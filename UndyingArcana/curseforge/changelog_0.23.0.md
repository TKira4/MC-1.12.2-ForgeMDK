# Undying Arcana v0.23.0 — Gate Dungeon Traps, Puzzles & Exploration Overhaul

## Highlights

### 1. Three Distinct Non-Combat Trap Room Mechanics (No Repeats Per Run)
- **Flame Rune Gauntlet (`TRAP_FLAME_GRID`):** Dodging telegraphed `3×3` floor rune eruptions to step on the central Golden Disarm Plate.
- **Arcane Laser Gauntlet (`TRAP_LASER_SWEEP` — NEW):** A pulsing central Crystal Obelisk sweeps twin rotating arcane beams across the arena; beams are physically blocked by the 4 stone cover pillars and can be jumped over! Duck behind cover and pull **both opposite corner disarm levers** to shut down the obelisk and claim a guaranteed reward chest.
- **Crumbling Abyss Crossing (`TRAP_COLLAPSE_RUN` — NEW):** Sprint across a floating `9×9` grid of Cracked Stone Bricks over a glowing abyss — stepped tiles spark and collapse `0.9s` later (reforming after `5s`). Activate **both opposite corner Gold Seals** to solidify the room and claim a guaranteed chest! Falling triggers a safe wind updraft rescue back to the entrance rim (no softlocks).

### 2. Four Distinct Puzzle Room Mechanics (100% Solvable in Survival — No Special Spells Required)
- **Astral Chime Pillars (`PUZ_SIMON_PILLARS`):** Classic 4-pillar Simon Says memory sequence with chimes and light columns.
- **Runic Alignment Grid (`PUZ_LIGHTS_OUT` — NEW):** A `3×3` floor grid of clickable Runic Pads — right-clicking toggles the pad and its orthogonal neighbors. Mathematically generated from the solved state (`2–3` moves) so every board is 100% guaranteed solvable, complete with a **Reset Lever** on the corner pillar.
- **Sky-Step Ascent (`PUZ_STEPPING_STONES` — NEW):** A tall glowing cavern with a perimeter rim walkway and a clockwise spiral of floating stepped stone islands rising up to an elevated **Golden Crown Beacon (`+5` blocks)**. Falling gently updrafts you back to the rim with zero damage!
- **Memory Rune Pairs (`PUZ_RUNE_PAIRS` — NEW):** Six veiled obsidian plinths hiding **3 Elemental Gem Pairs** (`Emerald`, `Lapis`, `Gold`). Right-click plinths to reveal & pair all 3 colors — every 3rd mismatch wakes a small guardian pair to keep tension high.

### 3. New Non-Combat Discovery & Event Rooms
- **Mysterious Peddler Alcove (`MERCHANT` — NEW):** A cozy, completely safe side-branch room (shown as **`P`** in teal on the Gate HUD minimap) featuring **3 glowing trade pedestals** where you can spend `Soul Coins` mid-run:
  - **Red Pedestal (`40 Soul Coins`):** *Crimson Elixir* — Full Health/Mana/Stamina restore + `Absorption II` & `Strength I` (`3 min`).
  - **Cyan Pedestal (`90 Soul Coins`):** *Arcane Boon* — Opens the Roguelike Boon selector for an extra run blessing!
  - **Gold Pedestal (`150 Soul Coins`):** *Mystery Relic Cache* — High-quality rolled Relic or `4 Relic Shards`.
- **Hidden Cracked Secret Wall Alcoves (NEW):** On `65%` of Gate runs, one Combat/Rest room hides a subtly marked **Cracked Secret Seal** on an unused outer wall (whispering faint golden rune sparks when approached). Right-clicking it dissolves the illusory wall and reveals a **Secret Vault Chest** (`+1` rank loot rolls, Relic Shards, and bonus Soul Coins)!
