package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockPrismarine;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.math.BlockPos;

/** Turns a gate layout into blocks: rooms, corridors, doors, lights and room furniture, in one of eight themes. */
final class GateBuilder {
    static final int Y = 64;
    static final int SLOT_W = 1024;
    static final int SLOTS = 64;

    static final String[] THEME = {"Crypt", "Legion Fort", "Mutant Den", "Mage Sanctum", "Frost Vault", "Inferno", "Storm Spire", "Void Rift"};
    static final int[] THEME_EL = {Fx.NECRO, Fx.EARTH, Fx.POISON, Fx.ARCANE, Fx.ICE, Fx.FIRE, Fx.LIGHTNING_E, Fx.SHADOW};

    private GateBuilder() {
    }

    static final class Put {
        final BlockPos pos;
        final IBlockState state;

        Put(BlockPos pos, IBlockState state) {
            this.pos = pos;
            this.state = state;
        }
    }

    /** One theme's blocks. */
    static final class Palette {
        IBlockState floor, floor2, wall, wall2, pillar, ceil, light, accent;
    }

    static IBlockState brick(BlockStoneBrick.EnumType t) {
        return Blocks.STONEBRICK.getDefaultState().withProperty(BlockStoneBrick.VARIANT, t);
    }

    static Palette palette(int theme) {
        Palette p = new Palette();
        switch (theme) {
            case 1:
                p.floor = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE_SMOOTH);
                p.floor2 = Blocks.COBBLESTONE.getDefaultState();
                p.wall = Blocks.BONE_BLOCK.getDefaultState();
                p.wall2 = Blocks.COBBLESTONE.getDefaultState();
                p.pillar = Blocks.BONE_BLOCK.getDefaultState();
                p.ceil = Blocks.COBBLESTONE.getDefaultState();
                p.light = Blocks.GLOWSTONE.getDefaultState();
                p.accent = Blocks.RED_NETHER_BRICK.getDefaultState();
                break;
            case 2:
                p.floor = Blocks.MOSSY_COBBLESTONE.getDefaultState();
                p.floor2 = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.COARSE_DIRT);
                p.wall = Blocks.MOSSY_COBBLESTONE.getDefaultState();
                p.wall2 = Blocks.COBBLESTONE.getDefaultState();
                p.pillar = Blocks.LOG2.getDefaultState();
                p.ceil = Blocks.MOSSY_COBBLESTONE.getDefaultState();
                p.light = Blocks.LIT_PUMPKIN.getDefaultState();
                p.accent = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.PODZOL);
                break;
            case 3:
                p.floor = Blocks.QUARTZ_BLOCK.getDefaultState();
                p.floor2 = Blocks.PURPUR_BLOCK.getDefaultState();
                p.wall = Blocks.PURPUR_BLOCK.getDefaultState();
                p.wall2 = Blocks.END_BRICKS.getDefaultState();
                p.pillar = Blocks.PURPUR_PILLAR.getDefaultState();
                p.ceil = Blocks.END_BRICKS.getDefaultState();
                p.light = Blocks.SEA_LANTERN.getDefaultState();
                p.accent = Blocks.QUARTZ_BLOCK.getDefaultState().withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.CHISELED);
                break;
            case 4:
                p.floor = Blocks.SNOW.getDefaultState();
                p.floor2 = Blocks.PACKED_ICE.getDefaultState();
                p.wall = Blocks.PACKED_ICE.getDefaultState();
                p.wall2 = Blocks.SNOW.getDefaultState();
                p.pillar = Blocks.QUARTZ_BLOCK.getDefaultState().withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.LINES_Y);
                p.ceil = Blocks.PACKED_ICE.getDefaultState();
                p.light = Blocks.SEA_LANTERN.getDefaultState();
                p.accent = Blocks.SNOW.getDefaultState();
                break;
            case 5:
                p.floor = Blocks.NETHER_BRICK.getDefaultState();
                p.floor2 = Blocks.NETHERRACK.getDefaultState();
                p.wall = Blocks.NETHER_BRICK.getDefaultState();
                p.wall2 = Blocks.MAGMA.getDefaultState();
                p.pillar = Blocks.RED_NETHER_BRICK.getDefaultState();
                p.ceil = Blocks.NETHER_BRICK.getDefaultState();
                p.light = Blocks.GLOWSTONE.getDefaultState();
                p.accent = Blocks.MAGMA.getDefaultState();
                break;
            case 6:
                p.floor = Blocks.PRISMARINE.getDefaultState().withProperty(BlockPrismarine.VARIANT, BlockPrismarine.EnumType.DARK);
                p.floor2 = Blocks.PRISMARINE.getDefaultState().withProperty(BlockPrismarine.VARIANT, BlockPrismarine.EnumType.BRICKS);
                p.wall = Blocks.PRISMARINE.getDefaultState().withProperty(BlockPrismarine.VARIANT, BlockPrismarine.EnumType.BRICKS);
                p.wall2 = Blocks.PRISMARINE.getDefaultState();
                p.pillar = Blocks.PRISMARINE.getDefaultState();
                p.ceil = Blocks.PRISMARINE.getDefaultState().withProperty(BlockPrismarine.VARIANT, BlockPrismarine.EnumType.DARK);
                p.light = Blocks.SEA_LANTERN.getDefaultState();
                p.accent = Blocks.IRON_BLOCK.getDefaultState();
                break;
            case 7:
                p.floor = Blocks.OBSIDIAN.getDefaultState();
                p.floor2 = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.BLACK);
                p.wall = Blocks.OBSIDIAN.getDefaultState();
                p.wall2 = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.PURPLE);
                p.pillar = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.PURPLE);
                p.ceil = Blocks.OBSIDIAN.getDefaultState();
                p.light = Blocks.GLOWSTONE.getDefaultState();
                p.accent = Blocks.STAINED_HARDENED_CLAY.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.MAGENTA);
                break;
            default:
                p.floor = brick(BlockStoneBrick.EnumType.DEFAULT);
                p.floor2 = brick(BlockStoneBrick.EnumType.CRACKED);
                p.wall = brick(BlockStoneBrick.EnumType.DEFAULT);
                p.wall2 = brick(BlockStoneBrick.EnumType.MOSSY);
                p.pillar = brick(BlockStoneBrick.EnumType.CHISELED);
                p.ceil = brick(BlockStoneBrick.EnumType.DEFAULT);
                p.light = Blocks.GLOWSTONE.getDefaultState();
                p.accent = Blocks.BONE_BLOCK.getDefaultState();
        }
        return p;
    }

    // ------------------------------------------------------------------ geometry shared by the builder and the run logic

    static BlockPos origin(int slot) {
        // the middle of one region file (512 x 512): a dungeon reaches at most 237 blocks out, so each slot touches a single file
        return new BlockPos(slot * SLOT_W + 256, Y, 256);
    }

    /** The middle of a room's floor (the block players stand in). */
    static BlockPos center(BlockPos origin, GateLayout.Room r) {
        return origin.add(r.gx * GateLayout.CELL, 0, r.gz * GateLayout.CELL);
    }

    /** True when the point is inside the room's walls. */
    static boolean inside(BlockPos origin, GateLayout.Room r, double x, double y, double z) {
        BlockPos c = center(origin, r);
        int h = r.half();
        return x >= c.getX() - h + 1 && x < c.getX() + h && z >= c.getZ() - h + 1 && z < c.getZ() + h && y >= Y - 1 && y < Y + GateLayout.H + 1;
    }

    /** The door opening cells in a room's wall towards direction d (3 wide, 4 high). */
    static List<BlockPos> doorCells(BlockPos origin, GateLayout.Room r, int d) {
        List<BlockPos> out = new ArrayList<BlockPos>();
        BlockPos c = center(origin, r);
        int h = r.half();
        int[] dir = GateLayout.DIR[d];
        for (int off = -1; off <= 1; ++off) {
            for (int y = 0; y < 4; ++y) {
                int x = c.getX() + dir[0] * h + (dir[0] == 0 ? off : 0);
                int z = c.getZ() + dir[1] * h + (dir[1] == 0 ? off : 0);
                out.add(new BlockPos(x, Y + y, z));
            }
        }
        return out;
    }

    static List<BlockPos> allDoorCells(BlockPos origin, GateLayout.Room r) {
        List<BlockPos> out = new ArrayList<BlockPos>();
        for (int d = 0; d < 4; ++d) {
            if (r.door[d]) {
                out.addAll(doorCells(origin, r, d));
            }
        }
        return out;
    }

    /** Pillar spots (room-relative) for rooms that have pillars. */
    static int pillarAt(GateLayout.Room r) {
        return r.type == GateLayout.BOSS ? 7 : 4;
    }

    static boolean hasPillars(GateLayout.Room r) {
        return r.type != GateLayout.TRAP && r.type != GateLayout.REST;
    }

    /** The four puzzle pillars, in order: (+,+), (-,+), (-,-), (+,-). */
    static BlockPos puzzlePillar(BlockPos origin, GateLayout.Room r, int i) {
        BlockPos c = center(origin, r);
        int[][] q = {{4, 4}, {-4, 4}, {-4, -4}, {4, -4}};
        return c.add(q[i][0], 0, q[i][1]);
    }

    /** The lever on a puzzle pillar: on the side facing the room's middle along X. */
    static BlockPos puzzleLever(BlockPos origin, GateLayout.Room r, int i) {
        BlockPos p = puzzlePillar(origin, r, i);
        BlockPos c = center(origin, r);
        return p.add(p.getX() > c.getX() ? -1 : 1, 1, 0);
    }

    static IBlockState leverState(BlockPos origin, GateLayout.Room r, int i, boolean on) {
        BlockPos p = puzzlePillar(origin, r, i);
        BlockPos c = center(origin, r);
        BlockLever.EnumOrientation o = p.getX() > c.getX() ? BlockLever.EnumOrientation.WEST : BlockLever.EnumOrientation.EAST;
        return Blocks.LEVER.getDefaultState().withProperty(BlockLever.FACING, o).withProperty(BlockLever.POWERED, on);
    }

    /** Trap tiles: a 3x3 grid of 3x3 tiles; tile 4 (the middle) holds the plate and never fires. Returns the tile centre. */
    static BlockPos trapTile(BlockPos origin, GateLayout.Room r, int i) {
        BlockPos c = center(origin, r);
        return c.add((i % 3 - 1) * 4, 0, (i / 3 - 1) * 4);
    }

    /** Where monsters appear: random free floor spots away from the walls. */
    static List<BlockPos> spawnSpots(net.minecraft.world.World w, BlockPos origin, GateLayout.Room r, int n, Random rand) {
        List<BlockPos> out = new ArrayList<BlockPos>();
        BlockPos c = center(origin, r);
        int h = r.half() - 2;
        for (int tries = 0; tries < n * 12 && out.size() < n; ++tries) {
            BlockPos p = c.add(rand.nextInt(2 * h + 1) - h, 0, rand.nextInt(2 * h + 1) - h);
            if (Math.abs(p.getX() - c.getX()) <= 1 && Math.abs(p.getZ() - c.getZ()) <= 1) {
                continue;
            }
            if (w.isAirBlock(p) && w.isAirBlock(p.up()) && w.isAirBlock(p.up(2))) {
                out.add(p);
            }
        }
        while (out.size() < n) {
            out.add(c.add(rand.nextInt(3) - 1, 0, rand.nextInt(3) - 1));
        }
        return out;
    }

    // ------------------------------------------------------------------ building

    /** Every box the dungeon occupies (min x, min y, min z, max x, max y, max z), for clearing the slot later. */
    static List<int[]> boxes(BlockPos origin, GateLayout l) {
        List<int[]> out = new ArrayList<int[]>();
        for (GateLayout.Room r : l.rooms) {
            BlockPos c = center(origin, r);
            int h = r.half();
            out.add(new int[]{c.getX() - h, Y - 1, c.getZ() - h, c.getX() + h, Y + GateLayout.H, c.getZ() + h});
            for (int d = 0; d < 4; d += 2) {
                if (!r.door[d]) {
                    continue;
                }
                GateLayout.Room o = l.at(r.gx + GateLayout.DIR[d][0], r.gz + GateLayout.DIR[d][1]);
                if (o == null) {
                    continue;
                }
                out.add(corridor(origin, r, o, d));
            }
        }
        return out;
    }

    /** The corridor box between room a and its neighbour b in direction d (0 = +x, 2 = +z). */
    static int[] corridor(BlockPos origin, GateLayout.Room a, GateLayout.Room b, int d) {
        BlockPos ca = center(origin, a);
        BlockPos cb = center(origin, b);
        if (d == 0) {
            return new int[]{ca.getX() + a.half() + 1, Y - 1, ca.getZ() - 2, cb.getX() - b.half() - 1, Y + 4, ca.getZ() + 2};
        }
        return new int[]{ca.getX() - 2, Y - 1, ca.getZ() + a.half() + 1, ca.getX() + 2, Y + 4, cb.getZ() - b.half() - 1};
    }

    static List<Put> build(BlockPos origin, GateLayout l, int theme, long seed) {
        Palette p = palette(theme);
        Random rand = new Random(seed ^ 0x5DEECE66DL);
        List<Put> out = new ArrayList<Put>();
        for (GateLayout.Room r : l.rooms) {
            room(out, origin, r, p, rand);
        }
        for (GateLayout.Room r : l.rooms) {
            for (int d = 0; d < 4; d += 2) {
                if (!r.door[d]) {
                    continue;
                }
                GateLayout.Room o = l.at(r.gx + GateLayout.DIR[d][0], r.gz + GateLayout.DIR[d][1]);
                if (o != null) {
                    hall(out, corridor(origin, r, o, d), d, p, rand);
                }
            }
        }
        // door openings last, so they cut through the walls
        IBlockState air = Blocks.AIR.getDefaultState();
        for (GateLayout.Room r : l.rooms) {
            for (BlockPos c : allDoorCells(origin, r)) {
                out.add(new Put(c, air));
            }
        }
        for (GateLayout.Room r : l.rooms) {
            furnish(out, origin, r, p);
        }
        return out;
    }

    private static void room(List<Put> out, BlockPos origin, GateLayout.Room r, Palette p, Random rand) {
        BlockPos c = center(origin, r);
        int h = r.half();
        int pil = hasPillars(r) ? pillarAt(r) : -99;
        for (int dx = -h; dx <= h; ++dx) {
            for (int dz = -h; dz <= h; ++dz) {
                boolean edge = Math.abs(dx) == h || Math.abs(dz) == h;
                boolean corner = Math.abs(dx) == h && Math.abs(dz) == h;
                boolean pillar = Math.abs(dx) == pil && Math.abs(dz) == pil;
                for (int y = -1; y <= GateLayout.H; ++y) {
                    BlockPos at = c.add(dx, y, dz);
                    IBlockState s;
                    if (y == -1) {
                        s = (Math.floorMod(dx, 4) < 2) == (Math.floorMod(dz, 4) < 2) ? p.floor : p.floor2;
                        if (r.type == GateLayout.TRAP && !edge && trapTileIndex(dx, dz) >= 0 && trapTileIndex(dx, dz) != 4) {
                            s = p.accent;
                        }
                    } else if (y == GateLayout.H) {
                        s = !edge && Math.floorMod(dx, 4) == 2 && Math.floorMod(dz, 4) == 2 ? p.light : p.ceil;
                    } else if (corner) {
                        s = p.pillar;
                    } else if (edge) {
                        s = y == 2 && Math.floorMod(dx + dz, 6) == 3 ? p.light : (rand.nextInt(5) == 0 ? p.wall2 : p.wall);
                    } else if (pillar) {
                        s = p.pillar;
                    } else {
                        s = Blocks.AIR.getDefaultState();
                    }
                    out.add(new Put(at, s));
                }
            }
        }
    }

    /** Which trap tile (0..8) a room-relative spot is on, or -1 for the safe ring. */
    static int trapTileIndex(int dx, int dz) {
        if (Math.abs(dx) > 5 || Math.abs(dz) > 5) {
            return -1;
        }
        int tx = dx < -2 ? 0 : (dx > 2 ? 2 : (Math.abs(dx) <= 1 ? 1 : -1));
        int tz = dz < -2 ? 0 : (dz > 2 ? 2 : (Math.abs(dz) <= 1 ? 1 : -1));
        if (tx < 0 || tz < 0) {
            return -1;
        }
        return tz * 3 + tx;
    }

    private static void hall(List<Put> out, int[] b, int d, Palette p, Random rand) {
        for (int x = b[0]; x <= b[3]; ++x) {
            for (int z = b[2]; z <= b[5]; ++z) {
                int off = d == 0 ? z - (b[2] + 2) : x - (b[0] + 2);
                int along = d == 0 ? x - b[0] : z - b[2];
                for (int y = b[1]; y <= b[4]; ++y) {
                    IBlockState s;
                    if (y == b[1]) {
                        s = Math.abs(off) <= 1 ? p.floor2 : p.wall;
                    } else if (y == b[4]) {
                        s = off == 0 && along % 4 == 2 ? p.light : p.ceil;
                    } else if (Math.abs(off) == 2) {
                        s = rand.nextInt(6) == 0 ? p.wall2 : p.wall;
                    } else {
                        s = Blocks.AIR.getDefaultState();
                    }
                    out.add(new Put(new BlockPos(x, y, z), s));
                }
            }
        }
    }

    private static void furnish(List<Put> out, BlockPos origin, GateLayout.Room r, Palette p) {
        BlockPos c = center(origin, r);
        switch (r.type) {
            case GateLayout.START:
                for (int dx = -1; dx <= 1; ++dx) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        out.add(new Put(c.add(dx, -1, dz), p.light));
                    }
                }
                out.add(new Put(c, GateBlocks.EXIT.getDefaultState()));
                break;
            case GateLayout.TRAP:
                out.add(new Put(c.down(), p.light));
                out.add(new Put(c, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.getDefaultState()));
                break;
            case GateLayout.PUZZLE:
                for (int i = 0; i < 4; ++i) {
                    BlockPos top = puzzlePillar(origin, r, i).up(3);
                    out.add(new Put(top, p.accent));
                    out.add(new Put(puzzleLever(origin, r, i), leverState(origin, r, i, false)));
                }
                break;
            case GateLayout.REST:
                for (int dx = -1; dx <= 1; ++dx) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        out.add(new Put(c.add(dx, -1, dz), Blocks.SEA_LANTERN.getDefaultState()));
                    }
                }
                out.add(new Put(c.add(0, 0, 0), Blocks.CAULDRON.getDefaultState()));
                break;
            case GateLayout.BOSS:
                for (int dx = -2; dx <= 2; ++dx) {
                    for (int dz = -2; dz <= 2; ++dz) {
                        if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                            out.add(new Put(c.add(dx, -1, dz), p.accent));
                        }
                    }
                }
                break;
            default:
        }
    }

    /** Air over every box, with containers emptied first so nothing spills. */
    static List<Put> clear(List<int[]> boxes) {
        List<Put> out = new ArrayList<Put>();
        IBlockState air = Blocks.AIR.getDefaultState();
        for (int[] b : boxes) {
            for (int x = b[0]; x <= b[3]; ++x) {
                for (int z = b[2]; z <= b[5]; ++z) {
                    for (int y = b[1]; y <= b[4]; ++y) {
                        out.add(new Put(new BlockPos(x, y, z), air));
                    }
                }
            }
        }
        return out;
    }
}
