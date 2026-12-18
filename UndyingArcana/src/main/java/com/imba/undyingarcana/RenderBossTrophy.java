package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Renders the Boss Trophy's floating rotating Boss Sigil & crest smoothly above the pedestal.
 */
@SideOnly(Side.CLIENT)
public class RenderBossTrophy extends TileEntitySpecialRenderer<BossTrophy.Tile> {
    @Override
    public void render(BossTrophy.Tile te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (te == null) return;
        BossBestiary.Entry e = BossBestiary.byId(te.bossId);
        ItemStack display = e != null ? BossBestiary.stackOf(e.sigilId, 1) : new ItemStack(ModItems.MYTHIC_CORE);
        if (display.isEmpty()) return;

        float time = (Minecraft.getMinecraft().world != null ? Minecraft.getMinecraft().world.getTotalWorldTime() : 0L) + partialTicks;
        float bob = MathHelper.sin(time * 0.09f) * 0.07f;
        float rot = (time * 2.4f) % 360.0f;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y + 1.18 + bob, z + 0.5);
        GlStateManager.rotate(rot, 0.0f, 1.0f, 0.0f);
        GlStateManager.scale(0.68f, 0.68f, 0.68f);
        Minecraft.getMinecraft().getRenderItem().renderItem(display, ItemCameraTransforms.TransformType.FIXED);
        GlStateManager.popMatrix();
    }
}
