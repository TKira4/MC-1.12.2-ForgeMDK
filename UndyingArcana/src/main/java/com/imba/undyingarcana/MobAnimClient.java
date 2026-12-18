package com.imba.undyingarcana;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Poses models from {@link MobAnim} clips. */
@SideOnly(Side.CLIENT)
public final class MobAnimClient {
    private static final float RAD = (float) Math.PI / 180.0f;
    /** Ticks to blend back to the normal pose after a clip ends. */
    private static final float BLEND_OUT = 3.0f;
    /** Per entity: the clip word last seen and the local tick it started. */
    private static final Map<Entity, int[]> SEEN = new WeakHashMap<>();
    private static final Map<Class<?>, Map<String, Field>> EXTRA = new HashMap<>();
    private static final float[] V = new float[3];

    private MobAnimClient() {
    }

    /** The player-shaped body of humans (cultists, mages, bandits), posed by clips. */
    public static class AnimPlayer extends ModelPlayer {
        public AnimPlayer() {
            super(0.0f, false);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, float scale, Entity e) {
            super.setRotationAngles(limbSwing, limbSwingAmount, age, yaw, pitch, scale, e);
            MobAnimClient.applyBiped(this, e, age);
        }
    }

    /** The boar's pig body: the clip moves its head (and the whole body through "root"). */
    public static class AnimPig extends net.minecraft.client.model.ModelPig {
        @Override
        public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, float scale, Entity e) {
            super.setRotationAngles(limbSwing, limbSwingAmount, age, yaw, pitch, scale, e);
            Playing p = playing(e, age);
            if (p != null) {
                rot(p.clip, "head", this.head, p.t / 20.0f, p.w);
            }
        }
    }

    /** The spider body: the clip moves its head and the front pair of legs ("frontLegR", "frontLegL"). */
    public static class AnimSpider extends net.minecraft.client.model.ModelSpider {
        @Override
        public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, float scale, Entity e) {
            super.setRotationAngles(limbSwing, limbSwingAmount, age, yaw, pitch, scale, e);
            Playing p = playing(e, age);
            if (p != null) {
                float sec = p.t / 20.0f;
                rot(p.clip, "head", this.spiderHead, sec, p.w);
                rot(p.clip, "frontLegR", this.spiderLeg7, sec, p.w);
                rot(p.clip, "frontLegL", this.spiderLeg8, sec, p.w);
                rot(p.clip, "midLegR", this.spiderLeg5, sec, p.w);
                rot(p.clip, "midLegL", this.spiderLeg6, sec, p.w);
            }
        }
    }

    /** The playing clip and its elapsed ticks (fractional) for entity e at age, or null. */
    static Playing playing(Entity e, float age) {
        if (!(e instanceof MobAnim.Animated)) {
            return null;
        }
        int word = e.getDataManager().get(((MobAnim.Animated) e).clipKey());
        int[] s = SEEN.get(e);
        if (s == null) {
            // first sight: whatever was playing already is not shown mid-swing
            SEEN.put(e, new int[]{word, e.ticksExisted - 1000});
            return null;
        }
        if (s[0] != word) {
            s[0] = word;
            s[1] = e.ticksExisted;
        }
        MobAnim.Clip c = MobAnim.byId(word & 0xFFFF);
        if (c == null) {
            return null;
        }
        float t = age - s[1];
        if (t < 0.0f || t > c.length + BLEND_OUT) {
            return null;
        }
        float w = c.blendIn <= 0 ? 1.0f : Math.min(1.0f, (t + 1.0f) / (c.blendIn + 1.0f));
        if (t > c.length) {
            w *= 1.0f - (t - c.length) / BLEND_OUT;
        }
        return new Playing(c, Math.min(t, c.length), w);
    }

    static final class Playing {
        final MobAnim.Clip clip;
        final float t;
        final float w;

        Playing(MobAnim.Clip clip, float t, float w) {
            this.clip = clip;
            this.t = t;
            this.w = w;
        }
    }

    /** Applies the clip to a biped model; call at the end of setRotationAngles. True if a clip was applied. */
    public static boolean applyBiped(ModelBiped m, Entity e, float age) {
        GeoModel.retarget(m);
        Playing p = playing(e, age);
        if (p == null) {
            return false;
        }
        applyClip(m, p.clip, p.t / 20.0f, p.w);
        return true;
    }

    /**
     * A geo beast: every bone the playing clip names turns to the clip's angles on top of its rest pose (the beast
     * clips were written for the vanilla pig and spider, whose parts rest at zero).
     */
    static void applyBeast(GeoModel.Rig rig, Entity e, float age) {
        Playing p = playing(e, age);
        if (p == null) {
            return;
        }
        float sec = p.t / 20.0f;
        for (java.util.Map.Entry<String, ModelRenderer> en : rig.bones.entrySet()) {
            MobAnim.Track t = p.clip.track(en.getKey(), false);
            if (t == null) {
                continue;
            }
            t.sample(sec, V);
            ModelRenderer r = en.getValue();
            float[] b = rig.rest(r);
            r.rotateAngleX += (b[3] - V[0] * RAD - r.rotateAngleX) * p.w;
            r.rotateAngleY += (b[4] - V[1] * RAD - r.rotateAngleY) * p.w;
            r.rotateAngleZ += (b[5] + V[2] * RAD - r.rotateAngleZ) * p.w;
        }
    }

    /**
     * Poses a boss for a move state from its style's clip, stretched over the state's duration. True if a
     * clip exists for it (the caller then skips its own hand-written pose).
     */
    public static boolean applyState(ModelBiped m, String boss, int move, int state, float age, int start, int dur) {
        GeoModel.retarget(m);
        MobAnim.Clip c = state == 0 || state == 5 ? null : MobAnim.forState(boss, move, state);
        if (c == null) {
            return false;
        }
        float el = age - start;
        float t = MathHelper.clamp(el / Math.max(1, dur), 0.0f, 1.0f);
        float w = stateWeight(c, el);
        applyClip(m, c, t * c.length / 20.0f, w);
        return true;
    }

    /** The "root" bone of a boss's move-state clip; call in preRenderCallback after the scale. */
    public static void applyStateRoot(String boss, int move, int state, float age, int start, int dur) {
        MobAnim.Clip c = MobAnim.forState(boss, move, state);
        if (c == null || !c.hasRoot) {
            return;
        }
        float el = age - start;
        float t = MathHelper.clamp(el / Math.max(1, dur), 0.0f, 1.0f);
        float w = stateWeight(c, el);
        rootAt(c, t * c.length / 20.0f, w);
    }

    /** A strike that follows its move's wind-up starts where the wind-up ended ("ua_blend_in": 0): no blend. */
    private static float stateWeight(MobAnim.Clip c, float el) {
        return c.blendIn <= 0 ? 1.0f : MathHelper.clamp((el + 1.0f) / (c.blendIn + 1.0f), 0.0f, 1.0f);
    }

    private static void rootAt(MobAnim.Clip c, float sec, float w) {
        MobAnim.Track pos = c.track("root", true);
        if (pos != null) {
            pos.sample(sec, V);
            GlStateManager.translate(-V[0] * w / 16.0f, -V[1] * w / 16.0f, V[2] * w / 16.0f);
        }
        MobAnim.Track rot = c.track("root", false);
        if (rot != null) {
            rot.sample(sec, V);
            GlStateManager.rotate(V[2] * w, 0.0f, 0.0f, 1.0f);
            GlStateManager.rotate(-V[1] * w, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(-V[0] * w, 1.0f, 0.0f, 0.0f);
        }
    }

    static void applyClip(ModelBiped m, MobAnim.Clip c, float sec, float w) {
        Playing p = new Playing(c, sec * 20.0f, w);
        rot(c, "head", m.bipedHead, sec, p.w);
        rot(c, "body", m.bipedBody, sec, p.w);
        rot(c, "rightArm", m.bipedRightArm, sec, p.w);
        rot(c, "leftArm", m.bipedLeftArm, sec, p.w);
        rot(c, "rightLeg", m.bipedRightLeg, sec, p.w);
        rot(c, "leftLeg", m.bipedLeftLeg, sec, p.w);
        if (c.hasBody) {
            hipPivot(m, true);
        }
        pos(c, "head", m.bipedHead, sec, p.w);
        pos(c, "rightArm", m.bipedRightArm, sec, p.w);
        pos(c, "leftArm", m.bipedLeftArm, sec, p.w);
        pos(c, "rightLeg", m.bipedRightLeg, sec, p.w);
        pos(c, "leftLeg", m.bipedLeftLeg, sec, p.w);
        GeoModel.Rig rig = GeoModel.rigOf(m);
        if (rig != null) {
            for (Map.Entry<String, ModelRenderer> e : rig.extras.entrySet()) {
                rot(c, e.getKey(), e.getValue(), sec, p.w);
                pos(c, e.getKey(), e.getValue(), sec, p.w);
            }
            // Dynamic elbow & knee articulation: instead of stiffening forearms straight, cock elbows during
            // wind-ups, whip them into extension on fast downward swings, and flex knees with torso/stride weight.
            float secPrev = Math.max(0.0f, sec - 0.05f);
            for (int side = 0; side < 2; ++side) {
                String fa = side == 0 ? "rightForearm" : "leftForearm";
                String armName = side == 0 ? "rightArm" : "leftArm";
                ModelRenderer r = rig.extras.get(fa);
                if (r != null && c.track(fa, false) == null) {
                    ModelRenderer arm = side == 0 ? m.bipedRightArm : m.bipedLeftArm;
                    float armX = arm.rotateAngleX;
                    float vel = 0.0f;
                    MobAnim.Track at = c.track(armName, false);
                    if (at != null) {
                        at.sample(sec, V);
                        float nowX = -V[0] * RAD;
                        at.sample(secPrev, V);
                        float prevX = -V[0] * RAD;
                        vel = (nowX - prevX) * 20.0f; // rad/s (+ = swinging down/forward)
                    }
                    // High raised wind-up -> cocked elbow (-0.62); rapid swing -> dynamic snap (-0.12); idle/guard -> natural bend (-0.34)
                    float raised = MathHelper.clamp((-armX - 0.65f) / 1.9f, 0.0f, 1.0f);
                    float whip = MathHelper.clamp(vel / 6.5f, -0.45f, 1.0f);
                    float bend = -0.30f - 0.42f * raised + 0.40f * Math.max(0.0f, whip) - 0.18f * Math.max(0.0f, -whip);
                    bend = MathHelper.clamp(bend, -0.92f, -0.06f);
                    r.rotateAngleX += (rig.rest(r)[3] + bend - r.rotateAngleX) * p.w;
                }
            }
            float torsoLean = Math.max(0.0f, m.bipedBody.rotateAngleX);
            for (int side = 0; side < 2; ++side) {
                String sh = side == 0 ? "rightShin" : "leftShin";
                ModelRenderer r = rig.extras.get(sh);
                if (r != null && c.track(sh, false) == null) {
                    ModelRenderer leg = side == 0 ? m.bipedRightLeg : m.bipedLeftLeg;
                    float stride = Math.abs(leg.rotateAngleX);
                    float knee = MathHelper.clamp(0.10f + torsoLean * 0.65f + Math.max(0.0f, -leg.rotateAngleX) * 0.55f + stride * 0.18f, 0.06f, 0.95f);
                    r.rotateAngleX += (rig.rest(r)[3] + knee - r.rotateAngleX) * p.w;
                }
            }
        } else {
            for (Map.Entry<String, Field> f : extras(m).entrySet()) {
                try {
                    ModelRenderer r = (ModelRenderer) f.getValue().get(m);
                    if (r != null) {
                        rot(c, f.getKey(), r, sec, p.w);
                    }
                } catch (IllegalAccessException ignored) {
                }
            }
        }
        GeoModel.settle(m);
        ModelBase.copyModelAngles(m.bipedHead, m.bipedHeadwear);
        if (m instanceof ModelPlayer) {
            ModelPlayer mp = (ModelPlayer) m;
            ModelBase.copyModelAngles(m.bipedLeftLeg, mp.bipedLeftLegwear);
            ModelBase.copyModelAngles(m.bipedRightLeg, mp.bipedRightLegwear);
            ModelBase.copyModelAngles(m.bipedLeftArm, mp.bipedLeftArmwear);
            ModelBase.copyModelAngles(m.bipedRightArm, mp.bipedRightArmwear);
            ModelBase.copyModelAngles(m.bipedBody, mp.bipedBodyWear);
        }
    }

    /**
     * The biped torso turns about the neck; for clips it leans about the hips instead, carrying the head
     * and the shoulders with it, and the arms take the torso's lean and twist on top of their own angles.
     */
    /** neck x/y/z, torso length, right/left shoulder x, shoulder drop, hip y, leg z of the vanilla biped. */
    private static final float[] VANILLA_FRAME = {0.0f, 0.0f, 0.0f, 12.0f, -5.0f, 5.0f, 2.0f, 12.0f, 0.1f};

    static void hipPivot(ModelBiped m, boolean addAngles) {
        float[] f = GeoModel.frame(m);
        if (f == null) {
            f = VANILLA_FRAME;
        }
        float len = f[3];
        float a = m.bipedBody.rotateAngleX;
        float yaw = m.bipedBody.rotateAngleY;
        float ca = MathHelper.cos(a);
        float sa = MathHelper.sin(a);
        float cy = MathHelper.cos(yaw);
        float sy = MathHelper.sin(yaw);
        // ModelRenderer turns a point by X, then Y: torso point (x, y, 0) lands at
        // (x*cy + y*sa*sy, y*ca, -x*sy + y*sa*cy). Pick the neck so the hip (0, len, 0) stays put.
        float nx = f[0] - len * sa * sy;
        float ny = f[1] + len - len * ca;
        float nz = f[2] - len * sa * cy;
        m.bipedBody.rotationPointX = nx;
        m.bipedBody.rotationPointY = ny;
        m.bipedBody.rotationPointZ = nz;
        m.bipedHead.rotationPointX = nx;
        m.bipedHead.rotationPointY = ny;
        m.bipedHead.rotationPointZ = nz;
        if (addAngles) {
            m.bipedHead.rotateAngleX += a * 0.6f;
            m.bipedHead.rotateAngleY += yaw * 0.5f;
        }
        for (int side = -1; side <= 1; side += 2) {
            ModelRenderer arm = side < 0 ? m.bipedRightArm : m.bipedLeftArm;
            float sx = (side < 0 ? f[4] : f[5]) - f[0];
            float drop = f[6];
            arm.rotationPointX = nx + sx * cy + drop * sa * sy;
            arm.rotationPointY = ny + drop * ca;
            arm.rotationPointZ = nz - sx * sy + drop * sa * cy;
            if (addAngles) {
                arm.rotateAngleX += a;
                arm.rotateAngleY += yaw;
            }
        }
        m.bipedRightLeg.rotationPointY = f[7];
        m.bipedLeftLeg.rotationPointY = f[7];
        m.bipedRightLeg.rotationPointZ = f[8];
        m.bipedLeftLeg.rotationPointZ = f[8];
    }

    private static void rot(MobAnim.Clip c, String bone, ModelRenderer r, float sec, float w) {
        MobAnim.Track t = c.track(bone, false);
        if (t == null) {
            return;
        }
        t.sample(sec, V);
        r.rotateAngleX += (-V[0] * RAD - r.rotateAngleX) * w;
        r.rotateAngleY += (-V[1] * RAD - r.rotateAngleY) * w;
        r.rotateAngleZ += (V[2] * RAD - r.rotateAngleZ) * w;
    }

    private static void pos(MobAnim.Clip c, String bone, ModelRenderer r, float sec, float w) {
        MobAnim.Track t = c.track(bone, true);
        if (t == null) {
            return;
        }
        t.sample(sec, V);
        r.rotationPointX += -V[0] * w;
        r.rotationPointY += -V[1] * w;
        r.rotationPointZ += V[2] * w;
    }

    /** The mod's own named ModelRenderer fields of a model class (wings and the like), for clips to move. */
    private static Map<String, Field> extras(ModelBase m) {
        return EXTRA.computeIfAbsent(m.getClass(), k -> {
            Map<String, Field> out = new LinkedHashMap<>();
            for (Class<?> c = k; c != null && c.getName().startsWith("com.imba."); c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() == ModelRenderer.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        out.put(f.getName(), f);
                    }
                }
            }
            return out;
        });
    }

    /**
     * Moves the whole body by the clip's "root" bone; call in preRenderCallback (model space, feet at the
     * origin, after the entity's own scale).
     */
    public static void applyRoot(Entity e, float partialTicks) {
        Playing p = playing(e, e.ticksExisted + partialTicks);
        if (p == null || !p.clip.hasRoot) {
            return;
        }
        float sec = p.t / 20.0f;
        MobAnim.Track pos = p.clip.track("root", true);
        if (pos != null) {
            pos.sample(sec, V);
            GlStateManager.translate(-V[0] * p.w / 16.0f, -V[1] * p.w / 16.0f, V[2] * p.w / 16.0f);
        }
        MobAnim.Track rot = p.clip.track("root", false);
        if (rot != null) {
            rot.sample(sec, V);
            GlStateManager.rotate(V[2] * p.w, 0.0f, 0.0f, 1.0f);
            GlStateManager.rotate(-V[1] * p.w, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(-V[0] * p.w, 1.0f, 0.0f, 0.0f);
        }
    }
}
