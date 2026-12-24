package com.imba.undyingarcana;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

/**
 * A talk with Nell, or a memory: the words written out, two answers now and then. Live it is played on the
 * {@link StoryStage}, between two black bars, while the game goes on, and the end is reported to the server.
 * Opened from the Journal (parent set) it is a plain box that repeats what was said.
 */
@SideOnly(Side.CLIENT)
public class GuiStory extends GuiScreen {
    private static final int PER_SECOND = 42, ROWS = 3, SKIP_MS = 900;
    /** How long a moment without words lasts. */
    static final int BEAT = 8200;
    private final int scene;
    private final int facts, deaths;
    private final GuiScreen parent;
    private EntityNell nell;
    /** The answers given so far, one letter each. */
    private String said = "";
    private String who = "";
    private long openedAt;
    private boolean staged;
    /** Place in the script; lines and choices before it are counted for their keys. */
    private int at;
    /** The answer picked at the current choice, or null while it is open. */
    private String picked;
    private String text = "";
    private List<String> rows = new ArrayList<String>();
    private int total;
    private long shownAt;
    private long heldFrom;

    public GuiStory(int scene, int facts, int deaths, GuiScreen parent) {
        this.scene = scene;
        this.facts = facts;
        this.deaths = deaths;
        this.parent = parent;
    }

    GuiStory with(EntityNell n) {
        this.nell = n;
        return this;
    }

    /** Whether the talk on screen takes up this fact. */
    static boolean fact(int f) {
        GuiScreen s = net.minecraft.client.Minecraft.getMinecraft().currentScreen;
        return s instanceof GuiStory && (((GuiStory) s).facts & f) != 0;
    }

    static int facts() {
        GuiScreen s = net.minecraft.client.Minecraft.getMinecraft().currentScreen;
        return s instanceof GuiStory ? ((GuiStory) s).facts : 0;
    }

    boolean live() {
        return this.parent == null;
    }

    @Override
    public void initGui() {
        if (this.openedAt == 0L) {
            // her arrival is still announced where the box goes
            this.mc.ingameGUI.setOverlayMessage("", false);
            this.openedAt = System.currentTimeMillis();
            if (this.live() && (this.nell != null || this.scene >= Story.COUNT)) {
                this.staged = true;
                if (this.nell != null) {
                    StoryStage.begin(this.scene, this.nell);
                } else {
                    StoryStage.begin(this.scene, StoryClient.rest);
                }
            }
            this.say();
        } else {
            this.wrap();
        }
    }

