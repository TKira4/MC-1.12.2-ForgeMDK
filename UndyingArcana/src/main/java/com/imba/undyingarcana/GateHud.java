package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * JourneyMap-Safe Gate Dungeon HUD (classic UiKit dark-stone & antique-gold styling).
 * Default anchor: Top-Left (x=6, y=6) — NEVER overlaps JourneyMap / Xaero's Minimap in Top-Right.
 * Displays Rank/Theme/Timer, vector Room-Graph Schematic, active Gate Mutators (+Loot%),
 * and active Roguelike Boons. Press [O] (configurable) to cycle Top-Left -> Bottom-Left -> Compact -> Hidden.
 */
@SideOnly(value = Side.CLIENT)
public class GateHud {
    private static JsonObject cur;
    private static long at;
    private static KeyBinding cycleKey;
    /** 0 = Top-Left Full, 1 = Bottom-Left Full, 2 = Compact Bar Only, 3 = Hidden. */
    private static int mode = 0;
    private static final String[] MODE_NAME = {"Top-Left", "Bottom-Left", "Compact", "Hidden"};

    static void setMode(int m) {
        mode = Math.max(0, Math.min(MODE_NAME.length - 1, m));
    }

    public static void registerKey() {
        cycleKey = new KeyBinding("key.undyingarcana.gate_map", KeyConflictContext.IN_GAME, 24, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(cycleKey);
    }

    static void set(String json) {
        try {
            if (json == null || json.isEmpty()) {
                cur = null;
                GateAtmosphereClient.clearDungeon();
                at = System.currentTimeMillis();
                return;
            }
            JsonObject parsed = new JsonParser().parse(json).getAsJsonObject();
            if (parsed.has("ow")) {
                GateAtmosphereClient.setOverworldGates(parsed.getAsJsonArray("ow"));
                return;
            }
            cur = parsed;
            if (parsed.has("pb") && parsed.get("pb").getAsInt() == 0) {
                GuiGateBoon.forget();
            }
            GateAtmosphereClient.setDungeonState(parsed);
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
        if (o.has("tw") && o.get("tw").getAsInt() > 0) {
            b.append("\u00a75\u00a7lAbyssal Tower \u00a76F").append(o.get("tw").getAsInt())
                    .append(" \u00a78\u00b7 \u00a77").append(o.get("t").getAsString())
                    .append(" \u00a78\u00b7 \u00a7e").append(o.get("bc").getAsInt()).append("c \u00a7d").append(o.get("bs").getAsInt()).append("s");
            if (o.get("bk").getAsInt() > 0) {
                b.append(" \u00a76").append(o.get("bk").getAsInt()).append("m");
            }
            b.append(" \u00a78\u00b7 ").append(st == 3 ? "\u00a7aCleared " : (s < 60 ? "\u00a7c" : "\u00a7e")).append(time);
            return b.toString();
        }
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
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || cycleKey == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null) return;
        while (cycleKey.isPressed()) {
            if (mc.player.dimension != GateDimension.ID) continue;
            if (GuiGateBoon.reopen()) {
                return;
            }
            mode = (mode + 1) % MODE_NAME.length;
            ClientSettings.gateHudMode = mode;
            ClientSettings.save();
            mc.player.sendStatusMessage(new TextComponentString("\u00a76Gate HUD: \u00a7e" + MODE_NAME[mode]), true);
        }
    }

    private static boolean shown(Minecraft mc) {
        return cur != null && mc.player != null && !mc.gameSettings.hideGUI && !mc.gameSettings.showDebugInfo
                && System.currentTimeMillis() - at <= 3500L && mc.player.dimension == GateDimension.ID;
    }

    private static int fullEnds;

    /** Where the full panel in the top left corner ends, 0 when it is not there. */
    static int fullBottom(Minecraft mc) {
        return mode == 0 && shown(mc) && !strip(mc) ? fullEnds : 0;
    }

    /** True while the one-line strip is up, at the head of the left column. */
    static boolean strip(Minecraft mc) {
        return mode != 3 && shown(mc) && (mode == 2 || !cur.has("rooms"));
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || !shown(mc)) {
            return;
        }
        FontRenderer fr = mc.fontRenderer;
        ScaledResolution sr = new ScaledResolution(mc);
        if (GuiGateBoon.waiting() && mc.currentScreen == null) {
            String ask = "\u00a76\u2726 Boon waiting \u00a7f- press \u00a7e[" + (cycleKey != null ? cycleKey.getDisplayName() : "O") + "]\u00a7f to choose";
            int aw = fr.getStringWidth(ask);
            int ax = (sr.getScaledWidth() - aw) / 2;
            int ay = sr.getScaledHeight() - 86;
            UiKit.rect(ax - 5, ay - 3, ax + aw + 5, ay + 11, 0xB0100C08);
            fr.drawStringWithShadow(ask, ax, ay, 0xFFFFFF);
            GlStateManager.enableBlend();
        }
        if (mode == 3) {
            return;
        }

        // Mode 2: Compact Bar Only (Top-Left strip, under any bar that reaches it)
        if (strip(mc)) {
            String row;
            try {
                row = line(cur);
            } catch (RuntimeException ex) {
                return;
            }
            int w = fr.getStringWidth(row);
            int x = 6;
            int y = AllyHud.top();
            AllyHud.reach(x + w + 4);
            Gui.drawRect(x - 2, y - 2, x + w + 4, y + 11, 0xB8100E12);
            Gui.drawRect(x - 2, y - 2, x + w + 4, y - 1, UiKit.GOLD_EDGE);
            fr.drawStringWithShadow(row, x + 1, y, 0xFFFFFF);
            return;
        }

        // Mode 0 (Top-Left) or Mode 1 (Bottom-Left): Full UiKit Gate Schematic Panel
        try {
            drawFullPanel(mc, fr, sr, cur);
        } catch (RuntimeException ignored) {
        }
    }

