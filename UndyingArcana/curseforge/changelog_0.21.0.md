## Undying Arcana 0.21.0

Performance, elemental realism, and sustained explosion update. Server and clients must run the same version.

---

### Realistic Elemental World Interactions
All 8 magic elements now interact naturally with blocks, liquids, weather, and entities across bolts, beams, walls, impacts, arts, constructs, and ultimates. All world block changes strictly respect `/gamerule uaSpellGrief`, Adventure mode, and Clan Base protection, and are disabled inside Gate Dungeons (never touching chests, TileEntities, bedrock, obsidian, portals, or farmland/crops):
- **Fire:** Ignites flammable surfaces (wood, leaves, wool, grass), primes live **TNT**, melts ice and snow into water/air with steam hiss, and sizzles with scalding steam on water contact.
- **Ice:** Freezes surface water into melting **Frosted Ice**, dusts light snow layers, extinguishes fires and burning entities, and cools surface lava into cobblestone/obsidian.
- **Lightning:** Conducts electricity across water and rain to arc between wet enemies, primes **TNT**, supercharges nearby **Creepers**, and sparks flammable blocks at strike centers.
- **Wind:** Extinguishes fires, clears cobwebs and wild foliage (dropping items cleanly), scatters loose drops, and deflects incoming enemy projectiles.
- **Earth:** Shatters fragile blocks (glass, panes, ice, snow, cobwebs), cracks stone bricks and scuffs grass into coarse dirt on heavy slams, and staggers grounded enemies.
- **Shadow:** Snuffs nearby fires and torches (dropping torches safely) while blanketing enemies in darkness and weakness.
- **Holy:** Extinguishes fire and cleanses Poison, Wither, and Blindness on nearby players/allies while igniting and illuminating Undead.
- **Poison:** Withers wild grass, flowers, and vines while applying corrosive weakness and armor sunder on heavy blasts.

### Sustained Explosion Aftermath
Multi-second explosions and lingering spell blasts now continue dealing decaying elemental damage, refreshing elemental statuses (burning, chilling/freezing, shocking, poisoning, blinding, radiant smite, stagger), and pulsing environmental effects for their **entire** visual duration:
- **Grimoire Ultimates:** Common Ultimate dome (**6s** aftermath), **Sun Core** (**5s** raging solar collapse + ground ignition on every solar beam), **Ice Age** (continuous frostbite before shatter), **Earthquake** (aftershock tremor), **Judgement** (consecrated radiant field), **Eye of the Storm**, **Eclipse Night**, **Thunder God**, and **Pandemic**.
- **Spell Forge & Arcane Arts:** Meteors, large Blasts, Traps, Blink-Blasts, Novas, Beams, Walls, Cluster sub-blasts, and extended **Linger** rune fields (4–5s); plus **Black Hole**, **Venom Nova**, **Glacial Prison**, **Blizzard**, **Tornado**, **Sanctuary**, **Plague Cloud**, and wand/weapon **Fireballs**.
- **Weapon Ultimates & Constructs:** **Astral Convergence** (Caster Ultimate) now deals sustained elemental aftermath across its full **4s** dome; elemental Weapon Ultimates apply their element's status on hit; **Vortex** constructs now properly inflict elemental statuses and environmental pulses on damage ticks.

### Performance & Asset Optimization
- **Zero-Cost Idle Post-Processing:** `ArcaneShaders` completely bypasses all 10 fullscreen FBO shader passes (`0.00 ms` GPU overhead) whenever no mod VFX, Domain, Weapon Trail, or screen shockwave is active, trims redundant quarter-res blur outside Domains, and releases all FBOs/VBOs cleanly on world disconnect.
- **Pre-Baked Indexed Binary Domain Meshes (`.uam`):** Converted all 10 Domain 3D centerpiece models from `12.88 MB` ASCII `.obj` into `2.31 MB` indexed binary `.uam` (`GL_ARRAY_BUFFER` + `GL_ELEMENT_ARRAY_BUFFER` `glDrawElements`) — zero polygon loss, `< 1 ms` load time (eliminating Domain-cast hitching), and ~80% lower mesh VRAM.
- **VRAM & JAR Size Reduction:** Downscaled oversized Domain textures (`1024×1024 → 512×512`) and `shrine_atlas.png` (`2048×2048 → 1024×1024`) and removed unused FX textures — cutting total mod texture VRAM by **46%** (`~130 MB → ~70 MB`) and JAR size by **45%** (`30.6 MB → 16.9 MB`).
- **Faster Gate Generation & Lower HUD Overhead:** `GateBuilder` skips queueing ~25,000 redundant interior air blocks (~3× faster Gate construction), `BossBarClient` caches boss scans every 5 ticks instead of every frame, and `FxPerf` tracks shader pass timing.

### Fixes & Protection
- **Gate Dungeon Protection:** The `Breaker` spell rune no longer digs or alters blocks inside Gate Dungeons.
- **Elemental Reactions:** `Firestorm` and `Overload` reactions now trigger matching fire/lightning world pulses on detonation.
