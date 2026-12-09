/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.CombatActive;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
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

public class EntityThunderWarden
extends EntityLSBoss {
    private static final int STOMP = 0;
    private static final int MARKS = 1;
    private static final int CHAIN = 2;
    private static final int SHIELD = 3;
    private static final int LANCE = 4;
    private static final int CHARGE = 5;
    private static final int STATIC = 6;
    private static final int TEMPEST = 7;
    private static final int SHIFT = 8;
    private int reflectUntil = -1;
    private int invulnUntil = -1;
    private int shieldReady;

    public EntityThunderWarden(World world) {
        super(world, BossInfo.Color.BLUE);
        this.setSize(1.2f, 3.5f);
    }

    @Override
    protected String bossId() {
        return "thunder_warden";
    }

    @Override
    protected double baseHealth() {
        return 420.0;
    }

    @Override
    protected double baseDamage() {
        return 14.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.24;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity src;
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            if (!this.world.isRemote && amount > 0.0f && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, Fx.v(23, 3), 3, this.posX, this.posY + 2.0, this.posZ, 1.4);
            }
            return false;
        }
        boolean hit = super.attackEntityFrom(source, amount);
        if (hit && this.age < this.reflectUntil && !this.world.isRemote && !"thorns".equals(source.getDamageType()) && !source.isMagicDamage() && (src = source.getImmediateSource()) instanceof EntityLivingBase && src == source.getTrueSource() && src != this) {
            src.attackEntityFrom(DamageSource.causeThornsDamage((Entity)this), amount * 0.5f);
            this.fx(15, 3, new Vec3d(this.posX, this.posY + 2.0, this.posZ), new Vec3d(src.posX, src.posY + 1.0, src.posZ), 0.8, 0.0, 4);
            this.particles(EnumParticleTypes.FIREWORKS_SPARK, src.posX, src.posY + 1.0, src.posZ, 15, 0.3, 0.1);
        }
        return hit;
    }

    private void boltAt(Vec3d g, double r, float mult) {
        this.fx(15, 3, g.addVector(this.rand.nextGaussian(), 14.0, this.rand.nextGaussian()), g, 1.3, 0.0, 6);
        Fx.at(this.world, 5, 3, g.x, g.y + 0.3, g.z, 1.4);
        Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.lightning.impact", 1.5f, 0.8f);
        this.strike(q -> EntityThunderWarden.nearPoint(q, g, r), mult, 0.3, 0.4, false);
    }

    private Vec3d hand() {
        return new Vec3d(this.posX, this.posY + 2.7, this.posZ).add(this.facing().scale(0.7));
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.age < this.reflectUntil) {
            if (this.age % 10 == 0) {
                this.particles(EnumParticleTypes.FIREWORKS_SPARK, this.posX, this.posY + 2.0, this.posZ, 6, 1.0, 0.05);
            }
            if (this.age % 20 == 0) {
                for (EntityPlayer p : this.playersNear(3.5)) {
                    this.fx(15, 3, new Vec3d(this.posX, this.posY + 2.0, this.posZ), new Vec3d(p.posX, p.posY + 1.0, p.posZ), 0.7, 0.0, 4);
                    EntityPlayer q = p;
                    CombatActive.runRawHit(() -> q.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)this, (Entity)this), this.dmg(0.25f)));
                }
            }
        } else if (this.age % 6 == 0 && this.phase >= 2) {
            this.particles(EnumParticleTypes.END_ROD, this.posX, this.posY + 3.3, this.posZ, 1, 0.4, 0.02);
        }
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        float hp = this.getHealth() / this.getMaxHealth();
        int want = hp < 0.33f ? 3 : (hp < 0.66f ? 2 : 1);
        if (want > this.phase && this.move != 8) {
            this.phase = want;
            this.start(8, target);
        }
        this.tickMoves(target);
    }

    @Override
    protected boolean anchored() {
        return this.move != 5 || this.moveT < 14;
    }

    @Override
    protected boolean remembered(int m) {
        return m != 8;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 34 : (this.phase == 2 ? 26 : 18)) + this.rand.nextInt(14);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        ArrayList<Integer> pool = new ArrayList<Integer>();
        EntityThunderWarden.weigh(pool, 0, d < 6.0 ? 4 : 1);
        EntityThunderWarden.weigh(pool, 1, 2);
        EntityThunderWarden.weigh(pool, 4, d > 4.0 ? 3 : 1);
        EntityThunderWarden.weigh(pool, 5, d > 6.0 ? 3 : 1);
        if (this.age >= this.shieldReady && this.age >= this.reflectUntil) {
            EntityThunderWarden.weigh(pool, 3, 1);
        }
        if (this.phase >= 2) {
            EntityThunderWarden.weigh(pool, 2, 2);
            EntityThunderWarden.weigh(pool, 6, 2);
        }
        if (this.phase >= 3) {
            EntityThunderWarden.weigh(pool, 7, 2);
        }
        return this.choose(pool);
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        switch (m) {
            case 0: {
                this.stomp(t);
                break;
            }
            case 1: {
                this.marks(t);
                break;
            }
            case 2: {
                this.chain(t);
                break;
            }
            case 3: {
                this.shield(t);
                break;
            }
            case 4: {
                this.lance(t);
                break;
            }
            case 5: {
                this.charge(t);
                break;
            }
            case 6: {
                this.staticField(t);
                break;
            }
            case 7: {
                this.tempest(t);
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

    private void stomp(EntityLivingBase t) {
        int charge = 16;
        int roll = 14;
        double rMax = 9.0;
        if (this.moveT == 1) {
            this.playAnim(1, 16);
            this.telegraphAt(3, this.getPositionVector(), 9.0, 16);
            this.snd("minecraft:entity.irongolem.hurt", 1.4f, 0.5f);
        }
        if (this.moveT == 16) {
            this.playAnim(4, 14);
            this.mark = this.getPositionVector();
            this.fx(2, 3, this.mark.addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 9.0, 0.0, 12);
            this.fx(32, 3, this.mark.addVector(0.0, 0.05, 0.0), this.facing(), 4.0, 0.0, 24);
            Fx.at(this.world, Fx.v(3, 1), 3, this.posX, this.posY + 0.5, this.posZ, 2.5);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 16.0, 1.0f, 8);
            this.snd("minecraft:entity.irongolem.attack", 2.0f, 0.5f);
            this.snd("minecraft:entity.lightning.thunder", 0.8f, 1.6f);
        }
        if (this.moveT > 16 && this.moveT <= 30) {
            double u = (double)(this.moveT - 16) / 14.0;
            double r = 9.0 * (1.0 - (1.0 - u) * (1.0 - u));
            double u0 = (double)(this.moveT - 1 - 16) / 14.0;
            double r0 = 9.0 * (1.0 - (1.0 - u0) * (1.0 - u0));
            this.strike(p -> {
                double d = Math.sqrt((p.posX - this.mark.x) * (p.posX - this.mark.x) + (p.posZ - this.mark.z) * (p.posZ - this.mark.z));
                return d >= r0 - 0.6 && d <= r + 0.6 && p.onGround && p.posY - this.mark.y < 1.2;
            }, 0.8f, 0.9, 0.45, true);
        }
        if (this.moveT == 30) {
            for (EntityPlayer p2 : this.playersNear(32.0)) {
                if (!this.struck.contains(p2.getEntityId())) continue;
                p2.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1));
            }
        }
        if (this.moveT >= 46) {
            this.end();
        }
    }

    private void marks(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 22);
            this.snd("minecraft:entity.lightning.thunder", 0.8f, 1.4f);
        }
        if (this.moveT == 4 || this.phase >= 2 && this.moveT == 20) {
            for (EntityPlayer p : this.playersNear(28.0)) {
                Vec3d g = this.ground(p.posX, p.posY, p.posZ);
                this.telegraphAt(3, g, 2.4, 16);
                this.later(16, () -> this.boltAt(g, 2.5, 0.8f));
            }
        }
        if (this.moveT >= 44) {
            this.end();
        }
    }

    private void chain(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 16);
            this.fx(33, 3, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 2.2, 2.0, 16);
            this.fx(36, 3, this.hand(), this.hand(), 0.6, 0.0, 16);
            this.snd("minecraft:entity.lightning.thunder", 0.7f, 1.8f);
        }
        if (this.moveT == 16) {
            EntityPlayer first;
            this.face(t);
            this.playAnim(7, 10);
            EntityPlayer entityPlayer = first = t instanceof EntityPlayer && this.playersNear(24.0).contains(t) ? (EntityPlayer)t : null;
            if (first == null) {
                List<EntityPlayer> ps = this.playersNear(24.0);
                EntityPlayer entityPlayer2 = first = ps.isEmpty() ? null : ps.get(0);
            }
            if (first != null) {
                this.chainHop(this.hand(), first, 2 + this.phase, 0.85f, new ArrayList<Integer>());
            }
        }
        if (this.moveT >= 42) {
            this.end();
        }
    }

    private void chainHop(Vec3d from, EntityPlayer p, int left, float mult, List<Integer> hit) {
        if (!p.isEntityAlive()) {
            return;
        }
        hit.add(p.getEntityId());
        Vec3d to = new Vec3d(p.posX, p.posY + 1.0, p.posZ);
        this.fx(15, 3, from, to, 1.1, 0.0, 5);
        Fx.at(this.world, Fx.v(10, 1), 3, to.x, to.y, to.z, 1.2);
        Fx.sound(this.world, to.x, to.y, to.z, "minecraft:entity.lightning.impact", 1.2f, 1.2f);
        EntityPlayer target = p;
        this.strike(q -> q == target, mult, 0.2, 0.25, false);
        if (left <= 1) {
            return;
        }
        EntityPlayer next = null;
        double best = 64.0;
        for (EntityPlayer q2 : this.playersNear(32.0)) {
            double d = q2.getDistanceSq(p);
            if (hit.contains(q2.getEntityId()) || !(d < best)) continue;
            best = d;
            next = q2;
        }
        if (next == null) {
            return;
        }
        EntityPlayer n = next;
        this.later(2, () -> this.chainHop(to, n, left - 1, mult * 0.85f, hit));
    }

    private void shield(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(3, 18);
            this.telegraphAt(3, this.getPositionVector(), 3.5, 18);
            this.snd("minecraft:block.enchantment_table.use", 1.4f, 1.6f);
        }
        if (this.moveT == 18) {
            this.playAnim(10, 10);
            this.reflectUntil = this.age + 100;
            this.shieldReady = this.age + 300;
            Fx.send(this.world, 34, 3, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 2.4, 0.0, 100, this.getEntityId());
            Fx.at(this.world, Fx.v(3, 4), 3, this.posX, this.posY + 1.5, this.posZ, 2.0);
            this.snd("minecraft:entity.lightning.thunder", 1.5f, 1.5f);
            this.announce("The Thunder Warden crackles with a storm shield! Stop hitting it!", TextFormatting.AQUA);
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    private void lance(EntityLivingBase t) {
        int aim = 18;
        double len = 18.0;
        if (this.moveT == 1) {
            this.playAnim(1, 18);
            this.snd("minecraft:entity.lightning.thunder", 0.6f, 2.0f);
        }
        if (this.moveT < 18 && this.moveT <= 10) {
            this.face(t);
        }
        if (this.moveT == 10) {
            for (Vec3d dir : this.lanceDirs()) {
                for (int i = 1; i <= 5; ++i) {
                    Vec3d g = this.ground(this.posX + dir.x * (double)i * 3.4, this.posY, this.posZ + dir.z * (double)i * 3.4);
                    this.telegraphAt(3, g, 0.9, 8);
                }
            }
        }
        if (this.moveT == 18) {
            this.playAnim(7, 12);
            Vec3d base = this.getPositionVector();
            for (Vec3d dir : this.lanceDirs()) {
                Vec3d from = this.hand();
                Vec3d to = from.add(dir.scale(18.0));
                this.fx(4, 3, from, to, 1.2, 0.0, 8);
                this.fx(15, 3, from, to, 1.0, 0.0, 5);
                Vec3d tip = this.ground(to.x, this.posY, to.z);
                Fx.at(this.world, Fx.v(5, 2), 3, tip.x, tip.y + 0.3, tip.z, 1.3);
                Vec3d d = dir;
                this.strike(p -> EntityThunderWarden.nearLine(p, base, d, 18.0, 1.4), 1.0f, 1.0, 0.3, true);
            }
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 14.0, 0.8f, 6);
            this.snd("minecraft:entity.lightning.impact", 1.8f, 0.7f);
        }
        if (this.moveT >= 40) {
            this.end();
        }
    }

    private List<Vec3d> lanceDirs() {
        ArrayList<Vec3d> out = new ArrayList<Vec3d>();
        Vec3d f = this.facing();
        out.add(f);
        if (this.phase >= 3) {
            for (double a : new double[]{-0.38, 0.38}) {
                out.add(new Vec3d(f.x * Math.cos(a) - f.z * Math.sin(a), 0.0, f.x * Math.sin(a) + f.z * Math.cos(a)));
            }
        }
        return out;
    }

    private void charge(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(6, 14);
            Vec3d f = this.facing();
            for (int i = 1; i <= 4; ++i) {
                Vec3d g = this.ground(this.posX + f.x * (double)i * 2.6, this.posY, this.posZ + f.z * (double)i * 2.6);
                this.telegraphAt(3, g, 1.1, 14);
            }
            this.snd("minecraft:entity.irongolem.hurt", 1.2f, 0.6f);
        }
        if (this.moveT < 14) {
            if (this.moveT < 8) {
                this.face(t);
            }
            if (this.moveT % 3 == 0) {
                this.particles(EnumParticleTypes.FIREWORKS_SPARK, this.posX, this.posY + 1.2, this.posZ, 6, 0.6, 0.02);
            }
            return;
        }
        if (this.moveT == 14) {
            this.playAnim(7, 14);
            this.dashDir = this.facing();
            this.snd("minecraft:entity.lightning.thunder", 1.0f, 1.4f);
        }
        if (this.moveT <= 20) {
            Vec3d from = this.getPositionVector();
            this.move(MoverType.SELF, this.dashDir.x * 1.6, 0.0, this.dashDir.z * 1.6);
            Vec3d to = this.getPositionVector();
            this.fx(9, 3, from.addVector(0.0, 1.3, 0.0), to.addVector(0.0, 1.3, 0.0), 0.0, 0.0, 4);
            this.strike(p -> EntityThunderWarden.nearLine(p, from, this.dashDir, from.distanceTo(to) + 0.5, 1.6), 0.95f, 1.2, 0.35, true);
            if (this.moveT % 2 == 0) {
                Vec3d g = this.ground(from.x, from.y, from.z);
                this.telegraphAt(3, g, 1.6, 10);
                this.later(10, () -> this.boltAt(g, 1.8, 0.5f));
            }
            return;
        }
        if (this.moveT == 21) {
            Fx.at(this.world, Fx.v(10, 3), 3, this.posX, this.posY + 1.0, this.posZ, 1.6);
            this.motionZ = 0.0;
            this.motionX = 0.0;
        }
        if (this.moveT >= 40) {
            this.end();
        }
    }

    private void staticField(EntityLivingBase t) {
        double r = 10.0;
        if (this.moveT == 1) {
            this.playAnim(3, 16);
            this.telegraphAt(3, this.getPositionVector(), 10.0, 16);
            this.snd("minecraft:block.portal.ambient", 1.6f, 1.8f);
        }
        if (this.moveT == 16) {
            this.playAnim(4, 10);
            Vec3d c = this.getPositionVector();
            this.fx(12, 3, c.addVector(0.0, 0.08, 0.0), Vec3d.ZERO, 10.0, 0.0, 100);
            Fx.at(this.world, Fx.v(3, 2), 3, c.x, c.y + 0.5, c.z, 2.0);
            this.announce("Static Field! Keep moving!", TextFormatting.AQUA);
            HashMap<Integer, Vec3d> last = new HashMap<Integer, Vec3d>();
            for (int k = 1; k <= 10; ++k) {
                this.later(k * 10, () -> {
                    for (EntityPlayer p : this.playersNear(32.0)) {
                        if (!EntityThunderWarden.nearPoint(p, c, 10.0)) {
                            last.remove(p.getEntityId());
                            continue;
                        }
                        Vec3d now = new Vec3d(p.posX, p.posY, p.posZ);
                        Vec3d prev = last.put(p.getEntityId(), now);
                        if (prev != null && prev.distanceTo(now) < 1.0) {
                            EntityPlayer q = p;
                            this.fx(15, 3, now.addVector(0.0, 12.0, 0.0), now, 1.0, 0.0, 5);
                            Fx.sound(this.world, now.x, now.y, now.z, "minecraft:entity.lightning.impact", 1.0f, 1.4f);
                            this.strike(x -> x == q, 0.45f, 0.2, 0.3, false);
                            continue;
                        }
                        this.particles(EnumParticleTypes.FIREWORKS_SPARK, now.x, now.y + 0.2, now.z, 4, 0.3, 0.02);
                    }
                });
            }
        }
        if (this.moveT >= 30) {
            this.end();
        }
    }

    private void tempest(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(10, 48);
            Fx.send(this.world, Fx.v(6, 1), 3, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 10.0, 1.0, 40, -1);
            this.snd("minecraft:entity.lightning.thunder", 1.6f, 0.7f);
            this.announce("The Thunder Warden calls the Tempest!", TextFormatting.AQUA);
        }
        if (this.moveT >= 6 && this.moveT <= 46 && this.moveT % 4 == 2) {
            Vec3d at;
            List<EntityPlayer> ps = this.playersNear(28.0);
            if (!ps.isEmpty() && this.rand.nextInt(2) == 0) {
                EntityPlayer p = ps.get(this.rand.nextInt(ps.size()));
                at = this.ground(p.posX + p.motionX * 10.0, p.posY, p.posZ + p.motionZ * 10.0);
            } else {
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                double r = 3.0 + this.rand.nextDouble() * 10.0;
                at = this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r);
            }
            Vec3d g = at;
            this.telegraphAt(3, g, 2.6, 14);
            this.later(14, () -> {
                this.boltAt(g, 2.6, 0.7f);
                Fx.shake(this.world, g.x, g.y, g.z, 10.0, 0.5f, 4);
            });
        }
        if (this.moveT >= 64) {
            this.end();
        }
    }

    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 42;
            this.playAnim(9, 30);
            this.fx(34, 3, this.getPositionVector(), Vec3d.ZERO, 3.0, 0.0, 42);
            this.fx(33, 3, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 6.0, 3.0, 42);
            this.snd("minecraft:entity.lightning.thunder", 1.4f, 0.6f);
            this.announce(this.phase == 2 ? "The Thunder Warden draws in the storm!" : "The Thunder Warden becomes the Tempest!", TextFormatting.AQUA);
        }
        if (this.moveT == 30) {
            this.playAnim(10, 12);
        }
        if (this.moveT == 42) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 1), 3, this.posX, this.posY + 1.0, this.posZ, 6.0);
            this.fx(2, 3, this.getPositionVector().addVector(0.0, 0.15, 0.0), Vec3d.ZERO, 8.0, 0.0, 10);
            for (int i = 0; i < 6; ++i) {
                double a = (double)i * Math.PI / 3.0;
                Vec3d g = this.ground(this.posX + Math.cos(a) * 4.0, this.posY, this.posZ + Math.sin(a) * 4.0);
                this.fx(15, 3, g.addVector(0.0, 12.0, 0.0), g, 1.2, 0.0, 5);
            }
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 22.0, 1.2f, 10);
            this.snd("minecraft:entity.lightning.impact", 2.0f, 0.6f);
            this.strike(p -> (double)p.getDistance(this) < 6.5, 0.6f, 1.7, 0.6, true);
            if (this.phase == 3) {
                this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.25);
            }
        }
        if (this.moveT >= 54) {
            this.end();
            this.gap = 12;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("LsReflect", this.reflectUntil);
        tag.setInteger("ThunderWardenInvuln", this.invulnUntil);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.reflectUntil = tag.hasKey("LsReflect") ? tag.getInteger("LsReflect") : -1;
        this.invulnUntil = tag.hasKey("ThunderWardenInvuln") ? tag.getInteger("ThunderWardenInvuln") : -1;
    }
}

