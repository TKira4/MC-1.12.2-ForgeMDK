/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Keyboard
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.LockOnClient;
import com.imba.undyingarcana.ParryAnim;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.SkillKeys;
import com.imba.undyingarcana.SkillNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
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
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

@SideOnly(value=Side.CLIENT)
public class CombatClient {
    private static KeyBinding parryKey;
    private static boolean parryDown;
    private static boolean stanceDown;
    private static boolean execDown;
    private static final boolean[] MOVE_DOWN;
    private static final long[] LAST_TAP;
    private static long lastDodgeMs;

    public static void registerKey() {
        parryKey = new KeyBinding("key.undyingarcana.parry", KeyConflictContext.IN_GAME, 56, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(parryKey);
    }

    public static boolean parryHeld() {
        return parryDown;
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
            return b >= 0 && b < Mouse.getButtonCount() && Mouse.isButtonDown((int)b);
        }
        return code < 256 && Keyboard.isKeyDown((int)code);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        boolean wantExec;
        boolean wantStance;
        boolean wantParry;
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            parryDown = false;
            for (int i = 0; i < 4; ++i) {
                CombatClient.MOVE_DOWN[i] = false;
                CombatClient.LAST_TAP[i] = 0L;
            }
            return;
        }
        boolean active = mc.player != null && mc.currentScreen == null && mc.inGameHasFocus && !mc.player.isDead && !mc.player.isSpectator();
        boolean bl = wantParry = active && parryKey != null && CombatClient.down(parryKey.getKeyCode());
        if (wantParry != parryDown) {
            parryDown = wantParry;
            ParryAnim.localGuard(wantParry);
            if (mc.player != null && mc.getConnection() != null) {
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(20, wantParry ? 1 : 0, ""));
            }
        }
        if (parryKey != null) {
            while (parryKey.isPressed()) {
            }
        }
        boolean bl2 = wantStance = active && SkillKeys.KEYS[1] != null && GuiScreen.isShiftKeyDown() && CombatClient.down(SkillKeys.KEYS[1].getKeyCode());
        if (wantStance && !stanceDown && mc.getConnection() != null) {
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(23, 0, ""));
            while (SkillKeys.KEYS[1].isPressed()) {
            }
        }
        stanceDown = wantStance;
        boolean bl3 = wantExec = active && parryDown && Mouse.isButtonDown((int)0);
        if (wantExec && !execDown && mc.getConnection() != null) {
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(22, LockOnClient.lockedId(), ""));
        }
        execDown = wantExec;
        if (!active || mc.player.capabilities.isFlying || mc.player.isRiding()) {
            for (int i = 0; i < 4; ++i) {
                CombatClient.MOVE_DOWN[i] = false;
            }
            return;
        }
        SkillNet.MsgPower d = PowerHud.data;
        if (d == null || !d.on) {
            return;
        }
        KeyBinding[] binds = new KeyBinding[]{mc.gameSettings.keyBindForward, mc.gameSettings.keyBindBack, mc.gameSettings.keyBindLeft, mc.gameSettings.keyBindRight};
        long now = System.currentTimeMillis();
        for (int i = 0; i < 4; ++i) {
            boolean isDown = CombatClient.down(binds[i].getKeyCode());
            if (isDown && !MOVE_DOWN[i]) {
                if (now - LAST_TAP[i] <= 260L && now - lastDodgeMs >= 300L && d.dodgeCd <= 0 && ((float)d.stamina >= 18.0f || mc.player.capabilities.isCreativeMode)) {
                    CombatClient.LAST_TAP[i] = 0L;
                    lastDodgeMs = now;
                    if (mc.getConnection() != null) {
                        SkillNet.NET.sendToServer(new SkillNet.MsgAct(21, i, ""));
                    }
                } else {
                    CombatClient.LAST_TAP[i] = now;
                }
            }
            CombatClient.MOVE_DOWN[i] = isDown;
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        int col;
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || DebugToggles.noHud) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        SkillNet.MsgPower d = PowerHud.data;
        if (mc.player == null || d == null || !d.on || mc.player.isSpectator() || mc.gameSettings.hideGUI) {
            return;
        }
        byte flags = d.combatFlags;
        if (flags == 0 && d.meleeCombo == 0 && d.stance == 0) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        int w = sr.getScaledWidth();
        int h = sr.getScaledHeight();
        GlStateManager.enableBlend();
        if (d.meleeCombo > 0) {
            int cx = w / 2;
            int cy = h / 2 + 10;
            for (int i = 0; i < 3; ++i) {
                boolean lit;
                boolean bl = lit = i < d.meleeCombo;
                int col2 = lit ? (d.meleeCombo >= 3 ? -39356 : -10150) : 0x70555555;
                int dx = cx - 9 + i * 7;
                Gui.drawRect((int)dx, (int)cy, (int)(dx + 4), (int)(cy + 4), (int)col2);
            }
        }
        if (d.stance == 1) {
            String st = "\u00a76[BREAKER]";
            mc.fontRenderer.drawStringWithShadow(st, (float)(w - mc.fontRenderer.getStringWidth(st)) / 2.0f, h - 54, 0xFFBB55);
        }
        if ((flags & 2) != 0) {
            col = 1442830426;
            Gui.drawRect((int)0, (int)0, (int)w, (int)3, (int)col);
            Gui.drawRect((int)0, (int)(h - 3), (int)w, (int)h, (int)col);
            Gui.drawRect((int)0, (int)0, (int)3, (int)h, (int)col);
            Gui.drawRect((int)(w - 3), (int)0, (int)w, (int)h, (int)col);
        } else if ((flags & 1) != 0) {
            col = 949007576;
            Gui.drawRect((int)0, (int)(h - 2), (int)w, (int)h, (int)col);
            String g = "\u00a77[ GUARD ]";
            mc.fontRenderer.drawStringWithShadow(g, (float)(w - mc.fontRenderer.getStringWidth(g)) / 2.0f, (float)h / 2.0f + 26.0f, 13690111);
        }
        if ((flags & 4) != 0) {
            String r = "\u00a76\u2726 RIPOSTE";
            mc.fontRenderer.drawStringWithShadow(r, (float)(w - mc.fontRenderer.getStringWidth(r)) / 2.0f, (float)h / 2.0f + 14.0f, 16767066);
        }
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    static {
        MOVE_DOWN = new boolean[4];
        LAST_TAP = new long[4];
    }
}

