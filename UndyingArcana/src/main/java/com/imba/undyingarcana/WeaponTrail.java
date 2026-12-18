package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * 3D world-space glowing weapon slash ribbons, charge/wind-up weapon sparks,
 * and subtle 1st-person screen slash gleam + camera/FOV punch.
 * All camera/overlay kicks respect /uadebug cine and step aside during WeaponUltCine.
 */
@SideOnly(Side.CLIENT)
public final class WeaponTrail {
    private static final ResourceLocation SLASH_TEX = new ResourceLocation("undyingarcana", "textures/fx/slash_trail.png");
    private static final ResourceLocation THRUST_TEX = new ResourceLocation("undyingarcana", "textures/fx/slash_thrust.png");
    private static final ResourceLocation FLARE_TEX = new ResourceLocation("undyingarcana", "textures/fx/vfx_flare.png");
    private static final List<SlashArc> ARCS = new ArrayList<>();
    private static final List<Afterimage> GHOSTS = new ArrayList<>();

    public static boolean hasActive() {
        return !ARCS.isEmpty() || !GHOSTS.isEmpty() || fpSlashLeft > 0;
    }
    private static final Random RNG = new Random();
    private static MartialAnim.PlayerModel ghostModel;

    // First-person camera/screen juice
    private static float fpPitchKick;
    private static float fpRollKick;
    private static float fpFovKick;
    private static int fpSlashLeft;
    private static int fpSlashDur;
    private static float fpSlashAngle;
    private static float fpSlashDir = 1.0f;
    private static int fpSlashEl;
    private static float fpChargeZoom;

    private static final class SlashArc {
        final double x, y, z;
        final float yawDeg;
        final float arcDeg;
        final float pitchDeg;
        final float radius;
        final int style; // 0 crescent, 1 twin X, 2 heavy cleave, 3 piercing thrust cone, 4 360 spin ring
        final int el;
        final float life;
        float age;

