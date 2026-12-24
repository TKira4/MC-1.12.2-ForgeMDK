package com.imba.undyingarcana;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldVertexBufferUploader;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * A place that is only drawn: blocks and small textured boxes around a middle, never part of the world. Places are given
 * as right, up and forward of that middle. It has its own light and sky and hides the world behind it.
 */
@SideOnly(Side.CLIENT)
final class StorySet implements IBlockAccess {
    /** A light: where, how far it reaches, its color, and the size of the glow drawn around it. */
    static final class Lamp {
        final double right, up, fwd;
        final float reach, r, g, b, glow;
        final int color;
        boolean lit = true;

        Lamp(double right, double up, double fwd, float reach, int color, float power, float glow) {
            this.right = right;
            this.up = up;
            this.fwd = fwd;
            this.reach = reach;
            this.color = color;
            this.r = (color >> 16 & 255) / 255.0f * power;
            this.g = (color >> 8 & 255) / 255.0f * power;
            this.b = (color & 255) / 255.0f * power;
            this.glow = glow;
        }
    }

    private static final class Box {
        final String tex;
        final int tint;
        final boolean bright;
        final double[] c;
        final double[] m;

        Box(String tex, int tint, boolean bright, double[] c, double[] m) {
            this.tex = tex;
            this.tint = tint;
            this.bright = bright;
            this.c = c;
            this.m = m;
        }
    }

