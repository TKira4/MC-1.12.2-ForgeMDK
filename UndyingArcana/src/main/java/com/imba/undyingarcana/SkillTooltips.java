/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillKeys;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class SkillTooltips {
    private static String f1(double v) {
        return String.format("%.1f", v);
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent e) {
        ItemStack stack = e.getItemStack();
        SkillCatalog.Info in = SkillCatalog.identify(stack);
        if (in == null) {
            return;
        }
        List<String> tip = e.getToolTip();
        if ("wraps".equals(in.type)) {
            tip.add("\u00a76Martial Hand Wraps \u00a77(+2%/STR scaling, Sneak+RClick cycles Martial Styles)");
            if (e.getEntityPlayer() != null) {
                int st = Martial.style(e.getEntityPlayer());
                in = new SkillCatalog.Info(in.id, "fist_" + Martial.ID[st], in.mat, in.legend);
            }
        } else if ("gauntlets".equals(in.type) || "claws".equals(in.type)) {
            boolean mMode = Martial.usesStyleMoves(stack);
            tip.add(mMode ? "\u00a76Mode: Martial Style \u00a78(Sneak+RClick for Weapon Moves)" : "\u00a7bMode: Weapon Moves \u00a78(Sneak+RClick for Martial Style)");
            if (mMode && e.getEntityPlayer() != null) {
                int st = Martial.style(e.getEntityPlayer());
                in = new SkillCatalog.Info(in.id, "fist_" + Martial.ID[st], in.mat, in.legend);
            }
        }
        String word = in.isRanged() ? "Archery" : (in.isWand() ? "Magic" : ("fist".equals(in.family) ? "Strength" : "Attack"));
        float tier = SkillCatalog.tierDamage(in.mat);
        float cdm = SkillCatalog.tierCooldown(in.mat);
        double[] q = SkillCatalog.quickStats(in);
        double[] h = SkillCatalog.heavyStats(in.type);
        double[] a = SkillCatalog.artStats(in);
        boolean shift = GuiScreen.isShiftKeyDown();
        tip.add("\u00a7b[" + SkillKeys.label(0) + "] " + SkillCatalog.quickName(in) + (in.legend.isEmpty() ? " \u00a78(" + word + " " + 4 + ")" : ""));
        if (shift) {
            tip.add("\u00a77  " + SkillCatalog.quickDesc(in));
            tip.add("\u00a78  Damage " + SkillTooltips.f1(q[0] * (double)tier) + ", cooldown " + SkillTooltips.f1(q[2] * (double)cdm / 20.0) + "s");
        }
        tip.add("\u00a76[" + SkillKeys.label(1) + "] " + SkillCatalog.heavyName(in.type) + " \u00a78(hold to charge)");
        if (shift) {
            tip.add("\u00a77  " + SkillCatalog.heavyDesc(in.type));
            tip.add("\u00a78  " + (h[0] > 0.0 ? "Damage " + SkillTooltips.f1(h[0] * (double)tier) + ", " : "") + "cooldown " + SkillTooltips.f1(h[2] * (double)cdm / 20.0) + "s, charge " + SkillTooltips.f1((double)SkillCatalog.chargeTicks(in.type) / 20.0) + "s (II x1.5, III x2: +15% / +33%)");
        }
        tip.add("\u00a7d[" + SkillKeys.label(2) + "] " + SkillCatalog.artName(in) + (in.legend.isEmpty() ? " \u00a78(" + word + " " + 16 + ")" : ""));
        if (shift) {
            tip.add("\u00a77  " + SkillCatalog.artDesc(in));
            tip.add("\u00a78  Damage " + SkillTooltips.f1(a[0] * (double)tier) + (a[0] < 6.0 ? " per hit" : "") + ", cooldown " + SkillTooltips.f1(a[2] * (double)cdm / 20.0) + "s");
            tip.add("\u00a78Material: " + SkillCatalog.tierColor(in.mat) + in.mat + " \u00a78(x" + tier + " damage)");
        } else {
            tip.add("\u00a78Hold \u00a7eShift\u00a78 for skill details");
        }
    }
}

