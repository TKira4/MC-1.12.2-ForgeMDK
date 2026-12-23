package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The training dummy: its straw body and slow swing, and the strip under the crosshair that shows when the key was pressed. */
@SideOnly(Side.CLIENT)
public final class DummyClient {
    private static final int SHOW_MS = 2400;
    /** The strip runs from this many ticks before the blow to this many after it. */
    private static final int BEFORE = 24, AFTER = 12, TICK_W = 4;
    private static int what = -1, delta, streak;
    private static boolean red;
    private static long at;

    static void receive(SkillNet.MsgDrill m) {
        what = m.what;
        red = m.red;
        delta = m.delta;
        streak = m.streak;
        at = System.currentTimeMillis();
        boolean good = what <= TrainingDummy.CLEAR;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null) {
            mc.player.playSound(good ? net.minecraft.init.SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP : net.minecraft.init.SoundEvents.BLOCK_NOTE_BASS, 0.5f, good ? Math.min(2.0f, 1.0f + streak * 0.1f) : 0.8f);
        }
    }

    private static String seconds(int ticks) {
        return String.format(java.util.Locale.ROOT, "%.2f", Math.max(1, ticks) / 20.0f);
    }

    private static String text() {
        String k = "drill.undyingarcana.";
        switch (what) {
            case TrainingDummy.PARRIED:
            case TrainingDummy.DODGED:
                return I18n.format(k + what, seconds(-delta));
            case TrainingDummy.EARLY:
                return I18n.format(k + what, seconds(-delta - CombatActive.PARRY_WINDOW));
            case TrainingDummy.LATE:
                return I18n.format(k + what, seconds(delta));
            case TrainingDummy.NOTHING:
                return red ? I18n.format(k + "none.red") : I18n.format(k + "none.gold", CombatClient.parryLabel());
            default:
                return I18n.format(k + what);
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (what < 0 || e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.gameSettings.hideGUI || mc.currentScreen != null || DebugToggles.noHud) {
            return;
        }
        if (mc.player == null || System.currentTimeMillis() - at > SHOW_MS) {
            what = -1;
            return;
        }
        FontRenderer fr = mc.fontRenderer;
        boolean good = what <= TrainingDummy.CLEAR;
        String t = text();
        int cx = e.getResolution().getScaledWidth() / 2, y = e.getResolution().getScaledHeight() / 2 + 18;
        int tw = Math.max(fr.getStringWidth(t) + 12, (BEFORE + AFTER) * TICK_W + 12);
        Gui.drawRect(cx - tw / 2, y - 4, cx + tw / 2, y + 35, 0xB00C0E16);
        fr.drawStringWithShadow(t, cx - fr.getStringWidth(t) / 2, y, good ? 0x70FF88 : 0xFFB060);
        int x0 = cx - (BEFORE + AFTER) * TICK_W / 2, blow = x0 + BEFORE * TICK_W, by = y + 13;
        Gui.drawRect(x0, by, x0 + (BEFORE + AFTER) * TICK_W, by + 7, 0xFF2A2C34);
        // the window a press has to fall into, the glint that opens it, the blow that closes it
        Gui.drawRect(blow - CombatActive.PARRY_WINDOW * TICK_W, by, blow, by + 7, 0xFF2E8B46);
        Gui.drawRect(blow - MobAnim.GLINT_LEAD * TICK_W - 1, by - 2, blow - MobAnim.GLINT_LEAD * TICK_W + 1, by + 9, red ? 0xFFFF5040 : 0xFFFFC83C);
        Gui.drawRect(blow - 1, by - 2, blow + 1, by + 9, 0xFFFFFFFF);
        boolean pressed = what != TrainingDummy.NOTHING && what != TrainingDummy.WRONG;
        if (pressed) {
            int px = blow + MathHelper.clamp(delta * TICK_W, -BEFORE * TICK_W + 2, AFTER * TICK_W - 2);
            int col = good ? 0xFF70FF88 : 0xFFFF7A50;
            Gui.drawRect(px - 1, by - 1, px + 1, by + 8, 0xFF000000 | col);
            for (int i = 0; i < 4; ++i) {
                Gui.drawRect(px - 1 - i, by - 2 - i, px + 1 + i, by - 1 - i, col);
            }
        }
        String early = I18n.format("drill.undyingarcana.early"), late = I18n.format("drill.undyingarcana.late");
        fr.drawString(early, x0, by + 12, 0x9A9488);
        fr.drawString(late, x0 + (BEFORE + AFTER) * TICK_W - fr.getStringWidth(late), by + 12, 0x9A9488);
        if (streak > 1) {
            String s = I18n.format("drill.undyingarcana.streak", streak);
            fr.drawStringWithShadow(s, cx - fr.getStringWidth(s) / 2, by + 12, 0xFFD65C);
        }
    }

    public static final class RenderDummy extends RenderLivingBase<TrainingDummy.EntityDummy> {
        private static final ResourceLocation TEX = new ResourceLocation("undyingarcana", "textures/entity/training_dummy.png");

        public RenderDummy(RenderManager m) {
            super(m, new ModelDummy(), 0.4f);
        }

        @Override
        protected ResourceLocation getEntityTexture(TrainingDummy.EntityDummy e) {
            return TEX;
        }

        @Override
        protected boolean canRenderName(TrainingDummy.EntityDummy e) {
            return false;
        }

        @Override
        protected void applyRotations(TrainingDummy.EntityDummy e, float age, float yaw, float pt) {
            super.applyRotations(e, age, yaw, pt);
            float t = e.ticksExisted + pt - e.wobbleFrom;
            if (t >= 0.0f && t < 16.0f) {
                float a = (1.0f - t / 16.0f) * 13.0f;
                GlStateManager.rotate(MathHelper.sin(t * 1.1f) * a, 1.0f, 0.0f, 0.0f);
                GlStateManager.rotate(MathHelper.cos(t * 0.9f) * a * 0.4f, 0.0f, 0.0f, 1.0f);
            }
        }
    }

    public static final class ModelDummy extends ModelBase {
        private final ModelRenderer base, post, body, head, armR, armL;

        public ModelDummy() {
            this.textureWidth = 64;
            this.textureHeight = 64;
            this.base = new ModelRenderer(this, 0, 32);
            this.base.addBox(-7.0f, 23.0f, -2.0f, 14, 1, 4);
            this.base.setTextureOffset(0, 38).addBox(-2.0f, 22.9f, -7.0f, 4, 1, 14);
            this.post = new ModelRenderer(this, 28, 14);
            this.post.addBox(-1.0f, 13.0f, -1.0f, 2, 10, 2);
            this.body = new ModelRenderer(this, 0, 14);
            this.body.addBox(-4.0f, 3.0f, -3.0f, 8, 11, 6);
            this.head = new ModelRenderer(this, 0, 0);
            this.head.addBox(-3.5f, -7.0f, -3.5f, 7, 7, 7);
            this.head.setRotationPoint(0.0f, 3.0f, 0.0f);
            // the sword arm hangs from the shoulder; the blade points forward out of the fist
            this.armR = new ModelRenderer(this, 28, 0);
            this.armR.addBox(-3.0f, -1.5f, -1.5f, 3, 10, 3);
            this.armR.setRotationPoint(-4.0f, 5.0f, 0.0f);
            ModelRenderer sword = new ModelRenderer(this, 40, 0);
            sword.addBox(-0.5f, -13.0f, -1.0f, 1, 12, 2);
            sword.setTextureOffset(46, 0).addBox(-0.5f, -1.5f, -2.0f, 1, 1, 4);
            sword.setTextureOffset(56, 0).addBox(-0.5f, -0.5f, -0.5f, 1, 3, 1);
            sword.setRotationPoint(-1.5f, 8.0f, -0.5f);
            sword.rotateAngleX = 1.45f;
            this.armR.addChild(sword);
            this.armL = new ModelRenderer(this, 28, 0);
            this.armL.mirror = true;
            this.armL.addBox(0.0f, -1.5f, -1.5f, 3, 10, 3);
            this.armL.setTextureOffset(36, 14).addBox(-2.5f, 3.0f, -3.0f, 8, 8, 1);
            this.armL.setRotationPoint(4.0f, 5.0f, 0.0f);
        }

        /** Arm angle and body twist, t ticks into a swing that lands after wind ticks. */
        private static float[] pose(float t, int wind) {
            float rest = -0.35f, up = -2.75f, low = -0.55f;
            if (wind <= 0 || t < 0.0f || t > wind + 14.0f) {
                return new float[]{rest, 0.0f};
            }
            float fall = wind - 4.0f;
            if (t < fall) {
                float k = MathHelper.clamp(t / (fall * 0.7f), 0.0f, 1.0f);
                k = k * k * (3.0f - 2.0f * k);
                return new float[]{rest + (up - rest) * k, -0.45f * k};
            }
            if (t < wind) {
                float k = (t - fall) / 4.0f;
                k *= k;
                return new float[]{up + (low - up) * k, -0.45f + 0.8f * k};
            }
            float k = MathHelper.clamp((t - wind - 3.0f) / 11.0f, 0.0f, 1.0f);
            return new float[]{low + (rest - low) * k, 0.35f * (1.0f - k)};
        }

        @Override
        public void render(Entity en, float a, float b, float age, float yaw, float pitch, float scale) {
            TrainingDummy.EntityDummy d = (TrainingDummy.EntityDummy) en;
            float[] p = pose(age - d.clipFrom, d.windup());
            this.base.render(scale);
            this.post.render(scale);
            GlStateManager.pushMatrix();
            GlStateManager.rotate((float) Math.toDegrees(-p[1]), 0.0f, 1.0f, 0.0f);
            this.body.render(scale);
            this.head.rotateAngleY = p[1] * 0.6f;
            this.head.render(scale);
            this.armR.rotateAngleX = p[0];
            this.armR.rotateAngleZ = 0.12f;
            this.armR.render(scale);
            this.armL.rotateAngleX = -0.75f;
            this.armL.rotateAngleZ = -0.1f;
            this.armL.render(scale);
            GlStateManager.popMatrix();
        }
    }
}
