package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** A wild gate left alone too long breaks: three waves of its monsters pour out, then its boss walks into the Overworld. */
final class GateBreak {
    static final int WAVES = 3;
    static final int WAVE_TICKS = 600;
    static final int MAX_ALIVE = 20;

    private GateBreak() {
    }

    static List<EntityPlayer> near(World w, Gates.Gate g, double r) {
        List<EntityPlayer> out = new ArrayList<EntityPlayer>();
        List<EntityPlayer> all = new ArrayList<EntityPlayer>(w.playerEntities);
        for (EntityPlayer t : Gates.TESTERS) {
            if (t.world == w && !t.isDead && !all.contains(t)) {
                all.add(t);
            }
        }
        for (EntityPlayer p : all) {
            if (!p.isSpectator() && (!(p instanceof net.minecraftforge.common.util.FakePlayer) || Gates.TESTERS.contains(p))
                    && p.getDistanceSq(g.x + 0.5, g.y, g.z + 0.5) <= r * r) {
                out.add(p);
            }
        }
        return out;
    }

    static BlockPos spot(World w, Gates.Gate g) {
        for (int tries = 0; tries < 10; ++tries) {
            double a = w.rand.nextDouble() * Math.PI * 2.0;
            double d = 3.0 + w.rand.nextDouble() * 5.0;
            BlockPos p = w.getTopSolidOrLiquidBlock(new BlockPos(g.x + Math.cos(a) * d, 0, g.z + Math.sin(a) * d));
            if (Math.abs(p.getY() - g.y) <= 4 && w.isAirBlock(p) && w.isAirBlock(p.up()) && !w.getBlockState(p.down()).getMaterial().isLiquid()) {
                return p;
            }
        }
        return g.pos().offset(g.axis == 0 ? net.minecraft.util.EnumFacing.SOUTH : net.minecraft.util.EnumFacing.EAST, 2);
    }

    static void tick(WorldServer w, Gates.Gate g, long now) {
        if (!w.isBlockLoaded(g.pos())) {
            return;
        }
        List<EntityPlayer> near = near(w, g, 64.0);
        if (near.isEmpty()) {
            return;
        }
        List<EntityLiving> mobs = Gates.BREAK_MOBS.computeIfAbsent(g.id, k -> new ArrayList<EntityLiving>());
        mobs.removeIf(m -> !m.isEntityAlive());
        int party = Math.max(1, near.size());
        if (g.breakWave < WAVES) {
            if (now < g.nextWave) {
                return;
            }
            int n = Math.min(4 + g.rank * 2 + party - 1, MAX_ALIVE - mobs.size());
            double hp = Gates.rankHp(g.rank) * Gates.partyHp(party);
            for (int k = 0; k < n; ++k) {
                BlockPos at = spot(w, g);
                EntityLiving e = Gates.minion(w, g.theme, g.rank, at, w.rand);
                e.addTag(Gates.TAG + "_bm");
                Gates.spawn(w, e, null, -1, hp, 0.15 * g.rank);
                e.setAttackTarget(near.get(w.rand.nextInt(near.size())));
                mobs.add(e);
            }
            ++g.breakWave;
            g.nextWave = now + WAVE_TICKS;
            Gates.data().markDirty();
            for (EntityPlayer p : near) {
                p.sendStatusMessage(new TextComponentString("§c☠ Gate Break wave " + g.breakWave + "/" + WAVES + (g.breakWave == WAVES ? " §7- something larger stirs behind them" : "")), true);
            }
            Fx.sound(w, g.x + 0.5, g.y + 1, g.z + 0.5, "minecraft:entity.wither.ambient", 1.2f, 0.6f);
            return;
        }
        if (g.breakWave == WAVES) {
            if (now < g.nextWave) {
                return;
            }
            BlockPos at = spot(w, g);
            EntityLiving b = Gates.boss(w, g, party, at, false);
            b.addTag(Gates.TAG + "_break");
            b.getEntityData().setInteger("ua_gate_gid", g.id);
            b.enablePersistence();
            Gates.spawn(w, b, null, -1, 0.0, 0.0);
            g.bossUuid = b.getUniqueID().toString();
            g.breakWave = WAVES + 1;
            Gates.data().markDirty();
            Gates.BREAK_BOSS_MISSING.remove(g.id);
            Gates.all("§4☠ The " + b.getName() + " has stepped out of the broken rank " + GateBlocks.rank(g.rank) + "§4 gate at " + g.x + ", " + g.z + "! Slay it to seal the gate.");
            return;
        }
        Entity boss = null;
        try {
            boss = w.getEntityFromUuid(UUID.fromString(g.bossUuid));
        } catch (IllegalArgumentException ignored) {
        }
        if (boss != null && boss.isEntityAlive()) {
            Gates.BREAK_BOSS_MISSING.remove(g.id);
            return;
        }
        int missing = Gates.BREAK_BOSS_MISSING.merge(g.id, 1, Integer::sum);
        if (missing >= 30) {
            // the boss was lost (unloaded, despawned): it comes out again
            g.breakWave = WAVES;
            g.nextWave = now;
            Gates.BREAK_BOSS_MISSING.remove(g.id);
            Gates.data().markDirty();
        }
    }

    /** The broken gate's boss died: the gate closes and leaves its spoils. */
    static void onBossDeath(EntityLiving boss) {
        Gates.Gate g = Gates.data().gates.get(boss.getEntityData().getInteger("ua_gate_gid"));
        if (g == null || !g.broken) {
            return;
        }
        World w = boss.world;
        Gates.removeGate(g, null);
        Gates.fillChest(w, g.pos(), g.rank, 3 + g.rank / 2, w.rand);
        for (EntityPlayer p : near(w, g, 64.0)) {
            SkillServer.score(p, "za_lb_gate", 1 + g.rank);
        }
        Gates.all("§a✔ The broken rank " + GateBlocks.rank(g.rank) + "§a gate at " + g.x + ", " + g.z + " is sealed. Its spoils lie where it stood.");
    }
}
