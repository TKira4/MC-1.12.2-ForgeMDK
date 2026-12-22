/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Builds;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.GuiGuideBook;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class GuiStats
extends GuiScreen {
    public static volatile SkillNet.MsgStats data;
    private static KeyBinding key;
    private static final int W = 372;
    private static final int H = 246;
    private static final int ROW = 21;
    private static final String[] SHORT;
    private static final ResourceLocation[] ICON;
    private int x0;
    private int y0;
    private SkillNet.MsgStats view;
    private SkillNet.MsgStats seen;
    private int pending;
    private final UiKit.Anim a = new UiKit.Anim();
    private final List<float[]> pops = new ArrayList<float[]>();

    public static String keyName() {
        return key == null ? "K" : key.getDisplayName();
    }

    public static int keyCode() {
        return key == null ? -1 : key.getKeyCode();
    }

    public static void registerKey() {
        key = new KeyBinding("key.undyingarcana.stats", KeyConflictContext.IN_GAME, 37, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(key);
    }

    public void initGui() {
        this.x0 = (this.width - 372) / 2;
        this.y0 = HubNav.panelY(this.height, 246);
    }

    static boolean hasUnspentPoints() {
        return data != null && data.on && unspent(data) > 0;
    }

    private static SkillNet.MsgStats copy(SkillNet.MsgStats d) {
        return new SkillNet.MsgStats(d.on, d.level, d.xp, (int[])d.s.clone(), d.build);
    }

    private SkillNet.MsgStats view() {
        SkillNet.MsgStats d = data;
        if (d != this.seen) {
            this.seen = d;
            this.pending = Math.max(0, this.pending - 1);
            if (this.pending == 0 || this.view == null) {
                this.view = d == null ? null : GuiStats.copy(d);
            }
        }
        return this.view;
    }

    private static int total(int[] s) {
        int t = 0;
        for (int v : s) {
            t += v;
        }
        return t;
    }

    private static int unspent(SkillNet.MsgStats d) {
        return Builds.points(d.level) - GuiStats.total(d.s);
    }

    private int midX() {
        return this.x0 + 112;
    }

    private int midW() {
        return 150;
    }

    private int rowY(int i) {
        return this.y0 + 28 + i * 21;
    }

    private int plusX() {
        return this.midX() + this.midW() - 17;
    }

    private int minusX() {
        return this.plusX() - 16;
    }

    private int rightX() {
        return this.midX() + this.midW() + 6;
    }

    private int rightW() {
        return this.x0 + 372 - 10 - this.rightX();
    }

    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = this.unscaleX(rawX);
        int my = this.unscaleY(rawY);
        super.mouseClicked(mx, my, button);
        if (button == 0 && HubNav.click(this.mc, this, HubNav.STATS, this.x0, this.y0, 372, mx, my)) {
            return;
        }
        SkillNet.MsgStats d = this.view();
        if (d == null || button != 0 || this.a.openT(0.28f) < 1.0f) {
            return;
        }
        if (UiKit.in(mx, my, this.x0 + 82, this.y0 + 6, 52, 14)) {
            UiKit.click();
            this.mc.displayGuiScreen(new GuiGuideBook(this, 4));
            return;
        }
        if (UiKit.in(mx, my, this.x0 + 138, this.y0 + 6, 52, 14)) {
            UiKit.click();
            this.mc.displayGuiScreen(new GuiMartial(this));
            return;
        }
        if (UiKit.in(mx, my, this.x0 + 194, this.y0 + 6, 52, 14)) {
            UiKit.click();
            this.mc.displayGuiScreen(new GuiForms(this));
            return;
        }
        if (UiKit.in(mx, my, this.x0 + 250, this.y0 + 6, 52, 14)) {
            UiKit.click();
            this.mc.displayGuiScreen(new GuiDomain());
            return;
        }
        int n = GuiStats.isShiftKeyDown() ? 5 : 1;
        for (int i = 0; i < Builds.COUNT; ++i) {
            int y = this.rowY(i) + 3;
            if (UiKit.in(mx, my, this.plusX(), y, 14, 14) && GuiStats.unspent(d) > 0) {
                int add = Math.min(n, GuiStats.unspent(d));
                int n2 = i;
                d.s[n2] = d.s[n2] + add;
                this.send(0, i, add);
                this.pops.add(new float[]{this.plusX() - 4, y, this.a.time(), i, add});
                return;
            }
            if (!UiKit.in(mx, my, this.minusX(), y, 14, 14) || d.level >= 16 || d.s[i] <= 0) continue;
            int take = Math.min(n, d.s[i]);
            int n3 = i;
            d.s[n3] = d.s[n3] - take;
            this.send(1, i, take);
            this.pops.add(new float[]{this.minusX() - 4, y, this.a.time(), i, -take});
            return;
        }
        if (d.level >= 16 && UiKit.in(mx, my, this.rightX(), this.y0 + 178, this.rightW(), 16)) {
            SkillNet.NET.sendToServer(new SkillNet.MsgStatAct(2, 0, 0));
            UiKit.click();
        }
    }

    private void send(int op, int stat, int amount) {
        SkillNet.NET.sendToServer(new SkillNet.MsgStatAct(op, stat, amount));
        ++this.pending;
        UiKit.click();
    }

    protected void keyTyped(char c, int code) throws IOException {
        if (key != null && code == key.getKeyCode()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(c, code);
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    private static String effect(int stat, int p) {
        switch (stat) {
            case 0: {
                return String.format("+%.0f HP, -%.1f%%", Float.valueOf((float)p * 0.5f), Float.valueOf(Math.min(30.0f, (float)p * 0.15f)));
            }
            case 1: {
                return "Wand Lv " + Builds.skillLevel(p) + ", +" + Math.round((float)p * 0.6f) + "%";
            }
            case 2: {
                return "+" + p * 2 + "% fist, +" + Math.round((float)p * 0.3f) + "%";
            }
            case 3: {
                return "Weapon Lv " + Builds.skillLevel(p) + ", +" + Math.round((float)p * 0.6f) + "%";
            }
            case 4: {
                return String.format("+%.0f%% spd, %.0f%% dodge", Float.valueOf((float)p * 0.4f), Float.valueOf(Builds.dodge(p) * 100.0f));
            }
            case 5: {
                return String.format("+%.1f armor", Float.valueOf((float)p * 0.15f));
            }
            case 7: {
                return "+" + p + "% form dmg & time";
            }
        }
        return String.format("%.0f%% crit, +%d%% XP", Float.valueOf(Builds.crit(p) * 100.0f), p);
    }

    /** The panel is 246 tall (+ HubNav): on short screens draw it scaled down around the screen centre. */
    private float fitScale() {
        return UiKit.fit(this, 372, 246 + HubNav.HEIGHT + HubNav.GAP);
    }

    private int unscaleX(int mx) {
        return Math.round(this.width / 2.0f + (mx - this.width / 2.0f) / this.fitScale());
    }

    private int unscaleY(int my) {
        return Math.round(this.height / 2.0f + (my - this.height / 2.0f) / this.fitScale());
    }

    public void drawScreen(int rawX, int rawY, float pt) {
        float k = this.fitScale();
        GlStateManager.pushMatrix();
        GlStateManager.translate(this.width / 2.0f, this.height / 2.0f, 0.0f);
        GlStateManager.scale(k, k, 1.0f);
        GlStateManager.translate(-this.width / 2.0f, -this.height / 2.0f, 0.0f);
        try {
            this.drawScaled(this.unscaleX(rawX), this.unscaleY(rawY), pt);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private void drawScaled(int mx, int my, float pt) {
        ArrayList<String> lines;
        this.a.frame();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(-this.width, -this.height, this.width * 2, this.height * 2, dim << 24, dim + 16 << 24);
        SkillNet.MsgStats d = this.view();
        UiKit.beginOpen(this.a, this.x0 + 186, this.y0 + 123);
        HubNav.draw(this.fontRenderer, this.a, HubNav.STATS, this.x0, this.y0, 372, mx, my);
        UiKit.panel(this.x0, this.y0, 372, 246);
        UiKit.header(this.fontRenderer, this.x0, this.y0, 372, "CHARACTER");
        GlStateManager.enableBlend();
        boolean gh = UiKit.in(mx, my, this.x0 + 82, this.y0 + 6, 52, 14);
        UiKit.button(this.fontRenderer, this.x0 + 82, this.y0 + 6, 52, 14, UiKit.fit(this.fontRenderer, "", "Guide (" + GuiJournal.keyName() + ")", 48), true, this.a.to("guidebtn", gh ? 1.0f : 0.0f, 20.0f), 0x66CCFF);
        boolean martH = UiKit.in(mx, my, this.x0 + 138, this.y0 + 6, 52, 14);
        UiKit.button(this.fontRenderer, this.x0 + 138, this.y0 + 6, 52, 14, "Martial", true, this.a.to("martialbtn", martH ? 1.0f : 0.0f, 20.0f), 0xE0A050);
        boolean formH = UiKit.in(mx, my, this.x0 + 194, this.y0 + 6, 52, 14);
        UiKit.button(this.fontRenderer, this.x0 + 194, this.y0 + 6, 52, 14, "Forms", true, this.a.to("formbtn", formH ? 1.0f : 0.0f, 20.0f), 0x3FA34D);
        boolean domH = UiKit.in(mx, my, this.x0 + 250, this.y0 + 6, 52, 14);
        UiKit.button(this.fontRenderer, this.x0 + 250, this.y0 + 6, 52, 14, "Domain", true, this.a.to("dombtn", domH ? 1.0f : 0.0f, 20.0f), 0xD070FF);
        String coins = this.mc.player == null ? "0" : String.valueOf(Coins.count(this.mc.player));
        int cw = this.fontRenderer.getStringWidth(coins);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), this.x0 + 372 - 30 - cw, this.y0 + 4);
        this.fontRenderer.drawStringWithShadow(coins, this.x0 + 372 - 12 - cw, this.y0 + 9, 16765008);
        String hint = "Shift=5";
        if (this.x0 + 372 - 38 - cw - this.fontRenderer.getStringWidth(hint) >= this.x0 + 306) {
            this.fontRenderer.drawString(hint, this.x0 + 372 - 38 - cw - this.fontRenderer.getStringWidth(hint), this.y0 + 9, 8022608);
        }
        if (d == null) {
            UiKit.endOpen();
            return;
        }
        GlStateManager.enableBlend();
        int left = GuiStats.unspent(d);
        int tot = GuiStats.total(d.s);
        int build = Builds.build(d.level, d.s);
        int lx = this.x0 + 10;
        UiKit.inset(lx, this.y0 + 28, 96, 118, -670168054);
        float tm = this.a.time() * 20.0f;
        UiKit.magicCircle(0, lx + 48, this.y0 + 92, 44.0f * open, tm * 0.02f, 887140416);
        UiKit.magicCircle(1, lx + 48, this.y0 + 92, 27.0f * open, -tm * 0.035f, 680554751);
        this.drawGradientRect(lx + 1, this.y0 + 118, lx + 95, this.y0 + 145, 0, 0x60000000);
        String lv = "\u00a7lLv " + d.level;
        int lvw = this.fontRenderer.getStringWidth(lv);
        UiKit.rect(lx + 44 - lvw / 2, this.y0 + 31, lx + 52 + lvw - lvw / 2, this.y0 + 42, -1072558584);
        UiKit.rect(lx + 44 - lvw / 2, this.y0 + 41, lx + 52 + lvw - lvw / 2, this.y0 + 42, -5207494);
        this.fontRenderer.drawStringWithShadow(lv, lx + 48 - lvw / 2, this.y0 + 32, 16765008);
        if (this.mc.player != null) {
            GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            GuiInventory.drawEntityOnScreen((int)(lx + 48), (int)(this.y0 + 138), (int)42, (float)(lx + 48 - mx), (float)(this.y0 + 70 - my), (EntityLivingBase)this.mc.player);
            GlStateManager.enableBlend();
        }
        int need = Builds.need(d.level);
        String xps = d.level >= 100 ? "MAX LEVEL" : "XP " + d.xp + " / " + need;
        this.fontRenderer.drawStringWithShadow(xps, lx + 48 - this.fontRenderer.getStringWidth(xps) / 2, this.y0 + 150, 13154448);
        float xpT = d.level >= 100 ? 1.0f : Math.min(1.0f, (float)d.xp / (float)need);
        UiKit.bar(lx, this.y0 + 161, 96, 7, this.a.from("xp", 0.0f, xpT * open, 9.0f), -8402886, -4657040);
        UiKit.inset(lx, this.y0 + 174, 96, 62, -669511904);
        String bn = UiKit.fit(this.fontRenderer, Builds.COLOR[build] + "\u00a7l", Builds.NAME[build], 92);
        this.fontRenderer.drawStringWithShadow(bn, lx + 48 - this.fontRenderer.getStringWidth(bn) / 2, this.y0 + 179, 0xFFFFFF);
        String sub = UiKit.fit(this.fontRenderer, "", GuiStats.buildSub(build), 92);
        this.fontRenderer.drawString(sub, lx + 48 - this.fontRenderer.getStringWidth(sub) / 2, this.y0 + 190, 10390192);
        String desc = Builds.DESC[build];
        if (desc.indexOf(58) > 0 && build != 0 && build != 30) {
            String sig = UiKit.fit(this.fontRenderer, "\u00a7l", desc.substring(0, desc.indexOf(58)), 90);
            this.fontRenderer.drawStringWithShadow(sig, lx + 48 - this.fontRenderer.getStringWidth(sig) / 2, this.y0 + 206, 16769930);
            this.fontRenderer.drawString("signature", lx + 48 - this.fontRenderer.getStringWidth("signature") / 2, this.y0 + 217, 8022608);
        }
        int hover = -1;
        int tip = -1;
        boolean free = d.level < 16;
        for (int i = 0; i < Builds.COUNT; ++i) {
            int y = this.rowY(i);
            float slide = UiKit.easeOutCubic(UiKit.clamp01((this.a.time() - 0.05f - (float)i * 0.035f) / 0.24f));
            int off = Math.round((1.0f - slide) * 14.0f);
            int al = Math.max(4, Math.round(255.0f * slide)) << 24;
            boolean over = UiKit.in(mx, my, this.midX(), y, this.midW(), 20);
            float h = this.a.to("row" + i, over ? 1.0f : 0.0f, 16.0f);
            int x = this.midX() + off;
            UiKit.inset(x, y, this.midW(), 20, UiKit.blend(-670168054, -534109676, h));
            UiKit.rect(x + 1, y + 1, x + 3 + Math.round(h), y + 20 - 1, al | Builds.STAT_RGB[i]);
            float share = this.a.from("share" + i, 0.0f, tot > 0 ? (float)d.s[i] / (float)tot : 0.0f, 10.0f) * slide;
            int bw0 = (free ? this.minusX() : this.plusX()) - 4 - (x + 24);
            UiKit.rect(x + 24, y + 20 - 3, x + 24 + bw0, y + 20 - 2, 0x30FFFFFF);
            this.drawGradientRect(x + 24, y + 20 - 3, x + 24 + Math.round((float)bw0 * Math.min(1.0f, share / 0.6f)), y + 20 - 2, al | Builds.STAT_RGB[i], al | Builds.STAT_RGB[i]);
            if (h > 0.01f) {
                this.drawGradientRect(x + 1, y + 1, x + this.midW() - 1, y + 20 - 1, Math.round(34.0f * h) << 24 | Builds.STAT_RGB[i], 0);
            }
            if (slide > 0.6f) {
                this.mc.getTextureManager().bindTexture(ICON[i]);
                GlStateManager.enableBlend();
                GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
                GuiStats.drawModalRectWithCustomSizedTexture((int)(x + 5), (int)(y + 2), (float)0.0f, (float)0.0f, (int)16, (int)16, (float)16.0f, (float)16.0f);
            }
            this.fontRenderer.drawStringWithShadow(Builds.STAT[i], x + 24, y + 3, al | Builds.STAT_RGB[i]);
            int shown = Math.round(this.a.to("num" + i, d.s[i], 14.0f));
            String v = "\u00a7l" + shown;
            this.fontRenderer.drawStringWithShadow(v, (free ? this.minusX() : this.plusX()) - 4 - this.fontRenderer.getStringWidth(v) + off, y + 3, al | 0xFFFFFF);
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", GuiStats.effect(i, d.s[i]), (free ? this.minusX() : this.plusX()) - x - 26), x + 24, y + 11, al | 0x8C8370);
            if (over && slide >= 1.0f && !UiKit.in(mx, my, this.minusX(), y, 34, 20)) {
                tip = i;
            }
            if (slide < 1.0f) continue;
            boolean ph = UiKit.in(mx, my, this.plusX(), y + 3, 14, 14);
            if (free) {
                boolean mh = UiKit.in(mx, my, this.minusX(), y + 3, 14, 14);
                UiKit.button(this.fontRenderer, this.minusX(), y + 3, 14, 14, "-", d.s[i] > 0, this.a.to("bm" + i, mh ? 1.0f : 0.0f, 20.0f), Builds.STAT_RGB[i]);
            }
            UiKit.button(this.fontRenderer, this.plusX(), y + 3, 14, 14, "+", left > 0, this.a.to("bp" + i, ph ? 1.0f : 0.0f, 20.0f), Builds.STAT_RGB[i]);
            if (!ph || left <= 0) continue;
            hover = i;
        }
        int rx = this.rightX();
        int rw = this.rightW();
        UiKit.inset(rx, this.y0 + 28, rw, 126, -670168054);
        float cx = (float)rx + (float)rw / 2.0f;
        float cy = this.y0 + 90;
        float rr = 30.0f;
        int[] preview = null;
        if (hover >= 0) {
            preview = (int[])d.s.clone();
            int n = hover;
            preview[n] = preview[n] + (GuiStats.isShiftKeyDown() ? Math.min(5, left) : 1);
        }
        UiKit.magicCircle(1, cx, cy, (rr + 16.0f) * open, this.a.time() * 0.3f, 820031552);
        UiKit.magicCircle(0, cx, cy, (rr + 4.0f) * open, -this.a.time() * 0.18f, 412119295);
        this.radar(cx, cy, rr, d.s, tot, preview, open);
        this.fontRenderer.drawString("Build map", Math.round(cx) - this.fontRenderer.getStringWidth("Build map") / 2, this.y0 + 143, 8022608);
        String pts = left > 0 ? left + " point" + (left > 1 ? "s" : "") + " left" : "All points spent";
        float pulse = left > 0 ? 0.5f + 0.5f * (float)Math.sin(this.a.time() * 4.0f) : 0.0f;
        UiKit.rect(rx + 1, this.y0 + 159, rx + rw - 1, this.y0 + 173, left > 0 ? UiKit.blend(-14001616, -10432400, pulse * 0.6f) : -12832220);
        UiKit.rect(rx, this.y0 + 160, rx + rw, this.y0 + 172, left > 0 ? UiKit.blend(-14001616, -10432400, pulse * 0.6f) : -12832220);
        this.drawGradientRect(rx + 1, this.y0 + 160, rx + rw - 1, this.y0 + 172, left > 0 ? UiKit.blend(-14926304, -13733834, pulse * 0.7f) : -14278373, left > 0 ? -15851504 : -15462131);
        this.fontRenderer.drawString(pts, rx + rw / 2 - this.fontRenderer.getStringWidth(pts) / 2, this.y0 + 162, left > 0 ? 0x8CFF8C : 9208688);
        if (!free) {
            boolean rh = UiKit.in(mx, my, rx, this.y0 + 178, rw, 16);
            boolean scroll = Stats.hasRebirthScroll(this.mc.player);
            int cost = Stats.respecCost(d.level);
            String lbl = scroll ? "Respec (scroll)" : "Respec " + cost;
            UiKit.button(this.fontRenderer, rx, this.y0 + 178, rw, 16, UiKit.fit(this.fontRenderer, "", lbl, rw - 6), scroll || Coins.count(this.mc.player) >= cost || this.mc.player.capabilities.isCreativeMode, this.a.to("rb", rh ? 1.0f : 0.0f, 20.0f), 11563263);
        } else {
            int fy = this.y0 + 178;
            for (String l : this.fontRenderer.listFormattedStringToWidth("Free refunds until level 16", rw - 4)) {
                if (fy > this.y0 + 187) break;
                this.fontRenderer.drawString(l, rx + rw / 2 - this.fontRenderer.getStringWidth(l) / 2, fy, 8022608);
                fy += 9;
            }
        }
        int bx = this.midX();
        int bw = this.x0 + 372 - 10 - bx;
        int by = this.y0 + 200;
        int shownB = build;
        String head = "Build";
        if (preview != null) {
            shownB = Builds.build(d.level, preview);
            head = shownB == build ? "Build stays" : "+1 " + Builds.STAT[hover] + " makes you";
        }
        float change = this.a.to("bchange", shownB != build ? 1.0f : 0.0f, 14.0f);
        UiKit.inset(bx, by, bw, 36, UiKit.blend(-670168054, -399498232, change));
        UiKit.rect(bx + 1, by + 1, bx + 1 + Math.round((float)(bw - 2) * change), by + 2, -2052032);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", "\u00a77" + head + ": " + Builds.COLOR[shownB] + "\u00a7l" + Builds.NAME[shownB], bw - 12), bx + 6, by + 5, 0xFFFFFF);
        int ly = by + 16;
        for (String l : this.fontRenderer.listFormattedStringToWidth(Builds.DESC[shownB], bw - 12)) {
            if (ly > by + 26) break;
            this.fontRenderer.drawString(l, bx + 6, ly, 9208688);
            ly += 9;
        }
        Iterator<float[]> it = this.pops.iterator();
        while (it.hasNext()) {
            float[] p = it.next();
            float t = (this.a.time() - p[2]) / 0.7f;
            if (t >= 1.0f) {
                it.remove();
                continue;
            }
            int al = Math.max(4, Math.round(255.0f * (1.0f - t)));
            String s = (p[4] > 0.0f ? "+" : "") + (int)p[4];
            this.fontRenderer.drawStringWithShadow(s, p[0] - (float)this.fontRenderer.getStringWidth(s), p[1] - 12.0f * UiKit.easeOutCubic(t), al << 24 | Builds.STAT_RGB[(int)p[3]]);
        }
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
        if (tip >= 0) {
            lines = new ArrayList<String>();
            lines.add(Builds.STAT_COLOR[tip] + Builds.STAT[tip]);
            lines.addAll(this.fontRenderer.listFormattedStringToWidth("\u00a77" + Builds.STAT_DESC[tip], 180));
            this.drawHoveringText(lines, mx, my);
        } else if (d != null && d.level >= 16 && UiKit.in(mx, my, this.rightX(), this.y0 + 178, this.rightW(), 16)) {
            lines = new ArrayList();
            lines.add("\u00a7dRespec");
            lines.add("\u00a77Refunds every stat point.");
            lines.add("\u00a77Uses a Scroll of Rebirth if you carry one,");
            lines.add("\u00a77otherwise " + Stats.respecCost(d.level) + " Soul Coins (5 per level).");
            this.drawHoveringText(lines, mx, my);
        }
    }

    private static String buildSub(int b) {
        if (b == 0) {
            return "Build at Lv 16";
        }
        if (b == 29) {
            return "All seven";
        }
        if (b == 30) {
            return "No build";
        }
        int[] p = Builds.pair(b);
        if (p != null) {
            return SHORT[p[0]] + " + " + SHORT[p[1]];
        }
        for (int i = 0; i < Builds.COUNT; ++i) {
            if (Builds.PURE[i] != b) continue;
            return "Pure " + Builds.STAT[i];
        }
        return "";
    }

    private void radar(float cx, float cy, float r, int[] s, int tot, int[] preview, float open) {
        int i;
        int i2;
        int n = Builds.COUNT;
        float[] ax = new float[n];
        float[] ay = new float[n];
        for (int i3 = 0; i3 < n; ++i3) {
            double ang = -1.5707963267948966 + (double)(i3 * 2) * Math.PI / (double)n;
            ax[i3] = (float)Math.cos(ang);
            ay[i3] = (float)Math.sin(ang);
        }
        float[] ox = new float[n];
        float[] oy = new float[n];
        float[] ix = new float[n];
        float[] iy = new float[n];
        for (i2 = 0; i2 < n; ++i2) {
            ox[i2] = cx + ax[i2] * r;
            oy[i2] = cy + ay[i2] * r;
            ix[i2] = cx + ax[i2] * r * 40.0f / 60.0f;
            iy[i2] = cy + ay[i2] * r * 40.0f / 60.0f;
        }
        UiKit.poly(ox, oy, 1612913682);
        for (i2 = 0; i2 < n; ++i2) {
            UiKit.line(cx, cy, ox[i2], oy[i2], 1346122276);
        }
        UiKit.outline(ix, iy, 1886083638);
        UiKit.outline(ox, oy, -7570596);
        float[] px = new float[n];
        float[] py = new float[n];
        for (i = 0; i < n; ++i) {
            float share = tot > 0 ? (float)s[i] / (float)tot : 0.0f;
            float v = this.a.from("rad" + i, 0.0f, Math.min(1.0f, share / 0.6f) * open, 10.0f);
            px[i] = cx + ax[i] * r * Math.max(0.04f, v);
            py[i] = cy + ay[i] * r * Math.max(0.04f, v);
        }
        UiKit.poly(px, py, 1893773376);
        UiKit.outline(px, py, -733592);
        if (preview != null) {
            int pt = GuiStats.total(preview);
            float[] qx = new float[n];
            float[] qy = new float[n];
            for (int i4 = 0; i4 < n; ++i4) {
                float v = Math.min(1.0f, (float)preview[i4] / (float)Math.max(1, pt) / 0.6f);
                qx[i4] = cx + ax[i4] * r * Math.max(0.04f, v);
                qy[i4] = cy + ay[i4] * r * Math.max(0.04f, v);
            }
            UiKit.outline(qx, qy, -1056964609);
        }
        for (i = 0; i < n; ++i) {
            UiKit.rect(Math.round(ox[i]) - 1, Math.round(oy[i]) - 1, Math.round(ox[i]) + 2, Math.round(oy[i]) + 2, 0xFF000000 | Builds.STAT_RGB[i]);
            int lxp = Math.round(cx + ax[i] * (r + 8.0f));
            int lyp = Math.round(cy + ay[i] * (r + 8.0f)) - 4;
            this.fontRenderer.drawStringWithShadow(SHORT[i], lxp - this.fontRenderer.getStringWidth(SHORT[i]) / 2, lyp, Builds.STAT_RGB[i]);
        }
    }

    static {
        SHORT = new String[]{"VIT", "MAG", "STR", "WPN", "AGI", "DEF", "LCK", "PRI"};
        ICON = new ResourceLocation[Builds.COUNT];
        String[] n = new String[]{"vitality", "magic", "strength", "weapons", "agility", "defense", "luck", "primal"};
        for (int i = 0; i < n.length; ++i) {
            GuiStats.ICON[i] = new ResourceLocation("undyingarcana", "textures/gui/stat_" + n[i] + ".png");
        }
    }

    public static class Keys {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.phase != TickEvent.Phase.END || key == null || mc.player == null) {
                return;
            }
            while (key.isPressed()) {
                if (data == null || !GuiStats.data.on || mc.currentScreen != null) continue;
                mc.displayGuiScreen(new GuiStats());
            }
        }
    }
}

