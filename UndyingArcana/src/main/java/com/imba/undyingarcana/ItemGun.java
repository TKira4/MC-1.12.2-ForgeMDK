/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.GunLogic;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class ItemGun
extends Item {
    public final String type;
    public final String legend;

    public ItemGun(String type, String legend) {
        this.type = type;
        this.legend = legend;
        this.setMaxStackSize(1);
        this.setMaxDamage(legend.isEmpty() ? 900 : 3000);
        this.setFull3D();
    }

    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack st = p.getHeldItem(hand);
        if (hand != EnumHand.MAIN_HAND) {
            return new ActionResult<ItemStack>(EnumActionResult.PASS, st);
        }
        if (!w.isRemote && p instanceof EntityPlayerMP) {
            GunLogic.trigger((EntityPlayerMP)p, st);
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
    }

    public void onUpdate(ItemStack st, World w, Entity e, int slot, boolean selected) {
        if (!w.isRemote && e instanceof EntityPlayerMP) {
            GunLogic.tick((EntityPlayerMP)e, st, selected);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return repair.getItem() == Items.IRON_INGOT || super.getIsRepairable(toRepair, repair);
    }

    public EnumRarity getRarity(ItemStack stack) {
        if (!this.legend.isEmpty()) {
            return EnumRarity.EPIC;
        }
        int t = GunLogic.tier(stack);
        return t >= 3 ? EnumRarity.EPIC : (t >= 2 ? EnumRarity.RARE : EnumRarity.UNCOMMON);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        int t = GunLogic.tier(stack);
        String n = super.getItemStackDisplayName(stack);
        return t > 0 && this.legend.isEmpty() ? Armory.TIER_NAME[t] + " " + n : n;
    }

    @SideOnly(value=Side.CLIENT)
    public boolean hasEffect(ItemStack stack) {
        return !this.legend.isEmpty();
    }

    @SideOnly(value=Side.CLIENT)
    public void addInformation(ItemStack st, World w, List<String> tip, ITooltipFlag flag) {
        tip.add("\u00a77Ammo: \u00a7f" + GunLogic.mag(st) + "/" + GunLogic.magSize(st, this.type) + " \u00a78(" + GunLogic.ammoName(this.type) + ")");
        tip.add("\u00a77Needs Archery " + GunLogic.needLevel(this.type) + ". Right-click: fire, sneak + right-click: reload.");
    }
}

