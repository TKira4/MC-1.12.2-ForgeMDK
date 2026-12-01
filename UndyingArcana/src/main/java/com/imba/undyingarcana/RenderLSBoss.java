package com.imba.undyingarcana;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Boss renderer with per-boss silhouette motion:
 * - Frost Lich hovers smoothly above ground (and collapses down when Posture Broken)
 * - Undying King / Void Stalker / Frost Lich rise slightly during AoE channeling
 * - All bosses visibly kneel/hunch downward when Posture Broken (ANIM_STUNNED)
 */
@SideOnly(Side.CLIENT)
public class RenderLSBoss<T extends net.minecraft.entity.EntityLiving> extends RenderLiving<T> {
    private final String boss;
    private final ResourceLocation texture;
    private final float sx, sy, sz;

    public RenderLSBoss(RenderManager manager, String boss, float sx, float sy, float sz) {
        super(manager, new ModelLSBoss(boss), 0.9F * sx);
        this.boss = boss;
        this.texture = new ResourceLocation(UndyingArcana.MODID, "textures/entity/boss/" + boss + ".png");
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        addLayer(new LayerHeldItem(this));
    }

    @Override
    protected void preRenderCallback(T entity, float partialTicks) {
        int state = 0;
        int start = 0;
        int dur = 10;
        if (entity instanceof EntityLSBoss) {
            EntityLSBoss b = (EntityLSBoss) entity;
            state = b.animState();
            start = b.animStart();
            dur = b.animDur();
        } else if (entity instanceof EntityZombieWarlord) {
            EntityZombieWarlord w = (EntityZombieWarlord) entity;
            state = w.animState();
            start = w.animStart();
            dur = w.animDur();
        }
        float age = entity.ticksExisted + partialTicks;
        float t = MathHelper.clamp((age - start) / (float) Math.max(1, dur), 0.0F, 1.0F);
        float yOff = 0.0F;
        if ("frost_lich".equals(boss) && state != EntityLSBoss.ANIM_STUNNED) {
            yOff -= 0.24F + MathHelper.sin(age * 0.11F) * 0.08F;
        }
        if (state == EntityLSBoss.ANIM_STUNNED) {
            float env = Math.min(1.0F, t * 6.0F) * (t > 0.85F ? (1.0F - t) / 0.15F : 1.0F);
            yOff += 0.28F * env; // unmistakable staggered drop/kneel
        } else if (state == EntityLSBoss.ANIM_CHANNEL) {
            float env = Math.min(1.0F, t * 3.0F);
            if ("undying_king".equals(boss) || "void_stalker".equals(boss) || "frost_lich".equals(boss)) {
                yOff -= 0.18F * env; // rises menacingly while charging AoE
            }
            // subtle energy tremor
            GlStateManager.translate(MathHelper.sin(age * 2.1F) * 0.025F * env, 0.0F, 0.0F);
        } else if (state == EntityLSBoss.ANIM_SLAM) {
            float impact = MathHelper.sin(Math.min(1.0F, t * 2.2F) * (float) Math.PI);
            yOff += 0.12F * impact;
        }
        if (yOff != 0.0F) {
            GlStateManager.translate(0.0F, yOff, 0.0F);
        }
        GlStateManager.scale(sx, sy, sz);
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return texture;
    }
}
