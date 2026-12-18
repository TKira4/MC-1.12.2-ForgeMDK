/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Keyboard
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.FxMesh;
import com.imba.undyingarcana.GuideBook;
import com.imba.undyingarcana.GuideVisuals;
import com.imba.undyingarcana.Quests;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

@SideOnly(value=Side.CLIENT)
public class GuiGuideBook
extends GuiScreen {
    private static final ResourceLocation PAPER = new ResourceLocation("undyingarcana", "textures/gui/book_paper.png");
    private static final ResourceLocation LEATHER = new ResourceLocation("undyingarcana", "textures/gui/book_leather.png");
    private static final int INK = 3877402;
    private static final int FADED = 8021584;
    private static final int PAPER_TINT = 15325358;
    private static final int GOLD = -3562934;
    private static final int PAD = 13;
    private static final int TOP = 17;
    private static final int BOTTOM = 17;
    private static final int VISUAL_W = 236;
    private static final float TURN_SEC = 0.45f;
    private static int lastSpread;
    private final GuiScreen parent;
    private final UiKit.Anim a = new UiKit.Anim();
    private int bx;
    private int by;
    private int bw;
    private int bh;
    private int pw;
    private int ph;
    private int lpx;
    private int rpx;
    private int py;
    private int cw;
    private int tabStep;
    private int tabH;
    private int perSide;
    private static final int K_TITLE = 0;
    private static final int K_CONTENTS = 1;
    private static final int K_TEXT = 2;
    private static final int K_FILLER = 3;
    private static final int K_END = 4;
    private static final int I_OPENER = 0;
    private static final int I_PLATE = 1;
    private static final int I_HEADER = 2;
    private static final int I_LINE = 3;
    private static final int I_TIP = 4;
    private static final int I_CRAFT = 5;
    private static final int I_GRID = 6;
    private static final int ICON_W = 11;
    private static final int CRAFT_H = 25;
    private static final int GRID_H = 62;
    private final List<Page> pages = new ArrayList<Page>();
    private int[] chapterStart = new int[0];
    private int spread = -1;
    private boolean turning;
    private int turnFrom;
    private int turnTo;
    private long turnStart;
    private ItemStack hoverStack;
    private List<String> hoverText;
    private final int openChapter;
    private Page cur;
    private int curY;
    private int avail;
    private static final Pattern TOKEN;
    private final Map<String, ItemStack> stacks = new HashMap<String, ItemStack>();
    private float[] outs = new float[0];
    private int hoverTab = -1;
    private boolean recording;
    private final List<int[]> hitBoxes = new ArrayList<int[]>();
    private final List<ItemStack> hitStacks = new ArrayList<ItemStack>();

    public GuiGuideBook(GuiScreen parent) {
        this(parent, -1);
    }

    public GuiGuideBook(GuiScreen parent, int chapter) {
        this.parent = parent;
        this.openChapter = chapter;
    }

    private GuideBook.Chapter[] chapters() {
        return GuideBook.CHAPTERS;
    }

    private int spreads() {
        return (this.pages.size() + 1) / 2;
    }

    public void initGui() {
        Keyboard.enableRepeatEvents((boolean)true);
        int tabOut = 32;
        this.bw = Math.max(300, Math.min(480, this.width - 2 * (tabOut + 6)));
        this.bh = Math.max(182, Math.min(294, this.height - 42));
        this.bh = Math.min(this.bh, Math.round((float)this.bw * 0.7f));
        this.bx = (this.width - this.bw) / 2;
        this.by = HubNav.panelY(this.height, this.bh);
        int m = 9;
        this.pw = (this.bw - 2 * m) / 2;
        this.ph = this.bh - 2 * m;
        this.lpx = this.bx + m;
        this.rpx = this.lpx + this.pw;
        this.py = this.by + m;
        this.cw = this.pw - 26;
        int n = this.chapters().length + 1;
        this.perSide = (n + 1) / 2;
        this.tabStep = Math.max(14, Math.min(30, (this.bh - 16) / this.perSide));
        this.tabH = this.tabStep - 3;
        this.paginate();
        int target = this.spread >= 0 ? this.spread : (this.openChapter >= 0 && this.openChapter < this.chapterStart.length ? this.chapterStart[this.openChapter] / 2 : lastSpread);
        this.spread = Math.max(0, Math.min(this.spreads() - 1, target));
        this.turning = false;
    }

    public void onGuiClosed() {
        Keyboard.enableRepeatEvents((boolean)false);
        lastSpread = this.turning ? this.turnTo : this.spread;
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    private void paginate() {
        this.pages.clear();
        this.avail = this.ph - 17 - 17;
        GuideBook.Chapter[] ch = this.chapters();
        this.chapterStart = new int[ch.length];
        this.pages.add(new Page(0, -1));
        this.pages.add(new Page(1, -1));
        for (int i = 0; i < ch.length; ++i) {
            if (this.pages.size() % 2 == 1) {
                this.pages.add(new Page(3, i - 1));
            }
            this.chapterStart[i] = this.pages.size();
            this.cur = new Page(2, i);
            this.pages.add(this.cur);
            this.curY = 0;
            this.layoutChapter(ch[i], i);
        }
        if (this.pages.size() % 2 == 1) {
            this.pages.add(new Page(4, ch.length - 1));
        }
    }

    private void newPage() {
        this.cur = new Page(2, this.cur.chapter);
        this.pages.add(this.cur);
        this.curY = 0;
    }

    private void place(Item it, int keepWithNext) {
        if (this.curY > 0 && this.curY + it.h + keepWithNext > this.avail) {
            this.newPage();
        }
        it.y = this.curY;
        this.cur.items.add(it);
        this.curY += it.h;
    }

    private List<String> wrap(String s, int w) {
        w = Math.max(20, w);
        ArrayList<String> out = new ArrayList<String>();
        StringBuilder line = new StringBuilder();
        boolean started = false;
        for (String word : s.split(" ", -1)) {
            if (!started) {
                line.append(word);
                started = true;
                continue;
            }
            if (this.inkWidth(line + " " + word) <= w) {
                line.append(' ').append(word);
                continue;
            }
            String done = line.toString();
            out.add(done);
            line = new StringBuilder(GuiGuideBook.formatOf(done)).append(word);
        }
        out.add(line.toString());
        return out;
    }

    private static String formatOf(String t) {
        String f = "";
        int i = t.indexOf(167);
        while (i >= 0 && i < t.length() - 1) {
            char c = Character.toLowerCase(t.charAt(i + 1));
            if ("0123456789abcdef".indexOf(c) >= 0) {
                f = "\u00a7" + c;
            } else if ("klmnor".indexOf(c) >= 0) {
                f = f + "\u00a7" + c;
            }
            i = t.indexOf(167, i + 1);
        }
        return f;
    }

    private int inkWidth(String s) {
        int w = 0;
        StringBuilder plain = new StringBuilder();
        for (int i = 0; i < s.length(); ++i) {
            int e;
            char c = s.charAt(i);
            int n = e = c == '{' ? s.indexOf(125, i) : -1;
            if (e > i) {
                w += 11;
                i = e;
                continue;
            }
            plain.append(c);
        }
        return w + this.fontRenderer.getStringWidth(plain.toString());
    }

    private static List<String> tokens(String s) {
        ArrayList<String> l = new ArrayList<String>();
        Matcher m = TOKEN.matcher(s);
        while (m.find()) {
            l.add(m.group(1));
        }
        return l;
    }

    private ItemStack stack(String spec) {
        return this.stacks.computeIfAbsent(spec, k -> {
            String t = k.startsWith("ua:") ? "undyingarcana:" + k.substring(3) : k;
            try {
                ItemStack st = Quests.parseStack(t);
                return st.isEmpty() ? new ItemStack(Blocks.BARRIER) : st;
            }
            catch (RuntimeException e) {
                return new ItemStack(Blocks.BARRIER);
            }
        });
    }

    private static int recipeAfter(String[] lines, int i) {
        for (int j = i + 1; j < lines.length; ++j) {
            if (lines[j].isEmpty()) continue;
            return lines[j].startsWith("CRAFT:") ? 25 : (lines[j].startsWith("GRID:") ? 62 : 0);
        }
        return 0;
    }

    private void layoutChapter(GuideBook.Chapter c, int idx) {
        Item op = new Item();
        op.type = 0;
        op.title = this.wrap("\u00a7l" + c.title, Math.round((float)(this.cw - 42) / 1.3f));
        op.sub = this.wrap("\u00a7o" + c.subtitle, this.cw - 42);
        int textH = op.title.size() * 12 + 3 + op.sub.size() * 10;
        op.h = Math.max(36, textH) + 12;
        this.place(op, 0);
        if (c.visual >= 0) {
            Item pl = new Item();
            pl.type = 1;
            pl.h = this.plateH() + 12;
            this.place(pl, 0);
        }
        boolean gap = false;
        for (int li = 0; li < c.lines.length; ++li) {
            String raw = c.lines[li];
            if (raw.isEmpty()) {
                gap = true;
                continue;
            }
            int g = gap && this.curY > 0 ? 4 : 0;
            gap = false;
            if (raw.startsWith("\u00a76\u00a7l")) {
                Item h = new Item();
                h.type = 2;
                h.text = raw.substring(4);
                h.h = (this.curY > 0 ? 6 : 0) + 15;
                this.place(h, 22);
                continue;
            }
            if (raw.startsWith("CRAFT:")) {
                String body = raw.substring(6);
                int arrow = body.indexOf(62);
                Item r = new Item();
                r.type = 5;
                r.slots = GuiGuideBook.tokens(arrow >= 0 ? body.substring(0, arrow) : body);
                List<String> res = arrow >= 0 ? GuiGuideBook.tokens(body.substring(arrow + 1)) : new ArrayList<String>();
                r.text = res.isEmpty() ? null : (String)res.get(0);
                r.h = 25;
                this.place(r, 0);
                continue;
            }
            if (raw.startsWith("GRID:")) {
                String[] parts = raw.substring(5).trim().split(" +");
                String[] rows = parts[0].split("/");
                HashMap<Character, String> key = new HashMap<Character, String>();
                String result = null;
                boolean after = false;
                for (int k = 1; k < parts.length; ++k) {
                    List<String> tk;
                    String q = parts[k];
                    if (q.startsWith(">")) {
                        after = true;
                        q = q.substring(1);
                    }
                    if ((tk = GuiGuideBook.tokens(q)).isEmpty()) continue;
                    if (after) {
                        result = tk.get(0);
                        continue;
                    }
                    if (q.length() <= 2 || q.charAt(1) != '=') continue;
                    key.put(Character.valueOf(q.charAt(0)), tk.get(0));
                }
                Item r = new Item();
                r.type = 6;
                r.slots = new ArrayList<String>();
                for (int k = 0; k < 9; ++k) {
                    String row = k / 3 < rows.length ? rows[k / 3] : "";
                    r.slots.add(k % 3 < row.length() ? (String)key.get(Character.valueOf(row.charAt(k % 3))) : null);
                }
                r.text = result;
                r.h = 62;
                this.place(r, 0);
                continue;
            }
            if (raw.startsWith("TIP: ") || raw.startsWith("TIP:")) {
                String body = raw.substring(raw.indexOf(58) + 1).trim();
                List<String> ls = this.wrap("\u00a7lTip:\u00a7r " + body, this.cw - 12);
                int total = ls.size() * 10 + 8 + g;
                if (this.curY > 0 && this.curY + total > this.avail && total <= this.avail) {
                    this.newPage();
                }
                this.curY += this.curY > 0 ? Math.max(g, 2) : 0;
                for (int i = 0; i < ls.size(); ++i) {
                    Item t = new Item();
                    t.type = 4;
                    t.text = ls.get(i);
                    t.first = i == 0;
                    t.last = i == ls.size() - 1;
                    t.h = 10 + (t.first ? 4 : 0) + (t.last ? 6 : 0);
                    if (!t.first && this.curY + t.h > this.avail) {
                        this.newPage();
                        t.first = true;
                        t.h += 4;
                    }
                    this.place(t, 0);
                }
                continue;
            }
            boolean bullet = raw.startsWith("- ");
            String body = bullet ? raw.substring(2) : raw;
            int indent = bullet ? 9 : 0;
            List<String> ls = this.wrap(body, this.cw - indent);
            this.curY += g;
            for (int i = 0; i < ls.size(); ++i) {
                Item l = new Item();
                l.type = 3;
                l.text = ls.get(i);
                l.indent = indent;
                l.bullet = bullet && i == 0;
                l.h = bullet && i == ls.size() - 1 ? 11 : 10;
                this.place(l, i == ls.size() - 1 ? GuiGuideBook.recipeAfter(c.lines, li) : 0);
            }
        }
    }

    private float plateScale() {
        return Math.min(1.0f, (float)this.cw / 236.0f);
    }

    private int plateH() {
        return Math.round(58.0f * this.plateScale());
    }

    private void turnTo(int target) {
        target = Math.max(0, Math.min(this.spreads() - 1, target));
        if (this.turning) {
            this.spread = this.turnTo;
            this.turning = false;
        }
        if (target == this.spread) {
            return;
        }
        this.turnFrom = this.spread;
        this.turnTo = target;
        this.turning = true;
        this.turnStart = System.nanoTime();
        this.spread = target;
        this.sound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1.5f + (float)Math.random() * 0.2f, 0.8f);
        this.sound(SoundEvents.ENTITY_ENDERDRAGON_FLAP, 2.0f, 0.12f);
    }

    private void sound(SoundEvent e, float pitch, float vol) {
        this.mc.getSoundHandler().playSound(new PositionedSoundRecord(e.getSoundName(), SoundCategory.MASTER, vol, pitch, false, 0, ISound.AttenuationType.NONE, 0.0f, 0.0f, 0.0f));
    }

    private float turnT() {
        if (!this.turning) {
            return 1.0f;
        }
        float t = (float)(System.nanoTime() - this.turnStart) / 1.0E9f / 0.45f;
        if (t >= 1.0f) {
            this.turning = false;
            return 1.0f;
        }
        return t;
    }

    private int chapterOf(int s) {
        for (int k = 0; k < 2; ++k) {
            int i = 2 * s + k;
            if (i >= this.pages.size() || this.pages.get((int)i).kind != 2) continue;
            return this.pages.get((int)i).chapter;
        }
        return s == 0 ? -1 : (2 * s < this.pages.size() ? this.pages.get((int)(2 * s)).chapter : -1);
    }

    protected void keyTyped(char c, int code) throws IOException {
        if (code == 1) {
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        if (code == 205 || code == 32 || code == 209) {
            this.turnTo((this.turning ? this.turnTo : this.spread) + 1);
        } else if (code == 203 || code == 30 || code == 201) {
            this.turnTo((this.turning ? this.turnTo : this.spread) - 1);
        } else if (code == 199) {
            this.turnTo(0);
        } else if (code == 207) {
            this.turnTo(this.spreads() - 1);
        } else if (code == this.mc.gameSettings.keyBindInventory.getKeyCode()) {
            this.mc.displayGuiScreen(this.parent);
        }
    }

    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            this.turnTo((this.turning ? this.turnTo : this.spread) + (d > 0 ? -1 : 1));
        }
    }

    protected void mouseClicked(int mx, int my, int button) throws IOException {
        int r;
        super.mouseClicked(mx, my, button);
        if (button != 0) {
            return;
        }
        if (HubNav.click(this.mc, this, HubNav.GUIDE, this.bx, this.by, this.bw, mx, my)) {
            return;
        }
        if (this.a.openT(0.28f) < 1.0f) {
            return;
        }
        int t = this.tabAt(mx, my);
        if (t >= 0) {
            this.turnTo(t == 0 ? 0 : this.chapterStart[t - 1] / 2);
            return;
        }
        if (this.cornerNext(mx, my)) {
            this.turnTo(this.spread + 1);
            return;
        }
        if (this.cornerPrev(mx, my)) {
            this.turnTo(this.spread - 1);
            return;
        }
        if (!this.turning && this.spread == 0 && (r = this.contentsRow(mx, my)) >= 0) {
            this.turnTo(this.chapterStart[r] / 2);
        }
    }

    private boolean cornerNext(int mx, int my) {
        return this.spread < this.spreads() - 1 && UiKit.in(mx, my, this.rpx + this.pw - 44, this.py + this.ph - 30, 48, 34);
    }

    private boolean cornerPrev(int mx, int my) {
        return this.spread > 0 && UiKit.in(mx, my, this.lpx - 4, this.py + this.ph - 30, 48, 34);
    }

    private int tabY(int slot) {
        int used = this.perSide * this.tabStep;
        return this.by + (this.bh - used) / 2 + slot * this.tabStep + 1;
    }

    private boolean tabRight(int i) {
        return i >= this.perSide;
    }

    private int tabColor(int i) {
        return i == 0 ? 8016432 : this.chapters()[i - 1].color;
    }

    private ItemStack tabIcon(int i) {
        return i == 0 ? new ItemStack(Items.WRITABLE_BOOK) : this.chapters()[i - 1].icon;
    }

    private void updateTabs() {
        int n = this.chapters().length + 1;
        if (this.outs.length != n) {
            this.outs = new float[n];
        }
        int act = this.chapterOf(this.turning ? this.turnTo : this.spread);
        for (int i = 0; i < n; ++i) {
            boolean active = (i == 0 ? -1 : i - 1) == act;
            this.outs[i] = 24.0f + this.a.to("tab" + i, active ? 7.0f : 0.0f, 14.0f) + this.a.to("tabh" + i, this.hoverTab == i ? 5.0f : 0.0f, 18.0f);
        }
    }

    private float tabOut(int i) {
        return i < this.outs.length ? this.outs[i] : 24.0f;
    }

    private int tabAt(int mx, int my) {
        int n = this.chapters().length + 1;
        for (int i = 0; i < n; ++i) {
            boolean right = this.tabRight(i);
            int y = this.tabY(right ? i - this.perSide : i);
            int out = Math.round(this.tabOut(i));
            if (!(right ? UiKit.in(mx, my, this.bx + this.bw, y, out, this.tabH) : UiKit.in(mx, my, this.bx - out, y, out, this.tabH))) continue;
            return i;
        }
        return -1;
    }

    private void drawTabs(int mx, int my) {
        int n = this.chapters().length + 1;
        for (int i = 0; i < n; ++i) {
            boolean right = this.tabRight(i);
            int y = this.tabY(right ? i - this.perSide : i);
            float out = this.tabOut(i);
            int col = 0xFF000000 | this.tabColor(i);
            int dark = UiKit.blend(col, -16777216, 0.45f);
            int light = UiKit.blend(col, -1, 0.35f);
            float inner = right ? (float)(this.bx + this.bw - 8) : (float)(this.bx + 8);
            float tip = right ? (float)(this.bx + this.bw) + out : (float)this.bx - out;
            float notch = right ? tip - 5.0f : tip + 5.0f;
            float x0 = Math.min(inner, notch);
            float x1 = Math.max(inner, notch);
            UiKit.rect(Math.round(x0) - 1, y - 1, Math.round(x1) + 1, y + this.tabH + 1, dark);
            UiKit.rect(Math.round(x0), y, Math.round(x1), y + this.tabH, col);
            UiKit.rect(Math.round(x0), y, Math.round(x1), y + 1, light);
            UiKit.rect(Math.round(x0), y + this.tabH - 2, Math.round(x1), y + this.tabH, dark);
            float mid = (float)y + (float)this.tabH / 2.0f;
            UiKit.poly(new float[]{notch, tip, notch}, new float[]{y, y, mid}, col);
            UiKit.poly(new float[]{notch, notch, tip}, new float[]{mid, y + this.tabH, y + this.tabH}, col);
            for (int k = 0; k < (int)(x1 - x0) - 4; k += 4) {
                UiKit.rect(Math.round(x0) + 2 + k, y + 2, Math.round(x0) + 4 + k, y + 3, UiKit.blend(col, -1, 0.2f) & 0x90FFFFFF);
            }
            int ix = Math.round(right ? tip - 6.0f - 17.0f : tip + 6.0f);
            if (this.tabH >= 18) {
                UiKit.item(this.itemRender, this.tabIcon(i), ix, y + (this.tabH - 16) / 2);
                continue;
            }
            GlStateManager.pushMatrix();
            float s = (float)(this.tabH - 2) / 16.0f;
            GlStateManager.translate((float)(ix + 2), (float)(y + 1), (float)0.0f);
            GlStateManager.scale((float)s, (float)s, (float)1.0f);
            UiKit.item(this.itemRender, this.tabIcon(i), 0, 0);
            GlStateManager.popMatrix();
        }
    }

    public void drawScreen(int mx, int my, float partialTicks) {
        int right;
        int left;
        boolean forward;
        this.a.frame();
        this.drawDefaultBackground();
        this.hoverStack = null;
        this.hoverText = null;
        this.hitBoxes.clear();
        this.hitStacks.clear();
        boolean live = this.a.openT(0.28f) >= 1.0f;
        this.updateTabs();
        this.hoverTab = live ? this.tabAt(mx, my) : -1;
        UiKit.beginOpen(this.a, this.width / 2, this.height / 2);
        HubNav.draw(this.fontRenderer, this.a, HubNav.GUIDE, this.bx, this.by, this.bw, mx, my);
        this.drawTabs(mx, my);
        GlStateManager.clear((int)256);
        this.drawCover();
        float t = this.turnT();
        boolean animating = this.turning;
        boolean bl = forward = this.turnTo > this.turnFrom;
        if (!animating) {
            left = 2 * this.spread;
            right = left + 1;
        } else if (forward) {
            left = 2 * this.turnFrom;
            right = 2 * this.turnTo + 1;
        } else {
            left = 2 * this.turnTo;
            right = 2 * this.turnFrom + 1;
        }
        boolean pageLive = live && !animating && this.hoverTab < 0;
        this.drawPage(left, this.lpx, mx, my, pageLive);
        this.drawPage(right, this.rpx, mx, my, pageLive);
        if (pageLive && this.hoverStack == null) {
            for (int i = 0; i < this.hitBoxes.size(); ++i) {
                int[] b = this.hitBoxes.get(i);
                if (!UiKit.in(mx, my, b[0], b[1], b[2], b[3])) continue;
                this.hoverStack = this.hitStacks.get(i);
                break;
            }
        }
        this.drawGutter();
        if (animating) {
            this.drawTurn(t, forward);
        } else {
            this.drawCorners(mx, my, live);
        }
        UiKit.endOpen();
        if (this.hoverTab >= 0) {
            this.hoverText = this.hoverTab == 0 ? Arrays.asList("\u00a76Contents", "\u00a77Back to the first pages") : Arrays.asList("\u00a76" + this.chapters()[this.hoverTab - 1].title, "\u00a77" + this.chapters()[this.hoverTab - 1].subtitle);
        }
        super.drawScreen(mx, my, partialTicks);
        if (this.hoverStack != null) {
            this.renderToolTip(this.hoverStack, mx, my);
        } else if (this.hoverText != null) {
            this.drawHoveringText(this.hoverText, mx, my);
        }
    }

    private void drawCover() {
        int[][] corners;
        UiKit.rect(this.bx + 3, this.by + 5, this.bx + this.bw + 5, this.by + this.bh + 7, 0x50000000);
        UiKit.rect(this.bx + 1, this.by + 2, this.bx + this.bw + 2, this.by + this.bh + 3, 0x60000000);
        this.mc.getTextureManager().bindTexture(LEATHER);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        GlStateManager.enableBlend();
        Gui.drawScaledCustomSizeModalRect((int)this.bx, (int)this.by, (float)0.0f, (float)0.0f, (int)128, (int)128, (int)(this.bw / 2), (int)this.bh, (float)128.0f, (float)128.0f);
        Gui.drawScaledCustomSizeModalRect((int)(this.bx + this.bw / 2), (int)this.by, (float)128.0f, (float)0.0f, (int)-128, (int)128, (int)(this.bw - this.bw / 2), (int)this.bh, (float)128.0f, (float)128.0f);
        GuiGuideBook.frame(this.bx, this.by, this.bw, this.bh, -14938872);
        GuiGuideBook.frame(this.bx + 3, this.by + 3, this.bw - 6, this.bh - 6, -1328962998);
        GuiGuideBook.frame(this.bx + 5, this.by + 5, this.bw - 10, this.bh - 10, 1355391562);
        for (int[] c : corners = new int[][]{{this.bx + 1, this.by + 1}, {this.bx + this.bw - 9, this.by + 1}, {this.bx + 1, this.by + this.bh - 9}, {this.bx + this.bw - 9, this.by + this.bh - 9}}) {
            UiKit.rect(c[0], c[1], c[0] + 8, c[1] + 8, -7706070);
            UiKit.rect(c[0] + 1, c[1] + 1, c[0] + 7, c[1] + 7, -2509734);
            UiKit.rect(c[0] + 3, c[1] + 3, c[0] + 5, c[1] + 5, -7706070);
        }
        UiKit.rect(this.rpx - 3, this.by, this.rpx + 3, this.by + this.bh, 0x50000000);
        for (int i = 3; i >= 1; --i) {
            int shade = i % 2 == 0 ? -3295867 : -1913444;
            UiKit.rect(this.lpx - i, this.py + i, this.rpx, this.py + this.ph + i, shade);
            UiKit.rect(this.rpx, this.py + i, this.rpx + this.pw + i, this.py + this.ph + i, shade);
        }
    }

    private static void frame(int x, int y, int w, int h, int c) {
        UiKit.rect(x, y, x + w, y + 1, c);
        UiKit.rect(x, y + h - 1, x + w, y + h, c);
        UiKit.rect(x, y + 1, x + 1, y + h - 1, c);
        UiKit.rect(x + w - 1, y + 1, x + w, y + h - 1, c);
    }

    private void drawGutter() {
        GuiGuideBook.hgrad(this.rpx - 26, this.py, this.rpx, this.py + this.ph, 3810320, 1782195216);
        GuiGuideBook.hgrad(this.rpx, this.py, this.rpx + 22, this.py + this.ph, 1782195216, 3810320);
        UiKit.rect(this.rpx - 1, this.py, this.rpx + 1, this.py + this.ph, -2143673328);
    }

    private void paper(int x, boolean left) {
        this.mc.getTextureManager().bindTexture(PAPER);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        GlStateManager.enableBlend();
        if (left) {
            Gui.drawScaledCustomSizeModalRect((int)x, (int)this.py, (float)256.0f, (float)0.0f, (int)-256, (int)256, (int)this.pw, (int)this.ph, (float)256.0f, (float)256.0f);
        } else {
            Gui.drawScaledCustomSizeModalRect((int)x, (int)this.py, (float)0.0f, (float)0.0f, (int)256, (int)256, (int)this.pw, (int)this.ph, (float)256.0f, (float)256.0f);
        }
    }

    private void drawTurn(float t, boolean forward) {
        boolean onRight;
        float e = t * t * (3.0f - 2.0f * t);
        float c = (float)Math.cos(Math.PI * (double)e);
        float k = Math.abs(c);
        boolean bl = onRight = forward == c > 0.0f;
        int pageIdx = forward ? (c > 0.0f ? 2 * this.turnFrom + 1 : 2 * this.turnTo) : (c > 0.0f ? 2 * this.turnFrom : 2 * this.turnTo + 1);
        int sheetW = Math.round((float)this.pw * k);
        int sw = Math.round(10.0f + 26.0f * (1.0f - k));
        int sa = Math.round(112.0f * (1.0f - k * 0.6f));
        if (onRight) {
            GuiGuideBook.hgrad(this.rpx + sheetW, this.py, this.rpx + sheetW + sw, this.py + this.ph, sa << 24 | 0x1A0E06, 1707526);
        } else {
            GuiGuideBook.hgrad(this.rpx - sheetW - sw, this.py, this.rpx - sheetW, this.py + this.ph, 1707526, sa << 24 | 0x1A0E06);
        }
        GlStateManager.clear((int)256);
        GlStateManager.pushMatrix();
        float lift = 1.0f + 0.035f * (1.0f - k);
        GlStateManager.translate((float)this.rpx, (float)((float)this.py + (float)this.ph / 2.0f), (float)0.0f);
        GlStateManager.scale((float)Math.max(0.001f, k), (float)lift, (float)1.0f);
        GlStateManager.translate((float)(-this.rpx), (float)(-((float)this.py + (float)this.ph / 2.0f)), (float)0.0f);
        this.drawPage(pageIdx, onRight ? this.rpx : this.lpx, -999, -999, false);
        GlStateManager.popMatrix();
        int dark = Math.round(144.0f * (1.0f - k));
        if (onRight) {
            GuiGuideBook.hgrad(this.rpx, Math.round((float)this.py - (float)this.ph * (lift - 1.0f) / 2.0f), this.rpx + sheetW, Math.round((float)(this.py + this.ph) + (float)this.ph * (lift - 1.0f) / 2.0f), dark << 24 | 0x2A1608, dark / 3 << 24 | 0x2A1608);
            UiKit.rect(this.rpx + sheetW - 1, this.py, this.rpx + sheetW, this.py + this.ph, 1627387096);
        } else {
            GuiGuideBook.hgrad(this.rpx - sheetW, Math.round((float)this.py - (float)this.ph * (lift - 1.0f) / 2.0f), this.rpx, Math.round((float)(this.py + this.ph) + (float)this.ph * (lift - 1.0f) / 2.0f), dark / 3 << 24 | 0x2A1608, dark << 24 | 0x2A1608);
            UiKit.rect(this.rpx - sheetW, this.py, this.rpx - sheetW + 1, this.py + this.ph, 1627387096);
        }
    }

    private void drawCorners(int mx, int my, boolean live) {
        int y2;
        int s;
        boolean nextOk = this.spread < this.spreads() - 1;
        boolean prevOk = this.spread > 0;
        float hn = this.a.to("cn", live && this.cornerNext(mx, my) ? 1.0f : 0.0f, 16.0f);
        float hp = this.a.to("cp", live && this.cornerPrev(mx, my) ? 1.0f : 0.0f, 16.0f);
        if (nextOk) {
            s = Math.round(9.0f + 9.0f * hn);
            int x2 = this.rpx + this.pw;
            y2 = this.py + this.ph;
            UiKit.poly(new float[]{x2 - s, x2, x2}, new float[]{y2, y2, y2 - s}, -8758730);
            UiKit.poly(new float[]{x2 - s, x2 - s, x2}, new float[]{y2, y2 - s, y2 - s}, UiKit.blend(-2572150, -991048, hn));
            UiKit.line(x2 - s, y2, x2, y2 - s, -2142226400);
            this.drawInk("\u00bb", x2 - s - 10 - Math.round(3.0f * hn), y2 - 12, UiKit.blend(-6651808, -10864102, hn) & 0xFFFFFF);
        }
        if (prevOk) {
            s = Math.round(9.0f + 9.0f * hp);
            int x1 = this.lpx;
            y2 = this.py + this.ph;
            UiKit.poly(new float[]{x1, x1, x1 + s}, new float[]{y2 - s, y2, y2}, -8758730);
            UiKit.poly(new float[]{x1, x1 + s, x1 + s}, new float[]{y2 - s, y2 - s, y2}, UiKit.blend(-2572150, -991048, hp));
            UiKit.line(x1, y2 - s, x1 + s, y2, -2142226400);
            this.drawInk("\u00ab", x1 + s + 4 + Math.round(3.0f * hp), y2 - 12, UiKit.blend(-6651808, -10864102, hp) & 0xFFFFFF);
        }
    }

    private void drawPage(int idx, int x, int mx, int my, boolean live) {
        boolean opener;
        boolean left = x == this.lpx;
        this.paper(x, left);
        if (idx < 0 || idx >= this.pages.size()) {
            return;
        }
        Page p = this.pages.get(idx);
        int tx = x + 13;
        switch (p.kind) {
            case 0: {
                this.drawTitlePage(x);
                return;
            }
            case 1: {
                this.drawContents(x, mx, my, live);
                return;
            }
            case 3: 
            case 4: {
                this.drawFiller(x, p);
                return;
            }
        }
        GuideBook.Chapter c = this.chapters()[p.chapter];
        int accent = 0xFF000000 | c.color;
        int ink = UiKit.blend(accent, -16777216, 0.42f) & 0xFFFFFF;
        boolean bl = opener = idx == this.chapterStart[p.chapter];
        if (!opener) {
            String head = left ? "Undying Arcana" : c.shortTitle;
            this.small("\u00a7o" + head, (float)x + (float)this.pw / 2.0f, this.py + 6, 8021584, true);
            UiKit.rect(x + 13 + 20, this.py + 13, x + this.pw - 13 - 20, this.py + 14, 813327952);
        }
        this.small(String.valueOf(idx - 1), (float)x + (float)this.pw / 2.0f, this.py + this.ph - 11, 8021584, true);
        int top = this.py + 17;
        this.recording = live;
        for (Item it : p.items) {
            int ty = top + it.y;
            switch (it.type) {
                case 0: {
                    this.drawOpener(c, it, tx, ty, accent, ink);
                    break;
                }
                case 1: {
                    this.drawPlate(c, tx, ty + 4, mx, my, live, accent);
                    break;
                }
                case 2: {
                    int hy = ty + it.h - 15;
                    GuiGuideBook.diamond(tx + 2, hy + 4, 3.0f, accent);
                    this.drawInk("\u00a7l" + it.text, tx + 9, hy, ink);
                    GuiGuideBook.hgrad(tx, hy + 11, tx + this.cw, hy + 12, 0xC0000000 | c.color, 0 | c.color);
                    break;
                }
                case 4: {
                    int bg = UiKit.blend(-1451858, accent, 0.16f);
                    UiKit.rect(tx - 3, ty, tx + this.cw + 2, ty + it.h - (it.last ? 3 : 0), bg & 0xC0FFFFFF);
                    UiKit.rect(tx - 3, ty, tx - 1, ty + it.h - (it.last ? 3 : 0), accent);
                    if (it.first) {
                        UiKit.rect(tx - 1, ty, tx + this.cw + 2, ty + 1, accent & 0xFFFFFF | 0x60000000);
                    }
                    if (it.last) {
                        UiKit.rect(tx - 1, ty + it.h - 4, tx + this.cw + 2, ty + it.h - 3, accent & 0xFFFFFF | 0x60000000);
                    }
                    this.drawInk(it.text, tx + 5, ty + (it.first ? 4 : 0) + 1, 3877402);
                    break;
                }
                case 3: {
                    if (it.bullet) {
                        GuiGuideBook.diamond(tx + 3, ty + 4, 2.0f, accent);
                    }
                    this.drawInk(it.text, tx + it.indent, ty + 1, 3877402);
                    break;
                }
                case 5: {
                    int n = it.slots.size();
                    int rowW = n * 18 + (it.text != null ? 44 : 0);
                    int sx = tx + Math.min(9, Math.max(0, this.cw - rowW));
                    int sy = ty + 3;
                    UiKit.rect(sx - 3, ty, sx + rowW + 3, ty + 24, 710556186);
                    for (int k = 0; k < n; ++k) {
                        this.slot(it.slots.get(k), sx + k * 18, sy);
                    }
                    if (it.text == null) break;
                    GuiGuideBook.arrow(sx + n * 18 + 4, sy + 9, accent);
                    this.slot(it.text, sx + n * 18 + 26, sy);
                    break;
                }
                case 6: {
                    int gw = 98;
                    int gx = tx + Math.max(0, (this.cw - gw) / 2);
                    int gy = ty + 4;
                    UiKit.rect(gx - 4, ty, gx + gw + 4, ty + 62 - 2, 710556186);
                    for (int k = 0; k < 9; ++k) {
                        this.slot(it.slots.get(k), gx + k % 3 * 18, gy + k / 3 * 18);
                    }
                    if (it.text == null) break;
                    GuiGuideBook.arrow(gx + 58, gy + 27, accent);
                    this.slot(it.text, gx + 80, gy + 18);
                    break;
                }
            }
        }
        this.recording = false;
    }

    private void slot(String spec, int x, int y) {
        UiKit.rect(x, y, x + 18, y + 18, -9745886);
        UiKit.rect(x + 1, y + 1, x + 17, y + 17, -3559812);
        UiKit.rect(x + 1, y + 1, x + 17, y + 2, -6521008);
        UiKit.rect(x + 1, y + 2, x + 2, y + 17, -6521008);
        if (spec == null) {
            return;
        }
        ItemStack st = this.stack(spec);
        UiKit.item(this.itemRender, st, x + 1, y + 1);
        this.itemRender.renderItemOverlays(this.fontRenderer, st, x + 1, y + 1);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        if (this.recording) {
            this.hitBoxes.add(new int[]{x, y, 18, 18});
            this.hitStacks.add(st);
        }
    }

    private static void arrow(int x, int y, int accent) {
        int c = UiKit.blend(accent, -16777216, 0.35f);
        UiKit.rect(x, y - 1, x + 12, y + 2, c);
        UiKit.poly(new float[]{x + 11, x + 18, x + 11}, new float[]{y - 5, (float)y + 0.5f, y + 6}, c);
    }

    private void inlineIcon(String spec, int x, int y) {
        ItemStack st = this.stack(spec);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)x, (float)y, (float)0.0f);
        GlStateManager.scale((float)0.625f, (float)0.625f, (float)1.0f);
        UiKit.item(this.itemRender, st, 0, 0);
        GlStateManager.popMatrix();
        if (this.recording) {
            this.hitBoxes.add(new int[]{x, y, 10, 10});
            this.hitStacks.add(st);
        }
    }

    private void drawOpener(GuideBook.Chapter c, Item it, int x, int y, int accent, int ink) {
        int m = 34;
        UiKit.rect(x, y, x + m, y + m, UiKit.blend(accent, -16777216, 0.5f));
        UiKit.rect(x + 1, y + 1, x + m - 1, y + m - 1, accent);
        UiKit.rect(x + 3, y + 3, x + m - 3, y + m - 3, UiKit.blend(-1451858, accent, 0.18f));
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)(x + 5), (float)(y + 5), (float)0.0f);
        GlStateManager.scale((float)1.5f, (float)1.5f, (float)1.0f);
        UiKit.item(this.itemRender, c.icon, 0, 0);
        GlStateManager.popMatrix();
        int tx = x + m + 7;
        int ty = y + 1;
        for (String l : it.title) {
            GlStateManager.pushMatrix();
            GlStateManager.translate((float)tx, (float)ty, (float)0.0f);
            GlStateManager.scale((float)1.3f, (float)1.3f, (float)1.0f);
            this.drawInk(l, 0, 0, ink);
            GlStateManager.popMatrix();
            ty += 12;
        }
        ty += 3;
        for (String l : it.sub) {
            this.drawInk(l, tx, ty, 8021584);
            ty += 10;
        }
        int oy = y + it.h - 6;
        this.ornament(x, oy, this.cw, accent);
    }

    private void drawPlate(GuideBook.Chapter c, int x, int y, int mx, int my, boolean live, int accent) {
        int[][] rv;
        float s = this.plateScale();
        int vw = Math.round((float)this.cw / s);
        int h = this.plateH();
        UiKit.rect(x - 3, y - 3, x + this.cw + 3, y + h + 3, -11915240);
        UiKit.rect(x - 2, y - 2, x + this.cw + 2, y + h + 2, -6260166);
        UiKit.rect(x - 1, y - 1, x + this.cw + 1, y + h + 1, -14018036);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)x, (float)y, (float)0.0f);
        GlStateManager.scale((float)s, (float)s, (float)1.0f);
        int lmx = live ? Math.round((float)(mx - x) / s) : -999;
        int lmy = live ? Math.round((float)(my - y) / s) : -999;
        ItemStack hov = GuideVisuals.draw(c.visual, this.mc, this.fontRenderer, this.itemRender, 0, 0, vw, lmx, lmy, this.a.time());
        GlStateManager.popMatrix();
        GlStateManager.enableBlend();
        if (live && hov != null && !hov.isEmpty()) {
            this.hoverStack = hov;
        }
        for (int[] r : rv = new int[][]{{x - 2, y - 2}, {x + this.cw, y - 2}, {x - 2, y + h}, {x + this.cw, y + h}}) {
            UiKit.rect(r[0], r[1], r[0] + 2, r[1] + 2, -1521545);
        }
    }

    private void drawTitlePage(int x) {
        float cx = (float)x + (float)this.pw / 2.0f;
        float r = (float)Math.min(this.pw, this.ph) * 0.36f;
        this.inkCircle(cx, (float)this.py + (float)this.ph * 0.36f, r, this.a.time() * 0.08f, 777660948);
        this.inkCircle(cx, (float)this.py + (float)this.ph * 0.36f, r * 0.62f, -this.a.time() * 0.12f, 609888788);
        int y = this.py + Math.round((float)this.ph * 0.36f) - 26;
        this.big("\u00a7lUNDYING", cx, y, 2.0f, 7019026);
        this.big("\u00a7lARCANA", cx, y + 20, 2.0f, 7019026);
        this.big("\u00a7oCodex of the Undying", cx, y + 42, 1.0f, 8021584);
        this.ornament(x + 13 + 16, y + 56, this.cw - 32, -7714048);
        int ty = this.py + this.ph - 62;
        this.drawInk("\u00a7lReading this book", x + 13, ty, 7019026);
        String[] how = new String[]{"\u00a78-\u00a7r Ribbons: jump to a chapter", "\u00a78-\u00a7r Page corners, \u00a7b\u2190 \u2192\u00a7r, \u00a7bA D\u00a7r or the", "  \u00a7bwheel\u00a7r turn the pages", "\u00a78-\u00a7r \u00a7bHome\u00a7r returns to the contents"};
        for (int i = 0; i < how.length; ++i) {
            this.drawInk(UiKit.fit(this.fontRenderer, "", how[i], this.cw), x + 13, ty + 12 + i * 10, 3877402);
        }
    }

    private int contentsRowH() {
        int n = this.chapters().length;
        return Math.max(9, Math.min(14, (this.avail - 26) / Math.max(1, n)));
    }

    private int contentsRow(int mx, int my) {
        int rh = this.contentsRowH();
        int y0 = this.py + 17 + 26;
        if (mx < this.rpx + 13 - 2 || mx > this.rpx + this.pw - 13 + 2 || my < y0) {
            return -1;
        }
        int r = (my - y0) / rh;
        return r >= 0 && r < this.chapters().length ? r : -1;
    }

    private void drawContents(int x, int mx, int my, boolean live) {
        this.big("\u00a7lContents", (float)x + (float)this.pw / 2.0f, this.py + 17 - 4, 1.4f, 7019026);
        this.ornament(x + 13 + 10, this.py + 17 + 12, this.cw - 20, -7714048);
        int rh = this.contentsRowH();
        int y0 = this.py + 17 + 26;
        int hov = live ? this.contentsRow(mx, my) : -1;
        GuideBook.Chapter[] ch = this.chapters();
        for (int i = 0; i < ch.length; ++i) {
            int y = y0 + i * rh;
            int tx = x + 13;
            float h = this.a.to("row" + i, hov == i ? 1.0f : 0.0f, 16.0f);
            int accent = 0xFF000000 | ch[i].color;
            if (h > 0.01f) {
                UiKit.rect(tx - 3, y - 1, x + this.pw - 13 + 3, y + rh - 1, Math.round(56.0f * h) << 24 | ch[i].color);
            }
            UiKit.rect(tx - 3, y, tx - 1, y + rh - 2, accent);
            float s = Math.min(1.0f, (float)(rh - 1) / 16.0f);
            GlStateManager.pushMatrix();
            GlStateManager.translate((float)(tx + 1 + Math.round(2.0f * h)), (float)((float)y + ((float)rh - 16.0f * s) / 2.0f - 0.5f), (float)0.0f);
            GlStateManager.scale((float)s, (float)s, (float)1.0f);
            UiKit.item(this.itemRender, ch[i].icon, 0, 0);
            GlStateManager.popMatrix();
            String num = String.valueOf(this.chapterStart[i] - 1);
            int nw = this.fontRenderer.getStringWidth(num);
            int textX = tx + Math.round(16.0f * s) + 4 + Math.round(2.0f * h);
            int ty = y + (rh - 8) / 2;
            String name = UiKit.fit(this.fontRenderer, "", ch[i].title, x + this.pw - 13 - nw - 8 - textX);
            int col = UiKit.blend(-12899814, UiKit.blend(accent, -16777216, 0.35f), h) & 0xFFFFFF;
            this.fontRenderer.drawString(name, textX, ty, col);
            int dotsFrom = textX + this.fontRenderer.getStringWidth(name) + 3;
            int dotsTo = x + this.pw - 13 - nw - 3;
            for (int d = dotsFrom; d < dotsTo; d += 3) {
                UiKit.rect(d, ty + 7, d + 1, ty + 8, 1887069776);
            }
            this.fontRenderer.drawString(num, x + this.pw - 13 - nw, ty, 8021584);
        }
    }

    private void drawFiller(int x, Page p) {
        float cx = (float)x + (float)this.pw / 2.0f;
        float cy = (float)this.py + (float)this.ph * 0.45f;
        this.inkCircle(cx, cy, (float)Math.min(this.pw, this.ph) * 0.3f, this.a.time() * 0.05f, 542779924);
        if (p.kind == 4) {
            this.big("\u00a7o\u00a7lFinis", cx, cy - 6.0f, 1.6f, 7019026);
            this.big("\u00a7oMay your dead stay buried.", cx, cy + 14.0f, 1.0f, 8021584);
        } else if (p.chapter >= 0) {
            GuideBook.Chapter c = this.chapters()[p.chapter];
            this.ornament(x + 13 + 30, Math.round(cy) - 12, this.cw - 60, 0xFF000000 | c.color);
            this.big("\u00a7oEnd of", cx, cy - 4.0f, 1.0f, 8021584);
            this.big("\u00a7o" + c.shortTitle, cx, cy + 7.0f, 1.0f, 8021584);
            this.ornament(x + 13 + 30, Math.round(cy) + 22, this.cw - 60, 0xFF000000 | c.color);
        }
    }

    private void drawInk(String s, int x, int y, int base) {
        int col = base;
        boolean bold = false;
        boolean italic = false;
        StringBuilder seg = new StringBuilder();
        int cx = x;
        for (int i = 0; i < s.length(); ++i) {
            int close;
            char ch = s.charAt(i);
            int n = close = ch == '{' ? s.indexOf(125, i) : -1;
            if (close > i) {
                cx = this.flush(seg, cx, y, col, bold, italic);
                this.inlineIcon(s.substring(i + 1, close), cx, y - 1);
                cx += 11;
                i = close;
                continue;
            }
            if (ch == '\u00a7' && i + 1 < s.length()) {
                char k;
                cx = this.flush(seg, cx, y, col, bold, italic);
                if ("0123456789abcdef".indexOf(k = Character.toLowerCase(s.charAt(++i))) >= 0) {
                    col = GuiGuideBook.ink(k, base);
                    bold = false;
                    italic = false;
                    continue;
                }
                if (k == 'l') {
                    bold = true;
                    continue;
                }
                if (k == 'o') {
                    italic = true;
                    continue;
                }
                if (k != 'r') continue;
                col = base;
                bold = false;
                italic = false;
                continue;
            }
            seg.append(ch);
        }
        this.flush(seg, cx, y, col, bold, italic);
    }

    private int flush(StringBuilder seg, int x, int y, int col, boolean bold, boolean italic) {
        if (seg.length() == 0) {
            return x;
        }
        String str = (bold ? "\u00a7l" : "") + (italic ? "\u00a7o" : "") + seg;
        this.fontRenderer.drawString(str, x, y, col);
        seg.setLength(0);
        return x + this.fontRenderer.getStringWidth(str);
    }

    private static int ink(char k, int base) {
        switch (k) {
            case '0': {
                return 2102796;
            }
            case '1': 
            case '9': {
                return 2310286;
            }
            case '2': 
            case 'a': {
                return 3042078;
            }
            case '3': 
            case 'b': {
                return 2056058;
            }
            case '4': 
            case 'c': {
                return 10099740;
            }
            case '5': 
            case 'd': {
                return 6958218;
            }
            case '6': {
                return 9063168;
            }
            case 'e': {
                return 8018432;
            }
            case '7': {
                return 7232580;
            }
            case '8': {
                return 8746336;
            }
        }
        return base;
    }

    private void small(String s, float cx, int y, int col, boolean center) {
        GlStateManager.pushMatrix();
        float sc = 0.75f;
        float w = (float)this.fontRenderer.getStringWidth(s) * sc;
        GlStateManager.translate((float)(center ? cx - w / 2.0f : cx), (float)y, (float)0.0f);
        GlStateManager.scale((float)sc, (float)sc, (float)1.0f);
        this.drawInk(s, 0, 0, col);
        GlStateManager.popMatrix();
    }

    private void big(String s, float cx, float y, float sc, int col) {
        GlStateManager.pushMatrix();
        float w = (float)this.fontRenderer.getStringWidth(s) * sc;
        GlStateManager.translate((float)(cx - w / 2.0f), (float)y, (float)0.0f);
        GlStateManager.scale((float)sc, (float)sc, (float)1.0f);
        this.drawInk(s, 0, 0, col);
        GlStateManager.popMatrix();
    }

    private static void diamond(float x, float y, float r, int argb) {
        UiKit.poly(new float[]{x, x + r, x, x - r}, new float[]{y - r, y, y + r, y}, argb);
    }

    private void ornament(int x, int y, int w, int accent) {
        int c = accent & 0xFFFFFF;
        GuiGuideBook.hgrad(x, y, x + w / 2, y + 1, c, 0xB0000000 | c);
        GuiGuideBook.hgrad(x + w / 2, y, x + w, y + 1, 0xB0000000 | c, c);
        GuiGuideBook.diamond((float)x + (float)w / 2.0f, (float)y + 0.5f, 3.0f, 0xFF000000 | c);
        GuiGuideBook.diamond((float)x + (float)w / 2.0f, (float)y + 0.5f, 1.2f, -1451858);
    }

    private static void hgrad(int x1, int y1, int x2, int y2, int cl, int cr) {
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SourceFactor)GlStateManager.SourceFactor.ONE, (GlStateManager.DestFactor)GlStateManager.DestFactor.ZERO);
        GlStateManager.shadeModel((int)7425);
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        b.pos(x2, y1, 0.0).color(cr >> 16 & 0xFF, cr >> 8 & 0xFF, cr & 0xFF, cr >>> 24).endVertex();
        b.pos(x1, y1, 0.0).color(cl >> 16 & 0xFF, cl >> 8 & 0xFF, cl & 0xFF, cl >>> 24).endVertex();
        b.pos(x1, y2, 0.0).color(cl >> 16 & 0xFF, cl >> 8 & 0xFF, cl & 0xFF, cl >>> 24).endVertex();
        b.pos(x2, y2, 0.0).color(cr >> 16 & 0xFF, cr >> 8 & 0xFF, cr & 0xFF, cr >>> 24).endVertex();
        t.draw();
        GlStateManager.shadeModel((int)7424);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
    }

    private void inkCircle(float cx, float cy, float r, float rot, int argb) {
        this.mc.getTextureManager().bindTexture(FxMesh.CIRCLE_A);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SourceFactor)GlStateManager.SourceFactor.ONE, (GlStateManager.DestFactor)GlStateManager.DestFactor.ZERO);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        float al = (float)(argb >>> 24) / 255.0f;
        float cr = (float)(argb >> 16 & 0xFF) / 255.0f;
        float cg = (float)(argb >> 8 & 0xFF) / 255.0f;
        float cb = (float)(argb & 0xFF) / 255.0f;
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        double d = (double)r * Math.sqrt(2.0);
        double[][] uv = new double[][]{{0.0, 0.0}, {0.0, 1.0}, {1.0, 1.0}, {1.0, 0.0}};
        double[] ang = new double[]{-2.356194490192345, 2.356194490192345, 0.7853981633974483, -0.7853981633974483};
        for (int i = 0; i < 4; ++i) {
            double q = ang[i] + (double)rot;
            b.pos((double)cx + Math.cos(q) * d, (double)cy + Math.sin(q) * d, 0.0).tex(uv[i][0], uv[i][1]).color(cr, cg, cb, al).endVertex();
        }
        t.draw();
    }

    static {
        TOKEN = Pattern.compile("\\{([^}\\s]+)\\}");
    }

    private static final class Page {
        final int kind;
        final int chapter;
        final List<Item> items = new ArrayList<Item>();

        Page(int kind, int chapter) {
            this.kind = kind;
            this.chapter = chapter;
        }
    }

    private static final class Item {
        int type;
        int y;
        int h;
        int indent;
        String text;
        boolean bullet;
        boolean first;
        boolean last;
        List<String> title;
        List<String> sub;
        List<String> slots;

        private Item() {
        }
    }
}

