/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UndyingArcana;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class Jewelry {
    public static final Item[] GEMS = new Item[Gear.GEM.length];
    public static final Item[] JEWELS = new Item[Gear.GEM.length];
    public static Item SCROLL;
    public static Item CLEANSING;
    public static Item REFORGE;

    private Jewelry() {
    }

    static void register(List<Item> all) {
        for (int i = 0; i < Gear.GEM.length; ++i) {
            Jewelry.GEMS[i] = Jewelry.named(new ItemGem(i), "gem_" + Gear.GEM[i], 64, all);
            Jewelry.JEWELS[i] = Jewelry.named(new ItemJewel(i), "jewel_" + Gear.GEM[i], 1, all);
        }
        SCROLL = Jewelry.named(new ItemEnchantScroll(), "enchant_scroll", 1, all);
        CLEANSING = Jewelry.named(new ItemUtilityScroll(false), "scroll_cleansing", 16, all);
        REFORGE = Jewelry.named(new ItemUtilityScroll(true), "scroll_reforge", 16, all);
        Magic.GRIMOIRE = Jewelry.named(new Magic.ItemGrimoire(), "grimoire", 1, all);
        Magic.PAGE = Jewelry.named(new Magic.ItemSpellPage(), "spell_blueprint", 1, all);
        SpellArts.SCROLL = Jewelry.named(new SpellArts.ItemArcaneScroll(), "arcane_scroll", 16, all);
        Power.MANA_POTION = Jewelry.named(new Power.ItemManaPotion(), "mana_potion", 16, all);
    }

    private static Item named(Item item, String name, int stack, List<Item> all) {
        item.setRegistryName("undyingarcana", name);
        item.setUnlocalizedName("undyingarcana." + name);
        item.setCreativeTab(UndyingArcana.TAB);
        item.setMaxStackSize(stack);
        all.add(item);
        return item;
    }

    public static int gemOf(ItemStack s) {
        for (int i = 0; i < GEMS.length; ++i) {
            if (s.getItem() != GEMS[i]) continue;
            return i;
        }
        return -1;
    }

    public static ItemStack jewel(NBTTagCompound j) {
        ItemStack s = new ItemStack(JEWELS[j.getInteger("g")]);
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("jw", j.copy());
        s.setTagCompound(t);
        return s;
    }

    public static NBTTagCompound jewelData(ItemStack s) {
        if (!(s.getItem() instanceof ItemJewel)) {
            return null;
        }
        NBTTagCompound d = s.hasTagCompound() ? s.getTagCompound().getCompoundTag("jw").copy() : new NBTTagCompound();
        d.setInteger("g", ((ItemJewel)s.getItem()).gem);
        return d;
    }

    public static String jewelLine(NBTTagCompound j) {
        int g = j.getInteger("g");
        int gr = j.getInteger("gr");
        float[] st = new float[14];
        Gear.jewelStats(j, st);
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < 14; ++k) {
            if (st[k] == 0.0f) continue;
            sb.append(sb.length() > 0 ? ", " : "").append(st[k] > 0.0f ? "+" : "").append((int)st[k]).append(' ').append(Gear.STAT[k]);
        }
        if (Gear.GEM_EFFECT[g] > 0) {
            String fx = g >= 18 ? Gear.EFFECT[Gear.GEM_EFFECT[g]] : Gear.EFFECT[Gear.GEM_EFFECT[g]] + " " + Gear.EFFECT_CHANCE[Math.max(0, Math.min(2, gr))] + "%";
            sb.insert(0, sb.length() > 0 ? fx + ", " : fx);
        }
        return Gear.GRADE[gr] + " " + Gear.GEM_NAME[g] + ": " + sb;
    }

    static String effectText(int gem, int gr) {
        int g = Math.max(0, Math.min(2, gr));
        int c = Gear.EFFECT_CHANCE[g];
        switch (Gear.GEM_EFFECT[gem]) {
            case 1: {
                return "Weapon: " + c + "% to burn on hit. Armor: burns attackers.";
            }
            case 2: {
                return "Weapon: " + c + "% to slow on hit. Armor: slows attackers.";
            }
            case 3: {
                return "Weapon: " + c + "% chain lightning. Armor: shocks attackers.";
            }
            case 4: {
                return "Weapon: " + c + "% to poison on hit. Armor: poisons attackers.";
            }
            case 5: {
                return "Weapon: " + 2 * c + "% on kill: heal 3 and a Soul Coin. Armor: " + c + "% absorption when hit.";
            }
            case 6: {
                return "Weapon: " + c + "% to pull nearby enemies to the target. Armor: " + c + "% to blast attackers away.";
            }
        }
        return "";
    }

    public static class ItemUtilityScroll
    extends Item {
        final boolean reforge;

        ItemUtilityScroll(boolean reforge) {
            this.reforge = reforge;
        }

        public boolean hasEffect(ItemStack s) {
            return true;
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            tip.add(this.reforge ? "\u00a77Rerolls the quality of a weapon or armor piece." : "\u00a77Removes the enchant (cursed ones too).");
            tip.add(this.reforge ? "\u00a78Jewels stay; extra ones come back if sockets drop." : "\u00a78The item keeps its quality and jewels.");
            tip.add("\u00a78Item in the off hand, scroll in the main hand, right-click.");
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            boolean legend;
            ItemStack scroll = p.getHeldItem(hand);
            ItemStack gear = p.getHeldItemOffhand();
            if (hand != EnumHand.MAIN_HAND) {
                return new ActionResult<ItemStack>(EnumActionResult.PASS, scroll);
            }
            boolean bl = legend = gear.getItem().getRegistryName() != null && gear.getItem().getRegistryName().getResourcePath().startsWith("legend_");
            if (!Gear.isGear(gear) || !Gear.rolled(gear) || this.reforge && (Relics.isRelic(gear) || legend) || !this.reforge && Gear.enchant(gear) == null) {
                if (!w.isRemote) {
                    p.sendMessage(new TextComponentString(this.reforge ? "\u00a7cHold a non-legendary weapon or armor piece in your off hand (use Relic Forge for relics)." : "\u00a7cHold an enchanted weapon or armor piece in your off hand."));
                }
                return new ActionResult<ItemStack>(EnumActionResult.FAIL, scroll);
            }
            if (!w.isRemote) {
                NBTTagCompound tag = Gear.tag(gear);
                if (this.reforge) {
                    tag.removeTag("q");
                    Gear.roll(gear, p.getRNG(), Stats.stats(p)[6]);
                    NBTTagList list = tag.getTagList("j", 10);
                    while (list.tagCount() > Gear.sockets(gear)) {
                        ItemStack back = Jewelry.jewel(list.getCompoundTagAt(list.tagCount() - 1));
                        list.removeTag(list.tagCount() - 1);
                        if (p.inventory.addItemStackToInventory(back)) continue;
                        p.dropItem(back, false);
                    }
                    tag.setTag("j", list);
                    int q = Gear.quality(gear);
                    p.sendMessage(new TextComponentString("\u00a7eReforged: " + Gear.QUALITY_COLOR[q] + Gear.QUALITY[q]));
                } else {
                    tag.removeTag("e");
                    p.sendMessage(new TextComponentString("\u00a7eThe enchant fades."));
                }
                if (!p.capabilities.isCreativeMode) {
                    scroll.shrink(1);
                }
                Fx.at(w, Fx.v(23, 3), 12, p.posX, p.posY + 1.0, p.posZ, 0.8);
                Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:block.anvil.use", 0.6f, 1.4f);
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, scroll);
        }
    }

    public static class ItemGem
    extends Item {
        final int gem;

        ItemGem(int gem) {
            this.gem = gem;
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            if (Gear.GEM_STAT[this.gem] >= 0) {
                tip.add("\u00a77Main stat: \u00a7a" + Gear.STAT[Gear.GEM_STAT[this.gem]] + " \u00a78(" + Gear.STAT_HELP[Gear.GEM_STAT[this.gem]] + " each)");
                tip.add("\u00a78Rough +" + Gear.GRADE_MAIN[0] + ", Fine +" + Gear.GRADE_MAIN[1] + ", Perfect +" + Gear.GRADE_MAIN[2]);
            } else {
                tip.add("\u00a76" + Jewelry.effectText(this.gem, 0).replace(Gear.EFFECT_CHANCE[0] + "%", "10-20%"));
            }
            if (this.gem >= 18) {
                tip.add("\u00a76Legendary: one per item, cutting needs a Relic Shard.");
            }
            tip.add("\u00a78Cut it at the Jeweler's Bench.");
        }

        public boolean hasEffect(ItemStack s) {
            return this.gem >= 18;
        }
    }

    public static class ItemEnchantScroll
    extends Item {
        ItemEnchantScroll() {
            this.addPropertyOverride(new ResourceLocation("undyingarcana", "cursed"), (s, w, e) -> Gear.cursed(ItemEnchantScroll.kind(s)) ? 1.0f : 0.0f);
        }

        public static ItemStack of(int kind, int tier) {
            ItemStack s = new ItemStack(SCROLL);
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("k", kind);
            t.setInteger("t", tier);
            s.setTagCompound(t);
            return s;
        }

        static int kind(ItemStack s) {
            return s.hasTagCompound() ? Math.max(0, Math.min(Gear.ENCHANT.length - 1, s.getTagCompound().getInteger("k"))) : 0;
        }

        private static int tier(ItemStack s) {
            return s.hasTagCompound() ? Math.max(1, Math.min(3, s.getTagCompound().getInteger("t"))) : 1;
        }

        public String getItemStackDisplayName(ItemStack s) {
            int k = ItemEnchantScroll.kind(s);
            return Gear.cursed(k) ? "\u00a74Cursed Scroll of " + Gear.ENCHANT[k] : "\u00a7bScroll of " + Gear.ENCHANT[k] + " " + (new String[]{"I", "II", "III"})[ItemEnchantScroll.tier(s) - 1];
        }

        public boolean hasEffect(ItemStack s) {
            return true;
        }

        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
            if (this.isInCreativeTab(tab)) {
                for (int k = 0; k < Gear.ENCHANT.length; ++k) {
                    for (int t = 1; t <= (Gear.cursed(k) ? 1 : 3); ++t) {
                        items.add(ItemEnchantScroll.of(k, t));
                    }
                }
            }
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            int k = ItemEnchantScroll.kind(s);
            tip.add((Gear.cursed(k) ? "\u00a7c" : "\u00a77") + Gear.enchantDesc(k, ItemEnchantScroll.tier(s)));
            tip.add("\u00a78For " + (Gear.ENCHANT_ARMOR[k] ? "armor" : "weapons") + ". Hold the item in your off hand,");
            tip.add("\u00a78the scroll in your main hand, and right-click. Replaces the old enchant.");
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            boolean ok;
            ItemStack scroll = p.getHeldItem(hand);
            if (hand != EnumHand.MAIN_HAND) {
                return new ActionResult<ItemStack>(EnumActionResult.PASS, scroll);
            }
            ItemStack gear = p.getHeldItemOffhand();
            int k = ItemEnchantScroll.kind(scroll);
            boolean bl = ok = Gear.ENCHANT_ARMOR[k] ? Gear.isArmor(gear) : Gear.isWeapon(gear);
            if (!ok) {
                if (!w.isRemote) {
                    p.sendMessage(new TextComponentString("\u00a7cHold " + (Gear.ENCHANT_ARMOR[k] ? "an armor piece" : "a weapon") + " in your off hand."));
                }
                return new ActionResult<ItemStack>(EnumActionResult.FAIL, scroll);
            }
            if (!w.isRemote) {
                NBTTagCompound e = new NBTTagCompound();
                e.setInteger("k", k);
                e.setInteger("t", ItemEnchantScroll.tier(scroll));
                Gear.tag(gear).setTag("e", e);
                if (!p.capabilities.isCreativeMode) {
                    scroll.shrink(1);
                }
                Fx.at(w, 20, 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
                Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:block.enchantment_table.use", 1.0f, 1.0f);
                p.sendMessage(new TextComponentString("\u00a7b" + gear.getDisplayName() + " now has " + Gear.enchantName(k, ItemEnchantScroll.tier(scroll)) + "\u00a7b."));
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, scroll);
        }
    }

    public static class ItemJewel
    extends Item {
        final int gem;

        ItemJewel(int gem) {
            this.gem = gem;
        }

        public String getItemStackDisplayName(ItemStack s) {
            NBTTagCompound d = Jewelry.jewelData(s);
            return "\u00a7d" + Gear.GRADE[d.getInteger("gr")] + " " + Gear.GEM_NAME[this.gem] + " Jewel";
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            NBTTagCompound d = Jewelry.jewelData(s);
            float[] st = new float[14];
            Gear.jewelStats(d, st);
            for (int k = 0; k < 14; ++k) {
                if (st[k] == 0.0f) continue;
                tip.add((st[k] > 0.0f ? "\u00a7a+" : "\u00a7c") + (int)st[k] + " " + Gear.STAT[k]);
            }
            if (Gear.GEM_EFFECT[this.gem] > 0) {
                tip.add("\u00a76" + Jewelry.effectText(this.gem, d.getInteger("gr")));
            }
            tip.add("\u00a78Put it in a socket at the Jeweler's Bench.");
        }
    }
}

