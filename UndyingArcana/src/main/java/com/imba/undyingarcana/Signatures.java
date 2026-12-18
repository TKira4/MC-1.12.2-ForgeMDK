/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Builds;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.EntityArcanist;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.ZType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Signatures {
    private static final UUID FORTRESS_ID = UUID.fromString("9b3e1f07-4c2d-4a86-b51e-6d0f7a2c8e49");
    private static final Map<UUID, State> STATES = new HashMap<UUID, State>();
    private static final List<Object[]> DECOYS = new ArrayList<Object[]>();
    private static final String DECOY_TAG = "ua_decoy";
    private static boolean inBurst;

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent e) {
        if (e.getWorld().isRemote || !(e.getEntity() instanceof EntityArmorStand) || !e.getEntity().getTags().contains(DECOY_TAG)) {
            return;
        }
        for (Object[] d : DECOYS) {
            if (d[0] != e.getEntity()) continue;
            return;
        }
        e.setCanceled(true);
    }

    private Signatures() {
    }

    static boolean nextWandFree(EntityPlayer p) {
        if (!Stats.on(p.world)) {
            return false;
        }
        return Signatures.sig(p, 2) > 0.0f && Signatures.st((EntityPlayer)p).overcharge >= 3;
    }

    private static State st(EntityPlayer p) {
        return STATES.computeIfAbsent(p.getUniqueID(), k -> new State());
    }

    private static float sig(EntityPlayer p, int build) {
        return Builds.sig(Stats.build(p), Stats.stats(p), build);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        STATES.remove(e.player.getUniqueID());
    }

    static void onSkill(SkillCtx c) {
        float oc;
        if (SkillServer.preview) {
            return;
        }
        State s = Signatures.st(c.p);
        float wm = Signatures.sig(c.p, 4);
        if (wm > 0.0f && c.now < s.wmReadyUntil && c.now >= s.wmCdUntil) {
            c.dmgMult *= 1.0f + 0.4f * wm;
            s.wmReadyUntil = 0L;
            s.wmCdUntil = c.now + 160L;
            SkillServer.msg(c.p, "\u00a7cWeapon Master!");
        }
        if ((oc = Signatures.sig(c.p, 2)) > 0.0f && c.in.isWand() && ++s.overcharge % 4 == 0) {
            c.freeCast = true;
            c.size *= 1.0f + oc;
            SkillServer.msg(c.p, "\u00a79Overcharge!");
            Fx.at(c.w, 20, 8, c.p.posX, c.p.posY + 1.0, c.p.posZ, 1.0);
        }
    }

    public static boolean ignoresShields(Entity src) {
        return src instanceof EntityPlayer && Stats.on(src.world) && Signatures.sig((EntityPlayer)src, 21) > 0.0f;
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        Entity src;
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || !Stats.on(t.world) || e.getAmount() <= 0.0f) {
            return;
        }
        if (t instanceof EntityPlayer) {
            Signatures.defend(e, (EntityPlayer)t);
            if (e.isCanceled()) {
                return;
            }
        }
        if ((src = e.getSource().getTrueSource()) instanceof EntityPlayer && src != t && !inBurst) {
            Signatures.weaponMasterHit((EntityPlayer)src, e.getSource());
            Signatures.attack(e, (EntityPlayer)src, t);
        }
    }

    private static void weaponMasterHit(EntityPlayer p, DamageSource s) {
        if (s.getImmediateSource() != p || DamageMeter.current != null || !"player".equals(s.getDamageType()) || Signatures.sig(p, 4) <= 0.0f) {
            return;
        }
        State st = Signatures.st(p);
        long now = p.world.getTotalWorldTime();
        if (now - st.switchAt <= 100L && ++st.wmHits == 2 && now >= st.wmCdUntil) {
            st.wmReadyUntil = now + 100L;
            SkillServer.msg(p, "\u00a7cWeapon Master ready \u00a77- next skill +40%");
        }
    }

    private static void defend(LivingHurtEvent e, EntityPlayer p) {
        float survivor;
        DamageSource s = e.getSource();
        if (s.canHarmInCreative() || s.isDamageAbsolute()) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        State st = Signatures.st(p);
        int[] stats = Stats.stats(p);
        Entity attacker = s.getTrueSource();
        boolean physical = attacker != null && !Pierce.isMagic(s) && !s.isExplosion() && !s.isFireDamage();
        float rogue = Signatures.sig(p, 5);
        float dodge = Math.min(0.35f + 0.1f * rogue + Power.dodge(p), Math.min(0.25f + 0.1f * rogue, 0.0025f * (float)stats[4]) + Gear.dodge(p) + Power.dodge(p));
        if (physical && p.getRNG().nextFloat() < dodge) {
            e.setCanceled(true);
            Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.player.attack.nodamage", 1.0f, 1.4f);
            Fx.at(p.world, 9, 11, p.posX, p.posY + 1.0, p.posZ, 0.6);
            SkillServer.msg(p, "\u00a7bDodge!");
            if (rogue > 0.0f) {
                st.shadowUntil = now + 40L;
                for (EntityUAZombie z : p.world.getEntitiesWithinAABB(EntityUAZombie.class, p.getEntityBoundingBox().grow(16.0))) {
                    if (z.getAttackTarget() != p) continue;
                    z.setAttackTarget(null);
                    z.investigate(new BlockPos(p.posX + p.getRNG().nextGaussian() * 6.0, p.posY, p.posZ + p.getRNG().nextGaussian() * 6.0), 60);
                }
            }
            if (Signatures.sig(p, 26) > 0.0f) {
                p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 0, false, false));
            }
            return;
        }
        float templar = Signatures.sig(p, 28);
        if (templar > 0.0f && attacker != null && p.getRNG().nextFloat() < 0.15f * templar) {
            e.setCanceled(true);
            if (attacker instanceof EntityLivingBase) {
                attacker.attackEntityFrom(DamageSource.causeThornsDamage((Entity)p), e.getAmount());
            }
            Fx.at(p.world, 34, 12, p.posX, p.posY + 1.0, p.posZ, 1.2);
            Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:item.shield.block", 1.0f, 1.2f);
            return;
        }
        float pilgrim = Signatures.sig(p, 13);
        if (pilgrim > 0.0f && p.getRNG().nextFloat() < 0.1f * pilgrim) {
            e.setCanceled(true);
            p.heal(2.0f);
            Fx.at(p.world, 18, 12, p.posX, p.posY + 1.0, p.posZ, 0.8);
            return;
        }
        float amount = e.getAmount();
        float guardian = Signatures.sig(p, 6);
        if (guardian > 0.0f && p.isSneaking() && attacker != null) {
            Vec3d look = p.getLookVec();
            Vec3d to = new Vec3d(attacker.posX - p.posX, 0.0, attacker.posZ - p.posZ).normalize();
            if (look.x * to.x + look.z * to.z > 0.3) {
                amount *= 1.0f - 0.6f * guardian;
                Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:item.shield.block", 0.8f, 1.0f);
            }
        }
        if (p.isSneaking() && Signatures.sig(p, 10) > 0.0f) {
            st.riposteUntil = now + 20L;
        }
        if (Signatures.sig(p, 23) > 0.0f) {
            st.counterUntil = now + 10L;
        }
        if ((survivor = Signatures.sig(p, 11)) > 0.0f && amount >= p.getMaxHealth() * 0.25f && now >= st.secondWindAt) {
            st.secondWindAt = now + (long)Math.round(600.0f / survivor);
            p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 80, 1));
            p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 80, 1));
            SkillServer.msg(p, "\u00a7aSecond Wind!");
        }
        e.setAmount(amount);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent e) {
        if (e.getEntityLiving().world.isRemote || !(e.getEntityLiving() instanceof EntityPlayer) || !Stats.on(e.getEntityLiving().world) || e.getSource().canHarmInCreative()) {
            return;
        }
        EntityPlayer p = (EntityPlayer)e.getEntityLiving();
        long now = p.world.getTotalWorldTime();
        State st = Signatures.st(p);
        float warden = Signatures.sig(p, 1);
        if (warden > 0.0f && e.getAmount() >= p.getHealth() && now >= st.undyingAt) {
            st.undyingAt = now + (long)Math.round(3600.0f / warden);
            e.setAmount(Math.max(0.0f, p.getHealth() - 1.0f));
            p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 4));
            EntityPlayer pp = p;
            if (p.getServer() != null) {
                p.getServer().addScheduledTask(() -> {
                    if (!pp.isDead) {
                        pp.heal(pp.getMaxHealth() * 0.3f);
                    }
                });
            }
            Fx.at(p.world, Fx.v(6, 3), 12, p.posX, p.posY, p.posZ, 1.5);
            Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:item.totem.use", 0.8f, 1.0f);
            SkillServer.msg(p, "\u00a7aUndying!");
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void attack(LivingHurtEvent e, EntityPlayer p, EntityLivingBase t) {
        float warlock;
        EntityLivingBase tt;
        float sentinel;
        float brawler;
        float duelist;
        float knight;
        float berserk;
        float assassin;
        DamageSource s = e.getSource();
        long now = p.world.getTotalWorldTime();
        State st = Signatures.st(p);
        int[] stats = Stats.stats(p);
        Entity direct = s.getImmediateSource();
        boolean projectile = direct != null && direct != p;
        boolean magic = Pierce.isMagic(s);
        boolean unarmed = direct == p && Martial.martialHands(p) && !magic && DamageMeter.current == null;
        boolean melee = direct == p && !magic;
        float m = 1.0f;
        float chance = Builds.crit(stats[6]) + Gear.critChance(p) + Power.crit(p);
        float marksman = Signatures.sig(p, 25);
        boolean forced = false;
        if (projectile && marksman > 0.0f) {
            chance += 0.1f * marksman;
            boolean bl = forced = direct.posY >= t.posY + (double)t.getEyeHeight() - 0.35;
        }
        if (st.shadowUntil > now) {
            forced = true;
            st.shadowUntil = 0L;
        }
        if ((assassin = Signatures.sig(p, 27)) > 0.0f && t.getHealth() < t.getMaxHealth() * 0.25f) {
            forced = true;
            m *= 1.0f + 0.5f * assassin;
        }
        if (forced || p.getRNG().nextFloat() < chance) {
            float gambler = Signatures.sig(p, 7);
            float mult = 1.5f + 0.5f * gambler + Gear.critDamage(p);
            if (gambler > 0.0f && p.getRNG().nextFloat() < 0.1f * gambler) {
                mult = 3.0f;
                Signatures.goldBurst(p, t);
            }
            m *= mult;
            DamageNumbers.markCrit(t);
            Fx.sound(p.world, t.posX, t.posY, t.posZ, "minecraft:entity.player.attack.crit", 1.0f, 1.0f);
            Fx.at(p.world, 10, mult >= 3.0f ? 1 : 12, t.posX, t.posY + (double)t.height * 0.6, t.posZ, mult >= 3.0f ? 1.2 : 0.6);
            float brigand = Signatures.sig(p, 22);
            if (brigand > 0.0f) {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, Math.round(30.0f * brigand), 3));
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, Math.round(30.0f * brigand), 1));
            }
            if (magic && Signatures.sig(p, 18) > 0.0f) {
                SkillServer.reduceCooldown(p, -1, Math.round(30.0f * Signatures.sig(p, 18)));
            }
        }
        if ((berserk = Signatures.sig(p, 3)) > 0.0f) {
            m *= 1.0f + 0.5f * berserk * (1.0f - p.getHealth() / p.getMaxHealth());
        }
        if ((knight = Signatures.sig(p, 10)) > 0.0f && st.riposteUntil > now) {
            m *= 1.0f + 0.6f * knight;
            st.riposteUntil = 0L;
            DamageNumbers.markCounter(t);
            SkillServer.msg(p, "\u00a73Riposte!");
        }
        if ((duelist = Signatures.sig(p, 23)) > 0.0f && st.counterUntil > now) {
            m *= 1.0f + duelist;
            st.counterUntil = 0L;
            DamageNumbers.markCounter(t);
            SkillServer.msg(p, "\u00a7cCounter!");
        }
        if ((brawler = Signatures.sig(p, 20)) > 0.0f && unarmed) {
            st.combo = st.comboUntil > now ? Math.min(5, st.combo + 1) : 1;
            st.comboUntil = now + 40L;
            m *= 1.0f + 0.1f * (float)st.combo * brawler;
            if (p.isSprinting() && p instanceof EntityPlayerMP) {
                Vec3d l = p.getLookVec();
                SkillShapes.launch((EntityPlayerMP)p, l.x * 0.6, 0.1, l.z * 0.6);
            }
        }
        if (st.rallyUntil > now && st.rally > 0) {
            m *= 1.0f + 0.1f * (float)st.rally;
        }
        if (melee && Signatures.sig(p, 21) > 0.0f) {
            Pierce.addSunder(t, now, 2);
        }
        if ((sentinel = Signatures.sig(p, 24)) > 0.0f && projectile && t instanceof EntityLiving && (tt = ((EntityLiving)t).getAttackTarget()) instanceof EntityPlayer && tt != p) {
            m *= 1.0f + 0.3f * sentinel;
        }
        if (Signatures.sig(p, 26) > 0.0f) {
            p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 1, false, false));
        }
        float amount = e.getAmount() * m;
        e.setAmount(amount);
        float paladin = Signatures.sig(p, 8);
        if (paladin > 0.0f && magic) {
            float heal = amount * 0.1f * paladin;
            for (EntityPlayer ally : p.world.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(8.0))) {
                ally.heal(heal);
            }
            Fx.at(p.world, 18, 12, p.posX, p.posY + 1.0, p.posZ, 0.6);
        }
        if ((warlock = Signatures.sig(p, 14)) > 0.0f && unarmed) {
            inBurst = true;
            try {
                for (EntityLivingBase o : t.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(2.5))) {
                    if (o == p || !SkillShapes.isTarget(o)) continue;
                    o.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)p, (Entity)p), amount * 0.5f * warlock);
                }
            }
            finally {
                inBurst = false;
            }
            Fx.at(t.world, Fx.v(3, 2), 10, t.posX, t.posY + 1.0, t.posZ, 1.2);
        }
    }

    private static void goldBurst(EntityPlayer p, EntityLivingBase t) {
        World w = p.world;
        int n = 2 + w.rand.nextInt(4);
        Coins.add(p, n);
        Fx.at(w, Fx.v(5, 2), 12, t.posX, t.posY + 1.0, t.posZ, 0.8);
        Fx.sound(w, t.posX, t.posY, t.posZ, "minecraft:entity.experience_orb.pickup", 1.0f, 0.6f);
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        Entity src = e.getSource().getTrueSource();
        if (!(src instanceof EntityPlayer) || e.getEntityLiving().world.isRemote || !Stats.on(src.world)) {
            return;
        }
        EntityPlayer p = (EntityPlayer)src;
        float berserk = Signatures.sig(p, 3);
        if (berserk > 0.0f) {
            p.heal(p.getMaxHealth() * 0.05f * berserk);
        }
        if (Signatures.sig(p, 19) > 0.0f) {
            long now = p.world.getTotalWorldTime();
            for (EntityPlayer ally : p.world.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(16.0))) {
                State a = Signatures.st(ally);
                a.rally = a.rallyUntil > now ? Math.min(3, a.rally + 1) : 1;
                a.rallyUntil = now + 120L;
            }
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        boolean elite;
        Entity src = e.getSource().getTrueSource();
        if (!(src instanceof EntityPlayer) || e.getEntityLiving() instanceof EntityPlayer || e.getEntityLiving().world.isRemote || !Stats.on(src.world)) {
            return;
        }
        EntityPlayer p = (EntityPlayer)src;
        float chance = Math.min(0.5f, 0.005f * (float)Stats.stats(p)[6]) + 0.15f * Signatures.sig(p, 22);
        EntityLivingBase dead = e.getEntityLiving();
        boolean bl = elite = Affixes.isElite(dead) || dead instanceof EntityLSBoss && !((EntityLSBoss)dead).isLesser() || dead instanceof EntityArcanist && ((EntityArcanist)dead).adept();
        if (elite && Signatures.sig(p, 7) > 0.0f) {
            chance = 1.0f;
        }
        if (p.getRNG().nextFloat() >= chance) {
            return;
        }
        ArrayList<EntityItem> extra = new ArrayList<EntityItem>();
        for (EntityItem it : e.getDrops()) {
            extra.add(new EntityItem(it.world, it.posX, it.posY, it.posZ, it.getItem().copy()));
        }
        e.getDrops().addAll(extra);
        Fx.at(dead.world, Fx.v(23, 3), 12, dead.posX, dead.posY + 1.0, dead.posZ, 0.6);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        float rune;
        float jugg;
        boolean sneak;
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || !(p instanceof EntityPlayerMP) || !Stats.on(p.world)) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        State st = Signatures.st(p);
        if (now % 5L == 0L) {
            String fam;
            SkillCatalog.Info in = SkillCatalog.identify(p.getHeldItemMainhand());
            String string = fam = in == null ? "" : in.family;
            if (!fam.isEmpty() && !fam.equals(st.family)) {
                if (!st.family.isEmpty()) {
                    st.switchAt = now;
                    st.wmHits = 0;
                }
                st.family = fam;
            }
        }
        if ((sneak = p.isSneaking()) && !st.sneaking) {
            if (now - st.lastSneakPress <= 8L && now >= st.blinkAt && Signatures.sig(p, 16) > 0.0f) {
                Signatures.blink((EntityPlayerMP)p);
                st.blinkAt = now + (long)Math.round(160.0f / Signatures.sig(p, 16));
            }
            st.lastSneakPress = now;
        }
        st.sneaking = sneak;
        if (now % 10L != 0L) {
            return;
        }
        float bulwark = Signatures.sig(p, 12);
        double moved = Math.abs(p.posX - st.lx) + Math.abs(p.posY - st.ly) + Math.abs(p.posZ - st.lz);
        st.lx = p.posX;
        st.ly = p.posY;
        st.lz = p.posZ;
        if (moved > 0.05) {
            st.stillSince = now;
        }
        boolean fortress = bulwark > 0.0f && now - st.stillSince >= 40L;
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.ARMOR), FORTRESS_ID, "UA Fortress", fortress ? 8.0 * (double)bulwark : 0.0, 0);
        if (fortress && now % 40L == 0L) {
            p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 50, 0, false, false));
        }
        if ((jugg = Signatures.sig(p, 9)) > 0.0f) {
            p.removePotionEffect(MobEffects.SLOWNESS);
            if (p.isSprinting()) {
                for (EntityUAZombie z : p.world.getEntitiesWithinAABB(EntityUAZombie.class, p.getEntityBoundingBox().grow(1.2, 0.0, 1.2))) {
                    Vec3d v = new Vec3d(z.posX - p.posX, 0.0, z.posZ - p.posZ).normalize();
                    z.attackEntityFrom(DamageSource.causePlayerDamage((EntityPlayer)p), 2.0f * jugg);
                    z.addVelocity(v.x * 1.2, 0.4, v.z * 1.2);
                }
            }
        }
        if (now % 20L != 0L) {
            return;
        }
        if (p.isSneaking() && Signatures.sig(p, 6) > 0.0f) {
            for (EntityUAZombie z : p.world.getEntitiesWithinAABB(EntityUAZombie.class, p.getEntityBoundingBox().grow(8.0))) {
                z.setAttackTarget(p);
            }
        }
        if ((rune = Signatures.sig(p, 17)) > 0.0f && now % 200L == 0L && p.getAbsorptionAmount() < p.getMaxHealth() * 0.2f * rune) {
            p.setAbsorptionAmount(p.getMaxHealth() * 0.2f * rune);
            Fx.at(p.world, 34, 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
        }
        if (Signatures.sig(p, 18) > 0.0f && now % 40L == 0L) {
            for (EntityUAZombie z : p.world.getEntitiesWithinAABB(EntityUAZombie.class, p.getEntityBoundingBox().grow(32.0))) {
                if (!z.isElite() && z.type() != ZType.NECROMANCER) continue;
                z.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 50, 0, false, false));
            }
        }
    }

    private static void blink(EntityPlayerMP p) {
        Vec3d eye = p.getPositionEyes(1.0f);
        Vec3d feet = new Vec3d(p.posX, p.posY + 0.2, p.posZ);
        Vec3d look = p.getLookVec();
        Vec3d dir = new Vec3d(look.x, 0.0, look.z);
        dir = dir.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 0.0, 1.0) : dir.normalize();
        Vec3d endEye = eye.add(dir.scale(6.0));
        Vec3d endFeet = feet.add(dir.scale(6.0));
        RayTraceResult rEye = p.world.rayTraceBlocks(eye, endEye, false, true, false);
        RayTraceResult rFeet = p.world.rayTraceBlocks(feet, endFeet, false, true, false);
        double dist = 6.0;
        if (rEye != null) {
            dist = Math.min(dist, Math.max(0.0, rEye.hitVec.distanceTo(eye) - 0.6));
        }
        if (rFeet != null) {
            dist = Math.min(dist, Math.max(0.0, rFeet.hitVec.distanceTo(feet) - 0.6));
        }
        Vec3d dest = new Vec3d(p.posX + dir.x * dist, p.posY, p.posZ + dir.z * dist);
        EntityArmorStand decoy = new EntityArmorStand(p.world, p.posX, p.posY, p.posZ);
        decoy.setNoGravity(true);
        decoy.setCustomNameTag(p.getName());
        decoy.setAlwaysRenderNameTag(false);
        decoy.addTag(DECOY_TAG);
        DECOYS.add(new Object[]{decoy, p.world.getTotalWorldTime() + 60L});
        p.world.spawnEntity(decoy);
        for (EntityUAZombie z : p.world.getEntitiesWithinAABB(EntityUAZombie.class, p.getEntityBoundingBox().grow(16.0))) {
            if (z.getAttackTarget() != p) continue;
            z.setAttackTarget(decoy);
        }
        Fx.at(p.world, 8, 8, p.posX, p.posY + 1.0, p.posZ, 0.8);
        p.setPositionAndUpdate(dest.x, dest.y, dest.z);
        p.fallDistance = 0.0f;
        Fx.at(p.world, Fx.v(23, 3), 8, p.posX, p.posY + 1.0, p.posZ, 0.8);
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.endermen.teleport", 0.8f, 1.3f);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            DECOYS.clear();
            STATES.clear();
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || DECOYS.isEmpty()) {
            return;
        }
        Iterator<Object[]> it = DECOYS.iterator();
        while (it.hasNext()) {
            Object[] d = it.next();
            EntityArmorStand a = (EntityArmorStand)d[0];
            if (!a.isDead && a.world.getTotalWorldTime() < (Long)d[1]) continue;
            a.setDead();
            it.remove();
        }
    }

    private static final class State {
        long shadowUntil;
        long riposteUntil;
        long counterUntil;
        long undyingAt;
        long secondWindAt;
        long comboUntil;
        long rallyUntil;
        long switchAt = -1000L;
        long blinkAt;
        long lastSneakPress;
        long stillSince;
        int combo;
        int rally;
        int overcharge;
        int wmHits;
        long wmReadyUntil;
        long wmCdUntil;
        String family = "";
        boolean sneaking;
        double lx;
        double ly;
        double lz;

        private State() {
        }
    }
}

