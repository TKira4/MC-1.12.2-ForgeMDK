/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntitySpecialArrow;
import com.imba.undyingarcana.Stats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class SpecialArrowItem
extends ItemArrow {
    public final int kind;

    public SpecialArrowItem(int kind) {
        this.kind = kind;
    }

    public EntityArrow createArrow(World world, ItemStack stack, EntityLivingBase shooter) {
        EntitySpecialArrow arrow = new EntitySpecialArrow(world, shooter, this.kind);
        arrow.setPower(SpecialArrowItem.powerOf(shooter, this.kind));
        return arrow;
    }

    static boolean powerOf(EntityLivingBase shooter, int kind) {
        if (!(shooter instanceof EntityPlayer)) {
            return false;
        }
        EntityPlayer p = (EntityPlayer)shooter;
        return Stats.isRanger(p) && Stats.rank(p, 'r') >= kind + 1;
    }
}

