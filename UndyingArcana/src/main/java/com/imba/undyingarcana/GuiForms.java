package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Shapeshifting page (from the Character screen): forms, how to learn them, mastery and the four moves. */
@SideOnly(value = Side.CLIENT)
public class GuiForms extends GuiScreen {
    private static final int W = 372, H = 246;
    private static final String[] ROMAN = {"-", "I", "II", "III", "IV", "V"};
    static volatile String json;

    private final GuiScreen parent;
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0, y0;
    private int sel = -1;

    public GuiForms(GuiScreen parent) {
        this.parent = parent;
    }

    public static void set(String j) {
        json = j;
    }

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = HubNav.panelY(this.height, H);
        SkillNet.NET.sendToServer(new SkillNet.MsgAct(35, 3, ""));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private JsonObject view() {
        try {
            return json == null ? null : new JsonParser().parse(json).getAsJsonObject();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private int rowY(int i) {
        return this.y0 + 30 + i * 34;
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (code == 1 || GuiStats.keyCode() == code) {
            this.mc.displayGuiScreen(this.parent);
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
        if (HubNav.click(this.mc, this, HubNav.MARTIAL, this.x0, this.y0, W, mx, my)) {
            return;
        }
        if (UiKit.in(mx, my, this.x0 + W - 74, this.y0 + 6, 62, 14)) {
            UiKit.click();
            this.mc.displayGuiScreen(new GuiMartial(null));
            return;
        }
        JsonObject v = this.view();
        if (v == null) {
            return;
        }
        JsonArray known = v.getAsJsonArray("known");
        for (int i = 0; i < Forms.ID.length; ++i) {
            if (!UiKit.in(mx, my, this.x0 + 10, this.rowY(i), 176, 32)) {
                continue;
            }
            UiKit.click();
            this.sel = i;
            if (known.get(i).getAsBoolean() && i != v.get("sel").getAsInt()) {
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(35, 10 + i, ""));
            }
            return;
        }
    }

    /** The panel is 246 tall: on short screens (240 at GUI scale 3) draw it scaled down around the screen centre. */
    private float fitScale() {
        return UiKit.fit(this, W, H + HubNav.HEIGHT + HubNav.GAP);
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
        HubNav.draw(this.fontRenderer, this.a, HubNav.MARTIAL, this.x0, this.y0, W, mx, my);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "SHAPESHIFTING");
        boolean bh = UiKit.in(mx, my, this.x0 + W - 74, this.y0 + 6, 62, 14);
        UiKit.button(this.fontRenderer, this.x0 + W - 74, this.y0 + 6, 62, 14, "Martial Arts", true, this.a.to("back", bh ? 1.0f : 0.0f, 20.0f), 0xE0A050);
        JsonObject v = this.view();
        if (v == null) {
            this.fontRenderer.drawString("Loading...", this.x0 + 14, this.y0 + 32, 0xA0A0A0);
            UiKit.endOpen();
            return;
        }
        int pri = v.get("pri").getAsInt();
        int chosen = v.get("sel").getAsInt();
        int cur = v.get("cur").getAsInt();
        JsonArray known = v.getAsJsonArray("known");
        JsonArray hits = v.getAsJsonArray("hits");
        if (this.sel < 0) {
            this.sel = Math.max(0, cur >= 0 ? cur : chosen);
        }
        String key = PowerHud.formKeyName();
        int cd = v.get("cd").getAsInt();
        String top = "§e" + key + "§7 shift, §eShift+" + key + "§7 pick §8| §2Primal " + pri + "§8 | " + v.get("dur").getAsInt() + "s" + (cd > 0 ? " §c(" + cd + "s)" : "");
        // fits between the title and the Character button
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", top, W - 116 - 76), this.x0 + 116, this.y0 + 9, 0xFFFFFF);
        for (int i = 0; i < Forms.ID.length; ++i) {
            int y = this.rowY(i);
            boolean know = known.get(i).getAsBoolean();
            boolean hov = UiKit.in(mx, my, this.x0 + 10, y, 176, 32);
            int fill = i == this.sel ? 0xC0182A18 : (hov ? 0xA0142014 : 0x90101810);
            UiKit.inset(this.x0 + 10, y, 176, 32, fill);
            if (i == chosen) {
                UiKit.rect(this.x0 + 11, y + 1, this.x0 + 13, y + 31, 0xFF000000 | Forms.RGB[i]);
            }
            int h = hits.get(i).getAsInt();
            int lv = Forms.masteryFor(h);
            String name = (know ? "§l" : "§8") + Forms.NAME[i] + (i == cur ? " §a(now)" : "");
            this.fontRenderer.drawStringWithShadow(name, this.x0 + 17, y + 4, know ? Forms.RGB[i] : 0x707070);
            if (know) {
                String m = "Mastery " + ROMAN[lv];
                this.fontRenderer.drawStringWithShadow(m, this.x0 + 182 - this.fontRenderer.getStringWidth(m), y + 4, lv >= 5 ? 0xFFD040 : 0xC8C0B0);
                int nx = lv + 1 < Forms.MASTERY.length ? Forms.MASTERY[lv + 1] : -1;
                int prev = Forms.MASTERY[lv];
                float f = nx < 0 ? 1.0f : (h - prev) / (float) Math.max(1, nx - prev);
                UiKit.bar(this.x0 + 17, y + 17, 120, 8, this.a.to("m" + i, f, 6.0f), 0xFF000000 | Forms.RGB[i], 0xFFFFFFFF);
                String p = nx < 0 ? h + " hits" : h + " / " + nx;
                this.fontRenderer.drawString(p, this.x0 + 182 - this.fontRenderer.getStringWidth(p), y + 17, 0x9A9080);
            } else {
                String how = i <= Forms.GOLEM ? "Needs " + Forms.need(i) + " Primal (" + pri + ")" : "Learn: Soul of the " + Forms.NAME[i] + " (" + new String[]{"Thunder Warden", "Void Stalker", "Infernal Brute"}[i - Forms.STORM] + ")";
                this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "§8", how, 164), this.x0 + 17, y + 17, 0xFFFFFF);
            }
        }
        int rx = this.x0 + 194, rw = W - 204;
        UiKit.inset(rx, this.y0 + 30, rw, H - 40, 0x90081008);
        int s = this.sel;
        String type = "form_" + Forms.ID[s];
        int y = this.y0 + 35;
        this.fontRenderer.drawStringWithShadow("§l" + Forms.NAME[s], rx + 6, y, Forms.RGB[s]);
        y += 12;
        y = this.wrap("§7" + Forms.MOVES[s], rx + 6, y, rw - 12);
        y = this.wrap("§7Basic: §f" + Forms.BASIC[s], rx + 6, y, rw - 12);
        y += 3;
        y = this.wrap("§eZ " + ArmoryMoves.quickName(type) + "§7: " + ArmoryMoves.quickDesc(type), rx + 6, y, rw - 12);
        y = this.wrap("§eX " + ArmoryMoves.heavyName(type) + "§7: " + ArmoryMoves.heavyDesc(type), rx + 6, y, rw - 12);
        y = this.wrap("§eC " + ArmoryMoves.artName(type) + "§7: " + ArmoryMoves.artDesc(type), rx + 6, y, rw - 12);
        y += 3;
        int hoverMat = -1;
        if (s == Forms.GOLEM) {
            this.fontRenderer.drawString("§6Material = block under you §8(hover)", rx + 6, y, 0xFFFFFF);
            y += 11;
            // all 9 materials as a 3 x 3 grid; the effect shows on hover
            int cw = (rw - 12) / 3;
            for (int m = 0; m < Forms.MAT.length; ++m) {
                int gx = rx + 6 + m % 3 * cw;
                int gy = y + m / 3 * 18;
                boolean hm = UiKit.in(mx, my, gx, gy, cw - 2, 17);
                if (hm) {
                    hoverMat = m;
                    UiKit.rect(gx - 1, gy - 1, gx + cw - 2, gy + 17, 0x40FFFFFF);
                }
                UiKit.item(this.itemRender, new ItemStack(Forms.MAT_BLOCK[m]), gx, gy);
                this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", Forms.MAT[m], cw - 20), gx + 18, gy + 5, hm ? 0xFFFFFF : 0xC8C0B0);
            }
        } else {
            this.fontRenderer.drawString("§6Mastery: +5% damage a level", rx + 6, y, 0xFFFFFF);
            y += 10;
            y = this.wrap("§7Mastery V of a form unlocks a §dPrimal Domain§7 (" + PowerHud.domainKeyName() + ") while you wear that form: +15% form damage, your form time stops inside.", rx + 6, y, rw - 12);
            y += 3;
            this.wrap("§8Time in form: 30s x (1 + Primal%). Change back early: cooldown 40% of the time used.", rx + 6, y, rw - 12);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
        if (hoverMat >= 0) {
            this.drawHoveringText(java.util.Arrays.asList("§f" + Forms.MAT[hoverMat], "§7" + Forms.MAT_DESC[hoverMat]), mx, my);
        }
    }

    private int wrap(String s, int x, int y, int w) {
        for (String line : this.fontRenderer.listFormattedStringToWidth(s, w)) {
            this.fontRenderer.drawString(line, x, y, 0xFFFFFF);
            y += 9;
        }
        return y;
    }
}
