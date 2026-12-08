package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 0.11.0 spell scrolls. A Blank Scroll takes a Grimoire spell as a Spell Scroll: three instant casts that anyone can read,
 * with the writer's power frozen into it. Designs travel as the existing Spell Blueprints (Grimoire "Print", Spell Library).
 * Bosses drop Ancient Scrolls: Spell Scrolls of the built-in combo templates, which can be studied into blueprints.
 */
final class SpellScrolls {
    static Item BLANK;
    static Item SPELL;
    /** Frozen Magic and power cap of the unknown writer of an Ancient Scroll. */
    static final int ANCIENT_MAGIC = 60, ANCIENT_CAP = 50;

    private SpellScrolls() {
    }

    /** The writer's power, frozen into a Spell Scroll. */
    static final class Frozen {
        final float pot;
        final int cap;
        final int lvl;

        Frozen(float pot, int cap, int lvl) {
            this.pot = pot;
            this.cap = cap;
            this.lvl = lvl;
        }
    }

    static void register(List<Item> all) {
        BLANK = named(new ItemBlank(), "blank_scroll", 16, all);
        SPELL = named(new ItemSpellScroll(), "spell_scroll", 1, all);
    }

    private static Item named(Item item, String name, int stack, List<Item> all) {
        item.setRegistryName("undyingarcana", name);
        item.setUnlocalizedName("undyingarcana." + name);
        item.setCreativeTab(UndyingArcana.TAB);
        item.setMaxStackSize(stack);
        all.add(item);
        return item;
    }

    static Balance.Config cfg() {
        return Balance.get();
    }

    // ------------------------------------------------------------ data

    /** The data of a Spell Scroll, or null. */
    static NBTTagCompound data(ItemStack s) {
        if (s == null || s.isEmpty() || s.getItem() != SPELL || !s.hasTagCompound()) {
            return null;
        }
        NBTTagCompound t = s.getTagCompound();
        return t.hasKey("sc") ? t.getCompoundTag("sc") : null;
    }

    static NBTTagCompound base(SpellGraph g, String by) {
        SpellGraph.Node m = g.mainShape();
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("g", g.toNBT());
        t.setString("n", g.name);
        t.setString("by", by);
        t.setInteger("sh", m != null ? m.p[0] : 0);
        t.setInteger("el", m != null ? m.p[1] : 0);
        t.setInteger("el2", m != null ? m.p[2] : -1);
        t.setInteger("nodes", g.nodes.size());
        t.setInteger("rings", Math.min(5, g.maxRings()));
        return t;
    }

    static ItemStack wrap(Item item, NBTTagCompound sc) {
        ItemStack s = new ItemStack(item);
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("sc", sc);
        s.setTagCompound(t);
        return s;
    }

    /** A Spell Blueprint of the graph (the same item the Grimoire's Print button makes). */
    static ItemStack blueprint(SpellGraph g, String by) {
        ItemStack page = new ItemStack(Magic.PAGE);
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("g", g.toNBT().copy());
        t.setString("author", by);
        page.setTagCompound(t);
        return page;
    }

    static ItemStack spell(SpellGraph g, String by, Frozen f, int uses, boolean ancient) {
        NBTTagCompound t = base(g, by);
        t.setInteger("uses", uses);
        t.setInteger("max", uses);
        t.setFloat("pot", f.pot);
        t.setInteger("cap", f.cap);
        t.setInteger("lvl", f.lvl);
        if (ancient) {
            t.setBoolean("anc", true);
        }
        return wrap(SPELL, t);
    }

    static Frozen frozen(NBTTagCompound t) {
        return new Frozen(t.getFloat("pot"), Math.max(1, t.getInteger("cap")), t.getInteger("lvl"));
    }

    /** The writer's power right now, for the scroll's main element. */
    static Frozen frozenOf(EntityPlayer p, int el) {
        int mag = Stats.stats(p)[1];
        return new Frozen((1.0f + 0.012f * (float)mag) * ElementMastery.dmgMult(p, Math.max(0, Math.min(7, el))), Magic.powerCap(p), Builds.skillLevel(mag));
    }

    /** Why a graph cannot become a Spell Scroll, or "" when it can. */
    static String refusal(SpellGraph g) {
        if (g == null || g.mainShape() == null) {
            return "That spell has no shape to write.";
        }
        if (g.maxRings() >= 10) {
            return "An Ultimate cannot be written on a scroll.";
        }
        for (SpellGraph.Node n : g.nodes) {
            if (n.type == 49) {
                return "Restore Mana cannot be written on a scroll.";
            }
            if (n.type == 16) {
                return "Cast Spell cannot be written on a scroll.";
            }
            if (n.type == 48) {
                return "Arcane Arts cannot be written on a scroll.";
            }
            if (n.type >= 1 && n.type <= 6 && n.type != 2) {
                return "Only On Cast and Every X s spells can be written (no On Hit, On Kill or When Hurt triggers).";
            }
        }
        return "";
    }

