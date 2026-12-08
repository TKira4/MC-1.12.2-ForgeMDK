package com.imba.undyingarcana;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.RecipeRepairItem;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Vanilla crafting-grid repair (two of the same damaged item) throws away all NBT: quality,
 * affixes, weapon level and talents, gun tier, enchantments and socketed jewels. This replaces
 * that recipe: the better of the two items keeps its data, the other one's jewels come back.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public class GridRepair extends RecipeRepairItem {

    @SubscribeEvent
    public static void register(RegistryEvent.Register<IRecipe> e) {
        e.getRegistry().register(new GridRepair().setRegistryName("minecraft", "repairitem"));
    }

    /** The two stacks a repair uses, or null when the grid is not exactly two items. */
    static ItemStack[] pair(IInventory inv) {
        ItemStack a = ItemStack.EMPTY;
        ItemStack b = ItemStack.EMPTY;
        for (int i = 0; i < inv.getSizeInventory(); ++i) {
            ItemStack s = inv.getStackInSlot(i);
            if (s.isEmpty()) {
                continue;
            }
            if (a.isEmpty()) {
                a = s;
            } else if (b.isEmpty()) {
                b = s;
            } else {
                return null;
            }
        }
        return a.isEmpty() || b.isEmpty() ? null : new ItemStack[]{a, b};
    }

    /** Ranks what an item would lose: quality, weapon level, gun tier, jewels, enchantments. */
    static long worth(ItemStack s) {
        long w = Gear.quality(s);
        w = w * 100000L + Math.min(99999, WeaponLevel.xp(s));
        w = w * 10L + GunLogic.tier(s);
        w = w * 10L + Math.min(9, Gear.jewels(s).tagCount());
        w = w * 100L + Math.min(99, EnchantmentHelper.getEnchantments(s).size());
        return w;
    }

    /** The stack whose data survives the repair (the first one on a tie). */
    static ItemStack keeper(ItemStack a, ItemStack b) {
        return worth(b) > worth(a) ? b : a;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack out = super.getCraftingResult(inv);
        ItemStack[] p = pair(inv);
        if (out.isEmpty() || p == null || (!p[0].hasTagCompound() && !p[1].hasTagCompound())) {
            return out;
        }
        ItemStack k = keeper(p[0], p[1]).copy();
        k.setCount(1);
        k.setItemDamage(out.getItemDamage());
        return k;
    }

    /** Server: give back the jewels socketed in the item that was used up. */
    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent e) {
        EntityPlayer pl = e.player;
        if (pl == null || pl.world.isRemote || !(e.craftMatrix instanceof InventoryCrafting)) {
            return;
        }
        InventoryCrafting inv = (InventoryCrafting) e.craftMatrix;
        if (!(CraftingManager.findMatchingRecipe(inv, pl.world) instanceof GridRepair)) {
            return;
        }
        int n = refund(inv, pl);
        if (n > 0) {
            pl.sendStatusMessage(new TextComponentString("§7" + n + (n == 1 ? " jewel" : " jewels") + " returned from the item used up."), true);
        }
    }

    /** Returns the used-up item's jewels to the player; the count returned. */
    static int refund(InventoryCrafting inv, EntityPlayer pl) {
        ItemStack[] p = pair(inv);
        if (p == null) {
            return 0;
        }
        ItemStack used = keeper(p[0], p[1]) == p[0] ? p[1] : p[0];
        NBTTagList js = Gear.jewels(used);
        for (int i = 0; i < js.tagCount(); ++i) {
            ItemStack jw = Jewelry.jewel(js.getCompoundTagAt(i));
            if (!pl.inventory.addItemStackToInventory(jw)) {
                pl.dropItem(jw, false);
            }
        }
        return js.tagCount();
    }
}
