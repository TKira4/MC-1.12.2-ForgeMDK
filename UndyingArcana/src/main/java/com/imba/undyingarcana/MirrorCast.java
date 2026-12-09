package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * The Mirror Lich's version of a player's spell. It does not run the spell VM (that pipeline only knows player
 * casters and never targets players); it reads the spell's main shape, elements, power, size and rings and answers
 * with a telegraphed boss attack of the same kind that only hurts players.
 */
final class MirrorCast {
    static final int BOLT = 0, BLAST = 1, BEAM = 2, NOVA = 3, BARRAGE = 4, WALL = 5, ORBIT = 6, TRAP = 7, RAIN = 8,
            CHAIN = 9, BLINK = 10, SHIELD = 11, SUMMON = 12, SHARDS = 13, METEOR = 14, BOOMERANG = 15, GRAPPLE = 16;

    private MirrorCast() {
    }

    /** What the lich copied: the main shape of a spell graph. */
    static final class Spell {
        String name = "Spell";
        String owner = "";
        int slot = -1;
        int shape;
        int el;
        int el2 = -1;
        int pw = 20;
        int sz = 20;
        int rings;

        Spell() {
        }

        Spell(String name, int shape, int el, int el2, int pw, int sz, int rings) {
            this.name = name;
            this.shape = shape;
            this.el = el;
            this.el2 = el2;
            this.pw = pw;
            this.sz = sz;
            this.rings = rings;
        }

        static Spell of(SpellGraph g, String owner, int slot) {
            SpellGraph.Node m = g == null ? null : g.mainShape();
            if (m == null) {
                return null;
            }
            Magic.Spell s = SpellGraph.shapeSpell(m);
            Spell out = new Spell(g.name, Math.max(0, Math.min(Magic.SHAPE.length - 1, s.shape)), Math.max(0, Math.min(7, s.which)),
                    s.which2 >= 0 && s.which2 < 8 ? s.which2 : -1, Math.max(0, Math.min(70, s.pw)), Math.max(0, s.sz), Math.max(0, g.maxRings()));
            out.owner = owner;
            out.slot = slot;
            return out;
        }

        boolean ultimate() {
            return this.rings >= 10;
        }

        NBTTagCompound toNBT() {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("name", this.name);
            t.setString("owner", this.owner);
            t.setInteger("slot", this.slot);
            t.setIntArray("v", new int[]{this.shape, this.el, this.el2, this.pw, this.sz, this.rings});
            return t;
        }

        static Spell fromNBT(NBTTagCompound t) {
            int[] v = t.getIntArray("v");
            if (v.length < 6) {
                return null;
            }
            Spell s = new Spell(t.getString("name"), v[0], v[1], v[2], v[3], v[4], v[5]);
            s.owner = t.getString("owner");
            s.slot = t.getInteger("slot");
            return s;
        }

        /** "Meteor (Fire + Ice, 10 rings)" */
        String describe() {
            return Magic.SHAPE[this.shape] + " (" + Magic.ELEMENT_NAME[this.el] + (this.el2 >= 0 ? " + " + Magic.ELEMENT_NAME[this.el2] : "")
                    + (this.rings > 0 ? ", " + this.rings + " ring" + (this.rings > 1 ? "s" : "") : "") + ")";
        }
    }

    // ------------------------------------------------------------ numbers

    /** Damage multiplier on the lich's attack damage. */
    static float mult(Spell s, boolean ult) {
        float p = 0.8f + 0.015f * (float)Math.min(70, s.pw);
        if (ult) {
            return Math.min(4.0f, p * 2.0f);
        }
        return Math.min(3.0f, p * (1.0f + 0.2f * (float)Math.min(5, s.rings)));
    }

    static double radius(Spell s, boolean ult) {
        double r = Math.max(1.5, Math.min(6.0, 1.5 + (double)s.sz * 0.08));
        return ult ? Math.min(9.0, r * 1.5) : r;
    }

    /** Warning time before the hit lands. */
    static int warn(Spell s, boolean ult) {
        return ult ? 60 : 16 + 4 * Math.min(5, s.rings);
    }

    // ------------------------------------------------------------ hits