    static EnumHand handOf(EntityPlayer p, Item item) {
        if (p.getHeldItemMainhand().getItem() == item) {
            return EnumHand.MAIN_HAND;
        }
        return p.getHeldItemOffhand().getItem() == item ? EnumHand.OFF_HAND : null;
    }

    // ------------------------------------------------------------ write (op 33) and copy (op 34)

    /** Op 33: write Grimoire slot `slot` on the Blank Scroll in hand as a Spell Scroll. */
    static void write(EntityPlayerMP p, int slot) {
        EnumHand hand = handOf(p, BLANK);
        if (hand == null) {
            Engrave.status(p, "§7Hold a Blank Scroll to write a spell.");
            return;
        }
        if (slot < 0 || slot >= Math.min(6, Magic.spellSlots(p)) || !Magic.hasGrimoire(p)) {
            Engrave.status(p, "§7That spell slot is not open.");
            return;
        }
        SpellGraph g = Magic.graph(p, slot);
        String why = refusal(g);
        if (why.isEmpty() && Magic.check(p, slot, g) != null) {
            why = "That spell is not valid for you right now.";
        }
        if (!why.isEmpty()) {
            Engrave.status(p, "§c" + why);
            return;
        }
        int rings = Math.min(5, g.maxRings());
        int mana = Math.max(1, Math.round((float)Magic.graphCost(p, slot, g) * (1.0f + 0.25f * (float)rings) * (float)cfg().scrollWriteMana / 100.0f));
        boolean creative = p.capabilities.isCreativeMode;
        if (!creative && Power.mana(p) < (float)mana) {
            Engrave.status(p, "§cWriting this scroll takes " + mana + " mana.");
            return;
        }
        int coins = cfg().scrollWriteCoins;
        if (!Coins.spend(p, coins)) {
            Engrave.status(p, "§cWriting costs " + coins + " Soul Coins.");
            return;
        }
        if (!creative) {
            Power.setMana(p, Power.mana(p) - (float)mana);
            p.getHeldItem(hand).shrink(1);
        }
        SpellGraph.Node m = g.mainShape();
        int el = m != null ? m.p[1] : 0;
        Econ.give(p, spell(g, p.getName(), frozenOf(p, el), Math.max(1, cfg().scrollUses), false));
        p.sendMessage(new TextComponentString("§d✎ Wrote §f" + g.name + "§d on a scroll (" + cfg().scrollUses + " casts, your power frozen in)."));
        Fx.sound(p, "minecraft:block.enchantment_table.use", 0.8f, 1.4f);
        Fx.send(p.world, 12, Engrave.fx(el, m != null ? m.p[2] : -1), p.posX, p.posY + 0.05, p.posZ, 0.0, 0.0, 0.0, 1.2, 0.0, 20, -1);
        Power.sync(p, true);
    }

    // ------------------------------------------------------------ casting

    /** Reads one charge of a Spell Scroll. Returns true when it cast. */
    static boolean use(EntityPlayerMP p, ItemStack s) {
        NBTTagCompound t = data(s);
        if (t == null || s.getItem() != SPELL || p.isDead || p.isSpectator() || !Stats.on(p.world)) {
            return false;
        }
        if (p.getCooldownTracker().hasCooldown(SPELL)) {
            return false;
        }
        int uses = t.getInteger("uses");
        SpellGraph g = SpellGraph.fromNBT(t.getCompoundTag("g"));
        if (uses <= 0 || !refusal(g).isEmpty()) {
            return false;
        }
        int el = t.getInteger("el");
        int rings = Math.max(0, Math.min(5, t.getInteger("rings")));
        Fx.send(p.world, 12, Engrave.fx(el, t.getInteger("el2")), p.posX, p.posY + 0.05, p.posZ, 0.0, 0.0, 0.0, 1.3 + 0.3 * rings, 0.0, 16, -1);
        SpellSounds.cast(p, Math.max(0, Math.min(7, el)), rings);
        Magic.spellPose(p, 41, 12, Math.max(0, Math.min(7, el)));
        SpellVM.cast(p, -1, g, 1.0f, null, null, null, rings, frozen(t));
        p.getCooldownTracker().setCooldown(SPELL, 20);
        if (--uses <= 0) {
            s.shrink(1);
            Fx.sound(p, "minecraft:block.fire.extinguish", 0.7f, 1.2f);
            Fx.at(p.world, 5, 11, p.posX, p.posY + 1.2, p.posZ, 0.8);
            Engrave.status(p, "§7The scroll crumbles to ash.");
        } else {
            t.setInteger("uses", uses);
        }
        return true;
    }

    /** Shift + right-click an Ancient Scroll: study it, turning it into a Spell Blueprint of its spell. */
    static boolean study(EntityPlayerMP p, EnumHand hand) {
        ItemStack s = p.getHeldItem(hand);
        NBTTagCompound t = data(s);
        if (t == null || s.getItem() != SPELL || !t.getBoolean("anc")) {
            return false;
        }
        SpellGraph g = SpellGraph.fromNBT(t.getCompoundTag("g"));
        p.setHeldItem(hand, blueprint(g, t.getString("by")));
        p.sendMessage(new TextComponentString("§6You study the Ancient Scroll: it becomes a Spell Blueprint of §f" + g.name + "§6. Right-click it to learn it."));
        Fx.sound(p, "minecraft:entity.player.levelup", 0.6f, 1.6f);
        return true;
    }

