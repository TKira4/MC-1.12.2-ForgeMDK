/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Armory;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.Stats;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Gear {
    public static final int POWER = 0;
    public static final int DEFENSE = 1;
    public static final int AGILITY = 2;
    public static final int SIZE = 3;
    public static final int SPEED = 4;
    public static final int INTENSITY = 5;
    public static final int APEN = 6;
    public static final int SPEN = 7;
    public static final int CRIT = 8;
    public static final int CRITDMG = 9;
    public static final int LEECH = 10;
    public static final int HEALTH = 11;
    public static final int THORNS = 12;
    public static final int FIND = 13;
    public static final int STATS = 14;
    public static final String[] STAT = new String[]{"Power", "Defense", "Agility", "Attack Size", "Attack Speed", "Intensity", "Armor Pierce", "Spell Pierce", "Crit Chance", "Crit Damage", "Lifesteal", "Max Health", "Thorns", "Fortune"};
    public static final String[] STAT_HELP = new String[]{"+1% damage", "-0.5% damage taken (max 30%)", "+0.4% speed, +0.2% dodge", "+2% skill size", "-1.5% skill cooldowns (max 45%)", "+1.5% skill damage", "+1% armor pierce", "+1% spell pierce, +8 max mana", "+0.5% crit chance (max 40%)", "+2% crit damage", "heal 0.3% of damage dealt (max 15%)", "+0.5 max health", "reflect 1% of melee damage (max 50%)", "+2% Soul Coins and gem finds"};
    public static final String[] QUALITY = new String[]{"Common", "Uncommon", "Rare", "Exotic", "Legendary", "Mythic"};
    /** Drops and fresh gear go up to Legendary; only combining three Legendaries at the Relic Altar makes a Mythic. */
    public static final int LEGENDARY = 4, MYTHIC = 5;
    public static final String[] QUALITY_COLOR = new String[]{"\u00a7f", "\u00a7a", "\u00a79", "\u00a75", "\u00a76", "\u00a7c"};
    public static final int[] SOCKETS = new int[]{0, 1, 2, 3, 3, 3};
    private static final int[] WEAPON_POWER = new int[]{0, 3, 6, 10, 15, 22};
    private static final int[] ARMOR_DEFENSE = new int[]{0, 1, 2, 3, 5, 7};
    public static final String[] GEM = new String[]{"ruby", "topaz", "sapphire", "emerald", "aquamarine", "amethyst", "onyx", "garnet", "citrine", "fire_opal", "bloodstone", "jade", "thornstone", "pyrite", "sunstone", "moonstone", "lapis", "peridot", "soulstone", "void_crystal"};
    public static final String[] GEM_NAME = new String[]{"Ruby", "Topaz", "Sapphire", "Emerald", "Aquamarine", "Amethyst", "Onyx", "Garnet", "Citrine", "Fire Opal", "Bloodstone", "Jade", "Thornstone", "Pyrite", "Sunstone", "Moonstone", "Lapis", "Peridot", "Soulstone", "Void Crystal"};
    public static final int[] GEM_STAT = new int[]{0, 6, 7, 3, 2, 4, 1, 5, 8, 9, 10, 11, 12, 13, -1, -1, -1, -1, -1, -1};
    public static final int[] GEM_RGB = new int[]{14694970, 15769648, 3828464, 3854448, 0x60E0E0, 11559152, 0x505060, 10100282, 16110919, 16738858, 8004644, 6267754, 7244605, 13215306, 16752430, 14214384, 2574248, 11065418, 5236448, 5910154};
    public static final int[] GEM_EFFECT = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3, 4, 5, 6};
    public static final int EFFECTS = 7;
    public static final int FIRST_LEGEND_GEM = 18;
    public static final int NORMAL_GEMS = 18;
    public static final String[] EFFECT = new String[]{"", "Burn", "Frost", "Storm", "Venom", "Soul Harvest", "Void Pull"};
    public static final int[] EFFECT_CHANCE = new int[]{10, 15, 20};
    public static final String[] GRADE = new String[]{"Rough", "Fine", "Perfect"};
    public static final int[] GRADE_MAIN = new int[]{3, 6, 10};
    public static final int[] GRADE_COST = new int[]{10, 30, 80};
    public static final String[] ENCHANT = new String[]{"Sundering", "Hexing", "Executioner", "Echo", "Storm", "Bulwark", "Swift", "Agile", "Vampiric", "Blazing", "Frostbite", "Venom", "Cleaving", "Momentum", "Fortune", "Piercing", "Lucky", "Thorns", "Regenerating", "Warding", "Featherweight", "Undying", "Bloodpact", "Glass Cannon", "Frenzy", "Leaden", "Gambler's Mark", "Wraith"};
    public static final int CURSED = 22;
    public static final boolean[] ENCHANT_ARMOR = new boolean[]{false, false, false, false, false, true, true, true, false, false, false, false, false, false, false, false, false, true, true, true, true, true, false, false, false, true, true, true};
    public static final String[] ENCHANT_DESC = new String[]{"Physical hits add %d Sunder", "Magic hits add %d Hex", "+%d%% damage to enemies under 30%% health", "%d%% chance a hit strikes again for half", "%d%% chance to call lightning", "-%d%% damage taken", "+%d%% movement speed", "+%d%% dodge chance", "Heal %d%% of damage dealt", "%d%% chance to set the target on fire", "%d%% chance to slow the target hard", "%d%% chance to poison the target", "Melee hits splash %d%% damage around the target", "Each hit on the same target: +%d%% damage (5 stacks)", "+%d Fortune (more Soul Coins and gems)", "+%d Armor Pierce", "+%d Crit Chance", "+%d Thorns (reflect melee damage)", "Heal %d health every 5 seconds", "-%d%% magic damage taken", "-%d%% fall damage", "Survive a killing blow once every %d seconds", "+%d%% damage, but each hit costs 1 health", "+%d%% skill damage, but you take 25%% more damage", "-%d%% skill cooldowns, but every skill makes you hungry", "-%d%% damage taken, but -4%% movement speed", "+%d Crit Chance and Fortune, but 5%% of hits taken deal double", "+%d%% dodge chance, but -5%% max health"};
    public static final int[][] ENCHANT_VAL = new int[][]{{1, 2, 3}, {1, 2, 3}, {15, 25, 35}, {8, 12, 16}, {8, 12, 16}, {3, 5, 7}, {5, 8, 12}, {3, 5, 7}, {3, 5, 7}, {15, 25, 35}, {15, 25, 35}, {15, 25, 35}, {15, 25, 35}, {3, 4, 5}, {10, 20, 30}, {10, 20, 30}, {6, 10, 16}, {10, 15, 20}, {1, 2, 3}, {8, 12, 16}, {25, 40, 55}, {300, 240, 180}, {30, 30, 30}, {40, 40, 40}, {30, 30, 30}, {8, 8, 8}, {5, 5, 5}, {4, 4, 4}};
    private static final UUID SPEED_ID = UUID.fromString("c2d4e6f8-1a3b-4c5d-8e7f-9a0b1c2d3e4f");
    private static final UUID HEALTH_ID = UUID.fromString("d3e5f7a9-2b4c-4d6e-9f80-1a2b3c4d5e6f");
    private static final UUID WRAITH_ID = UUID.fromString("e4f6a8b0-3c5d-4e7f-a091-2b3c4d5e6f70");
    private static final Map<UUID, float[]> CACHE = new HashMap<UUID, float[]>();
    private static final Map<UUID, int[][]> EFFECT_CACHE = new HashMap<UUID, int[][]>();
    private static final Map<UUID, int[]> MOMENTUM = new HashMap<UUID, int[]>();
    private static boolean echoing;

    private Gear() {
    }

    public static boolean isArmor(ItemStack s) {
        return !s.isEmpty() && s.getItem() instanceof ItemArmor;
    }

    public static boolean isWeapon(ItemStack s) {
        return !s.isEmpty() && (s.getItem() instanceof ItemSword || s.getItem() instanceof ItemTool || s.getItem() instanceof ItemBow || SkillCatalog.identify(s) != null);
    }

    public static boolean isGear(ItemStack s) {
        return Gear.isArmor(s) || Gear.isWeapon(s) || Relics.isRelic(s);
    }

    /** Affix lines a weapon rolls by quality (Common .. Mythic). */
    public static final int[] AFFIX_SLOTS = new int[]{0, 1, 1, 2, 2, 3};
    /** Stats a weapon affix can roll, with their ranges. */
    static final int[] AFFIX_STAT = new int[]{0, 2, 4, 5, 6, 7, 8, 9, 10};
    static final int[] AFFIX_LO = new int[]{3, 2, 2, 2, 3, 3, 2, 5, 1};
    static final int[] AFFIX_HI = new int[]{7, 5, 5, 5, 7, 7, 4, 10, 3};

    /** A weapon (not armor or relic) that carries affixes. */
    public static boolean affixable(ItemStack s) {
        return Gear.isWeapon(s) && !Gear.isArmor(s) && !Relics.isRelic(s);
    }

    /** Affix pairs (stat, value, stat, value, ...), empty when none. */
    public static int[] affixes(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound().getCompoundTag("ua").getIntArray("ax") : new int[0];
    }

    public static boolean hasAffixes(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().getCompoundTag("ua").hasKey("ax");
    }

    /** Adds affix lines up to the count of the weapon's current quality, keeping the lines it has. */
    public static void topUpAffixes(ItemStack s, Random r) {
        if (!Gear.affixable(s)) {
            return;
        }
        int[] old = Gear.affixes(s);
        int n = AFFIX_SLOTS[Gear.quality(s)];
        if (old.length >= n * 2) {
            return;
        }
        int[] out = java.util.Arrays.copyOf(old, n * 2);
        boolean[] used = new boolean[AFFIX_STAT.length];
        for (int i = 0; i + 1 < old.length; i += 2) {
            for (int k = 0; k < AFFIX_STAT.length; ++k) {
                if (AFFIX_STAT[k] == old[i]) used[k] = true;
            }
        }
        for (int i = old.length / 2; i < n; ++i) {
            int k;
            do {
                k = r.nextInt(AFFIX_STAT.length);
            } while (used[k]);
            used[k] = true;
            out[i * 2] = AFFIX_STAT[k];
            out[i * 2 + 1] = AFFIX_LO[k] + r.nextInt(AFFIX_HI[k] - AFFIX_LO[k] + 1);
        }
        Gear.tag(s).setIntArray("ax", out);
    }

    /** Rolls the affix lines of a weapon for its current quality (replaces old ones). */
    public static void rollAffixes(ItemStack s, Random r) {
        if (!Gear.affixable(s)) {
            return;
        }
        int n = AFFIX_SLOTS[Gear.quality(s)];
        int[] out = new int[n * 2];
        boolean[] used = new boolean[AFFIX_STAT.length];
        for (int i = 0; i < n; ++i) {
            int k;
            do {
                k = r.nextInt(AFFIX_STAT.length);
            } while (used[k]);
            used[k] = true;
            out[i * 2] = AFFIX_STAT[k];
            out[i * 2 + 1] = AFFIX_LO[k] + r.nextInt(AFFIX_HI[k] - AFFIX_LO[k] + 1);
        }
        Gear.tag(s).setIntArray("ax", out);
    }

    /** Makes the first affix line this stat, its value by how well it was quenched (0..1). Weapons without lines stay as they are. */
    static void temper(ItemStack s, int stat, float how) {
        int[] ax = Gear.affixes(s).clone();
        for (int k = 0; k < AFFIX_STAT.length && ax.length >= 2; ++k) {
            if (AFFIX_STAT[k] != stat) {
                continue;
            }
            for (int i = 2; i + 1 < ax.length; i += 2) {
                if (ax[i] == stat) { // no stat twice
                    ax[i] = ax[0];
                    ax[i + 1] = ax[1];
                }
            }
            ax[0] = stat;
            ax[1] = AFFIX_LO[k] + Math.round((float)(AFFIX_HI[k] - AFFIX_LO[k]) * how);
            Gear.tag(s).setIntArray("ax", ax);
        }
    }

    public static NBTTagCompound tag(ItemStack s) {
        NBTTagCompound t;
        if (!s.hasTagCompound()) {
            s.setTagCompound(new NBTTagCompound());
        }
        if (!(t = s.getTagCompound()).hasKey("ua")) {
            t.setTag("ua", new NBTTagCompound());
        }
        return t.getCompoundTag("ua");
    }

    public static boolean rolled(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().getCompoundTag("ua").hasKey("q");
    }

    public static int quality(ItemStack s) {
        return Gear.rolled(s) ? Math.max(0, Math.min(MYTHIC, s.getTagCompound().getCompoundTag("ua").getInteger("q"))) : 0;
    }

    public static NBTTagList jewels(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound().getCompoundTag("ua").getTagList("j", 10) : new NBTTagList();
    }

    public static int sockets(ItemStack s) {
        return SOCKETS[Gear.quality(s)];
    }

    public static int[] enchant(ItemStack s) {
        int[] nArray;
        if (!s.hasTagCompound()) {
            return null;
        }
        NBTTagCompound e = s.getTagCompound().getCompoundTag("ua").getCompoundTag("e");
        if (e.hasKey("k")) {
            int[] nArray2 = new int[2];
            nArray2[0] = e.getInteger("k");
            nArray = nArray2;
            nArray2[1] = Math.max(1, Math.min(3, e.getInteger("t")));
        } else {
            nArray = null;
        }
        return nArray;
    }

    public static boolean cursed(int kind) {
        return kind >= 22;
    }

    public static String enchantName(int k, int tier) {
        return Gear.cursed(k) ? "\u00a74" + ENCHANT[k] + " (Cursed)" : "\u00a7b" + ENCHANT[k] + " " + (new String[]{"I", "II", "III"})[Math.max(1, Math.min(3, tier)) - 1];
    }

    public static String enchantDesc(int k, int tier) {
        return String.format(ENCHANT_DESC[k], ENCHANT_VAL[k][Math.max(1, Math.min(3, tier)) - 1]);
    }

    public static String gemMain(int g) {
        return GEM_STAT[g] >= 0 ? STAT[GEM_STAT[g]] : EFFECT[GEM_EFFECT[g]] + (g >= 18 ? " (legendary)" : " on hit");
    }

    public static int[] itemEffects(ItemStack s) {
        int[] out = new int[7];
        NBTTagList js = Gear.jewels(s);
        for (int i = 0; i < js.tagCount(); ++i) {
            NBTTagCompound j = js.getCompoundTagAt(i);
            int g = Math.max(0, Math.min(GEM.length - 1, j.getInteger("g")));
            if (GEM_EFFECT[g] <= 0) continue;
            int n = GEM_EFFECT[g];
            out[n] = out[n] + EFFECT_CHANCE[Math.max(0, Math.min(2, j.getInteger("gr")))];
        }
        return out;
    }

    public static void setQuality(ItemStack s, int q) {
        Gear.tag(s).setInteger("q", Math.max(0, Math.min(MYTHIC, q)));
        Gear.tag(s).removeTag("rf"); // the missed reforges counted towards the old quality's next step
    }

    public static void roll(ItemStack s, Random r, int luck) {
        int[] arm;
        float v;
        if (!Gear.isGear(s) || Gear.rolled(s)) {
            return;
        }
        SkillCatalog.Info in = SkillCatalog.identify(s);
        int q = in != null && !in.legend.isEmpty() ? 4 : ((v = r.nextFloat() * 100.0f - (float)luck * 0.2f) < 2.0f ? 4 : (v < 8.0f ? 3 : (v < 22.0f ? 2 : (v < 50.0f ? 1 : 0))));
        int[] nArray = arm = s.getItem().getRegistryName() == null ? null : Armory.parse(s.getItem().getRegistryName().toString());
        if (arm != null) {
            q = Math.max(q, Armory.QUALITY_FLOOR[arm[1]]);
        }
        Gear.tag(s).setInteger("q", q);
        Gear.rollAffixes(s, r);
    }

    public static void addStats(ItemStack s, float[] out) {
        if (!Gear.rolled(s)) {
            return;
        }
        int q = Gear.quality(s);
        if (Relics.isRelic(s)) {
            Relics.baseStats(s, out);
        } else if (Gear.isArmor(s)) {
            out[1] = out[1] + (float)ARMOR_DEFENSE[q];
        } else {
            out[0] = out[0] + (float)WEAPON_POWER[q];
        }
        int[] ax = Gear.affixes(s);
        for (int i = 0; i + 1 < ax.length; i += 2) {
            if (ax[i] < 0 || ax[i] >= 14) continue;
            int n = ax[i];
            out[n] = out[n] + (float)ax[i + 1];
        }
        NBTTagList js = Gear.jewels(s);
        for (int i = 0; i < js.tagCount(); ++i) {
            Gear.jewelStats(js.getCompoundTagAt(i), out);
        }
        int[] en = Gear.enchant(s);
        if (en != null) {
            int v = ENCHANT_VAL[en[0]][en[1] - 1];
            switch (en[0]) {
                case 14: {
                    out[13] = out[13] + (float)v;
                    break;
                }
                case 15: {
                    out[6] = out[6] + (float)v;
                    break;
                }
                case 16: {
                    out[8] = out[8] + (float)v;
                    break;
                }
                case 17: {
                    out[12] = out[12] + (float)v;
                    break;
                }
                case 26: {
                    out[8] = out[8] + (float)v;
                    out[13] = out[13] + (float)v;
                    break;
                }
            }
        }
    }

    public static void jewelStats(NBTTagCompound j, float[] out) {
        int g = Math.max(0, Math.min(GEM.length - 1, j.getInteger("g")));
        int gr = Math.max(0, Math.min(2, j.getInteger("gr")));
        if (GEM_STAT[g] >= 0) {
            int n = GEM_STAT[g];
            out[n] = out[n] + (float)GRADE_MAIN[gr];
        }
        int[] sec = j.getIntArray("sec");
        for (int k = 0; k < sec.length && k < 14; ++k) {
            int n = k;
            out[n] = out[n] + (float)sec[k];
        }
        if (j.hasKey("dr") && j.getInteger("dr") < 14) {
            int n = j.getInteger("dr");
            out[n] = out[n] - 3.0f;
        }
    }

    public static float[] stats(EntityPlayer p) {
        float[] c = CACHE.get(p.getUniqueID());
        return c != null ? c : Gear.recompute(p);
    }

    public static int[][] effects(EntityPlayer p) {
        int[][] c = EFFECT_CACHE.get(p.getUniqueID());
        if (c == null) {
            Gear.recompute(p);
            c = EFFECT_CACHE.get(p.getUniqueID());
        }
        return c;
    }

    static float[] recompute(EntityPlayer p) {
        int k;
        int[] f;
        float[] out = new float[14];
        Gear.addStats(p.getHeldItemMainhand(), out);
        int[] armorFx = new int[7];
        for (ItemStack s : p.getArmorInventoryList()) {
            Gear.addStats(s, out);
            f = Gear.itemEffects(s);
            for (k = 0; k < 7; ++k) {
                int n = k;
                armorFx[n] = armorFx[n] + f[k];
            }
        }
        for (ItemStack s : Relics.equipped(p)) {
            Gear.addStats(s, out);
            f = Gear.itemEffects(s);
            for (k = 0; k < 7; ++k) {
                int n = k;
                armorFx[n] = armorFx[n] + f[k];
            }
        }
        Relics.recompute(p, out);
        CACHE.put(p.getUniqueID(), out);
        EFFECT_CACHE.put(p.getUniqueID(), new int[][]{Gear.itemEffects(p.getHeldItemMainhand()), armorFx});
        return out;
    }

    public static int armorEnchant(EntityPlayer p, int kind) {
        int v = 0;
        for (ItemStack s : p.getArmorInventoryList()) {
            int[] e = Gear.enchant(s);
            if (e == null || e[0] != kind) continue;
            v += ENCHANT_VAL[kind][e[1] - 1];
        }
        return v;
    }

    public static int armorPieces(EntityPlayer p, int kind) {
        int n = 0;
        for (ItemStack s : p.getArmorInventoryList()) {
            int[] e = Gear.enchant(s);
            if (e == null || e[0] != kind) continue;
            ++n;
        }
        return n;
    }

    public static int weaponEnchant(EntityPlayer p) {
        int[] e = Gear.enchant(p.getHeldItemMainhand());
        return e == null ? -1 : e[0];
    }

    public static float dodge(EntityPlayer p) {
        return 0.002f * Math.max(0.0f, Gear.stats(p)[2]) + 0.01f * (float)Gear.armorEnchant(p, 7) + 0.01f * (float)Gear.armorEnchant(p, 27);
    }

    public static float critChance(EntityPlayer p) {
        return Math.min(0.4f, 0.005f * Math.max(0.0f, Gear.stats(p)[8]));
    }

    public static float critDamage(EntityPlayer p) {
        return 0.02f * Math.max(0.0f, Gear.stats(p)[9]);
    }

    public static float fortune(EntityPlayer p) {
        return 1.0f + 0.02f * Math.max(0.0f, Gear.stats(p)[13]);
    }

    public static int bonusMana(EntityPlayer p) {
        return Math.round(8.0f * Math.max(0.0f, Gear.stats(p)[7]));
    }

    public static boolean hasArchonSet(EntityPlayer p) {
        int pcs = 0;
        for (ItemStack s : p.getArmorInventoryList()) {
            if (s.isEmpty() || s.getItem().getRegistryName() == null) continue;
            if (s.getItem().getRegistryName().getResourcePath().startsWith("mythic_mage_")) {
                ++pcs;
            }
        }
        return pcs >= 4;
    }

    public static void onSkill(SkillCtx c) {
        float[] g = Gear.stats(c.p);
        c.size *= Math.max(0.5f, 1.0f + 0.02f * g[3]);
        c.dmgMult *= Math.max(0.5f, 1.0f + 0.015f * g[5]);
        int we = Gear.weaponEnchant(c.p);
        if (we == 23) {
            c.dmgMult *= 1.0f + (float)ENCHANT_VAL[23][0] / 100.0f;
        } else if (we == 24 && !SkillServer.preview) {
            c.p.getFoodStats().addExhaustion(3.0f);
        }
    }

    public static double cooldownMult(EntityPlayer p) {
        double m = 1.0 - Math.min(0.45, Math.max(-0.3, 0.015 * (double)Gear.stats(p)[4]));
        if (Gear.weaponEnchant(p) == 24) {
            m *= 1.0 - (double)ENCHANT_VAL[24][0] / 100.0;
        }
        return m * Math.max(0.5, 1.0 - (double)RelicFx.sum(p, RelicFx.COOLDOWN, null) / 100.0) * ArcaneElixirs.cooldownMult(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        CACHE.remove(e.player.getUniqueID());
        EFFECT_CACHE.remove(e.player.getUniqueID());
        MOMENTUM.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        int regen;
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || p.ticksExisted % 20 != 3 || !(p instanceof EntityPlayerMP)) {
            return;
        }
        if (!Stats.on(p.world)) {
            p.getEntityData().setFloat("ua_apen_gear", 0.0f);
            p.getEntityData().setFloat("ua_spen_gear", 0.0f);
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_ID, "UA gear speed", 0.0, 1);
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), HEALTH_ID, "UA gear health", 0.0, 0);
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), WRAITH_ID, "UA wraith", 0.0, 1);
            return;
        }
        int luck = Stats.stats(p)[6];
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            int[] arm;
            ItemStack s = p.inventory.getStackInSlot(i);
            if (!s.isEmpty() && !Gear.rolled(s) && Gear.isGear(s)) {
                Gear.roll(s, p.getRNG(), luck);
                continue;
            }
            if (!s.isEmpty() && Gear.rolled(s) && !Gear.hasAffixes(s) && Gear.affixable(s)) {
                Gear.rollAffixes(s, p.getRNG());
            }
            if (s.isEmpty() || !Gear.rolled(s) || s.getItem().getRegistryName() == null || (arm = Armory.parse(s.getItem().getRegistryName().toString())) == null || Gear.quality(s) >= Armory.QUALITY_FLOOR[arm[1]]) continue;
            Gear.setQuality(s, Armory.QUALITY_FLOOR[arm[1]]);
        }
        float[] g = Gear.recompute(p);
        p.getEntityData().setFloat("ua_apen_gear", 0.01f * Math.max(0.0f, g[6]));
        p.getEntityData().setFloat("ua_spen_gear", 0.01f * Math.max(0.0f, g[7]));
        double speed = 0.004 * (double)g[2] + 0.01 * (double)Gear.armorEnchant(p, 6) - 0.04 * (double)Gear.armorPieces(p, 25);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_ID, "UA gear speed", speed, 1);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), HEALTH_ID, "UA gear health", 0.5 * (double)g[11], 0);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), WRAITH_ID, "UA wraith", -0.05 * (double)Gear.armorPieces(p, 27), 1);
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
        if ((regen = Gear.armorEnchant(p, 18)) > 0 && p.ticksExisted % 100 == 3 && p.getHealth() < p.getMaxHealth()) {
            p.heal(Math.min(6, regen));
        }
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || !Stats.on(t.world) || e.getAmount() <= 0.0f) {
            return;
        }
        DamageSource s = e.getSource();
        Entity src = s.getTrueSource();
        if (t instanceof EntityPlayer && !s.canHarmInCreative()) {
            Gear.defend(e, (EntityPlayer)t, s, src);
        }
        if (!(src instanceof EntityPlayer) || src == t || echoing) {
            return;
        }
        Gear.attack(e, (EntityPlayer)src, t, s);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void defend(LivingHurtEvent e, EntityPlayer p, DamageSource s, Entity src) {
        float back;
        int undying;
        int mark;
        float[] g = Gear.stats(p);
        float dr = Math.min(0.3f, 0.005f * Math.max(0.0f, g[1])) + 0.01f * (float)Gear.armorEnchant(p, 5) + 0.01f * (float)Gear.armorEnchant(p, 25);
        float amount = e.getAmount() * (1.0f - Math.min(0.55f, dr));
        if (Pierce.isMagic(s)) {
            amount *= 1.0f - Math.min(0.4f, (float)Gear.armorEnchant(p, 19) / 100.0f);
        }
        if (s == DamageSource.FALL) {
            amount *= 1.0f - Math.min(0.8f, (float)Gear.armorEnchant(p, 20) / 100.0f);
        }
        if (Gear.weaponEnchant(p) == 23) {
            amount *= 1.25f;
        }
        if ((mark = Gear.armorPieces(p, 26)) > 0 && p.getRNG().nextFloat() < 0.05f * (float)mark) {
            amount *= 2.0f;
        }
        if ((undying = Gear.armorPieces(p, 21)) > 0 && amount >= p.getHealth() + p.getAbsorptionAmount()) {
            long last;
            int best = 999;
            for (ItemStack a : p.getArmorInventoryList()) {
                int[] en = Gear.enchant(a);
                if (en == null || en[0] != 21) continue;
                best = Math.min(best, ENCHANT_VAL[21][en[1] - 1]);
            }
            long now = p.world.getTotalWorldTime();
            if (now - (last = p.getEntityData().getLong("ua_undying")) >= (long)best * 20L || last == 0L) {
                p.getEntityData().setLong("ua_undying", now);
                amount = Math.max(0.0f, p.getHealth() - 1.0f);
                p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 100, 1));
                p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 2));
                Fx.at(p.world, Fx.v(23, 2), 12, p.posX, p.posY + 1.0, p.posZ, 1.2);
                Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:item.totem.use", 0.7f, 1.2f);
            }
        }
        e.setAmount(amount);
        if (!(src instanceof EntityLivingBase) || src == p || echoing) {
            return;
        }
        EntityLivingBase att = (EntityLivingBase)src;
        if (s.getImmediateSource() == src && g[12] > 0.0f && (back = amount * Math.min(0.5f, 0.01f * g[12])) > 0.1f) {
            echoing = true;
            try {
                att.attackEntityFrom(DamageSource.causeThornsDamage((Entity)p), back);
            }
            finally {
                echoing = false;
            }
        }
        int[] fx = Gear.effects(p)[1];
        for (int k = 1; k < 7; ++k) {
            if (fx[k] <= 0 || !(p.getRNG().nextFloat() < (float)Math.min(60, fx[k]) / 100.0f)) continue;
            Gear.proc(p, att, k, true);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void attack(LivingHurtEvent e, EntityPlayer p, EntityLivingBase t, DamageSource s) {
        boolean melee;
        float[] g = Gear.stats(p);
        float m = 1.0f + 0.01f * g[0];
        int[] en = Gear.enchant(p.getHeldItemMainhand());
        long now = t.world.getTotalWorldTime();
        boolean bl = melee = s.getImmediateSource() == p && !Pierce.isMagic(s);
        if (en != null) {
            int v = ENCHANT_VAL[en[0]][en[1] - 1];
            switch (en[0]) {
                case 0: {
                    if (Pierce.isMagic(s)) break;
                    Pierce.addSunder(t, now, v);
                    break;
                }
                case 1: {
                    if (!Pierce.isMagic(s)) break;
                    Pierce.addHex(t, now, v);
                    break;
                }
                case 2: {
                    if (!(t.getHealth() < t.getMaxHealth() * 0.3f)) break;
                    m *= 1.0f + (float)v / 100.0f;
                    break;
                }
                case 4: {
                    if (!(p.getRNG().nextFloat() < (float)v / 100.0f)) break;
                    Fx.at(t.world, 15, 3, t.posX, t.posY, t.posZ, 1.0);
                    Fx.sound(t.world, t.posX, t.posY, t.posZ, "minecraft:entity.lightning.thunder", 0.6f, 1.4f);
                    Gear.magicHit(p, t, 2.0f + 2.0f * (float)en[1]);
                    break;
                }
                case 9: {
                    if (!(p.getRNG().nextFloat() < (float)v / 100.0f)) break;
                    Gear.proc(p, t, 1, false);
                    break;
                }
                case 10: {
                    if (!(p.getRNG().nextFloat() < (float)v / 100.0f)) break;
                    Gear.proc(p, t, 2, false);
                    break;
                }
                case 11: {
                    if (!(p.getRNG().nextFloat() < (float)v / 100.0f)) break;
                    Gear.proc(p, t, 4, false);
                    break;
                }
                case 13: {
                    int[] mo = MOMENTUM.computeIfAbsent(p.getUniqueID(), k -> new int[3]);
                    if (mo[0] == t.getEntityId() && now - (long)mo[2] < 40L) {
                        mo[1] = Math.min(5, mo[1] + 1);
                    } else {
                        mo[0] = t.getEntityId();
                        mo[1] = 0;
                    }
                    mo[2] = (int)now;
                    m *= 1.0f + (float)(mo[1] * v) / 100.0f;
                    break;
                }
                case 22: {
                    m *= 1.0f + (float)v / 100.0f;
                    long last = p.getEntityData().getLong("ua_bloodpact");
                    if (now - last < 10L || !(p.getHealth() > 2.0f)) break;
                    p.getEntityData().setLong("ua_bloodpact", now);
                    p.setHealth(p.getHealth() - 1.0f);
                    break;
                }
            }
        }
        float amount = e.getAmount() * m;
        e.setAmount(amount);
        float leech = Math.min(0.15f, 0.003f * Math.max(0.0f, g[10])) + (en != null && en[0] == 8 ? (float)ENCHANT_VAL[8][en[1] - 1] / 100.0f : 0.0f);
        if (leech > 0.0f) {
            p.heal(amount * leech);
        }
        int[] fx = Gear.effects(p)[0];
        for (int k2 = 1; k2 < 7; ++k2) {
            if (k2 == 5 || fx[k2] <= 0 || !(p.getRNG().nextFloat() < (float)Math.min(60, fx[k2]) / 100.0f)) continue;
            Gear.proc(p, t, k2, false);
        }
        if (en != null && en[0] == 12 && melee) {
            float splash = amount * (float)ENCHANT_VAL[12][en[1] - 1] / 100.0f;
            String prevMeter = DamageMeter.current;
            DamageMeter.current = "Cleaving";
            echoing = true;
            try {
                for (EntityLivingBase o : t.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(2.5), x -> x != t && SkillShapes.isTarget(x))) {
                    o.hurtResistantTime = 0;
                    o.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)p, (Entity)p), splash);
                }
            }
            finally {
                echoing = false;
                DamageMeter.current = prevMeter;
            }
            Fx.at(t.world, 0, 1, t.posX, t.posY + 1.0, t.posZ, 1.0);
        }
        if (en != null && en[0] == 3 && p.getServer() != null && p.getRNG().nextFloat() < (float)ENCHANT_VAL[3][en[1] - 1] / 100.0f) {
            EntityLivingBase target = t;
            float half = amount * 0.5f;
            EntityPlayer pp = p;
            p.getServer().addScheduledTask(() -> {
                if (target.isEntityAlive() && !pp.isDead) {
                    String prevMeter = DamageMeter.current;
                    DamageMeter.current = "Echo";
                    echoing = true;
                    try {
                        target.hurtResistantTime = 0;
                        target.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)pp, (Entity)pp), half);
                        Fx.at(target.world, 0, 8, target.posX, target.posY + 1.0, target.posZ, 0.8);
                    }
                    finally {
                        echoing = false;
                        DamageMeter.current = prevMeter;
                    }
                }
            });
        }
    }

    private static void magicHit(EntityPlayer p, EntityLivingBase t, float dmg) {
        echoing = true;
        try {
            t.hurtResistantTime = 0;
            t.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)p, (Entity)p), dmg);
        }
        finally {
            echoing = false;
        }
    }

    private static void proc(EntityPlayer p, EntityLivingBase t, int effect, boolean fromArmor) {
        block0 : switch (effect) {
            case 1: {
                t.setFire(4);
                Fx.at(t.world, 10, 1, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 0.6);
                break;
            }
            case 2: {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 2));
                Fx.at(t.world, Fx.v(10, 4), 2, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 0.6);
                break;
            }
            case 3: {
                int n = 0;
                Fx.at(t.world, 15, 3, t.posX, t.posY, t.posZ, 0.6);
                Gear.magicHit(p, t, 3.0f);
                for (EntityLivingBase o : t.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(4.0), x -> x != t && SkillShapes.isTarget(x))) {
                    if (n++ >= 3) break block0;
                    Fx.at(o.world, 15, 3, o.posX, o.posY, o.posZ, 0.5);
                    Gear.magicHit(p, o, 3.0f);
                }
                break;
            }
            case 4: {
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 1));
                Fx.at(t.world, 10, 13, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 0.6);
                break;
            }
            case 5: {
                if (!fromArmor) break;
                p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 100, 0));
                break;
            }
            case 6: {
                if (fromArmor) {
                    double dx = t.posX - p.posX;
                    double dz = t.posZ - p.posZ;
                    double d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                    t.motionX += dx / d * 1.2;
                    t.motionZ += dz / d * 1.2;
                    t.motionY += 0.3;
                    t.velocityChanged = true;
                } else {
                    for (EntityLivingBase o : t.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(5.0), x -> x != t && SkillShapes.isTarget(x))) {
                        double dx = t.posX - o.posX;
                        double dz = t.posZ - o.posZ;
                        double d = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
                        o.motionX += dx / d * 0.7;
                        o.motionZ += dz / d * 0.7;
                        o.velocityChanged = true;
                    }
                }
                Fx.at(t.world, Fx.v(23, 3), 8, t.posX, t.posY + 1.0, t.posZ, 0.9);
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        Entity src = e.getSource().getTrueSource();
        if (!(src instanceof EntityPlayer) || e.getEntityLiving().world.isRemote || !Stats.on(src.world) || e.getEntityLiving() instanceof EntityPlayer) {
            return;
        }
        EntityPlayer p = (EntityPlayer)src;
        int c = Gear.effects(p)[0][5];
        if (c > 0 && p.getRNG().nextFloat() < (float)Math.min(60, c * 2) / 100.0f) {
            p.heal(3.0f);
            Coins.give(p, 1);
            EntityLivingBase d = e.getEntityLiving();
            Fx.at(d.world, 23, 2, d.posX, d.posY + 1.0, d.posZ, 0.8);
        }
    }
}

