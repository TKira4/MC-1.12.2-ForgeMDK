/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import net.minecraft.client.particle.Particle;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class FxParticle
extends Particle {
    public static final int SPARK = 0;
    public static final int GLOW = 1;
    public static final int SMOKE = 2;
    public static final int SPELL = 3;
    public static final int FLAME = 4;
    public static final int CRIT = 5;
    public static final int RUNE = 6;
    public static final int BUBBLE = 7;
    public static final int HEART = 8;
    public static final int DOT = 9;
    private final int sheet;
    private boolean glow = true;
    private boolean fade = true;
    private float shrink = 1.0f;
    private float baseScale;
    private float drag = 0.91f;
    private float r2 = -1.0f;
    private float g2;
    private float b2;
    private float r1;
    private float g1;
    private float b1;
    private float alpha0 = 1.0f;

    public FxParticle(World w, double x, double y, double z, double vx, double vy, double vz, int sheet) {
        super(w, x, y, z, 0.0, 0.0, 0.0);
        this.motionX = vx;
        this.motionY = vy;
        this.motionZ = vz;
        this.sheet = sheet;
        this.particleGravity = 0.0f;
        this.canCollide = false;
        this.baseScale = 1.0f;
        this.particleScale = 1.0f;
        this.particleMaxAge = 10;
        this.setFrame(0.0f);
        if (sheet == 6) {
            this.setParticleTextureIndex(208 + this.rand.nextInt(26));
        }
    }

    public FxParticle color(float[] c) {
        return this.color(c[0], c[1], c[2]);
    }

    public FxParticle color(float r, float g, float b) {
        this.r1 = r;
        this.g1 = g;
        this.b1 = b;
        this.setRBGColorF(r, g, b);
        return this;
    }

    public FxParticle toColor(float[] c) {
        this.r2 = c[0];
        this.g2 = c[1];
        this.b2 = c[2];
        return this;
    }

    public FxParticle scale(float s) {
        this.baseScale = s;
        this.particleScale = s;
        return this;
    }

    public FxParticle life(int ticks) {
        this.particleMaxAge = Math.max(1, ticks);
        return this;
    }

    public FxParticle gravity(float g) {
        this.particleGravity = g;
        return this;
    }

    public FxParticle drag(float d) {
        this.drag = d;
        return this;
    }

    public FxParticle glow(boolean g) {
        this.glow = g;
        return this;
    }

    public FxParticle fade(boolean f) {
        this.fade = f;
        return this;
    }

    public FxParticle shrink(float endScale) {
        this.shrink = endScale;
        return this;
    }

    public FxParticle alpha(float a) {
        this.alpha0 = a;
        this.setAlphaF(a);
        return this;
    }

    public FxParticle collide(boolean c) {
        this.canCollide = c;
        return this;
    }

    private void setFrame(float t) {
        switch (this.sheet) {
            case 0: {
                this.setParticleTextureIndex(160 + Math.min(7, (int)(t * 8.0f)));
                break;
            }
            case 1: {
                this.setParticleTextureIndex(176 + Math.min(7, (int)(t * 8.0f)));
                break;
            }
            case 2: {
                this.setParticleTextureIndex(7 - Math.min(7, (int)(t * 8.0f)));
                break;
            }
            case 3: {
                this.setParticleTextureIndex(128 + Math.min(7, (int)(t * 8.0f)));
                break;
            }
            case 4: {
                this.setParticleTextureIndex(48);
                break;
            }
            case 5: {
                this.setParticleTextureIndex(65);
                break;
            }
            case 7: {
                this.setParticleTextureIndex(32);
                break;
            }
            case 8: {
                this.setParticleTextureIndex(80);
                break;
            }
            case 9: {
                this.setParticleTextureIndex(0);
                break;
            }
        }
    }

    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        float t = (float)this.particleAge / (float)this.particleMaxAge;
        this.setFrame(t);
        this.motionY -= 0.04 * (double)this.particleGravity;
        this.move(this.motionX, this.motionY, this.motionZ);
        this.motionX *= (double)this.drag;
        this.motionY *= (double)this.drag;
        this.motionZ *= (double)this.drag;
        this.particleScale = this.baseScale * (1.0f + (this.shrink - 1.0f) * t);
        if (this.fade) {
            float a = t < 0.6f ? 1.0f : 1.0f - (t - 0.6f) / 0.4f;
            this.setAlphaF(this.alpha0 * Math.max(0.0f, a));
        }
        if (this.r2 >= 0.0f) {
            this.setRBGColorF(this.r1 + (this.r2 - this.r1) * t, this.g1 + (this.g2 - this.g1) * t, this.b1 + (this.b2 - this.b1) * t);
        }
    }

    public int getBrightnessForRender(float partialTicks) {
        return this.glow ? 0xF000F0 : super.getBrightnessForRender(partialTicks);
    }
}

