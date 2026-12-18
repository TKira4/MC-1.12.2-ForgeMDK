package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Client-side 3rd-person scripted camera cutscene for Weapon Ultimates.
 * Camera overrides (thirdPersonView, yaw/pitch/roll, FOV) activate ONLY for the caster.
 * Nearby bystanders keep full control of their camera and only see a lightweight top banner.
 */
@SideOnly(Side.CLIENT)
public final class WeaponUltCine {
    private static boolean active;
    private static boolean isCaster;
    private static boolean inCamera;
    private static int savedTpv;
    private static int casterId = -1;
    private static int arch;
    private static int element;
    private static int dur = 40;
    private static int ticksLeft;
    private static float baseYaw;
    private static String title = "";
    private static String casterName = "";
    private static boolean impactFired;

    public static void start(SkillNet.MsgUltCine m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            return;
        }
        Entity caster = mc.world.getEntityByID(m.entity);
        boolean mine = m.entity == mc.player.getEntityId();
        if (!mine && FxCine.off) {
            return;
        }
        active = true;
        isCaster = mine;
        casterId = m.entity;
        arch = Math.max(0, Math.min(WeaponKit.COUNT - 1, m.arch));
        element = m.element;
        dur = Math.max(10, m.dur);
        ticksLeft = dur;
        title = m.title == null ? "" : m.title;
        casterName = caster instanceof EntityPlayer ? caster.getName() : "";
        baseYaw = caster != null ? caster.rotationYaw : mc.player.rotationYaw;

