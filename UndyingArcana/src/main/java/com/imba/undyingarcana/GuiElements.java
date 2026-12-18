package com.imba.undyingarcana;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Element mastery tree: XP bar, 3 tiers x 3 branches, the level 10 Ultimate and a paid reset. */
@SideOnly(value=Side.CLIENT)
public class GuiElements
extends GuiScreen {
    private static final int W = 360;
    private static final int H = 296;
    private static final int CARD_W = 98;
    private static final int CARD_H = 50;
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0;
    private int y0;
    private int el;
    private String confirm = "";

    public GuiElements(int el) {
        this.el = el;
    }

    // ---- client view of the synced mastery data (GuiWeave.data: em, et, mc) ----

    static int[] curve() {
        int[] c = GuiWeave.data.getIntArray("mc");
        return c.length >= ElementMastery.MAX_LEVEL ? c : ElementMastery.DEFAULT_CURVE;
    }

    static int xp(int e) {
        int[] a = GuiWeave.data.getIntArray("em");
        return e >= 0 && e < a.length ? a[e] : 0;
    }

    static int level(int e) {
        int[] c = GuiElements.curve();
        int x = GuiElements.xp(e);
        int lv = 1;
        for (int i = 1; i < ElementMastery.MAX_LEVEL; ++i) {
            if (x < c[i]) continue;
            lv = i + 1;
        }
        return lv;
    }

    static int pick(int e, int tier) {
        int[] a = GuiWeave.data.getIntArray("et");
        return e >= 0 && e < a.length ? a[e] >> tier * 2 & 3 : 0;
    }

    /** 0..1 progress inside the current level (1 at max). */
    static float progress(int e) {
        int lv = GuiElements.level(e);
        if (lv >= ElementMastery.MAX_LEVEL) {
            return 1.0f;
        }
        int[] c = GuiElements.curve();
        return (float)(GuiElements.xp(e) - c[lv - 1]) / (float)Math.max(1, c[lv] - c[lv - 1]);
    }

    /** "Fire Lv 6 · Wildfire, Cremation" for spell tooltips. */
    static String summary(int e) {
        if (e < 0 || e >= 8) {
            return "";
        }
        StringBuilder b = new StringBuilder("§" + "7" + Magic.ELEMENT_NAME[e] + " Lv " + GuiElements.level(e));
        String sep = " · ";
        for (int t = 0; t < 3; ++t) {
            int p = GuiElements.pick(e, t);
            if (p == 0) continue;
            b.append(sep).append("§d").append(ElementPerks.get(e, t, p).name);
            sep = "§7, ";
        }
        return b.toString();
    }

    private static List<Integer> learned() {
        int[] el = PowerHud.elements();
        ArrayList<Integer> out = new ArrayList<Integer>();
        for (int e = 0; e < 8; ++e) {
            for (int i = 0; i < 8 && i < el[8]; ++i) {
                if (el[i] != e) continue;
                out.add(e);
                break;
            }
        }
        return out;
    }

    // ---- layout ----

    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = HubNav.panelY(this.height, H);
    }

    private float fitScale() {
        return UiKit.fit(this, W, H + HubNav.HEIGHT + HubNav.GAP);
    }

    private int unscaleX(int mx) {
        return Math.round(this.width / 2.0f + (mx - this.width / 2.0f) / this.fitScale());
    }

    private int unscaleY(int my) {
        return Math.round(this.height / 2.0f + (my - this.height / 2.0f) / this.fitScale());
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    private int cardX(int c) {
        return this.x0 + 44 + c * (CARD_W + 4);
    }

    private int rowY(int t) {
        return this.y0 + 72 + t * (CARD_H + 4);
    }

    private int respecCost() {
        int n = 0;
        for (int t = 0; t < 3; ++t) {
            if (GuiElements.pick(this.el, t) == 0) continue;
            ++n;
        }
        return n * ElementMastery.RESPEC_PER_PICK;
    }

    private void step(int dir) {
        List<Integer> l = GuiElements.learned();
        if (l.isEmpty()) {
            return;
        }
        int i = l.indexOf(this.el);
        i = i < 0 ? 0 : (i + dir + l.size()) % l.size();
        this.el = l.get(i);
        this.confirm = "";
    }

    protected void keyTyped(char ch, int key) throws IOException {
        if (key == 203) {
            this.step(-1);
            return;
        }
        if (key == 205) {
            this.step(1);
            return;
        }
        if (key == 1 || this.mc.gameSettings.keyBindInventory.isActiveAndMatches(key)) {
            this.mc.displayGuiScreen(new GuiGrimoire());
            return;
        }
        super.keyTyped(ch, key);
    }

    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = this.unscaleX(rawX);
        int my = this.unscaleY(rawY);
        super.mouseClicked(mx, my, button);
        if (button != 0) {
            return;
        }
        if (HubNav.click(this.mc, this, HubNav.ELEMENTS, this.x0, this.y0, W, mx, my)) {
            return;
        }
        if (this.a.openT(0.28f) < 1.0f) {
            return;
        }
        if (UiKit.in(mx, my, this.x0 + 12, this.y0 + 28, 16, 16)) {
            UiKit.click();
            this.step(-1);
            return;
        }
        if (UiKit.in(mx, my, this.x0 + W - 28, this.y0 + 28, 16, 16)) {
            UiKit.click();
            this.step(1);
            return;
        }
        if (UiKit.in(mx, my, this.x0 + 12, this.y0 + H - 20, 50, 14)) {
            UiKit.click();
            this.mc.displayGuiScreen(new GuiGrimoire());
            return;
        }
        int lv = GuiElements.level(this.el);
        for (int t = 0; t < 3; ++t) {
            for (int c = 0; c < 3; ++c) {
                if (!UiKit.in(mx, my, this.cardX(c), this.rowY(t), CARD_W, CARD_H)) continue;
                if (lv < ElementMastery.TIER_LEVEL[t] || GuiElements.pick(this.el, t) != 0) {
                    this.confirm = "";
                    return;
                }
                String key = "p" + t + c;
                UiKit.click();
                if (!key.equals(this.confirm)) {
                    this.confirm = key;
                    return;
                }
                this.confirm = "";
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(30, this.el * 16 + t * 4 + c + 1, ""));
                return;
            }
        }
        int cost = this.respecCost();
        if (cost > 0 && UiKit.in(mx, my, this.x0 + W - 112, this.y0 + H - 20, 100, 14)) {
            UiKit.click();
            if (!"respec".equals(this.confirm)) {
                this.confirm = "respec";
                return;
            }
            this.confirm = "";
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(31, this.el, ""));
            return;
        }
        this.confirm = "";
    }

    public void drawScreen(int rawX, int rawY, float pt) {
        float k = this.fitScale();
        GlStateManager.pushMatrix();
        if (k < 0.999f) {
            GlStateManager.translate(this.width / 2.0f, this.height / 2.0f, 0.0f);
            GlStateManager.scale(k, k, 1.0f);
            GlStateManager.translate(-this.width / 2.0f, -this.height / 2.0f, 0.0f);
        }
        try {
            this.drawScaled(this.unscaleX(rawX), this.unscaleY(rawY), pt);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private void drawScaled(int mx, int my, float pt) {
        this.a.frame();
        float tm = this.a.time();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(-this.width, -this.height, this.width * 2, this.height * 2, dim << 24, dim + 16 << 24);
        int rgb = Magic.ELEMENT_RGB[this.el];
        UiKit.beginOpen(this.a, this.x0 + W / 2, this.y0 + H / 2);
        HubNav.draw(this.fontRenderer, this.a, HubNav.ELEMENTS, this.x0, this.y0, W, mx, my);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.magicCircle(0, (float)this.x0 + W / 2.0f, (float)this.y0 + H / 2.0f + 8.0f, 170.0f, tm * 0.04f, 0x26000000 | rgb);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "ELEMENT MASTERY");
        GlStateManager.enableBlend();
        int lv = GuiElements.level(this.el);
        int xp = GuiElements.xp(this.el);
        int[] cv = GuiElements.curve();
        // title row with arrows
        boolean hl = UiKit.in(mx, my, this.x0 + 12, this.y0 + 28, 16, 16);
        boolean hr = UiKit.in(mx, my, this.x0 + W - 28, this.y0 + 28, 16, 16);
        UiKit.button(this.fontRenderer, this.x0 + 12, this.y0 + 28, 16, 16, "<", true, this.a.to("al", hl ? 1.0f : 0.0f, 20.0f), rgb);
        UiKit.button(this.fontRenderer, this.x0 + W - 28, this.y0 + 28, 16, 16, ">", true, this.a.to("ar", hr ? 1.0f : 0.0f, 20.0f), rgb);
        String title = "§l" + Magic.ELEMENT_NAME[this.el] + "§r  §fLv " + lv + (lv >= ElementMastery.MAX_LEVEL ? " §6MAX" : "");
        this.fontRenderer.drawStringWithShadow(title, this.x0 + W / 2 - this.fontRenderer.getStringWidth(title) / 2, this.y0 + 28, rgb);
        int bx = this.x0 + 40;
        int bw = W - 80;
        UiKit.bar(bx, this.y0 + 40, bw, 7, GuiElements.progress(this.el), 0xFF000000 | rgb, 0xFF000000 | UiKit.blend(0xFF000000 | rgb, -1, 0.5f) & 0xFFFFFF);
        String xs = lv >= ElementMastery.MAX_LEVEL ? xp + " XP" : xp + " / " + cv[lv] + " XP";
        this.fontRenderer.drawString(xs, this.x0 + W / 2 - this.fontRenderer.getStringWidth(xs) / 2, this.y0 + 49, UiKit.SOFT);
        String bonus = "§a+" + 3 * (lv - 1) + "% damage §7· §b-" + String.format("%.1f", 1.5f * (float)(lv - 1)) + "% mana §8(" + Magic.ELEMENT_NAME[this.el] + " spells)";
        this.fontRenderer.drawString(bonus, this.x0 + W / 2 - this.fontRenderer.getStringWidth(bonus) / 2, this.y0 + 59, 0xFFFFFF);
        // branch rows
        String hoverDesc = null;
        String hoverName = null;
        for (int t = 0; t < 3; ++t) {
            int ry = this.rowY(t);
            int need = ElementMastery.TIER_LEVEL[t];
            boolean unlocked = lv >= need;
            int chosen = GuiElements.pick(this.el, t);
            this.fontRenderer.drawStringWithShadow("Lv", this.x0 + 16, ry + 14, unlocked ? UiKit.GOLD_TEXT : UiKit.FAINT);
            this.fontRenderer.drawStringWithShadow(String.valueOf(need), this.x0 + 20 - this.fontRenderer.getStringWidth(String.valueOf(need)) / 2 + 2, ry + 26, unlocked ? UiKit.GOLD_TEXT : UiKit.FAINT);
            for (int c = 0; c < 3; ++c) {
                int cx = this.cardX(c);
                int choice = c + 1;
                ElementPerks.Perk k = ElementPerks.get(this.el, t, choice);
                boolean h = UiKit.in(mx, my, cx, ry, CARD_W, CARD_H);
                boolean isChosen = chosen == choice;
                boolean dropped = chosen != 0 && !isChosen;
                boolean selectable = unlocked && chosen == 0;
                boolean armed = ("p" + t + c).equals(this.confirm);
                float hv = this.a.to("c" + t + c, h && selectable ? 1.0f : 0.0f, 18.0f);
                int fill = !unlocked ? -15725302 : (isChosen ? UiKit.blend(-15067890, 0xFF000000 | GuiElements.darker(rgb), 0.85f) : (dropped ? -15921388 : UiKit.blend(-15067890, -14410478, hv)));
                UiKit.rect(cx, ry, cx + CARD_W, ry + CARD_H, fill);
                if (isChosen) {
                    UiKit.magicCircle(1, cx + CARD_W - 12, ry + 12, 9.0f, tm * 0.15f, 0xA0000000 | rgb);
                }
                int edge = armed ? -2052032 : (isChosen ? 0xFF000000 | rgb : (selectable ? UiKit.blend(-12566464, 0xFF000000 | rgb, 0.4f + 0.6f * hv) : -14014944));
                UiKit.rect(cx, ry, cx + CARD_W, ry + 1, edge);
                UiKit.rect(cx, ry + CARD_H - 1, cx + CARD_W, ry + CARD_H, edge);
                UiKit.rect(cx, ry, cx + 1, ry + CARD_H, edge);
                UiKit.rect(cx + CARD_W - 1, ry, cx + CARD_W, ry + CARD_H, edge);
                int nameCol = !unlocked ? 0x606060 : (dropped ? 0x707070 : (isChosen ? 0xFFFFFF : rgb));
                this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", k.name, CARD_W - 8), cx + 4, ry + 4 - Math.round(hv), nameCol);
                int ly = ry + 15;
                int descCol = !unlocked || dropped ? 0x505050 : UiKit.SOFT;
                List<String> lines = this.fontRenderer.listFormattedStringToWidth(armed ? "§eClick again to choose. §7Resetting costs coins." : k.desc, CARD_W - 8);
                for (int i = 0; i < lines.size() && i < 3; ++i) {
                    String s = lines.get(i);
                    if (i == 2 && lines.size() > 3) {
                        s = UiKit.fit(this.fontRenderer, "", s + "...", CARD_W - 8);
                    }
                    this.fontRenderer.drawString(s, cx + 4, ly, descCol);
                    ly += 10;
                }
                if (!h) continue;
                hoverName = (isChosen ? "§a✔ " : (selectable ? "§e" : "§7")) + k.name + (unlocked ? "" : " §8(Lv " + need + ")");
                hoverDesc = k.desc;
            }
        }
        // ultimate card
        int uy = this.y0 + 236;
        boolean ultOn = lv >= ElementMastery.MAX_LEVEL;
        UiKit.rect(this.x0 + 12, uy, this.x0 + W - 12, uy + 34, ultOn ? UiKit.blend(-15067890, 0xFF000000 | GuiElements.darker(rgb), 0.9f) : -15725302);
        UiKit.rect(this.x0 + 12, uy, this.x0 + W - 12, uy + 1, ultOn ? 0xFF000000 | rgb : -14014944);
        UiKit.magicCircle(0, this.x0 + 30, uy + 17, 13.0f, ultOn ? tm * 0.2f : 0.0f, (ultOn ? 0xC0000000 : 0x40000000) | rgb);
        this.fontRenderer.drawStringWithShadow((ultOn ? "§6§lULTIMATE  §r" : "§8§lULTIMATE  §r§8") + ElementPerks.ULT_NAME[this.el] + (ultOn ? "" : "  §8(Lv 10)"), this.x0 + 48, uy + 4, ultOn ? rgb : 0x606060);
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", ElementPerks.ULT_DESC[this.el], W - 72), this.x0 + 48, uy + 15, ultOn ? UiKit.SOFT : 0x505050);
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", "Cast a 10-ring Ultimate whose main element is " + Magic.ELEMENT_NAME[this.el] + ".", W - 72), this.x0 + 48, uy + 24, UiKit.FAINT);
        // bottom buttons
        boolean hb = UiKit.in(mx, my, this.x0 + 12, this.y0 + H - 20, 50, 14);
        UiKit.button(this.fontRenderer, this.x0 + 12, this.y0 + H - 20, 50, 14, "Back", true, this.a.to("back", hb ? 1.0f : 0.0f, 20.0f), 14725184);
        int cost = this.respecCost();
        boolean hs = cost > 0 && UiKit.in(mx, my, this.x0 + W - 112, this.y0 + H - 20, 100, 14);
        String rl = cost <= 0 ? "Reset branches" : ("respec".equals(this.confirm) ? "Confirm: " + cost + "c" : "Reset (" + cost + "c)");
        UiKit.button(this.fontRenderer, this.x0 + W - 112, this.y0 + H - 20, 100, 14, rl, cost > 0, this.a.to("rs", hs ? 1.0f : 0.0f, 20.0f), 0xFF7060);
        String nav = "← → switch element";
        this.fontRenderer.drawString(nav, this.x0 + W / 2 - this.fontRenderer.getStringWidth(nav) / 2, this.y0 + H - 17, UiKit.FAINT);
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
        if (hoverName != null && this.a.openT(0.28f) >= 1.0f) {
            ArrayList<String> tip = new ArrayList<String>();
            tip.add(hoverName);
            tip.addAll(this.fontRenderer.listFormattedStringToWidth("§7" + hoverDesc, 200));
            this.drawHoveringText(tip, mx, my);
        }
    }

    private static int darker(int rgb) {
        int r = (rgb >> 16 & 0xFF) / 3;
        int g = (rgb >> 8 & 0xFF) / 3;
        int b = (rgb & 0xFF) / 3;
        return r << 16 | g << 8 | b;
    }
}