    private static void drawFullPanel(Minecraft mc, FontRenderer fr, ScaledResolution sr, JsonObject o) {
        int rank = o.get("r").getAsInt();
        String theme = o.get("t").getAsString();
        int cleared = o.get("c").getAsInt();
        int total = o.get("n").getAsInt();
        long secs = o.get("s").getAsLong();
        int st = o.get("st").getAsInt();
        int curIdx = o.has("cur") ? o.get("cur").getAsInt() : -1;
        int lootPct = o.has("loot") ? o.get("loot").getAsInt() : 0;
        JsonArray muts = o.has("muts") ? o.getAsJsonArray("muts") : new JsonArray();
        JsonArray boons = o.has("boons") ? o.getAsJsonArray("boons") : new JsonArray();
        JsonArray rooms = o.getAsJsonArray("rooms");

        int twFloor = o.has("tw") ? o.get("tw").getAsInt() : 0;
        int pw = 136;
        int mapH = 74;
        // everything under the map, wrapped so that no name is cut
        List<String> rows = new ArrayList<String>();
        if (twFloor > 0) {
            int bc = o.has("bc") ? o.get("bc").getAsInt() : 0;
            int bs = o.has("bs") ? o.get("bs").getAsInt() : 0;
            int bk = o.has("bk") ? o.get("bk").getAsInt() : 0;
            wrap(fr, rows, "\u00a76Bank: ", Arrays.asList("\u00a7e" + bc + "c", "\u00a7d" + bs + "s", bk > 0 ? "\u00a76" + bk + "m" : ""), " ", pw - 10, 2);
        }
        List<String> items = new ArrayList<String>();
        for (int i = 0; i < muts.size(); ++i) {
            int id = muts.get(i).getAsInt();
            if (id >= 0 && id < GateBoons.MUT_NAME.length) {
                items.add("\u00a7e" + GateBoons.MUT_NAME[id]);
            }
        }
        if (!items.isEmpty()) {
            if (lootPct > 0) {
                items.add("\u00a7a+" + lootPct + "% loot");
            }
            wrap(fr, rows, "\u00a76\u2694 ", items, "\u00a78, ", pw - 10, 3);
        }
        items = new ArrayList<String>();
        List<String> brief = new ArrayList<String>();
        for (int i = 0; i < boons.size(); ++i) {
            int id = boons.get(i).getAsInt();
            if (id >= 0 && id < GateBoons.BOON_NAME.length) {
                items.add("\u00a7f" + GateBoons.BOON_NAME[id]);
                brief.add("\u00a7f" + GateBoons.BOON_NAME[id].split(" ")[0]);
            }
        }
        if (!items.isEmpty()) {
            // whole names for a few boons, only their first words for many
            List<String> full = new ArrayList<String>();
            wrap(fr, full, "\u00a7b\u2726 ", items, "\u00a78, ", pw - 10, 99);
            if (full.size() <= 3) {
                rows.addAll(full);
            } else {
                wrap(fr, rows, "\u00a7b\u2726 ", brief, "\u00a78, ", pw - 10, 3);
            }
        }
        // key and colours
        String kName = cycleKey != null ? cycleKey.getDisplayName() : "O";
        wrap(fr, rows, "\u00a78[" + kName + "] ", Arrays.asList("\u00a7a\u25a0\u00a77Clear", "\u00a7e\u25a0\u00a77You", "\u00a7c\u25a0\u00a77Boss"), " ", pw - 10, 2);
        int ph = 25 + mapH + 3 + rows.size() * 11 + 1;

        int x = 6;
        int y = (mode == 1) ? Math.max(6, sr.getScaledHeight() - ph - 16) : Math.max(6, Math.min(AllyHud.top(), sr.getScaledHeight() - ph - 4));

        fullEnds = y + ph;

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);

