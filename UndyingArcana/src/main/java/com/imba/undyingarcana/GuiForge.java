/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.RelicAltar;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

@SideOnly(value=Side.CLIENT)
public class GuiForge
extends GuiScreen {
    private static final int W = 300;
    private static final int H = 212;
    private static final int PER_ROW = 13;
    private static final int ROWS = 2;
    private static final int[] QRGB = new int[]{0xFFFFFF, 0x55FF55, 0x5555FF, 0xAA00AA, 0xFFAA00};
    private static final String[] TABS = new String[]{"Combine", "Reroll", "Reforge"};
    private final UiKit.Anim a = new UiKit.Anim();
    private final List<Integer> sel = new ArrayList<Integer>();
    private int x0;
    private int y0;
    private int tab;
    private int scroll;

    public void initGui() {
        this.x0 = (this.width - 300) / 2;
        this.y0 = (this.height - 212) / 2;
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    private List<Integer> relics() {
        ArrayList<Integer> out = new ArrayList<Integer>();
        for (int i = 0; i < this.mc.player.inventory.mainInventory.size(); ++i) {
            ItemStack s = this.mc.player.inventory.getStackInSlot(i);
            if (!this.valid(s)) continue;
            out.add(i);
        }
        return out;
    }

    /** Relics or weapons for Combine, relics for Reroll, rolled weapons for Reforge. */
    private boolean valid(ItemStack s) {
        if (this.tab == 0) {
            return RelicAltar.combinable(s);
        }
        return this.tab == 2 ? Gear.affixable(s) && Gear.rolled(s) : Relics.isRelic(s) && Gear.rolled(s);
    }

    private boolean hasShard() {
        for (int i = 0; i < this.mc.player.inventory.getSizeInventory(); ++i) {
            if (this.mc.player.inventory.getStackInSlot(i).getItem() == ModItems.RELIC_SHARD) {
                return true;
            }
        }
        return false;
    }

    private int maxScroll(int count) {
        return Math.max(0, (count + 13 - 1) / 13 - 2);
    }

    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            int ms = this.maxScroll(this.relics().size());
            this.scroll = Math.max(0, Math.min(ms, this.scroll + (d > 0 ? -1 : 1)));
        }
    }

    private ItemStack at(int slot) {
        return this.mc.player.inventory.getStackInSlot(slot);
    }

    private int tabX(int t) {
        int x = this.x0 + 12;
        for (int i = 0; i < t; ++i) {
            x += this.fontRenderer.getStringWidth(TABS[i]) + 16;
        }
        return x;
    }

    private int cellX(int i) {
        return this.x0 + 12 + i % 13 * 21;
    }

    private int cellY(int i) {
        return this.y0 + 60 + i / 13 * 22;
    }

    private int innerY() {
        return this.y0 + 108;
    }

    private void clean() {
        this.sel.removeIf(s -> !this.valid(this.at((int)s)));
        if (!this.sel.isEmpty() && this.tab == 0) {
            ItemStack first = this.at(this.sel.get(0));
            int q = Gear.quality(first);
            this.sel.removeIf(s -> Gear.quality(this.at((int)s)) != q || !RelicAltar.sameKind(first, this.at((int)s)));
        }
    }

    private int cost() {
        if (this.sel.isEmpty()) {
            return 0;
        }
        int q = Gear.quality(this.at(this.sel.get(0)));
        if (this.tab == 2) {
            return RelicAltar.reforgeCost(this.at(this.sel.get(0)));
        }
        return this.tab == 0 ? RelicAltar.COMBINE_COST[Math.min(4, q + 1)] : RelicAltar.rerollCost(q);
    }

    private boolean canAct() {
        boolean rich;
        if (this.sel.isEmpty()) {
            return false;
        }
        boolean bl = rich = Coins.count(this.mc.player) >= this.cost() || this.mc.player.capabilities.isCreativeMode;
        if (this.tab == 0) {
            return this.sel.size() == 3 && Gear.quality(this.at(this.sel.get(0))) < 4 && rich;
        }
        if (this.tab == 2) {
            return rich && (this.mc.player.capabilities.isCreativeMode || this.hasShard());
        }
        return !Relics.sameKind(Relics.defOf(this.at(this.sel.get(0)))).isEmpty() && rich;
    }

    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        if (button != 0 || this.a.openT(0.28f) < 1.0f) {
            return;
        }
        this.clean();
        for (int t = 0; t < TABS.length; ++t) {
            if (t == this.tab || !UiKit.in(mx, my, this.tabX(t) - 2, this.y0 + 28, this.fontRenderer.getStringWidth(TABS[t]) + 4, 14)) continue;
            this.tab = t;
            this.sel.clear();
            UiKit.click();
            return;
        }
        List<Integer> rs = this.relics();
        int maxS = this.maxScroll(rs.size());
        if (this.scroll > maxS) {
            this.scroll = maxS;
        }
        int start = this.scroll * 13;
        for (int i = 0; i + start < rs.size() && i < 26; ++i) {
            if (!UiKit.in(mx, my, this.cellX(i), this.cellY(i), 18, 18)) continue;
            int slot = rs.get(i + start);
            if (this.sel.contains(slot)) {
                this.sel.remove((Object)slot);
            } else if (this.tab >= 1) {
                this.sel.clear();
                this.sel.add(slot);
            } else if (this.sel.isEmpty() || Gear.quality(this.at(slot)) != Gear.quality(this.at(this.sel.get(0))) || !RelicAltar.sameKind(this.at(slot), this.at(this.sel.get(0)))) {
                this.sel.clear();
                this.sel.add(slot);
            } else if (this.sel.size() < 3) {
                this.sel.add(slot);
            }
            UiKit.click();
            return;
        }
        int by = this.innerY() + 74;
        if (UiKit.in(mx, my, this.x0 + 16, by, 130, 16) && this.canAct()) {
            if (this.tab == 0) {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(5, this.sel.get(0), this.sel.get(1) | this.sel.get(2) << 8));
            } else {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(this.tab == 2 ? 7 : 6, this.sel.get(0), 0));
            }
            this.sel.clear();
            UiKit.click();
        }
    }

    private void slot(int x, int y, ItemStack s, int q) {
        UiKit.inset(x, y, 24, 24, -435418616);
        GuiForge.frameRect(x, y, 24, 24, 0xFF000000 | QRGB[q]);
        if (!s.isEmpty()) {
            this.drawGradientRect(x + 1, y + 1, x + 23, y + 23, 0x10000000 | QRGB[q], 0x48000000 | QRGB[q]);
            UiKit.magicCircle(1, x + 12, y + 12, 14.0f, this.a.time() * 0.6f, 0x60000000 | QRGB[q]);
            GlStateManager.enableBlend();
            UiKit.item(this.itemRender, s, x + 4, y + 4);
        }
    }

    public void drawScreen(int mx, int my, float pt) {
        this.a.frame();
        this.clean();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(0, 0, this.width, this.height, dim << 24, dim + 16 << 24);
        UiKit.beginOpen(this.a, this.x0 + 150, this.y0 + 106);
        UiKit.panel(this.x0, this.y0, 300, 212);
        UiKit.header(this.fontRenderer, this.x0, this.y0, 300, "RELIC FORGE");
        String cs = String.format("%,d", Coins.count(this.mc.player));
        int cw = this.fontRenderer.getStringWidth(cs);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), this.x0 + 300 - 30 - cw, this.y0 + 4);
        this.fontRenderer.drawStringWithShadow(cs, this.x0 + 300 - 12 - cw, this.y0 + 9, 16765008);
        for (int t = 0; t < TABS.length; ++t) {
            int tx = this.tabX(t);
            boolean h = UiKit.in(mx, my, tx - 2, this.y0 + 28, this.fontRenderer.getStringWidth(TABS[t]) + 4, 14);
            this.fontRenderer.drawStringWithShadow(TABS[t], tx, this.y0 + 30, t == this.tab ? 16769930 : (h ? 11049080 : 9208688));
        }
        float ux = this.a.to("tabx", this.tabX(this.tab) - 1, 18.0f);
        float uw = this.a.to("tabw", this.fontRenderer.getStringWidth(TABS[this.tab]) + 1, 18.0f);
        int ux0 = Math.round(ux);
        int ux1 = Math.round(ux + uw);
        UiKit.rect(ux0, this.y0 + 40, ux1, this.y0 + 42, -2052032);
        UiKit.rect(ux0 + 1, this.y0 + 40, ux1 - 1, this.y0 + 41, -7286);
        this.drawGradientRect(ux0, this.y0 + 34, ux1, this.y0 + 40, 14725184, 820031552);
        this.fontRenderer.drawString(this.tab == 2 ? "Your weapons" : (this.tab == 0 ? "Your relics and weapons" : "Your relics"), this.x0 + 12, this.y0 + 48, 9208688);
        List<Integer> rs = this.relics();
        int maxS = this.maxScroll(rs.size());
        if (this.scroll > maxS) {
            this.scroll = maxS;
        }
        if (maxS > 0) {
            String pg = "Scroll (" + (this.scroll + 1) + "/" + (maxS + 1) + ")";
            this.fontRenderer.drawString(pg, this.x0 + 300 - 12 - this.fontRenderer.getStringWidth(pg), this.y0 + 48, 8022608);
        }
        int start = this.scroll * 13;
        List tip = null;
        for (int i = 0; i + start < rs.size() && i < 26; ++i) {
            int x = this.cellX(i);
            int y = this.cellY(i);
            int slot = rs.get(i + start);
            ItemStack s = this.at(slot);
            int q = Gear.quality(s);
            boolean on = this.sel.contains(slot);
            float hv = this.a.to("rc" + slot, on ? 1.0f : (UiKit.in(mx, my, x, y, 18, 18) ? 0.6f : 0.0f), 18.0f);
            this.drawGradientRect(x, y, x + 18, y + 18, -15067890, UiKit.blend(-15067890, 0xFF000000 | QRGB[q], 0.18f + 0.25f * hv));
            GuiForge.frameRect(x, y, 18, 18, 0xFF000000 | QRGB[q]);
            if (hv > 0.02f) {
                UiKit.magicCircle(on ? 0 : 1, x + 9, y + 9, 11.0f + 2.0f * hv, this.a.time() * (on ? 1.2f : 0.6f), Math.round(128.0f * hv) << 24 | QRGB[q]);
                GlStateManager.enableBlend();
            }
            UiKit.item(this.itemRender, s, x + 1, y + 1);
            if (on) {
                UiKit.rect(x, y + 19, x + 18, y + 21, -2052032);
            }
            if (!UiKit.in(mx, my, x, y, 18, 18)) continue;
            tip = this.getItemToolTip(s);
        }
        if (rs.isEmpty()) {
            this.fontRenderer.drawString(this.tab == 2 ? "No weapons in your inventory." : "No relics in your inventory.", this.x0 + 12, this.y0 + 64, 8022608);
        }
        int iy = this.innerY();
        UiKit.inset(this.x0 + 10, iy, 280, 94, -670168054);
        float ready = this.a.to("ready", this.canAct() ? 1.0f : 0.0f, 8.0f);
        float pulse = 0.85f + 0.15f * (float)Math.sin(this.a.time() * 3.0f);
        int fx = this.tab == 0 ? this.x0 + 156 : this.x0 + 32;
        UiKit.magicCircle(0, fx, iy + 22, 30.0f, this.a.time() * (0.15f + 0.5f * ready), Math.round((34.0f + 96.0f * ready) * pulse) << 24 | 0xE0B040);
        UiKit.magicCircle(1, fx, iy + 22, 19.0f, -this.a.time() * (0.25f + 0.7f * ready), Math.round((24.0f + 80.0f * ready) * pulse) << 24 | 0xB070FF);
        if (this.tab == 0) {
            this.drawCombine(iy);
        } else if (this.tab == 2) {
            this.drawReforge(iy);
        } else {
            this.drawReroll(iy);
        }
        boolean bh = UiKit.in(mx, my, this.x0 + 16, iy + 74, 130, 16);
        String label = TABS[this.tab] + (this.sel.isEmpty() ? "" : " (" + this.cost() + ")");
        UiKit.button(this.fontRenderer, this.x0 + 16, iy + 74, 130, 16, label, this.canAct(), this.a.to("act", bh && this.canAct() ? 1.0f : 0.0f, 20.0f), 14725184);
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
        if (tip != null && this.a.openT(0.28f) >= 1.0f) {
            this.drawHoveringText(tip, mx, my);
        }
    }

    private void drawCombine(int iy) {
        int q = this.sel.isEmpty() ? 0 : Gear.quality(this.at(this.sel.get(0)));
        for (int k = 0; k < 3; ++k) {
            int x = this.x0 + 20 + k * 40;
            this.slot(x, iy + 10, k < this.sel.size() ? this.at(this.sel.get(k)) : ItemStack.EMPTY, q);
            if (k >= 2) continue;
            this.fontRenderer.drawString("+", x + 30, iy + 18, 9208688);
        }
        this.fontRenderer.drawString("keep", this.x0 + 32 - this.fontRenderer.getStringWidth("keep") / 2, iy + 36, 8022608);
        this.fontRenderer.drawStringWithShadow(">", this.x0 + 132, iy + 18, 16769930);
        int rq = Math.min(4, q + 1);
        this.slot(this.x0 + 144, iy + 10, this.sel.isEmpty() ? ItemStack.EMPTY : this.at(this.sel.get(0)), this.sel.isEmpty() ? 0 : rq);
        int tw = this.x0 + 300 - 14 - (this.x0 + 174);
        if (!this.sel.isEmpty()) {
            ItemStack k = this.at(this.sel.get(0));
            String name = Relics.isRelic(k) ? Relics.DEFS[Relics.defOf((ItemStack)k)].name : k.getDisplayName();
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", name, tw), this.x0 + 174, iy + 12, QRGB[rq]);
            String step = q >= 4 ? "Already Legendary" : Gear.QUALITY[q] + " > " + Gear.QUALITY[rq];
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", step, tw), this.x0 + 174, iy + 23, q >= 4 ? 0xE05050 : 8022608);
        } else {
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", "Pick 3 relics or 3 weapons", tw), this.x0 + 174, iy + 18, 8022608);
        }
        this.fontRenderer.drawString("Same kind and quality. The first pick is kept;", this.x0 + 16, iy + 50, 9208688);
        this.fontRenderer.drawString("jewels of the other two come back.", this.x0 + 16, iy + 60, 9208688);
    }

    private void drawReroll(int iy) {
        if (this.sel.isEmpty()) {
            this.slot(this.x0 + 20, iy + 10, ItemStack.EMPTY, 0);
            this.fontRenderer.drawString("Pick a relic above", this.x0 + 52, iy + 18, 8022608);
            this.fontRenderer.drawString("It becomes a random other relic of its kind.", this.x0 + 16, iy + 50, 9208688);
            this.fontRenderer.drawString("Quality, jewels and enchant stay.", this.x0 + 16, iy + 60, 9208688);
            return;
        }
        ItemStack s = this.at(this.sel.get(0));
        int q = Gear.quality(s);
        int def = Relics.defOf(s);
        this.slot(this.x0 + 20, iy + 10, s, q);
        int tw = this.x0 + 300 - 14 - (this.x0 + 52);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", Relics.DEFS[def].name, tw), this.x0 + 52, iy + 12, QRGB[q]);
        int js = Gear.jewels(s).tagCount();
        String kind = Relics.kindName(def) + ", " + Gear.QUALITY[q] + ", " + js + " jewel" + (js == 1 ? "" : "s");
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", kind, tw), this.x0 + 52, iy + 23, 8022608);
        boolean none = Relics.sameKind(def).isEmpty();
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", none ? "There is no other relic of this kind." : "Becomes a random other " + Relics.kindName(def) + ".", 268), this.x0 + 16, iy + 50, none ? 0xE05050 : 9208688);
        this.fontRenderer.drawString("Quality, jewels and enchant stay.", this.x0 + 16, iy + 60, 9208688);
    }

    private void drawReforge(int iy) {
        if (this.sel.isEmpty()) {
            this.slot(this.x0 + 20, iy + 10, ItemStack.EMPTY, 0);
            this.fontRenderer.drawString("Pick a weapon above", this.x0 + 52, iy + 18, 8022608);
            this.fontRenderer.drawString("Rerolls its affix lines; 10% chance of +1 quality.", this.x0 + 16, iy + 50, 9208688);
            this.fontRenderer.drawString("Costs 1 Relic Shard. Level and talents stay.", this.x0 + 16, iy + 60, 9208688);
            return;
        }
        ItemStack s = this.at(this.sel.get(0));
        int q = Gear.quality(s);
        this.slot(this.x0 + 20, iy + 10, s, q);
        int tw = this.x0 + 300 - 14 - (this.x0 + 52);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", s.getDisplayName(), tw), this.x0 + 52, iy + 8, QRGB[q]);
        int[] ax = Gear.affixes(s);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < ax.length; i += 2) {
            if (ax[i] < 0 || ax[i] >= 14) continue;
            sb.append(sb.length() == 0 ? "" : ", ").append("+").append(ax[i + 1]).append(" ").append(Gear.STAT[ax[i]]);
        }
        String now = Gear.QUALITY[q] + ": " + (sb.length() == 0 ? "no affix lines" : sb.toString());
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", now, tw), this.x0 + 52, iy + 19, 0x7F9FFF);
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", Gear.AFFIX_SLOTS[q] + " line(s) at " + Gear.QUALITY[q] + (q < 3 ? ", 10% chance of " + Gear.QUALITY[q + 1] : ""), tw), this.x0 + 52, iy + 30, 8022608);
        boolean shard = this.mc.player.capabilities.isCreativeMode || this.hasShard();
        this.fontRenderer.drawString(shard ? "Uses 1 Relic Shard and " + this.cost() + " coins." : "You need a Relic Shard.", this.x0 + 16, iy + 50, shard ? 9208688 : 0xE05050);
        this.fontRenderer.drawString("Weapon level, talents, jewels stay.", this.x0 + 16, iy + 60, 9208688);
    }

    private static void frameRect(int x, int y, int w, int h, int argb) {
        UiKit.rect(x - 1, y - 1, x + w + 1, y, argb);
        UiKit.rect(x - 1, y + h, x + w + 1, y + h + 1, argb);
        UiKit.rect(x - 1, y - 1, x, y + h + 1, argb);
        UiKit.rect(x + w, y - 1, x + w + 1, y + h + 1, argb);
    }
}

