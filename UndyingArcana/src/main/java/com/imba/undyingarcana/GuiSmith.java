package com.imba.undyingarcana;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Opened at a Smithing Forge: which piece to make. The making itself happens in the world. */
@SideOnly(Side.CLIENT)
public class GuiSmith extends GuiScreen {
    static final int W = 372, H = 236;
    private static final int[] QUALITY_RGB = {0xB0B0B0, 0x55FF55, 0x5C7CFF, 0xC86CF0, 0xFFAA00};
    private static final String[] GROUP = {"Swords", "Polearms", "Axes & hammers", "Light & fists", "Bows, guns & throwing", "Magic", "Armor"};
    static final int[][] PIECES = {
            ids("longsword claymore katana rapier scimitar dagger twinblades cleaver", 12, 13, 14),
            ids("spear glaive halberd scythe lance trident bostaff"),
            ids("battleaxe greataxe handaxe warhammer mace flail"),
            ids("sickles gauntlets claws nunchaku wraps whip"),
            ids("shortbow longbow crossbow repeater knives chakram boomerang javelin", 15, 16, 17, 18),
            ids("wand staff orb scepter runefocus"),
            ids("", 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)};
    private static int group, product = PIECES[0][0], tier; // kept for the next piece

    private final UiKit.Anim a = new UiKit.Anim();
    private final Map<Item, List<Smithing.Need>> needs = new HashMap<Item, List<Smithing.Need>>();
    private final BlockPos forge;
    private int x0, y0;

    GuiSmith(String json) {
        this.forge = BlockPos.fromLong(Long.parseLong(new JsonParser().parse(json).getAsJsonObject().get("pos").getAsString()));
    }

    /** Weapon types by name, then the others by their place in Smithing's list. */
    private static int[] ids(String names, int... others) {
        String[] n = names.isEmpty() ? new String[0] : names.split(" ");
        int[] out = new int[n.length + others.length];
        for (int i = 0; i < out.length; ++i) {
            out[i] = i < n.length ? Armory.typeIndex(n[i]) : Smithing.weapons() + others[i - n.length];
        }
        return out;
    }

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = (this.height - H) / 2;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static int tierOf(int product) {
        return Smithing.tiered(product) ? tier : 0;
    }

    private static Item item(int product) {
        return Smithing.item(product, tierOf(product));
    }

    private List<Smithing.Need> needs(int product) {
        return this.needs.computeIfAbsent(item(product), Smithing::needs);
    }

    private boolean affordable(int product) {
        return !this.needs(product).isEmpty() && (this.mc.player.capabilities.isCreativeMode || Smithing.plan(this.mc.player, this.needs(product), 0) != null);
    }

    // ================================================================ where things are

    private int cellX(int i) {
        return this.x0 + 12 + i % 4 * 40;
    }

    private int cellY(int i) {
        return this.y0 + 64 + i / 4 * 38;
    }

    private int groupX(int g) {
        return this.x0 + 12 + g * 23;
    }

    private int tierX(int t) {
        return this.x0 + 186 + t * 44;
    }

    private boolean overStart(int mx, int my) {
        return UiKit.in(mx, my, this.x0 + 186, this.y0 + 206, 174, 22);
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        float k = UiKit.fit(this, W, H);
        int mx = UiKit.fitX(this, k, rawX), my = UiKit.fitY(this, k, rawY);
        if (button != 0) {
            return;
        }
        for (int g = 0; g < GROUP.length; ++g) {
            if (g != group && UiKit.in(mx, my, this.groupX(g), this.y0 + 27, 22, 22)) {
                group = g;
                product = PIECES[g][0];
                UiKit.click();
                return;
            }
        }
        for (int i = 0; i < PIECES[group].length; ++i) {
            if (UiKit.in(mx, my, this.cellX(i), this.cellY(i), 38, 36)) {
                product = PIECES[group][i];
                UiKit.click();
            }
        }
        for (int t = 0; t < Armory.TIER.length && Smithing.tiered(product); ++t) {
            if (UiKit.in(mx, my, this.tierX(t), this.y0 + 84, 42, 15)) {
                tier = t;
                UiKit.click();
            }
        }
        if (this.overStart(mx, my) && this.affordable(product)) {
            UiKit.click();
            SkillNet.NET.sendToServer(new SkillNet.MsgSmith(this.forge, product, tierOf(product)));
            this.mc.displayGuiScreen(null);
        }
    }

