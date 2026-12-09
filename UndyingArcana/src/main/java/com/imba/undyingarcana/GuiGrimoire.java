/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.GuiBlocks;
import com.imba.undyingarcana.GuiStats;
import com.imba.undyingarcana.GuiWeave;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellGraph;
import com.imba.undyingarcana.SpellKeys;
import com.imba.undyingarcana.SpellUltimate;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.Arrays;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class GuiGrimoire
extends GuiScreen {
    private static final int W = 360;
    private static final int H = 296;
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0;
    private int y0;
    private int elSlot;
    private int hoverEl = -1;
    private int confirmEl = -1;
    private int confirmEng = -1;

    /** The held weapon can carry an engraving (melee, not bow/gun/caster/thrown). */
    static boolean canEngrave() {
        net.minecraft.client.entity.EntityPlayerSP p = net.minecraft.client.Minecraft.getMinecraft().player;
        return p != null && Engrave.arch(p) >= 0;
    }

    /** What the row button does with the held item: 1 = engrave the weapon, 2 = write a Spell Scroll, 0 = nothing. */
    static int rowMode() {
        net.minecraft.client.entity.EntityPlayerSP p = net.minecraft.client.Minecraft.getMinecraft().player;
        if (p == null) {
            return 0;
        }
        if (SpellScrolls.BLANK != null && p.getHeldItemMainhand().getItem() == SpellScrolls.BLANK) {
            return 2;
        }
        if (Engrave.arch(p) >= 0) {
            return 1;
        }
        return SpellScrolls.BLANK != null && p.getHeldItemOffhand().getItem() == SpellScrolls.BLANK ? 2 : 0;
    }

    private int engX() {
        return this.rx() + (this.x0 + 360 - 10 - this.rx()) - 98;
    }

    public void initGui() {
        this.x0 = (this.width - 360) / 2;
        this.y0 = (this.height - 296) / 2;
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    private int rx() {
        return this.x0 + 146;
    }

    private int tileX(int e) {
        return this.x0 + 14 + e % 2 * 60;
    }

    private int tileY(int e) {
        return this.y0 + 92 + e / 2 * 18;
    }

    private int rowY(int t) {
        return this.y0 + 44 + t * 37;
    }

    private static int nextSlot(int[] el, int from, int skip, boolean allowNone) {
        int n = 9;
        for (int k = 1; k <= n; ++k) {
            int w = from + k;
            if (allowNone && (w == 8 || from < 0 && k == n)) {
                return -1;
            }
            if ((w = (w % 9 + 8 + 1) % 9) >= 8 || w >= el[8] || el[w] < 0 || w == skip) continue;
            return w;
        }
        return allowNone ? -1 : from;
    }

    private static int slotOf(int[] el, int e) {
        for (int i = 0; i < 8 && i < el[8]; ++i) {
            if (el[i] != e) continue;
            return i;
        }
        return -1;
    }

    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = this.unscaleX(rawX);
        int my = this.unscaleY(rawY);
        super.mouseClicked(mx, my, button);
        if (button != 0 || this.a.openT(0.28f) < 1.0f) {
            return;
        }
        int[] el = PowerHud.elements();
        int open = el[8];
        for (int e = 0; e < Magic.ELEMENT.length; ++e) {
            if (!UiKit.in(mx, my, this.tileX(e), this.tileY(e), 58, 16)) continue;
            int mine = GuiGrimoire.slotOf(el, e);
            if (mine >= 0) {
                this.elSlot = mine;
                this.confirmEl = -1;
                UiKit.click();
                this.mc.displayGuiScreen(new GuiElements(e));
                return;
            } else {
                int free = -1;
                for (int i = 0; i < open && free < 0; ++i) {
                    if (el[i] >= 0) continue;
                    free = i;
                }
                int target = free;
                if (target >= 0) {
                    this.confirmEl = -1;
                    SkillNet.NET.sendToServer(new SkillNet.MsgAct(2, target, String.valueOf(e)));
                    this.elSlot = target;
                }
            }
            UiKit.click();
            return;
        }
        this.confirmEl = -1;
        this.confirmEng = -1;
        if (UiKit.in(mx, my, this.x0 + 14, this.y0 + 296 - 36, 120, 14)) {
            SpellKeys.comboChain = !SpellKeys.comboChain;
            UiKit.click();
            return;
        }
        int rx = this.rx();
        int rw = this.x0 + 360 - 10 - rx;
        int mode = GuiGrimoire.rowMode();
        boolean eng = mode != 0;
        for (int t = 0; t < 6; ++t) {
            int ry = this.rowY(t);
            if (eng && t < el[10] && UiKit.in(mx, my, this.engX(), ry + 9, 20, 14)) {
                UiKit.click();
                if (mode == 2) {
                    if (this.confirmEng == t) {
                        this.confirmEng = -1;
                        SkillNet.NET.sendToServer(new SkillNet.MsgAct(33, t, ""));
                    } else {
                        this.confirmEng = t;
                    }
                } else if (isShiftKeyDown()) {
                    this.confirmEng = -1;
                    SkillNet.NET.sendToServer(new SkillNet.MsgAct(32, -1, ""));
                } else if (this.confirmEng == t) {
                    this.confirmEng = -1;
                    SkillNet.NET.sendToServer(new SkillNet.MsgAct(32, t, ""));
                } else {
                    this.confirmEng = t;
                }
                return;
            }
            if (t < el[10] && UiKit.in(mx, my, rx + rw - 76, ry + 9, 34, 14)) {
                UiKit.click();
                this.mc.displayGuiScreen(new GuiBlocks(t));
                return;
            }
            if (t >= el[10] || !UiKit.in(mx, my, rx + rw - 40, ry + 9, 36, 14)) continue;
            UiKit.click();
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(6, t, ""));
            return;
        }
    }

    /** The panel is 296 tall: on short screens (240 at GUI scale 3) draw it scaled down around the screen centre. */
    private float fitScale() {
        return Math.min(1.0f, (float)(this.height - 8) / 296.0f);
    }

    private int unscaleX(int mx) {
        float k = this.fitScale();
        return Math.round(this.width / 2.0f + (mx - this.width / 2.0f) / k);
    }

    private int unscaleY(int my) {
        float k = this.fitScale();
        return Math.round(this.height / 2.0f + (my - this.height / 2.0f) / k);
    }

    public void drawScreen(int mx, int my, float pt) {
        float k = this.fitScale();
        GlStateManager.pushMatrix();
        GlStateManager.translate(this.width / 2.0f, this.height / 2.0f, 0.0f);
        GlStateManager.scale(k, k, 1.0f);
        GlStateManager.translate(-this.width / 2.0f, -this.height / 2.0f, 0.0f);
        try {
            this.drawScaled(this.unscaleX(mx), this.unscaleY(my), pt);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private void drawScaled(int mx, int my, float pt) {
        int ry;
        int t;
        String chLbl;
        int show;
        this.a.frame();
        SkillNet.MsgPower d = PowerHud.data;
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(-this.width, -this.height, this.width * 2, this.height * 2, dim << 24, dim + 16 << 24);
        UiKit.beginOpen(this.a, this.x0 + 180, this.y0 + 148);
        UiKit.panel(this.x0, this.y0, 360, 296);
        float tm = this.a.time();
        UiKit.magicCircle(0, (float)this.x0 + 180.0f, (float)this.y0 + 148.0f + 8.0f, 177.6f, tm * 0.04f, 652259392);
        UiKit.magicCircle(1, (float)this.x0 + 180.0f, (float)this.y0 + 148.0f + 8.0f, 106.560005f, -tm * 0.07f, 479228159);
        UiKit.header(this.fontRenderer, this.x0, this.y0, 360, "GRIMOIRE");
        if (d != null) {
            String ms = "\u00a79Mana \u00a7f" + d.mana + "\u00a77/" + d.manaMax;
            this.fontRenderer.drawStringWithShadow(ms, this.x0 + 360 - 12 - this.fontRenderer.getStringWidth(ms), this.y0 + 9, 0xFFFFFF);
        }
        GlStateManager.enableBlend();
        int[] el = PowerHud.elements();
        UiKit.inset(this.x0 + 10, this.y0 + 26, 128, 262, -670168054);
        this.fontRenderer.drawStringWithShadow("\u00a7lELEMENTS", this.x0 + 14, this.y0 + 30, 16769930);
        int slotsOpen = el[8];
        int learned = 0;
        for (int i = 0; i < slotsOpen; ++i) {
            if (el[i] < 0) continue;
            ++learned;
        }
        this.fontRenderer.drawStringWithShadow("Learned " + learned + " / " + slotsOpen, this.x0 + 14, this.y0 + 44, learned < slotsOpen ? 0x8CFF8C : 14077108);
        String hint = learned < slotsOpen ? "Click a new element to learn it (free, permanent). Click a learned one for its mastery tree." : "Click an element for its mastery tree.";
        int hy = this.y0 + 56;
        for (String l : this.fontRenderer.listFormattedStringToWidth(hint, 118)) {
            if (hy > this.y0 + 80) break;
            this.fontRenderer.drawString(l, this.x0 + 14, hy, 8022608);
            hy += 10;
        }
        this.hoverEl = -1;
        for (int e = 0; e < Magic.ELEMENT.length; ++e) {
            boolean mine;
            int tx = this.tileX(e);
            int ty = this.tileY(e);
            boolean h = UiKit.in(mx, my, tx, ty, 58, 16);
            int slot = GuiGrimoire.slotOf(el, e);
            boolean bl = mine = slot >= 0;
            if (h) {
                this.hoverEl = e;
            }
            float hv = this.a.to("el" + e, h ? 1.0f : 0.0f, 20.0f);
            UiKit.rect(tx, ty, tx + 58, ty + 16, UiKit.blend(-15067890, 0xFF000000 | GuiGrimoire.darker(Magic.ELEMENT_RGB[e]), 0.35f + 0.4f * hv));
            UiKit.magicCircle(1, tx + 29, ty + 8, 7.5f + 1.5f * hv, (mine ? tm * 0.12f : 0.3f * (float)e) + hv, (mine ? 112 : 34 + Math.round(64.0f * hv)) << 24 | Magic.ELEMENT_RGB[e]);
            if (mine) {
                int bc = slot == this.elSlot && learned >= slotsOpen ? -2052032 : 0xFF000000 | Magic.ELEMENT_RGB[e];
                UiKit.rect(tx, ty, tx + 58, ty + 1, bc);
                UiKit.rect(tx, ty + 15, tx + 58, ty + 16, bc);
                UiKit.rect(tx, ty, tx + 1, ty + 16, bc);
                UiKit.rect(tx + 57, ty, tx + 58, ty + 16, bc);
            }
            String n = Magic.ELEMENT_NAME[e];
            this.fontRenderer.drawStringWithShadow(n, tx + 29 - this.fontRenderer.getStringWidth(n) / 2, ty + 4 - Math.round(hv), Magic.ELEMENT_RGB[e]);
            if (mine) {
                int elv = GuiElements.level(e);
                UiKit.rect(tx + 1, ty + 14, tx + 1 + Math.round(56.0f * GuiElements.progress(e)), ty + 15, elv >= 10 ? -10496 : 0xFF000000 | Magic.ELEMENT_RGB[e]);
                String lvs = String.valueOf(elv);
                GlStateManager.pushMatrix();
                GlStateManager.translate((float)(tx + 56 - this.fontRenderer.getStringWidth(lvs) / 2), (float)(ty + 2), 0.0f);
                GlStateManager.scale(0.5f, 0.5f, 1.0f);
                this.fontRenderer.drawStringWithShadow(lvs, 0.0f, 0.0f, elv >= 10 ? 16765008 : 16769930);
                GlStateManager.popMatrix();
            }
        }
        int n = show = this.hoverEl >= 0 ? this.hoverEl : el[Math.max(0, Math.min(7, this.elSlot))];
        if (show >= 0) {
            int ly = this.y0 + 168;
            for (String l : this.fontRenderer.listFormattedStringToWidth(Magic.ELEMENT_DESC[show], 118)) {
                if (ly <= this.y0 + 296 - 56) {
                    this.fontRenderer.drawString(l, this.x0 + 14, ly, 11049080);
                    ly += 10;
                    continue;
                }
                break;
            }
            if (GuiGrimoire.slotOf(el, show) >= 0) {
                int sy = ly + 2;
                for (String l : this.fontRenderer.listFormattedStringToWidth(GuiElements.summary(show), 118)) {
                    if (sy > this.y0 + 296 - 46) break;
                    this.fontRenderer.drawString(l, this.x0 + 14, sy, 0xFFFFFF);
                    sy += 10;
                }
            }
        } else {
            this.fontRenderer.drawString("Learn your first element.", this.x0 + 14, this.y0 + 168, 11049080);
        }
        boolean chHov = UiKit.in(mx, my, this.x0 + 14, this.y0 + 296 - 36, 120, 14);
        String string = chLbl = SpellKeys.comboChain ? "RMB Chain 1-3: ON" : "RMB Chain 1-3: OFF";
        UiKit.button(this.fontRenderer, this.x0 + 14, this.y0 + 296 - 36, 120, 14, chLbl, true, this.a.to("chainbtn", chHov ? 1.0f : (SpellKeys.comboChain ? 0.5f : 0.0f), 20.0f), SpellKeys.comboChain ? 0x66EE88 : 0x808090);
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", "Click a learned element: mastery", 118), this.x0 + 14, this.y0 + 296 - 18, 8022608);
        int rx = this.rx();
        int rw = this.x0 + 360 - 10 - rx;
        UiKit.inset(rx, this.y0 + 26, rw, 262, -670168054);
        this.fontRenderer.drawStringWithShadow("\u00a7lSPELLS", rx + 4, this.y0 + 30, 16769930);
        String hold = "Tap " + SpellKeys.keyName() + ": Spell Mode";
        this.fontRenderer.drawString(hold, rx + rw - 4 - this.fontRenderer.getStringWidth(hold), this.y0 + 30, 8022608);
        String[] roman = new String[]{"I", "II", "III", "IV", "V"};
        int rowMode = GuiGrimoire.rowMode();
        boolean engOk = rowMode != 0;
        for (t = 0; t < 6; ++t) {
            int shape;
            int e;
            boolean rowHov;
            ry = this.rowY(t);
            boolean locked = t >= el[10];
            boolean bl = rowHov = !locked && UiKit.in(mx, my, rx + 2, ry, rw - 4, 32);
            UiKit.rect(rx + 2, ry, rx + rw - 2, ry + 32, locked ? -15725302 : UiKit.blend(-15067890, -14410478, this.a.to("row" + t, rowHov ? 1.0f : 0.0f, 16.0f)));
            UiKit.rect(rx + 2, ry, rx + 4, ry + 32, locked ? -14014944 : -2052032);
            if (locked) {
                this.fontRenderer.drawString("\u00a78Spell " + (t + 1) + " - opens at " + Magic.SPELL_MAGIC[t] + " Magic", rx + 8, ry + 12, 0);
                continue;
            }
            SpellGraph g = GuiWeave.savedGraph(t);
            if (g == null) continue;
            int lv = GuiWeave.masteryOf(t);
            SpellGraph.Node main = g.mainShape();
            int mel = main != null && main.p.length > 1 ? main.p[1] : -1;
            float elCost = mel >= 0 && mel < 8 ? 1.0f - 0.015f * (float)(GuiElements.level(mel) - 1) : 1.0f;
            int cost = Math.max(1, Math.round((float)g.cost() * (1.0f - 0.05f * (float)(lv - 1)) * elCost));
            int n2 = e = main != null ? main.p[1] : el[0];
            if (e < 0) {
                e = el[0];
            }
            int col = e >= 0 ? Magic.ELEMENT_RGB[e] : 0xA0A0A0;
            int e2 = main != null && main.p.length > 2 && main.p[2] >= 0 ? main.p[2] : e;
            int col2 = e2 >= 0 ? Magic.ELEMENT_RGB[e2] : col;
            UiKit.rect(rx + 7, ry + 4, rx + 31, ry + 28, -16119802);
            UiKit.magicCircle(t % 2, rx + 19, ry + 16, 12.0f, tm * (t % 2 == 0 ? 0.08f : -0.08f), 0x90000000 | col);
            int n3 = shape = main != null ? SpellGraph.shapeSpell((SpellGraph.Node)main).shape : -1;
            if (shape >= 0 && shape < Magic.SHAPE.length) {
                PowerHud.icon(this.mc, Magic.SHAPE[shape], rx + 11, ry + 8, col, col2, 1.0f);
            }
            int tx2 = rx + 36;
            int tw = rw - 116 - (engOk ? 22 : 0);
            String ultTag = g.maxRings() >= 10 ? (GuiGrimoire.ultOk(t) ? "\u00a7b\u00a7lULT" : "\u00a7c\u00a7lULT LOCKED") : "";
            int nameW = ultTag.isEmpty() ? tw : tw - this.fontRenderer.getStringWidth(ultTag) - 4;
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", t + 1 + ". " + g.name, nameW), tx2, ry + 4, col);
            String l2 = "\u00a7b" + cost + "\u00a73 mp \u00a77" + String.format("%.1f", Float.valueOf((float)g.cooldown() / 20.0f)) + "s \u00a76" + roman[lv - 1];
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", l2, tw), tx2, ry + 18, 0xFFFFFF);
            int mr = g.maxRings();
            int px = tx2 + Math.min(tw, this.fontRenderer.getStringWidth(l2)) + 4;
            int k = 0;
            while (k < mr && px + 5 < rx + rw - 80) {
                UiKit.rect(px, ry + 20, px + 4, ry + 24, 0xFF000000 | (mr >= 10 ? 0x66DDFF : 14725184));
                ++k;
                px += 5;
            }
            if (!ultTag.isEmpty()) {
                this.fontRenderer.drawStringWithShadow(ultTag, tx2 + tw - this.fontRenderer.getStringWidth(ultTag), ry + 4, 0xFFFFFF);
            }
            boolean he = UiKit.in(mx, my, rx + rw - 76, ry + 9, 34, 14);
            boolean hp = UiKit.in(mx, my, rx + rw - 40, ry + 9, 36, 14);
            UiKit.button(this.fontRenderer, rx + rw - 76, ry + 9, 34, 14, "Edit", true, this.a.to("ed" + t, he ? 1.0f : 0.0f, 20.0f), 14725184);
            UiKit.button(this.fontRenderer, rx + rw - 40, ry + 9, 36, 14, "Print", true, this.a.to("pg" + t, hp ? 1.0f : 0.0f, 20.0f), 11563263);
            if (engOk) {
                boolean hg = UiKit.in(mx, my, this.engX(), ry + 9, 20, 14);
                boolean arm = this.confirmEng == t;
                String icon = rowMode == 2 ? "✎" : "⚒";
                UiKit.button(this.fontRenderer, this.engX(), ry + 9, 20, 14, arm ? "\u00a7c" + icon : icon, true, this.a.to("eg" + t, hg || arm ? 1.0f : 0.0f, 20.0f), arm ? 0xFF6060 : (rowMode == 2 ? 0xD080FF : 16765008));
            }
        }
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
        if (this.a.openT(0.28f) >= 1.0f) {
            for (t = 0; t < 6 && t < el[10]; ++t) {
                ry = this.rowY(t);
                if (UiKit.in(mx, my, rx + rw - 40, ry + 9, 36, 14)) {
                    this.drawHoveringText(Arrays.asList("\u00a7dPrint a Spell Blueprint", "\u00a77Takes 1 paper. Give the blueprint to a friend:", "\u00a77they right-click it, pick a slot and Save."), mx, my);
                    continue;
                }
                if (UiKit.in(mx, my, rx + rw - 76, ry + 9, 34, 14)) {
                    this.drawHoveringText(Arrays.asList("\u00a7fOpen the Spell Weave editor"), mx, my);
                    continue;
                }
                if (rowMode == 2 && UiKit.in(mx, my, this.engX(), ry + 9, 20, 14)) {
                    java.util.List<String> tip = new java.util.ArrayList<>();
                    tip.add("\u00a7d✎ Write this spell on a Spell Scroll");
                    tip.add("\u00a77" + Balance.get().scrollUses + " instant casts that anyone can read: no Grimoire,");
                    tip.add("\u00a77mana or charging. Your power is frozen into it.");
                    tip.add("\u00a77Costs 1 Blank Scroll, \u00a7e" + Balance.get().scrollWriteCoins + " Soul Coins\u00a77 and " + Balance.get().scrollWriteMana + "% of the spell's mana.");
                    tip.add("\u00a78No Ultimates, Arcane Arts, Restore Mana, Cast Spell or On Hit triggers.");
                    tip.add("\u00a77Click twice to confirm.");
                    this.drawHoveringText(tip, mx, my);
                    continue;
                }
                if (engOk && UiKit.in(mx, my, this.engX(), ry + 9, 20, 14)) {
                    net.minecraft.item.ItemStack held = this.mc.player.getHeldItemMainhand();
                    java.util.List<String> tip = new java.util.ArrayList<>();
                    tip.add("\u00a76⚒ Engrave this spell on your " + held.getDisplayName());
                    tip.add("\u00a77Every full swing releases its element along the blade:");
                    for (String h : Engrave.hint(Engrave.arch(this.mc.player), held)) {
                        tip.add("\u00a7e" + h);
                    }
                    tip.add("\u00a77Swings cost 12% of the spell's mana, the finisher's spell 50%.");
                    tip.add("\u00a77Costs \u00a7e150 Soul Coins\u00a77. Click twice to confirm.");
                    tip.add("\u00a78Shift-click: erase the engraving.");
                    this.drawHoveringText(tip, mx, my);
                    continue;
                }
                if (!UiKit.in(mx, my, rx, ry, rw - 80, 30) || GuiWeave.savedGraph(t) == null) continue;
                if (GuiWeave.savedGraph(t).maxRings() < 10) {
                    SpellGraph.Node sm = GuiWeave.savedGraph(t).mainShape();
                    int se = sm != null && sm.p.length > 1 ? sm.p[1] : -1;
                    if (se >= 0 && se < 8) {
                        this.drawHoveringText(Arrays.asList(GuiElements.summary(se)), mx, my);
                    }
                    continue;
                }
                int lvl = GuiGrimoire.level();
                int n4 = SpellUltimate.slots(lvl);
                this.drawHoveringText(Arrays.asList(GuiGrimoire.ultOk(t) ? "\u00a7bGrimoire Ultimate" : "\u00a7cGrimoire Ultimate locked", "\u00a77Charge all 10 rings, then release to fire at the crosshair.", "\u00a77You may keep " + n4 + " Ultimate design" + (n4 > 1 ? "s" : "") + " at Lv " + lvl + (lvl < 50 ? " (2 at Lv 50)." : "."), GuiGrimoire.ultOk(t) ? "\u00a78Earlier slots claim the Ultimates first." : "\u00a7cLower this spell's rings to 5 or less."), mx, my);
            }
        }
    }

    private static int level() {
        SkillNet.MsgStats d = GuiStats.data;
        return d != null ? d.level : 1;
    }

    private static boolean ultOk(int slot) {
        return SpellUltimate.allowed(slot, GuiGrimoire.level(), GuiWeave::savedGraph);
    }

    private static int darker(int rgb) {
        int r = (rgb >> 16 & 0xFF) / 3;
        int g = (rgb >> 8 & 0xFF) / 3;
        int b = (rgb & 0xFF) / 3;
        return r << 16 | g << 8 | b;
    }

    public void onGuiClosed() {
    }
}

