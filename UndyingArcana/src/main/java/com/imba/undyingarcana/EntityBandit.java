package com.imba.undyingarcana;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;

/** Bandits live in camps, raid clan bases at night and drop the "bandit" loot table. */
public class EntityBandit extends EntityMob implements Affixes.Holder, MobAnim.Animated {
    private static final DataParameter<Integer> CLIP = EntityDataManager.createKey(EntityBandit.class, DataSerializers.VARINT);
    public static final int THUG = 0, ARCHER = 1, BRUTE = 2, CHIEF = 3;
    public static final String[] NAMES = {"Bandit", "Bandit Archer", "Bandit Brute", "Bandit Chief"};
    private static final DataParameter<Byte> TYPE = EntityDataManager.createKey(EntityBandit.class, DataSerializers.BYTE);
    private static final DataParameter<Boolean> AIMING = EntityDataManager.createKey(EntityBandit.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Integer> AFFIX = EntityDataManager.createKey(EntityBandit.class, DataSerializers.VARINT);

    /** Camp index in BanditCamps, or -1. */
    public int camp = -1;
    /** Clan id this bandit is raiding, or "". */
    public String raid = "";
    BlockPos raidPos;
    private int stuck;
    private double lx, lz;

    public EntityBandit(World w) {
        super(w);
        this.setSize(0.6f, 1.95f);
        for (EntityEquipmentSlot s : EntityEquipmentSlot.values()) {
            this.setDropChance(s, 0.0f);
        }
    }

    @Override
    public DataParameter<Integer> clipKey() {
        return CLIP;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(TYPE, (byte) 0);
        this.dataManager.register(AIMING, false);
        this.dataManager.register(AFFIX, 0);
        this.dataManager.register(CLIP, 0);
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
        EntityBandit b = new EntityBandit(this.world);
        b.setLocationAndAngles(this.posX, this.posY, this.posZ, 0.0f, 0.0f);
        b.setup(this.rand.nextInt(3) == 0 ? ARCHER : THUG);
        return b;
    }

    /** Makes this bandit an elite with the given affixes (a chief's health is already high: half the bonus). */
    public EntityBandit elite(int mask) {
        if (mask != 0) {
            Affixes.apply(this, mask, this.type() == CHIEF ? 1.0 : 2.0, this.getCustomNameTag());
            this.experienceValue = Affixes.xp(mask, this.experienceValue);
            if (Affixes.isChampion(this)) {
                this.enablePersistence();
            }
        }
        return this;
    }

    @Override
    public boolean attackEntityAsMob(Entity t) {
        boolean hit = super.attackEntityAsMob(t);
        if (hit && t instanceof EntityLivingBase) {
            Affixes.onAttack(this, (EntityLivingBase) t);
        }
        return hit;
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

    public int type() {
        return Math.max(0, Math.min(3, this.dataManager.get(TYPE)));
    }

    public boolean aiming() {
        return this.dataManager.get(AIMING);
    }

    public void setup(int type) {
        this.dataManager.set(TYPE, (byte) type);
        double hp = type == CHIEF ? 120.0 : (type == BRUTE ? 50.0 : (type == ARCHER ? 22.0 : 26.0));
        double dmg = type == CHIEF ? 9.0 : (type == BRUTE ? 8.0 : (type == ARCHER ? 3.0 : 5.0));
        long week = EntityUAZombie.week(this.world);
        hp *= 1.0 + Balance.get().weeklyHealth * Math.min(10, week);
        dmg *= 1.0 + Balance.get().weeklyDamage * Math.min(10, week);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(dmg);
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(type == CHIEF ? 14.0 : (type == BRUTE ? 6.0 : 3.0));
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(type == BRUTE ? 0.25 : 0.29);
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(type == CHIEF || type == BRUTE ? 0.6 : 0.0);
        this.setHealth(this.getMaxHealth());
        this.setCustomNameTag(NAMES[type]);
        this.equip();
        this.experienceValue = type == CHIEF ? 60 : (type == BRUTE ? 15 : 8);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(24.0);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.29);
    }

    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance d, IEntityLivingData data) {
        data = super.onInitialSpawn(d, data);
        if (this.getCustomNameTag().isEmpty()) {
            this.setup(this.rand.nextInt(3) == 0 ? ARCHER : THUG);
        }
        return data;
    }

