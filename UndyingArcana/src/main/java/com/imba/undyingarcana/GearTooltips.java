/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.google.common.collect.Multimap;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.GuiStats;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillNet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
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
        String smith = Gear.tag(s).getString("by");
        if (!smith.isEmpty()) {
            tip.add(at++, "\u00a77Forged by " + smith + " \u00a78(" + Smithing.GRADE[Smithing.grade((float)Gear.tag(s).getInteger("fs") / 100.0f)] + " work)");
        }
        float[] st = new float[14];
        Gear.addStats(s, st);
        int[] ax = Gear.affixes(s);
        for (int i = 0; i + 1 < ax.length; i += 2) {
            if (ax[i] >= 0 && ax[i] < 14) {
                st[ax[i]] -= (float)ax[i + 1];
            }
        }
        boolean shift = GuiScreen.isShiftKeyDown();
        boolean anyStat = false;
        for (int k = 0; k < 14; ++k) {
            if (st[k] == 0.0f) continue;
            anyStat = true;
            String line = (st[k] > 0.0f ? "\u00a7a+" : "\u00a7c") + (int)st[k] + " " + Gear.STAT[k];
            if (shift && k < Gear.STAT_HELP.length) {
                line += " \u00a78(" + Gear.STAT_HELP[k] + ")";
            }
            tip.add(at++, line);
        }
        for (int i = 0; i + 1 < ax.length; i += 2) {
            if (ax[i] < 0 || ax[i] >= 14) continue;
            anyStat = true;
            String line = "\u00a79\u2727 +" + ax[i + 1] + " " + Gear.STAT[ax[i]] + " \u00a78(affix)";
            if (shift && ax[i] < Gear.STAT_HELP.length) {
                line += " \u00a77- " + Gear.STAT_HELP[ax[i]];
            }
            tip.add(at++, line);
        }
        if (anyStat && !shift) {
            tip.add(at++, "\u00a78[Shift] show stat effects");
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
        if (!relic) {
            addCompare(s, tip, at, shift);
        }
    }

    private static void addCompare(ItemStack s, List<String> tip, int at, boolean shift) {
        EntityPlayerSP me = Minecraft.getMinecraft().player;
        if (me == null) {
            return;
        }
        ItemStack eq;
        if (Gear.isArmor(s) && s.getItem() instanceof ItemArmor) {
            EntityEquipmentSlot slot = ((ItemArmor) s.getItem()).armorType;
            eq = me.getItemStackFromSlot(slot);
        } else if (Gear.isWeapon(s)) {
            eq = me.getHeldItemMainhand();
        } else {
            return;
        }
        if (eq.isEmpty() || eq == s || ItemStack.areItemStacksEqual(eq, s)) {
            return;
        }
        if (Gear.isArmor(s) && !Gear.isArmor(eq)) {
            return;
        }
        if (Gear.isWeapon(s) && !Gear.isArmor(s) && !Gear.isWeapon(eq)) {
            return;
        }
        List<String> pos = new ArrayList<String>();
        List<String> neg = new ArrayList<String>();
        // Vanilla base Armor / Attack Damage comparison
        if (Gear.isArmor(s) && s.getItem() instanceof ItemArmor && eq.getItem() instanceof ItemArmor) {
            ItemArmor aNew = (ItemArmor) s.getItem();
            ItemArmor aOld = (ItemArmor) eq.getItem();
            int dArm = aNew.damageReduceAmount - aOld.damageReduceAmount;
            if (dArm > 0) pos.add("\u00a7a+" + dArm + " Armor");
            else if (dArm < 0) neg.add("\u00a7c" + dArm + " Armor");
            float dTough = aNew.toughness - aOld.toughness;
            if (dTough >= 0.1f) pos.add("\u00a7a+" + fmt1(dTough) + " Toughness");
            else if (dTough <= -0.1f) neg.add("\u00a7c" + fmt1(dTough) + " Toughness");
        } else {
            double dDmg = baseAttack(s) - baseAttack(eq);
            if (dDmg >= 0.1) pos.add("\u00a7a+" + fmt1((float) dDmg) + " Base Dmg");
            else if (dDmg <= -0.1) neg.add("\u00a7c" + fmt1((float) dDmg) + " Base Dmg");
        }
        // Mod 14-stat delta (includes quality, affixes, and socketed jewels)
        float[] sn = new float[14];
        float[] so = new float[14];
        Gear.addStats(s, sn);
        if (Gear.rolled(eq)) {
            Gear.addStats(eq, so);
        }
        for (int k = 0; k < 14; ++k) {
            int diff = Math.round(sn[k] - so[k]);
            if (diff > 0) pos.add("\u00a7a+" + diff + " " + Gear.STAT[k]);
            else if (diff < 0) neg.add("\u00a7c" + diff + " " + Gear.STAT[k]);
        }
        // Socket count delta
        int dSock = Gear.sockets(s) - (Gear.rolled(eq) ? Gear.sockets(eq) : 0);
        if (dSock > 0) pos.add("\u00a7a+" + dSock + " Socket" + (dSock > 1 ? "s" : ""));
        else if (dSock < 0) neg.add("\u00a7c" + dSock + " Socket" + (dSock < -1 ? "s" : ""));

        List<String> all = new ArrayList<String>(pos.size() + neg.size());
        all.addAll(pos);
        all.addAll(neg);
        tip.add(at++, "\u00a78\u2500\u2500 \u00a77vs Equipped \u00a78\u2500\u2500");
        if (all.isEmpty()) {
            tip.add(at++, "\u00a78Same stats as equipped");
            return;
        }
        int limit = shift ? all.size() : Math.min(5, all.size());
        for (int i = 0; i < limit; ++i) {
            tip.add(at++, " " + all.get(i));
        }
        if (all.size() > limit) {
            tip.add(at++, " \u00a78+" + (all.size() - limit) + " more ([Shift])");
        }
    }

    private static double baseAttack(ItemStack s) {
        Multimap<String, AttributeModifier> map = s.getAttributeModifiers(EntityEquipmentSlot.MAINHAND);
        double sum = 0.0;
        for (AttributeModifier mod : map.get(SharedMonsterAttributes.ATTACK_DAMAGE.getName())) {
            if (mod.getOperation() == 0) {
                sum += mod.getAmount();
            }
        }
        return sum;
    }

    private static String fmt1(float v) {
        return Math.abs(v - Math.round(v)) < 0.05f ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v);
    }
}

