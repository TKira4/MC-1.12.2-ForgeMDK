package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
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

/**
 * Active Core Combat (v0.3.0):
 * - Unified Stamina (merged with Focus) powering Active Parry/Guard, Double-Tap Dodge Dash, and Weapon Skills.
 * - Universal Melee Windup Glint: gives hostile melee mobs a crisp 0.35s (0.45s for bosses) flash + sweep cue before
 *   damage lands so players can react-Parry or out-space with Dodge across vanilla, Undying Arcana, and all pack mobs.
 * - Active Parry (hold Left Alt or raise a Shield): first 7 ticks (0.35s) = Perfect Parry (0 dmg, deflect projectiles,
 *   +20 Stamina, +15 Mana, Stagger + Boss Posture damage, instant Parry CD reset, 2.5s Riposte x1.6 crit). Holding past
 *   7 ticks transitions into Guard (-60% blockable damage, costs Stamina).
 * - Double-Tap WASD Dodge Dash: 18 Stamina, 7 ticks (0.35s) i-frames; dodging through an attack triggers Perfect Dodge
 *   (+12 Stamina, Speed II).
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public final class CombatActive {
    public static final int PARRY_WINDOW = 7;     // 0.35 s
    public static final int PARRY_CD = 20;        // 1.0 s on whiff (0 on success!)
    public static final float PARRY_COST = 10F;
    public static final int DODGE_IFRAMES = 7;    // 0.35 s
    public static final int DODGE_CD = 32;        // 1.6 s
    public static final float DODGE_COST = 18F;
    public static final int RIPOSTE_TICKS = 50;   // 2.5 s

    private static final class State {
        boolean guarding;
        long parryUntil;
        long parryCdUntil;
        boolean parriedThisPress;
        boolean shieldParry;
        long dodgeUntil;
        long dodgeCdUntil;
        boolean dodgedThisDash;
        long riposteUntil;
        long bonusRingUntil;
    }

    /** Consumes the +1 free Magic Ring granted by an Arcane Parry (valid 4s). */
    public static int consumeBonusRing(EntityPlayerMP p) {
        State s = STATES.get(p.getUniqueID());
        if (s != null && p.world.getTotalWorldTime() <= s.bonusRingUntil) {
            s.bonusRingUntil = 0;
            return 1;
        }
        return 0;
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

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final Map<Integer, PendingStrike> PENDING = new HashMap<>();
    private static boolean executingWindup;

    private CombatActive() {
    }

    private static State st(EntityPlayer p) {
        return STATES.computeIfAbsent(p.getUniqueID(), k -> new State());
    }

    public static boolean isGuarding(EntityPlayer p) {
        State s = STATES.get(p.getUniqueID());
        return s != null && s.guarding;
    }

    /** Fills combat flags and cooldowns into MsgPower for the HUD. */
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
            flags |= 1;
        }
        if (now <= s.parryUntil) {
            flags |= 2;
        }
        if (now <= s.riposteUntil) {
            flags |= 4;
        }
        m.combatFlags = flags;
        m.parryCd = (byte) Math.min(120, Math.max(0, s.parryCdUntil - now));
        m.dodgeCd = (byte) Math.min(120, Math.max(0, s.dodgeCdUntil - now));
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

    // ------------------------------------------------------------------ Active Parry / Guard & Shield Raise
    public static void setParryHeld(EntityPlayerMP p, boolean down) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return;
        }
        State s = st(p);
        long now = p.world.getTotalWorldTime();
        if (!down) {
            s.guarding = false;
            Power.sync(p, true);
            return;
        }
        if (s.guarding) {
            return;
        }
        if (now < s.parryCdUntil && !p.capabilities.isCreativeMode) {
            // Still on parry whiff cooldown: enter plain Guard if player has stamina
            if (Power.focus(p) >= 8F) {
                s.guarding = true;
                Power.sync(p, true);
            }
            return;
        }
        if (!Power.spendStamina(p, PARRY_COST, false)) {
            return;
        }
        s.guarding = true;
        s.shieldParry = false;
        s.parriedThisPress = false;
        s.parryUntil = now + PARRY_WINDOW;
        s.parryCdUntil = now + PARRY_CD;
        p.swingArm(EnumHand.MAIN_HAND);
        Fx.sound(p, "minecraft:item.armor.equip_iron", 0.7F, 1.55F);
        Power.sync(p, true);
    }

    @SubscribeEvent
    public static void onShieldRaise(LivingEntityUseItemEvent.Start e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerMP) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.getEntityLiving();
        if (!Stats.on(p.world) || !isShield(e.getItem())) {
            return;
        }
        State s = st(p);
        long now = p.world.getTotalWorldTime();
        if (now >= s.parryCdUntil) {
            s.shieldParry = true;
            s.parriedThisPress = false;
            s.parryUntil = now + PARRY_WINDOW;
            s.parryCdUntil = now + PARRY_CD;
            Fx.sound(p, "minecraft:item.armor.equip_iron", 0.55F, 1.5F);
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

    // ------------------------------------------------------------------ Double-Tap WASD Dodge Dash
    /** Runs telegraphed AoE damage without triggering melee windup delay (still allows Dodge & Parry). */
    public static void runRawHit(Runnable r) {
        boolean prev = executingWindup;
        executingWindup = true;
        try {
            r.run();
        } finally {
            executingWindup = prev;
        }
    }

    /** dir: 0 = forward (W), 1 = back (S), 2 = left (A), 3 = right (D). */
    public static void dodge(EntityPlayerMP p, int dir) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator() || p.isRiding() || p.capabilities.isFlying
                || p.isOnLadder() || p.isInWater()) {
            return;
        }
        State s = st(p);
        long now = p.world.getTotalWorldTime();
        if (now < s.dodgeCdUntil && !p.capabilities.isCreativeMode) {
            return;
        }
        if (!Power.spendStamina(p, DODGE_COST, false)) {
            return;
        }
        s.guarding = false;
        s.dodgeUntil = now + DODGE_IFRAMES;
        s.dodgeCdUntil = now + DODGE_CD;
        s.dodgedThisDash = false;
        double yaw = Math.toRadians(p.rotationYaw);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -fz, rz = fx;
        double dx, dz;
        switch (dir) {
            case 1: dx = -fx; dz = -fz; break; // back
            case 2: dx = -rx; dz = -rz; break; // left
            case 3: dx = rx; dz = rz; break;   // right
            default: dx = fx; dz = fz; break;  // forward
        }
        double spd = p.onGround ? 1.15 : 0.78;
        double vy = p.onGround ? 0.18 : Math.max(p.motionY, 0.08);
        SkillShapes.launch(p, dx * spd, vy, dz * spd);
        Fx.send(p.world, Fx.DASH, Fx.WIND, p.posX, p.posY + 0.6, p.posZ, p.posX + dx * 3.0, p.posY + 0.6, p.posZ + dz * 3.0, 0.8, 0, 6, -1);
        Fx.sound(p, "minecraft:entity.enderdragon.flap", 0.35F, 1.85F);
        Power.sync(p, true);
    }

    // ------------------------------------------------------------------ Guard slowness & Pending Melee Windups
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        State s = STATES.get(p.getUniqueID());
        if (s == null) {
            return;
        }
        if (s.guarding) {
            if (p.isDead || p.isSpectator() || Power.focus(p) < 1F) {
                s.guarding = false;
                Power.sync(p, true);
            } else if (p.ticksExisted % 5 == 0) {
                p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 10, 1, true, false));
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
        List<PendingStrike> due = null;
        for (Iterator<PendingStrike> it = PENDING.values().iterator(); it.hasNext(); ) {
            PendingStrike ps = it.next();
            if (ps.attacker.world != w) {
                continue;
            }
            if (ps.attacker.isDead || !ps.attacker.isEntityAlive()) {
                it.remove();
                continue;
            }
            if (now >= ps.fireTick) {
                it.remove();
                if (due == null) {
                    due = new ArrayList<>();
                }
                due.add(ps);
            }
        }
        if (due == null || w.getMinecraftServer() == null) {
            return;
        }
        for (PendingStrike ps : due) {
            if (ps.attacker instanceof EntityLSBoss && ((EntityLSBoss) ps.attacker).isStunned()) {
                continue;
            }
            EntityPlayerMP target = w.getMinecraftServer().getPlayerList().getPlayerByUUID(ps.targetId);
            if (target == null || target.world != w || target.isDead || target.isSpectator()) {
                continue;
            }
            if (ps.attacker.getDistanceSq(target) > ps.maxRangeSq) {
                // Player dodged or stepped out of melee range before the swing landed!
                playMobAnim(ps.attacker, EntityLSBoss.ANIM_CLEAVE, 8);
                Fx.sound(w, ps.attacker.posX, ps.attacker.posY + 1.0, ps.attacker.posZ, "minecraft:entity.player.attack.nodamage", 0.6F, 0.9F);
                continue;
            }
            playMobAnim(ps.attacker, EntityLSBoss.ANIM_CLEAVE, 9);
            executingWindup = true;
            boolean landed;
            try {
                landed = target.attackEntityFrom(ps.source, ps.amount);
            } finally {
                executingWindup = false;
            }
            if (landed) {
                applyMobMeleeExtras(ps.attacker, target, ps.amount);
            }
        }
    }

    /** Preserves special melee on-hit effects of bosses & UA zombies after windup delay. */
    private static void applyMobMeleeExtras(EntityLivingBase att, EntityPlayerMP target, float dmg) {
        if (att instanceof EntityInfernalBrute) {
            target.setFire(4);
        } else if (att instanceof EntityVoidStalker) {
            target.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60, 0));
        } else if (att instanceof EntityPlagueMother) {
            target.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 1));
        } else if (att instanceof EntityUAZombie) {
            EntityUAZombie z = (EntityUAZombie) att;
            if (z.has(EntityUAZombie.VAMPIRIC)) {
                z.heal(dmg * 0.4F);
                Fx.at(z.world, Fx.HEAL, Fx.BLOOD, z.posX, z.posY + z.height * 0.6, z.posZ, 0.6);
            }
            if (z.type() == ZType.BRUTE) {
                Vec3d v = new Vec3d(target.posX - z.posX, 0, target.posZ - z.posZ).normalize();
                SkillShapes.launch(target, target.motionX + v.x * 1.3, 0.45, target.motionZ + v.z * 1.3);
            }
        }
    }

    private static boolean hasCustomAnim(EntityLivingBase mob) {
        return mob instanceof EntityLSBoss || mob instanceof EntityZombieWarlord || mob instanceof EntityUAZombie;
    }

    private static void playMobAnim(EntityLivingBase mob, int state, int dur) {
        if (mob instanceof EntityLSBoss) {
            ((EntityLSBoss) mob).playAnim(state, dur);
        } else if (mob instanceof EntityZombieWarlord) {
            ((EntityZombieWarlord) mob).playAnim(state, dur);
        } else if (mob instanceof EntityUAZombie) {
            ((EntityUAZombie) mob).playAnim(state, dur);
        }
    }

    // ------------------------------------------------------------------ Incoming Attack Interception (Windup -> Dodge -> Parry)
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttackWindup(LivingAttackEvent e) {
        if (executingWindup || !(e.getEntityLiving() instanceof EntityPlayerMP) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.getEntityLiving();
        if (!Stats.on(p.world) || p.capabilities.isCreativeMode || p.isSpectator() || e.getAmount() <= 0) {
            return;
        }
        DamageSource ds = e.getSource();
        Entity src = ds.getTrueSource();
        if (!(src instanceof EntityMob) || ds.getImmediateSource() != src || ds.isProjectile() || ds.isMagicDamage()
                || ds.isUnblockable() || "thorns".equals(ds.getDamageType())) {
            return;
        }
        if (src instanceof EntityLSBoss && ((EntityLSBoss) src).isStunned()) {
            e.setCanceled(true);
            return;
        }
        // Intercept raw 0ms melee hit and convert into a 0.35s-0.45s telegraphed swing!
        e.setCanceled(true);
        int id = src.getEntityId();
        if (PENDING.containsKey(id)) {
            return;
        }
        EntityLivingBase mob = (EntityLivingBase) src;
        boolean boss = mob instanceof EntityLSBoss;
        int delay = boss ? 9 : 7;
        double reach = Math.max(3.2, mob.getDistance(p) + 1.8);
        PENDING.put(id, new PendingStrike(mob, p.getUniqueID(), ds, e.getAmount(), p.world.getTotalWorldTime() + delay, reach * reach));
        if (hasCustomAnim(mob)) {
            playMobAnim(mob, EntityLSBoss.ANIM_WINDUP, delay);
        } else {
            mob.swingArm(EnumHand.MAIN_HAND);
        }
        Fx.at(p.world, Fx.FLASH, boss ? Fx.BLOOD : Fx.FIRE, mob.posX, mob.posY + mob.height * 0.7, mob.posZ, boss ? 1.2 : 0.75);
        Fx.sound(p.world, mob.posX, mob.posY + 1.0, mob.posZ, "minecraft:entity.player.attack.sweep", 0.85F, boss ? 0.65F : 1.15F);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttackDefend(LivingAttackEvent e) {
        if (e.isCanceled() || !(e.getEntityLiving() instanceof EntityPlayerMP) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.getEntityLiving();
        if (!Stats.on(p.world) || p.isDead || e.getAmount() <= 0) {
            return;
        }
        DamageSource ds = e.getSource();
        if (ds.isUnblockable() || ds == DamageSource.FALL || ds == DamageSource.DROWN || ds == DamageSource.STARVE
                || ds == DamageSource.IN_WALL || ds == DamageSource.OUT_OF_WORLD || ds == DamageSource.ON_FIRE) {
            return;
        }
        State s = STATES.get(p.getUniqueID());
        if (s == null) {
            return;
        }
        long now = p.world.getTotalWorldTime();

        // 1) Dodge i-frames
        if (now <= s.dodgeUntil) {
            e.setCanceled(true);
            if (!s.dodgedThisDash) {
                s.dodgedThisDash = true;
                Power.addFocus(p, 12F);
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 1, true, false));
                Fx.at(p.world, Fx.RING, Fx.WIND, p.posX, p.posY + 0.2, p.posZ, 1.8);
                Fx.sound(p, "minecraft:entity.enderdragon.flap", 0.5F, 2.0F);
                p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 PERFECT DODGE! \u00a77(+12 Stamina)"), true);
                Power.sync(p, true);
            }
            return;
        }

        // 2) Perfect Parry Window
        if (now <= s.parryUntil) {
            e.setCanceled(true);
            s.parriedThisPress = true;
            s.parryCdUntil = 0; // Sekiro-style instant reset for multi-hit chains!
            s.riposteUntil = now + RIPOSTE_TICKS;
            ItemStack cat = Catalyst.held(p);
            boolean arcane = !cat.isEmpty();
            int catEl = arcane ? Catalyst.attuned(cat, p) : -1;
            int wardFx = arcane ? (catEl >= 0 && catEl < Magic.ELEMENT_FX.length ? Magic.ELEMENT_FX[catEl] : Fx.ARCANE) : Fx.HOLY;
            Power.addFocus(p, s.shieldParry ? 20F : 20F + PARRY_COST);
            Power.addMana(p, arcane ? 25F : 15F);
            if (arcane) {
                Magic.reduceCooldowns(p, 30);
                s.bonusRingUntil = now + 80; // +1 free Magic Ring on next cast (4s)
            }
            p.swingArm(EnumHand.MAIN_HAND);
            Fx.at(p.world, Fx.FLASH, wardFx, p.posX, p.posY + 1.1, p.posZ, 1.4);
            Fx.at(p.world, Fx.RING, wardFx, p.posX, p.posY + 0.8, p.posZ, arcane ? 3.0 : 2.4);
            Fx.shake(p.world, p.posX, p.posY, p.posZ, 6.0, 0.9F, 4);
            Fx.sound(p, arcane ? "minecraft:block.enchantment_table.use" : "minecraft:item.shield.block", 1.0F, arcane ? 1.45F : 1.65F);
            Fx.sound(p, "minecraft:entity.experience_orb.pickup", 0.7F, 1.5F);

            Entity imm = ds.getImmediateSource();
            Entity src = ds.getTrueSource();
            boolean deflected = false;
            if (ds.isProjectile() || (imm != null && imm != src)) {
                deflected = deflectProjectile(p, imm, src, e.getAmount());
            }
            if (!deflected && src instanceof EntityLivingBase && src != p && SkillShapes.isTarget(src)) {
                EntityLivingBase att = (EntityLivingBase) src;
                SkillShapes.mark(att, "za_stg_", String.valueOf(now + 100), true);
                att.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 2));
                att.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 40, 0));
                if (arcane && catEl >= 0) {
                    SkillStatus.applyElement(p, att, catEl, 8.0F);
                }
                double dx = att.posX - p.posX, dz = att.posZ - p.posZ;
                double len = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                att.knockBack(p, 0.7F, -dx / len, -dz / len);
                att.velocityChanged = true;
                if (att instanceof EntityLSBoss) {
                    ((EntityLSBoss) att).addPosture(p, 1);
                } else if (att instanceof EntityZombieWarlord || att.getTags().contains("ua_warlord")) {
                    att.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 4));
                    playMobAnim(att, EntityLSBoss.ANIM_STUNNED, 35);
                } else if (att instanceof EntityUAZombie) {
                    playMobAnim(att, EntityLSBoss.ANIM_STUNNED, 30);
                }
            }
            // Fire any custom 'When Hurt' Grimoire spell as a FREE Parry Counter-Attack!
            boolean spellCounter = SpellVM.onParry(p, src);
            String msg = deflected ? "\u00a7e\u2726 DEFLECTED!"
                    : arcane ? "\u00a7d\u2726 ARCANE PARRY! \u00a77(+25 Mana, +1 Ring)"
                    : "\u00a7e\u2726 PERFECT PARRY! \u00a77(Riposte ready)";
            if (spellCounter) {
                msg += " \u00a7b[Ward Spell!]";
            }
            p.sendStatusMessage(new TextComponentString(msg), true);
            Power.sync(p, true);
        }
    }

    private static boolean deflectProjectile(EntityPlayerMP p, Entity proj, Entity shooter, float dmg) {
        if (proj == null || proj.isDead) {
            return false;
        }
        Vec3d dir;
        if (shooter != null && shooter.isEntityAlive()) {
            dir = new Vec3d(shooter.posX - p.posX, (shooter.posY + shooter.height * 0.5) - (p.posY + p.getEyeHeight()), shooter.posZ - p.posZ).normalize();
        } else {
            dir = p.getLookVec().normalize();
        }
        double sx = p.posX + dir.x * 0.8;
        double sy = p.posY + p.getEyeHeight() - 0.1 + dir.y * 0.5;
        double sz = p.posZ + dir.z * 0.8;
        // Spawn a fresh reflected projectile and remove the incoming one so vanilla onHit/onImpact cannot overwrite velocity!
        if (proj instanceof EntityAcidSpit) {
            EntityAcidSpit old = (EntityAcidSpit) proj;
            EntityAcidSpit refl = old.reflected(p, Math.max(6.0F, dmg * 1.5F));
            refl.setPosition(sx, sy, sz);
            refl.shoot(dir.x, dir.y, dir.z, 1.85F, 0.0F);
            p.world.spawnEntity(refl);
            proj.setDead();
            return true;
        }
        if (proj instanceof EntityArrow) {
            net.minecraft.entity.projectile.EntityTippedArrow a = new net.minecraft.entity.projectile.EntityTippedArrow(p.world, p);
            a.setPosition(sx, sy, sz);
            a.setDamage(Math.max(4.5, ((EntityArrow) proj).getDamage() * 1.5));
            a.setIsCritical(true);
            a.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
            a.shoot(dir.x, dir.y, dir.z, 2.4F, 0.0F);
            p.world.spawnEntity(a);
            proj.setDead();
            return true;
        }
        if (proj instanceof EntityFireball) {
            net.minecraft.entity.projectile.EntitySmallFireball f = new net.minecraft.entity.projectile.EntitySmallFireball(p.world, p, dir.x * 2.0, dir.y * 2.0, dir.z * 2.0);
            f.setPosition(sx, sy, sz);
            p.world.spawnEntity(f);
            proj.setDead();
            return true;
        }
        if (proj instanceof EntityThrowable) {
            EntityAcidSpit bolt = EntityAcidSpit.frost(p.world, p, Math.max(6.0F, dmg * 1.5F));
            bolt.setPosition(sx, sy, sz);
            bolt.shoot(dir.x, dir.y, dir.z, 1.85F, 0.0F);
            p.world.spawnEntity(bolt);
            proj.setDead();
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ Guard Reduction, Riposte & Hit Feel
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target.world.isRemote || e.getAmount() <= 0 || !Stats.on(target.world)) {
            return;
        }
        DamageSource ds = e.getSource();
        long now = target.world.getTotalWorldTime();

        // 1) Active Guard reduction
        if (target instanceof EntityPlayerMP && !ds.isUnblockable() && ds != DamageSource.FALL) {
            EntityPlayerMP p = (EntityPlayerMP) target;
            State s = STATES.get(p.getUniqueID());
            if (s != null && s.guarding && now > s.parryUntil) {
                float cost = Math.min(28F, Math.max(6F, e.getAmount() * 2.0F));
                if (Power.spendStamina(p, cost, true)) {
                    e.setAmount(e.getAmount() * 0.40F);
                    Fx.at(p.world, Fx.IMPACT, Fx.STEEL, p.posX, p.posY + 1.0, p.posZ, 0.8);
                    Fx.sound(p, "minecraft:item.shield.block", 0.9F, 0.95F);
                    Power.sync(p, true);
                } else {
                    // Guard Broken!
                    Power.setFocus(p, 0);
                    s.guarding = false;
                    s.parryCdUntil = now + 40;
                    p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 2));
                    Fx.at(p.world, Fx.NOVA, Fx.BLOOD, p.posX, p.posY + 1.0, p.posZ, 1.4);
                    Fx.sound(p, "minecraft:entity.item.break", 1.0F, 0.7F);
                    p.sendStatusMessage(new TextComponentString("\u00a7cGuard Broken!"), true);
                    Power.sync(p, true);
                }
            }
        }

        // 2) Riposte (x1.6 crit on next hit after Perfect Parry) & Hit Feel
        Entity src = ds.getTrueSource();
        if (src instanceof EntityPlayerMP && target != src && !(target instanceof EntityPlayer)) {
            EntityPlayerMP p = (EntityPlayerMP) src;
            State s = STATES.get(p.getUniqueID());
            if (s != null && s.guarding) {
                s.guarding = false;
                Power.sync(p, true);
            }
            if (s != null && now <= s.riposteUntil) {
                s.riposteUntil = 0;
                e.setAmount(e.getAmount() * 1.6F);
                Fx.send(p.world, Fx.XSLASH, Fx.HOLY, target.posX, target.posY + target.height * 0.6, target.posZ,
                        target.posX - p.posX, 0, target.posZ - p.posZ, 1.6, 0, 5, -1);
                Fx.shake(p.world, p.posX, p.posY, p.posZ, 5.0, 0.75F, 4);
                Fx.sound(p, "minecraft:entity.player.attack.crit", 1.0F, 0.85F);
                p.sendStatusMessage(new TextComponentString("\u00a76\u2726 RIPOSTE! \u00a7ex1.6"), true);
                Power.sync(p, true);
            } else if (DamageMeter.current != null && e.getAmount() >= 18.0F) {
                Fx.shake(p.world, p.posX, p.posY, p.posZ, 4.0, 0.32F, 2);
            }
        }
    }
}
