/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SupplyOrbs;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Biomes;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializer;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public class EntityArcanist
extends EntityMob implements Affixes.Holder {
    public static final int PYRO = 0;
    public static final int CRYO = 1;
    public static final int STORM = 2;
    public static final int HEX = 3;
    public static final int ARCANE = 4;
    private static final String[] NAMES = new String[]{"Pyromancer", "Cryomancer", "Stormcaller", "Hexer", "Arcanist"};
    private static final int[] EL = new int[]{1, 2, 3, 13, 8};
    private static final DataParameter<Byte> SCHOOL = EntityDataManager.createKey(EntityArcanist.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Boolean> ADEPT = EntityDataManager.createKey(EntityArcanist.class, (DataSerializer)DataSerializers.BOOLEAN);
    private static final DataParameter<Integer> AFFIX = EntityDataManager.createKey(EntityArcanist.class, DataSerializers.VARINT);
    private static final int NONE = -1;
    private static final int BOLT = 0;
    private static final int AREA = 1;
    private static final int SIGNATURE = 2;
    private static final int P_CHARGE = 40;
    private static final int P_THRUST = 41;
    private static final int P_SLAM = 42;
    private static final int P_CLEAR = 43;
    private int spell = -1;
    private int castT;
    private int castLen;
    private int cooldown = 30;
    private int blinkCd;
    private int sigCd = 200;
    private float castDamage;
    private Vec3d spot = Vec3d.ZERO;
    private boolean stats;
    private final List<Later> later = new ArrayList<Later>();

    public EntityArcanist(World world) {
        super(world);
        this.setSize(0.6f, 1.95f);
        this.experienceValue = 10;
    }

    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(SCHOOL, (byte)4);
        this.dataManager.register(ADEPT, false);
        this.dataManager.register(AFFIX, 0);
    }

    @Override
    public int affixes() {
        return this.dataManager.get(AFFIX);
    }

    /** The weekly stats go on first: left to the first tick, they would overwrite the elite's health and damage. */
    @Override
    public void setAffixes(int mask) {
        this.applyStats();
        this.dataManager.set(AFFIX, mask);
    }

    @Override
    public EntityLiving minion() {
        EntityArcanist a = new EntityArcanist(this.world);
        a.dataManager.set(SCHOOL, (byte) this.school());
        a.setLocationAndAngles(this.posX, this.posY, this.posZ, 0.0f, 0.0f);
        return a;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        Affixes.tick(this);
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

    public int school() {
        byte s = (Byte)this.dataManager.get(SCHOOL);
        return s >= 0 && s < NAMES.length ? (int)s : 4;
    }

    public boolean adept() {
        return (Boolean)this.dataManager.get(ADEPT);
    }

    private int el() {
        return EL[this.school()];
    }

    public String getName() {
        if (this.hasCustomName()) {
            return this.getCustomNameTag();
        }
        return NAMES[this.school()] + (this.adept() ? " Adept" : "");
    }

    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(26.0);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(5.0);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.27);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(32.0);
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(2.0);
    }

    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(2, new AIKeepRange(this));
        this.tasks.addTask(7, new EntityAIWanderAvoidWater(this, 0.8));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 12.0f));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget((EntityCreature)this, false, new Class[0]));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityPlayer>((EntityCreature)this, EntityPlayer.class, true));
    }

    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, IEntityLivingData data) {
        data = super.onInitialSpawn(difficulty, data);
        this.dataManager.set(SCHOOL, (byte)EntityArcanist.schoolFor(this.world.getBiome(this.getPosition())));
        long week = this.week();
        this.dataManager.set(ADEPT, week >= 2L && (long)this.rand.nextInt(100) < Math.min(35L, 8L + 4L * week));
        this.applyStats();
        return data;
    }

    private static int schoolFor(Biome b) {
        if (b == Biomes.HELL || BiomeDictionary.hasType(b, BiomeDictionary.Type.NETHER)) {
            return 0;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.SNOWY) || b.getDefaultTemperature() < 0.2f) {
            return 1;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.HOT) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SANDY) || BiomeDictionary.hasType(b, BiomeDictionary.Type.MESA)) {
            return 0;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.SWAMP) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SPOOKY)) {
            return 3;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.MOUNTAIN) || BiomeDictionary.hasType(b, BiomeDictionary.Type.HILLS) || BiomeDictionary.hasType(b, BiomeDictionary.Type.PLAINS)) {
            return 2;
        }
        return 4;
    }

    public static List<Biome> spawnBiomes() {
        ArrayList<Biome> out = new ArrayList<Biome>();
        for (Biome b : ForgeRegistries.BIOMES.getValuesCollection()) {
            if (BiomeDictionary.hasType(b, BiomeDictionary.Type.END) || BiomeDictionary.hasType(b, BiomeDictionary.Type.OCEAN) || BiomeDictionary.hasType(b, BiomeDictionary.Type.RIVER) || BiomeDictionary.hasType(b, BiomeDictionary.Type.BEACH) || BiomeDictionary.hasType(b, BiomeDictionary.Type.MUSHROOM) || b == Biomes.VOID) continue;
            out.add(b);
        }
        return out;
    }

    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere() && this.world.getEntitiesWithinAABB(EntityArcanist.class, this.getEntityBoundingBox().grow(32.0)).size() < 2;
    }

    private long week() {
        return Math.min(10L, this.world.getWorldTime() / 168000L);
    }

    private void applyStats() {
        if (this.stats) {
            return;
        }
        this.stats = true;
        long week = this.week();
        double hp = 26.0 * (1.0 + 0.1 * (double)week) * (this.adept() ? 1.8 : 1.0);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(5.0 * (1.0 + 0.08 * (double)week) * (this.adept() ? 1.25 : 1.0));
        this.setHealth((float)hp);
        this.experienceValue = this.adept() ? 25 : 10;
    }

    private float dmg(float mult) {
        return (float)(this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * (double)mult);
    }

    private void pose(int p, int dur) {
        SkillNet.NET.sendToAllTracking((IMessage)new SkillNet.MsgPose(this.getEntityId(), p, dur, 100 + this.el()), this);
    }

    private Vec3d ground(double x, double y, double z) {
        return new Vec3d(x, SkillShapes.ground(this.world, x, y + 1.0, z), z);
    }

    private Vec3d hand() {
        Vec3d look = this.getLookVec();
        return new Vec3d(this.posX, this.posY + 1.35, this.posZ).add(new Vec3d(look.x, 0.0, look.z).scale(0.7));
    }

    private void telegraph(Vec3d at, double r, int ticks) {
        Fx.send(this.world, 12, this.el(), at.x, at.y + 0.08, at.z, 0.0, 0.0, 0.0, r, 0.0, ticks, -1);
        Fx.send(this.world, 2, this.el(), at.x, at.y + 0.12, at.z, 0.0, 0.0, 0.0, r, 0.0, ticks, -1);
    }

    private void later(int ticks, Runnable r) {
        this.later.add(new Later(Math.max(1, ticks), r));
    }

    private int blast(Vec3d at, double r, float mult, double lift) {
        int n = 0;
        for (EntityPlayer p : this.world.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(at.x - r, at.y - 2.0, at.z - r, at.x + r, at.y + 3.0, at.z + r))) {
            double dx = p.posX - at.x;
            double dz = p.posZ - at.z;
            if (dx * dx + dz * dz > r * r || !p.isEntityAlive() || p.isCreative() || p.isSpectator() || !p.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)this, (Entity)this), this.dmg(mult))) continue;
            ++n;
            this.rider(p);
            Affixes.onAttack(this, p);
            if (!(lift > 0.0)) continue;
            p.motionY = lift;
            p.velocityChanged = true;
        }
        return n;
    }

    private void rider(EntityPlayer p) {
        switch (this.school()) {
            case 0: {
                p.setFire(3);
                break;
            }
            case 1: {
                p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 1));
                break;
            }
            case 2: {
                p.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 40, 0));
                break;
            }
            case 3: {
                p.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 0));
                break;
            }
            default: {
                p.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 60, 0));
            }
        }
    }

    public boolean casting() {
        return this.spell != -1;
    }

    protected void updateAITasks() {
        EntityLivingBase t;
        super.updateAITasks();
        this.applyStats();
        if (!this.later.isEmpty()) {
            ArrayList<Later> snap = new ArrayList<Later>(this.later);
            this.later.clear();
            for (Later l : snap) {
                if (--l.left <= 0) {
                    if (!this.isEntityAlive()) continue;
                    l.r.run();
                    continue;
                }
                this.later.add(l);
            }
        }
        if (this.blinkCd > 0) {
            --this.blinkCd;
        }
        if (this.sigCd > 0) {
            --this.sigCd;
        }
        if ((t = this.getAttackTarget()) == null || !t.isEntityAlive()) {
            if (this.spell != -1) {
                this.interrupt(false);
            }
            return;
        }
        double d = this.getDistance(t);
        if (this.spell == -1) {
            if (d < 3.5 && this.blinkCd <= 0) {
                this.blink(t);
                return;
            }
            if (--this.cooldown <= 0 && d < 22.0 && this.getEntitySenses().canSee(t)) {
                this.begin(t, d);
            }
            return;
        }
        this.getNavigator().clearPath();
        this.motionX *= 0.2;
        this.motionZ *= 0.2;
        this.getLookHelper().setLookPositionWithEntity(t, 30.0f, 30.0f);
        this.faceTarget(t);
        ++this.castT;
        if (this.spell != 0 && this.castT == this.castLen - 16) {
            this.spot = this.ground(t.posX, t.posY, t.posZ);
            this.telegraph(this.spot, this.spell == 2 ? 3.2 : 2.4, 16);
        }
        if (this.castT >= this.castLen) {
            this.release(t);
        }
    }

    private void faceTarget(EntityLivingBase t) {
        float yaw;
        this.rotationYawHead = this.renderYawOffset = (yaw = (float)Math.toDegrees(Math.atan2(-(t.posX - this.posX), t.posZ - this.posZ)));
        this.rotationYaw = this.renderYawOffset;
    }

    private void begin(EntityLivingBase t, double d) {
        if (this.adept() && this.sigCd <= 0 && d < 20.0) {
            this.spell = 2;
        } else if (d > 5.0 && this.rand.nextInt(3) > 0) {
            this.spell = 0;
        } else {
            int n = this.spell = this.rand.nextInt(3) == 0 ? 0 : 1;
        }
        int rings = this.spell == 2 ? 5 : (this.spell == 1 ? 3 : 2);
        this.castLen = rings * 12;
        this.castT = 0;
        this.castDamage = 0.0f;
        this.pose(40, rings);
        Fx.sound(this.world, this.posX, this.posY + 1.5, this.posZ, "minecraft:entity.evocation_illager.prepare_attack", 0.9f, 1.2f);
    }

    private void interrupt(boolean hit) {
        this.spell = -1;
        this.cooldown = hit ? 30 + this.rand.nextInt(20) : 20;
        this.pose(43, 0);
        if (hit) {
            Vec3d h = this.hand();
            Fx.at(this.world, Fx.v(23, 2), this.el(), h.x, h.y, h.z, 0.8);
            Fx.sound(this.world, this.posX, this.posY + 1.5, this.posZ, "minecraft:block.fire.extinguish", 1.0f, 1.4f);
        }
    }

    public boolean attackEntityFrom(DamageSource source, float amount) {
        amount = Affixes.onHurt(this, source, amount);
        boolean ok = super.attackEntityFrom(source, amount);
        if (ok && !this.world.isRemote && this.spell != -1 && source.getTrueSource() instanceof EntityPlayer) {
            this.castDamage += amount;
            if (!this.adept() || this.castDamage >= this.getMaxHealth() * 0.2f) {
                this.interrupt(true);
            }
        }
        return ok;
    }

    private void release(EntityLivingBase t) {
        int s = this.spell;
        this.spell = -1;
        this.cooldown = (this.adept() ? 40 : 55) + this.rand.nextInt(30);
        this.pose(s == 0 ? 41 : 42, 0);
        if (s == 0) {
            this.bolt(t, this.hand(), 1.0f);
        } else if (s == 1) {
            this.area();
        } else {
            this.sigCd = 300;
            this.signature(t);
        }
    }

    private void bolt(EntityLivingBase t, Vec3d from, float mult) {
        double dist = from.distanceTo(t.getPositionVector());
        int travel = (int)Math.max(6.0, Math.min(18.0, dist / 1.2));
        Vec3d to = new Vec3d(t.posX + t.motionX * (double)travel * 0.5, t.posY + 0.9, t.posZ + t.motionZ * (double)travel * 0.5);
        Fx.send(this.world, 36, this.el(), from.x, from.y, from.z, to.x, to.y, to.z, 0.45, 0.0, travel, -1);
        Fx.sound(this.world, from.x, from.y, from.z, this.school() == 0 ? "minecraft:entity.blaze.shoot" : "minecraft:entity.evocation_illager.cast_spell", 0.9f, 1.3f);
        Vec3d hit = to;
        this.later(travel, () -> {
            Fx.send(this.world, 10, this.el(), hit.x, hit.y, hit.z, 0.0, 0.0, 0.0, 0.9, 0.0, 10, -1);
            Fx.sound(this.world, hit.x, hit.y, hit.z, "minecraft:entity.generic.small_fall", 0.8f, 0.6f);
            this.blast(new Vec3d(hit.x, hit.y - 0.9, hit.z), 1.6, mult, 0.0);
        });
    }

    private void area() {
        Vec3d g = this.spot;
        switch (this.school()) {
            case 0: {
                Fx.send(this.world, Fx.v(6, 2), 1, g.x, g.y, g.z, 0.0, 0.0, 0.0, 5.0, 1.3, 14, -1);
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:item.firecharge.use", 1.2f, 0.7f);
                this.blast(g, 2.4, 1.2f, 0.4);
                break;
            }
            case 1: {
                Fx.send(this.world, 16, 2, g.x, g.y, g.z, 0.0, 0.0, 0.0, 2.4, 0.0, 12, -1);
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:block.glass.break", 1.2f, 0.7f);
                this.blast(g, 2.4, 1.0f, 0.5);
                break;
            }
            case 2: {
                Fx.send(this.world, 15, 3, g.x + this.rand.nextGaussian(), g.y + 14.0, g.z + this.rand.nextGaussian(), g.x, g.y, g.z, 1.2, 0.0, 6, -1);
                Fx.at(this.world, Fx.v(5, 4), 3, g.x, g.y + 0.3, g.z, 1.4);
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.lightning.impact", 1.2f, 1.0f);
                this.blast(g, 2.4, 1.3f, 0.3);
                break;
            }
            case 3: {
                Fx.send(this.world, 33, 13, g.x, g.y + 0.2, g.z, 0.0, 0.0, 0.0, 2.6, 2.0, 60, -1);
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.witch.throw", 1.2f, 0.6f);
                for (int i = 0; i < 6; ++i) {
                    this.later(i * 10 + 1, () -> this.blast(g, 2.6, 0.25f, 0.0));
                }
                break;
            }
            default: {
                Fx.at(this.world, Fx.v(3, 3), 8, g.x, g.y + 0.5, g.z, 2.4);
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.illusion_illager.cast_spell", 1.2f, 0.8f);
                this.blast(g, 2.4, 1.1f, 0.8);
            }
        }
        Fx.shake(this.world, g.x, g.y, g.z, 8.0, 0.4f, 4);
    }

    private void signature(EntityLivingBase t) {
        Vec3d g = this.spot;
        switch (this.school()) {
            case 0: {
                this.telegraph(g, 3.2, 30);
                Fx.send(this.world, 11, 1, g.x, g.y, g.z, 0.0, 0.0, 0.0, 2.6, 0.0, 30, -1);
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.ghast.shoot", 1.2f, 0.5f);
                this.later(30, () -> {
                    Fx.shake(this.world, g.x, g.y, g.z, 14.0, 0.8f, 8);
                    Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.generic.explode", 1.4f, 0.7f);
                    this.blast(g, 3.2, 1.8f, 0.6);
                });
                break;
            }
            case 1: {
                Vec3d from = this.ground(this.posX, this.posY, this.posZ);
                Vec3d dir = new Vec3d(g.x - from.x, 0.0, g.z - from.z);
                Vec3d f = dir.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : dir.normalize();
                Fx.send(this.world, 16, 2, from.x, from.y, from.z, f.x, 0.0, f.z, 0.0, 14.0, 14, -1);
                Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:block.glass.break", 1.5f, 0.5f);
                ArrayList hitIds = new ArrayList();
                for (int k = 1; k <= 14; ++k) {
                    double reach = k;
                    this.later(k, () -> {
                        Vec3d at = from.add(f.scale(reach));
                        for (EntityPlayer p : this.world.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(at.x - 1.3, at.y - 2.0, at.z - 1.3, at.x + 1.3, at.y + 3.0, at.z + 1.3))) {
                            if (hitIds.contains(p.getEntityId()) || p.isCreative() || p.isSpectator()) continue;
                            hitIds.add(p.getEntityId());
                            if (!p.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)this, (Entity)this), this.dmg(1.4f))) continue;
                            p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 70, 2));
                            p.motionY = 0.6;
                            p.velocityChanged = true;
                        }
                    });
                }
                break;
            }
            case 2: {
                for (int i = 0; i < 3; ++i) {
                    int k = i;
                    this.later(1 + i * 12, () -> {
                        Vec3d at = k == 0 ? g : this.ground(t.posX + t.motionX * 6.0, t.posY, t.posZ + t.motionZ * 6.0);
                        this.telegraph(at, 2.2, 12);
                        this.later(12, () -> {
                            Fx.send(this.world, 15, 3, at.x, at.y + 14.0, at.z, at.x, at.y, at.z, 1.4, 0.0, 6, -1);
                            Fx.at(this.world, Fx.v(5, 1), 3, at.x, at.y + 0.3, at.z, 1.6);
                            Fx.sound(this.world, at.x, at.y, at.z, "minecraft:entity.lightning.thunder", 0.8f, 1.3f);
                            this.blast(at, 2.2, 1.2f, 0.3);
                        });
                    });
                }
                break;
            }
            case 3: {
                for (int i = 0; i < 4; ++i) {
                    double a = this.rand.nextDouble() * Math.PI * 2.0;
                    double r = i == 0 ? 0.0 : 2.5 + this.rand.nextDouble() * 2.5;
                    Vec3d at = this.ground(g.x + Math.cos(a) * r, g.y, g.z + Math.sin(a) * r);
                    this.telegraph(at, 2.0, 14);
                    this.later(14, () -> {
                        Fx.send(this.world, 33, 13, at.x, at.y + 0.2, at.z, 0.0, 0.0, 0.0, 2.0, 2.0, 60, -1);
                        Fx.at(this.world, Fx.v(5, 3), 13, at.x, at.y + 0.3, at.z, 1.2);
                        for (int j = 0; j < 6; ++j) {
                            this.later(j * 10 + 1, () -> this.blast(at, 2.0, 0.3f, 0.0));
                        }
                    });
                }
                Fx.sound(this.world, g.x, g.y, g.z, "minecraft:entity.witch.throw", 1.4f, 0.5f);
                break;
            }
            default: {
                for (int i = 0; i < 5; ++i) {
                    this.later(1 + i * 5, () -> {
                        if (t.isEntityAlive()) {
                            Vec3d h = this.hand().addVector(this.rand.nextGaussian() * 0.5, this.rand.nextDouble() * 0.6, this.rand.nextGaussian() * 0.5);
                            this.bolt(t, h, 0.7f);
                        }
                    });
                }
            }
        }
    }

    private void blink(EntityLivingBase t) {
        Vec3d away = new Vec3d(this.posX - t.posX, 0.0, this.posZ - t.posZ);
        away = away.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : away.normalize();
        for (int tries = 0; tries < 8; ++tries) {
            double ang = (this.rand.nextDouble() - 0.5) * 1.6;
            double dist = 7.0 + this.rand.nextDouble() * 3.0;
            double cx = away.x * Math.cos(ang) - away.z * Math.sin(ang);
            double cz = away.x * Math.sin(ang) + away.z * Math.cos(ang);
            double ox = this.posX;
            double oy = this.posY;
            double oz = this.posZ;
            if (!this.attemptTeleport(this.posX + cx * dist, this.posY + 2.0, this.posZ + cz * dist)) continue;
            Fx.at(this.world, Fx.v(23, 3), this.el(), ox, oy + 1.0, oz, 1.2);
            Fx.at(this.world, Fx.v(23, 3), this.el(), this.posX, this.posY + 1.0, this.posZ, 1.2);
            Fx.send(this.world, 9, this.el(), ox, oy + 1.0, oz, this.posX, this.posY + 1.0, this.posZ, 0.0, 0.0, 5, -1);
            Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.endermen.teleport", 0.9f, 1.3f);
            this.blinkCd = this.adept() ? 100 : 140;
            this.cooldown = Math.min(this.cooldown, 12);
            return;
        }
        this.blinkCd = 40;
    }

    protected void dropFewItems(boolean wasRecentlyHit, int looting) {
        if (!wasRecentlyHit || this.getTags().contains("ua_minion")) {
            return;
        }
        if (this.rand.nextInt(100) < (this.adept() ? 50 : 10) + looting * 5) {
            this.entityDropItem(new ItemStack(ModItems.RELIC_SHARD, this.adept() ? 1 + this.rand.nextInt(2) : 1), 0.5f);
        }
        if (this.rand.nextInt(100) < (this.adept() ? 50 : 25) + looting * 2) {
            SupplyOrbs.drop(this, 0);
        }
        Item r = this.school() == 0 ? Items.BLAZE_POWDER : (this.school() == 1 ? Items.PRISMARINE_SHARD : (this.school() == 2 ? Items.REDSTONE : (this.school() == 3 ? Items.GLOWSTONE_DUST : Items.DYE)));
        if (this.rand.nextInt(100) < (this.adept() ? 40 : 20) + looting * 2) {
            this.entityDropItem(new ItemStack(r, 3 + this.rand.nextInt(3), r == Items.DYE ? 4 : 0), 0.5f);
        }
        if (this.adept() && this.rand.nextInt(50) == 0 && !ModItems.TOMES.isEmpty()) {
            this.entityDropItem(new ItemStack(ModItems.TOMES.get(this.rand.nextInt(ModItems.TOMES.size()))), 0.5f);
        }
    }

    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("ArcSchool", (byte)this.school());
        tag.setBoolean("ArcAdept", this.adept());
        tag.setBoolean("ArcStats", this.stats);
        tag.setInteger("UAAffix", this.affixes());
    }

    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.dataManager.set(SCHOOL, tag.getByte("ArcSchool"));
        this.dataManager.set(ADEPT, tag.getBoolean("ArcAdept"));
        this.stats = tag.getBoolean("ArcStats");
        this.dataManager.set(AFFIX, tag.getInteger("UAAffix"));
    }

    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        Affixes.onDeath(this, cause);
        if (!this.world.isRemote && this.spell != -1) {
            this.pose(43, 0);
        }
    }

    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_EVOCATION_ILLAGER_AMBIENT;
    }

    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.ENTITY_EVOCATION_ILLAGER_HURT;
    }

    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOCATION_ILLAGER_DEATH;
    }

    static class AIKeepRange
    extends EntityAIBase {
        private final EntityArcanist m;
        private int repath;

        AIKeepRange(EntityArcanist m) {
            this.m = m;
            this.setMutexBits(3);
        }

        public boolean shouldExecute() {
            EntityLivingBase t = this.m.getAttackTarget();
            return t != null && t.isEntityAlive();
        }

        public void updateTask() {
            EntityLivingBase t = this.m.getAttackTarget();
            if (t == null) {
                return;
            }
            this.m.getLookHelper().setLookPositionWithEntity(t, 30.0f, 30.0f);
            if (this.m.casting()) {
                this.m.getNavigator().clearPath();
                return;
            }
            if (--this.repath > 0) {
                return;
            }
            this.repath = 10;
            double d = this.m.getDistance(t);
            if (d > 13.0 || !this.m.canEntityBeSeen(t)) {
                this.m.getNavigator().tryMoveToEntityLiving(t, 1.0);
            } else if (d < 7.0) {
                Vec3d away = RandomPositionGenerator.findRandomTargetBlockAwayFrom((EntityCreature)this.m, (int)10, (int)4, (Vec3d)t.getPositionVector());
                if (away != null) {
                    this.m.getNavigator().tryMoveToXYZ(away.x, away.y, away.z, 1.15);
                }
            } else {
                this.m.getNavigator().clearPath();
            }
        }
    }

    private static final class Later {
        int left;
        final Runnable r;

        Later(int left, Runnable r) {
            this.left = left;
            this.r = r;
        }
    }
}