        if (mine && !FxCine.off) {
            if (!inCamera) {
                savedTpv = mc.gameSettings.thirdPersonView;
                inCamera = true;
            }
            mc.gameSettings.thirdPersonView = 1;
            impactFired = false;
            FxCine.flash(element, 0.35f, 8);
            FxCine.vignette(0.55f, Math.max(18, dur / 2));
            if (caster != null) {
                ArcaneShaders.triggerRadialBlur(caster.getPositionVector().addVector(0.0, 1.2, 0.0), 0.45f, 12);
            }
        } else {
            restoreCamera();
        }
    }

    public static boolean isCutsceneActive() {
        return active && isCaster && inCamera && !FxCine.off;
    }

    private static void restoreCamera() {
        if (inCamera) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.gameSettings != null) {
                mc.gameSettings.thirdPersonView = savedTpv;
            }
            inCamera = false;
        }
    }

    private static void stop() {
        restoreCamera();
        active = false;
        isCaster = false;
        casterId = -1;
        ticksLeft = 0;
    }

    private static float progress(float pt) {
        float elapsed = (float) (dur - ticksLeft) + pt;
        return Math.max(0.0f, Math.min(1.0f, elapsed / (float) Math.max(1, dur)));
    }

    private static float smooth(float u) {
        u = Math.max(0.0f, Math.min(1.0f, u));
        return u * u * (3.0f - 2.0f * u);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !active) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.player.isDead) {
            stop();
            return;
        }
        if (isCaster && FxCine.off) {
            restoreCamera();
        }
        if (mc.isGamePaused()) {
            return;
        }
        if (inCamera && mc.gameSettings.thirdPersonView == 0) {
            mc.gameSettings.thirdPersonView = 1;
        }
        if (isCaster && !impactFired && ticksLeft <= (int)(dur * 0.58f)) {
            impactFired = true;
            net.minecraft.util.math.Vec3d at = mc.player.getPositionVector().addVector(0.0, 1.2, 0.0);
            ArcaneShaders.triggerImpactFrame(3, true);
            ArcaneShaders.triggerShockwave(at, 1.45f, 18);
            ArcaneShaders.triggerRadialBlur(at, 0.78f, 14);
        }
        if (--ticksLeft <= 0) {
            stop();
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        stop();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        if (!isCutsceneActive()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getEntity() != mc.player) {
            return;
        }
        float u = progress((float) e.getRenderPartialTicks());
        float yawOff;
        float pitchVal;
        float rollOff = 0.0f;

        if (arch == WeaponKit.IAI || arch == WeaponKit.FENCER || arch == WeaponKit.FIST) {
            // Low-angle side dramatic close-up -> snap whip-pan on release
            if (u < 0.42f) {
                float k = smooth(u / 0.42f);
                yawOff = -35.0f + k * 25.0f;
                pitchVal = -14.0f + k * 6.0f;
                rollOff = -4.0f * k;
            } else {
                float k = smooth((u - 0.42f) / 0.58f);
                yawOff = -10.0f + k * 140.0f;
                pitchVal = -8.0f + k * 22.0f;
                rollOff = (1.0f - k) * 6.0f;
            }
        } else if (arch == WeaponKit.HEAVY || arch == WeaponKit.CRUSHER || arch == WeaponKit.THROWN || arch == WeaponKit.CASTER) {
            // Sky-tilt rise during wind-up, then downward slam view
            if (u < 0.44f) {
                float k = smooth(u / 0.44f);
                yawOff = -45.0f * k;
                pitchVal = -26.0f * k + 10.0f * (1.0f - k);
                rollOff = 5.0f * k;
            } else {
                float k = smooth((u - 0.44f) / 0.56f);
                yawOff = -45.0f + k * 110.0f;
                pitchVal = -26.0f + k * 52.0f;
                rollOff = (1.0f - k) * -5.0f;
            }
        } else if (arch == WeaponKit.LANCE || arch == WeaponKit.BOW || arch == WeaponKit.GUN) {
            // Over-the-shoulder lock-on -> wide showcase orbit
            float k = smooth(u);
            yawOff = -28.0f + k * 85.0f;
            pitchVal = 6.0f + (float) Math.sin(u * Math.PI) * 14.0f;
            rollOff = (float) Math.sin(u * Math.PI * 2.0) * 3.5f;
        } else {
            // Blade, Dual, Reach, Chain: sweeping 135-deg orbital arc
            float k = smooth(u);
            yawOff = -72.0f + k * 142.0f;
            pitchVal = 12.0f + (float) Math.sin(u * Math.PI) * 14.0f;
            rollOff = (float) Math.sin(u * Math.PI) * 5.0f;
        }

        float outYaw = baseYaw + 180.0f + yawOff;
        e.setYaw(outYaw);
        e.setPitch(pitchVal);
        e.setRoll(rollOff);

        // Ray-traced dolly zoom (pulls in close on wind-up, sweeps wide at detonation without wall-clipping)
        float dolly;
        if (u < 0.42f) {
            dolly = 1.45f * smooth(u / 0.42f); // +Z moves camera closer to player
        } else if (u < 0.65f) {
            dolly = 1.45f - 3.65f * smooth((u - 0.42f) / 0.23f); // sweeps out -2.2 blocks wide
        } else {
            dolly = -2.20f + 1.60f * smooth((u - 0.65f) / 0.35f);
        }
        if (dolly < 0.0f && mc.world != null) {
            // Check clearance behind existing 4-block camera ray before pushing further back
            double yr = Math.toRadians(outYaw);
            double pr = Math.toRadians(pitchVal);
            double fx = -Math.sin(yr) * Math.cos(pr);
            double fy = -Math.sin(pr);
            double fz = Math.cos(yr) * Math.cos(pr);
            net.minecraft.util.math.Vec3d eye = e.getEntity().getPositionEyes((float) e.getRenderPartialTicks());
            double maxDist = 4.0 + (-dolly);
            net.minecraft.util.math.Vec3d end = eye.addVector(-fx * maxDist, -fy * maxDist, -fz * maxDist);
            net.minecraft.util.math.RayTraceResult hit = mc.world.rayTraceBlocks(eye, end, false, true, false);
            if (hit != null && hit.hitVec != null) {
                double hitDist = Math.max(0.0, eye.distanceTo(hit.hitVec) - 0.35);
                dolly = -Math.max(0.0f, (float) (hitDist - 4.0));
            }
        }
        net.minecraft.client.renderer.GlStateManager.translate(0.0f, 0.12f * (float) Math.sin(u * Math.PI), dolly);
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        if (!isCutsceneActive()) {
            return;
        }
        float u = progress((float) e.getRenderPartialTicks());
        float mod;
        if (u < 0.42f) {
            mod = 1.0f - 0.16f * smooth(u / 0.42f);
        } else if (u < 0.62f) {
            mod = 0.84f + 0.36f * smooth((u - 0.42f) / 0.20f);
        } else {
            mod = 1.20f - 0.20f * smooth((u - 0.62f) / 0.38f);
        }
        e.setFOV(e.getFOV() * mod);
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        if (!active || e.getType() != RenderGameOverlayEvent.ElementType.ALL || FxCine.off) {
            return;
        }
        if (!isCaster) {
            return;
        }
        float u = progress(e.getPartialTicks());
        float barK = Math.min(1.0f, Math.min(u / 0.12f, (1.0f - u) / 0.16f));
        barK = smooth(barK);
        if (barK <= 0.01f) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        double w = sr.getScaledWidth_double();
        double h = sr.getScaledHeight_double();
        double bh = h * 0.105 * (double) barK;

        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        float a = 0.94f;
        b.pos(0.0, bh, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(w, bh, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(w, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(0.0, 0.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();

        b.pos(0.0, h, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(w, h, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(w, h - bh, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(0.0, h - bh, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        tes.draw();

        // Subtle element-tinted impact flash border, anime impact frame, and radial speedlines
        float[] col = FxClient.palette(element, 0);
        float[] core = FxClient.core(element);

        // Anime high-contrast impact flash right at detonation climax (u: 0.42..0.48)
        if (u >= 0.415f && u <= 0.485f) {
            float impK = 1.0f - Math.abs(u - 0.445f) / 0.035f;
            impK = Math.max(0.0f, Math.min(1.0f, impK));
            boolean inv = ((int) (u * 100.0f)) % 2 == 0;
            float fr = inv ? 0.04f : core[0];
            float fg = inv ? 0.02f : core[1];
            float fb = inv ? 0.07f : core[2];
            float fa = (inv ? 0.52f : 0.42f) * impK;
            b.begin(7, DefaultVertexFormats.POSITION_COLOR);
            b.pos(0.0, h - bh, 0.0).color(fr, fg, fb, fa).endVertex();
            b.pos(w, h - bh, 0.0).color(fr, fg, fb, fa).endVertex();
            b.pos(w, bh, 0.0).color(fr, fg, fb, fa).endVertex();
            b.pos(0.0, bh, 0.0).color(fr, fg, fb, fa).endVertex();
            tes.draw();
        }

        // Radial speedlines around perimeter (converging on wind-up, bursting outward on impact)
        float speedAlpha = u < 0.42f
                ? 0.24f * smooth(u / 0.25f)
                : 0.48f * Math.max(0.0f, 1.0f - (u - 0.42f) / 0.40f);
        if (speedAlpha > 0.02f) {
            int rays = 28;
            double cx = w * 0.5, cy = h * 0.5;
            double rIn = (u < 0.42f ? 0.34 : 0.26) * Math.min(w, h);
            double rOut = Math.hypot(w, h) * 0.65;
            GlStateManager.blendFunc(770, 1);
            b.begin(7, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < rays; ++i) {
                double ang = (2.0 * Math.PI * i / rays) + (u < 0.42f ? u * 1.4 : 0.6 + (u - 0.42f) * 2.5);
                double ca = Math.cos(ang), sa = Math.sin(ang);
                double nx = -sa * 2.2, ny = ca * 2.2;
                double r0 = rIn + ((i % 3) * 0.05) * Math.min(w, h);
                float[] rc = (i % 2 == 0) ? core : col;
                b.pos(cx + ca * r0, cy + sa * r0, 0.0).color(rc[0], rc[1], rc[2], 0.0f).endVertex();
                b.pos(cx + ca * rOut - nx, cy + sa * rOut - ny, 0.0).color(rc[0], rc[1], rc[2], speedAlpha).endVertex();
                b.pos(cx + ca * rOut + nx, cy + sa * rOut + ny, 0.0).color(rc[0], rc[1], rc[2], speedAlpha).endVertex();
                b.pos(cx + ca * r0, cy + sa * r0, 0.0).color(rc[0], rc[1], rc[2], 0.0f).endVertex();
            }
            tes.draw();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        }

        if (u > 0.38f && u < 0.78f) {
            float glow = (1.0f - Math.abs(u - 0.48f) / 0.30f) * 0.55f;
            if (glow > 0.01f) {
                b.begin(7, DefaultVertexFormats.POSITION_COLOR);
                b.pos(0.0, bh + 2.5, 0.0).color(core[0], core[1], core[2], glow).endVertex();
                b.pos(w, bh + 2.5, 0.0).color(core[0], core[1], core[2], glow).endVertex();
                b.pos(w, bh, 0.0).color(col[0], col[1], col[2], glow).endVertex();
                b.pos(0.0, bh, 0.0).color(col[0], col[1], col[2], glow).endVertex();

                b.pos(0.0, h - bh, 0.0).color(col[0], col[1], col[2], glow).endVertex();
                b.pos(w, h - bh, 0.0).color(col[0], col[1], col[2], glow).endVertex();
                b.pos(w, h - bh - 2.5, 0.0).color(core[0], core[1], core[2], glow).endVertex();
                b.pos(0.0, h - bh - 2.5, 0.0).color(core[0], core[1], core[2], glow).endVertex();
                tes.draw();
            }
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.enableTexture2D();
    }

    @SubscribeEvent
    public void onOverlayPost(RenderGameOverlayEvent.Post e) {
        if (!active || e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || FxCine.off) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer fr = mc.fontRenderer;
        ScaledResolution sr = e.getResolution();
        int sw = sr.getScaledWidth();
        int sh = sr.getScaledHeight();
        float u = progress(e.getPartialTicks());
        float alpha = Math.min(1.0f, Math.min(u / 0.14f, (1.0f - u) / 0.18f));
        int ia = Math.round(255.0f * smooth(alpha));
        if (ia < 12) {
            return;
        }
        if (isCaster) {
            String kicker = "§7✦ WEAPON ULTIMATE ✦";
            int kw = fr.getStringWidth(kicker);
            fr.drawStringWithShadow(kicker, sw / 2 - kw / 2, (int) (sh * 0.105f) - 11, 0xEEEEEE | (ia << 24));

            String banner = "§6§l⚔ " + title.toUpperCase() + " §6§l⚔";
            int bw = fr.getStringWidth(banner);
            float slide = (1.0f - smooth(Math.min(1.0f, u / 0.20f))) * 22.0f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(sw / 2.0f - bw * 0.72f - slide, sh * 0.115f, 0.0f);
            GlStateManager.scale(1.44f, 1.44f, 1.0f);
            fr.drawStringWithShadow(banner, 0, 0, 0xFFFFFF | (ia << 24));
            GlStateManager.popMatrix();
        } else {
            String note = "§6⚔ §f" + (casterName.isEmpty() ? "Ally" : casterName) + " §7unleashes §e" + title;
            int nw = fr.getStringWidth(note);
            fr.drawStringWithShadow(note, sw / 2 - nw / 2, 16, 0xFFFFFF | (ia << 24));
        }
    }
}
