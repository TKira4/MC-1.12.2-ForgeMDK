package com.imba.undyingarcana;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelSilverfish;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderVex;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Faction mobs: player, bone, pig, spider or silverfish bodies, tinted and scaled per kind. */
@SideOnly(value = Side.CLIENT)
public class RenderFaction extends RenderLiving<EntityFaction> {
    private static final ResourceLocation CULT = new ResourceLocation("undyingarcana", "textures/entity/human/cultist.png");
    private static final ResourceLocation MAGE = new ResourceLocation("undyingarcana", "textures/entity/human/rogue_mage.png");
    private static final ResourceLocation SKELETON = new ResourceLocation("minecraft", "textures/entity/skeleton/skeleton.png");
    private static final ResourceLocation WITHER = new ResourceLocation("minecraft", "textures/entity/skeleton/wither_skeleton.png");
    private static final ResourceLocation PIG = new ResourceLocation("minecraft", "textures/entity/pig/pig.png");
    private static final ResourceLocation SPIDER = new ResourceLocation("minecraft", "textures/entity/spider/cave_spider.png");
    private static final ResourceLocation SILVERFISH = new ResourceLocation("minecraft", "textures/entity/silverfish.png");
    /** Base scale per kind (bosses multiply this). */
    private static final float[] SCALE = {1.0f, 1.0f, 1.0f, 1.0f, 1.2f, 1.6f, 1.15f, 1.0f, 2.2f};
    private static final int[] TINT = {0xFFFFFF, 0xD8B8FF, 0xFFFFFF, 0xE8E0D0, 0xFFFFFF, 0xC07468, 0x9AE080, 0xFFFFFF, 0xB8A088};

    private final ModelBiped human = new MobAnimClient.AnimPlayer();
    private final ModelBiped bone = new ModelBone();
    private final ModelBase pig = new MobAnimClient.AnimPig();
    private final ModelBase spider = new MobAnimClient.AnimSpider();
    private final ModelBase silverfish = new ModelSilverfish();
    /** 0.18 geo models per kind (the old body when the jar has none). */
    private final ModelBase[] geo = new ModelBase[EntityFaction.KINDS];

    public RenderFaction(RenderManager m) {
        super(m, new ModelPlayer(0.0f, false), 0.5f);
        this.addLayer(new BipedOnly(new LayerHeldItem(this)));
        this.addLayer(new BipedOnly(new LayerBipedArmor(this)));
        this.addLayer(new GeoModel.GlowLayer(this));
        String[] ids = {"human/cultist", "human/priest", "bone/legionary", "bone/bone_archer", "bone/bearer", "beast/boar",
                "beast/spider", "human/rogue_mage", "beast/burrower"};
        for (int k = 0; k < EntityFaction.KINDS; ++k) {
            ModelBase old = this.oldModel(k);
            if (old instanceof ModelBiped) {
                this.geo[k] = GeoHuman.of(ids[k], false, old);
            } else {
                GeoBeast b = new GeoBeast(ids[k], k == EntityFaction.BOAR ? GeoBeast.QUAD : (k == EntityFaction.SPIDER ? GeoBeast.SPIDER : GeoBeast.WORM));
                this.geo[k] = b.rig == null ? old : b;
            }
        }
    }

    private ModelBase model(int k) {
        return this.geo[k];
    }

    private ModelBase oldModel(int k) {
        switch (k) {
            case EntityFaction.LEGIONARY:
            case EntityFaction.BONE_ARCHER:
            case EntityFaction.BEARER:
                return this.bone;
            case EntityFaction.BOAR:
                return this.pig;
            case EntityFaction.SPIDER:
                return this.spider;
            case EntityFaction.BURROWER:
                return this.silverfish;
            default:
                return this.human;
        }
    }

