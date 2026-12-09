package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Soft additive sprites for the glow and spark particles: one texture, one draw call per pass,
 * a coloured halo with a white-hot core, sparks stretched along their motion, and a look per element.
 * Blending is premultiplied (ONE, ONE_MINUS_SRC_ALPHA): every layer adds its light and also covers the background
 * by a share k, so colours keep their hue on a bright sky (pure additive washes fire out to white) and still glow at night.
 * Sprites born dark (shadow, necro) use k = 1, a plain smudge, so they stay visible.
 * /uadebug classic switches back to the vanilla particle sheet; /uadebug gain x scales the brightness.
 */
@SideOnly(value=Side.CLIENT)
public final class FxSprite {
    static final ResourceLocation TEX = new ResourceLocation("undyingarcana", "textures/fx/sprites.png");
    static final int SOFT = 0, CORE = 1, STAR = 2, STREAK = 3, SMOKE = 4, EMBER = 5, RING = 6, SHARD = 7;
    static final int PLAIN = 0, EMBERY = 1, STARRY = 2, FLICKER = 3, SHARDS = 4, RINGY = 5;
    static volatile boolean classic;
    static volatile float gain = 1.0f;
    private static final List<FxParticle> LIST = new ArrayList<FxParticle>();
    private static World lastWorld;
    private static int frame;
    private static double camX, camY, camZ;
    private static float rX, rZ, rYZ, rXY, rXZ;

    static boolean take(FxParticle p) {
        if (classic) {
            return false;
        }
        LIST.add(p);
        return true;
    }

    static int size() {
        return LIST.size();
    }

    static void clear() {
        for (FxParticle p : LIST) {
            p.setExpired();
        }
        LIST.clear();
    }

    static int glowStyle(int el) {
        switch (Fx.primary(el)) {
            case Fx.FIRE:
            case Fx.BLOOD:
            case Fx.EARTH:
                return EMBERY;
            case Fx.ICE:
            case Fx.HOLY:
            case Fx.ARCANE:
            case Fx.STEEL:
                return STARRY;
            case Fx.LIGHTNING_E:
                return FLICKER;
            default:
                return PLAIN;
        }
    }

