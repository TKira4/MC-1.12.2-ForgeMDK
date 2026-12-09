/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.SpellGraph;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public final class SpellBlocks {
    public static final int ENUM = 0;
    public static final int NUM = 1;
    public static final int ENT = 2;
    public static final int PT = 3;
    public static final int ELEM = 4;
    public static final int ELEM2 = 5;
    public static final int PREDK = 6;
    public static final int H_CAST = 0;
    public static final int H_KILL = 1;
    public static final int H_EVERY = 2;
    public static final int H_HURT = 3;
    public static final int H_MELEE = 4;
    public static final int H_PARRY = 5;
    public static final int H_DODGE = 6;
    public static final int S_SHAPE = 10;
    public static final int S_ART = 11;
    public static final int S_IF = 12;
    public static final int S_REPEAT = 13;
    public static final int S_FOREACH = 14;
    public static final int S_WAIT = 15;
    public static final int S_STATUS = 16;
    public static final int S_DAMAGE = 17;
    public static final int S_HEAL = 18;
    public static final int S_SHIELD = 19;
    public static final int S_BLINK = 20;
    public static final int S_PUSH = 21;
    public static final int S_ZONE = 22;
    public static final int S_MANA = 23;
    public static final int S_SPELL = 24;
    public static final int S_SWAP = 25;
    public static final int S_VORTEX = 26;
    public static final int S_TURRET = 27;
    public static final int S_BUFF = 28;
    public static final int S_DOMAIN = 29;
    public static final int S_STACK = 30;
    public static final int S_MIRAGE = 31;
    public static final String[] ENT_NAME = new String[]{"me", "the target", "each enemy", "the victim", "the attacker", "nearest enemy", "enemy nearest the target"};
    public static final String[] PT_NAME = new String[]{"aim point", "my position", "the target", "hit point", "end point", "each enemy", "the victim", "the attacker", "above the target", "above aim point", "in front of me"};
    public static final String[] PRED = new String[]{"is Burning", "is Chilled", "is Frozen", "is Shocked", "is Wet", "is Drained", "is Staggered", "is Exposed", "is Radiant", "is Poisoned", "HP below %", "HP above %", "is a boss", "has N+ enemies near", "is closer than", "it is night", "it is raining", "I'm sneaking", "I'm in water", "I'm on the ground", "my HP is below half", "my mana above %", "chance %", "rings at least"};
    public static final BDef[] BDEFS = new BDef[40];
    public static final List<BDef> BLIST = new ArrayList<BDef>();
    private static final String[] NONE = new String[0];
    public static final String[] TEMPLATE;

    static boolean predNum(int p) {
        return p == 10 || p == 11 || p == 13 || p == 14 || p == 21 || p == 22 || p == 23;
    }

    static boolean predWorld(int p) {
        return p >= 15;
    }

    private static Chip num(int min, int max, int def) {
        return new Chip(1, min, max, def, null);
    }

    private static Chip en(int def, String ... labels) {
        return new Chip(0, 0, labels.length - 1, def, labels);
    }

    private static void bdef(BDef d) {
        SpellBlocks.BDEFS[d.id] = d;
        BLIST.add(d);
    }

    static NBTTagCompound write(Blk b) {
        NBTTagCompound c = new NBTTagCompound();
        c.setByte("t", (byte)b.type);
        c.setIntArray("v", b.v);
        c.setShort("x", (short)b.x);
        c.setShort("y", (short)b.y);
        NBTTagList secs = new NBTTagList();
        for (List<Blk> s : b.sec) {
            NBTTagList one = new NBTTagList();
            for (Blk k : s) {
                one.appendTag(SpellBlocks.write(k));
            }
            NBTTagCompound w = new NBTTagCompound();
            w.setTag("b", one);
            secs.appendTag(w);
        }
        c.setTag("sec", secs);
        return c;
    }

    static Blk read(NBTTagCompound c) {
        return SpellBlocks.read(c, 0);
    }

    private static Blk read(NBTTagCompound c, int depth) {
        byte t = c.getByte("t");
        if (t < 0 || t >= BDEFS.length || BDEFS[t] == null || depth > 12) {
            return null;
        }
        Blk b = new Blk(t);
        int[] v = c.getIntArray("v");
        BDef d = b.def();
        for (int i = 0; i < b.v.length && i < v.length; ++i) {
            b.v[i] = Math.max(d.chips[i].min, Math.min(d.chips[i].max, v[i]));
        }
        b.x = c.getShort("x");
        b.y = c.getShort("y");
        NBTTagList secs = c.getTagList("sec", 10);
        int want = d.cat == 0 ? 1 : d.sections.length;
        b.sec.clear();
        for (int i = 0; i < want; ++i) {
            ArrayList<Blk> l = new ArrayList<Blk>();
            if (i < secs.tagCount()) {
                NBTTagList one = secs.getCompoundTagAt(i).getTagList("b", 10);
                for (int k = 0; k < one.tagCount() && k < 40; ++k) {
                    Blk x = SpellBlocks.read(one.getCompoundTagAt(k), depth + 1);
                    if (x == null || x.def().cat == 0) continue;
                    l.add(x);
                }
            }
            b.sec.add(l);
        }
        return b;
    }

    public static SpellGraph compile(Tree t, String name) {
        Out o = new Out();
        o.g.name = name;
        for (Blk h : t.scripts) {
            int ev;
            Ctx c = new Ctx();
            switch (h.type) {
                case 1: {
                    ev = o.node(1, 0);
                    c.ent.put(3, ev * 16 + 1);
                    c.pt.put(6, ev * 16 + 2);
                    break;
                }
                case 2: {
                    ev = o.node(2, 0);
                    int[] tenths = new int[]{5, 10, 15, 20, 30, 50};
                    o.g.nodes.get((int)ev).p[0] = tenths[Math.max(0, Math.min(5, h.v[0]))];
                    o.g.nodes.get((int)ev).p[1] = h.v[1];
                    break;
                }
                case 3: {
                    ev = o.node(3, 0);
                    c.ent.put(4, ev * 16 + 1);
                    break;
                }
                case 4: {
                    ev = o.node(4, 0);
                    c.ent.put(1, ev * 16 + 1);
                    c.pt.put(2, ev * 16 + 2);
                    c.pt.put(3, ev * 16 + 2);
                    break;
                }
                case 5: {
                    ev = o.node(5, 0);
                    c.ent.put(4, ev * 16 + 1);
                    c.ent.put(1, ev * 16 + 1);
                    c.pt.put(3, ev * 16 + 2);
                    break;
                }
                case 6: {
                    ev = o.node(6, 0);
                    c.pt.put(3, ev * 16 + 1);
                    c.pt.put(4, ev * 16 + 1);
                    break;
                }
                default: {
                    ev = o.node(0, 0);
                    int rv = h.v.length > 0 ? h.v[0] : 0;
                    o.g.nodes.get((int)ev).p[0] = rv >= 6 ? 10 : Math.max(0, Math.min(5, rv));
                }
            }
            SpellBlocks.list(o, h.body(), ev * 16, c, 1);
        }
        o.g.blocks = t.toNBT();
        return o.g;
    }

    private static void list(Out o, List<Blk> l, int prev, Ctx c, int depth) {
        for (Blk b : l) {
            prev = SpellBlocks.stmt(o, b, prev, c, depth);
            if (prev >= 0) continue;
            return;
        }
    }

    private static void exec(Out o, int prev, int n) {
        o.g.link(prev / 16, prev % 16, n, 0);
    }

    private static int stmt(Out o, Blk b, int prev, Ctx c, int depth) {
        switch (b.type) {
            case 10: {
                int i = o.node(40, depth);
                SpellGraph.Node n = o.g.nodes.get(i);
                for (int k = 0; k < 8; ++k) {
                    n.p[k] = b.v[k];
                }
                if (n.p.length > 8 && b.v.length > 10) {
                    n.p[8] = b.v[10];
                }
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[8], i, 2, c);
                if (b.v[9] >= 0) {
                    SpellBlocks.wirePt(o, b.v[9], i, 1, c);
                }
                Ctx hit = c.copy();
                hit.ent.put(1, i * 16 + 2);
                hit.pt.put(2, i * 16 + 3);
                hit.pt.put(3, i * 16 + 3);
                SpellBlocks.list(o, b.sec.get(0), i * 16 + 1, hit, depth + 1);
                Ctx end = c.copy();
                end.pt.put(4, i * 16 + 5);
                SpellBlocks.list(o, b.sec.get(1), i * 16 + 4, end, depth + 1);
                return i * 16;
            }
            case 11: {
                int i = o.node(48, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[1], i, 1, c);
                Ctx hit = c.copy();
                hit.ent.put(1, i * 16 + 2);
                hit.pt.put(2, -2);
                hit.pt.put(3, -2);
                SpellBlocks.list(o, b.sec.get(0), i * 16 + 1, hit, depth + 1);
                Ctx end = c.copy();
                end.pt.put(4, i * 16 + 4);
                SpellBlocks.list(o, b.sec.get(1), i * 16 + 3, end, depth + 1);
                return i * 16;
            }
            case 12: {
                int i;
                int seq = o.node(15, depth);
                SpellBlocks.exec(o, prev, seq);
                int pred = b.v[1];
                if (pred == 22) {
                    i = o.node(11, depth);
                    o.g.nodes.get((int)i).p[0] = b.v[2];
                    SpellBlocks.exec(o, seq * 16, i);
                } else {
                    i = o.node(10, depth);
                    SpellBlocks.exec(o, seq * 16, i);
                    int cond = SpellBlocks.condition(o, b, c);
                    if (cond >= 0) {
                        o.g.link(cond / 16, cond % 16, i, 1);
                    }
                }
                SpellBlocks.list(o, b.sec.get(0), i * 16, c, depth + 1);
                SpellBlocks.list(o, b.sec.get(1), i * 16 + 1, c, depth + 1);
                return seq * 16 + 1;
            }
            case 13: {
                int i = o.node(12, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                o.g.nodes.get((int)i).p[1] = b.v[1];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.list(o, b.sec.get(0), i * 16, c, depth + 1);
                return i * 16 + 1;
            }
            case 14: {
                int i = o.node(13, depth);
                o.g.nodes.get((int)i).p[0] = b.v[1];
                o.g.nodes.get((int)i).p[1] = b.v[2];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[0], i, 1, c);
                Ctx in = c.copy();
                in.ent.put(2, i * 16 + 2);
                in.pt.remove(5);
                SpellBlocks.list(o, b.sec.get(0), i * 16, in, depth + 1);
                return i * 16 + 1;
            }
            case 15: {
                int i = o.node(14, depth);
                int[] tenths = new int[]{3, 5, 10, 15, 20, 30, 50};
                o.g.nodes.get((int)i).p[0] = tenths[Math.max(0, Math.min(6, b.v[0]))];
                SpellBlocks.exec(o, prev, i);
                return i * 16;
            }
            case 16: {
                int i = o.node(41, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wireEnt(o, b.v[1], i, 1, c);
                return i * 16;
            }
            case 17: {
                int i = o.node(42, depth);
                o.g.nodes.get((int)i).p[0] = b.v[1];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wireEnt(o, b.v[0], i, 1, c);
                return i * 16;
            }
            case 18: {
                int i = o.node(43, depth);
                o.g.nodes.get((int)i).p[0] = b.v[1];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wireEnt(o, b.v[0], i, 1, c);
                return i * 16;
            }
            case 19: {
                int i = o.node(44, depth);
                o.g.nodes.get((int)i).p[0] = b.v[1];
                o.g.nodes.get((int)i).p[1] = b.v[2];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wireEnt(o, b.v[0], i, 1, c);
                return i * 16;
            }
            case 20: {
                int i = o.node(45, depth);
                o.g.nodes.get((int)i).p[0] = b.v[1];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[0], i, 1, c);
                return i * 16;
            }
            case 21: {
                int i = o.node(46, depth);
                o.g.nodes.get((int)i).p[0] = b.v[2];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wireEnt(o, b.v[0], i, 1, c);
                SpellBlocks.wirePt(o, b.v[1], i, 2, c);
                return i * 16;
            }
            case 22: {
                int i = o.node(47, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                o.g.nodes.get((int)i).p[1] = b.v[2];
                o.g.nodes.get((int)i).p[2] = b.v[3];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[1], i, 1, c);
                return i * 16;
            }
            case 23: {
                int i = o.node(49, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                SpellBlocks.exec(o, prev, i);
                return i * 16;
            }
            case 24: {
                int i = o.node(16, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[1], i, 1, c);
                return i * 16;
            }
            case 25: {
                int i = o.node(50, depth);
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wireEnt(o, b.v[0], i, 1, c);
                return i * 16;
            }
            case 26: {
                int i = o.node(51, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                o.g.nodes.get((int)i).p[1] = b.v[2];
                o.g.nodes.get((int)i).p[2] = b.v[3];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[1], i, 1, c);
                return i * 16;
            }
            case 27: {
                int i = o.node(52, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                o.g.nodes.get((int)i).p[1] = b.v[2];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[1], i, 1, c);
                return i * 16;
            }
            case 28: {
                int i = o.node(53, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                o.g.nodes.get((int)i).p[1] = b.v[2];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wireEnt(o, b.v[1], i, 1, c);
                return i * 16;
            }
            case 29: {
                int i = o.node(54, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                o.g.nodes.get((int)i).p[1] = b.v[2];
                o.g.nodes.get((int)i).p[2] = b.v[3];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[1], i, 1, c);
                return i * 16;
            }
            case 30: {
                int i = o.node(55, depth);
                o.g.nodes.get((int)i).p[0] = b.v[1];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wireEnt(o, b.v[0], i, 1, c);
                SpellBlocks.list(o, b.sec.get(0), i * 16 + 1, c, depth + 1);
                return i * 16;
            }
            case 31: {
                int i = o.node(56, depth);
                o.g.nodes.get((int)i).p[0] = b.v[0];
                o.g.nodes.get((int)i).p[1] = b.v[2];
                SpellBlocks.exec(o, prev, i);
                SpellBlocks.wirePt(o, b.v[1], i, 1, c);
                return i * 16;
            }
        }
        return prev;
    }

    private static int entSrc(Out o, int e, Ctx c) {
        if (c.ent.containsKey(e) && c.ent.get(e) >= 0) {
            return c.ent.get(e);
        }
        if (e == 0) {
            if (o.caster < 0) {
                o.caster = o.value(20);
            }
            return o.caster * 16;
        }
        if (e == 5 || e == 6) {
            int t;
            int n = o.value(23);
            if (e == 6 && (t = SpellBlocks.entSrc(o, 1, c)) >= 0) {
                int pos = o.value(22);
                o.g.link(t / 16, t % 16, pos, 0);
                o.g.link(pos, 0, n, 0);
                o.g.link(t / 16, t % 16, n, 1);
            }
            return n * 16;
        }
        return -1;
    }

    private static int ptSrc(Out o, int p, Ctx c) {
        if (c.pt.containsKey(p) && c.pt.get(p) >= 0) {
            return c.pt.get(p);
        }
        switch (p) {
            case 0: {
                if (o.aim < 0) {
                    o.aim = o.value(21);
                }
                return o.aim * 16;
            }
            case 1: {
                int me = SpellBlocks.entSrc(o, 0, c);
                int pos = o.value(22);
                o.g.link(me / 16, me % 16, pos, 0);
                return pos * 16;
            }
            case 2: 
            case 3: 
            case 5: 
            case 6: 
            case 7: {
                int e = SpellBlocks.entSrc(o, p == 2 || p == 3 ? 1 : (p == 5 ? 2 : (p == 6 ? 3 : 4)), c);
                if (e < 0) {
                    return -1;
                }
                int pos = o.value(22);
                o.g.link(e / 16, e % 16, pos, 0);
                return pos * 16;
            }
            case 8: 
            case 9: 
            case 10: {
                int base = SpellBlocks.ptSrc(o, p == 8 ? 2 : (p == 9 ? 0 : 1), c);
                if (base < 0) {
                    return -1;
                }
                int off = o.value(36);
                o.g.nodes.get((int)off).p[0] = p == 10 ? 0 : (p == 8 ? 6 : 10);
                o.g.nodes.get((int)off).p[1] = p == 10 ? 6 : 0;
                o.g.link(base / 16, base % 16, off, 0);
                return off * 16;
            }
        }
        return -1;
    }

    private static void wireEnt(Out o, int e, int node, int input, Ctx c) {
        int s = SpellBlocks.entSrc(o, e, c);
        if (s >= 0) {
            o.g.link(s / 16, s % 16, node, input);
        }
    }

    private static void wirePt(Out o, int p, int node, int input, Ctx c) {
        int s = SpellBlocks.ptSrc(o, p, c);
        if (s >= 0) {
            o.g.link(s / 16, s % 16, node, input);
        }
    }

    private static int condition(Out o, Blk b, Ctx c) {
        int pred = b.v[1];
        int numv = b.v[2];
        if (pred <= 9) {
            int e = SpellBlocks.entSrc(o, b.v[0], c);
            int n = o.value(26);
            o.g.nodes.get((int)n).p[0] = pred;
            if (e >= 0) {
                o.g.link(e / 16, e % 16, n, 0);
            }
            return n * 16;
        }
        if (pred == 10 || pred == 11) {
            int e = SpellBlocks.entSrc(o, b.v[0], c);
            int hp = o.value(24);
            if (e >= 0) {
                o.g.link(e / 16, e % 16, hp, 0);
            }
            return SpellBlocks.compare(o, hp * 16, pred == 10 ? 0 : 1, numv);
        }
        if (pred == 12) {
            int e = SpellBlocks.entSrc(o, b.v[0], c);
            int n = o.value(35);
            if (e >= 0) {
                o.g.link(e / 16, e % 16, n, 0);
            }
            return n * 16;
        }
        if (pred == 13) {
            int e = SpellBlocks.entSrc(o, b.v[0], c);
            int cnt = o.value(27);
            o.g.nodes.get((int)cnt).p[0] = 6;
            if (e >= 0) {
                int pos = o.value(22);
                o.g.link(e / 16, e % 16, pos, 0);
                o.g.link(pos, 0, cnt, 0);
            }
            return SpellBlocks.compare(o, cnt * 16, 4, numv);
        }
        if (pred == 14) {
            int e = SpellBlocks.entSrc(o, b.v[0], c);
            int dist = o.value(25);
            if (e >= 0) {
                int pos = o.value(22);
                o.g.link(e / 16, e % 16, pos, 0);
                o.g.link(pos, 0, dist, 0);
            }
            return SpellBlocks.compare(o, dist * 16, 0, numv);
        }
        if (pred == 21) {
            int m = o.value(28);
            return SpellBlocks.compare(o, m * 16, 1, numv);
        }
        if (pred == 23) {
            int rg = o.value(37);
            return SpellBlocks.compare(o, rg * 16, 4, numv);
        }
        int w = o.value(34);
        o.g.nodes.get((int)w).p[0] = Math.max(0, Math.min(SpellGraph.WORLD.length - 1, pred - 15));
        return w * 16;
    }

    private static int compare(Out o, int a, int op, int b) {
        int cmp = o.value(30);
        o.g.nodes.get((int)cmp).p[0] = op;
        o.g.nodes.get((int)cmp).p[1] = b;
        o.g.link(a / 16, a % 16, cmp, 0);
        return cmp * 16;
    }

    public static String describe(Tree t, int[] elements) {
        StringBuilder sb = new StringBuilder();
        for (Blk h : t.scripts) {
            sb.append(SpellBlocks.chipText(h, -1, elements)).append(": ");
            SpellBlocks.say(sb, h.body(), elements);
            sb.append(" ");
        }
        return sb.toString().trim();
    }

    private static void say(StringBuilder sb, List<Blk> l, int[] el) {
        if (l.isEmpty()) {
            sb.append("nothing.");
            return;
        }
        for (int i = 0; i < l.size(); ++i) {
            Blk b = l.get(i);
            sb.append(i > 0 ? " Then " : "").append(SpellBlocks.chipText(b, -1, el));
            BDef d = b.def();
            for (int s = 0; s < d.sections.length; ++s) {
                if (b.sec.get(s).isEmpty()) continue;
                sb.append(" (").append(d.sections[s]).append(": ");
                SpellBlocks.say(sb, b.sec.get(s), el);
                sb.append(")");
            }
            sb.append(".");
        }
    }

    public static String chipText(Blk b, int skip, int[] el) {
        String text = b.def().text;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); ++i) {
            char ch = text.charAt(i);
            if (ch == '{') {
                int k = text.charAt(i + 1) - 48;
                sb.append(SpellBlocks.value(b, k, el));
                i += 2;
                continue;
            }
            sb.append(ch);
        }
        return sb.toString().replaceAll(" +", " ").trim();
    }

    public static String value(Blk b, int k, int[] el) {
        Chip c = b.def().chips[k];
        int v = b.v[k];
        switch (c.kind) {
            case 1: {
                if (b.type == 10 && k == 4 && b.v[0] == 13) {
                    return v + " (" + Math.max(4, Math.min(16, Math.round(6.0f * (1.0f + 0.12f * (float)v)))) + " pieces)";
                }
                if (b.type == 12 && k == 2 && !SpellBlocks.predNum(b.v[1])) {
                    return "";
                }
                return String.valueOf(v) + (b.type == 12 && (b.v[1] == 10 || b.v[1] == 11 || b.v[1] == 21 || b.v[1] == 22) ? "%" : "");
            }
            case 4: 
            case 5: {
                if (v < 0 || v >= Magic.ELEMENT_NAME.length) {
                    return c.kind == 5 ? "" : "?";
                }
                if (c.kind == 5) {
                    int fu = b.type == 10 ? SpellArts.fusion(b.v[1], v) : -1;
                    return "+ " + Magic.ELEMENT_NAME[v] + (fu >= 0 ? " = " + SpellArts.FUSION[fu] : "");
                }
                return Magic.ELEMENT_NAME[v];
            }
            case 6: {
                return PRED[Math.max(0, Math.min(PRED.length - 1, v))].replace(" %", "").replace("N+ ", "");
            }
            case 2: {
                if (b.type == 12 && SpellBlocks.predWorld(b.v[1])) {
                    return "";
                }
                return ENT_NAME[Math.max(0, Math.min(ENT_NAME.length - 1, v))];
            }
            case 3: {
                if (b.type == 10 && k == 9) {
                    return v < 0 ? "" : "from " + PT_NAME[Math.min(PT_NAME.length - 1, v)];
                }
                if (b.type == 10 && k == 8) {
                    int sh = b.v[0];
                    boolean self = sh == 3 || sh == 6 || sh == 10 || sh == 11 || sh == 12 || sh == 13;
                    return self ? "" : "toward " + PT_NAME[Math.max(0, Math.min(PT_NAME.length - 1, v))];
                }
                return PT_NAME[Math.max(0, Math.min(PT_NAME.length - 1, v))];
            }
        }
        if (c.labels != null && v - c.min >= 0 && v - c.min < c.labels.length) {
            String s = c.labels[v - c.min];
            return "no rune".equals(s) ? "" : s;
        }
        return String.valueOf(v);
    }

    private static Blk shape(int shape, int el, int pw, int sz, int sp) {
        Blk b = new Blk(10);
        b.v[0] = shape;
        b.v[1] = el;
        b.v[3] = pw;
        b.v[4] = sz;
        b.v[5] = sp;
        return b;
    }

    private static Blk hat(Tree t, int type, int y) {
        Blk h = new Blk(type);
        h.x = 10;
        h.y = y;
        t.scripts.add(h);
        return h;
    }

    public static Tree template(int i) {
        Tree t = new Tree();
        switch (i) {
            case 0: {
                Blk b = SpellBlocks.shape(0, 0, 6, 3, 4);
                b.v[6] = 1;
                SpellBlocks.hat(t, 0, 10).body().add(b);
                break;
            }
            case 1: {
                Blk bolt = SpellBlocks.shape(0, 2, 6, 3, 4);
                bolt.v[6] = 0;
                Blk iff = new Blk(12);
                iff.v[0] = 1;
                iff.v[1] = 4;
                Blk fe = new Blk(14);
                fe.v[0] = 2;
                Blk ch = SpellBlocks.shape(9, 2, 3, 3, 3);
                ch.v[8] = 5;
                fe.sec.get(0).add(ch);
                iff.sec.get(0).add(fe);
                Blk low = new Blk(12);
                low.v[0] = 1;
                low.v[1] = 10;
                low.v[2] = 30;
                Blk bl = SpellBlocks.shape(1, 2, 5, 3, 3);
                bl.v[8] = 2;
                low.sec.get(0).add(bl);
                iff.sec.get(1).add(low);
                bolt.sec.get(0).add(iff);
                SpellBlocks.hat(t, 0, 10).body().add(bolt);
                Blk m = new Blk(23);
                m.v[0] = 10;
                SpellBlocks.hat(t, 1, 200).body().add(m);
                break;
            }
            case 2: {
                Blk trap = SpellBlocks.shape(7, 1, 5, 4, 0);
                Blk z = new Blk(22);
                z.v[0] = 1;
                z.v[1] = 4;
                trap.sec.get(1).add(z);
                SpellBlocks.hat(t, 0, 10).body().add(trap);
                break;
            }
            case 3: {
                Blk nova = SpellBlocks.shape(3, 6, 3, 5, 3);
                Blk h = new Blk(18);
                h.v[0] = 0;
                h.v[1] = 2;
                nova.sec.get(0).add(h);
                SpellBlocks.hat(t, 0, 10).body().add(nova);
                break;
            }
            case 4: {
                Blk bl = new Blk(20);
                bl.v[0] = 0;
                bl.v[1] = 10;
                Blk h = SpellBlocks.hat(t, 0, 10);
                h.body().add(bl);
                h.body().add(SpellBlocks.shape(3, 5, 5, 3, 3));
                break;
            }
            case 5: {
                Blk r = new Blk(13);
                r.v[0] = 4;
                r.v[1] = 6;
                Blk b = SpellBlocks.shape(0, 0, 6, 4, 3);
                b.v[8] = 0;
                r.sec.get(0).add(b);
                Blk h = SpellBlocks.hat(t, 0, 10);
                h.v[0] = 3;
                h.body().add(r);
                break;
            }
            case 7: {
                Blk h = SpellBlocks.hat(t, 0, 10);
                h.v[0] = 2;
                Blk bl = SpellBlocks.shape(1, 0, 5, 3, 3);
                bl.v[2] = 2;
                h.body().add(bl);
                Blk iff = new Blk(12);
                iff.v[0] = 0;
                iff.v[1] = 23;
                iff.v[2] = 2;
                Blk nova = SpellBlocks.shape(3, 0, 4, 3, 3);
                nova.v[2] = 2;
                iff.sec.get(0).add(nova);
                h.body().add(iff);
                break;
            }
            case 8: {
                Blk h = SpellBlocks.hat(t, 0, 10);
                h.v[0] = 2;
                Blk fb = SpellBlocks.shape(0, 0, 6, 3, 4);
                Blk sh = SpellBlocks.shape(13, 1, 4, 3, 3);
                sh.v[9] = 3;
                fb.sec.get(0).add(sh);
                h.body().add(fb);
                break;
            }
            case 9: {
                Blk h = SpellBlocks.hat(t, 3, 10);
                Blk nova = SpellBlocks.shape(3, 1, 5, 5, 3);
                nova.v[6] = 6;
                nova.v[7] = 7;
                h.body().add(nova);
                break;
            }
            case 10: {
                Blk h = SpellBlocks.hat(t, 0, 10);
                h.v[0] = 1;
                Blk fire = SpellBlocks.shape(0, 0, 5, 3, 5);
                Blk ice = SpellBlocks.shape(1, 1, 5, 4, 3);
                ice.v[8] = 2;
                fire.sec.get(0).add(ice);
                h.body().add(fire);
                break;
            }
            case 11: {
                Blk h = SpellBlocks.hat(t, 0, 10);
                h.v[0] = 2;
                Blk bar = SpellBlocks.shape(4, 2, 5, 3, 4);
                bar.v[6] = 1;
                bar.v[7] = 10;
                h.body().add(bar);
                break;
            }
            case 12: {
                Blk h = SpellBlocks.hat(t, 4, 10);
                Blk mk = new Blk(30);
                mk.v[0] = 1;
                mk.v[1] = 3;
                Blk met = SpellBlocks.shape(1, 2, 7, 4, 3);
                met.v[8] = 2;
                mk.sec.get(0).add(met);
                Blk mp = new Blk(23);
                mp.v[0] = 10;
                mk.sec.get(0).add(mp);
                h.body().add(mk);
                break;
            }
            case 13: {
                Blk h = SpellBlocks.hat(t, 6, 10);
                Blk mir = new Blk(31);
                mir.v[0] = 5;
                mir.v[1] = 3;
                mir.v[2] = 4;
                h.body().add(mir);
                Blk trap = SpellBlocks.shape(7, 0, 5, 4, 3);
                trap.v[8] = 3;
                h.body().add(trap);
                break;
            }
            case 14: {
                Blk h = SpellBlocks.hat(t, 0, 10);
                h.v[0] = 1;
                Blk vx = new Blk(26);
                vx.v[0] = 3;
                vx.v[1] = 0;
                vx.v[2] = 6;
                vx.v[3] = 3;
                h.body().add(vx);
                Blk w = new Blk(15);
                w.v[0] = 1;
                h.body().add(w);
                Blk met = SpellBlocks.shape(14, 0, 6, 4, 3);
                met.v[8] = 0;
                h.body().add(met);
                break;
            }
            case 15: {
                Blk h = SpellBlocks.hat(t, 0, 10);
                Blk dom = new Blk(29);
                dom.v[0] = 2;
                dom.v[1] = 1;
                dom.v[2] = 6;
                dom.v[3] = 9;
                h.body().add(dom);
                Blk tur = new Blk(27);
                tur.v[0] = 2;
                tur.v[1] = 0;
                tur.v[2] = 8;
                h.body().add(tur);
                break;
            }
            case 16: {
                Blk h = SpellBlocks.hat(t, 5, 10);
                Blk boom = SpellBlocks.shape(15, 1, 6, 4, 5);
                boom.v[8] = 3;
                h.body().add(boom);
                Blk spd = new Blk(28);
                spd.v[0] = 0;
                spd.v[1] = 0;
                spd.v[2] = 4;
                h.body().add(spd);
                Blk mp = new Blk(23);
                mp.v[0] = 12;
                h.body().add(mp);
                break;
            }
            default: {
                Blk h = SpellBlocks.hat(t, 3, 10);
                Blk s = new Blk(19);
                s.v[0] = 0;
                h.body().add(s);
                Blk p = new Blk(21);
                p.v[0] = 4;
                p.v[1] = 1;
                p.v[2] = 6;
                h.body().add(p);
                break;
            }
        }
        return t;
    }

    public static void fitElements(Tree t, int[] slotElements) {
        int first;
        int n = first = slotElements != null && slotElements.length > 0 ? slotElements[0] : -1;
        if (first < 0) {
            return;
        }
        for (Blk h : t.scripts) {
            SpellBlocks.fit(h.body(), slotElements, first);
        }
    }

    private static void fit(List<Blk> l, int[] el, int first) {
        for (Blk b : l) {
            for (int k = 0; k < b.v.length; ++k) {
                int kind = b.def().chips[k].kind;
                if (kind != 4 && kind != 5 || b.v[k] < 0) continue;
                boolean has = false;
                for (int e : el) {
                    has |= e == b.v[k];
                }
                if (has) continue;
                b.v[k] = kind == 4 ? first : -1;
            }
            if (b.type == 10 && b.v[2] >= 0 && b.v[2] == b.v[1]) {
                b.v[2] = -1;
            }
            for (List<Blk> s : b.sec) {
                SpellBlocks.fit(s, el, first);
            }
        }
    }

    public static Tree fromLegacy(Magic.Spell s, int[] slotElements) {
        Tree t = new Tree();
        int first = slotElements != null && slotElements.length > 0 && slotElements[0] >= 0 ? slotElements[0] : 0;
        Blk b = SpellBlocks.shape(0, first, 5, 3, 3);
        if (s.valid()) {
            b.v[0] = s.shape;
            int e1 = slotElements != null && s.which < slotElements.length ? slotElements[s.which] : -1;
            int e2 = slotElements != null && s.which2 >= 0 && s.which2 < slotElements.length ? slotElements[s.which2] : -1;
            b.v[1] = e1 >= 0 ? e1 : first;
            b.v[2] = e2 >= 0 && e2 != b.v[1] ? e2 : -1;
            b.v[3] = s.pw;
            b.v[4] = s.sz;
            b.v[5] = s.sp;
            b.v[6] = s.rune[0];
            b.v[7] = s.rune[1];
            if (s.trig >= 0) {
                Blk cs = new Blk(24);
                cs.v[0] = s.trig + 1;
                cs.v[1] = 3;
                b.sec.get(0).add(cs);
            }
        }
        SpellBlocks.hat(t, 0, 10).body().add(b);
        return t;
    }

    static {
        String[] runes = new String[Magic.RUNE.length + 1];
        runes[0] = "no rune";
        System.arraycopy(Magic.RUNE, 0, runes, 1, Magic.RUNE.length);
        Chip ent = new Chip(2, 0, ENT_NAME.length - 1, 1, ENT_NAME);
        Chip pt = new Chip(3, 0, PT_NAME.length - 1, 0, PT_NAME);
        Chip el = new Chip(4, 0, Magic.ELEMENT.length - 1, 0, Magic.ELEMENT_NAME);
        SpellBlocks.bdef(new BDef(0, 0, "when I cast {0}", "Runs when you cast the spell. Instant fires at once; with rings you hold the key and a ring forms every 0.6 s (+25% damage, +10% size, +15% mana each).", NONE, SpellBlocks.en(0, "(instant)", "(charge 1 ring)", "(charge up to 2 rings)", "(charge up to 3 rings)", "(charge up to 4 rings)", "(charge up to 5 rings)", "(ULTIMATE: charge 10 rings)")));
        SpellBlocks.bdef(new BDef(1, 0, "when it kills", "Runs when an enemy this spell hurt dies.", NONE, new Chip[0]));
        SpellBlocks.bdef(new BDef(2, 0, "every {0} s, {1} times", "Runs again and again after the cast.", NONE, SpellBlocks.en(1, "0.5", "1", "1.5", "2", "3", "5"), SpellBlocks.num(1, 10, 3)));
        SpellBlocks.bdef(new BDef(3, 0, "when I get hurt", "A ward: runs by itself when you are hit (cooldown and mana of this spell).", NONE, new Chip[0]));
        SpellBlocks.bdef(new BDef(4, 0, "when I melee hit", "Spell-Blade: runs when your melee attack hits an enemy (50% mana, respects cooldown).", NONE, new Chip[0]));
        SpellBlocks.bdef(new BDef(5, 0, "when I parry", "Counter: runs at 50% mana when you land a Perfect Parry!", NONE, new Chip[0]));
        SpellBlocks.bdef(new BDef(6, 0, "when I dodge", "Mobility: runs when you Dodge Dash ('hit point' = spot you dashed from).", NONE, new Chip[0]));
        SpellBlocks.bdef(new BDef(10, 2, "cast {0} of {1} {2} power {3} size {4} speed {5} {6} {7} {10} {9} {8}", "Casts a shape. Put blocks in 'on hit' (runs for each enemy hit) or 'on end' (where it lands). 'from' sets where it starts.", new String[]{"on hit", "on end"}, SpellBlocks.en(0, Magic.SHAPE), el, new Chip(5, -1, Magic.ELEMENT.length - 1, -1, null), SpellBlocks.num(0, 999, 5), SpellBlocks.num(0, 999, 3), SpellBlocks.num(0, 10, 3), new Chip(0, -1, Magic.RUNE.length - 1, -1, runes), new Chip(0, -1, Magic.RUNE.length - 1, -1, runes), pt, new Chip(3, -1, PT_NAME.length - 1, -1, PT_NAME), new Chip(0, -1, Magic.RUNE.length - 1, -1, runes)));
        SpellBlocks.bdef(new BDef(11, 2, "arcane art {0} at {1}", "One of your learned Arcane Arts.", new String[]{"on hit", "on end"}, SpellBlocks.en(0, SpellArts.ART), pt));
        SpellBlocks.bdef(new BDef(12, 1, "if {0} {1} {2}", "Runs 'then' when it is true, 'else' when not.", new String[]{"then", "else"}, ent, new Chip(6, 0, PRED.length - 1, 4, PRED), SpellBlocks.num(1, 100, 30)));
        SpellBlocks.bdef(new BDef(13, 1, "repeat {0} times, every {1} ticks", "Runs the inside several times.", new String[]{"do"}, SpellBlocks.num(1, 8, 3), SpellBlocks.num(0, 20, 4)));
        SpellBlocks.bdef(new BDef(14, 1, "for each enemy near {0} in {1} blocks, max {2}", "Runs the inside once per enemy ('each enemy').", new String[]{"do"}, pt, SpellBlocks.num(1, 12, 6), SpellBlocks.num(1, 10, 3)));
        SpellBlocks.bdef(new BDef(15, 1, "wait {0} s", "Waits, then the blocks below continue.", NONE, SpellBlocks.en(2, "0.25", "0.5", "1", "1.5", "2", "3", "5")));
        SpellBlocks.bdef(new BDef(16, 2, "apply {0} status to {1}", "Puts an element status on someone.", NONE, el, ent));
        SpellBlocks.bdef(new BDef(17, 2, "damage {0} by {1}", "Magic damage (grows with Magic).", NONE, ent, SpellBlocks.num(1, 20, 4)));
        SpellBlocks.bdef(new BDef(18, 2, "heal {0} by {1}", "Heals (never enemies).", NONE, new Chip(2, 0, ENT_NAME.length - 1, 0, ENT_NAME), SpellBlocks.num(1, 20, 4)));
        SpellBlocks.bdef(new BDef(19, 2, "shield {0}, strength {1}, {2} s", "Absorption hearts.", NONE, new Chip(2, 0, ENT_NAME.length - 1, 0, ENT_NAME), SpellBlocks.num(1, 4, 1), SpellBlocks.num(2, 20, 8)));
        SpellBlocks.bdef(new BDef(20, 2, "blink to {0}, max {1} blocks", "Teleports you.", NONE, pt, SpellBlocks.num(2, 16, 8)));
        SpellBlocks.bdef(new BDef(21, 2, "push {0} away from {1}, strength {2}", "Negative strength pulls.", NONE, ent, new Chip(3, 0, PT_NAME.length - 1, 1, PT_NAME), SpellBlocks.num(-10, 10, 5)));
        SpellBlocks.bdef(new BDef(22, 2, "{0} zone at {1}, {2} blocks, {3} s", "A field that hurts enemies every 0.5 s.", NONE, el, pt, SpellBlocks.num(1, 6, 3), SpellBlocks.num(1, 10, 4)));
        SpellBlocks.bdef(new BDef(23, 2, "restore {0} mana", "At most 30 per cast.", NONE, SpellBlocks.num(1, 20, 5)));
        SpellBlocks.bdef(new BDef(24, 2, "cast my spell {0} from {1}", "Casts another of your spells there (free, once per cast).", NONE, SpellBlocks.num(1, 6, 1), new Chip(3, 0, PT_NAME.length - 1, 3, PT_NAME)));
        SpellBlocks.bdef(new BDef(25, 2, "swap position with {0}", "Swaps your position with the target entity.", NONE, ent));
        SpellBlocks.bdef(new BDef(26, 2, "{0} vortex at {1}, {2} blocks, {3} s", "Gravity vortex pulling nearby enemies into the center.", NONE, el, pt, SpellBlocks.num(3, 9, 5), SpellBlocks.num(2, 8, 4)));
        SpellBlocks.bdef(new BDef(27, 2, "{0} turret at {1}, {2} s", "Floating arcane crystal that shoots nearby enemies.", NONE, el, pt, SpellBlocks.num(3, 10, 6)));
        SpellBlocks.bdef(new BDef(28, 2, "apply {0} to {1}, {2} s", "Buffs allies (Speed/Haste/Invis) or debuffs enemies (Slow/Levitate/Blind).", NONE, SpellBlocks.en(0, SpellGraph.BUFF_EFFECTS), ent, SpellBlocks.num(2, 15, 6)));
        SpellBlocks.bdef(new BDef(29, 2, "{0} domain at {1}, {2} blocks, {3} s", "Elemental Domain (-40% Mana, +1 Ring, Co-op Resonance!).", NONE, el, new Chip(3, 0, PT_NAME.length - 1, 1, PT_NAME), SpellBlocks.num(4, 9, 6), SpellBlocks.num(4, 12, 8)));
        SpellBlocks.bdef(new BDef(30, 1, "mark {0} (at {1} stacks -> burst)", "MOBA-style 3-hit mark: adds 1 stack; triggers 'on full' at N stacks!", new String[]{"on full"}, ent, SpellBlocks.num(2, 5, 3)));
        SpellBlocks.bdef(new BDef(31, 2, "{0} mirage clone at {1}, {2} s", "Decoy illusion that taunts mobs and explodes on contact.", NONE, el, new Chip(3, 0, PT_NAME.length - 1, 3, PT_NAME), SpellBlocks.num(2, 8, 4)));
        TEMPLATE = new String[]{"Fire Bolt", "Storm Lance", "Frost Trap Field", "Healing Nova", "Shadow Step", "Meteor Rain", "Thorn Ward", "Plasma Burst", "Shatterflame", "Parry Ward Burst", "Steam Reaction", "Seeking Cluster", "3-Hit Mark Burst", "Phantom Dodge Trap", "Vortex Meteor", "Arcane Domain", "Parry Blink Counter"};
    }

    private static final class Out {
        final SpellGraph g = new SpellGraph();
        int row;
        int caster = -1;
        int aim = -1;

        private Out() {
        }

        int node(int type, int depth) {
            this.g.add(type, 20 + depth * 150, 10 + this.row * 46);
            ++this.row;
            return this.g.nodes.size() - 1;
        }

        int value(int type) {
            this.g.add(type, -140, 10 + this.row * 30);
            return this.g.nodes.size() - 1;
        }
    }

    private static final class Ctx {
        final Map<Integer, Integer> ent = new HashMap<Integer, Integer>();
        final Map<Integer, Integer> pt = new HashMap<Integer, Integer>();

        private Ctx() {
        }

        Ctx copy() {
            Ctx c = new Ctx();
            c.ent.putAll(this.ent);
            c.pt.putAll(this.pt);
            return c;
        }
    }

    public static final class Tree {
        public final List<Blk> scripts = new ArrayList<Blk>();

        public int count() {
            int n = 0;
            for (Blk h : this.scripts) {
                n += 1 + Tree.count(h.body());
            }
            return n;
        }

        private static int count(List<Blk> l) {
            int n = 0;
            for (Blk b : l) {
                ++n;
                if (b.def().cat == 0) continue;
                for (List<Blk> s : b.sec) {
                    n += Tree.count(s);
                }
            }
            return n;
        }

        public NBTTagCompound toNBT() {
            NBTTagCompound t = new NBTTagCompound();
            NBTTagList l = new NBTTagList();
            for (Blk b : this.scripts) {
                l.appendTag(SpellBlocks.write(b));
            }
            t.setTag("s", l);
            return t;
        }

        public static Tree fromNBT(NBTTagCompound t) {
            Tree tr = new Tree();
            NBTTagList l = t.getTagList("s", 10);
            for (int i = 0; i < l.tagCount() && i < 12; ++i) {
                Blk b = SpellBlocks.read(l.getCompoundTagAt(i));
                if (b == null || b.def().cat != 0) continue;
                tr.scripts.add(b);
            }
            return tr;
        }
    }

    public static final class Blk {
        public int type;
        public int[] v;
        public final List<List<Blk>> sec = new ArrayList<List<Blk>>();
        public int x;
        public int y;

        public Blk(int type) {
            int i;
            this.type = type;
            BDef d = BDEFS[type];
            this.v = new int[d.chips.length];
            for (i = 0; i < this.v.length; ++i) {
                this.v[i] = d.chips[i].def;
            }
            for (i = 0; i < d.sections.length; ++i) {
                this.sec.add(new ArrayList());
            }
        }

        public BDef def() {
            return BDEFS[this.type];
        }

        public List<Blk> body() {
            if (this.sec.isEmpty()) {
                this.sec.add(new ArrayList());
            }
            return this.sec.get(0);
        }

        public Blk copy() {
            return SpellBlocks.read(SpellBlocks.write(this));
        }
    }

    public static final class BDef {
        public final int id;
        public final int cat;
        public final String text;
        public final Chip[] chips;
        public final String[] sections;
        public final String help;

        BDef(int id, int cat, String text, String help, String[] sections, Chip ... chips) {
            this.id = id;
            this.cat = cat;
            this.text = text;
            this.help = help;
            this.sections = sections;
            this.chips = chips;
        }
    }

    public static final class Chip {
        public final int kind;
        public final int min;
        public final int max;
        public final int def;
        public final String[] labels;

        Chip(int kind, int min, int max, int def, String[] labels) {
            this.kind = kind;
            this.min = min;
            this.max = max;
            this.def = def;
            this.labels = labels;
        }
    }
}

