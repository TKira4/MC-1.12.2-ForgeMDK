# Undying Arcana v0.24.0 — Living Overworld Structures & World Events

## Overworld Structures Overhaul
- **Bandit Camps (`L1`–`L3`) Architectural Overhaul:**
  - Replaced bare tents and campfires with a full spiked timber palisade perimeter, fortified southern gateway arch with torches & banners, cobblestone-rimmed hearth with seating & field forge (cauldron / anvil), sculpted **Command Pavilion**, peaked raider tent, and an iron-bar **Captive Cage** hinting at the mercenary freed when the Bandit Chief falls.
  - **Level 2–3 Camps** now feature a climbable 3×3 timber **Watchtower** with battlements; **Level 3 Champion Stockades** add a flaming roof signal brazier and a hidden **Bonus Supply Chest** tucked beneath the watchtower stilts (with Relic Shards & Soul Coins).
- **All 4 Faction Lairs Rebuilt:**
  - **Undying Sanctum (`Cult`):** Sunken circular obsidian/nether-brick ritual amphitheater with an inlaid glowing crimson rune ring, 4 towering diagonal bone/obsidian flaming obelisks, a ruined gothic arch framing the vault chest, and central Blood Altar.
  - **Legion Fort (`Bone Legion`):** Crenellated 13×13 stone-brick bastion with 4 flaming bone-crested corner watch turrets, an arched portcullis southern gatehouse, field armory props, and a red-carpeted Commander's Shrine.
  - **Mutant Den (`Mutants`):** Organic vaulted mossy-stone & dark-oak root cavern mound framed by a giant **Bone Ribcage Archway**, glowing lime toxic floor pits, hanging cobwebs, and bone nest.
  - **Renegade Tower (`Rogue Mages`):** Dramatic 3-story sculpted Gothic Wizard Spire with corner buttresses, lancet stained-glass windows, arcane library & second-floor summoner study, overhanging corbelled battlement deck, 4 sea-lantern spire pinnacles, and a floating **Arcane Astrarium Halo** crowning the roof arena.

## 2 Living Overworld World Events (`/uaevent`)
- **⚡ Rift Storm (3 Rift Spires · 3-Minute Timer):**
  - Erupts naturally in the Overworld (or via `/uaevent rift`), raising **3 Sculpted Obsidian & Purpur Rift Spires** in a triangle, each crowned by an Ender Crystal firing converging energy beams into the sky vortex above the storm center.
  - Tracks progress live via a purple **Rift Storm Boss Bar** (`X/3 Spires · MM:SS`), triggers non-griefing purple lightning strikes & spawns Rift Defenders (`Wraiths`, `Arcanists`, and Elites).
  - Melee, ranged, and spell attacks shatter spires cleanly without terrain craters.
  - **Quelling all 3 Spires in time** dissolves the temporary spires, awards **`+180 Soul Coins`** to nearby participants, and unlocks a glowing **Rift Vault Chest** at the storm center (`1–2 Mythic Cores`, `6–10 Relic Shards`, a Rank `C–A` Gate Key, and high-tier faction loot).
- **✦ Traveling Arcane Merchant (`EntityArcaneMerchant` + `GuiTravelMerchant`):**
  - Pitches a glowing temporary purple-and-gold lantern awning in the Overworld for 5 minutes (or via `/uaevent merchant`), broadcasting his coordinates with a golden bell chime.
  - Invulnerable wandering merchant rendered with a sculpted geo model & golden aura; right-click opens a sleek dark-stone & antique-gold **2×2 Showcase UI** (`GuiTravelMerchant`) with **4 rotating discounted rare deals** (Gate Keys Rank C–S, Abyssal Key, Echo Vessel, Mythic Core, Relic Shards ×6, Quality 3–4 Relics, Rare Gems, Arcane Scrolls, and Martial Manuals — 1 claim per player per visit, full hoverable tooltips).
  - Cleanly vanishes and dissolves his temporary lantern camp when time expires.

## Commands & Localization
- Added OP command `/uaevent rift | merchant | status | stop` with tab completion.
- Synced `en_us.lang` and `vi_vn.lang` (`515/515` keys, `0` drift).
