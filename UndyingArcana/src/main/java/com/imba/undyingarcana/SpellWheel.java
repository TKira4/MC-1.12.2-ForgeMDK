/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellKeys;
import com.imba.undyingarcana.UiKit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

@SideOnly(value=Side.CLIENT)
public class SpellWheel {
    private static boolean wasHeld;
    private static float curX;
    private static float curY;
    private static int hovered;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        float dy;
        float len;
        boolean active;
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        boolean bl = active = mc.player != null && mc.currentScreen == null && mc.inGameHasFocus && PowerHud.data != null && PowerHud.data.on && PowerHud.data.grimoire && SpellKeys.heldLong() && SpellKeys.chargeSlot < 0;
        if (!active) {
            if (wasHeld && hovered >= 0 && mc.player != null) {
                SpellKeys.activeSlot = hovered;
                SpellKeys.lastCast = SpellKeys.clientTick;
                mc.player.sendStatusMessage(new TextComponentString("\u00a7dActive Spell: \u00a7f#" + (hovered + 1)), true);
            }
            wasHeld = false;
            curX = 0.0f;
            curY = 0.0f;
            hovered = -1;
            return;
        }
        if (!wasHeld) {
            wasHeld = true;
            curX = 0.0f;
            curY = 0.0f;
            hovered = -1;
        }
        int open = Math.max(1, Math.min(6, PowerHud.elements()[10]));
        float dx = (float)Mouse.getDX() * 0.45f;
        if ((len = (float)Math.sqrt((curX += dx) * curX + (curY += (dy = (float)(-Mouse.getDY()) * 0.45f)) * curY)) > 52.0f) {
            curX = curX / len * 52.0f;
            curY = curY / len * 52.0f;
            len = 52.0f;
        }
        if (len >= 14.0f) {
            int idx;
            double ang = Math.atan2(curY, curX) + 1.5707963267948966;
            if (ang < 0.0) {
                ang += Math.PI * 2;
            }
            hovered = (idx = (int)Math.floor((ang + 0.5235987755982988) / 1.0471975511965976) % 6) < open ? idx : -1;
        } else {
            hovered = -1;
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!wasHeld || hovered < 0 || !e.isButtonstate()) {
            return;
        }
        if (e.getButton() == 0) {
            SpellKeys.activeSlot = hovered;
            SpellKeys.lastCast = SpellKeys.clientTick;
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(4, hovered, "0"));
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || !wasHeld || DebugToggles.noHud) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        SkillNet.MsgPower d = PowerHud.data;
        if (mc.player == null || d == null || !d.on || !d.grimoire || mc.gameSettings.hideGUI) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        FontRenderer fr = mc.fontRenderer;
        int cx = sr.getScaledWidth() / 2;
        int cy = sr.getScaledHeight() / 2;
        int[] el = PowerHud.elements();
        int open = Math.max(1, Math.min(6, el[10]));
        Magic.Spell[] sp = PowerHud.spells();
        GlStateManager.enableBlend();
        int px = cx + Math.round(curX * 0.7f);
        int py = cy + Math.round(curY * 0.7f);
        UiKit.rect(px - 2, py - 2, px + 2, py + 2, -285218704);
        int radius = 46;
        for (int i = 0; i < 6; ++i) {
            int col2;
            double ang = -1.5707963267948966 + (double)i * 1.0471975511965976;
            int bx = cx + (int)Math.round(Math.cos(ang) * (double)radius) - 12;
            int by = cy + (int)Math.round(Math.sin(ang) * (double)radius) - 12;
            boolean unlocked = i < open;
            boolean sel = i == hovered || hovered < 0 && i == SpellKeys.activeSlot;
            Magic.Spell s = sp[i];
            int e1 = s.which >= 0 && s.which < 8 && el[s.which] >= 0 ? el[s.which] : el[0];
            int e2 = s.which2 >= 0 && s.which2 < 8 ? el[s.which2] : -1;
            int col = e1 >= 0 ? Magic.ELEMENT_RGB[e1] : 0x707078;
            int n = col2 = e2 >= 0 && e2 != e1 ? Magic.ELEMENT_RGB[e2] : col;
            int border = !unlocked ? -14146008 : (sel ? -7584 : 0xFF000000 | col);
            int fill = !unlocked ? -1609560558 : (sel ? -399891950 : -938735088);
            UiKit.rect(bx, by, bx + 24, by + 24, border);
            UiKit.rect(bx + 1, by + 1, bx + 23, by + 23, fill);
            if (unlocked && s.shape >= 0 && s.shape < Magic.SHAPE.length) {
                boolean ok = s.valid() && (d.mana >= s.cost() || PowerHud.canOvercast(mc.player, d, s));
                PowerHud.icon(mc, Magic.SHAPE[s.shape], bx + 4, by + 4, col, col2, ok ? 1.0f : 0.45f);
            } else if (!unlocked) {
                fr.drawString("X", bx + 9, by + 8, 0x555058);
            }
            String num = String.valueOf(i + 1);
            fr.drawStringWithShadow(num, bx + 2, by + 1, sel ? -7584 : 13154448);
        }
        int showSlot = hovered >= 0 ? hovered : SpellKeys.activeSlot;
        String label = SpellKeys.comboChain ? "\u00a76CHAIN ON \u00a77| Slot #" + (showSlot + 1) : "\u00a7dSpell #" + (showSlot + 1) + " \u00a77(LMB cast)";
        fr.drawStringWithShadow(label, cx - fr.getStringWidth(label) / 2, cy + radius + 18, 0xFFFFFF);
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    static {
        hovered = -1;
    }
}