        SlashArc(double x, double y, double z, float yawDeg, float arcDeg, float pitchDeg, float radius, int style, int el, float life) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yawDeg = yawDeg;
            this.arcDeg = arcDeg;
            this.pitchDeg = pitchDeg;
            this.radius = radius;
            this.style = style;
            this.el = el;
            this.life = life;
        }
    }

    private static final class Afterimage {
        final double x, y, z;
        final float bodyYaw;
        final float[] pose14;
        final float[] joints6;
        final float[] root4;
        final float spin;
        final int el;
        final float life;
        float age;

        Afterimage(double x, double y, double z, float bodyYaw, float[] pose14, float[] joints6, float[] root4, float spin, int el, float life) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.bodyYaw = bodyYaw;
            this.pose14 = pose14;
            this.joints6 = joints6;
            this.root4 = root4;
            this.spin = spin;
            this.el = el;
            this.life = life;
        }
    }

    public static int elementForWeapon(EntityPlayer p, int arch) {
        if (p != null) {
            ItemStack h = p.getHeldItemMainhand();
            SkillCatalog.Info in = SkillCatalog.identify(h);
            if (in != null) {
                String el = SkillCatalog.elementOf(in);
                if (el != null && !el.isEmpty() && !"steel".equals(el)) {
                    return Fx.elementOf(el);
                }
            }
        }
        switch (arch) {
            case WeaponKit.BLADE: return Fx.ICE;
            case WeaponKit.IAI: return Fx.BLOOD;
            case WeaponKit.FENCER: return Fx.WIND;
            case WeaponKit.DUAL: return Fx.SHADOW;
            case WeaponKit.HEAVY: return Fx.FIRE;
            case WeaponKit.CRUSHER: return Fx.EARTH;
            case WeaponKit.REACH: return Fx.LIGHTNING_E;
            case WeaponKit.LANCE: return Fx.HOLY;
            case WeaponKit.CHAIN: return Fx.ARCANE;
            case WeaponKit.THROWN: return Fx.WIND;
            case WeaponKit.CASTER: return Fx.ARCANE;
            case WeaponKit.BOW: return Fx.HOLY;
            case WeaponKit.GUN: return Fx.FIRE;
            default: return Fx.BLOOD;
        }
    }

    /** Spawns a 3D glowing blade ribbon in world space anchored to the attacker. */
    public static void spawnSlash(EntityPlayer p, float[] trail, int el, boolean heavy) {
        if (p == null || trail == null || trail.length < 6 || DebugToggles.noFx || DebugToggles.noMeshFx) {
            return;
        }
        if (ARCS.size() > 48) {
            ARCS.remove(0);
        }
        float yaw = p.rotationYaw;
        float arc = trail[2];
        float pitch = trail[3];
        float rad = trail[4] * (heavy ? 1.15f : 1.0f);
        int style = Math.round(trail[5]);
        double y = p.posY + p.height * 0.62;
        float life = style == 5 ? 13.0f : (style == 4 ? 11.0f : (heavy ? 9.5f : 7.5f));
        Vec3d fwd = Vec3d.fromPitchYaw(0.0f, yaw).scale(style == 3 ? 0.55 : 0.35);
        ARCS.add(new SlashArc(p.posX + fwd.x, y, p.posZ + fwd.z, yaw, arc, pitch, rad, style, el, life));
    }

    /** Spawns a glowing translucent pose afterimage during high-speed Art & Ultimate dashes/leaps. */
    public static void spawnAfterimage(EntityPlayer p, float[] pose, float[] joints, float[] root, float spin, int el) {
        if (p == null || DebugToggles.noFx || DebugToggles.noMeshFx || pose == null || pose.length < 14) {
            return;
        }
        if (GHOSTS.size() >= 16) {
            GHOSTS.remove(0);
        }
        float[] p14 = new float[14];
        System.arraycopy(pose, 0, p14, 0, 14);
        float[] j6 = joints != null && joints.length >= 6 ? joints.clone() : null;
        float[] r4 = root != null && root.length >= 4 ? root.clone() : null;
        GHOSTS.add(new Afterimage(p.posX, p.posY, p.posZ, p.renderYawOffset, p14, j6, r4, spin, el, 7.0f));
    }

    /** Emits tight converging charge/wind-up energy motes around the player's weapon hand. */
    public static void chargeTick(EntityPlayer p, int el, float progress) {
        if (p == null || DebugToggles.noFx || p.ticksExisted % 2 != 0) {
            return;
        }
        double yawRad = Math.toRadians(p.rotationYaw + 38.0);
        double hx = p.posX - Math.sin(yawRad) * 0.72;
        double hy = p.posY + p.height * 0.58 + (progress * 0.15);
        double hz = p.posZ + Math.cos(yawRad) * 0.72;
        int n = progress > 0.75f ? 3 : 2;
        for (int i = 0; i < n; ++i) {
            double ang = RNG.nextDouble() * Math.PI * 2.0;
            double r = 0.45 + RNG.nextDouble() * 0.55;
            double sx = hx + Math.cos(ang) * r;
            double sy = hy + (RNG.nextDouble() - 0.5) * 0.5;
            double sz = hz + Math.sin(ang) * r;
            FxClient.P(sx, sy, sz, (hx - sx) * 0.18, (hy - sy) * 0.18 + 0.02, (hz - sz) * 0.18, 0)
                    .color(FxClient.core(el)).toColor(FxClient.main(el))
                    .scale(0.65f + 0.4f * progress).life(7).drag(0.9f).style(FxSprite.glowStyle(el));
        }
    }

    public static void setChargeZoom(float zoom) {
        fpChargeZoom = 0.0f;
    }

    /** Crisp 1st-person screen slash flash without jarring camera roll/pitch/FOV kicks. */
    public static void triggerFirstPerson(float[] trail, int el, boolean heavy) {
        if (FxCine.off || WeaponUltCine.isCutsceneActive()) {
            return;
        }
        float arc = trail != null && trail.length >= 4 ? trail[2] : 130.0f;
        float pitch = trail != null && trail.length >= 4 ? trail[3] : 15.0f;
        float dir = arc >= 0.0f ? 1.0f : -1.0f;

        if (!DebugToggles.noFx && heavy) {
            fpSlashDir = dir;
            fpSlashAngle = pitch * 0.55f;
            fpSlashEl = el;
            fpSlashDur = 7;
            fpSlashLeft = 7;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            ARCS.clear();
            GHOSTS.clear();
            fpPitchKick = fpRollKick = fpFovKick = fpChargeZoom = 0.0f;
            fpSlashLeft = 0;
            return;
        }
        if (mc.isGamePaused()) {
            return;
        }
        fpPitchKick *= 0.68f;
        fpRollKick *= 0.68f;
        fpFovKick *= 0.72f;
        fpChargeZoom *= 0.78f;
        if (Math.abs(fpPitchKick) < 0.02f) fpPitchKick = 0.0f;
        if (Math.abs(fpRollKick) < 0.02f) fpRollKick = 0.0f;
        if (fpFovKick < 0.001f) fpFovKick = 0.0f;
        if (fpChargeZoom < 0.001f) fpChargeZoom = 0.0f;
        if (fpSlashLeft > 0) {
            --fpSlashLeft;
        }
        Iterator<SlashArc> it = ARCS.iterator();
        while (it.hasNext()) {
            SlashArc s = it.next();
            s.age += 1.0f;
            if (s.age >= s.life) {
                it.remove();
            }
        }
        Iterator<Afterimage> git = GHOSTS.iterator();
        while (git.hasNext()) {
            Afterimage g = git.next();
            g.age += 1.0f;
            if (g.age >= g.life) {
                git.remove();
            }
        }
    }

    @SubscribeEvent
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if ((ARCS.isEmpty() && GHOSTS.isEmpty()) || DebugToggles.noFx || DebugToggles.noMeshFx) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (mc.world == null || view == null) {
            return;
        }
        float pt = e.getPartialTicks();
        double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        float q = Math.max(0.4f, Math.min(1.25f, FxPerf.q));

        GlStateManager.pushMatrix();
        GlStateManager.translate(-vx, -vy, -vz);
        GlStateManager.enableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 1);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);

        if (!ARCS.isEmpty()) {
            Tessellator tes = Tessellator.getInstance();
            BufferBuilder b = tes.getBuffer();
            Vec3d cam = new Vec3d(vx, vy + view.getEyeHeight(), vz);

            // Pass 1: God Wand-style Dark-Ink Contrast Underlay (makes slashes pop even against bright noon sky)
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            mc.getTextureManager().bindTexture(SLASH_TEX);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            for (SlashArc s : ARCS) {
                if (s.style != 3) renderArcDark(b, s, pt, q);
            }
            tes.draw();

            // Pass 2: Additive Plasma Energy + Blazing White Razor Core
            GlStateManager.blendFunc(770, 1);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            for (SlashArc s : ARCS) {
                if (s.style != 3) renderArc(b, s, pt, q);
            }
            tes.draw();

            // Piercing thrust streaks with thrust texture
            mc.getTextureManager().bindTexture(THRUST_TEX);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            for (SlashArc s : ARCS) {
                if (s.style == 3) renderArc(b, s, pt, q);
            }
            tes.draw();

            // Pass 3: Optical Anamorphic Flare Glint at leading edge of heavy/Art/Ult slashes
            mc.getTextureManager().bindTexture(FLARE_TEX);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            for (SlashArc s : ARCS) {
                renderArcFlare(b, s, pt, cam);
            }
            tes.draw();
        }
        if (!GHOSTS.isEmpty()) {
            renderAfterimages(pt);
        }

        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }

    private static void renderAfterimages(float pt) {
        if (ghostModel == null) {
            ghostModel = new MartialAnim.PlayerModel(0.0f, false);
        }
        GlStateManager.disableTexture2D();
        for (Afterimage g : GHOSTS) {
            double u = Math.max(0.0, Math.min(1.0, (g.age + pt) / g.life));
            float alpha = (float) (0.42 * Math.pow(1.0 - u, 1.4));
            if (alpha <= 0.02f) {
                continue;
            }
            float[] cr = FxClient.core(g.el);
            float[] mn = FxClient.main(g.el);
            GlStateManager.color(mn[0] * 0.65f + cr[0] * 0.35f, mn[1] * 0.65f + cr[1] * 0.35f, mn[2] * 0.65f + cr[2] * 0.35f, alpha);

            // Reset pivots so hipPivot offsets from previous ghosts never accumulate
            PlayerMotion.begin(ghostModel);
            ghostModel.bipedHead.rotateAngleX = 0.0f;
            ghostModel.bipedHead.rotateAngleY = 0.0f;
            ghostModel.bipedHeadwear.rotateAngleX = 0.0f;
            ghostModel.bipedHeadwear.rotateAngleY = 0.0f;
            ghostModel.bipedRightArm.rotationPointX = -5.0f;
            ghostModel.bipedRightArm.rotationPointZ = 0.0f;
            ghostModel.bipedLeftArm.rotationPointX = 5.0f;
            ghostModel.bipedLeftArm.rotationPointZ = 0.0f;

            MartialAnim.write(ghostModel, g.pose14, false);
            if (g.joints6 != null) {
                MartialAnim.writeJoints(ghostModel, g.joints6[0], g.joints6[1], g.joints6[2], g.joints6[3], 0.0f, 0.0f, true);
            } else {
                MartialAnim.writeJoints(ghostModel, -0.25f, -0.25f, 0.25f, 0.25f, 0.0f, 0.0f, true);
            }

            GlStateManager.pushMatrix();
            GlStateManager.translate(g.x, g.y, g.z);
            if (g.root4 != null) {
                double yawRad = Math.toRadians(g.bodyYaw);
                GlStateManager.translate(-Math.sin(yawRad) * g.root4[1], g.root4[0], Math.cos(yawRad) * g.root4[1]);
            }
            GlStateManager.rotate(180.0f - g.bodyYaw, 0.0f, 1.0f, 0.0f);
            if (g.spin != 0.0f) {
                GlStateManager.rotate(g.spin, 0.0f, 1.0f, 0.0f);
            }
            if (g.root4 != null && (g.root4[2] != 0.0f || g.root4[3] != 0.0f)) {
                GlStateManager.rotate(g.root4[2], 1.0f, 0.0f, 0.0f);
                GlStateManager.rotate(g.root4[3], 0.0f, 0.0f, 1.0f);
            }
            GlStateManager.scale(-1.0f, -1.0f, 1.0f);
            GlStateManager.translate(0.0f, -1.501f, 0.0f);
            ghostModel.bipedHead.render(0.0625f);
            ghostModel.bipedBody.render(0.0625f);
            ghostModel.bipedRightArm.render(0.0625f);
            ghostModel.bipedLeftArm.render(0.0625f);
            ghostModel.bipedRightLeg.render(0.0625f);
            ghostModel.bipedLeftLeg.render(0.0625f);
            GlStateManager.popMatrix();
        }
        GlStateManager.enableTexture2D();
    }

    private static void renderArcDark(BufferBuilder b, SlashArc s, float pt, float q) {
        double age = s.age + pt;
        double u = Math.max(0.0, Math.min(1.0, age / s.life));
        if (u >= 1.0) {
            return;
        }
        float alpha = (float) (Math.sin(Math.min(1.0, u * 4.0) * Math.PI * 0.5) * Math.pow(1.0 - u, 1.35));
        if (alpha <= 0.02f) {
            return;
        }
        float[] dk = FxClient.dark(s.el);
        float dr = dk[0] * 0.16f + 0.01f;
        float dg = dk[1] * 0.16f + 0.01f;
        float db = dk[2] * 0.20f + 0.02f;
        renderRibbonDark(b, s, s.pitchDeg, 1.0f, u, alpha * 0.65f, dr, dg, db, q);
        if (s.style == 1) {
            renderRibbonDark(b, s, -s.pitchDeg, -1.0f, u, alpha * 0.58f, dr, dg, db, q);
        }
    }

    private static void renderRibbonDark(BufferBuilder b, SlashArc s, float pitchDeg, float dirMult, double u, float alpha, float r, float g, float bl, float q) {
        int segs = Math.max(14, Math.round((Math.abs(s.arcDeg) > 220 ? 30 : 20) * q));
        double sweepHead = Math.min(1.0, u * 2.15);
        double sweepTail = Math.max(0.0, (u - 0.12) * 1.14);
        if (sweepHead <= sweepTail + 0.02) {
            return;
        }
        double pRad = Math.toRadians(pitchDeg);
        double totalArc = Math.toRadians(s.arcDeg) * dirMult;
        Vec3d fwd = Vec3d.fromPitchYaw(0.0f, s.yawDeg);
        Vec3d right = new Vec3d(-fwd.z, 0.0, fwd.x);
        Vec3d sideAxis = right.scale(Math.cos(pRad)).add(new Vec3d(0.0, Math.sin(pRad), 0.0)).normalize();
        Vec3d ribNormal = fwd.crossProduct(sideAxis).normalize();
        double rOut = s.radius * (0.95 + 0.14 * sweepHead);
        double rIn = rOut * (s.style == 2 ? 0.30 : 0.40);
        emitRibbonLayer(b, s, segs, sweepTail, sweepHead, totalArc, fwd, sideAxis,
                rIn * 0.78, rOut * 1.24, -0.02, r, g, bl, alpha, ribNormal);
    }

    private static void renderArcFlare(BufferBuilder b, SlashArc s, float pt, Vec3d cam) {
        if (s.style < 1) {
            return;
        }
        double age = s.age + pt;
        double u = Math.max(0.0, Math.min(1.0, age / s.life));
        if (u >= 0.65) {
            return;
        }
        float fa = (float) Math.sin((u / 0.65) * Math.PI);
        if (fa <= 0.04f) {
            return;
        }
        Vec3d fwd = Vec3d.fromPitchYaw(0.0f, s.yawDeg);
        Vec3d tip;
        if (s.style == 3) {
            tip = new Vec3d(s.x, s.y, s.z).add(fwd.scale(s.radius * (0.72 + 0.55 * Math.min(1.0, u * 2.2))));
        } else {
            double sweepHead = Math.min(1.0, u * 2.15);
            double pRad = Math.toRadians(s.pitchDeg);
            double ang = -Math.toRadians(s.arcDeg) * 0.5 + Math.toRadians(s.arcDeg) * sweepHead;
            Vec3d right = new Vec3d(-fwd.z, 0.0, fwd.x);
            Vec3d sideAxis = right.scale(Math.cos(pRad)).add(new Vec3d(0.0, Math.sin(pRad), 0.0)).normalize();
            Vec3d d = fwd.scale(Math.cos(ang)).add(sideAxis.scale(Math.sin(ang)));
            tip = new Vec3d(s.x, s.y, s.z).add(d.scale(s.radius * (0.95 + 0.14 * sweepHead)));
        }
        float[] cr = FxClient.core(s.el);
        double fr = Math.min(2.4, s.radius * 0.46) * (0.75 + 0.35 * fa);
        FxMesh.texBillboard(b, tip, cam, fr, 0.0, cr, 0.85 * fa);
    }

    private static void renderArc(BufferBuilder b, SlashArc s, float pt, float q) {
        double age = s.age + pt;
        double u = Math.max(0.0, Math.min(1.0, age / s.life));
        if (u >= 1.0) {
            return;
        }
        float alpha = (float) (Math.sin(Math.min(1.0, u * 4.0) * Math.PI * 0.5) * Math.pow(1.0 - u, 1.35));
        if (alpha <= 0.01f) {
            return;
        }
        float[] cr = FxClient.core(s.el);
        float[] mn = FxClient.main(s.el);

        if (s.style == 3) {
            // Piercing thrust cone + helical streak
            renderThrustCone(b, s, u, alpha, cr, mn, q);
            return;
        }
        renderRibbon(b, s, s.pitchDeg, 1.0f, u, alpha, cr, mn, q);
        if (s.style == 1) {
            // Twin X-slash adds mirrored diagonal arc
            renderRibbon(b, s, -s.pitchDeg, -1.0f, u, alpha * 0.92f, cr, mn, q);
        } else if (s.style == 2) {
            // Heavy shock cleave adds second parallel trailing arc
            renderRibbon(b, s, s.pitchDeg * 0.85f, 1.0f, Math.max(0.0, u - 0.08), alpha * 0.7f, mn, cr, q);
        } else if (s.style == 5) {
            // Dimensional Judgement Cuts: 6 crisscrossing space-rending lines suspended ahead of the caster
            renderDimensionalCuts(b, s, u, alpha, cr, mn, q);
        }
    }

    private static void renderRibbon(BufferBuilder b, SlashArc s, float pitchDeg, float dirMult, double u, float alpha, float[] cr, float[] mn, float q) {
        int segs = Math.max(16, Math.round((Math.abs(s.arcDeg) > 220 ? 34 : 24) * q));
        double sweepHead = Math.min(1.0, u * 2.15);
        double sweepTail = Math.max(0.0, (u - 0.12) * 1.14);
        if (sweepHead <= sweepTail + 0.02) {
            return;
        }
        double pRad = Math.toRadians(pitchDeg);
        double totalArc = Math.toRadians(s.arcDeg) * dirMult;

        Vec3d fwd = Vec3d.fromPitchYaw(0.0f, s.yawDeg);
        Vec3d right = new Vec3d(-fwd.z, 0.0, fwd.x);
        Vec3d planeNormal = new Vec3d(0.0, 1.0, 0.0);
        Vec3d sideAxis = right.scale(Math.cos(pRad)).add(planeNormal.scale(Math.sin(pRad))).normalize();
        Vec3d ribNormal = fwd.crossProduct(sideAxis).normalize();

        double rOut = s.radius * (0.95 + 0.14 * sweepHead);
        double rIn = rOut * (s.style == 2 ? 0.34 : 0.44);

        // Pass 1: Wide colored energy aura flare
        emitRibbonLayer(b, s, segs, sweepTail, sweepHead, totalArc, fwd, sideAxis,
                rIn * 0.85, rOut * 1.15, 0.0, mn[0], mn[1], mn[2], alpha * 0.86f, ribNormal);
        // Pass 2: Blazing white-hot razor core shifted slightly along plane normal
        float wr = Math.min(1.0f, 0.75f + 0.25f * cr[0]);
        float wg = Math.min(1.0f, 0.75f + 0.25f * cr[1]);
        float wb = Math.min(1.0f, 0.75f + 0.25f * cr[2]);
        emitRibbonLayer(b, s, segs, sweepTail, sweepHead, totalArc, fwd, sideAxis,
                rIn * 1.32, rOut * 1.02, 0.02, wr, wg, wb, Math.min(1.0f, alpha * 1.05f), ribNormal);
    }

    private static void emitRibbonLayer(BufferBuilder b, SlashArc s, int segs, double sweepTail, double sweepHead,
            double totalArc, Vec3d fwd, Vec3d sideAxis, double rIn, double rOut, double normalOff,
            float r, float g, float bl, float a, Vec3d nrm) {
        double ox = s.x + nrm.x * normalOff;
        double oy = s.y + nrm.y * normalOff;
        double oz = s.z + nrm.z * normalOff;
        for (int i = 0; i < segs; ++i) {
            float u0 = (float) i / (float) segs;
            float u1 = (float) (i + 1) / (float) segs;
            double f0 = sweepTail + (sweepHead - sweepTail) * u0;
            double f1 = sweepTail + (sweepHead - sweepTail) * u1;
            double a0 = -totalArc * 0.5 + totalArc * f0;
            double a1 = -totalArc * 0.5 + totalArc * f1;

            Vec3d d0 = fwd.scale(Math.cos(a0)).add(sideAxis.scale(Math.sin(a0)));
            Vec3d d1 = fwd.scale(Math.cos(a1)).add(sideAxis.scale(Math.sin(a1)));

            b.pos(ox + d0.x * rIn, oy + d0.y * rIn, oz + d0.z * rIn).tex(u0, 0.0).color(r, g, bl, a * 0.85f).endVertex();
            b.pos(ox + d1.x * rIn, oy + d1.y * rIn, oz + d1.z * rIn).tex(u1, 0.0).color(r, g, bl, a * 0.85f).endVertex();
            b.pos(ox + d1.x * rOut, oy + d1.y * rOut, oz + d1.z * rOut).tex(u1, 1.0).color(r, g, bl, a).endVertex();
            b.pos(ox + d0.x * rOut, oy + d0.y * rOut, oz + d0.z * rOut).tex(u0, 1.0).color(r, g, bl, a).endVertex();
        }
    }

    private static void renderDimensionalCuts(BufferBuilder b, SlashArc s, double u, float alpha, float[] cr, float[] mn, float q) {
        int cuts = Math.max(4, Math.round(6 * q));
        Vec3d fwd = Vec3d.fromPitchYaw(0.0f, s.yawDeg);
        Vec3d right = new Vec3d(-fwd.z, 0.0, fwd.x);
        Vec3d up = new Vec3d(0.0, 1.0, 0.0);
        Vec3d center = new Vec3d(s.x, s.y + 0.15, s.z).add(fwd.scale(s.radius * 0.52));
        long seed = Double.doubleToLongBits(s.x) ^ (Double.doubleToLongBits(s.z) * 31L) ^ Float.floatToIntBits(s.yawDeg);
        Random r = new Random(seed);
        double sphereR = s.radius * 0.95;

        for (int i = 0; i < cuts; ++i) {
            double delay = i * 0.055;
            double cu = Math.max(0.0, (u - delay) / Math.max(0.25, 1.0 - delay));
            if (cu <= 0.01 || cu >= 1.0) {
                r.nextDouble(); r.nextDouble(); r.nextDouble(); r.nextDouble(); r.nextDouble();
                continue;
            }
            float flash = (float) (Math.sin(Math.min(1.0, cu * 4.5) * Math.PI * 0.5) * Math.pow(1.0 - cu, 1.25));
            double ox = (r.nextDouble() - 0.5) * sphereR * 0.9;
            double oy = (r.nextDouble() - 0.45) * sphereR * 0.55;
            double oz = (r.nextDouble() - 0.35) * sphereR * 0.7;
            double ang1 = r.nextDouble() * Math.PI * 2.0;
            double ang2 = (r.nextDouble() - 0.5) * Math.PI * 0.85;

            Vec3d p = center.add(right.scale(ox)).add(up.scale(oy)).add(fwd.scale(oz));
            Vec3d dir = right.scale(Math.cos(ang1)).add(up.scale(Math.sin(ang1) * Math.cos(ang2))).add(fwd.scale(Math.sin(ang2))).normalize();
            Vec3d perp = dir.crossProduct(Math.abs(dir.y) > 0.85 ? fwd : up).normalize();
            double halfLen = sphereR * (0.42 + 0.25 * Math.min(1.0, cu * 3.5));
            double halfW = 0.095 * (1.0 - cu * 0.55);

            Vec3d p0 = p.subtract(dir.scale(halfLen));
            Vec3d p1 = p.add(dir.scale(halfLen));
            // Outer element glow cut
            b.pos(p0.x - perp.x * halfW, p0.y - perp.y * halfW, p0.z - perp.z * halfW).tex(0.0, 0.0).color(mn[0], mn[1], mn[2], flash * 0.85f).endVertex();
            b.pos(p1.x - perp.x * halfW, p1.y - perp.y * halfW, p1.z - perp.z * halfW).tex(1.0, 0.0).color(mn[0], mn[1], mn[2], flash * 0.85f).endVertex();
            b.pos(p1.x + perp.x * halfW, p1.y + perp.y * halfW, p1.z + perp.z * halfW).tex(1.0, 1.0).color(cr[0], cr[1], cr[2], flash).endVertex();
            b.pos(p0.x + perp.x * halfW, p0.y + perp.y * halfW, p0.z + perp.z * halfW).tex(0.0, 1.0).color(cr[0], cr[1], cr[2], flash).endVertex();
            // White-hot center filament
            double cw = halfW * 0.36;
            b.pos(p0.x - perp.x * cw, p0.y - perp.y * cw, p0.z - perp.z * cw).tex(0.2, 0.4).color(1.0f, 1.0f, 1.0f, flash).endVertex();
            b.pos(p1.x - perp.x * cw, p1.y - perp.y * cw, p1.z - perp.z * cw).tex(0.8, 0.4).color(1.0f, 1.0f, 1.0f, flash).endVertex();
            b.pos(p1.x + perp.x * cw, p1.y + perp.y * cw, p1.z + perp.z * cw).tex(0.8, 0.9).color(1.0f, 1.0f, 1.0f, flash).endVertex();
            b.pos(p0.x + perp.x * cw, p0.y + perp.y * cw, p0.z + perp.z * cw).tex(0.2, 0.9).color(1.0f, 1.0f, 1.0f, flash).endVertex();
        }
    }

    private static void renderThrustCone(BufferBuilder b, SlashArc s, double u, float alpha, float[] cr, float[] mn, float q) {
        Vec3d fwd = Vec3d.fromPitchYaw(0.0f, s.yawDeg);
        Vec3d right = new Vec3d(-fwd.z, 0.0, fwd.x);
        Vec3d up = new Vec3d(0.0, 1.0, 0.0);
        double len = s.radius * (0.72 + 0.55 * Math.min(1.0, u * 2.2));
        double w = 0.52 * (1.0 - u * 0.45);
        int fins = Math.max(3, Math.round(4 * q));
        Vec3d p0 = new Vec3d(s.x, s.y, s.z).add(fwd.scale(0.2));
        Vec3d tip = new Vec3d(s.x, s.y, s.z).add(fwd.scale(len));
        for (int f = 0; f < fins; ++f) {
            double ang = f * Math.PI / fins + u * 2.2;
            Vec3d perp = right.scale(Math.cos(ang)).add(up.scale(Math.sin(ang))).scale(w);
            b.pos(p0.x - perp.x, p0.y - perp.y, p0.z - perp.z).tex(0.0, 0.0).color(mn[0], mn[1], mn[2], alpha * 0.85f).endVertex();
            b.pos(tip.x - perp.x * 0.4, tip.y - perp.y * 0.4, tip.z - perp.z * 0.4).tex(1.0, 0.0).color(cr[0], cr[1], cr[2], alpha).endVertex();
            b.pos(tip.x + perp.x * 0.4, tip.y + perp.y * 0.4, tip.z + perp.z * 0.4).tex(1.0, 1.0).color(cr[0], cr[1], cr[2], alpha).endVertex();
            b.pos(p0.x + perp.x, p0.y + perp.y, p0.z + perp.z).tex(0.0, 1.0).color(mn[0], mn[1], mn[2], alpha * 0.85f).endVertex();
        }
    }

    @SubscribeEvent
    public void onOverlayPost(RenderGameOverlayEvent.Post e) {
        if (fpSlashLeft <= 0 || e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || FxCine.off || WeaponUltCine.isCutsceneActive() || DebugToggles.noFx) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.thirdPersonView != 0) {
            return;
        }
        float u = (float) (fpSlashDur - fpSlashLeft + e.getPartialTicks()) / (float) Math.max(1, fpSlashDur);
        if (u < 0.0f || u >= 1.0f) {
            return;
        }
        float alpha = (float) (Math.sin(u * Math.PI) * 0.55);
        if (alpha <= 0.02f) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        double sw = sr.getScaledWidth_double();
        double sh = sr.getScaledHeight_double();
        float[] cr = FxClient.core(fpSlashEl);
        float[] mn = FxClient.main(fpSlashEl);

        GlStateManager.pushMatrix();
        GlStateManager.translate(sw * 0.5, sh * 0.5, 0.0);
        GlStateManager.rotate(fpSlashAngle * fpSlashDir, 0.0f, 0.0f, 1.0f);
        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(SLASH_TEX);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 1);

        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        int segs = 16;
        double rx = sw * 0.40;
        double ry = sh * 0.18;
        double head = Math.min(1.0, u * 1.85);
        double tail = Math.max(0.0, u * 1.1 - 0.14);
        for (int i = 0; i < segs; ++i) {
            float tu0 = (float) i / (float) segs;
            float tu1 = (float) (i + 1) / (float) segs;
            double f0 = tail + (head - tail) * tu0;
            double f1 = tail + (head - tail) * tu1;
            double a0 = (-1.15 + 2.30 * f0) * fpSlashDir;
            double a1 = (-1.15 + 2.30 * f1) * fpSlashDir;
            double x0 = Math.sin(a0) * rx, y0 = -Math.cos(a0) * ry + sh * 0.12;
            double x1 = Math.sin(a1) * rx, y1 = -Math.cos(a1) * ry + sh * 0.12;
            b.pos(x0, y0 - 28.0, 0.0).tex(tu0, 0.0).color(mn[0], mn[1], mn[2], alpha * 0.88f).endVertex();
            b.pos(x1, y1 - 28.0, 0.0).tex(tu1, 0.0).color(mn[0], mn[1], mn[2], alpha * 0.88f).endVertex();
            b.pos(x1, y1 + 12.0, 0.0).tex(tu1, 1.0).color(cr[0], cr[1], cr[2], alpha).endVertex();
            b.pos(x0, y0 + 12.0, 0.0).tex(tu0, 1.0).color(cr[0], cr[1], cr[2], alpha).endVertex();

            b.pos(x0, y0 - 8.0, 0.0).tex(tu0, 0.25).color(0.85f + 0.15f * cr[0], 0.85f + 0.15f * cr[1], 0.85f + 0.15f * cr[2], alpha).endVertex();
            b.pos(x1, y1 - 8.0, 0.0).tex(tu1, 0.25).color(0.85f + 0.15f * cr[0], 0.85f + 0.15f * cr[1], 0.85f + 0.15f * cr[2], alpha).endVertex();
            b.pos(x1, y1 + 6.0, 0.0).tex(tu1, 0.95).color(1.0f, 1.0f, 1.0f, alpha).endVertex();
            b.pos(x0, y0 + 6.0, 0.0).tex(tu0, 0.95).color(1.0f, 1.0f, 1.0f, alpha).endVertex();
        }
        tes.draw();

        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }
}
