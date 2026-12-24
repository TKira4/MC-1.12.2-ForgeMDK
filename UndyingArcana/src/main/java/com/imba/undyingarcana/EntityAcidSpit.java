/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.Fx;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializer;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public class EntityAcidSpit
extends EntityThrowable {
    public static final String CORRODE = "ua_corrodeT";
    private static final DataParameter<Byte> KIND = EntityDataManager.createKey(EntityAcidSpit.class, (DataSerializer)DataSerializers.BYTE);
    private float damage = 3.0f;

    public EntityAcidSpit(World w) {
        super(w);
    }

    public EntityAcidSpit(World w, EntityLivingBase thrower, float damage) {
        super(w, thrower);
        this.damage = damage;
    }

    public static EntityAcidSpit frost(World w, EntityLivingBase thrower, float damage) {
        EntityAcidSpit e = new EntityAcidSpit(w, thrower, damage);
        e.setKind(1);
        return e;
    }

    public EntityAcidSpit reflected(EntityLivingBase by, float newDamage) {
        EntityAcidSpit e = new EntityAcidSpit(this.world, by, newDamage);
        e.setKind(this.kind());
        return e;
    }

    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(KIND, (byte)0);
    }

    public int kind() {
        return ((Byte)this.dataManager.get(KIND)).byteValue();
    }

    public void setKind(int k) {
        this.dataManager.set(KIND, (byte)k);
    }

    protected float getGravityVelocity() {
        return this.kind() == 1 ? 0.005f : super.getGravityVelocity();
    }

    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            if (this.kind() == 1) {
                this.world.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, new int[0]);
                this.world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, new int[0]);
            } else {
                this.world.spawnParticle(EnumParticleTypes.SLIME, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, new int[0]);
            }
        } else if (this.ticksExisted > 100) {
            this.setDead();
        }
    }

    protected void onImpact(RayTraceResult r) {
        if (this.world.isRemote) {
            return;
        }
        EntityLivingBase owner = this.getThrower();
        if (r.entityHit instanceof EntityLivingBase && r.entityHit != owner) {
            if (!(owner instanceof EntityPlayer) && this.kind() == 0 && r.entityHit instanceof EntityUAZombie) {
                return;
            }
            EntityLivingBase e = (EntityLivingBase)r.entityHit;
            DamageSource ds = this.kind() == 1 ? DamageSource.causeIndirectMagicDamage((Entity)this, (Entity)owner).setProjectile() : DamageSource.causeThrownDamage((Entity)this, (Entity)owner);
            boolean hit = e.attackEntityFrom(ds, this.damage);
            if (hit) {
                if (this.kind() == 1) {
                    e.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                } else if (e instanceof EntityPlayer) {
                    e.getEntityData().setLong(CORRODE, this.world.getTotalWorldTime() + 120L);
                }
            }
        } else if (r.entityHit != null) {
            return;
        }
        Fx.at(this.world, 10, this.kind() == 1 ? 2 : 13, this.posX, this.posY, this.posZ, 0.8);
        Fx.sound(this.world, this.posX, this.posY, this.posZ, this.kind() == 1 ? ModSounds.id("magic_ice") : "minecraft:block.lava.extinguish", 0.6f, this.kind() == 1 ? 1.0f : 1.5f);
        this.setDead();
    }

    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setFloat("Dmg", this.damage);
        tag.setByte("Kind", (byte)this.kind());
    }

    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.damage = tag.getFloat("Dmg");
        this.setKind(tag.getByte("Kind"));
    }
}

