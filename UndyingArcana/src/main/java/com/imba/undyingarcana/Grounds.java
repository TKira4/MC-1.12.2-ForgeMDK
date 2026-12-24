package com.imba.undyingarcana;

import java.util.Random;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The land around a camp or a lair (7 to 13 blocks out): what its people do there shows before you reach the gate.
 * Only natural ground is touched, each prop stands on the ground under it, and nothing stands in water or in a tree.
 */
final class Grounds {
    static final int CAMP = 4;

    private Grounds() {
    }

    /** kind: a FactionLairs type, or CAMP. The gate is on +z. */
    static void lay(World w, BlockPos o, int kind, Random r) {
        int side = r.nextBoolean() ? 1 : -1;
        switch (kind) {
            case FactionLairs.CULT:
                cult(w, o, side, r);
                break;
            case FactionLairs.LEGION:
                legion(w, o, side, r);
                break;
            case FactionLairs.MUTANT:
                mutant(w, o, side, r);
                break;
            case FactionLairs.MAGE:
                mage(w, o, side, r);
                break;
            default:
                camp(w, o, side, r);
        }
    }

    // ------------------------------------------------------------------ the five places

    /** Rows of kneeling stones face the altar, candles light the way in, and the grass has died of it. */
    private static void cult(World w, BlockPos o, int side, Random r) {
        spread(w, o, r, 0.5f, Blocks.DIRT.getStateFromMeta(1), Blocks.SOUL_SAND.getDefaultState(), Blocks.NETHERRACK.getDefaultState());
        road(w, o, r, Blocks.NETHER_BRICK.getDefaultState(), Blocks.SOUL_SAND.getDefaultState());
        IBlockState slab = Blocks.STONE_SLAB.getStateFromMeta(6);
        for (int z = 8; z <= 12; z += 2) {
            for (int sx = -1; sx <= 1; sx += 2) {
                put(w, o, sx * 3, z, slab);
                put(w, o, sx * 5, z, slab);
            }
        }
        for (int z = 7; z <= 13; z += 3) {
            for (int sx = -1; sx <= 1; sx += 2) {
                put(w, o, sx * 2, z, Blocks.NETHER_BRICK_FENCE.getDefaultState(), Blocks.REDSTONE_TORCH.getDefaultState());
            }
        }
        stake(w, o, side * 8, 6, Blocks.NETHER_BRICK_FENCE.getDefaultState());
        stake(w, o, -side * 9, 3, Blocks.NETHER_BRICK_FENCE.getDefaultState());
        stake(w, o, side * 9, -4, Blocks.NETHER_BRICK_FENCE.getDefaultState());
        bones(w, o, -side * 7, 8);
        bones(w, o, side * 7, -8);
        dead(w, o, r, 10);
    }

    /** The legion's own graveyard: some graves lie closed, some stand open, and the archers practise beside them. */
    private static void legion(World w, BlockPos o, int side, Random r) {
        road(w, o, r, Blocks.STONEBRICK.getStateFromMeta(2), Blocks.COBBLESTONE.getDefaultState());
        for (int z = 9; z <= 12; z += 3) {
            for (int i = 0; i < 3; ++i) {
                grave(w, o, side * (4 + i * 2), z, r.nextInt(5) < 3);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            put(w, o, sx * 2, 9, Blocks.DARK_OAK_FENCE.getDefaultState(), Blocks.DARK_OAK_FENCE.getDefaultState(), Blocks.WOOL.getStateFromMeta(EnumDyeColor.RED.getMetadata()),
                    Blocks.WOOL.getStateFromMeta(EnumDyeColor.RED.getMetadata()), Blocks.SKULL.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP));
        }
        // the butts: straw men in a row, one already in pieces
        for (int i = 0; i < 3; ++i) {
            if (i == 1) {
                put(w, o, -side * 6, 9, Blocks.OAK_FENCE.getDefaultState());
                put(w, o, -side * 7, 10, Blocks.HAY_BLOCK.getDefaultState().withProperty(net.minecraft.block.BlockRotatedPillar.AXIS, EnumFacing.Axis.X));
            } else {
                put(w, o, -side * (4 + i * 2), 9, Blocks.OAK_FENCE.getDefaultState(), Blocks.HAY_BLOCK.getDefaultState(), Blocks.PUMPKIN.getDefaultState());
            }
        }
        stake(w, o, side * 9, 2, Blocks.COBBLESTONE_WALL.getDefaultState());
        stake(w, o, -side * 9, -3, Blocks.COBBLESTONE_WALL.getDefaultState());
    }

