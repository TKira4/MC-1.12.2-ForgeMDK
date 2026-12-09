/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import java.util.ArrayList;
import java.util.Iterator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

public class EntityVoidStalker
extends EntityLSBoss {
    private static final int BLINK = 0;
    private static final int REND = 1;
    private static final int LUNGES = 2;
    private static final int LEVITATE = 3;
    private static final int RIFT = 4;
    private static final int FEINT = 5;
    private static final int UMBRAL = 6;
    private static final int SHIFT = 7;
    private static final int SHADE_SLASH = 8;
    private static final int LUNGE_CYCLE = 19;
    private boolean clone;
    private int clonesMade;
    private int invulnUntil = -1;
    private final Vec3d[] feint = new Vec3d[3];

    public EntityVoidStalker(World world) {
        super(world, BossInfo.Color.PURPLE);
        this.setSize(0.8f, 3.0f);
    }

    @Override
    public boolean isLesser() {
        return this.clone;
    }

    public void makeClone() {
        this.clone = true;
        this.scaled = true;
        this.bossInfo.setVisible(false);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20.0);
        this.setHealth(20.0f);
        this.experienceValue = 0;
    }

    @Override
    protected String bossId() {
        return "void_stalker";
    }

    @Override
    protected double baseHealth() {
        return 360.0;
    }

    @Override
    protected double baseDamage() {
        return 12.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.3;
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean hit = super.attackEntityAsMob(e);
        if (hit && e instanceof EntityLivingBase) {
            ((EntityLivingBase)e).addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 30, 0));
        }
        return hit;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            if (!this.world.isRemote && amount > 0.0f && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, Fx.v(23, 4), 10, this.posX, this.posY + 1.6, this.posZ, 1.2);
            }
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote && this.clone && this.ticksExisted > 300) {
            this.particles(EnumParticleTypes.PORTAL, this.posX, this.posY + 1.5, this.posZ, 40, 0.5, 0.5);
            this.setDead();
        }
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.isInvisible() && this.move != 0 && this.move != 5) {
            this.setInvisible(false);
        }
        if (!this.clone && this.age % 5 == 0) {
            this.particles(EnumParticleTypes.PORTAL, this.posX, this.posY + 1.6, this.posZ, this.phase >= 3 ? 4 : 2, 0.4, 0.3);
        }
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        if (!this.clone) {
            float hp = this.getHealth() / this.getMaxHealth();
            int want = hp < 0.33f ? 3 : (hp < 0.66f ? 2 : 1);
            if (want > this.phase && this.move != 7) {
                this.phase = want;
                this.start(7, target);
            }
        }
        this.tickMoves(target);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        if (this.clone) {
            return d < 6.0 ? 8 : -1;
        }
        ArrayList<Integer> pool = new ArrayList<Integer>();
        EntityVoidStalker.weigh(pool, 1, d < 5.0 ? 4 : 1);
        EntityVoidStalker.weigh(pool, 0, d > 5.0 ? 3 : 2);
        EntityVoidStalker.weigh(pool, 2, (d > 6.0 ? 3 : 1) + (this.phase >= 3 ? 1 : 0));
        if (!this.playersNear(8.0).isEmpty()) {
            EntityVoidStalker.weigh(pool, 3, 1);
        }
        if (this.phase >= 2) {
            EntityVoidStalker.weigh(pool, 4, 2);
            EntityVoidStalker.weigh(pool, 5, 2);
        }
        if (this.phase >= 3) {
            EntityVoidStalker.weigh(pool, 6, 2);
        }
        return this.choose(pool);
    }

    @Override
    protected int gapAfter() {
        if (this.clone) {
            return 40 + this.rand.nextInt(20);
        }
        return (this.phase == 1 ? 30 : (this.phase == 2 ? 22 : 15)) + this.rand.nextInt(14);
    }

    @Override
    protected boolean remembered(int m) {
        return m != 7;
    }

    @Override
    protected boolean anchored() {
        if (this.move != 2) {
            return true;
        }
        int local = (this.moveT - 1) % 19;
        return local < 10 || local > 14;
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case 0: {
                this.blink(t);
                break;
            }
            case 1: {
                this.rend(t);
                break;
            }
            case 2: {
                this.lunges(t);
                break;
            }
            case 3: {
                this.levitate(t);
                break;
            }
            case 4: {
                this.rift(t);
                break;
            }
            case 5: {
                this.feint(t);
                break;
            }
            case 6: {
                this.umbral(t);
                break;
            }
            case 7: {
                this.shift(t);
                break;
            }
            case 8: {
                this.shadeSlash(t);
                break;
            }
            default: {
                this.end();
            }
        }
    }

    private boolean free(Vec3d at) {
        BlockPos bp = new BlockPos(at);
        return this.world.isAirBlock(bp) && this.world.isAirBlock(bp.up()) && this.world.isAirBlock(bp.up(2));
    }

    private Vec3d behind(EntityLivingBase t, double dist) {
        Vec3d[] dirs;
        Vec3d look = t.getLookVec();
        Vec3d back = new Vec3d(look.x, 0.0, look.z);
        back = back.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : back.normalize();
        Vec3d side = new Vec3d(-back.z, 0.0, back.x);
        for (Vec3d dir : dirs = new Vec3d[]{back.scale(-1.0), side, side.scale(-1.0), back}) {
            Vec3d g = this.ground(t.posX + dir.x * dist, t.posY, t.posZ + dir.z * dist);
            if (!this.free(g) || !(Math.abs(g.y - t.posY) < 3.0)) continue;
            return g;
        }
        return null;
    }

    private void vanish() {
        Fx.at(this.world, Fx.v(3, 2), 10, this.posX, this.posY + 1.5, this.posZ, 2.2);
        this.particles(EnumParticleTypes.SMOKE_LARGE, this.posX, this.posY + 1.5, this.posZ, 25, 0.5, 0.02);
        this.snd("minecraft:entity.endermen.teleport", 1.2f, 0.5f);
        this.setInvisible(true);
    }

    private void appear(Vec3d at) {
        if (at != null && this.free(at)) {
            Vec3d from = this.getPositionVector();
            this.fx(9, 10, from.addVector(0.0, 1.5, 0.0), at.addVector(0.0, 1.5, 0.0), 0.0, 0.0, 6);
            this.setPositionAndUpdate(at.x, at.y, at.z);
        }
        this.setInvisible(false);
        this.particles(EnumParticleTypes.PORTAL, this.posX, this.posY + 1.5, this.posZ, 40, 0.5, 0.4);
        this.snd("minecraft:entity.endermen.teleport", 1.2f, 0.8f);
    }

    private void afflict(Potion pot, int ticks, int amp) {
        for (EntityPlayer p : this.playersNear(32.0)) {
            if (!this.struck.contains(p.getEntityId())) continue;
            p.addPotionEffect(new PotionEffect(pot, ticks, amp));
        }
    }

    private void blink(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 12);
            this.mark = this.behind(t, 2.2);
            if (this.mark == null) {
                this.end();
                return;
            }
            this.telegraphAt(10, this.mark, 1.6, 14);
            this.vanish();
        }
        if (this.moveT == 14) {
            this.appear(this.mark);
            this.face(t);
            this.playAnim(1, 6);
        }
        if (this.moveT == 20) {
            this.playAnim(2, 10);
            Vec3d f = this.facing();
            this.fx(1, 10, new Vec3d(this.posX, this.posY + 1.5, this.posZ).add(f.scale(1.8)), f, 2.0, 0.0, 6);
            this.snd("minecraft:entity.player.attack.crit", 1.5f, 0.6f);
            this.strike(p -> this.inCone((EntityPlayer)p, 4.2, 80.0), 0.9f, 0.7, 0.2, true);
            this.afflict(MobEffects.BLINDNESS, 25, 0);
        }
        if (this.moveT >= 38) {
            this.end();
        }
    }

    private void rend(EntityLivingBase t) {
        int[] at = new int[]{8, 17, 28};
        for (int i = 0; i < 3; ++i) {
            Vec3d f;
            if (this.moveT == at[i] - 6) {
                this.face(t);
                this.struck.clear();
                this.playAnim(i == 2 ? 6 : 1, 6);
                f = this.facing();
                this.move(MoverType.SELF, f.x * 0.9, 0.0, f.z * 0.9);
                this.snd("minecraft:entity.endermen.scream", 0.4f, i == 2 ? 0.6f : 1.3f);
            }
            if (this.moveT != at[i]) continue;
            f = this.facing();
            if (i < 2) {
                this.playAnim(i == 0 ? 2 : 8, 8);
                this.slashFx(10, i == 1, 3.0);
                this.strike(p -> this.inCone((EntityPlayer)p, 4.2, 70.0), 0.6f, 0.4, 0.1, true);
            } else {
                this.playAnim(7, 12);
                this.move(MoverType.SELF, f.x * 1.4, 0.0, f.z * 1.4);
                this.fx(1, 8, new Vec3d(this.posX, this.posY + 1.5, this.posZ).add(f.scale(2.0)), f, 2.0, 0.0, 6);
                this.snd("minecraft:entity.player.attack.crit", 1.4f, 0.5f);
                this.strike(p -> this.inCone((EntityPlayer)p, 4.8, 45.0), 0.8f, 0.9, 0.25, true);
            }
            this.afflict(MobEffects.BLINDNESS, 20, 0);
        }
        if (this.moveT >= 46) {
            this.end();
        }
    }

    private void lunges(EntityLivingBase t) {
        int count = this.phase >= 3 ? 3 : 2;
        int c = (this.moveT - 1) / 19;
        int local = (this.moveT - 1) % 19;
        if (c >= count) {
            if (this.moveT >= count * 19 + 18) {
                this.end();
            }
            return;
        }
        if (local == 0) {
            this.face(t);
            this.playAnim(6, 10);
            Vec3d f = this.facing();
            for (int i = 1; i <= 3; ++i) {
                this.telegraphAt(10, this.ground(this.posX + f.x * (double)i * 2.4, this.posY, this.posZ + f.z * (double)i * 2.4), 0.9, 10);
            }
            this.snd("minecraft:entity.endermen.stare", 0.7f, 1.6f);
        }
        if (local < 6) {
            this.face(t);
        }
        if (local == 10) {
            this.playAnim(7, 9);
            this.dashDir = this.facing();
            this.struck.clear();
            this.snd("minecraft:entity.enderdragon.flap", 1.2f, 1.2f);
        }
        if (local >= 10 && local <= 14) {
            Vec3d from = this.getPositionVector();
            this.move(MoverType.SELF, this.dashDir.x * 1.5, 0.0, this.dashDir.z * 1.5);
            Vec3d to = this.getPositionVector();
            this.fx(9, 10, from.addVector(0.0, 1.3, 0.0), to.addVector(0.0, 1.3, 0.0), 0.0, 0.0, 4);
            this.strike(p -> EntityVoidStalker.nearLine(p, from, this.dashDir, from.distanceTo(to) + 0.5, 1.4), 0.7f, 0.9, 0.3, true);
            this.afflict(MobEffects.BLINDNESS, 20, 0);
        }
        if (local == 15) {
            this.motionZ = 0.0;
            this.motionX = 0.0;
            Fx.at(this.world, Fx.v(10, 3), 10, this.posX, this.posY + 1.0, this.posZ, 1.2);
        }
    }

    private void levitate(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 20);
            this.telegraphAt(6, this.getPositionVector(), 8.0, 20);
            this.snd("minecraft:entity.shulker.ambient", 1.4f, 0.5f);
        }
        if (this.moveT == 20) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 4), 6, this.posX, this.posY + 1.0, this.posZ, 4.0);
            this.fx(2, 6, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 8.0, 0.0, 10);
            this.ring(EnumParticleTypes.DRAGON_BREATH, 4.0, 0.3, 24);
            this.ring(EnumParticleTypes.DRAGON_BREATH, 8.0, 0.3, 36);
            this.snd("minecraft:entity.shulker.shoot", 1.5f, 0.5f);
            Vec3d c = this.getPositionVector();
            this.strike(p -> EntityVoidStalker.nearPoint(p, c, 8.0), 0.5f, 0.3, 0.0, true);
            for (EntityPlayer p2 : this.playersNear(32.0)) {
                if (!EntityVoidStalker.nearPoint(p2, c, 8.0)) continue;
                p2.addPotionEffect(new PotionEffect(MobEffects.LEVITATION, 40, 1));
            }
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    private void rift(EntityLivingBase t) {
        int open = 30;
        if (this.moveT == 1) {
            this.playAnim(3, 30);
            this.mark = this.ground(t.posX, t.posY, t.posZ);
            this.telegraphAt(10, this.mark, 3.5, 30);
            this.fx(33, 10, this.mark.addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 4.5, 3.0, 34);
            Fx.sound(this.world, this.mark.x, this.mark.y, this.mark.z, "minecraft:block.portal.trigger", 0.8f, 1.6f);
        }
        if (this.moveT > 4 && this.moveT < 30 && this.moveT % 3 == 0) {
            for (EntityPlayer p2 : this.playersNear(32.0)) {
                if (!EntityVoidStalker.nearPoint(p2, this.mark, 7.0) || EntityVoidStalker.nearPoint(p2, this.mark, 0.8)) continue;
                Vec3d d = new Vec3d(this.mark.x - p2.posX, 0.0, this.mark.z - p2.posZ).normalize();
                p2.motionX += d.x * 0.16;
                p2.motionZ += d.z * 0.16;
                p2.velocityChanged = true;
            }
            this.particles(EnumParticleTypes.PORTAL, this.mark.x, this.mark.y + 0.5, this.mark.z, 20, 2.0, 0.6);
        }
        if (this.moveT == 30) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(5, 3), 10, this.mark.x, this.mark.y + 0.3, this.mark.z, 2.4);
            Fx.at(this.world, 3, 8, this.mark.x, this.mark.y + 0.8, this.mark.z, 2.0);
            Fx.shake(this.world, this.mark.x, this.mark.y, this.mark.z, 12.0, 0.8f, 7);
            Fx.sound(this.world, this.mark.x, this.mark.y, this.mark.z, "minecraft:entity.generic.explode", 1.3f, 0.7f);
            this.strike(p -> EntityVoidStalker.nearPoint(p, this.mark, 3.5), 1.0f, 1.0, 0.5, true);
            this.afflict(MobEffects.BLINDNESS, 30, 0);
        }
        if (this.moveT >= 48) {
            this.end();
        }
    }

    private void feint(EntityLivingBase t) {
        int go = 18;
        if (this.moveT == 1) {
            this.playAnim(3, 10);
            this.mark = this.ground(t.posX, t.posY, t.posZ);
            double a0 = this.rand.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < 3; ++i) {
                double a = a0 + (double)i * Math.PI * 2.0 / 3.0;
                this.feint[i] = this.ground(this.mark.x + Math.cos(a) * 4.5, this.mark.y, this.mark.z + Math.sin(a) * 4.5);
                this.telegraphAt(10, this.feint[i], 1.0, 18 + i * 4);
            }
            this.telegraphAt(8, this.mark, 1.6, 26);
            this.vanish();
        }
        for (int i = 0; i < 3; ++i) {
            if (this.moveT != 18 + i * 4 || this.feint[i] == null) continue;
            Vec3d from = this.feint[i];
            Vec3d dir = new Vec3d(this.mark.x - from.x, 0.0, this.mark.z - from.z);
            Vec3d dd = dir = dir.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : dir.normalize();
            this.fx(9, 10, from.addVector(0.0, 1.3, 0.0), from.add(dir.scale(9.0)).addVector(0.0, 1.3, 0.0), 0.0, 0.0, 6);
            this.fx(1, i == 2 ? 8 : 10, this.mark.addVector(0.0, 1.3, 0.0), dir, 1.8, 0.0, 6);
            this.particles(EnumParticleTypes.SMOKE_LARGE, from.x, from.y + 1.5, from.z, 15, 0.4, 0.02);
            Fx.sound(this.world, this.mark.x, this.mark.y, this.mark.z, "minecraft:entity.player.attack.sweep", 1.3f, 0.6f + (float)i * 0.15f);
            this.struck.clear();
            this.strike(p -> EntityVoidStalker.nearLine(p, from, dd, 9.0, 1.2), 0.7f, 0.5, 0.2, true);
            this.afflict(MobEffects.BLINDNESS, 20, 0);
            if (i != 2) continue;
            Vec3d exit = this.ground(from.x + dir.x * 9.0, from.y, from.z + dir.z * 9.0);
            this.appear(this.free(exit) ? exit : this.mark);
            this.face(t);
            this.playAnim(8, 10);
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    private void umbral(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 22);
            this.snd("minecraft:entity.wither.ambient", 0.8f, 1.6f);
            Fx.send(this.world, Fx.v(6, 1), 10, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 6.0, 0.7, 16, -1);
        }
        if (this.moveT == 12) {
            ArrayList<Vec3d> spots = new ArrayList<Vec3d>();
            for (EntityPlayer p : this.playersNear(26.0)) {
                spots.add(this.ground(p.posX, p.posY, p.posZ));
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                spots.add(this.ground(p.posX + Math.cos(a) * 3.0, p.posY, p.posZ + Math.sin(a) * 3.0));
            }
            for (int i = 0; i < 3; ++i) {
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                double r = 3.0 + this.rand.nextDouble() * 6.0;
                spots.add(this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r));
            }
            int k = 0;
            Iterator iterator = spots.iterator();
            while (iterator.hasNext()) {
                Vec3d s;
                Vec3d at = s = (Vec3d)iterator.next();
                int delay = 18 + k++ % 4 * 3;
                this.telegraphAt(10, at, 2.0, delay);
                this.fx(30, 10, at, new Vec3d(this.rand.nextDouble() - 0.5, 0.0, this.rand.nextDouble() - 0.5), 3.6, delay, delay + 30);
                this.later(delay, () -> {
                    Fx.at(this.world, Fx.v(10, 4), 10, at.x, at.y + 0.5, at.z, 1.5);
                    Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.zombie.attack_iron_door", 0.9f, 0.8f);
                    Fx.shake(this.world, at.x, at.y, at.z, 7.0, 0.4f, 4);
                    if (this.strike(p -> EntityVoidStalker.nearPoint(p, at, 2.0), 0.7f, 0.4, 0.3, false) > 0) {
                        for (EntityPlayer p2 : this.playersNear(32.0)) {
                            if (!EntityVoidStalker.nearPoint(p2, at, 2.0)) continue;
                            p2.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 20, 0));
                        }
                    }
                });
            }
        }
        if (this.moveT >= 42) {
            this.end();
        }
    }

    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 30;
            this.playAnim(9, 20);
            this.fx(34, 10, this.getPositionVector(), Vec3d.ZERO, 2.4, 0.0, 30);
            this.fx(33, 8, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 5.0, 3.0, 30);
            this.snd("minecraft:entity.endermen.scream", 1.4f, 0.4f);
            while (this.clonesMade < this.phase - 1) {
                ++this.clonesMade;
                this.spawnShades(t);
            }
            this.announce(this.phase == 2 ? "The Void Stalker splits into shadows!" : "The Void Stalker tears the dark open!", TextFormatting.DARK_PURPLE);
        }
        if (this.moveT == 20) {
            this.playAnim(10, 10);
        }
        if (this.moveT == 30) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 2), 10, this.posX, this.posY + 1.0, this.posZ, 5.0);
            this.fx(2, 8, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 7.0, 0.0, 10);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 18.0, 1.0f, 9);
            this.snd("minecraft:entity.wither.break_block", 1.2f, 0.7f);
            this.strike(p -> p.getDistance(this) < 6.0f, 0.5f, 1.6, 0.5, true);
        }
        if (this.moveT >= 42) {
            this.end();
            this.gap = 10;
        }
    }

    private void spawnShades(EntityLivingBase target) {
        for (int i = 0; i < 2; ++i) {
            EntityVoidStalker c = new EntityVoidStalker(this.world);
            c.makeClone();
            c.setLocationAndAngles(this.posX + this.rand.nextGaussian() * 3.0, this.posY, this.posZ + this.rand.nextGaussian() * 3.0, this.rotationYaw, 0.0f);
            c.setAttackTarget(target);
            c.setCustomNameTag("Void Shade");
            this.world.spawnEntity(c);
            this.particles(EnumParticleTypes.PORTAL, c.posX, c.posY + 1.5, c.posZ, 60, 0.5, 0.5);
            Fx.at(this.world, 3, 10, c.posX, c.posY + 1.5, c.posZ, 1.5);
        }
    }

    private void shadeSlash(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(1, 8);
        }
        if (this.moveT == 9) {
            this.playAnim(2, 8);
            this.slashFx(10, false, 2.4);
            this.strike(p -> this.inCone((EntityPlayer)p, 3.5, 70.0), 0.4f, 0.4, 0.1, true);
        }
        if (this.moveT >= 22) {
            this.end();
        }
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int looting) {
        if (!this.clone) {
            super.dropFewItems(wasRecentlyHit, looting);
        }
    }

    @Override
    public void onDeath(DamageSource cause) {
        if (this.clone) {
            this.setDead();
            return;
        }
        super.onDeath(cause);
    }

    @Override
    public boolean getCanSpawnHere() {
        return !this.clone && (this.world.provider.getDimension() == 1 || this.posY < 20.0) && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("LsClone", this.clone);
        tag.setInteger("LsClones", this.clonesMade);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.clone = tag.getBoolean("LsClone");
        this.clonesMade = tag.getInteger("LsClones");
        if (this.clone) {
            this.bossInfo.setVisible(false);
        }
    }
}

