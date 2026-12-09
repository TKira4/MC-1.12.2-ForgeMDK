/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonParser
 *  org.lwjgl.input.Mouse
 *  org.lwjgl.opengl.GL11
 */
package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.imba.undyingarcana.GuiGuideBook;
import com.imba.undyingarcana.GuideBook;
import com.imba.undyingarcana.GuideVisuals;
import com.imba.undyingarcana.QuestDefs;
import com.imba.undyingarcana.Quests;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

@SideOnly(value=Side.CLIENT)
public class GuiJournal
extends GuiScreen {
    static boolean on;
    static Map<String, QuestDefs.Quest> defs;
    static Map<String, int[]> prog;
    static Set<String> claimed;
    static List<String> tracked;
    static int pouch;
    private static String[] parts;
    private static KeyBinding key;
    private static int lastTab;
    private static String lastSel;
    private static int lastGuideSel;
    public static final int GUIDE_TAB;
    private static final int TOTAL_TABS;
    private static final int W = 400;
    private static final int H = 236;
    private static final int TAB_W = 76;
    private static final int TAB_H = 26;
    private static final int TAB_STEP = 28;
    private static final int LIST_W = 124;
    private static final int ROW = 16;
    private static final ItemStack[] TAB_ICON;
    private static final String[] TAB_SHORT;
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0;
    private int y0;
    private int tab = lastTab;
    private String sel = lastSel;
    private int guideSel = lastGuideSel;
    private int guideScroll;
    private int guideMaxScroll;
    private float scroll;
    private int scrollTarget;
    private long selChanged = System.nanoTime();
    private List<QuestDefs.Quest> rows = new ArrayList<QuestDefs.Quest>();
    private ItemStack hoverItem;
    private int seenHash;
    private static final Map<String, ItemStack> STACKS;
    private static final String[] GLYPH;
    private static final int[] GLYPH_C;
    private static final String[] STATE;
    private static final Pattern KEY_ROW;
    private static final Pattern REACT_ROW;
    private static final Pattern NUM_ROW;
    private static final Set<String> GUIDE_FLIPPED;
    private final List<int[]> guideHeads = new ArrayList<int[]>();

    public static String keyName() {
        return key == null ? "U" : key.getDisplayName();
    }

    public static void registerKey() {
        key = new KeyBinding("key.undyingarcana.journal", KeyConflictContext.IN_GAME, 22, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(key);
    }

    static void receiveDefs(SkillNet.MsgQuestDefs m) {
        on = m.on;
        if (!m.on) {
            defs = new LinkedHashMap<String, QuestDefs.Quest>();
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
        GuiJournal.parts[m.index] = m.part;
        for (String s : parts) {
            if (s != null) continue;
            return;
        }
        QuestDefs.Pack pack = (QuestDefs.Pack)QuestDefs.GSON.fromJson(String.join((CharSequence)"", parts), QuestDefs.Pack.class);
        LinkedHashMap<String, QuestDefs.Quest> map = new LinkedHashMap<String, QuestDefs.Quest>();
        for (QuestDefs.Quest q : pack.quests) {
            map.put(q.id, q);
        }
        defs = map;
    }

    static void receiveProgress(String json) {
        JsonObject root = new JsonParser().parse(json).getAsJsonObject();
        HashMap<String, int[]> np = new HashMap<String, int[]>();
        HashSet<String> nc = new HashSet<String>();
        for (Map.Entry e : root.getAsJsonObject("q").entrySet()) {
            JsonObject o = ((JsonElement)e.getValue()).getAsJsonObject();
            JsonArray a = o.getAsJsonArray("p");
            int[] v = new int[a.size()];
            for (int i = 0; i < v.length; ++i) {
                v[i] = a.get(i).getAsInt();
            }
            np.put((String)e.getKey(), v);
            if (!o.get("c").getAsBoolean()) continue;
            nc.add((String)e.getKey());
        }
        for (QuestDefs.Quest q : defs.values()) {
            if (prog.isEmpty() || nc.contains(q.id) || !GuiJournal.done(q, (int[])np.get(q.id)) || GuiJournal.done(q, prog.get(q.id))) continue;
            Minecraft.getMinecraft().getToastGui().add(new Toast(q.title));
        }
        prog = np;
        claimed = nc;
        ArrayList<String> t = new ArrayList<String>();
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
        for (int i = 0; i < q.goals.size(); ++i) {
            if (i < p.length && p[i] >= q.goals.get((int)i).count) continue;
            return false;
        }
        return true;
    }

    static boolean complete(QuestDefs.Quest q) {
        return GuiJournal.done(q, prog.get(q.id));
    }

    static boolean unlocked(QuestDefs.Quest q) {
        for (String r : q.requires) {
            QuestDefs.Quest req = defs.get(r);
            if (req == null || claimed.contains(r) || GuiJournal.complete(req)) continue;
            return false;
        }
        return true;
    }

    static int state(QuestDefs.Quest q) {
        if (claimed.contains(q.id)) {
            return 3;
        }
        if (!GuiJournal.unlocked(q)) {
            return 0;
        }
        return GuiJournal.complete(q) ? 2 : 1;
    }

    public GuiJournal() {
        this(on ? lastTab : GUIDE_TAB);
    }

    public GuiJournal(int initialTab) {
        this.tab = Math.max(0, Math.min(GUIDE_TAB - 1, initialTab));
        this.guideSel = Math.max(0, Math.min(GuideBook.CHAPTERS.length - 1, lastGuideSel));
    }

    static ItemStack stackOf(String spec) {
        return STACKS.computeIfAbsent(spec, s -> {
            try {
                ItemStack st = Quests.parseStack(s);
                return st.isEmpty() ? new ItemStack(Items.BOOK) : st;
            }
            catch (Exception e) {
                return new ItemStack(Items.BOOK);
            }
        });
    }

    public void initGui() {
        this.x0 = (this.width - 400) / 2;
        this.y0 = (this.height - 236) / 2;
        this.rebuild();
    }

    private int tabY(int i) {
        return this.y0 + 28 + i * 28;
    }

    private int listX() {
        return this.x0 + 10 + 76 + 6;
    }

    private int detX() {
        return this.listX() + 124 + 6;
    }

    private int detW() {
        return this.x0 + 400 - 10 - this.detX();
    }

    private int visibleRows() {
        return 12;
    }

    private int btnY() {
        return this.y0 + 236 - 26;
    }

    private int claimX() {
        return this.detX() + this.detW() - 66;
    }

    private void questBtn(int x, int y, int w, int h, String label, boolean enabled, float hover, int bgBase, int bgHover, int borderCol, int textCol) {
        int bg = enabled ? UiKit.blend(bgBase, bgHover, hover) : 0xFF1A1816;
        int bd = enabled ? borderCol : 0xFF3E3A34;
        UiKit.rect(x - 1, y - 1, x + w + 1, y + h + 1, 0xCC000000);
        UiKit.rect(x, y, x + w, y + h, bd);
        this.drawGradientRect(x + 1, y + 1, x + w - 1, y + h - 1, UiKit.blend(bg, 0xFFFFFFFF, enabled ? 0.14f : 0.0f), UiKit.blend(bg, 0xFF000000, 0.25f));
        if (enabled && hover > 0.05f) {
            UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, (Math.round(140.0f * hover) << 24) | 0xFFFFFF);
        }
        int tw = this.fontRenderer.getStringWidth(label);
        this.fontRenderer.drawStringWithShadow(label, x + (w - tw) / 2, y + (h - 8) / 2, textCol);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private void rebuild() {
        this.rows = new ArrayList<QuestDefs.Quest>();
        if (this.tab == GUIDE_TAB) {
            return;
        }
        for (QuestDefs.Quest q2 : defs.values()) {
            if (QuestDefs.tabIndex(q2.tab) != this.tab) continue;
            this.rows.add(q2);
        }
        this.rows.sort((p, q) -> Integer.compare(GuiJournal.order(GuiJournal.state(p)), GuiJournal.order(GuiJournal.state(q))));
        if (!defs.containsKey(this.sel) || QuestDefs.tabIndex(GuiJournal.defs.get((Object)this.sel).tab) != this.tab) {
            this.select(this.rows.isEmpty() ? "" : this.rows.get((int)0).id);
        }
    }

    private void select(String id) {
        if (!id.equals(this.sel)) {
            this.sel = id;
            this.selChanged = System.nanoTime();
        }
    }

    private static int order(int st) {
        return st == 2 ? 0 : (st == 1 ? 1 : (st == 0 ? 2 : 3));
    }

    private void rebuildIfChanged() {
        int h = defs.size() * 31 + claimed.hashCode() * 7 + prog.size();
        for (QuestDefs.Quest q : defs.values()) {
            h = h * 31 + GuiJournal.state(q);
        }
        if (h != this.seenHash) {
            this.seenHash = h;
            this.rebuild();
        }
    }

    protected void mouseClicked(int mx, int my, int button) throws IOException {
        QuestDefs.Quest q;
        super.mouseClicked(mx, my, button);
        if (button != 0 || this.a.openT(0.28f) < 1.0f) {
            return;
        }
        for (int i = 0; i < TOTAL_TABS; ++i) {
            if (!UiKit.in(mx, my, this.x0 + 10, this.tabY(i), 76, 26)) continue;
            if (i == GUIDE_TAB) {
                UiKit.click();
                this.mc.displayGuiScreen(new GuiGuideBook(this));
                return;
            }
            if (this.tab != i) {
                this.tab = i;
                this.scrollTarget = 0;
                if (this.tab == GUIDE_TAB) {
                    this.guideScroll = 0;
                    this.selChanged = System.nanoTime();
                } else {
                    this.sel = "";
                    this.rebuild();
                }
                UiKit.click();
            }
            return;
        }
        int ly = this.y0 + 31;
        if (UiKit.in(mx, my, this.listX(), ly, 124, this.visibleRows() * 16)) {
            int idx = (my - ly) / 16 + this.scrollTarget;
            if (this.tab == GUIDE_TAB) {
                if (idx >= 0 && idx < GuideBook.CHAPTERS.length && idx != this.guideSel) {
                    this.guideSel = idx;
                    this.guideScroll = 0;
                    this.selChanged = System.nanoTime();
                    UiKit.click();
                }
            } else if (idx >= 0 && idx < this.rows.size()) {
                this.select(this.rows.get((int)idx).id);
                UiKit.click();
            }
            return;
        }
        if (this.tab == GUIDE_TAB) {
            for (int[] r : this.guideHeads) {
                if (!UiKit.in(mx, my, r[0], r[1], r[2], r[3])) continue;
                String k = this.guideSel + ":" + r[4];
                if (!GUIDE_FLIPPED.remove(k)) {
                    GUIDE_FLIPPED.add(k);
                }
                UiKit.click();
                return;
            }
        }
        if (this.tab != GUIDE_TAB && (q = defs.get(this.sel)) != null) {
            int st = GuiJournal.state(q);
            if ((st == 1 || st == 2) && UiKit.in(mx, my, this.detX() + 6, this.btnY(), 60, 16)) {
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(tracked.contains(q.id) ? 2 : 1, q.id));
                UiKit.click();
                return;
            }
            if (st == 2 && UiKit.in(mx, my, this.claimX(), this.btnY(), 60, 16)) {
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(0, q.id));
                UiKit.click();
                return;
            }
        }
        int pw = this.fontRenderer.getStringWidth("Reward pouch (" + pouch + ")") + 12;
        if (pouch > 0 && UiKit.in(mx, my, this.x0 + 400 - 10 - pw, this.y0 + 6, pw, 14)) {
            SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(3, ""));
            UiKit.click();
        }
    }

    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            if (this.tab == GUIDE_TAB) {
                int mx;
                int n = mx = this.mc.displayWidth > 0 ? Mouse.getEventX() * this.width / this.mc.displayWidth : this.detX();
                if (mx < this.detX() && GuideBook.CHAPTERS.length > this.visibleRows()) {
                    this.scrollTarget = Math.max(0, Math.min(GuideBook.CHAPTERS.length - this.visibleRows(), this.scrollTarget + (d > 0 ? -1 : 1)));
                } else {
                    this.guideScroll = Math.max(0, Math.min(this.guideMaxScroll, this.guideScroll + (d > 0 ? -24 : 24)));
                }
            } else {
                this.scrollTarget = Math.max(0, Math.min(Math.max(0, this.rows.size() - this.visibleRows()), this.scrollTarget + (d > 0 ? -1 : 1)));
            }
        }
    }

    protected void keyTyped(char c, int code) throws IOException {
        if (key != null && code == key.getKeyCode()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        if (this.tab == GUIDE_TAB) {
            if (code == 200) {
                this.guideScroll = Math.max(0, this.guideScroll - 12);
                return;
            }
            if (code == 208) {
                this.guideScroll = Math.min(this.guideMaxScroll, this.guideScroll + 12);
                return;
            }
            if (code == 201) {
                this.guideScroll = Math.max(0, this.guideScroll - 80);
                return;
            }
            if (code == 209) {
                this.guideScroll = Math.min(this.guideMaxScroll, this.guideScroll + 80);
                return;
            }
        }
        super.keyTyped(c, code);
    }

    public void onGuiClosed() {
        lastTab = this.tab;
        lastSel = this.sel;
        lastGuideSel = this.guideSel;
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    public void drawScreen(int mx, int my, float pt) {
        this.a.frame();
        this.rebuildIfChanged();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(0, 0, this.width, this.height, dim << 24, dim + 16 << 24);
        UiKit.beginOpen(this.a, this.x0 + 200, this.y0 + 118);
        UiKit.panel(this.x0, this.y0, 400, 236);
        UiKit.header(this.fontRenderer, this.x0, this.y0, 400, this.tab == GUIDE_TAB ? "JOURNAL  -  GUIDE" : "JOURNAL");
        GlStateManager.enableBlend();
        if (pouch > 0) {
            String pl;
            int pw;
            boolean ph = UiKit.in(mx, my, this.x0 + 400 - 10 - (pw = this.fontRenderer.getStringWidth(pl = "Reward pouch (" + pouch + ")") + 12), this.y0 + 6, pw, 14);
            UiKit.button(this.fontRenderer, this.x0 + 400 - 10 - pw, this.y0 + 6, pw, 14, pl, true, this.a.to("pouch", ph ? 1.0f : 0.0f, 20.0f), 14725184);
        }
        float markY = this.a.to("tabmark", this.tabY(this.tab), 16.0f);
        for (int i = 0; i < TOTAL_TABS; ++i) {
            int ty = this.tabY(i);
            int n = 0;
            int done = 0;
            int ready = 0;
            if (i < GUIDE_TAB) {
                for (QuestDefs.Quest q : defs.values()) {
                    if (QuestDefs.tabIndex(q.tab) != i) continue;
                    ++n;
                    int st = GuiJournal.state(q);
                    done += st == 3 ? 1 : 0;
                    ready += st == 2 ? 1 : 0;
                }
            }
            float h = this.a.to("tab" + i, i == this.tab ? 1.0f : (UiKit.in(mx, my, this.x0 + 10, ty, 76, 26) ? 0.45f : 0.0f), 16.0f);
            UiKit.inset(this.x0 + 10, ty, 76, 26, UiKit.blend(-670168054, i == GUIDE_TAB ? -400808396 : -399891948, h));
            if (h > 0.02f) {
                UiKit.magicCircle(1, this.x0 + 22, ty + 13, 10.0f + 2.0f * h, this.a.time() * (i == this.tab ? 1.0f : 0.4f), Math.round(112.0f * h) << 24 | (i == GUIDE_TAB ? 0x66CCFF : 14725184));
                GlStateManager.enableBlend();
            }
            UiKit.item(this.itemRender, TAB_ICON[i], this.x0 + 14, ty + 5);
            this.fontRenderer.drawStringWithShadow(TAB_SHORT[i], this.x0 + 33, ty + 4, UiKit.blend(i == GUIDE_TAB ? -7550736 : -5728136, -1, h));
            this.fontRenderer.drawString(i == GUIDE_TAB ? GuideBook.CHAPTERS.length + " topics" : done + "/" + n, this.x0 + 33, ty + 15, 8022608);
            if (ready <= 0) continue;
            String r = ready + "!";
            int rw = this.fontRenderer.getStringWidth(r) + 4;
            UiKit.rect(this.x0 + 8 + 76 - rw, ty + 14, this.x0 + 6 + 76, ty + 24, -13731280);
            this.fontRenderer.drawString(r, this.x0 + 8 + 76 - rw + 2, ty + 15, 13172672);
        }
        UiKit.rect(this.x0 + 10, Math.round(markY), this.x0 + 12, Math.round(markY) + 26, this.tab == GUIDE_TAB ? -10040065 : -2052032);
        int lx = this.listX();
        int ly = this.y0 + 31;
        int vis = this.visibleRows();
        UiKit.inset(lx, this.y0 + 28, 124, 198, -670168054);
        this.scroll = this.a.to("scroll", this.scrollTarget, 18.0f);
        int dx0 = this.detX();
        int dw = this.detW();
        UiKit.inset(dx0, this.y0 + 28, dw, 198, -670168054);
        float in = UiKit.easeOutCubic(UiKit.clamp01((float)(System.nanoTime() - this.selChanged) / 1.0E9f / 0.22f));
        int dx = dx0 + Math.round((1.0f - in) * 10.0f);
        int al = Math.max(4, Math.round(255.0f * in)) << 24;
        int dy = this.y0 + 33;
        if (this.tab == GUIDE_TAB) {
            this.drawGuide(mx, my, lx, ly, vis, dx0, dx, dy, dw, al);
        } else {
            QuestDefs.Quest q;
            int first;
            int selIdx = -1;
            for (int i = 0; i < this.rows.size(); ++i) {
                if (!this.rows.get((int)i).id.equals(this.sel)) continue;
                selIdx = i;
            }
            if (selIdx >= 0) {
                float sy = this.a.to("selbox", (float)ly + ((float)selIdx - this.scroll) * 16.0f, 18.0f);
                int top = Math.max(this.y0 + 29, Math.round(sy) - 1);
                int bot = Math.min(this.y0 + 28 + 236 - 39, Math.round(sy) + 16 - 2);
                if (bot > top) {
                    this.drawGradientRect(lx + 2, top, lx + 124 - 2, bot, -11912680, -14016496);
                    UiKit.rect(lx + 2, top, lx + 124 - 2, top + 1, 1358947210);
                    UiKit.rect(lx + 2, top, lx + 4, bot, -2052032);
                }
            }
            for (int i = first = (int)Math.floor(this.scroll); i < Math.min(this.rows.size(), first + vis + 1); ++i) {
                float ry = (float)ly + ((float)i - this.scroll) * 16.0f;
                if (ry < (float)(ly - 2) || ry > (float)(ly + (vis - 1) * 16 + 2)) continue;
                QuestDefs.Quest q2 = this.rows.get(i);
                int st = GuiJournal.state(q2);
                int y = Math.round(ry);
                boolean over = UiKit.in(mx, my, lx, y, 124, 14) && !q2.id.equals(this.sel);
                float h = this.a.to("row" + q2.id, over ? 1.0f : 0.0f, 18.0f);
                if (h > 0.01f) {
                    UiKit.rect(lx + 2, y - 1, lx + 124 - 2, y + 16 - 2, UiKit.blend(2761236, -1070980588, h));
                }
                this.fontRenderer.drawStringWithShadow(GLYPH[st], lx + 8, y + 3, GLYPH_C[st]);
                int tc = st == 0 ? 6971472 : (st == 3 ? 8030826 : 15787728);
                this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", q2.title, 102), lx + 16, y + 3, tc);
            }
            if (this.rows.isEmpty()) {
                this.fontRenderer.drawString("No quests here yet.", lx + 6, ly + 3, 8022608);
            }
            if (this.rows.size() > vis) {
                int trackH = vis * 16;
                int barH = Math.max(12, trackH * vis / this.rows.size());
                int barY = ly + Math.round((float)(trackH - barH) * this.scroll / (float)Math.max(1, this.rows.size() - vis));
                UiKit.rect(lx + 124 - 3, barY, lx + 124 - 1, barY + barH, -9741770);
            }
            if ((q = defs.get(this.sel)) != null) {
                int st = GuiJournal.state(q);
                this.drawGradientRect(dx0 + 1, dy - 4, dx0 + dw - 1, dy + 20, Math.round(80.0f * in) << 24 | GLYPH_C[st] & 0xFFFFFF, 0);
                UiKit.magicCircle(0, dx0 + 13, dy + 8, 16.0f, this.a.time() * 0.5f, Math.max(4, Math.round(128.0f * in)) << 24 | GLYPH_C[st] & 0xFFFFFF);
                UiKit.magicCircle(1, dx0 + 13, dy + 8, 10.0f, -this.a.time() * 0.9f, Math.max(4, Math.round(96.0f * in)) << 24 | GLYPH_C[st] & 0xFFFFFF);
                GlStateManager.enableBlend();
                UiKit.item(this.itemRender, GuiJournal.stackOf(q.icon), dx0 + 5, dy);
                this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "\u00a7l", q.title, dw - 34), dx + 27, dy, al | 0xFFD050);
                this.fontRenderer.drawString(STATE[st] + ("daily".equals(q.repeat) ? " - daily" : ""), dx + 27, dy + 10, al | GLYPH_C[st]);
                int fixed = 14 + q.goals.size() * 18 + 1 + 11 + 18 + 4 + (st == 0 ? 21 : 0);
                int maxStory = Math.max(1, (this.btnY() - (dy += 22) - fixed) / 9);
                List story = this.fontRenderer.listFormattedStringToWidth(q.story, dw - 12);
                for (int li = 0; li < story.size() && li < maxStory; ++li) {
                    String line = (String)story.get(li);
                    if (li == maxStory - 1 && story.size() > maxStory) {
                        line = UiKit.fit(this.fontRenderer, "", line + " ...", dw - 12);
                    }
                    this.fontRenderer.drawString(line, dx + 6, dy, al | 0xB0A080);
                    dy += 9;
                }
                dy += 3;
                if (st == 0) {
                    StringBuilder need = new StringBuilder();
                    for (String r : q.requires) {
                        QuestDefs.Quest rq = defs.get(r);
                        if (rq == null || claimed.contains(r) || GuiJournal.complete(rq)) continue;
                        need.append(need.length() > 0 ? ", " : "").append(rq.title);
                    }
                    for (String line : this.fontRenderer.listFormattedStringToWidth("Finish " + need + " first.", dw - 12)) {
                        this.fontRenderer.drawString(line, dx + 6, dy, al | 0xD08A5A);
                        dy += 9;
                    }
                    dy += 3;
                }
                this.fontRenderer.drawStringWithShadow("\u00a7lGOALS", dx + 6, dy, al | 0xFFE38A);
                dy += 11;
                int[] p = prog.get(q.id);
                for (int i = 0; i < q.goals.size(); ++i) {
                    QuestDefs.Goal g = q.goals.get(i);
                    int v = st == 3 ? g.count : (p != null && i < p.length ? p[i] : 0);
                    boolean done = v >= g.count;
                    String count = v + "/" + g.count;
                    this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", g.describe(), dw - 18 - this.fontRenderer.getStringWidth(count)), dx + 6, dy, al | (done ? 0x8CFF8C : 14735040));
                    this.fontRenderer.drawString(count, dx0 + dw - 6 - this.fontRenderer.getStringWidth(count), dy, al | 0xA89878);
                    float fill = this.a.from("g" + q.id + i, 0.0f, Math.min(1.0f, (float)v / (float)Math.max(1, g.count)) * in, 10.0f);
                    UiKit.bar(dx0 + 6, dy + 9, dw - 12, 5, fill, done ? -8402886 : -2580432, done ? -4657040 : -733592);
                    dy += 18;
                }
                this.fontRenderer.drawStringWithShadow("\u00a7lREWARDS", dx + 6, ++dy, al | 0xFFE38A);
                dy += 11;
                int rx = dx0 + 6;
                if (q.xp > 0) {
                    String xs = q.xp + " XP";
                    int xw = this.fontRenderer.getStringWidth(xs) + 10;
                    this.drawGradientRect(rx, dy, rx + xw, dy + 16, -10861036, -14016502);
                    UiKit.rect(rx, dy, rx + xw, dy + 1, -5207494);
                    this.fontRenderer.drawStringWithShadow(xs, rx + 5, dy + 4, 16765008);
                    rx += xw + 4;
                }
                for (String spec : q.items) {
                    ItemStack s = GuiJournal.stackOf(spec);
                    if (s.isEmpty() || rx >= dx0 + dw - 18) continue;
                    UiKit.rect(rx, dy, rx + 18, dy + 18, -16777216);
                    this.drawGradientRect(rx + 1, dy + 1, rx + 17, dy + 17, -12963808, -15067890);
                    UiKit.item(this.itemRender, s, rx + 1, dy + 1);
                    this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, s, rx + 1, dy + 1, null);
                    if (UiKit.in(mx, my, rx, dy, 18, 18)) {
                        this.hoverItem = s;
                    }
                    rx += 20;
                }
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableLighting();
                GlStateManager.disableDepth();
                GlStateManager.enableBlend();
                GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
                if (st == 1 || st == 2) {
                    boolean isTracked = tracked.contains(q.id);
                    boolean th = UiKit.in(mx, my, dx0 + 6, this.btnY(), 60, 16);
                    float thAnim = this.a.to("track", th ? 1.0f : 0.0f, 20.0f);
                    this.questBtn(dx0 + 6, this.btnY(), 60, 16, isTracked ? "Untrack" : "Track", true, thAnim,
                            isTracked ? 0xFF283A5E : 0xFF1E3558, isTracked ? 0xFF3A568C : 0xFF2F548A,
                            isTracked ? 0xFF88BBFF : 0xFF66AAFF, 0xFFFFFFFF);
                    boolean ch = UiKit.in(mx, my, this.claimX(), this.btnY(), 60, 16);
                    float chAnim = this.a.to("claim", ch ? 1.0f : 0.0f, 20.0f);
                    float pulse = st == 2 ? 0.5f + 0.5f * (float)Math.sin(this.a.time() * 5.0f) : 0.0f;
                    int claimBorder = st == 2 ? UiKit.blend(0xFF44DD66, 0xFFFFE055, Math.max(pulse, chAnim)) : 0xFF4A4640;
                    this.questBtn(this.claimX(), this.btnY(), 60, 16, st == 2 ? "\u2726 Claim" : "Claim", st == 2,
                            Math.max(pulse * 0.45f, chAnim), 0xFF1B522A, 0xFF2C7D42, claimBorder,
                            st == 2 ? 0xFFFFFFAA : 0xFF787268);
                } else if (st == 3) {
                    this.fontRenderer.drawStringWithShadow("\u2714 Claimed", this.claimX() + 6, this.btnY() + 4, 0x70DF80);
                }
                GlStateManager.enableDepth();
            } else {
                this.fontRenderer.drawString("Pick a quest.", dx0 + 6, dy + 2, 8022608);
            }
        }
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
        if (this.hoverItem != null) {
            this.renderToolTip(this.hoverItem, mx, my);
            this.hoverItem = null;
        }
    }

    private void drawGuide(int mx, int my, int lx, int ly, int vis, int dx0, int dx, int dy, int dw, int al) {
        int k;
        int first;
        GuideBook.Chapter[] chapters = GuideBook.CHAPTERS;
        if (this.guideSel < 0 || this.guideSel >= chapters.length) {
            this.guideSel = 0;
        }
        float sy = this.a.to("gselbox", (float)ly + ((float)this.guideSel - this.scroll) * 16.0f, 18.0f);
        int top = Math.max(this.y0 + 29, Math.round(sy) - 1);
        int bot = Math.min(this.y0 + 28 + 236 - 39, Math.round(sy) + 16 - 2);
        if (bot > top) {
            UiKit.rect(lx + 2, top, lx + 124 - 2, bot, -14865350);
            UiKit.rect(lx + 2, top, lx + 4, bot, -10040065);
        }
        for (int i = first = (int)Math.floor(this.scroll); i < Math.min(chapters.length, first + vis + 1); ++i) {
            float ry = (float)ly + ((float)i - this.scroll) * 16.0f;
            if (ry < (float)(ly - 2) || ry > (float)(ly + (vis - 1) * 16 + 2)) continue;
            int y = Math.round(ry);
            boolean over = UiKit.in(mx, my, lx, y, 124, 14) && i != this.guideSel;
            float h = this.a.to("grow" + i, over ? 1.0f : 0.0f, 18.0f);
            if (h > 0.01f) {
                UiKit.rect(lx + 2, y - 1, lx + 124 - 2, y + 16 - 2, UiKit.blend(1845816, -1071896008, h));
            }
            String num = i + 1 + ".";
            this.fontRenderer.drawStringWithShadow(num, lx + 6, y + 3, i == this.guideSel ? 0x66CCFF : 12097624);
            int tc = i == this.guideSel ? 0xFFFFFF : 15130572;
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", chapters[i].shortTitle, 98), lx + 22, y + 3, tc);
        }
        GuideBook.Chapter ch = chapters[this.guideSel];
        UiKit.rect(dx0 + 4, dy - 1, dx0 + 22, dy + 17, -16777216);
        UiKit.item(this.itemRender, ch.icon, dx0 + 5, dy);
        GlStateManager.enableBlend();
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "\u00a7l", ch.title, dw - 34), dx + 27, dy, al | 0x66CCFF);
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", ch.subtitle, dw - 34), dx + 27, dy + 10, al | 0xA8A090);
        UiKit.rect(dx0 + 6, this.y0 + 54, dx0 + dw - 6, this.y0 + 55, 1617349887);
        int bodyTop = this.y0 + 57;
        int bodyBot = this.y0 + 236 - 14;
        int cx = dx + 4;
        int cw = dw - 14;
        this.guideHeads.clear();
        List<GuideBook.Section> secs = ch.sections();
        int total = 63;
        for (int i = 0; i < secs.size(); ++i) {
            total += this.card(secs.get(i), this.guideOpen(i), cx, 0, cw, false, 0.0f, 0, al) + 4;
        }
        this.guideMaxScroll = Math.max(0, total - (bodyBot - bodyTop));
        if (this.guideScroll > this.guideMaxScroll) {
            this.guideScroll = this.guideMaxScroll;
        }
        float sc = this.a.to("gscroll", this.guideScroll, 22.0f);
        int off = Math.round(sc);
        boolean inBody = UiKit.in(mx, my, dx0, bodyTop, dw, bodyBot - bodyTop);
        ScaledResolution sr = new ScaledResolution(this.mc);
        int f = sr.getScaleFactor();
        GL11.glEnable((int)3089);
        GL11.glScissor((int)(dx0 * f), (int)(this.mc.displayHeight - bodyBot * f), (int)(dw * f), (int)((bodyBot - bodyTop) * f));
        int yy = bodyTop - off;
        if (yy + 58 > bodyTop) {
            ItemStack visualHover = GuideVisuals.draw(this.guideSel, this.mc, this.fontRenderer, this.itemRender, dx0 + 5, yy, dw - 10, inBody ? mx : -999, inBody ? my : -999, this.a.time());
            if (visualHover != null) {
                this.hoverItem = visualHover;
            }
            GlStateManager.enableBlend();
        }
        yy += 63;
        for (int i = 0; i < secs.size(); ++i) {
            boolean open = this.guideOpen(i);
            int ch2 = this.card(secs.get(i), open, cx, yy, cw, false, 0.0f, 0, al);
            if (yy + ch2 > bodyTop && yy < bodyBot) {
                boolean hov = inBody && UiKit.in(mx, my, cx, yy, cw, 14);
                this.card(secs.get(i), open, cx, yy, cw, true, hov ? 1.0f : 0.0f, GuideVisuals.accentFor(this.guideSel), al);
                int ht = Math.max(yy, bodyTop);
                int hb = Math.min(yy + 14, bodyBot);
                if (hb > ht) {
                    this.guideHeads.add(new int[]{cx, ht, cw, hb - ht, i});
                }
            }
            yy += ch2 + 4;
        }
        GL11.glDisable((int)3089);
        if (off > 0) {
            for (k = 0; k < 6; ++k) {
                UiKit.rect(dx0 + 1, bodyTop + k, dx0 + dw - 1, bodyTop + k + 1, 192 - k * 32 << 24 | 0xE0C0A);
            }
        }
        if (this.guideScroll < this.guideMaxScroll) {
            for (k = 0; k < 6; ++k) {
                UiKit.rect(dx0 + 1, bodyBot - k - 1, dx0 + dw - 1, bodyBot - k, 192 - k * 32 << 24 | 0xE0C0A);
            }
        }
        if (this.guideMaxScroll > 0) {
            int trackH = bodyBot - bodyTop;
            int barH = Math.max(14, trackH * trackH / Math.max(1, total));
            int barY = bodyTop + Math.round((float)(trackH - barH) * (sc / (float)this.guideMaxScroll));
            UiKit.rect(dx0 + dw - 4, bodyTop, dx0 + dw - 2, bodyBot, 0x30FFFFFF);
            UiKit.rect(dx0 + dw - 4, barY, dx0 + dw - 2, barY + barH, -865678081);
        }
    }

    private boolean guideOpen(int i) {
        return i == 0 != GUIDE_FLIPPED.contains(this.guideSel + ":" + i);
    }

    private int card(GuideBook.Section s, boolean open, int x, int y, int w, boolean draw, float hover, int accent, int al) {
        int h = 14;
        if (!open) {
            h += 11;
        } else {
            h += 3;
            for (String line : s.lines) {
                h += this.row(line, x, y + h, w, false, al) + 1;
            }
            h += 2;
        }
        if (!draw) {
            return h;
        }
        UiKit.rect(x, y, x + w, y + h, -1072556000);
        UiKit.rect(x, y, x + w, y + 14, UiKit.blend(-535157710, -265931706, hover));
        UiKit.rect(x, y, x + 2, y + h, accent | 0xFF000000);
        String title = s.title.isEmpty() ? "Notes" : s.title;
        String mark = open ? "-" : "+";
        int mw = this.fontRenderer.getStringWidth(mark);
        String count = open ? "" : "\u00a78" + s.lines.size() + " ";
        int cwid = this.fontRenderer.getStringWidth(count);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "\u00a7l", title, w - 14 - mw - cwid), x + 6, y + 3, al | 0xF0C860);
        this.fontRenderer.drawString(count, x + w - 6 - mw - cwid, y + 3, al | 0x808080);
        this.fontRenderer.drawStringWithShadow(mark, x + w - 4 - mw, y + 3, al | (open ? 0x66CCFF : 0xFFFFFF));
        if (!open) {
            String first = s.lines.isEmpty() ? "" : TextFormatting.getTextWithoutFormattingCodes((String)s.lines.get(0));
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", first == null ? "" : first, w - 12), x + 6, y + 15, al | 0x8A8478);
            return h;
        }
        int ry = y + 17;
        for (String line : s.lines) {
            ry += this.row(line, x, ry, w, true, al) + 1;
        }
        return h;
    }

    private int row(String line, int x, int y, int w, boolean draw, int al) {
        Matcher m = KEY_ROW.matcher(line);
        if (m.matches()) {
            String key = m.group(2).trim();
            int chipW = Math.min(this.fontRenderer.getStringWidth(key) + 6, (int)((float)w * 0.45f));
            List t = this.fontRenderer.listFormattedStringToWidth("\u00a7f" + m.group(3), w - chipW - 14);
            int h = Math.max(10, t.size() * 9 + 1);
            if (draw) {
                UiKit.rect(x + 5, y, x + 5 + chipW, y + 10, -14274500);
                UiKit.rect(x + 5, y + 10, x + 5 + chipW, y + 11, 0x60000000);
                this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, m.group(1), key, chipW - 4), x + 8, y + 1, al | 0xFFFFFF);
                for (int i = 0; i < t.size(); ++i) {
                    this.fontRenderer.drawString((String)t.get(i), x + 10 + chipW, y + 1 + i * 9, al | 0xD8D2C4);
                }
            }
            return h;
        }
        m = REACT_ROW.matcher(line);
        if (m.matches()) {
            String res = m.group(2).trim();
            int rw = this.fontRenderer.getStringWidth(res) + 6;
            if (draw) {
                this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", m.group(1), w - rw - 14), x + 6, y + 1, al | 0xFFFFFF);
                UiKit.rect(x + w - 4 - rw, y, x + w - 4, y + 10, -12963816);
                this.fontRenderer.drawString("\u00a7e" + res, x + w - 1 - rw, y + 1, al | 0xFFFFFF);
            }
            return 11;
        }
        int indent = 6;
        String text = line;
        int kind = 0;
        m = NUM_ROW.matcher(line);
        if (m.matches()) {
            kind = 2;
            indent = 18;
            text = m.group(2);
        } else if (line.startsWith("\u00a7a+ ")) {
            kind = 1;
            indent = 13;
            text = line.substring(4);
        }
        List t = this.fontRenderer.listFormattedStringToWidth(text, w - indent - 6);
        int h = t.size() * 9 + 1;
        if (draw) {
            if (kind == 1) {
                UiKit.rect(x + 7, y + 3, x + 10, y + 6, -10040218);
            } else if (kind == 2) {
                UiKit.rect(x + 5, y, x + 15, y + 10, -13739468);
                String n = m.group(1);
                this.fontRenderer.drawString(n, x + 10 - this.fontRenderer.getStringWidth(n) / 2, y + 1, al | 0xFFFFFF);
            }
            for (int i = 0; i < t.size(); ++i) {
                this.fontRenderer.drawString((String)t.get(i), x + indent, y + 1 + i * 9, al | 0xD8D2C4);
            }
        }
        return h;
    }

    static /* synthetic */ String[] access$002(String[] x0) {
        parts = x0;
        return x0;
    }

    static {
        defs = new LinkedHashMap<String, QuestDefs.Quest>();
        prog = new HashMap<String, int[]>();
        claimed = new HashSet<String>();
        tracked = new ArrayList<String>();
        parts = new String[0];
        lastSel = "";
        GUIDE_TAB = QuestDefs.TABS.length;
        TOTAL_TABS = GUIDE_TAB + 1;
        TAB_ICON = new ItemStack[]{new ItemStack(Items.BOOK), new ItemStack(Items.ENCHANTED_BOOK), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.FILLED_MAP), new ItemStack(Items.CLOCK), new ItemStack(Items.WRITABLE_BOOK)};
        TAB_SHORT = new String[]{"Story", "Trials", "Mastery", "Hunts", "Explore", "Daily", "Guide"};
        STACKS = new HashMap<String, ItemStack>();
        GLYPH = new String[]{"-", ">", "*", "+"};
        GLYPH_C = new int[]{5918784, 16765008, 0x8CFF8C, 6068828};
        STATE = new String[]{"Locked", "In progress", "Ready to claim", "Claimed"};
        KEY_ROW = Pattern.compile("^(\u00a7[0-9a-f])([^\u00a7]{1,36}?) \u00a7f->? (.*)$");
        REACT_ROW = Pattern.compile("^(.*) \u00a7e-> ([^\u00a7]+)$");
        NUM_ROW = Pattern.compile("^\u00a7a(\\d+)\\. (.*)$");
        GUIDE_FLIPPED = new HashSet<String>();
    }

    static class Toast
    implements IToast {
        private final String title;
        private long first = -1L;

        Toast(String title) {
            this.title = title;
        }

        public IToast.Visibility draw(GuiToast gui, long delta) {
            if (this.first < 0L) {
                this.first = delta;
            }
            gui.getMinecraft().getTextureManager().bindTexture(TEXTURE_TOASTS);
            GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f);
            gui.drawTexturedModalRect(0, 0, 0, 32, 160, 32);
            gui.getMinecraft().fontRenderer.drawString("Quest ready to claim", 30, 7, 16765008);
            gui.getMinecraft().fontRenderer.drawString(UiKit.fit(gui.getMinecraft().fontRenderer, "", this.title, 125), 30, 18, 0xFFFFFF);
            RenderHelper.enableGUIStandardItemLighting();
            gui.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(null, new ItemStack(Items.WRITABLE_BOOK), 8, 8);
            RenderHelper.disableStandardItemLighting();
            return delta - this.first < 5000L ? IToast.Visibility.SHOW : IToast.Visibility.HIDE;
        }
    }

    public static class Client {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.phase != TickEvent.Phase.END) {
                return;
            }
            if (mc.world == null) {
                if (!(prog.isEmpty() && claimed.isEmpty() && tracked.isEmpty() && pouch == 0)) {
                    prog.clear();
                    claimed.clear();
                    tracked.clear();
                    pouch = 0;
                    GuiJournal.access$002(new String[0]);
                    lastTab = 0;
                    lastSel = "";
                }
                return;
            }
            if (key == null || mc.player == null) {
                return;
            }
            while (key.isPressed()) {
                if (mc.currentScreen != null) continue;
                mc.displayGuiScreen(on && lastTab != GUIDE_TAB ? new GuiJournal(lastTab) : (on ? new GuiJournal(0) : new GuiGuideBook(null)));
            }
        }

        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Post e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || !on || tracked.isEmpty() || mc.gameSettings.hideGUI || mc.gameSettings.showDebugInfo || mc.currentScreen != null) {
                return;
            }
            ScaledResolution sr = e.getResolution();
            int w = 150;
            int x = sr.getScaledWidth() - w - 4;
            int y = sr.getScaledHeight() / 2 - 40;
            for (String id : tracked) {
                QuestDefs.Quest q = defs.get(id);
                if (q == null || claimed.contains(id)) continue;
                int lines = GuiJournal.complete(q) ? 1 : q.goals.size();
                Gui.drawRect((int)(x - 3), (int)(y - 2), (int)(x + w), (int)(y + 10 + lines * 10), (int)-2146429664);
                Gui.drawRect((int)(x - 3), (int)(y - 2), (int)(x - 1), (int)(y + 10 + lines * 10), (int)(GuiJournal.complete(q) ? -11745180 : -2052032));
                mc.fontRenderer.drawStringWithShadow(UiKit.fit(mc.fontRenderer, "", q.title, w - 4), x, y, 16765008);
                y += 10;
                if (GuiJournal.complete(q)) {
                    mc.fontRenderer.drawStringWithShadow("Ready to claim (" + key.getDisplayName() + ")", x + 4, y, 0x55FF55);
                    y += 10;
                } else {
                    int[] p = prog.get(id);
                    for (int i = 0; i < q.goals.size(); ++i) {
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
}

