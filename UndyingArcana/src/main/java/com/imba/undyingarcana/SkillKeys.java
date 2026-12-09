/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Keyboard
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.SkillNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

@SideOnly(value=Side.CLIENT)
public class SkillKeys {
    public static final KeyBinding[] KEYS = new KeyBinding[3];
    private static final boolean[] DOWN = new boolean[3];
    private static boolean latch;

    public static void register() {
        SkillKeys.KEYS[0] = new KeyBinding("key.undyingarcana.skill_quick", KeyConflictContext.IN_GAME, KeyModifier.NONE, 44, "key.categories.undyingarcana");
        SkillKeys.KEYS[1] = new KeyBinding("key.undyingarcana.skill_heavy", KeyConflictContext.IN_GAME, KeyModifier.NONE, 45, "key.categories.undyingarcana");
        SkillKeys.KEYS[2] = new KeyBinding("key.undyingarcana.skill_art", KeyConflictContext.IN_GAME, KeyModifier.NONE, 46, "key.categories.undyingarcana");
        for (KeyBinding k : KEYS) {
            ClientRegistry.registerKeyBinding(k);
        }
    }

    private static boolean modifierHeld(KeyModifier m) {
        boolean shift = GuiScreen.isShiftKeyDown();
        boolean ctrl = GuiScreen.isCtrlKeyDown();
        boolean alt = GuiScreen.isAltKeyDown();
        switch (m) {
            case SHIFT: {
                return shift;
            }
            case CONTROL: {
                return ctrl;
            }
            case ALT: {
                return alt;
            }
        }
        return true;
    }

    private static boolean physicallyDown(int code) {
        if (code == 0) {
            return false;
        }
        if (code < 0) {
            int b = code + 100;
            return b >= 0 && b < Mouse.getButtonCount() && Mouse.isButtonDown((int)b);
        }
        return code < 256 && Keyboard.isKeyDown((int)code);
    }

    public static String label(int slot) {
        String key;
        KeyBinding k = KEYS[slot];
        if (k == null) {
            return "?";
        }
        int code = k.getKeyCode();
        String string = key = code < 0 ? "M" + (code + 101) : Keyboard.getKeyName((int)code);
        if (key == null) {
            key = "?";
        }
        if (key.length() > 3) {
            key = key.substring(0, 3);
        }
        switch (k.getKeyModifier()) {
            case SHIFT: {
                return "S+" + key;
            }
            case CONTROL: {
                return "C+" + key;
            }
            case ALT: {
                return "A+" + key;
            }
        }
        return key;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        boolean focus = mc.player != null && mc.currentScreen == null && mc.inGameHasFocus;
        int active = -1;
        if (focus) {
            for (int i = 2; i >= 0; --i) {
                KeyBinding k = KEYS[i];
                if (k == null || !SkillKeys.physicallyDown(k.getKeyCode()) || !SkillKeys.modifierHeld(k.getKeyModifier())) continue;
                if (i == 1 && k.getKeyModifier() == net.minecraftforge.client.settings.KeyModifier.NONE && net.minecraft.client.gui.GuiScreen.isShiftKeyDown()) {
                    // Shift + Heavy switches stance (CombatClient): never also charge the Heavy skill
                    latch = true;
                    continue;
                }
                active = i;
                break;
            }
        }
        boolean anyPhysical = false;
        for (KeyBinding k : KEYS) {
            if (k == null || !SkillKeys.physicallyDown(k.getKeyCode())) continue;
            anyPhysical = true;
        }
        if (!anyPhysical) {
            latch = false;
        }
        if ((DOWN[1] && active != 1 || DOWN[2] && active != 2) && anyPhysical) {
            latch = true;
        }
        if (latch) {
            active = -1;
        }
        for (int i = 0; i < 3; ++i) {
            boolean now;
            boolean bl = now = i == active;
            if (now != DOWN[i]) {
                SkillKeys.DOWN[i] = now;
                if (mc.player != null && mc.getConnection() != null) {
                    SkillNet.NET.sendToServer(new SkillNet.MsgKey(i, now));
                }
            }
            if (KEYS[i] == null) continue;
            while (KEYS[i].isPressed()) {
            }
        }
    }
}

