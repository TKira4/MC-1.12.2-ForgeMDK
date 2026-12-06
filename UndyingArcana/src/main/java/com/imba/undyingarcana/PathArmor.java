/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.ModelPathArmor;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class PathArmor
extends ItemArmor {
    public final String path;
    public final String mat;

    public PathArmor(ItemArmor.ArmorMaterial material, EntityEquipmentSlot slot, String path, String mat) {
        super(material, 0, slot);
        this.path = path;
        this.mat = mat;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String type) {
        int layer = slot == EntityEquipmentSlot.LEGS ? 2 : 1;
        return "undyingarcana:textures/models/armor/" + this.path + "_" + this.mat + "_layer_" + layer + ".png";
    }

    @Override
    @SideOnly(value=Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, EntityEquipmentSlot slot, ModelBiped original) {
        return ModelPathArmor.get(this.path, slot);
    }
}

