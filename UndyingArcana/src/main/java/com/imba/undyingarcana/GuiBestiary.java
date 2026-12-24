package com.imba.undyingarcana;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 12-Boss Bestiary (UiKit 2-pane layout on the shared Character Hub).
 * Displays all 11 regional/endgame bosses + Zombie Warlord, kill counts,
 * summoning biome/recipe, combat tactics, and hoverable drop icons.
 */
@SideOnly(Side.CLIENT)
public class GuiBestiary extends GuiScreen {
    private static final int W = 432;
    private static final int H = 258;
    /** The boss list must end inside the panel however many bosses there are. */
    private static final int ROW = Math.min(17, (H - 50) / BossBestiary.ALL.size());
    private static final int LEFT_W = 166;
    private static final Map<String, Integer> KILLS = new HashMap<String, Integer>();
    private static String boundEchoId = "";

    private final UiKit.Anim a = new UiKit.Anim();
    private int x0;
    private int y0;
    private int sel = 0;
    /** The box in the middle tells what the boss once was instead of where to find it. */
    private boolean memory;

    public static void receive(String json) {
        KILLS.clear();
        boundEchoId = "";
        if (json == null || json.isEmpty()) return;
        try {
            JsonObject o = new JsonParser().parse(json).getAsJsonObject();
            for (Map.Entry<String, JsonElement> en : o.entrySet()) {
                if ("_bound".equals(en.getKey())) {
                    boundEchoId = en.getValue().getAsString();
                } else {
                    KILLS.put(en.getKey(), en.getValue().getAsInt());
                }
            }
        } catch (RuntimeException ignored) {
        }
    }

    public static String boundEcho() {
        return boundEchoId == null ? "" : boundEchoId;
    }

    public static int kills(String id) {
        Integer v = KILLS.get(id);
        return v == null ? 0 : v;
    }

    public static int totalKills() {
        int sum = 0;
        for (Integer v : KILLS.values()) {
            if (v != null && v > 0) sum += v;
        }
        return sum;
    }