    private static final int STRIDE = 28;
    private final Map<BlockPos, IBlockState> blocks = new HashMap<BlockPos, IBlockState>();
    private final List<Box> boxes = new ArrayList<Box>();
    final List<Lamp> lamps = new ArrayList<Lamp>();
    /** The light where no lamp reaches. */
    float[] ambient;
    /** The sky around it, at the horizon and above. */
    int low, high;
    boolean snow, stars;
    /** The color of the full moon, 0 = none. */
    int moon;
    /** Where it stands: degrees above the horizon and to the right of straight behind. */
    float moonUp = 38.0f, moonSide;
    /** The sun, straight ahead: degrees above the horizon, its color (0 = none), and how much is left of the stars. */
    float sunUp, sunGlow = 1.0f, starlight = 1.0f;
    int sun;
    Biome biome = Biomes.PLAINS;
    private static final ResourceLocation SUN = new ResourceLocation("textures/environment/sun.png");
    private static final ResourceLocation MOON = new ResourceLocation("textures/environment/moon_phases.png");
    private double[] move = turn(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
    private double baseR, baseU, baseF;
    private int list = -1;
    private boolean stale = true, dimmed;
    /** The corners as built, before any light fell on them, kept for a place whose light changes all the time. */
    boolean keep;
    private int[] raw;
    private List<int[]> shining;

    // ------------------------------------------------------------------------------------------ building

    void put(int right, int up, int fwd, IBlockState s) {
        this.blocks.put(new BlockPos(-right, up, fwd), s);
    }

    void clear(int right, int up, int fwd) {
        this.blocks.remove(new BlockPos(-right, up, fwd));
    }

    Lamp lamp(double right, double up, double fwd, float reach, int color, float power, float glow) {
        Lamp l = new Lamp(right, up, fwd, reach, color, power, glow);
        this.lamps.add(l);
        return l;
    }

    void light(Lamp l, boolean lit) {
        if (l.lit != lit) {
            l.lit = lit;
            this.stale = true;
        }
    }

    /** What follows is built around this point instead of the middle. */
    void base(double right, double up, double fwd) {
        this.baseR = right;
        this.baseU = up;
        this.baseF = fwd;
    }

    /** The next boxes are given from this point, turned to the right and tilted forward and to the right (degrees). */
    void from(double right, double up, double fwd, double turn, double tilt, double lean) {
        this.move = turn(this.baseR + right, this.baseU + up, this.baseF + fwd, turn, tilt, lean);
    }

    /** What this builds is that much larger or smaller. */
    void scaled(double k, Runnable what) {
        double[] was = this.move;
        this.move = was.clone();
        for (int i = 0; i < 9; ++i) {
            this.move[i] *= k;
        }
        what.run();
        this.move = was;
    }

    void box(String tex, int tint, double r0, double u0, double f0, double r1, double u1, double f1) {
        this.boxes.add(new Box(tex, tint, false, new double[]{r0, u0, f0, r1, u1, f1}, this.move));
    }

    /** One that shines by itself. */
    void bright(String tex, int tint, double r0, double u0, double f0, double r1, double u1, double f1) {
        this.boxes.add(new Box(tex, tint, true, new double[]{r0, u0, f0, r1, u1, f1}, this.move));
    }

    private static double[] turn(double right, double up, double fwd, double turn, double tilt, double lean) {
        double a = Math.toRadians(turn), t = Math.toRadians(tilt), l = Math.toRadians(lean);
        double ca = Math.cos(a), sa = Math.sin(a), ct = Math.cos(t), st = Math.sin(t), cl = Math.cos(l), sl = Math.sin(l);
        // lean about the forward axis, then tilt about the right one, then turn about the upright one
        double[] r = {cl, -sl, 0.0}, u = {sl, cl, 0.0}, f = {0.0, 0.0, 1.0};
        double[][] in = {r, u, f};
        double[] m = new double[12];
        for (int i = 0; i < 3; ++i) {
            double x = in[i][0], y = in[i][1], z = in[i][2];
            double y2 = y * ct - z * st, z2 = y * st + z * ct;
            m[i * 3] = x * ca + z2 * sa;
            m[i * 3 + 1] = y2;
            m[i * 3 + 2] = -x * sa + z2 * ca;
        }
        m[9] = right;
        m[10] = up;
        m[11] = fwd;
        return m;
    }

    boolean solid(double right, double up, double fwd) {
        IBlockState s = this.blocks.get(new BlockPos(MathHelper.floor(0.5 - right), MathHelper.floor(up), MathHelper.floor(fwd + 0.5)));
        return s != null && s.isFullCube();
    }

    /** The light at a point, as a color. */
    float[] at(double right, double up, double fwd) {
        float[] c = this.ambient.clone();
        for (Lamp l : this.lamps) {
            double x = l.right - right, y = l.up - up, z = l.fwd - fwd, d = Math.sqrt(x * x + y * y + z * z);
            if (l.lit && d < l.reach) {
                float k = (float) (1.0 - d / l.reach);
                k *= k;
                c[0] += l.r * k;
                c[1] += l.g * k;
                c[2] += l.b * k;
            }
        }
        for (int i = 0; i < 3; ++i) {
            c[i] = Math.min(1.0f, c[i]);
        }
        return c;
    }

    // ------------------------------------------------------------------------------------------ drawing

    /** Draws it with its middle at this point, seen from the origin; yaw is where its forward side looks. */
    void draw(Vec3d mid, float yaw) {
        Minecraft mc = Minecraft.getMinecraft();
        if (this.stale) {
            this.compile();
        } else if (this.dimmed && this.raw != null) {
            this.relight();
        }
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.translate(mid.x, mid.y, mid.z);
        GlStateManager.rotate(-yaw, 0.0f, 1.0f, 0.0f);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
        GlStateManager.disableCull();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableBlend();
        GlStateManager.callList(this.list);
        // the list leaves its last color behind
        GlStateManager.resetColor();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    void stale() {
        this.stale = true;
    }

    /** Only the light has changed; needs {@link #keep}. */
    void dim() {
        this.dimmed = true;
    }

    private void relight() {
        this.dimmed = false;
        BufferBuilder b = new BufferBuilder(this.raw.length + 64);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        b.addVertexData(this.raw);
        this.finish(b);
    }

    private void finish(BufferBuilder b) {
        int n = b.getVertexCount();
        b.finishDrawing();
        this.shade(b.getByteBuffer(), n, this.shining);
        if (this.list < 0) {
            this.list = GLAllocation.generateDisplayLists(1);
        }
        GlStateManager.glNewList(this.list, GL11.GL_COMPILE);
        new WorldVertexBufferUploader().draw(b);
        GlStateManager.glEndList();
    }

    /** What is outside: seen through windows and where there is no roof. The camera is given from the origin. */
    void sky(Vec3d cam, float yaw, float t) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(cam.x, cam.y, cam.z);
        GlStateManager.rotate(-yaw, 0.0f, 1.0f, 0.0f);
        RenderHelper.disableStandardItemLighting();
        Minecraft.getMinecraft().entityRenderer.disableLightmap();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Tessellator ts = Tessellator.getInstance();
        BufferBuilder b = ts.getBuffer();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        double[] up = {-90.0, -4.0, 6.0, 35.0, 90.0};
        float[] mix = {0.0f, 0.0f, 0.0f, 0.75f, 1.0f};
        for (int i = 0; i < 16; ++i) {
            for (int k = 0; k < 4; ++k) {
                for (int c = 0; c < 4; ++c) {
                    int e = c == 1 || c == 2 ? k + 1 : k;
                    double a = Math.PI * (i + (c > 1 ? 1 : 0)) / 8.0, h = Math.toRadians(up[e]);
                    float m = mix[e];
                    b.pos(Math.sin(a) * Math.cos(h) * 20.0, Math.sin(h) * 20.0, Math.cos(a) * Math.cos(h) * 20.0)
                            .color(mixed(16, m), mixed(8, m), mixed(0, m), 1.0f).endVertex();
                }
            }
        }
        ts.draw();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        if (this.snow) {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < 260; ++i) {
                double a = i * 2.39996, d = 7.0 + i % 13 * 0.8, y = 9.0 - (t * (1.1 + i % 5 * 0.15) + i * 0.71) % 14.0, w = 0.035 + i % 3 * 0.012;
                double x = Math.sin(a) * d + Math.sin(t * 0.7 + i) * 0.4, z = Math.cos(a) * d, px = Math.cos(a) * w, pz = -Math.sin(a) * w;
                b.pos(x - px, y - w, z - pz).color(0.85f, 0.9f, 1.0f, 0.8f).endVertex();
                b.pos(x + px, y - w, z + pz).color(0.85f, 0.9f, 1.0f, 0.8f).endVertex();
                b.pos(x + px, y + w, z + pz).color(0.85f, 0.9f, 1.0f, 0.8f).endVertex();
                b.pos(x - px, y + w, z - pz).color(0.85f, 0.9f, 1.0f, 0.8f).endVertex();
            }
            ts.draw();
        }
        if (this.stars) {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < 170; ++i) {
                double a = i * 2.39996, h = Math.toRadians(16.0 + i * 37 % 70), w = 0.022 + i % 4 * 0.008, x = Math.sin(a) * Math.cos(h) * 19.0, y = Math.sin(h) * 19.0, z = Math.cos(a) * Math.cos(h) * 19.0;
                float s = this.starlight * (0.35f + i % 5 * 0.13f) * (0.8f + 0.2f * (float) Math.sin(t * 2.0f + i)) * Math.min(1.0f, (float) (y / 9.0));
                double px = Math.cos(a) * w, pz = -Math.sin(a) * w;
                b.pos(x - px, y - w, z - pz).color(1.0f, 1.0f, 1.0f, s).endVertex();
                b.pos(x + px, y - w, z + pz).color(1.0f, 1.0f, 1.0f, s).endVertex();
                b.pos(x + px, y + w, z + pz).color(1.0f, 1.0f, 1.0f, s).endVertex();
                b.pos(x - px, y + w, z - pz).color(1.0f, 1.0f, 1.0f, s).endVertex();
            }
            ts.draw();
        }
        if (this.sun != 0) {
            float r = (this.sun >> 16 & 255) / 255.0f, g = (this.sun >> 8 & 255) / 255.0f, bl = (this.sun & 255) / 255.0f;
            GlStateManager.pushMatrix();
            GlStateManager.rotate(-this.sunUp, 1.0f, 0.0f, 0.0f);
            // the light around it, wide and close
            for (int k = 0; k < 2; ++k) {
                double w = k == 0 ? 15.0 : 5.5;
                b.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
                b.pos(0.0, 0.0, 19.0).color(r, g, bl, (k == 0 ? 0.42f : 0.5f) * this.sunGlow).endVertex();
                for (int i = 0; i <= 32; ++i) {
                    double a = Math.PI * i / 16.0;
                    b.pos(Math.cos(a) * w, Math.sin(a) * w * (k == 0 ? 0.55 : 1.0), 19.0).color(r, g, bl, 0.0f).endVertex();
                }
                ts.draw();
            }
            GlStateManager.enableTexture2D();
            Minecraft.getMinecraft().getTextureManager().bindTexture(SUN);
            GlStateManager.color(1.0f, 0.75f + g * 0.25f, 0.5f + bl * 0.5f, 0.6f + 0.4f * this.sunGlow);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            b.pos(-5.0, -5.0, 19.0).tex(0.0, 1.0).endVertex();
            b.pos(5.0, -5.0, 19.0).tex(1.0, 1.0).endVertex();
            b.pos(5.0, 5.0, 19.0).tex(1.0, 0.0).endVertex();
            b.pos(-5.0, 5.0, 19.0).tex(0.0, 0.0).endVertex();
            ts.draw();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            GlStateManager.disableTexture2D();
            GlStateManager.popMatrix();
        }
        if (this.moon != 0) {
            // behind the middle
            GlStateManager.enableTexture2D();
            Minecraft.getMinecraft().getTextureManager().bindTexture(MOON);
            GlStateManager.rotate(-this.moonSide, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(this.moonUp, 1.0f, 0.0f, 0.0f);
            GlStateManager.color((this.moon >> 16 & 255) / 255.0f, (this.moon >> 8 & 255) / 255.0f, (this.moon & 255) / 255.0f, 1.0f);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            b.pos(-6.5, -6.5, -19.0).tex(0.0, 0.5).endVertex();
            b.pos(6.5, -6.5, -19.0).tex(0.25, 0.5).endVertex();
            b.pos(6.5, 6.5, -19.0).tex(0.25, 0.0).endVertex();
            b.pos(-6.5, 6.5, -19.0).tex(0.0, 0.0).endVertex();
            ts.draw();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        }
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
    }

