/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Armory;
import com.imba.undyingarcana.DebugToggles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public final class PairRender {
    private PairRender() {
    }

    public static boolean paired(ItemStack s) {
        if (s.isEmpty() || s.getItem().getRegistryName() == null) {
            return false;
        }
        int[] a = Armory.parse(s.getItem().getRegistryName().toString());
        return a != null && Armory.PAIRED[a[0]];
    }

    static ItemStack copyFor(EntityLivingBase e) {
        if (DebugToggles.noPair) {
            return ItemStack.EMPTY;
        }
        ItemStack main = e.getHeldItemMainhand();
        return PairRender.paired(main) && e.getHeldItemOffhand().isEmpty() ? main : ItemStack.EMPTY;
    }

    public static void init() {
        for (RenderPlayer r : Minecraft.getMinecraft().getRenderManager().getSkinMap().values()) {
            r.addLayer(new Layer(r));
        }
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    public static final class Layer
    implements LayerRenderer<AbstractClientPlayer> {
        private final RenderPlayer render;

        public Layer(RenderPlayer render) {
            this.render = render;
        }

        @Override
        public void doRenderLayer(AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            ItemStack copy = PairRender.copyFor(p);
            if (copy.isEmpty()) {
                return;
            }
            EnumHandSide side = p.getPrimaryHand().opposite();
            boolean left = side == EnumHandSide.LEFT;
            GlStateManager.pushMatrix();
            if (p.isSneaking()) {
                GlStateManager.translate((float)0.0f, (float)0.2f, (float)0.0f);
            }
            this.render.getMainModel().postRenderArm(0.0625f, side);
            GlStateManager.rotate((float)-90.0f, (float)1.0f, (float)0.0f, (float)0.0f);
            GlStateManager.rotate((float)180.0f, (float)0.0f, (float)1.0f, (float)0.0f);
            GlStateManager.translate((float)((float)(left ? -1 : 1) / 16.0f), (float)0.125f, (float)-0.625f);
            Minecraft.getMinecraft().getItemRenderer().renderItemSide(p, copy, left ? ItemCameraTransforms.TransformType.THIRD_PERSON_LEFT_HAND : ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND, left);
            GlStateManager.popMatrix();
        }

        public boolean shouldCombineTextures() {
            return false;
        }
    }

    public static final class Events {
        @SubscribeEvent
        public void onHand(RenderSpecificHandEvent e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.getHand() != EnumHand.OFF_HAND || mc.player == null) {
                return;
            }
            ItemStack copy = PairRender.copyFor(mc.player);
            if (copy.isEmpty()) {
                return;
            }
            e.setCanceled(true);
            mc.getItemRenderer().renderItemInFirstPerson(mc.player, e.getPartialTicks(), e.getInterpolatedPitch(), EnumHand.OFF_HAND, e.getSwingProgress(), copy, e.getEquipProgress());
        }
    }
}

