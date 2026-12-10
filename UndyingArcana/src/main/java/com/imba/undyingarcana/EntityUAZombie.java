/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Bench;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.CombatActive;
import com.imba.undyingarcana.EntityAcidSpit;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.ItemGun;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SupplyOrbs;
import com.imba.undyingarcana.ZType;
import com.imba.undyingarcana.ZombieDirector;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAreaEffectCloud;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializer;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class EntityUAZombie
extends EntityMob {
    private static final DataParameter<Byte> TYPE = EntityDataManager.createKey(EntityUAZombie.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Byte> AFFIX = EntityDataManager.createKey(EntityUAZombie.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Byte> ANIM_STATE = EntityDataManager.createKey(EntityUAZombie.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Integer> ANIM_START = EntityDataManager.createKey(EntityUAZombie.class, (DataSerializer)DataSerializers.VARINT);
    private static final DataParameter<Byte> ANIM_DUR = EntityDataManager.createKey(EntityUAZombie.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Byte> VARIANT = EntityDataManager.createKey(EntityUAZombie.class, (DataSerializer)DataSerializers.BYTE);
    public static final int SHIELDED = 1;
    public static final int SWIFT = 2;
    public static final int VAMPIRIC = 4;
    public static final int SPLITTER = 8;
    public static final int BOMBER = 16;
    public static final int WARDED = 32;
    public static final String[] AFFIX_NAMES = new String[]{"Shielded", "Swift", "Vampiric", "Splitter", "Bomber", "Warded"};
    public boolean night;
    public boolean bloodMoon;
    public UUID owner;
    private boolean scaled;
    private int week;
    private BlockPos investigate;
    private long investigateUntil;
    private double nearSq = 0.0;
    private long lastHurt = -1000L;
    long resistFxAt = -1000L;
    private long nextSkill;
    private long fuseEnd = -1L;
    private boolean shieldRefilled;
    private double lastX;
    private double lastZ;
    int stuck;
    boolean sieging;
    BlockPos siegePos;

    public EntityUAZombie(World w) {
        super(w);
        this.setSize(0.6f, 1.95f);
        ((PathNavigateGround)this.getNavigator()).setBreakDoors(true);
    }

    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(TYPE, (byte)0);
        this.dataManager.register(AFFIX, (byte)0);
        this.dataManager.register(ANIM_STATE, (byte)0);
        this.dataManager.register(ANIM_START, 0);
        this.dataManager.register(ANIM_DUR, (byte)10);
        this.dataManager.register(VARIANT, (byte)0);
    }

    public void playAnim(int state, int durationTicks) {
        if (this.world.isRemote) {
            return;
        }
        this.dataManager.set(ANIM_STATE, (byte)state);
        this.dataManager.set(ANIM_START, this.ticksExisted);
        this.dataManager.set(ANIM_DUR, (byte)Math.max(1, Math.min(120, durationTicks)));
    }

    public int animState() {
        return ((Byte)this.dataManager.get(ANIM_STATE)).byteValue();
    }

    public int animStart() {
        return (Integer)this.dataManager.get(ANIM_START);
    }

    public int animDur() {
        return Math.max(1, ((Byte)this.dataManager.get(ANIM_DUR)).byteValue());
    }

    public ZType type() {
        return ZType.of(((Byte)this.dataManager.get(TYPE)).byteValue());
    }

    /** Biome form, see BiomeZombies. */
    public int variant() {
        return Math.max(0, Math.min(BiomeZombies.NAMES.length - 1, ((Byte)this.dataManager.get(VARIANT)).byteValue()));
    }

    public void setVariant(int v) {
        this.dataManager.set(VARIANT, (byte)v);
    }

    public int affixes() {
        return ((Byte)this.dataManager.get(AFFIX)).byteValue();
    }

    public boolean has(int affix) {
        return (this.affixes() & affix) != 0;
    }

    public boolean isElite() {
        return this.affixes() != 0;
    }

    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (VARIANT.equals(key)) {
            this.isImmuneToFire = this.variant() == BiomeZombies.CINDER;
        }
        if (TYPE.equals(key)) {
            ZType t = this.type();
            this.setSize(t.width, t.height);
        }
    }

    public EntityUAZombie setup(ZType t, int affixes, boolean night, boolean bloodMoon) {
        this.dataManager.set(TYPE, (byte)t.ordinal());
        this.dataManager.set(AFFIX, (byte)affixes);
        this.setSize(t.width, t.height);
        this.night = night;
        this.bloodMoon = bloodMoon;
        this.scaled = false;
        this.scale();
        return this;
    }

    public static long week(World w) {
        return Math.min(12L, w.getWorldTime() / 168000L);
    }

    private void scale() {
        if (this.scaled || this.world.isRemote) {
            return;
        }
        this.scaled = true;
        ZType t = this.type();
        this.week = (int)EntityUAZombie.week(this.world);
        double hp = t.health * (1.0 + Balance.get().weeklyHealth * (double)this.week) * (this.isElite() ? 2.0 : 1.0);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(t.damage * (1.0 + Balance.get().weeklyDamage * (double)this.week) * (this.isElite() ? 1.3 : 1.0));
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(t.speed * (this.has(2) ? 1.4 : 1.0));
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(Math.min(30.0, t.armor + Math.min(6.0, 0.5 * (double)this.week)));
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).setBaseValue(t.toughness);
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(t.kbResist);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(this.bloodMoon ? 48.0 : 35.0);
        this.setHealth(this.getMaxHealth());
        if (this.has(1)) {
            this.setAbsorptionAmount((float)hp * 0.4f);
        }
        this.experienceValue = t.xp * (this.isElite() ? 3 : 1);
        if (this.isElite()) {
            StringBuilder sb = new StringBuilder("\u00a76");
            for (int i = 0; i < AFFIX_NAMES.length; ++i) {
                if ((this.affixes() & 1 << i) == 0) continue;
                sb.append(AFFIX_NAMES[i]).append(' ');
            }
            if (this.variant() != 0) {
                sb.append(BiomeZombies.NAMES[this.variant()]).append(' ');
            }
            this.setCustomNameTag(sb.append(t.display()).toString());
        }
    }

    public float magicResist() {
        return Math.min(0.8f, this.type().magicResist + Math.min(0.25f, 0.02f * (float)this.week) * (float)(this.type().magicResist > 0.0f ? 1 : 0) + (this.has(32) ? 0.4f : 0.0f));
    }

    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(35.0);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.22);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(4.0);
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(2.0);
    }

    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AIBreakThrough(this));
        this.tasks.addTask(1, new AISiege(this));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.0, false));
        this.tasks.addTask(4, new AIInvestigate(this));
        this.tasks.addTask(7, new EntityAIWanderAvoidWater(this, 0.8));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0f));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget((EntityCreature)this, true, new Class[0]));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityPlayer>((EntityCreature)this, EntityPlayer.class, true));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget<EntityVillager>((EntityCreature)this, EntityVillager.class, false));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget<EntityClanNPC>((EntityCreature)this, EntityClanNPC.class, true));
    }

    boolean isMovementBlockedPublic() {
        return this.isMovementBlocked();
    }

    protected boolean isMovementBlocked() {
        if (super.isMovementBlocked()) {
            return true;
        }
        if (this.world.isRemote || this.world.getTotalWorldTime() - this.lastHurt < 100L) {
            return false;
        }
        if (this.nearSq > 4096.0) {
            return true;
        }
        return this.nearSq > 1024.0 && (this.ticksExisted & 1) == 0;
    }

    public void onLivingUpdate() {
        if (!this.world.isRemote && this.animState() != 0 && this.ticksExisted - this.animStart() >= this.animDur()) {
            this.dataManager.set(ANIM_STATE, (byte)0);
        }
        if (!this.world.isRemote && this.ticksExisted % 10 == 0) {
            EntityPlayer p = this.world.getClosestPlayerToEntity(this, -1.0);
            double d = this.nearSq = p == null ? Double.MAX_VALUE : this.getDistanceSq(p);
            if (this.ticksExisted % 20 == 0) {
                double moved = (this.posX - this.lastX) * (this.posX - this.lastX) + (this.posZ - this.lastZ) * (this.posZ - this.lastZ);
                this.stuck = (this.getAttackTarget() != null || this.sieging) && moved < 0.04 ? this.stuck + 1 : 0;
                this.lastX = this.posX;
                this.lastZ = this.posZ;
                this.directorRules();
            }
        }
        super.onLivingUpdate();
    }

    private void directorRules() {
        if (this.isNoDespawnRequired()) {
            return;
        }
        if (this.nearSq > 9216.0 && this.canDespawn()) {
            this.setDead();
            return;
        }
        if (!this.night && !this.bloodMoon) {
            return;
        }
        long t = this.world.getWorldTime() % 24000L;
        if (t < 12000L && this.variant() != BiomeZombies.HUSK && !this.isImmuneToFire() && this.world.canSeeSky(new BlockPos(this.posX, this.posY + (double)this.getEyeHeight(), this.posZ))) {
            this.setFire(8);
            if (this.nearSq > 576.0 && this.rand.nextInt(10) == 0) {
                this.setDead();
            }
        }
    }

    protected boolean canDespawn() {
        return !this.isElite() || this.night || this.bloodMoon || this.getHealth() >= this.getMaxHealth();
    }

    public void investigate(BlockPos pos, int ticks) {
        this.investigate = pos;
        this.investigateUntil = this.world.getTotalWorldTime() + (long)ticks;
    }

    protected void updateAITasks() {
        EntityLivingBase target;
        super.updateAITasks();
        this.scale();
        long now = this.world.getTotalWorldTime();
        if (this.has(1) && !this.shieldRefilled && this.getHealth() < this.getMaxHealth() * 0.5f) {
            this.shieldRefilled = true;
            this.setAbsorptionAmount(this.getMaxHealth() * 0.3f);
            Fx.at(this.world, 34, 12, this.posX, this.posY + (double)this.height * 0.5, this.posZ, (double)this.width * 1.6);
        }
        if ((target = this.getAttackTarget()) == null || !target.isEntityAlive()) {
            this.fuseEnd = -1L;
            return;
        }
        double d2 = this.getDistanceSq(target);
        switch (this.type()) {
            case RUNNER: {
                if (now < this.nextSkill || !this.onGround || !(d2 > 9.0) || !(d2 < 64.0) || !this.getEntitySenses().canSee(target)) break;
                Vec3d v = new Vec3d(target.posX - this.posX, 0.0, target.posZ - this.posZ).normalize();
                this.motionX = v.x * 0.75;
                this.motionZ = v.z * 0.75;
                this.motionY = 0.42;
                this.nextSkill = now + 60L;
                break;
            }
            case BRUTE: {
                if (now < this.nextSkill || !(d2 < 16.0) || !this.onGround) break;
                this.slam();
                this.nextSkill = now + 160L;
                break;
            }
            case SCREAMER: {
                if (now < this.nextSkill || !(d2 < 576.0) || !this.getEntitySenses().canSee(target)) break;
                Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.ghast.scream", 2.5f, 0.55f);
                Fx.at(this.world, Fx.v(2, 1), 10, this.posX, this.posY + (double)this.height * 0.85, this.posZ, 3.0);
                this.swingArm(EnumHand.MAIN_HAND);
                ZombieDirector.noise(this.world, this.posX, this.posY, this.posZ, 32.0, target, true);
                this.nextSkill = now + 300L;
                break;
            }
            case SPITTER: {
                if (now < this.nextSkill || !(d2 > 9.0) || !(d2 < 256.0) || !this.getEntitySenses().canSee(target)) break;
                EntityAcidSpit s = new EntityAcidSpit(this.world, this, (float)this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * 1.4f);
                double dx = target.posX - this.posX;
                double dz = target.posZ - this.posZ;
                double dy = target.posY + (double)target.height * 0.5 - s.posY;
                s.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.12, dz, 1.1f, 4.0f);
                this.world.spawnEntity(s);
                Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.llama.spit", 1.2f, 0.7f);
                this.swingArm(EnumHand.MAIN_HAND);
                this.nextSkill = now + 50L;
                break;
            }
            case BLOATER: {
                if (this.fuseEnd < 0L && d2 < 5.76) {
                    this.fuseEnd = now + 20L;
                    Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.creeper.primed", 1.2f, 0.6f);
                    Fx.at(this.world, 8, 13, this.posX, this.posY + (double)this.height * 0.5, this.posZ, 1.5);
                    break;
                }
                if (this.fuseEnd > 0L && d2 > 36.0) {
                    this.fuseEnd = -1L;
                    break;
                }
                if (this.fuseEnd <= 0L || now < this.fuseEnd) break;
                this.burst(true);
                this.setDead();
                break;
            }
            case NECROMANCER: {
                if (now < this.nextSkill || !(d2 < 400.0)) break;
                this.raiseDead();
                this.nextSkill = now + 300L;
                break;
            }
        }
    }

    private void slam() {
        float dmg = (float)this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * 0.8f;
        this.swingArm(EnumHand.MAIN_HAND);
        Fx.at(this.world, Fx.v(2, 4), 5, this.posX, this.posY + 0.1, this.posZ, 4.0);
        Fx.at(this.world, 17, 5, this.posX, this.posY + 0.1, this.posZ, 2.0);
        Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.generic.explode", 1.0f, 0.6f);
        Fx.shake(this.world, this.posX, this.posY, this.posZ, 12.0, 0.8f, 8);
        CombatActive.runRawHit(() -> {
            for (EntityLivingBase e : this.world.getEntitiesWithinAABB(EntityLivingBase.class, this.getEntityBoundingBox().grow(4.0, 1.5, 4.0))) {
                if (e == this || e instanceof EntityUAZombie || !e.attackEntityFrom(DamageSource.causeMobDamage((EntityLivingBase)this), dmg)) continue;
                Vec3d v = new Vec3d(e.posX - this.posX, 0.0, e.posZ - this.posZ).normalize();
                if (e instanceof EntityPlayerMP) {
                    SkillShapes.launch((EntityPlayerMP)e, v.x * 0.9, 0.6, v.z * 0.9);
                    continue;
                }
                e.addVelocity(v.x * 0.9, 0.6, v.z * 0.9);
            }
        });
    }

    private void burst(boolean blast) {
        if (blast) {
            float dmg = 4.0f + 0.5f * (float)this.week;
            CombatActive.runRawHit(() -> {
                for (EntityLivingBase e : this.world.getEntitiesWithinAABB(EntityLivingBase.class, this.getEntityBoundingBox().grow(3.0))) {
                    if (e == this || e instanceof EntityUAZombie) continue;
                    e.attackEntityFrom(DamageSource.causeMobDamage((EntityLivingBase)this), dmg);
                }
            });
        }
        EntityAreaEffectCloud c = new EntityAreaEffectCloud(this.world, this.posX, this.posY, this.posZ);
        c.setRadius(3.5f);
        c.setRadiusOnUse(-0.3f);
        c.setWaitTime(5);
        c.setDuration(160);
        c.setRadiusPerTick(-c.getRadius() / (float)c.getDuration());
        c.setColor(8372031);
        c.addEffect(new PotionEffect(MobEffects.POISON, 100, 1));
        this.world.spawnEntity(c);
        Fx.at(this.world, 5, 13, this.posX, this.posY + 0.8, this.posZ, 1.6);
        Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.slime.squish", 2.0f, 0.5f);
    }

    private void raiseDead() {
        UUID me = this.getUniqueID();
        List mine = this.world.getEntitiesWithinAABB(EntityUAZombie.class, this.getEntityBoundingBox().grow(48.0), z -> me.equals(z.owner));
        if (mine.size() >= 4) {
            return;
        }
        Fx.at(this.world, 12, 4, this.posX, this.posY + 0.1, this.posZ, 2.5);
        Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.evocation_illager.prepare_summon", 1.2f, 0.7f);
        this.swingArm(EnumHand.OFF_HAND);
        for (int i = 0; i < 2; ++i) {
            double a = this.rand.nextDouble() * Math.PI * 2.0;
            BlockPos pos = new BlockPos(this.posX + Math.cos(a) * 3.0, this.posY, this.posZ + Math.sin(a) * 3.0);
            if (!this.world.isAirBlock(pos) || !this.world.isAirBlock(pos.up()) || this.world.isAirBlock(pos.down())) continue;
            EntityUAZombie z2 = new EntityUAZombie(this.world);
            z2.setLocationAndAngles((double)pos.getX() + 0.5, pos.getY(), (double)pos.getZ() + 0.5, this.rand.nextFloat() * 360.0f, 0.0f);
            z2.setup(ZType.WALKER, 0, true, this.bloodMoon);
            z2.owner = me;
            z2.setAttackTarget(this.getAttackTarget());
            this.world.spawnEntity(z2);
            Fx.at(this.world, Fx.v(6, 2), 4, z2.posX, z2.posY, z2.posZ, 1.0);
        }
    }

    public boolean attackEntityAsMob(Entity target) {
        boolean hit = super.attackEntityAsMob(target);
        if (!hit || !(target instanceof EntityLivingBase)) {
            return hit;
        }
        BiomeZombies.onHit(this, (EntityLivingBase)target);
        if (this.has(4)) {
            this.heal((float)this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * 0.4f);
            Fx.at(this.world, 18, 9, this.posX, this.posY + (double)this.height * 0.6, this.posZ, 0.6);
        }
        if (this.type() == ZType.BRUTE) {
            Vec3d v = new Vec3d(target.posX - this.posX, 0.0, target.posZ - this.posZ).normalize();
            if (target instanceof EntityPlayerMP) {
                SkillShapes.launch((EntityPlayerMP)target, target.motionX + v.x * 1.3, 0.45, target.motionZ + v.z * 1.3);
            } else {
                target.addVelocity(v.x * 1.3, 0.45, v.z * 1.3);
            }
        }
        return true;
    }

    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!this.world.isRemote && source.getTrueSource() != null) {
            this.lastHurt = this.world.getTotalWorldTime();
        }
        if (this.variant() == BiomeZombies.FROST && source.isFireDamage()) {
            amount *= 1.5f;
        }
        return super.attackEntityFrom(source, amount);
    }

    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        if (this.world.isRemote) {
            return;
        }
        if (this.type() == ZType.BLOATER && this.fuseEnd < 0L) {
            this.burst(false);
        }
        if (this.has(16)) {
            this.world.newExplosion(this, this.posX, this.posY + 0.5, this.posZ, 2.5f, false, false);
        }
        if (this.has(8)) {
            for (int i = 0; i < 2; ++i) {
                EntityUAZombie z = new EntityUAZombie(this.world);
                z.setLocationAndAngles(this.posX + this.rand.nextGaussian() * 0.5, this.posY, this.posZ + this.rand.nextGaussian() * 0.5, this.rand.nextFloat() * 360.0f, 0.0f);
                z.setup(ZType.RUNNER, 0, this.night, this.bloodMoon);
                z.setAttackTarget(this.getAttackTarget());
                this.world.spawnEntity(z);
            }
        }
    }

    protected void dropLoot(boolean wasRecentlyHit, int looting, DamageSource source) {
        if (this.owner != null || !wasRecentlyHit) {
            return;
        }
        if (this.variant() != 0) {
            Loot.roll(BiomeZombies.TABLES[this.variant()], this, looting);
        }
        Loot.Rates lr = Loot.zombie(this.type());
        int[] c = new int[]{lr.supply, lr.reagents, lr.gem, lr.scroll, lr.shard};
        int eb = Loot.cfg.eliteBonus;
        boolean gunner = EntityUAZombie.hasGun(source.getTrueSource());
        int rolls = this.isElite() ? 2 : 1;
        for (int i = 0; i < rolls; ++i) {
            if (this.isElite() && i == 0 || this.roll(c[0], looting)) {
                this.supply(gunner);
            }
            if (this.roll(c[1], looting)) {
                this.drop(EntityUAZombie.reagentBundle(this.rand));
            }
            if (this.roll(c[2], looting)) {
                this.drop(Coins.randomGem(this.rand));
            }
            if (this.roll(c[3] + (this.isElite() ? eb : 0), looting)) {
                this.drop(Jewelry.ItemEnchantScroll.of(this.rand.nextInt(22), 1));
            }
            if (!this.roll(c[4] + (this.isElite() ? eb : 0), 0)) continue;
            this.drop(new ItemStack(ModItems.RELIC_SHARD));
        }
    }

    private boolean roll(int pct, int looting) {
        return pct > 0 && this.rand.nextInt(100) < pct + 2 * looting;
    }

    private void drop(ItemStack s) {
        if (!s.isEmpty()) {
            this.entityDropItem(s, 0.5f);
        }
    }

    private static boolean hasGun(Entity killer) {
        if (!(killer instanceof EntityPlayer)) {
            return false;
        }
        for (ItemStack s : ((EntityPlayer)killer).inventory.mainInventory) {
            if (!(s.getItem() instanceof ItemGun)) continue;
            return true;
        }
        return false;
    }

    private void supply(boolean gunner) {
        int r = this.rand.nextInt(100);
        if (this.type() == ZType.NECROMANCER ? r < 60 : r < 40) {
            SupplyOrbs.drop(this, 0);
        } else if (gunner && r < 75) {
            this.drop(new ItemStack(ModItems.AMMO_BULLET, 8));
        } else {
            SupplyOrbs.drop(this, 1);
        }
    }

    static ItemStack reagentBundle(Random r) {
        ItemStack s = Bench.reagent(r.nextInt(8));
        s.setCount(3 + r.nextInt(3));
        return s;
    }

    protected ResourceLocation getLootTable() {
        return null;
    }

    public boolean isOnLadder() {
        ZType t = this.type();
        return (t == ZType.RUNNER || t == ZType.CRAWLER) && this.collidedHorizontally && this.getAttackTarget() != null && this.getAttackTarget().posY > this.posY + 0.5 || super.isOnLadder();
    }

    public String getName() {
        return this.hasCustomName() ? this.getCustomNameTag() : (this.variant() != 0 ? BiomeZombies.NAMES[this.variant()] + " " : "") + this.type().display();
    }

    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    /** Undead ignore vanilla Poison; the Poison element (status, branches, Pandemic) must still bite. */
    public boolean isPotionApplicable(net.minecraft.potion.PotionEffect e) {
        return e.getPotion() == net.minecraft.init.MobEffects.POISON || super.isPotionApplicable(e);
    }

    protected SoundEvent getAmbientSound() {
        return this.type() == ZType.CRAWLER ? null : SoundEvents.ENTITY_ZOMBIE_AMBIENT;
    }

    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_ZOMBIE_HURT;
    }

    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ZOMBIE_DEATH;
    }

    protected float getSoundPitch() {
        return super.getSoundPitch() * (this.type() == ZType.BRUTE ? 0.6f : (this.type() == ZType.SCREAMER ? 1.4f : 1.0f));
    }

    public float getEyeHeight() {
        return this.type() == ZType.CRAWLER ? 0.5f : this.height * 0.88f;
    }

    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setString("UAType", this.type().id());
        tag.setByte("UAAffix", (byte)this.affixes());
        tag.setByte("UAVariant", (byte)this.variant());
        tag.setBoolean("UANight", this.night);
        tag.setBoolean("UABloodMoon", this.bloodMoon);
        tag.setBoolean("UAScaled", this.scaled);
        tag.setBoolean("UAShieldRef", this.shieldRefilled);
        tag.setInteger("UAXp", this.experienceValue);
        tag.setInteger("UAWeek", this.week);
        if (this.owner != null) {
            tag.setUniqueId("UAOwner", this.owner);
        }
    }

    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        ZType t = ZType.byId(tag.getString("UAType"));
        this.dataManager.set(TYPE, (byte)(t == null ? 0 : t.ordinal()));
        this.dataManager.set(AFFIX, tag.getByte("UAAffix"));
        this.dataManager.set(VARIANT, tag.getByte("UAVariant"));
        this.night = tag.getBoolean("UANight");
        this.bloodMoon = tag.getBoolean("UABloodMoon");
        this.scaled = tag.getBoolean("UAScaled") || tag.hasKey("UAType") && !tag.hasKey("UAScaled");
        this.shieldRefilled = tag.getBoolean("UAShieldRef");
        this.week = tag.getInteger("UAWeek");
        this.owner = tag.hasUniqueId("UAOwner") ? tag.getUniqueId("UAOwner") : null;
        ZType tt = this.type();
        this.experienceValue = tag.hasKey("UAXp") ? tag.getInteger("UAXp") : tt.xp * (this.isElite() ? 3 : 1);
        this.setSize(tt.width, tt.height);
    }

    static class AIBreakThrough
    extends EntityAIBase {
        private final EntityUAZombie z;
        private BlockPos pos;
        private float progress;
        private int stage = -1;

        AIBreakThrough(EntityUAZombie z) {
            this.z = z;
            this.setMutexBits(0);
        }

        public boolean shouldExecute() {
            EntityLivingBase t = this.z.getAttackTarget();
            double gx;
            double gy;
            double gz;
            if (this.z.sieging && this.z.siegePos != null) {
                gx = (double)this.z.siegePos.getX() + 0.5;
                gy = this.z.siegePos.getY();
                gz = (double)this.z.siegePos.getZ() + 0.5;
            } else if (t != null) {
                gx = t.posX;
                gy = t.posY;
                gz = t.posZ;
            } else {
                return false;
            }
            if (this.z.stuck < 2 || this.z.getDistanceSq(gx, gy, gz) > 400.0 || !this.z.world.getGameRules().getBoolean("mobGriefing") || !this.z.world.getGameRules().getBoolean("uaZombieGrief")) {
                return false;
            }
            Vec3d raw = new Vec3d(gx - this.z.posX, 0.0, gz - this.z.posZ);
            if (raw.lengthSquared() > 0.04) {
                Vec3d dir = raw.normalize();
                BlockPos front = new BlockPos(this.z.posX + dir.x * ((double)this.z.width * 0.5 + 0.6), this.z.posY, this.z.posZ + dir.z * ((double)this.z.width * 0.5 + 0.6));
                int h = MathHelper.ceil((float)this.z.height);
                for (int dy = 0; dy < Math.min(3, h); ++dy) {
                    if (!this.breakable(front.up(dy))) continue;
                    this.pos = front.up(dy);
                    return true;
                }
            }
            if (gy > this.z.posY + 1.5 && this.breakable(new BlockPos(this.z.posX, this.z.posY + (double)this.z.height + 0.5, this.z.posZ))) {
                this.pos = new BlockPos(this.z.posX, this.z.posY + (double)this.z.height + 0.5, this.z.posZ);
                return true;
            }
            return false;
        }

        private boolean breakable(BlockPos p) {
            boolean soft;
            IBlockState s = this.z.world.getBlockState(p);
            if (s.getBlock().isAir(s, this.z.world, p) || s.getBlock() instanceof BlockContainer || s.getBlock().hasTileEntity(s) || s.getBlock() instanceof BlockBed || s.getMaterial().isLiquid()) {
                return false;
            }
            float hard = s.getBlockHardness(this.z.world, p);
            if (hard < 0.0f || GateDimension.is(this.z.world)) {
                return false;
            }
            Material m = s.getMaterial();
            boolean bl = soft = m == Material.WOOD || m == Material.GLASS || m == Material.LEAVES || m == Material.CLOTH || m == Material.GROUND || m == Material.GRASS || m == Material.SAND || m == Material.GOURD || m == Material.ICE || m == Material.PACKED_ICE || m == Material.SNOW || m == Material.CRAFTED_SNOW;
            if (soft && hard <= 3.0f) {
                return true;
            }
            return this.z.type() == ZType.BRUTE && m == Material.ROCK && hard <= 2.0f;
        }

        public void startExecuting() {
            this.progress = 0.0f;
            this.stage = -1;
        }

        public boolean shouldContinueExecuting() {
            return this.pos != null && this.progress < 1.0f && (this.z.getAttackTarget() != null || this.z.sieging) && this.breakable(this.pos) && this.z.getDistanceSq((double)this.pos.getX() + 0.5, (double)this.pos.getY() + 0.5, (double)this.pos.getZ() + 0.5) < 9.0;
        }

        public void updateTask() {
            this.z.getLookHelper().setLookPosition((double)this.pos.getX() + 0.5, (double)this.pos.getY() + 0.5, (double)this.pos.getZ() + 0.5, 30.0f, 30.0f);
            float hard = Math.max(0.3f, this.z.world.getBlockState(this.pos).getBlockHardness(this.z.world, this.pos));
            this.progress += (this.z.type() == ZType.BRUTE ? 2.0f : 1.0f) / (hard * 30.0f * Clans.durability(this.z.world, this.pos));
            int s = (int)(this.progress * 10.0f);
            if (s != this.stage) {
                this.stage = s;
                this.z.world.sendBlockBreakProgress(this.z.getEntityId(), this.pos, s);
                this.z.swingArm(EnumHand.MAIN_HAND);
                this.z.world.playEvent(1019, this.pos, 0);
            }
            if (this.progress >= 1.0f) {
                this.z.world.sendBlockBreakProgress(this.z.getEntityId(), this.pos, -1);
                this.z.world.destroyBlock(this.pos, true);
                this.z.stuck = 0;
            }
        }

        public void resetTask() {
            if (this.pos != null) {
                this.z.world.sendBlockBreakProgress(this.z.getEntityId(), this.pos, -1);
            }
            this.pos = null;
        }
    }

    /** Blood Moon: walk to a nearby clan's Base Core and hit it. A third of the horde ignores anyone more than 3 blocks away for it. */
    static class AISiege
    extends EntityAIBase {
        private final EntityUAZombie z;
        private Clans.Clan clan;
        private int time;
        private int hitCd;
        private BlockPos goal;

        AISiege(EntityUAZombie z) {
            this.z = z;
            this.setMutexBits(3);
        }

        private boolean wants() {
            EntityLivingBase t = this.z.getAttackTarget();
            return t == null || !t.isEntityAlive() || this.z.getEntityId() % 3 == 0 && this.z.getDistanceSq(t) > 9.0;
        }

        private boolean moon() {
            return this.z.world.provider.getDimension() == 0 && ZombieDirector.state(this.z.world).bloodMoonActive;
        }

        public boolean shouldExecute() {
            if (this.z.getRNG().nextInt(10) != 0 || !this.moon() || !this.wants()) {
                return false;
            }
            this.clan = Clans.siegeTarget(this.z.world, this.z.posX, this.z.posZ);
            return this.clan != null;
        }

        public void startExecuting() {
            this.time = 0;
            this.hitCd = 10;
            this.z.sieging = true;
            this.z.siegePos = new BlockPos(this.clan.x, this.clan.y, this.clan.z);
            this.goal = this.z.siegePos;
            double best = Double.MAX_VALUE;
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dz = -1; dz <= 1; ++dz) {
                    for (int dy = -1; dy <= 1; ++dy) {
                        BlockPos b = this.z.siegePos.add(dx, dy, dz);
                        if (dx == 0 && dz == 0 || this.z.world.getBlockState(b).getMaterial().blocksMovement() || this.z.world.getBlockState(b.up()).getMaterial().blocksMovement() || !this.z.world.getBlockState(b.down()).getMaterial().blocksMovement()) continue;
                        double d = this.z.getDistanceSq(b);
                        if (!(d < best)) continue;
                        best = d;
                        this.goal = b;
                    }
                }
            }
            this.move();
        }

        private void move() {
            this.z.getNavigator().tryMoveToXYZ((double)this.goal.getX() + 0.5, this.goal.getY(), (double)this.goal.getZ() + 0.5, 1.0);
        }

        public boolean shouldContinueExecuting() {
            return this.clan != null && this.clan.hasBase && !this.clan.broken && this.time < 1200 && this.wants() && this.moon()
                && this.clan.x == this.z.siegePos.getX() && this.clan.y == this.z.siegePos.getY() && this.clan.z == this.z.siegePos.getZ();
        }

        public void updateTask() {
            ++this.time;
            BlockPos sp = this.z.siegePos;
            double dx = (double)sp.getX() + 0.5 - this.z.posX;
            double dz = (double)sp.getZ() + 0.5 - this.z.posZ;
            double dy = (double)sp.getY() - this.z.posY;
            if (dx * dx + dz * dz < 6.25 && Math.abs(dy) < 3.0) {
                this.z.getNavigator().clearPath();
                this.z.getLookHelper().setLookPosition((double)sp.getX() + 0.5, (double)sp.getY() + 0.5, (double)sp.getZ() + 0.5, 30.0f, 30.0f);
                if (--this.hitCd <= 0) {
                    this.hitCd = 20;
                    this.z.swingArm(EnumHand.MAIN_HAND);
                    Clans.hitShrine(this.z.world, this.clan, (float)this.z.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue());
                }
            } else if (this.time % 60 == 0 || this.time % 20 == 0 && this.z.getNavigator().noPath()) {
                this.move();
            }
        }

        public void resetTask() {
            this.z.sieging = false;
            this.z.siegePos = null;
            this.goal = null;
            this.clan = null;
            this.z.getNavigator().clearPath();
        }
    }

    static class AIInvestigate
    extends EntityAIBase {
        private final EntityUAZombie z;

        AIInvestigate(EntityUAZombie z) {
            this.z = z;
            this.setMutexBits(1);
        }

        public boolean shouldExecute() {
            return this.z.getAttackTarget() == null && this.z.investigate != null && this.z.investigateUntil > this.z.world.getTotalWorldTime();
        }

        public void startExecuting() {
            this.z.getNavigator().tryMoveToXYZ((double)this.z.investigate.getX() + 0.5, this.z.investigate.getY(), (double)this.z.investigate.getZ() + 0.5, 1.0);
        }

        public boolean shouldContinueExecuting() {
            return this.z.getAttackTarget() == null && !this.z.getNavigator().noPath() && this.z.investigateUntil > this.z.world.getTotalWorldTime();
        }

        public void resetTask() {
            this.z.investigate = null;
        }
    }
}