    // ================================================================ drawing

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        this.drawDefaultBackground();
        this.a.frame();
        float k = UiKit.fit(this, W, H);
        int mx = UiKit.fitX(this, k, rawX), my = UiKit.fitY(this, k, rawY);
        UiKit.beginFit(this, k);
        UiKit.beginOpen(this.a, this.width / 2, this.height / 2);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "CHOOSE A PIECE TO FORGE");
        List<String> tip = this.drawChoice(mx, my), tip2 = this.drawPiece(mx, my);
        UiKit.endOpen();
        UiKit.endOpen();
        GlStateManager.enableDepth();
        if (tip != null || tip2 != null) {
            this.drawHoveringText(tip != null ? tip : tip2, rawX, rawY);
        }
    }

    private void text(String s, int x, int y) {
        this.fontRenderer.drawStringWithShadow(s, x, y, 0xFFFFFF);
    }

    private void centre(String s, int cx, int y) {
        this.text(s, cx - this.fontRenderer.getStringWidth(s) / 2, y);
    }

    /** A light slot: the weapons are dark and must stand out from it. */
    private void slot(int x, int y, int w, int h, boolean on, float hover) {
        UiKit.rect(x, y, x + w, y + h, on ? 0xFFFFD858 : UiKit.blend(0xFF1A1511, 0xFFB89A5C, hover));
        UiKit.rect(x + 1, y + 1, x + w - 1, y + h - 1, on ? 0xFF7A6232 : UiKit.blend(0xFF4A4137, 0xFF665A4A, hover));
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, on ? 0xFFA58747 : UiKit.blend(0xFF5E5346, 0xFF7E705C, hover));
    }

    private void itemAt(ItemStack s, float cx, float cy, float scale) {
        GlStateManager.enableDepth();
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        UiKit.item(this.itemRender, s, -8, -8);
        GlStateManager.popMatrix();
        GlStateManager.disableDepth(); // what follows goes over the item
    }

    private List<String> drawChoice(int mx, int my) {
        List<String> tip = null;
        for (int g = 0; g < GROUP.length; ++g) {
            boolean hov = UiKit.in(mx, my, this.groupX(g), this.y0 + 27, 22, 22);
            this.slot(this.groupX(g), this.y0 + 27, 22, 22, g == group, this.a.to("g" + g, hov ? 1.0f : 0.0f, 18.0f));
            this.itemAt(new ItemStack(Smithing.item(PIECES[g][0], 0)), this.groupX(g) + 11, this.y0 + 38, 1.0f);
            tip = hov ? Arrays.asList(GROUP[g]) : tip;
        }
        this.text("\u00a7e" + GROUP[group], this.x0 + 12, this.y0 + 53);
        for (int i = 0; i < PIECES[group].length; ++i) {
            int id = PIECES[group][i], x = this.cellX(i), y = this.cellY(i);
            boolean hov = UiKit.in(mx, my, x, y, 38, 36), ok = this.affordable(id);
            float h = this.a.to("c" + i, hov ? 1.0f : 0.0f, 18.0f);
            this.slot(x, y, 38, 36, id == product, h);
            this.itemAt(new ItemStack(item(id)), x + 19, y + 18, 1.9f + 0.15f * h);
            if (ok) {
                UiKit.rect(x + 31, y + 3, x + 35, y + 7, 0xFF1E5A1E);
                UiKit.rect(x + 32, y + 4, x + 34, y + 6, 0xFF6CF06C);
            }
            tip = hov ? Arrays.asList(new ItemStack(item(id)).getDisplayName(), ok ? "\u00a7aYou have the materials" : "\u00a77You are missing materials") : tip;
        }
        // ---- what timing is worth
        this.text("\u00a77Good timing, good quality:", this.x0 + 12, this.y0 + 184);
        for (int g = 0; g < Smithing.GRADE.length; ++g) {
            int x = this.x0 + 12 + g * 32, y = this.y0 + 196, fill = 0;
            UiKit.rect(x, y, x + 30, y + 14, 0xFF000000);
            for (int q = 0; q <= Gear.LEGENDARY; ++q) {
                int w = Math.round(28.0f * Smithing.ODDS[g][q] / 100.0f);
                UiKit.rect(x + 1 + fill, y + 1, Math.min(x + 29, x + 1 + fill + w), y + 13, UiKit.blend(0xFF000000 | QUALITY_RGB[q], 0xFF000000, 0.15f));
                fill += w;
            }
            this.centre("\u00a78" + (g == 0 ? "0%" : Math.round(Smithing.GRADE_AT[g] * 100.0f) + "%"), x + 15, y + 17);
            if (UiKit.in(mx, my, x, y, 30, 26)) {
                tip = new ArrayList<String>();
                tip.add("\u00a7e" + Smithing.GRADE[g] + " work \u00a77(" + Math.round(Smithing.GRADE_AT[g] * 100.0f) + "% or better)");
                for (int q = Gear.LEGENDARY; q >= 0; --q) {
                    if (Smithing.ODDS[g][q] > 0) {
                        tip.add(Gear.QUALITY_COLOR[q] + Gear.QUALITY[q] + " \u00a77" + Smithing.ODDS[g][q] + "%");
                    }
                }
            }
        }
        return tip;
    }

    private List<String> drawPiece(int mx, int my) {
        List<String> tip = null;
        int rx = this.x0 + 186;
        ItemStack made = new ItemStack(item(product));
        this.slot(rx, this.y0 + 27, 52, 52, false, 0.0f);
        this.itemAt(made, rx + 26, this.y0 + 53, 2.8f);
        List<String> name = this.fontRenderer.listFormattedStringToWidth(made.getDisplayName(), 114);
        for (int i = 0; i < Math.min(2, name.size()); ++i) {
            this.text("\u00a7f" + name.get(i), rx + 60, this.y0 + 30 + i * 10);
        }
        this.text("\u00a77Up to " + Gear.QUALITY_COLOR[4] + Gear.QUALITY[4], rx + 60, this.y0 + 56);
        this.text("\u00a78Crafted: " + Gear.QUALITY[1], rx + 60, this.y0 + 67);
        for (int t = 0; t < Armory.TIER.length && Smithing.tiered(product); ++t) {
            boolean hov = UiKit.in(mx, my, this.tierX(t), this.y0 + 84, 42, 15);
            this.slot(this.tierX(t), this.y0 + 84, 42, 15, t == tier, this.a.to("t" + t, hov ? 1.0f : 0.0f, 18.0f));
            this.centre((t == tier ? "\u00a7f" : "\u00a77") + (t == 3 ? "Soul" : Armory.TIER_NAME[t]), this.tierX(t) + 21, this.y0 + 88);
            tip = hov ? Arrays.asList("\u00a7e" + Armory.TIER_NAME[t] + " tier", "\u00a77Better tiers are harder to time.") : tip;
        }
        if (!Smithing.tiered(product)) {
            this.text("\u00a78This piece has one tier", rx, this.y0 + 88);
        }
        this.text("\u00a7eMaterials", rx, this.y0 + 104);
        boolean free = this.mc.player.capabilities.isCreativeMode;
        StringBuilder missing = new StringBuilder();
        for (int i = 0; i < this.needs(product).size(); ++i) {
            Smithing.Need n = this.needs(product).get(i);
            int x = rx + i * 19, y = this.y0 + 114, c = 0;
            for (ItemStack s : this.mc.player.inventory.mainInventory) {
                c += !s.isEmpty() && n.in.apply(s) ? s.getCount() : 0;
            }
            boolean ok = free || c >= n.count;
            UiKit.rect(x, y, x + 18, y + 18, ok ? 0xFF4E9A4E : 0xFFB04434);
            UiKit.rect(x + 1, y + 1, x + 17, y + 17, 0xFF4A4137);
            this.itemAt(n.show, x + 9, y + 9, 1.0f);
            if (n.count > 1 || !ok) {
                String s = String.valueOf(n.count);
                this.fontRenderer.drawStringWithShadow(s, x + 18 - this.fontRenderer.getStringWidth(s), y + 10, ok ? 0xFFFFFF : 0xFF7060);
            }
            if (!ok) {
                missing.append(missing.length() == 0 ? "" : ", ").append(n.count - c).append(" ").append(n.show.getDisplayName());
            }
            tip = UiKit.in(mx, my, x, y, 18, 18) ? Arrays.asList(n.show.getDisplayName(), (ok ? "\u00a7a" : "\u00a7c") + "You have " + c + " of " + n.count) : tip;
        }
        this.text(missing.length() > 0 ? UiKit.fit(this.fontRenderer, "\u00a7cMissing ", missing.toString(), 174) : "\u00a7aYou have everything", rx, this.y0 + 135);
        // ---- what comes next, out there
        String[] how = {"Heat: take it out on gold", "Hammer it 6 times, on the ring", "Quench: pull it out on gold"};
        for (int i = 0; i < 3; ++i) {
            this.itemAt(new ItemStack(SmithStation.BLOCKS[i]), rx + 8, this.y0 + 157 + i * 17, 1.0f);
            this.text("\u00a77" + how[i], rx + 21, this.y0 + 153 + i * 17);
        }
        boolean go = this.affordable(product);
        UiKit.button(this.fontRenderer, rx, this.y0 + 206, 174, 22, go ? "Put it in the fire" : "Missing materials", go, this.a.to("go", go && this.overStart(mx, my) ? 1.0f : 0.0f, 18.0f), 0xE5733C);
        return tip;
    }
}
