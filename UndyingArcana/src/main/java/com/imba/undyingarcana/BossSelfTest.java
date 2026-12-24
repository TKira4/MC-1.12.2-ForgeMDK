package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Selftest of the 0.16 bosses: each new boss is made to use its eight moves in turn on a fake player standing in
 * front of it; every attack must land, the phase change must happen, the Seraph's aegis must rise. Then a boss
 * death, a roaming boss and the Boss Night schedule.
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public class BossSelfTest {
    static final String[] IDS = {"crimson_matriarch", "gale_sovereign", "fallen_seraph"};
    static final int MOVES = 8, SHIFT = 6, STEP = 110;
    static final List<EntityLSBoss> BOSSES = new ArrayList<>();
    static final List<ClanSelfTest.TP> TPS = new ArrayList<>();
    /** The move each boss was last made to use, and hits landed on its player per move. */
    static int[] current = new int[IDS.length];
    static int[][] hits = new int[IDS.length][MOVES];
    static boolean active;
    static BlockPos arena;

    static void start(ClanSelfTest.Run r) {
        WorldServer w = r.w;
        BlockPos p = new BlockPos(r.s.getX() + 300, 200, r.s.getZ() + 80);
        EliteSelfTest.floor(w, p, 40, 16);
        arena = p;
        hold(w);
        BOSSES.clear();
        TPS.clear();
        hits = new int[IDS.length][MOVES];
        for (int i = 0; i < IDS.length; ++i) {
            BlockPos at = p.add(-28 + i * 28, 0, 0);
            ClanSelfTest.TP tp = WeaponSelfTest.fighter(r, "BossTester" + i, at.add(3, -1, 0), ItemStack.EMPTY);
            tp.makeVulnerable(100000.0f);
            w.spawnEntity(tp);
            TPS.add(tp);
            EntityLSBoss b = BossSigil.create(w, IDS[i]);
            b.markSummoned();
            b.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0f, 0.0f);
            b.onInitialSpawn(w.getDifficultyForLocation(at), null);
            w.spawnEntity(b);
            // the test drives the moves: no walking up for melee, no target switching
            b.tasks.taskEntries.clear();
            b.targetTasks.taskEntries.clear();
            b.setAttackTarget(tp);
            BOSSES.add(b);
        }
        EntityLSBoss big = BossSigil.create(w, "astral_calamity");
        net.minecraft.entity.ai.attributes.IAttributeInstance hp = big.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.MAX_HEALTH);
        hp.setBaseValue(big.baseHealth() * 1.5);
        big.setHealth(big.getMaxHealth());
        r.check(big.getHealth() == 2100.0f, "a boss keeps health above 1024 (" + big.getHealth() + ")");
        r.check(BOSSES.get(0) instanceof EntityCrimsonMatriarch && BOSSES.get(1) instanceof EntityGaleSovereign && BOSSES.get(2) instanceof EntityFallenSeraph,
                "the three new boss sigils make their bosses");
        stage(r, w, p);
        active = true;
        r.say("§7[selftest] three new bosses run their moves for " + MOVES * STEP / 20 + " s...");
    }

    /** Entrance, footwork between moves and death, driven tick by tick at one end of the platform. */
    private static void stage(ClanSelfTest.Run r, WorldServer w, BlockPos p) {
        List<String> no = new ArrayList<>();
        for (BossBestiary.Entry e : BossBestiary.ALL) {
            for (int s = EntityLSBoss.ANIM_ARRIVE; s <= EntityLSBoss.ANIM_DEATH; ++s) {
                if (MobAnim.get("boss." + e.id + ".s" + s) == null && !("zombie_warlord".equals(e.id) && s == EntityLSBoss.ANIM_ARRIVE)) {
                    no.add(e.id + ".s" + s);
                }
            }
        }
        r.check(no.isEmpty(), "every boss has its own entrance and its own death " + no);
        // a small island of its own, so a step too far would show
        BlockPos at = p.add(0, 12, 0);
        for (int dx = -7; dx <= 7; ++dx) {
            for (int dz = -7; dz <= 7; ++dz) {
                w.setBlockState(at.add(dx, -1, dz), net.minecraft.init.Blocks.STONE.getDefaultState(), 2);
            }
        }
        listening = true;
        ClanSelfTest.TP tp = WeaponSelfTest.fighter(r, "FootworkTester", at.add(0, -1, 0), ItemStack.EMPTY);
        tp.makeVulnerable(100000.0f);
        w.spawnEntity(tp);
        for (String id : new String[]{"bone_colossus", "undying_king", "void_stalker", "frost_lich"}) {
            HEARD.clear();
            EntityLSBoss b = BossSigil.create(w, id);
            b.markSummoned();
            b.setLocationAndAngles(at.getX() + 4.5, at.getY(), at.getZ() + 0.5, 0.0f, 0.0f);
            b.arrive();
            w.spawnEntity(b);
            b.targetTasks.taskEntries.clear();
            b.setAttackTarget(tp);
            double x0 = b.posX, z0 = b.posZ;
            boolean hurt = b.attackEntityFrom(DamageSource.causePlayerDamage(tp), 20.0f);
            for (int i = 0; i < EntityLSBoss.ARRIVE; ++i) {
                b.onUpdate();
            }
            r.check(!hurt && !b.isArriving() && b.getHealth() == b.getMaxHealth() && Math.hypot(b.posX - x0, b.posZ - z0) < 0.6,
                    id + " stands its ground unhurt while it comes in");
            int still = 0, longest = 0, away = 0;
            for (int i = 0; i < 240; ++i) {
                b.gap = i % 60 < 30 ? 100 : 10;
                double x = b.posX, z = b.posZ;
                b.onUpdate();
                longest = Math.max(longest, still = Math.hypot(b.posX - x, b.posZ - z) < 0.01 ? still + 1 : 0);
                float yaw = (float) Math.toDegrees(Math.atan2(-(tp.posX - b.posX), tp.posZ - b.posZ));
                if (i > 20 && Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(yaw - b.rotationYaw)) > 30.0f) {
                    ++away;
                }
            }
            r.check(longest <= 20 && away <= 12 && b.posY > at.getY() - 0.5,
                    id + " keeps moving between moves, faces the player and stays on the ground it has (still " + longest + ", away " + away + ", y " + (b.posY - at.getY()) + ")");
            b.hurtResistantTime = 0;
            b.setHealth(0.5f);
            b.attackEntityFrom(DamageSource.causePlayerDamage(tp), 50.0f);
            boolean died = !b.isEntityAlive() && b.animState() == EntityLSBoss.ANIM_DEATH;
            for (int i = 0; i < EntityLSBoss.DYING - 1; ++i) {
                b.onUpdate();
            }
            boolean there = !b.isDead;
            b.onUpdate();
            r.check(died && there && b.isDead, id + " dies in its own time and is gone at the end");
            boolean own = HEARD.contains(ModSounds.voice(id, "roar")) && HEARD.contains(ModSounds.voice(id, "die"));
            r.check(own && !HEARD.contains("entity.hostile.hurt") && !HEARD.contains("entity.hostile.death"),
                    id + " roars as it comes and speaks its last with its own voice");
            // blow after blow: one throat, so the growls do not pile up
            EntityLSBoss v = BossSigil.create(w, id);
            v.setLocationAndAngles(at.getX() + 4.5, at.getY(), at.getZ() + 0.5, 0.0f, 0.0f);
            HEARD.clear();
            for (int i = 0; i < 40; ++i) {
                v.playHurtSound(DamageSource.GENERIC);
            }
            int growls = HEARD.size();
            v.voice("warn");
            r.check(growls == 1 && HEARD.size() == 2 && HEARD.get(1).equals(ModSounds.voice(id, "warn")),
                    id + " growls once under a rain of blows, and its warning still cuts in (" + HEARD + ")");
        }
        listening = false;
        tp.setDead();
        w.removeEntity(tp);
        for (Entity e : w.getEntitiesWithinAABB(Entity.class, new net.minecraft.util.math.AxisAlignedBB(at).grow(20.0, 6.0, 20.0))) {
            if (!(e instanceof net.minecraft.entity.player.EntityPlayer)) {
                e.setDead();
            }
        }
        for (int dx = -7; dx <= 7; ++dx) {
            for (int dz = -7; dz <= 7; ++dz) {
                w.setBlockToAir(at.add(dx, -1, dz));
            }
        }
    }

    /** Every 900 ticks the autosave drops chunks without a real player, and the bosses in them stop: keep theirs. */
    private static void hold(net.minecraft.world.World w) {
        for (int cx = arena.getX() - 76 >> 4; cx <= arena.getX() + 76 >> 4; ++cx) {
            for (int cz = arena.getZ() - 48 >> 4; cz <= arena.getZ() + 48 >> 4; ++cz) {
                w.getChunkProvider().provideChunk(cx, cz);
            }
        }
    }

    /** Checks move k-1 and makes every boss use move k. */
    static void step(ClanSelfTest.Run r, int k) {
        if (k > 0) {
            check(r, k - 1);
        }
        if (k >= MOVES) {
            return;
        }
        for (int i = 0; i < BOSSES.size(); ++i) {
            EntityLSBoss b = BOSSES.get(i);
            ClanSelfTest.TP tp = TPS.get(i);
            tp.setHealth(tp.getMaxHealth());
            tp.hurtResistantTime = 0;
            // a fake player never ticks: knockback from the last move would stay in its motion and throw off aimed attacks
            tp.motionX = tp.motionY = tp.motionZ = 0.0;
            b.setAttackTarget(tp);
            current[i] = k;
            if (k == SHIFT) {
                // below half health the boss changes phase on its own
                b.move = -1;
                b.gap = 1000;
                b.setHealth(b.getMaxHealth() * 0.45f);
            } else {
                b.start(k, tp);
            }
        }
    }

    static void check(ClanSelfTest.Run r, int k) {
        for (int i = 0; i < BOSSES.size(); ++i) {
            EntityLSBoss b = BOSSES.get(i);
            String what = IDS[i] + " move " + k;
            if (k == SHIFT) {
                r.check(b.phase == 2, IDS[i] + " changes phase at half health (phase " + b.phase + ")");
            } else if (b instanceof EntityFallenSeraph && k == EntityFallenSeraph.AEGIS) {
                r.check(((EntityFallenSeraph) b).aegisUp(), "fallen_seraph raises its aegis");
            } else {
                r.check(hits[i][k] > 0 && b.isEntityAlive(), what + " lands on the player (" + hits[i][k] + " hits)");
            }
        }
    }

    static void end(ClanSelfTest.Run r) {
        active = false;
        WorldServer w = r.w;
        EntityLSBoss b = BOSSES.get(0);
        double x = b.posX, y = b.posY, z = b.posZ;
        b.attackEntityFrom(DamageSource.OUT_OF_WORLD, 1.0E7f);
        if (b.isEntityAlive()) {
            b.setHealth(0.0f);
            b.onDeath(DamageSource.OUT_OF_WORLD);
        }
        List<EntityItem> drops = w.getEntitiesWithinAABB(EntityItem.class, new net.minecraft.util.math.AxisAlignedBB(x - 6, y - 4, z - 6, x + 6, y + 6, z + 6),
                it -> it.getItem().getItem() == ModItems.MYTHIC_CORE);
        r.check(!drops.isEmpty(), "a slain new boss drops a Mythic Core");
        for (EntityLSBoss o : BOSSES) {
            o.setDead();
        }
        for (EntityItem it : w.getEntitiesWithinAABB(EntityItem.class, new net.minecraft.util.math.AxisAlignedBB(x - 60, y - 6, z - 20, x + 60, y + 10, z + 20))) {
            it.setDead();
        }
        // a roaming boss: 48-64 blocks from a player, gone at dawn if nobody fought it
        // a glass ring in the sky, so the 48-64 block ring around one player is dry land whatever the seed
        BlockPos rc = new BlockPos(r.s.getX() + 300, 200, r.s.getZ() + 320);
        for (int cx = (rc.getX() - 70 >> 4); cx <= (rc.getX() + 70 >> 4); ++cx) {
            for (int cz = (rc.getZ() - 70 >> 4); cz <= (rc.getZ() + 70 >> 4); ++cz) {
                w.getChunkProvider().provideChunk(cx, cz);
            }
        }
        // glass lets the sky light through: stone this high would relight every column below it and stall the server
        for (int dx = -66; dx <= 66; ++dx) {
            for (int dz = -66; dz <= 66; ++dz) {
                int d2 = dx * dx + dz * dz;
                if (d2 <= 66 * 66 && (d2 >= 46 * 46 || d2 <= 4)) {
                    w.setBlockState(rc.add(dx, -1, dz), net.minecraft.init.Blocks.GLASS.getDefaultState(), 2);
                }
            }
        }
        ClanSelfTest.TP rt = WeaponSelfTest.fighter(r, "RoamTester", rc.down(), ItemStack.EMPTY);
        w.spawnEntity(rt);
        TPS.add(rt);
        EntityLSBoss roam = BossNight.spawnRoaming(w, "gale_sovereign");
        double near = Double.MAX_VALUE;
        if (roam != null) {
            for (net.minecraft.entity.player.EntityPlayer p : w.playerEntities) {
                near = Math.min(near, Math.sqrt((p.posX - roam.posX) * (p.posX - roam.posX) + (p.posZ - roam.posZ) * (p.posZ - roam.posZ)));
            }
        }
        r.check(roam != null && roam.getTags().contains(BossNight.ROAM_TAG) && near <= 64.5, "a roaming boss stalks the night (" + (roam == null ? "none" : String.format("%.0f blocks from the nearest player", near)) + ")");
        // the boss panel: a living boss, one left in an unloaded chunk, and one that is gone from a loaded chunk
        BossTracker.scan(w);
        BossTracker.Mark mk = roam == null ? null : BossTracker.MARKS.get(roam.getUniqueID());
        r.check(mk != null && mk.live && mk.hp == 100 && mk.x == (int) Math.floor(roam.posX) && mk.z == (int) Math.floor(roam.posZ)
                && BossTracker.near(w, rt.posX, rt.posZ).contains(mk) && !BossTracker.near(w, roam.posX + 5000.0, roam.posZ).contains(mk),
                "the boss panel shows a roaming boss where it stands, but not to players far away");
        java.util.UUID far = java.util.UUID.randomUUID(), gone = java.util.UUID.randomUUID();
        for (java.util.UUID id : new java.util.UUID[]{far, gone}) {
            BossTracker.Mark m = new BossTracker.Mark();
            m.name = "Old boss";
            m.x = id == far ? 20000 : rc.getX();
            m.z = id == far ? 20000 : rc.getZ();
            m.live = true;
            BossTracker.MARKS.put(id, m);
        }
        BossTracker.scan(w);
        BossTracker.Mark fm = BossTracker.MARKS.get(far);
        r.check(fm != null && !fm.live && !BossTracker.MARKS.containsKey(gone), "a boss in an unloaded chunk keeps its last known place, a slain one leaves the panel");
        BossTracker.MARKS.remove(far);
        if (roam != null) {
            roam.setAttackTarget(null);
            int left = BossNight.dawn(w);
            r.check(left >= 1 && !roam.isEntityAlive(), "an untouched roaming boss leaves at dawn");
            BossTracker.scan(w);
            r.check(!BossTracker.MARKS.containsKey(roam.getUniqueID()), "a boss that left is off the panel");
        }
        // Boss Night every 7 days (not on a Blood Moon)
        long t0 = w.getWorldTime();
        boolean ok = true;
        for (long day = 1; day <= 28; ++day) {
            w.setWorldTime(day * 24000L + 1000L);
            boolean want = day % Balance.get().bossNightEvery == 0 && !ZombieDirector.isBloodMoonDay(w);
            ok &= BossNight.isBossDay(w) == (want && BossNight.on(w));
        }
        w.setWorldTime(t0);
        r.check(ok && Balance.get().bossNightEvery == 7, "Boss Night comes every " + Balance.get().bossNightEvery + " days");
        for (ClanSelfTest.TP tp : TPS) {
            tp.setDead();
            w.removeEntity(tp);
        }
    }

    private static final List<String> HEARD = new ArrayList<>();
    private static boolean listening;

    @SubscribeEvent
    public static void onSound(net.minecraftforge.event.entity.PlaySoundAtEntityEvent e) {
        if (listening && e.getSound() != null && e.getSound().getRegistryName() != null) {
            String n = e.getSound().getRegistryName().getResourcePath();
            if (n.startsWith("boss_") || n.startsWith("entity.hostile")) {
                HEARD.add(n);
            }
        }
    }

    /** Counts hits landed by a test boss on its player, by the move it was last made to use. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!active || !(e.getEntityLiving() instanceof ClanSelfTest.TP)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        int i = TPS.indexOf(e.getEntityLiving());
        if (i >= 0 && src == BOSSES.get(i)) {
            ++hits[i][current[i]];
        }
    }

    /** Keeps the bosses from picking moves of their own between the forced ones. */
    @SubscribeEvent
    public static void onTick(TickEvent.WorldTickEvent e) {
        if (!active || e.phase != TickEvent.Phase.START || e.world.isRemote) {
            return;
        }
        if (e.world.provider.getDimension() == 0) {
            hold(e.world);
        }
        for (int i = 0; i < BOSSES.size(); ++i) {
            EntityLSBoss b = BOSSES.get(i);
            if (b.move == -1) {
                b.gap = Math.max(b.gap, 1000);
            }
            if (b.getAttackTarget() == null && i < TPS.size()) {
                b.setAttackTarget(TPS.get(i));
            }
        }
    }
}
