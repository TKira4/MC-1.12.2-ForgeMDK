package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

/** Self test for 0.11.0 spell scrolls: writing, reading with frozen power, charges, ancient scrolls and the Spell Library. */
final class ScrollSelfTest {
    static final int FIRE = 0;
    static final List<EntityUAZombie> zs = new ArrayList<>();
    static final Map<UUID, ClanSelfTest.TP> ONLINE = new HashMap<>();
    static BlockPos P;
    static EntityUAZombie zA, zB, zC;
    static float hA, hB, hC;
    static ClanSelfTest.TP xpReader;
    static int xp0;
    static List<Integer> libIds = new ArrayList<>();

    private ScrollSelfTest() {
    }

    static ClanSelfTest.TP mage(ClanSelfTest.Run r, String name, BlockPos at, ItemStack held, int level, int... els) {
        ClanSelfTest.TP p = SpellSelfTest.mage(r, name, at, false, held);
        p.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90.0f, 0.0f);
        WeaponDps.stats(p, level, WeaponDps.MAG, WeaponDps.WPN);
        SpellSelfTest.learn(p, els);
        Power.setMana(p, Power.maxMana(p));
        ONLINE.put(p.getUniqueID(), p);
        return p;
    }

    /** A plain fighter: no Grimoire, no elements, no mana. */
    static ClanSelfTest.TP reader(ClanSelfTest.Run r, String name, BlockPos at, int level) {
        ClanSelfTest.TP p = WeaponSelfTest.fighter(r, name, at, ItemStack.EMPTY);
        p.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90.0f, 0.0f);
        WeaponDps.stats(p, level, WeaponDps.MAG, WeaponDps.WPN);
        Power.setMana(p, 0.0f);
        return p;
    }

    static EntityUAZombie z(ClanSelfTest.Run r, ClanSelfTest.TP p, double dx) {
        EntityUAZombie e = SpellSelfTest.zombie(r, p.posX + dx, p.posY, p.posZ);
        zs.add(e);
        return e;
    }

    static ItemStack found(ClanSelfTest.TP p) {
        for (ItemStack s : p.inventory.mainInventory) {
            if (s.getItem() == SpellScrolls.SPELL) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    static boolean read(ClanSelfTest.TP p, ItemStack s) {
        // a FakePlayer never ticks: run its item cooldowns out by hand (removeCooldown is client-only)
        for (int i = 0; i < 21; ++i) {
            p.getCooldownTracker().tick();
        }
        return SpellScrolls.use(p, s);
    }

    static ItemStack write(ClanSelfTest.Run r, String name, BlockPos at, int level, SpellGraph g) {
        ClanSelfTest.TP w = mage(r, name, at, new ItemStack(SpellScrolls.BLANK, 2), level, FIRE);
        Magic.saveGraph(w, 0, g.toNBT());
        Coins.add(w, 100);
        SkillNet.dispatchAct(w, 33, 0, "");
        return found(w);
    }

    static void run(ClanSelfTest.Run r) {
        zs.clear();
        ONLINE.clear();
        libIds.clear();
        P = r.w.getTopSolidOrLiquidBlock(r.s.add(70, 0, -90));
        for (int dx = -6; dx <= 34; ++dx) {
            for (int dz = -6; dz <= 48; ++dz) {
                r.w.setBlockState(P.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy <= 6; ++dy) {
                    r.w.setBlockState(P.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        for (EntityUAZombie e : r.w.getEntitiesWithinAABB(EntityUAZombie.class, new AxisAlignedBB(P.add(-10, -3, -10), P.add(40, 8, 52)))) {
            e.setDead();
        }
        writing(r);
        reading(r);
        library(r);
        ancient(r);
        smoke(r);
    }

    static void writing(ClanSelfTest.Run r) {
        // W1: write a Nova (Fire) on a Blank Scroll
        ClanSelfTest.TP w = mage(r, "ScWriter", P, new ItemStack(SpellScrolls.BLANK, 2), 60, FIRE);
        SpellGraph g = SpellSelfTest.spell(3, FIRE, 20);
        SpellSelfTest.event(g).p[0] = 2;
        Magic.saveGraph(w, 0, g.toNBT());
        Coins.add(w, 100);
        int c0 = Coins.balance(w);
        float m0 = Power.mana(w);
        int need = Math.round(Magic.graphCost(w, 0, Magic.graph(w, 0)) * (1.0f + 0.25f * 2) * 1.5f);
        SkillNet.dispatchAct(w, 33, 0, "");
        ItemStack s = found(w);
        NBTTagCompound t = SpellScrolls.data(s);
        r.check(t != null && t.getInteger("uses") == 3 && t.getInteger("el") == FIRE && t.getInteger("rings") == 2 && t.getInteger("cap") == Magic.powerCap(w)
                        && w.getHeldItemMainhand().getCount() == 1 && Coins.balance(w) == c0 - 30 && Math.abs(m0 - Power.mana(w) - need) <= 1.0f,
                "op 33 writes a Spell Scroll: 3 casts, Fire, 2 rings, 1 blank, 30 coins, " + need + " mana (" + (t == null ? "none" : t.getInteger("uses") + " uses, " + t.getInteger("rings") + " rings") + ", spent " + (m0 - Power.mana(w)) + ")");
        float pot = (1.0f + 0.012f * Stats.stats(w)[1]) * ElementMastery.dmgMult(w, FIRE);
        r.check(t != null && Math.abs(t.getFloat("pot") - pot) < 0.01f && "ScWriter".equals(t.getString("by")), "the scroll freezes the writer's power (x" + (t == null ? 0 : t.getFloat("pot")) + ")");
        // W2: refusals
        ClanSelfTest.TP empty = mage(r, "ScNoBlank", P.add(0, 0, 3), ItemStack.EMPTY, 30, FIRE);
        Magic.saveGraph(empty, 0, SpellSelfTest.spell(3, FIRE, 20).toNBT());
        Coins.add(empty, 100);
        SkillNet.dispatchAct(empty, 33, 0, "");
        ClanSelfTest.TP dry = mage(r, "ScDry", P.add(0, 0, 6), new ItemStack(SpellScrolls.BLANK), 30, FIRE);
        Magic.saveGraph(dry, 0, SpellSelfTest.spell(3, FIRE, 20).toNBT());
        Coins.add(dry, 100);
        Power.setMana(dry, 0.0f);
        SkillNet.dispatchAct(dry, 33, 0, "");
        r.check(found(empty).isEmpty() && found(dry).isEmpty() && dry.getHeldItemMainhand().getCount() == 1, "no scroll without a Blank Scroll or without the mana");
        SpellGraph restore = SpellSelfTest.spell(3, FIRE, 20);
        restore.nodes.add(new SpellGraph.Node(49, 0, 0));
        SpellGraph art = SpellSelfTest.spell(3, FIRE, 20);
        art.nodes.add(new SpellGraph.Node(48, 0, 0));
        SpellGraph ult = SpellSelfTest.spell(3, FIRE, 20);
        SpellSelfTest.event(ult).p[0] = 10;
        SpellGraph melee = SpellSelfTest.spell(3, FIRE, 20);
        SpellGraph every = SpellSelfTest.spell(3, FIRE, 20);
        for (int i = 0; i < melee.nodes.size(); ++i) {
            SpellGraph.Node n = melee.nodes.get(i);
            if (n.type != SpellGraph.ON_CAST) continue;
            melee.nodes.set(i, new SpellGraph.Node(SpellGraph.ON_MELEE, n.x, n.y));
            every.nodes.set(i, new SpellGraph.Node(2, n.x, n.y));
        }
        r.check(!SpellScrolls.refusal(restore).isEmpty() && !SpellScrolls.refusal(art).isEmpty() && !SpellScrolls.refusal(ult).isEmpty()
                        && !SpellScrolls.refusal(melee).isEmpty() && SpellScrolls.refusal(every).isEmpty() && SpellScrolls.refusal(g).isEmpty(),
                "scrolls refuse Restore Mana, Arcane Arts, Ultimates and On Melee Hit, and take Every X s");
    }

    static void reading(ClanSelfTest.Run r) {
        ItemStack master = write(r, "ScMaster", P.add(4, 0, 0), 60, SpellSelfTest.spell(3, FIRE, 20));
        ItemStack novice = write(r, "ScNovice", P.add(4, 0, 3), 10, SpellSelfTest.spell(3, FIRE, 20));
        // R1: a fighter without a Grimoire, elements or mana reads it
        ClanSelfTest.TP r1 = reader(r, "ScFighter", P.add(0, 0, 12), 1);
        ItemStack s1 = master.copy();
        zA = z(r, r1, 2.0);
        hA = zA.getHealth();
        boolean cast = read(r1, s1);
        r.check(cast && !Magic.hasGrimoire(r1) && Magic.element(r1, 0) < 0 && SpellScrolls.data(s1).getInteger("uses") == 2 && Power.mana(r1) == 0.0f,
                "a fighter with no Grimoire, element or mana reads the scroll (3 -> " + SpellScrolls.data(s1).getInteger("uses") + " casts)");
        // R2: another reader with high Magic, same scroll
        ClanSelfTest.TP r2 = reader(r, "ScScholar", P.add(0, 0, 22), 60);
        zB = z(r, r2, 2.0);
        hB = zB.getHealth();
        read(r2, master.copy());
        // R3: the novice's scroll
        ClanSelfTest.TP r3 = reader(r, "ScFighter2", P.add(0, 0, 32), 30);
        zC = z(r, r3, 2.0);
        hC = zC.getHealth();
        read(r3, novice.copy());
        // R4: cooldown, charges, no mastery XP for a mage reader
        xpReader = mage(r, "ScReader", P.add(14, 0, 0), ItemStack.EMPTY, 30, FIRE);
        xp0 = SpellSelfTest.arr(xpReader, "em")[FIRE];
        ItemStack s4 = master.copy();
        xpReader.setHeldItem(EnumHand.MAIN_HAND, s4);
        boolean first = read(xpReader, s4);
        boolean blocked = !SpellScrolls.use(xpReader, s4);
        boolean second = read(xpReader, s4);
        boolean third = read(xpReader, s4);
        r.check(first && blocked && second && third && xpReader.getHeldItemMainhand().isEmpty(), "the 1 s cooldown blocks a second read; after 3 casts the scroll crumbles");
    }

    static void library(ClanSelfTest.Run r) {
        SpellLibrary.lookup = ONLINE::get;
        SpellLibrary.Data d = SpellLibrary.get(r.w);
        ClanSelfTest.TP a = mage(r, "ScAuthor", P.add(14, 0, 10), ItemStack.EMPTY, 30, FIRE);
        SpellGraph g = SpellSelfTest.spell(3, FIRE, 20);
        g.name = "Test Library Nova";
        Magic.saveGraph(a, 0, g.toNBT());
        Coins.add(a, 300);
        int a0 = Coins.balance(a);
        int id = SpellLibrary.publish(a, 0, 50);
        libIds.add(id);
        r.check(id > 0 && Coins.balance(a) == a0 - 20 && SpellLibrary.index(d, id) >= 0, "publishing a spell costs 20 coins and lists it (id " + id + ")");
        for (int k = 0; k < 5; ++k) {
            int more = SpellLibrary.publish(a, 0, 10);
            if (more > 0) {
                libIds.add(more);
            }
        }
        r.check(SpellLibrary.countBy(d, a.getUniqueID()) == 5, "at most 5 spells per author (" + SpellLibrary.countBy(d, a.getUniqueID()) + ")");
        // buy while the author is online
        ClanSelfTest.TP b = mage(r, "ScBuyer", P.add(14, 0, 14), ItemStack.EMPTY, 30, FIRE);
        Coins.add(b, 100);
        int b0 = Coins.balance(b), a1 = Coins.balance(a);
        boolean got = SpellLibrary.buy(b, id);
        ItemStack bp = ItemStack.EMPTY;
        for (ItemStack s : b.inventory.mainInventory) {
            if (s.getItem() == Magic.PAGE) {
                bp = s;
            }
        }
        NBTTagCompound e = d.list.getCompoundTagAt(SpellLibrary.index(d, id));
        r.check(got && Coins.balance(b) == b0 - 50 && Coins.balance(a) == a1 + 45 && !bp.isEmpty() && "Test Library Nova".equals(bp.getTagCompound().getCompoundTag("g").getString("name")) && e.getInteger("sold") == 1,
                "buying gives a Spell Blueprint for 50 coins; the online author gets 45 (" + Coins.balance(a) + ")");
        // buy while the author is offline: paid at login
        ONLINE.remove(a.getUniqueID());
        int a2 = Coins.balance(a);
        SpellLibrary.buy(b, id);
        int held = d.pending.getInteger("c" + a.getUniqueID());
        SpellLibrary.payPending(a);
        r.check(held == 45 && Coins.balance(a) == a2 + 45 && !d.pending.hasKey("c" + a.getUniqueID()), "an offline author's share waits for the next login (" + held + ")");
        ONLINE.put(a.getUniqueID(), a);
        // remove: not by others
        boolean byOther = SpellLibrary.remove(b, id);
        int last = libIds.get(libIds.size() - 1);
        boolean byAuthor = SpellLibrary.remove(a, last);
        libIds.remove((Integer)last);
        SpellLibrary.Data copy = new SpellLibrary.Data("copy");
        copy.readFromNBT(d.writeToNBT(new NBTTagCompound()));
        List<SpellLibrary.Row> rows = SpellLibrary.rows(a);
        r.check(!byOther && byAuthor && SpellLibrary.index(d, last) < 0 && copy.list.tagCount() == d.list.tagCount() && !rows.isEmpty() && rows.get(0).mine,
                "only the author removes an entry; the library saves and lists the reader's own spells first");
    }

    static void ancient(ClanSelfTest.Run r) {
        List<Integer> ok = SpellScrolls.ancientTemplates();
        ClanSelfTest.TP p = reader(r, "ScAncient", P.add(28, 0, 20), 1);
        int cast = 0;
        String err = "";
        try {
            for (int i : ok) {
                ItemStack s = SpellScrolls.ancient(i);
                if (read(p, s) && SpellScrolls.data(s).getBoolean("anc")) {
                    ++cast;
                }
            }
        } catch (RuntimeException ex) {
            err = ex.toString();
        }
        r.check(ok.size() >= 3 && cast == ok.size() && err.isEmpty(), "every Ancient Scroll template casts (" + cast + "/" + ok.size() + " " + err + ": " + names(ok) + ")");
        ItemStack anc = SpellScrolls.ancient(ok.get(0));
        p.setHeldItem(EnumHand.MAIN_HAND, anc);
        SpellScrolls.study(p, EnumHand.MAIN_HAND);
        ItemStack h = p.getHeldItemMainhand();
        r.check(h.getItem() == Magic.PAGE && SpellGraph.TEMPLATE[ok.get(0)].equals(h.getTagCompound().getCompoundTag("g").getString("name")),
                "studying an Ancient Scroll turns it into a Spell Blueprint of " + SpellGraph.TEMPLATE[ok.get(0)]);
        List<ItemStack> loot = new ArrayList<>();
        java.util.Random rnd = new java.util.Random(7);
        for (int i = 0; i < 100; ++i) {
            SpellScrolls.bossDrop(loot, rnd);
        }
        r.check(loot.size() >= 25 && loot.size() <= 55, "bosses drop an Ancient Scroll about 40% of the time (" + loot.size() + "/100)");
    }

    static String names(List<Integer> ok) {
        StringBuilder b = new StringBuilder();
        for (int i : ok) {
            b.append(b.length() > 0 ? ", " : "").append(SpellGraph.TEMPLATE[i]);
        }
        return b.toString();
    }

    static void smoke(ClanSelfTest.Run r) {
        ClanSelfTest.TP p = reader(r, "ScSmoke", P.add(28, 0, 40), 1);
        int ok = 0;
        String err = "";
        try {
            for (int sh = 0; sh < Magic.SHAPE.length; ++sh) {
                for (int el = 0; el < 8; ++el) {
                    ItemStack s = SpellScrolls.spell(SpellSelfTest.spell(sh, el, 30), "Test", new SpellScrolls.Frozen(1.5f, 40, 10), 3, false);
                    if (read(p, s)) {
                        ++ok;
                    }
                }
            }
        } catch (RuntimeException ex) {
            err = ex.toString();
        }
        int want = Magic.SHAPE.length * 8;
        r.check(ok == want && err.isEmpty(), "scrolls of all 17 shapes x 8 elements cast without errors (" + ok + "/" + want + " " + err + ")");
    }

    /** About 3 s later: the damage has landed. */
    static void later(ClanSelfTest.Run r) {
        float la = hA - zA.getHealth(), lb = hB - zB.getHealth(), lc = hC - zC.getHealth();
        r.check(la > 0.0f && Math.abs(la - lb) < 0.01f, "the same scroll hits as hard for a Magic 1 fighter and a Magic 80 scholar (" + la + " / " + lb + ")");
        r.check(lc > 0.0f && lc < la, "a novice's scroll is weaker than a master's (" + lc + " < " + la + ")");
        r.check(SpellSelfTest.arr(xpReader, "em")[FIRE] == xp0, "reading scrolls gives no element mastery XP");
        SpellLibrary.Data d = SpellLibrary.get(r.w);
        for (int id : libIds) {
            int i = SpellLibrary.index(d, id);
            if (i >= 0) {
                d.list.removeTag(i);
            }
        }
        d.markDirty();
        SpellLibrary.lookup = null;
        for (EntityUAZombie e : zs) {
            e.setDead();
        }
        zs.clear();
        ONLINE.clear();
    }
}
