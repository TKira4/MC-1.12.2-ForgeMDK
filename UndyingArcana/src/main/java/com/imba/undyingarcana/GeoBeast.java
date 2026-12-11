package com.imba.undyingarcana;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A geo model with no biped bones: the faction's boar, spider and burrower (0.18). The gait follows the vanilla
 * model it replaces, on top of each bone's rest pose, so the beast clips (head, frontLegR...) still fit:
 * <ul>
 * <li>{@link #QUAD}: legFR, legFL, legBR, legBL swing like the pig's; the head looks around.</li>
 * <li>{@link #SPIDER}: the spider's eight legs (backLegR/L, hindLegR/L, midLegR/L, frontLegR/L), each with a
 * shin that keeps its bend.</li>
 * <li>{@link #WORM}: body segments seg0..seg6 sway like the silverfish's.</li>
 * </ul>
 * Without its geo file the caller keeps the vanilla model ({@link #rig} is then null).
 */
@SideOnly(Side.CLIENT)
public class GeoBeast extends ModelBase {
    public static final int QUAD = 0, SPIDER = 1, WORM = 2;
    private static final String[] SPIDER_LEGS = {"backLegR", "backLegL", "hindLegR", "hindLegL", "midLegR", "midLegL", "frontLegR", "frontLegL"};
    private static final float Q = (float) Math.PI / 4.0f;
    private static final float[] SPIDER_Z = {-Q, Q, -Q * 0.74f, Q * 0.74f, -Q * 0.74f, Q * 0.74f, -Q, Q};
    private static final float[] SPIDER_Y = {Q, -Q, Q / 2, -Q / 2, -Q / 2, Q / 2, -Q, Q};
    private static final String[] QUAD_LEGS = {"legFR", "legFL", "legBR", "legBL"};
    private static final float[] QUAD_PHASE = {(float) Math.PI, 0.0f, 0.0f, (float) Math.PI};

    public final GeoModel.Rig rig;
    private final int gait;

    public GeoBeast(String id, int gait) {
        this.gait = gait;
        this.rig = GeoModel.applyBeast(this, id);
    }

    @Override
    public void render(Entity e, float limbSwing, float amount, float age, float yaw, float pitch, float scale) {
        this.setRotationAngles(limbSwing, amount, age, yaw, pitch, scale, e);
        for (ModelRenderer r : this.rig.tops) {
            r.render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float amount, float age, float yaw, float pitch, float scale, Entity e) {
        for (ModelRenderer r : this.rig.bones.values()) {
            float[] b = this.rig.rest(r);
            r.rotationPointX = b[0];
            r.rotationPointY = b[1];
            r.rotationPointZ = b[2];
            r.rotateAngleX = b[3];
            r.rotateAngleY = b[4];
            r.rotateAngleZ = b[5];
        }
        if (this.gait == QUAD) {
            for (int i = 0; i < 4; ++i) {
                add(QUAD_LEGS[i], MathHelper.cos(limbSwing * 0.6662f + QUAD_PHASE[i]) * 1.4f * amount, 0.0f, 0.0f);
            }
        } else if (this.gait == SPIDER) {
            float[] sw = new float[4];
            float[] lf = new float[4];
            for (int k = 0; k < 4; ++k) {
                float o = k == 0 ? 0.0f : (k == 1 ? (float) Math.PI : (k == 2 ? (float) Math.PI / 2 : (float) Math.PI * 1.5f));
                sw[k] = -(MathHelper.cos(limbSwing * 0.6662f * 2.0f + o) * 0.4f) * amount;
                lf[k] = Math.abs(MathHelper.sin(limbSwing * 0.6662f + o) * 0.4f) * amount;
            }
            for (int i = 0; i < 8; ++i) {
                float s = i % 2 == 0 ? 1.0f : -1.0f;
                add(SPIDER_LEGS[i], 0.0f, SPIDER_Y[i] + s * sw[i / 2], SPIDER_Z[i] + s * lf[i / 2]);
            }
        } else {
            for (int i = 0; i < 7; ++i) {
                ModelRenderer r = this.rig.bones.get("seg" + i);
                if (r == null) {
                    continue;
                }
                float k = age * 0.9f + i * 0.15f * (float) Math.PI;
                r.rotateAngleY += MathHelper.cos(k) * (float) Math.PI * 0.05f * (1 + Math.abs(i - 2));
                r.rotationPointX += MathHelper.sin(k) * (float) Math.PI * 0.2f * Math.abs(i - 2);
            }
        }
        ModelRenderer head = this.rig.bones.get("head");
        if (head != null && this.gait != WORM) {
            head.rotateAngleX += pitch * 0.017453292f;
            head.rotateAngleY += yaw * 0.017453292f;
        }
        MobAnimClient.applyBeast(this.rig, e, age);
    }

    private void add(String bone, float x, float y, float z) {
        ModelRenderer r = this.rig.bones.get(bone);
        if (r != null) {
            r.rotateAngleX += x;
            r.rotateAngleY += y;
            r.rotateAngleZ += z;
        }
    }
}
