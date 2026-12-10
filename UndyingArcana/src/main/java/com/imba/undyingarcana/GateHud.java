package com.imba.undyingarcana;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** One line at the top of the screen inside a gate: rank, theme, rooms cleared, time left, party. */
@SideOnly(value = Side.CLIENT)
public class GateHud {
    private static JsonObject cur;
    private static long at;

    static void set(String json) {
        try {
            cur = json == null || json.isEmpty() ? null : new JsonParser().parse(json).getAsJsonObject();
        } catch (RuntimeException e) {
            cur = null;
        }
        at = System.currentTimeMillis();
    }

    static String line(JsonObject o) {
        int r = o.get("r").getAsInt();
        long s = o.get("s").getAsLong();
        int st = o.get("st").getAsInt();
        String time = String.format("%d:%02d", s / 60L, s % 60L);
        String rank = GateBlocks.rank(r);
        StringBuilder b = new StringBuilder();
        b.append("\u00a7fGate ").append(rank).append(" \u00a78\u00b7 \u00a77").append(o.get("t").getAsString());
        b.append(" \u00a78\u00b7 \u00a7fRooms ").append(o.get("c").getAsInt()).append('/').append(o.get("n").getAsInt());
        b.append(" \u00a78\u00b7 ").append(st == 3 ? "\u00a7aCleared " : (s < 60 ? "\u00a7c" : "\u00a7e")).append(time);
        b.append(" \u00a78\u00b7 \u00a7b").append(o.get("m").getAsInt()).append('/').append(o.get("cap").getAsInt());
        int open = o.has("o") ? o.get("o").getAsInt() : 0;
        if (st == 1 && open > 0) {
            b.append(" \u00a78\u00b7 \u00a7dentry ").append(open).append("s");
        }
        return b.toString();
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || cur == null || mc.player == null || mc.gameSettings.hideGUI
                || mc.gameSettings.showDebugInfo || System.currentTimeMillis() - at > 3000L || mc.player.dimension != GateDimension.ID) {
            return;
        }
        String row;
        try {
            row = line(cur);
        } catch (RuntimeException ex) {
            return;
        }
        FontRenderer fr = mc.fontRenderer;
        int w = fr.getStringWidth(row);
        int x = new ScaledResolution(mc).getScaledWidth() / 2 - w / 2;
        Gui.drawRect(x - 3, 1, x + w + 3, 12, 0x70000000);
        fr.drawStringWithShadow(row, x, 3, 0xFFFFFF);
    }
}
