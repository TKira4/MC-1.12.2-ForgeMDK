/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.SpellGraph;
import com.imba.undyingarcana.SpellTerrain;
import java.util.function.IntFunction;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;

public final class SpellUltimate {
    public static final int MIN_RINGS = 10;
    public static final int NORMAL_RINGS = 5;
    public static final int SECOND_SLOT_LEVEL = 50;
    public static final int COOLDOWN = 1200;
    private static final double RANGE = 64.0;

    private SpellUltimate() {
    }

    public static int slots(int level) {
        return level >= 50 ? 2 : 1;
    }

    public static boolean allowed(int slot, int level, IntFunction<SpellGraph> graphs) {
        int seen = 0;
        for (int i = 0; i < slot; ++i) {
            SpellGraph o = graphs.apply(i);
            if (o == null || o.maxRings() < 10) continue;
            ++seen;
        }
        return seen < SpellUltimate.slots(level);
    }

    public static boolean qualifies(SpellGraph g, int baseRings) {
        return g.maxRings() >= 10 && baseRings >= g.maxRings();
    }

    public static long cooldownLeft(EntityPlayerMP p, NBTTagCompound m) {
        return p.capabilities.isCreativeMode ? 0L : Math.max(0L, m.getLong("ult_until") - p.world.getTotalWorldTime());
    }

    public static void cast(EntityPlayerMP p, int slot, SpellGraph g, NBTTagCompound m, float power) {
        Vec3d look;
        Vec3d end;
        int el2;
        m.setLong("ult_until", p.world.getTotalWorldTime() + 1200L);
        SpellGraph.Node main = g.mainShape();
        Magic.Spell sp = main != null ? SpellGraph.shapeSpell(main) : null;
        int el = main != null ? main.p[1] : Magic.element(p, 0);
        int n = el2 = main != null && main.p.length > 2 ? main.p[2] : -1;
        if (sp == null) {
            return;
        }
        SkillCtx c = Magic.prepareEl(p, slot, sp, el, el2);
        if (c == null) {
            return;
        }
        c.dmgMult *= power;
        float dmg = c.dmg(Math.max(10.0f, sp.damage()), false) * 3.5f;
        double R = 9.0 * Math.min(1.5, Math.max(1.0, (double)c.size));
        Vec3d eye = p.getPositionEyes(1.0f);
        RayTraceResult hit = p.world.rayTraceBlocks(eye, end = eye.add((look = p.getLookVec()).scale(64.0)), false, true, false);
        Vec3d at = hit != null && hit.hitVec != null ? hit.hitVec : end;
        double dist = at.distanceTo(eye);
        int travel = (int)Math.max(8.0, Math.min(22.0, dist / 3.2));
        Vec3d from = eye.add(look.scale(1.5)).addVector(0.0, -0.3, 0.0);
        Fx.sendFar(p.world, 4, c.el, from.x, from.y, from.z, at.x, at.y, at.z, 1.2, 0.0, travel + 4, -1, 160.0);
        Fx.sendFar(p.world, 36, c.el, from.x, from.y, from.z, at.x, at.y, at.z, 1.4, 0.0, travel, -1, 160.0);
        Fx.sound(p, "minecraft:entity.illusion_illager.cast_spell", 2.0f, 0.8f);
        Fx.sound(p, "minecraft:entity.firework.launch", 2.0f, 0.5f);
        Fx.sound(p, "minecraft:entity.evocation_illager.prepare_summon", 1.5f, 0.7f);
        Fx.shake(p.world, p.posX, p.posY, p.posZ, 12.0, 0.8f, 8);
        p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 ULTIMATE \u00a7f" + c.name), true);
        p.world.getMinecraftServer().getPlayerList().sendMessage(new TextComponentString("\u00a7b\u2726 " + p.getName() + " unleashed a Grimoire Ultimate: \u00a7f" + c.name));
        SkillServer.schedule(travel, () -> SpellUltimate.detonate(c, at, R, dmg));
    }

    private static void detonate(SkillCtx c, Vec3d at, double R, float dmg) {
        if (c.p == null || c.p.world != c.w) {
            return;
        }
        Fx.sendFar(c.w, 25, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R, 0.0, 120, -1, 220.0);
        Fx.shake(c.w, at.x, at.y, at.z, 90.0, 3.0f, 30);
        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 8.0f, 0.5f);
        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.lightning.thunder", 6.0f, 0.6f);
        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.enderdragon.growl", 4.0f, 0.5f);
        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.wither.spawn", 3.0f, 0.6f);
        SpellUltimate.hurt(c, at, R * 1.4, dmg, 2.2);
        SpellTerrain.crater(c, at, R * 0.45);
        SpellArts.onImpact(c, at, R);
        SkillServer.schedule(8, () -> {
            SpellUltimate.hurtRing(c, at, R * 1.4, R * 3.0, dmg * 0.35f, 1.4);
            Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 6.0f, 0.35f);
        });
        SkillServer.schedule(18, () -> {
            SpellUltimate.hurtRing(c, at, R * 3.0, R * 4.6, dmg * 0.15f, 0.9);
            Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.lightning.thunder", 5.0f, 0.4f);
        });
    }

    private static void hurt(SkillCtx c, Vec3d at, double r, float dmg, double push) {
        for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r, 6.0, 12.0)) {
            double d = t.getDistance(at.x, at.y, at.z);
            float f = (float)(1.0 - 0.6 * Math.min(1.0, d / r));
            SkillShapes.Hit h = new SkillShapes.Hit();
            h.push = push;
            h.lift = 0.7;
            h.from = at;
            h.stagger = true;
            SkillShapes.damage(c, t, dmg * f, h);
        }
    }

    private static void hurtRing(SkillCtx c, Vec3d at, double r0, double r1, float dmg, double push) {
        for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r1, 6.0, 10.0)) {
            if (t.getDistance(at.x, at.y, at.z) < r0) continue;
            SkillShapes.Hit h = new SkillShapes.Hit();
            h.push = push;
            h.from = at;
            SkillShapes.damage(c, t, dmg, h);
        }
    }
}

