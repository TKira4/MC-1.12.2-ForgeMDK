/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.opengl.GL11
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.FxClient;
import com.imba.undyingarcana.SkillNet;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

@SideOnly(value=Side.CLIENT)
public class FxMesh {
    static final List<Mesh> MESHES = new ArrayList<Mesh>();
    static World lastWorld;
    static final Random RNG;
    static final Vec3d UP;
    static float[] flashCol;
    static float flashPow;
    static int flashLeft;
    static int flashDur;
    static int vigLeft;
    static int vigDur;
    static float vigPow;
    static final int MAX_MESHES = 160;
    static final int MAX_DECALS = 12;
    static double lod;
    static final Random NOISE;
    static final double[][] COS;
    static final double[][] SIN;
    static final float[] SHADOW_BLACK;
    static final Map<Entity, Boolean> TRACKED;
    static final float[] WHITE;
    static int tickNo;
    static int hitTick;
    static int hitsThisTick;
    static final int FULL_HITS_PER_TICK = 6;
    static final ResourceLocation CIRCLE_A;
    static final ResourceLocation CIRCLE_B;
    static final double CULL_DIST = 64.0;
    static final double LOD_NEAR = 20.0;
    static boolean VALIDATE_MESHES;

    public static void add(Mesh m) {
        if (m instanceof Decal) {
            int n = 0;
            int oldest = -1;
            for (int i = 0; i < MESHES.size(); ++i) {
                Mesh o = MESHES.get(i);
                if (!(o instanceof Decal)) continue;
                ++n;
                if (oldest >= 0 && o.age <= FxMesh.MESHES.get((int)oldest).age) continue;
                oldest = i;
            }
            if (n >= 12) {
                MESHES.remove(oldest);
            }
        }
        if (MESHES.size() >= 160) {
            int pick = 0;
            double best = -1.0;
            for (int i = 0; i < MESHES.size(); ++i) {
                Mesh o = MESHES.get(i);
                double k = (double)o.age / (double)Math.max(1, o.life);
                if (!(k > best)) continue;
                best = k;
                pick = i;
            }
            MESHES.remove(pick);
        }
        MESHES.add(m);
    }

    static int seg(int n, int min) {
        double l = lod * (double)FxPerf.q;
        return l >= 1.0 ? n : Math.max(min, (int)Math.round((double)n * l));
    }

    /** Scratch radii for disc(); only the render thread draws meshes. */
    private static double[] RR = new double[64];

    static double[] cosTable(int n) {
        double[] c = COS[n];
        if (c == null) {
            c = new double[n + 1];
            double[] s = new double[n + 1];
            for (int i = 0; i <= n; ++i) {
                c[i] = Math.cos(Math.PI * 2 * (double)i / (double)n);
                s[i] = Math.sin(Math.PI * 2 * (double)i / (double)n);
            }
            FxMesh.SIN[n] = s;
            FxMesh.COS[n] = c;
        }
        return c;
    }

    static double[] sinTable(int n) {
        FxMesh.cosTable(n);
        return SIN[n];
    }

    static void v(BufferBuilder b, Vec3d p, float[] c, double a) {
        b.pos(p.x, p.y, p.z).color(c[0], c[1], c[2], (float)Math.max(0.0, Math.min(1.0, a * aMul))).endVertex();
    }

    static void v(BufferBuilder b, double x, double y, double z, float[] c, double a) {
        b.pos(x, y, z).color(c[0], c[1], c[2], (float)Math.max(0.0, Math.min(1.0, a * aMul))).endVertex();
    }

    /** Alpha scale for every vertex; the shadow underlay pass draws at a fraction of it. */
    static double aMul = 1.0;
    /** /uadebug shapes: off draws every element with the old plain shapes. */
    static boolean noShapes;

    static void quad(BufferBuilder b, Vec3d p1, Vec3d p2, Vec3d p3, Vec3d p4, float[] c, double a1, double a2, double a3, double a4) {
        FxMesh.v(b, p1, c, a1);
        FxMesh.v(b, p2, c, a2);
        FxMesh.v(b, p3, c, a3);
        FxMesh.v(b, p4, c, a4);
    }

    static void quad(BufferBuilder b, double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, float[] c, double a1, double a2, double a3, double a4) {
        FxMesh.v(b, x1, y1, z1, c, a1);
        FxMesh.v(b, x2, y2, z2, c, a2);
        FxMesh.v(b, x3, y3, z3, c, a3);
        FxMesh.v(b, x4, y4, z4, c, a4);
    }

    static void flatRing(BufferBuilder b, double cx, double y, double cz, int n, double ri, double r, double ro, float[] in, float[] out, double aIn, double aOut, double h, double wallA) {
        int e = curEl;
        int frame = (int)(curT * 2.0);
        // element shape language: ice rings are faceted, earth rings rough, lightning rings jitter,
        // fire rings grow flickering flame tongues, arcane and sorcery rings are dashed like runes
        if (e == Fx.ICE) {
            n = 12;
        }
        boolean fire = e == Fx.FIRE;
        if (fire && !(h > 0.0) && aOut > 0.05) {
            h = Math.max(0.25, (r - ri) * 0.9);
            wallA = aOut * 0.5;
        }
        boolean dashed = e == Fx.ARCANE || e == Fx.SORCERY;
        double[] cs = FxMesh.cosTable(n);
        double[] sn = FxMesh.sinTable(n);
        for (int i = 0; i < n; ++i) {
            double k0 = FxMesh.ringShape(e, i, frame);
            double k1 = FxMesh.ringShape(e, (i + 1) % n, frame);
            double c0 = cs[i] * k0;
            double s0 = sn[i] * k0;
            double c1 = cs[i + 1] * k1;
            double s1 = sn[i + 1] * k1;
            double m0x = cx + c0 * r;
            double m0z = cz + s0 * r;
            double m1x = cx + c1 * r;
            double m1z = cz + s1 * r;
            double dash = dashed && i % 4 >= 2 ? 0.35 : 1.0;
            FxMesh.quad(b, cx + c0 * ri, y, cz + s0 * ri, cx + c1 * ri, y, cz + s1 * ri, m1x, y, m1z, m0x, y, m0z, in, 0.0, 0.0, aIn * dash, aIn * dash);
            FxMesh.quad(b, m0x, y, m0z, m1x, y, m1z, cx + c1 * ro, y, cz + s1 * ro, cx + c0 * ro, y, cz + s0 * ro, out, aOut * dash, aOut * dash, 0.0, 0.0);
            if (!(h > 0.0)) continue;
            double h0 = fire ? h * (0.45 + 0.9 * Math.abs(FxMesh.hn(i, frame / 2))) : h;
            double h1 = fire ? h * (0.45 + 0.9 * Math.abs(FxMesh.hn((i + 1) % n, frame / 2))) : h;
            FxMesh.quad(b, m0x, y, m0z, m1x, y, m1z, m1x, y + h1, m1z, m0x, y + h0, m0z, in, wallA * dash, wallA * dash, 0.0, 0.0);
        }
    }

    static void band(BufferBuilder b, Vec3d[] p, Vec3d[] d, double[] w, double[] a, float[] c) {
        FxMesh.band(b, p, d, w, a, c, 1.0, 1.0);
    }

    static void band(BufferBuilder b, Vec3d[] p, Vec3d[] d, double[] w, double[] a, float[] c, double wMul, double aMul) {
        for (int i = 0; i < p.length - 1; ++i) {
            Vec3d p0 = p[i];
            Vec3d p1 = p[i + 1];
            Vec3d d0 = d[i];
            Vec3d d1 = d[i + 1];
            double w0 = w[i] * wMul;
            double w1 = w[i + 1] * wMul;
            double a0 = a[i] * aMul;
            double a1 = a[i + 1] * aMul;
            double o0x = d0.x * w0;
            double o0y = d0.y * w0;
            double o0z = d0.z * w0;
            double o1x = d1.x * w1;
            double o1y = d1.y * w1;
            double o1z = d1.z * w1;
            FxMesh.quad(b, p0.x, p0.y, p0.z, p1.x, p1.y, p1.z, p1.x + o1x, p1.y + o1y, p1.z + o1z, p0.x + o0x, p0.y + o0y, p0.z + o0z, c, a0, a1, 0.0, 0.0);
            FxMesh.quad(b, p0.x, p0.y, p0.z, p1.x, p1.y, p1.z, p1.x - o1x, p1.y - o1y, p1.z - o1z, p0.x - o0x, p0.y - o0y, p0.z - o0z, c, a0, a1, 0.0, 0.0);
        }
    }

    static void strip(BufferBuilder b, Vec3d[] p, Vec3d[] d, double[] w, double[] a, float[] c) {
        for (int i = 0; i < p.length - 1; ++i) {
            Vec3d o0 = d[i].scale(w[i]);
            Vec3d o1 = d[i + 1].scale(w[i + 1]);
            FxMesh.quad(b, p[i].subtract(o0), p[i + 1].subtract(o1), p[i + 1].add(o1), p[i].add(o0), c, a[i], a[i + 1], a[i + 1], a[i]);
        }
    }

    static void ribbon(BufferBuilder b, Vec3d[] p, Vec3d[] d, double[] w, double[] a, float[] glow, float[] core) {
        FxMesh.band(b, p, d, w, a, glow, 1.0, 1.0);
        FxMesh.band(b, p, d, w, a, core, 0.3, 1.3);
    }

    static void box(BufferBuilder b, Vec3d o, Vec3d x, Vec3d y, Vec3d z, double hx, double hy, double hz, float[] c, double a) {
        int[][] f;
        Vec3d[] k = new Vec3d[8];
        for (int i = 0; i < 8; ++i) {
            k[i] = o.add(x.scale((i & 1) == 0 ? -hx : hx)).add(y.scale((i & 2) == 0 ? -hy : hy)).add(z.scale((i & 4) == 0 ? -hz : hz));
        }
        for (int[] q : f = new int[][]{{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}}) {
            FxMesh.quad(b, k[q[0]], k[q[1]], k[q[2]], k[q[3]], c, a, a, a, a);
        }
    }

    static void glowBox(BufferBuilder b, Vec3d o, Vec3d x, Vec3d y, Vec3d z, double hx, double hy, double hz, float[] core, float[] glow, double a) {
        FxMesh.box(b, o, x, y, z, hx, hy, hz, core, a * 0.55);
        double g = Math.max(0.06, Math.min(hx, Math.min(hy, hz)) * 0.8 + 0.05);
        FxMesh.box(b, o, x, y, z, hx + g, hy + g, hz + g, glow, a * 0.18);
    }

    static void disc(BufferBuilder b, Vec3d c, double r, Vec3d cam, float[] centre, float[] edge, double a) {
        Vec3d dir = c.subtract(cam).normalize();
        Vec3d right = dir.crossProduct(UP);
        if (right.lengthSquared() < 1.0E-4) {
            right = new Vec3d(1.0, 0.0, 0.0);
        }
        right = right.normalize();
        Vec3d up = right.crossProduct(dir).normalize();
        int e = curEl;
        int frame = (int)(curT * 2.0);
        // element shape language: ice is a hexagon, fire licks, lightning is a flickering spiky star, earth is rough
        int n = e == Fx.ICE ? 6 : FxMesh.seg(e == Fx.LIGHTNING_E || e == Fx.FIRE ? 24 : 18, 10);
        if (e == Fx.LIGHTNING_E) {
            a *= 0.75 + 0.25 * FxMesh.hn(7, frame);
        }
        double[] cs = FxMesh.cosTable(n);
        double[] sn = FxMesh.sinTable(n);
        if (RR.length < n + 1) {
            RR = new double[n + 1];
        }
        double[] rr = RR;
        for (int i = 0; i < n; ++i) {
            rr[i] = r * FxMesh.discShape(e, i, n, frame);
        }
        rr[n] = rr[0];
        for (int i = 0; i < n; ++i) {
            double c0 = cs[i] * rr[i];
            double s0 = sn[i] * rr[i];
            double c1 = cs[i + 1] * rr[i + 1];
            double s1 = sn[i + 1] * rr[i + 1];
            double e1x = c.x + right.x * c1 + up.x * s1;
            double e1y = c.y + right.y * c1 + up.y * s1;
            double e1z = c.z + right.z * c1 + up.z * s1;
            FxMesh.v(b, c, centre, a);
            FxMesh.v(b, c.x + right.x * c0 + up.x * s0, c.y + right.y * c0 + up.y * s0, c.z + right.z * c0 + up.z * s0, edge, 0.0);
            FxMesh.v(b, e1x, e1y, e1z, edge, 0.0);
            FxMesh.v(b, e1x, e1y, e1z, edge, 0.0);
        }
        if (e == Fx.HOLY && r > 0.12) {
            // holy light carries a thin cross of rays
            double w = r * 0.07;
            Vec3d[] axes = {right, up, right.scale(-1.0), up.scale(-1.0)};
            Vec3d[] sides = {up, right, up, right};
            for (int k = 0; k < 4; ++k) {
                Vec3d end = c.add(axes[k].scale(r * (k % 2 == 0 ? 1.9 : 1.5)));
                Vec3d sd = sides[k].scale(w);
                FxMesh.quad(b, c.subtract(sd), c.add(sd), end.add(sd.scale(0.2)), end.subtract(sd.scale(0.2)), centre, a * 0.8, a * 0.8, 0.0, 0.0);
            }
        }
    }

    /** Element of the mesh being drawn (its primary element), and the render time, for the shape language. */
    static int curEl = -1;
    static double curT;

    /** A cheap hash noise in [-1, 1]. */
    static double hn(int a, int b) {
        long x = (long)a * 73856093L ^ (long)b * 19349663L;
        x = (x ^ x >>> 13) * 1540483477L;
        x ^= x >>> 15;
        return (double)(x & 65535L) / 32767.5 - 1.0;
    }

    static double discShape(int e, int i, int n, int frame) {
        double ang = Math.PI * 2 * (double)i / (double)n;
        switch (e) {
            case Fx.FIRE:
                return 1.0 + 0.12 * Math.sin(ang * 5.0 + curT * 0.9) + 0.06 * Math.sin(ang * 9.0 - curT * 1.4);
            case Fx.LIGHTNING_E:
                return i % 2 == 0 ? 1.0 + 0.3 * Math.abs(FxMesh.hn(i, frame)) : 0.78;
            case Fx.EARTH:
                return 1.0 + 0.14 * FxMesh.hn(i * 3 + 1, 11);
            case Fx.POISON:
                return 1.0 + 0.08 * Math.sin(ang * 3.0 + curT * 0.5);
            default:
                return 1.0;
        }
    }

    static double ringShape(int e, int i, int frame) {
        switch (e) {
            case Fx.EARTH:
                return 1.0 + 0.07 * FxMesh.hn(i * 5 + 2, 3);
            case Fx.LIGHTNING_E:
                return 1.0 + 0.05 * FxMesh.hn(i, frame);
            default:
                return 1.0;
        }
    }

