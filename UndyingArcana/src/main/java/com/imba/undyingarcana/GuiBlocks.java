/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Keyboard
 *  org.lwjgl.input.Mouse
 *  org.lwjgl.opengl.GL11
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.GuiWeave;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.SpellBlocks;
import com.imba.undyingarcana.SpellGraph;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

@SideOnly(value=Side.CLIENT)
public class GuiBlocks
extends GuiScreen {
    private static final int TOP = 34;
    private static final int BOTTOM = 6;
    private static final int LEFT = 112;
    private static final int RIGHT = 132;
    private static final int HEAD = 12;
    private static final int SEC_INDENT = 10;
    private static final int MAXW = 210;
    private static final int[] CAT_RGB = new int[]{4621000, 13145650, 12469830};
    private static final String[] CAT = new String[]{"WHEN", "CONTROL", "DO"};
    private final SpellBlocks.Tree[] trees = new SpellBlocks.Tree[6];
    private final String[] names = new String[6];
    private final boolean[] dirty = new boolean[6];
    private final List<NBTTagCompound> undo = new ArrayList<NBTTagCompound>();
    private int slot;
    private boolean pageMode;
    private boolean escArmed;
    private boolean nodesOnly;
    private float camX = -8.0f;
    private float camY = -8.0f;
    private GuiTextField name;
    private String msg = "";
    private long msgUntil;
    private int paletteScroll;
    private SpellBlocks.Blk drag;
    private List<SpellBlocks.Blk> dragFrom;
    private int dragIndex = -1;
    private int pressX;
    private int pressY;
    private int grabDX;
    private int grabDY;
    private boolean pressing;
    private boolean dragging;
    private boolean panning;
    private boolean fromPalette;
    private SpellBlocks.Blk pressed;
    private List<SpellBlocks.Blk> pressedList;
    private int pressedIndex;
    private int lastMX;
    private int lastMY;
    private SpellBlocks.Blk popBlk;
    private int popChip = -1;
    private int popX;
    private int popY;
    private final List<BRect> rects = new ArrayList<BRect>();
    private final List<CRect> chips = new ArrayList<CRect>();
    private final List<Slot> slots = new ArrayList<Slot>();
    private static final int IN_HIT = 1;
    private static final int IN_END = 2;
    private static final int IN_EACH = 4;
    private static final int IN_KILL = 8;
    private static final int IN_HURT = 16;
    private static final String[] BTN = new String[]{"Templates", "Copy code", "Paste code", "Print blueprint", "Node mode", "Save", "Revert", "Close"};
    private boolean templates;

    public GuiBlocks(int slot) {
        this.slot = slot;
        for (int i = 0; i < 6; ++i) {
            this.loadSlot(i);
        }
    }

    public static GuiScreen forPage(NBTTagCompound page) {
        SpellGraph g = SpellGraph.fromNBT(page.getCompoundTag("g"));
        if (g.blocks == null) {
            return GuiWeave.forPage(page);
        }
        GuiBlocks b = new GuiBlocks(0);
        b.pageMode = true;
        b.trees[0] = SpellBlocks.Tree.fromNBT(g.blocks);
        b.names[0] = g.name;
        b.dirty[0] = true;
        b.nodesOnly = false;
        b.say("\u00a7dBlueprint by " + page.getString("author") + ": pick a slot (1-6) and Save to learn it.");
        return b;
    }

    public static GuiBlocks from(int slot, SpellGraph g, boolean dirty) {
        GuiBlocks b = new GuiBlocks(slot);
        if (g != null && g.blocks != null) {
            b.trees[slot] = SpellBlocks.Tree.fromNBT(g.blocks);
            b.names[slot] = g.name;
            b.dirty[slot] = dirty;
            b.nodesOnly = false;
        }
        return b;
    }

    void reloadClean() {
        for (int i = 0; i < 6; ++i) {
            if (this.dirty[i]) continue;
            this.loadSlot(i);
        }
        boolean bl = this.nodesOnly = this.trees[this.slot] == null;
        if (this.name != null) {
            this.name.setText(this.names[this.slot]);
        }
    }

    private void loadSlot(int i) {
        SpellGraph g = GuiWeave.savedGraph(i);
        if (g == null) {
            g = SpellGraph.template(0);
        }
        this.names[i] = g.name;
        this.trees[i] = g.blocks != null ? SpellBlocks.Tree.fromNBT(g.blocks) : null;
        if (i == this.slot) {
            this.nodesOnly = this.trees[i] == null;
        }
    }

    private SpellBlocks.Tree tree() {
        if (this.trees[this.slot] == null) {
            this.trees[this.slot] = new SpellBlocks.Tree();
        }
        return this.trees[this.slot];
    }

    private SpellGraph compiled() {
        return SpellBlocks.compile(this.tree(), this.names[this.slot]);
    }

    private int open() {
        return GuiWeave.data.hasKey("open") ? GuiWeave.data.getInteger("open") : 1;
    }

    private int magic() {
        return GuiWeave.data.getInteger("magic");
    }

    private void say(String s) {
        this.msg = s;
        this.msgUntil = Minecraft.getSystemTime() + 5000L;
    }

    private void snapshot() {
        this.undo.add(this.tree().toNBT());
        if (this.undo.size() > 40) {
            this.undo.remove(0);
        }
    }

    private void changed() {
        this.dirty[this.slot] = true;
    }

    private int cl() {
        return 122;
    }

    private int ct() {
        return 38;
    }

    private int cw() {
        return this.width - 112 - 132 - 20;
    }

    private int ch() {
        return this.height - 34 - 6 - 8;
    }

    private boolean inCanvas(int mx, int my) {
        return mx >= this.cl() && mx < this.cl() + this.cw() && my >= this.ct() && my < this.ct() + this.ch();
    }

    private int[] elements() {
        return PowerHud.elements();
    }

    private List<Object> tokens(SpellBlocks.Blk b) {
        ArrayList<Object> out = new ArrayList<Object>();
        String t = b.def().text;
        StringBuilder w = new StringBuilder();
        for (int i = 0; i < t.length(); ++i) {
            char c = t.charAt(i);
            if (c == '{') {
                int k;
                if (w.length() > 0) {
                    out.add(w.toString());
                    w.setLength(0);
                }
                if (!this.hiddenChip(b, k = t.charAt(i + 1) - 48)) {
                    out.add(-1 - k);
                }
                i += 2;
                continue;
            }
            if (c == ' ') {
                if (w.length() <= 0) continue;
                out.add(w.toString());
                w.setLength(0);
                continue;
            }
            w.append(c);
        }
        if (w.length() > 0) {
            out.add(w.toString());
        }
        return out;
    }

    private boolean hiddenChip(SpellBlocks.Blk b, int k) {
        if (b.type == 12) {
            return k == 2 && !SpellBlocks.predNum(b.v[1]) || k == 0 && SpellBlocks.predWorld(b.v[1]);
        }
        if (b.type == 10 && k == 8) {
            return SpellBlocks.value(b, k, null).isEmpty();
        }
        return false;
    }

    private String chipLabel(SpellBlocks.Blk b, int k) {
        String v = SpellBlocks.value(b, k, this.elements());
        if (v.isEmpty()) {
            SpellBlocks.Chip c = b.def().chips[k];
            return c.kind == 5 ? "+element" : (c.kind == 3 ? "+from" : "+rune");
        }
        return v;
    }

    private int chipW(SpellBlocks.Blk b, int k) {
        return this.fontRenderer.getStringWidth(this.chipLabel(b, k)) + 8;
    }

    private int layout(SpellBlocks.Blk b, List<SpellBlocks.Blk> list, int index, int x, int y, int flags, boolean record) {
        SpellBlocks.BDef d = b.def();
        List<Object> tk = this.tokens(b);
        int lineW = 0;
        int lines = 1;
        int maxLine = 0;
        ArrayList<int[]> pos = new ArrayList<int[]>();
        for (Object o : tk) {
            int w;
            int n = w = o instanceof String ? this.fontRenderer.getStringWidth((String)o) : this.chipW(b, -1 - (Integer)o);
            if (lineW > 0 && lineW + w > 210) {
                maxLine = Math.max(maxLine, lineW);
                lineW = 0;
                ++lines;
            }
            pos.add(new int[]{lineW, lines - 1});
            lineW += w + 4;
        }
        maxLine = Math.max(maxLine, lineW);
        int w = Math.max(40, maxLine + 8);
        int h = lines * 12 + 2;
        if (record) {
            BRect r = new BRect();
            r.b = b;
            r.list = list;
            r.index = index;
            r.x = x;
            r.y = y;
            r.w = w;
            r.h = h;
            r.flags = flags;
            this.rects.add(r);
            for (int i = 0; i < tk.size(); ++i) {
                Object o = tk.get(i);
                if (!(o instanceof Integer)) continue;
                int k = -1 - (Integer)o;
                CRect c = new CRect();
                c.b = b;
                c.k = k;
                c.x = x + 4 + ((int[])pos.get(i))[0];
                c.y = y + 1 + ((int[])pos.get(i))[1] * 12;
                c.w = this.chipW(b, k);
                c.h = 11;
                c.flags = flags;
                this.chips.add(c);
            }
        }
        int total = h;
        if (d.cat == 0) {
            return total;
        }
        for (int s = 0; s < d.sections.length; ++s) {
            boolean label;
            boolean show;
            List<SpellBlocks.Blk> sec = b.sec.get(s);
            boolean first = s == 0 && d.cat == 1;
            boolean bl = show = !sec.isEmpty() || first || this.dragging;
            if (!show) continue;
            boolean bl2 = label = !first || b.type != 12 && b.type != 13 && b.type != 14;
            if (label) {
                total += 10;
            }
            int f = flags;
            if (b.type == 10 || b.type == 11) {
                f |= s == 0 ? 1 : 2;
            } else if (b.type == 14) {
                f |= 4;
            }
            total += this.stack(sec, x + 10, y + total, f, record);
            total += 3;
        }
        return total + 2;
    }

    private int stack(List<SpellBlocks.Blk> l, int x, int y, int flags, boolean record) {
        int h = 0;
        for (int i = 0; i < l.size(); ++i) {
            if (record) {
                this.addSlot(l, i, x, y + h, flags);
            }
            h += this.layout(l.get(i), l, i, x, y + h, flags, record) + 1;
        }
        if (record) {
            this.addSlot(l, l.size(), x, y + h, flags);
        }
        return Math.max(h, 8);
    }

    private void addSlot(List<SpellBlocks.Blk> l, int index, int x, int y, int flags) {
        Slot s = new Slot();
        s.flags = flags;
        s.list = l;
        s.index = index;
        s.x = x;
        s.y = y;
        s.w = 120;
        this.slots.add(s);
    }

    private void relayout() {
        this.rects.clear();
        this.chips.clear();
        this.slots.clear();
        if (this.nodesOnly) {
            return;
        }
        for (SpellBlocks.Blk h : this.tree().scripts) {
            int x = Math.round((float)(this.cl() + h.x) - this.camX);
            int y = Math.round((float)(this.ct() + h.y) - this.camY);
            int flags = h.type == 1 ? 8 : (h.type == 3 ? 16 : (h.type == 4 ? 1 : (h.type == 5 ? 17 : (h.type == 6 ? 1 : 0))));
            int hh = this.layout(h, this.tree().scripts, -1, x, y, flags, true);
            this.stack(h.body(), x, y + hh, flags, true);
        }
    }

    public void initGui() {
        Keyboard.enableRepeatEvents((boolean)true);
        this.name = new GuiTextField(0, this.fontRenderer, 196, 6, 110, 12);
        this.name.setMaxStringLength(24);
        this.name.setText(this.names[this.slot]);
    }

    public void onGuiClosed() {
        Keyboard.enableRepeatEvents((boolean)false);
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    protected void keyTyped(char c, int key) throws IOException {
        if (this.name.isFocused()) {
            if (key == 28 || key == 1) {
                this.name.setFocused(false);
                return;
            }
            this.name.textboxKeyTyped(c, key);
            if (!this.name.getText().equals(this.names[this.slot])) {
                this.names[this.slot] = this.name.getText();
                this.changed();
            }
            return;
        }
        if (key == 1) {
            if (this.popChip >= 0) {
                this.popChip = -1;
                return;
            }
            boolean any = false;
            for (boolean b : this.dirty) {
                any |= b;
            }
            if (any && !this.escArmed) {
                this.escArmed = true;
                this.say("\u00a7eUnsaved changes: press Esc again to close without saving.");
                return;
            }
            this.mc.displayGuiScreen(null);
            return;
        }
        this.escArmed = false;
        if (key == 44 && GuiBlocks.isCtrlKeyDown() && !this.undo.isEmpty()) {
            this.trees[this.slot] = SpellBlocks.Tree.fromNBT(this.undo.remove(this.undo.size() - 1));
            this.changed();
        }
    }

    protected void mouseClicked(int mx, int my, int button) throws IOException {
        int i;
        this.lastMX = mx;
        this.lastMY = my;
        this.name.mouseClicked(mx, my, button);
        this.relayout();
        if (this.popChip >= 0) {
            this.popupClick(mx, my, button);
            return;
        }
        if (this.topClick(mx, my) || this.rightPanelClick(mx, my)) {
            return;
        }
        if (this.nodesOnly) {
            return;
        }
        if (mx < 118 && button == 0) {
            int y = this.ct() + 2 - this.paletteScroll;
            for (int c = 0; c < 3; ++c) {
                y += 10;
                for (SpellBlocks.BDef d : SpellBlocks.BLIST) {
                    if (d.cat != c) continue;
                    if (UiKit.in(mx, my, 6, y, 106, 11) && my > this.ct()) {
                        this.drag = new SpellBlocks.Blk(d.id);
                        int first = this.elements()[0];
                        for (int k = 0; k < this.drag.v.length; ++k) {
                            if (this.drag.def().chips[k].kind != 4 || first < 0) continue;
                            this.drag.v[k] = first;
                        }
                        this.fromPalette = true;
                        this.dragging = true;
                        this.grabDX = 4;
                        this.grabDY = 4;
                        UiKit.click();
                        return;
                    }
                    y += 13;
                }
                y += 4;
            }
            return;
        }
        if (!this.inCanvas(mx, my)) {
            return;
        }
        for (i = this.chips.size() - 1; i >= 0; --i) {
            CRect c = this.chips.get(i);
            if (!UiKit.in(mx, my, c.x, c.y, c.w, c.h) || button != 0) continue;
            this.popBlk = c.b;
            this.popChip = c.k;
            this.popX = c.x;
            this.popY = c.y + c.h + 1;
            UiKit.click();
            return;
        }
        for (i = this.rects.size() - 1; i >= 0; --i) {
            BRect r = this.rects.get(i);
            if (!UiKit.in(mx, my, r.x, r.y, r.w, r.h)) continue;
            if (button == 1) {
                this.snapshot();
                r.list.remove(r.index >= 0 ? r.index : r.list.indexOf(r.b));
                this.changed();
                return;
            }
            this.pressed = r.b;
            this.pressedList = r.list;
            this.pressedIndex = r.index;
            this.pressing = true;
            this.pressX = mx;
            this.pressY = my;
            this.grabDX = mx - r.x;
            this.grabDY = my - r.y;
            return;
        }
        if (button == 0) {
            this.panning = true;
        }
    }

    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (this.pressing && !this.dragging && (Math.abs(mx - this.pressX) > 3 || Math.abs(my - this.pressY) > 3)) {
            this.snapshot();
            this.dragging = true;
            if (this.pressed.def().cat == 0) {
                this.drag = this.pressed;
                this.dragFrom = null;
            } else {
                this.drag = this.pressed;
                this.dragFrom = this.pressedList;
                this.dragIndex = this.pressedIndex;
                this.pressedList.remove(this.pressedIndex);
            }
        } else if (this.panning) {
            this.camX -= (float)(mx - this.lastMX);
            this.camY -= (float)(my - this.lastMY);
        }
        if (this.dragging && this.drag != null && this.drag.def().cat == 0 && !this.fromPalette) {
            this.drag.x = Math.round((float)(mx - this.grabDX - this.cl()) + this.camX);
            this.drag.y = Math.round((float)(my - this.grabDY - this.ct()) + this.camY);
            this.changed();
        }
        this.lastMX = mx;
        this.lastMY = my;
    }

    protected void mouseReleased(int mx, int my, int state) {
        if (this.dragging && this.drag != null) {
            boolean hat;
            this.relayout();
            boolean bl = hat = this.drag.def().cat == 0;
            if (mx < 118) {
                if (hat && !this.fromPalette) {
                    this.tree().scripts.remove(this.drag);
                }
                if (!this.fromPalette) {
                    this.changed();
                }
            } else if (hat) {
                if (this.fromPalette && this.inCanvas(mx, my)) {
                    this.snapshot();
                    this.drag.x = Math.round((float)(mx - this.grabDX - this.cl()) + this.camX);
                    this.drag.y = Math.round((float)(my - this.grabDY - this.ct()) + this.camY);
                    this.tree().scripts.add(this.drag);
                    this.changed();
                }
            } else {
                Slot best = null;
                int bd = 14;
                int dx = mx - this.grabDX;
                int dy = my - this.grabDY;
                for (Slot s : this.slots) {
                    int d = Math.abs(dy - s.y);
                    if (d >= bd || dx < s.x - 30 || dx > s.x + s.w) continue;
                    bd = d;
                    best = s;
                }
                if (best != null && this.inCanvas(mx, my)) {
                    if (this.fromPalette) {
                        this.snapshot();
                    }
                    if (this.tree().count() >= 40) {
                        this.say("\u00a7cAt most 40 blocks.");
                    } else {
                        best.list.add(Math.min(best.index, best.list.size()), this.drag);
                        if (this.drag.type == 10 && this.drag.v[9] < 0 && (best.flags & 3) != 0) {
                            this.drag.v[9] = (best.flags & 1) != 0 ? 3 : 4;
                        }
                        this.changed();
                    }
                } else if (!this.fromPalette && this.dragFrom != null) {
                    this.dragFrom.add(Math.min(this.dragIndex, this.dragFrom.size()), this.drag);
                } else if (this.fromPalette) {
                    this.say("\u00a77Drop it under a 'when' block (between blocks or inside one).");
                }
            }
        }
        this.drag = null;
        this.dragFrom = null;
        this.dragging = false;
        this.pressing = false;
        this.panning = false;
        this.fromPalette = false;
    }

    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        int mx = Mouse.getEventX() * this.width / this.mc.displayWidth;
        if (mx < 118) {
            this.paletteScroll = Math.max(0, this.paletteScroll + (wheel > 0 ? -12 : 12));
        } else {
            this.camY -= wheel > 0 ? 20.0f : -20.0f;
        }
    }

    private List<int[]> popupOptions() {
        ArrayList<int[]> out = new ArrayList<int[]>();
        SpellBlocks.Chip c = this.popBlk.def().chips[this.popChip];
        int flags = 0;
        for (CRect r : this.chips) {
            if (r.b != this.popBlk || r.k != this.popChip) continue;
            flags = r.flags;
        }
        for (int v = c.min; v <= c.max; ++v) {
            boolean ok = true;
            if (c.kind == 2) {
                ok = GuiBlocks.entOk(v, flags);
            } else if (c.kind == 3) {
                ok = GuiBlocks.ptOk(v, flags);
            } else if (c.kind == 4 || c.kind == 5) {
                ok = v < 0 || this.learned(v);
            }
            out.add(new int[]{v, ok ? 1 : 0});
        }
        return out;
    }

    private boolean learned(int e) {
        int[] el = this.elements();
        for (int i = 0; i < 8 && i < el.length; ++i) {
            if (el[i] != e) continue;
            return true;
        }
        return false;
    }

    private static boolean entOk(int v, int f) {
        switch (v) {
            case 1: 
            case 6: {
                return (f & 1) != 0;
            }
            case 2: {
                return (f & 4) != 0;
            }
            case 3: {
                return (f & 8) != 0;
            }
            case 4: {
                return (f & 0x10) != 0;
            }
        }
        return true;
    }

    private static boolean ptOk(int v, int f) {
        switch (v) {
            case 2: 
            case 3: 
            case 8: {
                return (f & 1) != 0;
            }
            case 4: {
                return (f & 2) != 0;
            }
            case 5: {
                return (f & 4) != 0;
            }
            case 6: {
                return (f & 8) != 0;
            }
            case 7: {
                return (f & 0x10) != 0;
            }
        }
        return true;
    }

    private String optionLabel(SpellBlocks.Chip c, int v) {
        switch (c.kind) {
            case 4: 
            case 5: {
                if (v < 0) {
                    return "none";
                }
                String fu = "";
                if (c.kind == 5 && this.popBlk.type == 10) {
                    int f = SpellArts.fusion(this.popBlk.v[1], v);
                    fu = f >= 0 ? " \u00a76= " + SpellArts.FUSION[f] + "\u00a7r" : "";
                }
                return Magic.ELEMENT_NAME[v] + fu + (this.learned(v) ? "" : " (not learned)");
            }
            case 2: {
                return SpellBlocks.ENT_NAME[v];
            }
            case 3: {
                return v < 0 ? "me (default)" : SpellBlocks.PT_NAME[v];
            }
            case 6: {
                return SpellBlocks.PRED[v];
            }
        }
        if (c.labels != null) {
            String s = c.labels[v - c.min];
            if (this.popBlk.type == 11) {
                int[] ranks = GuiWeave.data.getIntArray("arts");
                int rk = v < ranks.length ? ranks[v] : 0;
                return s + (rk > 0 ? " " + (new String[]{"I", "II", "III"})[Math.min(2, rk - 1)] : " (not learned)");
            }
            return s;
        }
        return String.valueOf(v);
    }

    private int[] popupGeom(int n) {
        int rows = Math.max(4, Math.min(n, (this.height - this.popY - 8) / 11));
        int cols = (n + rows - 1) / rows;
        int cw = 0;
        SpellBlocks.Chip c = this.popBlk.def().chips[this.popChip];
        for (int v = c.min; v <= c.max; ++v) {
            cw = Math.max(cw, this.fontRenderer.getStringWidth(this.optionLabel(c, v)) + 10);
        }
        int x = Math.max(2, Math.min(this.popX, this.width - cols * cw - 4));
        int y = this.popY;
        if (y + rows * 11 + 4 > this.height) {
            y = Math.max(2, this.height - rows * 11 - 6);
        }
        return new int[]{x, y, rows, cols, cw};
    }

    private void popupClick(int mx, int my, int button) {
        SpellBlocks.Chip c = this.popBlk.def().chips[this.popChip];
        if (c.kind == 1) {
            int[] g = this.stepperGeom();
            int[] steps = new int[]{-5, -1, 1, 5};
            for (int i = 0; i < 4; ++i) {
                int bx = g[0] + (i < 2 ? i * 18 : 54 + (i - 2) * 18);
                if (!UiKit.in(mx, my, bx, g[1], 16, 12)) continue;
                this.snapshot();
                int mul = c.max > 50 ? (GuiBlocks.isCtrlKeyDown() ? 100 : (GuiBlocks.isShiftKeyDown() ? 10 : 1)) : 1;
                this.popBlk.v[this.popChip] = Math.max(c.min, Math.min(c.max, this.popBlk.v[this.popChip] + steps[i] * mul));
                this.changed();
                UiKit.click();
                return;
            }
            this.popChip = -1;
            return;
        }
        List<int[]> opts = this.popupOptions();
        int[] g = this.popupGeom(opts.size());
        for (int i = 0; i < opts.size(); ++i) {
            int ox = g[0] + i / g[2] * g[4];
            int oy = g[1] + 2 + i % g[2] * 11;
            if (!UiKit.in(mx, my, ox, oy, g[4], 11)) continue;
            if (opts.get(i)[1] == 1) {
                this.snapshot();
                this.popBlk.v[this.popChip] = opts.get(i)[0];
                this.changed();
                UiKit.click();
                this.popChip = -1;
            }
            return;
        }
        this.popChip = -1;
    }

    private int[] stepperGeom() {
        return new int[]{Math.min(this.popX, this.width - 96), Math.min(this.popY, this.height - 16)};
    }

    private boolean topClick(int mx, int my) {
        for (int t = 0; t < 6; ++t) {
            if (!UiKit.in(mx, my, 8 + t * 30, 5, 28, 14)) continue;
            if (t >= this.open()) {
                this.say("\u00a77Spell " + (t + 1) + " opens at " + Magic.SPELL_MAGIC[t] + " Magic.");
            } else if (this.pageMode) {
                SpellBlocks.Tree bp = this.trees[this.slot];
                String bn = this.names[this.slot];
                this.loadSlot(this.slot);
                this.dirty[this.slot] = false;
                this.trees[t] = bp;
                this.names[t] = bn;
                this.dirty[t] = true;
                this.slot = t;
                this.nodesOnly = false;
                this.name.setText(this.names[this.slot]);
            } else {
                this.slot = t;
                this.nodesOnly = this.trees[t] == null;
                this.name.setText(this.names[t]);
                this.undo.clear();
            }
            UiKit.click();
            return true;
        }
        return false;
    }

    private int btnY(int i) {
        return this.height - 6 - 8 - (BTN.length - i) * 16;
    }

    private boolean rightPanelClick(int mx, int my) {
        int px = this.width - 132 - 4;
        if (this.templates) {
            int rows = (SpellBlocks.TEMPLATE.length + 1) / 2;
            int tx = this.width / 2 - 140;
            int ty = this.height / 2 - rows * 7 - 10;
            for (int i = 0; i < SpellBlocks.TEMPLATE.length; ++i) {
                int col = i / rows;
                int row = i % rows;
                if (!UiKit.in(mx, my, tx + 6 + col * 136, ty + 18 + row * 14, 132, 13)) continue;
                this.snapshot();
                this.trees[this.slot] = SpellBlocks.template(i);
                SpellBlocks.fitElements(this.trees[this.slot], this.elements());
                this.names[this.slot] = SpellBlocks.TEMPLATE[i];
                this.name.setText(this.names[this.slot]);
                this.nodesOnly = false;
                this.camX = -8.0f;
                this.camY = -8.0f;
                this.changed();
                UiKit.click();
            }
            this.templates = false;
            return true;
        }
        if (mx < px) {
            return false;
        }
        for (int i = 0; i < BTN.length; ++i) {
            if (!UiKit.in(mx, my, px, this.btnY(i), 132, 14)) continue;
            UiKit.click();
            switch (i) {
                case 0: {
                    this.templates = true;
                    break;
                }
                case 1: {
                    String code;
                    SpellGraph g = this.nodesOnly ? GuiWeave.savedGraph(this.slot) : this.compiled();
                    String string = code = g == null ? "" : g.toCode();
                    if (code.isEmpty()) {
                        this.say("\u00a7cCould not encode spell.");
                        break;
                    }
                    GuiBlocks.setClipboardString((String)code);
                    this.say("\u00a7aCopied spell code (UA2:...) to clipboard!");
                    break;
                }
                case 2: {
                    SpellGraph imp = SpellGraph.fromCode(GuiBlocks.getClipboardString());
                    if (imp == null) {
                        this.say("\u00a7cClipboard does not hold a valid UA2: spell code.");
                        break;
                    }
                    if (imp.blocks != null) {
                        this.snapshot();
                        this.trees[this.slot] = SpellBlocks.Tree.fromNBT(imp.blocks);
                        SpellBlocks.fitElements(this.trees[this.slot], this.elements());
                        this.names[this.slot] = imp.name;
                        this.name.setText(this.names[this.slot]);
                        this.nodesOnly = false;
                        this.changed();
                        this.say("\u00a7aImported \u00a7f" + imp.name + "\u00a7a \u2014 press Save to keep.");
                        break;
                    }
                    this.mc.displayGuiScreen(GuiWeave.editing(this.slot, imp, true));
                    break;
                }
                case 3: {
                    if (this.dirty[this.slot]) {
                        this.say("\u00a7eSave first, then print the blueprint (1 paper).");
                        break;
                    }
                    SkillNet.NET.sendToServer(new SkillNet.MsgAct(6, this.slot, ""));
                    break;
                }
                case 4: {
                    SpellGraph g = this.nodesOnly ? GuiWeave.savedGraph(this.slot) : this.compiled();
                    this.mc.displayGuiScreen(GuiWeave.editing(this.slot, g, this.dirty[this.slot] && !this.nodesOnly));
                    break;
                }
                case 5: {
                    this.save();
                    break;
                }
                case 6: {
                    this.loadSlot(this.slot);
                    this.dirty[this.slot] = false;
                    this.name.setText(this.names[this.slot]);
                    break;
                }
                default: {
                    this.mc.displayGuiScreen(null);
                }
            }
            return true;
        }
        if (this.nodesOnly && UiKit.in(mx, my, px, this.ct() + 60, 132, 14)) {
            this.trees[this.slot] = SpellBlocks.template(0);
            SpellBlocks.fitElements(this.trees[this.slot], this.elements());
            this.nodesOnly = false;
            this.changed();
            UiKit.click();
            return true;
        }
        return true;
    }

    private void save() {
        if (this.nodesOnly) {
            this.say("\u00a77This spell is edited in Node mode.");
            return;
        }
        if (this.slot >= this.open()) {
            this.say("\u00a77Spell " + (this.slot + 1) + " is locked.");
            return;
        }
        SpellGraph g = this.compiled();
        String bad = g.check(this.magic(), Math.max(1, GuiWeave.data.getInteger("runes")));
        if (bad != null) {
            this.say("\u00a7c" + bad);
            return;
        }
        SkillNet.NET.sendToServer(new SkillNet.MsgWeaveSave(this.slot, g.toNBT()));
        this.dirty[this.slot] = false;
        this.pageMode = false;
    }

    public void drawScreen(int mx, int my, float pt) {
        GuiBlocks.drawRect((int)0, (int)0, (int)this.width, (int)this.height, (int)-535818998);
        this.relayout();
        for (int t = 0; t < 6; ++t) {
            boolean th;
            boolean locked = t >= this.open();
            boolean cur = t == this.slot;
            boolean bl = th = !locked && UiKit.in(mx, my, 8 + t * 30, 5, 28, 14);
            GuiBlocks.pill(8 + t * 30, 5, 36 + t * 30, 19, cur ? -2052032 : (locked ? -14673390 : (th ? -7704512 : -12832220)));
            this.drawGradientRect(9 + t * 30, 6, 35 + t * 30, 18, locked ? -15593717 : (cur ? -11912676 : -14015720), locked ? -15988216 : (cur ? -14410738 : -15462131));
            if (cur) {
                GuiBlocks.drawRect((int)(12 + t * 30), (int)17, (int)(32 + t * 30), (int)18, (int)-7286);
            }
            String lab = locked ? "\u00a78" + Magic.SPELL_MAGIC[t] + "M" : t + 1 + (this.dirty[t] ? "*" : "");
            this.fontRenderer.drawStringWithShadow(lab, 22 + t * 30 - this.fontRenderer.getStringWidth(lab) / 2, 8.0f, cur ? 16769930 : 9208688);
        }
        this.name.drawTextBox();
        String title = this.pageMode ? "\u00a7dSPELL BLUEPRINT" : "\u00a7lSPELL WEAVE";
        int tw = this.fontRenderer.getStringWidth(title);
        if (this.width - 8 - tw > 312) {
            this.fontRenderer.drawStringWithShadow(title, this.width - 8 - tw, 8.0f, 16769930);
        }
        SpellGraph g = this.nodesOnly ? GuiWeave.savedGraph(this.slot) : this.compiled();
        int lv = GuiWeave.masteryOf(this.slot);
        String[] roman = new String[]{"I", "II", "III", "IV", "V"};
        if (g != null) {
            int max = SpellGraph.maxNodes(this.magic());
            int cost = Math.max(1, Math.round((float)g.cost() * (1.0f - 0.05f * (float)(lv - 1))));
            String info = "Blocks " + (g.used() > max ? "\u00a7c" : "\u00a7f") + g.used() + "\u00a77/" + max + "   Mana \u00a7b" + cost + "\u00a77   Cooldown \u00a7f" + String.format("%.1f", Float.valueOf((float)g.cooldown() / 20.0f)) + "s\u00a77   Mastery \u00a76" + roman[lv - 1];
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", info, this.width - 16), 8.0f, 22.0f, 11577488);
        }
        this.drawPalette(mx, my);
        UiKit.inset(this.cl() - 1, this.ct() - 1, this.cw() + 2, this.ch() + 2, -15987958);
        this.scissor(this.cl(), this.ct(), this.cw(), this.ch());
        float tm = (float)(System.currentTimeMillis() % 3600000L) / 50.0f;
        float ccx = (float)this.cl() + (float)this.cw() / 2.0f;
        float ccy = (float)this.ct() + (float)this.ch() / 2.0f;
        float cr = (float)Math.min(this.cw(), this.ch()) * 0.46f;
        UiKit.magicCircle(0, ccx, ccy, cr, tm * 0.01f, 417378368);
        UiKit.magicCircle(1, ccx, ccy, cr * 0.62f, -tm * 0.016f, 345010431);
        this.dots(this.cl(), this.ct(), this.cw(), this.ch());
        if (this.nodesOnly) {
            this.fontRenderer.drawSplitString("\u00a77This spell was edited in Node mode. Open it with Node mode, or start it over as blocks (button on the right).", this.cl() + 8, this.ct() + 8, this.cw() - 16, 0xFFFFFF);
        } else {
            if (this.dragging) {
                for (Slot s : this.slots) {
                    UiKit.rect(s.x, s.y - 1, s.x + 40, s.y, 0x40FFFFFF);
                }
            }
            for (BRect r : this.rects) {
                this.drawBlock(r);
            }
            for (CRect c : this.chips) {
                this.drawChip(c, mx, my);
            }
            if (this.tree().scripts.isEmpty()) {
                String h = "Drag \"when I cast\" here, then blocks under it.";
                this.fontRenderer.drawString(h, this.cl() + this.cw() / 2 - this.fontRenderer.getStringWidth(h) / 2, this.ct() + this.ch() / 2, 8022608);
            }
            if (this.dragging && this.drag != null && this.drag.def().cat != 0) {
                Slot best = null;
                int bd = 14;
                for (Slot s : this.slots) {
                    int d = Math.abs(my - this.grabDY - s.y);
                    if (d >= bd || mx - this.grabDX < s.x - 30 || mx - this.grabDX > s.x + s.w) continue;
                    bd = d;
                    best = s;
                }
                if (best != null) {
                    UiKit.rect(best.x, best.y - 2, best.x + 90, best.y, -8080);
                }
            }
        }
        GL11.glDisable((int)3089);
        this.drawRight(mx, my, g);
        if (this.dragging && this.drag != null) {
            BRect r = new BRect();
            r.b = this.drag;
            r.x = mx - this.grabDX;
            r.y = my - this.grabDY;
            List<Object> tk = this.tokens(this.drag);
            r.w = Math.min(218, this.fontRenderer.getStringWidth(SpellBlocks.chipText(this.drag, -1, this.elements())) + 12);
            r.h = 14;
            GlStateManager.pushMatrix();
            GlStateManager.translate((float)0.0f, (float)0.0f, (float)300.0f);
            GuiBlocks.pill(r.x + 2, r.y + 3, r.x + r.w + 3, r.y + r.h + 4, 0x50000000);
            this.face(r.x, r.y, r.x + r.w, r.y + r.h, CAT_RGB[this.drag.def().cat], this.drag.def().cat == 0);
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", SpellBlocks.chipText(this.drag, -1, this.elements()), r.w - 6), r.x + 3, r.y + 3, 0xFFFFFF);
            GlStateManager.popMatrix();
            if (mx < 118 && !this.fromPalette) {
                this.drawHoveringText(Arrays.asList("\u00a7cDrop to delete"), mx, my);
            }
        }
        if (this.popChip >= 0) {
            this.drawPopup(mx, my);
        }
        if (this.templates) {
            int rows = (SpellBlocks.TEMPLATE.length + 1) / 2;
            int tx2 = this.width / 2 - 140;
            int ty = this.height / 2 - rows * 7 - 10;
            UiKit.panel(tx2, ty, 280, 24 + rows * 14);
            this.fontRenderer.drawStringWithShadow("Templates", tx2 + 8, ty + 6, 16769930);
            for (int i = 0; i < SpellBlocks.TEMPLATE.length; ++i) {
                int col = i / rows;
                int row = i % rows;
                int bx = tx2 + 6 + col * 136;
                int by = ty + 18 + row * 14;
                boolean h = UiKit.in(mx, my, bx, by, 132, 13);
                UiKit.button(this.fontRenderer, bx, by, 132, 13, SpellBlocks.TEMPLATE[i], true, h ? 1.0f : 0.0f, 11563263);
            }
        }
        super.drawScreen(mx, my, pt);
        if (!this.dragging && this.popChip < 0 && !this.templates) {
            this.tooltips(mx, my);
        }
    }

    private void tooltips(int mx, int my) {
        block6: {
            block5: {
                if (mx >= 118) break block5;
                int y = this.ct() + 2 - this.paletteScroll;
                for (int c = 0; c < 3; ++c) {
                    y += 10;
                    for (SpellBlocks.BDef d : SpellBlocks.BLIST) {
                        if (d.cat != c) continue;
                        if (UiKit.in(mx, my, 6, y, 106, 11) && my > this.ct()) {
                            ArrayList<String> t = new ArrayList<String>();
                            t.addAll(this.fontRenderer.listFormattedStringToWidth("\u00a77" + d.help, 180));
                            t.add("\u00a78Drag it into a script.");
                            this.drawHoveringText(t, mx, my);
                        }
                        y += 13;
                    }
                    y += 4;
                }
                break block6;
            }
            if (!this.inCanvas(mx, my)) break block6;
            for (CRect c : this.chips) {
                if (!UiKit.in(mx, my, c.x, c.y, c.w, c.h)) continue;
                return;
            }
            for (int i = this.rects.size() - 1; i >= 0; --i) {
                BRect r = this.rects.get(i);
                if (!UiKit.in(mx, my, r.x, r.y, r.w, r.h)) continue;
                ArrayList<String> t = new ArrayList<String>(this.fontRenderer.listFormattedStringToWidth("\u00a77" + r.b.def().help, 180));
                t.add("\u00a78Drag to move, right-click to delete.");
                this.drawHoveringText(t, mx, my);
                return;
            }
        }
    }

    private void drawPalette(int mx, int my) {
        UiKit.inset(4, this.ct() - 1, 114, this.ch() + 2, -15987958);
        this.scissor(5, this.ct(), 112, this.ch());
        int y = this.ct() + 2 - this.paletteScroll;
        for (int c = 0; c < 3; ++c) {
            GuiBlocks.drawRect((int)8, (int)(y + 2), (int)12, (int)(y + 6), (int)(0xFF000000 | CAT_RGB[c]));
            GuiBlocks.drawRect((int)9, (int)(y + 3), (int)11, (int)(y + 5), (int)GuiBlocks.lighter(CAT_RGB[c]));
            this.fontRenderer.drawString("\u00a7l" + CAT[c], 15, y + 0, GuiBlocks.lighter(CAT_RGB[c]));
            int lx = 17 + this.fontRenderer.getStringWidth("\u00a7l" + CAT[c]);
            this.drawGradientRect(lx, y + 4, 110, y + 5, 0x90000000 | CAT_RGB[c], 0 | CAT_RGB[c]);
            y += 10;
            for (SpellBlocks.BDef d : SpellBlocks.BLIST) {
                if (d.cat != c) continue;
                boolean h = UiKit.in(mx, my, 6, y, 106, 11) && my > this.ct();
                int ox = h ? 2 : 0;
                this.face(6 + ox, y, 111 + ox, y + 11, CAT_RGB[c], false);
                if (h) {
                    GuiBlocks.drawRect((int)(6 + ox), (int)(y + 1), (int)(7 + ox), (int)(y + 10), (int)-7286);
                }
                this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", GuiBlocks.paletteName(d), 98), 10 + ox, y + 2, h ? 0xFFFFFF : 15261904);
                y += 13;
            }
            y += 4;
        }
        GL11.glDisable((int)3089);
    }

    private static String paletteName(SpellBlocks.BDef d) {
        switch (d.id) {
            case 2: {
                return "every X s";
            }
            case 10: {
                return "cast a shape";
            }
            case 11: {
                return "arcane art";
            }
            case 12: {
                return "if ... else";
            }
            case 13: {
                return "repeat";
            }
            case 14: {
                return "for each enemy";
            }
            case 15: {
                return "wait";
            }
            case 16: {
                return "apply status";
            }
            case 17: {
                return "damage";
            }
            case 18: {
                return "heal";
            }
            case 19: {
                return "shield";
            }
            case 20: {
                return "blink to";
            }
            case 21: {
                return "push / pull";
            }
            case 22: {
                return "zone";
            }
            case 23: {
                return "restore mana";
            }
            case 24: {
                return "cast my spell";
            }
        }
        return d.text;
    }

    private void drawBlock(BRect r) {
        SpellBlocks.Blk b = r.b;
        SpellBlocks.BDef d = b.def();
        int base = CAT_RGB[d.cat];
        int total = this.layoutHeight(b);
        if (d.cat != 0 && total > r.h + 1) {
            GuiBlocks.drawRect((int)(r.x + 1), (int)(r.y + 1), (int)(r.x + 10 - 1), (int)(r.y + total - 1), (int)0x60000000);
            this.drawGradientRect(r.x, r.y, r.x + 10 - 2, r.y + total - 2, GuiBlocks.shade(base, 0.55f), GuiBlocks.shade(base, 0.35f));
            GuiBlocks.drawRect((int)r.x, (int)r.y, (int)(r.x + 1), (int)(r.y + total - 2), (int)GuiBlocks.lighter(base));
            this.face(r.x, r.y + total - 6, r.x + 40, r.y + total - 2, base, false);
            int yy = r.y + r.h;
            for (int s = 0; s < d.sections.length; ++s) {
                boolean label;
                boolean first;
                List<SpellBlocks.Blk> sec = b.sec.get(s);
                boolean bl = first = s == 0 && d.cat == 1;
                if (sec.isEmpty() && !first && !this.dragging) continue;
                boolean bl2 = label = !first || b.type != 12 && b.type != 13 && b.type != 14;
                if (label) {
                    GuiBlocks.pill(r.x, yy, r.x + this.fontRenderer.getStringWidth(d.sections[s]) + 8, yy + 10, GuiBlocks.shade(base, 0.45f));
                    this.fontRenderer.drawString(d.sections[s], r.x + 4, yy + 1, -2041656);
                    yy += 10;
                }
                yy += this.stackHeight(sec, b, s) + 3;
            }
        }
        this.face(r.x, r.y, r.x + r.w, r.y + r.h, base, d.cat == 0);
        if (d.cat != 0) {
            GuiBlocks.drawRect((int)(r.x + 6), (int)r.y, (int)(r.x + 14), (int)(r.y + 1), (int)-15987958);
        }
        List<Object> tk = this.tokens(b);
        int lineW = 0;
        int line = 0;
        for (Object o : tk) {
            int w;
            int n = w = o instanceof String ? this.fontRenderer.getStringWidth((String)o) : this.chipW(b, -1 - (Integer)o);
            if (lineW > 0 && lineW + w > 210) {
                lineW = 0;
                ++line;
            }
            if (o instanceof String) {
                this.fontRenderer.drawStringWithShadow((String)o, r.x + 4 + lineW, r.y + 3 + line * 12, 0xFFFFFF);
            }
            lineW += w + 4;
        }
    }

    private int layoutHeight(SpellBlocks.Blk b) {
        return this.layout(b, null, 0, 0, 0, 0, false);
    }

    private int stackHeight(List<SpellBlocks.Blk> l, SpellBlocks.Blk parent, int s) {
        return this.stack(l, 0, 0, 0, false);
    }

    private void drawChip(CRect c, int mx, int my) {
        boolean bad;
        SpellBlocks.Chip ch = c.b.def().chips[c.k];
        boolean h = UiKit.in(mx, my, c.x, c.y, c.w, c.h);
        String lab = this.chipLabel(c.b, c.k);
        boolean empty = SpellBlocks.value(c.b, c.k, this.elements()).isEmpty();
        boolean bl = bad = ch.kind == 2 && !GuiBlocks.entOk(c.b.v[c.k], c.flags) || ch.kind == 3 && !GuiBlocks.ptOk(c.b.v[c.k], c.flags) || (ch.kind == 4 || ch.kind == 5) && c.b.v[c.k] >= 0 && !this.learned(c.b.v[c.k]);
        int edge = bad ? -2080704 : (ch.kind == 2 || ch.kind == 3 ? -9647270 : (ch.kind == 4 || ch.kind == 5 ? -995232 : (ch.kind == 1 ? -6647680 : -4153089)));
        int fill = h ? -12962772 : -15198958;
        int ev = c.b.v[c.k];
        if (!(ch.kind != 4 && ch.kind != 5 || ev < 0 || ev >= Magic.ELEMENT_RGB.length || bad)) {
            int er = Magic.ELEMENT_RGB[ev];
            edge = 0xFF000000 | er;
            fill = UiKit.blend(-15462131, 0xFF000000 | er, h ? 0.45f : 0.28f);
        }
        GuiBlocks.pill(c.x, c.y, c.x + c.w, c.y + c.h, edge);
        GuiBlocks.pill(c.x + 1, c.y + 1, c.x + c.w - 1, c.y + c.h - 1, fill);
        GuiBlocks.drawRect((int)(c.x + 2), (int)(c.y + 1), (int)(c.x + c.w - 2), (int)(c.y + 2), (int)(h ? 0x40FFFFFF : 0x18FFFFFF));
        this.fontRenderer.drawString(lab, c.x + 4, c.y + 2, empty ? -7700368 : -1);
    }

    private void drawPopup(int mx, int my) {
        SpellBlocks.Chip c = this.popBlk.def().chips[this.popChip];
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)0.0f, (float)0.0f, (float)300.0f);
        if (c.kind == 1) {
            int[] g = this.stepperGeom();
            GuiBlocks.drawRect((int)(g[0] - 2), (int)(g[1] - 2), (int)(g[0] + 92), (int)(g[1] + 14), (int)-266331112);
            int mul = c.max > 50 ? (GuiBlocks.isCtrlKeyDown() ? 100 : (GuiBlocks.isShiftKeyDown() ? 10 : 1)) : 1;
            String[] lab = new String[]{"-" + 5 * mul, "-" + mul, "+" + mul, "+" + 5 * mul};
            for (int i = 0; i < 4; ++i) {
                int bx = g[0] + (i < 2 ? i * 18 : 54 + (i - 2) * 18);
                boolean h = UiKit.in(mx, my, bx, g[1], 16, 12);
                UiKit.button(this.fontRenderer, bx, g[1], 16, 12, lab[i], true, h ? 1.0f : 0.0f, 14725184);
            }
            String v = String.valueOf(this.popBlk.v[this.popChip]);
            this.fontRenderer.drawStringWithShadow(v, g[0] + 45 - this.fontRenderer.getStringWidth(v) / 2, g[1] + 2, 0xFFFFFF);
            if (c.max > 50) {
                this.fontRenderer.drawStringWithShadow("\u00a78Shift x10  Ctrl x100", g[0], g[1] + 16, 0xFFFFFF);
            }
        } else {
            List<int[]> opts = this.popupOptions();
            int[] g = this.popupGeom(opts.size());
            GuiBlocks.drawRect((int)(g[0] - 1), (int)(g[1] - 1), (int)(g[0] + g[3] * g[4] + 1), (int)(g[1] + g[2] * 11 + 5), (int)-9647270);
            GuiBlocks.drawRect((int)g[0], (int)g[1], (int)(g[0] + g[3] * g[4]), (int)(g[1] + g[2] * 11 + 4), (int)-132376298);
            for (int i = 0; i < opts.size(); ++i) {
                int ox = g[0] + i / g[2] * g[4];
                int oy = g[1] + 2 + i % g[2] * 11;
                boolean cur = this.popBlk.v[this.popChip] == opts.get(i)[0];
                boolean on = opts.get(i)[1] == 1;
                boolean h = UiKit.in(mx, my, ox, oy, g[4], 11);
                if (cur || h && on) {
                    GuiBlocks.drawRect((int)(ox + 1), (int)oy, (int)(ox + g[4] - 1), (int)(oy + 11), (int)(cur ? -12953030 : -13422550));
                }
                this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", this.optionLabel(c, opts.get(i)[0]), g[4] - 6), ox + 4, oy + 2, on ? 0xFFFFFF : 5918792);
            }
        }
        GlStateManager.popMatrix();
    }

    private void drawRight(int mx, int my, SpellGraph g) {
        int px = this.width - 132 - 4;
        UiKit.inset(px - 2, this.ct() - 1, 136, this.ch() + 2, -15987958);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", this.names[this.slot], 128), px + 2, this.ct() + 3, 16769930);
        int top = this.ct() + 16;
        int bottom = this.btnY(0) - 6;
        if (this.nodesOnly) {
            this.fontRenderer.drawSplitString("\u00a77Made in Node mode.", px + 2, top, 128, 0xFFFFFF);
            boolean h = UiKit.in(mx, my, px, this.ct() + 60, 132, 14);
            UiKit.button(this.fontRenderer, px, this.ct() + 60, 132, 14, "Start over as blocks", true, h ? 1.0f : 0.0f, 14725184);
        } else {
            this.fontRenderer.drawString("Reads like:", px + 2, top, 13148240);
            String text = SpellBlocks.describe(this.tree(), this.elements());
            int y = top + 11;
            List lines = this.fontRenderer.listFormattedStringToWidth("\u00a77" + text, 128);
            for (int i = 0; i < lines.size() && y + 9 <= bottom; ++i) {
                boolean last = y + 18 > bottom && i < lines.size() - 1;
                this.fontRenderer.drawString(last ? UiKit.fit(this.fontRenderer, "", (String)lines.get(i), 116) + "..." : (String)lines.get(i), px + 2, y, 0xFFFFFF);
                y += 9;
                if (last) break;
            }
        }
        for (int i = 0; i < BTN.length; ++i) {
            boolean on;
            boolean h = UiKit.in(mx, my, px, this.btnY(i), 132, 14);
            boolean bl = on = i != 3 || this.dirty[this.slot];
            int accent = i == 1 ? 11563263 : (i == 3 ? 8374330 : (i == 5 ? 0xE05050 : 14725184));
            UiKit.button(this.fontRenderer, px, this.btnY(i), 132, 14, i == 3 && !this.dirty[this.slot] ? "Saved" : BTN[i], on, h ? 1.0f : 0.0f, accent);
        }
        if (Minecraft.getSystemTime() < this.msgUntil || g != null && g.check(this.magic(), Math.max(1, GuiWeave.data.getInteger("runes"))) != null) {
            String m = Minecraft.getSystemTime() < this.msgUntil ? this.msg : "\u00a7c" + g.check(this.magic(), Math.max(1, GuiWeave.data.getInteger("runes")));
            List<String> ml = this.fontRenderer.listFormattedStringToWidth(m, this.cw() - 8);
            int y = this.ct() + this.ch() - 4 - ml.size() * 9;
            GuiBlocks.drawRect((int)this.cl(), (int)(y - 2), (int)(this.cl() + this.cw()), (int)(this.ct() + this.ch()), (int)-535818998);
            for (String l : ml) {
                this.fontRenderer.drawString(l, this.cl() + 4, y, 0xFFFFFF);
                y += 9;
            }
        }
    }

    private void scissor(int x, int y, int w, int h) {
        int sf = new ScaledResolution(this.mc).getScaleFactor();
        GL11.glEnable((int)3089);
        GL11.glScissor((int)(x * sf), (int)(this.mc.displayHeight - (y + h) * sf), (int)Math.max(0, w * sf), (int)Math.max(0, h * sf));
    }

    private static int darker(int rgb) {
        int r = (rgb >> 16 & 0xFF) * 2 / 5;
        int g = (rgb >> 8 & 0xFF) * 2 / 5;
        int b = (rgb & 0xFF) * 2 / 5;
        return r << 16 | g << 8 | b;
    }

    private static int shade(int rgb, float k) {
        int d = GuiBlocks.darker(rgb);
        return UiKit.blend(0xFF000000 | d, 0xFF000000 | rgb, k);
    }

    private static int lighter(int rgb) {
        int r = Math.min(255, (rgb >> 16 & 0xFF) + 60);
        int g = Math.min(255, (rgb >> 8 & 0xFF) + 60);
        int b = Math.min(255, (rgb & 0xFF) + 60);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void pill(int x, int y, int x2, int y2, int col) {
        GuiBlocks.drawRect((int)(x + 1), (int)y, (int)(x2 - 1), (int)y2, (int)col);
        GuiBlocks.drawRect((int)x, (int)(y + 1), (int)(x + 1), (int)(y2 - 1), (int)col);
        GuiBlocks.drawRect((int)(x2 - 1), (int)(y + 1), (int)x2, (int)(y2 - 1), (int)col);
    }

    private void face(int x, int y, int x2, int y2, int base, boolean hat) {
        GuiBlocks.pill(x + 1, y + 1, x2 + 1, y2 + 1, 0x70000000);
        if (hat) {
            GuiBlocks.pill(x + 2, y - 3, x + 30, y + 1, GuiBlocks.shade(base, 0.85f));
            GuiBlocks.drawRect((int)(x + 3), (int)(y - 3), (int)(x + 29), (int)(y - 2), (int)GuiBlocks.lighter(base));
        }
        GuiBlocks.pill(x, y, x2, y2, GuiBlocks.shade(base, 0.55f));
        this.drawGradientRect(x + 1, y + 1, x2 - 1, y2 - 1, GuiBlocks.shade(base, 0.75f), GuiBlocks.shade(base, 0.4f));
        GuiBlocks.drawRect((int)(x + 1), (int)y, (int)(x2 - 1), (int)(y + 1), (int)GuiBlocks.lighter(base));
        GuiBlocks.drawRect((int)(x + 1), (int)(y2 - 1), (int)(x2 - 1), (int)y2, (int)(0xFF000000 | GuiBlocks.darker(GuiBlocks.darker(base))));
    }

    private void dots(int x, int y, int w, int h) {
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        for (int yy = y + 6; yy < y + h; yy += 12) {
            for (int xx = x + 6; xx < x + w; xx += 12) {
                b.pos(xx, yy + 1, 0.0).color(1.0f, 1.0f, 1.0f, 0.09f).endVertex();
                b.pos(xx + 1, yy + 1, 0.0).color(1.0f, 1.0f, 1.0f, 0.09f).endVertex();
                b.pos(xx + 1, yy, 0.0).color(1.0f, 1.0f, 1.0f, 0.09f).endVertex();
                b.pos(xx, yy, 0.0).color(1.0f, 1.0f, 1.0f, 0.09f).endVertex();
            }
        }
        t.draw();
        GlStateManager.enableTexture2D();
    }

    private static final class Slot {
        List<SpellBlocks.Blk> list;
        int index;
        int x;
        int y;
        int w;
        int flags;

        private Slot() {
        }
    }

    private static final class CRect {
        SpellBlocks.Blk b;
        int k;
        int x;
        int y;
        int w;
        int h;
        int flags;

        private CRect() {
        }
    }

    private static final class BRect {
        SpellBlocks.Blk b;
        List<SpellBlocks.Blk> list;
        int index;
        int x;
        int y;
        int w;
        int h;
        int flags;

        private BRect() {
        }
    }
}

