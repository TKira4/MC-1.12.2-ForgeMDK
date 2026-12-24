package com.imba.undyingarcana;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The Story page of the Journal: the ten breaths as candles, what to do next, the scenes to read again, how much to show. */
@SideOnly(Side.CLIENT)
public class GuiStoryLog extends GuiScreen {
    private static final int W = 420, H = 244, ROW = 22, COL = 198, DEEP = 4;
    private final UiKit.Anim a = new UiKit.Anim();
    private int x0, y0;

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = HubNav.panelY(this.height, H);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static String t(String k, Object... args) {
        return I18n.format(StoryClient.K + k, args);
    }

    private float fitScale() {
        return UiKit.fit(this, W, H + HubNav.HEIGHT + HubNav.GAP);
    }

    private static String task() {
        SkillNet.MsgStory st = StoryClient.state;
        if (st.mode == Story.OFF) {
            return t("next.off");
        }
        int s = st.scene;
        if (s >= Story.COUNT) {
            // whom nobody comes to see is told at once what is left to do
            return t(st.debt >= Story.PAID ? "next.paid" : st.debt == Story.KNOWN || st.mode == Story.JOURNAL ? "next.lender" : "next.debt");
        }
        if (s >= Story.TEN) {
            return t("next." + s + (st.waiting ? ".wait" : ""));
        }
        // the question is out of the way: only the song is left to wait for
        return st.waiting ? t("next.wait") : t(s == Story.SONG && StoryClient.seen(Story.QUESTION) ? "next.4.only" : "next." + s);
    }

