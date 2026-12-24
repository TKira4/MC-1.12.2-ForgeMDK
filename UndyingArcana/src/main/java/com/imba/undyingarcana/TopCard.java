package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The card that names a moment: a domain opening, a gate entered, an event begun. It stands under the boss bars, never
 * across the middle of the fight, and shrinks to fit the screen. The titles of gates and events travel as the game's own
 * title packets with {@link Titles#MARK} in front; the card takes them over before the game draws them across the crosshair.
 */
@SideOnly(Side.CLIENT)
public final class TopCard {
    private static java.lang.reflect.Field title, sub, in, stay, out;
    private static boolean broken;
    private static String main = "", under = "";
    private static int total, left;

    /** Whether a card is on the screen (or about to be): the quests at the side step back for it. */
    static boolean showing() {
        return left > 0;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        if (mc.world == null) {
            left = 0;
            return;
        }
        // a domain's own card goes first
        if (left > 0 && !mc.isGamePaused() && !DomainClient.naming()) {
            --left;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onFrame(RenderGameOverlayEvent.Pre e) {
        if (e.getType() == RenderGameOverlayEvent.ElementType.ALL && !broken) {
            take(Minecraft.getMinecraft().ingameGUI);
        }
    }

    private static void take(GuiIngame gui) {
        try {
            if (title == null) {
                title = ReflectionHelper.findField(GuiIngame.class, "displayedTitle", "field_175201_x");
                sub = ReflectionHelper.findField(GuiIngame.class, "displayedSubTitle", "field_175200_y");
                in = ReflectionHelper.findField(GuiIngame.class, "titleFadeIn", "field_175199_z");
                stay = ReflectionHelper.findField(GuiIngame.class, "titleDisplayTime", "field_175192_A");
                out = ReflectionHelper.findField(GuiIngame.class, "titleFadeOut", "field_175193_B");
            }
            String t = (String) title.get(gui);
            if (t == null || !t.startsWith(Titles.MARK)) {
                return;
            }
            String s = (String) sub.get(gui);
            main = t.substring(Titles.MARK.length());
            under = s == null ? "" : s;
            left = total = Math.max(20, in.getInt(gui) + stay.getInt(gui) + out.getInt(gui));
            gui.displayTitle(null, null, -1, -1, -1);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            // the game's own title is still there
            broken = true;
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || left <= 0 || DebugToggles.noHud || FxCine.off || DomainClient.naming()) {
            return;
        }
        float u = (total - left + e.getPartialTicks()) / total;
        draw(Minecraft.getMinecraft().fontRenderer, e.getResolution().getScaledWidth(), e.getResolution().getScaledHeight(), u, "", main, under,
                new float[]{1.0f, 0.90f, 0.62f}, new float[]{0.80f, 0.56f, 0.20f});
    }

    /** One card, u from 0 (it opens) to 1 (it is gone). */
    static void draw(FontRenderer fr, int sw, int sh, float u, String top, String main, String sub, float[] core, float[] edge) {
        u = Math.max(0.0f, Math.min(1.0f, u));
        float alpha = Math.min(1.0f, Math.min(u / 0.16f, (1.0f - u) / 0.22f));
        float smooth = alpha * alpha * (3.0f - 2.0f * alpha);
        int ia = Math.round(255.0f * smooth);
        if (ia < 12) {
            return;
        }
        String big = "\u00a7l" + main;
        int mw = Math.max(1, fr.getStringWidth(big));
        float scale = Math.min(1.6f, (sw - 24.0f) / mw);
        int head = top.isEmpty() ? 16 : 28;
        // under the bars; when they reach too far down, below the crosshair
        int cy = Math.max(Math.round(sh * 0.21f), BossBarClient.bottom() + head);
        boolean low = cy + 20 > sh / 2 - 6;
        if (low) {
            cy = Math.round(sh * 0.62f);
        }
        double half = Math.min(sw * 0.5 - 4.0, (80.0 + mw * scale * 0.5) * Math.min(1.0f, u / 0.18f));

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.shadeModel(7425);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        // a soft dark band, so the words read on snow as well as on a night sky
        float sh0 = 0.42f * smooth;
        double y0 = cy - head - 2.0, y1 = cy + 19.0, mid = sw * 0.5;
        quad(b, mid - half, mid, y0, y1, 0.0f, 0.0f, 0.0f, 0.0f, sh0);
        quad(b, mid, mid + half, y0, y1, 0.0f, 0.0f, 0.0f, sh0, 0.0f);
        b.pos(mid - half, cy - 1.0, 0.0).color(edge[0], edge[1], edge[2], 0.0f).endVertex();
        b.pos(mid - half, cy + 1.0, 0.0).color(edge[0], edge[1], edge[2], 0.0f).endVertex();
        b.pos(mid, cy + 1.0, 0.0).color(core[0], core[1], core[2], 0.9f * smooth).endVertex();
        b.pos(mid, cy - 1.0, 0.0).color(core[0], core[1], core[2], 0.9f * smooth).endVertex();
        b.pos(mid, cy - 1.0, 0.0).color(core[0], core[1], core[2], 0.9f * smooth).endVertex();
        b.pos(mid, cy + 1.0, 0.0).color(core[0], core[1], core[2], 0.9f * smooth).endVertex();
        b.pos(mid + half, cy + 1.0, 0.0).color(edge[0], edge[1], edge[2], 0.0f).endVertex();
        b.pos(mid + half, cy - 1.0, 0.0).color(edge[0], edge[1], edge[2], 0.0f).endVertex();
        tes.draw();
        GlStateManager.shadeModel(7424);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();

        int col = 0xFFFFFF | ia << 24;
        if (!top.isEmpty()) {
            fr.drawStringWithShadow(top, sw / 2 - fr.getStringWidth(top) / 2, cy - 27, col);
        }
        if (!low) {
            AllyHud.topBar((int) (mid - mw * scale * 0.5f), cy + 15);
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) mid - mw * scale * 0.5f, cy - 3.0f - 9.0f * scale + (1.6f - scale) * 2.0f, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        fr.drawStringWithShadow(big, 0, 0, col);
        GlStateManager.popMatrix();
        if (!sub.isEmpty()) {
            String s = fr.getStringWidth(sub) > sw - 16 ? fr.trimStringToWidth(sub, sw - 24) + ".." : sub;
            fr.drawStringWithShadow(s, sw / 2 - fr.getStringWidth(s) / 2, cy + 6, 0xDDDDDD | ia << 24);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        RenderHelper.disableStandardItemLighting();
    }

    private static void quad(BufferBuilder b, double x0, double x1, double y0, double y1, float r, float g, float bl, float a0, float a1) {
        double m0 = y0 + 6.0, m1 = y1 - 6.0;
        // the band fades out above and below as well
        b.pos(x0, y0, 0.0).color(r, g, bl, 0.0f).endVertex();
        b.pos(x0, m0, 0.0).color(r, g, bl, a0).endVertex();
        b.pos(x1, m0, 0.0).color(r, g, bl, a1).endVertex();
        b.pos(x1, y0, 0.0).color(r, g, bl, 0.0f).endVertex();
        b.pos(x0, m0, 0.0).color(r, g, bl, a0).endVertex();
        b.pos(x0, m1, 0.0).color(r, g, bl, a0).endVertex();
        b.pos(x1, m1, 0.0).color(r, g, bl, a1).endVertex();
        b.pos(x1, m0, 0.0).color(r, g, bl, a1).endVertex();
        b.pos(x0, m1, 0.0).color(r, g, bl, a0).endVertex();
        b.pos(x0, y1, 0.0).color(r, g, bl, 0.0f).endVertex();
        b.pos(x1, y1, 0.0).color(r, g, bl, 0.0f).endVertex();
        b.pos(x1, m1, 0.0).color(r, g, bl, a1).endVertex();
    }
}
