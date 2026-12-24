package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILeapAtTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

/**
 * Monster factions: Cult of the Undying, Bone Legion, mutant beasts, Rogue Mages, and the deep Burrower.
 * One class, many kinds; a kind can also be a lair boss (bigger, boss bar, extra moves).
 */
public class EntityFaction extends EntityMob implements Affixes.Holder, MobAnim.Animated {
    private static final DataParameter<Integer> CLIP = EntityDataManager.createKey(EntityFaction.class, DataSerializers.VARINT);
    /** Health of an elite faction mob (a champion gets twice that). */
    public static final double ELITE_HP = 2.2;
    public static final int CULTIST = 0, PRIEST = 1, LEGIONARY = 2, BONE_ARCHER = 3, BEARER = 4, BOAR = 5, SPIDER = 6, MAGE = 7, BURROWER = 8;
    public static final int KINDS = 9;
    public static final int F_CULT = 0, F_LEGION = 1, F_MUTANT = 2, F_MAGE = 3, F_DEEP = 4;
    public static final String[] FACTION_NAME = {"Cult of the Undying", "Bone Legion", "Mutant Beasts", "Rogue Mages", "The Deep"};
    public static final int[] FACTION = {F_CULT, F_CULT, F_LEGION, F_LEGION, F_LEGION, F_MUTANT, F_MUTANT, F_MAGE, F_DEEP};
    public static final String[] NAME = {"Cultist", "Cult Priest", "Legionary", "Bone Archer", "Standard-Bearer", "Mutant Boar", "Mutant Spider", "Rogue Mage", "Deep Burrower"};
    public static final String[] BOSS_NAME = {"", "High Priest of the Undying", "", "", "Bone Legate", "Alpha Ravager", "", "Archmage Renegade", ""};
    public static final String[] LOOT = {"cultist", "cultist", "bone_legion", "bone_legion", "bone_legion", "mutant", "mutant", "rogue_mage", "mutant"};
    static final double[] HP = {24, 30, 30, 22, 40, 40, 30, 26, 30};
    static final double[] DMG = {4, 3, 6, 4, 6, 7, 5, 3, 6};
    static final double[] ARMOR = {2, 2, 8, 4, 10, 4, 2, 2, 6};
    static final double[] SPEED = {0.27, 0.25, 0.26, 0.27, 0.25, 0.32, 0.33, 0.27, 0.30};
    public static final float[] WIDTH = {0.6f, 0.6f, 0.6f, 0.6f, 0.7f, 1.3f, 1.6f, 0.6f, 0.9f};
    public static final float[] HEIGHT = {1.95f, 1.95f, 1.99f, 1.99f, 2.4f, 1.3f, 1.0f, 1.95f, 0.6f};
    public static final float[] BOSS_SCALE = {1, 1.5f, 1, 1, 1.6f, 2.6f, 1, 1.4f, 1};
    static final double[] BOSS_HP = {0, 320, 0, 0, 380, 420, 0, 300, 0};
    public static final String[] ELEMENT = {"Fire", "Frost", "Storm", "Nature", "Arcane"};
    public static final int[] ELEMENT_RGB = {0xFF6A30, 0x9AD8FF, 0xE8E070, 0x70D060, 0xC080FF};

