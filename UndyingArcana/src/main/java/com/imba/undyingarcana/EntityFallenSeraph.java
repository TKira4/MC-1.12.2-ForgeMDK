package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

/**
 * The Fallen Seraph: a day boss of the plains and deserts. Judgement pillars in a checkerboard, a sweeping beam,
 * an aegis that only a posture break gets through, consecrated ground and two flying swords; at half health its
 * wings open and Final Judgement strikes everyone outside three circles of light.
 */
public class EntityFallenSeraph extends EntityLSBoss {
    static final int GRID = 0, SWEEP = 1, AEGIS = 2, CONSECRATE = 3, SWORDS = 4, SMITE = 5, SHIFT = 6, JUDGEMENT = 7;
    private int invulnUntil = -1;
    private int aegisUntil = -1;
    private int aegisReady;
    private final List<Vec3d> shelters = new ArrayList<>();

    public EntityFallenSeraph(World world) {
        super(world, BossInfo.Color.YELLOW);
        this.setSize(0.9f, 3.1f);
    }

    @Override
    protected String bossId() {
        return "fallen_seraph";
    }

    @Override
    protected double baseHealth() {
        return 440.0;
    }

    @Override
    protected double baseDamage() {
        return 14.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.25;
    }

    /** The one boss of the day: it walks in sunlight on open ground (no darkness needed). */
    @Override
    public boolean getCanSpawnHere() {
        net.minecraft.util.math.BlockPos p = new net.minecraft.util.math.BlockPos(this);
        return this.world.isDaytime() && this.world.canSeeSky(p) && this.world.getBlockState(p.down()).isFullBlock()
                && this.rand.nextInt(40) == 0 && this.world.getEntitiesWithinAABB(EntityLSBoss.class, this.getEntityBoundingBox().grow(128.0)).isEmpty()
                && this.world.getCollisionBoxes(this, this.getEntityBoundingBox()).isEmpty();
    }

