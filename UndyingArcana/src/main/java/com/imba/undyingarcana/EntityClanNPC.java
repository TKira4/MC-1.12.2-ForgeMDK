package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.IPlantable;

/** A worker hired at a clan's Base Core. Paid daily from the clan treasury; comes back at dawn if it dies. */
public class EntityClanNPC extends EntityCreature {
    public static final int GUARD = 0, ARCHER = 1, HEALER = 2, SMITH = 3, MERCHANT = 4, FARMER = 5, MINER = 6;
    public static final int TYPES = 7;
    public static final String[] TYPE_NAMES = {"Guard", "Archer", "Healer", "Blacksmith", "Merchant", "Farmer", "Miner"};
    public static final String[] TYPE_DESC = {
            "Fights monsters inside the base",
            "Shoots monsters from range",
            "Heals clanmates, allies and NPCs nearby",
            "Repairs your gear at half price",
            "Opens the Soul Exchange shop",
            "Harvests and replants crops, fills a chest",
            "Mines ore and stone into a chest"};
    public static final int[] HIRE = {150, 200, 250, 150, 200, 120, 180};
    public static final int[] WAGE = {12, 15, 18, 8, 8, 8, 12};
    public static final int[] COLOR = {0xB0B8C8, 0x7FBF5A, 0x8CFF8C, 0xD08040, 0xC080FF, 0xE8D060, 0x9098A8};
    private static final String[] FIRST = {"Aldo", "Bram", "Cora", "Dain", "Edda", "Finn", "Greta", "Hale", "Ivo", "Jora", "Kell", "Lina",
            "Maro", "Nell", "Orin", "Pia", "Quill", "Rhea", "Sten", "Tova", "Ulf", "Vera", "Wynn", "Yara"};
    private static final DataParameter<Byte> TYPE = EntityDataManager.createKey(EntityClanNPC.class, DataSerializers.BYTE);

    public String clanId = "";
    private int level = -1;
    private int cooldown;
    int workTimer;

    public EntityClanNPC(World w) {
        super(w);
        this.setSize(0.6f, 1.95f);
        this.enablePersistence();
        for (EntityEquipmentSlot s : EntityEquipmentSlot.values()) {
            this.setDropChance(s, 0.0f);
        }
    }

    public static String randomName(java.util.Random r) {
        return FIRST[r.nextInt(FIRST.length)];
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(TYPE, (byte) 0);
    }

    public int type() {
        return Math.max(0, Math.min(TYPES - 1, this.dataManager.get(TYPE)));
    }

    public void setup(int type, String clanId, String name) {
        this.dataManager.set(TYPE, (byte) type);
        this.clanId = clanId;
        this.setCustomNameTag(TYPE_NAMES[type] + " " + name);
        this.equip();
    }

    private boolean fighter() {
        int t = this.type();
        return t == GUARD || t == ARCHER;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(30.0);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(20.0);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(2.0);
    }

