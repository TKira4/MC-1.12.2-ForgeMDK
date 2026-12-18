/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityZombieWarlord;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class ModelLSBoss
extends ModelBiped {
    private final String boss;
    /** The Fallen Seraph's wings (flap slowly). */
    private ModelRenderer wingL, wingR;

    public ModelLSBoss(String boss) {
        super(0.0f, 0.0f, 128, 64);
        ModelRenderer r18;
        ModelRenderer r17;
        ModelRenderer r16;
        ModelRenderer r15;
        ModelRenderer r14;
        ModelRenderer r13;
        ModelRenderer r12;
        ModelRenderer r11;
        ModelRenderer r10;
        ModelRenderer r9;
        ModelRenderer r8;
        ModelRenderer r7;
        ModelRenderer r6;
        ModelRenderer r5;
        ModelRenderer r4;
        ModelRenderer r3;
        ModelRenderer r2;
        ModelRenderer r1;
        this.boss = boss;
        this.bipedHeadwear.showModel = false;
        if ("infernal_brute".equals(boss)) {
            r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(4.6f, -6.5f, -1.0f);
            r1.addBox(-1.0f, -3.0f, -1.0f, 2, 3, 2, 0.0f);
            r1.rotateAngleX = -0.3491f;
            r1.rotateAngleY = 0.0f;
            r1.rotateAngleZ = 1.0472f;
            this.bipedHead.addChild(r1);
            r2 = new ModelRenderer(this, 72, 0);
            r2.setRotationPoint(0.0f, -2.5f, 0.0f);
            r2.addBox(-1.0f, -2.5f, -1.0f, 2, 3, 2, 0.0f);
            r2.rotateAngleX = -0.4363f;
            r2.rotateAngleY = 0.0f;
            r2.rotateAngleZ = 0.3491f;
            r1.addChild(r2);
            r3 = new ModelRenderer(this, 80, 0);
            r3.setRotationPoint(0.0f, -2.5f, 0.5f);
            r3.addBox(-0.5f, -2.0f, -0.5f, 1, 2, 1, 0.0f);
            r3.rotateAngleX = -0.3491f;
            r3.rotateAngleY = 0.0f;
            r3.rotateAngleZ = 0.3491f;
            r2.addChild(r3);
            r4 = new ModelRenderer(this, 64, 0);
            r4.setRotationPoint(-4.6f, -6.5f, -1.0f);
            r4.addBox(-1.0f, -3.0f, -1.0f, 2, 3, 2, 0.0f);
            r4.rotateAngleX = -0.3491f;
            r4.rotateAngleY = 0.0f;
            r4.rotateAngleZ = -1.0472f;
            this.bipedHead.addChild(r4);
            r5 = new ModelRenderer(this, 72, 0);
            r5.setRotationPoint(0.0f, -2.5f, 0.0f);
            r5.addBox(-1.0f, -2.5f, -1.0f, 2, 3, 2, 0.0f);
            r5.rotateAngleX = -0.4363f;
            r5.rotateAngleY = 0.0f;
            r5.rotateAngleZ = -0.3491f;
            r4.addChild(r5);
            r6 = new ModelRenderer(this, 80, 0);
            r6.setRotationPoint(0.0f, -2.5f, 0.5f);
            r6.addBox(-0.5f, -2.0f, -0.5f, 1, 2, 1, 0.0f);
            r6.rotateAngleX = -0.3491f;
            r6.rotateAngleY = 0.0f;
            r6.rotateAngleZ = -0.3491f;
            r5.addChild(r6);
            r7 = new ModelRenderer(this, 84, 0);
            r7.setRotationPoint(0.0f, 0.0f, 0.0f);
            r7.addBox(-5.0f, -3.6f, -3.5f, 6, 3, 7, 0.0f);
            this.bipedRightArm.addChild(r7);
            r8 = new ModelRenderer(this, 110, 0);
            r8.setRotationPoint(-3.5f, -3.6f, -1.8f);
            r8.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r8.rotateAngleX = 0.0f;
            r8.rotateAngleY = 0.0f;
            r8.rotateAngleZ = -0.4363f;
            r7.addChild(r8);
            r9 = new ModelRenderer(this, 110, 0);
            r9.setRotationPoint(-3.5f, -3.6f, 1.8f);
            r9.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r9.rotateAngleX = 0.0f;
            r9.rotateAngleY = 0.0f;
            r9.rotateAngleZ = -0.4363f;
            r7.addChild(r9);
            r10 = new ModelRenderer(this, 110, 0);
            r10.setRotationPoint(-1.2f, -3.6f, 0.0f);
            r10.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r10.rotateAngleX = 0.0f;
            r10.rotateAngleY = 0.0f;
            r10.rotateAngleZ = -0.1396f;
            r7.addChild(r10);
            r11 = new ModelRenderer(this, 84, 0);
            r11.mirror = true;
            r11.setRotationPoint(0.0f, 0.0f, 0.0f);
            r11.addBox(-1.0f, -3.6f, -3.5f, 6, 3, 7, 0.0f);
            this.bipedLeftArm.addChild(r11);
            r12 = new ModelRenderer(this, 110, 0);
            r12.setRotationPoint(3.5f, -3.6f, -1.8f);
            r12.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r12.rotateAngleX = 0.0f;
            r12.rotateAngleY = 0.0f;
            r12.rotateAngleZ = 0.4363f;
            r11.addChild(r12);
            r13 = new ModelRenderer(this, 110, 0);
            r13.setRotationPoint(3.5f, -3.6f, 1.8f);
            r13.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r13.rotateAngleX = 0.0f;
            r13.rotateAngleY = 0.0f;
            r13.rotateAngleZ = 0.4363f;
            r11.addChild(r13);
            r14 = new ModelRenderer(this, 110, 0);
            r14.setRotationPoint(1.2f, -3.6f, 0.0f);
            r14.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r14.rotateAngleX = 0.0f;
            r14.rotateAngleY = 0.0f;
            r14.rotateAngleZ = 0.1396f;
            r11.addChild(r14);
            r15 = new ModelRenderer(this, 64, 10);
            r15.setRotationPoint(0.0f, 0.0f, 0.0f);
            r15.addBox(-3.5f, 7.5f, -2.5f, 5, 4, 5, 0.0f);
            this.bipedRightArm.addChild(r15);
            r16 = new ModelRenderer(this, 64, 10);
            r16.mirror = true;
            r16.setRotationPoint(0.0f, 0.0f, 0.0f);
            r16.addBox(-1.5f, 7.5f, -2.5f, 5, 4, 5, 0.0f);
            this.bipedLeftArm.addChild(r16);
            r17 = new ModelRenderer(this, 84, 10);
            r17.setRotationPoint(0.0f, 0.0f, 0.0f);
            r17.addBox(-4.5f, 0.5f, -3.0f, 9, 7, 1, 0.0f);
            this.bipedBody.addChild(r17);
            r18 = new ModelRenderer(this, 104, 10);
            r18.setRotationPoint(0.0f, 1.0f, 2.5f);
            r18.addBox(-1.0f, -4.0f, 0.0f, 2, 4, 2, 0.0f);
            r18.rotateAngleX = -0.4363f;
            r18.rotateAngleY = 0.0f;
            r18.rotateAngleZ = 0.0f;
            this.bipedBody.addChild(r18);
            ModelRenderer r19 = new ModelRenderer(this, 112, 10);
            r19.setRotationPoint(0.0f, -4.0f, 1.0f);
            r19.addBox(-0.5f, -3.0f, 0.0f, 1, 3, 1, 0.0f);
            r19.rotateAngleX = -0.2618f;
            r19.rotateAngleY = 0.0f;
            r19.rotateAngleZ = 0.0f;
            r18.addChild(r19);
            ModelRenderer r20 = new ModelRenderer(this, 104, 10);
            r20.setRotationPoint(-2.5f, 3.0f, 2.5f);
            r20.addBox(-1.0f, -4.0f, 0.0f, 2, 4, 2, 0.0f);
            r20.rotateAngleX = -0.4363f;
            r20.rotateAngleY = 0.0f;
            r20.rotateAngleZ = -0.3491f;
            this.bipedBody.addChild(r20);
            ModelRenderer r21 = new ModelRenderer(this, 104, 10);
            r21.setRotationPoint(2.5f, 3.0f, 2.5f);
            r21.addBox(-1.0f, -4.0f, 0.0f, 2, 4, 2, 0.0f);
            r21.rotateAngleX = -0.4363f;
            r21.rotateAngleY = 0.0f;
            r21.rotateAngleZ = 0.3491f;
            this.bipedBody.addChild(r21);
        }
        if ("frost_lich".equals(boss) || "mirror_lich".equals(boss)) {
            r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(0.0f, 0.0f, 0.0f);
            r1.addBox(-4.6f, -9.4f, -4.6f, 9, 1, 9, 0.0f);
            this.bipedHead.addChild(r1);
            r2 = new ModelRenderer(this, 100, 0);
            r2.setRotationPoint(0.0f, 0.0f, 0.0f);
            r2.addBox(-4.3f, -12.4f, -4.6f, 1, 3, 1, 0.0f);
            this.bipedHead.addChild(r2);
            r3 = new ModelRenderer(this, 104, 0);
            r3.setRotationPoint(0.0f, 0.0f, 0.0f);
            r3.addBox(-0.5f, -14.0f, -4.6f, 1, 5, 1, 0.0f);
            this.bipedHead.addChild(r3);
            r4 = new ModelRenderer(this, 100, 0);
            r4.setRotationPoint(0.0f, 0.0f, 0.0f);
            r4.addBox(3.3f, -12.4f, -4.6f, 1, 3, 1, 0.0f);
            this.bipedHead.addChild(r4);
            r5 = new ModelRenderer(this, 108, 0);
            r5.setRotationPoint(0.0f, 0.0f, 0.0f);
            r5.addBox(-2.5f, -11.4f, -4.6f, 1, 2, 1, 0.0f);
            this.bipedHead.addChild(r5);
            r6 = new ModelRenderer(this, 108, 0);
            r6.setRotationPoint(0.0f, 0.0f, 0.0f);
            r6.addBox(1.5f, -11.4f, -4.6f, 1, 2, 1, 0.0f);
            this.bipedHead.addChild(r6);
            r7 = new ModelRenderer(this, 64, 10);
            r7.setRotationPoint(0.0f, 0.0f, 0.0f);
            r7.addBox(-5.0f, -1.5f, -3.0f, 10, 3, 6, 0.0f);
            this.bipedBody.addChild(r7);
            r8 = new ModelRenderer(this, 96, 10);
            r8.setRotationPoint(0.0f, 11.5f, 0.0f);
            r8.addBox(-4.6f, 0.0f, -3.0f, 9, 10, 6, 0.0f);
            r8.rotateAngleX = -0.0698f;
            r8.rotateAngleY = 0.0f;
            r8.rotateAngleZ = 0.0f;
            this.bipedBody.addChild(r8);
            r9 = new ModelRenderer(this, 64, 26);
            r9.setRotationPoint(0.0f, 7.0f, 0.0f);
            r9.addBox(-5.6f, 0.0f, -3.8f, 11, 4, 8, 0.0f);
            r8.addChild(r9);
            r10 = new ModelRenderer(this, 102, 26);
            r10.setRotationPoint(0.0f, 0.0f, 0.0f);
            r10.addBox(-4.6f, -8.8f, 4.0f, 9, 9, 1, 0.0f);
            this.bipedHead.addChild(r10);
            r11 = new ModelRenderer(this, 64, 38);
            r11.setRotationPoint(0.0f, 0.0f, 0.0f);
            r11.addBox(-4.6f, -9.0f, -4.6f, 9, 1, 9, 0.0f);
            this.bipedHead.addChild(r11);
            r12 = new ModelRenderer(this, 100, 38);
            r12.setRotationPoint(-2.0f, -2.5f, 0.0f);
            r12.addBox(-1.0f, -5.0f, -1.0f, 2, 5, 2, 0.0f);
            r12.rotateAngleX = 0.0f;
            r12.rotateAngleY = 0.0f;
            r12.rotateAngleZ = -0.3491f;
            this.bipedRightArm.addChild(r12);
            r13 = new ModelRenderer(this, 100, 38);
            r13.mirror = true;
            r13.setRotationPoint(2.0f, -2.5f, 0.0f);
            r13.addBox(-1.0f, -5.0f, -1.0f, 2, 5, 2, 0.0f);
            r13.rotateAngleX = 0.0f;
            r13.rotateAngleY = 0.0f;
            r13.rotateAngleZ = 0.3491f;
            this.bipedLeftArm.addChild(r13);
        }
        if ("void_stalker".equals(boss)) {
            r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(2.5f, -7.5f, 1.0f);
            r1.addBox(-0.5f, -5.0f, -0.5f, 1, 5, 1, 0.0f);
            r1.rotateAngleX = -0.6109f;
            r1.rotateAngleY = 0.0f;
            r1.rotateAngleZ = 0.2618f;
            this.bipedHead.addChild(r1);
            r2 = new ModelRenderer(this, 68, 0);
            r2.setRotationPoint(0.0f, -5.0f, 0.0f);
            r2.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r2.rotateAngleX = -0.5236f;
            r2.rotateAngleY = 0.0f;
            r2.rotateAngleZ = 0.0f;
            r1.addChild(r2);
            r3 = new ModelRenderer(this, 64, 0);
            r3.setRotationPoint(-2.5f, -7.5f, 1.0f);
            r3.addBox(-0.5f, -5.0f, -0.5f, 1, 5, 1, 0.0f);
            r3.rotateAngleX = -0.6109f;
            r3.rotateAngleY = 0.0f;
            r3.rotateAngleZ = -0.2618f;
            this.bipedHead.addChild(r3);
            r4 = new ModelRenderer(this, 68, 0);
            r4.setRotationPoint(0.0f, -5.0f, 0.0f);
            r4.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r4.rotateAngleX = -0.5236f;
            r4.rotateAngleY = 0.0f;
            r4.rotateAngleZ = 0.0f;
            r3.addChild(r4);
            r5 = new ModelRenderer(this, 72, 0);
            r5.setRotationPoint(-2.5f, -2.0f, 0.0f);
            r5.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r5.rotateAngleX = 0.0f;
            r5.rotateAngleY = 0.0f;
            r5.rotateAngleZ = -0.5236f;
            this.bipedRightArm.addChild(r5);
            r6 = new ModelRenderer(this, 72, 0);
            r6.setRotationPoint(-2.5f, -1.5f, -1.5f);
            r6.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r6.rotateAngleX = -0.3491f;
            r6.rotateAngleY = 0.0f;
            r6.rotateAngleZ = -0.6109f;
            this.bipedRightArm.addChild(r6);
            r7 = new ModelRenderer(this, 72, 0);
            r7.setRotationPoint(-2.5f, -1.5f, 1.5f);
            r7.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r7.rotateAngleX = 0.3491f;
            r7.rotateAngleY = 0.0f;
            r7.rotateAngleZ = -0.6109f;
            this.bipedRightArm.addChild(r7);
            r8 = new ModelRenderer(this, 72, 0);
            r8.setRotationPoint(2.5f, -2.0f, 0.0f);
            r8.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r8.rotateAngleX = 0.0f;
            r8.rotateAngleY = 0.0f;
            r8.rotateAngleZ = 0.5236f;
            this.bipedLeftArm.addChild(r8);
            r9 = new ModelRenderer(this, 72, 0);
            r9.setRotationPoint(2.5f, -1.5f, -1.5f);
            r9.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r9.rotateAngleX = -0.3491f;
            r9.rotateAngleY = 0.0f;
            r9.rotateAngleZ = 0.6109f;
            this.bipedLeftArm.addChild(r9);
            r10 = new ModelRenderer(this, 72, 0);
            r10.setRotationPoint(2.5f, -1.5f, 1.5f);
            r10.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r10.rotateAngleX = 0.3491f;
            r10.rotateAngleY = 0.0f;
            r10.rotateAngleZ = 0.6109f;
            this.bipedLeftArm.addChild(r10);
            r11 = new ModelRenderer(this, 76, 0);
            r11.setRotationPoint(-2.5f, 10.0f, -1.5f);
            r11.addBox(-0.5f, 0.0f, -0.5f, 1, 3, 1, 0.0f);
            r11.rotateAngleX = -0.2618f;
            r11.rotateAngleY = 0.0f;
            r11.rotateAngleZ = 0.0f;
            this.bipedRightArm.addChild(r11);
            r12 = new ModelRenderer(this, 76, 0);
            r12.setRotationPoint(-1.0f, 10.0f, -1.5f);
            r12.addBox(-0.5f, 0.0f, -0.5f, 1, 3, 1, 0.0f);
            r12.rotateAngleX = -0.2618f;
            r12.rotateAngleY = 0.0f;
            r12.rotateAngleZ = 0.0f;
            this.bipedRightArm.addChild(r12);
            r13 = new ModelRenderer(this, 76, 0);
            r13.setRotationPoint(2.5f, 10.0f, -1.5f);
            r13.addBox(-0.5f, 0.0f, -0.5f, 1, 3, 1, 0.0f);
            r13.rotateAngleX = -0.2618f;
            r13.rotateAngleY = 0.0f;
            r13.rotateAngleZ = 0.0f;
            this.bipedLeftArm.addChild(r13);
            r14 = new ModelRenderer(this, 76, 0);
            r14.setRotationPoint(1.0f, 10.0f, -1.5f);
            r14.addBox(-0.5f, 0.0f, -0.5f, 1, 3, 1, 0.0f);
            r14.rotateAngleX = -0.2618f;
            r14.rotateAngleY = 0.0f;
            r14.rotateAngleZ = 0.0f;
            this.bipedLeftArm.addChild(r14);
            r15 = new ModelRenderer(this, 80, 0);
            r15.setRotationPoint(-2.5f, 2.0f, 2.0f);
            r15.addBox(-0.5f, 0.0f, -0.5f, 1, 11, 1, 0.0f);
            r15.rotateAngleX = 0.4363f;
            r15.rotateAngleY = 0.0f;
            r15.rotateAngleZ = 0.1745f;
            this.bipedBody.addChild(r15);
            r16 = new ModelRenderer(this, 80, 0);
            r16.setRotationPoint(-0.8f, 1.0f, 2.0f);
            r16.addBox(-0.5f, 0.0f, -0.5f, 1, 11, 1, 0.0f);
            r16.rotateAngleX = 0.5585f;
            r16.rotateAngleY = 0.0f;
            r16.rotateAngleZ = 0.0524f;
            this.bipedBody.addChild(r16);
            r17 = new ModelRenderer(this, 80, 0);
            r17.setRotationPoint(0.8f, 1.0f, 2.0f);
            r17.addBox(-0.5f, 0.0f, -0.5f, 1, 11, 1, 0.0f);
            r17.rotateAngleX = 0.5585f;
            r17.rotateAngleY = 0.0f;
            r17.rotateAngleZ = -0.0524f;
            this.bipedBody.addChild(r17);
            r18 = new ModelRenderer(this, 80, 0);
            r18.setRotationPoint(2.5f, 2.0f, 2.0f);
            r18.addBox(-0.5f, 0.0f, -0.5f, 1, 11, 1, 0.0f);
            r18.rotateAngleX = 0.4363f;
            r18.rotateAngleY = 0.0f;
            r18.rotateAngleZ = -0.1745f;
            this.bipedBody.addChild(r18);
        }
        if ("plague_mother".equals(boss)) {
            r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(0.0f, 1.0f, 2.0f);
            r1.addBox(-4.5f, 0.0f, 0.0f, 9, 9, 6, 0.0f);
            this.bipedBody.addChild(r1);
            r2 = new ModelRenderer(this, 94, 0);
            r2.setRotationPoint(0.0f, 4.0f, -2.0f);
            r2.addBox(-4.5f, 0.0f, -3.0f, 9, 7, 3, 0.0f);
            this.bipedBody.addChild(r2);
            r3 = new ModelRenderer(this, 64, 15);
            r3.setRotationPoint(-1.5f, 1.0f, 0.0f);
            r3.addBox(-2.0f, -1.0f, -2.0f, 3, 3, 3, 0.0f);
            this.bipedRightArm.addChild(r3);
            r4 = new ModelRenderer(this, 64, 15);
            r4.mirror = true;
            r4.setRotationPoint(1.5f, 1.0f, 0.0f);
            r4.addBox(-1.0f, -1.0f, -2.0f, 3, 3, 3, 0.0f);
            this.bipedLeftArm.addChild(r4);
            r5 = new ModelRenderer(this, 76, 15);
            r5.setRotationPoint(2.0f, -8.0f, 0.0f);
            r5.addBox(-1.5f, -2.0f, -1.5f, 3, 2, 3, 0.0f);
            this.bipedHead.addChild(r5);
            r6 = new ModelRenderer(this, 64, 15);
            r6.setRotationPoint(-3.0f, 9.0f, 1.0f);
            r6.addBox(-1.5f, -1.5f, -1.5f, 3, 3, 3, 0.0f);
            this.bipedBody.addChild(r6);
        }
        if ("bone_colossus".equals(boss)) {
            r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(4.6f, -6.5f, -1.0f);
            r1.addBox(-1.0f, -3.0f, -1.0f, 2, 3, 2, 0.0f);
            r1.rotateAngleX = -0.3491f;
            r1.rotateAngleY = 0.0f;
            r1.rotateAngleZ = 1.0472f;
            this.bipedHead.addChild(r1);
            r2 = new ModelRenderer(this, 72, 0);
            r2.setRotationPoint(0.0f, -2.5f, 0.0f);
            r2.addBox(-1.0f, -2.5f, -1.0f, 2, 3, 2, 0.0f);
            r2.rotateAngleX = -0.4363f;
            r2.rotateAngleY = 0.0f;
            r2.rotateAngleZ = 0.3491f;
            r1.addChild(r2);
            r3 = new ModelRenderer(this, 80, 0);
            r3.setRotationPoint(0.0f, -2.5f, 0.5f);
            r3.addBox(-0.5f, -2.0f, -0.5f, 1, 2, 1, 0.0f);
            r3.rotateAngleX = -0.3491f;
            r3.rotateAngleY = 0.0f;
            r3.rotateAngleZ = 0.3491f;
            r2.addChild(r3);
            r4 = new ModelRenderer(this, 64, 0);
            r4.setRotationPoint(-4.6f, -6.5f, -1.0f);
            r4.addBox(-1.0f, -3.0f, -1.0f, 2, 3, 2, 0.0f);
            r4.rotateAngleX = -0.3491f;
            r4.rotateAngleY = 0.0f;
            r4.rotateAngleZ = -1.0472f;
            this.bipedHead.addChild(r4);
            r5 = new ModelRenderer(this, 72, 0);
            r5.setRotationPoint(0.0f, -2.5f, 0.0f);
            r5.addBox(-1.0f, -2.5f, -1.0f, 2, 3, 2, 0.0f);
            r5.rotateAngleX = -0.4363f;
            r5.rotateAngleY = 0.0f;
            r5.rotateAngleZ = -0.3491f;
            r4.addChild(r5);
            r6 = new ModelRenderer(this, 80, 0);
            r6.setRotationPoint(0.0f, -2.5f, 0.5f);
            r6.addBox(-0.5f, -2.0f, -0.5f, 1, 2, 1, 0.0f);
            r6.rotateAngleX = -0.3491f;
            r6.rotateAngleY = 0.0f;
            r6.rotateAngleZ = -0.3491f;
            r5.addChild(r6);
            r7 = new ModelRenderer(this, 84, 0);
            r7.setRotationPoint(0.0f, 0.0f, 0.0f);
            r7.addBox(-4.5f, 2.0f, -3.0f, 9, 1, 1, 0.0f);
            this.bipedBody.addChild(r7);
            r8 = new ModelRenderer(this, 84, 0);
            r8.setRotationPoint(0.0f, 0.0f, 0.0f);
            r8.addBox(-4.5f, 4.0f, -3.0f, 9, 1, 1, 0.0f);
            this.bipedBody.addChild(r8);
            r9 = new ModelRenderer(this, 84, 0);
            r9.setRotationPoint(0.0f, 0.0f, 0.0f);
            r9.addBox(-4.5f, 6.0f, -3.0f, 9, 1, 1, 0.0f);
            this.bipedBody.addChild(r9);
            r10 = new ModelRenderer(this, 104, 0);
            r10.setRotationPoint(0.0f, 2.0f, 2.5f);
            r10.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r10.rotateAngleX = -1.0472f;
            r10.rotateAngleY = 0.0f;
            r10.rotateAngleZ = 0.0f;
            this.bipedBody.addChild(r10);
            r11 = new ModelRenderer(this, 104, 0);
            r11.setRotationPoint(0.0f, 5.0f, 2.5f);
            r11.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r11.rotateAngleX = -1.0472f;
            r11.rotateAngleY = 0.0f;
            r11.rotateAngleZ = 0.0f;
            this.bipedBody.addChild(r11);
            r12 = new ModelRenderer(this, 104, 0);
            r12.setRotationPoint(0.0f, 8.0f, 2.5f);
            r12.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r12.rotateAngleX = -1.0472f;
            r12.rotateAngleY = 0.0f;
            r12.rotateAngleZ = 0.0f;
            this.bipedBody.addChild(r12);
            r13 = new ModelRenderer(this, 64, 5);
            r13.setRotationPoint(2.5f, 4.0f, 0.0f);
            r13.addBox(0.0f, -4.0f, -5.0f, 1, 10, 10, 0.0f);
            this.bipedLeftArm.addChild(r13);
            r14 = new ModelRenderer(this, 86, 5);
            r14.setRotationPoint(-1.0f, 9.0f, 0.0f);
            r14.addBox(-1.0f, 0.0f, -1.0f, 2, 8, 2, 0.0f);
            r14.rotateAngleX = -0.5236f;
            r14.rotateAngleY = 0.0f;
            r14.rotateAngleZ = 0.0f;
            this.bipedRightArm.addChild(r14);
            r15 = new ModelRenderer(this, 94, 5);
            r15.setRotationPoint(0.0f, 8.0f, 0.0f);
            r15.addBox(-2.0f, 0.0f, -2.0f, 4, 4, 4, 0.0f);
            r14.addChild(r15);
        }
        if ("thunder_warden".equals(boss)) {
            r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(-1.0f, -2.0f, 0.0f);
            r1.addBox(-4.0f, -3.0f, -3.0f, 5, 4, 6, 0.0f);
            this.bipedRightArm.addChild(r1);
            r2 = new ModelRenderer(this, 64, 0);
            r2.mirror = true;
            r2.setRotationPoint(1.0f, -2.0f, 0.0f);
            r2.addBox(-1.0f, -3.0f, -3.0f, 5, 4, 6, 0.0f);
            this.bipedLeftArm.addChild(r2);
            r3 = new ModelRenderer(this, 86, 0);
            r3.setRotationPoint(0.0f, 0.0f, 0.0f);
            r3.addBox(-2.0f, 3.0f, -3.0f, 4, 4, 1, 0.0f);
            this.bipedBody.addChild(r3);
            r4 = new ModelRenderer(this, 96, 0);
            r4.setRotationPoint(-2.5f, -8.0f, 0.0f);
            r4.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r4.rotateAngleX = 0.0f;
            r4.rotateAngleY = 0.0f;
            r4.rotateAngleZ = -0.3142f;
            this.bipedHead.addChild(r4);
            r5 = new ModelRenderer(this, 96, 0);
            r5.setRotationPoint(2.5f, -8.0f, 0.0f);
            r5.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r5.rotateAngleX = 0.0f;
            r5.rotateAngleY = 0.0f;
            r5.rotateAngleZ = 0.3142f;
            this.bipedHead.addChild(r5);
            r6 = new ModelRenderer(this, 100, 0);
            r6.setRotationPoint(0.0f, -8.0f, 0.0f);
            r6.addBox(-0.5f, -6.0f, -0.5f, 1, 6, 1, 0.0f);
            this.bipedHead.addChild(r6);
            r7 = new ModelRenderer(this, 96, 0);
            r7.setRotationPoint(-2.0f, 2.0f, 2.0f);
            r7.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r7.rotateAngleX = -0.6109f;
            r7.rotateAngleY = 0.0f;
            r7.rotateAngleZ = -0.2618f;
            this.bipedBody.addChild(r7);
            r8 = new ModelRenderer(this, 96, 0);
            r8.setRotationPoint(2.0f, 2.0f, 2.0f);
            r8.addBox(-0.5f, -4.0f, -0.5f, 1, 4, 1, 0.0f);
            r8.rotateAngleX = -0.6109f;
            r8.rotateAngleY = 0.0f;
            r8.rotateAngleZ = 0.2618f;
            this.bipedBody.addChild(r8);
            r9 = new ModelRenderer(this, 104, 0);
            r9.setRotationPoint(0.0f, 0.0f, 0.0f);
            r9.addBox(-3.5f, 8.0f, -2.5f, 5, 4, 5, 0.0f);
            this.bipedRightArm.addChild(r9);
            r10 = new ModelRenderer(this, 104, 0);
            r10.mirror = true;
            r10.setRotationPoint(0.0f, 0.0f, 0.0f);
            r10.addBox(-1.5f, 8.0f, -2.5f, 5, 4, 5, 0.0f);
            this.bipedLeftArm.addChild(r10);
        }
        if ("undying_king".equals(boss)) {
            r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(0.0f, 0.0f, 0.0f);
            r1.addBox(-4.6f, -10.0f, -4.6f, 9, 2, 9, 0.0f);
            this.bipedHead.addChild(r1);
            r2 = new ModelRenderer(this, 100, 0);
            r2.setRotationPoint(0.0f, 0.0f, 0.0f);
            r2.addBox(-4.3f, -13.0f, -4.6f, 1, 3, 1, 0.0f);
            this.bipedHead.addChild(r2);
            r3 = new ModelRenderer(this, 100, 0);
            r3.setRotationPoint(0.0f, 0.0f, 0.0f);
            r3.addBox(3.3f, -13.0f, -4.6f, 1, 3, 1, 0.0f);
            this.bipedHead.addChild(r3);
            r4 = new ModelRenderer(this, 104, 0);
            r4.setRotationPoint(0.0f, 0.0f, 0.0f);
            r4.addBox(-0.5f, -14.0f, -4.6f, 1, 4, 1, 0.0f);
            this.bipedHead.addChild(r4);
            r5 = new ModelRenderer(this, 100, 0);
            r5.setRotationPoint(0.0f, 0.0f, 0.0f);
            r5.addBox(-4.3f, -13.0f, 3.6f, 1, 3, 1, 0.0f);
            this.bipedHead.addChild(r5);
            r6 = new ModelRenderer(this, 100, 0);
            r6.setRotationPoint(0.0f, 0.0f, 0.0f);
            r6.addBox(3.3f, -13.0f, 3.6f, 1, 3, 1, 0.0f);
            this.bipedHead.addChild(r6);
            r7 = new ModelRenderer(this, 108, 0);
            r7.setRotationPoint(0.0f, 0.0f, 0.0f);
            r7.addBox(-1.0f, -9.6f, -5.1f, 2, 2, 1, 0.0f);
            this.bipedHead.addChild(r7);
            r8 = new ModelRenderer(this, 64, 11);
            r8.setRotationPoint(0.0f, 0.0f, 2.6f);
            r8.addBox(-4.5f, 0.0f, 0.0f, 9, 19, 1, 0.0f);
            r8.rotateAngleX = 0.1047f;
            r8.rotateAngleY = 0.0f;
            r8.rotateAngleZ = 0.0f;
            this.bipedBody.addChild(r8);
            r9 = new ModelRenderer(this, 84, 11);
            r9.setRotationPoint(0.0f, 0.0f, 0.0f);
            r9.addBox(-5.0f, -1.5f, -3.0f, 10, 2, 6, 0.0f);
            this.bipedBody.addChild(r9);
            r10 = new ModelRenderer(this, 64, 31);
            r10.setRotationPoint(0.0f, 0.0f, 0.0f);
            r10.addBox(-5.5f, -3.8f, -3.5f, 6, 3, 7, 0.0f);
            this.bipedRightArm.addChild(r10);
            r11 = new ModelRenderer(this, 90, 31);
            r11.setRotationPoint(-3.5f, -3.8f, 0.0f);
            r11.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r11.rotateAngleX = 0.0f;
            r11.rotateAngleY = 0.0f;
            r11.rotateAngleZ = -0.4363f;
            r10.addChild(r11);
            r12 = new ModelRenderer(this, 64, 31);
            r12.mirror = true;
            r12.setRotationPoint(0.0f, 0.0f, 0.0f);
            r12.addBox(-0.5f, -3.8f, -3.5f, 6, 3, 7, 0.0f);
            this.bipedLeftArm.addChild(r12);
            r13 = new ModelRenderer(this, 90, 31);
            r13.setRotationPoint(3.5f, -3.8f, 0.0f);
            r13.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r13.rotateAngleX = 0.0f;
            r13.rotateAngleY = 0.0f;
            r13.rotateAngleZ = 0.4363f;
            r12.addChild(r13);
        }
        if ("crimson_matriarch".equals(boss)) {
            this.part(this.bipedHead, 64, 0, -4.5f, -8.9f, -4.5f, 9, 1, 9, 0f, 0f, 0f, 0f, 0f, 0f, false);
            for (float x : new float[]{-3.8f, -1.3f, 1.3f, 3.8f}) {
                this.part(this.bipedHead, 100, 0, x - 0.5f, -11.6f + (Math.abs(x) < 2f ? -1.2f : 0f), -4.5f, 1, Math.abs(x) < 2f ? 4 : 3, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            }
            this.part(this.bipedBody, 64, 10, -5.0f, -4.5f, 1.2f, 10, 5, 2, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedBody, 64, 18, -4.5f, 0.0f, 2.2f, 9, 20, 1, 0f, 0f, 0f, 0.12f, 0f, 0f, false);
            this.part(this.bipedBody, 88, 18, -4.6f, 0.0f, -2.6f, 9, 10, 5, 0f, 11.5f, 0f, -0.06f, 0f, 0f, false);
            this.part(this.bipedRightArm, 64, 40, -3.5f, -2.6f, -2.5f, 4, 2, 5, 0f, 0f, 0f, 0f, 0f, 0.2f, false);
            this.part(this.bipedLeftArm, 64, 40, -0.5f, -2.6f, -2.5f, 4, 2, 5, 0f, 0f, 0f, 0f, 0f, -0.2f, true);
        }
        if ("gale_sovereign".equals(boss)) {
            this.part(this.bipedHead, 70, 0, -4.5f, -6.0f, -4.7f, 9, 2, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            for (int i = -1; i <= 1; ++i) {
                this.part(this.bipedHead, 64, 0, -0.5f, -7.0f, -0.5f, 1, 7, 1, i * 2.6f, -7.5f, -1.0f, -0.25f, 0f, i * 0.35f, false);
            }
            this.part(this.bipedBody, 64, 10, -5.0f, 0.0f, -3.0f, 10, 12, 6, 0f, 11.0f, 0f, 0.04f, 0f, 0f, false);
            this.part(this.bipedRightArm, 96, 10, -2.0f, -3.0f, 1.0f, 1, 8, 6, 0f, 0f, 0f, 0.35f, -0.25f, 0.2f, false);
            this.part(this.bipedLeftArm, 96, 10, 1.0f, -3.0f, 1.0f, 1, 8, 6, 0f, 0f, 0f, 0.35f, 0.25f, -0.2f, true);
        }
        if ("fallen_seraph".equals(boss)) {
            this.part(this.bipedHead, 64, 0, -3.0f, -12.0f, -3.0f, 6, 1, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedHead, 64, 0, -3.0f, -12.0f, 2.0f, 6, 1, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedHead, 80, 0, -3.0f, -12.0f, -2.0f, 1, 1, 4, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedHead, 80, 0, 2.0f, -12.0f, -2.0f, 1, 1, 4, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedHead, 64, 6, -4.5f, -8.9f, -4.5f, 9, 2, 9, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.wingL = this.part(this.bipedBody, 64, 20, 0.0f, -4.0f, 0.0f, 1, 15, 10, 2.0f, 1.5f, 2.0f, 0.15f, 0.55f, -0.25f, false);
            this.wingR = this.part(this.bipedBody, 64, 20, -1.0f, -4.0f, 0.0f, 1, 15, 10, -2.0f, 1.5f, 2.0f, 0.15f, -0.55f, 0.25f, true);
            this.part(this.bipedBody, 90, 20, -4.0f, 0.0f, -2.6f, 8, 12, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedRightArm, 64, 46, -3.5f, -2.8f, -2.5f, 5, 3, 5, 0f, 0f, 0f, 0f, 0f, 0.15f, false);
            this.part(this.bipedLeftArm, 64, 46, -1.5f, -2.8f, -2.5f, 5, 3, 5, 0f, 0f, 0f, 0f, 0f, -0.15f, true);
        }
        if ("astral_calamity".equals(boss)) {
            // Floating Golden Astral Halo Ring
            this.part(this.bipedHead, 64, 0, -4.0f, -13.5f, -4.0f, 8, 1, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedHead, 64, 0, -4.0f, -13.5f, 3.0f, 8, 1, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedHead, 80, 0, -4.0f, -13.5f, -3.0f, 1, 1, 6, 0f, 0f, 0f, 0f, 0f, 0f, false);
            this.part(this.bipedHead, 80, 0, 3.0f, -13.5f, -3.0f, 1, 1, 6, 0f, 0f, 0f, 0f, 0f, 0f, false);
            // Sovereign 5-Spire Star Crown
            this.part(this.bipedHead, 64, 6, -4.6f, -9.2f, -4.6f, 9, 2, 9, 0f, 0f, 0f, 0f, 0f, 0f, false);
            for (float cx : new float[]{-3.8f, -1.9f, 0.0f, 1.9f, 3.8f}) {
                int sh = Math.abs(cx) < 0.5f ? 5 : (Math.abs(cx) < 2.2f ? 4 : 3);
                this.part(this.bipedHead, 100, 0, cx - 0.5f, -9.2f - sh, -4.6f, 1, sh, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            }
            // Celestial Void Wings (flapping via wingL/wingR)
            this.wingL = this.part(this.bipedBody, 64, 20, 0.0f, -5.0f, 0.0f, 1, 17, 11, 2.2f, 1.2f, 2.4f, 0.16f, 0.62f, -0.24f, false);
            this.wingR = this.part(this.bipedBody, 64, 20, -1.0f, -5.0f, 0.0f, 1, 17, 11, -2.2f, 1.2f, 2.4f, 0.16f, -0.62f, 0.24f, true);
            // Star-Mantle Cape & Chest Mantle
            this.part(this.bipedBody, 90, 20, -4.5f, 0.0f, 2.3f, 9, 19, 1, 0f, 0f, 0f, 0.14f, 0f, 0f, false);
            this.part(this.bipedBody, 90, 20, -4.4f, 0.2f, -2.8f, 9, 11, 1, 0f, 0f, 0f, 0f, 0f, 0f, false);
            // Astral Pauldrons with upward star crests
            ModelRenderer pR = this.part(this.bipedRightArm, 64, 46, -4.5f, -3.2f, -3.0f, 6, 3, 6, 0f, 0f, 0f, 0f, 0f, 0.22f, false);
            this.part(pR, 104, 0, -3.5f, -6.2f, -0.5f, 1, 3, 1, 0f, 0f, 0f, 0f, 0f, -0.35f, false);
            ModelRenderer pL = this.part(this.bipedLeftArm, 64, 46, -1.5f, -3.2f, -3.0f, 6, 3, 6, 0f, 0f, 0f, 0f, 0f, -0.22f, true);
            this.part(pL, 104, 0, 2.5f, -6.2f, -0.5f, 1, 3, 1, 0f, 0f, 0f, 0f, 0f, 0.35f, false);
        }
        if ("zombie_warlord".equals(boss)) {
            r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(0.0f, 0.0f, 0.0f);
            r1.addBox(-4.5f, -8.6f, -4.5f, 9, 4, 9, 0.0f);
            this.bipedHead.addChild(r1);
            r2 = new ModelRenderer(this, 100, 0);
            r2.setRotationPoint(4.6f, -6.5f, -1.0f);
            r2.addBox(-1.0f, -3.0f, -1.0f, 2, 3, 2, 0.0f);
            r2.rotateAngleX = -0.3491f;
            r2.rotateAngleY = 0.0f;
            r2.rotateAngleZ = 1.0472f;
            this.bipedHead.addChild(r2);
            r3 = new ModelRenderer(this, 108, 0);
            r3.setRotationPoint(0.0f, -2.5f, 0.0f);
            r3.addBox(-1.0f, -2.5f, -1.0f, 2, 3, 2, 0.0f);
            r3.rotateAngleX = -0.4363f;
            r3.rotateAngleY = 0.0f;
            r3.rotateAngleZ = 0.3491f;
            r2.addChild(r3);
            r4 = new ModelRenderer(this, 116, 0);
            r4.setRotationPoint(0.0f, -2.5f, 0.5f);
            r4.addBox(-0.5f, -2.0f, -0.5f, 1, 2, 1, 0.0f);
            r4.rotateAngleX = -0.3491f;
            r4.rotateAngleY = 0.0f;
            r4.rotateAngleZ = 0.3491f;
            r3.addChild(r4);
            r5 = new ModelRenderer(this, 100, 0);
            r5.setRotationPoint(-4.6f, -6.5f, -1.0f);
            r5.addBox(-1.0f, -3.0f, -1.0f, 2, 3, 2, 0.0f);
            r5.rotateAngleX = -0.3491f;
            r5.rotateAngleY = 0.0f;
            r5.rotateAngleZ = -1.0472f;
            this.bipedHead.addChild(r5);
            r6 = new ModelRenderer(this, 108, 0);
            r6.setRotationPoint(0.0f, -2.5f, 0.0f);
            r6.addBox(-1.0f, -2.5f, -1.0f, 2, 3, 2, 0.0f);
            r6.rotateAngleX = -0.4363f;
            r6.rotateAngleY = 0.0f;
            r6.rotateAngleZ = -0.3491f;
            r5.addChild(r6);
            r7 = new ModelRenderer(this, 116, 0);
            r7.setRotationPoint(0.0f, -2.5f, 0.5f);
            r7.addBox(-0.5f, -2.0f, -0.5f, 1, 2, 1, 0.0f);
            r7.rotateAngleX = -0.3491f;
            r7.rotateAngleY = 0.0f;
            r7.rotateAngleZ = -0.3491f;
            r6.addChild(r7);
            r8 = new ModelRenderer(this, 64, 13);
            r8.setRotationPoint(0.0f, 0.0f, 0.0f);
            r8.addBox(-5.0f, -3.4f, -3.5f, 5, 3, 7, 0.0f);
            this.bipedRightArm.addChild(r8);
            r9 = new ModelRenderer(this, 88, 13);
            r9.setRotationPoint(-3.0f, -3.4f, 0.0f);
            r9.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r9.rotateAngleX = 0.0f;
            r9.rotateAngleY = 0.0f;
            r9.rotateAngleZ = -0.3491f;
            r8.addChild(r9);
            r10 = new ModelRenderer(this, 64, 13);
            r10.mirror = true;
            r10.setRotationPoint(0.0f, 0.0f, 0.0f);
            r10.addBox(0.0f, -3.4f, -3.5f, 5, 3, 7, 0.0f);
            this.bipedLeftArm.addChild(r10);
            r11 = new ModelRenderer(this, 88, 13);
            r11.setRotationPoint(3.0f, -3.4f, 0.0f);
            r11.addBox(-0.5f, -3.0f, -0.5f, 1, 3, 1, 0.0f);
            r11.rotateAngleX = 0.0f;
            r11.rotateAngleY = 0.0f;
            r11.rotateAngleZ = 0.3491f;
            r10.addChild(r11);
            r12 = new ModelRenderer(this, 92, 13);
            r12.setRotationPoint(0.0f, 0.0f, 2.6f);
            r12.addBox(-4.0f, 0.0f, 0.0f, 8, 14, 1, 0.0f);
            r12.rotateAngleX = 0.1396f;
            r12.rotateAngleY = 0.0f;
            r12.rotateAngleZ = 0.0f;
            this.bipedBody.addChild(r12);
        }
        GeoModel.Rig rig = GeoModel.apply(this, "boss/" + boss);
        if (rig != null && this.wingL != null) {
            // the new model's wings flap at rest the way the old ones did
            this.wingL = rig.bones.get("wingL");
            this.wingR = rig.bones.get("wingR");
        }
    }

    @Override
    public void postRenderArm(float scale, net.minecraft.util.EnumHandSide side) {
        if (!GeoModel.postRenderArm(this, scale, side)) {
            super.postRenderArm(scale, side);
        }
    }

    /** One extra box on a body part: texture (u, v), box, pivot, rotation. */
    private ModelRenderer part(ModelRenderer parent, int u, int v, float x, float y, float z, int w, int h, int d,
                               float px, float py, float pz, float rx, float ry, float rz, boolean mirror) {
        ModelRenderer r = new ModelRenderer(this, u, v);
        r.mirror = mirror;
        r.setRotationPoint(px, py, pz);
        r.addBox(x, y, z, w, h, d, 0.0f);
        r.rotateAngleX = rx;
        r.rotateAngleY = ry;
        r.rotateAngleZ = rz;
        parent.addChild(r);
        return r;
    }

    private static float clamp01(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    private static float easeOut(float t) {
        float u = 1.0f - ModelLSBoss.clamp01(t);
        return 1.0f - u * u * u;
    }

    private static float easeInOut(float t) {
        return (t = ModelLSBoss.clamp01(t)) < 0.5f ? 2.0f * t * t : 1.0f - (float)Math.pow(-2.0f * t + 2.0f, 2.0) * 0.5f;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * ModelLSBoss.clamp01(t);
    }

    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity e) {
        float s;
        float in;
        float p;
        GeoModel.prepare(this);
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor, e);
        GeoModel.begin(this, limbSwing, limbSwingAmount);
        this.bipedBody.rotateAngleX = 0.0f;
        this.bipedBody.rotateAngleY = 0.0f;
        this.bipedBody.rotateAngleZ = 0.0f;
        this.bipedHead.rotateAngleZ = 0.0f;
        this.bipedHead.rotationPointY = 0.0f;
        this.bipedRightArm.rotateAngleY = 0.0f;
        this.bipedLeftArm.rotateAngleY = 0.0f;
        this.bipedRightArm.rotationPointZ = 0.0f;
        this.bipedLeftArm.rotationPointZ = 0.0f;
        this.bipedRightLeg.rotationPointY = 12.0f;
        this.bipedLeftLeg.rotationPointY = 12.0f;
        this.bipedRightLeg.rotationPointZ = 0.0f;
        this.bipedLeftLeg.rotationPointZ = 0.0f;
        float breathe = MathHelper.sin((float)(ageInTicks * 0.08f));
        float sway = MathHelper.cos((float)(ageInTicks * 0.055f));
        boolean phase2 = e instanceof EntityLSBoss && ((EntityLSBoss) e).getMaxHealth() > 50.0f
                && ((EntityLSBoss) e).getHealth() < ((EntityLSBoss) e).getMaxHealth() * 0.5f;
        if (phase2) {
            breathe = MathHelper.sin((float)(ageInTicks * 0.145f)) * 1.65f;
            sway = MathHelper.cos((float)(ageInTicks * 0.095f)) * 1.35f;
        }
        float walk = MathHelper.cos((float)(limbSwing * 0.6662f)) * limbSwingAmount;
        boolean twoHandHeavy = false;
        boolean skyCaster = false;
        if ("infernal_brute".equals(this.boss)) {
            twoHandHeavy = true;
            this.bipedBody.rotateAngleX = 0.14f + breathe * 0.03f;
            this.bipedRightArm.rotateAngleX = -0.35f + walk * 0.55f + breathe * 0.05f;
            this.bipedLeftArm.rotateAngleX = -0.35f - walk * 0.55f + breathe * 0.05f;
            this.bipedRightArm.rotateAngleZ = 0.24f + breathe * 0.04f;
            this.bipedLeftArm.rotateAngleZ = -0.24f - breathe * 0.04f;
        } else if ("frost_lich".equals(this.boss) || "mirror_lich".equals(this.boss)) {
            skyCaster = true;
            this.bipedBody.rotateAngleX = 0.06f + breathe * 0.03f;
            this.bipedRightArm.rotateAngleX = -0.9f + breathe * 0.08f;
            this.bipedRightArm.rotateAngleZ = 0.12f + sway * 0.05f;
            this.bipedLeftArm.rotateAngleX = -0.68f - breathe * 0.08f;
            this.bipedLeftArm.rotateAngleZ = -0.18f - sway * 0.05f;
            this.bipedRightLeg.rotateAngleX = 0.28f + breathe * 0.08f;
            this.bipedLeftLeg.rotateAngleX = 0.22f - breathe * 0.08f;
        } else if ("void_stalker".equals(this.boss)) {
            this.bipedBody.rotateAngleX = 0.26f + breathe * 0.04f;
            this.bipedHead.rotateAngleZ = sway * 0.1f + (MathHelper.sin((float)(ageInTicks * 0.43f)) > 0.92f ? 0.22f : 0.0f);
            this.bipedRightArm.rotateAngleX = -0.65f + walk * 0.6f;
            this.bipedLeftArm.rotateAngleX = -0.65f - walk * 0.6f;
            this.bipedRightArm.rotateAngleZ = 0.28f;
            this.bipedLeftArm.rotateAngleZ = -0.28f;
        } else if ("plague_mother".equals(this.boss)) {
            twoHandHeavy = true;
            this.bipedBody.rotateAngleX = 0.18f;
            this.bipedBody.rotateAngleZ = sway * 0.08f;
            this.bipedRightArm.rotateAngleX = -1.1f + walk * 0.35f + breathe * 0.06f;
            this.bipedLeftArm.rotateAngleX = -1.05f - walk * 0.35f - breathe * 0.06f;
            this.bipedRightArm.rotateAngleZ = 0.18f;
            this.bipedLeftArm.rotateAngleZ = -0.18f;
        } else if ("bone_colossus".equals(this.boss)) {
            twoHandHeavy = true;
            this.bipedBody.rotateAngleX = 0.08f;
            this.bipedBody.rotateAngleZ = walk * 0.07f;
            this.bipedRightArm.rotateAngleX = -0.25f + walk * 0.45f;
            this.bipedLeftArm.rotateAngleX = -0.25f - walk * 0.45f;
            this.bipedRightArm.rotateAngleZ = 0.2f;
            this.bipedLeftArm.rotateAngleZ = -0.2f;
        } else if ("thunder_warden".equals(this.boss)) {
            skyCaster = true;
            this.bipedBody.rotateAngleX = -0.04f;
            this.bipedRightArm.rotateAngleX = -0.5f + walk * 0.4f;
            this.bipedRightArm.rotateAngleZ = 0.2f + MathHelper.sin((float)(ageInTicks * 0.55f)) * 0.03f;
            this.bipedLeftArm.rotateAngleX = -0.25f - walk * 0.4f;
            this.bipedLeftArm.rotateAngleZ = -0.16f;
        } else if ("undying_king".equals(this.boss)) {
            this.bipedBody.rotateAngleX = 0.04f + breathe * 0.02f;
            this.bipedRightArm.rotateAngleX = -0.72f + walk * 0.35f + breathe * 0.04f;
            this.bipedRightArm.rotateAngleY = -0.22f;
            this.bipedRightArm.rotateAngleZ = 0.14f;
            this.bipedLeftArm.rotateAngleX = 0.14f - walk * 0.35f;
            this.bipedLeftArm.rotateAngleZ = -0.18f - breathe * 0.03f;
        } else if ("crimson_matriarch".equals(this.boss)) {
            this.bipedBody.rotateAngleX = 0.03f + breathe * 0.02f;
            this.bipedRightArm.rotateAngleX = -0.35f + walk * 0.3f + breathe * 0.04f;
            this.bipedRightArm.rotateAngleZ = 0.22f;
            this.bipedLeftArm.rotateAngleX = -0.35f - walk * 0.3f - breathe * 0.04f;
            this.bipedLeftArm.rotateAngleZ = -0.22f;
        } else if ("gale_sovereign".equals(this.boss)) {
            skyCaster = true;
            this.bipedBody.rotateAngleX = 0.05f + breathe * 0.03f;
            this.bipedRightArm.rotateAngleX = -0.4f + breathe * 0.1f;
            this.bipedRightArm.rotateAngleZ = 0.55f + sway * 0.08f;
            this.bipedLeftArm.rotateAngleX = -0.4f - breathe * 0.1f;
            this.bipedLeftArm.rotateAngleZ = -0.55f - sway * 0.08f;
            this.bipedRightLeg.rotateAngleX = 0.2f + breathe * 0.06f;
            this.bipedLeftLeg.rotateAngleX = 0.12f - breathe * 0.06f;
        } else if ("fallen_seraph".equals(this.boss)) {
            skyCaster = true;
            this.bipedBody.rotateAngleX = 0.02f;
            this.bipedRightArm.rotateAngleX = -0.6f + walk * 0.3f + breathe * 0.04f;
            this.bipedRightArm.rotateAngleZ = 0.12f;
            this.bipedLeftArm.rotateAngleX = -0.2f - walk * 0.3f;
            this.bipedLeftArm.rotateAngleZ = -0.12f;
        } else if ("astral_calamity".equals(this.boss)) {
            skyCaster = true;
            this.bipedBody.rotateAngleX = 0.04f + breathe * 0.025f;
            this.bipedRightArm.rotateAngleX = -0.78f + walk * 0.25f + breathe * 0.05f;
            this.bipedRightArm.rotateAngleZ = 0.22f + sway * 0.04f;
            this.bipedLeftArm.rotateAngleX = -0.45f - walk * 0.25f - breathe * 0.05f;
            this.bipedLeftArm.rotateAngleZ = -0.26f - sway * 0.04f;
            this.bipedRightLeg.rotateAngleX = 0.24f + breathe * 0.06f;
            this.bipedLeftLeg.rotateAngleX = 0.14f - breathe * 0.06f;
        } else if ("zombie_warlord".equals(this.boss)) {
            this.bipedBody.rotateAngleX = 0.15f;
            this.bipedRightArm.rotateAngleX = -0.95f + walk * 0.4f + breathe * 0.04f;
            this.bipedRightArm.rotateAngleZ = 0.14f;
            this.bipedLeftArm.rotateAngleX = -0.55f - walk * 0.4f;
            this.bipedLeftArm.rotateAngleZ = -0.16f;
        }
        if (phase2) {
            // Phase 2 enraged posture: deeper predatory forward lean & wider guard flare
            this.bipedBody.rotateAngleX += 0.07f + Math.abs(breathe) * 0.015f;
            this.bipedRightArm.rotateAngleZ += 0.08f;
            this.bipedLeftArm.rotateAngleZ -= 0.08f;
        }
        if (this.wingL != null && this.wingR != null) {
            float flap = MathHelper.sin(ageInTicks * (phase2 ? 0.17f : 0.09f)) * (phase2 ? 0.22f : 0.12f);
            this.wingL.rotateAngleY = (phase2 ? 0.68f : 0.55f) + flap;
            this.wingR.rotateAngleY = -(phase2 ? 0.68f : 0.55f) - flap;
        }
        int state = 0;
        int start = 0;
        int dur = 10;
        int move = -1;
        if (e instanceof EntityLSBoss) {
            EntityLSBoss b = (EntityLSBoss)e;
            move = b.animMove();
            state = b.animState();
            start = b.animStart();
            dur = b.animDur();
        } else if (e instanceof EntityZombieWarlord) {
            EntityZombieWarlord w = (EntityZombieWarlord)e;
            state = w.animState();
            start = w.animStart();
            dur = w.animDur();
        }
        if (state == 0 || (state != EntityLSBoss.ANIM_DOMAIN && MobAnimClient.applyState(this, this.boss, move, state, ageInTicks, start, dur))) {
            MobAnimClient.applyBiped(this, e, ageInTicks);
            return;
        }
        float t = ModelLSBoss.clamp01((ageInTicks - (float)start) / (float)Math.max(1, dur));
        if (state == 1) {
            p = ModelLSBoss.easeOut(Math.min(1.0f, t * 1.35f));
            this.bipedBody.rotateAngleY = -0.52f * p;
            this.bipedBody.rotateAngleX -= 0.24f * p;
            this.bipedHead.rotateAngleY *= 1.0f - 0.35f * p;
            if (twoHandHeavy) {
                this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -2.9f, p);
                this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -2.8f, p);
                this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.38f, p);
                this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.38f, p);
            } else {
                this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -3.0f, p);
                this.bipedRightArm.rotateAngleY = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleY, 0.35f, p);
                this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.48f, p);
                this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -1.05f, p);
                this.bipedLeftArm.rotateAngleY = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleY, 0.55f, p);
            }
        } else if (state == 2) {
            float slash = ModelLSBoss.easeOut(Math.min(1.0f, t * 2.4f));
            float rec = t > 0.45f ? ModelLSBoss.easeInOut((t - 0.45f) / 0.55f) : 0.0f;
            float w = 1.0f - rec;
            this.bipedBody.rotateAngleY = ModelLSBoss.lerp(-0.52f, 0.68f, slash) * w;
            this.bipedBody.rotateAngleX += 0.34f * slash * w;
            if (twoHandHeavy) {
                float armX = ModelLSBoss.lerp(-2.9f, 0.45f, slash);
                this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, armX, w);
                this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, armX, w);
                this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.12f, w);
                this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.12f, w);
            } else {
                float armX = ModelLSBoss.lerp(-3.0f, 0.55f, slash);
                this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, armX, w);
                this.bipedRightArm.rotateAngleY = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleY, -0.65f, slash * w);
                this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, -0.25f, slash * w);
                this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, 0.35f, slash * w);
            }
        } else if (state == 3) {
            p = ModelLSBoss.easeOut(Math.min(1.0f, t * 2.4f));
            float vib = MathHelper.sin((float)(ageInTicks * 1.4f)) * 0.07f * p;
            this.bipedBody.rotateAngleX = ModelLSBoss.lerp(this.bipedBody.rotateAngleX, -0.26f, p);
            this.bipedHead.rotateAngleX = ModelLSBoss.lerp(this.bipedHead.rotateAngleX, -0.45f, p);
            if (skyCaster) {
                this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -3.05f + vib, p);
                this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.18f, p);
                this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -1.65f, p);
                this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.95f - vib, p);
            } else {
                this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -2.45f + vib, p);
                this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -2.45f + vib, p);
                this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.85f + vib, p);
                this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.85f - vib, p);
            }
        } else if (state == 4) {
            float slam = ModelLSBoss.easeOut(Math.min(1.0f, t * 2.5f));
            float rec = t > 0.45f ? ModelLSBoss.easeInOut((t - 0.45f) / 0.55f) : 0.0f;
            float w = 1.0f - rec;
            this.bipedBody.rotateAngleX = ModelLSBoss.lerp(this.bipedBody.rotateAngleX, 0.5f * slam, w);
            this.bipedHead.rotateAngleX = ModelLSBoss.lerp(this.bipedHead.rotateAngleX, 0.35f * slam, w);
            float armX = ModelLSBoss.lerp(-2.45f, 0.35f, slam);
            this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, armX, w);
            this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, armX, w);
            this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.4f, w);
            this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.4f, w);
        } else if (state == 5) {
            in = ModelLSBoss.easeOut(Math.min(1.0f, t * 6.0f));
            float out = t > 0.85f ? (1.0f - t) / 0.15f : 1.0f;
            float w = in * out;
            float dizzy = MathHelper.sin((float)(ageInTicks * 0.35f));
            this.bipedBody.rotateAngleX = ModelLSBoss.lerp(this.bipedBody.rotateAngleX, 0.58f, w);
            this.bipedHead.rotateAngleX = ModelLSBoss.lerp(this.bipedHead.rotateAngleX, 0.7f, w);
            this.bipedHead.rotateAngleY = dizzy * 0.38f * w;
            this.bipedHead.rotateAngleZ = MathHelper.cos((float)(ageInTicks * 0.25f)) * 0.22f * w;
            this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -0.25f + dizzy * 0.12f, w);
            this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -0.25f - dizzy * 0.12f, w);
            this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.3f, w);
            this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.3f, w);
        } else if (state == 6) {
            p = ModelLSBoss.easeOut(Math.min(1.0f, t * 2.2f));
            float tr = MathHelper.sin((float)(ageInTicks * 2.3f)) * 0.04f * p;
            this.bipedBody.rotateAngleX = ModelLSBoss.lerp(this.bipedBody.rotateAngleX, 0.55f, p);
            this.bipedBody.rotateAngleY = ModelLSBoss.lerp(this.bipedBody.rotateAngleY, 0.45f, p);
            this.bipedHead.rotateAngleX = ModelLSBoss.lerp(this.bipedHead.rotateAngleX, -0.35f, p);
            this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, 0.75f + tr, p);
            this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.35f, p);
            this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -1.25f - tr, p);
            this.bipedLeftArm.rotateAngleY = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleY, 0.6f, p);
            this.bipedRightLeg.rotateAngleX = ModelLSBoss.lerp(this.bipedRightLeg.rotateAngleX, 0.55f, p);
            this.bipedLeftLeg.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftLeg.rotateAngleX, -0.75f, p);
        } else if (state == 7) {
            p = ModelLSBoss.easeOut(Math.min(1.0f, t * 4.0f));
            float rec = t > 0.6f ? ModelLSBoss.easeInOut((t - 0.6f) / 0.4f) : 0.0f;
            float w = p * (1.0f - rec);
            this.bipedBody.rotateAngleX = ModelLSBoss.lerp(this.bipedBody.rotateAngleX, 0.42f, w);
            this.bipedBody.rotateAngleY = ModelLSBoss.lerp(this.bipedBody.rotateAngleY, -0.2f, w);
            this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -1.62f, w);
            this.bipedRightArm.rotateAngleY = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleY, 0.0f, w);
            this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.0f, w);
            this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, 0.9f, w);
            this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.5f, w);
            this.bipedRightLeg.rotateAngleX = ModelLSBoss.lerp(this.bipedRightLeg.rotateAngleX, -0.95f, w);
            this.bipedLeftLeg.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftLeg.rotateAngleX, 0.8f, w);
        } else if (state == 8) {
            s = ModelLSBoss.easeOut(Math.min(1.0f, t * 2.4f));
            float rec = t > 0.45f ? ModelLSBoss.easeInOut((t - 0.45f) / 0.55f) : 0.0f;
            float w = 1.0f - rec;
            this.bipedBody.rotateAngleY = ModelLSBoss.lerp(0.7f, -0.75f, s) * w;
            this.bipedBody.rotateAngleX += 0.15f * w;
            this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -1.55f, w);
            this.bipedRightArm.rotateAngleY = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleY, ModelLSBoss.lerp(1.1f, -1.0f, s), w);
            this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.1f, w);
            this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -0.4f, w);
            this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.6f, w);
        } else if (state == 9) {
            in = ModelLSBoss.easeOut(Math.min(1.0f, t * 5.0f));
            float out = t > 0.85f ? (1.0f - t) / 0.15f : 1.0f;
            float w = in * out;
            float br = MathHelper.sin((float)(ageInTicks * 0.2f)) * 0.03f;
            this.bipedBody.rotateAngleX = ModelLSBoss.lerp(this.bipedBody.rotateAngleX, 0.32f + br, w);
            this.bipedHead.rotateAngleX = ModelLSBoss.lerp(this.bipedHead.rotateAngleX, 0.55f, w);
            this.bipedHead.rotateAngleY *= 1.0f - w;
            this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -0.55f, w);
            this.bipedRightArm.rotateAngleY = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleY, 0.0f, w);
            this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, -0.08f, w);
            this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -0.75f, w);
            this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, 0.25f, w);
            this.bipedRightLeg.rotateAngleX = ModelLSBoss.lerp(this.bipedRightLeg.rotateAngleX, -1.45f, w);
            this.bipedLeftLeg.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftLeg.rotateAngleX, 1.35f, w);
        } else if (state == 10) {
            p = ModelLSBoss.easeOut(Math.min(1.0f, t * 2.5f));
            float vib = MathHelper.sin((float)(ageInTicks * 1.2f)) * 0.05f * p;
            this.bipedBody.rotateAngleX = ModelLSBoss.lerp(this.bipedBody.rotateAngleX, -0.22f, p);
            this.bipedHead.rotateAngleX = ModelLSBoss.lerp(this.bipedHead.rotateAngleX, -0.6f, p);
            this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -3.1f + vib, p);
            this.bipedRightArm.rotateAngleY = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleY, 0.0f, p);
            this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.08f, p);
            this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -2.4f - vib, p);
            this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.7f, p);
        } else if (state == EntityLSBoss.ANIM_DOMAIN) {
            // Sovereign Domain Expansion Invocation: levitating skyward arch, arms flung wide/raised, climax pull
            float rise = ModelLSBoss.easeOut(Math.min(1.0f, t * 2.2f));
            float surge = t > 0.72f ? ModelLSBoss.easeInOut((t - 0.72f) / 0.28f) : 0.0f;
            float tremor = MathHelper.sin((float)(ageInTicks * 1.9f)) * (0.04f + 0.06f * surge) * rise;
            this.bipedBody.rotateAngleX = ModelLSBoss.lerp(this.bipedBody.rotateAngleX, -0.28f - 0.14f * surge, rise);
            this.bipedHead.rotateAngleX = ModelLSBoss.lerp(this.bipedHead.rotateAngleX, -0.58f - 0.12f * surge, rise);
            this.bipedHead.rotateAngleY *= 1.0f - 0.8f * rise;
            this.bipedRightArm.rotateAngleX = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleX, -2.65f + 0.35f * surge + tremor, rise);
            this.bipedLeftArm.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleX, -2.55f + 0.35f * surge - tremor, rise);
            this.bipedRightArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightArm.rotateAngleZ, 0.78f + 0.42f * surge + tremor, rise);
            this.bipedLeftArm.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftArm.rotateAngleZ, -0.78f - 0.42f * surge - tremor, rise);
            // Floating regal leg pose
            this.bipedRightLeg.rotateAngleX = ModelLSBoss.lerp(this.bipedRightLeg.rotateAngleX, 0.32f + tremor, rise);
            this.bipedLeftLeg.rotateAngleX = ModelLSBoss.lerp(this.bipedLeftLeg.rotateAngleX, 0.14f - tremor, rise);
            this.bipedRightLeg.rotateAngleZ = ModelLSBoss.lerp(this.bipedRightLeg.rotateAngleZ, 0.12f, rise);
            this.bipedLeftLeg.rotateAngleZ = ModelLSBoss.lerp(this.bipedLeftLeg.rotateAngleZ, -0.12f, rise);
            if (this.wingL != null && this.wingR != null) {
                float wBeat = MathHelper.sin(ageInTicks * 0.42f) * 0.28f * rise;
                this.wingL.rotateAngleY = 1.05f + wBeat;
                this.wingR.rotateAngleY = -1.05f - wBeat;
            }
            GeoModel.Rig rig = GeoModel.rigOf(this);
            if (rig != null) {
                if (rig.rightForearm != null) rig.rightForearm.rotateAngleX = rig.rest(rig.rightForearm)[3] - 0.48f * rise;
                if (rig.leftForearm != null)  rig.leftForearm.rotateAngleX  = rig.rest(rig.leftForearm)[3]  - 0.48f * rise;
                if (rig.rightShin != null)    rig.rightShin.rotateAngleX    = rig.rest(rig.rightShin)[3]    + 0.42f * rise;
                if (rig.leftShin != null)     rig.leftShin.rotateAngleX     = rig.rest(rig.leftShin)[3]     + 0.26f * rise;
            }
        }
        if (this.bipedBody.rotateAngleY != 0.0f) {
            s = MathHelper.sin((float)this.bipedBody.rotateAngleY);
            this.bipedRightArm.rotationPointZ = s * 5.0f;
            this.bipedLeftArm.rotationPointZ = -s * 5.0f;
        }
        if (this.bipedBody.rotateAngleX > 0.2f) {
            float lean = Math.min(1.0f, (this.bipedBody.rotateAngleX - 0.2f) / 0.45f);
            this.bipedRightLeg.rotationPointZ = 4.2f * lean;
            this.bipedLeftLeg.rotationPointZ = 4.2f * lean;
            this.bipedRightLeg.rotationPointY = 12.0f - 2.2f * lean;
            this.bipedLeftLeg.rotationPointY = 12.0f - 2.2f * lean;
            this.bipedHead.rotationPointY = 1.2f * lean;
        }
        MobAnimClient.applyBiped(this, e, ageInTicks);
    }
}

