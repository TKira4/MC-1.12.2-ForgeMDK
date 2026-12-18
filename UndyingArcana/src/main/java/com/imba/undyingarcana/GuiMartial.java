package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** M5: Martial page (from the Character screen): styles, mastery, milestone rewards, stance finishers. */
@SideOnly(value = Side.CLIENT)
public class GuiMartial extends GuiScreen {
    private static final int W = 372, H = 246;
    private static final String[] ROMAN = {"-", "I", "II", "III", "IV", "V"};
    static volatile String json;
    static KeyBinding switchKey;

    private final GuiScreen parent;
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0, y0;
    private int sel = -1;

    public GuiMartial(GuiScreen parent) {
        this.parent = parent;
    }

    public static void registerKey() {
        switchKey = new KeyBinding("key.undyingarcana.martial_switch", KeyConflictContext.IN_GAME, 49, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(switchKey);
    }

    public static void set(String j) {
        json = j;
    }

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = HubNav.panelY(this.height, H);
        SkillNet.NET.sendToServer(new SkillNet.MsgStatAct(3, 0, 0));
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
            this.mc.displayGuiScreen(new GuiForms(this));
            return;
        }
        JsonObject v = this.view();
        if (v == null) {
            return;
        }
        int learned = v.get("learned").getAsInt();
        for (int i = 0; i < Martial.ID.length; ++i) {
            if (!UiKit.in(mx, my, this.x0 + 10, this.rowY(i), 176, 32)) {
                continue;
            }
            UiKit.click();
            this.sel = i;
            if ((learned & 1 << i) != 0 && i != v.get("style").getAsInt()) {
                SkillNet.NET.sendToServer(new SkillNet.MsgStatAct(4, i, 0));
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
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "MARTIAL ARTS");
        boolean bh = UiKit.in(mx, my, this.x0 + W - 74, this.y0 + 6, 62, 14);
        UiKit.button(this.fontRenderer, this.x0 + W - 74, this.y0 + 6, 62, 14, "Beast Forms", true, this.a.to("back", bh ? 1.0f : 0.0f, 20.0f), 0x3FA34D);
        JsonObject v = this.view();
        if (v == null) {
            this.fontRenderer.drawString("Loading...", this.x0 + 14, this.y0 + 32, 0xA0A0A0);
            UiKit.endOpen();
            return;
        }
        int style = v.get("style").getAsInt();
        int learned = v.get("learned").getAsInt();
        JsonArray hits = v.getAsJsonArray("hits");
        boolean greaves = v.get("greaves").getAsBoolean();
        if (this.sel < 0) {
            this.sel = style;
        }
        String key = switchKey == null ? "N" : switchKey.getDisplayName();
        this.fontRenderer.drawString("\u00a7e" + key + "\u00a77: switch style + Flow", this.x0 + 120, this.y0 + 9, 0xFFFFFF);
        // style list
        for (int i = 0; i < Martial.ID.length; ++i) {
            int y = this.rowY(i);
            boolean know = (learned & 1 << i) != 0;
            boolean hov = UiKit.in(mx, my, this.x0 + 10, y, 176, 32);
            int fill = i == this.sel ? 0xC0302418 : (hov ? 0xA0281E14 : 0x90181210);
            UiKit.inset(this.x0 + 10, y, 176, 32, fill);
            if (i == style) {
                UiKit.rect(this.x0 + 11, y + 1, this.x0 + 13, y + 31, 0xFF000000 | Martial.RGB[i]);
            }
            int h = hits.get(i).getAsInt();
            int lv = Martial.masteryFor(h);
            String name = know ? "\u00a7l" + Martial.NAME[i] : "\u00a78??? (manual)";
            this.fontRenderer.drawStringWithShadow(name, this.x0 + 17, y + 4, know ? Martial.RGB[i] : 0x707070);
            if (know) {
                String m = "Mastery " + ROMAN[lv];
                this.fontRenderer.drawStringWithShadow(m, this.x0 + 182 - this.fontRenderer.getStringWidth(m), y + 4, lv >= 5 ? 0xFFD040 : 0xC8C0B0);
                int nx = Martial.nextMastery(lv);
                int prev = Martial.MASTERY[lv];
                float f = nx < 0 ? 1.0f : (h - prev) / (float) Math.max(1, nx - prev);
                UiKit.bar(this.x0 + 17, y + 17, 120, 8, this.a.to("m" + i, f, 6.0f), 0xFF000000 | Martial.RGB[i], 0xFFFFFFFF);
                String p = nx < 0 ? h + " hits" : h + " / " + nx;
                this.fontRenderer.drawString(p, this.x0 + 182 - this.fontRenderer.getStringWidth(p), y + 17, 0x9A9080);
            }
        }
        // detail of the selected style
        int rx = this.x0 + 194, rw = W - 204;
        UiKit.inset(rx, this.y0 + 30, rw, H - 40, 0x90100C08);
        int s = this.sel;
        boolean know = (learned & 1 << s) != 0;
        int lv = Martial.masteryFor(hits.get(s).getAsInt());
        int y = this.y0 + 35;
        this.fontRenderer.drawStringWithShadow("\u00a7l" + Martial.NAME[s] + (s == style ? " \u00a7a(active)" : ""), rx + 6, y, Martial.RGB[s]);
        y += 12;
        y = this.wrap("\u00a77Passive: \u00a7f" + (lv >= 4 ? Martial.PASSIVE_IV[s] : Martial.PASSIVE[s]), rx + 6, y, rw - 12);
        y = this.wrap("\u00a77Finisher: \u00a7f" + Martial.FINISHER[s], rx + 6, y, rw - 12);
        y += 3;
        this.fontRenderer.drawString("\u00a76Mastery rewards", rx + 6, y, 0xFFFFFF);
        y += 10;
        for (int m = 1; m <= 5; ++m) {
            boolean got = know && lv >= m;
            String t = (got ? "\u00a7a" : "\u00a78") + ROMAN[m] + " \u00a7r" + (got ? "\u00a7f" : "\u00a77") + (m == 4 ? "Passive: " + Martial.PASSIVE_IV[s] : Martial.MASTERY_PERK[m]);
            y = this.wrap(t, rx + 6, y, rw - 12);
        }
        y += 3;
        this.fontRenderer.drawString("\u00a76Stance finishers \u00a77(any style)", rx + 6, y, 0xFFFFFF);
        y += 10;
        for (int k = 0; k < 3; ++k) {
            y = this.wrap("\u00a7e" + Martial.STANCE_NAME[k] + "\u00a77: " + Martial.STANCE_DESC[k], rx + 6, y, rw - 12);
        }
        y += 3;
        UiKit.item(this.itemRender, new ItemStack(Martial.GREAVES), rx + 6, y - 2);
        this.wrap((greaves ? "\u00a7aIron Greaves worn" : "\u00a78No Iron Greaves") + "\u00a77: kicks hit harder", rx + 26, y + 2, rw - 32);
        y += 16;
        if (y > this.y0 + H - 24) {
            // no room for the hint
        } else if (!know) {
            this.fontRenderer.drawString("\u00a78Found in Martial Manuals (dungeons, bosses).", rx + 6, this.y0 + H - 22, 0xFFFFFF);
        } else {
            this.fontRenderer.drawString("\u00a78Spare manual: sneak + right-click = Insight", rx + 6, this.y0 + H - 22, 0xFFFFFF);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
    }

    private int wrap(String s, int x, int y, int w) {
        for (String line : this.fontRenderer.listFormattedStringToWidth(s, w)) {
            this.fontRenderer.drawString(line, x, y, 0xFFFFFF);
            y += 9;
        }
        return y;
    }

    /** Quick style switch key. */
    public static class Keys {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.phase != TickEvent.Phase.END || switchKey == null || mc.player == null) {
                return;
            }
            while (switchKey.isPressed()) {
                if (mc.currentScreen == null) {
                    SkillNet.NET.sendToServer(new SkillNet.MsgStatAct(4, -1, 0));
                }
            }
        }
    }
}
