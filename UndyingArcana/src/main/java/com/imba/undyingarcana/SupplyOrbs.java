/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.Survival;
import com.imba.undyingarcana.SurvivalItems;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class SupplyOrbs {
    public static final int MANA = 0;
    public static final int WATER = 1;
    private static final String TAG = "ua_supply";
    private static final int MANA_AMOUNT = 40;
    private static final int LIFE = 1200;

    private SupplyOrbs() {
    }

    public static void drop(EntityLivingBase dead, int kind) {
        if (kind == 1 && !Survival.on(dead.world)) {
            kind = 0;
        }
        ItemStack s = kind == 0 ? (Power.MANA_POTION == null ? ItemStack.EMPTY : new ItemStack(Power.MANA_POTION)) : (SurvivalItems.DRINKS[0] == null ? ItemStack.EMPTY : new ItemStack(SurvivalItems.DRINKS[0]));
        if (s.isEmpty()) {
            return;
        }
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger(TAG, kind);
        s.setTagCompound(t);
        s.setStackDisplayName(kind == 0 ? "\u00a7bMana Orb" : "\u00a73Water Orb");
        EntityItem it = new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, s);
        it.setDefaultPickupDelay();
        it.lifespan = 1200;
        dead.world.spawnEntity(it);
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onPickup(EntityItemPickupEvent e) {
        ItemStack s = e.getItem().getItem();
        if (!s.hasTagCompound() || !s.getTagCompound().hasKey(TAG)) {
            return;
        }
        e.setCanceled(true);
        EntityPlayer p = e.getEntityPlayer();
        if (p.world.isRemote || !(p instanceof EntityPlayerMP) || e.getItem().isDead) {
            return;
        }
        EntityPlayerMP mp = (EntityPlayerMP)p;
        int kind = s.getTagCompound().getInteger(TAG);
        if (kind == 0) {
            if (Power.mana(mp) >= (float)Power.maxMana(mp) - 0.5f) {
                return;
            }
            float restore = Math.max(40.0f, 0.12f * (float)Power.maxMana(mp));
            Power.setMana(mp, Math.min((float)Power.maxMana(mp), Power.mana(mp) + restore));
            Power.sync(mp, true);
            Fx.at(p.world, 18, 8, p.posX, p.posY + 1.0, p.posZ, 0.6);
            Fx.sound(p.world, p.posX, p.posY + 1.0, p.posZ, "minecraft:entity.experience_orb.pickup", 0.6f, 0.7f);
        } else {
            if (!Survival.on(p.world) || Survival.thirst(p) >= 19.5f) {
                return;
            }
            Survival.drink(p, 6.0f, 3.0f, 0);
            Fx.at(p.world, 18, 2, p.posX, p.posY + 1.0, p.posZ, 0.5);
            Fx.sound(p.world, p.posX, p.posY + 1.0, p.posZ, "minecraft:entity.generic.drink", 0.5f, 1.4f);
        }
        s.shrink(1);
        if (s.isEmpty()) {
            e.getItem().setDead();
        }
    }
}

