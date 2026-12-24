package com.imba.undyingarcana;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * How the people of the story hold themselves. A pose is a row of numbers, written as words ("rArm -2 0 0.1; down 6"), so
 * that one can be blended into another. Angles are radians in model space: a negative x lifts an arm or bends forward.
 */
@SideOnly(Side.CLIENT)
final class StoryPose {
    /** The parts in order, each with the place of its first number. A joint has x only. */
    private static final List<String> PARTS = Arrays.asList("head", "body", "rArm", "lArm", "rLeg", "lLeg", "rFore", "lFore", "rShin", "lShin", "down", "turn", "tip", "lids");
    private static final int DOWN = 22, TURN = 23, TIP = 24, LIDS = 25, SIZE = 26;
    private static final Map<String, float[]> ALL = new HashMap<String, float[]>();

    static {
        // Nell, the lantern always in her right hand
        put("stand", "rArm -0.45 0 0.08; rFore -0.6; lArm 0.04 0 -0.08; lFore -0.15");
        put("listen", "rArm -0.3 0 0.1; rFore -0.5; lArm -2.3 0 0.25; lFore -1.35; head 0.06 -0.35 0.3");
        put("raise", "rArm -2.0 0.1 0.12; rFore -0.35; lArm 0.05 0 -0.12; lFore -0.2; head -0.12");
        put("away", "rArm -0.4 0 0.08; rFore -0.5; lArm -0.5 0.45 0; lFore -1.1; head 0.16 -0.75 0");
        put("aside", "rArm -0.45 0 0.08; rFore -0.6; lArm 0.04 0 -0.08; lFore -0.15; head 0.14 -0.5 0");
        put("low", "rArm -0.35 0 0.06; rFore -0.4; lArm 0.02 0 -0.06; lFore -0.1; head 0.42");
        put("sky", "rArm -0.3 0 0.08; rFore -0.4; lArm 0.05 0 -0.1; lFore -0.15; head -0.45");
        put("offer", "rArm -1.35 -0.15 0; rFore -0.3; lArm 0.04 0 -0.08; lFore -0.2; head 0.08");
        put("sit", "down 9.5; rLeg -1.5 0.12 0; lLeg -1.5 -0.12 0; rShin 0.35; lShin 0.35; rArm -0.75 0 0.12; rFore -0.35; lArm -0.75 0.25 0; lFore -0.5; head -0.06");
        put("sitlook", "down 9.5; rLeg -1.5 0.12 0; lLeg -1.5 -0.12 0; rShin 0.35; lShin 0.35; rArm -0.75 0 0.12; rFore -0.35; lArm -0.75 0.25 0; lFore -0.5; head 0.2 0.35 0");
        put("hum", "down 9.5; rLeg -1.5 0.12 0; lLeg -1.5 -0.12 0; rShin 0.35; lShin 0.35; rArm -0.75 0 0.12; rFore -0.35; lArm -0.9 0.45 0; lFore -0.9; head 0.22 -0.1 0.14; lids 1");
        put("sitlow", "down 9.5; rLeg -1.5 0.12 0; lLeg -1.5 -0.12 0; rShin 0.35; lShin 0.35; rArm -0.85 -0.35 0; rFore -0.7; lArm -0.85 0.35 0; lFore -0.7; head 0.34 -0.12 0");
        put("sitbeside", "down 9.5; rLeg -1.5 0.12 0; lLeg -1.5 -0.12 0; rShin 0.35; lShin 0.35; rArm -0.85 -0.35 0; rFore -0.7; lArm -0.85 0.35 0; lFore -0.7; head 0.02 0.7 0");
        put("sitfar", "down 9.5; rLeg -1.5 0.12 0; lLeg -1.5 -0.12 0; rShin 0.35; lShin 0.35; rArm -0.85 -0.35 0; rFore -0.7; lArm -0.85 0.35 0; lFore -0.7; head -0.08");
        // both hands held out, as to a fire
        put("warm", "down 9.5; rLeg -1.5 0.12 0; lLeg -1.5 -0.12 0; rShin 0.35; lShin 0.35; rArm -1.2 -0.12 0; rFore -0.35; lArm -1.2 0.12 0; lFore -0.35; head -0.2; lids 1");
        // the dead man
        put("dead", "tip -1.5708; rArm -0.1 0 0.5; lArm 0 0 -0.35; rLeg 0 0 0.12; lLeg -0.12 0 -0.05; lShin 0.2; head 0 0.5 0");
        put("propped", "down 9.5; tip -0.25; rLeg -1.3 0.2 0; lLeg -1.45 -0.15 0; rShin 0.7; lShin 0.4; rArm 0.7 0 0.35; lArm 0.3 0 -0.3; rFore -0.1; lFore -0.6; body 0.1; head 0.7 0 0.2");
        put("crouch", "down 5; tip 0.35; rLeg -1.4; lLeg -0.3; rShin 1.7; lShin 1.2; rArm -0.4 0 0.2; lArm -0.5 0 -0.3; rFore -0.4; lFore -0.3; head 0.5 0 0.25");
        put("undead", "tip 0.1; body 0.08; rArm -0.55 0 0.12; lArm -0.25 0 -0.1; rFore -0.5; lFore -0.25; head 0.28 0 0.22; rShin 0.12");
        put("lost", "tip 0.06; rArm -0.12 0 0.08; lArm -0.1 0 -0.08; rFore -0.2; lFore -0.2; head -0.1 0.12 0.1");
        // the ghosts
        put("still", "rArm -0.06 0 0.06; lArm -0.06 0 -0.06; rFore -0.2; lFore -0.2");
        put("mourn", "rArm -0.75 -0.55 0; lArm -0.75 0.55 0; rFore -0.75; lFore -0.75; head 0.5");
        put("kneel", "down 5.7; rLeg 0.05; lLeg 0.05; rShin 1.5; lShin 1.5; rArm -0.8 -0.3 0; lArm -0.8 0.3 0; rFore -0.5; lFore -0.5; head 0.5; body 0.1");
        put("tend", "down 5.7; rLeg 0.05; lLeg 0.05; rShin 1.5; lShin 1.5; rArm -1.25 -0.15 0; lArm -1.0 0.35 0; rFore -0.1; lFore -0.4; head 0.55; body 0.1");
        put("grief", "down 5.7; rLeg 0.05; lLeg 0.05; rShin 1.5; lShin 1.5; rArm -0.55 -0.35 0; lArm -0.55 0.35 0; rFore -1.0; lFore -1.0; head 0.95; body 0.12");
        put("arise", "rArm -2.7 0 -0.55; lArm -2.7 0 0.55; rFore -0.2; lFore -0.2; head -0.55");
        put("give", "rArm -1.4 -0.1 0; rFore -0.1; lArm -0.1 0 -0.06; lFore -0.2; head 0.15");
        put("take", "rArm -1.3 -0.25 0; lArm -1.3 0.25 0; rFore -0.3; lFore -0.3; head 0.1");
        put("asleep", "tip -1.5708; rArm 0 -0.4 0.05; lArm 0 0.4 -0.05; rFore -0.9; lFore -0.9; lids 1");
        put("wake", "down 10; rLeg -1.5 0.08 0; lLeg -1.5 -0.08 0; rArm -0.4; lArm -0.4; rFore -0.3; lFore -0.3; head 0.35");
        // the keepers, before
        put("sing", "down 4.6; rLeg -1.5 0.1 0; lLeg -1.5 -0.1 0; rShin 1.5; lShin 1.5; rArm -1.0 -0.2 0; lArm -0.75 0.35 0; rFore -0.35; lFore -0.6; head 0.3 0 0.08");
        put("hushed", "down 4.6; rLeg -1.5 0.1 0; lLeg -1.5 -0.1 0; rShin 1.5; lShin 1.5; rArm -1.55 -0.45 0; lArm -0.75 0.35 0; rFore -1.35; lFore -0.6; head 0.05 0.75 0");
        put("sitting", "down 4.6; rLeg -1.5 0.1 0; lLeg -1.5 -0.1 0; rShin 1.5; lShin 1.5; rArm -0.6 -0.2 0; lArm -0.6 0.2 0; rFore -0.5; lFore -0.5; head 0.25; body 0.06");
        put("write", "down 4.6; rLeg -1.5 0.1 0; lLeg -1.5 -0.1 0; rShin 1.5; lShin 1.5; rArm -1.05 -0.35 0; lArm -0.95 0.45 0; rFore -0.55; lFore -0.6; head 0.5; body 0.12");
        put("asks", "down 4.6; rLeg -1.5 0.1 0; lLeg -1.5 -0.1 0; rShin 1.5; lShin 1.5; rArm -1.05 -0.35 0; lArm -0.95 0.45 0; rFore -0.75; lFore -0.6; head -0.12 0.2 0");
        put("show", "rArm -1.15 -0.35 0; lArm -1.0 0.35 0; rFore -0.55; lFore -0.6; head 0.3; body 0.08");
        put("guard", "rArm -0.75 -0.42 0; lArm -0.75 0.42 0; rFore -0.55; lFore -0.55; rLeg 0 0 0.08; lLeg 0 0 -0.08");
        put("stiff", "rArm -0.04 0 0.02; lArm -0.04 0 -0.02; rFore -0.05; lFore -0.05; head -0.08");
        put("salute", "rArm -1.25 -0.75 0; rFore -1.3; lArm -0.04 0 -0.02; lFore -0.05; head -0.06");
        put("tired", "body 0.12; tip 0.06; rArm -0.5 -0.1 0; lArm -0.2 0 -0.08; rFore -0.7; lFore -0.3; head 0.35 0.25 0.12");
        put("point", "rArm -1.5 0 0.05; rFore -0.05; lArm -0.05 0 -0.1; lFore -0.2; head 0.05");
        put("run", "tip 0.24; rArm -0.6 0 0.12; lArm -0.6 0 -0.12; rFore -1.3; lFore -1.3; head -0.12; rShin 0.35; lShin 0.35");
        put("fall", "tip -1.15; rArm -0.5 0 1.3; lArm -0.7 0 -1.4; rFore -0.35; lFore -0.3; rLeg -0.55 0 0.2; lLeg -0.15 0 -0.25; rShin 0.7; lShin 0.35; head -0.25");
        put("held", "tip -0.55; rArm -0.25 0 1.1; lArm -0.25 0 -1.1; rFore -0.35; lFore -0.35; rLeg -0.25 0 0.1; lLeg 0.05 0 -0.1; rShin 0.45; lShin 0.25; head 0.3 0.25 0");
        put("welcome", "rArm -0.6 0 0.5; lArm -0.6 0 -0.5; rFore -0.5; lFore -0.5; head 0.12; rLeg 0.05; lLeg 0.12; lShin 0.12");
        put("broken", "down 5.7; rLeg 0.05; lLeg 0.05; rShin 1.5; lShin 1.5; rArm -0.35 0 0.75; lArm -0.35 0 -0.75; rFore -0.35; lFore -0.35; head 0.75; body 0.18");
        put("seize", "rArm -1.35 -0.5 0; lArm -1.25 0.3 0; rFore -0.3; lFore -0.4; body 0.12; tip 0.1; rLeg -0.3; lLeg 0.25; lShin 0.3");
        put("doze", "down 9.5; tip -0.2; rLeg -1.35 0.15 0; lLeg -1.45 -0.1 0; rShin 0.5; lShin 0.35; rArm -0.35 -0.2 0; lArm -0.35 0.2 0; rFore -0.6; lFore -0.6; head 0.75 0 0.25; lids 1");
        put("bow", "down 5.7; rLeg 0.05; lLeg 0.05; rShin 1.5; lShin 1.5; rArm -0.7 -0.35 0; lArm -0.7 0.35 0; rFore -0.7; lFore -0.7; head 0.8; body 0.3");
        put("ill", "body 0.06; tip 0.14; rArm -1.0 -0.6 0; lArm -0.2 0 -0.05; rFore -1.4; lFore -0.3; head 0.5 0 0.1");
    }

