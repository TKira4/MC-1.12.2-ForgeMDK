/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.ModelUAZombie;
import com.imba.undyingarcana.ZType;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class RenderUAZombie
extends RenderLiving<EntityUAZombie> {
    private static final ZType[] TYPES = ZType.values();
    private final ModelUAZombie[] models = new ModelUAZombie[TYPES.length];
    private final ResourceLocation[] textures = new ResourceLocation[TYPES.length];

    public RenderUAZombie(RenderManager manager) {
        super(manager, new ModelUAZombie(0), 0.5f);
        this.addLayer(new GeoModel.GlowLayer(this));
        for (ZType t : TYPES) {
            this.models[t.ordinal()] = new ModelUAZombie(t.ordinal());
            this.textures[t.ordinal()] = new ResourceLocation("undyingarcana", "textures/entity/zombie/" + t.id() + ".png");
        }
    }

    @Override
    public void doRender(EntityUAZombie e, double x, double y, double z, float yaw, float partialTicks) {
        ZType t = e.type();
        this.mainModel = this.models[t.ordinal()];
        this.shadowSize = 0.5f * t.scale;
        super.doRender(e, x, y, z, yaw, partialTicks);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Override
    protected void preRenderCallback(EntityUAZombie e, float partialTicks) {
        float s = e.type().scale * Affixes.renderScale(e.affixes());
        GlStateManager.scale((float)s, (float)s, (float)s);
        MobAnimClient.applyRoot(e, partialTicks);
        int tint = BiomeZombies.TINT[e.variant()];
        if (tint != 0xFFFFFF) {
            GlStateManager.color((tint >> 16 & 0xFF) / 255.0f, (tint >> 8 & 0xFF) / 255.0f, (tint & 0xFF) / 255.0f, 1.0f);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityUAZombie e) {
        if (GeoModel.rigOf(this.models[e.type().ordinal()]) != null) {
            return GeoModel.rigOf(this.models[e.type().ordinal()]).texture;
        }
        return this.textures[e.type().ordinal()];
    }
}

