/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillMoves;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SkillStatus;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.SpellConstructs;
import com.imba.undyingarcana.SpellSounds;
import com.imba.undyingarcana.SpellTerrain;
import com.imba.undyingarcana.SpellVM;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

public final class SpellForge {
    private static final int PIERCE = 0;
    private static final int HOMING = 1;
    private static final int SPLIT = 2;
    private static final int BOUNCE = 3;
    private static final int ECHO = 4;
    private static final int LINGER = 5;
    private static final int LIFESTEAL = 6;
    private static final int PULL = 7;
    private static final int KNOCKBACK = 8;
    private static final int DELAY = 9;
    private static final int CLUSTER = 10;

    private SpellForge() {
    }

    public static void castShape(SkillCtx c, Magic.Spell sp, String el2, Vec3d origin, Vec3d aimAt, SpellVM.Hooks hooks) {
        Magic.Spell one = sp.copy();
        one.trig = -1;
        S s = new S();
        s.c = c;
        s.sp = one;
        s.el2 = el2 == null ? "" : el2;
        s.depth = 0;
        s.origin = origin;
        s.aimAt = aimAt;
        s.hooks = hooks;
        SpellForge.run(s);
        if (s.has(4)) {
            S e = SpellForge.copy(s);
            e.scale = 0.5f;
            e.echo = true;
            SkillServer.schedule(20, () -> {
                if (!c.p.isDead) {
                    SpellForge.run(e);
                }
            });
        }
    }

    public static void cast(SkillCtx c, Magic.Spell sp, String el2, int depth, Vec3d origin, Vec3d aimAt) {
        S s = new S();
        s.c = c;
        s.sp = sp;
        s.el2 = el2 == null ? "" : el2;
        s.depth = depth;
        s.origin = origin;
        s.aimAt = aimAt;
        SpellForge.run(s);
        if (s.has(4) && depth == 0) {
            S e = SpellForge.copy(s);
            e.scale = 0.5f;
            e.echo = true;
            SkillServer.schedule(20, () -> {
                if (!c.p.isDead) {
                    SpellForge.run(e);
                }
            });
        }
    }

    private static S copy(S s) {
        S o = new S();
        o.c = s.c;
        o.sp = s.sp;
        o.el2 = s.el2;
        o.depth = 1;
        o.origin = s.origin;
        o.aimAt = s.aimAt;
        o.fired = s.fired;
        o.hooks = s.hooks;
        return o;
    }

    private static Vec3d eye(S s) {
        return s.origin != null ? s.origin : new Vec3d(s.c.p.posX, s.c.eyeY() - 0.2, s.c.p.posZ);
    }

    private static Vec3d feet(S s) {
        return s.origin != null ? s.origin : new Vec3d(s.c.p.posX, s.c.p.posY, s.c.p.posZ);
    }

    private static Vec3d look(S s) {
        Vec3d d;
        if (s.origin != null && s.aimAt != null && (d = s.aimAt.subtract(s.origin)).lengthSquared() > 1.0E-4) {
            return d.normalize();
        }
        return s.c.p.getLookVec();
    }

    private static Vec3d aim(S s, double range) {
        return s.origin != null ? (s.aimAt != null ? s.aimAt : s.origin) : SkillShapes.aim(s.c.p, range);
    }

    private static Vec3d ground(S s, double range) {
        Vec3d a = SpellForge.aim(s, range);
        return new Vec3d(a.x, SkillShapes.ground(s.c.w, a.x, a.y + 0.5, a.z), a.z);
    }

    private static float dmg(S s, boolean perHit) {
        return s.c.dmg(s.sp.damage(), perHit) * s.scale;
    }

    private static boolean hitOne(S s, EntityLivingBase t, float dmg, Vec3d from, double push) {
        SkillShapes.Hit h = SkillShapes.hit();
        h.push = s.has(8) ? 1.2 : push;
        h.from = from;
        dmg *= ElementPerks.preHit(s.c, t);
        if (!SkillShapes.damage(s.c, t, dmg, h)) {
            return false;
        }
        ElementPerks.onHit(s.c, t, dmg);
        if (!s.el2.isEmpty()) {
            String old = s.c.status;
            s.c.status = s.el2;
            SkillStatus.addStatus(s.c, t, dmg);
            s.c.status = old;
        }
        if (s.has(6)) {
            s.c.p.heal(dmg * 0.15f);
        }
        SpellArts.onHit(s.c, t, dmg);
        SpellArts.fusionHit(s.c, t, dmg);
        if (s.has(7) && from != null) {
            SkillShapes.pull(t, from.x, from.z, 0.6);
        }
        SpellForge.trigger(s, new Vec3d(t.posX, t.posY + (double)t.height * 0.5, t.posZ));
        if (s.hooks != null) {
            s.hooks.onHit(t, new Vec3d(t.posX, t.posY + (double)t.height * 0.5, t.posZ));
        }
        return true;
    }

