/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.Food;
import com.imba.undyingarcana.FoodBlocks;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SurvivalItems;
import com.imba.undyingarcana.UiKit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public final class GuideVisuals {
    public static final int BANNER_H = 58;
    private static final ResourceLocation[] STAT_ICONS = new ResourceLocation[Builds.COUNT];
    private static final String[] STAT_SHORT = new String[]{"VIT", "MAG", "STR", "WPN", "AGI", "DEF", "LCK", "PRI"};
    private static final int[] STAT_COL = new int[]{-2075307, -11154177, -21948, -8090, -10035081, -8939009, -2263041, 0xFF3FA34D};
    private static final String[] STAT_TIP = new String[]{"VIT: +HP & dmg reduction", "MAG: Spell power & Mana", "STR: Martial Arts & melee", "WPN: Weapon skills & dmg", "AGI: Speed, dodge & bows", "DEF: Armor & Toughness", "LCK: Crit, XP & loot rolls", "PRI: Beast form damage & time"};
    private static final ResourceLocation SPELL_NOVA = new ResourceLocation("undyingarcana", "textures/gui/spell_nova.png");
    private static final ResourceLocation SPELL_BOLT = new ResourceLocation("undyingarcana", "textures/gui/spell_bolt.png");
    private static ItemStack[] cache;

    private GuideVisuals() {
    }

    private static ItemStack byId(String id, Item fallback) {
        Item it = Item.getByNameOrId((String)id);
        return new ItemStack(it != null ? it : fallback);
    }

    private static ItemStack[] items() {
        if (cache != null) {
            return cache;
        }
        ItemStack relic = Relics.ITEMS.length > 0 && Relics.ITEMS[0] != null ? new ItemStack(Relics.ITEMS[0]) : new ItemStack(Items.NETHER_STAR);
        ItemStack jewel = Jewelry.JEWELS.length > 0 && Jewelry.JEWELS[0] != null ? new ItemStack(Jewelry.JEWELS[0]) : new ItemStack(Items.EMERALD);
        ItemStack bp = !ModItems.BLUEPRINTS.isEmpty() ? new ItemStack(ModItems.BLUEPRINTS.get(0)) : new ItemStack(Items.PAPER);
        ItemStack manual = Martial.MANUAL != null ? Martial.manual(0) : new ItemStack(Items.BOOK);
        ItemStack grimoire = Magic.GRIMOIRE != null ? new ItemStack(Magic.GRIMOIRE) : new ItemStack(Items.ENCHANTED_BOOK);
        ItemStack waterskin = SurvivalItems.WATERSKIN != null ? new ItemStack(SurvivalItems.WATERSKIN) : new ItemStack(Items.GLASS_BOTTLE);
        ItemStack pureWater = SurvivalItems.DRINKS[0] != null ? new ItemStack(SurvivalItems.DRINKS[0]) : new ItemStack(Items.POTIONITEM);
        ItemStack hotCocoa = SurvivalItems.DRINKS[3] != null ? new ItemStack(SurvivalItems.DRINKS[3]) : new ItemStack(Items.POTIONITEM);
        ItemStack salt = Food.SALT_ITEM != null ? new ItemStack(Food.SALT_ITEM) : new ItemStack(Items.SUGAR);
        ItemStack recall = Econ.RECALL_SCROLL != null ? new ItemStack(Econ.RECALL_SCROLL) : new ItemStack(Items.PAPER);
        cache = new ItemStack[]{GuideVisuals.byId("undyingarcana:arm_katana_arcane", Items.DIAMOND_SWORD), GuideVisuals.byId("undyingarcana:arm_gauntlets_steel", Items.IRON_SWORD), new ItemStack(Items.SHIELD), manual, GuideVisuals.byId("undyingarcana:gun_rifle", Items.BOW), new ItemStack(ModItems.STORM_ARROW != null ? ModItems.STORM_ARROW : Items.ARROW), GuideVisuals.byId("undyingarcana:arm_wand_arcane", Items.BLAZE_ROD), GuideVisuals.byId("undyingarcana:arm_staff_soulforged", Items.STICK), GuideVisuals.byId("undyingarcana:arm_orb_arcane", Items.ENDER_PEARL), grimoire, new ItemStack(ModItems.RELIC_SHARD, 8), new ItemStack(ModItems.RELIC_ALTAR), relic, new ItemStack(ModItems.JEWELER), jewel, bp, new ItemStack(ModItems.MYTHIC_CORE != null ? ModItems.MYTHIC_CORE : Items.NETHER_STAR), GuideVisuals.byId("undyingarcana:legend_stormcaller", Items.DIAMOND_SWORD), new ItemStack(ModItems.SOUL_COIN), new ItemStack(ModItems.EXCHANGE), recall, new ItemStack(ModItems.SHRINE), waterskin, pureWater, hotCocoa, new ItemStack(FoodBlocks.POT), salt, new ItemStack(FoodBlocks.ICEBOX), GuideVisuals.byId("undyingarcana:sigil_infernal_brute", Items.SKULL), GuideVisuals.byId("undyingarcana:sigil_frost_lich", Items.SKULL), GuideVisuals.byId("undyingarcana:sigil_thunder_warden", Items.SKULL), GuideVisuals.byId("undyingarcana:sigil_undying_king", Items.SKULL)};
        return cache;
    }

    public static ItemStack draw(int chapter, Minecraft mc, FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my, float time) {
        int accent = GuideVisuals.accentFor(chapter);
        UiKit.inset(x, y, w, 58, -435482858);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, accent);
        GlStateManager.enableBlend();
        switch (chapter) {
            case 0: {
                return GuideVisuals.drawQuickStart(fr, x, y, w, time);
            }
            case 1: {
                return GuideVisuals.drawActiveCombat(fr, ri, x, y, w, time);
            }
            case 2: {
                return GuideVisuals.drawStatsBuilds(mc, fr, x, y, w, mx, my, time);
            }
            case 3: {
                return GuideVisuals.drawArmory(fr, ri, x, y, w, mx, my, time);
            }
            case 4: {
                return GuideVisuals.drawSpellBlade(mc, fr, ri, x, y, w, mx, my, time);
            }
            case 5: {
                return GuideVisuals.drawReactions(fr, x, y, w, time);
            }
            case 6: {
                return GuideVisuals.drawGearRelics(fr, ri, x, y, w, mx, my);
            }
            case 7: {
                return GuideVisuals.drawEconomy(fr, ri, x, y, w, mx, my);
            }
            case 8: {
                return GuideVisuals.drawSurvival(fr, ri, x, y, w, mx, my);
            }
            case 9: {
                return GuideVisuals.drawBosses(fr, ri, x, y, w, mx, my, time);
            }
            case 10: {
                return GuideVisuals.drawClassBuilds(fr, x, y, w, time);
            }
        }
        return null;
    }

    static int accentFor(int ch) {
        int[] cols = new int[]{-10040065, -14272, -2258689, -30635, -8934657, -39356, -1525688, -10152, -10035832, -43674, -5599280};
        return ch >= 0 && ch < cols.length ? cols[ch] : -10040065;
    }

    private static ItemStack slot(RenderItem ri, FontRenderer fr, ItemStack s, int x, int y, int mx, int my, ItemStack hovered) {
        boolean over = UiKit.in(mx, my, x, y, 18, 18);
        UiKit.rect(x, y, x + 18, y + 18, over ? -2052032 : -13883874);
        UiKit.rect(x + 1, y + 1, x + 17, y + 17, over ? -13752808 : -15461872);
        if (!s.isEmpty()) {
            UiKit.item(ri, s, x + 1, y + 1);
            if (s.getCount() > 1) {
                ri.renderItemOverlayIntoGUI(fr, s, x + 1, y + 1, null);
                GlStateManager.enableBlend();
            }
        }
        return over && !s.isEmpty() ? s : hovered;
    }

    private static void keycap(FontRenderer fr, int x, int y, int w, String key, String sub, int accent, boolean glow) {
        int bg = glow ? UiKit.blend(-14933458, accent, 0.28f) : -15328734;
        int edge = glow ? accent : -11907496;
        UiKit.rect(x, y, x + w, y + 13, -16382198);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 12, bg);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, edge);
        int kw = fr.getStringWidth(key);
        fr.drawStringWithShadow(key, x + (w - kw) / 2, y + 3, glow ? 0xFFFFFF : 16770736);
        if (sub != null && !sub.isEmpty()) {
            int sw = fr.getStringWidth(sub);
            fr.drawString(sub, x + (w - sw) / 2, y + 14, 10003120);
        }
    }

    private static void badge(FontRenderer fr, int x, int y, int w, int h, String label, int bg, int edge, int txt) {
        UiKit.rect(x, y, x + w, y + h, edge);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        int tw = fr.getStringWidth(label);
        fr.drawStringWithShadow(label, x + (w - tw) / 2, y + (h - 8) / 2, txt);
    }

    private static void iconTex(Minecraft mc, ResourceLocation tex, int x, int y, int size) {
        mc.getTextureManager().bindTexture(tex);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        GlStateManager.enableBlend();
        Gui.drawModalRectWithCustomSizedTexture((int)x, (int)y, (float)0.0f, (float)0.0f, (int)size, (int)size, (float)size, (float)size);
    }

    private static ItemStack drawQuickStart(FontRenderer fr, int x, int y, int w, float time) {
        int hi = (int)(time * 1.4f) % 8;
        int x1 = x + 6;
        int y1 = y + 5;
        GuideVisuals.keycap(fr, x1, y1, 22, "U", "Guide", -10040065, hi == 0);
        GuideVisuals.keycap(fr, x1 + 26, y1, 22, "K", "Stats", -2258689, hi == 1);
        GuideVisuals.keycap(fr, x1 + 52, y1, 44, "Z / X / C", "Skills", -21948, hi == 2);
        GuideVisuals.keycap(fr, x1 + 100, y1, 46, "Left Alt", "Parry", -10176, hi == 3);
        int y2 = y + 31;
        GuideVisuals.keycap(fr, x1, y2, 46, "WASD x2", "Dodge", -10031446, hi == 4);
        GuideVisuals.keycap(fr, x1 + 50, y2, 42, "Shift+V", "Grimoire", -8934657, hi == 5);
        GuideVisuals.keycap(fr, x1 + 96, y2, 22, "G", "Awkn", -39288, hi == 6);
        GuideVisuals.keycap(fr, x1 + 122, y2, 24, "R/B", "Relic", -1525688, hi == 7);
        return null;
    }

    private static ItemStack drawActiveCombat(FontRenderer fr, RenderItem ri, int x, int y, int w, float time) {
        float phase = time % 2.6f / 2.6f;
        int bx = x + 6;
        int bw = w - 12;
        int by = y + 15;
        int bh = 12;
        int wWind = Math.round((float)bw * 0.34f);
        int wParry = Math.round((float)bw * 0.32f);
        int wGuard = bw - wWind - wParry;
        fr.drawString("Enemy Windup", bx, y + 5, 0xFFBB55);
        fr.drawString("PARRY!", bx + wWind + 6, y + 5, -8090);
        fr.drawString("Guard", bx + wWind + wParry + 6, y + 5, 0x77BBFF);
        UiKit.rect(bx, by, bx + bw, by + bh, -16777216);
        UiKit.rect(bx + 1, by + 1, bx + wWind, by + bh - 1, -8764396);
        UiKit.rect(bx + wWind, by + 1, bx + wWind + wParry, by + bh - 1, -3366880);
        UiKit.rect(bx + wWind + wParry, by + 1, bx + bw - 1, by + bh - 1, -14528902);
        int cx = bx + 1 + Math.round((float)(bw - 4) * phase);
        UiKit.rect(cx - 1, by - 2, cx + 2, by + bh + 2, -1);
        boolean inWind = phase < 0.34f;
        boolean inParry = phase >= 0.34f && phase < 0.66f;
        int sy = y + 32;
        UiKit.item(ri, GuideVisuals.items()[2], bx, sy);
        if (inParry) {
            GuideVisuals.badge(fr, bx + 22, sy + 2, bw - 22, 14, "PERFECT PARRY! +20 STA", -12701680, -10176, -4472);
        } else if (inWind) {
            GuideVisuals.badge(fr, bx + 22, sy + 2, bw - 22, 14, "Amber Glint -> Tap Alt!", -13886962, -26317, -13193);
        } else {
            GuideVisuals.badge(fr, bx + 22, sy + 2, bw - 22, 14, "Hold Alt: Guard (-60% dmg)", -15457224, -11167250, -5580545);
        }
        return null;
    }

    private static ItemStack drawStatsBuilds(Minecraft mc, FontRenderer fr, int x, int y, int w, int mx, int my, float time) {
        int step = (w - 10) / Builds.COUNT;
        int hoverIdx = -1;
        for (int i = 0; i < Builds.COUNT; ++i) {
            int ix = x + 6 + i * step;
            boolean over = UiKit.in(mx, my, ix - 1, y + 4, step, 26);
            if (over) {
                hoverIdx = i;
            }
            UiKit.rect(ix, y + 5, ix + 18, y + 23, over ? STAT_COL[i] : -14146006);
            UiKit.rect(ix + 1, y + 6, ix + 17, y + 22, -15461864);
            GuideVisuals.iconTex(mc, STAT_ICONS[i], ix + 1, y + 6, 16);
            int tw = fr.getStringWidth(STAT_SHORT[i]);
            fr.drawString(STAT_SHORT[i], ix + (18 - tw) / 2, y + 24, over ? 0xFFFFFF : STAT_COL[i]);
        }
        int py = y + 37;
        if (hoverIdx >= 0) {
            GuideVisuals.badge(fr, x + 6, py, w - 12, 15, STAT_TIP[hoverIdx], -15002330, STAT_COL[hoverIdx], 0xFFFFFF);
        } else {
            float prog = time % 3.0f / 3.0f;
            UiKit.bar(x + 6, py + 11, w - 12, 4, prog, -6728227, -2053377);
            fr.drawString("Lv1 Free", x + 6, py, 0x8CFF8C);
            fr.drawString("Lv16 BUILD", x + w / 2 - 26, py, 16765008);
            fr.drawString("Lv60 [G]", x + w - 48, py, 0xFF77AA);
        }
        return null;
    }

    private static ItemStack drawArmory(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my, float time) {
        ItemStack[] it = GuideVisuals.items();
        ItemStack hov = null;
        int[] idx = new int[]{0, 1, 2, 3, 4, 5};
        int startX = x + (w - (idx.length * 22 - 4)) / 2;
        for (int i = 0; i < idx.length; ++i) {
            hov = GuideVisuals.slot(ri, fr, it[idx[i]], startX + i * 22, y + 6, mx, my, hov);
        }
        int active = (int)(time * 1.6f) % 3;
        int by = y + 32;
        GuideVisuals.badge(fr, x + 6, by, 44, 18, "Z Quick", active == 0 ? -12963820 : -15198702, active == 0 ? -12208 : -11910608, 16771248);
        fr.drawString("->", x + 52, by + 5, 16769152);
        GuideVisuals.badge(fr, x + 62, by, 44, 18, "X Heavy", active == 1 ? -12966892 : -15198702, active == 1 ? -26300 : -11910608, 0xFFCC99);
        fr.drawString("->", x + 108, by + 5, 16769152);
        GuideVisuals.badge(fr, x + 118, by, 34, 18, "C Art", active == 2 ? -13363142 : -15198702, active == 2 ? -2267393 : -11910608, 0xEEAAFF);
        return hov;
    }

    private static ItemStack drawSpellBlade(Minecraft mc, FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my, float time) {
        ItemStack[] it = GuideVisuals.items();
        ItemStack hov = null;
        int sx = x + 4;
        hov = GuideVisuals.slot(ri, fr, it[0], sx, y + 6, mx, my, hov);
        fr.drawString("+", sx + 19, y + 11, 0x66CCFF);
        hov = GuideVisuals.slot(ri, fr, it[6], sx + 26, y + 6, mx, my, hov);
        fr.drawString("=", sx + 45, y + 11, 16765008);
        GuideVisuals.badge(fr, sx + 53, y + 8, 34, 14, "IMBUE", -15193542, -10040065, 11200767);
        hov = GuideVisuals.slot(ri, fr, it[9], sx + 92, y + 6, mx, my, hov);
        hov = GuideVisuals.slot(ri, fr, it[7], sx + 112, y + 6, mx, my, hov);
        hov = GuideVisuals.slot(ri, fr, it[8], sx + 132, y + 6, mx, my, hov);
        int by = y + 32;
        boolean pulse = (int)(time * 2.0f) % 2 == 0;
        GuideVisuals.badge(fr, sx, by, 44, 18, "Alt Parry", pulse ? -12701680 : -14935530, -10176, -4472);
        fr.drawString("->", sx + 46, by + 5, 0x66CCFF);
        GuideVisuals.iconTex(mc, pulse ? SPELL_NOVA : SPELL_BOLT, sx + 57, by + 1, 16);
        GuideVisuals.badge(fr, sx + 75, by, w - 83, 18, "FREE +25 MP", pulse ? -14802876 : -15460308, -7820545, 0xCCDDFF);
        return hov;
    }

    private static ItemStack drawReactions(FontRenderer fr, int x, int y, int w, float time) {
        String[] formula = new String[]{"Fire+Ice", "3x Ice", "Bolt+Wet", "Wind+Fir", "Pois+Fir", "Hol+Dark"};
        String[] result = new String[]{"STEAM", "SHATTER", "OVERLD", "STORM", "TOXIC", "ECLIPSE"};
        int[] cols = new int[]{-34987, -10035713, -10172, -26317, -7803324, -2267393};
        int hi = (int)(time * 1.5f) % 6;
        int cw = (w - 16) / 3;
        for (int i = 0; i < 6; ++i) {
            int col = i % 3;
            int row = i / 3;
            int rx0 = x + 5 + col * (cw + 3);
            int ry0 = y + 5 + row * 25;
            boolean glow = i == hi;
            UiKit.rect(rx0, ry0, rx0 + cw, ry0 + 23, glow ? cols[i] : -14146528);
            UiKit.rect(rx0 + 1, ry0 + 1, rx0 + cw - 1, ry0 + 22, glow ? -14804444 : -15658988);
            UiKit.rect(rx0 + 1, ry0 + 1, rx0 + cw - 1, ry0 + 2, cols[i]);
            int fw = fr.getStringWidth(formula[i]);
            fr.drawString(formula[i], rx0 + (cw - fw) / 2, ry0 + 4, 13156532);
            int rw = fr.getStringWidth(result[i]);
            fr.drawStringWithShadow(result[i], rx0 + (cw - rw) / 2, ry0 + 13, cols[i]);
        }
        return null;
    }

    private static ItemStack drawGearRelics(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my) {
        ItemStack[] it = GuideVisuals.items();
        ItemStack hov = null;
        int sx = x + 6;
        hov = GuideVisuals.slot(ri, fr, it[10], sx, y + 5, mx, my, hov);
        fr.drawString("->", sx + 19, y + 10, 16765008);
        hov = GuideVisuals.slot(ri, fr, it[11], sx + 29, y + 5, mx, my, hov);
        fr.drawString("->", sx + 48, y + 10, 16765008);
        hov = GuideVisuals.slot(ri, fr, it[12], sx + 58, y + 5, mx, my, hov);
        UiKit.rect(sx + 80, y + 6, sx + 81, y + 22, 0x40FFFFFF);
        hov = GuideVisuals.slot(ri, fr, it[13], sx + 85, y + 5, mx, my, hov);
        hov = GuideVisuals.slot(ri, fr, it[14], sx + 106, y + 5, mx, my, hov);
        hov = GuideVisuals.slot(ri, fr, it[16], sx + 127, y + 5, mx, my, hov);
        hov = GuideVisuals.slot(ri, fr, it[15], sx, y + 26, mx, my, hov);
        fr.drawString("->", sx + 19, y + 31, 0xFFAA44);
        hov = GuideVisuals.slot(ri, fr, it[17], sx + 29, y + 26, mx, my, hov);
        String[] q = new String[]{"Com", "Unc", "Rar", "Epc", "Leg"};
        int[] qc = new int[]{-3355444, -10031514, -10053121, -3381505, -17613};
        int qx = sx + 52;
        for (int i = 0; i < 5; ++i) {
            UiKit.rect(qx + i * 19, y + 30, qx + i * 19 + 17, y + 41, qc[i]);
            UiKit.rect(qx + i * 19 + 1, y + 31, qx + i * 19 + 16, y + 40, -15461866);
            fr.drawString(q[i], qx + i * 19 + 2, y + 32, qc[i]);
        }
        fr.drawString("Hover items for tooltips", sx + 26, y + 47, 8427684);
        return hov;
    }

    private static ItemStack drawEconomy(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my) {
        ItemStack[] it = GuideVisuals.items();
        ItemStack hov = null;
        int sx = x + 12;
        hov = GuideVisuals.slot(ri, fr, it[18], sx, y + 6, mx, my, hov);
        fr.drawString("->", sx + 22, y + 11, 16765008);
        hov = GuideVisuals.slot(ri, fr, it[19], sx + 34, y + 6, mx, my, hov);
        hov = GuideVisuals.slot(ri, fr, it[20], sx + 58, y + 6, mx, my, hov);
        fr.drawString("|", sx + 82, y + 11, 0x555555);
        hov = GuideVisuals.slot(ri, fr, it[21], sx + 92, y + 6, mx, my, hov);
        fr.drawString("Shrine", sx + 114, y + 11, 0xDDAAFF);
        int by = y + 32;
        int bw = (w - 18) / 3;
        GuideVisuals.badge(fr, x + 5, by, bw, 18, "Wis +XP", -15587784, -11154177, 0xAAEEFF);
        GuideVisuals.badge(fr, x + 9 + bw, by, bw, 18, "Fortune", -13490160, -12208, 0xFFEE99);
        GuideVisuals.badge(fr, x + 13 + bw * 2, by, bw, 18, "Vigor", -15454180, -10031480, 0xAAFFCC);
        return hov;
    }

    private static ItemStack drawSurvival(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my) {
        ItemStack[] it = GuideVisuals.items();
        ItemStack hov = null;
        int[] idx = new int[]{22, 23, 24, 25, 26, 27};
        int startX = x + (w - (idx.length * 22 - 4)) / 2;
        for (int i = 0; i < idx.length; ++i) {
            hov = GuideVisuals.slot(ri, fr, it[idx[i]], startX + i * 22, y + 6, mx, my, hov);
        }
        String[] grp = new String[]{"Grain", "Prot", "Veg", "Fruit", "Sweet"};
        int[] gc = new int[]{-1523632, -2072491, -10958760, -30652, -34868};
        int ny = y + 31;
        fr.drawString("5 Nutrition Groups (+HP):", x + 6, ny, 12108976);
        for (int i = 0; i < 5; ++i) {
            int gx = x + 4 + i * 30;
            UiKit.rect(gx, ny + 10, gx + 29, ny + 21, gc[i]);
            UiKit.rect(gx + 1, ny + 11, gx + 28, ny + 20, -15460844);
            int tw = fr.getStringWidth(grp[i]);
            fr.drawString(grp[i], gx + (29 - tw) / 2, ny + 12, gc[i]);
        }
        return hov;
    }

    private static ItemStack drawBosses(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my, float time) {
        ItemStack[] it = GuideVisuals.items();
        ItemStack hov = null;
        int sx = x + 6;
        int[] sig = new int[]{28, 29, 30, 31};
        for (int i = 0; i < sig.length; ++i) {
            hov = GuideVisuals.slot(ri, fr, it[sig[i]], sx + i * 20, y + 6, mx, my, hov);
        }
        int px = sx + 84;
        int pw = w - 96;
        int step = (int)(time * 1.1f) % 4;
        if (step < 3) {
            fr.drawString("Posture:", px, y + 6, 14205096);
            UiKit.bar(px, y + 16, pw, 7, (float)(step + 1) / 3.0f, -2056144, -8080);
            fr.drawString("Parry " + (step + 1) + "/3", px, y + 25, 16769136);
        } else {
            GuideVisuals.badge(fr, px, y + 6, pw, 22, "STUN 3s!", -12708808, -39220, -13074);
        }
        int cy = y + 38;
        GuideVisuals.badge(fr, sx, cy, 70, 14, "Day 7: Blood", -13103084, -48060, -26215);
        GuideVisuals.badge(fr, sx + 74, cy, w - 86, 14, "Day 10: Boss", -14150600, -3381505, -1131521);
        return hov;
    }

    private static ItemStack drawClassBuilds(FontRenderer fr, int x, int y, int w, float time) {
        int pad = 6;
        int colW = (w - pad * 4) / 3;
        GuideVisuals.badge(fr, x + pad, y + 6, colW, 18, "8 Pure (60%+)", 0xFF1F2B1E, 0xFF55CC66, 0xFFB8FFD0);
        GuideVisuals.badge(fr, x + pad * 2 + colW, y + 6, colW, 18, "28 Hybrid (40/40)", 0xFF2C1E38, 0xFFC078FF, 0xFFE8CAFF);
        GuideVisuals.badge(fr, x + pad * 3 + colW * 2, y + 6, colW, 18, "Savant (8%x7)", 0xFF1B2B36, 0xFF66CCFF, 0xFFD0F2FF);
        int k = (int)(time * 0.8f) % 37;
        int idx = k < 29 ? 1 + k : 31 + (k - 29);
        String sample = "#" + (idx + 1) + " " + Builds.NAME[idx] + " - " + Builds.DESC[idx];
        UiKit.rect(x + pad, y + 28, x + w - pad, y + 52, 0xAA100E16);
        UiKit.rect(x + pad, y + 28, x + pad + 2, y + 52, 0xFFD088FF);
        fr.drawStringWithShadow(UiKit.fit(fr, "\u00a76", Builds.NAME[idx], w - 20), x + pad + 6, y + 31, 0xFFD870);
        fr.drawString(UiKit.fit(fr, "", Builds.DESC[idx], w - 20), x + pad + 6, y + 41, 0xCFC8DC);
        return null;
    }

    static {
        String[] n = new String[]{"vitality", "magic", "strength", "weapons", "agility", "defense", "luck", "primal"};
        for (int i = 0; i < n.length; ++i) {
            GuideVisuals.STAT_ICONS[i] = new ResourceLocation("undyingarcana", "textures/gui/stat_" + n[i] + ".png");
        }
    }
}

