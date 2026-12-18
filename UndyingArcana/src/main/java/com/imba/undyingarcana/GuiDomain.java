package com.imba.undyingarcana;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Domain Sanctuary UI (v2):
 * Clean UiKit editorial layout matching Quest Journal v3:
 * - Top 10-Realm Icon Ribbon (real weapon icons, locked dim state, tier status dots)
 * - Left Hero Stage: live rotating 3D .uam monument preview + 4 slim stat bars
 * - Right Editorial Stage: World Physics callout (ElementalWorld), 3 unified Innate Authority bullets,
 *   I -- II -- III Breakthrough tier track (upgraded at Relic Altar), and single Equip button.
 */
@SideOnly(Side.CLIENT)
public class GuiDomain extends GuiScreen {
    private static final int W = 432;
    private static final int H = 268;
    private static final int RIBBON_W = 36;
    private static final int RIBBON_H = 28;
    private static final int RIBBON_GAP = 4;

    private static ItemStack[] ICON_CACHE;

    private final UiKit.Anim a = new UiKit.Anim();
    private int x0;
    private int y0;
    private int selRealm = -1;
    private boolean initializedSel;

    public GuiDomain() {
    }

    private static ItemStack realmIcon(int rm) {
        if (ICON_CACHE == null) {
            ICON_CACHE = new ItemStack[DomainCatalog.COUNT];
            for (int i = 0; i < DomainCatalog.COUNT; ++i) {
                Item it = Item.getByNameOrId(DomainCatalog.REALM_ICON_ITEM[i]);
                ICON_CACHE[i] = it != null ? new ItemStack(it) : new ItemStack(Items.NETHER_STAR);
            }
        }
        return ICON_CACHE[Math.max(0, Math.min(DomainCatalog.COUNT - 1, rm))];
    }

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = HubNav.panelY(this.height, H);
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

    private float fitScale() {
        return UiKit.fit(this, W, H + HubNav.HEIGHT + HubNav.GAP);
    }

    private int unscaleX(int mx) {
        return Math.round(this.width / 2.0f + (mx - this.width / 2.0f) / this.fitScale());
    }

    private int unscaleY(int my) {
        return Math.round(this.height / 2.0f + (my - this.height / 2.0f) / this.fitScale());
    }

    private int ribbonStartX() {
        int total = DomainCatalog.COUNT * RIBBON_W + (DomainCatalog.COUNT - 1) * RIBBON_GAP;
        return this.x0 + (W - total) / 2;
    }

    private int ribbonX(int rm) {
        return ribbonStartX() + rm * (RIBBON_W + RIBBON_GAP);
    }

    private int ribbonY() {
        return this.y0 + 30;
    }

    private int tierOf(NBTTagCompound d, int rm) {
        int[] tiers = d.getIntArray("tiers");
        if (tiers != null && rm >= 0 && rm < tiers.length) {
            return Math.max(1, Math.min(3, tiers[rm]));
        }
        return 1;
    }