    static int sparkStyle(int el) {
        switch (Fx.primary(el)) {
            case Fx.ICE:
                return SHARDS;
            case Fx.LIGHTNING_E:
                return FLICKER;
            default:
                return PLAIN;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world != lastWorld) {
            FxSprite.clear();
            lastWorld = mc.world;
        }
        if (mc.world == null || mc.isGamePaused()) {
            return;
        }
        for (int i = LIST.size() - 1; i >= 0; --i) {
            FxParticle p = LIST.get(i);
            try {
                p.onUpdate();
            }
            catch (RuntimeException ex) {
                p.setExpired();
            }
            if (p.isAlive()) continue;
            int last = LIST.size() - 1;
            LIST.set(i, LIST.get(last));
            LIST.remove(last);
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

    /** Where the camera looks, to drop sprites behind it; and the frame's lite mode (governor below 60%). */
    static double lookX, lookY, lookZ;
    static boolean lite;

    private void render(RenderWorldLastEvent e) {
        if (LIST.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (view == null) {
            return;
        }
        float pt = e.getPartialTicks();
        double ex = view.lastTickPosX + (view.posX - view.lastTickPosX) * (double)pt;
        double ey = view.lastTickPosY + (view.posY - view.lastTickPosY) * (double)pt;
        double ez = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * (double)pt;
        Vec3d off = ActiveRenderInfo.getCameraPosition();
        camX = ex + off.x;
        camY = ey + off.y;
        camZ = ez + off.z;
        rX = ActiveRenderInfo.getRotationX();
        rZ = ActiveRenderInfo.getRotationZ();
        rYZ = ActiveRenderInfo.getRotationYZ();
        rXY = ActiveRenderInfo.getRotationXY();
        rXZ = ActiveRenderInfo.getRotationXZ();
        ++frame;
        Vec3d look = view.getLook(pt);
        double flip = mc.gameSettings.thirdPersonView == 2 ? -1.0 : 1.0;
        lookX = look.x * flip;
        lookY = look.y * flip;
        lookZ = look.z * flip;
        lite = FxPerf.q < 0.6f;
        boolean wasFog = GL11.glIsEnabled((int)2912);
        boolean wasAlpha = GL11.glIsEnabled((int)3008);
        boolean wasCull = GL11.glIsEnabled((int)2884);
        boolean wasBlend = GL11.glIsEnabled((int)3042);
        boolean wasLight = GL11.glIsEnabled((int)2896);
        GlStateManager.setActiveTexture((int)OpenGlHelper.lightmapTexUnit);
        boolean wasLightmap = GL11.glIsEnabled((int)3553);
        GlStateManager.setActiveTexture((int)OpenGlHelper.defaultTexUnit);
        mc.entityRenderer.disableLightmap();
        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(TEX);
        GL11.glTexParameteri((int)3553, (int)10241, (int)9729);
        GL11.glTexParameteri((int)3553, (int)10240, (int)9729);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.disableFog();
        GlStateManager.enableBlend();
        GlStateManager.depthMask((boolean)false);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        GlStateManager.blendFunc((int)1, (int)771);
        b.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (FxParticle p : LIST) {
            try {
                FxSprite.draw(b, p, pt, ex, ey, ez);
            }
            catch (RuntimeException ignored) {
                // a bad sprite is skipped, never the frame
            }
        }
        tes.draw();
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
        if (wasLight) {
            GlStateManager.enableLighting();
        }
        if (wasLightmap) {
            mc.entityRenderer.enableLightmap();
        }
        GlStateManager.resetColor();
    }

    private static void draw(BufferBuilder b, FxParticle p, float pt, double ex, double ey, double ez) {
        float a = p.alphaNow() * gain;
        if (a <= 0.004f) {
            return;
        }
        float r = p.red();
        float g = p.green();
        float bl = p.blue();
        // decided by the birth colour: a fire spark fading to dark red stays additive and just dims
        boolean ink = p.lum0() < 0.33f;
        double x = p.ix(pt);
        double y = p.iy(pt);
        double z = p.iz(pt);
        if (!Double.isFinite(x + y + z)) {
            return;
        }
        float t = p.lifeT(pt);
        float half = 0.1f * p.scaleNow();
        if (t < 0.1f) {
            half *= 1.0f + 0.5f * (1.0f - t / 0.1f);
        }
        if (p.style == FLICKER) {
            a *= 0.45f + 0.55f * (float)(((frame * 31 + System.identityHashCode(p)) & 15) / 15.0);
        }
        double px = x - ex;
        double py = y - ey;
        double pz = z - ez;
        // culling: past 96 blocks, or behind the camera (with a margin for the sprite and third person)
        double d2 = px * px + py * py + pz * pz;
        if (d2 > 9216.0 || d2 > 16.0 && px * lookX + py * lookY + pz * lookZ < -(double)half * 2.0 - 4.0) {
            return;
        }
        float hot = (1.0f - t) * (1.0f - t);
        float wr = r + (1.0f - r) * 0.45f * hot;
        float wg = g + (1.0f - g) * 0.45f * hot;
        float wb = bl + (1.0f - bl) * 0.45f * hot;
        if (p.style == RINGY) {
            // a thin ring of light: give it shrink(> 1) to make it grow
            FxSprite.bill(b, px, py, pz, half, 0.0f, RING, ink ? r : wr, ink ? g : wg, ink ? bl : wb, a, ink ? 1.0f : 0.35f);
            return;
        }
        if (ink) {
            // a dark smudge: no white core, a little larger so it reads against the sky
            FxSprite.bill(b, px, py, pz, half * 1.5f, p.angle, p.sheet() == 0 ? SOFT : SMOKE, r, g, bl, a * 0.8f, 1.0f);
            return;
        }
        if (p.sheet() == 1) {
            if (p.style == EMBERY) {
                FxSprite.bill(b, px, py, pz, half * 1.6f, p.angle, EMBER, r, g, bl, a * 0.7f, 0.7f);
                FxSprite.bill(b, px, py, pz, half * 0.6f, 0.0f, CORE, wr, wg, wb, a * (0.4f + 0.6f * hot), 0.5f);
                return;
            }
            FxSprite.bill(b, px, py, pz, half * 1.7f, 0.0f, SOFT, r, g, bl, a * 0.45f, 0.3f);
            FxSprite.bill(b, px, py, pz, half * 0.65f, 0.0f, CORE, wr, wg, wb, a * 0.9f, 0.7f);
            if (!lite && (p.style == STARRY || p.style == SHARDS)) {
                FxSprite.bill(b, px, py, pz, half * 2.2f, p.angle, STAR, wr, wg, wb, a * 0.6f, 0.3f);
            }
            return;
        }
        if (p.style == SHARDS) {
            FxSprite.bill(b, px, py, pz, half * 1.3f, p.angle, SHARD, wr, wg, wb, a, 0.85f);
            if (!lite) {
                FxSprite.bill(b, px, py, pz, half * 1.4f, 0.0f, SOFT, r, g, bl, a * 0.3f, 0.2f);
            }
            return;
        }
        double vx = p.vx();
        double vy = p.vy();
        double vz = p.vz();
        double sp = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (sp > 0.015) {
            double tx = camX - x;
            double ty = camY - y;
            double tz = camZ - z;
            double ax = vx / sp;
            double ay = vy / sp;
            double az = vz / sp;
            double sx = ay * tz - az * ty;
            double sy = az * tx - ax * tz;
            double sz = ax * ty - ay * tx;
            double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl > 1.0E-4) {
                double len = Math.min((double)half * 1.1 + 2.5, (double)half * 1.1 + sp * 1.6);
                double w = (double)half * 0.6;
                FxSprite.quad(b, px, py, pz, ax * len, ay * len, az * len, sx / sl * w, sy / sl * w, sz / sl * w, STREAK, r, g, bl, a, 0.8f);
                if (!lite) {
                    FxSprite.quad(b, px, py, pz, ax * len * 0.8, ay * len * 0.8, az * len * 0.8, sx / sl * w * 0.45, sy / sl * w * 0.45, sz / sl * w * 0.45, STREAK, wr, wg, wb, a * 0.8f, 0.6f);
                }
                return;
            }
        }
        FxSprite.bill(b, px, py, pz, half * 1.5f, p.angle, STAR, r, g, bl, a, 0.75f);
        FxSprite.bill(b, px, py, pz, half * 0.5f, 0.0f, CORE, wr, wg, wb, a * 0.8f, 0.5f);
    }

    /** A camera-facing quad, turned by angle. */
    private static void bill(BufferBuilder b, double x, double y, double z, float h, float angle, int cell, float r, float g, float bl, float a, float k) {
        double rx = rX;
        double ry = 0.0;
        double rz = rYZ;
        double ux = rXY;
        double uy = rZ;
        double uz = rXZ;
        if (angle != 0.0f) {
            double c = Math.cos(angle);
            double s = Math.sin(angle);
            double nrx = rx * c + ux * s;
            double nry = ry * c + uy * s;
            double nrz = rz * c + uz * s;
            ux = ux * c - rx * s;
            uy = uy * c - ry * s;
            uz = uz * c - rz * s;
            rx = nrx;
            ry = nry;
            rz = nrz;
        }
        FxSprite.quad(b, x, y, z, rx * h, ry * h, rz * h, ux * h, uy * h, uz * h, cell, r, g, bl, a, k);
    }

    /** A quad around (x, y, z): R runs along the texture's u, U along its v. k: how much of the background it covers (0 pure light, 1 opaque). */
    private static void quad(BufferBuilder b, double x, double y, double z, double Rx, double Ry, double Rz, double Ux, double Uy, double Uz, int cell, float r, float g, float bl, float a, float k) {
        float al = Math.min(1.0f, a);
        // the texture is premultiplied (rgb = alpha), so the colour goes in premultiplied too
        r *= al;
        g *= al;
        bl *= al;
        al *= k;
        double u0 = (double)(cell & 3) * 0.25 + 0.002;
        double u1 = u0 + 0.246;
        double v0 = (double)(cell >> 2) * 0.5 + 0.004;
        double v1 = v0 + 0.492;
        b.pos(x - Rx - Ux, y - Ry - Uy, z - Rz - Uz).tex(u0, v1).color(r, g, bl, al).endVertex();
        b.pos(x - Rx + Ux, y - Ry + Uy, z - Rz + Uz).tex(u0, v0).color(r, g, bl, al).endVertex();
        b.pos(x + Rx + Ux, y + Ry + Uy, z + Rz + Uz).tex(u1, v0).color(r, g, bl, al).endVertex();
        b.pos(x + Rx - Ux, y + Ry - Uy, z + Rz - Uz).tex(u1, v1).color(r, g, bl, al).endVertex();
    }
}