    /** Something large was dragged here and eaten: the ribs still stand, and the ground is turning. */
    private static void mutant(World w, BlockPos o, int side, Random r) {
        spread(w, o, r, 0.55f, Blocks.MYCELIUM.getDefaultState(), Blocks.DIRT.getStateFromMeta(2), Blocks.DIRT.getStateFromMeta(1));
        IBlockState up = Blocks.BONE_BLOCK.getDefaultState();
        IBlockState along = up.withProperty(net.minecraft.block.BlockRotatedPillar.AXIS, EnumFacing.Axis.Z);
        IBlockState across = up.withProperty(net.minecraft.block.BlockRotatedPillar.AXIS, EnumFacing.Axis.X);
        // spine on the ground, three pairs of ribs bending over it, the skull at the far end
        for (int z = 7; z <= 12; ++z) {
            put(w, o, side * 7, z, along);
        }
        for (int z = 7; z <= 11; z += 2) {
            BlockPos l = floor(w, o, side * 7 - 2, z), h = floor(w, o, side * 7 + 2, z);
            if (l == null || h == null || Math.abs(l.getY() - h.getY()) > 1) {
                continue;
            }
            int tall = z == 9 ? 3 : 2;
            for (int y = 0; y < tall; ++y) {
                set(w, l.up(y), up);
                set(w, h.up(y), up);
            }
            if (z != 7) {
                set(w, l.add(1, tall, 0), across);
                set(w, h.add(-1, tall, 0), across);
            }
        }
        put(w, o, side * 7, 13, up, Blocks.SKULL.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP));
        pool(w, o, -side * 6, 9);
        pool(w, o, -side * 9, 2);
        for (int[] p : new int[][]{{-side * 4, 11}, {-side * 8, 6}, {side * 9, 3}, {side * 8, -5}, {-side * 5, -9}}) {
            put(w, o, p[0], p[1], r.nextBoolean() ? Blocks.BROWN_MUSHROOM.getDefaultState() : Blocks.RED_MUSHROOM.getDefaultState());
        }
        bones(w, o, -side * 3, 9);
        dead(w, o, r, 6);
    }

    /** One of the mage's trials went wrong here: a glazed crater, and stones that never came down again. */
    private static void mage(World w, BlockPos o, int side, Random r) {
        road(w, o, r, Blocks.STONEBRICK.getStateFromMeta(1), Blocks.PURPUR_BLOCK.getDefaultState());
        for (int z = 9; z <= 13; z += 4) {
            for (int sx = -1; sx <= 1; sx += 2) {
                put(w, o, sx * 2, z, Blocks.COBBLESTONE_WALL.getDefaultState(), Blocks.END_ROD.getDefaultState());
            }
        }
        BlockPos c = floor(w, o, side * 8, 7);
        if (c != null) {
            for (int dx = -3; dx <= 3; ++dx) {
                for (int dz = -3; dz <= 3; ++dz) {
                    int dd = dx * dx + dz * dz;
                    if (dd > 10) {
                        continue;
                    }
                    BlockPos f = floor(w, o, side * 8 + dx, 7 + dz);
                    if (f == null || Math.abs(f.getY() - c.getY()) > 1) {
                        continue;
                    }
                    if (dd <= 2) {
                        set(w, f.down(), Blocks.AIR.getDefaultState());
                        set(w, f.down(2), dd == 0 ? Blocks.SEA_LANTERN.getDefaultState() : Blocks.OBSIDIAN.getDefaultState());
                    } else {
                        set(w, f.down(), r.nextInt(3) == 0 ? Blocks.OBSIDIAN.getDefaultState() : (r.nextBoolean() ? Blocks.STAINED_HARDENED_CLAY.getStateFromMeta(EnumDyeColor.PURPLE.getMetadata()) : Blocks.STONE.getDefaultState()));
                    }
                }
            }
            for (int[] p : new int[][]{{0, 4, 0}, {1, 4, 0}, {-2, 3, 1}, {2, 6, -2}, {2, 6, -1}, {-1, 7, -2}}) {
                BlockPos f = c.add(p[0], p[1], p[2]);
                if (w.isAirBlock(f)) {
                    set(w, f, p[1] % 2 == 0 ? Blocks.STONE.getDefaultState() : Blocks.PURPUR_BLOCK.getDefaultState());
                }
            }
        }
        // what was carried out of the tower in a hurry
        put(w, o, -side * 5, 8, Blocks.BOOKSHELF.getDefaultState());
        put(w, o, -side * 6, 8, Blocks.CAULDRON.getDefaultState());
        put(w, o, -side * 6, 9, Blocks.CARPET.getStateFromMeta(EnumDyeColor.PURPLE.getMetadata()));
        dead(w, o, r, 4);
    }

    /** The road they rob: a cart on its side with its load spilled, the stumps of their palisade, and a warning. */
    private static void camp(World w, BlockPos o, int side, Random r) {
        road(w, o, r, Blocks.GRASS_PATH.getDefaultState(), Blocks.GRAVEL.getDefaultState());
        IBlockState log = Blocks.LOG.getStateFromMeta(1);
        IBlockState plank = Blocks.WOODEN_SLAB.getStateFromMeta(1);
        for (int sx = -1; sx <= 1; sx += 2) {
            stake(w, o, sx * 3, 11, Blocks.SPRUCE_FENCE.getDefaultState());
        }
        // the cart: bed, one wheel still on, one lying by it
        BlockPos c = floor(w, o, side * 6, 10);
        if (c != null) {
            for (int dx = 0; dx <= 2; ++dx) {
                put(w, o, side * (5 + dx), 10, plank);
                put(w, o, side * (5 + dx), 11, dx == 1 ? Blocks.SPRUCE_FENCE.getDefaultState() : plank);
            }
            put(w, o, side * 5, 9, log.withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.Z));
            put(w, o, side * 8, 12, log.withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.Y));
            put(w, o, side * 8, 10, Blocks.HAY_BLOCK.getDefaultState());
            put(w, o, side * 7, 8, Blocks.CARPET.getStateFromMeta(EnumDyeColor.BLUE.getMetadata()));
            put(w, o, side * 8, 8, Blocks.CARPET.getStateFromMeta(EnumDyeColor.WHITE.getMetadata()));
            put(w, o, side * 9, 9, Blocks.MELON_BLOCK.getDefaultState());
        }
        // stumps, and a trunk that was not carried in yet
        for (int[] p : new int[][]{{-side * 6, 9}, {-side * 9, 6}, {-side * 8, 10}, {-side * 10, 1}, {side * 10, -2}}) {
            put(w, o, p[0], p[1], log);
        }
        for (int i = 0; i < 4; ++i) {
            put(w, o, -side * (9 + i % 4), -5, log.withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.X));
        }
        put(w, o, -side * 4, 9, Blocks.SPRUCE_FENCE.getDefaultState(), Blocks.TORCH.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.UP));
    }

    // ------------------------------------------------------------------ pieces

    private static void set(World w, BlockPos p, IBlockState s) {
        w.setBlockState(p, s, 2);
    }

    /** The place to stand at this column: natural ground below, open air above. Null in water, trees or buildings. */
    private static BlockPos floor(World w, BlockPos o, int dx, int dz) {
        BlockPos p = o.add(dx, 5, dz);
        for (int i = 0; i < 11; ++i, p = p.down()) {
            IBlockState s = w.getBlockState(p);
            Material m = s.getMaterial();
            if (m == Material.AIR || (m.isReplaceable() && !m.isLiquid()) || m == Material.PLANTS || m == Material.VINE) {
                continue;
            }
            boolean ground = m == Material.GRASS || m == Material.GROUND || m == Material.SAND || m == Material.CLAY
                    || s.getBlock() == Blocks.STONE || s.getBlock() == Blocks.SNOW || s.getBlock() == Blocks.SANDSTONE || s.getBlock() == Blocks.RED_SANDSTONE
                    || s.getBlock() == Blocks.HARDENED_CLAY || s.getBlock() == Blocks.STAINED_HARDENED_CLAY;
            return ground && i > 0 ? p.up() : null;
        }
        return null;
    }

    /** Stands a column of blocks on the ground at this place, if there is room for it. */
    private static void put(World w, BlockPos o, int dx, int dz, IBlockState... column) {
        BlockPos f = floor(w, o, dx, dz);
        if (f == null) {
            return;
        }
        for (int i = 0; i < column.length; ++i) {
            set(w, f.up(i), column[i]);
        }
    }

    private static void ground(World w, BlockPos o, int dx, int dz, IBlockState s) {
        BlockPos f = floor(w, o, dx, dz);
        if (f == null) {
            return;
        }
        if (!w.isAirBlock(f)) {
            set(w, f, Blocks.AIR.getDefaultState()); // tall grass and flowers cannot stay on it
            set(w, f.up(), w.getBlockState(f.up()).getMaterial() == Material.PLANTS ? Blocks.AIR.getDefaultState() : w.getBlockState(f.up()));
        }
        set(w, f.down(), s);
    }

    private static void road(World w, BlockPos o, Random r, IBlockState a, IBlockState b) {
        for (int z = 7; z <= 13; ++z) {
            for (int x = -1; x <= 1; ++x) {
                // frayed at the edges and thinner the further it goes
                if (x != 0 && r.nextInt(14) < z - 5) {
                    continue;
                }
                ground(w, o, x, z, r.nextInt(3) == 0 ? b : a);
            }
        }
    }

    /** The place's own ground reaching out into the land, thinning with distance. */
    private static void spread(World w, BlockPos o, Random r, float dense, IBlockState... kinds) {
        for (int dx = -12; dx <= 12; ++dx) {
            for (int dz = -12; dz <= 12; ++dz) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < 6.8 || d > 12.4 || r.nextFloat() > dense * (13.0 - d) / 5.0) {
                    continue;
                }
                ground(w, o, dx, dz, kinds[Math.min(kinds.length - 1, (int) (r.nextFloat() * r.nextFloat() * kinds.length + r.nextFloat() * 0.6f))]);
            }
        }
    }

    private static void stake(World w, BlockPos o, int dx, int dz, IBlockState post) {
        put(w, o, dx, dz, post, post, Blocks.SKULL.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP));
    }

    private static void bones(World w, BlockPos o, int dx, int dz) {
        IBlockState b = Blocks.BONE_BLOCK.getDefaultState();
        put(w, o, dx, dz, b.withProperty(net.minecraft.block.BlockRotatedPillar.AXIS, EnumFacing.Axis.X));
        put(w, o, dx + 1, dz, b.withProperty(net.minecraft.block.BlockRotatedPillar.AXIS, EnumFacing.Axis.X));
        put(w, o, dx, dz + 1, Blocks.SKULL.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP));
    }

    private static void grave(World w, BlockPos o, int dx, int dz, boolean open) {
        put(w, o, dx, dz - 1, open ? Blocks.STONE_BRICK_STAIRS.getDefaultState() : Blocks.COBBLESTONE_WALL.getDefaultState());
        for (int i = 0; i < 2; ++i) {
            BlockPos f = floor(w, o, dx, dz + i);
            if (f == null) {
                continue;
            }
            if (open) {
                set(w, f.down(), Blocks.AIR.getDefaultState());
                set(w, f.down(2), Blocks.SOUL_SAND.getDefaultState());
            } else {
                set(w, f.down(), Blocks.DIRT.getStateFromMeta(1));
            }
        }
        if (open) {
            put(w, o, dx + 1, dz, Blocks.STONE_SLAB.getStateFromMeta(3)); // the lid, thrown aside
        }
    }

    private static void pool(World w, BlockPos o, int dx, int dz) {
        for (int x = -1; x <= 1; ++x) {
            for (int z = -1; z <= 1; ++z) {
                BlockPos f = floor(w, o, dx + x, dz + z);
                if (f == null || Math.abs(x) + Math.abs(z) > 1) {
                    continue;
                }
                set(w, f.down(2), Blocks.GLOWSTONE.getDefaultState());
                set(w, f.down(), Blocks.STAINED_GLASS.getStateFromMeta(EnumDyeColor.LIME.getMetadata()));
            }
        }
    }

    private static void dead(World w, BlockPos o, Random r, int n) {
        for (int i = 0; i < n; ++i) {
            double a = r.nextDouble() * Math.PI * 2.0, d = 8.0 + r.nextDouble() * 4.0;
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            BlockPos f = Math.abs(x) <= 1 ? null : floor(w, o, x, z);
            if (f != null && Blocks.DEADBUSH.canPlaceBlockAt(w, f)) {
                set(w, f, Blocks.DEADBUSH.getDefaultState());
            }
        }
    }
}
