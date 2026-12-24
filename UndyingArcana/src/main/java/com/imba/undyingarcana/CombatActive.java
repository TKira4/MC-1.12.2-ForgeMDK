/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.EntityAcidSpit;
import com.imba.undyingarcana.EntityInfernalBrute;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityPlagueMother;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.EntityVoidStalker;
import com.imba.undyingarcana.EntityZombieWarlord;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.HitStop;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.MeleeCombat;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SkillStatus;
import com.imba.undyingarcana.SpellVM;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.ZType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class CombatActive {
    public static final int PARRY_WINDOW = 7;
    public static final int PARRY_CD = 20;
    public static final float PARRY_COST = 10.0f;
    public static final int DODGE_IFRAMES = 7;
    public static final int DODGE_CD = 32;
    public static final float DODGE_COST = 18.0f;
    public static final int RIPOSTE_TICKS = 50;
    private static final Map<UUID, State> STATES = new HashMap<UUID, State>();
    private static final Map<Integer, PendingStrike> PENDING = new HashMap<Integer, PendingStrike>();
    private static boolean executingWindup;
    /** True while a blow that cannot be parried or guarded is being dealt. */
    static boolean redHit;
    /** The windup strike being dealt right now, so a parry knows whether more blows follow. */
    private static PendingStrike current;
    /** Half-angle of the cone in front of a mob that its blow covers when it lands. */
    public static final double CONE_HALF_DEG = 40.0;
    /** How fast a winding-up mob may turn (degrees a tick) before the glint; after it, it is committed. */
    public static final float WINDUP_TURN = 10.0f;
    public static final int POSE_GUARD = 50;
    public static final int POSE_GUARD_END = 51;
    public static final int POSE_PARRY = 52;
    public static final int POSE_BLOCK = 53;
    public static final int POSE_BREAK = 54;
    /** The dodge as others see it: 60 + direction (0 forward, 1 back, 2 left, 3 right), drawn by PlayerMotion. */
    public static final int POSE_DODGE = 60;
    /** The execution lunge (coil, leap, plunge to a knee), drawn by PlayerMotion. */
    public static final int POSE_EXEC = 64;

    /** Tells the player and everyone watching them to play a PlayerMotion pose. */
    public static void motionPose(EntityPlayerMP p, int pose, int dur) {
        guardPose(p, pose, dur, 0);
    }

    public static boolean consumeDodgeStrike(EntityPlayerMP p) {
        State s = STATES.get(p.getUniqueID());
        if (s != null && p.world.getTotalWorldTime() <= s.dodgeStrikeUntil) {
            s.dodgeStrikeUntil = 0L;
            return true;
        }
        return false;
    }

    public static int consumeBonusRing(EntityPlayerMP p) {
        State s = STATES.get(p.getUniqueID());
        if (s != null && p.world.getTotalWorldTime() <= s.bonusRingUntil) {
            s.bonusRingUntil = 0L;
            return 1;
        }
        return 0;
    }

    private CombatActive() {
    }

    private static State st(EntityPlayer p) {
        return STATES.computeIfAbsent(p.getUniqueID(), k -> new State());
    }

    private static void guardPose(EntityPlayerMP p, int pose, int dur, int el) {
        SkillNet.MsgPose m = new SkillNet.MsgPose(p.getEntityId(), pose, Math.min(120, dur), el);
        SkillNet.NET.sendToAllTracking((IMessage)m, p);
        SkillNet.NET.sendTo(m, p);
    }

    public static boolean isGuarding(EntityPlayer p) {
        State s = STATES.get(p.getUniqueID());
        return s != null && s.guarding;
    }

    public static void fill(EntityPlayer p, SkillNet.MsgPower m) {
        State s = STATES.get(p.getUniqueID());
        if (s == null) {
            m.combatFlags = 0;
            m.parryCd = 0;
            m.dodgeCd = 0;
            return;
        }
        long now = p.world.getTotalWorldTime();
        byte flags = 0;
        if (s.guarding) {
            flags = (byte)(flags | 1);
        }
        if (now <= s.parryUntil) {
            flags = (byte)(flags | 2);
        }
        if (now <= s.riposteUntil) {
            flags = (byte)(flags | 4);
        }
        m.combatFlags = flags;
        m.parryCd = (byte)Math.min(120L, Math.max(0L, s.parryCdUntil - now));
        m.dodgeCd = (byte)Math.min(120L, Math.max(0L, s.dodgeCdUntil - now));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        STATES.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            STATES.clear();
            PENDING.clear();
        }
    }

    @SubscribeEvent
    public static void onDeathCleanup(LivingDeathEvent e) {
        if (!e.getEntityLiving().world.isRemote) {
            PENDING.remove(e.getEntityLiving().getEntityId());
            if (e.getEntityLiving() instanceof EntityPlayer) {
                STATES.remove(e.getEntityLiving().getUniqueID());
            }
        }
    }

    public static void setParryHeld(EntityPlayerMP p, boolean down) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return;
        }
        State s = CombatActive.st(p);
        long now = p.world.getTotalWorldTime();
        if (!down) {
            if (s.guarding) {
                CombatActive.guardPose(p, 51, 0, 0);
            }
            s.guarding = false;
            Power.sync(p, true);
            return;
        }
        s.parryPressed = now;
        if (s.guarding) {
            return;
        }
        if (now < s.parryCdUntil && !p.capabilities.isCreativeMode) {
            if (Power.focus(p) >= 8.0f) {
                s.guarding = true;
                CombatActive.guardPose(p, 50, 0, 0);
                Power.sync(p, true);
            }
            return;
        }
        if (!Power.spendStamina(p, 10.0f, false)) {
            return;
        }
        s.guarding = true;
        s.shieldParry = false;
        s.parriedThisPress = false;
        s.parryUntil = now + 7L;
        s.parryCdUntil = now + 20L;
        Tutorial.did(p, Tutorial.GUARD);
        CombatActive.guardPose(p, 50, 0, 0);
        Fx.blow(p, "minecraft:item.armor.equip_iron", 0.7f, 1.55f);
        Power.sync(p, true);
    }

    @SubscribeEvent
    public static void onShieldRaise(LivingEntityUseItemEvent.Start e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerMP) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.getEntityLiving();
        if (!Stats.on(p.world) || !CombatActive.isShield(e.getItem())) {
            return;
        }
        State s = CombatActive.st(p);
        long now = p.world.getTotalWorldTime();
        if (now >= s.parryCdUntil) {
            s.shieldParry = true;
            s.parriedThisPress = false;
            s.parryUntil = now + 7L;
            s.parryCdUntil = now + 20L;
            Fx.blow(p, "minecraft:item.armor.equip_iron", 0.55f, 1.5f);
            Power.sync(p, true);
        }
    }

    private static boolean isShield(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        if (s.getItem() == Items.SHIELD) {
            return true;
        }
        ResourceLocation rl = s.getItem().getRegistryName();
        return rl != null && ("spartanshields".equals(rl.getResourceDomain()) || rl.getResourcePath().contains("shield"));
    }

    public static void runRawHit(boolean red, Runnable r) {
        boolean prev = redHit;
        redHit = red;
        try {
            CombatActive.runRawHit(r);
        }
        finally {
            redHit = prev;
        }
    }

    public static void runRawHit(Runnable r) {
        boolean prev = executingWindup;
        executingWindup = true;
        try {
            r.run();
        }
        finally {
            executingWindup = prev;
        }
    }

    public static void dodge(EntityPlayerMP p, int dir) {
        double dz;
        double dx;
        float dodgeCost;
        if (!Stats.on(p.world) || p.isDead || p.isSpectator() || p.isRiding() || p.capabilities.isFlying || p.isOnLadder() || p.isInWater()) {
            return;
        }
        State s = CombatActive.st(p);
        long now = p.world.getTotalWorldTime();
        s.dodgePressed = now;
        if (now < s.dodgeCdUntil && !p.capabilities.isCreativeMode) {
            return;
        }
        float f = dodgeCost = MeleeCombat.stance(p) == 0 ? 14.0f : 18.0f;
        if (!Power.spendStamina(p, dodgeCost, false)) {
            return;
        }
        Vec3d oldPos = new Vec3d(p.posX, p.posY, p.posZ);
        s.guarding = false;
        s.dodgeUntil = now + 7L;
        s.dodgeCdUntil = now + 32L;
        s.dodgeStrikeUntil = now + 14L;
        s.dodgedThisDash = false;
        double yaw = Math.toRadians(p.rotationYaw);
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double rx = -fz;
        double rz = fx;
        switch (dir) {
            case 1: {
                dx = -fx;
                dz = -fz;
                break;
            }
            case 2: {
                dx = -rx;
                dz = -rz;
                break;
            }
            case 3: {
                dx = rx;
                dz = rz;
                break;
            }
            default: {
                dx = fx;
                dz = fz;
            }
        }
        double spd = p.onGround ? 1.15 : 0.78;
        double vy = p.onGround ? 0.18 : Math.max(p.motionY, 0.08);
        SkillShapes.launch(p, dx * spd, vy, dz * spd);
        Fx.send(p.world, 9, 11, p.posX, p.posY + 0.6, p.posZ, p.posX + dx * 3.0, p.posY + 0.6, p.posZ + dz * 3.0, 0.8, 0.0, 6, -1);
        Fx.sound(p, ModSounds.id("dodge_whoosh"), 0.85f, 1.05f);
        // everyone sees the roll; the dodger started it on the key press and ignores the echo
        guardPose(p, POSE_DODGE + Math.max(0, Math.min(3, dir)), 9, 0);
        SpellVM.onDodge(p, oldPos);
        Tutorial.did(p, Tutorial.DODGE);
        Quests.recordAction(p, "parry_or_dodge", 1);
        Power.sync(p, true);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.player;
        State s = STATES.get(p.getUniqueID());
        if (s == null) {
            return;
        }
        if (s.guarding) {
            if (p.isDead || p.isSpectator() || Power.focus(p) < 1.0f) {
                s.guarding = false;
                Power.sync(p, true);
            } else {
                PotionEffect slow = p.getActivePotionEffect(MobEffects.SLOWNESS);
                if (slow == null || slow.getAmplifier() < 1 || slow.getDuration() < 6) {
                    p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 14, 1, true, false));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        World w = e.world;
        if (e.phase != TickEvent.Phase.END || w.isRemote || PENDING.isEmpty()) {
            return;
        }
        long now = w.getTotalWorldTime();
        ArrayList<PendingStrike> due = null;
        Iterator<PendingStrike> it = PENDING.values().iterator();
        while (it.hasNext()) {
            PendingStrike ps = it.next();
            if (ps.attacker.world != w) continue;
            if (ps.attacker.isDead || !ps.attacker.isEntityAlive()) {
                it.remove();
                continue;
            }
            int t = (int)(now - ps.start);
            if (t >= ps.end) {
                it.remove();
                continue;
            }
            if (!(ps.attacker instanceof EntityLSBoss) || ps.next < ps.hits.length) {
                CombatActive.holdStance(ps, t);
            }
            if (ps.legacy) {
                for (int i = 0; i < ps.hits.length; ++i) {
                    if (t == ps.hits[i] - 6) {
                        MobAnim.glint(ps.attacker, ps.red[i], ps.attacker instanceof EntityLSBoss);
                    }
                    if (t == ps.hits[i] - 3 && !CombatActive.hasCustomAnim(ps.attacker)) {
                        ps.attacker.swingArm(EnumHand.MAIN_HAND);
                    }
                }
            }
            if (ps.next < ps.hits.length && t >= ps.hits[ps.next]) {
                if (due == null) {
                    due = new ArrayList<PendingStrike>();
                }
                due.add(ps);
            }
        }
        if (due == null || w.getMinecraftServer() == null) {
            return;
        }
        for (PendingStrike ps : due) {
            int i = ps.next++;
            CombatActive.landBlow(w, ps, i);
        }
    }

    /** A winding-up mob slows down and turns slowly; from the glint on it is committed to its aim. */
    private static void holdStance(PendingStrike ps, int t) {
        EntityLivingBase a = ps.attacker;
        a.motionX *= 0.3;
        a.motionZ *= 0.3;
        boolean committed = ps.next >= ps.hits.length || t >= ps.hits[ps.next] - MobAnim.GLINT_LEAD;
        float turn = committed ? 0.0f : WINDUP_TURN;
        float d = MathHelper.wrapDegrees(a.rotationYaw - ps.yaw);
        ps.yaw += MathHelper.clamp(d, -turn, turn);
        a.rotationYaw = ps.yaw;
        a.renderYawOffset = ps.yaw;
        a.rotationYawHead = ps.yaw;
    }

    /** True if the target stands inside the blow's reach and the cone in front of the mob. */
    static boolean inArc(EntityLivingBase a, float yaw, Entity target, double reachSq) {
        if (a.getDistanceSq(target) > reachSq) {
            return false;
        }
        double dx = target.posX - a.posX;
        double dz = target.posZ - a.posZ;
        double d2 = dx * dx + dz * dz;
        double near = a.width * 0.5 + target.width * 0.5 + 0.35;
        if (d2 <= near * near) {
            return true;
        }
        double fx = -MathHelper.sin(yaw * 0.017453292f);
        double fz = MathHelper.cos(yaw * 0.017453292f);
        return (fx * dx + fz * dz) / Math.sqrt(d2) >= Math.cos(Math.toRadians(CONE_HALF_DEG));
    }

    private static void landBlow(World w, PendingStrike ps, int i) {
        boolean landed;
        EntityPlayerMP target;
        target = w.getMinecraftServer().getPlayerList().getPlayerByUUID(ps.targetId);
        if (target == null) {
            target = ps.targetRef;
        }
        if (ps.attacker instanceof EntityLSBoss && ((EntityLSBoss)ps.attacker).isStunned() || target == null || target.world != w || target.isDead || target.isSpectator()) {
            return;
        }
        if (!CombatActive.inArc(ps.attacker, ps.yaw, target, ps.maxRangeSq)) {
            if (ps.legacy) {
                CombatActive.playMobAnim(ps.attacker, 2, 8);
            }
            ps.missed++;
            Fx.blow(w, ps.attacker.posX, ps.attacker.posY + 1.0, ps.attacker.posZ, "minecraft:entity.snowball.throw", 0.6f, 0.9f);
            return;
        }
        if (ps.legacy) {
            CombatActive.playMobAnim(ps.attacker, 2, 9);
        }
        boolean boss = ps.attacker instanceof EntityLSBoss;
        if (boss) {
            Fx.blow(w, ps.attacker.posX, ps.attacker.posY + 1.0, ps.attacker.posZ, "minecraft:entity.player.attack.sweep", 0.85f, 0.65f);
        } else {
            HitFeel.mobBlow(ps.attacker);
        }
        float amount = ps.amount * ps.mult[i];
        PendingStrike prevCur = current;
        boolean prevRed = redHit;
        current = ps;
        redHit = ps.red[i];
        executingWindup = true;
        if (i > 0) {
            // every blow of a combo lands in full, not just its excess over the last one
            target.hurtResistantTime = 0;
        }
        try {
            landed = target.attackEntityFrom(ps.source, amount);
        }
        finally {
            executingWindup = false;
            redHit = prevRed;
            current = prevCur;
        }
        if (landed) {
            ps.landed++;
            CombatActive.applyMobMeleeExtras(ps.attacker, target, amount);
        }
    }

    /** On-hit effects of a mob's delayed melee strike on a player (the mob's own attackEntityAsMob does not run for it). */
    static void applyMobMeleeExtras(EntityLivingBase att, EntityPlayerMP target, float dmg) {
        if (att instanceof net.minecraft.entity.EntityLiving) {
            Affixes.onAttack((net.minecraft.entity.EntityLiving) att, target);
        }
        if (att instanceof EntityInfernalBrute) {
            target.setFire(4);
        } else if (att instanceof EntityVoidStalker) {
            target.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 30, 0));
        } else if (att instanceof EntityPlagueMother) {
            target.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 1));
        } else if (att instanceof EntityUAZombie) {
            EntityUAZombie z = (EntityUAZombie)att;
            BiomeZombies.onHit(z, target);
            if (z.type() == ZType.BRUTE) {
                Vec3d v = new Vec3d(target.posX - z.posX, 0.0, target.posZ - z.posZ).normalize();
                SkillShapes.launch(target, target.motionX + v.x * 1.3, 0.45, target.motionZ + v.z * 1.3);
            }
        }
    }


    private static boolean hasCustomAnim(EntityLivingBase mob) {
        return mob instanceof EntityLSBoss || mob instanceof EntityZombieWarlord || mob instanceof EntityUAZombie;
    }

    private static void playMobAnim(EntityLivingBase mob, int state, int dur) {
        if (mob instanceof EntityLSBoss) {
            EntityLSBoss b = (EntityLSBoss)mob;
            b.quietWindup = true;
            b.playAnim(state, dur);
            b.quietWindup = false;
        } else if (mob instanceof EntityZombieWarlord) {
            ((EntityZombieWarlord)mob).playAnim(state, dur);
        } else if (mob instanceof EntityUAZombie) {
            ((EntityUAZombie)mob).playAnim(state, dur);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onAttackWindup(LivingAttackEvent e) {
        if (executingWindup || !(e.getEntityLiving() instanceof EntityPlayerMP) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.getEntityLiving();
        if (!Stats.on(p.world) || p.capabilities.isCreativeMode || p.isSpectator() || e.getAmount() <= 0.0f) {
            return;
        }
        DamageSource ds = e.getSource();
        Entity src = ds.getTrueSource();
        if (!(src instanceof EntityMob) || ds.getImmediateSource() != src || ds.isProjectile() || ds.isMagicDamage() || ds.isUnblockable() || "thorns".equals(ds.getDamageType())) {
            return;
        }
        if (src instanceof EntityLSBoss && ((EntityLSBoss)src).isStunned()) {
            e.setCanceled(true);
            return;
        }
        e.setCanceled(true);
        int id = src.getEntityId();
        if (PENDING.containsKey(id)) {
            return;
        }
        EntityLivingBase mob = (EntityLivingBase)src;
        CombatActive.beginStrike(mob, p, ds, e.getAmount(), null);
    }

    /**
     * Starts a melee blow of mob at player p: the mob plays its attack clip (or the plain timed swing) and the
     * damage lands on the clip's hit marks. clip null = pick one for the mob. Returns the pending strike.
     */
    static PendingStrike beginStrike(EntityLivingBase mob, EntityPlayerMP p, DamageSource ds, float amount, MobAnim.Clip clip) {
        boolean boss = mob instanceof EntityLSBoss;
        double dist = mob.getDistance(p);
        double reach = Math.max(3.2, dist + 1.8);
        long now = p.world.getTotalWorldTime();
        if (clip == null) {
            clip = MobAnim.attackFor(mob, dist, mob.getRNG());
        }
        PendingStrike ps;
        if (clip != null && clip.hits.length > 0 && MobAnim.play(mob, clip)) {
            ps = new PendingStrike(mob, p.getUniqueID(), ds, amount, now, clip.hits, clip.mult, clip.red, clip.length, reach * reach, false);
        } else {
            int delay = boss ? 12 : 10;
            ps = new PendingStrike(mob, p.getUniqueID(), ds, amount, now, new int[]{delay}, new float[]{1.0f}, new boolean[]{false}, delay + 6, reach * reach, true);
            if (CombatActive.hasCustomAnim(mob)) {
                CombatActive.playMobAnim(mob, 1, delay);
            }
            if (delay <= 6) {
                MobAnim.glint(mob, false, boss);
            }
        }
        ps.yaw = mob.rotationYaw;
        ps.targetRef = p;
        PENDING.put(mob.getEntityId(), ps);
        return ps;
    }

    /** A parried clip mob reels back and cannot strike again until it recovers. */
    private static void staggerClip(EntityLivingBase att, long now) {
        if (att instanceof EntityLSBoss || !(att instanceof MobAnim.Animated)) {
            return;
        }
        PendingStrike ps = PENDING.get(att.getEntityId());
        if (ps == null || ps.legacy) {
            return;
        }
        MobAnim.Clip st = MobAnim.get("biped.stagger");
        if (st != null && MobAnim.play(att, st)) {
            ps.next = ps.hits.length;
            ps.end = (int)(now - ps.start) + st.length;
        }
    }

    /** World time the parry or the dodge key was last pressed, also when nothing came of it. */
    static long pressed(EntityPlayer p, boolean dodge) {
        State s = STATES.get(p.getUniqueID());
        return s == null ? -1L : dodge ? s.dodgePressed : s.parryPressed;
    }

    /** A dummy's blow: it never hurts, but is parried and dodged like a real one. Returns TrainingDummy.PARRIED or DODGED, or -1. */
    static int trainingBlow(EntityLivingBase dummy, EntityPlayerMP p, boolean red) {
        boolean was = redHit;
        redHit = red;
        try {
            p.attackEntityFrom(DamageSource.causeMobDamage(dummy), 2.0f);
        } finally {
            redHit = was;
        }
        State s = STATES.get(p.getUniqueID());
        if (s == null || s.answeredAt != p.world.getTotalWorldTime()) {
            return -1;
        }
        return s.answeredByDodge ? TrainingDummy.DODGED : TrainingDummy.PARRIED;
    }

    /** The strike a mob is winding up or recovering from, or null. */
    static PendingStrike pending(Entity mob) {
        return PENDING.get(mob.getEntityId());
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onAttackDefend(LivingAttackEvent e) {
        if (e.isCanceled() || !(e.getEntityLiving() instanceof EntityPlayerMP) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.getEntityLiving();
        if (!Stats.on(p.world) || p.isDead || e.getAmount() <= 0.0f) {
            return;
        }
        DamageSource ds = e.getSource();
        if (ds.isUnblockable() || ds == DamageSource.FALL || ds == DamageSource.DROWN || ds == DamageSource.STARVE || ds == DamageSource.IN_WALL || ds == DamageSource.OUT_OF_WORLD || ds == DamageSource.ON_FIRE) {
            return;
        }
        State s = STATES.get(p.getUniqueID());
        if (s == null) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        if (now <= s.dodgeUntil) {
            e.setCanceled(true);
            s.answeredAt = now;
            s.answeredByDodge = true;
            if (!s.dodgedThisDash) {
                s.dodgedThisDash = true;
                if (!(ds.getTrueSource() instanceof TrainingDummy.EntityDummy)) {
                    Tutorial.practised(p, true);
                }
                Power.addFocus(p, 12.0f);
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 1, true, false));
                Fx.at(p.world, 2, 11, p.posX, p.posY + 0.2, p.posZ, 1.8);
                Fx.sound(p, ModSounds.id("dodge_whoosh"), 0.9f, 1.35f);
                Fx.sound(p, ModSounds.id("parry_clang"), 0.45f, 1.5f);
                DamageNumbers.callout(p, DamageNumbers.FLAG_DODGE);
                p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 PERFECT DODGE! \u00a77(+12 Stamina)"), true);
                Power.sync(p, true);
            }
            return;
        }
        if (now <= s.parryUntil && redHit) {
            p.sendStatusMessage(new TextComponentString("\u00a7c\u2716 Unblockable! \u00a77Dodge the red attacks."), true);
        }
        if (now <= s.parryUntil && !redHit) {
            int catEl;
            e.setCanceled(true);
            s.parriedThisPress = true;
            s.answeredAt = now;
            s.answeredByDodge = false;
            // the dummy looks and feels like a real parry but gives nothing to use elsewhere: no mana, cooldowns, riposte, spells or quests
            boolean drill = ds.getTrueSource() instanceof TrainingDummy.EntityDummy;
            s.parryCdUntil = 0L;
            if (!drill) {
                Tutorial.practised(p, true);
                s.riposteUntil = now + 50L;
            }
            ItemStack cat = Catalyst.held(p);
            boolean arcane = !cat.isEmpty();
            int n = catEl = arcane ? Catalyst.attuned(cat, p) : -1;
            int wardFx = arcane ? (catEl >= 0 && catEl < Magic.ELEMENT_FX.length ? Magic.ELEMENT_FX[catEl] : 8) : 12;
            Power.addFocus(p, s.shieldParry ? 20.0f : 30.0f);
            if (!drill) {
                Power.addMana(p, arcane ? 25.0f : 15.0f);
            }
            if (arcane && !drill) {
                Magic.reduceCooldowns(p, 30);
                s.bonusRingUntil = now + 80L;
            }
            CombatActive.guardPose(p, 52, 9, wardFx);
            Entity from = ds.getTrueSource() != null ? ds.getTrueSource() : ds.getImmediateSource();
            Vec3d dir = from == null ? p.getLookVec() : new Vec3d(from.posX - p.posX, 0.0, from.posZ - p.posZ);
            dir = dir.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(dir.x, 0.0, dir.z).normalize();
            Vec3d hit = new Vec3d(p.posX, p.posY + 1.25, p.posZ).add(dir.scale(0.9));
            Fx.send(p.world, Fx.v(10, 4), wardFx, hit.x, hit.y, hit.z, dir.x, 0.15, dir.z, 1.3, 1.0, 8, -1);
            Fx.send(p.world, 0, wardFx, hit.x, hit.y, hit.z, dir.x, 0.0, dir.z, 1.5, 2.6, 5, -1);
            Fx.at(p.world, Fx.v(23, 2), wardFx, p.posX, p.posY + 1.1, p.posZ, 1.4);
            Fx.at(p.world, Fx.v(2, 2), wardFx, p.posX, p.posY + 0.8, p.posZ, arcane ? 3.0 : 2.4);
            Fx.shake(p.world, p.posX, p.posY, p.posZ, 6.0, 0.9f, 4);
            Fx.sound(p, arcane ? ModSounds.id("magic_light") : ModSounds.id("parry_perfect"), 0.95f, arcane ? 1.25f : 1.05f);
            Fx.sound(p, ModSounds.id("parry_clang"), 0.7f, 1.15f);
            Entity imm = ds.getImmediateSource();
            Entity src = ds.getTrueSource();
            boolean deflected = false;
            if (ds.isProjectile() || imm != null && imm != src) {
                deflected = CombatActive.deflectProjectile(p, imm, src, e.getAmount());
            }
            boolean comboGoesOn = current != null && current.attacker == src && current.moreAfterCurrent();
            if (comboGoesOn) {
                HitStop.pin((EntityLivingBase)src, 2);
            }
            if (!deflected && !comboGoesOn && src instanceof EntityLivingBase && src != p && SkillShapes.isTarget(src)) {
                EntityLivingBase att = (EntityLivingBase)src;
                CombatActive.staggerClip(att, now);
                SkillShapes.mark(att, "za_stg_", String.valueOf(now + 100L), true);
                att.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 2));
                att.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 40, 0));
                if (arcane && catEl >= 0) {
                    SkillStatus.applyElement(p, att, catEl, 8.0f);
                }
                double dx = att.posX - p.posX;
                double dz = att.posZ - p.posZ;
                double len = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                att.knockBack(p, 0.7f, -dx / len, -dz / len);
                att.velocityChanged = true;
                HitStop.pin(att, att instanceof EntityLSBoss ? 2 : 4);
                if (att instanceof EntityLSBoss) {
                    ((EntityLSBoss)att).addPosture(p, 1);
                    SpellDomains.onClashPush(p, 0.18f, "\u00a7e\u2726 PARRY CLASH SURGE! \u00a7a+18%");
                } else if (att instanceof EntityZombieWarlord || att.getTags().contains("ua_warlord")) {
                    att.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 4));
                    CombatActive.playMobAnim(att, 5, 35);
                } else if (att instanceof EntityUAZombie) {
                    CombatActive.playMobAnim(att, 5, 30);
                }
            }
            DamageNumbers.callout(p, DamageNumbers.FLAG_PARRY);
            if (drill) {
                Power.sync(p, true);
                return;
            }
            boolean spellCounter = SpellVM.onParry(p, src);
            Quests.recordAction(p, "parry_or_dodge", 1);
            String msg = deflected ? "\u00a7e\u2726 DEFLECTED!" : (arcane ? "\u00a7d\u2726 ARCANE PARRY! \u00a77(+25 Mana, +1 Ring)" : "\u00a7e\u2726 PERFECT PARRY! \u00a77(Riposte ready)");
            if (spellCounter) {
                msg = msg + " \u00a7b[Ward Spell!]";
            }
            p.sendStatusMessage(new TextComponentString(msg), true);
            Power.sync(p, true);
        }
    }

    private static boolean deflectProjectile(EntityPlayerMP p, Entity proj, Entity shooter, float dmg) {
        if (proj == null || proj.isDead) {
            return false;
        }
        Vec3d dir = shooter != null && shooter.isEntityAlive() ? new Vec3d(shooter.posX - p.posX, shooter.posY + (double)shooter.height * 0.5 - (p.posY + (double)p.getEyeHeight()), shooter.posZ - p.posZ).normalize() : p.getLookVec().normalize();
        double sx = p.posX + dir.x * 0.8;
        double sy = p.posY + (double)p.getEyeHeight() - 0.1 + dir.y * 0.5;
        double sz = p.posZ + dir.z * 0.8;
        if (proj instanceof EntityAcidSpit) {
            EntityAcidSpit old = (EntityAcidSpit)proj;
            EntityAcidSpit refl = old.reflected(p, Math.max(6.0f, dmg * 1.5f));
            refl.setPosition(sx, sy, sz);
            refl.shoot(dir.x, dir.y, dir.z, 1.85f, 0.0f);
            p.world.spawnEntity(refl);
            proj.setDead();
            return true;
        }
        if (proj instanceof EntityArrow) {
            EntityTippedArrow a = new EntityTippedArrow(p.world, p);
            a.setPosition(sx, sy, sz);
            a.setDamage(Math.max(4.5, ((EntityArrow)proj).getDamage() * 1.5));
            a.setIsCritical(true);
            a.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
            a.shoot(dir.x, dir.y, dir.z, 2.4f, 0.0f);
            p.world.spawnEntity(a);
            proj.setDead();
            return true;
        }
        if (proj instanceof EntityFireball) {
            EntitySmallFireball f = new EntitySmallFireball(p.world, p, dir.x * 2.0, dir.y * 2.0, dir.z * 2.0);
            f.setPosition(sx, sy, sz);
            p.world.spawnEntity(f);
            proj.setDead();
            return true;
        }
        if (proj instanceof EntityThrowable) {
            EntityAcidSpit bolt = EntityAcidSpit.frost(p.world, p, Math.max(6.0f, dmg * 1.5f));
            bolt.setPosition(sx, sy, sz);
            bolt.shoot(dir.x, dir.y, dir.z, 1.85f, 0.0f);
            p.world.spawnEntity(bolt);
            proj.setDead();
            return true;
        }
        return false;
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        Entity src;
        EntityPlayerMP p;
        State s;
        EntityLivingBase target = e.getEntityLiving();
        if (target.world.isRemote || e.getAmount() <= 0.0f || !Stats.on(target.world)) {
            return;
        }
        DamageSource ds = e.getSource();
        long now = target.world.getTotalWorldTime();
        if (target instanceof EntityPlayerMP && !ds.isUnblockable() && !redHit && ds != DamageSource.FALL && (s = STATES.get((p = (EntityPlayerMP)target).getUniqueID())) != null && s.guarding && now > s.parryUntil) {
            float cost = Math.min(28.0f, Math.max(6.0f, e.getAmount() * 2.0f));
            if (Power.spendStamina(p, cost, true)) {
                e.setAmount(e.getAmount() * 0.4f);
                CombatActive.guardPose(p, 53, 7, 0);
                Fx.at(p.world, 10, 0, p.posX, p.posY + 1.0, p.posZ, 0.8);
                Fx.sound(p, ModSounds.id("guard_block"), 0.85f, 1.0f);
                Power.sync(p, true);
            } else {
                Power.setFocus(p, 0.0f);
                s.guarding = false;
                CombatActive.guardPose(p, 54, 16, 9);
                s.parryCdUntil = now + 40L;
                p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 2));
                Fx.at(p.world, 3, 9, p.posX, p.posY + 1.0, p.posZ, 1.4);
                Fx.sound(p, ModSounds.id("posture_break"), 0.95f, 0.9f);
                p.sendStatusMessage(new TextComponentString("\u00a7cGuard Broken!"), true);
                Power.sync(p, true);
            }
        }
        if ((src = ds.getTrueSource()) instanceof EntityPlayerMP && target != src && !(target instanceof EntityPlayer)) {
            EntityPlayerMP p2 = (EntityPlayerMP)src;
            State s2 = STATES.get(p2.getUniqueID());
            if (s2 != null && s2.guarding) {
                s2.guarding = false;
                CombatActive.guardPose(p2, 51, 0, 0);
                Power.sync(p2, true);
            }
            if (s2 != null && now <= s2.riposteUntil) {
                s2.riposteUntil = 0L;
                e.setAmount(e.getAmount() * 1.6f);
                DamageNumbers.markCounter(target);
                Fx.send(p2.world, 1, 12, target.posX, target.posY + (double)target.height * 0.6, target.posZ, target.posX - p2.posX, 0.0, target.posZ - p2.posZ, 1.6, 0.0, 5, -1);
                Fx.shake(p2.world, p2.posX, p2.posY, p2.posZ, 5.0, 0.75f, 4);
                Fx.blow(p2, "minecraft:entity.player.attack.crit", 1.0f, 0.85f);
                p2.sendStatusMessage(new TextComponentString("\u00a76\u2726 RIPOSTE! \u00a7ex1.6"), true);
                Power.sync(p2, true);
            } else if (DamageMeter.current != null && e.getAmount() >= 18.0f) {
                Fx.shake(p2.world, p2.posX, p2.posY, p2.posZ, 4.0, 0.32f, 2);
            }
        }
    }

    static final class PendingStrike {
        final EntityLivingBase attacker;
        final UUID targetId;
        final DamageSource source;
        final float amount;
        final long start;
        /** Ticks from start of each blow, its damage factor and whether it is red. */
        final int[] hits;
        final float[] mult;
        final boolean[] red;
        /** Ticks from start when the mob may act again. */
        int end;
        final double maxRangeSq;
        /** No clip: the old timed swing with the zombie/boss pose states. */
        final boolean legacy;
        int next;
        float yaw;
        /** The target itself, for targets not in the player list (test players). */
        EntityPlayerMP targetRef;
        int landed;
        int missed;

        PendingStrike(EntityLivingBase attacker, UUID targetId, DamageSource source, float amount, long start, int[] hits, float[] mult, boolean[] red, int end, double maxRangeSq, boolean legacy) {
            this.attacker = attacker;
            this.targetId = targetId;
            this.source = source;
            this.amount = amount;
            this.start = start;
            this.hits = hits;
            this.mult = mult;
            this.red = red;
            this.end = end;
            this.maxRangeSq = maxRangeSq;
            this.legacy = legacy;
        }

        /** Blows still to come after the one being dealt. */
        boolean moreAfterCurrent() {
            return this.next < this.hits.length;
        }
    }

    private static final class State {
        boolean guarding;
        long parryUntil;
        long parryCdUntil;
        boolean parriedThisPress;
        boolean shieldParry;
        long dodgeUntil;
        long dodgeCdUntil;
        long dodgeStrikeUntil;
        boolean dodgedThisDash;
        long riposteUntil;
        long bonusRingUntil;
        /** The last press of either key, whatever came of it, and the last blow answered in time. */
        long parryPressed;
        long dodgePressed;
        long answeredAt = -1L;
        boolean answeredByDodge;

        private State() {
        }
    }
}

