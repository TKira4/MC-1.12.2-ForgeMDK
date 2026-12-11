package com.imba.undyingarcana;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;

/**
 * Builds a {@link GeoData} model into a ModelBiped: the six biped parts are replaced by the model's bones (with
 * everything hanging under them), so the model's own pose code, the walk and MobAnim clips drive it as before.
 * Forearms and shins (rightForearm, leftForearm, rightShin, leftShin) bend on their own with the stride unless a
 * clip moves them.
 */
@SideOnly(Side.CLIENT)
public final class GeoModel {
    private static final float RAD = (float) Math.PI / 180.0f;
    private static final Map<ModelBase, Rig> RIGS = new WeakHashMap<>();

    public static final class Rig {
        public final String id;
        public final ResourceLocation texture;
        /** Fullbright additive texture (lava, eyes), or null. */
        public final ResourceLocation glow;
        /** Every bone by name, the six biped ones included. */
        public final Map<String, ModelRenderer> bones = new LinkedHashMap<>();
        /** Top-level bones, in file order (a beast draws these). */
        public final java.util.List<ModelRenderer> tops = new java.util.ArrayList<>();
        /** The bones that are not one of the six biped parts: clips move them by name. */
        public final Map<String, ModelRenderer> extras = new LinkedHashMap<>();
        /** Rest pivot (x, y, z) and angles (x, y, z) of every bone. */
        final Map<ModelRenderer, float[]> bind = new IdentityHashMap<>();
        ModelRenderer rightForearm, leftForearm, rightShin, leftShin;
        /** The six biped bones in GeoData.STD order, and the pivots last written in model space. */
        final ModelRenderer[] std = new ModelRenderer[6];
        final float[] written = new float[18];

        Rig(String id) {
            this.id = id;
            this.texture = new ResourceLocation("undyingarcana", "textures/entity/geo/" + id + ".png");
            this.glow = GeoModel.class.getResource("/assets/undyingarcana/textures/entity/geo/" + id + "_glow.png") == null ? null
                    : new ResourceLocation("undyingarcana", "textures/entity/geo/" + id + "_glow.png");
        }

        public float[] rest(ModelRenderer r) {
            return this.bind.get(r);
        }
    }

    private GeoModel() {
    }

    public static Rig rigOf(ModelBase m) {
        return m == null ? null : RIGS.get(m);
    }

    /** The texture to use with a model: its geo texture when it was built from a geo file. */
    public static ResourceLocation texture(ModelBase m, ResourceLocation fallback) {
        Rig r = rigOf(m);
        return r == null ? fallback : r.texture;
    }

    /**
     * Replaces the biped parts of {@code m} with the geo model {@code id} if the jar has one (and it is sound).
     * Call at the end of the model's constructor. Returns the rig, or null to keep the old geometry.
     */
    public static Rig apply(ModelBiped m, String id) {
        GeoData g = GeoData.get(id);
        if (g == null) {
            return null;
        }
        if (!g.problems().isEmpty()) {
            LogManager.getLogger("undyingarcana").warn("Model geo/{} not used: {}", id, g.problems());
            return null;
        }
        Rig rig = build(m, g, true);
        m.bipedHead = rig.bones.get("head");
        m.bipedBody = rig.bones.get("body");
        m.bipedRightArm = rig.bones.get("rightArm");
        m.bipedLeftArm = rig.bones.get("leftArm");
        m.bipedRightLeg = rig.bones.get("rightLeg");
        m.bipedLeftLeg = rig.bones.get("leftLeg");
        m.bipedHeadwear = new ModelRenderer(m, "headwear_none");
        m.bipedHeadwear.showModel = false;
        m.boxList.removeIf(r -> r.cubeList.isEmpty());
        for (int i = 0; i < 6; ++i) {
            rig.std[i] = rig.bones.get(GeoData.STD[i]);
        }
        rig.rightForearm = rig.bones.get("rightForearm");
        rig.leftForearm = rig.bones.get("leftForearm");
        rig.rightShin = rig.bones.get("rightShin");
        rig.leftShin = rig.bones.get("leftShin");
        RIGS.put(m, rig);
        return rig;
    }