    // ------------------------------------------------------------ ancient scrolls

    /** Template indices that make valid Spell Scrolls with at least two parts (real combos, not a plain bolt). */
    static List<Integer> ancientTemplates() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < SpellGraph.TEMPLATE.length; ++i) {
            try {
                SpellGraph g = SpellGraph.template(i);
                int parts = 0;
                for (SpellGraph.Node n : g.nodes) {
                    if (n.def().cat == 3) {
                        ++parts;
                    }
                }
                if (parts >= 2 && refusal(g).isEmpty()) {
                    out.add(i);
                }
            } catch (RuntimeException ignored) {
            }
        }
        return out;
    }

    static ItemStack ancient(int template) {
        SpellGraph g = SpellGraph.template(template);
        g.name = SpellGraph.TEMPLATE[template];
        Frozen f = new Frozen(1.0f + 0.012f * (float)ANCIENT_MAGIC, ANCIENT_CAP, Builds.skillLevel(ANCIENT_MAGIC));
        return spell(g, "Ancient", f, Math.max(1, cfg().scrollUses), true);
    }

    static ItemStack randomAncient(Random r) {
        List<Integer> ok = ancientTemplates();
        return ok.isEmpty() ? ItemStack.EMPTY : ancient(ok.get(r.nextInt(ok.size())));
    }

    /** Boss loot: an Ancient Scroll at `ancientChance` percent. */
    static void bossDrop(List<ItemStack> loot, Random r) {
        if (SPELL != null && r.nextInt(100) < cfg().ancientChance) {
            ItemStack s = randomAncient(r);
            if (!s.isEmpty()) {
                loot.add(s);
            }
        }
    }

    // ------------------------------------------------------------ items

    @SideOnly(Side.CLIENT)
    static void info(NBTTagCompound t, List<String> tip) {
        NBTTagCompound e = new NBTTagCompound();
        e.setInteger("sh", t.getInteger("sh"));
        e.setInteger("el", t.getInteger("el"));
        e.setInteger("el2", t.getInteger("el2"));
        tip.add("§7" + Engrave.describe(e) + " §8(" + t.getInteger("nodes") + " nodes" + (t.getInteger("rings") > 0 ? ", " + t.getInteger("rings") + " rings" : "") + ")");
        tip.add("§8by " + t.getString("by"));
    }

    static class ItemBlank extends Item {
        @SideOnly(Side.CLIENT)
        @Override
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            tip.add("§7Hold it, open the Grimoire and double-click §d✎§7 on a spell:");
            tip.add("§7it becomes a §dSpell Scroll§7, " + cfg().scrollUses + " instant casts anyone can read,");
            tip.add("§7with your power frozen in.");
        }
    }

    static class ItemSpellScroll extends Item {
        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            NBTTagCompound t = data(s);
            if (t == null) {
                return new ActionResult<>(EnumActionResult.PASS, s);
            }
            if (!w.isRemote && p instanceof EntityPlayerMP) {
                boolean ok = p.isSneaking() && t.getBoolean("anc") ? study((EntityPlayerMP)p, hand) : use((EntityPlayerMP)p, s);
                return new ActionResult<>(ok ? EnumActionResult.SUCCESS : EnumActionResult.FAIL, p.getHeldItem(hand));
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            NBTTagCompound t = data(s);
            if (t == null) {
                return "Spell Scroll";
            }
            return (t.getBoolean("anc") ? "§6Ancient Scroll: " : "§dSpell Scroll: ") + t.getString("n");
        }

        @Override
        public boolean hasEffect(ItemStack s) {
            return true;
        }

        @Override
        public boolean showDurabilityBar(ItemStack s) {
            NBTTagCompound t = data(s);
            return t != null && t.getInteger("uses") < t.getInteger("max");
        }

        @Override
        public double getDurabilityForDisplay(ItemStack s) {
            NBTTagCompound t = data(s);
            return t == null || t.getInteger("max") <= 0 ? 0.0 : 1.0 - (double)t.getInteger("uses") / (double)t.getInteger("max");
        }

        @SideOnly(Side.CLIENT)
        @Override
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            NBTTagCompound t = data(s);
            if (t == null) {
                return;
            }
            info(t, tip);
            tip.add("§e" + t.getInteger("uses") + "/" + t.getInteger("max") + " casts §8· power " + t.getInteger("cap") + " max, x" + String.format("%.2f", t.getFloat("pot")));
            tip.add("§7Right-click: cast at once. No Grimoire, mana or charging needed.");
            if (t.getBoolean("anc")) {
                tip.add("§6Shift + right-click: study it (becomes a Spell Blueprint).");
            }
        }
    }
}
