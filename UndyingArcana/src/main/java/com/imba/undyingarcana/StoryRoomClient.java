package com.imba.undyingarcana;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * What the Room of Ten Candles looks like to this player: the vault of the ritual, lit by the breaths they took themselves.
 * Somebody beside them sees the same walls with other candles burning. Also what can be done there: a candle that burns
 * gives back its memory, Nell tells an old scene again, the door leads out.
 */
@SideOnly(Side.CLIENT)
public final class StoryRoomClient {
    static final int NOTHING = -1, DOOR = 10, NELL = 11, STAR = 12;
    private static final String K = StoryClient.K + "room.";

    /** Stands for the whole room in the list of things that are drawn every frame, between the creatures and the sparks. */
    public static final class Shell extends TileEntity {
        /** Not the endless box: looking straight ahead that one counts as out of sight, and the walls were gone. */
        private static final AxisAlignedBB ALL = new AxisAlignedBB(-64.0, 0.0, -64.0, 64.0, 128.0, 64.0);

        @Override
        public AxisAlignedBB getRenderBoundingBox() {
            return ALL;
        }

        @Override
        public double getMaxRenderDistanceSquared() {
            return 1.0e6;
        }
    }

    private static final class ShellRenderer extends TileEntitySpecialRenderer<Shell> {
        @Override
        public void render(Shell te, double x, double y, double z, float pt, int stage, float alpha) {
            if (hidden()) {
                return;
            }
            boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
            GlStateManager.disableFog();
            set().draw(new Vec3d(x + 0.5, y, z + 0.5), 0.0f);
            Minecraft.getMinecraft().entityRenderer.enableLightmap();
            RenderHelper.enableStandardItemLighting();
            if (fog) {
                GlStateManager.enableFog();
            }
        }

        @Override
        public boolean isGlobalRenderer(Shell te) {
            return true;
        }
    }

    private static final IRenderHandler SKY = new IRenderHandler() {
        @Override
        public void render(float pt, WorldClient world, Minecraft mc) {
            if (hidden()) {
                return;
            }
            Vec3d cam = mc.getRenderViewEntity() == null ? Vec3d.ZERO : new Vec3d(0.0, mc.getRenderViewEntity().getEyeHeight(), 0.0);
            boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
            GlStateManager.disableFog();
            set().sky(cam, 0.0f, seconds());
            if (fog) {
                GlStateManager.enableFog();
            }
        }
    };

    private static StorySet set;
    private static int shown;
    private static Shell shell;
    /** Since when this player is in the room, in ms, or 0. */
    private static long since;
    private static int aim = NOTHING, note, noteAt;

    public StoryRoomClient() {
        ClientRegistry.bindTileEntitySpecialRenderer(Shell.class, new ShellRenderer());
    }

    static boolean here() {
        return StoryRoom.is(Minecraft.getMinecraft().world);
    }

    static int aim() {
        return aim;
    }

    /** A scene or a memory is drawn instead. */
    private static boolean hidden() {
        return !here() || StoryStage.active() && StoryStage.place != null;
    }

    private static float seconds() {
        return (System.nanoTime() / 1000000L % 10000000L) / 1000.0f;
    }

    private static StorySet set() {
        boolean gone = StoryClient.seen(Story.DAWN);
        int b = StoryClient.state.breaths | (gone ? 1024 : 0) | (lampWaits() ? 2048 : 0) | (StoryClient.state.debt == Story.GOLD ? 4096 : 0) | (star() ? 8192 : 0);
        if (set == null || shown != b) {
            free();
            set = StoryPlaces.room(b & 1023, gone, lampWaits(), StoryClient.state.debt == Story.GOLD, star());
            shown = b;
        }
        return set;
    }

    private static void free() {
        if (set != null) {
            set.free();
            set = null;
        }
    }

    /** After the last scene her lantern stands on the empty chair, for whoever does not carry it. */
    private static boolean lampWaits() {
        return StoryClient.seen(Story.DAWN) && !Story.hasLantern(Minecraft.getMinecraft().player);
    }

    /** The lender has no candle: whoever beat it finds a star on the bier. */
    static boolean star() {
        return GuiBestiary.kills(Story.LENDER) > 0;
    }

