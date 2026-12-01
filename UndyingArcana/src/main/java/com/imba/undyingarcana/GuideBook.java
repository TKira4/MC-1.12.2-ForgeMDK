package com.imba.undyingarcana;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * In-game Codex / Gameplay Guide rendered inside the Journal (U -> Guide tab)
 * and reachable directly from the Character screen (K -> Guide button).
 * Client-only so dedicated servers never load or allocate guide data.
 */
@SideOnly(Side.CLIENT)
public final class GuideBook {
    public static final class Chapter {
        public final String title;
        public final String shortTitle;
        public final String subtitle;
        public final ItemStack icon;
        public final String[] lines;

        Chapter(String title, String shortTitle, String subtitle, ItemStack icon, String... lines) {
            this.title = title;
            this.shortTitle = shortTitle;
            this.subtitle = subtitle;
            this.icon = icon;
            this.lines = lines;
        }
    }

    public static final Chapter[] CHAPTERS = {
            new Chapter(
                    "Controls & Quick Start",
                    "Quick Start",
                    "Keybinds & your first 10 minutes",
                    new ItemStack(Items.COMPASS),
                    "\u00a76\u00a7lCORE KEYBINDS",
                    "\u00a7eU \u00a7f- Journal (Quests & this Guide)",
                    "\u00a7eK \u00a7f- Character Stats, Level & Build",
                    "\u00a7eZ / X / C \u00a7f- Weapon Quick / Heavy / Art",
                    "\u00a7eLeft Alt \u00a7f- Active Parry & Guard",
                    "\u00a7eDouble-Tap WASD \u00a7f- Dodge Dash (i-frames)",
                    "\u00a7eV + 1..6 \u00a7f- Cast Grimoire Spell slots",
                    "\u00a7eShift + V \u00a7f- Open Soulbound Grimoire",
                    "\u00a7eV + Scroll \u00a7f- Cycle Active Catalyst Spell",
                    "\u00a7eRight-Click Catalyst \u00a7f- Quick-Cast / Charge",
                    "\u00a7eG \u00a7f- Awakening Ultimate (Lv 60)",
                    "\u00a7eR / B \u00a7f- Active Relic Skills 1 & 2",
                    "",
                    "\u00a76\u00a7lFIRST 10 MINUTES",
                    "\u00a7a1. \u00a77Open \u00a7eU\u00a77 and follow the \u00a7fStory\u00a77 tab for early XP, gear, and Soul Coins.",
                    "\u00a7a2. \u00a77Watch for a \u00a7eamber glint\u00a77 on melee mobs before they swing, then tap \u00a7eLeft Alt\u00a77 to Parry!",
                    "\u00a7a3. \u00a77Spend stat points in \u00a7eK\u00a77. You can freely refund points (-) until \u00a7eLv 16\u00a77.",
                    "\u00a7a4. \u00a77Drink purified water and keep a Campfire nearby for warmth and Cooking."
            ),
            new Chapter(
                    "Parry, Guard & Dodge",
                    "Active Combat",
                    "Stamina, deflections & boss posture",
                    new ItemStack(Items.SHIELD),
                    "\u00a76\u00a7lSTAMINA BAR",
                    "\u00a77Weapon skills, Guarding, and Dodge Dashes share one unified \u00a7eStamina\u00a77 bar. It refills passively and surges on Perfect Parry / Dodge.",
                    "",
                    "\u00a76\u00a7lMELEE WINDUP TELEGRAPH",
                    "\u00a77Every melee mob flashes a bright \u00a7eamber glint\u00a77 before its hit lands (\u00a7f0.35s\u00a77 mobs, \u00a7f0.45s\u00a77 bosses). Step back out of reach, Dodge, or Parry!",
                    "",
                    "\u00a76\u00a7lPERFECT PARRY (Left Alt / Shield)",
                    "\u00a77Press \u00a7eLeft Alt\u00a77 (or raise a Shield) within \u00a7f0.35s\u00a77 of an attack or flying projectile:",
                    "\u00a7a+ \u00a7f0 damage taken & reflects arrows, fireballs, spit, and frost bolts!",
                    "\u00a7a+ \u00a7fRestores \u00a7e+20 Stamina\u00a7f and \u00a7b+15 Mana\u00a7f.",
                    "\u00a7a+ \u00a7fInstant Parry cooldown reset (chain parries!).",
                    "\u00a7a+ \u00a7fStaggers the attacker & grants \u00a7eRiposte (x1.6 crit)\u00a7f for 2.5s.",
                    "\u00a7a+ \u00a7f3 Parries on a Boss triggers \u00a7dPosture Break\u00a7f (3s Stun, +45% dmg taken).",
                    "",
                    "\u00a76\u00a7lACTIVE GUARD",
                    "\u00a77Holding \u00a7eLeft Alt\u00a77 past 0.35s enters Guard: \u00a7f-60% damage\u00a77 at Stamina cost. Running out of Stamina causes a brief Guard Break.",
                    "",
                    "\u00a76\u00a7lDODGE DASH (Double-Tap WASD)",
                    "\u00a77Costs \u00a7e18 Stamina\u00a77, grants \u00a7f0.35s i-frames\u00a77. Evading an attack at the last moment triggers \u00a7bPerfect Dodge\u00a77 (+12 Stamina & Speed II)."
            ),
            new Chapter(
                    "Stats, Builds & Awaken",
                    "Stats & Builds",
                    "7 stats, 30+ builds & Lv 60 Awaken",
                    new ItemStack(Items.NETHER_STAR),
                    "\u00a76\u00a7lTHE SEVEN STATS (K)",
                    "\u00a7cVIT \u00a7f- Max HP & incoming damage reduction",
                    "\u00a7bMAG \u00a7f- Spell power, Max Mana & Wand level",
                    "\u00a76STR \u00a7f- Unarmed / Martial Arts & melee bonus",
                    "\u00a7eWPN \u00a7f- Weapon skill level & weapon damage",
                    "\u00a7aAGI \u00a7f- Move speed, passive dodge & archery",
                    "\u00a79DEF \u00a7f- Bonus Armor & Armor Toughness",
                    "\u00a7dLCK \u00a7f- Crit chance, bonus XP & better loot",
                    "",
                    "\u00a76\u00a7lBUILD FORMATION (Lv 16)",
                    "\u00a77At \u00a7eLv 16\u00a77 your highest 1 or 2 stats lock in one of \u00a7f30+ Builds\u00a77 with a unique passive \u00a7eSignature\u00a77 (e.g. Conjurer, Juggernaut, Archmage, Shadowblade). Use a \u00a7dScroll of Rebirth\u00a77 to respec later.",
                    "",
                    "\u00a76\u00a7lCOMBO MULTIPLIERS",
                    "\u00a7fAirborne target: \u00a7ex1.5\u00a77  |  \u00a7fStaggered: \u00a7ex1.3",
                    "\u00a7fMarked target: \u00a7ex1.2\u00a77   |  \u00a7fAlly follow-up: \u00a7ex1.2",
                    "",
                    "\u00a76\u00a7lAWAKENING (Lv 60, Key G)",
                    "\u00a77Fill the Awakening gauge through combat, then press \u00a7eG\u00a77 to unleash a supercharged state tailored to your Build!"
            ),
            new Chapter(
                    "Weapons, Arts & Guns",
                    "Armory & Arts",
                    "Weapon skills, Martial Styles & firearms",
                    new ItemStack(Items.DIAMOND_SWORD),
                    "\u00a76\u00a7lWEAPON SKILLS (Z / X / C)",
                    "\u00a77Every weapon class has 3 bespoke moves:",
                    "\u00a7eZ (Quick) \u00a7f- Low-cost opener & combo starter",
                    "\u00a7eX (Heavy) \u00a7f- Guard breaker, launcher, or cleave",
                    "\u00a7eC (Art) \u00a7f- Signature technique with high impact",
                    "\u00a77Craft Armory tiers: \u00a7fIron \u00a77-> \u00a7fSteel \u00a77-> \u00a7bArcane \u00a77-> \u00a7dSoulforged\u00a77.",
                    "",
                    "\u00a76\u00a7lSHIELD WAR CRY",
                    "\u00a77Hold a Shield and \u00a7eSneak + Right-Click\u00a77 to unleash a War Cry that taunts nearby foes and bolsters allies.",
                    "",
                    "\u00a76\u00a7lMARTIAL ARTS (6 STYLES)",
                    "\u00a77Find Martial Manuals to unlock styles (Tiger, Crane, Mantis, Iron Palm, Drunken, Flowing Water). Fight unarmed or with \u00a7fGauntlets / Claws\u00a77 scaling with \u00a76STR\u00a77.",
                    "",
                    "\u00a76\u00a7lFIREARMS & SPECIAL ARROWS",
                    "\u00a77Craft \u00a7fPistol, Shotgun, Rifle, or Cannon\u00a77 with matching Bullets, Shells, or Cannonballs. Rangers can also craft \u00a7bFrost\u00a77, \u00a7eStorm\u00a77, and \u00a7cBlast\u00a77 Arrows."
            ),
            new Chapter(
                    "Grimoire & Spell-Blade",
                    "Magic & Grimoire",
                    "Soulbound spells, Catalysts & Arcane Parry",
                    new ItemStack(Items.ENCHANTED_BOOK),
                    "\u00a76\u00a7lSOULBOUND GRIMOIRE (Shift + V)",
                    "\u00a77Once you hold or open a Grimoire, it binds to your soul forever. Press \u00a7eShift + V\u00a77 anytime to craft custom node-based spells—even if the book is stored at home!",
                    "\u00a7a+ \u00a7fSwapping spell elements is \u00a7aFREE\u00a7f.",
                    "\u00a7a+ \u00a7fEvery spell holds up to \u00a7e3 Runes\u00a7f (Quick, Power, Reach, Cost, Split, \u00a7dBreaker\u00a7f).",
                    "\u00a7a+ \u00a7fUse \u00a7bCopy / Paste\u00a7f (\u00a77UA2:...\u00a7f) to share spell builds!",
                    "",
                    "\u00a76\u00a7lCATALYST QUICK-CAST",
                    "\u00a77Hold a \u00a7bWand, Staff, Orb, Scepter, or Rune Focus\u00a77 in main or off-hand:",
                    "\u00a7eRight-Click (hold) \u00a7f- Cast / charge Active Spell",
                    "\u00a7eV + Scroll \u00a7f- Switch Active Spell slot (gold border)",
                    "\u00a7eV + 1..6 \u00a7f- Directly cast any of your 6 spell slots",
                    "",
                    "\u00a76\u00a7lOFF-HAND SPELL-BLADE IMBUE",
                    "\u00a77Equip any Catalyst in your \u00a7eOff-Hand\u00a77 while swinging a melee weapon: your strikes imbue enemies with the Catalyst's element to prime \u00a7dElemental Reactions\u00a77!",
                    "",
                    "\u00a76\u00a7lARCANE PARRY & COUNTER SPELLS",
                    "\u00a77Perfect Parrying while holding a Catalyst grants \u00a7b+25 Mana\u00a77, cuts all spell CDs by \u00a7f1.5s\u00a77, gives \u00a7d+1 Free Ring\u00a77 on your next spell (4s), AND automatically triggers any Grimoire spell with a \u00a7eWhen Hurt\u00a77 node for \u00a7aFREE\u00a77!"
            ),
            new Chapter(
                    "Elemental Reactions",
                    "Reactions",
                    "Combine elements for massive burst",
                    new ItemStack(Items.BLAZE_POWDER),
                    "\u00a76\u00a7lHOW REACTIONS WORK",
                    "\u00a77Apply one element (via Spell, Wand, or Off-Hand Catalyst imbue), then hit with a second element to detonate a combo:",
                    "",
                    "\u00a7cFire \u00a7f+ \u00a7bIce / Wet \u00a7e-> STEAM",
                    "\u00a77Scalding vapor burst dealing heavy bonus damage.",
                    "",
                    "\u00a7b3x Chill \u00a7f(or \u00a7bWet + Ice\u00a7f) \u00a7e-> FREEZE",
                    "\u00a77Locks the target solid; smash with Heavy/Earth to \u00a7bSHATTER\u00a77!",
                    "",
                    "\u00a7eLightning \u00a7f+ \u00a7cBurn / Wet \u00a7e-> OVERLOAD",
                    "\u00a77Explosive shockwave blasting nearby foes.",
                    "",
                    "\u00a7aWind \u00a7f+ \u00a7cBurn \u00a7e-> FIRESTORM",
                    "\u00a77Spreads roaring flames across surrounding enemies.",
                    "",
                    "\u00a7aWind \u00a7f+ \u00a72Poison \u00a7e-> MIASMA",
                    "\u00a77Spreads lingering poison across the pack.",
                    "",
                    "\u00a72Poison \u00a7f+ \u00a7cBurn \u00a7e-> TOXIC BURST",
                    "\u00a77Ignites venom for volatile AoE damage.",
                    "",
                    "\u00a7eHoly \u00a7f+ \u00a75Shadow \u00a7e-> ECLIPSE",
                    "\u00a77Cataclysmic light-dark detonation.",
                    "",
                    "\u00a77\u00a7lStatus Effects: \u00a7fEarth = Stagger (+30% dmg), Shadow/Magic = Expose, Necromancy = Wither + Drain."
            ),
            new Chapter(
                    "Gear, Gems & Relics",
                    "Gear & Relics",
                    "Quality, Jeweler's Bench & Relic Altar",
                    new ItemStack(ModItems.RELIC_SHARD),
                    "\u00a76\u00a7lGEAR QUALITY",
                    "\u00a77Crafted and dropped gear rolls Quality: \u00a7fCommon \u00a77-> \u00a7aUncommon \u00a77-> \u00a79Rare \u00a77-> \u00a75Epic \u00a77-> \u00a76Legendary\u00a77. Higher \u00a7dLUCK\u00a77 improves rolls.",
                    "",
                    "\u00a76\u00a7lJEWELER'S BENCH",
                    "\u00a77Cut rough gems, fuse matching gems into higher tiers, and socket them into weapons, armor, or relics for custom stats.",
                    "",
                    "\u00a76\u00a7lRELICS (18 ACCESSORY SLOTS)",
                    "\u00a77Equip passive & active Relics for huge build synergy. Trigger equipped active Relics with \u00a7eR\u00a77 and \u00a7eB\u00a77.",
                    "",
                    "\u00a76\u00a7lRELIC ALTAR RECIPES",
                    "\u00a7e8 Relic Shards \u00a7f-> Forge a random Relic.",
                    "\u00a7eEmpty Hand \u00a7f-> Open Relic Forge (combine 3 same-quality Relics to upgrade tier, or reroll type keeping quality & gems).",
                    "\u00a7eBlueprint + 8 Shards + 4 Diamonds \u00a7f-> Forge a \u00a76Legendary Weapon\u00a7f.",
                    "\u00a7eDiamond Path Armor + 1 Mythic Core + 12 Shards \u00a7f-> Upgrade to \u00a7dMythic Set\u00a7f (4pc set bonus)."
            ),
            new Chapter(
                    "Soul Economy & Shrine",
                    "Economy & Shrine",
                    "Soul Coins, Black Market & blessings",
                    new ItemStack(ModItems.SOUL_COIN),
                    "\u00a76\u00a7lSOUL COINS",
                    "\u00a77Earned from Quests (\u00a7eU\u00a77), Champions, Bosses, and World Events. Send coins to friends with \u00a7e/pay <player> <amount>\u00a77.",
                    "",
                    "\u00a76\u00a7lSOUL EXCHANGE BLOCK",
                    "\u00a7eShop \u00a7f- Buy supplies, scrolls, gems & manuals.",
                    "\u00a7eBlack Market \u00a7f- Rotating daily discounted rare stock.",
                    "\u00a7eServices \u00a7f- Instant Repair, Soul Ward (keep gear on death), Recall Scroll, and Curse Cleanse.",
                    "",
                    "\u00a76\u00a7lSOUL SHRINE (SERVER BLESSINGS)",
                    "\u00a77Contribute Soul Coins together at a \u00a7dSoul Shrine\u00a77 to activate world-wide buffs for every player:",
                    "\u00a7bWisdom \u00a7f- +25% XP gained",
                    "\u00a7eFortune \u00a7f- Improved loot & coin drops",
                    "\u00a7aVigor \u00a7f- Bonus regeneration & resilience"
            ),
            new Chapter(
                    "Survival & Cooking",
                    "Survival & Food",
                    "Thirst, Temperature, Nutrition & Pot",
                    new ItemStack(Items.MUSHROOM_STEW),
                    "\u00a76\u00a7lTHIRST & WATER",
                    "\u00a77Carry a \u00a7bWaterskin\u00a77 or bottles. Raw pond water can cause sickness—smelt water bottles or boil at a \u00a7eCampfire\u00a77 into \u00a7bPurified Water\u00a77.",
                    "",
                    "\u00a76\u00a7lTEMPERATURE",
                    "\u00a77Biomes, weather, depth, and armor affect body heat. Warm up with a \u00a7cCampfire\u00a77 or \u00a76Hot Cocoa\u00a77; cool down in shade/water or drink \u00a7bChilled Water\u00a77.",
                    "",
                    "\u00a76\u00a7l5 NUTRITION GROUPS",
                    "\u00a77Balance \u00a7eGrain, Protein, Vegetable, Fruit, and Sweet\u00a77 for extra Max HP and buffs! (\u00a7dSweet\u00a77 comes from sugar treats, cookies, cakes, pumpkin/apple pie, and golden apples.)",
                    "",
                    "\u00a76\u00a7lCOOKING POT & PRESERVATION",
                    "\u00a77Place a \u00a7fCooking Pot\u00a77 over a Campfire to simmer multi-ingredient stews with high nutrition & healing. Use \u00a7fSalt\u00a77 or store meals in an \u00a7bIcebox\u00a77 to prevent spoilage."
            ),
            new Chapter(
                    "Bosses & World Events",
                    "Bosses & Events",
                    "7 Bosses, Blood Moon & Posture Break",
                    new ItemStack(Items.SKULL, 1, 1),
                    "\u00a76\u00a7lTHE SEVEN BOSSES",
                    "\u00a7cInfernal Brute \u00a77(Nether / Lava)  |  \u00a7bFrost Lich \u00a77(Snow)",
                    "\u00a75Void Stalker \u00a77(End / Dark)       |  \u00a72Plague Mother \u00a77(Swamp)",
                    "\u00a7fBone Colossus \u00a77(Desert / Plains) |  \u00a7eThunder Warden \u00a77(Mountains)",
                    "\u00a7dUndying King \u00a77(Endgame pinnacle encounter)",
                    "\u00a77Summon them anytime with Biome \u00a7eBoss Sigils\u00a77, or survive \u00a7cBoss Night\u00a77 every 10th day!",
                    "",
                    "\u00a76\u00a7lBOSS COMBAT TIPS",
                    "\u00a7a+ \u00a7fWatch glowing \u00a7eground telegraph rings\u00a7f (~1s warning) before slams, nova bursts, and lightning strikes.",
                    "\u00a7a+ \u00a7fDeflect \u00a7bFrost Lich\u00a7f ice bolts and \u00a7cInfernal\u00a7f fireballs back with \u00a7eLeft Alt\u00a7f!",
                    "\u00a7a+ \u00a7fParry a boss \u00a7e3 times\u00a7f to trigger \u00a7dPOSTURE BREAK\u00a7f: cancels its cast, stuns for 3s, and deals \u00a7e+45% damage\u00a7f!",
                    "\u00a7a+ \u00a7fAnti One-Shot protection prevents full-HP instant kills from massive spikes.",
                    "",
                    "\u00a76\u00a7lBLOOD MOON & WORLD EVENTS",
                    "\u00a77Every \u00a7c7th night\u00a77 a Blood Moon rises with 9 special Zombie classes and the \u00a74Zombie Warlord\u00a77. Watch the sky for random \u00a7eMeteor Showers\u00a77, \u00a76Caravan Ambushes\u00a77, and \u00a75Nights of Shadows\u00a77!"
            )
    };

    private GuideBook() {
    }
}
