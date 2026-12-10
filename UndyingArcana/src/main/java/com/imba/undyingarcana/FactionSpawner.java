package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Brings faction groups to players: Cult and Legion patrols at night, mutant packs in the wilds,
 * Rogue Mages anywhere, Wraiths in the dark, Burrowers deep underground.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class FactionSpawner {
    public static final int G_CULT = 0, G_LEGION = 1, G_MUTANT = 2, G_MAGE = 3, G_WRAITH = 4, G_DEEP = 5;
    public static final String[] GROUP = {"cult", "legion", "mutant", "mage", "wraith", "deep"};

    private FactionSpawner() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || !(p instanceof EntityPlayerMP) || p.ticksExisted % 400 != 200
                || p.world.provider.getDimension() != 0 || !Balance.get().factions || p.isCreative() || p.isSpectator() || !Stats.on(p.world)) {
            return;
        }
        WorldServer w = (WorldServer) p.world;
        int group = pick(w, p, w.rand);
        if (group >= 0) {
            spawn(w, p, group);
        }
    }

    static boolean deep(World w, EntityPlayer p) {
        BlockPos b = new BlockPos(p);
        return p.posY < 45.0 && !w.canSeeSky(b.up());
    }

    /** Rolls which group (if any) comes for this player now, or -1. */
    static int pick(World w, EntityPlayer p, Random r) {
        Balance.Config c = Balance.get();
        if (deep(w, p)) {
            return r.nextFloat() < c.factionDeep ? (r.nextInt(5) < 3 ? G_DEEP : G_WRAITH) : -1;
        }
        boolean night = ZombieDirector.isNight(w);
        if (r.nextFloat() >= (night ? c.factionNight : c.factionDay)) {
            return -1;
        }
        Biome b = w.getBiome(new BlockPos(p));
        boolean wild = BiomeDictionary.hasType(b, BiomeDictionary.Type.FOREST) || BiomeDictionary.hasType(b, BiomeDictionary.Type.JUNGLE)
                || BiomeDictionary.hasType(b, BiomeDictionary.Type.SWAMP) || BiomeDictionary.hasType(b, BiomeDictionary.Type.CONIFEROUS);
        boolean open = BiomeDictionary.hasType(b, BiomeDictionary.Type.PLAINS) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SANDY)
                || BiomeDictionary.hasType(b, BiomeDictionary.Type.SAVANNA) || BiomeDictionary.hasType(b, BiomeDictionary.Type.MESA);
        int roll = r.nextInt(10);
        if (!night) {
            return wild && roll < 6 ? G_MUTANT : (roll < 3 ? G_MAGE : -1);
        }
        if (roll < 2) {
            return G_MAGE;
        }
        if (roll < 3) {
            return G_WRAITH;
        }
        if (wild) {
            return roll < 7 ? G_MUTANT : G_CULT;
        }
        if (open) {
            return roll < 7 ? G_LEGION : G_CULT;
        }
        return roll < 6 ? G_CULT : G_LEGION;
    }

    static int[] members(int group, Random r) {
        switch (group) {
            case G_CULT:
                return r.nextInt(10) < 4 ? new int[]{EntityFaction.CULTIST, EntityFaction.CULTIST, EntityFaction.PRIEST} : new int[]{EntityFaction.CULTIST, EntityFaction.CULTIST};
            case G_LEGION:
                return r.nextInt(10) < 3 ? new int[]{EntityFaction.LEGIONARY, EntityFaction.LEGIONARY, EntityFaction.BONE_ARCHER, EntityFaction.BEARER}
                        : new int[]{EntityFaction.LEGIONARY, EntityFaction.LEGIONARY, EntityFaction.BONE_ARCHER};
            case G_MUTANT:
                return r.nextBoolean() ? new int[]{EntityFaction.BOAR, EntityFaction.BOAR} : new int[]{EntityFaction.SPIDER, EntityFaction.SPIDER};
            case G_MAGE:
                return r.nextInt(3) == 0 ? new int[]{EntityFaction.MAGE, EntityFaction.MAGE} : new int[]{EntityFaction.MAGE};
            case G_DEEP:
                return r.nextBoolean() ? new int[]{EntityFaction.BURROWER, EntityFaction.BURROWER} : new int[]{EntityFaction.BURROWER};
            default:
                return new int[]{-1, -1};
        }
    }

    /** Spawns one group 20-36 blocks from the player. Returns what it spawned. */
    public static List<EntityLiving> spawn(WorldServer w, EntityPlayer p, int group) {
        List<EntityLiving> out = new ArrayList<>();
        int near = w.getEntitiesWithinAABB(EntityFaction.class, p.getEntityBoundingBox().grow(64.0, 32.0, 64.0), f -> !f.isBoss()).size()
                + w.getEntitiesWithinAABB(EntityWraith.class, p.getEntityBoundingBox().grow(64.0, 32.0, 64.0)).size();
        if (near >= Balance.get().factionCap) {
            return out;
        }
        boolean deep = deep(w, p);
        boolean bm = ZombieDirector.isBloodMoon(w);
        for (int tries = 0; tries < 8 && out.isEmpty(); ++tries) {
            double a = w.rand.nextDouble() * Math.PI * 2.0;
            double d = (deep ? 14.0 : 20.0) + w.rand.nextDouble() * 16.0;
            int x = MathHelper.floor(p.posX + Math.cos(a) * d), z = MathHelper.floor(p.posZ + Math.sin(a) * d);
            if (!w.isBlockLoaded(new BlockPos(x, 64, z))) {
                continue;
            }
            BlockPos base = deep ? cave(w, x, (int) p.posY, z) : w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
            if (base == null || !ok(w, base, bm)) {
                continue;
            }
            if (group == G_WRAITH) {
                int n = 1 + w.rand.nextInt(2);
                for (int i = 0; i < n; ++i) {
                    EntityWraith wr = new EntityWraith(w);
                    wr.setLocationAndAngles(base.getX() + 0.5, base.getY() + 1.0 + i, base.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
                    wr.scaled();
                    w.spawnEntity(wr);
                    out.add(wr);
                }
                continue;
            }
            for (int k : members(group, w.rand)) {
                BlockPos at = out.isEmpty() ? base : base.add(w.rand.nextInt(5) - 2, 0, w.rand.nextInt(5) - 2);
                if (!out.isEmpty() && !ok(w, at, bm)) {
                    at = base;
                }
                EntityFaction f = EntityFaction.create(w, k, false, at.getX() + 0.5, at.getY(), at.getZ() + 0.5)
                        .elite(Affixes.roll(w.rand, EntityUAZombie.week(w), Balance.get().eliteFaction));
                w.spawnEntity(f);
                out.add(f);
            }
        }
        return out;
    }

    private static BlockPos cave(World w, int x, int py, int z) {
        for (int y = py + 6; y >= Math.max(4, py - 10); --y) {
            BlockPos pos = new BlockPos(x, y, z);
            if (w.isAirBlock(pos) && w.isAirBlock(pos.up()) && !w.isAirBlock(pos.down()) && w.getLight(pos) < 8) {
                return pos;
            }
        }
        return null;
    }

    private static boolean ok(World w, BlockPos pos, boolean bm) {
        if (Clans.blocksSpawn(w, pos, bm)) {
            return false;
        }
        if (w.getBlockState(pos.down()).getMaterial().isLiquid() || !w.getBlockState(pos.down()).isTopSolid()) {
            return false;
        }
        return w.isAirBlock(pos) && w.isAirBlock(pos.up());
    }
}
