/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Keyboard
 *  org.lwjgl.input.Mouse
 *  org.lwjgl.opengl.GL11
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.GuiBlocks;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.SkillNet;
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
public class GuiWeave
extends GuiScreen {
    private static final int TOP = 34;
    private static final int BOTTOM = 22;
    private static final int RIGHT = 140;
    private static final int ROW = 10;
    private static final int HEAD = 13;
    public static NBTTagCompound data = new NBTTagCompound();
    private final SpellGraph[] edit = new SpellGraph[6];
    private final boolean[] dirty = new boolean[6];
    private final List<NBTTagCompound> undo = new ArrayList<NBTTagCompound>();
    private int slot;
    private boolean pageMode;
    private SpellGraph g;
    private float camX = -20.0f;
    private float camY = -20.0f;
    private float zoom = 1.0f;
    private int sel = -1;
    private int cat = 3;
    private int listScroll;
    private int dragNode = -1;
    private int wireFrom = -1;
    private int wireOut = -1;
    private float dragDX;
    private float dragDY;
    private boolean panning;
    private boolean templates;
    private boolean escArmed;
    private int lastMX;
    private int lastMY;
    private String msg = "";
    private int msgColor = 0xFFFFFF;
    private long msgUntil;
    /** Slot sent to the server and not yet confirmed (-1: none), and when it was sent. */
    private int pendingSlot = -1;
    private long pendingAt;
    private GuiTextField name;
    private static final String[] BTN_SPELL = new String[]{"Save", "Revert", "Templates", "Copy", "Paste", "Print", "Blocks", "Close"};
    /** A woven domain is personal: no copy, paste, print or block view. */
    private static final String[] BTN_DOMAIN = new String[]{"Save", "Revert", "Templates", "Clear", "Close"};
    /** What the server sent for the Domain screen and the domain weave (MsgWeave mode 1). */
    public static NBTTagCompound dom = new NBTTagCompound();
    /** Editing a woven domain (slots 0-2) instead of a spell. */
    private boolean domain;
    private String[] BTN = BTN_SPELL;

    public GuiWeave(int slot) {
        this.slot = slot;
        this.load();
        this.g = this.edit[slot];
    }

    private GuiWeave(int slot, boolean domain) {
        this.domain = domain;
        this.BTN = BTN_DOMAIN;
        this.slot = slot;
        this.load();
        this.g = this.edit[slot];
        this.cat = SpellGraph.RULE;
    }

    public static GuiWeave forDomain(int slot) {
        return new GuiWeave(Math.max(0, Math.min(2, slot)), true);
    }

    public static void receiveDomain(NBTTagCompound t) {
        dom = t;
        GuiScreen cur = Minecraft.getMinecraft().currentScreen;
        if (cur instanceof GuiWeave && ((GuiWeave)cur).domain) {
            ((GuiWeave)cur).reloadClean();
        } else if (cur instanceof GuiDomain) {
            ((GuiDomain)cur).refresh();
        }
    }

    private static SpellGraph blankDomain() {
        SpellGraph g = new SpellGraph();
        g.name = "My Domain";
        g.add(SpellGraph.SHELL, 0, 0);
        return g;
    }

    private NBTTagCompound src() {
        return this.domain ? dom : data;
    }

    private String key(int i) {
        return (this.domain ? "w" : "g") + i;
    }

    private int slots() {
        return this.domain ? 3 : 6;
    }

    private String[] cats() {
        return this.domain ? SpellGraph.CAT : Arrays.copyOf(SpellGraph.CAT, 4);
    }

    private int tabW() {
        return 140 / this.cats().length;
    }

    private String checkNow() {
        return this.domain ? this.g.checkDomain(this.magic()) : this.g.check(this.magic(), Math.max(1, data.getInteger("runes")));
    }

    public static GuiWeave forPage(NBTTagCompound page) {
        GuiWeave w = new GuiWeave(0);
        w.pageMode = true;
        w.edit[0] = w.g = SpellGraph.fromNBT(page.getCompoundTag("g"));
        w.dirty[0] = true;
        w.say("\u00a7dBlueprint by " + page.getString("author") + ": pick a slot (1-6) and Save to learn it.", 0xFFFFFF);
        return w;
    }

    public static void receive(NBTTagCompound t) {
        data = t;
        GuiScreen cur = Minecraft.getMinecraft().currentScreen;
        if (cur instanceof GuiWeave && !((GuiWeave)cur).domain) {
            ((GuiWeave)cur).reloadClean();
        } else if (cur instanceof GuiBlocks) {
            ((GuiBlocks)cur).reloadClean();
        }
    }

    private void load() {
        for (int i = 0; i < this.slots(); ++i) {
            if (this.domain) {
                this.edit[i] = dom.hasKey("w" + i) ? SpellGraph.fromNBT(dom.getCompoundTag("w" + i)) : GuiWeave.blankDomain();
                continue;
            }
            this.edit[i] = data.hasKey("g" + i) ? SpellGraph.fromNBT(data.getCompoundTag("g" + i)) : SpellGraph.template(0);
        }
    }

    private void reloadClean() {
        if (this.pendingSlot >= 0) {
            // the server only sends the weave back after a save it accepted
            this.dirty[this.pendingSlot] = false;
            this.say("\u00a7a" + (this.domain ? "Domain " : "Spell ") + (this.pendingSlot + 1) + " saved.", 0xFFFFFF);
            this.pendingSlot = -1;
        }
        for (int i = 0; i < this.slots(); ++i) {
            if (this.dirty[i] || !this.src().hasKey(this.key(i))) continue;
            this.edit[i] = SpellGraph.fromNBT(this.src().getCompoundTag(this.key(i)));
        }
        this.g = this.edit[this.slot];
        if (this.name != null && !this.name.isFocused()) {
            this.name.setText(this.g.name);
        }
    }

    public static int masteryOf(int slot) {
        int n = data.getInteger("mx" + slot);
        int lv = 1;
        for (int i = 0; i < Magic.MASTERY.length; ++i) {
            if (n < Magic.MASTERY[i]) continue;
            lv = i + 1;
        }
        return lv;
    }

    public static SpellGraph savedGraph(int slot) {
        return data.hasKey("g" + slot) ? SpellGraph.fromNBT(data.getCompoundTag("g" + slot)) : null;
    }

    public static GuiWeave editing(int slot, SpellGraph g, boolean dirty) {
        GuiWeave w = new GuiWeave(slot);
        if (g != null) {
            w.edit[slot] = g.copy();
            w.g = w.edit[slot];
            w.dirty[slot] = dirty;
        }
        return w;
    }

    private int open() {
        if (this.domain) {
            return dom.getInteger("slots");
        }
        return data.hasKey("open") ? data.getInteger("open") : 1;
    }

    /** Magic for a spell; the best main stat of a maxed path for a domain. */
    private int magic() {
        return this.domain ? dom.getInteger("stat") : data.getInteger("magic");
    }

    private void say(String s, int color) {
        this.msg = s;
        this.msgColor = color;
        this.msgUntil = Minecraft.getSystemTime() + 5000L;
    }

    private void changed() {
        this.dirty[this.slot] = true;
        this.g.blocks = null;
    }

    private void snapshot() {
        this.undo.add(this.g.toNBT());
        if (this.undo.size() > 40) {
            this.undo.remove(0);
        }
    }

    private int cl() {
        return 6;
    }

    private int ct() {
        return 38;
    }

    private int cw() {
        return this.width - 140 - 16;
    }

    private int ch() {
        return this.height - 34 - 22 - 14;
    }

    private boolean inCanvas(int mx, int my) {
        return mx >= this.cl() && mx < this.cl() + this.cw() && my >= this.ct() && my < this.ct() + this.ch();
    }

    private float wx(int mx) {
        return (float)(mx - this.cl()) / this.zoom + this.camX;
    }

    private float wy(int my) {
        return (float)(my - this.ct()) / this.zoom + this.camY;
    }

    private int nodeW(SpellGraph.Node n) {
        SpellGraph.Def d = n.def();
        int w = this.fontRenderer.getStringWidth(d.name) + 18;
        int rows = Math.max(d.in.length, d.out.length);
        for (int r = 0; r < rows; ++r) {
            int a = r < d.in.length ? this.fontRenderer.getStringWidth(d.inName[r]) : 0;
            int b = r < d.out.length ? this.fontRenderer.getStringWidth(d.outName[r]) : 0;
            w = Math.max(w, a + b + 26);
        }
        for (String l : this.summary(n)) {
            w = Math.max(w, this.fontRenderer.getStringWidth(l) + 12);
        }
        return Math.max(70, w);
    }

    private int nodeH(SpellGraph.Node n) {
        SpellGraph.Def d = n.def();
        return 13 + Math.max(d.in.length, d.out.length) * 10 + this.summary(n).size() * 10 + 4;
    }

    private int pinY(SpellGraph.Node n, int row) {
        return n.y + 13 + row * 10 + 5;
    }

    private List<String> summary(SpellGraph.Node n) {
        ArrayList<String> out = new ArrayList<String>();
        SpellGraph.Def d = n.def();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < d.params.length; ++i) {
            String part;
            String v = this.show(n, i);
            String string = part = d.params[i].labels != null ? v : d.params[i].name + " " + v;
            if (n.type == 40 && (i == 2 && n.p[2] < 0 || i >= 6 && n.p[i] < 0)) continue;
            if (sb.length() + part.length() > 22) {
                out.add(sb.toString());
                sb.setLength(0);
            }
            sb.append(sb.length() > 0 ? ", " : "").append(part);
        }
        if (sb.length() > 0) {
            out.add(sb.toString());
        }
        return out.size() > 3 ? out.subList(0, 3) : out;
    }

    private String show(SpellGraph.Node n, int i) {
        SpellGraph.Param pa = n.def().params[i];
        int v = n.p[i];
        if (n.type == 48) {
            int[] ranks = data.getIntArray("arts");
            int rk = v < ranks.length ? ranks[v] : 0;
            return pa.show(v) + (rk > 0 ? " " + (new String[]{"I", "II", "III"})[Math.min(2, rk - 1)] : " (not learned)");
        }
        if (pa.labels != null && pa.labels.length > 0 && pa.labels[pa.labels.length - 1].startsWith("Element")) {
            if (v < 0) {
                return "none";
            }
            int[] el = PowerHud.elements();
            int e = v < 8 ? el[v] : -1;
            return e >= 0 ? Magic.ELEMENT_NAME[e] : "Element " + (v + 1) + " (empty)";
        }
        return pa.show(v);
    }

    private int nodeAt(float x, float y) {
        for (int i = this.g.nodes.size() - 1; i >= 0; --i) {
            SpellGraph.Node n = this.g.nodes.get(i);
            if (!(x >= (float)n.x) || !(x <= (float)(n.x + this.nodeW(n))) || !(y >= (float)n.y) || !(y <= (float)(n.y + this.nodeH(n)))) continue;
            return i;
        }
        return -1;
    }

    private int[] outAt(float x, float y) {
        for (int i = this.g.nodes.size() - 1; i >= 0; --i) {
            SpellGraph.Node n = this.g.nodes.get(i);
            int w = this.nodeW(n);
            for (int k = 0; k < n.def().out.length; ++k) {
                if (!(Math.abs(x - (float)(n.x + w)) <= 5.0f) || !(Math.abs(y - (float)this.pinY(n, k)) <= 5.0f)) continue;
                return new int[]{i, k};
            }
        }
        return null;
    }

    private int[] inAt(float x, float y) {
        for (int i = this.g.nodes.size() - 1; i >= 0; --i) {
            SpellGraph.Node n = this.g.nodes.get(i);
            for (int k = 0; k < n.def().in.length; ++k) {
                if (!(Math.abs(x - (float)n.x) <= 5.0f) || !(Math.abs(y - (float)this.pinY(n, k)) <= 5.0f)) continue;
                return new int[]{i, k};
            }
        }
        return null;
    }

    public void initGui() {
        Keyboard.enableRepeatEvents((boolean)true);
        this.name = new GuiTextField(0, this.fontRenderer, 196, 7, 110, 12);
        this.name.setMaxStringLength(24);
        this.name.setText(this.g.name);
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
            if (!this.name.getText().equals(this.g.name)) {
                this.g.name = this.name.getText();
                this.dirty[this.slot] = true;
            }
            return;
        }
        if (key == 1) {
            if (this.templates) {
                this.templates = false;
                return;
            }
            boolean any = false;
            for (boolean b : this.dirty) {
                any |= b;
            }
            if (any && !this.escArmed) {
                this.escArmed = true;
                this.say("\u00a7eUnsaved changes: press Esc again to close without saving.", 0xFFFFFF);
                return;
            }
            this.mc.displayGuiScreen(null);
            return;
        }
        this.escArmed = false;
        if ((key == 211 || key == 14) && this.sel >= 0) {
            this.snapshot();
            this.g.remove(this.sel);
            this.sel = -1;
            this.changed();
            return;
        }
        if (key == 44 && GuiWeave.isCtrlKeyDown() && !this.undo.isEmpty()) {
            this.edit[this.slot] = SpellGraph.fromNBT(this.undo.remove(this.undo.size() - 1));
            this.g = this.edit[this.slot];
            this.sel = -1;
            this.changed();
        }
    }

    protected void mouseClicked(int mx, int my, int button) throws IOException {
        this.lastMX = mx;
        this.lastMY = my;
        this.name.mouseClicked(mx, my, button);
        if (this.templates && this.domain) {
            for (int i = 0; i < DomainTemplates.NAME.length; ++i) {
                if (!UiKit.in(mx, my, this.tplX(i), this.tplY(i), 132, 13)) continue;
                this.snapshot();
                this.edit[this.slot] = DomainTemplates.build(i);
                this.g = this.edit[this.slot];
                this.name.setText(this.g.name);
                this.sel = -1;
                this.camX = -20.0f;
                this.camY = -20.0f;
                this.dirty[this.slot] = true;
                UiKit.click();
            }
            this.templates = false;
            return;
        }
        if (this.templates) {
            for (int i = 0; i < SpellGraph.TEMPLATE.length; ++i) {
                if (!UiKit.in(mx, my, this.tplX(i), this.tplY(i), 132, 13)) continue;
                this.snapshot();
                SpellBlocks.Tree bt = SpellBlocks.template(i);
                SpellBlocks.fitElements(bt, PowerHud.elements());
                this.edit[this.slot] = SpellBlocks.compile(bt, SpellGraph.TEMPLATE[i]);
                this.g = this.edit[this.slot];
                this.name.setText(this.g.name);
                this.sel = -1;
                this.camX = -20.0f;
                this.camY = -20.0f;
                this.dirty[this.slot] = true;
                UiKit.click();
            }
            this.templates = false;
            return;
        }
        for (int t = 0; t < this.slots(); ++t) {
            if (!UiKit.in(mx, my, 8 + t * 30, 6, 28, 14)) continue;
            if (t >= this.open() && this.domain) {
                this.say("\u00a77Weave slot " + (t + 1) + " opens with your " + (t + 1) + (t == 1 ? "nd" : "rd") + " maxed path (element, weapon, martial style, beast form).", 0xFFFFFF);
            } else if (t >= this.open()) {
                this.say("\u00a77Spell " + (t + 1) + " opens at " + Magic.SPELL_MAGIC[t] + " Magic.", 0xFFFFFF);
            } else if (this.pageMode) {
                SpellGraph bp = this.g;
                this.edit[this.slot] = GuiWeave.savedGraph(this.slot);
                this.dirty[this.slot] = false;
                this.edit[t] = bp;
                this.dirty[t] = true;
                this.slot = t;
                this.g = bp;
            } else {
                this.slot = t;
                this.g = this.edit[t];
                this.name.setText(this.g.name);
                this.sel = -1;
                this.undo.clear();
            }
            UiKit.click();
            return;
        }
        if (this.bottomClick(mx, my)) {
            return;
        }
        if (this.rightClick(mx, my, button)) {
            return;
        }
        if (!this.inCanvas(mx, my)) {
            return;
        }
        float x = this.wx(mx);
        float y = this.wy(my);
        if (button == 1) {
            int[] ip = this.inAt(x, y);
            if (ip != null && this.g.nodes.get((int)ip[0]).link[ip[1]] >= 0) {
                this.snapshot();
                this.g.nodes.get((int)ip[0]).link[ip[1]] = -1;
                this.changed();
                return;
            }
            int n = this.nodeAt(x, y);
            if (n >= 0) {
                this.snapshot();
                this.g.remove(n);
                this.sel = -1;
                this.changed();
            }
            return;
        }
        if (button != 0) {
            return;
        }
        int[] op = this.outAt(x, y);
        if (op != null) {
            this.wireFrom = op[0];
            this.wireOut = op[1];
            return;
        }
        int[] ip = this.inAt(x, y);
        if (ip != null && this.g.nodes.get((int)ip[0]).link[ip[1]] >= 0) {
            this.snapshot();
            int l = this.g.nodes.get((int)ip[0]).link[ip[1]];
            this.g.nodes.get((int)ip[0]).link[ip[1]] = -1;
            this.wireFrom = l / 16;
            this.wireOut = l % 16;
            this.changed();
            return;
        }
        int n = this.nodeAt(x, y);
        if (n >= 0) {
            this.sel = n;
            this.snapshot();
            this.dragNode = n;
            this.dragDX = x - (float)this.g.nodes.get((int)n).x;
            this.dragDY = y - (float)this.g.nodes.get((int)n).y;
            return;
        }
        this.sel = -1;
        this.panning = true;
    }

    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (this.dragNode >= 0 && this.dragNode < this.g.nodes.size()) {
            SpellGraph.Node n = this.g.nodes.get(this.dragNode);
            int nx = Math.round(this.wx(mx) - this.dragDX);
            int ny = Math.round(this.wy(my) - this.dragDY);
            if (nx != n.x || ny != n.y) {
                n.x = nx;
                n.y = ny;
                this.dirty[this.slot] = true;
            }
        } else if (this.panning) {
            this.camX -= (float)(mx - this.lastMX) / this.zoom;
            this.camY -= (float)(my - this.lastMY) / this.zoom;
        }
        this.lastMX = mx;
        this.lastMY = my;
    }

    protected void mouseReleased(int mx, int my, int state) {
        int[] ip;
        if (this.wireFrom >= 0 && this.inCanvas(mx, my) && (ip = this.inAt(this.wx(mx), this.wy(my))) != null && ip[0] != this.wireFrom) {
            SpellGraph.Node to = this.g.nodes.get(ip[0]);
            SpellGraph.Def sd = this.g.nodes.get(this.wireFrom).def();
            if (sd.out[this.wireOut] == to.def().in[ip[1]]) {
                this.snapshot();
                int old = to.link[ip[1]];
                to.link[ip[1]] = this.wireFrom * 16 + this.wireOut;
                if (this.g.cyclic()) {
                    to.link[ip[1]] = old;
                    this.say("\u00a7cThat would make a loop: use Repeat instead.", 0xFFFFFF);
                } else {
                    this.changed();
                }
            } else {
                this.say("\u00a7cA " + SpellGraph.PIN_NAME[sd.out[this.wireOut]] + " pin cannot go into a " + SpellGraph.PIN_NAME[to.def().in[ip[1]]] + " pin.", 0xFFFFFF);
            }
        }
        this.wireFrom = -1;
        this.dragNode = -1;
        this.panning = false;
    }

    public void handleMouseInput() throws IOException {
        int my;
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        int mx = Mouse.getEventX() * this.width / this.mc.displayWidth;
        if (this.inCanvas(mx, my = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1)) {
            float bx = this.wx(mx);
            float by = this.wy(my);
            this.zoom = Math.max(0.5f, Math.min(1.6f, this.zoom * (wheel > 0 ? 1.12f : 0.89285713f)));
            this.camX = bx - (float)(mx - this.cl()) / this.zoom;
            this.camY = by - (float)(my - this.ct()) / this.zoom;
        } else if (mx >= this.width - 140 - 6) {
            this.listScroll = Math.max(0, this.listScroll + (wheel > 0 ? -1 : 1));
        }
    }

    private int px() {
        return this.width - 140 - 6;
    }

    private List<SpellGraph.Def> catList() {
        ArrayList<SpellGraph.Def> l = new ArrayList<SpellGraph.Def>();
        int ctx = this.domain ? SpellGraph.IN_DOMAIN : SpellGraph.IN_SPELL;
        for (SpellGraph.Def d : SpellGraph.LIST) {
            if (d.cat != this.cat || (d.ctx & ctx) == 0) continue;
            l.add(d);
        }
        return l;
    }

    private int listRows() {
        return Math.max(3, (this.height / 2 - 34 - 24) / 12);
    }

    private boolean rightClick(int mx, int my, int button) {
        int px = this.px();
        int py = 38;
        if (mx < px) {
            return false;
        }
        for (int c = 0; c < this.cats().length; ++c) {
            if (!UiKit.in(mx, my, px + c * this.tabW(), py, this.tabW() - 1, 13)) continue;
            this.cat = c;
            this.listScroll = 0;
            UiKit.click();
            return true;
        }
        List<SpellGraph.Def> l = this.catList();
        int rows = this.listRows();
        this.listScroll = Math.min(this.listScroll, Math.max(0, l.size() - rows));
        for (int r = 0; r < rows && r + this.listScroll < l.size(); ++r) {
            if (button != 0 || !UiKit.in(mx, my, px, py + 16 + r * 12, 140, 11)) continue;
            SpellGraph.Def d = l.get(r + this.listScroll);
            if (this.g.nodes.size() >= 64) {
                this.say("\u00a7cMax 64 nodes (values included).", 0xFFFFFF);
                return true;
            }
            if (d.cat != 2 && d.cat != 4 && d.id != 15 && this.g.used() >= SpellGraph.maxNodes(this.magic())) {
                this.say("\u00a7cBlock limit " + SpellGraph.maxNodes(this.magic()) + " (one more every " + 8 + (this.domain ? " of your main stat)." : " Magic)."), 0xFFFFFF);
                return true;
            }
            this.snapshot();
            int nx = Math.round(this.camX + (float)this.cw() / 2.0f / this.zoom - 40.0f + (float)(this.g.nodes.size() % 5 * 8));
            int ny = Math.round(this.camY + (float)this.ch() / 2.0f / this.zoom - 20.0f + (float)(this.g.nodes.size() % 5 * 8));
            this.g.add(d.id, nx, ny);
            this.sel = this.g.nodes.size() - 1;
            this.changed();
            UiKit.click();
            return true;
        }
        if (button == 0 && this.sel >= 0 && this.sel < this.g.nodes.size()) {
            int y;
            SpellGraph.Node n = this.g.nodes.get(this.sel);
            SpellGraph.Def d = n.def();
            int iy = this.inspectorY() + 30;
            for (int i = 0; i < d.params.length && (y = iy + i * 13) <= this.height - 22 - 16; ++i) {
                int step = GuiWeave.isCtrlKeyDown() ? 100 : (GuiWeave.isShiftKeyDown() ? 10 : 1);
                SpellGraph.Param pa = d.params[i];
                if (UiKit.in(mx, my, px + 140 - 30, y, 12, 11)) {
                    this.snapshot();
                    n.p[i] = pa.labels != null && n.p[i] <= pa.min ? pa.max : Math.max(pa.min, n.p[i] - step);
                    this.changed();
                    UiKit.click();
                    return true;
                }
                if (!UiKit.in(mx, my, px + 140 - 15, y, 12, 11)) continue;
                this.snapshot();
                n.p[i] = pa.labels != null && n.p[i] >= pa.max ? pa.min : Math.min(pa.max, n.p[i] + step);
                this.changed();
                UiKit.click();
                return true;
            }
        }
        return true;
    }

    private int inspectorY() {
        return 56 + this.listRows() * 12 + 6;
    }

    private int btnW() {
        return Math.max(40, Math.min(72, (this.width - 170) / BTN.length - 4));
    }

    private int btnX(int i) {
        return 6 + i * (this.btnW() + 4);
    }

    private boolean bottomClick(int mx, int my) {
        int y = this.height - 22;
        for (int i = 0; i < BTN.length; ++i) {
            if (!UiKit.in(mx, my, this.btnX(i), y, this.btnW(), 16)) continue;
            UiKit.click();
            if (this.domain) {
                this.domainButton(BTN[i]);
                return true;
            }
            switch (i) {
                case 0: {
                    String bad = this.g.check(this.magic(), Math.max(1, data.getInteger("runes")));
                    if (bad != null) {
                        this.say("\u00a7c" + bad, 0xFFFFFF);
                        break;
                    }
                    if (this.slot >= this.open()) {
                        this.say("\u00a77Spell " + (this.slot + 1) + " is locked.", 0xFFFFFF);
                        break;
                    }
                    SkillNet.NET.sendToServer(new SkillNet.MsgWeaveSave(this.slot, this.g.toNBT()));
                    this.pendingSlot = this.slot;
                    this.pendingAt = Minecraft.getSystemTime();
                    if (!this.pageMode) break;
                    this.pageMode = false;
                    break;
                }
                case 1: {
                    if (!data.hasKey("g" + this.slot)) break;
                    this.snapshot();
                    this.edit[this.slot] = SpellGraph.fromNBT(data.getCompoundTag("g" + this.slot));
                    this.g = this.edit[this.slot];
                    this.name.setText(this.g.name);
                    this.dirty[this.slot] = false;
                    this.sel = -1;
                    break;
                }
                case 2: {
                    this.templates = true;
                    break;
                }
                case 3: {
                    String code = this.g.toCode();
                    if (code.isEmpty()) {
                        this.say("\u00a7cCould not encode spell.", 0xFFFFFF);
                        break;
                    }
                    GuiWeave.setClipboardString((String)code);
                    this.say("\u00a7aCopied UA2: spell code to clipboard!", 0xFFFFFF);
                    break;
                }
                case 4: {
                    SpellGraph imp = SpellGraph.fromCode(GuiWeave.getClipboardString());
                    if (imp == null) {
                        this.say("\u00a7cClipboard does not hold a valid UA2: spell code.", 0xFFFFFF);
                        break;
                    }
                    this.snapshot();
                    this.edit[this.slot] = imp;
                    this.g = this.edit[this.slot];
                    this.name.setText(this.g.name);
                    this.sel = -1;
                    this.dirty[this.slot] = true;
                    this.say("\u00a7aImported \u00a7f" + this.g.name + "\u00a7a \u2014 press Save to keep.", 0xFFFFFF);
                    break;
                }
                case 5: {
                    if (this.dirty[this.slot]) {
                        this.say("\u00a7eSave the spell first, then print its blueprint (needs 1 paper).", 0xFFFFFF);
                        break;
                    }
                    SkillNet.NET.sendToServer(new SkillNet.MsgAct(6, this.slot, ""));
                    break;
                }
                case 6: {
                    if (this.g.blocks == null) {
                        this.say("\u00a77Edited as nodes: there is no block view (Templates start a new block spell).", 0xFFFFFF);
                        break;
                    }
                    this.mc.displayGuiScreen(GuiBlocks.from(this.slot, this.g, this.dirty[this.slot]));
                    break;
                }
                default: {
                    this.mc.displayGuiScreen(null);
                }
            }
            return true;
        }
        return false;
    }

    private void domainButton(String b) {
        switch (b) {
            case "Save": {
                String bad = this.checkNow();
                if (bad != null) {
                    this.say("\u00a7c" + bad, 0xFFFFFF);
                    return;
                }
                if (this.slot >= this.open()) {
                    this.say("\u00a77Weave slot " + (this.slot + 1) + " is locked.", 0xFFFFFF);
                    return;
                }
                SkillNet.NET.sendToServer(new SkillNet.MsgWeaveSave(100 + this.slot, this.g.toNBT()));
                this.pendingSlot = this.slot;
                this.pendingAt = Minecraft.getSystemTime();
                return;
            }
            case "Revert": {
                this.snapshot();
                this.edit[this.slot] = dom.hasKey("w" + this.slot) ? SpellGraph.fromNBT(dom.getCompoundTag("w" + this.slot)) : GuiWeave.blankDomain();
                this.g = this.edit[this.slot];
                this.name.setText(this.g.name);
                this.dirty[this.slot] = false;
                this.sel = -1;
                return;
            }
            case "Templates": {
                this.templates = true;
                return;
            }
            case "Clear": {
                if (!dom.hasKey("w" + this.slot)) {
                    this.snapshot();
                    this.edit[this.slot] = GuiWeave.blankDomain();
                    this.g = this.edit[this.slot];
                    this.name.setText(this.g.name);
                    this.sel = -1;
                    return;
                }
                if (!this.escArmed) {
                    this.escArmed = true;
                    this.say("\u00a7eClick Clear again to delete this woven domain.", 0xFFFFFF);
                    return;
                }
                this.escArmed = false;
                SkillNet.NET.sendToServer(new SkillNet.MsgWeaveSave(100 + this.slot, new SpellGraph().toNBT()));
                this.edit[this.slot] = GuiWeave.blankDomain();
                this.g = this.edit[this.slot];
                this.name.setText(this.g.name);
                this.dirty[this.slot] = false;
                this.sel = -1;
                return;
            }
            default: {
                this.mc.displayGuiScreen(new GuiDomain());
            }
        }
    }

    /** The info line of a woven domain: blocks, law points, upkeep and what it does. */
    private String domainInfo() {
        int max = SpellGraph.maxNodes(this.magic());
        int w = this.g.domainPoints();
        int b = dom.hasKey("budget") ? dom.getInteger("budget") : SpellGraph.domainBudget(this.magic());
        float pct = (dom.hasKey("eventMana") ? dom.getInteger("eventMana") : 50) / 100.0f * (dom.hasKey("cm") ? dom.getFloat("cm") : 1.0f);
        StringBuilder ev = new StringBuilder();
        for (int i = 0; i < this.g.nodes.size(); ++i) {
            SpellGraph.Node n = this.g.nodes.get(i);
            if (n.def().cat != 0 || n.type == SpellGraph.D_EXPAND) continue;
            ev.append(ev.length() > 0 ? ", " : "").append(n.def().name).append(" \u00a7b").append(Math.round(this.g.eventCost(i) * pct)).append("\u00a77");
        }
        return "Blocks " + (this.g.used() > max ? "\u00a7c" : "\u00a7f") + this.g.used() + "\u00a77/" + max + "   Law points " + (w > b ? "\u00a7c" : "\u00a7d") + w + "\u00a77/" + b
                + "   Strength \u00a7fx" + String.format("%.2f", Math.max(0.1f, 1.0f - w / 150.0f)) + "\u00a77   Cooldown \u00a7f+" + Math.round(w * 1.5f) + "s\u00a77"
                + (ev.length() > 0 ? "   Mana per run: " + ev : "");
    }

    public void drawScreen(int mx, int my, float pt) {
        GuiWeave.drawRect((int)0, (int)0, (int)this.width, (int)this.height, (int)-535818998);
        for (int t = 0; t < this.slots(); ++t) {
            boolean th;
            boolean locked = t >= this.open();
            boolean cur = t == this.slot;
            boolean bl = th = !locked && UiKit.in(mx, my, 8 + t * 30, 6, 28, 14);
            GuiWeave.pill(8 + t * 30, 6, 36 + t * 30, 20, cur ? -2052032 : (locked ? -14673390 : (th ? -7704512 : -12832220)));
            this.drawGradientRect(9 + t * 30, 7, 35 + t * 30, 19, locked ? -15593717 : (cur ? -11912676 : -14015720), locked ? -15988216 : (cur ? -14410738 : -15462131));
            if (cur) {
                GuiWeave.drawRect((int)(12 + t * 30), (int)18, (int)(32 + t * 30), (int)19, (int)-7286);
            }
            String lab = locked ? (this.domain ? "\u00a78-" : "\u00a78" + Magic.SPELL_MAGIC[t] + "M") : t + 1 + (this.dirty[t] ? "*" : "");
            this.fontRenderer.drawStringWithShadow(lab, 22 + t * 30 - this.fontRenderer.getStringWidth(lab) / 2, 9.0f, cur ? 16769930 : 9208688);
        }
        this.name.drawTextBox();
        int max = SpellGraph.maxNodes(this.magic());
        int mxn = data.getInteger("mx" + this.slot);
        int lv = 1;
        for (int i = 0; i < Magic.MASTERY.length; ++i) {
            if (mxn < Magic.MASTERY[i]) continue;
            lv = i + 1;
        }
        int cost = Math.max(1, Math.round((float)this.g.cost() * (1.0f - 0.05f * (float)(lv - 1))));
        SpellGraph.Node mainN = this.g.mainShape();
        int[] eml = data.getIntArray("eml");
        if (mainN != null && mainN.p.length > 1 && mainN.p[1] >= 0 && mainN.p[1] < eml.length) {
            cost = Math.max(1, Math.round((float)cost * (1.0f - 0.015f * (float)(eml[mainN.p[1]] - 1))));
        }
        if (data.hasKey("cm")) {
            cost = Math.max(1, Math.round((float)cost * data.getFloat("cm")));
        }
        String[] roman = new String[]{"I", "II", "III", "IV", "V"};
        String info = "Blocks " + (this.g.used() > max ? "\u00a7c" : "\u00a7f") + this.g.used() + "\u00a77/" + max + "   Mana \u00a7b" + cost + "\u00a77   Cooldown \u00a7f" + String.format("%.1f", Float.valueOf((float)this.g.cooldown() / 20.0f)) + "s\u00a77   Mastery \u00a76" + roman[lv - 1] + (lv < 5 ? "\u00a78 (" + mxn + "/" + Magic.MASTERY[lv] + ")" : "");
        if (this.domain) {
            info = this.domainInfo();
        }
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", info, this.width - 16), 8.0f, 23.0f, 11577488);
        String title = this.domain ? "\u00a7d\u00a7lDOMAIN WEAVE" : (this.pageMode ? "\u00a7dSPELL BLUEPRINT" : "\u00a7lSPELL WEAVE");
        this.fontRenderer.drawStringWithShadow(title, this.width - 8 - this.fontRenderer.getStringWidth(title), 9.0f, 16769930);
        UiKit.inset(this.cl() - 1, this.ct() - 1, this.cw() + 2, this.ch() + 2, -15987958);
        this.scissor(this.cl(), this.ct(), this.cw(), this.ch());
        float tm = (float)(System.currentTimeMillis() % 3600000L) / 50.0f;
        float ccx = (float)this.cl() + (float)this.cw() / 2.0f;
        float ccy = (float)this.ct() + (float)this.ch() / 2.0f;
        float cr = (float)Math.min(this.cw(), this.ch()) * 0.46f;
        UiKit.magicCircle(0, ccx, ccy, cr, tm * 0.01f, 383823936);
        UiKit.magicCircle(1, ccx, ccy, cr * 0.62f, -tm * 0.016f, 311455999);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)this.cl(), (float)this.ct(), (float)0.0f);
        GlStateManager.scale((float)this.zoom, (float)this.zoom, (float)1.0f);
        GlStateManager.translate((float)(-this.camX), (float)(-this.camY), (float)0.0f);
        this.grid();
        for (int i = 0; i < this.g.nodes.size(); ++i) {
            SpellGraph.Node n = this.g.nodes.get(i);
            for (int k = 0; k < n.link.length; ++k) {
                int l = n.link[k];
                if (l < 0 || l / 16 >= this.g.nodes.size()) continue;
                SpellGraph.Node s = this.g.nodes.get(l / 16);
                int type = n.def().in[k];
                float ax = s.x + this.nodeW(s);
                float ay = this.pinY(s, l % 16);
                float bx = n.x;
                float by = this.pinY(n, k);
                GuiWeave.wire(ax, ay, bx, by, SpellGraph.PIN_RGB[type], (type == 0 ? 2.4f : 1.8f) * 3.2f, 0.16f);
                GuiWeave.wire(ax, ay, bx, by, SpellGraph.PIN_RGB[type], type == 0 ? 2.4f : 1.8f, 0.95f);
                if (type != 0) continue;
                GuiWeave.flow(ax, ay, bx, by, SpellGraph.PIN_RGB[type]);
            }
        }
        if (this.wireFrom >= 0 && this.wireFrom < this.g.nodes.size()) {
            SpellGraph.Node s = this.g.nodes.get(this.wireFrom);
            GuiWeave.wire(s.x + this.nodeW(s), this.pinY(s, this.wireOut), this.wx(mx), this.wy(my), SpellGraph.PIN_RGB[s.def().out[this.wireOut]], 2.0f);
        }
        int hoverNode = this.inCanvas(mx, my) ? this.nodeAt(this.wx(mx), this.wy(my)) : -1;
        for (int i = 0; i < this.g.nodes.size(); ++i) {
            this.drawNode(this.g.nodes.get(i), i == this.sel, i == hoverNode);
        }
        GlStateManager.popMatrix();
        GL11.glDisable((int)3089);
        if (this.domain && this.g.nodes.size() <= 1) {
            String h = "Click the Shell, then add Rules, or an event (Events) wired to actions.";
            this.fontRenderer.drawString(h, this.cl() + this.cw() / 2 - this.fontRenderer.getStringWidth(h) / 2, this.ct() + this.ch() - 14, 8022608);
        } else if (this.g.nodes.isEmpty()) {
            String h = "Add an On Cast event (Events list), then a Cast Shape (Actions), and wire them.";
            this.fontRenderer.drawString(h, this.cl() + this.cw() / 2 - this.fontRenderer.getStringWidth(h) / 2, this.ct() + this.ch() / 2, 8022608);
        }
        this.drawRight(mx, my);
        int by = this.height - 22;
        if (this.pendingSlot >= 0 && Minecraft.getSystemTime() - this.pendingAt > 3000L) {
            this.say("\u00a7cNot saved: see chat for the reason.", 0xFFFFFF);
            this.pendingSlot = -1;
        }
        boolean waiting = this.pendingSlot == this.slot;
        for (int i = 0; i < BTN.length; ++i) {
            boolean h = UiKit.in(mx, my, this.btnX(i), by, this.btnW(), 16);
            boolean on = i != 0 || this.dirty[this.slot] && !waiting;
            String lbl = i == 0 ? (waiting ? "Saving.." : (this.dirty[this.slot] ? BTN[0] : "Saved")) : BTN[i];
            UiKit.button(this.fontRenderer, this.btnX(i), by, this.btnW(), 16, UiKit.fit(this.fontRenderer, "", lbl, this.btnW() - 4), on, h ? 1.0f : 0.0f, i == 0 ? 8374330 : (i == BTN.length - 1 ? 0xE05050 : (i == 3 ? 11563263 : 14725184)));
        }
        String bad = this.checkNow();
        String line = Minecraft.getSystemTime() < this.msgUntil ? this.msg : (bad != null ? "\u00a7c" + bad : "\u00a78Drag pins to wire. Right-click: delete. Wheel: zoom. Ctrl+Z: undo.");
        // its own line just above the buttons, full width
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", line, this.width - 12), 6.0f, by - 10, this.msgColor);
        if (this.templates) {
            String[] names = this.tplNames();
            int rows = (names.length + 1) / 2;
            int tx2 = this.width / 2 - 140;
            int ty = this.tplY(0) - 18;
            UiKit.panel(tx2, ty, 280, 22 + rows * 14);
            this.fontRenderer.drawStringWithShadow(this.domain ? "Domain templates (the five laws, then new ideas)" : "Templates", tx2 + 8, ty + 6, 16769930);
            for (int i = 0; i < names.length; ++i) {
                boolean h = UiKit.in(mx, my, this.tplX(i), this.tplY(i), 132, 13);
                UiKit.button(this.fontRenderer, this.tplX(i), this.tplY(i), 132, 13, UiKit.fit(this.fontRenderer, "", names[i], 128), true, h ? 1.0f : 0.0f, 11563263);
            }
        }
        super.drawScreen(mx, my, pt);
        this.tooltips(mx, my, hoverNode);
    }

    /** Template buttons in two columns, so the list fits a 240-high screen. */
    private int tplX(int i) {
        return this.width / 2 - 136 + i % 2 * 136;
    }

    private String[] tplNames() {
        return this.domain ? DomainTemplates.NAME : SpellGraph.TEMPLATE;
    }

    private int tplY(int i) {
        int rows = (this.tplNames().length + 1) / 2;
        return Math.max(20, this.height / 2 - rows * 7 - 8 + 18) + i / 2 * 14;
    }

    private void tooltips(int mx, int my, int hoverNode) {
        if (this.templates) {
            return;
        }
        if (this.inCanvas(mx, my)) {
            float x = this.wx(mx);
            float y = this.wy(my);
            int[] ip = this.inAt(x, y);
            int[] op = this.outAt(x, y);
            if (op != null) {
                SpellGraph.Def d = this.g.nodes.get(op[0]).def();
                this.drawHoveringText(Arrays.asList("\u00a7f" + d.outName[op[1]], "\u00a77" + SpellGraph.PIN_NAME[d.out[op[1]]] + " output: drag to an input"), mx, my);
            } else if (ip != null) {
                SpellGraph.Def d = this.g.nodes.get(ip[0]).def();
                this.drawHoveringText(Arrays.asList("\u00a7f" + d.inName[ip[1]], "\u00a77" + SpellGraph.PIN_NAME[d.in[ip[1]]] + " input" + (d.in[ip[1]] == 0 ? "" : " (empty = a sensible default)")), mx, my);
            } else if (hoverNode >= 0 && this.dragNode < 0) {
                SpellGraph.Def d = this.g.nodes.get(hoverNode).def();
                ArrayList<String> t = new ArrayList<String>();
                t.add("\u00a7f" + d.name);
                t.addAll(this.fontRenderer.listFormattedStringToWidth("\u00a77" + d.desc, 180));
                this.drawHoveringText(t, mx, my);
            }
            return;
        }
        if (mx >= this.px()) {
            List<SpellGraph.Def> l = this.catList();
            int rows = this.listRows();
            for (int r = 0; r < rows && r + this.listScroll < l.size(); ++r) {
                if (!UiKit.in(mx, my, this.px(), 54 + r * 12, 140, 11)) continue;
                SpellGraph.Def d = l.get(r + this.listScroll);
                ArrayList<String> t = new ArrayList<String>();
                t.add("\u00a7f" + d.name);
                t.addAll(this.fontRenderer.listFormattedStringToWidth("\u00a77" + d.desc, 180));
                this.drawHoveringText(t, mx, my);
            }
        }
    }

    private void drawRight(int mx, int my) {
        int y;
        int y2;
        int px = this.px();
        int py = 38;
        UiKit.inset(px - 2, py - 2, 144, this.height - 34 - 22 - 8, -15987958);
        int tw = this.tabW();
        for (int c = 0; c < this.cats().length; ++c) {
            boolean cur = c == this.cat;
            this.drawGradientRect(px + c * tw, py, px + c * tw + tw - 1, py + 13, cur ? UiKit.blend(0xFF000000 | GuiWeave.darker(SpellGraph.CAT_RGB[c]), 0xFF000000 | SpellGraph.CAT_RGB[c], 0.4f) : -14541803, cur ? 0xFF000000 | GuiWeave.darker(SpellGraph.CAT_RGB[c]) : -15462131);
            UiKit.rect(px + c * tw, py + (cur ? 11 : 12), px + c * tw + tw - 1, py + 13, 0xFF000000 | SpellGraph.CAT_RGB[c]);
            String s = SpellGraph.CAT[c];
            int fit = Math.min(tw - 3, this.fontRenderer.getStringWidth(s));
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", s, tw - 3), px + c * tw + tw / 2 - fit / 2, py + 3, cur ? 0xFFFFFF : 9208688);
        }
        List<SpellGraph.Def> l = this.catList();
        int rows = this.listRows();
        this.listScroll = Math.min(this.listScroll, Math.max(0, l.size() - rows));
        for (int r = 0; r < rows && r + this.listScroll < l.size(); ++r) {
            int y3;
            SpellGraph.Def d = l.get(r + this.listScroll);
            boolean h = UiKit.in(mx, my, px, y3 = py + 16 + r * 12, 140, 11);
            this.drawGradientRect(px, y3, px + 140, y3 + 11, h ? UiKit.blend(-13752808, 0xFF000000 | SpellGraph.CAT_RGB[d.cat], 0.25f) : -14936302, h ? -13752808 : -15462131);
            UiKit.rect(px, y3, px + 2 + (h ? 1 : 0), y3 + 11, 0xFF000000 | SpellGraph.CAT_RGB[d.cat]);
            this.fontRenderer.drawString("+ " + d.name, px + 5, y3 + 2, h ? 0xFFFFFF : 14077108);
        }
        if (l.size() > rows) {
            this.fontRenderer.drawString("\u00a78wheel: more", px + 140 - 52, py + 16 + rows * 12 - 1, 0);
        }
        int iy = this.inspectorY();
        UiKit.rect(px, iy - 3, px + 140, iy - 2, -9741770);
        if (this.sel < 0 || this.sel >= this.g.nodes.size()) {
            this.fontRenderer.drawSplitString("\u00a77Click a node to edit its settings.", px + 2, iy + 2, 136, 0xFFFFFF);
            return;
        }
        SpellGraph.Node n = this.g.nodes.get(this.sel);
        SpellGraph.Def d = n.def();
        this.fontRenderer.drawStringWithShadow(d.name, px + 2, iy + 2, 0xFF000000 | SpellGraph.CAT_RGB[d.cat]);
        List desc = this.fontRenderer.listFormattedStringToWidth(d.desc, 136);
        for (int i = 0; i < Math.min(1, desc.size()); ++i) {
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", (String)desc.get(i), 136), px + 2, iy + 14, 8022608);
        }
        int y0 = iy + 30;
        for (int i = 0; i < d.params.length && (y2 = y0 + i * 13) <= this.height - 22 - 16; ++i) {
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", d.params[i].name, 50), px + 2, y2 + 2, 9208688);
            String v = this.show(n, i);
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", v, 52), px + 54, y2 + 2, 0xFFFFFF);
            boolean hm = UiKit.in(mx, my, px + 140 - 30, y2, 12, 11);
            boolean hp = UiKit.in(mx, my, px + 140 - 15, y2, 12, 11);
            UiKit.button(this.fontRenderer, px + 140 - 30, y2, 12, 11, "<", true, hm ? 1.0f : 0.0f, 14725184);
            UiKit.button(this.fontRenderer, px + 140 - 15, y2, 12, 11, ">", true, hp ? 1.0f : 0.0f, 14725184);
        }
        if (n.type == 40 && (y = y0 + d.params.length * 13 + 2) < this.height - 22 - 20) {
            String sd = Magic.SHAPE_DESC[Math.max(0, Math.min(Magic.SHAPE.length - 1, n.p[0]))];
            this.fontRenderer.drawSplitString("\u00a78" + sd, px + 2, y, 136, 0xFFFFFF);
        }
    }

    private void drawNode(SpellGraph.Node n, boolean selected, boolean hover) {
        int py;
        int k;
        SpellGraph.Def d = n.def();
        int w = this.nodeW(n);
        int h = this.nodeH(n);
        int col = 0xFF000000 | SpellGraph.CAT_RGB[d.cat];
        if (selected) {
            float pu = 0.6f + 0.4f * (float)Math.sin((double)System.currentTimeMillis() / 220.0);
            GuiWeave.drawRect((int)(n.x - 3), (int)(n.y - 3), (int)(n.x + w + 3), (int)(n.y + h + 3), (int)(Math.round(48.0f * pu) << 24 | 0xFFE070));
        }
        GuiWeave.pill(n.x + 1, n.y + 2, n.x + w + 3, n.y + h + 4, 0x60000000);
        GuiWeave.pill(n.x - 1, n.y - 1, n.x + w + 1, n.y + h + 1, selected ? -8080 : (hover ? -7701926 : -16777216));
        this.drawGradientRect(n.x, n.y, n.x + w, n.y + h, -266067943, -267120112);
        this.drawGradientRect(n.x, n.y, n.x + w, n.y + 13 - 1, UiKit.blend(0xFF000000 | GuiWeave.darker(SpellGraph.CAT_RGB[d.cat]), col, 0.45f), 0xFF000000 | GuiWeave.darker(SpellGraph.CAT_RGB[d.cat]));
        GuiWeave.drawRect((int)n.x, (int)n.y, (int)(n.x + w), (int)(n.y + 1), (int)UiKit.blend(col, -1, 0.3f));
        GuiWeave.drawRect((int)n.x, (int)(n.y + 13 - 2), (int)(n.x + w), (int)(n.y + 13 - 1), (int)col);
        this.fontRenderer.drawStringWithShadow(d.name, n.x + 4, n.y + 2, 0xFFFFFF);
        for (k = 0; k < d.in.length; ++k) {
            py = this.pinY(n, k);
            this.pin(n.x, py, SpellGraph.PIN_RGB[d.in[k]], d.in[k] == 0, n.link[k] >= 0);
            this.fontRenderer.drawString(d.inName[k], n.x + 5, py - 4, 11577488);
        }
        for (k = 0; k < d.out.length; ++k) {
            py = this.pinY(n, k);
            this.pin(n.x + w, py, SpellGraph.PIN_RGB[d.out[k]], d.out[k] == 0, true);
            this.fontRenderer.drawString(d.outName[k], n.x + w - 5 - this.fontRenderer.getStringWidth(d.outName[k]), py - 4, 11577488);
        }
        int y = n.y + 13 + Math.max(d.in.length, d.out.length) * 10 + 1;
        for (String l : this.summary(n)) {
            this.fontRenderer.drawString(l, n.x + 4, y, 15259816);
            y += 10;
        }
    }

    private void pin(int x, int y, int rgb, boolean exec, boolean filled) {
        int c = 0xFF000000 | rgb;
        if (exec) {
            GuiWeave.drawRect((int)(x - 3), (int)(y - 3), (int)(x + 3), (int)(y + 3), (int)-16777216);
            GuiWeave.drawRect((int)(x - 2), (int)(y - 2), (int)(x + 2), (int)(y + 2), (int)(filled ? c : -13620702));
        } else {
            GuiWeave.drawRect((int)(x - 3), (int)(y - 2), (int)(x + 3), (int)(y + 2), (int)-16777216);
            GuiWeave.drawRect((int)(x - 2), (int)(y - 3), (int)(x + 2), (int)(y + 3), (int)-16777216);
            GuiWeave.drawRect((int)(x - 2), (int)(y - 1), (int)(x + 2), (int)(y + 1), (int)(filled ? c : -13620702));
            GuiWeave.drawRect((int)(x - 1), (int)(y - 2), (int)(x + 1), (int)(y + 2), (int)(filled ? c : -13620702));
        }
    }

    private void grid() {
        boolean major;
        int step = 20;
        float x0 = this.camX - this.camX % (float)step - (float)step;
        float y0 = this.camY - this.camY % (float)step - (float)step;
        float x1 = this.camX + (float)this.cw() / this.zoom + (float)step;
        float y1 = this.camY + (float)this.ch() / this.zoom + (float)step;
        for (float x = x0; x < x1; x += (float)step) {
            major = Math.round(x) % (step * 5) == 0;
            GuiWeave.drawRect((int)Math.round(x), (int)Math.round(y0), (int)(Math.round(x) + 1), (int)Math.round(y1), (int)(major ? 618709120 : 0xFFFFFFF));
        }
        for (float y = y0; y < y1; y += (float)step) {
            major = Math.round(y) % (step * 5) == 0;
            GuiWeave.drawRect((int)Math.round(x0), (int)Math.round(y), (int)Math.round(x1), (int)(Math.round(y) + 1), (int)(major ? 618709120 : 0xFFFFFFF));
        }
    }

    private static void wire(float x1, float y1, float x2, float y2, int rgb, float width) {
        GuiWeave.wire(x1, y1, x2, y2, rgb, width, 0.9f);
    }

    private static float[] bez(float x1, float y1, float x2, float y2, float s) {
        float k = Math.max(25.0f, Math.abs(x2 - x1) * 0.5f);
        float u = 1.0f - s;
        return new float[]{u * u * u * x1 + 3.0f * u * u * s * (x1 + k) + 3.0f * u * s * s * (x2 - k) + s * s * s * x2, u * u * u * y1 + 3.0f * u * u * s * y1 + 3.0f * u * s * s * y2 + s * s * s * y2};
    }

    private static void flow(float x1, float y1, float x2, float y2, int rgb) {
        float len = Math.abs(x2 - x1) + Math.abs(y2 - y1) + 1.0f;
        int n = Math.max(1, Math.round(len / 40.0f));
        float ph = (float)(System.currentTimeMillis() % 100000L) / 1000.0f * 40.0f / len;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        float r = Math.min(1.0f, (float)(rgb >> 16 & 0xFF) / 255.0f + 0.3f);
        float g = Math.min(1.0f, (float)(rgb >> 8 & 0xFF) / 255.0f + 0.3f);
        float bl = Math.min(1.0f, (float)(rgb & 0xFF) / 255.0f + 0.3f);
        for (int i = 0; i < n; ++i) {
            float sp = (ph + (float)i / (float)n) % 1.0f;
            float[] p = GuiWeave.bez(x1, y1, x2, y2, sp);
            for (int k = 0; k < 2; ++k) {
                float rr = k == 0 ? 3.2f : 1.4f;
                float al = k == 0 ? 0.35f : 1.0f;
                b.pos(p[0] - rr, p[1] + rr, 0.0).color(r, g, bl, al).endVertex();
                b.pos(p[0] + rr, p[1] + rr, 0.0).color(r, g, bl, al).endVertex();
                b.pos(p[0] + rr, p[1] - rr, 0.0).color(r, g, bl, al).endVertex();
                b.pos(p[0] - rr, p[1] - rr, 0.0).color(r, g, bl, al).endVertex();
            }
        }
        t.draw();
        GlStateManager.blendFunc((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture2D();
    }

    private static void wire(float x1, float y1, float x2, float y2, int rgb, float width, float alpha) {
        float k = Math.max(25.0f, Math.abs(x2 - x1) * 0.5f);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
        GL11.glEnable((int)2848);
        GL11.glLineWidth((float)(width * Math.max(1.0f, (float)new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor() / 2.0f)));
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(3, DefaultVertexFormats.POSITION_COLOR);
        float r = (float)(rgb >> 16 & 0xFF) / 255.0f;
        float g = (float)(rgb >> 8 & 0xFF) / 255.0f;
        float bl = (float)(rgb & 0xFF) / 255.0f;
        for (int i = 0; i <= 24; ++i) {
            float s = (float)i / 24.0f;
            float u = 1.0f - s;
            float x = u * u * u * x1 + 3.0f * u * u * s * (x1 + k) + 3.0f * u * s * s * (x2 - k) + s * s * s * x2;
            float y = u * u * u * y1 + 3.0f * u * u * s * y1 + 3.0f * u * s * s * y2 + s * s * s * y2;
            b.pos(x, y, 0.0).color(r, g, bl, alpha).endVertex();
        }
        t.draw();
        GL11.glDisable((int)2848);
        GL11.glLineWidth((float)1.0f);
        GlStateManager.enableTexture2D();
    }

    private void scissor(int x, int y, int w, int h) {
        int sf = new ScaledResolution(this.mc).getScaleFactor();
        GL11.glEnable((int)3089);
        GL11.glScissor((int)Math.max(0, x * sf), (int)Math.max(0, this.mc.displayHeight - (y + h) * sf), (int)Math.max(0, w * sf), (int)Math.max(0, h * sf));
    }

    private static void pill(int x, int y, int x2, int y2, int col) {
        GuiWeave.drawRect((int)(x + 1), (int)y, (int)(x2 - 1), (int)y2, (int)col);
        GuiWeave.drawRect((int)x, (int)(y + 1), (int)(x + 1), (int)(y2 - 1), (int)col);
        GuiWeave.drawRect((int)(x2 - 1), (int)(y + 1), (int)x2, (int)(y2 - 1), (int)col);
    }

    private static int darker(int rgb) {
        int r = (rgb >> 16 & 0xFF) * 2 / 5;
        int g = (rgb >> 8 & 0xFF) * 2 / 5;
        int b = (rgb & 0xFF) * 2 / 5;
        return r << 16 | g << 8 | b;
    }
}