    private float mixed(int shift, float m) {
        return ((this.low >> shift & 255) * (1.0f - m) + (this.high >> shift & 255) * m) / 255.0f;
    }

    void free() {
        if (this.list >= 0) {
            GLAllocation.deleteDisplayLists(this.list);
            this.list = -1;
        }
        this.stale = true;
    }

    private void compile() {
        this.stale = this.dimmed = false;
        BufferBuilder b = new BufferBuilder(262144);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        BlockRendererDispatcher d = Minecraft.getMinecraft().getBlockRendererDispatcher();
        b.setTranslation(-0.5, 0.0, -0.5);
        for (Map.Entry<BlockPos, IBlockState> e : this.blocks.entrySet()) {
            d.renderBlock(e.getValue(), e.getKey(), this, b);
        }
        b.setTranslation(0.0, 0.0, 0.0);
        List<int[]> own = new ArrayList<int[]>();
        for (Box x : this.boxes) {
            int from = b.getVertexCount();
            this.emit(b, x);
            if (x.bright) {
                own.add(new int[]{from, b.getVertexCount()});
            }
        }
        this.shining = own;
        this.raw = this.keep ? b.getVertexState().getRawBuffer() : null;
        this.finish(b);
    }

    private void emit(BufferBuilder b, Box x) {
        TextureAtlasSprite t = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/" + x.tex);
        for (int axis = 0; axis < 3; ++axis) {
            int p = (axis + 1) % 3, q = (axis + 2) % 3;
            if (axis != 1) {
                // the texture stands upright on the sides
                p = axis == 0 ? 2 : 0;
                q = 1;
            }
            double lp = x.c[p + 3] - x.c[p], lq = x.c[q + 3] - x.c[q];
            if (lp < 1.0e-6 || lq < 1.0e-6) {
                continue;
            }
            boolean flat = x.c[axis + 3] - x.c[axis] < 1.0e-6;
            for (int end = flat ? 1 : 0; end < 2; ++end) {
                double[] n = new double[3];
                n[axis] = end == 0 ? -1.0 : 1.0;
                double[] w = vec(x.m, n, false);
                double s = x.bright ? 1.0 : (w[1] * w[1] * (w[1] > 0.0 ? 1.0 : 0.5) + w[2] * w[2] * 0.8 + w[0] * w[0] * 0.65) / (w[0] * w[0] + w[1] * w[1] + w[2] * w[2]);
                int r = (int) ((x.tint >> 16 & 255) * s), g = (int) ((x.tint >> 8 & 255) * s), bl = (int) ((x.tint & 255) * s);
                for (double a = 0.0; a < lp - 1.0e-6; a += 1.0) {
                    for (double c = 0.0; c < lq - 1.0e-6; c += 1.0) {
                        double da = Math.min(1.0, lp - a), dc = Math.min(1.0, lq - c);
                        for (int k = 0; k < 4; ++k) {
                            boolean far = k == 1 || k == 2, up = k > 1;
                            double[] v = new double[3];
                            v[axis] = x.c[axis + end * 3];
                            v[p] = x.c[p] + a + (far ? da : 0.0);
                            v[q] = x.c[q] + c + (up ? dc : 0.0);
                            v = vec(x.m, v, true);
                            b.pos(-v[0], v[1], v[2]).color(r, g, bl, 255).tex(t.getInterpolatedU(far ? da * 16.0 : 0.0), t.getInterpolatedV(up ? 16.0 - dc * 16.0 : 16.0)).lightmap(240, 240).endVertex();
                        }
                    }
                }
            }
        }
    }

