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
import net.minecraft.entity.EntityAreaEffectCloud;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

public class EntityPlagueMother
extends EntityLSBoss {
    private static final int SPEW = 0;
    private static final int BROOD = 1;
    private static final int MORTAR = 2;
    private static final int BELLY = 3;
    private static final int ROT = 4;
    private static final int MIASMA = 5;
    private static final int PESTILENCE = 6;
    private static final int SHIFT = 7;
    private int invulnUntil = -1;
    private boolean enraged;
    private final List<Vec3d> pods = new ArrayList<Vec3d>();

    public EntityPlagueMother(World world) {
        super(world, BossInfo.Color.GREEN);
        this.setSize(1.3f, 3.2f);
    }

    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    protected String bossId() {
        return "plague_mother";
    }

    @Override
    protected double baseHealth() {
        return 380.0;
    }

    @Override
    protected double baseDamage() {
        return 10.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.22;
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean hit = super.attackEntityAsMob(e);
        if (hit && e instanceof EntityLivingBase) {
            ((EntityLivingBase)e).addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 1));
        }
        return hit;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            if (!this.world.isRemote && amount > 0.0f && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, 23, 13, this.posX, this.posY + 1.8, this.posZ, 1.4);
            }
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.age % 6 == 0) {
            this.particles(EnumParticleTypes.SLIME, this.posX, this.posY + 2.2, this.posZ, this.phase >= 3 ? 3 : 1, 0.5, 0.02);
        }
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        float hp = this.getHealth() / this.getMaxHealth();
        int want = hp < 0.3f ? 3 : (hp < 0.6f ? 2 : 1);
        if (want > this.phase && this.move != 7) {
            this.phase = want;
            this.start(7, target);
        }
        this.tickMoves(target);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        ArrayList<Integer> pool = new ArrayList<Integer>();
        int hugging = this.playersNear(3.5).size();
        if (hugging > 0) {
            EntityPlagueMother.weigh(pool, 4, 2 + hugging * 2);
        }
        EntityPlagueMother.weigh(pool, 0, d < 7.0 ? 3 : 1);
        EntityPlagueMother.weigh(pool, 2, d > 6.0 ? 3 : 1);
        EntityPlagueMother.weigh(pool, 3, d < 6.0 ? 2 : 1);
        if (this.countNear(EntityZombie.class, 24.0) < 8) {
            EntityPlagueMother.weigh(pool, 1, 1);
        }
        if (this.phase >= 2) {
            EntityPlagueMother.weigh(pool, 5, 2);
        }
        if (this.phase >= 3) {
            EntityPlagueMother.weigh(pool, 6, 2);
        }
        return this.choose(pool);
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 36 : (this.phase == 2 ? 28 : 20)) + this.rand.nextInt(14);
    }

    @Override
    protected boolean remembered(int m) {
        return m != 7;
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case 0: {
                this.spew(t);
                break;
            }
            case 1: {
                this.brood(t);
                break;
            }
            case 2: {
                this.mortar(t);
                break;
            }
            case 3: {
                this.belly(t);
                break;
            }
            case 4: {
                this.rot(t);
                break;
            }
            case 5: {
                this.miasma(t);
                break;
            }
            case 6: {
                this.pestilence(t);
                break;
            }
            case 7: {
                this.shift(t);
                break;
            }
            default: {
                this.end();
            }
        }
    }

    private void cloud(double x, double y, double z, float radius, int ticks) {
        EntityAreaEffectCloud c = new EntityAreaEffectCloud(this.world, x, y, z);
        c.setOwner(this);
        c.setRadius(radius);
        c.setDuration(ticks);
        c.setRadiusPerTick(-radius / (float)ticks / 2.0f);
        c.addEffect(new PotionEffect(MobEffects.POISON, 80, 1));
        this.world.spawnEntity(c);
    }

    private void pool(Vec3d at, double r, int ticks) {
        this.fx(12, 13, at.addVector(0.0, 0.06, 0.0), Vec3d.ZERO, r, 0.0, ticks);
        for (int k = 10; k <= ticks; k += 10) {
            this.later(k, () -> {
                this.particles(EnumParticleTypes.SLIME, at.x, at.y + 0.2, at.z, 4, r * 0.4, 0.02);
                for (EntityPlayer p : this.playersNear(40.0)) {
                    if (!EntityPlagueMother.nearPoint(p, at, r)) continue;
                    p.addPotionEffect(new PotionEffect(MobEffects.POISON, 50, 1));
                    p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 25, 0));
                }
            });
        }
    }

    private void poisonStruck(int ticks, int amp) {
        for (EntityPlayer p : this.playersNear(32.0)) {
            if (!this.struck.contains(p.getEntityId())) continue;
            p.addPotionEffect(new PotionEffect(MobEffects.POISON, ticks, amp));
        }
    }

    private Vec3d mouth() {
        return new Vec3d(this.posX, this.posY + 2.5, this.posZ).add(this.facing().scale(0.9));
    }

    private void spew(EntityLivingBase t) {
        Vec3d f;
        int wind = 16;
        if (this.moveT == 1) {
            this.playAnim(3, 16);
            f = this.facing();
            for (int i = 1; i <= 3; ++i) {
                this.telegraphAt(13, this.ground(this.posX + f.x * (double)i * 2.2, this.posY, this.posZ + f.z * (double)i * 2.2), 0.8 + (double)i * 0.5, 16);
            }
            this.snd("minecraft:entity.zombie_villager.converted", 1.0f, 0.5f);
        }
        if (this.moveT == 16) {
            this.playAnim(7, 16);
            this.snd("minecraft:entity.generic.drink", 1.6f, 0.5f);
        }
        if (this.moveT >= 16 && this.moveT <= 28 && this.moveT % 2 == 0) {
            f = this.facing();
            double a = Math.atan2(f.z, f.x) + (this.rand.nextDouble() - 0.5) * 0.9;
            Vec3d to = this.ground(this.posX + Math.cos(a) * 8.0, this.posY, this.posZ + Math.sin(a) * 8.0);
            this.fx(4, 13, this.mouth(), to.addVector(0.0, 0.3, 0.0), 0.6, 0.0, 4);
            this.particles(EnumParticleTypes.SLIME, to.x, to.y + 0.3, to.z, 6, 0.6, 0.05);
            this.strike(p -> this.inCone((EntityPlayer)p, 8.0, 35.0), 0.8f, 0.4, 0.1, true);
            this.poisonStruck(100, 1);
        }
        if (this.moveT == 28 && this.phase >= 2) {
            f = this.facing();
            this.pool(this.ground(this.posX + f.x * 4.0, this.posY, this.posZ + f.z * 4.0), 2.0, 100);
            this.pool(this.ground(this.posX + f.x * 7.0, this.posY, this.posZ + f.z * 7.0), 2.2, 100);
        }
        if (this.moveT >= 46) {
            this.end();
        }
    }

    private void brood(EntityLivingBase t) {
        int hatch = 22;
        if (this.moveT == 1) {
            this.playAnim(3, 22);
            this.pods.clear();
            int n = this.phase >= 2 ? 4 : 3;
            double a0 = this.rand.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < n; ++i) {
                double a = a0 + (double)i * Math.PI * 2.0 / (double)n;
                double r = 3.0 + this.rand.nextDouble() * 2.0;
                Vec3d g = this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r);
                this.pods.add(g);
                this.telegraphAt(13, g, 1.2, 22);
                this.fx(34, 13, g, Vec3d.ZERO, 0.8, 0.0, 22);
            }
            this.snd("minecraft:entity.slime.squish", 1.5f, 0.5f);
        }
        if (this.moveT == 22) {
            this.playAnim(4, 10);
            this.snd("minecraft:entity.slime.attack", 1.5f, 0.5f);
            for (Vec3d g : this.pods) {
                Fx.at(this.world, 5, 13, g.x, g.y + 0.3, g.z, 1.0);
                this.strike(p -> EntityPlagueMother.nearPoint(p, g, 1.6), 0.4f, 0.4, 0.3, true);
                if (this.countNear(EntityZombie.class, 24.0) >= 8) continue;
                EntityZombie z = new EntityZombie(this.world);
                z.setChild(true);
                z.setLocationAndAngles(g.x, g.y, g.z, this.rand.nextFloat() * 360.0f, 0.0f);
                z.addTag("za_seen");
                z.setAttackTarget(t);
                this.world.spawnEntity(z);
                this.particles(EnumParticleTypes.SLIME, z.posX, z.posY + 0.5, z.posZ, 15, 0.3, 0.05);
            }
            this.pods.clear();
        }
        if (this.moveT >= 38) {
            this.end();
        }
    }

    private void mortar(EntityLivingBase t) {
        int shots;
        int travel = 20;
        int n = shots = this.phase >= 3 ? 4 : 3;
        if (this.moveT == 1) {
            this.playAnim(1, 12);
            this.snd("minecraft:entity.zombie_villager.ambient", 1.2f, 0.4f);
        }
        for (int i = 0; i < shots; ++i) {
            Vec3d g;
            if (this.moveT != 12 + i * 6) continue;
            this.playAnim(i % 2 == 0 ? 2 : 8, 6);
            List<EntityPlayer> ps = this.playersNear(24.0);
            if (!ps.isEmpty()) {
                EntityPlayer p = ps.get(this.rand.nextInt(ps.size()));
                g = this.ground(p.posX + p.motionX * 10.0 + this.rand.nextGaussian() * 0.8, p.posY, p.posZ + p.motionZ * 10.0 + this.rand.nextGaussian() * 0.8);
            } else {
                g = this.ground(t.posX, t.posY, t.posZ);
            }
            Vec3d at = g;
            this.telegraphAt(13, at, 2.4, 20);
            Vec3d top = new Vec3d((this.posX + at.x) / 2.0, Math.max(this.posY, at.y) + 7.0, (this.posZ + at.z) / 2.0);
            this.fx(36, 13, this.mouth(), top, 0.6, 0.0, 10);
            this.later(10, () -> this.fx(36, 13, top, at.addVector(0.0, 0.4, 0.0), 0.6, 0.0, 10));
            this.snd("minecraft:entity.slime.jump", 1.4f, 0.5f);
            this.later(20, () -> {
                Fx.at(this.world, Fx.v(5, 1), 13, at.x, at.y + 0.3, at.z, 1.6);
                Fx.shake(this.world, at.x, at.y, at.z, 8.0, 0.4f, 5);
                Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.splash_potion.break", 1.3f, 0.6f);
                this.strike(p -> EntityPlagueMother.nearPoint(p, at, 2.4), 0.7f, 0.5, 0.3, false);
                this.pool(at, 2.4, this.phase >= 2 ? 120 : 80);
            });
        }
        if (this.moveT >= 12 + shots * 6 + 20) {
            this.end();
        }
    }

    private void belly(EntityLivingBase t) {
        int wind = 16;
        int roll = 12;
        double rMax = 8.0;
        if (this.moveT == 1) {
            this.playAnim(10, 16);
            this.telegraphAt(13, this.getPositionVector(), 3.5, 16);
            this.fx(2, 13, this.getPositionVector().addVector(0.0, 0.12, 0.0), Vec3d.ZERO, 8.0, 0.0, 16);
            this.snd("minecraft:entity.polar_bear.warning", 1.0f, 0.6f);
            this.snd("minecraft:entity.slime.squish", 1.4f, 0.4f);
        }
        if (this.moveT == 16) {
            this.playAnim(4, 14);
            this.mark = this.getPositionVector();
            this.fx(2, 13, this.mark.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 8.0, 0.0, 10);
            this.fx(16, 4, this.mark, Vec3d.ZERO, 3.0, 0.0, 8);
            Fx.at(this.world, Fx.v(3, 2), 13, this.posX, this.posY + 0.5, this.posZ, 2.5);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 14.0, 1.0f, 8);
            this.snd("minecraft:entity.generic.explode", 1.2f, 0.6f);
            this.strike(p -> EntityPlagueMother.nearPoint(p, this.mark, 3.5), 1.0f, 1.2, 0.5, true);
            this.poisonStruck(80, 1);
        }
        if (this.moveT > 16 && this.moveT <= 28) {
            double u = (double)(this.moveT - 16) / 12.0;
            double r = 8.0 * (1.0 - (1.0 - u) * (1.0 - u));
            double u0 = (double)(this.moveT - 1 - 16) / 12.0;
            double r0 = 8.0 * (1.0 - (1.0 - u0) * (1.0 - u0));
            this.strike(p -> {
                double d = Math.sqrt((p.posX - this.mark.x) * (p.posX - this.mark.x) + (p.posZ - this.mark.z) * (p.posZ - this.mark.z));
                return d >= r0 - 0.6 && d <= r + 0.6 && p.onGround && p.posY - this.mark.y < 1.2;
            }, 0.7f, 0.8, 0.4, true);
            this.poisonStruck(60, 0);
        }
        if (this.moveT >= 46) {
            this.end();
        }
    }

    private void rot(EntityLivingBase t) {
        int wind = 14;
        if (this.moveT == 1) {
            this.playAnim(9, 14);
            this.telegraphAt(4, this.getPositionVector(), 4.5, 14);
            this.snd("minecraft:entity.creeper.primed", 1.4f, 0.5f);
        }
        if (this.moveT < 14 && this.moveT % 3 == 0) {
            this.particles(EnumParticleTypes.SLIME, this.posX, this.posY + 1.6, this.posZ, 10, 0.8, 0.05);
        }
        if (this.moveT == 14) {
            this.playAnim(4, 12);
            Vec3d c = this.getPositionVector();
            Fx.at(this.world, Fx.v(5, 4), 13, this.posX, this.posY + 0.8, this.posZ, 3.0);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 12.0, 0.9f, 7);
            this.snd("minecraft:entity.generic.explode", 1.3f, 0.8f);
            this.strike(p -> EntityPlagueMother.nearPoint(p, c, 4.5), 0.9f, 1.6, 0.6, true);
            this.poisonStruck(80, 1);
            for (EntityPlayer p2 : this.playersNear(32.0)) {
                if (!this.struck.contains(p2.getEntityId())) continue;
                p2.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 60, 0));
            }
        }
        if (this.moveT >= 36) {
            this.end();
        }
    }

    private void miasma(EntityLivingBase t) {
        int wind = 22;
        int last = 100;
        double r = 5.0;
        if (this.moveT == 1) {
            this.playAnim(3, 22);
            this.mark = this.ground(t.posX, t.posY, t.posZ);
            this.telegraphAt(13, this.mark, 5.0, 22);
            this.snd("minecraft:entity.witch.ambient", 1.3f, 0.5f);
        }
        if (this.moveT == 22) {
            this.playAnim(4, 10);
            Vec3d at = this.mark;
            this.fx(33, 13, at.addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 5.0, 2.0, 100);
            Fx.at(this.world, Fx.v(3, 4), 13, at.x, at.y + 0.5, at.z, 2.5);
            Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.splash_potion.break", 1.4f, 0.5f);
            this.strike(p -> EntityPlagueMother.nearPoint(p, at, 5.0), 0.5f, 0.2, 0.0, true);
            this.pool(at, 5.0, 100);
            for (int k = 10; k <= 100; k += 10) {
                this.later(k, () -> {
                    for (EntityPlayer p : this.playersNear(40.0)) {
                        if (!EntityPlagueMother.nearPoint(p, at, 5.0)) continue;
                        p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 25, 1));
                        p.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 25, 0));
                    }
                });
            }
        }
        if (this.moveT >= 40) {
            this.end();
        }
    }

    private void pestilence(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 26);
            Fx.send(this.world, Fx.v(6, 2), 13, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 8.0, 1.0, 22, -1);
            this.snd("minecraft:entity.wither.ambient", 0.9f, 1.3f);
        }
        if (this.moveT == 14) {
            ArrayList<Vec3d> spots = new ArrayList<Vec3d>();
            for (EntityPlayer p : this.playersNear(26.0)) {
                spots.add(this.ground(p.posX, p.posY, p.posZ));
            }
            for (int i = 0; i < 4; ++i) {
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                double r = 4.0 + this.rand.nextDouble() * 8.0;
                spots.add(this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r));
            }
            int k = 0;
            Iterator iterator = spots.iterator();
            while (iterator.hasNext()) {
                Vec3d s;
                Vec3d at = s = (Vec3d)iterator.next();
                int delay = 16 + k++ % 4 * 4;
                this.telegraphAt(13, at, 3.0, delay);
                this.fx(36, 13, at.addVector(0.0, 14.0, 0.0), at.addVector(0.0, 0.4, 0.0), 0.9, 0.0, delay);
                this.later(delay, () -> {
                    Fx.at(this.world, 5, 13, at.x, at.y + 0.3, at.z, 1.8);
                    Fx.shake(this.world, at.x, at.y, at.z, 10.0, 0.6f, 6);
                    Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.splash_potion.break", 1.4f, 0.5f);
                    this.strike(p -> EntityPlagueMother.nearPoint(p, at, 3.0), 0.6f, 0.4, 0.3, false);
                    this.pool(at, 3.0, 140);
                });
            }
        }
        if (this.moveT >= 50) {
            this.end();
        }
    }

    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 36;
            this.playAnim(9, 26);
            this.fx(34, 13, this.getPositionVector(), Vec3d.ZERO, 2.8, 0.0, 36);
            this.fx(33, 4, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 6.0, 3.0, 36);
            this.snd("minecraft:entity.witch.ambient", 1.4f, 0.4f);
            this.announce(this.phase == 2 ? "The Plague Mother's sacs swell - the air turns to rot!" : "The Plague Mother shrieks - PESTILENCE!", TextFormatting.DARK_GREEN);
        }
        if (this.moveT == 26) {
            this.playAnim(10, 10);
        }
        if (this.moveT == 36) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 3), 13, this.posX, this.posY + 1.0, this.posZ, 6.0);
            this.fx(2, 4, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 8.0, 0.0, 10);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 20.0, 1.2f, 10);
            this.snd("minecraft:entity.generic.explode", 1.4f, 0.5f);
            this.strike(p -> p.getDistance(this) < 6.0f, 0.5f, 1.6, 0.5, true);
            this.poisonStruck(100, 1);
            if (this.phase == 2) {
                for (int i = 0; i < 2 && this.countNear(EntityZombie.class, 24.0) < 8; ++i) {
                    EntityZombie z = new EntityZombie(this.world);
                    z.setChild(true);
                    z.setLocationAndAngles(this.posX + this.rand.nextGaussian() * 2.0, this.posY, this.posZ + this.rand.nextGaussian() * 2.0, this.rand.nextFloat() * 360.0f, 0.0f);
                    z.addTag("za_seen");
                    z.setAttackTarget(t);
                    this.world.spawnEntity(z);
                }
            } else {
                this.enrage();
                for (int i = 0; i < 4; ++i) {
                    double a = 0.7853981633974483 + (double)i * Math.PI / 2.0;
                    this.pool(this.ground(this.posX + Math.cos(a) * 6.0, this.posY, this.posZ + Math.sin(a) * 6.0), 2.4, 160);
                }
            }
        }
        if (this.moveT >= 48) {
            this.end();
            this.gap = 10;
        }
    }

    private void enrage() {
        if (this.enraged) {
            return;
        }
        this.enraged = true;
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.25);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue() * 1.15);
    }

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        if (!this.world.isRemote) {
            this.cloud(this.posX, this.posY, this.posZ, 6.0f, 200);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("PlagueEnraged", this.enraged);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.enraged = tag.getBoolean("PlagueEnraged");
    }
}

