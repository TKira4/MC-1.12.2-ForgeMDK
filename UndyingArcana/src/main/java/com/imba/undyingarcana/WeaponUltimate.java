package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * 14 Archetype Weapon Ultimates: unleashed by pressing Y again while standing inside your own
 * active Domain Expansion and wielding a Level 10 weapon (or Martial Mastery V).
 * Grants the caster i-frames and a 3rd-person scripted camera cutscene without disrupting other players.
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public final class WeaponUltimate {
    public static final String[] TITLE = {
        "Severing Horizon",
        "Judgement of a Thousand Cuts",
        "Phantom Waltz",
        "Twin Eclipse Tempest",
        "Sundered Sky",
        "Worldbreaker Cataclysm",
        "Sovereign Sweep",
        "Comet Joust",
        "Binding Maelstrom",
        "Shattering Star Barrage",
        "Blade Rain Sanctuary",
        "Astral Convergence",
        "Celestial Volley",
        "Deadeye Finale"
    };

    private static final int[] DUR = {40, 42, 40, 42, 40, 40, 40, 38, 40, 42, 40, 42, 40, 40};
    private static final int[] IMPACT = {18, 18, 16, 16, 18, 18, 18, 16, 18, 16, 18, 20, 18, 18};

    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private static int cappingBossId = -1;
    private static float cappingBossRoom = -1.0f;

    private static final class State {
        final long start;
        final long until;
        final long impactAt;
        final Vec3d anchor;
        final String title;

        State(long start, long until, long impactAt, Vec3d anchor, String title) {
            this.start = start;
            this.until = until;
            this.impactAt = impactAt;
            this.anchor = anchor;
            this.title = title;
        }
    }

    private WeaponUltimate() {
    }

    public static boolean isActive(EntityPlayer p) {
        if (p == null) {
            return false;
        }
        State s = ACTIVE.get(p.getUniqueID());
        return s != null && p.world != null && p.world.getTotalWorldTime() < s.until;
    }

    /** Archetype ready for Weapon Ultimate (0..13), or -1 if holding a weapon < Lv 10 / no Martial V. */
    public static int archReady(EntityPlayer p) {
        if (p == null || Forms.form(p) >= 0) {
            return -1;
        }
        ItemStack h = p.getHeldItemMainhand();
        if (WeaponLevel.levelable(h) && WeaponLevel.level(h) >= WeaponLevel.MAX) {
            return WeaponLevel.arch(h);
        }
        if (Martial.martialHands(p) && Martial.mastery(p, Martial.style(p)) >= Martial.MASTERY.length - 1) {
            return WeaponKit.FIST;
        }
        return -1;
    }

    public static boolean ready(EntityPlayer p, SpellDomains.Exp d) {
        return d != null && d.contains(p) && !d.ultUsed && !isActive(p) && archReady(p) >= 0;
    }

    public static String titleOf(EntityPlayer p) {
        int a = archReady(p);
        return a >= 0 && a < TITLE.length ? TITLE[a] : "Weapon Ultimate";
    }

    /** Server: attempts to unleash the Weapon Ultimate inside the player's own Domain. Returns true if started. */
    public static boolean tryCast(EntityPlayerMP p, SpellDomains.Exp d) {
        if (p == null || d == null || p.isDead || p.isSpectator()) {
            return false;
        }
        if (isActive(p)) {
            return false;
        }
        if (d.ultUsed) {
            p.sendStatusMessage(new TextComponentString("§7✦ Weapon Ultimate already unleashed in this Domain."), true);
            return false;
        }
        if (!d.contains(p)) {
            p.sendStatusMessage(new TextComponentString("§7✦ Step inside your Domain to unleash your Weapon Ultimate."), true);
            return false;
        }
        int arch = archReady(p);
        if (arch < 0) {
            p.sendStatusMessage(new TextComponentString("§7✦ Weapon Ultimate requires a Level 10 weapon (or Martial Mastery V)."), true);
            return false;
        }

        World w = p.world;
        long now = w.getTotalWorldTime();
        int dur = DUR[arch];
        int imp = IMPACT[arch];
        d.ultUsed = true;
        Quests.recordAction(p, "weapon_ult", 1);
        SpellDomains.extendForCutscene(d, dur);
        ACTIVE.put(p.getUniqueID(), new State(now, now + dur, now + imp, new Vec3d(p.posX, p.posY, p.posZ), TITLE[arch]));
        p.fallDistance = 0.0f;

        int fxEl = resolveFxElement(p, d, arch);
        float basePower = computePower(p, arch);

        // Stagger / slow hostile mobs inside the Domain only (never players or allies)
        int freeze = Math.max(10, Balance.get().weaponUltFreezeTicks);
        for (EntityLivingBase t : domainTargets(w, d)) {
            if (t instanceof EntityLSBoss || !t.isNonBoss()) {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, freeze, 2, false, false));
            } else {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, freeze, 6, false, false));
                t.motionX *= 0.08;
                t.motionZ *= 0.08;
                t.velocityChanged = true;
            }
        }

        // Broadcast 3rd-person animation & cutscene packet (camera activates ONLY on caster's client)
        WeaponKit.sendSkillPose(p, WeaponKit.ultPose(arch), dur, 4);
        SkillNet.MsgUltCine cine = new SkillNet.MsgUltCine(p.getEntityId(), arch, fxEl, dur, TITLE[arch]);
        for (EntityPlayer pl : w.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(d.at.x - 48, d.at.y - 48, d.at.z - 48, d.at.x + 48, d.at.y + 48, d.at.z + 48))) {
            if (pl instanceof EntityPlayerMP && ((EntityPlayerMP) pl).connection != null && pl.getDistanceSq(p) <= 48.0 * 48.0) {
                SkillNet.NET.sendTo(cine, (EntityPlayerMP) pl);
            }
        }

        Fx.sound(p, ModSounds.id("ult_activate"), 1.15f, 1.0f);
        Fx.sound(p, ModSounds.id("ult_riser"), 0.95f, 1.0f);
        if (arch == WeaponKit.CASTER) {
            Fx.sendFar(w, Fx.RUNES, fxEl, p.posX, p.posY + 0.08, p.posZ, 0.0, 0.0, 0.0, Math.min(9.0, d.radius * 0.65), 0.0, imp, -1, 64.0);
        } else {
            Fx.sendFar(w, Fx.RING, fxEl, p.posX, p.posY + 0.12, p.posZ, 0.0, 0.0, 0.0, Math.min(7.5, d.radius * 0.55), 0.0, imp, -1, 64.0);
        }
        Fx.sendFar(w, 8, fxEl, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, 3.8, 0.0, imp, p.getEntityId(), 64.0);
        Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), fxEl, p.posX, p.posY, p.posZ, 0.0, 1.0, 0.0, 26.0, 1.4, imp, -1, 64.0);
        Power.sync(p, true);

        EntityPlayer prevOwner = SkillServer.pushOwner(p);
        try {
            scheduleChoreography(p, d, arch, fxEl, basePower, dur, imp);
        } finally {
            SkillServer.popOwner(prevOwner);
        }
        return true;
    }

    private static int resolveFxElement(EntityPlayer p, SpellDomains.Exp d, int arch) {
        SkillCatalog.Info in = SkillCatalog.identify(p.getHeldItemMainhand());
        if (in != null) {
            String el = SkillCatalog.elementOf(in);
            if (el != null && !el.isEmpty() && !"steel".equals(el)) {
                return Fx.elementOf(el);
            }
        }
        if (d.el >= 0) {
            return d.fx();
        }
        return arch == WeaponKit.CASTER ? Fx.ARCANE : (arch == WeaponKit.IAI || arch == WeaponKit.BLADE ? Fx.WIND : Fx.LIGHTNING_E);
    }

    private static float computePower(EntityPlayer p, int arch) {
        ItemStack h = p.getHeldItemMainhand();
        SkillCatalog.Info in = SkillCatalog.identify(h);
        float tierDmg = in != null ? SkillCatalog.tierDamage(in.mat) : 1.35f;
        int[] st = Stats.stats(p);
        int mainStat;
        if (arch == WeaponKit.CASTER) {
            mainStat = st[1];
        } else if (arch == WeaponKit.FIST) {
            mainStat = st[2];
        } else if (arch == WeaponKit.BOW || arch == WeaponKit.GUN || arch == WeaponKit.THROWN) {
            mainStat = Math.max(st[3], st[2]);
        } else {
            mainStat = Math.max(st[3], st[2]);
        }
        float statScale = 1.0f + Math.min(2.5f, mainStat * 0.025f);
        float lvMult = WeaponLevel.levelable(h) ? WeaponLevel.damageMult(h) : 1.18f;
        return 34.0f * tierDmg * statScale * lvMult * Balance.get().weaponUltDamageMult;
    }

    private static List<EntityLivingBase> domainTargets(World w, SpellDomains.Exp d) {
        List<EntityLivingBase> out = new ArrayList<>();
        double r = d.radius + 2.0;
        AxisAlignedBB box = new AxisAlignedBB(d.at.x - r, d.at.y - r, d.at.z - r, d.at.x + r, d.at.y + r, d.at.z + r);
        for (EntityLivingBase t : w.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            if (SkillShapes.isTarget(t) && d.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }

    private static void dealUltDamage(EntityPlayerMP p, EntityLivingBase t, float amount, int fxEl, Map<Integer, Float> bossCapMap) {
        if (t == null || !t.isEntityAlive() || !SkillShapes.isTarget(t)) {
            return;
        }
        boolean isBossLike = (t instanceof EntityLSBoss) || !t.isNonBoss() || t.getTags().contains("ua_warlord") || t.getMaxHealth() >= 250.0f;
        float used = 0.0f;
        float room = -1.0f;
        if (isBossLike) {
            float cap = Math.max(36.0f, t.getMaxHealth() * Balance.get().weaponUltBossCapPct);
            used = bossCapMap.getOrDefault(t.getEntityId(), 0.0f);
            room = Math.max(0.0f, cap - used);
            if (room <= 0.5f) {
                return;
            }
        }
        float hpBefore = t.getHealth();
        String prevMeter = DamageMeter.current;
        State st = ACTIVE.get(p.getUniqueID());
        DamageMeter.current = st != null ? st.title : "Weapon Ultimate";
        if (isBossLike) {
            cappingBossId = t.getEntityId();
            cappingBossRoom = room;
        }
        try {
            t.hurtResistantTime = 0;
            t.attackEntityFrom(DamageSource.causePlayerDamage(p), amount);
        } finally {
            DamageMeter.current = prevMeter;
            cappingBossId = -1;
            cappingBossRoom = -1.0f;
        }
        if (isBossLike) {
            float dealt = Math.max(0.0f, hpBefore - Math.max(0.0f, t.getHealth()));
            bossCapMap.put(t.getEntityId(), used + dealt);
        }
        int magicEl = ElementalWorld.fromFx(fxEl);
        if (magicEl >= 0 && t.isEntityAlive()) {
            SkillStatus.applyElement(p, t, magicEl, amount);
        }
        Fx.at(p.world, Fx.v(Fx.IMPACT, 1), fxEl, t.posX, t.posY + t.height * 0.5, t.posZ, 1.8);
    }

    private static void scheduleChoreography(EntityPlayerMP p, SpellDomains.Exp d, int arch, int fxEl, float power, int dur, int imp) {
        World w = p.world;
        Map<Integer, Float> bossCap = new HashMap<>();
        Vec3d look = p.getLookVec();
        Vec3d hLook = new Vec3d(look.x, 0.0, look.z);
        hLook = hLook.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 0.0, 1.0) : hLook.normalize();
        Vec3d fwd = hLook;

        switch (arch) {
            case WeaponKit.BLADE: {
                // Severing Horizon: giant crescent wave across the entire Domain + towering sky rupture
                SkillServer.schedule(imp, () -> {
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.2f, 1.0f);
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 2), fxEl, p.posX, p.posY + 1.1, p.posZ, fwd.x, 0.0, fwd.z, d.radius * 0.98, 0.0, 18, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.RING, 2), fxEl, d.at.x, d.at.y + 0.2, d.at.z, 0.0, 0.0, 0.0, d.radius, 0.0, 20, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.NOVA, 2), fxEl, p.posX + fwd.x * 3.0, p.posY + 1.0, p.posZ + fwd.z * 3.0, 0.0, 0.0, 0.0, d.radius * 0.75, 0.0, 18, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 26.0, 1.7f, 12);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 1.15f, fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.IAI: {
                // Judgement of a Thousand Cuts: rapid dimensional slash lattice across the Domain then sheath detonation
                SkillServer.repeat(12, 2, 5, k -> {
                    Fx.sound(p, ModSounds.id("ult_slash_flurry"), 0.85f, 0.95f + k * 0.08f);
                    double da = k * 1.1;
                    Fx.sendFar(w, 4, fxEl, d.at.x - Math.cos(da) * d.radius * 0.8, d.at.y + 1.0 + (k % 3) * 1.5, d.at.z - Math.sin(da) * d.radius * 0.8,
                            d.at.x + Math.cos(da) * d.radius * 0.8, d.at.y + 3.0 - (k % 2) * 1.2, d.at.z + Math.sin(da) * d.radius * 0.8, 0.7, 0.0, 12, -1, 64.0);
                    List<EntityLivingBase> tgts = domainTargets(w, d);
                    for (int i = 0; i < Math.min(4, tgts.size()); ++i) {
                        EntityLivingBase t = tgts.get((i + k) % tgts.size());
                        double ang = (k * 1.3 + i * 0.9);
                        Fx.sendFar(w, Fx.v(Fx.SLASH, 1), fxEl, t.posX, t.posY + t.height * 0.5, t.posZ, Math.cos(ang), 0.15, Math.sin(ang), 3.0, 0.0, 8, -1, 48.0);
                        dealUltDamage(p, t, power * 0.16f, fxEl, bossCap);
                    }
                });
                SkillServer.schedule(26, () -> {
                    Fx.sound(p, ModSounds.id("slash_iai"), 1.2f, 0.85f);
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.15f, 1.1f);
                    Fx.sendFar(w, 50, fxEl, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, 0.55, 0.0, 10, -1, 48.0);
                    Fx.sendFar(w, Fx.v(Fx.NOVA, 2), fxEl, d.at.x, d.at.y + 1.2, d.at.z, 0.0, 0.0, 0.0, d.radius * 0.9, 0.0, 18, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 26.0, 1.75f, 12);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        Fx.sendFar(w, Fx.v(Fx.EXPLOSION, 1), fxEl, t.posX, t.posY + t.height * 0.5, t.posZ, 0.0, 0.0, 0.0, 2.8, 0.0, 12, -1, 48.0);
                        dealUltDamage(p, t, power * 0.7f, fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.FENCER: {
                // Phantom Waltz: zig-zag piercing blitz + final thrust
                SkillServer.repeat(10, 3, 5, k -> {
                    Fx.sound(p, ModSounds.id("thrust_pierce"), 0.95f, 1.0f + k * 0.07f);
                    List<EntityLivingBase> tgts = domainTargets(w, d);
                    for (EntityLivingBase t : tgts) {
                        Fx.sendFar(w, 4, fxEl, p.posX, p.posY + 1.1, p.posZ, t.posX, t.posY + t.height * 0.5, t.posZ, 0.4, 0.0, 6, -1, 48.0);
                        dealUltDamage(p, t, power * 0.18f, fxEl, bossCap);
                    }
                });
                SkillServer.schedule(27, () -> {
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.1f, 1.15f);
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 2), fxEl, d.at.x, d.at.y, d.at.z, 0.0, 1.0, 0.0, 14.0, 2.5, 16, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 20.0, 1.3f, 8);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 0.65f, fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.DUAL: {
                // Twin Eclipse Tempest: vortex pull + cross slash storm
                SkillServer.repeat(10, 3, 5, k -> {
                    Fx.sound(p, ModSounds.id("ult_slash_flurry"), 0.9f, 1.0f + k * 0.05f);
                    Fx.sendFar(w, Fx.v(Fx.NOVA, 1), fxEl, p.posX, p.posY + 0.8, p.posZ, 0.0, 0.0, 0.0, 5.5 + k * 0.8, 0.0, 8, -1, 48.0);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        Vec3d pull = new Vec3d(p.posX - t.posX, 0.0, p.posZ - t.posZ);
                        if (pull.lengthSquared() > 1.5 && t.isNonBoss()) {
                            Vec3d pn = pull.normalize();
                            t.motionX += pn.x * 0.45;
                            t.motionZ += pn.z * 0.45;
                            t.velocityChanged = true;
                        }
                        dealUltDamage(p, t, power * 0.18f, fxEl, bossCap);
                    }
                });
                SkillServer.schedule(27, () -> {
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.2f, 1.05f);
                    Fx.sendFar(w, Fx.v(Fx.EXPLOSION, 1), fxEl, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, d.radius * 0.7, 0.0, 16, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 24.0, 1.5f, 10);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 0.65f, fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.HEAVY: {
                // Sundered Sky: leap upward then devastating cleave
                SkillServer.schedule(6, () -> {
                    SkillShapes.launch(p, 0.0, 0.68, 0.0);
                    Fx.sound(p, ModSounds.id("execute_leap"), 1.0f, 0.85f);
                });
                SkillServer.schedule(imp, () -> {
                    SkillShapes.launch(p, fwd.x * 0.3, -1.2, fwd.z * 0.3);
                    Fx.sound(p, ModSounds.id("slash_heavy"), 1.2f, 0.75f);
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.25f, 0.85f);
                    Fx.sendFar(w, Fx.v(Fx.EXPLOSION, 3), fxEl, p.posX + fwd.x * 2.0, p.posY + 0.2, p.posZ + fwd.z * 2.0, 0.0, 0.0, 0.0, d.radius * 0.85, 0.0, 20, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.RING, 3), fxEl, p.posX, p.posY + 0.15, p.posZ, 0.0, 0.0, 0.0, d.radius, 0.0, 18, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 28.0, 1.9f, 14);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        t.motionY = 0.55;
                        t.velocityChanged = true;
                        dealUltDamage(p, t, power * 1.25f, fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.CRUSHER: {
                // Worldbreaker Cataclysm: 3 massive tectonic shockwaves
                SkillServer.repeat(16, 5, 3, k -> {
                    Fx.sound(p, k == 2 ? ModSounds.id("ult_finisher") : ModSounds.id("blunt_slam"), 1.2f, 0.85f - k * 0.08f);
                    double rad = d.radius * (0.55 + 0.22 * k);
                    Fx.sendFar(w, Fx.v(Fx.RING, 3), fxEl, p.posX, p.posY + 0.12, p.posZ, 0.0, 0.0, 0.0, rad, 0.0, 16, -1, 64.0);
                    Fx.sendFar(w, 17, 5, p.posX, p.posY + 0.1, p.posZ, 0.0, 0.0, 0.0, rad * 0.8, 0.0, 12, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 26.0, 1.3f + k * 0.3f, 8);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        if (t.isNonBoss()) {
                            t.motionY = k == 2 ? -0.8 : 0.45;
                            t.velocityChanged = true;
                        }
                        dealUltDamage(p, t, power * (k == 2 ? 0.6f : 0.35f), fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.REACH: {
                // Sovereign Sweep: cyclone sweep + giant skyward halberd/scythe pillar
                SkillServer.schedule(14, () -> {
                    Fx.sound(p, ModSounds.id("ult_slash_flurry"), 1.0f, 0.9f);
                    Fx.sendFar(w, Fx.v(Fx.NOVA, 1), fxEl, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, d.radius * 0.85, 0.0, 14, -1, 64.0);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 0.45f, fxEl, bossCap);
                    }
                });
                SkillServer.schedule(24, () -> {
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.2f, 0.95f);
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 2), fxEl, d.at.x, d.at.y, d.at.z, 0.0, 1.0, 0.0, 20.0, 3.5, 20, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 26.0, 1.6f, 10);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 0.8f, fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.LANCE: {
                // Comet Joust: high-velocity comet dash + piercing shock tunnel
                SkillServer.schedule(imp, () -> {
                    Vec3d dest = p.getPositionVector().add(fwd.scale(Math.min(10.0, d.radius * 0.75)));
                    if (w.isAirBlock(new net.minecraft.util.math.BlockPos(dest.x, dest.y + 0.5, dest.z))) {
                        p.setPositionAndUpdate(dest.x, p.posY, dest.z);
                    } else {
                        SkillShapes.launch(p, fwd.x * 1.4, 0.15, fwd.z * 1.4);
                    }
                    Fx.sound(p, ModSounds.id("thrust_pierce"), 1.2f, 0.75f);
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.2f, 1.05f);
                    Fx.sendFar(w, 4, fxEl, p.posX - fwd.x * 8.0, p.posY + 1.0, p.posZ - fwd.z * 8.0, p.posX + fwd.x * 4.0, p.posY + 1.0, p.posZ + fwd.z * 4.0, 1.2, 0.0, 16, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.EXPLOSION, 3), fxEl, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, d.radius * 0.75, 0.0, 16, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 26.0, 1.7f, 10);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 1.25f, fxEl, bossCap);
                    }
                    int lanceEl = ElementalWorld.fromFx(fxEl);
                    if (lanceEl >= 0) {
                        ElementalWorld.impactFromOwner(w, p, new Vec3d(p.posX, p.posY, p.posZ), 4.0, power * 0.4f, lanceEl, false);
                    }
                });
                break;
            }
            case WeaponKit.CHAIN: {
                // Binding Maelstrom: chains lash & drag all domain enemies inward, then detonate
                SkillServer.schedule(14, () -> {
                    Fx.sound(p, ModSounds.id("whip_crack"), 1.15f, 0.85f);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        Fx.sendFar(w, 4, fxEl, p.posX, p.posY + 1.1, p.posZ, t.posX, t.posY + 0.8, t.posZ, 0.35, 0.0, 10, -1, 48.0);
                        if (t.isNonBoss()) {
                            Vec3d pull = new Vec3d(d.at.x - t.posX, 0.0, d.at.z - t.posZ);
                            if (pull.lengthSquared() > 1.0) {
                                Vec3d pn = pull.normalize().scale(Math.min(1.6, pull.lengthVector() * 0.3));
                                t.motionX = pn.x;
                                t.motionY = 0.25;
                                t.motionZ = pn.z;
                                t.velocityChanged = true;
                            }
                        }
                        dealUltDamage(p, t, power * 0.35f, fxEl, bossCap);
                    }
                });
                SkillServer.schedule(26, () -> {
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.2f, 1.0f);
                    Fx.sendFar(w, Fx.v(Fx.EXPLOSION, 0), fxEl, d.at.x, d.at.y + 1.0, d.at.z, 0.0, 0.0, 0.0, d.radius * 0.75, 0.0, 16, -1, 64.0);
                    Fx.shake(w, d.at.x, d.at.y, d.at.z, 24.0, 1.6f, 10);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 0.85f, fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.FIST: {
                // Shattering Star Barrage: rapid astral palm/fist barrage + final nebula punch
                SkillServer.repeat(12, 2, 6, k -> {
                    Fx.sound(p, ModSounds.id("blunt_slam"), 0.85f, 1.2f + k * 0.07f);
                    Fx.sendFar(w, Fx.v(Fx.IMPACT, 0), fxEl, p.posX + fwd.x * 2.5, p.posY + 1.1, p.posZ + fwd.z * 2.5, fwd.x, 0.0, fwd.z, 2.6, 0.0, 6, -1, 48.0);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 0.14f, fxEl, bossCap);
                    }
                });
                SkillServer.schedule(26, () -> {
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.25f, 0.9f);
                    Fx.sendFar(w, Fx.v(Fx.EXPLOSION, 3), fxEl, p.posX + fwd.x * 2.0, p.posY + 1.0, p.posZ + fwd.z * 2.0, 0.0, 0.0, 0.0, d.radius * 0.85, 0.0, 18, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 26.0, 1.8f, 12);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        Vec3d away = new Vec3d(t.posX - p.posX, 0.0, t.posZ - p.posZ);
                        if (away.lengthSquared() > 0.1 && t.isNonBoss()) {
                            Vec3d an = away.normalize();
                            t.motionX = an.x * 1.4;
                            t.motionY = 0.45;
                            t.motionZ = an.z * 1.4;
                            t.velocityChanged = true;
                        }
                        dealUltDamage(p, t, power * 0.65f, fxEl, bossCap);
                    }
                });
                break;
            }
            case WeaponKit.THROWN: {
                // Blade Rain Sanctuary: floating blades converge from the Domain perimeter
                SkillServer.repeat(14, 3, 4, k -> {
                    Fx.sound(p, ModSounds.id("ult_slash_flurry"), 0.95f, 1.05f + k * 0.08f);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        double a = k * 1.6 + t.getEntityId();
                        Fx.sendFar(w, 4, fxEl, d.at.x + Math.cos(a) * d.radius * 0.8, d.at.y + 5.0, d.at.z + Math.sin(a) * d.radius * 0.8, t.posX, t.posY + t.height * 0.5, t.posZ, 0.45, 0.0, 6, -1, 48.0);
                        dealUltDamage(p, t, power * 0.28f, fxEl, bossCap);
                    }
                });
                SkillServer.schedule(28, () -> {
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.15f, 1.1f);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 22.0, 1.4f, 8);
                });
                break;
            }
            case WeaponKit.CASTER: {
                // Astral Convergence: towering magic circle + elemental starfall pillar
                SkillServer.schedule(14, () -> {
                    Fx.sound(p, ModSounds.id("magic_reaction"), 1.1f, 0.9f);
                    Fx.sendFar(w, 12, fxEl, d.at.x, d.at.y + 9.0, d.at.z, 0.0, 0.0, 0.0, d.radius * 0.85, 0.0, 20, -1, 64.0);
                });
                SkillServer.schedule(imp, () -> {
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.25f, 0.95f);
                    Fx.sendFar(w, Fx.ULTIMATE, fxEl, d.at.x, d.at.y + 0.1, d.at.z, 0.0, 1.0, 0.0, d.radius * 0.75, 0.0, 80, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 2), fxEl, d.at.x, d.at.y, d.at.z, 0.0, 1.0, 0.0, 32.0, 4.0, 24, -1, 64.0);
                    Fx.shake(w, d.at.x, d.at.y, d.at.z, 30.0, 1.8f, 14);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 1.25f, fxEl, bossCap);
                    }
                    // Sustain elemental damage & burn/chill/shock aftermath for the full 80t (4s) explosion dome
                    ElementalWorld.sustainWeaponExplosion(p, d.at, d.radius * 0.8, power * 0.55f, fxEl, 12, 68, 12);
                });
                break;
            }
            case WeaponKit.BOW: {
                // Celestial Volley: arrow fired skyward rains piercing light bolts across the Domain
                SkillServer.schedule(12, () -> {
                    Fx.sound(p, ModSounds.id("bow_release"), 1.2f, 0.75f);
                    Fx.sendFar(w, 4, fxEl, p.posX, p.posY + 1.5, p.posZ, p.posX, p.posY + 16.0, p.posZ, 0.5, 0.0, 10, -1, 64.0);
                });
                SkillServer.repeat(18, 3, 5, k -> {
                    Fx.sound(p, ModSounds.id("ult_slash_flurry"), 0.95f, 1.15f);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        Fx.sendFar(w, 4, fxEl, t.posX + (w.rand.nextDouble() - 0.5) * 2.0, t.posY + 14.0, t.posZ + (w.rand.nextDouble() - 0.5) * 2.0, t.posX, t.posY + 0.4, t.posZ, 0.4, 0.0, 6, -1, 48.0);
                        dealUltDamage(p, t, power * 0.24f, fxEl, bossCap);
                    }
                    if (k == 4) {
                        Fx.sound(p, ModSounds.id("ult_finisher"), 1.15f, 1.1f);
                        Fx.shake(w, p.posX, p.posY, p.posZ, 24.0, 1.4f, 8);
                    }
                });
                break;
            }
            case WeaponKit.GUN:
            default: {
                // Deadeye Finale: ricocheting lock-on shots then massive railgun blast
                SkillServer.repeat(12, 3, 4, k -> {
                    Fx.sound(p, ModSounds.id("gun_pistol"), 1.0f, 0.95f + k * 0.1f);
                    List<EntityLivingBase> tgts = domainTargets(w, d);
                    for (EntityLivingBase t : tgts) {
                        Fx.sendFar(w, 4, fxEl, p.posX, p.posY + 1.3, p.posZ, t.posX, t.posY + t.height * 0.5, t.posZ, 0.25, 0.0, 5, -1, 48.0);
                        dealUltDamage(p, t, power * 0.18f, fxEl, bossCap);
                    }
                });
                SkillServer.schedule(25, () -> {
                    Fx.sound(p, ModSounds.id("gun_heavy"), 1.25f, 0.8f);
                    Fx.sound(p, ModSounds.id("ult_finisher"), 1.2f, 1.0f);
                    Fx.sendFar(w, 4, fxEl, p.posX, p.posY + 1.3, p.posZ, p.posX + fwd.x * d.radius, p.posY + 1.3, p.posZ + fwd.z * d.radius, 1.2, 0.0, 16, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.EXPLOSION, 2), fxEl, d.at.x, d.at.y + 1.0, d.at.z, 0.0, 0.0, 0.0, d.radius * 0.85, 0.0, 18, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.RING, 2), fxEl, d.at.x, d.at.y + 0.15, d.at.z, 0.0, 0.0, 0.0, d.radius, 0.0, 16, -1, 64.0);
                    Fx.shake(w, p.posX, p.posY, p.posZ, 28.0, 1.85f, 12);
                    for (EntityLivingBase t : domainTargets(w, d)) {
                        dealUltDamage(p, t, power * 0.6f, fxEl, bossCap);
                    }
                });
                break;
            }
        }

        // End of cutscene cleanup
        SkillServer.schedule(dur, () -> {
            ACTIVE.remove(p.getUniqueID());
            if (!p.isDead) {
                Power.sync(p, true);
            }
            if (Balance.get().weaponUltConsumeDomain) {
                SpellDomains.collapseAfterUltimate(w, d);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent e) {
        if (!e.getEntityLiving().world.isRemote && e.getEntityLiving() instanceof EntityPlayer) {
            if (isActive((EntityPlayer) e.getEntityLiving())) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurtCap(LivingHurtEvent e) {
        if (!e.getEntityLiving().world.isRemote && cappingBossId >= 0 && e.getEntityLiving().getEntityId() == cappingBossId && cappingBossRoom >= 0.0f) {
            if (e.getAmount() > cappingBossRoom) {
                e.setAmount(cappingBossRoom);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        State s = ACTIVE.get(p.getUniqueID());
        if (s == null) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        if (now >= s.until || p.isDead) {
            ACTIVE.remove(p.getUniqueID());
            return;
        }
        p.fallDistance = 0.0f;
        // Gently hold the caster steady during the initial wind-up before impact
        if (now < s.impactAt - 4L) {
            p.motionX *= 0.2;
            p.motionZ *= 0.2;
            p.velocityChanged = true;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        ACTIVE.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (!e.getEntityLiving().world.isRemote && e.getEntityLiving() instanceof EntityPlayer) {
            ACTIVE.remove(e.getEntityLiving().getUniqueID());
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            ACTIVE.clear();
        }
    }
}
