/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

public class EntityInfernalBrute
extends EntityLSBoss {
    private static final int SMASH = 0;
    private static final int STOMPS = 1;
    private static final int CHARGE = 2;
    private static final int ERUPTION = 3;
    private static final int VOLLEY = 4;
    private static final int BLAZES = 5;
    private static final int SWEEP = 6;
    private static final int HELLQUAKE = 7;
    private static final int SHIFT = 8;
    private boolean enraged;
    private boolean hellfire;
    private int invulnUntil = -1;
    private final List<Vec3d> spots = new ArrayList<Vec3d>();

    public EntityInfernalBrute(World world) {
        super(world, BossInfo.Color.RED);
        this.isImmuneToFire = true;
        this.setSize(1.0f, 3.3f);
    }

    @Override
    protected String bossId() {
        return "infernal_brute";
    }

    @Override
    protected double baseHealth() {
        return 400.0;
    }

    @Override
    protected double baseDamage() {
        return 14.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.27;
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean hit = super.attackEntityAsMob(e);
        if (hit) {
            e.setFire(4);
        }
        return hit;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            if (!this.world.isRemote && amount > 0.0f && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, 23, 1, this.posX, this.posY + 1.8, this.posZ, 1.3);
            }
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    private void burnHit(int sec) {
        for (EntityPlayer p : this.playersNear(32.0)) {
            if (!this.struck.contains(p.getEntityId()) || p.hurtTime < 9) continue;
            p.setFire(sec);
        }
    }

    private void burnNear(Vec3d g, double r, int sec) {
        for (EntityPlayer p : this.playersNear(32.0)) {
            if (!EntityInfernalBrute.nearPoint(p, g, r) || p.hurtTime < 9) continue;
            p.setFire(sec);
        }
    }

    private Vec3d feet() {
        return this.ground(this.posX, this.posY, this.posZ);
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        float hp = this.getHealth() / this.getMaxHealth();
        int want = hp < 0.3f ? 3 : (hp < 0.6f ? 2 : 1);
        if (want > this.phase && this.move != 8) {
            this.phase = want;
            this.start(8, target);
        }
        this.tickMoves(target);
        if (this.phase >= 2 && this.age % 10 == 0) {
            this.particles(EnumParticleTypes.FLAME, this.posX, this.posY + 2.0, this.posZ, 6, 0.6, 0.02);
            if (this.phase >= 3) {
                this.particles(EnumParticleTypes.LAVA, this.posX, this.posY + 2.6, this.posZ, 2, 0.5, 0.0);
            }
        }
    }

    @Override
    protected boolean anchored() {
        return this.move != 2 || this.moveT < 18 || this.moveT > 25;
    }

    @Override
    protected boolean remembered(int m) {
        return m != 8;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 40 : (this.phase == 2 ? 30 : 20)) + this.rand.nextInt(14);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        ArrayList<Integer> pool = new ArrayList<Integer>();
        EntityInfernalBrute.weigh(pool, 0, d < 6.0 ? 4 : 1);
        EntityInfernalBrute.weigh(pool, 1, d < 5.0 ? 3 : 0);
        EntityInfernalBrute.weigh(pool, 2, d > 6.0 ? 3 : 1);
        EntityInfernalBrute.weigh(pool, 3, 2);
        EntityInfernalBrute.weigh(pool, 4, d > 8.0 ? 3 : 1);
        if (this.age % 3 == 0 && this.countNear(EntityBlaze.class, 24.0) < 4) {
            EntityInfernalBrute.weigh(pool, 5, 1);
        }
        if (this.phase >= 2) {
            EntityInfernalBrute.weigh(pool, 6, d < 6.0 ? 3 : 1);
        }
        if (this.phase >= 3) {
            EntityInfernalBrute.weigh(pool, 7, 2);
        }
        return this.choose(pool);
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case 0: {
                this.smash(t);
                break;
            }
            case 1: {
                this.stomps(t);
                break;
            }
            case 2: {
                this.charge(t);
                break;
            }
            case 3: {
                this.eruption(t);
                break;
            }
            case 4: {
                this.volley(t);
                break;
            }
            case 5: {
                this.blazes(t);
                break;
            }
            case 6: {
                this.sweep(t);
                break;
            }
            case 7: {
                this.hellquake(t);
                break;
            }
            case 8: {
                this.shift(t);
                break;
            }
            default: {
                this.end();
            }
        }
    }

    private void smash(EntityLivingBase t) {
        int wind;
        int n = wind = this.phase >= 3 ? 11 : 14;
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(1, wind);
            Vec3d f = this.facing();
            for (int i = 1; i <= 4; ++i) {
                this.telegraphAt(1, this.ground(this.posX + f.x * (double)i * 2.0, this.posY, this.posZ + f.z * (double)i * 2.0), 1.0, wind);
            }
            this.snd("minecraft:entity.blaze.ambient", 1.2f, 0.5f);
        }
        if (this.moveT == wind) {
            this.playAnim(4, 14);
            Vec3d f = this.facing();
            Vec3d g = this.ground(this.posX + f.x * 2.2, this.posY, this.posZ + f.z * 2.2);
            this.mark = new Vec3d(this.posX, g.y, this.posZ);
            this.fx(32, 1, this.mark.addVector(0.0, 0.05, 0.0).add(f), f, 9.0, 0.0, 40);
            Fx.at(this.world, Fx.v(5, 1), 1, g.x, g.y + 0.3, g.z, 2.0);
            Fx.shake(this.world, g.x, g.y, g.z, 14.0, 0.9f, 8);
            this.snd("minecraft:entity.generic.explode", 1.3f, 0.6f);
            Vec3d from = this.mark;
            this.strike(p -> EntityInfernalBrute.nearPoint(p, g, 2.6) || EntityInfernalBrute.nearLine(p, from, f, 9.0, 1.1), 1.0f, 0.5, 0.55, true);
            this.burnHit(4);
            if (this.phase >= 2) {
                for (int i = 2; i <= 8; i += 2) {
                    Vec3d at = this.ground(from.x + f.x * (double)i, from.y, from.z + f.z * (double)i);
                    int k = i;
                    this.later(10 + i, () -> {
                        this.fx(6, 1, at, Vec3d.ZERO, 3.0, 0.6, 10);
                        if (k == 2) {
                            Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.blaze.shoot", 1.2f, 0.6f);
                        }
                        this.strike(p -> EntityInfernalBrute.nearPoint(p, at, 1.3), 0.5f, 0.2, 0.6, false);
                        this.burnNear(at, 1.3, 3);
                    });
                }
            }
        }
        if (this.moveT >= wind + 26) {
            this.end();
        }
    }

    private void stomps(EntityLivingBase t) {
        int n = this.phase >= 3 ? 4 : 3;
        for (int i = 0; i < n; ++i) {
            int hit = 12 + i * 10;
            if (this.moveT == hit - 8) {
                this.face(t);
                Vec3d f = this.facing();
                this.move(MoverType.SELF, f.x * 0.9, 0.0, f.z * 0.9);
                this.playAnim(1, 8);
                this.telegraphAt(1, this.feet(), 3.8, 8);
                this.snd("minecraft:entity.blaze.hurt", 0.8f, 0.5f);
            }
            if (this.moveT != hit) continue;
            this.playAnim(4, 8);
            this.struck.clear();
            Vec3d g = this.feet();
            this.fx(2, 1, g.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 4.2, 0.0, 8);
            Fx.at(this.world, 3, 1, g.x, g.y + 0.4, g.z, 1.5);
            Fx.shake(this.world, g.x, g.y, g.z, 10.0, 0.6f, 5);
            this.snd("minecraft:entity.generic.explode", 0.9f, 1.1f);
            this.strike(p -> EntityInfernalBrute.nearPoint(p, g, 4.0), 0.6f, 0.9, 0.45, true);
            this.burnHit(3);
        }
        if (this.moveT >= 12 + n * 10 + 14) {
            this.end();
        }
    }

    private void charge(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(6, 18);
            Vec3d f = this.facing();
            for (int i = 1; i <= 5; ++i) {
                this.telegraphAt(1, this.ground(this.posX + f.x * (double)i * 2.4, this.posY, this.posZ + f.z * (double)i * 2.4), 1.1, 18);
            }
            this.snd("minecraft:entity.enderdragon.growl", 0.8f, 0.7f);
            this.spots.clear();
        }
        if (this.moveT < 18) {
            if (this.moveT < 11) {
                this.face(t);
            }
            if (this.moveT % 3 == 0) {
                this.particles(EnumParticleTypes.FLAME, this.posX, this.posY + 1.2, this.posZ, 8, 0.6, 0.02);
            }
            return;
        }
        if (this.moveT == 18) {
            this.playAnim(7, 12);
            this.dashDir = this.facing();
            this.snd("minecraft:entity.blaze.shoot", 1.5f, 0.5f);
        }
        if (this.moveT <= 25) {
            Vec3d from = this.getPositionVector();
            this.move(MoverType.SELF, this.dashDir.x * 1.6, 0.0, this.dashDir.z * 1.6);
            Vec3d to = this.getPositionVector();
            this.fx(9, 1, from.addVector(0.0, 1.3, 0.0), to.addVector(0.0, 1.3, 0.0), 0.0, 0.0, 4);
            if (this.moveT % 2 == 0) {
                Vec3d g = this.ground(from.x, from.y, from.z);
                this.spots.add(g);
                this.fx(6, 1, g, Vec3d.ZERO, 1.2, 0.5, 20);
            }
            this.strike(p -> EntityInfernalBrute.nearLine(p, from, this.dashDir, from.distanceTo(to) + 0.5, 1.5), 0.95f, 1.3, 0.45, true);
            this.burnHit(5);
            return;
        }
        if (this.moveT == 26) {
            this.motionZ = 0.0;
            this.motionX = 0.0;
            Vec3d g = this.feet();
            Fx.at(this.world, Fx.v(10, 2), 1, this.posX, this.posY + 1.0, this.posZ, 1.6);
            Fx.at(this.world, Fx.v(5, 4), 1, g.x, g.y + 0.3, g.z, 1.6);
            Fx.shake(this.world, g.x, g.y, g.z, 12.0, 0.8f, 6);
            this.snd("minecraft:entity.generic.explode", 1.2f, 0.8f);
            this.strike(p -> EntityInfernalBrute.nearPoint(p, g, 2.8), 0.6f, 0.8, 0.4, true);
            this.burnHit(4);
            Iterator<Vec3d> iterator = this.spots.iterator();
            while (iterator.hasNext()) {
                Vec3d s;
                Vec3d at = s = iterator.next();
                this.telegraphAt(1, at, 1.2, 12);
                this.later(12, () -> {
                    this.fx(6, 1, at, Vec3d.ZERO, 3.2, 0.7, 10);
                    this.strike(p -> EntityInfernalBrute.nearPoint(p, at, 1.4), 0.45f, 0.2, 0.6, false);
                    this.burnNear(at, 1.4, 3);
                });
            }
        }
        if (this.moveT >= 46) {
            this.end();
        }
    }

    private void eruption(EntityLivingBase t) {
        int rings;
        int n = rings = this.phase >= 2 ? 4 : 3;
        if (this.moveT == 1) {
            this.playAnim(3, 18);
            this.fx(33, 1, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 4.0, 2.0, 18);
            this.snd("minecraft:entity.blaze.ambient", 1.5f, 0.4f);
            for (int k = 0; k < rings; ++k) {
                double r = 2.5 + (double)k * 3.0;
                int n2 = 5 + k * 3;
                double off = this.rand.nextDouble() * Math.PI * 2.0;
                int delay = 18 + k * 7;
                for (int i = 0; i < n2; ++i) {
                    double a = off + Math.PI * 2 * (double)i / (double)n2;
                    Vec3d g = this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r);
                    boolean loud = i == 0;
                    this.telegraphAt(1, g, 1.3, delay);
                    this.later(delay, () -> {
                        this.fx(6, 1, g, Vec3d.ZERO, 4.0, 0.8, 10);
                        if (loud) {
                            Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.blaze.shoot", 1.4f, 0.5f);
                            Fx.shake(this.world, g.x, g.y, g.z, 10.0, 0.4f, 4);
                        }
                        this.strike(p -> EntityInfernalBrute.nearPoint(p, g, 1.5), 0.7f, 0.3, 0.7, false);
                        this.burnNear(g, 1.5, 4);
                    });
                }
            }
        }
        if (this.moveT == 18) {
            this.playAnim(4, 12);
        }
        if (this.moveT >= 18 + rings * 7 + 14) {
            this.end();
        }
    }

    private void volley(EntityLivingBase t) {
        int shots;
        int n = shots = this.phase >= 2 ? 5 : 3;
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(10, 12 + shots * 6);
            this.fx(6, 1, this.getPositionVector(), Vec3d.ZERO, 5.0, 0.9, 14);
            this.snd("minecraft:entity.ghast.warn", 1.0f, 0.6f);
        }
        if (this.moveT >= 12 && (this.moveT - 12) % 6 == 0 && (this.moveT - 12) / 6 < shots) {
            Vec3d g;
            int i = (this.moveT - 12) / 6;
            List<EntityPlayer> ps = this.playersNear(28.0);
            if (!ps.isEmpty()) {
                EntityPlayer p = ps.get(this.rand.nextInt(ps.size()));
                if (i % 2 == 0) {
                    g = this.ground(p.posX + p.motionX * 10.0, p.posY, p.posZ + p.motionZ * 10.0);
                } else {
                    double a = this.rand.nextDouble() * Math.PI * 2.0;
                    double r = 2.0 + this.rand.nextDouble() * 2.0;
                    g = this.ground(p.posX + Math.cos(a) * r, p.posY, p.posZ + Math.sin(a) * r);
                }
            } else {
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                double r = 4.0 + this.rand.nextDouble() * 6.0;
                g = this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r);
            }
            Vec3d at = g;
            Fx.send(this.world, 11, 1, at.x, at.y, at.z, 0.0, 0.0, 0.0, 2.0, 0.0, 30, -1);
            this.telegraphAt(1, at, 2.4, 30);
            this.snd("minecraft:entity.ghast.shoot", 1.0f, 0.6f);
            this.later(30, () -> {
                Fx.shake(this.world, at.x, at.y, at.z, 10.0, 0.6f, 6);
                Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.generic.explode", 1.2f, 0.9f);
                this.strike(p -> EntityInfernalBrute.nearPoint(p, at, 2.5), 0.75f, 0.7, 0.45, false);
                this.burnNear(at, 2.5, 4);
            });
        }
        if (this.moveT >= 12 + shots * 6 + 14) {
            this.end();
        }
    }

    private void blazes(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 16);
            this.snd("minecraft:entity.blaze.ambient", 1.5f, 0.6f);
            this.spots.clear();
            for (int i = 0; i < 2; ++i) {
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                Vec3d g = this.ground(this.posX + Math.cos(a) * 3.0, this.posY, this.posZ + Math.sin(a) * 3.0);
                this.spots.add(g);
                this.fx(12, 1, g.addVector(0.0, 0.08, 0.0), Vec3d.ZERO, 1.2, 0.0, 16);
            }
        }
        if (this.moveT == 16) {
            this.playAnim(4, 10);
            for (Vec3d g : this.spots) {
                this.fx(6, 1, g, Vec3d.ZERO, 4.0, 0.8, 12);
                if (this.countNear(EntityBlaze.class, 24.0) >= 4) continue;
                EntityBlaze b = new EntityBlaze(this.world);
                b.setLocationAndAngles(g.x, g.y + 1.0, g.z, this.rand.nextFloat() * 360.0f, 0.0f);
                b.setAttackTarget(t);
                this.world.spawnEntity(b);
                this.particles(EnumParticleTypes.FLAME, b.posX, b.posY + 1.0, b.posZ, 20, 0.4, 0.05);
            }
            this.snd("minecraft:entity.blaze.shoot", 1.5f, 0.6f);
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    private void sweep(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(1, 12);
            this.telegraphAt(1, this.feet(), 5.0, 12);
            this.snd("minecraft:entity.blaze.shoot", 0.8f, 0.5f);
        }
        if (this.moveT == 12) {
            this.playAnim(8, 10);
            this.slashFx(1, true, 4.0);
            Vec3d g = this.feet();
            this.fx(2, 1, g.addVector(0.0, 0.6, 0.0), Vec3d.ZERO, 5.0, 0.0, 8);
            this.strike(p -> EntityInfernalBrute.nearPoint(p, g, 5.0), 0.85f, 1.1, 0.35, true);
            this.burnHit(4);
        }
        if (this.phase >= 3 && this.moveT == 18) {
            this.face(t);
            this.playAnim(1, 6);
            Vec3d f = this.facing();
            for (int i = 1; i <= 2; ++i) {
                this.telegraphAt(1, this.ground(this.posX + f.x * (double)i * 2.2, this.posY, this.posZ + f.z * (double)i * 2.2), 1.4, 6);
            }
        }
        if (this.phase >= 3 && this.moveT == 24) {
            this.struck.clear();
            this.playAnim(2, 10);
            this.slashFx(1, false, 4.4);
            this.strike(p -> this.inCone((EntityPlayer)p, 6.0, 70.0), 0.9f, 0.9, 0.3, true);
            this.burnHit(4);
        }
        if (this.moveT >= (this.phase >= 3 ? 44 : 34)) {
            this.end();
        }
    }

    private void hellquake(EntityLivingBase t) {
        int charge = 24;
        int roll = 20;
        double rMax = 12.0;
        if (this.moveT == 1) {
            this.playAnim(3, 24);
            this.fx(33, 1, this.getPositionVector().addVector(0.0, 0.3, 0.0), Vec3d.ZERO, 3.0, 3.0, 24);
            this.snd("minecraft:entity.blaze.death", 1.2f, 0.5f);
            this.announce("The Infernal Brute gathers a Hellquake - jump over the wave!", TextFormatting.GOLD);
        }
        if (this.moveT == 24) {
            this.playAnim(4, 14);
            this.mark = this.getPositionVector();
            this.fx(2, 1, this.mark.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 12.0, 0.0, 18);
            this.fx(16, 1, this.mark, Vec3d.ZERO, 3.0, 0.0, 10);
            Fx.at(this.world, Fx.v(3, 1), 1, this.posX, this.posY + 0.5, this.posZ, 2.5);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 22.0, 1.2f, 10);
            this.snd("minecraft:entity.generic.explode", 1.6f, 0.5f);
        }
        if (this.moveT > 24 && this.moveT <= 44) {
            double u = (double)(this.moveT - 24) / 20.0;
            double r = 12.0 * (1.0 - (1.0 - u) * (1.0 - u));
            double u0 = (double)(this.moveT - 1 - 24) / 20.0;
            double r0 = 12.0 * (1.0 - (1.0 - u0) * (1.0 - u0));
            this.strike(p -> {
                double d = Math.sqrt((p.posX - this.mark.x) * (p.posX - this.mark.x) + (p.posZ - this.mark.z) * (p.posZ - this.mark.z));
                return d >= r0 - 0.6 && d <= r + 0.6 && p.onGround && p.posY - this.mark.y < 1.2;
            }, 1.0f, 0.9, 0.5, true);
            this.burnHit(5);
        }
        if (this.moveT >= 60) {
            this.end();
        }
    }

    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 34;
            this.playAnim(9, 22);
            this.fx(34, 1, this.getPositionVector(), Vec3d.ZERO, 2.6, 0.0, 34);
            this.fx(33, 1, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 6.0, 3.0, 34);
            this.snd("minecraft:entity.enderdragon.growl", 1.6f, 0.6f);
            this.announce(this.phase >= 3 ? "The Infernal Brute erupts into Hellfire!" : "The Infernal Brute is enraged!", TextFormatting.RED);
        }
        if (this.moveT == 22) {
            this.playAnim(10, 12);
        }
        if (this.moveT == 34) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 4), 1, this.posX, this.posY + 1.0, this.posZ, 6.0);
            this.fx(2, 1, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 8.0, 0.0, 10);
            this.fx(16, 1, this.getPositionVector(), Vec3d.ZERO, 3.5, 0.0, 8);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 20.0, 1.2f, 10);
            this.snd("minecraft:entity.generic.explode", 1.8f, 0.5f);
            this.strike(p -> (double)p.getDistance(this) < 6.5, 0.6f, 1.6, 0.6, true);
            this.burnHit(5);
            if (!this.enraged) {
                this.enraged = true;
                this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.35);
                this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue() * 1.3);
            }
            if (this.phase >= 3 && !this.hellfire) {
                this.hellfire = true;
                this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.5);
                this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue() * 1.1);
            }
        }
        if (this.moveT >= 46) {
            this.end();
            this.gap = 12;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("LsEnraged", this.enraged);
        tag.setBoolean("BruteHellfire", this.hellfire);
        tag.setInteger("BruteInvuln", this.invulnUntil);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.enraged = tag.getBoolean("LsEnraged");
        this.hellfire = tag.getBoolean("BruteHellfire");
        int n = this.invulnUntil = tag.hasKey("BruteInvuln") ? tag.getInteger("BruteInvuln") : -1;
        if (this.enraged && this.phase < 2) {
            this.phase = 2;
        }
    }
}

