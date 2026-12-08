package com.imba.undyingarcana;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentString;

/**
 * Element mastery (0.8.0): every element has its own level 1-10, earned by dealing spell damage with it.
 * Each level gives that element +3% damage and -1.5% mana; levels 3, 6 and 9 each unlock a choice of
 * one of three branches (ElementPerks), and level 10 turns its Ultimate into the element's own one.
 * Data lives in ua_stats/mg: "em" = XP per element in tenths, "et" = branch picks, 2 bits per tier.
 */
public final class ElementMastery {
    public static final int MAX_LEVEL = 10;
    public static final int[] TIER_LEVEL = new int[]{3, 6, 9};
    static final int[] DEFAULT_CURVE = new int[]{0, 2500, 8000, 15000, 26000, 45000, 70000, 100000, 140000, 190000};
    static final int RESPEC_PER_PICK = 150;

    private ElementMastery() {
    }

    static int[] curve() {
        int[] c = Balance.get().masteryCurve;
        return c == null || c.length < MAX_LEVEL ? DEFAULT_CURVE : c;
    }

    /** Level (1-10) reached with this much XP. */
    public static int levelOf(int xp) {
        int[] c = ElementMastery.curve();
        int lv = 1;
        for (int i = 1; i < MAX_LEVEL; ++i) {
            if (xp >= c[i]) {
                lv = i + 1;
            }
        }
        return lv;
    }

    /** XP needed for the next level, or -1 at level 10. */
    public static int nextAt(int xp) {
        int lv = ElementMastery.levelOf(xp);
        return lv >= MAX_LEVEL ? -1 : ElementMastery.curve()[lv];
    }

    private static int[] arr(NBTTagCompound m, String key) {
        int[] a = m.getIntArray(key);
        if (a.length != 8) {
            int[] b = new int[8];
            System.arraycopy(a, 0, b, 0, Math.min(8, a.length));
            a = b;
        }
        return a;
    }

    /** XP of one element (whole points). */
    public static int xp(EntityPlayer p, int el) {
        return el < 0 || el >= 8 ? 0 : ElementMastery.arr(Magic.magicData(p), "em")[el] / 10;
    }

    public static int level(EntityPlayer p, int el) {
        return el < 0 || el >= 8 ? 1 : ElementMastery.levelOf(ElementMastery.xp(p, el));
    }

    public static float dmgMult(EntityPlayer p, int el) {
        return 1.0f + 0.03f * (float)(ElementMastery.level(p, el) - 1);
    }

    public static float costMult(EntityPlayer p, int el) {
        return 1.0f - 0.015f * (float)(ElementMastery.level(p, el) - 1);
    }

    /** Branch picked at a tier (0, 1, 2 for levels 3, 6, 9): 0 = none, else 1-3. */
    public static int pick(EntityPlayer p, int el, int tier) {
        if (el < 0 || el >= 8 || tier < 0 || tier > 2) {
            return 0;
        }
        return ElementMastery.arr(Magic.magicData(p), "et")[el] >> tier * 2 & 3;
    }

    /** True if the player took this branch (choice 1-3) of this element and tier. */
    public static boolean has(EntityPlayer p, int el, int tier, int choice) {
        return ElementMastery.pick(p, el, tier) == choice;
    }

    static int[] xpArray(EntityPlayer p) {
        int[] a = ElementMastery.arr(Magic.magicData(p), "em");
        int[] out = new int[8];
        for (int i = 0; i < 8; ++i) {
            out[i] = a[i] / 10;
        }
        return out;
    }

    static int[] pickArray(EntityPlayer p) {
        return ElementMastery.arr(Magic.magicData(p), "et");
    }

    /** Spell damage actually dealt to a hostile mob counts as XP for the hit's element. */
    static void onDamage(SkillCtx c, EntityLivingBase t, float dealt) {
        if (c == null || !c.magic || c.scroll || c.elId < 0 || c.elId >= 8 || dealt <= 0.0f || c.p == null) {
            return;
        }
        if (!(t instanceof IMob) && !(t instanceof EntityLSBoss)) {
            return;
        }
        ElementMastery.addXp(c.p, c.elId, dealt);
    }

    /** Adds XP (whole points, fractions kept) and announces level-ups. */
    static void addXp(EntityPlayerMP p, int el, float amount) {
        if (el < 0 || el >= 8 || amount <= 0.0f || Magic.slotOf(p, el) < 0) {
            return;
        }
        NBTTagCompound m = Magic.magicData(p);
        int[] a = ElementMastery.arr(m, "em");
        int before = ElementMastery.levelOf(a[el] / 10);
        a[el] = (int)Math.min(2000000000L, (long)a[el] + (long)Math.round(amount * 10.0f));
        m.setIntArray("em", a);
        int after = ElementMastery.levelOf(a[el] / 10);
        if (after > before) {
            ElementMastery.levelUp(p, el, after);
        }
    }

