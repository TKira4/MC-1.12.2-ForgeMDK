/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Keyboard
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillHud;
import com.imba.undyingarcana.SkillNet;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.InventoryEffectRenderer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHandSide;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class RelicClient {
    public static KeyBinding[] keys = new KeyBinding[2];
    private static boolean shown = true;
    private static final int TAB_ID = 7701;
    private static final int PX = -69;
    private static final int PY = 4;
    private static final int PW = 66;
    private static final int PH = 128;
    private static int[] cd = new int[2];
    private static int[] total = new int[]{1, 1};
    private static long cdAt;
    private static boolean stepped;
    private static final Object[][] MOVE;
    private static final String[] FLAG;
    private static boolean remapped;

    public static void init() {
        RelicClient.keys[0] = new KeyBinding("key.undyingarcana.relic1", KeyConflictContext.IN_GAME, KeyModifier.NONE, 19, "key.categories.undyingarcana");
        RelicClient.keys[1] = new KeyBinding("key.undyingarcana.relic2", KeyConflictContext.IN_GAME, KeyModifier.NONE, 48, "key.categories.undyingarcana");
        for (KeyBinding k : keys) {
            ClientRegistry.registerKeyBinding(k);
        }
        Minecraft.getMinecraft().getItemColors().registerItemColorHandler((s, tint) -> tint == 1 ? Martial.RGB[Martial.manualStyle(s)] : -1, new Item[]{Martial.MANUAL});
    }

    public static boolean slotsShown() {
        return shown && RelicClient.on() && Minecraft.getMinecraft().currentScreen instanceof GuiInventory;
    }

    static boolean on() {
        SkillNet.MsgPower d = PowerHud.data;
        return d == null || d.on;
    }

    public static void receive(SkillNet.MsgPower m) {
        Relics.clientMask = m.relicMask;
        cd = (int[])m.relicCd.clone();
        total = (int[])m.relicTotal.clone();
        cdAt = System.currentTimeMillis();
    }

    @SubscribeEvent
    public void onInit(GuiScreenEvent.InitGuiEvent.Post e) {
        if (e.getGui() instanceof GuiInventory && RelicClient.on()) {
            GuiContainer g = (GuiContainer)e.getGui();
            e.getButtonList().add(new TabButton(7701, g.getGuiLeft() + -69, g.getGuiTop() + 4 - 23));
        }
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Pre e) {
        if (e.getGui() instanceof GuiInventory && e.getButton().id == 7701) {
            shown = !shown;
            GuiScreen gui = e.getGui();
            gui.setWorldAndResolution(Minecraft.getMinecraft(), gui.width, gui.height);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPotionShift(GuiScreenEvent.PotionShiftEvent e) {
        if (shown && e.getGui() instanceof GuiInventory && RelicClient.on()) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onDrawPre(GuiScreenEvent.DrawScreenEvent.Pre e) {
        if (shown && e.getGui() instanceof GuiInventory && RelicClient.on()) {
            try {
                ObfuscationReflectionHelper.setPrivateValue(InventoryEffectRenderer.class, (InventoryEffectRenderer)e.getGui(), Boolean.valueOf(false), "hasActivePotionEffects", "hasActivePotionEffects");
            }
            catch (RuntimeException runtimeException) {
                // empty catch block
            }
        }
    }

    @SubscribeEvent
    public void onBackground(GuiScreenEvent.BackgroundDrawnEvent e) {
        if (!RelicClient.slotsShown()) {
            return;
        }
        GuiContainer g = (GuiContainer)e.getGui();
        int x = g.getGuiLeft() + -69;
        int y = g.getGuiTop() + 4;
        RelicClient.panel(x, y, 66, 128);
        Minecraft.getMinecraft().fontRenderer.drawString("Relics", x + 7, y + 5, 0x404040);
        for (int i = 0; i < 18; ++i) {
            int sx = x + 6 + i % 3 * 18;
            int sy = y + 14 + i / 3 * 18;
            boolean open = (Relics.clientMask & 1 << i) != 0;
            RelicClient.slotFrame(sx, sy, open ? -7631989 : -9541020);
        }
        for (int k = 0; k < 2; ++k) {
            int i = k == 0 ? 15 : 16;
            int sx = x + 6 + i % 3 * 18;
            int sy = y + 14 + i / 3 * 18;
            String key = RelicClient.keyName(k);
            GlStateManager.pushMatrix();
            GlStateManager.translate((float)((float)(sx + 17) - (float)Minecraft.getMinecraft().fontRenderer.getStringWidth(key) * 0.5f), (float)(sy + 12), (float)300.0f);
            GlStateManager.scale((float)0.5f, (float)0.5f, (float)1.0f);
            Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(key, 0.0f, 0.0f, 0xFFFF55);
            GlStateManager.popMatrix();
        }
    }

    @SubscribeEvent
    public void onDrawPost(GuiScreenEvent.DrawScreenEvent.Post e) {
        if (!RelicClient.slotsShown()) {
            return;
        }
        GuiContainer g = (GuiContainer)e.getGui();
        Slot s = g.getSlotUnderMouse();
        if (s instanceof Relics.RelicSlot && !s.getHasStack() && Minecraft.getMinecraft().player.inventory.getItemStack().isEmpty()) {
            Relics.RelicSlot r = (Relics.RelicSlot)s;
            int kind = Relics.SLOT_KIND[r.index];
            String name = "\u00a7f" + Relics.KIND_NAME[kind] + (kind == 12 ? " \u00a7e[" + RelicClient.keyName(r.index == 15 ? 0 : 1) + "]" : "");
            String line = r.open() ? "\u00a77Empty - put a " + Relics.KIND_NAME[kind].toLowerCase() + " here" : "\u00a7cLocked \u00a77- opens at level " + Relics.SLOT_LEVEL[r.index];
            g.drawHoveringText(Arrays.asList(name, line), e.getMouseX(), e.getMouseY());
        } else if (e.getGui() instanceof GuiInventory && RelicClient.on()) {
            int tx = g.getGuiLeft() + -69;
            int ty = g.getGuiTop() + 4 - 23;
            if (e.getMouseX() >= tx && e.getMouseY() >= ty && e.getMouseX() < tx + 22 && e.getMouseY() < ty + 21) {
                g.drawHoveringText(Arrays.asList(shown ? "Hide relics" : "Show relics"), e.getMouseX(), e.getMouseY());
            }
        }
    }

    @SubscribeEvent
    public void onMouse(GuiScreenEvent.MouseInputEvent.Pre e) {
        if (!(e.getGui() instanceof GuiInventory && Mouse.getEventButtonState() && Mouse.getEventButton() == 0 && GuiScreen.isShiftKeyDown())) {
            return;
        }
        Slot s = ((GuiContainer)e.getGui()).getSlotUnderMouse();
        if (s != null && !(s instanceof Relics.RelicSlot) && s.slotNumber >= 9 && s.slotNumber < 46 && Relics.isRelic(s.getStack())) {
            SkillNet.NET.sendToServer(new SkillNet.MsgRelic(0, s.slotNumber));
            e.setCanceled(true);
        }
    }

    private static void panel(int x, int y, int w, int h) {
        Gui.drawRect((int)(x - 1), (int)(y - 1), (int)(x + w + 1), (int)(y + h + 1), (int)-16777216);
        Gui.drawRect((int)x, (int)y, (int)(x + w), (int)(y + h), (int)-3750202);
        Gui.drawRect((int)x, (int)y, (int)(x + w - 1), (int)(y + 1), (int)-1);
        Gui.drawRect((int)x, (int)y, (int)(x + 1), (int)(y + h - 1), (int)-1);
        Gui.drawRect((int)(x + 1), (int)(y + h - 1), (int)(x + w), (int)(y + h), (int)-11184811);
        Gui.drawRect((int)(x + w - 1), (int)(y + 1), (int)(x + w), (int)(y + h), (int)-11184811);
    }

    private static void slotFrame(int x, int y, int fill) {
        Gui.drawRect((int)x, (int)y, (int)(x + 18), (int)(y + 18), (int)fill);
        Gui.drawRect((int)x, (int)y, (int)(x + 17), (int)(y + 1), (int)-13158601);
        Gui.drawRect((int)x, (int)y, (int)(x + 1), (int)(y + 17), (int)-13158601);
        Gui.drawRect((int)(x + 1), (int)(y + 17), (int)(x + 18), (int)(y + 18), (int)-1);
        Gui.drawRect((int)(x + 17), (int)(y + 1), (int)(x + 18), (int)(y + 18), (int)-1);
    }

    static String keyName(int k) {
        return keys[k] == null ? (k == 0 ? "R" : "B") : keys[k].getDisplayName();
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null) {
            return;
        }
        for (int k = 0; k < 2; ++k) {
            while (keys[k] != null && keys[k].isPressed()) {
                SkillNet.NET.sendToServer(new SkillNet.MsgRelic(1, k));
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null) {
            return;
        }
        RelicClient.remapOnce(mc);
        boolean step = false;
        for (ItemStack s : Relics.equipped(mc.player)) {
            step |= Relics.defOf(s) == 21;
        }
        if (step) {
            mc.player.stepHeight = Math.max(mc.player.stepHeight, 1.0f);
            stepped = true;
        } else if (stepped) {
            mc.player.stepHeight = 0.6f;
            stepped = false;
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || DebugToggles.noHud) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.isSpectator() || mc.gameSettings.hideGUI) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        int w = sr.getScaledWidth();
        int h = sr.getScaledHeight();
        int x = w / 2 + 91 + 6;
        if (mc.player.getPrimaryHand() == EnumHandSide.LEFT && !mc.player.getHeldItemOffhand().isEmpty()) {
            x += 29;
        }
        if (mc.gameSettings.attackIndicator == 2) {
            x += 24;
        }
        x += 79;
        SkillCatalog.Info held = SkillCatalog.identify(mc.player.getHeldItemMainhand());
        if (held != null && held.isGun()) {
            x += 38;
        }
        int y = h - 22;
        FontRenderer fr = mc.fontRenderer;
        long elapsed = (System.currentTimeMillis() - cdAt) / 50L;
        Relics.Inv v = Relics.inv(mc.player);
        for (int k = 0; k < 2; ++k) {
            ItemStack s = v.getStackInSlot(k == 0 ? 15 : 16);
            if (s.isEmpty()) continue;
            Gui.drawRect((int)x, (int)y, (int)(x + 22), (int)(y + 22), (int)-1341519344);
            int border = -7709992;
            Gui.drawRect((int)x, (int)y, (int)(x + 22), (int)(y + 1), (int)border);
            Gui.drawRect((int)x, (int)(y + 21), (int)(x + 22), (int)(y + 22), (int)border);
            Gui.drawRect((int)x, (int)y, (int)(x + 1), (int)(y + 22), (int)border);
            Gui.drawRect((int)(x + 21), (int)y, (int)(x + 22), (int)(y + 22), (int)border);
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(s, x + 3, y + 3);
            RenderHelper.disableStandardItemLighting();
            long left = Math.max(0L, (long)cd[k] - elapsed);
            if (left > 0L) {
                GlStateManager.disableDepth();
                SkillHud.pie(x + 3, y + 3, 16, (float)left / (float)Math.max(1, total[k]));
                String t = String.valueOf(left / 20L + 1L);
                fr.drawStringWithShadow(t, (float)(x + 11) - (float)fr.getStringWidth(t) / 2.0f + 1.0f, y + 7, 0xFFFFFF);
                GlStateManager.enableDepth();
            }
            String key = RelicClient.keyName(k);
            fr.drawStringWithShadow(key, (float)(x + 11) - (float)fr.getStringWidth(key) / 2.0f + 1.0f, y - 10, 14203135);
            x += 25;
        }
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private static void remapOnce(Minecraft mc) {
        if (remapped) {
            return;
        }
        remapped = true;
        boolean changed = false;
        for (int round = 1; round < FLAG.length; ++round) {
            File flag = new File(mc.mcDataDir, FLAG[round]);
            if (flag.exists()) continue;
            StringBuilder log = new StringBuilder("Undying Arcana moved these keys once:\n");
            for (KeyBinding k : mc.gameSettings.keyBindings) {
                for (Object[] m : MOVE) {
                    if ((Integer)m[3] != round || !k.getKeyDescription().equals(m[0]) || k.getKeyCode() != ((Integer)m[1]).intValue() || k.getKeyModifier() != KeyModifier.NONE) continue;
                    k.setKeyModifierAndCode(KeyModifier.NONE, (Integer)m[2]);
                    log.append(m[0]).append(" -> ").append((Integer)m[2] == 0 ? "none" : Keyboard.getKeyName((int)((Integer)m[2]))).append('\n');
                    changed = true;
                }
            }
            try {
                flag.getParentFile().mkdirs();
                Files.write(flag.toPath(), log.toString().getBytes(StandardCharsets.UTF_8), new OpenOption[0]);
                continue;
            }
            catch (IOException iOException) {
                // empty catch block
            }
        }
        if (changed) {
            KeyBinding.resetKeyBindingArrayAndHash();
            mc.gameSettings.saveOptions();
        }
    }

    static {
        MOVE = new Object[][]{{"key.journeymap.toggle_waypoints", 44, 0, 1}, {"key.toolbelt.open", 19, 21, 1}, {"key.toolbelt.slot", 47, 0, 1}, {"key.mod_lavacow.special", 34, 49, 1}, {"keybind.baublesinventory", 48, 0, 2}};
        FLAG = new String[]{"", "config/undyingarcana_keys.txt", "config/undyingarcana_keys2.txt"};
    }

    private static class TabButton
    extends GuiButton {
        TabButton(int id, int x, int y) {
            super(id, x, y, 22, 21, "");
        }

        public void drawButton(Minecraft mc, int mx, int my, float pt) {
            if (!this.visible) {
                return;
            }
            this.hovered = mx >= this.x && my >= this.y && mx < this.x + this.width && my < this.y + this.height;
            RelicClient.panel(this.x, this.y, this.width, this.height);
            if (this.hovered) {
                Gui.drawRect((int)(this.x + 1), (int)(this.y + 1), (int)(this.x + this.width - 1), (int)(this.y + this.height - 1), (int)0x40FFFFFF);
            }
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            TextureAtlasSprite sp = mc.getTextureMapBlocks().getAtlasSprite("undyingarcana:gui/relic_slot/relic");
            GlStateManager.enableBlend();
            GlStateManager.color((float)(shown ? 0.45f : 0.35f), (float)(shown ? 0.3f : 0.33f), (float)(shown ? 0.8f : 0.33f), (float)1.0f);
            this.drawTexturedModalRect(this.x + 3, this.y + 3, sp, 16, 16);
            GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        }
    }
}

