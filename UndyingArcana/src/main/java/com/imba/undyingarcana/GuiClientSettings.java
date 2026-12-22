package com.imba.undyingarcana;

import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * In-Game Graphics, Performance & HUD Settings UI (UiKit dark-stone & antique-gold, HubNav tab).
 * Supports 1-click presets (Auto / Low / Medium / High / Ultra), live FPS & VFX ms monitor,
 * granular graphics/HUD toggles, bilingual EN/VI labels, and instant auto-save to client.json.
 */
@SideOnly(Side.CLIENT)
public class GuiClientSettings extends GuiScreen {
    private static final int W = 384;
    private static final int H = 232;
    /** Row pitch: seven rows between the headers and the footer. */
    private static final int ROW = 19;
    private static final String[] PRESETS = {"AUTO", "LOW", "MEDIUM", "HIGH", "ULTRA"};
    private static final String[] GATE_MODES_EN = {"Top-Left", "Bottom-Left", "Compact", "Hidden"};
    private static final String[] GATE_MODES_VI = {"G\u00f3c Tr\u00ean-Tr\u00e1i", "G\u00f3c D\u01b0\u1edbi-Tr\u00e1i", "G\u1ecdn", "\u1ea8n"};

    private final UiKit.Anim anim = new UiKit.Anim();
    private int x0, y0;
    private long savedFlashMs;

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = HubNav.panelY(this.height, H);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static String vfxLabel(boolean vi) {
        if (ClientSettings.preset == ClientSettings.PRESET_AUTO) {
            return (vi ? "T\u1ef1 \u0111\u1ed9ng (" : "Auto (") + Math.round(FxPerf.currentQuality() * 100.0f) + "%)";
        }
        return Math.round(ClientSettings.vfxQuality * 100.0f) + "%";
    }

    private static String shakeLabel(boolean vi) {
        if (ClientSettings.shakeScale <= 0.05f) return vi ? "T\u1eaft (0%)" : "Off (0%)";
        if (ClientSettings.shakeScale <= 0.60f) return vi ? "Nh\u1eb9 (50%)" : "Subtle (50%)";
        return vi ? "\u0110\u1ea7y \u0111\u1ee7 (100%)" : "Full (100%)";
    }

