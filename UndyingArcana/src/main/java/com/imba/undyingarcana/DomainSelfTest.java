package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Self test for 0.12.0 Domain Expansion: unlock paths, pooling, the five laws, boss domains and clashes. */
final class DomainSelfTest {
    static final int FIRE = 0;
    static BlockPos P;
    static final List<Entity> spawned = new ArrayList<>();
    static ClanSelfTest.TP victim, mage, warrior, monk, orbiter, pain, hero, hero2, coA, coB;
    static float expMage, expWarrior;
    static EntityUAZombie zS, zE, zG, zC1, zC2, zC3, zP1, zP2, zOut, zW;
    static float hS, hC3, hP1, hP2, hG, painLoss;
    static double gY0;
    static EntityAcidSpit spit;
    static EntitySkillBolt dbg;
    static EntityLSBoss boss, boss2;
    static long cdKey0;
    static float heroStr, boss1Str;
    static ClanSelfTest.TP guest, diver, admin;
    static EntityUAZombie zFar;
    static int radius0;

    private DomainSelfTest() {
    }

    static ClanSelfTest.TP tp(ClanSelfTest.Run r, String name, BlockPos at, ItemStack held, int level, int main, int second) {
        ClanSelfTest.TP p = WeaponSelfTest.fighter(r, name, at, held);
        p.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90.0f, 0.0f);
        WeaponDps.stats(p, level, main, second);
        Power.setMana(p, Power.maxMana(p));
        Power.setFocus(p, Power.maxFocus(p));
        SpellDomains.EXTRA.add(p);
        return p;
    }

    static ClanSelfTest.TP mageAt(ClanSelfTest.Run r, String name, BlockPos at, int law) {
        ClanSelfTest.TP p = SpellSelfTest.mage(r, name, at, false, ItemStack.EMPTY);
        p.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90.0f, 0.0f);
        WeaponDps.stats(p, 60, WeaponDps.MAG, WeaponDps.WPN);
        SpellSelfTest.learn(p, FIRE);
        SpellSelfTest.setLevel(p, FIRE, 10);
        Power.setMana(p, Power.maxMana(p));
        Power.setFocus(p, Power.maxFocus(p));
        Stats.data(p).setInteger("ua_dom_law", law);
        SpellDomains.EXTRA.add(p);
        return p;
    }

    static ItemStack sword(int xp) {
        ItemStack s = WeaponSelfTest.arm("longsword", "iron");
        WeaponLevel.tag(s).setInteger("ua_wxp", xp);
        return s;
    }

    static EntityUAZombie z(ClanSelfTest.Run r, ClanSelfTest.TP p, double dx, double dz) {
        EntityUAZombie e = SpellSelfTest.zombie(r, p, dx, dz);
        spawned.add(e);
        return e;
    }

    static float pool(EntityPlayer p) {
        return Power.mana(p) + 4.0f * Power.focus(p);
    }

    static float hurtEvent(EntityLivingBase t, DamageSource s, float amount) {
        LivingHurtEvent e = new LivingHurtEvent(t, s, amount);
        SpellDomains.onHurt(e);
        return e.getAmount();
    }

    static void run(ClanSelfTest.Run r) {
        spawned.clear();
        SpellDomains.EXTRA.clear();
        SpellDomains.LIVE.clear();
        r.check(new Balance.Config().domainRadius == 30 && Balance.get().domainRadius == 30 && DomainCatalog.radiusForTier(1) == 30 && DomainCatalog.radiusForTier(3) == 35, "domains are 30 blocks in radius, 35 at Tier III");
        // smaller here, so that seven of them fit side by side
        radius0 = Balance.get().domainRadius;
        Balance.get().domainRadius = 12;
        P = r.w.getTopSolidOrLiquidBlock(r.s.add(110, 0, -90));
        for (int dx = -16; dx <= 122; ++dx) {
            for (int dz = -16; dz <= 46; ++dz) {
                r.w.setBlockState(P.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy <= 8; ++dy) {
                    r.w.setBlockState(P.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        for (Entity e : r.w.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(P.add(-20, -3, -20), P.add(126, 10, 50)))) {
            if (!(e instanceof EntityPlayer)) {
                e.setDead();
            }
        }
        // ---- unlock paths
        ClanSelfTest.TP none = tp(r, "DomNone", P.add(0, 0, -12), ItemStack.EMPTY, 60, WeaponDps.STR, WeaponDps.AGI);
        r.check(SpellDomains.source(none) == -1 && !SpellDomains.unlocked(none), "no maxed mastery: Domain Expansion is locked");
        SpellDomains.lastRefusal = "";
        SkillNet.dispatchAct(none, 34, 0, "");
        r.check(SpellDomains.lastRefusal.startsWith("Master"), "a locked player is told how to unlock it (" + SpellDomains.lastRefusal + ")");
        ClanSelfTest.TP nine = tp(r, "DomNine", P.add(4, 0, -12), sword(WeaponLevel.XP[8]), 60, WeaponDps.WPN, WeaponDps.STR);
        r.check(WeaponLevel.level(nine.getHeldItemMainhand()) == 9 && SpellDomains.source(nine) == -1, "a level 9 weapon does not unlock it");
        // laws cycle
        ClanSelfTest.TP cyc = tp(r, "DomCycle", P.add(8, 0, -12), sword(400000), 60, WeaponDps.WPN, WeaponDps.STR);
        StringBuilder seq = new StringBuilder();
        for (int i = 0; i < 5; ++i) {
            SkillNet.dispatchAct(cyc, 34, 1, "");
            seq.append(SpellDomains.law(cyc));
        }
        r.check("12340".equals(seq.toString()), "Shift+Y cycles the five laws (" + seq + ")");
        ClanSelfTest.TP low = tp(r, "DomLow", P.add(12, 0, -12), sword(400000), 60, WeaponDps.WPN, WeaponDps.STR);
        Power.setMana(low, 0.0f);
        Power.setFocus(low, 0.0f);
        SpellDomains.lastRefusal = "";
        SkillNet.dispatchAct(low, 34, 0, "");
        r.check(SpellDomains.lastRefusal.startsWith("Not enough"), "an empty Mana + Stamina pool cannot expand (" + SpellDomains.lastRefusal + ")");
        ClanSelfTest.TP cd = tp(r, "DomCd", P.add(16, 0, -12), sword(400000), 60, WeaponDps.WPN, WeaponDps.STR);
        SpellDomains.setCooldown(cd, 200L);
        SpellDomains.lastRefusal = "";
        SkillNet.dispatchAct(cd, 34, 0, "");
        r.check(SpellDomains.lastRefusal.startsWith("Domain Expansion recharging"), "a recharging domain is refused (" + SpellDomains.lastRefusal + ")");
        // ---- the five expanders
        mage = mageAt(r, "DomMage", P, SpellDomains.SURE_HIT);
        warrior = tp(r, "DomWarrior", P.add(26, 0, 0), sword(400000), 60, WeaponDps.WPN, WeaponDps.STR);
        Stats.data(warrior).setInteger("ua_dom_law", SpellDomains.GRAVITY);
        monk = tp(r, "DomMonk", P.add(52, 0, 0), ItemStack.EMPTY, 60, WeaponDps.STR, WeaponDps.AGI);
        Stats.data(monk).setInteger("ma_mx0", 6000);
        Stats.data(monk).setInteger("ua_dom_law", SpellDomains.CHAIN);
        orbiter = mageAt(r, "DomOrbit", P.add(78, 0, 0), SpellDomains.ORBIT);
        pain = tp(r, "DomPain", P.add(104, 0, 0), sword(400000), 60, WeaponDps.WPN, WeaponDps.STR);
        Stats.data(pain).setInteger("ua_dom_law", SpellDomains.PAIN);
        r.check(SpellDomains.source(mage) == 0 && SpellDomains.source(warrior) == 1 && SpellDomains.source(monk) == 2,
                "unlock paths: element mastery 10 = Spell, weapon Lv 10 = Weapon, full martial mastery = Martial (" + SpellDomains.source(mage) + SpellDomains.source(warrior) + SpellDomains.source(monk) + ")");
        expMage = pool(mage) * (1.0f + Stats.stats(mage)[1] / 100.0f);
        expWarrior = pool(warrior) * (1.0f + Stats.stats(warrior)[3] / 100.0f);
        for (ClanSelfTest.TP p : new ClanSelfTest.TP[]{mage, warrior, monk, orbiter, pain}) {
            SkillNet.dispatchAct(p, 34, 0, "");
        }
        r.check(SpellDomains.ownedBy(mage.getUniqueID()) == null, "expanding takes a 1 s channel");
        // bystanders in the mage's domain
        guest = tp(r, "DomGuest", P.add(-3, 0, 4), ItemStack.EMPTY, 10, WeaponDps.STR, WeaponDps.AGI);
        diver = tp(r, "DomDiver", P.add(-3, 0, -4), ItemStack.EMPTY, 10, WeaponDps.STR, WeaponDps.AGI);
        admin = tp(r, "DomAdmin", P.add(-6, 0, 0), ItemStack.EMPTY, 10, WeaponDps.STR, WeaponDps.AGI);
        admin.interactionManager.setGameType(net.minecraft.world.GameType.CREATIVE);
        // ---- boss domain
        boss = BossSigil.create(r.w, "mirror_lich");
        boss.setLocationAndAngles(P.getX() + 10.5, P.getY(), P.getZ() + 30.5, 0.0f, 0.0f);
        boss.setNoAI(true);
        r.w.spawnEntity(boss);
        spawned.add(boss);
        boss.setHealth(boss.getMaxHealth() * 0.4f);
        hero = mageAt(r, "DomHero", P.add(18, 0, 30), SpellDomains.SURE_HIT);
        SpellDomains.bossTick(boss);
        r.check(boss.getEntityData().getLong("ua_dom_bcd") > r.w.getTotalWorldTime(), "a boss below 50% HP with a player near starts expanding (warning + cooldown)");
        SpellDomains.Exp bd = SpellDomains.expandBoss(boss);
        boss1Str = bd.strength;
        r.check(SpellDomains.ofBoss(boss) == bd && Math.abs(bd.strength - (400.0f + boss.getHealth())) < 1.0f, "the boss domain opens with strength 400 + HP (" + bd.strength + ")");
        r.check(SpellDomains.bossDomainAt(hero) == bd && bd.held.containsKey(hero), "the hero is caught inside the boss domain");
        // ---- co-op: two player domains overlap without a clash; a short one expires
        coA = mageAt(r, "DomCoA", P.add(90, 0, 30), 0);
        coB = mageAt(r, "DomCoB", P.add(94, 0, 30), 0);
        SpellDomains.open(r.w, coA.getUniqueID(), -1, 0, 0, FIRE, -1, new Vec3d(coA.posX, coA.posY, coA.posZ), 6.0, 400, 500.0f);
        SpellDomains.open(r.w, coB.getUniqueID(), -1, 0, 0, FIRE, -1, new Vec3d(coB.posX, coB.posY, coB.posZ), 6.0, 30, 500.0f);
    }

    static void mid(ClanSelfTest.Run r) {
        SpellDomains.Exp dm = SpellDomains.ownedBy(mage.getUniqueID());
        SpellDomains.Exp dw = SpellDomains.ownedBy(warrior.getUniqueID());
        SpellDomains.Exp dk = SpellDomains.ownedBy(monk.getUniqueID());
        // the realms mix these rules with their own numbers: here each law is measured alone
        for (ClanSelfTest.TP p : new ClanSelfTest.TP[]{mage, warrior, monk, orbiter, pain}) {
            SpellDomains.Exp x = SpellDomains.ownedBy(p.getUniqueID());
            if (x != null) {
                x.rules = DomainRules.ofLaw(x.law);
            }
        }
        if (dm != null) {
            SpellDomains.tick(r.w, dm, mage, null, r.w.getTotalWorldTime());
        }
        r.check(dm != null && dm.src == 0 && dm.el == FIRE && dm.law == SpellDomains.SURE_HIT && dm.radius == 12.0, "the mage opens a Fire Domain with Sure-Hit, radius 12");
        r.check(dw != null && dw.src == 1 && dw.law == SpellDomains.GRAVITY && dw.name().endsWith("Domain"), "the swordsman opens a weapon domain (" + (dw == null ? "-" : dw.name()) + ")");
        r.check(dk != null && dk.src == 2 && dk.name().startsWith(Martial.NAME[0]), "the brawler opens a martial domain (" + (dk == null ? "-" : dk.name()) + ")");
        r.check(dm != null && Power.mana(mage) == 0.0f && Power.focus(mage) == 0.0f && Math.abs(dm.strength - expMage) < expMage * 0.01f,
                "expanding pours all Mana + Stamina into strength (" + (dm == null ? 0 : dm.strength) + " ~ " + expMage + ")");
        r.check(dw != null && Math.abs(dw.strength - expWarrior) < expWarrior * 0.01f && dw.strength > 500.0f, "a warrior's stamina counts x4 (" + (dw == null ? 0 : dw.strength) + ")");
        r.check(SpellDomains.cooldownLeft(mage) > 1700L, "expanding starts the 90 s cooldown");
        SpellDomains.lastRefusal = "";
        Power.setMana(mage, Power.maxMana(mage));
        SkillNet.dispatchAct(mage, 34, 0, "");
        r.check(SpellDomains.lastRefusal.startsWith("Your domain is already open"), "one domain per player (" + SpellDomains.lastRefusal + ")");
        r.check(SpellConstructs.domainFor(mage) == FIRE, "a Spell domain keeps the Domain Circle perks (-40% mana, +1 ring)");
        // Sure-Hit: a bolt fired away from the zombie still finds it; x1.2 and +2 reach
        zS = z(r, mage, -5.0, 0.0);
        hS = zS.getHealth();
        SpellVM.cast(mage, -1, SpellSelfTest.spell(0, FIRE, 20), 1.0f, new Vec3d(mage.posX, mage.posY + 1.5, mage.posZ), new Vec3d(mage.posX + 10.0, mage.posY + 1.5, mage.posZ), null, 1);
        for (EntitySkillBolt b : r.w.getEntitiesWithinAABB(EntitySkillBolt.class, mage.getEntityBoundingBox().grow(12.0))) {
            dbg = b;
        }
        float sh = hurtEvent(zS, DamageSource.causePlayerDamage(mage), 10.0f);
        r.check(Math.abs(sh - 12.0f) < 0.01f, "Sure-Hit: damage to targets inside x1.2 (" + sh + ")");
        r.check(mage.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getModifier(SpellDomains.REACH_ID) != null, "Sure-Hit: +2 melee reach inside");
        // barrier: a zombie inside cannot walk out
        zE = z(r, mage, 0.0, 8.0);
        zFar = z(r, mage, 1.0, 7.0);
        if (dm != null) {
            SpellDomains.barrier(r.w, dm, r.w.getTotalWorldTime());
            r.check(dm.held.containsKey(zE) && dm.held.containsKey(guest) && dm.held.containsKey(mage) && !dm.held.containsKey(admin), "the barrier holds monsters, other players and the owner, not a creative player");
            net.minecraftforge.event.entity.living.EnderTeleportEvent out = new net.minecraftforge.event.entity.living.EnderTeleportEvent(guest, mage.posX + 20.0, mage.posY, mage.posZ, 5.0f);
            net.minecraftforge.event.entity.living.EnderTeleportEvent in = new net.minecraftforge.event.entity.living.EnderTeleportEvent(guest, mage.posX + 5.0, mage.posY, mage.posZ, 5.0f);
            boolean o = net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(out), i = net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(in);
            boolean nether = !net.minecraftforge.common.ForgeHooks.onTravelToDimension(guest, -1), gate = !net.minecraftforge.common.ForgeHooks.onTravelToDimension(guest, GateDimension.ID);
            r.check(o && !i && nether && !gate, "no pearl and no portal leads out, pearls inside still work, gates stay open");
        }
        zE.setPosition(mage.posX, mage.posY, mage.posZ + 13.0);
        zFar.setPosition(mage.posX + 45.0, mage.posY, mage.posZ - 8.0);
        guest.setPosition(mage.posX - 22.0, mage.posY, mage.posZ + 4.0);
        diver.setPosition(mage.posX - 3.0, mage.posY + 16.0, mage.posZ - 4.0);
        admin.setPosition(mage.posX - 18.0, mage.posY, mage.posZ);
        // Gravity
        zG = z(r, warrior, 4.0, 0.0);
        gY0 = zG.posY;
        hG = zG.getHealth();
        zW = z(r, warrior, 3.0, 3.0);
        float wb = hurtEvent(zW, DamageSource.causePlayerDamage(warrior), 10.0f);
        r.check(Math.abs(wb - 11.5f) < 0.01f, "Weapon domain: weapon hits +15% (" + wb + ")");
        long now = r.w.getTotalWorldTime();
        net.minecraft.nbt.NBTTagCompound cds = warrior.getEntityData().getCompoundTag("za_cds");
        cds.setLong("domtest#0", now + 400L);
        warrior.getEntityData().setTag("za_cds", cds);
        cdKey0 = now + 400L;
        // Chain Detonation: A dies -> B (1 HP) dies -> C is hit
        zC1 = z(r, monk, 2.0, 0.0);
        zC2 = z(r, monk, 5.5, 0.0);
        zC3 = z(r, monk, 9.0, 0.0);
        zC2.setHealth(1.0f);
        hC3 = zC3.getHealth();
        float mb = hurtEvent(zC3, DamageSource.causePlayerDamage(monk), 10.0f);
        r.check(Math.abs(mb - 11.5f) < 0.01f && Power.focus(monk) >= 3.0f, "Martial domain: fist hits +15% and restore stamina (" + mb + ", " + Power.focus(monk) + ")");
        hC3 = zC3.getHealth();
        zC1.attackEntityFrom(DamageSource.causePlayerDamage(monk), 10000.0f);
        // Orbit: an enemy projectile flying at the owner is caught
        zOut = z(r, orbiter, 8.0, 0.0);
        spit = new EntityAcidSpit(r.w, zOut, 4.0f);
        spit.setPosition(orbiter.posX + 6.0, orbiter.posY + 1.2, orbiter.posZ);
        spit.motionX = -0.4;
        spit.motionY = 0.0;
        spit.motionZ = 0.0;
        r.w.spawnEntity(spit);
        spawned.add(spit);
        // Shared Pain
        zP1 = z(r, pain, 3.0, 0.0);
        zP2 = z(r, pain, 4.0, 1.0);
        hP1 = zP1.getHealth();
        hP2 = zP2.getHealth();
        painLoss = hurtEvent(pain, DamageSource.causeMobDamage(zP1), 10.0f);
        r.check(painLoss > 4.0f && painLoss < 6.0f, "Shared Pain: the owner takes only half (" + painLoss + " of 10)");
        r.check(zP1.getHealth() < hP1 && zP2.getHealth() < hP2, "Shared Pain: the other half is split among enemies inside (" + (hP1 - zP1.getHealth()) + ", " + (hP2 - zP2.getHealth()) + ")");
        // boss domain: the hero cannot leave and takes sure-hit damage
        victim = mageAt(r, "DomVictim", new BlockPos(boss.posX - 5.0, P.getY(), boss.posZ), 0);
        hero.setPosition(boss.posX + 13.0, hero.posY, boss.posZ);
        hero.motionX = 0.0;
    }

    static void later(ClanSelfTest.Run r) {
        r.check(dbg != null && dbg.target == zS && dbg.homing >= 0.85 && dbg.ghost, "Sure-Hit: the domain locks your bolt onto the target inside");
        // a headless server without real players stops ticking entities: fly the bolt by hand
        for (int i = 0; i < 40 && dbg != null && !dbg.isDead; ++i) {
            ++dbg.ticksExisted;
            dbg.onUpdate();
        }
        r.check(zS.getHealth() < hS, "Sure-Hit: a bolt fired the other way still hits the target inside (" + hS + " -> " + zS.getHealth() + ")");
        double ed = Math.sqrt(Math.pow(zE.posX - mage.posX, 2) + Math.pow(zE.posZ - mage.posZ, 2));
        r.check(ed < 12.0, "the domain barrier pushes a fleeing zombie back inside (" + String.format("%.1f", ed) + ")");
        double fd = Math.sqrt(zFar.getDistanceSq(mage.posX, mage.posY, mage.posZ)), gd = Math.sqrt(guest.getDistanceSq(mage.posX, mage.posY, mage.posZ)), dd = Math.sqrt(diver.getDistanceSq(mage.posX, mage.posY, mage.posZ));
        r.check(fd < 12.0 && gd < 12.0 && dd < 12.0, "nor does a jump of 45 blocks, a player leaving sideways or one flying out of the top get away " + String.format("(%.1f, %.1f, %.1f)", fd, gd, dd));
        r.check(admin.posX < mage.posX - 17.0, "a creative player walks out");
        // when it breaks, everyone is free
        SpellDomains.Exp dm = SpellDomains.ownedBy(mage.getUniqueID());
        if (dm != null) {
            guest.setPosition(mage.posX - 10.0, mage.posY, mage.posZ);
            SpellDomains.barrier(r.w, dm, r.w.getTotalWorldTime());
            SpellDomains.end(r.w, dm, true);
        }
        guest.setPosition(mage.posX - 22.0, mage.posY, mage.posZ);
        r.check(!net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.EnderTeleportEvent(guest, mage.posX + 20.0, mage.posY, mage.posZ, 5.0f)), "once the domain breaks nobody is held");
        r.check(zG.posY > gY0 + 1.5 && zG.getEntityData().hasKey("ua_dom_float"), "Inverted Gravity: enemies float (" + String.format("%.1f -> %.1f", gY0, zG.posY) + ")");
        float fb = hurtEvent(zG, DamageSource.causePlayerDamage(warrior), 10.0f);
        r.check(Math.abs(fb - 13.8f) < 0.01f, "floating enemies take +20% (x1.15 weapon too: " + fb + ")");
        long left = warrior.getEntityData().getCompoundTag("za_cds").getLong("domtest#0");
        r.check(left <= cdKey0 - 40L, "Weapon domain: skill cooldowns recover twice as fast (" + (cdKey0 - left) + " extra ticks)");
        r.check(zC1.isDead || zC1.getHealth() <= 0.0f, "Chain: the first zombie dies");
        r.check(zC2.getHealth() <= 0.0f, "Chain Detonation: its explosion kills the next one");
        r.check(zC3.getHealth() < hC3, "Chain Detonation: the chain reaches a third zombie out of the first blast's range (" + hC3 + " -> " + zC3.getHealth() + ")");
        SpellDomains.Exp dor = SpellDomains.ownedBy(orbiter.getUniqueID());
        r.check(spit.isDead && dor != null && dor.caught >= 1, "Orbit: an enemy projectile is caught and fades");
        r.check(Math.abs(hero.posX - boss.posX) < 12.0, "a boss domain will not let the player leave (" + String.format("%.1f", hero.posX - boss.posX) + ")");
        SpellDomains.Exp bd = SpellDomains.ofBoss(boss);
        r.check(bd != null && bd.contains(victim) && bd.struck >= 1, "a boss domain deals sure-hit damage every 2 s (" + (bd == null ? -1 : bd.struck) + " hits)");
        SpellDomains.Exp a = SpellDomains.ownedBy(coA.getUniqueID());
        r.check(a != null && a.clashWith == null, "two players' domains overlap without a clash");
        r.check(SpellDomains.ownedBy(coB.getUniqueID()) == null, "a domain ends when its time runs out");
        // gravity release: floating enemies crash down
        SpellDomains.Exp dw = SpellDomains.ownedBy(warrior.getUniqueID());
        float g0 = zG.getHealth();
        if (dw != null) {
            SpellDomains.end(r.w, dw, false);
        }
        r.check(zG.getHealth() < g0 && !zG.getEntityData().hasKey("ua_dom_float"), "Inverted Gravity: enemies crash down when it ends (" + g0 + " -> " + zG.getHealth() + ")");
        // clashes: the hero expands inside the boss domain; a second hero meets a far stronger boss
        hero.setPosition(boss.posX + 4.0, hero.posY, boss.posZ);
        Power.setMana(hero, Power.maxMana(hero));
        Power.setFocus(hero, Power.maxFocus(hero));
        SpellDomains.Exp hd = SpellDomains.expandNow(hero);
        heroStr = hd == null ? 0.0f : hd.strength;
        boss2 = BossSigil.create(r.w, "mirror_lich");
        boss2.setLocationAndAngles(P.getX() + 60.5, P.getY(), P.getZ() + 30.5, 0.0f, 0.0f);
        boss2.setNoAI(true);
        r.w.spawnEntity(boss2);
        spawned.add(boss2);
        SpellDomains.Exp b2 = SpellDomains.expandBoss(boss2);
        b2.strength = 99999.0f;
        hero2 = mageAt(r, "DomHero2", P.add(64, 0, 30), SpellDomains.ORBIT);
        SpellDomains.expandNow(hero2);
        // smoke: every source x law ticks without errors
        int ok = 0;
        long now = r.w.getTotalWorldTime();
        ClanSelfTest.TP sm = mageAt(r, "DomSmoke", P.add(60, 0, -10), 0);
        for (int src = 0; src < 3; ++src) {
            for (int law = 0; law < 5; ++law) {
                try {
                    SpellDomains.Exp d = SpellDomains.open(r.w, sm.getUniqueID(), -1, src, law, src == 0 ? law : -1, src == 0 ? -1 : law, new Vec3d(sm.posX, sm.posY, sm.posZ), 5.0, 40, 100.0f);
                    SpellDomains.tick(r.w, d, sm, null, now + 40L);
                    if (!SpellDomains.hud(sm).contains(SpellDomains.LAW[law])) {
                        throw new IllegalStateException("HUD misses the law: " + SpellDomains.hud(sm));
                    }
                    SpellDomains.end(r.w, d, false);
                    ++ok;
                }
                catch (RuntimeException ex) {
                    r.check(false, "domain smoke src " + src + " law " + law + ": " + ex);
                }
            }
        }
        r.check(ok == 15, "all 3 sources x 5 laws open, tick and close cleanly (" + ok + "/15)");
    }

    static void clash(ClanSelfTest.Run r) {
        SpellDomains.Exp hd = SpellDomains.ownedBy(hero.getUniqueID());
        r.check(SpellDomains.ofBoss(boss) == null && boss.isStunned(), "Domain Clash: the stronger hero shatters the boss domain and stuns the boss");
        r.check(hd != null && hd.radius == 15.0 && Math.abs(hd.strength - heroStr) < 1.0f,
                "the winner swallows the loser: radius +3 (" + (hd == null ? "-" : hd.radius + " / " + hd.strength) + ")");
        float vb = hurtEvent(boss, DamageSource.causePlayerDamage(mage), 10.0f);
        r.check(vb > 12.4f, "a shattered boss takes +25% damage (" + vb + ")");
        r.check(SpellDomains.ownedBy(hero2.getUniqueID()) == null && SpellDomains.ofBoss(boss2) != null && SpellDomains.cooldownLeft(hero2) > 2400L,
                "a weaker domain is swallowed: Domain Broken doubles the cooldown (" + SpellDomains.cooldownLeft(hero2) + ")");
        r.check(guest.posX < mage.posX - 20.0, "and who left a broken domain stays out");
        // the arena of a full-size domain goes up and comes back down
        Balance.get().domainRadius = radius0;
        SpellDomains.LIVE.clear();
        SpellDomains.EXTRA.add(coA);
        // on soil: a domain never replaces stone or anything built
        for (int dx = 10; dx <= 80; ++dx) {
            for (int dz = -20; dz <= 50; ++dz) {
                r.w.setBlockState(P.add(dx, -1, dz), Blocks.DIRT.getDefaultState(), 2);
                for (int dy = 0; dy <= 6; ++dy) {
                    r.w.setBlockState(P.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        int before = DomainTerrain.data(r.w).list.size();
        long t0 = System.nanoTime();
        SpellDomains.Exp big = SpellDomains.open(r.w, coA.getUniqueID(), -1, 0, 0, FIRE, -1, new Vec3d(P.getX() + 45.5, P.getY(), P.getZ() + 15.5), 35.0, 400, 500.0f);
        long t1 = System.nanoTime();
        int ticks = 0;
        long worst = 0L;
        while (DomainTerrain.PENDING.containsKey(big.id) && ticks < 200) {
            long a = System.nanoTime();
            DomainWeaveSelfTest.tickTerrain(r.w, 1);
            worst = Math.max(worst, System.nanoTime() - a);
            ++ticks;
        }
        int laid = DomainTerrain.data(r.w).list.size() - before;
        boolean edge = r.w.getBlockState(P.add(45 - 33, -1, 15)).getBlock() != Blocks.DIRT && r.w.getBlockState(P.add(45 + 33, -1, 15)).getBlock() != Blocks.DIRT;
        long t2 = System.nanoTime();
        SpellDomains.end(r.w, big, false);
        long t3 = System.nanoTime();
        r.check(laid > 3000 && edge && ticks <= 40 && DomainTerrain.data(r.w).list.size() == before && r.w.getBlockState(P.add(45 - 33, -1, 15)).getBlock() == Blocks.DIRT,
                "a 35-block arena covers its whole floor and is put back (" + laid + " blocks in " + ticks + " ticks; plan " + (t1 - t0) / 1000000L + " ms, worst tick " + worst / 1000000L + " ms, back " + (t3 - t2) / 1000000L + " ms)");
        // cleanup
        admin.interactionManager.setGameType(net.minecraft.world.GameType.SURVIVAL);
        for (ClanSelfTest.TP p : SpellDomains.EXTRA.toArray(new ClanSelfTest.TP[0])) {
            SpellDomains.reach(p, false);
        }
        SpellDomains.LIVE.clear();
        SpellDomains.EXTRA.clear();
        for (Entity e : spawned) {
            e.setDead();
        }
        spawned.clear();
    }
}
