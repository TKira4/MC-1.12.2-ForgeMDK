## Undying Arcana 0.20.0

Major expansion update (also includes everything from **0.19.0** if upgrading from 0.18.1). Server and clients must run the same version.

---

### Gate Dungeon Overhaul
- **Taller, Vaulted Architecture & 8-Theme Setpieces:** Standard rooms raised to `H = 8` with coffered ceilings and sculpted pillars; corridors now feature vaulted arch ribs; Boss Chambers expanded into grand `H = 12` vaulted arenas with a raised **Boss Dais** and four corner braziers. Each of the 8 themes (*Crypt, Legion Fort, Mutant Den, Mage Sanctum, Frost Vault, Inferno, Storm Spire, Void Rift*) now has distinct wall and corner setpieces.
- **8 Gate Mutators:** Every Gate rolls 1 mutator (Ranks E–C) or 2 mutators (Ranks B–S) — *Bloodlust, Arcane Surge, Volatile, Gilded Hoard, Ironclad, Swift Hunt, Vampiric, Glass Cannon* — multiplying Soul Coin payouts and bonus chest rolls by **+15% to +75%**.
- **12 Roguelike Run Boons:** Clearing Elite/Mini-Boss rooms or activating the **Sanctuary Boon Pedestal** in Rest Rooms opens a 3-card Boon picker (click or keys `1–3`). Stack run-only blessings such as *Executioner's Edge, Tempest Strikes, Siphoning Aura, Arcane Overclock, Aegis Ward, Relentless Crit, Frostbite Pulse, Phoenix Ember* (once-per-run cheat death), *Fortune's Favor, Titan's Poise, Windwalker*, and *Arcane Reservoir*.
- **New Room Mechanics:**
  - **Rift Crystal Shield (Rank C+ Elite & Mini-Boss):** Floating Rift Crystals shield the room guardian (-55% damage taken). Shattering all crystals triggers **SHIELD BREAK!** and staggers the guardian for 3 seconds.
  - **Cursed Altar Gamble (Treasure Rooms):** Optionally right-click the glowing red Cursed Altar after clearing a Treasure Room to summon an elite ambush in exchange for a bonus **Cursed Vault** chest (Relic Shards, Uncut Gems, and a chance for a Mythic Core or Relic).
- **JourneyMap-Safe Gate Schematic HUD:** Live vector room-graph map, timer, active Mutators, and active Boons displayed in the **Top-Left** corner (never overlaps JourneyMap/Xaero's Minimap in the Top-Right). Press **`O`** (rebindable) to cycle `Top-Left → Bottom-Left → Compact → Hidden`.

### Custom RPG Boss Bar & 12-Boss Bestiary
- **Dark-Gold RPG Boss Bar:** Replaces the vanilla boss bar for all 11 regional/endgame bosses and adds a dedicated bar for the Zombie Warlord — featuring a smooth trailing damage bar, exact HP readout, **Phase I / II / III** badges, a live **3-pip Posture / Stagger meter** (flashing `STAGGERED +45% DMG` on break), and pulsing **UNBLOCKABLE ATTACK** and **DOMAIN EXPANSION** warnings.
- **Boss Bestiary:** New Character Hub tab tracking kill counts across all **12 bosses**, complete with biome/time summoning conditions, Sigil recipes, combat tips, and hoverable drop tables.

### Combat Juice & Gear Comparison
- **3D Floating Damage Numbers & Callouts:** Element-colored damage numbers pop in 3D space with enlarged golden **CRIT!** bursts, green heals, and floating **PARRY!**, **DODGE!**, **RIPOSTE!**, **STAGGER!**, and **SHIELD BREAK!** callouts.
- **Gear Comparison Tooltips:** Hovering weapons or armor automatically adds a compact **`vs Equipped`** section showing green/red deltas for base damage/armor, all 14 mod gear stats (including affixes & jewels), and socket count.

### Unified Character Hub & UI Polish
- **Shared Character Hub Bar:** One-click top navigation strip (`Stats` · `Quests` · `Weapon` · `Elements` · `Martial` · `Domain` · `Bestiary` · `Guide`) across all progression screens in the classic stone-and-gold `UiKit` style, with emerald notification pips for unspent stat points, ready quests, and available weapon talents. All original hotkeys remain unchanged.
- **Weapon Talents & Martial/Forms Polish:** Expanded `Weapon Talents` screen with a clean empty-state guide when not holding a levelable weapon, plus 1-click toggle between `Martial Arts` and `Beast Forms`.

### Optional JEI Integration (Soft Dependency)
- Works seamlessly with or without JEI installed. When JEI is present, adds **5 custom recipe categories** with full block catalysts (`U` / `R`): **Cooking Pot**, **Jeweler's Bench**, **Relic Altar**, **Soul Exchange**, and **Boss Summoning & Drops**.

---

### Also Included from 0.19.0
- **Quest System V3 & Onboarding:** Overhauled 2-pane Quest Journal (`[U]`) with 8 progressive Chapters (48 Core Quests) and level-scaled Daily Bounties with Free/Coin Reroll, Chapter Milestones, 1-click Claim All, and a Quick Start Guide card for early levels (auto-hidden inside Gates).
- **Domain Expansion 2.0:** 10 distinct Innate 3D Realms tied to weapon/element/martial/form masteries with custom 3D centerpiece props, bespoke domain erection VFX, skyboxes, boss domains, and domain clashes.
- **Weapon Skill Animations, SFX & Mastery Ultimates:** Dedicated wind-up/charge/strike animations and custom sound effects for weapon arts, plus cinematic **Weapon Mastery Ultimates** usable at max weapon mastery inside an active Domain Expansion.
- **Armory, Crossbow, Legendary & Mythic Visual Overhaul:** Reworked weapon models, dedicated loaded/unloaded crossbow states, upgraded Legendary weapon and Mythic armor visuals, and an interactive **Relic Altar UI** on right-click.
- **Fixes & Polish:** Reduced jarring first-person camera shake on normal attacks, restricted spell circles strictly to magic casts (not weapon skills), and fixed equipment stat tooltips/effects.