    /** Lightning lines break into zigzags, fire and wind lines wave; other elements keep the line as given. */
    static Vec3d[] styled(Vec3d[] p, Vec3d cam) {
        int e = curEl;
        if (p.length < 2 || e != Fx.LIGHTNING_E && e != Fx.FIRE && e != Fx.WIND) {
            return p;
        }
        double len = 0.0;
        for (int i = 0; i < p.length - 1; ++i) {
            len += p[i].distanceTo(p[i + 1]);
        }
        if (len < 0.4 || p.length > 64) {
            return p;
        }
        int sub = e == Fx.LIGHTNING_E ? 3 : 2;
        Vec3d[] q = new Vec3d[(p.length - 1) * sub + 1];
        int frame = (int)(curT * 1.5);
        double run = 0.0;
        int k = 0;
        for (int i = 0; i < p.length - 1; ++i) {
            Vec3d a0 = p[i];
            Vec3d a1 = p[i + 1];
            Vec3d along = a1.subtract(a0);
            double sl = along.lengthVector();
            Vec3d side = sl > 1.0E-4 ? FxMesh.side(a0, along.scale(1.0 / sl), cam) : UP;
            for (int s = 0; s < sub; ++s) {
                double u = (double)s / (double)sub;
                Vec3d pt = a0.add(along.scale(u));
                if (k > 0) {
                    double g = (run + sl * u) / len;
                    double off;
                    switch (e) {
                        case Fx.LIGHTNING_E:
                            off = Math.min(0.3, sl * 0.3) * FxMesh.hn(k * 13 + i, frame);
                            break;
                        case Fx.FIRE:
                            off = 0.07 * Math.sin(g * 12.0 - curT * 0.8);
                            pt = pt.addVector(0.0, 0.05 * Math.abs(Math.sin(g * 9.0 + curT * 0.6)), 0.0);
                            break;
                        default:
                            off = 0.12 * Math.sin(g * 8.0 - curT * 0.6);
                    }
                    pt = pt.add(side.scale(off));
                }
                q[k++] = pt;
            }
            run += sl;
        }
        q[k] = p[p.length - 1];
        return q;
    }

    static Vec3d side(Vec3d p, Vec3d along, Vec3d cam) {
        Vec3d s = along.crossProduct(p.subtract(cam));
        if (s.lengthSquared() < 1.0E-6) {
            s = along.crossProduct(UP);
        }
        if (s.lengthSquared() < 1.0E-6) {
            s = new Vec3d(1.0, 0.0, 0.0);
        }
        return s.normalize();
    }

    static void beamLine(BufferBuilder b, Vec3d[] p, double w, double a, Vec3d cam, float[] glow, float[] core) {
        p = FxMesh.styled(p, cam);
        Vec3d[] d = new Vec3d[p.length];
        double[] ws = new double[p.length];
        double[] as = new double[p.length];
        for (int i = 0; i < p.length; ++i) {
            Vec3d along = p[Math.min(p.length - 1, i + 1)].subtract(p[Math.max(0, i - 1)]);
            d[i] = FxMesh.side(p[i], along.normalize(), cam);
            ws[i] = w;
            as[i] = a;
        }
        FxMesh.ribbon(b, p, d, ws, as, glow, core);
    }

    static Vec3d hdir(double x, double z) {
        double l = Math.sqrt(x * x + z * z);
        return l < 1.0E-4 ? new Vec3d(0.0, 0.0, 1.0) : new Vec3d(x / l, 0.0, z / l);
    }

    public static boolean trackBolt(Entity bolt, int el, float size, int kind) {
        if (DebugToggles.noMesh || DebugToggles.noMeshFx) {
            return false;
        }
        if (!TRACKED.containsKey(bolt)) {
            TRACKED.put(bolt, Boolean.TRUE);
            SpellOrb o = new SpellOrb(size, kind == 2);
            o.el = el;
            o.follow = bolt;
            FxMesh.add(o);
        }
        return true;
    }

    static void tri(BufferBuilder b, Vec3d p1, Vec3d p2, Vec3d p3, float[] c, double a) {
        FxMesh.quad(b, p1, p2, p3, p3, c, a, a, a, a);
    }

    static void taper(BufferBuilder b, Vec3d[] p, double w, double a, Vec3d cam, float[] glow, float[] core) {
        p = FxMesh.styled(p, cam);
        int n = p.length;
        if (n < 2) {
            return;
        }
        Vec3d[] d = new Vec3d[n];
        double[] ws = new double[n];
        double[] as = new double[n];
        for (int i = 0; i < n; ++i) {
            double u = (double)i / (double)(n - 1);
            Vec3d along = p[Math.min(n - 1, i + 1)].subtract(p[Math.max(0, i - 1)]);
            d[i] = FxMesh.side(p[i], along.normalize(), cam);
            ws[i] = w * (1.0 - u) + 0.004;
            as[i] = a * (1.0 - u * 0.8);
        }
        FxMesh.ribbon(b, p, d, ws, as, glow, core);
    }

    static void flatDisc(BufferBuilder b, Vec3d c, double r, float[] centre, float[] edge, double a) {
        FxMesh.flatDisc(b, c.x, c.y, c.z, r, centre, edge, a);
    }

    static void flatDisc(BufferBuilder b, double cx, double cy, double cz, double r, float[] centre, float[] edge, double a) {
        int n = FxMesh.seg(20, 10);
        double[] cs = FxMesh.cosTable(n);
        double[] sn = FxMesh.sinTable(n);
        for (int i = 0; i < n; ++i) {
            double e1x = cx + cs[i + 1] * r;
            double e1z = cz + sn[i + 1] * r;
            FxMesh.v(b, cx, cy, cz, centre, a);
            FxMesh.v(b, cx + cs[i] * r, cy, cz + sn[i] * r, edge, 0.0);
            FxMesh.v(b, e1x, cy, e1z, edge, 0.0);
            FxMesh.v(b, e1x, cy, e1z, edge, 0.0);
        }
    }

    static void groundLine(BufferBuilder b, Vec3d[] p, double w, double a, float[] glow, float[] core) {
        int n = p.length;
        Vec3d[] d = new Vec3d[n];
        double[] ws = new double[n];
        double[] as = new double[n];
        for (int i = 0; i < n; ++i) {
            Vec3d along = p[Math.min(n - 1, i + 1)].subtract(p[Math.max(0, i - 1)]);
            Vec3d s = new Vec3d(-along.z, 0.0, along.x);
            d[i] = s.lengthSquared() < 1.0E-6 ? new Vec3d(1.0, 0.0, 0.0) : s.normalize();
            ws[i] = w * (1.0 - 0.7 * (double)i / (double)Math.max(1, n - 1));
            as[i] = a;
        }
        FxMesh.ribbon(b, p, d, ws, as, glow, core);
    }

    static Vec3d groundBelow(Vec3d p) {
        WorldClient w = Minecraft.getMinecraft().world;
        if (w == null) {
            return null;
        }
        BlockPos bp = new BlockPos(p.x, p.y + 0.3, p.z);
        int i = 0;
        while (i < 6) {
            IBlockState st = w.getBlockState(bp);
            if (st.getMaterial().blocksMovement()) {
                AxisAlignedBB bb = st.getCollisionBoundingBox(w, bp);
                double top = (double)bp.getY() + (bb == null ? 1.0 : bb.maxY);
                return top <= p.y + 0.6 ? new Vec3d(p.x, top + 0.03, p.z) : null;
            }
            ++i;
            bp = bp.down();
        }
        return null;
    }

    static void spellHitExtras(int kind, int el, Vec3d pos, Vec3d g, double r, int seed) {
        Vec3d at = g != null ? g : pos;
        switch (kind) {
            case 1: 
            case 9: {
                FxMesh.add(FxMesh.withEl(new Pillar(at, 1.4 + r * 0.9, 0.25 + r * 0.18, 9), el));
                break;
            }
            case 2: {
                if (g == null) break;
                FxMesh.add(FxMesh.withEl(new Shards(g, r, seed, 34), el));
                break;
            }
            case 3: {
                Random R = new Random(seed);
                for (int k = 0; k < 2 + (int)Math.min(3.0, r); ++k) {
                    Vec3d top = pos.addVector((R.nextDouble() - 0.5) * r * 2.0, 7.0 + R.nextDouble() * 3.0, (R.nextDouble() - 0.5) * r * 2.0);
                    Vec3d hit = pos.addVector((R.nextDouble() - 0.5) * r, 0.0, (R.nextDouble() - 0.5) * r);
                    FxMesh.add(FxMesh.withEl(new Bolt(top, hit, 0.1 + r * 0.03, seed + k, 5 + k), el));
                }
                break;
            }
            case 5: {
                if (g == null) break;
                for (int k = 0; k < 4; ++k) {
                    double a = (double)k * Math.PI / 2.0 + (double)(seed & 7) * 0.2;
                    FxMesh.add(FxMesh.withEl(new Crack(g, new Vec3d(Math.cos(a), 0.0, Math.sin(a)), r * 1.4 + 1.2, seed + k, 30), el));
                }
                break;
            }
            case 4: 
            case 10: {
                FxMesh.add(FxMesh.withEl(new Vortex(at, Math.max(0.7, r * 0.9), 1.8, 12), el));
                break;
            }
            case 11: {
                FxMesh.add(FxMesh.withEl(new Spin(at.addVector(0.0, -0.5, 0.0), Math.max(1.0, r), 8), el));
                break;
            }
            case 7: 
            case 12: {
                FxMesh.add(FxMesh.withEl(new Pillar(at, 3.5 + r, 0.3 + r * 0.2, 12), el));
                break;
            }
            case 13: {
                FxMesh.add(FxMesh.withEl(new Dome(at, Math.max(0.8, r * 0.9), false, 16), el));
                break;
            }
            default: {
                FxMesh.add(FxMesh.withEl(new Rune(at, Math.max(0.8, r), 14), el));
            }
        }
    }

    static void spellHit(SkillNet.MsgFx m, Vec3d pos, int el) {
        double r = Math.max(0.6, (double)m.size);
        if (hitTick != tickNo) {
            hitTick = tickNo;
            hitsThisTick = 0;
        }
        if (++hitsThisTick > 6) {
            FxMesh.add(FxMesh.withEl(new Shock(pos, r * 1.1, m.seed, 5), el));
            FxMesh.add(FxMesh.withEl(new Orb(pos, pos, r * 0.7, 5), el));
            return;
        }
        if (m.size >= 2.0f) {
            FxMesh.add(FxMesh.withEl(new Orb(pos.addVector(0.0, 0.5, 0.0), pos.addVector(0.0, 0.5, 0.0), r * 0.8, 7), el));
            FxMesh.add(FxMesh.withEl(new Shock(pos.addVector(0.0, 0.5, 0.0), r * 1.2, m.seed, 7), el));
            FxMesh.add(FxMesh.withEl(new Ring(pos.addVector(0.0, 0.08, 0.0), r * 1.4, 8, true), el));
        } else {
            FxMesh.add(FxMesh.withEl(new Shock(pos, r * 1.1, m.seed, 5), el));
            FxMesh.add(FxMesh.withEl(new Orb(pos, pos, r * 0.7, 5), el));
        }
        Vec3d g = FxMesh.groundBelow(pos);
        if (g != null) {
            FxMesh.add(FxMesh.withEl(new Decal(g, r * 1.1 + 0.4, m.seed, 50 + (int)(r * 12.0)), el));
            if (m.size < 2.0f) {
                FxMesh.add(FxMesh.withEl(new Ring(g, r * 1.3, 6, false), el));
            }
        }
        int p1 = Fx.primary(el);
        int p2 = Fx.secondary(el);
        FxMesh.spellHitExtras(p1, el, pos, g, r, m.seed);
        if (p2 != p1) {
            FxMesh.spellHitExtras(p2, el, pos, g, r * 0.7, m.seed + 99);
        }
    }

    static void tv(BufferBuilder b, Vec3d p, double u, double v, float[] c, double a) {
        b.pos(p.x, p.y, p.z).tex(u, v).color(c[0], c[1], c[2], (float)Math.max(0.0, Math.min(1.0, a))).endVertex();
    }

    static void circle(BufferBuilder b, Vec3d c, Vec3d x, Vec3d y, double r, double rot, float[] col, double a) {
        double cs = Math.cos(rot) * r;
        double sn = Math.sin(rot) * r;
        Vec3d ex = x.scale(cs).add(y.scale(sn));
        Vec3d ey = y.scale(cs).subtract(x.scale(sn));
        FxMesh.tv(b, c.subtract(ex).subtract(ey), 0.0, 0.0, col, a);
        FxMesh.tv(b, c.add(ex).subtract(ey), 1.0, 0.0, col, a);
        FxMesh.tv(b, c.add(ex).add(ey), 1.0, 1.0, col, a);
        FxMesh.tv(b, c.subtract(ex).add(ey), 0.0, 1.0, col, a);
    }

    static void glowCircle(BufferBuilder b, Mesh m, Vec3d c, Vec3d n, double r, double rot, double a) {
        Vec3d x = n.crossProduct(UP);
        x = x.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : x.normalize();
        Vec3d y = x.crossProduct(n).normalize();
        FxMesh.circle(b, c, x, y, r, rot, m.main(), a);
        FxMesh.circle(b, c, x, y, r * 0.995, rot, m.core(), a * 0.55);
    }

    public static CastCircles castCircles(EntityLivingBase p, int el) {
        CastCircles c = new CastCircles(p, el);
        CastCircles tw = new CastCircles(p, el);
        tw.parent = c;
        c.twin = tw;
        if (!DebugToggles.noMesh && !DebugToggles.noMeshFx) {
            FxMesh.add(c);
            FxMesh.add(tw);
        }
        return c;
    }

    static void ultimate(SkillNet.MsgFx m, Vec3d pos, int el) {
        double R = Math.max(4.0f, m.size);
        FxMesh.add(FxMesh.withEl(new Nuke(pos, R, 130), el));
        FxMesh.add(FxMesh.withEl(new Circle(pos.addVector(0.0, 0.15, 0.0), UP, R * 1.3, 0.02, 0, 80, false, 0.0), el));
        FxMesh.add(FxMesh.withEl(new Circle(pos.addVector(0.0, R * 0.35, 0.0), UP, R * 0.55, -0.05, 6, 110, true, R * 0.004), el));
        FxMesh.add(FxMesh.withEl(new Circle(pos.addVector(0.0, R * 1.1, 0.0), UP, R * 0.42, 0.06, 12, 110, false, R * 0.012), el));
        FxMesh.add(FxMesh.withEl(new Circle(pos.addVector(0.0, R * 2.0, 0.0), UP, R * 0.8, -0.03, 18, 110, true, R * 0.014), el));
        FxMesh.add(FxMesh.withEl(new Shock(pos.addVector(0.0, R * 0.3, 0.0), R * 1.4, m.seed, 10), el));
        Vec3d g = FxMesh.groundBelow(pos);
        if (g != null) {
            FxMesh.add(FxMesh.withEl(new Decal(g, R * 1.6, m.seed, 160), el));
        }
    }

