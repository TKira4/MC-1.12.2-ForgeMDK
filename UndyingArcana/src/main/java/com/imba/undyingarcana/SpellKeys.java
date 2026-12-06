/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Keyboard
 *  org.lwjgl.input.Mouse
 *  org.lwjgl.opengl.GL11
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.ItemGun;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.RelicClient;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillShapes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

@SideOnly(value=Side.CLIENT)
public class SpellKeys {
    public static KeyBinding KEY;
    public static long lastCast;
    public static boolean spellMode;
    public static final int HOLD_TICKS = 5;
    private static long vDownTick;
    private static boolean vUsed;
    private static boolean vWasDown;
    public static int chargeSlot;
    public static int activeSlot;
    public static boolean comboChain;
    private static long chainResetTick;
    public static boolean quickCastCharging;
    public static long chargeStart;
    public static long clientTick;
    private static int ringSound;

    public static void register() {
        KEY = new KeyBinding("key.undyingarcana.spellcast", KeyConflictContext.IN_GAME, KeyModifier.NONE, 47, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(KEY);
    }

    public static boolean held() {
        Minecraft mc = Minecraft.getMinecraft();
        if (KEY == null || mc.player == null || mc.currentScreen != null) {
            return false;
        }
        int code = KEY.getKeyCode();
        if (code < 0) {
            int b = code + 100;
            return b >= 0 && b < Mouse.getButtonCount() && Mouse.isButtonDown((int)b);
        }
        return code > 0 && code < 256 && Keyboard.isKeyDown((int)code);
    }

    public static String label(int i) {
        String key;
        KeyBinding k = Minecraft.getMinecraft().gameSettings.keyBindsHotbar[i];
        String string = key = k.getKeyCode() > 0 ? Keyboard.getKeyName((int)k.getKeyCode()) : "?";
        return key == null ? "?" : (key.length() > 3 ? key.substring(0, 3) : key);
    }

    public static String keyName() {
        String n = KEY == null || KEY.getKeyCode() <= 0 ? null : Keyboard.getKeyName((int)KEY.getKeyCode());
        return n == null ? "?" : n;
    }

    public static boolean heldLong() {
        return SpellKeys.held() && vDownTick >= 0L && clientTick - vDownTick >= 5L;
    }

    public static void markUsed() {
        vUsed = true;
    }

    private static boolean canSpell() {
        return RelicClient.on() && PowerHud.data != null && PowerHud.data.grimoire;
    }

    private static int openSlots() {
        return Math.max(1, Math.min(6, PowerHud.elements()[10]));
    }

    private static void setMode(Minecraft mc, boolean on) {
        spellMode = on;
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK, 0.4f, on ? 1.4f : 0.9f);
            mc.player.sendStatusMessage(new TextComponentString(on ? "\u00a7d\u2726 Spell mode \u00a7f- keys 1-" + SpellKeys.openSlots() + " cast, tap \u00a7e" + SpellKeys.keyName() + "\u00a7f to leave" : "\u00a77Spell mode off"), true);
        }
    }

    private static void press(int i, boolean byMouse) {
        activeSlot = i;
        if (PowerHud.spells()[i].rings <= 0) {
            lastCast = clientTick;
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(4, i, "0"));
            return;
        }
        chargeSlot = i;
        quickCastCharging = byMouse;
        chargeStart = clientTick;
        ringSound = 0;
    }

    private static void release() {
        int ticks = (int)Math.max(0L, clientTick - chargeStart);
        lastCast = clientTick;
        SkillNet.NET.sendToServer(new SkillNet.MsgAct(4, chargeSlot, String.valueOf(ticks)));
        chargeSlot = -1;
    }

    static int ringTicks() {
        SkillNet.MsgPower d = PowerHud.data;
        return d == null || d.ringTicks <= 0 ? 12 : d.ringTicks;
    }

    public static int maxRings() {
        return chargeSlot < 0 ? 0 : Math.max(0, Math.min(10, PowerHud.spells()[SpellKeys.chargeSlot].rings));
    }

    public static int rings() {
        if (chargeSlot < 0) {
            return 0;
        }
        return (int)Math.max(0L, Math.min((long)SpellKeys.maxRings(), (clientTick - chargeStart) / (long)SpellKeys.ringTicks()));
    }

    public static float ringProgress() {
        if (chargeSlot < 0 || SpellKeys.rings() >= SpellKeys.maxRings()) {
            return 1.0f;
        }
        return (float)(Math.max(0L, clientTick - chargeStart) % (long)SpellKeys.ringTicks()) / (float)SpellKeys.ringTicks();
    }

    public static float charge() {
        int m = SpellKeys.maxRings();
        return m <= 0 ? 0.0f : Math.min(1.0f, ((float)SpellKeys.rings() + (SpellKeys.rings() < m ? SpellKeys.ringProgress() : 0.0f)) / (float)m);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        boolean v;
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        ++clientTick;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.isDead || mc.currentScreen != null) {
            chargeSlot = -1;
            quickCastCharging = false;
            vWasDown = false;
            vDownTick = -1L;
            if (mc.player == null || mc.player.isDead) {
                spellMode = false;
            }
            return;
        }
        if (spellMode && !SpellKeys.canSpell()) {
            spellMode = false;
        }
        if ((v = SpellKeys.held()) && !vWasDown) {
            vDownTick = clientTick;
            vUsed = false;
        } else if (!v && vWasDown) {
            if (!vUsed && vDownTick >= 0L && clientTick - vDownTick < 5L && SpellKeys.canSpell()) {
                SpellKeys.setMode(mc, !spellMode);
            }
            vDownTick = -1L;
        }
        vWasDown = v;
        if (chargeSlot >= 0) {
            if (!quickCastCharging && !SpellKeys.held()) {
                KeyBinding hk = mc.gameSettings.keyBindsHotbar[chargeSlot];
                if (!spellMode) {
                    chargeSlot = -1;
                } else if (hk.getKeyCode() <= 0 || !Keyboard.isKeyDown((int)hk.getKeyCode())) {
                    SpellKeys.release();
                }
            } else if (quickCastCharging && !Mouse.isButtonDown((int)1)) {
                int ticks = (int)Math.max(0L, clientTick - chargeStart);
                lastCast = clientTick;
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(4, chargeSlot, String.valueOf(ticks)));
                chargeSlot = -1;
                quickCastCharging = false;
            }
        }
    }

    private static boolean canQuickCast(Minecraft mc) {
        if (mc.player == null || mc.player.isSneaking() || PowerHud.data == null || !PowerHud.data.grimoire) {
            return false;
        }
        ItemStack main = mc.player.getHeldItemMainhand();
        ItemStack off = mc.player.getHeldItemOffhand();
        if (Catalyst.kind(main) != 0) {
            return true;
        }
        if (Catalyst.kind(off) != 0) {
            if (main.isEmpty()) {
                return true;
            }
            if (main.getItemUseAction() != EnumAction.NONE || main.getItem() instanceof ItemBlock || main.getItem() instanceof ItemGun || Magic.isGrimoire(main)) {
                return false;
            }
            return mc.objectMouseOver == null || mc.objectMouseOver.typeOfHit != RayTraceResult.Type.BLOCK;
        }
        return false;
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null || !RelicClient.on() || PowerHud.data == null || !PowerHud.data.grimoire) {
            return;
        }
        int wheel = e.getDwheel();
        if (wheel != 0 && SpellKeys.held()) {
            SpellKeys.markUsed();
            int open = Math.max(1, Math.min(6, PowerHud.elements()[10]));
            activeSlot = (activeSlot + (wheel > 0 ? -1 : 1) + open) % open;
            lastCast = clientTick;
            mc.player.sendStatusMessage(new TextComponentString("\u00a7dActive Spell: \u00a7f#" + (activeSlot + 1)), true);
            e.setCanceled(true);
            return;
        }
        if (e.getButton() == 1) {
            if (e.isButtonstate()) {
                if (chargeSlot < 0 && SpellKeys.canQuickCast(mc)) {
                    int open = Math.max(1, Math.min(6, PowerHud.elements()[10]));
                    if (comboChain && clientTick > chainResetTick) {
                        activeSlot = 0;
                    }
                    if (activeSlot >= open) {
                        activeSlot = 0;
                    }
                    if (PowerHud.spells()[SpellKeys.activeSlot].rings <= 0) {
                        lastCast = clientTick;
                        SkillNet.NET.sendToServer(new SkillNet.MsgAct(4, activeSlot, "0"));
                        SpellKeys.advanceChain(open);
                    } else {
                        chargeSlot = activeSlot;
                        quickCastCharging = true;
                        chargeStart = clientTick;
                        ringSound = 0;
                    }
                    e.setCanceled(true);
                }
            } else if (quickCastCharging && chargeSlot >= 0) {
                int ticks = (int)Math.max(0L, clientTick - chargeStart);
                lastCast = clientTick;
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(4, chargeSlot, String.valueOf(ticks)));
                int open = Math.max(1, Math.min(6, PowerHud.elements()[10]));
                SpellKeys.advanceChain(open);
                chargeSlot = -1;
                quickCastCharging = false;
                e.setCanceled(true);
            }
        }
    }

    private static void advanceChain(int open) {
        if (!comboChain || open <= 1) {
            return;
        }
        int cap = Math.min(3, open);
        activeSlot = (activeSlot + 1) % cap;
        chainResetTick = clientTick + 70L;
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null || !RelicClient.on() || PowerHud.data == null || !PowerHud.data.grimoire) {
            chargeSlot = -1;
            quickCastCharging = false;
            return;
        }
        KeyBinding[] hb = mc.gameSettings.keyBindsHotbar;
        int key = Keyboard.getEventKey();
        boolean down = Keyboard.getEventKeyState();
        if (down && KEY != null && key == KEY.getKeyCode() && GuiScreen.isShiftKeyDown()) {
            SpellKeys.markUsed();
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(8, 0, ""));
            while (KEY.isPressed()) {
            }
            return;
        }
        if (!down && !quickCastCharging && chargeSlot >= 0 && key == hb[chargeSlot].getKeyCode()) {
            SpellKeys.release();
            return;
        }
        if (spellMode && !SpellKeys.held()) {
            int open = SpellKeys.openSlots();
            for (int i = 0; i < hb.length; ++i) {
                if (i >= open) {
                    if (!hb[i].isKeyDown()) continue;
                    SpellKeys.setMode(mc, false);
                    continue;
                }
                boolean pressed = false;
                while (hb[i].isPressed()) {
                    pressed = true;
                }
                if (!pressed || chargeSlot >= 0) continue;
                SpellKeys.press(i, false);
            }
            return;
        }
        if (!SpellKeys.held()) {
            return;
        }
        for (int i = 0; i < hb.length; ++i) {
            boolean pressed = false;
            while (hb[i].isPressed()) {
                pressed = true;
            }
            if (pressed) {
                SpellKeys.markUsed();
            }
            if (!pressed || i >= 6 || chargeSlot >= 0) continue;
            SpellKeys.press(i, false);
        }
        while (KEY.isPressed()) {
        }
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (chargeSlot < 0 || mc.player == null) {
            return;
        }
        Magic.Spell s = PowerHud.spells()[chargeSlot];
        int built = SpellKeys.rings();
        if (built > ringSound) {
            ringSound = built;
            mc.player.playSound(SoundEvents.BLOCK_NOTE_CHIME, 0.6f, 0.8f + 0.15f * (float)built);
            mc.player.playSound(SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, 0.45f, 0.9f + 0.12f * (float)built);
            if (built >= SpellKeys.maxRings()) {
                mc.player.playSound(SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 0.7f, 1.5f);
            }
        }
        SpellKeys.drawRings(mc, s, e.getPartialTicks(), built);
        SpellKeys.drawTarget(mc, s, e.getPartialTicks(), built);
    }

    private static int rgbOf(Magic.Spell s) {
        int[] el = PowerHud.elements();
        int e1 = s.which >= 0 && s.which < 8 && el[s.which] >= 0 ? el[s.which] : el[0];
        return e1 >= 0 ? Magic.ELEMENT_RGB[e1] : 12624127;
    }

    private static void drawRings(Minecraft mc, Magic.Spell s, float pt, int built) {
        int rgb = SpellKeys.rgbOf(s);
        float cr = (float)(rgb >> 16 & 0xFF) / 255.0f;
        float cg = (float)(rgb >> 8 & 0xFF) / 255.0f;
        float cb = (float)(rgb & 0xFF) / 255.0f;
        double time = (float)mc.player.ticksExisted + pt;
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        double y = 0.08;
        int max = SpellKeys.maxRings();
        float prog = SpellKeys.ringProgress();
        for (int k = 0; k < max && k <= built; ++k) {
            boolean done = k < built;
            double r = 0.9 + (max > 6 ? 0.3 : 0.45) * (double)k;
            double spin = time * (k % 2 == 0 ? 0.05 : -0.04);
            double arc = done ? Math.PI * 2 : Math.PI * 2 * (double)prog;
            float a = done ? 0.75f : 0.4f;
            GL11.glLineWidth((float)(done ? 3.0f : 2.0f));
            b.begin(3, DefaultVertexFormats.POSITION_COLOR);
            int seg = 56;
            for (int i = 0; i <= seg; ++i) {
                double ang = spin + arc * (double)i / (double)seg;
                b.pos(Math.cos(ang) * r, y + 0.01 * (double)k, Math.sin(ang) * r).color(cr, cg, cb, a).endVertex();
            }
            t.draw();
            if (!done) continue;
            GL11.glLineWidth((float)2.0f);
            b.begin(1, DefaultVertexFormats.POSITION_COLOR);
            int ticks = 6 + 2 * k;
            for (int i = 0; i < ticks; ++i) {
                double ang = spin + Math.PI * 2 * (double)i / (double)ticks;
                b.pos(Math.cos(ang) * (r - 0.12), y + 0.01 * (double)k, Math.sin(ang) * (r - 0.12)).color(cr, cg, cb, 0.6f).endVertex();
                b.pos(Math.cos(ang) * (r + 0.12), y + 0.01 * (double)k, Math.sin(ang) * (r + 0.12)).color(cr, cg, cb, 0.6f).endVertex();
            }
            t.draw();
        }
        GL11.glLineWidth((float)1.0f);
        GlStateManager.resetColor();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void drawTarget(Minecraft mc, Magic.Spell s, float pt, int built) {
        double a;
        int k;
        double r;
        double range;
        switch (s.shape) {
            case 1: {
                range = 8.0;
                r = 2.5;
                break;
            }
            case 5: {
                range = 8.0;
                r = 3.0;
                break;
            }
            case 7: {
                range = 14.0;
                r = 2.5;
                break;
            }
            case 8: {
                range = 20.0;
                r = 3.0;
                break;
            }
            case 10: {
                range = 8.0;
                r = 2.5;
                break;
            }
            default: {
                return;
            }
        }
        r *= (1.0 + 0.12 * (double)s.sz) * (1.0 + 0.1 * (double)built);
        Vec3d at = SkillShapes.aim(mc.player, range);
        double gy = SkillShapes.ground(mc.world, at.x, at.y + 0.5, at.z) + 0.06;
        double cx = mc.player.lastTickPosX + (mc.player.posX - mc.player.lastTickPosX) * (double)pt;
        double cy = mc.player.lastTickPosY + (mc.player.posY - mc.player.lastTickPosY) * (double)pt;
        double cz = mc.player.lastTickPosZ + (mc.player.posZ - mc.player.lastTickPosZ) * (double)pt;
        int rgb = SpellKeys.rgbOf(s);
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        GL11.glLineWidth((float)2.5f);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        float cr = (float)(rgb >> 16 & 0xFF) / 255.0f;
        float cg = (float)(rgb >> 8 & 0xFF) / 255.0f;
        float cb = (float)(rgb & 0xFF) / 255.0f;
        float pulse = 0.55f + 0.35f * SpellKeys.charge();
        double rr = r * (0.85 + 0.15 * (double)SpellKeys.charge());
        b.begin(2, DefaultVertexFormats.POSITION_COLOR);
        for (k = 0; k < 48; ++k) {
            a = (double)k * Math.PI * 2.0 / 48.0;
            b.pos(at.x + Math.cos(a) * rr - cx, gy - cy, at.z + Math.sin(a) * rr - cz).color(cr, cg, cb, pulse).endVertex();
        }
        t.draw();
        b.begin(6, DefaultVertexFormats.POSITION_COLOR);
        b.pos(at.x - cx, gy - cy, at.z - cz).color(cr, cg, cb, 0.18f).endVertex();
        for (k = 0; k <= 48; ++k) {
            a = (double)k * Math.PI * 2.0 / 48.0;
            b.pos(at.x + Math.cos(a) * rr - cx, gy - cy, at.z + Math.sin(a) * rr - cz).color(cr, cg, cb, 0.05f).endVertex();
        }
        t.draw();
        GL11.glLineWidth((float)1.0f);
        GlStateManager.resetColor();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    static {
        lastCast = -1000L;
        vDownTick = -1L;
        chargeSlot = -1;
        activeSlot = 0;
    }
}