    private static String onOff(boolean v, boolean vi) {
        if (vi) return v ? "B\u1eacT" : "T\u1eaeT";
        return v ? "ON" : "OFF";
    }

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        this.drawDefaultBackground();
        float k = this.fitScale();
        UiKit.beginFit(this, k);
        try {
            this.drawFitted(UiKit.fitX(this, k, rawX), UiKit.fitY(this, k, rawY), pt);
        } finally {
            UiKit.endOpen();
        }
    }

    private float fitScale() {
        return UiKit.fit(this, W, H + HubNav.HEIGHT + HubNav.GAP);
    }

    private void drawFitted(int mx, int my, float pt) {
        boolean vi = ClientSettings.isVi();

        // Top Character Hub navigation ribbon
        HubNav.draw(this.fontRenderer, this.anim, HubNav.CONFIG, this.x0, this.y0, W, mx, my);

        UiKit.beginOpen(this.anim, this.x0 + W / 2, this.y0 + H / 2);
        UiKit.panel(this.x0, this.y0, W, H);

        // Header + live FPS / VFX cost pill
        String title = vi ? "\u2699 \u0110\u1ed3 H\u1ecda, Hi\u1ec7u N\u0103ng & HUD" : "\u2699 Graphics, Performance & HUD";
        this.fontRenderer.drawStringWithShadow(title, this.x0 + 12, this.y0 + 10, UiKit.GOLD_TEXT);

        double fps = FxPerf.currentFps();
        double fxMs = FxPerf.currentFxMs();
        int fpsCol = fps >= 50.0 ? 0xFF7CE88C : (fps >= 35.0 ? 0xFFFFD054 : 0xFFFF7070);
        String stat = String.format("%.0f FPS  \u00b7  VFX %.2f ms", fps, fxMs);
        int sw = this.fontRenderer.getStringWidth(stat);
        int sx = this.x0 + W - 14 - sw;
        UiKit.rect(sx - 5, this.y0 + 8, this.x0 + W - 10, this.y0 + 20, 0xCC121014);
        UiKit.rect(sx - 5, this.y0 + 8, this.x0 + W - 10, this.y0 + 9, UiKit.GOLD_DARK);
        this.fontRenderer.drawStringWithShadow(stat, sx, this.y0 + 10, fpsCol);

        // Preset strip (AUTO / LOW / MEDIUM / HIGH / ULTRA)
        int py = this.y0 + 26;
        int pw = (W - 24 - 16) / 5;
        for (int i = 0; i < 5; ++i) {
            int bx = this.x0 + 12 + i * (pw + 4);
            boolean active = ClientSettings.preset == i;
            boolean hov = UiKit.in(mx, my, bx, py, pw, 18);
            int bg = active ? 0xFF3A2D18 : (hov ? UiKit.CARD_HI : UiKit.CARD);
            int edge = active ? 0xFFF4D070 : (hov ? UiKit.GOLD_EDGE : 0xFF443B32);
            UiKit.rect(bx, py, bx + pw, py + 18, bg);
            UiKit.rect(bx, py, bx + pw, py + 1, edge);
            UiKit.rect(bx, py + 17, bx + pw, py + 18, edge);
            UiKit.rect(bx, py, bx + 1, py + 18, edge);
            UiKit.rect(bx + pw - 1, py, bx + pw, py + 18, edge);
            String lbl = active ? "\u00a7l" + PRESETS[i] : PRESETS[i];
            int lw = this.fontRenderer.getStringWidth(lbl);
            this.fontRenderer.drawStringWithShadow(lbl, bx + (pw - lw) / 2, py + 5, active ? UiKit.GOLD_TEXT : 0xFFC8C0B4);
        }

        // Divider hairline
        UiKit.rect(this.x0 + 12, this.y0 + 49, this.x0 + W - 12, this.y0 + 50, UiKit.GOLD_DARK);

        // Column headers
        int colW = 174;
        int leftX = this.x0 + 12;
        int rightX = this.x0 + 12 + colW + 12;
        int headY = this.y0 + 55;
        this.fontRenderer.drawStringWithShadow(vi ? "\u0110\u1ed2 H\u1eccA & HI\u1ec6U \u1ee8NG (VFX)" : "GRAPHICS & VISUAL FX", leftX + 2, headY, UiKit.GOLD);
        this.fontRenderer.drawStringWithShadow(vi ? "GIAO DI\u1ec6N HUD & HI\u1ec6U N\u0102NG" : "HUD & DIAGNOSTICS", rightX + 2, headY, UiKit.GOLD);

        // Left column (7 rows)
        int startY = this.y0 + 68;
        drawRow(leftX, startY + 0 * ROW, colW, vi ? "M\u1eadt \u0111\u1ed9 VFX" : "VFX Density", vfxLabel(vi), true, mx, my);
        drawRow(leftX, startY + 1 * ROW, colW, vi ? "Rung Camera" : "Camera Shake", shakeLabel(vi), ClientSettings.shakeScale > 0.05f, mx, my);
        drawRow(leftX, startY + 2 * ROW, colW, vi ? "H\u00e0o quang Boss P2" : "Boss Phase II Aura", onOff(ClientSettings.bossPhaseAura, vi), ClientSettings.bossPhaseAura, mx, my);
        drawRow(leftX, startY + 3 * ROW, colW, vi ? "S\u1ed1 s\u00e1t th\u01b0\u01a1ng 3D" : "Damage Numbers", onOff(ClientSettings.damageNumbers, vi), ClientSettings.damageNumbers, mx, my);
        drawRow(leftX, startY + 4 * ROW, colW, vi ? "H\u1ea1t m\u00f4i tr\u01b0\u1eddng Gate" : "Dungeon Particles", onOff(ClientSettings.dungeonParticles, vi), ClientSettings.dungeonParticles, mx, my);
        drawRow(leftX, startY + 5 * ROW, colW, vi ? "\u00c2m thanh n\u1ec1n Gate" : "Dungeon Ambient SFX", onOff(ClientSettings.dungeonAmbientSfx, vi), ClientSettings.dungeonAmbientSfx, mx, my);
        drawRow(leftX, startY + 6 * ROW, colW, vi ? "Nh\u1ea1c chi\u1ebfn \u0111\u1ea5u" : "Battle Music", onOff(ClientSettings.modMusic, vi), ClientSettings.modMusic, mx, my);

        // Right column (7 rows)
        String gm = (vi ? GATE_MODES_VI : GATE_MODES_EN)[Math.max(0, Math.min(3, ClientSettings.gateHudMode))];
        drawRow(rightX, startY + 0 * ROW, colW, vi ? "Thanh Mana & Stamina" : "Power & Stamina HUD", onOff(ClientSettings.showPowerHud, vi), ClientSettings.showPowerHud, mx, my);
        drawRow(rightX, startY + 1 * ROW, colW, vi ? "Thanh Skill V\u0169 Kh\u00ed" : "Weapon Skill Bar", onOff(ClientSettings.showSkillHud, vi), ClientSettings.showSkillHud, mx, my);
        drawRow(rightX, startY + 2 * ROW, colW, vi ? "Thanh \u0110\u1ed3ng Minh" : "Ally & Party HUD", onOff(ClientSettings.showAllyHud, vi), ClientSettings.showAllyHud, mx, my);
        drawRow(rightX, startY + 3 * ROW, colW, vi ? "B\u1ea3n \u0111\u1ed3 Gate HUD" : "Gate Map HUD", gm, ClientSettings.gateHudMode != 3, mx, my);
        drawRow(rightX, startY + 4 * ROW, colW, vi ? "B\u1ea3ng H\u01b0\u1edbng D\u1eabn Nhanh" : "Quick-Start Card", onOff(ClientSettings.showQuickGuide, vi), ClientSettings.showQuickGuide, mx, my);
        drawRow(rightX, startY + 5 * ROW, colW, vi ? "Th\u00f4ng s\u1ed1 VFX (F3)" : "Live VFX Profiler", onOff(ClientSettings.showFxStats, vi), ClientSettings.showFxStats, mx, my);
        drawRow(rightX, startY + 6 * ROW, colW, vi ? "V\u1ecb tr\u00ed Boss" : "Boss Locations", onOff(ClientSettings.showBossHud, vi), ClientSettings.showBossHud, mx, my);

        // Footer: Reset button + auto-save indicator
        int fy = this.y0 + H - 24;
        UiKit.rect(this.x0 + 12, fy - 4, this.x0 + W - 12, fy - 3, UiKit.GOLD_DARK);
        int rw = 104;
        boolean rHov = UiKit.in(mx, my, this.x0 + 12, fy, rw, 16);
        UiKit.rect(this.x0 + 12, fy, this.x0 + 12 + rw, fy + 16, rHov ? 0xFF4A2A24 : 0xCC281A18);
        UiKit.rect(this.x0 + 12, fy, this.x0 + 12 + rw, fy + 1, 0xFF8C5248);
        UiKit.rect(this.x0 + 12, fy + 15, this.x0 + 12 + rw, fy + 16, 0xFF8C5248);
        String rLbl = vi ? "\u0110\u1eb7t l\u1ea1i m\u1eb7c \u0111\u1ecbnh" : "Reset Defaults";
        this.fontRenderer.drawStringWithShadow(rLbl, this.x0 + 12 + (rw - this.fontRenderer.getStringWidth(rLbl)) / 2, fy + 4, 0xFFEAC8C0);

        boolean recent = System.currentTimeMillis() - this.savedFlashMs < 1800L;
        String note = recent
                ? (vi ? "\u2714 \u0110\u00e3 l\u01b0u v\u00e0o config/undyingarcana/client.json" : "\u2714 Saved to config/undyingarcana/client.json")
                : (vi ? "T\u1ef1 \u0111\u1ed9ng l\u01b0u \u00b7 Nh\u1ea5n ESC \u0111\u1ec3 \u0111\u00f3ng" : "Auto-saves instantly \u00b7 Press ESC to close");
        int nw = this.fontRenderer.getStringWidth(note);
        this.fontRenderer.drawString(note, this.x0 + W - 12 - nw, fy + 4, recent ? 0xFF80F094 : UiKit.MUTED);

        UiKit.endOpen();
        super.drawScreen(mx, my, pt);
    }

    private void drawRow(int x, int y, int w, String label, String value, boolean on, int mx, int my) {
        boolean hov = UiKit.in(mx, my, x, y, w, 18);
        UiKit.rect(x, y, x + w, y + 18, hov ? UiKit.CARD_HI : UiKit.CARD);
        int border = hov ? UiKit.GOLD_EDGE : 0xFF38312A;
        UiKit.rect(x, y, x + w, y + 1, border);
        UiKit.rect(x, y + 17, x + w, y + 18, border);
        UiKit.rect(x, y, x + 1, y + 18, border);
        UiKit.rect(x + w - 1, y, x + w, y + 18, border);

        this.fontRenderer.drawString(label, x + 6, y + 6, 0xFFE6DEC8);

        int pw = Math.max(38, this.fontRenderer.getStringWidth(value) + 10);
        int px = x + w - pw - 4;
        int py = y + 3;
        int pbg = on ? 0xCC1E3A26 : 0xCC3A1E22;
        int pedge = on ? 0xFF5EC472 : 0xFF9C4E56;
        int pcol = on ? 0xFFA4F6B4 : 0xFFF09EA4;
        UiKit.rect(px, py, px + pw, py + 13, pbg);
        UiKit.rect(px, py, px + pw, py + 1, pedge);
        UiKit.rect(px, py + 12, px + pw, py + 13, pedge);
        this.fontRenderer.drawStringWithShadow(value, px + (pw - this.fontRenderer.getStringWidth(value)) / 2, py + 3, pcol);
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int btn) throws IOException {
        int mx = UiKit.fitX(this, this.fitScale(), rawX);
        int my = UiKit.fitY(this, this.fitScale(), rawY);
        super.mouseClicked(mx, my, btn);
        if (btn != 0) return;
        if (HubNav.click(this.mc, this, HubNav.CONFIG, this.x0, this.y0, W, mx, my)) {
            return;
        }
        // Preset bar
        int py = this.y0 + 26;
        int pw = (W - 24 - 16) / 5;
        for (int i = 0; i < 5; ++i) {
            int bx = this.x0 + 12 + i * (pw + 4);
            if (UiKit.in(mx, my, bx, py, pw, 18)) {
                UiKit.click();
                ClientSettings.applyPreset(i);
                this.savedFlashMs = System.currentTimeMillis();
                return;
            }
        }
        // Columns
        int colW = 174;
        int leftX = this.x0 + 12;
        int rightX = this.x0 + 12 + colW + 12;
        int startY = this.y0 + 68;
        for (int r = 0; r < 7; ++r) {
            int ry = startY + r * ROW;
            if (UiKit.in(mx, my, leftX, ry, colW, 18)) {
                UiKit.click();
                toggleLeft(r);
                ClientSettings.save();
                this.savedFlashMs = System.currentTimeMillis();
                return;
            }
            if (UiKit.in(mx, my, rightX, ry, colW, 18)) {
                UiKit.click();
                toggleRight(r);
                ClientSettings.save();
                this.savedFlashMs = System.currentTimeMillis();
                return;
            }
        }
        // Reset Defaults
        int fy = this.y0 + H - 24;
        if (UiKit.in(mx, my, this.x0 + 12, fy, 104, 16)) {
            UiKit.click();
            ClientSettings.resetDefaults();
            this.savedFlashMs = System.currentTimeMillis();
        }
    }

    private static void toggleLeft(int row) {
        switch (row) {
            case 0: // Cycle Auto -> 35% -> 65% -> 90% -> 100%
                if (ClientSettings.preset == ClientSettings.PRESET_AUTO) {
                    ClientSettings.preset = ClientSettings.PRESET_LOW;
                    ClientSettings.vfxQuality = 0.35f;
                } else if (ClientSettings.vfxQuality < 0.50f) {
                    ClientSettings.preset = ClientSettings.PRESET_MEDIUM;
                    ClientSettings.vfxQuality = 0.65f;
                } else if (ClientSettings.vfxQuality < 0.80f) {
                    ClientSettings.preset = ClientSettings.PRESET_HIGH;
                    ClientSettings.vfxQuality = 0.90f;
                } else if (ClientSettings.vfxQuality < 0.96f) {
                    ClientSettings.preset = ClientSettings.PRESET_ULTRA;
                    ClientSettings.vfxQuality = 1.00f;
                } else {
                    ClientSettings.preset = ClientSettings.PRESET_AUTO;
                    ClientSettings.vfxQuality = 1.00f;
                }
                break;
            case 1: // Cycle Off -> Subtle 50% -> Full 100%
                if (ClientSettings.shakeScale <= 0.05f) ClientSettings.shakeScale = 0.50f;
                else if (ClientSettings.shakeScale <= 0.60f) ClientSettings.shakeScale = 1.00f;
                else ClientSettings.shakeScale = 0.0f;
                break;
            case 2:
                ClientSettings.bossPhaseAura = !ClientSettings.bossPhaseAura;
                break;
            case 3:
                ClientSettings.damageNumbers = !ClientSettings.damageNumbers;
                break;
            case 4:
                ClientSettings.dungeonParticles = !ClientSettings.dungeonParticles;
                break;
            case 5:
                ClientSettings.dungeonAmbientSfx = !ClientSettings.dungeonAmbientSfx;
                break;
            case 6:
                ClientSettings.modMusic = !ClientSettings.modMusic;
                break;
            default:
                break;
        }
    }

    private static void toggleRight(int row) {
        switch (row) {
            case 0:
                ClientSettings.showPowerHud = !ClientSettings.showPowerHud;
                break;
            case 1:
                ClientSettings.showSkillHud = !ClientSettings.showSkillHud;
                break;
            case 2:
                ClientSettings.showAllyHud = !ClientSettings.showAllyHud;
                break;
            case 3:
                ClientSettings.gateHudMode = (ClientSettings.gateHudMode + 1) % 4;
                break;
            case 4:
                ClientSettings.showQuickGuide = !ClientSettings.showQuickGuide;
                break;
            case 5:
                ClientSettings.showFxStats = !ClientSettings.showFxStats;
                break;
            case 6:
                ClientSettings.showBossHud = !ClientSettings.showBossHud;
                break;
            default:
                break;
        }
    }
}
