/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Stats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Pierce {
    public static final float MAX_PIERCE = 0.6f;
    private static final int MAX_STACKS = 5;

    private Pierce() {
    }

    public static float armorPierce(EntityPlayerMP p) {
        float v = Stats.isWarrior(p) || Stats.isRanger(p) ? 0.2f : 0.0f;
        return Math.min(0.6f, v += p.getEntityData().getFloat("ua_apen_gear"));
    }

    public static float spellPierce(EntityPlayerMP p) {
        float v = Stats.isMage(p) ? 0.2f : 0.0f;
        return Math.min(0.6f, v += p.getEntityData().getFloat("ua_spen_gear"));
    }

    public static void addSunder(EntityLivingBase t, long now, int stacks) {
        NBTTagCompound d = t.getEntityData();
        int n = d.getLong("ua_sunderT") > now ? d.getInteger("ua_sunder") : 0;
        d.setInteger("ua_sunder", Math.min(5, n + stacks));
        d.setLong("ua_sunderT", now + 160L);
    }

    public static void addHex(EntityLivingBase t, long now, int stacks) {
        NBTTagCompound d = t.getEntityData();
        int n = d.getLong("ua_hexT") > now ? d.getInteger("ua_hex") : 0;
        d.setInteger("ua_hex", Math.min(5, n + stacks));
        d.setLong("ua_hexT", now + 160L);
    }

    public static int sunder(EntityLivingBase t, long now) {
        NBTTagCompound d = t.getEntityData();
        return d.getLong("ua_sunderT") > now ? d.getInteger("ua_sunder") : 0;
    }

    public static int hex(EntityLivingBase t, long now) {
        NBTTagCompound d = t.getEntityData();
        return d.getLong("ua_hexT") > now ? d.getInteger("ua_hex") : 0;
    }

    private static float armorFactor(float damage, float armor, float toughness) {
        float f = 2.0f + toughness / 4.0f;
        float f1 = Math.max(0.0f, Math.min(armor - damage / f, 20.0f));
        f1 = Math.max(armor / 5.0f, f1);
        f1 = Math.min(20.0f, f1);
        return 1.0f - f1 / 25.0f;
    }

    public static boolean isMagic(DamageSource s) {
        return s.isMagicDamage() || s.getDamageType().contains("wizardry");
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || e.getAmount() <= 0.0f) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        if (!(src instanceof EntityPlayerMP) || src == t) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)src;
        DamageSource s = e.getSource();
        long now = t.world.getTotalWorldTime();
        float amount = e.getAmount();
        if (Pierce.isMagic(s)) {
            PotionEffect res = t.getActivePotionEffect(MobEffects.RESISTANCE);
            if (res == null || s.isDamageAbsolute()) {
                return;
            }
            float pierce = Math.min(0.9f, Pierce.spellPierce(p) + 0.1f * (float)Pierce.hex(t, now));
            float cut = Math.min(1.0f, 0.2f * (float)(res.getAmplifier() + 1));
            float before = 1.0f - cut;
            float after = 1.0f - cut * (1.0f - pierce);
            if (before > 0.05f) {
                e.setAmount(amount * after / before);
            }
            return;
        }
        if (s.isUnblockable()) {
            return;
        }
        float armor = t.getTotalArmorValue();
        if (armor <= 0.0f) {
            return;
        }
        float tough = (float)t.getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).getAttributeValue();
        float pierce = Pierce.armorPierce(p);
        float pierced = Math.max(0.0f, armor * (1.0f - pierce) - 2.0f * (float)Pierce.sunder(t, now));
        float full = Pierce.armorFactor(amount, armor, tough);
        float less = Pierce.armorFactor(amount, pierced, tough);
        if (full > 0.01f) {
            e.setAmount(amount * less / full);
        }
    }
}

