package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Self test for 0.13.0 Shapeshifting: the Primal stat, builds 31-38, learning, shifting, the six forms, signatures. */
final class FormSelfTest {
    static BlockPos P;
    static final List<Entity> spawned = new ArrayList<>();
    static ClanSelfTest.TP sh, eye, spi, smoke;
    static EntityUAZombie zIn, zOut, zSpi;
    static float hIn, hOut, hSpi;

    private FormSelfTest() {
    }

    static int[] st(int... v) {
        return v;
    }

    static ClanSelfTest.TP tp(ClanSelfTest.Run r, String name, BlockPos at, int main, int second) {
        ClanSelfTest.TP p = DomainSelfTest.tp(r, name, at, ItemStack.EMPTY, 60, main, second);
        Forms.EXTRA.add(p);
        return p;
    }

    static void stats(ClanSelfTest.TP p, int... s) {
        NBTTagCompound d = Stats.data(p);
        for (int i = 0; i < Builds.COUNT; ++i) {
            d.setInteger("s" + i, i < s.length ? s[i] : 0);
        }
    }

    static EntityUAZombie z(ClanSelfTest.Run r, ClanSelfTest.TP p, double dx, double dz) {
        EntityUAZombie e = SpellSelfTest.zombie(r, p, dx, dz);
        spawned.add(e);
        return e;
    }

    static float hurt(EntityLivingBase t, DamageSource s, float amount) {
        LivingHurtEvent e = new LivingHurtEvent(t, s, amount);
        Forms.onHurt(e);
        return e.getAmount();
    }

    static void full(ClanSelfTest.TP p) {
        Power.setFocus(p, Power.maxFocus(p));
        Power.setMana(p, Power.maxMana(p));
        p.getEntityData().removeTag("za_cds");
    }

    static void cast(ClanSelfTest.TP p, int slot) {
        FormSelfTest.full(p);
        if (slot == 1) {
            SkillServer.castNow(p, 1, 1);
        } else {
            SkillServer.onKey(p, slot, true);
        }
    }

