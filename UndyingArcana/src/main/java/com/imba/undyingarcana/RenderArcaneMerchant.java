package com.imba.undyingarcana;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Renders the Traveling Arcane Merchant using the sculpted merchant geo model + emissive glow layer. */
@SideOnly(Side.CLIENT)
public class RenderArcaneMerchant extends RenderBiped<EntityArcaneMerchant> {
    private static final ResourceLocation FALLBACK = new ResourceLocation("undyingarcana", "textures/entity/mage/arcanist.png");
    private final ModelBase old = this.mainModel;

    public RenderArcaneMerchant(RenderManager m) {
        super(m, new ModelPlayer(0.0f, false), 0.5f);
        this.addLayer(new LayerBipedArmor(this));
        this.addLayer(new GeoModel.GlowLayer(this));
    }

    private ModelBase modelFor() {
        return GeoHuman.of("npc/merchant", false, this.old);
    }

    @Override
    public void doRender(EntityArcaneMerchant e, double x, double y, double z, float yaw, float pt) {
        this.mainModel = this.modelFor();
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    protected void preRenderCallback(EntityArcaneMerchant e, float partialTicks) {
        GlStateManager.scale(1.04f, 1.04f, 1.04f);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityArcaneMerchant e) {
        return GeoModel.texture(this.modelFor(), FALLBACK);
    }
}
