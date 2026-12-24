package com.imba.undyingarcana;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * VFX wave 4, the big moments: a domain opening, fading and shattering, a form transformation, a boss changing phase
 * and a boss dying, plus the camera language they share (cinema bars, a field-of-view kick, the screen flash and the
 * vignette). The server sends kind {@link Fx#CINE} with the moment in extra; Ultimates (kind 25 with a long
 * duration) get the bars and the kick too.
 */
@SideOnly(value=Side.CLIENT)
public final class FxCine {
    static final int DOMAIN_OPEN = 0, DOMAIN_FADE = 1, DOMAIN_BREAK = 2, TRANSFORM = 3, BOSS_PHASE = 4, BOSS_DEATH = 5, BOSS_ARRIVE = 6;
    static volatile boolean off;
    private static int barsLeft, barsTotal;
    private static float kick;
    private static int kickLeft, kickTotal;
    private static long lastTick;

    static void onFx(SkillNet.MsgFx m) {
        if (m.kind == Fx.SCREEN_FLASH || m.kind == Fx.VIGNETTE) {
            // these were drawn by FxMesh but never set: a flash reaches 12 blocks and fades with distance,
            // a vignette is aimed at the one player standing at its point
            Entity view = Minecraft.getMinecraft().getRenderViewEntity();
            if (view == null) {
                return;
            }
            double d = Math.sqrt(view.getDistanceSq(m.x, m.y, m.z));
            int dur = m.dur > 0 ? m.dur : 6;
            if (m.kind == Fx.SCREEN_FLASH && d < 12.0) {
                FxCine.flash(m.element, (float)((double)m.size * (1.0 - d / 12.0)), dur);
            } else if (m.kind == Fx.VIGNETTE && d < 3.0) {
                FxCine.vignette(m.size, dur);
            }
            return;
        }
        if (off) {
            return;
        }
        if (m.kind == Fx.ULTIMATE && m.dur >= 80 && FxCine.near(m, m.size * 1.6 + 8.0)) {
            FxCine.bars(Math.min(70, m.dur / 2));
            FxCine.kick(0.12f, 18);
        }
    }

    /** Kind 26: one of the big moments. */
    static void play(SkillNet.MsgFx m) {
        int el = m.element;
        Vec3d c = new Vec3d(m.x, m.y, m.z);
        double r = Math.max(1.0, (double)m.size);
        switch ((int)m.extra) {
            case DOMAIN_OPEN: {
                FxCine.domainOpen(c, r, el, m);
                break;
            }
            case DOMAIN_FADE: {
                FxCine.shatter(c, r, (int)m.ax, el, false);
                break;
            }
            case DOMAIN_BREAK: {
                FxCine.shatter(c, r, (int)m.ax, el, true);
                if (FxCine.near(m, r + 2.0)) {
                    FxCine.flash(el, 0.45f, 8);
                    FxCine.kick(-0.1f, 12);
                }
                break;
            }
            case TRANSFORM: {
                FxCine.transform(c, r, el, m);
                break;
            }
            case BOSS_PHASE: {
                FxCine.bossPhase(c, r, el, m);
                break;
            }
            case BOSS_DEATH: {
                FxCine.bossDeath(c, r, el, m);
                break;
            }
            case BOSS_ARRIVE: {
                // the entrance itself is BossStage's; here only the frame around it
                if (FxCine.near(m, 28.0)) {
                    FxCine.bars(m.dur + 6);
                    FxCine.kick(-0.1f, m.dur);
                }
                break;
            }
        }
    }

    // ------------------------------------------------------------------ moments