    @Override
    public void doRender(EntityFaction e, double x, double y, double z, float yaw, float pt) {
        int k = e.kind();
        this.mainModel = this.model(k);
        if (this.mainModel instanceof ModelBiped) {
            ModelBiped b = (ModelBiped) this.mainModel;
            boolean bow = e.getHeldItemMainhand().getItem() == net.minecraft.init.Items.BOW;
            b.rightArmPose = bow && e.aiming() ? ModelBiped.ArmPose.BOW_AND_ARROW : (e.getHeldItemMainhand().isEmpty() ? ModelBiped.ArmPose.EMPTY : ModelBiped.ArmPose.ITEM);
            b.leftArmPose = e.getHeldItemOffhand().isEmpty() ? ModelBiped.ArmPose.EMPTY : ModelBiped.ArmPose.ITEM;
        }
        this.shadowSize = 0.5f * SCALE[k] * e.scale();
        super.doRender(e, x, y, z, yaw, pt);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Override
    protected void preRenderCallback(EntityFaction e, float pt) {
        float s = SCALE[e.kind()] * e.scale() * Affixes.renderScale(e.affixes());
        GlStateManager.scale(s, s, s);
        MobAnimClient.applyRoot(e, pt);
        // a geo model is painted in its own colours; the mage keeps its element's tint
        int t = GeoModel.rigOf(this.model(e.kind())) != null && e.kind() != EntityFaction.MAGE ? 0xFFFFFF : TINT[e.kind()];
        if (e.isBoss() && e.kind() == EntityFaction.BOAR) {
            t = 0x905048;
        }
        if (e.kind() == EntityFaction.MAGE) {
            t = EntityFaction.ELEMENT_RGB[e.element()] | 0x606060;
        }
        if (t != 0xFFFFFF) {
            GlStateManager.color((t >> 16 & 0xFF) / 255.0f, (t >> 8 & 0xFF) / 255.0f, (t & 0xFF) / 255.0f, 1.0f);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityFaction e) {
        return GeoModel.texture(this.model(e.kind()), this.oldTexture(e));
    }

    private ResourceLocation oldTexture(EntityFaction e) {
        switch (e.kind()) {
            case EntityFaction.LEGIONARY:
            case EntityFaction.BONE_ARCHER:
                return SKELETON;
            case EntityFaction.BEARER:
                return WITHER;
            case EntityFaction.BOAR:
                return PIG;
            case EntityFaction.SPIDER:
                return SPIDER;
            case EntityFaction.BURROWER:
                return SILVERFISH;
            case EntityFaction.MAGE:
                return MAGE;
            default:
                return CULT;
        }
    }

    /** Draws a layer only while the current body is a biped (held items, armor). */
    static final class BipedOnly implements LayerRenderer<EntityLivingBase> {
        private final LayerRenderer<EntityLivingBase> inner;

        @SuppressWarnings("unchecked")
        BipedOnly(LayerRenderer<?> inner) {
            this.inner = (LayerRenderer<EntityLivingBase>) inner;
        }

        @Override
        public void doRenderLayer(EntityLivingBase e, float a, float b, float c, float d, float f, float g, float h) {
            if (e instanceof EntityFaction) {
                int k = ((EntityFaction) e).kind();
                if (k == EntityFaction.BOAR || k == EntityFaction.SPIDER || k == EntityFaction.BURROWER) {
                    return;
                }
            }
            this.inner.doRenderLayer(e, a, b, c, d, f, g, h);
        }

        @Override
        public boolean shouldCombineTextures() {
            return this.inner.shouldCombineTextures();
        }
    }

    /** Skeleton-shaped biped (thin limbs) without the vanilla skeleton's entity casts. */
    static final class ModelBone extends ModelBiped {
        ModelBone() {
            super(0.0f, 0.0f, 64, 32);
            this.bipedRightArm = new ModelRenderer(this, 40, 16);
            this.bipedRightArm.addBox(-1.0f, -2.0f, -1.0f, 2, 12, 2, 0.0f);
            this.bipedRightArm.setRotationPoint(-5.0f, 2.0f, 0.0f);
            this.bipedLeftArm = new ModelRenderer(this, 40, 16);
            this.bipedLeftArm.mirror = true;
            this.bipedLeftArm.addBox(-1.0f, -2.0f, -1.0f, 2, 12, 2, 0.0f);
            this.bipedLeftArm.setRotationPoint(5.0f, 2.0f, 0.0f);
            this.bipedRightLeg = new ModelRenderer(this, 0, 16);
            this.bipedRightLeg.addBox(-1.0f, 0.0f, -1.0f, 2, 12, 2, 0.0f);
            this.bipedRightLeg.setRotationPoint(-2.0f, 12.0f, 0.0f);
            this.bipedLeftLeg = new ModelRenderer(this, 0, 16);
            this.bipedLeftLeg.mirror = true;
            this.bipedLeftLeg.addBox(-1.0f, 0.0f, -1.0f, 2, 12, 2, 0.0f);
            this.bipedLeftLeg.setRotationPoint(2.0f, 12.0f, 0.0f);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, float scale, net.minecraft.entity.Entity e) {
            super.setRotationAngles(limbSwing, limbSwingAmount, age, yaw, pitch, scale, e);
            MobAnimClient.applyBiped(this, e, age);
        }

        @Override
        public void postRenderArm(float scale, EnumHandSide side) {
            float f = side == EnumHandSide.RIGHT ? 1.0f : -1.0f;
            ModelRenderer arm = this.getArmForSide(side);
            arm.rotationPointX += f;
            arm.postRender(scale);
            arm.rotationPointX -= f;
        }
    }

    /** Wraith: the vex body, full size, dark and see-through. */
    public static final class Wraith extends RenderVex {
        public Wraith(RenderManager m) {
            super(m);
        }

        @Override
        protected void preRenderCallback(EntityVex e, float pt) {
            // vanilla draws the vex at 0.4; the wraith is twice its height
            GlStateManager.scale(0.8f, 0.8f, 0.8f);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(0.45f, 0.5f, 0.68f, 0.72f);
        }

        @Override
        public void doRender(EntityVex e, double x, double y, double z, float yaw, float pt) {
            super.doRender(e, x, y, z, yaw, pt);
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            GlStateManager.disableBlend();
        }
    }
}