    private static void levelUp(EntityPlayerMP p, int el, int lv) {
        String name = Magic.ELEMENT_NAME[el];
        String more = lv == MAX_LEVEL ? " §6Its Ultimate is now §f" + ElementPerks.ULT_NAME[el] + "§6!" : (lv == 3 || lv == 6 || lv == 9 ? " §eA branch is ready: open the Grimoire and click " + name + "." : "");
        p.sendMessage(new TextComponentString("§d✦ " + name + " mastery §f" + lv + "§d (+" + 3 * (lv - 1) + "% damage, -" + String.format("%.1f", 1.5f * (float)(lv - 1)) + "% mana)." + more));
        Fx.send(p.world, 12, Magic.ELEMENT_FX[el], p.posX, p.posY + 0.05, p.posZ, 0.0, 0.0, 0.0, 2.2, 0.0, 30, -1);
        Fx.sound(p, "minecraft:ui.toast.challenge_complete", 0.7f, 1.2f);
        Magic.sendWeave(p);
    }

    /** Op 30: pick a branch, a = el*16 + tier*4 + choice. Op 31: reset all branches of element a for coins. */
    static void act(EntityPlayerMP p, int op, int a) {
        if (!Stats.on(p.world) || p.isDead || !Magic.hasGrimoire(p)) {
            return;
        }
        if (op == 30) {
            ElementMastery.choose(p, a / 16, a % 16 / 4, a % 4);
        } else if (op == 31) {
            ElementMastery.respec(p, a);
        }
    }

    static boolean choose(EntityPlayerMP p, int el, int tier, int choice) {
        if (el < 0 || el >= 8 || tier < 0 || tier > 2 || choice < 1 || choice > 3) {
            return false;
        }
        if (Magic.slotOf(p, el) < 0) {
            p.sendStatusMessage(new TextComponentString("§7Learn " + Magic.ELEMENT_NAME[el] + " first."), true);
            return false;
        }
        if (ElementMastery.level(p, el) < TIER_LEVEL[tier]) {
            p.sendStatusMessage(new TextComponentString("§7" + Magic.ELEMENT_NAME[el] + " needs mastery " + TIER_LEVEL[tier] + "."), true);
            return false;
        }
        if (ElementMastery.pick(p, el, tier) != 0) {
            p.sendStatusMessage(new TextComponentString("§7Already chosen; reset this element's branches to choose again."), true);
            return false;
        }
        NBTTagCompound m = Magic.magicData(p);
        int[] t = ElementMastery.arr(m, "et");
        t[el] |= choice << tier * 2;
        m.setIntArray("et", t);
        ElementPerks.Perk k = ElementPerks.get(el, tier, choice);
        p.sendMessage(new TextComponentString("§d✦ " + Magic.ELEMENT_NAME[el] + ": §f" + k.name + "§7 - " + k.desc));
        Fx.at(p.world, 20, Magic.ELEMENT_FX[el], p.posX, p.posY + 1.0, p.posZ, 1.4);
        Fx.sound(p, "minecraft:block.enchantment_table.use", 1.0f, 1.0f);
        Magic.sendWeave(p);
        return true;
    }

    static int respecCost(EntityPlayer p, int el) {
        int n = 0;
        for (int tier = 0; tier < 3; ++tier) {
            if (ElementMastery.pick(p, el, tier) == 0) continue;
            ++n;
        }
        return n * RESPEC_PER_PICK;
    }

    static boolean respec(EntityPlayerMP p, int el) {
        if (el < 0 || el >= 8) {
            return false;
        }
        int cost = ElementMastery.respecCost(p, el);
        if (cost <= 0) {
            return false;
        }
        if (!p.capabilities.isCreativeMode && !Coins.spend(p, cost)) {
            p.sendStatusMessage(new TextComponentString("§7Resetting " + Magic.ELEMENT_NAME[el] + " costs " + cost + " coins."), true);
            return false;
        }
        NBTTagCompound m = Magic.magicData(p);
        int[] t = ElementMastery.arr(m, "et");
        t[el] = 0;
        m.setIntArray("et", t);
        p.sendMessage(new TextComponentString("§d" + Magic.ELEMENT_NAME[el] + " branches reset (" + cost + " coins). Mastery kept."));
        Magic.sendWeave(p);
        return true;
    }
}