    private static void domainOpen(Vec3d c, double r, int el, SkillNet.MsgFx m) {
        Vec3d floor = c.addVector(0.0, 0.1, 0.0);
        FxCine.mesh(new FxVariants.Implode(c.addVector(0.0, 1.2, 0.0), Math.min(4.0, r * 0.3), 6, 16), el);
        FxCine.mesh(new FxVariants.Shaft(floor, Math.min(40.0, r * 2.2), 0.5 + r * 0.05, 26), el);
        FxVariants.VRing w = new FxVariants.VRing(floor, r, 18, 4);
        w.wall = 2.0 + r * 0.12;
        FxCine.mesh(w, el);
        FxCine.mesh(new FxVariants.Rays(floor, r, 16, m.seed, 18, 0.0), el);
        // light climbing the inside of the shell
        Random R = FxClient.RNG;
        int n = FxClient.n(40.0 + r * 3.0);
        for (int i = 0; i < n; ++i) {
            double a = R.nextDouble() * Math.PI * 2.0;
            double rr = r * (0.92 + R.nextDouble() * 0.06);
            FxClient.P(c.x + Math.cos(a) * rr, c.y + 0.2, c.z + Math.sin(a) * rr, -Math.sin(a) * 0.05, 0.12 + R.nextDouble() * 0.12, Math.cos(a) * 0.05, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.0f).life(26 + R.nextInt(14)).drag(0.97f).style(FxSprite.glowStyle(el));
        }
        if (FxCine.near(m, r + 4.0)) {
            FxCine.bars(62);
            FxCine.kick(0.20f, 24);
            FxClient.debrisAt(c.x, c.y, c.z, Math.min(8.0, r * 0.55), 24);
        }
    }

