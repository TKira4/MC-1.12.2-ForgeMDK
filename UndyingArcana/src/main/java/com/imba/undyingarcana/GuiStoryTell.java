package com.imba.undyingarcana;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

/** Nell in her chair: she says something about how many candles burn, and tells one of the old scenes again. */
@SideOnly(Side.CLIENT)
public final class GuiStoryTell extends GuiScreen {
    private static final int ROW = 19;
    private final EntityNell nell;
    private final List<Integer> scenes = new ArrayList<Integer>();
    private List<String> rows = new ArrayList<String>();

    GuiStoryTell(EntityNell nell) {
        this.nell = nell;
    }

    @Override
    public void initGui() {
        this.scenes.clear();
        for (int s = 0; s < Story.COUNT; ++s) {
            if (StoryClient.seen(s)) {
                this.scenes.add(s);
            }
        }
        int n = Integer.bitCount(StoryClient.state.breaths);
        // the King lies still once she only waits for the morning
        String now = !StoryClient.seen(Story.TEN) ? null : StoryClient.state.scene == Story.DAWN && StoryClient.state.waiting ? "soon" : "told";
        this.rows = StoryClient.wrap(I18n.format(StoryClient.K + "room.nell." + (now != null ? now : n >= 10 ? "10" : n >= 6 ? "6" : n >= 3 ? "3" : n >= 1 ? "1" : "0")), this.boxW() - 24);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        if (this.nell.isDead || !StoryRoomClient.here()) {
            this.mc.displayGuiScreen(null);
        }
    }

    private int boxW() {
        return Math.min(320, this.width - 16);
    }

    /** The list stands to the right of her, so that she can be seen. */
    private int listW() {
        return Math.min(190, this.width / 2 - 24);
    }

    private int listX() {
        return this.width / 2 + Math.min(70, (this.width / 2 - this.listW()) / 2);
    }

    private int boxY() {
        return this.height - 14 - 24 - this.rows.size() * 11;
    }

    /** The scenes, and below them the way out of the talk. */
    private int rowY(int i) {
        return this.boxY() - 6 - (this.scenes.size() + 1 - i) * ROW;
    }

    private void pick(int i) {
        if (i < 0 || i > this.scenes.size()) {
            return;
        }
        UiKit.click();
        if (i == this.scenes.size()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        int s = this.scenes.get(i);
        this.mc.displayGuiScreen(new GuiStory(s, StoryClient.state.facts[s], StoryClient.state.deaths[s], null).with(this.nell));
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
        } else if (c >= '1' && c <= '9') {
            this.pick(c - '1');
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        int w = this.listW(), x = this.listX();
        for (int i = 0; button == 0 && i <= this.scenes.size(); ++i) {
            if (UiKit.in(mx, my, x, this.rowY(i), w, 17)) {
                this.pick(i);
                return;
            }
        }
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        int w = this.listW(), x = this.listX(), y = this.boxY(), h = 24 + this.rows.size() * 11;
        for (int i = 0; i <= this.scenes.size(); ++i) {
            int ry = this.rowY(i);
            boolean over = UiKit.in(mx, my, x, ry, w, 17);
            String s = i < this.scenes.size() ? I18n.format(StoryClient.K + this.scenes.get(i) + ".title") : I18n.format(StoryClient.K + "room.nell.bye");
            UiKit.rect(x, ry, x + w, ry + 17, over ? 0xF03A2D18 : 0xD8181410);
            UiKit.rect(x, ry, x + 2, ry + 17, over ? 0xFFFFD070 : 0xFF6B5A36);
            StoryClient.write("\u00a76" + (i + 1) + "\u00a7r  " + s, x + 12, ry + 5, over ? 0xFFF4D4 : 0xD8D0C0);
        }
        w = this.boxW();
        x = (this.width - w) / 2;
        UiKit.rect(x, y, x + w, y + h, 0xF20E0C0A);
        UiKit.rect(x, y, x + 2, y + h, 0xFFE8A84A);
        StoryClient.write("Nell", x + 12, y + 7, 0xFFD88A);
        for (int i = 0; i < this.rows.size(); ++i) {
            StoryClient.write(this.rows.get(i), x + 12, y + 20 + i * 11, 0xF2ECDE);
        }
    }
}