    private static int area(S s, Vec3d at, double r, float dmg, double push) {
        int n = 0;
        for (EntityLivingBase t : SkillShapes.around(s.c.w, at.x, at.y, at.z, r)) {
            if (!SpellForge.hitOne(s, t, dmg, at, push)) continue;
            ++n;
        }
        return n;
    }

    private static void impact(S s, Vec3d at, double r, float dmg, double push) {
        Runnable go = () -> {
            float d = s.has(9) ? dmg * 1.3f : dmg;
            Fx.at(s.c.w, 24, s.c.el, at.x, at.y, at.z, r);
            SpellForge.area(s, at, r, d, push);
            ElementPerks.onImpact(s.c, at, r, d);
            SpellTerrain.blast(s.c, at, r);
            ElementalWorld.impact(s.c, at, r, d, r >= 3.0 || s.sp.shape == 14);
            SpellArts.onImpact(s.c, at, r);
            SpellArts.fusionImpact(s.c, at, r);
            int primaryEl = -1;
            for (int ei = 0; ei < Magic.ELEMENT_FX.length; ++ei) {
                if (!Fx.is(s.c.el, Magic.ELEMENT_FX[ei])) continue;
                primaryEl = ei;
                break;
            }
            SpellSounds.impact(s.c.w, at.x, at.y, at.z, primaryEl, r);
            if (primaryEl >= 0) {
                SpellConstructs.checkResonance(s.c.p, at, primaryEl);
            }
            if (s.hooks != null) {
                s.hooks.onEnd(at);
            }
            if (s.has(5)) {
                int lingerTicks = s.sp.shape == 14 ? 100 : 80;
                int pulses = lingerTicks / 10;
                Fx.send(s.c.w, 13, s.c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r * 0.85, 0.0, lingerTicks, -1);
                int finalEl = primaryEl >= 0 ? primaryEl : ElementalWorld.resolveElement(s.c);
                SkillServer.repeat(10, 10, pulses, k -> {
                    SpellForge.area(s, at, r, d * 0.2f, 0.0);
                    if (finalEl >= 0 && k % 2 == 0) {
                        ElementalWorld.pulseWorld(s.c, at, r * 0.8, finalEl);
                    }
                });
            } else if (s.sp.shape == 14 || r >= 2.5) {
                int dur = s.sp.shape == 14 ? 60 : 36;
                float ratio = s.sp.shape == 14 ? 0.55f : 0.35f;
                Fx.send(s.c.w, 13, s.c.el, at.x, at.y + 0.06, at.z, 0.0, 0.0, 0.0, r * 0.8, 0.0, dur + 8, -1);
                ElementalWorld.sustainExplosion(s.c, at, r * 0.9, d * ratio, 10, dur, 12, true);
            }
            if (s.has(10)) {
                for (int k2 = 0; k2 < 4; ++k2) {
                    double a = (double)k2 * Math.PI / 2.0 + 0.4;
                    Vec3d p = at.addVector(Math.cos(a) * r * 0.9, 0.0, Math.sin(a) * r * 0.9);
                    SkillServer.schedule(4 + k2 * 2, () -> {
                        Fx.at(s.c.w, 10, s.c.el, p.x, p.y, p.z, r * 0.5);
                        SpellForge.area(s, p, r * 0.5, d * 0.35f, 0.2);
                        ElementalWorld.impact(s.c, p, r * 0.5, d * 0.35f, false);
                    });
                }
            }
        };
        if (s.has(9)) {
            Fx.send(s.c.w, 12, s.c.el, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, r, 0.0, 20, -1);
            SkillServer.schedule(20, go);
        } else {
            go.run();
        }
    }

