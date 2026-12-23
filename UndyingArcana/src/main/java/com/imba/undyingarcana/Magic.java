/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Bench;
import com.imba.undyingarcana.Builds;
import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.CombatActive;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.SpellConstructs;
import com.imba.undyingarcana.SpellGraph;
import com.imba.undyingarcana.SpellSounds;
import com.imba.undyingarcana.SpellUltimate;
import com.imba.undyingarcana.SpellVM;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UndyingArcana;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class Magic {
    public static final String[] ELEMENT = new String[]{"fire", "ice", "lightning", "wind", "earth", "shadow", "holy", "poison"};
    public static final String[] ELEMENT_NAME = new String[]{"Fire", "Ice", "Lightning", "Wind", "Earth", "Shadow", "Light", "Poison"};
    public static final int[] ELEMENT_FX = new int[]{1, 2, 3, 11, 5, 10, 12, 13};
    public static final int[] ELEMENT_RGB = new int[]{16738858, 9429247, 16769370, 12580304, 11569744, 10119896, 16774320, 10147914};
    public static final String[] ELEMENT_DESC = new String[]{"Burns. Fire + Ice = Steam, + Wind = Firestorm, + Poison = Toxic Burst.", "Chills, 3 stacks freeze. Ice + Fire = Steam; Lightning or Earth on Frozen = Shatter.", "Shocks: the next hit arcs. Lightning on burning = Overload, on Frozen = Shatter.", "Pushes enemies. Wind on burning = Firestorm, on poisoned = Miasma.", "Staggers (+15% damage taken). Earth on Frozen = Shatter.", "Weakens and exposes. Shadow + Light = Eclipse.", "Burns undead, marks Radiant. Light + Shadow = Eclipse.", "Poison II. Poison on burning = Toxic Burst; Wind spreads it (Miasma)."};
    public static final String[] SHAPE = new String[]{"Bolt", "Blast", "Beam", "Nova", "Barrage", "Wall", "Orbit", "Trap", "Rain", "Chain", "Blink", "Shield", "Summon", "Shards", "Meteor", "Boomerang", "Grapple"};
    public static final String[] SHAPE_DESC = new String[]{"A fast projectile.", "An explosion where you aim (8 blocks).", "A piercing ray that pulses 4 times.", "A ring around you that pushes enemies away.", "Five bolts in a spread.", "A wall where you aim for 3s: enemies touching it are hurt and pushed back.", "Three orbs circle you for 4s.", "A rune on the ground that explodes when an enemy steps on it.", "Bolts rain on the area you aim at.", "A jolt that jumps between up to 4 enemies.", "Teleport forward and blast where you land.", "Absorption for you and allies near you.", "A spirit follows you for 8s and shoots enemies.", "Pieces fly out in every direction from a point (6-12 pieces, more with Size).", "Calls down a blazing meteor after 0.7s with a ground warning ring and massive AoE.", "A spinning elemental blade that flies out and boomerangs back, hitting twice.", "An arcane tether that pulls you to terrain or yanks enemies toward you."};
    private static final int[] BASE_COST = new int[]{10, 18, 22, 26, 20, 24, 22, 16, 30, 18, 20, 25, 35, 16, 34, 18, 16};
    private static final int[] BASE_CD = new int[]{30, 80, 100, 160, 120, 160, 160, 100, 200, 70, 120, 300, 400, 70, 220, 75, 90};
    private static final float[] BASE_DMG = new float[]{7.0f, 9.0f, 3.5f, 8.0f, 3.5f, 3.0f, 4.0f, 10.0f, 3.0f, 6.0f, 7.0f, 0.0f, 4.0f, 3.5f, 13.0f, 5.5f, 4.0f};
    public static final String[] RUNE = new String[]{"Pierce", "Homing", "Split", "Bounce", "Echo", "Linger", "Lifesteal", "Pull", "Knockback", "Delay", "Cluster", "Breaker"};
    public static final String[] RUNE_DESC = new String[]{"Bolts pass through 3 more enemies.", "Bolts curve towards enemies.", "Bolts split into 3 when they land.", "Bolts jump to 2 more enemies.", "The spell casts again 1s later at half damage.", "Impacts leave a burning field for 3s.", "Heal 15% of the damage dealt.", "Hits pull enemies to the impact.", "Hits throw enemies back.", "Impacts go off 1s later, 30% stronger.", "Impacts burst into 4 small explosions.", "Explosions break soft terrain (no tile entities or obsidian)."};
    public static final int SPELLS = 6;
    public static final int MAX_RUNES = 3;
    public static final int MAGIC_PER_RUNE = 40;
    public static final int[] SPELL_MAGIC = new int[]{0, 10, 25, 45, 70, 100};
    public static final int MAX_STAT = 999;
    public static final int POINTS = 15;
    public static final int MAX_POINT = 10;
    public static final int MAGIC_PER_ELEMENT = 20;
    public static final int MAX_ELEMENTS = 8;
    public static final int CHANGE_COST = 0;
    public static Item GRIMOIRE;
    public static Item PAGE;
    static final SkillCatalog.Info INFO;
    private static final Map<UUID, Slot[]> CACHE;
    private static final String[] W_KEY;
    private static final String[] S_KEY;
    public static final int[] MASTERY;
    private static final int HUD_HEAD = 11;
    private static final int HUD_SPELL = 13;
    private static final String SLAM_SHAPES = ",3,5,7,8,11,12,14,";
    public static final int RING_TICKS = 12;

    private Magic() {
    }

    static NBTTagCompound magicData(EntityPlayer p) {
        return Magic.mg(p);
    }

    private static NBTTagCompound mg(EntityPlayer p) {
        NBTTagCompound m;
        NBTTagCompound d = Stats.data(p);
        if (!d.hasKey("mg")) {
            m = new NBTTagCompound();
            m.setInteger("e1", -1);
            m.setInteger("e2", -1);
            m.setString("s0", "0,0,5,0,5");
            m.setString("s1", "1,0,6,6,0");
            m.setString("s2", "2,0,8,4,3");
            d.setTag("mg", m);
        }
        if (!(m = d.getCompoundTag("mg")).hasKey("s3")) {
            m.setString("s3", "6,0,4,4,2,-1,-1,-1,-1,-1");
            m.setString("s4", "7,0,6,4,0,-1,-1,-1,-1,-1");
            m.setString("s5", "11,0,5,0,5,-1,-1,-1,-1,-1");
        }
        return m;
    }

    public static int element(EntityPlayer p, int which) {
        NBTTagCompound m = Magic.mg(p);
        String k = "e" + (which + 1);
        return which < 0 || which >= 8 || !m.hasKey(k) ? -1 : m.getInteger(k);
    }

    public static int slots(EntityPlayer p) {
        return 8;
    }

    /** Highest power a spell shape may use: 20 + Magic/2, at most 70 (0.8.0, was uncapped at 999). */
    /** Highest "size" a Cast Shape may use (x3.9 area); larger values from old saves or edited items are cut. */
    public static final int SIZE_CAP = 24;

    public static int powerCap(EntityPlayer p) {
        return Math.min(70, 20 + Catalyst.blockMagic(p) / 2);
    }

    private static final java.util.Set<java.util.UUID> CAP_TOLD = new java.util.HashSet<java.util.UUID>();

    public static int spellSlots(EntityPlayer p) {
        int mag = Stats.stats(p)[1];
        int n = 0;
        for (int need : SPELL_MAGIC) {
            if (mag < need) continue;
            ++n;
        }
        return Math.max(1, n);
    }

    public static int runeSlots(EntityPlayer p) {
        return Math.max(1, Math.min(3, 1 + Stats.stats(p)[1] / 40 + Catalyst.extraRunes(p)));
    }

    public static Spell spell(EntityPlayer p, int slot) {
        return Spell.decode(Magic.mg(p).getString("s" + slot));
    }

    public static boolean isGrimoire(ItemStack s) {
        return !s.isEmpty() && s.getItem() == GRIMOIRE;
    }

    public static boolean hasGrimoire(EntityPlayer p) {
        if (p == null) {
            return false;
        }
        NBTTagCompound m = Magic.mg(p);
        if (m.getBoolean("bound")) {
            return true;
        }
        boolean found = Magic.isGrimoire(p.getHeldItemOffhand());
        if (!found) {
            for (ItemStack s : p.inventory.mainInventory) {
                if (!Magic.isGrimoire(s)) continue;
                found = true;
                break;
            }
        }
        if (found && !p.world.isRemote) {
            m.setBoolean("bound", true);
        }
        return found;
    }

    public static int baseCost(int shape) {
        return BASE_COST[Math.max(0, Math.min(BASE_COST.length - 1, shape))];
    }

    public static float statScale(int v) {
        if (v <= 15) {
            return Math.max(0, v);
        }
        return 15.0f + 5.2f * (float)Math.sqrt(v - 15);
    }

    private static Slot slot(EntityPlayer p, int slot) {
        NBTTagCompound m = Magic.mg(p);
        Slot[] arr = CACHE.computeIfAbsent(p.getUniqueID(), k -> new Slot[6]);
        Slot c = arr[slot];
        if (m.hasKey(W_KEY[slot])) {
            NBTBase w = m.getTag(W_KEY[slot]);
            if (c == null || c.src != w) {
                c = arr[slot] = new Slot(w, null, SpellGraph.fromNBT(m.getCompoundTag(W_KEY[slot])));
            }
            return c;
        }
        String s = m.getString(S_KEY[slot]);
        int[] ids = new int[8];
        for (int i = 0; i < 8; ++i) {
            ids[i] = Magic.element(p, i);
        }
        if (c == null || c.els == null || !s.equals(c.src) || !Arrays.equals(ids, c.els)) {
            c = arr[slot] = new Slot(s, ids, SpellGraph.fromLegacy(Spell.decode(s), ids));
        }
        return c;
    }

    private static boolean cacheable(EntityPlayer p, int slot) {
        return p.world != null && !p.world.isRemote && slot >= 0 && slot < 6;
    }

    private static Slot cachedFor(EntityPlayer p, int slot, SpellGraph g) {
        if (!Magic.cacheable(p, slot)) {
            return null;
        }
        Slot[] arr = CACHE.get(p.getUniqueID());
        Slot c = arr == null ? null : arr[slot];
        return c != null && c.g == g ? c : null;
    }

    static void invalidate(EntityPlayer p) {
        CACHE.remove(p.getUniqueID());
    }

    static void forget(UUID id) {
        CACHE.remove(id);
    }

    static void clearCache() {
        CACHE.clear();
    }

    static String check(EntityPlayer p, int slot, SpellGraph g) {
        int magic = Catalyst.blockMagic(p);
        int runes = Magic.runeSlots(p);
        Slot c = Magic.cachedFor(p, slot, g);
        return c != null ? c.check(magic, runes) : g.check(magic, runes);
    }

    static int graphCooldown(EntityPlayer p, int slot, SpellGraph g) {
        Slot c = Magic.cachedFor(p, slot, g);
        return c != null ? c.cooldown : g.cooldown();
    }

    static int triggerSlots(EntityPlayer p, int open, int typeMask) {
        int r = 0;
        for (int i = 0; i < open && i < 6; ++i) {
            int ev;
            int n = ev = Magic.cacheable(p, i) ? Magic.slot((EntityPlayer)p, (int)i).events : Magic.graph(p, i).eventMask();
            if ((ev & typeMask) == 0) continue;
            r |= 1 << i;
        }
        return r;
    }

    public static SpellGraph graph(EntityPlayer p, int slot) {
        if (Magic.cacheable(p, slot)) {
            return Magic.slot((EntityPlayer)p, (int)slot).g;
        }
        NBTTagCompound m = Magic.mg(p);
        if (m.hasKey("w" + slot)) {
            return SpellGraph.fromNBT(m.getCompoundTag("w" + slot));
        }
        int[] ids = new int[8];
        for (int i = 0; i < 8; ++i) {
            ids[i] = Magic.element(p, i);
        }
        return SpellGraph.fromLegacy(Magic.spell(p, slot), ids);
    }

    public static int mastery(EntityPlayer p, int slot) {
        int n = Magic.mg(p).getInteger("mx" + slot);
        int lv = 0;
        for (int i = 0; i < MASTERY.length; ++i) {
            if (n < MASTERY[i]) continue;
            lv = i + 1;
        }
        return lv;
    }

    public static float masteryMult(EntityPlayer p, int slot) {
        return 1.0f + 0.05f * (float)(Magic.mastery(p, slot) - 1);
    }

    public static int graphCost(EntityPlayer p, int slot, SpellGraph g) {
        Slot c = Magic.cachedFor(p, slot, g);
        int cost = Magic.masteryCost(p, slot, c != null ? c.cost : g.cost());
        SpellGraph.Node main = g.mainShape();
        return main == null ? cost : Math.max(1, Math.round((float)cost * ElementMastery.costMult(p, main.p[1])));
    }

    private static int masteryCost(EntityPlayer p, int slot, int rawCost) {
        return Math.max(1, Math.round((float)rawCost * (1.0f - 0.05f * (float)(Magic.mastery(p, slot) - 1))));
    }

    static Spell summary(EntityPlayer p, int slot) {
        int[] els = new int[8];
        for (int i = 0; i < 8; ++i) {
            els[i] = Magic.element(p, i);
        }
        return Magic.summary(p, slot, els, Magic.slots(p));
    }

    private static Spell summary(EntityPlayer p, int slot, int[] els, int open) {
        Spell s;
        int maxRings;
        int cd;
        int rawCost;
        SpellGraph.Node main;
        if (Magic.cacheable(p, slot)) {
            Slot c = Magic.slot(p, slot);
            main = c.main;
            rawCost = c.cost;
            cd = c.cooldown;
            maxRings = c.maxRings;
        } else {
            SpellGraph g = Magic.graph(p, slot);
            main = g.mainShape();
            rawCost = g.cost();
            cd = g.cooldown(rawCost);
            maxRings = g.maxRings();
        }
        Spell spell = s = main != null ? SpellGraph.shapeSpell(main) : new Spell();
        if (main == null) {
            s.shape = 11;
        }
        s.which = Math.max(0, Magic.slotIn(els, open, s.which));
        s.which2 = s.which2 >= 0 ? Magic.slotIn(els, open, s.which2) : -1;
        s.costOv = Power.cost(p, Magic.masteryCost(p, slot, rawCost));
        s.cdOv = cd;
        s.rings = Relics.maxRings(p, maxRings);
        return s;
    }

    private static int slotIn(int[] els, int open, int el) {
        if (el < 0) {
            return -1;
        }
        for (int i = 0; i < 8 && i < open; ++i) {
            if (els[i] != el) continue;
            return i;
        }
        return -1;
    }

    static boolean payFor(EntityPlayerMP p, int slot, SpellGraph g, boolean ward) {
        return Magic.payFor(p, slot, g, ward, 1.0f);
    }

    static boolean payFor(EntityPlayerMP p, int slot, SpellGraph g, boolean ward, float costMul) {
        if (slot >= Magic.spellSlots(p)) {
            if (!ward) {
                p.sendStatusMessage(new TextComponentString("\u00a77Spell " + (slot + 1) + " opens at " + SPELL_MAGIC[slot] + " Magic (K)."), true);
            }
            return false;
        }
        if (Magic.element(p, 0) < 0) {
            if (!ward) {
                p.sendStatusMessage(new TextComponentString("\u00a77Pick an element first (right-click the Grimoire)."), true);
            }
            return false;
        }
        NBTTagCompound m = Magic.mg(p);
        long now = p.world.getTotalWorldTime();
        long left = m.getLong("cd" + slot) - now;
        if (left > 0L) {
            if (!ward) {
                p.sendStatusMessage(new TextComponentString("\u00a77" + g.name + " ready in \u00a7f" + (left / 20L + 1L) + "s"), true);
            }
            return false;
        }
        int cost = Math.round((float)Magic.graphCost(p, slot, g) * costMul);
        int paidMode = 1;
        float manaBefore = Power.mana(p);
        if (ward) {
            if (Power.mana(p) < (float)Power.cost(p, cost) && !p.capabilities.isCreativeMode) {
                return false;
            }
            Power.spend(p, cost);
        } else {
            paidMode = Power.spendOrOvercast(p, cost, true);
            if (paidMode <= 0) {
                return false;
            }
        }
        double overcastCd = paidMode == 2 ? 1.35 : 1.0;
        int cd = (int)Math.round((double)Magic.graphCooldown(p, slot, g) * Gear.cooldownMult(p) * Power.cooldownMult(p) * (Relics.has(p, 3) ? 0.9 : 1.0) * overcastCd);
        m.setLong("cd" + slot, now + (long)cd);
        SpellVM.restoreBudget = Math.max(0.0f, manaBefore - Power.mana(p));
        Power.sync(p, true);
        if (!ward) {
            Quests.recordAction(p, "cast_spell", 1);
        }
        return true;
    }

    static void addMastery(EntityPlayer p, int slot) {
        if (slot >= 0 && slot < 6) {
            NBTTagCompound m = Magic.mg(p);
            m.setInteger("mx" + slot, m.getInteger("mx" + slot) + 1);
        }
    }

    public static void saveGraph(EntityPlayerMP p, int slot, NBTTagCompound tag) {
        if (!Stats.on(p.world) || slot < 0 || slot >= 6 || p.isDead || p.isSpectator() || !Magic.hasGrimoire(p) || tag == null) {
            return;
        }
        if (slot >= Magic.spellSlots(p)) {
            p.sendMessage(new TextComponentString("\u00a77Spell " + (slot + 1) + " opens at " + SPELL_MAGIC[slot] + " Magic (K)."));
            return;
        }
        SpellGraph g = SpellGraph.fromNBT(tag);
        int cap = Magic.powerCap(p);
        boolean capped = false;
        for (SpellGraph.Node n : g.nodes) {
            if (n.type != 40 || n.p.length <= 3 || n.p[3] <= cap) continue;
            n.p[3] = cap;
            capped = true;
        }
        if (capped) {
            p.sendMessage(new TextComponentString("\u00a77Power is capped at \u00a7f" + cap + "\u00a77 (20 + Magic/2, max 70)."));
        }
        boolean sized = false;
        for (SpellGraph.Node n : g.nodes) {
            if (n.type != 40 || n.p.length <= 4 || n.p[4] <= SIZE_CAP) continue;
            n.p[4] = SIZE_CAP;
            sized = true;
        }
        if (sized) {
            p.sendMessage(new TextComponentString("\u00a77Size is capped at \u00a7f" + SIZE_CAP + "\u00a77."));
        }
        String bad = g.check(Catalyst.blockMagic(p), Magic.runeSlots(p));
        for (SpellGraph.Node n : g.nodes) {
            int[] els;
            int[] nArray;
            if (bad == null && n.type == 48 && SpellArts.rank(p, n.p[0]) <= 0) {
                bad = "You have not learned " + SpellArts.ART[n.p[0]] + " (Arcane Scroll).";
            }
            if (bad == null && n.type == 40 && n.p[2] >= 0 && n.p[1] == n.p[2]) {
                bad = "Second element must differ from the first.";
            }
            if (n.type == 40) {
                int[] nArray2 = new int[2];
                nArray2[0] = n.p[1];
                nArray = nArray2;
                nArray2[1] = n.p[2];
            } else if (n.type == 41 || n.type == 47 || n.type == 51 || n.type == 52 || n.type == 54 || n.type == 56) {
                int[] nArray3 = new int[1];
                nArray = nArray3;
                nArray3[0] = n.p[0];
            } else {
                nArray = new int[]{};
            }
            for (int e : els = nArray) {
                if (bad != null || e < 0 || Magic.slotOf(p, e) >= 0) continue;
                bad = "Learn " + ELEMENT_NAME[Math.min(ELEMENT_NAME.length - 1, e)] + " first (Grimoire, left side).";
            }
        }
        if (bad != null) {
            p.sendMessage(new TextComponentString("\u00a7c" + bad));
            return;
        }
        Magic.mg(p).setTag("w" + slot, g.toNBT());
        Magic.invalidate(p);
        int effCost = Power.cost(p, Magic.graphCost(p, slot, g));
        p.sendStatusMessage(new TextComponentString("\u00a7dSpell " + (slot + 1) + " saved: " + g.name + " \u00a77(" + effCost + " mana)"), true);
        Magic.sendWeave(p);
        Power.sync(p, true);
        Quests.recordAction(p, "weave_spell", 1);
    }

    public static void sendWeave(EntityPlayerMP p) {
        if (CAP_TOLD.add(p.getUniqueID())) {
            int cap = Magic.powerCap(p);
            for (int i = 0; i < 6; ++i) {
                SpellGraph.Node mn = Magic.graph(p, i).mainShape();
                if (mn == null || mn.p.length <= 3 || mn.p[3] <= cap) continue;
                p.sendMessage(new TextComponentString("§d" + Magic.graph(p, i).name + "§7: power " + mn.p[3] + " → §f" + cap + "§7 (your current cap; it rises with Magic)."));
            }
        }
        NBTTagCompound t = new NBTTagCompound();
        for (int i = 0; i < 6; ++i) {
            t.setTag("g" + i, Magic.graph(p, i).toNBT());
            t.setInteger("mx" + i, Magic.mg(p).getInteger("mx" + i));
        }
        t.setInteger("magic", Catalyst.blockMagic(p));
        t.setInteger("runes", Magic.runeSlots(p));
        t.setInteger("open", Magic.spellSlots(p));
        t.setIntArray("arts", SpellArts.ranks(p));
        t.setIntArray("em", ElementMastery.xpArray(p));
        t.setIntArray("et", ElementMastery.pickArray(p));
        t.setIntArray("mc", ElementMastery.curve());
        // what the server multiplies a spell's mana by, so the editor can show the real cost
        t.setFloat("cm", Power.manaEffMult(p) * (1.0f - 0.5f * Power.strength(p, 1)));
        int[] eml = new int[8];
        for (int e = 0; e < 8; ++e) {
            eml[e] = ElementMastery.level(p, e);
        }
        t.setIntArray("eml", eml);
        SkillNet.NET.sendTo(new SkillNet.MsgWeave(0, 0, t), p);
    }

    static void writePage(EntityPlayerMP p, int slot) {
        if (slot < 0 || slot >= 6) {
            return;
        }
        if (!p.capabilities.isCreativeMode && !Bench.take(p, new ItemStack(Items.PAPER), 1)) {
            p.sendMessage(new TextComponentString("\u00a77Printing a Spell Blueprint needs 1 paper."));
            return;
        }
        SpellGraph g = Magic.graph(p, slot);
        ItemStack page = new ItemStack(PAGE);
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("g", g.toNBT().copy());
        t.setString("author", p.getName());
        page.setTagCompound(t);
        if (!p.inventory.addItemStackToInventory(page)) {
            p.dropItem(page, false);
        }
        p.sendStatusMessage(new TextComponentString("\u00a7dPrinted a blueprint of \u00a7f" + g.name + "\u00a7d."), true);
    }

    static void fill(EntityPlayer p, SkillNet.MsgPower m) {
        Magic.hudStrings(m, Magic.hud(p, m));
    }

    static int[] hud(EntityPlayer p, SkillNet.MsgPower m) {
        int open;
        int[] st = new int[89];
        for (int i = 0; i < 8; ++i) {
            st[i] = Magic.element(p, i);
        }
        st[8] = open = Magic.slots(p);
        st[9] = Magic.runeSlots(p);
        st[10] = Magic.spellSlots(p);
        int[] els = Arrays.copyOf(st, 8);
        NBTTagCompound mgc = Magic.mg(p);
        long now = p.world.getTotalWorldTime();
        for (int i = 0; i < 6; ++i) {
            Spell s = Magic.summary(p, i, els, open);
            int o = 11 + i * 13;
            st[o] = s.shape;
            st[o + 1] = s.which;
            st[o + 2] = s.pw;
            st[o + 3] = s.sz;
            st[o + 4] = s.sp;
            st[o + 5] = s.which2;
            st[o + 6] = s.rune[0];
            st[o + 7] = s.rune[1];
            st[o + 8] = s.rune[2];
            st[o + 9] = s.trig;
            st[o + 10] = s.costOv;
            st[o + 11] = s.cdOv;
            st[o + 12] = s.rings;
            m.spellCd[i] = (int)Math.max(0L, mgc.getLong("cd" + i) - now);
        }
        m.grimoire = Magic.hasGrimoire(p);
        return st;
    }

    static void hudStrings(SkillNet.MsgPower m, int[] st) {
        StringBuilder es = new StringBuilder();
        for (int i = 0; i < 11; ++i) {
            es.append(i > 0 ? "," : "").append(st[i]);
        }
        m.elements = es.toString();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; ++i) {
            int o = 11 + i * 13;
            for (int k = 0; k < 13; ++k) {
                sb.append(i > 0 && k == 0 ? ";" : (k > 0 ? "," : "")).append(st[o + k]);
            }
        }
        m.spells = sb.toString();
    }

    public static void act(EntityPlayerMP p, int op, int a, String s) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return;
        }
        NBTTagCompound m = Magic.mg(p);
        if (op == 24 || op == 25) {
            if (op == 24) {
                // the server's own clock for how long the rings were charged
                m.setLong("charge_start", p.world.getTotalWorldTime());
            }
            if (Magic.hasGrimoire(p)) {
                Magic.spellPose(p, op == 24 ? 40 : 43, op == 24 && a >= 0 && a < 6 ? Magic.graph(p, a).maxRings() : 0, op == 24 ? Magic.castElement(p, a) : -1);
            }
            return;
        }
        if (op == 2) {
            int el;
            if (!Magic.hasGrimoire(p)) {
                return;
            }
            try {
                el = Integer.parseInt(s.trim());
            }
            catch (NumberFormatException e) {
                return;
            }
            if (el < 0 || el >= ELEMENT.length || a < 0 || a >= 8) {
                return;
            }
            if (a >= Magic.slots(p)) {
                return;
            }
            if (m.hasKey("e" + (a + 1)) && m.getInteger("e" + (a + 1)) >= 0) {
                p.sendMessage(new TextComponentString("\u00a77Elements are permanent now: learn a new one into an empty slot."));
                return;
            }
            for (int i = 0; i < 8; ++i) {
                if (i == a || Magic.element(p, i) != el) continue;
                p.sendMessage(new TextComponentString("\u00a77You already have " + ELEMENT_NAME[el] + "."));
                return;
            }
            String key = "e" + (a + 1);
            if (!m.hasKey(key)) {
                m.setInteger(key, -1);
            }
            if (m.getInteger(key) < 0 || m.getInteger(key) != el) {
                // empty if block
            }
            m.setInteger(key, el);
            Magic.invalidate(p);
            p.sendMessage(new TextComponentString("\u00a7dYou learned " + ELEMENT_NAME[el] + ". \u00a77Deal damage with it to raise its mastery; click it in the Grimoire to see its branches."));
            Magic.sendWeave(p);
            Fx.at(p.world, 20, ELEMENT_FX[el], p.posX, p.posY + 1.0, p.posZ, 1.2);
            Fx.sound(p, "minecraft:block.enchantment_table.use", 1.0f, 1.2f);
        } else if (op == 3) {
            if (!Magic.hasGrimoire(p)) {
                return;
            }
            Spell sp = Spell.decode(s);
            if (a < 0 || a >= 6 || !sp.valid() || sp.trig == a) {
                return;
            }
            if (a >= Magic.spellSlots(p)) {
                p.sendMessage(new TextComponentString("\u00a77Spell " + (a + 1) + " opens at " + SPELL_MAGIC[a] + " Magic (K)."));
                return;
            }
            if (sp.runes() > Magic.runeSlots(p)) {
                p.sendMessage(new TextComponentString("\u00a77You have " + Magic.runeSlots(p) + " rune slot(s); one more every " + 40 + " Magic."));
                return;
            }
            if (sp.which2 >= 0 && (sp.which2 >= Magic.slots(p) || Magic.element(p, sp.which2) < 0)) {
                p.sendMessage(new TextComponentString("\u00a77Learn a second element first."));
                return;
            }
            m.setString("s" + a, sp.encode());
            Magic.invalidate(p);
            p.sendStatusMessage(new TextComponentString("\u00a7dSpell " + (a + 1) + " saved: " + SHAPE[sp.shape]), true);
        } else {
            if (op == 4) {
                if (Magic.hasGrimoire(p)) {
                    int charge = 0;
                    try {
                        charge = s.isEmpty() ? 0 : Integer.parseInt(s.trim());
                    }
                    catch (NumberFormatException e) {
                        charge = 0;
                    }
                    Magic.cast(p, a, charge);
                }
                return;
            }
            if (op == 7) {
                Catalyst.basicBolt(p);
            } else {
                if (op == 8) {
                    if (Magic.hasGrimoire(p)) {
                        Power.sync(p, true);
                        Magic.sendWeave(p);
                        SkillNet.NET.sendTo(new SkillNet.MsgOpen(2, ""), p);
                    }
                    return;
                }
                if (op == 6) {
                    if (Magic.hasGrimoire(p)) {
                        Magic.writePage(p, a);
                    }
                    return;
                }
            }
        }
        p.inventoryContainer.detectAndSendChanges();
        Power.sync(p, true);
    }

    public static void cast(EntityPlayerMP p, int slot) {
        Magic.cast(p, slot, 0);
    }

    public static void resetCooldowns(EntityPlayer p) {
        NBTTagCompound m = Magic.magicData(p);
        for (int i = 0; i < 6; ++i) {
            m.removeTag("cd" + i);
        }
    }

    public static void reduceCooldowns(EntityPlayer p, int deltaTicks) {
        NBTTagCompound m = Magic.magicData(p);
        long now = p.world.getTotalWorldTime();
        for (int i = 0; i < 6; ++i) {
            long cd = m.getLong("cd" + i);
            if (cd <= now) continue;
            m.setLong("cd" + i, Math.max(now, cd - (long)deltaTicks));
        }
    }

    static void spellPose(EntityPlayerMP p, int pose, int dur, int el) {
        SkillNet.NET.sendToAllTracking((IMessage)new SkillNet.MsgPose(p.getEntityId(), pose, Math.min(120, dur), el), p);
    }

    static int castElement(EntityPlayerMP p, int slot) {
        if (slot < 0 || slot >= 6) {
            return -1;
        }
        SpellGraph.Node main = Magic.graph(p, slot).mainShape();
        return main != null && Magic.slotOf(p, main.p[1]) >= 0 ? main.p[1] : Magic.element(p, 0);
    }

    public static void cast(EntityPlayerMP p, int slot, int charge) {
        net.minecraft.entity.player.EntityPlayer prevOwner = SkillServer.pushOwner(p);
        try {
            castOwn(p, slot, charge);
        }
        finally {
            SkillServer.popOwner(prevOwner);
        }
    }

        private static void castOwn(EntityPlayerMP p, int slot, int charge) {
        long ultLeft;
        if (!Stats.on(p.world) || slot < 0 || slot >= 6 || p.isDead || p.isSpectator() || !Magic.hasGrimoire(p) || StoryRoom.is(p.world)) {
            return;
        }
        long silUntil = p.getEntityData().getLong("ua_silence_until");
        if (silUntil > p.world.getTotalWorldTime() && !p.capabilities.isCreativeMode) {
            long sec = (silUntil - p.world.getTotalWorldTime() + 19L) / 20L;
            p.sendStatusMessage(new TextComponentString("\u00a75\u26a1 Arcane Silence! \u00a77Spells locked for " + sec + "s"), true);
            Fx.sound(p, "minecraft:block.fire.extinguish", 0.5f, 1.4f);
            return;
        }
        NBTTagCompound m = Magic.mg(p);
        long now = p.world.getTotalWorldTime();
        long sinceLast = Math.max(0L, now - m.getLong("last_cast"));
        long charged = m.hasKey("charge_start") ? now - m.getLong("charge_start") + 4L : sinceLast;
        m.removeTag("charge_start");
        int clampedCharge = Math.max(0, (int)Math.min((long)charge, Math.min(sinceLast, charged)));
        SpellGraph g = Magic.graph(p, slot);
        int baseRings = Math.max(0, Math.min(Relics.maxRings(p, g.maxRings()), clampedCharge / Relics.ringTicks(p)));
        int bonusRing = CombatActive.consumeBonusRing(p);
        int domainEl = SpellConstructs.domainFor(p);
        SpellGraph.Node mainPreview = g.mainShape();
        int mainElPreview = mainPreview != null && Magic.slotOf(p, mainPreview.p[1]) >= 0 ? mainPreview.p[1] : Magic.element(p, 0);
        boolean inDomain = domainEl >= 0;
        int rings = baseRings + bonusRing + (inDomain ? 1 : 0);
        float f = (float)rings / 5.0f;
        float costMul = (1.0f + 0.25f * (float)baseRings) * (g.maxRings() == 0 && Catalyst.heldKind(p) == 1 ? 0.8f : 1.0f) * (inDomain ? 0.6f : 1.0f);
        String bad = Magic.check(p, slot, g);
        if (bad != null) {
            p.sendStatusMessage(new TextComponentString("\u00a7c" + bad), true);
            return;
        }
        boolean ult = SpellUltimate.qualifies(g, baseRings);
        if (g.maxRings() >= 10 && !SpellUltimate.allowed(slot, Stats.level(p), i -> Magic.graph(p, i))) {
            int lv = Stats.level(p);
            p.sendStatusMessage(new TextComponentString("\u00a7cOnly " + SpellUltimate.slots(lv) + " Grimoire Ultimate" + (SpellUltimate.slots(lv) > 1 ? "s" : "") + " at Lv " + lv + (lv < 50 ? " (2 at Lv 50)" : "") + ": lower this spell's rings to 5 or less."), true);
            return;
        }
        long l = ultLeft = ult ? SpellUltimate.cooldownLeft(p, m) : 0L;
        if (ultLeft > 0L) {
            ult = false;
            p.sendStatusMessage(new TextComponentString("\u00a77Ultimate recharging: " + (ultLeft / 20L + 1L) + "s (cast as a normal spell)"), true);
        }
        if (ult) {
            costMul = costMul / (1.0f + 0.25f * (float)baseRings) * 1.75f * 1.5f;
        }
        if (!Magic.payFor(p, slot, g, false, costMul)) {
            return;
        }
        m.setLong("last_cast", now);
        SpellGraph.Node main = g.mainShape();
        int el = main != null && Magic.slotOf(p, main.p[1]) >= 0 ? main.p[1] : Magic.element(p, 0);
        for (int k = 0; k <= rings; ++k) {
            Fx.send(p.world, 12, el >= 0 ? ELEMENT_FX[el] : 8, p.posX, p.posY + 0.05 + 0.02 * (double)k, p.posZ, 0.0, 0.0, 0.0, 1.1 + 0.45 * (double)k, 0.0, 14 + 2 * k, -1);
        }
        SpellSounds.cast(p, el, rings);
        if (el >= 0) {
            SpellArts.onCast(p, el);
        }
        int shape = main != null ? SpellGraph.shapeSpell((SpellGraph.Node)main).shape : 0;
        Magic.spellPose(p, !ult && SLAM_SHAPES.indexOf("," + shape + ",") >= 0 ? 42 : 41, 12, el);
        if (ult) {
            SpellVM.restoreBudget = 0.0f;
            int ultRings = rings - baseRings + 5;
            SpellUltimate.cast(p, slot, g, m, Magic.masteryMult(p, slot) * (1.0f + Catalyst.perRing(p) * (float)ultRings));
            SkillServer.scoreSet(p, "za_t_wand", 1);
            return;
        }
        float variety = SpellHit.variety(p, shape, el);
        float castMult = Magic.masteryMult(p, slot) * variety * (1.0f + Catalyst.perRing(p) * (float)rings);
        SpellVM.cast(p, slot, g, castMult, null, null, null, rings);
        ElementPerks.onCast(p, el, slot, g, castMult, rings);
        Power.sync(p, true);
        SkillServer.scoreSet(p, "za_t_wand", 1);
    }

    static SkillCtx prepareRawEl(EntityPlayerMP p, int slot, Spell sp, int el) {
        if (el < 0 || el >= ELEMENT.length) {
            return null;
        }
        SkillCtx c = new SkillCtx(p, INFO, Math.min(2, slot));
        c.name = ELEMENT_NAME[el] + " " + SHAPE[sp.shape];
        c.element = ELEMENT[el];
        c.status = ELEMENT[el];
        c.el = ELEMENT_FX[el];
        c.magic = true;
        c.tierDmg = 1.0f;
        c.level = Builds.skillLevel(Stats.stats(p)[1]);
        c.lvlK = 0.25f;
        c.dmgMult *= 1.0f + 0.012f * (float)Stats.stats(p)[1];
        c.dmgMult *= Relics.elementMult(p, el);
        c.dmgMult *= Catalyst.spellMult(p, el);
        c.size *= Catalyst.sizeMult(p);
        return c;
    }

    static SkillCtx prepare(EntityPlayerMP p, int slot, Spell sp) {
        int el = Magic.element(p, sp.which);
        if (el < 0) {
            el = Magic.element(p, 0);
        }
        return Magic.prepareEl(p, slot, sp, el, sp.which2 >= 0 ? Magic.element(p, sp.which2) : -1);
    }

    public static int slotOf(EntityPlayer p, int el) {
        if (el < 0) {
            return -1;
        }
        int open = Magic.slots(p);
        for (int i = 0; i < 8 && i < open; ++i) {
            if (Magic.element(p, i) != el) continue;
            return i;
        }
        return -1;
    }

    /** Like prepareEl, for a Spell Scroll: any element, and the writer's frozen power instead of the reader's stats. */
    static SkillCtx prepareScroll(EntityPlayerMP p, Spell sp, int el, int el2, SpellScrolls.Frozen s) {
        if (el < 0 || el >= ELEMENT.length) {
            el = 0;
        }
        if (el2 >= ELEMENT.length || el2 == el) {
            el2 = -1;
        }
        SkillCtx c = new SkillCtx(p, INFO, -1);
        c.name = ELEMENT_NAME[el] + " " + SHAPE[sp.shape];
        c.element = ELEMENT[el];
        c.status = ELEMENT[el];
        c.el = ELEMENT_FX[el];
        c.elId = el;
        if (el2 >= 0) {
            c.el = Fx.combo(el, el2);
            c.fusion = SpellArts.fusion(el, el2);
            c.name = (c.fusion >= 0 ? SpellArts.FUSION[c.fusion] : ELEMENT_NAME[el] + "-" + ELEMENT_NAME[el2]) + " " + SHAPE[sp.shape];
        }
        c.magic = true;
        c.scroll = true;
        c.tierDmg = 1.0f;
        c.level = Math.max(1, s.lvl);
        c.lvlK = 0.25f;
        c.dmgMult *= s.pot * Balance.get().scrollMult;
        c.size *= sp.size();
        c.speed *= sp.speed();
        return c;
    }

    static SkillCtx prepareEl(EntityPlayerMP p, int slot, Spell sp, int el, int el2) {
        if (el < 0 || Magic.slotOf(p, el) < 0) {
            el = Magic.element(p, 0);
        }
        if (el < 0) {
            return null;
        }
        if (el2 >= 0 && Magic.slotOf(p, el2) < 0) {
            el2 = -1;
        }
        SkillCtx c = new SkillCtx(p, INFO, Math.min(2, slot));
        c.name = ELEMENT_NAME[el] + " " + SHAPE[sp.shape];
        c.element = ELEMENT[el];
        c.status = ELEMENT[el];
        c.el = ELEMENT_FX[el];
        c.elId = el;
        if (el2 >= 0 && el2 != el) {
            c.el = Fx.combo(el, el2);
            c.fusion = SpellArts.fusion(el, el2);
            c.name = (c.fusion >= 0 ? SpellArts.FUSION[c.fusion] : ELEMENT_NAME[el] + "-" + ELEMENT_NAME[el2]) + " " + SHAPE[sp.shape];
        }
        c.magic = true;
        c.tierDmg = 1.0f;
        c.level = Builds.skillLevel(Stats.stats(p)[1]);
        c.lvlK = 0.25f;
        c.dmgMult *= 1.0f + 0.012f * (float)Stats.stats(p)[1];
        c.dmgMult = c.dmgMult * (el2 >= 0 && el2 != el ? (Relics.elementMult(p, el) + Relics.elementMult(p, el2)) / 2.0f : Relics.elementMult(p, el));
        c.dmgMult *= Catalyst.spellMult(p, el);
        c.size *= Catalyst.sizeMult(p);
        if (c.fusion >= 0 && Relics.has(p, 6)) {
            c.dmgMult *= 1.2f;
        }
        c.dmgMult *= ElementMastery.dmgMult(p, el);
        Stats.skillBonus(c);
        c.size *= sp.size();
        c.speed *= sp.speed();
        return c;
    }

    static {
        INFO = new SkillCatalog.Info("undyingarcana:grimoire", "wand_grimoire", "legend", "");
        CACHE = new HashMap<UUID, Slot[]>();
        W_KEY = new String[6];
        S_KEY = new String[6];
        for (int i = 0; i < 6; ++i) {
            Magic.W_KEY[i] = "w" + i;
            Magic.S_KEY[i] = "s" + i;
        }
        MASTERY = new int[]{0, 15, 50, 120, 250};
    }

    public static class ItemSpellPage
    extends Item {
        public ItemSpellPage() {
            this.setMaxStackSize(1);
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (w.isRemote && s.hasTagCompound()) {
                UndyingArcana.proxy.openPage(s.getTagCompound());
            } else if (!w.isRemote && p instanceof EntityPlayerMP) {
                Magic.sendWeave((EntityPlayerMP)p);
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        public String getItemStackDisplayName(ItemStack s) {
            String n;
            if (s.hasTagCompound() && !(n = s.getTagCompound().getCompoundTag("g").getString("name")).isEmpty()) {
                return "Spell Blueprint: " + n;
            }
            return super.getItemStackDisplayName(s);
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            if (!s.hasTagCompound()) {
                tip.add("\u00a77Blank. Print one from the Grimoire.");
                return;
            }
            SpellGraph g = SpellGraph.fromNBT(s.getTagCompound().getCompoundTag("g"));
            tip.add("\u00a77By " + s.getTagCompound().getString("author") + " \u00a78- " + g.nodes.size() + " nodes, " + g.cost() + " mana, " + String.format("%.1f", Float.valueOf((float)g.cooldown() / 20.0f)) + "s");
            StringBuilder sb = new StringBuilder();
            int shown = 0;
            for (SpellGraph.Node n : g.nodes) {
                if (n.def().cat != 3 || shown >= 4) continue;
                String part = n.type == 40 ? SHAPE[Math.max(0, Math.min(SHAPE.length - 1, n.p[0]))] : (n.type == 48 ? SpellArts.ART[Math.max(0, Math.min(SpellArts.ART.length - 1, n.p[0]))] : n.def().name);
                sb.append(shown++ > 0 ? ", " : "").append(part);
            }
            if (sb.length() > 0) {
                tip.add("\u00a7d" + sb);
            }
            tip.add("\u00a78Right-click to open it, pick a slot and Save to learn it.");
        }
    }

    public static class ItemGrimoire
    extends Item {
        public ItemGrimoire() {
            this.setMaxStackSize(1);
        }

        public boolean hasEffect(ItemStack s) {
            return true;
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (hand != EnumHand.MAIN_HAND) {
                return new ActionResult<ItemStack>(EnumActionResult.PASS, s);
            }
            if (!w.isRemote && p instanceof EntityPlayerMP) {
                if (!Stats.on(w)) {
                    p.sendMessage(new TextComponentString("\u00a77The Grimoire is part of the new-world systems (/gamerule uaBuilds true)."));
                } else {
                    Power.sync((EntityPlayerMP)p, true);
                    Magic.sendWeave((EntityPlayerMP)p);
                    SkillNet.NET.sendTo(new SkillNet.MsgOpen(2, ""), (EntityPlayerMP)p);
                }
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a7dSoulbound Spellbook: learn elements, weave up to 6 spells.");
            tip.add("\u00a77Right-click or press Shift+V anywhere once bound to open.");
            tip.add("\u00a77Tap V for Spell Mode (1-6 cast), or Right-Click any Catalyst (V + Scroll to switch).");
            tip.add("\u00a78Tip: 'When Hurt' spells also fire at 50% mana when you Perfect Parry!");
        }
    }

    static final class Slot {
        final Object src;
        final int[] els;
        final SpellGraph g;
        final SpellGraph.Node main;
        final int cost;
        final int cooldown;
        final int maxRings;
        final int events;
        private boolean chkDone;
        private int chkMagic;
        private int chkRunes;
        private String chk;

        Slot(Object src, int[] els, SpellGraph g) {
            this.src = src;
            this.els = els;
            this.g = g;
            this.main = g.mainShape();
            this.cost = g.cost();
            this.cooldown = g.cooldown(this.cost);
            this.maxRings = g.maxRings();
            this.events = g.eventMask();
        }

        String check(int magic, int runes) {
            if (!this.chkDone || this.chkMagic != magic || this.chkRunes != runes) {
                this.chk = this.g.check(magic, runes);
                this.chkMagic = magic;
                this.chkRunes = runes;
                this.chkDone = true;
            }
            return this.chk;
        }
    }

    public static final class Spell {
        public int shape;
        public int which;
        public int pw;
        public int sz;
        public int sp;
        public int which2 = -1;
        public int trig = -1;
        public int[] rune = new int[]{-1, -1, -1};
        public int costOv;
        public int cdOv;
        public int rings;

        public boolean valid() {
            if (this.shape < 0 || this.shape >= SHAPE.length || this.which < 0 || this.which >= 8 || this.which2 < -1 || this.which2 >= 8 || this.which2 == this.which || this.trig < -1 || this.trig >= 6) {
                return false;
            }
            for (int i = 0; i < 3; ++i) {
                if (this.rune[i] < -1 || this.rune[i] >= RUNE.length) {
                    return false;
                }
                for (int j = 0; j < i; ++j) {
                    if (this.rune[i] < 0 || this.rune[i] != this.rune[j]) continue;
                    return false;
                }
            }
            return this.pw >= 0 && this.sz >= 0 && this.sp >= 0 && this.pw <= 999 && this.sz <= 999 && this.sp <= 10 && (this.costOv > 0 || this.pw + this.sz + this.sp <= 15);
        }

        public int runes() {
            int n = 0;
            for (int r : this.rune) {
                if (r < 0) continue;
                ++n;
            }
            return n;
        }

        public boolean has(int r) {
            for (int x : this.rune) {
                if (x != r) continue;
                return true;
            }
            return false;
        }

        public int cost() {
            if (this.costOv > 0) {
                return this.costOv;
            }
            float eff = Magic.statScale(this.pw) + Magic.statScale(this.sz) + (float)this.sp;
            float c = (float)BASE_COST[this.shape] * (1.0f + 0.05f * eff);
            c *= this.which2 >= 0 ? 1.4f : 1.0f;
            c *= 1.0f + 0.15f * (float)this.runes();
            return Math.round(c *= this.trig >= 0 ? 1.2f : 1.0f);
        }

        public int cooldown() {
            if (this.cdOv > 0) {
                return this.cdOv;
            }
            return Math.max(10, Math.round((float)BASE_CD[this.shape] * (1.0f - 0.04f * (float)this.sp) * (1.0f + 0.02f * Magic.statScale(this.pw))));
        }

        public float damage() {
            return BASE_DMG[this.shape] * (1.0f + 0.1f * (float)this.pw);
        }

        public float size() {
            return 1.0f + 0.12f * (float)this.sz;
        }

        public float speed() {
            return 1.0f + 0.1f * (float)this.sp;
        }

        public String encode() {
            return this.shape + "," + this.which + "," + this.pw + "," + this.sz + "," + this.sp + "," + this.which2 + "," + this.rune[0] + "," + this.rune[1] + "," + this.rune[2] + "," + this.trig + "," + this.costOv + "," + this.cdOv + "," + this.rings;
        }

        public Spell copy() {
            return Spell.decode(this.encode());
        }

        public static Spell decode(String s) {
            Spell o = new Spell();
            try {
                String[] p = s.split(",");
                o.shape = Integer.parseInt(p[0].trim());
                o.which = Integer.parseInt(p[1].trim());
                o.pw = Integer.parseInt(p[2].trim());
                o.sz = Integer.parseInt(p[3].trim());
                o.sp = Integer.parseInt(p[4].trim());
                if (p.length >= 10) {
                    o.which2 = Integer.parseInt(p[5].trim());
                    for (int i = 0; i < 3; ++i) {
                        o.rune[i] = Integer.parseInt(p[6 + i].trim());
                    }
                    o.trig = Integer.parseInt(p[9].trim());
                }
                if (p.length >= 12) {
                    o.costOv = Integer.parseInt(p[10].trim());
                    o.cdOv = Integer.parseInt(p[11].trim());
                }
                if (p.length >= 13) {
                    o.rings = Integer.parseInt(p[12].trim());
                }
            }
            catch (RuntimeException e) {
                o.shape = -1;
            }
            return o;
        }
    }
}

