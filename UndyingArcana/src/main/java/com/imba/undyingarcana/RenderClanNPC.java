package com.imba.undyingarcana;

import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Clan NPCs: a player model, told apart by their gear. */
@SideOnly(value = Side.CLIENT)
public class RenderClanNPC extends RenderBiped<EntityClanNPC> {
    private static final ResourceLocation SKIN = new ResourceLocation("minecraft", "textures/entity/steve.png");

    public RenderClanNPC(RenderManager m) {
        super(m, new ModelPlayer(0.0f, false), 0.5f);
        this.addLayer(new LayerBipedArmor(this));
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityClanNPC e) {
        return SKIN;
    }
}
