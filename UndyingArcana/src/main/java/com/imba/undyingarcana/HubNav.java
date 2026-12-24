package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Unified Character Hub top tab strip (UiKit dark-stone & antique-gold art style).
 * Shared across Stats [K], Quests [U], Weapon [J], Elements, Martial, Domain, Bestiary, and Guide
 * while keeping all existing hotkeys 100% functional.
 */
@SideOnly(Side.CLIENT)
public final class HubNav {
    public static final int STATS = 0;
    public static final int QUESTS = 1;
    public static final int WEAPON = 2;
    public static final int ELEMENTS = 3;
    public static final int MARTIAL = 4;
    public static final int DOMAIN = 5;
    public static final int BESTIARY = 6;
    public static final int GUIDE = 7;
    public static final int CONFIG = 8;

    public static final int HEIGHT = 18;
    public static final int GAP = 2;

    private static final String[] LABELS = {
            "Stats", "Quests", "Weapon", "Elements", "Martial", "Domain", "Bestiary", "Guide", "Config"
    };

    private HubNav() {
    }

    /** Vertically centers a panel of height panelH together with the HubNav on top. One taller than the screen is shrunk about the middle (UiKit.fit), so it must stay centred. */
    public static int panelY(int screenH, int panelH) {
        int total = panelH + HEIGHT + GAP;
        return Math.floorDiv(screenH - total, 2) + HEIGHT + GAP;
    }

    private static int barY(int y0) {
        return y0 - HEIGHT - GAP;
    }

    private static boolean hasNotification(int tab) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return false;
        if (tab == STATS) {
            return GuiStats.hasUnspentPoints();
        }
        if (tab == QUESTS) {
            return GuiJournal.hasAnyReady();
        }
        if (tab == WEAPON) {
            ItemStack s = mc.player.getHeldItemMainhand();
            if (!WeaponLevel.levelable(s)) return false;
            int lv = WeaponLevel.level(s);
            for (int t = 0; t < 3; ++t) {
                if (lv >= WeaponLevel.TALENT_LEVEL[t] && WeaponLevel.picked(s, t) == 0) return true;
            }
        }
        return false;
    }

    /** Where each tab begins, and where the last one ends (with its gap): as wide as its name, what is left over shared out evenly. */
    private static int[] edges(FontRenderer fr, int x0, int w) {
        int n = LABELS.length, left = w - GAP * (n - 1);
        for (String s : LABELS) {
            left -= fr.getStringWidth(s);
        }
        int[] at = new int[n + 1];
        at[0] = x0;
        for (int i = 0; i < n; ++i) {
            at[i + 1] = at[i] + fr.getStringWidth(LABELS[i]) + left * (i + 1) / n - left * i / n + GAP;
        }
        return at;
    }

    public static void draw(FontRenderer fr, UiKit.Anim a, int activeTab, int x0, int y0, int w, int mx, int my) {
        int by = barY(y0);
        int[] at = edges(fr, x0, w);
        for (int i = 0; i < LABELS.length; ++i) {
            int tx = at[i];
            int curW = at[i + 1] - GAP - tx;
            boolean active = i == activeTab;
            boolean hover = !active && UiKit.in(mx, my, tx, by, curW, HEIGHT);
            float h = a != null ? a.to("hub_" + i, hover ? 1.0f : 0.0f, 16.0f) : (hover ? 1.0f : 0.0f);

            int bg = active ? 0xFF2B2418 : UiKit.blend(0xFF171412, 0xFF28221A, h);
            int topEdge = active ? 0xFFF4D070 : UiKit.blend(UiKit.GOLD_DARK, UiKit.GOLD_EDGE, h);
            int sideEdge = active ? UiKit.GOLD_EDGE : UiKit.GOLD_DARK;

            UiKit.rect(tx, by, tx + curW, by + HEIGHT, 0xFF0A0908);
            UiKit.rect(tx + 1, by + 1, tx + curW - 1, by + HEIGHT - (active ? 0 : 1), bg);
            UiKit.rect(tx + 1, by + 1, tx + curW - 1, by + 2, topEdge);
            UiKit.rect(tx + 1, by + 1, tx + 2, by + HEIGHT - 1, sideEdge);
            UiKit.rect(tx + curW - 2, by + 1, tx + curW - 1, by + HEIGHT - 1, sideEdge);
            if (active) {
                // Connect active tab seamlessly to top border of main panel
                UiKit.rect(tx + 1, by + HEIGHT, tx + curW - 1, y0 + 2, 0xFF2B2418);
            }

            // the open one in bold where there is room for it
            boolean bold = active && fr.getStringWidth("\u00a7l" + LABELS[i]) <= curW - 4;
            String label = UiKit.fit(fr, bold ? "\u00a7l" : "", LABELS[i], curW - 4);
            int lw = fr.getStringWidth(label);
            int lx = tx + (curW - lw) / 2;
            int ly = by + 5 - (active ? 1 : 0);
            int col = active ? UiKit.GOLD_TEXT : UiKit.blend(0xFFA09888, 0xFFF2E6C8, h);
            fr.drawStringWithShadow(label, lx, ly, col);

            if (!active && hasNotification(i)) {
                UiKit.rect(tx + curW - 6, by + 3, tx + curW - 3, by + 6, 0xFF54E878);
            }
        }
    }

    public static boolean click(Minecraft mc, GuiScreen cur, int activeTab, int x0, int y0, int w, int mx, int my) {
        int by = barY(y0);
        if (my < by || my >= by + HEIGHT || mx < x0 || mx >= x0 + w) {
            return false;
        }
        int[] at = edges(mc.fontRenderer, x0, w);
        for (int i = 0; i < LABELS.length; ++i) {
            int tx = at[i];
            int curW = at[i + 1] - GAP - tx;
            if (!UiKit.in(mx, my, tx, by, curW, HEIGHT)) continue;
            if (i == activeTab) return true;
            UiKit.click();
            openTab(mc, i);
            return true;
        }
        return false;
    }

    public static void openTab(Minecraft mc, int tab) {
        switch (tab) {
            case STATS:
                mc.displayGuiScreen(new GuiStats());
                break;
            case QUESTS:
                mc.displayGuiScreen(new GuiJournal());
                break;
            case WEAPON:
                mc.displayGuiScreen(new GuiWeaponTalent());
                break;
            case ELEMENTS: {
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(40, 0, ""));
                int[] els = PowerHud.elements();
                int first = (els.length > 8 && els[8] > 0 && els[0] >= 0 && els[0] < 8) ? els[0] : 0;
                mc.displayGuiScreen(new GuiElements(first));
                break;
            }
            case MARTIAL:
                mc.displayGuiScreen(new GuiMartial(null));
                break;
            case DOMAIN:
                mc.displayGuiScreen(new GuiDomain());
                break;
            case BESTIARY:
                mc.displayGuiScreen(new GuiBestiary());
                break;
            case GUIDE:
                mc.displayGuiScreen(new GuiGuideBook(null));
                break;
            case CONFIG:
                mc.displayGuiScreen(new GuiClientSettings());
                break;
            default:
                break;
        }
    }
}
