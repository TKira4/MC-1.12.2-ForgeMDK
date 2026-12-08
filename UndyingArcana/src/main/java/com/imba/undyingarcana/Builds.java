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
    public static final int CORE = 4;
    public static final int COUNT = 7;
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
        for (int i = 0; i < 7; ++i) {
            for (int j = i + 1; j < 7; ++j) {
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
        for (int i2 = 0; i2 < 7; ++i2) {
            total += s[i2];
        }
        if (total <= 0) {
            return 30;
        }
        int a = -1;
        int b = -1;
        int n40 = 0;
        for (i = 0; i < 7; ++i) {
            if (s[i] * 100 < total * 40) continue;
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
        for (i = 0; i < 7; ++i) {
            if (s[i] * 100 < total * 60) continue;
            return PURE[i];
        }
        boolean all = true;
        for (int i3 = 0; i3 < 7; ++i3) {
            all &= s[i3] * 100 >= total * 8;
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
            for (i = 1; i < 7; ++i) {
                if (s[i] <= s[top]) continue;
                top = i;
            }
            for (i = 0; i < 7; ++i) {
                if (i == top || second >= 0 && s[i] <= s[second]) continue;
                second = i;
            }
            return PURE[top] == signature || PURE[second] == signature ? 0.5f : 0.0f;
        }
        return 0.0f;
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
        if (build >= 1 && build <= 7) {
            return PURE[stat] == build;
        }
        int[] p = Builds.pair(build);
        return p != null && (p[0] == stat || p[1] == stat);
    }

    public static float damageTaken(int vit) {
        return 1.0f - Math.min(0.3f, 0.0015f * (float)vit);
    }

    static {
        int j;
        int i;
        STAT = new String[]{"Vitality", "Magic", "Strength", "Weapons", "Agility", "Defense", "Luck"};
        STAT_COLOR = new String[]{"\u00a7a", "\u00a79", "\u00a76", "\u00a7c", "\u00a7b", "\u00a77", "\u00a7e"};
        STAT_RGB = new int[]{0x55CC66, 0x6688FF, 0xFFAA22, 0xFF5544, 0x55DDDD, 0xB8BCC8, 15786080};
        STAT_DESC = new String[]{"+0.5 health and 0.15% damage reduction per point", "Wand skills scale, +0.6% other magic damage per point", "+2% bare-handed, +0.7% martial weapon and +0.3% other melee damage per point", "Weapon skills scale, +0.6% weapon damage per point", "+0.4% speed, +0.25% dodge (max 25%), -1% fall damage per point", "+0.15 armor and +0.05 armor toughness per point", "+0.3% critical hit x1.5 (max 30%), +1% XP, better drops per point"};
        NAME = new String[]{"Adventurer", "Warden", "Mage", "Berserker", "Warrior", "Rogue", "Guardian", "Gambler", "Paladin", "Juggernaut", "Knight", "Survivor", "Bulwark", "Pilgrim", "Warlock", "Conjurer", "Trickster", "Runeguard", "Diviner", "Warlord", "Brawler", "Vanguard", "Brigand", "Duelist", "Sentinel", "Marksman", "Skirmisher", "Assassin", "Templar", "Savant", "Unbound"};
        DESC = new String[]{"Spend freely: refunds are free until level 16", "Undying: a killing blow leaves you at 1 health, 3 s immune, heal 30% (every 3 min)", "Overcharge: every 4th wand skill is free and twice the size", "Bloodrage: up to +50% damage as your health drops; kills heal 5%", "Weapon Master: switch weapon type, land 2 hits: next skill +40% (8 s)", "Shadowstep: after a dodge your next hit crits and zombies lose you", "Bastion: sneak to brace: -60% damage from the front, taunts zombies in 8 blocks", "Jackpot: 10% of crits deal x3 and burst gold; elites drop extra loot", "Sanctuary: spell hits heal you and allies nearby", "Unstoppable: no knockback or slow; sprinting bowls zombies over", "Riposte: a hit within 1 s after blocking deals +60%", "Second Wind: a big hit gives speed and regeneration for 4 s", "Fortress: stand still 2 s for +8 armor and regeneration", "Blessed: 10% chance to ignore a hit and heal 2", "Soul Fist: unarmed hits burst with magic", "Imbue: weapon skills take your wand's element", "Blink: double-tap sneak to teleport 6 blocks, leaving a decoy", "Ward: every 10 s a magic shield absorbs 20% of your health", "Foresight: elites glow through walls nearby; spell crits cut cooldowns", "Rally: kills give you and allies +10% damage (stacks 3)", "Combo: unarmed hits stack +10% (5 max); sprint punches lunge", "Breaker: hits sunder armor twice as fast and ignore riot shields", "Plunder: kills may drop extra loot; crits stagger", "Counter: hit back within 0.5 s of being hit for double damage", "Overwatch: shots at zombies that target an ally deal +30%", "Headhunter: headshots always crit; +10% crit with bows and guns", "Hit and Run: hits give +30% speed for 2 s; dodges harden you", "Execute: enemies under 25% health take crits and +50%", "Divine Shield: 15% chance to block a hit and reflect it", "Adaptive: the signatures of your two highest stats at half strength", "No build yet: 60% in one stat, 40% + 40% in two, or 8%+ in all seven"};
        COLOR = new String[NAME.length];
        PAIR = new int[7][7];
        PURE = new int[]{1, 2, 3, 4, 5, 6, 7};
        int b = 8;
        for (i = 0; i < 7; ++i) {
            for (j = i + 1; j < 7; ++j) {
                int n = b++;
                Builds.PAIR[j][i] = n;
                Builds.PAIR[i][j] = n;
            }
        }
        Builds.COLOR[0] = "\u00a77";
        Builds.COLOR[29] = "\u00a7f";
        Builds.COLOR[30] = "\u00a78";
        for (i = 0; i < 7; ++i) {
            Builds.COLOR[Builds.PURE[i]] = STAT_COLOR[i];
            for (j = i + 1; j < 7; ++j) {
                Builds.COLOR[Builds.PAIR[i][j]] = "\u00a7d";
            }
        }
    }
}