    public static void fromMsg(SkillNet.MsgFx m, Entity follow) {
        Vec3d pos = new Vec3d(m.x, m.y, m.z);
        Vec3d a = new Vec3d(m.ax, m.ay, m.az);
        int el = m.element;
        if (m.variant > 0 && FxVariants.meshes(m, pos, a, follow)) {
            return;
        }
        Mesh mesh = null;
        switch (m.kind) {
            case 0: {
                mesh = new Slash(pos, FxMesh.hdir(m.ax, m.az), m.size, m.extra > 0.0f ? (double)m.extra : 2.4, (m.seed & 1) == 0 ? 0.45 : -0.45, 0.55 + (double)m.size * 0.25, 9);
                break;
            }
            case 1: {
                Vec3d f = FxMesh.hdir(m.ax, m.az);
                FxMesh.add(FxMesh.withEl(new Slash(pos.subtract(f.scale(m.size)), f, (double)m.size * 1.4, 1.1, 0.9, 0.3, 8), el));
                mesh = new Slash(pos.subtract(f.scale(m.size)), f, (double)m.size * 1.4, 1.1, -0.9, 0.3, 9);
                break;
            }
            case 2: {
                mesh = new Ring(pos.addVector(0.0, 0.08, 0.0), m.size, Math.max(4, m.dur + 2), true);
                break;
            }
            case 3: {
                FxMesh.add(FxMesh.withEl(new Shock(pos, m.size, m.seed, 7), el));
                mesh = new Orb(pos, pos, (double)m.size * 0.5, 6);
                break;
            }
            case 4: {
                mesh = new Beam(pos, a, Math.max(0.15, (double)m.size * 0.5), Math.max(3, m.dur + 2));
                break;
            }
            case 5: {
                FxMesh.add(FxMesh.withEl(new Orb(pos.addVector(0.0, 0.5, 0.0), pos.addVector(0.0, 0.5, 0.0), (double)m.size * 0.8, 7), el));
                FxMesh.add(FxMesh.withEl(new Shock(pos.addVector(0.0, 0.5, 0.0), (double)m.size * 1.2, m.seed, 7), el));
                mesh = new Ring(pos.addVector(0.0, 0.08, 0.0), (double)m.size * 1.4, 8, true);
                break;
            }
            case 6: {
                mesh = new Pillar(pos, m.size, Math.max(0.3, (double)m.extra * 0.5), Math.max(6, m.dur + 4));
                break;
            }
            case 9: {
                mesh = new Trail(pos, a, 8);
                break;
            }
            case 10: {
                mesh = new Shock(pos, Math.max(0.6, (double)m.size), m.seed, 4);
                if (!(a.lengthSquared() > 1.0E-4)) break;
                FxMesh.add(FxMesh.withEl(new HitStreak(pos, a.normalize(), Math.max(0.0f, Math.min(1.0f, m.extra)), m.seed), el));
                break;
            }
            case 11: {
                Orb met = new Orb(pos.add(FxClient.METEOR_FROM), pos, 1.1 + (double)m.size * 0.2, Math.max(4, m.dur));
                met.ease = 1.8;
                met.trail = 2.2;
                FxMesh.add(FxMesh.withEl(met, el));
                FxMesh.add(FxMesh.withEl(new MeteorRock(pos.add(FxClient.METEOR_FROM), pos, 0.75 + (double)m.size * 0.14, Math.max(4, m.dur), m.seed), el));
                FxMesh.add(FxMesh.withEl(new GroundShadow(pos.addVector(0.0, 0.06, 0.0), 0.9 + (double)m.size * 0.45, Math.max(4, m.dur)), el));
                mesh = new Rune(pos, m.size, Math.max(4, m.dur));
                break;
            }
            case 12: {
                Rune rn = new Rune(pos, m.size, Math.max(6, m.dur));
                // a Domain Weave floor: ay 77 marks ax as the pattern (0 runes, 1 hexes, 2 spikes)
                rn.pattern = m.ay == 77.0f ? Math.max(0, Math.min(2, Math.round(m.ax))) : 0;
                mesh = rn;
                break;
            }
            case 13: {
                mesh = new Rune(pos, m.size, Math.max(6, m.dur));
                break;
            }
            case 14: {
                mesh = new Crescent(pos, a, m.size, m.extra > 0.0f ? (double)m.extra : 0.8, Math.max(3, m.dur));
                break;
            }
            case 15: {
                mesh = new Bolt(pos, a, 0.12 * (double)(m.size > 0.0f ? m.size : 1.0f), m.seed, 5);
                break;
            }
            case 18: {
                mesh = new Pillar(pos, 2.5, Math.max(0.4, (double)m.size * 0.4), 10);
                break;
            }
            case 19: {
                mesh = new Vortex(pos, Math.max(0.6, (double)m.size), 2.0, Math.max(6, m.dur));
                break;
            }
            case 20: {
                mesh = new Ring(pos.addVector(0.0, 1.0, 0.0), 1.6 + (double)m.extra * 0.4, 5, false);
                break;
            }
            case 21: {
                mesh = new Spin(pos, Math.max(1.0, (double)m.size), Math.max(4, m.dur));
                break;
            }
            case 22: {
                Vec3d f = FxMesh.hdir(RNG.nextDouble() - 0.5, RNG.nextDouble() - 0.5);
                mesh = new Slash(pos.subtract(f.scale(m.size)), f, (double)m.size * 1.3, 1.0, (RNG.nextDouble() - 0.5) * 2.4, 0.22, 6);
                break;
            }
            case 23: {
                mesh = new Orb(pos, pos, 0.4 + (double)m.size * 0.6, 4);
                break;
            }
            case 30: {
                mesh = new Sword(pos, FxMesh.hdir(m.ax, m.az), m.size, Math.max(2, (int)m.extra), Math.max(8, m.dur));
                break;
            }
            case 31: {
                mesh = new Spear(pos, a, m.extra > 0.0f ? (double)m.extra : 1.5, m.size, m.size * 0.0f + 40.0f, Math.max(4, m.dur));
                break;
            }
            case 32: {
                mesh = new Crack(pos, a, m.size, m.seed, Math.max(10, m.dur));
                break;
            }
            case 33: {
                mesh = new Vortex(pos, m.size, m.extra > 0.0f ? (double)m.extra : 3.0, Math.max(6, m.dur));
                break;
            }
            case 34: {
                Dome dm = new Dome(pos, m.size, m.extra > 0.0f, Math.max(6, m.dur), m.extra >= 2.0f ? (int)m.extra : 0);
                // a Domain Weave shell: 0 sphere, 1 dome, 2 pillar, 3 box, 4 ring
                dm.shape = m.extra > 0.0f ? Math.max(0, Math.min(4, Math.round(m.ax))) : 0;
                mesh = dm;
                break;
            }
            case 35: {
                mesh = new Wall(pos, a, m.size, Math.max(8, m.dur));
                break;
            }
            case 36: {
                mesh = new Orb(pos, a.lengthSquared() > 0.0 ? a : pos, m.size, Math.max(3, m.dur));
                break;
            }
            case 37: {
                mesh = new Bolt(pos, a, Math.max(0.1, (double)m.size), m.seed, Math.max(3, m.dur));
                break;
            }
            case 25: {
                FxMesh.ultimate(m, pos, el);
                return;
            }
            case 24: {
                FxMesh.spellHit(m, pos, el);
                return;
            }
            case 50: 
            case 51: {
                return;
            }
            default: {
                return;
            }
        }
        if (mesh != null) {
            mesh.el = el;
            if (follow != null && (m.kind == 19 || m.kind == 21 || m.kind == 33 || m.kind == 34 || m.kind == 18)) {
                mesh.follow = follow;
            }
            FxMesh.add(mesh);
        }
    }

