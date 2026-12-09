/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

public final class Builds {
    public static final int VIT = 0;
    public static final int MAG = 1;
    public static final int STR = 2;
    public static final int WPN = 3;
    public static final int AGI = 4;
    public static final int DEF = 5;
    public static final int LUCK = 6;
    public static final int PRI = 7;
    public static final int CORE = 4;
    public static final int COUNT = 8;
    public static final String[] STAT;
    public static final String[] STAT_COLOR;
    public static final int[] STAT_RGB;
    public static final String[] STAT_DESC;
    public static final int BUILD_LEVEL = 16;
    public static final int MAX_LEVEL = 100;
    public static final int ADVENTURER = 0;
    public static final int WARDEN = 1;
    public static final int MAGE = 2;
    public static final int BERSERKER = 3;
    public static final int WARRIOR = 4;
    public static final int ROGUE = 5;
    public static final int GUARDIAN = 6;
    public static final int GAMBLER = 7;
    public static final int PALADIN = 8;
    public static final int JUGGERNAUT = 9;
    public static final int KNIGHT = 10;
    public static final int SURVIVOR = 11;
    public static final int BULWARK = 12;
    public static final int PILGRIM = 13;
    public static final int WARLOCK = 14;
    public static final int CONJURER = 15;
    public static final int TRICKSTER = 16;
    public static final int RUNEGUARD = 17;
    public static final int DIVINER = 18;
    public static final int WARLORD = 19;
    public static final int BRAWLER = 20;
    public static final int VANGUARD = 21;
    public static final int BRIGAND = 22;
    public static final int DUELIST = 23;
    public static final int SENTINEL = 24;
    public static final int MARKSMAN = 25;
    public static final int SKIRMISHER = 26;
    public static final int ASSASSIN = 27;
    public static final int TEMPLAR = 28;
    public static final int SAVANT = 29;
    public static final int UNBOUND = 30;
    public static final int SHAPESHIFTER = 31;
    public static final int BEHEMOTH = 32;
    public static final int DRUID = 33;
    public static final int RAVAGER = 34;
    public static final int SKINWALKER = 35;
    public static final int STALKER = 36;
    public static final int THORNHIDE = 37;
    public static final int WILDCARD = 38;
    public static final String[] NAME;
    public static final String[] DESC;
    public static final String[] COLOR;
    private static final int[][] PAIR;
    public static final int[] PURE;

    public static float dodge(int agi) {
        return Math.min(0.25f, 0.0025f * (float)agi);
    }

    public static float crit(int luck) {
        return Math.min(0.3f, 0.003f * (float)luck);
    }

    private Builds() {
    }

    public static int points(int level) {
        return 2 * Math.max(1, Math.min(100, level));
    }

    public static int need(int level) {
        return 20 + 6 * level;
    }

    public static int[] pair(int build) {
        for (int i = 0; i < COUNT; ++i) {
            for (int j = i + 1; j < COUNT; ++j) {
                if (PAIR[i][j] != build) continue;
                return new int[]{i, j};
            }
        }
        return null;
    }

    public static int build(int level, int[] s) {
        int i;
        if (level < 16) {
            return 0;
        }
        int total = 0;
        for (int i2 = 0; i2 < COUNT; ++i2) {
            total += Builds.at(s, i2);
        }
        if (total <= 0) {
            return 30;
        }
        int a = -1;
        int b = -1;
        int n40 = 0;
        for (i = 0; i < COUNT; ++i) {
            if (Builds.at(s, i) * 100 < total * 40) continue;
            ++n40;
            if (a < 0) {
                a = i;
                continue;
            }
            b = i;
        }
        if (n40 == 2) {
            return PAIR[a][b];
        }
        for (i = 0; i < COUNT; ++i) {
            if (Builds.at(s, i) * 100 < total * 60) continue;
            return PURE[i];
        }
        boolean all = true;
        // Savant: 8%+ in each of the seven classic stats (Primal is optional, so old Savants stay Savants)
        for (int i3 = 0; i3 < PRI; ++i3) {
            all &= Builds.at(s, i3) * 100 >= total * 8;
        }
        return all ? 29 : 30;
    }

