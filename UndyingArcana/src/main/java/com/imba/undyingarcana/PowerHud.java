/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.CombatClient;
import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.RelicClient;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellKeys;
import com.imba.undyingarcana.UiKit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class PowerHud {
    public static volatile SkillNet.MsgPower data;
    private static KeyBinding awakenKey;
    private static KeyBinding domainKey;
    private static KeyBinding formKey;
    private static long receivedAt;
    private float shownMana = -1.0f;
    private float shownStam = -1.0f;
    static int coinPop;
    static long coinPopAt;

    public static void registerKey() {
        awakenKey = new KeyBinding("key.undyingarcana.awaken", KeyConflictContext.IN_GAME, 34, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(awakenKey);
        domainKey = new KeyBinding("key.undyingarcana.domain", KeyConflictContext.IN_GAME, 21, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(domainKey);
        formKey = new KeyBinding("key.undyingarcana.form", KeyConflictContext.IN_GAME, 50, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(formKey);
    }

    public static String domainKeyName() {
        return domainKey == null ? "Y" : domainKey.getDisplayName();
    }

    /** Server text marks keys as {Y} (domain) and {M} (form): show the player's own bindings. */
    static String keys(String s) {
        return s.indexOf('{') < 0 ? s : s.replace("{Y}", PowerHud.domainKeyName()).replace("{M}", PowerHud.formKeyName());
    }

    public static String formKeyName() {
        return formKey == null ? "M" : formKey.getDisplayName();
    }

    public static void receive(SkillNet.MsgPower m) {
        RelicClient.receive(m);
        if (data != null && m.coins > PowerHud.data.coins) {
            coinPop = m.coins - PowerHud.data.coins + (System.currentTimeMillis() - coinPopAt < 1500L ? coinPop : 0);
            coinPopAt = System.currentTimeMillis();
        }
        Coins.clientBalance = m.coins;
        data = m;
        receivedAt = System.currentTimeMillis();
    }

    /** Cuts a HUD line (colour codes kept) to at most px pixels, ending in "..". */
    static String clip(net.minecraft.client.gui.FontRenderer fr, String s, int px) {
        if (px <= 8 || fr.getStringWidth(s) <= px) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && fr.getStringWidth(t + "..") > px) {
            t = t.substring(0, t.length() - 1);
            if (t.endsWith("\u00a7")) {
                t = t.substring(0, t.length() - 1);
            }
        }
        return t + "\u00a77..";
    }

    public static String keyLabel() {
        return awakenKey == null ? "G" : awakenKey.getDisplayName();
    }

    public static boolean canOvercast(EntityPlayer p, SkillNet.MsgPower d, Magic.Spell s) {
        if (p == null || d == null || !s.valid()) {
            return false;
        }
        int cost = s.cost();
        if (d.mana >= cost) {
            return false;
        }
        if (d.manaMax <= 0 || (float)d.mana < 0.5f * (float)d.manaMax) {
            return false;
        }
        float hpCost = Math.max(0.5f, (float)(cost - d.mana) / 25.0f);
        return p.getHealth() - hpCost >= 2.0f;
    }

    public static Magic.Spell[] spells() {
        Magic.Spell[] out = new Magic.Spell[6];
        String[] parts = data == null ? new String[]{} : PowerHud.data.spells.split(";");
        for (int i = 0; i < 6; ++i) {
            out[i] = i < parts.length ? Magic.Spell.decode(parts[i]) : Magic.Spell.decode("0,0,0,0,0");
        }
        return out;
    }

    public static int[] elements() {
        int[] e = new int[]{-1, -1, -1, -1, -1, -1, -1, -1, 1, 1, 1};
        if (data != null) {
            String[] p = PowerHud.data.elements.split(",");
            for (int i = 0; i < e.length && i < p.length; ++i) {
                try {
                    e[i] = Integer.parseInt(p[i].trim());
                    continue;
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
            }
        }
        return e;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        if (mc.world == null) {
            data = null;
            this.shownMana = -1.0f;
            this.shownStam = -1.0f;
            return;
        }
        if (awakenKey == null || mc.player == null) {
            return;
        }
        while (awakenKey.isPressed()) {
            if (data == null || !PowerHud.data.on || mc.currentScreen != null) continue;
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(1, 0, ""));
        }
        while (domainKey != null && domainKey.isPressed()) {
            if (data == null || !PowerHud.data.on || mc.currentScreen != null) continue;
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(34, net.minecraft.client.gui.GuiScreen.isShiftKeyDown() ? 1 : 0, ""));
        }
        while (formKey != null && formKey.isPressed()) {
            if (data == null || !PowerHud.data.on || mc.currentScreen != null) continue;
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(35, net.minecraft.client.gui.GuiScreen.isShiftKeyDown() ? 1 : 0, ""));
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        boolean showStam;
        SkillNet.MsgPower d = data;
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || d == null || !d.on || mc.player == null || mc.player.isSpectator() || DebugToggles.noHud || !ClientSettings.showPowerHud || mc.gameSettings.hideGUI) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        int w = sr.getScaledWidth();
        int h = sr.getScaledHeight();
        FontRenderer fr = mc.fontRenderer;
        float secs = (float)(System.currentTimeMillis() - receivedAt) / 1000.0f;
        long pop = System.currentTimeMillis() - coinPopAt;
        if (coinPop > 0 && pop < 1500L) {
            float t = (float)pop / 1500.0f;
            int alpha = Math.max(8, Math.round(255.0f * (1.0f - t * t)));
            String s = "+" + coinPop;
            int px = w / 2 + 12;
            int py = Math.round((float)(h / 2 - 12) - 10.0f * t);
            GlStateManager.enableBlend();
            GlStateManager.pushMatrix();
            GlStateManager.translate((float)px, (float)py, (float)0.0f);
            GlStateManager.scale((float)0.5f, (float)0.5f, (float)1.0f);
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(new ItemStack(ModItems.SOUL_COIN), 0, 0);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.popMatrix();
            fr.drawStringWithShadow(s, px + 10, py, 0xFFD050 | alpha << 24);
        }
        int right = w / 2 - 91 - 6;
        if (mc.player.getPrimaryHand() == EnumHandSide.RIGHT && !mc.player.getHeldItemOffhand().isEmpty()) {
            right -= 29;
        }
        int bw = 82;
        int x = right - bw;
        SkillCatalog.Info held = SkillCatalog.identify(mc.player.getHeldItemMainhand());
        boolean hasGrim = d.grimoire || Magic.hasGrimoire(mc.player);
        boolean holdingCat = Catalyst.heldKind(mc.player) != 0;
        boolean grim = hasGrim && !SpellKeys.spellMode && (holdingCat || SpellKeys.held() || SpellKeys.chargeSlot >= 0 || SpellKeys.lastCast > 0L && SpellKeys.clientTick - SpellKeys.lastCast >= 0L && SpellKeys.clientTick - SpellKeys.lastCast < 40L);
        boolean caster = hasGrim || holdingCat || held != null && held.isWand();
        boolean showMana = caster || d.mana < d.manaMax;
        boolean bl = showStam = d.staminaMax > 0 && (d.stamina < d.staminaMax || held != null || d.combatFlags != 0 || d.parryCd > 0 || d.dodgeCd > 0);
        if (this.shownMana < 0.0f) {
            this.shownMana = d.mana;
        }
        this.shownMana += ((float)d.mana - this.shownMana) * 0.25f;
        if (this.shownStam < 0.0f) {
            this.shownStam = d.stamina;
        }
        this.shownStam += ((float)d.stamina - this.shownStam) * 0.3f;
        GlStateManager.enableBlend();
        int stackY = h;
        // status lines go above the bars (drawn after them), one per row, cut to fit left of the hotbar
        java.util.List<String> status = new java.util.ArrayList<String>();
        if (d.form != null && !d.form.isEmpty()) {
            status.add(PowerHud.keys(d.form));
        }
        if (d.dom != null && !d.dom.isEmpty()) {
            status.add(PowerHud.keys(d.dom));
        }
        if (d.domainEl >= 0 && d.domainEl < Magic.ELEMENT_NAME.length) {
            status.add("\u00a7d\u2726 " + Magic.ELEMENT_NAME[d.domainEl] + " Domain (-40% MP)");
        }
        if (d.stance == 1) {
            // stance used to sit above the hotbar, on top of the held item's name and the armour row
            status.add("\u00a76\u2694 Breaker stance");
        }
        if (d.variety != 0) {
            status.add(d.variety > 0 ? "§a✦ Variety +" + d.variety + "%" : "§c↻ Repeat " + d.variety + "%");
        }
        if (d.adapt > 0 && d.adapt / 4 < 8) {
            int ae = d.adapt / 4;
            status.add("§c⚠ Adapted: " + Magic.ELEMENT_NAME[ae] + " " + Adaptation.LEVEL[Math.min(3, d.adapt % 4)] + " §7· weak to §a" + Magic.ELEMENT_NAME[Adaptation.COUNTER[ae]]);
        }
        if (showMana) {
            float f = d.manaMax <= 0 ? 0.0f : this.shownMana / (float)d.manaMax;
            UiKit.rect(x - 1, stackY - 10, x + bw + 1, stackY - 3, -1073741824);
            UiKit.rect(x, stackY - 9, x + Math.round((float)bw * Math.max(0.0f, Math.min(1.0f, f))), stackY - 4, -12948752);
            UiKit.rect(x, stackY - 9, x + Math.round((float)bw * Math.max(0.0f, Math.min(1.0f, f))), stackY - 8, -6504193);
            String ms = "\u00a79Mana \u00a7f" + d.mana + "\u00a77/" + d.manaMax;
            fr.drawStringWithShadow(ms, right - fr.getStringWidth(ms), stackY - 19, 0xFFFFFF);
            stackY -= 21;
        }
        if (showStam) {
            float f;
            float f2 = f = d.staminaMax <= 0 ? 0.0f : this.shownStam / (float)d.staminaMax;
            int barCol = (d.combatFlags & 2) != 0 ? -7576 : ((d.combatFlags & 1) != 0 ? -8604440 : ((d.combatFlags & 8) != 0 ? -6737101 : -1662936));
            int hiCol = (d.combatFlags & 2) != 0 ? -1 : -8316;
            UiKit.rect(x - 1, stackY - 10, x + bw + 1, stackY - 3, -1073741824);
            UiKit.rect(x, stackY - 9, x + Math.round((float)bw * Math.max(0.0f, Math.min(1.0f, f))), stackY - 4, barCol);
            UiKit.rect(x, stackY - 9, x + Math.round((float)bw * Math.max(0.0f, Math.min(1.0f, f))), stackY - 8, hiCol);
            String tag = (d.combatFlags & 8) != 0 && (d.combatFlags & 3) == 0 ? "\u00a7cWINDED" : (d.combatFlags & 2) != 0 ? "\u00a7ePARRY" : ((d.combatFlags & 1) != 0 ? "\u00a7bGUARD" : (d.parryCd > 0 ? "\u00a78P:" + String.format("%.1f", Float.valueOf(Math.max(0.0f, (float)d.parryCd - secs * 20.0f) / 20.0f)) : "\u00a77[" + CombatClient.parryLabel() + "]"));
            String ss = "\u00a76Stam \u00a7f" + d.stamina + "\u00a77/" + d.staminaMax;
            int tagEnd = x + fr.getStringWidth(tag) + 4;
            if (right - fr.getStringWidth(ss) < tagEnd) {
                ss = "\u00a76" + d.stamina + "\u00a77/" + d.staminaMax;
            }
            fr.drawStringWithShadow(tag, x, stackY - 19, 0xFFFFFF);
            fr.drawStringWithShadow(ss, Math.max(tagEnd, right - fr.getStringWidth(ss)), stackY - 19, 0xFFFFFF);
            stackY -= 21;
        }
        if (d.canAwaken) {
            String s;
            int ay = stackY - 11;
            int left = Math.max(0, d.awakeLeft - Math.round(secs * 20.0f));
            if (left > 0) {
                float pulse = 0.5f + 0.5f * (float)Math.sin((double)System.currentTimeMillis() / 120.0);
                s = "\u00a76\u2726 AWAKENED \u00a7f" + (left / 20 + 1) + "s";
                int tw = fr.getStringWidth(s);
                UiKit.rect(right - tw - 3, ay - 1, right + 1, ay + 9, Math.round(80.0f + 80.0f * pulse) << 24 | 0x3A2A08);
            } else {
                int cd = Math.max(0, d.awakeCd - Math.round(secs * 20.0f));
                s = cd > 0 ? "\u00a78[" + PowerHud.keyLabel() + "] Awaken \u00a77" + cd / 1200 + ":" + String.format("%02d", cd / 20 % 60) : "\u00a7e[" + PowerHud.keyLabel() + "] Awaken ready";
            }
            fr.drawStringWithShadow(s, right - fr.getStringWidth(s), ay, 0xFFFFFF);
            stackY -= 11;
        }
        int sy = stackY - 11;
        for (String line : status) {
            String cut = PowerHud.clip(fr, line, right - (grim ? 32 : 2));
            fr.drawStringWithShadow(cut, Math.max(2, right - fr.getStringWidth(cut)), sy, 0xFFFFFF);
            sy -= 10;
        }
        if (grim) {
            Magic.Spell[] sp = PowerHud.spells();
            int[] el = PowerHud.elements();
            int n = Math.min(6, el[10]);
            // as many slots per row as fit left of the bars (one column on a narrow screen)
            int per = Math.max(1, Math.min(n, (x - 8) / 25));
            int x0 = Math.max(2, x - 6 - per * 25 + 3);
            for (int i = 0; i < n; ++i) {
                int bx = x0 + i % per * 25;
                int by = h - 23 - i / per * 34;
                Magic.Spell s = sp[i];
                int e1 = s.which >= 0 && s.which < 8 && el[s.which] >= 0 ? el[s.which] : el[0];
                int e2 = s.which2 >= 0 && s.which2 < 8 ? el[s.which2] : -1;
                int col = e1 >= 0 ? Magic.ELEMENT_RGB[e1] : 0x808080;
                int col2 = e2 >= 0 && e2 != e1 ? Magic.ELEMENT_RGB[e2] : col;
                boolean ok = s.valid() && d.mana >= s.cost();
                boolean over = !ok && PowerHud.canOvercast(mc.player, d, s);
                UiKit.rect(bx, by, bx + 22, by + 22, -1073083888);
                if (s.shape >= 0 && s.shape < Magic.SHAPE.length) {
                    PowerHud.icon(mc, Magic.SHAPE[s.shape], bx + 3, by + 3, col, col2, ok || over ? 1.0f : 0.4f);
                }
                if (SpellKeys.chargeSlot == i) {
                    int ch = Math.round(20.0f * SpellKeys.charge());
                    UiKit.rect(bx + 1, by + 21 - ch, bx + 21, by + 21, 0x60FFFFFF);
                }
                int built = SpellKeys.chargeSlot == i ? SpellKeys.rings() : 0;
                int pips = Math.min(10, s.rings);
                int step = pips > 6 ? 2 : 3;
                for (int r = 0; r < pips; ++r) {
                    int py = by + 19 - r * step - (step - 1);
                    UiKit.rect(bx + 19, py, bx + 21, py + step - 1, r < built ? 0xFF000000 | col : -1868521312);
                }
                int cd = Math.max(0, d.spellCd[i] - Math.round(secs * 20.0f));
                if (cd > 0 && s.valid()) {
                    float f = Math.min(1.0f, (float)cd / (float)Math.max(1, s.cooldown()));
                    UiKit.rect(bx + 1, by + 1 + Math.round(20.0f * (1.0f - f)), bx + 21, by + 21, -1610612736);
                }
                String k = SpellKeys.label(i);
                boolean isSel = i == SpellKeys.activeSlot;
                fr.drawStringWithShadow(k, bx + 11 - fr.getStringWidth(k) / 2, by - 9, isSel ? 16771176 : 13154448);
                UiKit.rect(bx, by, bx + 22, by + 1, isSel ? -7584 : 0xFF000000 | col);
                UiKit.rect(bx, by + 21, bx + 22, by + 22, isSel ? -7584 : (ok ? 0xFF000000 | col2 : (over ? 0xFFDD3344 : -3129280)));
                if (over) {
                    fr.drawStringWithShadow("\u00a7c\u2726", bx + 1, by + 1, 0xFF5555);
                }
                if (!isSel) continue;
                UiKit.rect(bx, by, bx + 1, by + 22, -7584);
                UiKit.rect(bx + 21, by, bx + 22, by + 22, -7584);
            }
        }
        if (SpellKeys.spellMode && hasGrim) {
            PowerHud.spellHotbar(mc, fr, d, w, h, secs);
        }
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private static void spellHotbar(Minecraft mc, FontRenderer fr, SkillNet.MsgPower d, int w, int h, float secs) {
        Magic.Spell[] sp = PowerHud.spells();
        int[] el = PowerHud.elements();
        int n = Math.max(1, Math.min(6, el[10]));
        int hx = w / 2 - 91;
        int frame = -5213953;
        UiKit.rect(hx - 1, h - 23, hx + 183, h - 22, frame);
        UiKit.rect(hx - 1, h - 23, hx, h, frame);
        UiKit.rect(hx + 182, h - 23, hx + 183, h, frame);
        GlStateManager.disableDepth();
        for (int i = 0; i < n; ++i) {
            int cd;
            int bx = hx + 1 + i * 20;
            int by = h - 21;
            Magic.Spell s = sp[i];
            int e1 = s.which >= 0 && s.which < 8 && el[s.which] >= 0 ? el[s.which] : el[0];
            int e2 = s.which2 >= 0 && s.which2 < 8 ? el[s.which2] : -1;
            int col = e1 >= 0 ? Magic.ELEMENT_RGB[e1] : 0x808080;
            int col2 = e2 >= 0 && e2 != e1 ? Magic.ELEMENT_RGB[e2] : col;
            boolean ok = s.valid() && d.mana >= s.cost();
            boolean over = !ok && PowerHud.canOvercast(mc.player, d, s);
            UiKit.rect(bx, by, bx + 20, by + 20, -267121634);
            if (s.valid() && s.shape >= 0 && s.shape < Magic.SHAPE.length) {
                PowerHud.icon(mc, Magic.SHAPE[s.shape], bx + 2, by + 2, col, col2, ok || over ? 1.0f : 0.4f);
            } else {
                fr.drawStringWithShadow("-", bx + 8, by + 6, 0x606060);
            }
            if (SpellKeys.chargeSlot == i) {
                int ch = Math.round(18.0f * SpellKeys.charge());
                UiKit.rect(bx + 1, by + 19 - ch, bx + 19, by + 19, 0x60FFFFFF);
            }
            if ((cd = Math.max(0, d.spellCd[i] - Math.round(secs * 20.0f))) > 0 && s.valid()) {
                float f = Math.min(1.0f, (float)cd / (float)Math.max(1, s.cooldown()));
                UiKit.rect(bx + 1, by + 1 + Math.round(18.0f * (1.0f - f)), bx + 19, by + 19, -1610612736);
            }
            UiKit.rect(bx, by + 19, bx + 20, by + 20, ok ? 0xFF000000 | col : (over ? 0xFFDD3344 : -3129280));
            fr.drawStringWithShadow(SpellKeys.label(i), bx + 2, by + 1, 15259903);
        }
        GlStateManager.enableDepth();
    }

    public static void icon(Minecraft mc, String shape, int x, int y, int col, int col2, float bright) {
        String key = shape.toLowerCase();
        if ("meteor".equals(key)) {
            key = "rain";
        } else if ("boomerang".equals(key)) {
            key = "orbit";
        } else if ("grapple".equals(key)) {
            key = "chain";
        }
        mc.getTextureManager().bindTexture(new ResourceLocation("undyingarcana", "textures/gui/spell_" + key + ".png"));
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
        GlStateManager.color((float)((float)(col >> 16 & 0xFF) / 255.0f * bright), (float)((float)(col >> 8 & 0xFF) / 255.0f * bright), (float)((float)(col & 0xFF) / 255.0f * bright), (float)0.85f);
        Gui.drawModalRectWithCustomSizedTexture((int)x, (int)y, (float)0.0f, (float)0.0f, (int)16, (int)16, (float)16.0f, (float)32.0f);
        float r = (0.55f + 0.45f * (float)(col2 >> 16 & 0xFF) / 255.0f) * bright;
        float g = (0.55f + 0.45f * (float)(col2 >> 8 & 0xFF) / 255.0f) * bright;
        float b = (0.55f + 0.45f * (float)(col2 & 0xFF) / 255.0f) * bright;
        GlStateManager.color((float)r, (float)g, (float)b, (float)1.0f);
        Gui.drawModalRectWithCustomSizedTexture((int)x, (int)y, (float)0.0f, (float)16.0f, (int)16, (int)16, (float)16.0f, (float)32.0f);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }
}

