/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.ModItems;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.AbstractSkeleton;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityWitherSkeleton;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

public class EntityUndyingKing
extends EntityLSBoss {
    private static final int COMBO = 0;
    private static final int LUNGE = 1;
    private static final int SWORDS = 2;
    private static final int SPIKES = 3;
    private static final int RAISE = 4;
    private static final int SHADOW_STEP = 5;
    private static final int GLACIAL = 6;
    private static final int METEORS = 7;
    private static final int STORM = 8;
    private static final int DOOM = 9;
    private static final int RITE = 10;
    private static final int SHIFT = 11;
    private int invulnUntil = -1;
    private boolean riteDone;
    private float riteDamage;

    public EntityUndyingKing(World world) {
        super(world, BossInfo.Color.YELLOW);
        this.setSize(1.2f, 3.6f);
        this.isImmuneToFire = true;
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        this.setDropChance(EntityEquipmentSlot.MAINHAND, 0.0f);
    }

    @Override
    protected String bossId() {
        return "undying_king";
    }

    @Override
    protected double baseHealth() {
        return 900.0;
    }

    @Override
    protected double baseDamage() {
        return 16.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.26;
    }

    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    public boolean getCanSpawnHere() {
        return false;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            if (!this.world.isRemote && amount > 0.0f && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, 23, 12, this.posX, this.posY + 2.0, this.posZ, 1.4);
            }
            return false;
        }
        float before = this.getHealth();
        boolean ok = super.attackEntityFrom(source, amount);
        if (ok && this.move == 10) {
            this.riteDamage += Math.max(0.0f, before - this.getHealth());
        }
        return ok;
    }

    private void slashFx(boolean backhand, double size) {
        this.slashFx(10, backhand, size);
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.age % 4 == 0 && this.phase >= 2) {
            this.particles(this.phase >= 3 ? EnumParticleTypes.END_ROD : EnumParticleTypes.SPELL_WITCH, this.posX, this.posY + 3.4, this.posZ, 2, 0.35, 0.01);
        }
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        float hp = this.getHealth() / this.getMaxHealth();
        int want = hp < 0.33f ? 3 : (hp < 0.66f ? 2 : 1);
        if (want > this.phase && this.move != 11 && this.move != 10) {
            this.phase = want;
            this.start(11, target);
        } else if (this.phase >= 3 && !this.riteDone && hp <= 0.15f && this.move == -1) {
            this.riteDone = true;
            this.start(10, target);
        }
        this.tickMoves(target);
    }

    @Override
    protected boolean anchored() {
        return this.move != 1 || this.moveT < 16;
    }

    @Override
    protected boolean remembered(int m) {
        return m != 11 && m != 10;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 34 : (this.phase == 2 ? 26 : 18)) + this.rand.nextInt(16);
    }

    @Override
    protected void runMove(int m, EntityLivingBase target) {
        switch (m) {
            case 0: {
                this.combo(target);
                break;
            }
            case 1: {
                this.lunge(target);
                break;
            }
            case 2: {
                this.swords(target);
                break;
            }
            case 3: {
                this.spikes(target);
                break;
            }
            case 4: {
                this.raiseMove(target);
                break;
            }
            case 5: {
                this.shadowStep(target);
                break;
            }
            case 6: {
                this.glacial(target);
                break;
            }
            case 7: {
                this.meteors(target);
                break;
            }
            case 8: {
                this.storm(target);
                break;
            }
            case 9: {
                this.doom(target);
                break;
            }
            case 10: {
                this.rite(target);
                break;
            }
            case 11: {
                this.shift(target);
                break;
            }
            default: {
                this.end();
            }
        }
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        ArrayList<Integer> pool = new ArrayList<Integer>();
        EntityUndyingKing.weigh(pool, 0, d < 6.0 ? 4 : 1);
        EntityUndyingKing.weigh(pool, 1, d > 5.0 ? 3 : 1);
        EntityUndyingKing.weigh(pool, 2, 2);
        EntityUndyingKing.weigh(pool, 3, d > 3.0 ? 2 : 1);
        if (this.age % 3 == 0 && this.countNear(AbstractSkeleton.class, 24.0) < 4) {
            EntityUndyingKing.weigh(pool, 4, 1);
        }
        if (this.phase >= 2) {
            EntityUndyingKing.weigh(pool, 5, d > 4.0 ? 3 : 2);
            EntityUndyingKing.weigh(pool, 6, 2);
        }
        if (this.phase >= 3) {
            EntityUndyingKing.weigh(pool, 7, 2);
            EntityUndyingKing.weigh(pool, 8, 2);
            EntityUndyingKing.weigh(pool, 9, 2);
        }
        return this.choose(pool);
    }

    @Override
    protected void start(int m, EntityLivingBase t) {
        super.start(m, t);
        this.riteDamage = 0.0f;
    }

    private void combo(EntityLivingBase t) {
        int[] at = new int[]{10, 24, 42};
        for (int i = 0; i < 3; ++i) {
            int wind = at[i] - 9;
            if (this.moveT == wind) {
                this.face(t);
                this.struck.clear();
                this.playAnim(i == 2 ? 10 : 1, 9);
                Vec3d f = this.facing();
                this.move(MoverType.SELF, f.x * 1.1, 0.0, f.z * 1.1);
                this.snd("minecraft:entity.wither.shoot", 0.5f, i == 2 ? 0.5f : 1.4f);
                if (i == 2) {
                    Vec3d g = this.ground(this.posX + f.x * 3.0, this.posY, this.posZ + f.z * 3.0);
                    this.telegraphAt(12, g, 2.6, 9);
                }
            }
            if (this.moveT != at[i]) continue;
            Vec3d f = this.facing();
            if (i < 2) {
                this.playAnim(i == 0 ? 2 : 8, 10);
                this.slashFx(i == 1, 3.4);
                this.strike(p -> this.inCone((EntityPlayer)p, 4.8, 70.0), 0.85f, 0.6, 0.15, true);
                continue;
            }
            this.playAnim(4, 14);
            Vec3d g = this.ground(this.posX + f.x * 3.0, this.posY, this.posZ + f.z * 3.0);
            this.fx(32, 12, new Vec3d(this.posX, g.y + 0.05, this.posZ).add(f.scale(1.0)), f, 9.0, 0.0, 30);
            this.fx(16, 4, g, f, 2.4, 0.0, 10);
            Fx.at(this.world, Fx.v(5, 4), 12, g.x, g.y + 0.3, g.z, 2.2);
            Fx.shake(this.world, g.x, g.y, g.z, 14.0, 0.9f, 8);
            this.snd(ModSounds.id("explode"), 1.4f, 0.6f);
            this.strike(p -> p.getDistance(g.x, g.y, g.z) < 3.0 || EntityUndyingKing.nearLine(p, this.getPositionVector(), f, 9.0, 1.0), 1.15f, 0.4, 0.6, true);
        }
        if (this.moveT >= 60) {
            this.end();
        }
    }

    private void lunge(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(6, 16);
            Vec3d f = this.facing();
            for (int i = 1; i <= 4; ++i) {
                Vec3d g = this.ground(this.posX + f.x * (double)i * 2.6, this.posY, this.posZ + f.z * (double)i * 2.6);
                this.telegraphAt(9, g, 1.1, 16);
            }
            this.snd("minecraft:entity.enderdragon.growl", 0.9f, 1.4f);
        }
        if (this.moveT < 16) {
            if (this.moveT < 10) {
                this.face(t);
            }
            if (this.moveT % 3 == 0) {
                this.particles(EnumParticleTypes.REDSTONE, this.posX, this.posY + 1.2, this.posZ, 6, 0.6, 0.0);
            }
            return;
        }
        if (this.moveT == 16) {
            this.playAnim(7, 14);
            this.dashDir = this.facing();
            this.mark = this.getPositionVector();
            this.snd("minecraft:entity.enderdragon.flap", 1.6f, 0.8f);
        }
        if (this.moveT <= 22) {
            Vec3d from = this.getPositionVector();
            this.move(MoverType.SELF, this.dashDir.x * 1.75, 0.0, this.dashDir.z * 1.75);
            Vec3d to = this.getPositionVector();
            this.fx(9, 9, from.addVector(0.0, 1.2, 0.0), to.addVector(0.0, 1.2, 0.0), 0.0, 0.0, 4);
            this.strike(p -> EntityUndyingKing.nearLine(p, from, this.dashDir, from.distanceTo(to) + 0.5, 1.6), 1.1f, 1.2, 0.35, true);
            return;
        }
        if (this.moveT == 23) {
            Fx.at(this.world, Fx.v(10, 3), 9, this.posX, this.posY + 1.0, this.posZ, 1.6);
            this.motionZ = 0.0;
            this.motionX = 0.0;
        }
        if (this.moveT >= 40) {
            this.end();
        }
    }

    private void swords(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 22);
            this.snd("minecraft:block.end_portal.spawn", 0.8f, 1.6f);
            Fx.send(this.world, Fx.v(6, 3), 12, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 6.0, 0.8, 16, -1);
        }
        if (this.moveT == 12) {
            ArrayList<Vec3d> spots = new ArrayList<Vec3d>();
            for (EntityPlayer p : this.playersNear(28.0)) {
                spots.add(this.ground(p.posX, p.posY, p.posZ));
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                spots.add(this.ground(p.posX + Math.cos(a) * 3.5, p.posY, p.posZ + Math.sin(a) * 3.5));
            }
            for (int i = 0; i < 2 + this.phase; ++i) {
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                double r = 3.0 + this.rand.nextDouble() * 7.0;
                spots.add(this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r));
            }
            int k = 0;
            Iterator iterator = spots.iterator();
            while (iterator.hasNext()) {
                Vec3d s;
                Vec3d at = s = (Vec3d)iterator.next();
                int delay = 20 + k++ % 4 * 3;
                this.telegraphAt(12, at, 2.2, delay);
                Vec3d f = new Vec3d(this.rand.nextDouble() - 0.5, 0.0, this.rand.nextDouble() - 0.5);
                this.fx(30, 12, at, f, 4.5, delay, delay + 40);
                this.later(delay, () -> {
                    Fx.at(this.world, Fx.v(10, 1), 12, at.x, at.y + 0.5, at.z, 1.8);
                    Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.zombie.attack_iron_door", 1.0f, 0.6f);
                    Fx.shake(this.world, at.x, at.y, at.z, 8.0, 0.5f, 5);
                    this.struck.clear();
                    this.strike(p -> p.getDistance(at.x, at.y, at.z) < 2.3, 0.8f, 0.5, 0.3, false);
                });
            }
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    private void spikes(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(1, 12);
            Vec3d f = this.facing();
            Vec3d g = this.ground(this.posX + f.x * 1.5, this.posY, this.posZ + f.z * 1.5);
            this.fx(12, 4, g.add(f.scale(6.0)).addVector(0.0, 0.08, 0.0), Vec3d.ZERO, 1.2, 0.0, 12);
            this.snd("minecraft:entity.skeleton.ambient", 1.5f, 0.4f);
        }
        if (this.moveT == 12) {
            this.playAnim(4, 12);
            Vec3d f = this.facing();
            this.mark = this.ground(this.posX + f.x * 1.5, this.posY, this.posZ + f.z * 1.5);
            this.fx(16, 4, this.mark, f, 0.0, 14.0, 14);
            this.snd("minecraft:entity.zombie.break_door_wood", 1.3f, 0.5f);
        }
        if (this.moveT > 12 && this.moveT <= 26) {
            Vec3d f = this.facing();
            double reach = this.moveT - 12;
            this.strike(p -> EntityUndyingKing.nearLine(p, this.mark, f, reach, 1.3), 0.75f, 0.2, 0.75, true);
            if (this.phase >= 2 && this.moveT == 26) {
                Vec3d e = this.mark.add(f.scale(14.0));
                this.fx(16, 4, e, f, 2.5, 0.0, 6);
                this.strike(p -> p.getDistance(e.x, e.y, e.z) < 3.0, 0.7f, 0.6, 0.6, true);
            }
        }
        if (this.moveT >= 40) {
            this.end();
        }
    }

    private void raiseMove(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 24);
            this.fx(33, 4, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 5.0, 3.0, 24);
            this.snd("minecraft:entity.wither.ambient", 1.4f, 0.5f);
        }
        if (this.moveT == 24) {
            this.playAnim(4, 10);
            this.raise(this.phase >= 3, 2 + this.phase, t);
        }
        if (this.moveT >= 34) {
            this.end();
        }
    }

    private void shadowStep(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 10);
            Fx.at(this.world, Fx.v(3, 2), 10, this.posX, this.posY + 1.5, this.posZ, 2.5);
            this.snd("minecraft:entity.endermen.teleport", 1.2f, 0.5f);
        }
        if (this.moveT == 10) {
            Vec3d look = t.getLookVec();
            Vec3d back = new Vec3d(look.x, 0.0, look.z);
            back = back.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : back.normalize();
            Vec3d dest = this.ground(t.posX - back.x * 2.2, t.posY, t.posZ - back.z * 2.2);
            Vec3d from = this.getPositionVector();
            this.fx(9, 10, from.addVector(0.0, 1.5, 0.0), dest.addVector(0.0, 1.5, 0.0), 0.0, 0.0, 6);
            this.particles(EnumParticleTypes.SMOKE_LARGE, this.posX, this.posY + 1.5, this.posZ, 30, 0.6, 0.02);
            if (this.world.isAirBlock(new BlockPos(dest)) && this.world.isAirBlock(new BlockPos(dest).up())) {
                this.setPositionAndUpdate(dest.x, dest.y, dest.z);
            }
            this.face(t);
            this.playAnim(1, 7);
            this.snd("minecraft:entity.endermen.teleport", 1.2f, 0.7f);
            this.particles(EnumParticleTypes.PORTAL, this.posX, this.posY + 1.5, this.posZ, 40, 0.6, 0.4);
        }
        if (this.moveT == 17) {
            this.playAnim(2, 10);
            Vec3d f = this.facing();
            this.fx(1, 10, new Vec3d(this.posX, this.posY + 1.6, this.posZ).add(f.scale(2.0)), f, 2.2, 0.0, 6);
            this.snd("minecraft:entity.player.attack.crit", 1.5f, 0.5f);
            if (this.strike(p -> this.inCone((EntityPlayer)p, 4.5, 80.0), 1.0f, 0.7, 0.2, true) > 0) {
                for (EntityPlayer p2 : this.playersNear(5.0)) {
                    p2.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 30, 0));
                }
            }
        }
        if (this.moveT >= 34) {
            this.end();
        }
    }

    private void glacial(EntityLivingBase t) {
        Vec3d d;
        double a;
        int i;
        if (this.moveT == 1) {
            this.playAnim(3, 22);
            this.mark = this.ground(t.posX, t.posY, t.posZ);
            for (i = 0; i < 4; ++i) {
                a = 0.7853981633974483 + (double)i * Math.PI / 2.0;
                d = new Vec3d(Math.cos(a), 0.0, Math.sin(a));
                for (int k = 1; k <= 3; ++k) {
                    this.telegraphAt(2, this.mark.add(d.scale((double)k * 2.2)), 0.9, 22);
                }
            }
            this.telegraphAt(2, this.mark, 1.6, 22);
            this.snd("minecraft:block.glass.break", 1.2f, 0.5f);
        }
        if (this.moveT == 22) {
            this.playAnim(4, 10);
            for (i = 0; i < 4; ++i) {
                a = 0.7853981633974483 + (double)i * Math.PI / 2.0;
                d = new Vec3d(Math.cos(a), 0.0, Math.sin(a));
                this.fx(16, 2, this.mark, d, 0.0, 7.5, 6);
                Vec3d dd = d;
                this.strike(p -> EntityUndyingKing.nearLine(p, this.mark, dd, 7.5, 1.2), 0.8f, 0.3, 0.5, true);
            }
            for (EntityPlayer p2 : this.playersNear(32.0)) {
                if (!this.struck.contains(p2.getEntityId())) continue;
                p2.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 3));
            }
            Fx.at(this.world, Fx.v(3, 3), 2, this.mark.x, this.mark.y + 0.5, this.mark.z, 2.0);
            Fx.sound(this.world, this.mark.x, this.mark.y, this.mark.z, "minecraft:block.glass.break", 1.6f, 0.7f);
        }
        if (this.moveT >= 38) {
            this.end();
        }
    }

    private void meteors(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 30);
            this.snd("minecraft:entity.wither.spawn", 0.7f, 1.4f);
            Fx.send(this.world, Fx.v(6, 1), 1, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 10.0, 1.2, 26, -1);
        }
        if (this.moveT >= 14 && this.moveT <= 44 && (this.moveT - 14) % 5 == 0) {
            Vec3d at;
            List<EntityPlayer> ps = this.playersNear(30.0);
            int i = (this.moveT - 14) / 5;
            if (!ps.isEmpty() && i % 2 == 0) {
                EntityPlayer p = ps.get(this.rand.nextInt(ps.size()));
                at = this.ground(p.posX + p.motionX * 12.0, p.posY, p.posZ + p.motionZ * 12.0);
            } else {
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                double r = 4.0 + this.rand.nextDouble() * 9.0;
                at = this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r);
            }
            Vec3d g = at;
            Fx.send(this.world, 11, 1, g.x, g.y, g.z, 0.0, 0.0, 0.0, 3.2, 0.0, 30, -1);
            Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.ghast.shoot", 1.2f, 0.5f);
            this.later(30, () -> {
                Fx.shake(this.world, g.x, g.y, g.z, 16.0, 0.9f, 8);
                Fx.sound(this.world, g.x, g.y, g.z, ModSounds.id("explode"), 1.6f, 0.7f);
                this.strike(p -> p.getDistance(g.x, g.y, g.z) < 3.4, 1.0f, 0.9, 0.5, false);
                for (EntityPlayer p2 : this.playersNear(32.0)) {
                    if (!(p2.getDistance(g.x, g.y, g.z) < 3.4)) continue;
                    p2.setFire(3);
                }
            });
        }
        if (this.moveT >= 54) {
            this.end();
        }
    }

    private void storm(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 20);
            this.snd("minecraft:entity.lightning.thunder", 0.8f, 1.6f);
        }
        if (this.moveT == 6 || this.moveT == 22) {
            for (EntityPlayer p : this.playersNear(30.0)) {
                Vec3d g = this.ground(p.posX, p.posY, p.posZ);
                this.telegraphAt(3, g, 2.4, 14);
                this.later(14, () -> {
                    this.fx(15, 3, g.addVector(this.rand.nextGaussian(), 14.0, this.rand.nextGaussian()), g, 1.3, 0.0, 6);
                    Fx.at(this.world, Fx.v(5, 1), 3, g.x, g.y + 0.3, g.z, 1.6);
                    Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.lightning.impact", 1.6f, 0.8f);
                    this.strike(q -> q.getDistance(g.x, g.y, g.z) < 2.5, 0.9f, 0.3, 0.4, false);
                });
            }
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    private void doom(EntityLivingBase t) {
        int charge = 26;
        int roll = 24;
        double rMax = 16.0;
        if (this.moveT == 1) {
            this.playAnim(3, 26);
            this.fx(33, 10, this.getPositionVector().addVector(0.0, 0.3, 0.0), Vec3d.ZERO, 3.5, 3.0, 26);
            this.snd("minecraft:entity.elder_guardian.curse", 1.0f, 0.6f);
            this.announce("The Undying King gathers a Doom Wave - jump over it!", TextFormatting.DARK_PURPLE);
        }
        if (this.moveT == 26) {
            this.playAnim(4, 14);
            this.mark = this.getPositionVector();
            this.fx(2, 10, this.mark.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 16.0, 0.0, 22);
            Fx.at(this.world, Fx.v(3, 4), 10, this.posX, this.posY + 0.5, this.posZ, 3.0);
            this.snd("minecraft:entity.wither.break_block", 1.6f, 0.5f);
        }
        if (this.moveT > 26 && this.moveT <= 50) {
            double u = (double)(this.moveT - 26) / 24.0;
            double r = 16.0 * (1.0 - (1.0 - u) * (1.0 - u));
            double u0 = (double)(this.moveT - 1 - 26) / 24.0;
            double r0 = 16.0 * (1.0 - (1.0 - u0) * (1.0 - u0));
            this.strike(p -> {
                double d = Math.sqrt((p.posX - this.mark.x) * (p.posX - this.mark.x) + (p.posZ - this.mark.z) * (p.posZ - this.mark.z));
                return d >= r0 - 0.6 && d <= r + 0.6 && p.onGround && p.posY - this.mark.y < 1.2;
            }, 1.2f, 1.0, 0.5, true);
        }
        if (this.moveT >= 66) {
            this.end();
        }
    }

    private void rite(EntityLivingBase t) {
        int len = 100;
        if (this.moveT == 1) {
            this.playAnim(9, 100);
            this.fx(34, 12, this.getPositionVector(), Vec3d.ZERO, 3.2, 0.0, 100);
            this.fx(33, 12, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 6.0, 2.0, 100);
            this.snd("minecraft:entity.wither.spawn", 1.2f, 0.6f);
            this.announce("\u2726 The Undying King begins the Undying Rite! Deal heavy damage to break it!", TextFormatting.GOLD);
        }
        float need = this.getMaxHealth() * 0.1f;
        if (this.moveT % 20 == 0) {
            int pct = (int)Math.min(100.0f, this.riteDamage * 100.0f / need);
            for (EntityPlayer p2 : this.playersNear(40.0)) {
                p2.sendStatusMessage(new TextComponentString("\u00a76Undying Rite: \u00a7f" + pct + "% broken \u00a77(" + (100 - this.moveT) / 20 + "s)"), true);
            }
            this.particles(EnumParticleTypes.TOTEM, this.posX, this.posY + 1.5, this.posZ, 12, 0.8, 0.2);
        }
        if (this.riteDamage >= need) {
            this.announce("The Undying Rite is broken!", TextFormatting.GOLD);
            this.snd("minecraft:entity.wither.break_block", 1.6f, 0.8f);
            this.playAnim(0, 1);
            this.move = -1;
            this.gap = 70;
            this.addPosture(null, 3);
            return;
        }
        if (this.moveT >= 100) {
            this.heal(this.getMaxHealth() * 0.2f);
            this.playAnim(4, 14);
            Fx.at(this.world, Fx.v(3, 1), 12, this.posX, this.posY + 1.0, this.posZ, 9.0);
            this.fx(2, 12, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 12.0, 0.0, 12);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 30.0, 1.6f, 14);
            this.snd("minecraft:entity.enderdragon.growl", 2.0f, 0.6f);
            this.strike(p -> p.getDistance(this) < 12.0f, 0.9f, 2.2, 0.8, true);
            this.raise(true, 3, t);
            this.announce("The Undying King rises again, restored!", TextFormatting.RED);
            for (EntityPlayer p : this.playersNear(40.0)) {
                if (p instanceof net.minecraft.entity.player.EntityPlayerMP) {
                    Story.rises((net.minecraft.entity.player.EntityPlayerMP) p);
                }
            }
            this.end();
        }
    }

    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 50;
            this.playAnim(9, 34);
            this.fx(34, this.phase == 2 ? 2 : 3, this.getPositionVector(), Vec3d.ZERO, 3.0, 0.0, 46);
            this.fx(33, this.phase == 2 ? 10 : 3, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 7.0, 3.0, 46);
            this.snd("minecraft:entity.wither.ambient", 1.6f, 0.4f);
            this.announce(this.phase == 2 ? "The Undying King draws on frost and shadow! Phase II" : "The Undying King calls the storm! Phase III", TextFormatting.GOLD);
        }
        if (this.moveT == 34) {
            this.playAnim(10, 16);
        }
        if (this.moveT == 46) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 4), this.phase == 2 ? 10 : 3, this.posX, this.posY + 1.0, this.posZ, 7.0);
            this.fx(2, 12, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 9.0, 0.0, 10);
            this.fx(16, 4, this.getPositionVector(), Vec3d.ZERO, 4.0, 0.0, 8);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 24.0, 1.4f, 12);
            this.snd("minecraft:entity.wither.spawn", 1.6f, 0.8f);
            this.strike(p -> p.getDistance(this) < 7.0f, 0.6f, 1.8, 0.6, true);
            if (this.phase == 3) {
                this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.3);
                this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue() * 1.2);
            }
        }
        if (this.moveT >= 58) {
            this.end();
            this.gap = 12;
        }
    }

    private void raise(boolean wither, int n, EntityLivingBase target) {
        if (this.countNear(AbstractSkeleton.class, 24.0) >= 6) {
            return;
        }
        for (int i = 0; i < n; ++i) {
            AbstractSkeleton m = wither ? new EntityWitherSkeleton(this.world) : new EntitySkeleton(this.world);
            m.setLocationAndAngles(this.posX + this.rand.nextGaussian() * 3.0, this.posY, this.posZ + this.rand.nextGaussian() * 3.0, this.rand.nextFloat() * 360.0f, 0.0f);
            m.onInitialSpawn(this.world.getDifficultyForLocation(m.getPosition()), null);
            m.setAttackTarget(target);
            this.world.spawnEntity(m);
            Fx.send(this.world, Fx.v(6, 2), 4, m.posX, m.posY, m.posZ, 0.0, 0.0, 0.0, 2.5, 0.6, 8, -1);
            this.particles(EnumParticleTypes.SMOKE_LARGE, m.posX, m.posY + 1.0, m.posZ, 20, 0.3, 0.02);
        }
        this.sound(SoundEvents.ENTITY_WITHER_AMBIENT, 1.5f, 0.6f);
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int looting) {
        int i;
        int extra = this.fighters() - 1;
        int cores = 1;
        for (i = 0; i < extra; ++i) {
            if (!(this.rand.nextFloat() < 0.5f)) continue;
            ++cores;
        }
        this.entityDropItem(new ItemStack(ModItems.MYTHIC_CORE, cores), 1.0f);
        this.entityDropItem(new ItemStack(ModItems.RELIC_SHARD, 14 + this.rand.nextInt(5 + looting * 2) + 4 * extra), 1.0f);
        for (i = 0; i < (this.rand.nextBoolean() ? 2 : 1) && !ModItems.BLUEPRINTS.isEmpty(); ++i) {
            this.entityDropItem(new ItemStack(ModItems.BLUEPRINTS.get(this.rand.nextInt(ModItems.BLUEPRINTS.size()))), 1.0f);
        }
        if (this.rand.nextFloat() < 0.40f) {
            ItemStack mbp = MythicItems.randomMythicBlueprint(this.rand);
            if (!mbp.isEmpty()) {
                this.entityDropItem(mbp, 1.0f);
            }
        }
        if (!ModItems.TOMES.isEmpty()) {
            this.entityDropItem(new ItemStack(ModItems.TOMES.get(this.rand.nextInt(ModItems.TOMES.size()))), 1.0f);
        }
        if (this.rand.nextFloat() < 0.3f) {
            this.entityDropItem(new ItemStack(Items.NETHER_STAR), 1.0f);
        }
        this.entityDropItem(new ItemStack(Items.DIAMOND, 6 + this.rand.nextInt(4 + looting * 2)), 1.0f);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("LsInvuln", this.invulnUntil);
        tag.setBoolean("LsRite", this.riteDone);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.invulnUntil = tag.hasKey("LsInvuln") ? tag.getInteger("LsInvuln") : -1;
        this.riteDone = tag.getBoolean("LsRite");
    }
}

