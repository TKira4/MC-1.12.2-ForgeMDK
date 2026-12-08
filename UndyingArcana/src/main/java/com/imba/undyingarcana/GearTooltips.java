/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.GuiStats;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillNet;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class GearTooltips {
    @SubscribeEvent(priority=EventPriority.HIGH)
    public void onTooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        SkillNet.MsgStats d = GuiStats.data;
        if (d == null || !d.on || !Gear.isGear(s)) {
            return;
        }
        List<String> tip = e.getToolTip();
        int at = Math.min(1, tip.size());
        if (!Gear.rolled(s)) {
            tip.add(at, "\u00a78Quality is rolled when you pick it up");
            return;
        }
        int q = Gear.quality(s);
        boolean relic = Relics.isRelic(s);
        boolean defensive = Gear.isArmor(s) || relic;
        tip.add(at++, Gear.QUALITY_COLOR[q] + Gear.QUALITY[q] + (relic ? " Relic" : (Gear.isArmor(s) ? " Armor" : " Weapon")));
        float[] st = new float[14];
        Gear.addStats(s, st);
        int[] ax = Gear.affixes(s);
        for (int i = 0; i + 1 < ax.length; i += 2) {
            if (ax[i] >= 0 && ax[i] < 14) {
                st[ax[i]] -= (float)ax[i + 1];
            }
        }
        for (int k = 0; k < 14; ++k) {
            if (st[k] == 0.0f) continue;
            tip.add(at++, (st[k] > 0.0f ? "\u00a7a+" : "\u00a7c") + (int)st[k] + " " + Gear.STAT[k]);
        }
        for (int i = 0; i + 1 < ax.length; i += 2) {
            if (ax[i] < 0 || ax[i] >= 14) continue;
            tip.add(at++, "\u00a79\u2727 +" + ax[i + 1] + " " + Gear.STAT[ax[i]] + " \u00a78(affix)");
        }
        int[] fx = Gear.itemEffects(s);
        for (int k = 1; k < 7; ++k) {
            if (fx[k] <= 0) continue;
            tip.add(at++, "\u00a76" + Gear.EFFECT[k] + " " + (k == 5 && !defensive ? 2 * fx[k] : fx[k]) + "%" + (defensive ? " when hit" : (k == 5 ? " on kill" : " on hit")));
        }
        NBTTagList js = Gear.jewels(s);
        for (int i = 0; i < Gear.sockets(s); ++i) {
            if (i < js.tagCount()) {
                NBTTagCompound j = js.getCompoundTagAt(i);
                tip.add(at++, "\u00a7d\u25c6 " + Gear.GRADE[j.getInteger("gr")] + " " + Gear.GEM_NAME[j.getInteger("g")]);
                continue;
            }
            tip.add(at++, "\u00a78\u25c7 Empty socket");
        }
        int[] en = Gear.enchant(s);
        if (en != null) {
            tip.add(at++, "\u00a7b\u2726 " + Gear.enchantName(en[0], en[1]) + "\u00a77: " + (Gear.cursed(en[0]) ? "\u00a7c" : "") + Gear.enchantDesc(en[0], en[1]));
        }
        net.minecraft.nbt.NBTTagCompound eng = Engrave.data(s);
        if (eng != null) {
            tip.add(at++, "\u00a76\u2692 Engraved: \u00a7e" + eng.getString("n") + "\u00a76 (" + Engrave.describe(eng) + ")\u00a78 by " + eng.getString("by"));
            net.minecraft.client.entity.EntityPlayerSP me = net.minecraft.client.Minecraft.getMinecraft().player;
            if (me != null && me.getHeldItemMainhand() == s) {
                for (String h : Engrave.hint(Engrave.arch(me), s)) {
                    tip.add(at++, "\u00a77  " + h);
                }
            }
        }
    }
}

