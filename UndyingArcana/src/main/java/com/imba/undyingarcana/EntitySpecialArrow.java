/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.SkillShapes;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializer;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntitySpecialArrow
extends EntityArrow {
    private static final DataParameter<Integer> KIND = EntityDataManager.createKey(EntitySpecialArrow.class, (DataSerializer)DataSerializers.VARINT);
    private boolean power;
    private boolean done;
    private float lastDamage = 2.0f;

    public EntitySpecialArrow(World world) {
        super(world);
    }

    public EntitySpecialArrow(World world, EntityLivingBase shooter, int kind) {
        super(world, shooter);
        this.dataManager.set(KIND, kind);
    }

    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(KIND, 0);
    }

    public int getKind() {
        return (Integer)this.dataManager.get(KIND);
    }

    public void setPower(boolean p) {
        this.power = p;
    }

    protected ItemStack getArrowStack() {
        int k = this.getKind();
        return new ItemStack(k == 0 ? ModItems.FROST_ARROW : (k == 1 ? ModItems.STORM_ARROW : ModItems.BLAST_ARROW));
    }

    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote && !this.inGround) {
            int k = this.getKind();
            EnumParticleTypes t = k == 0 ? EnumParticleTypes.SNOW_SHOVEL : (k == 1 ? EnumParticleTypes.FIREWORKS_SPARK : EnumParticleTypes.SMOKE_NORMAL);
            this.world.spawnParticle(t, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, new int[0]);
        }
    }

    protected void onHit(RayTraceResult hit) {
        float speed = MathHelper.sqrt((double)(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ));
        this.lastDamage = Math.max(2.0f, (float)MathHelper.ceil((double)((double)speed * this.getDamage())));
        super.onHit(hit);
        if (!this.world.isRemote && this.power && !this.done && this.getKind() == 2) {
            this.done = true;
            this.blast();
            this.setDead();
        }
    }

    protected void arrowHit(EntityLivingBase living) {
        super.arrowHit(living);
        if (this.world.isRemote || !this.power) {
            return;
        }
        int k = this.getKind();
        if (k == 0) {
            living.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 2));
            this.particles(EnumParticleTypes.SNOW_SHOVEL, living.posX, living.posY + 1.0, living.posZ, 30, 0.4);
            this.world.playSound(null, living.posX, living.posY, living.posZ, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.7f, 1.4f);
        } else if (k == 1) {
            List<EntityLivingBase> list = this.enemies(living.posX, living.posY, living.posZ, 5.0, living);
            list.sort((a, b) -> Double.compare(a.getDistanceSq(living), b.getDistanceSq(living)));
            int n = 0;
            for (EntityLivingBase e : list) {
                if (n >= 2) break;
                e.attackEntityFrom(this.source(), this.lastDamage * 0.5f);
                this.particles(EnumParticleTypes.FIREWORKS_SPARK, e.posX, e.posY + 1.0, e.posZ, 20, 0.3);
                ++n;
            }
            if (n > 0) {
                this.world.addWeatherEffect(new EntityLightningBolt(this.world, living.posX, living.posY, living.posZ, true));
            }
        }
    }

    private void blast() {
        for (EntityLivingBase e : this.enemies(this.posX, this.posY, this.posZ, 2.5, null)) {
            e.attackEntityFrom(this.source(), Math.max(4.0f, this.lastDamage * 0.75f));
        }
        this.particles(EnumParticleTypes.EXPLOSION_LARGE, this.posX, this.posY, this.posZ, 3, 0.6);
        this.particles(EnumParticleTypes.SMOKE_LARGE, this.posX, this.posY, this.posZ, 20, 0.8);
        this.world.playSound(null, this.posX, this.posY, this.posZ, ModSounds.ev("explode", SoundEvents.ENTITY_GENERIC_EXPLODE), SoundCategory.PLAYERS, 0.8f, 1.3f);
    }

    private DamageSource source() {
        Entity owner = this.shootingEntity == null ? this : this.shootingEntity;
        return new EntityDamageSourceIndirect("arrow", this, owner).setProjectile();
    }

    private List<EntityLivingBase> enemies(double x, double y, double z, double r, Entity except) {
        AxisAlignedBB box = new AxisAlignedBB(x - r, y - r, z - r, x + r, y + r, z + r);
        return this.world.getEntitiesWithinAABB(EntityLivingBase.class, box, e -> e != null && e != except && SkillShapes.isTarget(e) && e.getDistanceSq(x, y, z) <= r * r);
    }

    private void particles(EnumParticleTypes t, double x, double y, double z, int count, double spread) {
        if (this.world instanceof WorldServer) {
            ((WorldServer)this.world).spawnParticle(t, x, y, z, count, spread, spread, spread, 0.05, new int[0]);
        }
    }

    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("LsKind", this.getKind());
        tag.setBoolean("LsPower", this.power);
    }

    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.dataManager.set(KIND, tag.getInteger("LsKind"));
        this.power = tag.getBoolean("LsPower");
    }
}