    /** The shell coming apart into falling shards; a break throws them outwards. */
    private static void shatter(Vec3d c, double r, int shape, int el, boolean broken) {
        Random R = FxClient.RNG;
        int n = FxClient.n(Math.min(160.0, (broken ? 70.0 : 40.0) + r * r * 0.5));
        boolean low = shape == 1 || shape == 4;
        for (int i = 0; i < n; ++i) {
            double a = R.nextDouble() * Math.PI * 2.0;
            double up = low ? R.nextDouble() * 0.6 : R.nextDouble();
            double ring = Math.sqrt(Math.max(0.0, 1.0 - up * up));
            double px = Math.cos(a) * ring;
            double pz = Math.sin(a) * ring;
            double out = broken ? 0.18 + R.nextDouble() * 0.2 : 0.02;
            FxClient.P(c.x + px * r, c.y + up * r, c.z + pz * r, px * out, broken ? 0.1 + R.nextDouble() * 0.15 : -0.02, pz * out, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(broken ? 1.5f : 1.1f).life(24 + R.nextInt(18)).gravity(broken ? 0.7f : 0.35f).drag(0.97f).style(FxSprite.SHARDS);
        }
        FxVariants.Shell s = new FxVariants.Shell(c, r * (broken ? 1.25 : 1.05), broken ? 10 : 16);
        FxCine.mesh(s, el);
        if (broken) {
            FxVariants.VRing g = new FxVariants.VRing(c.addVector(0.0, 0.1, 0.0), r * 1.4, 14, 0);
            g.wall = 1.5;
            FxCine.mesh(g, el);
            FxCine.mesh(new FxVariants.Cross(c.addVector(0.0, 1.5, 0.0), Math.min(8.0, r * 0.5), true, 8), el);
        }
    }

    private static void transform(Vec3d c, double r, int el, SkillNet.MsgFx m) {
        Vec3d mid = c.addVector(0.0, 1.0, 0.0);
        FxCine.mesh(new FxVariants.Implode(mid, 1.6, 7, 14), el);
        FxCine.mesh(new FxVariants.Helix(c, 3.2, 1.1, 18), el);
        FxVariants.VRing g = new FxVariants.VRing(c.addVector(0.0, 0.08, 0.0), 3.5 + r, 14, 7);
        g.wall = 1.0;
        FxCine.mesh(g, el);
        Random R = FxClient.RNG;
        int n = FxClient.n(36.0);
        for (int i = 0; i < n; ++i) {
            double a = R.nextDouble() * Math.PI * 2.0;
            double d = 2.5 + R.nextDouble() * 1.5;
            // motes rush in, then the burst throws them out
            FxClient.P(c.x + Math.cos(a) * d, c.y + 0.3 + R.nextDouble() * 1.8, c.z + Math.sin(a) * d, -Math.cos(a) * d * 0.11, 0.02, -Math.sin(a) * d * 0.11, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(0.9f).life(9).drag(0.9f).style(FxSprite.glowStyle(el));
        }
        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        if (view != null && view.getEntityId() == m.entity) {
            FxCine.kick(0.1f, 14);
            FxCine.flash(el, 0.28f, 6);
        }
    }

    private static void bossPhase(Vec3d c, double h, int el, SkillNet.MsgFx m) {
        Vec3d floor = c.addVector(0.0, 0.1, 0.0);
        FxCine.mesh(new FxVariants.Implode(c.addVector(0.0, h * 0.5, 0.0), 2.0 + h * 0.4, 10, 22), el);
        FxVariants.VRing g = new FxVariants.VRing(floor, 18.0, 22, 10);
        g.wall = 3.0;
        FxCine.mesh(g, el);
        FxVariants.VRing d = new FxVariants.VRing(floor, 11.0, 26, 12);
        d.segs = 7;
        d.spin = 0.06;
        d.dark = true;
        FxCine.mesh(d, el);
        FxCine.mesh(new FxVariants.Shaft(floor, 24.0, 1.4, 30), el);
        FxCine.mesh(new FxVariants.Shell(c, 9.0, 20), el);
        FxClient.run(age -> {
            // returning true ends the job
            if (age < 10) {
                return false;
            }
            FxClient.debrisAt(c.x, c.y, c.z, 6.0, 24);
            return true;
        });
        if (FxCine.near(m, 36.0)) {
            FxCine.bars(46);
            FxCine.kick(-0.12f, 26);
            FxClient.shake(1.1f, 18);
        }
    }

    /** ax: ticks until the burst, when the body takes longer than a second to go. */
    private static void bossDeath(Vec3d c, double h, int el, SkillNet.MsgFx m) {
        int wait = Math.max(22, (int)m.ax);
        Vec3d mid = c.addVector(0.0, h * 0.5, 0.0);
        Vec3d floor = c.addVector(0.0, 0.1, 0.0);
        // 1) the light draws in on it
        FxCine.mesh(new FxVariants.Implode(mid, 2.5 + h * 0.5, wait, 34), el);
        FxVariants.VRing in = new FxVariants.VRing(floor, 6.0, wait, 0);
        in.dark = true;
        in.segs = 9;
        in.spin = -0.08;
        FxCine.mesh(in, el);
        // 2) then bursts: a pillar to the sky, a shell, a ground wave and rays, and the soul rising
        FxClient.run(age -> {
            if (age < wait) {
                if (age >= wait - 22 && age % 3 == 0) {
                    Random R = FxClient.RNG;
                    for (int i = 0; i < FxClient.n(8.0); ++i) {
                        double a = R.nextDouble() * Math.PI * 2.0;
                        double d = 4.0 + R.nextDouble() * 4.0;
                        FxClient.P(c.x + Math.cos(a) * d, c.y + R.nextDouble() * h, c.z + Math.sin(a) * d, -Math.cos(a) * d * 0.06, 0.0, -Math.sin(a) * d * 0.06, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.2f).life(14).drag(0.94f);
                    }
                }
                return false;
            }
            FxCine.mesh(new FxVariants.Shaft(floor, 48.0, 2.2, 50), el);
            FxCine.mesh(new FxVariants.Shell(c, 15.0, 26), el);
            FxVariants.VRing g = new FxVariants.VRing(floor, 26.0, 30, 0);
            g.wall = 4.0;
            FxCine.mesh(g, el);
            FxCine.mesh(new FxVariants.Rays(mid, 9.0 + h, 22, m.seed, 24, 0.3), el);
            FxCine.mesh(new FxVariants.Cross(mid, 10.0, true, 14), el);
            FxCine.shatter(c, Math.max(2.0, h * 0.7), 0, el, true);
            FxClient.debrisAt(c.x, c.y, c.z, 8.0, 40);
            Random R = FxClient.RNG;
            for (int i = 0; i < FxClient.n(30.0); ++i) {
                FxClient.P(c.x + FxClient.rnd(0.6), c.y + h * 0.5, c.z + FxClient.rnd(0.6), FxClient.rnd(0.04), 0.25 + R.nextDouble() * 0.25, FxClient.rnd(0.04), 1).color(1.0f, 1.0f, 1.0f).toColor(FxClient.main(el)).scale(1.8f).life(40 + R.nextInt(20)).drag(0.985f).style(FxSprite.STARRY);
            }
            if (FxCine.near(m, 48.0)) {
                FxCine.flash(el, 0.6f, 14);
                FxCine.kick(0.2f, 34);
                FxClient.shake(2.2f, 30);
            }
            return true;
        });
        // a lesser boss (dur 30) gets the burst but not the cinema bars
        if (m.dur >= 60 && FxCine.near(m, 48.0)) {
            FxCine.bars(90);
            FxCine.kick(-0.08f, 22);
        }
    }

    // ------------------------------------------------------------------ camera language

    private static void mesh(FxMesh.Mesh mesh, int el) {
        if (DebugToggles.noMeshFx) {
            return;
        }
        mesh.el = el;
        FxMesh.add(mesh);
    }

    private static boolean near(SkillNet.MsgFx m, double range) {
        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        return view != null && view.getDistanceSq(m.x, m.y, m.z) <= range * range;
    }

    static void bars(int ticks) {
        if (off) {
            return;
        }
        if (barsLeft < ticks) {
            barsLeft = ticks;
            barsTotal = ticks;
        }
    }

    /** Field-of-view kick: positive widens (a blast), negative narrows (a held breath); eases back. */
    static void kick(float amount, int ticks) {
        if (off || Math.abs(amount) < Math.abs(FxCine.kickNow(0.0f))) {
            return;
        }
        kick = amount;
        kickLeft = ticks;
        kickTotal = Math.max(1, ticks);
    }

    private static float kickNow(float pt) {
        if (kickLeft <= 0) {
            return 0.0f;
        }
        float u = Math.max(0.0f, ((float)kickLeft - pt) / (float)kickTotal);
        return kick * u * u;
    }

    /** Screen flash in the element's colour (kind 50 path). */
    static void flash(int el, float power, int ticks) {
        float[] c = FxClient.palette(el, 0);
        float[] w = FxClient.palette(el, 1);
        FxMesh.flashCol = new float[]{(c[0] + w[0]) * 0.5f, (c[1] + w[1]) * 0.5f, (c[2] + w[2]) * 0.5f};
        FxMesh.flashPow = Math.max(0.0f, Math.min(0.6f, power));
        FxMesh.flashLeft = Math.max(1, ticks);
        FxMesh.flashDur = Math.max(1, ticks);
    }

    static void vignette(float power, int ticks) {
        FxMesh.vigPow = Math.max(0.0f, Math.min(0.9f, power));
        FxMesh.vigLeft = Math.max(1, ticks);
        FxMesh.vigDur = Math.max(1, ticks);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            barsLeft = 0;
            kickLeft = 0;
            return;
        }
        if (mc.isGamePaused()) {
            return;
        }
        if (barsLeft > 0) {
            --barsLeft;
        }
        if (kickLeft > 0) {
            --kickLeft;
        }
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        float k = FxCine.kickNow((float)e.getRenderPartialTicks());
        if (k != 0.0f) {
            e.setFOV(e.getFOV() * (1.0f + k));
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Pre e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || barsLeft <= 0) {
            return;
        }
        float pt = e.getPartialTicks();
        float left = (float)barsLeft - pt;
        float since = (float)(barsTotal - barsLeft) + pt;
        float k = Math.min(1.0f, Math.min(since / 6.0f, left / 8.0f));
        if (k <= 0.0f) {
            return;
        }
        k = k * k * (3.0f - 2.0f * k);
        ScaledResolution sr = e.getResolution();
        double w = sr.getScaledWidth_double();
        double h = sr.getScaledHeight_double();
        double bh = h * 0.085 * (double)k;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        float a = 0.92f;
        b.pos(0.0, bh, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(w, bh, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(w, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(0.0, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(0.0, h, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(w, h, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(w, h - bh, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(0.0, h - bh, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        tes.draw();
        GlStateManager.enableTexture2D();
    }

    static String toggle() {
        off = !off;
        if (off) {
            barsLeft = 0;
            kickLeft = 0;
        }
        return off ? "Cinematic camera (bars, FOV kick) for domains, Ultimates, forms and bosses: off" : "Cinematic camera: on";
    }
}
