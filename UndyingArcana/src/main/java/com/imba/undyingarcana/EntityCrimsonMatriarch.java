package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

/**
 * The Crimson Matriarch: a vampire queen of the roofed forests. Blood lances, a life-draining tether, blood pools,
 * a bat swarm and a shadow step; at half health Blood Frenzy makes every hit she lands heal her.
 */
public class EntityCrimsonMatriarch extends EntityLSBoss {
    static final int LANCE = 0, DRAIN = 1, POOLS = 2, BATS = 3, STEP = 4, CLAW = 5, SHIFT = 6, RAIN = 7;
    private int invulnUntil = -1;
    /** Blood Frenzy (phase 2): heals a share of the damage she deals. */
    private boolean frenzy;
    private EntityPlayer tether;

    public EntityCrimsonMatriarch(World world) {
        super(world, BossInfo.Color.RED);
        this.setSize(0.9f, 2.9f);
    }

    @Override
    protected String bossId() {
        return "crimson_matriarch";
    }

    @Override
    protected double baseHealth() {
        return 380.0;
    }

    @Override
    protected double baseDamage() {
        return 13.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.28;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    /** Hits players and, in Blood Frenzy, heals 30% of the damage dealt. */
    private int bite(Predicate<EntityPlayer> in, float mult, double push, double lift, boolean once) {
        int n = this.strike(in, mult, push, lift, once);
        if (n > 0 && this.frenzy) {
            this.heal(this.dmg(mult) * 0.3f * n);
            this.particles(EnumParticleTypes.REDSTONE, this.posX, this.posY + 1.6, this.posZ, 10, 0.5, 0.0);
        }
        return n;
    }

    private Vec3d chest() {
        return new Vec3d(this.posX, this.posY + 1.9, this.posZ);
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.frenzy && this.age % 8 == 0) {
            this.particles(EnumParticleTypes.REDSTONE, this.posX, this.posY + 1.0, this.posZ, 4, 0.5, 0.0);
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
        return this.move != CLAW;
    }

    @Override
    protected boolean remembered(int m) {
        return m != SHIFT;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 30 : 20) + this.rand.nextInt(14);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        List<Integer> pool = new ArrayList<>();
        weigh(pool, CLAW, d < 4.5 ? 4 : 0);
        weigh(pool, LANCE, d > 3.0 ? 3 : 1);
        weigh(pool, DRAIN, d < 10.0 ? 2 : 0);
        weigh(pool, POOLS, 2);
        weigh(pool, BATS, d > 6.0 ? 2 : 1);
        weigh(pool, STEP, d > 7.0 ? 3 : 1);
        if (this.phase >= 2) {
            weigh(pool, RAIN, 2);
        }
        return this.choose(pool);
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case LANCE:
                this.lance(t);
                break;
            case DRAIN:
                this.drain(t);
                break;
            case POOLS:
                this.pools(t);
                break;
            case BATS:
                this.bats(t);
                break;
            case STEP:
                this.step(t);
                break;
            case CLAW:
                this.claw(t);
                break;
            case SHIFT:
                this.shift(t);
                break;
            case RAIN:
                this.rain(t);
                break;
            default:
                this.end();
        }
    }

    /** A spear of blood thrown along a line: 16 blocks, it makes the hit bleed (Wither). */
    private void lance(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_WINDUP, 16);
            this.fx(Fx.M_SPEAR, Fx.BLOOD, this.chest(), this.facing(), 1.0, 0.0, 16);
            this.snd("minecraft:entity.evocation_illager.prepare_attack", 1.2f, 0.8f);
        }
        if (this.moveT <= 9) {
            this.face(t);
        }
        if (this.moveT == 9) {
            Vec3d f = this.facing();
            for (int i = 1; i <= 5; ++i) {
                this.telegraphAt(Fx.BLOOD, this.ground(this.posX + f.x * i * 3.2, this.posY, this.posZ + f.z * i * 3.2), 0.9, 9);
            }
        }
        if (this.moveT == 18) {
            this.playAnim(ANIM_THRUST, 10);
            Vec3d base = this.getPositionVector();
            Vec3d f = this.facing();
            int volleys = this.phase >= 2 ? 3 : 1;
            for (int k = 0; k < volleys; ++k) {
                double a = (k - (volleys - 1) / 2.0) * 0.3;
                Vec3d d = new Vec3d(f.x * Math.cos(a) - f.z * Math.sin(a), 0.0, f.x * Math.sin(a) + f.z * Math.cos(a));
                this.fx(Fx.BEAM, Fx.BLOOD, this.chest(), this.chest().add(d.scale(16.0)), 0.9, 0.0, 8);
                int hit = this.bite(p -> nearLine(p, base, d, 16.0, 1.2), 1.0f, 0.8, 0.2, true);
                if (hit > 0) {
                    for (EntityPlayer p : this.playersNear(18.0)) {
                        if (this.struck.contains(p.getEntityId())) {
                            p.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0));
                        }
                    }
                }
            }
            this.snd("minecraft:entity.player.attack.strong", 1.6f, 0.6f);
        }
        if (this.moveT >= 36) {
            this.end();
        }
    }

    /** A tether that drinks from the nearest player for 3 s; walking 10 blocks away snaps it. */
    private void drain(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_CHANNEL, 60);
            EntityPlayer best = null;
            double bd = 144.0;
            for (EntityPlayer p : this.playersNear(12.0)) {
                double d = p.getDistanceSq(this);
                if (d < bd) {
                    bd = d;
                    best = p;
                }
            }
            this.tether = best;
            if (best == null) {
                this.end();
                return;
            }
            this.fx(Fx.M_ORB, Fx.BLOOD, this.chest(), Vec3d.ZERO, 0.8, 0.0, 60);
            this.announce("The Crimson Matriarch's tether binds " + best.getName() + "! Get 10 blocks away!", TextFormatting.DARK_RED);
            this.snd("minecraft:entity.elder_guardian.curse", 0.9f, 1.4f);
        }
        EntityPlayer p = this.tether;
        if (p != null && this.moveT > 1 && this.moveT <= 60 && this.moveT % 10 == 0) {
            if (!p.isEntityAlive() || p.getDistance(this) > 10.0) {
                this.fx(Fx.IMPACT, Fx.BLOOD, new Vec3d(p.posX, p.posY + 1.0, p.posZ), Vec3d.ZERO, 1.0, 0.0, 6);
                this.announce("The tether snaps!", TextFormatting.GRAY);
                this.tether = null;
                this.end();
                return;
            }
            this.fx(Fx.BEAM, Fx.BLOOD, this.chest(), new Vec3d(p.posX, p.posY + 1.0, p.posZ), 0.5, 0.0, 10);
            EntityPlayer q = p;
            if (this.strike(x -> x == q, 0.3f, 0.0, 0.0, false) > 0) {
                this.heal(this.dmg(0.3f) * 2.0f);
                this.particles(EnumParticleTypes.REDSTONE, this.posX, this.posY + 1.8, this.posZ, 12, 0.4, 0.0);
            }
        }
        if (this.moveT >= 66) {
            this.tether = null;
            this.end();
        }
    }

    /** Blood wells up under every player (and more in Frenzy), then burns for 4 s. */
    private void pools(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_RAISE, 20);
            this.snd("minecraft:block.lava.ambient", 1.4f, 0.6f);
            List<Vec3d> at = new ArrayList<>();
            for (EntityPlayer p : this.playersNear(24.0)) {
                at.add(this.ground(p.posX, p.posY, p.posZ));
            }
            int extra = this.phase >= 2 ? 3 : 1;
            for (int i = 0; i < extra; ++i) {
                double a = this.rand.nextDouble() * Math.PI * 2.0, r = 3.0 + this.rand.nextDouble() * 7.0;
                at.add(this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r));
            }
            for (Vec3d g : at) {
                this.telegraphAt(Fx.BLOOD, g, 2.6, 20);
                this.later(20, () -> {
                    this.fx(Fx.FIELD, Fx.BLOOD, g.addVector(0.0, 0.05, 0.0), Vec3d.ZERO, 2.6, 0.0, 80);
                    Fx.sound(this.world, g.x, g.y, g.z, "minecraft:block.lava.pop", 1.2f, 0.6f);
                });
                for (int k = 1; k <= 4; ++k) {
                    this.later(20 + k * 20, () -> this.bite(p -> nearPoint(p, g, 2.6), 0.35f, 0.0, 0.0, false));
                }
            }
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    /** A swarm of bats sweeps over each player's marked spot: blinding. */
    private void bats(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_RAISE, 14);
            this.snd("minecraft:entity.bat.takeoff", 2.0f, 0.6f);
            for (EntityPlayer p : this.playersNear(22.0)) {
                Vec3d g = this.ground(p.posX + p.motionX * 6.0, p.posY, p.posZ + p.motionZ * 6.0);
                this.telegraphAt(Fx.SHADOW, g, 2.0, 14);
                this.later(14, () -> {
                    this.fx(Fx.DASH, Fx.SHADOW, this.chest(), g.addVector(0.0, 1.0, 0.0), 0.0, 0.0, 6);
                    this.particles(EnumParticleTypes.SMOKE_LARGE, g.x, g.y + 1.0, g.z, 20, 0.8, 0.05);
                    Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.bat.hurt", 1.6f, 0.7f);
                    this.bite(q -> nearPoint(q, g, 2.0), 0.6f, 0.3, 0.2, false);
                    for (EntityPlayer q : this.playersNear(30.0)) {
                        if (nearPoint(q, g, 2.0)) {
                            q.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 40, 0));
                        }
                    }
                });
            }
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    /** Steps through the shadows behind the target and rakes it. */
    private void step(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_KNEEL, 8);
            this.particles(EnumParticleTypes.SMOKE_LARGE, this.posX, this.posY + 1.2, this.posZ, 30, 0.5, 0.05);
            this.snd("minecraft:entity.endermen.teleport", 1.2f, 0.6f);
        }
        if (this.moveT == 8) {
            Vec3d look = t.getLookVec();
            Vec3d back = new Vec3d(-look.x, 0.0, -look.z);
            back = back.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : back.normalize();
            BlockPos p = new BlockPos(t.posX + back.x * 2.0, t.posY, t.posZ + back.z * 2.0);
            if (this.world.isAirBlock(p) && this.world.isAirBlock(p.up()) && this.world.isAirBlock(p.up(2))) {
                this.setPositionAndUpdate(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            }
            this.face(t);
            this.particles(EnumParticleTypes.SMOKE_LARGE, this.posX, this.posY + 1.2, this.posZ, 30, 0.5, 0.05);
            this.playAnim(ANIM_WINDUP, 8);
            this.telegraphAt(Fx.BLOOD, this.getPositionVector().add(this.facing().scale(2.0)), 2.4, 8);
        }
        if (this.moveT == 16) {
            this.playAnim(ANIM_CLEAVE, 8);
            this.slashFx(Fx.BLOOD, false, 3.0);
            this.bite(p -> this.inCone(p, 4.0, 70.0), 1.1f, 0.9, 0.3, true);
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    /** Two quick claw swipes in front of her. */
    private void claw(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(ANIM_WINDUP, 10);
        }
        if (this.moveT == 10 || this.moveT == 18) {
            this.playAnim(this.moveT == 10 ? ANIM_CLEAVE : ANIM_BACKHAND, 8);
            this.slashFx(Fx.BLOOD, this.moveT == 18, 2.6);
            this.struck.clear();
            this.bite(p -> this.inCone(p, 3.8, 65.0), 0.8f, 0.5, 0.2, true);
        }
        if (this.moveT < 10) {
            this.face(t);
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    /** Blood Frenzy: a burst of blood around her, then every hit heals her. */
    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 40;
            this.playAnim(ANIM_KNEEL, 30);
            this.fx(Fx.M_VORTEX, Fx.BLOOD, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 6.0, 3.0, 40);
            this.telegraphAt(Fx.BLOOD, this.getPositionVector(), 7.0, 40);
            this.announce("The Crimson Matriarch enters a Blood Frenzy! Her hits now heal her.", TextFormatting.DARK_RED);
            this.snd("minecraft:entity.wither.ambient", 1.4f, 1.3f);
        }
        if (this.moveT == 40) {
            this.frenzy = true;
            this.playAnim(ANIM_SLAM, 12);
            Fx.at(this.world, Fx.v(Fx.NOVA, 1), Fx.BLOOD, this.posX, this.posY + 0.8, this.posZ, 7.0);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 20.0, 1.0f, 8);
            this.strike(p -> p.getDistance(this) < 7.0, 0.7f, 1.6, 0.5, true);
            this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.2);
        }
        if (this.moveT >= 52) {
            this.end();
            this.gap = 12;
        }
    }

    /** Crimson Rain (Frenzy): blood falls on random marks around the arena for 2 s. */
    private void rain(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_RAISE, 44);
            this.announce("Crimson Rain!", TextFormatting.DARK_RED);
            this.snd("minecraft:weather.rain.above", 2.0f, 0.5f);
        }
        if (this.moveT >= 4 && this.moveT <= 40 && this.moveT % 3 == 1) {
            List<EntityPlayer> ps = this.playersNear(24.0);
            Vec3d g;
            if (!ps.isEmpty() && this.rand.nextInt(3) == 0) {
                EntityPlayer p = ps.get(this.rand.nextInt(ps.size()));
                g = this.ground(p.posX, p.posY, p.posZ);
            } else {
                double a = this.rand.nextDouble() * Math.PI * 2.0, r = 2.0 + this.rand.nextDouble() * 12.0;
                g = this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r);
            }
            this.telegraphAt(Fx.BLOOD, g, 2.2, 14);
            this.later(14, () -> {
                this.fx(Fx.PILLAR, Fx.BLOOD, g, Vec3d.ZERO, 1.2, 0.0, 8);
                this.bite(p -> nearPoint(p, g, 2.2), 0.6f, 0.2, 0.3, false);
            });
        }
        if (this.moveT >= 60) {
            this.end();
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("CmFrenzy", this.frenzy);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.frenzy = tag.getBoolean("CmFrenzy");
    }
}
