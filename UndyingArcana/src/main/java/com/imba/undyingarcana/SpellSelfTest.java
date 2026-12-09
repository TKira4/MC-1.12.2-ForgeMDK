package com.imba.undyingarcana;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Self test for the 0.8.0 spell foundation (A) and element mastery (B): caps, costs, reactions, variety, XP, branches, Ultimates. */
final class SpellSelfTest {
    private static final Logger LOG = LogManager.getLogger("UA-SpellSelfTest");
    static final int FIRE = 0, ICE = 1, LIGHTNING = 2, WIND = 3, EARTH = 4, SHADOW = 5, HOLY = 6, POISON = 7;
    static final SkillCatalog.Info INFO = new SkillCatalog.Info("undyingarcana:grimoire", "wand_grimoire", "legend", "");

    // state carried to the later steps
    static ClanSelfTest.TP varP;
    static ClanSelfTest.TP measurer;
    static long measureT0;
    static int measureXp = -1;
    static EntityUAZombie windZ;
    static Vec3d windAt;
    static final List<EntityUAZombie> ultZ = new ArrayList<>();
    static final List<Float> ultHp = new ArrayList<>();
    static int ultEl = -1;

    private SpellSelfTest() {
    }

    // ------------------------------------------------------------ helpers

    static ClanSelfTest.TP mage(ClanSelfTest.Run r, String name, BlockPos at, boolean creative, ItemStack held) {
        ClanSelfTest.TP p = WeaponSelfTest.fighter(r, name, at, held);
        if (creative) {
            p.interactionManager.setGameType(GameType.CREATIVE);
        }
        Magic.magicData(p).setBoolean("bound", true);
        return p;
    }

    static ClanSelfTest.TP mage(ClanSelfTest.Run r, String name, BlockPos at, boolean creative) {
        return mage(r, name, at, creative, ItemStack.EMPTY);
    }

    /** Learns the elements into slots 0, 1, 2... through the real network op. */
    static void learn(ClanSelfTest.TP p, int... els) {
        int slot = 0;
        for (int e : els) {
            while (slot < 8 && Magic.element(p, slot) >= 0) {
                ++slot;
            }
            SkillNet.dispatchAct(p, 2, slot, String.valueOf(e));
        }
    }

    static int[] arr(ClanSelfTest.TP p, String key) {
        int[] a = Magic.magicData(p).getIntArray(key);
        return a.length >= 8 ? a : new int[8];
    }

    static void setXp(ClanSelfTest.TP p, int el, int xp) {
        int[] a = arr(p, "em");
        a[el] = xp * 10;
        Magic.magicData(p).setIntArray("em", a);
    }

    static void setLevel(ClanSelfTest.TP p, int el, int lv) {
        setXp(p, el, ElementMastery.curve()[lv - 1]);
    }

    /** Leaves exactly one branch picked (or none with choice 0) across all elements. */
    static void onlyPick(ClanSelfTest.TP p, int el, int tier, int choice) {
        int[] t = new int[8];
        if (el >= 0) {
            t[el] = choice << tier * 2;
        }
        Magic.magicData(p).setIntArray("et", t);
    }

    static SkillCtx ctx(ClanSelfTest.TP p, int el, int castId) {
        SkillCtx c = new SkillCtx(p, INFO, 0);
        c.name = Magic.ELEMENT_NAME[el] + " Test";
        c.element = Magic.ELEMENT[el];
        c.status = Magic.ELEMENT[el];
        c.el = Magic.ELEMENT_FX[el];
        c.magic = true;
        c.tierDmg = 1.0f;
        c.elId = el;
        c.castId = castId;
        return c;
    }

    static EntityUAZombie zombie(ClanSelfTest.Run r, double x, double y, double z) {
        EntityUAZombie e = new EntityUAZombie(r.w);
        e.setup(ZType.BRUTE, 0, false, false);
        e.setLocationAndAngles(x, y, z, 90.0f, 0.0f);
        e.setNoAI(true);
        r.w.spawnEntity(e);
        return e;
    }

    static EntityUAZombie zombie(ClanSelfTest.Run r, ClanSelfTest.TP p, double dx, double dz) {
        return zombie(r, p.posX + dx, p.posY, p.posZ + dz);
    }

