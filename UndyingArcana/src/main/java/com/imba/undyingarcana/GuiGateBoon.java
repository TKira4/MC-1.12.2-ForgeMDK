package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 3-Card Roguelike Boon Picker for Gate Dungeons (classic UiKit dark-stone & antique-gold art style).
 * Opened by MsgGateBoon upon clearing Elite/Mini-Boss rooms or activating a Rest Sanctuary Pedestal.
 */
@SideOnly(Side.CLIENT)
public class GuiGateBoon extends GuiScreen {
    private static final int W = 398;
    private static final int H = 204;
    private static final int CARD_W = 120;
    private static final int CARD_H = 144;
    /** The screen opens in the middle of a fight: clicks and keys meant for the fight do nothing this long. */
    private static final long LOCK_MS = 700L;
    /** The offer not answered yet. The server keeps it as well, so closing the screen loses nothing. */
    private static String pending;

    private final UiKit.Anim a = new UiKit.Anim();
    private final String title;
    private final String subtitle;
    private final int[] picks;
    private long unlockAt = System.currentTimeMillis() + LOCK_MS;
    /** Card marked with a number key; the same key again (or Enter) takes it. */
    private int marked = -1;
    private int x0;
    private int y0;

    private GuiGateBoon(String title, String subtitle, int[] picks) {
        this.title = title;
        this.subtitle = subtitle;
        this.picks = picks;
    }

    public static void open(String json) {
        pending = json == null || json.isEmpty() ? null : json;
        GuiScreen cur = Minecraft.getMinecraft().currentScreen;
        // never replaces a chest or the chat: the gate HUD says that a boon waits
        if (cur == null || cur instanceof GuiGateBoon) {
            reopen();
        }
    }

    static boolean waiting() {
        return pending != null;
    }

    /** The server has no boon waiting for this player. */
    static void forget() {
        pending = null;
    }

    /** Shows the unanswered offer, if there is one. */
    static boolean reopen() {
        if (pending == null) return false;
        try {
            JsonObject o = new JsonParser().parse(pending).getAsJsonObject();
            String t = o.has("title") ? o.get("title").getAsString() : "GATE BOON";
            String s = o.has("sub") ? o.get("sub").getAsString() : "Choose one blessing for this run";
            JsonArray arr = o.getAsJsonArray("picks");
            int[] p = new int[Math.min(3, arr.size())];
            for (int i = 0; i < p.length; ++i) {
                p[i] = arr.get(i).getAsInt();
            }
            if (p.length > 0) {
                Minecraft.getMinecraft().displayGuiScreen(new GuiGateBoon(t, s, p));
                return true;
            }
        } catch (RuntimeException ignored) {
        }
        pending = null;
        return false;
    }

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = (this.height - H) / 2;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private int cardX(int i) {
        return this.x0 + 13 + i * (CARD_W + 6);
    }

    private int cardY() {
        return this.y0 + 44;
    }

    private void choose(int idx) {
        if (idx < 0 || idx >= this.picks.length) return;
        UiKit.click();
        pending = null;
        SkillNet.NET.sendToServer(new SkillNet.MsgAct(38, idx, ""));
        this.mc.displayGuiScreen(null);
    }

    /** True while input is still likely meant for the fight; every press keeps it so a little longer. */
    private boolean locked() {
        long now = System.currentTimeMillis();
        if (now >= this.unlockAt) return false;
        this.unlockAt = Math.max(this.unlockAt, now + LOCK_MS / 2L);
        return true;
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        int i = code - 2; // keys 1-3
        boolean enter = code == 28 || code == 156;
        if (i >= 0 && i < this.picks.length || enter) {
            if (this.locked()) return;
            if (enter || i == this.marked) {
                this.choose(this.marked);
            } else {
                this.marked = i;
                UiKit.click();
            }
            return;
        }
        super.keyTyped(c, code);
    }

