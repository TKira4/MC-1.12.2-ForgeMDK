package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;

/** Self test for 0.10.0 spell engraving: engraving rules, the swing shapes, self reactions, the finisher's spell, limits and trading. */
final class EngraveSelfTest {
    static final int FIRE = 0, ICE = 1;
    static final List<EntityUAZombie> zs = new ArrayList<>();
    static BlockPos P;
    static ClanSelfTest.TP met;
    static EntityUAZombie metZ;
    static float metHp;
    static int metMx;

    private EngraveSelfTest() {
    }

    static ClanSelfTest.TP mage(ClanSelfTest.Run r, String name, BlockPos at, ItemStack held, int level, int... els) {
        ClanSelfTest.TP p = SpellSelfTest.mage(r, name, at, false, held);
        p.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90.0f, 0.0f);
        p.rotationYawHead = -90.0f;
        WeaponDps.stats(p, level, WeaponDps.MAG, WeaponDps.WPN);
        SpellSelfTest.learn(p, els);
        Power.setMana(p, Power.maxMana(p));
        return p;
    }

    static EntityUAZombie z(ClanSelfTest.Run r, ClanSelfTest.TP p, double dx, double dz) {
        EntityUAZombie e = SpellSelfTest.zombie(r, p.posX + dx, p.posY, p.posZ + dz);
        zs.add(e);
        return e;
    }

    static float lost(EntityUAZombie e, float h0) {
        return h0 - e.getHealth();
    }

    static void ready(ClanSelfTest.TP p) {
        Engrave.st(p)[0] = -1000L;
        Power.setMana(p, Power.maxMana(p));
    }

    static boolean swing(ClanSelfTest.TP p, int step, boolean finisher) {
        ready(p);
        long[] s = Engrave.st(p);
        long before = s[0];
        SkillNet.dispatchAct(p, 29, step, String.valueOf(100 + (finisher ? 1000 : 0)));
        return s[0] != before;
    }

    static void engrave(ClanSelfTest.TP p, SpellGraph g) {
        Magic.saveGraph(p, 0, g.toNBT());
        Coins.add(p, 200);
        SkillNet.dispatchAct(p, 32, 0, "");
    }

    static void run(ClanSelfTest.Run r) {
        zs.clear();
        P = r.w.getTopSolidOrLiquidBlock(r.s.add(30, 0, -90));
        for (int dx = -6; dx <= 22; ++dx) {
            for (int dz = -6; dz <= 60; ++dz) {
                r.w.setBlockState(P.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy <= 6; ++dy) {
                    r.w.setBlockState(P.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        rules(r);
        shapes(r);
        limits(r);
        smoke(r);
    }

    static void rules(ClanSelfTest.Run r) {
        // E1: engrave slot 0 (Bolt Fire + Ice) on a longsword for 150 coins
        ClanSelfTest.TP p = mage(r, "EnSmith", P, WeaponSelfTest.arm("longsword", "iron"), 30, FIRE, ICE);
        SpellGraph g = SpellSelfTest.spell(0, FIRE, 20);
        g.mainShape().p[2] = ICE;
        engrave(p, g);
        ItemStack w = p.getHeldItemMainhand();
        net.minecraft.nbt.NBTTagCompound e = Engrave.data(w);
        r.check(e != null && e.getInteger("sh") == 0 && e.getInteger("el") == FIRE && e.getInteger("el2") == ICE && Coins.balance(p) == 50,
                "op 32 engraves Bolt (Fire + Ice) on a longsword for 150 coins (" + (e == null ? "none" : Engrave.describe(e)) + ", coins " + Coins.balance(p) + ")");
        r.check(e != null && SpellGraph.fromNBT(e.getCompoundTag("g")).mainShape().p[0] == 0 && "EnSmith".equals(e.getString("by")), "the engraving keeps a copy of the spell graph and the engraver");
        // E2: refusals
        ClanSelfTest.TP bow = mage(r, "EnArcher", P.add(0, 0, 3), new ItemStack(Items.BOW), 30, FIRE);
        engrave(bow, SpellSelfTest.spell(0, FIRE, 20));
        ClanSelfTest.TP poor = mage(r, "EnPoor", P.add(0, 0, 6), WeaponSelfTest.arm("longsword", "iron"), 30, FIRE);
        Magic.saveGraph(poor, 0, SpellSelfTest.spell(0, FIRE, 20).toNBT());
        SkillNet.dispatchAct(poor, 32, 0, "");
        SpellGraph restore = SpellSelfTest.spell(0, FIRE, 20);
        restore.nodes.add(new SpellGraph.Node(49, 0, 0));
        SpellGraph melee = SpellSelfTest.spell(0, FIRE, 20);
        for (int i = 0; i < melee.nodes.size(); ++i) {
            SpellGraph.Node n = melee.nodes.get(i);
            if (n.type != SpellGraph.ON_CAST) continue;
            melee.nodes.set(i, new SpellGraph.Node(SpellGraph.ON_MELEE, n.x, n.y));
        }
        r.check(Engrave.data(bow.getHeldItemMainhand()) == null && Engrave.data(poor.getHeldItemMainhand()) == null
                        && !Engrave.refusal(restore).isEmpty() && !Engrave.refusal(melee).isEmpty() && Engrave.refusal(g).isEmpty(),
                "engraving refused on a bow, without coins, with Restore Mana or an On Melee Hit trigger");
        // E3: erase
        ItemStack copy = w.copy();
        ClanSelfTest.TP er = mage(r, "EnEraser", P.add(0, 0, 9), copy, 30, FIRE);
        SkillNet.dispatchAct(er, 32, -1, "");
        r.check(Engrave.data(er.getHeldItemMainhand()) == null && Engrave.data(w) != null, "op 32 with -1 erases the engraving");
    }

    static void shapes(ClanSelfTest.Run r) {
        // S1: Blade step 0 = Slash: arc in front + crescent wave, nothing behind
        BlockPos a = P.add(0, 0, 14);
        ClanSelfTest.TP bl = mage(r, "EnBlade", a, WeaponSelfTest.arm("longsword", "iron"), 30, FIRE, ICE);
        engrave(bl, SpellSelfTest.spell(0, FIRE, 20));
        EntityUAZombie front = z(r, bl, 2.5, 0.5);
        EntityUAZombie wave = z(r, bl, 5.5, 0.0);
        EntityUAZombie back = z(r, bl, -2.5, 0.0);
        float hf = front.getHealth(), hw = wave.getHealth(), hb = back.getHealth();
        int[] em0 = SpellSelfTest.arr(bl, "em").clone();
        float m0 = Power.mana(bl);
        Engrave.st(bl)[0] = -1000L;
        SkillNet.dispatchAct(bl, 29, 0, "100");
        float spent = m0 - Power.mana(bl);
        int full = Magic.graphCost(bl, -1, SpellGraph.fromNBT(Engrave.data(bl.getHeldItemMainhand()).getCompoundTag("g")));
        r.check(lost(front, hf) > 0.0f && lost(wave, hw) > 0.0f && lost(back, hb) == 0.0f,
                "Slash: arc hits in front (" + lost(front, hf) + "), the wave hits at 5.5 blocks (" + lost(wave, hw) + "), nothing behind (" + lost(back, hb) + ")");
        r.check(spent > 0.0f && Math.abs(spent - Math.max(3, Math.round(full * 0.12f))) <= 1.0f && SpellSelfTest.arr(bl, "em")[FIRE] > em0[FIRE],
                "a swing costs 12% of the spell (" + spent + " of " + full + ") and gives Fire mastery XP");
        // S2: Fencer = Thrust: a ray 8 blocks long, nothing 3 blocks aside
        BlockPos b = P.add(0, 0, 20);
        ClanSelfTest.TP fe = mage(r, "EnFencer", b, WeaponSelfTest.arm("rapier", "iron"), 30, FIRE);
        engrave(fe, SpellSelfTest.spell(0, FIRE, 20));
        EntityUAZombie far = z(r, fe, 7.0, 0.0);
        EntityUAZombie side = z(r, fe, 4.0, 3.0);
        float hfar = far.getHealth(), hside = side.getHealth();
        swing(fe, 0, false);
        r.check(lost(far, hfar) > 0.0f && lost(side, hside) == 0.0f, "Thrust: the ray hits at 7 blocks (" + lost(far, hfar) + "), not 3 blocks aside (" + lost(side, hside) + ")");
        // S3: Heavy step 1 = Slam: blast 2 blocks ahead that lifts
        BlockPos c = P.add(0, 0, 26);
        ClanSelfTest.TP hv = mage(r, "EnHeavy", c, WeaponSelfTest.arm("claymore", "iron"), 30, FIRE);
        engrave(hv, SpellSelfTest.spell(0, FIRE, 20));
        EntityUAZombie slam = z(r, hv, 2.5, 1.0);
        float hs = slam.getHealth();
        swing(hv, 1, false);
        boolean air = slam.getTags().stream().anyMatch(tg -> tg.startsWith("za_air_"));
        r.check(lost(slam, hs) > 0.0f && air, "Slam: blast ahead hurts and lifts (" + lost(slam, hs) + ", airborne " + air + ")");
        // S4: Spin: a nova on all four sides
        BlockPos d = P.add(0, 0, 32);
        ClanSelfTest.TP sp = mage(r, "EnSpinner", d, WeaponSelfTest.arm("longsword", "iron"), 30, FIRE);
        EntityUAZombie[] four = new EntityUAZombie[]{z(r, sp, 2.5, 0.0), z(r, sp, -2.5, 0.0), z(r, sp, 0.0, 2.5), z(r, sp, 0.0, -2.5)};
        float[] h4 = new float[4];
        for (int i = 0; i < 4; ++i) {
            h4[i] = four[i].getHealth();
        }
        Engrave.swing(sp, SpellGraph.shapeSpell(SpellSelfTest.spell(0, FIRE, 20).mainShape()), FIRE, Engrave.SPIN, false);
        int hit = 0;
        for (int i = 0; i < 4; ++i) {
            hit += lost(four[i], h4[i]) > 0.0f ? 1 : 0;
        }
        r.check(hit == 4, "Spin: the nova hits all 4 sides (" + hit + "/4)");
        // S5: two elements alternate, so the combo reacts with itself (Fire thrust, then Ice slash -> Steam)
        BlockPos e = P.add(0, 0, 38);
        ClanSelfTest.TP du = mage(r, "EnDuo", e, WeaponSelfTest.arm("longsword", "iron"), 30, FIRE, ICE);
        SpellGraph fi = SpellSelfTest.spell(0, FIRE, 20);
        fi.mainShape().p[2] = ICE;
        engrave(du, fi);
        Engrave.st(du)[1] = 0L;
        EntityUAZombie za = z(r, du, 3.0, 0.0);
        EntityUAZombie zb = z(r, du, 1.5, 2.6);
        swing(du, 2, false);
        float ha = za.getHealth(), hbb = zb.getHealth();
        boolean onlyA = zb.getHealth() == zb.getMaxHealth() && za.getHealth() < za.getMaxHealth();
        long now = r.w.getTotalWorldTime();
        boolean charred = SkillStatus.d(za).getLong("za_st_char") > now;
        swing(du, 0, false);
        float la = lost(za, ha), lb = lost(zb, hbb);
        // Steam consumes the Fire status; an Ice hit without a reaction would leave it
        boolean steam = charred && SkillStatus.d(za).getLong("za_st_char") == 0L;
        r.check(onlyA && steam && lb > 0.0f, "Fire thrust then Ice slash set off Steam on the same foe (onlyA " + onlyA + ", charred " + charred + ", consumed " + steam + "; " + la + " / " + lb + ")");
        // S6: the finisher releases the whole engraved spell (Meteor) at the strike point; no mx, own cooldown
        BlockPos f = P.add(0, 0, 46);
        met = mage(r, "EnMeteor", f, WeaponSelfTest.arm("longsword", "iron"), 30, FIRE);
        engrave(met, SpellSelfTest.spell(14, FIRE, 20));
        metZ = z(r, met, 3.0, 0.0);
        metHp = metZ.getHealth();
        metMx = Magic.magicData(met).getInteger("mx0");
        swing(met, 3, true);
        long cd = Magic.magicData(met).getLong("eng_cd");
        float m1 = Power.mana(met);
        Engrave.st(met)[0] = -1000L;
        SkillNet.dispatchAct(met, 29, 3, "1100");
        r.check(cd > r.w.getTotalWorldTime() && Magic.magicData(met).getLong("eng_cd") == cd && m1 - Power.mana(met) < Power.maxMana(met) * 0.5f,
                "the finisher sets its 3 s cooldown; a second finisher at once casts no spell");
        // S7: a traded weapon uses the new wielder's mana and stats
        ClanSelfTest.TP rich = mage(r, "EnStrong", P.add(14, 0, 42), WeaponSelfTest.arm("longsword", "iron"), 60, FIRE);
        engrave(rich, SpellSelfTest.spell(0, FIRE, 20));
        ClanSelfTest.TP weak = mage(r, "EnWeak", P.add(14, 0, 54), rich.getHeldItemMainhand().copy(), 1, FIRE);
        EntityUAZombie z1 = z(r, rich, 2.5, 0.0);
        EntityUAZombie z2 = z(r, weak, 2.5, 0.0);
        float h1 = z1.getHealth(), h2 = z2.getHealth();
        swing(rich, 0, false);
        float l1 = lost(z1, h1), l2a = lost(z2, h2);
        Power.setMana(rich, 0.0f);
        float wm = Power.mana(weak);
        Engrave.st(weak)[0] = -1000L;
        SkillNet.dispatchAct(weak, 29, 0, "100");
        float l2 = lost(z2, h2) - l2a;
        r.check(Power.mana(weak) < wm && Power.mana(rich) == 0.0f && l2a == 0.0f && l2 > 0.0f && l2 < l1,
                "a traded engraved sword uses the wielder's own mana and Magic (" + l2 + " vs " + l1 + ")");
    }

    static void limits(ClanSelfTest.Run r) {
        BlockPos a = P.add(14, 0, 14);
        ClanSelfTest.TP p = mage(r, "EnLimits", a, WeaponSelfTest.arm("longsword", "iron"), 30, FIRE);
        engrave(p, SpellSelfTest.spell(0, FIRE, 20));
        ready(p);
        long[] s = Engrave.st(p);
        SkillNet.dispatchAct(p, 29, 0, "100");
        long first = s[0];
        float m = Power.mana(p);
        boolean again = Engrave.onSwing(p, 1, 100);
        r.check(first == r.w.getTotalWorldTime() && !again && Power.mana(p) == m, "two swings in the same tick cast once");
        ready(p);
        boolean half = Engrave.onSwing(p, 0, 50);
        Power.setMana(p, 0.0f);
        boolean dry = Engrave.onSwing(p, 0, 100);
        r.check(!half && !dry && Power.mana(p) == 0.0f, "a half-charged swing or an empty mana pool casts nothing");
        ItemStack plain = WeaponSelfTest.arm("longsword", "iron");
        p.setHeldItem(EnumHand.MAIN_HAND, plain);
        ready(p);
        r.check(!Engrave.onSwing(p, 0, 100), "a weapon without an engraving casts nothing");
    }

    static void smoke(ClanSelfTest.Run r) {
        ClanSelfTest.TP p = mage(r, "EnSmoke", P.add(14, 0, 30), WeaponSelfTest.arm("longsword", "iron"), 30, 0, 1, 2, 3, 4, 5, 6, 7);
        int ok = 0;
        String err = "";
        try {
            for (int el = 0; el < 8; ++el) {
                Magic.Spell sp = SpellGraph.shapeSpell(SpellSelfTest.spell(0, el, 30).mainShape());
                for (int k = 0; k < Engrave.KIND.length; ++k) {
                    Engrave.swing(p, sp, el, k, k % 2 == 0);
                    ++ok;
                }
            }
            for (int sh = 0; sh < Magic.SHAPE.length; ++sh) {
                Power.setMana(p, Power.maxMana(p));
                Engrave.release(p, SpellSelfTest.spell(sh, sh % 8, 30));
                ++ok;
            }
        } catch (RuntimeException e) {
            err = e.toString();
        }
        int want = 8 * Engrave.KIND.length + Magic.SHAPE.length;
        r.check(ok == want && err.isEmpty(), "all 7 swing shapes x 8 elements and the finisher with all 17 shapes run without errors (" + ok + "/" + want + " " + err + ")");
        r.check(Engrave.hint(WeaponKit.BLADE, ItemStack.EMPTY).get(0).contains("Slash") && Engrave.hint(WeaponKit.FENCER, ItemStack.EMPTY).get(0).contains("Thrust"),
                "tooltip hint: " + Engrave.hint(WeaponKit.BLADE, ItemStack.EMPTY).get(0));
    }

    /** About 2 s later: the released Meteor has landed. */
    static void later(ClanSelfTest.Run r) {
        r.check(metZ != null && metZ.getHealth() < metHp && Magic.magicData(met).getInteger("mx0") == metMx,
                "the finisher released the engraved Meteor on the foe in front (" + metHp + " -> " + (metZ == null ? 0 : metZ.getHealth()) + "), slot mastery untouched");
        for (EntityUAZombie e : zs) {
            e.setDead();
        }
        for (EntityUAZombie e : r.w.getEntitiesWithinAABB(EntityUAZombie.class, new net.minecraft.util.math.AxisAlignedBB(P.add(-10, -3, -10), P.add(30, 8, 70)))) {
            e.setDead();
        }
        zs.clear();
    }
}
