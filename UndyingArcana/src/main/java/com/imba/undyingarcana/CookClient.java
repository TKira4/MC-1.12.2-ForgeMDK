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
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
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

/** What the player sees at the Cooking Pot, the Frying Pan and the Cutting Board: the food, the stirring, flipping and chopping, a gauge and a line under the crosshair. */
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
        ClientRegistry.bindTileEntitySpecialRenderer(Kitchen.TilePan.class, new PanRender());
        ClientRegistry.bindTileEntitySpecialRenderer(Kitchen.TileBoard.class, new BoardRender());
    }

    // ================================================================ a line under the crosshair

    private static String hint(FoodBlocks.TileCook t) {
        return t instanceof Kitchen.TilePan ? hint((Kitchen.TilePan) t) : t instanceof Kitchen.TileBoard ? hint((Kitchen.TileBoard) t) : hint((FoodBlocks.TilePot) t);
    }

    private static String hint(Kitchen.TileBoard t) {
        ItemStack held = Minecraft.getMinecraft().player.getHeldItemMainhand(), pile = t.pile();
        if (pile.isEmpty()) {
            return Kitchen.TileBoard.choppable(held) && !Food.cut(held) ? "\u00a7fRight-click: lay it on the board" : "\u00a77Lay meat, fish, vegetables or fruit on it";
        }
        String name = "\u00a76" + pile.getDisplayName() + " x" + pile.getCount();
        return Food.cut(pile) ? name + "\u00a7a chopped. " + (held.isEmpty() ? "\u00a7fRight-click: take it" : "\u00a77Take it with an empty hand")
                : name + (held.getItem() == Kitchen.KNIFE ? "\u00a7f: right-click to chop " : "\u00a77: chop it with a Kitchen Knife ") + t.chops + "/" + Kitchen.TileBoard.CHOPS;
    }

    private static String hint(Kitchen.TilePan t) {
        boolean hand = Minecraft.getMinecraft().player.getHeldItemMainhand().isEmpty();
        if (t.burnt) {
            return "\u00a78Burnt. \u00a77Scrape it out with an empty hand";
        }
        if (t.ingredients.isEmpty()) {
            return "\u00a77Add 1-3 foods";
        }
        int heat = t.heat(), need = t.need(), cook = t.done[t.down];
        boolean late = cook > need + Kitchen.TilePan.BEST;
        if (t.ready() || t.wantsFlip()) {
            String what = (hand ? "Right-click: " : "Empty hand: ") + (t.ready() ? "take it" : "flip");
            return !late ? "\u00a76\u00a7l" + what + " now!" : heat == 2 ? "\u00a7cIt is burning! " + what : "\u00a7aDone, kept warm. " + what;
        }
        if (heat == 0) {
            return "\u00a7eNo fire. \u00a77Magma or a lit furnace: gentle. Fire or lava: strong";
        }
        return (heat == 2 ? "\u00a7cStrong fire" : "\u00a7aGentle fire") + "\u00a77, " + (t.done[1 - t.down] >= need ? "second" : "first") + " side: " + cook * 100 / need + "%" + (t.seasoned() ? "" : "\u00a78 - no salt yet");
    }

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
        if (!(te instanceof FoodBlocks.TileCook)) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        String s = hint((FoodBlocks.TileCook) te);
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
                if (Food.cut(t.ingredients.get(i))) {
                    slices(t.ingredients.get(i), 4, 0.03f, 0.3f);
                } else {
                    GlStateManager.rotate(76.0f, 1.0f, 0.0f, 0.0f); // afloat, one edge a little under
                    GlStateManager.scale(0.5f, 0.5f, 0.5f);
                    Minecraft.getMinecraft().getRenderItem().renderItem(t.ingredients.get(i), ItemCameraTransforms.TransformType.FIXED);
                }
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

        private void gauge(FoodBlocks.TilePot t, double x, double y, double z) {
            int need = t.need(), n = FoodBlocks.TilePot.STIRS;
            int[] mid = new int[n];
            for (int i = 0; i < n; ++i) {
                mid[i] = FoodBlocks.TilePot.stirAt(need, i);
            }
            bar(x, y + 1.15, z, t.cook, need, FoodBlocks.TilePot.BEST, FoodBlocks.TilePot.BURN, t.heat(), mid, FoodBlocks.TilePot.stirHalf(need), t.stirred);
            endBar();
        }
    }

    /**
     * Turned to the player: how far it is, when to stir (light), when it is at its best (gold), and where it burns (red).
     * Leaves the drawing open below it: endBar() closes it.
     */
    private static void bar(double px, double py, double pz, int cook, int need, int bestFor, int burnFor, int heat, int[] mid, int half, int stirred) {
        int best = need + bestFor, w = 110, h = 10, x = -w / 2, y = -h / 2;
        // the way to burnt is long: it is drawn at a quarter of its length
        float end = best + (heat == 2 ? burnFor / 4.0f : 0.0f);
        TileEntityRendererDispatcher view = TileEntityRendererDispatcher.instance;
        GlStateManager.pushMatrix();
        GlStateManager.translate(px + 0.5, py, pz + 0.5);
        GlStateManager.rotate(-view.entityYaw, 0.0f, 1.0f, 0.0f);
        GlStateManager.rotate(view.entityPitch, 1.0f, 0.0f, 0.0f);
        GlStateManager.scale(-0.0105f, -0.0105f, 0.0105f);
        SmithClient.Render.flat(true);
        UiKit.rect(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF000000);
        UiKit.rect(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF8A6A38);
        UiKit.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF1A1410);
        float at = Math.min(end, cook <= best ? cook : best + (cook - best) / 4.0f);
        UiKit.rect(x, y, x + Math.round(w * at / end), y + h, heat == 2 ? 0xFFB85028 : heat == 1 ? 0xFF9A7038 : 0xFF5A5248);
        for (int i = 0; i < mid.length; ++i) {
            boolean done = (stirred & 1 << i) != 0, missed = !done && cook > mid[i] + half;
            UiKit.rect(x + Math.round(w * (mid[i] - half) / end), y, x + Math.round(w * (mid[i] + half) / end), y + h, done ? 0xFF58B858 : missed ? 0xFF6A3A30 : 0xFFD8D0B8);
        }
        UiKit.rect(x + Math.round(w * need / end), y, x + Math.round(w * best / end), y + h, 0xFFFFD858);
        if (heat == 2) {
            UiKit.rect(x + Math.round(w * best / end), y, x + w, y + h, 0xFF8A1C14);
        }
        int m = x + Math.round(w * at / end);
        UiKit.rect(m - 2, y - 5, m + 2, y + h + 5, 0xFF000000);
        UiKit.rect(m - 1, y - 4, m + 1, y + h + 4, 0xFFFFFFFF);
    }

    private static void endBar() {
        SmithClient.Render.flat(false);
        GlStateManager.popMatrix();
    }

    // ================================================================ food lying flat

    /** Quads lying flat at height y, seen from both sides, in the colour given; x and z from the middle. */
    private static void quad(BufferBuilder q, TextureAtlasSprite s, float x0, float x1, float z0, float z1, float y, double u0, double u1, int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        q.pos(x0, y, z0).tex(s.getInterpolatedU(u0), s.getMinV()).color(r, g, b, 255).endVertex();
        q.pos(x0, y, z1).tex(s.getInterpolatedU(u0), s.getMaxV()).color(r, g, b, 255).endVertex();
        q.pos(x1, y, z1).tex(s.getInterpolatedU(u1), s.getMaxV()).color(r, g, b, 255).endVertex();
        q.pos(x1, y, z0).tex(s.getInterpolatedU(u1), s.getMinV()).color(r, g, b, 255).endVertex();
    }

    private static BufferBuilder begin() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableCull();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        BufferBuilder q = Tessellator.getInstance().getBuffer();
        q.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        return q;
    }

    private static void end() {
        Tessellator.getInstance().draw();
        GlStateManager.enableCull();
        RenderHelper.enableStandardItemLighting();
    }

    /** The picture of a food cut into strips with gaps between them, a few layers thick. One part: the food whole. */
    private static void slices(ItemStack food, int parts, float gap, float size) {
        TextureAtlasSprite s = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getItemModel(food).getParticleTexture();
        BufferBuilder q = begin();
        float wide = size / parts, left = -(size + gap * (parts - 1)) / 2.0f;
        for (int layer = 0; layer < 5; ++layer) {
            for (int i = 0; i < parts; ++i) {
                float x = left + i * (wide + gap);
                // the pieces do not lie in a perfect row
                float z = parts == 1 ? 0.0f : 0.012f * (i % 2 * 2 - 1);
                quad(q, s, x, x + wide, z - size / 2.0f, z + size / 2.0f, 0.008f * (layer - 2), 16.0 * i / parts, 16.0 * (i + 1) / parts, layer % 4 == 0 ? 0xFFFFFF : 0x9A9088);
            }
        }
        end();
    }

    private static void egg(boolean cooked) {
        TextureAtlasSprite s = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/concrete_powder_white");
        BufferBuilder q = begin();
        int white = cooked ? 0xFFFFFF : 0xD8DCC8, yolk = cooked ? 0xF8B030 : 0xF0C848;
        for (int side = -1; side <= 1; side += 2) {
            quad(q, s, -0.13f, 0.13f, -0.08f, 0.08f, 0.004f * side, 0.0, 16.0, white);
            quad(q, s, -0.09f, 0.09f, -0.12f, 0.12f, 0.006f * side, 0.0, 16.0, white);
            quad(q, s, -0.05f, 0.05f, -0.05f, 0.05f, 0.016f * side, 0.0, 16.0, yolk);
        }
        end();
    }

    private static final class PanRender extends TileEntitySpecialRenderer<Kitchen.TilePan> {
        private static final float FLIP_SECS = 0.55f;
        private static final int[] NONE = new int[0];

        @Override
        public void render(Kitchen.TilePan t, double x, double y, double z, float pt, int stage, float alpha) {
            if (t.getWorld() == null) {
                return;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y + 0.1, z + 0.5);
            if (t.burnt) {
                TextureAtlasSprite s = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/concrete_powder_white");
                BufferBuilder q = begin();
                quad(q, s, -0.2f, 0.16f, -0.14f, 0.18f, 0.0f, 0.0, 16.0, 0x241C18);
                quad(q, s, -0.12f, 0.2f, -0.2f, 0.12f, 0.012f, 0.0, 16.0, 0x16100E);
                end();
            }
            int n = t.ingredients.size(), need = t.need();
            float f = t.swirl == 0L ? 1.0f : UiKit.clamp01((System.nanoTime() - t.swirl) / 1.0e9f / FLIP_SECS);
            // in the air the side that was up turns under
            int up = f < 0.5f ? t.down : 1 - t.down;
            boolean cooked = t.done[up] >= need * 0.6f;
            for (int i = 0; i < n; ++i) {
                ItemStack food = t.ingredients.get(i);
                float a = 6.2831855f * i / n + 0.6f, r = n == 1 ? 0.0f : 0.14f;
                GlStateManager.pushMatrix();
                GlStateManager.translate(r * MathHelper.cos(a), 0.012f * i + 1.8f * f * (1.0f - f), r * MathHelper.sin(a));
                GlStateManager.rotate(180.0f * ((t.stirs & 1) - 1.0f + f), 1.0f, 0.0f, 0.0f);
                GlStateManager.rotate(55.0f * i, 0.0f, 1.0f, 0.0f);
                if (food.getItem() == Items.EGG) {
                    egg(cooked);
                } else {
                    slices(cooked ? FoodBlocks.done(food) : food, Food.cut(food) ? 4 : 1, 0.025f, n == 1 ? 0.46f : Food.cut(food) ? 0.27f : 0.33f);
                }
                GlStateManager.popMatrix();
            }
            GlStateManager.popMatrix();
            if (t.cooking() && Minecraft.getMinecraft().player.getDistanceSqToCenter(t.getPos()) < 64.0) {
                int best = Kitchen.TilePan.BEST, other = t.done[1 - t.down];
                bar(x, y + 0.8, z, t.done[t.down], need, best, Kitchen.TilePan.BURN, t.heat(), NONE, 0, 0);
                // the side that is up: grey until done, then gold, or brown if it stayed down too long
                UiKit.rect(-56, 11, 56, 17, 0xFF000000);
                UiKit.rect(-55, 12, -55 + Math.round(110.0f * Math.min(1.0f, (float) other / need)), 16, other < need ? 0xFF8A8278 : other <= need + best ? 0xFFFFD858 : 0xFF8A5A30);
                endBar();
            }
        }
    }

    private static final class BoardRender extends TileEntitySpecialRenderer<Kitchen.TileBoard> {
        private static final float CHOP_SECS = 0.22f;
        private static ItemStack knife = ItemStack.EMPTY;

        @Override
        public void render(Kitchen.TileBoard t, double x, double y, double z, float pt, int stage, float alpha) {
            ItemStack pile = t.pile();
            if (t.getWorld() == null || pile.isEmpty()) {
                return;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y + 0.145, z + 0.5);
            GlStateManager.rotate(-net.minecraft.util.EnumFacing.getHorizontal(t.getBlockMetadata() & 3).getHorizontalAngle(), 0.0f, 1.0f, 0.0f);
            int parts = 1 + (Food.cut(pile) ? Kitchen.TileBoard.CHOPS : t.chops);
            slices(pile, parts, 0.04f, 0.5f);
            if (pile.getCount() > 1) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(0.03f, 0.042f, 0.03f);
                slices(pile, parts, 0.04f, 0.46f);
                GlStateManager.popMatrix();
            }
            float f = t.swirl == 0L ? 1.0f : UiKit.clamp01((System.nanoTime() - t.swirl) / 1.0e9f / CHOP_SECS);
            if (f < 1.0f) {
                if (knife.isEmpty()) {
                    knife = new ItemStack(Kitchen.KNIFE);
                }
                RenderHelper.enableStandardItemLighting();
                Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
                GlStateManager.translate(0.0f, 0.16f + 0.3f * f, 0.0f);
                GlStateManager.rotate(-90.0f, 0.0f, 1.0f, 0.0f);
                GlStateManager.rotate(45.0f, 0.0f, 0.0f, 1.0f); // it lies corner to corner in its picture: lay it level
                GlStateManager.scale(0.8f, 0.8f, 0.8f);
                Minecraft.getMinecraft().getRenderItem().renderItem(knife, ItemCameraTransforms.TransformType.FIXED);
            }
            GlStateManager.popMatrix();
        }
    }
}
