package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * 3D Boss Phase II Awakening Aura Layer:
 * Renders a counter-rotating dual arcane halo behind the boss + 4 rising translucent energy ribbons
 * in the boss's signature elemental palette whenever the boss enters Phase 2 (<= 50% HP).
 */
@SideOnly(Side.CLIENT)
public class LayerBossAwakening<T extends EntityLiving> implements LayerRenderer<T> {
    private static final ResourceLocation TEX_RUNES = new ResourceLocation("undyingarcana", "textures/fx/domain_circle_runes.png");
    private static final ResourceLocation TEX_SIGIL = new ResourceLocation("undyingarcana", "textures/fx/circle_b.png");
    private final float r, g, b;

    public LayerBossAwakening(String boss) {
        float[] col = colorFor(boss);
        this.r = col[0];
        this.g = col[1];
        this.b = col[2];
    }

    private static float[] colorFor(String boss) {
        if ("infernal_brute".equals(boss)) return new float[]{1.00f, 0.45f, 0.12f};
        if ("frost_lich".equals(boss)) return new float[]{0.38f, 0.90f, 1.00f};
        if ("thunder_warden".equals(boss)) return new float[]{0.42f, 0.78f, 1.00f};
        if ("plague_mother".equals(boss)) return new float[]{0.32f, 0.95f, 0.36f};
        if ("crimson_matriarch".equals(boss)) return new float[]{0.98f, 0.15f, 0.24f};
        if ("gale_sovereign".equals(boss)) return new float[]{0.56f, 0.98f, 0.84f};
        if ("fallen_seraph".equals(boss)) return new float[]{1.00f, 0.86f, 0.35f};
        if ("astral_calamity".equals(boss)) return new float[]{0.96f, 0.68f, 1.00f};
        if ("void_stalker".equals(boss) || "mirror_lich".equals(boss)) return new float[]{0.76f, 0.34f, 1.00f};
        if ("bone_colossus".equals(boss)) return new float[]{0.92f, 0.85f, 0.68f};
        return new float[]{0.86f, 0.42f, 0.96f}; // undying_king / zombie_warlord
    }

    private static boolean isAwakened(EntityLiving e) {
        if (e.isDead || e.deathTime > 0) {
            return false;
        }
        if (e instanceof EntityLSBoss) {
            return ((EntityLSBoss) e).phaseSynced() >= 2;
        }
        if (e instanceof EntityZombieWarlord) {
            return e.getHealth() <= e.getMaxHealth() * 0.5f;
        }
        return false;
    }

    @Override
    public void doRenderLayer(T entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                              float netHeadYaw, float headPitch, float scale) {
        if (DebugToggles.noFx || !ClientSettings.bossPhaseAura || !isAwakened(entity)) {
            return;
        }
        float pulse = 0.78f + 0.22f * MathHelper.sin(ageInTicks * 0.14f);

        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        float prevBx = OpenGlHelper.lastBrightnessX;
        float prevBy = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);

        // 1. Dual counter-rotating arcane halo floating behind upper back (in entity model space: +Y is down, +Z is back)
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0f, 0.28f, 0.48f);

        // Outer rune halo (clockwise)
        GlStateManager.pushMatrix();
        GlStateManager.rotate(ageInTicks * 2.1f, 0.0f, 0.0f, 1.0f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEX_RUNES);
        drawTexturedQuad(0.95f * (0.96f + 0.05f * pulse), this.r, this.g, this.b, 0.56f * pulse);
        GlStateManager.popMatrix();

        // Inner geometric sigil halo (counter-clockwise, slightly closer to back)
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0f, 0.0f, -0.06f);
        GlStateManager.rotate(-ageInTicks * 3.4f, 0.0f, 0.0f, 1.0f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEX_SIGIL);
        drawTexturedQuad(0.62f, Math.min(1.0f, this.r + 0.22f), Math.min(1.0f, this.g + 0.22f), Math.min(1.0f, this.b + 0.22f), 0.48f * pulse);
        GlStateManager.popMatrix();
        GlStateManager.popMatrix();

        // 2. Four rising 3D spiraling energy ribbons orbiting the boss body
        GlStateManager.disableTexture2D();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();
        for (int i = 0; i < 4; ++i) {
            float baseAng = (float) (i * Math.PI * 0.5) + ageInTicks * 0.065f;
            float phaseOff = (ageInTicks * 0.04f + i * 0.25f) % 1.0f;
            bb.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            int segs = 10;
            for (int s = 0; s <= segs; ++s) {
                float u = (float) s / (float) segs;
                float y = 1.45f - u * 1.85f; // rises from feet (+1.45) to above shoulders (-0.40) in model Y-down coords
                float rad = 0.62f + 0.14f * MathHelper.sin(u * (float) Math.PI + phaseOff * 6.283f);
                float ang = baseAng + u * 1.45f;
                float cx = MathHelper.cos(ang) * rad;
                float cz = MathHelper.sin(ang) * rad;
                float w = 0.055f * MathHelper.sin(u * (float) Math.PI);
                float nx = -MathHelper.sin(ang) * w;
                float nz = MathHelper.cos(ang) * w;
                float a = 0.38f * MathHelper.sin(u * (float) Math.PI) * pulse;
                bb.pos(cx - nx, y, cz - nz).color(this.r, this.g, this.b, a).endVertex();
                bb.pos(cx + nx, y, cz + nz).color(Math.min(1.0f, this.r + 0.25f), Math.min(1.0f, this.g + 0.25f), Math.min(1.0f, this.b + 0.25f), a * 0.85f).endVertex();
            }
            tess.draw();
        }
        GlStateManager.enableTexture2D();

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, prevBx, prevBy);
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static void drawTexturedQuad(float half, float r, float g, float b, float a) {
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        bb.pos(-half, -half, 0.0).tex(0.0, 0.0).color(r, g, b, a).endVertex();
        bb.pos(-half,  half, 0.0).tex(0.0, 1.0).color(r, g, b, a).endVertex();
        bb.pos( half,  half, 0.0).tex(1.0, 1.0).color(r, g, b, a).endVertex();
        bb.pos( half, -half, 0.0).tex(1.0, 0.0).color(r, g, b, a).endVertex();
        tess.draw();
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
