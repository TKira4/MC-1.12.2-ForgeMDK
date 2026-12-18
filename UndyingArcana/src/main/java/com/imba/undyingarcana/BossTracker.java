package com.imba.undyingarcana;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Where the living bosses are. Once a second every player gets the nearest ones in their dimension for BossHud.
 * A boss left behind in an unloaded chunk keeps its last known place until somebody loads that chunk again.
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public final class BossTracker {
    static final int SHOWN = 3;
    private static final Gson GSON = new Gson();

    public static final class Mark {
        public String name;
        /** Health in percent. */
        public int x, y, z, hp;
        /** False when its chunk is not loaded: x, y, z is where it was last seen. */
        public boolean live;
        transient int dim;
    }

    static final Map<UUID, Mark> MARKS = new LinkedHashMap<>();

    private BossTracker() {
    }

    static boolean isBoss(Entity e) {
        return e.isEntityAlive() && (e instanceof EntityLSBoss && !((EntityLSBoss) e).isLesser() || e instanceof EntityFaction && ((EntityFaction) e).isBoss());
    }

    static void scan(World w) {
        int dim = w.provider.getDimension();
        for (Mark m : MARKS.values()) {
            m.live &= m.dim != dim;
        }
        for (Entity e : w.loadedEntityList) {
            if (!isBoss(e)) {
                continue;
            }
            EntityLivingBase b = (EntityLivingBase) e;
            Mark m = MARKS.computeIfAbsent(e.getUniqueID(), k -> new Mark());
            m.name = b.getName();
            m.x = (int) Math.floor(b.posX);
            m.y = (int) Math.floor(b.posY);
            m.z = (int) Math.floor(b.posZ);
            m.hp = Math.max(1, Math.round(b.getHealth() * 100.0f / b.getMaxHealth()));
            m.dim = dim;
            m.live = true;
        }
        // its chunk is loaded but it is not there: it was slain, or it left
        for (Iterator<Mark> it = MARKS.values().iterator(); it.hasNext(); ) {
            Mark m = it.next();
            if (m.dim == dim && !m.live && w.isBlockLoaded(new BlockPos(m.x, 64, m.z))) {
                it.remove();
            }
        }
    }

    /** The nearest bosses within bossHudRange blocks, nearest first. */
    static List<Mark> near(World w, double x, double z) {
        double r = Balance.get().bossHudRange;
        List<Mark> l = new ArrayList<>();
        for (Mark m : MARKS.values()) {
            if (m.dim == w.provider.getDimension() && dist2(m, x, z) <= r * r) {
                l.add(m);
            }
        }
        l.sort(Comparator.comparingDouble(m -> dist2(m, x, z)));
        return l.size() > SHOWN ? new ArrayList<>(l.subList(0, SHOWN)) : l;
    }

    private static double dist2(Mark m, double x, double z) {
        return (m.x + 0.5 - x) * (m.x + 0.5 - x) + (m.z + 0.5 - z) * (m.z + 0.5 - z);
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        World w = e.world;
        // a gate dungeon has its own HUD, and its boss is always in the last room
        if (e.phase != TickEvent.Phase.END || w.isRemote || w.getTotalWorldTime() % 20L != 7L || w.playerEntities.isEmpty() || w.provider.getDimension() == GateDimension.ID) {
            return;
        }
        scan(w);
        if (MARKS.isEmpty()) {
            return;
        }
        for (EntityPlayer p : w.playerEntities) {
            if (p instanceof EntityPlayerMP && !(p instanceof FakePlayer)) {
                List<Mark> l = near(w, p.posX, p.posZ);
                if (!l.isEmpty()) {
                    SkillNet.NET.sendTo(new SkillNet.MsgBossHud(GSON.toJson(l)), (EntityPlayerMP) p);
                }
            }
        }
    }

    /** Single player: the next world must not show the last world's bosses. */
    @SubscribeEvent
    public static void onUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            MARKS.clear();
        }
    }
}