    private float fitScale() {
        return UiKit.fit(this, W, H);
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = UiKit.fitX(this, this.fitScale(), rawX);
        int my = UiKit.fitY(this, this.fitScale(), rawY);
        super.mouseClicked(mx, my, button);
        if (button != 0 || this.locked()) return;
        int cy = cardY();
        for (int i = 0; i < this.picks.length; ++i) {
            if (UiKit.in(mx, my, cardX(i), cy, CARD_W, CARD_H)) {
                choose(i);
                return;
            }
        }
    }

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        this.drawGradientRect(0, 0, this.width, this.height, 0xA8060508, 0xCC060508);
        float k = this.fitScale();
        UiKit.beginFit(this, k);
        try {
            this.drawFitted(UiKit.fitX(this, k, rawX), UiKit.fitY(this, k, rawY), pt);
        } finally {
            UiKit.endOpen();
        }
    }

    private void drawFitted(int mx, int my, float pt) {
        this.a.frame();
        boolean ready = System.currentTimeMillis() >= this.unlockAt;
        UiKit.beginOpen(this.a, this.x0 + W / 2, this.y0 + H / 2);

        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, this.title);
        this.fontRenderer.drawStringWithShadow("\u00a77" + this.subtitle, this.x0 + 12, this.y0 + 27, 0xFFFFFF);
        String how = "\u00a78Click a card, or press 1\u20133 twice  \u00b7  Esc: decide later";
        this.fontRenderer.drawString(how, this.x0 + (W - this.fontRenderer.getStringWidth(how)) / 2, this.y0 + H - 12, 0xFFFFFF);

        float rot = (float) (System.currentTimeMillis() % 18000L) / 18000.0f * (float) (Math.PI * 2.0);
        int cy = cardY();
        for (int i = 0; i < this.picks.length; ++i) {
            int id = Math.max(0, Math.min(GateBoons.BOON_NAME.length - 1, this.picks[i]));
            int cx = cardX(i);
            boolean hov = ready && (UiKit.in(mx, my, cx, cy, CARD_W, CARD_H) || i == this.marked);
            float h = this.a.to("bcard_" + i, hov ? 1.0f : 0.0f, 16.0f);
            int accent = 0xFF000000 | GateBoons.BOON_COL[id];

            int bg = UiKit.blend(0xFF191511, 0xFF2B2318, h);
            UiKit.inset(cx, cy, CARD_W, CARD_H, bg);
            // Colored top accent bar & hover highlight outline
            UiKit.rect(cx + 1, cy + 1, cx + CARD_W - 1, cy + 3, accent);
            if (hov) {
                UiKit.rect(cx, cy, cx + CARD_W, cy + 1, 0xFFF4D070);
                UiKit.rect(cx, cy + CARD_H - 1, cx + CARD_W, cy + CARD_H, 0xFFF4D070);
            }

            // Key number badge
            String num = "[" + (i + 1) + "]";
            this.fontRenderer.drawStringWithShadow(num, cx + 5, cy + 7, hov ? 0xFFF4D070 : 0x807868);

            // Spinning magic circle + Item icon
            UiKit.magicCircle(i % 2, cx + CARD_W / 2.0f, cy + 34, 22.0f + h * 3.0f, rot * (i % 2 == 0 ? 1.0f : -1.0f),
                    ((int) (75 + h * 70) << 24) | (GateBoons.BOON_COL[id] & 0xFFFFFF));
            ItemStack icon = BossBestiary.stackOf(GateBoons.BOON_ICON[id], 1);
            UiKit.item(this.itemRender, icon, cx + CARD_W / 2 - 8, cy + 26);

            // Boon Name
            String nm = UiKit.fit(this.fontRenderer, "\u00a7l", GateBoons.BOON_NAME[id], CARD_W - 10);
            int nw = this.fontRenderer.getStringWidth(nm);
            this.fontRenderer.drawStringWithShadow(nm, cx + (CARD_W - nw) / 2, cy + 56, GateBoons.BOON_COL[id]);

            // Description lines
            List<String> lines = this.fontRenderer.listFormattedStringToWidth(GateBoons.BOON_DESC[id], CARD_W - 12);
            int ty = cy + 72;
            for (int l = 0; l < Math.min(4, lines.size()); ++l) {
                this.fontRenderer.drawString(lines.get(l), cx + 6, ty, 0xD4CCBC);
                ty += 10;
            }

            // Bottom claim strip
            int btnY = cy + CARD_H - 20;
            UiKit.button(this.fontRenderer, cx + 8, btnY, CARD_W - 16, 15, i == this.marked ? "Press " + (i + 1) + " again" : (hov ? "\u2726 Claim Boon" : "Select"), ready, h, GateBoons.BOON_COL[id]);
        }

        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
    }
}
