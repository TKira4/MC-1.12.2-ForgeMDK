package com.imba.undyingarcana;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Weapon level and talent picks for the held weapon (J or Character Hub Weapon tab). */
@SideOnly(Side.CLIENT)
public class GuiWeaponTalent extends GuiScreen {
    private static final int W = 368;
    private static final int H = 238;
    private static final int BW = 102;
    private static final int BH = 44;
    private final UiKit.Anim a = new UiKit.Anim();
    private final UiKit.Confirm confirm = new UiKit.Confirm();
    private int x0;
    private int y0;

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = HubNav.panelY(this.height, H);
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

    private ItemStack held() {
        return this.mc.player == null ? ItemStack.EMPTY : this.mc.player.getHeldItemMainhand();
    }

    /** Names the held weapon too: another one swapped in must be asked about again. */
    private String key(int tier, int choice) {
        return this.mc.player.inventory.currentItem + this.held().getDisplayName() + tier + choice;
    }

    private int bx(int choice) {
        return this.x0 + 42 + choice * (BW + 6);
    }

    private int by(int tier) {
        return this.y0 + 66 + tier * (BH + 5);
    }

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        this.a.frame();
        int mx = unscaleX(rawX);
        int my = unscaleY(rawY);
        float k = this.fitScale();

        this.drawGradientRect(0, 0, this.width, this.height, 0x90000000, 0xB0000000);
        GlStateManager.pushMatrix();
        if (k < 0.999f) {
            GlStateManager.translate(this.width / 2.0f, this.height / 2.0f, 0.0f);
            GlStateManager.scale(k, k, 1.0f);
            GlStateManager.translate(-this.width / 2.0f, -this.height / 2.0f, 0.0f);
        }
        UiKit.beginOpen(this.a, this.x0 + W / 2, this.y0 + H / 2);

