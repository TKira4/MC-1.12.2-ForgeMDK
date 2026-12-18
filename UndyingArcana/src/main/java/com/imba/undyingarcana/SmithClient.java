package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What the player sees and does at the forge, the anvil and the barrel: the hot piece, the gauge, the ring, the timed clicks. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = "undyingarcana")
public final class SmithClient {
    /** Where the six blows land along the piece, in blocks from its middle. */
    private static final float[] BLOW_X = {-0.16f, 0.14f, -0.04f, 0.24f, -0.24f, 0.04f};
    private static final int[] LIQUID = {0, 0x3F76E4, 0xA87420, 0x9CC4CC, 0x2C3FC0};
    private static boolean attack, use, spent;

    private SmithClient() {
    }

    static void init() {
        ClientRegistry.bindTileEntitySpecialRenderer(SmithStation.Tile.class, new Render());
        SmithStation.PIECE.setTileEntityItemStackRenderer(new PieceRenderer());
    }

    // ================================================================ clicks

    private static SmithStation.Tile aimed() {
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (mc.world == null || mc.player == null || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return null;
        }
        TileEntity t = mc.world.getTileEntity(hit.getBlockPos());
        return t instanceof SmithStation.Tile ? (SmithStation.Tile) t : null;
    }

    private static boolean hammer() {
        return Minecraft.getMinecraft().player.getHeldItemMainhand().getItem() == SmithStation.HAMMER;
    }

    private static boolean timed(SmithStation.Tile t) {
        return !t.piece.isEmpty() && (t.kind() != SmithStation.ANVIL || !SmithStation.shaped(t.piece));
    }

