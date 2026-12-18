# Undying Arcana v0.29.0 — Blueprint Icon Overhaul & Ultimate Mythic Expansion

## 30 Bespoke Blueprint Icons (32x32)
- Redesigned all **24 Legendary Blueprint icons** (`blueprint_*.png`) from generic gray sheets into distinct **royal-blue technical arcane blueprint scrolls** featuring the exact weapon silhouette & signature elemental glow of every single weapon (Katana, Warhammer, Battleaxe, Rapier, Longsword, Greatsword, Halberd, Dagger, 5 Bows, 7 Elemental Staves, and Pistol/Shotgun/Sniper/Cannon).
- Added **6 Imperial Purple & Gold Mythic Blueprint icons** (`blueprint_mythic_*.png`) with a 4-point Mythic star crest.

## 6 Sculpted 3D Mythic Weapons (Tier Above Legendary)
- Built 6 bespoke 3D sculpted Mythic Weapons with custom 128x128 PBR material atlases (`mythic_mat_*.png`), Weapon Levels 1–10, Talents, Breakthrough, Domain Expansion, **6 unique Mythic Weapon Arts** (`LegendArts.java`), and high-impact passives (`MythicItems.java`):
  - **Astral Cleaver (`mythic_astral_blade` — Mythic Katana):** `+15%` Crit (`x1.55`), every 3rd hit calls a **Starfall Beam** AoE; Art: *Astral Severance*.
  - **Worldbreaker Maul (`mythic_worldbreaker` — Mythic Warhammer):** `+6%` target Max HP bonus damage (cap `24`), seismic launch AoE; Art: *Cataclysmic Quake*.
  - **Eclipse Scythe (`mythic_soul_reaper` — Mythic Halberd):** `18%` lifesteal, Wither III, kills trigger **Soul Detonation** AoE; Art: *Eclipse Harvest*.
  - **Starweaver Longbow (`mythic_celestial_bow` — Mythic Longbow, 3D pull states):** Arrow hits summon **3 Starlight Bolts** from the sky + `40%` ammo save; Art: *Celestial Barrage*.
  - **Sovereign's Astral Staff (`mythic_void_staff` — Mythic Arcane Staff):** `+35%` Spell Dmg, `-20%` Mana cost, spell hits echo Void AoE & restore `+8` Mana; Art: *Astral Singularity*.
  - **Hypernova Rail-Cannon (`mythic_nova_cannon` — Mythic Rail-Cannon):** `+2` Mag, `+35%` Plasma Dmg, `4.5`-block blast radius, pierces 2 foes + plasma beam VFX; Art: *Hypernova Orbital Strike*.
- **Forging & Drops:** Mythic Blueprints drop from **Astral Calamity (100%)**, **Undying King (40%)**, **Abyssal Eclipse Boss (35%)**, and **Abyssal Tower Floor 10+ extraction (50%)**. Right-click a **Relic Altar** holding a Mythic Blueprint with `2 Mythic Cores + 1 Calamity Essence + 12 Relic Shards` to forge!

## 2 New Sculpted 3D Mythic Armor Sets (5 Total)
- Generated full 4x High-DPI `512x512` armor textures, `64x64` RPG item icons, and animated 3D `MythicArmorGeometry` parts:
  - **Shadow Sovereign (`mythic_assassin_*` — ascended from Assassin Diamond Armor):** 4pc grants Speed II, `15%` Dodge -> Invisibility + `+35%` Ambush Phantom Strike, `+18%` Crit Chance.
  - **Dawnforged Aegis (`mythic_paladin_*` — ascended from Guardian Diamond Armor):** 4pc grants `+10 Max HP`, Fire & Knockback immunity, `1.5 HP / 4s` Ally Healing Aura, and automatic low-HP **Absorption IV + Resistance II** shockwave shield (60s CD).

## 4 Craftable Mythic Artifacts & Tools + 4 Mythic Relics
- **Starforged World-Breaker Pickaxe (`mythic_pickaxe`):** `6,000` durability, **3x3 area mining** (Shift for 1x1), and built-in **Auto-Smelt**.
- **Aegis of Eternity (`mythic_aegis_talisman`):** Active `4s` Resistance IV + Absorption IV invulnerability dome, full debuff cleanse, and 7-block knockback shockwave (45s CD).
- **Astral Waystone Mirror (`mythic_rift_mirror`):** Reusable point-to-point dimension anchor & instant teleport (Shift+Right-Click to anchor, Right-Click to warp, 30s CD).
- **Heart of the Cosmos (`mythic_heart_stone`):** Permanent upgrade consumable (up to 5x per player): `+2` Max HP & `+20` Max Mana per stone (max `+10 HP / +100 Mana`).
- **4 Mythic Relics (drop from Astral Calamity or craftable with Calamity Essence):** **Crown of the Astral Sovereign**, **Mantle of the Eclipse**, **Signet of Infinity**, and **Calamity Core Relic** (Active: 6-beam Astral Nova).
