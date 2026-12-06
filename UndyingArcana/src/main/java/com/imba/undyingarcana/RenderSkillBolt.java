/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.FxClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class RenderSkillBolt
extends Render<EntitySkillBolt> {
    private static final ResourceLocation ARROW = new ResourceLocation("textures/entity/projectiles/arrow.png");

    public RenderSkillBolt(RenderManager m) {
        super(m);
    }

    @Override
    public void doRender(EntitySkillBolt e, double x, double y, double z, float yaw, float pt) {
        if (e.isInvisible()) {
            return;
        }
        if (e.look() == 4 || e.look() == 5) {
            this.renderItem(e, x, y, z, pt);
            return;
        }
        if (e.look() != 3) {
            return;
        }
        double mx = e.motionX;
        double my = e.motionY;
        double mz = e.motionZ;
        double hor = Math.sqrt(mx * mx + mz * mz);
        double speed = Math.sqrt(hor * hor + my * my);
        if (speed < 0.001) {
            return;
        }
        float ry = (float)(Math.atan2(mx, mz) * 180.0 / Math.PI);
        float rp = (float)(Math.atan2(my, hor) * 180.0 / Math.PI);
        float scale = Math.max(1.0f, e.size() / 0.3f) * 1.25f;
        int el = e.element();
        GlStateManager.pushMatrix();
        GlStateManager.translate((double)x, (double)y, (double)z);
        GlStateManager.rotate((float)(ry - 90.0f), (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)rp, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.scale((float)scale, (float)scale, (float)scale);
        GlStateManager.disableLighting();
        float lx = OpenGlHelper.lastBrightnessX;
        float ly = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords((int)OpenGlHelper.lightmapTexUnit, (float)240.0f, (float)240.0f);
        this.drawArrow();
        this.drawStreak(el, Math.min(4.0, 1.2 + speed * 0.9) / (double)scale);
        OpenGlHelper.setLightmapTextureCoords((int)OpenGlHelper.lightmapTexUnit, (float)lx, (float)ly);
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private void renderItem(EntitySkillBolt e, double x, double y, double z, float pt) {
        ItemStack s = e.item();
        if (s.isEmpty()) {
            return;
        }
        double mx = e.motionX;
        double mz = e.motionZ;
        float ry = (float)(Math.atan2(mx, mz) * 180.0 / Math.PI);
        float spin = ((float)e.ticksExisted + pt) * 40.0f;
        float scale = Math.max(1.0f, e.size() / 0.4f) * 0.9f;
        GlStateManager.pushMatrix();
        GlStateManager.translate((double)x, (double)(y + 0.1), (double)z);
        GlStateManager.rotate((float)ry, (float)0.0f, (float)1.0f, (float)0.0f);
        if (e.look() == 5) {
            GlStateManager.rotate((float)90.0f, (float)1.0f, (float)0.0f, (float)0.0f);
            GlStateManager.rotate((float)spin, (float)0.0f, (float)0.0f, (float)1.0f);
        } else {
            GlStateManager.rotate((float)(-spin), (float)1.0f, (float)0.0f, (float)0.0f);
        }
        GlStateManager.scale((float)scale, (float)scale, (float)scale);
        GlStateManager.enableRescaleNormal();
        float lx = OpenGlHelper.lastBrightnessX;
        float ly = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords((int)OpenGlHelper.lightmapTexUnit, (float)240.0f, (float)240.0f);
        this.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        Minecraft.getMinecraft().getRenderItem().renderItem(s, ItemCameraTransforms.TransformType.FIXED);
        OpenGlHelper.setLightmapTextureCoords((int)OpenGlHelper.lightmapTexUnit, (float)lx, (float)ly);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    private void drawArrow() {
        this.bindTexture(ARROW);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();
        GlStateManager.rotate((float)45.0f, (float)1.0f, (float)0.0f, (float)0.0f);
        float k = 0.05625f;
        GlStateManager.scale((float)k, (float)k, (float)k);
        GlStateManager.translate((float)-4.0f, (float)0.0f, (float)0.0f);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        float u0 = 0.0f;
        float u1 = 0.5f;
        float v0 = 0.0f;
        float v1 = 0.15625f;
        float fu0 = 0.0f;
        float fu1 = 0.15625f;
        float fv0 = 0.15625f;
        float fv1 = 0.3125f;
        b.begin(7, DefaultVertexFormats.POSITION_TEX);
        b.pos(-7.0, -2.0, -2.0).tex(fu0, fv0).endVertex();
        b.pos(-7.0, -2.0, 2.0).tex(fu1, fv0).endVertex();
        b.pos(-7.0, 2.0, 2.0).tex(fu1, fv1).endVertex();
        b.pos(-7.0, 2.0, -2.0).tex(fu0, fv1).endVertex();
        b.pos(-7.0, 2.0, -2.0).tex(fu0, fv0).endVertex();
        b.pos(-7.0, 2.0, 2.0).tex(fu1, fv0).endVertex();
        b.pos(-7.0, -2.0, 2.0).tex(fu1, fv1).endVertex();
        b.pos(-7.0, -2.0, -2.0).tex(fu0, fv1).endVertex();
        t.draw();
        for (int j = 0; j < 4; ++j) {
            GlStateManager.rotate((float)90.0f, (float)1.0f, (float)0.0f, (float)0.0f);
            b.begin(7, DefaultVertexFormats.POSITION_TEX);
            b.pos(-8.0, -2.0, 0.0).tex(u0, v0).endVertex();
            b.pos(8.0, -2.0, 0.0).tex(u1, v0).endVertex();
            b.pos(8.0, 2.0, 0.0).tex(u1, v1).endVertex();
            b.pos(-8.0, 2.0, 0.0).tex(u0, v1).endVertex();
            t.draw();
        }
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
    }

    private void drawStreak(int el, double len) {
        float[] core = FxClient.palette(el, 0);
        float[] main = FxClient.palette(el, 1);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask((boolean)false);
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        double head = 0.2;
        double w = 0.16;
        double wc = 0.06;
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        for (int pass = 0; pass < 2; ++pass) {
            double ww = pass == 0 ? w : wc;
            float[] c = pass == 0 ? main : core;
            float a = pass == 0 ? 0.55f : 0.9f;
            b.pos(head, 0.0, -ww).color(c[0], c[1], c[2], a).endVertex();
            b.pos(head, 0.0, ww).color(c[0], c[1], c[2], a).endVertex();
            b.pos(-len, 0.0, ww * 0.2).color(c[0], c[1], c[2], 0.0f).endVertex();
            b.pos(-len, 0.0, -ww * 0.2).color(c[0], c[1], c[2], 0.0f).endVertex();
            b.pos(head, -ww, 0.0).color(c[0], c[1], c[2], a).endVertex();
            b.pos(head, ww, 0.0).color(c[0], c[1], c[2], a).endVertex();
            b.pos(-len, ww * 0.2, 0.0).color(c[0], c[1], c[2], 0.0f).endVertex();
            b.pos(-len, -ww * 0.2, 0.0).color(c[0], c[1], c[2], 0.0f).endVertex();
        }
        t.draw();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.depthMask((boolean)true);
        GlStateManager.blendFunc((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.resetColor();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySkillBolt e) {
        return ARROW;
    }
}

