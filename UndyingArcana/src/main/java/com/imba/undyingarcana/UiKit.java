/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.opengl.GL11
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.FxMesh;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

@SideOnly(value=Side.CLIENT)
public final class UiKit {
    public static final int CARD = -15856630;
    public static final int CARD_HI = -14015980;
    public static final int MUTED = 9208688;
    public static final int DIM = 8022608;
    public static final int GOLD = 16765008;
    public static final int GREEN = 0x8CFF8C;
    private static final ResourceLocation STONE = new ResourceLocation("minecraft", "textures/blocks/stonebrick.png");
    public static final int GOLD_EDGE = -9741770;
    public static final int GOLD_DARK = -14015722;
    public static final int GOLD_TEXT = 16769930;
    public static final int SOFT = 11049080;
    public static final int FAINT = 8022608;

    private UiKit() {
    }

    public static float clamp01(float t) {
        return t < 0.0f ? 0.0f : (t > 1.0f ? 1.0f : t);
    }

    public static float easeOutCubic(float t) {
        t = UiKit.clamp01(t);
        float u = 1.0f - t;
        return 1.0f - u * u * u;
    }

    public static float easeOutBack(float t) {
        t = UiKit.clamp01(t);
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        float u = t - 1.0f;
        return 1.0f + c3 * u * u * u + c1 * u * u;
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static int blend(int a, int b, float t) {
        t = UiKit.clamp01(t);
        int aa = a >>> 24;
        int ar = a >> 16 & 0xFF;
        int ag = a >> 8 & 0xFF;
        int ab = a & 0xFF;
        int ba = b >>> 24;
        int br = b >> 16 & 0xFF;
        int bg = b >> 8 & 0xFF;
        int bb = b & 0xFF;
        return Math.round(UiKit.lerp(aa, ba, t)) << 24 | Math.round(UiKit.lerp(ar, br, t)) << 16 | Math.round(UiKit.lerp(ag, bg, t)) << 8 | Math.round(UiKit.lerp(ab, bb, t));
    }

    public static void rect(int x, int y, int x2, int y2, int argb) {
        Gui.drawRect((int)x, (int)y, (int)x2, (int)y2, (int)argb);
    }

    public static void beginOpen(Anim a, int cx, int cy) {
        float t = a.openT(0.28f);
        float s = UiKit.lerp(0.94f, 1.0f, UiKit.easeOutBack(t));
        float rise = (1.0f - UiKit.easeOutCubic(t)) * 10.0f;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)cx, (float)((float)cy + rise), (float)0.0f);
        GlStateManager.scale((float)s, (float)s, (float)1.0f);
        GlStateManager.translate((float)(-cx), (float)(-cy), (float)0.0f);
    }

    public static void endOpen() {
        GlStateManager.popMatrix();
    }

    /** How far a w x h panel centred on the screen must shrink to be seen whole (1 = it fits). */
    public static float fit(GuiScreen s, int w, int h) {
        return Math.min(1.0f, Math.min((float)(s.width - 8) / (float)w, (float)(s.height - 8) / (float)h));
    }

    /** Mouse position in the coordinates a screen shrunk by k draws with. */
    public static int fitX(GuiScreen s, float k, int mx) {
        return Math.round((float)s.width / 2.0f + ((float)mx - (float)s.width / 2.0f) / k);
    }

    public static int fitY(GuiScreen s, float k, int my) {
        return Math.round((float)s.height / 2.0f + ((float)my - (float)s.height / 2.0f) / k);
    }

    /** Draws about the middle of the screen at scale k until endOpen(). */
    public static void beginFit(GuiScreen s, float k) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)s.width / 2.0f, (float)s.height / 2.0f, 0.0f);
        GlStateManager.scale(k, k, 1.0f);
        GlStateManager.translate((float)(-s.width) / 2.0f, (float)(-s.height) / 2.0f, 0.0f);
    }

    public static void panel(int x, int y, int w, int h) {
        int[][] corners;
        UiKit.rect(x - 2, y - 2, x + w + 2, y + h + 2, 0x60000000);
        UiKit.rect(x, y, x + w, y + h, -16448251);
        Minecraft.getMinecraft().getTextureManager().bindTexture(STONE);
        GlStateManager.color((float)0.22f, (float)0.22f, (float)0.22f, (float)1.0f);
        Gui.drawModalRectWithCustomSizedTexture((int)(x + 2), (int)(y + 2), (float)0.0f, (float)0.0f, (int)(w - 4), (int)(h - 4), (float)16.0f, (float)16.0f);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, -9741770);
        UiKit.rect(x + 1, y + 1, x + 2, y + h - 1, -9741770);
        UiKit.rect(x + 1, y + h - 2, x + w - 1, y + h - 1, -14015722);
        UiKit.rect(x + w - 2, y + 1, x + w - 1, y + h - 1, -14015722);
        for (int[] c : corners = new int[][]{{x, y}, {x + w - 5, y}, {x, y + h - 5}, {x + w - 5, y + h - 5}}) {
            UiKit.rect(c[0] + 1, c[1] + 1, c[0] + 4, c[1] + 4, -3563190);
            UiKit.rect(c[0] + 2, c[1] + 2, c[0] + 3, c[1] + 3, -7286);
        }
    }

    public static void magicCircle(int variant, float cx, float cy, float r, float rot, int argb) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(variant == 0 ? FxMesh.CIRCLE_A : FxMesh.CIRCLE_B);
        GL11.glTexParameteri((int)3553, (int)10241, (int)9729);
        GL11.glTexParameteri((int)3553, (int)10240, (int)9729);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        float a = (float)(argb >>> 24) / 255.0f;
        float cr = (float)(argb >> 16 & 0xFF) / 255.0f;
        float cg = (float)(argb >> 8 & 0xFF) / 255.0f;
        float cb = (float)(argb & 0xFF) / 255.0f;
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        double d = (double)r * Math.sqrt(2.0);
        double[][] uv = new double[][]{{0.0, 0.0}, {0.0, 1.0}, {1.0, 1.0}, {1.0, 0.0}};
        double[] ang = new double[]{-2.356194490192345, 2.356194490192345, 0.7853981633974483, -0.7853981633974483};
        for (int i = 0; i < 4; ++i) {
            double q = ang[i] + (double)rot;
            b.pos((double)cx + Math.cos(q) * d, (double)cy + Math.sin(q) * d, 0.0).tex(uv[i][0], uv[i][1]).color(cr, cg, cb, a).endVertex();
        }
        t.draw();
        GlStateManager.blendFunc((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
    }

    public static void header(FontRenderer f, int x, int y, int w, String title) {
        f.drawStringWithShadow("\u00a7l" + title, x + 12, y + 9, 16769930);
        UiKit.rect(x + 10, y + 21, x + w - 10, y + 22, -9741770);
    }

    public static void inset(int x, int y, int w, int h, int fill) {
        UiKit.rect(x, y, x + w, y + h, fill);
        UiKit.rect(x, y, x + w, y + 1, -16777216);
        UiKit.rect(x, y, x + 1, y + h, -16777216);
        UiKit.rect(x, y + h - 1, x + w, y + h, -12832220);
        UiKit.rect(x + w - 1, y, x + w, y + h, -12832220);
    }

    public static void button(FontRenderer f, int x, int y, int w, int h, String label, boolean enabled, float hover, int accent) {
        UiKit.rect(x, y, x + w, y + h, -16777216);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + h - 1, enabled ? UiKit.blend(-11912158, -10597334, hover) : -14804201);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, enabled ? UiKit.blend(-8756170, 0xFF000000 | accent, hover) : -14014944);
        UiKit.rect(x + 1, y + h - 2, x + w - 1, y + h - 1, -14410736);
        int tw = f.getStringWidth(label);
        f.drawStringWithShadow(label, x + (w - tw) / 2 + 1, y + (h - 8) / 2 - Math.round(hover), enabled ? 16771504 : 6971472);
    }

    public static void bar(int x, int y, int w, int h, float fill, int color, int light) {
        UiKit.inset(x, y, w, h, -16054009);
        int fw = Math.round((float)(w - 2) * UiKit.clamp01(fill));
        if (fw > 0) {
            UiKit.rect(x + 1, y + 1, x + 1 + fw, y + h - 1, color);
            UiKit.rect(x + 1, y + 1, x + 1 + fw, y + 2, light);
        }
    }

    public static void item(RenderItem r, ItemStack s, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        r.renderItemAndEffectIntoGUI(s, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.enableBlend();
    }

    public static void line(float x1, float y1, float x2, float y2, int argb) {
        int n = Math.max(1, Math.round(Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1))));
        for (int i = 0; i <= n; ++i) {
            int px = Math.round(UiKit.lerp(x1, x2, (float)i / (float)n));
            int py = Math.round(UiKit.lerp(y1, y2, (float)i / (float)n));
            UiKit.rect(px, py, px + 1, py + 1, argb);
        }
    }

    public static void poly(float[] xs, float[] ys, int argb) {
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SourceFactor)GlStateManager.SourceFactor.ONE, (GlStateManager.DestFactor)GlStateManager.DestFactor.ZERO);
        b.begin(6, DefaultVertexFormats.POSITION_COLOR);
        int a = argb >>> 24;
        int r = argb >> 16 & 0xFF;
        int g = argb >> 8 & 0xFF;
        int bl = argb & 0xFF;
        for (int i = 0; i < xs.length; ++i) {
            b.pos(xs[i], ys[i], 0.0).color(r, g, bl, a).endVertex();
        }
        t.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.resetColor();
    }

    public static void outline(float[] xs, float[] ys, int argb) {
        for (int i = 0; i < xs.length; ++i) {
            int j = (i + 1) % xs.length;
            UiKit.line(xs[i], ys[i], xs[j], ys[j], argb);
        }
    }

    public static String fit(FontRenderer f, String prefix, String s, int px) {
        if (f.getStringWidth(prefix + s) <= px) {
            return prefix + s;
        }
        while (!s.isEmpty() && f.getStringWidth(prefix + s + "..") > px) {
            s = s.substring(0, s.length() - 1);
        }
        return prefix + s.trim() + "..";
    }

    /** One line in full: drawn a little smaller when it is too long, and cut only when even that is not enough. */
    public static void drawFit(FontRenderer f, String s, float x, float y, int px, int color, boolean shadow) {
        int w = f.getStringWidth(s);
        float k = w <= px ? 1.0f : Math.max(0.72f, (float)px / (float)w);
        if (w * k > px + 0.5f) {
            s = UiKit.fit(f, "", s, (int)(px / k));
        }
        UiKit.scaled(f, s, x, y + (1.0f - k) * 4.0f, k, color, shadow);
    }

    /** A paragraph in a box: the largest letters at which all of it shows. Returns the height used. */
    public static int para(FontRenderer f, String s, float x, float y, int px, int h, int step, int color, boolean shadow) {
        float k = 1.0f;
        java.util.List<String> lines = f.listFormattedStringToWidth(s, px);
        while (lines.size() * step * k > h + 1 && k > 0.68f) {
            k -= 0.08f;
            lines = f.listFormattedStringToWidth(s, (int)(px / k));
        }
        int n = Math.max(1, Math.min(lines.size(), (int)((h + 1) / (step * k))));
        for (int i = 0; i < n; ++i) {
            String l = lines.get(i);
            if (i == n - 1 && lines.size() > n) {
                l = UiKit.fit(f, "", l + "..", (int)(px / k));
            }
            UiKit.scaled(f, l, x, y + i * step * k, k, color, shadow);
        }
        return Math.round(n * step * k);
    }

    private static void scaled(FontRenderer f, String s, float x, float y, float k, int color, boolean shadow) {
        if (k >= 0.999f) {
            f.drawString(s, x, y, color, shadow);
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0f);
        GlStateManager.scale(k, k, 1.0f);
        f.drawString(s, 0.0f, 0.0f, color, shadow);
        GlStateManager.popMatrix();
    }

    public static void click() {
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord((SoundEvent)SoundEvents.UI_BUTTON_CLICK, (float)1.4f));
    }

    public static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Asks for a second click before something is paid for. After it, further clicks on the same thing go straight through for a while. */
    public static final class Confirm {
        private static final long MS = 4000L;
        private String key = "";
        private long until;

        public boolean armed(String k) {
            return k.equals(this.key) && System.currentTimeMillis() < this.until;
        }

        /** A click on k: true when it was already asked about. */
        public boolean click(String k) {
            boolean yes = this.armed(k);
            this.key = k;
            this.until = System.currentTimeMillis() + MS;
            return yes;
        }
    }

    public static final class Anim {
        private final Map<String, Spring> springs = new HashMap<String, Spring>();
        private final long opened;
        private long last = this.opened = System.nanoTime();
        public float dt;

        public void frame() {
            long now = System.nanoTime();
            this.dt = Math.min(0.1f, (float)(now - this.last) / 1.0E9f);
            this.last = now;
        }

        public float to(String key, float target, float speed) {
            return this.springs.computeIfAbsent(key, k -> new Spring()).to(target, this.dt, speed);
        }

        public float from(String key, float start, float target, float speed) {
            Spring s = this.springs.get(key);
            if (s == null) {
                s = new Spring();
                s.snap(start);
                this.springs.put(key, s);
            }
            return s.to(target, this.dt, speed);
        }

        public float openT(float seconds) {
            return UiKit.clamp01((float)(System.nanoTime() - this.opened) / 1.0E9f / seconds);
        }

        public float time() {
            return (float)(System.nanoTime() - this.opened) / 1.0E9f;
        }
    }

    public static final class Spring {
        public float v;
        private boolean init;

        public float to(float target, float dt, float speed) {
            if (!this.init) {
                this.init = true;
                this.v = target;
                return this.v;
            }
            this.v += (target - this.v) * (1.0f - (float)Math.exp(-dt * speed));
            if (Math.abs(target - this.v) < 0.001f) {
                this.v = target;
            }
            return this.v;
        }

        public void snap(float value) {
            this.init = true;
            this.v = value;
        }
    }
}