    private static final DataParameter<Byte> KIND = EntityDataManager.createKey(EntityFaction.class, DataSerializers.BYTE);
    private static final DataParameter<Boolean> BOSS = EntityDataManager.createKey(EntityFaction.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Byte> ELEM = EntityDataManager.createKey(EntityFaction.class, DataSerializers.BYTE);
    private static final DataParameter<Boolean> AIMING = EntityDataManager.createKey(EntityFaction.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Integer> AFFIX = EntityDataManager.createKey(EntityFaction.class, DataSerializers.VARINT);

    /** Lair index in FactionLairs, or -1. */
    public int lair = -1;
    private BossInfoServer bar;
    private int cd, cd2, blinkCd;
    /** A boss priest's raise that found no ground (knocked into the air, standing at an edge): tried again each second. */
    private boolean raiseDue;
    private boolean phase2;
    /** Entity id of the summoner, for summoned helpers. */
    public int summoner = -1;

    public EntityFaction(World w) {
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
        this.dataManager.register(KIND, (byte) 0);
        this.dataManager.register(BOSS, false);
        this.dataManager.register(ELEM, (byte) 0);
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
        int k = this.kind();
        // a mage's apprentices, a bearer's legionaries: the rank and file of its faction
        int m = k == PRIEST ? CULTIST : (k == BEARER ? LEGIONARY : k);
        return create(this.world, m, false, this.posX, this.posY, this.posZ);
    }

    /** Makes this (non-boss) mob an elite with the given affixes. */
    public EntityFaction elite(int mask) {
        if (!this.isBoss() && mask != 0) {
            Affixes.apply(this, mask, ELITE_HP, this.getName());
            this.eliteXp();
        }
        return this;
    }

    void eliteXp() {
        this.experienceValue = Affixes.xp(this.affixes(), this.experienceValue);
    }

    public int kind() {
        return Math.max(0, Math.min(KINDS - 1, this.dataManager.get(KIND)));
    }

    public int faction() {
        return FACTION[this.kind()];
    }

    public boolean isBoss() {
        return this.dataManager.get(BOSS);
    }

    public int element() {
        return Math.max(0, Math.min(4, this.dataManager.get(ELEM)));
    }

    public boolean aiming() {
        return this.dataManager.get(AIMING);
    }

    public float scale() {
        return this.isBoss() ? BOSS_SCALE[this.kind()] : 1.0f;
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (KIND.equals(key) || BOSS.equals(key)) {
            this.resize();
        }
    }

    private void resize() {
        int k = this.kind();
        this.setSize(WIDTH[k] * this.scale(), HEIGHT[k] * this.scale());
    }

    /** A ready-to-spawn faction mob at (x, y, z). */
    public static EntityFaction create(World w, int kind, boolean boss, double x, double y, double z) {
        EntityFaction f = new EntityFaction(w);
        f.setLocationAndAngles(x, y, z, w.rand.nextFloat() * 360.0f, 0.0f);
        f.setup(kind, boss);
        return f;
    }

    public void setup(int kind, boolean boss) {
        this.dataManager.set(KIND, (byte) kind);
        this.dataManager.set(BOSS, boss && BOSS_HP[kind] > 0);
        this.dataManager.set(ELEM, (byte) elementFor(this.world, new BlockPos(this)));
        this.resize();
        long week = EntityUAZombie.week(this.world);
        double hp = this.isBoss() ? BOSS_HP[kind] * Balance.get().bossHealth : HP[kind];
        hp *= 1.0 + Balance.get().weeklyHealth * Math.min(10, week);
        double dmg = DMG[kind] * (this.isBoss() ? 1.8 : 1.0) * (1.0 + Balance.get().weeklyDamage * Math.min(10, week));
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(dmg);
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(ARMOR[kind] + (this.isBoss() ? 6.0 : 0.0));
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(SPEED[kind]);
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(this.isBoss() ? 0.9 : (kind == BEARER || kind == BOAR ? 0.5 : 0.0));
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(this.isBoss() ? 40.0 : 28.0);
        this.setHealth(this.getMaxHealth());
        this.experienceValue = this.isBoss() ? 300 : (kind == PRIEST || kind == BEARER || kind == MAGE ? 15 : 8);
        if (this.isBoss()) {
            this.setCustomNameTag(BOSS_NAME[kind]);
            this.enablePersistence();
        }
        this.equip();
    }

    static int elementFor(World w, BlockPos p) {
        if (w.provider.getDimension() == -1) {
            return 0;
        }
        Biome b = w.getBiome(p);
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.SNOWY) || BiomeDictionary.hasType(b, BiomeDictionary.Type.COLD)) {
            return 1;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.HOT) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SANDY)) {
            return 0;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.MOUNTAIN) || BiomeDictionary.hasType(b, BiomeDictionary.Type.HILLS) || BiomeDictionary.hasType(b, BiomeDictionary.Type.PLAINS)) {
            return 2;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.FOREST) || BiomeDictionary.hasType(b, BiomeDictionary.Type.JUNGLE) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SWAMP)) {
            return 3;
        }
        return 4;
    }

    private void equip() {
        int k = this.kind();
        boolean b = this.isBoss();
        ItemStack main = ItemStack.EMPTY, off = ItemStack.EMPTY, head = ItemStack.EMPTY, chest = ItemStack.EMPTY;
        switch (k) {
            case CULTIST:
                main = new ItemStack(Items.IRON_SWORD);
                break;
            case PRIEST:
                main = new ItemStack(Items.BLAZE_ROD);
                head = b ? new ItemStack(Items.GOLDEN_HELMET) : ItemStack.EMPTY;
                break;
            case LEGIONARY:
                main = new ItemStack(Items.IRON_SWORD);
                off = new ItemStack(Items.SHIELD);
                head = new ItemStack(Items.IRON_HELMET);
                break;
            case BONE_ARCHER:
                main = new ItemStack(Items.BOW);
                head = new ItemStack(Items.CHAINMAIL_HELMET);
                break;
            case BEARER:
                main = new ItemStack(b ? Items.DIAMOND_SWORD : Items.STONE_AXE);
                off = new ItemStack(Items.SHIELD);
                head = new ItemStack(b ? Items.DIAMOND_HELMET : Items.IRON_HELMET);
                chest = new ItemStack(Items.IRON_CHESTPLATE);
                break;
            case MAGE:
                main = new ItemStack(Items.STICK);
                break;
            default:
        }
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, main);
        this.setItemStackToSlot(EntityEquipmentSlot.OFFHAND, off);
        this.setItemStackToSlot(EntityEquipmentSlot.HEAD, head);
        this.setItemStackToSlot(EntityEquipmentSlot.CHEST, chest);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AICast(this));
        this.tasks.addTask(2, new AICharge(this));
        this.tasks.addTask(3, new EntityAILeapAtTarget(this, 0.4f) {
            @Override
            public boolean shouldExecute() {
                return EntityFaction.this.kind() == SPIDER && super.shouldExecute();
            }
        });
        this.tasks.addTask(4, new EntityAIAttackMelee(this, 1.1, false) {
            @Override
            public boolean shouldExecute() {
                return !EntityFaction.this.ranged() && super.shouldExecute();
            }
        });
        this.tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 1.0));
        this.tasks.addTask(6, new EntityAIWanderAvoidWater(this, 0.7));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 10.0f));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget<>(this, EntityClanNPC.class, true));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget<>(this, EntityMercenary.class, true));
    }

    boolean ranged() {
        int k = this.kind();
        return k == PRIEST || k == BONE_ARCHER || k == MAGE;
    }

    @Override
    public boolean isOnLadder() {
        return this.kind() == SPIDER && this.collidedHorizontally || super.isOnLadder();
    }

    @Override
    public void fall(float distance, float mult) {
        if (this.kind() != SPIDER && this.kind() != BURROWER) {
            super.fall(distance, mult);
        }
    }

    @Override
    protected boolean canDespawn() {
        return !this.isBoss() && !Affixes.isChampion(this) && this.lair < 0 && this.summoner < 0 && super.canDespawn();
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        Entity a = src.getTrueSource();
        if (a instanceof EntityFaction && ((EntityFaction) a).faction() == this.faction()) {
            return false;
        }
        if (this.kind() == BURROWER && this.isInvisible()) {
            return false;
        }
        amount = Affixes.onHurt(this, src, amount);
        return super.attackEntityFrom(src, amount);
    }

    @Override
    public boolean attackEntityAsMob(Entity t) {
        boolean hit = super.attackEntityAsMob(t);
        if (!hit || !(t instanceof EntityLivingBase)) {
            return hit;
        }
        EntityLivingBase l = (EntityLivingBase) t;
        Affixes.onAttack(this, l);
        switch (this.kind()) {
            case CULTIST:
                this.heal(2.0f);
                break;
            case SPIDER:
                l.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 0));
                break;
            case BOAR:
                this.push(l, this.isBoss() ? 1.6 : 1.0, 0.4);
                break;
            case BEARER:
                if (this.isBoss()) {
                    this.push(l, 1.4, 0.3);
                }
                break;
            case BURROWER:
                l.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 100, 1));
                break;
            default:
        }
        return true;
    }

    void push(EntityLivingBase t, double h, double up) {
        Vec3d v = new Vec3d(t.posX - this.posX, 0.0, t.posZ - this.posZ).normalize();
        if (t instanceof EntityPlayerMP) {
            SkillShapes.launch((EntityPlayerMP) t, t.motionX + v.x * h, up, t.motionZ + v.z * h);
        } else {
            t.addVelocity(v.x * h, up, v.z * h);
            t.velocityChanged = true;
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.world.isRemote) {
            return;
        }
        if (this.bar != null) {
            this.bar.setPercent(this.getHealth() / this.getMaxHealth());
        }
        Affixes.tick(this);
        if (this.ticksExisted % 20 != 0) {
            return;
        }
        int k = this.kind();
        if (k == BEARER) {
            for (EntityFaction f : this.world.getEntitiesWithinAABB(EntityFaction.class, this.getEntityBoundingBox().grow(8.0), e -> e.faction() == F_LEGION && e != this)) {
                f.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 60, this.isBoss() ? 1 : 0));
                f.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 0));
            }
        }
        if (k == BURROWER) {
            this.burrow();
        }
        if (this.isBoss()) {
            this.bossTick();
        }
    }

    /** The Burrower hides underground and comes up next to its target. */
    private void burrow() {
        EntityLivingBase t = this.getAttackTarget();
        if (this.isInvisible()) {
            if (--this.cd2 <= 0) {
                this.setInvisible(false);
                if (t != null && this.world.isAirBlock(new BlockPos(t).up())) {
                    this.setPositionAndUpdate(t.posX + this.rand.nextGaussian(), t.posY, t.posZ + this.rand.nextGaussian());
                }
                ((WorldServer) this.world).spawnParticle(EnumParticleTypes.BLOCK_CRACK, this.posX, this.posY + 0.2, this.posZ, 30, 0.6, 0.2, 0.6, 0.1,
                        net.minecraft.block.Block.getStateId(net.minecraft.init.Blocks.STONE.getDefaultState()));
                this.playSound(SoundEvents.BLOCK_GRAVEL_BREAK, 1.0f, 0.6f);
            }
            return;
        }
        if (t != null && --this.cd <= 0 && this.getDistanceSq(t) > 25.0 && this.onGround) {
            this.cd = 8;
            this.cd2 = 2;
            this.setInvisible(true);
            this.playSound(SoundEvents.BLOCK_GRAVEL_BREAK, 1.0f, 0.5f);
        }
    }

    private List<EntityPlayer> playersNear(double r) {
        return this.world.getEntitiesWithinAABB(EntityPlayer.class, this.getEntityBoundingBox().grow(r), p -> p.isEntityAlive() && !p.isCreative() && !p.isSpectator());
    }

    private void bossTick() {
        int k = this.kind();
        boolean low = this.getHealth() < this.getMaxHealth() * 0.5f;
        ++this.cd2;
        switch (k) {
            case PRIEST:
                if (this.cd2 % 10 == 0) {
                    this.raiseDue = true;
                }
                if (this.raiseDue) {
                    this.raiseDue = this.summon(3, 6) == 0;
                }
                if (this.cd2 % 5 == 0) {
                    float healed = 0.0f;
                    for (EntityPlayer p : this.playersNear(6.0)) {
                        p.attackEntityFrom(DamageSource.causeIndirectMagicDamage(this, this), 6.0f);
                        healed += 3.0f;
                    }
                    this.heal(healed);
                    ((WorldServer) this.world).spawnParticle(EnumParticleTypes.SPELL_WITCH, this.posX, this.posY + 1.0, this.posZ, 60, 3.0, 0.5, 3.0, 0.0);
                }
                if (low && !this.phase2) {
                    this.phase2 = true;
                    this.setAbsorptionAmount(60.0f);
                    this.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 400, 1));
                    this.shout("The Undying protect me!");
                }
                break;
            case BEARER:
                if (this.cd2 % 8 == 0) {
                    int legion = this.world.getEntitiesWithinAABB(EntityFaction.class, this.getEntityBoundingBox().grow(16.0), e -> e.faction() == F_LEGION && e != this).size();
                    if (legion < 4) {
                        this.summonKind(LEGIONARY, 2);
                        this.shout("Legion, form up!");
                    }
                }
                break;
            case BOAR:
                if (this.cd2 % 6 == 0 && this.onGround) {
                    for (EntityPlayer p : this.playersNear(5.0)) {
                        p.attackEntityFrom(DamageSource.causeMobDamage(this), 8.0f);
                        this.push(p, 0.8, 0.7);
                    }
                    ((WorldServer) this.world).spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, this.posX, this.posY + 0.2, this.posZ, 4, 1.5, 0.1, 1.5, 0.0);
                    this.playSound(ModSounds.ev("explode", SoundEvents.ENTITY_GENERIC_EXPLODE), 1.0f, 0.6f);
                }
                break;
            case MAGE:
                if (low && !this.phase2) {
                    this.phase2 = true;
                    this.summonKind(MAGE, 2);
                    this.shout("Apprentices, to me!");
                }
                break;
            default:
        }
    }

    private void shout(String s) {
        for (EntityPlayer p : this.playersNear(32.0)) {
            p.sendMessage(new TextComponentString("\u00a75" + this.getName() + ": \u00a7d" + s));
        }
    }

    /**
     * A place for a raised zombie: two air blocks over solid ground, within 3 blocks of the caster and one block up
     * or down, so a priest on a slope, by a tree or at a riverbank still finds room. Null when nothing fits.
     */
    private BlockPos summonSpot() {
        BlockPos base = new BlockPos(this.posX, this.posY, this.posZ);
        for (int tries = 0; tries < 8; ++tries) {
            BlockPos c = base.add(this.rand.nextInt(7) - 3, 0, this.rand.nextInt(7) - 3);
            for (int dy : new int[]{0, 1, -1, -2, -3}) {
                BlockPos p = c.up(dy);
                if (this.world.isAirBlock(p) && this.world.isAirBlock(p.up()) && this.world.getBlockState(p.down()).getMaterial().isSolid()) {
                    return p;
                }
            }
        }
        return null;
    }

    /** Raises zombies around the caster (counts its living summons). Returns how many rose, or -1 when it already has its cap. */
    int summon(int n, int cap) {
        int mine = this.world.getEntitiesWithinAABB(EntityUAZombie.class, this.getEntityBoundingBox().grow(24.0), z -> z.getEntityData().getInteger("ua_summoner") == this.getEntityId()).size();
        if (mine >= cap) {
            return -1;
        }
        int raised = 0;
        for (int i = 0; i < n && mine < cap; ++i, ++mine) {
            BlockPos p = this.summonSpot();
            if (p == null) {
                continue;
            }
            ++raised;
            EntityUAZombie z = new EntityUAZombie(this.world);
            z.setLocationAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.0f, 0.0f);
            z.setup(this.rand.nextInt(3) == 0 ? ZType.RUNNER : ZType.WALKER, 0, true, false);
            z.getEntityData().setInteger("ua_summoner", this.getEntityId());
            z.setAttackTarget(this.getAttackTarget());
            this.world.spawnEntity(z);
            this.getEntityData().setInteger("ua_raised", this.getEntityData().getInteger("ua_raised") + 1);
            ((WorldServer) this.world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, z.posX, z.posY + 0.5, z.posZ, 12, 0.3, 0.5, 0.3, 0.02);
        }
        return raised;
    }

    void summonKind(int kind, int n) {
        for (int i = 0; i < n; ++i) {
            double a = this.rand.nextDouble() * Math.PI * 2.0;
            BlockPos p = new BlockPos(this.posX + Math.cos(a) * 2.5, this.posY, this.posZ + Math.sin(a) * 2.5);
            if (!this.world.isAirBlock(p) || !this.world.isAirBlock(p.up())) {
                continue;
            }
            EntityFaction f = create(this.world, kind, false, p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            f.summoner = this.getEntityId();
            f.setAttackTarget(this.getAttackTarget());
            this.world.spawnEntity(f);
        }
    }

    /** A magic bolt from a priest or mage: instant, needs line of sight, with the caster's element. */
    void bolt(EntityLivingBase t) {
        float dmg = (float) this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() + 1.0f;
        WorldServer ws = (WorldServer) this.world;
        Vec3d from = new Vec3d(this.posX, this.posY + this.getEyeHeight() * 0.9, this.posZ);
        Vec3d to = new Vec3d(t.posX, t.posY + t.height * 0.6, t.posZ);
        Vec3d d = to.subtract(from);
        int steps = (int) Math.max(2, d.lengthVector() * 2.0);
        EnumParticleTypes fx = this.kind() == PRIEST ? EnumParticleTypes.SPELL_WITCH : new EnumParticleTypes[]{EnumParticleTypes.FLAME, EnumParticleTypes.SNOW_SHOVEL,
                EnumParticleTypes.CRIT_MAGIC, EnumParticleTypes.VILLAGER_HAPPY, EnumParticleTypes.PORTAL}[this.element()];
        for (int i = 0; i <= steps; ++i) {
            Vec3d p = from.add(d.scale(i / (double) steps));
            ws.spawnParticle(fx, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
        this.swingArm(EnumHand.MAIN_HAND);
        t.hurtResistantTime = 0;
        if (!t.attackEntityFrom(DamageSource.causeIndirectMagicDamage(this, this), dmg)) {
            return;
        }
        if (this.kind() == PRIEST) {
            this.heal(dmg * 0.5f);
            return;
        }
        switch (this.element()) {
            case 0:
                t.setFire(3);
                break;
            case 1:
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                break;
            case 2:
                t.attackEntityFrom(DamageSource.LIGHTNING_BOLT, dmg * 0.5f);
                break;
            case 3:
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 0));
                break;
            default:
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 80, 0));
        }
        this.playSound(ModSounds.ev(new String[]{"magic_fire", "magic_ice", "magic_lightning", "magic_poison", "magic_shadow"}[this.element()], SoundEvents.EVOCATION_ILLAGER_CAST_SPELL), 0.8f, 1.2f);
    }

    /** Short teleport away from a target that got too close. */
    boolean blink(EntityLivingBase t) {
        for (int tries = 0; tries < 8; ++tries) {
            double a = Math.atan2(this.posZ - t.posZ, this.posX - t.posX) + (this.rand.nextDouble() - 0.5) * 1.6;
            double r = 7.0 + this.rand.nextDouble() * 4.0;
            double x = this.posX + Math.cos(a) * r, z = this.posZ + Math.sin(a) * r;
            if (this.attemptTeleport(x, this.posY, z)) {
                this.playSound(ModSounds.ev("blink_rift", SoundEvents.ENTITY_ENDERMEN_TELEPORT), 0.8f, 1.3f);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        if (!recentlyHit || this.summoner >= 0) {
            return;
        }
        Loot.roll(LOOT[this.kind()], this, looting);
        if (Affixes.isElite(this)) {
            Loot.roll(LOOT[this.kind()], this, looting);
            if (this.rand.nextInt(100) < 5 + Loot.cfg.eliteBonus * 2) {
                this.entityDropItem(new ItemStack(ModItems.RELIC_SHARD), 0.5f);
            }
        }
        if (Affixes.isChampion(this)) {
            Loot.roll(LOOT[this.kind()], this, looting);
            this.entityDropItem(new ItemStack(ModItems.RELIC_SHARD), 0.5f);
        }
        if (this.isBoss()) {
            Loot.roll("faction_boss", this, looting);
            this.entityDropItem(Martial.manual(FactionLairs.MANUAL[this.faction()]), 0.5f);
        }
    }

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        Affixes.onDeath(this, cause);
        if (!this.world.isRemote && this.isBoss() && this.lair >= 0) {
            FactionLairs.bossDied(this.world, this.lair, cause.getTrueSource());
        }
    }

    @Override
    public boolean isNonBoss() {
        return !this.isBoss();
    }

    @Override
    public void addTrackingPlayer(EntityPlayerMP p) {
        super.addTrackingPlayer(p);
        Affixes.track(this, p, true);
        if (this.isBoss()) {
            if (this.bar == null) {
                this.bar = new BossInfoServer(this.getDisplayName(), BossInfo.Color.PURPLE, BossInfo.Overlay.NOTCHED_10);
            }
            this.bar.addPlayer(p);
        }
    }

    @Override
    public void removeTrackingPlayer(EntityPlayerMP p) {
        super.removeTrackingPlayer(p);
        Affixes.track(this, p, false);
        if (this.bar != null) {
            this.bar.removePlayer(p);
        }
    }

    @Override
    public String getName() {
        if (this.hasCustomName()) {
            return this.getCustomNameTag();
        }
        return this.kind() == MAGE ? ELEMENT[this.element()] + " " + NAME[MAGE] : NAME[this.kind()];
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setByte("UAKind", (byte) this.kind());
        n.setBoolean("UABoss", this.isBoss());
        n.setByte("UAElem", (byte) this.element());
        n.setInteger("UALair", this.lair);
        n.setBoolean("UAPhase2", this.phase2);
        n.setBoolean("UASummoned", this.summoner >= 0);
        n.setInteger("UAAffix", this.affixes());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        this.dataManager.set(KIND, n.getByte("UAKind"));
        this.dataManager.set(BOSS, n.getBoolean("UABoss"));
        this.dataManager.set(ELEM, n.getByte("UAElem"));
        this.lair = n.hasKey("UALair") ? n.getInteger("UALair") : -1;
        this.phase2 = n.getBoolean("UAPhase2");
        this.summoner = n.getBoolean("UASummoned") ? 0 : -1;
        this.dataManager.set(AFFIX, n.getInteger("UAAffix"));
        this.resize();
    }

    /** Priests, archers and mages keep their distance and cast or shoot. */
    static class AICast extends EntityAIBase {
        private final EntityFaction f;
        private int cd, heal;
        /** Ticks until the path to the target is worked out again (not every tick: pathfinding is the costliest AI step). */
        private int repath;

        AICast(EntityFaction f) {
            this.f = f;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.f.getAttackTarget();
            return this.f.ranged() && t != null && t.isEntityAlive() && this.f.getDistanceSq(t) < 576.0;
        }

        @Override
        public void startExecuting() {
            this.f.dataManager.set(AIMING, true);
        }

        @Override
        public void resetTask() {
            this.f.dataManager.set(AIMING, false);
        }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.f.getAttackTarget();
            if (t == null) {
                return;
            }
            double d = this.f.getDistanceSq(t);
            boolean see = this.f.getEntitySenses().canSee(t);
            this.f.getLookHelper().setLookPositionWithEntity(t, 30.0f, 30.0f);
            if (see && d < 144.0 && d > 25.0) {
                this.f.getNavigator().clearPath();
                this.repath = 0;
            } else if (d <= 25.0 && this.f.kind() != BONE_ARCHER) {
                if (--this.f.blinkCd <= 0 && this.f.kind() == MAGE && this.f.blink(t)) {
                    this.f.blinkCd = this.f.isBoss() ? 60 : 100;
                }
            } else if (--this.repath <= 0) {
                this.repath = 10;
                this.f.getNavigator().tryMoveToEntityLiving(t, 1.0);
            }
            int k = this.f.kind();
            if (k == PRIEST && --this.heal <= 0) {
                this.heal = 100;
                for (EntityFaction o : this.f.world.getEntitiesWithinAABB(EntityFaction.class, this.f.getEntityBoundingBox().grow(8.0), e -> e.faction() == F_CULT)) {
                    o.heal(3.0f);
                }
                if (!this.f.isBoss()) {
                    this.f.summon(1, 2);
                }
            }
            if (--this.cd > 0 || !see) {
                return;
            }
            if (k == BONE_ARCHER) {
                this.cd = 35;
                EntityTippedArrow a = new EntityTippedArrow(this.f.world, this.f);
                double dx = t.posX - this.f.posX, dz = t.posZ - this.f.posZ;
                double dy = t.getEntityBoundingBox().minY + t.height / 3.0 - a.posY;
                a.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6f, 5.0f);
                a.setDamage(this.f.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * 0.6);
                a.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
                this.f.playSound(ModSounds.ev("bow_release", SoundEvents.ENTITY_SKELETON_SHOOT), 1.0f, 1.0f);
                this.f.world.spawnEntity(a);
                return;
            }
            this.cd = k == PRIEST ? 50 : 40;
            this.f.bolt(t);
            if (this.f.isBoss() && k == MAGE) {
                int more = 0;
                for (EntityPlayer p : this.f.world.getEntitiesWithinAABB(EntityPlayer.class, this.f.getEntityBoundingBox().grow(16.0), p -> p != t && p.isEntityAlive() && !p.isCreative())) {
                    if (more++ < 2 && this.f.getEntitySenses().canSee(p)) {
                        this.f.bolt(p);
                    }
                }
            }
        }
    }

    /** Boars charge at targets a few blocks away. */
    static class AICharge extends EntityAIBase {
        static final int WINDUP = 14;
        private final EntityFaction f;
        private int time, cd;
        private Vec3d dir;

        AICharge(EntityFaction f) {
            this.f = f;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.f.getAttackTarget();
            if (this.f.kind() != BOAR || t == null || --this.cd > 0 || !this.f.onGround) {
                return false;
            }
            double d = this.f.getDistanceSq(t);
            return d > 16.0 && d < 196.0 && this.f.getEntitySenses().canSee(t);
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.time > 0;
        }

        @Override
        public void startExecuting() {
            EntityLivingBase t = this.f.getAttackTarget();
            this.dir = new Vec3d(t.posX - this.f.posX, 0.0, t.posZ - this.f.posZ).normalize();
            // paws the ground and lowers its head first (red flash: dodge, it cannot be parried)
            this.time = WINDUP + 20;
            this.cd = this.f.isBoss() ? 60 : 100;
            MobAnim.play(this.f, "boar.charge");
            this.f.playSound(SoundEvents.ENTITY_PIG_AMBIENT, 1.2f, 0.5f);
        }

        @Override
        public void resetTask() {
            if (MobAnim.playing(this.f) == MobAnim.get("boar.charge")) {
                MobAnim.stop(this.f);
            }
        }

        @Override
        public void updateTask() {
            --this.time;
            this.f.getNavigator().clearPath();
            if (this.time >= 20) {
                // the wind-up: turn to the target, stamp, stay put
                EntityLivingBase t = this.f.getAttackTarget();
                if (t != null) {
                    this.dir = new Vec3d(t.posX - this.f.posX, 0.0, t.posZ - this.f.posZ).normalize();
                }
                this.f.rotationYaw = (float) (MathHelper.atan2(this.dir.z, this.dir.x) * 180.0 / Math.PI) - 90.0f;
                this.f.renderYawOffset = this.f.rotationYaw;
                this.f.motionX = 0.0;
                this.f.motionZ = 0.0;
                if (this.time == 20) {
                    this.f.playSound(SoundEvents.ENTITY_PIG_DEATH, 1.2f, 0.5f);
                }
                return;
            }
            this.f.rotationYaw = (float) (MathHelper.atan2(this.dir.z, this.dir.x) * 180.0 / Math.PI) - 90.0f;
            this.f.renderYawOffset = this.f.rotationYaw;
            double sp = this.f.isBoss() ? 0.55 : 0.45;
            this.f.motionX = this.dir.x * sp;
            this.f.motionZ = this.dir.z * sp;
            for (EntityLivingBase hit : this.f.world.getEntitiesWithinAABB(EntityLivingBase.class, this.f.getEntityBoundingBox().grow(0.4), e -> e != this.f && !(e instanceof EntityFaction))) {
                float dmg = (float) this.f.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * 1.3f;
                CombatActive.runRawHit(true, () -> hit.attackEntityFrom(DamageSource.causeMobDamage(this.f), dmg));
                this.f.push(hit, 1.5, 0.5);
                this.time = 0;
            }
            if (this.f.collidedHorizontally) {
                this.time = 0;
            }
        }
    }
}
