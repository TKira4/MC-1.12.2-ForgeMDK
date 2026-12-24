package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The story on the client: what is known of it, the subtitle for what a boss says, and Nell's looks. */
@SideOnly(Side.CLIENT)
public final class StoryClient {
    static final String K = "story.undyingarcana.";
    /** Each scene in order: L a line of Nell's, ? a choice of two answers with her reply to each, ~ a moment without words. */
    private static final String[] SCRIPT = {"LL?LLLLLLLL", "LLLLL?LL", "LL?LLL?L?L", "LLL?LL?LLL", "LL?LLL?LLL", "LL?LL?LL?L", "L?LLLL?L", "L?LLL~"};
    /** Endings of the lines written for something the player did, the most telling first, and the facts they stand for. */
    private static final String[] TOLD = {".wood", ".all", ".late", ".b", ".alt", ".many", ".some", ".asked", ".deaths", ".never"};
    private static final int[] FACT = {Story.WOOD, Story.ALL, Story.LATE, Story.BITES, Story.ALT, Story.MANY, Story.SOME, Story.ASKED, Story.DEATHS, Story.NEVER};
    /** Whose memory it is, as a scene, and where a boss went down for the first time: its memory waits there until the player comes near. */
    static int restScene;
    static Vec3d rest;
    private static int looting;
    private static long restUntil, pained;
    private static int restDim, hurt;
    private static boolean told;
    static SkillNet.MsgStory state = new SkillNet.MsgStory();
    private static String who = "", said = "";
    private static boolean spoken;
    /** What is said while something else is still on screen waits here. */
    private static final List<String> NEXT = new ArrayList<String>();
    private static long from;

    /** Scenes from {@link Story#COUNT} on are no talks but what the bosses remember, in the order of {@link Story#MEMORIES}. */
    static int memory(String boss) {
        return Story.COUNT + Story.MEMORIES.indexOf(boss);
    }

    static String script(int scene) {
        return scene < Story.COUNT ? SCRIPT[scene] : "LLLLL";
    }

    static int scenes() {
        return Story.COUNT + Story.MEMORIES.size();
    }

    private static String lines(int scene) {
        return K + (scene < Story.COUNT ? scene + "." : Story.MEMORIES.get(scene - Story.COUNT) + ".v");
    }

    static boolean seen(int scene) {
        return (state.seen & 1 << scene) != 0;
    }

    /** The key of a line, in the version that fits what the player did. */
    static String line(int scene, String part, int facts) {
        String k = lines(scene) + part;
        int first = (facts >> Story.FIRST & 15) - 1;
        if (first >= 0 && I18n.hasKey(k + "." + Story.KEEPERS.get(first))) {
            return k + "." + Story.KEEPERS.get(first);
        }
        for (int i = 0; i < TOLD.length; ++i) {
            if ((facts & FACT[i]) != 0 && I18n.hasKey(k + TOLD[i])) {
                return k + TOLD[i];
            }
        }
        return k;
    }

    /** Who says it: Nell, or in a memory whoever is named there. */
    static String speaker(int scene, String part) {
        String k = lines(scene) + part + ".who";
        return scene < Story.COUNT ? "Nell" : I18n.hasKey(k) ? I18n.format(k) : "";
    }

    /** Whether the language has letters the game's own font lacks. Those come from another font, so a whole line is set in that one. */
    private static boolean wide() {
        return I18n.format(K + "0.2").chars().anyMatch(c -> c > 255);
    }

    /** How much that font is enlarged; its dots stay whole at every GUI scale. */
    static float zoom() {
        int s = new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor();
        return wide() ? 2.0f * Math.max(1, Math.round(1.35f * s / 2.0f)) / s : 1.0f;
    }

