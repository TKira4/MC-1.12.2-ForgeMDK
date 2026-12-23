package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A person or skeleton built from its geo model (0.18): faction humans, bandits, mercenaries, clan NPCs, arcanists,
 * the legion's skeletons. Vanilla biped frame, so armour layers and held items fit; elbows and knees bend with the
 * stride and MobAnim clips play on it. Arcanists hold their hands up and cast ({@link SpellAnim}).
 */
@SideOnly(Side.CLIENT)
public class GeoHuman extends ModelBiped {
    private static final Map<String, GeoHuman> CACHE = new HashMap<>();
    private final boolean caster;

    private GeoHuman(String id, boolean caster) {
        super(0.0f, 0.0f, 64, 64);
        this.caster = caster;
        GeoModel.apply(this, id);
    }

    /** The model for a geo id, or {@code fallback} when the jar has no (sound) model for it. */
    public static ModelBase of(String id, boolean caster, ModelBase fallback) {
        GeoHuman h = CACHE.computeIfAbsent(id + (caster ? "#c" : ""), k -> new GeoHuman(id, caster));
        return GeoModel.rigOf(h) == null ? fallback : h;
    }

    @Override
    public void setRotationAngles(float limbSwing, float amount, float age, float yaw, float pitch, float scale, Entity e) {
        GeoModel.prepare(this);
        super.setRotationAngles(limbSwing, amount, age, yaw, pitch, scale, e);
        GeoModel.begin(this, limbSwing, amount);
        if (this.caster) {
            float w = MathHelper.sin(age * 0.09f) * 0.06f;
            this.bipedRightArm.rotateAngleX += -0.35f + w;
            this.bipedLeftArm.rotateAngleX += -0.25f - w;
            this.bipedRightArm.rotateAngleZ += 0.08f;
            this.bipedLeftArm.rotateAngleZ -= 0.08f;
            SpellAnim.apply(this, e, age);
            GeoModel.retarget(this);
        } else {
            MobAnimClient.applyBiped(this, e, age);
        }
        if (e instanceof EntityNell) {
            StoryStage.pose(this, (EntityNell) e, age);
        }
    }

    @Override
    public void postRenderArm(float scale, EnumHandSide side) {
        if (!GeoModel.postRenderArm(this, scale, side)) {
            super.postRenderArm(scale, side);
        }
    }
}
