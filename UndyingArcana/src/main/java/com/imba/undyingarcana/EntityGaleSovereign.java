package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

/**
 * The Gale Sovereign: a wind lord of the high peaks. Gusts that throw players, a wandering tornado, feather blades,
 * a vortex pull into a slam and a dive from the sky; at half health the Eye of the Storm leaves only a turning calm.
 */
public class EntityGaleSovereign extends EntityLSBoss {
    static final int GUST = 0, TORNADO = 1, FEATHERS = 2, PULL = 3, DIVE = 4, SLASH = 5, SHIFT = 6, STORM = 7;
    private int invulnUntil = -1;
    private Vec3d twister = Vec3d.ZERO;
    /** Angle (radians) of the calm wedge during the storm. */
    private double calm;

    public EntityGaleSovereign(World world) {
        super(world, BossInfo.Color.WHITE);
        this.setSize(1.0f, 3.1f);
    }

    @Override
    protected String bossId() {
        return "gale_sovereign";
    }

    @Override
    protected double baseHealth() {
        return 400.0;
    }

    @Override
    protected double baseDamage() {
        return 13.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.27;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            return false;
        }
        // arrows and bolts are blown aside one time in four
        if (source.isProjectile() && this.rand.nextInt(4) == 0 && !this.world.isRemote) {
            this.particles(EnumParticleTypes.CLOUD, this.posX, this.posY + 2.0, this.posZ, 8, 0.5, 0.05);
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean getCanSpawnHere() {
        // only on the high peaks
        return this.posY >= 90.0 && super.getCanSpawnHere();
    }

    private Vec3d hands() {
        return new Vec3d(this.posX, this.posY + 2.2, this.posZ).add(this.facing().scale(0.6));
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.age % 10 == 0) {
            this.particles(EnumParticleTypes.CLOUD, this.posX, this.posY + 0.2, this.posZ, 3, 0.6, 0.02);
        }
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        if (this.phase < 2 && this.getHealth() < this.getMaxHealth() * 0.5f && this.move != SHIFT) {
            this.phase = 2;
            this.start(SHIFT, target);
        }
        this.tickMoves(target);
    }

    @Override
    protected boolean anchored() {
        return this.move != DIVE;
    }

