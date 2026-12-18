/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Bench;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

@SideOnly(value=Side.CLIENT)
public class GuiJeweler
extends GuiScreen {
    private static final int W = 384;
    private static final int H = 266;
    private static final int ROWH = 12;
    private static final int GCOLS = 10;
    private static final int GCW = 17;
    private static final int GCH = 19;
    private static final String[] REAGENT_TEXT = new String[]{"+Power", "+Defense", "+Agility", "+Attack Size", "+Attack Speed", "+Intensity", "+Armor Pierce", "+Spell Pierce", "Raises grade"};
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0;
    private int y0;
    private int gem;
    private int mode;
    private int jewelScroll;
    private int fuseScroll;
    private static final String[] MODES = new String[]{"Cut", "Fuse"};
    private final int[] r = new int[9];
    private static final int FUSE_ROWS = 5;

    public void initGui() {
        this.x0 = (this.width - 384) / 2;
        this.y0 = (this.height - 266) / 2;
    }

    private int have(ItemStack like) {
        int n = 0;
        for (ItemStack s : this.mc.player.inventory.mainInventory) {
            if (s.isEmpty() || s.getItem() != like.getItem() || like.getHasSubtypes() && s.getMetadata() != like.getMetadata()) continue;
            n += s.getCount();
        }
        return n;
    }

    private int used() {
        int t = 0;
        for (int v : this.r) {
            t += v;
        }
        return t;
    }

    private int reagentY(int i) {
        return this.y0 + 94 + i * 12;
    }

    private int gemX(int g) {
        return this.x0 + 12 + g % 10 * 17;
    }

    private int gemY(int g) {
        return this.y0 + 42 + g / 10 * 19;
    }

    private int rightX() {
        return this.x0 + 198;
    }

    private List<Integer> jewelSlots() {
        ArrayList<Integer> l = new ArrayList<Integer>();
        for (int i = 0; i < this.mc.player.inventory.getSizeInventory(); ++i) {
            if (!(this.mc.player.inventory.getStackInSlot(i).getItem() instanceof Jewelry.ItemJewel)) continue;
            l.add(i);
        }
        return l;
    }

    private int modeX(int m) {
        return m == 0 ? this.x0 + 16 : this.x0 + 16 + this.fontRenderer.getStringWidth(MODES[0]) + 16;
    }

    private List<int[]> fuseRows() {
        ArrayList<int[]> rows = new ArrayList<int[]>();
        for (int slot : this.jewelSlots()) {
            NBTTagCompound j = Jewelry.jewelData(this.mc.player.inventory.getStackInSlot(slot));
            int g = j.getInteger("g");
            int gr = j.getInteger("gr");
            if (gr >= 2) continue;
            int[] row = null;
            for (int[] o : rows) {
                if (o[1] != g || o[2] != gr) continue;
                row = o;
            }
            if (row == null) {
                rows.add(new int[]{slot, g, gr, 1});
                continue;
            }
            row[3] = row[3] + 1;
        }
        rows.sort((x, y) -> x[1] != y[1] ? x[1] - y[1] : x[2] - y[2]);
        return rows;
    }

    private int fuseY(int i) {
        return this.y0 + 50 + i * 26;
    }

    private boolean canFuse(int[] row) {
        return row[3] >= 3 && (Coins.count(this.mc.player) >= Bench.FUSE_COST[row[2] + 1] || this.mc.player.capabilities.isCreativeMode);
    }

    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = UiKit.fitX(this, this.fitScale(), rawX);
        int my = UiKit.fitY(this, this.fitScale(), rawY);
        int i;
        super.mouseClicked(mx, my, button);
        if (button != 0 || this.a.openT(0.28f) < 1.0f) {
            return;
        }
        for (int m = 0; m < 2; ++m) {
            if (m == this.mode || !UiKit.in(mx, my, this.modeX(m) - 2, this.y0 + 28, this.fontRenderer.getStringWidth(MODES[m]) + 4, 14)) continue;
            this.mode = m;
            UiKit.click();
            return;
        }
        if (this.mode == 1) {
            List<int[]> rows = this.fuseRows();
            int fs = Math.max(0, Math.min(this.fuseScroll, Math.max(0, rows.size() - 5)));
            for (i = 0; i + fs < rows.size() && i < 5; ++i) {
                if (!UiKit.in(mx, my, this.x0 + 132, this.fuseY(i) + 4, 52, 14) || !this.canFuse(rows.get(i + fs))) continue;
                SkillNet.NET.sendToServer(new SkillNet.MsgBench(3, rows.get(i + fs)[0], new int[9]));
                UiKit.click();
                return;
            }
        }
        for (int g = 0; g < Gear.GEM.length && this.mode == 0; ++g) {
            if (!UiKit.in(mx, my, this.gemX(g), this.gemY(g), 16, 18)) continue;
            this.gem = g;
            UiKit.click();
            return;
        }
        for (int i2 = 0; i2 < 9 && this.mode == 0; ++i2) {
            int y = this.reagentY(i2);
            if (UiKit.in(mx, my, this.x0 + 150, y, 12, 11) && this.r[i2] > 0) {
                int n = i2;
                this.r[n] = this.r[n] - 1;
                UiKit.click();
                return;
            }
            if (!UiKit.in(mx, my, this.x0 + 174, y, 12, 11) || this.used() >= 5 || this.r[i2] >= this.have(Bench.reagent(i2))) continue;
            int n = i2;
            this.r[n] = this.r[n] + 1;
            UiKit.click();
            return;
        }
        if (this.mode == 0 && UiKit.in(mx, my, this.x0 + 12, this.y0 + 266 - 24, 176, 16) && this.canCut()) {
            SkillNet.NET.sendToServer(new SkillNet.MsgBench(0, this.gem, (int[])this.r.clone()));
            Arrays.fill(this.r, 0);
            UiKit.click();
            return;
        }
        ItemStack held = this.mc.player.getHeldItemMainhand();
        if (Gear.isGear(held) && Gear.rolled(held)) {
            NBTTagList js = Gear.jewels(held);
            for (i = 0; i < js.tagCount(); ++i) {
                if (!UiKit.in(mx, my, this.x0 + 384 - 58, this.y0 + 56 + i * 16, 48, 14)) continue;
                SkillNet.NET.sendToServer(new SkillNet.MsgBench(2, i, new int[9]));
                UiKit.click();
                return;
            }
            if (js.tagCount() < Gear.sockets(held)) {
                List<Integer> slots = this.jewelSlots();
                int jsc = Math.max(0, Math.min(this.jewelScroll, Math.max(0, slots.size() - 5)));
                for (int i3 = 0; i3 + jsc < slots.size() && i3 < 5; ++i3) {
                    int sIdx = slots.get(i3 + jsc);
                    if (!UiKit.in(mx, my, this.x0 + 384 - 58, this.y0 + 132 + i3 * 18, 48, 14) || !this.canInsert(sIdx)) continue;
                    SkillNet.NET.sendToServer(new SkillNet.MsgBench(1, sIdx, new int[9]));
                    UiKit.click();
                    return;
                }
            }
        }
    }

    public void handleMouseInput() throws IOException {
        int step;
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d == 0) {
            return;
        }
        int mx = UiKit.fitX(this, this.fitScale(), Mouse.getEventX() * this.width / this.mc.displayWidth);
        int n = step = d > 0 ? -1 : 1;
        if (mx >= this.rightX()) {
            int max = Math.max(0, this.jewelSlots().size() - 5);
            this.jewelScroll = Math.max(0, Math.min(max, this.jewelScroll + step));
        } else if (this.mode == 1) {
            int max = Math.max(0, this.fuseRows().size() - 5);
            this.fuseScroll = Math.max(0, Math.min(max, this.fuseScroll + step));
        }
    }

    private int insertFee(int slot) {
        NBTTagCompound j = Jewelry.jewelData(this.mc.player.inventory.getStackInSlot(slot));
        return Bench.SOCKET_COST[j == null ? 0 : Math.max(0, Math.min(2, j.getInteger("gr")))];
    }

    private boolean canInsert(int slot) {
        return Coins.count(this.mc.player) >= this.insertFee(slot) || this.mc.player.capabilities.isCreativeMode;
    }

    private boolean canCut() {
        return !(this.used() != 5 || this.gem >= 18 && this.r[8] < 1 || this.have(new ItemStack(Jewelry.GEMS[this.gem])) <= 0 && !this.mc.player.capabilities.isCreativeMode || Coins.count(this.mc.player) < Gear.GRADE_COST[Bench.grade(this.r[8])] && !this.mc.player.capabilities.isCreativeMode);
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    public void drawScreen(int rawX, int rawY, float pt) {
        float k = this.fitScale();
        UiKit.beginFit(this, k);
        try {
            this.drawFitted(UiKit.fitX(this, k, rawX), UiKit.fitY(this, k, rawY), pt);
        } finally {
            UiKit.endOpen();
        }
    }

    private float fitScale() {
        return UiKit.fit(this, W, H);
    }

    private void drawFitted(int mx, int my, float pt) {
        List<String> tip;
        this.a.frame();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(-this.width, -this.height, this.width * 2, this.height * 2, dim << 24, dim + 16 << 24);
        UiKit.beginOpen(this.a, this.x0 + 192, this.y0 + 133);
        UiKit.panel(this.x0, this.y0, 384, 266);
        UiKit.header(this.fontRenderer, this.x0, this.y0, 384, "JEWELER'S BENCH");
        String coins = String.valueOf(Coins.count(this.mc.player));
        int cw = this.fontRenderer.getStringWidth(coins);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), this.x0 + 384 - 30 - cw, this.y0 + 4);
        this.fontRenderer.drawStringWithShadow(coins, this.x0 + 384 - 12 - cw, this.y0 + 9, 16765008);
        GlStateManager.enableBlend();
        UiKit.inset(this.x0 + 10, this.y0 + 26, 180, 232, -670168054);
        for (int m = 0; m < 2; ++m) {
            int mxp = this.modeX(m);
            boolean h = UiKit.in(mx, my, mxp - 2, this.y0 + 28, this.fontRenderer.getStringWidth(MODES[m]) + 4, 14);
            this.fontRenderer.drawStringWithShadow(MODES[m], mxp, this.y0 + 30, m == this.mode ? 16769930 : (h ? 11049080 : 9208688));
        }
        float ux = this.a.to("tabx", this.modeX(this.mode) - 1, 18.0f);
        float uw = this.a.to("tabw", this.fontRenderer.getStringWidth(MODES[this.mode]) + 1, 18.0f);
        int ux0 = Math.round(ux);
        int ux1 = Math.round(ux + uw);
        UiKit.rect(ux0, this.y0 + 40, ux1, this.y0 + 42, -2052032);
        UiKit.rect(ux0 + 1, this.y0 + 40, ux1 - 1, this.y0 + 41, -7286);
        this.drawGradientRect(ux0, this.y0 + 34, ux1, this.y0 + 40, 14725184, 820031552);
        if (this.mode == 1) {
            this.drawFuse(mx, my);
        } else {
            int gy;
            int gx;
            int g;
            float selX = this.a.to("gemsel", this.gemX(this.gem), 18.0f);
            float selY = this.a.to("gemselY", this.gemY(this.gem), 18.0f);
            UiKit.rect(Math.round(selX) - 1, Math.round(selY) - 1, Math.round(selX) + 17, Math.round(selY) + 19, 0xFF000000 | Gear.GEM_RGB[this.gem]);
            for (g = 0; g < Gear.GEM.length; ++g) {
                gx = this.gemX(g);
                gy = this.gemY(g);
                int base = g >= 18 ? -14017016 : -15067890;
                float gh = this.a.to("gh" + g, g == this.gem ? 1.0f : (UiKit.in(mx, my, gx, gy, 16, 18) ? 0.5f : 0.0f), 18.0f);
                this.drawGradientRect(gx, gy, gx + 17 - 1, gy + 19 - 1, base, UiKit.blend(base, 0xFF000000 | Gear.GEM_RGB[g], 0.15f + 0.3f * gh));
            }
            UiKit.magicCircle(1, selX + 8.5f - 0.5f, selY + 9.5f - 0.5f, 13.0f, this.a.time() * 1.1f, 0x90000000 | Gear.GEM_RGB[this.gem]);
            GlStateManager.enableBlend();
            for (g = 0; g < Gear.GEM.length; ++g) {
                gx = this.gemX(g);
                gy = this.gemY(g);
                UiKit.item(this.itemRender, new ItemStack(Jewelry.GEMS[g]), gx, gy + 1);
                int n = this.have(new ItemStack(Jewelry.GEMS[g]));
                if (n <= 0) continue;
                String ns = String.valueOf(n);
                GlStateManager.disableDepth();
                this.fontRenderer.drawStringWithShadow(ns, gx + 17 - this.fontRenderer.getStringWidth(ns), gy + 19 - 8, 0xFFFFFF);
                GlStateManager.enableDepth();
            }
            String gl = Gear.GEM_NAME[this.gem] + ": " + Gear.gemMain(this.gem);
            this.drawGradientRect(this.x0 + 11, this.y0 + 80, this.x0 + 189, this.y0 + 92, 0x38000000 | Gear.GEM_RGB[this.gem], 0x8000000 | Gear.GEM_RGB[this.gem]);
            UiKit.rect(this.x0 + 11, this.y0 + 80, this.x0 + 12, this.y0 + 92, 0xFF000000 | Gear.GEM_RGB[this.gem]);
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", gl, 174), this.x0 + 13, this.y0 + 82, 0xFF000000 | Gear.GEM_RGB[this.gem]);
            for (int i = 0; i < 9; ++i) {
                int y = this.reagentY(i);
                UiKit.rect(this.x0 + 12, y, this.x0 + 188, y + 11, i % 2 == 0 ? 0x40000000 : 0x20000000);
                if (this.r[i] > 0) {
                    this.drawGradientRect(this.x0 + 12, y, this.x0 + 188, y + 11, i == 8 ? 820031552 : 813680698, 0);
                    UiKit.rect(this.x0 + 12, y, this.x0 + 13, y + 11, i == 8 ? -2052032 : -8402886);
                }
                GlStateManager.pushMatrix();
                GlStateManager.translate((float)(this.x0 + 13), (float)(y - 1), (float)0.0f);
                GlStateManager.scale((float)0.75f, (float)0.75f, (float)1.0f);
                UiKit.item(this.itemRender, Bench.reagent(i), 0, 0);
                GlStateManager.popMatrix();
                this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", REAGENT_TEXT[i], 90), this.x0 + 28, y + 2, i == 8 ? 16765008 : 14077108);
                String own = "x" + this.have(Bench.reagent(i));
                this.fontRenderer.drawString(own, this.x0 + 146 - this.fontRenderer.getStringWidth(own), y + 2, 8022608);
                UiKit.button(this.fontRenderer, this.x0 + 150, y, 12, 11, "-", this.r[i] > 0, this.a.to("rm" + i, UiKit.in(mx, my, this.x0 + 150, y, 12, 11) ? 1.0f : 0.0f, 20.0f), 14725184);
                String v = String.valueOf(this.r[i]);
                this.fontRenderer.drawStringWithShadow(v, this.x0 + 168 - this.fontRenderer.getStringWidth(v) / 2, y + 2, this.r[i] > 0 ? 0xFFFFFF : 6971472);
                boolean canAdd = this.used() < 5 && this.r[i] < this.have(Bench.reagent(i));
                UiKit.button(this.fontRenderer, this.x0 + 174, y, 12, 11, "+", canAdd, this.a.to("rp" + i, UiKit.in(mx, my, this.x0 + 174, y, 12, 11) ? 1.0f : 0.0f, 20.0f), 14725184);
            }
            int gr = Bench.grade(this.r[8]);
            NBTTagCompound pv = new NBTTagCompound();
            pv.setInteger("g", this.gem);
            pv.setInteger("gr", gr);
            int[] sec = new int[14];
            for (int i = 0; i < 8; ++i) {
                sec[i] = this.r[i] * (gr == 2 ? 2 : 1);
            }
            pv.setIntArray("sec", sec);
            String pl = this.used() + "/" + 5 + " reagents  -> " + Gear.GRADE[gr] + (gr == 2 ? " (one random -3)" : "");
            if (this.gem >= 18 && this.r[8] < 1) {
                pl = "Legendary: add a Relic Shard";
            }
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", pl, 174), this.x0 + 13, this.y0 + 206, 13154448);
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", Jewelry.jewelLine(pv).replaceFirst("^[^:]*: ", ""), 174), this.x0 + 13, this.y0 + 217, 0x8CFF8C);
            if (this.canCut()) {
                float pu = 0.75f + 0.25f * (float)Math.sin(this.a.time() * 3.0f);
                this.drawGradientRect(this.x0 + 11, this.y0 + 203, this.x0 + 189, this.y0 + 228, 0, Math.round(64.0f * pu) << 24 | Gear.GEM_RGB[this.gem]);
            }
            boolean ch = UiKit.in(mx, my, this.x0 + 12, this.y0 + 266 - 24, 176, 16);
            UiKit.button(this.fontRenderer, this.x0 + 12, this.y0 + 266 - 24, 176, 16, "Cut jewel (" + Gear.GRADE_COST[gr] + " coins)", this.canCut(), this.a.to("cut", ch ? 1.0f : 0.0f, 20.0f), 14725184);
        }
        int rx = this.rightX();
        int rw = this.x0 + 384 - 10 - rx;
        UiKit.inset(rx, this.y0 + 26, rw, 232, -670168054);
        ItemStack held = this.mc.player.getHeldItemMainhand();
        if (!Gear.isGear(held) || !Gear.rolled(held)) {
            int ly = this.y0 + 32;
            for (String l : this.fontRenderer.listFormattedStringToWidth("Hold a weapon or armor piece in your main hand to see its sockets.", rw - 12)) {
                this.fontRenderer.drawString(l, rx + 6, ly, 9208688);
                ly += 10;
            }
        } else {
            int[] en;
            UiKit.magicCircle(0, rx + 12, this.y0 + 38, 16.0f, this.a.time() * 0.5f, 1625337920);
            GlStateManager.enableBlend();
            UiKit.item(this.itemRender, held, rx + 4, this.y0 + 30);
            int q = Gear.quality(held);
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, Gear.QUALITY_COLOR[q], held.getDisplayName(), rw - 28), rx + 24, this.y0 + 30, 0xFFFFFF);
            this.fontRenderer.drawString(Gear.QUALITY[q] + ", " + Gear.sockets(held) + " socket" + (Gear.sockets(held) == 1 ? "" : "s"), rx + 24, this.y0 + 40, 8022608);
            NBTTagList js = Gear.jewels(held);
            for (int i = 0; i < Gear.sockets(held); ++i) {
                int y = this.y0 + 56 + i * 16;
                if (i < js.tagCount()) {
                    NBTTagCompound j = js.getCompoundTagAt(i);
                    int jr = Gear.GEM_RGB[Math.max(0, Math.min(Gear.GEM_RGB.length - 1, j.getInteger("g")))];
                    this.drawGradientRect(rx + 2, y, this.x0 + 384 - 60, y + 14, 0x40000000 | jr, 0x8000000 | jr);
                    UiKit.rect(rx + 2, y, rx + 3, y + 14, 0xFF000000 | jr);
                    this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "\u00a7d\u25c6 ", Jewelry.jewelLine(j), rw - 70), rx + 6, y + 3, 0xFFFFFF);
                    boolean rh = UiKit.in(mx, my, this.x0 + 384 - 58, y, 48, 14);
                    UiKit.button(this.fontRenderer, this.x0 + 384 - 58, y, 48, 14, "Out 20", Coins.count(this.mc.player) >= 20, this.a.to("out" + i, rh ? 1.0f : 0.0f, 20.0f), 0xE05050);
                    continue;
                }
                UiKit.rect(rx + 2, y, this.x0 + 384 - 60, y + 14, 0x30000000);
                this.fontRenderer.drawString("\u00a78\u25c7 Empty socket", rx + 6, y + 3, 0xFFFFFF);
            }
            if (Gear.sockets(held) == 0) {
                this.fontRenderer.drawString("Common items have no sockets.", rx + 6, this.y0 + 59, 8022608);
            }
            String el = (en = Gear.enchant(held)) == null ? "No enchant (use a scroll)" : Gear.enchantName(en[0], en[1]).substring(2);
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "\u00a7b\u2726 ", el, rw - 12), rx + 6, this.y0 + 108, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow("\u00a7lYOUR JEWELS", rx + 6, this.y0 + 120, 16769930);
            List<Integer> slots = this.jewelSlots();
            int maxJ = Math.max(0, slots.size() - 5);
            if (this.jewelScroll > maxJ) {
                this.jewelScroll = maxJ;
            }
            if (maxJ > 0) {
                String jsTxt = this.jewelScroll + 1 + "-" + Math.min(slots.size(), this.jewelScroll + 5) + "/" + slots.size();
                this.fontRenderer.drawString(jsTxt, this.x0 + 384 - 14 - this.fontRenderer.getStringWidth(jsTxt), this.y0 + 120, 8022608);
            }
            boolean free = js.tagCount() < Gear.sockets(held);
            for (int i = 0; i + this.jewelScroll < slots.size() && i < 5; ++i) {
                int sIdx = slots.get(i + this.jewelScroll);
                int y = this.y0 + 132 + i * 18;
                ItemStack s = this.mc.player.inventory.getStackInSlot(sIdx);
                UiKit.item(this.itemRender, s, rx + 4, y - 1);
                this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", Jewelry.jewelLine(Jewelry.jewelData(s)), rw - 82), rx + 22, y + 3, 14077108);
                boolean ih = UiKit.in(mx, my, this.x0 + 384 - 58, y, 48, 14);
                UiKit.button(this.fontRenderer, this.x0 + 384 - 58, y, 48, 14, "In " + this.insertFee(sIdx), free && this.canInsert(sIdx), this.a.to("in" + i, ih ? 1.0f : 0.0f, 20.0f), 8374330);
            }
            if (slots.isEmpty()) {
                this.fontRenderer.drawString("Cut one on the left.", rx + 6, this.y0 + 134, 8022608);
            }
        }
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
        if (this.a.openT(0.28f) >= 1.0f && (tip = this.tooltip(mx, my)) != null && !tip.isEmpty()) {
            this.drawHoveringText(tip, mx, my);
        }
    }

    private void drawFuse(int mx, int my) {
        List<int[]> rows = this.fuseRows();
        int maxF = Math.max(0, rows.size() - 5);
        if (this.fuseScroll > maxF) {
            this.fuseScroll = maxF;
        }
        for (int i = 0; i + this.fuseScroll < rows.size() && i < 5; ++i) {
            int[] row = rows.get(i + this.fuseScroll);
            int y = this.fuseY(i);
            boolean ok = row[3] >= 3;
            UiKit.rect(this.x0 + 12, y, this.x0 + 188, y + 23, i % 2 == 0 ? 0x40000000 : 0x20000000);
            UiKit.item(this.itemRender, this.mc.player.inventory.getStackInSlot(row[0]), this.x0 + 14, y + 3);
            String l1 = Gear.GEM_NAME[row[1]] + " " + Gear.GRADE[row[2]] + " x" + row[3];
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", l1, 96), this.x0 + 33, y + 3, ok ? 14077108 : 8022608);
            this.fontRenderer.drawString("3 > " + Gear.GRADE[row[2] + 1], this.x0 + 33, y + 13, ok ? 0x8CFF8C : 8022608);
            boolean h = UiKit.in(mx, my, this.x0 + 132, y + 4, 52, 14);
            UiKit.button(this.fontRenderer, this.x0 + 132, y + 4, 52, 14, "Fuse " + Bench.FUSE_COST[row[2] + 1], this.canFuse(row), this.a.to("fu" + i, h && this.canFuse(row) ? 1.0f : 0.0f, 20.0f), 14725184);
        }
        int hy = this.fuseY(Math.min(Math.max(rows.size(), 1), 5)) + 4;
        if (rows.isEmpty()) {
            this.fontRenderer.drawString("No Rough or Fine jewels yet.", this.x0 + 14, this.fuseY(0) + 4, 8022608);
            hy = this.fuseY(0) + 22;
        }
        this.fontRenderer.drawString("Needs 3 of one gem and grade.", this.x0 + 14, hy, 8022608);
        this.fontRenderer.drawString("Best secondary stats are kept.", this.x0 + 14, hy + 10, 8022608);
        if (rows.size() > 5) {
            this.fontRenderer.drawString("Scroll: " + (this.fuseScroll + 1) + "-" + Math.min(rows.size(), this.fuseScroll + 5) + " of " + rows.size(), this.x0 + 14, hy + 20, 8022608);
        }
    }

    private List<String> tooltip(int mx, int my) {
        int rw;
        ArrayList<String> tip = new ArrayList<String>();
        if (this.mode == 1) {
            List<int[]> rows = this.fuseRows();
            int fs = Math.max(0, Math.min(this.fuseScroll, Math.max(0, rows.size() - 5)));
            for (int i = 0; i + fs < rows.size() && i < 5; ++i) {
                int[] row = rows.get(i + fs);
                if (!UiKit.in(mx, my, this.x0 + 12, this.fuseY(i), 118, 23)) continue;
                List<Integer> set = Bench.fuseSet(this.mc.player, row[0]);
                if (set == null) {
                    tip.add("\u00a77Collect " + (3 - row[3]) + " more to fuse.");
                    return tip;
                }
                tip.add("\u00a77Fuses into (Perfect's random -3 not shown):");
                tip.addAll(this.getItemToolTip(Jewelry.jewel(Bench.fused(this.mc.player, set, null))));
                return tip;
            }
        }
        for (int g = 0; g < Gear.GEM.length && this.mode == 0; ++g) {
            if (!UiKit.in(mx, my, this.gemX(g), this.gemY(g), 16, 18)) continue;
            tip.addAll(this.getItemToolTip(new ItemStack(Jewelry.GEMS[g])));
            tip.add("\u00a77You have " + this.have(new ItemStack(Jewelry.GEMS[g])));
            return tip;
        }
        for (int i = 0; i < 9 && this.mode == 0; ++i) {
            if (!UiKit.in(mx, my, this.x0 + 12, this.reagentY(i), 136, 11)) continue;
            ItemStack rs = Bench.reagent(i);
            tip.add(rs.getDisplayName());
            if (i < 8) {
                tip.add("\u00a7a+1 " + Gear.STAT[i] + " \u00a77per reagent (+2 in a Perfect jewel)");
                tip.add("\u00a78" + Gear.STAT[i] + ": " + Gear.STAT_HELP[i] + " per point");
            } else {
                tip.add("\u00a76Raises the jewel grade:");
                tip.add("\u00a770 = Rough, 1-2 = Fine, 3+ = Perfect");
                tip.add("\u00a78Perfect doubles reagent stats but one random stat gets -3.");
                tip.add("\u00a78Legendary gems need at least one.");
            }
            tip.add("\u00a77You have " + this.have(rs));
            return tip;
        }
        if (this.mode == 0 && UiKit.in(mx, my, this.x0 + 12, this.y0 + 204, 176, 22)) {
            int gr = Bench.grade(this.r[8]);
            NBTTagCompound pv = new NBTTagCompound();
            pv.setInteger("g", this.gem);
            pv.setInteger("gr", gr);
            int[] sec = new int[14];
            for (int i = 0; i < 8; ++i) {
                sec[i] = this.r[i] * (gr == 2 ? 2 : 1);
            }
            pv.setIntArray("sec", sec);
            tip.add("\u00a77Preview (the random -3 of a Perfect jewel is not shown):");
            tip.addAll(this.getItemToolTip(Jewelry.jewel(pv)));
            return tip;
        }
        ItemStack held = this.mc.player.getHeldItemMainhand();
        if (!Gear.isGear(held) || !Gear.rolled(held)) {
            return null;
        }
        int rx = this.rightX();
        if (UiKit.in(mx, my, rx, this.y0 + 28, rw = this.x0 + 384 - 10 - rx, 22)) {
            return this.getItemToolTip(held);
        }
        NBTTagList js = Gear.jewels(held);
        for (int i = 0; i < js.tagCount(); ++i) {
            if (!UiKit.in(mx, my, rx + 4, this.y0 + 56 + i * 16, this.x0 + 384 - 62 - rx - 4, 14)) continue;
            tip.addAll(this.getItemToolTip(Jewelry.jewel(js.getCompoundTagAt(i))));
            tip.add("\u00a78Out: returns the jewel for 20 Soul Coins.");
            tip.add("\u00a78Putting a jewel in costs 5 / 15 / 40 (Rough / Fine / Perfect).");
            return tip;
        }
        int[] en = Gear.enchant(held);
        if (en != null && UiKit.in(mx, my, rx + 4, this.y0 + 106, rw - 8, 11)) {
            tip.add(Gear.enchantName(en[0], en[1]));
            tip.add((Gear.cursed(en[0]) ? "\u00a7c" : "\u00a77") + Gear.enchantDesc(en[0], en[1]));
            tip.add("\u00a78A Scroll of Cleansing removes it; a new scroll replaces it.");
            return tip;
        }
        List<Integer> slots = this.jewelSlots();
        int jsc = Math.max(0, Math.min(this.jewelScroll, Math.max(0, slots.size() - 5)));
        for (int i = 0; i + jsc < slots.size() && i < 5; ++i) {
            if (!UiKit.in(mx, my, rx + 4, this.y0 + 131 + i * 18, this.x0 + 384 - 62 - rx - 4, 16)) continue;
            return this.getItemToolTip(this.mc.player.inventory.getStackInSlot(slots.get(i + jsc)));
        }
        return null;
    }
}