    private static int uniqueSlain() {
        int n = 0;
        for (BossBestiary.Entry e : BossBestiary.ALL) {
            if (kills(e.id) > 0) n++;
        }
        return n;
    }

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = HubNav.panelY(this.height, H);
        SkillNet.NET.sendToServer(new SkillNet.MsgAct(39, 0, ""));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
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

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (code == 1 || GuiStats.keyCode() == code) {
            this.mc.displayGuiScreen(null);
            return;
        }
        if (code == 200) { // Up
            this.sel = (this.sel + BossBestiary.ALL.size() - 1) % BossBestiary.ALL.size();
            UiKit.click();
            return;
        }
        if (code == 208) { // Down
            this.sel = (this.sel + 1) % BossBestiary.ALL.size();
            UiKit.click();
            return;
        }
        super.keyTyped(c, code);
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = unscaleX(rawX);
        int my = unscaleY(rawY);
        super.mouseClicked(mx, my, button);
        if (button != 0) return;
        if (HubNav.click(this.mc, this, HubNav.BESTIARY, this.x0, this.y0, W, mx, my)) {
            return;
        }
        int listX = this.x0 + 10;
        int listY = this.y0 + 44;
        for (int i = 0; i < BossBestiary.ALL.size(); ++i) {
            int ry = listY + i * ROW;
            if (UiKit.in(mx, my, listX, ry, LEFT_W - 8, ROW - 1)) {
                UiKit.click();
                this.sel = i;
                return;
            }
        }
        BossBestiary.Entry m = BossBestiary.ALL.get(Math.max(0, Math.min(this.sel, BossBestiary.ALL.size() - 1)));
        if (this.hasMemory(m.id) && UiKit.in(mx, my, this.x0 + W - 88, this.y0 + 88, 74, 13)) {
            UiKit.click();
            this.memory = !this.memory;
            return;
        }
        // [BIND ECHO] button in Hero Banner
        BossBestiary.Entry b = BossBestiary.ALL.get(Math.max(0, Math.min(this.sel, BossBestiary.ALL.size() - 1)));
        int rx = this.x0 + LEFT_W + 10;
        int rw = W - LEFT_W - 20;
        int ry = this.y0 + 27;
        boolean canBind = kills(b.id) > 0 || (this.mc.player != null && this.mc.player.capabilities.isCreativeMode);
        if (canBind && !b.id.equals(boundEchoId) && UiKit.in(mx, my, rx + rw - 72, ry + 37, 66, 15)) {
            UiKit.click();
            boundEchoId = b.id;
            SkillNet.NET.sendToServer(new SkillNet.MsgEchoAct(b.id));
        }
    }

    /** What the boss was once; open to those who beat it. */
    private boolean hasMemory(String id) {
        return kills(id) > 0 && StoryClient.state.on && StoryClient.state.mode != Story.OFF && Story.VOICED.contains(id);
    }

    private static int elHex(int fxEl) {
        switch (Fx.primary(fxEl)) {
            case Fx.FIRE: return 0xFFFF7A3A;
            case Fx.ICE: return 0xFF72E0FF;
            case Fx.LIGHTNING_E: return 0xFFFFEE58;
            case Fx.POISON: return 0xFF68DF52;
            case Fx.NECRO: return 0xFF6CD08A;
            case Fx.ARCANE: return 0xFFC07EFF;
            case Fx.SHADOW: return 0xFF9662E4;
            case Fx.HOLY: return 0xFFFFEA8A;
            case Fx.WIND: return 0xFF88EED8;
            case Fx.EARTH: return 0xFFD4A25E;
            default: return 0xFFE64854;
        }
    }

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        this.a.frame();
        int mx = unscaleX(rawX);
        int my = unscaleY(rawY);
        float sc = this.fitScale();

        this.drawGradientRect(0, 0, this.width, this.height, 0xA008070B, 0xC008070B);
        GlStateManager.pushMatrix();
        if (sc < 0.999f) {
            GlStateManager.translate(this.width / 2.0f, this.height / 2.0f, 0.0f);
            GlStateManager.scale(sc, sc, 1.0f);
            GlStateManager.translate(-this.width / 2.0f, -this.height / 2.0f, 0.0f);
        }
        UiKit.beginOpen(this.a, this.x0 + W / 2, this.y0 + H / 2);

        // Unified Hub Tab Strip
        HubNav.draw(this.fontRenderer, this.a, HubNav.BESTIARY, this.x0, this.y0, W, mx, my);

        // Main UiKit Panel
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "BOSS BESTIARY");

        int slain = uniqueSlain();
        String progTxt = "\u00a7e" + slain + "\u00a77 / " + BossBestiary.ALL.size() + " Bosses Slain";
        this.fontRenderer.drawStringWithShadow(progTxt, this.x0 + W - this.fontRenderer.getStringWidth(progTxt) - 12, this.y0 + 9, 0xFFFFFF);

        // Left Pane: Progress bar + 12 Boss Rows
        int lx = this.x0 + 10;
        int ly = this.y0 + 27;
        UiKit.bar(lx, ly, LEFT_W - 8, 6, (float) slain / (float) BossBestiary.ALL.size(), 0xFFD6A034, 0xFFFFE688);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "\u00a78", "Select a boss to inspect", LEFT_W - 8), lx, ly + 8, 0xFFFFFF);

        int listY = this.y0 + 44;
        for (int i = 0; i < BossBestiary.ALL.size(); ++i) {
            BossBestiary.Entry e = BossBestiary.ALL.get(i);
            int ry = listY + i * ROW;
            int kc = kills(e.id);
            boolean active = i == this.sel;
            boolean hov = UiKit.in(mx, my, lx, ry, LEFT_W - 8, ROW - 1);
            int bg = active ? 0xFF33291A : (hov ? 0xFF262018 : 0xFF171411);
            UiKit.inset(lx, ry, LEFT_W - 8, ROW - 1, bg);
            if (active) {
                UiKit.rect(lx + 1, ry + 1, lx + 3, ry + ROW - 2, elHex(e.element));
            }
            // Small elemental dot
            UiKit.rect(lx + 6, ry + 5, lx + 11, ry + 10, kc > 0 ? elHex(e.element) : 0xFF555048);
            String nameCol = active ? "\u00a7e" : (kc > 0 ? "\u00a7f" : "\u00a77");
            String kBadge = kc > 0 ? "\u00a7a\u00d7" + kc : "\u00a78\u2014";
            int kw = this.fontRenderer.getStringWidth(kBadge);
            String fitName = UiKit.fit(this.fontRenderer, nameCol, e.name, LEFT_W - 28 - kw);
            this.fontRenderer.drawStringWithShadow(fitName, lx + 15, ry + 4, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow(kBadge, lx + LEFT_W - 12 - kw, ry + 4, 0xFFFFFF);
        }

        // Right Pane: Detailed Boss Dossier
        BossBestiary.Entry b = BossBestiary.ALL.get(Math.max(0, Math.min(this.sel, BossBestiary.ALL.size() - 1)));
        int rx = this.x0 + LEFT_W + 10;
        int rw = W - LEFT_W - 20;
        int ry = this.y0 + 27;
        int kc = kills(b.id);
        int accent = elHex(b.element);

        // Hero Banner
        UiKit.inset(rx, ry, rw, 54, 0xFF191512);
        UiKit.rect(rx + 1, ry + 1, rx + rw - 1, ry + 2, accent);
        float rot = (float) (System.currentTimeMillis() % 20000L) / 20000.0f * (float) (Math.PI * 2.0);
        UiKit.magicCircle(0, rx + 26, ry + 27, 21.0f, rot, (0x55 << 24) | (accent & 0xFFFFFF));
        ItemStack sigilStack = BossBestiary.stackOf(b.sigilId, 1);
        UiKit.item(this.itemRender, sigilStack, rx + 18, ry + 19);

        this.fontRenderer.drawStringWithShadow("\u00a7l" + b.name, rx + 52, ry + 7, UiKit.GOLD_TEXT);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "\u00a77", b.title, rw - 58), rx + 52, ry + 18, 0xFFFFFF);
        String statsLine = "\u00a7cHP " + b.baseHp + "+  \u00a76ATK " + b.baseDmg + "  \u00a7b" + b.elementName;
        this.fontRenderer.drawStringWithShadow(statsLine, rx + 52, ry + 29, 0xFFFFFF);

        // Echo Tier indicator + [BIND ECHO] button on Hero Banner right corner
        boolean creative = this.mc.player != null && this.mc.player.capabilities.isCreativeMode;
        int echoTier = kc > 0 ? BossEchoes.tierForKills(kc) : (creative ? 3 : 0);
        // short: the button stands to the right of it
        String statusLine = "\u00a76" + b.tier + " \u00a78\u00b7 " + (kc > 0 ? "\u00a7a\u2714 \u00d7" + kc : echoTier > 0 ? "\u25cb" : "\u25cb Not yet defeated");
        this.fontRenderer.drawStringWithShadow(statusLine, rx + 52, ry + 41, 0xFFFFFF);
        if (echoTier > 0) {
            boolean isBound = b.id.equals(boundEchoId);
            String etTxt = "\u00a7bEcho Tier " + BossEchoes.TIER_ROMAN[echoTier - 1];
            this.fontRenderer.drawStringWithShadow(etTxt, rx + rw - 6 - this.fontRenderer.getStringWidth(etTxt), ry + 7, 0xFFFFFF);
            int bx = rx + rw - 72;
            int by = ry + 37;
            boolean bh = !isBound && UiKit.in(mx, my, bx, by, 66, 15);
            UiKit.button(this.fontRenderer, bx, by, 66, 15,
                    isBound ? "\u2726 BOUND" : "BIND ECHO", !isBound,
                    this.a.to("bind", bh ? 1.0f : 0.0f, 18.0f), isBound ? 0x62D898 : 0x5CE0FF);
        }

        // Summoning Box
        int sy = ry + 59;
        UiKit.inset(rx, sy, rw, 56, 0xFF161310);
        boolean mem = this.hasMemory(b.id), past = mem && this.memory;
        this.fontRenderer.drawStringWithShadow(past ? "\u00a76" + I18n.format(StoryClient.K + "memory") : "\u00a76SUMMONING & LOCATION", rx + 6, sy + 5, 0xFFFFFF);
        if (mem) {
            boolean mh = UiKit.in(mx, my, rx + rw - 78, sy + 2, 74, 13);
            UiKit.button(this.fontRenderer, rx + rw - 78, sy + 2, 74, 13, I18n.format(StoryClient.K + (past ? "back" : "memory")), true, this.a.to("memory", mh ? 1.0f : 0.0f, 18.0f), 0xE8B85C);
        }
        List<String> whereLines = past ? this.fontRenderer.listFormattedStringToWidth(I18n.format(StoryClient.K + b.id + ".memory"), rw - 12) : this.fontRenderer.listFormattedStringToWidth(b.summonWhere, rw - 12);
        int ty = sy + 16;
        for (int i = 0; i < Math.min(past ? 4 : 2, whereLines.size()); ++i) {
            this.fontRenderer.drawStringWithShadow(whereLines.get(i), rx + 6, ty, 0xD8D0C0);
            ty += 10;
        }
        String recFit = UiKit.fit(this.fontRenderer, "\u00a7eSigil: \u00a77", b.summonRecipe, rw - 12);
        if (!past) {
            this.fontRenderer.drawStringWithShadow(recFit, rx + 6, sy + 42, 0xFFFFFF);
        }

        // Combat Intel Box
        int cy = sy + 61;
        UiKit.inset(rx, cy, rw, 52, 0xFF161310);
        this.fontRenderer.drawStringWithShadow("\u00a76COMBAT INTEL", rx + 6, cy + 5, 0xFFFFFF);
        List<String> t1 = this.fontRenderer.listFormattedStringToWidth("\u2022 " + b.tip1, rw - 12);
        int ity = cy + 16;
        for (int i = 0; i < Math.min(2, t1.size()); ++i) {
            this.fontRenderer.drawStringWithShadow(t1.get(i), rx + 6, ity, 0xC8C4B4);
            ity += 9;
        }
        List<String> t2 = this.fontRenderer.listFormattedStringToWidth("\u2022 " + b.tip2, rw - 12);
        for (int i = 0; i < Math.min(2, t2.size()) && ity < cy + 44; ++i) {
            this.fontRenderer.drawStringWithShadow(t2.get(i), rx + 6, ity, 0xB8C8D8);
            ity += 9;
        }

        // Drops Strip
        int dy = cy + 57;
        UiKit.inset(rx, dy, rw, 44, 0xFF161310);
        this.fontRenderer.drawStringWithShadow("\u00a76NOTABLE DROPS \u00a78(hover for details)", rx + 6, dy + 5, 0xFFFFFF);
        ItemStack hoverStack = ItemStack.EMPTY;
        int slotX = rx + 8;
        int slotY = dy + 19;
        for (int i = 0; i < b.drops.length; ++i) {
            ItemStack ds = BossBestiary.stackOf(b.drops[i], 1);
            boolean sh = UiKit.in(mx, my, slotX, slotY, 20, 20);
            UiKit.inset(slotX, slotY, 20, 20, sh ? 0xFF332B1C : 0xFF1F1B16);
            UiKit.item(this.itemRender, ds, slotX + 2, slotY + 2);
            if (sh) {
                hoverStack = ds;
            }
            slotX += 24;
        }
        // Also hoverable sigil icon in hero banner
        if (UiKit.in(mx, my, rx + 16, ry + 17, 20, 20) && !b.sigilId.isEmpty()) {
            hoverStack = sigilStack;
        }

        UiKit.endOpen();
        GlStateManager.popMatrix();

        super.drawScreen(rawX, rawY, pt);
        if (!hoverStack.isEmpty()) {
            this.renderToolTip(hoverStack, rawX, rawY);
        }
    }
}
