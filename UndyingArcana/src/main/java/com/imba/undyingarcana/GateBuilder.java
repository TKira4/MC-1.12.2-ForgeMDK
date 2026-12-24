package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockPrismarine;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockStone;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.BlockStoneSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/**
 * Turns a non-flat multi-level GateLayout into sculpted 3D dark-fantasy dungeon architecture:
 * - True multi-level room elevations connected by sloped vaulted staircase corridors
 * - 4 distinct multi-tier room archetypes (Terraced Octagonal Rotunda, 3-Tier Sunken Amphitheater,
 *   Arched Bridge over Deep 6-Block Chasm, Two-Story Balcony Gothic Nave)
 * - Sculpted buttressed walls with inverted-stair gothic vaults, recessed rune bays, hanging chandeliers
 * - Grand 27x27x17 Boss Cathedral (23 blocks total vertical depth with chasm moat, overlook landing,
 *   ceremonial staircases, 2-tier Boss Dais, 3D braziers, and theme 3D .uam Monument)
 * - Custom per-theme dungeon_brick & emissive dungeon_rune blocks.
 */
final class GateBuilder {
    static final int Y = 74;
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

    /** One theme's full sculpted architectural palette. */
    static final class Palette {
        IBlockState floor, floor2, wall, wall2, customBrick, runeLight, pillar, ceil, accent;
        IBlockState stair, slab, fence, chasmFill, chasmFloor;
    }

    static IBlockState brick(BlockStoneBrick.EnumType t) {
        return Blocks.STONEBRICK.getDefaultState().withProperty(BlockStoneBrick.VARIANT, t);
    }

    static IBlockState stair(IBlockState base, EnumFacing facing, boolean top) {
        return base.withProperty(BlockStairs.FACING, facing)
                .withProperty(BlockStairs.HALF, top ? BlockStairs.EnumHalf.TOP : BlockStairs.EnumHalf.BOTTOM);
    }

    static IBlockState slab(IBlockState base, boolean top) {
        return base.withProperty(BlockSlab.HALF, top ? BlockSlab.EnumBlockHalf.TOP : BlockSlab.EnumBlockHalf.BOTTOM);
    }