    public boolean aegisUp() {
        return this.age < this.aegisUntil && !this.isStunned();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            return false;
        }
        if (this.aegisUp() && source != DamageSource.OUT_OF_WORLD) {
            // the aegis turns most of a blow aside until a posture break shatters it
            amount *= 0.2f;
            if (!this.world.isRemote && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, Fx.v(Fx.FLASH, 3), Fx.HOLY, this.posX, this.posY + 1.8, this.posZ, 1.4);
            }
        }
        return super.attackEntityFrom(source, amount);
    }

    private Vec3d halo() {
        return new Vec3d(this.posX, this.posY + 2.6, this.posZ);
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.age % 12 == 0) {
            this.particles(EnumParticleTypes.END_ROD, this.posX, this.posY + 3.2, this.posZ, 2, 0.4, 0.01);
        }
        if (this.age < this.aegisUntil && this.isStunned()) {
            // a posture break shatters the aegis at once
            this.aegisUntil = this.age;
            this.announce("The Seraph's aegis shatters!", TextFormatting.GOLD);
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
        weigh(pool, SMITE, d < 4.5 ? 4 : 0);
        weigh(pool, GRID, 3);
        weigh(pool, SWEEP, d < 12.0 ? 2 : 1);
        weigh(pool, CONSECRATE, d < 6.0 ? 2 : 1);
        weigh(pool, SWORDS, d > 5.0 ? 2 : 1);
        if (this.age >= this.aegisReady && this.age >= this.aegisUntil) {
            weigh(pool, AEGIS, 1);
        }
        if (this.phase >= 2) {
            weigh(pool, JUDGEMENT, 1);
        }
        return this.choose(pool);
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case GRID:
                this.grid(t);
                break;
            case SWEEP:
                this.sweep(t);
                break;
            case AEGIS:
                this.aegis(t);
                break;
            case CONSECRATE:
                this.consecrate(t);
                break;
            case SWORDS:
                this.swords(t);
                break;
            case SMITE:
                this.smite(t);
                break;
            case SHIFT:
                this.shift(t);
                break;
            case JUDGEMENT:
                this.judgement(t);
                break;
            default:
                this.end();
        }
    }

    private void pillar(Vec3d g, double r, float mult) {
        this.fx(Fx.v(Fx.PILLAR, 1), Fx.HOLY, g, Vec3d.ZERO, r * 0.7, 0.0, 10);
        Fx.sound(this.world, g.x, g.y, g.z, "minecraft:block.beacon.power_select", 1.0f, 1.6f);
        this.strike(p -> nearPoint(p, g, r), mult, 0.3, 0.3, false);
    }

    /** Pillars of light in a 3x3 (phase 2: 5x5) checkerboard around the target, in two waves. */
    private void grid(EntityLivingBase t) {
        int n = this.phase >= 2 ? 2 : 1;
        if (this.moveT == 1) {
            this.playAnim(ANIM_RAISE, 34);
            this.mark = this.ground(t.posX, t.posY, t.posZ);
            this.snd("minecraft:block.beacon.activate", 1.4f, 1.3f);
        }
        if (this.moveT == 2 || this.moveT == 18) {
            int wave = this.moveT == 2 ? 0 : 1;
            for (int i = -n; i <= n; ++i) {
                for (int j = -n; j <= n; ++j) {
                    if (((i + j) & 1) != wave) {
                        continue;
                    }
                    Vec3d g = this.ground(this.mark.x + i * 3.6, this.mark.y, this.mark.z + j * 3.6);
                    this.telegraphAt(Fx.HOLY, g, 1.8, 16);
                    this.later(16, () -> this.pillar(g, 1.9, 0.7f));
                }
            }
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    /** A beam from the halo sweeps a 120 degree arc in front of it. */
    private void sweep(EntityLivingBase t) {
        double arc = Math.toRadians(120.0);
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(ANIM_CHANNEL, 40);
            Vec3d f = this.facing();
            for (double a : new double[]{-arc / 2.0, arc / 2.0}) {
                Vec3d d = new Vec3d(f.x * Math.cos(a) - f.z * Math.sin(a), 0.0, f.x * Math.sin(a) + f.z * Math.cos(a));
                for (int i = 1; i <= 4; ++i) {
                    this.telegraphAt(Fx.HOLY, this.ground(this.posX + d.x * i * 3.2, this.posY, this.posZ + d.z * i * 3.2), 0.8, 16);
                }
            }
            this.snd("minecraft:block.beacon.ambient", 2.0f, 1.8f);
        }
        if (this.moveT >= 16 && this.moveT <= 36) {
            double u = (this.moveT - 16) / 20.0;
            double a = -arc / 2.0 + arc * u;
            Vec3d f = this.facing();
            Vec3d d = new Vec3d(f.x * Math.cos(a) - f.z * Math.sin(a), 0.0, f.x * Math.sin(a) + f.z * Math.cos(a));
            Vec3d base = this.getPositionVector();
            if (this.moveT % 2 == 0) {
                this.fx(Fx.BEAM, Fx.HOLY, this.halo(), this.ground(this.posX + d.x * 14.0, this.posY, this.posZ + d.z * 14.0), 0.8, 0.0, 3);
            }
            this.strike(p -> nearLine(p, base, d, 14.0, 1.0), 0.9f, 0.6, 0.2, true);
        }
        if (this.moveT >= 46) {
            this.end();
        }
    }

    /** Raises an aegis for 6 s: blows lose 80% until its posture breaks. */
    private void aegis(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_CHANNEL, 16);
            this.telegraphAt(Fx.HOLY, this.getPositionVector(), 3.0, 16);
            this.snd("minecraft:block.enchantment_table.use", 1.4f, 0.8f);
        }
        if (this.moveT == 16) {
            this.playAnim(ANIM_RAISE, 10);
            this.aegisUntil = this.age + 120;
            this.aegisReady = this.age + 360;
            Fx.send(this.world, Fx.M_DOME, Fx.HOLY, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 2.2, 0.0, 120, this.getEntityId());
            this.announce("The Fallen Seraph raises its aegis! Break its posture!", TextFormatting.YELLOW);
        }
        if (this.moveT >= 28) {
            this.end();
        }
    }

    /** Consecrated ground around it burns for 4 s. */
    private void consecrate(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_KNEEL, 16);
            this.telegraphAt(Fx.HOLY, this.getPositionVector(), 6.0, 16);
            this.snd("minecraft:block.beacon.power_select", 1.4f, 0.8f);
        }
        if (this.moveT == 16) {
            this.playAnim(ANIM_SLAM, 10);
            Vec3d c = this.getPositionVector();
            this.fx(Fx.FIELD, Fx.HOLY, c.addVector(0.0, 0.05, 0.0), Vec3d.ZERO, 6.0, 0.0, 80);
            Fx.at(this.world, Fx.NOVA, Fx.HOLY, c.x, c.y + 0.5, c.z, 6.0);
            this.strike(p -> nearPoint(p, c, 6.0), 0.5f, 1.0, 0.3, true);
            for (int k = 1; k <= 8; ++k) {
                this.later(k * 10, () -> this.strike(p -> nearPoint(p, c, 6.0), 0.2f, 0.0, 0.0, false));
            }
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    /** Two flying swords, three dives each at a random player. */
    private void swords(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_RAISE, 14);
            for (int s = 0; s < 2; ++s) {
                Vec3d side = new Vec3d(-this.facing().z, 0.0, this.facing().x).scale(s == 0 ? 1.6 : -1.6);
                this.fx(Fx.M_SWORD, Fx.HOLY, this.halo().add(side), Vec3d.ZERO, 1.0, 0.0, 70);
            }
            this.snd("minecraft:item.armor.equip_gold", 1.6f, 0.8f);
        }
        if (this.moveT == 12 || this.moveT == 32 || this.moveT == 52) {
            List<EntityPlayer> ps = this.playersNear(24.0);
            for (int s = 0; s < 2 && !ps.isEmpty(); ++s) {
                EntityPlayer p = ps.get(this.rand.nextInt(ps.size()));
                Vec3d from = this.halo().add(new Vec3d(-this.facing().z, 0.0, this.facing().x).scale(s == 0 ? 1.6 : -1.6));
                Vec3d g = this.ground(p.posX, p.posY, p.posZ);
                Vec3d dir = new Vec3d(g.x - from.x, 0.0, g.z - from.z);
                double len = dir.lengthVector();
                Vec3d d = len < 0.01 ? this.facing() : dir.scale(1.0 / len);
                Vec3d base = new Vec3d(from.x, g.y, from.z);
                for (int i = 1; i <= 4; ++i) {
                    this.telegraphAt(Fx.HOLY, this.ground(from.x + d.x * len * i / 4.0, g.y, from.z + d.z * len * i / 4.0), 0.8, 12);
                }
                this.later(12, () -> {
                    this.fx(Fx.DASH, Fx.HOLY, from, g.addVector(0.0, 1.0, 0.0), 0.0, 0.0, 6);
                    Fx.at(this.world, Fx.IMPACT, Fx.HOLY, g.x, g.y + 0.5, g.z, 1.2);
                    this.strike(q -> nearLine(q, base, d, len + 1.0, 1.1), 0.6f, 0.6, 0.3, false);
                });
            }
        }
        if (this.moveT >= 70) {
            this.end();
        }
    }

    /** An overhead blow in front of it. */
    private void smite(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(ANIM_WINDUP, 12);
            this.telegraphAt(Fx.HOLY, this.getPositionVector().add(this.facing().scale(2.2)), 2.4, 12);
        }
        if (this.moveT == 12) {
            this.playAnim(ANIM_SLAM, 10);
            this.slashFx(Fx.HOLY, false, 3.0);
            Vec3d c = this.getPositionVector().add(this.facing().scale(2.2));
            Fx.at(this.world, Fx.v(Fx.IMPACT, 1), Fx.HOLY, c.x, c.y + 0.3, c.z, 1.6);
            this.strike(p -> this.inCone(p, 4.2, 60.0) || nearPoint(p, c, 2.4), 1.1f, 0.9, 0.4, true);
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    /** Its wings open: a wave of light, and Final Judgement joins its moves. */
    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 40;
            this.playAnim(ANIM_RAISE, 36);
            this.fx(Fx.v(Fx.PILLAR, 1), Fx.HOLY, this.getPositionVector(), Vec3d.ZERO, 3.0, 0.0, 40);
            this.telegraphAt(Fx.HOLY, this.getPositionVector(), 6.5, 40);
            this.announce("The Fallen Seraph spreads its wings!", TextFormatting.YELLOW);
            this.snd("minecraft:entity.enderdragon.growl", 1.0f, 1.8f);
        }
        if (this.moveT == 40) {
            this.playAnim(ANIM_SLAM, 12);
            Fx.at(this.world, Fx.v(Fx.NOVA, 1), Fx.HOLY, this.posX, this.posY + 0.8, this.posZ, 6.5);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 20.0, 1.0f, 8);
            this.strike(p -> p.getDistance(this) < 6.5, 0.7f, 1.6, 0.5, true);
        }
        if (this.moveT >= 52) {
            this.end();
            this.gap = 16;
        }
    }

    /** Final Judgement (wings open): three circles of light; after 2.5 s everyone outside them is struck hard. */
    private void judgement(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_CHANNEL, 50);
            this.shelters.clear();
            for (int i = 0; i < 3; ++i) {
                double a = this.rand.nextDouble() * Math.PI * 2.0, r = 5.0 + this.rand.nextDouble() * 6.0;
                this.shelters.add(this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r));
            }
            for (Vec3d g : this.shelters) {
                this.fx(Fx.FIELD, Fx.HEALING, g.addVector(0.0, 0.05, 0.0), Vec3d.ZERO, 2.4, 0.0, 50);
                this.fx(Fx.v(Fx.PILLAR, 1), Fx.HEALING, g, Vec3d.ZERO, 1.2, 0.0, 50);
            }
            this.telegraphAt(Fx.HOLY, this.getPositionVector(), 20.0, 50);
            this.announce("FINAL JUDGEMENT! Shelter in a circle of light!", TextFormatting.GOLD);
            this.snd("minecraft:block.beacon.activate", 2.0f, 0.6f);
        }
        if (this.moveT == 50) {
            this.playAnim(ANIM_SLAM, 14);
            Fx.sendFar(this.world, Fx.v(Fx.NOVA, 1), Fx.HOLY, this.posX, this.posY + 1.0, this.posZ, 0.0, 0.0, 0.0, 20.0, 0.0, 14, -1, 64.0);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 28.0, 1.4f, 12);
            this.snd("minecraft:entity.lightning.thunder", 2.0f, 1.4f);
            this.strike(p -> p.getDistance(this) < 24.0 && this.shelters.stream().noneMatch(g -> nearPoint(p, g, 2.6)), 1.6f, 0.8, 0.5, true);
        }
        if (this.moveT >= 66) {
            this.end();
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("SeraphAegis", this.aegisUntil);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.aegisUntil = tag.hasKey("SeraphAegis") ? tag.getInteger("SeraphAegis") : -1;
    }
}
