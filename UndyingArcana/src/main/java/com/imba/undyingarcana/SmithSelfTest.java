package com.imba.undyingarcana;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Random;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.FMLCommonHandler;

/** Self test for the Smithing Forge: materials, scoring, quality odds, quenching, refusals, and the crafting grid's cap. */
final class SmithSelfTest {
    private static ClanSelfTest.TP p;
    /** The forge; the anvil and the barrel stand east of it. */
    private static BlockPos at;

    private SmithSelfTest() {
    }

    private static int count(Item it) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            n += s.getItem() == it ? s.getCount() : 0;
        }
        return n;
    }

    private static int total() {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            n += s.getCount();
        }
        return n;
    }

    private static void give(int product, int tier, ItemStack... more) {
        p.inventory.clear();
        p.inventory.currentItem = 8; // the hand is emptied later on: not a slot that holds materials
        for (Smithing.Need n : Smithing.needs(Smithing.item(product, tier))) {
            ItemStack s = n.show.copy();
            s.setCount(n.count);
            p.inventory.addItemStackToInventory(s);
        }
        for (ItemStack s : more) {
            p.inventory.addItemStackToInventory(s);
        }
    }

    private static SmithStation.Tile tile(int kind) {
        return (SmithStation.Tile) p.world.getTileEntity(at.add(kind, 0, 0));
    }

    private static void hand(ItemStack s) {
        p.setHeldItem(EnumHand.MAIN_HAND, s);
    }

    private static ItemStack held() {
        return p.getHeldItemMainhand();
    }

    /** A right-click on a station, long after the last one. */
    private static void use(int kind) {
        tile(kind).used = -100L;
        tile(kind).use(p);
    }

    /** A timed click at this spot of the step, with the server's clock agreeing. */
    private static void act(int kind, float at) {
        SmithStation.Tile t = tile(kind);
        t.used = -100L;
        if (kind != SmithStation.ANVIL) {
            t.since = p.world.getTotalWorldTime() - Math.round((Float.isNaN(at) ? 0.0f : at) / (kind == SmithStation.FORGE ? SmithStation.HEAT_SPEED : SmithStation.QUENCH_SPEED) * 20.0f);
        }
        t.act(p, at);
    }

    /** The whole work, every step off by this share of the zone; the result is left in the hand. */
    private static ItemStack forge(int product, int tier, float off) {
        hand(ItemStack.EMPTY);
        if (!Smithing.start(p, at, product, tier)) {
            return ItemStack.EMPTY;
        }
        Smithing.Work w = SmithStation.work(tile(0).piece);
        act(SmithStation.FORGE, w.heat + off * w.half);
        use(SmithStation.ANVIL);
        hand(new ItemStack(SmithStation.HAMMER));
        for (int i = 0; i < Smithing.STRIKES; ++i) {
            act(SmithStation.ANVIL, w.strike[i] + off * w.half);
        }
        hand(ItemStack.EMPTY);
        use(SmithStation.ANVIL);
        use(SmithStation.BARREL);
        act(SmithStation.BARREL, w.quench + off * w.half);
        return held();
    }

    static void run(ClanSelfTest.Run r) {
        at = r.s.add(0, 70, 0);
        p = WeaponSelfTest.fighter(r, "Smith", at.add(0, 0, 1), ItemStack.EMPTY);
        p.inventory.clear();
        // ---- everything on the list has materials
        StringBuilder bad = new StringBuilder();
        int made = 0, most = 0;
        for (int i = 0; i < Smithing.products(); ++i) {
            for (int t = 0; t < (Smithing.tiered(i) ? 4 : 1); ++t) {
                Item it = Smithing.item(i, t);
                List<Smithing.Need> n = Smithing.needs(it);
                most = Math.max(most, n.size());
                made += n.isEmpty() ? 0 : 1;
                boolean ok = !n.isEmpty() && Gear.isGear(new ItemStack(it));
                for (Smithing.Need x : n) {
                    ok &= !x.show.isEmpty() && x.show.getMetadata() != 32767 && x.in.apply(x.show);
                }
                bad.append(ok ? "" : " " + i + "/" + t + "=" + it);
            }
        }
        r.check(bad.length() == 0 && made == 179 && most <= 9, "all " + made + " forge products have materials, at most " + most + " kinds (9 fit)" + bad);
        int sword = Armory.typeIndex("longsword");
        give(sword, 2);
        r.check(count(Items.COAL) == 2 && count(ModItems.RELIC_SHARD) == 2 && count(Items.IRON_INGOT) == 2 && count(Items.LEATHER) == 1 && total() == 9,
                "an Arcane longsword costs its recipe plus those of the tiers below (" + total() + " items)");
        // ---- refusals cost nothing
        boolean none0 = Smithing.start(p, at, sword, 2);
        for (int i = 0; i < 3; ++i) {
            r.w.setBlockState(at.add(i, 0, 0), SmithStation.BLOCKS[i].getDefaultState(), 3);
        }
        p.setPosition(at.getX() + 60.5, at.getY(), at.getZ() + 0.5);
        boolean far = Smithing.start(p, at, sword, 2);
        p.setPosition(at.getX() + 1.5, at.getY(), at.getZ() + 1.5);
        boolean wrong = Smithing.start(p, at.add(1, 0, 0), sword, 2), soul = Smithing.start(p, at, sword, 3), junk = Smithing.start(p, at, 99, 0) || Smithing.start(p, at, -1, 0) || Smithing.start(p, at, sword, 7);
        r.check(!none0 && !far && !wrong && !soul && !junk && total() == 9, "no forge, too far, not a forge, missing materials or a nonsense request: refused");
        // ---- one step after the other, in the world
        hand(ItemStack.EMPTY);
        r.check(Smithing.start(p, at, sword, 2) && total() == 0 && SmithStation.isPiece(tile(0).piece) && !Smithing.start(p, at, sword, 2), "the materials become a piece on the coals; a second one does not fit");
        hand(new ItemStack(Items.STICK));
        act(SmithStation.FORGE, 0.7f);
        boolean stuck = !tile(0).piece.isEmpty() && held().getItem() == Items.STICK;
        hand(ItemStack.EMPTY);
        Smithing.Work w0 = SmithStation.work(tile(0).piece);
        act(SmithStation.FORGE, w0.heat - 2.0f * w0.half);
        float badFire = SmithStation.data(held()).getFloat("a"), hot = SmithStation.heat(held(), r.w.getTotalWorldTime());
        r.check(stuck && SmithStation.isPiece(held()) && tile(0).piece.isEmpty() && badFire > 0.2f && badFire < 0.4f && hot > 0.4f, "taken out with an empty hand only, too early: hot (" + hot + ") but badly heated (" + badFire + ")");
        use(SmithStation.BARREL);
        boolean early = tile(2).piece.isEmpty() && SmithStation.isPiece(held());
        use(SmithStation.FORGE);
        act(SmithStation.FORGE, w0.heat);
        r.check(early && SmithStation.data(held()).getFloat("a") == badFire && SmithStation.heat(held(), r.w.getTotalWorldTime()) > 0.6f, "an unshaped piece is not quenched; heating it again warms it but mends nothing");
        SmithStation.data(held()).setLong("ht", r.w.getTotalWorldTime() - 2000L);
        use(SmithStation.ANVIL);
        boolean coldStays = SmithStation.isPiece(held());
        SmithStation.data(held()).setLong("ht", r.w.getTotalWorldTime());
        use(SmithStation.ANVIL);
        act(SmithStation.ANVIL, w0.strike[0]);
        boolean noHammer = SmithStation.blows(tile(1).piece).length == 0;
        ItemStack hammer = new ItemStack(SmithStation.HAMMER);
        hand(hammer);
        act(SmithStation.ANVIL, w0.strike[0]);
        act(SmithStation.ANVIL, w0.strike[1] + w0.half);
        SmithStation.data(tile(1).piece).setLong("ht", r.w.getTotalWorldTime() - 2000L);
        act(SmithStation.ANVIL, w0.strike[2]);
        int[] b = SmithStation.blows(tile(1).piece);
        r.check(coldStays && noHammer && b.length == 2 && b[0] == 1000 && Math.abs(b[1] - 600) < 10 && hammer.getItemDamage() == 2, "only a hammer shapes it, only while it is hot (" + java.util.Arrays.toString(b) + ")");
        // ---- saved, sent, and dropped when the block is broken
        SmithStation.Tile copy = new SmithStation.Tile();
        copy.readFromNBT(tile(1).writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
        r.check(SmithStation.isPiece(copy.piece) && ItemStack.areItemStacksEqual(copy.piece, tile(1).piece), "the piece on the anvil is saved with the world");
        r.w.destroyBlock(at.add(1, 0, 0), true);
        int dropped = 0;
        for (EntityItem e : r.w.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(at).grow(4.0))) {
            dropped += SmithStation.isPiece(e.getItem()) && SmithStation.blows(e.getItem()).length == 2 ? 1 : 0;
            e.setDead();
        }
        r.w.setBlockState(at.add(1, 0, 0), SmithStation.BLOCKS[1].getDefaultState(), 3);
        r.check(dropped == 1, "breaking the anvil drops the piece with its two blows");
        // ---- the barrel
        p.inventory.clear();
        hand(new ItemStack(Items.WATER_BUCKET));
        use(SmithStation.BARREL);
        boolean filled = tile(2).bath == 1 && tile(2).charges == 4 && held().getItem() == Items.BUCKET;
        hand(new ItemStack(Items.WHEAT_SEEDS, 4));
        use(SmithStation.BARREL);
        r.check(filled && tile(2).bath == 1 && held().getCount() == 4, "a bucket of water is enough for 4 pieces; seeds do not mix into it");
        // ---- good and bad work
        give(sword, 2);
        ItemStack s = forge(sword, 2, 0.0f);
        int[] ax = Gear.affixes(s);
        r.check(s.getItem() == Armory.ITEMS[sword][2] && Gear.quality(s) >= 2 && Gear.quality(s) <= Gear.LEGENDARY && total() == 1 && tile(2).charges == 3,
                "perfect work makes " + Gear.QUALITY[Gear.quality(s)] + ", in the hand, and uses one quench");
        r.check(ax.length >= 2 && (ax[0] == 2 || ax[0] == 4) && ax[1] == 5 && "Smith".equals(Gear.tag(s).getString("by")) && Gear.tag(s).getInteger("fs") == 100, "a perfect water quench gives +5 " + (ax.length < 2 ? "?" : Gear.STAT[ax[0]]) + ", and the smith signs it");
        p.setSneaking(true);
        hand(ItemStack.EMPTY);
        use(SmithStation.BARREL);
        p.setSneaking(false);
        give(sword, 0);
        s = forge(sword, 0, 9.0f);
        r.check(tile(2).charges == 0 && !s.isEmpty() && Gear.quality(s) <= 1 && Gear.tag(s).getInteger("fs") < 40, "poured out, and in air: far off at every step still makes the piece (" + (s.isEmpty() ? "nothing" : Gear.QUALITY[Gear.quality(s)] + ", " + Gear.tag(s).getInteger("fs") + "%") + ")");
        hand(ItemStack.EMPTY);
        give(sword, 0);
        Smithing.start(p, at, sword, 0);
        tile(0).used = -100L;
        tile(0).since = r.w.getTotalWorldTime();
        tile(0).act(p, SmithStation.work(tile(0).piece).heat);
        r.check(SmithStation.isPiece(held()) && SmithStation.data(held()).getFloat("h") < 0.1f, "a claim of perfect heat right after it was laid down is not believed");
        // ---- odds
        Random rnd = new Random(7L);
        StringBuilder odds = new StringBuilder();
        boolean fits = true;
        for (int g = 0; g < Smithing.GRADE.length; ++g) {
            int[] n = new int[Gear.QUALITY.length];
            for (int i = 0; i < 20000; ++i) {
                ++n[Smithing.quality(Smithing.GRADE_AT[g], rnd, 0)];
                int lucky = Smithing.quality(Smithing.GRADE_AT[g], rnd, 500);
                fits &= Smithing.ODDS[g][lucky] > 0;
            }
            int sum = 0;
            for (int q = 0; q < Gear.QUALITY.length; ++q) {
                int want = q < 5 ? Smithing.ODDS[g][q] : 0;
                sum += want;
                fits &= Math.abs(n[q] / 200.0f - want) < 1.5f && (want > 0 || n[q] == 0);
            }
            fits &= sum == 100;
            odds.append(" ").append(Smithing.GRADE[g]).append(" ").append(java.util.Arrays.toString(n));
        }
        r.check(fits, "each grade rolls its stated odds, luck never goes past them, and never Mythic:" + odds);
        r.check(Smithing.accuracy(0.5f, 0.5f, 0.1f) == 1.0f && Math.abs(Smithing.accuracy(0.6f, 0.5f, 0.1f) - 0.6f) < 0.01f && Smithing.accuracy(0.9f, 0.5f, 0.1f) == 0.0f && Smithing.accuracy(Float.NaN, 0.5f, 0.1f) == 0.0f
                && Smithing.accuracy(Float.POSITIVE_INFINITY, 0.5f, 0.1f) == 0.0f, "timing: 100% in the middle, 60% at the edge, 0 far off or for nonsense");
        // ---- quenching: no stat twice, armor gets an enchantment
        boolean clean = true;
        for (int i = 0; i < 3000; ++i) {
            int q = 1 + i % 4;
            int[] x = Gear.affixes(Smithing.make(Armory.ITEMS[sword][1], 1.0f, q, rnd.nextFloat(), rnd, 0));
            clean &= x.length >= 2 && (x[0] == Smithing.QUENCH_STAT[q][0] || x[0] == Smithing.QUENCH_STAT[q][1]) && (x.length < 4 || x[2] != x[0]);
            for (int k = 0; k < Gear.AFFIX_STAT.length; ++k) {
                clean &= x[0] != Gear.AFFIX_STAT[k] || x[1] >= Gear.AFFIX_LO[k] && x[1] <= Gear.AFFIX_HI[k];
            }
        }
        r.check(clean, "every quench sets its own stat within range, and no stat twice");
        ItemStack helm = Smithing.make(Items.IRON_HELMET, 1.0f, 2, 1.0f, rnd, 0);
        r.check(EnchantmentHelper.getEnchantmentLevel(Enchantments.UNBREAKING, helm) == 2 && Gear.isArmor(helm) && Gear.quality(helm) >= 2, "an oil-quenched helmet has Unbreaking II");
        // ---- the crafting grid
        int top = 0, loot = 0;
        for (int i = 0; i < 3000; ++i) {
            ItemStack c = new ItemStack(i % 2 == 0 ? Armory.ITEMS[sword][0] : Items.DIAMOND_CHESTPLATE), l = c.copy();
            Smithing.rough(c, rnd, 50);
            top = Math.max(top, Gear.quality(c));
            fits = Gear.affixes(c).length <= 2;
            Gear.roll(l, rnd, 50);
            loot = Math.max(loot, Gear.quality(l));
        }
        r.check(top == 1 && fits && loot == Gear.LEGENDARY, "3000 crafted pieces are " + Gear.QUALITY[top] + " at best, 3000 found ones still reach " + Gear.QUALITY[loot]);
        ItemStack old = new ItemStack(Armory.ITEMS[sword][0]);
        Gear.setQuality(old, 4);
        ItemStack up = WeaponSelfTest.upgrade(old, "longsword", "steel");
        Smithing.rough(up, rnd, 0);
        r.check(up.getItem() == Armory.ITEMS[sword][1] && Gear.quality(up) == 4, "raising a Legendary's tier in the grid keeps it Legendary");
        InventoryCrafting none = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer who) {
                return true;
            }
        }, 3, 3);
        p.inventory.clear();
        ItemStack held = new ItemStack(Items.IRON_CHESTPLATE);
        FMLCommonHandler.instance().firePlayerCraftingEvent(p, held, none);
        p.inventory.addItemStackToInventory(new ItemStack(Items.IRON_LEGGINGS));
        FMLCommonHandler.instance().firePlayerCraftingEvent(p, new ItemStack(Items.IRON_LEGGINGS), none);
        r.check(Gear.rolled(held) && Gear.quality(held) <= 1 && Gear.rolled(p.inventory.mainInventory.get(0)) && Gear.quality(p.inventory.mainInventory.get(0)) <= 1, "crafting rolls the piece at once, also when shift-clicked");
        // ---- packets
        ByteBuf buf = Unpooled.buffer();
        new SkillNet.MsgSmith(at, 41, 3).toBytes(buf);
        new SkillNet.MsgSmith(at, 0.7f).toBytes(buf);
        SkillNet.MsgSmith m1 = new SkillNet.MsgSmith(), m2 = new SkillNet.MsgSmith();
        m1.fromBytes(buf);
        m2.fromBytes(buf);
        r.check(m1.product == 41 && m1.tier == 3 && m1.pos.equals(at) && m2.product == -1 && m2.at == 0.7f && buf.readableBytes() == 0, "both smithing packets survive the trip");
        for (int i = 0; i < 3; ++i) {
            r.w.setBlockToAir(at.add(i, 0, 0));
        }
        p.inventory.clear();
    }
}
