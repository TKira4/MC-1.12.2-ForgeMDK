/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.CombatActive;
import com.imba.undyingarcana.EntityAcidSpit;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackRanged;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

public class EntityFrostLich
extends EntityLSBoss
implements IRangedAttackMob {
    private static final int LANCES = 0;
    private static final int PRISON = 1;
    private static final int BLIZZARD = 2;
    private static final int NOVA = 3;
    private static final int ICICLES = 4;
    private static final int SHATTER = 5;
    private static final int STRAYS = 6;
    private static final int BLINK = 7;
    private static final int ZERO = 8;
    private static final int SHIFT = 9;
    private int invulnUntil = -1;
    private int blinkReady;
    private int zeroReady;
    private boolean blinkPending;
    private final List<Vec3d> spots = new ArrayList<Vec3d>();

    public EntityFrostLich(World world) {
        super(world, BossInfo.Color.BLUE);
        this.setSize(0.9f, 2.9f);
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, EntityFrostLich.stackOf("ebwizardry:master_ice_wand"));
        this.setDropChance(EntityEquipmentSlot.MAINHAND, 0.0f);
    }

    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    protected String bossId() {
        return "frost_lich";
    }

    @Override
    protected double baseHealth() {
        return 320.0;
    }

    @Override
    protected double baseDamage() {
        return 11.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.25;
    }

    @Override
    protected void addAttackTask() {
        this.tasks.addTask(2, new EntityAIAttackRanged(this, 1.0, 30, 16.0f));
    }

    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
        if (this.move != -1) {
            return;
        }
        double sx = this.posX;
        double sy = this.posY + 2.4;
        double sz = this.posZ;
        double dx = target.posX - sx;
        double dy = target.posY + (double)target.height * 0.5 - sy;
        double dz = target.posZ - sz;
        EntityAcidSpit bolt = EntityAcidSpit.frost(this.world, this, this.dmg(0.6f));
        bolt.setPosition(sx, sy, sz);
        bolt.shoot(dx, dy, dz, 1.35f, 1.0f);
        this.world.spawnEntity(bolt);
        this.sound(SoundEvents.ENTITY_SNOWBALL_THROW, 1.0f, 1.5f);
    }

    public void setSwingingArms(boolean swinging) {
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity src;
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            if (!this.world.isRemote && amount > 0.0f && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, Fx.v(23, 1), 2, this.posX, this.posY + 1.6, this.posZ, 1.3);
            }
            return false;
        }
        boolean ok = super.attackEntityFrom(source, amount);
        if (ok && !this.world.isRemote && this.age >= this.blinkReady && (src = source.getImmediateSource()) instanceof EntityPlayer && src == source.getTrueSource() && src.getDistanceSq(this) < 16.0) {
            this.blinkPending = true;
        }
        return ok;
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.age % 5 == 0) {
            this.particles(EnumParticleTypes.SNOW_SHOVEL, this.posX, this.posY + 2.0, this.posZ, this.phase + 1, 0.5, 0.01);
        }
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        float hp = this.getHealth() / this.getMaxHealth();
        int want = hp < 0.3f ? 3 : (hp < 0.6f ? 2 : 1);
        if (want > this.phase && this.move != 9 && this.move != 8) {
            this.phase = want;
            this.start(9, target);
        } else if (this.blinkPending && this.move == -1) {
            this.blinkPending = false;
            this.start(7, target);
        }
        this.tickMoves(target);
    }

    @Override
    protected boolean remembered(int m) {
        return m != 9 && m != 7;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 36 : (this.phase == 2 ? 28 : 20)) + this.rand.nextInt(14);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        ArrayList<Integer> pool = new ArrayList<Integer>();
        EntityFrostLich.weigh(pool, 0, d > 6.0 ? 3 : 2);
        EntityFrostLich.weigh(pool, 1, 2);
        if (!this.playersNear(5.0).isEmpty()) {
            EntityFrostLich.weigh(pool, 3, 3);
        }
        if (this.age >= this.blinkReady && d < 3.5) {
            EntityFrostLich.weigh(pool, 7, 2);
        }
        if (this.age % 3 == 0 && this.countNear(EntityStray.class, 24.0) < 6) {
            EntityFrostLich.weigh(pool, 6, 1);
        }
        if (this.phase >= 2) {
            EntityFrostLich.weigh(pool, 2, 2);
            EntityFrostLich.weigh(pool, 4, 2);
            if (!this.slowed().isEmpty()) {
                EntityFrostLich.weigh(pool, 5, 3);
            }
        }
        if (this.phase >= 3 && this.age >= this.zeroReady) {
            EntityFrostLich.weigh(pool, 8, 2);
        }
        return this.choose(pool);
    }

    @Override
    protected void start(int m, EntityLivingBase t) {
        super.start(m, t);
        this.spots.clear();
        if (m == 8) {
            this.zeroReady = this.age + 500;
        }
        if (m == 7) {
            this.blinkReady = this.age + 160;
        }
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case 0: {
                this.lances(t);
                break;
            }
            case 1: {
                this.prison(t);
                break;
            }
            case 2: {
                this.blizzard(t);
                break;
            }
            case 3: {
                this.nova(t);
                break;
            }
            case 4: {
                this.icicles(t);
                break;
            }
            case 5: {
                this.shatter(t);
                break;
            }
            case 6: {
                this.strays(t);
                break;
            }
            case 7: {
                this.blink(t);
                break;
            }
            case 8: {
                this.absoluteZero(t);
                break;
            }
            case 9: {
                this.shift(t);
                break;
            }
            default: {
                this.end();
            }
        }
    }

    private List<EntityPlayer> slowed() {
        ArrayList<EntityPlayer> out = new ArrayList<EntityPlayer>();
        for (EntityPlayer p : this.playersNear(24.0)) {
            if (!p.isPotionActive(MobEffects.SLOWNESS)) continue;
            out.add(p);
        }
        return out;
    }

    private void chill(int ticks, int amp) {
        for (EntityPlayer p : this.playersNear(32.0)) {
            if (!this.struck.contains(p.getEntityId())) continue;
            p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, ticks, amp));
        }
    }

    private Vec3d hand() {
        return new Vec3d(this.posX, this.posY + 2.6, this.posZ).add(this.facing().scale(0.6));
    }

    private void lances(EntityLivingBase t) {
        int volleys = 2 + this.phase;
        if (this.moveT == 1) {
            this.playAnim(3, 14);
            this.fx(33, 2, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 2.0, 2.0, 14);
            this.snd("minecraft:block.glass.place", 1.2f, 0.6f);
        }
        if (this.moveT >= 14 && this.moveT < 14 + volleys * 5 && (this.moveT - 14) % 5 == 0) {
            this.face(t);
            this.playAnim(this.moveT / 5 % 2 == 0 ? 7 : 8, 5);
            List<EntityPlayer> ps = this.playersNear(24.0);
            int n = 0;
            for (EntityPlayer p : ps) {
                if (n++ >= 3) break;
                Vec3d g = this.ground(p.posX + p.motionX * 8.0, p.posY, p.posZ + p.motionZ * 8.0);
                Vec3d from = this.hand().addVector(this.rand.nextGaussian() * 0.4, this.rand.nextDouble() * 0.5, this.rand.nextGaussian() * 0.4);
                this.fx(36, 2, from, g.addVector(0.0, 0.5, 0.0), 0.45, 0.0, 10);
                this.telegraphAt(2, g, 1.3, 10);
                this.later(10, () -> {
                    Fx.at(this.world, Fx.v(10, 3), 2, g.x, g.y + 0.4, g.z, 1.2);
                    Fx.sound(this.world, g.x, g.y, g.z, "minecraft:block.glass.break", 0.9f, 1.3f);
                    this.struck.clear();
                    this.strike(q -> EntityFrostLich.nearPoint(q, g, 1.6), 0.55f, 0.3, 0.15, true);
                    this.chill(40, 1);
                });
            }
            this.snd("minecraft:entity.snowball.throw", 1.2f, 0.6f);
        }
        if (this.moveT >= 14 + volleys * 5 + 18) {
            this.end();
        }
    }

    private void prison(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 22);
            int n = 0;
            for (EntityPlayer p2 : this.playersNear(24.0)) {
                if (n++ >= 3) break;
                Vec3d g = this.ground(p2.posX, p2.posY, p2.posZ);
                this.spots.add(g);
                this.telegraphAt(2, g, 2.4, 22);
            }
            this.snd("minecraft:block.glass.place", 1.4f, 0.4f);
        }
        if (this.moveT == 22) {
            this.playAnim(4, 10);
            for (Vec3d g : this.spots) {
                this.fx(34, 2, g, Vec3d.ZERO, 2.4, 0.0, 50);
                this.fx(16, 2, g, Vec3d.ZERO, 2.2, 0.0, 10);
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:block.glass.break", 1.4f, 0.5f);
                this.strike(p -> EntityFrostLich.nearPoint(p, g, 2.4), 0.7f, 0.0, 0.0, true);
            }
            for (EntityPlayer p3 : this.playersNear(32.0)) {
                if (!this.struck.contains(p3.getEntityId())) continue;
                p3.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 6));
                p3.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 50, 2));
                p3.motionZ = 0.0;
                p3.motionX = 0.0;
                p3.velocityChanged = true;
            }
        }
        if (this.moveT >= 42) {
            this.end();
        }
    }

    private void blizzard(EntityLivingBase t) {
        double r = 5.0;
        if (this.moveT == 1) {
            this.playAnim(3, 20);
            this.mark = this.ground(t.posX, t.posY, t.posZ);
            this.telegraphAt(2, this.mark, 5.0, 20);
            this.snd("minecraft:entity.elder_guardian.ambient", 1.0f, 1.6f);
        }
        if (this.moveT == 20) {
            this.playAnim(4, 10);
            Vec3d g = this.mark;
            this.fx(33, 2, g.addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 5.0, 3.0, 80);
            this.fx(12, 2, g.addVector(0.0, 0.08, 0.0), Vec3d.ZERO, 5.0, 0.0, 80);
            for (int k = 0; k < 8; ++k) {
                this.later(k * 10 + 1, () -> {
                    this.particles(EnumParticleTypes.SNOW_SHOVEL, g.x, g.y + 1.0, g.z, 30, 2.5, 0.05);
                    this.particles(EnumParticleTypes.CLOUD, g.x, g.y + 0.3, g.z, 6, 2.0, 0.01);
                    for (EntityPlayer p : this.playersNear(32.0)) {
                        if (!EntityFrostLich.nearPoint(p, g, 5.0)) continue;
                        EntityPlayer q = p;
                        CombatActive.runRawHit(() -> q.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)this, (Entity)this), this.dmg(0.22f)));
                        p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 2));
                    }
                });
            }
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    private void nova(EntityLivingBase t) {
        int charge = 18;
        int roll = 12;
        double rMax = 8.0;
        if (this.moveT == 1) {
            this.playAnim(3, 18);
            this.telegraphAt(2, this.getPositionVector(), 8.0, 18);
            this.snd("minecraft:block.glass.place", 1.4f, 0.5f);
        }
        if (this.moveT == 18) {
            this.playAnim(4, 12);
            this.mark = this.getPositionVector();
            this.fx(2, 2, this.mark.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 8.0, 0.0, 10);
            Fx.at(this.world, Fx.v(3, 1), 2, this.posX, this.posY + 0.8, this.posZ, 2.5);
            this.snd("minecraft:block.glass.break", 1.6f, 0.5f);
        }
        if (this.moveT > 18 && this.moveT <= 30) {
            double u = (double)(this.moveT - 18) / 12.0;
            double r = 8.0 * (1.0 - (1.0 - u) * (1.0 - u));
            double u0 = (double)(this.moveT - 1 - 18) / 12.0;
            double r0 = 8.0 * (1.0 - (1.0 - u0) * (1.0 - u0));
            this.strike(p -> {
                double d = Math.sqrt((p.posX - this.mark.x) * (p.posX - this.mark.x) + (p.posZ - this.mark.z) * (p.posZ - this.mark.z));
                return d >= r0 - 0.6 && d <= r + 0.6 && p.onGround && p.posY - this.mark.y < 1.2;
            }, 0.7f, 1.2, 0.4, true);
        }
        if (this.moveT == 30) {
            this.chill(60, 2);
        }
        if (this.moveT >= 48) {
            this.end();
        }
    }

    private void icicles(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 40);
            Fx.send(this.world, Fx.v(6, 4), 2, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 6.0, 0.8, 20, -1);
            this.snd("minecraft:block.glass.place", 1.4f, 1.4f);
        }
        if (this.moveT >= 8 && this.moveT <= 40 && this.moveT % 4 == 0) {
            List<EntityPlayer> ps = this.playersNear(24.0);
            int per = this.phase >= 3 ? 2 : 1;
            for (int i = 0; i < per; ++i) {
                Vec3d at;
                if (!ps.isEmpty() && this.rand.nextInt(3) > 0) {
                    EntityPlayer p = ps.get(this.rand.nextInt(ps.size()));
                    at = this.ground(p.posX + this.rand.nextGaussian() * 1.8, p.posY, p.posZ + this.rand.nextGaussian() * 1.8);
                } else {
                    double a = this.rand.nextDouble() * Math.PI * 2.0;
                    double r = 3.0 + this.rand.nextDouble() * 8.0;
                    at = this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r);
                }
                Vec3d g = at;
                this.telegraphAt(2, g, 1.6, 16);
                this.fx(30, 2, g, new Vec3d(this.rand.nextDouble() - 0.5, 0.0, this.rand.nextDouble() - 0.5), 3.0, 16.0, 46);
                this.later(16, () -> {
                    Fx.at(this.world, Fx.v(10, 2), 2, g.x, g.y + 0.4, g.z, 1.3);
                    Fx.sound(this.world, g.x, g.y, g.z, "minecraft:block.glass.break", 1.0f, 0.9f);
                    this.strike(q -> EntityFrostLich.nearPoint(q, g, 1.7), 0.5f, 0.3, 0.2, false);
                });
            }
        }
        if (this.moveT >= 60) {
            this.end();
        }
    }

    private void shatter(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(1, 16);
            for (EntityPlayer p2 : this.slowed()) {
                Vec3d g = this.ground(p2.posX, p2.posY, p2.posZ);
                this.spots.add(g);
                this.telegraphAt(2, g, 2.0, 16);
            }
            this.snd("minecraft:block.glass.place", 1.4f, 0.8f);
        }
        if (this.moveT == 16) {
            this.playAnim(2, 10);
            for (Vec3d g : this.spots) {
                Fx.at(this.world, Fx.v(5, 2), 2, g.x, g.y + 0.3, g.z, 1.6);
                this.fx(16, 2, g, Vec3d.ZERO, 2.0, 0.0, 8);
                Fx.shake(this.world, g.x, g.y, g.z, 10.0, 0.7f, 6);
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:block.glass.break", 1.6f, 0.6f);
                this.strike(p -> EntityFrostLich.nearPoint(p, g, 2.2), 1.0f, 0.5, 0.4, true);
            }
            for (EntityPlayer p2 : this.playersNear(32.0)) {
                if (!this.struck.contains(p2.getEntityId())) continue;
                p2.removePotionEffect(MobEffects.SLOWNESS);
            }
        }
        if (this.moveT >= 36) {
            this.end();
        }
    }

    private void strays(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 20);
            for (int i = 0; i < 3; ++i) {
                double a = (double)i * Math.PI * 2.0 / 3.0 + this.rand.nextDouble();
                this.spots.add(this.ground(this.posX + Math.cos(a) * 3.0, this.posY, this.posZ + Math.sin(a) * 3.0));
            }
            for (Vec3d g : this.spots) {
                this.fx(33, 2, g.addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 1.2, 2.0, 20);
            }
            this.snd("minecraft:entity.stray.ambient", 1.5f, 0.6f);
        }
        if (this.moveT == 20) {
            this.playAnim(4, 8);
            for (Vec3d g : this.spots) {
                if (this.countNear(EntityStray.class, 24.0) >= 6) break;
                EntityStray s = new EntityStray(this.world);
                s.setLocationAndAngles(g.x, g.y, g.z, this.rand.nextFloat() * 360.0f, 0.0f);
                s.onInitialSpawn(this.world.getDifficultyForLocation(s.getPosition()), null);
                s.setAttackTarget(t);
                this.world.spawnEntity(s);
                Fx.send(this.world, Fx.v(6, 3), 2, g.x, g.y, g.z, 0.0, 0.0, 0.0, 2.5, 0.6, 8, -1);
                this.particles(EnumParticleTypes.SNOW_SHOVEL, g.x, g.y + 1.0, g.z, 20, 0.4, 0.05);
            }
        }
        if (this.moveT >= 32) {
            this.end();
        }
    }

    private void blink(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 6);
            this.telegraphAt(2, this.getPositionVector(), 3.0, 6);
            this.snd("minecraft:block.glass.place", 1.2f, 1.6f);
        }
        if (this.moveT == 6) {
            Fx.at(this.world, Fx.v(3, 2), 2, this.posX, this.posY + 1.0, this.posZ, 2.0);
            Fx.at(this.world, Fx.v(23, 3), 2, this.posX, this.posY + 1.6, this.posZ, 1.6);
            this.strike(p -> (double)p.getDistance(this) < 3.2, 0.45f, 1.1, 0.3, true);
            this.chill(40, 2);
            Vec3d away = new Vec3d(this.posX - t.posX, 0.0, this.posZ - t.posZ);
            away = away.lengthSquared() < 1.0E-4 ? this.facing().scale(-1.0) : away.normalize();
            for (int tries = 0; tries < 6; ++tries) {
                double a = (this.rand.nextDouble() - 0.5) * 1.6;
                Vec3d dir = new Vec3d(away.x * Math.cos(a) - away.z * Math.sin(a), 0.0, away.x * Math.sin(a) + away.z * Math.cos(a));
                Vec3d dest = this.ground(this.posX + dir.x * 9.0, this.posY, this.posZ + dir.z * 9.0);
                BlockPos bp = new BlockPos(dest);
                if (!(Math.abs(dest.y - this.posY) < 4.0) || !this.world.isAirBlock(bp) || !this.world.isAirBlock(bp.up()) || !this.world.isAirBlock(bp.up(2))) continue;
                this.fx(9, 2, this.getPositionVector().addVector(0.0, 1.5, 0.0), dest.addVector(0.0, 1.5, 0.0), 0.0, 0.0, 6);
                this.setPositionAndUpdate(dest.x, dest.y, dest.z);
                break;
            }
            Fx.at(this.world, Fx.v(23, 3), 2, this.posX, this.posY + 1.6, this.posZ, 1.6);
            this.snd("minecraft:entity.endermen.teleport", 1.2f, 1.3f);
            this.face(t);
        }
        if (this.moveT >= 18) {
            this.end();
        }
    }

    private void absoluteZero(EntityLivingBase t) {
        int len = 60;
        double r = 11.0;
        if (this.moveT == 1) {
            this.playAnim(9, 66);
            this.fx(34, 2, this.getPositionVector(), Vec3d.ZERO, 2.8, 0.0, 60);
            this.fx(33, 2, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 11.0, 3.0, 60);
            this.telegraphAt(2, this.getPositionVector(), 11.0, 60);
            this.snd("minecraft:entity.elder_guardian.curse", 1.2f, 1.4f);
            this.announce("The Frost Lich channels Absolute Zero - get out of the circle!", TextFormatting.AQUA);
        }
        if (this.moveT < 60 && this.moveT % 10 == 0) {
            this.particles(EnumParticleTypes.SNOW_SHOVEL, this.posX, this.posY + 1.0, this.posZ, 40, 4.95, 0.04);
            this.snd("minecraft:block.glass.place", 0.8f, 0.4f + (float)this.moveT / 100.0f);
        }
        if (this.moveT == 60) {
            this.playAnim(4, 14);
            Fx.at(this.world, Fx.v(3, 4), 2, this.posX, this.posY + 1.0, this.posZ, 8.0);
            this.fx(2, 2, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 11.0, 0.0, 10);
            this.fx(16, 2, this.getPositionVector(), Vec3d.ZERO, 6.6, 0.0, 10);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 26.0, 1.3f, 12);
            this.snd("minecraft:block.glass.break", 2.0f, 0.4f);
            this.strike(p -> EntityFrostLich.nearPoint(p, this.getPositionVector(), 11.0), 1.1f, 1.4, 0.5, true);
            this.chill(100, 4);
        }
        if (this.moveT >= 82) {
            this.end();
        }
    }

    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 40;
            this.playAnim(9, 28);
            this.fx(34, 2, this.getPositionVector(), Vec3d.ZERO, 2.6, 0.0, 40);
            this.fx(33, 2, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 6.0, 3.0, 40);
            this.snd("minecraft:entity.wither.ambient", 1.4f, 1.4f);
            this.announce(this.phase == 2 ? "The Frost Lich calls the blizzard!" : "The Frost Lich reaches for Absolute Zero!", TextFormatting.AQUA);
        }
        if (this.moveT == 28) {
            this.playAnim(10, 12);
        }
        if (this.moveT == 40) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 3), 2, this.posX, this.posY + 1.0, this.posZ, 6.0);
            this.fx(2, 2, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 7.0, 0.0, 10);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 20.0, 1.1f, 10);
            this.snd("minecraft:block.glass.break", 1.8f, 0.6f);
            this.strike(p -> p.getDistance(this) < 6.0f, 0.5f, 1.6, 0.5, true);
            this.chill(60, 2);
            if (this.phase == 3) {
                this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.2);
            }
        }
        if (this.moveT >= 52) {
            this.end();
            this.gap = 12;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("FrostLichInvuln", this.invulnUntil);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.invulnUntil = tag.hasKey("FrostLichInvuln") ? tag.getInteger("FrostLichInvuln") : -1;
    }
}

