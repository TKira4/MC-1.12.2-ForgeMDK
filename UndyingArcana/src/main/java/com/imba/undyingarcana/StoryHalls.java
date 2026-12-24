package com.imba.undyingarcana;

import java.util.Random;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockStone;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * More places of the story: where each keeper of a breath was the last time they were somebody, and where Nell takes the
 * player. The princess's room comes back again and again: cold while the physician sits there, empty while the queen
 * sings in it, and behind the door the captain guards.
 */
@SideOnly(Side.CLIENT)
final class StoryHalls {
    static final int COLD = 0, SINGING = 1, EMPTY = 2;
    static final int WAR = 0, BONES = 1, PEACE = 2;
    static final int WORK = 0, BLAZE = 1, ASHES = 2;
    static final int DAY = 0, STORM = 1, DAWN = 2;
    static final int NIGHT = 0, COPIES = 1, DUST = 2;
    static final int PRAYER = 0, ANSWER = 1, RUIN = 2;
    private static final int FIRE = StoryPlaces.FIRE, CANDLE = StoryPlaces.CANDLE, MOONLIGHT = StoryPlaces.NIGHT, SUN = StoryPlaces.SUN;
    /** The ledge below the pass where somebody lay for so long: right, up, forward. */
    static final double[] LEDGE = {6.0, -4.0, -0.5};
    /** Where the mirrors of the library hang, right and forward, and the turn of each. */
    static final double[][] MIRRORS = {{-3.4, -4.3, 0.0}, {3.4, -4.3, 0.0}, {-4.3, 1.2, 90.0}, {4.3, 1.2, -90.0}};

    private StoryHalls() {
    }