    static void run(ClanSelfTest.Run r) {
        spawned.clear();
        Forms.PETS.clear();
        Forms.EXTRA.clear();
        P = r.w.getTopSolidOrLiquidBlock(r.s.add(150, 0, -90));
        for (int dx = -6; dx <= 96; ++dx) {
            for (int dz = -16; dz <= 24; ++dz) {
                r.w.setBlockState(P.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy <= 8; ++dy) {
                    r.w.setBlockState(P.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        for (Entity e : r.w.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(P.add(-10, -3, -20), P.add(100, 10, 28)))) {
            if (!(e instanceof EntityPlayer)) {
                e.setDead();
            }
        }
        // ---- the eighth stat and the new builds
        r.check(Builds.COUNT == 8 && "Primal".equals(Builds.STAT[7]) && Builds.NAME.length == 39 && "Wildcard".equals(Builds.NAME[38]), "8 stats (Primal) and 38 builds");
        r.check(Builds.build(20, st(0, 0, 0, 0, 0, 0, 0, 100)) == Builds.SHAPESHIFTER, "pure Primal is the Shapeshifter (31)");
        StringBuilder bad = new StringBuilder();
        for (int i = 0; i < 7; ++i) {
            int[] s = new int[8];
            s[i] = 50;
            s[7] = 50;
            if (Builds.build(20, s) != Builds.BEHEMOTH + i) bad.append(i);
        }
        r.check(bad.length() == 0, "Primal + each classic stat gives builds 32-38 (bad: " + bad + ")");
        int n = 8;
        bad.setLength(0);
        for (int i = 0; i < 7; ++i) {
            for (int j = i + 1; j < 7; ++j, ++n) {
                int[] old = new int[7];
                old[i] = 50;
                old[j] = 50;
                if (Builds.build(20, old) != n) bad.append(i).append(j).append(' ');
            }
        }
        for (int i = 0; i < 7; ++i) {
            int[] old = new int[7];
            old[i] = 100;
            if (Builds.build(20, old) != i + 1) bad.append('p').append(i);
        }
        r.check(bad.length() == 0, "old 7-stat saves keep builds 1-28 (bad: " + bad + ")");
        r.check(Builds.build(20, st(10, 10, 10, 10, 10, 10, 10)) == Builds.SAVANT && Builds.build(20, st(10, 10, 10, 10, 10, 10, 10, 30)) == Builds.SAVANT,
                "Savant still needs only the seven classic stats");
        r.check(Builds.isPure(31) && Builds.isHybrid(38) && !Builds.isHybrid(29) && !Builds.isPure(30), "pure / hybrid ranges include the new builds");
        ClanSelfTest.TP old = tp(r, "FmOld", P.add(0, 0, -12), WeaponDps.VIT, WeaponDps.MAG);
        Stats.data(old).removeTag("s7");
        r.check(Stats.stats(old).length == 8 && Stats.stats(old)[7] == 0, "an old save without s7 reads Primal 0");
        Stats.data(old).setInteger("s7", 6);
        old.capabilities.isCreativeMode = true;
        Stats.act(old, 2, 0, 0);
        old.capabilities.isCreativeMode = false;
        r.check(Stats.data(old).getInteger("s7") == 0 && Stats.data(old).getInteger("s0") == 0, "respec refunds Primal too");
        Stats.act(old, 0, 7, 3);
        r.check(Stats.data(old).getInteger("s7") == 3, "points can be spent on Primal (" + Stats.data(old).getInteger("s7") + ")");
        sh = tp(r, "FmShift", P, 7, WeaponDps.VIT);
        r.check(Stats.build(sh) == Builds.SHAPESHIFTER, "2/3 Primal = Shapeshifter (" + Stats.build(sh) + ")");
        float[] pl = Power.plan(sh);
        r.check(pl.length == 8 && pl[7] == 1.0f && "Primal Rage".equals(Power.AWAKENING[7]), "awakening plan has 8 parts: pure Primal = Primal Rage 100%");
        ClanSelfTest.TP beh = tp(r, "FmBeh", P.add(6, 0, 0), WeaponDps.VIT, WeaponDps.MAG);
        stats(beh, 60, 0, 0, 0, 0, 0, 0, 60);
        float[] bp = Power.plan(beh);
        r.check(Stats.build(beh) == Builds.BEHEMOTH && bp[0] == 0.7f && bp[7] == 0.7f, "Vitality + Primal = Behemoth, awakening 70/70");
        r.check(Power.maxFocus(sh) > Power.maxFocus(old), "Primal adds stamina (" + Power.maxFocus(sh) + " vs " + Power.maxFocus(old) + ")");
        // ---- learning
        ClanSelfTest.TP ln = tp(r, "FmLearn", P.add(0, 0, -6), WeaponDps.VIT, WeaponDps.MAG);
        Stats.data(ln).setInteger("s7", 9);
        boolean none = !Forms.knows(ln, Forms.WOLF) && Forms.selected(ln) == -1;
        Forms.lastRefusal = "";
        SkillNet.dispatchAct(ln, 35, 0, "");
        r.check(none && Forms.form(ln) == -1 && Forms.lastRefusal.startsWith("You know no form"), "Primal 9: no form yet, M tells how to get one");
        Stats.data(ln).setInteger("s7", 10);
        r.check(Forms.knows(ln, Forms.WOLF) && !Forms.knows(ln, Forms.SPIDER), "Primal 10 teaches the Wolf");
        Stats.data(ln).setInteger("s7", 25);
        boolean spider = Forms.knows(ln, Forms.SPIDER) && !Forms.knows(ln, Forms.GOLEM);
        Stats.data(ln).setInteger("s7", 40);
        r.check(spider && Forms.knows(ln, Forms.GOLEM) && !Forms.knows(ln, Forms.STORM), "Primal 25 the Spider, 40 the Terrain Golem; Storm needs a soul");
        Forms.useSoul(ln, Forms.soul(Forms.STORM));
        int h0 = Forms.hits(ln, Forms.STORM);
        Forms.useSoul(ln, Forms.soul(Forms.STORM));
        r.check(Forms.knows(ln, Forms.STORM) && Forms.selected(ln) == Forms.STORM && Forms.hits(ln, Forms.STORM) == h0 + Forms.SOUL_INSIGHT, "a soul teaches its form; a second one gives +250 mastery");
        Forms.useSoul(ln, Forms.soul(Forms.BATS));
        Forms.useSoul(ln, Forms.soul(Forms.BLAZE));
        r.check(Forms.learned(ln) == 63, "all six forms learned (" + Forms.learned(ln) + ")");
        SkillNet.dispatchAct(ln, 35, 1, "");
        r.check(Forms.selected(ln) == Forms.BLAZE + 1 - 6, "Shift+M cycles the chosen form (" + Forms.selected(ln) + ")");
        // ---- shift and revert
        long now = r.w.getTotalWorldTime();
        double spd0 = sh.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue();
        SkillNet.dispatchAct(sh, 35, 0, "");
        SkillCatalog.Info in = Martial.heldInfo(sh);
        r.check(Forms.form(sh) == Forms.WOLF && in != null && "form_wolf".equals(in.type) && "Pounce".equals(SkillCatalog.quickName(in)),
                "M shifts into the Wolf; Z / X / C become its moves (" + (in == null ? "null" : in.type) + ")");
        r.check(sh.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue() > spd0 * 1.2, "the Wolf runs faster");
        r.check(Forms.duration(sh) == Math.round(600 * 1.8f) && Forms.until(sh) - now == Forms.duration(sh), "time in form = 30s x (1 + Primal%) (" + Forms.duration(sh) + ")");
        PlayerInteractEvent.RightClickItem use = new PlayerInteractEvent.RightClickItem(sh, EnumHand.MAIN_HAND);
        Forms.onUseItem(use);
        sh.lastStatus = "";
        SkillNet.dispatchAct(sh, 4, 0, "0");
        r.check(use.isCanceled() && sh.lastStatus.contains("Beasts cannot"), "no items and no spells in form");
        r.check(Forms.hud(sh).contains("Wolf") && Forms.hud(sh).contains("Pounce"), "HUD line: " + Forms.hud(sh));
        SkillNet.dispatchAct(sh, 35, 0, "");
        long cd = Forms.cooldownLeft(sh);
        r.check(Forms.form(sh) == -1 && cd >= 65 && cd <= 75, "M again reverts; an early revert costs 5 s, -30% Wild Heart (" + cd + " ticks)");
        Forms.lastRefusal = "";
        SkillNet.dispatchAct(sh, 35, 0, "");
        r.check(Forms.form(sh) == -1 && Forms.lastRefusal.startsWith("Shapeshift ready"), "cannot shift again while recharging (" + Forms.lastRefusal + ")");
        Forms.shift(sh, Forms.SPIDER, true);
        r.check(Forms.form(sh) == Forms.SPIDER && sh.getEntityData().getLong("ua_wild_until") > now, "Wild Heart: a new form within 10 s gets +25%");
        sh.getEntityData().setLong("ua_form_until", now);
        Forms.tick(sh, Forms.SPIDER);
        cd = Forms.cooldownLeft(sh);
        r.check(Forms.form(sh) == -1 && cd >= 270 && cd <= 285, "the form runs out: 20 s cooldown, -30% (" + cd + ")");
        // ---- the basic attack
        ClanSelfTest.TP bh = tp(r, "FmBasic", P.add(12, 0, 0), 7, WeaponDps.VIT);
        Forms.shift(bh, Forms.WOLF, true);
        EntityUAZombie zb = z(r, bh, 2.0, 0.0);
        float exp = Balance.get().formBasic[0] * 1.8f * Forms.levelScale(bh);
        int hb = Forms.hits(bh, Forms.WOLF);
        float got = hurt(zb, DamageSource.causePlayerDamage(bh), 1.0f);
        r.check(Math.abs(got - exp) < 0.01f && Forms.hits(bh, Forms.WOLF) == hb + 1, "a Wolf bite deals base x (1 + Primal%) and counts mastery (" + got + " vs " + exp + ")");
        hurt(zb, DamageSource.causePlayerDamage(bh), 1.0f);
        hurt(zb, DamageSource.causePlayerDamage(bh), 1.0f);
        r.check(zb.isPotionActive(MobEffects.WITHER), "every third bite bleeds");
        Stats.data(bh).setInteger("fm_mx0", 1500);
        got = hurt(zb, DamageSource.causePlayerDamage(bh), 1.0f);
        r.check(Forms.mastery(bh, Forms.WOLF) == 3 && Math.abs(got - exp * 1.15f) < 0.02f, "mastery III: +15% (" + got + ")");
        // ---- signatures
        ClanSelfTest.TP rav = tp(r, "FmRav", P.add(12, 0, 6), WeaponDps.STR, WeaponDps.VIT);
        stats(rav, 0, 0, 60, 0, 0, 0, 0, 60);
        Forms.shift(rav, Forms.WOLF, true);
        EntityUAZombie zr = z(r, rav, 2.0, 0.0);
        got = hurt(zr, DamageSource.causePlayerDamage(rav), 1.0f);
        float er = Balance.get().formBasic[0] * 1.6f * 1.25f * Forms.levelScale(rav);
        r.check(Stats.build(rav) == Builds.RAVAGER && Math.abs(got - er) < 0.02f, "Ravager: form bites +25% (" + got + " vs " + er + ")");
        float hp0 = beh.getMaxHealth();
        Forms.shift(beh, Forms.WOLF, true);
        r.check(beh.getMaxHealth() > hp0 * 1.25f, "Behemoth: +30% max health in form (" + hp0 + " -> " + beh.getMaxHealth() + ")");
        Forms.revert(beh, false, true);
        r.check(Math.abs(beh.getMaxHealth() - hp0) < 0.01f, "the bonus health goes away with the form");
        ClanSelfTest.TP th = tp(r, "FmThorn", P.add(12, 0, 12), WeaponDps.VIT, WeaponDps.MAG);
        stats(th, 0, 0, 0, 0, 0, 60, 0, 60);
        Forms.shift(th, Forms.WOLF, true);
        EntityUAZombie zt = z(r, th, 2.0, 0.0);
        float zh = zt.getHealth();
        got = hurt(th, DamageSource.causeMobDamage(zt), 10.0f);
        r.check(Stats.build(th) == Builds.THORNHIDE && Math.abs(got - 8.5f) < 0.01f && zt.getHealth() < zh, "Thornhide: -15% damage taken and 25% reflected (" + got + ")");
        // ---- Terrain Golem
        int[] want = {Forms.M_STONE, Forms.M_OBSIDIAN, Forms.M_TNT, Forms.M_METAL, Forms.M_WOOD, Forms.M_ICE, Forms.M_EARTH, Forms.M_MAGMA, Forms.M_GLASS};
        Block[] blocks = {Blocks.COBBLESTONE, Blocks.OBSIDIAN, Blocks.TNT, Blocks.GOLD_BLOCK, Blocks.PLANKS, Blocks.ICE, Blocks.GRASS, Blocks.MAGMA, Blocks.GLASS};
        bad.setLength(0);
        for (int i = 0; i < want.length; ++i) {
            if (Forms.material(blocks[i].getDefaultState()) != want[i]) bad.append(i).append(' ');
        }
        r.check(bad.length() == 0, "nine golem materials from the block below (bad: " + bad + ")");
        r.w.setBlockState(P.add(24, -1, 0), Blocks.OBSIDIAN.getDefaultState(), 2);
        ClanSelfTest.TP gl = tp(r, "FmGolem", P.add(24, 0, 0), 7, WeaponDps.VIT);
        Forms.shift(gl, Forms.GOLEM, true);
        EntityUAZombie zg = z(r, gl, 2.5, 0.0);
        got = hurt(gl, DamageSource.causeMobDamage(zg), 10.0f);
        r.check(Forms.mat(gl) == Forms.M_OBSIDIAN && Math.abs(got - 4.0f) < 0.01f, "an Obsidian golem takes x0.4 (" + Forms.MAT[Forms.mat(gl)] + ", " + got + ")");
        float zg0 = zg.getHealth();
        cast(gl, 0);
        boolean air = false;
        for (String tg : zg.getTags()) {
            if (tg.startsWith("za_air_")) air = true;
        }
        r.check(zg.getHealth() < zg0 && air && SkillServer.cdLeft(gl, Forms.info(Forms.GOLEM), 0) > 0L, "Ground Slam hurts, throws up and recharges (" + zg0 + " -> " + zg.getHealth() + ", airborne " + air + ")");
        r.w.setBlockState(P.add(30, -1, 0), Blocks.TNT.getDefaultState(), 2);
        ClanSelfTest.TP tn = tp(r, "FmTnt", P.add(30, 0, 0), 7, WeaponDps.VIT);
        Forms.shift(tn, Forms.GOLEM, true);
        int tntMat = Forms.mat(tn);
        EntityUAZombie zx = z(r, tn, 2.0, 0.0);
        float zx0 = zx.getHealth();
        Forms.revert(tn, false, false);
        r.check(tntMat == Forms.M_TNT && zx.getHealth() < zx0, "a TNT golem blows up when it ends (" + zx0 + " -> " + zx.getHealth() + ")");
        r.check(r.w.getBlockState(P.add(30, -1, 0)).getBlock() == Blocks.TNT, "the blast breaks no blocks");
        // ---- flying, fire and untouchable forms
        ClanSelfTest.TP fl = tp(r, "FmFly", P.add(36, 0, 0), 7, WeaponDps.VIT);
        for (int f = Forms.STORM; f <= Forms.BLAZE; ++f) {
            Forms.teach(fl, f);
        }
        Forms.shift(fl, Forms.STORM, true);
        boolean flyOn = fl.capabilities.allowFlying;
        Forms.revert(fl, false, true);
        r.check(flyOn && !fl.capabilities.allowFlying, "Storm flies; flight ends with the form");
        Forms.shift(fl, Forms.BLAZE, true);
        LivingAttackEvent fire = new LivingAttackEvent(fl, DamageSource.IN_FIRE, 5.0f);
        Forms.onAttacked(fire);
        r.check(fire.isCanceled(), "the Blaze is immune to fire");
        EntityUAZombie ze = z(r, fl, 6.0, 0.0);
        float ze0 = ze.getHealth();
        cast(fl, 1);
        r.check(ze.getHealth() < ze0 && ze.isBurning(), "Eruption burns and hurts an enemy 6 blocks away");
        Forms.shift(fl, Forms.BATS, true);
        cast(fl, 0);
        LivingAttackEvent hit = new LivingAttackEvent(fl, DamageSource.causeMobDamage(ze), 5.0f);
        Forms.onAttacked(hit);
        r.check(hit.isCanceled(), "Scatter: the bats cannot be hit for 2 s");
        fl.getEntityData().removeTag("ua_scatter_until");
        fl.setHealth(6.0f);
        cast(fl, 2);
        r.check(fl.getHealth() > 6.0f, "Blood Feast heals from the enemies it drains (" + fl.getHealth() + ")");
        // ---- pets
        ClanSelfTest.TP pk = tp(r, "FmPack", P.add(44, 0, 0), 7, WeaponDps.VIT);
        Forms.shift(pk, Forms.WOLF, true);
        cast(pk, 2);
        r.check(Forms.pets(pk, 0) == 2, "Pack Call: two spirit wolves (" + Forms.pets(pk, 0) + ")");
        spi = tp(r, "FmBrood", P.add(52, 0, 0), 7, WeaponDps.VIT);
        Forms.shift(spi, Forms.SPIDER, true);
        cast(spi, 2);
        zSpi = z(r, spi, 4.0, 0.0);
        hSpi = zSpi.getHealth();
        r.check(Forms.pets(spi, 1) == 6, "Brood: six spiderlings (" + Forms.pets(spi, 1) + ")");
        // ---- Eye of the Storm: hits at 8 blocks, not at 14
        eye = tp(r, "FmEye", P.add(66, 0, 0), 7, WeaponDps.VIT);
        Forms.teach(eye, Forms.STORM);
        Forms.shift(eye, Forms.STORM, true);
        zIn = z(r, eye, 8.0, 0.0);
        zOut = z(r, eye, 0.0, -14.0);
        hIn = zIn.getHealth();
        hOut = zOut.getHealth();
        cast(eye, 2);
        // ---- Primal Domain
        ClanSelfTest.TP dm = tp(r, "FmDomain", P.add(80, 0, 12), 7, WeaponDps.VIT);
        Stats.data(dm).setInteger("fm_mx0", 6000);
        boolean before = SpellDomains.source(dm) == 3;
        Forms.shift(dm, Forms.WOLF, true);
        r.check(!before && SpellDomains.source(dm) == 3 && SpellDomains.unlocked(dm), "Wolf mastery V unlocks a Primal domain while in Wolf form");
        SpellDomains.Exp d = SpellDomains.expandNow(dm);
        long u0 = Forms.until(dm);
        Forms.tick(dm, Forms.WOLF);
        r.check(d != null && d.src == 3 && "Wolf Domain".equals(d.name()) && Forms.until(dm) == u0 + 1L, "Primal domain: 'Wolf Domain', form time stops inside");
        if (d != null) {
            SpellDomains.LIVE.remove(d);
        }
        // ---- Primal Rage
        ClanSelfTest.TP aw = tp(r, "FmRage", P.add(86, 0, 12), 7, WeaponDps.VIT);
        Stats.data(aw).setInteger("fm_cd", 0);
        Power.awaken(aw);
        r.check(Forms.form(aw) >= 0 && Forms.cooldownLeft(aw) == 0L && Power.strength(aw, 7) == 1.0f, "Primal Rage shifts at once, for free (" + Forms.form(aw) + ")");
        float rage = Forms.mult(aw, Forms.form(aw));
        r.check(Math.abs(rage - 1.8f * 1.4f * Forms.levelScale(aw)) < 0.02f, "Primal Rage: +40% form damage (" + rage + ")");
        // ---- boss souls
        EntityThunderWarden tw = new EntityThunderWarden(r.w);
        tw.setPosition(aw.posX + 3.0, aw.posY, aw.posZ);
        LivingDropsEvent drops = new LivingDropsEvent(tw, DamageSource.causePlayerDamage(aw), new ArrayList<EntityItem>(), 0, true);
        Forms.onDrops(drops);
        int souls = 0;
        for (EntityItem it : drops.getDrops()) {
            if (it.getItem().getItem() == Forms.SOUL && Forms.soulOf(it.getItem()) == Forms.STORM) ++souls;
        }
        r.check(souls >= 1 && Stats.data(aw).getBoolean("fm_kill3"), "the first Thunder Warden kill always drops a Storm soul (" + souls + ")");
        // ---- smoke: every move of every form, twice
        smoke = tp(r, "FmSmoke", P.add(90, 0, -10), 7, WeaponDps.VIT);
        for (int f = Forms.STORM; f <= Forms.BLAZE; ++f) {
            Forms.teach(smoke, f);
        }
        z(r, smoke, 3.0, 0.0);
        z(r, smoke, -3.0, 2.0);
        int errs = 0;
        int casts = 0;
        for (int f = 0; f < Forms.ID.length; ++f) {
            for (int rep = 0; rep < 2; ++rep) {
                Forms.shift(smoke, f, true);
                for (int slot = 0; slot < 3; ++slot) {
                    try {
                        cast(smoke, slot);
                        if (SkillServer.cdLeft(smoke, Forms.info(f), slot) > 0L) ++casts;
                    } catch (Throwable t) {
                        ++errs;
                        org.apache.logging.log4j.LogManager.getLogger("UA-selftest").error("form move " + f + "/" + slot + " threw", t);
                    }
                }
            }
            Forms.revert(smoke, false, true);
        }
        r.check(errs == 0 && casts >= 30, "6 forms x 3 moves x 2 run without errors (" + casts + " started, " + errs + " errors)");
    }

    static void mid(ClanSelfTest.Run r) {
        r.check(zIn.getHealth() < hIn && Math.abs(zOut.getHealth() - hOut) < 0.01f, "Eye of the Storm strikes at 8 blocks, not at 14 (" + hIn + " -> " + zIn.getHealth() + ", " + zOut.getHealth() + ")");
        for (int i = 0; i < 20; ++i) {
            Forms.tickPets(r.w);
        }
        r.check(zSpi.getHealth() < hSpi || zSpi.isPotionActive(MobEffects.POISON), "spiderlings run at enemies and burst with poison (" + hSpi + " -> " + zSpi.getHealth() + ")");
        for (Forms.Pet p : Forms.PETS) {
            p.until = 0L;
        }
        Forms.tickPets(r.w);
        r.check(Forms.PETS.isEmpty(), "pets vanish when their time is up");
    }

    static void later(ClanSelfTest.Run r) {
        for (Object o : Forms.EXTRA) {
            if (o instanceof ClanSelfTest.TP && Forms.form((ClanSelfTest.TP)o) >= 0) {
                Forms.revert((ClanSelfTest.TP)o, false, true);
            }
        }
        for (Entity e : spawned) {
            e.setDead();
        }
        spawned.clear();
        Forms.EXTRA.clear();
        r.check(Forms.form(sh) == -1, "self-test players are back to human");
    }
}