        // Dark obsidian UiKit plate with antique bronze-gold trim
        UiKit.rect(x - 1, y - 1, x + pw + 1, y + ph + 1, 0x90000000);
        UiKit.rect(x, y, x + pw, y + ph, 0xCC131012);
        UiKit.rect(x, y, x + pw, y + 1, UiKit.GOLD_EDGE);
        UiKit.rect(x, y + ph - 1, x + pw, y + ph, UiKit.GOLD_DARK);
        UiKit.rect(x, y, x + 1, y + ph, UiKit.GOLD_EDGE);
        UiKit.rect(x + pw - 1, y, x + pw, y + ph, UiKit.GOLD_DARK);
        // Corner rivets
        UiKit.rect(x, y, x + 3, y + 3, 0xFFC9A04A);
        UiKit.rect(x + pw - 3, y, x + pw, y + 3, 0xFFC9A04A);
        UiKit.rect(x, y + ph - 3, x + 3, y + ph, 0xFFC9A04A);
        UiKit.rect(x + pw - 3, y + ph - 3, x + pw, y + ph, 0xFFC9A04A);

        // Row 1: Rank (or Tower Floor) + Timer
        String head = twFloor > 0 ? "\u00a75\u00a7lTOWER \u00a76F" + twFloor : "\u00a7lGATE " + GateBlocks.rank(rank);
        String time = String.format("%d:%02d", secs / 60L, secs % 60L);
        String timeStr = (st == 3 ? "\u00a7a\u2714 " : (secs < 60 ? "\u00a7c" : "\u00a7e")) + time;
        fr.drawStringWithShadow(head, x + 5, y + 4, 0xFFFFFF);
        fr.drawStringWithShadow(timeStr, x + pw - fr.getStringWidth(timeStr) - 5, y + 4, 0xFFFFFF);

        // Row 2: Theme & Rooms progress
        String rmTxt = twFloor > 0 ? (twFloor % 5 == 0 ? "\u00a7cBOSS" : "\u00a7f" + cleared + "/" + total) : "\u00a7f" + cleared + "/" + total;
        String sub = UiKit.fit(fr, "\u00a77", theme, pw - 14 - fr.getStringWidth(rmTxt));
        fr.drawStringWithShadow(sub, x + 5, y + 14, 0xFFFFFF);
        fr.drawStringWithShadow(rmTxt, x + pw - fr.getStringWidth(rmTxt) - 5, y + 14, 0xFFFFFF);

        // Vector Room-Graph Schematic
        int mx = x + 5;
        int my = y + 25;
        int mw = pw - 10;
        UiKit.inset(mx, my, mw, mapH, 0xDD0B090C);
        drawRoomGraph(fr, mx + 2, my + 2, mw - 4, mapH - 4, rooms, curIdx);

        int cy = my + mapH + 3;
        for (String row : rows) {
            fr.drawStringWithShadow(row, x + 5, cy, 0xFFFFFF);
            cy += 11;
        }