    public static float sig(int build, int[] s, int signature) {
        if (build == signature) {
            return 1.0f;
        }
        if (build == 29) {
            int i;
            int top = 0;
            int second = -1;
            for (i = 1; i < COUNT; ++i) {
                if (Builds.at(s, i) <= Builds.at(s, top)) continue;
                top = i;
            }
            for (i = 0; i < COUNT; ++i) {
                if (i == top || second >= 0 && Builds.at(s, i) <= Builds.at(s, second)) continue;
                second = i;
            }
            return PURE[top] == signature || PURE[second] == signature ? 0.5f : 0.0f;
        }
        return 0.0f;
    }

    /** Fewest stat points that reach a skill level (the inverse of skillLevel: 9 for level 4, 47 for level 16). */
    public static int pointsFor(int level) {
        for (int p = 0; p < 1000; ++p) {
            if (Builds.skillLevel(p) >= level) {
                return p;
            }
        }
        return 1000;
    }

    public static int skillLevel(int points) {
        return 1 + Math.round((float)(points * 31) / 100.0f);
    }

    public static int rank(int points) {
        return Math.min(5, points / 16);
    }

    public static boolean uses(int build, int stat) {
        if (build == 29) {
            return true;
        }
        if (Builds.isPure(build)) {
            return stat < COUNT && PURE[stat] == build;
        }
        int[] p = Builds.pair(build);
        return p != null && (p[0] == stat || p[1] == stat);
    }

    /** A stat from an array that may predate the 8th stat (Primal). */
    public static int at(int[] s, int i) {
        return s != null && i < s.length ? s[i] : 0;
    }

    public static boolean isPure(int build) {
        return build >= 1 && build <= 7 || build == SHAPESHIFTER;
    }

    public static boolean isHybrid(int build) {
        return build >= 8 && build <= 28 || build >= BEHEMOTH && build <= WILDCARD;
    }

    /** Index of a pure build's stat, or -1. */
    public static int pureStat(int build) {
        for (int i = 0; i < COUNT; ++i) {
            if (PURE[i] == build) {
                return i;
            }
        }
        return -1;
    }

    public static float damageTaken(int vit) {
        return 1.0f - Math.min(0.3f, 0.0015f * (float)vit);
    }