    private static double[] vec(double[] m, double[] v, boolean point) {
        double[] r = new double[3];
        for (int i = 0; i < 3; ++i) {
            r[i] = v[0] * m[i] + v[1] * m[3 + i] + v[2] * m[6 + i] + (point ? m[9 + i] : 0.0);
        }
        return r;
    }

    /** Gives every corner the light that falls on it. */
    private void shade(ByteBuffer b, int count, List<int[]> own) {
        for (int q = 0; q + 3 < count; q += 4) {
            boolean bright = false;
            for (int[] o : own) {
                bright |= q >= o[0] && q < o[1];
            }
            if (bright) {
                continue;
            }
            for (int k = q; k < q + 4; ++k) {
                int o = k * STRIDE;
                float x = -b.getFloat(o), y = b.getFloat(o + 4), z = b.getFloat(o + 8);
                float[] c = this.at(x, y, z);
                for (int i = 0; i < 3; ++i) {
                    b.put(o + 12 + i, (byte) (int) ((b.get(o + 12 + i) & 255) * c[i]));
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------ what the block models ask

    @Override
    public TileEntity getTileEntity(BlockPos pos) {
        return null;
    }

    @Override
    public int getCombinedLight(BlockPos pos, int light) {
        return 15 << 20 | 15 << 4;
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
        IBlockState s = this.blocks.get(pos);
        return s == null ? Blocks.AIR.getDefaultState() : s;
    }

    @Override
    public boolean isAirBlock(BlockPos pos) {
        return !this.blocks.containsKey(pos);
    }

    @Override
    public Biome getBiome(BlockPos pos) {
        return this.biome;
    }

    @Override
    public int getStrongPower(BlockPos pos, EnumFacing side) {
        return 0;
    }

    @Override
    public WorldType getWorldType() {
        return WorldType.DEFAULT;
    }

    @Override
    public boolean isSideSolid(BlockPos pos, EnumFacing side, boolean def) {
        return this.getBlockState(pos).isSideSolid(this, pos, side);
    }
}
