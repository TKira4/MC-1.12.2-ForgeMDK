package com.imba.undyingarcana;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;

/** The Cooking Pot, the Cutting Board and the Frying Pan: fire, stirring, salt, timing, burning, stale food and what the quality of a dish does. */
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

    private static void click(FoodBlocks.TileCook t, ItemStack held) {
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

    private static ItemStack cut(Item it) {
        ItemStack s = of(it);
        s.setTagInfo(Food.CUT, new net.minecraft.nbt.NBTTagByte((byte) 1));
        return s;
    }

    private static Kitchen.TilePan pan(boolean strong, ItemStack... in) {
        p.world.setBlockToAir(at);
        p.world.setBlockState(at.down(), strong ? Blocks.FIRE.getDefaultState() : Blocks.MAGMA.getDefaultState(), 2);
        p.world.setBlockState(at, Kitchen.PAN.getDefaultState());
        Kitchen.TilePan t = (Kitchen.TilePan) p.world.getTileEntity(at);
        for (ItemStack s : in) {
            click(t, s);
        }
        p.inventory.clear();
        return t;
    }

    private static void fry(Kitchen.TilePan t, int ticks) {
        for (int i = 0; i < ticks; ++i) {
            t.update();
        }
    }

    /** One side for so long, the flip, the other side as long, and out. */
    private static NBTTagCompound fried(Kitchen.TilePan t, int ticks) {
        fry(t, ticks);
        click(t, ItemStack.EMPTY);
        fry(t, ticks);
        click(t, ItemStack.EMPTY);
        return tag(find(Food.DISH));
    }

    private static ItemStack find(Item it) {
        for (ItemStack s : p.inventory.mainInventory) {
            if (s.getItem() == it) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void board() {
        p.world.setBlockToAir(at);
        p.world.setBlockState(at, Kitchen.BOARD.getDefaultState());
        Kitchen.TileBoard t = (Kitchen.TileBoard) p.world.getTileEntity(at);
        click(t, of(Items.SUGAR));
        click(t, of(Items.BREAD));
        run.check(t.pile().isEmpty(), "board: sugar and bread are not for chopping");
        ItemStack ten = new ItemStack(Items.CARROT, 10), knife = of(Kitchen.KNIFE);
        Food.stamp(ten, p.world.getTotalWorldTime(), 288000L);
        long bb = ten.getTagCompound().getLong(Food.BB);
        click(t, ten);
        run.check(t.pile().getCount() == 8 && ten.getCount() == 2, "board: takes 8 of the 10 carrots");
        for (int i = 0; i < 3; ++i) {
            click(t, knife);
        }
        t.use(p);
        run.check(t.chops == 3 && !Food.cut(t.pile()) && knife.getItemDamage() == 3, "board: three cuts are not enough, a held button does not cut (" + t.chops + ")");
        click(t, knife);
        NBTTagCompound saved = t.writeToNBT(new NBTTagCompound());
        Kitchen.TileBoard again = new Kitchen.TileBoard();
        again.readFromNBT(saved);
        run.check(Food.cut(t.pile()) && Food.cut(again.pile()) && again.pile().getCount() == 8, "board: chopped at the fourth, and saved so");
        p.inventory.clear();
        click(t, ItemStack.EMPTY);
        ItemStack out = find(Items.CARROT);
        run.check(out.getCount() == 8 && Food.cut(out) && out.getTagCompound().getLong(Food.BB) == bb && t.pile().isEmpty(), "board: 8 chopped carrots back, as fresh as before");
        run.check(FoodBlocks.toughness(of(Items.CARROT)) == 60 && FoodBlocks.toughness(out) == 36 && FoodBlocks.toughness(cut(Items.BEEF)) == 48, "chopped food cooks in three fifths of the time");
        ItemStack whole = new ItemStack(Items.CARROT, 1);
        Food.stamp(whole, p.world.getTotalWorldTime(), 288000L);
        run.check(!Food.sameFood(whole, out) && Food.sameFood(out.copy(), out), "chopped food does not join whole food in one stack");

        // one stir missed, made up for by chopping
        FoodBlocks.TilePot pot = pot(false, cut(Items.BEEF), cut(Items.POTATO), of(Food.SALT_ITEM));
        cook(pot, pot.need() / 2, true);
        cook(pot, pot.need(), false);
        run.check(pot.need() == 284 && pot.stirred == 1 && tag(bowl(pot)).getInteger("q") == Food.Q_PERFECT, "pot: chopped food makes up for a missed stir");
    }

    private static void pans() {
        Kitchen.TilePan t = pan(false, of(Items.BEEF));
        int need = t.need(), best = Kitchen.TilePan.BEST;
        run.check(need == 100 && t.cooking() && !t.ready(), "pan: a steak needs 5 s a side (" + need + ")");
        NBTTagCompound d = fried(t, need);
        run.check(d.getString("name").equals("Seared Steak") && d.getInteger("q") == Food.Q_GOOD && d.getInteger("tier") == 1 && d.getInteger("meal") == Food.M_MIGHT && d.getInteger("food") == 10 && t.ingredients.isEmpty(),
                "pan: both sides in time, no salt: a good Seared Steak (" + d + ")");
        t = pan(false, of(Items.PORKCHOP), of(Items.EGG), of(Food.SALT_ITEM));
        d = fried(t, t.need() + best);
        run.check(d.getInteger("q") == Food.Q_PERFECT && d.getString("name").equals("Bacon & Eggs") && d.getInteger("tier") == 3 && d.getInteger("food") == 15 && !t.salt, "pan: salted and in time to the last tick: perfect Bacon & Eggs (" + d + ")");

        // forgotten over a gentle fire, one side after the other
        t = pan(false, of(Items.BEEF));
        d = fried(t, 6000);
        run.check(d.getInteger("q") == Food.Q_PLAIN && !t.burnt, "pan: a gentle fire never burns it, it comes out plain (" + d.getInteger("q") + ")");

        // flips: too early is not lost, a held button is one flip, nothing comes out half raw
        t = pan(false, of(Items.BEEF));
        fry(t, 40);
        click(t, ItemStack.EMPTY);
        t.use(p);
        run.check(t.down == 1 && t.stirs == 1 && t.done[0] == 40, "pan: a held button flips once");
        fry(t, need);
        click(t, ItemStack.EMPTY);
        run.check(t.down == 0 && find(Food.DISH).isEmpty(), "pan: half raw it is flipped, not taken");
        click(t, of(Items.POTATO));
        run.check(t.ingredients.size() == 1, "pan: nothing can be added after a flip");
        fry(t, need - 40);
        NBTTagCompound saved = t.writeToNBT(new NBTTagCompound());
        Kitchen.TilePan again = new Kitchen.TilePan();
        again.readFromNBT(saved);
        run.check(t.ready() && again.done[0] == need && again.done[1] == need && again.ready(), "pan: both sides done, and saved so");
        java.util.List<ItemStack> l = t.drops();
        run.check(l.size() == 1 && l.get(0).getItem() == Food.DISH, "pan: broken when done it drops the dish");

        // back out while still raw
        t = pan(false, of(Items.BEEF));
        fry(t, 10);
        p.setSneaking(true);
        click(t, ItemStack.EMPTY);
        run.check(t.ingredients.isEmpty() && !find(Items.BEEF).isEmpty() && t.done[0] == 0, "pan: raw food can be taken back at first");
        t = pan(false, of(Items.BEEF));
        fry(t, 50);
        click(t, ItemStack.EMPTY);
        p.setSneaking(false);
        run.check(t.ingredients.size() == 1 && t.down == 0, "pan: but not once it is frying");

        // a strong fire
        t = pan(true, of(Items.BEEF));
        fry(t, 50);
        run.check(t.wantsFlip() && t.done[0] == need, "pan: a strong fire is twice as fast");
        fry(t, (best + Kitchen.TilePan.BURN) / 2);
        run.check(t.burnt && t.ingredients.isEmpty(), "pan: left on a strong fire it burns");
        click(t, ItemStack.EMPTY);
        run.check(!t.burnt && find(Food.DISH).isEmpty(), "pan: a burnt dish is scraped out");

        // every recipe, and that the stir-fry wants chopped food
        ItemStack[][] in = {{of(Items.PORKCHOP), of(Items.EGG)}, {of(Items.EGG), new ItemStack(Blocks.BROWN_MUSHROOM)}, {of(Items.WHEAT), of(Items.EGG)}, {of(Items.FISH), of(Items.POTATO)},
                {of(Items.APPLE), of(Items.SUGAR)}, {cut(Items.BEEF), cut(Items.CARROT), cut(Items.POTATO)}};
        for (int i = 0; i < in.length; ++i) {
            run.check(Kitchen.recipe(java.util.Arrays.asList(in[i])) == i, "pan: " + Kitchen.FRY_HINT[i] + " = " + Kitchen.FRY_NAME[i]);
        }
        run.check(Kitchen.recipe(java.util.Arrays.asList(of(Items.BEEF), cut(Items.CARROT), cut(Items.POTATO))) == -1, "pan: no Stir-Fry from an uncut steak");
        t = pan(false, of(Items.BEEF), of(Items.POTATO), of(Items.CARROT), of(Items.APPLE));
        run.check(t.ingredients.size() == 3, "pan: three foods and no more");

        // eaten: a meal, no bowl, no drink
        p.getEntityData().removeTag(Food.TAG);
        ItemStack dish = new ItemStack(Food.DISH, 2);
        dish.setTagCompound(d.copy());
        ItemStack left = dish.copy().getItem().onItemUseFinish(dish.copy(), p.world, p);
        run.check(left.getItem() == Food.DISH && left.getCount() == 1 && Food.groups(dish) == 1 && Food.life(dish) == 96000L && Food.mealOf(dish) == 0 && !FoodBlocks.ingredient(dish), "a fried dish leaves no bowl, keeps 4 days and cannot be cooked again");
        p.getEntityData().removeTag(Food.TAG);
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

        board();
        pans();
        p.inventory.clear();
        for (int i = 0; i < 3; ++i) {
            p.world.setBlockToAir(at.down(i));
        }
    }
}