    /** Puts the element's mark on a player (vanilla effects: spell statuses need a player caster). */
    static void status(EntityPlayer p, int el, EntityMirrorLich l) {
        switch (el) {
            case 0: {
                p.setFire(4);
                break;
            }
            case 1: {
                p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                break;
            }
            case 2: {
                p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 8, 9));
                p.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 8, 2));
                break;
            }
            case 3: {
                Vec3d d = new Vec3d(p.posX - l.posX, 0.0, p.posZ - l.posZ);
                d = d.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : d.normalize();
                p.motionX += d.x * 0.9;
                p.motionZ += d.z * 0.9;
                p.motionY = Math.max(p.motionY, 0.55);
                p.velocityChanged = true;
                break;
            }
            case 4: {
                p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 0));
                p.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0));
                break;
            }
            case 5: {
                p.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 40, 0));
                p.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0));
                break;
            }
            case 6: {
                p.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 100, 0));
                l.heal(l.getMaxHealth() * 0.02f);
                break;
            }
            default: {
                p.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 0));
            }
        }
    }

    /** Hurts every player matching in (never mobs), with the spell's elements. */
    static List<EntityPlayer> hit(EntityMirrorLich l, Spell s, Predicate<EntityPlayer> in, float mult, double push, double lift, Vec3d from) {
        List<EntityPlayer> out = new ArrayList<>();
        if (!l.isEntityAlive()) {
            return out;
        }
        float dmg = l.dmg(mult);
        for (EntityPlayer p : l.playersNear(40.0)) {
            if (!in.test(p)) continue;
            boolean[] ok = new boolean[]{false};
            CombatActive.runRawHit(() -> ok[0] = p.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)l, (Entity)l), dmg));
            if (!ok[0]) continue;
            out.add(p);
            MirrorCast.status(p, s.el, l);
            if (s.el2 >= 0 && s.el2 != s.el) {
                MirrorCast.status(p, s.el2, l);
            }
            if (push > 0.0 || lift > 0.0) {
                Vec3d d = new Vec3d(p.posX - from.x, 0.0, p.posZ - from.z);
                d = d.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 0.0, 0.0) : d.normalize();
                p.motionX += d.x * push;
                p.motionZ += d.z * push;
                if (lift > 0.0) {
                    p.motionY = Math.max(p.motionY, lift);
                }
                p.velocityChanged = true;
            }
        }
        return out;
    }

    static int fx(Spell s) {
        return Magic.ELEMENT_FX[s.el];
    }

    static Vec3d hand(EntityMirrorLich l) {
        return new Vec3d(l.posX, l.posY + 2.4, l.posZ);
    }

    static Vec3d lead(EntityMirrorLich l, EntityLivingBase t, double ticks) {
        return l.ground(t.posX + t.motionX * ticks, t.posY, t.posZ + t.motionZ * ticks);
    }

    static void after(EntityMirrorLich l, int ticks, Runnable r) {
        SkillServer.schedule(Math.max(1, ticks), () -> {
            if (l.isEntityAlive()) {
                r.run();
            }
        });
    }

    /** A projectile flying to a ground point: warned circle, then a burst there. */
    static void shot(EntityMirrorLich l, Spell s, Vec3d from, Vec3d g, double r, int delay, float mult) {
        int f = MirrorCast.fx(s);
        l.fx(36, f, from, g.addVector(0.0, 0.5, 0.0), 0.45, 0.0, delay);
        l.telegraphAt(f, g, r, delay);
        MirrorCast.after(l, delay, () -> {
            Fx.at(l.world, 10, f, g.x, g.y + 0.4, g.z, r * 0.8);
            Fx.sound(l.world, g.x, g.y, g.z, "minecraft:entity.generic.explode", 0.6f, 1.5f);
            MirrorCast.hit(l, s, p -> EntityLSBoss.nearPoint(p, g, r), mult, 0.3, 0.15, g);
        });
    }

    // ------------------------------------------------------------ the cast

    /** Casts the spell at t; returns how long the attack keeps the lich busy (ticks). */
    static int cast(EntityMirrorLich l, Spell s, EntityLivingBase t, boolean ult) {
        if (s == null || t == null || !l.isEntityAlive()) {
            return 10;
        }
        int f = MirrorCast.fx(s);
        float m = MirrorCast.mult(s, ult);
        double r = MirrorCast.radius(s, ult);
        int tel = MirrorCast.warn(s, ult);
        l.face(t);
        l.fx(12, f, new Vec3d(l.posX, l.posY + 3.3, l.posZ), Vec3d.ZERO, 1.0 + 0.15 * (double)Math.min(10, s.rings), 0.0, tel);
        if (ult) {
            return MirrorCast.ultimate(l, s, t, m, r, tel);
        }
        Vec3d eye = MirrorCast.hand(l);
        switch (s.shape) {
            case BOLT: {
                Vec3d g = MirrorCast.lead(l, t, 6.0);
                MirrorCast.shot(l, s, eye, g, Math.max(1.4, r * 0.6), tel, m);
                l.snd("minecraft:entity.blaze.shoot", 1.0f, 1.2f);
                return tel + 8;
            }
            case SHARDS: {
                Vec3d g0 = MirrorCast.lead(l, t, 4.0);
                Vec3d d = new Vec3d(g0.x - l.posX, 0.0, g0.z - l.posZ);
                double dist = Math.max(3.0, d.lengthVector());
                double base = Math.atan2(d.z, d.x);
                for (int i = 0; i < 5; ++i) {
                    double a = base + Math.toRadians(-30.0 + 15.0 * (double)i);
                    Vec3d g = l.ground(l.posX + Math.cos(a) * dist, t.posY, l.posZ + Math.sin(a) * dist);
                    MirrorCast.shot(l, s, eye, g, 1.3, tel, m * 0.5f);
                }
                l.snd("minecraft:block.glass.break", 1.0f, 1.4f);
                return tel + 8;
            }
            case BARRAGE: {
                for (int i = 0; i < 5; ++i) {
                    int k = i;
                    MirrorCast.after(l, 1 + 4 * i, () -> {
                        Vec3d g = MirrorCast.lead(l, t, 3.0).addVector(l.getRNG().nextGaussian() * 0.8, 0.0, l.getRNG().nextGaussian() * 0.8);
                        MirrorCast.shot(l, s, MirrorCast.hand(l), g, 1.2, Math.max(8, tel - 4 * k), m * 0.4f);
                    });
                }
                return tel + 24;
            }
            case BOOMERANG: {
                Vec3d g = MirrorCast.lead(l, t, 5.0);
                MirrorCast.shot(l, s, eye, g, Math.max(1.3, r * 0.5), tel, m * 0.7f);
                MirrorCast.after(l, tel + 10, () -> {
                    Vec3d back = new Vec3d(l.posX - g.x, 0.0, l.posZ - g.z);
                    double len = back.lengthVector();
                    Vec3d dir = len < 0.01 ? new Vec3d(1.0, 0.0, 0.0) : back.scale(1.0 / len);
                    l.fx(36, f, g.addVector(0.0, 0.8, 0.0), MirrorCast.hand(l), 0.45, 0.0, 8);
                    MirrorCast.hit(l, s, p -> EntityLSBoss.nearLine(p, g, dir, len, 1.0), m * 0.7f, 0.4, 0.0, g);
                });
                return tel + 20;
            }
            case BEAM:
            case GRAPPLE: {
                Vec3d dir0 = new Vec3d(t.posX - l.posX, 0.0, t.posZ - l.posZ);
                Vec3d dir = dir0.lengthSquared() < 1.0E-4 ? l.facing() : dir0.normalize();
                double len = 18.0;
                double w = Math.max(0.9, r * 0.3);
                Vec3d a = new Vec3d(l.posX, l.posY, l.posZ);
                for (int i = 2; i <= 18; i += 4) {
                    l.telegraphAt(f, l.ground(a.x + dir.x * (double)i, a.y, a.z + dir.z * (double)i), w, tel);
                }
                l.snd("minecraft:block.beacon.activate", 1.0f, 1.6f);
                boolean pull = s.shape == GRAPPLE;
                MirrorCast.after(l, tel, () -> {
                    Vec3d from = MirrorCast.hand(l);
                    l.fx(15, f, from, from.add(dir.scale(len)), w, 0.0, 8);
                    l.snd("minecraft:entity.guardian.attack", 1.4f, 1.2f);
                    List<EntityPlayer> hit = MirrorCast.hit(l, s, p -> EntityLSBoss.nearLine(p, a, dir, len, w), pull ? m * 0.6f : m, 0.0, 0.0, a);
                    if (pull) {
                        for (EntityPlayer p : hit) {
                            Vec3d to = new Vec3d(l.posX - p.posX, 0.0, l.posZ - p.posZ);
                            if (to.lengthSquared() < 1.0E-4) continue;
                            to = to.normalize();
                            p.motionX = to.x * 1.3;
                            p.motionZ = to.z * 1.3;
                            p.motionY = 0.35;
                            p.velocityChanged = true;
                        }
                    }
                });
                return tel + 10;
            }
            case CHAIN: {
                List<EntityPlayer> chain = new ArrayList<>();
                EntityPlayer first = t instanceof EntityPlayer ? (EntityPlayer)t : null;
                if (first == null) {
                    return 10;
                }
                chain.add(first);
                while (chain.size() < 3) {
                    EntityPlayer last = chain.get(chain.size() - 1);
                    EntityPlayer next = null;
                    for (EntityPlayer p : l.playersNear(32.0)) {
                        if (chain.contains(p) || p.getDistance(last) > 6.0f || next != null && p.getDistance(last) >= next.getDistance(last)) continue;
                        next = p;
                    }
                    if (next == null) break;
                    chain.add(next);
                }
                for (EntityPlayer p : chain) {
                    l.telegraphAt(f, l.ground(p.posX, p.posY, p.posZ), 1.2, tel);
                }
                MirrorCast.after(l, tel, () -> {
                    Vec3d prev = MirrorCast.hand(l);
                    float k = 1.0f;
                    for (EntityPlayer p : chain) {
                        Vec3d at = new Vec3d(p.posX, p.posY + 1.0, p.posZ);
                        l.fx(15, f, prev, at, 0.6, 0.0, 6);
                        float km = m * k;
                        MirrorCast.hit(l, s, q -> q == p, km, 0.2, 0.0, prev);
                        prev = at;
                        k -= 0.2f;
                    }
                    l.snd("minecraft:entity.lightning.impact", 1.0f, 1.4f);
                });
                return tel + 8;
            }
            case BLAST:
            case METEOR: {
                Vec3d g = MirrorCast.lead(l, t, 8.0);
                double rr = s.shape == METEOR ? r * 1.2 : r;
                l.telegraphAt(f, g, rr, tel);
                if (s.shape == METEOR) {
                    l.fx(4, f, g.addVector(0.0, 18.0, 0.0), g, 1.2, 0.0, tel);
                    l.snd("minecraft:entity.blaze.ambient", 1.4f, 0.5f);
                }
                MirrorCast.after(l, tel, () -> {
                    Fx.at(l.world, 24, f, g.x, g.y + 0.3, g.z, rr);
                    Fx.shake(l.world, g.x, g.y, g.z, 14.0, s.shape == METEOR ? 1.0f : 0.6f, 8);
                    Fx.sound(l.world, g.x, g.y, g.z, "minecraft:entity.generic.explode", 1.4f, 0.8f);
                    MirrorCast.hit(l, s, p -> EntityLSBoss.nearPoint(p, g, rr), s.shape == METEOR ? m * 1.3f : m, 0.6, 0.3, g);
                });
                return tel + 10;
            }
            case RAIN: {
                for (int i = 0; i < 5; ++i) {
                    Vec3d g = l.ground(t.posX + l.getRNG().nextGaussian() * 2.5, t.posY, t.posZ + l.getRNG().nextGaussian() * 2.5);
                    int d = tel + 4 * i;
                    l.telegraphAt(f, g, 1.6, d);
                    l.fx(4, f, g.addVector(0.0, 12.0, 0.0), g, 0.5, 0.0, d);
                    MirrorCast.after(l, d, () -> {
                        Fx.at(l.world, Fx.v(10, 2), f, g.x, g.y + 0.3, g.z, 1.4);
                        MirrorCast.hit(l, s, p -> EntityLSBoss.nearPoint(p, g, 1.6), m * 0.45f, 0.2, 0.0, g);
                    });
                }
                return tel + 24;
            }
            case TRAP: {
                Vec3d g = l.ground(t.posX, t.posY, t.posZ);
                l.telegraphAt(f, g, 1.8, 120);
                boolean[] done = new boolean[]{false};
                SkillServer.repeat(10, 5, 24, k -> {
                    if (done[0] || !l.isEntityAlive()) {
                        return;
                    }
                    for (EntityPlayer p : l.playersNear(40.0)) {
                        if (!EntityLSBoss.nearPoint(p, g, 1.8)) continue;
                        done[0] = true;
                        Fx.at(l.world, 24, f, g.x, g.y + 0.3, g.z, 2.0);
                        Fx.sound(l.world, g.x, g.y, g.z, "minecraft:block.piston.extend", 1.4f, 0.6f);
                        for (EntityPlayer q : MirrorCast.hit(l, s, x -> EntityLSBoss.nearPoint(x, g, 2.0), m * 1.2f, 0.0, 0.0, g)) {
                            q.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 6));
                        }
                        return;
                    }
                });
                return 14;
            }
            case NOVA: {
                double rr = Math.min(8.0, r + 3.0);
                Vec3d at = new Vec3d(l.posX, l.posY, l.posZ);
                l.telegraphAt(f, at, rr, tel);
                MirrorCast.after(l, tel, () -> {
                    l.fx(2, f, at.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, rr, 0.0, 10);
                    Fx.at(l.world, 3, f, at.x, at.y + 1.0, at.z, rr * 0.4);
                    l.snd("minecraft:entity.generic.explode", 1.2f, 1.2f);
                    MirrorCast.hit(l, s, p -> EntityLSBoss.nearPoint(p, at, rr), m, 1.1, 0.4, at);
                });
                return tel + 10;
            }
            case ORBIT: {
                Map<Integer, Long> last = new HashMap<>();
                SkillServer.repeat(tel, 4, 20, k -> {
                    if (!l.isEntityAlive()) {
                        return;
                    }
                    long now = l.world.getTotalWorldTime();
                    for (int i = 0; i < 3; ++i) {
                        double a = (double)k * 0.5 + (double)i * Math.PI * 2.0 / 3.0;
                        Vec3d o = new Vec3d(l.posX + Math.cos(a) * 3.0, l.posY + 1.2, l.posZ + Math.sin(a) * 3.0);
                        Fx.at(l.world, 3, f, o.x, o.y, o.z, 0.5);
                        MirrorCast.hit(l, s, p -> EntityLSBoss.nearPoint(p, o, 1.4) && now - last.getOrDefault(p.getEntityId(), 0L) >= 20L, m * 0.35f, 0.5, 0.0, o)
                                .forEach(p -> last.put(p.getEntityId(), now));
                    }
                });
                l.telegraphAt(f, new Vec3d(l.posX, l.posY, l.posZ), 3.0, tel);
                return tel + 20;
            }
            case WALL: {
                Vec3d d0 = new Vec3d(t.posX - l.posX, 0.0, t.posZ - l.posZ);
                Vec3d d = d0.lengthSquared() < 1.0E-4 ? l.facing() : d0.normalize();
                double dist = Math.min(4.0, Math.max(2.0, d0.lengthVector() * 0.6));
                Vec3d mid = l.ground(l.posX + d.x * dist, l.posY, l.posZ + d.z * dist);
                Vec3d side = new Vec3d(-d.z, 0.0, d.x);
                Vec3d a = mid.subtract(side.scale(4.0));
                for (int i = 0; i <= 8; i += 2) {
                    l.telegraphAt(f, a.add(side.scale((double)i)), 0.9, tel);
                }
                SkillServer.repeat(tel, 10, 10, k -> {
                    if (!l.isEntityAlive()) {
                        return;
                    }
                    for (int i = 0; i <= 8; i += 2) {
                        Vec3d q = a.add(side.scale((double)i));
                        Fx.at(l.world, Fx.v(6, 4), f, q.x, q.y + 0.5, q.z, 1.0);
                    }
                    MirrorCast.hit(l, s, p -> EntityLSBoss.nearLine(p, a, side, 8.0, 0.9), m * 0.3f, 0.8, 0.1, mid);
                });
                return tel + 10;
            }
            case BLINK: {
                Vec3d look = t.getLookVec();
                Vec3d back = new Vec3d(look.x, 0.0, look.z);
                back = back.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : back.normalize();
                Vec3d dest = l.ground(t.posX - back.x * 2.2, t.posY, t.posZ - back.z * 2.2);
                BlockPos bp = new BlockPos(dest);
                l.telegraphAt(f, new Vec3d(l.posX, l.posY, l.posZ), 2.0, 8);
                if (l.world.isAirBlock(bp) && l.world.isAirBlock(bp.up()) && l.world.isAirBlock(bp.up(2)) && Math.abs(dest.y - l.posY) < 6.0) {
                    l.fx(9, f, new Vec3d(l.posX, l.posY + 1.5, l.posZ), dest.addVector(0.0, 1.5, 0.0), 0.0, 0.0, 6);
                    l.setPositionAndUpdate(dest.x, dest.y, dest.z);
                    l.snd("minecraft:entity.endermen.teleport", 1.2f, 1.2f);
                }
                l.face(t);
                Vec3d at = new Vec3d(l.posX, l.posY, l.posZ);
                int w = Math.max(10, tel / 2);
                l.telegraphAt(f, at, 3.2, w);
                MirrorCast.after(l, w, () -> {
                    Fx.at(l.world, Fx.v(3, 2), f, at.x, at.y + 1.0, at.z, 2.0);
                    l.snd("minecraft:entity.player.attack.sweep", 1.4f, 0.6f);
                    MirrorCast.hit(l, s, p -> EntityLSBoss.nearPoint(p, at, 3.2), m, 0.9, 0.3, at);
                });
                return w + 8;
            }
            case SHIELD: {
                l.shieldUntil = l.ticksExisted + 100;
                l.fx(34, f, new Vec3d(l.posX, l.posY, l.posZ), Vec3d.ZERO, 2.2, 0.0, 100);
                l.snd("minecraft:block.enchantment_table.use", 1.4f, 0.6f);
                return 14;
            }
            case SUMMON: {
                int n = 0;
                for (int i = 0; i < 2 && l.countNear(EntityUAZombie.class, 24.0) < 8; ++i) {
                    double a = l.getRNG().nextDouble() * Math.PI * 2.0;
                    Vec3d g = l.ground(l.posX + Math.cos(a) * 2.5, l.posY, l.posZ + Math.sin(a) * 2.5);
                    EntityUAZombie z = new EntityUAZombie(l.world);
                    z.setup(i == 0 ? ZType.WALKER : ZType.RUNNER, 0, true, false);
                    z.setLocationAndAngles(g.x, g.y, g.z, l.getRNG().nextFloat() * 360.0f, 0.0f);
                    z.setAttackTarget(t);
                    l.world.spawnEntity(z);
                    Fx.send(l.world, Fx.v(6, 2), f, g.x, g.y, g.z, 0.0, 0.0, 0.0, 2.0, 0.6, 8, -1);
                    ++n;
                }
                l.snd("minecraft:entity.zombie_villager.converted", 1.2f, 0.7f);
                return 16 + n;
            }
        }
        return 10;
    }

    /** A copied 10-ring spell: the player's own Ultimate, a slow-charging detonation at the target. */
    static int ultimate(EntityMirrorLich l, Spell s, EntityLivingBase t, float m, double r, int tel) {
        int f = MirrorCast.fx(s);
        Vec3d g = l.ground(t.posX, t.posY, t.posZ);
        l.telegraphAt(f, g, r, tel);
        for (int k = 0; k < 10; ++k) {
            l.fx(12, f, new Vec3d(l.posX, l.posY + 0.1 + 0.25 * (double)k, l.posZ), Vec3d.ZERO, 1.2 + 0.35 * (double)k, 0.0, tel);
        }
        l.fx(4, f, g.addVector(0.0, 24.0, 0.0), g, 2.0, 0.0, tel);
        l.snd("minecraft:entity.wither.spawn", 1.4f, 1.4f);
        l.announce("The Mirror Lich turns " + (s.owner.isEmpty() ? "your" : s.owner + "'s") + " Ultimate " + s.name + " back on you - get out of the circle!", net.minecraft.util.text.TextFormatting.LIGHT_PURPLE);
        MirrorCast.after(l, tel, () -> {
            Fx.sendFar(l.world, 25, f, g.x, g.y, g.z, 0.0, 0.0, 0.0, r, 0.0, 30, -1, 200.0);
            Fx.shake(l.world, g.x, g.y, g.z, 40.0, 1.6f, 16);
            Fx.sound(l.world, g.x, g.y, g.z, "minecraft:entity.generic.explode", 3.0f, 0.5f);
            MirrorCast.hit(l, s, p -> EntityLSBoss.nearPoint(p, g, r), m, 1.4, 0.6, g);
        });
        return tel + 14;
    }
}
