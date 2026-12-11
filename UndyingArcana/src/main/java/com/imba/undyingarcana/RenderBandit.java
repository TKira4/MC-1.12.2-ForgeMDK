package com.imba.undyingarcana;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Bandits and mercenaries: player model with their own skins. */
@SideOnly(value = Side.CLIENT)
public class RenderBandit<T extends EntityLiving> extends RenderBiped<T> {
    private static final ResourceLocation BANDIT = new ResourceLocation("undyingarcana", "textures/entity/human/bandit.png");
    private static final ResourceLocation CHIEF = new ResourceLocation("undyingarcana", "textures/entity/human/bandit_chief.png");
    private static final ResourceLocation MERC = new ResourceLocation("undyingarcana", "textures/entity/human/mercenary.png");

    public RenderBandit(RenderManager m) {
        super(m, new MobAnimClient.AnimPlayer(), 0.5f);
        this.addLayer(new LayerBipedArmor(this));
        this.addLayer(new GeoModel.GlowLayer(this));
    }

    private static final String[] GEO = {"human/bandit", "human/bandit_archer", "human/bandit_brute", "human/bandit_chief"};
    private final net.minecraft.client.model.ModelBase old = this.mainModel;

    /** 0.18: each bandit type and the mercenary has its own geo model (the old player body if the jar has none). */
    private net.minecraft.client.model.ModelBase modelFor(T e) {
        String id = e instanceof EntityMercenary ? "human/mercenary"
                : GEO[e instanceof EntityBandit ? Math.max(0, Math.min(GEO.length - 1, ((EntityBandit) e).type())) : 0];
        return GeoHuman.of(id, false, this.old);
    }

    @Override
    public void doRender(T e, double x, double y, double z, float yaw, float pt) {
        this.mainModel = this.modelFor(e);
        ModelBiped m = (ModelBiped) this.mainModel;
        boolean bow = e.getHeldItemMainhand().getItem() == Items.BOW;
        m.rightArmPose = bow && e instanceof EntityBandit && ((EntityBandit) e).aiming() ? ModelBiped.ArmPose.BOW_AND_ARROW
                : (e.getHeldItemMainhand().isEmpty() ? ModelBiped.ArmPose.EMPTY : ModelBiped.ArmPose.ITEM);
        m.leftArmPose = e.getHeldItemOffhand().isEmpty() ? ModelBiped.ArmPose.EMPTY : ModelBiped.ArmPose.ITEM;
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    protected void preRenderCallback(T e, float pt) {
        if (e instanceof EntityBandit) {
            float s = Affixes.renderScale(((EntityBandit) e).affixes());
            net.minecraft.client.renderer.GlStateManager.scale(s, s, s);
            MobAnimClient.applyRoot(e, pt);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(T e) {
        return GeoModel.texture(this.modelFor(e), this.oldTexture(e));
    }

    private ResourceLocation oldTexture(T e) {
        if (e instanceof EntityMercenary) {
            return MERC;
        }
        return e instanceof EntityBandit && ((EntityBandit) e).type() == EntityBandit.CHIEF ? CHIEF : BANDIT;
    }
}
