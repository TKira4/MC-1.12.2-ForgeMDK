package com.imba.undyingarcana;

import com.google.gson.Gson;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Traveling Arcane Merchant UI: clean dark-stone & antique-gold 2x2 showcase of 4 rotating rare deals.
 * Hover any deal for full ItemStack tooltip; click BUY to purchase once per visit.
 */
@SideOnly(Side.CLIENT)
public class GuiTravelMerchant extends GuiScreen {
    private static final Gson GSON = new Gson();
    private static final int W = 324;
    private static final int H = 198;
    private static final int CARD_W = 146;
    private static final int CARD_H = 62;
    private static final int GAP_X = 10;
    private static final int GAP_Y = 8;
    private static final int[] RARITY_RGB = {0x5FA8FF, 0xC474FF, 0xFFD054};

    private final UiKit.Anim anim = new UiKit.Anim();
    private final UiKit.Confirm confirm = new UiKit.Confirm();
    private final ItemStack coinIcon = new ItemStack(ModItems.SOUL_COIN);
    private EntityArcaneMerchant.Payload data = new EntityArcaneMerchant.Payload();
    private final List<ItemStack> stacks = new ArrayList<ItemStack>();
    private long openedAtMs;
    /** What the merchant says, below the wares: each line in its rows, one after the other. */
    private final List<List<String>> talk = new ArrayList<List<String>>();
    private int talkH;
    private long talkFrom;
    private int x0, y0;

    public GuiTravelMerchant(String json) {
        this.update(json);
    }

