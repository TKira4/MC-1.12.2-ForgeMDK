package com.imba.undyingarcana;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelHorse;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Client renderers for the 3 v0.30.0 Arcane Companions:
 * - SteedRenderer: translucent spectral ModelHorse
 * - WispRenderer: luminous rotating 3D celestial starlight crystal & orbital rings
 * - HoundRenderer: custom sculpted Shadow Direwolf ModelBase
 */
@SideOnly(Side.CLIENT)
public final class RenderCompanions {
    private static final ResourceLocation TEX_STEED = new ResourceLocation("undyingarcana", "textures/entity/spectral_steed.png");
    private static final ResourceLocation TEX_HOUND = new ResourceLocation("undyingarcana", "textures/entity/shadow_hound.png");

    private RenderCompanions() {
    }

    // ==================== 1. Spectral Steed ====================
    public static final class SteedRenderer extends RenderLiving<ArcaneCompanions.EntitySpectralSteed> {
        public SteedRenderer(RenderManager mgr) {
            super(mgr, new ModelHorse(), 0.65f);
        }

        @Override
        protected ResourceLocation getEntityTexture(ArcaneCompanions.EntitySpectralSteed entity) {
            return TEX_STEED;
        }

        @Override
        public void doRender(ArcaneCompanions.EntitySpectralSteed entity, double x, double y, double z, float entityYaw, float partialTicks) {
            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(0.76f, 0.90f, 1.0f, 0.84f);
            super.doRender(entity, x, y, z, entityYaw, partialTicks);
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }
    }

    // ==================== 2. Arcane Wisp Familiar ====================
    public static final class WispRenderer extends Render<ArcaneCompanions.EntityArcaneWisp> {
        public WispRenderer(RenderManager mgr) {
            super(mgr);
            this.shadowSize = 0.0f;
        }

        @Override
        protected ResourceLocation getEntityTexture(ArcaneCompanions.EntityArcaneWisp entity) {
            return null;
        }

        @Override
        public void doRender(ArcaneCompanions.EntityArcaneWisp entity, double x, double y, double z, float entityYaw, float partialTicks) {
            float t = entity.ticksExisted + partialTicks;
            float bob = MathHelper.sin(t * 0.14f) * 0.06f;

            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y + 0.25 + bob, z);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            GlStateManager.depthMask(false);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);

