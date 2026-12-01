package com.imba.undyingarcana;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Client controls & visual feedback for Active Combat (v0.3.0):
 * - Parry / Guard key (default Left Alt, rebindable in Controls)
 * - Double-tap W / S / A / D Dodge Dash (260 ms window, no extra key needed)
 * - Subtle crosshair & screen-edge cues for Perfect Parry window, Active Guard, and Riposte ready
 */
@SideOnly(Side.CLIENT)
public class CombatClient {
    private static KeyBinding parryKey;
    private static boolean parryDown;
    private static final boolean[] MOVE_DOWN = new boolean[4];
    private static final long[] LAST_TAP = new long[4];
    private static long lastDodgeMs;

    public static void registerKey() {
        parryKey = new KeyBinding("key.undyingarcana.parry", KeyConflictContext.IN_GAME, Keyboard.KEY_LMENU, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(parryKey);
    }

    public static String parryLabel() {
        if (parryKey == null) {
            return "LAlt";
        }
        String n = parryKey.getDisplayName();
        return "LMENU".equalsIgnoreCase(n) ? "LAlt" : n;
    }

    private static boolean down(int code) {
        if (code == 0) {
            return false;
        }
        if (code < 0) {
            int b = code + 100;
            return b >= 0 && b < Mouse.getButtonCount() && Mouse.isButtonDown(b);
        }
        return code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            parryDown = false;
            for (int i = 0; i < 4; i++) {
                MOVE_DOWN[i] = false;
                LAST_TAP[i] = 0;
            }
            return;
        }
        boolean active = mc.player != null && mc.currentScreen == null && mc.inGameHasFocus
                && !mc.player.isDead && !mc.player.isSpectator();

        // 1) Active Parry / Guard hold key
        boolean wantParry = active && parryKey != null && down(parryKey.getKeyCode());
        if (wantParry != parryDown) {
            parryDown = wantParry;
            if (mc.player != null && mc.getConnection() != null) {
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(20, wantParry ? 1 : 0, ""));
            }
        }
        if (parryKey != null) {
            while (parryKey.isPressed()) {
                // drain
            }
        }

        // 2) Double-tap W / S / A / D Dodge Dash
        if (!active || mc.player.capabilities.isFlying || mc.player.isRiding()) {
            for (int i = 0; i < 4; i++) {
                MOVE_DOWN[i] = false;
            }
            return;
        }
        SkillNet.MsgPower d = PowerHud.data;
        if (d == null || !d.on) {
            return;
        }
        KeyBinding[] binds = {
                mc.gameSettings.keyBindForward,
                mc.gameSettings.keyBindBack,
                mc.gameSettings.keyBindLeft,
                mc.gameSettings.keyBindRight
        };
        long now = System.currentTimeMillis();
        for (int i = 0; i < 4; i++) {
            boolean isDown = down(binds[i].getKeyCode());
            if (isDown && !MOVE_DOWN[i]) {
                if (now - LAST_TAP[i] <= 260 && now - lastDodgeMs >= 300 && d.dodgeCd <= 0
                        && (d.stamina >= CombatActive.DODGE_COST || mc.player.capabilities.isCreativeMode)) {
                    LAST_TAP[i] = 0;
                    lastDodgeMs = now;
                    if (mc.getConnection() != null) {
                        SkillNet.NET.sendToServer(new SkillNet.MsgAct(21, i, ""));
                    }
                } else {
                    LAST_TAP[i] = now;
                }
            }
            MOVE_DOWN[i] = isDown;
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || DebugToggles.noHud) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        SkillNet.MsgPower d = PowerHud.data;
        if (mc.player == null || d == null || !d.on || mc.player.isSpectator() || mc.gameSettings.hideGUI) {
            return;
        }
        int flags = d.combatFlags;
        if (flags == 0) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        int w = sr.getScaledWidth(), h = sr.getScaledHeight();
        GlStateManager.enableBlend();
        // Crisp golden edge glint during the 0.35s Perfect Parry window; steel edge while Guarding
        if ((flags & 2) != 0) {
            int col = 0x55FFD85A;
            Gui.drawRect(0, 0, w, 3, col);
            Gui.drawRect(0, h - 3, w, h, col);
            Gui.drawRect(0, 0, 3, h, col);
            Gui.drawRect(w - 3, 0, w, h, col);
        } else if ((flags & 1) != 0) {
            int col = 0x3890B4D8;
            Gui.drawRect(0, h - 2, w, h, col);
            String g = "\u00a77[ GUARD ]";
            mc.fontRenderer.drawStringWithShadow(g, (w - mc.fontRenderer.getStringWidth(g)) / 2.0F, h / 2.0F + 26, 0xD0E4FF);
        }
        // Riposte ready cue right below the crosshair
        if ((flags & 4) != 0) {
            String r = "\u00a76\u2726 RIPOSTE";
            mc.fontRenderer.drawStringWithShadow(r, (w - mc.fontRenderer.getStringWidth(r)) / 2.0F, h / 2.0F + 14, 0xFFD85A);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
    }
}
