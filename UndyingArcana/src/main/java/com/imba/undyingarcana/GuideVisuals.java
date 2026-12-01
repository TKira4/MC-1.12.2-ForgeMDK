package com.imba.undyingarcana;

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

/**
 * Interactive animated visual diagrams & real hoverable item showcases for all 10 chapters
 * of the in-game Guide (U -> Guide tab). Client-only.
 */
@SideOnly(Side.CLIENT)
public final class GuideVisuals {
    public static final int BANNER_H = 58;

    private static final ResourceLocation[] STAT_ICONS = new ResourceLocation[7];
    private static final String[] STAT_SHORT = {"VIT", "MAG", "STR", "WPN", "AGI", "DEF", "LCK"};
    private static final int[] STAT_COL = {0xFFE05555, 0xFF55CCFF, 0xFFFFAA44, 0xFFFFE066, 0xFF66E077, 0xFF7799FF, 0xFFDD77FF};
    private static final String[] STAT_TIP = {
            "VIT: +HP & dmg reduction",
            "MAG: Spell power & Mana",
            "STR: Martial Arts & melee",
            "WPN: Weapon skills & dmg",
            "AGI: Speed, dodge & bows",
            "DEF: Armor & Toughness",
            "LCK: Crit, XP & loot rolls"
    };

    private static final ResourceLocation SPELL_NOVA = new ResourceLocation(UndyingArcana.MODID, "textures/gui/spell_nova.png");
    private static final ResourceLocation SPELL_BOLT = new ResourceLocation(UndyingArcana.MODID, "textures/gui/spell_bolt.png");

    // Lazily resolved real mod ItemStacks (so items are guaranteed registered when opened)
    private static ItemStack[] cache;

    static {
        String[] n = {"vitality", "magic", "strength", "weapons", "agility", "defense", "luck"};
        for (int i = 0; i < n.length; i++) {
            STAT_ICONS[i] = new ResourceLocation(UndyingArcana.MODID, "textures/gui/stat_" + n[i] + ".png");
        }
    }

    private GuideVisuals() {
    }

    private static ItemStack byId(String id, Item fallback) {
        Item it = Item.getByNameOrId(id);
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

        cache = new ItemStack[]{
                byId("undyingarcana:arm_katana_arcane", Items.DIAMOND_SWORD),       // 0
                byId("undyingarcana:arm_gauntlets_steel", Items.IRON_SWORD),        // 1
                new ItemStack(Items.SHIELD),                                         // 2
                manual,                                                              // 3
                byId("undyingarcana:gun_rifle", Items.BOW),                          // 4
                new ItemStack(ModItems.STORM_ARROW != null ? ModItems.STORM_ARROW : Items.ARROW), // 5
                byId("undyingarcana:arm_wand_arcane", Items.BLAZE_ROD),              // 6
                byId("undyingarcana:arm_staff_soulforged", Items.STICK),             // 7
                byId("undyingarcana:arm_orb_arcane", Items.ENDER_PEARL),             // 8
                grimoire,                                                            // 9
                new ItemStack(ModItems.RELIC_SHARD, 8),                              // 10
                new ItemStack(ModItems.RELIC_ALTAR),                                 // 11
                relic,                                                               // 12
                new ItemStack(ModItems.JEWELER),                                     // 13
                jewel,                                                               // 14
                bp,                                                                  // 15
                new ItemStack(ModItems.MYTHIC_CORE != null ? ModItems.MYTHIC_CORE : Items.NETHER_STAR), // 16
                byId("undyingarcana:legend_stormcaller", Items.DIAMOND_SWORD),       // 17
                new ItemStack(ModItems.SOUL_COIN),                                   // 18
                new ItemStack(ModItems.EXCHANGE),                                    // 19
                recall,                                                              // 20
                new ItemStack(ModItems.SHRINE),                                      // 21
                waterskin,                                                           // 22
                pureWater,                                                           // 23
                hotCocoa,                                                            // 24
                new ItemStack(FoodBlocks.POT),                                       // 25
                salt,                                                                // 26
                new ItemStack(FoodBlocks.ICEBOX),                                    // 27
                byId("undyingarcana:sigil_infernal_brute", Items.SKULL),             // 28
                byId("undyingarcana:sigil_frost_lich", Items.SKULL),                 // 29
                byId("undyingarcana:sigil_thunder_warden", Items.SKULL),             // 30
                byId("undyingarcana:sigil_undying_king", Items.SKULL)                // 31
        };
        return cache;
    }