    static {
        int j;
        int i;
        STAT = new String[]{"Vitality", "Magic", "Strength", "Weapons", "Agility", "Defense", "Luck", "Primal"};
        STAT_COLOR = new String[]{"\u00a7a", "\u00a79", "\u00a76", "\u00a7c", "\u00a7b", "\u00a77", "\u00a7e", "\u00a72"};
        STAT_RGB = new int[]{0x55CC66, 0x6688FF, 0xFFAA22, 0xFF5544, 0x55DDDD, 0xB8BCC8, 15786080, 0x3FA34D};
        STAT_DESC = new String[]{"+0.5 health and 0.15% damage reduction per point", "Wand skills scale, +0.6% other magic damage per point", "+2% bare-handed, +0.7% martial weapon and +0.3% other melee damage per point", "Weapon skills scale, +0.6% weapon damage per point", "+0.4% speed, +0.25% dodge (max 25%), -1% fall damage per point", "+0.15 armor and +0.05 armor toughness per point", "+0.3% critical hit x1.5 (max 30%), +1% XP, better drops per point", "+1% beast form damage and duration, +0.5 stamina per point; unlocks beast forms"};
        NAME = new String[]{"Adventurer", "Warden", "Mage", "Berserker", "Warrior", "Rogue", "Guardian", "Gambler", "Paladin", "Juggernaut", "Knight", "Survivor", "Bulwark", "Pilgrim", "Warlock", "Conjurer", "Trickster", "Runeguard", "Diviner", "Warlord", "Brawler", "Vanguard", "Brigand", "Duelist", "Sentinel", "Marksman", "Skirmisher", "Assassin", "Templar", "Savant", "Unbound", "Shapeshifter", "Behemoth", "Druid", "Ravager", "Skinwalker", "Stalker", "Thornhide", "Wildcard"};
        DESC = new String[]{"Spend freely: refunds are free until level 16", "Undying: a killing blow leaves you at 1 health, 3 s immune, heal 30% (every 3 min)", "Overcharge: every 4th wand skill is free and twice the size", "Bloodrage: up to +50% damage as your health drops; kills heal 5%", "Weapon Master: switch weapon type, land 2 hits: next skill +40% (8 s)", "Shadowstep: after a dodge your next hit crits and zombies lose you", "Bastion: sneak to brace: -60% damage from the front, taunts zombies in 8 blocks", "Jackpot: 10% of crits deal x3 and burst gold; elites drop extra loot", "Sanctuary: spell hits heal you and allies nearby", "Unstoppable: no knockback or slow; sprinting bowls zombies over", "Riposte: a hit within 1 s after blocking deals +60%", "Second Wind: a big hit gives speed and regeneration for 4 s", "Fortress: stand still 2 s for +8 armor and regeneration", "Blessed: 10% chance to ignore a hit and heal 2", "Soul Fist: unarmed hits burst with magic", "Imbue: weapon skills take your wand's element", "Blink: double-tap sneak to teleport 6 blocks, leaving a decoy", "Ward: every 10 s a magic shield absorbs 20% of your health", "Foresight: elites glow through walls nearby; spell crits cut cooldowns", "Rally: kills give you and allies +10% damage (stacks 3)", "Combo: unarmed hits stack +10% (5 max); sprint punches lunge", "Breaker: hits sunder armor twice as fast and ignore riot shields", "Plunder: kills may drop extra loot; crits stagger", "Counter: hit back within 0.5 s of being hit for double damage", "Overwatch: shots at zombies that target an ally deal +30%", "Headhunter: headshots always crit; +10% crit with bows and guns", "Hit and Run: hits give +30% speed for 2 s; dodges harden you", "Execute: enemies under 25% health take crits and +50%", "Divine Shield: 15% chance to block a hit and reflect it", "Adaptive: the signatures of your two highest stats at half strength", "No build yet: 60% in one stat, 40% + 40% in two, or 8%+ in all seven", "Wild Heart: a new form within 10 s of the last hits +25% for 6 s; form cooldowns -30%", "Colossal: +30% max health and 1% regeneration per second in beast form", "Wild Magic: beast form hits carry your spell element; Storm and Blaze forms +25%", "Rending: beast form basic hits +25% and heal 5%", "Second Skin: returning to human after 10 s+ in form readies your weapon skills (every 30 s); the next weapon hit x2", "Ambush: +20% speed in beast form; the first hit after 3 s idle deals x2", "Barbed Hide: in beast form reflect 25% of melee damage and take 15% less", "Lucky Paw: kills in beast form may add 3 s to it (20%); boss souls drop twice as often"};
        COLOR = new String[NAME.length];
        PAIR = new int[COUNT][COUNT];
        PURE = new int[]{1, 2, 3, 4, 5, 6, 7, SHAPESHIFTER};
        int b = 8;
        for (i = 0; i < 7; ++i) {
            for (j = i + 1; j < 7; ++j) {
                int n = b++;
                Builds.PAIR[j][i] = n;
                Builds.PAIR[i][j] = n;
            }
        }
        for (i = 0; i < 7; ++i) {
            Builds.PAIR[7][i] = BEHEMOTH + i;
            Builds.PAIR[i][7] = BEHEMOTH + i;
        }
        Builds.COLOR[0] = "\u00a77";
        Builds.COLOR[29] = "\u00a7f";
        Builds.COLOR[30] = "\u00a78";
        for (i = 0; i < COUNT; ++i) {
            Builds.COLOR[Builds.PURE[i]] = STAT_COLOR[i];
            for (j = i + 1; j < COUNT; ++j) {
                Builds.COLOR[Builds.PAIR[i][j]] = "\u00a7d";
            }
        }
    }
}