    private StoryPose() {
    }

    private static void put(String name, String words) {
        float[] p = new float[SIZE];
        for (String part : words.split(";")) {
            String[] w = part.trim().split(" +");
            int i = PARTS.indexOf(w[0]);
            if (i < 0) {
                throw new IllegalArgumentException(name + ": " + w[0]);
            }
            int at = i < 6 ? i * 3 : 12 + i;
            for (int k = 1; k < w.length; ++k) {
                p[at + k - 1] = Float.parseFloat(w[k]);
            }
        }
        ALL.put(name, p);
    }

    static boolean has(String name) {
        return ALL.containsKey(name);
    }

    static float[] get(String name) {
        return ALL.get(name);
    }

    static float smooth(float u) {
        float t = Math.max(0.0f, Math.min(1.0f, u));
        return t * t * (3.0f - 2.0f * t);
    }

    static float[] mix(float[] a, float[] b, float u) {
        float k = smooth(u);
        float[] r = new float[SIZE];
        for (int i = 0; i < SIZE; ++i) {
            r[i] = a[i] + (b[i] - a[i]) * k;
        }
        return r;
    }

    /** How far the body sinks, in model pixels. */
    static float down(float[] p) {
        return p[DOWN];
    }

    /** Radians the whole figure leans over, back first when negative. */
    static float tip(float[] p) {
        return p[TIP];
    }