    /**
     * Renders the chapter's visual banner inside (x, y, w, BANNER_H).
     * Returns an ItemStack if the mouse hovers over a showcased item (for tooltip rendering), or null.
     */
    public static ItemStack draw(int chapter, Minecraft mc, FontRenderer fr, RenderItem ri,
                                 int x, int y, int w, int mx, int my, float time) {
        int accent = accentFor(chapter);
        UiKit.inset(x, y, w, BANNER_H, 0xE60B0F16);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, accent);
        GlStateManager.enableBlend();

        switch (chapter) {
            case 0: return drawQuickStart(fr, x, y, w, time);
            case 1: return drawActiveCombat(fr, ri, x, y, w, time);
            case 2: return drawStatsBuilds(mc, fr, x, y, w, mx, my, time);
            case 3: return drawArmory(fr, ri, x, y, w, mx, my, time);
            case 4: return drawSpellBlade(mc, fr, ri, x, y, w, mx, my, time);
            case 5: return drawReactions(fr, x, y, w, time);
            case 6: return drawGearRelics(fr, ri, x, y, w, mx, my);
            case 7: return drawEconomy(fr, ri, x, y, w, mx, my);
            case 8: return drawSurvival(fr, ri, x, y, w, mx, my);
            case 9: return drawBosses(fr, ri, x, y, w, mx, my, time);
            default: return null;
        }
    }

    private static int accentFor(int ch) {
        int[] cols = {
                0xFF66CCFF, 0xFFFFC840, 0xFFDD88FF, 0xFFFF8855, 0xFF77AAFF,
                0xFFFF6644, 0xFFE8B848, 0xFFFFD858, 0xFF66DD88, 0xFFFF5566
        };
        return ch >= 0 && ch < cols.length ? cols[ch] : 0xFF66CCFF;
    }

    // ------------------------------------------------------------------ shared helpers
    private static ItemStack slot(RenderItem ri, FontRenderer fr, ItemStack s, int x, int y, int mx, int my, ItemStack hovered) {
        boolean over = UiKit.in(mx, my, x, y, 18, 18);
        UiKit.rect(x, y, x + 18, y + 18, over ? 0xFFE0B040 : 0xFF2C261E);
        UiKit.rect(x + 1, y + 1, x + 17, y + 17, over ? 0xFF2E2618 : 0xFF141210);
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
        int bg = glow ? UiKit.blend(0xFF1C222E, accent, 0.28F) : 0xFF161A22;
        int edge = glow ? accent : 0xFF4A4E58;
        UiKit.rect(x, y, x + w, y + 13, 0xFF06070A);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 12, bg);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, edge);
        int kw = fr.getStringWidth(key);
        fr.drawStringWithShadow(key, x + (w - kw) / 2, y + 3, glow ? 0xFFFFFF : 0xFFE6B0);
        if (sub != null && !sub.isEmpty()) {
            int sw = fr.getStringWidth(sub);
            fr.drawString(sub, x + (w - sw) / 2, y + 14, 0x98A2B0);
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
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableBlend();
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, size, size, size, size);
    }

    // ------------------------------------------------------------------ 0. Quick Start (Keycap map)
    private static ItemStack drawQuickStart(FontRenderer fr, int x, int y, int w, float time) {
        int hi = ((int) (time * 1.4F)) % 8;
        int x1 = x + 6, y1 = y + 5;
        keycap(fr, x1, y1, 22, "U", "Guide", 0xFF66CCFF, hi == 0);
        keycap(fr, x1 + 26, y1, 22, "K", "Stats", 0xFFDD88FF, hi == 1);
        keycap(fr, x1 + 52, y1, 44, "Z / X / C", "Skills", 0xFFFFAA44, hi == 2);
        keycap(fr, x1 + 100, y1, 46, "Left Alt", "Parry", 0xFFFFD840, hi == 3);

        int y2 = y + 31;
        keycap(fr, x1, y2, 46, "WASD x2", "Dodge", 0xFF66EEAA, hi == 4);
        keycap(fr, x1 + 50, y2, 42, "Shift+V", "Grimoire", 0xFF77AAFF, hi == 5);
        keycap(fr, x1 + 96, y2, 22, "G", "Awkn", 0xFFFF6688, hi == 6);
        keycap(fr, x1 + 122, y2, 24, "R/B", "Relic", 0xFFE8B848, hi == 7);
        return null;
    }

    // ------------------------------------------------------------------ 1. Active Combat (Live Parry Timeline)
    private static ItemStack drawActiveCombat(FontRenderer fr, RenderItem ri, int x, int y, int w, float time) {
        float phase = (time % 2.6F) / 2.6F; // 0..1 loop
        int bx = x + 6, bw = w - 12, by = y + 15, bh = 12;
        int wWind = Math.round(bw * 0.34F);
        int wParry = Math.round(bw * 0.32F);
        int wGuard = bw - wWind - wParry;

        fr.drawString("Enemy Windup", bx, y + 5, 0xFFBB55);
        fr.drawString("PARRY!", bx + wWind + 6, y + 5, 0xFFFFE066);
        fr.drawString("Guard", bx + wWind + wParry + 6, y + 5, 0x77BBFF);

        // Timeline bar segments
        UiKit.rect(bx, by, bx + bw, by + bh, 0xFF000000);
        UiKit.rect(bx + 1, by + 1, bx + wWind, by + bh - 1, 0xFF7A4414);
        UiKit.rect(bx + wWind, by + 1, bx + wWind + wParry, by + bh - 1, 0xFFCCA020);
        UiKit.rect(bx + wWind + wParry, by + 1, bx + bw - 1, by + bh - 1, 0xFF224E7A);

        // Animated sweeping cursor
        int cx = bx + 1 + Math.round((bw - 4) * phase);
        UiKit.rect(cx - 1, by - 2, cx + 2, by + bh + 2, 0xFFFFFFFF);

        // Status readout below timeline
        boolean inWind = phase < 0.34F;
        boolean inParry = phase >= 0.34F && phase < 0.66F;
        int sy = y + 32;
        UiKit.item(ri, items()[2], bx, sy); // shield icon
        if (inParry) {
            badge(fr, bx + 22, sy + 2, bw - 22, 14, "PERFECT PARRY! +20 STA", 0xFF3E3010, 0xFFFFD840, 0xFFFFEE88);
        } else if (inWind) {
            badge(fr, bx + 22, sy + 2, bw - 22, 14, "Amber Glint -> Tap Alt!", 0xFF2C1A0E, 0xFFFF9933, 0xFFFFCC77);
        } else {
            badge(fr, bx + 22, sy + 2, bw - 22, 14, "Hold Alt: Guard (-60% dmg)", 0xFF142438, 0xFF5599EE, 0xFFAAD8FF);
        }
        return null;
    }

    // ------------------------------------------------------------------ 2. Stats & Builds (7 Stat Icons + Progression)
    private static ItemStack drawStatsBuilds(Minecraft mc, FontRenderer fr, int x, int y, int w, int mx, int my, float time) {
        int step = (w - 10) / 7;
        int hoverIdx = -1;
        for (int i = 0; i < 7; i++) {
            int ix = x + 6 + i * step;
            boolean over = UiKit.in(mx, my, ix - 1, y + 4, step, 26);
            if (over) {
                hoverIdx = i;
            }
            UiKit.rect(ix, y + 5, ix + 18, y + 23, over ? STAT_COL[i] : 0xFF28262A);
            UiKit.rect(ix + 1, y + 6, ix + 17, y + 22, 0xFF141218);
            iconTex(mc, STAT_ICONS[i], ix + 1, y + 6, 16);
            int tw = fr.getStringWidth(STAT_SHORT[i]);
            fr.drawString(STAT_SHORT[i], ix + (18 - tw) / 2, y + 24, over ? 0xFFFFFF : STAT_COL[i]);
        }

        int py = y + 37;
        if (hoverIdx >= 0) {
            badge(fr, x + 6, py, w - 12, 15, STAT_TIP[hoverIdx], 0xFF1B1526, STAT_COL[hoverIdx], 0xFFFFFF);
        } else {
            float prog = (time % 3.0F) / 3.0F;
            UiKit.bar(x + 6, py + 11, w - 12, 4, prog, 0xFF9955DD, 0xFFE0AAFF);
            fr.drawString("Lv1 Free", x + 6, py, 0x8CFF8C);
            fr.drawString("Lv16 BUILD", x + w / 2 - 26, py, 0xFFD050);
            fr.drawString("Lv60 [G]", x + w - 48, py, 0xFF77AA);
        }
        return null;
    }

    // ------------------------------------------------------------------ 3. Weapons, Arts & Guns
    private static ItemStack drawArmory(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my, float time) {
        ItemStack[] it = items();
        ItemStack hov = null;
        int[] idx = {0, 1, 2, 3, 4, 5};
        int startX = x + (w - (idx.length * 22 - 4)) / 2;
        for (int i = 0; i < idx.length; i++) {
            hov = slot(ri, fr, it[idx[i]], startX + i * 22, y + 6, mx, my, hov);
        }
        int active = ((int) (time * 1.6F)) % 3;
        int by = y + 32;
        badge(fr, x + 6, by, 44, 18, "Z Quick", active == 0 ? 0xFF3A3014 : 0xFF181612, active == 0 ? 0xFFFFD050 : 0xFF4A4230, 0xFFE8B0);
        fr.drawString("->", x + 52, by + 5, 0xFFE080);
        badge(fr, x + 62, by, 44, 18, "X Heavy", active == 1 ? 0xFF3A2414 : 0xFF181612, active == 1 ? 0xFFFF9944 : 0xFF4A4230, 0xFFCC99);
        fr.drawString("->", x + 108, by + 5, 0xFFE080);
        badge(fr, x + 118, by, 34, 18, "C Art", active == 2 ? 0xFF34183A : 0xFF181612, active == 2 ? 0xFFDD66FF : 0xFF4A4230, 0xEEAAFF);
        return hov;
    }

    // ------------------------------------------------------------------ 4. Grimoire & Spell-Blade
    private static ItemStack drawSpellBlade(Minecraft mc, FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my, float time) {
        ItemStack[] it = items();
        ItemStack hov = null;
        // Top row: Sword + Off-Hand Wand -> Imbue | Grimoire + Staff + Orb
        int sx = x + 4;
        hov = slot(ri, fr, it[0], sx, y + 6, mx, my, hov);
        fr.drawString("+", sx + 19, y + 11, 0x66CCFF);
        hov = slot(ri, fr, it[6], sx + 26, y + 6, mx, my, hov);
        fr.drawString("=", sx + 45, y + 11, 0xFFD050);
        badge(fr, sx + 53, y + 8, 34, 14, "IMBUE", 0xFF182A3A, 0xFF66CCFF, 0xAAE8FF);
        hov = slot(ri, fr, it[9], sx + 92, y + 6, mx, my, hov);
        hov = slot(ri, fr, it[7], sx + 112, y + 6, mx, my, hov);
        hov = slot(ri, fr, it[8], sx + 132, y + 6, mx, my, hov);

        // Bottom row: Arcane Parry -> Free When Hurt Spell
        int by = y + 32;
        boolean pulse = ((int) (time * 2.0F)) % 2 == 0;
        badge(fr, sx, by, 44, 18, "Alt Parry", pulse ? 0xFF3E3010 : 0xFF1C1A16, 0xFFFFD840, 0xFFFFEE88);
        fr.drawString("->", sx + 46, by + 5, 0x66CCFF);
        iconTex(mc, pulse ? SPELL_NOVA : SPELL_BOLT, sx + 57, by + 1, 16);
        badge(fr, sx + 75, by, w - 83, 18, "FREE +25 MP", pulse ? 0xFF1E2044 : 0xFF14182C, 0xFF88AAFF, 0xCCDDFF);
        return hov;
    }

    // ------------------------------------------------------------------ 5. Elemental Reactions (3x2 visual card grid)
    private static ItemStack drawReactions(FontRenderer fr, int x, int y, int w, float time) {
        String[] formula = {"Fire+Ice", "3x Ice", "Bolt+Wet", "Wind+Fir", "Pois+Fir", "Hol+Dark"};
        String[] result = {"STEAM", "SHATTER", "OVERLD", "STORM", "TOXIC", "ECLIPSE"};
        int[] cols = {0xFFFF7755, 0xFF66DDFF, 0xFFFFD844, 0xFFFF9933, 0xFF88EE44, 0xFFDD66FF};
        int hi = ((int) (time * 1.5F)) % 6;
        int cw = (w - 16) / 3;
        for (int i = 0; i < 6; i++) {
            int col = i % 3, row = i / 3;
            int rx0 = x + 5 + col * (cw + 3);
            int ry0 = y + 5 + row * 25;
            boolean glow = i == hi;
            UiKit.rect(rx0, ry0, rx0 + cw, ry0 + 23, glow ? cols[i] : 0xFF282420);
            UiKit.rect(rx0 + 1, ry0 + 1, rx0 + cw - 1, ry0 + 22, glow ? 0xFF1E1A24 : 0xFF111014);
            UiKit.rect(rx0 + 1, ry0 + 1, rx0 + cw - 1, ry0 + 2, cols[i]);
            int fw = fr.getStringWidth(formula[i]);
            fr.drawString(formula[i], rx0 + (cw - fw) / 2, ry0 + 4, 0xC8C0B4);
            int rw = fr.getStringWidth(result[i]);
            fr.drawStringWithShadow(result[i], rx0 + (cw - rw) / 2, ry0 + 13, cols[i]);
        }
        return null;
    }

    // ------------------------------------------------------------------ 6. Gear, Gems & Relics
    private static ItemStack drawGearRelics(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my) {
        ItemStack[] it = items();
        ItemStack hov = null;
        int sx = x + 6;
        // Row 1: 8 Shards -> Altar -> Relic | Jeweler + Jewel
        hov = slot(ri, fr, it[10], sx, y + 5, mx, my, hov);
        fr.drawString("->", sx + 19, y + 10, 0xFFD050);
        hov = slot(ri, fr, it[11], sx + 29, y + 5, mx, my, hov);
        fr.drawString("->", sx + 48, y + 10, 0xFFD050);
        hov = slot(ri, fr, it[12], sx + 58, y + 5, mx, my, hov);

        UiKit.rect(sx + 80, y + 6, sx + 81, y + 22, 0x40FFFFFF);
        hov = slot(ri, fr, it[13], sx + 85, y + 5, mx, my, hov);
        hov = slot(ri, fr, it[14], sx + 106, y + 5, mx, my, hov);
        hov = slot(ri, fr, it[16], sx + 127, y + 5, mx, my, hov);

        // Row 2: Blueprint + Mythic Core -> Legend + Quality bar
        hov = slot(ri, fr, it[15], sx, y + 26, mx, my, hov);
        fr.drawString("->", sx + 19, y + 31, 0xFFAA44);
        hov = slot(ri, fr, it[17], sx + 29, y + 26, mx, my, hov);

        String[] q = {"Com", "Unc", "Rar", "Epc", "Leg"};
        int[] qc = {0xFFCCCCCC, 0xFF66EE66, 0xFF6699FF, 0xFFCC66FF, 0xFFFFBB33};
        int qx = sx + 52;
        for (int i = 0; i < 5; i++) {
            UiKit.rect(qx + i * 19, y + 30, qx + i * 19 + 17, y + 41, qc[i]);
            UiKit.rect(qx + i * 19 + 1, y + 31, qx + i * 19 + 16, y + 40, 0xFF141216);
            fr.drawString(q[i], qx + i * 19 + 2, y + 32, qc[i]);
        }
        fr.drawString("Hover items for tooltips", sx + 26, y + 47, 0x8098A4);
        return hov;
    }

    // ------------------------------------------------------------------ 7. Economy & Shrine
    private static ItemStack drawEconomy(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my) {
        ItemStack[] it = items();
        ItemStack hov = null;
        int sx = x + 12;
        hov = slot(ri, fr, it[18], sx, y + 6, mx, my, hov);
        fr.drawString("->", sx + 22, y + 11, 0xFFD050);
        hov = slot(ri, fr, it[19], sx + 34, y + 6, mx, my, hov);
        hov = slot(ri, fr, it[20], sx + 58, y + 6, mx, my, hov);
        fr.drawString("|", sx + 82, y + 11, 0x555555);
        hov = slot(ri, fr, it[21], sx + 92, y + 6, mx, my, hov);
        fr.drawString("Shrine", sx + 114, y + 11, 0xDDAAFF);

        int by = y + 32;
        int bw = (w - 18) / 3;
        badge(fr, x + 5, by, bw, 18, "Wis +XP", 0xFF122638, 0xFF55CCFF, 0xAAEEFF);
        badge(fr, x + 9 + bw, by, bw, 18, "Fortune", 0xFF322810, 0xFFFFD050, 0xFFEE99);
        badge(fr, x + 13 + bw * 2, by, bw, 18, "Vigor", 0xFF14301C, 0xFF66EE88, 0xAAFFCC);
        return hov;
    }

    // ------------------------------------------------------------------ 8. Survival & Cooking
    private static ItemStack drawSurvival(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my) {
        ItemStack[] it = items();
        ItemStack hov = null;
        int[] idx = {22, 23, 24, 25, 26, 27};
        int startX = x + (w - (idx.length * 22 - 4)) / 2;
        for (int i = 0; i < idx.length; i++) {
            hov = slot(ri, fr, it[idx[i]], startX + i * 22, y + 6, mx, my, hov);
        }
        // 5-Group Nutrition Bar
        String[] grp = {"Grain", "Prot", "Veg", "Fruit", "Sweet"};
        int[] gc = {0xFFE8C050, 0xFFE06055, 0xFF58C858, 0xFFFF8844, 0xFFFF77CC};
        int ny = y + 31;
        fr.drawString("5 Nutrition Groups (+HP):", x + 6, ny, 0xB8C4B0);
        for (int i = 0; i < 5; i++) {
            int gx = x + 4 + i * 30;
            UiKit.rect(gx, ny + 10, gx + 29, ny + 21, gc[i]);
            UiKit.rect(gx + 1, ny + 11, gx + 28, ny + 20, 0xFF141614);
            int tw = fr.getStringWidth(grp[i]);
            fr.drawString(grp[i], gx + (29 - tw) / 2, ny + 12, gc[i]);
        }
        return hov;
    }

    // ------------------------------------------------------------------ 9. Bosses & World Events
    private static ItemStack drawBosses(FontRenderer fr, RenderItem ri, int x, int y, int w, int mx, int my, float time) {
        ItemStack[] it = items();
        ItemStack hov = null;
        int sx = x + 6;
        int[] sig = {28, 29, 30, 31};
        for (int i = 0; i < sig.length; i++) {
            hov = slot(ri, fr, it[sig[i]], sx + i * 20, y + 6, mx, my, hov);
        }
        // Live Boss Posture Break meter
        int px = sx + 84, pw = w - 96;
        int step = ((int) (time * 1.1F)) % 4; // 0, 1, 2, 3 (BREAK!)
        if (step < 3) {
            fr.drawString("Posture:", px, y + 6, 0xD8C0A8);
            UiKit.bar(px, y + 16, pw, 7, (step + 1) / 3.0F, 0xFFE0A030, 0xFFFFE070);
            fr.drawString("Parry " + (step + 1) + "/3", px, y + 25, 0xFFE070);
        } else {
            badge(fr, px, y + 6, pw, 22, "STUN 3s!", 0xFF3E1438, 0xFFFF66CC, 0xFFFFCCEE);
        }

        // Bottom world cycle timeline
        int cy = y + 38;
        badge(fr, sx, cy, 70, 14, "Day 7: Blood", 0xFF381014, 0xFFFF4444, 0xFFFF9999);
        badge(fr, sx + 74, cy, w - 86, 14, "Day 10: Boss", 0xFF281438, 0xFFCC66FF, 0xFFEEBBFF);
        return hov;
    }
}