    /** A spell graph: the first template with its main shape set. */
    static SpellGraph spell(int shape, int el, int power) {
        SpellGraph g = SpellGraph.template(0);
        g.name = "Test " + Magic.SHAPE[shape];
        SpellGraph.Node m = g.mainShape();
        m.p[0] = shape;
        m.p[1] = el;
        m.p[2] = -1;
        m.p[3] = power;
        return g;
    }

    static SpellGraph.Node event(SpellGraph g) {
        for (SpellGraph.Node n : g.nodes) {
            if (n.type == SpellGraph.ON_CAST) {
                return n;
            }
        }
        return null;
    }

    static boolean near(float a, float b, float tol) {
        return Math.abs(a - b) <= tol;
    }

    static Vec3d mid(EntityLivingBase t) {
        return new Vec3d(t.posX, t.posY + t.height * 0.5, t.posZ);
    }

    // ------------------------------------------------------------ main step

    static void run(ClanSelfTest.Run r) {
        foundation(r);
        mastery(r);
        branches(r);
        smoke(r);
        startMeasure(r);
    }

    static void foundation(ClanSelfTest.Run r) {
        BlockPos A = r.s.add(-22, 0, -24);
        // A1: op 25 ends the spell pose only; reach attacks moved to op 28
        ClanSelfTest.TP sp = WeaponSelfTest.fighter(r, "SpSpear", A, WeaponSelfTest.arm("spear", "iron"));
        EntityUAZombie zr = WeaponSelfTest.dummy(r, sp, 4.2);
        float h0 = zr.getHealth();
        sp.charged();
        SkillNet.dispatchAct(sp, 25, 0, "");
        boolean untouched = zr.getHealth() == h0;
        sp.charged();
        SkillNet.dispatchAct(sp, 28, 0, String.valueOf(zr.getEntityId()));
        r.check(untouched && zr.getHealth() < h0, "op 25 no longer swings; op 28 is the reach attack (" + h0 + " -> " + zr.getHealth() + ")");
        zr.setDead();
        // A2: power cap
        ClanSelfTest.TP nov = mage(r, "SpNovice", A.add(0, 0, 3), false);
        r.check(Magic.powerCap(nov) == 20, "power cap at Magic 0 is 20 (" + Magic.powerCap(nov) + ")");
        learn(nov, FIRE);
        Magic.saveGraph(nov, 0, spell(0, FIRE, 999).toNBT());
        SpellGraph.Node mn = Magic.graph(nov, 0).mainShape();
        r.check(mn != null && mn.p[3] == 20, "a power 999 spell is saved at the cap (" + (mn == null ? "not saved" : mn.p[3]) + ")");
        // A3: power cost is linear
        int c20 = spell(0, FIRE, 20).cost();
        int c45 = spell(0, FIRE, 45).cost();
        int c70 = spell(0, FIRE, 70).cost();
        r.check(c70 > c45 && Math.abs((c70 - c45) - (c45 - c20)) <= 1, "power cost grows linearly (" + c20 + " / " + c45 + " / " + c70 + ")");
        // A4: charging 4 rings costs exactly twice the mana
        ClanSelfTest.TP rc = mage(r, "SpRings", A.add(0, 0, 6), false);
        WeaponDps.stats(rc, 30, WeaponDps.MAG, WeaponDps.WPN);
        learn(rc, FIRE);
        SpellGraph gr = spell(0, FIRE, 20);
        event(gr).p[0] = 5;
        Magic.saveGraph(rc, 0, gr.toNBT());
        Power.setMana(rc, Power.maxMana(rc));
        float m1 = Power.mana(rc);
        Magic.cast(rc, 0, 0);
        float instant = m1 - Power.mana(rc);
        Magic.resetCooldowns(rc);
        Magic.magicData(rc).setLong("last_cast", 0L);
        Power.setMana(rc, Power.maxMana(rc));
        m1 = Power.mana(rc);
        Magic.cast(rc, 0, 4 * Relics.ringTicks(rc));
        float charged = m1 - Power.mana(rc);
        r.check(instant > 0.0f && near(charged / instant, 2.0f, 0.15f), "4 rings cost x2 mana (" + instant + " -> " + charged + ")");
        // A5: the second element of one cast does not react with the first; another cast does
        ClanSelfTest.TP re = mage(r, "SpReact", A.add(0, 0, 10), true);
        EntityUAZombie zx = zombie(r, re, 3.0, 0.0);
        SkillStatus.addStatus(ctx(re, FIRE, 501), zx, 4.0f);
        float hb = zx.getHealth();
        SkillStatus.addStatus(ctx(re, ICE, 501), zx, 4.0f);
        float same = zx.getHealth();
        SkillStatus.addStatus(ctx(re, ICE, 502), zx, 4.0f);
        r.check(same == hb && zx.getHealth() < same, "Steam needs a second cast (same cast " + hb + " -> " + same + ", next cast -> " + zx.getHealth() + ")");
        EntityUAZombie zw = zombie(r, re, 3.0, 3.0);
        SkillStatus.addStatus(ctx(re, FIRE, 503), zw, 4.0f);
        float hw = zw.getHealth();
        SkillStatus.addStatus(ctx(re, ICE, 0), zw, 4.0f);
        r.check(zw.getHealth() < hw, "weapon hits (cast id 0) still react (" + hw + " -> " + zw.getHealth() + ")");
        zx.setDead();
        zw.setDead();
        // A6: Ultimate base by role
        r.check(SpellUltimate.ULT_BASE[0] > SpellUltimate.ULT_BASE[14] && SpellUltimate.ULT_BASE[2] > SpellUltimate.ULT_BASE[3],
                "Ultimate base: single target (Bolt " + SpellUltimate.ULT_BASE[0] + ") above area (Meteor " + SpellUltimate.ULT_BASE[14] + ")");
        // A7: On Parry spells cost half mana
        ClanSelfTest.TP pp = mage(r, "SpParry", A.add(0, 0, 14), false);
        WeaponDps.stats(pp, 30, WeaponDps.MAG, WeaponDps.WPN);
        learn(pp, FIRE);
        SpellGraph gp = spell(0, FIRE, 20);
        for (int i = 0; i < gp.nodes.size(); ++i) {
            SpellGraph.Node n = gp.nodes.get(i);
            if (n.type != SpellGraph.ON_CAST) continue;
            gp.nodes.set(i, new SpellGraph.Node(SpellGraph.ON_PARRY, n.x, n.y));
        }
        Magic.saveGraph(pp, 0, gp.toNBT());
        EntityUAZombie zp = zombie(r, pp, 2.0, 0.0);
        Power.setMana(pp, Power.maxMana(pp));
        float mp0 = Power.mana(pp);
        boolean fired = SpellVM.onParry(pp, zp);
        r.check(fired && Power.mana(pp) < mp0, "On Parry spells now cost mana (" + mp0 + " -> " + Power.mana(pp) + ", fired " + fired + ")");
        zp.setDead();
        // A8: variety
        ClanSelfTest.TP vp = mage(r, "SpVariety", A.add(0, 0, 18), true);
        float v1 = SpellHit.variety(vp, 0, FIRE);
        float v2 = SpellHit.variety(vp, 1, FIRE);
        float v3 = SpellHit.variety(vp, 2, ICE);
        float last = 0.0f;
        for (int i = 0; i < 5; ++i) {
            last = SpellHit.variety(vp, 2, ICE);
        }
        r.check(v1 == 1.0f && near(v2, 1.06f, 0.001f) && near(v3, 1.12f, 0.001f), "variety: 3 different spells -> 1.00 / 1.06 / 1.12 (" + v1 + " / " + v2 + " / " + v3 + ")");
        r.check(near(last, 0.68f, 0.001f) && SpellHit.percent(vp) == -32, "variety: spamming one spell bottoms out at 0.68 (" + last + ", HUD " + SpellHit.percent(vp) + "%)");
        varP = vp;
    }

