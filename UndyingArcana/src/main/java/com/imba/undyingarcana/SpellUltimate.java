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

    /** Ultimate base by the shape's role (single target 11, area 9, other 10), not by its own base damage. */
    static final float[] ULT_BASE = new float[]{11.0f, 9.0f, 11.0f, 9.0f, 9.0f, 10.0f, 10.0f, 10.0f, 9.0f, 11.0f, 10.0f, 10.0f, 10.0f, 9.0f, 9.0f, 10.0f, 11.0f};

    static float ultBase(Magic.Spell sp) {
        return ULT_BASE[Math.max(0, Math.min(ULT_BASE.length - 1, sp.shape))] * (1.0f + 0.1f * (float)sp.pw);
    }

    /** Ultimate announcements go to players within 96 blocks, not the whole server. */
    static void tellNear(EntityPlayerMP p, net.minecraft.util.text.ITextComponent msg) {
        for (net.minecraft.entity.player.EntityPlayer o : p.world.playerEntities) {
            if (o.getDistanceSq(p) <= 96.0 * 96.0) {
                o.sendMessage(msg);
            }
        }
    }

    public static void cast(EntityPlayerMP p, int slot, SpellGraph g, NBTTagCompound m, float power) {
        net.minecraft.entity.player.EntityPlayer prevOwner = SkillServer.pushOwner(p);
        try {
            castOwn(p, slot, g, m, power);
        }
        finally {
            SkillServer.popOwner(prevOwner);
        }
    }

        private static void castOwn(EntityPlayerMP p, int slot, SpellGraph g, NBTTagCompound m, float power) {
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
        sp.pw = Math.min(sp.pw, Magic.powerCap(p));
        SkillCtx c = Magic.prepareEl(p, slot, sp, el, el2);
        if (c == null) {
            return;
        }
        c.dmgMult *= power;
        c.breaker = sp.has(11);
        float dmg = c.dmg(SpellUltimate.ultBase(sp), false) * 3.5f;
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
        SpellUltimate.tellNear(p, new TextComponentString("\u00a7b\u2726 " + p.getName() + " unleashed a Grimoire Ultimate: \u00a7f" + c.name));
        int ultEl = SpellUltimate.ultElement(p, el);
        if (ultEl >= 0) {
            SpellUltimate.tellNear(p, new TextComponentString("\u00a76\u2726 " + ElementPerks.ULT_NAME[ultEl] + "!"));
            SkillServer.schedule(travel, () -> SpellUltimate.elemental(ultEl, c, at, R, dmg));
            return;
        }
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
        ElementalWorld.impact(c, at, R * 1.25, dmg, true);
        SpellArts.onImpact(c, at, R);
        SkillServer.schedule(8, () -> {
            SpellUltimate.hurtRing(c, at, R * 1.4, R * 3.0, dmg * 0.35f, 1.4);
            Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 6.0f, 0.35f);
        });
        SkillServer.schedule(18, () -> {
            SpellUltimate.hurtRing(c, at, R * 3.0, R * 4.6, dmg * 0.15f, 0.9);
            Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.lightning.thunder", 5.0f, 0.4f);
        });
        // Sustain elemental damage, burn/freeze/shock/poison and world pulses for the full 120t (6s) dome
        ElementalWorld.sustainExplosion(c, at, R * 1.25, dmg * 0.75f, 24, 96, 12, true);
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

    private static java.util.List<EntityLivingBase> foes(SkillCtx c, Vec3d at, double r) {
        return SkillShapes.around(c.w, at.x, at.y, at.z, r, 6.0, 12.0);
    }

    private static boolean alive(SkillCtx c) {
        return c.p != null && !c.p.isDead && c.p.world == c.w;
    }

    /** The element whose own Ultimate replaces the common one (main element at mastery 10), or -1. */
    static int ultElement(net.minecraft.entity.player.EntityPlayer p, int el) {
        return el >= 0 && el < 8 && ElementMastery.level(p, el) >= ElementMastery.MAX_LEVEL ? el : -1;
    }

    /** Level 10 mastery Ultimates: same budget as the common one, spent the element's own way. */
    static void elemental(int el, SkillCtx c, Vec3d at, double R, float dmg) {
        if (!SpellUltimate.alive(c)) {
            return;
        }
        java.util.Random rng = c.w.rand;
        Fx.shake(c.w, at.x, at.y, at.z, 70.0, 2.0f, 20);
        switch (el) {
            case 0: {
                Vec3d sun = at.addVector(0.0, 7.0, 0.0);
                Fx.sendFar(c.w, 25, c.el, sun.x, sun.y, sun.z, 0.0, 0.0, 0.0, 2.5, 0.0, 80, -1, 200.0);
                Fx.sound(c.w, sun.x, sun.y, sun.z, "minecraft:entity.blaze.ambient", 4.0f, 0.4f);
                SkillServer.repeat(10, 10, 8, k -> {
                    if (!SpellUltimate.alive(c)) {
                        return;
                    }
                    for (int i = 0; i < 3; ++i) {
                        double a = rng.nextDouble() * Math.PI * 2.0;
                        double d = rng.nextDouble() * R;
                        Vec3d hit = new Vec3d(at.x + Math.cos(a) * d, SkillShapes.ground(c.w, at.x + Math.cos(a) * d, at.y + 4.0, at.z + Math.sin(a) * d), at.z + Math.sin(a) * d);
                        Fx.send(c.w, 4, c.el, sun.x, sun.y, sun.z, hit.x, hit.y, hit.z, 0.8, 0.0, 6, -1);
                        Fx.at(c.w, 24, c.el, hit.x, hit.y, hit.z, 3.0);
                        SpellUltimate.hurt(c, hit, 3.0, dmg * 0.12f, 0.6);
                        ElementalWorld.impact(c, hit, 2.8, dmg * 0.12f, false);
                    }
                    Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 3.0f, 0.8f);
                });
                SkillServer.schedule(84, () -> {
                    if (!SpellUltimate.alive(c)) {
                        return;
                    }
                    Fx.sendFar(c.w, 25, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R, 0.0, 100, -1, 220.0);
                    Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 8.0f, 0.5f);
                    SpellUltimate.hurt(c, at, R * 1.2, dmg * 0.6f, 2.0);
                    ElementalWorld.impact(c, at, R * 1.25, dmg * 0.6f, true);
                    ElementalWorld.sustainExplosion(c, at, R * 1.2, dmg * 0.7f, 12, 88, 12, true);
                });
                break;
            }
            case 1: {
                Fx.sendFar(c.w, 34, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 1.4, 0.0, 60, -1, 200.0);
                Fx.sound(c.w, at.x, at.y, at.z, "minecraft:block.glass.place", 6.0f, 0.4f);
                ElementalWorld.impact(c, at, R * 1.25, dmg * 0.3f, true);
                java.util.List<EntityLivingBase> frozen = SpellUltimate.foes(c, at, R * 1.4);
                long now = c.w.getTotalWorldTime();
                for (EntityLivingBase t : frozen) {
                    SkillStatus.d(t).setLong("za_st_frozen", now + 60L);
                    t.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.SLOWNESS, 60, 7, false, false));
                    Fx.send(c.w, Fx.v(6, 4), 2, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, (double)t.height + 0.5, (double)t.width + 0.5, 60, -1);
                    SkillShapes.damage(c, t, dmg * 0.3f, SkillShapes.hit().noStatus());
                }
                ElementalWorld.sustainExplosion(c, at, R * 1.35, dmg * 0.25f, 12, 48, 12, true);
                SkillServer.schedule(60, () -> {
                    if (!SpellUltimate.alive(c)) {
                        return;
                    }
                    Fx.sound(c.w, at.x, at.y, at.z, "minecraft:block.glass.break", 6.0f, 0.5f);
                    for (EntityLivingBase t : frozen) {
                        if (t.isDead) continue;
                        SkillStatus.d(t).setLong("za_st_frozen", 0L);
                        Fx.at(c.w, Fx.v(3, 1), 2, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 2.5);
                        SkillShapes.damage(c, t, dmg * 0.55f * 1.8f, SkillShapes.hit().noStatus());
                    }
                });
                break;
            }
            case 2: {
                SkillServer.repeat(0, 5, 12, k -> {
                    if (!SpellUltimate.alive(c)) {
                        return;
                    }
                    EntityLivingBase best = null;
                    for (EntityLivingBase t : SpellUltimate.foes(c, at, R * 1.6)) {
                        if (best != null && t.getHealth() <= best.getHealth()) continue;
                        best = t;
                    }
                    Vec3d hit = best != null ? new Vec3d(best.posX, best.posY, best.posZ) : at;
                    Fx.sendFar(c.w, 15, 3, hit.x, hit.y + 18.0, hit.z, hit.x, hit.y, hit.z, 1.8, 0.0, 6, -1, 200.0);
                    Fx.sound(c.w, hit.x, hit.y, hit.z, "minecraft:entity.lightning.thunder", 4.0f, 0.9f + 0.05f * (float)k);
                    if (best != null) {
                        SkillShapes.damage(c, best, dmg * 0.35f, SkillShapes.hit());
                    }
                    SpellUltimate.hurt(c, hit, 2.0, dmg * 0.15f, 0.4);
                    ElementalWorld.impact(c, hit, 2.6, dmg * 0.25f, false);
                });
                break;
            }
            case 3: {
                Fx.sendFar(c.w, 34, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 1.2, 0.0, 100, -1, 200.0);
                SkillServer.repeat(0, 2, 50, k -> {
                    if (!SpellUltimate.alive(c)) {
                        return;
                    }
                    for (EntityLivingBase t : SpellUltimate.foes(c, at, R * 2.0)) {
                        SkillShapes.pull(t, at.x, at.z, 0.35);
                    }
                    if (k % 10 == 0) {
                        Fx.at(c.w, 21, c.el, at.x, at.y + 1.0, at.z, R);
                        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.enderdragon.flap", 3.0f, 0.6f);
                        ElementalWorld.pulseWorld(c, at, R * 1.1, ElementalWorld.WIND);
                        for (EntityLivingBase t : SpellUltimate.foes(c, at, R)) {
                            SkillShapes.damage(c, t, dmg * 0.12f, SkillShapes.hit().noFx());
                        }
                    }
                });
                SkillServer.schedule(102, () -> {
                    if (!SpellUltimate.alive(c)) {
                        return;
                    }
                    ElementalWorld.impact(c, at, R * 1.2, dmg * 0.4f, true);
                    for (EntityLivingBase t : SpellUltimate.foes(c, at, R * 1.4)) {
                        SkillShapes.damage(c, t, dmg * 0.4f, SkillShapes.hit());
                        t.motionY = 1.4;
                        t.velocityChanged = true;
                    }
                    Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 5.0f, 0.8f);
                });
                break;
            }
            case 4: {
                for (int ring = 0; ring < 3; ++ring) {
                    int n = ring;
                    SkillServer.schedule(10 * ring, () -> {
                        if (!SpellUltimate.alive(c)) {
                            return;
                        }
                        double r0 = n == 0 ? 0.0 : R * 0.8 * (double)n;
                        double r1 = R * 0.8 * (double)(n + 1);
                        Fx.sendFar(c.w, 24, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r1, 0.0, 14, -1, 200.0);
                        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 5.0f, 0.4f);
                        ElementalWorld.impact(c, at, Math.min(7.5, r1 * 0.6), dmg * 0.35f, true);
                        for (EntityLivingBase t : SpellUltimate.foes(c, at, r1)) {
                            if (t.getDistance(at.x, at.y, at.z) < r0) continue;
                            SkillShapes.damage(c, t, dmg * 0.5f, SkillShapes.hit());
                            if (n != 2) continue;
                            t.motionY = 1.1;
                            t.velocityChanged = true;
                        }
                    });
                }
                ElementalWorld.sustainExplosion(c, at, R * 1.1, dmg * 0.3f, 34, 48, 12, false);
                break;
            }
            case 5: {
                Fx.sendFar(c.w, 34, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 1.6, 0.0, 80, -1, 200.0);
                Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.wither.ambient", 4.0f, 0.5f);
                ElementalWorld.impact(c, at, R * 1.3, dmg * 0.25f, true);
                SkillServer.repeat(0, 10, 8, k -> {
                    if (!SpellUltimate.alive(c)) {
                        return;
                    }
                    if (k % 2 == 0) {
                        ElementalWorld.pulseWorld(c, at, R * 1.2, ElementalWorld.SHADOW);
                    }
                    float dealt = 0.0f;
                    for (EntityLivingBase t : SpellUltimate.foes(c, at, R * 1.6)) {
                        if (t instanceof net.minecraft.entity.EntityLiving) {
                            ((net.minecraft.entity.EntityLiving)t).setAttackTarget(null);
                        }
                        t.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.BLINDNESS, 30, 0, false, false));
                        float before = t.getHealth();
                        SkillShapes.damage(c, t, dmg * 0.15f, SkillShapes.hit().noFx());
                        dealt += Math.max(0.0f, before - t.getHealth());
                    }
                    c.p.heal(dealt * 0.1f);
                });
                break;
            }
            case 6: {
                ElementalWorld.impact(c, at, R * 1.3, dmg * 0.3f, true);
                java.util.List<EntityLivingBase> foes = SpellUltimate.foes(c, at, R * 1.6);
                int n = 0;
                for (EntityLivingBase t : foes) {
                    if (n >= 20) break;
                    int delay = 2 * n++;
                    SkillServer.schedule(delay, () -> {
                        if (!SpellUltimate.alive(c) || t.isDead) {
                            return;
                        }
                        Fx.sendFar(c.w, 36, c.el, t.posX, t.posY + 14.0, t.posZ, t.posX, t.posY, t.posZ, 1.2, 0.0, 10, -1, 200.0);
                        SkillShapes.damage(c, t, dmg * 0.9f, SkillShapes.hit());
                    });
                }
                Fx.sound(c.w, at.x, at.y, at.z, "minecraft:block.beacon.power_select", 5.0f, 1.2f);
                net.minecraft.util.math.AxisAlignedBB box = new net.minecraft.util.math.AxisAlignedBB(at.x - R * 1.6, at.y - 6.0, at.z - R * 1.6, at.x + R * 1.6, at.y + 10.0, at.z + R * 1.6);
                for (net.minecraft.entity.player.EntityPlayer pl : c.w.getEntitiesWithinAABB(net.minecraft.entity.player.EntityPlayer.class, box)) {
                    pl.heal(pl.getMaxHealth() * 0.3f);
                }
                Fx.send(c.w, Fx.FIELD, c.el, at.x, at.y + 0.1, at.z, 0.0, 0.0, 0.0, R * 1.1, 0.0, 80, -1);
                ElementalWorld.sustainExplosion(c, at, R * 1.1, dmg * 0.35f, 16, 72, 12, true);
                break;
            }
            default: {
                SkillServer.repeat(0, 10, 12, k -> {
                    if (!SpellUltimate.alive(c)) {
                        return;
                    }
                    double r = R * (0.5 + 1.1 * (double)k / 11.0);
                    Fx.send(c.w, 13, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r, 0.0, 14, -1);
                    if (k % 2 == 0) {
                        ElementalWorld.pulseWorld(c, at, Math.min(7.0, r), ElementalWorld.POISON);
                    }
                    for (EntityLivingBase t : SpellUltimate.foes(c, at, r)) {
                        t.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.POISON, 60, 1, false, false));
                        SkillShapes.damage(c, t, dmg * 0.09f, SkillShapes.hit().noStatus().noFx());
                    }
                });
            }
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