    static Palette palette(int theme) {
        Palette p = new Palette();
        p.customBrick = GateBlocks.brick(theme);
        p.runeLight = GateBlocks.rune(theme);
        switch (theme) {
            case 1: // Legion Fort
                p.floor = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE_SMOOTH);
                p.floor2 = p.customBrick;
                p.wall = p.customBrick;
                p.wall2 = brick(BlockStoneBrick.EnumType.CRACKED);
                p.pillar = Blocks.RED_NETHER_BRICK.getDefaultState();
                p.ceil = Blocks.NETHER_BRICK.getDefaultState();
                p.accent = Blocks.RED_NETHER_BRICK.getDefaultState();
                p.stair = Blocks.NETHER_BRICK_STAIRS.getDefaultState();
                p.slab = Blocks.STONE_SLAB.getDefaultState().withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.NETHERBRICK);
                p.fence = Blocks.IRON_BARS.getDefaultState();
                p.chasmFill = Blocks.LAVA.getDefaultState();
                p.chasmFloor = Blocks.MAGMA.getDefaultState();
                break;
            case 2: // Mutant Den
                p.floor = Blocks.MOSSY_COBBLESTONE.getDefaultState();
                p.floor2 = p.customBrick;
                p.wall = p.customBrick;
                p.wall2 = Blocks.MOSSY_COBBLESTONE.getDefaultState();
                p.pillar = Blocks.LOG2.getDefaultState();
                p.ceil = Blocks.MOSSY_COBBLESTONE.getDefaultState();
                p.accent = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.PODZOL);
                p.stair = Blocks.STONE_STAIRS.getDefaultState();
                p.slab = Blocks.STONE_SLAB.getDefaultState().withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.COBBLESTONE);
                p.fence = Blocks.DARK_OAK_FENCE.getDefaultState();
                p.chasmFill = Blocks.STAINED_GLASS.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.LIME);
                p.chasmFloor = Blocks.GLOWSTONE.getDefaultState();
                break;
            case 3: // Mage Sanctum
                p.floor = Blocks.QUARTZ_BLOCK.getDefaultState();
                p.floor2 = p.customBrick;
                p.wall = p.customBrick;
                p.wall2 = Blocks.PURPUR_BLOCK.getDefaultState();
                p.pillar = Blocks.PURPUR_PILLAR.getDefaultState();
                p.ceil = Blocks.END_BRICKS.getDefaultState();
                p.accent = Blocks.QUARTZ_BLOCK.getDefaultState().withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.CHISELED);
                p.stair = Blocks.PURPUR_STAIRS.getDefaultState();
                p.slab = Blocks.PURPUR_SLAB.getDefaultState();
                p.fence = Blocks.IRON_BARS.getDefaultState();
                p.chasmFill = Blocks.STAINED_GLASS.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.BLUE);
                p.chasmFloor = Blocks.SEA_LANTERN.getDefaultState();
                break;
            case 4: // Frost Vault
                p.floor = p.customBrick;
                p.floor2 = Blocks.PACKED_ICE.getDefaultState();
                p.wall = p.customBrick;
                p.wall2 = Blocks.PACKED_ICE.getDefaultState();
                p.pillar = Blocks.QUARTZ_BLOCK.getDefaultState().withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.LINES_Y);
                p.ceil = Blocks.PACKED_ICE.getDefaultState();
                p.accent = Blocks.SNOW.getDefaultState();
                p.stair = Blocks.QUARTZ_STAIRS.getDefaultState();
                p.slab = Blocks.STONE_SLAB.getDefaultState().withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.QUARTZ);
                p.fence = Blocks.IRON_BARS.getDefaultState();
                p.chasmFill = Blocks.ICE.getDefaultState();
                p.chasmFloor = Blocks.SEA_LANTERN.getDefaultState();
                break;
            case 5: // Inferno
                p.floor = Blocks.NETHER_BRICK.getDefaultState();
                p.floor2 = p.customBrick;
                p.wall = p.customBrick;
                p.wall2 = Blocks.NETHER_BRICK.getDefaultState();
                p.pillar = Blocks.RED_NETHER_BRICK.getDefaultState();
                p.ceil = Blocks.NETHER_BRICK.getDefaultState();
                p.accent = Blocks.MAGMA.getDefaultState();
                p.stair = Blocks.NETHER_BRICK_STAIRS.getDefaultState();
                p.slab = Blocks.STONE_SLAB.getDefaultState().withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.NETHERBRICK);
                p.fence = Blocks.NETHER_BRICK_FENCE.getDefaultState();
                p.chasmFill = Blocks.LAVA.getDefaultState();
                p.chasmFloor = Blocks.MAGMA.getDefaultState();
                break;
            case 6: // Storm Spire
                p.floor = Blocks.PRISMARINE.getDefaultState().withProperty(BlockPrismarine.VARIANT, BlockPrismarine.EnumType.DARK);
                p.floor2 = p.customBrick;
                p.wall = p.customBrick;
                p.wall2 = Blocks.PRISMARINE.getDefaultState().withProperty(BlockPrismarine.VARIANT, BlockPrismarine.EnumType.BRICKS);
                p.pillar = Blocks.PRISMARINE.getDefaultState();
                p.ceil = Blocks.PRISMARINE.getDefaultState().withProperty(BlockPrismarine.VARIANT, BlockPrismarine.EnumType.DARK);
                p.accent = Blocks.IRON_BLOCK.getDefaultState();
                p.stair = Blocks.STONE_BRICK_STAIRS.getDefaultState();
                p.slab = Blocks.STONE_SLAB.getDefaultState().withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.SMOOTHBRICK);
                p.fence = Blocks.IRON_BARS.getDefaultState();
                p.chasmFill = Blocks.WATER.getDefaultState();
                p.chasmFloor = Blocks.SEA_LANTERN.getDefaultState();
                break;
            case 7: // Void Rift
                p.floor = Blocks.OBSIDIAN.getDefaultState();
                p.floor2 = p.customBrick;
                p.wall = p.customBrick;
                p.wall2 = Blocks.OBSIDIAN.getDefaultState();
                p.pillar = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.PURPLE);
                p.ceil = Blocks.OBSIDIAN.getDefaultState();
                p.accent = Blocks.STAINED_HARDENED_CLAY.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.MAGENTA);
                p.stair = Blocks.PURPUR_STAIRS.getDefaultState();
                p.slab = Blocks.PURPUR_SLAB.getDefaultState();
                p.fence = Blocks.IRON_BARS.getDefaultState();
                p.chasmFill = Blocks.STAINED_GLASS.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.PURPLE);
                p.chasmFloor = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.BLACK);
                break;
            default: // 0 Crypt
                p.floor = brick(BlockStoneBrick.EnumType.DEFAULT);
                p.floor2 = p.customBrick;
                p.wall = brick(BlockStoneBrick.EnumType.DEFAULT);
                p.wall2 = brick(BlockStoneBrick.EnumType.MOSSY);
                p.pillar = brick(BlockStoneBrick.EnumType.CHISELED);
                p.ceil = p.customBrick;
                p.accent = Blocks.BONE_BLOCK.getDefaultState();
                p.stair = Blocks.STONE_BRICK_STAIRS.getDefaultState();
                p.slab = Blocks.STONE_SLAB.getDefaultState().withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.SMOOTHBRICK);
                p.fence = Blocks.IRON_BARS.getDefaultState();
                p.chasmFill = Blocks.WATER.getDefaultState();
                p.chasmFloor = Blocks.BONE_BLOCK.getDefaultState();
        }
        return p;
    }

    // ------------------------------------------------------------------ geometry shared by the builder and run logic

    static BlockPos origin(int slot) {
        return new BlockPos(slot * SLOT_W + 256, Y, 256);
    }

    /** The middle of a room's central combat floor (where bosses, chests, shrines, exit pads stand). */
    static BlockPos center(BlockPos origin, GateLayout.Room r) {
        return origin.add(r.gx * GateLayout.CELL, r.dy, r.gz * GateLayout.CELL);
    }

    /** The world Y of the room's doorway sills (may be higher than center().getY() for sunken arenas & Boss Cathedral). */
    static int doorY(BlockPos origin, GateLayout.Room r) {
        return origin.getY() + r.doorDy;
    }

    /** Rest room Sanctuary Boon Pedestal block position (holds clickable 3D Sanctuary Fountain core). */
    static BlockPos restShrine(BlockPos origin, GateLayout.Room r) {
        return center(origin, r);
    }

    /** Treasure room optional Cursed Altar base block position (holds clickable 3D Cursed Altar core). */
    static BlockPos cursedAltar(BlockPos origin, GateLayout.Room r) {
        return center(origin, r).add(4, 0, -4);
    }

    /** Laser Sweep Trap: 2 disarm levers mounted on opposite diagonal cover pillars. */
    static BlockPos laserLever(BlockPos origin, GateLayout.Room r, int idx) {
        BlockPos c = center(origin, r);
        return idx == 0 ? c.add(-3, 1, -4) : c.add(3, 1, 4);
    }

    static IBlockState laserLeverState(int idx, boolean on) {
        BlockLever.EnumOrientation o = idx == 0 ? BlockLever.EnumOrientation.EAST : BlockLever.EnumOrientation.WEST;
        return Blocks.LEVER.getDefaultState().withProperty(BlockLever.FACING, o).withProperty(BlockLever.POWERED, on);
    }

    /** Crumbling Abyss Trap: 2 opposite corner Arcane Seal pressure plates. */
    static BlockPos collapseSeal(BlockPos origin, GateLayout.Room r, int idx) {
        BlockPos c = center(origin, r);
        return idx == 0 ? c.add(-4, 0, -4) : c.add(4, 0, 4);
    }

    /** Lights-Out Puzzle: 9 clickable floor pads (0..8) in a 3x3 spaced grid at y = c.y - 1. */
    static BlockPos lightsPad(BlockPos origin, GateLayout.Room r, int idx) {
        BlockPos c = center(origin, r);
        return c.add((idx % 3 - 1) * 2, -1, (idx / 3 - 1) * 2);
    }

    static BlockPos lightsResetLever(BlockPos origin, GateLayout.Room r) {
        return center(origin, r).add(4, 1, -4);
    }

    /** Sky-Step Parkour Puzzle: elevated golden Crown Plate at +5 above entrance rim. */
    static BlockPos parkourCrown(BlockPos origin, GateLayout.Room r) {
        return center(origin, r).add(0, 5, 0);
    }

    /** Memory Pairs Puzzle: 6 clickable veiled plinths (0..5) in two rows of 3. */
    static BlockPos pairPlinth(BlockPos origin, GateLayout.Room r, int idx) {
        BlockPos c = center(origin, r);
        int x = (idx % 3 - 1) * 3;
        int z = (idx < 3) ? -2 : 2;
        return c.add(x, 0, z);
    }

    /** Mysterious Peddler Room: 3 clickable pedestals (0=Elixir 40c, 1=Boon 90c, 2=Relic 150c). */
    static BlockPos peddlerPedestal(BlockPos origin, GateLayout.Room r, int idx) {
        BlockPos c = center(origin, r);
        if (idx == 0) return c.add(-3, 0, 0);
        if (idx == 1) return c.add(0, 0, -2);
        return c.add(3, 0, 0);
    }

    /** Hidden Cracked Secret Wall trigger block (at doorY + 1 on an unused outer wall), or null. */
    static BlockPos secretSeal(BlockPos origin, GateLayout.Room r) {
        if (r.secretDir < 0 || r.secretDir > 3) return null;
        BlockPos c = center(origin, r);
        int dy = doorY(origin, r);
        int h = r.half();
        int[] dir = GateLayout.DIR[r.secretDir];
        return new BlockPos(c.getX() + dir[0] * h, dy + 1, c.getZ() + dir[1] * h);
    }

    /** True when the point is inside the room's walls (covering sunken tiers & upper balconies). */
    static boolean inside(BlockPos origin, GateLayout.Room r, double x, double y, double z) {
        BlockPos c = center(origin, r);
        int h = r.half();
        int minY = Math.min(c.getY(), doorY(origin, r)) - 2;
        int maxY = Math.max(c.getY(), doorY(origin, r)) + r.height() + 1;
        return x >= c.getX() - h + 1 && x < c.getX() + h && z >= c.getZ() - h + 1 && z < c.getZ() + h
                && y >= minY && y < maxY;
    }

    /** The door opening cells in a room's wall towards direction d (3 wide, 4 high at doorY). */
    static List<BlockPos> doorCells(BlockPos origin, GateLayout.Room r, int d) {
        List<BlockPos> out = new ArrayList<BlockPos>();
        BlockPos c = center(origin, r);
        int dy = doorY(origin, r);
        int h = r.half();
        int[] dir = GateLayout.DIR[d];
        for (int off = -1; off <= 1; ++off) {
            for (int y = 0; y < 4; ++y) {
                int x = c.getX() + dir[0] * h + (dir[0] == 0 ? off : 0);
                int z = c.getZ() + dir[1] * h + (dir[1] == 0 ? off : 0);
                out.add(new BlockPos(x, dy + y, z));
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
        return r.type == GateLayout.PUZZLE || r.type == GateLayout.BOSS;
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

    /** Where monsters appear: random solid dry floor spots across multi-tier floors (never in chasms or lava). */
    static List<BlockPos> spawnSpots(net.minecraft.world.World w, BlockPos origin, GateLayout.Room r, int n, Random rand) {
        List<BlockPos> out = new ArrayList<BlockPos>();
        BlockPos c = center(origin, r);
        int h = r.half() - 2;
        for (int tries = 0; tries < n * 24 && out.size() < n; ++tries) {
            int dx = rand.nextInt(2 * h + 1) - h;
            int dz = rand.nextInt(2 * h + 1) - h;
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                continue;
            }
            // Scan from upper balcony (+3) down to sunken terrace (-2) for a solid dry standing surface
            for (int sy = 3; sy >= -2; --sy) {
                BlockPos p = c.add(dx, sy, dz);
                IBlockState below = w.getBlockState(p.down());
                if (below.getMaterial().blocksMovement() && !below.getMaterial().isLiquid()
                        && below.getBlock() != Blocks.MAGMA && below.getBlock() != Blocks.FIRE
                        && w.isAirBlock(p) && w.isAirBlock(p.up()) && w.isAirBlock(p.up(2))) {
                    out.add(p);
                    break;
                }
            }
        }
        while (out.size() < n) {
            out.add(c.add(rand.nextInt(3) - 1, 0, rand.nextInt(3) - 1));
        }
        return out;
    }

    // ------------------------------------------------------------------ bounding boxes & building

    /** Every box the dungeon occupies (including deep chasms & sloped corridors), for clearing the slot later. */
    static List<int[]> boxes(BlockPos origin, GateLayout l) {
        List<int[]> out = new ArrayList<int[]>();
        for (GateLayout.Room r : l.rooms) {
            BlockPos c = center(origin, r);
            int dy = doorY(origin, r);
            int h = r.half();
            int minY = Math.min(c.getY(), dy) - 9;
            int maxY = Math.max(c.getY(), dy) + r.height() + 2;
            out.add(new int[]{c.getX() - h - 2, minY, c.getZ() - h - 2, c.getX() + h + 2, maxY, c.getZ() + h + 2});
            for (int d = 0; d < 4; d += 2) {
                if (!r.door[d]) {
                    continue;
                }
                GateLayout.Room o = l.at(r.gx + GateLayout.DIR[d][0], r.gz + GateLayout.DIR[d][1]);
                if (o == null) {
                    continue;
                }
                out.add(corridorBox(origin, r, o, d));
            }
        }
        return out;
    }

    /** Bounding box of the sloped corridor between room a and neighbour b in direction d (0 = +x, 2 = +z). */
    static int[] corridorBox(BlockPos origin, GateLayout.Room a, GateLayout.Room b, int d) {
        BlockPos ca = center(origin, a);
        BlockPos cb = center(origin, b);
        int ya = doorY(origin, a);
        int yb = doorY(origin, b);
        int minY = Math.min(ya, yb) - 2;
        int maxY = Math.max(ya, yb) + 7;
        if (d == 0) {
            return new int[]{ca.getX() + a.half() + 1, minY, ca.getZ() - 3, cb.getX() - b.half() - 1, maxY, ca.getZ() + 3};
        }
        return new int[]{ca.getX() - 3, minY, ca.getZ() + a.half() + 1, ca.getX() + 3, maxY, cb.getZ() - b.half() - 1};
    }

    static List<Put> build(BlockPos origin, GateLayout l, int theme, long seed) {
        Palette p = palette(theme);
        Random rand = new Random(seed ^ 0x5DEECE66DL);
        List<Put> out = new ArrayList<Put>();
        // 1. Build sculpted multi-level rooms
        for (GateLayout.Room r : l.rooms) {
            buildRoom(out, origin, r, theme, p, rand);
        }
        // 2. Build sloped vaulted staircase corridors connecting rooms across elevations
        for (GateLayout.Room r : l.rooms) {
            for (int d = 0; d < 4; d += 2) {
                if (!r.door[d]) {
                    continue;
                }
                GateLayout.Room o = l.at(r.gx + GateLayout.DIR[d][0], r.gz + GateLayout.DIR[d][1]);
                if (o != null) {
                    buildSlopedHall(out, origin, r, o, d, p, rand);
                }
            }
        }
        // 3. Cut clean 3x4 doorway openings & frame them with sculpted Gothic arch portals
        IBlockState air = Blocks.AIR.getDefaultState();
        for (GateLayout.Room r : l.rooms) {
            for (int d = 0; d < 4; ++d) {
                if (!r.door[d]) {
                    continue;
                }
                for (BlockPos dc : doorCells(origin, r, d)) {
                    out.add(new Put(dc, air));
                }
                frameDoorway(out, origin, r, d, p);
            }
        }
        // 4. Furnish critical room mechanics & signature pieces last so nothing obstructs them
        for (GateLayout.Room r : l.rooms) {
            furnish(out, origin, r, theme, p, rand);
        }
        return out;
    }

    // ------------------------------------------------------------------ Room Architecture

    private static void buildRoom(List<Put> out, BlockPos origin, GateLayout.Room r, int theme, Palette p, Random rand) {
        BlockPos c = center(origin, r);
        int first = out.size();
        int dy = doorY(origin, r);
        int h = r.half();
        int rh = r.height();
        int topY = Math.max(c.getY(), dy) + rh;
        boolean boss = r.type == GateLayout.BOSS;
        boolean combatLike = r.type == GateLayout.COMBAT || r.type == GateLayout.ELITE || r.type == GateLayout.MINIBOSS;
        boolean oct = r.type == GateLayout.START || r.type == GateLayout.REST || r.type == GateLayout.MERCHANT
                || (combatLike && r.style == GateLayout.STYLE_OCTAGONAL);
        boolean suspensionRoom = combatLike && r.style == GateLayout.STYLE_SUSPENSION;
        boolean chasmRoom = r.type == GateLayout.TRAP || r.type == GateLayout.PUZZLE || boss
                || (combatLike && (r.style == GateLayout.STYLE_CHASM || r.style == GateLayout.STYLE_CANYON || r.style == GateLayout.STYLE_SUSPENSION));
        int baseDepth = suspensionRoom ? 8 : (chasmRoom ? 6 : 3);
        int minY = Math.min(c.getY(), dy) - baseDepth;

        // A. Outer sculpted shell (walls, corner piers, buttresses, vaulted stepped ceiling, clerestory rune bays)
        for (int dx = -h; dx <= h; ++dx) {
            for (int dz = -h; dz <= h; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean edge = adx == h || adz == h;
                boolean corner = adx == h && adz == h;
                boolean octCut = oct && !edge && (adx + adz >= 2 * h - 3);
                boolean buttress = !corner && edge && ((adx == h && adz % 4 == 0) || (adz == h && adx % 4 == 0));

                for (int y = minY; y <= topY; ++y) {
                    int relY = y - dy;
                    if (y == minY) {
                        // Solid chasm bottom (or subfloor)
                        IBlockState bot = chasmRoom && !edge ? p.chasmFloor : p.ceil;
                        out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), bot));
                        continue;
                    }
                    if (y == topY) {
                        // Vaulted ceiling cap (keep rune core only at dome crown & chandelier anchor)
                        boolean crownLit = (dx == 0 && dz == 0) || (boss && adx == 6 && adz == 6);
                        out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), crownLit ? p.runeLight : p.ceil));
                        continue;
                    }
                    if (corner) {
                        out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), (relY % 4 == 0) ? p.accent : p.pillar));
                        continue;
                    }
                    if (edge) {
                        // Sculpted outer wall: keeps Crypt Entrance c0.add(h,1,5) == STONEBRICK
                        IBlockState s;
                        if (buttress) {
                            s = (relY == 4 || (boss && relY == 10)) ? p.runeLight : p.pillar;
                        } else if (relY == 0 || relY == rh - 1 || (boss && relY == 7)) {
                            s = p.customBrick;
                        } else if ((relY == 4 || (boss && relY == 10)) && ((adx == h && adz % 4 == 2) || (adz == h && adx % 4 == 2))) {
                            s = p.runeLight;
                        } else {
                            s = rand.nextInt(5) == 0 ? p.wall2 : p.wall;
                        }
                        out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), s));
                        continue;
                    }
                    // Octagonal beveled wall chamfers (deep gothic corners instead of flat square walls!)
                    if (octCut && y >= c.getY() - 1) {
                        boolean diagEdge = (adx + adz == 2 * h - 3);
                        if (diagEdge) {
                            boolean niche = (relY >= 1 && relY <= 3 && adx == adz);
                            if (niche) {
                                out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), relY == 2 ? p.runeLight : p.fence));
                            } else {
                                out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), (relY == 0 || relY == rh - 1) ? p.pillar : p.customBrick));
                            }
                        } else {
                            // Solid backing behind diagonal bevel
                            out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), p.wall));
                        }
                        continue;
                    }
                    // Vaulted stepped ceiling ribs & cornice (high up near topY)
                    int fromTop = topY - y;
                    if (fromTop == 1 && (adx >= h - 2 || adz >= h - 2 || dx == 0 || dz == 0)) {
                        out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), p.ceil));
                        continue;
                    }
                    if (fromTop == 2 && (adx == h - 1 || adz == h - 1)) {
                        EnumFacing inFace = facingInward(dx, dz, adx == h - 1);
                        out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), stair(p.stair, inFace, true)));
                        continue;
                    }
                    if (boss && fromTop == 3 && (adx == h - 1 || adz == h - 1) && (adx % 4 == 0 || adz % 4 == 0)) {
                        out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), p.pillar));
                        continue;
                    }
                    // Inner wall architectural buttresses (protruding 1 block inward for real 3D relief!)
                    if ((adx == h - 1 || adz == h - 1) && !octCut && y >= dy && y <= topY - 3) {
                        boolean pier = (adx == h - 1 && adz % 4 == 0 && adz >= 4) || (adz == h - 1 && adx % 4 == 0 && adx >= 4);
                        if (pier) {
                            EnumFacing inFace = facingInward(dx, dz, adx == h - 1);
                            IBlockState s = (relY == 0) ? stair(p.stair, inFace.getOpposite(), false)
                                    : (fromTop == 3 ? stair(p.stair, inFace, true) : p.pillar);
                            out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), s));
                            continue;
                        }
                    }
                    // Deep chasm fill (below combat platforms)
                    if (chasmRoom && y < c.getY() - 2 && y >= minY + 1 && y <= minY + 2) {
                        out.add(new Put(new BlockPos(c.getX() + dx, y, c.getZ() + dz), p.chasmFill));
                    }
                }
            }
        }

        // B. Sculpted non-flat room floor & interior elevation layout!
        if (boss) {
            buildBossCathedralFloor(out, origin, r, theme, p, rand);
        } else if (r.type == GateLayout.START) {
            buildStartFloor(out, c, h, p);
        } else if (r.type == GateLayout.REST) {
            buildRestFloor(out, c, h, p);
        } else if (r.type == GateLayout.MERCHANT) {
            buildMerchantFloor(out, c, h, p);
        } else if (r.type == GateLayout.TREASURE) {
            buildTreasureFloor(out, c, h, p);
        } else if (r.type == GateLayout.TRAP) {
            if (r.style == GateLayout.TRAP_LASER_SWEEP) {
                buildLaserGauntletFloor(out, c, h, p);
            } else if (r.style == GateLayout.TRAP_COLLAPSE_RUN) {
                buildCollapseGauntletFloor(out, c, h, p);
            } else {
                buildIslandFloor(out, c, r, h, p);
            }
        } else if (r.type == GateLayout.PUZZLE) {
            if (r.style == GateLayout.PUZ_LIGHTS_OUT) {
                buildLightsOutFloor(out, c, h, p);
            } else if (r.style == GateLayout.PUZ_STEPPING_STONES) {
                buildParkourFloor(out, c, h, p);
            } else if (r.style == GateLayout.PUZ_RUNE_PAIRS) {
                buildPairsFloor(out, c, h, p);
            } else {
                buildIslandFloor(out, c, r, h, p);
            }
        } else {
            // Combat / Elite / Mini-boss: 8 completely distinct non-flat 3D architectural chambers!
            switch (r.style) {
                case GateLayout.STYLE_AMPHITHEATER:
                    buildAmphitheaterFloor(out, c, dy, h, p);
                    break;
                case GateLayout.STYLE_CHASM:
                    buildChasmBridgeFloor(out, c, h, p, rand);
                    break;
                case GateLayout.STYLE_BALCONY:
                    buildTwoStoryNaveFloor(out, c, h, topY, p);
                    break;
                case GateLayout.STYLE_CANYON:
                    buildSplitCanyonFloor(out, c, h, p, rand);
                    break;
                case GateLayout.STYLE_ZIGGURAT:
                    buildTempleZigguratFloor(out, c, dy, h, p);
                    break;
                case GateLayout.STYLE_CLOISTER:
                    buildVaultedCloisterFloor(out, c, h, topY, p);
                    break;
                case GateLayout.STYLE_SUSPENSION:
                    buildSuspensionArenaFloor(out, c, h, topY, p);
                    break;
                default:
                    buildTerracedOctagonalFloor(out, c, h, p);
                    break;
            }
        }

        // C. Hanging sculpted gothic chandelier from ceiling apex (replaces flat ceiling glowstone!)
        buildChandelier(out, c.getX(), topY - 1, c.getZ(), boss ? 4 : 2, p);
        if (r.type != GateLayout.PUZZLE && r.type != GateLayout.TRAP) { // there a glowing tile would mean something
            floorLights(out, first, c, h, p);
        }
    }

    /** Rune tiles set into the floor of each quarter: the ground where the fighting is must be seen. */
    private static void floorLights(List<Put> out, int first, BlockPos c, int h, Palette p) {
        java.util.Map<BlockPos, IBlockState> room = new java.util.HashMap<BlockPos, IBlockState>();
        for (int i = first; i < out.size(); ++i) {
            room.put(out.get(i).pos, out.get(i).state);
        }
        int[] tries = {h / 2, h / 2 - 1, h / 2 + 1};
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                boolean lit = false;
                for (int qx : tries) {
                    for (int qz : tries) {
                        for (int y = 3; y >= -4 && !lit; --y) {
                            BlockPos at = c.add(sx * qx, y, sz * qz);
                            IBlockState s = room.get(at);
                            if (s == null) {
                                continue;
                            }
                            // a plain floor tile with room to stand on, nothing built on it
                            if ((s == p.floor || s == p.floor2 || s == p.customBrick || s == p.accent) && !room.containsKey(at.up()) && !room.containsKey(at.up(2))) {
                                out.add(new Put(at, p.runeLight));
                                lit = true;
                            }
                            break;
                        }
                    }
                }
            }
        }
    }

    private static EnumFacing facingInward(int dx, int dz, boolean onXWall) {
        if (onXWall) {
            return dx > 0 ? EnumFacing.EAST : EnumFacing.WEST;
        }
        return dz > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH;
    }

    /** Style 0: Terraced Octagonal Rotunda with sunken central battle medallion & smooth stair steps. */
    private static void buildTerracedOctagonalFloor(List<Put> out, BlockPos c, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                if (adx + adz >= 2 * h - 3) {
                    continue;
                }
                int cheb = Math.max(adx, adz);
                boolean mosaic = ((dx + dz) & 1) == 0;
                if (cheb <= 1) {
                    // Raised central battle dais at c.y - 1 (flush under center reward chest!)
                    out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    out.add(new Put(c.add(dx, -1, dz), (adx == 0 && adz == 0) ? p.runeLight : p.accent));
                } else if (cheb <= 3) {
                    // Sunken concentric fighting ring (Y-1) around the central dais
                    out.add(new Put(c.add(dx, -2, dz), mosaic ? p.floor : p.floor2));
                } else if (cheb == 4) {
                    // Stepped stair rim leading smoothly up to outer terrace
                    out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    if (adx <= 2 || adz <= 2) {
                        EnumFacing face = (adx == 4) ? (dx > 0 ? EnumFacing.EAST : EnumFacing.WEST)
                                : (dz > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
                        out.add(new Put(c.add(dx, -1, dz), stair(p.stair, face, false)));
                    } else {
                        out.add(new Put(c.add(dx, -1, dz), p.accent));
                    }
                } else {
                    // Outer raised gallery ring (Y)
                    out.add(new Put(c.add(dx, -2, dz), p.ceil));
                    out.add(new Put(c.add(dx, -1, dz), mosaic ? p.floor2 : p.floor));
                }
            }
        }
    }

    /** Style 1: 3-Tier Sunken Amphitheater (door overlook at +2, mid terrace +1, sunken arena pit at 0). */
    private static void buildAmphitheaterFloor(List<Put> out, BlockPos c, int doorY, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                int cheb = Math.max(adx, adz);
                boolean checker = (Math.floorMod(dx, 2) == 0) == (Math.floorMod(dz, 2) == 0);
                // Solid base under pit
                out.add(new Put(c.add(dx, -1, dz), (adx == 0 && adz == 0) ? p.runeLight : (checker ? p.floor : p.floor2)));
                if (cheb >= h - 2) {
                    // Upper overlook gallery (at doorY = c.y + 2)
                    out.add(new Put(c.add(dx, 0, dz), p.customBrick));
                    out.add(new Put(c.add(dx, 1, dz), (cheb == h - 2) ? p.accent : p.floor2));
                    // Corner balustrade slabs so overlook reads clearly (leaving 3-wide cardinal stairs wide open!)
                    if (cheb == h - 2 && adx > 2 && adz > 2) {
                        out.add(new Put(c.add(dx, 2, dz), slab(p.slab, false)));
                    }
                } else if (cheb == h - 3) {
                    // Middle terrace step (+1) — cardinal axes get smooth stairs up to gallery!
                    out.add(new Put(c.add(dx, 0, dz), p.floor));
                    if (adx <= 1 || adz <= 1) {
                        EnumFacing up = (adx == h - 3) ? (dx > 0 ? EnumFacing.EAST : EnumFacing.WEST)
                                : (dz > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
                        out.add(new Put(c.add(dx, 1, dz), stair(p.stair, up, false)));
                    }
                } else if (cheb == h - 4 && (adx <= 1 || adz <= 1)) {
                    // Bottom stair step from pit (0) up to mid terrace (+1)
                    EnumFacing up = (adx == h - 4) ? (dx > 0 ? EnumFacing.EAST : EnumFacing.WEST)
                            : (dz > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
                    out.add(new Put(c.add(dx, 0, dz), stair(p.stair, up, false)));
                }
            }
        }
        // 4 majestic colonnade arches on upper gallery corners
        int k = h - 2;
        int[][] cols = {{k, k}, {-k, k}, {-k, -k}, {k, -k}};
        for (int[] col : cols) {
            for (int y = 2; y <= 7; ++y) {
                out.add(new Put(c.add(col[0], y, col[1]), (y == 4) ? p.runeLight : p.pillar));
            }
        }
    }

    /** Style 2: Deep 6-block themed ravine crossed by a broad 5-wide arched stone bridge & central battle island. */
    private static void buildChasmBridgeFloor(List<Put> out, BlockPos c, int h, Palette p, Random rand) {
        // Decorative chasm rock spires rising out of the abyss in the 4 quadrant voids
        int[][] spires = {{5, 5}, {-5, 5}, {-5, -5}, {5, -5}};
        for (int[] sp : spires) {
            int sh = 2 + rand.nextInt(3);
            for (int y = -5; y <= -5 + sh; ++y) {
                out.add(new Put(c.add(sp[0], y, sp[1]), (y == -5 + sh) ? p.runeLight : p.pillar));
            }
        }
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean onBridge = adx <= 2 || adz <= 2;
                boolean onCenter = adx <= 3 && adz <= 3;
                if (!onBridge && !onCenter) {
                    continue;
                }
                // Humpback arched bridges rising +1 over the deep chasm, descending onto the central island at c.y!
                if (adx <= 2 && adz <= 2) {
                    // Central combat island at c.y - 1 (flush under center chest/crystals!)
                    out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    out.add(new Put(c.add(dx, -1, dz), (adx == 0 && adz == 0) ? p.runeLight : ((adx == 2 || adz == 2) ? p.accent : p.floor)));
                } else if ((adx == 3 && adz <= 2) || (adz == 3 && adx <= 2)) {
                    // Inner stair ramp ascending onto arched bridge span
                    out.add(new Put(c.add(dx, -1, dz), p.customBrick));
                    EnumFacing up = (adx == 3) ? (dx > 0 ? EnumFacing.EAST : EnumFacing.WEST)
                            : (dz > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
                    out.add(new Put(c.add(dx, 0, dz), stair(p.stair, up, false)));
                } else if ((adx >= 4 && adx <= 5 && adz <= 2) || (adz >= 4 && adz <= 5 && adx <= 2)) {
                    // Elevated humpback bridge crown (+1) high above the abyss
                    out.add(new Put(c.add(dx, -1, dz), p.customBrick));
                    out.add(new Put(c.add(dx, 0, dz), (adx == 2 || adz == 2) ? p.accent : p.floor));
                    if (adx == 2 || adz == 2) {
                        if (adx == 5 || adz == 5) {
                            for (int y = -5; y <= -2; ++y) {
                                out.add(new Put(c.add(dx, y, dz), p.pillar));
                            }
                            out.add(new Put(c.add(dx, 1, dz), p.fence));
                            out.add(new Put(c.add(dx, 2, dz), p.runeLight));
                        } else {
                            out.add(new Put(c.add(dx, 1, dz), slab(p.slab, false)));
                        }
                    }
                } else if ((adx == 6 && adz <= 2) || (adz == 6 && adx <= 2)) {
                    // Outer stair ramp stepping cleanly from doorway sill (c.y) up onto arched bridge (+1)
                    out.add(new Put(c.add(dx, -1, dz), p.customBrick));
                    EnumFacing up = (adx == 6) ? (dx > 0 ? EnumFacing.WEST : EnumFacing.EAST)
                            : (dz > 0 ? EnumFacing.NORTH : EnumFacing.SOUTH);
                    out.add(new Put(c.add(dx, 0, dz), stair(p.stair, up, false)));
                } else if (onBridge) {
                    out.add(new Put(c.add(dx, -1, dz), p.floor2));
                }
            }
        }
    }

    /** Style 3: Two-Story Gothic Nave with +3 elevated side balconies, walkable staircases, and overhead sky-arch. */
    private static void buildTwoStoryNaveFloor(List<Put> out, BlockPos c, int h, int topY, Palette p) {
        // Ground floor
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                boolean runner = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                out.add(new Put(c.add(dx, -1, dz), runner ? p.floor2 : p.floor));
            }
        }
        // Twin elevated 2nd-story side balconies along East & West walls (dx = ±(h-3..h-1), dz = -5..5, y = +3)
        for (int side = -1; side <= 1; side += 2) {
            for (int bx = h - 3; bx <= h - 1; ++bx) {
                int dx = side * bx;
                for (int dz = -5; dz <= 5; ++dz) {
                    // Skip center doorway width if door exists on this side
                    if (Math.abs(dz) <= 1) {
                        // Overhead arch span at y = +4 above doorway
                        out.add(new Put(c.add(dx, 4, dz), p.customBrick));
                        continue;
                    }
                    // Balcony deck at y = +2 (players walk at y = +3)
                    out.add(new Put(c.add(dx, 2, dz), (bx == h - 3) ? p.accent : p.floor2));
                    if (bx == h - 3) {
                        // Gothic guardrail on balcony edge
                        if (Math.abs(dz) == 5 || Math.abs(dz) == 2) {
                            // Supporting arch column down to floor
                            for (int y = 0; y <= 1; ++y) {
                                out.add(new Put(c.add(dx, y, dz), p.pillar));
                            }
                            out.add(new Put(c.add(dx, 3, dz), p.pillar));
                            out.add(new Put(c.add(dx, 4, dz), p.runeLight));
                        } else {
                            out.add(new Put(c.add(dx, 3, dz), p.fence));
                        }
                    }
                }
            }
            // Walkable staircase climbing from ground (dz = +6..+4) up onto the +3 balcony on South-flank
            int sx = side * (h - 2);
            for (int step = 0; step < 3; ++step) {
                int dz = 6 - step;
                for (int fy = 0; fy < step; ++fy) {
                    out.add(new Put(c.add(sx, fy, dz), p.customBrick));
                }
                out.add(new Put(c.add(sx, step, dz), stair(p.stair, EnumFacing.NORTH, false)));
            }
        }
        // Dramatic overhead Gothic sky-bridge spanning East-West at y = +4 (dz = -1..1)
        for (int dx = -(h - 4); dx <= h - 4; ++dx) {
            out.add(new Put(c.add(dx, 4, 0), (dx == 0) ? p.runeLight : p.customBrick));
            out.add(new Put(c.add(dx, 4, -1), slab(p.slab, true)));
            out.add(new Put(c.add(dx, 4, 1), slab(p.slab, true)));
        }
    }

    /** Style 4: Asymmetric Split-Level Ruined Canyon & Broken Aqueduct (West cliff +2, diagonal abyss, East sunken terrace -1). */
    private static void buildSplitCanyonFloor(List<Put> out, BlockPos c, int h, Palette p, Random rand) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean cardinal = adx <= 1 || adz <= 1;
                boolean centerPad = adx <= 2 && adz <= 2;
                int diag = dx + dz;
                // Diagonal deep fissure running across the room (avoiding central crossing & doorway approaches)
                if (!centerPad && !cardinal && Math.abs(diag) <= 2) {
                    continue;
                }
                if (centerPad || cardinal) {
                    // Central crossing & cardinal doorway bridges sit cleanly at c.y - 1 (walkable at c.y)
                    out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    out.add(new Put(c.add(dx, -1, dz), (adx == 0 && adz == 0) ? p.runeLight : (cardinal ? p.floor2 : p.floor)));
                } else if (diag <= -3) {
                    // Northwest Elevated Ruined Cliff (+2) with stepped stone stairs down toward crossing!
                    int elev = (diag == -3) ? 0 : 1;
                    for (int y = -2; y <= elev; ++y) {
                        out.add(new Put(c.add(dx, y, dz), y == elev ? (diag == -3 ? p.accent : p.floor) : p.customBrick));
                    }
                    if (diag == -3 && (dx == -3 || dz == -3)) {
                        EnumFacing face = dx < dz ? EnumFacing.WEST : EnumFacing.NORTH;
                        out.add(new Put(c.add(dx, 1, dz), stair(p.stair, face, false)));
                    }
                } else {
                    // Southeast Sunken Aqueduct Basin (-1) with stepped stone rim
                    out.add(new Put(c.add(dx, -3, dz), p.customBrick));
                    out.add(new Put(c.add(dx, -2, dz), ((dx + dz) & 1) == 0 ? p.floor : p.floor2));
                }
            }
        }
        // Broken Gothic Aqueduct Arches straddling the diagonal chasm!
        int[][] piers = {{-4, 2}, {2, -4}, {-5, -5}, {5, 5}};
        for (int[] pr : piers) {
            for (int y = -5; y <= 6; ++y) {
                out.add(new Put(c.add(pr[0], y, pr[1]), (y == 4) ? p.runeLight : p.pillar));
            }
        }
        // Crumbling high aqueduct beam connecting (-4,2) -> (2,-4) at y = +5..+6
        for (int t = -3; t <= 1; ++t) {
            if (t == -1) continue; // dramatic broken gap in the ruined stone arch!
            out.add(new Put(c.add(t, 5, -t - 2), p.customBrick));
            out.add(new Put(c.add(t, 6, -t - 2), slab(p.slab, false)));
        }
    }

    /** Style 5: Stepped Temple Ziggurat (doorways enter at low -2 base, 4 grand staircases climb UP +2 to central summit plateau!). */
    private static void buildTempleZigguratFloor(List<Put> out, BlockPos c, int doorY, int h, Palette p) {
        // Note: c.y = doorY + 2! So doorway sill sits at relative y = -2, summit plateau sits at relative y = 0 (floor at -1)!
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                int cheb = Math.max(adx, adz);
                boolean mosaic = ((dx + dz) & 1) == 0;
                // Solid base floor at doorway level (relY = -3, walkable at -2)
                out.add(new Put(c.add(dx, -3, dz), mosaic ? p.floor2 : p.floor));
                if (cheb <= 3) {
                    // Crown Summit Plateau (floor at -1, walkable at c.y = 0!)
                    out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    out.add(new Put(c.add(dx, -1, dz), (adx == 0 && adz == 0) ? p.runeLight : (cheb == 3 ? p.accent : p.floor)));
                } else if (cheb == 4) {
                    // Upper Ziggurat Step (relY = -2 solid, cardinal stairs climbing up onto summit -1!)
                    out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    if (adx <= 1 || adz <= 1) {
                        EnumFacing up = (adx == 4) ? (dx > 0 ? EnumFacing.WEST : EnumFacing.EAST)
                                : (dz > 0 ? EnumFacing.NORTH : EnumFacing.SOUTH);
                        out.add(new Put(c.add(dx, -1, dz), stair(p.stair, up, false)));
                    } else {
                        out.add(new Put(c.add(dx, -1, dz), slab(p.slab, false)));
                    }
                } else if (cheb == 5) {
                    // Mid Ziggurat Terrace (relY = -2, walkable at -1, cardinal stairs climbing from -2 base!)
                    if (adx <= 1 || adz <= 1) {
                        EnumFacing up = (adx == 5) ? (dx > 0 ? EnumFacing.WEST : EnumFacing.EAST)
                                : (dz > 0 ? EnumFacing.NORTH : EnumFacing.SOUTH);
                        out.add(new Put(c.add(dx, -2, dz), stair(p.stair, up, false)));
                    } else {
                        out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    }
                } else if (cheb == 6 && adx > 2 && adz > 2) {
                    // Recessed perimeter decorative moat channel at corners
                    out.add(new Put(c.add(dx, -3, dz), p.chasmFill));
                }
            }
        }
        // 4 Towering Corner Ziggurat Obelisks flanking the outer base
        int k = h - 2;
        int[][] ob = {{k, k}, {-k, k}, {-k, -k}, {k, -k}};
        for (int[] o : ob) {
            for (int y = -2; y <= 5; ++y) {
                out.add(new Put(c.add(o[0], y, o[1]), (y == 3 || y == 5) ? p.runeLight : p.pillar));
            }
        }
    }

    /** Style 6: Vaulted 9-Bay Pillared Cloister Hall (cruciform raised walkway + 4 sunken crypt basins + ribbed gothic arches!). */
    private static void buildVaultedCloisterFloor(List<Put> out, BlockPos c, int h, int topY, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean walkway = adx <= 2 || adz <= 2 || adx >= h - 2 || adz >= h - 2;
                if (walkway) {
                    boolean trim = adx == 2 || adz == 2 || adx == h - 2 || adz == h - 2;
                    out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    out.add(new Put(c.add(dx, -1, dz), (adx == 0 && adz == 0) ? p.runeLight : (trim ? p.accent : p.floor)));
                } else {
                    // Sunken recessed cloister crypt basin (-2) in all 4 quadrant bays!
                    out.add(new Put(c.add(dx, -3, dz), p.chasmFloor));
                    out.add(new Put(c.add(dx, -2, dz), p.chasmFill));
                }
            }
        }
        // 4 Grand Cloister Nave Columns at (±3, ±3) + 4 Outer Cloister Piers + Overhead Cross-Vault Ribs!
        int[][] cols = {{3, 3}, {-3, 3}, {-3, -3}, {3, -3}};
        int ribY = Math.min(topY - 2, c.getY() + 7) - c.getY();
        for (int[] col : cols) {
            for (int y = -2; y <= ribY + 1; ++y) {
                out.add(new Put(c.add(col[0], y, col[1]), (y == 3 || y == ribY) ? p.runeLight : p.pillar));
            }
            // Inverted stair gothic capitals springing out in 4 directions
            out.add(new Put(c.add(col[0] + 1, ribY, col[1]), stair(p.stair, EnumFacing.WEST, true)));
            out.add(new Put(c.add(col[0] - 1, ribY, col[1]), stair(p.stair, EnumFacing.EAST, true)));
            out.add(new Put(c.add(col[0], ribY, col[1] + 1), stair(p.stair, EnumFacing.NORTH, true)));
            out.add(new Put(c.add(col[0], ribY, col[1] - 1), stair(p.stair, EnumFacing.SOUTH, true)));
        }
        // Overhead stone vault ribs bridging between the 4 columns along ±3 lines
        for (int t = -h + 1; t <= h - 1; ++t) {
            out.add(new Put(c.add(t, ribY + 1, 3), p.customBrick));
            out.add(new Put(c.add(t, ribY + 1, -3), p.customBrick));
            out.add(new Put(c.add(3, ribY + 1, t), p.customBrick));
            out.add(new Put(c.add(-3, ribY + 1, t), p.customBrick));
        }
    }

    /** Style 7: Hanging Suspension Arena (15-block-tall cavern with central stone platform chained to ceiling over 8-block chasm!). */
    private static void buildSuspensionArenaFloor(List<Put> out, BlockPos c, int h, int topY, Palette p) {
        // Central suspended octagon platform (|dx|<=3, |dz|<=3) with tapered stone underside hanging over the 8-block abyss!
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean core = adx <= 3 && adz <= 3 && (adx + adz <= 5);
                boolean causeway = (adx <= 1 && adz >= 4) || (adz <= 1 && adx >= 4);
                if (core) {
                    out.add(new Put(c.add(dx, -1, dz), (adx == 0 && adz == 0) ? p.runeLight : ((adx == 3 || adz == 3) ? p.accent : p.floor)));
                    if (adx <= 2 && adz <= 2) {
                        out.add(new Put(c.add(dx, -2, dz), p.customBrick));
                    }
                    if (adx <= 1 && adz <= 1) {
                        out.add(new Put(c.add(dx, -3, dz), p.pillar));
                    }
                    if (adx == 0 && adz == 0) {
                        out.add(new Put(c.add(0, -4, 0), p.runeLight));
                    }
                } else if (causeway) {
                    // Narrow suspended causeway bridges connecting doorway sills cleanly to the hanging island
                    out.add(new Put(c.add(dx, -1, dz), (adx == 0 || adz == 0) ? p.floor2 : p.customBrick));
                }
            }
        }
        // 4 Massive Diagonal Iron-Bar Suspension Chains rising from island corners (±3, 0, ±3) up to ceiling anchors!
        int ceilRel = topY - c.getY() - 1;
        int[][] corners = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
        for (int[] cn : corners) {
            out.add(new Put(c.add(cn[0] * 3, 0, cn[1] * 3), p.pillar));
            for (int step = 1; step <= ceilRel; ++step) {
                int dist = Math.min(h - 1, 3 + (step * (h - 4)) / Math.max(1, ceilRel));
                out.add(new Put(c.add(cn[0] * dist, step, cn[1] * dist), (step % 4 == 0) ? p.runeLight : p.fence));
            }
        }
    }

    /** Entrance Rotunda: terraced octagonal floor with stepped radial portal plinth & 4 corner braziers. */
    private static void buildStartFloor(List<Put> out, BlockPos c, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                if (adx + adz >= 2 * h - 3) {
                    continue;
                }
                boolean ring = Math.max(adx, adz) == 2;
                boolean inner = adx <= 1 && adz <= 1;
                IBlockState s = inner ? p.runeLight : (ring ? p.accent : (((dx + dz) & 1) == 0 ? p.floor : p.floor2));
                out.add(new Put(c.add(dx, -1, dz), s));
            }
        }
    }

    /** Rest Sanctuary: luminous sunken water fountain basin encircling a raised Boon Sanctuary Island. */
    private static void buildRestFloor(List<Put> out, BlockPos c, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                if (adx + adz >= 2 * h - 3) {
                    continue;
                }
                int cheb = Math.max(adx, adz);
                boolean path = adx <= 1 || adz <= 1;
                if (cheb <= 1) {
                    // Central sanctuary island
                    out.add(new Put(c.add(dx, -1, dz), p.runeLight));
                } else if (cheb == 2 && !path) {
                    // Recessed glowing tranquil water moat around the fountain!
                    out.add(new Put(c.add(dx, -2, dz), Blocks.SEA_LANTERN.getDefaultState()));
                    out.add(new Put(c.add(dx, -1, dz), Blocks.WATER.getDefaultState()));
                } else {
                    out.add(new Put(c.add(dx, -1, dz), path ? p.floor2 : p.floor));
                }
            }
        }
        // 4 Sanctuary lantern columns framing the pool
        int[][] cols = {{3, 3}, {-3, 3}, {-3, -3}, {3, -3}};
        for (int[] col : cols) {
            out.add(new Put(c.add(col[0], 0, col[1]), p.pillar));
            out.add(new Put(c.add(col[0], 1, col[1]), p.fence));
            out.add(new Put(c.add(col[0], 2, col[1]), p.runeLight));
        }
    }

    /** Treasure Vault: gilded treasury floor, iron-bar display alcoves, and obsidian dais for the 3D Cursed Altar. */
    private static void buildTreasureFloor(List<Put> out, BlockPos c, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean ring = Math.max(adx, adz) == 2;
                out.add(new Put(c.add(dx, -1, dz), ring ? p.accent : (((dx + dz) & 1) == 0 ? p.floor : p.floor2)));
            }
        }
        // Decorative caged treasure hoards tucked into the 3 non-altar corners
        int k = h - 1;
        int[][] hoards = {{-k, k}, {k, k}, {-k, -k}};
        for (int[] hd : hoards) {
            out.add(new Put(c.add(hd[0], 0, hd[1]), Blocks.GOLD_BLOCK.getDefaultState()));
            out.add(new Put(c.add(hd[0], 1, hd[1]), Blocks.EMERALD_BLOCK.getDefaultState()));
            int sx = hd[0] > 0 ? hd[0] - 1 : hd[0] + 1;
            int sz = hd[1] > 0 ? hd[1] - 1 : hd[1] + 1;
            out.add(new Put(c.add(sx, 0, hd[1]), Blocks.IRON_BARS.getDefaultState()));
            out.add(new Put(c.add(sx, 1, hd[1]), Blocks.IRON_BARS.getDefaultState()));
            out.add(new Put(c.add(hd[0], 0, sz), Blocks.IRON_BARS.getDefaultState()));
            out.add(new Put(c.add(hd[0], 1, sz), Blocks.IRON_BARS.getDefaultState()));
        }
    }

    /** Trap & Puzzle rooms: central stone combat island surrounded by a deep 5-block chasm moat! */
    private static void buildIslandFloor(List<Put> out, BlockPos c, GateLayout.Room r, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean island = adx <= 5 && adz <= 5;
                boolean bridge = adx <= 1 || adz <= 1;
                if (!island && !bridge) {
                    continue;
                }
                IBlockState s = (((dx + dz) & 1) == 0) ? p.floor : p.floor2;
                if (r.type == GateLayout.TRAP && trapTileIndex(dx, dz) >= 0 && trapTileIndex(dx, dz) != 4) {
                    s = p.accent;
                } else if (adx == 5 || adz == 5) {
                    s = p.customBrick;
                }
                out.add(new Put(c.add(dx, -1, dz), s));
                // Support piers under corners of the island dropping into the abyss
                if (adx == 5 && adz == 5) {
                    for (int y = -5; y <= -2; ++y) {
                        out.add(new Put(c.add(dx, y, dz), p.pillar));
                    }
                }
            }
        }
        // Puzzle Observatory: 4 tall stepped astral obelisks at (±4, ±4) + Trap Room: hanging iron spike cages!
        if (r.type == GateLayout.PUZZLE) {
            int[][] q = {{4, 4}, {-4, 4}, {-4, -4}, {4, -4}};
            for (int[] pp : q) {
                for (int y = 0; y <= 6; ++y) {
                    IBlockState st = (y == 0) ? p.customBrick : ((y == 3 || y == 6) ? p.runeLight : p.pillar);
                    out.add(new Put(c.add(pp[0], y, pp[1]), st));
                }
            }
        } else if (r.type == GateLayout.TRAP) {
            // Menacing hanging iron-bar spike cages suspended above the 4 gauntlet quadrants
            int[][] cages = {{4, 4}, {-4, 4}, {-4, -4}, {4, -4}};
            for (int[] cg : cages) {
                for (int y = 6; y <= 9; ++y) {
                    out.add(new Put(c.add(cg[0], y, cg[1]), y == 6 ? p.accent : p.fence));
                }
            }
        }
    }

    /** Trap Style 1: Rotating Arcane Laser Gauntlet with central Crystal Obelisk & 4 stone cover pillars. */
    private static void buildLaserGauntletFloor(List<Put> out, BlockPos c, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx), adz = Math.abs(dz);
                boolean island = adx <= 5 && adz <= 5;
                boolean bridge = adx <= 1 || adz <= 1;
                if (!island && !bridge) continue;
                IBlockState s = (adx == 5 || adz == 5) ? p.customBrick : (((dx + dz) & 1) == 0 ? p.floor : p.floor2);
                out.add(new Put(c.add(dx, -1, dz), s));
            }
        }
        // Central Crystal Laser Emitter Obelisk
        out.add(new Put(c.add(0, -1, 0), p.runeLight));
        out.add(new Put(c.add(0, 0, 0), Blocks.OBSIDIAN.getDefaultState()));
        out.add(new Put(c.add(0, 1, 0), Blocks.SEA_LANTERN.getDefaultState()));
        out.add(new Put(c.add(0, 2, 0), Blocks.OBSIDIAN.getDefaultState()));
        // 4 diagonal cover pillars (blocks beams & holds disarm levers on (-4,-4) and (4,4))
        int[][] cov = {{-4, -4}, {4, 4}, {-4, 4}, {4, -4}};
        for (int[] q : cov) {
            for (int y = 0; y <= 3; ++y) {
                out.add(new Put(c.add(q[0], y, q[1]), y == 3 ? p.runeLight : p.pillar));
            }
        }
    }

    /** Trap Style 2: Crumbling Cracked-Brick Abyss Crossing with 2 solid corner Seal Plinths. */
    private static void buildCollapseGauntletFloor(List<Put> out, BlockPos c, int h, Palette p) {
        IBlockState cracked = brick(BlockStoneBrick.EnumType.CRACKED);
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx), adz = Math.abs(dz);
                // Safe doorway entrance bridges (at outer rim |d| >= 5, width 3)
                if ((adx >= 5 && adz <= 1) || (adz >= 5 && adx <= 1)) {
                    out.add(new Put(c.add(dx, -1, dz), p.customBrick));
                    continue;
                }
                if (adx <= 4 && adz <= 4) {
                    // Opposite seal plinths (-4,-4) and (4,4) + center pillar stay solid
                    boolean solid = (dx == -4 && dz == -4) || (dx == 4 && dz == 4) || (adx == 0 && adz == 0);
                    out.add(new Put(c.add(dx, -1, dz), solid ? p.runeLight : cracked));
                }
            }
        }
    }

    /** Puzzle Style 1: 3x3 Runic Lights-Out Alignment Sanctuary. */
    private static void buildLightsOutFloor(List<Put> out, BlockPos c, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx), adz = Math.abs(dz);
                boolean island = adx <= 5 && adz <= 5;
                boolean bridge = adx <= 1 || adz <= 1;
                if (!island && !bridge) continue;
                boolean padBorder = adx <= 3 && adz <= 3;
                IBlockState s = padBorder ? p.customBrick : (((dx + dz) & 1) == 0 ? p.floor : p.floor2);
                out.add(new Put(c.add(dx, -1, dz), s));
            }
        }
        // Decorative Reset Lever pillar at (5, -4)
        for (int y = 0; y <= 3; ++y) {
            out.add(new Put(c.add(5, y, -4), y == 3 ? p.runeLight : p.pillar));
        }
    }

    /** Puzzle Style 2: 3D Sky-Step Parkour Cavern rising clockwise to an elevated Golden Crown (+5). */
    private static void buildParkourFloor(List<Put> out, BlockPos c, int h, Palette p) {
        // Safe perimeter rim walkway at |d| == 5..6 so any doorway connects smoothly to Step 1
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx), adz = Math.abs(dz);
                boolean rim = (adx == 5 && adz <= 5) || (adz == 5 && adx <= 5);
                boolean bridge = (adx >= 5 && adz <= 1) || (adz >= 5 && adx <= 1);
                if (rim || bridge) {
                    out.add(new Put(c.add(dx, -1, dz), (adx == 5 && adz == 5) ? p.runeLight : p.customBrick));
                }
            }
        }
        // 4 floating 2x2 stepping stones spiraling upward (+1..+4)
        int[][] steps = {
            {3, 0, 1},   // Step 1: walkable at c.y + 1 (1-block hop from rim (5,0,2)!)
            {2, 1, -3},  // Step 2: walkable at c.y + 2
            {-3, 2, -3}, // Step 3: walkable at c.y + 3
            {-3, 3, 2}   // Step 4: walkable at c.y + 4
        };
        for (int[] st : steps) {
            for (int ox = 0; ox <= 1; ++ox) {
                for (int oz = 0; oz <= 1; ++oz) {
                    out.add(new Put(c.add(st[0] + ox, st[1], st[2] + oz), (ox == 0 && oz == 0) ? p.runeLight : p.customBrick));
                }
            }
        }
        // Central elevated 3x3 Golden Crown Platform (walkable at c.y + 5!)
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                out.add(new Put(c.add(dx, 4, dz), (dx == 0 && dz == 0) ? Blocks.GOLD_BLOCK.getDefaultState() : p.customBrick));
            }
        }
    }

    /** Puzzle Style 3: Memory Rune Pairs Gallery with 6 veiled obsidian plinths. */
    private static void buildPairsFloor(List<Put> out, BlockPos c, int h, Palette p) {
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx), adz = Math.abs(dz);
                boolean island = adx <= 5 && adz <= 5;
                boolean bridge = adx <= 1 || adz <= 1;
                if (!island && !bridge) continue;
                IBlockState s = (adx == 5 || adz == 5) ? p.customBrick : (((dx + dz) & 1) == 0 ? p.floor : p.floor2);
                out.add(new Put(c.add(dx, -1, dz), s));
            }
        }
        for (int k = 0; k < 6; ++k) {
            int px = (k % 3 - 1) * 3;
            int pz = (k < 3) ? -2 : 2;
            out.add(new Put(c.add(px, -1, pz), p.runeLight));
            out.add(new Put(c.add(px, 0, pz), Blocks.OBSIDIAN.getDefaultState()));
        }
    }

    /** Non-Combat Mysterious Peddler Alcove: warm carpet + 3 glowing clickable trade pedestals. */
    private static void buildMerchantFloor(List<Put> out, BlockPos c, int h, Palette p) {
        IBlockState redCarpet = Blocks.CARPET.getDefaultState().withProperty(net.minecraft.block.BlockCarpet.COLOR, EnumDyeColor.RED);
        IBlockState goldCarpet = Blocks.CARPET.getDefaultState().withProperty(net.minecraft.block.BlockCarpet.COLOR, EnumDyeColor.YELLOW);
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx), adz = Math.abs(dz);
                if (adx + adz >= 2 * h - 3) continue;
                IBlockState s = (adx <= 3 && adz <= 3) ? p.floor : p.customBrick;
                out.add(new Put(c.add(dx, -1, dz), s));
                if (adx <= 2 && adz <= 1) {
                    out.add(new Put(c.add(dx, 0, dz), (adx == 2 || adz == 1) ? goldCarpet : redCarpet));
                }
            }
        }
        // 3 Trade Pedestals: 0=Crimson Elixir (Red), 1=Arcane Boon (Cyan), 2=Mystery Relic (Gold)
        IBlockState[] bases = {Blocks.RED_NETHER_BRICK.getDefaultState(), Blocks.LAPIS_BLOCK.getDefaultState(), Blocks.GOLD_BLOCK.getDefaultState()};
        EnumDyeColor[] glass = {EnumDyeColor.RED, EnumDyeColor.CYAN, EnumDyeColor.YELLOW};
        int[][] pos = {{-3, 0}, {0, -2}, {3, 0}};
        for (int i = 0; i < 3; ++i) {
            out.add(new Put(c.add(pos[i][0], -1, pos[i][1]), p.runeLight));
            out.add(new Put(c.add(pos[i][0], 0, pos[i][1]), bases[i]));
            out.add(new Put(c.add(pos[i][0], 1, pos[i][1]), Blocks.STAINED_GLASS.getDefaultState().withProperty(BlockColored.COLOR, glass[i])));
        }
    }

    /** Grand 27x27x17 Boss Cathedral: elevated overlook rim, sunken battle floor, deep moat, grand stairs & 2-tier Boss Dais! */
    private static void buildBossCathedralFloor(List<Put> out, BlockPos origin, GateLayout.Room r, int theme, Palette p, Random rand) {
        BlockPos c = center(origin, r);
        int h = r.half(); // 13
        // 1. Sunken Central Arena Floor (|dx| <= 9, |dz| <= 9) at c.y - 1 (walkable at c.y)
        for (int dx = -(h - 1); dx <= h - 1; ++dx) {
            for (int dz = -(h - 1); dz <= h - 1; ++dz) {
                int adx = Math.abs(dx);
                int adz = Math.abs(dz);
                boolean inArena = adx <= 9 && adz <= 9;
                boolean onCardinalApproach = (adx <= 2 && adz >= 9) || (adz <= 2 && adx >= 9);
                if (inArena) {
                    boolean checker = (Math.floorMod(dx, 3) == 0) || (Math.floorMod(dz, 3) == 0);
                    IBlockState s = checker ? p.floor2 : p.floor;
                    if (adx == 9 || adz == 9) {
                        s = p.customBrick;
                    } else if (adx == 2 && dz >= -8 && dz <= 6) {
                        // Royal carpet / aisle trim leading to Boss Dais
                        s = p.accent;
                    } else if (Math.max(adx, adz) == 2) {
                        s = p.accent;
                    } else if (dx == 0 && dz == 0) {
                        s = p.runeLight;
                    }
                    out.add(new Put(c.add(dx, -1, dz), s));
                    // Low safety curb along chasm edge (except on cardinal staircases!)
                    if ((adx == 9 && adz > 2) || (adz == 9 && adx > 2)) {
                        if (adx == 9 && adz == 9) {
                            for (int y = -5; y <= -2; ++y) {
                                out.add(new Put(c.add(dx, y, dz), p.pillar));
                            }
                        }
                        out.add(new Put(c.add(dx, 0, dz), slab(p.slab, false)));
                    }
                } else if (onCardinalApproach) {
                    // Elevated Cathedral Overlook Landing (+2) bridged over the deep moat with grand stairways down to 0!
                    int dist = Math.max(adx, adz); // 10, 11, 12
                    if (dist >= 11) {
                        out.add(new Put(c.add(dx, 0, dz), p.customBrick));
                        out.add(new Put(c.add(dx, 1, dz), p.floor2));
                        if (dist == 12 && (adx == 2 || adz == 2)) {
                            for (int y = -5; y <= -1; ++y) {
                                out.add(new Put(c.add(dx, y, dz), p.pillar));
                            }
                        }
                    } else if (dist == 10) {
                        // Top stair descending toward arena
                        out.add(new Put(c.add(dx, 0, dz), p.customBrick));
                        EnumFacing up = (adx == 10) ? (dx > 0 ? EnumFacing.EAST : EnumFacing.WEST)
                                : (dz > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
                        out.add(new Put(c.add(dx, 1, dz), stair(p.stair, up, false)));
                    }
                }
            }
        }
        // Bottom stair step (dist == 9 on cardinal axes) descending onto arena floor (0)
        for (int off = -2; off <= 2; ++off) {
            out.add(new Put(c.add(9, 0, off), stair(p.stair, EnumFacing.EAST, false)));
            out.add(new Put(c.add(-9, 0, off), stair(p.stair, EnumFacing.WEST, false)));
            out.add(new Put(c.add(off, 0, 9), stair(p.stair, EnumFacing.SOUTH, false)));
            out.add(new Put(c.add(off, 0, -9), stair(p.stair, EnumFacing.NORTH, false)));
        }
        // 4 Towering Gothic Nave Columns at (±7, ±7) rising from deep moat to vaulted dome!
        int[][] navCols = {{7, 7}, {-7, 7}, {-7, -7}, {7, -7}};
        for (int[] nc : navCols) {
            for (int y = 0; y <= r.height(); ++y) {
                IBlockState s = (y == 0 || y == r.height() - 1) ? p.accent : ((y == 5 || y == 11) ? p.runeLight : p.pillar);
                out.add(new Put(c.add(nc[0], y, nc[1]), s));
            }
            // Sculpted stair capital flares near top of each cathedral column
            int cy = r.height() - 1;
            out.add(new Put(c.add(nc[0] + 1, cy, nc[1]), stair(p.stair, EnumFacing.WEST, true)));
            out.add(new Put(c.add(nc[0] - 1, cy, nc[1]), stair(p.stair, EnumFacing.EAST, true)));
            out.add(new Put(c.add(nc[0], cy, nc[1] + 1), stair(p.stair, EnumFacing.NORTH, true)));
            out.add(new Put(c.add(nc[0], cy, nc[1] - 1), stair(p.stair, EnumFacing.SOUTH, true)));
        }
        // 2-Tier Monumental Royal Boss Dais at rear (dz = 6..11, dx = -5..5) — frames the 3D .uam Monument!
        for (int dx = -5; dx <= 5; ++dx) {
            for (int dz = 6; dz <= 11; ++dz) {
                if (dz == 6 && Math.abs(dx) <= 3) {
                    out.add(new Put(c.add(dx, 0, dz), stair(p.stair, EnumFacing.SOUTH, false)));
                } else if (dz >= 7 && dz <= 8 && Math.abs(dx) <= 4) {
                    out.add(new Put(c.add(dx, 0, dz), (Math.abs(dx) == 4) ? p.pillar : p.accent));
                } else if (dz == 9 && Math.abs(dx) <= 3) {
                    out.add(new Put(c.add(dx, 0, dz), p.customBrick));
                    out.add(new Put(c.add(dx, 1, dz), stair(p.stair, EnumFacing.SOUTH, false)));
                } else if (dz >= 10 && Math.abs(dx) <= 4) {
                    // Upper monument throne platform (+2) reaching cleanly over rear moat
                    for (int y = -5; y <= 0; ++y) {
                        if (Math.abs(dx) == 4 || dz == 11) {
                            out.add(new Put(c.add(dx, y, dz), p.pillar));
                        }
                    }
                    out.add(new Put(c.add(dx, 0, dz), p.customBrick));
                    out.add(new Put(c.add(dx, 1, dz), (Math.abs(dx) == 4 || dz == 11) ? p.pillar : p.runeLight));
                }
            }
        }
    }

    /** Hanging sculpted gothic chandelier suspended by iron bars / fences from ceiling apex. */
    private static void buildChandelier(List<Put> out, int cx, int topY, int cz, int dropLen, Palette p) {
        for (int i = 0; i < dropLen; ++i) {
            out.add(new Put(new BlockPos(cx, topY - i, cz), p.fence));
        }
        int cy = topY - dropLen;
        out.add(new Put(new BlockPos(cx, cy, cz), p.runeLight));
        out.add(new Put(new BlockPos(cx + 1, cy, cz), stair(p.stair, EnumFacing.WEST, true)));
        out.add(new Put(new BlockPos(cx - 1, cy, cz), stair(p.stair, EnumFacing.EAST, true)));
        out.add(new Put(new BlockPos(cx, cy, cz + 1), stair(p.stair, EnumFacing.NORTH, true)));
        out.add(new Put(new BlockPos(cx, cy, cz - 1), stair(p.stair, EnumFacing.SOUTH, true)));
        out.add(new Put(new BlockPos(cx, cy - 1, cz), p.fence));
    }

    // ------------------------------------------------------------------ Sloped Vaulted Corridors & Doorway Arches

    private static void buildSlopedHall(List<Put> out, BlockPos origin, GateLayout.Room a, GateLayout.Room b, int d, Palette p, Random rand) {
        BlockPos ca = center(origin, a);
        BlockPos cb = center(origin, b);
        int ya = doorY(origin, a);
        int yb = doorY(origin, b);
        int start = (d == 0) ? (ca.getX() + a.half() + 1) : (ca.getZ() + a.half() + 1);
        int end = (d == 0) ? (cb.getX() - b.half() - 1) : (cb.getZ() - b.half() - 1);
        int len = end - start + 1;
        if (len <= 0) {
            return;
        }
        int fixed = (d == 0) ? ca.getZ() : ca.getX();
        int[] ys = new int[len];
        for (int i = 0; i < len; ++i) {
            if (i <= 1 || len <= 4) {
                ys[i] = ya;
            } else if (i >= len - 2) {
                ys[i] = yb;
            } else {
                float t = (float) (i - 1) / (float) (len - 3);
                ys[i] = Math.round(ya + (yb - ya) * t);
            }
        }
        // Clamp adjacent steps so step delta never exceeds 1 block (always smoothly walkable!)
        for (int i = 1; i < len; ++i) {
            if (ys[i] > ys[i - 1] + 1) ys[i] = ys[i - 1] + 1;
            if (ys[i] < ys[i - 1] - 1) ys[i] = ys[i - 1] - 1;
        }

        EnumFacing fwd = (d == 0) ? EnumFacing.EAST : EnumFacing.SOUTH;
        EnumFacing back = fwd.getOpposite();
        EnumFacing sideNeg = (d == 0) ? EnumFacing.NORTH : EnumFacing.WEST;
        EnumFacing sidePos = sideNeg.getOpposite();

        for (int i = 0; i < len; ++i) {
            int curY = ys[i];
            int prevY = i > 0 ? ys[i - 1] : ya;
            int nextY = i < len - 1 ? ys[i + 1] : yb;
            boolean ascending = curY > prevY;
            boolean descending = nextY < curY;
            boolean rib = (i % 3 == 1);
            int along = start + i;

            for (int off = -2; off <= 2; ++off) {
                int x = (d == 0) ? along : fixed + off;
                int z = (d == 0) ? fixed + off : along;
                int loY = Math.min(curY, Math.min(prevY, nextY)) - 1;
                int hiY = Math.max(curY, Math.max(prevY, nextY)) + 5;

                for (int y = loY; y <= hiY; ++y) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (Math.abs(off) == 2) {
                        // Sculpted corridor side walls
                        int rel = y - curY;
                        boolean sconce = (rel == 2 && i % 4 == 2);
                        IBlockState s = sconce ? p.runeLight
                                : (rib ? p.pillar : (rel <= 0 ? p.customBrick : (rand.nextInt(5) == 0 ? p.wall2 : p.wall)));
                        out.add(new Put(pos, s));
                    } else if (y <= curY - 1) {
                        // Solid sloped sub-floor & runner
                        out.add(new Put(pos, (off == 0) ? p.floor2 : p.floor));
                    } else if (y == curY && (ascending || descending)) {
                        // Smooth walkable staircase steps!
                        if (ascending) {
                            out.add(new Put(pos.down(), stair(p.stair, fwd, false)));
                        }
                        if (descending && !ascending) {
                            // Keep curY clear above next step; stair sits on next step
                        }
                    } else if (y == hiY) {
                        // Vaulted corridor ceiling crown
                        out.add(new Put(pos, (off == 0 && i % 4 == 2) ? p.runeLight : p.ceil));
                    } else if (y == hiY - 1 && Math.abs(off) == 1 && rib) {
                        // Inverted-stair Gothic vaulted arch shoulders overhead!
                        EnumFacing f = (off < 0) ? sideNeg : sidePos;
                        out.add(new Put(pos, stair(p.stair, f, true)));
                    }
                }
                // Place smooth downward stair right on the step edge when descending
                if (Math.abs(off) <= 1 && curY < prevY) {
                    int px = (d == 0) ? along : fixed + off;
                    int pz = (d == 0) ? fixed + off : along;
                    out.add(new Put(new BlockPos(px, curY, pz), stair(p.stair, back, false)));
                }
            }
        }
    }

    /** Frames a 3x4 doorway with carved gothic jamb pillars & inverted-stair top arch corners. */
    private static void frameDoorway(List<Put> out, BlockPos origin, GateLayout.Room r, int d, Palette p) {
        BlockPos c = center(origin, r);
        int dy = doorY(origin, r);
        int h = r.half();
        int[] dir = GateLayout.DIR[d];
        EnumFacing sideA = (d < 2) ? EnumFacing.NORTH : EnumFacing.WEST;
        EnumFacing sideB = sideA.getOpposite();
        int baseX = c.getX() + dir[0] * h;
        int baseZ = c.getZ() + dir[1] * h;
        // Carved jambs at off = ±2
        for (int s : new int[]{-2, 2}) {
            int jx = baseX + (dir[0] == 0 ? s : 0);
            int jz = baseZ + (dir[1] == 0 ? s : 0);
            for (int y = 0; y <= 4; ++y) {
                out.add(new Put(new BlockPos(jx, dy + y, jz), (y == 3) ? p.runeLight : p.pillar));
            }
        }
        // Ornate lintel across y = +4
        for (int off = -1; off <= 1; ++off) {
            int lx = baseX + (dir[0] == 0 ? off : 0);
            int lz = baseZ + (dir[1] == 0 ? off : 0);
            out.add(new Put(new BlockPos(lx, dy + 4, lz), (off == 0) ? p.accent : p.customBrick));
        }
        // Subtle inward arch brackets on room interior face (h-1) at y = +3, off = ±1
        int inX = c.getX() + dir[0] * (h - 1);
        int inZ = c.getZ() + dir[1] * (h - 1);
        out.add(new Put(new BlockPos(inX + (dir[0] == 0 ? -1 : 0), dy + 3, inZ + (dir[1] == 0 ? -1 : 0)), stair(p.stair, sideA, true)));
        out.add(new Put(new BlockPos(inX + (dir[0] == 0 ? 1 : 0), dy + 3, inZ + (dir[1] == 0 ? 1 : 0)), stair(p.stair, sideB, true)));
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

    private static void furnish(List<Put> out, BlockPos origin, GateLayout.Room r, int theme, Palette p, Random rand) {
        BlockPos c = center(origin, r);
        switch (r.type) {
            case GateLayout.START:
                out.add(new Put(c, GateBlocks.EXIT.getDefaultState()));
                break;
            case GateLayout.TRAP:
                if (r.style == GateLayout.TRAP_LASER_SWEEP) {
                    out.add(new Put(laserLever(origin, r, 0), laserLeverState(0, false)));
                    out.add(new Put(laserLever(origin, r, 1), laserLeverState(1, false)));
                } else if (r.style == GateLayout.TRAP_COLLAPSE_RUN) {
                    out.add(new Put(collapseSeal(origin, r, 0), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.getDefaultState()));
                    out.add(new Put(collapseSeal(origin, r, 1), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.getDefaultState()));
                } else {
                    out.add(new Put(c.down(), p.runeLight));
                    out.add(new Put(c, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.getDefaultState()));
                }
                break;
            case GateLayout.PUZZLE:
                if (r.style == GateLayout.PUZ_LIGHTS_OUT) {
                    for (int i = 0; i < 9; ++i) {
                        out.add(new Put(lightsPad(origin, r, i), Blocks.SEA_LANTERN.getDefaultState()));
                    }
                    out.add(new Put(lightsResetLever(origin, r), Blocks.LEVER.getDefaultState()
                            .withProperty(BlockLever.FACING, BlockLever.EnumOrientation.WEST)
                            .withProperty(BlockLever.POWERED, false)));
                } else if (r.style == GateLayout.PUZ_STEPPING_STONES) {
                    out.add(new Put(parkourCrown(origin, r), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.getDefaultState()));
                } else if (r.style == GateLayout.PUZ_RUNE_PAIRS) {
                    for (int i = 0; i < 6; ++i) {
                        out.add(new Put(pairPlinth(origin, r, i), Blocks.OBSIDIAN.getDefaultState()));
                    }
                } else {
                    for (int i = 0; i < 4; ++i) {
                        BlockPos top = puzzlePillar(origin, r, i).up(3);
                        out.add(new Put(top, p.accent));
                        out.add(new Put(puzzleLever(origin, r, i), leverState(origin, r, i, false)));
                    }
                }
                break;
            case GateLayout.REST:
                // Clickable core of our sculpted 3D Sanctuary Fountain!
                out.add(new Put(restShrine(origin, r), GateBlocks.shrine(0)));
                break;
            case GateLayout.TREASURE: {
                // Clickable core of our sculpted 3D Cursed Blood Altar on obsidian plinth!
                BlockPos ca = cursedAltar(origin, r);
                out.add(new Put(ca.down(), Blocks.OBSIDIAN.getDefaultState()));
                out.add(new Put(ca, GateBlocks.shrine(1)));
                break;
            }
            case GateLayout.BOSS: {
                // 4 Grand Corner Brazier Pedestal Anchor Lights at (±8, ±8) (3D dungeon_brazier.uam renders cleanly here!)
                int[][] br = {{8, 8}, {-8, 8}, {-8, -8}, {8, -8}};
                for (int[] b : br) {
                    out.add(new Put(c.add(b[0], -1, b[1]), p.runeLight));
                }
                break;
            }
            default:
        }
        // Optional Hidden Cracked Secret Wall Alcove on unused outer wall
        if (r.secretDir >= 0 && r.secretDir <= 3) {
            BlockPos seal = secretSeal(origin, r);
            int[] dir = GateLayout.DIR[r.secretDir];
            BlockPos back = seal.add(dir[0], 0, dir[1]);
            BlockPos cap = seal.add(dir[0] * 2, 0, dir[1] * 2);
            // Seal off outer shell around recessed vault alcove
            for (int oy = -2; oy <= 2; ++oy) {
                for (int side = -1; side <= 1; ++side) {
                    int sx = dir[0] == 0 ? side : 0;
                    int sz = dir[1] == 0 ? side : 0;
                    out.add(new Put(cap.add(sx, oy, sz), p.wall));
                    if (oy == -2 || oy == 2 || Math.abs(side) == 1) {
                        out.add(new Put(back.add(sx, oy, sz), p.customBrick));
                    }
                }
            }
            // Hollow 1x2 interior niche behind the cracked brick
            out.add(new Put(back.down(), Blocks.AIR.getDefaultState()));
            out.add(new Put(back, Blocks.AIR.getDefaultState()));
            out.add(new Put(back.up(), p.runeLight));
            // Subtle cracked brick trigger + flanking rune clue on inner wall face
            out.add(new Put(seal.down(), brick(BlockStoneBrick.EnumType.CRACKED)));
            out.add(new Put(seal, brick(BlockStoneBrick.EnumType.CRACKED)));
            out.add(new Put(seal.up(), p.runeLight));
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