    void applyLevel(int lvl) {
        if (lvl == this.level) {
            return;
        }
        this.level = lvl;
        int t = this.type();
        double hp = t == GUARD ? 40 + 8 * lvl : (t == ARCHER ? 30 + 5 * lvl : (t == HEALER ? 30 + 4 * lvl : 24 + 2 * lvl));
        boolean full = this.getHealth() >= this.getMaxHealth();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(t == GUARD ? 5 + lvl : 2);
        if (full || this.getHealth() > hp) {
            this.setHealth((float) hp);
        }
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AIShoot(this));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.15, true) {
            @Override
            public boolean shouldExecute() {
                return EntityClanNPC.this.type() == GUARD && super.shouldExecute();
            }
        });
        this.tasks.addTask(2, new EntityAIPanic(this, 1.3) {
            @Override
            public boolean shouldExecute() {
                return !EntityClanNPC.this.fighter() && super.shouldExecute();
            }
        });
        this.tasks.addTask(3, new AIFarm(this));
        this.tasks.addTask(4, new EntityAIMoveTowardsRestriction(this, 1.0));
        this.tasks.addTask(6, new EntityAIWanderAvoidWater(this, 0.6));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0f));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, false) {
            @Override
            public boolean shouldExecute() {
                return EntityClanNPC.this.fighter() && super.shouldExecute();
            }
        });
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityLiving>(this, EntityLiving.class, 5, true, false,
                e -> e instanceof IMob && e.isEntityAlive() && this.nearHome(e)) {
            @Override
            public boolean shouldExecute() {
                return EntityClanNPC.this.fighter() && super.shouldExecute();
            }
        });
    }

    private boolean nearHome(Entity e) {
        if (!this.hasHome()) {
            return true;
        }
        BlockPos h = this.getHomePosition();
        double r = this.getMaximumHomeDistance() + 8.0;
        return Math.abs(e.posX - h.getX()) <= r && Math.abs(e.posZ - h.getZ()) <= r;
    }

    private void equip() {
        int t = this.type();
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
        this.setItemStackToSlot(EntityEquipmentSlot.OFFHAND, ItemStack.EMPTY);
        for (EntityEquipmentSlot s : new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET}) {
            this.setItemStackToSlot(s, ItemStack.EMPTY);
        }
        switch (t) {
            case GUARD:
                this.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                this.setItemStackToSlot(EntityEquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                this.setItemStackToSlot(EntityEquipmentSlot.LEGS, dyed(Items.LEATHER_LEGGINGS, 0x40506A));
                this.setItemStackToSlot(EntityEquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                this.setItemStackToSlot(EntityEquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                break;
            case ARCHER:
                this.setItemStackToSlot(EntityEquipmentSlot.HEAD, dyed(Items.LEATHER_HELMET, 0x3E6B2A));
                this.setItemStackToSlot(EntityEquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, 0x4E7F34));
                this.setItemStackToSlot(EntityEquipmentSlot.FEET, dyed(Items.LEATHER_BOOTS, 0x5A3E22));
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                break;
            case HEALER:
                this.setItemStackToSlot(EntityEquipmentSlot.HEAD, dyed(Items.LEATHER_HELMET, 0xF0F0E8));
                this.setItemStackToSlot(EntityEquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, 0xF0F0E8));
                this.setItemStackToSlot(EntityEquipmentSlot.LEGS, dyed(Items.LEATHER_LEGGINGS, 0xE0D8B0));
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.BLAZE_ROD));
                break;
            case SMITH:
                this.setItemStackToSlot(EntityEquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, 0x6B4226));
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                break;
            case MERCHANT:
                this.setItemStackToSlot(EntityEquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, 0x6A3D9A));
                this.setItemStackToSlot(EntityEquipmentSlot.LEGS, dyed(Items.LEATHER_LEGGINGS, 0x3A2A5A));
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.EMERALD));
                break;
            case FARMER:
                this.setItemStackToSlot(EntityEquipmentSlot.HEAD, dyed(Items.LEATHER_HELMET, 0xD8C060));
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_HOE));
                break;
            default:
                this.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                this.setItemStackToSlot(EntityEquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, 0x505860));
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
        }
    }

    private static ItemStack dyed(net.minecraft.item.Item armor, int rgb) {
        ItemStack s = new ItemStack(armor);
        ((ItemArmor) armor).setColor(s, rgb);
        return s;
    }

    // ------------------------------------------------------------------ life

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        Entity by = src.getTrueSource();
        if (by instanceof EntityPlayer && !((EntityPlayer) by).capabilities.isCreativeMode) {
            return false;
        }
        if (by instanceof EntityClanNPC) {
            return false;
        }
        return super.attackEntityFrom(src, amount);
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
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        if (!this.world.isRemote) {
            Clans.npcDied(this);
        }
    }

    /** Leaves without dying (dismissed, unpaid, base gone). */
    public void poof() {
        if (this.world instanceof WorldServer) {
            ((WorldServer) this.world).spawnParticle(EnumParticleTypes.CLOUD, this.posX, this.posY + 1.0, this.posZ, 20, 0.3, 0.6, 0.3, 0.02);
        }
        this.setDead();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.world.isRemote) {
            return;
        }
        if (this.ticksExisted % 40 == 1) {
            Clans.Clan c = Clans.npcCheck(this);
            if (c == null) {
                return;
            }
            this.applyLevel(c.level);
            this.setHomePosAndDistance(new BlockPos(c.x, c.y, c.z), c.radius());
            if (this.getHealth() < this.getMaxHealth() && this.getAttackTarget() == null && this.getRevengeTarget() == null) {
                this.heal(1.0f);
            }
            if (this.type() == HEALER) {
                this.healAround(c);
            }
        }
        if (this.type() == MINER && ++this.workTimer >= 2400) {
            this.workTimer = 0;
            this.mine();
        }
    }

    private void healAround(Clans.Clan c) {
        float amount = 2.0f + 0.5f * c.level;
        AxisAlignedBB box = this.getEntityBoundingBox().grow(10.0, 4.0, 10.0);
        boolean any = false;
        for (EntityLivingBase e : this.world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            boolean friend = e instanceof EntityPlayer ? Clans.friendlyTo((EntityPlayer) e, this.clanId)
                    : (e instanceof EntityClanNPC && Clans.alliedClans(this.world, ((EntityClanNPC) e).clanId, this.clanId));
            if (!friend || !e.isEntityAlive() || e.getHealth() >= e.getMaxHealth()) {
                continue;
            }
            e.heal(amount);
            any = true;
            ((WorldServer) this.world).spawnParticle(EnumParticleTypes.HEART, e.posX, e.posY + e.height + 0.3, e.posZ, 2, 0.3, 0.2, 0.3, 0.0);
        }
        if (any) {
            this.swingArm(EnumHand.MAIN_HAND);
        }
    }

    private void mine() {
        if (this.getAttackTarget() != null || this.getRevengeTarget() != null) {
            return;
        }
        NonNullList<ItemStack> out = NonNullList.create();
        java.util.Random r = this.rand;
        out.add(new ItemStack(Blocks.COBBLESTONE, 8 + r.nextInt(9)));
        if (r.nextFloat() < 0.6f) out.add(new ItemStack(Items.COAL, 1 + r.nextInt(4)));
        if (r.nextFloat() < 0.35f) out.add(new ItemStack(Blocks.IRON_ORE, 1 + r.nextInt(2)));
        if (r.nextFloat() < 0.15f) out.add(new ItemStack(Blocks.GOLD_ORE));
        if (r.nextFloat() < 0.15f) out.add(new ItemStack(Items.REDSTONE, 2 + r.nextInt(3)));
        if (r.nextFloat() < 0.10f) out.add(new ItemStack(Items.DYE, 2 + r.nextInt(3), 4));
        if (r.nextFloat() < 0.03f * (1.0f + 0.25f * Math.max(0, this.level))) out.add(new ItemStack(Items.DIAMOND));
        this.swingArm(EnumHand.MAIN_HAND);
        Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:block.stone.break", 0.8f, 0.9f);
        this.deposit(out);
    }

    /** Puts items in the nearest chest within 10 blocks, or drops them. */
    void deposit(List<ItemStack> items) {
        IInventory inv = null;
        double best = Double.MAX_VALUE;
        BlockPos c = this.getPosition();
        for (BlockPos bp : BlockPos.getAllInBox(c.add(-10, -3, -10), c.add(10, 3, 10))) {
            TileEntity te = this.world.getTileEntity(bp);
            if (!(te instanceof TileEntityChest)) {
                continue;
            }
            double d = bp.distanceSq(c);
            if (d < best) {
                best = d;
                inv = (IInventory) te;
            }
        }
        for (ItemStack s : items) {
            ItemStack left = inv == null ? s : TileEntityHopper.putStackInInventoryAllSlots(null, inv, s, EnumFacing.UP);
            if (!left.isEmpty()) {
                this.entityDropItem(left, 0.5f);
            }
        }
    }

    // ------------------------------------------------------------------ talking to players

    @Override
    protected boolean processInteract(EntityPlayer p, EnumHand hand) {
        if (hand != EnumHand.MAIN_HAND) {
            return false;
        }
        if (this.world.isRemote) {
            return true;
        }
        if (!Clans.friendlyTo(p, this.clanId)) {
            p.sendStatusMessage(new TextComponentString("\u00a77" + this.getName() + " works for " + Clans.clanName(this.world, this.clanId) + "."), true);
            return true;
        }
        int t = this.type();
        if (t == SMITH) {
            int cost = (Econ.services(p)[1] + 1) / 2;
            if (cost <= 0) {
                p.sendStatusMessage(new TextComponentString("\u00a77Nothing to repair. Hold a damaged tool or wear damaged armor."), true);
            } else if (!Coins.spend(p, cost)) {
                p.sendStatusMessage(new TextComponentString("\u00a7cRepairs cost " + cost + " Soul Coins."), true);
            } else {
                ItemStack held = p.getHeldItemMainhand();
                if (held.isItemStackDamageable()) {
                    held.setItemDamage(0);
                }
                for (ItemStack a : p.getArmorInventoryList()) {
                    if (a.isItemStackDamageable()) {
                        a.setItemDamage(0);
                    }
                }
                p.inventoryContainer.detectAndSendChanges();
                this.swingArm(EnumHand.MAIN_HAND);
                Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:block.anvil.use", 0.7f, 1.1f);
                p.sendStatusMessage(new TextComponentString("\u00a7aRepaired for " + cost + " Soul Coins."), true);
            }
            return true;
        }
        if (t == MERCHANT && p instanceof EntityPlayerMP) {
            SkillNet.NET.sendTo(new SkillNet.MsgOpen(1, Shop.json), (EntityPlayerMP) p);
            Econ.sendState((EntityPlayerMP) p);
            return true;
        }
        String s = "\u00a76" + this.getName() + "\u00a77: " + Math.round(this.getHealth()) + "/" + Math.round(this.getMaxHealth()) + " HP, "
                + WAGE[t] + " coins a day. " + TYPE_DESC[t] + ".";
        p.sendStatusMessage(new TextComponentString(s), true);
        return true;
    }

    /** True if a friendly Merchant stands within r blocks: it counts as a Soul Exchange. */
    public static boolean merchantNear(EntityPlayer p, int r) {
        for (EntityClanNPC n : p.world.getEntitiesWithinAABB(EntityClanNPC.class, p.getEntityBoundingBox().grow(r))) {
            if (n.type() == MERCHANT && n.isEntityAlive() && Clans.friendlyTo(p, n.clanId)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ save

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setByte("UAType", (byte) this.type());
        n.setString("UAClan", this.clanId);
        n.setInteger("UAWork", this.workTimer);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        this.dataManager.set(TYPE, n.getByte("UAType"));
        this.clanId = n.getString("UAClan");
        this.workTimer = n.getInteger("UAWork");
    }

    // ------------------------------------------------------------------ AI

    static class AIShoot extends EntityAIBase {
        /** Ticks until the path to the target is worked out again. */
        private int repath;
        private final EntityClanNPC n;
        private int cd;

        AIShoot(EntityClanNPC n) {
            this.n = n;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.n.getAttackTarget();
            return this.n.type() == ARCHER && t != null && t.isEntityAlive() && this.n.getDistanceSq(t) < 324.0;
        }

        @Override
        public void resetTask() {
            this.n.getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.n.getAttackTarget();
            if (t == null) {
                return;
            }
            double d = this.n.getDistanceSq(t);
            boolean see = this.n.getEntitySenses().canSee(t);
            this.n.getLookHelper().setLookPositionWithEntity(t, 30.0f, 30.0f);
            if (see && d < 144.0) {
                this.n.getNavigator().clearPath();
                this.repath = 0;
            } else if (--this.repath <= 0) {
                this.repath = 10;
                this.n.getNavigator().tryMoveToEntityLiving(t, 1.0);
            }
            if (--this.cd > 0 || !see) {
                return;
            }
            this.cd = 25;
            EntityTippedArrow a = new EntityTippedArrow(this.n.world, this.n);
            double dx = t.posX - this.n.posX;
            double dy = t.getEntityBoundingBox().minY + t.height / 3.0 - a.posY;
            double dz = t.posZ - this.n.posZ;
            double h = Math.sqrt(dx * dx + dz * dz);
            a.shoot(dx, dy + h * 0.2, dz, 1.6f, 2.0f);
            a.setDamage(2.0 + 0.5 * Math.max(1, this.n.level));
            a.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
            this.n.swingArm(EnumHand.MAIN_HAND);
            this.n.playSound(SoundEvents.ENTITY_SKELETON_SHOOT, 1.0f, 1.0f / (this.n.getRNG().nextFloat() * 0.4f + 0.8f));
            this.n.world.spawnEntity(a);
        }
    }

    static class AIFarm extends EntityAIBase {
        private final EntityClanNPC n;
        private BlockPos crop;
        private int cd, time;

        AIFarm(EntityClanNPC n) {
            this.n = n;
            this.setMutexBits(1);
        }

        private boolean ripe(BlockPos p) {
            IBlockState s = this.n.world.getBlockState(p);
            return s.getBlock() instanceof BlockCrops && ((BlockCrops) s.getBlock()).isMaxAge(s);
        }

        @Override
        public boolean shouldExecute() {
            if (this.n.type() != FARMER || this.n.getRevengeTarget() != null || --this.cd > 0) {
                return false;
            }
            this.cd = 40;
            BlockPos c = this.n.getPosition();
            double best = Double.MAX_VALUE;
            this.crop = null;
            for (BlockPos bp : BlockPos.getAllInBox(c.add(-8, -2, -8), c.add(8, 2, 8))) {
                if (!this.ripe(bp) || (this.n.hasHome() && !this.n.isWithinHomeDistanceFromPosition(bp))) {
                    continue;
                }
                double d = bp.distanceSq(c);
                if (d < best) {
                    best = d;
                    this.crop = bp.toImmutable();
                }
            }
            return this.crop != null;
        }

        @Override
        public void startExecuting() {
            this.time = 0;
            this.n.getNavigator().tryMoveToXYZ(this.crop.getX() + 0.5, this.crop.getY(), this.crop.getZ() + 0.5, 0.7);
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.crop != null && this.time < 200 && this.ripe(this.crop);
        }

        @Override
        public void updateTask() {
            ++this.time;
            this.n.getLookHelper().setLookPosition(this.crop.getX() + 0.5, this.crop.getY(), this.crop.getZ() + 0.5, 30.0f, 30.0f);
            if (this.n.getDistanceSqToCenter(this.crop) > 4.5) {
                if (this.time % 20 == 0) {
                    this.n.getNavigator().tryMoveToXYZ(this.crop.getX() + 0.5, this.crop.getY(), this.crop.getZ() + 0.5, 0.7);
                }
                return;
            }
            World w = this.n.world;
            IBlockState s = w.getBlockState(this.crop);
            BlockCrops b = (BlockCrops) s.getBlock();
            NonNullList<ItemStack> drops = NonNullList.create();
            b.getDrops(drops, w, this.crop, s, 0);
            for (ItemStack d : drops) {
                if (d.getItem() instanceof IPlantable) {
                    d.shrink(1);
                    break;
                }
            }
            drops.removeIf(ItemStack::isEmpty);
            w.playEvent(2001, this.crop, net.minecraft.block.Block.getStateId(s));
            w.setBlockState(this.crop, b.withAge(0), 2);
            this.n.swingArm(EnumHand.MAIN_HAND);
            this.n.deposit(drops);
            this.crop = null;
            this.cd = 10;
        }

        @Override
        public void resetTask() {
            this.crop = null;
        }
    }
}