    private static IBlockState planks(BlockPlanks.EnumType t) {
        return Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, t);
    }

    private static IBlockState log(BlockPlanks.EnumType t, BlockLog.EnumAxis a) {
        return Blocks.LOG.getDefaultState().withProperty(BlockOldLog.VARIANT, t).withProperty(BlockLog.LOG_AXIS, a);
    }

    private static IBlockState stone(BlockStone.EnumType t) {
        return Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, t);
    }

    private static IBlockState brick(Random rnd, boolean worn) {
        return worn ? StoryPlaces.old(rnd) : StoryPlaces.brick(rnd.nextInt(14) == 0 ? BlockStoneBrick.EnumType.CRACKED : BlockStoneBrick.EnumType.DEFAULT);
    }

    private static void candle(StorySet s, double r, double u, double f, double h, boolean lit) {
        s.from(r, u, f, 0.0, 0.0, 0.0);
        s.box("wool_colored_white", 0xFFF2D0, -0.045, 0.0, -0.045, 0.045, h, 0.045);
        if (lit) {
            s.bright("glowstone", 0xFFE8B0, -0.018, h, -0.018, 0.018, h + 0.08, 0.018);
            s.lamp(r, u + h + 0.06, f, 3.6f, CANDLE, 0.55f, 0.42f);
        }
    }

    private static void flames(StorySet s, double r, double u, double f, double k) {
        s.from(r, u, f, 0.0, 0.0, 0.0);
        s.bright("fire_layer_0", 0xFFFFFF, -0.5 * k, 0.0, 0.05, 0.5 * k, k, 0.05);
        s.bright("fire_layer_1", 0xFFFFFF, -0.42 * k, 0.0, -0.2 * k, 0.42 * k, 0.9 * k, -0.2 * k);
        s.bright("fire_layer_1", 0xFFFFFF, 0.0, 0.0, -0.42 * k, 0.0, 0.9 * k, 0.42 * k);
    }

    // ------------------------------------------------------------------------------------------ the princess's room

    static StorySet nursery(int kind) {
        StorySet s = new StorySet();
        room(s, 0, kind);
        if (kind == COLD) {
            s.ambient = new float[]{0.30f, 0.34f, 0.46f};
            s.low = 0x5A7098;
            s.high = 0x141E3C;
            s.moon = 0xDCE8FF;
            s.snow = true;
        } else {
            s.ambient = new float[]{0.34f, 0.23f, 0.26f};
            s.low = 0x7A1A14;
            s.high = 0x1C0A1C;
            s.moon = 0xFF6B52;
        }
        s.moonUp = 17.0f;
        s.moonSide = -17.0f;
        s.stars = true;
        return s;
    }

    /** Tall, with a window on the night, a bed much too big for whoever slept in it, and her toys. It lies around f. */
    private static void room(StorySet s, int f0, int kind) {
        Random rnd = new Random(16L);
        IBlockState floor = planks(BlockPlanks.EnumType.DARK_OAK), beam = log(BlockPlanks.EnumType.SPRUCE, BlockLog.EnumAxis.X);
        for (int r = -5; r <= 5; ++r) {
            for (int f = -5; f <= 5; ++f) {
                boolean wall = Math.abs(r) == 5 || Math.abs(f) == 5;
                if (!wall) {
                    s.put(r, -1, f0 + f, floor);
                    if (f % 2 == 0) {
                        s.put(r, 5, f0 + f, beam);
                    }
                }
                for (int u = 0; wall && u < 6; ++u) {
                    boolean window = f == -5 && r >= 1 && r <= 3 && u > 0 && u < 5, door = f == 5 && Math.abs(r) <= 1 && u < 3;
                    if (!window && !door) {
                        s.put(r, u, f0 + f, u == 0 || u == 5 ? StoryPlaces.brick(BlockStoneBrick.EnumType.CHISELED) : brick(rnd, kind == EMPTY));
                    }
                }
                s.put(r, 6, f0 + f, floor);
            }
        }
        // the window: a frame, thin bars, and wings that stand open when it is cold
        s.from(2.0, 1.0, f0 - 4.6, 0.0, 0.0, 0.0);
        s.box("quartz_block_side", 0xD8D0C8, -1.7, -0.14, -0.4, 1.7, 0.0, 0.35);
        s.box("quartz_block_side", 0xD8D0C8, -1.7, 4.0, -0.4, 1.7, 4.14, 0.2);
        for (int k = -1; k <= 1; k += 2) {
            s.box("quartz_block_side", 0xD8D0C8, k * 1.6 - 0.1, 0.0, -0.3, k * 1.6 + 0.1, 4.0, 0.15);
        }
        if (kind == COLD) {
            for (int k = -1; k <= 1; k += 2) {
                s.from(2.0 + k * 1.5, 1.0, f0 - 4.45, k * 62.0, 0.0, 0.0);
                double a = k < 0 ? 0.0 : -1.4, b = k < 0 ? 1.4 : 0.0;
                for (int i = 0; i < 4; ++i) {
                    s.box("log_spruce", 0xFFFFFF, a, i * 1.28, -0.03, b, i * 1.28 + 0.08, 0.03);
                }
                s.box("log_spruce", 0xFFFFFF, a, 0.0, -0.03, a + 0.08, 3.9, 0.03);
                s.box("log_spruce", 0xFFFFFF, b - 0.08, 0.0, -0.03, b, 3.9, 0.03);
                s.box("log_spruce", 0xFFFFFF, (a + b) / 2.0 - 0.03, 0.0, -0.025, (a + b) / 2.0 + 0.03, 3.9, 0.025);
            }
            // it has been open for days
            s.from(2.0, 0.0, f0 - 4.0, 0.0, 0.0, 0.0);
            s.box("snow", 0xE8F0FF, -1.6, 1.0, -0.95, 1.6, 1.12, -0.25);
            s.box("snow", 0xE8F0FF, -1.4, 0.0, -0.5, 1.5, 0.16, 0.4);
            s.box("snow", 0xE8F0FF, -0.9, 0.0, 0.3, 1.1, 0.07, 1.5);
            for (int i = 0; i < 13; ++i) {
                double r = -1.5 + i * 0.25;
                s.box("ice_packed", 0xF0F8FF, r - 0.035, 4.95 - 0.2 - (i * 5 % 4) * 0.12, -0.75, r + 0.035, 5.0, -0.68);
            }
            for (int i = 0; i < 16; ++i) {
                // frost on the wall around
                double r = i % 2 == 0 ? -4.4 + rnd.nextDouble() * 4.4 : 4.0 + rnd.nextDouble() * 0.4, u = rnd.nextDouble() * 4.4;
                s.box("ice_packed", 0xC8DCFF, r, u, -0.5, r + 0.25 + rnd.nextDouble() * 0.3, u + 0.2 + rnd.nextDouble() * 0.5, -0.47);
            }
        } else {
            s.from(2.0, 1.0, f0 - 4.6, 0.0, 0.0, 0.0);
            for (int i = 1; i < 4; ++i) {
                s.box("log_spruce", 0xFFFFFF, -1.5, i, -0.03, 1.5, i + 0.06, 0.03);
            }
            for (int i = -1; i <= 1; ++i) {
                s.box("log_spruce", 0xFFFFFF, i * 0.75 - 0.03, 0.0, -0.03, i * 0.75 + 0.03, 4.0, 0.03);
            }
        }
        // curtains
        for (int k = -1; k <= 1; k += 2) {
            for (int i = 0; i < 4; ++i) {
                s.from(2.0 + k * (1.72 + i * 0.13), 0.25, f0 - 4.3, k * (i % 2 * 24.0 - 12.0), 0.0, 0.0);
                s.box("wool_colored_blue", kind == EMPTY ? 0x707888 : 0xC0C8E8, -0.09, 0.0, -0.03, 0.09, 4.9, 0.03);
            }
        }
        bed(s, f0, kind);
        // beside it a small table; the lantern stands there until she takes it along
        s.from(0.05, 0.0, f0 - 4.0, 0.0, 0.0, 0.0);
        s.box("planks_big_oak", 0xFFFFFF, -0.35, 0.72, -0.35, 0.35, 0.8, 0.35);
        s.box("log_spruce", 0xFFFFFF, -0.07, 0.0, -0.07, 0.07, 0.72, 0.07);
        if (kind == COLD) {
            StoryPlaces.lantern(s, 0.0, 0.8, 0.0, 0.0);
            s.lamp(0.05, 1.0, f0 - 3.9, 4.6f, FIRE, 0.85f, 0.6f);
            s.from(0.05, 0.8, f0 - 4.0, 0.0, 0.0, 0.0);
            s.box("glass_green", 0xFFFFFF, 0.16, 0.0, 0.12, 0.26, 0.22, 0.22);
            s.box("hardened_clay_stained_brown", 0xFFFFFF, -0.3, 0.0, 0.1, -0.2, 0.18, 0.2);
        } else if (kind == SINGING) {
            candle(s, 0.0, 0.8, f0 - 3.9, 0.26, true);
        }
        // a stool, where somebody always sat
        s.from(0.35, 0.0, f0 - 2.3, 0.0, 0.0, 0.0);
        s.box("wool_colored_red", 0xC0A0A0, -0.26, 0.4, -0.26, 0.26, 0.48, 0.26);
        for (int i = 0; i < 4; ++i) {
            s.box("log_spruce", 0xFFFFFF, i % 2 == 0 ? -0.22 : 0.15, 0.0, i < 2 ? -0.22 : 0.15, i % 2 == 0 ? -0.15 : 0.22, 0.4, i < 2 ? -0.15 : 0.22);
        }
        s.from(0.4, 0.0, f0 + 0.6, 0.0, 0.0, 0.0);
        s.box("wool_colored_blue", kind == EMPTY ? 0x606878 : 0xA8B0D0, -2.4, 0.0, -1.7, 2.4, 0.03, 1.7);
        s.box("wool_colored_white", kind == EMPTY ? 0x808080 : 0xD8D0C0, -2.1, 0.0, -1.4, 2.1, 0.035, 1.4);
        s.box("wool_colored_blue", kind == EMPTY ? 0x606878 : 0xA8B0D0, -1.9, 0.0, -1.2, 1.9, 0.04, 1.2);
        toys(s, f0, kind);
        s.lamp(2.0, 2.6, f0 - 3.9, 7.0f, kind == SINGING ? 0xFF5040 : MOONLIGHT, kind == EMPTY ? 0.55f : 0.75f, 0.0f);
        s.lamp(1.4, 0.4, f0 - 1.0, 4.2f, kind == SINGING ? 0xFF5040 : MOONLIGHT, 0.35f, 0.0f);
    }

    private static void bed(StorySet s, int f0, int kind) {
        boolean lies = kind == COLD;
        int cloth = kind == EMPTY ? 0x687080 : 0xB0BCE0;
        s.from(-1.7, 0.0, f0 - 2.9, 0.0, 0.0, 0.0);
        s.box("planks_big_oak", 0xFFFFFF, -1.05, 0.15, -1.6, 1.05, 0.45, 1.5);
        s.box("planks_big_oak", 0xFFFFFF, -1.1, 0.0, -1.7, 1.1, 1.5, -1.6);
        s.box("planks_big_oak", 0xFFFFFF, -1.1, 0.0, 1.5, 1.1, 0.75, 1.6);
        s.box("gold_block", 0xC0A060, -0.2, 1.05, -1.6, 0.2, 1.3, -1.57);
        for (int i = 0; i < 4; ++i) {
            double r = i % 2 == 0 ? -1.08 : 0.96, f = i < 2 ? -1.68 : 1.48;
            s.box("log_big_oak", 0xFFFFFF, r, 0.0, f, r + 0.12, 3.3, f + 0.12);
            // the hangings, tied back
            s.box("wool_colored_blue", cloth, r - 0.05, 0.3, f - 0.05, r + 0.17, 3.2, f + 0.17);
            s.box("gold_block", 0xC8A860, r - 0.06, 1.35, f - 0.06, r + 0.18, 1.45, f + 0.18);
        }
        s.box("wool_colored_blue", cloth, -1.15, 3.2, -1.75, 1.15, 3.36, 1.65);
        for (int i = 0; i < 11; ++i) {
            s.box("wool_colored_blue", cloth, -1.15 + i * 0.21, 3.02 - i % 2 * 0.08, 1.6, -0.98 + i * 0.21, 3.2, 1.66);
            s.box("wool_colored_blue", cloth, 1.1, 3.02 - i % 2 * 0.08, -1.7 + i * 0.3, 1.16, 3.2, -1.44 + i * 0.3);
        }
        s.box("wool_colored_white", 0xF0E8DC, -0.98, 0.45, -1.55, 0.98, 0.62, 1.45);
        s.box("wool_colored_white", 0xFFFFFF, -0.62, 0.62, -1.5, 0.34, 0.78, -0.95);
        if (lies) {
            // no face: she has turned to the wall
            s.box("wool_colored_blue", cloth, -1.02, 0.4, -0.7, 1.02, 0.68, 1.47);
            s.box("wool_colored_white", 0xFFFFFF, -1.02, 0.42, -0.85, 1.02, 0.7, -0.7);
            s.box("wool_colored_blue", cloth, -0.42, 0.66, -0.72, 0.2, 0.98, 0.05);
            s.box("wool_colored_blue", cloth, -0.34, 0.66, 0.05, 0.16, 0.9, 0.7);
            s.box("wool_colored_brown", 0x9A8070, -0.3, 0.74, -1.22, 0.06, 1.0, -0.88);
            s.box("wool_colored_brown", 0x8A7060, -0.06, 0.72, -1.15, 0.22, 0.86, -0.8);
        } else {
            // thrown back, and nobody in it
            s.box("wool_colored_blue", cloth, -1.02, 0.4, 0.35, 1.02, 0.72, 1.47);
            s.box("wool_colored_white", 0xFFFFFF, -1.02, 0.42, 0.2, 1.02, 0.76, 0.42);
            s.box("wool_colored_white", 0xD8D0C8, -0.4, 0.62, -0.75, 0.16, 0.625, 0.18);
        }
        if (kind == EMPTY) {
            for (int i = 0; i < 6; ++i) {
                s.put(i < 3 ? -4 : 4, i % 3 + 2, f0 + (i * 5 % 7) - 3, Blocks.WEB.getDefaultState());
            }
        }
    }

    private static void toys(StorySet s, int f0, int kind) {
        int dull = kind == EMPTY ? 0x888888 : 0xFFFFFF;
        // a horse on rockers
        s.from(3.3, 0.0, f0 - 1.2, -35.0, 0.0, 0.0);
        s.box("planks_birch", dull, -0.12, 0.42, -0.42, 0.12, 0.7, 0.36);
        s.box("planks_birch", dull, -0.08, 0.62, 0.26, 0.08, 1.12, 0.46);
        s.box("planks_birch", dull, -0.08, 0.95, 0.4, 0.08, 1.14, 0.7);
        s.box("wool_colored_red", dull, -0.135, 0.56, -0.16, 0.135, 0.73, 0.14);
        s.box("wool_colored_brown", dull, -0.04, 0.8, 0.2, 0.04, 1.2, 0.28);
        for (int i = 0; i < 4; ++i) {
            s.box("planks_birch", dull, i % 2 == 0 ? -0.12 : 0.05, 0.08, i < 2 ? -0.38 : 0.24, i % 2 == 0 ? -0.05 : 0.12, 0.44, i < 2 ? -0.28 : 0.34);
        }
        s.box("planks_big_oak", dull, -0.16, 0.0, -0.62, -0.06, 0.08, 0.6);
        s.box("planks_big_oak", dull, 0.06, 0.0, -0.62, 0.16, 0.08, 0.6);
        // a shelf with books and a doll, a chest
        s.from(4.35, 0.0, f0 + 1.6, -90.0, 0.0, 0.0);
        for (int k = 0; k < 2; ++k) {
            s.box("planks_big_oak", dull, -0.9, 1.0 + k * 0.7, -0.15, 0.9, 1.06 + k * 0.7, 0.2);
        }
        String[] c = {"red", "green", "blue", "brown", "yellow", "cyan", "red", "purple", "green"};
        for (int i = 0; i < c.length; ++i) {
            s.box("wool_colored_" + c[i], kind == EMPTY ? 0x606060 : 0xC8C8C8, -0.8 + i * 0.11, 1.06, -0.1, -0.71 + i * 0.11, 1.36 + i * 7 % 3 * 0.05, 0.14);
        }
        s.box("wool_colored_pink", dull, 0.35, 1.06, -0.06, 0.55, 1.3, 0.1);
        s.box("planks_birch", dull, 0.36, 1.3, -0.08, 0.54, 1.46, 0.1);
        s.box("wool_colored_yellow", dull, 0.34, 1.42, -0.1, 0.56, 1.52, 0.12);
        StoryPlaces.chest(s, 3.9, f0 + 3.4);
        // what she drew: a sun, a house, a tree on a hill
        for (int i = 0; i < 3; ++i) {
            s.from(-4.45, 1.5 + i % 2 * 0.25, f0 + 0.6 + i * 0.95, 90.0, 0.0, i * 5.0 - 4.0);
            s.box("wool_colored_white", kind == EMPTY ? 0x908878 : 0xF4ECD8, -0.32, 0.0, -0.01, 0.32, 0.5, 0.0);
            s.box("wool_colored_" + (i == 0 ? "yellow" : i == 1 ? "red" : "green"), dull, i == 0 ? -0.1 : -0.14, 0.2, 0.0, i == 0 ? 0.1 : 0.14, i == 0 ? 0.4 : 0.32, 0.012);
            s.box("wool_colored_" + (i == 0 ? "orange" : i == 1 ? "brown" : "brown"), dull, i == 0 ? -0.18 : -0.05, i == 0 ? 0.28 : 0.08, 0.0, i == 0 ? 0.18 : 0.05, i == 0 ? 0.32 : 0.2, 0.01);
        }
    }

    // ------------------------------------------------------------------------------------------ the corridor

    /** In front of her door. After: the door has come open, and one can see that there is nobody to guard. */
    static StorySet corridor(boolean after) {
        StorySet s = new StorySet();
        Random rnd = new Random(77L);
        s.ambient = after ? new float[]{0.24f, 0.26f, 0.33f} : new float[]{0.33f, 0.28f, 0.28f};
        s.low = after ? 0x2A3450 : 0x4A3040;
        s.high = 0x10101E;
        s.moon = after ? 0xDCE8FF : 0;
        s.moonUp = 17.0f;
        s.moonSide = -8.0f;
        IBlockState floor = stone(BlockStone.EnumType.DIORITE_SMOOTH), dark = stone(BlockStone.EnumType.ANDESITE_SMOOTH);
        for (int f = -6; f <= 10; ++f) {
            for (int r = -3; r <= 3; ++r) {
                boolean wall = Math.abs(r) == 3, column = wall && Math.floorMod(f, 4) == 2;
                s.put(r, -1, f, (r + f & 1) == 0 ? floor : dark);
                for (int u = 0; wall && u < 6; ++u) {
                    boolean slit = r < 0 && Math.floorMod(f, 4) == 0 && u > 1 && u < 4;
                    if (!slit) {
                        s.put(r, u, f, column ? Blocks.QUARTZ_BLOCK.getStateFromMeta(2) : u == 0 ? StoryPlaces.brick(BlockStoneBrick.EnumType.CHISELED) : brick(rnd, after));
                    }
                }
                s.put(r, 6, f, planks(BlockPlanks.EnumType.DARK_OAK));
                if (Math.floorMod(f, 4) == 2 && !wall) {
                    s.put(r, 5, f, log(BlockPlanks.EnumType.SPRUCE, BlockLog.EnumAxis.X));
                }
            }
            if (f < 10) {
                s.from(0.0, 0.0, f, 0.0, 0.0, 0.0);
                s.box("wool_colored_red", after ? 0x807070 : 0xD0B0B0, -1.0, 0.0, -0.5, 1.0, 0.02, 0.5);
                s.box("gold_block", after ? 0x706850 : 0xC8A860, -1.08, 0.0, -0.5, -1.0, 0.022, 0.5);
                s.box("gold_block", after ? 0x706850 : 0xC8A860, 1.0, 0.0, -0.5, 1.08, 0.022, 0.5);
            }
        }
        for (int f = -4; f <= 8; f += 4) {
            for (int k = -1; k <= 1; k += 2) {
                // torches on the columns' neighbours, banners between
                s.from(k * 2.42, 2.1, f + 2.0, 0.0, 0.0, 0.0);
                s.box("iron_block", 0x606468, -0.07, 0.0, -0.07, 0.07, 0.12, 0.07);
                s.box("log_oak", 0xFFFFFF, -0.04, 0.05, -0.04, 0.04, 0.42, 0.04);
                if (!after) {
                    s.bright("fire_layer_0", 0xFFFFFF, -0.14, 0.36, 0.0, 0.14, 0.72, 0.0);
                    s.bright("fire_layer_1", 0xFFFFFF, 0.0, 0.36, -0.14, 0.0, 0.72, 0.14);
                    s.lamp(k * 2.3, 2.6, f + 2.0, 5.2f, FIRE, 0.62f, 0.6f);
                }
                if (k > 0) {
                    s.from(2.46, 1.3, f, -90.0, 0.0, after ? 3.0 : 0.0);
                    s.box("log_spruce", 0xFFFFFF, -0.7, 2.7, -0.05, 0.7, 2.8, 0.05);
                    s.box("wool_colored_blue", after ? 0x606878 : 0xB8C0E0, -0.6, after ? 0.8 : 0.1, -0.02, 0.6, 2.7, 0.02);
                    s.box("gold_block", after ? 0x807850 : 0xE8D090, -0.07, 1.1, -0.03, 0.07, 2.1, 0.03);
                    s.box("gold_block", after ? 0x807850 : 0xE8D090, -0.28, 1.6, -0.03, 0.28, 1.74, 0.03);
                }
            }
            s.lamp(-2.3, 2.6, f, 3.6f, MOONLIGHT, 0.55f, 0.0f);
        }
        if (after) {
            room(s, -12, EMPTY);
            for (int i = 0; i < 9; ++i) {
                s.put(i % 2 == 0 ? -2 : 2, i % 3 == 0 ? 5 : 4, -5 + i * 2 % 13, Blocks.WEB.getDefaultState());
            }
            for (int i = 0; i < 26; ++i) {
                s.from(rnd.nextDouble() * 4.6 - 2.3, 0.0, rnd.nextDouble() * 14.0 - 5.0, rnd.nextInt(90), 0.0, 0.0);
                double k = 0.05 + rnd.nextDouble() * 0.16;
                s.box(i % 3 == 0 ? "cobblestone" : "gravel", 0xB0B0B0, -k, 0.0, -k, k, k * 0.7, k * 1.2);
            }
            s.lamp(0.6, 2.4, -9.0, 8.5f, MOONLIGHT, 0.75f, 0.0f);
        } else {
            for (int r = -3; r <= 3; ++r) {
                for (int u = 0; u < 6; ++u) {
                    if (Math.abs(r) > 1 || u > 2) {
                        s.put(r, u, -7, u == 3 && Math.abs(r) < 2 ? StoryPlaces.brick(BlockStoneBrick.EnumType.CHISELED) : brick(rnd, false));
                    }
                }
            }
        }
        for (int k = -1; k <= 1; k += 2) {
            // two wings with iron bands; a small drawing is pinned to one of them
            boolean open = after && k > 0;
            s.from(k * 1.5, 0.0, -6.62, open ? 68.0 : 0.0, 0.0, 0.0);
            double a = k < 0 ? 0.0 : -1.5, b = k < 0 ? 1.5 : 0.0;
            s.box("planks_big_oak", 0xFFFFFF, a, 0.0, -0.08, b, 3.0, 0.08);
            for (int i = 0; i < 3; ++i) {
                s.box("iron_block", 0x70747C, a, 0.4 + i, -0.1, b, 0.52 + i, 0.1);
            }
            s.box("gold_block", 0xD8B860, k < 0 ? b - 0.2 : a + 0.1, 1.25, 0.1, k < 0 ? b - 0.1 : a + 0.2, 1.5, 0.16);
            if (k < 0) {
                s.box("wool_colored_white", after ? 0x908878 : 0xF4ECD8, 0.5, 1.6, 0.1, 1.0, 1.96, 0.12);
                s.box("wool_colored_yellow", after ? 0x807840 : 0xFFFFFF, 0.66, 1.7, 0.12, 0.84, 1.88, 0.128);
            }
        }
        return s;
    }

    // ------------------------------------------------------------------------------------------ the hill in the north

    static StorySet field(int kind) {
        StorySet s = new StorySet();
        Random rnd = new Random(7L);
        s.biome = kind == PEACE ? net.minecraft.init.Biomes.PLAINS : net.minecraft.init.Biomes.SAVANNA;
        s.ambient = kind == WAR ? new float[]{0.50f, 0.36f, 0.33f} : kind == BONES ? new float[]{0.36f, 0.38f, 0.48f} : new float[]{0.66f, 0.62f, 0.58f};
        s.low = kind == WAR ? 0xE87038 : kind == BONES ? 0x4A5674 : 0xFFD8A0;
        s.high = kind == WAR ? 0x3A2040 : kind == BONES ? 0x12162A : 0x8CB8E8;
        s.moon = kind == BONES ? 0xDCE8FF : 0;
        s.stars = s.snow = kind == BONES;
        IBlockState coarse = Blocks.DIRT.getDefaultState().withProperty(net.minecraft.block.BlockDirt.VARIANT, net.minecraft.block.BlockDirt.DirtType.COARSE_DIRT);
        for (int r = -17; r <= 17; ++r) {
            for (int f = -17; f <= 17; ++f) {
                double d = Math.hypot(r, f);
                if (d > 17.4) {
                    continue;
                }
                // a hilltop: beyond it there is only sky
                int h = d < 8.5 ? 0 : -(int) ((d - 7.5) * 0.7);
                boolean bare = kind != PEACE && (d < 4.5 || rnd.nextInt(3) == 0);
                s.put(r, h - 1, f, kind == BONES && rnd.nextInt(3) > 0 ? Blocks.SNOW.getDefaultState() : bare ? (rnd.nextInt(4) == 0 ? Blocks.GRAVEL.getDefaultState() : coarse) : Blocks.GRASS.getDefaultState());
                s.put(r, h - 2, f, Blocks.DIRT.getDefaultState());
                if (kind == PEACE && d > 1.5 && rnd.nextInt(4) == 0) {
                    s.put(r, h, f, rnd.nextInt(3) == 0 ? Blocks.RED_FLOWER.getStateFromMeta(rnd.nextInt(3) == 0 ? 3 : 8) : Blocks.TALLGRASS.getStateFromMeta(1));
                }
            }
        }
        boolean old = kind != WAR;
        for (int i = 0; i < 15; ++i) {
            // stakes toward the enemy
            double a = Math.toRadians(112.0 + i * 9.8), r = Math.sin(a) * 7.4, f = Math.cos(a) * 7.4;
            if (old && i % 4 == 1) {
                continue;
            }
            s.from(r, -0.2, f, Math.toDegrees(a), 38.0, old ? rnd.nextInt(40) - 20 : 0.0);
            s.box("log_spruce", old ? 0xA8A0A0 : 0xE0D0C0, -0.12, 0.0, -0.12, 0.12, old ? 1.1 + rnd.nextInt(3) * 0.3 : 2.1, 0.12);
            s.box("log_spruce", old ? 0xA8A0A0 : 0xF0E0D0, -0.06, old ? 1.1 : 2.1, -0.06, 0.06, old ? 1.2 : 2.35, 0.06);
        }
        // the standard of the Seventh, seven stripes on it
        s.from(-2.6, 0.0, -3.4, 8.0, 0.0, old ? 9.0 : 0.0);
        s.box("log_spruce", 0xE0D0C0, -0.07, -0.2, -0.07, 0.07, 4.6, 0.07);
        s.box("gold_block", 0xD8B860, -0.1, 4.6, -0.1, 0.1, 4.85, 0.1);
        s.box("wool_colored_blue", kind == BONES ? 0x707890 : 0xC0C8E8, 0.07, old ? 3.0 : 2.5, -0.025, kind == BONES ? 1.0 : 1.7, 4.45, 0.025);
        for (int i = 0; i < 7; ++i) {
            s.box("wool_colored_white", kind == BONES ? 0x909090 : 0xFFFFFF, 0.24 + i * 0.19, 3.3, -0.035, 0.32 + i * 0.19, 4.1, 0.035);
        }
        // a tent, torn later
        s.from(4.6, 0.0, -3.6, -28.0, 0.0, 0.0);
        for (int k = -1; k <= 1; k += 2) {
            s.from(4.6 + k * 0.66, 0.0, -3.6 - k * 0.35, -28.0, 0.0, k * -33.0);
            s.box("wool_colored_white", old ? 0x908C84 : 0xD8CCB4, -0.03, 0.0, old && k > 0 ? -0.3 : -1.5, 0.03, 2.35, 1.5);
        }
        s.from(4.6, 0.0, -3.6, -28.0, 0.0, 0.0);
        s.box("log_spruce", 0xE0D0C0, -0.05, 0.0, 1.4, 0.05, 2.1, 1.5);
        s.box("log_spruce", 0xE0D0C0, -0.05, 0.0, -1.5, 0.05, 2.1, -1.4);
        for (int i = 0; i < 13; ++i) {
            // spears set in the ground, with a shield now and then
            double a = i * 2.39996, d = 3.2 + i * 0.36, r = Math.sin(a) * d, f = Math.cos(a) * d - 1.0;
            if (f > 1.5 && Math.abs(r) < 3.4) {
                continue;
            }
            s.from(r, 0.0, f, rnd.nextInt(180), rnd.nextInt(kind == WAR ? 13 : 35) - (kind == WAR ? 6 : 17), rnd.nextInt(17) - 8);
            s.box("log_oak", old ? 0xB0A8A0 : 0xE0D0C0, -0.03, -0.2, -0.03, 0.03, 1.8, 0.03);
            s.box("iron_block", old ? 0x8A7060 : 0xD0D4DC, -0.06, 1.8, -0.02, 0.06, 2.1, 0.02);
            if (i % 3 == 0) {
                s.box("planks_big_oak", 0xE0D8D0, -0.36, 0.0, 0.08, 0.36, 0.85, 0.16);
                s.box("wool_colored_blue", old ? 0x808898 : 0xC0C8E8, -0.28, 0.08, 0.16, 0.28, 0.77, 0.18);
            }
            if (kind == PEACE && i % 2 == 0) {
                s.box("wool_colored_white", 0xFFFFFF, -0.05, 1.35, -0.05, 0.05, 1.45, 0.05);
                s.box("wool_colored_red", 0xFFFFFF, -0.05, 1.3, 0.03, 0.05, 1.42, 0.09);
            }
        }
        for (int i = 0; kind != WAR && i < 11; ++i) {
            // what is left of somebody
            double a = i * 2.1, d = 4.6 + i * 0.32, r = Math.sin(a) * d, f = Math.cos(a) * d;
            if (kind == PEACE || f > 3.0) {
                continue;
            }
            s.from(r, 0.0, f, i * 47.0, 0.0, 0.0);
            s.box("bone_block_side", 0xE8E4D8, -0.13, 0.0, -0.13, 0.13, 0.24, 0.13);
            s.box("coal_block", 0x606060, -0.09, 0.09, 0.13, -0.03, 0.15, 0.135);
            s.box("coal_block", 0x606060, 0.03, 0.09, 0.13, 0.09, 0.15, 0.135);
            s.box("bone_block_side", 0xD8D4C8, 0.2, 0.0, -0.3, 0.27, 0.07, 0.3);
            s.box("bone_block_side", 0xD8D4C8, -0.45, 0.0, -0.05, -0.1, 0.06, 0.02);
        }
        s.from(1.0, 0.0, 0.9, 0.0, 0.0, 0.0);
        s.box("coal_block", 0xFFFFFF, -0.34, 0.0, -0.34, 0.34, 0.05, 0.34);
        for (int i = 0; i < 7; ++i) {
            double a = Math.PI * 2.0 * i / 7.0;
            s.from(1.0 + Math.sin(a) * 0.5, 0.0, 0.9 + Math.cos(a) * 0.5, i * 51.0, 0.0, 0.0);
            s.box("cobblestone", 0xD8D0C8, -0.14, 0.0, -0.1, 0.14, 0.16, 0.1);
        }
        if (kind == WAR) {
            flames(s, 1.0, 0.04, 0.9, 0.7);
            s.lamp(1.0, 0.7, 0.9, 6.5f, FIRE, 0.75f, 0.9f);
        }
        s.lamp(kind == PEACE ? 14.0 : -10.0, 9.0, kind == PEACE ? 6.0 : -18.0, 34.0f, kind == WAR ? 0xFF8A50 : kind == BONES ? 0x8098D8 : SUN, kind == PEACE ? 0.5f : 0.6f, 0.0f);
        return s;
    }

    // ------------------------------------------------------------------------------------------ the forge

    /** With the lantern on the anvil, or already taken. */
    static StorySet forge(int kind, boolean lantern) {
        StorySet s = new StorySet();
        Random rnd = new Random(12L);
        s.ambient = kind == WORK ? new float[]{0.32f, 0.26f, 0.27f} : kind == BLAZE ? new float[]{0.42f, 0.20f, 0.13f} : new float[]{0.46f, 0.45f, 0.48f};
        s.low = kind == WORK ? 0x9A5038 : kind == BLAZE ? 0xC03810 : 0xFFD8A8;
        s.high = kind == WORK ? 0x20203C : kind == BLAZE ? 0x300808 : 0x90B8E4;
        s.stars = kind == WORK;
        for (int r = -5; r <= 5; ++r) {
            for (int f = -5; f <= 5; ++f) {
                s.put(r, -1, f, rnd.nextInt(3) == 0 ? Blocks.GRAVEL.getDefaultState() : Blocks.COBBLESTONE.getDefaultState());
                boolean wall = Math.abs(r) == 5 || f == -5;
                for (int u = 0; wall && u < 5; ++u) {
                    boolean window = r == 5 && f > -3 && f < 1 && u > 0 && u < 3;
                    boolean post = Math.floorMod(r, 5) == 0 && Math.floorMod(f, 5) == 0;
                    if (!window) {
                        s.put(r, u, f, post ? log(BlockPlanks.EnumType.OAK, BlockLog.EnumAxis.Y) : u < 2 ? (rnd.nextInt(4) == 0 ? Blocks.STONEBRICK : Blocks.COBBLESTONE).getDefaultState() : planks(BlockPlanks.EnumType.SPRUCE));
                    }
                }
                if (f == -2 || f == 3) {
                    s.put(r, 4, f, log(BlockPlanks.EnumType.OAK, BlockLog.EnumAxis.X));
                }
                if (Math.abs(r - (-2)) > 1 || f != -4) {
                    s.put(r, 5, f, planks(BlockPlanks.EnumType.DARK_OAK));
                }
            }
        }
        // the hearth, a hood over it
        for (int r = -4; r <= 0; ++r) {
            for (int u = 0; u < 5; ++u) {
                boolean mouth = r > -4 && r < 0 && u > 0 && u < 3;
                if (!mouth) {
                    s.put(r, u, -4, (u == 0 || rnd.nextInt(3) > 0 ? Blocks.BRICK_BLOCK : Blocks.STONEBRICK).getDefaultState());
                }
            }
        }
        s.from(-2.0, 1.0, -4.0, 0.0, 0.0, 0.0);
        s.box("coal_block", 0xFFFFFF, -1.4, 0.0, -0.45, 1.4, 0.16, 0.5);
        if (kind != ASHES) {
            s.bright("magma", 0xFFFFFF, -1.2, 0.16, -0.4, 1.2, 0.2, 0.35);
            for (int i = 0; i < 3; ++i) {
                flames(s, -2.8 + i * 0.8, 1.18, -4.0 + i % 2 * 0.15, kind == BLAZE ? 1.5 : 0.85);
            }
            s.lamp(-2.0, 1.8, -3.2, 8.0f, 0xFF8A3C, 1.0f, 1.3f);
        } else {
            s.box("gravel", 0xB8B8B8, -1.1, 0.16, -0.3, 1.1, 0.24, 0.3);
        }
        // the anvil on its block, in the middle
        s.from(0.0, 0.0, -0.6, 0.0, 0.0, 0.0);
        s.box("log_oak", 0xD0C0B0, -0.36, 0.0, -0.36, 0.36, 0.5, 0.36);
        s.box("anvil_base", 0xFFFFFF, -0.26, 0.5, -0.2, 0.26, 0.62, 0.2);
        s.box("anvil_base", 0xFFFFFF, -0.16, 0.62, -0.12, 0.16, 0.82, 0.12);
        s.box("anvil_base", 0xFFFFFF, -0.42, 0.82, -0.18, 0.36, 1.02, 0.18);
        s.box("anvil_base", 0xFFFFFF, 0.36, 0.86, -0.1, 0.62, 1.0, 0.1);
        // a barrel of water, bellows, a wall of tools
        s.from(2.3, 0.0, -3.4, 20.0, 0.0, 0.0);
        s.box("planks_spruce", 0xFFFFFF, -0.4, 0.0, -0.4, 0.4, 0.95, 0.4);
        s.box("iron_block", 0x707478, -0.42, 0.2, -0.42, 0.42, 0.28, 0.42);
        s.box("iron_block", 0x707478, -0.42, 0.7, -0.42, 0.42, 0.78, 0.42);
        s.box("wool_colored_blue", 0x90A8D0, -0.34, 0.95, -0.34, 0.34, 0.96, 0.34);
        s.from(-4.0, 0.0, -1.8, 90.0, 0.0, 0.0);
        s.box("planks_big_oak", 0xFFFFFF, -0.4, 0.7, -0.7, 0.4, 0.78, 0.5);
        s.box("wool_colored_brown", 0xB0A090, -0.34, 0.78, -0.6, 0.34, 1.08, 0.4);
        s.box("planks_big_oak", 0xFFFFFF, -0.4, 1.08, -0.7, 0.4, 1.16, 0.5);
        s.box("log_spruce", 0xFFFFFF, -0.08, 0.0, -0.08, 0.08, 0.7, 0.08);
        for (int i = 0; i < 6; ++i) {
            s.from(1.2 + i * 0.5, 2.0, -4.42, 0.0, 0.0, i * 3.0 - 7.0);
            s.box("log_oak", 0xE0D0C0, -0.03, 0.0, -0.03, 0.03, 0.75, 0.03);
            s.box("iron_block", 0x888C94, i % 2 == 0 ? -0.16 : -0.05, 0.7, -0.05, i % 2 == 0 ? 0.16 : 0.05, i % 2 == 0 ? 0.86 : 1.15, 0.05);
        }
        for (int i = 0; i < 5; ++i) {
            // things that hang from the beam: hooks, a horseshoe, two lanterns not finished
            s.from(-3.5 + i * 1.7, 4.0, 3.0 - i % 2 * 5.0, 0.0, 0.0, 0.0);
            s.box("iron_block", 0x606468, -0.02, -0.6 - i % 3 * 0.15, -0.02, 0.02, 0.0, 0.02);
            s.box("iron_block", 0x707478, -0.1, -0.8 - i % 3 * 0.15, -0.03, 0.1, -0.6 - i % 3 * 0.15, 0.03);
        }
        // a workbench at the window
        s.from(4.0, 0.0, -1.0, 90.0, 0.0, 0.0);
        s.box("planks_oak", 0xFFFFFF, -1.4, 0.8, -0.4, 1.4, 0.9, 0.4);
        s.box("log_oak", 0xFFFFFF, -1.3, 0.0, -0.3, -1.15, 0.8, 0.3);
        s.box("log_oak", 0xFFFFFF, 1.15, 0.0, -0.3, 1.3, 0.8, 0.3);
        s.box("iron_block", 0xA0A4AC, -0.9, 0.9, -0.1, -0.5, 0.96, 0.1);
        s.box("glass", 0xFFFFFF, 0.1, 0.9, -0.12, 0.3, 1.1, 0.08);
        if (kind == WORK) {
            candle(s, 4.0, 0.9, -0.2, 0.2, true);
            if (lantern) {
                // finished tonight
                s.from(0.0, 1.02, -0.6, 12.0, 0.0, 0.0);
                StoryPlaces.lantern(s, -0.05, 0.0, 0.0, 0.0);
            }
            s.lamp(lantern ? -0.05 : 0.8, 1.2, lantern ? -0.55 : 0.0, 4.0f, FIRE, 0.75f, lantern ? 0.55f : 0.0f);
        } else if (kind == BLAZE) {
            for (int i = 0; i < 17; ++i) {
                double a = i * 2.39996, d = 2.6 + i * 0.13;
                double r = Math.sin(a) * d, f = Math.cos(a) * d - 0.9;
                if (f < 1.7) {
                    flames(s, r, 0.0, f, 0.8 + i % 4 * 0.35);
                }
            }
            for (int r = -4; r <= 4; r += 2) {
                flames(s, r, 3.9, -2.0, 0.9);
            }
            s.lamp(2.8, 1.0, -1.5, 6.0f, 0xFF6A28, 0.8f, 0.0f);
            s.lamp(0.0, 4.0, -2.0, 6.0f, 0xFF6A28, 0.7f, 0.0f);
        } else {
            s.lamp(4.4, 2.2, -1.0, 7.0f, SUN, 0.75f, 0.0f);
            s.lamp(0.0, 3.0, 5.0, 8.0f, SUN, 0.5f, 0.0f);
        }
        return s;
    }

    // ------------------------------------------------------------------------------------------ the pass

    private static final int BASE = -14;

    /** A path cut into a mountainside, and far below and beyond it the lights of home. */
    static StorySet pass(int kind) {
        StorySet s = new StorySet();
        Random rnd = new Random(55L);
        s.ambient = kind == DAY ? new float[]{0.62f, 0.64f, 0.70f} : kind == STORM ? new float[]{0.36f, 0.30f, 0.38f} : new float[]{0.64f, 0.56f, 0.52f};
        s.low = kind == DAY ? 0xC8DCF0 : kind == STORM ? 0x7A2A24 : 0xFFC890;
        s.high = kind == DAY ? 0x5C90D8 : kind == STORM ? 0x180C1C : 0x7CA8E0;
        s.moon = kind == STORM ? 0xFF6B52 : 0;
        s.snow = kind == STORM;
        s.biome = net.minecraft.init.Biomes.TAIGA;
        for (int f = -13; f <= 11; ++f) {
            // the way bends to the right behind the rock
            int bend = f < -5 ? (-5 - f) / 2 : 0;
            for (int r = -8; r <= 9; ++r) {
                int side = r - bend;
                int top;
                if (side < -1) {
                    top = Math.min(9, (int) (1 + (-1 - side) * 2.2 + Math.sin(f * 0.8 + r) * 1.2));
                } else if (side <= 2) {
                    top = 0;
                } else {
                    top = -(int) ((side - 2) * 2.6 + Math.sin(f * 0.9) * 1.1 + 1.0);
                    if (Math.abs(r - LEDGE[0]) < 1.6 && Math.abs(f - LEDGE[2]) < 2.6) {
                        top = (int) LEDGE[1];
                    }
                }
                boolean ledge = side > 2 && top == (int) LEDGE[1] && Math.abs(r - LEDGE[0]) < 1.6 && Math.abs(f - LEDGE[2]) < 2.6;
                for (int u = Math.max(BASE, top - 4); u < top; ++u) {
                    boolean cap = u == top - 1;
                    s.put(r, u, f, cap && ledge && kind == DAWN ? Blocks.GRASS.getDefaultState() : cap && side < -1 && (kind != DAWN || top > 6) ? Blocks.SNOW.getDefaultState()
                            : cap && side >= -1 && side <= 2 ? (rnd.nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.COBBLESTONE).getDefaultState() : rnd.nextInt(5) == 0 ? stone(BlockStone.EnumType.ANDESITE) : Blocks.STONE.getDefaultState());
                }
                if (ledge && kind == DAWN && rnd.nextInt(3) == 0 && Math.abs(r - LEDGE[0]) > 0.8) {
                    s.put(r, top, f, Blocks.RED_FLOWER.getStateFromMeta(8));
                }
                if (side >= -1 && side <= 2 && kind == STORM && rnd.nextInt(3) == 0) {
                    s.put(r, 0, f, Blocks.SNOW_LAYER.getDefaultState());
                }
            }
        }
        for (int i = 0; i < 9; ++i) {
            // posts along the edge; one is gone
            if (i == 3) {
                continue;
            }
            double f = 8.0 - i * 1.7, r = 2.3 + (f < -5.0 ? (-5.0 - f) / 2.0 : 0.0);
            s.from(r, 0.0, f, 0.0, rnd.nextInt(9) - 4, rnd.nextInt(13) - 4);
            s.box("log_spruce", 0xE0D8D0, -0.08, -0.1, -0.08, 0.08, 0.95, 0.08);
            if (i != 2 && i != 8) {
                s.box("wool_colored_brown", 0xD0C0A0, -0.02, 0.7, -1.7, 0.02, 0.75, 0.0);
            }
        }
        // little flags of those who came through
        s.from(-1.2, 2.6, -2.0, 0.0, 0.0, 0.0);
        s.box("wool_colored_brown", 0xD0C0A0, 0.0, 0.0, -0.015, 3.6, 0.03, 0.015);
        String[] c = {"blue", "white", "red", "green", "yellow", "blue", "white"};
        for (int i = 0; i < c.length; ++i) {
            s.box("wool_colored_" + c[i], 0xE0E0E0, 0.3 + i * 0.46, -0.34, -0.01, 0.58 + i * 0.46, 0.0, 0.01);
        }
        s.from(2.42, 0.0, -2.0, 0.0, 0.0, 0.0);
        s.box("log_spruce", 0xE0D8D0, -0.07, 0.0, -0.07, 0.07, 2.7, 0.07);
        // the mountains around, and home on one of them
        double[][] far = {{19, -17, 7, 9}, {27, -4, 8, 12}, {23, 9, 7, 7}, {12, -27, 7, 6}, {-2, -29, 8, 11}, {30, -19, 7, 13}};
        for (double[] m : far) {
            for (int k = 0; k < 9; ++k) {
                double w = m[2] * (1.0 - k / 9.0) + 0.4, u = BASE + k * (m[3] - BASE) / 9.0, h = (m[3] - BASE) / 9.0;
                s.from(m[0], u, m[1], k * 17.0, 0.0, 0.0);
                s.box(k > 5 && kind != DAWN ? "snow" : "stone", kind == STORM ? 0x705868 : 0xC8D0E0, -w, 0.0, -w, w, h + 0.1, w);
            }
        }
        castle(s, 12.0, 6.0, -27.0, 1.0, kind == STORM);
        s.lamp(kind == DAWN ? 20.0 : 4.0, 14.0, kind == STORM ? -20.0 : 8.0, 40.0f, kind == STORM ? 0xFF5040 : SUN, 0.45f, 0.0f);
        return s;
    }

    /** Far away: towers with pointed roofs and windows that are lit at night. */
    static void castle(StorySet s, double r, double u, double f, double k, boolean lit) {
        double[][] towers = {{0, 0, 1.0, 5.0}, {-1.9, 0.6, 0.7, 3.4}, {1.8, 0.4, 0.75, 3.9}, {0.8, 1.2, 0.5, 2.8}, {-0.9, 1.3, 0.45, 2.4}};
        int wall = lit ? 0x584858 : 0xB8B8C4;
        s.from(r, u, f, 0.0, 0.0, 0.0);
        s.box("stonebrick", wall, -2.6 * k, -0.6, -0.8 * k, 2.6 * k, 1.8 * k, 1.0 * k);
        for (double[] t : towers) {
            double x = t[0] * k, z = t[1] * k, w = t[2] * k * 0.6, h = t[3] * k;
            s.box("stonebrick", wall, x - w, 0.0, z - w, x + w, h, z + w);
            for (int i = 0; i < 4; ++i) {
                double q = w * (1.25 - i * 0.32);
                s.box("wool_colored_blue", lit ? 0x504860 : 0x90A0D0, x - q, h + i * 0.35 * k, z - q, x + q, h + (i + 1) * 0.35 * k, z + q);
            }
            if (lit) {
                s.bright("glowstone", 0xFFC878, x - 0.07 * k, h * 0.72, z + w, x + 0.07 * k, h * 0.72 + 0.24 * k, z + w + 0.02);
                s.bright("glowstone", 0xFFC878, x - 0.07 * k, h * 0.4, z + w, x + 0.07 * k, h * 0.4 + 0.24 * k, z + w + 0.02);
            }
        }
    }

    // ------------------------------------------------------------------------------------------ the scriptorium

    static StorySet library(int kind) {
        StorySet s = new StorySet();
        Random rnd = new Random(21L);
        s.ambient = kind == DUST ? new float[]{0.42f, 0.40f, 0.38f} : kind == COPIES ? new float[]{0.27f, 0.22f, 0.36f} : new float[]{0.30f, 0.25f, 0.29f};
        s.low = kind == DUST ? 0xFFDCA8 : 0x201828;
        s.high = kind == DUST ? 0x9CC0E8 : 0x0C0814;
        for (int r = -5; r <= 5; ++r) {
            for (int f = -5; f <= 5; ++f) {
                s.put(r, -1, f, (r + f & 1) == 0 ? stone(BlockStone.EnumType.ANDESITE_SMOOTH) : planks(BlockPlanks.EnumType.DARK_OAK));
                s.put(r, 5, f, planks(BlockPlanks.EnumType.DARK_OAK));
                boolean wall = Math.abs(r) == 5 || Math.abs(f) == 5;
                for (int u = 0; wall && u < 5; ++u) {
                    boolean corner = Math.abs(r) == 5 && Math.abs(f) == 5, gone = kind == DUST && rnd.nextInt(3) == 0;
                    boolean hatch = kind == DUST && r == 5 && Math.abs(f + 1) < 1 && u > 2;
                    if (!hatch) {
                        s.put(r, u, f, corner || u == 4 || Math.abs(r) == 5 && f == 0 ? log(BlockPlanks.EnumType.SPRUCE, BlockLog.EnumAxis.Y) : gone ? planks(BlockPlanks.EnumType.DARK_OAK) : Blocks.BOOKSHELF.getDefaultState());
                    }
                }
            }
        }
        for (double[] m : MIRRORS) {
            // each a little room of its own: whoever sits in it is drawn there by the scene
            s.from(m[0], 0.35, m[1], m[2], 0.0, 0.0);
            s.box("gold_block", 0xB89858, -0.82, 0.0, -0.12, -0.7, 3.2, 0.06);
            s.box("gold_block", 0xB89858, 0.7, 0.0, -0.12, 0.82, 3.2, 0.06);
            s.box("gold_block", 0xB89858, -0.82, 3.1, -0.12, 0.82, 3.24, 0.06);
            s.box("gold_block", 0xB89858, -0.82, -0.06, -0.12, 0.82, 0.08, 0.06);
            s.box("concrete_silver", kind == COPIES ? 0x9080C8 : kind == DUST ? 0x807C74 : 0x8890A8, -0.7, 0.08, -0.1, 0.7, 3.1, -0.06);
            if (kind != DUST) {
                s.box("concrete_white", kind == COPIES ? 0xC8B8FF : 0xB8C4E0, -0.5, 1.7, -0.058, -0.42, 2.9, -0.055);
                s.box("concrete_white", kind == COPIES ? 0xC8B8FF : 0xB8C4E0, -0.34, 2.1, -0.058, -0.3, 2.9, -0.055);
            }
        }
        // her desk, and the chair behind it
        s.from(0.0, 0.0, -0.4, 0.0, 0.0, 0.0);
        s.box("planks_big_oak", 0xFFFFFF, -1.2, 0.76, -0.5, 1.2, 0.86, 0.5);
        for (int k = -1; k <= 1; k += 2) {
            s.box("planks_big_oak", 0xE8E0D8, k * 1.02 - 0.12, 0.0, -0.42, k * 1.02 + 0.12, 0.76, 0.42);
        }
        s.box("wool_colored_white", kind == DUST ? 0xA89C84 : 0xF0E4C8, -0.32, 0.86, -0.3, 0.3, 0.875, 0.3);
        for (int i = 0; i < 6; ++i) {
            s.box("coal_block", 0x807870, -0.24, 0.875, -0.24 + i * 0.08, 0.02 + i * 5 % 4 * 0.06, 0.88, -0.215 + i * 0.08);
        }
        if (kind != DUST) {
            // the one line that matters
            s.box("wool_colored_red", 0xFFFFFF, -0.24, 0.875, 0.22, 0.12, 0.882, 0.25);
        }
        s.box("coal_block", 0xFFFFFF, 0.5, 0.86, -0.1, 0.62, 0.98, 0.02);
        s.box("wool_colored_white", 0xFFFFFF, 0.55, 0.98, -0.05, 0.57, 1.3, -0.03);
        for (int i = 0; i < 3; ++i) {
            s.box("wool_colored_" + (i == 0 ? "red" : i == 1 ? "green" : "brown"), 0xB0B0B0, -1.05, 0.86 + i * 0.1, -0.35 + i * 0.03, -0.62, 0.95 + i * 0.1, 0.2);
        }
        StoryPlaces.chair(s, 0.0, -1.35, 0.0);
        candle(s, 0.85, 0.86, -0.2, 0.3, kind != DUST);
        candle(s, 0.98, 0.86, -0.45, 0.18, kind != DUST);
        if (kind != DUST) {
            candle(s, -3.0, 1.0, 3.6, 0.4, true);
            s.from(-3.0, 0.0, 3.6, 0.0, 0.0, 0.0);
            s.box("log_spruce", 0xFFFFFF, -0.05, 0.0, -0.05, 0.05, 1.0, 0.05);
        }
        for (int i = 0; i < (kind == NIGHT ? 9 : 90); ++i) {
            // drafts that would not do
            double r = rnd.nextDouble() * 8.4 - 4.2, f = rnd.nextDouble() * 8.4 - 4.2;
            s.from(r, 0.0, f, rnd.nextInt(180), 0.0, 0.0);
            double u = kind == COPIES ? rnd.nextInt(5) * 0.02 : 0.0;
            s.box("wool_colored_white", kind == DUST ? 0xA09478 : 0xE8DCC0, -0.17, u, -0.23, 0.17, u + 0.012, 0.23);
        }
        for (int i = 0; kind == COPIES && i < 9; ++i) {
            double a = i * 0.8 + 0.4;
            s.from(Math.sin(a) * 2.6, 0.0, Math.cos(a) * 2.0 - 0.6, i * 40.0, 0.0, 0.0);
            s.box("wool_colored_white", 0xE8DCC0, -0.2, 0.0, -0.26, 0.2, 0.25 + i % 4 * 0.2, 0.26);
        }
        for (int i = 0; kind == DUST && i < 14; ++i) {
            s.put(i % 2 == 0 ? -4 : 4, i * 3 % 4 + 1, i % 9 - 4, Blocks.WEB.getDefaultState());
        }
        if (kind == DUST) {
            s.lamp(3.4, 3.8, -1.0, 8.0f, SUN, 0.9f, 0.0f);
            s.lamp(0.0, 1.0, -0.4, 3.5f, SUN, 0.4f, 0.0f);
        } else {
            s.lamp(0.0, 2.4, 0.4, 6.0f, kind == COPIES ? 0xA070FF : CANDLE, 0.35f, 0.0f);
        }
        return s;
    }

    // ------------------------------------------------------------------------------------------ the roof

    static StorySet tower() {
        StorySet s = new StorySet();
        Random rnd = new Random(3L);
        s.ambient = new float[]{0.40f, 0.38f, 0.50f};
        s.low = 0x6A3040;
        s.high = 0x141432;
        s.moon = 0xFFD8D0;
        s.stars = true;
        for (int r = -8; r <= 8; ++r) {
            for (int f = -8; f <= 8; ++f) {
                double d = Math.hypot(r, f);
                if (d < 7.5) {
                    s.put(r, -1, f, d < 2.0 ? stone(BlockStone.EnumType.DIORITE_SMOOTH) : d < 3.0 ? stone(BlockStone.EnumType.ANDESITE_SMOOTH) : StoryPlaces.old(rnd));
                }
                if (d >= 6.5 && d < 7.5) {
                    s.put(r, 0, f, StoryPlaces.old(rnd));
                    if ((r + f & 1) == 0) {
                        s.put(r, 1, f, StoryPlaces.old(rnd));
                    }
                }
                for (int u = -9; d >= 6.5 && d < 7.5 && u < -1; ++u) {
                    s.put(r, u, f, StoryPlaces.old(rnd));
                }
            }
        }
        // a light in the floor: the room below
        s.from(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        s.box("log_spruce", 0xFFFFFF, -0.85, 0.0, -0.85, 0.85, 0.08, 0.85);
        s.bright("glowstone", 0xFFD090, -0.72, 0.08, -0.72, 0.72, 0.09, 0.72);
        for (int i = -1; i <= 1; ++i) {
            s.box("log_spruce", 0xFFFFFF, i * 0.36 - 0.03, 0.09, -0.75, i * 0.36 + 0.03, 0.12, 0.75);
            s.box("log_spruce", 0xFFFFFF, -0.75, 0.09, i * 0.36 - 0.03, 0.75, 0.12, i * 0.36 + 0.03);
        }
        s.lamp(0.0, 0.5, 0.0, 4.0f, CANDLE, 0.75f, 0.0f);
        for (int i = 0; i < 4; ++i) {
            double a = Math.PI / 4.0 + Math.PI * i / 2.0, r = Math.sin(a) * 5.6, f = Math.cos(a) * 5.6;
            s.from(r, 0.0, f, 45.0, 0.0, 0.0);
            s.box("stonebrick_carved", 0xFFFFFF, -0.3, 0.0, -0.3, 0.3, 0.8, 0.3);
            s.box("iron_block", 0x505458, -0.26, 0.8, -0.26, 0.26, 0.95, 0.26);
            flames(s, r, 0.92, f, 0.55);
            s.lamp(r, 1.4, f, 5.0f, FIRE, 0.6f, 0.7f);
        }
        // the roofs of the palace below
        for (int i = 0; i < 7; ++i) {
            double a = Math.toRadians(100.0 + i * 27.0), d = 15.0 + i * 3 % 5 * 1.6, r = Math.sin(a) * d, f = Math.cos(a) * d, w = 1.7 + i % 3 * 0.5, h = 1.0 - i * 2 % 5;
            s.from(r, 0.0, f, i * 20.0, 0.0, 0.0);
            s.box("stonebrick", 0x88808C, -w, -10.0, -w, w, h, w);
            for (int k = 0; k < 6; ++k) {
                double q = w * (1.2 - k * 0.2);
                s.box("wool_colored_blue", 0x7078A0, -q, h + k * 0.6, -q, q, h + (k + 1) * 0.6, q);
            }
            s.bright("glowstone", 0xFFC070, -0.2, h - 1.6, w, 0.2, h - 0.9, w + 0.02);
            s.bright("glowstone", 0xFFC070, -0.2, h - 1.6, -w - 0.02, 0.2, h - 0.9, -w);
        }
        return s;
    }

    // ------------------------------------------------------------------------------------------ the market street

    /** The street Nell knows by heart, on the night that never ended; dawn is another street, one that got its morning. */
    static StorySet street(boolean dawn) {
        StorySet s = new StorySet();
        Random rnd = new Random(dawn ? 92L : 91L);
        s.ambient = dawn ? new float[]{0.60f, 0.55f, 0.52f} : new float[]{0.42f, 0.28f, 0.31f};
        s.low = dawn ? 0xFFD49C : 0x9A2014;
        s.high = dawn ? 0x8CB4E8 : 0x260810;
        s.moon = dawn ? 0 : 0xFF5A42;
        s.stars = !dawn;
        for (int f = -17; f <= 12; ++f) {
            for (int r = -4; r <= 4; ++r) {
                s.put(r, -1, f, rnd.nextInt(4) == 0 ? Blocks.GRAVEL.getDefaultState() : rnd.nextInt(4) == 0 ? stone(BlockStone.EnumType.ANDESITE) : Blocks.COBBLESTONE.getDefaultState());
            }
        }
        BlockPlanks.EnumType[] woods = {BlockPlanks.EnumType.SPRUCE, BlockPlanks.EnumType.BIRCH, BlockPlanks.EnumType.OAK, BlockPlanks.EnumType.DARK_OAK};
        for (int k = -1; k <= 1; k += 2) {
            for (int i = 0; i < 6; ++i) {
                house(s, k, 9 - i * 5, 4 + (i * 3 + (k > 0 ? 1 : 0)) % 3, woods[(i + (k > 0 ? 2 : 0)) % 4], dawn, !dawn && k < 0 && i == 2, rnd);
            }
        }
        // the well
        s.from(1.7, 0.0, -2.2, 0.0, 0.0, 0.0);
        for (int i = 0; i < 8; ++i) {
            double a = Math.PI * i / 4.0;
            s.from(1.7 + Math.sin(a) * 0.72, 0.0, -2.2 + Math.cos(a) * 0.72, i * 45.0, 0.0, 0.0);
            s.box(i % 3 == 0 ? "cobblestone_mossy" : "cobblestone", 0xFFFFFF, -0.32, 0.0, -0.14, 0.32, 0.85, 0.14);
        }
        s.from(1.7, 0.0, -2.2, 0.0, 0.0, 0.0);
        s.box("wool_colored_blue", 0x303848, -0.6, 0.3, -0.6, 0.6, 0.31, 0.6);
        for (int k = -1; k <= 1; k += 2) {
            s.box("log_spruce", 0xFFFFFF, k * 0.75 - 0.07, 0.0, -0.07, k * 0.75 + 0.07, 2.1, 0.07);
            s.from(1.7, 2.1, -2.2 + k * 0.38, 0.0, k * 35.0, 0.0);
            s.box("planks_spruce", 0xE0D8D0, -1.0, 0.0, -0.5, 1.0, 0.06, 0.5);
            s.from(1.7, 0.0, -2.2, 0.0, 0.0, 0.0);
        }
        s.box("log_spruce", 0xFFFFFF, -0.7, 1.7, -0.05, 0.7, 1.8, 0.05);
        s.box("wool_colored_brown", 0xD0C0A0, -0.02, 0.9, -0.02, 0.02, 1.7, 0.02);
        s.box("planks_oak", 0xFFFFFF, -0.14, 0.62, -0.14, 0.14, 0.92, 0.14);
        // stalls with striped roofs
        double[][] stalls = {{-2.6, -7.0, 90.0}, {2.7, -7.6, -90.0}, {-2.7, 2.2, 90.0}};
        for (int i = 0; i < stalls.length; ++i) {
            double[] t = stalls[i];
            s.from(t[0], 0.0, t[1], t[2], 0.0, 0.0);
            s.box("planks_oak", 0xFFFFFF, -0.95, 0.0, -0.35, 0.95, 0.85, 0.35);
            s.box("log_oak", 0xFFFFFF, -1.0, 0.0, -0.4, -0.9, 2.2, -0.3);
            s.box("log_oak", 0xFFFFFF, 0.9, 0.0, -0.4, 1.0, 2.2, -0.3);
            s.box("log_oak", 0xFFFFFF, -1.0, 0.0, 0.5, -0.9, 1.95, 0.6);
            s.box("log_oak", 0xFFFFFF, 0.9, 0.0, 0.5, 1.0, 1.95, 0.6);
            for (int b = 0; b < 7; ++b) {
                s.box(b % 2 == 0 ? "wool_colored_white" : i == 1 ? "wool_colored_green" : "wool_colored_red", 0xE0D8D0, -1.05 + b * 0.3, 1.95, -0.5, -0.75 + b * 0.3, 2.02, 0.75);
                String[] goods = {"hay_block_side", "melon_side", "wool_colored_orange", "pumpkin_side"};
                if (b < 6) {
                    s.box(goods[(b + i) % 4], 0xF0F0F0, -0.85 + b * 0.29, 0.85, -0.15, -0.63 + b * 0.29, 1.03, 0.1);
                }
            }
        }
        if (!dawn) {
            // lights across the street for the feast that was to be the next day
            for (int k = 0; k < 3; ++k) {
                double f = 1.0 - k * 5.0;
                for (int i = 0; i < 9; ++i) {
                    double r = -3.6 + i * 0.9, u = 4.0 - Math.sin(Math.PI * i / 8.0) * 0.7;
                    s.from(r, u, f, 0.0, 0.0, 0.0);
                    s.box("wool_colored_brown", 0xB0A080, -0.45, 0.13, -0.01, 0.45, 0.15, 0.01);
                    if (i % 2 == 1) {
                        s.bright("glowstone", i % 4 == 1 ? 0xFFB060 : 0xFF7050, -0.09, -0.12, -0.09, 0.09, 0.1, 0.09);
                    }
                }
                s.lamp(-1.6, 3.3, f, 5.0f, FIRE, 0.42f, 0.5f);
                s.lamp(1.6, 3.3, f, 5.0f, FIRE, 0.42f, 0.5f);
            }
            // the palace at the end of it
            castle(s, 0.0, 3.0, -30.0, 3.0, true);
        } else {
            castle(s, -6.0, 1.0, -38.0, 1.4, false);
            s.lamp(6.0, 12.0, -14.0, 30.0f, SUN, 0.6f, 0.0f);
        }
        return s;
    }

    /** The front of a house on the left (-1) or right side, five wide around f. */
    private static void house(StorySet s, int side, int f0, int tall, BlockPlanks.EnumType wood, boolean dawn, boolean bakery, Random rnd) {
        IBlockState post = log(BlockPlanks.EnumType.SPRUCE, BlockLog.EnumAxis.Y);
        for (int f = f0 - 2; f <= f0 + 2; ++f) {
            for (int u = 0; u < tall; ++u) {
                boolean door = f == f0 + 1 && u < 2, pane = (f == f0 - 1 && u == 1 || (f == f0 - 1 || f == f0 + 1) && u == 3) && u < tall - 1;
                // the upper floor stands out over the street
                int r = side * (u > 2 ? 4 : 5);
                if (bakery && u < 2 && f > f0 - 2 && f < f0 + 2) {
                    continue;
                }
                if (door) {
                    s.put(side * 6, u, f, Blocks.COAL_BLOCK.getDefaultState());
                } else if (!pane) {
                    s.put(r, u, f, f == f0 - 2 || f == f0 + 2 ? post : u == 0 ? Blocks.COBBLESTONE.getDefaultState() : planks(wood));
                }
                double x = side * (u > 2 ? 3.5 : 4.5);
                if (door && u == 0) {
                    s.from(x + side * 0.12, 0.0, f, side < 0 ? 90.0 : -90.0, 0.0, 0.0);
                    s.box("planks_big_oak", 0xFFFFFF, -0.48, 0.0, -0.05, 0.48, 1.95, 0.05);
                    s.box("iron_block", 0x606468, 0.28, 0.95, 0.05, 0.36, 1.05, 0.1);
                } else if (pane) {
                    boolean lit = !dawn && rnd.nextInt(4) > 0;
                    s.from(x + side * 0.2, u, f, side < 0 ? 90.0 : -90.0, 0.0, 0.0);
                    if (lit) {
                        s.bright("glowstone", 0xFFB868, -0.5, 0.0, -0.02, 0.5, 1.0, 0.0);
                    } else {
                        s.box("coal_block", dawn ? 0x908070 : 0x806870, -0.5, 0.0, -0.02, 0.5, 1.0, 0.0);
                    }
                    s.box("log_spruce", 0xFFFFFF, -0.04, 0.0, 0.0, 0.04, 1.0, 0.06);
                    s.box("log_spruce", 0xFFFFFF, -0.5, 0.46, 0.0, 0.5, 0.54, 0.06);
                    // shutters: open in the morning
                    for (int k = -1; k <= 1; k += 2) {
                        s.box("planks_" + (dawn ? "acacia" : "spruce"), 0xE0E0E0, k * (dawn || lit ? 0.77 : 0.25) - 0.25, -0.05, 0.16, k * (dawn || lit ? 0.77 : 0.25) + 0.25, 1.05, 0.22);
                    }
                    if (dawn && u > 2) {
                        s.box("planks_spruce", 0xFFFFFF, -0.5, -0.24, 0.2, 0.5, -0.04, 0.46);
                        for (int i = 0; i < 5; ++i) {
                            s.box("wool_colored_" + (i % 2 == 0 ? "red" : "yellow"), 0xFFFFFF, -0.42 + i * 0.18, -0.04, 0.26, -0.32 + i * 0.18, 0.1, 0.38);
                        }
                    }
                }
            }
            for (int r = 4; r <= 6; ++r) {
                s.put(side * r, tall + r - 4, f, planks(BlockPlanks.EnumType.DARK_OAK));
                s.put(side * r, 3, f, r == 4 && tall > 3 ? s.getBlockState(new net.minecraft.util.math.BlockPos(-side * r, 3, f)) : planks(wood));
            }
        }
        if (bakery) {
            for (int f = f0 - 1; f <= f0 + 1; ++f) {
                for (int u = 0; u < 3; ++u) {
                    if (f != f0 || u == 2) {
                        s.put(side * 6, u, f, Blocks.BRICK_BLOCK.getDefaultState());
                    }
                }
                s.put(side * 6, -1, f, Blocks.COBBLESTONE.getDefaultState());
            }
            s.put(side * 7, 0, f0, Blocks.BRICK_BLOCK.getDefaultState());
            s.put(side * 7, 1, f0, Blocks.BRICK_BLOCK.getDefaultState());
            flames(s, side * 6.0, 0.3, f0, 0.8);
            s.lamp(side * 5.0, 0.9, f0, 5.5f, 0xFF9A48, 0.95f, 0.8f);
            s.from(side * 4.4, 0.0, f0, side < 0 ? 90.0 : -90.0, 0.0, 0.0);
            s.box("planks_oak", 0xFFFFFF, -1.4, 0.78, -0.25, 1.4, 0.88, 0.3);
            for (int i = 0; i < 9; ++i) {
                // the last three are burnt at the edges
                s.box("hay_block_side", i > 5 ? 0x605040 : 0xE8B070, -1.25 + i * 0.29, 0.88, -0.1, -1.03 + i * 0.29, 1.02, 0.18);
            }
            // the sign: a loaf
            s.from(side * 3.3, 2.35, f0 + 1.4, 0.0, 0.0, 0.0);
            s.box("log_spruce", 0xFFFFFF, -0.4, 0.55, -0.03, 0.4, 0.62, 0.03);
            s.box("planks_oak", 0xFFFFFF, -0.32, 0.0, -0.03, 0.32, 0.45, 0.03);
            s.box("hay_block_side", 0xE8B070, -0.22, 0.12, -0.05, 0.22, 0.32, 0.05);
        }
    }

    // ------------------------------------------------------------------------------------------ the oak

    /** The same hill twice: at dusk with a tree that has outlived everything, and one noon when it was as high as a knee. */
    static StorySet oak(boolean young) {
        StorySet s = new StorySet();
        Random rnd = new Random(1600L);
        s.ambient = young ? new float[]{0.74f, 0.72f, 0.66f} : new float[]{0.44f, 0.38f, 0.46f};
        s.low = young ? 0xD8ECFF : 0xE88850;
        s.high = young ? 0x5C9CE8 : 0x2C2C58;
        s.stars = !young;
        s.moon = young ? 0 : 0xFFF0DC;
        s.moonUp = 30.0f;
        s.moonSide = 38.0f;
        for (int r = -16; r <= 16; ++r) {
            for (int f = -16; f <= 16; ++f) {
                double d = Math.hypot(r, f);
                if (d > 16.4) {
                    continue;
                }
                int h = d < 9.0 ? 0 : -(int) ((d - 8.0) * 0.6);
                s.put(r, h - 1, f, Blocks.GRASS.getDefaultState());
                s.put(r, h - 2, f, Blocks.DIRT.getDefaultState());
                if (d > (young ? 1.6 : 3.4) && !(young && f > -1 && f < 5 && Math.abs(r) < 3) && Math.hypot(r, f - 5.4) > 2.6 && rnd.nextInt(young ? 3 : 5) == 0) {
                    s.put(r, h, f, young && rnd.nextInt(3) == 0 ? Blocks.RED_FLOWER.getStateFromMeta(rnd.nextInt(2) == 0 ? 8 : 3) : Blocks.TALLGRASS.getStateFromMeta(1));
                }
            }
        }
        castle(s, -13.0, -1.0, -27.0, 1.9, false);
        if (young) {
            s.from(0.0, 0.0, 0.0, 15.0, 0.0, 2.0);
            s.box("log_oak", 0xFFFFFF, -0.025, 0.0, -0.025, 0.025, 0.52, 0.025);
            s.box("leaves_oak", 0x80C050, -0.16, 0.36, -0.14, 0.16, 0.6, 0.14);
            s.box("leaves_oak", 0x90D060, -0.1, 0.56, -0.1, 0.1, 0.7, 0.1);
            s.from(0.14, 0.0, 0.0, 0.0, 0.0, 0.0);
            s.box("planks_birch", 0xFFFFFF, -0.02, 0.0, -0.02, 0.02, 0.85, 0.02);
            s.box("wool_colored_red", 0xFFFFFF, -0.16, 0.4, -0.03, 0.03, 0.44, 0.03);
            s.from(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
            s.box("dirt", 0xD8C8B8, -0.4, 0.0, -0.4, 0.4, 0.05, 0.4);
            s.from(0.8, 0.0, 0.35, 30.0, 0.0, 0.0);
            s.box("iron_block", 0xB0B4BC, -0.14, 0.0, -0.14, 0.14, 0.32, 0.14);
            s.box("iron_block", 0xB0B4BC, 0.14, 0.18, -0.03, 0.34, 0.24, 0.03);
            s.lamp(10.0, 16.0, 8.0, 40.0f, 0xFFF4D8, 0.5f, 0.0f);
            return s;
        }
        trunk(s, rnd);
        // a swing for two that nobody has used in a long time: one rope is gone
        s.from(-3.0, 0.0, 0.9, 0.0, 0.0, 0.0);
        s.box("wool_colored_brown", 0xC0B090, -0.45, 0.55, -0.02, -0.41, 4.2, 0.02);
        s.from(-3.44, 0.55, 0.9, 0.0, 0.0, -38.0);
        s.box("planks_oak", 0xC0B8B0, 0.0, -0.05, -0.16, 0.95, 0.02, 0.16);
        s.lamp(-12.0, 5.0, -22.0, 42.0f, 0xFF9A60, 0.75f, 0.0f);
        s.lamp(0.35, 0.9, 4.7, 8.0f, FIRE, 0.7f, 0.0f);
        return s;
    }

    /** Night, first light, sunrise, morning: sky below and above, the light on things. */
    private static final int[][] SKY = {{0x3C4468, 0x0C1230}, {0xA8647C, 0x232E60}, {0xF89850, 0x4A5C98}, {0xFFDC98, 0x84B0E8}};
    private static final float[][] LIGHT = {{0.27f, 0.32f, 0.48f}, {0.40f, 0.37f, 0.48f}, {0.80f, 0.60f, 0.50f}, {1.0f, 0.88f, 0.72f}};

    /** How far the day has come on that hill, from 0 to 1. */
    static void day(StorySet s, float d) {
        float u = Math.max(0.0f, Math.min(2.999f, d * 3.0f));
        int i = (int) u;
        float k = u - i;
        s.low = blend(SKY[i][0], SKY[i + 1][0], k);
        s.high = blend(SKY[i][1], SKY[i + 1][1], k);
        for (int c = 0; c < 3; ++c) {
            s.ambient[c] = LIGHT[i][c] + (LIGHT[i + 1][c] - LIGHT[i][c]) * k;
        }
        s.starlight = Math.max(0.0f, 1.0f - d * 2.2f);
        s.sunUp = -9.0f + d * 17.0f;
        s.sunGlow = 1.0f - Math.max(0.0f, d - 0.6f) * 1.6f;
        s.sun = d < 0.2f ? 0 : blend(blend(0x000000, 0xFF7030, Math.min(1.0f, (d - 0.2f) * 3.0f)), 0xFFE0A0, Math.max(0.0f, d - 0.5f) * 2.0f);
        s.dim();
    }

    private static int blend(int a, int b, float k) {
        int r = 0;
        for (int sh = 0; sh < 24; sh += 8) {
            r |= Math.round((a >> sh & 255) + ((b >> sh & 255) - (a >> sh & 255)) * k) << sh;
        }
        return r;
    }

    /**
     * The far side of that hill, where it looks east over all the places of the story: the street, the palace, the road
     * past the graves. Two sit at the edge of it; forward is where the sun comes up.
     */
    static StorySet dawn() {
        StorySet s = new StorySet();
        Random rnd = new Random(8L);
        s.ambient = new float[3];
        s.keep = s.stars = true;
        day(s, 0.0f);
        for (int r = -15; r <= 15; ++r) {
            for (int f = -11; f <= 9; ++f) {
                int h = -(int) Math.max(Math.max(0.0, (f - 1.4) * 1.1), (Math.abs(r) - 8.0) * 0.6);
                s.put(r, h - 1, f, Blocks.GRASS.getDefaultState());
                s.put(r, h - 2, f, Blocks.DIRT.getDefaultState());
                if ((Math.abs(r) > 3 || f < -6) && rnd.nextInt(4) == 0) {
                    s.put(r, h, f, rnd.nextInt(5) == 0 ? Blocks.RED_FLOWER.getStateFromMeta(rnd.nextInt(2) == 0 ? 8 : 3) : Blocks.TALLGRASS.getStateFromMeta(1));
                }
            }
        }
        s.base(-4.6, 0.0, -4.6);
        trunk(s, rnd);
        s.base(0.0, 0.0, 0.0);
        s.from(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        // the valley, darker toward its edges
        for (int r = -36; r < 36; r += 4) {
            for (int f = 8; f < 38; f += 3) {
                int g = 0x60 + rnd.nextInt(0x18);
                s.box("grass_top", g - 0x18 << 16 | g + 0x18 << 8 | 0x3C, r, -5.0, f, r + 4, -5.0, f + 3);
            }
        }
        for (int i = 0; i < 15; ++i) {
            // the road from the graves into the street
            double f = 9.0 + i * 1.4, r = Math.sin(i * 0.42) * 2.2 + 2.0;
            s.from(r, 0.0, f, i * 9.0, 0.0, 0.0);
            s.box("gravel", 0xB8A898, -0.7, -5.0, -0.9, 0.7, -4.97, 0.9);
        }
        for (int i = 0; i < 26; ++i) {
            // the town on both sides of it
            int row = i / 2;
            double side = i % 2 == 0 ? -1.0 : 1.0, f = 13.0 + row % 7 * 2.7 + rnd.nextDouble(), r = side * (3.2 + row / 7 * 4.0 + rnd.nextDouble() * 0.7) + 1.4, w = 1.05 + rnd.nextDouble() * 0.35, h = 1.3 + rnd.nextInt(3) * 0.45;
            s.from(r, -5.0, f, rnd.nextInt(21) - 10 + (side < 0.0 ? 0.0 : 180.0), 0.0, 0.0);
            s.box(new String[]{"planks_spruce", "planks_birch", "planks_oak", "planks_big_oak"}[rnd.nextInt(4)], 0xD8D0C8, -w, 0.0, -w * 0.8, w, h, w * 0.8);
            s.box("log_spruce", 0xC8C0B8, -w - 0.04, 0.0, -w * 0.84, -w + 0.1, h, w * 0.84);
            s.box("log_spruce", 0xC8C0B8, w - 0.1, 0.0, -w * 0.84, w + 0.04, h, w * 0.84);
            for (int k = 0; k < 4; ++k) {
                double q = w * 0.95 - k * 0.24;
                s.box("planks_big_oak", 0xB89888, -w - 0.15, h + k * 0.2, -q, w + 0.15, h + 0.2 + k * 0.2, q);
            }
            s.box("brick", 0xD8C8C0, w * 0.4, h, -0.18, w * 0.4 + 0.3, h + 1.15, 0.14);
            if (rnd.nextInt(3) > 0) {
                // somebody is up already
                s.bright("glowstone", 0xFFC070, -0.7, 0.6, -w * 0.8 - 0.02, -0.2, 1.2, -w * 0.8);
                s.bright("glowstone", 0xFFC070, 0.2, 0.6, w * 0.8, 0.7, 1.2, w * 0.8 + 0.02);
            }
            if (i % 5 == 0) {
                // and has lit the stove
                for (int k = 0; k < 5; ++k) {
                    double q = 0.07 + k * 0.025;
                    s.from(r + w * 0.4 + 0.15 + k * k * 0.03, -5.0 + h + 1.35 + k * 0.42, f, k * 31.0, 0.0, 0.0);
                    s.box("wool_colored_white", 0xE4E0E8, -q, -q, -q, q, q, q);
                }
            }
        }
        castle(s, -12.0, -4.2, 29.0, 1.5, false);
        for (int i = 0; i < 30; ++i) {
            // trees along the foot of the hill and behind the houses
            double r = -34.0 + i * 2.35 + rnd.nextDouble(), f = i % 2 == 0 ? 11.0 + Math.abs(r) * 0.25 : 33.0, w = 0.8 + rnd.nextDouble() * 0.7;
            if (Math.abs(r - 1.5) < (i % 2 == 0 ? 8.0 : 1.0) || i % 2 != 0 && Math.abs(r + 13.5) < 5.0) {
                continue;
            }
            s.from(r, -5.0, f, rnd.nextInt(90), 0.0, 0.0);
            s.box("log_oak", 0xB0A8A0, -0.16, 0.0, -0.16, 0.16, 1.4, 0.16);
            s.box("leaves_oak", 0x587838, -w, 1.1, -w, w, 1.1 + w * 1.3, w);
            s.box("leaves_oak", 0x688840, -w * 0.6, 1.1 + w * 1.3, -w * 0.6, w * 0.6, 1.1 + w * 2.0, w * 0.6);
        }
        for (int i = 0; i < 40; ++i) {
            // the mountains, one row pale behind the other; the sun rises where they are lowest
            int row = i % 2;
            double r = -46.0 + i * 2.35, far = Math.min(1.0, Math.abs(r - 1.0) / 32.0), h = 6.0 + row * 1.1 + far * 4.2 + rnd.nextDouble() * (0.8 + far * 2.4), w = 2.2 + rnd.nextDouble() * 1.6;
            for (int k = 0; k < 5; ++k) {
                s.from(r + rnd.nextDouble() * 0.5, -5.0, 37.0 + row * 1.6, rnd.nextInt(12) - 6, 0.0, 0.0);
                s.box("wool_colored_silver", row == 0 ? 0x8E9AC0 : 0xBCC4E4, -w * (1.0 - k * 0.17), k == 0 ? 0.0 : h * (0.6 + k * 0.08), -0.8, w * (1.0 - k * 0.17), h * (0.68 + k * 0.08), 0.8);
            }
        }
        return s;
    }

    private static void trunk(StorySet s, Random rnd) {
        int bark = 0xD0C4BC;
        for (int i = 0; i < 6; ++i) {
            // built up of turned slabs, so that it looks grown
            double w = 1.25 - i * 0.12;
            s.from(Math.sin(i * 1.3) * 0.1, i * 1.05 - 0.1, Math.cos(i * 1.7) * 0.1, i * 23.0, 0.0, i * 1.5 - 3.0);
            s.box("log_oak", bark, -w, 0.0, -w, w, 1.2, w);
            s.from(Math.sin(i * 1.3) * 0.1, i * 1.05 - 0.1, Math.cos(i * 1.7) * 0.1, i * 23.0 + 45.0, 0.0, 0.0);
            s.box("log_oak", bark, -w * 0.98, 0.0, -w * 0.98, w * 0.98, 1.15, w * 0.98);
        }
        for (int i = 0; i < 9; ++i) {
            // roots
            s.from(Math.sin(i * 0.7) * 1.0, 0.45, Math.cos(i * 0.7) * 1.0, Math.toDegrees(i * 0.7), 72.0 + i % 3 * 5.0, 0.0);
            s.box("log_oak", bark, -0.22, 0.0, -0.2, 0.22, 1.5 + i % 3 * 0.4, 0.2);
        }
        double[][] arms = {{95, 62, 4.6, 0.42}, {-92, 58, 4.4, 0.45}, {20, 52, 4.0, 0.4}, {175, 56, 4.6, 0.42}, {-35, 30, 4.4, 0.42}, {130, 28, 4.6, 0.4}, {-140, 48, 4.4, 0.4}, {55, 24, 4.2, 0.36}};
        for (int i = 0; i < arms.length; ++i) {
            double a = Math.toRadians(arms[i][0]), t = Math.toRadians(arms[i][1]), len = arms[i][2], from = 4.4 + i % 4 * 0.45;
            s.from(Math.sin(a) * 0.4, from, Math.cos(a) * 0.4, arms[i][0], arms[i][1], 0.0);
            s.box("log_oak", bark, -arms[i][3], 0.0, -arms[i][3], arms[i][3], len * 0.55, arms[i][3]);
            s.box("log_oak", bark, -arms[i][3] * 0.62, len * 0.55, -arms[i][3] * 0.62, arms[i][3] * 0.62, len, arms[i][3] * 0.62);
            double er = Math.sin(a) * (0.4 + Math.sin(t) * len), eu = from + Math.cos(t) * len, ef = Math.cos(a) * (0.4 + Math.sin(t) * len);
            for (int k = 0; k < 6; ++k) {
                double w = 0.9 + rnd.nextDouble() * 0.7;
                s.from(er + rnd.nextDouble() * 3.0 - 1.5, eu + rnd.nextDouble() * 1.8 - 0.7, ef + rnd.nextDouble() * 3.0 - 1.5, rnd.nextInt(90), rnd.nextInt(20) - 10, 0.0);
                s.box("leaves_oak", new int[]{0xB88A3C, 0xA87034, 0xC89A48, 0x8A7038}[rnd.nextInt(4)], -w, -w * 0.45, -w, w, w * 0.45, w);
            }
        }
        for (int k = 0; k < 16; ++k) {
            double w = 1.0 + rnd.nextDouble() * 0.8, a = k * 2.39996, d = Math.sqrt(k) * 0.8;
            s.from(Math.sin(a) * d, 8.4 + rnd.nextDouble() * 1.8, Math.cos(a) * d, rnd.nextInt(90), 0.0, rnd.nextInt(16) - 8);
            s.box("leaves_oak", new int[]{0xB88A3C, 0xA87034, 0xC89A48}[rnd.nextInt(3)], -w, -w * 0.45, -w, w, w * 0.45, w);
        }
        for (int i = 0; i < 60; ++i) {
            // leaves on the ground
            double a = i * 2.39996, d = 1.6 + Math.sqrt(i) * 0.75;
            s.from(Math.sin(a) * d, 0.0, Math.cos(a) * d, i * 31.0, 0.0, 0.0);
            s.box("leaves_oak", i % 2 == 0 ? 0xC89A48 : 0xA87034, -0.2, 0.012, -0.2, 0.2, 0.014, 0.2);
        }
    }

    // ------------------------------------------------------------------------------------------ the temple

    /** What the six gods of the king's people were known by: sun, moon, sword, tree, wave, hand. */
    private static final String[] GODS = {
        "....#....|.#..#..#.|..#####..|..#####..|#########|..#####..|..#####..|.#..#..#.|....#....",
        "...####..|..###....|.###.....|.###.....|.###.....|.###.....|..###...#|...#####.|....###..",
        "....#....|....#....|....#....|....#....|....#....|..#####..|....#....|....#....|....#....",
        "...###...|.#######.|#########|#########|.#######.|...###...|....#....|....#....|..#####..",
        ".........|.##......|#..#..##.|....##..#|.........|.##......|#..#..##.|....##..#|.........",
        "..#.#....|..#.#.#..|..#.#.#..|..#.#.#..|#.#####..|#######..|.######..|..#####..|...###..."};

    /** Someone tall under a hood, with nothing in it, holding out both hands to whoever kneels there. */
    private static void god(StorySet s, double r, double f, double turn, int i, boolean ruin) {
        int stone = ruin ? 0x8C9484 : 0xACACBA;
        boolean broken = ruin && i % 2 == 1;
        s.from(r, 0.0, f, turn, 0.0, 0.0);
        s.box("stonebrick", 0xFFFFFF, -0.62, 0.0, -0.62, 0.62, 0.22, 0.62);
        s.box("stonebrick_carved", 0xFFFFFF, -0.5, 0.22, -0.5, 0.5, 1.0, 0.5);
        s.from(r + Math.sin(Math.toRadians(turn)) * 0.53, 0.61, f + Math.cos(Math.toRadians(turn)) * 0.53, turn, 0.0, 0.0);
        s.scaled(0.72, () -> StoryPlaces.sign(s, GODS[i], "gold_block", ruin ? 0x807850 : 0xE0C070, false));
        s.from(r, 1.0, f, turn, 0.0, 0.0);
        s.box("quartz_block_side", stone, -0.42, 0.0, -0.32, 0.42, 0.5, 0.34);
        s.box("quartz_block_side", stone, -0.36, 0.5, -0.28, 0.36, 1.3, 0.28);
        if (broken) {
            // the upper half lies in the grass
            s.from(r * 0.62, 0.3, f + 0.5, turn + 50.0, 80.0, 20.0);
        } else {
            s.from(r, 2.3, f, turn, 0.0, 0.0);
        }
        s.box("quartz_block_side", stone, -0.42, 0.0, -0.26, 0.42, 0.72, 0.26);
        s.box("quartz_block_side", stone, -0.26, 0.72, -0.24, 0.26, 1.28, 0.2);
        s.box("quartz_block_side", stone, -0.3, 1.22, -0.26, 0.3, 1.36, 0.26);
        s.box("quartz_block_side", stone, -0.3, 0.74, 0.12, -0.18, 1.26, 0.26);
        s.box("quartz_block_side", stone, 0.18, 0.74, 0.12, 0.3, 1.26, 0.26);
        s.box("coal_block", 0x303038, -0.18, 0.76, 0.19, 0.18, 1.22, 0.205);
        if (!broken) {
            for (int side = -1; side <= 1; side += 2) {
                double a = Math.toRadians(turn);
                s.from(r + Math.cos(a) * 0.36 * side + Math.sin(a) * 0.2, 2.62, f - Math.sin(a) * 0.36 * side + Math.cos(a) * 0.2, turn, 38.0, 0.0);
                s.box("quartz_block_side", stone, -0.11, -0.11, 0.0, 0.11, 0.11, 0.62);
            }
        }
    }

    /**
     * Where the king asked them all: a nave with six gods and a round window over the altar. When something answers, it looks
     * in through that window. In our time the roof is gone, the floor is broken by what fell on it, and the sky is dark by day.
     */
    static StorySet temple(int kind) {
        StorySet s = new StorySet();
        Random rnd = new Random(1212L);
        boolean ruin = kind == RUIN, eye = kind != PRAYER;
        s.ambient = kind == PRAYER ? new float[]{0.27f, 0.27f, 0.38f} : kind == ANSWER ? new float[]{0.30f, 0.23f, 0.42f} : new float[]{0.50f, 0.44f, 0.62f};
        s.low = ruin ? 0x7A5A90 : kind == ANSWER ? 0x4A2C78 : 0x26305C;
        s.high = ruin ? 0x1C1434 : 0x0A0C22;
        s.stars = true;
        IBlockState smooth = stone(BlockStone.EnumType.ANDESITE_SMOOTH), dark = stone(BlockStone.EnumType.DIORITE_SMOOTH);
        for (int f = -10; f <= 7; ++f) {
            for (int r = -5; r <= 5; ++r) {
                double hole = Math.hypot(r + 0.6, f + 2.2);
                boolean gone = ruin && hole < 1.9;
                if (!gone) {
                    s.put(r, -1, f, ruin && (hole < 2.9 || rnd.nextInt(5) == 0) ? (rnd.nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.GRASS).getDefaultState()
                            : Math.abs(r) <= 1 ? ((r + f & 1) == 0 ? smooth : dark) : brick(rnd, ruin));
                } else {
                    s.put(r, -2, f, (rnd.nextInt(3) == 0 ? Blocks.MAGMA : Blocks.OBSIDIAN).getDefaultState());
                }
                boolean side = Math.abs(r) == 5, back = f == -10, front = f == 7;
                if (side || back || front) {
                    int top = !ruin ? 7 : back ? 5 - Math.abs(r) / 2 + (r & 1) : Math.max(1, 5 - (f * 5 + 63) % 5);
                    for (int u = 0; u <= top; ++u) {
                        boolean window = back && Math.hypot(r, u - 4.5) < 2.3, door = front && Math.abs(r) <= 1 && u < 4;
                        boolean slit = side && Math.floorMod(f, 3) == 1 && u > 2 && u < 6 && f > -9 && f < 6;
                        if (door && !ruin) {
                            s.put(r, u, f, planks(BlockPlanks.EnumType.DARK_OAK));
                        } else if (!window && !door && !slit) {
                            s.put(r, u, f, u == 0 ? StoryPlaces.brick(BlockStoneBrick.EnumType.CHISELED) : brick(rnd, ruin));
                        }
                    }
                }
                if (!ruin && Math.abs(r) < 5 && f > -10 && f < 7) {
                    s.put(r, 8, f, planks(BlockPlanks.EnumType.DARK_OAK));
                }
                if (ruin && !gone && !side && !back && rnd.nextInt(5) == 0) {
                    s.put(r, 0, f, Blocks.TALLGRASS.getStateFromMeta(1));
                }
            }
        }
        for (int i = 0; i < 6; ++i) {
            int side = i % 2 == 0 ? -1 : 1;
            double r = side * 3.75, f = -5.6 + i / 2 * 3.6;
            god(s, r, f, -side * 90.0, i, ruin);
            // a bowl of light before each
            s.from(side * 2.75, 0.0, f, 0.0, 0.0, 0.0);
            s.box("stonebrick", 0xFFFFFF, -0.13, 0.0, -0.13, 0.13, 0.5, 0.13);
            s.box("gold_block", ruin ? 0x807050 : 0xC8A860, -0.22, 0.5, -0.22, 0.22, 0.6, 0.22);
            StorySet.Lamp l = s.lamp(side * 2.75, 0.72, f, 5.4f, CANDLE, 0.75f, 0.75f);
            l.lit = kind == PRAYER;
        }
        // beams, and pillars half in the wall
        for (int f = -8; f <= 5; f += 4) {
            for (int side = -1; side <= 1; side += 2) {
                double high = ruin ? 1.6 + (f * 3 + side * 5 & 3) : 7.4;
                s.from(side * 4.4, 0.0, f + 0.2, 0.0, 0.0, 0.0);
                s.box("stonebrick", 0xF0F0F4, -0.34, 0.0, -0.34, 0.34, 0.4, 0.34);
                s.box("quartz_block_lines", ruin ? 0x909888 : 0xB4B4C0, -0.24, 0.4, -0.24, 0.24, high, 0.24);
            }
            if (!ruin) {
                s.from(0.0, 7.4, f + 0.2, 0.0, 0.0, 0.0);
                s.box("log_big_oak", 0xFFFFFF, -4.6, 0.0, -0.22, 4.6, 0.42, 0.22);
            }
        }
        // the altar, under the window
        s.from(0.0, 0.0, -8.2, 0.0, 0.0, 0.0);
        s.box("stonebrick", 0xFFFFFF, -2.0, 0.0, -0.9, 2.0, 0.2, 1.1);
        s.box("quartz_block_side", ruin ? 0x98A090 : 0xD8D8E0, -1.1, 0.2, -0.45, ruin ? 0.35 : 1.1, 1.0, 0.45);
        if (ruin) {
            s.from(0.95, 0.2, -7.9, 24.0, 0.0, -28.0);
            s.box("quartz_block_side", 0x98A090, -0.4, 0.0, -0.45, 0.4, 0.7, 0.45);
        } else {
            s.box("wool_colored_blue", 0xB0B0D8, -0.5, 0.5, -0.46, 0.5, 1.02, 0.46);
            s.lamp(0.0, 1.3, -7.9, 4.0f, MOONLIGHT, 0.4f, 0.0f);
        }
        // the ring of the window and its spokes
        for (int i = 0; i < 24; ++i) {
            if (ruin && i > 14 && i < 21) {
                continue;
            }
            double a = Math.PI * 2.0 * i / 24.0;
            s.from(Math.sin(a) * 2.35, 4.95 + Math.cos(a) * 2.35, -10.0, 0.0, 0.0, Math.toDegrees(a));
            s.box("stonebrick", ruin ? 0x98A090 : 0xE8E8F0, -0.34, -0.18, -0.55, 0.34, 0.22, 0.6);
        }
        if (!ruin) {
            for (int i = 0; i < 4; ++i) {
                s.from(0.0, 4.95, -10.0, 0.0, 0.0, i * 45.0);
                s.box("stonebrick", 0x707080, -0.05, -2.3, -0.05, 0.05, 2.3, 0.05);
            }
        }
        if (eye) {
            eye(s, ruin ? -2.0 : -1.2, ruin ? 7.4 : 10.0, -26.0, ruin ? 2.9 : 4.0);
            s.lamp(0.0, 4.95, -8.6, 11.0f, 0xB890FF, ruin ? 0.35f : 0.95f, 0.0f);
            s.lamp(0.0, 2.4, -4.0, 9.0f, 0x9070E0, ruin ? 0.0f : 0.5f, 0.0f);
        } else {
            s.lamp(0.0, 4.95, -8.8, 8.0f, MOONLIGHT, 0.6f, 0.0f);
        }
        if (ruin) {
            s.lamp(-0.6, -0.5, -2.2, 5.0f, 0xC090FF, 0.9f, 0.0f);
            for (int r = -18; r <= 18; ++r) {
                for (int f = -22; f <= 18; ++f) {
                    double d = Math.hypot(r, f + 1.0);
                    if (d < 18.5 && (Math.abs(r) > 5 || f < -10 || f > 7)) {
                        int h = d < 13.0 ? 0 : (int) Math.min(2.0, (d - 13.0) * 0.5);
                        s.put(r, h - 1, f, Blocks.GRASS.getDefaultState());
                        if (rnd.nextInt(4) == 0) {
                            s.put(r, h, f, Blocks.TALLGRASS.getStateFromMeta(1));
                        }
                    }
                }
            }
            for (int i = 0; i < 14; ++i) {
                double a = Math.PI * 2.0 * i / 14.0 + 0.35, d = 13.0 + i * 5 % 4;
                if (Math.cos(a) > -0.75 || Math.abs(Math.sin(a)) > 0.72) {
                    StoryPlaces.fir(s, (int) Math.round(Math.sin(a) * d), 0, (int) Math.round(Math.cos(a) * d) - 1, 5 + i * 7 % 4);
                }
            }
        }
        return s;
    }

    /** A sun gone black, with a rim of light that is the edge of an eye. */
    private static void eye(StorySet s, double r, double u, double f, double k) {
        for (int i = 0; i < 96; ++i) {
            double a = Math.PI * 2.0 * i / 96.0, w = k * (0.05 + 0.16 * Math.abs(Math.sin(i * 1.9) * Math.sin(i * 0.37)));
            s.from(r + Math.sin(a) * k, u + Math.cos(a) * k, f, 0.0, 0.0, Math.toDegrees(a));
            s.bright("wool_colored_white", 0xE8D8FF, -0.036 * k, -0.05 * k, 0.0, 0.036 * k, 0.03 * k, 0.02);
            s.bright("wool_colored_white", 0x9A70E8, -0.036 * k, 0.03 * k, -0.02, 0.036 * k, 0.03 * k + w * 0.5, 0.0);
            s.bright("wool_colored_white", 0x5A3A98, -0.02 * k, 0.03 * k, -0.04, 0.02 * k, 0.03 * k + w, -0.02);
        }
        for (int i = 0; i < 9; ++i) {
            // the dark disc, out of squares turned a little further each
            s.from(r, u, f - 0.05, 0.0, 0.0, i * 10.0);
            s.bright("wool_colored_black", 0x181028, -0.7 * k, -0.7 * k, 0.0, 0.7 * k, 0.7 * k, 0.02);
        }
        for (int i = -8; i <= 8; ++i) {
            // the slit it looks through
            double h = 0.62 * k * (1.0 - i * i / 72.0);
            s.from(r, u, f, 0.0, 0.0, 0.0);
            s.bright("wool_colored_white", Math.abs(i) < 3 ? 0xFFF6FF : Math.abs(i) < 6 ? 0xD0A8FF : 0x7040C0, i * 0.014 * k - 0.007 * k, -h, 0.02, i * 0.014 * k + 0.007 * k, h, 0.03);
        }
    }

    // ------------------------------------------------------------------------------------------ the tear

    /** A clearing with a gate in it: the world split from the ground up, and red light on the other side. */
    static StorySet rift() {
        StorySet s = new StorySet();
        Random rnd = new Random(404L);
        s.biome = net.minecraft.init.Biomes.ROOFED_FOREST;
        s.ambient = new float[]{0.32f, 0.30f, 0.46f};
        s.low = 0x4A3868;
        s.high = 0x14143A;
        s.stars = true;
        for (int r = -16; r <= 16; ++r) {
            for (int f = -16; f <= 16; ++f) {
                double d = Math.hypot(r, f);
                if (d > 16.4) {
                    continue;
                }
                boolean dead = d < 3.4 + rnd.nextDouble() * 2.0;
                int h = d < 9.5 ? 0 : (int) Math.min(3.0, (d - 9.0) * 0.5);
                s.put(r, h - 1, f, dead ? (rnd.nextInt(3) == 0 ? Blocks.OBSIDIAN : Blocks.END_STONE).getDefaultState() : Blocks.GRASS.getDefaultState());
                s.put(r, h - 2, f, Blocks.DIRT.getDefaultState());
                if (!dead && Math.hypot(r, f - 5.4) > 2.6 && rnd.nextInt(4) == 0) {
                    s.put(r, h, f, Blocks.TALLGRASS.getStateFromMeta(rnd.nextInt(3) == 0 ? 2 : 1));
                }
            }
        }
        for (int i = 0; i < 30; ++i) {
            double a = Math.PI * 2.0 * i / 30.0, d = 12.0 + i * 5 % 4;
            StoryPlaces.fir(s, (int) Math.round(Math.sin(a) * d), 1, (int) Math.round(Math.cos(a) * d), 6 + i * 7 % 5);
        }
        double[][] crack = {{0.0, 0.0, 10, 1.1, 0.34}, {-0.18, 1.0, -14, 1.0, 0.62}, {0.05, 1.9, 16, 1.0, 0.78}, {-0.2, 2.8, -12, 1.0, 0.58}, {0.0, 3.7, 13, 1.0, 0.36}, {-0.2, 4.6, -10, 0.9, 0.16}};
        for (double[] c : crack) {
            s.from(c[0], c[1], -1.0, 0.0, 0.0, c[2]);
            s.bright("portal", 0xD890FF, -c[4] - 0.2, 0.0, -0.06, c[4] + 0.2, c[3], -0.05);
            s.bright("wool_colored_red", 0xFF7858, -c[4], 0.0, -0.03, c[4], c[3], -0.02);
            s.bright("wool_colored_yellow", 0xFFC890, -c[4] * 0.4, 0.0, -0.01, c[4] * 0.4, c[3], 0.0);
        }
        for (int i = 0; i < 16; ++i) {
            // stones that have forgotten to fall
            double a = i * 2.39996, d = 1.3 + i * 0.12, k = 0.1 + rnd.nextDouble() * 0.22;
            s.from(Math.sin(a) * d, 0.7 + i * 0.26, -1.0 + Math.cos(a) * d * 0.7, i * 40.0, i * 27.0, i * 33.0);
            s.box(i % 3 == 0 ? "grass_side" : i % 3 == 1 ? "stone" : "end_stone", 0xFFFFFF, -k, -k, -k, k, k, k);
        }
        s.lamp(0.0, 2.0, -0.6, 9.0f, 0xFF7060, 0.95f, 1.7f);
        s.lamp(0.0, 3.6, -0.7, 7.0f, 0xB060FF, 0.7f, 1.4f);
        s.lamp(0.35, 0.9, 4.7, 7.0f, FIRE, 0.6f, 0.0f);
        return s;
    }
}
