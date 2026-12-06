/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class LegendBow
extends ItemBow {
    public LegendBow() {
        this.setMaxDamage(1200);
        this.addPropertyOverride(new ResourceLocation("pull"), new IItemPropertyGetter(){

            public float apply(ItemStack stack, World world, EntityLivingBase e) {
                if (e == null || e.getActiveItemStack() != stack) {
                    return 0.0f;
                }
                return (float)(stack.getMaxItemUseDuration() - e.getItemInUseCount()) / 20.0f;
            }
        });
    }

    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.EPIC;
    }

    @SideOnly(value=Side.CLIENT)
    public boolean hasEffect(ItemStack stack) {
        return true;
    }
}