    /**
     * Builds every bone of g as a ModelRenderer of m (the old parts stay in the model's fields but are no longer
     * drawn; arrows stuck in the mob pick from boxList). Biped models hang loose bones under the body.
     */
    private static Rig build(ModelBase m, GeoData g, boolean biped) {
        m.textureWidth = g.texW;
        m.textureHeight = g.texH;
        m.boxList.clear();
        Rig rig = new Rig(g.id);
        Map<String, float[]> abs = new LinkedHashMap<>();
        for (GeoData.Bone b : g.bones.values()) {
            if ("root".equals(b.name)) {
                continue;
            }
            float[] j = {b.pivot[0], 24.0f - b.pivot[1], b.pivot[2]};
            abs.put(b.name, j);
            ModelRenderer r = new ModelRenderer(m, b.name);
            r.setTextureSize(g.texW, g.texH);
            for (GeoData.Cube c : b.cubes) {
                r.setTextureOffset(c.u, c.v);
                r.mirror = c.mirror;
                float x = c.origin[0] - j[0];
                float y = 24.0f - c.origin[1] - c.size[1] - j[1];
                float z = c.origin[2] - j[2];
                r.addBox(x, y, z, c.size[0], c.size[1], c.size[2], c.inflate);
            }
            r.mirror = false;
            r.rotateAngleX = -b.rotation[0] * RAD;
            r.rotateAngleY = -b.rotation[1] * RAD;
            r.rotateAngleZ = b.rotation[2] * RAD;
            rig.bones.put(b.name, r);
        }
        for (GeoData.Bone b : g.bones.values()) {
            ModelRenderer r = rig.bones.get(b.name);
            if (r == null) {
                continue;
            }
            float[] j = abs.get(b.name);
            String p = g.parentOf(b);
            if (p == null && biped && !isStd(b.name)) {
                p = "body";
            }
            if (p == null) {
                r.setRotationPoint(j[0], j[1], j[2]);
                rig.tops.add(r);
            } else {
                float[] pj = abs.get(p);
                r.setRotationPoint(j[0] - pj[0], j[1] - pj[1], j[2] - pj[2]);
                rig.bones.get(p).addChild(r);
            }
        }
        for (Map.Entry<String, ModelRenderer> e : rig.bones.entrySet()) {
            ModelRenderer r = e.getValue();
            rig.bind.put(r, new float[]{r.rotationPointX, r.rotationPointY, r.rotationPointZ, r.rotateAngleX, r.rotateAngleY, r.rotateAngleZ});
            if (!biped || !isStd(e.getKey())) {
                rig.extras.put(e.getKey(), r);
            }
        }
        return rig;
    }

    /**
     * A geo model with no biped bones (GeoBeast): its bones, the top-level ones drawn by the caller. Null if the jar
     * has no sound model for the id.
     */
    public static Rig applyBeast(ModelBase m, String id) {
        GeoData g = GeoData.get(id);
        if (g == null) {
            return null;
        }
        if (!g.problems().isEmpty()) {
            LogManager.getLogger("undyingarcana").warn("Model geo/{} not used: {}", id, g.problems());
            return null;
        }
        Rig rig = build(m, g, false);
        m.boxList.removeIf(r -> r.cubeList.isEmpty());
        RIGS.put(m, rig);
        return rig;
    }

