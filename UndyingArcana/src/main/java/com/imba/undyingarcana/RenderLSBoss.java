/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityZombieWarlord;
import com.imba.undyingarcana.ModelLSBoss;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class RenderLSBoss<T extends EntityLiving>
extends RenderLiving<T> {
    private final String boss;
    private final ResourceLocation texture;
    private final float sx;
    private final float sy;
    private final float sz;

    public RenderLSBoss(RenderManager manager, String boss, float sx, float sy, float sz) {
        super(manager, new ModelLSBoss(boss), 0.9f * sx);
        this.boss = boss;
        this.texture = GeoModel.texture(this.mainModel, new ResourceLocation("undyingarcana", "textures/entity/boss/" + boss + ".png"));
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.addLayer(new LayerHeldItem(this));
        this.addLayer(new GeoModel.GlowLayer(this));
        this.addLayer(new LayerBossAwakening<T>(boss));
    }

    @Override
    protected void preRenderCallback(T entity, float partialTicks) {
        int state = 0;
        int start = 0;
        int dur = 10;
        int move = -1;
        if (entity instanceof EntityLSBoss) {
            EntityLSBoss b = (EntityLSBoss)entity;
            move = b.animMove();
            state = b.animState();
            start = b.animStart();
            dur = b.animDur();
        } else if (entity instanceof EntityZombieWarlord) {
            EntityZombieWarlord w = (EntityZombieWarlord)entity;
            state = w.animState();
            start = w.animStart();
            dur = w.animDur();
        }
        float age = (float)((EntityLiving)entity).ticksExisted + partialTicks;
        float t = MathHelper.clamp((float)((age - (float)start) / (float)Math.max(1, dur)), (float)0.0f, (float)1.0f);
        float yOff = 0.0f;
        if (("frost_lich".equals(this.boss) || "mirror_lich".equals(this.boss) || "gale_sovereign".equals(this.boss) || "astral_calamity".equals(this.boss)) && state != 5) {
            yOff -= 0.24f + MathHelper.sin((float)(age * 0.11f)) * 0.08f;
        }
        boolean clip = state != 0 && state != 5 && state != EntityLSBoss.ANIM_DOMAIN && MobAnim.forState(this.boss, move, state) != null;
        if (clip) {
            // the move's clip moves the body itself (after the scale, below)
        } else if (state == 5) {
            float env = Math.min(1.0f, t * 6.0f) * (t > 0.85f ? (1.0f - t) / 0.15f : 1.0f);
            yOff += 0.28f * env;
        } else if (state == 3) {
            float env = Math.min(1.0f, t * 3.0f);
            if ("undying_king".equals(this.boss) || "astral_calamity".equals(this.boss) || "void_stalker".equals(this.boss) || "frost_lich".equals(this.boss) || "mirror_lich".equals(this.boss)) {
                yOff -= 0.18f * env;
            }
            GlStateManager.translate((float)(MathHelper.sin((float)(age * 2.1f)) * 0.025f * env), (float)0.0f, (float)0.0f);
        } else if (state == 9) {
            float env = Math.min(1.0f, t * 5.0f) * (t > 0.85f ? (1.0f - t) / 0.15f : 1.0f);
            yOff += 0.42f * env;
        } else if (state == 6) {
            yOff += 0.16f * Math.min(1.0f, t * 2.2f);
        } else if (state == 10) {
            yOff -= 0.08f * Math.min(1.0f, t * 2.5f);
        } else if (state == 4) {
            float impact = MathHelper.sin((float)(Math.min(1.0f, t * 2.2f) * (float)Math.PI));
            yOff += 0.12f * impact;
        } else if (state == EntityLSBoss.ANIM_DOMAIN) {
            // Dramatic levitation & power tremor during 3-second Boss Domain Expansion invocation
            float rise = Math.min(1.0f, t * 2.0f);
            float ease = 1.0f - (1.0f - rise) * (1.0f - rise) * (1.0f - rise);
            float drop = t > 0.90f ? (t - 0.90f) / 0.10f : 0.0f;
            yOff -= (0.95f * ease * (1.0f - drop * 0.65f)) + MathHelper.sin(age * 0.25f) * 0.07f * ease;
            float trem = MathHelper.sin(age * 2.6f) * 0.035f * Math.min(1.0f, t * 1.5f);
            GlStateManager.translate(trem, 0.0f, -trem * 0.6f);
        }
        if (yOff != 0.0f) {
            GlStateManager.translate((float)0.0f, (float)yOff, (float)0.0f);
        }
        GlStateManager.scale((float)this.sx, (float)this.sy, (float)this.sz);
        if (clip) {
            MobAnimClient.applyStateRoot(this.boss, move, state, age, start, dur);
        }
        MobAnimClient.applyRoot(entity, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return this.texture;
    }
}

