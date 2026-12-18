# Undying Arcana v0.27.0 — Clan Fortress Defenses, Arcane Turrets & Tactical Ally Commands

## Arcane Defense Turrets (`undyingarcana:arcane_turret`)
- Added craftable & purchasable (`260 Soul Coins`) **Arcane Defense Turret** with a sculpted 4-tier obsidian, gold & crystal 3D block model and dedicated pixel-art textures.
- **3 Elemental Defense Modes (Right-Click to cycle):**
  - **Arcane Beam:** High single-target armor-piercing violet beam (`1.15x` dmg).
  - **Frost Nova:** Cyan impact + `3.5`-block splash applying **Slowness II** to stall Blood Moon hordes & Bandit Raiders.
  - **Solar Flame:** Ignites invaders (`5s`) with a fiery burst (`2.6`-block splash).
- **Smart Targeting:** Line-of-sight verified, prioritizes Bandit Raiders and threats closest to the Base Core, zero friendly-fire.
- **Clan Synergy:** Supercharged inside a Clan Base by Base Core level & `Turret Conduit` upgrades (up to `4–12` linked turrets based on Core level `1–5`).

## Clan Fortress Upgrades & Rally Defenders (`GuiShrine` Fortress Tab)
- Added a dedicated **`Fortress`** tab to the Base Core UI (`GuiShrine`) with **4 permanent Clan Treasury upgrade tracks (Lv 0 → III):**
  - **Aegis Ward:** Base Core Max HP `+25% / +50% / +80%`, siege damage taken `-15% / -28% / -40%`, plus passive out-of-siege Core HP regeneration.
  - **Turret Conduit:** Empower all linked Arcane Turrets (`+20% / +40% / +65%` damage, `+3 / +6 / +9` block range, faster fire rate).
  - **Garrison Armory:** Empower Clan Guards, Archers, Healers & hired Mercenaries inside the base (`+25% / +50% / +80%` HP, `+20% / +40% / +65%` damage, plus visual Diamond armor/sword upgrades at Lv II–III!).
  - **Sanctuary Hearth:** Passive in-base Fortress Aura for clanmates & allies (**Regeneration I** at Lv I, **Speed I + Mana/Focus recovery** at Lv II, **Strength I + Resistance I during Blood Moons & Bandit Raids** at Lv III).
- **⚔ Call to Arms / Rally Defenders (`100` Treasury Coins, 3m CD, or `/clan rally`):** Instantly recalls all living Guards, Archers & Healers to the Base Core, heals Core `+25%` HP, buffs nearby allies (`Strength I + Absorption II 30s`), and repels hostiles with an arcane shockwave dome.

## Tactical Ally Stance Commands & Sleek Companions HUD
- **3 Tactical Stances (`Follow [F]` / `Guard [G]` / `Aggressive [A]`):**
  - **Mercenaries:** Right-click cycles stance (`Guard` anchors them at their current post!); **Sneak + Right-Click** extends contract without accidental coin spend.
  - **Clan Guards, Archers & Healers:** Right-click in-world, click individual `[F]/[G]/[A]` buttons or **"All: Follow / Guard / Aggressive"** on `GuiShrine` NPCs tab, or use **`/clan stance <follow|guard|aggressive>`** to command both Mercenaries & Clan NPCs at once! Following Guards/Archers/Healers accompany you on expeditions and teleport cleanly if far behind.
- **Upgraded `AllyHud`:** Dark-stone & antique-gold `UiKit` card displaying online Clanmates `[C]`, Allies `[A]`, hired Mercenaries `[M]`, following Clan NPCs `[N]`, and active Boss Echoes `[E]` with stance badges, smooth HP bars, distance, and directional arrows (even in solo play!).