    private static boolean isStd(String name) {
        for (String s : GeoData.STD) {
            if (s.equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** Pivots of the vanilla biped (STD order) that the models' own pose code is written against. */
    private static final float[] VANILLA = {0, 0, 0, 0, 0, 0, -5, 2, 0, 5, 2, 0, -1.9f, 12, 0.1f, 1.9f, 12, 0.1f};

    /**
     * Call right before ModelBiped.setRotationAngles: the biped pivots go back to the vanilla biped's, which that
     * method and the model's pose code are written against (it resets only some of them).
     */
    public static void prepare(ModelBase m) {
        Rig rig = rigOf(m);
        if (rig == null) {
            return;
        }
        for (int i = 0; i < 6; ++i) {
            rig.std[i].setRotationPoint(VANILLA[i * 3], VANILLA[i * 3 + 1], VANILLA[i * 3 + 2]);
        }
    }

    /**
     * Call right after ModelBiped.setRotationAngles: non-biped bones go back to rest (elbows and knees then bend
     * with the stride), and the biped pivots are marked as vanilla-space until {@link #retarget} moves them.
     */
    public static void begin(ModelBase m, float limbSwing, float amount) {
        Rig rig = rigOf(m);
        if (rig == null) {
            return;
        }
        for (ModelRenderer r : rig.extras.values()) {
            float[] b = rig.bind.get(r);
            r.rotationPointX = b[0];
            r.rotationPointY = b[1];
            r.rotationPointZ = b[2];
            r.rotateAngleX = b[3];
            r.rotateAngleY = b[4];
            r.rotateAngleZ = b[5];
        }
        java.util.Arrays.fill(rig.written, Float.NaN);
        joints(rig, limbSwing, amount);
    }

    /**
     * The models' pose code places the biped parts where the vanilla biped has them (shoulders at x 5, hips at
     * y 12); every pivot written that way since the last call is moved by the same offset onto this model's own
     * joints. Pivots set here or by a clip are left alone, so calling it twice is harmless.
     */
    public static void retarget(ModelBase m) {
        Rig rig = rigOf(m);
        if (rig == null) {
            return;
        }
        for (int i = 0; i < 6; ++i) {
            ModelRenderer r = rig.std[i];
            float[] b = rig.bind.get(r);
            int k = i * 3;
            if (r.rotationPointX != rig.written[k]) {
                r.rotationPointX = b[0] + r.rotationPointX - VANILLA[k];
            }
            if (r.rotationPointY != rig.written[k + 1]) {
                r.rotationPointY = b[1] + r.rotationPointY - VANILLA[k + 1];
            }
            if (r.rotationPointZ != rig.written[k + 2]) {
                r.rotationPointZ = b[2] + r.rotationPointZ - VANILLA[k + 2];
            }
        }
        settle(m);
    }

    /** Marks the biped pivots as already in this model's space (after a clip placed them). */
    public static void settle(ModelBase m) {
        Rig rig = rigOf(m);
        if (rig == null) {
            return;
        }
        for (int i = 0; i < 6; ++i) {
            ModelRenderer r = rig.std[i];
            rig.written[i * 3] = r.rotationPointX;
            rig.written[i * 3 + 1] = r.rotationPointY;
            rig.written[i * 3 + 2] = r.rotationPointZ;
        }
    }

    /** Elbows and knees follow the stride: knees fold as a leg swings through, elbows stay soft. */
    private static void joints(Rig rig, float limbSwing, float amount) {
        float ph = limbSwing * 0.6662f;
        float a = Math.min(1.0f, amount);
        bend(rig, rig.rightForearm, -0.22f - 0.3f * a * Math.max(0.0f, MathHelper.cos(ph)));
        bend(rig, rig.leftForearm, -0.22f - 0.3f * a * Math.max(0.0f, -MathHelper.cos(ph)));
        bend(rig, rig.rightShin, 0.04f + 1.1f * a * Math.max(0.0f, MathHelper.sin(ph)));
        bend(rig, rig.leftShin, 0.04f + 1.1f * a * Math.max(0.0f, -MathHelper.sin(ph)));
    }

    private static void bend(Rig rig, ModelRenderer r, float x) {
        if (r != null) {
            r.rotateAngleX = rig.bind.get(r)[3] + x;
        }
    }

    /**
     * For postRenderArm: a held item rides on the forearm. Returns false when the model has no forearm (the caller
     * then does the usual arm.postRender).
     */
    public static boolean postRenderArm(ModelBiped m, float scale, EnumHandSide side) {
        Rig rig = rigOf(m);
        if (rig == null) {
            return false;
        }
        ModelRenderer arm = side == EnumHandSide.RIGHT ? m.bipedRightArm : m.bipedLeftArm;
        ModelRenderer fore = side == EnumHandSide.RIGHT ? rig.rightForearm : rig.leftForearm;
        if (fore == null) {
            return false;
        }
        arm.postRender(scale);
        fore.postRender(scale);
        // the held-item layer offsets from the shoulder pivot: undo the elbow's drop
        GlStateManager.translate(-fore.rotationPointX * scale, -fore.rotationPointY * scale, -fore.rotationPointZ * scale);
        return true;
    }

    /** Rest pivots used by MobAnimClient's lean-at-the-hips: neck, shoulders and hip of the model. */
    public static float[] frame(ModelBiped m) {
        Rig rig = rigOf(m);
        if (rig == null) {
            return null;
        }
        float[] body = rig.bind.get(m.bipedBody);
        float[] ra = rig.bind.get(m.bipedRightArm);
        float[] la = rig.bind.get(m.bipedLeftArm);
        float[] rl = rig.bind.get(m.bipedRightLeg);
        float[] ll = rig.bind.get(m.bipedLeftLeg);
        // neck x/y/z, torso length (neck to hip), right/left shoulder x, shoulder drop below the neck, hip y, leg z
        return new float[]{body[0], body[1], body[2], rl[1] - body[1], ra[0], la[0], ra[1] - body[1], rl[1], (rl[2] + ll[2]) * 0.5f};
    }

    /** Draws a geo model's glow texture over it, fullbright and additive, like a spider's eyes. */
    public static final class GlowLayer implements net.minecraft.client.renderer.entity.layers.LayerRenderer<net.minecraft.entity.EntityLivingBase> {
        private final net.minecraft.client.renderer.entity.RenderLivingBase<?> renderer;

        public GlowLayer(net.minecraft.client.renderer.entity.RenderLivingBase<?> renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(net.minecraft.entity.EntityLivingBase e, float limbSwing, float limbSwingAmount, float partialTicks,
                                  float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            ModelBase m = this.renderer.getMainModel();
            Rig rig = rigOf(m);
            if (rig == null || rig.glow == null || e.isInvisible()) {
                return;
            }
            this.renderer.bindTexture(rig.glow);
            GlStateManager.enableBlend();
            GlStateManager.disableAlpha();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
            GlStateManager.depthMask(false);
            net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            net.minecraft.client.Minecraft.getMinecraft().entityRenderer.setupFogColor(true);
            m.render(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            net.minecraft.client.Minecraft.getMinecraft().entityRenderer.setupFogColor(false);
            int b = e.getBrightnessForRender();
            net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, b % 65536, b / 65536);
            GlStateManager.depthMask(true);
            GlStateManager.disableBlend();
            GlStateManager.enableAlpha();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