    /** The timed clicks are read every frame, not every tick: a tick is as long as the perfect moment itself. */
    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.START || mc.player == null) {
            return;
        }
        boolean l = GameSettings.isKeyDown(mc.gameSettings.keyBindAttack), r = GameSettings.isKeyDown(mc.gameSettings.keyBindUseItem);
        boolean hit = l && !attack, take = r && !use;
        attack = l;
        use = r;
        spent &= r;
        if (mc.currentScreen != null || !hit && !take) {
            return;
        }
        SmithStation.Tile t = aimed();
        if (t == null || !timed(t) || t.secs() < 0.2f) {
            return;
        }
        boolean anvil = t.kind() == SmithStation.ANVIL;
        if (anvil ? hit && hammer() : take) {
            spent |= take;
            SkillNet.NET.sendToServer(new SkillNet.MsgSmith(t.getPos(), t.at(t.secs())));
        }
    }

    /** The click that took a piece out does not put it back in while the button is still held. */
    @SubscribeEvent
    public static void onRight(PlayerInteractEvent.RightClickBlock e) {
        if (!e.getWorld().isRemote) {
            return;
        }
        TileEntity t = e.getWorld().getTileEntity(e.getPos());
        if (t instanceof SmithStation.Tile) {
            SmithStation.Tile s = (SmithStation.Tile) t;
            if (spent || timed(s) && s.kind() != SmithStation.ANVIL) {
                e.setCanceled(true);
                e.setCancellationResult(net.minecraft.util.EnumActionResult.SUCCESS);
            }
            spent |= e.getHand() == EnumHand.OFF_HAND;
        }
    }

    // ================================================================ a line under the crosshair

    private static String hint(SmithStation.Tile t) {
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack held = mc.player.getHeldItemMainhand();
        boolean piece = SmithStation.isPiece(held), empty = t.piece.isEmpty();
        long now = mc.world.getTotalWorldTime();
        int kind = t.kind();
        if (!empty && kind != SmithStation.ANVIL) {
            float d = t.at(t.secs()) - t.target(), half = SmithStation.work(t.piece).half;
            return !held.isEmpty() ? "\u00a7eEmpty your hand first" : d < -half ? "\u00a77Wait for the gold zone..." : d <= half ? "\u00a76\u00a7lRight-click: take it out!" : kind == SmithStation.FORGE ? "\u00a7cIt is burning! Right-click: take it out" : "\u00a7cToo long! Right-click: take it out";
        }
        if (kind == SmithStation.FORGE) {
            return piece ? (SmithStation.shaped(held) ? "\u00a7eIt has its shape: quench it in a barrel" : "Right-click: heat it") : "Right-click: choose a piece to forge";
        }
        if (kind == SmithStation.ANVIL) {
            if (empty) {
                return !piece ? "\u00a77Bring a hot piece from the forge" : SmithStation.shaped(held) ? "\u00a7eIt has its shape: quench it in a barrel" : SmithStation.heat(held, now) < SmithStation.COLD ? "\u00a7eToo cold: heat it in a forge" : "Right-click: lay it on the anvil";
            }
            return SmithStation.shaped(t.piece) ? (held.isEmpty() ? "\u00a7aShaped! Right-click: take it to the barrel" : "\u00a7aShaped! \u00a7eTake it with an empty hand")
                    : SmithStation.heat(t.piece, now) < SmithStation.COLD ? "\u00a7cToo cold: \u00a7etake it with an empty hand and heat it" : !hammer() ? "\u00a7eHold a Smithing Hammer" : "Left-click when the ring meets the gold";
        }
        if (piece) {
            return !SmithStation.shaped(held) ? "\u00a7eStrike it on an anvil first" : "Right-click: quench it" + (t.charges > 0 ? " in " + Smithing.QUENCH[t.bath].toLowerCase() : " in air");
        }
        if (t.charges > 0) {
            int q = t.bath;
            return "\u00a7f" + Smithing.QUENCH[q] + " x" + t.charges + "\u00a77: " + Gear.STAT[Smithing.QUENCH_STAT[q][0]] + " / " + Gear.STAT[Smithing.QUENCH_STAT[q][1]];
        }
        return "\u00a77Fill it: water, 4 seeds, 2 salt or 3 lapis";
    }

    /** Last, so that it lies over the quest list. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        SmithStation.Tile t = e.getType() == RenderGameOverlayEvent.ElementType.ALL && mc.currentScreen == null ? aimed() : null;
        if (t == null) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        String s = hint(t);
        int w = mc.fontRenderer.getStringWidth(s), x = sr.getScaledWidth() / 2 - w / 2, y = sr.getScaledHeight() / 2 + 34;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        UiKit.rect(x - 5, y - 4, x + w + 5, y + 12, 0xD0100C08);
        mc.fontRenderer.drawStringWithShadow(s, x, y, 0xFFFFFF);
        if (t.kind() == SmithStation.ANVIL && !t.piece.isEmpty()) {
            int[] b = SmithStation.blows(t.piece);
            int x0 = sr.getScaledWidth() / 2 - Smithing.STRIKES * 8;
            for (int i = 0; i < Smithing.STRIKES; ++i) {
                UiKit.rect(x0 + i * 16 + 1, y + 15, x0 + i * 16 + 15, y + 22, 0xFF000000);
                UiKit.rect(x0 + i * 16 + 2, y + 16, x0 + i * 16 + 14, y + 21, i >= b.length ? 0xFF4A4137 : b[i] >= 1000 ? 0xFFFFD858 : b[i] >= 600 ? 0xFF58B858 : 0xFFB84030);
            }
            UiKit.bar(x0 + 1, y + 24, 94, 6, SmithStation.heat(t.piece, mc.world.getTotalWorldTime()), 0xFFD06020, 0xFFFFB060);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        mc.getTextureManager().bindTexture(net.minecraft.client.gui.Gui.ICONS);
        GlStateManager.enableBlend();
    }

    // ================================================================ hot metal

    /** The colour of metal at a heat of 0..1. */
    static int glow(float t) {
        return t < 0.35f ? UiKit.blend(0xFF3A2A26, 0xFF9A2010, t / 0.35f) : t < 0.7f ? UiKit.blend(0xFF9A2010, 0xFFFF8A20, (t - 0.35f) / 0.35f)
                : UiKit.blend(0xFFFF8A20, 0xFFFFF4C8, (t - 0.7f) / 0.3f);
    }

    /** Draws the item about the origin; hot metal shines by itself and takes the colour of its heat, pixel for pixel. */
    static void hot(ItemStack s, float heat, boolean lit) {
        Minecraft mc = Minecraft.getMinecraft();
        float ox = OpenGlHelper.lastBrightnessX, oy = OpenGlHelper.lastBrightnessY;
        if (heat > 0.05f && lit) {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(ox, 240.0f * Math.min(1.0f, heat * 1.6f)), oy);
        }
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();
        // as in a slot: flat and corner to corner, however its model was built
        IBakedModel m = ForgeHooksClient.handleCameraTransforms(mc.getRenderItem().getItemModelWithOverrides(s, null, null), ItemCameraTransforms.TransformType.GUI, false);
        mc.getRenderItem().renderItem(s, m);
        if (heat > 0.05f && !m.isBuiltInRenderer()) {
            int rgb = glow(heat), argb = (int) (225.0f * Math.min(1.0f, heat * 1.25f)) << 24 | rgb & 0xFFFFFF;
            GlStateManager.pushMatrix();
            GlStateManager.translate(-0.5f, -0.5f, -0.5f);
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            mc.getTextureManager().getTexture(TextureMap.LOCATION_BLOCKS_TEXTURE).setBlurMipmap(false, false);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.enableRescaleNormal();
            GlStateManager.disableLighting();
            GlStateManager.depthFunc(515);
            GlStateManager.enablePolygonOffset();
            GlStateManager.doPolygonOffset(-1.0f, -1.0f);
            // the colour of the vertex, the shape of the texture
            GlStateManager.glTexEnvi(8960, 8704, 34160);
            GlStateManager.glTexEnvi(8960, 34161, 7681);
            GlStateManager.glTexEnvi(8960, 34176, 34167);
            GlStateManager.glTexEnvi(8960, 34192, 768);
            GlStateManager.glTexEnvi(8960, 34162, 8448);
            GlStateManager.glTexEnvi(8960, 34184, 5890);
            GlStateManager.glTexEnvi(8960, 34200, 770);
            GlStateManager.glTexEnvi(8960, 34185, 34167);
            GlStateManager.glTexEnvi(8960, 34201, 770);
            overlay(m, argb);
            GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0); // and its shine on top
            overlay(m, (int) (130.0f * heat) << 24 | 0xFF6A18);
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.glTexEnvi(8960, 8704, 8448);
            GlStateManager.disablePolygonOffset();
            GlStateManager.enableLighting();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, ox, oy);
    }

    private static void overlay(IBakedModel m, int argb) {
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(7, DefaultVertexFormats.ITEM);
        for (int i = 0; i < 7; ++i) {
            List<BakedQuad> quads = m.getQuads((IBlockState) null, i == 6 ? null : EnumFacing.values()[i], 0L);
            for (BakedQuad q : quads) {
                LightUtil.renderQuadColor(b, q, argb);
            }
        }
        Tessellator.getInstance().draw();
    }

    /** The unfinished piece in a hand, on the ground or in a slot. */
    private static final class PieceRenderer extends TileEntityItemStackRenderer {
        @Override
        public void renderByItem(ItemStack s, float pt) {
            Item it = SmithStation.product(s);
            Minecraft mc = Minecraft.getMinecraft();
            if (it == null || mc.world == null) {
                return;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.5f, 0.5f, 0.5f);
            hot(new ItemStack(it), SmithStation.heat(s, mc.world.getTotalWorldTime()), true);
            GlStateManager.popMatrix();
        }
    }

    // ================================================================ in the world

    private static void ring(float x, float in, float out, int rgb, float alpha) {
        if (out <= 0.0f) {
            return;
        }
        in = Math.max(0.0f, in);
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(8, DefaultVertexFormats.POSITION_COLOR); // quad strip
        int al = (int) (255.0f * UiKit.clamp01(alpha)), r = rgb >> 16 & 255, g = rgb >> 8 & 255, bl = rgb & 255;
        for (int i = 0; i <= 40; ++i) {
            float c = MathHelper.cos(i * 0.15707964f), s = MathHelper.sin(i * 0.15707964f);
            b.pos(x + c * in, 0.0, s * in).color(r, g, bl, al).endVertex();
            b.pos(x + c * out, 0.0, s * out).color(r, g, bl, al).endVertex();
        }
        Tessellator.getInstance().draw();
    }

    private static final class Render extends TileEntitySpecialRenderer<SmithStation.Tile> {
        @Override
        public void render(SmithStation.Tile t, double x, double y, double z, float pt, int stage, float alpha) {
            IBlockState st = t.getWorld().getBlockState(t.getPos());
            if (!(st.getBlock() instanceof SmithStation.BlockStation)) {
                return;
            }
            int kind = t.kind();
            float secs = t.secs(), at = t.at(secs);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y, z + 0.5);
            GlStateManager.pushMatrix();
            GlStateManager.rotate(-st.getValue(SmithStation.BlockStation.FACING).getHorizontalAngle(), 0.0f, 1.0f, 0.0f);
            if (kind == SmithStation.BARREL && t.charges > 0) {
                liquid(t);
            }
            if (!t.piece.isEmpty()) {
                this.piece(t, kind, secs, at);
            }
            GlStateManager.popMatrix();
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player.getDistanceSqToCenter(t.getPos()) < 64.0) {
                this.signs(t, kind, secs, at);
            }
            GlStateManager.popMatrix();
        }

        private static void liquid(SmithStation.Tile t) {
            TextureAtlasSprite w = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/water_still");
            Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            float y = 0.42f + 0.055f * Math.min(t.charges, SmithStation.MAX_BATH), h = 0.375f;
            int rgb = LIQUID[t.bath], r = Math.min(255, (rgb >> 16 & 255) + 30), g = Math.min(255, (rgb >> 8 & 255) + 30), b = Math.min(255, (rgb & 255) + 30);
            RenderHelper.disableStandardItemLighting();
            boolean water = t.bath == 1;
            if (!water) {
                GlStateManager.disableTexture2D(); // the game's water is blue already: other baths take only their own colour
            }
            BufferBuilder q = Tessellator.getInstance().getBuffer();
            q.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
            int c = water ? 255 : 0;
            q.pos(-h, y, -h).tex(w.getMinU(), w.getMinV()).color(c | r, c | g, c | b, 255).endVertex();
            q.pos(-h, y, h).tex(w.getMinU(), w.getMaxV()).color(c | r, c | g, c | b, 255).endVertex();
            q.pos(h, y, h).tex(w.getMaxU(), w.getMaxV()).color(c | r, c | g, c | b, 255).endVertex();
            q.pos(h, y, -h).tex(w.getMaxU(), w.getMinV()).color(c | r, c | g, c | b, 255).endVertex();
            Tessellator.getInstance().draw();
            GlStateManager.enableTexture2D();
            RenderHelper.enableStandardItemLighting();
        }

        private void piece(SmithStation.Tile t, int kind, float secs, float at) {
            ItemStack made = new ItemStack(SmithStation.product(t.piece));
            if (made.isEmpty()) {
                return;
            }
            float in = UiKit.easeOutCubic(UiKit.clamp01(secs * 4.0f)), cold = SmithStation.heat(t.piece, t.getWorld().getTotalWorldTime());
            float heat = kind == SmithStation.FORGE ? at : kind == SmithStation.ANVIL ? cold : cold * Math.max(0.0f, 1.0f - at * 1.4f);
            GlStateManager.pushMatrix();
            RenderHelper.enableStandardItemLighting();
            if (kind == SmithStation.BARREL) {
                boolean longOne = !Gear.isArmor(made);
                GlStateManager.translate(0.0f, 1.45f - 0.5f * in, 0.0f);
                GlStateManager.rotate(longOne ? -135.0f : 0.0f, 0.0f, 0.0f, 1.0f); // point first
                GlStateManager.scale(0.85f, 0.85f, 0.85f);
            } else {
                boolean first = t.beat <= 1 || SmithStation.blows(t.piece).length == 0;
                float lift = first ? 0.3f * (1.0f - in) : 0.0f, jolt = kind == SmithStation.ANVIL && t.last >= 0.0f ? 0.03f * UiKit.clamp01(1.0f - secs * 7.0f) : 0.0f;
                GlStateManager.translate(0.0f, (kind == SmithStation.FORGE ? 0.77f : 0.99f) + lift + jolt, 0.0f);
                GlStateManager.rotate(90.0f, 1.0f, 0.0f, 0.0f);
                GlStateManager.rotate(-45.0f, 0.0f, 0.0f, 1.0f); // the long way across
                GlStateManager.scale(0.9f, 0.9f, 0.14f); // its slot pose may lean out of the plane: press it flat
            }
            hot(made, heat, true);
            GlStateManager.popMatrix();
            if (kind == SmithStation.ANVIL && !SmithStation.shaped(t.piece) && cold >= SmithStation.COLD) {
                this.rings(t, secs, at);
            }
        }

        private void rings(SmithStation.Tile t, float secs, float at) {
            int n = SmithStation.blows(t.piece).length;
            float half = 0.55f * SmithStation.work(t.piece).half, hit = 0.1f, x = BLOW_X[n], r = hit + (t.target() - at) * 0.55f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0f, 1.03f, 0.0f);
            flat(true);
            ring(x, 0.0f, hit + half, 0x000000, 0.4f);
            ring(x, hit - half, hit + half, 0xC88A28, 0.8f);
            ring(x, hit - half * 0.5f, hit + half * 0.5f, 0xFFE070, 1.0f);
            if (at > 0.0f) {
                ring(x, r - 0.019f, r + 0.019f, 0x000000, 0.7f);
                ring(x, r - 0.011f, r + 0.011f, 0xFFFFFF, 1.0f);
            }
            flat(false);
            GlStateManager.popMatrix();
        }

        /** Plain colours over everything, in full light; and back. */
        private static void flat(boolean on) {
            if (on) {
                RenderHelper.disableStandardItemLighting();
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
                GlStateManager.disableTexture2D();
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                GlStateManager.disableCull();
                GlStateManager.disableDepth();
                GlStateManager.depthMask(false);
            } else {
                GlStateManager.depthMask(true);
                GlStateManager.enableDepth();
                GlStateManager.enableCull();
                GlStateManager.enableTexture2D();
                GlStateManager.disableBlend();
                GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
                RenderHelper.enableStandardItemLighting();
            }
        }

        /** Turned to the player: the gauge of the fire and the bath, and how the last step went. */
        private void signs(SmithStation.Tile t, int kind, float secs, float at) {
            boolean gauge = !t.piece.isEmpty() && kind != SmithStation.ANVIL, note = !t.note.isEmpty() && secs < 3.0f, word = t.last >= 0.0f && secs < 0.9f;
            if (!gauge && !note && !word) {
                return;
            }
            FontRenderer f = Minecraft.getMinecraft().fontRenderer;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.0f, !gauge ? 1.35f : kind == SmithStation.BARREL ? 1.85f : 1.55f, 0.0f);
            GlStateManager.rotate(-this.rendererDispatcher.entityYaw, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(this.rendererDispatcher.entityPitch, 1.0f, 0.0f, 0.0f);
            GlStateManager.scale(-0.0125f, -0.0125f, 0.0125f);
            flat(true);
            GlStateManager.enableTexture2D();
            if (gauge) {
                this.gauge(t, kind, at);
            }
            if (note || word) {
                String s = note ? t.note : t.last >= 1.0f ? "\u00a76\u00a7lPERFECT!" : t.last >= 0.6f ? "\u00a7a\u00a7lGood" : t.last > 0.0f ? "\u00a7e\u00a7lWeak" : "\u00a7c\u00a7lMiss";
                float size = (note ? 2.2f : 1.8f) * UiKit.easeOutBack(UiKit.clamp01(secs * 5.0f));
                GlStateManager.translate(0.0f, (gauge ? -50.0f : 0.0f) - 14.0f * UiKit.easeOutCubic(UiKit.clamp01(secs)), 0.0f);
                GlStateManager.scale(size, size, 1.0f);
                f.drawStringWithShadow(s, -f.getStringWidth(s) / 2.0f, -4.0f, 0xFFFFFF);
            }
            flat(false);
            GlStateManager.popMatrix();
        }

        /** Lying across, over the station: the gold zone is where to take the piece out. */
        private void gauge(SmithStation.Tile t, int kind, float at) {
            int w = 110, h = 12, x = -w / 2, y = -h / 2;
            UiKit.rect(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF000000);
            UiKit.rect(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF8A6A38);
            UiKit.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
            int bath = t.charges > 0 ? 0xFF000000 | LIQUID[t.bath] : 0xFF9AA4AC;
            for (int i = 0; i < w; i += 2) {
                float p = (float) i / w;
                int c = kind == SmithStation.FORGE ? glow(p) : UiKit.blend(0xFFE0682A, bath, p);
                UiKit.rect(x + i, y, x + i + 2, y + h, p <= at ? c : UiKit.blend(c, 0xFF0C0A08, 0.72f));
            }
            float tg = t.target(), half = SmithStation.work(t.piece).half;
            for (int i = 1; i <= 2; ++i) {
                UiKit.rect(x + Math.round((tg - half / i) * w), y, x + Math.round((tg + half / i) * w), y + h, i == 1 ? 0xFFA67C22 : 0xFFFFD858);
            }
            int m = x + Math.round(at * w);
            UiKit.rect(m - 2, y - 6, m + 2, y + h + 6, 0xFF000000);
            UiKit.rect(m - 1, y - 5, m + 1, y + h + 5, 0xFFFFFFFF);
        }
    }
}
