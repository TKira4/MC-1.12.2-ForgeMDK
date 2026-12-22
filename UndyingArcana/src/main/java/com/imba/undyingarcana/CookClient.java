package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What the player sees at the Cooking Pot: the food in the broth, the stirring, the gauge over it and a line under the crosshair. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = "undyingarcana")
public final class CookClient {
    /** Broth by main food group: Protein, Grain, Vegetable, Fruit, Sweet. */
    private static final int[] BROTH = {0x8A4E2C, 0xC8A060, 0x7E9640, 0xB04A64, 0xD8B480};
    private static final int WATER = 0x8FB0B8, THIN = 0x9AA890, BURNT = 0x1C1612;
    private static final float SWIRL_SECS = 1.2f;
    private static final ItemStack SPOON = new ItemStack(Items.STICK);

    private CookClient() {
    }

    static void init() {
        ClientRegistry.bindTileEntitySpecialRenderer(FoodBlocks.TilePot.class, new Render());
    }

    // ================================================================ a line under the crosshair

    private static String hint(FoodBlocks.TilePot t) {
        ItemStack held = Minecraft.getMinecraft().player.getHeldItemMainhand();
        boolean bowl = held.getItem() == Items.BOWL;
        if (t.result != null) {
            return t.result.getBoolean("burnt") ? "\u00a78Burnt. \u00a77Sneak and right-click with an empty hand to throw it out"
                    : "\u00a76" + t.result.getString("name") + " x" + t.servings + (bowl ? "\u00a7f: right-click to take it" : "\u00a77: take it with a bowl");
        }
        if (!t.water) {
            return "\u00a77Fill it with water";
        }
        int n = t.ingredients.size(), heat = t.heat(), need = t.need();
        if (n < 2) {
            return "\u00a77Add food: " + n + "/4 (at least 2)";
        }
        if (heat == 0 && !t.ready()) {
            return "\u00a7eNo fire. \u00a77Magma or a lit furnace: gentle. Fire or lava: strong";
        }
        if (t.ready()) {
            String take = bowl ? "Right-click: take it" : "Take it with a bowl";
            return t.cook <= need + FoodBlocks.TilePot.BEST ? "\u00a76\u00a7l" + take + " now!" : heat == 2 ? "\u00a7cIt is burning! " + take : "\u00a7aDone, kept warm. " + take;
        }
        if (t.wants() >= 0) {
            return held.isEmpty() ? "\u00a76\u00a7lRight-click: stir!" : "\u00a76Stir it with an empty hand!";
        }
        return (heat == 2 ? "\u00a7cStrong fire" : "\u00a7aGentle fire") + "\u00a77: " + t.cook * 100 / need + "%" + (t.seasoned() ? "" : "\u00a78 - no salt yet");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.currentScreen != null || mc.world == null || mc.player == null
                || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        TileEntity te = mc.world.getTileEntity(hit.getBlockPos());
        if (!(te instanceof FoodBlocks.TilePot)) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        String s = hint((FoodBlocks.TilePot) te);
        int w = mc.fontRenderer.getStringWidth(s), x = sr.getScaledWidth() / 2 - w / 2, y = sr.getScaledHeight() / 2 + 34;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        UiKit.rect(x - 5, y - 4, x + w + 5, y + 12, 0xD0100C08);
        mc.fontRenderer.drawStringWithShadow(s, x, y, 0xFFFFFF);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        mc.getTextureManager().bindTexture(net.minecraft.client.gui.Gui.ICONS);
        GlStateManager.enableBlend();
    }

    // ================================================================ in the world

    private static final class Render extends TileEntitySpecialRenderer<FoodBlocks.TilePot> {
        @Override
        public void render(FoodBlocks.TilePot t, double x, double y, double z, float pt, int stage, float alpha) {
            if (t.getWorld() == null || !t.water && t.result == null) {
                return;
            }
            float secs = (t.getWorld().getTotalWorldTime() % 72000L + pt) / 20.0f, turn = secs * 8.0f;
            float swirl = t.swirl == 0L ? 1.0f : UiKit.clamp01((System.nanoTime() - t.swirl) / 1.0e9f / SWIRL_SECS);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y, z + 0.5);
            this.broth(t);
            GlStateManager.rotate(turn + 360.0f * UiKit.easeOutCubic(swirl), 0.0f, 1.0f, 0.0f);
            RenderHelper.enableStandardItemLighting();
            Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            int n = t.ingredients.size();
            for (int i = 0; i < n; ++i) {
                float a = 6.2831855f * i / n;
                GlStateManager.pushMatrix();
                GlStateManager.translate(n == 1 ? 0.0f : 0.15f * MathHelper.cos(a), 0.485f + 0.012f * MathHelper.sin(secs * 2.6f + i * 1.7f), n == 1 ? 0.0f : 0.15f * MathHelper.sin(a));
                GlStateManager.rotate(70.0f * i, 0.0f, 1.0f, 0.0f);
                GlStateManager.rotate(76.0f, 1.0f, 0.0f, 0.0f); // afloat, one edge a little under
                GlStateManager.scale(0.5f, 0.5f, 0.5f);
                Minecraft.getMinecraft().getRenderItem().renderItem(t.ingredients.get(i), ItemCameraTransforms.TransformType.FIXED);
                GlStateManager.popMatrix();
            }
            if (swirl < 1.0f) {
                GlStateManager.translate(0.2f, 0.68f, 0.0f);
                GlStateManager.rotate(14.0f, 0.0f, 0.0f, 1.0f);
                GlStateManager.rotate(45.0f, 0.0f, 0.0f, 1.0f); // the stick lies corner to corner in its picture: stand it up
                GlStateManager.scale(0.6f, 0.6f, 0.6f);
                Minecraft.getMinecraft().getRenderItem().renderItem(SPOON, ItemCameraTransforms.TransformType.FIXED);
            }
            GlStateManager.popMatrix();
            if (t.cooking() && Minecraft.getMinecraft().player.getDistanceSqToCenter(t.getPos()) < 64.0) {
                this.gauge(t, x, y, z);
            }
        }