        GlStateManager.popMatrix();
    }

    /** Adds lead and items to rows, going to a new row between items; past max rows the rest is counted ("+3 more"). */
    private static void wrap(FontRenderer fr, List<String> rows, String lead, List<String> items, String sep, int w, int max) {
        String row = lead;
        boolean first = true;
        int made = 1;
        for (int i = 0; i < items.size(); ++i) {
            String it = items.get(i);
            if (it.isEmpty()) {
                continue;
            }
            String next = row + (first ? "" : sep) + it;
            // on the last row, leave room for the count unless this is the last item
            String more = made == max && i < items.size() - 1 ? sep + "\u00a77+" + (items.size() - i - 1) + " more" : "";
            if (!first && fr.getStringWidth(next + more) > w) {
                if (made == max) {
                    rows.add(row + sep + "\u00a77+" + (items.size() - i) + " more");
                    return;
                }
                rows.add(row);
                ++made;
                row = it;
            } else {
                row = next;
            }
            first = false;
        }
        rows.add(row);
    }

    private static void drawRoomGraph(FontRenderer fr, int x, int y, int w, int h, JsonArray rooms, int curIdx) {
        int n = rooms.size();
        if (n == 0) return;
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        int[] gx = new int[n], gz = new int[n], type = new int[n], state = new int[n], mask = new int[n];
        for (int i = 0; i < n; ++i) {
            JsonArray r = rooms.get(i).getAsJsonArray();
            gx[i] = r.get(0).getAsInt();
            gz[i] = r.get(1).getAsInt();
            type[i] = r.get(2).getAsInt();
            state[i] = r.get(3).getAsInt();
            mask[i] = r.get(4).getAsInt();
            if (gx[i] < minX) minX = gx[i];
            if (gx[i] > maxX) maxX = gx[i];
            if (gz[i] < minZ) minZ = gz[i];
            if (gz[i] > maxZ) maxZ = gz[i];
        }
        int spanX = Math.max(1, maxX - minX);
        int spanZ = Math.max(1, maxZ - minZ);
        int step = Math.max(9, Math.min(16, Math.min((w - 16) / spanX, (h - 16) / spanZ)));
        int node = Math.max(6, Math.min(10, step - 4));
        int ox = x + (w - spanX * step) / 2;
        int oz = y + (h - spanZ * step) / 2;

        // 1. Draw corridor connectors
        for (int i = 0; i < n; ++i) {
            int cx = ox + (gx[i] - minX) * step;
            int cz = oz + (gz[i] - minZ) * step;
            if ((mask[i] & 1) != 0) { // +x
                UiKit.rect(cx, cz - 1, cx + step, cz + 1, 0xFF4A4236);
            }
            if ((mask[i] & 4) != 0) { // +z
                UiKit.rect(cx - 1, cz, cx + 1, cz + step, 0xFF4A4236);
            }
        }

        // 2. Draw room nodes
        boolean pulse = (System.currentTimeMillis() / 320L) % 2 == 0;
        int half = node / 2;
        for (int i = 0; i < n; ++i) {
            int cx = ox + (gx[i] - minX) * step;
            int cz = oz + (gz[i] - minZ) * step;
            boolean isCur = i == curIdx;
            int col = roomColor(type[i], state[i]);
            int edge = isCur ? (pulse ? 0xFFFFFFFF : 0xFFFFDF58) : 0xFF0A0908;
            UiKit.rect(cx - half - 1, cz - half - 1, cx + half + 1, cz + half + 1, edge);
            UiKit.rect(cx - half, cz - half, cx + half, cz + half, isCur ? 0xFFFFD448 : col);

            String sym = roomSymbol(type[i]);
            if (!sym.isEmpty() && node >= 8) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(cx - 2.0f, cz - 2.5f, 0.0f);
                GlStateManager.scale(0.65f, 0.65f, 1.0f);
                fr.drawString(sym, 0, 0, isCur ? 0x141008 : 0xFFF8E8);
                GlStateManager.popMatrix();
            }
        }
    }

    private static int roomColor(int type, int state) {
        if (type == GateLayout.BOSS) return state == 2 ? 0xFF44B864 : 0xFFD03038;
        if (type == GateLayout.START) return 0xFF5A9AE0;
        if (state == 2) return 0xFF3CB860; // cleared
        if (state == 1) return 0xFFE68030; // active combat
        switch (type) {
            case GateLayout.ELITE: return 0xFFA24CE0;
            case GateLayout.MINIBOSS: return 0xFFE05E28;
            case GateLayout.TREASURE: return 0xFFD8A828;
            case GateLayout.REST: return 0xFF44B8D8;
            case GateLayout.MERCHANT: return 0xFF2EC8A0;
            case GateLayout.PUZZLE: return 0xFF5A84D8;
            case GateLayout.TRAP: return 0xFFB86A34;
            default: return 0xFF5C5862;
        }
    }

    private static String roomSymbol(int type) {
        switch (type) {
            case GateLayout.BOSS: return "B";
            case GateLayout.MINIBOSS: return "M";
            case GateLayout.ELITE: return "E";
            case GateLayout.TREASURE: return "$";
            case GateLayout.REST: return "+";
            case GateLayout.MERCHANT: return "P";
            case GateLayout.PUZZLE: return "?";
            case GateLayout.TRAP: return "!";
            default: return "";
        }
    }
}
