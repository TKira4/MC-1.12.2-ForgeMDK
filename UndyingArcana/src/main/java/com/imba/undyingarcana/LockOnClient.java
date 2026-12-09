/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.CombatClient;
import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.UiKit;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class LockOnClient {
    private static KeyBinding lockKey;
    private static int targetId;
    private static int lostSightTicks;

    public static void registerKey() {
        lockKey = new KeyBinding("key.undyingarcana.lockon", KeyConflictContext.IN_GAME, 35, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(lockKey);
    }

    public static int lockedId() {
        return targetId;
    }

    public static String keyLabel() {
        return lockKey == null ? "H" : lockKey.getDisplayName();
    }

    private static EntityLivingBase current(Minecraft mc) {
        if (targetId < 0 || mc.world == null) {
            return null;
        }
        Entity e = mc.world.getEntityByID(targetId);
        if (e instanceof EntityLivingBase && e.isEntityAlive()) {
            return (EntityLivingBase)e;
        }
        return null;
    }

    private static boolean validTarget(Minecraft mc, EntityLivingBase e) {
        if (e == null || !e.isEntityAlive() || e == mc.player || e.isInvisible()) {
            return false;
        }
        if (!(e instanceof IMob) && !(e instanceof EntityLSBoss)) {
            return false;
        }
        return mc.player.getDistanceSq(e) <= 676.0;
    }

    private static void toggleLock(Minecraft mc, boolean cycle) {
        if (mc.player == null || mc.world == null) {
            return;
        }
        if (targetId >= 0 && !cycle) {
            targetId = -1;
            lostSightTicks = 0;
            return;
        }
        AxisAlignedBB box = mc.player.getEntityBoundingBox().grow(22.0);
        List<EntityLivingBase> list = mc.world.getEntitiesWithinAABB(EntityLivingBase.class, box);
        Vec3d eye = mc.player.getPositionEyes(1.0f);
        Vec3d look = mc.player.getLookVec().normalize();
        EntityLivingBase best = null;
        double bestScore = Double.MAX_VALUE;
        for (EntityLivingBase cand : list) {
            double dot;
            Vec3d to;
            double dist;
            if (!LockOnClient.validTarget(mc, cand) || cand.getEntityId() == targetId || !mc.player.canEntityBeSeen(cand) || (dist = (to = new Vec3d(cand.posX - eye.x, cand.posY + (double)cand.height * 0.5 - eye.y, cand.posZ - eye.z)).lengthVector()) < 0.5 || dist > 22.0 || (dot = to.scale(1.0 / dist).dotProduct(look)) < 0.35 && !cycle) continue;
            double anglePenalty = (1.0 - dot) * 18.0;
            double d = cand instanceof EntityLSBoss ? -3.0 : 0.0;
            double bossBonus = d;
            double score = dist * 0.5 + anglePenalty + bossBonus;
            if (!(score < bestScore)) continue;
            bestScore = score;
            best = cand;
        }
        if (best != null) {
            targetId = best.getEntityId();
            lostSightTicks = 0;
            UiKit.click();
        } else {
            targetId = -1;
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getButton() == 2 && e.isButtonstate() && mc.player != null && mc.currentScreen == null && mc.inGameHasFocus && !mc.player.capabilities.isCreativeMode && PowerHud.data != null && PowerHud.data.on) {
            LockOnClient.toggleLock(mc, GuiScreen.isShiftKeyDown());
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        EntityLivingBase tgt;
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.player.isDead) {
            targetId = -1;
            lostSightTicks = 0;
            return;
        }
        if (lockKey != null) {
            while (lockKey.isPressed()) {
                if (mc.currentScreen != null || PowerHud.data == null || !PowerHud.data.on) continue;
                LockOnClient.toggleLock(mc, GuiScreen.isShiftKeyDown());
            }
        }
        if ((tgt = LockOnClient.current(mc)) == null || !LockOnClient.validTarget(mc, tgt)) {
            targetId = -1;
            lostSightTicks = 0;
            return;
        }
        if (mc.player.canEntityBeSeen(tgt)) {
            lostSightTicks = 0;
        } else if (++lostSightTicks > 40) {
            targetId = -1;
            lostSightTicks = 0;
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null || !mc.inGameHasFocus || mc.isGamePaused()) {
            return;
        }
        EntityLivingBase tgt = LockOnClient.current(mc);
        if (tgt == null || !LockOnClient.validTarget(mc, tgt)) {
            return;
        }
        double dx = tgt.posX - mc.player.posX;
        double dy = tgt.posY + (double)tgt.height * 0.55 - (mc.player.posY + (double)mc.player.getEyeHeight());
        double dz = tgt.posZ - mc.player.posZ;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < 0.25) {
            return;
        }
        float wantYaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float wantPitch = (float)(-Math.toDegrees(Math.atan2(dy, horiz)));
        float dYaw = MathHelper.wrapDegrees((float)(wantYaw - mc.player.rotationYaw));
        float dPitch = MathHelper.clamp((float)wantPitch, (float)-65.0f, (float)65.0f) - mc.player.rotationPitch;
        float smooth = 0.16f;
        mc.player.rotationYaw += dYaw * smooth;
        mc.player.rotationPitch = MathHelper.clamp((float)(mc.player.rotationPitch + dPitch * smooth), (float)-89.0f, (float)89.0f);
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase tgt = LockOnClient.current(mc);
        if (tgt == null || mc.player == null || mc.gameSettings.hideGUI) {
            return;
        }
        float pt = e.getPartialTicks();
        double vx = mc.getRenderManager().viewerPosX;
        double vy = mc.getRenderManager().viewerPosY;
        double vz = mc.getRenderManager().viewerPosZ;
        double tx = tgt.lastTickPosX + (tgt.posX - tgt.lastTickPosX) * (double)pt - vx;
        double ty = tgt.lastTickPosY + (tgt.posY - tgt.lastTickPosY) * (double)pt + (double)tgt.height * 0.55 - vy;
        double tz = tgt.lastTickPosZ + (tgt.posZ - tgt.lastTickPosZ) * (double)pt - vz;
        boolean exec = LockOnClient.canClientExecute(tgt);
        float r = exec ? 1.0f : 1.0f;
        float g = exec ? 0.25f : 0.85f;
        float b = exec ? 0.25f : 0.3f;
        float spin = ((float)mc.world.getTotalWorldTime() + pt) * 4.5f;
        float size = Math.max(0.45f, tgt.width * 0.55f);
        GlStateManager.pushMatrix();
        GlStateManager.translate((double)tx, (double)ty, (double)tz);
        GlStateManager.rotate((float)(-mc.getRenderManager().playerViewY), (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)mc.getRenderManager().playerViewX, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)spin, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.glLineWidth((float)2.2f);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder buf = tes.getBuffer();
        buf.begin(2, DefaultVertexFormats.POSITION_COLOR);
        buf.pos(0.0, size, 0.0).color(r, g, b, 0.92f).endVertex();
        buf.pos(size, 0.0, 0.0).color(r, g, b, 0.92f).endVertex();
        buf.pos(0.0, -size, 0.0).color(r, g, b, 0.92f).endVertex();
        buf.pos(-size, 0.0, 0.0).color(r, g, b, 0.92f).endVertex();
        tes.draw();
        GlStateManager.enableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        GlStateManager.popMatrix();
    }

    private static java.lang.reflect.Field bossMap;

    private static int bossBars(Minecraft mc) {
        try {
            if (bossMap == null) {
                bossMap = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(net.minecraft.client.gui.GuiBossOverlay.class, "mapBossInfos", "field_184060_g");
            }
            Object m = bossMap.get(mc.ingameGUI.getBossOverlay());
            return m instanceof java.util.Map ? Math.min(4, ((java.util.Map<?, ?>)m).size()) : 0;
        } catch (Exception ex) {
            return 1;
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || DebugToggles.noHud) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase tgt = LockOnClient.current(mc);
        if (tgt == null || mc.player == null || mc.gameSettings.hideGUI) {
            return;
        }
        ScaledResolution sr = e.getResolution();
        FontRenderer fr = mc.fontRenderer;
        int cx = sr.getScaledWidth() / 2;
        // below every vanilla boss bar (19 px each, from y 12), not on top of the second one
        int y = Math.max(26, 7 + 19 * LockOnClient.bossBars(mc));
        int w = 136;
        int x = cx - w / 2;
        boolean boss = tgt instanceof EntityLSBoss;
        int h = boss ? 34 : 24;
        GlStateManager.enableBlend();
        UiKit.inset(x, y, w, h, -871626226);
        boolean exec = LockOnClient.canClientExecute(tgt);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, exec ? -51144 : (boss ? -14272 : -10040065));
        String name = UiKit.fit(fr, "", tgt.getName(), w - 38);
        String dist = String.format("%.0fm", Float.valueOf(mc.player.getDistance(tgt)));
        fr.drawStringWithShadow(name, x + 5, y + 4, boss ? 16767064 : 15787728);
        fr.drawString(dist, x + w - 5 - fr.getStringWidth(dist), y + 4, 10265776);
        float hp = tgt.getMaxHealth() <= 0.0f ? 0.0f : tgt.getHealth() / tgt.getMaxHealth();
        UiKit.bar(x + 5, y + 15, w - 10, 5, hp, exec ? -53200 : -2604992, exec ? -28528 : -30584);
        if (boss) {
            EntityLSBoss b = (EntityLSBoss)tgt;
            int stun = b.stunSynced();
            int pos = b.postureSynced();
            int py = y + 23;
            if (stun > 0) {
                String st = "\u00a76\u2726 POSTURE BROKEN! (" + String.format("%.1fs", Float.valueOf((float)stun / 20.0f)) + ")";
                fr.drawStringWithShadow(st, cx - fr.getStringWidth(st) / 2, py, 16769126);
            } else {
                fr.drawString("Posture", x + 5, py, 12101776);
                int segW = 24;
                int sx = x + 46;
                for (int i = 0; i < 3; ++i) {
                    boolean lit = i < pos;
                    UiKit.rect(sx + i * (segW + 3), py + 1, sx + i * (segW + 3) + segW, py + 7, lit ? -12224 : -14146528);
                }
            }
        }
        if (exec) {
            String ex = "\u00a7c\u2726 EXECUTE [" + CombatClient.parryLabel() + "+LMB]";
            fr.drawStringWithShadow(ex, cx - fr.getStringWidth(ex) / 2, y + h + 3, 0xFF5555);
        }
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private static boolean canClientExecute(EntityLivingBase t) {
        if (t instanceof EntityLSBoss) {
            return ((EntityLSBoss)t).stunSynced() > 0;
        }
        return t.getMaxHealth() > 0.0f && t.getHealth() <= t.getMaxHealth() * 0.22f;
    }

    static {
        targetId = -1;
    }
}