    static void mastery(ClanSelfTest.Run r) {
        BlockPos B = r.s.add(-12, 0, -24);
        // B1: all 8 elements, free and permanent
        ClanSelfTest.TP lp = mage(r, "SpLearner", B, false);
        for (int s = 0; s < 8; ++s) {
            SkillNet.dispatchAct(lp, 2, s, String.valueOf(7 - s));
        }
        int known = 0;
        for (int e = 0; e < 8; ++e) {
            known += Magic.slotOf(lp, e) >= 0 ? 1 : 0;
        }
        r.check(Magic.slots(lp) == 8 && known == 8, "Magic 0 can learn all 8 elements (" + known + ")");
        SkillNet.dispatchAct(lp, 2, 0, "3");
        r.check(Magic.element(lp, 0) == 7, "learned elements can't be overwritten (slot 1 = " + Magic.element(lp, 0) + ")");
        // B2: XP from real damage to mobs only
        ClanSelfTest.TP xp = mage(r, "SpXp", B.add(0, 0, 4), true);
        learn(xp, FIRE, ICE);
        EntityUAZombie zx = zombie(r, xp, 3.0, 0.0);
        float hb = zx.getHealth();
        SkillShapes.damage(ctx(xp, FIRE, 0), zx, 6.0f, SkillShapes.hit().noStatus().noFx());
        float lost = hb - zx.getHealth();
        int got = ElementMastery.xp(xp, FIRE);
        r.check(lost > 0.0f && Math.abs((float)got - lost) <= 1.0f && ElementMastery.xp(xp, ICE) == 0, "fire damage gives fire XP (" + lost + " dealt -> " + got + " XP)");
        zx.setHealth(2.0f);
        SkillShapes.damage(ctx(xp, FIRE, 0), zx, 40.0f, SkillShapes.hit().noStatus().noFx());
        int over = ElementMastery.xp(xp, FIRE) - got;
        r.check(over >= 1 && over <= 3, "overkill counts only the HP left (" + over + " XP from a 2 HP kill)");
        EntityArmorStand st = new EntityArmorStand(r.w, xp.posX - 3.0, xp.posY, xp.posZ);
        r.w.spawnEntity(st);
        int before = ElementMastery.xp(xp, ICE);
        SkillShapes.damage(ctx(xp, ICE, 0), st, 1.0f, SkillShapes.hit().noStatus().noFx());
        r.check(ElementMastery.xp(xp, ICE) == before, "hitting an armor stand gives no XP");
        st.setDead();
        // levels and bonuses
        int[] cv = ElementMastery.curve();
        setXp(xp, FIRE, cv[2]);
        int lv3 = ElementMastery.level(xp, FIRE);
        setXp(xp, FIRE, cv[2] - 1);
        int lv2 = ElementMastery.level(xp, FIRE);
        r.check(lv3 == 3 && lv2 == 2, "level from XP: " + cv[2] + " -> Lv " + lv3 + ", one less -> Lv " + lv2);
        setLevel(xp, FIRE, 10);
        float d10 = ElementMastery.dmgMult(xp, FIRE);
        float c10 = ElementMastery.costMult(xp, FIRE);
        r.check(near(d10, 1.27f, 0.01f) && near(c10, 0.865f, 0.01f) && ElementMastery.dmgMult(xp, ICE) == 1.0f,
                "Lv 10 fire: x" + d10 + " damage, x" + c10 + " mana; ice untouched");
        // XP levels up through addXp
        setXp(xp, ICE, cv[1] - 1);
        ElementMastery.addXp(xp, ICE, 5.0f);
        r.check(ElementMastery.level(xp, ICE) == 2, "gaining XP past a threshold levels up (ice Lv " + ElementMastery.level(xp, ICE) + ")");
        // B3: picking and resetting branches
        ClanSelfTest.TP pk = mage(r, "SpPicker", B.add(0, 0, 8), false);
        learn(pk, FIRE);
        SkillNet.dispatchAct(pk, 30, FIRE * 16 + 0 * 4 + 1, "");
        boolean early = ElementMastery.pick(pk, FIRE, 0) == 0;
        setLevel(pk, FIRE, 3);
        SkillNet.dispatchAct(pk, 30, FIRE * 16 + 0 * 4 + 1, "");
        boolean picked = ElementMastery.pick(pk, FIRE, 0) == 1;
        SkillNet.dispatchAct(pk, 30, FIRE * 16 + 0 * 4 + 2, "");
        boolean kept = ElementMastery.pick(pk, FIRE, 0) == 1;
        SkillNet.dispatchAct(pk, 30, FIRE * 16 + 1 * 4 + 1, "");
        boolean tier2Locked = ElementMastery.pick(pk, FIRE, 1) == 0;
        r.check(early && picked && kept && tier2Locked, "branches: locked below Lv 3, picked at Lv 3, can't re-pick, Lv 6 tier stays locked ("
                + early + "/" + picked + "/" + kept + "/" + tier2Locked + ")");
        Coins.add(pk, 1000);
        int coins = Coins.count(pk);
        SkillNet.dispatchAct(pk, 31, FIRE, "");
        r.check(ElementMastery.pick(pk, FIRE, 0) == 0 && Coins.count(pk) == coins - 150 && ElementMastery.xp(pk, FIRE) == cv[2],
                "reset costs 150 coins per branch and keeps XP (" + coins + " -> " + Coins.count(pk) + ")");
        // the table
        int named = 0;
        for (int e = 0; e < 8; ++e) {
            for (int t = 0; t < 3; ++t) {
                for (int c = 1; c <= 3; ++c) {
                    ElementPerks.Perk k = ElementPerks.get(e, t, c);
                    named += k != null && !k.name.isEmpty() && !k.desc.isEmpty() ? 1 : 0;
                }
            }
        }
        r.check(named == 72, "72 branches, each with a name and text (" + named + ")");
        // B4: element Ultimate needs Lv 10 in the main element
        setLevel(pk, FIRE, 9);
        int at9 = SpellUltimate.ultElement(pk, FIRE);
        setLevel(pk, FIRE, 10);
        r.check(at9 == -1 && SpellUltimate.ultElement(pk, FIRE) == FIRE && SpellUltimate.ultElement(pk, ICE) == -1,
                "element Ultimate only at Lv 10 of the main element");
    }

