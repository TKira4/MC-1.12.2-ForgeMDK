/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.ArmoryMoves;
import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.GunLogic;
import com.imba.undyingarcana.LegendArts;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillEvents;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SkillStatus;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

public final class SkillMoves {
    static final Random RNG = new Random();

    private SkillMoves() {
    }

    public static void cast(SkillCtx c) {
        if (ArmoryMoves.cast(c)) {
            return;
        }
        switch (c.slot) {
            case 0: {
                SkillMoves.quick(c);
                break;
            }
            case 2: {
                SkillMoves.art(c);
                break;
            }
            default: {
                int ev;
                SkillMoves.heavy(c);
                if (!c.legend.isEmpty()) {
                    SkillMoves.legend(c);
                }
                if ((ev = Math.max(c.er, c.rr)) >= 2) {
                    Fx.send(c.w, 12, 12, c.p.posX, c.p.posY + 0.05, c.p.posZ, 0.0, 0.0, 0.0, ev >= 4 ? 4.0 : 2.8, 0.0, 16, -1);
                }
                if (ev < 4) break;
                Fx.send(c.w, 7, 12, c.p.posX, c.p.posY, c.p.posZ, 0.0, 0.0, 0.0, 1.4, 2.6, 12, -1);
                SkillMoves.snd(c, "minecraft:entity.firework.twinkle", 1.0f, 0.8f);
            }
        }
    }

    static void snd(SkillCtx c, String id, float v, float pitch) {
        Fx.sound(c.p, id, v, pitch);
    }

    static void at(SkillCtx c, int kind, double x, double y, double z, double size) {
        Fx.at(c.w, kind, c.el, x, y, z, size);
    }

    static void fx(SkillCtx c, int kind, int el, double x, double y, double z, double ax, double ay, double az, double size, double extra, int dur) {
        Fx.send(c.w, kind, el, x, y, z, ax, ay, az, size, extra, dur, -1);
    }

    static Vec3d hdir(SkillCtx c) {
        return new Vec3d(c.lx, 0.0, c.lz);
    }

    static Vec3d chest(EntityPlayer p) {
        return new Vec3d(p.posX, p.posY + 1.1, p.posZ);
    }

    static void shake(SkillCtx c, double radius, float power, int ticks) {
        Fx.shake(c.w, c.p.posX, c.p.posY, c.p.posZ, radius, power, ticks);
    }

    static void effect(EntityLivingBase e, Potion pot, int ticks, int amp) {
        if (pot != null) {
            e.addPotionEffect(new PotionEffect(pot, ticks, amp, false, true));
        }
    }

    static void debuffArea(SkillCtx c, double x, double y, double z, double r, Potion pot, int ticks, int amp) {
        for (EntityLivingBase t : SkillShapes.around(c.w, x, y, z, r)) {
            t.addPotionEffect(new PotionEffect(pot, ticks, amp, false, false));
        }
    }

    static List<EntityPlayer> allies(SkillCtx c, double r) {
        return c.w.getEntitiesWithinAABB(EntityPlayer.class, c.p.getEntityBoundingBox().grow(r, 3.0, r));
    }

    static void onLanding(EntityPlayerMP p, int minDelay, int maxDelay, Runnable r) {
        if (Forms.form(p) < 0) {
            WeaponKit.sendSkillPose(p, WeaponKit.SKX_LEAP, Math.min(30, maxDelay), 0);
        }
        Runnable[] poll = new Runnable[1];
        int[] k = new int[]{0};
        poll[0] = () -> {
            k[0] = k[0] + 1;
            p.fallDistance = 0.0f;
            if (p.isDead) {
                return;
            }
            if (k[0] >= minDelay && p.onGround || k[0] >= maxDelay) {
                if (Forms.form(p) < 0) {
                    WeaponKit.sendSkillPose(p, WeaponKit.SKX_SLAM, 14, 3);
                }
                r.run();
            } else {
                SkillServer.schedule(1, poll[0]);
            }
        };
        SkillServer.schedule(1, poll[0]);
    }

    static Vec3d aimGround(SkillCtx c, double range) {
        Vec3d a = SkillShapes.aim(c.p, range);
        double gy = SkillShapes.ground(c.w, a.x, a.y + 0.5, a.z);
        return new Vec3d(a.x, gy, a.z);
    }

    static EntitySkillBolt arrow(SkillCtx c, double x, double y, double z, double vx, double vy, double vz, double dmg, boolean fire) {
        return SkillMoves.arrow(c, x, y, z, vx, vy, vz, dmg, fire, null, 0.2);
    }

    static EntitySkillBolt arrow(SkillCtx c, double x, double y, double z, double vx, double vy, double vz, double dmg, boolean fire, EntityLivingBase target, double homing) {
        EntitySkillBolt b = new EntitySkillBolt(c, "arrow", 3, 0.3f, x, y, z, new Vec3d(vx, vy, vz));
        b.damage = (float)dmg;
        b.maxLife = 40;
        b.homing = homing;
        b.target = target;
        b.fire = fire || c.flame ? 4 : 0;
        c.w.spawnEntity(b);
        return b;
    }

    static List<EntityLivingBase> aimTargets(SkillCtx c, double range, double minDot) {
        Vec3d eye = new Vec3d(c.p.posX, c.eyeY(), c.p.posZ);
        Vec3d look = c.p.getLookVec();
        ArrayList<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        HashMap<EntityLivingBase, Double> score = new HashMap<EntityLivingBase, Double>();
        for (EntityLivingBase t : SkillShapes.around(c.w, c.p.posX, c.p.posY, c.p.posZ, range, 8.0, 8.0)) {
            double dot;
            Vec3d to = new Vec3d(t.posX, t.posY + (double)t.height * 0.5, t.posZ).subtract(eye);
            double d = to.lengthVector();
            if (d < 0.5 || !((dot = look.dotProduct(to.scale(1.0 / d))) >= minDot) || !c.p.canEntityBeSeen(t)) continue;
            out.add(t);
            score.put(t, dot - d * 0.004);
        }
        out.sort((a, b) -> Double.compare((Double)score.get(b), (Double)score.get(a)));
        return out;
    }

    static EntityLivingBase pick(List<EntityLivingBase> list, int i) {
        if (list.isEmpty()) {
            return null;
        }
        if (list.size() == 1 || i % 2 == 0) {
            return list.get(0);
        }
        return list.get(1 + i / 2 % (list.size() - 1));
    }

    static void rain(SkillCtx c, double cx, double cy, double cz, double spread, int count, double dmg, boolean fire) {
        for (int i = 0; i < count; ++i) {
            double ox = (RNG.nextDouble() * 2.0 - 1.0) * spread;
            double oz = (RNG.nextDouble() * 2.0 - 1.0) * spread;
            SkillMoves.arrow(c, cx + ox, cy + 9.0 + RNG.nextDouble() * 3.0, cz + oz, (RNG.nextDouble() - 0.5) * 0.2, -2.8, (RNG.nextDouble() - 0.5) * 0.2, dmg, fire, null, 0.12);
        }
    }

    public static EntitySkillBolt bolt(SkillCtx c, String move, int look, float size, double speed, Vec3d dir, float dmg) {
        Vec3d d = dir.normalize();
        double x = c.p.posX + d.x * 0.8;
        double y = c.eyeY() - 0.15 + d.y * 0.8;
        double z = c.p.posZ + d.z * 0.8;
        EntitySkillBolt b = new EntitySkillBolt(c, move, look, size, x, y, z, d.scale(speed));
        b.damage = dmg;
        b.maxLife = (int)(34.0 / Math.max(0.4, speed)) + 6;
        c.w.spawnEntity(b);
        Fx.at(c.w, 23, c.el, x, y, z, 0.4);
        return b;
    }

    public static EntitySkillBolt bullet(SkillCtx c, String move, Vec3d from, Vec3d dir, double speed, float dmg, int pierce, int life) {
        int look;
        int n = look = "shell".equals(move) ? 2 : 1;
        float size = "shell".equals(move) ? 0.45f : ("pellet".equals(move) ? 0.14f : 0.2f);
        EntitySkillBolt b = new EntitySkillBolt(c, move, look, size, from.x, from.y, from.z, dir.normalize().scale(speed));
        b.damage = dmg;
        b.pierce = pierce;
        b.maxLife = life;
        c.w.spawnEntity(b);
        return b;
    }

    static Vec3d muzzle(SkillCtx c) {
        Vec3d l = c.p.getLookVec();
        return new Vec3d(c.p.posX + l.x * 0.9, c.eyeY() - 0.15 + l.y * 0.9, c.p.posZ + l.z * 0.9);
    }

    static boolean head(Entity b, EntityLivingBase t) {
        return t.height >= 0.9f && b.posY >= t.posY + (double)t.getEyeHeight() - 0.35;
    }

    private static Entity byId(SkillCtx c, int id) {
        return c.w.getEntityByID(id);
    }

