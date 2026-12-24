package com.imba.undyingarcana;

import java.util.Random;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockStone;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The places of the story: the king's vault, the midwife's house, and the graves Nell digs. */
@SideOnly(Side.CLIENT)
final class StoryPlaces {
    static final int WINTER = 0, MORNING = 1, FAMILY = 2;
    static final int FIRE = 0xFFA850, CANDLE = 0xFFC878, NIGHT = 0x6A8CD8, SUN = 0xFFDCA0;
    /** Where the candles of the vault stand, and the ground in front of its door. */
    static final double CANDLES = 5.0, DOOR = 6.7;
    /** The beds along the walls of the midwife's house, right and forward; the head is at the wall. */
    static final double[][] BEDS = {{-3.55, -2.75}, {3.55, -2.75}, {-3.55, -1.0}, {3.55, -1.0}, {-3.55, 0.75}, {3.55, 0.75}, {-3.55, 2.5}, {3.55, 2.5}};

    private StoryPlaces() {
    }

    // ------------------------------------------------------------------------------------------ the vault

    /** A round vault open to the sky, with ten places and a candle behind each. Lamps 0 to 9 are the candles; the tenth never burned. */
    static StorySet vault() {
        return vault(false);
    }

    /** After: the candles have gone out, and nobody lies there any more. */
    static StorySet vault(boolean after) {
        return vault(after, -1);
    }

    /** As it stands today: the mark of a keeper above each candle, and those burn whose breath this player took. */
    static StorySet room(int breaths, boolean gone, boolean lamp, boolean gold, boolean star) {
        StorySet s = vault(true, breaths);
        if (star) {
            star(s);
        }
        chair(s, StoryRoom.CHAIR[0], StoryRoom.CHAIR[1], StoryRoom.CHAIR_YAW);
        // somebody left a light at the door
        s.from(1.7, 0.0, 8.1, 0.0, 0.0, 0.0);
        lantern(s, 0.0, 0.0, 0.0, 0.0);
        s.lamp(1.6, 0.6, 7.8, 5.0f, FIRE, 0.75f, 0.0f);
        if (lamp) {
            s.from(StoryRoom.CHAIR[0], 0.48, StoryRoom.CHAIR[1], StoryRoom.CHAIR_YAW, 0.0, 0.0);
            lantern(s, 0.0, 0.0, 0.06, 0.0, gold);
        }
        if (lamp || !gone) {
            // her lantern
            s.lamp(StoryRoom.CHAIR[0] + 0.3, 0.8, StoryRoom.CHAIR[1] + 0.4, lamp && gold ? 6.5f : 4.5f, lamp && gold ? 0xFFD870 : FIRE, lamp && gold ? 0.9f : 0.62f, 0.0f);
        }
        return s;
    }

    /** Where the light of the star is: right, up, forward. */
    static final double[] STAR = {0.0, 0.6, 0.0};

    /** What fell from the sky when the lender went down: a black stone, burst open, with a cold light inside. */
    private static void star(StorySet s) {
        double[][] shell = {{-0.17, 0.0, -0.02, 20.0, 14.0, 0.15, 0.21}, {0.16, 0.0, 0.05, -35.0, -16.0, 0.13, 0.26}, {0.0, 0.0, -0.18, 70.0, 12.0, 0.14, 0.17}, {0.03, 0.0, 0.19, 110.0, -20.0, 0.12, 0.14}};
        for (double[] p : shell) {
            s.from(p[0], 0.42, p[2], p[3], 0.0, p[4]);
            s.box("obsidian", 0xFFFFFF, -p[5], -0.02, -p[5] * 0.8, p[5], p[6], p[5] * 0.8);
            s.box("obsidian", 0xD0C8E0, -p[5] * 0.6, p[6], -p[5] * 0.5, p[5] * 0.5, p[6] + 0.07, p[5] * 0.4);
        }
        for (int i = 0; i < 3; ++i) {
            s.from(STAR[0], STAR[1], STAR[2], i * 60.0, 45.0, 35.0);
            s.bright("wool_colored_white", i == 0 ? 0xF4EEFF : StoryVision.GLOW[10], -0.07, -0.07, -0.07, 0.07, 0.07, 0.07);
        }
        // splinters, and the scorch around it
        double[][] bits = {{-0.36, 0.3, 0.05}, {0.34, -0.42, 0.04}, {-0.28, -0.55, 0.035}, {0.2, 0.62, 0.045}};
        for (double[] b : bits) {
            s.from(b[0], 0.42, b[1], b[0] * 300.0, 0.0, 0.0);
            s.box("obsidian", 0xFFFFFF, -b[2], 0.0, -b[2], b[2], b[2] * 1.5, b[2]);
        }
        s.from(0.0, 0.42, 0.0, 12.0, 0.0, 0.0);
        s.box("coal_block", 0x90889A, -0.38, 0.0, -0.36, 0.38, 0.004, 0.36);
        s.lamp(0.0, 1.0, 0.0, 4.0f, StoryVision.GLOW[10], 0.45f, 0.25f);
    }

