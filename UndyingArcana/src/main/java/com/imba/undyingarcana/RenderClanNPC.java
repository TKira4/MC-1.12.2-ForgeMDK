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
        this.addLayer(new GeoModel.GlowLayer(this));
    }

    private static final String[] GEO = {"npc/guard", "npc/archer", "npc/healer", "npc/smith", "npc/merchant", "npc/farmer", "npc/miner"};
    private final net.minecraft.client.model.ModelBase old = this.mainModel;

    /** 0.18: each NPC type has its own geo model, its trade's clothes (the steve body if the jar has none). */
    private net.minecraft.client.model.ModelBase modelFor(EntityClanNPC e) {
        return GeoHuman.of(GEO[Math.max(0, Math.min(GEO.length - 1, e.type()))], false, this.old);
    }

    @Override
    public void doRender(EntityClanNPC e, double x, double y, double z, float yaw, float pt) {
        this.mainModel = this.modelFor(e);
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityClanNPC e) {
        return GeoModel.texture(this.modelFor(e), SKIN);
    }
}
