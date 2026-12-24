package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Sleek UiKit Party & Companions HUD (v0.27.0):
 * Displays online clanmates, allies, hired Mercenaries, following Clan NPCs, and active Boss Echoes
 * with role badges, tactical stance chips ([F]/[G]/[A]), smooth HP bars, distance, and direction arrows.
 */
@SideOnly(value = Side.CLIENT)
public class AllyHud {
    private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};
    private static final String[] KIND_BADGE = {"\u00a7a[C]", "\u00a7b[A]", "\u00a76[M]", "\u00a72[N]", "\u00a7d[E]"};
    private static final int[] KIND_BAR = {0xFF56D872, 0xFF56B8FF, 0xFFFFC84C, 0xFF42C890, 0xFFC070FF};
    private static final String[] STANCE_CHIP = {"\u00a7aF", "\u00a7eG", "\u00a7cA"};
    static final int X = 6, W = 152;
    private static final int ROW = 18;
    private static List<Clans.HudEntry> list = new ArrayList<>();
    private static long at;

    static void set(String json) {
        try {
            List<Clans.HudEntry> l = new Gson().fromJson(json, new TypeToken<List<Clans.HudEntry>>() {}.getType());
            list = l == null ? new ArrayList<>() : l;
        } catch (RuntimeException e) {
            list = new ArrayList<>();
        }
        at = System.currentTimeMillis();
    }

    private static boolean shown(Minecraft mc) {
        return !list.isEmpty() && mc.player != null && !mc.gameSettings.hideGUI && !DebugToggles.noHud && ClientSettings.showAllyHud
                && !mc.gameSettings.showDebugInfo && System.currentTimeMillis() - at <= 4000L;
    }

    /** Where the left column (gate map, quick guide, allies, bosses nearby) starts: at the top, or under the bars that reach into it. */
    private static int top = 6, nextTop = 6;
    /** The column's right edge with some room: the panels are W wide, the gate's one-line strip can be wider. */
    private static int reach = X + W + 4, nextReach = reach;

    /** Whatever is drawn at the top centre reports its left edge and its bottom here, every frame. */
    static void topBar(int left, int bottom) {
        if (left < reach) {
            nextTop = Math.max(nextTop, bottom + 4);
        }
    }

    static void reach(int right) {
        nextReach = Math.max(nextReach, right + 4);
    }

    static int top() {
        return top;
    }

    /** A new frame: the column goes by the bars of the last one, as some are drawn after it. */
    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.HIGHEST)
    public void onFrame(RenderGameOverlayEvent.Pre e) {
        if (e.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            top = nextTop;
            nextTop = 6;
            reach = nextReach;
            nextReach = X + W + 4;
        }
    }

    /** Below the tutorial card when that is up, or the gate's one-line strip. */
    private static int topY() {
        int gate = GateHud.fullBottom(Minecraft.getMinecraft());
        return gate > 0 ? gate + 5 : top + (GateHud.strip(Minecraft.getMinecraft()) ? 17 : 0) + (Tutorial.Client.shown() ? Tutorial.Client.height() + 4 : 0);
    }

    /** As many as fit above the hotbar: under a gate map on a small screen that can be one. */
    private static int rows() {
        int room = new net.minecraft.client.gui.ScaledResolution(Minecraft.getMinecraft()).getScaledHeight() - 48 - topY() - 17;
        return Math.min(list.size(), Math.max(1, room / ROW));
    }

    private static int height() {
        return 15 + rows() * ROW + 2;
    }

    /** The first free line under this panel, for the next top-left panel. */
    static int nextY(Minecraft mc) {
        return topY() + (shown(mc) ? height() + 4 : 0);
    }

    /** An arrow towards (dx, dz) as seen by the player. */
    static String arrow(Minecraft mc, double dx, double dz) {
        float ang = (float) (Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.rotationYaw);
        return ARROWS[Math.floorMod(Math.round(MathHelper.wrapDegrees(ang) / 45.0f), 8)];
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || !shown(mc)) {
            return;
        }
        int topY = topY();

        FontRenderer fr = mc.fontRenderer;
        int rowH = ROW;
        int panelW = W;
        int panelH = height();
        int x0 = X;

        // Clean dark stone & antique-gold card
        UiKit.rect(x0, topY, x0 + panelW, topY + panelH, 0xB80E0C10);
        UiKit.rect(x0, topY, x0 + panelW, topY + 1, UiKit.GOLD_EDGE);
        UiKit.rect(x0, topY + panelH - 1, x0 + panelW, topY + panelH, UiKit.GOLD_DARK);
        UiKit.rect(x0, topY, x0 + 2, topY + panelH, UiKit.GOLD_EDGE);

        fr.drawStringWithShadow("\u00a76\u2726 ALLIES & COMPANIONS", x0 + 6, topY + 3, 0xFFE38A);
        UiKit.rect(x0 + 5, topY + 12, x0 + panelW - 5, topY + 13, 0xFF3E3428);

        int y = topY + 15;
        for (Clans.HudEntry h : list.subList(0, rows())) {
            int kind = Math.max(0, Math.min(4, h.kind));
            double dx = h.x + 0.5 - mc.player.posX;
            double dz = h.z + 0.5 - mc.player.posZ;
            int dist = (int) Math.sqrt(dx * dx + dz * dz);

            String badge = KIND_BADGE[kind];
            String st = (h.stance >= 0 && h.stance <= 2) ? (" \u00a78[" + STANCE_CHIP[h.stance] + "\u00a78]") : "";
            String nm = UiKit.fit(fr, "", h.name == null ? "?" : h.name, 62);
            fr.drawStringWithShadow(badge + " \u00a7f" + nm + st, x0 + 5, y, 0xFFFFFF);

            String dirStr = "\u00a77" + dist + "m " + arrow(mc, dx, dz);
            int dw = fr.getStringWidth(dirStr);
            fr.drawStringWithShadow(dirStr, x0 + panelW - 4 - dw, y, 0xCCCCCC);

            // Mini smooth HP bar beneath name
            int barX = x0 + 7;
            int barY = y + 11;
            int barW = panelW - 48;
            float frac = h.max <= 0 ? 1.0f : Math.max(0.0f, Math.min(1.0f, (float) h.hp / (float) h.max));
            UiKit.rect(barX, barY, barX + barW, barY + 3, 0xCC18141A);
            int fillCol = frac <= 0.30f ? 0xFFE84848 : KIND_BAR[kind];
            UiKit.rect(barX, barY, barX + Math.round(barW * frac), barY + 3, fillCol);

            String hpStr = (frac <= 0.30f ? "\u00a7c" : "\u00a77") + h.hp + "/" + h.max;
            int hw = fr.getStringWidth(hpStr);
            fr.drawString(hpStr, x0 + panelW - 4 - hw, y + 9, 0xB8B0A4);
            y += rowH;
        }
    }
}