    private int candleX(int i) {
        return this.x0 + 30 + i * 40;
    }

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        this.a.frame();
        this.drawDefaultBackground();
        float k = this.fitScale();
        UiKit.beginFit(this, k);
        int mx = UiKit.fitX(this, k, rawX), my = UiKit.fitY(this, k, rawY);
        HubNav.draw(this.fontRenderer, this.a, HubNav.QUESTS, this.x0, this.y0, W, mx, my);
        UiKit.panel(this.x0, this.y0, W, H);
        SkillNet.MsgStory st = StoryClient.state;
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, t("title"));
        this.button("back", this.x0 + W - 62, this.y0 + 5, 52, t("back"), mx, my);

        int got = Integer.bitCount(st.breaths);
        this.fontRenderer.drawStringWithShadow(t("breaths", got, Story.KEEPERS.size()), this.x0 + 12, this.y0 + 28, UiKit.GOLD_TEXT);
        String tip = null;
        for (int i = 0; i < Story.KEEPERS.size(); ++i) {
            boolean lit = (st.breaths & 1 << i) != 0;
            int cx = this.candleX(i), cy = this.y0 + 66;
            UiKit.rect(cx - 3, cy - 14, cx + 3, cy, lit ? 0xFFE6DCC4 : 0xFF5C564C);
            UiKit.rect(cx + 1, cy - 14, cx + 3, cy, lit ? 0xFFC2B492 : 0xFF464138);
            UiKit.rect(cx - 6, cy, cx + 6, cy + 2, 0xFF7A6234);
            UiKit.rect(cx, cy - 16, cx + 1, cy - 14, 0xFF2A2420);
            if (lit) {
                int f = (int) (System.currentTimeMillis() / 140L + i * 3) % 3;
                UiKit.rect(cx - 5, cy - 25, cx + 6, cy - 14, 0x30FFB040);
                UiKit.rect(cx - 1, cy - 20, cx + 2, cy - 15, 0xFFFFA030);
                UiKit.rect(cx, cy - 22 - f % 2, cx + 1, cy - 16, 0xFFFFF0B0);
            }
            if (UiKit.in(mx, my, cx - 10, cy - 26, 20, 30)) {
                BossBestiary.Entry b = BossBestiary.byId(Story.KEEPERS.get(i));
                tip = lit && b != null ? b.name : t("unknown");
            }
        }

        UiKit.inset(this.x0 + 10, this.y0 + 74, W - 20, 36, 0xFF191512);
        // the last line of all is no task
        boolean done = st.debt >= Story.PAID && st.mode != Story.OFF;
        if (!done) {
            this.fontRenderer.drawStringWithShadow(t("next"), this.x0 + 16, this.y0 + 79, UiKit.GOLD);
        }
        int ty = this.y0 + (done ? 85 : 90);
        List<String> rows = this.fontRenderer.listFormattedStringToWidth(task(), W - 34);
        if (done && rows.size() > 1) {
            // no single word left alone below
            rows = this.fontRenderer.listFormattedStringToWidth(task(), W - 130);
        }
        for (String r : rows) {
            if (ty > this.y0 + 100) break;
            this.fontRenderer.drawString(r, this.x0 + 16, ty, done ? 0xFFE08A : 0xE6DEC8);
            ty += 9;
        }

        for (int s = 0; s < Story.COUNT; ++s) {
            int rx = this.sceneX(s), ry = this.sceneY(s);
            boolean seen = StoryClient.seen(s);
            UiKit.inset(rx, ry, COL, ROW - 3, 0xFF171411);
            this.fontRenderer.drawStringWithShadow((s + 1) + ". " + (seen ? t(s + ".title") : t("unknown")), rx + 6, ry + 6, seen ? 0xFFF0E4C4 : 0xFF6E675A);
            if (seen) {
                this.button("read" + s, rx + COL - 58, ry + 2, 54, t("read"), mx, my);
            }
        }

        String label = t("mode");
        int by = this.y0 + H - 22;
        this.fontRenderer.drawString(label, this.x0 + 12, by + 4, 0xC8C0B0);
        this.button("mode", this.x0 + 18 + this.fontRenderer.getStringWidth(label), by, 116, t("mode." + st.mode), mx, my);
        if (tip != null) {
            this.drawHoveringText(Collections.singletonList(tip), mx, my);
        }
        UiKit.endOpen();
    }

    /** Two columns, read downward. */
    private int sceneX(int s) {
        return this.x0 + 10 + s / DEEP * (COL + 4);
    }

    private int sceneY(int s) {
        return this.y0 + 116 + s % DEEP * ROW;
    }

    private void button(String id, int x, int y, int w, String label, int mx, int my) {
        boolean over = UiKit.in(mx, my, x, y, w, 15);
        UiKit.button(this.fontRenderer, x, y, w, 15, label, true, this.a.to(id, over ? 1.0f : 0.0f, 18.0f), 0xE8B85C);
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = UiKit.fitX(this, this.fitScale(), rawX), my = UiKit.fitY(this, this.fitScale(), rawY);
        if (button != 0 || HubNav.click(this.mc, this, HubNav.QUESTS, this.x0, this.y0, W, mx, my)) {
            return;
        }
        if (UiKit.in(mx, my, this.x0 + W - 62, this.y0 + 5, 52, 15)) {
            UiKit.click();
            this.mc.displayGuiScreen(new GuiJournal());
            return;
        }
        for (int s = 0; s < Story.COUNT; ++s) {
            if (StoryClient.seen(s) && UiKit.in(mx, my, this.sceneX(s) + COL - 58, this.sceneY(s) + 2, 54, 15)) {
                UiKit.click();
                this.mc.displayGuiScreen(new GuiStory(s, StoryClient.state.facts[s], StoryClient.state.deaths[s], this));
                return;
            }
        }
        if (UiKit.in(mx, my, this.x0 + 18 + this.fontRenderer.getStringWidth(t("mode")), this.y0 + H - 22, 116, 15)) {
            UiKit.click();
            SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(Story.OP_MODE, "", (StoryClient.state.mode + 1) % 3));
        }
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (code == 1) {
            this.mc.displayGuiScreen(new GuiJournal());
        }
    }
}