    private static void quick(SkillCtx c) {
        double[] st = SkillCatalog.quickStats(c.in);
        EntityPlayerMP p = c.p;
        float base = c.dmg(st[0], false);
        switch (c.in.family) {
            case "blade": {
                boolean rapier = "rapier".equals(c.in.type);
                float dmg = rapier ? base * 1.2f : base;
                double dist = st[1] * (double)c.size * (rapier ? 1.4 : 1.0);
                Vec3d from = new Vec3d(p.posX, p.posY + 1.0, p.posZ);
                double go = Math.max(1.0, SkillShapes.freeDistance(p, c.lx, c.lz, dist));
                double v = SkillShapes.dashSpeed(p, go);
                SkillShapes.launch(p, c.lx * v, p.onGround ? 0.12 : p.motionY, c.lz * v);
                Set<Integer> once = SkillShapes.set();
                SkillShapes.line(c, from, SkillMoves.hdir(c), go + 1.2, rapier ? 1.0 : 1.4, dmg, SkillShapes.hit().push(0.2), once);
                SkillMoves.fx(c, 9, c.el, p.posX, p.posY, p.posZ, p.posX + c.lx * go, p.posY, p.posZ + c.lz * go, 0.0, 0.0, 4);
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 1.4f);
                SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 0.5f, 1.8f);
                SkillServer.schedule(3, () -> {
                    SkillMoves.fx(c, 0, c.el, p.posX, p.posY + 1.1, p.posZ, c.lx, 0.0, c.lz, 2.6, 2.6, 3);
                    SkillShapes.areaOnce(c, p.posX, p.posY, p.posZ, 2.5, dmg * 0.6f, SkillShapes.hit(), once);
                    if ("katana".equals(c.in.type)) {
                        SkillMoves.fx(c, 1, c.el, p.posX + c.lx * 1.5, p.posY + 1.1, p.posZ + c.lz * 1.5, c.lx, 0.0, c.lz, 1.3, 0.0, 4);
                    }
                    SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 0.8f, 1.3f);
                });
                if ("dagger".equals(c.in.type)) {
                    SkillMoves.effect(p, MobEffects.INVISIBILITY, 20, 0);
                }
                if ("parrying_dagger".equals(c.in.type)) {
                    SkillMoves.effect(p, MobEffects.RESISTANCE, 30, 0);
                }
                if (!"saber".equals(c.in.type)) break;
                SkillServer.schedule(7, () -> {
                    SkillMoves.fx(c, 0, c.el, p.posX, p.posY + 1.0, p.posZ, c.lx, 0.0, c.lz, 2.4, 2.4, 3);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, 2.5, dmg * 0.4f, SkillShapes.hit().noFx());
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.8f, 1.7f);
                });
                break;
            }
            case "heavy": {
                double r = st[1] * (double)c.size;
                float dmg = base;
                double x = p.posX;
                double y = p.posY;
                double z = p.posZ;
                SkillMoves.fx(c, 2, c.el, x, y, z, 0.0, 0.0, 0.0, r, 0.0, 6);
                Fx.at(c.w, 17, c.el, x, y, z, 2.0);
                SkillMoves.shake(c, 12.0, 0.8f, 6);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.6f, 1.4f);
                SkillMoves.snd(c, "minecraft:block.anvil.land", 0.5f, 0.6f);
                Set<Integer> once = SkillShapes.set();
                SkillServer.repeat(0, 2, 3, i -> SkillShapes.areaOnce(c, x, y, z, r * (double)(i + 1) / 3.0, dmg, SkillShapes.hit().lift(0.45).push(0.25), once));
                break;
            }
            case "polearm": {
                boolean staff = "staff".equals(c.in.type);
                double len = st[1] * (double)c.size;
                Vec3d from = new Vec3d(p.posX, p.posY + 1.2, p.posZ);
                Vec3d dir = c.look.normalize();
                Vec3d end = from.add(dir.scale(len));
                RayTraceResult rt = c.w.rayTraceBlocks(from, end, false, true, false);
                if (rt != null) {
                    end = rt.hitVec;
                    len = end.distanceTo(from);
                }
                SkillShapes.line(c, from, dir, len, 1.0, base, SkillShapes.hit().push(staff ? 1.1 : 0.35), null);
                SkillShapes.launch(p, c.lx * 0.6, p.motionY, c.lz * 0.6);
                SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, end.x, end.y, end.z, 0.45, 0.0, 3);
                SkillMoves.at(c, 10, end.x, end.y, end.z, 1.2);
                SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 1.0f, 1.2f);
                SkillMoves.snd(c, staff ? "minecraft:entity.enderdragon.flap" : "minecraft:entity.arrow.shoot", 0.6f, staff ? 1.4f : 0.5f);
                break;
            }
            case "bow": {
                EntitySkillBolt b = SkillMoves.bolt(c, "snap", 3, 0.45f, 3.4 * (double)c.speed, c.look, base);
                b.homing = 0.08;
                b.fire = c.flame ? 4 : 0;
                b.pierce = 3;
                SkillShapes.launch(p, -c.lx * 0.7, p.onGround ? 0.28 : p.motionY, -c.lz * 0.7);
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 1.5f);
                SkillMoves.snd(c, "minecraft:entity.firework.blast", 0.6f, 1.6f);
                break;
            }
            case "gun": {
                double side = RNG.nextBoolean() ? 1.0 : -1.0;
                double ang = Math.PI + side * 0.8;
                double ca = Math.cos(ang);
                double sa = Math.sin(ang);
                double dx = c.lx * ca - c.lz * sa;
                double dz = c.lx * sa + c.lz * ca;
                double v = SkillShapes.dashSpeed(p, 4.5);
                SkillShapes.launch(p, dx * v, p.onGround ? 0.2 : p.motionY, dz * v);
                SkillMoves.fx(c, 9, 11, p.posX, p.posY, p.posZ, p.posX + dx * 4.0, p.posY, p.posZ + dz * 4.0, 0.0, 0.0, 3);
                GunLogic.instantReload(p, p.getHeldItemMainhand(), c.in.type);
                SkillMoves.effect(p, MobEffects.SPEED, 30, 1);
                SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 1.0f, 1.5f);
                break;
            }
            default: {
                SkillMoves.wandQuick(c, st, base);
            }
        }
    }

    private static void wandQuick(SkillCtx c, double[] st, float dmg) {
        EntityPlayerMP p = c.p;
        switch (c.in.wandElement()) {
            case "fire": {
                EntitySkillBolt b = SkillMoves.bolt(c, "fireball", 2, 0.5f, 1.25 * (double)c.speed, c.look, dmg);
                b.radius = st[1] * (double)c.size;
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 1.0f, 1.0f);
                break;
            }
            case "ice": {
                EntitySkillBolt b = SkillMoves.bolt(c, "shard", 1, 0.35f, 2.0 * (double)c.speed, c.look, dmg);
                b.homing = 0.12;
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 0.7f);
                SkillMoves.snd(c, "minecraft:block.glass.break", 0.3f, 2.0f);
                break;
            }
            case "lightning": {
                EntitySkillBolt b = SkillMoves.bolt(c, "spark", 1, 0.3f, 3.2 * (double)c.speed, c.look, dmg);
                b.radius = st[1];
                SkillMoves.snd(c, "minecraft:entity.lightning.impact", 0.3f, 2.0f);
                SkillMoves.snd(c, "minecraft:entity.firework.blast", 0.5f, 1.8f);
                break;
            }
            case "necromancy": {
                EntitySkillBolt b = SkillMoves.bolt(c, "soul", 0, 0.45f, 1.3 * (double)c.speed, c.look, dmg);
                b.homing = 0.08;
                SkillMoves.snd(c, "minecraft:entity.wither.shoot", 0.4f, 1.6f);
                break;
            }
            case "earth": {
                double len = st[1] * (double)c.size;
                double x = p.posX;
                double y = p.posY;
                double z = p.posZ;
                double lx = c.lx;
                double lz = c.lz;
                SkillMoves.fx(c, 16, 5, x + lx, y, z + lz, lx, 0.0, lz, 0.0, len, 6);
                Set<Integer> once = SkillShapes.set();
                SkillServer.repeat(0, 1, 6, i -> {
                    double a = 1.0 + len * (double)i / 6.0;
                    Vec3d from = new Vec3d(x + lx * a, y + 0.5, z + lz * a);
                    SkillShapes.line(c, from, new Vec3d(lx, 0.0, lz), len / 6.0 + 0.5, 1.2, dmg, SkillShapes.hit().lift(0.55).stagger(), once);
                });
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.4f, 0.6f);
                SkillMoves.snd(c, "minecraft:block.stone.break", 1.0f, 0.6f);
                break;
            }
            case "sorcery": {
                EntitySkillBolt b = SkillMoves.bolt(c, "void", 0, 0.5f, 1.2 * (double)c.speed, c.look, dmg);
                b.radius = 4.0;
                SkillMoves.snd(c, "minecraft:entity.endermen.teleport", 0.6f, 1.6f);
                break;
            }
            case "healing": {
                List<EntityLivingBase> foes;
                float heal = 4.0f * c.tierDmg;
                p.heal(heal);
                Fx.on(p, 18, 12, 1.5, 0.0, 10);
                EntityPlayer best = null;
                double bd = 10.0;
                for (EntityPlayer o : SkillMoves.allies(c, 10.0)) {
                    if (o == p || !((double)o.getDistance(p) < bd) || !(o.getHealth() < o.getMaxHealth())) continue;
                    bd = o.getDistance(p);
                    best = o;
                }
                if (best != null) {
                    best.heal(heal);
                    Fx.on(best, 18, 12, 1.5, 0.0, 10);
                    SkillMoves.fx(c, 15, 12, p.posX, p.posY + 1.2, p.posZ, best.posX, best.posY + 1.2, best.posZ, 0.6, 0.0, 4);
                }
                if (!(foes = SkillShapes.around(c.w, p.posX, p.posY, p.posZ, 8.0)).isEmpty()) {
                    EntityLivingBase t = foes.get(RNG.nextInt(foes.size()));
                    SkillMoves.fx(c, 6, 12, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 4.0, 0.8, 8);
                    SkillShapes.damage(c, t, dmg * 1.5f, SkillShapes.hit());
                }
                SkillMoves.snd(c, "minecraft:block.note.chime", 1.0f, 1.4f);
                break;
            }
            default: {
                EntitySkillBolt b = SkillMoves.bolt(c, "arcane", 0, 0.4f, 1.5 * (double)c.speed, c.look, dmg);
                b.homing = 0.18;
                SkillMoves.snd(c, "minecraft:entity.illusion_illager.cast_spell", 0.6f, 1.5f);
                break;
            }
        }
    }

    public static void boltHit(EntitySkillBolt b, EntityLivingBase t) {
        SkillCtx c = b.ctx;
        if (b.onHit != null) {
            b.onHit.accept(b, t);
            return;
        }
        switch (b.move) {
            case "spark": {
                SkillShapes.damage(c, t, b.damage, SkillShapes.hit());
                int chains = (int)Math.max(1.0, b.radius);
                for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 6.0)) {
                    if (o == t || chains <= 0) continue;
                    --chains;
                    Fx.send(c.w, 15, c.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, o.posX, o.posY + (double)o.height * 0.6, o.posZ, 0.8, 0.0, 4, -1);
                    SkillShapes.damage(c, o, b.damage * 0.7f, SkillShapes.hit().noFx());
                }
                break;
            }
            case "soul": {
                if (!SkillShapes.damage(c, t, b.damage, SkillShapes.hit())) break;
                c.p.heal(b.damage * 0.3f);
                Fx.send(c.w, 15, 4, t.posX, t.posY + (double)t.height * 0.6, t.posZ, c.p.posX, c.p.posY + 1.1, c.p.posZ, 0.5, 0.0, 4, -1);
                break;
            }
            case "bullet": 
            case "pellet": 
            case "rifle": 
            case "shell": {
                float d = b.damage;
                if ("rifle".equals(b.move) && SkillMoves.head(b, t)) {
                    d *= "widowmaker".equals(c.legend) ? 2.0f : 1.33f;
                }
                c.direct = b;
                SkillShapes.damage(c, t, d, SkillShapes.hit().push("pellet".equals(b.move) ? 0.2 : 0.1).fire(b.fire).noFx());
                c.direct = null;
                Fx.at(c.w, 10, c.el, b.posX, b.posY, b.posZ, "rifle".equals(b.move) ? 1.2 : 0.6);
                if (!"peacemaker".equals(c.legend) || !"bullet".equals(b.move) || !(RNG.nextFloat() < 0.6f)) break;
                EntityLivingBase best = null;
                double bd = 10.0;
                for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 9.0)) {
                    double dd = o.getDistance(t);
                    if (o == t || !(dd < bd)) continue;
                    bd = dd;
                    best = o;
                }
                if (best == null) break;
                Vec3d from = new Vec3d(t.posX, t.posY + (double)t.height * 0.6, t.posZ);
                Vec3d to = new Vec3d(best.posX, best.posY + (double)best.height * 0.6, best.posZ);
                SkillMoves.bullet(c, "ricochet", from, to.subtract(from), 3.5, b.damage * 0.8f, 0, 6);
                Fx.sound(t, "minecraft:entity.arrow.hit", 0.6f, 2.0f);
                break;
            }
            case "arrow": 
            case "snap": 
            case "hydra": {
                c.direct = b;
                double push = ("snap".equals(b.move) ? 0.35 : 0.12) + (double)c.punch * 0.3;
                boolean ok = SkillShapes.damage(c, t, b.damage, SkillShapes.hit().push(push).fire(b.fire).noFx());
                c.direct = null;
                if (!ok) break;
                long now = c.w.getTotalWorldTime();
                if (c.lastDing != now) {
                    c.lastDing = now;
                    SkillServer.privateSound(c.p, "minecraft:entity.arrow.hit_player", 0.35f, 1.3f + RNG.nextFloat() * 0.4f);
                }
                if (!"hydra".equals(b.move)) break;
                List<EntityLivingBase> near = SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 8.0);
                near.remove(t);
                for (int k = 0; k < 2; ++k) {
                    EntityLivingBase o = near.isEmpty() ? null : near.get(k % near.size());
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    EntitySkillBolt s2 = SkillMoves.arrow(c, t.posX, t.posY + (double)t.height * 0.7, t.posZ, Math.cos(a) * 1.2, 0.5, Math.sin(a) * 1.2, b.damage * 0.45f, b.fire > 0, o, 0.35);
                    s2.maxLife = 20;
                }
                break;
            }
            default: {
                c.direct = b;
                SkillShapes.damage(c, t, b.damage, SkillShapes.hit().push(0.15).fire(b.fire));
                c.direct = null;
            }
        }
    }

    public static void boltEnd(EntitySkillBolt b, Vec3d at) {
        SkillCtx c = b.ctx;
        if (b.onEnd != null) {
            b.onEnd.accept(b, at);
            return;
        }
        block10 : switch (b.move) {
            case "fireball": {
                Fx.at(c.w, 5, c.el, at.x, at.y, at.z, b.radius);
                SkillShapes.area(c, at.x, at.y, at.z, b.radius, b.damage * 0.7f, SkillShapes.hit().fire(4).push(0.4).from(at).noFx());
                ElementalWorld.impact(c, at, b.radius, b.damage * 0.7f, b.radius >= 2.5);
                Fx.send(c.w, Fx.FIELD, c.el, at.x, at.y + 0.06, at.z, 0.0, 0.0, 0.0, b.radius * 0.85, 0.0, 44, -1);
                ElementalWorld.sustainExplosion(c, at, b.radius * 0.9, b.damage * 0.35f, 10, 36, 12, true);
                Fx.shake(c.w, at.x, at.y, at.z, 10.0, 0.6f, 5);
                Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 0.8f, 1.3f);
                break;
            }
            case "shell": {
                Fx.at(c.w, Fx.v(5, 4), c.el == 0 ? 1 : c.el, at.x, at.y, at.z, b.radius);
                c.direct = b;
                SkillShapes.area(c, at.x, at.y, at.z, b.radius, b.damage * 0.7f, SkillShapes.hit().push(0.5).lift(0.25).from(at).noFx());
                c.direct = null;
                Fx.shake(c.w, at.x, at.y, at.z, 12.0, 0.8f, 5);
                Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 0.9f, 1.1f);
                if (!"thunderclap".equals(c.legend)) break;
                int k = 0;
                for (EntityLivingBase o : SkillShapes.around(c.w, at.x, at.y, at.z, 7.0)) {
                    if (k++ >= 3) break block10;
                    Fx.send(c.w, 15, 3, at.x, at.y + 0.5, at.z, o.posX, o.posY + (double)o.height * 0.6, o.posZ, 1.0, 0.0, 4, -1);
                    SkillShapes.damage(c, o, b.damage * 0.5f, SkillShapes.hit().noFx());
                }
                break;
            }
            case "void": {
                Fx.at(c.w, Fx.v(5, 3), c.el, at.x, at.y, at.z, 1.6);
                for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, b.radius)) {
                    SkillShapes.pull(t, at.x, at.z, 0.6);
                }
                SkillShapes.area(c, at.x, at.y, at.z, 2.0, b.damage * 0.8f, SkillShapes.hit().noFx());
                Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.endermen.teleport", 0.8f, 0.6f);
                break;
            }
            case "arcane": {
                Fx.at(c.w, Fx.v(3, 3), c.el, at.x, at.y, at.z, 1.2);
                break;
            }
            case "shard": {
                Fx.at(c.w, Fx.v(3, 1), c.el, at.x, at.y, at.z, 0.8);
                Fx.sound(c.w, at.x, at.y, at.z, "minecraft:block.glass.break", 0.6f, 1.6f);
                break;
            }
            case "soul": {
                Fx.at(c.w, Fx.v(3, 2), c.el, at.x, at.y, at.z, 1.0);
                break;
            }
            case "arrow": 
            case "hydra": {
                Fx.at(c.w, 10, c.el, at.x, at.y, at.z, 0.55);
                break;
            }
            default: {
                Fx.at(c.w, Fx.v(10, 4), c.el, at.x, at.y, at.z, 1.0);
            }
        }
    }

    private static void heavy(SkillCtx c) {
        double[] st = SkillCatalog.heavyStats(c.in.type);
        float dmg = c.dmg(st[0], false);
        double r = Math.max(4.0, st[1]) * (double)c.size;
        EntityPlayerMP p = c.p;
        double px = p.posX;
        double py = p.posY;
        double pz = p.posZ;
        switch (c.in.type) {
            case "dagger": {
                double go = SkillShapes.freeDistance(p, c.lx, c.lz, 3.0f * c.size);
                SkillShapes.launch(p, c.lx * SkillShapes.dashSpeed(p, go), 0.1, c.lz * SkillShapes.dashSpeed(p, go));
                SkillMoves.fx(c, 9, c.el, px, py, pz, px + c.lx * go, py, pz + c.lz * go, 0.0, 0.0, 4);
                SkillServer.schedule(3, () -> {
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, r, dmg, SkillShapes.hit());
                    Fx.send(c.w, 21, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 2.0, 0.0, 6, p.getEntityId());
                    SkillMoves.at(c, 3, p.posX, p.posY + 1.0, p.posZ, 2.0);
                    SkillMoves.effect(p, MobEffects.INVISIBILITY, 60, 0);
                    SkillMoves.snd(c, "minecraft:entity.player.attack.crit", 1.0f, 1.4f);
                    SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 0.6f, 1.8f);
                });
                break;
            }
            case "parrying_dagger": {
                SkillMoves.effect(p, MobEffects.RESISTANCE, 40, 2);
                SkillMoves.effect(p, MobEffects.STRENGTH, 60, 1);
                Fx.send(c.w, 21, c.el, px, py, pz, 0.0, 0.0, 0.0, 1.4, 0.0, 8, p.getEntityId());
                SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, 2.5, 0.0, 4);
                SkillMoves.snd(c, "minecraft:item.shield.block", 1.0f, 1.0f);
                SkillMoves.snd(c, "minecraft:block.anvil.place", 0.4f, 2.0f);
                break;
            }
            case "longsword": 
            case "vanilla_sword": {
                Fx.send(c.w, 21, c.el, px, py, pz, 0.0, 0.0, 0.0, Math.min(3.5, r * 0.7), 0.0, 10, p.getEntityId());
                SkillServer.repeat(0, 5, 2, i -> {
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, r, dmg * 0.6f, SkillShapes.hit().push(0.4));
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, i == 0 ? 1.0f : 0.7f);
                });
                break;
            }
            case "katana": {
                Vec3d from = SkillMoves.chest(p);
                double go = Math.max(1.0, SkillShapes.freeDistance(p, c.lx, c.lz, 6.0f * c.size));
                double v = SkillShapes.dashSpeed(p, go);
                SkillShapes.launch(p, c.lx * v, 0.1, c.lz * v);
                Set<Integer> cut = SkillShapes.set();
                SkillShapes.line(c, from, SkillMoves.hdir(c), go + 1.0, 2.0, dmg * 0.6f, SkillShapes.hit(), cut);
                SkillMoves.fx(c, 9, c.el, px, py, pz, px + c.lx * go, py, pz + c.lz * go, 0.0, 0.0, 4);
                SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 1.0f, 1.2f);
                SkillServer.schedule(3, () -> SkillShapes.areaOnce(c, p.posX, p.posY, p.posZ, r * 0.6, dmg * 0.6f, SkillShapes.hit(), cut));
                SkillServer.schedule(10, () -> {
                    Iterator iterator = cut.iterator();
                    while (iterator.hasNext()) {
                        int id = (Integer)iterator.next();
                        Entity e = SkillMoves.byId(c, id);
                        if (!(e instanceof EntityLivingBase) || e.isDead) continue;
                        SkillMoves.fx(c, 1, c.el, e.posX, e.posY + (double)e.height * 0.6, e.posZ, c.lx, 0.0, c.lz, 1.2, 0.0, 4);
                        SkillShapes.damage(c, (EntityLivingBase)e, dmg * 0.7f, SkillShapes.hit().noFx());
                    }
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 1.7f);
                    SkillMoves.snd(c, "minecraft:entity.player.attack.crit", 1.0f, 0.8f);
                    if (!cut.isEmpty()) {
                        SkillMoves.shake(c, 10.0, 0.6f, 5);
                    }
                });
                break;
            }
            case "saber": {
                SkillMoves.effect(p, MobEffects.HASTE, 100, 2);
                SkillMoves.effect(p, MobEffects.STRENGTH, 100, 0);
                float cutDmg = c.dmg(3.0, true);
                SkillServer.repeat(0, 2, 4, i -> {
                    SkillMoves.fx(c, 0, c.el, p.posX, p.posY + 1.0 + (double)(i % 2) * 0.2, p.posZ, c.lx, 0.0, c.lz, 2.8, 2.4, 3);
                    SkillShapes.cone(c, 3.5, 1.2, cutDmg, SkillShapes.hit().noFx());
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.8f, 1.5f + (float)i * 0.1f);
                });
                break;
            }
            case "rapier": {
                double go = Math.max(1.0, SkillShapes.freeDistance(p, c.lx, c.lz, 4.0f * c.size));
                SkillShapes.launch(p, c.lx * SkillShapes.dashSpeed(p, go), 0.05, c.lz * SkillShapes.dashSpeed(p, go));
                SkillMoves.fx(c, 9, c.el, px, py, pz, px + c.lx * go, py, pz + c.lz * go, 0.0, 0.0, 3);
                SkillServer.schedule(3, () -> {
                    Vec3d from = SkillMoves.chest(p);
                    Vec3d dir = c.look.normalize();
                    double len = 5.0f * c.size;
                    SkillShapes.line(c, from, dir, len, 0.9, dmg, SkillShapes.hit(), null);
                    Vec3d end = from.add(dir.scale(len));
                    SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, end.x, end.y, end.z, 0.3, 0.0, 3);
                    SkillMoves.at(c, 23, end.x, end.y, end.z, 1.2);
                    SkillMoves.snd(c, "minecraft:entity.player.attack.crit", 1.0f, 1.6f);
                    SkillMoves.snd(c, "minecraft:entity.arrow.hit_player", 0.6f, 1.5f);
                });
                break;
            }
            case "greatsword": 
            case "vanilla_axe": {
                SkillMoves.fx(c, 0, c.el, px, py + 1.0, pz, c.lx, 0.0, c.lz, Math.min(4.5, r * 0.8), 3.0, 3);
                SkillShapes.cone(c, r, 1.75, dmg, SkillShapes.hit().lift(st[3]).push(st[4]));
                Fx.at(c.w, 17, c.el, c.fx(2.5), py, c.fz(2.5), 1.6);
                SkillMoves.shake(c, 10.0, 0.6f, 5);
                SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 1.0f, 0.7f);
                SkillMoves.snd(c, "minecraft:entity.zombie.attack_iron_door", 0.5f, 1.2f);
                break;
            }
            case "hammer": {
                double lift = st[3];
                SkillShapes.launch(p, c.lx * 0.5, 0.95, c.lz * 0.5);
                SkillMoves.at(c, 2, px, py, pz, 1.5);
                SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 1.0f, 0.6f);
                SkillMoves.onLanding(p, 5, 30, () -> {
                    double x = p.posX;
                    double y = p.posY;
                    double z = p.posZ;
                    Fx.at(c.w, Fx.v(5, 4), c.el, x, y, z, r * 0.5);
                    SkillMoves.fx(c, 2, c.el, x, y, z, 0.0, 0.0, 0.0, r, 0.0, 6);
                    SkillShapes.area(c, x, y, z, r, dmg, SkillShapes.hit().lift(lift).push(0.3));
                    Fx.shake(c.w, x, y, z, 14.0, 1.4f, 10);
                    Fx.sound(c.w, x, y, z, "minecraft:entity.generic.explode", 1.0f, 0.8f);
                    Fx.sound(c.w, x, y, z, "minecraft:block.anvil.land", 0.7f, 0.6f);
                });
                break;
            }
            case "warhammer": {
                SkillMoves.debuffArea(c, px, py, pz, r, MobEffects.SLOWNESS, 80, 2);
                double[] radii = new double[]{r * 0.45, r * 0.75, r};
                double[] lifts = new double[]{0.9, 0.6, 0.45};
                float[] mult = new float[]{0.6f, 0.45f, 0.35f};
                SkillServer.repeat(0, 6, 3, i -> {
                    SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, radii[i], 0.0, 5);
                    SkillMoves.fx(c, 16, 5, px, py, pz, 0.0, 0.0, 0.0, radii[i], 0.0, 1);
                    SkillShapes.area(c, px, py, pz, radii[i], dmg * mult[i] * 2.2f, SkillShapes.hit().lift(lifts[i]));
                    Fx.shake(c.w, px, py, pz, 16.0, 1.2f - (float)i * 0.3f, 6);
                    Fx.sound(c.w, px, py, pz, "minecraft:entity.generic.explode", 0.9f - (float)i * 0.2f, 0.7f - (float)i * 0.1f);
                });
                break;
            }
            case "mace": {
                Fx.at(c.w, Fx.v(5, 2), c.el, c.fx(1.5), py + 0.5, c.fz(1.5), 1.6);
                SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit().stagger());
                SkillMoves.debuffArea(c, px, py, pz, r, MobEffects.WEAKNESS, 100, 1);
                SkillMoves.debuffArea(c, px, py, pz, r, MobEffects.SLOWNESS, 60, 1);
                SkillMoves.shake(c, 10.0, 0.7f, 5);
                SkillMoves.snd(c, "minecraft:block.anvil.land", 1.0f, 0.8f);
                break;
            }
            case "battleaxe": {
                SkillMoves.effect(p, MobEffects.STRENGTH, 160, 1);
                SkillMoves.effect(p, MobEffects.SPEED, 160, 0);
                if (p.getHealth() > 5.0f) {
                    p.setHealth(p.getHealth() - 4.0f);
                }
                Fx.on(p, 19, c.el, 0.9, 0.0, 160);
                SkillMoves.fx(c, 7, c.el, px, py, pz, 0.0, 0.0, 0.0, 1.0, 2.2, 12);
                SkillMoves.snd(c, "minecraft:entity.polar_bear.warning", 1.0f, 0.8f);
                SkillMoves.snd(c, "minecraft:entity.enderdragon.growl", 0.4f, 1.4f);
                break;
            }
            case "spear": {
                Vec3d from = SkillMoves.chest(p);
                Vec3d dir = c.look.normalize();
                double len = st[1] * (double)c.size;
                SkillShapes.line(c, from, dir, len, 1.2, dmg, SkillShapes.hit().push(0.3), null);
                Vec3d end = from.add(dir.scale(len));
                SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, end.x, end.y, end.z, 0.55, 0.0, 4);
                SkillMoves.at(c, 10, end.x, end.y, end.z, 1.4);
                SkillShapes.launch(p, c.lx * 0.5, p.motionY, c.lz * 0.5);
                SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 1.0f, 1.0f);
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 0.8f, 0.5f);
                break;
            }
            case "pike": {
                SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 4);
                SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit().lift(st[3]).push(st[4]));
                SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 1.0f, 0.9f);
                SkillServer.schedule(4, () -> {
                    SkillMoves.fx(c, 2, 11, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, r * 1.2, 0.0, 5);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, r * 1.2, 1.0f, SkillShapes.hit().push(1.2).noFx().noStatus());
                    SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 1.0f, 0.6f);
                });
                break;
            }
            case "lance": {
                SkillMoves.effect(p, MobEffects.SPEED, 60, 2);
                SkillMoves.effect(p, MobEffects.RESISTANCE, 60, 0);
                SkillShapes.launch(p, c.lx * 1.6, 0.1, c.lz * 1.6);
                Set<Integer> once = SkillShapes.set();
                double[] last = new double[]{px, py, pz};
                SkillServer.repeat(0, 1, 10, i -> {
                    SkillShapes.areaOnce(c, p.posX, p.posY, p.posZ, 2.2, dmg, SkillShapes.hit().push(0.9).lift(0.2), once);
                    SkillMoves.fx(c, 9, 11, last[0], last[1], last[2], p.posX, p.posY, p.posZ, 0.0, 0.0, 2);
                    last[0] = p.posX;
                    last[1] = p.posY;
                    last[2] = p.posZ;
                });
                SkillMoves.snd(c, "minecraft:entity.horse.gallop", 1.0f, 1.0f);
                SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 1.0f, 0.8f);
                break;
            }
            case "halberd": {
                SkillMoves.fx(c, 0, c.el, px, py + 1.0, pz, c.lx, 0.0, c.lz, Math.min(4.5, r * 0.8), Math.PI * 2, 4);
                SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit().push(st[4]));
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 0.8f);
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 1.2f);
                break;
            }
            case "glaive": {
                int fire = (int)st[5];
                SkillMoves.fx(c, 0, c.el, px, py + 1.0, pz, c.lx, 0.0, c.lz, 3.2, 2.8, 3);
                SkillShapes.area(c, px, py, pz, r * 0.7, dmg, SkillShapes.hit().fire(fire).push(st[4]));
                SkillMoves.fx(c, 14, c.el, px + c.lx, py + 0.9, pz + c.lz, c.lx, 0.0, c.lz, 4.0, 0.9, 10);
                Set<Integer> once = SkillShapes.set();
                double lx = c.lx;
                double lz = c.lz;
                SkillServer.repeat(1, 2, 5, i -> {
                    Vec3d from = new Vec3d(px + lx * (1.0 + 1.8 * (double)i), py + 1.0, pz + lz * (1.0 + 1.8 * (double)i));
                    SkillShapes.line(c, from, new Vec3d(lx, 0.0, lz), 2.0, 2.0, dmg * 0.6f, SkillShapes.hit().fire(fire), once);
                });
                SkillServer.schedule(5, () -> {
                    SkillMoves.fx(c, 2, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, r * 1.2, 0.0, 5);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, r * 1.2, dmg * 0.5f, SkillShapes.hit().fire(fire).noFx());
                });
                SkillMoves.snd(c, "minecraft:item.firecharge.use", 1.0f, 0.9f);
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 0.8f, 0.8f);
                break;
            }
            case "staff": {
                SkillShapes.launch(p, c.lx * 0.3, 1.1, c.lz * 0.3);
                SkillMoves.effect(p, MobEffects.JUMP_BOOST, 50, 3);
                SkillMoves.effect(p, MobEffects.RESISTANCE, 60, 0);
                SkillMoves.effect(p, (Potion)Potion.REGISTRY.getObject(new ResourceLocation("potioncore", "slow_fall")), 100, 0);
                SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, 3.5, 0.0, 5);
                SkillShapes.area(c, px, py, pz, 3.5, c.dmg(2.0, false), SkillShapes.hit().push(1.0));
                SkillMoves.onLanding(p, 4, 60, () -> SkillMoves.at(c, 2, p.posX, p.posY, p.posZ, 2.0));
                SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 1.0f, 1.3f);
                SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 0.6f, 1.2f);
                break;
            }
            case "longbow": {
                int count;
                int n = count = "skirmisher".equals(c.path) ? 40 : 32;
                if (c.rr >= 2) {
                    count += 12;
                }
                if (c.rr >= 4) {
                    count += 16;
                }
                boolean fire = c.rr >= 2;
                Vec3d aim = SkillMoves.aimGround(c, 26.0);
                double spread = 3.5 * (double)c.size;
                int waves = 8;
                int per = Math.max(1, count / 8);
                SkillMoves.fx(c, 12, fire ? 1 : c.el, aim.x, aim.y + 0.05, aim.z, 0.0, 0.0, 0.0, spread + 0.5, 0.0, 22);
                SkillMoves.fx(c, 2, fire ? 1 : c.el, aim.x, aim.y + 0.1, aim.z, 0.0, 0.0, 0.0, spread + 0.8, 0.0, 10);
                for (int k = 0; k < 6; ++k) {
                    SkillMoves.arrow((SkillCtx)c, (double)(px + c.lx * 0.5), (double)c.eyeY(), (double)(pz + c.lz * 0.5), (double)(c.lx * 0.8 + (SkillMoves.RNG.nextDouble() - 0.5) * 0.4), (double)2.6, (double)(c.lz * 0.8 + (SkillMoves.RNG.nextDouble() - 0.5) * 0.4), (double)0.0, (boolean)false, null, (double)0.0).maxLife = 6;
                }
                SkillServer.repeat(3, 2, 8, i -> {
                    SkillMoves.rain(c, aim.x, aim.y, aim.z, spread, per, dmg, fire);
                    if (i % 2 == 0) {
                        Fx.sound(c.w, aim.x, aim.y + 6.0, aim.z, "minecraft:entity.arrow.shoot", 0.8f, 0.7f + RNG.nextFloat() * 0.5f);
                    }
                });
                if (c.rr >= 4) {
                    SkillServer.schedule(22, () -> {
                        Fx.at(c.w, Fx.v(5, 1), 1, aim.x, aim.y, aim.z, 3.0);
                        SkillShapes.area(c, aim.x, aim.y, aim.z, 3.5, dmg * 3.0f, SkillShapes.hit().fire(4).from(aim).push(0.5));
                        Fx.shake(c.w, aim.x, aim.y, aim.z, 14.0, 0.6f, 6);
                    });
                }
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.6f);
                SkillMoves.snd(c, "minecraft:entity.firework.launch", 0.8f, 0.8f);
                break;
            }
            case "crossbow": {
                Vec3d from = SkillMoves.chest(p);
                Vec3d dir = c.look.normalize();
                double len = (st[1] + (double)(c.rr >= 2 ? 3 : 0)) * (double)c.size;
                SkillShapes.Hit h = SkillShapes.hit().push(st[4]);
                if (c.rr >= 4) {
                    h.stagger();
                }
                SkillShapes.line(c, from, dir, len, 1.0, dmg, h, null);
                Vec3d end = from.add(dir.scale(len));
                SkillMoves.fx(c, 4, c.rr >= 4 ? 3 : c.el, from.x, from.y, from.z, end.x, end.y, end.z, 0.6, 0.0, 5);
                SkillShapes.launch(p, -c.lx * 0.4, p.motionY, -c.lz * 0.4);
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.5f);
                SkillMoves.snd(c, "minecraft:entity.firework.blast", 0.8f, 1.2f);
                break;
            }
            case "bow": {
                int n;
                int n2 = n = "skirmisher".equals(c.path) ? 16 : 12;
                if (c.rr >= 2) {
                    n += 6;
                }
                if (c.rr >= 4) {
                    n += 6;
                }
                boolean hydra = c.rr >= 4;
                boolean fire = c.rr >= 4;
                List<EntityLivingBase> targets = SkillMoves.aimTargets(c, 28.0, 0.55);
                int total = n;
                int bursts = 3;
                SkillServer.repeat(0, 2, 3, w -> {
                    Vec3d look = p.getLookVec();
                    int from = w * total / 3;
                    int to = (w + 1) * total / 3;
                    for (int k = from; k < to; ++k) {
                        double up;
                        double ang;
                        double sp = 2.4 * (double)c.speed;
                        if (targets.isEmpty()) {
                            ang = (RNG.nextDouble() - 0.5) * 0.25;
                            up = (RNG.nextDouble() - 0.5) * 0.08;
                        } else {
                            ang = (double)(k % 2 == 0 ? 1 : -1) * (0.35 + RNG.nextDouble() * 0.5);
                            up = 0.15 + RNG.nextDouble() * 0.3;
                        }
                        double ca = Math.cos(ang);
                        double sa = Math.sin(ang);
                        double vx = (look.x * ca - look.z * sa) * sp;
                        double vz = (look.x * sa + look.z * ca) * sp;
                        EntitySkillBolt b2 = SkillMoves.arrow(c, p.posX + look.x * 1.0, c.eyeY() - 0.1, p.posZ + look.z * 1.0, vx, (look.y + up) * sp, vz, dmg, fire, SkillMoves.pick(targets, k), targets.isEmpty() ? 0.1 : 0.32);
                        if (!hydra) continue;
                        b2.move = "hydra";
                    }
                    SkillMoves.at(c, 23, p.posX + look.x * 1.2, c.eyeY(), p.posZ + look.z * 1.2, 0.8);
                    SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.8f + (float)w * 0.2f);
                    SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 0.8f, 1.3f + (float)w * 0.1f);
                });
                SkillShapes.launch(p, -c.lx * 0.3, p.motionY, -c.lz * 0.3);
                break;
            }
            case "switch": {
                SkillShapes.launch(p, -c.lx * 1.2, 0.3, -c.lz * 1.2);
                SkillMoves.effect(p, MobEffects.SPEED, 40, 2);
                SkillMoves.effect(p, MobEffects.INVISIBILITY, 40, 0);
                SkillMoves.effect(p, MobEffects.JUMP_BOOST, 40, 1);
                SkillMoves.fx(c, 9, 11, px, py, pz, px - c.lx * 3.0, py, pz - c.lz * 3.0, 0.0, 0.0, 3);
                SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 1.0f, 1.4f);
                break;
            }
            case "pistol": {
                SkillServer.repeat(0, 2, 6, i -> {
                    Vec3d mz = SkillMoves.muzzle(c);
                    SkillMoves.bullet(c, "bullet", mz, GunLogic.spread(p, p.getLookVec(), 0.05), 4.5, dmg, 0, 10);
                    Fx.at(c.w, Fx.v(23, 1), c.el == 0 ? 1 : c.el, mz.x, mz.y, mz.z, 0.5);
                    SkillMoves.snd(c, "minecraft:entity.firework.blast", 0.9f, 1.5f + (float)i * 0.05f);
                    SkillNet.NET.sendTo(new SkillNet.MsgShake(0.5f, 3), p);
                });
                break;
            }
            case "shotgun": {
                if (c.status.isEmpty()) {
                    c.status = "fire";
                }
                Vec3d mz = SkillMoves.muzzle(c);
                for (int i2 = 0; i2 < 14; ++i2) {
                    EntitySkillBolt b = SkillMoves.bullet(c, "pellet", mz, GunLogic.spread(p, c.look, 0.22), 3.4, dmg, 0, 7);
                    b.fire = 5;
                }
                SkillMoves.fx(c, 14, 1, mz.x, mz.y - 0.6, mz.z, c.lx, 0.0, c.lz, 4.0, 1.4, 5);
                Fx.at(c.w, 5, 1, mz.x + c.lx, mz.y - 0.5, mz.z + c.lz, 1.2);
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 1.0f, 0.6f);
                SkillMoves.snd(c, "minecraft:entity.firework.large_blast", 1.0f, 0.7f);
                GunLogic.recoil(p, 1.4f, -0.4);
                break;
            }
            case "rifle": {
                Vec3d mz = SkillMoves.muzzle(c);
                SkillMoves.bullet(c, "rifle", mz, c.look, 7.0, dmg, 8, 12);
                Vec3d end = mz.add(c.look.normalize().scale(40.0));
                SkillMoves.fx(c, 4, c.el, mz.x, mz.y, mz.z, end.x, end.y, end.z, 0.3, 0.0, 5);
                SkillMoves.snd(c, "minecraft:entity.firework.large_blast", 1.0f, 1.2f);
                SkillMoves.snd(c, "minecraft:entity.lightning.impact", 0.4f, 2.0f);
                GunLogic.recoil(p, 1.8f, -0.3);
                break;
            }
            case "cannon": {
                Vec3d mz = SkillMoves.muzzle(c);
                for (int i3 = 0; i3 < 5; ++i3) {
                    double a = (double)(i3 - 2) * 0.15;
                    double ca = Math.cos(a);
                    double sa = Math.sin(a);
                    Vec3d d = new Vec3d(c.look.x * ca - c.look.z * sa, c.look.y + 0.05, c.look.x * sa + c.look.z * ca);
                    EntitySkillBolt b = SkillMoves.bullet(c, "shell", mz, d, 1.9, dmg, 0, 30);
                    b.radius = 2.2;
                }
                Fx.at(c.w, 5, 1, mz.x, mz.y - 0.5, mz.z, 1.0);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 1.0f, 0.8f);
                GunLogic.recoil(p, 2.0f, -0.6);
                break;
            }
            case "wand_magic": {
                SkillMoves.fx(c, 12, c.el, px, py + 0.05, pz, 0.0, 0.0, 0.0, 2.0, 0.0, 16);
                SkillMoves.at(c, 3, px, py + 1.0, pz, r * 0.6);
                SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 6);
                SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit().push(st[4]));
                SkillServer.schedule(6, () -> {
                    SkillMoves.at(c, 3, px, py + 1.0, pz, r * 0.8);
                    SkillShapes.area(c, px, py, pz, r * 1.2, dmg * 0.5f, SkillShapes.hit().noFx());
                    SkillMoves.snd(c, "minecraft:entity.illusion_illager.cast_spell", 0.7f, 1.6f);
                });
                SkillMoves.snd(c, "minecraft:entity.illusion_illager.cast_spell", 1.0f, 1.2f);
                break;
            }
            case "wand_fire": {
                SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 6);
                SkillMoves.fx(c, 13, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.8, 0.0, 60);
                SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit().fire((int)st[5]).push(st[4]));
                SkillServer.schedule(5, () -> {
                    SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 1.3, 0.0, 6);
                    SkillShapes.area(c, px, py, pz, r * 1.3, dmg * 0.5f, SkillShapes.hit().fire(3).noFx());
                    SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 0.8f, 0.7f);
                });
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 1.0f, 0.8f);
                SkillMoves.snd(c, "minecraft:item.firecharge.use", 1.0f, 0.8f);
                break;
            }
            case "wand_ice": {
                SkillMoves.at(c, 3, px, py + 1.0, pz, r * 0.5);
                SkillMoves.fx(c, 16, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.6, 0.0, 1);
                SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 6);
                SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit());
                for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, r)) {
                    SkillStatus.addStatus(c, t, dmg);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 3, false, false));
                }
                SkillServer.schedule(10, () -> {
                    SkillMoves.fx(c, 16, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.8, 0.0, 1);
                    SkillShapes.area(c, px, py, pz, r, dmg * 0.6f, SkillShapes.hit().noFx());
                    SkillMoves.snd(c, "minecraft:block.glass.break", 0.8f, 1.3f);
                });
                SkillMoves.snd(c, "minecraft:block.glass.break", 1.0f, 0.8f);
                break;
            }
            case "wand_lightning": {
                int n = 0;
                ArrayList<EntityLivingBase> struck = new ArrayList<EntityLivingBase>();
                for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, r)) {
                    if (n++ >= 10) break;
                    SkillMoves.fx(c, 15, c.el, px, py + 1.4, pz, t.posX, t.posY + (double)t.height * 0.6, t.posZ, 1.0, 0.0, 4);
                    SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(st[4]));
                    struck.add(t);
                }
                SkillServer.schedule(8, () -> {
                    for (EntityLivingBase t : struck) {
                        if (t.isDead) continue;
                        SkillMoves.fx(c, 37, c.el, t.posX, t.posY + 10.0, t.posZ, t.posX, t.posY, t.posZ, 0.2, 0.0, 5);
                        SkillShapes.damage(c, t, dmg * 0.5f, SkillShapes.hit().noFx());
                    }
                    SkillMoves.snd(c, "minecraft:entity.lightning.impact", 0.6f, 1.5f);
                });
                SkillMoves.fx(c, 6, c.el, px, py, pz, 0.0, 0.0, 0.0, 3.0, 1.0, 8);
                SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 5);
                SkillMoves.shake(c, 10.0, 0.5f, 4);
                SkillMoves.snd(c, "minecraft:entity.lightning.impact", 1.0f, 1.2f);
                SkillMoves.snd(c, "minecraft:entity.lightning.thunder", 0.4f, 1.4f);
                break;
            }
            case "wand_necromancy": {
                int hits = 0;
                for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, r)) {
                    if (!SkillShapes.damage(c, t, dmg, SkillShapes.hit())) continue;
                    ++hits;
                    SkillMoves.fx(c, 15, c.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, px, py + 1.1, pz, 0.5, 0.0, 4);
                }
                p.heal(Math.min(12.0f, (float)hits * dmg * 0.25f));
                SkillMoves.fx(c, 7, c.el, px, py, pz, 0.0, 0.0, 0.0, 1.4, 2.4, 12);
                SkillServer.schedule(10, () -> {
                    int h2 = 0;
                    for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, r)) {
                        if (!SkillShapes.damage(c, t, dmg * 0.6f, SkillShapes.hit().noFx())) continue;
                        ++h2;
                    }
                    p.heal(Math.min(6.0f, (float)h2 * dmg * 0.15f));
                    SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 5);
                });
                SkillMoves.snd(c, "minecraft:entity.wither.ambient", 0.4f, 1.5f);
                break;
            }
            case "wand_earth": {
                SkillMoves.fx(c, 16, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.7, 0.0, 1);
                SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 6);
                SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit().lift(st[3]).stagger());
                SkillServer.schedule(6, () -> {
                    SkillMoves.fx(c, 16, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.9, 0.0, 1);
                    SkillMoves.fx(c, 2, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 1.3, 0.0, 6);
                    SkillShapes.area(c, px, py, pz, r * 1.3, dmg * 0.5f, SkillShapes.hit().stagger().noFx());
                    SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.6f, 0.7f);
                });
                SkillMoves.shake(c, 12.0, 1.0f, 6);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.8f, 0.5f);
                break;
            }
            case "wand_sorcery": {
                double go = SkillShapes.blink(p, c.lx, c.lz, 8.0f * c.size);
                SkillMoves.fx(c, 9, c.el, px, py, pz, px + c.lx * go, py, pz + c.lz * go, 0.0, 0.0, 3);
                double x = px + c.lx * go;
                double z = pz + c.lz * go;
                Fx.at(c.w, Fx.v(5, 3), c.el, x, py, z, 2.5);
                SkillShapes.area(c, x, py, z, r, dmg, SkillShapes.hit().push(st[4]).from(new Vec3d(x, py, z)));
                SkillServer.schedule(8, () -> {
                    Fx.at(c.w, 5, c.el, px, py, pz, 2.0);
                    for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, r)) {
                        SkillShapes.pull(t, px, pz, 0.5);
                    }
                    SkillShapes.area(c, px, py, pz, r, dmg * 0.5f, SkillShapes.hit().noFx());
                    Fx.sound(c.w, px, py, pz, "minecraft:entity.endermen.teleport", 0.8f, 0.6f);
                });
                SkillMoves.snd(c, "minecraft:entity.endermen.teleport", 1.0f, 1.0f);
                break;
            }
            case "wand_healing": {
                int amp = "advanced".equals(c.in.mat) || "master".equals(c.in.mat) || "legend".equals(c.in.mat) || "arcane".equals(c.in.mat) || "soulforged".equals(c.in.mat) ? 1 : 0;
                for (EntityPlayer o : SkillMoves.allies(c, 8.0f * c.size)) {
                    SkillMoves.effect(o, MobEffects.INSTANT_HEALTH, 1, amp);
                    SkillMoves.effect(o, MobEffects.REGENERATION, 120, 1);
                    SkillMoves.effect(o, MobEffects.RESISTANCE, 120, 0);
                    Fx.on(o, 18, 12, 1.5, 0.0, 10);
                }
                SkillMoves.fx(c, 12, 12, px, py + 0.05, pz, 0.0, 0.0, 0.0, 8.0f * c.size, 0.0, 20);
                SkillMoves.fx(c, 6, 12, px, py, pz, 0.0, 0.0, 0.0, 4.0, 1.2, 8);
                SkillMoves.snd(c, "minecraft:entity.player.levelup", 0.8f, 1.5f);
                break;
            }
        }
    }

    private static void legend(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float dmg = c.dmg(SkillCatalog.heavyStats(c.in.type)[0], false);
        double px = p.posX;
        double py = p.posY;
        double pz = p.posZ;
        switch (c.legend) {
            case "stormcaller": {
                SkillServer.repeat(12, 6, 2, i -> {
                    SkillShapes.blink(p, c.lx, c.lz, 3.0);
                    SkillMoves.fx(c, 0, c.el, p.posX, p.posY + 1.0, p.posZ, c.lx, 0.0, c.lz, 2.8, 3.0, 3);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, 3.5, dmg * 0.7f, SkillShapes.hit().push(0.2));
                    SkillMoves.snd(c, "minecraft:entity.lightning.impact", 0.6f, 1.8f);
                });
                break;
            }
            case "earthbreaker": 
            case "gaia": {
                if ("gaia".equals(c.legend)) {
                    SkillMoves.effect(p, MobEffects.RESISTANCE, 100, 1);
                }
                SkillServer.repeat(5, 6, 2, i -> {
                    double r = i == 0 ? 4.5 : 7.0;
                    SkillMoves.fx(c, 2, 5, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 5);
                    SkillMoves.fx(c, 16, 5, px, py, pz, 0.0, 0.0, 0.0, r * 0.8, 0.0, 1);
                    SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit().lift(0.5));
                    Fx.shake(c.w, px, py, pz, 14.0, 0.9f, 6);
                });
                break;
            }
            case "bloodthirst": {
                p.heal(8.0f);
                SkillMoves.effect(p, MobEffects.STRENGTH, 160, 2);
                SkillMoves.effect(p, MobEffects.REGENERATION, 160, 1);
                SkillMoves.at(c, 3, px, py + 1.0, pz, 2.0);
                break;
            }
            case "windpiercer": {
                Vec3d aim = SkillMoves.aimGround(c, 24.0);
                SkillMoves.rain(c, aim.x, aim.y, aim.z, 3.0, 16, dmg, true);
                SkillMoves.fx(c, 2, 1, aim.x, aim.y, aim.z, 0.0, 0.0, 0.0, 3.5, 0.0, 5);
                break;
            }
            case "frostfang": 
            case "glacier": {
                SkillMoves.debuffArea(c, px, py, pz, "glacier".equals(c.legend) ? 7.0 : 5.0, MobEffects.SLOWNESS, 100, 3);
                if ("glacier".equals(c.legend)) {
                    SkillMoves.debuffArea(c, px, py, pz, 7.0, MobEffects.MINING_FATIGUE, 120, 1);
                    SkillMoves.fx(c, 16, 2, px, py, pz, 0.0, 0.0, 0.0, 6.0, 0.0, 1);
                }
                SkillMoves.at(c, 3, px, py + 1.0, pz, 3.0);
                SkillMoves.snd(c, "minecraft:block.glass.break", 1.0f, 1.2f);
                break;
            }
            case "phoenix": {
                SkillShapes.area(c, px, py, pz, 7.0, dmg * 0.8f, SkillShapes.hit().lift(0.3).push(0.3).fire(8));
                SkillMoves.fx(c, 2, 1, px, py, pz, 0.0, 0.0, 0.0, 7.0, 0.0, 7);
                Fx.at(c.w, Fx.v(5, 1), 1, px, py, pz, 3.0);
                SkillMoves.snd(c, "minecraft:entity.enderdragon.growl", 0.5f, 1.6f);
                break;
            }
            case "aegis_edge": {
                for (EntityPlayer o : SkillMoves.allies(c, 6.0)) {
                    SkillMoves.effect(o, MobEffects.ABSORPTION, 200, 1);
                    SkillMoves.effect(o, MobEffects.RESISTANCE, 120, 0);
                }
                SkillShapes.area(c, px, py, pz, 5.0, dmg * 0.5f, SkillShapes.hit().lift(0.2).push(1.2));
                SkillMoves.fx(c, 12, 12, px, py + 0.05, pz, 0.0, 0.0, 0.0, 3.0, 0.0, 20);
                SkillMoves.snd(c, "minecraft:item.shield.block", 1.0f, 0.8f);
                break;
            }
            case "dawnbreaker": {
                SkillServer.schedule(4, () -> {
                    SkillMoves.fx(c, 0, 12, p.posX, p.posY + 1.2, p.posZ, c.lx, 0.0, c.lz, 4.5, 3.2, 3);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, 6.5, dmg * 0.8f, SkillShapes.hit().lift(0.3).push(0.6).fire(6));
                    SkillMoves.fx(c, 2, 1, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 6.0, 0.0, 6);
                    SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 1.0f, 0.7f);
                });
                break;
            }
            case "gravewarden": 
            case "lich": {
                SkillMoves.debuffArea(c, px, py, pz, 6.5, MobEffects.WITHER, 120, 1);
                SkillMoves.debuffArea(c, px, py, pz, 6.5, MobEffects.SLOWNESS, 80, 1);
                if ("lich".equals(c.legend)) {
                    p.heal(Math.min(10, SkillShapes.around(c.w, px, py, pz, 7.0).size() * 2));
                }
                SkillMoves.fx(c, 13, 4, px, py, pz, 0.0, 0.0, 0.0, 5.5, 0.0, 40);
                SkillMoves.snd(c, "minecraft:entity.wither.ambient", 0.6f, 1.4f);
                break;
            }
            case "shadowfang": {
                SkillMoves.effect(p, MobEffects.INVISIBILITY, 80, 0);
                SkillMoves.effect(p, MobEffects.SPEED, 80, 1);
                SkillServer.schedule(8, () -> {
                    SkillShapes.blink(p, c.lx, c.lz, 4.0);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, 4.0, dmg * 0.6f, SkillShapes.hit());
                    SkillMoves.at(c, 3, p.posX, p.posY + 1.0, p.posZ, 2.0);
                });
                break;
            }
            case "starfall": {
                Vec3d aim = SkillMoves.aimGround(c, 28.0);
                SkillMoves.fx(c, 12, 8, aim.x, aim.y + 0.05, aim.z, 0.0, 0.0, 0.0, 4.0, 0.0, 16);
                SkillServer.repeat(4, 3, 3, i -> SkillMoves.rain(c, aim.x, aim.y, aim.z, 4.0, 4, dmg, false));
                SkillMoves.snd(c, "minecraft:entity.firework.twinkle", 1.0f, 1.0f);
                break;
            }
            case "thunderstring": 
            case "stormlord": {
                boolean lord = "stormlord".equals(c.legend);
                double r = lord ? 9.0 : 7.0;
                boolean was = c.magic;
                boolean wasProj = c.projectile;
                c.magic = true;
                c.projectile = false;
                for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, r)) {
                    SkillMoves.fx(c, 15, 3, t.posX, t.posY + 8.0, t.posZ, t.posX, t.posY, t.posZ, 1.2, 0.0, 4);
                    SkillShapes.Hit h = lord ? SkillShapes.hit().lift(0.4) : SkillShapes.hit().stagger();
                    SkillShapes.damage(c, t, dmg * (lord ? 0.6f : 1.5f), h.noFx());
                }
                c.magic = was;
                c.projectile = wasProj;
                SkillMoves.fx(c, 2, 3, px, py, pz, 0.0, 0.0, 0.0, r, 0.0, 6);
                SkillMoves.snd(c, "minecraft:entity.lightning.thunder", 0.6f, 1.3f);
                break;
            }
            case "hydra": {
                Vec3d look = c.look;
                for (int i2 = 0; i2 < 7; ++i2) {
                    double a = (double)(i2 - 3) * 0.18;
                    double ca = Math.cos(a);
                    double sa = Math.sin(a);
                    SkillMoves.arrow(c, px + look.x, c.eyeY() - 0.1, pz + look.z, (look.x * ca - look.z * sa) * 2.6, look.y * 2.6, (look.z * ca + look.x * sa) * 2.6, dmg, false);
                }
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.7f);
                break;
            }
            case "venomstring": {
                SkillMoves.debuffArea(c, px, py, pz, 8.0, MobEffects.POISON, 160, 1);
                SkillMoves.debuffArea(c, px, py, pz, 8.0, MobEffects.WEAKNESS, 120, 0);
                SkillMoves.fx(c, 13, 13, px, py, pz, 0.0, 0.0, 0.0, 7.0, 0.0, 60);
                SkillMoves.snd(c, "minecraft:entity.slime.squish", 1.0f, 0.6f);
                break;
            }
            case "archon": {
                SkillServer.schedule(2, () -> {
                    Fx.at(c.w, Fx.v(5, 3), 6, p.posX, p.posY, p.posZ, 3.0);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, 5.5, dmg * 0.8f, SkillShapes.hit().push(0.8));
                });
                break;
            }
            case "seraph": {
                for (EntityPlayer o : SkillMoves.allies(c, 10.0)) {
                    SkillMoves.effect(o, MobEffects.INSTANT_HEALTH, 1, 1);
                    SkillMoves.effect(o, MobEffects.REGENERATION, 160, 1);
                }
                for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, 6.0)) {
                    SkillMoves.fx(c, 6, 12, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 4.0, 0.8, 8);
                    SkillShapes.damage(c, t, dmg * 0.6f, SkillShapes.hit().noFx());
                }
                SkillMoves.snd(c, "minecraft:block.note.chime", 1.0f, 1.4f);
                break;
            }
        }
    }

    static void artIntro(SkillCtx c) {
        EntityPlayerMP p = c.p;
        String col = c.legend.isEmpty() ? "light_purple" : "gold";
        String nm = c.name;
        // straight to the player: console /title commands were echoed to every op
        if (p.connection != null) {
            net.minecraft.util.text.TextComponentString sub = new net.minecraft.util.text.TextComponentString(nm);
            sub.getStyle().setColor(c.legend.isEmpty() ? net.minecraft.util.text.TextFormatting.LIGHT_PURPLE : net.minecraft.util.text.TextFormatting.GOLD).setBold(true);
            p.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(2, 26, 8));
            p.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(net.minecraft.network.play.server.SPacketTitle.Type.SUBTITLE, sub));
            p.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(net.minecraft.network.play.server.SPacketTitle.Type.TITLE, new net.minecraft.util.text.TextComponentString("")));
        }
        Fx.send(c.w, 51, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 0.6, 0.0, 26, -1);
        Fx.send(c.w, 12, c.el, p.posX, p.posY + 0.05, p.posZ, 0.0, 0.0, 0.0, 2.6, 0.0, 22, -1);
        Fx.send(c.w, 8, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 2.2, 3.0, 4, p.getEntityId());
        SkillMoves.snd(c, "minecraft:block.enchantment_table.use", 1.0f, 0.6f);
        SkillMoves.snd(c, "minecraft:entity.illusion_illager.prepare_mirror", 0.8f, 1.0f);
    }

    static void artBoom(SkillCtx c, Vec3d at, float power) {
        Fx.send(c.w, 50, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, 0.35 * (double)power, 0.0, 6, -1);
        Fx.shake(c.w, at.x, at.y, at.z, 24.0, 1.6f * power, 12);
        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 1.2f, 0.6f);
        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.lightning.thunder", 0.4f, 1.6f);
    }

    private static void awaken(SkillCtx c, Vec3d at, double r, float dmg) {
        Fx.send(c.w, 50, 12, at.x, at.y, at.z, 0.0, 0.0, 0.0, 0.3, 0.0, 6, -1);
        Fx.send(c.w, 34, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r * 0.7, 0.0, 14, -1);
        Fx.send(c.w, Fx.v(6, 3), c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, 9.0, 1.6, 16, -1);
        switch (c.element) {
            case "lightning": {
                for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
                    Fx.send(c.w, 37, c.el, t.posX, t.posY + 14.0, t.posZ, t.posX, t.posY, t.posZ, 0.25, 0.0, 8, -1);
                }
                break;
            }
            case "fire": {
                Fx.send(c.w, 36, c.el, at.x - 4.0, at.y + 16.0, at.z - 2.0, at.x, at.y, at.z, 1.6, 0.0, 8, -1);
                Fx.send(c.w, 13, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r * 0.7, 0.0, 60, -1);
                break;
            }
            case "ice": {
                Fx.send(c.w, 16, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r * 0.6, 0.0, 1, -1);
                break;
            }
            case "earth": {
                for (int k = 0; k < 6; ++k) {
                    double a = Math.PI * 2 * (double)k / 6.0;
                    Fx.send(c.w, 32, c.el, at.x, at.y, at.z, Math.cos(a), 0.0, Math.sin(a), r, 0.0, 40, -1);
                }
                break;
            }
            case "necromancy": 
            case "sorcery": 
            case "magic": 
            case "shadow": {
                Fx.send(c.w, 33, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r * 0.5, 5.0, 30, -1);
                break;
            }
            default: {
                Fx.send(c.w, Fx.v(2, 3), c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r * 1.2, 0.0, 8, -1);
            }
        }
        SkillServer.schedule(6, () -> {
            Fx.at(c.w, Fx.v(5, 3), c.el, at.x, at.y + 0.3, at.z, r * 0.6);
            SkillShapes.area(c, at.x, at.y, at.z, r, dmg * 0.5f, SkillShapes.hit().lift(0.4).from(at).noFx());
            SkillMoves.artBoom(c, at, 1.0f);
        });
    }

    /*
     * WARNING - void declaration
     */
    private static void art(SkillCtx c) {
        double[] st = SkillCatalog.artStats(c.in);
        EntityPlayerMP p = c.p;
        float per = c.dmg(st[0], SkillCatalog.artPerHit(c.in));
        double R = st[1] * (double)c.size;
        double px = p.posX;
        double py = p.posY;
        double pz = p.posZ;
        Vec3d me = new Vec3d(px, py, pz);
        SkillMoves.artIntro(c);
        if (!c.legend.isEmpty() && LegendArts.cast(c)) {
            return;
        }
        if (c.in.isWand()) {
            SkillMoves.wandArt(c, st, per, R);
            if (!c.legend.isEmpty()) {
                Vec3d at = SkillMoves.aimGround(c, 24.0);
                SkillServer.schedule(24, () -> SkillMoves.awaken(c, at, 6.0, per * 2.0f));
            }
            return;
        }
        Vec3d center = me;
        int finish = 20;
        switch (c.in.type) {
            case "dagger": {
                List<EntityLivingBase> list = SkillShapes.around(c.w, px, py, pz, 10.0);
                list.sort((a, b) -> Double.compare(a.getDistanceSq(p), b.getDistanceSq(p)));
                SkillMoves.effect(p, MobEffects.INVISIBILITY, 40, 0);
                SkillMoves.effect(p, MobEffects.RESISTANCE, 40, 3);
                int n = Math.min(5, list.size());
                for (int i = 0; i < n; ++i) {
                    EntityLivingBase t = list.get(i);
                    SkillServer.schedule(4 + i * 4, () -> {
                        if (t.isDead || p.isDead) {
                            return;
                        }
                        Vec3d tl = t.getLookVec();
                        double bx = t.posX - tl.x * 1.3;
                        double bz = t.posZ - tl.z * 1.3;
                        float yaw = (float)(Math.atan2(t.posZ - bz, t.posX - bx) * 180.0 / Math.PI) - 90.0f;
                        SkillMoves.fx(c, 9, 10, p.posX, p.posY, p.posZ, bx, t.posY, bz, 0.0, 0.0, 3);
                        SkillShapes.safeTeleport(p, bx, t.posY, bz, yaw, 10.0f);
                        boolean low = t.getHealth() < t.getMaxHealth() * 0.3f;
                        SkillMoves.fx(c, 1, c.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, -tl.x, 0.0, -tl.z, 1.4, 0.0, 4);
                        SkillShapes.damage(c, t, low ? per * 3.0f : per, SkillShapes.hit().noFx());
                        Fx.sound(t, "minecraft:entity.player.attack.crit", 1.0f, low ? 0.6f : 1.3f);
                        if (low) {
                            Fx.send(c.w, Fx.v(6, 1), 9, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 3.0, 0.8, 8, -1);
                        }
                    });
                }
                finish = 6 + n * 4;
                break;
            }
            case "parrying_dagger": {
                SkillEvents.startCounter(c, per, 60);
                Fx.send(c.w, 34, c.el, px, py, pz, 0.0, 0.0, 0.0, 1.6, 1.0, 60, p.getEntityId());
                SkillMoves.effect(p, MobEffects.SLOWNESS, 60, 1);
                finish = 60;
                break;
            }
            case "longsword": 
            case "vanilla_sword": {
                Vec3d at;
                center = at = SkillMoves.aimGround(c, 22.0);
                SkillMoves.fx(c, 30, c.el == 0 ? 12 : c.el, at.x, at.y, at.z, c.lx, 0.0, c.lz, 7.0f * c.size, 10.0, 50);
                SkillMoves.fx(c, 12, 12, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R, 0.0, 12);
                SkillServer.schedule(10, () -> {
                    Fx.at(c.w, Fx.v(5, 4), 12, at.x, at.y, at.z, R * 0.7);
                    SkillShapes.area(c, at.x, at.y, at.z, R, per, SkillShapes.hit().lift(0.6).push(0.6).from(at));
                    for (int k = 0; k < 4; ++k) {
                        double a = 1.5707963267948966 * (double)k + Math.atan2(c.lz, c.lx);
                        double dx = Math.cos(a);
                        double dz = Math.sin(a);
                        Fx.send(c.w, 14, 12, at.x, at.y + 0.6, at.z, dx, 0.0, dz, 3.0, 1.0, 10, -1);
                        Set<Integer> once = SkillShapes.set();
                        SkillServer.repeat(1, 2, 5, i -> SkillShapes.line(c, new Vec3d(at.x + dx * (double)(1 + 2 * i), at.y + 0.8, at.z + dz * (double)(1 + 2 * i)), new Vec3d(dx, 0.0, dz), 2.2, 1.6, per * 0.5f, SkillShapes.hit().push(0.6), once));
                    }
                    SkillMoves.artBoom(c, at, 1.3f);
                });
                break;
            }
            case "katana": {
                Vec3d at;
                center = at = new Vec3d(c.fx(4.0), py, c.fz(4.0));
                SkillMoves.effect(p, MobEffects.INVISIBILITY, 24, 0);
                SkillMoves.effect(p, MobEffects.RESISTANCE, 24, 2);
                for (EntityLivingBase entityLivingBase : SkillShapes.around(c.w, at.x, at.y, at.z, R)) {
                    entityLivingBase.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 24, 9, false, false));
                }
                SkillMoves.fx(c, 12, c.el, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R, 0.0, 22);
                SkillServer.repeat(2, 2, 8, i -> {
                    List<EntityLivingBase> list = SkillShapes.around(c.w, at.x, at.y, at.z, R);
                    if (!list.isEmpty()) {
                        EntityLivingBase t = list.get(RNG.nextInt(list.size()));
                        Fx.at(c.w, 22, c.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, 1.4);
                        SkillShapes.damage(c, t, per, SkillShapes.hit().noFx());
                    } else {
                        Fx.at(c.w, 22, c.el, at.x + (RNG.nextDouble() - 0.5) * R, at.y + 1.0, at.z + (RNG.nextDouble() - 0.5) * R, 1.4);
                    }
                    Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.player.attack.sweep", 0.8f, 1.2f + (float)i * 0.1f);
                });
                SkillServer.schedule(20, () -> {
                    Fx.send(c.w, 1, c.el, at.x, at.y + 1.2, at.z, c.lx, 0.0, c.lz, 3.0, 0.0, 6, -1);
                    SkillShapes.area(c, at.x, at.y, at.z, R, per * 3.0f, SkillShapes.hit().push(0.5).from(at));
                    SkillMoves.artBoom(c, at, 1.1f);
                });
                break;
            }
            case "saber": {
                if (c.el == 0) {
                    c.el = 9;
                }
                double[] angs = new double[]{-0.4, 0.0, 0.4};
                for (int k = 0; k < 3; ++k) {
                    double d = angs[k];
                    double dx = c.lx * Math.cos(d) - c.lz * Math.sin(d);
                    double dz = c.lx * Math.sin(d) + c.lz * Math.cos(d);
                    Set<Integer> once = SkillShapes.set();
                    SkillServer.schedule(2 + k * 3, () -> {
                        Fx.send(c.w, 14, c.el, p.posX + dx, p.posY + 0.9, p.posZ + dz, dx, 0.0, dz, 3.5, 1.0, 9, -1);
                        Fx.sound(p, "minecraft:entity.player.attack.sweep", 1.0f, 0.7f);
                    });
                    double sx = px;
                    double sz = pz;
                    SkillServer.repeat(3 + k * 3, 1, 8, i -> {
                        int n = SkillShapes.line(c, new Vec3d(sx + dx * (double)(1 + i), py + 1.0, sz + dz * (double)(1 + i)), new Vec3d(dx, 0.0, dz), 1.2, 1.8, per, SkillShapes.hit().push(0.3), once);
                        if (n > 0) {
                            p.heal(per * (float)n * 0.25f);
                        }
                    });
                }
                center = new Vec3d(c.fx(5.0), py, c.fz(5.0));
                finish = 14;
                break;
            }
            case "rapier": {
                SkillServer.repeat(1, 2, 12, i -> {
                    double a = (RNG.nextDouble() - 0.5) * 0.7;
                    double dx = c.lx * Math.cos(a) - c.lz * Math.sin(a);
                    double dz = c.lx * Math.sin(a) + c.lz * Math.cos(a);
                    Vec3d from = SkillMoves.chest(p);
                    Vec3d to = from.addVector(dx * R, (RNG.nextDouble() - 0.5) * 0.8, dz * R);
                    SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, to.x, to.y, to.z, 0.2, 0.0, 2);
                    SkillShapes.cone(c, R, 0.45, per, SkillShapes.hit().noFx());
                    SkillMoves.snd(c, "minecraft:entity.player.attack.crit", 0.5f, 1.6f + RNG.nextFloat() * 0.3f);
                });
                SkillServer.schedule(26, () -> {
                    Vec3d from = SkillMoves.chest(p);
                    Vec3d dir = p.getLookVec().normalize();
                    Vec3d end = from.add(dir.scale(10.0));
                    SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, end.x, end.y, end.z, 0.8, 0.0, 6);
                    SkillShapes.line(c, from, dir, 10.0, 1.2, per * 4.0f, SkillShapes.hit().push(0.8), null);
                    SkillMoves.artBoom(c, end, 0.9f);
                });
                center = new Vec3d(c.fx(4.0), py, c.fz(4.0));
                finish = 26;
                break;
            }
            case "greatsword": 
            case "vanilla_axe": {
                SkillMoves.fx(c, 0, c.el, px, py + 1.4, pz, c.lx, 0.0, c.lz, 4.5, 3.2, 4);
                SkillMoves.fx(c, 14, c.el, px + c.lx, py + 1.0, pz + c.lz, c.lx, 0.0, c.lz, 6.0, 1.25, 12);
                SkillMoves.fx(c, 32, 5, px + c.lx, py, pz + c.lz, c.lx, 0.0, c.lz, R, 0.0, 50);
                Set<Integer> once = SkillShapes.set();
                double lx = c.lx;
                double lz = c.lz;
                SkillServer.repeat(1, 1, 12, i -> {
                    double a = 1.0 + 1.25 * (double)i;
                    SkillShapes.line(c, new Vec3d(px + lx * a, py + 1.0, pz + lz * a), new Vec3d(lx, 0.0, lz), 1.4, 3.0, per, SkillShapes.hit().lift(0.5).push(0.4), once);
                    if (i % 3 == 0) {
                        Fx.send(c.w, 17, 5, px + lx * a, py, pz + lz * a, 0.0, 0.0, 0.0, 1.5, 0.0, 1, -1);
                    }
                });
                SkillMoves.artBoom(c, me, 1.0f);
                center = new Vec3d(c.fx(R), py, c.fz(R));
                finish = 14;
                break;
            }
            case "hammer": {
                SkillShapes.launch(p, c.lx * 0.6, 1.35, c.lz * 0.6);
                Fx.on(p, 19, c.el, 0.8, 0.0, 30);
                SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 1.0f, 0.6f);
                SkillMoves.onLanding(p, 6, 40, () -> {
                    double x = p.posX;
                    double y = p.posY;
                    double z = p.posZ;
                    Fx.at(c.w, Fx.v(5, 1), c.el, x, y, z, R * 0.7);
                    Fx.send(c.w, 16, 5, x, y, z, 0.0, 0.0, 0.0, R * 0.7, 0.0, 1, -1);
                    Fx.send(c.w, Fx.v(2, 4), c.el, x, y, z, 0.0, 0.0, 0.0, R, 0.0, 7, -1);
                    for (int k = 0; k < 5; ++k) {
                        double a = Math.PI * 2 * (double)k / 5.0;
                        Fx.send(c.w, 32, 5, x, y, z, Math.cos(a), 0.0, Math.sin(a), R, 0.0, 40, -1);
                    }
                    SkillShapes.area(c, x, y, z, R, per, SkillShapes.hit().lift(0.8).push(0.6));
                    SkillMoves.artBoom(c, new Vec3d(x, y, z), 1.5f);
                    if (!c.legend.isEmpty()) {
                        SkillMoves.awaken(c, new Vec3d(x, y, z), R, per);
                    }
                });
                return;
            }
            case "warhammer": {
                SkillMoves.fx(c, 32, 5, px + c.lx, py, pz + c.lz, c.lx, 0.0, c.lz, R, 0.0, 60);
                double lx = c.lx;
                double lz = c.lz;
                Set<Integer> once = SkillShapes.set();
                SkillServer.repeat(3, 2, 8, i -> {
                    double a = 2.0 + R * (double)i / 8.0;
                    double x = px + lx * a;
                    double z = pz + lz * a;
                    Fx.send(c.w, 16, 5, x, py, z, 0.0, 0.0, 0.0, 1.4, 0.0, 1, -1);
                    Fx.send(c.w, Fx.v(6, 4), 5, x, py, z, 0.0, 0.0, 0.0, 2.5, 0.9, 8, -1);
                    SkillShapes.areaOnce(c, x, py, z, 2.2, per, SkillShapes.hit().lift(0.9).stagger(), once);
                    Fx.shake(c.w, x, py, z, 14.0, 0.9f, 5);
                    Fx.sound(c.w, x, py, z, "minecraft:entity.generic.explode", 0.7f, 0.5f + (float)i * 0.05f);
                });
                center = new Vec3d(c.fx(R), py, c.fz(R));
                finish = 20;
                break;
            }
            case "mace": {
                Fx.send(c.w, 34, c.el == 0 ? 12 : c.el, px, py + 2.2, pz, 0.0, 0.0, 0.0, 2.2, 0.0, 34, -1);
                SkillServer.repeat(2, 10, 3, i -> {
                    Fx.send(c.w, Fx.v(2, 1), 12, px, py, pz, 0.0, 0.0, 0.0, R, 0.0, 6, -1);
                    for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, R)) {
                        t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 20, 9, false, false));
                        SkillShapes.damage(c, t, per, SkillShapes.hit().stagger().noFx());
                    }
                    Fx.sound(c.w, px, py, pz, "minecraft:block.note.bell", 1.5f, 0.5f + (float)i * 0.1f);
                    Fx.shake(c.w, px, py, pz, 14.0, 0.7f, 5);
                });
                SkillServer.schedule(32, () -> {
                    Fx.at(c.w, Fx.v(5, 4), 12, px, py, pz, R * 0.6);
                    SkillShapes.area(c, px, py, pz, R, per * 2.5f, SkillShapes.hit().push(1.0).lift(0.4));
                    Fx.sound(c.w, px, py, pz, "minecraft:block.anvil.land", 1.0f, 0.5f);
                    SkillMoves.artBoom(c, me, 1.2f);
                });
                finish = 32;
                break;
            }
            case "battleaxe": {
                if (c.el == 0) {
                    c.el = 9;
                }
                SkillMoves.effect(p, MobEffects.RESISTANCE, 64, 0);
                Fx.send(c.w, 21, c.el, px, py, pz, 0.0, 0.0, 0.0, 3.0, 0.0, 60, p.getEntityId());
                Fx.send(c.w, 33, c.el, px, py, pz, 0.0, 0.0, 0.0, 2.6, 3.0, 60, p.getEntityId());
                SkillServer.repeat(0, 5, 12, i -> {
                    int n = 0;
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, R)) {
                        SkillShapes.pull(t, p.posX, p.posZ, 0.4);
                        if (!SkillShapes.damage(c, t, per * (1.0f + 0.15f * (float)i), SkillShapes.hit().noFx())) continue;
                        ++n;
                    }
                    p.heal((float)n * per * 0.2f);
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.7f, 0.6f + (float)i * 0.05f);
                });
                finish = 60;
                break;
            }
            case "spear": {
                Vec3d from = SkillMoves.chest(p);
                Vec3d dir = c.look.normalize();
                Vec3d vec3d = from.add(dir.scale(R));
                RayTraceResult rt = c.w.rayTraceBlocks(from, vec3d, false, true, false);
                double len = rt != null ? rt.hitVec.distanceTo(from) : R;
                SkillMoves.fx(c, 31, c.el == 0 ? 11 : c.el, from.x, from.y, from.z, dir.x, dir.y, dir.z, 3.2, 2.0, (int)(len / 2.0) + 4);
                Set<Integer> once = SkillShapes.set();
                int steps = (int)Math.ceil(len / 2.0);
                SkillServer.repeat(1, 1, steps, i -> SkillShapes.line(c, from.add(dir.scale(2.0 * (double)i)), dir, 2.2, 1.3, per * 0.6f, SkillShapes.hit().push(0.4), once));
                Vec3d hitAt = from.add(dir.scale(len));
                SkillServer.schedule(steps + 1, () -> {
                    Fx.at(c.w, Fx.v(5, 2), c.el == 0 ? 11 : c.el, hitAt.x, hitAt.y, hitAt.z, 3.0);
                    SkillShapes.area(c, hitAt.x, hitAt.y, hitAt.z, 3.5, per, SkillShapes.hit().push(0.8).lift(0.4).from(hitAt));
                    SkillMoves.artBoom(c, hitAt, 1.1f);
                });
                SkillMoves.snd(c, "minecraft:entity.enderdragon.growl", 0.6f, 1.4f);
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.4f);
                center = hitAt;
                finish = steps + 2;
                break;
            }
            case "pike": {
                Vec3d at = new Vec3d(c.fx(2.0), py, c.fz(2.0));
                double lx = c.lx;
                double lz = c.lz;
                SkillMoves.fx(c, 35, c.el, at.x, at.y, at.z, lx, 0.0, lz, R, 0.0, 100);
                SkillServer.repeat(2, 5, 20, i -> {
                    for (EntityLivingBase t : SkillShapes.lineTargets(c.w, new Vec3d(at.x - lz * R / 2.0, py + 1.0, at.z + lx * R / 2.0), new Vec3d(-lz, 0.0, lx).scale(-1.0), R, 1.8)) {
                        t.motionX = lx * 0.9;
                        t.motionZ = lz * 0.9;
                        t.velocityChanged = true;
                        t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 10, 2, false, false));
                        SkillShapes.damage(c, t, per, SkillShapes.hit().noFx());
                    }
                });
                SkillMoves.snd(c, "minecraft:item.shield.block", 1.0f, 0.6f);
                center = at;
                finish = 100;
                break;
            }
            case "lance": {
                SkillMoves.effect(p, MobEffects.SPEED, 24, 4);
                SkillMoves.effect(p, MobEffects.RESISTANCE, 30, 1);
                Set<Integer> once = SkillShapes.set();
                double lx = c.lx;
                double lz = c.lz;
                double[] last = new double[]{px, py, pz};
                SkillServer.repeat(0, 1, 20, i -> {
                    SkillShapes.launch(p, lx * 1.3, p.onGround ? 0.05 : p.motionY, lz * 1.3);
                    SkillShapes.areaOnce(c, p.posX, p.posY, p.posZ, 2.6, per, SkillShapes.hit().lift(0.7).push(1.3), once);
                    Fx.send(c.w, 9, 11, last[0], last[1], last[2], p.posX, p.posY, p.posZ, 0.0, 0.0, 3, -1);
                    last[0] = p.posX;
                    last[1] = p.posY;
                    last[2] = p.posZ;
                    if (i % 4 == 0) {
                        SkillMoves.snd(c, "minecraft:entity.horse.gallop", 1.0f, 0.8f);
                    }
                });
                SkillServer.schedule(21, () -> {
                    Vec3d at = new Vec3d(p.posX, p.posY, p.posZ);
                    Fx.at(c.w, 5, 11, at.x, at.y, at.z, 3.5);
                    SkillShapes.area(c, at.x, at.y, at.z, 4.5, per * 1.5f, SkillShapes.hit().push(1.2).lift(0.5).from(at));
                    SkillMoves.artBoom(c, at, 1.0f);
                });
                finish = 22;
                break;
            }
            case "halberd": {
                SkillMoves.fx(c, 0, c.el, px, py + 1.0, pz, c.lx, 0.0, c.lz, 3.0, Math.PI * 2, 6);
                Set<Integer> once = SkillShapes.set();
                SkillShapes.areaOnce(c, px, py, pz, 3.2, per, SkillShapes.hit().push(0.4), once);
                SkillServer.schedule(7, () -> {
                    SkillMoves.fx(c, 0, c.el == 0 ? 8 : c.el, p.posX, p.posY + 1.2, p.posZ, -c.lx, 0.0, -c.lz, R, Math.PI * 2, 8);
                    Fx.send(c.w, Fx.v(2, 2), c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, R + 1.0, 0.0, 6, -1);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, R, per * 1.3f, SkillShapes.hit().push(0.9).lift(0.3));
                    SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 1.0f);
                });
                finish = 8;
                break;
            }
            case "glaive": {
                if (c.status.isEmpty()) {
                    c.status = "fire";
                }
                SkillMoves.fx(c, 0, 1, px, py + 1.0, pz, c.lx, 0.0, c.lz, R * 0.85, 4.7, 4);
                SkillMoves.fx(c, 0, 1, px, py + 0.6, pz, c.lx, 0.0, c.lz, R * 0.6, 4.7, 5);
                ArrayList<EntityLivingBase> hitList = new ArrayList<EntityLivingBase>();
                for (EntityLivingBase entityLivingBase : SkillShapes.around(c.w, px, py, pz, R)) {
                    double dx = entityLivingBase.posX - px;
                    double dz = entityLivingBase.posZ - pz;
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (!(d < 1.2) && !((dx * c.lx + dz * c.lz) / d >= Math.cos(2.35))) continue;
                    hitList.add(entityLivingBase);
                    SkillShapes.damage(c, entityLivingBase, per, SkillShapes.hit().fire(6).push(0.5));
                }
                SkillServer.schedule(3, () -> {
                    int kills = 0;
                    for (EntityLivingBase t : hitList) {
                        if (!t.isDead && !(t.getHealth() <= 0.0f)) continue;
                        ++kills;
                    }
                    if (kills > 0) {
                        SkillServer.reduceCooldown(p, 2, Math.min(600, kills * 240));
                        SkillServer.msg(p, "\u00a76Reaper's Harvest: \u00a7f" + kills + " souls \u00a77(cooldown -" + Math.min(30, kills * 12) + "s)");
                    }
                });
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 1.0f, 0.6f);
                SkillMoves.artBoom(c, me, 0.9f);
                finish = 4;
                break;
            }
            case "staff": {
                SkillShapes.launch(p, c.lx * 0.4, 1.2, c.lz * 0.4);
                SkillMoves.effect(p, (Potion)Potion.REGISTRY.getObject(new ResourceLocation("potioncore", "slow_fall")), 80, 0);
                SkillMoves.onLanding(p, 6, 50, () -> {
                    double x = p.posX;
                    double y = p.posY;
                    double z = p.posZ;
                    Fx.send(c.w, 33, 11, x, y, z, 0.0, 0.0, 0.0, 3.0, 6.0, 40, -1);
                    SkillServer.repeat(0, 5, 8, i -> {
                        for (EntityLivingBase t : SkillShapes.around(c.w, x, y, z, R)) {
                            SkillShapes.pull(t, x, z, 0.3);
                            t.motionY = 0.45;
                            t.velocityChanged = true;
                            SkillShapes.damage(c, t, per, SkillShapes.hit().noFx());
                        }
                        Fx.sound(c.w, x, y, z, "minecraft:entity.enderdragon.flap", 0.7f, 1.4f);
                    });
                    SkillServer.schedule(42, () -> {
                        for (EntityLivingBase t : SkillShapes.around(c.w, x, y, z, R)) {
                            t.motionY = -1.5;
                            t.velocityChanged = true;
                        }
                        Fx.at(c.w, 5, 11, x, y, z, R * 0.6);
                        SkillShapes.area(c, x, y, z, R, per * 2.5f, SkillShapes.hit().push(0.8));
                        SkillMoves.artBoom(c, new Vec3d(x, y, z), 1.2f);
                        if (!c.legend.isEmpty()) {
                            SkillMoves.awaken(c, new Vec3d(x, y, z), R, per * 2.0f);
                        }
                    });
                });
                return;
            }
            case "longbow": {
                Vec3d at;
                center = at = SkillMoves.aimGround(c, 30.0);
                SkillMoves.fx(c, 12, 8, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R, 0.0, 34);
                SkillServer.repeat(6, 2, 12, i -> {
                    for (int k = 0; k < 10; ++k) {
                        double ox = (RNG.nextDouble() * 2.0 - 1.0) * R;
                        double oz = (RNG.nextDouble() * 2.0 - 1.0) * R;
                        EntitySkillBolt b = SkillMoves.arrow(c, at.x + ox, at.y + 14.0 + RNG.nextDouble() * 4.0, at.z + oz, (RNG.nextDouble() - 0.5) * 0.3, -2.4, (RNG.nextDouble() - 0.5) * 0.3, per, c.flame, null, 0.18);
                        b.maxLife = 30;
                    }
                    if (i % 2 == 0) {
                        Fx.sound(c.w, at.x, at.y + 10.0, at.z, "minecraft:entity.firework.twinkle", 1.0f, 1.0f + (float)i * 0.08f);
                    }
                });
                SkillServer.schedule(32, () -> {
                    Fx.at(c.w, Fx.v(5, 3), 8, at.x, at.y, at.z, 4.0);
                    SkillShapes.area(c, at.x, at.y, at.z, R, per * 3.0f, SkillShapes.hit().lift(0.5).from(at));
                    SkillMoves.artBoom(c, at, 1.2f);
                });
                finish = 32;
                break;
            }
            case "crossbow": {
                SkillMoves.effect(p, MobEffects.SLOWNESS, 20, 3);
                SkillServer.schedule(20, () -> {
                    Vec3d dir;
                    Vec3d end;
                    Vec3d from = SkillMoves.chest(p);
                    RayTraceResult rt = c.w.rayTraceBlocks(from, end = from.add((dir = p.getLookVec().normalize()).scale(R)), false, true, false);
                    double len = rt != null ? rt.hitVec.distanceTo(from) : R;
                    end = from.add(dir.scale(len));
                    SkillMoves.fx(c, 4, c.el == 0 ? 3 : c.el, from.x, from.y, from.z, end.x, end.y, end.z, 1.0, 0.0, 8);
                    SkillMoves.fx(c, 31, c.el, from.x, from.y, from.z, dir.x, dir.y, dir.z, 2.5, 6.0, 8);
                    SkillShapes.line(c, from, dir, len, 1.4, per, SkillShapes.hit().push(1.5).lift(0.3), null);
                    Fx.at(c.w, Fx.v(5, 2), c.el, end.x, end.y, end.z, 3.0);
                    SkillShapes.area(c, end.x, end.y, end.z, 3.0, per * 0.5f, SkillShapes.hit().from(end).noFx());
                    SkillShapes.launch(p, -dir.x * 1.0, 0.2, -dir.z * 1.0);
                    SkillMoves.artBoom(c, end, 1.3f);
                });
                center = new Vec3d(c.fx(10.0), py, c.fz(10.0));
                finish = 20;
                break;
            }
            case "bow": {
                SkillShapes.launch(p, 0.0, 1.05, 0.0);
                SkillMoves.onLanding(p, 40, 140, () -> SkillMoves.at(c, 2, p.posX, p.posY, p.posZ, 2.0));
                SkillMoves.effect(p, MobEffects.RESISTANCE, 50, 2);
                int waves = 16;
                int perWave = 5;
                SkillServer.repeat(8, 1, 32, i -> {
                    p.motionY = 0.01;
                    p.motionX *= 0.5;
                    p.motionZ *= 0.5;
                    p.fallDistance = 0.0f;
                    p.velocityChanged = true;
                });
                SkillMoves.fx(c, 12, 8, px, py + 0.05, pz, 0.0, 0.0, 0.0, R * 0.5, 0.0, 40);
                SkillServer.repeat(9, 2, 16, i -> {
                    List<EntityLivingBase> pool = SkillShapes.around(c.w, p.posX, py, p.posZ, R, 8.0, 10.0);
                    for (int k = 0; k < 5; ++k) {
                        int n = i * 5 + k;
                        double a = (double)n * 2.39996 + RNG.nextDouble() * 0.3;
                        double vx = Math.cos(a) * 1.3;
                        double vz = Math.sin(a) * 1.3;
                        EntityLivingBase t = pool.isEmpty() ? null : pool.get(n % pool.size());
                        EntitySkillBolt b = SkillMoves.arrow(c, p.posX + Math.cos(a) * 0.8, p.posY + 1.2, p.posZ + Math.sin(a) * 0.8, vx, t == null ? -0.6 : 0.4, vz, per, c.flame, t, t == null ? 0.05 : 0.3);
                        b.maxLife = 45;
                    }
                    SkillMoves.fx(c, 21, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 1.6, 0.0, 3);
                    SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.9f + (float)(i % 4) * 0.15f);
                    if (i % 3 == 0) {
                        SkillMoves.snd(c, "minecraft:entity.firework.twinkle", 0.6f, 1.4f);
                    }
                });
                SkillServer.schedule(42, () -> {
                    EntityLivingBase big = null;
                    double bh = -1.0;
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, py, p.posZ, R, 8.0, 10.0)) {
                        if (!((double)t.getMaxHealth() > bh)) continue;
                        bh = t.getMaxHealth();
                        big = t;
                    }
                    Vec3d at = big != null ? new Vec3d(big.posX, big.posY, big.posZ) : SkillMoves.aimGround(c, 20.0);
                    SkillMoves.fx(c, 31, c.el, at.x, at.y + 12.0, at.z, 0.0, -1.0, 0.0, 6.0, 4.0, 8);
                    SkillMoves.fx(c, 4, c.el, at.x, at.y + 14.0, at.z, at.x, at.y, at.z, 1.1, 0.0, 6);
                    SkillServer.schedule(3, () -> {
                        Fx.at(c.w, Fx.v(5, 1), c.el, at.x, at.y, at.z, 4.5);
                        SkillMoves.fx(c, 32, c.el, at.x, at.y + 0.05, at.z, 1.0, 0.0, 0.0, 6.0, 0.0, 30);
                        SkillShapes.area(c, at.x, at.y, at.z, 6.0 * (double)c.size, per * 8.0f, SkillShapes.hit().lift(0.6).from(at));
                        SkillMoves.artBoom(c, at, 1.3f);
                    });
                });
                center = SkillMoves.aimGround(c, 20.0);
                finish = 46;
                break;
            }
            case "switch": {
                SkillServer.repeat(0, 10, 3, i -> {
                    double ang = i == 0 ? 1.5707963267948966 : (i == 1 ? -1.5707963267948966 : Math.PI);
                    double dx = c.lx * Math.cos(ang) - c.lz * Math.sin(ang);
                    double dz = c.lx * Math.sin(ang) + c.lz * Math.cos(ang);
                    double v = SkillShapes.dashSpeed(p, 3.5);
                    SkillShapes.launch(p, dx * v, 0.3, dz * v);
                    Vec3d look = p.getLookVec();
                    List<EntityLivingBase> tg = SkillMoves.aimTargets(c, 26.0, 0.3);
                    for (int k = 0; k < 14; ++k) {
                        double a = ((double)k - 6.5) * 0.11;
                        double ca = Math.cos(a);
                        double sa = Math.sin(a);
                        SkillMoves.arrow(c, p.posX + look.x, c.eyeY() - 0.1, p.posZ + look.z, (look.x * ca - look.z * sa) * 2.6, look.y * 2.6 + (RNG.nextDouble() - 0.5) * 0.2, (look.x * sa + look.z * ca) * 2.6, per, false, SkillMoves.pick(tg, k + i), tg.isEmpty() ? 0.1 : 0.25);
                    }
                    SkillMoves.fx(c, 21, 11, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 1.4, 0.0, 6);
                    SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 1.2f);
                });
                finish = 22;
                break;
            }
            case "pistol": {
                ArrayList<EntityLivingBase> list = new ArrayList<EntityLivingBase>();
                for (EntityLivingBase entityLivingBase : SkillShapes.around(c.w, px, py, pz, 30.0)) {
                    double dx = entityLivingBase.posX - px;
                    double dz = entityLivingBase.posZ - pz;
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (!(d > 0.5) || !((dx * c.lx + dz * c.lz) / d > 0.5) || !p.canEntityBeSeen(entityLivingBase)) continue;
                    list.add(entityLivingBase);
                }
                list.sort((a, b) -> Double.compare(a.getDistanceSq(p), b.getDistanceSq(p)));
                List<EntityLivingBase> marks = list.subList(0, Math.min((int)st[1], list.size()));
                SkillMoves.effect(p, MobEffects.SLOWNESS, 18, 3);
                for (EntityLivingBase t : marks) {
                    Fx.send(c.w, 12, 9, t.posX, t.posY + (double)t.height + 0.3, t.posZ, 0.0, 0.0, 0.0, 0.6, 0.0, 16, -1);
                    Fx.send(c.w, Fx.v(6, 3), 9, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, (double)t.height + 0.6, 0.5, 16, -1);
                }
                SkillMoves.snd(c, "minecraft:block.note.hat", 1.0f, 0.5f);
                for (int i = 0; i < marks.size(); ++i) {
                    EntityLivingBase t = marks.get(i);
                    SkillServer.schedule(16 + i, () -> {
                        if (t.isDead) {
                            return;
                        }
                        Vec3d mz = SkillMoves.muzzle(c);
                        Vec3d to = new Vec3d(t.posX, t.posY + (double)t.getEyeHeight() - 0.1, t.posZ);
                        SkillMoves.fx(c, 4, c.el == 0 ? 1 : c.el, mz.x, mz.y, mz.z, to.x, to.y, to.z, 0.15, 0.0, 4);
                        Fx.at(c.w, Fx.v(23, 1), 1, mz.x, mz.y, mz.z, 0.6);
                        SkillShapes.damage(c, t, per, SkillShapes.hit());
                        SkillMoves.snd(c, "minecraft:entity.firework.blast", 1.0f, 1.4f);
                    });
                }
                finish = 18 + marks.size();
                center = marks.isEmpty() ? me : new Vec3d(((EntityLivingBase)marks.get((int)0)).posX, ((EntityLivingBase)marks.get((int)0)).posY, ((EntityLivingBase)marks.get((int)0)).posZ);
                break;
            }
            case "shotgun": {
                Vec3d mz = SkillMoves.muzzle(c);
                Fx.at(c.w, 5, c.el == 0 ? 1 : c.el, mz.x + c.lx * 1.5, mz.y - 0.6, mz.z + c.lz * 1.5, 2.2);
                SkillMoves.fx(c, 14, 1, mz.x, mz.y - 0.6, mz.z, c.lx, 0.0, c.lz, 5.0, 1.5, 5);
                SkillShapes.cone(c, R, 0.9, per, SkillShapes.hit().push(2.0).lift(0.5));
                GunLogic.recoil(p, 3.0f, -1.2);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 1.2f, 0.9f);
                SkillMoves.artBoom(c, mz, 1.2f);
                center = new Vec3d(c.fx(3.0), py, c.fz(3.0));
                finish = 2;
                break;
            }
            case "rifle": {
                SkillMoves.effect(p, MobEffects.SLOWNESS, 32, 4);
                Vec3d aimPt = SkillShapes.aim(p, R);
                SkillMoves.fx(c, 12, 9, aimPt.x, aimPt.y + 0.1, aimPt.z, 0.0, 0.0, 0.0, 1.6, 0.0, 30);
                SkillMoves.snd(c, "minecraft:block.note.hat", 1.0f, 0.4f);
                SkillServer.schedule(30, () -> {
                    Vec3d dir;
                    Vec3d end;
                    Vec3d from = SkillMoves.muzzle(c);
                    RayTraceResult rt = c.w.rayTraceBlocks(from, end = from.add((dir = p.getLookVec().normalize()).scale(R)), false, true, false);
                    double len = rt != null ? rt.hitVec.distanceTo(from) : R;
                    end = from.add(dir.scale(len));
                    SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, end.x, end.y, end.z, 0.6, 0.0, 8);
                    SkillShapes.line(c, from, dir, len, 1.0, per, SkillShapes.hit().push(0.8), null);
                    Fx.at(c.w, Fx.v(5, 2), c.el, end.x, end.y, end.z, 3.0);
                    SkillShapes.area(c, end.x, end.y, end.z, 3.0, per * 0.5f, SkillShapes.hit().from(end).noFx());
                    GunLogic.recoil(p, 3.0f, -0.8);
                    SkillMoves.snd(c, "minecraft:entity.firework.large_blast", 1.4f, 0.6f);
                    SkillMoves.artBoom(c, end, 1.4f);
                });
                center = aimPt;
                finish = 30;
                break;
            }
            case "cannon": {
                Vec3d at;
                center = at = SkillMoves.aimGround(c, 40.0);
                SkillMoves.fx(c, 12, 1, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R + 1.0, 0.0, 36);
                SkillServer.repeat(4, 6, 5, i -> {
                    double x = at.x + (RNG.nextDouble() * 2.0 - 1.0) * R;
                    double z = at.z + (RNG.nextDouble() * 2.0 - 1.0) * R;
                    Fx.send(c.w, 36, 1, x - 3.0, at.y + 18.0, z - 2.0, x, at.y, z, 0.7, 0.0, 8, -1);
                    SkillServer.schedule(8, () -> {
                        Fx.at(c.w, Fx.v(5, 1), c.el == 0 ? 1 : c.el, x, at.y, z, 3.0);
                        SkillShapes.area(c, x, at.y, z, 3.2, per, SkillShapes.hit().lift(0.5).push(0.6).from(new Vec3d(x, at.y, z)));
                        Fx.shake(c.w, x, at.y, z, 20.0, 1.2f, 6);
                        Fx.sound(c.w, x, at.y, z, "minecraft:entity.generic.explode", 1.2f, 0.8f);
                    });
                });
                SkillMoves.snd(c, "minecraft:entity.firework.launch", 1.0f, 0.5f);
                finish = 40;
                break;
            }
        }
        if (!c.legend.isEmpty()) {
            Vec3d at = center;
            SkillServer.schedule(finish + 2, () -> SkillMoves.awaken(c, at, 6.0, per * 2.0f));
        }
    }

    private static void wandArt(SkillCtx c, double[] st, float per, double R) {
        EntityPlayerMP p = c.p;
        switch (c.in.wandElement()) {
            case "fire": {
                Vec3d aim = SkillMoves.aimGround(c, 32.0);
                SkillMoves.fx(c, 11, c.el, aim.x, aim.y, aim.z, 0.0, 0.0, 0.0, R, 0.0, 30);
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 1.0f, 0.5f);
                SkillServer.schedule(30, () -> {
                    SkillShapes.area(c, aim.x, aim.y, aim.z, R, per, SkillShapes.hit().fire(6).lift(0.5).push(0.6).from(aim));
                    Fx.shake(c.w, aim.x, aim.y, aim.z, 24.0, 2.0f, 12);
                    Fx.sound(c.w, aim.x, aim.y, aim.z, "minecraft:entity.generic.explode", 1.4f, 0.6f);
                    Fx.send(c.w, 13, c.el, aim.x, aim.y, aim.z, 0.0, 0.0, 0.0, R * 0.7, 0.0, 80, -1);
                });
                float burn = c.dmg(2.0, true);
                SkillServer.repeat(40, 10, 8, i -> SkillShapes.area(c, aim.x, aim.y, aim.z, R * 0.7, burn, SkillShapes.hit().fire(3).noFx().noStatus()));
                break;
            }
            case "ice": {
                Vec3d aim = SkillMoves.aimGround(c, 24.0);
                double r = st[1] * (double)c.size;
                SkillMoves.fx(c, 13, c.el, aim.x, aim.y, aim.z, 0.0, 0.0, 0.0, r, 0.0, 60);
                SkillMoves.fx(c, 12, c.el, aim.x, aim.y + 0.05, aim.z, 0.0, 0.0, 0.0, r, 0.0, 60);
                long until = c.w.getTotalWorldTime() + 64L;
                for (EntityLivingBase t : SkillShapes.around(c.w, aim.x, aim.y, aim.z, r)) {
                    t.getEntityData().setLong("za_st_frozen", until);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 9, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 1, false, false));
                    SkillMoves.fx(c, 6, c.el, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, (double)t.height + 0.5, (double)t.width + 0.5, 10);
                }
                SkillMoves.snd(c, "minecraft:block.glass.place", 1.0f, 0.5f);
                float chillTick = c.dmg(2.0, true);
                SkillServer.repeat(15, 15, 3, i -> SkillShapes.area(c, aim.x, aim.y, aim.z, r, chillTick, SkillShapes.hit().noFx().noStatus()));
                SkillServer.schedule(60, () -> {
                    Fx.at(c.w, Fx.v(3, 1), c.el, aim.x, aim.y + 1.0, aim.z, r * 0.5);
                    Fx.send(c.w, 16, c.el, aim.x, aim.y, aim.z, 0.0, 0.0, 0.0, r * 0.6, 0.0, 1, -1);
                    for (EntityLivingBase t : SkillShapes.around(c.w, aim.x, aim.y, aim.z, r)) {
                        boolean frozen = t.getEntityData().getLong("za_st_frozen") > c.w.getTotalWorldTime();
                        t.getEntityData().setLong("za_st_frozen", 0L);
                        SkillShapes.damage(c, t, frozen ? per * 1.5f : per, SkillShapes.hit().from(aim));
                    }
                    Fx.sound(c.w, aim.x, aim.y, aim.z, "minecraft:block.glass.break", 1.4f, 0.6f);
                    Fx.shake(c.w, aim.x, aim.y, aim.z, 16.0, 1.2f, 8);
                });
                break;
            }
            case "lightning": 
            case "magic": {
                boolean storm = "lightning".equals(c.in.wandElement());
                int pulses = 10;
                int every = storm ? 3 : 4;
                double len = st[1] * (double)c.size;
                SkillMoves.effect(p, MobEffects.SLOWNESS, 10 * every + 4, 1);
                SkillMoves.snd(c, storm ? "minecraft:entity.lightning.thunder" : "minecraft:entity.guardian.attack", 0.7f, 1.5f);
                SkillServer.repeat(0, every, 10, i -> {
                    Vec3d dir;
                    Vec3d end;
                    Vec3d from = new Vec3d(p.posX, p.posY + (double)p.getEyeHeight() - 0.2, p.posZ);
                    RayTraceResult rt = c.w.rayTraceBlocks(from, end = from.add((dir = p.getLookVec().normalize()).scale(len)), false, true, false);
                    double l = rt != null ? rt.hitVec.distanceTo(from) : len;
                    end = from.add(dir.scale(l));
                    SkillMoves.fx(c, 4, c.el, from.x + dir.x * 0.6, from.y + dir.y * 0.6, from.z + dir.z * 0.6, end.x, end.y, end.z, storm ? 0.8 : 0.7, 0.0, every + 1);
                    SkillShapes.line(c, from, dir, l, storm ? 1.2 : 1.0, per, SkillShapes.hit().noFx(), null);
                    if (i % 3 == 0) {
                        SkillMoves.snd(c, storm ? "minecraft:entity.lightning.impact" : "minecraft:block.note.hat", 0.3f, 1.6f);
                    }
                });
                break;
            }
            case "necromancy": {
                Fx.on(p, 19, c.el, 2.0, 0.0, 80);
                double r = st[1] * (double)c.size;
                SkillMoves.snd(c, "minecraft:entity.wither.ambient", 0.7f, 1.0f);
                SkillServer.repeat(0, 10, 8, i -> {
                    int hits = 0;
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                        if (!SkillShapes.damage(c, t, per, SkillShapes.hit().noFx())) continue;
                        ++hits;
                        if (i % 2 != 0) continue;
                        SkillMoves.fx(c, 15, c.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, p.posX, p.posY + 1.1, p.posZ, 0.5, 0.0, 3);
                    }
                    p.heal((float)hits * per * 0.4f);
                    SkillMoves.fx(c, 2, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, r, 0.0, 5);
                });
                break;
            }
            case "earth": {
                double x = p.posX;
                double y = p.posY;
                double z = p.posZ;
                Set<Integer> once = SkillShapes.set();
                SkillServer.repeat(0, 6, 3, i -> {
                    double r = R * (double)(i + 1) / 3.0;
                    Fx.send(c.w, 16, c.el, x, y, z, 0.0, 0.0, 0.0, r, 0.0, 1, -1);
                    Fx.send(c.w, Fx.v(2, 4), c.el, x, y, z, 0.0, 0.0, 0.0, r, 0.0, 4, -1);
                    SkillShapes.areaOnce(c, x, y, z, r, per, SkillShapes.hit().lift(0.8).stagger(), once);
                    Fx.shake(c.w, x, y, z, 18.0, 1.4f, 6);
                    Fx.sound(c.w, x, y, z, "minecraft:entity.generic.explode", 0.9f, 0.5f + (float)i * 0.1f);
                });
                break;
            }
            case "sorcery": {
                Vec3d aim = SkillMoves.aimGround(c, 24.0);
                SkillMoves.fx(c, 13, c.el, aim.x, aim.y, aim.z, 0.0, 0.0, 0.0, R, 0.0, 40);
                SkillMoves.fx(c, 7, c.el, aim.x, aim.y, aim.z, 0.0, 0.0, 0.0, 1.5, 3.0, 40);
                float tick = c.dmg(2.0, true);
                SkillMoves.snd(c, "minecraft:block.portal.trigger", 0.5f, 1.4f);
                SkillServer.repeat(0, 4, 10, i -> {
                    for (EntityLivingBase t : SkillShapes.around(c.w, aim.x, aim.y, aim.z, R)) {
                        SkillShapes.pull(t, aim.x, aim.z, 0.35);
                        SkillShapes.damage(c, t, tick, SkillShapes.hit().noFx().noStatus());
                    }
                });
                SkillServer.schedule(40, () -> {
                    Fx.at(c.w, Fx.v(5, 3), c.el, aim.x, aim.y + 0.5, aim.z, R * 0.6);
                    SkillShapes.area(c, aim.x, aim.y, aim.z, R * 0.7, per, SkillShapes.hit().push(1.0).lift(0.4).from(aim));
                    Fx.shake(c.w, aim.x, aim.y, aim.z, 18.0, 1.6f, 10);
                    Fx.sound(c.w, aim.x, aim.y, aim.z, "minecraft:entity.endermen.teleport", 1.2f, 0.5f);
                    Fx.sound(c.w, aim.x, aim.y, aim.z, "minecraft:entity.generic.explode", 1.0f, 0.8f);
                });
                break;
            }
            case "healing": {
                Fx.on(p, 19, 12, 1.6, 0.0, 120);
                double r = st[1] * (double)c.size;
                SkillMoves.snd(c, "minecraft:entity.player.levelup", 0.8f, 1.2f);
                SkillServer.repeat(0, 20, 6, i -> {
                    for (EntityPlayer o : SkillMoves.allies(c, r)) {
                        o.heal(2.0f);
                        SkillMoves.effect(o, MobEffects.REGENERATION, 40, 0);
                        Fx.on(o, 18, 12, 1.2, 0.0, 10);
                    }
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                        SkillMoves.fx(c, 6, 12, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 4.0, 0.8, 8);
                        SkillShapes.damage(c, t, per, SkillShapes.hit().noFx());
                    }
                    SkillMoves.fx(c, 12, 12, p.posX, p.posY + 0.05, p.posZ, 0.0, 0.0, 0.0, r, 0.0, 20);
                    SkillMoves.snd(c, "minecraft:block.note.chime", 0.8f, 1.2f + (float)i * 0.1f);
                });
                break;
            }
        }
    }
}

