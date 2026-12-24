/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.CombatActive;
import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SkillStatus;
import com.imba.undyingarcana.SpellVM;
import com.imba.undyingarcana.Stats;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class MeleeCombat {
    public static final int STANCE_AGILE = 0;
    public static final int STANCE_BREAKER = 1;
    private static final Map<UUID, State> STATES = new HashMap<UUID, State>();
    private static boolean inProc;

    private MeleeCombat() {
    }

    private static State st(EntityPlayer p) {
        return STATES.computeIfAbsent(p.getUniqueID(), k -> new State());
    }

    public static int stance(EntityPlayer p) {
        State s = STATES.get(p.getUniqueID());
        return s == null ? 0 : s.stance;
    }

    public static int combo(EntityPlayer p) {
        State s = STATES.get(p.getUniqueID());
        if (s == null || p.world.getTotalWorldTime() > s.comboUntil) {
            return 0;
        }
        return s.combo;
    }

    public static void toggleStance(EntityPlayerMP p) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return;
        }
        State s = MeleeCombat.st(p);
        s.stance = s.stance == 0 ? 1 : 0;
        boolean brk = s.stance == 1;
        Fx.at(p.world, Fx.v(2, 2), brk ? 5 : 11, p.posX, p.posY + 0.9, p.posZ, 1.5);
        Fx.blow(p, "minecraft:item.armor.equip_iron", 0.9f, brk ? 0.72f : 1.45f);
        p.sendStatusMessage(new TextComponentString(brk ? "\u00a76\u2694 BREAKER STANCE \u00a77(+Armor Pierce, +Boss Posture)" : "\u00a7b\u2726 AGILE STANCE \u00a77(-Dodge Cost, +Combo Window & Stamina)"), true);
        Power.sync(p, true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        STATES.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            STATES.clear();
        }
    }

    @SubscribeEvent
    public static void onDeathCleanup(LivingDeathEvent e) {
        if (!e.getEntityLiving().world.isRemote && e.getEntityLiving() instanceof EntityPlayer) {
            State old = STATES.remove(e.getEntityLiving().getUniqueID());
            if (old != null && old.stance != 0) {
                // the chosen stance survives death; the combo does not
                State keep = new State();
                keep.stance = old.stance;
                STATES.put(e.getEntityLiving().getUniqueID(), keep);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote) {
            return;
        }
        State s = STATES.get(e.player.getUniqueID());
        if (s == null) {
            return;
        }
        if (e.player.onGround) {
            s.airHits = 0;
        }
        if (s.combo > 0 && e.player.world.getTotalWorldTime() > s.comboUntil) {
            s.combo = 0;
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onAttackEntity(AttackEntityEvent e) {
        if (e.getEntityPlayer().world.isRemote || !(e.getEntityPlayer() instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.getEntityPlayer();
        State s = MeleeCombat.st(p);
        s.lastCharge = p.getCooledAttackStrength(0.5f);
        s.prevSwing = s.lastSwingTick;
        s.lastSwingTick = p.world.getTotalWorldTime();
        // creatures shrug off blows for half a second, longer than a dagger or a fist needs: a timed swing always lands
        if (e.getTarget() instanceof EntityLivingBase && !(e.getTarget() instanceof EntityPlayer) && Stats.on(p.world)) {
            EntityLivingBase t = (EntityLivingBase)e.getTarget();
            if (t.hurtResistantTime > t.maxHurtResistantTime / 2 && s.lastCharge >= WeaponKit.minCharge(Math.max(0, WeaponKit.archOf(p)))) {
                t.hurtResistantTime = t.maxHurtResistantTime / 2;
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.NORMAL)
    public static void onMeleeHurt(LivingHurtEvent e) {
        boolean plunge;
        boolean dodgeStrike;
        if (inProc || Martial.innerHit() || e.getAmount() <= 0.0f) {
            return;
        }
        EntityLivingBase target = e.getEntityLiving();
        if (target.world.isRemote || !Stats.on(target.world) || !SkillShapes.isTarget(target)) {
            return;
        }
        if (e.getSource().getTrueSource() instanceof EntityPlayer && Forms.form((EntityPlayer)e.getSource().getTrueSource()) >= 0) {
            return;
        }
        DamageSource ds = e.getSource();
        if (!"player".equals(ds.damageType) || !(ds.getTrueSource() instanceof EntityPlayerMP) || ds.getImmediateSource() != ds.getTrueSource()) {
            return;
        }
        if (DamageMeter.current != null) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)ds.getTrueSource();
        if (p == target || p.isSpectator()) {
            return;
        }
        State s = MeleeCombat.st(p);
        long now = p.world.getTotalWorldTime();
        ItemStack main = p.getHeldItemMainhand();
        SkillCatalog.Info info = SkillCatalog.identify(main);
        String family = MeleeCombat.familyOf(main, info);
        int arch = WeaponKit.archOf(p);
        if (arch < 0) {
            arch = WeaponKit.arch("", family);
        }
        String wtype = info == null ? "" : info.type;
        int len = WeaponKit.hits(arch, wtype, s.stance, (int)WeaponLevel.talent(p, WeaponLevel.T_COMBO));
        if (s.lastSlot != p.inventory.currentItem || now > s.comboUntil || s.combo >= len) {
            s.combo = 0;
            s.lastSlot = p.inventory.currentItem;
        }
        float dmg = e.getAmount();
        float charge = now - s.lastSwingTick <= 2L ? s.lastCharge : 1.0f;
        boolean rhythmic = charge >= WeaponKit.minCharge(arch);
        int fxEl = MeleeCombat.resolveElementFx(p, info);
        Vec3d dir = new Vec3d(target.posX - p.posX, 0.0, target.posZ - p.posZ);
        if (dir.lengthSquared() < 1.0E-4) {
            dir = new Vec3d(p.getLookVec().x, 0.0, p.getLookVec().z);
        }
        dir = dir.normalize();
        dmg = WeaponKit.passive(p, target, arch, wtype, dmg, s.lastSwingTick - s.prevSwing, s.combo, s.stance, dir);
        if (dodgeStrike = CombatActive.consumeDodgeStrike(p)) {
            dmg *= 1.3f;
            SkillShapes.launch(p, dir.x * 0.55, Math.max(p.motionY, 0.08), dir.z * 0.55);
            Power.addFocus(p, 6.0f);
            Fx.send(p.world, 9, 11, p.posX, p.posY + 0.8, p.posZ, target.posX, target.posY + 0.8, target.posZ, 1.0, 0.0, 6, -1);
            Fx.send(p.world, 0, 11, target.posX, target.posY + (double)target.height * 0.6, target.posZ, dir.x, 0.0, dir.z, 1.8, 0.0, 5, -1);
            Fx.sound(p, ModSounds.id("slash_light"), 0.9f, 1.2f);
            p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 DODGE STRIKE!"), true);
        }
        boolean bl = plunge = !p.onGround && p.fallDistance >= 1.8f;
        if (plunge) {
            float bonus = Math.min(0.6f, p.fallDistance * 0.1f);
            p.fallDistance *= 0.45f;
            float aoDmg = (dmg *= 1.0f + bonus) * 0.6f;
            Fx.at(p.world, 3, fxEl, target.posX, target.posY + 0.25, target.posZ, 3.2);
            Fx.at(p.world, 17, 5, target.posX, target.posY + 0.1, target.posZ, 2.2);
            Fx.shake(p.world, p.posX, p.posY, p.posZ, 7.0, 0.65f, 4);
            Fx.sound(p, ModSounds.id("blunt_slam"), 0.85f, 1.05f);
            MeleeCombat.runProc(() -> {
                for (EntityLivingBase other : SkillShapes.around(p.world, target.posX, target.posY, target.posZ, 3.5)) {
                    if (other == target || other == p || !SkillShapes.isTarget(other)) continue;
                    other.attackEntityFrom(DamageSource.causePlayerDamage((EntityPlayer)p), aoDmg);
                }
            });
            p.sendStatusMessage(new TextComponentString("\u00a76\u2b07 PLUNGE SMASH!"), true);
        } else if (!p.onGround && !target.onGround && s.airHits < 2) {
            ++s.airHits;
            p.motionY = Math.max(p.motionY, 0.24);
            p.velocityChanged = true;
            target.motionY = Math.max(target.motionY, 0.28);
            target.velocityChanged = true;
            Fx.at(p.world, 2, 11, target.posX, target.posY + 0.4, target.posZ, 1.2);
        }
        if (rhythmic) {
            ++s.combo;
            int window = s.stance == 0 ? 40 : 32;
            s.comboUntil = now + (long)window;
            int period = Math.max(4, (int)p.getCooldownPeriod());
            if (s.combo < len) {
                dmg *= WeaponKit.stepMult(arch, s.combo - 1, len);
                // alternate the slash direction with the swing of the clip
                double side = s.combo % 2 == 0 ? -1.0 : 1.0;
                double hy = target.posY + (double)target.height * 0.58;
                float heavy = HitFeel.heavy(arch, false);
                if (HitFeel.cuts(arch)) {
                    Fx.send(p.world, 0, fxEl, target.posX, hy, target.posZ, dir.x * side, 0.15 * side, dir.z * side, 1.2 + 1.25 * heavy, 0.0, 4, -1);
                } else {
                    Fx.send(p.world, Fx.IMPACT, fxEl, target.posX - dir.x * target.width * 0.5, hy, target.posZ - dir.z * target.width * 0.5, dir.x, 0.1, dir.z, 0.7 + heavy, heavy, 4, -1);
                }
                Fx.sound(p, HitFeel.sound(arch, wtype), 0.28f + 0.3f * heavy, HitFeel.pitch(arch, wtype) * (1.3f - 0.4f * heavy + 0.04f * s.combo));
                WeaponKit.sendPose(p, arch, s.combo - 1, period);
            } else {
                dmg *= WeaponKit.stepMult(arch, len - 1, len);
                s.combo = len;
                s.comboUntil = now + 14L;
                boolean big = arch == WeaponKit.HEAVY || arch == WeaponKit.CRUSHER || arch == WeaponKit.LANCE;
                Fx.send(p.world, 1, fxEl, target.posX, target.posY + (double)target.height * 0.6, target.posZ, dir.x, 0.0, dir.z, big ? 2.2 : 1.85, 0.0, 6, -1);
                Fx.shake(p.world, p.posX, p.posY, p.posZ, 6.0, big ? 0.85f : (arch == WeaponKit.FENCER ? 0.3f : 0.48f), big ? 4 : 3);
                Fx.sound(p, HitFeel.sound(arch, wtype), 0.95f, HitFeel.pitch(arch, wtype) * (big ? 0.9f : 1.0f));
                WeaponKit.sendPose(p, arch, WeaponKit.P_FINISH, period + period / 3);
                MeleeCombat.applyFinisher(p, target, arch, wtype, s.stance, dmg, fxEl, dir);
            }
        }
        if (arch == WeaponKit.DUAL) {
            // the off-hand blade follows every hit
            float echo = dmg * (0.25f + WeaponLevel.talent(p, WeaponLevel.T_ECHO));
            SkillServer.schedule(2, () -> {
                if (!p.isDead && target.isEntityAlive() && p.getDistanceSq(target) <= 16.0) {
                    MeleeCombat.runProc(() -> {
                        target.hurtResistantTime = 0;
                        target.attackEntityFrom(DamageSource.causePlayerDamage((EntityPlayer)p), echo);
                    });
                }
            });
        }
        HitFeel.land(p, target, arch, rhythmic && s.combo >= len, rhythmic);
        e.setAmount(dmg);
        Vec3d hitPos = new Vec3d(target.posX, target.posY + (double)target.height * 0.5, target.posZ);
        MeleeCombat.runProc(() -> SpellVM.onMeleeHit(p, target, hitPos));
        Power.sync(p, false);
    }

    private static void applyFinisher(EntityPlayerMP p, EntityLivingBase target, int arch, String type, int stance, float finisherDmg, int fxEl, Vec3d dir) {
        ItemStack off;
        long now = p.world.getTotalWorldTime();
        WeaponKit.finisher(p, target, arch, type, stance, finisherDmg, fxEl, dir);
        if (Catalyst.kind(off = p.getHeldItemOffhand()) != 0) {
            int el = Catalyst.attuned(off, p);
            int waveFx = el >= 0 && el < Magic.ELEMENT_FX.length ? Magic.ELEMENT_FX[el] : 8;
            float waveDmg = 5.0f + (float)Stats.stats(p)[1] * 0.25f;
            Vec3d start = new Vec3d(p.posX, p.posY + (double)p.getEyeHeight() - 0.3, p.posZ);
            Vec3d look = p.getLookVec().normalize();
            HashSet hitSet = new HashSet();
            Fx.blow(p, "minecraft:entity.blaze.shoot", 0.55f, 1.55f);
            SkillServer.repeat(0, 1, 5, step -> {
                if (p.isDead) {
                    return;
                }
                Vec3d pos = start.add(look.scale(1.4 + (double)step * 1.45));
                Fx.send(p.world, 14, waveFx, pos.x, pos.y, pos.z, look.x, look.y, look.z, 1.8, 0.0, 5, -1);
                MeleeCombat.runProc(() -> {
                    for (EntityLivingBase h : SkillShapes.around(p.world, pos.x, pos.y, pos.z, 1.7)) {
                        if (h == p || !SkillShapes.isTarget(h) || !hitSet.add(h.getEntityId())) continue;
                        h.hurtResistantTime = 0;
                        h.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)p, (Entity)p), waveDmg);
                        if (el >= 0) {
                            SkillStatus.applyElement(p, h, el, waveDmg);
                        }
                        Fx.at(p.world, Fx.v(10, 1), waveFx, h.posX, h.posY + (double)h.height * 0.5, h.posZ, 1.0);
                    }
                });
            });
        }
    }

    public static void execute(EntityPlayerMP p, int preferredEntityId) {
        Vec3d dir;
        Entity e;
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return;
        }
        State s = MeleeCombat.st(p);
        long now = p.world.getTotalWorldTime();
        if (now < s.execCdUntil && !p.capabilities.isCreativeMode) {
            return;
        }
        EntityLivingBase target = null;
        if (preferredEntityId > 0 && (e = p.world.getEntityByID(preferredEntityId)) instanceof EntityLivingBase && e.isEntityAlive() && SkillShapes.isTarget(e) && p.getDistanceSq(e) <= 36.0) {
            target = (EntityLivingBase)e;
        }
        if (target == null) {
            double best = 25.0;
            Vec3d look = p.getLookVec();
            for (EntityLivingBase cand : SkillShapes.around(p.world, p.posX, p.posY + 1.0, p.posZ, 5.0)) {
                double d2;
                Vec3d to;
                if (cand == p || !SkillShapes.isTarget(cand) || !MeleeCombat.canExecute(cand, s, now) || (to = new Vec3d(cand.posX - p.posX, 0.0, cand.posZ - p.posZ)).lengthSquared() < 1.0E-4 || to.normalize().dotProduct(new Vec3d(look.x, 0.0, look.z).normalize()) < 0.2 || !((d2 = p.getDistanceSq(cand)) < best)) continue;
                best = d2;
                target = cand;
            }
        }
        if (target == null || !MeleeCombat.canExecute(target, s, now)) {
            return;
        }
        boolean boss = target instanceof EntityLSBoss;
        s.execCdUntil = now + (long)(boss ? 60 : 80);
        if (boss) {
            s.bossExecCd.put(target.getEntityId(), now + 200L);
        }
        dir = (dir = new Vec3d(target.posX - p.posX, 0.0, target.posZ - p.posZ)).lengthSquared() < 1.0E-4 ? new Vec3d(p.getLookVec().x, 0.0, p.getLookVec().z).normalize() : dir.normalize();
        Fx.send(p.world, 9, 12, p.posX, p.posY + 0.9, p.posZ, target.posX + dir.x * 1.6, target.posY + 0.9, target.posZ + dir.z * 1.6, 1.4, 0.0, 8, -1);
        SkillShapes.launch(p, dir.x * 1.1, 0.16, dir.z * 1.1);
        CombatActive.motionPose(p, CombatActive.POSE_EXEC, 16);
        EntityLivingBase execTarget = target;
        int[] stats = Stats.stats(p);
        float execDmg = boss ? Math.max(22.0f, 18.0f + 0.85f * (float)(stats[3] + stats[2])) : MeleeCombat.execDamage(execTarget);
        MeleeCombat.runProc(() -> {
            execTarget.hurtResistantTime = 0;
            execTarget.attackEntityFrom(DamageSource.causePlayerDamage((EntityPlayer)p).setDamageBypassesArmor(), execDmg);
        });
        Power.addFocus(p, 25.0f);
        p.heal(p.getMaxHealth() * 0.15f);
        Fx.send(p.world, 1, 9, execTarget.posX, execTarget.posY + (double)execTarget.height * 0.6, execTarget.posZ, dir.x, 0.0, dir.z, 2.4, 0.0, 9, -1);
        Fx.at(p.world, Fx.v(23, 1), 12, execTarget.posX, execTarget.posY + (double)execTarget.height * 0.6, execTarget.posZ, 1.8);
        Fx.at(p.world, 50, 12, p.posX, p.posY + 1.0, p.posZ, 0.5);
        Fx.shake(p.world, p.posX, p.posY, p.posZ, 10.0, 1.1f, 5);
        Fx.sound(p, ModSounds.id("execute_leap"), 0.9f, 1.05f);
        Fx.sound(p, ModSounds.id("execute_impact"), 1.0f, 0.95f);
        p.sendStatusMessage(new TextComponentString("\u00a7c\u2726 EXECUTION! \u00a77(+25 Stamina, +15% HP)"), true);
        Power.sync(p, true);
    }

    /** Small mobs die outright; big ones (bosses, warlords, elites with 100+ max health) take a heavy blow instead. */
    static float execDamage(EntityLivingBase t) {
        float kill = Math.max(t.getHealth() + 10.0f, 30.0f);
        if (t.isNonBoss() && t.getMaxHealth() < 100.0f) {
            return kill;
        }
        return Math.min(kill, 30.0f + 0.08f * t.getMaxHealth());
    }

    public static boolean canExecute(EntityLivingBase t, State s, long now) {
        if (t == null || !t.isEntityAlive()) {
            return false;
        }
        if (t instanceof EntityLSBoss) {
            EntityLSBoss b = (EntityLSBoss)t;
            Long cd = s.bossExecCd.get(t.getEntityId());
            return b.isStunned() && (cd == null || now >= cd);
        }
        return t.getMaxHealth() > 0.0f && t.getHealth() <= t.getMaxHealth() * 0.22f;
    }

    private static String familyOf(ItemStack main, SkillCatalog.Info info) {
        if (info != null && info.family != null && !info.family.isEmpty()) {
            return info.family;
        }
        if (Martial.isPassiveBareHand(main)) {
            return "fist";
        }
        if (main.getItem() instanceof ItemAxe) {
            return "heavy";
        }
        return "blade";
    }

    private static int resolveElementFx(EntityPlayerMP p, SkillCatalog.Info info) {
        int el;
        ItemStack off = p.getHeldItemOffhand();
        if (Catalyst.kind(off) != 0 && (el = Catalyst.attuned(off, p)) >= 0 && el < Magic.ELEMENT_FX.length) {
            return Magic.ELEMENT_FX[el];
        }
        String elName;
        if (info != null && (elName = SkillCatalog.elementOf(info)) != null && !elName.isEmpty()) {
            return Fx.elementOf(elName);
        }
        return 0;
    }

    static String finisherSound(int arch) {
        switch (arch) {
            case WeaponKit.IAI:
                return ModSounds.id("slash_iai");
            case WeaponKit.FENCER:
            case WeaponKit.LANCE:
                return ModSounds.id("thrust_pierce");
            case WeaponKit.HEAVY:
                return ModSounds.id("slash_heavy");
            case WeaponKit.CRUSHER:
                return ModSounds.id("blunt_slam");
            case WeaponKit.CHAIN:
                return ModSounds.id("whip_crack");
            default:
                return ModSounds.id("slash_light");
        }
    }

    /** True while MeleeCombat deals its own extra hits (plunge, follow-ups): Martial must not count them as punches. */
    static boolean procActive() {
        return inProc;
    }

    static void runProc(Runnable r) {
        boolean prev = inProc;
        inProc = true;
        try {
            r.run();
        }
        finally {
            inProc = prev;
        }
    }

    private static final class State {
        int combo;
        long comboUntil;
        int lastSlot = -1;
        int stance = 0;
        float lastCharge = 1.0f;
        long lastSwingTick;
        long prevSwing;
        int airHits;
        long execCdUntil;
        final Map<Integer, Long> bossExecCd = new HashMap<Integer, Long>();

        private State() {
        }
    }
}