    @Override
    public void onGuiClosed() {
        if (this.staged) {
            StoryStage.end();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private String script() {
        return StoryClient.script(this.scene);
    }

    /** True while the two answers are up. */
    private boolean asking() {
        return this.at < this.script().length() && this.script().charAt(this.at) == '?' && this.picked == null;
    }

    private int count(char c) {
        int n = 0;
        for (int i = 0; i <= this.at; ++i) {
            n += this.script().charAt(i) == c ? 1 : 0;
        }
        return n;
    }

    private String key(String part) {
        return StoryClient.line(this.scene, part, this.facts);
    }

    private String answer(String which) {
        return I18n.format(this.key("q" + this.count('?') + "." + which));
    }

    /** A moment in which nothing is said. */
    private boolean silent() {
        return this.at < this.script().length() && this.script().charAt(this.at) == '~';
    }

    private void say() {
        if (this.silent()) {
            this.text = this.who = "";
            StoryStage.cue(this.at, null);
            this.shownAt = System.currentTimeMillis();
            this.rows = new ArrayList<String>();
            this.total = 0;
            return;
        }
        String part = this.picked == null ? String.valueOf(this.count('L')) : "q" + this.count('?') + "." + this.picked + ".r";
        this.text = I18n.format(this.key(part), this.deaths);
        this.who = StoryClient.speaker(this.scene, part);
        if (this.staged) {
            StoryStage.cue(this.at, this.picked);
        }
        this.shownAt = System.currentTimeMillis();
        this.wrap();
    }

    private int boxW() {
        return Math.min(this.staged ? 330 : 360, this.width - 16);
    }

    private void wrap() {
        this.rows = this.staged ? StoryClient.even(this.text, this.boxW() - 24) : StoryClient.wrap(this.text, this.boxW() - 24);
        this.total = 0;
        for (String r : this.rows) {
            this.total += r.length();
        }
    }

    private int written() {
        return (int) Math.min(100000L, (System.currentTimeMillis() - this.shownAt) * PER_SECOND / 1000L);
    }

    /** Shows the whole line, or goes on to the next. */
    private void advance() {
        if (this.written() < this.total) {
            this.shownAt = 0L;
            return;
        }
        if (this.silent() && System.currentTimeMillis() - this.shownAt < BEAT) {
            return;
        }
        if (this.asking()) {
            return;
        }
        this.picked = null;
        ++this.at;
        while (!this.staged && this.silent()) {
            ++this.at;
        }
        if (this.at >= this.script().length()) {
            this.finish();
        } else if (!this.asking()) {
            this.say();
        } else if (this.staged) {
            StoryStage.cue(this.at, null);
        }
    }

    private void pick(String which) {
        if (this.asking()) {
            UiKit.click();
            this.picked = which;
            this.said += which;
            this.say();
        }
    }

    private void finish() {
        if (this.live() && this.scene < Story.COUNT) {
            SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(Story.OP_FINISH, this.said, this.scene));
        } else if (this.live()) {
            StoryClient.rest = null;
        }
        this.mc.displayGuiScreen(this.parent);
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(this.parent);
        } else if (code == Keyboard.KEY_SPACE || code == Keyboard.KEY_RETURN) {
            this.heldFrom = System.currentTimeMillis();
            this.advance();
        } else if (code == Keyboard.KEY_1 || code == Keyboard.KEY_NUMPAD1) {
            this.pick("a");
        } else if (code == Keyboard.KEY_2 || code == Keyboard.KEY_NUMPAD2) {
            this.pick("b");
        }
    }

    private int boxY() {
        return this.height - (this.staged ? this.bar() : 10 + 24 + ROWS * 11);
    }

    /** Height of the black bar below; the one above is less. */
    private int bar() {
        return Math.max(26 + ROWS * 11, this.height / 6);
    }