    static float turn(float[] p) {
        return p[TURN];
    }

    private static void set(ModelRenderer r, float[] p, int at) {
        r.rotateAngleX = p[at];
        r.rotateAngleY = p[at + 1];
        r.rotateAngleZ = p[at + 2];
    }

    private static void bend(GeoModel.Rig rig, ModelRenderer r, float x) {
        if (r != null) {
            r.rotateAngleX = rig.rest(r)[3] + x;
        }
    }

    /**
     * Puts the pose on a geo model, after its setRotationAngles. The figure breathes a little at time t (seconds);
     * step is how far it has walked, in strides, and stride how much of that shows.
     */
    static void apply(ModelBiped m, float[] p, float t, boolean blink, float step, float stride) {
        GeoModel.Rig rig = GeoModel.rigOf(m);
        if (rig == null) {
            return;
        }
        set(m.bipedHead, p, 0);
        set(m.bipedBody, p, 3);
        set(m.bipedRightArm, p, 6);
        set(m.bipedLeftArm, p, 9);
        set(m.bipedRightLeg, p, 12);
        set(m.bipedLeftLeg, p, 15);
        bend(rig, rig.rightForearm, p[18]);
        bend(rig, rig.leftForearm, p[19]);
        bend(rig, rig.rightShin, p[20]);
        bend(rig, rig.leftShin, p[21]);
        float air = (float) Math.sin(t * 1.7f) * 0.022f;
        m.bipedRightArm.rotateAngleZ += 0.02f + air;
        m.bipedLeftArm.rotateAngleZ -= 0.02f + air;
        m.bipedHead.rotateAngleX += air * 0.8f;
        m.bipedHead.rotateAngleY += (float) Math.sin(t * 0.43f) * 0.035f;
        if (stride > 0.0f) {
            float s = (float) Math.sin(step) * 0.45f * stride;
            m.bipedRightLeg.rotateAngleX += s;
            m.bipedLeftLeg.rotateAngleX -= s;
            m.bipedRightArm.rotateAngleX -= s * 0.5f;
            m.bipedLeftArm.rotateAngleX += s * 0.5f;
            bend(rig, rig.rightShin, p[20] + Math.max(0.0f, (float) Math.cos(step)) * 0.5f * stride);
            bend(rig, rig.leftShin, p[21] + Math.max(0.0f, -(float) Math.cos(step)) * 0.5f * stride);
        }
        ModelRenderer lantern = rig.bones.get("lantern"), lids = rig.bones.get("lids");
        if (lantern != null && rig.rightForearm != null) {
            // it hangs, and swings a little
            lantern.rotateAngleX = -(m.bipedRightArm.rotateAngleX + rig.rightForearm.rotateAngleX) + (float) Math.sin(t * 2.1f) * 0.07f;
            lantern.rotateAngleZ = (float) Math.sin(t * 1.6f + 1.0f) * 0.05f;
        }
        if (lids != null) {
            lids.showModel = blink || p[LIDS] > 0.5f;
        }
    }

    /** Whether eyes blink at time t: every few seconds, now and then twice. */
    static boolean blinks(float t) {
        float u = t % 4.3f, v = t % 9.7f;
        return u < 0.13f || v > 5.0f && v < 5.11f;
    }
}