    private int currentPreviewRealm(NBTTagCompound d) {
        int chosen = d.hasKey("realm") ? d.getInteger("realm") : -1;
        int auto = Math.max(0, Math.min(DomainCatalog.COUNT - 1, d.getInteger("autoRealm")));
        if (!this.initializedSel && d.hasKey("slots")) {
            this.selRealm = chosen >= 0 ? chosen : auto;
            this.initializedSel = true;
        }
        if (this.selRealm < 0 || this.selRealm >= DomainCatalog.COUNT) {
            return chosen >= 0 ? chosen : auto;
        }
        return this.selRealm;
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (code == 1 || GuiStats.keyCode() == code) {
            this.mc.displayGuiScreen(code == 1 ? null : new GuiStats());
            return;
        }
        if (code == 203) { // Left arrow
            this.selRealm = (Math.max(0, this.selRealm) + DomainCatalog.COUNT - 1) % DomainCatalog.COUNT;
            this.initializedSel = true;
            UiKit.click();
            return;
        }
        if (code == 205) { // Right arrow
            this.selRealm = (Math.max(0, this.selRealm) + 1) % DomainCatalog.COUNT;
            this.initializedSel = true;
            UiKit.click();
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
        if (HubNav.click(this.mc, this, HubNav.DOMAIN, this.x0, this.y0, W, mx, my)) {
            return;
        }
        NBTTagCompound d = GuiDomain.d();
        if (!d.hasKey("slots")) {
            return;
        }
        boolean unlocked = d.getBoolean("unlocked");
        int slots = d.getInteger("slots");
        int chosen = d.hasKey("realm") ? d.getInteger("realm") : -1;
        int mask = d.getInteger("realmMask");
        int rm = this.currentPreviewRealm(d);

        // Header right buttons: Auto-Match toggle & Grimoire Weave shortcut
        int grimW = slots > 0 ? 54 : 0;
        int autoW = 86;
        int autoX = this.x0 + W - 12 - autoW - (grimW > 0 ? grimW + 4 : 0);
        if (unlocked && UiKit.in(mx, my, autoX, this.y0 + 5, autoW, 14)) {
            UiKit.click();
            if (chosen < 0) {
                if ((mask & (1 << rm)) != 0) {
                    SkillNet.NET.sendToServer(new SkillNet.MsgAct(34, 31 + rm, ""));
                }
            } else {
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(34, 30, ""));
            }
            return;
        }
        if (slots > 0 && UiKit.in(mx, my, this.x0 + W - 12 - grimW, this.y0 + 5, grimW, 14)) {
            UiKit.click();
            this.mc.displayGuiScreen(GuiWeave.forDomain(0));
            return;
        }

        // Top 10-Realm Icon Ribbon (click any tile to inspect its 3D monument & effects)
        int ry = this.ribbonY();
        for (int i = 0; i < DomainCatalog.COUNT; ++i) {
            if (UiKit.in(mx, my, this.ribbonX(i), ry, RIBBON_W, RIBBON_H)) {
                this.selRealm = i;
                this.initializedSel = true;
                UiKit.click();
                return;
            }
        }

        // Bottom right Equip button
        int rx = this.x0 + 188;
        int rw = W - 200;
        int btnY = this.y0 + H - 30;
        boolean rmUnlocked = unlocked && (mask & (1 << rm)) != 0;
        int law = d.getInteger("law");
        boolean isEquipped = rmUnlocked && law < SpellDomains.WOVEN && (chosen == rm || (chosen < 0 && d.getInteger("autoRealm") == rm));
        if (rmUnlocked && !isEquipped && UiKit.in(mx, my, rx + 82, btnY, rw - 82, 18)) {
            UiKit.click();
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(34, 31 + rm, ""));
        }
    }

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        float k = this.fitScale();
        GlStateManager.pushMatrix();
        GlStateManager.translate(this.width / 2.0f, this.height / 2.0f, 0.0f);
        GlStateManager.scale(k, k, 1.0f);
        GlStateManager.translate(-this.width / 2.0f, -this.height / 2.0f, 0.0f);
        String tip = null;
        try {
            tip = this.drawScaled(this.unscaleX(rawX), this.unscaleY(rawY), pt);
        } finally {
            GlStateManager.popMatrix();
        }
        if (tip != null && this.a.openT(0.28f) >= 1.0f) {
            this.drawHoveringText(tip, rawX, rawY);
        }
    }

    private String drawScaled(int mx, int my, float pt) {
        this.a.frame();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(148.0f * open);
        this.drawGradientRect(-this.width, -this.height, this.width * 2, this.height * 2, dim << 24, dim + 18 << 24);
        UiKit.beginOpen(this.a, this.x0 + W / 2, this.y0 + H / 2);

        HubNav.draw(this.fontRenderer, this.a, HubNav.DOMAIN, this.x0, this.y0, W, mx, my);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "INNATE DOMAIN");

        NBTTagCompound d = GuiDomain.d();
        if (!d.hasKey("slots")) {
            this.fontRenderer.drawString("Loading Domain Sanctuary...", this.x0 + 16, this.y0 + 40, 0xA8A090);
            UiKit.endOpen();
            return null;
        }

        boolean unlocked = d.getBoolean("unlocked");
        int slots = d.getInteger("slots");
        int law = d.getInteger("law");
        int chosen = d.hasKey("realm") ? d.getInteger("realm") : -1;
        int mask = d.getInteger("realmMask");
        int autoRealm = Math.max(0, Math.min(DomainCatalog.COUNT - 1, d.getInteger("autoRealm")));
        int rm = this.currentPreviewRealm(d);
        int tier = this.tierOf(d, rm);
        boolean rmUnlocked = unlocked && (mask & (1 << rm)) != 0;
        int accent = DomainCatalog.ACCENT_RGB[rm];
        String key = PowerHud.domainKeyName();

        // Header status badge + Auto-Match & Grimoire buttons
        String countPill = "\u00a77" + Integer.bitCount(mask) + "/" + DomainCatalog.COUNT + " Realms";
        this.fontRenderer.drawStringWithShadow(countPill, this.x0 + 114, this.y0 + 8, 0xFFFFFF);

        int grimW = slots > 0 ? 54 : 0;
        int autoW = 86;
        int autoX = this.x0 + W - 12 - autoW - (grimW > 0 ? grimW + 4 : 0);
        boolean autoOn = chosen < 0;
        boolean ah = unlocked && UiKit.in(mx, my, autoX, this.y0 + 5, autoW, 14);
        UiKit.button(this.fontRenderer, autoX, this.y0 + 5, autoW, 14,
                autoOn ? "Auto-Match: ON" : "Auto-Match: OFF", unlocked,
                this.a.to("auto", ah ? 1.0f : 0.0f, 18.0f), autoOn ? 0x62C88A : 0xB89858);

        if (slots > 0) {
            int gx = this.x0 + W - 12 - grimW;
            boolean gh = UiKit.in(mx, my, gx, this.y0 + 5, grimW, 14);
            UiKit.button(this.fontRenderer, gx, this.y0 + 5, grimW, 14, "Grimoire", true,
                    this.a.to("grim", gh ? 1.0f : 0.0f, 18.0f), 0xB870FF);
        }

        // Top 10-Realm Icon Ribbon
        String hoverTip = null;
        int ry = this.ribbonY();
        for (int i = 0; i < DomainCatalog.COUNT; ++i) {
            int tx = this.ribbonX(i);
            boolean iUnl = unlocked && (mask & (1 << i)) != 0;
            boolean iEq = iUnl && law < SpellDomains.WOVEN && (chosen == i || (chosen < 0 && autoRealm == i));
            boolean iSel = (i == rm);
            boolean ih = UiKit.in(mx, my, tx, ry, RIBBON_W, RIBBON_H);
            int iAcc = DomainCatalog.ACCENT_RGB[i];
            int iTier = this.tierOf(d, i);

            int bgTop = iSel ? UiKit.blend(0xFF1A1714, 0xFF000000 | iAcc, 0.22f)
                    : (ih ? 0xFF26211B : (iUnl ? 0xFF1A1714 : 0xFF12100E));
            int bgBot = iSel ? UiKit.blend(0xFF12100E, 0xFF000000 | iAcc, 0.36f) : 0xFF12100E;
            this.drawGradientRect(tx, ry, tx + RIBBON_W, ry + RIBBON_H, bgTop, bgBot);

            int frame = iSel ? (0xFF000000 | iAcc) : (iEq ? 0xFFD8A844 : (iUnl ? 0xFF4A4034 : 0xFF2A2520));
            UiKit.rect(tx, ry, tx + RIBBON_W, ry + 1, frame);
            UiKit.rect(tx, ry + RIBBON_H - 1, tx + RIBBON_W, ry + RIBBON_H, frame);
            UiKit.rect(tx, ry, tx + 1, ry + RIBBON_H, frame);
            UiKit.rect(tx + RIBBON_W - 1, ry, tx + RIBBON_W, ry + RIBBON_H, frame);

            UiKit.item(this.itemRender, realmIcon(i), tx + (RIBBON_W - 16) / 2, ry + 4);
            if (!iUnl) {
                UiKit.rect(tx + 1, ry + 1, tx + RIBBON_W - 1, ry + RIBBON_H - 1, 0x980A0908);
            }

            // Tier / unlock status indicator dot on top-right
            if (iUnl) {
                int dotCol = iTier >= 3 ? 0xFFFFD84C : (iTier == 2 ? 0xFF60E0FF : 0xFF68D878);
                UiKit.rect(tx + RIBBON_W - 6, ry + 3, tx + RIBBON_W - 3, ry + 6, dotCol);
            }
            // Active selection / equipped accent bar underneath
            if (iSel || iEq) {
                UiKit.rect(tx + 2, ry + RIBBON_H - 2, tx + RIBBON_W - 2, ry + RIBBON_H, iSel ? (0xFF000000 | iAcc) : 0xFFE8B848);
            }

            if (ih) {
                String tLabel = iUnl ? " \u00a77(Tier " + WeaponLevel.BT_ROMAN[iTier - 1] + (iEq ? " \u00b7 Equipped" : "") + ")" : " \u00a7c(Locked)";
                hoverTip = "\u00a7f" + DomainCatalog.NAME[i] + tLabel;
            }
        }

        // Hairline separator below ribbon
        UiKit.rect(this.x0 + 12, this.y0 + 63, this.x0 + W - 12, this.y0 + 64, 0xFF342C22);

        // =========================================================================
        // LEFT HERO STAGE: 3D .uam Monument Showcase + 4 Slim Stat Bars
        // =========================================================================
        int lx = this.x0 + 12;
        int ly = this.y0 + 70;
        int lw = 160;
        int sh = 114;

        // Atmospheric domain-tinted showcase backdrop
        int stageTop = UiKit.blend(0xFF100E0C, 0xFF000000 | accent, 0.14f);
        int stageBot = UiKit.blend(0xFF14110E, 0xFF000000 | accent, 0.30f);
        this.drawGradientRect(lx, ly, lx + lw, ly + sh, stageTop, stageBot);
        // Subtle antique gold corner brackets & thin border
        UiKit.rect(lx, ly, lx + lw, ly + 1, 0xFF4A3E30);
        UiKit.rect(lx, ly + sh - 1, lx + lw, ly + sh, 0xFF4A3E30);
        UiKit.rect(lx, ly, lx + 1, ly + sh, 0xFF4A3E30);
        UiKit.rect(lx + lw - 1, ly, lx + lw, ly + sh, 0xFF4A3E30);
        int cGold = 0xFFD8A84C;
        UiKit.rect(lx, ly, lx + 8, ly + 2, cGold);
        UiKit.rect(lx, ly, lx + 2, ly + 8, cGold);
        UiKit.rect(lx + lw - 8, ly, lx + lw, ly + 2, cGold);
        UiKit.rect(lx + lw - 2, ly, lx + lw, ly + 8, cGold);
        UiKit.rect(lx, ly + sh - 2, lx + 8, ly + sh, cGold);
        UiKit.rect(lx, ly + sh - 8, lx + 2, ly + sh, cGold);
        UiKit.rect(lx + lw - 8, ly + sh - 2, lx + lw, ly + sh, cGold);
        UiKit.rect(lx + lw - 2, ly + sh - 8, lx + lw, ly + sh, cGold);

        // Subtle spinning arcane sigil behind monument
        UiKit.magicCircle(0, lx + lw / 2.0f, ly + sh * 0.56f, 40.0f, this.a.time() * 0.25f, (rmUnlocked ? 0x42000000 : 0x1E000000) | accent);
        UiKit.magicCircle(1, lx + lw / 2.0f, ly + sh * 0.56f, 26.0f, -this.a.time() * 0.4f, (rmUnlocked ? 0x30000000 : 0x16000000) | 0xE8C060);

        // LIVE 3D .uam Monument Preview!
        this.drawMonument3D(rm, lx + lw / 2.0f, ly + sh - 14.0f, 76.0f, rmUnlocked);

        // Showcase corner badges
        String tierBadge = "\u2726 TIER " + WeaponLevel.BT_ROMAN[tier - 1];
        int tbCol = tier >= 3 ? 0xFFFFDC58 : (tier == 2 ? 0xFF74E4FF : 0xFFD2C8B4);
        UiKit.rect(lx + 4, ly + sh - 14, lx + 4 + this.fontRenderer.getStringWidth(tierBadge) + 6, ly + sh - 4, 0xB8100E0C);
        this.fontRenderer.drawStringWithShadow(tierBadge, lx + 7, ly + sh - 13, tbCol);
        if (!rmUnlocked) {
            String lk = "LOCKED";
            int lkw = this.fontRenderer.getStringWidth(lk);
            UiKit.rect(lx + lw - lkw - 10, ly + 5, lx + lw - 4, ly + 15, 0xC02A1010);
            this.fontRenderer.drawStringWithShadow(lk, lx + lw - lkw - 7, ly + 6, 0xF08080);
        }

        // 4 Slim Horizontal Stat Bars directly on panel below showcase
        int rad = DomainCatalog.radiusForTier(tier);
        int dur = DomainCatalog.durationForTier(tier);
        int clsh = DomainCatalog.tierClashPct(tier);
        int cd = DomainCatalog.cooldownForTier(tier);
        int by = ly + sh + 8;
        drawStatBar(lx, by, lw, "Radius", rad + " blocks", rad / 40.0f, accent);
        drawStatBar(lx, by + 16, lw, "Duration", dur + "s", dur / 22.0f, 0x70D8FF);
        drawStatBar(lx, by + 32, lw, "Clash Power", clsh + "%", clsh / 135.0f, 0xF0C44C);
        drawStatBar(lx, by + 48, lw, "Cooldown", cd + "s", Math.max(0.25f, 1.0f - (cd - 50.0f) / 60.0f), 0x78E098);

        // Subtle Vertical Divider
        UiKit.rect(this.x0 + 179, this.y0 + 72, this.x0 + 180, this.y0 + H - 14, 0xFF342C22);

        // =========================================================================
        // RIGHT EDITORIAL STAGE: Open Clean Layout (Zero Box-Soup)
        // =========================================================================
        int rx = this.x0 + 188;
        int rw = W - 200;

        // Title + Icon + Mastery line
        UiKit.item(this.itemRender, realmIcon(rm), rx, this.y0 + 72);
        this.fontRenderer.drawStringWithShadow(
                UiKit.fit(this.fontRenderer, "\u00a7l", DomainCatalog.NAME[rm], rw - 22),
                rx + 21, this.y0 + 71, 0xFFF2D488);
        String subLine = "\u00a7e" + DomainCatalog.AUTHORITY[rm] + "  \u00a78\u00b7  \u00a77" + DomainCatalog.UNLOCK_HINT[rm];
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", subLine, rw - 22), rx + 21, this.y0 + 82, 0xC8BCA8);

        // Tinted WORLD PHYSICS callout strip (left accent stripe + 12% translucent fill)
        int py = this.y0 + 98;
        int ph = 34;
        UiKit.rect(rx, py, rx + rw, py + ph, 0x22000000 | accent);
        UiKit.rect(rx, py, rx + 2, py + ph, 0xFF000000 | accent);
        this.fontRenderer.drawStringWithShadow("WORLD PHYSICS", rx + 7, py + 4, 0xFF000000 | accent);
        List<String> physLines = this.fontRenderer.listFormattedStringToWidth(DomainCatalog.PHYSICS_DESC[rm], (rw - 12) * 5 / 4);
        for (int li = 0; li < Math.min(2, physLines.size()); ++li) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(rx + 7, py + 15 + li * 8.5f, 0.0f);
            GlStateManager.scale(0.8f, 0.8f, 1.0f);
            this.fontRenderer.drawString(physLines.get(li), 0, 0, 0xE6E0D4);
            GlStateManager.popMatrix();
        }

        // INNATE AUTHORITY (3 crisp diamond bullets)
        int ay = py + ph + 8;
        this.fontRenderer.drawStringWithShadow("INNATE AUTHORITY", rx, ay, 0xD8B464);
        int curY = ay + 12;
        String[] bullets = DomainCatalog.AUTHORITY_BULLETS[rm];
        for (int bi = 0; bi < bullets.length; ++bi) {
            this.fontRenderer.drawString("\u25c6", rx + 1, curY, 0xFF000000 | accent);
            List<String> bl = this.fontRenderer.listFormattedStringToWidth(bullets[bi], (rw - 14) * 5 / 4);
            for (int li = 0; li < Math.min(2, bl.size()); ++li) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(rx + 10, curY + li * 8.0f, 0.0f);
                GlStateManager.scale(0.8f, 0.8f, 1.0f);
                this.fontRenderer.drawString(bl.get(li), 0, 0, 0xD6CFC2);
                GlStateManager.popMatrix();
            }
            curY += Math.min(2, bl.size()) * 8 + 3;
        }

        // Breakthrough Tier Progress Track (I -- II -- III)
        int ty = this.y0 + H - 56;
        UiKit.rect(rx, ty - 4, rx + rw, ty - 3, 0xFF2E2720);
        this.fontRenderer.drawString("BREAKTHROUGH", rx, ty, 0x9C9280);
        String hint = "Lv 10 gear, Relic Altar";
        this.fontRenderer.drawString(hint, rx + rw - this.fontRenderer.getStringWidth(hint), ty, 0x7A7264);

        int railY = ty + 14;
        int n0 = rx + 6;
        int n1 = rx + rw / 2;
        int n2 = rx + rw - 6;
        UiKit.rect(n0, railY, n2, railY + 2, 0xFF342E28);
        if (tier >= 2) {
            UiKit.rect(n0, railY, tier >= 3 ? n2 : n1, railY + 2, tier >= 3 ? 0xFFE8BE48 : 0xFF68D8FF);
        }
        drawTierNode(n0, railY + 1, "I Awakened", tier >= 1, 0xFF88D888, 0);
        drawTierNode(n1, railY + 1, "II Ascended", tier >= 2, 0xFF68D8FF, 1);
        drawTierNode(n2, railY + 1, "III Sovereign", tier >= 3, 0xFFFFD858, 2);

        // Bottom Single Action Row
        int btnY = this.y0 + H - 30;
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", "\u00a7e[" + key + "] \u00a77Expand", 78), rx, btnY + 5, 0xFFFFFF);
        boolean isEquipped = rmUnlocked && law < SpellDomains.WOVEN && (chosen == rm || (chosen < 0 && autoRealm == rm));
        int btnX = rx + 82;
        int btnW = rw - 82;
        boolean ebHover = rmUnlocked && !isEquipped && UiKit.in(mx, my, btnX, btnY, btnW, 18);
        String btnTxt = !rmUnlocked
                ? "LOCKED REALM"
                : (isEquipped ? "\u2726 EQUIPPED REALM" : "EQUIP THIS REALM");
        UiKit.button(this.fontRenderer, btnX, btnY, btnW, 18, btnTxt, rmUnlocked && !isEquipped,
                this.a.to("eq", ebHover ? 1.0f : 0.0f, 18.0f), isEquipped ? 0x64C888 : 0xE5B43C);

        UiKit.endOpen();
        return hoverTip;
    }

    private void drawTierNode(int cx, int cy, String label, boolean lit, int col, int align) {
        UiKit.rect(cx - 3, cy - 3, cx + 3, cy + 3, lit ? col : 0xFF4A4238);
        UiKit.rect(cx - 1, cy - 1, cx + 1, cy + 1, lit ? 0xFFFFFFFF : 0xFF201C18);
        GlStateManager.pushMatrix();
        int lw = this.fontRenderer.getStringWidth(label);
        float lx = align == 0 ? cx - 3 : (align == 1 ? cx - lw * 0.375f : cx + 3 - lw * 0.75f);
        GlStateManager.translate(lx, cy + 5, 0.0f);
        GlStateManager.scale(0.75f, 0.75f, 1.0f);
        this.fontRenderer.drawString(label, 0, 0, lit ? col : 0xFF6A6256);
        GlStateManager.popMatrix();
    }

    private void drawStatBar(int x, int y, int w, String label, String value, float fill, int rgb) {
        this.fontRenderer.drawString(label, x, y, 0xA89E8E);
        this.fontRenderer.drawStringWithShadow(value, x + w - this.fontRenderer.getStringWidth(value), y, 0xF4ECE0);
        float clamped = Math.max(0.05f, Math.min(1.0f, fill));
        int barY = y + 10;
        UiKit.rect(x, barY, x + w, barY + 3, 0xFF1A1714);
        int fillW = Math.max(2, Math.round(w * clamped));
        UiKit.rect(x, barY, x + fillW, barY + 3, 0xFF000000 | rgb);
    }

    /** Renders the live rotating 3D Tripo .uam monument inside the Left Hero Showcase. */
    private void drawMonument3D(int rm, float cx, float baseY, float heightPx, boolean unlocked) {
        if (rm < 0 || rm >= ShrineModel3D.HERO_ID.length) {
            return;
        }
        ArcaneObjModel model = ArcaneObjModel.get(ShrineModel3D.HERO_ID[rm]);
        if (model == null || !model.isValid()) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.enableDepth();
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        RenderHelper.enableGUIStandardItemLighting();

        GlStateManager.translate(cx, baseY, 140.0f);
        GlStateManager.rotate(14.0f, 1.0f, 0.0f, 0.0f);
        float yaw = ShrineModel3D.HERO_YAW[rm] + this.a.time() * 22.0f;
        float shade = unlocked ? 1.0f : 0.42f;
        model.renderScaled(this.mc, 0.0, 0.0, 0.0, heightPx, -heightPx, heightPx, yaw, shade, shade, shade, 1.0f);

        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableDepth();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }
}
