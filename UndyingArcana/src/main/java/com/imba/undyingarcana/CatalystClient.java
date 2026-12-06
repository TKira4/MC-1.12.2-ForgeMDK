/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.lwjgl.input.Mouse
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.RelicClient;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillNet;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;

public class CatalystClient {
    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getButton() != 0 || !e.isButtonstate() || mc.player == null || mc.currentScreen != null || !RelicClient.on()) {
            return;
        }
        if (!(Catalyst.kind(mc.player.getHeldItemMainhand()) == 0 || Mouse.isButtonDown((int)1) || mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit != RayTraceResult.Type.MISS)) {
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(7, 0, ""));
        }
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        int k = Catalyst.kind(s);
        if (k == 0) {
            return;
        }
        int el = Catalyst.element(s);
        SkillCatalog.Info in = SkillCatalog.identify(s);
        boolean bound = in != null && in.type.startsWith("wand_");
        e.getToolTip().add(1, "\u00a7dCatalyst (" + Catalyst.KIND_NAME[k] + "): \u00a77" + Catalyst.KIND_BONUS[k]);
        e.getToolTip().add(2, "\u00a77Attuned: " + (el < 0 || el >= Magic.ELEMENT_NAME.length ? "\u00a78none" : "\u00a7b" + Magic.ELEMENT_NAME[el] + " \u00a77(+15%)") + (bound ? " \u00a78(bound)" : " \u00a78- sneak + right-click to change"));
        e.getToolTip().add(3, "\u00a78Right-click: cast/charge active spell (V + Scroll to switch). Left-click in air: free bolt.");
        e.getToolTip().add(4, "\u00a78Off-hand: imbues melee hits with attuned element & unlocks Arcane Parry.");
    }
}

