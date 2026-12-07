package com.imba.undyingarcana;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Freed after a bandit chief falls. Hire with Soul Coins: follows and fights for you for a few days. */
public class EntityMercenary extends EntityCreature {
    public UUID owner;
    public String ownerName = "";
    /** Total world time when the contract ends. */
    public long until;

    public EntityMercenary(World w) {
        super(w);
        this.setSize(0.6f, 1.95f);
        this.enablePersistence();
        for (EntityEquipmentSlot s : EntityEquipmentSlot.values()) {
            this.setDropChance(s, 0.0f);
        }
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        this.setItemStackToSlot(EntityEquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        ItemStack chest = new ItemStack(Items.LEATHER_CHESTPLATE);
        ((ItemArmor) Items.LEATHER_CHESTPLATE).setColor(chest, 0x6B4A2A);
        this.setItemStackToSlot(EntityEquipmentSlot.CHEST, chest);
        this.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        this.setCustomNameTag("Mercenary");
        this.setAlwaysRenderNameTag(false);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(60.0);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(8.0);
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(8.0);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.31);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(24.0);
    }

    public boolean hired() {
        return this.owner != null;
    }

    public EntityPlayer ownerEntity() {
        return this.owner == null ? null : this.world.getPlayerEntityByUUID(this.owner);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.2, true));
        this.tasks.addTask(4, new AIFollow(this));
        this.tasks.addTask(6, new EntityAIWanderAvoidWater(this, 0.6) {
            @Override
            public boolean shouldExecute() {
                return !EntityMercenary.this.hired() && super.shouldExecute();
            }
        });
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0f));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new AIDefendOwner(this));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityLiving.class, 10, true, false,
                e -> e instanceof IMob && !(e instanceof net.minecraft.entity.monster.EntityCreeper)));
    }

    @Override
    public boolean attackEntityAsMob(Entity t) {
        float dmg = (float) this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        boolean hit = t.attackEntityFrom(DamageSource.causeMobDamage(this), dmg);
        if (hit) {
            this.applyEnchantments(this, t);
        }
        return hit;
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        Entity a = src.getTrueSource();
        if (a instanceof EntityPlayer && !((EntityPlayer) a).capabilities.isCreativeMode) {
            return false;
        }
        return super.attackEntityFrom(src, amount);
    }

    @Override
    protected boolean processInteract(EntityPlayer p, EnumHand hand) {
        if (hand != EnumHand.MAIN_HAND || this.world.isRemote) {
            return true;
        }
        int days = Math.max(1, Balance.get().mercenaryDays);
        int cost = Math.max(0, Balance.get().mercenaryHire);
        if (this.hired() && !p.getUniqueID().equals(this.owner)) {
            p.sendStatusMessage(new TextComponentString("\u00a7eThis mercenary is sworn to " + this.ownerName + "."), true);
            return true;
        }
        if (!Coins.spend(p, cost)) {
            p.sendStatusMessage(new TextComponentString("\u00a7cA mercenary costs " + cost + " Soul Coins for " + days + " days."), true);
            return true;
        }
        long now = this.world.getTotalWorldTime();
        this.until = Math.max(this.until, now) + days * 24000L;
        this.owner = p.getUniqueID();
        this.ownerName = p.getName();
        this.setCustomNameTag(p.getName() + "'s Mercenary");
        this.heal(this.getMaxHealth());
        p.sendStatusMessage(new TextComponentString("\u00a7aMercenary hired: " + ((this.until - now) / 24000L) + " days left. Right-click again to extend."), false);
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.world.isRemote || this.ticksExisted % 20 != 0) {
            return;
        }
        if (this.getHealth() < this.getMaxHealth()) {
            this.heal(0.5f);
        }
        if (!this.hired()) {
            return;
        }
        if (this.world.getTotalWorldTime() >= this.until) {
            EntityPlayer o = this.ownerEntity();
            if (o != null) {
                o.sendStatusMessage(new TextComponentString("\u00a7eYour mercenary's contract ended. They walk away."), false);
            }
            ((WorldServer) this.world).spawnParticle(EnumParticleTypes.CLOUD, this.posX, this.posY + 1.0, this.posZ, 12, 0.3, 0.5, 0.3, 0.02);
            this.setDead();
        }
    }

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        EntityPlayer o = this.ownerEntity();
        if (!this.world.isRemote && o != null) {
            o.sendStatusMessage(new TextComponentString("\u00a7cYour mercenary has fallen."), false);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        if (this.owner != null) {
            n.setUniqueId("UAOwner", this.owner);
            n.setString("UAOwnerName", this.ownerName);
        }
        n.setLong("UAUntil", this.until);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        this.owner = n.hasUniqueId("UAOwner") ? n.getUniqueId("UAOwner") : null;
        this.ownerName = n.getString("UAOwnerName");
        this.until = n.getLong("UAUntil");
    }

    static class AIFollow extends EntityAIBase {
        private final EntityMercenary m;
        private int repath;

        AIFollow(EntityMercenary m) {
            this.m = m;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityPlayer o = this.m.ownerEntity();
            return o != null && !o.isSpectator() && o.dimension == this.m.dimension && this.m.getDistanceSq(o) > 25.0;
        }

        @Override
        public boolean shouldContinueExecuting() {
            EntityPlayer o = this.m.ownerEntity();
            return o != null && o.dimension == this.m.dimension && this.m.getDistanceSq(o) > 9.0 && !this.m.getNavigator().noPath();
        }

        @Override
        public void startExecuting() {
            this.repath = 0;
        }

        @Override
        public void resetTask() {
            this.m.getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            EntityPlayer o = this.m.ownerEntity();
            if (o == null) {
                return;
            }
            this.m.getLookHelper().setLookPositionWithEntity(o, 10.0f, this.m.getVerticalFaceSpeed());
            if (--this.repath > 0) {
                return;
            }
            this.repath = 10;
            if (this.m.getDistanceSq(o) > 576.0 && o.onGround) {
                BlockPos b = new BlockPos(o).add(this.m.rand.nextInt(3) - 1, 0, this.m.rand.nextInt(3) - 1);
                if (this.m.world.isAirBlock(b) && this.m.world.isAirBlock(b.up()) && this.m.world.getBlockState(b.down()).isTopSolid()) {
                    this.m.setLocationAndAngles(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, this.m.rotationYaw, this.m.rotationPitch);
                    this.m.getNavigator().clearPath();
                    return;
                }
            }
            this.m.getNavigator().tryMoveToEntityLiving(o, 1.1);
        }
    }

    /** Attack whatever hurts the owner, or whatever the owner hits. */
    static class AIDefendOwner extends EntityAITarget {
        private final EntityMercenary m;
        private EntityLivingBase found;
        private int seenA, seenB;

        AIDefendOwner(EntityMercenary m) {
            super(m, false);
            this.m = m;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityPlayer o = this.m.ownerEntity();
            if (o == null) {
                return false;
            }
            EntityLivingBase a = o.getRevengeTarget();
            if (a != null && o.getRevengeTimer() != this.seenA && this.ok(a)) {
                this.seenA = o.getRevengeTimer();
                this.found = a;
                return true;
            }
            EntityLivingBase b = o.getLastAttackedEntity();
            if (b != null && o.getLastAttackedEntityTime() != this.seenB && this.ok(b)) {
                this.seenB = o.getLastAttackedEntityTime();
                this.found = b;
                return true;
            }
            return false;
        }

        private boolean ok(EntityLivingBase t) {
            return t != this.m && !(t instanceof EntityPlayer) && !(t instanceof EntityMercenary) && !(t instanceof EntityClanNPC)
                    && this.isSuitableTarget(t, false);
        }

        @Override
        public void startExecuting() {
            this.m.setAttackTarget(this.found);
            super.startExecuting();
        }
    }
}