    private static void trigger(S s, Vec3d at) {
        if (s.sp.trig < 0 || s.depth > 0 || s.fired[0]) {
            return;
        }
        s.fired[0] = true;
        EntityPlayerMP p = s.c.p;
        Magic.Spell t = Magic.spell(p, s.sp.trig);
        if (!t.valid() || s.sp.trig >= Magic.spellSlots(p)) {
            return;
        }
        SkillCtx c2 = Magic.prepare(p, s.sp.trig, t);
        if (c2 == null) {
            return;
        }
        Vec3d aimAt = at;
        double best = 144.0;
        for (EntityLivingBase o : SkillShapes.around(p.world, at.x, at.y, at.z, 12.0)) {
            double d = o.getDistanceSq(at.x, at.y, at.z);
            if (!(d > 1.5) || !(d < best)) continue;
            best = d;
            aimAt = new Vec3d(o.posX, o.posY + (double)o.height * 0.5, o.posZ);
        }
        int e2 = t.which2 >= 0 ? Magic.element(p, t.which2) : -1;
        Vec3d to = aimAt;
        SkillServer.schedule(2, () -> SpellForge.cast(c2, t, e2 >= 0 ? Magic.ELEMENT[e2] : "", 1, at, to));
    }

    private static EntitySkillBolt bolt(S s, Vec3d from, Vec3d dir, float size, double speed, float dmg, boolean child) {
        Vec3d d = dir.normalize();
        EntitySkillBolt b = new EntitySkillBolt(s.c, "spell", 0, size, from.x + d.x * 0.6, from.y + d.y * 0.6, from.z + d.z * 0.6, d.scale(speed *= SpellArts.speed(s.c) * (s.c.fusion == 5 ? 1.5 : 1.0)));
        b.damage = dmg;
        b.maxLife = (int)(34.0 / Math.max(0.4, speed)) + 6;
        b.radius = 1.4 * (double)s.c.size * (child ? 0.6 : 1.0);
        if (s.has(0)) {
            b.pierce += 3;
        }
        if (s.c.fusion == 5) {
            b.pierce += 2;
        }
        if (s.has(1)) {
            b.homing = 0.35;
        }
        int[] bounces = new int[]{(s.has(3) ? 2 : 0) + (child ? 0 : ElementPerks.extraBounces(s.c))};
        b.onHit = (bb, t) -> {
            SpellForge.hitOne(s, t, bb.damage, new Vec3d(bb.posX, bb.posY, bb.posZ), 0.2);
            if (bounces[0] > 0) {
                EntityLivingBase next = null;
                double nd = 64.0;
                for (EntityLivingBase o : SkillShapes.around(bb.world, t.posX, t.posY, t.posZ, 8.0)) {
                    double q = o.getDistanceSq((Entity)t);
                    if (o == t || bb.hit.contains(o.getEntityId()) || !(q < nd)) continue;
                    nd = q;
                    next = o;
                }
                if (next != null) {
                    bounces[0] = bounces[0] - 1;
                    ++bb.pierce;
                    Vec3d v = new Vec3d(next.posX - bb.posX, next.posY + (double)next.height * 0.5 - bb.posY, next.posZ - bb.posZ).normalize().scale(Math.sqrt(bb.motionX * bb.motionX + bb.motionY * bb.motionY + bb.motionZ * bb.motionZ));
                    bb.motionX = v.x;
                    bb.motionY = v.y;
                    bb.motionZ = v.z;
                    bb.target = next;
                    bb.velocityChanged = true;
                }
            }
        };
        b.onEnd = (bb, at) -> {
            SpellForge.impact(s, at, bb.radius, bb.damage * 0.4f, 0.2);
            if (s.has(2) && !child) {
                Vec3d m = new Vec3d(bb.motionX, 0.0, bb.motionZ);
                if (m.lengthSquared() < 1.0E-4) {
                    m = new Vec3d(1.0, 0.0, 0.0);
                }
                for (int k = -1; k <= 1; ++k) {
                    Vec3d dd = m.normalize().rotateYaw((float)(Math.PI + (double)k * 0.6)).addVector(0.0, 0.15, 0.0);
                    SpellForge.bolt(s, at.subtract(m.normalize().scale(0.5)), dd, size * 0.6f, 0.9, bb.damage * 0.4f, true);
                }
            }
        };
        if (!child) {
            ElementPerks.onBolt(s.c, b);
        }
        s.c.w.spawnEntity(b);
        return b;
    }