            // Inner radiant gold-white star octahedron
            GlStateManager.pushMatrix();
            GlStateManager.rotate(t * 4.2f, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(t * 2.1f, 1.0f, 0.0f, 1.0f);
            drawOctahedron(0.14f, 1.0f, 0.96f, 0.78f, 0.95f);
            GlStateManager.popMatrix();

            // Outer celestial cyan-violet shell
            GlStateManager.pushMatrix();
            GlStateManager.rotate(-t * 2.6f, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(35.0f, 1.0f, 0.0f, 0.0f);
            drawOctahedron(0.24f, 0.45f, 0.85f, 1.0f, 0.42f);
            GlStateManager.popMatrix();

            // Two crossed luminous orbital halo rings
            GlStateManager.pushMatrix();
            GlStateManager.rotate(t * 3.5f, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(55.0f, 1.0f, 0.0f, 0.0f);
            drawRing(0.32f, 0.36f, 0.95f, 0.82f, 0.35f, 0.65f);
            GlStateManager.popMatrix();

            GlStateManager.pushMatrix();
            GlStateManager.rotate(-t * 2.8f, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(-50.0f, 0.0f, 0.0f, 1.0f);
            drawRing(0.28f, 0.31f, 0.62f, 0.45f, 1.0f, 0.55f);
            GlStateManager.popMatrix();

            GlStateManager.depthMask(true);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.popMatrix();
        }

        private static void drawOctahedron(float s, float r, float g, float b, float a) {
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
            float[][] ring = {{s, 0, 0}, {0, 0, s}, {-s, 0, 0}, {0, 0, -s}};
            for (int i = 0; i < 4; ++i) {
                float[] p1 = ring[i];
                float[] p2 = ring[(i + 1) & 3];
                buf.pos(0, s * 1.25f, 0).color(r, g, b, a).endVertex();
                buf.pos(p1[0], p1[1], p1[2]).color(r, g, b, a * 0.85f).endVertex();
                buf.pos(p2[0], p2[1], p2[2]).color(r, g, b, a * 0.85f).endVertex();

                buf.pos(0, -s * 1.25f, 0).color(r, g, b, a).endVertex();
                buf.pos(p2[0], p2[1], p2[2]).color(r, g, b, a * 0.85f).endVertex();
                buf.pos(p1[0], p1[1], p1[2]).color(r, g, b, a * 0.85f).endVertex();
            }
            tess.draw();
        }

        private static void drawRing(float rIn, float rOut, float r, float g, float b, float a) {
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
            int segs = 24;
            for (int i = 0; i <= segs; ++i) {
                double ang = (Math.PI * 2.0 * i) / segs;
                float cx = (float) Math.cos(ang);
                float cz = (float) Math.sin(ang);
                buf.pos(cx * rIn, 0.0, cz * rIn).color(r, g, b, a).endVertex();
                buf.pos(cx * rOut, 0.0, cz * rOut).color(r, g, b, a * 0.6f).endVertex();
            }
            tess.draw();
        }
    }

    // ==================== 3. Shadow Hound ====================
    public static final class HoundRenderer extends RenderLiving<ArcaneCompanions.EntityShadowHound> {
        public HoundRenderer(RenderManager mgr) {
            super(mgr, new ModelShadowHound(), 0.55f);
        }

        @Override
        protected ResourceLocation getEntityTexture(ArcaneCompanions.EntityShadowHound entity) {
            return TEX_HOUND;
        }

        @Override
        protected void preRenderCallback(ArcaneCompanions.EntityShadowHound entity, float partialTickTime) {
            GlStateManager.scale(1.18f, 1.18f, 1.18f);
        }
    }

    private static final class ModelShadowHound extends ModelBase {
        private final ModelRenderer head;
        private final ModelRenderer mane;
        private final ModelRenderer body;
        private final ModelRenderer legFL;
        private final ModelRenderer legFR;
        private final ModelRenderer legBL;
        private final ModelRenderer legBR;
        private final ModelRenderer tail;

        ModelShadowHound() {
            this.textureWidth = 64;
            this.textureHeight = 32;

            this.head = new ModelRenderer(this, 0, 0);
            this.head.addBox(-3.0f, -3.0f, -2.0f, 6, 6, 4);
            this.head.setRotationPoint(0.0f, 13.5f, -7.0f);
            this.head.setTextureOffset(16, 14).addBox(-3.0f, -5.0f, 0.0f, 2, 2, 1); // right ear
            this.head.setTextureOffset(16, 14).addBox(1.0f, -5.0f, 0.0f, 2, 2, 1);  // left ear
            this.head.setTextureOffset(0, 10).addBox(-1.5f, 0.0f, -5.0f, 3, 3, 4); // snout

            this.mane = new ModelRenderer(this, 21, 0);
            this.mane.addBox(-4.0f, -3.0f, -3.0f, 8, 6, 7);
            this.mane.setRotationPoint(0.0f, 14.0f, -3.0f);

            this.body = new ModelRenderer(this, 18, 14);
            this.body.addBox(-3.0f, -2.0f, -3.0f, 6, 9, 6);
            this.body.setRotationPoint(0.0f, 14.0f, 2.0f);

            this.legBL = new ModelRenderer(this, 0, 18);
            this.legBL.addBox(-1.0f, 0.0f, -1.0f, 2, 8, 2);
            this.legBL.setRotationPoint(-1.8f, 16.0f, 7.0f);

            this.legBR = new ModelRenderer(this, 0, 18);
            this.legBR.addBox(-1.0f, 0.0f, -1.0f, 2, 8, 2);
            this.legBR.setRotationPoint(1.8f, 16.0f, 7.0f);

            this.legFL = new ModelRenderer(this, 0, 18);
            this.legFL.addBox(-1.0f, 0.0f, -1.0f, 2, 8, 2);
            this.legFL.setRotationPoint(-1.8f, 16.0f, -4.0f);

            this.legFR = new ModelRenderer(this, 0, 18);
            this.legFR.addBox(-1.0f, 0.0f, -1.0f, 2, 8, 2);
            this.legFR.setRotationPoint(1.8f, 16.0f, -4.0f);

            this.tail = new ModelRenderer(this, 9, 18);
            this.tail.addBox(-1.0f, 0.0f, -1.0f, 2, 8, 2);
            this.tail.setRotationPoint(0.0f, 12.0f, 8.0f);
        }

        @Override
        public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
            this.head.render(scale);
            this.body.render(scale);
            this.mane.render(scale);
            this.legBL.render(scale);
            this.legBR.render(scale);
            this.legFL.render(scale);
            this.legFR.render(scale);
            this.tail.render(scale);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
            this.head.rotateAngleX = headPitch * 0.017453292f;
            this.head.rotateAngleY = netHeadYaw * 0.017453292f;
            this.body.rotateAngleX = (float) (Math.PI / 2.0);
            this.mane.rotateAngleX = (float) (Math.PI / 2.0);
            this.legBL.rotateAngleX = MathHelper.cos(limbSwing * 0.6662f) * 1.4f * limbSwingAmount;
            this.legBR.rotateAngleX = MathHelper.cos(limbSwing * 0.6662f + (float) Math.PI) * 1.4f * limbSwingAmount;
            this.legFL.rotateAngleX = MathHelper.cos(limbSwing * 0.6662f + (float) Math.PI) * 1.4f * limbSwingAmount;
            this.legFR.rotateAngleX = MathHelper.cos(limbSwing * 0.6662f) * 1.4f * limbSwingAmount;
            this.tail.rotateAngleX = 1.05f + MathHelper.sin(ageInTicks * 0.22f) * 0.14f;
            this.tail.rotateAngleZ = MathHelper.cos(ageInTicks * 0.25f) * 0.12f;
        }
    }
}