    @Override
    protected boolean remembered(int m) {
        return m != SHIFT;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 32 : 22) + this.rand.nextInt(14);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        List<Integer> pool = new ArrayList<>();
        weigh(pool, SLASH, d < 4.5 ? 4 : 0);
        weigh(pool, GUST, d < 9.0 ? 3 : 1);
        weigh(pool, TORNADO, 2);
        weigh(pool, FEATHERS, 2);
        weigh(pool, PULL, d > 5.0 ? 2 : 1);
        weigh(pool, DIVE, d > 7.0 ? 3 : 1);
        if (this.phase >= 2) {
            weigh(pool, STORM, 2);
        }
        return this.choose(pool);
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case GUST:
                this.gust(t);
                break;
            case TORNADO:
                this.tornado(t);
                break;
            case FEATHERS:
                this.feathers(t);
                break;
            case PULL:
                this.pull(t);
                break;
            case DIVE:
                this.dive(t);
                break;
            case SLASH:
                this.slash(t);
                break;
            case SHIFT:
                this.shift(t);
                break;
            case STORM:
                this.storm(t);
                break;
            default:
                this.end();
        }
    }

    /** A cone of wind that throws everyone in front of him far back. */
    private void gust(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(ANIM_WINDUP, 14);
            Vec3d f = this.facing();
            for (int i = 1; i <= 3; ++i) {
                for (int s = -1; s <= 1; ++s) {
                    double a = s * 0.45;
                    Vec3d d = new Vec3d(f.x * Math.cos(a) - f.z * Math.sin(a), 0.0, f.x * Math.sin(a) + f.z * Math.cos(a));
                    this.telegraphAt(Fx.WIND, this.ground(this.posX + d.x * i * 2.8, this.posY, this.posZ + d.z * i * 2.8), 1.0, 14);
                }
            }
            this.snd("minecraft:entity.enderdragon.flap", 1.6f, 0.8f);
        }
        if (this.moveT == 14) {
            this.playAnim(ANIM_THRUST, 10);
            Vec3d f = this.facing();
            this.fx(Fx.v(Fx.CRESCENT, 1), Fx.WIND, this.hands(), f, 4.0, 0.0, 10);
            this.fx(Fx.DASH, Fx.WIND, this.hands(), this.hands().add(f.scale(9.0)), 0.0, 0.0, 8);
            this.strike(p -> this.inCone(p, 9.0, 32.0), 0.7f, 2.4, 0.65, true);
            this.snd("minecraft:entity.enderdragon.flap", 2.0f, 0.5f);
        }
        if (this.moveT >= 32) {
            this.end();
        }
    }

    /** A tornado that wanders toward the target for 3 s, throwing up whoever it touches. */
    private void tornado(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_RAISE, 16);
            this.twister = this.ground(this.posX + this.facing().x * 2.5, this.posY, this.posZ + this.facing().z * 2.5);
            this.telegraphAt(Fx.WIND, this.twister, 1.8, 12);
            this.snd("minecraft:item.elytra.flying", 1.4f, 0.6f);
        }
        if (this.moveT >= 12 && this.moveT <= 72) {
            Vec3d to = new Vec3d(t.posX - this.twister.x, 0.0, t.posZ - this.twister.z);
            if (to.lengthSquared() > 0.25) {
                to = to.normalize().scale(this.phase >= 2 ? 0.34 : 0.27);
                this.twister = this.ground(this.twister.x + to.x, this.twister.y, this.twister.z + to.z);
            }
            if (this.moveT % 3 == 0) {
                this.fx(Fx.SPIRAL, Fx.WIND, this.twister, Vec3d.ZERO, 1.8, 3.5, 6);
                this.particles(EnumParticleTypes.CLOUD, this.twister.x, this.twister.y + 1.5, this.twister.z, 6, 0.6, 0.05);
            }
            if (this.moveT % 6 == 0) {
                Vec3d c = this.twister;
                this.strike(p -> nearPoint(p, c, 1.9), 0.35f, 0.4, 0.95, false);
            }
        }
        if (this.moveT >= 76) {
            this.end();
        }
    }

    /** Three volleys of feather blades on each player's spot. */
    private void feathers(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_RAISE, 40);
            this.snd("minecraft:entity.parrot.fly", 2.0f, 0.5f);
        }
        if (this.moveT == 2 || this.moveT == 16 || this.moveT == 30) {
            for (EntityPlayer p : this.playersNear(24.0)) {
                Vec3d g = this.ground(p.posX + p.motionX * 8.0, p.posY, p.posZ + p.motionZ * 8.0);
                this.telegraphAt(Fx.WIND, g, 2.0, 12);
                this.later(12, () -> {
                    this.fx(Fx.v(Fx.SPIKES, 1), Fx.WIND, g, Vec3d.ZERO, 2.0, 0.0, 10);
                    Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.arrow.hit", 1.2f, 1.4f);
                    this.strike(q -> nearPoint(q, g, 2.0), 0.55f, 0.2, 0.1, false);
                });
            }
        }
        if (this.moveT >= 50) {
            this.end();
        }
    }

    /** A vortex pulls everyone within 14 blocks in, then a slam throws them out. */
    private void pull(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_CHANNEL, 28);
            this.fx(Fx.M_VORTEX, Fx.WIND, this.getPositionVector().addVector(0.0, 0.3, 0.0), Vec3d.ZERO, 6.0, 3.0, 28);
            this.telegraphAt(Fx.WIND, this.getPositionVector(), 4.5, 28);
            this.announce("The Gale Sovereign draws in the wind!", TextFormatting.WHITE);
            this.snd("minecraft:block.portal.trigger", 0.8f, 1.6f);
        }
        if (this.moveT > 4 && this.moveT < 26) {
            for (EntityPlayer p : this.playersNear(14.0)) {
                Vec3d d = new Vec3d(this.posX - p.posX, 0.0, this.posZ - p.posZ);
                if (d.lengthSquared() < 4.0) {
                    continue;
                }
                d = d.normalize().scale(0.22);
                p.motionX += d.x;
                p.motionZ += d.z;
                p.velocityChanged = true;
            }
        }
        if (this.moveT == 28) {
            this.playAnim(ANIM_SLAM, 12);
            Fx.at(this.world, Fx.v(Fx.NOVA, 1), Fx.WIND, this.posX, this.posY + 0.5, this.posZ, 4.5);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 14.0, 0.9f, 6);
            this.strike(p -> p.getDistance(this) < 4.8, 1.0f, 1.8, 0.6, true);
            this.snd("minecraft:entity.generic.explode", 1.2f, 1.4f);
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    /** Rises on the wind and dives onto the target's marked spot. */
    private void dive(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_KNEEL, 10);
            this.mark = this.ground(t.posX, t.posY, t.posZ);
            this.telegraphAt(Fx.WIND, this.mark, 3.4, 26);
            this.snd("minecraft:entity.enderdragon.flap", 2.0f, 0.7f);
        }
        if (this.moveT == 8) {
            this.motionY = 1.1;
            this.velocityChanged = true;
            this.particles(EnumParticleTypes.CLOUD, this.posX, this.posY, this.posZ, 30, 0.8, 0.1);
        }
        if (this.moveT == 22) {
            BlockPos p = new BlockPos(this.mark);
            if (this.world.isAirBlock(p) && this.world.isAirBlock(p.up()) && this.world.isAirBlock(p.up(2))) {
                this.setPositionAndUpdate(this.mark.x, this.mark.y + 4.0, this.mark.z);
            }
            this.motionY = -2.0;
            this.velocityChanged = true;
            this.playAnim(ANIM_LUNGE, 6);
        }
        if (this.moveT == 27) {
            this.playAnim(ANIM_SLAM, 12);
            Vec3d c = this.mark;
            Fx.at(this.world, Fx.v(Fx.IMPACT, 2), Fx.WIND, c.x, c.y + 0.3, c.z, 3.0);
            this.fx(Fx.RING, Fx.WIND, c.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 4.0, 0.0, 10);
            Fx.shake(this.world, c.x, c.y, c.z, 16.0, 1.1f, 8);
            this.strike(p -> nearPoint(p, c, 3.6), 1.2f, 1.4, 0.8, true);
            this.snd("minecraft:entity.generic.explode", 1.4f, 0.9f);
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    /** A wind blade in front of him. */
    private void slash(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(ANIM_WINDUP, 10);
        }
        if (this.moveT < 8) {
            this.face(t);
        }
        if (this.moveT == 10) {
            this.playAnim(ANIM_CLEAVE, 8);
            this.slashFx(Fx.WIND, false, 3.2);
            this.strike(p -> this.inCone(p, 5.0, 70.0), 0.9f, 1.1, 0.3, true);
        }
        if (this.moveT >= 28) {
            this.end();
        }
    }

    /** Eye of the Storm: a burst of wind, then he moves faster. */
    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 40;
            this.playAnim(ANIM_RAISE, 36);
            this.fx(Fx.M_VORTEX, Fx.WIND, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 8.0, 3.0, 40);
            this.fx(Fx.v(Fx.PILLAR, 1), Fx.WIND, this.getPositionVector(), Vec3d.ZERO, 2.5, 0.0, 40);
            this.announce("The Gale Sovereign becomes the Eye of the Storm!", TextFormatting.WHITE);
            this.snd("minecraft:entity.enderdragon.growl", 1.2f, 1.4f);
        }
        if (this.moveT == 40) {
            this.playAnim(ANIM_SLAM, 12);
            Fx.at(this.world, Fx.v(Fx.NOVA, 1), Fx.WIND, this.posX, this.posY + 0.8, this.posZ, 7.0);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 20.0, 1.0f, 8);
            this.strike(p -> p.getDistance(this) < 7.0, 0.6f, 2.2, 0.7, true);
            this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.25);
        }
        if (this.moveT >= 52) {
            this.end();
            this.gap = 12;
        }
    }

    /** True when p stands in the calm wedge (90 degrees wide) of the storm. */
    private boolean inCalm(EntityPlayer p) {
        double a = Math.atan2(p.posZ - this.posZ, p.posX - this.posX);
        return Math.abs(MathHelper.wrapDegrees(Math.toDegrees(a - this.calm))) < 45.0;
    }

    /** The storm (Eye of the Storm only): 4 s of wind around him; only the slowly turning calm is safe. */
    private void storm(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.calm = this.rand.nextDouble() * Math.PI * 2.0;
            this.playAnim(ANIM_CHANNEL, 90);
            this.announce("The Storm rises! Stand in the calm and move with it!", TextFormatting.WHITE);
            this.snd("minecraft:weather.rain.above", 2.0f, 0.4f);
        }
        if (this.moveT > 1 && this.moveT <= 100) {
            this.calm += Math.toRadians(this.moveT > 20 ? 2.2 : 0.0);
            if (this.moveT % 5 == 0) {
                for (int k = 1; k <= 3; ++k) {
                    double r = 3.0 * k;
                    Vec3d g = this.ground(this.posX + Math.cos(this.calm) * r, this.posY, this.posZ + Math.sin(this.calm) * r);
                    this.fx(Fx.RUNES, Fx.HEALING, g.addVector(0.0, 0.08, 0.0), Vec3d.ZERO, 1.6, 0.0, 6);
                }
                this.fx(Fx.SPIRAL, Fx.WIND, this.getPositionVector(), Vec3d.ZERO, 14.0, 2.0, 6);
            }
            if (this.moveT > 20 && this.moveT % 10 == 0) {
                for (EntityPlayer p : this.playersNear(16.0)) {
                    if (this.inCalm(p)) {
                        continue;
                    }
                    EntityPlayer q = p;
                    this.particles(EnumParticleTypes.CLOUD, p.posX, p.posY + 1.0, p.posZ, 10, 0.4, 0.1);
                    this.strike(x -> x == q, 0.35f, 0.6, 0.3, false);
                }
            }
        }
        if (this.moveT >= 104) {
            this.end();
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (this.phase >= 2) {
            this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.25);
        }
    }
}