    public void update(String json) {
        this.stacks.clear();
        try {
            EntityArcaneMerchant.Payload p = GSON.fromJson(json, EntityArcaneMerchant.Payload.class);
            if (p != null) {
                if (p.says == null || p.says.length == 0) {
                    // a purchase brings the wares anew, not the words
                    p.says = this.data.says;
                }
                this.data = p;
                if (this.data.offers != null) {
                    for (EntityArcaneMerchant.Offer o : this.data.offers) {
                        ItemStack s;
                        try {
                            s = Shop.stack(o.spec);
                        } catch (RuntimeException ex) {
                            s = ItemStack.EMPTY;
                        }
                        this.stacks.add(s);
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        this.openedAtMs = System.currentTimeMillis();
    }

    @Override
    public void initGui() {
        this.talk.clear();
        this.talkH = 0;
        for (int i : this.data.says) {
            List<String> rows = StoryClient.even("\u201c" + I18n.format(StoryClient.K + "merchant." + i) + "\u201d", W - 28);
            this.talk.add(rows);
            this.talkH += rows.size() * 11 + 3;
        }
        this.talkH += this.talk.isEmpty() ? 0 : 14;
        if (this.talkFrom == 0L) {
            this.talkFrom = System.currentTimeMillis();
        }
        this.x0 = (this.width - W) / 2;
        this.y0 = (this.height - H - this.talkH) / 2;
    }

    private void drawTalk() {
        int y = this.y0 + H + 4;
        UiKit.rect(this.x0, y, this.x0 + W, y + this.talkH - 4, 0xD8100C0A);
        UiKit.rect(this.x0, y, this.x0 + 2, y + this.talkH - 4, UiKit.GOLD_DARK);
        y += 7;
        for (int i = 0; i < this.talk.size(); ++i) {
            // the second waits until the first is read
            float a = Math.min(1.0f, (System.currentTimeMillis() - this.talkFrom - 300L - i * 3200L) / 500.0f);
            for (String r : this.talk.get(i)) {
                if (a > 0.04f) {
                    GlStateManager.enableBlend();
                    StoryClient.write(r, this.x0 + 14, y, Math.round(a * 255.0f) << 24 | 0xF4EEE0);
                }
                y += 11;
            }
            y += 3;
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private int remainingSec() {
        long elapsed = (System.currentTimeMillis() - this.openedAtMs) / 1000L;
        return (int) Math.max(0L, (long) this.data.leftSec - elapsed);
    }

    private int cardX(int idx) {
        return this.x0 + 11 + (idx % 2) * (CARD_W + GAP_X);
    }

    private int cardY(int idx) {
        return this.y0 + 44 + (idx / 2) * (CARD_H + GAP_Y);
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
        return UiKit.fit(this, W, H + this.talkH);
    }

    private void drawFitted(int mx, int my, float pt) {
        UiKit.beginOpen(this.anim, this.x0 + W / 2, this.y0 + H / 2);
        if (!this.talk.isEmpty()) {
            this.drawTalk();
        }

        // Main stone & antique gold frame
        UiKit.panel(this.x0, this.y0, W, H);

        // Header bar: Merchant Name on left, timer + Soul Coins on right
        String title = this.data.merchantName != null && !this.data.merchantName.isEmpty()
                ? this.data.merchantName : "\u00a76\u2726 Traveling Arcane Merchant";
        this.fontRenderer.drawStringWithShadow(title, this.x0 + 12, this.y0 + 10, UiKit.GOLD_TEXT);

        // Departure countdown
        int sec = this.remainingSec();
        String timeStr = String.format("%d:%02d", sec / 60, sec % 60);
        String timerLabel = (sec <= 30 ? "\u00a7c" : "\u00a77") + "Departs " + timeStr;
        int tw = this.fontRenderer.getStringWidth(timerLabel);
        this.fontRenderer.drawStringWithShadow(timerLabel, this.x0 + W - 12 - tw, this.y0 + 10, UiKit.SOFT);

        // Subtitle + Soul Coin balance row
        this.fontRenderer.drawString("Limited rare caravan wares \u00b7 1 per offer", this.x0 + 12, this.y0 + 24, UiKit.MUTED);
        String coinStr = String.valueOf(this.data.coins);
        int cw = this.fontRenderer.getStringWidth(coinStr);
        int cx = this.x0 + W - 14 - cw;
        this.fontRenderer.drawStringWithShadow(coinStr, cx, this.y0 + 24, UiKit.GOLD);
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx - 14.0f, this.y0 + 21.0f, 0.0f);
        GlStateManager.scale(0.78f, 0.78f, 1.0f);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(this.coinIcon, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();

        // Divider hairline
        UiKit.rect(this.x0 + 11, this.y0 + 36, this.x0 + W - 11, this.y0 + 37, UiKit.GOLD_DARK);

        // 2x2 Showcase Deal Cards
        ItemStack hoveredStack = ItemStack.EMPTY;
        int count = this.data.offers == null ? 0 : Math.min(4, this.data.offers.size());
        for (int i = 0; i < count; ++i) {
            EntityArcaneMerchant.Offer o = this.data.offers.get(i);
            ItemStack st = i < this.stacks.size() ? this.stacks.get(i) : ItemStack.EMPTY;
            int x = this.cardX(i);
            int y = this.cardY(i);
            boolean hov = mx >= x && mx <= x + CARD_W && my >= y && my <= y + CARD_H;
            if (hov && !st.isEmpty()) {
                hoveredStack = st;
            }
            int accent = RARITY_RGB[Math.max(0, Math.min(2, o.rarity))];
            int bg = o.bought ? 0xCC111014 : (hov ? UiKit.CARD_HI : UiKit.CARD);
            int border = o.bought ? 0xFF3A3542 : (hov ? (0xFF000000 | accent) : 0xFF473C30);

            UiKit.rect(x, y, x + CARD_W, y + CARD_H, bg);
            // 1px border
            UiKit.rect(x, y, x + CARD_W, y + 1, border);
            UiKit.rect(x, y + CARD_H - 1, x + CARD_W, y + CARD_H, border);
            UiKit.rect(x, y, x + 1, y + CARD_H, border);
            UiKit.rect(x + CARD_W - 1, y, x + CARD_W, y + CARD_H, border);
            // Left rarity accent bar
            UiKit.rect(x + 1, y + 1, x + 3, y + CARD_H - 1, o.bought ? 0xFF4A4A54 : (0xFF000000 | accent));

            // Item icon pedestal (left)
            int ix = x + 8, iy = y + 14;
            UiKit.rect(ix, iy, ix + 30, iy + 30, 0xB009080C);
            UiKit.rect(ix, iy, ix + 30, iy + 1, 0xFF3C3328);
            UiKit.rect(ix, iy + 29, ix + 30, iy + 30, 0xFF3C3328);
            if (!st.isEmpty()) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(ix + 3.0f, iy + 3.0f, 0.0f);
                GlStateManager.scale(1.5f, 1.5f, 1.0f);
                RenderHelper.enableGUIStandardItemLighting();
                this.itemRender.renderItemAndEffectIntoGUI(st, 0, 0);
                RenderHelper.disableStandardItemLighting();
                GlStateManager.popMatrix();
                if (st.getCount() > 1) {
                    String cnt = "x" + st.getCount();
                    int cntW = this.fontRenderer.getStringWidth(cnt);
                    this.fontRenderer.drawStringWithShadow(cnt, ix + 29 - cntW, iy + 21, 0xFFFFFF);
                }
            }

            // Discount / rarity badge top-right
            if (o.badge != null && !o.badge.isEmpty()) {
                int bw = this.fontRenderer.getStringWidth(o.badge) + 6;
                int bx = x + CARD_W - bw - 5;
                int by = y + 5;
                UiKit.rect(bx, by, bx + bw, by + 11, o.bought ? 0xAA26242C : 0xCC2A1C12);
                this.fontRenderer.drawString(o.badge, bx + 3, by + 2, o.bought ? UiKit.MUTED : accent);
            }

            // Item Name (clipped neatly)
            String name = st.isEmpty() ? o.spec : st.getDisplayName();
            int nameMax = CARD_W - 48;
            String clipped = this.fontRenderer.trimStringToWidth(name, nameMax);
            if (!clipped.equals(name) && clipped.length() > 2) {
                clipped = clipped.substring(0, clipped.length() - 1) + "\u2026";
            }
            this.fontRenderer.drawStringWithShadow(clipped, x + 43, y + 19, o.bought ? UiKit.MUTED : 0xFFF3E9D2);

            // Price line (original muted + discounted gold)
            String priceTxt = "\u00a76" + o.price + "c";
            if (o.origPrice > o.price) {
                priceTxt = "\u00a78\u00a7m" + o.origPrice + "\u00a7r " + priceTxt;
            }
            this.fontRenderer.drawStringWithShadow(priceTxt, x + 43, y + 32, UiKit.GOLD);

            // Action button bottom-right
            int btnW = 54, btnH = 14;
            int btnX = x + CARD_W - btnW - 6;
            int btnY = y + CARD_H - btnH - 5;
            boolean canAfford = this.data.coins >= o.price;
            boolean btnHov = !o.bought && mx >= btnX && mx <= btnX + btnW && my >= btnY && my <= btnY + btnH;
            int btnBg = o.bought ? 0xCC1E2620 : (canAfford ? (btnHov ? 0xFF3E6A42 : 0xFF284A2E) : 0xCC482224);
            int btnEdge = o.bought ? 0xFF425948 : (canAfford ? 0xFF7AD682 : 0xFF8C4246);
            UiKit.rect(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
            UiKit.rect(btnX, btnY, btnX + btnW, btnY + 1, btnEdge);
            UiKit.rect(btnX, btnY + btnH - 1, btnX + btnW, btnY + btnH, btnEdge);
            String label = o.bought ? "\u2713 CLAIMED" : (canAfford ? (this.confirm.armed(i + o.spec) ? "SURE?" : "BUY") : "LOW COINS");
            int lw = this.fontRenderer.getStringWidth(label);
            int lcol = o.bought ? 0xFF8CD696 : (canAfford ? 0xFFFFFFFF : 0xFFE88A8A);
            this.fontRenderer.drawStringWithShadow(label, btnX + (btnW - lw) / 2, btnY + 3, lcol);
        }

        // Footer hint
        String foot = "Hover to inspect \u00b7 click twice to buy \u00b7 ESC to close";
        int fw = this.fontRenderer.getStringWidth(foot);
        this.fontRenderer.drawString(foot, this.x0 + (W - fw) / 2, this.y0 + H - 15, UiKit.FAINT);

        UiKit.endOpen();

        // Draw native full ItemStack tooltip outside transform
        if (!hoveredStack.isEmpty()) {
            this.renderToolTip(hoveredStack, mx, my);
        }
        super.drawScreen(mx, my, pt);
    }

    @Override
    protected void mouseClicked(int rawX, int rawY, int btn) throws IOException {
        int mx = UiKit.fitX(this, this.fitScale(), rawX);
        int my = UiKit.fitY(this, this.fitScale(), rawY);
        super.mouseClicked(mx, my, btn);
        if (btn != 0 || this.data.offers == null) {
            return;
        }
        int count = Math.min(4, this.data.offers.size());
        for (int i = 0; i < count; ++i) {
            EntityArcaneMerchant.Offer o = this.data.offers.get(i);
            if (o.bought || this.data.coins < o.price) {
                continue;
            }
            int x = this.cardX(i);
            int y = this.cardY(i);
            if (mx >= x && mx <= x + CARD_W && my >= y && my <= y + CARD_H) {
                UiKit.click();
                if (!this.confirm.click(i + o.spec)) {
                    return;
                }
                SkillNet.NET.sendToServer(new SkillNet.MsgEconAct(13, i, this.data.entityId));
                return;
            }
        }
    }
}
