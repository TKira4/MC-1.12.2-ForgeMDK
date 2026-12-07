package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Top-left list of clanmates (green) and allies (blue) online in this dimension: health, distance, direction. */
@SideOnly(value = Side.CLIENT)
public class AllyHud {
    private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};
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

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || list.isEmpty() || mc.player == null || mc.gameSettings.hideGUI
                || mc.gameSettings.showDebugInfo || System.currentTimeMillis() - at > 4000L) {
            return;
        }
        FontRenderer fr = mc.fontRenderer;
        int y = 4;
        int w = 0;
        List<String> rows = new ArrayList<>();
        for (Clans.HudEntry h : list) {
            double dx = h.x + 0.5 - mc.player.posX;
            double dz = h.z + 0.5 - mc.player.posZ;
            int dist = (int) Math.sqrt(dx * dx + dz * dz);
            float ang = (float) (Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.rotationYaw);
            int idx = Math.floorMod(Math.round(MathHelper.wrapDegrees(ang) / 45.0f), 8);
            String hp = (h.hp * 3 <= h.max ? "\u00a7c" : "\u00a7f") + h.hp + "\u00a77/" + h.max;
            String row = (h.ally ? "\u00a7b" : "\u00a7a") + h.name + " " + hp + " \u00a7e\u2764 \u00a77" + dist + "m " + ARROWS[idx];
            rows.add(row);
            w = Math.max(w, fr.getStringWidth(row));
        }
        Gui.drawRect(2, 2, 8 + w, 4 + rows.size() * 10, 0x60000000);
        for (String r : rows) {
            fr.drawStringWithShadow(r, 5, y, 0xFFFFFF);
            y += 10;
        }
    }
}
