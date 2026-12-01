package com.imba.undyingarcana;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The quest Journal (U; J is the JourneyMap map): tabs on the left, the quest list in the middle (locked / in progress / ready / done),
 * details on the right (story line, goals with bars, rewards, Track and Claim). Also the tracker HUD (up to 3 quests)
 * and a toast when a quest is ready to claim.
 */
@SideOnly(Side.CLIENT)
public class GuiJournal extends GuiScreen {
    // ------------------------------------------------------------------ client state
    static boolean on;
    static Map<String, QuestDefs.Quest> defs = new LinkedHashMap<>();
    static Map<String, int[]> prog = new HashMap<>();
    static Set<String> claimed = new HashSet<>();
    static List<String> tracked = new ArrayList<>();
    static int pouch;
    private static String[] parts = new String[0];
    private static KeyBinding key;
    private static int lastTab;
    private static String lastSel = "";
    private static int lastGuideSel;
    public static final int GUIDE_TAB = QuestDefs.TABS.length;
    private static final int TOTAL_TABS = GUIDE_TAB + 1;

    public static void registerKey() {
        key = new KeyBinding("key.undyingarcana.journal", KeyConflictContext.IN_GAME, Keyboard.KEY_U, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(key);
    }

    static void receiveDefs(SkillNet.MsgQuestDefs m) {
        on = m.on;
        if (!m.on) {
            defs = new LinkedHashMap<>();
            prog.clear();
            claimed.clear();
            tracked.clear();
            pouch = 0;
            parts = new String[0];
            return;
        }
        if (m.index == 0 || parts.length != m.total) {
            parts = new String[m.total];
        }
        parts[m.index] = m.part;
        for (String s : parts) {
            if (s == null) {
                return;
            }
        }
        QuestDefs.Pack pack = QuestDefs.GSON.fromJson(String.join("", parts), QuestDefs.Pack.class);
        Map<String, QuestDefs.Quest> map = new LinkedHashMap<>();
        for (QuestDefs.Quest q : pack.quests) {
            map.put(q.id, q);
        }
        defs = map;
    }

    static void receiveProgress(String json) {
        JsonObject root = new JsonParser().parse(json).getAsJsonObject();
        Map<String, int[]> np = new HashMap<>();
        Set<String> nc = new HashSet<>();
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("q").entrySet()) {
            JsonObject o = e.getValue().getAsJsonObject();
            JsonArray a = o.getAsJsonArray("p");
            int[] v = new int[a.size()];
            for (int i = 0; i < v.length; i++) {
                v[i] = a.get(i).getAsInt();
            }
            np.put(e.getKey(), v);
            if (o.get("c").getAsBoolean()) {
                nc.add(e.getKey());
            }
        }
        // toast for quests that just became ready
        for (QuestDefs.Quest q : defs.values()) {
            if (!prog.isEmpty() && !nc.contains(q.id) && done(q, np.get(q.id)) && !done(q, prog.get(q.id))) {
                Minecraft.getMinecraft().getToastGui().add(new Toast(q.title));
            }
        }
        prog = np;
        claimed = nc;
        List<String> t = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("t")) {
            t.add(e.getAsString());
        }
        tracked = t;
        pouch = root.get("pouch").getAsInt();
    }

    static boolean done(QuestDefs.Quest q, int[] p) {
        if (p == null) {
            return false;
        }
        for (int i = 0; i < q.goals.size(); i++) {
            if (i >= p.length || p[i] < q.goals.get(i).count) {
                return false;
            }
        }
        return true;
    }

    static boolean complete(QuestDefs.Quest q) {
        return done(q, prog.get(q.id));
    }

    static boolean unlocked(QuestDefs.Quest q) {
        for (String r : q.requires) {
            QuestDefs.Quest req = defs.get(r);
            if (req != null && !claimed.contains(r) && !complete(req)) {
                return false;
            }
        }
        return true;
    }

    /** 0 locked, 1 in progress, 2 ready to claim, 3 claimed. */
    static int state(QuestDefs.Quest q) {
        if (claimed.contains(q.id)) {
            return 3;
        }
        if (!unlocked(q)) {
            return 0;
        }
        return complete(q) ? 2 : 1;
    }

    // ------------------------------------------------------------------ key, HUD
    public static class Client {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.phase != TickEvent.Phase.END) {
                return;
            }
            if (mc.world == null) {
                if (!prog.isEmpty() || !claimed.isEmpty() || !tracked.isEmpty() || pouch != 0) {
                    prog.clear();
                    claimed.clear();
                    tracked.clear();
                    pouch = 0;
                    parts = new String[0];
                    lastTab = 0;
                    lastSel = "";
                }
                return;
            }
            if (key == null || mc.player == null) {
                return;
            }
            while (key.isPressed()) {
                if (mc.currentScreen == null) {
                    mc.displayGuiScreen(new GuiJournal(on ? lastTab : GUIDE_TAB));
                }
            }
        }

        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Post e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || !on || tracked.isEmpty() || mc.gameSettings.hideGUI
                    || mc.gameSettings.showDebugInfo || mc.currentScreen != null) {
                return;
            }
            ScaledResolution sr = e.getResolution();
            int w = 150, x = sr.getScaledWidth() - w - 4, y = sr.getScaledHeight() / 2 - 40;
            for (String id : tracked) {
                QuestDefs.Quest q = defs.get(id);
                if (q == null || claimed.contains(id)) {
                    continue;
                }
                int lines = complete(q) ? 1 : q.goals.size();
                drawRect(x - 3, y - 2, x + w, y + 10 + lines * 10, 0x80101520);
                drawRect(x - 3, y - 2, x - 1, y + 10 + lines * 10, complete(q) ? 0xFF4CC864 : 0xFFE0B040);
                mc.fontRenderer.drawStringWithShadow(UiKit.fit(mc.fontRenderer, "", q.title, w - 4), x, y, 0xFFD050);
                y += 10;
                if (complete(q)) {
                    mc.fontRenderer.drawStringWithShadow("Ready to claim (" + key.getDisplayName() + ")", x + 4, y, 0x55FF55);
                    y += 10;
                } else {
                    int[] p = prog.get(id);
                    for (int i = 0; i < q.goals.size(); i++) {
                        QuestDefs.Goal g = q.goals.get(i);
                        int v = p != null && i < p.length ? p[i] : 0;
                        String s = UiKit.fit(mc.fontRenderer, "", g.describe(), w - 40) + " " + v + "/" + g.count;
                        mc.fontRenderer.drawStringWithShadow(s, x + 4, y, v >= g.count ? 0x55FF55 : 0xD0D0D0);
                        y += 10;
                    }
                }
                y += 6;
            }
        }
    }

    static class Toast implements IToast {
        private final String title;
        private long first = -1;

        Toast(String title) {
            this.title = title;
        }

        @Override
        public Visibility draw(GuiToast gui, long delta) {
            if (first < 0) {
                first = delta;
            }
            gui.getMinecraft().getTextureManager().bindTexture(TEXTURE_TOASTS);
            GlStateManager.color(1.0F, 1.0F, 1.0F);
            gui.drawTexturedModalRect(0, 0, 0, 32, 160, 32);
            gui.getMinecraft().fontRenderer.drawString("Quest ready to claim", 30, 7, 0xFFD050);
            gui.getMinecraft().fontRenderer.drawString(UiKit.fit(gui.getMinecraft().fontRenderer, "", title, 125), 30, 18, 0xFFFFFF);
            RenderHelper.enableGUIStandardItemLighting();
            gui.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(null, new ItemStack(net.minecraft.init.Items.WRITABLE_BOOK), 8, 8);
            RenderHelper.disableStandardItemLighting();
            return delta - first < 5000L ? Visibility.SHOW : Visibility.HIDE;
        }
    }

    // ------------------------------------------------------------------ screen (style A)
    private static final int W = 400, H = 236, TAB_W = 76, TAB_H = 26, TAB_STEP = 28, LIST_W = 124, ROW = 16;
    private static final ItemStack[] TAB_ICON = {new ItemStack(net.minecraft.init.Items.BOOK), new ItemStack(net.minecraft.init.Items.ENCHANTED_BOOK),
            new ItemStack(net.minecraft.init.Items.IRON_SWORD), new ItemStack(net.minecraft.init.Items.ROTTEN_FLESH),
            new ItemStack(net.minecraft.init.Items.FILLED_MAP), new ItemStack(net.minecraft.init.Items.CLOCK),
            new ItemStack(net.minecraft.init.Items.WRITABLE_BOOK)};
    private static final String[] TAB_SHORT = {"Story", "Trials", "Mastery", "Hunts", "Explore", "Daily", "Guide"};
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0, y0, tab = lastTab;
    private String sel = lastSel;
    private int guideSel = lastGuideSel, guideScroll, guideMaxScroll;
    private float scroll;
    private int scrollTarget;
    private long selChanged = System.nanoTime();
    private List<QuestDefs.Quest> rows = new ArrayList<>();
    private ItemStack hoverItem;
    private int seenHash;
    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    public GuiJournal() {
        this(on ? lastTab : GUIDE_TAB);
    }

    public GuiJournal(int initialTab) {
        this.tab = Math.max(0, Math.min(GUIDE_TAB, initialTab));
        this.guideSel = Math.max(0, Math.min(GuideBook.CHAPTERS.length - 1, lastGuideSel));
    }

    static ItemStack stackOf(String spec) {
        return STACKS.computeIfAbsent(spec, s -> {
            try {
                ItemStack st = Quests.parseStack(s);
                return st.isEmpty() ? new ItemStack(net.minecraft.init.Items.BOOK) : st;
            } catch (Exception e) {
                return new ItemStack(net.minecraft.init.Items.BOOK);
            }
        });
    }

    @Override
    public void initGui() {
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        rebuild();
    }

    private int tabY(int i) {
        return y0 + 28 + i * TAB_STEP;
    }

    private int listX() {
        return x0 + 10 + TAB_W + 6;
    }

    private int detX() {
        return listX() + LIST_W + 6;
    }

    private int detW() {
        return x0 + W - 10 - detX();
    }

    private int visibleRows() {
        return (H - 40) / ROW;
    }

    private int btnY() {
        return y0 + H - 26;
    }

    private int claimX() {
        return detX() + detW() - 66;
    }

    private void rebuild() {
        rows = new ArrayList<>();
        if (tab == GUIDE_TAB) {
            return;
        }
        for (QuestDefs.Quest q : defs.values()) {
            if (QuestDefs.tabIndex(q.tab) == tab) {
                rows.add(q);
            }
        }
        rows.sort((p, q) -> Integer.compare(order(state(p)), order(state(q))));
        if (!defs.containsKey(sel) || QuestDefs.tabIndex(defs.get(sel).tab) != tab) {
            select(rows.isEmpty() ? "" : rows.get(0).id);
        }
    }

    private void select(String id) {
        if (!id.equals(sel)) {
            sel = id;
            selChanged = System.nanoTime();
        }
    }

    private static int order(int st) {
        return st == 2 ? 0 : st == 1 ? 1 : st == 0 ? 2 : 3;
    }

    private void rebuildIfChanged() {
        int h = defs.size() * 31 + claimed.hashCode() * 7 + prog.size();
        for (QuestDefs.Quest q : defs.values()) {
            h = h * 31 + state(q);
        }
        if (h != seenHash) {
            seenHash = h;
            rebuild();
        }
    }

    // ------------------------------------------------------------------ input
    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        if (button != 0 || a.openT(0.28F) < 1) {
            return;
        }
        for (int i = 0; i < TOTAL_TABS; i++) {
            if (UiKit.in(mx, my, x0 + 10, tabY(i), TAB_W, TAB_H)) {
                if (tab != i) {
                    tab = i;
                    scrollTarget = 0;
                    if (tab == GUIDE_TAB) {
                        guideScroll = 0;
                        selChanged = System.nanoTime();
                    } else {
                        sel = "";
                        rebuild();
                    }
                    UiKit.click();
                }
                return;
            }
        }
        int ly = y0 + 31;
        if (UiKit.in(mx, my, listX(), ly, LIST_W, visibleRows() * ROW)) {
            int idx = (my - ly) / ROW + scrollTarget;
            if (tab == GUIDE_TAB) {
                if (idx >= 0 && idx < GuideBook.CHAPTERS.length && idx != guideSel) {
                    guideSel = idx;
                    guideScroll = 0;
                    selChanged = System.nanoTime();
                    UiKit.click();
                }
            } else if (idx >= 0 && idx < rows.size()) {
                select(rows.get(idx).id);
                UiKit.click();
            }
            return;
        }
        if (tab != GUIDE_TAB) {
            QuestDefs.Quest q = defs.get(sel);
            if (q != null) {
                int st = state(q);
                if ((st == 1 || st == 2) && UiKit.in(mx, my, detX() + 6, btnY(), 60, 16)) {
                    SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(tracked.contains(q.id) ? 2 : 1, q.id));
                    UiKit.click();
                    return;
                }
                if (st == 2 && UiKit.in(mx, my, claimX(), btnY(), 60, 16)) {
                    SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(0, q.id));
                    UiKit.click();
                    return;
                }
            }
        }
        int pw = fontRenderer.getStringWidth("Reward pouch (" + pouch + ")") + 12;
        if (pouch > 0 && UiKit.in(mx, my, x0 + W - 10 - pw, y0 + 6, pw, 14)) {
            SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(3, ""));
            UiKit.click();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = org.lwjgl.input.Mouse.getEventDWheel();
        if (d != 0) {
            if (tab == GUIDE_TAB) {
                int mx = mc.displayWidth > 0 ? Mouse.getEventX() * width / mc.displayWidth : detX();
                if (mx < detX() && GuideBook.CHAPTERS.length > visibleRows()) {
                    scrollTarget = Math.max(0, Math.min(GuideBook.CHAPTERS.length - visibleRows(), scrollTarget + (d > 0 ? -1 : 1)));
                } else {
                    guideScroll = Math.max(0, Math.min(guideMaxScroll, guideScroll + (d > 0 ? -2 : 2)));
                }
            } else {
                scrollTarget = Math.max(0, Math.min(Math.max(0, rows.size() - visibleRows()), scrollTarget + (d > 0 ? -1 : 1)));
            }
        }
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (key != null && code == key.getKeyCode()) {
            mc.displayGuiScreen(null);
            return;
        }
        if (tab == GUIDE_TAB) {
            if (code == Keyboard.KEY_UP) {
                guideScroll = Math.max(0, guideScroll - 1);
                return;
            }
            if (code == Keyboard.KEY_DOWN) {
                guideScroll = Math.min(guideMaxScroll, guideScroll + 1);
                return;
            }
            if (code == Keyboard.KEY_PRIOR) {
                guideScroll = Math.max(0, guideScroll - 8);
                return;
            }
            if (code == Keyboard.KEY_NEXT) {
                guideScroll = Math.min(guideMaxScroll, guideScroll + 8);
                return;
            }
        }
        super.keyTyped(c, code);
    }

    @Override
    public void onGuiClosed() {
        lastTab = tab;
        lastSel = sel;
        lastGuideSel = guideSel;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ------------------------------------------------------------------ drawing
    private static final String[] GLYPH = {"-", ">", "*", "+"};
    private static final int[] GLYPH_C = {0x5A5040, 0xFFD050, 0x8CFF8C, 0x5C9A5C};
    private static final String[] STATE = {"Locked", "In progress", "Ready to claim", "Claimed"};

    @Override
    public void drawScreen(int mx, int my, float pt) {
        a.frame();
        rebuildIfChanged();
        float open = UiKit.easeOutCubic(a.openT(0.22F));
        int dim = Math.round(0x90 * open);
        drawGradientRect(0, 0, width, height, dim << 24, (dim + 0x10) << 24);
        UiKit.beginOpen(a, x0 + W / 2, y0 + H / 2);
        UiKit.panel(x0, y0, W, H);
        UiKit.header(fontRenderer, x0, y0, W, tab == GUIDE_TAB ? "JOURNAL  -  GUIDE" : "JOURNAL");
        GlStateManager.enableBlend();
        if (pouch > 0) {
            String pl = "Reward pouch (" + pouch + ")";
            int pw = fontRenderer.getStringWidth(pl) + 12;
            boolean ph = UiKit.in(mx, my, x0 + W - 10 - pw, y0 + 6, pw, 14);
            UiKit.button(fontRenderer, x0 + W - 10 - pw, y0 + 6, pw, 14, pl, true, a.to("pouch", ph ? 1 : 0, 20), 0xE0B040);
        }

        // tabs with item icons; a gold marker slides to the selected one
        float markY = a.to("tabmark", tabY(tab), 16);
        for (int i = 0; i < TOTAL_TABS; i++) {
            int ty = tabY(i), n = 0, done = 0, ready = 0;
            if (i < GUIDE_TAB) {
                for (QuestDefs.Quest q : defs.values()) {
                    if (QuestDefs.tabIndex(q.tab) == i) {
                        n++;
                        int st = state(q);
                        done += st == 3 ? 1 : 0;
                        ready += st == 2 ? 1 : 0;
                    }
                }
            }
            float h = a.to("tab" + i, i == tab ? 1 : UiKit.in(mx, my, x0 + 10, ty, TAB_W, TAB_H) ? 0.45F : 0, 16);
            UiKit.inset(x0 + 10, ty, TAB_W, TAB_H, UiKit.blend(0xD80E0C0A, i == GUIDE_TAB ? 0xE81C2634 : 0xE82A2214, h));
            UiKit.item(itemRender, TAB_ICON[i], x0 + 14, ty + 5);
            fontRenderer.drawStringWithShadow(TAB_SHORT[i], x0 + 33, ty + 4, UiKit.blend(i == GUIDE_TAB ? 0xFF8CC8F0 : 0xFFA89878, 0xFFFFFFFF, h));
            fontRenderer.drawString(i == GUIDE_TAB ? GuideBook.CHAPTERS.length + " topics" : done + "/" + n, x0 + 33, ty + 15, UiKit.FAINT);
            if (ready > 0) {
                String r = ready + "!";
                int rw = fontRenderer.getStringWidth(r) + 4;
                UiKit.rect(x0 + 8 + TAB_W - rw, ty + 14, x0 + 6 + TAB_W, ty + 24, 0xFF2E7A30);
                fontRenderer.drawString(r, x0 + 8 + TAB_W - rw + 2, ty + 15, 0xC8FFC0);
            }
        }
        UiKit.rect(x0 + 10, Math.round(markY), x0 + 12, Math.round(markY) + TAB_H, tab == GUIDE_TAB ? 0xFF66CCFF : 0xFFE0B040);

        // middle list + right detail panel
        int lx = listX(), ly = y0 + 31, vis = visibleRows();
        UiKit.inset(lx, y0 + 28, LIST_W, H - 38, 0xD80E0C0A);
        scroll = a.to("scroll", scrollTarget, 18);
        int dx0 = detX(), dw = detW();
        UiKit.inset(dx0, y0 + 28, dw, H - 38, 0xD80E0C0A);
        float in = UiKit.easeOutCubic(UiKit.clamp01((System.nanoTime() - selChanged) / 1e9F / 0.22F));
        int dx = dx0 + Math.round((1 - in) * 10), al = Math.max(4, Math.round(255 * in)) << 24;
        int dy = y0 + 33;

        if (tab == GUIDE_TAB) {
            drawGuide(mx, my, lx, ly, vis, dx0, dx, dy, dw, al);
        } else {
            int selIdx = -1;
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).id.equals(sel)) {
                    selIdx = i;
                }
            }
            if (selIdx >= 0) {
                float sy = a.to("selbox", ly + (selIdx - scroll) * ROW, 18);
                int top = Math.max(y0 + 29, Math.round(sy) - 1), bot = Math.min(y0 + 28 + H - 39, Math.round(sy) + ROW - 2);
                if (bot > top) {
                    UiKit.rect(lx + 2, top, lx + LIST_W - 2, bot, 0xFF3A2E16);
                    UiKit.rect(lx + 2, top, lx + 4, bot, 0xFFE0B040);
                }
            }
            int first = (int) Math.floor(scroll);
            for (int i = first; i < Math.min(rows.size(), first + vis + 1); i++) {
                float ry = ly + (i - scroll) * ROW;
                if (ry < ly - 2 || ry > ly + (vis - 1) * ROW + 2) {
                    continue;
                }
                QuestDefs.Quest q = rows.get(i);
                int st = state(q);
                int y = Math.round(ry);
                boolean over = UiKit.in(mx, my, lx, y, LIST_W, ROW - 2) && !q.id.equals(sel);
                float h = a.to("row" + q.id, over ? 1 : 0, 18);
                if (h > 0.01F) {
                    UiKit.rect(lx + 2, y - 1, lx + LIST_W - 2, y + ROW - 2, UiKit.blend(0x002A2214, 0xC02A2214, h));
                }
                fontRenderer.drawStringWithShadow(GLYPH[st], lx + 8, y + 3, GLYPH_C[st]);
                int tc = st == 0 ? 0x6A6050 : st == 3 ? 0x7A8A6A : 0xF0E6D0;
                fontRenderer.drawStringWithShadow(UiKit.fit(fontRenderer, "", q.title, LIST_W - 22), lx + 16, y + 3, tc);
            }
            if (rows.isEmpty()) {
                fontRenderer.drawString("No quests here yet.", lx + 6, ly + 3, UiKit.FAINT);
            }
            if (rows.size() > vis) {
                int trackH = vis * ROW, barH = Math.max(12, trackH * vis / rows.size());
                int barY = ly + Math.round((trackH - barH) * scroll / Math.max(1, rows.size() - vis));
                UiKit.rect(lx + LIST_W - 3, barY, lx + LIST_W - 1, barY + barH, 0xFF6B5A36);
            }

            // details: slide and fade in when the selection changes
            QuestDefs.Quest q = defs.get(sel);
            if (q != null) {
            int st = state(q);
            UiKit.rect(dx0 + 4, dy - 1, dx0 + 22, dy + 17, 0xFF000000);
            UiKit.item(itemRender, stackOf(q.icon), dx0 + 5, dy);
            fontRenderer.drawStringWithShadow(UiKit.fit(fontRenderer, "\u00a7l", q.title, dw - 34), dx + 27, dy, al | UiKit.GOLD);
            fontRenderer.drawString(STATE[st] + ("daily".equals(q.repeat) ? " - daily" : ""), dx + 27, dy + 10, al | GLYPH_C[st]);
            dy += 22;
            int fixed = 3 + 11 + q.goals.size() * 18 + 1 + 11 + 18 + 4 + (st == 0 ? 21 : 0);
            int maxStory = Math.max(1, (btnY() - dy - fixed) / 9);
            java.util.List<String> story = fontRenderer.listFormattedStringToWidth(q.story, dw - 12);
            for (int li = 0; li < story.size() && li < maxStory; li++) {
                String line = story.get(li);
                if (li == maxStory - 1 && story.size() > maxStory) {
                    line = UiKit.fit(fontRenderer, "", line + " ...", dw - 12);
                }
                fontRenderer.drawString(line, dx + 6, dy, al | 0xB0A080);
                dy += 9;
            }
            dy += 3;
            if (st == 0) {
                StringBuilder need = new StringBuilder();
                for (String r : q.requires) {
                    QuestDefs.Quest rq = defs.get(r);
                    if (rq != null && !claimed.contains(r) && !complete(rq)) {
                        need.append(need.length() > 0 ? ", " : "").append(rq.title);
                    }
                }
                for (String line : fontRenderer.listFormattedStringToWidth("Finish " + need + " first.", dw - 12)) {
                    fontRenderer.drawString(line, dx + 6, dy, al | 0xD08A5A);
                    dy += 9;
                }
                dy += 3;
            }
            fontRenderer.drawStringWithShadow("\u00a7lGOALS", dx + 6, dy, al | UiKit.GOLD_TEXT);
            dy += 11;
            int[] p = prog.get(q.id);
            for (int i = 0; i < q.goals.size(); i++) {
                QuestDefs.Goal g = q.goals.get(i);
                int v = st == 3 ? g.count : p != null && i < p.length ? p[i] : 0;
                boolean done = v >= g.count;
                String count = v + "/" + g.count;
                fontRenderer.drawStringWithShadow(UiKit.fit(fontRenderer, "", g.describe(), dw - 18 - fontRenderer.getStringWidth(count)), dx + 6, dy,
                        al | (done ? UiKit.GREEN : 0xE0D6C0));
                fontRenderer.drawString(count, dx0 + dw - 6 - fontRenderer.getStringWidth(count), dy, al | UiKit.SOFT);
                float fill = a.from("g" + q.id + i, 0, Math.min(1F, v / (float) Math.max(1, g.count)) * in, 10);
                UiKit.bar(dx0 + 6, dy + 9, dw - 12, 5, fill, done ? 0xFF7FC83A : 0xFFD8A030, done ? 0xFFB8F070 : 0xFFF4CE68);
                dy += 18;
            }
            dy += 1;
            fontRenderer.drawStringWithShadow("\u00a7lREWARDS", dx + 6, dy, al | UiKit.GOLD_TEXT);
            dy += 11;
            int rx = dx0 + 6;
            if (q.xp > 0) {
                String xs = q.xp + " XP";
                int xw = fontRenderer.getStringWidth(xs) + 10;
                UiKit.rect(rx, dy, rx + xw, dy + 16, 0xFF3A2E10);
                fontRenderer.drawStringWithShadow(xs, rx + 5, dy + 4, UiKit.GOLD);
                rx += xw + 4;
            }
            for (String spec : q.items) {
                ItemStack s = stackOf(spec);
                if (!s.isEmpty() && rx < dx0 + dw - 18) {
                    UiKit.rect(rx, dy, rx + 18, dy + 18, 0xFF000000);
                    UiKit.rect(rx + 1, dy + 1, rx + 17, dy + 17, 0xFF2A2418);
                    UiKit.item(itemRender, s, rx + 1, dy + 1);
                    itemRender.renderItemOverlayIntoGUI(fontRenderer, s, rx + 1, dy + 1, null);
                    if (UiKit.in(mx, my, rx, dy, 18, 18)) {
                        hoverItem = s;
                    }
                    rx += 20;
                }
            }
            GlStateManager.enableBlend();
            if (st == 1 || st == 2) {
                boolean th = UiKit.in(mx, my, dx0 + 6, btnY(), 60, 16);
                UiKit.button(fontRenderer, dx0 + 6, btnY(), 60, 16, tracked.contains(q.id) ? "Untrack" : "Track", true, a.to("track", th ? 1 : 0, 20), 0x6688FF);
                boolean ch = UiKit.in(mx, my, claimX(), btnY(), 60, 16);
                float glow = st == 2 ? 0.4F + 0.4F * (float) Math.sin(a.time() * 5) : 0;
                UiKit.button(fontRenderer, claimX(), btnY(), 60, 16, "Claim", st == 2, Math.max(glow, a.to("claim", ch ? 1 : 0, 20)), 0x7FC83A);
            } else if (st == 3) {
                fontRenderer.drawStringWithShadow("Claimed", claimX() + 12, btnY() + 4, 0x5C9A5C);
            }
            } else {
                fontRenderer.drawString("Pick a quest.", dx0 + 6, dy + 2, UiKit.FAINT);
            }
        }
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
        if (hoverItem != null) {
            renderToolTip(hoverItem, mx, my);
            hoverItem = null;
        }
    }

    private void drawGuide(int mx, int my, int lx, int ly, int vis, int dx0, int dx, int dy, int dw, int al) {
        GuideBook.Chapter[] chapters = GuideBook.CHAPTERS;
        if (guideSel < 0 || guideSel >= chapters.length) {
            guideSel = 0;
        }
        float sy = a.to("gselbox", ly + (guideSel - scroll) * ROW, 18);
        int top = Math.max(y0 + 29, Math.round(sy) - 1), bot = Math.min(y0 + 28 + H - 39, Math.round(sy) + ROW - 2);
        if (bot > top) {
            UiKit.rect(lx + 2, top, lx + LIST_W - 2, bot, 0xFF1D2C3A);
            UiKit.rect(lx + 2, top, lx + 4, bot, 0xFF66CCFF);
        }
        int first = (int) Math.floor(scroll);
        for (int i = first; i < Math.min(chapters.length, first + vis + 1); i++) {
            float ry = ly + (i - scroll) * ROW;
            if (ry < ly - 2 || ry > ly + (vis - 1) * ROW + 2) {
                continue;
            }
            int y = Math.round(ry);
            boolean over = UiKit.in(mx, my, lx, y, LIST_W, ROW - 2) && i != guideSel;
            float h = a.to("grow" + i, over ? 1 : 0, 18);
            if (h > 0.01F) {
                UiKit.rect(lx + 2, y - 1, lx + LIST_W - 2, y + ROW - 2, UiKit.blend(0x001C2A38, 0xC01C2A38, h));
            }
            String num = (i + 1) + ".";
            fontRenderer.drawStringWithShadow(num, lx + 6, y + 3, i == guideSel ? 0x66CCFF : 0xB89858);
            int tc = i == guideSel ? 0xFFFFFF : 0xE6DFCC;
            fontRenderer.drawStringWithShadow(UiKit.fit(fontRenderer, "", chapters[i].shortTitle, LIST_W - 26), lx + 22, y + 3, tc);
        }

        GuideBook.Chapter ch = chapters[guideSel];
        UiKit.rect(dx0 + 4, dy - 1, dx0 + 22, dy + 17, 0xFF000000);
        UiKit.item(itemRender, ch.icon, dx0 + 5, dy);
        GlStateManager.enableBlend();
        fontRenderer.drawStringWithShadow(UiKit.fit(fontRenderer, "\u00a7l", ch.title, dw - 34), dx + 27, dy, al | 0x66CCFF);
        fontRenderer.drawString(UiKit.fit(fontRenderer, "", ch.subtitle, dw - 34), dx + 27, dy + 10, al | 0xA8A090);
        UiKit.rect(dx0 + 6, y0 + 54, dx0 + dw - 6, y0 + 55, 0x6066CCFF);

        // Live animated visual diagram & hoverable mod items for the selected chapter
        ItemStack visualHover = GuideVisuals.draw(guideSel, mc, fontRenderer, itemRender,
                dx0 + 5, y0 + 57, dw - 10, mx, my, a.time());
        if (visualHover != null) {
            hoverItem = visualHover;
        }
        GlStateManager.enableBlend();

        List<String> wrapped = new ArrayList<>();
        int textW = dw - 16;
        for (String raw : ch.lines) {
            if (raw.isEmpty()) {
                wrapped.add("");
            } else {
                wrapped.addAll(fontRenderer.listFormattedStringToWidth(raw, textW));
            }
        }
        int bodyTop = y0 + 57 + GuideVisuals.BANNER_H + 4;
        int bodyBot = y0 + H - 14;
        int lineH = 10;
        int maxVis = Math.max(1, (bodyBot - bodyTop) / lineH);
        guideMaxScroll = Math.max(0, wrapped.size() - maxVis);
        if (guideScroll > guideMaxScroll) {
            guideScroll = guideMaxScroll;
        }
        int end = Math.min(wrapped.size(), guideScroll + maxVis);
        for (int i = guideScroll; i < end; i++) {
            String line = wrapped.get(i);
            if (!line.isEmpty()) {
                fontRenderer.drawStringWithShadow(line, dx + 6, bodyTop + (i - guideScroll) * lineH, al | 0xE6E0D4);
            }
        }
        if (guideMaxScroll > 0) {
            int trackH = bodyBot - bodyTop;
            int barH = Math.max(14, trackH * maxVis / Math.max(1, wrapped.size()));
            int barY = bodyTop + Math.round((trackH - barH) * (guideScroll / (float) guideMaxScroll));
            UiKit.rect(dx0 + dw - 4, bodyTop, dx0 + dw - 2, bodyBot, 0x30FFFFFF);
            UiKit.rect(dx0 + dw - 4, barY, dx0 + dw - 2, barY + barH, 0xCC66CCFF);
            if (guideScroll < guideMaxScroll) {
                String hint = "Scroll v";
                fontRenderer.drawString(hint, dx0 + dw - 8 - fontRenderer.getStringWidth(hint), y0 + H - 18, 0x809CC8E8);
            }
        }
    }
}