    static boolean burns(int i) {
        return (StoryClient.state.breaths & 1 << i) != 0;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        if (mc.world == null || mc.player == null || !here()) {
            if (since != 0L) {
                since = 0L;
                aim = NOTHING;
                shell = null;
                free();
            }
            return;
        }
        if (since == 0L) {
            since = System.currentTimeMillis();
            noteAt = mc.player.ticksExisted + 160;
            note = 0;
        }
        if (mc.world.provider.getSkyRenderer() != SKY) {
            mc.world.provider.setSkyRenderer(SKY);
        }
        if (shell == null || shell.getWorld() != mc.world) {
            shell = new Shell();
            shell.setWorld(mc.world);
            shell.setPos(new BlockPos(0, StoryRoom.Y, 0));
        }
        // whatever reloads the chunks forgets it
        mc.renderGlobal.updateTileEntities(Collections.<TileEntity>emptyList(), Collections.<TileEntity>singletonList(shell));
        EntityNell n = StoryRoom.nell(mc.world);
        if (n != null) {
            // in her chair, but in a scene she turns to whom she tells it
            float yaw = StoryStage.with(n) ? StoryStage.yaw(mc.player.getPositionVector().subtract(n.getPositionVector())) : StoryRoom.CHAIR_YAW;
            n.rotationYaw = n.prevRotationYaw = n.renderYawOffset = n.prevRenderYawOffset = n.rotationYawHead = n.prevRotationYawHead = yaw;
        }
        aim = mc.currentScreen == null ? look(mc.player, n != null || lampWaits()) : NOTHING;
        if (!StoryStage.active()) {
            this.hum(mc, n);
        }
    }