    private int answerY(int i) {
        return this.boxY() - 42 + i * 19;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button != 0) {
            return;
        }
        if (this.asking() && this.written() >= this.total) {
            int w = this.boxW(), x = (this.width - w) / 2;
            for (int i = 0; i < 2; ++i) {
                if (UiKit.in(mx, my, x, this.answerY(i), w, 17)) {
                    this.pick(i == 0 ? "a" : "b");
                    return;
                }
            }
        }
        this.advance();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        if (!this.live()) {
            this.drawDefaultBackground();
        }
        int w = this.boxW(), x = (this.width - w) / 2, y = this.boxY(), h = 24 + ROWS * 11;
        if (this.staged) {
            this.drawStaged(mx, my, x, y, w);
            if (this.silent()) {
                float out = (System.currentTimeMillis() - this.shownAt - BEAT + 1500L) / 1300.0f;
                if (out > 0.02f) {
                    UiKit.rect(0, 0, this.width, this.height, Math.round(Math.min(1.0f, out) * 255.0f) << 24);
                }
                this.advance();
            }
            return;
        }
        UiKit.rect(x, y, x + w, y + h, 0xF20E0C0A);
        UiKit.rect(x, y, x + w, y + 1, UiKit.GOLD_DARK);
        UiKit.rect(x, y + h - 1, x + w, y + h, UiKit.GOLD_DARK);
        UiKit.rect(x, y, x + 2, y + h, 0xFFE8A84A);
        StoryClient.write(this.who, x + 12, y + 7, 0xFFD88A);
        int left = this.written();
        boolean whole = left >= this.total;
        for (int i = 0; i < this.rows.size() && left > 0; ++i) {
            String r = this.rows.get(i);
            StoryClient.write(left >= r.length() ? r : r.substring(0, left), x + 12, y + 20 + i * 11, 0xF2ECDE);
            left -= r.length();
        }
        this.drawAnswers(mx, my, x, w, whole);
        this.drawHint(x + w - 10, y + 7, whole);
    }

    /** Like a film: bars above and below, the words centred in the lower one. */
    private void drawStaged(int mx, int my, int x, int y, int w) {
        float in = Math.min(1.0f, (System.currentTimeMillis() - this.openedAt) / 700.0f);
        in = in * in * (3.0f - 2.0f * in);
        int low = Math.round((this.height - y) * in), top = Math.round(Math.max(16, this.height / 11) * in);
        UiKit.rect(0, 0, this.width, top, 0xFF000000);
        UiKit.rect(0, this.height - low, this.width, this.height, 0xFF000000);
        float dark = 1.0f - (System.currentTimeMillis() - this.openedAt - 150L) / 900.0f;
        if (dark > 0.02f) {
            UiKit.rect(0, 0, this.width, this.height, Math.round(Math.min(1.0f, dark) * 255.0f) << 24);
        }
        // where this is, for a moment after every change of place
        float s = StoryStage.since() - 0.7f, a = StoryStage.placeName.isEmpty() ? 0.0f : Math.min(1.0f, Math.min(s / 0.8f, (5.0f - s) / 1.0f));
        if (a > 0.04f) {
            net.minecraft.client.renderer.GlStateManager.enableBlend();
            StoryClient.write(I18n.format("story.undyingarcana.place." + StoryStage.placeName), 14, top + 10, Math.round(a * 255.0f) << 24 | 0xEAE2CE);
        }
        int left = this.written(), mid = this.width / 2, ty = y + 9;
        boolean whole = left >= this.total;
        if (!this.who.isEmpty()) {
            StoryClient.write(this.who, mid - StoryClient.width(this.who) / 2, ty, 0xE8B85C);
        }
        for (int i = 0; i < this.rows.size() && left > 0; ++i) {
            String r = this.rows.get(i);
            StoryClient.write(left >= r.length() ? r : r.substring(0, left), mid - StoryClient.width(r) / 2, ty + 13 + i * 11, this.who.isEmpty() ? 0xC8C2B4 : 0xF2ECDE);
            left -= r.length();
        }
        this.drawAnswers(mx, my, x, w, whole);
        this.drawHint(this.width - 8, 5, whole);
    }

    private void drawAnswers(int mx, int my, int x, int w, boolean whole) {
        if (whole && this.asking()) {
            for (int i = 0; i < 2; ++i) {
                int ay = this.answerY(i);
                boolean over = UiKit.in(mx, my, x, ay, w, 17);
                UiKit.rect(x, ay, x + w, ay + 17, over ? 0xF03A2D18 : 0xD8181410);
                UiKit.rect(x, ay, x + 2, ay + 17, over ? 0xFFFFD070 : 0xFF6B5A36);
                StoryClient.write("\u00a76" + (i + 1) + "\u00a7r  " + this.answer(i == 0 ? "a" : "b"), x + 12, ay + 5, over ? 0xFFF4D4 : 0xD8D0C0);
            }
        }
    }

    private void drawHint(int right, int y, boolean whole) {
        boolean held = this.heldFrom > 0L && (Keyboard.isKeyDown(Keyboard.KEY_SPACE) || Keyboard.isKeyDown(Keyboard.KEY_RETURN));
        if (!held) {
            this.heldFrom = 0L;
        }
        long t = held ? System.currentTimeMillis() - this.heldFrom : 0L;
        String s = this.silent() && t <= 200L ? "" : I18n.format(StoryClient.K + (whole && this.asking() ? "hint.pick" : "hint"));
        int w = StoryClient.width(s);
        StoryClient.write(s, right - w, y, 0x8E8676);
        if (t > 200L) {
            UiKit.rect(right - w, y + 10, right - w + (int) (w * Math.min(1.0f, (t - 200L) / (float) (SKIP_MS - 200))), y + 11, 0xFFE8A84A);
        }
        if (t >= SKIP_MS) {
            this.heldFrom = 0L;
            this.finish();
        }
    }
}
