/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class SkillEvents {
    private static final Map<UUID, Counter> COUNTERS = new HashMap<UUID, Counter>();

    private SkillEvents() {
    }

    public static void startCounter(SkillCtx c, float dmg, int ticks) {
        Counter k = new Counter();
        k.c = c;
        k.dmg = dmg;
        k.until = c.w.getTotalWorldTime() + (long)ticks;
        COUNTERS.put(c.p.getUniqueID(), k);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        COUNTERS.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            COUNTERS.clear();
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerMP) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.getEntityLiving();
        Counter k = COUNTERS.get(p.getUniqueID());
        if (k == null) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        if (now > k.until || p.isDead) {
            COUNTERS.remove(p.getUniqueID());
            return;
        }
        if (e.getSource().isUnblockable()) {
            return;
        }
        e.setCanceled(true);
        if (now - k.last < 4L) {
            return;
        }
        k.last = now;
        Fx.send(p.world, 3, 0, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, 1.2, 0.0, 4, -1);
        Fx.sound(p, "minecraft:item.shield.block", 1.0f, 1.4f);
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityLivingBase && SkillShapes.isTarget(src) && src.getDistance(p) < 8.0f) {
            EntityLivingBase t = (EntityLivingBase)src;
            Fx.send(p.world, 1, k.c.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, t.posX - p.posX, 0.0, t.posZ - p.posZ, 1.5, 0.0, 4, -1);
            SkillShapes.damage(k.c, t, k.dmg * 2.0f, SkillShapes.hit().push(0.8).noFx());
            Fx.sound(p, "minecraft:entity.player.attack.crit", 1.0f, 0.8f);
            SkillServer.msg(p, "\u00a7fCounter!");
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerMP) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.getEntityLiving();
        long until = p.getEntityData().getLong("za_phoenix");
        if (until <= p.world.getTotalWorldTime()) {
            return;
        }
        p.getEntityData().removeTag("za_phoenix");
        e.setCanceled(true);
        p.setHealth(p.getMaxHealth() * 0.5f);
        p.extinguish();
        p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 4, false, true));
        p.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 200, 0, false, true));
        Fx.send(p.world, 50, 1, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 0.5, 0.0, 8, -1);
        Fx.send(p.world, Fx.v(6, 2), 1, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 10.0, 1.8, 20, -1);
        Fx.at(p.world, Fx.v(5, 1), 1, p.posX, p.posY, p.posZ, 4.0);
        for (EntityLivingBase t : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 5.0)) {
            t.setFire(6);
            t.motionY = 0.6;
            t.velocityChanged = true;
        }
        Fx.sound(p, "minecraft:entity.blaze.death", 1.2f, 0.6f);
        Fx.sound(p, "minecraft:item.totem.use", 1.0f, 1.2f);
        SkillServer.msg(p, "\u00a76The Phoenix rises again!");
    }

    private static final class Counter {
        SkillCtx c;
        float dmg;
        long until;
        long last;

        private Counter() {
        }
    }
}

