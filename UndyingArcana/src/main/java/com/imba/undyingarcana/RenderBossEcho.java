package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Translucent spectral renderer for EntityBossEcho.
 * Dynamically reuses the exact ModelLSBoss & boss texture for each of the 12 bosses
 * with an ethereal cyan/elemental ghostly shimmer!
 */
@SideOnly(Side.CLIENT)
public class RenderBossEcho extends RenderLiving<EntityBossEcho> {
    private static final Map<String, ModelLSBoss> MODELS = new HashMap<String, ModelLSBoss>();
    private static final Map<String, ResourceLocation> TEX = new HashMap<String, ResourceLocation>();

    public RenderBossEcho(RenderManager manager) {
        super(manager, modelFor("frost_lich"), 0.7f);
    }

    private static ModelLSBoss modelFor(String boss) {
        String key = (boss == null || boss.isEmpty()) ? "frost_lich" : boss;
        ModelLSBoss m = MODELS.get(key);
        if (m == null) {
            m = new ModelLSBoss(key);
            MODELS.put(key, m);
        }
        return m;
    }

    private static ResourceLocation texFor(String boss) {
        String key = (boss == null || boss.isEmpty()) ? "frost_lich" : boss;
        ResourceLocation loc = TEX.get(key);
        if (loc == null) {
            ModelLSBoss m = modelFor(key);
            loc = GeoModel.texture(m, new ResourceLocation("undyingarcana", "textures/entity/boss/" + key + ".png"));
            TEX.put(key, loc);
        }
        return loc;
    }

    private static float scaleFor(String boss) {
        if ("bone_colossus".equals(boss)) return 1.35f;
        if ("astral_calamity".equals(boss)) return 1.28f;
        if ("plague_mother".equals(boss) || "undying_king".equals(boss)) return 1.22f;
        if ("thunder_warden".equals(boss) || "infernal_brute".equals(boss)) return 1.18f;
        if ("void_stalker".equals(boss)) return 1.05f;
        return 1.10f;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityBossEcho entity) {
        return texFor(entity.bossId());
    }

    @Override
    protected void preRenderCallback(EntityBossEcho entity, float pt) {
        float sc = scaleFor(entity.bossId());
        float age = entity.ticksExisted + pt;
        float bob = MathHelper.sin(age * 0.14f) * 0.08f;
        GlStateManager.translate(0.0f, -0.18f + bob, 0.0f);
        GlStateManager.scale(sc, sc, sc);
    }

    @Override
    public void doRender(EntityBossEcho entity, double x, double y, double z, float entityYaw, float pt) {
        this.mainModel = modelFor(entity.bossId());
        float[] elCol = FxClient.main(entity.element());
        float r = 0.45f * elCol[0] + 0.55f * 0.55f;
        float g = 0.45f * elCol[1] + 0.55f * 0.92f;
        float b = 0.45f * elCol[2] + 0.55f * 1.00f;
        float pulse = 0.58f + 0.10f * MathHelper.sin((entity.ticksExisted + pt) * 0.18f);

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(r, g, b, pulse);
        super.doRender(entity, x, y, z, entityYaw, pt);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }
}
