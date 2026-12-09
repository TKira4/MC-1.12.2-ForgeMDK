package com.imba.undyingarcana;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.TextComponentString;

/**
 * Horde adaptation, per player: the undead learn the element you lean on. Spell damage you deal to UA zombies and
 * bosses is remembered per element (fading with a half-life). When one element takes a large share of it, zombies
 * resist that element from you (I/II/III) and take extra damage from its counter element.
 * Data lives in ua_stats/mg: "ad" = recent damage per element in tenths, "adT" = world time of the last update.
 */
final class Adaptation {
    /** Counter element: fire-ice, lightning-earth, wind-poison, shadow-holy. */
    static final int[] COUNTER = new int[]{1, 0, 4, 7, 2, 6, 5, 3};
    static final String[] LEVEL = new String[]{"", "I", "II", "III"};

    private Adaptation() {
    }

    static Balance.Config cfg() {
        return Balance.get();
    }

    /** Recent spell damage per element, faded to now. */
    static float[] recent(EntityPlayer p) {
        NBTTagCompound m = Magic.magicData(p);
        int[] a = m.getIntArray("ad");
        float[] v = new float[8];
        if (a.length < 8) {
            return v;
        }
        long dt = Math.max(0L, p.world.getTotalWorldTime() - m.getLong("adT"));
        double k = Math.pow(0.5, (double)dt / (double)Math.max(1, Adaptation.cfg().adaptHalfLife));
        for (int i = 0; i < 8; ++i) {
            v[i] = (float)((double)a[i] / 10.0 * k);
        }
        return v;
    }

    static void store(EntityPlayer p, float[] v) {
        int[] a = new int[8];
        for (int i = 0; i < 8; ++i) {
            a[i] = Math.round(Math.min(2.0E8f, v[i] * 10.0f));
        }
        NBTTagCompound m = Magic.magicData(p);
        m.setIntArray("ad", a);
        m.setLong("adT", p.world.getTotalWorldTime());
    }

    /** 0 = none, else element * 4 + level (1-3). */
    static int state(EntityPlayer p) {
        if (p == null || !Adaptation.cfg().adaptEnabled) {
            return 0;
        }
        return Adaptation.stateOf(Adaptation.recent(p));
    }

    static int stateOf(float[] v) {
        float total = 0.0f;
        int best = 0;
        for (int i = 0; i < 8; ++i) {
            total += v[i];
            if (v[i] <= v[best]) continue;
            best = i;
        }
        if (total < (float)Adaptation.cfg().adaptMinDamage || total <= 0.0f) {
            return 0;
        }
        float share = v[best] * 100.0f / total;
        int[] th = Adaptation.cfg().adaptThresholds;
        int lv = 0;
        for (int i = 0; i < 3 && i < th.length; ++i) {
            if (share <= (float)th[i]) continue;
            lv = i + 1;
        }
        return lv == 0 ? 0 : best * 4 + lv;
    }

    static int element(int state) {
        return state == 0 ? -1 : state / 4;
    }

    static int level(int state) {
        return state % 4;
    }

    static float resist(int lv) {
        int[] r = Adaptation.cfg().adaptResist;
        return lv <= 0 || r.length < lv ? 0.0f : (float)r[lv - 1] / 100.0f;
    }

    /** Damage multiplier for a spell of element el cast by p. */
    static float mult(EntityPlayer p, int el) {
        int s = Adaptation.state(p);
        if (s == 0 || el < 0 || el >= 8) {
            return 1.0f;
        }
        int ae = Adaptation.element(s);
        if (el == ae) {
            return 1.0f - Adaptation.resist(Adaptation.level(s));
        }
        if (el == COUNTER[ae]) {
            return 1.0f + (float)Adaptation.cfg().adaptCounterBonus / 100.0f;
        }
        return 1.0f;
    }

    static boolean adapts(Entity t) {
        return t instanceof EntityUAZombie || t instanceof EntityLSBoss;
    }

    /** Remembers spell damage dealt; called with the real HP lost. */
    static void record(SkillCtx c, EntityLivingBase t, float dealt) {
        if (c == null || c.p == null || !c.magic || c.elId < 0 || c.elId >= 8 || dealt <= 0.0f || !Adaptation.adapts(t) || !Adaptation.cfg().adaptEnabled) {
            return;
        }
        float[] v = Adaptation.recent(c.p);
        int before = Adaptation.stateOf(v);
        v[c.elId] += dealt;
        Adaptation.store(c.p, v);
        int after = Adaptation.stateOf(v);
        if (after != before) {
            Adaptation.announce(c.p, before, after);
        }
    }

    static String describe(int s) {
        if (s == 0) {
            return "§7The horde has not adapted to you.";
        }
        int e = Adaptation.element(s);
        int lv = Adaptation.level(s);
        int ce = COUNTER[e];
        return "§cThe horde adapted to your " + Magic.ELEMENT_NAME[e] + " (" + LEVEL[lv] + "): -" + Math.round(Adaptation.resist(lv) * 100.0f)
                + "% damage. §aIt fears " + Magic.ELEMENT_NAME[ce] + " (+" + Adaptation.cfg().adaptCounterBonus + "%).";
    }

    static void announce(EntityPlayerMP p, int before, int after) {
        if (after == 0) {
            p.sendMessage(new TextComponentString("§aThe horde forgot your " + Magic.ELEMENT_NAME[Adaptation.element(before)] + ": no more resistance."));
            return;
        }
        p.sendMessage(new TextComponentString(Adaptation.describe(after)));
        Fx.sound(p, after > before ? "minecraft:entity.zombie_villager.converted" : "minecraft:entity.zombie.ambient", 0.8f, 0.7f);
    }

    /** Hurt hook for UA zombies and bosses: scales a spell hit by the caster's adaptation, with feedback. */
    static float onHurt(EntityLivingBase t, DamageSource s) {
        SkillCtx c = SpellHit.current;
        if (c == null || c.p == null || !c.magic || c.elId < 0 || s.getTrueSource() != c.p || !Adaptation.adapts(t)) {
            return 1.0f;
        }
        float m = Adaptation.mult(c.p, c.elId);
        if (m == 1.0f) {
            return m;
        }
        long now = t.world.getTotalWorldTime();
        NBTTagCompound d = t.getEntityData();
        if (now - d.getLong("ua_adFx") >= 15L) {
            d.setLong("ua_adFx", now);
            double y = t.posY + (double)t.height * 0.5;
            if (m < 1.0f) {
                Fx.at(t.world, 34, Magic.ELEMENT_FX[c.elId], t.posX, y, t.posZ, (double)t.width * 1.5);
                Fx.sound(t.world, t.posX, y, t.posZ, "minecraft:item.shield.block", 0.6f, 1.4f);
            } else {
                Fx.at(t.world, Fx.v(3, 4), Magic.ELEMENT_FX[c.elId], t.posX, y, t.posZ, (double)t.width * 1.2);
                Fx.sound(t.world, t.posX, y, t.posZ, "minecraft:entity.player.attack.crit", 0.8f, 1.2f);
            }
        }
        return m;
    }
}
