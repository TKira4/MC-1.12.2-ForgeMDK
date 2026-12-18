/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.SkillKeys;
import com.imba.undyingarcana.SkillNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class SkillHud {
    private static final int[] BORDER = new int[]{-12793626, -1012696, -4302081};
    private static SkillNet.MsgHud cur;
    private static long ticks;
    private static long recv;
    private static int toast;
    private static final int[] flash;
    private static final boolean[] wasCooling;

    public static void receive(SkillNet.MsgHud msg) {
        if (!(!msg.active || cur != null && SkillHud.cur.active && msg.type.equals(SkillHud.cur.type))) {
            toast = 70;
        }
        cur = msg;
        recv = ticks;
    }

    private static int cdLeft(int i) {
        if (cur == null) {
            return 0;
        }
        return (int)Math.max(0L, (long)SkillHud.cur.cdLeft[i] - (ticks - recv));
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || Minecraft.getMinecraft().isGamePaused()) {
            return;
        }
        ++ticks;
        if (toast > 0) {
            --toast;
        }
        for (int i = 0; i < 3; ++i) {
            boolean cooling;
            if (flash[i] > 0) {
                int n = i;
                flash[n] = flash[n] - 1;
            }
            boolean bl = cooling = cur != null && SkillHud.cur.active && SkillHud.cdLeft(i) > 0;
            if (wasCooling[i] && !cooling && cur != null && SkillHud.cur.active) {
                SkillHud.flash[i] = 8;
            }
            SkillHud.wasCooling[i] = cooling;
        }
        if (Minecraft.getMinecraft().world == null) {
            cur = null;
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        int alpha;
        int i;
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || cur == null || !SkillHud.cur.active || DebugToggles.noHud || !ClientSettings.showSkillHud) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.isSpectator() || mc.gameSettings.hideGUI) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        int w = sr.getScaledWidth();
        int h = sr.getScaledHeight();
        int x0 = w / 2 + 91 + 6;
        if (mc.player.getPrimaryHand() == EnumHandSide.LEFT && !mc.player.getHeldItemOffhand().isEmpty()) {
            x0 += 29;
        }
        if (mc.gameSettings.attackIndicator == 2) {
            x0 += 24;
        }
        int y = h - 22;
        FontRenderer fr = mc.fontRenderer;
        float pt = e.getPartialTicks();
        if (!SkillHud.cur.header.isEmpty()) {
            int hw = fr.getStringWidth(SkillHud.cur.header);
            int hx = Math.min(x0, w - 2 - hw);
            fr.drawStringWithShadow(SkillHud.cur.header, hx, y - 21, 0xC8C8FF);
        }
        for (i = 0; i < 3; ++i) {
            SkillHud.drawSlot(mc, fr, i, x0 + i * 25, y, pt);
        }
        if (SkillHud.cur.combo > 0 && !mc.gameSettings.hideGUI) {
            for (i = 0; i < 4; ++i) {
                int px = w / 2 - 10 + i * 5;
                int py = h / 2 + 20;
                Gui.drawRect((int)px, (int)py, (int)(px + 3), (int)(py + 3), (int)(i < SkillHud.cur.combo ? -19396 : (i == 3 ? -1862315952 : -1879048192)));
            }
        }
        if (SkillHud.cur.focusMax > 0) {
            float f = Math.max(0.0f, Math.min(1.0f, (float)SkillHud.cur.focus / (float)SkillHud.cur.focusMax));
            int fh = Math.round(20.0f * f);
            Gui.drawRect((int)(x0 - 5), (int)y, (int)(x0 - 2), (int)(y + 22), (int)-1341519344);
            Gui.drawRect((int)(x0 - 4), (int)(y + 21 - fh), (int)(x0 - 3), (int)(y + 21), (int)-19396);
        }
        if (SkillHud.cur.gun) {
            SkillHud.drawAmmo(fr, x0 + 76, y, pt);
        }
        if (toast > 0 && (alpha = (int)(255.0f * Math.min(1.0f, (float)toast / 15.0f))) > 8) {
            String s = "\u00a7b" + SkillHud.cur.name[0] + " \u00a77| \u00a76" + SkillHud.cur.name[1] + " \u00a77| \u00a7d" + SkillHud.cur.name[2];
            int sw = fr.getStringWidth(s);
            GlStateManager.enableBlend();
            fr.drawStringWithShadow(s, (float)(w - sw) / 2.0f, h - 84, 0xFFFFFF | alpha << 24);
            GlStateManager.disableBlend();
        }
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private static void drawSlot(Minecraft mc, FontRenderer fr, int i, int x, int y, float pt) {
        boolean unlocked = SkillHud.cur.unlocked[i];
        int left = SkillHud.cdLeft(i);
        int total = Math.max(1, SkillHud.cur.cdTotal[i]);
        Gui.drawRect((int)x, (int)y, (int)(x + 22), (int)(y + 22), (int)-1341519344);
        int border = BORDER[i];
        if (flash[i] > 0) {
            border = -1;
        }
        int tier = -1;
        if (i == 1 && SkillHud.cur.chargeEl >= 0) {
            double el = (float)((long)SkillHud.cur.chargeEl + (ticks - recv)) + pt;
            int need = Math.max(1, SkillHud.cur.chargeNeed);
            tier = el >= (double)(need * 2) ? 3 : (el >= (double)need * 1.5 ? 2 : (el >= (double)need ? 1 : 0));
            float pulse = (float)(0.6 + 0.4 * Math.sin((double)((float)ticks + pt) * 0.6));
            int a = (int)(pulse * 255.0f);
            border = a << 24 | 0xFFC83C;
        }
        Gui.drawRect((int)x, (int)y, (int)(x + 22), (int)(y + 1), (int)border);
        Gui.drawRect((int)x, (int)(y + 21), (int)(x + 22), (int)(y + 22), (int)border);
        Gui.drawRect((int)x, (int)y, (int)(x + 1), (int)(y + 22), (int)border);
        Gui.drawRect((int)(x + 21), (int)y, (int)(x + 22), (int)(y + 22), (int)border);
        if (!SkillHud.cur.icon[i].isEmpty()) {
            mc.getTextureManager().bindTexture(new ResourceLocation("undyingarcana", "textures/skills/" + SkillHud.cur.icon[i] + ".png"));
            GlStateManager.enableBlend();
            if (unlocked) {
                GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            } else {
                GlStateManager.color((float)0.35f, (float)0.35f, (float)0.35f, (float)1.0f);
            }
            Gui.drawModalRectWithCustomSizedTexture((int)(x + 3), (int)(y + 3), (float)0.0f, (float)0.0f, (int)16, (int)16, (float)16.0f, (float)16.0f);
            GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        }
        if (!unlocked) {
            Gui.drawRect((int)(x + 15), (int)(y + 3), (int)(x + 20), (int)(y + 7), (int)-3618616);
            Gui.drawRect((int)(x + 16), (int)(y + 1), (int)(x + 17), (int)(y + 3), (int)-3618616);
            Gui.drawRect((int)(x + 18), (int)(y + 1), (int)(x + 19), (int)(y + 3), (int)-3618616);
            Gui.drawRect((int)(x + 16), (int)(y + 1), (int)(x + 19), (int)(y + 2), (int)-3618616);
            String s = String.valueOf(SkillHud.cur.need[i]);
            fr.drawStringWithShadow(s, (float)(x + 11) - (float)fr.getStringWidth(s) / 2.0f + 1.0f, y + 7, 0xD2D2D2);
        } else if (left <= 0 && SkillHud.cur.cost[i] > SkillHud.cur.focus) {
            Gui.drawRect((int)(x + 1), (int)(y + 1), (int)(x + 21), (int)(y + 21), (int)-1876947968);
            String s = String.valueOf(SkillHud.cur.cost[i]);
            fr.drawStringWithShadow(s, (float)(x + 11) - (float)fr.getStringWidth(s) / 2.0f + 1.0f, y + 7, 16757820);
        } else if (left > 0) {
            SkillHud.pie(x + 3, y + 3, 16, (float)left / (float)total);
            String s = String.valueOf(left / 20 + 1);
            fr.drawStringWithShadow(s, (float)(x + 11) - (float)fr.getStringWidth(s) / 2.0f + 1.0f, y + 7, 0xFFFFFF);
        }
        if (tier >= 0) {
            int need = Math.max(1, SkillHud.cur.chargeNeed);
            double el = (float)((long)SkillHud.cur.chargeEl + (ticks - recv)) + pt;
            double[] edges = new double[]{0.0, need, (double)need * 1.5, (double)need * 2.0};
            for (int k = 0; k < 3; ++k) {
                int bx = x + 2 + k * 6;
                Gui.drawRect((int)bx, (int)(y + 18), (int)(bx + 5), (int)(y + 20), (int)-12832216);
                double f = (el - edges[k]) / (edges[k + 1] - edges[k]);
                if (k == 0) {
                    f = el / (double)need;
                }
                if (!((f = Math.max(0.0, Math.min(1.0, f))) > 0.0)) continue;
                Gui.drawRect((int)bx, (int)(y + 18), (int)(bx + (int)Math.round(5.0 * f)), (int)(y + 20), (int)(k < tier ? -14276 : -5207504));
            }
        }
        String key = SkillKeys.label(i);
        fr.drawStringWithShadow(key, (float)(x + 11) - (float)fr.getStringWidth(key) / 2.0f + 1.0f, y - 10, 0xFFFF55);
    }

    private static void drawAmmo(FontRenderer fr, int x, int y, float pt) {
        Gui.drawRect((int)x, (int)y, (int)(x + 34), (int)(y + 22), (int)-1341519344);
        int left = (int)Math.max(0L, (long)SkillHud.cur.reloadLeft - (ticks - recv));
        if (left > 0) {
            float f = 1.0f - ((float)left - pt) / (float)Math.max(1, SkillHud.cur.reloadTotal);
            Gui.drawRect((int)(x + 2), (int)(y + 16), (int)(x + 32), (int)(y + 19), (int)-12832216);
            Gui.drawRect((int)(x + 2), (int)(y + 16), (int)(x + 2 + (int)(30.0f * Math.max(0.0f, Math.min(1.0f, f)))), (int)(y + 19), (int)-14276);
            fr.drawStringWithShadow("RLD", (float)(x + 17) - (float)fr.getStringWidth("RLD") / 2.0f, y + 4, 16762940);
        } else {
            String m = String.valueOf(SkillHud.cur.mag);
            int col = SkillHud.cur.mag == 0 ? 0xFF5555 : (SkillHud.cur.mag * 4 <= SkillHud.cur.magMax ? 0xFFAA33 : 0xFFFFFF);
            fr.drawStringWithShadow(m, (float)(x + 17) - (float)fr.getStringWidth(m) / 2.0f, y + 3, col);
            String r = "/" + (SkillHud.cur.reserve >= 999 ? "inf" : String.valueOf(SkillHud.cur.reserve));
            GlStateManager.pushMatrix();
            GlStateManager.translate((float)((float)(x + 17) - (float)fr.getStringWidth(r) * 0.35f), (float)(y + 13), (float)0.0f);
            GlStateManager.scale((float)0.7f, (float)0.7f, (float)1.0f);
            fr.drawStringWithShadow(r, 0.0f, 0.0f, 0xAAAAAA);
            GlStateManager.popMatrix();
        }
    }

    static void pie(int x, int y, int size, float frac) {
        float cx = (float)x + (float)size / 2.0f;
        float cy = (float)y + (float)size / 2.0f;
        float half = (float)size / 2.0f;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SourceFactor)GlStateManager.SourceFactor.ONE, (GlStateManager.DestFactor)GlStateManager.DestFactor.ZERO);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        b.begin(6, DefaultVertexFormats.POSITION_COLOR);
        b.pos(cx, cy, 0.0).color(0.0f, 0.0f, 0.0f, 0.72f).endVertex();
        int steps = 48;
        double start = -1.5707963267948966;
        for (int k = 0; k <= steps; ++k) {
            double a = start - Math.PI * 2 * (double)frac * (double)k / (double)steps;
            double dx = Math.cos(a);
            double dy = Math.sin(a);
            double s = (double)half / Math.max(Math.abs(dx), Math.abs(dy));
            b.pos((double)cx + dx * s, (double)cy + dy * s, 0.0).color(0.0f, 0.0f, 0.0f, 0.72f).endVertex();
        }
        tes.draw();
        Gui.drawRect((int)x, (int)y, (int)(x + size), (int)(y + size), (int)0x30000000);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    static {
        flash = new int[3];
        wasCooling = new boolean[3];
    }
}

