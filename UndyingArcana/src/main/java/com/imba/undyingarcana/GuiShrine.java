/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 */
package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class GuiShrine
extends GuiScreen {
    private static final int W = 300;
    private static final int H = 196;
    private static final int[] COL = new int[]{0x8CFF8C, 16765008, 7250175};
    private static final int[] AMOUNTS = new int[]{10, 50, 100, 500};
    private final UiKit.Anim a = new UiKit.Anim();
    private Econ.State st;
    private long at;
    private int x0;
    private int y0;
    private int sel = -1;
    private boolean refreshSent;

    public GuiShrine(String json) {
        this.econ(json);
    }

    public void econ(String json) {
        try {
            this.st = (Econ.State)new Gson().fromJson(json, Econ.State.class);
            this.at = System.currentTimeMillis();
            this.refreshSent = false;
        }
        catch (RuntimeException e) {
            this.st = null;
        }
        if (this.st != null && (this.sel < 0 || this.st.left[this.sel] > 0)) {
            this.sel = -1;
            for (int b = 0; b < 3; ++b) {
                if (this.st.left[b] > 0 || this.sel >= 0 && !((float)this.st.prog[b] * 1.0f / (float)this.st.goal[b] > (float)this.st.prog[this.sel] * 1.0f / (float)this.st.goal[this.sel])) continue;
                this.sel = b;
            }
        }
    }

    public void initGui() {
        this.x0 = (this.width - 300) / 2;
        this.y0 = (this.height - 196) / 2;
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    private int cardX(int b) {
        return this.x0 + 12 + b * 94;
    }

    private long gone() {
        return (System.currentTimeMillis() - this.at) / 50L;
    }

    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        if (button != 0 || this.st == null || this.a.openT(0.28f) < 1.0f) {
            return;
        }
        long g = this.gone();
        for (int b = 0; b < 3; ++b) {
            if (!UiKit.in(mx, my, this.cardX(b), this.y0 + 32, 88, 112) || (long)this.st.left[b] - g > 0L || b == this.sel) continue;
            this.sel = b;
            UiKit.click();
            return;
        }
        for (int i = 0; i < AMOUNTS.length; ++i) {
            if (!UiKit.in(mx, my, this.x0 + 12 + i * 70, this.y0 + 154, 64, 18) || !this.canGive(i)) continue;
            SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(3, this.sel, AMOUNTS[i]));
            UiKit.click();
        }
    }

    private boolean canGive(int i) {
        return this.sel >= 0 && (long)this.st.left[this.sel] - this.gone() <= 0L && (Coins.count(this.mc.player) >= Math.min(AMOUNTS[i], this.st.goal[this.sel] - this.st.prog[this.sel]) || this.mc.player.capabilities.isCreativeMode);
    }

    public void drawScreen(int mx, int my, float pt) {
        this.a.frame();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(0, 0, this.width, this.height, dim << 24, dim + 16 << 24);
        UiKit.beginOpen(this.a, this.x0 + 150, this.y0 + 98);
        UiKit.panel(this.x0, this.y0, 300, 196);
        UiKit.header(this.fontRenderer, this.x0, this.y0, 300, "SOUL SHRINE");
        String cs = String.format("%,d", Coins.count(this.mc.player));
        int cw = this.fontRenderer.getStringWidth(cs);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), this.x0 + 300 - 30 - cw, this.y0 + 4);
        this.fontRenderer.drawStringWithShadow(cs, this.x0 + 300 - 12 - cw, this.y0 + 9, 16765008);
        ArrayList<String> tip = null;
        if (this.st != null) {
            ItemStack[] icons = new ItemStack[]{new ItemStack(Items.EXPERIENCE_BOTTLE), new ItemStack(ModItems.SOUL_COIN), new ItemStack(Power.MANA_POTION)};
            long gone = this.gone();
            for (int b = 0; b < 3; ++b) {
                if (this.st.left[b] > 0 && (long)this.st.left[b] - gone <= 0L && !this.refreshSent) {
                    this.refreshSent = true;
                    SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(4, 0, 0));
                }
                int x = this.cardX(b);
                int y = this.y0 + 32;
                boolean active = (long)this.st.left[b] - gone > 0L;
                boolean h = UiKit.in(mx, my, x, y, 88, 112);
                float hv = this.a.to("card" + b, h || b == this.sel ? 1.0f : 0.0f, 16.0f);
                UiKit.inset(x, y, 88, 112, -351006709);
                this.drawGradientRect(x + 1, y + 1, x + 87, y + 70, (active ? 80 : Math.round(32.0f + 40.0f * hv)) << 24 | COL[b], 0 | COL[b]);
                UiKit.rect(x + 1, y + 1, x + 87, y + 3, 0xFF000000 | COL[b]);
                float tm = this.a.time();
                float sp = active ? 0.8f : 0.2f + 0.4f * hv;
                UiKit.magicCircle(0, x + 44, y + 26, 26.0f + 2.0f * hv, tm * sp, (active ? 144 : 56 + Math.round(64.0f * hv)) << 24 | COL[b]);
                UiKit.magicCircle(1, x + 44, y + 26, 15.0f, -tm * sp * 1.6f, (active ? 112 : 36 + Math.round(48.0f * hv)) << 24 | COL[b]);
                GlStateManager.enableBlend();
                if (b == this.sel) {
                    GuiShrine.frameRect(x, y, 88, 112, -2052032);
                } else if (h && !active) {
                    GuiShrine.frameRect(x, y, 88, 112, -9741770);
                }
                GlStateManager.pushMatrix();
                GlStateManager.translate((float)(x + 28), (float)(y + 10 - Math.round(2.0f * hv)), (float)0.0f);
                GlStateManager.scale((float)2.0f, (float)2.0f, (float)1.0f);
                UiKit.item(this.itemRender, icons[b], 0, 0);
                GlStateManager.popMatrix();
                String n = Econ.BLESSING[b];
                String d = Econ.BLESSING_DESC[b];
                this.fontRenderer.drawStringWithShadow(n, x + 44 - this.fontRenderer.getStringWidth(n) / 2, y + 50, COL[b]);
                this.fontRenderer.drawStringWithShadow(d, x + 44 - this.fontRenderer.getStringWidth(d) / 2, y + 62, 11049080);
                if (active) {
                    long s = ((long)this.st.left[b] - gone) / 20L;
                    String t = String.format("%d:%02d left", s / 60L, s % 60L);
                    this.fontRenderer.drawStringWithShadow(t, x + 44 - this.fontRenderer.getStringWidth(t) / 2, y + 90, 0x8CFF8C);
                } else {
                    int c = COL[b];
                    UiKit.bar(x + 8, y + 92, 72, 7, (float)this.st.prog[b] / (float)this.st.goal[b], 0xFF000000 | c, 0xFF000000 | GuiShrine.lighten(c));
                }
                if (!h) continue;
                tip = new ArrayList<String>();
                tip.add(n + ": " + d + " for everyone, 1 hour");
                tip.add(active ? "\u00a7aActive" : "\u00a77" + this.st.prog[b] + " / " + this.st.goal[b] + " coins");
                if (this.st.top[b] == null || this.st.top[b].isEmpty()) continue;
                tip.add("\u00a78Top: " + this.st.top[b]);
            }
            for (int i = 0; i < AMOUNTS.length; ++i) {
                boolean bh = UiKit.in(mx, my, this.x0 + 12 + i * 70, this.y0 + 154, 64, 18);
                boolean can = this.canGive(i);
                String label = "  +" + AMOUNTS[i];
                UiKit.button(this.fontRenderer, this.x0 + 12 + i * 70, this.y0 + 154, 64, 18, label, can, bh && can ? 1.0f : 0.0f, 14725184);
                int tw = this.fontRenderer.getStringWidth(label);
                GlStateManager.pushMatrix();
                GlStateManager.translate((float)(this.x0 + 12 + i * 70 + (64 - tw) / 2 + 1), (float)(this.y0 + 159 - (bh && can ? 1 : 0)), (float)0.0f);
                GlStateManager.scale((float)0.5f, (float)0.5f, (float)1.0f);
                UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), 0, 0);
                GlStateManager.popMatrix();
            }
            String foot = this.sel >= 0 ? "Donating to " + Econ.BLESSING[this.sel] : "Every blessing is active";
            this.fontRenderer.drawString(foot, this.x0 + 12, this.y0 + 178, 8022608);
        }
        UiKit.endOpen();
        if (tip != null) {
            this.drawHoveringText(tip, mx, my);
        }
        super.drawScreen(mx, my, pt);
    }

    private static int lighten(int c) {
        int r = Math.min(255, (c >> 16 & 0xFF) + 60);
        int g = Math.min(255, (c >> 8 & 0xFF) + 60);
        int b = Math.min(255, (c & 0xFF) + 60);
        return r << 16 | g << 8 | b;
    }

    private static void frameRect(int x, int y, int w, int h, int argb) {
        UiKit.rect(x - 1, y - 1, x + w + 1, y, argb);
        UiKit.rect(x - 1, y + h, x + w + 1, y + h + 1, argb);
        UiKit.rect(x - 1, y - 1, x, y + h + 1, argb);
        UiKit.rect(x + w, y - 1, x + w + 1, y + h + 1, argb);
    }
}

