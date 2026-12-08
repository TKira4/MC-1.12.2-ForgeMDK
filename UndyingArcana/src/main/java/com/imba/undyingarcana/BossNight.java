/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.BossSigil;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.ZombieDirector;
import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class BossNight {
    public static final String RULE = "uaBossNight";
    public static final int EVERY_DAYS = 10;
    private static final String[] BOSSES = new String[]{"frost_lich", "plague_mother", "bone_colossus", "thunder_warden", "mirror_lich"};

    private BossNight() {
    }

    public static boolean isBossDay(World w) {
        long day = w.getWorldTime() / 24000L;
        return day > 0L && day % 10L == 0L && BossNight.on(w) && !ZombieDirector.isBloodMoonDay(w);
    }

    private static boolean on(World w) {
        GameRules r = w.getGameRules();
        if (!r.hasRule(RULE)) {
            r.addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
        }
        return r.getBoolean(RULE) && Stats.on(w);
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        World w = e.world;
        if (e.phase != TickEvent.Phase.END || w.isRemote || w.provider.getDimension() != 0 || w.getTotalWorldTime() % 20L != 0L || w.getDifficulty() == EnumDifficulty.PEACEFUL) {
            return;
        }
        long time = w.getWorldTime();
        long day = time / 24000L;
        long tod = time % 24000L;
        if (!BossNight.isBossDay(w)) {
            return;
        }
        ZombieDirector.StateData st = ZombieDirector.state(w);
        if (tod >= 6000L && tod < 6100L && st.bossWarnedDay != day) {
            st.bossWarnedDay = day;
            st.markDirty();
            for (EntityPlayer p : w.playerEntities) {
                p.sendMessage((ITextComponent)new TextComponentString((Object)((Object)TextFormatting.DARK_PURPLE) + "The ground trembles... something old will rise at dusk. (Boss Night)"));
            }
        }
        if (tod >= 12600L && tod < 12700L && st.bossRisenDay != day) {
            EntityPlayer p;
            ArrayList<EntityPlayer> ps = new ArrayList<EntityPlayer>();
            for (EntityPlayer p2 : w.playerEntities) {
                if (p2.isCreative() || p2.isSpectator() || !p2.isEntityAlive()) continue;
                ps.add(p2);
            }
            if (ps.isEmpty()) {
                return;
            }
            p = (EntityPlayer)ps.get(w.rand.nextInt(ps.size()));
            BlockPos at = null;
            for (int tries = 0; tries < 10 && at == null; ++tries) {
                double a = w.rand.nextDouble() * Math.PI * 2.0;
                BlockPos cand = w.getTopSolidOrLiquidBlock(new BlockPos(((EntityPlayer)p).posX + Math.cos(a) * 40.0, 0.0, ((EntityPlayer)p).posZ + Math.sin(a) * 40.0));
                if (w.getBlockState(cand.down()).getMaterial().isLiquid() || !w.isAirBlock(cand) || !w.isAirBlock(cand.up()) || !w.isAirBlock(cand.up(2)) || !w.isAirBlock(cand.up(3))) continue;
                at = cand;
            }
            if (at == null) {
                return;
            }
            st.bossRisenDay = day;
            st.markDirty();
            String id = BOSSES[w.rand.nextInt(BOSSES.length)];
            EntityLSBoss b = BossSigil.create(w, id);
            b.markSummoned();
            b.setLocationAndAngles((double)at.getX() + 0.5, at.getY(), (double)at.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
            b.onInitialSpawn(w.getDifficultyForLocation(at), null);
            w.spawnEntity(b);
            w.addWeatherEffect(new EntityLightningBolt(w, b.posX, b.posY, b.posZ, true));
            w.playSound(null, b.posX, b.posY, b.posZ, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.5f, 0.8f);
            int dist = (int)Math.round(Math.sqrt(p.getDistanceSq((Entity)b)));
            for (EntityPlayer o : w.playerEntities) {
                o.sendMessage(new TextComponentString((Object)((Object)TextFormatting.DARK_RED) + "Boss Night: the " + b.getName() + " has risen near " + p.getName() + " (" + dist + " blocks, at " + at.getX() + ", " + at.getZ() + ")!"));
            }
        }
    }
}