    private static void run(S s) {
        SkillCtx c = s.c;
        EntityPlayerMP p = c.p;
        switch (s.sp.shape) {
            case 0: {
                SpellForge.bolt(s, SpellForge.eye(s), SpellForge.look(s), 0.35f * c.size, 1.0 * (double)c.speed, SpellForge.dmg(s, false), false);
                break;
            }
            case 1: {
                Vec3d at2 = SpellForge.aim(s, 8.0);
                Vec3d from = SpellForge.eye(s).add(SpellForge.look(s).scale(0.8)).addVector(0.0, -0.2, 0.0);
                int travel = s.origin != null ? 0 : (int)Math.max(3.0, Math.min(8.0, at2.distanceTo(from) / 1.1));
                float bd = SpellForge.dmg(s, false);
                if (travel > 0) {
                    Fx.send(c.w, 36, c.el, from.x, from.y, from.z, at2.x, at2.y, at2.z, 0.35 * Math.sqrt(c.size), 0.0, travel, -1);
                }
                Runnable burst = () -> {
                    SpellForge.impact(s, at2, 2.5 * (double)c.size, bd, 0.6);
                    Fx.shake(c.w, at2.x, at2.y, at2.z, 10.0, 0.3f, 5);
                };
                if (travel > 0) {
                    SkillServer.schedule(travel, burst);
                    break;
                }
                burst.run();
                break;
            }
            case 2: {
                double len = 14.0f + 6.0f * c.size;
                double width = 0.7 * (double)c.size;
                float d = SpellForge.dmg(s, true);
                int charge = 3;
                int pulses = 4;
                int gap = 3;
                int fade = 4;
                int full = 15;
                SkillServer.repeat(0, 2, 10, i -> {
                    if (p.isDead) {
                        return;
                    }
                    int tk = i * 2;
                    double w = tk < 3 ? 0.08 + 0.27 * (double)tk / 3.0 : (tk >= 15 ? 0.35 * Math.max(0.12, 1.0 - (double)(tk - 15) / 4.0) : 0.35 * (1.0 + 0.15 * Math.sin((double)tk * 1.3)));
                    Vec3d from = SpellForge.eye(s);
                    Vec3d dir = SpellForge.look(s);
                    Vec3d end = from.add(dir.scale(len));
                    Fx.send(c.w, 4, c.el, from.x, from.y, from.z, end.x, end.y, end.z, w * (double)c.size, 0.0, 3, -1);
                });
                SkillServer.repeat(3, 3, 4, i -> {
                    if (p.isDead) {
                        return;
                    }
                    Vec3d from = SpellForge.eye(s);
                    Vec3d dir = SpellForge.look(s);
                    if (i == 0 || i == 2) {
                        ElementalWorld.beamHit(c, from, dir, len);
                    }
                    for (EntityLivingBase t : SkillShapes.lineTargets(c.w, from, dir, len, width)) {
                        SpellForge.hitOne(s, t, d, from, 0.1);
                    }
                });
                break;
            }
            case 3: {
                Vec3d at3 = SpellForge.feet(s);
                double r = 4.0 * (double)c.size;
                double push = 1.0 * (double)c.speed;
                float nd = SpellForge.dmg(s, false);
                int wave = 10;
                Fx.at(c.w, 3, c.el, at3.x, at3.y + 0.5, at3.z, r);
                Fx.send(c.w, 2, c.el, at3.x, at3.y + 0.1, at3.z, 0.0, 0.0, 0.0, r, 0.0, 8, -1);
                if (s.has(9) || s.has(5) || s.has(10)) {
                    SpellForge.impactNoFx(s, at3, r, nd, push);
                    break;
                }
                ElementalWorld.impact(c, at3, r * 0.85, nd, r >= 4.0);
                HashSet reached = new HashSet();
                SkillServer.repeat(1, 1, 10, k -> {
                    double u = (double)(k + 1) / 10.0;
                    double rr = r * (1.0 - (1.0 - u) * (1.0 - u));
                    for (EntityLivingBase t : SkillShapes.around(c.w, at3.x, at3.y, at3.z, rr)) {
                        if (!reached.add(t.getEntityId())) continue;
                        SpellForge.hitOne(s, t, nd, at3, push);
                    }
                    if (k == 9 && s.hooks != null) {
                        s.hooks.onEnd(at3);
                    }
                });
                break;
            }
            case 13: {
                Vec3d at4 = s.origin != null ? s.origin : new Vec3d(p.posX, p.posY + 1.0, p.posZ);
                int n = Math.max(4, Math.min(16, Math.round(6.0f * c.size)));
                float d = SpellForge.dmg(s, true);
                List<EntityLivingBase> inside = c.w.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(at4.x - 0.8, at4.y - 0.8, at4.z - 0.8, at4.x + 0.8, at4.y + 0.8, at4.z + 0.8));
                Fx.at(c.w, 10, c.el, at4.x, at4.y, at4.z, 0.8);
                double off = p.getRNG().nextDouble() * Math.PI * 2.0;
                for (int k2 = 0; k2 < n; ++k2) {
                    double a = off + (double)k2 * Math.PI * 2.0 / (double)n;
                    Vec3d dir = new Vec3d(Math.cos(a), 0.12, Math.sin(a));
                    EntitySkillBolt b = SpellForge.bolt(s, at4, dir, 0.18f * (float)Math.sqrt(c.size), 1.0 * (double)c.speed, d, false);
                    b.maxLife = (int)(11.0 / Math.max(0.4, (double)c.speed)) + 3;
                    b.skip(p);
                    for (EntityLivingBase e : inside) {
                        b.skip(e);
                    }
                }
                break;
            }
            case 14: {
                Vec3d at5 = SpellForge.ground(s, 18.0);
                double r = 3.2 * (double)c.size;
                float d = SpellForge.dmg(s, false);
                Fx.send(c.w, 12, c.el, at5.x, at5.y + 0.08, at5.z, 0.0, 0.0, 0.0, r, 0.0, 30, -1);
                Fx.send(c.w, 2, c.el, at5.x, at5.y + 0.12, at5.z, 0.0, 0.0, 0.0, r, 0.0, 30, -1);
                Fx.send(c.w, 11, c.el, at5.x, at5.y, at5.z, 0.0, 0.0, 0.0, r * 0.65, 0.0, 30, -1);
                Fx.sound(c.w, at5.x, at5.y, at5.z, "minecraft:entity.ghast.shoot", 0.9f, 0.55f);
                SkillServer.schedule(30, () -> {
                    if (p.isDead) {
                        return;
                    }
                    Fx.at(c.w, 32, c.el, at5.x, at5.y + 0.08, at5.z, r);
                    Fx.shake(c.w, at5.x, at5.y, at5.z, 18.0, 0.85f, 7);
                    Fx.sound(c.w, at5.x, at5.y, at5.z, "minecraft:entity.generic.explode", 1.1f, 0.75f);
                    SpellForge.impact(s, at5, r, d, 0.9);
                });
                break;
            }
            case 15: {
                Vec3d start = SpellForge.eye(s);
                Vec3d dir = SpellForge.look(s);
                float d = SpellForge.dmg(s, true);
                double maxDist = 10.0 + 4.0 * (double)c.size;
                EntitySkillBolt b = new EntitySkillBolt(c, "spell", 0, 0.45f * c.size, start.x + dir.x * 0.6, start.y + dir.y * 0.6, start.z + dir.z * 0.6, dir.scale(1.1 * (double)c.speed));
                b.damage = d;
                b.pierce = 12;
                b.ghost = true;
                b.maxLife = 34;
                b.radius = 1.6 * (double)c.size;
                boolean[] returning = new boolean[]{false};
                b.onTick = bb -> {
                    if (bb.ticksExisted % 2 == 0) {
                        Fx.send(c.w, 21, c.el, bb.posX, bb.posY, bb.posZ, 0.0, 0.0, 0.0, 1.0 * (double)c.size, 0.0, 3, -1);
                    }
                    if (!returning[0] && (bb.ticksExisted >= 13 || bb.getDistanceSq(start.x, start.y, start.z) >= maxDist * maxDist)) {
                        returning[0] = true;
                        bb.hit.clear();
                    }
                    if (returning[0] && !p.isDead) {
                        Vec3d back = new Vec3d(p.posX - bb.posX, p.posY + 1.0 - bb.posY, p.posZ - bb.posZ);
                        double len = back.lengthVector();
                        if (len < 1.3) {
                            if (s.hooks != null) {
                                s.hooks.onEnd(new Vec3d(bb.posX, bb.posY, bb.posZ));
                            }
                            bb.setDead();
                            return;
                        }
                        Vec3d vel = back.scale(1.25 * (double)c.speed / len);
                        bb.motionX = vel.x;
                        bb.motionY = vel.y;
                        bb.motionZ = vel.z;
                    }
                };
                b.onHit = (bb, t) -> SpellForge.hitOne(s, t, bb.damage, new Vec3d(bb.posX, bb.posY, bb.posZ), 0.15);
                b.onEnd = (bb, at) -> {
                    if (s.hooks != null) {
                        s.hooks.onEnd((Vec3d)at);
                    }
                };
                c.w.spawnEntity(b);
                Fx.sound(p, "minecraft:entity.player.attack.sweep", 0.9f, 1.35f);
                break;
            }
            case 16: {
                Vec3d from = SpellForge.eye(s);
                Vec3d dir = SpellForge.look(s);
                double len = 14.0 + 4.0 * (double)c.size;
                EntityLivingBase hitEnt = null;
                double bestD = len * len;
                for (EntityLivingBase cand : SkillShapes.lineTargets(c.w, from, dir, len, 1.2)) {
                    double d2 = cand.getDistanceSq(from.x, from.y, from.z);
                    if (!(d2 < bestD)) continue;
                    bestD = d2;
                    hitEnt = cand;
                }
                Vec3d end = hitEnt != null ? new Vec3d(hitEnt.posX, hitEnt.posY + (double)hitEnt.height * 0.5, hitEnt.posZ) : SpellForge.aim(s, len);
                Fx.send(c.w, 4, c.el, from.x, from.y, from.z, end.x, end.y, end.z, 0.3, 0.0, 7, -1);
                Fx.sound(p, "minecraft:entity.arrow.shoot", 0.9f, 0.7f);
                if (hitEnt != null) {
                    SpellForge.hitOne(s, hitEnt, SpellForge.dmg(s, false), from, 0.0);
                    if (hitEnt instanceof EntityLSBoss) {
                        Vec3d pull = end.subtract(from).normalize().scale(1.25);
                        SkillShapes.launch(p, pull.x, Math.max(0.25, pull.y + 0.2), pull.z);
                    } else {
                        Vec3d yank = from.subtract(end).normalize().scale(1.15);
                        hitEnt.motionX = yank.x;
                        hitEnt.motionY = Math.max(0.32, yank.y + 0.25);
                        hitEnt.motionZ = yank.z;
                        hitEnt.velocityChanged = true;
                    }
                } else {
                    Vec3d zip = end.subtract(from);
                    double dist = zip.lengthVector();
                    if (dist > 1.0) {
                        double spd = Math.min(1.65, 0.75 + dist * 0.08);
                        SkillShapes.launch(p, zip.x / dist * spd, Math.max(0.35, zip.y / dist * spd + 0.25), zip.z / dist * spd);
                        p.fallDistance = 0.0f;
                    }
                }
                if (s.hooks == null) break;
                s.hooks.onEnd(end);
                break;
            }
            case 4: {
                float d = SpellForge.dmg(s, true);
                Vec3d l = SpellForge.look(s);
                for (int i2 = -2; i2 <= 2; ++i2) {
                    SpellForge.bolt(s, SpellForge.eye(s), l.rotateYaw((float)Math.toRadians(9 * i2)), 0.25f * c.size, 1.0 * (double)c.speed, d, false);
                }
                break;
            }
            case 5: {
                Vec3d at6 = SpellForge.ground(s, 8.0).addVector(0.0, 0.1, 0.0);
                Vec3d l = SpellForge.look(s);
                Vec3d f = new Vec3d(l.x, 0.0, l.z).lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(l.x, 0.0, l.z).normalize();
                Vec3d side = new Vec3d(-f.z, 0.0, f.x);
                double half = 3.0f * c.size;
                float d = SpellForge.dmg(s, true);
                Fx.send(c.w, 35, c.el, at6.x, at6.y, at6.z, f.x, 0.0, f.z, half * 2.0, 0.0, 60, -1);
                Vec3d me = SpellForge.feet(s);
                int wallEl = ElementalWorld.resolveElement(c);
                SkillServer.repeat(0, 5, 12, k -> {
                    Vec3d a = at6.subtract(side.scale(half)).addVector(0.0, 1.0, 0.0);
                    if (wallEl >= 0 && (k == 0 || k == 6)) {
                        ElementalWorld.pulseWorld(c, at6, half * 0.85, wallEl);
                    }
                    for (EntityLivingBase t : SkillShapes.lineTargets(c.w, a, side, half * 2.0, 1.2)) {
                        SpellForge.hitOne(s, t, d, me, 0.8);
                    }
                });
                break;
            }
            case 6: {
                for (int k3 = 0; k3 < 3; ++k3) {
                    EntitySkillBolt b = SpellForge.bolt(s, SpellForge.eye(s), SpellForge.look(s), 0.3f * c.size, 0.3, SpellForge.dmg(s, true), false);
                    SpellForge.orbit(b, 2.2 * (double)c.size, (double)k3 * Math.PI * 2.0 / 3.0, 80);
                }
                break;
            }
            case 7: {
                Vec3d at7 = SpellForge.ground(s, 14.0);
                float d = SpellForge.dmg(s, false);
                double r = 2.5 * (double)c.size;
                Fx.send(c.w, 12, c.el, at7.x, at7.y + 0.05, at7.z, 0.0, 0.0, 0.0, r, 0.0, 200, -1);
                boolean[] done = new boolean[]{false};
                SkillServer.repeat(10, 5, 40, k -> {
                    if (!done[0] && !SkillShapes.around(c.w, at7.x, at7.y, at7.z, 1.6).isEmpty()) {
                        done[0] = true;
                        SpellForge.impact(s, at7.addVector(0.0, 0.5, 0.0), r, d, 0.4);
                    }
                });
                break;
            }
            case 8: {
                Vec3d at8 = SpellForge.ground(s, 20.0);
                float d = SpellForge.dmg(s, true);
                double r = 3.0f * c.size;
                Fx.send(c.w, 12, c.el, at8.x, at8.y + 0.05, at8.z, 0.0, 0.0, 0.0, r, 0.0, 40, -1);
                SkillServer.repeat(4, 3, 12, k -> {
                    double a = SkillMoves.RNG.nextDouble() * Math.PI * 2.0;
                    double rr = Math.sqrt(SkillMoves.RNG.nextDouble()) * r;
                    Vec3d top = at8.addVector(Math.cos(a) * rr, 12.0, Math.sin(a) * rr);
                    SpellForge.bolt(s, top, new Vec3d(0.0, -1.0, 0.0), 0.3f * c.size, 0.9 * (double)c.speed, d, false);
                });
                break;
            }
            case 9: {
                float d = SpellForge.dmg(s, false);
                Vec3d from = SpellForge.eye(s);
                EntityLivingBase first = null;
                if (s.origin == null) {
                    List<EntityLivingBase> l = SkillMoves.aimTargets(c, 16.0, 0.6);
                    first = l.isEmpty() ? null : l.get(0);
                } else {
                    double best = 256.0;
                    for (EntityLivingBase o : SkillShapes.around(c.w, from.x, from.y, from.z, 12.0)) {
                        double q = o.getDistanceSq(from.x, from.y, from.z);
                        if (!(q > 1.5) || !(q < best)) continue;
                        best = q;
                        first = o;
                    }
                }
                if (first == null) {
                    Vec3d end = from.add(SpellForge.look(s).scale(10.0));
                    Fx.send(c.w, 15, c.el, from.x, from.y, from.z, end.x, end.y, end.z, 0.7, 0.0, 4, -1);
                    break;
                }
                SpellForge.chainHop(s, from, first, d, 4 + s.sp.sz / 4, new HashSet<Integer>());
                break;
            }
            case 10: {
                if (s.origin == null) {
                    Vec3d from = SpellForge.feet(s);
                    SkillShapes.blink(p, c.lx, c.lz, 8.0f * c.size);
                    Fx.send(c.w, 9, c.el, from.x, from.y, from.z, p.posX, p.posY, p.posZ, 0.0, 0.0, 4, -1);
                }
                S fs = s;
                SkillServer.schedule(1, () -> SpellForge.impact(fs, SpellForge.feet(fs), 2.5 * (double)c.size, SpellForge.dmg(fs, false), 0.6));
                break;
            }
            case 11: {
                int amp = Math.min(3, 1 + s.sp.pw / 4);
                Vec3d at9 = SpellForge.feet(s);
                Fx.send(c.w, 34, c.el, at9.x, at9.y, at9.z, 0.0, 0.0, 0.0, 2.5 * (double)c.size, 0.0, 16, -1);
                AxisAlignedBB shieldBox = new AxisAlignedBB(at9.x - (double)(4.0f * c.size), at9.y - 1.0, at9.z - (double)(4.0f * c.size), at9.x + (double)(4.0f * c.size), at9.y + 4.0, at9.z + (double)(4.0f * c.size));
                for (EntityPlayer o : c.w.getEntitiesWithinAABB(EntityPlayer.class, shieldBox)) {
                    o.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 160, amp, false, true));
                    Fx.on(o, 18, c.el, 1.2, 0.0, 8);
                }
                break;
            }
            case 12: {
                float d = SpellForge.dmg(s, true);
                EntitySkillBolt spirit = new EntitySkillBolt(c, "spell", 2, 0.4f * c.size, p.posX, p.posY + 2.0, p.posZ, new Vec3d(0.0, 0.0, 0.0));
                spirit.maxLife = 160 + 10 * s.sp.sz;
                spirit.ghost = true;
                spirit.pierce = 999;
                spirit.onHit = (bb, t) -> {};
                spirit.onEnd = (bb, at) -> Fx.at(bb.world, 23, c.el, at.x, at.y, at.z, 1.0);
                double phase = c.w.rand.nextDouble() * Math.PI * 2.0;
                spirit.onTick = bb -> {
                    if (p.isDead || p.world != bb.world) {
                        bb.finish();
                        return;
                    }
                    double a = phase + (double)bb.ticksExisted * 0.08;
                    Vec3d want = new Vec3d(p.posX + Math.cos(a) * 1.6, p.posY + 2.2, p.posZ + Math.sin(a) * 1.6);
                    bb.motionX = (want.x - bb.posX) * 0.5;
                    bb.motionY = (want.y - bb.posY) * 0.5;
                    bb.motionZ = (want.z - bb.posZ) * 0.5;
                    bb.velocityChanged = true;
                    if (bb.ticksExisted % 15 == 0) {
                        EntityLivingBase best = null;
                        double bd = 144.0;
                        for (EntityLivingBase o : SkillShapes.around(bb.world, bb.posX, bb.posY, bb.posZ, 12.0)) {
                            double q = o.getDistanceSq((Entity)bb);
                            if (!(q < bd) || !o.canEntityBeSeen((Entity)bb)) continue;
                            bd = q;
                            best = o;
                        }
                        if (best != null) {
                            Vec3d from = new Vec3d(bb.posX, bb.posY, bb.posZ);
                            Vec3d to = new Vec3d(best.posX, best.posY + (double)best.height * 0.5, best.posZ);
                            EntitySkillBolt shot = SpellForge.bolt(s, from, to.subtract(from), 0.2f * c.size, 1.2, d, false);
                            shot.target = best;
                            shot.homing = 0.3;
                        }
                    }
                };
                c.w.spawnEntity(spirit);
                break;
            }
        }
    }

    private static void impactNoFx(S s, Vec3d at, double r, float dmg, double push) {
        if (s.has(9) || s.has(5) || s.has(10)) {
            SpellForge.impact(s, at, r, dmg, push);
        } else {
            SpellForge.area(s, at, r, dmg, push);
            if (s.hooks != null) {
                s.hooks.onEnd(at);
            }
        }
    }

    private static void chainHop(S s, Vec3d at, EntityLivingBase cur, float dd, int left, Set<Integer> done) {
        if (cur == null || left <= 0 || s.c.p.isDead || cur.world != s.c.w) {
            return;
        }
        done.add(cur.getEntityId());
        Vec3d to = new Vec3d(cur.posX, cur.posY + (double)cur.height * 0.6, cur.posZ);
        Fx.send(s.c.w, 15, s.c.el, at.x, at.y, at.z, to.x, to.y, to.z, 0.7, 0.0, 5, -1);
        Fx.sound(s.c.w, to.x, to.y, to.z, "minecraft:entity.lightning.impact", 0.35f, 1.5f + 0.08f * (float)done.size());
        SpellForge.hitOne(s, cur, dd, at, 0.1);
        EntityLivingBase next = null;
        double nd = 49.0;
        for (EntityLivingBase o : SkillShapes.around(s.c.w, cur.posX, cur.posY, cur.posZ, 7.0)) {
            double q = o.getDistanceSq(cur);
            if (done.contains(o.getEntityId()) || !(q < nd)) continue;
            nd = q;
            next = o;
        }
        EntityLivingBase hop = next;
        if (hop != null && left > 1) {
            SkillServer.schedule(2, () -> SpellForge.chainHop(s, to, hop, dd * 0.8f, left - 1, done));
        }
    }

    private static void orbit(EntitySkillBolt b, double r, double phase, int life) {
        b.ghost = true;
        b.maxLife = life;
        b.pierce = 999;
        b.homing = 0.0;
        b.onTick = bb -> {
            EntityPlayerMP p = bb.ctx.p;
            double a = phase + (double)bb.ticksExisted * 0.22;
            bb.motionX = p.posX + Math.cos(a) * r - bb.posX;
            bb.motionY = p.posY + 1.0 - bb.posY;
            bb.motionZ = p.posZ + Math.sin(a) * r - bb.posZ;
            bb.velocityChanged = true;
            if (bb.ticksExisted % 10 == 0) {
                bb.clearHits();
            }
        };
        b.onEnd = (bb, at) -> {};
    }

    private static final class S {
        SkillCtx c;
        Magic.Spell sp;
        String el2 = "";
        int depth;
        Vec3d origin;
        Vec3d aimAt;
        float scale = 1.0f;
        boolean echo;
        boolean[] fired = new boolean[]{false};
        SpellVM.Hooks hooks;

        private S() {
        }

        boolean has(int r) {
            return this.sp.has(r);
        }
    }
}

