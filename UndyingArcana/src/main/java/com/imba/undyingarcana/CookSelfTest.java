package com.imba.undyingarcana;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;

/** The Cooking Pot: fire, stirring, salt, timing, burning, stale food and what the quality of a dish does. */
final class CookSelfTest {
    private static ClanSelfTest.TP p;
    private static ClanSelfTest.Run run;
    private static BlockPos at;

    private CookSelfTest() {
    }

    private static FoodBlocks.TilePot pot(boolean strong, ItemStack... in) {
        p.world.setBlockToAir(at);
        p.world.setBlockState(at.down(2), Blocks.NETHERRACK.getDefaultState());
        p.world.setBlockState(at.down(), strong ? Blocks.FIRE.getDefaultState() : Blocks.MAGMA.getDefaultState(), 2);
        p.world.setBlockState(at, FoodBlocks.POT.getDefaultState());
        FoodBlocks.TilePot t = (FoodBlocks.TilePot) p.world.getTileEntity(at);
        click(t, new ItemStack(Items.WATER_BUCKET));
        for (ItemStack s : in) {
            click(t, s);
        }
        return t;
    }

    private static void click(FoodBlocks.TilePot t, ItemStack held) {
        p.setHeldItem(EnumHand.MAIN_HAND, held);
        t.clicked = -100L;
        t.use(p);
    }

    private static void cook(FoodBlocks.TilePot t, int until, boolean stir) {
        for (int i = 0; i < 4000 && t.result == null && t.cook < until; ++i) {
            t.update();
            if (stir && t.wants() >= 0) {
                click(t, ItemStack.EMPTY);
            }
        }
    }

    /** Takes one bowl out. */
    private static ItemStack bowl(FoodBlocks.TilePot t) {
        p.inventory.clear();
        click(t, new ItemStack(Items.BOWL));
        for (ItemStack s : p.inventory.mainInventory) {
            if (s.getItem() == Food.STEW) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    private static NBTTagCompound tag(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
    }

    private static ItemStack of(Item it) {
        return new ItemStack(it);
    }

    static void run(ClanSelfTest.Run r, ClanSelfTest.TP player, BlockPos where) {
        run = r;
        p = player;
        at = where.up();
        int best = FoodBlocks.TilePot.BEST, end = best + FoodBlocks.TilePot.BURN;

        // left alone over a gentle fire
        FoodBlocks.TilePot t = pot(false, of(Items.BEEF), of(Items.POTATO));
        int need = t.need();
        run.check(t.heat() == 1 && need == 340 && bowl(t).isEmpty() && t.result == null, "pot: raw beef and a potato need 17 s, no bowl before that (" + need + ")");
        for (int i = 0; i < 6000; ++i) {
            t.update();
        }
        NBTTagCompound plain = tag(bowl(t));
        run.check(plain.getInteger("q") == Food.Q_PLAIN && plain.getInteger("food") == 16 && plain.getString("name").equals("Steak & Potatoes") && !t.water && t.result == null,
                "pot: forgotten for 5 minutes over a gentle fire it is still a plain Steak & Potatoes, as good as from cooked steak (" + plain + ")");

        // all of it right
        t = pot(false, of(Items.BEEF), of(Items.POTATO), of(Food.SALT_ITEM));
        cook(t, need, true);
        NBTTagCompound mid = t.writeToNBT(new NBTTagCompound());
        run.check(t.salt && t.stirred == 3 && t.fuss == 0 && mid.getBoolean("salt") && mid.getInteger("stirred") == 3 && mid.getInteger("cook") == t.cook, "pot: salted, stirred twice in time, and saved so");
        ItemStack fine = bowl(t);
        run.check(tag(fine).getInteger("q") == Food.Q_PERFECT && fine.getDisplayName().equals("Perfect Steak & Potatoes"), "pot: salt, both stirs, taken in time: " + fine.getDisplayName());
        p.getEntityData().removeTag(Food.TAG);
        Food.applyMeal(p, Food.M_MIGHT, 3, Food.Q_PERFECT);
        run.check(Food.mealLeft(p) == 18000 && Math.abs(Food.mealPow(p, Food.M_MIGHT) - 1.8f) < 0.001f, "Perfect dish: meal 15 min and 20% stronger (" + Food.mealLeft(p) + ", " + Food.mealPow(p, Food.M_MIGHT) + ")");
        p.getEntityData().removeTag(Food.TAG);
        Food.applyMeal(p, Food.M_MIGHT, 3);
        run.check(Food.mealLeft(p) == 12000 && Math.abs(Food.mealPow(p, Food.M_MIGHT) - 1.5f) < 0.001f, "a dish without a quality counts as plain");
        p.getEntityData().removeTag(Food.TAG);

        // a held button, stirring for nothing
        t = pot(false, of(Items.BEEF), of(Items.POTATO));
        t.update();
        click(t, ItemStack.EMPTY);
        p.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        t.use(p);
        t.use(p);
        run.check(t.fuss == 1 && t.stirred == 0, "pot: stirred for nothing once, a held button is one stir (" + t.fuss + ")");

        // a strong fire
        t = pot(true, of(Items.BEEF), of(Items.POTATO));
        t.update();
        run.check(t.heat() == 2 && t.cook == 2, "pot: a strong fire cooks twice as fast");
        cook(t, need + end, false);
        run.check(t.result != null && t.result.getBoolean("burnt") && t.servings == 1, "pot: left on a strong fire it burns");
        NBTTagCompound burnt = tag(bowl(t));
        run.check(burnt.getInteger("meal") == 0 && burnt.getInteger("g") == 0 && burnt.getInteger("food") == 2, "burnt stew: 2 food, no meal, no nutrition");
        t = pot(true, of(Items.BEEF), of(Items.POTATO));
        cook(t, need + end, false);
        p.setSneaking(true);
        click(t, ItemStack.EMPTY);
        p.setSneaking(false);
        run.check(t.result == null && !t.water, "pot: a burnt dish can be thrown out");

        // stale food
        long now = p.world.getTotalWorldTime();
        ItemStack old = of(Items.BEEF), old2 = of(Items.POTATO);
        Food.stamp(old, now, 72000L);
        Food.stamp(old2, now, 72000L);
        old.getTagCompound().setLong(Food.BB, now + 100L);
        old2.getTagCompound().setLong(Food.BB, now + 100L);
        t = pot(false, old, old2);
        cook(t, need + best + 1, false);
        NBTTagCompound stale = tag(bowl(t));
        run.check(stale.getInteger("q") == Food.Q_POOR && stale.getInteger("food") == 12, "pot: food about to spoil makes a poor dish (" + stale.getInteger("q") + ", food " + stale.getInteger("food") + ")");

        p.inventory.clear();
        for (int i = 0; i < 3; ++i) {
            p.world.setBlockToAir(at.down(i));
        }
    }
}
