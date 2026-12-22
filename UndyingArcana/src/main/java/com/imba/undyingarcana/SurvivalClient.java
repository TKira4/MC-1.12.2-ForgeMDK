/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Food;
import com.imba.undyingarcana.FoodBlocks;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.Survival;
import com.imba.undyingarcana.SurvivalItems;
import com.imba.undyingarcana.UiKit;
import java.util.Arrays;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.color.IItemColor;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EnumDifficulty;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class SurvivalClient {
    private static final ResourceLocation ICONS = new ResourceLocation("undyingarcana", "textures/gui/survival.png");
    public static boolean on;
    public static float thirst;
    public static float hydration;
    public static float temp;
    public static float target;
    public static int flags;
    public static byte[] nutrition;
    public static int meal, mealTier, mealSecs;
    private static long mealAt;
    private static float shown;
    private static final int[] GRAD;
    private static final String[] BONUS;

    public static void init() {
        Minecraft.getMinecraft().getItemColors().registerItemColorHandler(new IItemColor(){

            public int colorMultiplier(ItemStack s, int tint) {
                if (tint != 0) {
                    return -1;
                }
                for (int i = 0; i < SurvivalItems.DRINKS.length; ++i) {
                    if (s.getItem() != SurvivalItems.DRINKS[i]) continue;
                    return SurvivalItems.DRINK_COLOR[i];
                }
                return -1;
            }
        }, SurvivalItems.DRINKS);
        Minecraft.getMinecraft().getItemColors().registerItemColorHandler((s, tint) -> tint == 0 ? 14082798 : -1, new Item[]{Food.SALT_ITEM});
        Minecraft.getMinecraft().getBlockColors().registerBlockColorHandler((state, world, pos, tint) -> tint == 0 ? 4159204 : -1, new Block[]{FoodBlocks.POT});
    }

    public static void onMsg(SkillNet.MsgSurv m) {
        on = m.on;
        thirst = m.thirst;
        hydration = m.hydration;
        temp = m.temp;
        target = m.target;
        flags = m.flags;
        nutrition = m.nutrition;
        meal = m.meal;
        mealTier = m.mealTier;
        mealSecs = m.mealSecs;
        mealAt = Minecraft.getMinecraft().world == null ? 0L : Minecraft.getMinecraft().world.getTotalWorldTime();
    }

    static int mealLeftSecs(Minecraft mc) {
        if (meal <= 0 || meal >= Food.MEAL.length || mc.world == null) {
            return 0;
        }
        return (int) Math.max(0L, mealSecs - (mc.world.getTotalWorldTime() - mealAt) / 20L);
    }

    /** Winded: no sprinting, and walking is a little slower while you catch your breath. */
    @SubscribeEvent
    public void onInput(net.minecraftforge.client.event.InputUpdateEvent e) {
        if (UndyingArcana.proxy.isWinded() && !e.getEntityPlayer().capabilities.isCreativeMode) {
            net.minecraft.util.MovementInput in = e.getMovementInput();
            in.moveForward = Math.min(in.moveForward, 0.79f);
            if (e.getEntityPlayer().isSprinting()) {
                e.getEntityPlayer().setSprinting(false);
            }
        }
    }

    private static boolean active(Minecraft mc) {
        return on && mc.player != null && mc.world != null && mc.world.getDifficulty() != EnumDifficulty.PEACEFUL && !mc.player.capabilities.isCreativeMode && !mc.player.isSpectator();
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(e.getButton() == 1 && e.isButtonstate() && mc.currentScreen == null && mc.player != null && on && mc.player.isSneaking())) {
            return;
        }
        ItemStack held = mc.player.getHeldItemMainhand();
        if (held.getItem() == Items.GLASS_BOTTLE || held.getItem() == Items.BUCKET || held.getItem() instanceof SurvivalItems.ItemFlask) {
            return;
        }
        if (mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == RayTraceResult.Type.ENTITY) {
            return;
        }
        double reach = mc.playerController.getBlockReachDistance();
        if (Survival.waterAt(mc.player, reach) >= 0) {
            if (mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == RayTraceResult.Type.BLOCK) {
                if (mc.player.isInsideOfMaterial(Material.WATER)) {
                    return;
                }
                double block = mc.objectMouseOver.hitVec.distanceTo(mc.player.getPositionEyes(1.0f));
                Vec3d eye = mc.player.getPositionEyes(1.0f);
                RayTraceResult wr = mc.world.rayTraceBlocks(eye, eye.add(mc.player.getLook(1.0f).scale(reach)), true, false, false);
                if (wr != null && wr.hitVec.distanceTo(eye) > block - 0.01) {
                    return;
                }
            }
            e.setCanceled(true);
            SkillNet.NET.sendToServer(new SkillNet.MsgDrink(0));
        } else if (mc.player.rotationPitch < -50.0f && mc.world.isRainingAt(new BlockPos(mc.player).up(2)) && (mc.objectMouseOver == null || mc.objectMouseOver.typeOfHit == RayTraceResult.Type.MISS)) {
            e.setCanceled(true);
            SkillNet.NET.sendToServer(new SkillNet.MsgDrink(1));
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null) {
            return;
        }
        shown += (temp - shown) * 0.15f;
        if (SurvivalClient.active(mc) && thirst <= 6.0f && mc.player.isSprinting()) {
            mc.player.setSprinting(false);
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!SurvivalClient.active(mc) || !mc.playerController.shouldDrawHUD()) {
            return;
        }
        ScaledResolution r = e.getResolution();
        int w = r.getScaledWidth();
        int h = r.getScaledHeight();
        if (e.getType() == RenderGameOverlayEvent.ElementType.FOOD) {
            this.drawThirst(mc, w, h);
            this.drawTemp(mc, w, h);
            this.drawMeal(mc, w, h);
        }
    }

    @SubscribeEvent
    public void onPre(RenderGameOverlayEvent.Pre e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || !SurvivalClient.active(mc)) {
            return;
        }
        float cold = Math.max(0.0f, (6.5f - shown) / 6.5f);
        float hot = Math.max(0.0f, (shown - 19.0f) / 6.0f);
        if (cold > 0.0f) {
            SurvivalClient.edges(e.getResolution(), 10475775, Math.min(0.55f, cold * 0.55f));
        } else if (hot > 0.0f) {
            SurvivalClient.edges(e.getResolution(), 16742944, Math.min(0.45f, hot * 0.45f));
        }
    }

    private void drawThirst(Minecraft mc, int w, int h) {
        int top = h - GuiIngameForge.right_height;
        GuiIngameForge.right_height += 10;
        mc.getTextureManager().bindTexture(ICONS);
        GlStateManager.enableBlend();
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        int row = (flags & 1) != 0 ? 9 : 0;
        int left = w / 2 + 91;
        boolean shake = thirst <= 4.0f && mc.player.ticksExisted % (int)(thirst * 3.0f + 1.0f) == 0;
        for (int i = 0; i < 10; ++i) {
            int x = left - i * 8 - 9;
            int y = top + (shake ? mc.player.getRNG().nextInt(2) : 0);
            Gui.drawModalRectWithCustomSizedTexture((int)x, (int)y, (float)0.0f, (float)row, (int)9, (int)9, (float)64.0f, (float)32.0f);
            int v = Math.round(thirst) - i * 2;
            if (v >= 2) {
                Gui.drawModalRectWithCustomSizedTexture((int)x, (int)y, (float)9.0f, (float)row, (int)9, (int)9, (float)64.0f, (float)32.0f);
                continue;
            }
            if (v != 1) continue;
            Gui.drawModalRectWithCustomSizedTexture((int)x, (int)y, (float)18.0f, (float)row, (int)9, (int)9, (float)64.0f, (float)32.0f);
        }
        GlStateManager.disableBlend();
    }

    private void drawMeal(Minecraft mc, int w, int h) {
        int left = SurvivalClient.mealLeftSecs(mc);
        if (left <= 0) {
            return;
        }
        int top = h - GuiIngameForge.right_height;
        GuiIngameForge.right_height += 9;
        String s = Food.MEAL_COLOR[meal] + Food.MEAL[meal] + " \u00a77" + left / 60 + ":" + String.format("%02d", left % 60);
        boolean blink = left < 30 && mc.player.ticksExisted % 20 < 10;
        if (!blink) {
            mc.fontRenderer.drawStringWithShadow(s, w / 2 + 91 - mc.fontRenderer.getStringWidth(s), top, 0xFFFFFF);
        }
    }

    private void drawTemp(Minecraft mc, int w, int h) {
        int top = h - GuiIngameForge.right_height;
        GuiIngameForge.right_height += 8;
        int bw = 81;
        int x0 = w / 2 + 91 - bw;
        int y0 = top + 3;
        Gui.drawRect((int)(x0 - 1), (int)(y0 - 1), (int)(x0 + bw + 1), (int)(y0 + 5), (int)-1072689128);
        for (int i = 0; i < bw; ++i) {
            float f = (float)i / (float)(bw - 1) * (float)(GRAD.length - 1);
            int a = (int)Math.floor(f);
            int b = Math.min(GRAD.length - 1, a + 1);
            Gui.drawRect((int)(x0 + i), (int)y0, (int)(x0 + i + 1), (int)(y0 + 4), (int)UiKit.blend(GRAD[a], GRAD[b], f - (float)a));
        }
        int c1 = x0 + Math.round(0.36f * (float)(bw - 1));
        int c2 = x0 + Math.round(0.64f * (float)(bw - 1));
        Gui.drawRect((int)c1, (int)(y0 + 4), (int)(c1 + 1), (int)(y0 + 5), (int)-1056964609);
        Gui.drawRect((int)c2, (int)(y0 + 4), (int)(c2 + 1), (int)(y0 + 5), (int)-1056964609);
        int mx = x0 + Math.round(Math.max(0.0f, Math.min(25.0f, shown)) / 25.0f * (float)(bw - 1));
        boolean danger = shown <= 5.0f || shown >= 20.0f;
        int mark = danger && mc.player.ticksExisted % 20 < 10 ? -49088 : -1;
        Gui.drawRect((int)(mx - 2), (int)(y0 - 2), (int)(mx + 3), (int)(y0 + 6), (int)-15724520);
        Gui.drawRect((int)(mx - 1), (int)(y0 - 1), (int)(mx + 2), (int)(y0 + 5), (int)mark);
        float d = target - temp;
        if (Math.abs(d) > 0.6f) {
            int ax = d > 0.0f ? mx + 4 : mx - 5;
            int col = d > 0.0f ? -20384 : -7352065;
            int dir = d > 0.0f ? 1 : -1;
            Gui.drawRect((int)ax, (int)y0, (int)(ax + 1), (int)(y0 + 4), (int)col);
            Gui.drawRect((int)(ax + dir), (int)(y0 + 1), (int)(ax + dir + 1), (int)(y0 + 3), (int)col);
        }
    }

    private static void edges(ScaledResolution r, int rgb, float alpha) {
        int w = r.getScaledWidth();
        int h = r.getScaledHeight();
        int band = Math.max(24, h / 5);
        float cr = (float)(rgb >> 16 & 0xFF) / 255.0f;
        float cg = (float)(rgb >> 8 & 0xFF) / 255.0f;
        float cb = (float)(rgb & 0xFF) / 255.0f;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
        GlStateManager.shadeModel((int)7425);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        SurvivalClient.quad(b, 0, 0, w, band, cr, cg, cb, alpha, alpha, 0.0f, 0.0f);
        SurvivalClient.quad(b, 0, h - band, w, h, cr, cg, cb, 0.0f, 0.0f, alpha, alpha);
        SurvivalClient.quad(b, 0, 0, band, h, cr, cg, cb, alpha, 0.0f, 0.0f, alpha);
        SurvivalClient.quad(b, w - band, 0, w, h, cr, cg, cb, 0.0f, alpha, alpha, 0.0f);
        t.draw();
        GlStateManager.shadeModel((int)7424);
        GlStateManager.enableTexture2D();
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private static void quad(BufferBuilder b, int x1, int y1, int x2, int y2, float r, float g, float bl, float tl, float tr, float br, float blA) {
        b.pos(x1, y2, 0.0).color(r, g, bl, blA).endVertex();
        b.pos(x2, y2, 0.0).color(r, g, bl, br).endVertex();
        b.pos(x2, y1, 0.0).color(r, g, bl, tr).endVertex();
        b.pos(x1, y1, 0.0).color(r, g, bl, tl).endVertex();
    }

    @SubscribeEvent
    public void onScreen(GuiScreenEvent.DrawScreenEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(e.getGui() instanceof GuiInventory) || !on || mc.player == null) {
            return;
        }
        GuiContainer g = (GuiContainer)e.getGui();
        int x0 = g.getGuiLeft();
        int y0 = g.getGuiTop() - 15;
        int cw = 35;
        Gui.drawRect((int)x0, (int)y0, (int)(x0 + 176), (int)(y0 + 13), (int)-804254196);
        String hover = null;
        for (int i = 0; i < Food.GROUP.length; ++i) {
            int x = x0 + 3 + i * cw;
            byte v = nutrition[i];
            mc.fontRenderer.drawStringWithShadow(Food.GROUP[i].substring(0, 1), x, y0 + 3, Food.GROUP_RGB[i]);
            int bx = x + 7;
            int bw = cw - 11;
            Gui.drawRect((int)bx, (int)(y0 + 4), (int)(bx + bw), (int)(y0 + 9), (int)-14014944);
            Gui.drawRect((int)bx, (int)(y0 + 4), (int)(bx + Math.round((float)(bw * v) / 100.0f)), (int)(y0 + 9), (int)(0xFF000000 | Food.GROUP_RGB[i]));
            Gui.drawRect((int)(bx + Math.round((float)bw * 0.6f)), (int)(y0 + 3), (int)(bx + Math.round((float)bw * 0.6f) + 1), (int)(y0 + 10), (int)-1862270977);
            if (e.getMouseX() < x || e.getMouseX() >= x + cw - 2 || e.getMouseY() < y0 || e.getMouseY() >= y0 + 13) continue;
            hover = Food.GROUP_COLOR[i] + Food.GROUP[i] + " " + v + "/100\n\u00a77At 60+: " + BONUS[i] + "\n\u00a78All five at 40+: +4 max health. At 0: -2 max health.";
        }
        String cs = String.format("%,d", Coins.count(mc.player));
        int coinW = mc.fontRenderer.getStringWidth(cs);
        Gui.drawRect((int)(x0 + 176 - coinW - 17), (int)(y0 - 13), (int)(x0 + 176), (int)(y0 - 1), (int)-804254196);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)(x0 + 176 - coinW - 15), (float)(y0 - 12), (float)0.0f);
        GlStateManager.scale((float)0.625f, (float)0.625f, (float)1.0f);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(new ItemStack(ModItems.SOUL_COIN), 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        mc.fontRenderer.drawStringWithShadow(cs, x0 + 176 - coinW - 2, y0 - 11, 16765008);
        if (hover != null) {
            g.drawHoveringText(Arrays.asList(hover.split("\n")), e.getMouseX(), e.getMouseY());
        }
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        if (s.getItem() instanceof ItemFood && s.getItem() != Food.SPOILED) {
            int g = Food.groups(s);
            if (g != 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < Food.GROUP.length; ++i) {
                    if ((g & 1 << i) == 0) continue;
                    sb.append(sb.length() > 0 ? "\u00a78, " : "").append(Food.GROUP_COLOR[i]).append(Food.GROUP[i]);
                }
                e.getToolTip().add(1, sb.toString());
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world != null) {
                boolean salted;
                float f = Food.freshness(s, mc.world.getTotalWorldTime());
                boolean bl = salted = s.hasTagCompound() && s.getTagCompound().getBoolean("ua_salt");
                if (f >= 0.0f) {
                    long left = s.getTagCompound().getLong("ua_bb") - mc.world.getTotalWorldTime();
                    String time = left >= 24000L ? String.format("%.1f days", (double)left / 24000.0) : Math.max(1L, left / 1200L) + " min";
                    e.getToolTip().add(1, (f > 0.5f ? "\u00a7aFresh" : (f > 0.15f ? "\u00a7eStale" : "\u00a7cSpoils soon")) + " \u00a78(" + time + ")" + (salted ? " \u00a77salted" : ""));
                } else if (Food.life(s) > 0L) {
                    e.getToolTip().add(1, "\u00a78Keeps " + Food.life(s) / 24000L + " days" + (salted ? " (x3 salted)" : ""));
                }
                if (Food.cut(s)) {
                    e.getToolTip().add(1, "\u00a7fChopped \u00a78(cooks faster, makes a better dish)");
                }
                int ml = Food.mealOf(s);
                if (ml > 0) {
                    e.getToolTip().add(1, "\u00a7aWell Fed: " + Food.MEAL_COLOR[ml / 10] + Food.MEAL[ml / 10] + " \u00a78(" + Food.TIER_TICKS[ml % 10] / 1200 + " min, "
                            + Food.mealText(ml / 10, Food.TIER_POW[ml % 10]) + ")");
                }
            }
        }
        if (s.hasTagCompound() && s.getTagCompound().hasKey("ua_lining")) {
            int l = s.getTagCompound().getInteger("ua_lining");
            if (l == 1) {
                e.getToolTip().add(1, "\u00a76Warm lining \u00a78(+1.5 warmth)");
            } else if (l == 2) {
                e.getToolTip().add(1, "\u00a7bCool lining \u00a78(-1.5 heat)");
            }
        }
    }

    static {
        thirst = 20.0f;
        temp = 12.5f;
        target = 12.5f;
        nutrition = new byte[]{50, 50, 50, 50, 50};
        shown = 12.5f;
        GRAD = new int[]{-13739009, -11028225, -6623016, -8080, -30166, -1560534};
        BONUS = new String[]{"+8% damage", "+12% mining speed", "-15% thirst", "+5% speed", "+20% mana regen"};
    }
}

