package com.imba.undyingarcana;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;

/** A flying spirit of the dark: drifts through walls, drains life, burns in daylight. */
public class EntityWraith extends EntityVex implements Affixes.Holder {
    private static final DataParameter<Integer> AFFIX = EntityDataManager.createKey(EntityWraith.class, DataSerializers.VARINT);

    public EntityWraith(World w) {
        super(w);
        this.setSize(0.6f, 1.6f);
        this.experienceValue = 12;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(AFFIX, 0);
    }

    @Override
    public int affixes() {
        return this.dataManager.get(AFFIX);
    }

    @Override
    public void setAffixes(int mask) {
        this.dataManager.set(AFFIX, mask);
    }

    @Override
    public EntityLiving minion() {
        EntityWraith x = new EntityWraith(this.world).scaled();
        x.setLocationAndAngles(this.posX, this.posY, this.posZ, 0.0f, 0.0f);
        return x;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(30.0);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(5.0);
    }

    @Override
    protected void setEquipmentBasedOnDifficulty(DifficultyInstance d) {
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    /** Scales with the week like the other monsters. */
    public EntityWraith scaled() {
        long week = EntityUAZombie.week(this.world);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(30.0 * (1.0 + Balance.get().weeklyHealth * Math.min(10, week)));
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(5.0 * (1.0 + Balance.get().weeklyDamage * Math.min(10, week)));
        this.setHealth(this.getMaxHealth());
        return this;
    }

    @Override
    public boolean attackEntityAsMob(Entity t) {
        boolean hit = super.attackEntityAsMob(t);
        if (hit && t instanceof EntityLivingBase) {
            ((EntityLivingBase) t).addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 100, 0));
            this.heal(2.0f);
            Affixes.onAttack(this, (EntityLivingBase) t);
        }
        return hit;
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        return super.attackEntityFrom(src, Affixes.onHurt(this, src, amount));
    }

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        Affixes.onDeath(this, cause);
    }

    @Override
    public void addTrackingPlayer(EntityPlayerMP p) {
        super.addTrackingPlayer(p);
        Affixes.track(this, p, true);
    }

    @Override
    public void removeTrackingPlayer(EntityPlayerMP p) {
        super.removeTrackingPlayer(p);
        Affixes.track(this, p, false);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setInteger("UAAffix", this.affixes());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        this.setAffixes(n.getInteger("UAAffix"));
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        Affixes.tick(this);
        if (!this.world.isRemote && this.ticksExisted % 20 == 0 && this.world.isDaytime()
                && this.world.canSeeSky(new BlockPos(this.posX, this.posY + this.getEyeHeight(), this.posZ)) && this.getBrightness() > 0.5f) {
            this.setFire(8);
        }
    }

    @Override
    protected boolean canDespawn() {
        return true;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        if (recentlyHit && !this.getTags().contains("ua_minion")) {
            Loot.roll("wraith", this, looting);
        }
    }
}