    private static ItemStack dyed(net.minecraft.item.Item it, int rgb) {
        ItemStack s = new ItemStack(it);
        ((ItemArmor) it).setColor(s, rgb);
        return s;
    }

    private void equip() {
        int t = this.type();
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, t == ARCHER ? new ItemStack(Items.BOW) : (t == BRUTE ? new ItemStack(Items.IRON_AXE)
                : (t == CHIEF ? new ItemStack(Items.DIAMOND_SWORD) : new ItemStack(this.rand.nextBoolean() ? Items.IRON_SWORD : Items.STONE_SWORD))));
        this.setItemStackToSlot(EntityEquipmentSlot.OFFHAND, t == CHIEF ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY);
        this.setItemStackToSlot(EntityEquipmentSlot.HEAD, t == CHIEF ? new ItemStack(Items.GOLDEN_HELMET) : (t == BRUTE ? new ItemStack(Items.IRON_HELMET) : ItemStack.EMPTY));
        this.setItemStackToSlot(EntityEquipmentSlot.CHEST, t == CHIEF ? dyed(Items.LEATHER_CHESTPLATE, 0x5A1612)
                : (t == BRUTE ? dyed(Items.LEATHER_CHESTPLATE, 0x3A2A20) : ItemStack.EMPTY));
        this.setItemStackToSlot(EntityEquipmentSlot.LEGS, t == CHIEF ? dyed(Items.LEATHER_LEGGINGS, 0x2C1C18) : ItemStack.EMPTY);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AIShoot(this));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.15, false) {
            @Override
            public boolean shouldExecute() {
                return EntityBandit.this.type() != ARCHER && super.shouldExecute();
            }
        });
        this.tasks.addTask(3, new AIRaid(this));
        this.tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 1.0));
        this.tasks.addTask(6, new EntityAIWanderAvoidWater(this, 0.7));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 10.0f));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget<>(this, EntityClanNPC.class, true));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget<>(this, EntityMercenary.class, true));
    }

    @Override
    protected boolean canDespawn() {
        return this.camp < 0 && this.raid.isEmpty();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote) {
            Affixes.tick(this);
        }
        if (this.world.isRemote || this.ticksExisted % 20 != 0) {
            return;
        }
        double moved = Math.abs(this.posX - this.lx) + Math.abs(this.posZ - this.lz);
        this.lx = this.posX;
        this.lz = this.posZ;
        this.stuck = !this.raid.isEmpty() && moved < 0.2 ? this.stuck + 1 : 0;
        if (!this.raid.isEmpty()) {
            long tod = this.world.getWorldTime() % 24000L;
            if (tod > 0L && tod < 12500L && this.getAttackTarget() == null) {
                // raiders leave at dawn
                this.setDead();
            }
        }
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int looting) {
        if (wasRecentlyHit && !this.getTags().contains("ua_minion")) {
            Loot.roll(this.type() == CHIEF ? "bandit_chief" : "bandit", this, looting);
            if (Affixes.isElite(this)) {
                Loot.roll("bandit", this, looting);
            }
            if (Affixes.isChampion(this)) {
                Loot.roll("bandit_chief", this, looting);
                this.entityDropItem(new ItemStack(ModItems.RELIC_SHARD), 0.5f);
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        // camp bandits wander through their own fire pit: it must not burn the gang down
        if (this.camp >= 0 && (src == DamageSource.IN_FIRE || src == DamageSource.ON_FIRE)) {
            this.extinguish();
            return false;
        }
        // no friendly fire: an archer's stray arrow used to turn a brute on its own gang
        if (src.getTrueSource() instanceof EntityBandit && src.getTrueSource() != this) {
            return false;
        }
        amount = Affixes.onHurt(this, src, amount);
        return super.attackEntityFrom(src, amount);
    }

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        Affixes.onDeath(this, cause);
        if (!this.world.isRemote && this.camp >= 0) {
            BanditCamps.lastCampDeath = "type " + this.type() + " died of " + cause.getDamageType()
                    + (cause.getTrueSource() == null ? "" : " by " + cause.getTrueSource().getName()) + " at " + this.getPosition();
        }
        if (!this.world.isRemote && this.type() == CHIEF && this.camp >= 0) {
            BanditCamps.chiefDied(this.world, this.camp, cause.getTrueSource());
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setByte("UAType", (byte) this.type());
        n.setInteger("UACamp", this.camp);
        n.setInteger("UAAffix", this.affixes());
        n.setString("UARaid", this.raid);
        if (this.raidPos != null) {
            n.setLong("UARaidPos", this.raidPos.toLong());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        this.dataManager.set(TYPE, n.getByte("UAType"));
        this.camp = n.hasKey("UACamp") ? n.getInteger("UACamp") : -1;
        this.dataManager.set(AFFIX, n.getInteger("UAAffix"));
        this.raid = n.getString("UARaid");
        this.raidPos = n.hasKey("UARaidPos") ? BlockPos.fromLong(n.getLong("UARaidPos")) : null;
    }

    static class AIShoot extends EntityAIBase {
        /** Ticks until the path to the target is worked out again. */
        private int repath;
        private final EntityBandit b;
        private int cd;

        AIShoot(EntityBandit b) {
            this.b = b;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.b.getAttackTarget();
            return this.b.type() == ARCHER && t != null && t.isEntityAlive() && this.b.getDistanceSq(t) < 400.0;
        }

        @Override
        public void startExecuting() {
            this.b.dataManager.set(AIMING, true);
        }

        @Override
        public void resetTask() {
            this.b.dataManager.set(AIMING, false);
            this.b.getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.b.getAttackTarget();
            if (t == null) {
                return;
            }
            double d = this.b.getDistanceSq(t);
            boolean see = this.b.getEntitySenses().canSee(t);
            this.b.getLookHelper().setLookPositionWithEntity(t, 30.0f, 30.0f);
            if (see && d < 196.0) {
                this.b.getNavigator().clearPath();
                this.repath = 0;
            } else if (--this.repath <= 0) {
                this.repath = 10;
                this.b.getNavigator().tryMoveToEntityLiving(t, 1.0);
            }
            if (--this.cd > 0 || !see) {
                return;
            }
            this.cd = 30;
            EntityTippedArrow a = new EntityTippedArrow(this.b.world, this.b);
            double dx = t.posX - this.b.posX;
            double dy = t.getEntityBoundingBox().minY + t.height / 3.0 - a.posY;
            double dz = t.posZ - this.b.posZ;
            double h = Math.sqrt(dx * dx + dz * dz);
            a.shoot(dx, dy + h * 0.2, dz, 1.6f, 4.0f);
            a.setDamage(this.b.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue());
            a.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
            this.b.swingArm(EnumHand.MAIN_HAND);
            this.b.playSound(ModSounds.ev("bow_release", SoundEvents.ENTITY_SKELETON_SHOOT), 1.0f, 1.0f / (this.b.getRNG().nextFloat() * 0.4f + 0.8f));
            this.b.world.spawnEntity(a);
        }
    }

    /** Raiders walk to the clan's Base Core, hit it, and break wooden doors, fences and glass in the way. */
    static class AIRaid extends EntityAIBase {
        private final EntityBandit b;
        private int time, hitCd;
        private BlockPos breaking;
        private float progress;

        AIRaid(EntityBandit b) {
            this.b = b;
            this.setMutexBits(1);
        }

        private Clans.Clan clan() {
            if (this.b.raid.isEmpty()) {
                return null;
            }
            Clans.Clan c = Clans.data(this.b.world).clans.get(this.b.raid);
            return c == null || !c.hasBase || c.broken ? null : c;
        }

        @Override
        public boolean shouldExecute() {
            return this.b.getAttackTarget() == null && this.clan() != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.b.getAttackTarget() == null && this.clan() != null;
        }

        @Override
        public void startExecuting() {
            this.time = 0;
            Clans.Clan c = this.clan();
            this.b.raidPos = new BlockPos(c.x, c.y, c.z);
        }

        @Override
        public void resetTask() {
            this.breaking = null;
            this.progress = 0.0f;
        }

        @Override
        public void updateTask() {
            ++this.time;
            Clans.Clan c = this.clan();
            if (c == null) {
                return;
            }
            BlockPos sp = new BlockPos(c.x, c.y, c.z);
            double dx = sp.getX() + 0.5 - this.b.posX;
            double dz = sp.getZ() + 0.5 - this.b.posZ;
            if (dx * dx + dz * dz < 6.25 && Math.abs(sp.getY() - this.b.posY) < 3.0) {
                this.b.getNavigator().clearPath();
                this.b.getLookHelper().setLookPosition(sp.getX() + 0.5, sp.getY() + 0.5, sp.getZ() + 0.5, 30.0f, 30.0f);
                if (--this.hitCd <= 0) {
                    this.hitCd = 20;
                    this.b.swingArm(EnumHand.MAIN_HAND);
                    Clans.hitShrine(this.b.world, c, (float) this.b.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue(), true);
                }
                return;
            }
            if (this.time % 40 == 1 || this.b.getNavigator().noPath() && this.time % 10 == 0) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 16.0) {
                    // the pathfinder only reaches about the follow range: walk there in legs
                    Vec3d leg = net.minecraft.entity.ai.RandomPositionGenerator.findRandomTargetBlockTowards(this.b, 14, 6, new Vec3d(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5));
                    if (leg == null || !this.b.getNavigator().tryMoveToXYZ(leg.x, leg.y, leg.z, 1.0)) {
                        this.b.getNavigator().tryMoveToXYZ(this.b.posX + dx / dist * 12.0, this.b.posY, this.b.posZ + dz / dist * 12.0, 1.0);
                    }
                } else {
                    this.b.getNavigator().tryMoveToXYZ(sp.getX() + 0.5 + Math.signum(-dx), sp.getY(), sp.getZ() + 0.5 + Math.signum(-dz), 1.0);
                }
            }
            if (this.b.stuck >= 2 && this.b.world.getGameRules().getBoolean("mobGriefing")) {
                this.breakWay(dx, dz);
            }
        }

        private void breakWay(double dx, double dz) {
            if (this.breaking == null) {
                Vec3d dir = new Vec3d(dx, 0.0, dz).normalize();
                BlockPos front = new BlockPos(this.b.posX + dir.x * 0.9, this.b.posY, this.b.posZ + dir.z * 0.9);
                for (int dy = 0; dy < 2; ++dy) {
                    if (this.soft(front.up(dy))) {
                        this.breaking = front.up(dy);
                        this.progress = 0.0f;
                        break;
                    }
                }
                if (this.breaking == null) {
                    return;
                }
            }
            if (!this.soft(this.breaking) || this.b.getDistanceSq(this.breaking) > 9.0) {
                this.b.world.sendBlockBreakProgress(this.b.getEntityId(), this.breaking, -1);
                this.breaking = null;
                return;
            }
            float hard = Math.max(0.5f, this.b.world.getBlockState(this.breaking).getBlockHardness(this.b.world, this.breaking));
            this.progress += (this.b.type() == BRUTE ? 2.0f : 1.0f) / (hard * 30.0f * Clans.durability(this.b.world, this.breaking));
            this.b.getLookHelper().setLookPosition(this.breaking.getX() + 0.5, this.breaking.getY() + 0.5, this.breaking.getZ() + 0.5, 30.0f, 30.0f);
            if (this.time % 10 == 0) {
                this.b.swingArm(EnumHand.MAIN_HAND);
                this.b.world.sendBlockBreakProgress(this.b.getEntityId(), this.breaking, MathHelper.clamp((int) (this.progress * 10.0f), 0, 9));
                this.b.world.playEvent(1019, this.breaking, 0);
            }
            if (this.progress >= 1.0f) {
                this.b.world.sendBlockBreakProgress(this.b.getEntityId(), this.breaking, -1);
                this.b.world.destroyBlock(this.breaking, true);
                this.breaking = null;
                this.b.stuck = 0;
            }
        }

        private boolean soft(BlockPos p) {
            IBlockState s = this.b.world.getBlockState(p);
            Material m = s.getMaterial();
            float hard = s.getBlockHardness(this.b.world, p);
            return (m == Material.WOOD || m == Material.GLASS || m == Material.LEAVES) && hard >= 0.0f && hard <= 3.0f && !s.getBlock().hasTileEntity(s);
        }
    }
}
