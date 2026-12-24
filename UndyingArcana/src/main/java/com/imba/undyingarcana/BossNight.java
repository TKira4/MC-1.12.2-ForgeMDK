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
    /** Default Boss Night interval; balance.json bossNightEvery overrides it. */
    public static final int EVERY_DAYS = 7;
    static final String[] BOSSES = new String[]{"frost_lich", "plague_mother", "bone_colossus", "thunder_warden", "mirror_lich",
            "crimson_matriarch", "gale_sovereign", "fallen_seraph"};
    /** Roaming bosses: any boss but the Undying King (it belongs to its sigil and the deepest gates). */
    static final String[] ROAMING = new String[]{"frost_lich", "plague_mother", "bone_colossus", "thunder_warden", "mirror_lich", "infernal_brute", "void_stalker",
            "crimson_matriarch", "gale_sovereign", "fallen_seraph"};
    public static final String ROAM_TAG = "ua_roaming";

    private BossNight() {
    }

    public static boolean isBossDay(World w) {
        long day = w.getWorldTime() / 24000L;
        return day > 0L && day % (long) Math.max(1, Balance.get().bossNightEvery) == 0L && BossNight.on(w) && !ZombieDirector.isBloodMoonDay(w);
    }

    static boolean on(World w) {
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
            BossNight.roaming(w, day, tod);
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
            EntityPlayer p = BossNight.pickPlayer(w);
            if (p == null) {
                return;
            }
            BlockPos at = BossNight.groundNear(w, p, 40.0, 40.0);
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
            b.arrive();
            w.spawnEntity(b);
            // 40 blocks off: a bolt shows where
            w.addWeatherEffect(new EntityLightningBolt(w, b.posX, b.posY, b.posZ, true));
            Fx.sound(p, ModSounds.id("boss_awaken"), 0.8f, 0.8f);
            int dist = (int)Math.round(Math.sqrt(p.getDistanceSq((Entity)b)));
            for (EntityPlayer o : w.playerEntities) {
                o.sendMessage(new TextComponentString((Object)((Object)TextFormatting.DARK_RED) + "Boss Night: the " + b.getName() + " has risen near " + p.getName() + " (" + dist + " blocks, at " + at.getX() + ", " + at.getZ() + ")!"));
            }
        }
    }

    static EntityPlayer pickPlayer(World w) {
        ArrayList<EntityPlayer> ps = new ArrayList<EntityPlayer>();
        for (EntityPlayer p2 : w.playerEntities) {
            if (p2.isCreative() || p2.isSpectator() || !p2.isEntityAlive()) continue;
            ps.add(p2);
        }
        return ps.isEmpty() ? null : ps.get(w.rand.nextInt(ps.size()));
    }

    /** Dry, open ground min..max blocks from the player, or null. */
    static BlockPos groundNear(World w, EntityPlayer p, double min, double max) {
        for (int tries = 0; tries < 16; ++tries) {
            double a = w.rand.nextDouble() * Math.PI * 2.0;
            double r = min + w.rand.nextDouble() * (max - min);
            BlockPos probe = new BlockPos(p.posX + Math.cos(a) * r, 0.0, p.posZ + Math.sin(a) * r);
            if (!w.isBlockLoaded(probe)) continue;
            BlockPos cand = w.getTopSolidOrLiquidBlock(probe);
            if (w.getBlockState(cand.down()).getMaterial().isLiquid() || !w.isAirBlock(cand) || !w.isAirBlock(cand.up()) || !w.isAirBlock(cand.up(2)) || !w.isAirBlock(cand.up(3))) continue;
            return cand;
        }
        return null;
    }

    /** A quiet night now and then brings a roaming boss; at dawn an untouched one leaves. */
    static void roaming(World w, long day, long tod) {
        if (!BossNight.on(w) || ZombieDirector.isBloodMoonDay(w)) {
            return;
        }
        if (tod < 1000L) {
            BossNight.dawn(w);
            return;
        }
        ZombieDirector.StateData st = ZombieDirector.state(w);
        if (tod < 15000L || tod >= 15100L || st.roamDay == day) {
            return;
        }
        st.roamDay = day;
        st.markDirty();
        if (w.rand.nextFloat() >= Balance.get().roamingBossChance) {
            return;
        }
        BossNight.spawnRoaming(w, ROAMING[w.rand.nextInt(ROAMING.length)]);
    }

    /** At dawn a roaming boss nobody fought leaves. Returns how many left. */
    static int dawn(World w) {
        int n = 0;
        for (EntityLSBoss b : w.getEntities(EntityLSBoss.class, x -> x.getTags().contains(ROAM_TAG) && x.isEntityAlive() && x.getAttackTarget() == null && x.getHealth() >= x.getMaxHealth())) {
            b.setDead();
            ++n;
            for (EntityPlayer o : w.playerEntities) {
                if (o.getDistanceSq(b) < 160.0 * 160.0) {
                    o.sendMessage(new TextComponentString(TextFormatting.GRAY + "The " + b.getName() + " fades with the dawn."));
                }
            }
        }
        return n;
    }

    /** Spawns a roaming boss 48-64 blocks from a random player. Returns it, or null. */
    public static EntityLSBoss spawnRoaming(World w, String id) {
        // players in random order: one out at sea or in the air should not waste the night's roll
        ArrayList<EntityPlayer> ps = new ArrayList<EntityPlayer>();
        for (EntityPlayer o : w.playerEntities) {
            if (!o.isCreative() && !o.isSpectator() && o.isEntityAlive()) {
                ps.add(o);
            }
        }
        java.util.Collections.shuffle(ps, w.rand);
        EntityPlayer p = null;
        BlockPos at = null;
        for (int i = 0; i < ps.size() && at == null; ++i) {
            p = ps.get(i);
            at = BossNight.groundNear(w, p, 48.0, 64.0);
        }
        if (at == null) {
            return null;
        }
        EntityLSBoss b = BossSigil.create(w, id);
        b.markSummoned();
        b.addTag(ROAM_TAG);
        b.setLocationAndAngles((double)at.getX() + 0.5, at.getY(), (double)at.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
        b.onInitialSpawn(w.getDifficultyForLocation(at), null);
        w.spawnEntity(b);
        w.playSound(null, b.posX, b.posY, b.posZ, SoundEvents.ENTITY_WITHER_AMBIENT, SoundCategory.HOSTILE, 2.0f, 0.6f);
        double dx = b.posX - p.posX, dz = b.posZ - p.posZ;
        String dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "east" : "west") : (dz > 0 ? "south" : "north");
        int dist = (int)Math.round(Math.sqrt(dx * dx + dz * dz));
        for (EntityPlayer o : w.playerEntities) {
            if (o.getDistanceSq(b) < 256.0 * 256.0) {
                o.sendMessage(new TextComponentString(TextFormatting.RED + "A roaming boss stalks the night: the " + b.getName() + ", " + dist + " blocks " + dir + " of " + p.getName() + ". It leaves at dawn."));
            }
        }
        return b;
    }
}