    /** Burning is one bit for each candle, or -1 for the night of the ritual. */
    private static StorySet vault(boolean after, int burning) {
        StorySet s = new StorySet();
        Random rnd = new Random(10L);
        s.ambient = new float[]{0.36f, 0.22f, 0.24f};
        s.low = 0x7A1A14;
        s.high = 0x1C0A1C;
        s.moon = 0xFF6B52;
        IBlockState smooth = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE_SMOOTH);
        IBlockState dark = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.DIORITE_SMOOTH);
        IBlockState carved = brick(BlockStoneBrick.EnumType.CHISELED);
        for (int r = -10; r <= 10; ++r) {
            for (int f = -10; f <= 10; ++f) {
                double d = Math.hypot(r, f);
                if (d < 8.6) {
                    s.put(r, -1, f, d < 1.6 ? dark : d < 2.6 ? smooth : d < 4.4 ? old(rnd) : d < 5.6 ? smooth : old(rnd));
                }
                if (d >= 8.3 && d < 9.5) {
                    // broken off here and there
                    int top = 5 + ((r * 7 + f * 3 & 7) < 3 ? 1 : 0);
                    for (int u = 0; u <= top; ++u) {
                        s.put(r, u, f, u == 0 || u == 4 ? carved : old(rnd));
                    }
                }
            }
        }
        for (int r = -1; r <= 1; ++r) {
            // the door, behind whoever comes in
            for (int u = 0; u < 3; ++u) {
                s.put(r, u, 9, Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.DARK_OAK));
            }
            s.put(r, 3, 9, carved);
        }
        for (int i = 0; i < 10; ++i) {
            double a = Math.PI * 2.0 * (i + 1) / 10.0, deg = Math.toDegrees(a);
            // a plinth with a candle behind each place
            double r = Math.sin(a) * CANDLES, f = Math.cos(a) * CANDLES;
            s.from(r, 0.0, f, deg, 0.0, 0.0);
            s.box("stonebrick", 0xFFFFFF, -0.34, 0.0, -0.34, 0.34, 0.14, 0.34);
            s.box("stonebrick_carved", 0xFFFFFF, -0.24, 0.14, -0.24, 0.24, 0.86, 0.24);
            s.box("stone_slab_top", 0xFFFFFF, -0.32, 0.86, -0.32, 0.32, 0.98, 0.32);
            s.box("wool_colored_white", 0xFFF2D0, -0.09, 0.98, -0.09, 0.09, 1.34, 0.09);
            s.box("wool_colored_white", 0xFFE8B8, -0.13, 0.98, -0.12, -0.02, 1.08, 0.05);
            s.box("wool_colored_black", 0x808080, -0.012, 1.34, -0.012, 0.012, 1.39, 0.012);
            s.lamp(r, 1.45, f, 5.2f, CANDLE, 0.62f, 0.8f).lit = burning < 0 ? i != 9 : (burning & 1 << i) != 0;
            // pillars between them, joined by a ring of stone
            double b = a + Math.PI / 10.0, pr = Math.sin(b) * 7.1, pf = Math.cos(b) * 7.1;
            s.from(pr, 0.0, pf, Math.toDegrees(b), 0.0, 0.0);
            s.box("stonebrick", 0xF0ECEC, -0.52, 0.0, -0.52, 0.52, 0.45, 0.52);
            s.box("quartz_block_lines", 0xB0A8AA, -0.36, 0.45, -0.36, 0.36, 4.5, 0.36);
            s.box("stonebrick", 0xF0ECEC, -0.52, 4.5, -0.52, 0.52, 5.0, 0.52);
            s.from(Math.sin(a) * 6.75, 0.0, Math.cos(a) * 6.75, deg, 0.0, 0.0);
            s.box("stonebrick_mossy", 0xF0ECEC, -2.25, 5.0, -0.42, 2.25, 5.55, 0.42);
            if (i != 9) {
                // the king's colors
                s.from(Math.sin(a) * 7.55, 0.0, Math.cos(a) * 7.55, deg, 0.0, 0.0);
                s.box("log_spruce", 0xFFFFFF, -0.75, 4.3, -0.06, 0.75, 4.42, 0.06);
                s.box("wool_colored_red", 0xD8C8C8, -0.6, 1.5, -0.03, 0.6, 4.3, 0.03);
                s.box("gold_block", 0xC8B080, -0.6, 1.4, -0.04, 0.6, 1.5, 0.04);
                if (burning < 0) {
                    s.box("gold_block", 0xE8D090, -0.2, 2.75, -0.045, 0.2, 3.15, 0.045);
                    s.box("gold_block", 0xE8D090, -0.07, 2.45, -0.045, 0.07, 3.45, 0.045);
                }
            }
            if (burning >= 0) {
                // nobody ever hung a banner for the tenth: its mark is scratched into the wall above the door
                double wall = i == 9 ? 8.49 : 7.51;
                s.from(Math.sin(a) * wall, i == 9 ? 4.42 : 2.95, Math.cos(a) * wall, deg, 0.0, 0.0);
                mark(s, i, (burning & 1 << i) != 0);
            }
            // each has a place marked on the floor
            s.from(Math.sin(a) * 3.6, 0.0, Math.cos(a) * 3.6, deg, 0.0, 0.0);
            s.box("red_nether_brick", 0xFFFFFF, -0.55, 0.0, -0.55, 0.55, 0.02, 0.55);
        }
        if (after) {
            s.from(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
            s.box("stonebrick_carved", 0xFFFFFF, -0.4, 0.0, -0.9, 0.4, 0.34, 0.9);
            s.box("quartz_block_side", 0xE8E0E0, -0.5, 0.34, -1.02, 0.5, 0.42, 1.02);
            // the sheet slid off when they carried her up again
            s.box("wool_colored_white", 0xE4E4EC, 0.3, 0.42, -0.6, 0.5, 0.44, 0.5);
            s.box("wool_colored_white", 0xE4E4EC, 0.5, 0.0, -0.55, 0.53, 0.44, 0.45);
            s.box("wool_colored_white", 0xE4E4EC, 0.5, 0.0, -0.5, 1.0, 0.03, 0.4);
        } else {
            bier(s);
            s.lamp(-0.72, 0.62, 0.74, 4.5f, FIRE, 0.7f, 0.75f);
        }
        s.lamp(0.0, 6.0, 0.0, 9.0f, 0xFF5040, 0.45f, 0.0f);
        return s;
    }

    /** The marks of the keepers, in their order: a drop, a skull, a snowflake, a flame, a crown, lightning, wind, a mirror, wings, an eye. */
    private static final String[] MARKS = {
        "....#....|...###...|...###...|..#####..|.###.###.|.##...##.|.###.###.|..#####..|...###...",
        "..#####..|.#######.|.#######.|.#..#..#.|.#..#..#.|.###.###.|..#####..|..#.#.#..|..#.#.#..",
        "....#....|.#..#..#.|..#.#.#..|...###...|#########|...###...|..#.#.#..|.#..#..#.|....#....",
        "....#....|...##....|...###...|..####.#.|.#######.|.###.###.|.##...##.|.##...##.|..##.##..",
        ".........|#...#...#|##.###.##|#########|#########|#########|.........|#########|.........",
        ".....###.|....###..|...###...|..######.|.....##..|....##...|...##....|..##.....|..#......",
        "...###...|..#...#..|......#..|#######..|.........|########.|........#|.....#..#|......##.",
        "....#....|...#.#...|..#.#.#..|.#.###.#.|#.#####.#|.#.###.#.|..#.#.#..|...#.#...|....#....",
        "...###...|..#...#..|...###...|#.......#|##..#..##|###.#.###|.#######.|..##.##..|....#....",
        "...###...|.##...##.|.#.....#.|#...#...#|#..###..#|#...#...#|.#.....#.|.##...##.|...###..."};

    /** Dull gold, or shining in the color of the breath that was in it. */
    private static void mark(StorySet s, int keeper, boolean lit) {
        if (lit) {
            sign(s, MARKS[keeper], "wool_colored_white", StoryVision.GLOW[keeper], true);
        } else {
            sign(s, MARKS[keeper], keeper == 9 ? "coal_block" : "gold_block", keeper == 9 ? 0x909090 : 0xA08850, false);
        }
    }

    /** A picture of nine by nine dots, from the top row to the lowest. */
    static void sign(StorySet s, String picture, String tex, int tint, boolean bright) {
        String[] rows = picture.split("\\|");
        double px = 0.1;
        for (int y = 0; y < 9; ++y) {
            for (int x = 0; x < 9; ++x) {
                int end = x;
                while (end < 9 && rows[y].charAt(end) == '#') {
                    ++end;
                }
                if (end == x) {
                    continue;
                }
                double r0 = (x - 4.5) * px, r1 = (end - 4.5) * px, u = (4 - y) * px - px / 2.0;
                if (bright) {
                    s.bright(tex, tint, r0, u, -0.03, r1, u + px, 0.0);
                } else {
                    s.box(tex, tint, r0, u, -0.03, r1, u + px, 0.0);
                }
                x = end;
            }
        }
    }

    /** No face, only the shape of someone not very tall under a sheet, and a lantern beside. */
    private static void bier(StorySet s) {
        s.from(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        s.box("stonebrick_carved", 0xFFFFFF, -0.4, 0.0, -0.9, 0.4, 0.34, 0.9);
        s.box("quartz_block_side", 0xE8E0E0, -0.5, 0.34, -1.02, 0.5, 0.42, 1.02);
        s.box("wool_colored_red", 0xE0D0D0, -0.51, 0.16, -0.5, 0.51, 0.425, 0.5);
        s.box("wool_colored_white", 0xFFFFFF, -0.13, 0.42, -0.86, 0.13, 0.66, -0.6);
        s.box("wool_colored_white", 0xF4F4FA, -0.27, 0.42, -0.6, 0.27, 0.61, 0.02);
        s.box("wool_colored_white", 0xECECF4, -0.19, 0.42, 0.02, 0.19, 0.56, 0.52);
        s.box("wool_colored_white", 0xF4F4FA, -0.16, 0.42, 0.52, 0.16, 0.63, 0.66);
        s.box("wool_colored_white", 0xE4E4EC, -0.34, 0.415, -0.95, 0.34, 0.435, 0.85);
        // a child's flowers
        s.box("wool_colored_lime", 0x90A070, -0.05, 0.61, -0.4, 0.03, 0.64, -0.08);
        s.box("wool_colored_pink", 0xFFFFFF, -0.09, 0.62, -0.46, 0.0, 0.69, -0.38);
        s.box("wool_colored_yellow", 0xFFFFFF, 0.0, 0.62, -0.42, 0.07, 0.68, -0.35);
        lantern(s, -0.72, 0.0, 0.74, 0.44);
    }

    static void lantern(StorySet s, double r, double u, double f, double stand) {
        lantern(s, r, u, f, stand, false);
    }

    private static void lantern(StorySet s, double r, double u, double f, double stand, boolean gold) {
        if (stand > 0.0) {
            s.box("stonebrick", 0xE0E0E0, r - 0.14, u, f - 0.14, r + 0.14, u + stand, f + 0.14);
        }
        u += stand;
        s.box("log_spruce", 0xC0B0A0, r - 0.1, u, f - 0.1, r + 0.1, u + 0.04, f + 0.1);
        s.bright(gold ? "wool_colored_yellow" : "glowstone", gold ? 0xFFC890 : 0xFFF0C0, r - 0.065, u + 0.04, f - 0.065, r + 0.065, u + 0.24, f + 0.065);
        s.box("log_spruce", 0xC0B0A0, r - 0.1, u + 0.24, f - 0.1, r + 0.1, u + 0.29, f + 0.1);
    }

    static IBlockState brick(BlockStoneBrick.EnumType t) {
        return Blocks.STONEBRICK.getDefaultState().withProperty(BlockStoneBrick.VARIANT, t);
    }

    static IBlockState old(Random rnd) {
        int k = rnd.nextInt(9);
        return brick(k == 0 ? BlockStoneBrick.EnumType.CRACKED : k < 3 ? BlockStoneBrick.EnumType.MOSSY : BlockStoneBrick.EnumType.DEFAULT);
    }

    // ------------------------------------------------------------------------------------------ the house

    /** One room with a hearth: full of sick children in winter, the same on a morning long after, or the home of somebody else. */
    static StorySet house(int kind) {
        StorySet s = new StorySet();
        Random rnd = new Random(9L);
        IBlockState floor = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, kind == FAMILY ? BlockPlanks.EnumType.OAK : BlockPlanks.EnumType.SPRUCE);
        IBlockState wall = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, kind == FAMILY ? BlockPlanks.EnumType.BIRCH : BlockPlanks.EnumType.OAK);
        IBlockState roof = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.DARK_OAK);
        IBlockState post = Blocks.LOG.getDefaultState().withProperty(net.minecraft.block.BlockOldLog.VARIANT, BlockPlanks.EnumType.SPRUCE);
        IBlockState beam = post.withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.X);
        for (int r = -5; r <= 5; ++r) {
            for (int f = -5; f <= 5; ++f) {
                boolean side = Math.abs(r) == 5, end = Math.abs(f) == 5;
                if (!side && !end) {
                    s.put(r, -1, f, floor);
                    if (f == -3 || f == 0 || f == 3) {
                        s.put(r, 4, f, beam);
                    }
                } else {
                    for (int u = 0; u < 5; ++u) {
                        boolean pole = side && end || side && (f == -3 || f == 0 || f == 3) || end && (r == -2 || r == 2);
                        s.put(r, u, f, pole ? post : u == 0 ? (rnd.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).getDefaultState() : wall);
                    }
                }
                s.put(r, 5, f, roof);
            }
        }
        // windows on both sides, two high, with bars of wood
        for (int f : new int[]{-2, -1, 1, 2}) {
            for (int r = -5; r <= 5; r += 10) {
                s.clear(r, 1, f);
                s.clear(r, 2, f);
                s.from(r, 1.0, f, 0.0, 0.0, 0.0);
                s.box("log_spruce", 0xFFFFFF, -0.08, 0.96, -0.5, 0.08, 1.06, 0.5);
                s.box("log_spruce", 0xFFFFFF, -0.08, 0.0, -0.05, 0.08, 2.0, 0.05);
                s.box("planks_spruce", 0xFFFFFF, r < 0 ? 0.3 : -0.62, -0.08, -0.5, r < 0 ? 0.62 : -0.3, 0.02, 0.5);
                if (kind == WINTER) {
                    s.box("snow", 0xD8E4FF, -0.5, 0.0, -0.5, 0.2, 0.14, 0.5);
                }
            }
        }
        // the door
        s.from(0.0, 0.0, 4.5, 0.0, 0.0, 0.0);
        s.box("planks_big_oak", 0xFFFFFF, -0.6, 0.0, -0.08, 0.6, 2.2, 0.0);
        s.box("log_spruce", 0xFFFFFF, -0.75, 0.0, -0.12, -0.6, 2.3, 0.0);
        s.box("log_spruce", 0xFFFFFF, 0.6, 0.0, -0.12, 0.75, 2.3, 0.0);
        s.box("log_spruce", 0xFFFFFF, -0.75, 2.2, -0.12, 0.75, 2.36, 0.0);
        s.box("iron_block", 0x707070, 0.35, 1.0, -0.12, 0.45, 1.1, -0.08);
        hearth(s, kind);
        shelf(s, -3.4, rnd);
        table(s, 3.4, -4.0);
        // a rug, worn through
        s.from(0.0, 0.0, 0.3, 0.0, 0.0, 0.0);
        s.box("wool_colored_brown", 0xD0B8A0, -1.5, 0.0, -1.7, 1.5, 0.02, 1.9);
        s.box("wool_colored_red", 0xB09090, -1.3, 0.0, -1.5, 1.3, 0.025, 1.7);
        for (int i = 0; i < 9; ++i) {
            // herbs drying under the beams
            int f = i < 4 ? -3 : 0;
            double r = i < 4 ? -3.6 + i * 0.55 : -4.0 + (i - 4) * 2.0;
            s.from(r, 4.0, f, i * 40.0, 0.0, i % 3 * 3.0 - 3.0);
            s.box("wool_colored_brown", 0xA09070, -0.012, -0.22, -0.012, 0.012, 0.0, 0.012);
            s.box("leaves_oak", i % 3 == 0 ? 0x9A8A4A : i % 3 == 1 ? 0x6A8A4A : 0x8A6A7A, -0.12, -0.62, -0.1, 0.12, -0.2, 0.1);
        }
        s.from(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        bed(s, kind == MORNING ? 0xA8C0E0 : kind == WINTER ? 0xB0B0C8 : 0xD0A878, kind == MORNING);
        if (kind == FAMILY) {
            s.ambient = new float[]{0.42f, 0.34f, 0.27f};
            s.low = 0xD87840;
            s.high = 0x4A4A80;
            chest(s, 3.9, 1.6);
            chest(s, -3.9, 3.3);
            chair(s, 1.7, 1.6, 215.0);
            chair(s, -1.6, 2.0, 150.0);
            chair(s, 2.4, -3.0, 20.0);
        } else {
            for (int i = 0; i < BEDS.length; ++i) {
                s.from(BEDS[i][0], 0.0, BEDS[i][1], BEDS[i][0] < 0.0 ? 90.0 : -90.0, 0.0, 0.0);
                bed(s, new int[]{0xA8A0B8, 0x90A8A0, 0xB8A890, 0xA0A0A0}[i % 4], kind == MORNING);
                if (kind == WINTER) {
                    // what each of them left behind
                    toy(s, i);
                }
            }
            boolean dawn = kind == MORNING;
            s.ambient = dawn ? new float[]{0.52f, 0.47f, 0.42f} : new float[]{0.27f, 0.29f, 0.39f};
            s.low = dawn ? 0xFFD898 : 0x3A4E7C;
            s.high = dawn ? 0x9CC4EC : 0x101830;
            s.snow = !dawn;
        }
        for (int r = -4; r <= 4; r += 8) {
            for (double f = -1.5; f < 2.0; f += 3.0) {
                s.lamp(r, 2.0, f, kind == MORNING ? 6.0f : 3.4f, kind == MORNING ? SUN : kind == FAMILY ? 0xFF9A60 : NIGHT, kind == MORNING ? (r < 0 ? 0.75f : 0.2f) : 0.5f, 0.0f);
            }
        }
        return s;
    }

    private static void hearth(StorySet s, int kind) {
        for (int u = 0; u < 5; ++u) {
            for (int r = -1; r <= 1; ++r) {
                if (r != 0 || u > 1) {
                    s.put(r, u, -4, (u == 2 ? Blocks.BRICK_BLOCK : (u + r & 1) == 0 ? Blocks.COBBLESTONE : Blocks.STONEBRICK).getDefaultState());
                }
            }
        }
        s.put(0, 0, -5, Blocks.BRICK_BLOCK.getDefaultState());
        s.put(0, 1, -5, Blocks.BRICK_BLOCK.getDefaultState());
        s.from(0.0, 0.0, -4.0, 0.0, 0.0, 0.0);
        s.box("log_spruce", 0xFFFFFF, -1.6, 2.0, 0.45, 1.6, 2.14, 0.8);
        s.box("stone_slab_top", 0xB0A8A0, -0.95, 0.0, 0.4, 0.95, 0.06, 1.0);
        s.box("coal_block", 0xFFFFFF, -0.4, 0.0, -0.35, 0.4, 0.08, 0.35);
        s.from(0.0, 0.08, -4.0, 25.0, 0.0, 0.0);
        s.box("log_oak", 0x806858, -0.35, 0.0, -0.09, 0.35, 0.16, 0.09);
        s.from(0.0, 0.1, -4.0, -40.0, 0.0, 0.0);
        s.box("log_oak", 0x705848, -0.35, 0.05, -0.08, 0.35, 0.2, 0.08);
        s.from(0.0, 0.1, -4.0, 0.0, 0.0, 0.0);
        if (kind != MORNING) {
            s.bright("fire_layer_0", 0xFFFFFF, -0.42, 0.0, 0.05, 0.42, 0.95, 0.05);
            s.bright("fire_layer_1", 0xFFFFFF, -0.36, 0.0, -0.15, 0.36, 0.8, -0.15);
            s.bright("fire_layer_1", 0xFFFFFF, 0.0, 0.0, -0.36, 0.0, 0.8, 0.36);
        }
        // a kettle on the chimney piece side and candles above
        s.from(0.0, 2.14, -3.4, 0.0, 0.0, 0.0);
        for (int i = 0; i < 3; ++i) {
            double r = i == 0 ? -1.25 : i == 1 ? -1.05 : 1.2;
            s.box("wool_colored_white", 0xFFF2D0, r - 0.05, 0.0, -0.05, r + 0.05, 0.12 + i * 0.05, 0.05);
        }
        s.box("iron_block", 0x606468, 0.2, 0.0, -0.14, 0.5, 0.22, 0.14);
        s.box("iron_block", 0x505458, 0.5, 0.1, -0.03, 0.62, 0.18, 0.03);
        s.lamp(0.0, 0.8, -3.5, kind == MORNING ? 2.0f : 6.8f, FIRE, kind == MORNING ? 0.15f : 0.95f, kind == MORNING ? 0.0f : 1.1f);
    }

    private static void shelf(StorySet s, double right, Random rnd) {
        s.from(right, 0.0, -4.5, 0.0, 0.0, 0.0);
        for (int k = 0; k < 2; ++k) {
            double u = 1.35 + k * 0.7;
            s.box("planks_big_oak", 0xFFFFFF, -0.8, u, 0.0, 0.8, u + 0.07, 0.34);
            for (double r = -0.68; r < 0.7; r += 0.22) {
                double h = 0.16 + rnd.nextInt(4) * 0.05, w = 0.05 + rnd.nextInt(3) * 0.012;
                String[] t = {"glass_green", "glass_brown", "hardened_clay", "glass_cyan", "hardened_clay_stained_white"};
                int n = rnd.nextInt(5);
                s.box(n < 2 || n == 3 ? "hardened_clay_stained_" + (n == 0 ? "green" : n == 1 ? "brown" : "cyan") : t[n], 0xFFFFFF, r - w, u + 0.07, 0.1, r + w, u + 0.07 + h, 0.1 + w * 2.0);
                s.box("log_oak", 0xFFFFFF, r - w * 0.5, u + 0.07 + h, 0.1 + w * 0.5, r + w * 0.5, u + 0.12 + h, 0.1 + w * 1.5);
            }
        }
    }

    private static void table(StorySet s, double right, double fwd) {
        s.from(right, 0.0, fwd, 0.0, 0.0, 0.0);
        s.box("planks_big_oak", 0xFFFFFF, -0.85, 0.78, -0.4, 0.85, 0.88, 0.4);
        for (int i = 0; i < 4; ++i) {
            double r = i % 2 == 0 ? -0.75 : 0.63, f = i < 2 ? -0.32 : 0.2;
            s.box("log_spruce", 0xFFFFFF, r, 0.0, f, r + 0.12, 0.78, f + 0.12);
        }
        s.box("stone", 0xFFFFFF, -0.55, 0.88, -0.12, -0.25, 1.06, 0.18);
        s.box("planks_birch", 0xFFFFFF, -0.42, 1.0, 0.0, -0.36, 1.26, 0.06);
        s.box("wool_colored_white", 0xE8DCC0, 0.05, 0.88, -0.2, 0.55, 0.9, 0.2);
        s.box("wool_colored_white", 0xFFF2D0, 0.66, 0.88, -0.2, 0.74, 1.12, -0.12);
        s.bright("glowstone", 0xFFE0A0, 0.68, 1.12, -0.18, 0.72, 1.2, -0.14);
        s.lamp(right + 0.7, 1.25, fwd - 0.05, 3.2f, CANDLE, 0.45f, 0.4f);
    }

    /** A bed with its head at the back; whoever lies in it lies on 0.42. */
    private static void bed(StorySet s, int cover, boolean open) {
        s.box("planks_spruce", 0xFFFFFF, -0.46, 0.12, -1.0, 0.46, 0.3, 1.0);
        s.box("planks_big_oak", 0xFFFFFF, -0.5, 0.0, -1.06, 0.5, 0.78, -0.97);
        s.box("planks_big_oak", 0xFFFFFF, -0.5, 0.0, 0.97, 0.5, 0.5, 1.06);
        s.box("wool_colored_white", 0xF0E8DC, -0.43, 0.3, -0.96, 0.43, 0.42, 0.96);
        s.box("wool_colored_white", 0xFFFFFF, -0.3, 0.42, -0.94, 0.3, 0.5, -0.62);
        if (open) {
            // thrown back
            s.box("wool_colored_white", cover, -0.46, 0.4, 0.42, 0.46, 0.52, 0.96);
            s.box("wool_colored_white", cover, 0.36, 0.1, 0.3, 0.5, 0.5, 0.8);
        } else {
            s.box("wool_colored_white", cover, -0.47, 0.22, -0.1, 0.47, 0.435, 0.965);
            s.box("wool_colored_white", 0xFFFFFF, -0.47, 0.3, -0.2, 0.47, 0.445, -0.1);
        }
    }

    private static void toy(StorySet s, int i) {
        switch (i % 4) {
            case 0:
                s.box("planks_birch", 0xFFFFFF, -0.12, 0.435, 0.3, 0.12, 0.54, 0.42);
                s.box("planks_birch", 0xFFFFFF, 0.08, 0.5, 0.31, 0.2, 0.66, 0.41);
                break;
            case 1:
                s.box("wool_colored_pink", 0xE0D0D0, -0.08, 0.435, 0.2, 0.08, 0.62, 0.32);
                s.box("wool_colored_yellow", 0xE8D8B0, -0.07, 0.62, 0.19, 0.07, 0.75, 0.33);
                break;
            case 2:
                s.box("wool_colored_red", 0xFFFFFF, -0.09, 0.435, 0.3, 0.09, 0.61, 0.48);
                break;
            default:
                s.box("wool_colored_blue", 0xE0E0E0, -0.2, 0.435, 0.3, 0.2, 0.47, 0.6);
        }
    }

    static void chair(StorySet s, double right, double fwd, double turn) {
        s.from(right, 0.0, fwd, turn, 0.0, 0.0);
        s.box("planks_spruce", 0xFFFFFF, -0.24, 0.42, -0.24, 0.24, 0.48, 0.24);
        s.box("planks_spruce", 0xFFFFFF, -0.24, 0.48, -0.24, 0.24, 1.0, -0.18);
        for (int i = 0; i < 4; ++i) {
            double r = i % 2 == 0 ? -0.22 : 0.16, f = i < 2 ? -0.22 : 0.16;
            s.box("log_spruce", 0xFFFFFF, r, 0.0, f, r + 0.06, 0.42, f + 0.06);
        }
    }

    static void chest(StorySet s, double right, double fwd) {
        s.from(right, 0.0, fwd, right < 0.0 ? 90.0 : -90.0, 0.0, 0.0);
        s.box("planks_big_oak", 0xFFFFFF, -0.6, 0.0, -0.3, 0.6, 0.6, 0.3);
        s.box("iron_block", 0x808080, -0.62, 0.36, -0.32, 0.62, 0.42, 0.32);
    }

    // ------------------------------------------------------------------------------------------ the graves

    /** Rises toward the woods around. */
    private static int hill(int r, int f) {
        double d = Math.hypot(r, f) - 11.5 + Math.sin(r * 0.6) + Math.cos(f * 0.5);
        return d <= 0.0 || Math.abs(r) < 3 ? 0 : (int) Math.min(3.0, d * 0.5);
    }

    /**
     * Where Nell waits: an old graveyard by the road, with graves she dug for people who will not stay in them. The middle
     * is where one of them lies; she is forward of it, on the path. Later the first grave is filled at last.
     */
    static StorySet graves(boolean red, boolean filled, boolean fire) {
        StorySet s = new StorySet();
        Random rnd = new Random(31L);
        s.biome = net.minecraft.init.Biomes.ROOFED_FOREST;
        s.ambient = red ? new float[]{0.42f, 0.25f, 0.27f} : new float[]{0.40f, 0.40f, 0.52f};
        s.low = red ? 0x9A2014 : 0xD8845A;
        s.high = red ? 0x260810 : 0x2A3060;
        s.moon = red ? 0xFF5A42 : 0xDCE4FF;
        s.stars = true;
        IBlockState coarse = Blocks.DIRT.getDefaultState().withProperty(net.minecraft.block.BlockDirt.VARIANT, net.minecraft.block.BlockDirt.DirtType.COARSE_DIRT);
        for (int r = -18; r <= 18; ++r) {
            for (int f = -18; f <= 18; ++f) {
                double d = Math.hypot(r, f);
                if (d > 18.4) {
                    continue;
                }
                int h = hill(r, f);
                double way = Math.abs(r - Math.sin(f * 0.45) * 0.5);
                boolean path = way < 1.1, edge = way < 2.0 && rnd.nextInt(3) == 0;
                for (int u = Math.min(0, h) - 1; u < h - 1; ++u) {
                    s.put(r, u, f, Blocks.DIRT.getDefaultState());
                }
                s.put(r, h - 1, f, path ? (rnd.nextInt(3) == 0 ? Blocks.GRAVEL.getDefaultState() : coarse) : edge ? coarse : Blocks.GRASS.getDefaultState());
                if (!path && !edge && d > 3.0 && Math.hypot(r, f - 4.4) > 3.6 && rnd.nextInt(d > 9.0 ? 4 : 9) == 0) {
                    s.put(r, h, f, Blocks.TALLGRASS.getDefaultState().withProperty(net.minecraft.block.BlockTallGrass.TYPE, rnd.nextInt(3) == 0 ? net.minecraft.block.BlockTallGrass.EnumType.FERN : net.minecraft.block.BlockTallGrass.EnumType.GRASS));
                }
            }
        }
        dig(s, filled);
        // the others: right, forward, turn, kind
        double[][] all = {{-2.3, -1.6, 6, 0}, {-3.9, -0.8, -8, 1}, {4.6, -1.7, 10, 2}, {6.1, -0.9, -14, 0}, {-2.8, -4.1, 4, 2}, {2.4, -4.4, -6, 0}, {-5.4, -3.1, 14, 1}, {4.6, -4.2, 8, 1},
            {-4.9, 1.8, 20, 2}, {6.2, 2.4, -26, 1}, {-6.9, -0.4, 12, 0}, {-3.9, 5.6, 40, 0}, {4.3, 5.4, -46, 2}, {7.6, -3.6, -10, 0}, {-6.6, 4.4, 30, 1}};
        for (double[] a : all) {
            stone(s, a[0], hill((int) Math.round(a[0]), (int) Math.round(a[1])), a[1], a[2], (int) a[3], rnd);
        }
        // a broken fence, with a gate where he walks off
        for (int i = -8; i <= 8; ++i) {
            if (Math.abs(i) < 2) {
                continue;
            }
            s.from(i * 1.05, 0.0, -6.2, 0.0, rnd.nextInt(9) - 4, rnd.nextInt(13) - 6);
            s.box("log_spruce", 0xC0B8B0, -0.08, -0.1, -0.08, 0.08, 1.0, 0.08);
            if (i != -2 && i != 5 && i != -5 && i != 8) {
                s.box("planks_spruce", 0xC0B8B0, 0.0, 0.72, -0.04, 1.05, 0.84, 0.04);
                s.box("planks_spruce", 0xB8B0A8, 0.0, 0.34, -0.04, 1.05, 0.46, 0.04);
            }
        }
        for (int k = -1; k <= 1; k += 2) {
            s.from(k * 1.45, 0.0, -6.2, 0.0, 0.0, k * 2.0);
            s.box("stonebrick_mossy", 0xFFFFFF, -0.3, -0.1, -0.3, 0.3, k < 0 ? 1.9 : 1.45, 0.3);
            s.box("stone_slab_top", 0xFFFFFF, -0.38, k < 0 ? 1.9 : 1.45, -0.38, 0.38, k < 0 ? 2.05 : 1.6, 0.38);
        }
        chapel(s, rnd);
        tree(s, 6.4, 0.0, -8.4, 1.45);
        tree(s, -8.2, 0.0, 2.2, 1.15);
        tree(s, 8.6, 0.0, 4.2, 1.3);
        tree(s, 3.6, 0.0, -11.0, 1.1);
        for (int i = 0; i < 40; ++i) {
            // the woods around
            double a = Math.PI * 2.0 * i / 40.0, d = 14.0 + i * 5 % 4;
            int r = (int) Math.round(Math.sin(a) * d), f = (int) Math.round(Math.cos(a) * d);
            if (Math.abs(r) > 2 && !(r < -2 && r > -13 && f < -6)) {
                fir(s, r, hill(r, f), f, 6 + i * 7 % 5);
            }
        }
        // cold ashes and a log to sit on: she never has any wood
        double pr = -1.25, pf = 4.85;
        s.from(pr, 0.0, pf, 0.0, 0.0, 0.0);
        s.box("coal_block", 0xE0E0E0, -0.32, 0.0, -0.32, 0.32, 0.03, 0.32);
        s.box("gravel", 0x908C8C, -0.2, 0.0, -0.22, 0.24, 0.06, 0.18);
        for (int i = 0; i < 8; ++i) {
            double a = Math.PI * i / 4.0;
            s.from(pr + Math.sin(a) * 0.42, 0.0, pf + Math.cos(a) * 0.42, i * 45.0 + rnd.nextInt(20), 0.0, 0.0);
            s.box("cobblestone", 0xD8D8D8, -0.13, 0.0, -0.1, 0.13, 0.12 + rnd.nextInt(3) * 0.03, 0.1);
        }
        if (fire) {
            // somebody brought wood
            s.from(pr, 0.05, pf, 20.0, 0.0, 0.0);
            s.box("log_oak", 0xC0A890, -0.36, 0.0, -0.08, 0.36, 0.15, 0.08);
            s.from(pr, 0.12, pf, -45.0, 0.0, 0.0);
            s.box("log_oak", 0xB09880, -0.34, 0.0, -0.07, 0.34, 0.14, 0.07);
            s.from(pr, 0.1, pf, 0.0, 0.0, 0.0);
            s.bright("fire_layer_0", 0xFFFFFF, -0.34, 0.0, 0.04, 0.34, 0.72, 0.04);
            s.bright("fire_layer_1", 0xFFFFFF, -0.28, 0.0, -0.12, 0.28, 0.62, -0.12);
            s.bright("fire_layer_1", 0xFFFFFF, 0.0, 0.0, -0.28, 0.0, 0.62, 0.28);
            s.lamp(pr, 0.6, pf, 7.5f, FIRE, 0.95f, 0.8f);
        }
        s.from(-1.5, 0.0, 3.7, 12.0, 0.0, 0.0);
        s.box("log_oak", 0xD0C8C0, -0.7, 0.0, -0.18, 0.7, 0.34, 0.18);
        s.lamp(0.35, 0.9, 4.7, 8.0f, FIRE, 0.75f, 0.0f);
        s.lamp(-14.0, 7.0, -24.0, 46.0f, red ? 0xFF3828 : 0xFF9A68, 0.6f, 0.0f);
        return s;
    }

    /** What is left of a chapel behind the fence. */
    private static void chapel(StorySet s, Random rnd) {
        int[] front = {6, 7, 5, 0, 0, 4, 6, 3}, back = {5, 7, 8, 9, 9, 7, 5, 4};
        for (int i = 0; i < 8; ++i) {
            int r = -11 + i;
            for (int u = -1; u < back[i]; ++u) {
                boolean window = (i == 3 || i == 4) && u > 2 && u < 7;
                if (!window) {
                    s.put(r, u, -14, old(rnd));
                }
            }
            for (int u = -1; u < front[i]; ++u) {
                s.put(r, u, -8, old(rnd));
            }
        }
        for (int f = -13; f < -8; ++f) {
            for (int u = -1; u < 7 + f % 3 - (f + 14) / 2; ++u) {
                if (u < 1 || u > 3 || f != -11) {
                    s.put(-11, u, f, old(rnd));
                }
            }
            for (int u = -1; u < 3 - (f + 14) / 3; ++u) {
                s.put(-4, u, f, old(rnd));
            }
        }
        // the cross fell from the gable long ago
        s.from(-5.2, 0.0, -7.0, 30.0, 0.0, 74.0);
        s.box("stone", 0xE0E0E0, -0.1, -0.2, -0.1, 0.1, 1.5, 0.1);
        s.box("stone", 0xE0E0E0, -0.45, 0.85, -0.1, 0.45, 1.05, 0.1);
    }

    static void fir(StorySet s, int r, int u, int f, int tall) {
        IBlockState log = Blocks.LOG.getDefaultState().withProperty(net.minecraft.block.BlockOldLog.VARIANT, BlockPlanks.EnumType.SPRUCE);
        IBlockState leaf = Blocks.LEAVES.getDefaultState().withProperty(net.minecraft.block.BlockOldLeaf.VARIANT, BlockPlanks.EnumType.SPRUCE)
                .withProperty(net.minecraft.block.BlockLeaves.CHECK_DECAY, false).withProperty(net.minecraft.block.BlockLeaves.DECAYABLE, false);
        for (int y = tall; y >= 1; --y) {
            int w = y == tall ? 0 : 1 + (tall - y) % 2 * (tall - y > 2 ? 1 : 0);
            for (int a = -w; a <= w; ++a) {
                for (int b = -w; b <= w; ++b) {
                    if (Math.abs(a) + Math.abs(b) <= w + (w > 1 ? 1 : 0) && Math.hypot(r + a, f + b) > 11.0) {
                        s.put(r + a, u + y, f + b, leaf);
                    }
                }
            }
        }
        for (int y = 0; y < tall; ++y) {
            s.put(r, u + y, f, log);
        }
    }

    /** The grave beside the one who lies there: open and deep, or closed with flowers on it. */
    private static void dig(StorySet s, boolean filled) {
        IBlockState dirt = Blocks.DIRT.getDefaultState();
        for (int f = -2; f <= 1; ++f) {
            for (int r = 1; r <= 3; ++r) {
                boolean in = r == 2 && f > -2 && f < 1;
                for (int u = -3; u < -1; ++u) {
                    if (!in || u == -3 || filled) {
                        s.put(r, u, f, dirt);
                    }
                }
                if (in && !filled) {
                    s.clear(r, -1, f);
                    s.clear(r, 0, f);
                } else if (in) {
                    s.put(r, -1, f, dirt);
                    s.clear(r, 0, f);
                }
            }
        }
        double m = -0.5;
        if (filled) {
            s.from(2.0, 0.0, m, 0.0, 0.0, 0.0);
            s.box("dirt", 0xE8E0D8, -0.5, 0.0, -1.0, 0.5, 0.12, 1.0);
            s.box("dirt", 0xF8F0E8, -0.36, 0.12, -0.85, 0.36, 0.2, 0.85);
            String[] c = {"white", "yellow", "pink", "yellow", "white", "pink", "white"};
            for (int i = 0; i < c.length; ++i) {
                double x = -0.27 + i * 0.09, z = -0.6 + i * 3 % 5 * 0.12;
                s.box("wool_colored_green", 0xB0D090, x - 0.015, 0.2, z - 0.015, x + 0.015, 0.34, z + 0.015);
                s.box("wool_colored_" + c[i], 0xFFFFFF, x - 0.05, 0.32, z - 0.05, x + 0.05, 0.41, z + 0.05);
            }
        } else {
            // what came out of it, and the spade
            s.from(3.35, 0.0, m, 0.0, 0.0, 0.0);
            s.box("dirt", 0xFFFFFF, -0.6, 0.0, -1.0, 0.6, 0.22, 1.0);
            s.box("dirt", 0xF0E8E0, -0.45, 0.22, -0.75, 0.45, 0.44, 0.7);
            s.box("coarse_dirt", 0xFFFFFF, -0.25, 0.44, -0.4, 0.28, 0.6, 0.4);
            s.from(3.3, 0.35, m + 0.3, 30.0, 0.0, 14.0);
            s.box("planks_oak", 0xE0D0C0, -0.03, 0.0, -0.03, 0.03, 1.1, 0.03);
            s.box("planks_oak", 0xE0D0C0, -0.12, 1.06, -0.03, 0.12, 1.12, 0.03);
        }
        s.from(2.0, 0.0, m - 1.3, 0.0, filled ? 0.0 : -3.0, filled ? 0.0 : 3.0);
        s.box("stone", 0xE0E0E4, -0.42, -0.1, -0.1, 0.42, 0.85, 0.1);
        s.box("stone", 0xE8E8EC, -0.3, 0.85, -0.1, 0.3, 1.0, 0.1);
        s.box("stone", 0x707078, -0.22, 0.62, 0.1, 0.22, 0.66, 0.112);
        s.box("stone", 0x707078, -0.27, 0.5, 0.1, 0.27, 0.54, 0.112);
        s.box("stone", 0x707078, -0.16, 0.38, 0.1, 0.16, 0.42, 0.112);
    }

    private static void stone(StorySet s, double r, double u, double f, double turn, int kind, Random rnd) {
        int lean = rnd.nextInt(15) - 7;
        s.from(r, u, f + 0.6, turn, 0.0, 0.0);
        s.box("coarse_dirt", 0xD8D0C8, -0.38, 0.0, -0.4, 0.38, 0.03, 1.0);
        s.from(r, u, f, turn, -rnd.nextInt(6), lean);
        if (kind == 0) {
            s.box("stone", 0xC8C8CC, -0.36, -0.1, -0.09, 0.36, 0.72, 0.09);
            s.box("stone", 0xD0D0D4, -0.25, 0.72, -0.09, 0.25, 0.84, 0.09);
            s.box("cobblestone_mossy", 0xD0D0D0, -0.42, -0.1, -0.15, 0.42, 0.1, 0.15);
        } else if (kind == 1) {
            s.box("planks_spruce", 0xC0B8B0, -0.06, -0.1, -0.05, 0.06, 1.0, 0.05);
            s.box("planks_spruce", 0xC0B8B0, -0.32, 0.62, -0.045, 0.32, 0.74, 0.045);
        } else {
            s.box("stone_andesite", 0xD8D8D8, -0.3, -0.1, -0.12, 0.3, 0.52, 0.12);
            s.box("cobblestone_mossy", 0xE0E0E0, -0.18, 0.52, -0.1, 0.12, 0.62, 0.1);
        }
    }

    private static void tree(StorySet s, double r, double u, double f, double k) {
        int c = 0xB8B0AC;
        s.from(r, u, f, 20.0, 0.0, 4.0);
        s.box("log_big_oak", c, -0.24 * k, -0.1, -0.24 * k, 0.24 * k, 1.5 * k, 0.24 * k);
        s.box("log_big_oak", c, -0.18 * k, 1.5 * k, -0.18 * k, 0.2 * k, 3.0 * k, 0.18 * k);
        double[][] arms = {{0.0, 2.9, 0.0, 10, 0, 28, 1.7, 0.12}, {0.05, 2.7, 0.0, 60, 0, -42, 1.6, 0.11}, {0.0, 2.0, 0.1, 140, 0, 62, 1.3, 0.09}, {0.1, 1.7, 0.0, 200, 0, 58, 1.0, 0.07},
            {0.75, 4.2, 0.1, 20, 0, -22, 1.0, 0.06}, {0.8, 4.3, 0.1, 40, 0, 48, 1.1, 0.06}, {-0.55, 3.8, 0.85, 80, 0, -12, 1.1, 0.06}, {-0.6, 3.8, 0.9, 100, 0, 52, 0.9, 0.05}};
        for (double[] a : arms) {
            s.from(r + a[0] * k, u + a[1] * k, f + a[2] * k, a[3], a[4], a[5]);
            s.box("log_big_oak", c, -a[7] * k, 0.0, -a[7] * k, a[7] * k, a[6] * k, a[7] * k);
        }
    }
}
