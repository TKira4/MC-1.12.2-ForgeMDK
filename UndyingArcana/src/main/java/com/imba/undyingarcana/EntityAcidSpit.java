package com.imba.undyingarcana;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/**
 * Hostile projectile (and deflected projectile):
 * kind 0 = Spitter acid (damage + Corroded on players)
 * kind 1 = Frost Lich ice bolt (magic damage + Slowness II, real flying projectile that can be dodged or parried!)
 */
public class EntityAcidSpit extends EntityThrowable {
    public static final String CORRODE = "ua_corrodeT";
    private static final DataParameter<Byte> KIND = EntityDataManager.createKey(EntityAcidSpit.class, DataSerializers.BYTE);
    private float damage = 3.0F;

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

    /** Creates a deflected copy owned by the parrying player. */
    public EntityAcidSpit reflected(EntityLivingBase by, float newDamage) {
        EntityAcidSpit e = new EntityAcidSpit(world, by, newDamage);
        e.setKind(kind());
        return e;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(KIND, (byte) 0);
    }

    public int kind() {
        return dataManager.get(KIND);
    }

    public void setKind(int k) {
        dataManager.set(KIND, (byte) k);
    }

    @Override
    protected float getGravityVelocity() {
        return kind() == 1 ? 0.005F : super.getGravityVelocity();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) {
            if (kind() == 1) {
                world.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, posX, posY, posZ, 0, 0, 0);
                world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, posX, posY, posZ, 0, 0, 0);
            } else {
                world.spawnParticle(EnumParticleTypes.SLIME, posX, posY, posZ, 0, 0, 0);
            }
        } else if (ticksExisted > 100) {
            setDead();
        }
    }

    @Override
    protected void onImpact(RayTraceResult r) {
        if (world.isRemote) {
            return;
        }
        EntityLivingBase owner = getThrower();
        if (r.entityHit instanceof EntityLivingBase && r.entityHit != owner) {
            if (!(owner instanceof EntityPlayer) && kind() == 0 && r.entityHit instanceof EntityUAZombie) {
                return;
            }
            EntityLivingBase e = (EntityLivingBase) r.entityHit;
            DamageSource ds = kind() == 1
                    ? DamageSource.causeIndirectMagicDamage(this, owner).setProjectile()
                    : DamageSource.causeThrownDamage(this, owner);
            boolean hit = e.attackEntityFrom(ds, damage);
            if (hit) {
                if (kind() == 1) {
                    e.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                } else if (e instanceof EntityPlayer) {
                    e.getEntityData().setLong(CORRODE, world.getTotalWorldTime() + 120);
                }
            }
        } else if (r.entityHit != null) {
            return;
        }
        Fx.at(world, Fx.IMPACT, kind() == 1 ? Fx.ICE : Fx.POISON, posX, posY, posZ, 0.8);
        Fx.sound(world, posX, posY, posZ, kind() == 1 ? "minecraft:block.glass.break" : "minecraft:block.lava.extinguish", 0.6F, 1.5F);
        setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setFloat("Dmg", damage);
        tag.setByte("Kind", (byte) kind());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        damage = tag.getFloat("Dmg");
        setKind(tag.getByte("Kind"));
    }
}
