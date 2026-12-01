package com.imba.undyingarcana;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Boss models: biped base + extra parts. GENERATED from boss_design.py - texture offsets match the 128x64 boss textures. */
@SideOnly(Side.CLIENT)
public class ModelLSBoss extends ModelBiped {
    private final String boss;

    public ModelLSBoss(String boss) {
        super(0.0F, 0.0F, 128, 64);
        this.boss = boss;
        bipedHeadwear.showModel = false;
        if ("infernal_brute".equals(boss)) {
            ModelRenderer r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(4.6F, -6.5F, -1.0F);
            r1.addBox(-1.0F, -3.0F, -1.0F, 2, 3, 2, 0.0F);
            r1.rotateAngleX = -0.3491F;
            r1.rotateAngleY = 0.0F;
            r1.rotateAngleZ = 1.0472F;
            bipedHead.addChild(r1);
            ModelRenderer r2 = new ModelRenderer(this, 72, 0);
            r2.setRotationPoint(0.0F, -2.5F, 0.0F);
            r2.addBox(-1.0F, -2.5F, -1.0F, 2, 3, 2, 0.0F);
            r2.rotateAngleX = -0.4363F;
            r2.rotateAngleY = 0.0F;
            r2.rotateAngleZ = 0.3491F;
            r1.addChild(r2);
            ModelRenderer r3 = new ModelRenderer(this, 80, 0);
            r3.setRotationPoint(0.0F, -2.5F, 0.5F);
            r3.addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1, 0.0F);
            r3.rotateAngleX = -0.3491F;
            r3.rotateAngleY = 0.0F;
            r3.rotateAngleZ = 0.3491F;
            r2.addChild(r3);
            ModelRenderer r4 = new ModelRenderer(this, 64, 0);
            r4.setRotationPoint(-4.6F, -6.5F, -1.0F);
            r4.addBox(-1.0F, -3.0F, -1.0F, 2, 3, 2, 0.0F);
            r4.rotateAngleX = -0.3491F;
            r4.rotateAngleY = 0.0F;
            r4.rotateAngleZ = -1.0472F;
            bipedHead.addChild(r4);
            ModelRenderer r5 = new ModelRenderer(this, 72, 0);
            r5.setRotationPoint(0.0F, -2.5F, 0.0F);
            r5.addBox(-1.0F, -2.5F, -1.0F, 2, 3, 2, 0.0F);
            r5.rotateAngleX = -0.4363F;
            r5.rotateAngleY = 0.0F;
            r5.rotateAngleZ = -0.3491F;
            r4.addChild(r5);
            ModelRenderer r6 = new ModelRenderer(this, 80, 0);
            r6.setRotationPoint(0.0F, -2.5F, 0.5F);
            r6.addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1, 0.0F);
            r6.rotateAngleX = -0.3491F;
            r6.rotateAngleY = 0.0F;
            r6.rotateAngleZ = -0.3491F;
            r5.addChild(r6);
            ModelRenderer r7 = new ModelRenderer(this, 84, 0);
            r7.setRotationPoint(0.0F, 0.0F, 0.0F);
            r7.addBox(-5.0F, -3.6F, -3.5F, 6, 3, 7, 0.0F);
            bipedRightArm.addChild(r7);
            ModelRenderer r8 = new ModelRenderer(this, 110, 0);
            r8.setRotationPoint(-3.5F, -3.6F, -1.8F);
            r8.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r8.rotateAngleX = 0.0F;
            r8.rotateAngleY = 0.0F;
            r8.rotateAngleZ = -0.4363F;
            r7.addChild(r8);
            ModelRenderer r9 = new ModelRenderer(this, 110, 0);
            r9.setRotationPoint(-3.5F, -3.6F, 1.8F);
            r9.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r9.rotateAngleX = 0.0F;
            r9.rotateAngleY = 0.0F;
            r9.rotateAngleZ = -0.4363F;
            r7.addChild(r9);
            ModelRenderer r10 = new ModelRenderer(this, 110, 0);
            r10.setRotationPoint(-1.2F, -3.6F, 0.0F);
            r10.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r10.rotateAngleX = 0.0F;
            r10.rotateAngleY = 0.0F;
            r10.rotateAngleZ = -0.1396F;
            r7.addChild(r10);
            ModelRenderer r11 = new ModelRenderer(this, 84, 0);
            r11.mirror = true;
            r11.setRotationPoint(0.0F, 0.0F, 0.0F);
            r11.addBox(-1.0F, -3.6F, -3.5F, 6, 3, 7, 0.0F);
            bipedLeftArm.addChild(r11);
            ModelRenderer r12 = new ModelRenderer(this, 110, 0);
            r12.setRotationPoint(3.5F, -3.6F, -1.8F);
            r12.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r12.rotateAngleX = 0.0F;
            r12.rotateAngleY = 0.0F;
            r12.rotateAngleZ = 0.4363F;
            r11.addChild(r12);
            ModelRenderer r13 = new ModelRenderer(this, 110, 0);
            r13.setRotationPoint(3.5F, -3.6F, 1.8F);
            r13.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r13.rotateAngleX = 0.0F;
            r13.rotateAngleY = 0.0F;
            r13.rotateAngleZ = 0.4363F;
            r11.addChild(r13);
            ModelRenderer r14 = new ModelRenderer(this, 110, 0);
            r14.setRotationPoint(1.2F, -3.6F, 0.0F);
            r14.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r14.rotateAngleX = 0.0F;
            r14.rotateAngleY = 0.0F;
            r14.rotateAngleZ = 0.1396F;
            r11.addChild(r14);
            ModelRenderer r15 = new ModelRenderer(this, 64, 10);
            r15.setRotationPoint(0.0F, 0.0F, 0.0F);
            r15.addBox(-3.5F, 7.5F, -2.5F, 5, 4, 5, 0.0F);
            bipedRightArm.addChild(r15);
            ModelRenderer r16 = new ModelRenderer(this, 64, 10);
            r16.mirror = true;
            r16.setRotationPoint(0.0F, 0.0F, 0.0F);
            r16.addBox(-1.5F, 7.5F, -2.5F, 5, 4, 5, 0.0F);
            bipedLeftArm.addChild(r16);
            ModelRenderer r17 = new ModelRenderer(this, 84, 10);
            r17.setRotationPoint(0.0F, 0.0F, 0.0F);
            r17.addBox(-4.5F, 0.5F, -3.0F, 9, 7, 1, 0.0F);
            bipedBody.addChild(r17);
            ModelRenderer r18 = new ModelRenderer(this, 104, 10);
            r18.setRotationPoint(0.0F, 1.0F, 2.5F);
            r18.addBox(-1.0F, -4.0F, 0.0F, 2, 4, 2, 0.0F);
            r18.rotateAngleX = -0.4363F;
            r18.rotateAngleY = 0.0F;
            r18.rotateAngleZ = 0.0F;
            bipedBody.addChild(r18);
            ModelRenderer r19 = new ModelRenderer(this, 112, 10);
            r19.setRotationPoint(0.0F, -4.0F, 1.0F);
            r19.addBox(-0.5F, -3.0F, 0.0F, 1, 3, 1, 0.0F);
            r19.rotateAngleX = -0.2618F;
            r19.rotateAngleY = 0.0F;
            r19.rotateAngleZ = 0.0F;
            r18.addChild(r19);
            ModelRenderer r20 = new ModelRenderer(this, 104, 10);
            r20.setRotationPoint(-2.5F, 3.0F, 2.5F);
            r20.addBox(-1.0F, -4.0F, 0.0F, 2, 4, 2, 0.0F);
            r20.rotateAngleX = -0.4363F;
            r20.rotateAngleY = 0.0F;
            r20.rotateAngleZ = -0.3491F;
            bipedBody.addChild(r20);
            ModelRenderer r21 = new ModelRenderer(this, 104, 10);
            r21.setRotationPoint(2.5F, 3.0F, 2.5F);
            r21.addBox(-1.0F, -4.0F, 0.0F, 2, 4, 2, 0.0F);
            r21.rotateAngleX = -0.4363F;
            r21.rotateAngleY = 0.0F;
            r21.rotateAngleZ = 0.3491F;
            bipedBody.addChild(r21);
        }
        if ("frost_lich".equals(boss)) {
            ModelRenderer r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(0.0F, 0.0F, 0.0F);
            r1.addBox(-4.6F, -9.4F, -4.6F, 9, 1, 9, 0.0F);
            bipedHead.addChild(r1);
            ModelRenderer r2 = new ModelRenderer(this, 100, 0);
            r2.setRotationPoint(0.0F, 0.0F, 0.0F);
            r2.addBox(-4.3F, -12.4F, -4.6F, 1, 3, 1, 0.0F);
            bipedHead.addChild(r2);
            ModelRenderer r3 = new ModelRenderer(this, 104, 0);
            r3.setRotationPoint(0.0F, 0.0F, 0.0F);
            r3.addBox(-0.5F, -14.0F, -4.6F, 1, 5, 1, 0.0F);
            bipedHead.addChild(r3);
            ModelRenderer r4 = new ModelRenderer(this, 100, 0);
            r4.setRotationPoint(0.0F, 0.0F, 0.0F);
            r4.addBox(3.3F, -12.4F, -4.6F, 1, 3, 1, 0.0F);
            bipedHead.addChild(r4);
            ModelRenderer r5 = new ModelRenderer(this, 108, 0);
            r5.setRotationPoint(0.0F, 0.0F, 0.0F);
            r5.addBox(-2.5F, -11.4F, -4.6F, 1, 2, 1, 0.0F);
            bipedHead.addChild(r5);
            ModelRenderer r6 = new ModelRenderer(this, 108, 0);
            r6.setRotationPoint(0.0F, 0.0F, 0.0F);
            r6.addBox(1.5F, -11.4F, -4.6F, 1, 2, 1, 0.0F);
            bipedHead.addChild(r6);
            ModelRenderer r7 = new ModelRenderer(this, 64, 10);
            r7.setRotationPoint(0.0F, 0.0F, 0.0F);
            r7.addBox(-5.0F, -1.5F, -3.0F, 10, 3, 6, 0.0F);
            bipedBody.addChild(r7);
            ModelRenderer r8 = new ModelRenderer(this, 96, 10);
            r8.setRotationPoint(0.0F, 11.5F, 0.0F);
            r8.addBox(-4.6F, 0.0F, -3.0F, 9, 10, 6, 0.0F);
            r8.rotateAngleX = -0.0698F;
            r8.rotateAngleY = 0.0F;
            r8.rotateAngleZ = 0.0F;
            bipedBody.addChild(r8);
            ModelRenderer r9 = new ModelRenderer(this, 64, 26);
            r9.setRotationPoint(0.0F, 7.0F, 0.0F);
            r9.addBox(-5.6F, 0.0F, -3.8F, 11, 4, 8, 0.0F);
            r8.addChild(r9);
            ModelRenderer r10 = new ModelRenderer(this, 102, 26);
            r10.setRotationPoint(0.0F, 0.0F, 0.0F);
            r10.addBox(-4.6F, -8.8F, 4.0F, 9, 9, 1, 0.0F);
            bipedHead.addChild(r10);
            ModelRenderer r11 = new ModelRenderer(this, 64, 38);
            r11.setRotationPoint(0.0F, 0.0F, 0.0F);
            r11.addBox(-4.6F, -9.0F, -4.6F, 9, 1, 9, 0.0F);
            bipedHead.addChild(r11);
            ModelRenderer r12 = new ModelRenderer(this, 100, 38);
            r12.setRotationPoint(-2.0F, -2.5F, 0.0F);
            r12.addBox(-1.0F, -5.0F, -1.0F, 2, 5, 2, 0.0F);
            r12.rotateAngleX = 0.0F;
            r12.rotateAngleY = 0.0F;
            r12.rotateAngleZ = -0.3491F;
            bipedRightArm.addChild(r12);
            ModelRenderer r13 = new ModelRenderer(this, 100, 38);
            r13.mirror = true;
            r13.setRotationPoint(2.0F, -2.5F, 0.0F);
            r13.addBox(-1.0F, -5.0F, -1.0F, 2, 5, 2, 0.0F);
            r13.rotateAngleX = 0.0F;
            r13.rotateAngleY = 0.0F;
            r13.rotateAngleZ = 0.3491F;
            bipedLeftArm.addChild(r13);
        }
        if ("void_stalker".equals(boss)) {
            ModelRenderer r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(2.5F, -7.5F, 1.0F);
            r1.addBox(-0.5F, -5.0F, -0.5F, 1, 5, 1, 0.0F);
            r1.rotateAngleX = -0.6109F;
            r1.rotateAngleY = 0.0F;
            r1.rotateAngleZ = 0.2618F;
            bipedHead.addChild(r1);
            ModelRenderer r2 = new ModelRenderer(this, 68, 0);
            r2.setRotationPoint(0.0F, -5.0F, 0.0F);
            r2.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r2.rotateAngleX = -0.5236F;
            r2.rotateAngleY = 0.0F;
            r2.rotateAngleZ = 0.0F;
            r1.addChild(r2);
            ModelRenderer r3 = new ModelRenderer(this, 64, 0);
            r3.setRotationPoint(-2.5F, -7.5F, 1.0F);
            r3.addBox(-0.5F, -5.0F, -0.5F, 1, 5, 1, 0.0F);
            r3.rotateAngleX = -0.6109F;
            r3.rotateAngleY = 0.0F;
            r3.rotateAngleZ = -0.2618F;
            bipedHead.addChild(r3);
            ModelRenderer r4 = new ModelRenderer(this, 68, 0);
            r4.setRotationPoint(0.0F, -5.0F, 0.0F);
            r4.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r4.rotateAngleX = -0.5236F;
            r4.rotateAngleY = 0.0F;
            r4.rotateAngleZ = 0.0F;
            r3.addChild(r4);
            ModelRenderer r5 = new ModelRenderer(this, 72, 0);
            r5.setRotationPoint(-2.5F, -2.0F, 0.0F);
            r5.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r5.rotateAngleX = 0.0F;
            r5.rotateAngleY = 0.0F;
            r5.rotateAngleZ = -0.5236F;
            bipedRightArm.addChild(r5);
            ModelRenderer r6 = new ModelRenderer(this, 72, 0);
            r6.setRotationPoint(-2.5F, -1.5F, -1.5F);
            r6.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r6.rotateAngleX = -0.3491F;
            r6.rotateAngleY = 0.0F;
            r6.rotateAngleZ = -0.6109F;
            bipedRightArm.addChild(r6);
            ModelRenderer r7 = new ModelRenderer(this, 72, 0);
            r7.setRotationPoint(-2.5F, -1.5F, 1.5F);
            r7.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r7.rotateAngleX = 0.3491F;
            r7.rotateAngleY = 0.0F;
            r7.rotateAngleZ = -0.6109F;
            bipedRightArm.addChild(r7);
            ModelRenderer r8 = new ModelRenderer(this, 72, 0);
            r8.setRotationPoint(2.5F, -2.0F, 0.0F);
            r8.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r8.rotateAngleX = 0.0F;
            r8.rotateAngleY = 0.0F;
            r8.rotateAngleZ = 0.5236F;
            bipedLeftArm.addChild(r8);
            ModelRenderer r9 = new ModelRenderer(this, 72, 0);
            r9.setRotationPoint(2.5F, -1.5F, -1.5F);
            r9.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r9.rotateAngleX = -0.3491F;
            r9.rotateAngleY = 0.0F;
            r9.rotateAngleZ = 0.6109F;
            bipedLeftArm.addChild(r9);
            ModelRenderer r10 = new ModelRenderer(this, 72, 0);
            r10.setRotationPoint(2.5F, -1.5F, 1.5F);
            r10.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r10.rotateAngleX = 0.3491F;
            r10.rotateAngleY = 0.0F;
            r10.rotateAngleZ = 0.6109F;
            bipedLeftArm.addChild(r10);
            ModelRenderer r11 = new ModelRenderer(this, 76, 0);
            r11.setRotationPoint(-2.5F, 10.0F, -1.5F);
            r11.addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1, 0.0F);
            r11.rotateAngleX = -0.2618F;
            r11.rotateAngleY = 0.0F;
            r11.rotateAngleZ = 0.0F;
            bipedRightArm.addChild(r11);
            ModelRenderer r12 = new ModelRenderer(this, 76, 0);
            r12.setRotationPoint(-1.0F, 10.0F, -1.5F);
            r12.addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1, 0.0F);
            r12.rotateAngleX = -0.2618F;
            r12.rotateAngleY = 0.0F;
            r12.rotateAngleZ = 0.0F;
            bipedRightArm.addChild(r12);
            ModelRenderer r13 = new ModelRenderer(this, 76, 0);
            r13.setRotationPoint(2.5F, 10.0F, -1.5F);
            r13.addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1, 0.0F);
            r13.rotateAngleX = -0.2618F;
            r13.rotateAngleY = 0.0F;
            r13.rotateAngleZ = 0.0F;
            bipedLeftArm.addChild(r13);
            ModelRenderer r14 = new ModelRenderer(this, 76, 0);
            r14.setRotationPoint(1.0F, 10.0F, -1.5F);
            r14.addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1, 0.0F);
            r14.rotateAngleX = -0.2618F;
            r14.rotateAngleY = 0.0F;
            r14.rotateAngleZ = 0.0F;
            bipedLeftArm.addChild(r14);
            ModelRenderer r15 = new ModelRenderer(this, 80, 0);
            r15.setRotationPoint(-2.5F, 2.0F, 2.0F);
            r15.addBox(-0.5F, 0.0F, -0.5F, 1, 11, 1, 0.0F);
            r15.rotateAngleX = 0.4363F;
            r15.rotateAngleY = 0.0F;
            r15.rotateAngleZ = 0.1745F;
            bipedBody.addChild(r15);
            ModelRenderer r16 = new ModelRenderer(this, 80, 0);
            r16.setRotationPoint(-0.8F, 1.0F, 2.0F);
            r16.addBox(-0.5F, 0.0F, -0.5F, 1, 11, 1, 0.0F);
            r16.rotateAngleX = 0.5585F;
            r16.rotateAngleY = 0.0F;
            r16.rotateAngleZ = 0.0524F;
            bipedBody.addChild(r16);
            ModelRenderer r17 = new ModelRenderer(this, 80, 0);
            r17.setRotationPoint(0.8F, 1.0F, 2.0F);
            r17.addBox(-0.5F, 0.0F, -0.5F, 1, 11, 1, 0.0F);
            r17.rotateAngleX = 0.5585F;
            r17.rotateAngleY = 0.0F;
            r17.rotateAngleZ = -0.0524F;
            bipedBody.addChild(r17);
            ModelRenderer r18 = new ModelRenderer(this, 80, 0);
            r18.setRotationPoint(2.5F, 2.0F, 2.0F);
            r18.addBox(-0.5F, 0.0F, -0.5F, 1, 11, 1, 0.0F);
            r18.rotateAngleX = 0.4363F;
            r18.rotateAngleY = 0.0F;
            r18.rotateAngleZ = -0.1745F;
            bipedBody.addChild(r18);
        }
        if ("plague_mother".equals(boss)) {
            ModelRenderer r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(0.0F, 1.0F, 2.0F);
            r1.addBox(-4.5F, 0.0F, 0.0F, 9, 9, 6, 0.0F);
            bipedBody.addChild(r1);
            ModelRenderer r2 = new ModelRenderer(this, 94, 0);
            r2.setRotationPoint(0.0F, 4.0F, -2.0F);
            r2.addBox(-4.5F, 0.0F, -3.0F, 9, 7, 3, 0.0F);
            bipedBody.addChild(r2);
            ModelRenderer r3 = new ModelRenderer(this, 64, 15);
            r3.setRotationPoint(-1.5F, 1.0F, 0.0F);
            r3.addBox(-2.0F, -1.0F, -2.0F, 3, 3, 3, 0.0F);
            bipedRightArm.addChild(r3);
            ModelRenderer r4 = new ModelRenderer(this, 64, 15);
            r4.mirror = true;
            r4.setRotationPoint(1.5F, 1.0F, 0.0F);
            r4.addBox(-1.0F, -1.0F, -2.0F, 3, 3, 3, 0.0F);
            bipedLeftArm.addChild(r4);
            ModelRenderer r5 = new ModelRenderer(this, 76, 15);
            r5.setRotationPoint(2.0F, -8.0F, 0.0F);
            r5.addBox(-1.5F, -2.0F, -1.5F, 3, 2, 3, 0.0F);
            bipedHead.addChild(r5);
            ModelRenderer r6 = new ModelRenderer(this, 64, 15);
            r6.setRotationPoint(-3.0F, 9.0F, 1.0F);
            r6.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
            bipedBody.addChild(r6);
        }
        if ("bone_colossus".equals(boss)) {
            ModelRenderer r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(4.6F, -6.5F, -1.0F);
            r1.addBox(-1.0F, -3.0F, -1.0F, 2, 3, 2, 0.0F);
            r1.rotateAngleX = -0.3491F;
            r1.rotateAngleY = 0.0F;
            r1.rotateAngleZ = 1.0472F;
            bipedHead.addChild(r1);
            ModelRenderer r2 = new ModelRenderer(this, 72, 0);
            r2.setRotationPoint(0.0F, -2.5F, 0.0F);
            r2.addBox(-1.0F, -2.5F, -1.0F, 2, 3, 2, 0.0F);
            r2.rotateAngleX = -0.4363F;
            r2.rotateAngleY = 0.0F;
            r2.rotateAngleZ = 0.3491F;
            r1.addChild(r2);
            ModelRenderer r3 = new ModelRenderer(this, 80, 0);
            r3.setRotationPoint(0.0F, -2.5F, 0.5F);
            r3.addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1, 0.0F);
            r3.rotateAngleX = -0.3491F;
            r3.rotateAngleY = 0.0F;
            r3.rotateAngleZ = 0.3491F;
            r2.addChild(r3);
            ModelRenderer r4 = new ModelRenderer(this, 64, 0);
            r4.setRotationPoint(-4.6F, -6.5F, -1.0F);
            r4.addBox(-1.0F, -3.0F, -1.0F, 2, 3, 2, 0.0F);
            r4.rotateAngleX = -0.3491F;
            r4.rotateAngleY = 0.0F;
            r4.rotateAngleZ = -1.0472F;
            bipedHead.addChild(r4);
            ModelRenderer r5 = new ModelRenderer(this, 72, 0);
            r5.setRotationPoint(0.0F, -2.5F, 0.0F);
            r5.addBox(-1.0F, -2.5F, -1.0F, 2, 3, 2, 0.0F);
            r5.rotateAngleX = -0.4363F;
            r5.rotateAngleY = 0.0F;
            r5.rotateAngleZ = -0.3491F;
            r4.addChild(r5);
            ModelRenderer r6 = new ModelRenderer(this, 80, 0);
            r6.setRotationPoint(0.0F, -2.5F, 0.5F);
            r6.addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1, 0.0F);
            r6.rotateAngleX = -0.3491F;
            r6.rotateAngleY = 0.0F;
            r6.rotateAngleZ = -0.3491F;
            r5.addChild(r6);
            ModelRenderer r7 = new ModelRenderer(this, 84, 0);
            r7.setRotationPoint(0.0F, 0.0F, 0.0F);
            r7.addBox(-4.5F, 2.0F, -3.0F, 9, 1, 1, 0.0F);
            bipedBody.addChild(r7);
            ModelRenderer r8 = new ModelRenderer(this, 84, 0);
            r8.setRotationPoint(0.0F, 0.0F, 0.0F);
            r8.addBox(-4.5F, 4.0F, -3.0F, 9, 1, 1, 0.0F);
            bipedBody.addChild(r8);
            ModelRenderer r9 = new ModelRenderer(this, 84, 0);
            r9.setRotationPoint(0.0F, 0.0F, 0.0F);
            r9.addBox(-4.5F, 6.0F, -3.0F, 9, 1, 1, 0.0F);
            bipedBody.addChild(r9);
            ModelRenderer r10 = new ModelRenderer(this, 104, 0);
            r10.setRotationPoint(0.0F, 2.0F, 2.5F);
            r10.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r10.rotateAngleX = -1.0472F;
            r10.rotateAngleY = 0.0F;
            r10.rotateAngleZ = 0.0F;
            bipedBody.addChild(r10);
            ModelRenderer r11 = new ModelRenderer(this, 104, 0);
            r11.setRotationPoint(0.0F, 5.0F, 2.5F);
            r11.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r11.rotateAngleX = -1.0472F;
            r11.rotateAngleY = 0.0F;
            r11.rotateAngleZ = 0.0F;
            bipedBody.addChild(r11);
            ModelRenderer r12 = new ModelRenderer(this, 104, 0);
            r12.setRotationPoint(0.0F, 8.0F, 2.5F);
            r12.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r12.rotateAngleX = -1.0472F;
            r12.rotateAngleY = 0.0F;
            r12.rotateAngleZ = 0.0F;
            bipedBody.addChild(r12);
            ModelRenderer r13 = new ModelRenderer(this, 64, 5);
            r13.setRotationPoint(2.5F, 4.0F, 0.0F);
            r13.addBox(0.0F, -4.0F, -5.0F, 1, 10, 10, 0.0F);
            bipedLeftArm.addChild(r13);
            ModelRenderer r14 = new ModelRenderer(this, 86, 5);
            r14.setRotationPoint(-1.0F, 9.0F, 0.0F);
            r14.addBox(-1.0F, 0.0F, -1.0F, 2, 8, 2, 0.0F);
            r14.rotateAngleX = -0.5236F;
            r14.rotateAngleY = 0.0F;
            r14.rotateAngleZ = 0.0F;
            bipedRightArm.addChild(r14);
            ModelRenderer r15 = new ModelRenderer(this, 94, 5);
            r15.setRotationPoint(0.0F, 8.0F, 0.0F);
            r15.addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4, 0.0F);
            r14.addChild(r15);
        }
        if ("thunder_warden".equals(boss)) {
            ModelRenderer r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(-1.0F, -2.0F, 0.0F);
            r1.addBox(-4.0F, -3.0F, -3.0F, 5, 4, 6, 0.0F);
            bipedRightArm.addChild(r1);
            ModelRenderer r2 = new ModelRenderer(this, 64, 0);
            r2.mirror = true;
            r2.setRotationPoint(1.0F, -2.0F, 0.0F);
            r2.addBox(-1.0F, -3.0F, -3.0F, 5, 4, 6, 0.0F);
            bipedLeftArm.addChild(r2);
            ModelRenderer r3 = new ModelRenderer(this, 86, 0);
            r3.setRotationPoint(0.0F, 0.0F, 0.0F);
            r3.addBox(-2.0F, 3.0F, -3.0F, 4, 4, 1, 0.0F);
            bipedBody.addChild(r3);
            ModelRenderer r4 = new ModelRenderer(this, 96, 0);
            r4.setRotationPoint(-2.5F, -8.0F, 0.0F);
            r4.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r4.rotateAngleX = 0.0F;
            r4.rotateAngleY = 0.0F;
            r4.rotateAngleZ = -0.3142F;
            bipedHead.addChild(r4);
            ModelRenderer r5 = new ModelRenderer(this, 96, 0);
            r5.setRotationPoint(2.5F, -8.0F, 0.0F);
            r5.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r5.rotateAngleX = 0.0F;
            r5.rotateAngleY = 0.0F;
            r5.rotateAngleZ = 0.3142F;
            bipedHead.addChild(r5);
            ModelRenderer r6 = new ModelRenderer(this, 100, 0);
            r6.setRotationPoint(0.0F, -8.0F, 0.0F);
            r6.addBox(-0.5F, -6.0F, -0.5F, 1, 6, 1, 0.0F);
            bipedHead.addChild(r6);
            ModelRenderer r7 = new ModelRenderer(this, 96, 0);
            r7.setRotationPoint(-2.0F, 2.0F, 2.0F);
            r7.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r7.rotateAngleX = -0.6109F;
            r7.rotateAngleY = 0.0F;
            r7.rotateAngleZ = -0.2618F;
            bipedBody.addChild(r7);
            ModelRenderer r8 = new ModelRenderer(this, 96, 0);
            r8.setRotationPoint(2.0F, 2.0F, 2.0F);
            r8.addBox(-0.5F, -4.0F, -0.5F, 1, 4, 1, 0.0F);
            r8.rotateAngleX = -0.6109F;
            r8.rotateAngleY = 0.0F;
            r8.rotateAngleZ = 0.2618F;
            bipedBody.addChild(r8);
            ModelRenderer r9 = new ModelRenderer(this, 104, 0);
            r9.setRotationPoint(0.0F, 0.0F, 0.0F);
            r9.addBox(-3.5F, 8.0F, -2.5F, 5, 4, 5, 0.0F);
            bipedRightArm.addChild(r9);
            ModelRenderer r10 = new ModelRenderer(this, 104, 0);
            r10.mirror = true;
            r10.setRotationPoint(0.0F, 0.0F, 0.0F);
            r10.addBox(-1.5F, 8.0F, -2.5F, 5, 4, 5, 0.0F);
            bipedLeftArm.addChild(r10);
        }
        if ("undying_king".equals(boss)) {
            ModelRenderer r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(0.0F, 0.0F, 0.0F);
            r1.addBox(-4.6F, -10.0F, -4.6F, 9, 2, 9, 0.0F);
            bipedHead.addChild(r1);
            ModelRenderer r2 = new ModelRenderer(this, 100, 0);
            r2.setRotationPoint(0.0F, 0.0F, 0.0F);
            r2.addBox(-4.3F, -13.0F, -4.6F, 1, 3, 1, 0.0F);
            bipedHead.addChild(r2);
            ModelRenderer r3 = new ModelRenderer(this, 100, 0);
            r3.setRotationPoint(0.0F, 0.0F, 0.0F);
            r3.addBox(3.3F, -13.0F, -4.6F, 1, 3, 1, 0.0F);
            bipedHead.addChild(r3);
            ModelRenderer r4 = new ModelRenderer(this, 104, 0);
            r4.setRotationPoint(0.0F, 0.0F, 0.0F);
            r4.addBox(-0.5F, -14.0F, -4.6F, 1, 4, 1, 0.0F);
            bipedHead.addChild(r4);
            ModelRenderer r5 = new ModelRenderer(this, 100, 0);
            r5.setRotationPoint(0.0F, 0.0F, 0.0F);
            r5.addBox(-4.3F, -13.0F, 3.6F, 1, 3, 1, 0.0F);
            bipedHead.addChild(r5);
            ModelRenderer r6 = new ModelRenderer(this, 100, 0);
            r6.setRotationPoint(0.0F, 0.0F, 0.0F);
            r6.addBox(3.3F, -13.0F, 3.6F, 1, 3, 1, 0.0F);
            bipedHead.addChild(r6);
            ModelRenderer r7 = new ModelRenderer(this, 108, 0);
            r7.setRotationPoint(0.0F, 0.0F, 0.0F);
            r7.addBox(-1.0F, -9.6F, -5.1F, 2, 2, 1, 0.0F);
            bipedHead.addChild(r7);
            ModelRenderer r8 = new ModelRenderer(this, 64, 11);
            r8.setRotationPoint(0.0F, 0.0F, 2.6F);
            r8.addBox(-4.5F, 0.0F, 0.0F, 9, 19, 1, 0.0F);
            r8.rotateAngleX = 0.1047F;
            r8.rotateAngleY = 0.0F;
            r8.rotateAngleZ = 0.0F;
            bipedBody.addChild(r8);
            ModelRenderer r9 = new ModelRenderer(this, 84, 11);
            r9.setRotationPoint(0.0F, 0.0F, 0.0F);
            r9.addBox(-5.0F, -1.5F, -3.0F, 10, 2, 6, 0.0F);
            bipedBody.addChild(r9);
            ModelRenderer r10 = new ModelRenderer(this, 64, 31);
            r10.setRotationPoint(0.0F, 0.0F, 0.0F);
            r10.addBox(-5.5F, -3.8F, -3.5F, 6, 3, 7, 0.0F);
            bipedRightArm.addChild(r10);
            ModelRenderer r11 = new ModelRenderer(this, 90, 31);
            r11.setRotationPoint(-3.5F, -3.8F, 0.0F);
            r11.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r11.rotateAngleX = 0.0F;
            r11.rotateAngleY = 0.0F;
            r11.rotateAngleZ = -0.4363F;
            r10.addChild(r11);
            ModelRenderer r12 = new ModelRenderer(this, 64, 31);
            r12.mirror = true;
            r12.setRotationPoint(0.0F, 0.0F, 0.0F);
            r12.addBox(-0.5F, -3.8F, -3.5F, 6, 3, 7, 0.0F);
            bipedLeftArm.addChild(r12);
            ModelRenderer r13 = new ModelRenderer(this, 90, 31);
            r13.setRotationPoint(3.5F, -3.8F, 0.0F);
            r13.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r13.rotateAngleX = 0.0F;
            r13.rotateAngleY = 0.0F;
            r13.rotateAngleZ = 0.4363F;
            r12.addChild(r13);
        }
        if ("zombie_warlord".equals(boss)) {
            ModelRenderer r1 = new ModelRenderer(this, 64, 0);
            r1.setRotationPoint(0.0F, 0.0F, 0.0F);
            r1.addBox(-4.5F, -8.6F, -4.5F, 9, 4, 9, 0.0F);
            bipedHead.addChild(r1);
            ModelRenderer r2 = new ModelRenderer(this, 100, 0);
            r2.setRotationPoint(4.6F, -6.5F, -1.0F);
            r2.addBox(-1.0F, -3.0F, -1.0F, 2, 3, 2, 0.0F);
            r2.rotateAngleX = -0.3491F;
            r2.rotateAngleY = 0.0F;
            r2.rotateAngleZ = 1.0472F;
            bipedHead.addChild(r2);
            ModelRenderer r3 = new ModelRenderer(this, 108, 0);
            r3.setRotationPoint(0.0F, -2.5F, 0.0F);
            r3.addBox(-1.0F, -2.5F, -1.0F, 2, 3, 2, 0.0F);
            r3.rotateAngleX = -0.4363F;
            r3.rotateAngleY = 0.0F;
            r3.rotateAngleZ = 0.3491F;
            r2.addChild(r3);
            ModelRenderer r4 = new ModelRenderer(this, 116, 0);
            r4.setRotationPoint(0.0F, -2.5F, 0.5F);
            r4.addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1, 0.0F);
            r4.rotateAngleX = -0.3491F;
            r4.rotateAngleY = 0.0F;
            r4.rotateAngleZ = 0.3491F;
            r3.addChild(r4);
            ModelRenderer r5 = new ModelRenderer(this, 100, 0);
            r5.setRotationPoint(-4.6F, -6.5F, -1.0F);
            r5.addBox(-1.0F, -3.0F, -1.0F, 2, 3, 2, 0.0F);
            r5.rotateAngleX = -0.3491F;
            r5.rotateAngleY = 0.0F;
            r5.rotateAngleZ = -1.0472F;
            bipedHead.addChild(r5);
            ModelRenderer r6 = new ModelRenderer(this, 108, 0);
            r6.setRotationPoint(0.0F, -2.5F, 0.0F);
            r6.addBox(-1.0F, -2.5F, -1.0F, 2, 3, 2, 0.0F);
            r6.rotateAngleX = -0.4363F;
            r6.rotateAngleY = 0.0F;
            r6.rotateAngleZ = -0.3491F;
            r5.addChild(r6);
            ModelRenderer r7 = new ModelRenderer(this, 116, 0);
            r7.setRotationPoint(0.0F, -2.5F, 0.5F);
            r7.addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1, 0.0F);
            r7.rotateAngleX = -0.3491F;
            r7.rotateAngleY = 0.0F;
            r7.rotateAngleZ = -0.3491F;
            r6.addChild(r7);
            ModelRenderer r8 = new ModelRenderer(this, 64, 13);
            r8.setRotationPoint(0.0F, 0.0F, 0.0F);
            r8.addBox(-5.0F, -3.4F, -3.5F, 5, 3, 7, 0.0F);
            bipedRightArm.addChild(r8);
            ModelRenderer r9 = new ModelRenderer(this, 88, 13);
            r9.setRotationPoint(-3.0F, -3.4F, 0.0F);
            r9.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r9.rotateAngleX = 0.0F;
            r9.rotateAngleY = 0.0F;
            r9.rotateAngleZ = -0.3491F;
            r8.addChild(r9);
            ModelRenderer r10 = new ModelRenderer(this, 64, 13);
            r10.mirror = true;
            r10.setRotationPoint(0.0F, 0.0F, 0.0F);
            r10.addBox(0.0F, -3.4F, -3.5F, 5, 3, 7, 0.0F);
            bipedLeftArm.addChild(r10);
            ModelRenderer r11 = new ModelRenderer(this, 88, 13);
            r11.setRotationPoint(3.0F, -3.4F, 0.0F);
            r11.addBox(-0.5F, -3.0F, -0.5F, 1, 3, 1, 0.0F);
            r11.rotateAngleX = 0.0F;
            r11.rotateAngleY = 0.0F;
            r11.rotateAngleZ = 0.3491F;
            r10.addChild(r11);
            ModelRenderer r12 = new ModelRenderer(this, 92, 13);
            r12.setRotationPoint(0.0F, 0.0F, 2.6F);
            r12.addBox(-4.0F, 0.0F, 0.0F, 8, 14, 1, 0.0F);
            r12.rotateAngleX = 0.1396F;
            r12.rotateAngleY = 0.0F;
            r12.rotateAngleZ = 0.0F;
            bipedBody.addChild(r12);
        }
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }

    private static float easeOut(float t) {
        float u = 1.0F - clamp01(t);
        return 1.0F - u * u * u;
    }

    private static float easeInOut(float t) {
        t = clamp01(t);
        return t < 0.5F ? 2.0F * t * t : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 2) * 0.5F;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * clamp01(t);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch, float scaleFactor, net.minecraft.entity.Entity e) {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor, e);
        // Reset axes & joint offsets ModelBiped does not clear every frame
        bipedBody.rotateAngleX = 0.0F;
        bipedBody.rotateAngleY = 0.0F;
        bipedBody.rotateAngleZ = 0.0F;
        bipedHead.rotateAngleZ = 0.0F;
        bipedHead.rotationPointY = 0.0F;
        bipedRightArm.rotateAngleY = 0.0F;
        bipedLeftArm.rotateAngleY = 0.0F;
        bipedRightArm.rotationPointZ = 0.0F;
        bipedLeftArm.rotationPointZ = 0.0F;
        bipedRightLeg.rotationPointY = 12.0F;
        bipedLeftLeg.rotationPointY = 12.0F;
        bipedRightLeg.rotationPointZ = 0.0F;
        bipedLeftLeg.rotationPointZ = 0.0F;

        float breathe = net.minecraft.util.math.MathHelper.sin(ageInTicks * 0.08F);
        float sway = net.minecraft.util.math.MathHelper.cos(ageInTicks * 0.055F);
        float walk = net.minecraft.util.math.MathHelper.cos(limbSwing * 0.6662F) * limbSwingAmount;

        // ---- 1) Signature idle & combat silhouette per Boss
        boolean twoHandHeavy = false;
        boolean skyCaster = false;
        if ("infernal_brute".equals(boss)) {
            twoHandHeavy = true;
            bipedBody.rotateAngleX = 0.14F + breathe * 0.03F;
            bipedRightArm.rotateAngleX = -0.35F + walk * 0.55F + breathe * 0.05F;
            bipedLeftArm.rotateAngleX = -0.35F - walk * 0.55F + breathe * 0.05F;
            bipedRightArm.rotateAngleZ = 0.24F + breathe * 0.04F;
            bipedLeftArm.rotateAngleZ = -0.24F - breathe * 0.04F;
        } else if ("frost_lich".equals(boss)) {
            skyCaster = true;
            bipedBody.rotateAngleX = 0.06F + breathe * 0.03F;
            bipedRightArm.rotateAngleX = -0.90F + breathe * 0.08F;
            bipedRightArm.rotateAngleZ = 0.12F + sway * 0.05F;
            bipedLeftArm.rotateAngleX = -0.68F - breathe * 0.08F;
            bipedLeftArm.rotateAngleZ = -0.18F - sway * 0.05F;
            // Hovering trailed legs
            bipedRightLeg.rotateAngleX = 0.28F + breathe * 0.08F;
            bipedLeftLeg.rotateAngleX = 0.22F - breathe * 0.08F;
        } else if ("void_stalker".equals(boss)) {
            bipedBody.rotateAngleX = 0.26F + breathe * 0.04F;
            bipedHead.rotateAngleZ = sway * 0.10F + (net.minecraft.util.math.MathHelper.sin(ageInTicks * 0.43F) > 0.92F ? 0.22F : 0.0F);
            bipedRightArm.rotateAngleX = -0.65F + walk * 0.6F;
            bipedLeftArm.rotateAngleX = -0.65F - walk * 0.6F;
            bipedRightArm.rotateAngleZ = 0.28F;
            bipedLeftArm.rotateAngleZ = -0.28F;
        } else if ("plague_mother".equals(boss)) {
            twoHandHeavy = true;
            bipedBody.rotateAngleX = 0.18F;
            bipedBody.rotateAngleZ = sway * 0.08F;
            bipedRightArm.rotateAngleX = -1.10F + walk * 0.35F + breathe * 0.06F;
            bipedLeftArm.rotateAngleX = -1.05F - walk * 0.35F - breathe * 0.06F;
            bipedRightArm.rotateAngleZ = 0.18F;
            bipedLeftArm.rotateAngleZ = -0.18F;
        } else if ("bone_colossus".equals(boss)) {
            twoHandHeavy = true;
            bipedBody.rotateAngleX = 0.08F;
            bipedBody.rotateAngleZ = walk * 0.07F;
            bipedRightArm.rotateAngleX = -0.25F + walk * 0.45F;
            bipedLeftArm.rotateAngleX = -0.25F - walk * 0.45F;
            bipedRightArm.rotateAngleZ = 0.20F;
            bipedLeftArm.rotateAngleZ = -0.20F;
        } else if ("thunder_warden".equals(boss)) {
            skyCaster = true;
            bipedBody.rotateAngleX = -0.04F;
            bipedRightArm.rotateAngleX = -0.50F + walk * 0.4F;
            bipedRightArm.rotateAngleZ = 0.20F + net.minecraft.util.math.MathHelper.sin(ageInTicks * 0.55F) * 0.03F;
            bipedLeftArm.rotateAngleX = -0.25F - walk * 0.4F;
            bipedLeftArm.rotateAngleZ = -0.16F;
        } else if ("undying_king".equals(boss)) {
            // Regal dark-lord duelist stance
            bipedBody.rotateAngleX = 0.04F + breathe * 0.02F;
            bipedRightArm.rotateAngleX = -0.72F + walk * 0.35F + breathe * 0.04F;
            bipedRightArm.rotateAngleY = -0.22F;
            bipedRightArm.rotateAngleZ = 0.14F;
            bipedLeftArm.rotateAngleX = 0.14F - walk * 0.35F;
            bipedLeftArm.rotateAngleZ = -0.18F - breathe * 0.03F;
        } else if ("zombie_warlord".equals(boss)) {
            bipedBody.rotateAngleX = 0.15F;
            bipedRightArm.rotateAngleX = -0.95F + walk * 0.4F + breathe * 0.04F;
            bipedRightArm.rotateAngleZ = 0.14F;
            bipedLeftArm.rotateAngleX = -0.55F - walk * 0.4F;
            bipedLeftArm.rotateAngleZ = -0.16F;
        }

        // ---- 2) Read synced animation state (EntityLSBoss or EntityZombieWarlord)
        int state = EntityLSBoss.ANIM_IDLE;
        int start = 0;
        int dur = 10;
        if (e instanceof EntityLSBoss) {
            EntityLSBoss b = (EntityLSBoss) e;
            state = b.animState();
            start = b.animStart();
            dur = b.animDur();
        } else if (e instanceof EntityZombieWarlord) {
            EntityZombieWarlord w = (EntityZombieWarlord) e;
            state = w.animState();
            start = w.animStart();
            dur = w.animDur();
        }
        if (state == EntityLSBoss.ANIM_IDLE) {
            return;
        }
        float t = clamp01((ageInTicks - start) / (float) Math.max(1, dur));

        if (state == EntityLSBoss.ANIM_WINDUP) {
            // Crisp overhead windup -> clear visual cue to press Parry!
            float p = easeOut(Math.min(1.0F, t * 1.35F));
            bipedBody.rotateAngleY = -0.52F * p;
            bipedBody.rotateAngleX -= 0.24F * p;
            bipedHead.rotateAngleY *= (1.0F - 0.35F * p);
            if (twoHandHeavy) {
                bipedRightArm.rotateAngleX = lerp(bipedRightArm.rotateAngleX, -2.90F, p);
                bipedLeftArm.rotateAngleX = lerp(bipedLeftArm.rotateAngleX, -2.80F, p);
                bipedRightArm.rotateAngleZ = lerp(bipedRightArm.rotateAngleZ, 0.38F, p);
                bipedLeftArm.rotateAngleZ = lerp(bipedLeftArm.rotateAngleZ, -0.38F, p);
            } else {
                bipedRightArm.rotateAngleX = lerp(bipedRightArm.rotateAngleX, -3.00F, p);
                bipedRightArm.rotateAngleY = lerp(bipedRightArm.rotateAngleY, 0.35F, p);
                bipedRightArm.rotateAngleZ = lerp(bipedRightArm.rotateAngleZ, 0.48F, p);
                bipedLeftArm.rotateAngleX = lerp(bipedLeftArm.rotateAngleX, -1.05F, p);
                bipedLeftArm.rotateAngleY = lerp(bipedLeftArm.rotateAngleY, 0.55F, p);
            }
        } else if (state == EntityLSBoss.ANIM_CLEAVE) {
            // Explosive downward slash + torso whip + smooth recovery
            float slash = easeOut(Math.min(1.0F, t * 2.4F));
            float rec = t > 0.45F ? easeInOut((t - 0.45F) / 0.55F) : 0.0F;
            float w = 1.0F - rec;
            bipedBody.rotateAngleY = lerp(-0.52F, 0.68F, slash) * w;
            bipedBody.rotateAngleX += 0.34F * slash * w;
            if (twoHandHeavy) {
                float armX = lerp(-2.90F, 0.45F, slash);
                bipedRightArm.rotateAngleX = lerp(bipedRightArm.rotateAngleX, armX, w);
                bipedLeftArm.rotateAngleX = lerp(bipedLeftArm.rotateAngleX, armX, w);
                bipedRightArm.rotateAngleZ = lerp(bipedRightArm.rotateAngleZ, 0.12F, w);
                bipedLeftArm.rotateAngleZ = lerp(bipedLeftArm.rotateAngleZ, -0.12F, w);
            } else {
                float armX = lerp(-3.00F, 0.55F, slash);
                bipedRightArm.rotateAngleX = lerp(bipedRightArm.rotateAngleX, armX, w);
                bipedRightArm.rotateAngleY = lerp(bipedRightArm.rotateAngleY, -0.65F, slash * w);
                bipedRightArm.rotateAngleZ = lerp(bipedRightArm.rotateAngleZ, -0.25F, slash * w);
                bipedLeftArm.rotateAngleX = lerp(bipedLeftArm.rotateAngleX, 0.35F, slash * w);
            }
        } else if (state == EntityLSBoss.ANIM_CHANNEL) {
            // Dramatic AoE telegraph charge (~1.0s)
            float p = easeOut(Math.min(1.0F, t * 2.4F));
            float vib = net.minecraft.util.math.MathHelper.sin(ageInTicks * 1.4F) * 0.07F * p;
            bipedBody.rotateAngleX = lerp(bipedBody.rotateAngleX, -0.26F, p);
            bipedHead.rotateAngleX = lerp(bipedHead.rotateAngleX, -0.45F, p);
            if (skyCaster) {
                bipedRightArm.rotateAngleX = lerp(bipedRightArm.rotateAngleX, -3.05F + vib, p);
                bipedRightArm.rotateAngleZ = lerp(bipedRightArm.rotateAngleZ, 0.18F, p);
                bipedLeftArm.rotateAngleX = lerp(bipedLeftArm.rotateAngleX, -1.65F, p);
                bipedLeftArm.rotateAngleZ = lerp(bipedLeftArm.rotateAngleZ, -0.95F - vib, p);
            } else {
                bipedRightArm.rotateAngleX = lerp(bipedRightArm.rotateAngleX, -2.45F + vib, p);
                bipedLeftArm.rotateAngleX = lerp(bipedLeftArm.rotateAngleX, -2.45F + vib, p);
                bipedRightArm.rotateAngleZ = lerp(bipedRightArm.rotateAngleZ, 0.85F + vib, p);
                bipedLeftArm.rotateAngleZ = lerp(bipedLeftArm.rotateAngleZ, -0.85F - vib, p);
            }
        } else if (state == EntityLSBoss.ANIM_SLAM) {
            // Violent AoE ground slam / energy release
            float slam = easeOut(Math.min(1.0F, t * 2.5F));
            float rec = t > 0.45F ? easeInOut((t - 0.45F) / 0.55F) : 0.0F;
            float w = 1.0F - rec;
            bipedBody.rotateAngleX = lerp(bipedBody.rotateAngleX, 0.50F * slam, w);
            bipedHead.rotateAngleX = lerp(bipedHead.rotateAngleX, 0.35F * slam, w);
            float armX = lerp(-2.45F, 0.35F, slam);
            bipedRightArm.rotateAngleX = lerp(bipedRightArm.rotateAngleX, armX, w);
            bipedLeftArm.rotateAngleX = lerp(bipedLeftArm.rotateAngleX, armX, w);
            bipedRightArm.rotateAngleZ = lerp(bipedRightArm.rotateAngleZ, 0.40F, w);
            bipedLeftArm.rotateAngleZ = lerp(bipedLeftArm.rotateAngleZ, -0.40F, w);
        } else if (state == EntityLSBoss.ANIM_STUNNED) {
            // Posture Broken: hunched forward, dizzy drooping head, limp dangling arms
            float in = easeOut(Math.min(1.0F, t * 6.0F));
            float out = t > 0.85F ? (1.0F - t) / 0.15F : 1.0F;
            float w = in * out;
            float dizzy = net.minecraft.util.math.MathHelper.sin(ageInTicks * 0.35F);
            bipedBody.rotateAngleX = lerp(bipedBody.rotateAngleX, 0.58F, w);
            bipedHead.rotateAngleX = lerp(bipedHead.rotateAngleX, 0.70F, w);
            bipedHead.rotateAngleY = dizzy * 0.38F * w;
            bipedHead.rotateAngleZ = net.minecraft.util.math.MathHelper.cos(ageInTicks * 0.25F) * 0.22F * w;
            bipedRightArm.rotateAngleX = lerp(bipedRightArm.rotateAngleX, -0.25F + dizzy * 0.12F, w);
            bipedLeftArm.rotateAngleX = lerp(bipedLeftArm.rotateAngleX, -0.25F - dizzy * 0.12F, w);
            bipedRightArm.rotateAngleZ = lerp(bipedRightArm.rotateAngleZ, 0.30F, w);
            bipedLeftArm.rotateAngleZ = lerp(bipedLeftArm.rotateAngleZ, -0.30F, w);
        }

        // ---- 3) Keep shoulders & hips physically locked to torso twist / lean
        if (bipedBody.rotateAngleY != 0.0F) {
            float s = net.minecraft.util.math.MathHelper.sin(bipedBody.rotateAngleY);
            bipedRightArm.rotationPointZ = s * 5.0F;
            bipedLeftArm.rotationPointZ = -s * 5.0F;
        }
        if (bipedBody.rotateAngleX > 0.20F) {
            float lean = Math.min(1.0F, (bipedBody.rotateAngleX - 0.20F) / 0.45F);
            bipedRightLeg.rotationPointZ = 4.2F * lean;
            bipedLeftLeg.rotationPointZ = 4.2F * lean;
            bipedRightLeg.rotationPointY = 12.0F - 2.2F * lean;
            bipedLeftLeg.rotationPointY = 12.0F - 2.2F * lean;
            bipedHead.rotationPointY = 1.2F * lean;
        }
    }
}
