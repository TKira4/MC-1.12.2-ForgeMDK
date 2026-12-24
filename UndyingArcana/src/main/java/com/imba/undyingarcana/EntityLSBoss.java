/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.CombatActive;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.SkillShapes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializer;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public abstract class EntityLSBoss
extends EntityMob implements MobAnim.Animated {
    private static final DataParameter<Integer> CLIP = EntityDataManager.createKey(EntityLSBoss.class, (DataSerializer)DataSerializers.VARINT);
    public static final int ANIM_IDLE = 0;
    public static final int ANIM_WINDUP = 1;
    public static final int ANIM_CLEAVE = 2;
    public static final int ANIM_CHANNEL = 3;
    public static final int ANIM_SLAM = 4;
    public static final int ANIM_STUNNED = 5;
    public static final int ANIM_LUNGE = 6;
    public static final int ANIM_THRUST = 7;
    public static final int ANIM_BACKHAND = 8;
    public static final int ANIM_KNEEL = 9;
    public static final int ANIM_RAISE = 10;
    public static final int ANIM_DOMAIN = 11;
    /** Coming in and dying: each boss its own clip (tools/boss_stage_clips.py) and surroundings (BossStage). */
    public static final int ANIM_ARRIVE = 12;
    public static final int ANIM_DEATH = 13;
    static final int ARRIVE = 44, DYING = 48;
    private static final DataParameter<Byte> ANIM_STATE = EntityDataManager.createKey(EntityLSBoss.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Integer> ANIM_START = EntityDataManager.createKey(EntityLSBoss.class, (DataSerializer)DataSerializers.VARINT);
    private static final DataParameter<Byte> ANIM_DUR = EntityDataManager.createKey(EntityLSBoss.class, (DataSerializer)DataSerializers.BYTE);
    /** The move a move state belongs to (-1 = a plain melee swing), so each move can show its own clip. */
    private static final DataParameter<Byte> ANIM_MOVE = EntityDataManager.createKey(EntityLSBoss.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Byte> POSTURE_SYNC = EntityDataManager.createKey(EntityLSBoss.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Byte> STUN_SYNC = EntityDataManager.createKey(EntityLSBoss.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Byte> PHASE_SYNC = EntityDataManager.createKey(EntityLSBoss.class, (DataSerializer)DataSerializers.BYTE);
    protected final BossInfoServer bossInfo;
    protected int age;
    protected boolean scaled;
    private int posture;
    private int postureDecay;
    private int stunnedTicks;
    private long dmgWinTick;
    private float dmgWinSum;
    private final List<Telegraph> telegraphs = new ArrayList<Telegraph>();
    protected static final int NONE = -1;
    protected int phase = 1;
    /** The phase the clients last saw a phase-change moment for (0 until the first tick). */
    private int fxPhase;
    protected int move = -1;
    protected int moveT;
    protected int gap = 40;
    protected int lastMove = -1;
    protected float lockYaw;
    protected Vec3d mark = Vec3d.ZERO;
    protected Vec3d dashDir = Vec3d.ZERO;
    protected final List<Integer> struck = new ArrayList<Integer>();
    private final List<Telegraph> later = new ArrayList<Telegraph>();
    protected boolean summoned;
    /** Ticks left of its entrance: it does not act and cannot be hurt. */
    private int arriving;
    private int dying;

    @Override
    public DataParameter<Integer> clipKey() {
        return CLIP;
    }

    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(ANIM_STATE, (byte)0);
        this.dataManager.register(ANIM_START, 0);
        this.dataManager.register(ANIM_DUR, (byte)10);
        this.dataManager.register(ANIM_MOVE, (byte)-1);
        this.dataManager.register(POSTURE_SYNC, (byte)0);
        this.dataManager.register(STUN_SYNC, (byte)0);
        this.dataManager.register(PHASE_SYNC, (byte)1);
        this.dataManager.register(CLIP, 0);
    }

    public int postureSynced() {
        return ((Byte)this.dataManager.get(POSTURE_SYNC)).byteValue();
    }

    public int stunSynced() {
        return ((Byte)this.dataManager.get(STUN_SYNC)).byteValue();
    }

    public int phaseSynced() {
        return Math.max(1, ((Byte)this.dataManager.get(PHASE_SYNC)).byteValue());
    }

    public void playAnim(int state, int durationTicks) {
        if (this.world.isRemote) {
            return;
        }
        this.dataManager.set(ANIM_STATE, (byte)state);
        this.dataManager.set(ANIM_START, this.ticksExisted);
        this.dataManager.set(ANIM_DUR, (byte)Math.max(1, Math.min(120, durationTicks)));
        this.dataManager.set(ANIM_MOVE, (byte)(this.quietWindup ? -1 : this.move));
        if (!this.quietWindup) {
            this.windupGlint(state, durationTicks);
        }
    }

    /** Set while CombatActive plays the plain melee swing, which flashes its own glint. */
    boolean quietWindup;
    /** World tick of the glint already scheduled (several telegraphs in one tick share it). */
    private long glintAt = -1L;
    /** Blows struck up to this world tick are red: no parry, no guard. */
    private long redUntil;

    /**
     * Every boss move winds up with a state of its own for a set time and strikes as it ends. The glint
     * comes 6 ticks before: gold for a raised weapon (1), red for spells, charges and leaps (3, 6, 9, 10).
     */
    private void windupGlint(int state, int dur) {
        boolean red = state == 3 || state == 6 || state == 9 || state == 10;
        if (state != 1 && !red || dur < 6 || dur > 30) {
            return;
        }
        int lead = Math.max(1, dur - MobAnim.GLINT_LEAD);
        long at = this.world.getTotalWorldTime() + lead;
        if (at == this.glintAt) {
            return;
        }
        this.glintAt = at;
        int start = this.ticksExisted;
        this.later(lead, () -> {
            if (this.isStunned() || this.animStart() != start) {
                return;
            }
            MobAnim.glint(this, red, true);
            if (red) {
                this.redUntil = this.world.getTotalWorldTime() + MobAnim.GLINT_LEAD + 14L;
            }
        });
    }

    /** True while the boss's current blows are red (a red clip, or a red wind-up just flashed). */
    public boolean redNow() {
        return MobAnim.redNow(this) || this.world.getTotalWorldTime() <= this.redUntil;
    }

    public int animState() {
        return ((Byte)this.dataManager.get(ANIM_STATE)).byteValue();
    }

    /** When the running animation began, by this side's own clock: a client that met it later counts fewer ticks than the server. */
    public int animStart() {
        return this.world.isRemote ? this.animFrom : (Integer)this.dataManager.get(ANIM_START);
    }

    private int animFrom;

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (this.world.isRemote && ANIM_START.equals(key)) {
            this.animFrom = this.ticksExisted;
        }
    }

    public int animMove() {
        return ((Byte)this.dataManager.get(ANIM_MOVE)).byteValue();
    }

    public int animDur() {
        return Math.max(1, ((Byte)this.dataManager.get(ANIM_DUR)).byteValue());
    }

    /** Stun after losing a domain clash (+25% damage taken is handled by SpellDomains). */
    public void domainBroken(int ticks) {
        this.stunnedTicks = Math.max(this.stunnedTicks, ticks);
        this.dataManager.set(STUN_SYNC, (byte)Math.min(120, this.stunnedTicks));
        this.telegraphs.clear();
        this.playAnim(5, ticks);
        this.announce("\u2726 " + this.getName() + "'s domain is SHATTERED! (3s stun, +25% dmg)", TextFormatting.GOLD);
    }

    public boolean isStunned() {
        return this.stunnedTicks > 0;
    }

    public void addPosture(EntityPlayerMP by, int amount) {
        if (this.world.isRemote || this.stunnedTicks > 0 || this.getMaxHealth() <= 50.0f) {
            return;
        }
        this.posture += amount;
        this.postureDecay = 200;
        if (this.posture >= 3) {
            this.posture = 0;
            this.stunnedTicks = 60;
            this.dataManager.set(POSTURE_SYNC, (byte)0);
            this.dataManager.set(STUN_SYNC, (byte)60);
            this.telegraphs.clear();
            this.playAnim(5, 60);
            this.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 5));
            this.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 1));
            Fx.at(this.world, Fx.v(3, 1), 12, this.posX, this.posY + (double)this.height * 0.5, this.posZ, 3.0);
            Fx.at(this.world, Fx.v(2, 1), 12, this.posX, this.posY + 0.2, this.posZ, 5.0);
            Fx.sound(this.world, this.posX, this.posY + 1.0, this.posZ, ModSounds.id("posture_break"), 1.15f, 0.9f);
            DamageNumbers.callout(this, DamageNumbers.FLAG_STAGGER);
            this.announce("\u2726 " + this.getName() + "'s posture is BROKEN! (3s stun, +45% dmg)", TextFormatting.GOLD);
        } else {
            this.dataManager.set(POSTURE_SYNC, (byte)Math.min(3, this.posture));
            if (by != null) {
                by.sendStatusMessage(new TextComponentString("\u00a7eBoss Posture: \u00a7f" + this.posture + "/3"), true);
            }
        }
    }

    protected void telegraphDomain(int delayTicks, int el, double x, double y, double z, double radius, Runnable fire) {
        this.playAnim(ANIM_DOMAIN, delayTicks);
        Fx.sendFar(this.world, 12, el, x, y + 0.10, z, 0.0, 0.0, 0.0, radius, 0.0, delayTicks, -1, 96.0);
        Fx.sendFar(this.world, 2, el, x, y + 0.14, z, 0.0, 0.0, 0.0, radius, 0.0, delayTicks, -1, 96.0);
        Fx.sendFar(this.world, Fx.v(2, 1), el, x, y + 1.4, z, 0.0, 0.0, 0.0, 3.8, 0.0, delayTicks, -1, 96.0);
        this.voice("warn");
        this.telegraphs.add(new Telegraph(delayTicks, () -> {
            this.playAnim(4, 14);
            CombatActive.runRawHit(true, fire);
        }));
    }

    protected void telegraph(int delayTicks, int el, double x, double y, double z, double radius, Runnable fire) {
        this.playAnim(3, delayTicks);
        Fx.send(this.world, 12, el, x, y + 0.08, z, 0.0, 0.0, 0.0, radius, 0.0, delayTicks, -1);
        Fx.send(this.world, 2, el, x, y + 0.12, z, 0.0, 0.0, 0.0, radius, 0.0, delayTicks, -1);
        this.voice("warn");
        this.telegraphs.add(new Telegraph(delayTicks, () -> {
            this.playAnim(4, 9);
            CombatActive.runRawHit(this.redNow(), fire);
        }));
    }

    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.arriving > 0 && source != DamageSource.OUT_OF_WORLD) {
            return false;
        }
        if (!this.world.isRemote && source != DamageSource.OUT_OF_WORLD && amount > 0.0f && this.getMaxHealth() > 50.0f) {
            float winCap;
            long now;
            if (this.stunnedTicks > 0) {
                amount *= 1.45f;
            }
            float soft = this.getMaxHealth() * (this.stunnedTicks > 0 ? 0.14f : 0.1f);
            float hard = this.getMaxHealth() * (this.stunnedTicks > 0 ? 0.22f : 0.18f);
            if (amount > soft) {
                amount = Math.min(hard, soft + (amount - soft) * 0.25f);
            }
            if ((now = this.world.getTotalWorldTime()) - this.dmgWinTick >= 20L) {
                this.dmgWinTick = now;
                this.dmgWinSum = 0.0f;
            }
            if (this.dmgWinSum > (winCap = this.getMaxHealth() * (this.stunnedTicks > 0 ? 0.32f : 0.22f))) {
                amount *= 0.35f;
            }
            this.dmgWinSum += amount;
        }
        return super.attackEntityFrom(source, amount);
    }

    public EntityLSBoss(World world, BossInfo.Color color) {
        super(world);
        this.bossInfo = new BossInfoServer(this.getDisplayName(), color, BossInfo.Overlay.PROGRESS);
        this.experienceValue = 250;
        this.moveHelper = new BossFootwork.Mover(this);
    }

    protected abstract double baseHealth();

    protected abstract double baseDamage();

    protected abstract double baseSpeed();

    protected abstract void abilities(EntityLivingBase var1);

    protected abstract String bossId();

    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(this.baseHealth());
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(this.baseDamage());
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed());
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(40.0);
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.85);
        this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(8.0);
    }

    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.addAttackTask();
        this.tasks.addTask(7, new EntityAIWanderAvoidWater(this, 0.8));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 16.0f));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget((EntityCreature)this, false, new Class[0]));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityPlayer>((EntityCreature)this, EntityPlayer.class, true));
    }

    protected void addAttackTask() {
        this.tasks.addTask(2, BossFootwork.of(this));
    }

    @Override
    protected net.minecraft.entity.EntityBodyHelper createBodyHelper() {
        return new BossFootwork.Body(this);
    }

    BossFootwork.Mover mover() {
        return (BossFootwork.Mover) this.moveHelper;
    }

    /** In the middle of a move, stunned or opening its domain: no walking, no plain blows. */
    boolean busy() {
        return this.move != -1 || this.stunnedTicks > 0 || this.animState() == ANIM_DOMAIN;
    }

    /** Makes its entrance once it is in the world. Call before spawning it. */
    public void arrive() {
        this.arriving = ARRIVE;
        this.playAnim(ANIM_ARRIVE, ARRIVE);
    }

    boolean isArriving() {
        return this.arriving > 0;
    }

    @Override
    protected boolean isMovementBlocked() {
        return this.arriving > 0 || super.isMovementBlocked();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote && this.arriving > 0) {
            BossStage.arrive(this, ARRIVE - this.arriving);
            if (--this.arriving == 0) {
                this.dataManager.set(ANIM_STATE, (byte)0);
            }
        }
    }

    /** Room for a body that drops in from the sky or rises as it dies. */
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox() {
        int s = this.animState();
        return s == ANIM_ARRIVE || s == ANIM_DEATH ? this.getEntityBoundingBox().expand(0.0, 14.0, 0.0).grow(2.0, 0.0, 2.0) : super.getRenderBoundingBox();
    }

    /** A dead body does not stop the next blow. */
    @Override
    public boolean canBeCollidedWith() {
        return super.canBeCollidedWith() && this.isEntityAlive();
    }

    /** It dies in its own way instead of tipping over in a second; the game's own end (experience, gone) comes last. */
    @Override
    protected void onDeathUpdate() {
        if (this.isLesser()) {
            super.onDeathUpdate();
            return;
        }
        if (!this.world.isRemote) {
            BossStage.die(this, this.dying);
        }
        if (++this.dying < DYING) {
            this.deathTime = Math.min(this.dying, 19);
            return;
        }
        this.deathTime = 19;
        if (this.world.isRemote) {
            this.setDead();
        } else {
            super.onDeathUpdate();
        }
    }

    private void scaleOnce() {
        if (this.scaled) {
            return;
        }
        this.scaled = true;
        long weeks = Math.min(10L, this.world.getWorldTime() / 168000L);
        int players = this.playersNear(48.0).size();
        double mult = (1.0 + 0.1 * (double)weeks) * (1.0 + 0.5 * (double)Math.max(0, players - 1)) * Balance.get().bossHealth;
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(this.baseHealth() * mult);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(this.baseDamage() * (1.0 + 0.05 * (double)weeks));
        this.setHealth(this.getMaxHealth());
    }

    protected void updateAITasks() {
        EntityLivingBase target;
        ArrayList<Telegraph> snap;
        super.updateAITasks();
        this.scaleOnce();
        ++this.age;
        if (this.phaseSynced() != this.phase) {
            this.dataManager.set(PHASE_SYNC, (byte)Math.max(1, this.phase));
        }
        if (this.fxPhase == 0) {
            this.fxPhase = this.phase;
        } else if (this.phase > this.fxPhase) {
            this.fxPhase = this.phase;
            Fx.sendFar(this.world, Fx.CINE, this.fxElement(), this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, this.height, 4.0, 30, -1, 96.0);
            Fx.at(this.world, Fx.M_DOME, this.fxElement(), this.posX, this.posY + 0.5, this.posZ, Math.max(4.5, this.height * 2.2));
            this.voice("roar");
        }
        if (!this.later.isEmpty()) {
            snap = new ArrayList<Telegraph>(this.later);
            this.later.clear();
            for (Telegraph l : snap) {
                if (--l.left <= 0) {
                    if (!this.isEntityAlive()) continue;
                    CombatActive.runRawHit(l.fire);
                    continue;
                }
                this.later.add(l);
            }
        }
        if (this.stunnedTicks > 0 && this.move != -1) {
            this.move = -1;
            this.gap = 20;
        }
        if (this.animState() != 0 && this.stunnedTicks <= 0 && this.ticksExisted - this.animStart() >= this.animDur()) {
            this.dataManager.set(ANIM_STATE, (byte)0);
        }
        if (this.stunnedTicks > 0) {
            --this.stunnedTicks;
            if (this.stunnedTicks % 5 == 0 || this.stunnedTicks < 2) {
                this.dataManager.set(STUN_SYNC, (byte)this.stunnedTicks);
            }
            this.motionX *= 0.2;
            this.motionZ *= 0.2;
            if (this.stunnedTicks % 6 == 0) {
                this.particles(EnumParticleTypes.CRIT_MAGIC, this.posX, this.posY + (double)this.height + 0.2, this.posZ, 6, 0.5, 0.05);
            }
            this.bossInfo.setPercent(this.getHealth() / this.getMaxHealth());
            return;
        }
        if (this.posture > 0 && --this.postureDecay <= 0) {
            --this.posture;
            this.dataManager.set(POSTURE_SYNC, (byte)this.posture);
            this.postureDecay = 120;
        }
        if (!this.telegraphs.isEmpty()) {
            snap = new ArrayList<Telegraph>(this.telegraphs);
            this.telegraphs.clear();
            for (Telegraph tg : snap) {
                if (--tg.left <= 0) {
                    if (!this.isEntityAlive()) continue;
                    tg.fire.run();
                    continue;
                }
                this.telegraphs.add(tg);
            }
        }
        SpellDomains.bossTick(this);
        if ((target = this.getAttackTarget()) != null && target.isEntityAlive()) {
            this.abilities(target);
        }
        this.bossInfo.setPercent(this.getHealth() / this.getMaxHealth());
    }

    public void addTrackingPlayer(EntityPlayerMP player) {
        super.addTrackingPlayer(player);
        this.bossInfo.addPlayer(player);
    }

    public void removeTrackingPlayer(EntityPlayerMP player) {
        super.removeTrackingPlayer(player);
        this.bossInfo.removePlayer(player);
    }

    public void setCustomNameTag(String name) {
        super.setCustomNameTag(name);
        this.bossInfo.setName(this.getDisplayName());
    }

    public boolean isNonBoss() {
        return false;
    }

    /** The element of this boss's big moments (phase change, death). */
    int fxElement() {
        switch (this.bossId()) {
            case "frost_lich": return Fx.ICE;
            case "infernal_brute": return Fx.FIRE;
            case "mirror_lich": return Fx.ARCANE;
            case "plague_mother": return Fx.POISON;
            case "thunder_warden": return Fx.LIGHTNING_E;
            case "undying_king": return Fx.NECRO;
            case "void_stalker": return Fx.SHADOW;
            case "bone_colossus": return Fx.EARTH;
            case "gale_sovereign": return Fx.WIND;
            case "fallen_seraph": return Fx.HOLY;
            case "astral_calamity": return Fx.ARCANE;
            default: return Fx.BLOOD;
        }
    }

    /** Its shape stays readable at night and in a dark arena: never darker than under a torch some blocks away. */
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public int getBrightnessForRender() {
        int b = super.getBrightnessForRender();
        return b & 0xF00000 | Math.max(b & 0xFFFF, 0xA0);
    }

    public boolean isLesser() {
        return false;
    }

    public void markSummoned() {
        this.summoned = true;
    }

    protected boolean canDespawn() {
        return !this.summoned && this.getHealth() >= this.getMaxHealth() && this.getAttackTarget() == null;
    }

    public void fall(float distance, float damageMultiplier) {
    }

    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere() && this.rand.nextInt(40) == 0 && this.world.getEntitiesWithinAABB(EntityLSBoss.class, this.getEntityBoundingBox().grow(128.0)).isEmpty();
    }

    protected int pickMove(EntityLivingBase t) {
        return -1;
    }

    protected void runMove(int m, EntityLivingBase t) {
        this.end();
    }

    protected int gapAfter() {
        return 30 + this.rand.nextInt(16);
    }

    protected boolean anchored() {
        return true;
    }

    protected boolean remembered(int m) {
        return true;
    }

    protected boolean tickMoves(EntityLivingBase t) {
        if (this.move == -1) {
            // opening its domain: the next move waits for it
            if (this.animState() != ANIM_DOMAIN && --this.gap <= 0) {
                int m = this.pickMove(t);
                if (m == -1) {
                    this.gap = 10;
                } else {
                    this.start(m, t);
                }
            }
            return false;
        }
        this.getNavigator().clearPath();
        ++this.moveT;
        if (this.anchored()) {
            this.motionX *= 0.3;
            this.motionZ *= 0.3;
        }
        this.holdYaw();
        this.runMove(this.move, t);
        // the blow keeps its line, the eyes follow the player
        this.getLookHelper().setLookPositionWithEntity(t, 45.0f, 30.0f);
        return true;
    }

    protected void start(int m, EntityLivingBase t) {
        this.move = m;
        this.moveT = 0;
        this.struck.clear();
        this.face(t);
        this.mark = new Vec3d(t.posX, t.posY, t.posZ);
    }

    protected void end() {
        if (this.move != -1 && this.remembered(this.move)) {
            this.lastMove = this.move;
        }
        this.move = -1;
        this.gap = this.gapAfter();
    }

    protected int choose(List<Integer> pool) {
        if (pool.isEmpty()) {
            return -1;
        }
        if (pool.stream().anyMatch(o -> o != this.lastMove)) {
            pool.removeIf(m -> m == this.lastMove);
        }
        return pool.get(this.rand.nextInt(pool.size()));
    }

    protected static void weigh(List<Integer> pool, int m, int w) {
        for (int i = 0; i < w; ++i) {
            pool.add(m);
        }
    }

    protected void later(int ticks, Runnable r) {
        this.later.add(new Telegraph(Math.max(1, ticks), r));
    }

    public boolean attackEntityAsMob(Entity e) {
        return this.move == -1 && super.attackEntityAsMob(e);
    }

    protected Vec3d facing() {
        double a = Math.toRadians(this.lockYaw);
        return new Vec3d(-Math.sin(a), 0.0, Math.cos(a));
    }

    protected void face(Entity t) {
        this.lockYaw = (float)Math.toDegrees(Math.atan2(-(t.posX - this.posX), t.posZ - this.posZ));
        this.holdYaw();
    }

    protected void holdYaw() {
        this.renderYawOffset = this.prevRotationYaw = this.lockYaw;
        this.rotationYawHead = this.prevRotationYaw;
        this.rotationYaw = this.prevRotationYaw;
    }

    protected Vec3d ground(double x, double y, double z) {
        return new Vec3d(x, SkillShapes.ground(this.world, x, y + 1.0, z), z);
    }

    protected void fx(int kind, int el, Vec3d at, Vec3d a, double size, double extra, int dur) {
        Fx.send(this.world, kind, el, at.x, at.y, at.z, a.x, a.y, a.z, size, extra, dur, -1);
    }

    /** What a blow of a boss sounds like: the weapon and spell recordings of the mod, eighteen takes each, in place of the game's one or two. */
    private static final java.util.Map<String, String> BLOWS = new java.util.HashMap<String, String>();

    static {
        BLOWS.put("minecraft:entity.lightning.thunder", ModSounds.id("magic_lightning"));
        BLOWS.put("minecraft:entity.lightning.impact", ModSounds.id("magic_lightning"));
        BLOWS.put("minecraft:entity.player.attack.crit", ModSounds.id("slash_heavy"));
        BLOWS.put("minecraft:entity.player.attack.strong", ModSounds.id("slash_heavy"));
        BLOWS.put("minecraft:block.glass.break", ModSounds.id("magic_ice"));
        BLOWS.put("minecraft:entity.irongolem.attack", ModSounds.id("blunt_slam"));
        BLOWS.put("minecraft:entity.wither.break_block", ModSounds.id("blunt_slam"));
        BLOWS.put("minecraft:entity.zombie.break_door_wood", ModSounds.id("blunt_slam"));
        BLOWS.put("minecraft:item.shield.block", ModSounds.id("guard_block"));
        BLOWS.put("minecraft:block.stone.break", ModSounds.id("magic_earth"));
        BLOWS.put("minecraft:entity.blaze.shoot", ModSounds.id("magic_fire"));
        BLOWS.put("minecraft:entity.ghast.shoot", ModSounds.id("magic_fire"));
        BLOWS.put("minecraft:entity.snowball.throw", ModSounds.id("dodge_whoosh"));
        BLOWS.put("minecraft:entity.enderdragon.flap", ModSounds.id("magic_wind"));
        BLOWS.put("minecraft:item.elytra.flying", ModSounds.id("magic_wind"));
        BLOWS.put("minecraft:entity.parrot.fly", ModSounds.id("magic_wind"));
    }

    protected void snd(String id, float vol, float pitch) {
        this.sndAt(new Vec3d(this.posX, this.posY + 1.5, this.posZ), id, vol, pitch);
    }

    protected void sndAt(Vec3d at, String id, float vol, float pitch) {
        String own = BLOWS.get(id);
        if (own != null) {
            // the game's sounds were bent far to sound big; these are big, and only follow a little
            id = own;
            pitch = Math.max(0.8f, Math.min(1.15f, 1.0f + (pitch - 1.0f) * 0.3f));
        }
        Fx.sound(this.world, at.x, at.y, at.z, id, vol, pitch);
    }

    /** One throat: a growl waits until the last call is over, a warning or a roar cuts in. */
    private long throatUntil;

    /**
     * The boss's own voice: "voice" (growls on lesser moves and when hurt), "warn" (always the same call, before a blow
     * to get away from), "roar" (entrance, new phase) and "die".
     */
    protected void voice(String kind) {
        if (this.world.isRemote) {
            return;
        }
        long now = this.world.getTotalWorldTime();
        boolean growl = "voice".equals(kind);
        if (growl && now < this.throatUntil) {
            return;
        }
        this.throatUntil = now + (growl ? 36 : "warn".equals(kind) ? 30 : 60);
        net.minecraft.util.SoundEvent s = ModSounds.EVENTS.get(ModSounds.voice(this.bossId(), kind));
        if (s != null) {
            float vol = growl ? 1.1f : "warn".equals(kind) ? 1.6f : 2.2f;
            this.sound(s, this.isLesser() ? vol * 0.7f : vol, this.isLesser() ? 1.15f : 1.0f);
        }
    }

    /** Hurt often, heard now and then. */
    @Override
    protected void playHurtSound(DamageSource source) {
        if (!this.world.isRemote && this.rand.nextInt(3) == 0) {
            this.voice("voice");
        }
    }

    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() {
        return null; // its last voice comes with onDeath
    }

    protected void telegraphAt(int el, Vec3d at, double r, int ticks) {
        this.fx(12, el, at.addVector(0.0, 0.08, 0.0), Vec3d.ZERO, r, 0.0, ticks);
        this.fx(2, el, at.addVector(0.0, 0.12, 0.0), Vec3d.ZERO, r, 0.0, ticks);
    }

    protected int strike(Predicate<EntityPlayer> in, float mult, double push, double lift, boolean once) {
        int n = 0;
        for (EntityPlayer p : this.playersNear(32.0)) {
            if (!in.test(p) || once && this.struck.contains(p.getEntityId())) continue;
            if (once) {
                this.struck.add(p.getEntityId());
            }
            boolean[] landed = new boolean[]{false};
            CombatActive.runRawHit(this.redNow(), () -> {
                landed[0] = p.attackEntityFrom(DamageSource.causeMobDamage((EntityLivingBase)this), this.dmg(mult));
            });
            if (!landed[0]) continue;
            ++n;
            Vec3d d = new Vec3d(p.posX - this.posX, 0.0, p.posZ - this.posZ);
            d = d.lengthSquared() < 1.0E-4 ? this.facing() : d.normalize();
            p.motionX = d.x * push;
            p.motionZ = d.z * push;
            if (lift > 0.0) {
                p.motionY = lift;
            }
            p.velocityChanged = true;
        }
        return n;
    }

    protected boolean inCone(EntityPlayer p, double range, double halfDeg) {
        Vec3d d = new Vec3d(p.posX - this.posX, 0.0, p.posZ - this.posZ);
        double len = d.lengthVector();
        if (len > range + (double)p.width || len < 0.001) {
            return len < 1.5;
        }
        return Math.abs(p.posY - this.posY) < 3.5 && d.scale(1.0 / len).dotProduct(this.facing()) >= Math.cos(Math.toRadians(halfDeg));
    }

    protected static boolean nearLine(EntityPlayer p, Vec3d a, Vec3d dir, double len, double w) {
        Vec3d d = new Vec3d(p.posX - a.x, 0.0, p.posZ - a.z);
        double along = d.dotProduct(dir);
        if (along < -w || along > len + w) {
            return false;
        }
        Vec3d perp = d.subtract(dir.scale(along));
        return perp.lengthVector() <= w && Math.abs(p.posY - a.y) < 3.0;
    }

    protected static boolean nearPoint(EntityPlayer p, Vec3d at, double r) {
        double dx = p.posX - at.x;
        double dz = p.posZ - at.z;
        return dx * dx + dz * dz <= r * r && Math.abs(p.posY - at.y) < 3.0;
    }

    protected void slashFx(int el, boolean backhand, double size) {
        Vec3d f = this.facing();
        Vec3d at = new Vec3d(this.posX, this.posY + (double)this.height * 0.52, this.posZ).add(f.scale(1.15));
        Fx.sendFar(this.world, Fx.v(Fx.SLASH, backhand ? 1 : 0), el, at.x, at.y, at.z,
                f.x, backhand ? -0.18 : 0.18, f.z, Math.max(2.6, size * 1.15), 0.0, 9, -1, 64.0);
        this.fx(0, el, at, f, size * 0.7, backhand ? 2.9 : 2.5, 5);
        this.snd(ModSounds.id("slash_heavy"), 1.05f, backhand ? 0.78f : 0.68f);
    }

    protected List<EntityPlayer> playersNear(double r) {
        AxisAlignedBB box = this.getEntityBoundingBox().grow(r);
        return this.world.getEntitiesWithinAABB(EntityPlayer.class, box, p -> p != null && p.isEntityAlive() && !p.isCreative() && !p.isSpectator() && p.getDistanceSq(this) <= r * r);
    }

    protected <T extends EntityLivingBase> int countNear(Class<T> cls, double r) {
        return this.world.getEntitiesWithinAABB(cls, this.getEntityBoundingBox().grow(r)).size();
    }

    protected void particles(EnumParticleTypes t, double x, double y, double z, int count, double spread, double speed) {
        if (this.world instanceof WorldServer) {
            ((WorldServer)this.world).spawnParticle(t, x, y, z, count, spread, spread, spread, speed, new int[0]);
        }
    }

    protected void ring(EnumParticleTypes t, double r, double y, int n) {
        n = Math.min(n, 16);
        for (int i = 0; i < n; ++i) {
            double a = Math.PI * 2 * (double)i / (double)n;
            this.particles(t, this.posX + Math.cos(a) * r, this.posY + y, this.posZ + Math.sin(a) * r, 1, 0.05, 0.01);
        }
    }

    protected void sound(SoundEvent s, float vol, float pitch) {
        this.world.playSound(null, this.posX, this.posY, this.posZ, s, SoundCategory.HOSTILE, vol, pitch);
    }

    protected float dmg(float mult) {
        return (float)(this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * (double)mult);
    }

    protected void announce(String text, TextFormatting color) {
        for (EntityPlayer p : this.playersNear(64.0)) {
            p.sendMessage(new TextComponentString((Object)((Object)color) + text));
        }
    }

    protected int fighters() {
        return Math.max(1, this.playersNear(48.0).size());
    }

    protected void dropFewItems(boolean wasRecentlyHit, int looting) {
        if (this.isLesser()) {
            return;
        }
        int extra = this.fighters() - 1;
        int cores = 1;
        for (int i = 0; i < extra; ++i) {
            if (!(this.rand.nextFloat() < 0.4f)) continue;
            ++cores;
        }
        this.entityDropItem(new ItemStack(ModItems.MYTHIC_CORE, cores), 1.0f);
        this.entityDropItem(new ItemStack(ModItems.RELIC_SHARD, 6 + this.rand.nextInt(4 + looting) + 3 * extra), 1.0f);
        if (this.rand.nextInt(2) == 0 && !ModItems.BLUEPRINTS.isEmpty()) {
            this.entityDropItem(new ItemStack(ModItems.BLUEPRINTS.get(this.rand.nextInt(ModItems.BLUEPRINTS.size()))), 1.0f);
        }
        if (this.rand.nextInt(4) == 0 && !ModItems.TOMES.isEmpty()) {
            this.entityDropItem(new ItemStack(ModItems.TOMES.get(this.rand.nextInt(ModItems.TOMES.size()))), 1.0f);
        }
        this.entityDropItem(new ItemStack(Items.DIAMOND, 2 + this.rand.nextInt(3)), 1.0f);
    }

    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        if (!this.world.isRemote) {
            this.move = -1;
            this.setInvisible(false);
            this.voice("die");
            if (!this.isLesser()) {
                this.playAnim(ANIM_DEATH, DYING);
            }
            // the burst comes as the last of the body goes
            Fx.sendFar(this.world, Fx.CINE, this.fxElement(), this.posX, this.posY, this.posZ, this.isLesser() ? 0.0 : DYING - 4, 0.0, 0.0, this.height * (this.isLesser() ? 0.6 : 1.0), 5.0, this.isLesser() ? 30 : 60, -1, 128.0);
            Fx.sound(this.world, this.posX, this.posY + 1.0, this.posZ, ModSounds.id("boss_death"), this.isLesser() ? 0.9f : 1.35f, this.isLesser() ? 1.15f : 0.95f);
        }
        if (!this.world.isRemote && !this.isLesser()) {
            String who = cause.getTrueSource() instanceof EntityPlayer ? cause.getTrueSource().getName() : "The survivors";
            for (EntityPlayer p : this.world.playerEntities) {
                p.sendMessage(new TextComponentString((Object)((Object)TextFormatting.GOLD) + who + " has slain the " + this.getName() + "!"));
            }
            Scoreboard sb = this.world.getScoreboard();
            ScoreObjective bk = sb.getObjective("za_bk_" + this.bossId());
            ScoreObjective lb = sb.getObjective("za_lb_boss");
            for (EntityPlayer p : this.playersNear(48.0)) {
                if (bk != null) {
                    sb.getOrCreateScore(p.getName(), bk).increaseScore(1);
                }
                if (lb == null) continue;
                sb.getOrCreateScore(p.getName(), lb).increaseScore(1);
            }
        }
    }

    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("LsScaled", this.scaled);
        tag.setBoolean("LsSummoned", this.summoned);
        tag.setInteger("LsAge", this.age);
        tag.setInteger("LsPhase", this.phase);
    }

    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.scaled = tag.getBoolean("LsScaled");
        this.summoned = tag.getBoolean("LsSummoned");
        this.age = tag.getInteger("LsAge");
        this.phase = Math.max(1, tag.getInteger("LsPhase"));
        if (this.hasCustomName()) {
            this.bossInfo.setName(this.getDisplayName());
        }
    }

    protected static ItemStack stackOf(String id) {
        Item item = Item.getByNameOrId((String)id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static final class Telegraph {
        int left;
        final Runnable fire;

        Telegraph(int left, Runnable fire) {
            this.left = left;
            this.fire = fire;
        }
    }
}