        HubNav.draw(this.fontRenderer, this.a, HubNav.WEAPON, this.x0, this.y0, W, mx, my);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "WEAPON MASTERY & TALENTS");

        ItemStack s = this.held();
        String tip = null;
        if (!WeaponLevel.levelable(s)) {
            int cx = this.x0 + 18;
            int cy = this.y0 + 40;
            int cw = W - 36;
            UiKit.inset(cx, cy, cw, 152, 0xFF171411);
            float rot = (float) (System.currentTimeMillis() % 24000L) / 24000.0f * (float) (Math.PI * 2.0);
            UiKit.magicCircle(0, this.x0 + W / 2.0f, cy + 56, 36.0f, rot, 0x38D9A844);
            String h1 = "\u00a76\u00a7lNo Levelable Weapon Held";
            this.fontRenderer.drawStringWithShadow(h1, this.x0 + (W - this.fontRenderer.getStringWidth(h1)) / 2, cy + 44, 0xFFFFFF);
            String h2 = "\u00a77Hold any Undying Arcana or Melee/Ranged weapon in your main hand.";
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", h2, cw - 16), this.x0 + (W - Math.min(cw - 16, this.fontRenderer.getStringWidth(h2))) / 2, cy + 62, 0xFFFFFF);
            String h3 = "\u00a78Talents unlock at Weapon Lv 3, 6 & 9  \u00b7  Mastery Ultimate at Lv 10";
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", h3, cw - 16), this.x0 + (W - Math.min(cw - 16, this.fontRenderer.getStringWidth(h3))) / 2, cy + 80, 0xFFFFFF);
            String h4 = "\u00a7eTip: \u00a77Defeat mobs, elites (+5 XP), and bosses (+25 XP) to level your weapon.";
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", h4, cw - 16), this.x0 + (W - Math.min(cw - 16, this.fontRenderer.getStringWidth(h4))) / 2, cy + 106, 0xFFFFFF);
        } else {
            int arch = WeaponLevel.arch(s);
            int lv = WeaponLevel.level(s);
            int xp = WeaponLevel.xp(s);
            int bt = WeaponLevel.breakthrough(s);
            UiKit.inset(this.x0 + 12, this.y0 + 26, W - 24, 34, 0xFF181410);
            UiKit.item(this.itemRender, s, this.x0 + 18, this.y0 + 35);
            String name = UiKit.fit(this.fontRenderer, "\u00a7l", s.getDisplayName(), 175);
            this.fontRenderer.drawStringWithShadow(name, this.x0 + 40, this.y0 + 31, UiKit.GOLD_TEXT);
            int totalPct = 2 * (lv - 1) + bt * 10;
            String btTag = bt > 0 ? "  \u00a76\u2726 " + WeaponLevel.BT_NAME[bt] : "";
            String sub = "\u00a77" + (arch >= 0 ? WeaponKit.NAME[arch] : "Weapon") + "  \u00a7eLv " + lv + "\u00a77/" + WeaponLevel.MAX + "  \u00a7a+" + totalPct + "% dmg" + btTag;
            this.fontRenderer.drawStringWithShadow(sub, this.x0 + 40, this.y0 + 43, 0xFFFFFF);
            float fill = 1.0f;
            String bar = bt > 0 ? "TIER " + WeaponLevel.BT_ROMAN[bt] + " \u00b7 " + WeaponLevel.BT_NAME[bt].toUpperCase() : "MAX LEVEL \u2726";
            if (lv < WeaponLevel.MAX) {
                int lo = WeaponLevel.XP[lv - 1];
                int hi = WeaponLevel.XP[lv];
                fill = (float) (xp - lo) / Math.max(1, hi - lo);
                bar = (xp - lo) / 10 + " / " + (hi - lo) / 10 + " XP";
            }
            UiKit.bar(this.x0 + W - 128, this.y0 + 33, 108, 7, fill, bt > 0 ? 0xFFE5AA30 : 0xFFD9A030, bt >= 2 ? 0xFFFFF0A0 : 0xFFF4D070);
            this.fontRenderer.drawStringWithShadow((bt > 0 ? "\u00a76" : "\u00a77") + bar, this.x0 + W - 128, this.y0 + 44, 0xFFFFFF);

            for (int tier = 0; tier < 3; ++tier) {
                int need = WeaponLevel.TALENT_LEVEL[tier];
                boolean open = lv >= need;
                int pick = WeaponLevel.picked(s, tier);
                int ty = this.by(tier);
                this.fontRenderer.drawStringWithShadow((open ? "\u00a76" : "\u00a78") + "Lv" + need, this.x0 + 14, ty + 18, 0xFFFFFF);
                for (int c = 0; c < 3; ++c) {
                    WeaponLevel.Talent t = arch >= 0 ? WeaponLevel.TALENTS[arch][tier][c] : null;
                    int x = this.bx(c);
                    boolean chosen = pick == c + 1;
                    boolean can = open && pick == 0;
                    boolean hover = UiKit.in(mx, my, x, ty, BW, BH);
                    int fillC = chosen ? 0xFF284622 : (can ? (hover ? 0xFF3A3424 : 0xFF242018) : 0xFF161410);
                    UiKit.inset(x, ty, BW, BH, fillC);
                    if (chosen) {
                        UiKit.rect(x + 1, ty + 1, x + BW - 1, ty + 2, 0xFF8FE070);
                    } else if (can) {
                        UiKit.rect(x + 1, ty + 1, x + BW - 1, ty + 2, hover ? 0xFFF4D070 : 0xFF8A6A30);
                    }
                    if (t == null) continue;
                    boolean ask = can && this.confirm.armed(this.key(tier, c));
                    if (ask) {
                        UiKit.rect(x, ty, x + BW, ty + 1, 0xFF8CFF8C);
                        UiKit.rect(x, ty + BH - 1, x + BW, ty + BH, 0xFF8CFF8C);
                        UiKit.rect(x, ty, x + 1, ty + BH, 0xFF8CFF8C);
                        UiKit.rect(x + BW - 1, ty, x + BW, ty + BH, 0xFF8CFF8C);
                    }
                    String col = chosen ? "\u00a7a" : (can ? "\u00a7f" : (pick != 0 ? "\u00a78" : "\u00a77"));
                    this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, col, t.name, BW - 8), x + 5, ty + 5, 0xFFFFFF);
                    List<String> lines = this.fontRenderer.listFormattedStringToWidth(t.desc, (BW - 8) * 4 / 3);
                    for (int i = 0; i < Math.min(3, lines.size()); ++i) {
                        GlStateManager.pushMatrix();
                        GlStateManager.translate(x + 5, ty + 17 + i * 8, 0);
                        GlStateManager.scale(0.75f, 0.75f, 1.0f);
                        this.fontRenderer.drawString(lines.get(i), 0, 0, chosen ? 0xB8E8A8 : (can ? 0xCFC6B0 : 0x6A6458));
                        GlStateManager.popMatrix();
                    }
                    if (hover) {
                        tip = (ask ? "\u00a7aClick again to choose (permanent): \u00a7f" : "") + t.desc;
                    }
                }
            }
            int free = 0;
            for (int tier = 0; tier < 3; ++tier) {
                if (lv >= WeaponLevel.TALENT_LEVEL[tier] && WeaponLevel.picked(s, tier) == 0) {
                    ++free;
                }
            }
            String foot = free > 0
                    ? "\u00a7b" + free + " talent pick" + (free > 1 ? "s" : "") + " ready \u2014 click a card twice to choose (permanent)."
                    : (lv >= WeaponLevel.MAX
                    ? (bt >= WeaponLevel.MAX_BT
                        ? "\u00a76\u2726 Sovereign Mastery (+20% dmg) \u00b7 \u00a7eLinked Domain at Tier III Sovereign."
                        : (bt == 1
                            ? "\u00a76\u2726 Ascended (+10% dmg)! \u00a7eVisit Relic Altar \u00a77for Sovereign Tier III (+20% dmg)."
                            : "\u00a76\u2726 Max Mastery! \u00a7eVisit Relic Altar \u2192 Breakthrough \u00a77to Ascend & empower Domain."))
                    : "\u00a77Kills +1, Elites +5, Bosses +25 XP \u00b7 Talents at Lv 3, 6, 9.");
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", foot, W - 24), this.x0 + 14, this.y0 + H - 14, 0xFFFFFF);
        }

        UiKit.endOpen();
        GlStateManager.popMatrix();

        super.drawScreen(rawX, rawY, pt);
        if (tip != null) {
            this.drawHoveringText(tip, rawX, rawY);
        }
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = unscaleX(rawX);
        int my = unscaleY(rawY);
        super.mouseClicked(mx, my, button);
        if (button != 0) {
            return;
        }
        if (HubNav.click(this.mc, this, HubNav.WEAPON, this.x0, this.y0, W, mx, my)) {
            return;
        }
        ItemStack s = this.held();
        if (!WeaponLevel.levelable(s)) {
            return;
        }
        int lv = WeaponLevel.level(s);
        for (int tier = 0; tier < 3; ++tier) {
            if (lv < WeaponLevel.TALENT_LEVEL[tier] || WeaponLevel.picked(s, tier) != 0) {
                continue;
            }
            for (int c = 0; c < 3; ++c) {
                if (UiKit.in(mx, my, this.bx(c), this.by(tier), BW, BH)) {
                    UiKit.click();
                    if (this.confirm.click(this.key(tier, c))) {
                        SkillNet.NET.sendToServer(new SkillNet.MsgAct(27, tier * 4 + c + 1, ""));
                    }
                    return;
                }
            }
        }
    }

    @Override
    protected void keyTyped(char ch, int key) throws IOException {
        if (WeaponClient.talentKey != null && key == WeaponClient.talentKey.getKeyCode()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(ch, key);
    }
}
