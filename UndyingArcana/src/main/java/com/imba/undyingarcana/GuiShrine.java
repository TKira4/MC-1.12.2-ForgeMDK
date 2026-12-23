package com.imba.undyingarcana;

import com.google.gson.Gson;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

/** Soul Shrine: Base Core of a clan (Base, Members, Alliance, Treasury) plus the server-wide blessings. */
@SideOnly(value = Side.CLIENT)
public class GuiShrine extends GuiScreen {
    static String pendingClan;
    private static final Gson GSON = new Gson();
    private static final int W = 400;
    private static final int H = 246;
    private static final int[] COL = new int[]{0x8CFF8C, 0xFFD050, 0x6EA0FF};
    private static final int[] AMOUNTS = new int[]{10, 50, 100, 500};
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};
    private static final String[] PERM_SHORT = {"Build", "Chests", "NPCs", "Upgrade", "Withdraw", "Invite, kick", "Alliances"};
    private static final String[] GUEST_SHORT = {"Doors, gates", "Stations", "Chests", "Build"};
    private static final int GOLD = 0xFFE38A, TEXT = 0xA89878, MUTED = 0x958568, LIGHT = 0xFFE9B0, COIN = 0xFFD050, GREEN = 0x8CFF8C, RED = 0xFF8C7A, ACCENT = 0xE0B040;
    private static final int T_BASE = 0, T_FORT = 1, T_MEMBERS = 2, T_ALLY = 3, T_NPC = 4, T_BANK = 5, T_BLESS = 6;
    private static final String[] TAB_NAMES = {"Base", "Fortress", "Members", "Alliance", "NPCs", "Treasury", "Blessings"};
    private static final int P_FOUND = 1, P_INVITE = 2, P_ALLY = 3, P_RENAME = 4;

    private final UiKit.Anim a = new UiKit.Anim();
    private Econ.State st;
    private Clans.View cv;
    private long at;
    private int x0, y0;
    private int sel = -1;
    private boolean refreshSent;
    private int tab = T_BASE;
    private String selMember;
    private int prompt;
    private GuiTextField field;
    private final List<Hit> hits = new ArrayList<>();
    private List<String> tip;
    /** Why the door to the Room of Ten Candles stayed shut, and until when that is shown. */
    private String refused = "";
    private long refusedUntil;

    private static final class Hit {
        final int x, y, w, h;
        final Runnable run;

        Hit(int x, int y, int w, int h, Runnable run) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.run = run;
        }
    }

    public GuiShrine(String json) {
        this.econ(json);
        if (pendingClan != null) {
            this.clan(pendingClan);
            pendingClan = null;
        }
    }

    public void econ(String json) {
        try {
            this.st = new Gson().fromJson(json, Econ.State.class);
            this.at = System.currentTimeMillis();
            this.refreshSent = false;
        } catch (RuntimeException e) {
            this.st = null;
        }
        if (this.st != null && (this.sel < 0 || this.st.left[this.sel] > 0)) {
            this.sel = -1;
            for (int b = 0; b < 3; ++b) {
                if (this.st.left[b] > 0 || this.sel >= 0 && !((float) this.st.prog[b] / this.st.goal[b] > (float) this.st.prog[this.sel] / this.st.goal[this.sel])) {
                    continue;
                }
                this.sel = b;
            }
        }
    }

    public void clan(String json) {
        try {
            boolean first = this.cv == null;
            this.cv = GSON.fromJson(json, Clans.View.class);
            if (first && !this.cv.hasClan && this.cv.shrine != 1) {
                this.tab = T_BLESS;
            }
            if (!this.cv.hasClan && this.tab != T_BASE && this.tab != T_BLESS) {
                this.tab = T_BASE;
            }
            if (this.prompt == P_FOUND && this.cv.hasClan) {
                this.closePrompt();
            }
        } catch (RuntimeException e) {
            this.cv = null;
        }
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        this.x0 = (this.width - W) / 2;
        this.y0 = (this.height - H - this.below()) / 2;
        this.field = new GuiTextField(0, this.fontRenderer, 0, 0, 150, 12);
        this.field.setMaxStringLength(20);
    }

    /** Room under the panel for the way to the ten candles, once Nell told of them. */
    private int below() {
        return StoryClient.state.on && StoryClient.seen(Story.MOON) ? 24 : 0;
    }

    void refused(String why) {
        this.refused = I18n.format(StoryClient.K + "room.no." + why);
        this.refusedUntil = System.currentTimeMillis() + 5000L;
    }

    private void drawCandles(int mx, int my) {
        int w = 236, x = this.x0 + (W - w) / 2, y = this.y0 + H + 5;
        boolean no = System.currentTimeMillis() < this.refusedUntil, hv = UiKit.in(mx, my, x, y, w, 19);
        String s = no ? this.refused : I18n.format(StoryClient.K + "room.name");
        int tw = StoryClient.width(s), half = no ? Math.max(w, tw + 20) / 2 : w / 2, mid = this.x0 + W / 2;
        UiKit.rect(mid - half, y, mid + half, y + 19, 0xFF000000);
        UiKit.rect(mid - half + 1, y + 1, mid + half - 1, y + 18, no ? 0xFF2C1512 : hv ? 0xFF3A2A16 : 0xFF1E1712);
        UiKit.rect(mid - half + 1, y + 1, mid + half - 1, y + 2, no ? 0xFF8C3A2C : hv ? 0xFFFFD070 : 0xFF8A6A34);
        if (!no) {
            // the ten, as this player has them
            for (int i = 0; i < 10; ++i) {
                int cx = mid + (i < 5 ? -half + 10 + i * 7 : half - 10 - (9 - i) * 7);
                boolean lit = (StoryClient.state.breaths & 1 << i) != 0;
                UiKit.rect(cx - 1, y + 9, cx + 1, y + 15, lit ? 0xFFE6DCC4 : 0xFF5C564C);
                if (lit) {
                    UiKit.rect(cx - 1, y + 5, cx + 1, y + 8, 0xFFFFB040);
                }
            }
            this.hits.add(new Hit(x, y, w, 19, () -> {
                UiKit.click();
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(Story.OP_ROOM, "", 0));
            }));
        }
        StoryClient.write(s, mid - tw / 2, y + 6, no ? 0xFF9C88 : hv ? 0xFFF4D4 : 0xE8D8B0);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private long gone() {
        return (System.currentTimeMillis() - this.at) / 50L;
    }

    private void send(int op, int a, String s) {
        SkillNet.NET.sendToServer(new SkillNet.MsgClanAct(op, a, s));
        UiKit.click();
    }

    private void openPrompt(int p) {
        this.prompt = p;
        this.field.setText("");
        this.field.setFocused(true);
    }

    private void closePrompt() {
        this.prompt = 0;
        this.field.setFocused(false);
    }

    private void submitPrompt() {
        String s = this.field.getText().trim();
        if (s.isEmpty()) {
            return;
        }
        int op = this.prompt == P_FOUND ? Clans.A_FOUND : (this.prompt == P_INVITE ? Clans.A_INVITE : (this.prompt == P_ALLY ? Clans.A_ALLY : Clans.A_RENAME));
        this.send(op, 0, s);
        this.closePrompt();
    }

    // ------------------------------------------------------------------ input

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (this.prompt != 0) {
            if (key == Keyboard.KEY_ESCAPE) {
                this.closePrompt();
                return;
            }
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                this.submitPrompt();
                return;
            }
            if (this.field.textboxKeyTyped(c, key)) {
                return;
            }
            if (key == this.mc.gameSettings.keyBindInventory.getKeyCode()) {
                return;
            }
        }
        super.keyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = UiKit.fitX(this, this.fitScale(), rawX);
        int my = UiKit.fitY(this, this.fitScale(), rawY);
        super.mouseClicked(mx, my, button);
        if (this.prompt != 0) {
            this.field.mouseClicked(mx, my, button);
        }
        if (button != 0 || this.a.openT(0.28f) < 1.0f) {
            return;
        }
        for (Hit h : new ArrayList<>(this.hits)) {
            if (UiKit.in(mx, my, h.x, h.y, h.w, h.h)) {
                h.run.run();
                return;
            }
        }
    }

    @Override
    public void updateScreen() {
        if (this.field != null) {
            this.field.updateCursorCounter();
        }
    }

    // ------------------------------------------------------------------ drawing helpers

    private boolean btn(int mx, int my, int x, int y, int w, int h, String label, boolean enabled, Runnable run) {
        boolean hv = enabled && UiKit.in(mx, my, x, y, w, h);
        UiKit.button(this.fontRenderer, x, y, w, h, label, enabled, hv ? 1.0f : 0.0f, ACCENT);
        if (enabled) {
            this.hits.add(new Hit(x, y, w, h, run));
        }
        return hv;
    }

    private void box(int mx, int my, int x, int y, boolean on, boolean enabled, Runnable run) {
        UiKit.inset(x, y, 9, 9, 0xFF14100B);
        if (on) {
            UiKit.rect(x + 2, y + 2, x + 7, y + 7, 0xFF000000 | ACCENT);
        }
        if (enabled) {
            if (UiKit.in(mx, my, x - 1, y - 1, 11, 11)) {
                UiKit.rect(x, y, x + 9, y + 1, 0xFFFFE38A);
            }
            this.hits.add(new Hit(x - 1, y - 1, 11, 11, run));
        }
    }

    private void text(String s, int x, int y, int col) {
        this.fontRenderer.drawStringWithShadow(s, x, y, col);
    }

    private void textR(String s, int xr, int y, int col) {
        this.fontRenderer.drawStringWithShadow(s, xr - this.fontRenderer.getStringWidth(s), y, col);
    }

    private String fit(String s, int px) {
        if (this.fontRenderer.getStringWidth(s) <= px) {
            return s;
        }
        return this.fontRenderer.trimStringToWidth(s, px - this.fontRenderer.getStringWidth("..")) + "..";
    }

    private int para(String s, int x, int y, int w, int col) {
        for (String line : this.fontRenderer.listFormattedStringToWidth(s, w)) {
            this.text(line, x, y, col);
            y += 10;
        }
        return y;
    }

    private void coinIcon(int x, int y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0f);
        GlStateManager.scale(0.5f, 0.5f, 1.0f);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), 0, 0);
        GlStateManager.popMatrix();
    }

    private static String num(long n) {
        return String.format("%,d", n);
    }

    private boolean has(int perm) {
        return this.cv != null && this.cv.hasClan && (this.cv.myPerms & perm) != 0;
    }

    // ------------------------------------------------------------------ screen

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        float k = this.fitScale();
        UiKit.beginFit(this, k);
        try {
            this.drawFitted(UiKit.fitX(this, k, rawX), UiKit.fitY(this, k, rawY), pt);
        } finally {
            UiKit.endOpen();
        }
    }

    private float fitScale() {
        return UiKit.fit(this, W, H + this.below());
    }

    private void drawFitted(int mx, int my, float pt) {
        this.a.frame();
        this.hits.clear();
        this.tip = null;
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(-this.width, -this.height, this.width * 2, this.height * 2, dim << 24, dim + 16 << 24);
        UiKit.beginOpen(this.a, this.x0 + W / 2, this.y0 + H / 2);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "SOUL SHRINE");
        int tw = this.fontRenderer.getStringWidth("\u00a7lSOUL SHRINE");
        if (this.cv != null && this.cv.hasClan) {
            this.text(this.fit(this.cv.name + "  \u00b7 Lv " + this.cv.level, 200), this.x0 + 20 + tw, this.y0 + 9, ACCENT);
        }
        String cs = num(Coins.count(this.mc.player));
        int cw = this.fontRenderer.getStringWidth(cs);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), this.x0 + W - 30 - cw, this.y0 + 4);
        this.text(cs, this.x0 + W - 12 - cw, this.y0 + 9, COIN);

        // tabs
        int tx = this.x0 + 10;
        boolean clan = this.cv != null && this.cv.hasClan;
        for (int t = 0; t < TAB_NAMES.length; ++t) {
            if (!clan && t != T_BASE && t != T_BLESS) {
                continue;
            }
            int w = this.fontRenderer.getStringWidth(TAB_NAMES[t]) + 12;
            boolean on = t == this.tab;
            boolean hv = UiKit.in(mx, my, tx, this.y0 + 26, w, 14);
            UiKit.rect(tx, this.y0 + 26, tx + w, this.y0 + 40, 0xFF000000);
            UiKit.rect(tx + 1, this.y0 + 27, tx + w - 1, this.y0 + 40, on ? 0xFF2A2316 : (hv ? 0xFF2A2316 : 0xFF1E1B17));
            UiKit.rect(tx + 1, this.y0 + 27, tx + w - 1, this.y0 + 28, on ? 0xFFE0B040 : 0xFF3C3224);
            this.text(TAB_NAMES[t], tx + 6, this.y0 + 30, on ? GOLD : TEXT);
            final int tt = t;
            this.hits.add(new Hit(tx, this.y0 + 26, w, 14, () -> {
                if (this.tab != tt) {
                    this.tab = tt;
                    this.closePrompt();
                    UiKit.click();
                }
            }));
            tx += w + 3;
        }

        int cx = this.x0 + 10, cy = this.y0 + 44, cwid = W - 20, ch = H - 54;
        if (this.cv == null && this.tab != T_BLESS) {
            this.text("Loading...", cx, cy + 4, MUTED);
        } else if (this.tab == T_BASE) {
            this.drawBase(mx, my, cx, cy, cwid, ch);
        } else if (this.tab == T_FORT) {
            this.drawFortress(mx, my, cx, cy, cwid, ch);
        } else if (this.tab == T_MEMBERS) {
            this.drawMembers(mx, my, cx, cy, cwid, ch);
        } else if (this.tab == T_ALLY) {
            this.drawAlliance(mx, my, cx, cy, cwid, ch);
        } else if (this.tab == T_NPC) {
            this.drawNpcs(mx, my, cx, cy, cwid, ch);
        } else if (this.tab == T_BANK) {
            this.drawTreasury(mx, my, cx, cy, cwid, ch);
        } else {
            this.drawBlessings(mx, my, cx, cy, cwid, ch);
        }
        if (this.below() > 0) {
            this.drawCandles(mx, my);
        }
        if (this.prompt != 0) {
            this.drawPrompt(mx, my, cx, cy + ch - 24, cwid);
        }
        UiKit.endOpen();
        if (this.tip != null) {
            this.drawHoveringText(this.tip, mx, my);
        }
        super.drawScreen(mx, my, pt);
    }

    private void drawPrompt(int mx, int my, int x, int y, int w) {
        hitsOnlyPromptArea(x, y, w);
        UiKit.inset(x, y, w, 24, 0xF0100C08);
        String label = this.prompt == P_FOUND ? "Clan name:" : (this.prompt == P_INVITE ? "Player:" : (this.prompt == P_ALLY ? "Clan:" : "New name:"));
        this.text(label, x + 6, y + 8, GOLD);
        int lw = this.fontRenderer.getStringWidth(label) + 12;
        this.field.x = x + lw;
        this.field.y = y + 6;
        this.field.width = w - lw - 110;
        this.field.drawTextBox();
        this.btn(mx, my, x + w - 104, y + 4, 48, 16, this.prompt == P_FOUND ? "Found" : "OK", true, this::submitPrompt);
        this.btn(mx, my, x + w - 52, y + 4, 48, 16, "Cancel", true, this::closePrompt);
    }

    /** While a prompt is open, buttons drawn under it must not react. */
    private void hitsOnlyPromptArea(int x, int y, int w) {
        this.hits.removeIf(h -> h.y + h.h > y && h.y < y + 24 && h.x + h.w > x && h.x < x + w);
    }

    // ------------------------------------------------------------------ Base

    private void drawBase(int mx, int my, int cx, int cy, int cw, int ch) {
        Clans.View v = this.cv;
        if (v.shrine == 2) {
            this.drawOwnBase(mx, my, cx, cy, ch);
            return;
        }
        UiKit.inset(cx, cy, cw, ch, 0xEB14100B);
        int x = cx + 10, y = cy + 8, w = cw - 20;
        if (v.shrine == 1) {
            this.text("Unclaimed Soul Shrine", x, y, GOLD);
            y = this.para(v.foundNote, x, y + 14, w, TEXT) + 4;
            if (v.canFound && !v.hasClan) {
                y = this.para("Your base is a square around this shrine: outsiders can't build, break or open anything in it, zombies stop spawning at night, and blocks resist zombies. Upgrade it with the clan treasury.", x, y, w, MUTED) + 6;
                boolean afford = Coins.count(this.mc.player) >= v.foundCost || this.mc.player.capabilities.isCreativeMode;
                this.btn(mx, my, x, y, 150, 18, "Found Base (" + v.foundCost + ")", afford && this.prompt == 0, () -> this.openPrompt(P_FOUND));
                if (!afford) {
                    this.text("Needs " + v.foundCost + " Soul Coins.", x + 158, y + 5, RED);
                }
                y += 28;
            } else if (v.canFound) {
                this.btn(mx, my, x, y, 170, 18, v.hasBase ? "Move Base Core here" : "Claim for " + v.name, true, () -> this.send(Clans.A_FOUND, 0, ""));
                y += 28;
            }
        } else if (v.shrine == 3) {
            this.text(v.shrineClan + "'s Base Core \u00b7 Level " + v.shrineLevel, x, y, GOLD);
            y = this.para(v.shrineAlly ? "You are an ally: doors, gates and stations as their leaders allow. Blessings work for everyone." : "Outsiders can't build, break, or open chests, doors or machines here. Blessings work for everyone.", x, y + 14, w, TEXT) + 8;
        } else {
            y = this.para("Stand next to the shrine to claim or upgrade it.", x, y, w, TEXT) + 8;
        }
        if (!v.hasClan && !v.playerInvites.isEmpty()) {
            this.text("Clan invites", x, y, GOLD);
            y += 12;
            for (String name : v.playerInvites) {
                this.text(this.fit(name, 200), x, y + 4, LIGHT);
                this.btn(mx, my, x + 210, y, 50, 16, "Join", true, () -> this.send(Clans.A_JOIN, 0, name));
                y += 20;
            }
        }
        if (v.hasClan) {
            this.text(v.hasBase ? v.name + "'s base: Level " + v.level + " at " + v.baseWhere : v.name + " has no base yet.", x, cy + ch - 14, MUTED);
        }
    }

    private void drawOwnBase(int mx, int my, int cx, int cy, int ch) {
        Clans.View v = this.cv;
        int lw = 186;
        UiKit.inset(cx, cy, lw, ch, 0xEB14100B);
        float tm = this.a.time();
        UiKit.magicCircle(0, cx + 26, cy + 26, 21.0f, tm * 0.4f, 0x906EA0FF);
        UiKit.magicCircle(1, cx + 26, cy + 26, 14.0f, -tm * 0.6f, 0xB0E0B040);
        String r = ROMAN[Math.max(1, Math.min(5, v.level))];
        this.text(r, cx + 26 - this.fontRenderer.getStringWidth(r) / 2, cy + 22, GOLD);
        int x = cx + 54, y = cy + 6;
        this.text("Base Core \u00b7 Lv " + v.level + "/5", x, y, GOLD);
        this.text("Radius: " + v.radius + " blocks", x, y + 11, TEXT);
        this.text("Blocks: x" + trim(v.durability) + " vs zombies", x, y + 22, TEXT);
        this.text("NPCs: " + v.npcs.size() + " / " + v.npcSlots, x, y + 33, TEXT);
        y = cy + 56;
        this.text("Spawns inside the base", cx + 8, y, GOLD);
        this.text("Nights:", cx + 8, y + 11, TEXT);
        this.text("blocked", cx + 60, y + 11, GREEN);
        this.text("Blood Moon:", cx + 8, y + 22, TEXT);
        String bm = v.level >= 5 ? "blocked" : (v.level >= 3 ? "-50%" : "not blocked");
        this.text(v.broken ? "core broken" : bm, cx + 76, y + 22, v.broken ? RED : (v.level >= 5 ? GREEN : (v.level >= 3 ? COIN : RED)));
        y = this.para("Outsiders can't build, break or open chests, doors and machines. Explosions don't break blocks here.", cx + 8, y + 38, lw - 16, MUTED);
        int by = cy + ch - 30;
        this.text(v.broken ? "Shrine broken" : "Shrine health", cx + 8, by, v.broken ? RED : GOLD);
        textR(num(v.hp) + " / " + num(v.hpMax), cx + lw - 8, by, LIGHT);
        UiKit.bar(cx + 8, by + 11, lw - 16, 7, v.hpMax <= 0 ? 0.0f : (float) v.hp / v.hpMax, 0xFFC0392B, 0xFFE8705F);
        if (UiKit.in(mx, my, cx + 8, by, lw - 16, 18)) {
            this.tip = new ArrayList<>();
            this.tip.add("In a Blood Moon, zombies near the base attack the shrine.");
            this.tip.add("\u00a77At 0 the base loses its spawn block and block strength");
            this.tip.add("\u00a77until dawn. Full health again every dawn.");
        }

        int rx = cx + lw + 8, rw = 380 - lw - 8;
        UiKit.inset(rx, cy, rw, ch, 0xEB14100B);
        x = rx + 8;
        y = cy + 6;
        if (v.nextLevel <= 0) {
            this.text("Highest level reached", x, y, GOLD);
            y += 20;
        } else {
            this.text("Upgrade to Level " + v.nextLevel, x, y, GOLD);
            y += 13;
            int c1 = x + 70, c2 = x + 120;
            this.text("now", c1, y, MUTED);
            this.text("next", c2, y, MUTED);
            y += 10;
            String[][] rows = {{"Radius", "" + v.radius, "" + v.nRadius}, {"Blocks", "x" + trim(v.durability), "x" + trim(v.nDur)},
                    {"NPC slots", "" + v.npcSlots, "" + v.nSlots}, {"Shrine HP", num(v.hpMax), num(v.nHp)}};
            for (String[] row : rows) {
                this.text(row[0], x, y, TEXT);
                this.text(row[1], c1, y, LIGHT);
                this.text(row[2], c2, y, GREEN);
                y += 10;
            }
            y += 4;
            this.text("Cost", x, y, GOLD);
            y += 11;
            boolean ok = true;
            ok &= this.costLine(x, y, Math.min(v.treasury, v.nCoins), v.nCoins, "coins (treasury)");
            y += 10;
            ok &= this.costLine(x, y, v.hObs, v.nObs, "Obsidian");
            y += 10;
            ok &= this.costLine(x, y, v.hDia, v.nDia, "Diamond");
            y += 10;
            if (v.nShard > 0) {
                ok &= this.costLine(x, y, v.hShard, v.nShard, "Relic Shard");
                y += 10;
            }
            boolean can = ok && this.has(Clans.P_UPGRADE);
            this.btn(mx, my, x, cy + ch - 46, 80, 18, "Upgrade", can && this.prompt == 0, () -> this.send(Clans.A_UPGRADE, 0, ""));
            if (!this.has(Clans.P_UPGRADE)) {
                this.text("Leader or Officer", x + 86, cy + ch - 41, MUTED);
            }
        }
        this.btn(mx, my, x, cy + ch - 24, 80, 18, "Rename", this.cv.myRole == Clans.ROLE_LEADER && this.prompt == 0, () -> this.openPrompt(P_RENAME));
        this.btn(mx, my, x + 86, cy + ch - 24, 92, 18, "Show border", this.prompt == 0, () -> this.send(Clans.A_BORDER, 0, ""));
    }

    private boolean costLine(int x, int y, long have, int need, String what) {
        boolean ok = have >= need;
        String n = num(have) + " / " + num(need);
        this.text(n, x, y, ok ? GREEN : RED);
        this.text(what, x + this.fontRenderer.getStringWidth(n) + 6, y, TEXT);
        return ok;
    }

    private static String trim(float f) {
        return f == (int) f ? String.valueOf((int) f) : String.valueOf(f);
    }

    // ------------------------------------------------------------------ Members

    private void drawMembers(int mx, int my, int cx, int cy, int cw, int ch) {
        Clans.View v = this.cv;
        int lh = ch - 24, lw = 226;
        UiKit.inset(cx, cy, lw, lh, 0xEB14100B);
        int x = cx + 6, y = cy + 5;
        this.text("Player", x + 12, y, MUTED);
        this.text("Role", x + 112, y, MUTED);
        textR("Donated", cx + lw - 6, y, MUTED);
        y += 12;
        Clans.Member sm = null;
        for (Clans.Member m : v.members) {
            boolean picked = m.uuid.equals(this.selMember);
            if (picked) {
                sm = m;
                UiKit.rect(cx + 2, y - 2, cx + lw - 2, y + 9, 0x60E0B040);
            } else if (UiKit.in(mx, my, cx + 2, y - 2, lw - 4, 11)) {
                UiKit.rect(cx + 2, y - 2, cx + lw - 2, y + 9, 0x303C3224);
            }
            UiKit.rect(x, y + 1, x + 6, y + 7, m.online ? 0xFF8CFF8C : 0xFF6A6050);
            this.text(this.fit(m.name, 96), x + 12, y, LIGHT);
            this.text(Clans.ROLE_NAMES[m.role], x + 112, y, m.role == 2 ? GOLD : (m.role == 1 ? ACCENT : TEXT));
            textR(num(m.contrib), cx + lw - 6, y, COIN);
            String u = m.uuid;
            this.hits.add(new Hit(cx + 2, y - 2, lw - 4, 11, () -> {
                this.selMember = u.equals(this.selMember) ? null : u;
                UiKit.click();
            }));
            y += 11;
        }
        if (sm == null) {
            this.selMember = null;
        }

        int rx = cx + lw + 6, rw = cw - lw - 6;
        UiKit.inset(rx, cy, rw, lh, 0xEB14100B);
        this.text("Permissions", rx + 6, cy + 5, GOLD);
        int c1 = rx + rw - 52, c2 = rx + rw - 20;
        this.text("Off.", c1 - 2, cy + 17, MUTED);
        this.text("Mem.", c2 - 4, cy + 17, MUTED);
        boolean leader = v.myRole == Clans.ROLE_LEADER;
        int py = cy + 29;
        for (int i = 0; i < PERM_SHORT.length; ++i) {
            int bit = 1 << i;
            this.text(PERM_SHORT[i], rx + 6, py, TEXT);
            final int ii = i;
            this.box(mx, my, c1, py, (v.permOfficer & bit) != 0, leader, () -> this.send(Clans.A_PERM, Clans.ROLE_OFFICER * 100 + ii, ""));
            this.box(mx, my, c2, py, (v.permMember & bit) != 0, leader, () -> this.send(Clans.A_PERM, Clans.ROLE_MEMBER * 100 + ii, ""));
            py += 12;
        }
        this.para("Leader: everything. Clanmates and allies never hurt each other.", rx + 6, py + 4, rw - 12, MUTED);

        int by = cy + ch - 20, bw = 60, gap = 4;
        int bx = cx;
        boolean pickedOther = sm != null && !sm.uuid.equals(this.mc.player.getUniqueID().toString());
        final Clans.Member s = sm;
        this.btn(mx, my, bx, by, bw, 18, "Invite", this.has(Clans.P_INVITE) && this.prompt == 0, () -> this.openPrompt(P_INVITE));
        bx += bw + gap;
        this.btn(mx, my, bx, by, bw, 18, "Promote", leader && pickedOther && s.role == 0, () -> this.send(Clans.A_PROMOTE, 0, s.uuid));
        bx += bw + gap;
        this.btn(mx, my, bx, by, bw, 18, "Demote", leader && pickedOther && s.role == 1, () -> this.send(Clans.A_DEMOTE, 0, s.uuid));
        bx += bw + gap;
        this.btn(mx, my, bx, by, bw, 18, "Kick", this.has(Clans.P_INVITE) && pickedOther && s.role < v.myRole, () -> this.send(Clans.A_KICK, 0, s.uuid));
        bx += bw + gap;
        this.btn(mx, my, bx, by, bw, 18, "Leader", leader && pickedOther, () -> this.send(Clans.A_TRANSFER, 0, s.uuid));
        bx += bw + gap;
        boolean canLeave = !leader || v.members.size() == 1;
        if (this.btn(mx, my, bx, by, cx + cw - bx, 18, v.members.size() == 1 ? "Disband" : "Leave", canLeave, () -> this.send(Clans.A_LEAVE, 0, ""))) {
            this.tip = new ArrayList<>();
            this.tip.add(v.members.size() == 1 ? "Disband the clan. The treasury is paid back to you." : "Leave " + v.name + ".");
        }
    }

    // ------------------------------------------------------------------ Alliance

    private void drawAlliance(int mx, int my, int cx, int cy, int cw, int ch) {
        Clans.View v = this.cv;
        int lh = ch - 24, lw = 250;
        boolean can = this.has(Clans.P_ALLY);
        UiKit.inset(cx, cy, lw, lh, 0xEB14100B);
        int x = cx + 6, y = cy + 5;
        this.text("Allied clans", x, y, GOLD);
        y += 13;
        if (v.allies.isEmpty()) {
            this.text("None yet.", x, y, MUTED);
            y += 12;
        }
        for (Clans.Other o : v.allies) {
            this.text(this.fit(o.name, 150), x, y, LIGHT);
            this.text(this.fit("Lv " + o.level + " \u00b7 " + o.members + " members \u00b7 " + o.where, 170), x, y + 10, TEXT);
            this.btn(mx, my, cx + lw - 52, y + 1, 46, 16, "Break", can && this.prompt == 0, () -> this.send(Clans.A_ALLY_BREAK, 0, o.id));
            y += 24;
        }
        y += 4;
        this.text("Requests", x, y, GOLD);
        y += 13;
        if (v.invites.isEmpty()) {
            this.text("None.", x, y, MUTED);
        }
        for (Clans.Other o : v.invites) {
            this.text(this.fit(o.name, 120), x, y, LIGHT);
            this.text(this.fit("Lv " + o.level + " \u00b7 " + o.members + " members", 120), x, y + 10, TEXT);
            this.btn(mx, my, cx + lw - 104, y + 1, 50, 16, "Accept", can && this.prompt == 0, () -> this.send(Clans.A_ALLY_ACCEPT, 0, o.id));
            this.btn(mx, my, cx + lw - 52, y + 1, 46, 16, "Decline", can && this.prompt == 0, () -> this.send(Clans.A_ALLY_DECLINE, 0, o.id));
            y += 24;
        }
        int rx = cx + lw + 6, rw = cw - lw - 6;
        UiKit.inset(rx, cy, rw, lh, 0xEB14100B);
        this.text("Allies may", rx + 6, cy + 5, GOLD);
        int py = cy + 19;
        for (int i = 0; i < GUEST_SHORT.length; ++i) {
            final int ii = i;
            this.box(mx, my, rx + 6, py, (v.guest & 1 << i) != 0, can, () -> this.send(Clans.A_GUEST, ii, ""));
            this.text(GUEST_SHORT[i], rx + 20, py + 1, TEXT);
            py += 13;
        }
        py += 4;
        this.text("Chat", rx + 6, py, GOLD);
        this.text("/c  clan", rx + 6, py + 11, TEXT);
        this.text("/ac  allies", rx + 6, py + 21, TEXT);
        this.btn(mx, my, cx, cy + ch - 20, 90, 18, "Invite clan", can && this.prompt == 0, () -> this.openPrompt(P_ALLY));
        if (!can) {
            this.text("Leader (or allowed rank) only", cx + 98, cy + ch - 15, MUTED);
        }
    }

    // ------------------------------------------------------------------ Fortress

    private void drawFortress(int mx, int my, int cx, int cy, int cw, int ch) {
        Clans.View v = this.cv;
        boolean canUp = this.has(Clans.P_UPGRADE) && v.hasBase;
        boolean canRally = (this.has(Clans.P_NPC) || this.has(Clans.P_UPGRADE) || v.myRole >= Clans.ROLE_OFFICER) && v.hasBase;

        // Top Fortress Status & Emergency Rally Banner
        UiKit.inset(cx, cy, cw, 28, 0xEB14100B);
        this.text("Arcane Turrets: ", cx + 8, cy + 6, TEXT);
        this.text(v.turrets + " / " + v.turretCap, cx + 86, cy + 6, v.turrets > v.turretCap ? RED : 0xFFC880FF);
        this.text("Treasury: " + num(v.treasury) + "c", cx + 8, cy + 17, COIN);

        int rLeft = Math.max(0, v.rallyLeftSec - (int) (this.gone() / 20L));
        String rLabel = rLeft > 0 ? ("Rally (" + rLeft + "s)") : ("Rally Defenders (" + Clans.RALLY_COST + "c)");
        boolean rOk = canRally && rLeft <= 0 && v.treasury >= Clans.RALLY_COST && this.prompt == 0;
        if (this.btn(mx, my, cx + cw - 134, cy + 6, 126, 16, rLabel, rOk, () -> this.send(Clans.A_RALLY, 0, ""))) {
            this.tip = new ArrayList<>();
            this.tip.add("\u00a76Call to Arms / Rally Defenders");
            this.tip.add("\u00a77Recalls all living Guards, Archers & Healers to the Base Core,");
            this.tip.add("\u00a77heals Core +25% HP, grants Strength + Absorption (30s),");
            this.tip.add("\u00a77and repels nearby enemies. Cooldown: 3 min.");
        }

        // 2x2 Fortress Upgrade Cards
        int[] lvls = {v.upWard, v.upTurret, v.upGarrison, v.upHearth};
        int[] cols = {0xFF5FA8FF, 0xFFC474FF, 0xFFFFB84C, 0xFF70E888};
        int cardW = (cw - 6) / 2;
        int cardH = (ch - 34 - 6) / 2;
        for (int i = 0; i < 4; ++i) {
            int fx = cx + (i % 2) * (cardW + 6);
            int fy = cy + 34 + (i / 2) * (cardH + 6);
            int lv = Math.max(0, Math.min(3, lvls[i]));
            UiKit.inset(fx, fy, cardW, cardH, 0xEB14100B);
            UiKit.rect(fx + 1, fy + 1, fx + 3, fy + cardH - 1, cols[i]);

            this.text(Clans.FORT_NAMES[i], fx + 8, fy + 6, GOLD);
            // 3 level pips on top-right
            for (int p = 0; p < 3; ++p) {
                int px = fx + cardW - 36 + p * 10;
                int py = fy + 6;
                UiKit.rect(px, py, px + 7, py + 7, p < lv ? cols[i] : 0xFF2B2520);
                UiKit.rect(px, py, px + 7, py + 1, 0xFF605446);
            }
            this.para(Clans.FORT_DESC[i], fx + 8, fy + 18, cardW - 14, TEXT);

            int by = fy + cardH - 20;
            if (lv >= 3) {
                this.text("\u2714 MAX LEVEL (III)", fx + 8, by + 4, GREEN);
            } else {
                int cost = Clans.FORT_COST[lv];
                final int idx = i;
                boolean afford = canUp && v.treasury >= cost && this.prompt == 0;
                this.btn(mx, my, fx + 8, by, cardW - 16, 15, "Upgrade Lv " + (lv + 1) + " (" + cost + "c)", afford,
                        () -> this.send(Clans.A_FORT_UP, idx, ""));
            }
        }
    }

    // ------------------------------------------------------------------ NPCs

    private void drawNpcs(int mx, int my, int cx, int cy, int cw, int ch) {
        Clans.View v = this.cv;
        boolean can = this.has(Clans.P_NPC);
        int lw = 200;
        UiKit.inset(cx, cy, lw, ch, 0xEB14100B);
        int x = cx + 6, y = cy + 5;
        this.text("Hired", x, y, GOLD);
        textR(v.npcs.size() + " / " + v.npcSlots + " slots", cx + lw - 6, y, v.npcs.size() >= v.npcSlots ? COIN : TEXT);
        y += 14;
        if (v.npcs.isEmpty()) {
            y = this.para("Nobody yet. Hire on the right; each core level adds a slot.", x, y, lw - 12, MUTED);
        }
        for (Clans.NpcView n : v.npcs) {
            int col = EntityClanNPC.COLOR[n.type];
            this.text(EntityClanNPC.TYPE_NAMES[n.type], x, y, col);
            this.text(this.fit(n.name, 60), x + this.fontRenderer.getStringWidth(EntityClanNPC.TYPE_NAMES[n.type]) + 5, y, LIGHT);
            if (n.dead) {
                this.text("back at dawn", x, y + 10, RED);
            } else {
                UiKit.bar(x, y + 11, 90, 5, n.hpMax <= 0 ? 1.0f : (float) n.hp / n.hpMax, 0xFF3C8C3C, 0xFF8CFF8C);
                this.text(n.hp + "/" + n.hpMax, x + 96, y + 9, MUTED);
            }
            String id = n.id;
            String who = EntityClanNPC.TYPE_NAMES[n.type] + " " + n.name;
            boolean tactical = n.type == EntityClanNPC.GUARD || n.type == EntityClanNPC.ARCHER || n.type == EntityClanNPC.HEALER;
            if (tactical && !n.dead) {
                int st = Math.max(0, Math.min(2, n.stance));
                int nextSt = (st + 1) % 3;
                String sLbl = EntityClanNPC.STANCE_TAG[st];
                if (this.btn(mx, my, cx + lw - 76, y + 2, 22, 16, sLbl, this.prompt == 0, () -> this.send(Clans.A_NPC_STANCE, nextSt, id))) {
                    this.tip = new ArrayList<>();
                    this.tip.add("\u00a76Stance: \u00a7e" + EntityClanNPC.STANCE_NAMES[st]);
                    this.tip.add("\u00a77Click to cycle: Follow [F] -> Guard [G] -> Aggressive [A]");
                }
            }
            if (this.btn(mx, my, cx + lw - 52, y + 2, 46, 16, "Dismiss", can && this.prompt == 0, () -> this.send(Clans.A_DISMISS, 0, id))) {
                this.tip = new ArrayList<>();
                this.tip.add("Send " + who + " away. The hiring fee is not paid back.");
            }
            y += 24;
        }
        int fy = cy + ch - 38;
        this.text("All:", x, fy + 3, MUTED);
        for (int sIdx = 0; sIdx < 3; ++sIdx) {
            final int st = sIdx;
            this.btn(mx, my, x + 22 + sIdx * 54, fy, 50, 13, EntityClanNPC.STANCE_NAMES[sIdx], this.prompt == 0,
                    () -> this.send(Clans.A_NPC_STANCE, st, "all"));
        }
        fy += 16;
        this.text("Wages: " + num(v.wages) + " coins a day", x, fy, TEXT);
        String days = v.wages <= 0 ? "" : (v.treasury / v.wages >= 99 ? "treasury covers 99+ days" : "treasury covers " + v.treasury / v.wages + " days");
        this.text(days, x, fy + 10, v.wages > 0 && v.treasury < v.wages * 2L ? RED : MUTED);

        int rx = cx + lw + 6, rw = cw - lw - 6;
        UiKit.inset(rx, cy, rw, ch, 0xEB14100B);
        this.text("Hire", rx + 6, cy + 5, GOLD);
        textR(v.shrine == 2 ? "fee \u00b7 a day" : "at your Base Core", rx + rw - 6, cy + 5, MUTED);
        boolean here = v.shrine == 2;
        boolean free = v.npcs.size() < v.npcSlots;
        int ry = cy + 19;
        for (int t = 0; t < EntityClanNPC.TYPES; ++t) {
            int fee = EntityClanNPC.HIRE[t];
            this.text(EntityClanNPC.TYPE_NAMES[t], rx + 6, ry + 4, EntityClanNPC.COLOR[t]);
            String price = fee + " \u00b7 " + EntityClanNPC.WAGE[t];
            this.text(price, rx + rw - 50 - this.fontRenderer.getStringWidth(price), ry + 4, v.treasury >= fee ? COIN : RED);
            final int tt = t;
            boolean ok = can && here && free && v.treasury >= fee && this.prompt == 0;
            this.btn(mx, my, rx + rw - 44, ry, 38, 16, "Hire", ok, () -> this.send(Clans.A_HIRE, tt, ""));
            if (UiKit.in(mx, my, rx + 2, ry, rw - 50, 16)) {
                this.tip = new ArrayList<>();
                this.tip.add("\u00a76" + EntityClanNPC.TYPE_NAMES[t]);
                this.tip.add(EntityClanNPC.TYPE_DESC[t]);
                this.tip.add("\u00a77Hire " + fee + " coins, then " + EntityClanNPC.WAGE[t] + " coins a day from the treasury.");
                this.tip.add("\u00a77Unpaid NPCs leave at dawn. Fallen NPCs come back at dawn.");
            }
            ry += 20;
        }
        if (!can) {
            this.text("Your rank can't hire.", rx + 6, cy + ch - 12, MUTED);
        } else if (!free) {
            this.text("No free slot.", rx + 6, cy + ch - 12, MUTED);
        }
    }

    // ------------------------------------------------------------------ Treasury

    private void drawTreasury(int mx, int my, int cx, int cy, int cw, int ch) {
        Clans.View v = this.cv;
        int lw = 150;
        UiKit.inset(cx, cy, lw, ch, 0xEB14100B);
        int x = cx + 8, y = cy + 6;
        this.text("Clan treasury", x, y, GOLD);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + 14, 0.0f);
        GlStateManager.scale(2.0f, 2.0f, 1.0f);
        this.fontRenderer.drawStringWithShadow(num(v.treasury), 0, 0, COIN);
        GlStateManager.popMatrix();
        this.para("Pays core upgrades, NPC hiring and wages.", x, y + 36, lw - 16, MUTED);
        y = cy + 70;
        this.text("Deposit", x, y, GOLD);
        int have = Coins.count(this.mc.player);
        int[] dep = {10, 100, 1000};
        for (int i = 0; i < dep.length; ++i) {
            final int n = dep[i];
            this.btn(mx, my, x + i * 45, y + 11, 42, 16, "+" + n, have >= n && this.prompt == 0, () -> this.send(Clans.A_DEPOSIT, n, ""));
        }
        y += 36;
        this.text("Withdraw", x, y, GOLD);
        boolean w = this.has(Clans.P_WITHDRAW);
        int[] wd = {100, 1000};
        for (int i = 0; i < wd.length; ++i) {
            final int n = wd[i];
            this.btn(mx, my, x + i * 45, y + 11, 42, 16, "-" + n, w && v.treasury >= n && this.prompt == 0, () -> this.send(Clans.A_WITHDRAW, n, ""));
        }
        if (!w) {
            this.para("Your rank can't withdraw.", x, y + 32, lw - 16, MUTED);
        }
        int rx = cx + lw + 6, rw = cw - lw - 6;
        UiKit.inset(rx, cy, rw, ch, 0xEB14100B);
        this.text("Recent", rx + 6, cy + 5, GOLD);
        int ly = cy + 18;
        if (v.log == null || v.log.isEmpty()) {
            this.text("Nothing yet.", rx + 6, ly, MUTED);
            return;
        }
        for (String[] l : v.log) {
            if (ly > cy + ch - 12) {
                break;
            }
            this.text(l[0], rx + 6, ly, MUTED);
            this.text(this.fit(l[1], rw - 110), rx + 50, ly, TEXT);
            if (!l[2].isEmpty()) {
                textR(l[2], rx + rw - 6, ly, l[2].startsWith("-") ? RED : GREEN);
            }
            ly += 11;
        }
    }

    // ------------------------------------------------------------------ Blessings (server-wide)

    private boolean canGive(int i) {
        return this.sel >= 0 && (long) this.st.left[this.sel] - this.gone() <= 0L
                && (Coins.count(this.mc.player) >= Math.min(AMOUNTS[i], this.st.goal[this.sel] - this.st.prog[this.sel]) || this.mc.player.capabilities.isCreativeMode);
    }

    private void drawBlessings(int mx, int my, int cx, int cy, int cw, int ch) {
        if (this.st == null) {
            return;
        }
        this.text("For every player on the server: a full bar turns a blessing on for 1 hour.", cx, cy + 2, MUTED);
        ItemStack[] icons = new ItemStack[]{new ItemStack(Items.EXPERIENCE_BOTTLE), new ItemStack(ModItems.SOUL_COIN), new ItemStack(Power.MANA_POTION)};
        long gone = this.gone();
        int cardW = 120, cardH = 116;
        for (int b = 0; b < 3; ++b) {
            if (this.st.left[b] > 0 && (long) this.st.left[b] - gone <= 0L && !this.refreshSent) {
                this.refreshSent = true;
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(4, 0, 0));
            }
            int x = cx + b * (cardW + 10);
            int y = cy + 16;
            boolean active = (long) this.st.left[b] - gone > 0L;
            boolean h = UiKit.in(mx, my, x, y, cardW, cardH);
            float hv = this.a.to("card" + b, h || b == this.sel ? 1.0f : 0.0f, 16.0f);
            UiKit.inset(x, y, cardW, cardH, 0xEB14100B);
            this.drawGradientRect(x + 1, y + 1, x + cardW - 1, y + 72, (active ? 80 : Math.round(32.0f + 40.0f * hv)) << 24 | COL[b], COL[b]);
            UiKit.rect(x + 1, y + 1, x + cardW - 1, y + 3, 0xFF000000 | COL[b]);
            float tm = this.a.time();
            float sp = active ? 0.8f : 0.2f + 0.4f * hv;
            UiKit.magicCircle(0, x + cardW / 2, y + 28, 26.0f + 2.0f * hv, tm * sp, (active ? 144 : 56 + Math.round(64.0f * hv)) << 24 | COL[b]);
            UiKit.magicCircle(1, x + cardW / 2, y + 28, 15.0f, -tm * sp * 1.6f, (active ? 112 : 36 + Math.round(48.0f * hv)) << 24 | COL[b]);
            GlStateManager.enableBlend();
            if (b == this.sel) {
                frameRect(x, y, cardW, cardH, 0xFFE0B040);
            } else if (h && !active) {
                frameRect(x, y, cardW, cardH, 0xFF6B5A36);
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + cardW / 2 - 16, y + 12 - Math.round(2.0f * hv), 0.0f);
            GlStateManager.scale(2.0f, 2.0f, 1.0f);
            UiKit.item(this.itemRender, icons[b], 0, 0);
            GlStateManager.popMatrix();
            String n = Econ.BLESSING[b];
            String d = Econ.BLESSING_DESC[b];
            this.text(n, x + cardW / 2 - this.fontRenderer.getStringWidth(n) / 2, y + 54, COL[b]);
            this.text(d, x + cardW / 2 - this.fontRenderer.getStringWidth(d) / 2, y + 66, TEXT);
            if (active) {
                long s = ((long) this.st.left[b] - gone) / 20L;
                String t = String.format("%d:%02d left", s / 60L, s % 60L);
                this.text(t, x + cardW / 2 - this.fontRenderer.getStringWidth(t) / 2, y + 94, GREEN);
            } else {
                UiKit.bar(x + 10, y + 96, cardW - 20, 7, (float) this.st.prog[b] / this.st.goal[b], 0xFF000000 | COL[b], 0xFF000000 | lighten(COL[b]));
            }
            final int bb = b;
            if (!active && b != this.sel) {
                this.hits.add(new Hit(x, y, cardW, cardH, () -> {
                    this.sel = bb;
                    UiKit.click();
                }));
            }
            if (h) {
                this.tip = new ArrayList<>();
                this.tip.add(n + ": " + d + " for everyone, 1 hour");
                this.tip.add(active ? "\u00a7aActive" : "\u00a77" + this.st.prog[b] + " / " + this.st.goal[b] + " coins");
                if (this.st.top[b] != null && !this.st.top[b].isEmpty()) {
                    this.tip.add("\u00a78Top: " + this.st.top[b]);
                }
            }
        }
        int by = cy + 142;
        for (int i = 0; i < AMOUNTS.length; ++i) {
            boolean can = this.canGive(i);
            final int amt = AMOUNTS[i];
            int bx = cx + i * 70;
            this.btn(mx, my, bx, by, 64, 18, "  +" + amt, can, () -> {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(3, this.sel, amt));
                UiKit.click();
            });
            int tw = this.fontRenderer.getStringWidth("  +" + amt);
            this.coinIcon(bx + (64 - tw) / 2 + 1, by + 5);
        }
        String foot = this.sel >= 0 ? "Donating to " + Econ.BLESSING[this.sel] : "Every blessing is active";
        this.text(foot, cx, by + 26, MUTED);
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