        /** Lies on the water of the model and takes the colour of the dish as it cooks. */
        private void broth(FoodBlocks.TilePot t) {
            boolean served = t.result != null;
            if (!served && t.ingredients.isEmpty()) {
                return;
            }
            int group = served ? t.dish : FoodBlocks.mainGroup(t.ingredients), rgb = served && t.result.getBoolean("burnt") ? BURNT : group < 0 || group >= BROTH.length ? THIN : BROTH[group];
            int need = t.need();
            if (!served) {
                // hides the blue water of the model: seen through it, brown broth would look purple
                rgb = UiKit.blend(WATER, rgb, 0.15f + 0.85f * UiKit.clamp01((float) t.cook / need));
            }
            if (!served && t.heat() == 2 && t.cook > need + FoodBlocks.TilePot.BEST) {
                rgb = UiKit.blend(rgb, BURNT, UiKit.clamp01((float) (t.cook - need - FoodBlocks.TilePot.BEST) / FoodBlocks.TilePot.BURN));
            }
            int a = 255, r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
            // a light, grainy picture: the colour of the vertex is the colour of the broth
            TextureAtlasSprite s = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/concrete_powder_white");
            Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            float h = 0.3125f, y = 0.474f;
            BufferBuilder q = Tessellator.getInstance().getBuffer();
            q.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
            q.pos(-h, y, -h).tex(s.getMinU(), s.getMinV()).color(r, g, b, a).endVertex();
            q.pos(-h, y, h).tex(s.getMinU(), s.getMaxV()).color(r, g, b, a).endVertex();
            q.pos(h, y, h).tex(s.getMaxU(), s.getMaxV()).color(r, g, b, a).endVertex();
            q.pos(h, y, -h).tex(s.getMaxU(), s.getMinV()).color(r, g, b, a).endVertex();
            Tessellator.getInstance().draw();
            GlStateManager.disableBlend();
            RenderHelper.enableStandardItemLighting();
        }

        /** Turned to the player: how far it is, when to stir (light), when it is at its best (gold), and where it burns (red). */
        private void gauge(FoodBlocks.TilePot t, double px, double py, double pz) {
            int need = t.need(), best = need + FoodBlocks.TilePot.BEST, heat = t.heat(), w = 110, h = 10, x = -w / 2, y = -h / 2;
            // the way to burnt is long: it is drawn at a quarter of its length
            float end = best + (heat == 2 ? FoodBlocks.TilePot.BURN / 4.0f : 0.0f);
            GlStateManager.pushMatrix();
            GlStateManager.translate(px + 0.5, py + 1.15, pz + 0.5);
            GlStateManager.rotate(-this.rendererDispatcher.entityYaw, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(this.rendererDispatcher.entityPitch, 1.0f, 0.0f, 0.0f);
            GlStateManager.scale(-0.0105f, -0.0105f, 0.0105f);
            SmithClient.Render.flat(true);
            UiKit.rect(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF000000);
            UiKit.rect(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF8A6A38);
            UiKit.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF1A1410);
            float at = Math.min(end, t.cook <= best ? t.cook : best + (t.cook - best) / 4.0f);
            UiKit.rect(x, y, x + Math.round(w * at / end), y + h, heat == 2 ? 0xFFB85028 : heat == 1 ? 0xFF9A7038 : 0xFF5A5248);
            int half = FoodBlocks.TilePot.stirHalf(need);
            for (int i = 0; i < FoodBlocks.TilePot.STIRS; ++i) {
                int mid = FoodBlocks.TilePot.stirAt(need, i);
                boolean done = (t.stirred & 1 << i) != 0, missed = !done && t.cook > mid + half;
                UiKit.rect(x + Math.round(w * (mid - half) / end), y, x + Math.round(w * (mid + half) / end), y + h, done ? 0xFF58B858 : missed ? 0xFF6A3A30 : 0xFFD8D0B8);
            }
            UiKit.rect(x + Math.round(w * need / end), y, x + Math.round(w * best / end), y + h, 0xFFFFD858);
            if (heat == 2) {
                UiKit.rect(x + Math.round(w * best / end), y, x + w, y + h, 0xFF8A1C14);
            }
            int m = x + Math.round(w * at / end);
            UiKit.rect(m - 2, y - 5, m + 2, y + h + 5, 0xFF000000);
            UiKit.rect(m - 1, y - 4, m + 1, y + h + 4, 0xFFFFFFFF);
            SmithClient.Render.flat(false);
            GlStateManager.popMatrix();
        }
    }
}
