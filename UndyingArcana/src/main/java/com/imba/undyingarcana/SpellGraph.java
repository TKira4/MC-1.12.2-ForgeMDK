/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.SpellBlocks;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public final class SpellGraph {
    public static final int X = 0;
    public static final int E = 1;
    public static final int P = 2;
    public static final int N = 3;
    public static final int B = 4;
    public static final String[] PIN_NAME = new String[]{"exec", "entity", "point", "number", "yes/no"};
    public static final int[] PIN_RGB = new int[]{0xF0F0F0, 14711496, 7321855, 8377450, 15779920};
    public static final int EVENT = 0;
    public static final int FLOW = 1;
    public static final int VALUE = 2;
    public static final int ACTION = 3;
    public static final int RULE = 4;
    public static final String[] CAT = new String[]{"Events", "Flow", "Values", "Actions", "Rules"};
    public static final int[] CAT_RGB = new int[]{4621000, 13145650, 0x5AAA5A, 12469830, 0xB070E0};
    /** Where a node may be used: a spell graph, a Domain Weave, or both. */
    public static final int IN_SPELL = 1;
    public static final int IN_DOMAIN = 2;
    public static final int D_EXPAND = 64;
    public static final int D_PULSE = 65;
    public static final int D_ENTER = 66;
    public static final int D_DIES = 67;
    public static final int D_HURT = 68;
    public static final int D_COLLAPSE = 69;
    public static final int D_CENTER = 70;
    public static final int D_TIME = 71;
    public static final int D_COUNT = 72;
    public static final int D_STRENGTH = 73;
    public static final int SHELL = 80;
    public static final int R_BEND = 81;
    public static final int R_GRAVITY = 82;
    public static final int R_TIME = 83;
    public static final int R_AMPLIFY = 84;
    public static final int R_PAIN = 85;
    public static final int R_CHAIN = 86;
    public static final int R_SANCTUARY = 87;
    public static final int R_REACH = 88;
    public static final int R_SEAL = 89;
    public static final int R_ELEMENT = 90;
    public static final int TERRAIN = 91;
    public static final String[] SHELL_SHAPE = new String[]{"Sphere", "Dome", "Pillar", "Box", "Ring"};
    public static final String[] FX_COLOR = new String[]{"Steel", "Fire", "Ice", "Lightning", "Necro", "Earth", "Sorcery", "Healing", "Arcane", "Blood", "Shadow", "Wind", "Holy", "Poison"};
    public static final String[] PATTERN = new String[]{"Runes", "Hexes", "Spikes"};
    public static final String[] AMBIENT = new String[]{"Silence", "Portal Hum", "Deep Cave", "Elder Drone", "Beacon", "Bells"};
    public static final String[] BARRIER = new String[]{"Trap everyone", "Open", "Repel enemies"};
    public static final String[] BEND_MODE = new String[]{"steer only", "catch enemy shots", "reflect enemy shots"};
    public static final String[] AMP_FROM = new String[]{"anyone", "you only"};
    public static final String[] TERRAIN_KIND = new String[]{"Ring Wall", "Ice Floor", "Stone Pillars", "Magma Ring", "Web Floor"};
    public static final String[] YES_NO = new String[]{"no", "yes"};
    public static final int MAX_NODES = 64;
    public static final int MAX_BLOCKS = 40;
    public static final int BASE_NODES = 6;
    public static final int MAGIC_PER_NODE = 8;
    public static final String[] STATUS = new String[]{"Burning", "Chilled", "Frozen", "Shocked", "Wet", "Drained", "Staggered", "Exposed", "Radiant", "Poisoned"};
    public static final String[] CMP = new String[]{"<", ">", "=", "<=", ">="};
    public static final String[] MATH = new String[]{"+", "-", "x", "/", "min", "max"};
    public static final String[] LOGIC = new String[]{"and", "or", "not a"};
    public static final String[] WORLD = new String[]{"Night", "Raining", "I'm sneaking", "I'm in water", "I'm on the ground", "I'm below half HP"};
    public static final Def[] DEFS = new Def[128];
    public static final List<Def> LIST = new ArrayList<Def>();
    public static final int ON_CAST = 0;
    public static final int ON_KILL = 1;
    public static final int EVERY = 2;
    public static final int ON_HURT = 3;
    public static final int ON_MELEE = 4;
    public static final int ON_PARRY = 5;
    public static final int ON_DODGE = 6;
    public static final int IF = 10;
    public static final int CHANCE = 11;
    public static final int REPEAT = 12;
    public static final int FOR_EACH = 13;
    public static final int DELAY = 14;
    public static final int SEQUENCE = 15;
    public static final int CAST_SPELL = 16;
    public static final int CASTER = 20;
    public static final int AIM = 21;
    public static final int POS_OF = 22;
    public static final int NEAREST = 23;
    public static final int HP = 24;
    public static final int DIST = 25;
    public static final int HAS_STATUS = 26;
    public static final int COUNT = 27;
    public static final int MANA = 28;
    public static final int NUMBER = 29;
    public static final int COMPARE = 30;
    public static final int MATHS = 31;
    public static final int LOGICS = 32;
    public static final int RANDOM = 33;
    public static final int WORLDQ = 34;
    public static final int IS_BOSS = 35;
    public static final int OFFSET = 36;
    public static final int RINGS = 37;
    public static final int SHAPE = 40;
    public static final int STATUSA = 41;
    public static final int DAMAGE = 42;
    public static final int HEAL = 43;
    public static final int SHIELD = 44;
    public static final int BLINK = 45;
    public static final int PUSH = 46;
    public static final int ZONE = 47;
    public static final int RESTORE = 49;
    public static final int ART = 48;
    public static final int SWAP = 50;
    public static final int VORTEX = 51;
    public static final int TURRET = 52;
    public static final int BUFF = 53;
    public static final int DOMAIN = 54;
    public static final int STACK = 55;
    public static final int MIRAGE = 56;
    public static final String[] BUFF_EFFECTS = new String[]{"Speed", "Haste", "Invisibility", "Slowness", "Levitation", "Blindness"};
    public String name = "New Spell";
    public final List<Node> nodes = new ArrayList<Node>();
    public NBTTagCompound blocks;
    public static final String[] TEMPLATE;

    private static Object[] a(Object ... o) {
        return o;
    }

    private static void def(Def d) {
        SpellGraph.DEFS[d.id] = d;
        LIST.add(d);
    }

    private static String[] elems() {
        return Magic.ELEMENT_NAME;
    }

    private static String[] slotEl2() {
        String[] s = new String[9];
        s[0] = "none";
        for (int i = 0; i < 8; ++i) {
            s[i + 1] = "Element " + (i + 1);
        }
        return s;
    }

    public Node add(int type, int x, int y) {
        Node n = new Node(type, x, y);
        this.nodes.add(n);
        return n;
    }

    public void link(int from, int op, int to, int ip) {
        this.nodes.get((int)to).link[ip] = from * 16 + op;
    }

    public void remove(int idx) {
        this.nodes.remove(idx);
        for (Node n : this.nodes) {
            for (int i = 0; i < n.link.length; ++i) {
                int l = n.link[i];
                if (l < 0) continue;
                int src = l / 16;
                if (src == idx) {
                    n.link[i] = -1;
                    continue;
                }
                if (src <= idx) continue;
                n.link[i] = l - 16;
            }
        }
    }

    public SpellGraph copy() {
        return SpellGraph.fromNBT(this.toNBT());
    }

    public NBTTagCompound toNBT() {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("name", this.name);
        NBTTagList l = new NBTTagList();
        for (Node n : this.nodes) {
            NBTTagCompound c = new NBTTagCompound();
            c.setByte("t", (byte)n.type);
            c.setShort("x", (short)n.x);
            c.setShort("y", (short)n.y);
            c.setIntArray("p", n.p);
            c.setIntArray("l", n.link);
            l.appendTag(c);
        }
        t.setTag("n", l);
        if (this.blocks != null) {
            t.setTag("blk", this.blocks);
        }
        return t;
    }

    public static SpellGraph fromNBT(NBTTagCompound t) {
        NBTTagCompound blk;
        SpellGraph g = new SpellGraph();
        if (t == null) {
            return g;
        }
        g.name = t.getString("name");
        if (g.name.length() > 24) {
            g.name = g.name.substring(0, 24);
        }
        NBTTagList l = t.getTagList("n", 10);
        for (int i = 0; i < l.tagCount() && i < 64; ++i) {
            NBTTagCompound c = l.getCompoundTagAt(i);
            int type = c.getByte("t");
            if (type < 0 || type >= DEFS.length || DEFS[type] == null) {
                type = 29;
            }
            Node n = new Node(type, c.getShort("x"), c.getShort("y"));
            int[] p = c.getIntArray("p");
            Def d = DEFS[type];
            for (int k = 0; k < n.p.length && k < p.length; ++k) {
                n.p[k] = Math.max(d.params[k].min, Math.min(d.params[k].max, p[k]));
            }
            int[] ln = c.getIntArray("l");
            for (int k = 0; k < n.link.length && k < ln.length; ++k) {
                n.link[k] = ln[k];
            }
            g.nodes.add(n);
        }
        if (t.hasKey("blk", 10) && (blk = t.getCompoundTag("blk")).toString().length() <= 16000) {
            g.blocks = blk.copy();
        }
        for (Node n : g.nodes) {
            for (int k = 0; k < n.link.length; ++k) {
                if (g.linkOk(n, k)) continue;
                n.link[k] = -1;
            }
        }
        return g;
    }

    boolean linkOk(Node n, int k) {
        int lk = n.link[k];
        if (lk < 0) {
            return true;
        }
        int src = lk / 16;
        int op = lk % 16;
        if (src < 0 || src >= this.nodes.size()) {
            return false;
        }
        Def sd = this.nodes.get(src).def();
        return op < sd.out.length && sd.out[op] == n.def().in[k];
    }

    public String toCode() {
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            CompressedStreamTools.writeCompressed((NBTTagCompound)this.toNBT(), (OutputStream)o);
            return "UA2:" + Base64.getEncoder().encodeToString(o.toByteArray());
        }
        catch (Exception e) {
            return "";
        }
    }

    public static SpellGraph fromCode(String code) {
        try {
            String s = code.trim();
            if (!s.startsWith("UA2:") || s.length() > 12000) {
                return null;
            }
            byte[] b = Base64.getDecoder().decode(s.substring(4));
            return SpellGraph.fromNBT(CompressedStreamTools.readCompressed((InputStream)new ByteArrayInputStream(b)));
        }
        catch (Exception e) {
            return null;
        }
    }

    public static int maxNodes(int magic) {
        return Math.min(40, 6 + magic / 8);
    }

    public int used() {
        int n = 0;
        for (Node x : this.nodes) {
            if (x.def().cat == 2 || x.def().cat == 4 || x.type == 15) continue;
            ++n;
        }
        return n;
    }

    public String check(int magic, int runeSlots) {
        if (this.used() > SpellGraph.maxNodes(magic)) {
            return "Too many blocks: " + this.used() + "/" + SpellGraph.maxNodes(magic) + " (one more every " + 8 + " Magic; a Rune Focus in hand adds 32 Magic).";
        }
        if (this.nodes.size() > 64) {
            return "Too many nodes (64 at most, values included).";
        }
        int mr = this.maxRings();
        if (mr > 5 && mr < 10) {
            return "Max rings: up to 5, or 10 for a Grimoire Ultimate.";
        }
        boolean event = false;
        int seqCount = 0;
        for (Node n : this.nodes) {
            if ((n.def().ctx & 1) == 0) {
                return n.def().name + " only works in a Domain Weave.";
            }
        }
        for (Node n : this.nodes) {
            int r2;
            int r1;
            if (n.def().cat == 0) {
                event = true;
            }
            if (n.type == 15 && ++seqCount > 12) {
                return "Too many Sequence nodes (12 at most).";
            }
            if (n.type != 40) continue;
            int r0 = n.p[6];
            int runes = (r0 >= 0 ? 1 : 0) + ((r1 = n.p[7]) >= 0 ? 1 : 0) + ((r2 = n.p.length > 8 ? n.p[8] : -1) >= 0 ? 1 : 0);
            if (runes > runeSlots) {
                return "Rune slots: " + runeSlots + " (one more every " + 40 + " Magic; a Rune Focus in hand adds one).";
            }
            if (r0 >= 0 && (r0 == r1 || r0 == r2) || r1 >= 0 && r1 == r2) {
                return "The same rune twice on one shape.";
            }
            if (n.p[2] < 0 || n.p[1] != n.p[2]) continue;
            return "Second element must differ from the first.";
        }
        if (!event) {
            return "Add an event node (On Cast...).";
        }
        if (this.cyclic()) {
            return "Wires cannot form a loop: use Repeat instead.";
        }
        return null;
    }

    /** Law points a domain may spend: grows with the best main stat of an unlocked domain path. */
    public static int domainBudget(int stat) {
        Balance.Config c = Balance.get();
        return Math.min(c.domainWeaveMax, c.domainWeaveBase + Math.max(0, stat) / Math.max(1, c.domainWeavePerPoint));
    }

    /** The Shell node of a Domain Weave, or null. */
    public Node shell() {
        for (Node n : this.nodes) {
            if (n.type == 80) {
                return n;
            }
        }
        return null;
    }

    /** Points the Shell, Rule and Terrain nodes cost (the domain's weight W). */
    public int domainPoints() {
        int w = 0;
        for (Node n : this.nodes) {
            w += SpellGraph.ruleCost(n);
        }
        return w;
    }

    public static int ruleCost(Node n) {
        int[] p = n.p;
        switch (n.type) {
            case 80: {
                return new int[]{0, 0, 1, 1, 2}[p[0]] + Math.max(0, p[1] - 16) / 3 + Math.max(0, p[2] - 12) / 2 + new int[]{1, 0, 3}[p[6]];
            }
            case 81: {
                return 2 * p[0] + (p[1] > 0 ? 3 : 0);
            }
            case 82: {
                return 3 * Math.abs(p[0]) + 2 * p[1];
            }
            case 83: {
                return (p[0] + 5) / 10 + (p[1] + 5) / 10;
            }
            case 84: {
                return p[1] == 1 ? (p[0] + 7) / 8 : (p[0] + 3) / 4;
            }
            case 85: {
                return (p[0] + 5) / 6;
            }
            case 86: {
                return (p[0] + 3) / 4 + p[1] / 2;
            }
            case 87: {
                return 3 * p[0] + 2 * p[1] + p[2];
            }
            case 88: {
                return 2 * p[0];
            }
            case 89: {
                return 8;
            }
            case 90: {
                return 2 + p[1] / 2;
            }
            case 91: {
                return new int[]{6, 4, 5, 7, 6}[p[0]] + 2 * (p[1] - 1);
            }
        }
        return 0;
    }

    /** Mana one run of a domain event node costs before the upkeep share. */
    public int eventCost(int i) {
        if (i < 0 || i >= this.nodes.size()) {
            return 0;
        }
        return Math.round(this.walk(i, 1.0f, 0, new HashMap<Integer, Float>()));
    }

    /** Null when this graph is a valid Domain Weave for the given main stat. */
    public String checkDomain(int stat) {
        int shells = 0;
        boolean[] seen = new boolean[DEFS.length];
        int seqCount = 0;
        for (Node n : this.nodes) {
            Def d = n.def();
            if ((d.ctx & 2) == 0) {
                return d.name + " cannot be used in a domain.";
            }
            if (n.type == 80) {
                ++shells;
            } else if (d.cat == 4 && seen[n.type]) {
                return "Only one " + d.name + " per domain.";
            }
            seen[n.type] = true;
            if (n.type == 15 && ++seqCount > 12) {
                return "Too many Sequence nodes (12 at most).";
            }
            if (n.type == 40 && n.p[2] >= 0 && n.p[1] == n.p[2]) {
                return "Second element must differ from the first.";
            }
        }
        if (shells != 1) {
            return "A domain needs exactly one Shell (Rules tab).";
        }
        if (this.used() > SpellGraph.maxNodes(stat)) {
            return "Too many blocks: " + this.used() + "/" + SpellGraph.maxNodes(stat) + " (one more every 8 of your main stat).";
        }
        if (this.nodes.size() > 64) {
            return "Too many nodes (64 at most, values included).";
        }
        int w = this.domainPoints();
        int b = SpellGraph.domainBudget(stat);
        if (w > b) {
            return "Too many law points: " + w + "/" + b + " (one more every " + Balance.get().domainWeavePerPoint + " of your main stat).";
        }
        if (this.cyclic()) {
            return "Wires cannot form a loop: use Repeat instead.";
        }
        return null;
    }

    public boolean cyclic() {
        int n = this.nodes.size();
        int[] state = new int[n];
        for (int i = 0; i < n; ++i) {
            if (state[i] != 0 || !this.dfs(i, state)) continue;
            return true;
        }
        return false;
    }

    private boolean dfs(int i, int[] state) {
        state[i] = 1;
        for (int j = 0; j < this.nodes.size(); ++j) {
            Node m = this.nodes.get(j);
            for (int k = 0; k < m.link.length; ++k) {
                if (m.link[k] < 0 || m.link[k] / 16 != i || state[j] != 1 && (state[j] != 0 || !this.dfs(j, state))) continue;
                return true;
            }
        }
        state[i] = 2;
        return false;
    }

    public List<Integer> next(int from, int op) {
        ArrayList<Integer> r = new ArrayList<Integer>();
        int key = from * 16 + op;
        for (int j = 0; j < this.nodes.size(); ++j) {
            Node m = this.nodes.get(j);
            for (int k = 0; k < m.link.length; ++k) {
                if (m.def().in[k] != 0 || m.link[k] != key) continue;
                r.add(j);
            }
        }
        return r;
    }

    public static Magic.Spell shapeSpell(Node n) {
        Magic.Spell s = new Magic.Spell();
        s.shape = n.p[0];
        s.which = n.p[1];
        s.which2 = n.p[2];
        s.pw = n.p[3];
        s.sz = n.p[4];
        s.sp = n.p[5];
        s.rune[0] = n.p[6];
        s.rune[1] = n.p[7];
        s.rune[2] = n.p.length > 8 ? n.p[8] : -1;
        return s;
    }

    private static int actionCost(Node n) {
        switch (n.type) {
            case 40: {
                Magic.Spell s = SpellGraph.shapeSpell(n);
                float eff = (float)s.pw + Magic.statScale(s.sz) + (float)s.sp;
                float c = (float)Magic.baseCost(s.shape) * (1.0f + 0.05f * eff);
                c *= s.which2 >= 0 ? 1.3f : 1.0f;
                return Math.round(c *= 1.0f + 0.12f * (float)s.runes());
            }
            case 41: {
                return 4;
            }
            case 42: 
            case 43: {
                return 2 * n.p[0];
            }
            case 44: {
                return 4 * n.p[0] + n.p[1] / 2;
            }
            case 45: {
                return 4 + n.p[0];
            }
            case 46: {
                return 2 + Math.abs(n.p[0]) / 2;
            }
            case 47: {
                return 3 * n.p[1] + 2 * n.p[2];
            }
            case 16: {
                return 12;
            }
            case 48: {
                return SpellArts.ART_COST[Math.max(0, Math.min(SpellArts.ART.length - 1, n.p[0]))];
            }
            case 49: {
                return n.p[0];
            }
            case 50: {
                return 10;
            }
            case 51: {
                return 3 * n.p[1] + 2 * n.p[2];
            }
            case 52: {
                return 8 + 2 * n.p[1];
            }
            case 53: {
                return 5 + n.p[1];
            }
            case 54: {
                return 12 + 2 * n.p[1] + n.p[2];
            }
            case 55: {
                return 4;
            }
            case 56: {
                return 10 + n.p[1];
            }
        }
        return 0;
    }

    public int cost() {
        float total = 0.0f;
        for (int i = 0; i < this.nodes.size(); ++i) {
            float mul;
            Node n = this.nodes.get(i);
            if (n.def().cat != 0) continue;
            float f = mul = n.type == 2 ? 0.4f + 0.6f * (float)n.p[1] : 1.0f;
            if (n.type == 1 || n.type == 3 || n.type == 4 || n.type == 5 || n.type == 6) {
                mul = 0.5f;
            }
            total += this.walk(i, mul, 0, new HashMap<Integer, Float>());
        }
        return Math.max(1, Math.round(total));
    }

    private float walk(int i, float mul, int depth, Map<Integer, Float> billed) {
        if (depth > 64) {
            return 0.0f;
        }
        float prev = billed.getOrDefault(i, Float.valueOf(0.0f)).floatValue();
        if (prev >= mul * 8.0f) {
            return 0.0f;
        }
        billed.put(i, Float.valueOf(prev + mul));
        Node n = this.nodes.get(i);
        float c = (float)SpellGraph.actionCost(n) * mul;
        Def d = n.def();
        for (int op = 0; op < d.out.length; ++op) {
            if (d.out[op] != 0) continue;
            float m = mul;
            if (n.type == 12 && op == 0) {
                m *= (float)n.p[0];
            } else if (n.type == 13 && op == 0) {
                m *= 1.0f + 0.5f * (float)(n.p[1] - 1);
            } else if (n.type == 40 && (op == 1 || op == 4) || n.type == 48 && (op == 1 || op == 3)) {
                m *= 0.8f;
            } else if (n.type == 10 || n.type == 11) {
                m *= 0.7f;
            } else if (n.type == 55 && op == 1) {
                m *= 0.5f;
            }
            for (int j : this.next(i, op)) {
                c += this.walk(j, m, depth + 1, billed);
            }
        }
        return c;
    }

    public int cooldown() {
        return this.cooldown(this.cost());
    }

    public int cooldown(int cost) {
        int cd = 10;
        for (Node n : this.nodes) {
            if (n.type == 40) {
                cd = Math.max(cd, SpellGraph.shapeSpell(n).cooldown());
                continue;
            }
            if (n.type != 48) continue;
            cd = Math.max(cd, SpellArts.ART_CD[Math.max(0, Math.min(SpellArts.ART.length - 1, n.p[0]))]);
        }
        return Math.max(cd, 10 + Math.round(Math.min(600.0f, (float)Math.sqrt(Math.max(1, cost)) * 14.0f)));
    }

    public int eventMask() {
        int m = 0;
        for (Node n : this.nodes) {
            if (n.def().cat != 0 || n.type >= 32) continue;
            m |= 1 << n.type;
        }
        return m;
    }

    public int maxRings() {
        for (Node n : this.nodes) {
            if (n.type != 0 || n.p.length <= 0) continue;
            return n.p[0];
        }
        return 0;
    }

    public Node mainShape() {
        for (Node n : this.nodes) {
            if (n.type != 40) continue;
            return n;
        }
        return null;
    }

    public static SpellGraph fromLegacy(Magic.Spell s, int[] slotElements) {
        return SpellBlocks.compile(SpellBlocks.fromLegacy(s, slotElements), s.valid() ? Magic.SHAPE[s.shape] : "Bolt");
    }

    public static SpellGraph template(int i) {
        return SpellBlocks.compile(SpellBlocks.template(i), TEMPLATE[i]);
    }

    static {
        String[] el = SpellGraph.elems();
        String[] el2 = new String[el.length + 1];
        el2[0] = "none";
        System.arraycopy(el, 0, el2, 1, el.length);
        String[] runes = new String[Magic.RUNE.length + 1];
        runes[0] = "none";
        System.arraycopy(Magic.RUNE, 0, runes, 1, Magic.RUNE.length);
        String[] slotEl = new String[8];
        for (int i = 0; i < slotEl.length; ++i) {
            slotEl[i] = "Element " + (i + 1);
        }
        SpellGraph.def(new Def(0, 0, "On Cast", "Runs when you cast this spell. Max rings 0 = instant; more = hold the key to charge rings (0.6 s each, +25% damage and +10% size per ring). Up to 5, or exactly 10 for a Grimoire Ultimate.", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "caster", 1, "aim", 2), new Param("max rings", 0, 10, 0)));
        SpellGraph.def(new Def(1, 0, "On Kill", "Runs when something this spell hurt dies (within 10 s).", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "victim", 1, "at", 2), new Param[0]));
        SpellGraph.def(new Def(2, 0, "Every X s", "After the cast, runs again and again.", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "index", 3), new Param("tenths of s", 5, 50, 10), new Param("times", 1, 10, 3)));
        SpellGraph.def(new Def(3, 0, "When Hurt", "Ward: runs by itself when you get hurt (uses this spell's cooldown and mana).", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "attacker", 1), new Param[0]));
        SpellGraph.def(new Def(4, 0, "On Melee Hit", "Spell-Blade: runs when your melee strike hits an enemy (50% mana, respects cooldown).", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "target", 1, "hit at", 2), new Param[0]));
        SpellGraph.def(new Def(5, 0, "On Parry", "Counter: runs at 50% mana when you land a Perfect Parry!", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "attacker", 1, "at", 2), new Param[0]));
        SpellGraph.def(new Def(6, 0, "On Dodge", "Mobility: runs when you Dodge Dash, passing the point you dashed from.", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "from", 2), new Param[0]));
        SpellGraph.def(new Def(10, 1, "If", "Goes one way or the other.", SpellGraph.a("do", 0, "cond", 4), SpellGraph.a("true", 0, "false", 0), new Param[0]));
        SpellGraph.def(new Def(11, 1, "Chance", "Random split.", SpellGraph.a("do", 0), SpellGraph.a("yes", 0, "no", 0), new Param("percent", 1, 100, 50)));
        SpellGraph.def(new Def(12, 1, "Repeat", "Runs 'loop' N times, then 'done'.", SpellGraph.a("do", 0), SpellGraph.a("loop", 0, "done", 0, "index", 3), new Param("times", 1, 8, 3), new Param("gap ticks", 0, 20, 4)));
        SpellGraph.def(new Def(13, 1, "For Each Enemy", "Runs 'loop' once per enemy near a point.", SpellGraph.a("do", 0, "center", 2), SpellGraph.a("loop", 0, "done", 0, "target", 1), new Param("radius", 1, 12, 6), new Param("max", 1, 10, 3)));
        SpellGraph.def(new Def(14, 1, "Delay", "Waits, then continues.", SpellGraph.a("do", 0), SpellGraph.a("then", 0), new Param("tenths of s", 1, 50, 10)));
        SpellGraph.def(new Def(15, 1, "Sequence", "Runs 1, then 2, then 3.", SpellGraph.a("do", 0), SpellGraph.a("1", 0, "2", 0, "3", 0), new Param[0]));
        SpellGraph.def(new Def(16, 1, "Cast Spell", "Casts another of your spells from a point (50% of its mana, once per cast).", SpellGraph.a("do", 0, "from", 2, "toward", 2), SpellGraph.a("then", 0), new Param("spell", 1, 6, 1)));
        SpellGraph.def(new Def(20, 2, "Caster", "You.", SpellGraph.a(new Object[0]), SpellGraph.a("you", 1), new Param[0]));
        SpellGraph.def(new Def(21, 2, "Aim Point", "Where you are looking (block or enemy).", SpellGraph.a(new Object[0]), SpellGraph.a("point", 2), new Param("range", 4, 32, 16)));
        SpellGraph.def(new Def(22, 2, "Position Of", "The middle of an entity.", SpellGraph.a("entity", 1), SpellGraph.a("point", 2), new Param[0]));
        SpellGraph.def(new Def(23, 2, "Nearest Enemy", "The closest enemy to a point (not the given one).", SpellGraph.a("near", 2, "skip", 1), SpellGraph.a("enemy", 1), new Param("radius", 2, 16, 8)));
        SpellGraph.def(new Def(24, 2, "HP %", "Health of an entity, 0-100.", SpellGraph.a("of", 1), SpellGraph.a("%", 3), new Param[0]));
        SpellGraph.def(new Def(25, 2, "Distance", "Blocks between two points.", SpellGraph.a("a", 2, "b", 2), SpellGraph.a("blocks", 3), new Param[0]));
        SpellGraph.def(new Def(26, 2, "Has Status", "Is the entity burning, frozen, wet...?", SpellGraph.a("entity", 1), SpellGraph.a("yes", 4), new Param("status", 0, STATUS.length - 1, 4, STATUS, 0)));
        SpellGraph.def(new Def(27, 2, "Enemies Near", "How many enemies around a point.", SpellGraph.a("center", 2), SpellGraph.a("count", 3), new Param("radius", 1, 16, 6)));
        SpellGraph.def(new Def(28, 2, "My Mana %", "Your mana, 0-100.", SpellGraph.a(new Object[0]), SpellGraph.a("%", 3), new Param[0]));
        SpellGraph.def(new Def(29, 2, "Number", "A fixed number.", SpellGraph.a(new Object[0]), SpellGraph.a("n", 3), new Param("value", -100, 100, 30)));
        SpellGraph.def(new Def(30, 2, "Compare", "Compares two numbers.", SpellGraph.a("a", 3, "b", 3), SpellGraph.a("yes", 4), new Param("op", 0, CMP.length - 1, 0, CMP, 0), new Param("b if empty", -100, 100, 30)));
        SpellGraph.def(new Def(31, 2, "Math", "Adds, subtracts...", SpellGraph.a("a", 3, "b", 3), SpellGraph.a("n", 3), new Param("op", 0, MATH.length - 1, 0, MATH, 0)));
        SpellGraph.def(new Def(32, 2, "Logic", "and / or / not.", SpellGraph.a("a", 4, "b", 4), SpellGraph.a("yes", 4), new Param("op", 0, LOGIC.length - 1, 0, LOGIC, 0)));
        SpellGraph.def(new Def(33, 2, "Random", "A random number 0-100.", SpellGraph.a(new Object[0]), SpellGraph.a("n", 3), new Param[0]));
        SpellGraph.def(new Def(34, 2, "Check", "Night, rain, sneaking, in water...", SpellGraph.a(new Object[0]), SpellGraph.a("yes", 4), new Param("what", 0, WORLD.length - 1, 0, WORLD, 0)));
        SpellGraph.def(new Def(35, 2, "Is Boss", "Is the entity a boss?", SpellGraph.a("entity", 1), SpellGraph.a("yes", 4), new Param[0]));
        SpellGraph.def(new Def(37, 2, "Rings", "How many rings this cast was charged with (0 = instant).", SpellGraph.a(new Object[0]), SpellGraph.a("rings", 3), new Param[0]));
        SpellGraph.def(new Def(36, 2, "Offset", "Moves a point up and forward (your facing).", SpellGraph.a("point", 2), SpellGraph.a("point", 2), new Param("up", -8, 16, 6), new Param("forward", -8, 8, 0)));
        SpellGraph.def(new Def(40, 3, "Cast Shape", "Casts one of the 14 shapes. 'on hit' runs for every enemy it hits.", SpellGraph.a("do", 0, "from", 2, "toward", 2, "target", 1), SpellGraph.a("then", 0, "on hit", 0, "hit", 1, "hit at", 2, "on end", 0, "end at", 2), new Param("shape", 0, Magic.SHAPE.length - 1, 0, Magic.SHAPE, 0), new Param("element", 0, Magic.ELEMENT.length - 1, 0, el, 0), new Param("2nd element", -1, Magic.ELEMENT.length - 1, -1, el2, -1), new Param("power", 0, 999, 5), new Param("size", 0, Magic.SIZE_CAP, 3), new Param("speed", 0, 10, 3), new Param("rune", -1, Magic.RUNE.length - 1, -1, runes, -1), new Param("rune 2", -1, Magic.RUNE.length - 1, -1, runes, -1), new Param("rune 3", -1, Magic.RUNE.length - 1, -1, runes, -1)));
        SpellGraph.def(new Def(41, 3, "Apply Status", "Puts an element status on an entity.", SpellGraph.a("do", 0, "target", 1), SpellGraph.a("then", 0), new Param("element", 0, Magic.ELEMENT.length - 1, 0, el, 0)));
        SpellGraph.def(new Def(42, 3, "Damage", "Magic damage (grows with Magic).", SpellGraph.a("do", 0, "target", 1), SpellGraph.a("then", 0), new Param("amount", 1, 20, 4)));
        SpellGraph.def(new Def(43, 3, "Heal", "Heals (you if no target). Enemies are never healed.", SpellGraph.a("do", 0, "target", 1), SpellGraph.a("then", 0), new Param("amount", 1, 20, 4)));
        SpellGraph.def(new Def(44, 3, "Shield", "Absorption hearts (you if no target).", SpellGraph.a("do", 0, "target", 1), SpellGraph.a("then", 0), new Param("strength", 1, 4, 1), new Param("seconds", 2, 20, 8)));
        SpellGraph.def(new Def(45, 3, "Blink To", "Teleports you toward a point.", SpellGraph.a("do", 0, "to", 2), SpellGraph.a("then", 0), new Param("max blocks", 2, 16, 8)));
        SpellGraph.def(new Def(46, 3, "Push / Pull", "Pushes away from a point (negative pulls).", SpellGraph.a("do", 0, "target", 1, "from", 2), SpellGraph.a("then", 0), new Param("strength", -10, 10, 5)));
        SpellGraph.def(new Def(47, 3, "Zone", "A lingering field that hurts enemies every 0.5 s.", SpellGraph.a("do", 0, "at", 2), SpellGraph.a("then", 0), new Param("element", 0, Magic.ELEMENT.length - 1, 0, el, 0), new Param("radius", 1, 6, 3), new Param("seconds", 1, 10, 4)));
        SpellGraph.def(new Def(48, 3, "Arcane Art", "One of your learned Arcane Arts (from Arcane Scrolls).", SpellGraph.a("do", 0, "at", 2), SpellGraph.a("then", 0, "on hit", 0, "hit", 1, "on end", 0, "end at", 2), new Param("art", 0, SpellArts.ART.length - 1, 0, SpellArts.ART, 0)));
        SpellGraph.def(new Def(49, 3, "Restore Mana", "Gives mana back (at most 30 per cast).", SpellGraph.a("do", 0), SpellGraph.a("then", 0), new Param("amount", 1, 20, 5)));
        SpellGraph.def(new Def(50, 3, "Swap Position", "Swaps your position with the target entity.", SpellGraph.a("do", 0, "target", 1), SpellGraph.a("then", 0), new Param[0]));
        SpellGraph.def(new Def(51, 3, "Pull Vortex", "A gravity vortex that pulls nearby enemies to the center.", SpellGraph.a("do", 0, "at", 2), SpellGraph.a("then", 0), new Param("element", 0, Magic.ELEMENT.length - 1, 0, el, 0), new Param("radius", 3, 9, 5), new Param("seconds", 2, 8, 4)));
        SpellGraph.def(new Def(52, 3, "Arcane Turret", "Places a floating crystal turret that shoots nearby enemies.", SpellGraph.a("do", 0, "at", 2), SpellGraph.a("then", 0), new Param("element", 0, Magic.ELEMENT.length - 1, 0, el, 0), new Param("seconds", 3, 10, 6)));
        SpellGraph.def(new Def(53, 3, "Buff / Debuff", "Applies Speed/Haste/Invis to allies or Slow/Levitation/Blind to enemies.", SpellGraph.a("do", 0, "target", 1), SpellGraph.a("then", 0), new Param("effect", 0, BUFF_EFFECTS.length - 1, 0, BUFF_EFFECTS, 0), new Param("seconds", 2, 15, 6)));
        SpellGraph.def(new Def(54, 3, "Domain Circle", "Opens an Elemental Domain (-40% Mana, +1 Ring, Co-op Resonance!).", SpellGraph.a("do", 0, "at", 2), SpellGraph.a("then", 0), new Param("element", 0, Magic.ELEMENT.length - 1, 0, el, 0), new Param("radius", 4, 9, 6), new Param("seconds", 4, 12, 8)));
        SpellGraph.def(new Def(55, 3, "Mark Stack", "Adds 1 mark to target; when it reaches N stacks, clears and triggers 'detonate'!", SpellGraph.a("do", 0, "target", 1), SpellGraph.a("then", 0, "detonate", 0), new Param("stacks", 2, 5, 3)));
        SpellGraph.def(new Def(56, 3, "Mirage Clone", "Summons an illusion that taunts nearby mobs and explodes on contact.", SpellGraph.a("do", 0, "at", 2), SpellGraph.a("then", 0), new Param("element", 0, Magic.ELEMENT.length - 1, 0, el, 0), new Param("seconds", 2, 8, 4)));
        // ---- Domain Weave: what may be used where
        for (Def d : LIST) {
            boolean shared = d.cat == 1 && d.id != 16 || d.cat == 2 && d.id != 37 || d.cat == 3 && d.id != 48 && d.id != 49 && d.id != 54;
            d.ctx = shared ? 3 : 1;
        }
        SpellGraph.def(new Def(64, 0, "On Expand", "Domain: runs once when the domain opens (paid by the expansion itself).", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "center", 2, "you", 1), new Param[0]).in(2));
        SpellGraph.def(new Def(65, 0, "Pulse", "Domain: runs every few seconds while the domain is open.", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "index", 3), new Param("seconds", 1, 10, 3)).in(2));
        SpellGraph.def(new Def(66, 0, "Enemy Enters", "Domain: runs for every enemy that is caught inside (once each, up to 6 a tick).", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "enemy", 1, "at", 2), new Param[0]).in(2));
        SpellGraph.def(new Def(67, 0, "Enemy Dies Inside", "Domain: runs when an enemy dies inside the domain.", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "victim", 1, "at", 2), new Param[0]).in(2));
        SpellGraph.def(new Def(68, 0, "Ally Hurt Inside", "Domain: runs when you or a player inside gets hurt (at most twice a second).", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "attacker", 1, "ally", 1), new Param[0]).in(2));
        SpellGraph.def(new Def(69, 0, "On Collapse", "Domain: runs as the domain closes (or breaks).", SpellGraph.a(new Object[0]), SpellGraph.a("then", 0, "center", 2, "enemies", 3), new Param[0]).in(2));
        SpellGraph.def(new Def(70, 2, "Domain Center", "The middle of your domain, on its floor.", SpellGraph.a(new Object[0]), SpellGraph.a("center", 2), new Param[0]).in(2));
        SpellGraph.def(new Def(71, 2, "Time Left", "Seconds before your domain closes.", SpellGraph.a(new Object[0]), SpellGraph.a("s", 3), new Param[0]).in(2));
        SpellGraph.def(new Def(72, 2, "Enemies Inside", "How many enemies are caught in your domain.", SpellGraph.a(new Object[0]), SpellGraph.a("count", 3), new Param[0]).in(2));
        SpellGraph.def(new Def(73, 2, "Domain Strength", "Your domain's clash strength.", SpellGraph.a(new Object[0]), SpellGraph.a("n", 3), new Param[0]).in(2));
        SpellGraph.def(new Def(80, 4, "Shell", "The domain itself: its shape, size, length, colour, floor, sound and barrier. Its name is the weave's name. Exactly one.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("shape", 0, 4, 0, SHELL_SHAPE, 0), new Param("radius", 6, 32, 18), new Param("seconds", 8, 25, 15), new Param("colour", 0, 13, 8, FX_COLOR, 0), new Param("floor", 0, 2, 0, PATTERN, 0), new Param("sound", 0, 5, 1, AMBIENT, 0), new Param("barrier", 0, 2, 0, BARRIER, 0)).in(2));
        SpellGraph.def(new Def(81, 4, "Bend", "Rule: your projectiles bend toward enemies inside; can also catch or reflect enemy shots.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("strength", 1, 3, 2), new Param("enemy shots", 0, 2, 0, BEND_MODE, 0)).in(2));
        SpellGraph.def(new Def(82, 4, "Gravity", "Rule: + lifts enemies off the ground (they take +10% per level), - presses them down; crash slams the lifted ones when it ends.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("force", -2, 2, 2), new Param("crash", 0, 1, 1, YES_NO, 0)).in(2));
        SpellGraph.def(new Def(83, 4, "Time Flow", "Rule: enemies inside move slower, players inside faster.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("enemy slow %", 0, 60, 30), new Param("ally haste %", 0, 40, 0)).in(2));
        SpellGraph.def(new Def(84, 4, "Amplify", "Rule: enemies inside take more damage (from anyone, or only from you).", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("percent", 5, 40, 20), new Param("from", 0, 1, 0, AMP_FROM, 0)).in(2));
        SpellGraph.def(new Def(85, 4, "Shared Pain", "Rule: players inside take less; the rest is split among enemies inside.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("percent moved", 10, 60, 50)).in(2));
        SpellGraph.def(new Def(86, 4, "Chain", "Rule: enemies that die inside explode for part of their max HP (8 a second at most).", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("percent", 5, 30, 25), new Param("radius", 2, 6, 4)).in(2));
        SpellGraph.def(new Def(87, 4, "Sanctuary", "Rule: players inside regain health, mana and stamina every second.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("health/s", 0, 4, 1), new Param("mana/s", 0, 4, 0), new Param("stamina/s", 0, 6, 0)).in(2));
        SpellGraph.def(new Def(88, 4, "Reach", "Rule: longer melee reach while you stand inside.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("blocks", 1, 3, 2)).in(2));
        SpellGraph.def(new Def(89, 4, "Seal", "Rule: enemies inside cannot shoot: their new projectiles fade at once.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param[0]).in(2));
        SpellGraph.def(new Def(90, 4, "Element Tick", "Rule: every 2 s, an element status lands on every enemy inside.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("element", 0, Magic.ELEMENT.length - 1, 0, el, 0), new Param("power", 2, 10, 6)).in(2));
        SpellGraph.def(new Def(91, 4, "Terrain", "Rule: reshapes the ground for the domain's length (only air, grass, snow and water; never chests). Everything goes back when it closes.", SpellGraph.a(new Object[0]), SpellGraph.a(new Object[0]), new Param("kind", 0, 4, 0, TERRAIN_KIND, 0), new Param("density", 1, 3, 2)).in(2));
        TEMPLATE = SpellBlocks.TEMPLATE;
    }

    public static final class Node {
        public int type;
        public int x;
        public int y;
        public int[] p;
        public int[] link;

        public Node(int type, int x, int y) {
            this.type = type;
            this.x = x;
            this.y = y;
            Def d = DEFS[type];
            this.p = new int[d.params.length];
            for (int i = 0; i < this.p.length; ++i) {
                this.p[i] = d.params[i].def;
            }
            this.link = new int[d.in.length];
            Arrays.fill(this.link, -1);
        }

        public Def def() {
            return DEFS[this.type];
        }
    }

    public static final class Def {
        public final int id;
        public final int cat;
        public final String name;
        public final String desc;
        public final String[] inName;
        public final String[] outName;
        public final int[] in;
        public final int[] out;
        public final Param[] params;
        /** IN_SPELL, IN_DOMAIN or both. */
        public int ctx = 1;

        Def in(int ctx) {
            this.ctx = ctx;
            return this;
        }

        Def(int id, int cat, String name, String desc, Object[] ins, Object[] outs, Param ... params) {
            int i;
            this.id = id;
            this.cat = cat;
            this.name = name;
            this.desc = desc;
            this.inName = new String[ins.length / 2];
            this.in = new int[ins.length / 2];
            for (i = 0; i < this.in.length; ++i) {
                this.inName[i] = (String)ins[2 * i];
                this.in[i] = (Integer)ins[2 * i + 1];
            }
            this.outName = new String[outs.length / 2];
            this.out = new int[outs.length / 2];
            for (i = 0; i < this.out.length; ++i) {
                this.outName[i] = (String)outs[2 * i];
                this.out[i] = (Integer)outs[2 * i + 1];
            }
            this.params = params;
        }
    }

    public static final class Param {
        public final String name;
        public final int min;
        public final int max;
        public final int def;
        public final String[] labels;
        public final int labelOffset;

        Param(String name, int min, int max, int def) {
            this(name, min, max, def, null, 0);
        }

        Param(String name, int min, int max, int def, String[] labels, int labelOffset) {
            this.name = name;
            this.min = min;
            this.max = max;
            this.def = def;
            this.labels = labels;
            this.labelOffset = labelOffset;
        }

        public String show(int v) {
            if (this.labels != null) {
                int i = v - this.labelOffset;
                return i >= 0 && i < this.labels.length ? this.labels[i] : "-";
            }
            return String.valueOf(v);
        }
    }
}

