package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Weapon level and talent picks for the held weapon (J or /uaweapon). */
@SideOnly(Side.CLIENT)
public class GuiWeaponTalent extends GuiScreen {
    private static final int W = 316;
    private static final int H = 226;
    private static final int BW = 86;
    private static final int BH = 42;
    private int x0;
    private int y0;

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = (this.height - H) / 2;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private ItemStack held() {
        return this.mc.player.getHeldItemMainhand();
    }

    private int bx(int choice) {
        return this.x0 + 36 + choice * (BW + 4);
    }

    private int by(int tier) {
        return this.y0 + 62 + tier * (BH + 4);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        ItemStack s = this.held();
        if (!WeaponLevel.levelable(s)) {
            this.mc.displayGuiScreen(null);
            return;
        }
        this.drawGradientRect(0, 0, this.width, this.height, 0x90000000, 0xA0000000);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "WEAPON TALENTS");
        int arch = WeaponLevel.arch(s);
        int lv = WeaponLevel.level(s);
        int xp = WeaponLevel.xp(s);
        UiKit.item(this.itemRender, s, this.x0 + 12, this.y0 + 28);
        String name = UiKit.fit(this.fontRenderer, "", s.getDisplayName(), 150);
        this.fontRenderer.drawStringWithShadow(name, this.x0 + 32, this.y0 + 28, 0xFFFFFF);
        String sub = "§7" + (arch >= 0 ? WeaponKit.NAME[arch] : "Weapon") + "  §eLevel " + lv + "§7/" + WeaponLevel.MAX + "  §a+" + 2 * (lv - 1) + "% dmg";
        this.fontRenderer.drawStringWithShadow(sub, this.x0 + 32, this.y0 + 38, 0xFFFFFF);
        float fill = 1.0f;
        String bar = "MAX";
        if (lv < WeaponLevel.MAX) {
            int lo = WeaponLevel.XP[lv - 1];
            int hi = WeaponLevel.XP[lv];
            fill = (float) (xp - lo) / Math.max(1, hi - lo);
            bar = (xp - lo) / 10 + " / " + (hi - lo) / 10 + " XP";
        }
        UiKit.bar(this.x0 + W - 112, this.y0 + 30, 100, 7, fill, 0xFFD9A030, 0xFFF4D070);
        this.fontRenderer.drawStringWithShadow("§7" + bar, this.x0 + W - 112, this.y0 + 40, 0xFFFFFF);
        this.fontRenderer.drawStringWithShadow("§8Kills +1, elites +5, bosses +25, finishers +0.2", this.x0 + 12, this.y0 + 50, 0xFFFFFF);
        String tip = null;
        for (int tier = 0; tier < 3; ++tier) {
            int need = WeaponLevel.TALENT_LEVEL[tier];
            boolean open = lv >= need;
            int pick = WeaponLevel.picked(s, tier);
            int ty = this.by(tier);
            this.fontRenderer.drawStringWithShadow((open ? "§6" : "§8") + "Lv" + need, this.x0 + 12, ty + 17, 0xFFFFFF);
            for (int c = 0; c < 3; ++c) {
                WeaponLevel.Talent t = arch >= 0 ? WeaponLevel.TALENTS[arch][tier][c] : null;
                int x = this.bx(c);
                boolean chosen = pick == c + 1;
                boolean can = open && pick == 0;
                boolean hover = UiKit.in(mx, my, x, ty, BW, BH);
                int fillC = chosen ? 0xFF2E4A26 : (can ? (hover ? 0xFF3A3424 : 0xFF26221A) : 0xFF17150F);
                UiKit.inset(x, ty, BW, BH, fillC);
                if (chosen) {
                    UiKit.rect(x + 1, ty + 1, x + BW - 1, ty + 2, 0xFF8FE070);
                } else if (can) {
                    UiKit.rect(x + 1, ty + 1, x + BW - 1, ty + 2, hover ? 0xFFF4D070 : 0xFF8A6A30);
                }
                if (t == null) {
                    continue;
                }
                String col = chosen ? "§a" : (can ? "§f" : (pick != 0 ? "§8" : "§7"));
                this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, col, t.name, BW - 8), x + 4, ty + 5, 0xFFFFFF);
                List<String> lines = this.fontRenderer.listFormattedStringToWidth(t.desc, (BW - 8) * 4 / 3);
                for (int i = 0; i < Math.min(3, lines.size()); ++i) {
                    float sc = 0.75f;
                    net.minecraft.client.renderer.GlStateManager.pushMatrix();
                    net.minecraft.client.renderer.GlStateManager.translate(x + 4, ty + 16 + i * 8, 0);
                    net.minecraft.client.renderer.GlStateManager.scale(sc, sc, 1.0f);
                    this.fontRenderer.drawString(lines.get(i), 0, 0, chosen ? 0xB8E8A8 : (can ? 0xC8C0A8 : 0x6A6458));
                    net.minecraft.client.renderer.GlStateManager.popMatrix();
                }
                if (hover) {
                    tip = t.desc;
                }
            }
        }
        int free = 0;
        for (int tier = 0; tier < 3; ++tier) {
            if (lv >= WeaponLevel.TALENT_LEVEL[tier] && WeaponLevel.picked(s, tier) == 0) {
                ++free;
            }
        }
        String foot = free > 0 ? "§b" + free + " talent pick" + (free > 1 ? "s" : "") + " ready - choose one per row. Picks are permanent." : "§7Talents unlock at weapon levels 3, 6 and 9.";
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", foot, W - 24), this.x0 + 12, this.y0 + H - 12, 0xFFFFFF);
        super.drawScreen(mx, my, pt);
        if (tip != null) {
            this.drawHoveringText(tip, mx, my);
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws java.io.IOException {
        super.mouseClicked(mx, my, button);
        if (button != 0) {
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
                    SkillNet.NET.sendToServer(new SkillNet.MsgAct(27, tier * 4 + c + 1, ""));
                    return;
                }
            }
        }
    }

    @Override
    protected void keyTyped(char ch, int key) throws java.io.IOException {
        if (WeaponClient.talentKey != null && key == WeaponClient.talentKey.getKeyCode()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(ch, key);
    }
}
