package com.imba.undyingarcana;

import java.util.List;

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
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Base class for the Undying Arcana bosses: boss bar, scaling with the world's week and nearby players,
 * shared helpers for area attacks and particles, drops (Mythic Core, Relic Shards, blueprint, tome).
 * Each boss adds its abilities in {@link #abilities(EntityLivingBase)}, called every tick on the server while it has a target.
 */
public abstract class EntityLSBoss extends EntityMob {
    public static final int ANIM_IDLE = 0, ANIM_WINDUP = 1, ANIM_CLEAVE = 2, ANIM_CHANNEL = 3, ANIM_SLAM = 4, ANIM_STUNNED = 5;
    private static final net.minecraft.network.datasync.DataParameter<Byte> ANIM_STATE =
            net.minecraft.network.datasync.EntityDataManager.createKey(EntityLSBoss.class, net.minecraft.network.datasync.DataSerializers.BYTE);
    private static final net.minecraft.network.datasync.DataParameter<Integer> ANIM_START =
            net.minecraft.network.datasync.EntityDataManager.createKey(EntityLSBoss.class, net.minecraft.network.datasync.DataSerializers.VARINT);
    private static final net.minecraft.network.datasync.DataParameter<Byte> ANIM_DUR =
            net.minecraft.network.datasync.EntityDataManager.createKey(EntityLSBoss.class, net.minecraft.network.datasync.DataSerializers.BYTE);

    protected final BossInfoServer bossInfo;
    protected int age;
    protected boolean scaled;
    private int posture;
    private int postureDecay;
    private int stunnedTicks;
    private long dmgWinTick;
    private float dmgWinSum;
    private final List<Telegraph> telegraphs = new java.util.ArrayList<>();

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(ANIM_STATE, (byte) 0);
        dataManager.register(ANIM_START, 0);
        dataManager.register(ANIM_DUR, (byte) 10);
    }

    public void playAnim(int state, int durationTicks) {
        if (world.isRemote) {
            return;
        }
        dataManager.set(ANIM_STATE, (byte) state);
        dataManager.set(ANIM_START, ticksExisted);
        dataManager.set(ANIM_DUR, (byte) Math.max(1, Math.min(120, durationTicks)));
    }

    public int animState() {
        return dataManager.get(ANIM_STATE);
    }

    public int animStart() {
        return dataManager.get(ANIM_START);
    }

    public int animDur() {
        return Math.max(1, dataManager.get(ANIM_DUR));
    }

    private static final class Telegraph {
        int left;
        final Runnable fire;

        Telegraph(int left, Runnable fire) {
            this.left = left;
            this.fire = fire;
        }
    }

    public boolean isStunned() {
        return stunnedTicks > 0;
    }

    /** Called when a player lands a Perfect Parry against this boss. At 3 posture -> 3s Posture Break stun! */
    public void addPosture(EntityPlayerMP by, int amount) {
        if (world.isRemote || stunnedTicks > 0 || getMaxHealth() <= 50F) {
            return;
        }
        posture += amount;
        postureDecay = 200;
        if (posture >= 3) {
            posture = 0;
            stunnedTicks = 60;
            telegraphs.clear();
            playAnim(ANIM_STUNNED, 60);
            addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.SLOWNESS, 60, 5));
            addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.WEAKNESS, 60, 1));
            Fx.at(world, Fx.NOVA, Fx.HOLY, posX, posY + height * 0.5, posZ, 3.0);
            Fx.at(world, Fx.RING, Fx.HOLY, posX, posY + 0.2, posZ, 5.0);
            sound(net.minecraft.init.SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 1.5F, 0.9F);
            announce("\u2726 " + getName() + "'s posture is BROKEN! (3s stun, +45% dmg)", TextFormatting.GOLD);
        } else if (by != null) {
            by.sendStatusMessage(new TextComponentString("\u00a7eBoss Posture: \u00a7f" + posture + "/3"), true);
        }
    }

    /** Draws a visible ground warning ring for delayTicks (~1s), then fires the ability unless the boss dies or is stunned. */
    protected void telegraph(int delayTicks, int el, double x, double y, double z, double radius, Runnable fire) {
        playAnim(ANIM_CHANNEL, delayTicks);
        Fx.send(world, Fx.RUNES, el, x, y + 0.08, z, 0, 0, 0, radius, 0, delayTicks, -1);
        Fx.send(world, Fx.RING, el, x, y + 0.12, z, 0, 0, 0, radius, 0, delayTicks, -1);
        Fx.sound(world, x, y, z, "minecraft:block.note.bass", 1.1F, 0.65F);
        telegraphs.add(new Telegraph(delayTicks, () -> {
            playAnim(ANIM_SLAM, 9);
            CombatActive.runRawHit(fire);
        }));
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!world.isRemote && source != DamageSource.OUT_OF_WORLD && amount > 0 && getMaxHealth() > 50F) {
            if (stunnedTicks > 0) {
                amount *= 1.45F;
            }
            // Anti one-shot soft-cap (allows strong builds to shine while keeping boss phases & parries meaningful)
            float soft = getMaxHealth() * (stunnedTicks > 0 ? 0.14F : 0.10F);
            float hard = getMaxHealth() * (stunnedTicks > 0 ? 0.22F : 0.18F);
            if (amount > soft) {
                amount = Math.min(hard, soft + (amount - soft) * 0.25F);
            }
            long now = world.getTotalWorldTime();
            if (now - dmgWinTick >= 20) {
                dmgWinTick = now;
                dmgWinSum = 0;
            }
            float winCap = getMaxHealth() * (stunnedTicks > 0 ? 0.32F : 0.22F);
            if (dmgWinSum > winCap) {
                amount *= 0.35F;
            }
            dmgWinSum += amount;
        }
        return super.attackEntityFrom(source, amount);
    }

    public EntityLSBoss(World world, BossInfo.Color color) {
        super(world);
        bossInfo = new BossInfoServer(getDisplayName(), color, BossInfo.Overlay.PROGRESS);
        experienceValue = 250;
    }

    protected abstract double baseHealth();

    protected abstract double baseDamage();

    protected abstract double baseSpeed();

    protected abstract void abilities(EntityLivingBase target);

    /** Registry path, e.g. "infernal_brute" (scoreboard za_bk_<id> for quests and the leaderboard). */
    protected abstract String bossId();

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(baseHealth());
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(baseDamage());
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(baseSpeed());
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(40.0D);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.85D);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(8.0D);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        addAttackTask();
        tasks.addTask(7, new EntityAIWanderAvoidWater(this, 0.8D));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 16.0F));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
    }

    protected void addAttackTask() {
        tasks.addTask(2, new net.minecraft.entity.ai.EntityAIAttackMelee(this, 1.0D, true));
    }

    /** Health x(1 + 10% per in-game week, max +100%) x(1 + 50% per extra player within 48 blocks). Done once. */
    private void scaleOnce() {
        if (scaled) {
            return;
        }
        scaled = true;
        long weeks = Math.min(10L, world.getWorldTime() / 168000L);
        int players = playersNear(48.0D).size();
        double mult = (1.0D + 0.1D * weeks) * (1.0D + 0.5D * Math.max(0, players - 1));
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(baseHealth() * mult);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(baseDamage() * (1.0D + 0.05D * weeks));
        setHealth(getMaxHealth());
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        scaleOnce();
        age++;
        if (animState() != ANIM_IDLE && stunnedTicks <= 0 && ticksExisted - animStart() >= animDur()) {
            dataManager.set(ANIM_STATE, (byte) ANIM_IDLE);
        }
        if (stunnedTicks > 0) {
            stunnedTicks--;
            motionX *= 0.2;
            motionZ *= 0.2;
            if (stunnedTicks % 6 == 0) {
                particles(EnumParticleTypes.CRIT_MAGIC, posX, posY + height + 0.2, posZ, 6, 0.5D, 0.05D);
            }
            bossInfo.setPercent(getHealth() / getMaxHealth());
            return;
        }
        if (posture > 0 && --postureDecay <= 0) {
            posture--;
            postureDecay = 120;
        }
        if (!telegraphs.isEmpty()) {
            List<Telegraph> snap = new java.util.ArrayList<>(telegraphs);
            telegraphs.clear();
            for (Telegraph tg : snap) {
                if (--tg.left <= 0) {
                    if (isEntityAlive()) {
                        tg.fire.run();
                    }
                } else {
                    telegraphs.add(tg);
                }
            }
        }
        EntityLivingBase target = getAttackTarget();
        if (target != null && target.isEntityAlive()) {
            abilities(target);
        }
        bossInfo.setPercent(getHealth() / getMaxHealth());
    }

    @Override
    public void addTrackingPlayer(EntityPlayerMP player) {
        super.addTrackingPlayer(player);
        bossInfo.addPlayer(player);
    }

    @Override
    public void removeTrackingPlayer(EntityPlayerMP player) {
        super.removeTrackingPlayer(player);
        bossInfo.removePlayer(player);
    }

    @Override
    public void setCustomNameTag(String name) {
        super.setCustomNameTag(name);
        bossInfo.setName(getDisplayName());
    }

    @Override
    public boolean isNonBoss() {
        return false;
    }

    protected boolean summoned;

    public void markSummoned() {
        this.summoned = true;
    }

    @Override
    protected boolean canDespawn() {
        return !summoned && getHealth() >= getMaxHealth() && getAttackTarget() == null;
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
    }

    /** Natural spawns are rare: 1 in 40 of the normal spawn attempts, and never near another boss. */
    @Override
    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere() && rand.nextInt(40) == 0
                && world.getEntitiesWithinAABB(EntityLSBoss.class, getEntityBoundingBox().grow(128.0D)).isEmpty();
    }

    // ---------- helpers ----------
    protected List<EntityPlayer> playersNear(double r) {
        AxisAlignedBB box = getEntityBoundingBox().grow(r);
        return world.getEntitiesWithinAABB(EntityPlayer.class, box, p -> p != null && p.isEntityAlive() && !p.isCreative()
                && !p.isSpectator() && p.getDistanceSq(this) <= r * r);
    }

    protected <T extends EntityLivingBase> int countNear(Class<T> cls, double r) {
        return world.getEntitiesWithinAABB(cls, getEntityBoundingBox().grow(r)).size();
    }

    protected void particles(EnumParticleTypes t, double x, double y, double z, int count, double spread, double speed) {
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(t, x, y, z, count, spread, spread, spread, speed);
        }
    }

    protected void ring(EnumParticleTypes t, double r, double y, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0D * i / n;
            particles(t, posX + Math.cos(a) * r, posY + y, posZ + Math.sin(a) * r, 1, 0.05D, 0.01D);
        }
    }

    protected void sound(SoundEvent s, float vol, float pitch) {
        world.playSound(null, posX, posY, posZ, s, SoundCategory.HOSTILE, vol, pitch);
    }

    protected float dmg(float mult) {
        return (float) (getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue() * mult);
    }

    protected void announce(String text, TextFormatting color) {
        for (EntityPlayer p : playersNear(64.0D)) {
            p.sendMessage(new TextComponentString(color + text));
        }
    }

    // ---------- drops ----------
    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int looting) {
        entityDropItem(new ItemStack(ModItems.MYTHIC_CORE), 1.0F);
        entityDropItem(new ItemStack(ModItems.RELIC_SHARD, 8 + rand.nextInt(5 + looting)), 1.0F);
        if (rand.nextInt(2) == 0 && !ModItems.BLUEPRINTS.isEmpty()) {
            entityDropItem(new ItemStack(ModItems.BLUEPRINTS.get(rand.nextInt(ModItems.BLUEPRINTS.size()))), 1.0F);
        }
        if (rand.nextInt(10) < 3 && !ModItems.TOMES.isEmpty()) {
            entityDropItem(new ItemStack(ModItems.TOMES.get(rand.nextInt(ModItems.TOMES.size()))), 1.0F);
        }
        entityDropItem(new ItemStack(net.minecraft.init.Items.DIAMOND, 3 + rand.nextInt(3)), 1.0F);
    }

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        if (!world.isRemote) {
            String who = cause.getTrueSource() instanceof EntityPlayer ? cause.getTrueSource().getName() : "The survivors";
            for (EntityPlayer p : world.playerEntities) {
                p.sendMessage(new TextComponentString(TextFormatting.GOLD + who + " has slain the " + getName() + "!"));
            }
            // Everyone who fought nearby gets the kill (updates scoreboard directly without spamming commands).
            net.minecraft.scoreboard.Scoreboard sb = world.getScoreboard();
            net.minecraft.scoreboard.ScoreObjective bk = sb.getObjective("za_bk_" + bossId());
            net.minecraft.scoreboard.ScoreObjective lb = sb.getObjective("za_lb_boss");
            for (EntityPlayer p : playersNear(48.0D)) {
                if (bk != null) {
                    sb.getOrCreateScore(p.getName(), bk).increaseScore(1);
                }
                if (lb != null) {
                    sb.getOrCreateScore(p.getName(), lb).increaseScore(1);
                }
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("LsScaled", scaled);
        tag.setBoolean("LsSummoned", summoned);
        tag.setInteger("LsAge", age);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        scaled = tag.getBoolean("LsScaled");
        summoned = tag.getBoolean("LsSummoned");
        age = tag.getInteger("LsAge");
        if (hasCustomName()) {
            bossInfo.setName(getDisplayName());
        }
    }

    protected static ItemStack stackOf(String id) {
        Item item = Item.getByNameOrId(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }
}
