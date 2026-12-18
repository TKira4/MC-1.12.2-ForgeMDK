/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.Shop;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.UiKit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

@SideOnly(value=Side.CLIENT)
public class GuiShop
extends GuiScreen {
    private static final String[] TABS = new String[]{"Shop", "Black Market", "Services", "Library"};
    private static final int LIB_ROWS = 7;
    private static final int LIB_ROW_H = 19;
    private static final String[] FILTER = new String[]{"All", "Gems", "Scrolls", "Weapons", "Relics", "Other"};
    private static final int W = 300;
    private static final int H = 212;
    private static final int COLS = 7;
    private static final int CW = 39;
    private static final int CELL = 38;
    private static final int GX = 14;
    private static final int GY = 74;
    private static final int ROWS = 3;
    private static final int ROW_H = 42;
    private static final int[] RARITY_RGB = new int[]{7250175, 13138175, 16755260};
    private static final String[] SERVICE = new String[]{"Repair held item", "Repair all gear", "Soul Ward", "Recall Scroll", "Cleanse curse"};
    private static final String[][] SERVICE_TIP = new String[][]{{"Restores the held item's durability."}, {"Restores the held item and all worn armor."}, {"Your next death keeps your hotbar, relics and coins.", "\u00a7cWithout it, death costs 10% of your coins."}, {"Read it for 2 s to return to your bed (Overworld)."}, {"Removes a cursed enchant from the held item."}};
    private final UiKit.Anim a;
    private final UiKit.Confirm confirm = new UiKit.Confirm();
    private final List<Shop.Offer> offers;
    private final List<ItemStack> stacks;
    private final List<Integer> view;
    private final ItemStack[] filterIcon;
    private Econ.State econ;
    private final List<ItemStack> market;
    private long econAt;
    private int x0;
    private int y0;
    private int scroll;
    private int flash;
    private int tab;
    private int filter;
    private long flashAt;
    private boolean restockSent;
    private int libSlot;
    private int libPrice = 50;
    private int libScroll;

    public GuiShop(String json) {
        block5: {
            this.a = new UiKit.Anim();
            this.offers = new ArrayList<Shop.Offer>();
            this.stacks = new ArrayList<ItemStack>();
            this.view = new ArrayList<Integer>();
            this.filterIcon = new ItemStack[FILTER.length];
            this.market = new ArrayList<ItemStack>();
            this.flash = -1;
            try {
                Shop.Offers o = (Shop.Offers)new Gson().fromJson(json, Shop.Offers.class);
                if (o == null || o.offers == null) break block5;
                for (Shop.Offer f : o.offers) {
                    ItemStack s;
                    try {
                        s = Shop.stack(f.item);
                    }
                    catch (RuntimeException e) {
                        s = ItemStack.EMPTY;
                    }
                    this.offers.add(f);
                    this.stacks.add(s);
                }
            }
            catch (RuntimeException runtimeException) {
                // empty catch block
            }
        }
        this.filterIcon[0] = new ItemStack(ModItems.SOUL_COIN);
        this.filterIcon[1] = new ItemStack(Jewelry.GEMS[0]);
        this.filterIcon[2] = new ItemStack(Jewelry.SCROLL);
        this.filterIcon[3] = new ItemStack(Items.IRON_SWORD);
        this.filterIcon[4] = new ItemStack(Relics.ITEMS[32]);
        this.filterIcon[5] = new ItemStack(Power.MANA_POTION);
        this.setFilter(0);
    }

    public void econ(String json) {
        block5: {
            try {
                this.econ = (Econ.State)new Gson().fromJson(json, Econ.State.class);
                this.econAt = System.currentTimeMillis();
                this.restockSent = false;
                this.market.clear();
                if (this.econ == null || this.econ.market == null) break block5;
                for (Econ.MarketOffer o : this.econ.market) {
                    ItemStack s;
                    try {
                        s = Shop.stack(o.item);
                    }
                    catch (RuntimeException e) {
                        s = ItemStack.EMPTY;
                    }
                    this.market.add(s);
                }
            }
            catch (RuntimeException ignored) {
                this.econ = null;
            }
        }
    }

    private static int category(String spec) {
        if (spec.startsWith("scroll:") || spec.startsWith("arcane:") || spec.startsWith("manual:") || spec.contains(":scroll_")) {
            return 2;
        }
        if (spec.contains(":arm_")) {
            return 3;
        }
        if (spec.startsWith("relic:") || GuiShop.isRelicId(spec)) {
            return 4;
        }
        return spec.contains(":gem_") ? 1 : 5;
    }

    private static boolean isRelicId(String spec) {
        for (Relics.Def d : Relics.DEFS) {
            if (!spec.equals("undyingarcana:" + d.id)) continue;
            return true;
        }
        return false;
    }

    private void setFilter(int f) {
        this.filter = f;
        this.scroll = 0;
        this.view.clear();
        for (int i = 0; i < this.offers.size(); ++i) {
            if (f != 0 && GuiShop.category(this.offers.get((int)i).item) != f) continue;
            this.view.add(i);
        }
    }

    public void initGui() {
        this.x0 = (this.width - 300) / 2;
        this.y0 = (this.height - 212) / 2;
    }

    private int maxScroll() {
        return Math.max(0, (this.view.size() + 7 - 1) / 7 - 3);
    }

    private int tabX(int t) {
        int x = this.x0 + 12;
        for (int i = 0; i < t; ++i) {
            x += this.fontRenderer.getStringWidth(TABS[i]) + 16;
        }
        return x;
    }

    private int cellAt(int mx, int my) {
        for (int v = 0; v < this.view.size(); ++v) {
            int cy;
            int cx;
            int row = v / 7 - this.scroll;
            if (row < 0 || row >= 3 || !UiKit.in(mx, my, cx = this.x0 + 14 + v % 7 * 39, cy = this.y0 + 74 + row * 42, 36, 38)) continue;
            return v;
        }
        return -1;
    }

    private int cardX(int i) {
        return this.x0 + 12 + i * 70;
    }

    private int rowY(int i) {
        return this.y0 + 50 + i * 28;
    }

    protected void mouseClicked(int mx, int my, int button) throws IOException {
        block8: {
            int coins;
            boolean creative;
            block9: {
                block7: {
                    int times;
                    super.mouseClicked(mx, my, button);
                    if (button != 0 || this.a.openT(0.28f) < 1.0f) {
                        return;
                    }
                    for (int t = 0; t < TABS.length; ++t) {
                        if (!UiKit.in(mx, my, this.tabX(t) - 2, this.y0 + 27, this.fontRenderer.getStringWidth(TABS[t]) + 4, 15) || t == this.tab) continue;
                        this.tab = t;
                        UiKit.click();
                        return;
                    }
                    if (this.tab == 3) {
                        this.clickLibrary(mx, my);
                        return;
                    }
                    creative = this.mc.player.capabilities.isCreativeMode;
                    coins = Coins.count(this.mc.player);
                    if (this.tab != 0) break block7;
                    for (int f = 0; f < FILTER.length; ++f) {
                        if (!UiKit.in(mx, my, this.x0 + 12 + f * 21, this.y0 + 48, 18, 18) || f == this.filter) continue;
                        this.setFilter(f);
                        UiKit.click();
                        return;
                    }
                    int v = this.cellAt(mx, my);
                    if (v < 0) {
                        return;
                    }
                    int i = this.view.get(v);
                    int n = times = GuiShop.isShiftKeyDown() ? 5 : 1;
                    if (coins < this.offers.get((int)i).price * times && !creative) {
                        this.flash = i;
                        this.flashAt = System.currentTimeMillis();
                        return;
                    }
                    UiKit.click();
                    if (this.confirm.click("buy" + i + "x" + times)) {
                        SkillNet.NET.sendToServer(new SkillNet.MsgBuy(i, times));
                    }
                    break block8;
                }
                if (this.tab != 1 || this.econ == null) break block9;
                for (int i = 0; i < this.econ.market.size(); ++i) {
                    Econ.MarketOffer o = this.econ.market.get(i);
                    if (!UiKit.in(mx, my, this.cardX(i) + 6, this.y0 + 162, 54, 15) || o.owned || coins < o.price && !creative) continue;
                    UiKit.click();
                    if (this.confirm.click("market" + i + ":" + o.price)) {
                        SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(1, i, 0));
                    }
                }
                break block8;
            }
            if (this.tab != 2 || this.econ == null) break block8;
            for (int i = 0; i < SERVICE.length; ++i) {
                int c = this.econ.svc[i];
                if (!UiKit.in(mx, my, this.x0 + 300 - 70, this.rowY(i) + 5, 53, 14) || c <= 0 || coins < c && !creative) continue;
                UiKit.click();
                if (this.confirm.click("service" + i + ":" + c)) {
                    SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(2, i, 0));
                }
            }
        }
    }

    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0 && this.tab == 0) {
            this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll + (d > 0 ? -1 : 1)));
        }
        if (d != 0 && this.tab == 3 && this.econ != null && this.econ.library != null) {
            this.libScroll = Math.max(0, Math.min(Math.max(0, this.econ.library.size() - LIB_ROWS), this.libScroll + (d > 0 ? -1 : 1)));
        }
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    private void bigItem(ItemStack s, int x, int y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)x, (float)y, (float)0.0f);
        GlStateManager.scale((float)2.0f, (float)2.0f, (float)1.0f);
        UiKit.item(this.itemRender, s, 0, 0);
        GlStateManager.popMatrix();
    }

    private void frame(int x, int y, int w, int h, int argb) {
        UiKit.rect(x - 1, y - 1, x + w + 1, y, argb);
        UiKit.rect(x - 1, y + h, x + w + 1, y + h + 1, argb);
        UiKit.rect(x - 1, y - 1, x, y + h + 1, argb);
        UiKit.rect(x + w, y - 1, x + w + 1, y + h + 1, argb);
    }

    private void coinButton(int x, int y, int w, int h, String label, boolean enabled, boolean hover) {
        UiKit.button(this.fontRenderer, x, y, w, h, "  " + label, enabled, hover ? 1.0f : 0.0f, 14725184);
        int tw = this.fontRenderer.getStringWidth("  " + label);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)(x + (w - tw) / 2 + 1), (float)(y + (h - 8) / 2 - (hover ? 1 : 0)), (float)0.0f);
        GlStateManager.scale((float)0.5f, (float)0.5f, (float)1.0f);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), 0, 0);
        GlStateManager.popMatrix();
    }

    public void drawScreen(int mx, int my, float pt) {
        this.a.frame();
        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(0, 0, this.width, this.height, dim << 24, dim + 16 << 24);
        UiKit.beginOpen(this.a, this.x0 + 150, this.y0 + 106);
        UiKit.panel(this.x0, this.y0, 300, 212);
        UiKit.header(this.fontRenderer, this.x0, this.y0, 300, "SOUL EXCHANGE");
        int coins = Coins.count(this.mc.player);
        String cs = String.format("%,d", coins);
        int cw = this.fontRenderer.getStringWidth(cs);
        UiKit.item(this.itemRender, new ItemStack(ModItems.SOUL_COIN), this.x0 + 300 - 30 - cw, this.y0 + 4);
        this.fontRenderer.drawStringWithShadow(cs, this.x0 + 300 - 12 - cw, this.y0 + 9, 16765008);
        GlStateManager.enableBlend();
        for (int t = 0; t < TABS.length; ++t) {
            int tx = this.tabX(t);
            boolean h = UiKit.in(mx, my, tx - 2, this.y0 + 27, this.fontRenderer.getStringWidth(TABS[t]) + 4, 15);
            this.fontRenderer.drawStringWithShadow(TABS[t], tx, this.y0 + 30, t == this.tab ? 16769930 : (h ? 14207136 : 9208688));
        }
        float ux = this.a.to("tabx", this.tabX(this.tab) - 1, 18.0f);
        float uw = this.a.to("tabw", this.fontRenderer.getStringWidth(TABS[this.tab]) + 1, 18.0f);
        int ux0 = Math.round(ux);
        int ux1 = Math.round(ux + uw);
        UiKit.rect(ux0, this.y0 + 40, ux1, this.y0 + 42, -2052032);
        UiKit.rect(ux0 + 1, this.y0 + 40, ux1 - 1, this.y0 + 41, -7286);
        this.drawGradientRect(ux0, this.y0 + 34, ux1, this.y0 + 40, 14725184, 820031552);
        List<String> tip = null;
        if (this.tab == 0) {
            tip = this.drawShop(mx, my, coins);
        } else if (this.econ == null) {
            this.fontRenderer.drawString("Loading...", this.x0 + 14, this.y0 + 54, 8022608);
        } else {
            tip = this.tab == 1 ? this.drawMarket(mx, my, coins) : (this.tab == 3 ? this.drawLibrary(mx, my, coins) : this.drawServices(mx, my, coins));
        }
        UiKit.endOpen();
        if (tip != null) {
            this.drawHoveringText(tip, mx, my);
        }
        super.drawScreen(mx, my, pt);
    }

    private List<String> drawShop(int mx, int my, int coins) {
        List<String> tip = null;
        for (int f = 0; f < FILTER.length; ++f) {
            int fx = this.x0 + 12 + f * 21;
            int fy = this.y0 + 48;
            boolean h = UiKit.in(mx, my, fx, fy, 18, 18);
            UiKit.inset(fx, fy, 18, 18, f == this.filter ? -14804978 : -435418616);
            if (f == this.filter || h) {
                this.frame(fx, fy, 18, 18, f == this.filter ? -2052032 : -9741770);
            }
            UiKit.item(this.itemRender, this.filterIcon[f], fx + 1, fy + 1);
            if (!h) continue;
            tip = Collections.singletonList(FILTER[f]);
        }
        UiKit.inset(this.x0 + 10, this.y0 + 70, 280, 132, -670168054);
        int hover = this.cellAt(mx, my);
        boolean creative = this.mc.player.capabilities.isCreativeMode;
        for (int v = 0; v < this.view.size(); ++v) {
            ItemStack s;
            int row = v / 7 - this.scroll;
            if (row < 0 || row >= 3) continue;
            int i = this.view.get(v);
            int cx = this.x0 + 14 + v % 7 * 39;
            int cy = this.y0 + 74 + row * 42;
            float h = this.a.to("h" + i, v == hover ? 1.0f : 0.0f, 20.0f);
            int bg = UiKit.blend(-15067890, -12964328, h);
            if (i == this.flash && System.currentTimeMillis() - this.flashAt < 400L) {
                bg = -10872300;
            }
            this.drawGradientRect(cx, cy, cx + 39 - 3, cy + 38, UiKit.blend(bg, -11912672, 0.35f + 0.4f * h), bg);
            UiKit.rect(cx, cy, cx + 39 - 3, cy + 1, h > 0.5f ? -2052032 : -12963808);
            UiKit.rect(cx, cy + 38 - 1, cx + 39 - 3, cy + 38, -16119802);
            if (h > 0.02f) {
                UiKit.magicCircle(1, (float)cx + 18.0f, cy + 12, 11.0f + 2.0f * h, this.a.time() * 1.2f, Math.round(112.0f * h) << 24 | 0xE0B040);
            }
            if (!(s = this.stacks.get(i)).isEmpty()) {
                UiKit.item(this.itemRender, s, cx + 18 - 8, cy + 4 - Math.round(h * 2.0f));
                if (s.getCount() > 1) {
                    String n = "x" + s.getCount();
                    this.fontRenderer.drawStringWithShadow(n, cx + 39 - 4 - this.fontRenderer.getStringWidth(n), cy + 14, 0xFFFFFF);
                }
            }
            boolean five = this.confirm.armed("buy" + i + "x5");
            boolean ask = five || this.confirm.armed("buy" + i + "x1");
            String p = ask ? (five ? "Buy 5?" : "Buy?") : String.valueOf(this.offers.get((int)i).price);
            boolean afford = coins >= this.offers.get((int)i).price || creative;
            this.fontRenderer.drawStringWithShadow(p, cx + 18 - this.fontRenderer.getStringWidth(p) / 2, cy + 26, ask ? 0x8CFF8C : (afford ? 16765008 : 9062970));
            if (v != hover || s.isEmpty()) continue;
            tip = new ArrayList<String>(this.getItemToolTip(s));
            int pr = this.offers.get((int)i).price;
            tip.add((afford ? "\u00a76" : "\u00a7c") + pr + " Soul Coins \u00a78- shift-click: 5 for " + pr * 5);
            tip.add(ask ? "\u00a7aClick again to buy" : "\u00a78Click twice to buy");
        }
        int ms = this.maxScroll();
        if (ms > 0) {
            int th = 126;
            int bh = Math.max(12, th * 3 / (3 + ms));
            int by = this.y0 + 74 + Math.round((float)(th - bh) * (float)this.scroll / (float)ms);
            UiKit.rect(this.x0 + 300 - 14, this.y0 + 74, this.x0 + 300 - 12, this.y0 + 74 + th, 0x40000000);
            UiKit.rect(this.x0 + 300 - 14, by, this.x0 + 300 - 12, by + bh, -5207494);
        }
        return tip;
    }

    private List<String> drawMarket(int mx, int my, int coins) {
        List tip = null;
        long leftTicks = (long)this.econ.restock - (System.currentTimeMillis() - this.econAt) / 50L;
        if (leftTicks <= 0L && !this.restockSent) {
            this.restockSent = true;
            SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(4, 0, 0));
        }
        long left = Math.max(0L, leftTicks) / 20L;
        String t = String.format("%d:%02d", left / 60L, left % 60L);
        this.fontRenderer.drawStringWithShadow(t, this.x0 + 300 - 12 - this.fontRenderer.getStringWidth(t), this.y0 + 30, 13138175);
        if (UiKit.in(mx, my, this.x0 + 300 - 12 - this.fontRenderer.getStringWidth(t), this.y0 + 28, this.fontRenderer.getStringWidth(t), 12)) {
            tip = Arrays.asList("New stock at the next dawn.", "\u00a78One of each per player.");
        }
        boolean creative = this.mc.player.capabilities.isCreativeMode;
        for (int i = 0; i < this.econ.market.size() && i < 4; ++i) {
            ItemStack s;
            Econ.MarketOffer o = this.econ.market.get(i);
            int x = this.cardX(i);
            int y = this.y0 + 52;
            boolean h = UiKit.in(mx, my, x, y, 66, 130);
            float hv = this.a.to("card" + i, h ? 1.0f : 0.0f, 16.0f);
            int rar = RARITY_RGB[Math.max(0, Math.min(2, o.rarity))];
            UiKit.inset(x, y, 66, 130, -351006709);
            this.drawGradientRect(x + 1, y + 3, x + 65, y + 60, Math.round(64.0f + 48.0f * hv) << 24 | rar, 0 | rar);
            UiKit.rect(x + 1, y + 1, x + 65, y + 3, 0xFF000000 | rar);
            if (h) {
                this.frame(x, y, 66, 130, -2052032);
            }
            ItemStack itemStack = s = i < this.market.size() ? this.market.get(i) : ItemStack.EMPTY;
            if (!s.isEmpty()) {
                float tm = this.a.time();
                UiKit.magicCircle(0, x + 33, y + 36, 26.0f + 3.0f * hv, tm * (0.25f + 0.5f * hv), 80 + Math.round(80.0f * hv) << 24 | rar);
                UiKit.magicCircle(1, x + 33, y + 36, 15.0f, -tm * 0.4f, 48 + Math.round(64.0f * hv) << 24 | rar);
                GlStateManager.enableBlend();
                this.bigItem(s, x + 17, y + 20 - Math.round(2.0f * hv));
                List lines = this.fontRenderer.listFormattedStringToWidth(s.getDisplayName().replaceAll("\u00a7.", ""), 60);
                for (int k = 0; k < Math.min(2, lines.size()); ++k) {
                    String ln = (String)lines.get(k);
                    this.fontRenderer.drawStringWithShadow(ln, x + 33 - this.fontRenderer.getStringWidth(ln) / 2, y + 64 + k * 10, 0xFFFFFF);
                }
                if (h && !UiKit.in(mx, my, x + 6, y + 110, 54, 15)) {
                    tip = this.getItemToolTip(s);
                }
            }
            boolean can = !o.owned && (coins >= o.price || creative);
            boolean bh = UiKit.in(mx, my, x + 6, y + 110, 54, 15);
            if (o.owned) {
                UiKit.button(this.fontRenderer, x + 6, y + 110, 54, 15, "Owned", false, 0.0f, 14725184);
                continue;
            }
            this.coinButton(x + 6, y + 110, 54, 15, this.confirm.armed("market" + i + ":" + o.price) ? "Sure?" : String.valueOf(o.price), can, bh && can);
        }
        return tip;
    }

    // ------------------------------------------------------------ Spell Library (0.11.0)

    private int libOpenSlots() {
        int[] el = PowerHud.elements();
        return Math.max(0, Math.min(6, el.length > 10 ? el[10] : 0));
    }

    private int libRowY(int k) {
        return this.y0 + 72 + k * LIB_ROW_H;
    }

    private void clickLibrary(int mx, int my) {
        if (this.econ == null) {
            return;
        }
        int open = this.libOpenSlots();
        for (int i = 0; i < open; ++i) {
            if (!UiKit.in(mx, my, this.x0 + 48 + i * 15, this.y0 + 49, 13, 13)) continue;
            this.libSlot = i;
            UiKit.click();
            return;
        }
        int step = GuiShop.isShiftKeyDown() ? 100 : 10;
        if (UiKit.in(mx, my, this.x0 + 146, this.y0 + 49, 13, 13)) {
            this.libPrice = Math.max(0, this.libPrice - step);
            UiKit.click();
            return;
        }
        if (UiKit.in(mx, my, this.x0 + 192, this.y0 + 49, 13, 13)) {
            this.libPrice = Math.min(SpellLibrary.MAX_PRICE, this.libPrice + step);
            UiKit.click();
            return;
        }
        if (UiKit.in(mx, my, this.x0 + 210, this.y0 + 48, 78, 15) && this.libSlot < open) {
            UiKit.click();
            if (this.confirm.click("publish" + this.libSlot + ":" + this.libPrice)) {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(10, this.libSlot, this.libPrice));
            }
            return;
        }
        if (this.econ.library == null) {
            return;
        }
        for (int k = 0; k < LIB_ROWS; ++k) {
            int i = k + this.libScroll;
            if (i >= this.econ.library.size()) break;
            SpellLibrary.Row r = this.econ.library.get(i);
            if (!UiKit.in(mx, my, this.x0 + 300 - 66, this.libRowY(k) + 2, 52, 14)) continue;
            UiKit.click();
            boolean remove = r.mine && GuiShop.isShiftKeyDown();
            // a blueprint of one's own spell is free
            if (r.mine && !remove || this.confirm.click((remove ? "remove" : "spell") + r.id)) {
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(remove ? 12 : 11, r.id, 0));
            }
            return;
        }
    }

    private List<String> drawLibrary(int mx, int my, int coins) {
        List<String> tip = null;
        boolean creative = this.mc.player.capabilities.isCreativeMode;
        int open = this.libOpenSlots();
        this.fontRenderer.drawString("Publish", this.x0 + 12, this.y0 + 52, 8022608);
        for (int i = 0; i < 6; ++i) {
            int bx = this.x0 + 48 + i * 15;
            boolean ok = i < open;
            boolean h = ok && UiKit.in(mx, my, bx, this.y0 + 49, 13, 13);
            UiKit.inset(bx, this.y0 + 49, 13, 13, i == this.libSlot && ok ? -14804978 : -435418616);
            if (i == this.libSlot && ok || h) {
                this.frame(bx, this.y0 + 49, 13, 13, i == this.libSlot ? -2052032 : -9741770);
            }
            String n = String.valueOf(i + 1);
            this.fontRenderer.drawString(n, bx + 7 - this.fontRenderer.getStringWidth(n) / 2, this.y0 + 52, ok ? 0xFFFFFF : 0x505050);
            if (h) {
                SpellGraph g = GuiWeave.savedGraph(i);
                tip = Arrays.asList("\u00a7fSpell " + (i + 1) + (g != null ? ": " + g.name : ""), "\u00a78Pick the spell to publish.");
            }
        }
        boolean hm = UiKit.in(mx, my, this.x0 + 146, this.y0 + 49, 13, 13);
        boolean hp = UiKit.in(mx, my, this.x0 + 192, this.y0 + 49, 13, 13);
        UiKit.button(this.fontRenderer, this.x0 + 146, this.y0 + 49, 13, 13, "-", true, hm ? 1.0f : 0.0f, 14725184);
        UiKit.button(this.fontRenderer, this.x0 + 192, this.y0 + 49, 13, 13, "+", true, hp ? 1.0f : 0.0f, 14725184);
        String ps = String.valueOf(this.libPrice);
        this.fontRenderer.drawStringWithShadow(ps, this.x0 + 176 - this.fontRenderer.getStringWidth(ps) / 2, this.y0 + 52, 16765008);
        if (hm || hp || UiKit.in(mx, my, this.x0 + 160, this.y0 + 49, 32, 13)) {
            tip = Arrays.asList("\u00a7fPrice for each copy", "\u00a77You get " + (100 - this.econ.libTax) + "%, even while offline (paid at login).", "\u00a78Shift-click: steps of 100.");
        }
        boolean hb = UiKit.in(mx, my, this.x0 + 210, this.y0 + 48, 78, 15);
        boolean canPub = this.libSlot < open && (coins >= this.econ.libFee || creative);
        this.coinButton(this.x0 + 210, this.y0 + 48, 78, 15, this.confirm.armed("publish" + this.libSlot + ":" + this.libPrice) ? "Sure?" : "Publish " + this.econ.libFee, canPub, hb && canPub);
        if (hb) {
            SpellGraph g = GuiWeave.savedGraph(this.libSlot);
            tip = Arrays.asList("\u00a7bPublish spell " + (this.libSlot + 1) + (g != null ? " (" + g.name + ")" : "") + " for " + this.libPrice + " coins", "\u00a77Buyers get a Spell Blueprint of it; you keep the spell.", "\u00a78Up to 5 spells per player. Fee: " + this.econ.libFee + " coins.");
        }
        UiKit.inset(this.x0 + 10, this.y0 + 69, 280, LIB_ROWS * LIB_ROW_H + 6, -670168054);
        List<SpellLibrary.Row> lib = this.econ.library;
        if (lib == null || lib.isEmpty()) {
            this.fontRenderer.drawString("\u00a77No spells yet. Publish one of yours!", this.x0 + 16, this.y0 + 78, 0xFFFFFF);
            return tip;
        }
        this.libScroll = Math.max(0, Math.min(Math.max(0, lib.size() - LIB_ROWS), this.libScroll));
        for (int k = 0; k < LIB_ROWS; ++k) {
            int i = k + this.libScroll;
            if (i >= lib.size()) break;
            SpellLibrary.Row r = lib.get(i);
            int y = this.libRowY(k);
            boolean rh = UiKit.in(mx, my, this.x0 + 12, y, 276, LIB_ROW_H - 1);
            float hv = this.a.to("lib" + r.id, rh ? 1.0f : 0.0f, 16.0f);
            UiKit.rect(this.x0 + 12, y, this.x0 + 288, y + LIB_ROW_H - 1, UiKit.blend(-15067890, -14410478, hv));
            UiKit.rect(this.x0 + 12, y, this.x0 + 14, y + LIB_ROW_H - 1, r.mine ? -16733526 : -2052032);
            String name = UiKit.fit(this.fontRenderer, "", (r.mine ? "\u00a7b" : "\u00a7f") + r.n + " \u00a78by " + r.by, 200);
            this.fontRenderer.drawStringWithShadow(name, this.x0 + 18, y + 2, 0xFFFFFF);
            this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", "\u00a77" + r.desc + " \u00a78" + r.sold + " sold", 200), this.x0 + 18, y + 10, 0xFFFFFF);
            boolean bh = UiKit.in(mx, my, this.x0 + 300 - 66, y + 2, 52, 14);
            if (r.mine) {
                UiKit.button(this.fontRenderer, this.x0 + 300 - 66, y + 2, 52, 14, this.confirm.armed("remove" + r.id) ? "Remove?" : "Copy", true, bh ? 1.0f : 0.0f, 0x55AAFF);
            } else {
                boolean can = coins >= r.price || creative;
                this.coinButton(this.x0 + 300 - 66, y + 2, 52, 14, this.confirm.armed("spell" + r.id) ? "Sure?" : String.valueOf(r.price), can, bh && can);
            }
            if (rh) {
                tip = new ArrayList<String>();
                tip.add((r.mine ? "\u00a7b" : "\u00a7f") + r.n + " \u00a77by " + r.by);
                tip.add("\u00a77" + r.desc);
                tip.add("\u00a78" + r.nodes + " nodes" + (r.rings > 0 ? ", " + r.rings + " rings" : "") + ", " + r.cost + " mana for its author");
                tip.add("\u00a78" + r.sold + " sold");
                tip.add(r.mine ? "\u00a77Click: a free blueprint. \u00a7cShift-click: remove it." : "\u00a77Buy a Spell Blueprint for \u00a7e" + r.price + "\u00a77 coins.");
            }
        }
        if (lib.size() > LIB_ROWS) {
            int th = LIB_ROWS * LIB_ROW_H;
            int ms = lib.size() - LIB_ROWS;
            int bh = Math.max(12, th * LIB_ROWS / lib.size());
            int by = this.y0 + 72 + Math.round((float)(th - bh) * (float)this.libScroll / (float)ms);
            UiKit.rect(this.x0 + 300 - 11, this.y0 + 72, this.x0 + 300 - 9, this.y0 + 72 + th, 0x40000000);
            UiKit.rect(this.x0 + 300 - 11, by, this.x0 + 300 - 9, by + bh, -5207494);
        }
        return tip;
    }

    private List<String> drawServices(int mx, int my, int coins) {
        ArrayList<String> tip = null;
        boolean creative = this.mc.player.capabilities.isCreativeMode;
        ItemStack[] icons = new ItemStack[]{this.mc.player.getHeldItemMainhand().isEmpty() ? new ItemStack(Items.IRON_SWORD) : this.mc.player.getHeldItemMainhand(), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Relics.ITEMS[48]), new ItemStack(Econ.RECALL_SCROLL), new ItemStack(Jewelry.SCROLL)};
        for (int i = 0; i < SERVICE.length; ++i) {
            int y = this.rowY(i);
            int c = this.econ.svc[i];
            boolean usable = c > 0 || i == 2 && c == 0;
            float rh = this.a.to("svc" + i, UiKit.in(mx, my, this.x0 + 12, y, 276, 24) ? 1.0f : 0.0f, 16.0f);
            UiKit.inset(this.x0 + 12, y, 276, 24, UiKit.blend(-351006709, -299228652, rh));
            UiKit.rect(this.x0 + 13, y + 1, this.x0 + 15 + Math.round(rh), y + 23, usable ? -2052032 : -12832220);
            if (rh > 0.02f) {
                UiKit.magicCircle(1, this.x0 + 25, y + 12, 11.0f, this.a.time() * 1.0f, Math.round(96.0f * rh) << 24 | 0xE0B040);
            }
            UiKit.item(this.itemRender, icons[i], this.x0 + 17, y + 4);
            this.fontRenderer.drawStringWithShadow(SERVICE[i], this.x0 + 40, y + 8, usable ? 0xFFFFFF : 8022608);
            boolean bh = UiKit.in(mx, my, this.x0 + 300 - 70, y + 5, 53, 14);
            if (i == 2 && c == 0) {
                UiKit.rect(this.x0 + 300 - 70, y + 5, this.x0 + 300 - 17, y + 19, -14793186);
                String s = "Active";
                this.fontRenderer.drawStringWithShadow(s, this.x0 + 300 - 43 - this.fontRenderer.getStringWidth(s) / 2, y + 8, 0x8CFF8C);
            } else {
                boolean can = c > 0 && (coins >= c || creative);
                this.coinButton(this.x0 + 300 - 70, y + 5, 53, 14, this.confirm.armed("service" + i + ":" + c) ? "Sure?" : (c > 0 ? String.valueOf(c) : "-"), can, bh && can);
            }
            if (!UiKit.in(mx, my, this.x0 + 12, y, 276, 24)) continue;
            tip = new ArrayList<String>(Arrays.asList(SERVICE_TIP[i]));
            if (c >= 0 && (c != 0 || i == 2)) continue;
            tip.add("\u00a78" + (i == 4 ? "Nothing cursed in your hand." : "Nothing to repair."));
        }
        return tip;
    }
}

