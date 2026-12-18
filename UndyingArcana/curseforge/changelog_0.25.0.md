# Undying Arcana v0.25.0 — World Events Expansion, Exploration Structures, Custom Audio & Boss Awakening

## 3 New Living Overworld World Events (5 Total · Lively 1–2 Day Cadence)
- **☄️ Meteor Fall (`/uaevent meteor`):** A blazing Astral Meteorite crashes nearby with sky meteor VFX, shockwave & custom impact audio, forming a non-griefing obsidian/magma crater guarded by 4 Starfall Guardians. Defeat all Guardians to unseal the glowing **Starfall Core**, then right-click to claim **`1–2 Mythic Cores`**, **`5–9 Relic Shards`**, **`4–8 Diamonds`**, **1 Rare Gem**, and **`+160 Soul Coins`**.
- **🌑 Abyssal Eclipse (`/uaevent eclipse`):** Summons a **Roaming Eclipse Sovereign** (selected from 6 Bestiary Bosses with escort Wraiths) tracked on a crimson Eclipse Boss Bar for 4 minutes. Vanquishing the Sovereign awards **`+300 Soul Coins`**, **`2 Mythic Cores`**, a **High-Rank Gate Key (B–S)**, and an **Epic/Mythic Quality 3–4 Relic**.
- **🔷 Arcane Obelisk Trial (`/uaevent obelisk`):** Raises a glowing Runic Trial Obelisk in the Overworld. Right-click its core to ignite an escalating **3-Wave Combat Gauntlet** (Vanguard → Evokers & Wraiths → Champion Obelisk Guardian + Sentinels) for an **Obelisk Reliquary Chest** (`1 Mythic Core`, `6 Relic Shards`, Quality 3–4 Relic, Arcane Scroll/Martial Manual) and **`+200 Soul Coins`**.
- **Lively 1–2 Day Rotation:** Overworld World Events now trigger naturally every **1–2 days** (daytime: Merchant / Obelisk / Meteor; evening: Rift Storm / Eclipse) with anti-repeat rotation and zero Blood Moon collision.

## 3 New Overworld Exploration Structures (`/uastruct`)
- **⛩️ Ancient Wayshrine (`/uastruct wayshrine`):** Interactive quartz & sea-lantern temple pavilion. Right-clicking its crystal pedestal fully restores **HP / Mana / Focus**, grants a **10-minute Wayshrine Blessing** (Windstrider Grace, Bastion Aegis, Arcane Flow, or Sunforged Might), and awards **`+50 Soul Coins`** on first discovery (reusable daily).
- **🏚️ Sunken Arcane Ruin (`/uastruct ruin`):** Weathered mossy surface ruins with descending stone stairs into a subterranean treasure vault protected by a live **Venom Floor Pressure-Plate Trap** and an Ancient Ruin Vault Chest (Relic Shards, Rolled Relic, Gate Key chance, Soul Coins).
- **🗿 Astral Monolith (`/uastruct monolith`):** Towering 12-block split floating obsidian & purpur monolith surrounded by 4 hovering corner rune shards. Right-clicking its core awakens an **Astral Warden** Elite trial; defeating it unseals a **Monolith Reliquary Chest** (`1 Mythic Core`, `4–6 Relic Shards`, Quality 3 Relic, Arcane Scroll/Manual) + **`+120 Soul Coins`**.

## Custom Synthesized Audio (14 New `.ogg` SFX) & Boss Phase II Awakening 3D Aura
- **14 New `.ogg` Sound Effects** synthesized in `tools/gen_sounds.py` & registered in `ModSounds.java` / `sounds.json`:
  - Dungeon hinged doors (`gate_door_open`, `gate_door_close`), 4 theme-matched dungeon ambient stingers (`ambient_crypt`, `ambient_inferno`, `ambient_frost`, `ambient_void` wired into `GateAtmosphereClient`), Boss Phase 2 Awakening (`boss_awaken`), and dedicated World Event & Structure SFX (`rift_storm_start`, `rift_spire_break`, `merchant_bell`, `meteor_impact`, `eclipse_horn`, `obelisk_chime`, `wayshrine_bless`).
- **3D Boss Phase II Awakening Aura (`LayerBossAwakening`):** All 12 Bestiary Bosses now unleash a dramatic shockwave dome (`boss_awaken` SFX) and manifest a counter-rotating **3D Dual Arcane Halo** + **4 rising orbital energy ribbons** color-coded to their signature element upon entering Phase II (`<= 50%` HP).

## Integrated Living World Quests (Quest Pack v5)
- Expanded Chapter V (**V. Living World, Gates & Events**) with **8 new progression quests** covering every new structure & World Event (Wayshrine, Sunken Ruin, Astral Monolith, Traveling Merchant, Rift Storm, Meteor Fall, Obelisk Trial, Abyssal Eclipse) plus **3 new Daily Bounties** (auto-upgraded cleanly via `PACK_VERSION = 5`).
