package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Nearby bosses: name, health, distance, direction and coordinates. Sits top-left, under the ally panel. */
@SideOnly(Side.CLIENT)
public class BossHud {
    private static List<BossTracker.Mark> list = new ArrayList<>();
    private static long at;

    static void set(String json) {
        try {
            List<BossTracker.Mark> l = new Gson().fromJson(json, new TypeToken<List<BossTracker.Mark>>() {}.getType());
            list = l == null ? new ArrayList<>() : l;
        } catch (RuntimeException e) {
            list = new ArrayList<>();
        }
        at = System.currentTimeMillis();
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        // the server sends once a second and stops when no boss is near
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || list.isEmpty() || System.currentTimeMillis() - at > 2500L
                || mc.player == null || mc.player.dimension == GateDimension.ID || mc.gameSettings.hideGUI || mc.gameSettings.showDebugInfo
                || DebugToggles.noHud || !ClientSettings.showBossHud) {
            return;
        }
        List<BossTracker.Mark> list = new ArrayList<>();
        for (BossTracker.Mark m : BossHud.list) {
            if (!(m.live && m.name != null && BossBarClient.shows(m.name))) {
                list.add(m);
            }
        }
        if (list.isEmpty()) {
            return;
        }
        FontRenderer fr = mc.fontRenderer;
        boolean vi = ClientSettings.isVi();
        int x0 = AllyHud.X, w = AllyHud.W, y0 = AllyHud.nextY(mc);
        int h = 15 + list.size() * 21 + 1;
        UiKit.rect(x0, y0, x0 + w, y0 + h, 0xB80E0C10);
        UiKit.rect(x0, y0, x0 + w, y0 + 1, 0xFFB04038);
        UiKit.rect(x0, y0 + h - 1, x0 + w, y0 + h, 0xFF5C2420);
        UiKit.rect(x0, y0, x0 + 2, y0 + h, 0xFFB04038);
        fr.drawStringWithShadow(vi ? "\u00a7c\u2620 BOSS G\u1ea6N \u0110\u00c2Y" : "\u00a7c\u2620 BOSSES NEARBY", x0 + 6, y0 + 3, 0xFFFFFF);
        UiKit.rect(x0 + 5, y0 + 12, x0 + w - 5, y0 + 13, 0xFF3E3428);
        int y = y0 + 15;
        for (BossTracker.Mark m : list) {
            double dx = m.x + 0.5 - mc.player.posX, dz = m.z + 0.5 - mc.player.posZ;
            String dir = "\u00a7e" + (int) Math.sqrt(dx * dx + dz * dz) + "m " + AllyHud.arrow(mc, dx, dz);
            int dw = fr.getStringWidth(dir);
            fr.drawStringWithShadow(dir, x0 + w - 4 - dw, y, 0xFFFFFF);
            fr.drawStringWithShadow(UiKit.fit(fr, "", m.name == null ? "?" : m.name, w - 14 - dw), x0 + 6, y, m.live ? 0xFFFFFF : 0xA8A0A0);
            String st = m.live ? "\u00a7c" + m.hp + "%" : (vi ? "\u00a78th\u1ea5y l\u1ea7n cu\u1ed1i" : "\u00a78last seen");
            fr.drawStringWithShadow("\u00a77" + m.x + ", " + m.y + ", " + m.z, x0 + 6, y + 10, 0xFFFFFF);
            fr.drawStringWithShadow(st, x0 + w - 4 - fr.getStringWidth(st), y + 10, 0xFFFFFF);
            y += 21;
        }
    }
}
