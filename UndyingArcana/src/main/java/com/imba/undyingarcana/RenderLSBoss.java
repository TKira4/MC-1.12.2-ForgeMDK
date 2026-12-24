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
    private static final ResourceLocation CRUMBLE = new ResourceLocation("textures/entity/enderdragon/dragon_exploding.png");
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
        if (state == EntityLSBoss.ANIM_DEATH) {
            // no more floating
            yOff *= Math.max(0.0f, 1.0f - t * 4.0f);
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

    /** How much of the body is missing: it forms during some entrances and crumbles over the second half of a death. */
    private float gone(T e, float partialTicks) {
        int state;
        float t;
        if (e instanceof EntityLSBoss) {
            EntityLSBoss b = (EntityLSBoss) e;
            state = b.animState();
            t = (e.ticksExisted + partialTicks - b.animStart()) / b.animDur();
        } else if (e instanceof EntityZombieWarlord) {
            EntityZombieWarlord b = (EntityZombieWarlord) e;
            state = b.animState();
            t = (e.ticksExisted + partialTicks - b.animStart()) / b.animDur();
        } else {
            return 0.0f;
        }
        if (state == EntityLSBoss.ANIM_DEATH) {
            return MathHelper.clamp((t - 0.52f) / 0.42f, 0.0f, 1.0f);
        }
        if (e.deathTime > 10 && !(e instanceof EntityLSBoss && ((EntityLSBoss) e).isLesser())) {
            return 1.0f; // its death has run out: never whole again
        }
        float forms = state == EntityLSBoss.ANIM_ARRIVE ? BossStage.forms(this.boss) : 0.0f;
        return forms > 0.0f ? MathHelper.clamp(1.0f - t / forms, 0.0f, 1.0f) : 0.0f;
    }

    /** Its clip lays it down; the game's own tipping over stays out of it. */
    @Override
    protected float getDeathMaxRotation(T e) {
        return e instanceof EntityLSBoss && ((EntityLSBoss) e).isLesser() ? super.getDeathMaxRotation(e) : 0.0f;
    }

    /** The red of a blow, not of a whole death. */
    @Override
    protected boolean setBrightness(T e, float partialTicks, boolean combine) {
        return (e.deathTime <= 5 || e instanceof EntityLSBoss && ((EntityLSBoss) e).isLesser()) && super.setBrightness(e, partialTicks, combine);
    }

    /**
     * Crumbling, by the way the game burns up its dragon: a first pass writes only the depth of the parts still there
     * (by the noise in the dragon's texture), the body is drawn where that depth is, and an edge glows around the holes.
     */
    @Override
    protected void renderModel(T e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, float scale) {
        float gone = this.gone(e, net.minecraft.client.Minecraft.getMinecraft().getRenderPartialTicks());
        if (gone <= 0.0f || e.isInvisible()) {
            super.renderModel(e, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
            return;
        }
        if (gone >= 1.0f) {
            return;
        }
        // the noise is mostly between 0.1 and 0.9
        float cut = 0.08f + gone * 0.86f;
        GlStateManager.pushMatrix();
        GlStateManager.enableAlpha();
        this.bindTexture(CRUMBLE);
        GlStateManager.colorMask(false, false, false, false);
        GlStateManager.alphaFunc(516, cut);
        this.mainModel.render(e, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.alphaFunc(516, 0.1f);
        GlStateManager.depthFunc(514);
        super.renderModel(e, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
        // the glowing edge: a little more of the noise, only where the body is not
        GlStateManager.depthFunc(513);
        GlStateManager.alphaFunc(516, Math.max(0.02f, cut - 0.09f));
        this.bindTexture(CRUMBLE);
        float[] c = FxClient.palette(e instanceof EntityLSBoss ? ((EntityLSBoss) e).fxElement() : Fx.BLOOD, 0);
        float bx = net.minecraft.client.renderer.OpenGlHelper.lastBrightnessX, by = net.minecraft.client.renderer.OpenGlHelper.lastBrightnessY;
        net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        // colour from the element alone: the texture gives only the shape
        GlStateManager.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        net.minecraft.client.renderer.GlStateManager.glTexEnvi(8960, 8704, 34160);
        net.minecraft.client.renderer.GlStateManager.glTexEnvi(8960, 34161, 7681);
        net.minecraft.client.renderer.GlStateManager.glTexEnvi(8960, 34176, 34167);
        GlStateManager.color(c[0], c[1], c[2], 1.0f);
        this.mainModel.render(e, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        net.minecraft.client.renderer.GlStateManager.glTexEnvi(8960, 34161, 8448);
        net.minecraft.client.renderer.GlStateManager.glTexEnvi(8960, 34176, 5890);
        net.minecraft.client.renderer.GlStateManager.glTexEnvi(8960, 8704, 8448);
        GlStateManager.disableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableLighting();
        net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, bx, by);
        GlStateManager.alphaFunc(516, 0.1f);
        GlStateManager.depthFunc(515);
        GlStateManager.popMatrix();
    }

    /** The glow of eyes and runes, held weapons and the aura: only on a whole body. */
    @Override
    protected void renderLayers(T e, float limbSwing, float limbSwingAmount, float partialTicks, float age, float yaw, float pitch, float scale) {
        if (this.gone(e, partialTicks) <= 0.0f) {
            super.renderLayers(e, limbSwing, limbSwingAmount, partialTicks, age, yaw, pitch, scale);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return this.texture;
    }
}

