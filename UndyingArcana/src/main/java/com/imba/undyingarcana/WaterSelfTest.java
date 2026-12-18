package com.imba.undyingarcana;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

/** Self test for the Water Dispenser: pouring, filtering, drinking, filling, sea water, worn filters, saving and breaking. */
final class WaterSelfTest {
    private static ClanSelfTest.TP p;
    private static BlockPos at;

    private WaterSelfTest() {
    }

    private static ItemStack use(ItemStack held) {
        p.setHeldItem(EnumHand.MAIN_HAND, held);
        WaterBlocks.DISPENSER.onBlockActivated(p.world, at, p.world.getBlockState(at), p, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5f, 0.5f, 0.5f);
        return p.getHeldItemMainhand();
    }

    private static int count(ItemStack like) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            n += s.getItem() == like.getItem() ? s.getCount() : 0;
        }
        return n;
    }

    private static void ticks(WaterBlocks.TileDispenser d, int n) {
        for (int i = 0; i < n; ++i) {
            d.update();
        }
    }

    private static ItemStack flask(net.minecraft.item.Item item, int sips, int quality) {
        ItemStack s = new ItemStack(item);
        SurvivalItems.ItemFlask.set(s, sips, quality);
        return s;
    }

    static void run(ClanSelfTest.Run r) {
        at = r.s.add(0, 60, 0);
        p = WeaponSelfTest.fighter(r, "WaterTester", at, ItemStack.EMPTY);
        p.inventory.clear();
        r.w.setBlockState(at, WaterBlocks.DISPENSER.getDefaultState(), 3);
        WaterBlocks.TileDispenser d = (WaterBlocks.TileDispenser) r.w.getTileEntity(at);
        // ---- no filter: water stays as it is
        ItemStack left = use(new ItemStack(Items.WATER_BUCKET));
        ticks(d, 400);
        r.check(left.getItem() == Items.BUCKET && d.raw == 8 && d.clean == 0, "a bucket fills the dispenser with 8 sips, which stay dirty without a filter (" + d.raw + " dirty, " + d.clean + " clean)");
        use(new ItemStack(Items.GLASS_BOTTLE));
        r.check(d.raw == 6 && count(new ItemStack(Items.POTIONITEM)) == 1, "without a filter a bottle is filled with plain water");
        // ---- a filter cleans it, one sip at a time
        left = use(new ItemStack(WaterBlocks.FILTERS[1]));
        ticks(d, 29);
        int early = d.clean;
        ticks(d, 1);
        int first = d.clean;
        ticks(d, 30 * 10);
        r.check(left.isEmpty() && early == 0 && first == 1 && d.raw == 0 && d.clean == 6 && WaterBlocks.left(d.filter) == 122, "a charcoal filter cleans a sip every 1.5 s and wears by one each (" + d.clean + " clean, " + WaterBlocks.left(d.filter) + " left)");
        // ---- drinking
        Survival.data(p).setFloat("th", 10.0f);
        use(ItemStack.EMPTY);
        r.check(Survival.thirst(p) == 13.0f && d.clean == 5, "an empty hand drinks one clean sip (thirst " + Survival.thirst(p) + ")");
        Survival.data(p).setFloat("th", 20.0f);
        use(ItemStack.EMPTY);
        r.check(d.clean == 5, "a player who is not thirsty wastes nothing");
        // ---- bottles and flasks
        use(new ItemStack(Items.GLASS_BOTTLE));
        r.check(d.clean == 3 && count(new ItemStack(SurvivalItems.DRINKS[0])) == 1, "a glass bottle becomes purified water");
        left = use(flask(SurvivalItems.CANTEEN, 2, 0));
        r.check(d.clean == 0 && SurvivalItems.ItemFlask.sips(left) == 5 && SurvivalItems.ItemFlask.clean(left), "a canteen is topped up with clean water (" + SurvivalItems.ItemFlask.sips(left) + ")");
        left = use(flask(SurvivalItems.WATERSKIN, 4, 1));
        r.check(d.raw == 4 && SurvivalItems.ItemFlask.sips(left) == 0, "dirty water in a waterskin is poured in");
        left = use(flask(SurvivalItems.WATERSKIN, 0, 1));
        r.check(d.raw == 4 && SurvivalItems.ItemFlask.sips(left) == 0, "the tap gives nothing while the filter is still working");
        // ---- full jug
        use(new ItemStack(Items.WATER_BUCKET));
        use(new ItemStack(Items.WATER_BUCKET));
        left = use(new ItemStack(Items.WATER_BUCKET));
        r.check(d.total() == 20 && left.getItem() == Items.WATER_BUCKET, "a bucket that does not fit is kept (" + d.total() + "/24)");
        left = use(flask(SurvivalItems.CANTEEN, 8, 1));
        r.check(d.total() == 24 && SurvivalItems.ItemFlask.sips(left) == 4, "a flask pours in only what fits");
        ticks(d, 30 * 24);
        r.check(d.clean == 24 && d.raw == 0 && r.w.getBlockState(at).getActualState(r.w, at).getValue(WaterBlocks.LEVEL) == 4
                && r.w.getBlockState(at).getActualState(r.w, at).getValue(WaterBlocks.CLEAR), "a full clean jug looks full and clean");
        // ---- saving
        WaterBlocks.TileDispenser copy = new WaterBlocks.TileDispenser();
        copy.readFromNBT(d.writeToNBT(new NBTTagCompound()));
        r.check(copy.clean == 24 && copy.raw == 0 && WaterBlocks.left(copy.filter) == WaterBlocks.left(d.filter) && copy.kind() == 1, "water and filter are saved");
        // ---- sea water
        d.clean = 0;
        use(flask(SurvivalItems.WATERSKIN, 4, 2));
        ticks(d, 600);
        boolean stuck = d.raw == 4 && d.clean == 0;
        int had = count(new ItemStack(WaterBlocks.FILTERS[1]));
        use(new ItemStack(WaterBlocks.FILTERS[2]));
        boolean back = count(new ItemStack(WaterBlocks.FILTERS[1])) == had + 1;
        ticks(d, 40);
        r.check(stuck && back && d.raw == 0 && d.clean == 4, "only a relic filter cleans sea water, and the old filter comes back when swapped");
        // ---- a worn-out filter
        ItemStack worn = new ItemStack(WaterBlocks.FILTERS[0]);
        worn.setItemDamage(WaterBlocks.LIFE[0] - 2);
        use(worn);
        use(new ItemStack(Items.WATER_BUCKET));
        ticks(d, 60 * 8);
        r.check(d.filter.isEmpty() && d.clean == 6 && d.raw == 6, "a filter with 2 sips left cleans 2 and breaks (" + d.clean + " clean, " + d.raw + " dirty)");
        // ---- taking it out, and breaking the block
        use(new ItemStack(WaterBlocks.FILTERS[0]));
        p.setSneaking(true);
        left = use(ItemStack.EMPTY);
        p.setSneaking(false);
        r.check(d.filter.isEmpty() && count(new ItemStack(WaterBlocks.FILTERS[0])) >= 1, "sneaking with an empty hand takes the filter out");
        use(PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), PotionTypes.WATER));
        r.check(d.raw == 8, "a water bottle is worth 2 sips");
        use(new ItemStack(WaterBlocks.FILTERS[2]));
        r.w.destroyBlock(at, true);
        int filters = 0, blocks = 0;
        for (EntityItem e : r.w.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(at).grow(4.0))) {
            filters += e.getItem().getItem() == WaterBlocks.FILTERS[2] ? 1 : 0;
            blocks += e.getItem().getItem() == net.minecraft.item.Item.getItemFromBlock(WaterBlocks.DISPENSER) ? 1 : 0;
            e.setDead();
        }
        r.check(filters == 1 && blocks == 1, "breaking it drops the dispenser and its filter");
        int recipes = 0;
        for (String n : new String[]{"water_dispenser", "cloth_filter", "charcoal_filter", "relic_filter"}) {
            net.minecraft.item.crafting.IRecipe c = net.minecraft.item.crafting.CraftingManager.getRecipe(new net.minecraft.util.ResourceLocation("undyingarcana", "wt_" + n));
            recipes += c != null && c.getRecipeOutput().getItem().getRegistryName().getResourcePath().equals(n) ? 1 : 0;
        }
        r.check(recipes == 4, "the dispenser and its three filters can be crafted");
        p.setDead();
        r.w.removeEntity(p);
    }
}