    static Mesh withEl(Mesh m, int el) {
        m.el = el;
        return m;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.world != lastWorld) {
            MESHES.clear();
            flashLeft = 0;
            vigLeft = 0;
            lastWorld = mc.world;
            if (mc.world == null) {
                return;
            }
        }
        if (mc.isGamePaused()) {
            return;
        }
        ++tickNo;
        MESHES.removeIf(m -> ++m.age >= m.life || m.follow != null && m.follow.isDead && m.age > 2);
        if (flashLeft > 0) {
            --flashLeft;
        }
        if (vigLeft > 0) {
            --vigLeft;
        }
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent e) {
        FxPerf.begin();
        try {
            this.render(e);
        }
        finally {
            FxPerf.end();
        }
    }

    private void render(RenderWorldLastEvent e) {
        if (MESHES.isEmpty() || DebugToggles.noMesh) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (view == null) {
            return;
        }
        float pt = e.getPartialTicks();
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * (double)pt;
        double fy = view.lastTickPosY + (view.posY - view.lastTickPosY) * (double)pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * (double)pt;
        Vec3d cam = new Vec3d(cx, fy + (double)view.getEyeHeight(), cz);
        boolean wasFog = GL11.glIsEnabled((int)2912);
        boolean wasAlpha = GL11.glIsEnabled((int)3008);
        boolean wasCull = GL11.glIsEnabled((int)2884);
        boolean wasTex = GL11.glIsEnabled((int)3553);
        boolean wasLight = GL11.glIsEnabled((int)2896);
        boolean wasBlend = GL11.glIsEnabled((int)3042);
        GlStateManager.setActiveTexture((int)OpenGlHelper.lightmapTexUnit);
        boolean wasLightmap = GL11.glIsEnabled((int)3553);
        GlStateManager.setActiveTexture((int)OpenGlHelper.defaultTexUnit);
        GlStateManager.pushMatrix();
        GlStateManager.translate((double)(-cx), (double)(-fy), (double)(-cz));
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.disableFog();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc((int)770, (int)1);
        GlStateManager.depthMask((boolean)false);
        GlStateManager.shadeModel((int)7425);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        Vec3d look = view.getLook(pt);
        int tpv = mc.gameSettings.thirdPersonView;
        double ldx = tpv == 2 ? -look.x : look.x;
        double ldy = tpv == 2 ? -look.y : look.y;
        double ldz = tpv == 2 ? -look.z : look.z;
        double back = tpv == 0 ? 0.5 : 4.5;
        double ox = cam.x - ldx * back;
        double oy = cam.y - ldy * back;
        double oz = cam.z - ldz * back;
        double halfV = Math.toRadians(Math.min(160.0, (double)mc.gameSettings.fovSetting * 1.4) / 2.0);
        double aspect = mc.displayHeight > 0 ? (double)mc.displayWidth / (double)mc.displayHeight : 1.7777777777777777;
        double cone = Math.min(Math.toRadians(88.0), Math.atan(Math.tan(halfV) * Math.sqrt(1.0 + aspect * aspect)));
        double coneSin = Math.sin(cone);
        double coneCos = Math.cos(cone);
        for (Mesh m : MESHES) {
            ResourceLocation tx;
            Vec3d mc0 = m.centre();
            lod = 1.0;
            if (mc0 != null) {
                boolean cull;
                double rad = m.radius() + 0.5;
                double vx = mc0.x - cam.x;
                double vy = mc0.y - cam.y;
                double vz = mc0.z - cam.z;
                double dist = Math.sqrt(vx * vx + vy * vy + vz * vz);
                boolean bl = cull = dist - rad > 64.0;
                if (!cull) {
                    double wx = mc0.x - ox;
                    double wy = mc0.y - oy;
                    double wz = mc0.z - oz;
                    double along = wx * ldx + wy * ldy + wz * ldz;
                    double perp = Math.sqrt(Math.max(0.0, wx * wx + wy * wy + wz * wz - along * along));
                    boolean bl2 = cull = perp * coneCos - along * coneSin > rad;
                }
                if (cull) {
                    m.skipped();
                    continue;
                }
                double d = Math.max(0.0, dist - rad * 0.5);
                lod = d <= 20.0 ? 1.0 : Math.max(0.4, 20.0 / d);
            }
            VertexFormat fmt = (tx = m.tex()) != null ? DefaultVertexFormats.POSITION_TEX_COLOR : DefaultVertexFormats.POSITION_COLOR;
            int stride = fmt.getNextOffset();
            if (tx != null) {
                GlStateManager.enableTexture2D();
                mc.getTextureManager().bindTexture(tx);
                GL11.glTexParameteri((int)3553, (int)10241, (int)9729);
                GL11.glTexParameteri((int)3553, (int)10240, (int)9729);
            }
            if (m.solid()) {
                GlStateManager.blendFunc((int)770, (int)771);
            } else if (!noShapes && FxPerf.q >= 0.6f && tx == null && Fx.primary(m.el) == Fx.SHADOW && !(m instanceof Dome)) {
                // shadow shape language: first darken what is behind the shape, then glow on top,
                // so shadow reads as a dark core with a violet rim instead of another light
                GlStateManager.blendFunc((int)0, (int)771);
                aMul = 0.55;
                b.begin(7, fmt);
                try {
                    curEl = Fx.SHADOW;
                    curT = (double)tickNo + (double)pt;
                    m.draw(b, (float)m.age + pt, cam);
                    if (b.getVertexCount() % 4 == 0) {
                        tes.draw();
                    } else {
                        b.finishDrawing();
                        b.reset();
                    }
                }
                catch (RuntimeException ex) {
                    b.finishDrawing();
                    b.reset();
                }
                aMul = 1.0;
                GlStateManager.blendFunc((int)770, (int)1);
            }
            b.begin(7, fmt);
            boolean ok = true;
            try {
                curEl = noShapes ? -1 : Fx.primary(m.el);
                curT = (double)tickNo + (double)pt;
                m.draw(b, (float)m.age + pt, cam);
            }
            catch (RuntimeException ex) {
                ok = false;
            }
            int n = b.getVertexCount();
            if (ok && n % 4 != 0) {
                ok = false;
            }
            ByteBuffer bb = b.getByteBuffer();
            int step = VALIDATE_MESHES ? 1 : 61;
            int i = 0;
            while (ok && i < n) {
                int o = i * stride;
                float x = bb.getFloat(o);
                float y = bb.getFloat(o + 4);
                float z = bb.getFloat(o + 8);
                if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z) || Math.abs((double)x - cam.x) > 256.0 || Math.abs((double)y - cam.y) > 256.0 || Math.abs((double)z - cam.z) > 256.0) {
                    ok = false;
                    DebugToggles.report("bad mesh " + m.getClass().getSimpleName() + " vertex " + x + " " + y + " " + z);
                }
                i = i + step >= n && i != n - 1 ? n - 1 : i + step;
            }
            if (ok) {
                tes.draw();
            } else {
                b.finishDrawing();
                b.reset();
                m.age = m.life;
            }
            if (tx != null) {
                GlStateManager.disableTexture2D();
            }
            if (!m.solid()) continue;
            GlStateManager.blendFunc((int)770, (int)1);
        }
        lod = 1.0;
        curEl = -1;
        GlStateManager.shadeModel((int)7424);
        GlStateManager.depthMask((boolean)true);
        GlStateManager.blendFunc((int)770, (int)771);
        if (!wasBlend) {
            GlStateManager.disableBlend();
        }
        if (wasFog) {
            GlStateManager.enableFog();
        }
        if (wasAlpha) {
            GlStateManager.enableAlpha();
        }
        if (wasCull) {
            GlStateManager.enableCull();
        }
        if (wasTex) {
            GlStateManager.enableTexture2D();
        }
        if (wasLight) {
            GlStateManager.enableLighting();
        }
        if (wasLightmap) {
            mc.entityRenderer.enableLightmap();
        }
        GlStateManager.resetColor();
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        float a;
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || flashLeft <= 0 && vigLeft <= 0) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        double w = sr.getScaledWidth_double();
        double h = sr.getScaledHeight_double();
        float pt = e.getPartialTicks();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SourceFactor)GlStateManager.SourceFactor.ONE, (GlStateManager.DestFactor)GlStateManager.DestFactor.ZERO);
        GlStateManager.shadeModel((int)7425);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        if (vigLeft > 0) {
            a = vigPow * Math.min(1.0f, ((float)vigLeft - pt) / 4.0f) * Math.min(1.0f, ((float)(vigDur - vigLeft) + pt) / 3.0f);
            double ex = w * 0.28;
            double ey = h * 0.28;
            b.pos(0.0, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
            b.pos(0.0, h, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
            b.pos(ex, h, 0.0).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            b.pos(ex, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            b.pos(w - ex, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            b.pos(w - ex, h, 0.0).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            b.pos(w, h, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
            b.pos(w, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
            b.pos(0.0, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
            b.pos(0.0, ey, 0.0).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            b.pos(w, ey, 0.0).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            b.pos(w, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
            b.pos(0.0, h - ey, 0.0).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            b.pos(0.0, h, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
            b.pos(w, h, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
            b.pos(w, h - ey, 0.0).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
        }
        if (flashLeft > 0) {
            a = flashPow * Math.max(0.0f, ((float)flashLeft - pt) / (float)flashDur);
            b.pos(0.0, 0.0, 0.0).color(flashCol[0], flashCol[1], flashCol[2], a).endVertex();
            b.pos(0.0, h, 0.0).color(flashCol[0], flashCol[1], flashCol[2], a).endVertex();
            b.pos(w, h, 0.0).color(flashCol[0], flashCol[1], flashCol[2], a).endVertex();
            b.pos(w, 0.0, 0.0).color(flashCol[0], flashCol[1], flashCol[2], a).endVertex();
        }
        tes.draw();
        GlStateManager.shadeModel((int)7424);
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    static {
        RNG = new Random();
        UP = new Vec3d(0.0, 1.0, 0.0);
        flashCol = new float[]{1.0f, 1.0f, 1.0f};
        flashDur = 1;
        vigDur = 1;
        lod = 1.0;
        NOISE = new Random();
        COS = new double[257][];
        SIN = new double[257][];
        SHADOW_BLACK = new float[]{0.02f, 0.02f, 0.03f};
        TRACKED = new WeakHashMap<Entity, Boolean>();
        WHITE = new float[]{1.0f, 1.0f, 1.0f};
        hitTick = -1;
        CIRCLE_A = new ResourceLocation("undyingarcana", "textures/fx/circle_a.png");
        CIRCLE_B = new ResourceLocation("undyingarcana", "textures/fx/circle_b.png");
        VALIDATE_MESHES = false;
    }

    static final class Nuke
    extends Mesh {
        final Vec3d c;
        final double R;

        Nuke(Vec3d c, double R, int life) {
            this.c = c;
            this.R = R;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c.addVector(0.0, this.R * 1.5, 0.0);
        }

        @Override
        double radius() {
            return this.R * 7.5 + 2.0;
        }

        private void band(BufferBuilder b, Vec3d o, double r, double w, double h, double a, float[] col, float[] edge) {
            FxMesh.flatRing(b, o.x, o.y, o.z, FxMesh.seg(80, 32), Math.max(0.0, r - w), r, r + w * 0.3, col, edge, a, a, h, a * 0.7);
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k;
            double fa;
            float[] m = this.main();
            float[] co = this.core();
            float[] dk = this.dark();
            if (t < 12.0) {
                double k2 = t / 12.0;
                FxMesh.disc(b, this.c.addVector(0.0, this.R * 0.3, 0.0), this.R * (1.5 + 4.0 * k2), cam, WHITE, co, 1.0 - k2);
            }
            double fk = Math.min(1.0, t / 8.0);
            double d = fa = t < 8.0 ? 1.0 : Math.max(0.0, 1.0 - (t - 8.0) / 34.0);
            if (fa > 0.0) {
                double fr = this.R * (0.25 + 0.7 * (1.0 - Math.pow(1.0 - fk, 3.0)));
                Vec3d fc = this.c.addVector(0.0, this.R * 0.3 + Math.max(0.0, t - 8.0) * this.R * 0.03, 0.0);
                FxMesh.disc(b, fc, fr * 1.7, cam, m, dk, 0.5 * fa);
                FxMesh.disc(b, fc, fr, cam, co, m, 0.95 * fa);
                FxMesh.disc(b, fc, fr * 0.55, cam, WHITE, co, fa);
            }
            if (t < 36.0) {
                k = t / 36.0;
                double e = 1.0 - (1.0 - k) * (1.0 - k);
                this.band(b, this.c.addVector(0.0, 0.2, 0.0), this.R * (0.6 + 4.6 * e), this.R * 0.3 * (1.0 - k * 0.5), this.R * 0.35 * (1.0 - k), (1.0 - k) * 0.9, m, co);
            }
            if (t > 3.0 && t < 70.0) {
                k = (t - 3.0) / 67.0;
                double e = 1.0 - (1.0 - k) * (1.0 - k);
                float[] beige = new float[]{0.85f, 0.78f, 0.66f};
                this.band(b, this.c.addVector(0.0, this.R * 0.9 + k * this.R * 0.4, 0.0), this.R * (1.2 + 5.5 * e), this.R * 0.45, 0.0, (1.0 - k) * 0.45, beige, beige);
            }
            if (t > 5.0) {
                k = Math.min(1.0, (t - 5.0) / 45.0);
                double e = 1.0 - (1.0 - k) * (1.0 - k);
                double a = Math.min(1.0, (t - 5.0) / 8.0) * Math.max(0.0, Math.min(1.0, ((double)this.life - t) / 40.0));
                double capY = this.R * 0.6 + this.R * 2.3 * e;
                double capR = this.R * (0.6 + 0.8 * e);
                Vec3d cap = this.c.addVector(0.0, capY, 0.0);
                for (int i = 0; i < 20; ++i) {
                    double q = Math.PI * 2 * (double)i / 20.0 + t * 0.01;
                    FxMesh.disc(b, cap.addVector(Math.cos(q) * capR, -this.R * 0.15, Math.sin(q) * capR), this.R * 0.6, cam, m, dk, 0.2 * a);
                }
                FxMesh.disc(b, cap, capR * 0.9, cam, co, m, 0.22 * a);
                for (int j = 0; j < 8; ++j) {
                    FxMesh.disc(b, this.c.addVector(0.0, capY * (double)j / 8.0, 0.0), this.R * 0.4, cam, m, dk, 0.14 * a);
                }
            }
        }
    }

    public static final class CastCircles
    extends Mesh {
        final EntityLivingBase p;
        public float rings;
        public int max;
        public boolean ult;
        double releaseAt = -1.0;
        CastCircles twin;
        CastCircles parent;
        private static final double[] SPIN = new double[]{0.06, -0.11, 0.035, -0.085, 0.13, -0.05, 0.09, -0.14, 0.045, -0.07};
        private static final double[] SIZE = new double[]{1.0, 0.8, 1.14, 0.88, 1.06, 0.76, 1.18, 0.86, 0.96, 1.1};

        CastCircles(EntityLivingBase p, int el) {
            this.p = p;
            this.el = el;
            this.life = 2400;
        }

        public void release() {
            if (this.releaseAt < 0.0) {
                this.releaseAt = this.age;
            }
        }

        public void kill() {
            this.age = this.life;
            if (this.twin != null) {
                this.twin.age = this.twin.life;
            }
        }

        @Override
        ResourceLocation tex() {
            return this.parent != null ? CIRCLE_B : CIRCLE_A;
        }

        private static double[] motion(int k, double t) {
            double ph = (double)k * 1.7;
            double ox = 0.0;
            double oy = 0.0;
            double tiltX = 0.0;
            double tiltY = 0.0;
            double rm = 1.0;
            double rot = t * SPIN[k % SPIN.length];
            switch (k % 4) {
                case 1: {
                    rm = 1.0 + 0.09 * Math.sin(t * 0.22 + ph);
                    break;
                }
                case 2: {
                    tiltX = 0.22 * Math.sin(t * 0.13 + ph);
                    tiltY = 0.16 * Math.cos(t * 0.11 + ph);
                    break;
                }
                case 3: {
                    ox = 0.07 * Math.cos(t * 0.16 + ph);
                    oy = 0.07 * Math.sin(t * 0.16 + ph);
                    rot += 0.7 * Math.sin(t * 0.09 + ph);
                    break;
                }
            }
            return new double[]{ox, oy, tiltX, tiltY, rm, rot};
        }

        private static double pop(double x) {
            x = Math.max(0.0, Math.min(1.0, x));
            double c = 1.7;
            double u = x - 1.0;
            return 1.0 + (c + 1.0) * u * u * u + c * u * u;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            boolean wings;
            double rel;
            if (this.parent != null) {
                if (this.parent.age >= this.parent.life) {
                    this.age = this.life;
                    return;
                }
                this.rings = this.parent.rings;
                this.max = this.parent.max;
                this.ult = this.parent.ult;
                this.releaseAt = this.parent.releaseAt;
                this.el = this.parent.el;
            }
            if (this.p == null || this.p.isDead) {
                this.age = this.life;
                return;
            }
            float pt = (float)Math.max(0.0, Math.min(1.0, t - (double)this.age));
            rel = this.releaseAt < 0.0 ? -1.0 : (t - this.releaseAt) / (this.ult ? 12.0 : 8.0);
            if (rel >= 1.0) {
                this.age = this.life;
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            boolean fp = this.p == mc.getRenderViewEntity() && mc.gameSettings.thirdPersonView == 0;
            Vec3d look = this.p.getLook(pt);
            Vec3d eye = this.p.getPositionEyes(pt);
            boolean bl = wings = this.max >= 10;
            double scale = this.ult ? (wings ? 1.3 : 2.0) : 1.0;
            int n = Math.max(1, (int)Math.ceil(this.rings));
            int front = wings ? 4 : n;
            Vec3d right = new Vec3d(-look.z, 0.0, look.x);
            right = right.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : right.normalize();
            Vec3d upv = right.crossProduct(look).normalize();
            double relA = rel < 0.0 ? 1.0 : 1.0 - rel * rel;
            int newest = Math.max(0, (int)Math.ceil(this.rings) - 1);
            boolean odd = this.parent != null;
            for (int k = 0; k < n; ++k) {
                Vec3d nrm;
                Vec3d c;
                double a;
                double r;
                if (k % 2 == 1 != odd) continue;
                double part = Math.max(0.0f, Math.min(1.0f, this.rings - (float)k));
                if (this.rings <= 0.0f && k == 0) {
                    part = 1.0;
                }
                if (part <= 0.0) continue;
                double[] mo = CastCircles.motion(k, t);
                double grow = 0.3 + 0.7 * CastCircles.pop(part);
                double lit = rel >= 0.0 || k == newest ? 1.0 : 0.6;
                double ringSize = SIZE[k % SIZE.length] * mo[4];
                if (k >= front) {
                    int j = (k - front) / 2;
                    double side = (k - front) % 2 == 0 ? -1.0 : 1.0;
                    double fwd = fp ? 2.8 : 0.35 - 0.12 * (double)j;
                    double lat = (fp ? 1.25 + 0.6 * (double)j : 1.05 + 0.8 * (double)j) * scale;
                    double up = (fp ? 0.3 + 0.38 * (double)j : 0.05 + 0.45 * (double)j) * scale;
                    r = (fp ? 0.3 - 0.03 * (double)j : 0.5 - 0.06 * (double)j) * scale;
                    if (rel >= 0.0) {
                        fwd += rel * (double)(3 + j) * scale;
                        lat *= 1.0 - rel;
                        up *= 1.0 - rel;
                        r *= 1.0 + rel * 0.5;
                    }
                    a = part * lit * (fp ? 0.38 : 0.75) * relA * (rel >= 0.0 ? 1.3 : 1.0);
                    c = eye.add(look.scale(fwd)).add(right.scale(side * lat)).addVector(0.0, up + (fp ? -0.12 : -0.3), 0.0);
                    nrm = look.add(right.scale(-side * 0.25));
                } else {
                    double dist = (fp ? (this.ult ? 2.6 : 1.9) : 0.9) + (double)k * (fp ? 0.65 : 0.55) * scale;
                    r = 0.72 * scale * Math.max(0.3, 1.0 - 0.14 * (double)k);
                    if (rel >= 0.0) {
                        dist += rel * (3.0 + (double)k * 1.5) * scale;
                        r *= 1.0 + rel * 0.9;
                    }
                    a = part * lit * (fp ? 0.42 : 0.8) * relA * (rel >= 0.0 ? 1.4 : 1.0);
                    c = eye.add(look.scale(dist)).addVector(0.0, fp ? -0.12 : -0.3, 0.0);
                    nrm = look;
                }
                double still = rel >= 0.0 ? 1.0 - rel : 1.0;
                c = c.add(right.scale(mo[0] * scale * still)).add(upv.scale(mo[1] * scale * still));
                nrm = nrm.add(right.scale(mo[2] * still)).add(upv.scale(mo[3] * still)).normalize();
                FxMesh.glowCircle(b, this, c, nrm, r * ringSize * grow, mo[5], a);
            }
            if (this.ult && !odd) {
                Vec3d back = eye.subtract(look.scale(fp ? 0.0 : 0.6)).addVector(0.0, 0.2, 0.0);
                if (!fp) {
                    FxMesh.glowCircle(b, this, back, look, 1.6, -t * 0.03, 0.55 * relA);
                }
                FxMesh.glowCircle(b, this, new Vec3d(eye.x, this.p.posY + 0.05, eye.z), UP, 3.2, t * 0.02, 0.6 * relA);
            }
        }
    }

    static final class Circle
    extends Mesh {
        final Vec3d c;
        final Vec3d n;
        final double r;
        final double spin;
        final double rise;
        final int delay;
        final boolean alt;

        Circle(Vec3d c, Vec3d n, double r, double spin, int delay, int life, boolean alt, double rise) {
            this.c = c;
            this.n = n.normalize();
            this.r = r;
            this.spin = spin;
            this.delay = delay;
            this.life = life;
            this.alt = alt;
            this.rise = rise;
        }

        @Override
        Vec3d centre() {
            return this.c.addVector(0.0, this.rise * (double)this.life / 2.0, 0.0);
        }

        @Override
        double radius() {
            return this.r * 1.42 + Math.abs(this.rise) * (double)this.life / 2.0 + 0.5;
        }

        @Override
        ResourceLocation tex() {
            return this.alt ? CIRCLE_B : CIRCLE_A;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double lt = t - (double)this.delay;
            if (lt < 0.0) {
                return;
            }
            double grow = 1.0 - Math.pow(1.0 - Math.min(1.0, lt / 5.0), 3.0);
            double a = Math.min(1.0, lt / 3.0) * Math.max(0.0, Math.min(1.0, ((double)this.life - t) / 14.0));
            FxMesh.glowCircle(b, this, this.c.addVector(0.0, this.rise * lt, 0.0), this.n, this.r * (0.5 + 0.5 * grow), lt * this.spin, a);
        }
    }

    static final class Shards
    extends Mesh {
        final Vec3d[] base;
        final Vec3d[] dir;
        final double[] len;
        final Vec3d c;
        final double r;

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.r * 0.8 + 0.6 + this.r * 0.35 + 1.4 + 0.5;
        }

        Shards(Vec3d c, double r, long seed, int life) {
            this.c = c;
            this.r = r;
            Random R = new Random(seed);
            int n = 6 + (int)Math.min(8.0, r * 2.0);
            this.base = new Vec3d[n];
            this.dir = new Vec3d[n];
            this.len = new double[n];
            for (int i = 0; i < n; ++i) {
                double a = Math.PI * 2 * (double)i / (double)n + R.nextDouble() * 0.5;
                double d = r * (0.25 + R.nextDouble() * 0.55);
                double out = 0.25 + R.nextDouble() * 0.55;
                this.base[i] = c.addVector(Math.cos(a) * d, -0.05, Math.sin(a) * d);
                this.dir[i] = new Vec3d(Math.cos(a) * out, 1.0, Math.sin(a) * out).normalize();
                this.len[i] = 0.6 + r * 0.35 + R.nextDouble() * 0.8;
            }
            this.life = life;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double grow = Math.min(1.0, t / 2.5);
            grow = 1.0 - (1.0 - grow) * (1.0 - grow);
            double fade = this.fade(t, 0.0, (double)this.life * 0.45);
            for (int i = 0; i < this.base.length; ++i) {
                Vec3d d = this.dir[i];
                Vec3d s1 = d.crossProduct(UP);
                s1 = s1.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : s1.normalize();
                Vec3d s2 = s1.crossProduct(d).normalize();
                double w = 0.1 + this.len[i] * 0.09;
                Vec3d tip = this.base[i].add(d.scale(this.len[i] * grow));
                Vec3d[] k = new Vec3d[]{this.base[i].add(s1.scale(w)), this.base[i].add(s2.scale(w)), this.base[i].add(s1.scale(-w)), this.base[i].add(s2.scale(-w))};
                for (int j = 0; j < 4; ++j) {
                    FxMesh.tri(b, tip, k[j], k[(j + 1) % 4], j % 2 == 0 ? this.core() : this.main(), 0.45 * fade);
                }
                FxMesh.beamLine(b, new Vec3d[]{this.base[i], tip}, 0.05, 0.6 * fade, cam, this.main(), this.core());
            }
        }
    }

    static final class Decal
    extends Mesh {
        final Vec3d c;
        final double r;
        final long seed;

        Decal(Vec3d c, double r, long seed, int life) {
            this.c = c;
            this.r = r;
            this.seed = seed;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.r * 1.3 + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 1.5, (double)this.life * 0.6);
            if (fade <= 0.0) {
                return;
            }
            double rr = this.r * Math.min(1.0, 0.45 + t / 5.0);
            float[] m = this.main();
            float[] co = this.core();
            float[] dk = this.dark();
            FxMesh.flatDisc(b, this.c, rr, m, dk, 0.32 * fade);
            int n = FxMesh.seg(40, 16);
            double bw = 0.12 + this.r * 0.05;
            FxMesh.flatRing(b, this.c.x, this.c.y, this.c.z, n, Math.max(0.0, rr - bw), rr, rr + bw * 0.4, m, co, 0.55 * fade, 0.55 * fade, 0.0, 0.0);
            Random R = NOISE;
            R.setSeed(this.seed);
            int kind = Fx.primary(this.el);
            switch (kind) {
                case 1: 
                case 9: {
                    for (int i = 0; i < 9; ++i) {
                        double a = R.nextDouble() * Math.PI * 2.0;
                        double d = Math.sqrt(R.nextDouble()) * rr * 0.9;
                        double fl = 0.55 + 0.45 * Math.sin(t * (0.6 + R.nextDouble()) + (double)i * 2.3);
                        FxMesh.flatDisc(b, this.c.addVector(Math.cos(a) * d, 0.005, Math.sin(a) * d), 0.18 + R.nextDouble() * 0.25, co, m, 0.8 * fade * fl);
                    }
                    break;
                }
                case 2: {
                    for (int i = 0; i < 6; ++i) {
                        double a = (double)i * Math.PI / 3.0 + R.nextDouble() * 0.2;
                        Vec3d d = new Vec3d(Math.cos(a), 0.0, Math.sin(a));
                        Vec3d tip = this.c.add(d.scale(rr * 1.05));
                        FxMesh.groundLine(b, new Vec3d[]{this.c, this.c.add(d.scale(rr * 0.5)), tip}, 0.1 + this.r * 0.03, 0.7 * fade, m, co);
                        Vec3d mid = this.c.add(d.scale(rr * 0.6));
                        for (int s = -1; s <= 1; s += 2) {
                            Vec3d tw = new Vec3d(Math.cos(a + (double)s * 0.7), 0.0, Math.sin(a + (double)s * 0.7));
                            FxMesh.groundLine(b, new Vec3d[]{mid, mid.add(tw.scale(rr * 0.3))}, 0.07, 0.6 * fade, m, co);
                        }
                    }
                    break;
                }
                case 3: 
                case 5: {
                    for (int i = 0; i < 6; ++i) {
                        double a = (double)i * Math.PI / 3.0 + R.nextDouble() * 0.8;
                        Vec3d[] p = new Vec3d[5];
                        for (int j = 0; j < 5; ++j) {
                            double d = rr * 1.2 * (double)j / 4.0;
                            double ja = a + (j == 0 ? 0.0 : (R.nextDouble() - 0.5) * 0.6);
                            p[j] = this.c.addVector(Math.cos(ja) * d, 0.004, Math.sin(ja) * d);
                        }
                        FxMesh.groundLine(b, p, kind == 5 ? 0.16 : 0.1, 0.75 * fade, m, co);
                    }
                    break;
                }
                case 4: 
                case 10: 
                case 11: {
                    for (int arm = 0; arm < 3; ++arm) {
                        int k = 12;
                        Vec3d[] p = new Vec3d[k];
                        double dirn = kind == 11 ? 1.0 : -1.0;
                        for (int j = 0; j < k; ++j) {
                            double u = (double)j / (double)(k - 1);
                            double a = (double)arm * Math.PI * 2.0 / 3.0 + u * 2.6 * dirn + t * 0.06 * dirn;
                            p[j] = this.c.addVector(Math.cos(a) * rr * u, 0.004, Math.sin(a) * rr * u);
                        }
                        FxMesh.groundLine(b, p, 0.14, 0.65 * fade, m, co);
                    }
                    break;
                }
                case 13: {
                    for (int i = 0; i < 7; ++i) {
                        double a = R.nextDouble() * Math.PI * 2.0;
                        double d = Math.sqrt(R.nextDouble()) * rr * 0.85;
                        double bob = 0.6 + 0.4 * Math.sin(t * 0.4 + (double)i * 1.9);
                        FxMesh.flatDisc(b, this.c.addVector(Math.cos(a) * d, 0.005, Math.sin(a) * d), (0.15 + R.nextDouble() * 0.2) * bob + 0.05, m, dk, 0.8 * fade);
                    }
                    break;
                }
                default: {
                    for (int tr = 0; tr < 2; ++tr) {
                        Vec3d[] p = new Vec3d[4];
                        for (int i = 0; i < 4; ++i) {
                            double a = t * 0.05 + (double)tr * Math.PI / 3.0 + (double)i * Math.PI * 2.0 / 3.0;
                            p[i] = this.c.addVector(Math.cos(a) * rr * 0.8, 0.004, Math.sin(a) * rr * 0.8);
                        }
                        FxMesh.groundLine(b, p, 0.08, 0.6 * fade, m, co);
                    }
                }
            }
        }
    }

    static final class SpellOrb
    extends Mesh {
        final double r;
        final Vec3d[] hist = new Vec3d[14];
        int histN;
        int lastAge = -1;

        SpellOrb(float size, boolean big) {
            this.r = Math.max(0.13, Math.min(1.1, (double)size * 0.5)) * (big ? 1.6 : 1.0);
            this.life = 12000;
        }

        @Override
        Vec3d centre() {
            return this.follow == null ? null : new Vec3d(this.follow.posX, this.follow.posY, this.follow.posZ);
        }

        @Override
        double radius() {
            return 2.5 + this.r * 12.0;
        }

        private void track() {
            Entity e = this.follow;
            if (e != null && this.age != this.lastAge) {
                this.lastAge = this.age;
                System.arraycopy(this.hist, 0, this.hist, 1, this.hist.length - 1);
                this.hist[0] = new Vec3d(e.lastTickPosX, e.lastTickPosY, e.lastTickPosZ);
                this.histN = Math.min(this.hist.length, this.histN + 1);
            }
        }

        @Override
        void skipped() {
            this.track();
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double d;
            Entity e = this.follow;
            if (e == null || e.isInvisible()) {
                return;
            }
            double pt = Math.max(0.0, Math.min(1.0, t - (double)this.age));
            Vec3d prev = new Vec3d(e.lastTickPosX, e.lastTickPosY, e.lastTickPosZ);
            Vec3d now = new Vec3d(e.posX, e.posY, e.posZ);
            Vec3d c = prev.add(now.subtract(prev).scale(pt));
            this.track();
            Vec3d vel = now.subtract(prev);
            if (vel.lengthSquared() < 1.0E-5 && this.histN > 1 && this.hist[1] != null) {
                vel = this.hist[0].subtract(this.hist[1]);
            }
            Vec3d fwd = vel.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : vel.normalize();
            Vec3d s1 = fwd.crossProduct(UP);
            s1 = s1.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : s1.normalize();
            Vec3d s2 = s1.crossProduct(fwd).normalize();
            Vec3d dir = c.subtract(cam);
            if (dir.lengthSquared() < 1.0E-4) {
                return;
            }
            Vec3d right = (dir = dir.normalize()).crossProduct(UP);
            right = right.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : right.normalize();
            Vec3d up = right.crossProduct(dir).normalize();
            double fadeIn = Math.min(1.0, t / 2.0);
            ArrayList<Vec3d> pts = new ArrayList<Vec3d>();
            pts.add(c);
            double maxLen = 1.6 + this.r * 9.0;
            double len = 0.0;
            Vec3d last = c;
            for (int i = 0; i < this.histN && this.hist[i] != null && !((d = this.hist[i].distanceTo(last)) > 12.0); ++i) {
                if (d < 0.001) continue;
                if (len + d >= maxLen) {
                    pts.add(last.add(this.hist[i].subtract(last).scale((maxLen - len) / d)));
                    break;
                }
                pts.add(this.hist[i]);
                len += d;
                last = this.hist[i];
            }
            if (pts.size() >= 2) {
                Vec3d[] p = pts.toArray(new Vec3d[0]);
                FxMesh.taper(b, p, this.r * 1.15, 0.7 * fadeIn, cam, this.main(), this.core());
                FxMesh.taper(b, p, this.r * 2.4, 0.22 * fadeIn, cam, this.dark(), this.main());
            }
            double pulse = 1.0 + 0.12 * Math.sin(t * 1.3);
            FxMesh.disc(b, c, this.r * 3.6 * pulse, cam, this.main(), this.dark(), 0.26 * fadeIn);
            FxMesh.disc(b, c, this.r * 1.8, cam, this.main(), this.main(), 0.55 * fadeIn);
            FxMesh.disc(b, c, this.r * 0.95 * pulse, cam, this.core(), this.core(), 0.95 * fadeIn);
            FxMesh.disc(b, c, this.r * 0.45, cam, WHITE, this.core(), fadeIn);
            int p1 = Fx.primary(this.el);
            int p2 = Fx.secondary(this.el);
            this.accent(b, p1, c, fwd, s1, s2, right, up, t, cam, fadeIn);
            if (p2 != p1) {
                this.accent(b, p2, c, fwd, s1, s2, right, up, t + 7.0, cam, 0.55 * fadeIn);
            }
        }

        private void accent(BufferBuilder b, int kind, Vec3d c, Vec3d fwd, Vec3d s1, Vec3d s2, Vec3d right, Vec3d up, double t, Vec3d cam, double k) {
            switch (kind) {
                case 1: 
                case 9: {
                    for (int i = 0; i < 6; ++i) {
                        double ph = (double)i * 1.047 + t * 0.5;
                        Vec3d off = s1.scale(Math.cos(ph)).add(s2.scale(Math.sin(ph)));
                        double l = this.r * (2.2 + 0.9 * Math.sin(t * 1.7 + (double)i * 2.1));
                        Vec3d a0 = c.add(off.scale(this.r * 0.45));
                        Vec3d a1 = a0.add(fwd.scale(-l * 0.5)).add(off.scale(this.r * 0.45)).addVector(0.0, this.r * 0.35, 0.0);
                        Vec3d a2 = a0.add(fwd.scale(-l)).add(off.scale(this.r * 0.2)).addVector(0.0, this.r * 0.8, 0.0);
                        FxMesh.taper(b, new Vec3d[]{a0, a1, a2}, this.r * 0.5, 0.8 * k, cam, this.main(), this.core());
                    }
                    break;
                }
                case 2: {
                    int i;
                    double spin = t * 0.25;
                    Vec3d a1 = s1.scale(Math.cos(spin)).add(s2.scale(Math.sin(spin)));
                    Vec3d a2 = s1.scale(-Math.sin(spin)).add(s2.scale(Math.cos(spin)));
                    Vec3d tip = c.add(fwd.scale(this.r * 2.1));
                    Vec3d tail = c.add(fwd.scale(-this.r * 1.7));
                    Vec3d[] eq = new Vec3d[]{c.add(a1.scale(this.r * 0.75)), c.add(a2.scale(this.r * 0.75)), c.add(a1.scale(-this.r * 0.75)), c.add(a2.scale(-this.r * 0.75))};
                    for (i = 0; i < 4; ++i) {
                        FxMesh.tri(b, tip, eq[i], eq[(i + 1) % 4], i % 2 == 0 ? this.core() : this.main(), 0.42 * k);
                        FxMesh.tri(b, tail, eq[i], eq[(i + 1) % 4], this.main(), 0.3 * k);
                        FxMesh.beamLine(b, new Vec3d[]{tip, eq[i], tail}, 0.02 + this.r * 0.04, 0.75 * k, cam, this.main(), this.core());
                    }
                    for (i = 0; i < 3; ++i) {
                        double a = t * 0.35 + (double)i * 2.094;
                        Vec3d o = s1.scale(Math.cos(a)).add(s2.scale(Math.sin(a)));
                        Vec3d sp = c.add(o.scale(this.r * 2.1)).add(fwd.scale(-this.r * 0.7 * Math.sin(a * 2.0)));
                        FxMesh.glowBox(b, sp, fwd, o, fwd.crossProduct(o), this.r * 0.38, this.r * 0.1, this.r * 0.1, this.core(), this.main(), 0.85 * k);
                    }
                    break;
                }
                case 3: {
                    Random rr = NOISE;
                    rr.setSeed((long)this.follow.getEntityId() * 31L + (long)(t / 1.5));
                    for (int i = 0; i < 4; ++i) {
                        Vec3d d = new Vec3d(rr.nextDouble() - 0.5, rr.nextDouble() - 0.5, rr.nextDouble() - 0.5);
                        if (d.lengthSquared() < 0.001) continue;
                        d = d.normalize();
                        double l = this.r * (2.0 + rr.nextDouble() * 2.2);
                        Vec3d[] p = new Vec3d[5];
                        p[0] = c;
                        for (int j = 1; j < 5; ++j) {
                            p[j] = c.add(d.scale(l * (double)j / 4.0)).add(new Vec3d(rr.nextDouble() - 0.5, rr.nextDouble() - 0.5, rr.nextDouble() - 0.5).scale(this.r * 0.7));
                        }
                        FxMesh.beamLine(b, p, 0.025 + this.r * 0.05, (0.55 + 0.45 * rr.nextDouble()) * k, cam, this.main(), this.core());
                    }
                    break;
                }
                case 4: 
                case 10: {
                    for (int ring = 0; ring < 2; ++ring) {
                        double tilt = ring == 0 ? 0.7 : -0.7;
                        double rot = t * (ring == 0 ? 0.3 : -0.42);
                        Vec3d u = s1.scale(Math.cos(rot)).add(s2.scale(Math.sin(rot)));
                        Vec3d w = s2.scale(Math.cos(rot)).subtract(s1.scale(Math.sin(rot)));
                        Vec3d vv = fwd.scale(Math.cos(tilt)).add(w.scale(Math.sin(tilt)));
                        int n = FxMesh.seg(26, 12);
                        Vec3d[] p = new Vec3d[n + 1];
                        Vec3d[] d = new Vec3d[n + 1];
                        double[] ws = new double[n + 1];
                        double[] as = new double[n + 1];
                        for (int i = 0; i <= n; ++i) {
                            double th = Math.PI * 2 * (double)i / (double)n;
                            Vec3d rad = u.scale(Math.cos(th)).add(vv.scale(Math.sin(th)));
                            p[i] = c.add(rad.scale(this.r * 1.9));
                            d[i] = rad;
                            ws[i] = this.r * 0.2;
                            as[i] = 0.6 * k * (0.45 + 0.55 * Math.sin(th * 3.0 + t * 0.8));
                        }
                        FxMesh.ribbon(b, p, d, ws, as, this.main(), this.core());
                    }
                    break;
                }
                case 11: {
                    for (int h = 0; h < 2; ++h) {
                        int n = 14;
                        Vec3d[] p = new Vec3d[n];
                        for (int i = 0; i < n; ++i) {
                            double u = (double)i / (double)(n - 1);
                            double ang = u * 7.0 + t * 0.9 + (double)h * Math.PI;
                            Vec3d o = s1.scale(Math.cos(ang)).add(s2.scale(Math.sin(ang)));
                            p[i] = c.add(fwd.scale(-u * this.r * 7.0)).add(o.scale(this.r * (0.6 + 1.0 * u)));
                        }
                        FxMesh.taper(b, p, this.r * 0.32, 0.65 * k, cam, this.main(), this.core());
                    }
                    break;
                }
                case 7: 
                case 12: {
                    for (int i = 0; i < 8; ++i) {
                        double a = (double)i * Math.PI / 4.0 + t * 0.08;
                        double l = this.r * (i % 2 == 0 ? 3.4 : 2.0) * (0.85 + 0.15 * Math.sin(t * 0.7 + (double)i));
                        Vec3d d = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                        FxMesh.taper(b, new Vec3d[]{c, c.add(d.scale(l * 0.5)), c.add(d.scale(l))}, this.r * 0.24, 0.8 * k, cam, this.main(), this.core());
                    }
                    break;
                }
                case 13: {
                    for (int i = 0; i < 5; ++i) {
                        double a = t * 0.3 + (double)i * 1.2566;
                        double bob = Math.sin(t * 0.5 + (double)i * 1.7);
                        Vec3d o = s1.scale(Math.cos(a)).add(s2.scale(Math.sin(a)));
                        Vec3d sp = c.add(o.scale(this.r * 1.8)).add(fwd.scale(-this.r * (0.6 + bob * 0.8)));
                        FxMesh.disc(b, sp, this.r * (0.4 + 0.12 * bob), cam, this.main(), this.dark(), 0.75 * k);
                        FxMesh.disc(b, sp, this.r * 0.15, cam, this.core(), this.main(), 0.8 * k);
                    }
                    break;
                }
                case 5: {
                    double a = t * 0.4;
                    Vec3d x = s1.scale(Math.cos(a)).add(s2.scale(Math.sin(a)));
                    Vec3d y = fwd.crossProduct(x);
                    FxMesh.glowBox(b, c, x, y, fwd, this.r * 0.8, this.r * 0.75, this.r * 0.85, this.dark(), this.main(), 0.95 * k);
                    for (int i = 0; i < 3; ++i) {
                        double q = -t * 0.5 + (double)i * 2.094;
                        Vec3d o = s1.scale(Math.cos(q)).add(s2.scale(Math.sin(q)));
                        FxMesh.box(b, c.add(o.scale(this.r * 1.9)), o, fwd.crossProduct(o), fwd, this.r * 0.22, this.r * 0.22, this.r * 0.22, this.main(), 0.6 * k);
                    }
                    break;
                }
                default: {
                    int n = FxMesh.seg(28, 12);
                    Vec3d[] ring = new Vec3d[n + 1];
                    for (int i = 0; i <= n; ++i) {
                        double a = Math.PI * 2 * (double)i / (double)n;
                        ring[i] = c.add(right.scale(Math.cos(a) * this.r * 2.3)).add(up.scale(Math.sin(a) * this.r * 2.3));
                    }
                    FxMesh.beamLine(b, ring, this.r * 0.1, 0.6 * k, cam, this.main(), this.core());
                    for (int tr = 0; tr < 2; ++tr) {
                        Vec3d[] p = new Vec3d[4];
                        for (int i = 0; i < 4; ++i) {
                            double a = t * 0.12 + (double)tr * Math.PI / 3.0 + (double)i * Math.PI * 2.0 / 3.0;
                            p[i] = c.add(right.scale(Math.cos(a) * this.r * 2.3)).add(up.scale(Math.sin(a) * this.r * 2.3));
                        }
                        FxMesh.beamLine(b, p, this.r * 0.07, 0.5 * k, cam, this.main(), this.core());
                    }
                }
            }
        }
    }

    static final class Trail
    extends Mesh {
        Vec3d a0;
        Vec3d a1;

        Trail(Vec3d a0, Vec3d a1, int life) {
            this.a0 = a0;
            this.a1 = a1;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.a0.add(this.a1).scale(0.5).addVector(0.0, 0.95, 0.0);
        }

        @Override
        double radius() {
            return this.a0.distanceTo(this.a1) / 2.0 + 1.2;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = 1.0 - Math.min(1.0, t / (double)this.life);
            int n = 10;
            Vec3d[] p = new Vec3d[n + 1];
            Vec3d[] d = new Vec3d[n + 1];
            double[] ws = new double[n + 1];
            double[] as = new double[n + 1];
            for (int i = 0; i <= n; ++i) {
                double u = (double)i / (double)n;
                p[i] = this.a0.add(this.a1.subtract(this.a0).scale(u)).addVector(0.0, 0.95, 0.0);
                d[i] = UP;
                ws[i] = 0.95;
                as[i] = fade * u * 0.7;
            }
            FxMesh.band(b, p, d, ws, as, this.main());
        }
    }

    static final class Spin
    extends Mesh {
        Vec3d c;
        double r;

        Spin(Vec3d c, double r, int life) {
            this.c = c;
            this.r = r;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return (this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY, this.follow.posZ) : this.c).addVector(0.0, 1.0, 0.0);
        }

        @Override
        double radius() {
            return this.r + 1.0;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 1.0, 4.0);
            Vec3d o = (this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY, this.follow.posZ) : this.c).addVector(0.0, 1.0, 0.0);
            int n = FxMesh.seg(18, 8);
            for (int s = 0; s < 2; ++s) {
                double head = t * 1.1 + (double)s * Math.PI;
                Vec3d[] p = new Vec3d[n + 1];
                Vec3d[] d = new Vec3d[n + 1];
                double[] ws = new double[n + 1];
                double[] as = new double[n + 1];
                for (int i = 0; i <= n; ++i) {
                    double u = (double)i / (double)n;
                    double a = head - 2.2 * (1.0 - u);
                    Vec3d rad = new Vec3d(Math.cos(a), 0.0, Math.sin(a));
                    p[i] = o.add(rad.scale(this.r)).addVector(0.0, Math.sin(a * 0.5 + (double)s) * 0.25, 0.0);
                    d[i] = rad;
                    ws[i] = 0.5 * u + 0.05;
                    as[i] = fade * u;
                }
                FxMesh.ribbon(b, p, d, ws, as, this.main(), this.core());
            }
        }
    }

    static final class Bolt
    extends Mesh {
        Vec3d a0;
        Vec3d a1;
        double w;
        long seed;

        Bolt(Vec3d a0, Vec3d a1, double w, long seed, int life) {
            this.a0 = a0;
            this.a1 = a1;
            this.w = w;
            this.seed = seed;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.a0.add(this.a1).scale(0.5);
        }

        @Override
        double radius() {
            return this.a0.distanceTo(this.a1) / 2.0 + 1.5 + this.w * 4.0;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            Random r = NOISE;
            r.setSeed(this.seed + (long)((int)(t / 2.0)));
            double fade = this.fade(t, 0.0, (double)this.life * 0.5) * (0.7 + 0.3 * r.nextDouble());
            Vec3d d = this.a1.subtract(this.a0);
            double len = d.lengthVector();
            int n = Math.max(4, (int)(len / 0.8));
            Vec3d[] p = new Vec3d[n + 1];
            double jit = Math.min(1.1, len * 0.1);
            for (int i = 0; i <= n; ++i) {
                double u = (double)i / (double)n;
                Vec3d o = i == 0 || i == n ? Vec3d.ZERO : new Vec3d((r.nextDouble() - 0.5) * jit, (r.nextDouble() - 0.5) * jit, (r.nextDouble() - 0.5) * jit);
                p[i] = this.a0.add(d.scale(u)).add(o);
            }
            FxMesh.beamLine(b, p, this.w, fade, cam, this.main(), this.core());
            FxMesh.disc(b, this.a1, this.w * 4.0, cam, this.core(), this.main(), fade);
        }
    }

    static final class Shock
    extends Mesh {
        Vec3d c;
        double r;
        Vec3d[] rays;

        Shock(Vec3d c, double r, long seed, int life) {
            this.c = c;
            this.r = r;
            Random rr = new Random(seed);
            this.rays = new Vec3d[12];
            for (int i = 0; i < this.rays.length; ++i) {
                double a = Math.PI * 2 * (double)i / (double)this.rays.length + rr.nextDouble() * 0.3;
                this.rays[i] = new Vec3d(Math.cos(a), (rr.nextDouble() - 0.3) * 0.6, Math.sin(a)).normalize().scale(0.6 + rr.nextDouble() * 0.6);
            }
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.r * 1.6 + 0.6;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.life);
            double fade = 1.0 - k;
            for (Vec3d ray : this.rays) {
                Vec3d p0 = this.c.add(ray.scale(this.r * (0.15 + 0.5 * k)));
                Vec3d p1 = this.c.add(ray.scale(this.r * (0.4 + 0.9 * k)));
                FxMesh.beamLine(b, new Vec3d[]{p0, p1}, 0.07 + this.r * 0.02, fade, cam, this.main(), this.core());
            }
            FxMesh.disc(b, this.c, this.r * 0.6 * (1.0 - k * 0.5), cam, this.core(), this.main(), fade);
        }
    }

    static final class Wall
    extends Mesh {
        Vec3d c;
        Vec3d f;
        double width;

        Wall(Vec3d c, Vec3d f, double width, int life) {
            this.c = c;
            this.f = FxMesh.hdir(f.x, f.z);
            this.width = width;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.width / 2.0 + 3.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double rise = Math.min(1.0, t / 4.0);
            double fade = this.fade(t, 0.0, 8.0);
            Vec3d s = new Vec3d(-this.f.z, 0.0, this.f.x);
            int n = Math.max(5, (int)(this.width * 1.6));
            Vec3d dir = this.f.scale(0.75).add(UP.scale(0.66)).normalize();
            Vec3d x = s;
            Vec3d y = x.crossProduct(dir).normalize();
            for (int i = 0; i < n; ++i) {
                double u = (double)i / (double)(n - 1) - 0.5;
                double len = 2.4 + 0.4 * Math.sin((double)i * 1.7);
                Vec3d base = this.c.add(s.scale(u * this.width)).add(this.f.scale(Math.abs(u) * -0.6));
                Vec3d mid = base.add(dir.scale(len * 0.5 * rise - len * 0.5 * (1.0 - rise)));
                FxMesh.glowBox(b, mid, x, y, dir, 0.05, 0.05, len * 0.5, this.core(), this.main(), fade);
                FxMesh.glowBox(b, mid.add(dir.scale(len * 0.5)), x, y, dir, 0.14, 0.04, 0.22, this.core(), this.main(), fade);
            }
        }
    }

    static final class Crescent
    extends Mesh {
        Vec3d c;
        Vec3d f;
        double w;
        double speed;

        Crescent(Vec3d c, Vec3d f, double w, double speed, int life) {
            this.c = c;
            this.f = FxMesh.hdir(f.x, f.z);
            this.w = w;
            this.speed = speed;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c.add(this.f.scale(this.speed * (double)this.life / 2.0));
        }

        @Override
        double radius() {
            return Math.abs(this.speed) * (double)this.life / 2.0 + this.w * 0.85 + 1.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 1.0, Math.max(2.0, (double)this.life * 0.3));
            Vec3d s = new Vec3d(-this.f.z, 0.0, this.f.x);
            Vec3d o = this.c.add(this.f.scale(this.speed * t));
            int n = FxMesh.seg(24, 10) & 0xFFFFFFFE;
            Vec3d[] p = new Vec3d[n + 1];
            Vec3d[] d = new Vec3d[n + 1];
            double[] ws = new double[n + 1];
            double[] as = new double[n + 1];
            for (int i = 0; i <= n; ++i) {
                double u = (double)i / (double)n * 2.0 - 1.0;
                p[i] = o.add(s.scale(u * this.w / 2.0)).add(this.f.scale(-u * u * this.w * 0.35)).addVector(0.0, (1.0 - u * u) * 0.35, 0.0);
                d[i] = this.f;
                ws[i] = 0.55 * (1.0 - u * u) + 0.05;
                as[i] = fade * (1.0 - Math.abs(u) * 0.6);
            }
            FxMesh.ribbon(b, p, d, ws, as, this.main(), this.core());
            Vec3d[] q = new Vec3d[n + 1];
            int i = 0;
            while (i <= n) {
                q[i] = p[i];
                d[i] = UP;
                int n2 = i;
                ws[n2] = ws[n2] * 1.4;
                int n3 = i++;
                as[n3] = as[n3] * 0.5;
            }
            FxMesh.band(b, q, d, ws, as, this.main());
        }
    }

    static final class Orb
    extends Mesh {
        Vec3d a0;
        Vec3d a1;
        double r;
        double ease = 1.0;
        double trail = 1.0;

        Orb(Vec3d a0, Vec3d a1, double r, int life) {
            this.a0 = a0;
            this.a1 = a1;
            this.r = r;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.a0.add(this.a1).scale(0.5);
        }

        @Override
        double radius() {
            return this.a0.distanceTo(this.a1) / 2.0 + this.r * 3.2 + (4.0 + this.r * 2.0) * this.trail + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.pow(Math.min(1.0, t / (double)this.life), this.ease);
            Vec3d p = this.a0.add(this.a1.subtract(this.a0).scale(k));
            boolean moving = this.a1.squareDistanceTo(this.a0) > 0.01;
            double fade = moving ? 1.0 : 1.0 - k;
            double rr = moving ? this.r : this.r * (0.6 + 0.8 * k);
            FxMesh.disc(b, p, rr * 2.2, cam, this.main(), this.dark(), fade * 0.5);
            FxMesh.disc(b, p, rr, cam, this.core(), this.main(), fade);
            if (moving) {
                Vec3d back = this.a0.subtract(this.a1).normalize();
                FxMesh.beamLine(b, new Vec3d[]{p, p.add(back.scale((4.0 + this.r * 2.0) * this.trail))}, rr * 0.8, fade * 0.7, cam, this.main(), this.core());
            }
        }
    }

    static final class HitStreak
    extends Mesh {
        final Vec3d c;
        final Vec3d dir;
        final double heavy;
        final Vec3d[] rays;

        HitStreak(Vec3d c, Vec3d dir, double heavy, long seed) {
            this.c = c;
            this.dir = dir;
            this.heavy = heavy;
            this.life = 4 + (int)Math.round(heavy * 3.0);
            Random r = new Random(seed * 7L + 3L);
            int n = 5 + (int)Math.round(heavy * 6.0);
            this.rays = new Vec3d[n];
            for (int i = 0; i < n; ++i) {
                Vec3d j = new Vec3d(r.nextDouble() - 0.5, r.nextDouble() - 0.35, r.nextDouble() - 0.5).scale(1.1);
                this.rays[i] = dir.add(j).normalize().scale(0.6 + r.nextDouble() * (0.8 + heavy));
            }
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return (1.4 + this.heavy) * 2.15 + 1.2;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.life);
            double fade = 1.0 - k;
            double fl = Math.max(0.0, 1.0 - t / 2.5);
            if (fl > 0.0) {
                FxMesh.disc(b, this.c, 0.45 + 0.55 * this.heavy, cam, WHITE, this.core(), fl * (0.55 + 0.45 * this.heavy));
            }
            for (Vec3d ray : this.rays) {
                Vec3d p0 = this.c.add(ray.scale(0.25 + 0.9 * k));
                Vec3d p1 = this.c.add(ray.scale(0.55 + 1.6 * k));
                FxMesh.beamLine(b, new Vec3d[]{p0, p1}, 0.035 + 0.04 * this.heavy, fade, cam, this.main(), this.core());
            }
        }
    }

    static final class GroundShadow
    extends Mesh {
        final Vec3d c;
        final double r;

        GroundShadow(Vec3d c, double r, int life) {
            this.c = c;
            this.r = r;
            this.life = life;
        }

        @Override
        boolean solid() {
            return true;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.r + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.life);
            double rr = this.r * (0.35 + 0.65 * k);
            double a = 0.62 * k * k;
            float[] black = SHADOW_BLACK;
            int n = FxMesh.seg(28, 12);
            double[] cs = FxMesh.cosTable(n);
            double[] sn = FxMesh.sinTable(n);
            for (int i = 0; i < n; ++i) {
                FxMesh.quad(b, this.c.x, this.c.y, this.c.z, this.c.x, this.c.y, this.c.z, this.c.x + cs[i] * rr, this.c.y, this.c.z + sn[i] * rr, this.c.x + cs[i + 1] * rr, this.c.y, this.c.z + sn[i + 1] * rr, black, a, a, 0.0, 0.0);
            }
        }
    }

    static final class MeteorRock
    extends Mesh {
        final Vec3d a0;
        final Vec3d a1;
        final double r;
        final Vec3d[] v = new Vec3d[12];
        final boolean[] hot = new boolean[12];
        static final int[][] F = new int[][]{{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8}, {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};

        MeteorRock(Vec3d a0, Vec3d a1, double r, int life, long seed) {
            this.a0 = a0;
            this.a1 = a1;
            this.r = r;
            this.life = life;
            double g = (1.0 + Math.sqrt(5.0)) / 2.0;
            double[][] ico = new double[][]{{-1.0, g, 0.0}, {1.0, g, 0.0}, {-1.0, -g, 0.0}, {1.0, -g, 0.0}, {0.0, -1.0, g}, {0.0, 1.0, g}, {0.0, -1.0, -g}, {0.0, 1.0, -g}, {g, 0.0, -1.0}, {g, 0.0, 1.0}, {-g, 0.0, -1.0}, {-g, 0.0, 1.0}};
            Random rnd = new Random(seed);
            for (int i = 0; i < 12; ++i) {
                double k = (0.72 + rnd.nextDouble() * 0.5) / Math.sqrt(1.0 + g * g);
                this.v[i] = new Vec3d(ico[i][0] * k, ico[i][1] * k * 0.85, ico[i][2] * k);
                this.hot[i] = rnd.nextInt(3) == 0;
            }
        }

        @Override
        boolean solid() {
            return true;
        }

        @Override
        Vec3d centre() {
            return this.a0.add(this.a1).scale(0.5);
        }

        @Override
        double radius() {
            return this.a0.distanceTo(this.a1) / 2.0 + this.r * 1.5 + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            if (t >= (double)this.life) {
                return;
            }
            double k = Math.pow(Math.min(1.0, t / (double)this.life), 1.8);
            Vec3d c = this.a0.add(this.a1.subtract(this.a0).scale(k));
            double ang = t * 0.32;
            double cs = Math.cos(ang);
            double sn = Math.sin(ang);
            double cb = Math.cos(ang * 0.6);
            double sb = Math.sin(ang * 0.6);
            Vec3d[] w = new Vec3d[12];
            for (int i = 0; i < 12; ++i) {
                Vec3d p2 = this.v[i];
                double x = p2.x * cs - p2.z * sn;
                double z = p2.x * sn + p2.z * cs;
                double y = p2.y * cb - z * sb;
                double z2 = p2.y * sb + z * cb;
                w[i] = c.add(new Vec3d(x, y, z2).scale(this.r));
            }
            Integer[] order = new Integer[F.length];
            double[] dist = new double[F.length];
            for (int i = 0; i < F.length; ++i) {
                order[i] = i;
                dist[i] = w[F[i][0]].add(w[F[i][1]]).add(w[F[i][2]]).scale(0.3333333333333333).squareDistanceTo(cam);
            }
            Arrays.sort(order, (p, q) -> Double.compare(dist[q], dist[p]));
            float[] glow = this.main();
            float[] heat = this.core();
            double flick = 0.75 + 0.25 * Math.sin(t * 1.9);
            Integer[] integerArray = order;
            int n = integerArray.length;
            for (int i = 0; i < n; ++i) {
                int fi = integerArray[i];
                int[] f = F[fi];
                Vec3d nrm = w[f[1]].subtract(w[f[0]]).crossProduct(w[f[2]].subtract(w[f[0]]));
                double lit = nrm.lengthSquared() < 1.0E-9 ? 0.5 : 0.35 + 0.4 * Math.abs(nrm.normalize().y);
                for (int j = 0; j < 4; ++j) {
                    float cb2;
                    float cg;
                    float cr;
                    int vi = f[Math.min(j, 2)];
                    Vec3d p3 = w[vi];
                    if (this.hot[vi]) {
                        cr = (float)((double)glow[0] * flick + (double)heat[0] * 0.3);
                        cg = (float)((double)glow[1] * flick + (double)heat[1] * 0.3);
                        cb2 = (float)((double)glow[2] * flick + (double)heat[2] * 0.3);
                    } else {
                        cr = (float)(0.22 * lit + (double)glow[0] * 0.12);
                        cg = (float)(0.16 * lit + (double)glow[1] * 0.08);
                        cb2 = (float)(0.13 * lit + (double)glow[2] * 0.06);
                    }
                    b.pos(p3.x, p3.y, p3.z).color(Math.min(1.0f, cr), Math.min(1.0f, cg), Math.min(1.0f, cb2), 1.0f).endVertex();
                }
            }
        }
    }

    static final class Dome
    extends Mesh {
        Vec3d c;
        double r;
        boolean full;

        /** Ticks to swell from nothing to full size (Domain Expansion), 0 = appear at once. */
        int grow;
        int shape;

        Dome(Vec3d c, double r, boolean full, int life) {
            this(c, r, full, life, 0);
        }

        Dome(Vec3d c, double r, boolean full, int life, int grow) {
            this.c = c;
            this.r = r;
            this.full = full;
            this.life = life;
            this.grow = grow;
        }

        /** Ease-out-back: swells fast, overshoots ~5%, settles. */
        double swell(double t) {
            if (this.grow <= 0 || t >= (double)this.grow) {
                return 1.0;
            }
            double k = Math.max(0.0, t / (double)this.grow) - 1.0;
            return Math.max(0.02, 1.0 + 2.2 * k * k * k + 1.2 * k * k);
        }

        @Override
        Vec3d centre() {
            return this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY + (this.full ? 1.0 : 0.0), this.follow.posZ) : this.c;
        }

        @Override
        double radius() {
            return this.r * (this.shape == 2 ? 2.2 : 1.15) + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            int j;
            double fade = this.grow > 0 ? this.fade(t, 0.0, 6.0) : this.fade(t, 3.0, 6.0);
            Vec3d o = this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY + (this.full ? 1.0 : 0.0), this.follow.posZ) : this.c;
            double sw = this.swell(t);
            double rising = this.grow > 0 && t < (double)this.grow ? 1.0 - t / (double)this.grow : 0.0;
            double pulse = (1.0 + 0.04 * Math.sin(t * 0.8)) * sw;
            int lat = 7;
            int n = FxMesh.seg(32, 14);
            double[] cs = FxMesh.cosTable(n);
            double[] sn = FxMesh.sinTable(n);
            float[] m = this.main();
            double a = Math.min(1.0, fade * (0.6 + 0.4 * rising));
            if (this.shape >= 2) {
                this.shaped(b, t, o, pulse, rising, a, m, n, cs, sn);
                FxMesh.disc(b, o, this.r * 1.1 * sw, cam, m, m, fade * (0.18 + 0.25 * rising));
                return;
            }
            int n2 = j = this.full && this.shape == 0 ? -lat + 1 : 0;
            while (j < lat) {
                double phi = 1.5707963267948966 * (double)j / (double)lat;
                double rr = this.r * pulse * Math.cos(phi);
                double y = o.y + this.r * pulse * Math.sin(phi);
                double w = 0.06 + 0.22 * rising;
                double rot = t * 0.02 * (double)(j % 2 == 0 ? 1 : -1);
                double rc = Math.cos(rot) * rr;
                double rs = Math.sin(rot) * rr;
                for (int i = 0; i < n; ++i) {
                    double x0 = o.x + cs[i] * rc - sn[i] * rs;
                    double z0 = o.z + sn[i] * rc + cs[i] * rs;
                    double x1 = o.x + cs[i + 1] * rc - sn[i + 1] * rs;
                    double z1 = o.z + sn[i + 1] * rc + cs[i + 1] * rs;
                    FxMesh.quad(b, x0, y, z0, x1, y, z1, x1, y + w, z1, x0, y + w, z0, m, a, a, a, a);
                }
                ++j;
            }
            FxMesh.disc(b, o, this.r * 1.1 * sw, cam, m, m, fade * (0.18 + 0.25 * rising));
        }

        /** Pillar, box and ring shells: stacked bands that turn, like the sphere's. */
        void shaped(BufferBuilder b, double t, Vec3d o, double pulse, double rising, double a, float[] m, int n, double[] cs, double[] sn) {
            double r = this.r * pulse;
            double w = 0.06 + 0.22 * rising;
            int bands = 7;
            for (int j = 0; j < bands; ++j) {
                double u = (double)j / (double)(bands - 1);
                double y;
                double rot = t * 0.02 * (double)(j % 2 == 0 ? 1 : -1);
                if (this.shape == 2) {
                    y = o.y - 1.0 + u * (2.0 * r + 1.0);
                    this.circle(b, o, y, r * 0.6, rot, w, a, m, n, cs, sn);
                } else if (this.shape == 3) {
                    y = o.y + (u * 2.0 - 1.0) * r * 0.75;
                    double[] xs = {-r, r, r, -r, -r};
                    double[] zs = {-r, -r, r, r, -r};
                    for (int k = 0; k < 4; ++k) {
                        FxMesh.quad(b, o.x + xs[k], y, o.z + zs[k], o.x + xs[k + 1], y, o.z + zs[k + 1], o.x + xs[k + 1], y + w, o.z + zs[k + 1], o.x + xs[k], y + w, o.z + zs[k], m, a, a, a, a);
                    }
                } else {
                    y = o.y + (u * 2.0 - 1.0) * r * 0.6;
                    this.circle(b, o, y, r, rot, w, a, m, n, cs, sn);
                    this.circle(b, o, y, r * 0.4, -rot, w, a * 0.8, m, n, cs, sn);
                }
            }
        }

        private void circle(BufferBuilder b, Vec3d o, double y, double rr, double rot, double w, double a, float[] m, int n, double[] cs, double[] sn) {
            double rc = Math.cos(rot) * rr;
            double rs = Math.sin(rot) * rr;
            for (int i = 0; i < n; ++i) {
                double x0 = o.x + cs[i] * rc - sn[i] * rs;
                double z0 = o.z + sn[i] * rc + cs[i] * rs;
                double x1 = o.x + cs[i + 1] * rc - sn[i + 1] * rs;
                double z1 = o.z + sn[i + 1] * rc + cs[i + 1] * rs;
                FxMesh.quad(b, x0, y, z0, x1, y, z1, x1, y + w, z1, x0, y + w, z0, m, a, a, a, a);
            }
        }
    }

    static final class Vortex
    extends Mesh {
        Vec3d c;
        double r;
        double h;

        Vortex(Vec3d c, double r, double h, int life) {
            this.c = c;
            this.r = r;
            this.h = h;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY + this.h / 2.0, this.follow.posZ) : this.c.addVector(0.0, this.h / 2.0, 0.0);
        }

        @Override
        double radius() {
            return Math.sqrt(this.r * this.r + this.h * this.h / 4.0) + 0.6;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 3.0, 6.0);
            Vec3d o = this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY, this.follow.posZ) : this.c;
            int n = FxMesh.seg(28, 12);
            for (int s = 0; s < 3; ++s) {
                Vec3d[] p = new Vec3d[n + 1];
                Vec3d[] d = new Vec3d[n + 1];
                double[] ws = new double[n + 1];
                double[] as = new double[n + 1];
                for (int i = 0; i <= n; ++i) {
                    double u = (double)i / (double)n;
                    double ang = (double)s * Math.PI * 2.0 / 3.0 + u * 5.0 + t * 0.45;
                    double rr = this.r * (0.55 + 0.45 * u);
                    p[i] = o.addVector(Math.cos(ang) * rr, u * this.h, Math.sin(ang) * rr);
                    d[i] = UP;
                    ws[i] = 0.18 + 0.12 * u;
                    as[i] = fade * (0.9 - 0.7 * u);
                }
                FxMesh.ribbon(b, p, d, ws, as, this.main(), this.core());
            }
        }
    }

    static final class Rune
    extends Mesh {
        Vec3d c;
        double r;
        int pattern;

        Rune(Vec3d c, double r, int life) {
            this.c = c;
            this.r = r;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY, this.follow.posZ) : this.c;
        }

        @Override
        double radius() {
            return this.r * 1.05 + 0.5;
        }

        private void circle(BufferBuilder b, Vec3d o, double rr, double w, double a, float[] col) {
            int n = FxMesh.seg(48, 16);
            double[] cs = FxMesh.cosTable(n);
            double[] sn = FxMesh.sinTable(n);
            double ri = rr - w;
            double ro = rr + w;
            double y = o.y;
            for (int i = 0; i < n; ++i) {
                double c0 = cs[i];
                double s0 = sn[i];
                double c1 = cs[i + 1];
                double s1 = sn[i + 1];
                FxMesh.quad(b, o.x + c0 * ri, y, o.z + s0 * ri, o.x + c1 * ri, y, o.z + s1 * ri, o.x + c1 * ro, y, o.z + s1 * ro, o.x + c0 * ro, y, o.z + s0 * ro, col, a, a, a, a);
            }
        }

        private void seg(BufferBuilder b, Vec3d p0, Vec3d p1, double w, double a, float[] col) {
            Vec3d along = p1.subtract(p0);
            Vec3d d = new Vec3d(-along.z, 0.0, along.x).normalize().scale(w);
            FxMesh.quad(b, p0.subtract(d), p1.subtract(d), p1.add(d), p0.add(d), col, a, a, a, a);
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 4.0, 6.0);
            Vec3d o = (this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY, this.follow.posZ) : this.c).addVector(0.0, 0.06, 0.0);
            float[] m = this.main();
            float[] co = this.core();
            double rr = this.r * (0.85 + 0.15 * Math.min(1.0, t / 4.0));
            this.circle(b, o, rr, 0.05 + this.r * 0.008, fade * 0.9, co);
            this.circle(b, o, rr * 0.86, 0.035, fade * 0.7, m);
            this.circle(b, o, rr * 0.3, 0.035, fade * 0.7, m);
            double rot = t * 0.06;
            for (int i = 0; i < 24; ++i) {
                double a = rot + Math.PI * 2 * (double)i / 24.0;
                Vec3d d = new Vec3d(Math.cos(a), 0.0, Math.sin(a));
                this.seg(b, o.add(d.scale(rr * 0.87)), o.add(d.scale(rr * (i % 3 == 0 ? 0.99 : 0.94))), 0.03, fade * 0.8, co);
            }
            if (this.pattern == 1) {
                for (int ring = 0; ring < 3; ++ring) {
                    double hr = rr * (0.3 + 0.27 * ring);
                    double off = (ring % 2 == 0 ? -rot : rot) * 1.2;
                    for (int i = 0; i < 6; ++i) {
                        double a0 = off + Math.PI / 3.0 * i;
                        double a1 = a0 + Math.PI / 3.0;
                        this.seg(b, o.addVector(Math.cos(a0) * hr, 0.0, Math.sin(a0) * hr), o.addVector(Math.cos(a1) * hr, 0.0, Math.sin(a1) * hr), 0.035, fade * 0.75, m);
                    }
                }
                FxMesh.disc(b, o.addVector(0.0, 0.05, 0.0), rr * 0.5, cam, m, m, fade * 0.25);
                return;
            }
            if (this.pattern == 2) {
                for (int i = 0; i < 16; ++i) {
                    double a0 = rot * 0.7 + Math.PI * 2 * (double)i / 16.0;
                    double tip = rr * (i % 2 == 0 ? 0.84 : 0.62);
                    Vec3d base = o.addVector(Math.cos(a0) * rr * 0.32, 0.0, Math.sin(a0) * rr * 0.32);
                    Vec3d end = o.addVector(Math.cos(a0) * tip, 0.0, Math.sin(a0) * tip);
                    this.seg(b, base, end, 0.07 * (i % 2 == 0 ? 1.0 : 0.7), fade * 0.8, i % 2 == 0 ? co : m);
                }
                FxMesh.disc(b, o.addVector(0.0, 0.05, 0.0), rr * 0.5, cam, m, m, fade * 0.25);
                return;
            }
            for (int tri = 0; tri < 2; ++tri) {
                for (int i = 0; i < 3; ++i) {
                    double a0 = -rot * 1.5 + (double)tri * Math.PI / 3.0 + Math.PI * 2 * (double)i / 3.0;
                    double a1 = a0 + 2.0943951023931953;
                    this.seg(b, o.addVector(Math.cos(a0) * rr * 0.84, 0.0, Math.sin(a0) * rr * 0.84), o.addVector(Math.cos(a1) * rr * 0.84, 0.0, Math.sin(a1) * rr * 0.84), 0.035, fade * 0.75, m);
                }
            }
            FxMesh.disc(b, o.addVector(0.0, 0.05, 0.0), rr * 0.5, cam, m, m, fade * 0.25);
        }
    }

    static final class Crack
    extends Mesh {
        Vec3d[] pts;
        Vec3d[][] branches;
        Vec3d mid;
        double ext;

        Crack(Vec3d start, Vec3d dir, double len, long seed, int life) {
            Random r = new Random(seed);
            Vec3d f = FxMesh.hdir(dir.x, dir.z);
            Vec3d s = new Vec3d(-f.z, 0.0, f.x);
            int n = Math.max(4, (int)(len / 0.8));
            this.pts = new Vec3d[n + 1];
            for (int i = 0; i <= n; ++i) {
                double off = i == 0 ? 0.0 : (r.nextDouble() - 0.5) * 0.9;
                this.pts[i] = start.add(f.scale(len * (double)i / (double)n)).add(s.scale(off)).addVector(0.0, 0.05, 0.0);
            }
            this.branches = new Vec3d[Math.max(1, n / 4)][];
            for (int k = 0; k < this.branches.length; ++k) {
                Vec3d o = this.pts[1 + r.nextInt(n - 1)];
                Vec3d bd = f.scale(0.6).add(s.scale(r.nextBoolean() ? 1.0 : -1.0)).normalize();
                this.branches[k] = new Vec3d[]{o, o.add(bd.scale(1.0 + r.nextDouble())), o.add(bd.scale(2.0 + r.nextDouble() * 1.5)).add(s.scale(r.nextDouble() - 0.5))};
            }
            this.life = life;
            this.mid = this.pts[0].add(this.pts[n]).scale(0.5);
            for (Vec3d q : this.pts) {
                this.ext = Math.max(this.ext, q.distanceTo(this.mid));
            }
            for (Vec3d[] br : this.branches) {
                for (Vec3d q : br) {
                    this.ext = Math.max(this.ext, q.distanceTo(this.mid));
                }
            }
        }

        @Override
        Vec3d centre() {
            return this.mid;
        }

        @Override
        double radius() {
            return this.ext + 1.0;
        }

        private void line(BufferBuilder b, Vec3d[] p, int upTo, double fade, double w) {
            int m = Math.max(2, Math.min(p.length, upTo));
            Vec3d[] q = new Vec3d[m];
            Vec3d[] d = new Vec3d[m];
            double[] ws = new double[m];
            double[] as = new double[m];
            for (int i = 0; i < m; ++i) {
                q[i] = p[i];
                Vec3d along = p[Math.min(p.length - 1, i + 1)].subtract(p[Math.max(0, i - 1)]);
                d[i] = new Vec3d(-along.z, 0.0, along.x).normalize();
                ws[i] = w * (1.0 - 0.6 * (double)i / (double)m);
                as[i] = fade;
            }
            FxMesh.ribbon(b, q, d, ws, as, this.main(), this.core());
            Vec3d[] up = new Vec3d[m];
            double[] wu = new double[m];
            double[] au = new double[m];
            for (int i = 0; i < m; ++i) {
                up[i] = UP;
                wu[i] = w * 0.6;
                au[i] = fade * 0.55;
            }
            FxMesh.band(b, q, up, wu, au, this.main());
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double grow = Math.min(1.0, t / ((double)this.life * 0.25));
            double fade = this.fade(t, 0.0, (double)this.life * 0.45);
            this.line(b, this.pts, (int)Math.ceil((double)this.pts.length * grow), fade, 0.5);
            if (grow >= 1.0) {
                for (Vec3d[] br : this.branches) {
                    this.line(b, br, br.length, fade * 0.8, 0.3);
                }
            }
        }
    }

    static final class Spear
    extends Mesh {
        Vec3d a0;
        Vec3d dir;
        double speed;
        double len;
        double maxDist;

        Spear(Vec3d a0, Vec3d dir, double speed, double len, double maxDist, int life) {
            this.a0 = a0;
            this.dir = dir.normalize();
            this.speed = speed;
            this.len = len;
            this.maxDist = maxDist;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.a0.add(this.dir.scale(this.maxDist / 2.0));
        }

        @Override
        double radius() {
            return this.maxDist / 2.0 + this.len + 11.0;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double dist = Math.min(this.maxDist, this.speed * t);
            double fade = this.fade(t, 0.0, 4.0);
            Vec3d head = this.a0.add(this.dir.scale(dist));
            Vec3d x = this.dir.crossProduct(UP);
            if (x.lengthSquared() < 1.0E-4) {
                x = new Vec3d(1.0, 0.0, 0.0);
            }
            x = x.normalize();
            Vec3d y = x.crossProduct(this.dir).normalize();
            double th = this.len * 0.035;
            float[] co = this.core();
            float[] m = this.main();
            FxMesh.glowBox(b, head.subtract(this.dir.scale(this.len * 0.5)), x, y, this.dir, th, th, this.len * 0.42, co, m, fade);
            FxMesh.glowBox(b, head.subtract(this.dir.scale(this.len * 0.05)), x, y, this.dir, th * 3.0, th * 1.2, this.len * 0.08, co, m, fade);
            FxMesh.glowBox(b, head.subtract(this.dir.scale(this.len * 0.16)), x, y, this.dir, th * 4.5, th * 1.2, th * 1.2, co, m, fade);
            Vec3d tail = head.subtract(this.dir.scale(this.len + Math.min(dist, 10.0)));
            FxMesh.beamLine(b, new Vec3d[]{tail, head.subtract(this.dir.scale(this.len * 0.8))}, th * 6.0, fade * 0.7, cam, m, co);
        }
    }

    static final class Sword
    extends Mesh {
        Vec3d tip;
        Vec3d face;
        double len;
        int fall;

        Sword(Vec3d tip, Vec3d facing, double len, int fall, int life) {
            this.tip = tip;
            this.face = facing;
            this.len = len;
            this.fall = fall;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.tip.addVector(0.0, (26.0 + this.len * 1.2) / 2.0, 0.0);
        }

        @Override
        double radius() {
            return (26.0 + this.len * 1.2) / 2.0 + this.len * 0.5 + 1.0;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.fall);
            double drop = 18.0 * (1.0 - k * k);
            double fade = this.fade(t, 2.0, (double)this.life * 0.35);
            Vec3d x = new Vec3d(-this.face.z, 0.0, this.face.x);
            Vec3d y = UP;
            Vec3d z = this.face;
            Vec3d t0 = this.tip.addVector(0.0, drop, 0.0);
            double W = this.len * 0.11;
            double T = W * 0.22;
            float[] co = this.core();
            float[] m = this.main();
            FxMesh.glowBox(b, t0.add(y.scale(this.len * 0.5)), x, y, z, W / 2.0, this.len * 0.42, T, co, m, fade);
            FxMesh.glowBox(b, t0.add(y.scale(this.len * 0.06)), x, y, z, W * 0.28, this.len * 0.07, T, co, m, fade);
            FxMesh.glowBox(b, t0.add(y.scale(this.len * 0.93)), x, y, z, this.len * 0.2, this.len * 0.025, T * 2.2, co, m, fade);
            FxMesh.glowBox(b, t0.add(y.scale(this.len * 1.05)), x, y, z, W * 0.18, this.len * 0.1, W * 0.18, m, m, fade);
            FxMesh.glowBox(b, t0.add(y.scale(this.len * 1.17)), x, y, z, W * 0.3, W * 0.3, W * 0.3, co, m, fade);
            if (k < 1.0) {
                Vec3d[] p = new Vec3d[]{t0.add(y.scale(this.len)), t0.add(y.scale(this.len + 8.0 * (1.0 - k)))};
                FxMesh.beamLine(b, p, W * 1.2, fade * 0.6, cam, m, co);
            } else {
                FxMesh.disc(b, this.tip.addVector(0.0, 0.2, 0.0), this.len * 0.45, cam, co, m, fade * 0.7);
            }
        }
    }

    static final class Pillar
    extends Mesh {
        Vec3d c;
        double h;
        double r;

        Pillar(Vec3d c, double h, double r, int life) {
            this.c = c;
            this.h = h;
            this.r = r;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY + this.h / 2.0, this.follow.posZ) : this.c.addVector(0.0, this.h / 2.0, 0.0);
        }

        @Override
        double radius() {
            return this.h / 2.0 + this.r * 2.5 + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 0.0, (double)this.life * 0.5);
            double hh = this.h * Math.min(1.0, t / 3.0);
            int n = FxMesh.seg(20, 10);
            double[] cs = FxMesh.cosTable(n);
            double[] sn = FxMesh.sinTable(n);
            Vec3d base = this.follow != null ? new Vec3d(this.follow.posX, this.follow.posY, this.follow.posZ) : this.c;
            double y0 = base.y;
            double y1 = base.y + hh;
            for (int layer = 0; layer < 2; ++layer) {
                double rr = layer == 0 ? this.r : this.r * 0.45;
                float[] col = layer == 0 ? this.main() : this.core();
                double a = fade * (layer == 0 ? 0.55 : 0.9);
                for (int i = 0; i < n; ++i) {
                    double x0 = base.x + cs[i] * rr;
                    double z0 = base.z + sn[i] * rr;
                    double x1 = base.x + cs[i + 1] * rr;
                    double z1 = base.z + sn[i + 1] * rr;
                    FxMesh.quad(b, x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0, col, a, a, 0.0, 0.0);
                }
            }
            FxMesh.disc(b, base.addVector(0.0, 0.15, 0.0), this.r * 2.5, cam, this.core(), this.main(), fade * 0.8);
        }
    }

    static final class Beam
    extends Mesh {
        Vec3d a0;
        Vec3d a1;
        double w;

        Beam(Vec3d a0, Vec3d a1, double w, int life) {
            this.a0 = a0;
            this.a1 = a1;
            this.w = w;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return new Vec3d((this.a0.x + this.a1.x) / 2.0, (this.a0.y + this.a1.y) / 2.0, (this.a0.z + this.a1.z) / 2.0);
        }

        @Override
        double radius() {
            return this.a0.distanceTo(this.a1) / 2.0 + this.w * 3.5 + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 1.0, Math.max(2.0, (double)this.life * 0.4));
            Vec3d ax = this.a1.subtract(this.a0);
            double len = ax.lengthVector();
            if (len < 0.1) {
                return;
            }
            Vec3d u = ax.normalize();
            int n = Math.max(2, (int)(len / 0.5));
            Vec3d[] p = new Vec3d[n + 1];
            for (int i = 0; i <= n; ++i) {
                p[i] = this.a0.add(u.scale(len * (double)i / (double)n));
            }
            double pulse = 1.0 + 0.15 * Math.sin(t * 2.7);
            FxMesh.beamLine(b, p, this.w * pulse, fade, cam, this.main(), this.core());
            Vec3d px = u.crossProduct(UP);
            if (px.lengthSquared() < 1.0E-4) {
                px = new Vec3d(1.0, 0.0, 0.0);
            }
            px = px.normalize();
            Vec3d py = u.crossProduct(px).normalize();
            for (int s = 0; s < 2; ++s) {
                Vec3d[] q = new Vec3d[n + 1];
                for (int i = 0; i <= n; ++i) {
                    double ang = (double)i * 0.7 + t * 0.8 + (double)s * Math.PI;
                    q[i] = p[i].add(px.scale(Math.cos(ang) * this.w * 0.9)).add(py.scale(Math.sin(ang) * this.w * 0.9));
                }
                FxMesh.beamLine(b, q, this.w * 0.22, fade * 0.8, cam, this.main(), this.core());
            }
            FxMesh.disc(b, this.a0, this.w * 2.2 * pulse, cam, this.core(), this.main(), fade);
            FxMesh.disc(b, this.a1, this.w * 2.8 * pulse, cam, this.core(), this.main(), fade);
        }
    }

    static final class Ring
    extends Mesh {
        Vec3d c;
        double rMax;
        boolean wall;

        Ring(Vec3d c, double rMax, int life, boolean wall) {
            this.c = c;
            this.rMax = rMax;
            this.life = life;
            this.wall = wall;
        }

        @Override
        Vec3d centre() {
            return this.follow != null ? new Vec3d(this.follow.posX, this.c.y, this.follow.posZ) : this.c;
        }

        @Override
        double radius() {
            return this.rMax * 1.03 + 1.6;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.life);
            double r = this.rMax * (1.0 - (1.0 - k) * (1.0 - k));
            double a = 1.0 - k;
            double bw = 0.35 + this.rMax * 0.08;
            int n = FxMesh.seg(56, 20);
            double bx = this.follow != null ? this.follow.posX : this.c.x;
            double bz = this.follow != null ? this.follow.posZ : this.c.z;
            double h = this.wall ? 0.9 * (1.0 - k) + 0.2 : 0.0;
            FxMesh.flatRing(b, bx, this.c.y, bz, n, Math.max(0.0, r - bw), r, r + bw * 0.35, this.main(), this.core(), a * 0.8, a, h, a * 0.6);
        }
    }

    static final class Slash
    extends Mesh {
        Vec3d c;
        Vec3d f;
        Vec3d s;
        double r;
        double span;
        double w;

        Slash(Vec3d c, Vec3d facing, double r, double span, double tilt, double w, int life) {
            this.c = c;
            this.f = facing;
            Vec3d right = new Vec3d(-facing.z, 0.0, facing.x);
            this.s = right.scale(Math.cos(tilt)).add(UP.scale(Math.sin(tilt)));
            this.r = r;
            this.span = span;
            this.w = w;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.r + this.w + 1.0;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade;
            double sweep = Math.min(1.0, t / 3.0);
            double d = fade = t < 3.0 ? 1.0 : Math.max(0.0, 1.0 - (t - 3.0) / (double)(this.life - 3));
            if (fade <= 0.0) {
                return;
            }
            int n = FxMesh.seg(36, 14);
            double head = -this.span / 2.0 + this.span * sweep;
            Vec3d[] p = new Vec3d[n + 1];
            Vec3d[] d2 = new Vec3d[n + 1];
            double[] ws = new double[n + 1];
            double[] as = new double[n + 1];
            for (int i = 0; i <= n; ++i) {
                double u = (double)i / (double)n;
                double th = -this.span / 2.0 + (head + this.span / 2.0) * u;
                Vec3d rad = this.f.scale(Math.cos(th)).add(this.s.scale(Math.sin(th)));
                p[i] = this.c.add(rad.scale(this.r));
                d2[i] = rad;
                ws[i] = this.w * Math.sin(Math.PI * Math.min(0.999, 0.08 + u * 0.92)) * (0.55 + 0.45 * u);
                as[i] = fade * (0.15 + 0.85 * u);
            }
            FxMesh.ribbon(b, p, d2, ws, as, this.main(), this.core());
            Vec3d nrm = this.f.crossProduct(this.s).normalize();
            Vec3d[] d22 = new Vec3d[n + 1];
            double[] w2 = new double[n + 1];
            double[] a2 = new double[n + 1];
            for (int i = 0; i <= n; ++i) {
                d22[i] = nrm;
                w2[i] = ws[i] * 0.75;
                a2[i] = as[i] * 0.75;
            }
            FxMesh.ribbon(b, p, d22, w2, a2, this.main(), this.core());
        }
    }

    static abstract class Mesh {
        int age;
        int life = 10;
        Entity follow;
        int el;

        Mesh() {
        }

        float[] core() {
            return FxClient.palette(this.el, 0);
        }

        float[] main() {
            return FxClient.palette(this.el, 1);
        }

        float[] dark() {
            return FxClient.palette(this.el, 2);
        }

        double fade(double t, double in, double out) {
            double a = in <= 0.0 ? 1.0 : Math.min(1.0, t / in);
            double b = Math.min(1.0, Math.max(0.0, ((double)this.life - t) / out));
            return a * b;
        }

        abstract void draw(BufferBuilder var1, double var2, Vec3d var4);

        ResourceLocation tex() {
            return null;
        }

        boolean solid() {
            return false;
        }

        Vec3d centre() {
            return null;
        }

        double radius() {
            return 4.0;
        }

        void skipped() {
        }
    }
}

