package com.imba.undyingarcana;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

@SideOnly(Side.CLIENT)
public class GuiForge extends GuiScreen {
    private static final int W = 356;
    private static final int H = 236;
    private static final int PER_ROW = 15;
    private static final int ROWS = 2;
    private static final int[] QRGB = new int[]{0xFFFFFF, 0x55FF55, 0x5555FF, 0xAA00AA, 0xFFAA00, 0xFF5555};
    private static final int[] BTRGB = new int[]{0xC8A860, 0x68D8FF, 0xFFD860};
    private static final String[] TABS = new String[]{"Forge", "Combine", "Reroll", "Reforge", "Breakthrough"};
    private final UiKit.Anim a = new UiKit.Anim();
    private final List<Integer> sel = new ArrayList<Integer>();
    private int x0;
    private int y0;
    private int tab;
    private int scroll;
    private boolean inited;

    @Override
    public void initGui() {
        this.x0 = (this.width - W) / 2;
        this.y0 = (this.height - H) / 2;
        SkillNet.NET.sendToServer(new SkillNet.MsgAct(39, 0, ""));
        if (!this.inited) {
            this.inited = true;
            ItemStack held = this.mc.player.getHeldItemMainhand();
            if (WeaponLevel.levelable(held) && WeaponLevel.level(held) >= WeaponLevel.MAX && WeaponLevel.breakthrough(held) < WeaponLevel.MAX_BT) {
                this.tab = 4;
                this.sel.clear();
                this.sel.add(this.mc.player.inventory.currentItem);
            } else if (Gear.affixable(held) && Gear.rolled(held)) {
                this.tab = 3;
            } else if (Relics.isRelic(held) && Gear.rolled(held)) {
                this.tab = 1;
            } else {
                this.tab = 0;
            }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private float fitScale() {
        return UiKit.fit(this, W, H);
    }

    private int unscaleX(int mx) {
        return Math.round(this.width / 2.0f + (mx - this.width / 2.0f) / this.fitScale());
    }

    private int unscaleY(int my) {
        return Math.round(this.height / 2.0f + (my - this.height / 2.0f) / this.fitScale());
    }

    private List<Integer> relics() {
        ArrayList<Integer> out = new ArrayList<Integer>();
        for (int i = 0; i < this.mc.player.inventory.mainInventory.size(); ++i) {
            ItemStack s = this.mc.player.inventory.getStackInSlot(i);
            if (!this.valid(s)) continue;
            out.add(i);
        }
        return out;
    }

    /** Relics or weapons for Combine (1), relics for Reroll (2), weapons or relics for Reforge (3), Lv 10 weapons for Breakthrough (4). */
    private boolean valid(ItemStack s) {
        if (this.tab == 0) {
            return false;
        }
        if (this.tab == 1) {
            return RelicAltar.combinable(s);
        }
        if (this.tab == 3) {
            return RelicAltar.reforgeable(s);
        }
        if (this.tab == 4) {
            return RelicAltar.breakthroughEligible(s);
        }
        return Relics.isRelic(s) && Gear.rolled(s);
    }

    private int shardCount() {
        return RelicAltar.countItem(this.mc.player, ModItems.RELIC_SHARD);
    }

    private int coreCount() {
        return RelicAltar.countItem(this.mc.player, ModItems.MYTHIC_CORE);
    }

    private int essenceCount() {
        return RelicAltar.countItem(this.mc.player, ModItems.CALAMITY_ESSENCE);
    }

    private boolean hasShard() {
        return this.shardCount() > 0;
    }

    private int maxScroll(int count) {
        return Math.max(0, (count + PER_ROW - 1) / PER_ROW - ROWS);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            int ms = this.maxScroll(this.relics().size());
            this.scroll = Math.max(0, Math.min(ms, this.scroll + (d > 0 ? -1 : 1)));
        }
    }

    private ItemStack at(int slot) {
        return slot >= 0 && slot < this.mc.player.inventory.mainInventory.size()
                ? this.mc.player.inventory.getStackInSlot(slot)
                : ItemStack.EMPTY;
    }

    private int tabX(int t) {
        int x = this.x0 + 12;
        for (int i = 0; i < t; ++i) {
            x += this.fontRenderer.getStringWidth(TABS[i]) + 14;
        }
        return x;
    }

    private int cellX(int i) {
        return this.x0 + 12 + i % PER_ROW * 22;
    }

    private int cellY(int i) {
        return this.y0 + 60 + i / PER_ROW * 22;
    }

    private int innerY() {
        return this.y0 + 108;
    }

    private void clean() {
        this.sel.removeIf(s -> !this.valid(this.at(s)));
        if (!this.sel.isEmpty() && this.tab == 1) {
            ItemStack first = this.at(this.sel.get(0));
            int q = Gear.quality(first);
            this.sel.removeIf(s -> Gear.quality(this.at(s)) != q || !RelicAltar.sameKind(first, this.at(s)));
        }
        if (this.tab == 4 && this.sel.isEmpty()) {
            List<Integer> elig = this.relics();
            if (!elig.isEmpty()) {
                this.sel.add(elig.get(0));
            }
        }
    }

    private int cost() {
        if (this.tab == 0 || this.sel.isEmpty()) {
            return 0;
        }
        ItemStack s = this.at(this.sel.get(0));
        if (this.tab == 4) {
            if (Relics.isRelic(s)) {
                int aw = RelicAltar.relicAwakenTier(s);
                return aw >= RelicAltar.MAX_RELIC_AWAKEN ? 0 : RelicAltar.R_AWAKEN_COINS[aw];
            }
            int bt = WeaponLevel.breakthrough(s);
            return bt >= WeaponLevel.MAX_BT ? 0 : RelicAltar.BT_COINS[bt];
        }
        int q = Gear.quality(s);
        if (this.tab == 3) {
            return RelicAltar.reforgeCost(s);
        }
        return this.tab == 1 ? RelicAltar.COMBINE_COST[Math.min(Gear.MYTHIC, q + 1)] : RelicAltar.rerollCost(q);
    }

    private boolean canAct() {
        boolean free = this.mc.player.capabilities.isCreativeMode;
        if (this.tab == 0) {
            return free || this.shardCount() >= 8;
        }
        if (this.sel.isEmpty()) {
            return false;
        }
        ItemStack s = this.at(this.sel.get(0));
        if (this.tab == 4) {
            if (Relics.isRelic(s)) {
                int aw = RelicAltar.relicAwakenTier(s);
                if (aw >= RelicAltar.MAX_RELIC_AWAKEN) {
                    return false;
                }
                if (free) {
                    return true;
                }
                return this.coreCount() >= RelicAltar.R_AWAKEN_CORES[aw]
                        && this.shardCount() >= RelicAltar.R_AWAKEN_SHARDS[aw]
                        && Coins.count(this.mc.player) >= RelicAltar.R_AWAKEN_COINS[aw]
                        && this.essenceCount() >= RelicAltar.R_AWAKEN_ESSENCE[aw];
            }
            int bt = WeaponLevel.breakthrough(s);
            if (bt >= WeaponLevel.MAX_BT) {
                return false;
            }
            if (free) {
                return true;
            }
            return this.coreCount() >= RelicAltar.BT_CORES[bt]
                    && this.shardCount() >= RelicAltar.BT_SHARDS[bt]
                    && Coins.count(this.mc.player) >= RelicAltar.BT_COINS[bt]
                    && GuiBestiary.totalKills() >= RelicAltar.BT_BOSS_KILLS[bt];
        }
        boolean rich = Coins.count(this.mc.player) >= this.cost() || free;
        if (this.tab == 1) {
            int q = Gear.quality(s);
            return this.sel.size() == 3 && q < Gear.MYTHIC && rich && (q < Gear.LEGENDARY || free || this.coreCount() >= RelicAltar.COMBINE_MYTHIC_CORES);
        }
        if (this.tab == 3) {
            return rich && (free || this.hasShard()) && (!Relics.isRelic(s) || RelicAltar.reforgeChance(s) > 0);
        }
        return !Relics.sameKind(Relics.defOf(s)).isEmpty() && rich;
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = unscaleX(rawX);
        int my = unscaleY(rawY);
        super.mouseClicked(mx, my, button);
        if (button != 0 || this.a.openT(0.28f) < 1.0f) {
            return;
        }
        this.clean();
        for (int t = 0; t < TABS.length; ++t) {
            if (t == this.tab || !UiKit.in(mx, my, this.tabX(t) - 2, this.y0 + 28, this.fontRenderer.getStringWidth(TABS[t]) + 4, 14)) continue;
            this.tab = t;
            this.sel.clear();
            this.scroll = 0;
            this.clean();
            UiKit.click();
            return;
        }
        List<Integer> rs = this.relics();
        int maxS = this.maxScroll(rs.size());
        if (this.scroll > maxS) {
            this.scroll = maxS;
        }
        int start = this.scroll * PER_ROW;
        for (int i = 0; i + start < rs.size() && i < PER_ROW * ROWS; ++i) {
            if (!UiKit.in(mx, my, this.cellX(i), this.cellY(i), 18, 18)) continue;
            int slot = rs.get(i + start);
            if (this.tab == 4) {
                this.sel.clear();
                this.sel.add(slot);
            } else if (this.sel.contains(slot)) {
                this.sel.remove((Object) slot);
            } else if (this.tab >= 2) {
                this.sel.clear();
                this.sel.add(slot);
            } else if (this.sel.isEmpty() || Gear.quality(this.at(slot)) != Gear.quality(this.at(this.sel.get(0))) || !RelicAltar.sameKind(this.at(slot), this.at(this.sel.get(0)))) {
                this.sel.clear();
                this.sel.add(slot);
            } else if (this.sel.size() < 3) {
                this.sel.add(slot);
            }
            UiKit.click();
            return;
        }
        int iy = this.innerY();
        if (this.tab == 4) {
            int bx = this.x0 + 124;
            int by = iy + 93;
            int bw = W - 140;
            if (UiKit.in(mx, my, bx, by, bw, 18) && this.canAct()) {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(9, this.sel.get(0), 0));
                UiKit.click();
            }
            return;
        }
        int by = iy + 92;
        if (UiKit.in(mx, my, this.x0 + 16, by, 146, 16) && this.canAct()) {
            if (this.tab == 0) {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(8, 0, 0));
            } else if (this.tab == 1) {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(5, this.sel.get(0), this.sel.get(1) | this.sel.get(2) << 8));
            } else {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(this.tab == 3 ? 7 : 6, this.sel.get(0), 0));
            }
            if (this.tab != 3) { // a reforged item stays picked: it often takes a few tries
                this.sel.clear();
            }
            UiKit.click();
        }
    }

    private void slot(int x, int y, ItemStack s, int q) {
        UiKit.inset(x, y, 24, 24, -435418616);
        GuiForge.frameRect(x, y, 24, 24, 0xFF000000 | QRGB[q]);
        if (!s.isEmpty()) {
            this.drawGradientRect(x + 1, y + 1, x + 23, y + 23, 0x10000000 | QRGB[q], 0x48000000 | QRGB[q]);
            UiKit.magicCircle(1, x + 12, y + 12, 14.0f, this.a.time() * 0.6f, 0x60000000 | QRGB[q]);
            GlStateManager.enableBlend();
            UiKit.item(this.itemRender, s, x + 4, y + 4);
        }
    }

    @Override
    public void drawScreen(int rawX, int rawY, float pt) {
        this.a.frame();
        this.clean();
        int mx = unscaleX(rawX);
        int my = unscaleY(rawY);
        float k = this.fitScale();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(0, 0, this.width, this.height, dim << 24, dim + 16 << 24);

        GlStateManager.pushMatrix();
        if (k < 0.999f) {
            GlStateManager.translate(this.width / 2.0f, this.height / 2.0f, 0.0f);
            GlStateManager.scale(k, k, 1.0f);
            GlStateManager.translate(-this.width / 2.0f, -this.height / 2.0f, 0.0f);
        }
        UiKit.beginOpen(this.a, this.x0 + W / 2, this.y0 + H / 2);
        UiKit.panel(this.x0, this.y0, W, H);
        UiKit.header(this.fontRenderer, this.x0, this.y0, W, "RELIC ALTAR");

        // Top-right currency & material counters
        String cs = String.format("%,d", Coins.count(this.mc.player));
        int cw = this.fontRenderer.getStringWidth(cs);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), this.x0 + W - 30 - cw, this.y0 + 4);
        this.fontRenderer.drawStringWithShadow(cs, this.x0 + W - 12 - cw, this.y0 + 9, 16765008);

        String ss = String.valueOf(this.shardCount());
        int sw = this.fontRenderer.getStringWidth(ss);
        int sx = this.x0 + W - 40 - cw - sw;
        UiKit.item(this.itemRender, new ItemStack(ModItems.RELIC_SHARD), sx - 18, this.y0 + 4);
        this.fontRenderer.drawStringWithShadow(ss, sx, this.y0 + 9, 0xD88CFF);

        String ms = String.valueOf(this.coreCount());
        int mw = this.fontRenderer.getStringWidth(ms);
        int mcx = sx - 28 - mw;
        UiKit.item(this.itemRender, new ItemStack(ModItems.MYTHIC_CORE), mcx - 18, this.y0 + 4);
        this.fontRenderer.drawStringWithShadow(ms, mcx, this.y0 + 9, 0xFFCC66);

        // Tabs
        for (int t = 0; t < TABS.length; ++t) {
            int tx = this.tabX(t);
            boolean h = UiKit.in(mx, my, tx - 2, this.y0 + 28, this.fontRenderer.getStringWidth(TABS[t]) + 4, 14);
            int col = t == this.tab ? (t == 4 ? 0xFFE888 : 16769930) : (h ? 11049080 : 9208688);
            this.fontRenderer.drawStringWithShadow(TABS[t], tx, this.y0 + 30, col);
        }
        float ux = this.a.to("tabx", this.tabX(this.tab) - 1, 18.0f);
        float uw = this.a.to("tabw", this.fontRenderer.getStringWidth(TABS[this.tab]) + 1, 18.0f);
        int ux0 = Math.round(ux);
        int ux1 = Math.round(ux + uw);
        UiKit.rect(ux0, this.y0 + 40, ux1, this.y0 + 42, -2052032);
        UiKit.rect(ux0 + 1, this.y0 + 40, ux1 - 1, this.y0 + 41, -7286);
        this.drawGradientRect(ux0, this.y0 + 34, ux1, this.y0 + 40, 14725184, 820031552);

        String sub = this.tab == 0 ? "Convert Relic Shards into Relics"
                : (this.tab == 4 ? "Lv 10 Weapons & Relics (Ascend / Awaken)"
                : (this.tab == 3 ? "Your weapons"
                : (this.tab == 1 ? "Your relics and weapons" : "Your relics")));
        this.fontRenderer.drawString(sub, this.x0 + 12, this.y0 + 48, 9208688);

        List<Integer> rs = this.relics();
        int maxS = this.maxScroll(rs.size());
        if (this.scroll > maxS) {
            this.scroll = maxS;
        }
        if (this.tab == 4) {
            String bk = "Bosses Slain: " + GuiBestiary.totalKills();
            this.fontRenderer.drawString(bk, this.x0 + W - 12 - this.fontRenderer.getStringWidth(bk), this.y0 + 48, 0xB8A888);
        } else if (maxS > 0) {
            String pg = "Scroll (" + (this.scroll + 1) + "/" + (maxS + 1) + ")";
            this.fontRenderer.drawString(pg, this.x0 + W - 12 - this.fontRenderer.getStringWidth(pg), this.y0 + 48, 8022608);
        }

        int start = this.scroll * PER_ROW;
        List<String> tip = null;
        if (this.tab == 0) {
            int shards = this.shardCount();
            UiKit.inset(this.x0 + 10, this.y0 + 60, W - 20, 42, -670168054);
            UiKit.item(this.itemRender, new ItemStack(ModItems.RELIC_SHARD), this.x0 + 18, this.y0 + 72);
            this.fontRenderer.drawStringWithShadow("Relic Shards held: " + shards + " / 8 needed", this.x0 + 40, this.y0 + 68, shards >= 8 || this.mc.player.capabilities.isCreativeMode ? 0x90FF90 : 0xFF9090);
            this.fontRenderer.drawString("Tip: Shift + Right-Click altar with shards to quick-forge.", this.x0 + 40, this.y0 + 82, 8022608);
        } else {
            for (int i = 0; i + start < rs.size() && i < PER_ROW * ROWS; ++i) {
                int x = this.cellX(i);
                int y = this.cellY(i);
                int slot = rs.get(i + start);
                ItemStack s = this.at(slot);
                boolean isRel = Relics.isRelic(s);
                int tier4 = isRel ? RelicAltar.relicAwakenTier(s) : WeaponLevel.breakthrough(s);
                int accent = this.tab == 4 ? BTRGB[tier4] : QRGB[Gear.quality(s)];
                boolean on = this.sel.contains(slot);
                float hv = this.a.to("rc" + slot, on ? 1.0f : (UiKit.in(mx, my, x, y, 18, 18) ? 0.6f : 0.0f), 18.0f);
                this.drawGradientRect(x, y, x + 18, y + 18, -15067890, UiKit.blend(-15067890, 0xFF000000 | accent, 0.18f + 0.28f * hv));
                GuiForge.frameRect(x, y, 18, 18, 0xFF000000 | accent);
                if (hv > 0.02f) {
                    UiKit.magicCircle(on ? 0 : 1, x + 9, y + 9, 11.0f + 2.0f * hv, this.a.time() * (on ? 1.2f : 0.6f), Math.round(128.0f * hv) << 24 | accent);
                    GlStateManager.enableBlend();
                }
                UiKit.item(this.itemRender, s, x + 1, y + 1);
                if (this.tab == 4) {
                    String rom = isRel ? RelicAltar.R_AWAKEN_ROMAN[tier4] : WeaponLevel.BT_ROMAN[tier4];
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(x + 17 - this.fontRenderer.getStringWidth(rom) * 0.65f, y + 1, 200.0f);
                    GlStateManager.scale(0.65f, 0.65f, 1.0f);
                    this.fontRenderer.drawStringWithShadow(rom, 0, 0, tier4 >= 2 ? 0xFFE866 : (tier4 == 1 ? 0x78E4FF : 0xDCD4C0));
                    GlStateManager.popMatrix();
                }
                if (on) {
                    UiKit.rect(x, y + 19, x + 18, y + 21, -2052032);
                }
                if (!UiKit.in(mx, my, x, y, 18, 18)) continue;
                tip = this.getItemToolTip(s);
            }
            if (rs.isEmpty()) {
                String emptyMsg = this.tab == 4
                        ? "No Lv 10 weapons or Relics in inventory."
                        : (this.tab == 3 ? "No weapons or relics in your inventory." : "No relics in your inventory.");
                this.fontRenderer.drawString(emptyMsg, this.x0 + 12, this.y0 + 66, 8022608);
            }
        }

        int iy = this.innerY();
        UiKit.inset(this.x0 + 10, iy, W - 20, 118, -670168054);
        if (this.tab == 4) {
            this.drawBreakthrough(iy, mx, my);
        } else {
            float ready = this.a.to("ready", this.canAct() ? 1.0f : 0.0f, 8.0f);
            float pulse = 0.85f + 0.15f * (float) Math.sin(this.a.time() * 3.0f);
            int fx = this.tab == 1 ? this.x0 + 156 : this.x0 + 32;
            UiKit.magicCircle(0, fx, iy + 22, 30.0f, this.a.time() * (0.15f + 0.5f * ready), Math.round((34.0f + 96.0f * ready) * pulse) << 24 | 0xE0B040);
            UiKit.magicCircle(1, fx, iy + 22, 19.0f, -this.a.time() * (0.25f + 0.7f * ready), Math.round((24.0f + 80.0f * ready) * pulse) << 24 | 0xB070FF);
            if (this.tab == 0) {
                this.drawForge(iy);
            } else if (this.tab == 1) {
                this.drawCombine(iy);
            } else if (this.tab == 3) {
                this.drawReforge(iy);
            } else {
                this.drawReroll(iy);
            }
            boolean bh = UiKit.in(mx, my, this.x0 + 16, iy + 92, 146, 16);
            String label = this.tab == 0 ? "Forge Relic (8)" : TABS[this.tab] + (this.sel.isEmpty() ? "" : " (" + this.cost() + ")");
            UiKit.button(this.fontRenderer, this.x0 + 16, iy + 92, 146, 16, label, this.canAct(), this.a.to("act", bh && this.canAct() ? 1.0f : 0.0f, 20.0f), 14725184);
        }

        UiKit.endOpen();
        GlStateManager.popMatrix();
        super.drawScreen(rawX, rawY, pt);
        if (tip != null && this.a.openT(0.28f) >= 1.0f) {
            this.drawHoveringText(tip, rawX, rawY);
        }
    }

    private void drawBreakthrough(int iy, int mx, int my) {
        int px = this.x0 + 62;
        int py = iy + 46;
        float ready = this.a.to("btready", this.canAct() ? 1.0f : 0.0f, 8.0f);
        float pulse = 0.85f + 0.15f * (float) Math.sin(this.a.time() * 3.0f);
        // Subtle radial stage on the left
        this.drawGradientRect(this.x0 + 12, iy + 2, this.x0 + 114, iy + 116, 0x20000000, 0x45120D08);
        UiKit.rect(this.x0 + 115, iy + 8, this.x0 + 116, iy + 110, 0xFF3A3226);

        if (this.sel.isEmpty()) {
            UiKit.magicCircle(0, px, py, 30.0f, this.a.time() * 0.2f, 0x35C8A048);
            this.fontRenderer.drawString("Select Gear", px - this.fontRenderer.getStringWidth("Select Gear") / 2, py - 4, 0x7A7262);
            int rx = this.x0 + 124;
            this.fontRenderer.drawStringWithShadow("BREAKTHROUGH & RELIC AWAKENING", rx, iy + 14, 0xF0D080);
            this.fontRenderer.drawString("Ascend Lv 10 Weapons to Tier II/III Domains,", rx, iy + 28, 0xA89E8E);
            this.fontRenderer.drawString("or Awaken Relics to Tier I / II Transcendent:", rx, iy + 38, 0xA89E8E);
            this.fontRenderer.drawString("\u00a7bRelic Awakened (I): \u00a77+25% Stats, +4 HP, +25 Mana", rx, iy + 54, 0xFFFFFF);
            this.fontRenderer.drawString("\u00a76Relic Transcendent (II): \u00a77+55% Stats, +8 HP, +5% Crit", rx, iy + 66, 0xFFFFFF);
            UiKit.button(this.fontRenderer, rx, iy + 93, W - 140, 18, "SELECT WEAPON OR RELIC", false, 0.0f, 0xD8A840);
            return;
        }

        ItemStack s = this.at(this.sel.get(0));
        if (Relics.isRelic(s)) {
            this.drawRelicAwakening(iy, mx, my, s, px, py, ready, pulse);
            return;
        }
        int bt = WeaponLevel.breakthrough(s);
        int realm = RelicAltar.linkedRealm(s);
        int rcol = DomainCatalog.ACCENT_RGB[realm];
        int ringCol = bt >= 2 ? 0xFFD860 : (bt == 1 ? 0x70D8FF : 0xE6B84C);

        UiKit.magicCircle(0, px, py, 32.0f, this.a.time() * (0.22f + 0.55f * ready), Math.round((56.0f + 100.0f * ready) * pulse) << 24 | ringCol);
        UiKit.magicCircle(1, px, py, 21.0f, -this.a.time() * (0.35f + 0.65f * ready), Math.round((40.0f + 78.0f * ready) * pulse) << 24 | rcol);
        GlStateManager.enableBlend();

        // Hero weapon centered inside the ritual circle
        GlStateManager.pushMatrix();
        GlStateManager.translate(px - 14.0f, py - 14.0f, 0.0f);
        GlStateManager.scale(1.75f, 1.75f, 1.0f);
        UiKit.item(this.itemRender, s, 0, 0);
        GlStateManager.popMatrix();

        String tierPill = bt >= WeaponLevel.MAX_BT
                ? "\u2726 TIER III SOVEREIGN"
                : "TIER " + WeaponLevel.BT_ROMAN[bt] + " \u2192 " + WeaponLevel.BT_ROMAN[bt + 1];
        int pw = this.fontRenderer.getStringWidth(tierPill);
        UiKit.rect(px - pw / 2 - 4, iy + 83, px + pw / 2 + 4, iy + 94, 0xA016120C);
        this.fontRenderer.drawStringWithShadow(tierPill, px - pw / 2, iy + 85, bt >= 2 ? 0xFFE678 : 0xF4D484);

        String rShort = UiKit.fit(this.fontRenderer, "", DomainCatalog.NAME[realm], 98);
        this.fontRenderer.drawString(rShort, px - this.fontRenderer.getStringWidth(rShort) / 2, iy + 99, rcol);

        // Right Editorial Stage
        int rx = this.x0 + 124;
        int rw = W - 140;
        String title = UiKit.fit(this.fontRenderer, "\u00a7l", s.getDisplayName(), rw - 68);
        this.fontRenderer.drawStringWithShadow(title, rx, iy + 8, 0xFFE8A0);
        String nextBadge = bt >= WeaponLevel.MAX_BT ? "\u00a76\u2726 MAXED" : "\u00a7e\u2726 " + WeaponLevel.BT_NAME[bt + 1];
        this.fontRenderer.drawStringWithShadow(nextBadge, rx + rw - this.fontRenderer.getStringWidth(nextBadge), iy + 8, 0xFFFFFF);

        int curTier = bt + 1;
        int nxtTier = Math.min(3, bt + 2);
        int curDmg = 18 + bt * 10;
        int nxtDmg = 18 + Math.min(2, bt + 1) * 10;
        int curR = DomainCatalog.radiusForTier(curTier);
        int nxtR = DomainCatalog.radiusForTier(nxtTier);
        int curDur = DomainCatalog.durationForTier(curTier);
        int nxtDur = DomainCatalog.durationForTier(nxtTier);
        int curCd = DomainCatalog.cooldownForTier(curTier);
        int nxtCd = DomainCatalog.cooldownForTier(nxtTier);
        int curCl = DomainCatalog.tierClashPct(curTier);
        int nxtCl = DomainCatalog.tierClashPct(nxtTier);

        int sy = iy + 22;
        if (bt >= WeaponLevel.MAX_BT) {
            this.fontRenderer.drawString("\u00a77Weapon Bonus:", rx, sy, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow("\u00a76+" + curDmg + "% total damage (+20% Sovereign)", rx + 76, sy, 0xFFFFFF);
            this.fontRenderer.drawString("\u00a77Domain Radius:", rx, sy + 11, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow("\u00a7b" + curR + " blocks \u00a77(Tier III Sovereign)", rx + 76, sy + 11, 0xFFFFFF);
            this.fontRenderer.drawString("\u00a77Duration / CD:", rx, sy + 22, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow("\u00a7e" + curDur + "s active \u00b7 " + curCd + "s cooldown", rx + 76, sy + 22, 0xFFFFFF);
            this.fontRenderer.drawString("\u00a77Clash & World:", rx, sy + 33, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow("\u00a7a" + curCl + "% Clash \u00b7 Full World Physics", rx + 76, sy + 33, 0xFFFFFF);
            this.fontRenderer.drawString("\u00a77This weapon has attained the pinnacle of mastery.", rx, iy + 72, 0xFFFFFF);
            UiKit.button(this.fontRenderer, rx, iy + 93, rw, 18, "\u2726 SOVEREIGN MAXED", false, 0.0f, 0xE0B040);
            return;
        }

        // Before -> After clean comparison rows
        this.fontRenderer.drawString("Weapon Dmg:", rx, sy, 0xA8A090);
        this.fontRenderer.drawStringWithShadow("\u00a77+" + curDmg + "% \u00a76\u2192 \u00a7a+" + nxtDmg + "% \u00a78(+10%)", rx + 68, sy, 0xFFFFFF);

        this.fontRenderer.drawString("Domain Radius:", rx, sy + 10, 0xA8A090);
        this.fontRenderer.drawStringWithShadow("\u00a77" + curR + "b \u00a76\u2192 \u00a7b" + nxtR + "b", rx + 68, sy + 10, 0xFFFFFF);

        this.fontRenderer.drawString("Duration / CD:", rx, sy + 20, 0xA8A090);
        this.fontRenderer.drawStringWithShadow("\u00a77" + curDur + "s/" + curCd + "s \u00a76\u2192 \u00a7e" + nxtDur + "s/" + nxtCd + "s", rx + 68, sy + 20, 0xFFFFFF);

        this.fontRenderer.drawString("Clash & World:", rx, sy + 30, 0xA8A090);
        this.fontRenderer.drawStringWithShadow("\u00a77" + curCl + "% \u00a76\u2192 \u00a7d" + nxtCl + "% \u00a77\u00b7 " + (nxtTier >= 3 ? "Full Physics" : "Enhanced"), rx + 68, sy + 30, 0xFFFFFF);

        // Offerings strip
        int oy = iy + 66;
        boolean free = this.mc.player.capabilities.isCreativeMode;
        int needCores = RelicAltar.BT_CORES[bt];
        int needShards = RelicAltar.BT_SHARDS[bt];
        int needCoins = RelicAltar.BT_COINS[bt];
        int needKills = RelicAltar.BT_BOSS_KILLS[bt];

        int haveCores = this.coreCount();
        int haveShards = this.shardCount();
        int haveCoins = Coins.count(this.mc.player);
        int haveKills = GuiBestiary.totalKills();

        int pillW = needKills > 0 ? 50 : 68;
        drawOfferingPill(rx, oy, pillW, new ItemStack(ModItems.MYTHIC_CORE), haveCores + "/" + needCores, free || haveCores >= needCores);
        drawOfferingPill(rx + pillW + 3, oy, pillW, new ItemStack(ModItems.RELIC_SHARD), haveShards + "/" + needShards, free || haveShards >= needShards);
        drawOfferingPill(rx + (pillW + 3) * 2, oy, pillW, new ItemStack(ModItems.SOUL_COIN), String.valueOf(needCoins), free || haveCoins >= needCoins);
        if (needKills > 0) {
            int kx = rx + (pillW + 3) * 3;
            int kw = Math.max(46, rx + rw - kx);
            boolean ok = free || haveKills >= needKills;
            UiKit.rect(kx, oy, kx + kw, oy + 20, ok ? 0x60182E18 : 0x60321414);
            UiKit.rect(kx, oy, kx + kw, oy + 1, ok ? 0x9060B860 : 0x90B84848);
            String kl = "\u2620 " + haveKills + "/" + needKills;
            this.fontRenderer.drawStringWithShadow(kl, kx + (kw - this.fontRenderer.getStringWidth(kl)) / 2, oy + 6, ok ? 0x90F090 : 0xF07878);
        }

        boolean bh = UiKit.in(mx, my, rx, iy + 93, rw, 18);
        String btnTxt = "PERFORM BREAKTHROUGH (TIER " + WeaponLevel.BT_ROMAN[bt + 1] + ")";
        UiKit.button(this.fontRenderer, rx, iy + 93, rw, 18, btnTxt, this.canAct(), this.a.to("btact", bh && this.canAct() ? 1.0f : 0.0f, 20.0f), 0xE5B43C);
    }

    private void drawRelicAwakening(int iy, int mx, int my, ItemStack s, int px, int py, float ready, float pulse) {
        int aw = RelicAltar.relicAwakenTier(s);
        int def = Relics.defOf(s);
        int ringCol = aw >= 2 ? 0xFFD860 : (aw == 1 ? 0x70D8FF : 0xD296FF);
        int subCol = aw >= 2 ? 0xE8B848 : 0xB884FF;

        UiKit.magicCircle(0, px, py, 32.0f, this.a.time() * (0.24f + 0.55f * ready), Math.round((56.0f + 100.0f * ready) * pulse) << 24 | ringCol);
        UiKit.magicCircle(1, px, py, 21.0f, -this.a.time() * (0.36f + 0.65f * ready), Math.round((40.0f + 78.0f * ready) * pulse) << 24 | subCol);
        GlStateManager.enableBlend();

        GlStateManager.pushMatrix();
        GlStateManager.translate(px - 14.0f, py - 14.0f, 0.0f);
        GlStateManager.scale(1.75f, 1.75f, 1.0f);
        UiKit.item(this.itemRender, s, 0, 0);
        GlStateManager.popMatrix();

        String tierPill = aw >= RelicAltar.MAX_RELIC_AWAKEN
                ? "\u2726 TRANSCENDENT II"
                : "TIER " + RelicAltar.R_AWAKEN_ROMAN[aw] + " \u2192 " + RelicAltar.R_AWAKEN_ROMAN[aw + 1];
        int pw = this.fontRenderer.getStringWidth(tierPill);
        UiKit.rect(px - pw / 2 - 4, iy + 83, px + pw / 2 + 4, iy + 94, 0xA016120C);
        this.fontRenderer.drawStringWithShadow(tierPill, px - pw / 2, iy + 85, aw >= 2 ? 0xFFE678 : (aw == 1 ? 0x80E8FF : 0xE6C4FF));

        String kindTxt = def >= 0 ? Relics.kindName(def) : "Relic";
        this.fontRenderer.drawString(kindTxt, px - this.fontRenderer.getStringWidth(kindTxt) / 2, iy + 99, subCol);

        int rx = this.x0 + 124;
        int rw = W - 140;
        String baseName = def >= 0 ? Relics.DEFS[def].name : s.getDisplayName();
        String title = UiKit.fit(this.fontRenderer, "\u00a7l", baseName, rw - 74);
        this.fontRenderer.drawStringWithShadow(title, rx, iy + 8, 0xFFE8A0);
        String nextBadge = aw >= RelicAltar.MAX_RELIC_AWAKEN ? "\u00a76\u2726 MAXED" : (aw == 1 ? "\u00a76\u2726 Transcendent" : "\u00a7b\u2726 Awakened");
        this.fontRenderer.drawStringWithShadow(nextBadge, rx + rw - this.fontRenderer.getStringWidth(nextBadge), iy + 8, 0xFFFFFF);

        int sy = iy + 22;
        if (aw >= RelicAltar.MAX_RELIC_AWAKEN) {
            this.fontRenderer.drawString("\u00a77Relic Power:", rx, sy, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow("\u00a76+55% Base Relic Stats (Transcendent)", rx + 68, sy, 0xFFFFFF);
            this.fontRenderer.drawString("\u00a77Vitality/Mana:", rx, sy + 11, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow("\u00a7a+8 Max HP \u00b7 \u00a7b+60 Max Mana", rx + 68, sy + 11, 0xFFFFFF);
            this.fontRenderer.drawString("\u00a77Combat Bonus:", rx, sy + 22, 0xFFFFFF);
            this.fontRenderer.drawStringWithShadow("\u00a7e+7% All Damage \u00b7 \u00a7d+5% Crit Chance", rx + 68, sy + 22, 0xFFFFFF);
            this.fontRenderer.drawString("\u00a77Cap across worn relics: +24HP, +180M, +25%D, +15%C", rx, sy + 36, 0x9E9688);
            UiKit.button(this.fontRenderer, rx, iy + 93, rw, 18, "\u2726 TRANSCENDENT MAXED", false, 0.0f, 0xE0B040);
            return;
        }

        int curMul = aw == 1 ? 25 : 0;
        int nxtMul = aw == 1 ? 55 : 25;
        String curVit = aw == 1 ? "+4HP / +25M" : "None";
        String nxtVit = aw == 1 ? "+8HP / +60M" : "+4HP / +25M";
        String curCbt = aw == 1 ? "+3% Dmg" : "None";
        String nxtCbt = aw == 1 ? "+7% Dmg \u00b7 +5% Crit" : "+3% All Dmg";

        this.fontRenderer.drawString("Relic Stats:", rx, sy, 0xA8A090);
        this.fontRenderer.drawStringWithShadow("\u00a77+" + curMul + "% \u00a76\u2192 \u00a7a+" + nxtMul + "%", rx + 64, sy, 0xFFFFFF);

        this.fontRenderer.drawString("HP / Mana:", rx, sy + 10, 0xA8A090);
        this.fontRenderer.drawStringWithShadow("\u00a77" + curVit + " \u00a76\u2192 \u00a7b" + nxtVit, rx + 64, sy + 10, 0xFFFFFF);

        this.fontRenderer.drawString("Combat:", rx, sy + 20, 0xA8A090);
        this.fontRenderer.drawStringWithShadow("\u00a77" + curCbt + " \u00a76\u2192 \u00a7e" + nxtCbt, rx + 64, sy + 20, 0xFFFFFF);

        this.fontRenderer.drawString("Total Cap:", rx, sy + 30, 0x8A8276);
        this.fontRenderer.drawString("+24HP, +180Mana, +25%Dmg, +15%Crit", rx + 64, sy + 30, 0x8A8276);

        int oy = iy + 66;
        boolean free = this.mc.player.capabilities.isCreativeMode;
        int needCores = RelicAltar.R_AWAKEN_CORES[aw];
        int needShards = RelicAltar.R_AWAKEN_SHARDS[aw];
        int needCoins = RelicAltar.R_AWAKEN_COINS[aw];
        int needEss = RelicAltar.R_AWAKEN_ESSENCE[aw];

        int haveCores = this.coreCount();
        int haveShards = this.shardCount();
        int haveCoins = Coins.count(this.mc.player);
        int haveEss = this.essenceCount();

        int pillW = needEss > 0 ? 50 : 68;
        drawOfferingPill(rx, oy, pillW, new ItemStack(ModItems.MYTHIC_CORE), haveCores + "/" + needCores, free || haveCores >= needCores);
        drawOfferingPill(rx + pillW + 3, oy, pillW, new ItemStack(ModItems.RELIC_SHARD), haveShards + "/" + needShards, free || haveShards >= needShards);
        drawOfferingPill(rx + (pillW + 3) * 2, oy, pillW, new ItemStack(ModItems.SOUL_COIN), String.valueOf(needCoins), free || haveCoins >= needCoins);
        if (needEss > 0) {
            int ex = rx + (pillW + 3) * 3;
            int ew = Math.max(46, rx + rw - ex);
            drawOfferingPill(ex, oy, ew, new ItemStack(ModItems.CALAMITY_ESSENCE), haveEss + "/" + needEss, free || haveEss >= needEss);
        }

        boolean bh = UiKit.in(mx, my, rx, iy + 93, rw, 18);
        String btnTxt = aw == 0 ? "AWAKEN RELIC (TIER I)" : "TRANSCEND RELIC (TIER II)";
        UiKit.button(this.fontRenderer, rx, iy + 93, rw, 18, btnTxt, this.canAct(), this.a.to("btact", bh && this.canAct() ? 1.0f : 0.0f, 20.0f), aw == 0 ? 0x62C8F0 : 0xE5B43C);
    }

    private void drawOfferingPill(int x, int y, int w, ItemStack icon, String text, boolean ok) {
        UiKit.rect(x, y, x + w, y + 20, ok ? 0x60182E18 : 0x60321414);
        UiKit.rect(x, y, x + w, y + 1, ok ? 0x9060B860 : 0x90B84848);
        UiKit.item(this.itemRender, icon, x + 2, y + 2);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", text, w - 21), x + 20, y + 6, ok ? 0x90F090 : 0xF07878);
    }

    private void drawForge(int iy) {
        int shards = this.shardCount();
        this.slot(this.x0 + 20, iy + 12, new ItemStack(ModItems.RELIC_SHARD), shards >= 8 ? 3 : 0);
        this.fontRenderer.drawStringWithShadow("x8 -> Random Relic", this.x0 + 52, iy + 14, 0xE8D8FF);
        this.fontRenderer.drawString("Its quality is random: Luck makes good ones likelier.", this.x0 + 52, iy + 26, 8022608);
        boolean ok = this.mc.player.capabilities.isCreativeMode || shards >= 8;
        this.fontRenderer.drawString(ok ? "Ready to forge a relic from 8 shards." : "Need " + (8 - shards) + " more Relic Shards.", this.x0 + 16, iy + 56, ok ? 9208688 : 0xE05050);
        this.fontRenderer.drawString("Switch tabs to Combine, Reroll, Reforge, or Breakthrough.", this.x0 + 16, iy + 68, 9208688);
    }

    private void drawCombine(int iy) {
        int q = this.sel.isEmpty() ? 0 : Gear.quality(this.at(this.sel.get(0)));
        for (int k = 0; k < 3; ++k) {
            int x = this.x0 + 20 + k * 40;
            this.slot(x, iy + 12, k < this.sel.size() ? this.at(this.sel.get(k)) : ItemStack.EMPTY, q);
            if (k >= 2) continue;
            this.fontRenderer.drawString("+", x + 30, iy + 20, 9208688);
        }
        this.fontRenderer.drawString("keep", this.x0 + 32 - this.fontRenderer.getStringWidth("keep") / 2, iy + 38, 8022608);
        this.fontRenderer.drawStringWithShadow(">", this.x0 + 132, iy + 20, 16769930);
        int rq = Math.min(Gear.MYTHIC, q + 1);
        this.slot(this.x0 + 144, iy + 12, this.sel.isEmpty() ? ItemStack.EMPTY : this.at(this.sel.get(0)), this.sel.isEmpty() ? 0 : rq);
        int tw = this.x0 + W - 16 - (this.x0 + 174);
        if (!this.sel.isEmpty()) {
            ItemStack k = this.at(this.sel.get(0));
            String name = Relics.isRelic(k) ? Relics.DEFS[Relics.defOf(k)].name : k.getDisplayName();
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", name, tw), this.x0 + 174, iy + 14, QRGB[rq]);
            String step = q >= Gear.MYTHIC ? "Already Mythic" : Gear.QUALITY[q] + " > " + Gear.QUALITY[rq];
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", step, tw), this.x0 + 174, iy + 26, q >= Gear.MYTHIC ? 0xE05050 : 8022608);
            if (q == Gear.LEGENDARY) {
                boolean has = this.mc.player.capabilities.isCreativeMode || this.coreCount() >= RelicAltar.COMBINE_MYTHIC_CORES;
                this.fontRenderer.drawString("Also needs " + RelicAltar.COMBINE_MYTHIC_CORES + " Mythic Core", this.x0 + 174, iy + 38, has ? 0x90F090 : 0xE05050);
            }
        } else {
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", "Pick 3 relics or 3 weapons", tw), this.x0 + 174, iy + 20, 8022608);
        }
        this.fontRenderer.drawString("Same kind and quality. The first pick is kept;", this.x0 + 16, iy + 56, 9208688);
        this.fontRenderer.drawString("jewels of the other two come back.", this.x0 + 16, iy + 68, 9208688);
    }

    private void drawReroll(int iy) {
        if (this.sel.isEmpty()) {
            this.slot(this.x0 + 20, iy + 12, ItemStack.EMPTY, 0);
            this.fontRenderer.drawString("Pick a relic above", this.x0 + 52, iy + 20, 8022608);
            this.fontRenderer.drawString("It becomes a random other relic of its kind.", this.x0 + 16, iy + 56, 9208688);
            this.fontRenderer.drawString("Quality, jewels and enchant stay.", this.x0 + 16, iy + 68, 9208688);
            return;
        }
        ItemStack s = this.at(this.sel.get(0));
        int q = Gear.quality(s);
        int def = Relics.defOf(s);
        this.slot(this.x0 + 20, iy + 12, s, q);
        int tw = this.x0 + W - 16 - (this.x0 + 52);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", Relics.DEFS[def].name, tw), this.x0 + 52, iy + 14, QRGB[q]);
        int js = Gear.jewels(s).tagCount();
        String kind = Relics.kindName(def) + ", " + Gear.QUALITY[q] + ", " + js + " jewel" + (js == 1 ? "" : "s");
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", kind, tw), this.x0 + 52, iy + 26, 8022608);
        boolean none = Relics.sameKind(def).isEmpty();
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", none ? "There is no other relic of this kind." : "Becomes a random other " + Relics.kindName(def) + ".", W - 32), this.x0 + 16, iy + 56, none ? 0xE05050 : 9208688);
        this.fontRenderer.drawString("Quality, jewels and enchant stay.", this.x0 + 16, iy + 68, 9208688);
    }

    private void drawReforge(int iy) {
        if (this.sel.isEmpty()) {
            this.slot(this.x0 + 20, iy + 12, ItemStack.EMPTY, 0);
            this.fontRenderer.drawString("Pick a weapon or relic above", this.x0 + 52, iy + 20, 8022608);
            this.fontRenderer.drawString("Rerolls affix lines; may raise quality, up to Exotic.", this.x0 + 16, iy + 56, 9208688);
            this.fontRenderer.drawString("+" + RelicAltar.REFORGE_PITY + "% chance after each miss. Costs 1 Relic Shard.", this.x0 + 16, iy + 68, 9208688);
            return;
        }
        ItemStack s = this.at(this.sel.get(0));
        int q = Gear.quality(s);
        this.slot(this.x0 + 20, iy + 12, s, q);
        int tw = this.x0 + W - 16 - (this.x0 + 52);
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", s.getDisplayName(), tw), this.x0 + 52, iy + 10, QRGB[q]);
        int[] ax = Gear.affixes(s);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < ax.length; i += 2) {
            if (ax[i] < 0 || ax[i] >= 14) continue;
            sb.append(sb.length() == 0 ? "" : ", ").append("+").append(ax[i + 1]).append(" ").append(Gear.STAT[ax[i]]);
        }
        boolean relic = Relics.isRelic(s);
        int up = RelicAltar.reforgeChance(s);
        String now = Gear.QUALITY[q] + (relic ? " relic: reforging only raises its quality" : ": " + (sb.length() == 0 ? "no affix lines" : sb.toString()));
        this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", now, tw), this.x0 + 52, iy + 22, 0x7F9FFF);
        String odds = up > 0 ? up + "% chance of " + Gear.QUALITY[q + 1] + (up < 100 ? ", +" + RelicAltar.REFORGE_PITY + "% after each miss" : "")
                : (relic ? "Combine three of them to go further." : "Quality stays: combine three to go further.");
        this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, "", odds, tw), this.x0 + 52, iy + 34, up > 0 ? 0xF0D080 : (relic ? 0xE05050 : 0xB0A898));
        boolean shard = this.mc.player.capabilities.isCreativeMode || this.hasShard();
        this.fontRenderer.drawString(shard ? "Uses 1 Relic Shard and " + this.cost() + " coins." : "You need a Relic Shard.", this.x0 + 16, iy + 56, shard ? 9208688 : 0xE05050);
        this.fontRenderer.drawString(relic ? "Awakening, jewels and enchant stay." : (q == 0 ? "A miss at Common changes nothing but the next try's odds." : "Weapon level, breakthrough, talents, jewels stay."), this.x0 + 16, iy + 68, !relic && q == 0 && up < 100 ? 0xE0A050 : 9208688);
    }

    private static void frameRect(int x, int y, int w, int h, int argb) {
        UiKit.rect(x - 1, y - 1, x + w + 1, y, argb);
        UiKit.rect(x - 1, y + h, x + w + 1, y + h + 1, argb);
        UiKit.rect(x - 1, y - 1, x, y + h + 1, argb);
        UiKit.rect(x + w, y - 1, x + w + 1, y + h + 1, argb);
    }
}
