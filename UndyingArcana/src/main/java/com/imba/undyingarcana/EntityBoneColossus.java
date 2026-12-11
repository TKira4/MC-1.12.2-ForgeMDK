/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

public class EntityBoneColossus
extends EntityLSBoss {
    private static final int SLAM = 0;
    private static final int BONE_LINE = 1;
    private static final int VOLLEY = 2;
    private static final int BOULDER = 3;
    private static final int SHIELD = 4;
    private static final int CHARGE = 5;
    private static final int QUAKE = 6;
    private static final int SHIFT = 7;
    private int invulnUntil = -1;
    private int nextShield = 200;
    private float shieldTaken;

    public EntityBoneColossus(World world) {
        super(world, BossInfo.Color.WHITE);
        this.setSize(1.4f, 4.2f);
    }

    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    protected String bossId() {
        return "bone_colossus";
    }

    @Override
    protected double baseHealth() {
        return 450.0;
    }

    @Override
    protected double baseDamage() {
        return 15.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.22;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source != DamageSource.OUT_OF_WORLD && !this.world.isRemote) {
            if (this.age < this.invulnUntil) {
                if (amount > 0.0f && this.ticksExisted % 4 == 0) {
                    Fx.at(this.world, 23, 0, this.posX, this.posY + 2.4, this.posZ, 1.4);
                }
                return false;
            }
            if (this.move == 4 && amount > 0.0f) {
                this.shieldTaken += amount;
                amount *= 0.2f;
                this.particles(EnumParticleTypes.CRIT, this.posX, this.posY + 2.5, this.posZ, 10, 0.8, 0.1);
            }
        }
        return super.attackEntityFrom(source, amount);
    }

    private Vec3d feet() {
        return this.ground(this.posX, this.posY, this.posZ);
    }

    private static Vec3d turn(Vec3d f, double deg) {
        double a = Math.toRadians(deg);
        double c = Math.cos(a);
        double s = Math.sin(a);
        return new Vec3d(f.x * c - f.z * s, 0.0, f.x * s + f.z * c);
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        float hp = this.getHealth() / this.getMaxHealth();
        int want = hp < 0.33f ? 3 : (hp < 0.66f ? 2 : 1);
        if (want > this.phase && this.move != 7 && this.move != 4) {
            this.phase = want;
            this.start(7, target);
        }
        this.tickMoves(target);
        if (this.phase >= 3 && this.age % 8 == 0) {
            this.particles(EnumParticleTypes.CRIT, this.posX, this.posY + 3.6, this.posZ, 3, 0.6, 0.02);
        }
    }

    @Override
    protected boolean anchored() {
        return this.move != 5 || this.moveT < 20 || this.moveT > 27;
    }

    @Override
    protected boolean remembered(int m) {
        return m != 7;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 44 : (this.phase == 2 ? 34 : 24)) + this.rand.nextInt(14);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        ArrayList<Integer> pool = new ArrayList<Integer>();
        EntityBoneColossus.weigh(pool, 0, d < 8.0 ? 4 : 1);
        EntityBoneColossus.weigh(pool, 1, d > 4.0 ? 3 : 1);
        EntityBoneColossus.weigh(pool, 2, d > 8.0 ? 3 : 1);
        EntityBoneColossus.weigh(pool, 3, d > 6.0 ? 3 : 1);
        if (this.age >= this.nextShield) {
            EntityBoneColossus.weigh(pool, 4, 2);
        }
        if (this.phase >= 2) {
            EntityBoneColossus.weigh(pool, 5, d > 6.0 ? 3 : 1);
            EntityBoneColossus.weigh(pool, 6, d < 10.0 ? 2 : 1);
        }
        return this.choose(pool);
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case 0: {
                this.slam(t);
                break;
            }
            case 1: {
                this.boneLine(t);
                break;
            }
            case 2: {
                this.volley(t);
                break;
            }
            case 3: {
                this.boulder(t);
                break;
            }
            case 4: {
                this.shield(t);
                break;
            }
            case 5: {
                this.charge(t);
                break;
            }
            case 6: {
                this.quake(t);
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

    private void slam(EntityLivingBase t) {
        int k;
        double spread;
        int wind = 16;
        int n = this.phase >= 3 ? 5 : 3;
        double d2 = spread = this.phase >= 3 ? 18.0 : 24.0;
        if (this.moveT == 1) {
            this.face(t);
            if (!MobAnim.play(this, "boss.colossus.slam")) {
                this.playAnim(1, 16);
            }
            for (k = 0; k < n; ++k) {
                Vec3d d = EntityBoneColossus.turn(this.facing(), ((double)k - (double)(n - 1) / 2.0) * spread);
                for (int i = 1; i <= 3; ++i) {
                    this.telegraphAt(5, this.ground(this.posX + d.x * (double)i * 2.8, this.posY, this.posZ + d.z * (double)i * 2.8), 0.9, 16);
                }
            }
            this.snd("minecraft:entity.skeleton.ambient", 1.5f, 0.3f);
        }
        if (this.moveT == 16) {
            if (MobAnim.playing(this) == null) {
                this.playAnim(4, 16);
            }
            this.mark = this.feet();
            for (k = 0; k < n; ++k) {
                Vec3d d = EntityBoneColossus.turn(this.facing(), ((double)k - (double)(n - 1) / 2.0) * spread);
                this.fx(32, 5, this.mark.addVector(0.0, 0.05, 0.0).add(d), d, 10.0, 0.0, 40);
                this.strike(p -> EntityBoneColossus.nearLine(p, this.mark, d, 10.0, 1.1), 0.9f, 0.3, 0.75, true);
            }
            Vec3d f = this.facing();
            Fx.at(this.world, Fx.v(5, 4), 5, this.posX + f.x * 2.0, this.mark.y + 0.3, this.posZ + f.z * 2.0, 2.0);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 16.0, 1.0f, 8);
            this.snd("minecraft:entity.generic.explode", 1.4f, 0.5f);
        }
        if (this.phase >= 2 && this.moveT == 26) {
            this.struck.clear();
            for (k = 0; k < n; ++k) {
                Vec3d d = EntityBoneColossus.turn(this.facing(), ((double)k - (double)(n - 1) / 2.0) * spread);
                this.fx(16, 4, this.mark.add(d), d, 0.0, 9.0, 10);
                this.strike(p -> EntityBoneColossus.nearLine(p, this.mark, d, 10.0, 1.0), 0.55f, 0.2, 0.6, true);
            }
            this.snd("minecraft:entity.zombie.break_door_wood", 1.2f, 0.5f);
        }
        if (this.moveT >= 50) {
            this.end();
        }
    }

    private void boneLine(EntityLivingBase t) {
        int lines;
        int n = lines = this.phase >= 2 ? 3 : 1;
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(1, 12);
            for (int k = 0; k < lines; ++k) {
                Vec3d d = EntityBoneColossus.turn(this.facing(), ((double)k - (double)(lines - 1) / 2.0) * 25.0);
                Vec3d g = this.ground(this.posX + d.x * 7.5, this.posY, this.posZ + d.z * 7.5);
                this.fx(12, 4, g.addVector(0.0, 0.08, 0.0), Vec3d.ZERO, 1.2, 0.0, 12);
            }
            this.snd("minecraft:entity.skeleton.ambient", 1.5f, 0.4f);
        }
        if (this.moveT == 12) {
            this.playAnim(4, 12);
            Vec3d f = this.facing();
            this.mark = this.ground(this.posX + f.x * 1.5, this.posY, this.posZ + f.z * 1.5);
            for (int k = 0; k < lines; ++k) {
                this.fx(16, 4, this.mark, EntityBoneColossus.turn(f, ((double)k - (double)(lines - 1) / 2.0) * 25.0), 0.0, 14.0, 14);
            }
            Fx.shake(this.world, this.mark.x, this.mark.y, this.mark.z, 10.0, 0.6f, 5);
            this.snd("minecraft:entity.zombie.break_door_wood", 1.3f, 0.5f);
        }
        if (this.moveT > 12 && this.moveT <= 26) {
            double reach = this.moveT - 12;
            Vec3d f = this.facing();
            this.strike(p -> {
                for (int k = 0; k < lines; ++k) {
                    if (!EntityBoneColossus.nearLine(p, this.mark, EntityBoneColossus.turn(f, ((double)k - (double)(lines - 1) / 2.0) * 25.0), reach, 1.3)) continue;
                    return true;
                }
                return false;
            }, 0.7f, 0.2, 0.75, true);
        }
        if (this.moveT >= 40) {
            this.end();
        }
    }

    private void volley(EntityLivingBase t) {
        int volleys = this.phase >= 3 ? 3 : 2;
        for (int v = 0; v < volleys; ++v) {
            int fire = 12 + v * 10;
            if (this.moveT == fire - 8) {
                this.face(t);
                this.playAnim(1, 8);
                this.snd("minecraft:entity.skeleton.ambient", 1.2f, 0.6f);
            }
            if (this.moveT != fire) continue;
            this.face(t);
            this.playAnim(2, 8);
            this.shootFan(t, this.phase >= 2 ? 7 : 5);
        }
        if (this.moveT >= 12 + volleys * 10 + 12) {
            this.end();
        }
    }

    private void shootFan(EntityLivingBase target, int n) {
        double dx = target.posX - this.posX;
        double dz = target.posZ - this.posZ;
        double dy = target.posY + (double)target.height * 0.5 - (this.posY + 3.5);
        double base = Math.atan2(dz, dx);
        double flat = Math.sqrt(dx * dx + dz * dz);
        for (int i = -(n / 2); i <= n / 2; ++i) {
            double a = base + Math.toRadians(10.0 * (double)i);
            EntityTippedArrow arrow = new EntityTippedArrow(this.world, this);
            arrow.setPosition(arrow.posX, this.posY + 3.5, arrow.posZ);
            double vx = Math.cos(a) * flat;
            double vy = dy + flat * 0.12;
            double vz = Math.sin(a) * flat;
            arrow.shoot(vx, vy, vz, 1.8f, 0.0f);
            arrow.setDamage(this.dmg(0.25f));
            arrow.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
            this.world.spawnEntity(arrow);
        }
        this.snd("minecraft:entity.skeleton.shoot", 1.5f, 0.5f);
    }

    private void boulder(EntityLivingBase t) {
        int n = this.phase >= 3 ? 4 : (this.phase >= 2 ? 3 : 1);
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(10, 16);
            this.fx(33, 5, this.feet().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 2.5, 2.0, 16);
            this.snd("minecraft:block.stone.break", 1.5f, 0.5f);
        }
        if (this.moveT == 16) {
            this.playAnim(2, 10);
        }
        if (this.moveT >= 16 && (this.moveT - 16) % 5 == 0 && (this.moveT - 16) / 5 < n) {
            Vec3d g;
            int i = (this.moveT - 16) / 5;
            List<EntityPlayer> ps = this.playersNear(28.0);
            if (i == 0 || ps.isEmpty()) {
                g = this.ground(t.posX + t.motionX * 10.0, t.posY, t.posZ + t.motionZ * 10.0);
            } else {
                EntityPlayer p = ps.get(this.rand.nextInt(ps.size()));
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                double r = i % 2 == 0 ? 0.0 : 2.5 + this.rand.nextDouble() * 2.0;
                g = this.ground(p.posX + Math.cos(a) * r, p.posY, p.posZ + Math.sin(a) * r);
            }
            Vec3d at = g;
            Fx.send(this.world, 11, 5, at.x, at.y, at.z, 0.0, 0.0, 0.0, 2.8, 0.0, 30, -1);
            this.telegraphAt(5, at, 3.0, 30);
            this.snd("minecraft:entity.irongolem.attack", 1.4f, 0.5f);
            this.later(30, () -> {
                Fx.at(this.world, Fx.v(5, 2), 5, at.x, at.y + 0.3, at.z, 1.8);
                Fx.shake(this.world, at.x, at.y, at.z, 14.0, 0.9f, 8);
                Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.generic.explode", 1.4f, 0.6f);
                this.strike(p -> EntityBoneColossus.nearPoint(p, at, 3.0), 0.85f, 0.8, 0.5, false);
                if (this.phase >= 3) {
                    this.fx(16, 4, at, Vec3d.ZERO, 2.5, 0.0, 8);
                }
            });
        }
        if (this.moveT >= 16 + n * 5 + 20) {
            this.end();
        }
    }

    private void shield(EntityLivingBase t) {
        int len = 90;
        float need = this.getMaxHealth() * 0.12f;
        if (this.moveT == 1) {
            this.shieldTaken = 0.0f;
            this.nextShield = this.age + 500;
            this.playAnim(9, 90);
            this.fx(34, 0, this.getPositionVector(), Vec3d.ZERO, 2.8, 0.0, 90);
            this.ring(EnumParticleTypes.CRIT, 1.5, 1.0, 20);
            this.ring(EnumParticleTypes.CRIT, 1.5, 2.5, 20);
            this.snd("minecraft:item.shield.block", 2.0f, 0.5f);
            this.announce("The Bone Colossus raises its bone shield - break it!", TextFormatting.GRAY);
        }
        if (this.moveT % 20 == 0) {
            int pct = (int)Math.min(100.0f, this.shieldTaken * 100.0f / need);
            for (EntityPlayer p2 : this.playersNear(40.0)) {
                p2.sendStatusMessage(new TextComponentString("\u00a77Bone Shield: \u00a7f" + pct + "% cracked \u00a78(" + (90 - this.moveT) / 20 + "s)"), true);
            }
        }
        if (this.shieldTaken >= need) {
            this.announce("The bone shield shatters!", TextFormatting.GOLD);
            Fx.at(this.world, Fx.v(3, 4), 0, this.posX, this.posY + 2.0, this.posZ, 3.0);
            this.particles(EnumParticleTypes.CRIT, this.posX, this.posY + 2.0, this.posZ, 40, 1.2, 0.3);
            this.snd("minecraft:entity.wither.break_block", 1.4f, 1.0f);
            this.playAnim(0, 1);
            this.end();
            this.gap = 60;
            this.addPosture(null, 3);
            return;
        }
        if (this.moveT >= 90) {
            this.playAnim(4, 12);
            Vec3d g = this.feet();
            this.fx(16, 4, g, Vec3d.ZERO, 4.0, 0.0, 10);
            Fx.at(this.world, Fx.v(3, 1), 0, this.posX, this.posY + 1.0, this.posZ, 4.0);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 16.0, 1.0f, 8);
            this.snd("minecraft:entity.zombie.break_door_wood", 1.6f, 0.4f);
            this.strike(p -> p.getDistance(this) < 6.0f, 0.7f, 1.6, 0.6, true);
            this.heal(this.getMaxHealth() * 0.04f);
            this.end();
        }
    }

    private void charge(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(6, 20);
            Vec3d f = this.facing();
            for (int i = 1; i <= 5; ++i) {
                this.telegraphAt(5, this.ground(this.posX + f.x * (double)i * 2.4, this.posY, this.posZ + f.z * (double)i * 2.4), 1.2, 20);
            }
            this.snd("minecraft:entity.enderdragon.growl", 0.8f, 0.5f);
        }
        if (this.moveT < 20) {
            if (this.moveT < 12) {
                this.face(t);
            }
            if (this.moveT % 3 == 0) {
                this.particles(EnumParticleTypes.EXPLOSION_NORMAL, this.posX, this.posY + 0.2, this.posZ, 4, 0.7, 0.02);
            }
            return;
        }
        if (this.moveT == 20) {
            this.playAnim(7, 12);
            this.dashDir = this.facing();
            this.snd("minecraft:entity.enderdragon.flap", 1.6f, 0.5f);
        }
        if (this.moveT <= 27) {
            Vec3d from = this.getPositionVector();
            this.move(MoverType.SELF, this.dashDir.x * 1.4, 0.0, this.dashDir.z * 1.4);
            Vec3d to = this.getPositionVector();
            this.fx(9, 5, from.addVector(0.0, 1.6, 0.0), to.addVector(0.0, 1.6, 0.0), 0.0, 0.0, 4);
            this.strike(p -> EntityBoneColossus.nearLine(p, from, this.dashDir, from.distanceTo(to) + 0.5, 1.7), 0.9f, 1.4, 0.4, true);
            return;
        }
        if (this.moveT == 28) {
            this.motionZ = 0.0;
            this.motionX = 0.0;
            this.playAnim(4, 12);
            Vec3d g = this.feet();
            this.fx(2, 5, g.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 3.8, 0.0, 8);
            this.fx(16, 4, g, Vec3d.ZERO, 2.5, 0.0, 8);
            Fx.at(this.world, 5, 5, g.x, g.y + 0.3, g.z, 1.8);
            Fx.shake(this.world, g.x, g.y, g.z, 14.0, 1.0f, 8);
            this.snd("minecraft:entity.generic.explode", 1.3f, 0.6f);
            this.struck.clear();
            this.strike(p -> EntityBoneColossus.nearPoint(p, g, 3.8), 0.7f, 1.0, 0.6, true);
        }
        if (this.moveT >= 52) {
            this.end();
        }
    }

    private void quake(EntityLivingBase t) {
        int rings;
        int wind = 18;
        int step = 6;
        int n = rings = this.phase >= 3 ? 5 : 4;
        if (this.moveT == 1) {
            this.playAnim(10, 18);
            this.telegraphAt(5, this.feet(), 3.0, 18);
            this.fx(33, 5, this.feet().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 4.0, 2.0, 18);
            this.snd("minecraft:block.stone.break", 2.0f, 0.4f);
        }
        if (this.moveT == 18) {
            this.playAnim(4, 16);
            this.mark = this.feet();
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 24.0, 1.1f, 12);
            this.snd("minecraft:entity.generic.explode", 1.5f, 0.4f);
        }
        for (int k = 0; k < rings; ++k) {
            if (this.moveT != 18 + k * 6) continue;
            double r = 3 + k * 3;
            this.fx(16, k % 2 == 0 ? 4 : 5, this.mark, Vec3d.ZERO, r, 0.0, 8);
            this.fx(2, 5, this.mark.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, r, 0.0, 4);
            Fx.sound(this.world, this.mark.x, this.mark.y, this.mark.z, "minecraft:entity.zombie.break_door_wood", 1.0f, 0.5f + (float)k * 0.08f);
            this.struck.clear();
            this.strike(p -> {
                double dx = p.posX - this.mark.x;
                double dz = p.posZ - this.mark.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                return d >= r - 1.4 && d <= r + 1.0 && p.onGround && p.posY - this.mark.y < 1.2;
            }, 0.7f, 0.5, 0.7, true);
        }
        if (this.moveT >= 18 + rings * 6 + 16) {
            this.end();
        }
    }

    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 34;
            this.playAnim(9, 22);
            this.fx(34, 0, this.getPositionVector(), Vec3d.ZERO, 3.0, 0.0, 34);
            this.fx(33, 5, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 6.0, 3.0, 34);
            this.snd("minecraft:entity.wither.ambient", 1.6f, 0.4f);
            this.announce(this.phase >= 3 ? "The Bone Colossus becomes a storm of bone!" : "The Bone Colossus tears itself free of the sand!", TextFormatting.GRAY);
        }
        if (this.moveT == 22) {
            this.playAnim(10, 12);
        }
        if (this.moveT == 34) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 1), 5, this.posX, this.posY + 1.0, this.posZ, 6.0);
            this.fx(2, 0, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 8.0, 0.0, 10);
            this.fx(16, 4, this.getPositionVector(), Vec3d.ZERO, 4.0, 0.0, 8);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 22.0, 1.3f, 12);
            this.snd("minecraft:entity.generic.explode", 1.8f, 0.4f);
            this.strike(p -> p.getDistance(this) < 7.0f, 0.6f, 1.7, 0.6, true);
            this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * (this.phase >= 3 ? 1.3 : 1.15));
            if (this.phase >= 3) {
                this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue() * 1.15);
            }
        }
        if (this.moveT >= 46) {
            this.end();
            this.gap = 14;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("ColossusInvuln", this.invulnUntil);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.invulnUntil = tag.hasKey("ColossusInvuln") ? tag.getInteger("ColossusInvuln") : -1;
    }
}

