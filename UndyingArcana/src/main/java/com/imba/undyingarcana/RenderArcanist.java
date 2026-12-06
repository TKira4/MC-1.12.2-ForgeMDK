/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityArcanist;
import com.imba.undyingarcana.SpellAnim;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class RenderArcanist
extends RenderBiped<EntityArcanist> {
    private static final String[] TEX = new String[]{"pyromancer", "cryomancer", "stormcaller", "hexer", "arcanist"};
    private final ResourceLocation[] textures = new ResourceLocation[TEX.length];

    public RenderArcanist(RenderManager manager) {
        super(manager, new Model(), 0.5f);
        for (int i = 0; i < TEX.length; ++i) {
            this.textures[i] = new ResourceLocation("undyingarcana", "textures/entity/mage/" + TEX[i] + ".png");
        }
    }

    @Override
    protected void preRenderCallback(EntityArcanist e, float partialTicks) {
        float s = e.adept() ? 1.12f : 1.0f;
        GlStateManager.scale((float)s, (float)s, (float)s);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityArcanist e) {
        return this.textures[Math.max(0, Math.min(TEX.length - 1, e.school()))];
    }

    static final class Model
    extends ModelBiped {
        Model() {
            super(0.0f, 0.0f, 64, 32);
        }

        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            super.setRotationAngles(limbSwing, limbAmount, age, yaw, pitch, scale, e);
            float w = MathHelper.sin((float)(age * 0.09f)) * 0.06f;
            this.bipedRightArm.rotateAngleX += -0.35f + w;
            this.bipedLeftArm.rotateAngleX += -0.25f - w;
            this.bipedRightArm.rotateAngleZ += 0.08f;
            this.bipedLeftArm.rotateAngleZ -= 0.08f;
            SpellAnim.apply(this, e, age);
        }
    }
}