    static List<String> wrap(String s, int width) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        boolean was = fr.getUnicodeFlag();
        fr.setUnicodeFlag(was || wide());
        List<String> r = fr.listFormattedStringToWidth(s, (int) (width / zoom()));
        fr.setUnicodeFlag(was);
        return r;
    }

    /** The same, with rows of about one length: no single word left alone below. */
    static List<String> even(String s, int width) {
        List<String> r = wrap(s, width);
        for (int w = width - 8; r.size() > 1 && w > width / 2; w -= 8) {
            List<String> n = wrap(s, w);
            if (n.size() > r.size()) {
                break;
            }
            r = n;
        }
        return r;
    }

    static int width(String s) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        boolean was = fr.getUnicodeFlag();
        fr.setUnicodeFlag(was || wide());
        int w = Math.round(fr.getStringWidth(s) * zoom());
        fr.setUnicodeFlag(was);
        return w;
    }

    static void write(String s, float x, float y, int color) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        boolean was = fr.getUnicodeFlag();
        float k = zoom();
        fr.setUnicodeFlag(was || wide());
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y - (k - 1.0f) * 4.0f, 0.0f);
        GlStateManager.scale(k, k, 1.0f);
        fr.drawStringWithShadow(s, 0.0f, 0.0f, color);
        GlStateManager.popMatrix();
        fr.setUnicodeFlag(was);
    }

    static boolean rests() {
        return rest != null && !StoryStage.active() && System.currentTimeMillis() < restUntil;
    }

    static void receive(SkillNet.MsgStory m) {
        Minecraft mc = Minecraft.getMinecraft();
        switch (m.kind) {
            case SkillNet.MsgStory.STATE:
                state = m;
                break;
            case SkillNet.MsgStory.OPEN:
                if (mc.currentScreen == null && m.scene >= 0 && m.scene < Story.COUNT) {
                    EntityNell n = null;
                    for (EntityNell e : mc.world.getEntities(EntityNell.class, x -> x.going == 0)) {
                        n = e;
                    }
                    mc.displayGuiScreen(new GuiStory(m.scene, m.facts[m.scene], m.deaths[m.scene], null).with(n));
                }
                break;
            case SkillNet.MsgStory.CLOSE:
                if (mc.currentScreen instanceof GuiStory && ((GuiStory) mc.currentScreen).live()) {
                    mc.displayGuiScreen(null);
                    note("broken");
                }
                break;
            case SkillNet.MsgStory.NO:
                if (mc.currentScreen instanceof GuiShrine) {
                    ((GuiShrine) mc.currentScreen).refused(m.line);
                }
                break;
            default:
                if (m.line.contains(".fall") && boss(m.line) != null && Story.KING.equals(boss(m.line).id)) {
                    // his last words are not kept waiting by what he said in the fight
                    NEXT.clear();
                    said = "";
                }
                NEXT.add(m.line);
                if (said.isEmpty()) {
                    says();
                }
                BossBestiary.Entry b = boss(m.line);
                if (b != null && (m.line.endsWith(".fall") || m.line.endsWith(".early")) && Story.VOICED.contains(b.id)) {
                    for (EntityLSBoss e : mc.world.getEntities(EntityLSBoss.class, x -> b.id.equals(x.bossId()))) {
                        restScene = memory(b.id);
                        rest = e.getPositionVector();
                        // one that fell in the air leaves its light on the ground
                        for (int i = 0; i < 16 && !mc.world.getBlockState(new BlockPos(rest).down()).getMaterial().blocksMovement(); ++i) {
                            rest = new Vec3d(rest.x, Math.floor(rest.y) - 1.0, rest.z);
                        }
                        restDim = mc.player.dimension;
                        told = false;
                        restUntil = System.currentTimeMillis() + 600000L;
                    }
                }
        }
    }

    /** A word from nobody, in the same place as what is said. */
    private static void note(String line) {
        NEXT.add(line);
        if (said.isEmpty()) {
            says();
        }
    }

    private static BossBestiary.Entry boss(String line) {
        return BossBestiary.byId(line.substring(0, Math.max(0, line.indexOf('.'))));
    }

    private static void says() {
        String line = NEXT.remove(0);
        BossBestiary.Entry b = boss(line);
        who = b != null ? b.name : line.startsWith("nell.") ? "Nell" : "";
        spoken = b != null || !who.isEmpty();
        said = I18n.format(K + line);
        // the last words wait for the fall
        from = System.currentTimeMillis() + (line.contains(".fall") ? 900L : 0L);
    }

    private static long stay() {
        return 2600L + said.length() * 55L;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        if (mc.world == null || mc.player == null) {
            state = new SkillNet.MsgStory();
            said = "";
            NEXT.clear();
            rest = null;
            return;
        }
        if (!said.isEmpty() && System.currentTimeMillis() - from > stay()) {
            said = "";
        }
        if (said.isEmpty() && !NEXT.isEmpty()) {
            says();
        }
        // any pain ends it: without the hearts on screen nobody should burn or drown for a story
        if (mc.player.hurtTime > hurt && StoryStage.active()) {
            mc.displayGuiScreen(null);
        }
        if (mc.player.hurtTime > hurt) {
            pained = System.currentTimeMillis();
        }
        hurt = mc.player.hurtTime;
        if (rests() && mc.player.ticksExisted % 5 == 0) {
            this.nearRest(mc);
        }
    }

    /** How close to the light one must come; wide enough for rough ground around it. */
    private static final double NEAR = 3.2;

    private void nearRest(Minecraft mc) {
        if (mc.player.dimension != restDim) {
            rest = null;
            return;
        }
        double d = Math.hypot(mc.player.posX - rest.x, mc.player.posZ - rest.z);
        if (Math.abs(mc.player.posY - rest.y) > 4.0) {
            d += 24.0;
        }
        if (!told && System.currentTimeMillis() > from + 5000L) {
            told = true;
            note("rest");
        }
        if (d < 24.0 && mc.player.ticksExisted % 70 == 0) {
            mc.world.playSound(rest.x, rest.y + 1.0, rest.z, net.minecraft.init.SoundEvents.ENTITY_PLAYER_BREATH, net.minecraft.util.SoundCategory.RECORDS, 0.6f, 0.7f, false);
        }
        if (d >= NEAR) {
            looting = 0;
        } else if (++looting < 60 && !mc.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(new BlockPos(rest)).grow(2.5)).isEmpty()) {
            // the spoils lie in the picture: time to pick them up, fifteen seconds at most
            return;
        }
        if (d < NEAR && told && mc.currentScreen == null && System.currentTimeMillis() > pained + 5000L && !mc.player.isDead && mc.world.getEntitiesWithinAABB(EntityLivingBase.class, mc.player.getEntityBoundingBox().grow(12.0),
                x -> x instanceof IMob && x.isEntityAlive() && mc.player.canEntityBeSeen(x)).isEmpty()) {
            mc.displayGuiScreen(new GuiStory(restScene, 0, 0, null));
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (said.isEmpty() || e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.gameSettings.hideGUI || DebugToggles.noHud) {
            return;
        }
        long t = System.currentTimeMillis() - from, stay = stay();
        if (t < 0L || t > stay) {
            return;
        }
        float a = MathHelper.clamp(Math.min(t / 250.0f, (stay - t) / 500.0f), 0.0f, 1.0f);
        int alpha = Math.round(a * 255.0f);
        if (alpha < 8) {
            return;
        }
        int cx = e.getResolution().getScaledWidth() / 2;
        List<String> rows = new ArrayList<String>(even(spoken ? "\u201c" + said + "\u201d" : said, Math.min(300, e.getResolution().getScaledWidth() - 40)));
        int w = width(who);
        for (String r : rows) {
            w = Math.max(w, width(r));
        }
        int head = who.isEmpty() ? 0 : 12, h = head + rows.size() * 11, y = e.getResolution().getScaledHeight() - 76 - h;
        clear(cx - w / 2 - 8, y - 4, cx + w / 2 + 8, y + h + 2);
        Gui.drawRect(cx - w / 2 - 8, y - 4, cx + w / 2 + 8, y + h + 2, Math.round(a * (mc.ingameGUI.getChatGUI().getChatOpen() ? 235.0f : 150.0f)) << 24);
        GlStateManager.enableBlend();
        write(who, cx - width(who) / 2, y, alpha << 24 | 0xE8B85C);
        for (int i = 0; i < rows.size(); ++i) {
            write(rows.get(i), cx - width(rows.get(i)) / 2, y + head + i * 11, alpha << 24 | 0xF4EEE0);
        }
    }

    /** Where words are drawn in this frame and where they were in the last one, as left, top, right, bottom or null, and how far the chat has moved up for them. */
    private static int[] box, was;
    private static float lift;
    private static long lifted;

    /** A box of words is drawn here: the chat and the quests make room for it. */
    static void clear(int x0, int y0, int x1, int y1) {
        box = box == null ? new int[]{x0, y0, x1, y1} : new int[]{Math.min(box[0], x0), Math.min(box[1], y0), Math.max(box[2], x1), Math.max(box[3], y1)};
    }

    static boolean covers(int x0, int y0, int x1, int y1) {
        return was != null && x0 < was[2] && x1 > was[0] && y0 < was[3] && y1 > was[1];
    }

    /** At a large GUI scale the chat reaches past the middle of the screen. Its lines move up above the words, none is hidden. */
    @SubscribeEvent
    public void onChat(RenderGameOverlayEvent.Chat e) {
        Minecraft mc = Minecraft.getMinecraft();
        long now = System.currentTimeMillis();
        net.minecraft.client.gui.GuiNewChat chat = mc.ingameGUI.getChatGUI();
        // the lowest line ends eight below where the chat is drawn; an open one stays where the mouse finds its links
        was = box;
        box = null;
        float to = was == null || chat.getChatOpen() || was[0] > chat.getChatWidth() + 8 ? 0.0f : Math.max(0.0f, e.getPosY() + 8 - (was[1] - 3));
        float k = Math.min(1.0f, (now - lifted) / 90.0f);
        lifted = now;
        lift = chat.getChatOpen() || Math.abs(to - lift) < 0.5f ? to : lift + (to - lift) * k;
        e.setPosY(e.getPosY() - Math.round(lift));
    }

    /** The light in her hand, found where the model holds it. */
    private static final class Lantern implements LayerRenderer<EntityNell> {
        private final RenderNell r;

        Lantern(RenderNell r) {
            this.r = r;
        }

        @Override
        public void doRenderLayer(EntityNell e, float swing, float amount, float pt, float age, float yaw, float pitch, float scale) {
            GeoModel.Rig rig = GeoModel.rigOf(this.r.getMainModel());
            if (rig == null || rig.bones.get("lantern") == null || e.going > 14) {
                return;
            }
            GlStateManager.pushMatrix();
            ((ModelBiped) this.r.getMainModel()).bipedRightArm.postRender(scale);
            rig.rightForearm.postRender(scale);
            rig.bones.get("lantern").postRender(scale);
            GlStateManager.translate(0.0f, 4.5f * scale, 0.0f);
            StoryStage.lamp();
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    public static final class RenderNell extends RenderBiped<EntityNell> {
        private static final ResourceLocation FALLBACK = new ResourceLocation("textures/entity/alex.png");
        private final ModelBase old = this.mainModel;

        public RenderNell(RenderManager m) {
            super(m, new ModelPlayer(0.0f, true), 0.35f);
            this.addLayer(new GeoModel.GlowLayer(this));
            this.addLayer(new Lantern(this));
        }

        private ModelBase modelFor() {
            return GeoHuman.of("npc/nell", false, this.old);
        }

        @Override
        public void doRender(EntityNell e, double x, double y, double z, float yaw, float pt) {
            this.mainModel = this.modelFor();
            super.doRender(e, x, y, z, yaw, pt);
        }

        @Override
        protected void preRenderCallback(EntityNell e, float pt) {
            float k = 0.9f;
            GlStateManager.rotate(StoryStage.turned(e), 0.0f, 1.0f, 0.0f);
            GlStateManager.translate(0.0f, StoryStage.sunk(e) * 0.0625f * k, 0.0f);
            if (e.going > 0) {
                // she goes out like a flame: thinner, and a little upward
                float f = MathHelper.clamp(1.0f - (e.going + pt - 14.0f) / 22.0f, 0.0f, 1.0f);
                GlStateManager.scale(k * f, k * (1.0f + (1.0f - f) * 0.12f), k * f);
                return;
            }
            GlStateManager.scale(k, k, k);
        }

        @Override
        protected boolean canRenderName(EntityNell e) {
            return false;
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityNell e) {
            return GeoModel.texture(this.modelFor(), FALLBACK);
        }
    }
}