    /** What stands in front of the player: a candle, the door, Nell, the star. */
    private static int look(Entity p, boolean nell) {
        int best = NOTHING;
        double near = 1.0;
        for (int i = 0; i <= STAR; ++i) {
            if (i == NELL && !nell || i == STAR && !star()) {
                continue;
            }
            Vec3d v = i == STAR ? StoryRoom.at(0.0, 0.0, 0.0) : i < DOOR ? StoryRoom.candle(i) : i == DOOR ? StoryRoom.at(0.0, 0.0, 8.5) : StoryRoom.at(StoryRoom.CHAIR[0], 0.0, StoryRoom.CHAIR[1]);
            double dx = v.x - p.posX, dz = v.z - p.posZ, d = Math.hypot(dx, dz) / (i == DOOR ? 2.1 : i == NELL ? 2.6 : 2.3);
            double off = Math.abs(MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - p.rotationYaw));
            if (d < near && off < 42.0) {
                near = d;
                best = i;
            }
        }
        return best;
    }

    /** Now and then she hums what she knows of the song, and stops where she no longer knows it. */
    private void hum(Minecraft mc, EntityNell n) {
        if (n == null || mc.player.ticksExisted < noteAt) {
            return;
        }
        if (note >= StoryStage.KNOWN) {
            note = 0;
            noteAt = mc.player.ticksExisted + 1400;
            return;
        }
        mc.world.playSound(n.posX, n.posY + 1.0, n.posZ, SoundEvents.BLOCK_NOTE_FLUTE, SoundCategory.RECORDS, 0.22f, StoryStage.pitch(StoryStage.TUNE[note][0]), false);
        noteAt = mc.player.ticksExisted + Math.round(StoryStage.TUNE[note][1] * StoryStage.BEAT * 20.0f);
        ++note;
    }

    /** The use button means what stands in front, not the block or thing in hand. */
    private static void use() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null && mc.currentScreen == null && here() && aim != NOTHING && mc.gameSettings.keyBindUseItem.isPressed()) {
            act(aim);
        }
    }

    static void act(int what) {
        Minecraft mc = Minecraft.getMinecraft();
        if (what == DOOR) {
            SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(Story.OP_LEAVE, "", 0));
        } else if (what == NELL) {
            EntityNell n = StoryRoom.nell(mc.world);
            SkillNet.MsgStory st = StoryClient.state;
            if (n == null) {
                if (lampWaits()) {
                    SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(Story.OP_LAMP, "", 0));
                }
            } else if (st.scene == Story.TEN && st.waiting && st.mode != Story.OFF) {
                // what she has waited to say comes before any old story
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(Story.OP_TALK, "", 0));
            } else {
                mc.displayGuiScreen(new GuiStoryTell(n));
            }
        } else if (what == STAR || what >= 0 && burns(what)) {
            StoryClient.rest = StoryRoom.at(0.0, 0.0, 0.0);
            mc.displayGuiScreen(new GuiStory(what == STAR ? StoryClient.memory(Story.LENDER) : Story.COUNT + what, 0, 0, null));
        }
    }

    @SubscribeEvent
    public void onMouse(InputEvent.MouseInputEvent e) {
        use();
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        use();
    }

    @SubscribeEvent
    public void onOutline(DrawBlockHighlightEvent e) {
        if (here()) {
            e.setCanceled(true);
        }
    }

    /** The glow around the flames. */
    @SubscribeEvent
    public void onWorldLast(RenderWorldLastEvent e) {
        if (hidden()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity v = mc.getRenderViewEntity();
        float pt = e.getPartialTicks(), t = seconds();
        Vec3d feet = new Vec3d(v.lastTickPosX + (v.posX - v.lastTickPosX) * pt, v.lastTickPosY + (v.posY - v.lastTickPosY) * pt, v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * pt);
        boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
        StoryStage.view();
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.disableFog();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        for (int i = 0; i < 10; ++i) {
            if (!burns(i)) {
                continue;
            }
            float f = 1.0f + 0.07f * MathHelper.sin(t * 9.0f + i * 2.0f) + 0.05f * MathHelper.sin(t * 23.0f + i);
            Vec3d at = StoryRoom.candle(i).addVector(0.0, 0.45, 0.0).subtract(feet);
            StoryStage.spot(at, 0.8f * f, StoryPlaces.CANDLE, 0.42f);
            StoryStage.spot(at, 0.1f * f, StoryStage.PALE, 0.95f);
            double a = Math.PI * 2.0 * (i + 1) / 10.0, r = i == 9 ? 8.3 : 7.35;
            StoryStage.spot(StoryRoom.at(Math.sin(a) * r, i == 9 ? 4.42 : 2.95, Math.cos(a) * r).subtract(feet), 0.95f, StoryVision.GLOW[i], 0.16f + 0.03f * MathHelper.sin(t * 1.3f + i));
        }
        if (lampWaits() && StoryClient.state.debt == Story.GOLD) {
            Vec3d at = StoryRoom.at(StoryRoom.CHAIR[0], 0.62, StoryRoom.CHAIR[1]).subtract(feet);
            StoryStage.spot(at, 1.1f + 0.05f * MathHelper.sin(t * 1.7f), 0xFFD060, 0.45f);
            StoryStage.spot(at, 0.2f, StoryStage.PALE, 0.5f);
        }
        if (star()) {
            Vec3d at = StoryRoom.at(StoryPlaces.STAR[0], StoryPlaces.STAR[1], StoryPlaces.STAR[2]).subtract(feet);
            float f = 1.0f + 0.12f * MathHelper.sin(t * 0.9f);
            StoryStage.spot(at, 0.75f * f, StoryVision.GLOW[10], 0.42f);
            StoryStage.spot(at, 0.16f * f, StoryStage.PALE, 0.7f);
        }
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (fog) {
            GlStateManager.enableFog();
        }
        GlStateManager.popMatrix();
    }

    private static String key(int what) {
        return what == DOOR ? "door" : what == NELL ? lampWaits() ? "lamp" : "nell" : what == STAR ? "star" : burns(what) ? "lit" : what == 9 ? "dark.10" : "dark";
    }

    /** Above: whose candle it is. Below: what the use button does, or what it still waits for. */
    static String[] words(int what) {
        BossBestiary.Entry b = what >= 0 && what < 10 && burns(what) ? BossBestiary.byId(Story.KEEPERS.get(what)) : null;
        String use = Minecraft.getMinecraft().gameSettings.keyBindUseItem.getDisplayName();
        return new String[]{b != null ? b.name : what == NELL && !lampWaits() ? "Nell" : I18n.format(K + key(what) + ".name", what + 1), I18n.format(K + key(what), use)};
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || since == 0L || StoryStage.active() || mc.gameSettings.hideGUI) {
            return;
        }
        int w = e.getResolution().getScaledWidth(), h = e.getResolution().getScaledHeight();
        float t = (System.currentTimeMillis() - since) / 1000.0f, dark = 1.0f - StoryPose.smooth((t - 0.2f) / 1.3f);
        if (dark > 0.02f) {
            Gui.drawRect(0, 0, w, h, Math.round(dark * 255.0f) << 24);
        }
        GlStateManager.enableBlend();
        float a = Math.min(1.0f, Math.min((t - 1.0f) / 0.9f, (6.0f - t) / 1.2f));
        if (a > 0.04f) {
            String s = I18n.format(K + "name");
            StoryClient.write(s, (w - StoryClient.width(s)) / 2.0f, h / 5.0f, Math.round(a * 255.0f) << 24 | 0xEAE2CE);
        }
        if (aim == NOTHING || t < 1.2f) {
            return;
        }
        String[] s = words(aim);
        List<String> rows = StoryClient.even(s[1], Math.min(260, w - 40));
        // under the crosshair, clear of the chat
        int y = h / 2 + 40, half = StoryClient.width(s[0]) / 2;
        for (String r : rows) {
            half = Math.max(half, StoryClient.width(r) / 2);
        }
        StoryClient.clear(w / 2 - half - 8, y - 16, w / 2 + half + 8, y + rows.size() * 11 + 1);
        Gui.drawRect(w / 2 - half - 8, y - 16, w / 2 + half + 8, y + rows.size() * 11 + 1, 0x90000000);
        GlStateManager.enableBlend();
        StoryClient.write(s[0], (w - StoryClient.width(s[0])) / 2.0f, y - 11, 0xFFE8B85C);
        for (int i = 0; i < rows.size(); ++i) {
            StoryClient.write(rows.get(i), (w - StoryClient.width(rows.get(i))) / 2.0f, y + 1 + i * 11, 0xFFE4DCCB);
        }
    }
}