    static ClanSelfTest.TP perker(ClanSelfTest.Run r, String name, BlockPos at, int el, int tier, int choice, boolean creative) {
        ClanSelfTest.TP p = mage(r, name, at, creative);
        learn(p, el);
        setLevel(p, el, 10);
        onlyPick(p, el, tier, choice);
        return p;
    }

    static void branches(ClanSelfTest.Run r) {
        BlockPos C = r.s.add(-2, 0, -24);
        // Fire: Embers sends 5 bolts out of an impact
        ClanSelfTest.TP fp = perker(r, "SpEmbers", C, FIRE, 2, 1, true);
        int b0 = WeaponSelfTest.bolts(r);
        ElementPerks.onImpact(ctx(fp, FIRE, 0), new Vec3d(fp.posX + 3.0, fp.posY, fp.posZ), 3.0, 10.0f);
        r.check(WeaponSelfTest.bolts(r) - b0 == 5, "Fire Embers: 5 ember bolts (" + (WeaponSelfTest.bolts(r) - b0) + ")");
        // ...and an ice spell ignores the caster's fire branches
        onlyPick(fp, FIRE, 0, 2);
        learn(fp, ICE);
        EntityUAZombie zb = zombie(r, fp, 3.0, 3.0);
        zb.setFire(5);
        float fireM = ElementPerks.preHit(ctx(fp, FIRE, 0), zb);
        fireM = ElementPerks.preHit(ctx(fp, FIRE, 0), zb);
        float iceM = ElementPerks.preHit(ctx(fp, ICE, 0), zb);
        r.check(fireM > 1.0f && iceM == 1.0f, "Burn stacks boost fire hits (x" + fireM + ") but not ice hits (x" + iceM + ")");
        zb.setDead();
        // Ice: Shatter x1.8
        ClanSelfTest.TP ip = perker(r, "SpShatter", C.add(0, 0, 4), ICE, 1, 1, true);
        float sh = ElementPerks.shatterMult(ctx(ip, ICE, 0));
        onlyPick(ip, -1, 0, 0);
        r.check(near(sh, 1.8f, 0.001f) && near(ElementPerks.shatterMult(ctx(ip, ICE, 0)), 1.5f, 0.001f), "Ice Shatter: x1.8 instead of x1.5");
        // Lightning: one more arc target
        ClanSelfTest.TP lp = perker(r, "SpArc", C.add(0, 0, 8), LIGHTNING, 0, 1, true);
        int cap = ElementPerks.arcCap(ctx(lp, LIGHTNING, 0));
        onlyPick(lp, -1, 0, 0);
        r.check(cap == 3 && ElementPerks.arcCap(ctx(lp, LIGHTNING, 0)) == 2, "Lightning Extra Link: arcs reach 3 targets (" + cap + ")");
        // Earth: Pillar throws mobs up
        ClanSelfTest.TP ep = perker(r, "SpPillar", C.add(10, 0, 0), EARTH, 2, 1, true);
        EntityUAZombie ze = zombie(r, ep, 3.0, 0.0);
        ElementPerks.onImpact(ctx(ep, EARTH, 0), mid(ze), 2.0, 5.0f);
        r.check(ze.motionY > 0.5, "Earth Pillar: launches the target (motionY " + ze.motionY + ")");
        ze.setDead();
        // Shadow: Harvest gives mana on a kill
        ClanSelfTest.TP hp = perker(r, "SpHarvest", C.add(10, 0, 4), SHADOW, 2, 2, false);
        WeaponDps.stats(hp, 30, WeaponDps.MAG, WeaponDps.WPN);
        Power.setMana(hp, 0.0f);
        EntityUAZombie zh = zombie(r, hp, 3.0, 0.0);
        zh.setHealth(1.0f);
        SkillShapes.damage(ctx(hp, SHADOW, 0), zh, 30.0f, SkillShapes.hit().noStatus().noFx());
        r.check(zh.getHealth() <= 0.0f && Power.mana(hp) > 0.0f, "Shadow Harvest: a kill restores mana (" + Power.mana(hp) + " / " + Power.maxMana(hp) + ")");
        // Holy: Judgement +40% on a target at 20% HP
        ClanSelfTest.TP jp = perker(r, "SpJudge", C.add(10, 0, 8), HOLY, 2, 2, true);
        EntityUAZombie zj = zombie(r, jp, 3.0, 0.0);
        zj.setHealth(zj.getMaxHealth() * 0.2f);
        float jm = ElementPerks.preHit(ctx(jp, HOLY, 0), zj);
        r.check(near(jm, 1.4f, 0.02f), "Holy Judgement: x" + jm + " on a target at 20% HP");
        zj.setDead();
        // Poison: Contagion spreads to 3 mobs on death (UA zombies are undead but take Poison)
        ClanSelfTest.TP cp = perker(r, "SpContagion", C.add(20, 0, 0), POISON, 1, 1, true);
        EntityUAZombie dead = zombie(r, cp, 3.0, 0.0);
        List<EntityUAZombie> near = new ArrayList<>();
        for (int i = 0; i < 3; ++i) {
            near.add(zombie(r, cp, 4.5, -1.5 + 1.5 * i));
        }
        // clear any other mob near the spot (world animals, leftovers of other checks): the spread picks the nearest
        for (EntityLivingBase o : r.w.getEntitiesWithinAABB(EntityLivingBase.class, dead.getEntityBoundingBox().grow(8.0),
                o -> !(o instanceof net.minecraft.entity.player.EntityPlayer) && o != dead && !near.contains(o))) {
            o.setDead();
        }
        dead.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 0));
        boolean undeadPoison = dead.isPotionActive(MobEffects.POISON);
        dead.setHealth(1.0f);
        SkillShapes.damage(ctx(cp, POISON, 0), dead, 30.0f, SkillShapes.hit().noStatus().noFx());
        int spread = 0;
        for (EntityUAZombie z : near) {
            spread += z.isPotionActive(MobEffects.POISON) ? 1 : 0;
            z.setDead();
        }
        r.check(undeadPoison && spread == 3, "Poison Contagion: poison spreads to 3 mobs (" + spread + ", undead poisoned " + undeadPoison + ")");
        // Wind: Vortex pulls toward the impact (checked later)
        ClanSelfTest.TP wp = perker(r, "SpVortex", C.add(20, 0, 6), WIND, 1, 1, true);
        windZ = zombie(r, wp, 5.0, 0.0);
        windAt = new Vec3d(wp.posX + 2.0, wp.posY, wp.posZ);
        ElementPerks.onImpact(ctx(wp, WIND, 0), windAt, 2.0, 2.0f);
    }

    /** Every one of the 72 branches, alone, through every hook: no errors, and the target still takes damage. */
    static void smoke(ClanSelfTest.Run r) {
        BlockPos S = r.s.add(-22, 0, 22);
        ClanSelfTest.TP sm = mage(r, "SpSmoke", S, true);
        learn(sm, 0, 1, 2, 3, 4, 5, 6, 7);
        for (int e = 0; e < 8; ++e) {
            setLevel(sm, e, 10);
        }
        SpellGraph g = spell(0, FIRE, 20);
        double[][] spots = {{3.0, 0.0}, {3.0, 1.5}, {4.5, -1.5}};
        EntityUAZombie[] zs = new EntityUAZombie[3];
        int crashes = 0;
        int numb = 0;
        String first = "";
        int id = 1000;
        for (int el = 0; el < 8; ++el) {
            for (int tier = 0; tier < 3; ++tier) {
                for (int choice = 1; choice <= 3; ++choice) {
                    onlyPick(sm, el, tier, choice);
                    for (int i = 0; i < 3; ++i) {
                        if (zs[i] == null || zs[i].isDead || zs[i].getHealth() <= 0.0f) {
                            zs[i] = zombie(r, sm, spots[i][0], spots[i][1]);
                        }
                        zs[i].setHealth(zs[i].getMaxHealth());
                        zs[i].clearActivePotions();
                        zs[i].extinguish();
                    }
                    String what = Magic.ELEMENT_NAME[el] + " " + ElementPerks.get(el, tier, choice).name;
                    try {
                        SkillCtx c = ctx(sm, el, ++id);
                        EntityUAZombie t = zs[0];
                        float before = t.getHealth();
                        float m = ElementPerks.preHit(c, t);
                        SkillShapes.damage(c, t, 4.0f * m, SkillShapes.hit());
                        ElementPerks.onHit(c, t, 4.0f);
                        if (!(t.getHealth() < before)) {
                            ++numb;
                            LOG.warn("branch " + what + ": target took no damage");
                        }
                        ElementPerks.onImpact(c, mid(t), 3.0, 4.0f);
                        EntitySkillBolt b = new EntitySkillBolt(c, "spell", 0, 0.3f, sm.posX, sm.posY + 1.5, sm.posZ, new Vec3d(0.8, 0.0, 0.0));
                        b.damage = 2.0f;
                        b.maxLife = 20;
                        ElementPerks.extraBounces(c);
                        ElementPerks.onBolt(c, b);
                        r.w.spawnEntity(b);
                        ElementPerks.onCast(sm, el, 0, g, 1.0f, 0);
                        ElementPerks.chillScale(c);
                        ElementPerks.freezeTicks(c);
                        ElementPerks.shatterMult(c);
                        ElementPerks.arcCap(c);
                        ElementPerks.arcMult(c);
                        ElementPerks.poisonAmp(c, t);
                        ElementPerks.toxicMult(c);
                        ElementPerks.resistKept(c);
                        ElementPerks.onFreeze(c, zs[1]);
                        ElementPerks.onShatter(c, zs[1]);
                        ElementPerks.onOverload(c, zs[1], 3.0f);
                        // a kill, for the on-death branches
                        zs[2].addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 0));
                        zs[2].setFire(3);
                        zs[2].setHealth(1.0f);
                        SkillShapes.damage(c, zs[2], 20.0f, SkillShapes.hit().noStatus().noFx());
                    } catch (Throwable x) {
                        ++crashes;
                        LOG.error("branch " + what + " crashed", x);
                        if (first.isEmpty()) {
                            first = " first: " + what + " " + x;
                        }
                    }
                }
            }
        }
        onlyPick(sm, -1, 0, 0);
        r.check(crashes == 0, "all 72 branches run through every hook without errors" + first);
        r.check(numb == 0, "every branch still hurts its target (" + numb + " numb)");
    }

    /** A Soul L30 caster with a wand fires a capped Bolt for 10 s at one target: real XP per second. */
    static void startMeasure(ClanSelfTest.Run r) {
        BlockPos M = r.s.add(10, 0, 24);
        ClanSelfTest.TP p = mage(r, "SpMeasure", M, true, WeaponDps.weapon("m_wand", 3));
        WeaponDps.stats(p, 30, WeaponDps.MAG, WeaponDps.WPN);
        learn(p, FIRE);
        Magic.saveGraph(p, 0, spell(0, FIRE, Magic.powerCap(p)).toNBT());
        EntityUAZombie[] z = {zombie(r, p, 6.0, 0.0)};
        measurer = p;
        measureXp = -1;
        SkillServer.repeat(0, 2, 100, k -> {
            if (z[0].isDead || z[0].getHealth() <= 0.0f) {
                z[0] = zombie(r, p, 6.0, 0.0);
            }
            z[0].setHealth(z[0].getMaxHealth());
            Magic.cast(p, 0);
            if (k == 99) {
                measureXp = ElementMastery.xp(p, FIRE);
                z[0].setDead();
            }
        });
    }

    // ------------------------------------------------------------ later steps

    /** Element Ultimate k: checks the previous one hurt its targets, then fires this one. */
    static void ult(ClanSelfTest.Run r, int k) {
        checkUlt(r);
        checkWind(r);
        BlockPos U = r.s.add(18, 0, -24);
        ClanSelfTest.TP p = mage(r, "SpUlt" + k, U, true);
        learn(p, k);
        setLevel(p, k, 10);
        Vec3d at = new Vec3d(p.posX + 4.0, p.posY, p.posZ);
        ultZ.clear();
        ultHp.clear();
        double[][] spots = {{4.0, 0.0}, {4.0, 2.0}, {3.0, -2.0}};
        for (double[] s : spots) {
            EntityUAZombie z = zombie(r, p, s[0], s[1]);
            ultZ.add(z);
            ultHp.add(z.getHealth());
        }
        ultEl = k;
        SpellUltimate.elemental(k, ctx(p, k, 9000 + k), at, 3.0, 20.0f);
    }

    static void checkUlt(ClanSelfTest.Run r) {
        if (ultEl < 0) {
            return;
        }
        int hurt = 0;
        for (int i = 0; i < ultZ.size(); ++i) {
            EntityUAZombie z = ultZ.get(i);
            hurt += z.isDead || z.getHealth() < ultHp.get(i) ? 1 : 0;
            z.setDead();
        }
        r.check(hurt >= 2, "Ultimate " + ElementPerks.ULT_NAME[ultEl] + " hurts the pack (" + hurt + "/3)");
        ultEl = -1;
    }

    static void later(ClanSelfTest.Run r) {
        checkUlt(r);
        // variety resets after 8 s
        if (varP != null) {
            r.check(SpellHit.percent(varP) == 0 && SpellHit.variety(varP, 2, ICE) == 1.0f, "variety resets after 8 s idle");
        }
        checkWind(r);
        // mastery speed
        if (measurer == null) {
            return;
        }
        laterMeasure(r);
    }

    /** Wind vortex pulled toward its center (NoAI mobs keep the pull as motion, fading 2% a tick). */
    static void checkWind(ClanSelfTest.Run r) {
        if (windZ != null) {
            double toward = (windAt.x - windZ.posX) * windZ.motionX + (windAt.z - windZ.posZ) * windZ.motionZ;
            r.check(toward > 0.0, "Wind Vortex pulls the mob toward the impact (" + String.format("%.3f", toward) + ")");
            windZ.setDead();
            windZ = null;
        }
    }

    static void laterMeasure(ClanSelfTest.Run r) {
        double secs = 10.0;
        int xp = Math.max(0, measureXp);
        double rate = xp / Math.max(1.0, secs);
        r.check(rate > 0.0, "real Bolt casts earn fire XP (" + xp + " in " + String.format("%.1f", secs) + " s)");
        int[] cv = ElementMastery.curve();
        List<String> out = new ArrayList<>();
        out.add("Element mastery speed (" + new java.util.Date() + ")");
        out.add("Measured: Soul L30 caster, Soul wand, a fire Bolt at its power cap (" + Magic.powerCap(measurer) + "), cast on cooldown at one target for "
                + String.format("%.1f", secs) + " s (variety penalty included).");
        out.add(String.format("XP per second while fighting: %.1f", rate));
        out.add("Play time assumes half of it is spent hitting mobs; an area spell hitting N mobs levels N times faster.");
        out.add(String.format("%-5s | %8s | %10s | %s", "Level", "XP", "play time", "target"));
        String[] target = {"", "", "~15 min", "", "", "~1.5 h", "", "", "", "~6 h"};
        for (int lv = 2; lv <= 10; ++lv) {
            double mins = cv[lv - 1] / (rate * 0.5) / 60.0;
            out.add(String.format("%-5d | %8d | %10s | %s", lv, cv[lv - 1], mins >= 90 ? String.format("%.1f h", mins / 60.0) : String.format("%.0f min", mins), target[lv - 1]));
        }
        try {
            Files.write(Paths.get("ua_mastery.txt"), out, StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOG.error("could not write ua_mastery.txt", e);
        }
        for (String l : out) {
            LOG.info(l);
        }
        measurer = null;
    }
}
