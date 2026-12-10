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
    public static final int POSE_GUARD = 50;
    public static final int POSE_GUARD_END = 51;
    public static final int POSE_PARRY = 52;
    public static final int POSE_BLOCK = 53;
    public static final int POSE_BREAK = 54;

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
        CombatActive.guardPose(p, 50, 0, 0);
        Fx.sound(p, "minecraft:item.armor.equip_iron", 0.7f, 1.55f);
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
            Fx.sound(p, "minecraft:item.armor.equip_iron", 0.55f, 1.5f);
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
        Fx.sound(p, "minecraft:entity.enderdragon.flap", 0.35f, 1.85f);
        SpellVM.onDodge(p, oldPos);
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

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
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
            if (now < ps.fireTick) continue;
            it.remove();
            if (due == null) {
                due = new ArrayList<PendingStrike>();
            }
            due.add(ps);
        }
        if (due == null || w.getMinecraftServer() == null) {
            return;
        }
        for (PendingStrike ps : due) {
            boolean landed;
            EntityPlayerMP target;
            if (ps.attacker instanceof EntityLSBoss && ((EntityLSBoss)ps.attacker).isStunned() || (target = w.getMinecraftServer().getPlayerList().getPlayerByUUID(ps.targetId)) == null || target.world != w || target.isDead || target.isSpectator()) continue;
            if (ps.attacker.getDistanceSq(target) > ps.maxRangeSq) {
                CombatActive.playMobAnim(ps.attacker, 2, 8);
                Fx.sound(w, ps.attacker.posX, ps.attacker.posY + 1.0, ps.attacker.posZ, "minecraft:entity.player.attack.nodamage", 0.6f, 0.9f);
                continue;
            }
            CombatActive.playMobAnim(ps.attacker, 2, 9);
            executingWindup = true;
            try {
                landed = target.attackEntityFrom(ps.source, ps.amount);
            }
            finally {
                executingWindup = false;
            }
            if (!landed) continue;
            CombatActive.applyMobMeleeExtras(ps.attacker, target, ps.amount);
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
            ((EntityLSBoss)mob).playAnim(state, dur);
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
        boolean boss = mob instanceof EntityLSBoss;
        int delay = boss ? 9 : 7;
        double reach = Math.max(3.2, (double)mob.getDistance(p) + 1.8);
        PENDING.put(id, new PendingStrike(mob, p.getUniqueID(), ds, e.getAmount(), p.world.getTotalWorldTime() + (long)delay, reach * reach));
        if (CombatActive.hasCustomAnim(mob)) {
            CombatActive.playMobAnim(mob, 1, delay);
        } else {
            mob.swingArm(EnumHand.MAIN_HAND);
        }
        Fx.at(p.world, Fx.v(23, 1), boss ? 9 : 1, mob.posX, mob.posY + (double)mob.height * 0.7, mob.posZ, boss ? 1.2 : 0.75);
        Fx.sound(p.world, mob.posX, mob.posY + 1.0, mob.posZ, "minecraft:entity.player.attack.sweep", 0.85f, boss ? 0.65f : 1.15f);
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
            if (!s.dodgedThisDash) {
                s.dodgedThisDash = true;
                Power.addFocus(p, 12.0f);
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 1, true, false));
                Fx.at(p.world, 2, 11, p.posX, p.posY + 0.2, p.posZ, 1.8);
                Fx.sound(p, "minecraft:entity.enderdragon.flap", 0.5f, 2.0f);
                p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 PERFECT DODGE! \u00a77(+12 Stamina)"), true);
                Power.sync(p, true);
            }
            return;
        }
        if (now <= s.parryUntil) {
            int catEl;
            e.setCanceled(true);
            s.parriedThisPress = true;
            s.parryCdUntil = 0L;
            s.riposteUntil = now + 50L;
            ItemStack cat = Catalyst.held(p);
            boolean arcane = !cat.isEmpty();
            int n = catEl = arcane ? Catalyst.attuned(cat, p) : -1;
            int wardFx = arcane ? (catEl >= 0 && catEl < Magic.ELEMENT_FX.length ? Magic.ELEMENT_FX[catEl] : 8) : 12;
            Power.addFocus(p, s.shieldParry ? 20.0f : 30.0f);
            Power.addMana(p, arcane ? 25.0f : 15.0f);
            if (arcane) {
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
            Fx.sound(p, "minecraft:block.anvil.land", 0.35f, 1.9f);
            Fx.at(p.world, Fx.v(23, 2), wardFx, p.posX, p.posY + 1.1, p.posZ, 1.4);
            Fx.at(p.world, Fx.v(2, 2), wardFx, p.posX, p.posY + 0.8, p.posZ, arcane ? 3.0 : 2.4);
            Fx.shake(p.world, p.posX, p.posY, p.posZ, 6.0, 0.9f, 4);
            Fx.sound(p, arcane ? "minecraft:block.enchantment_table.use" : "minecraft:item.shield.block", 1.0f, arcane ? 1.45f : 1.65f);
            Fx.sound(p, "minecraft:entity.experience_orb.pickup", 0.7f, 1.5f);
            Entity imm = ds.getImmediateSource();
            Entity src = ds.getTrueSource();
            boolean deflected = false;
            if (ds.isProjectile() || imm != null && imm != src) {
                deflected = CombatActive.deflectProjectile(p, imm, src, e.getAmount());
            }
            if (!deflected && src instanceof EntityLivingBase && src != p && SkillShapes.isTarget(src)) {
                EntityLivingBase att = (EntityLivingBase)src;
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
                } else if (att instanceof EntityZombieWarlord || att.getTags().contains("ua_warlord")) {
                    att.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 4));
                    CombatActive.playMobAnim(att, 5, 35);
                } else if (att instanceof EntityUAZombie) {
                    CombatActive.playMobAnim(att, 5, 30);
                }
            }
            boolean spellCounter = SpellVM.onParry(p, src);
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
        if (target instanceof EntityPlayerMP && !ds.isUnblockable() && ds != DamageSource.FALL && (s = STATES.get((p = (EntityPlayerMP)target).getUniqueID())) != null && s.guarding && now > s.parryUntil) {
            float cost = Math.min(28.0f, Math.max(6.0f, e.getAmount() * 2.0f));
            if (Power.spendStamina(p, cost, true)) {
                e.setAmount(e.getAmount() * 0.4f);
                CombatActive.guardPose(p, 53, 7, 0);
                Fx.at(p.world, 10, 0, p.posX, p.posY + 1.0, p.posZ, 0.8);
                Fx.sound(p, "minecraft:item.shield.block", 0.9f, 0.95f);
                Power.sync(p, true);
            } else {
                Power.setFocus(p, 0.0f);
                s.guarding = false;
                CombatActive.guardPose(p, 54, 16, 9);
                s.parryCdUntil = now + 40L;
                p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 2));
                Fx.at(p.world, 3, 9, p.posX, p.posY + 1.0, p.posZ, 1.4);
                Fx.sound(p, "minecraft:entity.item.break", 1.0f, 0.7f);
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
                Fx.send(p2.world, 1, 12, target.posX, target.posY + (double)target.height * 0.6, target.posZ, target.posX - p2.posX, 0.0, target.posZ - p2.posZ, 1.6, 0.0, 5, -1);
                Fx.shake(p2.world, p2.posX, p2.posY, p2.posZ, 5.0, 0.75f, 4);
                Fx.sound(p2, "minecraft:entity.player.attack.crit", 1.0f, 0.85f);
                p2.sendStatusMessage(new TextComponentString("\u00a76\u2726 RIPOSTE! \u00a7ex1.6"), true);
                Power.sync(p2, true);
            } else if (DamageMeter.current != null && e.getAmount() >= 18.0f) {
                Fx.shake(p2.world, p2.posX, p2.posY, p2.posZ, 4.0, 0.32f, 2);
            }
        }
    }

    private static final class PendingStrike {
        final EntityLivingBase attacker;
        final UUID targetId;
        final DamageSource source;
        final float amount;
        final long fireTick;
        final double maxRangeSq;

        PendingStrike(EntityLivingBase attacker, UUID targetId, DamageSource source, float amount, long fireTick, double maxRangeSq) {
            this.attacker = attacker;
            this.targetId = targetId;
            this.source = source;
            this.amount = amount;
            this.fireTick = fireTick;
            this.maxRangeSq = maxRangeSq;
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

        private State() {
        }
    }
}

