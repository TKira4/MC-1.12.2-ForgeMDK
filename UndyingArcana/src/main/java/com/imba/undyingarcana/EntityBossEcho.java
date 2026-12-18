package com.imba.undyingarcana;

import java.util.List;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Spectral Boss Echo companion summoned via Echo Vessel.
 * Follows its owner, attacks hostile foes and owner targets with zero friendly-fire,
 * and casts each of the 12 bosses' bespoke signature mini-abilities on cooldown.
 */
public class EntityBossEcho extends EntityCreature {
    private static final DataParameter<String> DW_BOSS = EntityDataManager.createKey(EntityBossEcho.class, DataSerializers.STRING);
    private static final DataParameter<Integer> DW_TIER = EntityDataManager.createKey(EntityBossEcho.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> DW_EL = EntityDataManager.createKey(EntityBossEcho.class, DataSerializers.VARINT);

    public UUID owner;
    public int lifeTicks = 500;
    private int abilityCd = 30;

    public EntityBossEcho(World w) {
        super(w);
        this.setSize(0.95f, 2.35f);
        this.experienceValue = 0;
        this.isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DW_BOSS, "frost_lich");
        this.dataManager.register(DW_TIER, 1);
        this.dataManager.register(DW_EL, Fx.ARCANE);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(160.0);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(12.0);
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(10.0);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.35);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(26.0);
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6);
    }

    public void configure(EntityPlayer ownerPlayer, BossBestiary.Entry e, int tier) {
        int t = Math.max(1, Math.min(3, tier));
        this.owner = ownerPlayer.getUniqueID();
        this.dataManager.set(DW_BOSS, e.id);
        this.dataManager.set(DW_TIER, t);
        this.dataManager.set(DW_EL, e.element);
        this.lifeTicks = BossEchoes.DURATION_TICKS[t - 1];
        double hp = Math.max(100.0, e.baseHp * BossEchoes.HP_MULT[t - 1]);
        double dmg = Math.max(8.0, e.baseDmg * BossEchoes.DMG_MULT[t - 1]);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(dmg);
        this.setHealth((float) hp);
        this.setCustomNameTag("\u00a7b\u2726 " + e.name + " Echo \u00a76" + BossEchoes.TIER_ROMAN[t - 1]);
        this.setAlwaysRenderNameTag(true);
    }

    public String bossId() {
        return this.dataManager.get(DW_BOSS);
    }

    public int echoTier() {
        return Math.max(1, Math.min(3, this.dataManager.get(DW_TIER)));
    }

    public int element() {
        return this.dataManager.get(DW_EL);
    }

    public EntityPlayer ownerEntity() {
        return this.owner == null ? null : this.world.getPlayerEntityByUUID(this.owner);
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected boolean canDropLoot() {
        return false;
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
        // Ethereal echoes ignore fall damage
    }

    public boolean isValidFoe(EntityLivingBase t) {
        if (t == null || !t.isEntityAlive() || t == this) return false;
        if (t instanceof EntityPlayer || t instanceof EntityBossEcho || t instanceof EntityMercenary || t instanceof EntityClanNPC) {
            return false;
        }
        if (t instanceof EntityTameable && ((EntityTameable) t).isTamed()) {
            return false;
        }
        return t instanceof IMob || t instanceof EntityLSBoss || t instanceof EntityZombieWarlord || t instanceof EntityFaction;
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.35, true));
        this.tasks.addTask(4, new AIFollowOwner(this));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 10.0f));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new AIAssistOwner(this));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityLiving>(this, EntityLiving.class, 8, true, false,
                e -> isValidFoe(e)));
    }

    @Override
    public boolean attackEntityAsMob(Entity t) {
        if (!(t instanceof EntityLivingBase) || !isValidFoe((EntityLivingBase) t)) {
            return false;
        }
        float dmg = (float) this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        EntityPlayer own = ownerEntity();
        DamageSource ds = own != null ? DamageSource.causeIndirectMagicDamage(this, own) : DamageSource.causeMobDamage(this);
        boolean hit = t.attackEntityFrom(ds, dmg);
        if (hit && !this.world.isRemote) {
            Fx.sendFar(this.world, Fx.v(Fx.SLASH, 0), element(), t.posX, t.posY + t.height * 0.5, t.posZ,
                    this.getLookVec().x, 0.2, this.getLookVec().z, 2.0, 0.0, 6, -1, 48.0);
        }
        return hit;
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        Entity a = src.getTrueSource();
        if (a instanceof EntityPlayer && !((EntityPlayer) a).capabilities.isCreativeMode) {
            return false;
        }
        if (a instanceof EntityBossEcho || a instanceof EntityMercenary) {
            return false;
        }
        return super.attackEntityFrom(src, amount);
    }

    public void vanish() {
        if (!this.world.isRemote && !this.isDead) {
            Fx.sendFar(this.world, 2, element(), this.posX, this.posY + 1.0, this.posZ, 0.0, 0.0, 0.0, 2.6, 0.0, 10, -1, 48.0);
            Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.endermen.teleport", 0.6f, 1.35f);
        }
        BossEchoes.clearActive(this.owner, this);
        this.setDead();
    }

    @Override
    public void setDead() {
        BossEchoes.clearActive(this.owner, this);
        super.setDead();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.world.isRemote) {
            if (this.ticksExisted % 3 == 0) {
                double ox = (this.rand.nextDouble() - 0.5) * this.width * 1.3;
                double oy = this.rand.nextDouble() * this.height;
                double oz = (this.rand.nextDouble() - 0.5) * this.width * 1.3;
                this.world.spawnParticle(EnumParticleTypes.PORTAL, this.posX + ox, this.posY + oy, this.posZ + oz, 0.0, 0.06, 0.0);
            }
            return;
        }
        EntityPlayer own = ownerEntity();
        if (--this.lifeTicks <= 0 || own == null || !own.isEntityAlive() || own.dimension != this.dimension) {
            this.vanish();
            return;
        }
        if (this.abilityCd > 0) {
            --this.abilityCd;
        }
        EntityLivingBase target = this.getAttackTarget();
        if (target != null && !isValidFoe(target)) {
            this.setAttackTarget(null);
            target = null;
        }
        if (target != null && this.abilityCd <= 0 && this.getDistanceSq(target) <= 18.0 * 18.0) {
            castSignatureAbility(own, target);
            this.abilityCd = Math.max(42, 68 - echoTier() * 8);
        }
    }

    private void hurtFoe(EntityPlayer own, EntityLivingBase t, float dmg) {
        if (!isValidFoe(t)) return;
        DamageSource ds = own != null ? DamageSource.causeIndirectMagicDamage(this, own) : DamageSource.causeMobDamage(this);
        t.attackEntityFrom(ds, dmg);
    }

    private List<EntityLivingBase> foesAround(Vec3d c, double r) {
        AxisAlignedBB box = new AxisAlignedBB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
        List<EntityLivingBase> list = this.world.getEntitiesWithinAABB(EntityLivingBase.class, box);
        list.removeIf(e -> !isValidFoe(e));
        return list;
    }

    /** Signature mini-ability tailored to each of the 12 Bestiary bosses! */
    private void castSignatureAbility(EntityPlayer own, EntityLivingBase target) {
        String id = bossId();
        int el = element();
        float base = (float) this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * (1.15f + 0.15f * (echoTier() - 1));
        Vec3d tp = new Vec3d(target.posX, target.posY + target.height * 0.5, target.posZ);

        switch (id) {
            case "plague_mother": {
                Fx.sendFar(this.world, 2, Fx.POISON, tp.x, target.posY + 0.2, tp.z, 0.0, 0.0, 0.0, 4.0, 0.0, 12, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, "minecraft:entity.spider.ambient", 0.7f, 0.75f);
                for (EntityLivingBase f : foesAround(tp, 4.2)) {
                    f.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 1, false, false));
                    f.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 1, false, false));
                    hurtFoe(own, f, base * 0.85f);
                }
                break;
            }
            case "bone_colossus": {
                Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.EARTH, tp.x, target.posY, tp.z, 0.0, 1.0, 0.0, 3.0, 1.3, 12, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, ModSounds.id("blunt_slam"), 0.85f, 0.75f);
                for (EntityLivingBase f : foesAround(tp, 4.5)) {
                    f.motionY = Math.max(f.motionY, 0.48);
                    f.velocityChanged = true;
                    f.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 55, 3, false, false));
                    hurtFoe(own, f, base);
                }
                break;
            }
            case "frost_lich": {
                Fx.sendFar(this.world, 15, Fx.ICE, this.posX, this.posY + 1.8, this.posZ, tp.x, tp.y, tp.z, 0.75, 0.0, 10, -1, 56.0);
                Fx.sendFar(this.world, 2, Fx.ICE, tp.x, target.posY + 0.2, tp.z, 0.0, 0.0, 0.0, 3.5, 0.0, 10, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, "minecraft:block.glass.break", 0.75f, 1.35f);
                for (EntityLivingBase f : foesAround(tp, 3.8)) {
                    f.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 65, 3, false, false));
                    hurtFoe(own, f, base * 0.95f);
                }
                break;
            }
            case "mirror_lich": {
                Fx.sendFar(this.world, 4, Fx.ARCANE, this.posX, this.posY + 1.6, this.posZ, tp.x, tp.y, tp.z, 0.65, 0.0, 10, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, "minecraft:block.beacon.ambient", 0.7f, 1.55f);
                hurtFoe(own, target, base * 1.15f);
                Power.setMana(own, Math.min((float) Power.maxMana(own), Power.mana(own) + 12.0f + echoTier() * 4.0f));
                break;
            }
            case "crimson_matriarch": {
                double ax = target.posX - target.getLookVec().x * 1.4;
                double az = target.posZ - target.getLookVec().z * 1.4;
                this.setPositionAndUpdate(ax, target.posY, az);
                Fx.sendFar(this.world, Fx.v(Fx.SLASH, 1), Fx.BLOOD, tp.x, tp.y, tp.z, 0.7, 0.35, -0.7, 2.8, 0.0, 8, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, ModSounds.id("slash_heavy"), 0.75f, 1.25f);
                hurtFoe(own, target, base * 1.1f);
                if (own.getHealth() < own.getMaxHealth()) {
                    own.heal(2.5f + echoTier());
                }
                break;
            }
            case "infernal_brute": {
                Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.FIRE, tp.x, target.posY, tp.z, 0.0, 1.0, 0.0, 3.2, 1.5, 12, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, "minecraft:entity.blaze.shoot", 0.85f, 0.75f);
                for (EntityLivingBase f : foesAround(tp, 4.2)) {
                    f.setFire(5);
                    f.motionY = Math.max(f.motionY, 0.38);
                    f.velocityChanged = true;
                    hurtFoe(own, f, base);
                }
                break;
            }
            case "gale_sovereign": {
                Fx.sendFar(this.world, 2, Fx.WIND, tp.x, target.posY + 0.3, tp.z, 0.0, 0.0, 0.0, 4.5, 0.0, 10, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, ModSounds.id("slash_light"), 0.75f, 1.5f);
                for (EntityLivingBase f : foesAround(tp, 4.8)) {
                    f.motionY = 0.65;
                    f.velocityChanged = true;
                    hurtFoe(own, f, base * 0.9f);
                }
                break;
            }
            case "thunder_warden": {
                List<EntityLivingBase> foes = foesAround(tp, 6.0);
                int hits = Math.min(3, foes.size());
                for (int i = 0; i < hits; ++i) {
                    EntityLivingBase f = foes.get(i);
                    Fx.sendFar(this.world, 4, Fx.LIGHTNING_E, f.posX, f.posY + 12.0, f.posZ, f.posX, f.posY + 0.5, f.posZ, 0.7, 0.0, 8, -1, 64.0);
                    f.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 3, false, false));
                    hurtFoe(own, f, base * 0.95f);
                }
                Fx.sound(this.world, tp.x, tp.y, tp.z, "minecraft:entity.lightning.impact", 0.75f, 1.35f);
                break;
            }
            case "fallen_seraph": {
                Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.HOLY, tp.x, target.posY, tp.z, 0.0, 1.0, 0.0, 2.5, 1.4, 12, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, "minecraft:block.note.bell", 0.8f, 1.4f);
                float mult = (target.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD || target instanceof EntityLSBoss) ? 1.5f : 1.0f;
                hurtFoe(own, target, base * mult);
                if (own.getHealth() < own.getMaxHealth()) {
                    own.heal(3.0f + echoTier());
                }
                own.removePotionEffect(MobEffects.POISON);
                own.removePotionEffect(MobEffects.WITHER);
                break;
            }
            case "void_stalker": {
                double bx = target.posX - target.getLookVec().x * 1.5;
                double bz = target.posZ - target.getLookVec().z * 1.5;
                this.setPositionAndUpdate(bx, target.posY, bz);
                Fx.sendFar(this.world, Fx.v(Fx.SLASH, 1), Fx.SHADOW, tp.x, tp.y, tp.z, 0.8, 0.25, 0.6, 2.8, 0.0, 8, -1, 56.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, "minecraft:entity.endermen.teleport", 0.75f, 1.2f);
                target.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 45, 0, false, false));
                hurtFoe(own, target, base * 1.3f);
                break;
            }
            case "undying_king": {
                Fx.sendFar(this.world, 2, Fx.NECRO, this.posX, this.posY + 0.4, this.posZ, 0.0, 0.0, 0.0, 5.2, 0.0, 12, -1, 64.0);
                Fx.sendFar(this.world, Fx.v(Fx.SLASH, 1), Fx.BLOOD, tp.x, tp.y, tp.z, 0.8, 0.3, -0.6, 3.2, 0.0, 9, -1, 64.0);
                Fx.sound(this.world, this.posX, this.posY, this.posZ, ModSounds.id("slash_heavy"), 0.9f, 0.85f);
                for (EntityLivingBase f : foesAround(this.getPositionVector(), 5.5)) {
                    f.addPotionEffect(new PotionEffect(MobEffects.WITHER, 65, 1, false, false));
                    float ex = f.getHealth() < f.getMaxHealth() * 0.4f ? 1.35f : 1.0f;
                    hurtFoe(own, f, base * ex);
                }
                break;
            }
            case "astral_calamity": {
                // Cosmic Starfall Nova: orbital beam + radial Astral shockwave
                Fx.sendFar(this.world, Fx.BEAM, Fx.ARCANE, tp.x, target.posY + 14.0, tp.z, tp.x, target.posY + 0.3, tp.z, 1.3, 0.0, 12, -1, 64.0);
                Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.HOLY, tp.x, target.posY, tp.z, 0.0, 1.0, 0.0, 4.4, 1.6, 14, -1, 64.0);
                Fx.sound(this.world, tp.x, tp.y, tp.z, ModSounds.id("meteor_impact"), 0.85f, 1.15f);
                for (EntityLivingBase f : foesAround(tp, 5.2)) {
                    f.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 1, false, false));
                    hurtFoe(own, f, base * 1.35f);
                }
                break;
            }
            default: { // zombie_warlord
                Fx.sendFar(this.world, 2, el, this.posX, this.posY + 0.5, this.posZ, 0.0, 0.0, 0.0, 4.2, 0.0, 10, -1, 56.0);
                Fx.sound(this.world, this.posX, this.posY, this.posZ, ModSounds.id("slash_heavy"), 0.8f, 0.95f);
                own.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 80, 0, false, false));
                for (EntityLivingBase f : foesAround(tp, 4.0)) {
                    hurtFoe(own, f, base * 1.05f);
                }
                break;
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        if (this.owner != null) {
            n.setUniqueId("ua_owner", this.owner);
        }
        n.setString("ua_boss", bossId());
        n.setInteger("ua_tier", echoTier());
        n.setInteger("ua_el", element());
        n.setInteger("ua_life", this.lifeTicks);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        if (n.hasUniqueId("ua_owner")) {
            this.owner = n.getUniqueId("ua_owner");
        }
        if (n.hasKey("ua_boss")) this.dataManager.set(DW_BOSS, n.getString("ua_boss"));
        if (n.hasKey("ua_tier")) this.dataManager.set(DW_TIER, n.getInteger("ua_tier"));
        if (n.hasKey("ua_el")) this.dataManager.set(DW_EL, n.getInteger("ua_el"));
        if (n.hasKey("ua_life")) this.lifeTicks = n.getInteger("ua_life");
    }

    private static final class AIFollowOwner extends EntityAIBase {
        private final EntityBossEcho echo;
        private int repath;

        AIFollowOwner(EntityBossEcho echo) {
            this.echo = echo;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityPlayer o = echo.ownerEntity();
            return o != null && echo.getAttackTarget() == null && echo.getDistanceSq(o) > 25.0;
        }

        @Override
        public boolean shouldContinueExecuting() {
            EntityPlayer o = echo.ownerEntity();
            return o != null && echo.getAttackTarget() == null && echo.getDistanceSq(o) > 12.0;
        }

        @Override
        public void updateTask() {
            EntityPlayer o = echo.ownerEntity();
            if (o == null) return;
            double dSq = echo.getDistanceSq(o);
            if (dSq > 440.0) {
                echo.setLocationAndAngles(o.posX + (echo.rand.nextDouble() - 0.5) * 3.0, o.posY + 0.2, o.posZ + (echo.rand.nextDouble() - 0.5) * 3.0, o.rotationYaw, 0.0f);
                echo.getNavigator().clearPath();
                return;
            }
            if (--this.repath <= 0) {
                this.repath = 8;
                echo.getNavigator().tryMoveToEntityLiving(o, 1.35);
            }
        }
    }

    private static final class AIAssistOwner extends EntityAITarget {
        private final EntityBossEcho echo;
        private EntityLivingBase pick;

        AIAssistOwner(EntityBossEcho echo) {
            super(echo, false);
            this.echo = echo;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityPlayer o = echo.ownerEntity();
            if (o == null) return false;
            EntityLivingBase hit = o.getLastAttackedEntity();
            if (hit != null && echo.isValidFoe(hit) && echo.getDistanceSq(hit) <= 576.0) {
                this.pick = hit;
                return true;
            }
            EntityLivingBase rev = o.getRevengeTarget();
            if (rev != null && echo.isValidFoe(rev) && echo.getDistanceSq(rev) <= 576.0) {
                this.pick = rev;
                return true;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            this.taskOwner.setAttackTarget(this.pick);
            super.startExecuting();
        }
    }
}
