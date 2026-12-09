package com.imba.undyingarcana;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Domain screen (from the Character screen): pick a built-in law or a woven domain, and open the Domain Weave editor. */
@SideOnly(value = Side.CLIENT)
public class GuiDomain extends GuiScreen {
    private static final int W = 372, H = 246;
    private static final int ROW = 23;
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0, y0;

    public GuiDomain() {
    }

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = (this.height - H) / 2;
        SkillNet.NET.sendToServer(new SkillNet.MsgAct(34, 2, ""));
    }

    void refresh() {
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static NBTTagCompound d() {
        return GuiWeave.dom;
    }

    private int rowY(int i) {
        return this.y0 + 40 + i * ROW;
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (code == 1 || GuiStats.keyCode() == code) {
            this.mc.displayGuiScreen(code == 1 ? null : new GuiStats());
            return;
        }
        super.keyTyped(c, code);
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = this.unscaleX(rawX);
        int my = this.unscaleY(rawY);
        super.mouseClicked(mx, my, button);
        if (button != 0) {
            return;
        }
        if (UiKit.in(mx, my, this.x0 + W - 70, this.y0 + 6, 58, 14)) {
            UiKit.click();
            this.mc.displayGuiScreen(new GuiStats());
            return;
        }
        NBTTagCompound d = GuiDomain.d();
        if (!d.getBoolean("unlocked")) {
            return;
        }
        int slots = d.getInteger("slots");
        for (int i = 0; i < SpellDomains.WOVEN + 3; ++i) {
            int y = this.rowY(i);
            if (i >= SpellDomains.WOVEN) {
                int s = i - SpellDomains.WOVEN;
                if (s >= slots) continue;
                if (UiKit.in(mx, my, this.x0 + 168, y + 3, 38, 15) || UiKit.in(mx, my, this.x0 + 10, y, 196, ROW - 2) && !d.hasKey("w" + s)) {
                    UiKit.click();
                    this.mc.displayGuiScreen(GuiWeave.forDomain(s));
                    return;
                }
            }
            if (!UiKit.in(mx, my, this.x0 + 10, y, 196, ROW - 2)) continue;
            UiKit.click();
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(34, 10 + i, ""));
            return;
        }
    }

    private float fitScale() {
        return Math.min(1.0f, (float)(this.height - 8) / (float)H);
    }

    private int unscaleX(int mx) {
        return Math.round(this.width / 2.0f + (mx - this.width / 2.0f) / this.fitScale());
    }

    private int unscaleY(int my) {
        return Math.round(this.height / 2.0f + (my - this.height / 2.0f) / this.fitScale());
    }

    @Override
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
        this.a.frame();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(-this.width, -this.height, this.width * 2, this.height * 2, dim << 24, dim + 16 << 24);
        UiKit.beginOpen(this.a, this.x0 + W / 2, this.y0 + H / 2);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "DOMAIN EXPANSION");
        boolean bh = UiKit.in(mx, my, this.x0 + W - 70, this.y0 + 6, 58, 14);
        UiKit.button(this.fontRenderer, this.x0 + W - 70, this.y0 + 6, 58, 14, "Character", true, this.a.to("back", bh ? 1.0f : 0.0f, 20.0f), 0x66CCFF);
        NBTTagCompound d = GuiDomain.d();
        if (!d.hasKey("slots")) {
            this.fontRenderer.drawString("Loading...", this.x0 + 14, this.y0 + 32, 0xA0A0A0);
            UiKit.endOpen();
            return;
        }
        boolean unlocked = d.getBoolean("unlocked");
        int slots = d.getInteger("slots");
        int law = d.getInteger("law");
        String key = PowerHud.domainKeyName();
        String status = unlocked
                ? "§7Main stat §f" + d.getInteger("stat") + "§7 · law points §d" + d.getInteger("budget") + "§7 · blocks §f" + d.getInteger("maxNodes") + "§7 · weave slots §f" + slots + "/3"
                : "§cLocked: §7master a path (element, weapon, martial style or beast form).";
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", status, W - 20), this.x0 + 10, this.y0 + 27, 0xFFFFFF);
        for (int i = 0; i < SpellDomains.WOVEN + 3; ++i) {
            int y = this.rowY(i);
            boolean woven = i >= SpellDomains.WOVEN;
            int s = i - SpellDomains.WOVEN;
            boolean locked = !unlocked || woven && s >= slots;
            SpellGraph g = woven && d.hasKey("w" + s) ? SpellGraph.fromNBT(d.getCompoundTag("w" + s)) : null;
            boolean cur = i == law && unlocked;
            boolean h = !locked && UiKit.in(mx, my, this.x0 + 10, y, 196, ROW - 2);
            UiKit.inset(this.x0 + 10, y, 196, ROW - 2, cur ? 0xFF3A2450 : (h ? 0xFF2A2236 : 0xFF17141C));
            if (cur) {
                UiKit.rect(this.x0 + 10, y, this.x0 + 12, y + ROW - 2, 0xFFD070FF);
            }
            String name;
            String desc;
            if (!woven) {
                name = SpellDomains.LAW[i];
                desc = SpellDomains.LAW_DESC[i];
            } else if (locked) {
                name = "§8Weave slot " + (s + 1);
                desc = "opens with your " + (s + 1) + (s == 0 ? "st" : (s == 1 ? "nd" : "rd")) + " maxed path";
            } else if (g == null) {
                name = "§7Weave slot " + (s + 1) + " (empty)";
                desc = "click to weave your own domain";
            } else {
                name = "§d✦ " + g.name;
                desc = g.domainPoints() + " law points: " + DomainRules.of(g).summary();
            }
            int nameW = woven && !locked && g != null ? 150 : 190;
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", (cur ? "§l" : "") + name, nameW), this.x0 + 16, y + 2, locked ? 0x707070 : 0xFFFFFF);
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", desc, woven && !locked ? 148 : 186), this.x0 + 16, y + 12, 0x9A90A8);
            if (woven && !locked) {
                boolean eh = UiKit.in(mx, my, this.x0 + 168, y + 3, 38, 15);
                UiKit.button(this.fontRenderer, this.x0 + 168, y + 3, 36, 15, g == null ? "Weave" : "Edit", true, this.a.to("edit" + s, eh ? 1.0f : 0.0f, 20.0f), 0xD070FF);
            }
        }
        int rx = this.x0 + 216;
        int ry = this.y0 + 40;
        String help = "§dDomain Weave§7: build your own domain from nodes. A §fShell§7 sets its shape, size, length, colour, floor, sound and barrier; "
                + "§fRules§7 work the whole time (bend shots, gravity, time, amplify, pain, chain, sanctuary, reach, seal, element, terrain); "
                + "§fevents§7 (expand, pulse, enemy enters, dies, ally hurt, collapse) run spell actions.\n\n"
                + "§7Rules cost §dlaw points§7 (10 + main stat / 4, at most 40). Every point weakens the domain in a clash and adds 1.5 s of cooldown. "
                + "Events pay half their mana from a reserve kept at expansion, then from your mana; with none left they are skipped.\n\n"
                + "§7Terrain is temporary: only air, plants, snow, water and plain ground change, nothing drops, and it all goes back when the domain closes.\n\n"
                + "§7Woven domains are yours alone: they cannot be printed, copied or traded.";
        List<String> lines = this.fontRenderer.listFormattedStringToWidth(help, W - 226);
        for (int i = 0; i < lines.size() && ry + i * 10 < this.y0 + H - 26; ++i) {
            this.fontRenderer.drawString(lines.get(i), rx, ry + i * 10, 0xFFFFFF);
        }
        String foot = "§8Click a row to use it · Shift+" + key + " cycles · " + key + " expands";
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", foot, W - 20), this.x0 + 10, this.y0 + H - 16, 0xFFFFFF);
        UiKit.endOpen();
    }
}
