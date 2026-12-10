package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.IMob;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Selftest load scene: four fake players fight the night's zombies, faction mobs and bandits while the server
 * tick time is measured and the server thread is sampled, to show where the time goes.
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public class PerfSelfTest {
    static final Logger LOG = LogManager.getLogger("UA-perf");
    static final int WARMUP = 200, MEASURE = 600;
    /** Two windows: a normal night, then a Blood Moon. */
    static final int TOTAL = 2 * (WARMUP + MEASURE);
    static final String[] WINDOW = {"night", "Blood Moon"};
    /** Spells the first three players cast: Meteor (fire), Chain (lightning), Barrage (ice). */
    static final int[][] SPELLS = {{14, SpellSelfTest.FIRE}, {9, SpellSelfTest.LIGHTNING}, {4, SpellSelfTest.ICE}};
    static final List<ClanSelfTest.TP> PLAYERS = new ArrayList<ClanSelfTest.TP>();
    static final List<List<Long>> TICKS = new ArrayList<List<Long>>();
    static final List<Sampler> SAMPLERS = new ArrayList<Sampler>();
    static final List<String> COUNTS = new ArrayList<String>();
    static WorldServer world;
    static boolean active;
    static int window = -1;
    static long tickStart;
    static int tick;

    static void start(ClanSelfTest.Run r) {
        WorldServer w = r.w;
        world = w;
        PLAYERS.clear();
        TICKS.clear();
        SAMPLERS.clear();
        COUNTS.clear();
        window = -1;
        // night, so the director sends zombies at the players
        w.setWorldTime(w.getWorldTime() / 24000L * 24000L + 14000L);
        int[][] at = {{90, 90}, {-90, 90}, {90, -90}, {-90, -90}};
        for (int i = 0; i < at.length; ++i) {
            int x = r.s.getX() + at[i][0];
            int z = r.s.getZ() + at[i][1];
            for (int cx = (x >> 4) - 4; cx <= (x >> 4) + 4; ++cx) {
                for (int cz = (z >> 4) - 4; cz <= (z >> 4) + 4; ++cz) {
                    w.getChunkProvider().provideChunk(cx, cz);
                }
            }
            BlockPos p = w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
            ClanSelfTest.TP tp = SpellSelfTest.mage(r, "PerfPlayer" + i, p.down(), false, new ItemStack(Items.DIAMOND_SWORD));
            tp.makeVulnerable(1000.0f);
            if (i < SPELLS.length) {
                WeaponDps.stats(tp, 30, WeaponDps.MAG, WeaponDps.WPN);
                SpellSelfTest.learn(tp, SPELLS[i][1]);
                Magic.saveGraph(tp, 0, SpellSelfTest.spell(SPELLS[i][0], SPELLS[i][1], 40).toNBT());
            }
            w.spawnEntity(tp);
            PLAYERS.add(tp);
            // a faction squad and a bandit gang near each player
            for (int k = 0; k < 6; ++k) {
                BlockPos q = w.getTopSolidOrLiquidBlock(p.add(w.rand.nextInt(25) - 12, 0, w.rand.nextInt(25) - 12));
                EntityFaction f = EntityFaction.create(w, (i * 2 + k) % EntityFaction.BURROWER, false, q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
                f.addTag("ua_perf");
                w.spawnEntity(f);
            }
            for (int k = 0; k < 3; ++k) {
                BlockPos q = w.getTopSolidOrLiquidBlock(p.add(w.rand.nextInt(25) - 12, 0, w.rand.nextInt(25) - 12));
                EntityBandit b = new EntityBandit(w);
                b.setLocationAndAngles(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, 0.0f, 0.0f);
                b.setup(k == 2 ? EntityBandit.BRUTE : k);
                b.addTag("ua_perf");
                w.spawnEntity(b);
            }
        }
        tick = 0;
        active = true;
        LOG.info("PERF scene up: 4 players, warming up " + WARMUP + " ticks");
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (!active) {
            return;
        }
        if (e.phase == TickEvent.Phase.START) {
            tickStart = System.nanoTime();
            return;
        }
        long spent = System.nanoTime() - tickStart;
        ++tick;
        if (window >= 0 && tick <= (window + 1) * (WARMUP + MEASURE)) {
            TICKS.get(window).add(spent);
        }
        int phase = tick % (WARMUP + MEASURE);
        if (phase == 0 && window >= 0) {
            // end of a window
            Sampler sm = SAMPLERS.get(window);
            sm.running = false;
            COUNTS.add(counts());
            if (window == 0) {
                // second window: a Blood Moon tonight
                ZombieDirector.state(world).forcedBloodMoonDay = world.getWorldTime() / 24000L;
            }
        }
        if (phase == WARMUP && tick < TOTAL) {
            ++window;
            TICKS.add(new ArrayList<Long>());
            Sampler sm = new Sampler(Thread.currentThread());
            SAMPLERS.add(sm);
            sm.start();
        }
    }

    /** The fake players never tick by themselves: run their player tick, heal them and let them swing. */
    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (!active || e.world != world || e.phase != TickEvent.Phase.END) {
            return;
        }
        for (ClanSelfTest.TP tp : PLAYERS) {
            FMLCommonHandler.instance().onPlayerPreTick(tp);
            FMLCommonHandler.instance().onPlayerPostTick(tp);
            tp.setHealth(tp.getMaxHealth());
            tp.hurtResistantTime = 0;
            Power.setMana(tp, Power.maxMana(tp));
            // what a real player would pick up
            for (Entity en : world.getEntitiesWithinAABB(Entity.class, tp.getEntityBoundingBox().grow(8.0),
                    x -> x instanceof net.minecraft.entity.item.EntityXPOrb || x instanceof net.minecraft.entity.item.EntityItem)) {
                en.setDead();
            }
            if ((tick + PLAYERS.indexOf(tp) * 3) % 10 == 0) {
                EntityLiving best = null;
                double bd = 16.0;
                for (EntityLiving m : world.getEntitiesWithinAABB(EntityLiving.class, tp.getEntityBoundingBox().grow(4.0))) {
                    double d = m.getDistanceSq(tp);
                    if (m instanceof IMob && m.isEntityAlive() && d < bd) {
                        bd = d;
                        best = m;
                    }
                }
                if (best != null) {
                    tp.readySwing();
                    tp.attackTargetEntityWithCurrentItem(best);
                }
            }
            int i = PLAYERS.indexOf(tp);
            if (i < SPELLS.length && (tick + i * 4) % 10 == 0) {
                EntityLiving aim = null;
                double ad = 24.0 * 24.0;
                for (EntityLiving m : world.getEntitiesWithinAABB(EntityLiving.class, tp.getEntityBoundingBox().grow(24.0))) {
                    double d = m.getDistanceSq(tp);
                    if (m instanceof IMob && m.isEntityAlive() && d < ad) {
                        ad = d;
                        aim = m;
                    }
                }
                if (aim != null) {
                    double dx = aim.posX - tp.posX;
                    double dy = aim.posY + aim.getEyeHeight() * 0.5 - (tp.posY + tp.getEyeHeight());
                    double dz = aim.posZ - tp.posZ;
                    tp.rotationYaw = tp.rotationYawHead = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
                    tp.rotationPitch = (float) (-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI);
                    Magic.cast(tp, 0);
                }
            }
        }
    }

    static String counts() {
        int mobs = 0;
        int zombies = 0;
        for (Entity en : world.loadedEntityList) {
            if (en instanceof IMob) {
                ++mobs;
            }
            if (en instanceof EntityUAZombie) {
                ++zombies;
            }
        }
        return mobs + " hostile mobs, " + zombies + " UA zombies, " + world.loadedEntityList.size() + " entities";
    }

    static void end(ClanSelfTest.Run r) {
        active = false;
        for (Sampler sm : SAMPLERS) {
            sm.running = false;
            try {
                sm.join(2000L);
            } catch (InterruptedException ignored) {
            }
        }
        for (int i = 0; i < TICKS.size(); ++i) {
            List<Long> sorted = new ArrayList<Long>(TICKS.get(i));
            Collections.sort(sorted);
            double avg = 0.0;
            int over = 0;
            for (long t : sorted) {
                avg += t;
                over += t > 50000000L ? 1 : 0;
            }
            avg = sorted.isEmpty() ? 0.0 : avg / sorted.size() / 1.0e6;
            double p95 = sorted.isEmpty() ? 0.0 : sorted.get(sorted.size() * 95 / 100) / 1.0e6;
            double max = sorted.isEmpty() ? 0.0 : sorted.get(sorted.size() - 1) / 1.0e6;
            String line = String.format("%s, 4 players fighting (3 casting), %s: tick avg %.1f ms, p95 %.1f ms, max %.1f ms, %d of %d ticks over 50 ms",
                    WINDOW[i], i < COUNTS.size() ? COUNTS.get(i) : counts(), avg, p95, max, over, sorted.size());
            LOG.info("PERF " + line);
            SAMPLERS.get(i).report(WINDOW[i]);
            r.check(!sorted.isEmpty() && avg < 50.0, line);
        }
        ZombieDirector.state(r.w).forcedBloodMoonDay = -1L;
        // clean up: players out, every hostile mob near them gone, day again
        for (ClanSelfTest.TP tp : PLAYERS) {
            for (Entity en : r.w.getEntitiesWithinAABB(EntityLiving.class, new AxisAlignedBB(tp.getPosition()).grow(96.0, 64.0, 96.0))) {
                if (en instanceof IMob || en.getTags().contains("ua_perf")) {
                    en.setDead();
                }
            }
            r.w.removeEntity(tp);
        }
        PLAYERS.clear();
        r.w.setWorldTime(r.w.getWorldTime() / 24000L * 24000L + 24000L + 1000L);
    }

    /** Samples the server thread's stack; counts where busy time goes. */
    static final class Sampler extends Thread {
        final Thread target;
        volatile boolean running = true;
        final Map<String, Integer> incl = new HashMap<String, Integer>();
        final Map<String, Integer> mod = new HashMap<String, Integer>();
        final Map<String, Integer> leaf = new HashMap<String, Integer>();
        int busy, idle;

        Sampler(Thread target) {
            super("UA-perf-sampler");
            this.target = target;
            this.setDaemon(true);
        }

        @Override
        public void run() {
            Set<String> seen = new HashSet<String>();
            while (this.running) {
                StackTraceElement[] st = this.target.getStackTrace();
                if (st.length > 0) {
                    String top = st[0].getClassName() + "." + st[0].getMethodName();
                    if (top.equals("java.lang.Thread.sleep") || top.startsWith("sun.misc.Unsafe.park")) {
                        ++this.idle;
                    } else {
                        ++this.busy;
                        seen.clear();
                        String firstMod = null;
                        for (StackTraceElement f : st) {
                            String m = f.getClassName() + "." + f.getMethodName();
                            if (seen.add(m)) {
                                bump(this.incl, m);
                            }
                            if (firstMod == null && f.getClassName().startsWith("com.imba.undyingarcana") && !f.getClassName().contains("PerfSelfTest")) {
                                firstMod = m + ":" + f.getLineNumber();
                            }
                        }
                        if (firstMod != null) {
                            bump(this.mod, firstMod);
                        }
                        bump(this.leaf, top);
                    }
                }
                try {
                    Thread.sleep(2L);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }

        static void bump(Map<String, Integer> m, String k) {
            Integer v = m.get(k);
            m.put(k, v == null ? 1 : v + 1);
        }

        void dump(String title, Map<String, Integer> m, int n, String filter) {
            List<Map.Entry<String, Integer>> l = new ArrayList<Map.Entry<String, Integer>>(m.entrySet());
            l.sort((a, b) -> b.getValue() - a.getValue());
            LOG.info("PERF --- " + title);
            int shown = 0;
            for (Map.Entry<String, Integer> en : l) {
                if (filter != null && !en.getKey().startsWith(filter)) {
                    continue;
                }
                LOG.info(String.format("PERF %5.1f%%  %s", en.getValue() * 100.0 / Math.max(1, this.busy), en.getKey()));
                if (++shown >= n) {
                    break;
                }
            }
        }

        void report(String title) {
            LOG.info("PERF ===== " + title + " samples: " + this.busy + " busy, " + this.idle + " idle (server thread)");
            dump("inclusive, mod methods", this.incl, 60, "com.imba.undyingarcana");
            dump("inclusive, all methods", this.incl, 60, null);
            dump("innermost mod frame (who called the slow vanilla code)", this.mod, 40, null);
            dump("leaf frames", this.leaf, 25, null);
        }
    }
}
