/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillNet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class HitStop {
    public static final double MIN_HEAVY = 0.3;
    private static final Map<EntityLivingBase, Pin> PINNED = new WeakHashMap<EntityLivingBase, Pin>();

    private HitStop() {
    }

    public static void onHit(SkillCtx c, EntityLivingBase t, double heavy) {
        if (heavy < 0.3 || t.world.isRemote || t.isDead) {
            return;
        }
        if (c.p instanceof EntityPlayerMP) {
            SkillNet.NET.sendTo(new SkillNet.MsgShake((float)(0.25 + 0.45 * heavy), 3), c.p);
        }
        if (t instanceof EntityPlayer) {
            return;
        }
        HitStop.pin(t, 1 + (int)Math.round(heavy * 3.0) - (t.isNonBoss() ? 0 : 1));
    }

    public static void pin(EntityLivingBase t, int ticks) {
        if (ticks <= 0 || t.world.isRemote || t.isDead || t instanceof EntityPlayer || t.isRiding()) {
            return;
        }
        Pin p = PINNED.get(t);
        long now = t.world.getTotalWorldTime();
        boolean fresh = p == null || p.until < now;
        if (fresh) {
            p = new Pin();
            p.x = t.posX;
            p.y = t.posY;
            p.z = t.posZ;
            PINNED.put(t, p);
        }
        // a second blow during the pause adds to the push that is waiting, it does not replace it
        p.mx = fresh ? t.motionX : p.mx / 2.0 + t.motionX;
        p.my = fresh ? t.motionY : Math.max(p.my, t.motionY);
        p.mz = fresh ? t.motionZ : p.mz / 2.0 + t.motionZ;
        p.until = Math.min(now + 6L, Math.max(p.until, now + (long)ticks));
        t.motionZ = 0.0;
        t.motionY = 0.0;
        t.motionX = 0.0;
        t.velocityChanged = true;
    }

    /** Keeps a knockback for the end of the pause (same sums as EntityLivingBase.knockBack); false when the target is not held. */
    static boolean push(EntityLivingBase t, double strength, double rx, double rz) {
        Pin p = PINNED.get(t);
        if (p == null || p.until < t.world.getTotalWorldTime()) {
            return false;
        }
        if (t.getRNG().nextDouble() < t.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.KNOCKBACK_RESISTANCE).getAttributeValue()) {
            return true;
        }
        t.isAirBorne = true;
        double f = Math.max(1.0E-4, Math.sqrt(rx * rx + rz * rz));
        p.mx = p.mx / 2.0 - rx / f * strength;
        p.mz = p.mz / 2.0 - rz / f * strength;
        if (t.onGround) {
            p.my = Math.max(p.my, Math.min(0.4, strength));
        }
        return true;
    }

    @SubscribeEvent
    public static void onLiving(LivingEvent.LivingUpdateEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || PINNED.isEmpty()) {
            return;
        }
        Pin p = PINNED.get(t);
        if (p == null) {
            return;
        }
        long now = t.world.getTotalWorldTime();
        if (t.isDead || now >= p.until) {
            PINNED.remove(t);
            if (!t.isDead) {
                t.motionX = p.mx;
                t.motionY = p.my;
                t.motionZ = p.mz;
                t.velocityChanged = true;
            }
            return;
        }
        t.motionZ = 0.0;
        t.motionY = 0.0;
        t.motionX = 0.0;
        t.setPositionAndUpdate(p.x, p.y, p.z);
        t.fallDistance = 0.0f;
    }

    private static final class Pin {
        long until;
        double x;
        double y;
        double z;
        double mx;
        double my;
        double mz;

        private Pin() {
        }
    }
}

