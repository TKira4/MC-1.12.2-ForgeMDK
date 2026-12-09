/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UABlock;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

public class RelicAltar
extends Block {
    public static final int SHARDS_PER_RELIC = 8;
    public static final int[] COMBINE_COST = new int[]{0, 50, 120, 300, 700};

    public static int rerollCost(int quality) {
        return 60 + 40 * quality;
    }

    public static final int[] REFORGE_COST = new int[]{40, 80, 160, 300};

    /** Material tier of a weapon for reforging: Armory tier, gun tier, legends count as top tier. */
    public static int weaponTier(ItemStack s) {
        if (s.getItem() instanceof ItemGun) {
            return ((ItemGun)s.getItem()).legend.isEmpty() ? GunLogic.tier(s) : 3;
        }
        int[] arm = s.getItem().getRegistryName() == null ? null : Armory.parse(s.getItem().getRegistryName().toString());
        if (arm != null) {
            return Math.max(0, Math.min(3, arm[1]));
        }
        SkillCatalog.Info in = SkillCatalog.identify(s);
        return in != null && !in.legend.isEmpty() ? 3 : 0;
    }

    public static int reforgeCost(ItemStack s) {
        return REFORGE_COST[RelicAltar.weaponTier(s)];
    }

    /** Rerolls a weapon's affixes; 10% chance to also raise its quality by one, up to Exotic. Level and talents stay. */
    public static void reforge(EntityPlayerMP p, int slot) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.RELIC_ALTAR, 8)) {
            return;
        }
        ItemStack s = RelicAltar.at(p, slot);
        if (!Gear.affixable(s) || !Gear.rolled(s)) {
            return;
        }
        boolean free = p.capabilities.isCreativeMode;
        int cost = RelicAltar.reforgeCost(s);
        int shard = -1;
        for (int i = 0; i < p.inventory.getSizeInventory() && !free; ++i) {
            if (p.inventory.getStackInSlot(i).getItem() != ModItems.RELIC_SHARD) continue;
            shard = i;
            break;
        }
        if (!free && shard < 0) {
            p.sendMessage(new TextComponentString("\u00a7cReforging needs 1 Relic Shard."));
            return;
        }
        if (!free && !Coins.spend(p, cost)) {
            p.sendMessage(new TextComponentString("\u00a7cReforging costs " + cost + " Soul Coins."));
            return;
        }
        if (!free) {
            p.inventory.decrStackSize(shard, 1);
        }
        int q = Gear.quality(s);
        boolean up = q < 3 && p.getRNG().nextFloat() < 0.1f;
        if (up) {
            Gear.setQuality(s, q + 1);
        }
        Gear.rollAffixes(s, p.getRNG());
        Fx.at(p.world, Fx.v(6, 1), 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
        Fx.sound(p, "minecraft:block.anvil.use", 0.8f, up ? 1.5f : 1.0f);
        StringBuilder sb = new StringBuilder();
        int[] ax = Gear.affixes(s);
        for (int i = 0; i + 1 < ax.length; i += 2) {
            sb.append(i == 0 ? "" : ", ").append("+").append(ax[i + 1]).append(" ").append(Gear.STAT[ax[i]]);
        }
        p.sendMessage(new TextComponentString("\u00a7dReforged " + s.getDisplayName() + "\u00a7d" + (up ? " and raised it to " + Gear.QUALITY[q + 1] + "!" : ".") + (sb.length() > 0 ? " \u00a79" + sb : " \u00a78(no affix lines at this quality)")));
    }

    public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        ItemStack held = p.getHeldItem(hand);
        if (held.isEmpty() && hand == EnumHand.MAIN_HAND && Stats.on(w)) {
            if (!w.isRemote) {
                SkillNet.NET.sendTo(new SkillNet.MsgOpen(4, ""), (EntityPlayerMP)p);
            }
            return true;
        }
        if (held.getItem() != ModItems.RELIC_SHARD) {
            return false;
        }
        if (!w.isRemote) {
            if (held.getCount() < 8 && !p.capabilities.isCreativeMode) {
                p.sendStatusMessage(new TextComponentString("\u00a778 Relic Shards forge a relic (you hold " + held.getCount() + ")."), true);
                return true;
            }
            if (!p.capabilities.isCreativeMode) {
                held.shrink(8);
            }
            ItemStack r = Relics.random(p.getRNG());
            Gear.roll(r, p.getRNG(), Stats.stats(p)[6]);
            if (!p.inventory.addItemStackToInventory(r)) {
                p.dropItem(r, false);
            }
            Fx.at(w, Fx.v(6, 3), 8, (double)pos.getX() + 0.5, pos.getY() + 1, (double)pos.getZ() + 0.5, 1.0);
            Fx.sound(p, "minecraft:block.enchantment_table.use", 1.0f, 0.8f);
            p.sendStatusMessage(new TextComponentString("\u00a7dThe altar forges " + r.getDisplayName() + "\u00a7d!"), true);
        }
        return true;
    }

    public RelicAltar() {
        super(Material.ROCK);
        this.setHardness(5.0f);
        this.setResistance(1200.0f);
        this.setLightLevel(0.6f);
        this.setHarvestLevel("pickaxe", 2);
    }

    private static ItemStack at(EntityPlayer p, int slot) {
        return slot < 0 || slot >= p.inventory.mainInventory.size() ? ItemStack.EMPTY : p.inventory.getStackInSlot(slot);
    }

    /** Relics, or rolled weapons, can be combined three of a kind into the next quality. */
    public static boolean combinable(ItemStack s) {
        return Gear.rolled(s) && (Relics.isRelic(s) || Gear.affixable(s));
    }

    /** Relics combine with relics, weapons with weapons. */
    public static boolean sameKind(ItemStack a, ItemStack b) {
        return Relics.isRelic(a) == Relics.isRelic(b);
    }

    public static void combine(EntityPlayerMP p, int keep, int a, int b) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.RELIC_ALTAR, 8)) {
            return;
        }
        ItemStack k = RelicAltar.at(p, keep);
        ItemStack x = RelicAltar.at(p, a);
        ItemStack y = RelicAltar.at(p, b);
        if (!(keep != a && keep != b && a != b && RelicAltar.combinable(k) && RelicAltar.combinable(x) && RelicAltar.combinable(y))) {
            return;
        }
        boolean weapon = !Relics.isRelic(k);
        if (!RelicAltar.sameKind(k, x) || !RelicAltar.sameKind(k, y)) {
            p.sendMessage(new TextComponentString("\u00a7cCombine three relics or three weapons, not both."));
            return;
        }
        int q = Gear.quality(k);
        if (q >= 4 || Gear.quality(x) != q || Gear.quality(y) != q) {
            p.sendMessage(new TextComponentString("\u00a7cThe three " + (weapon ? "weapons" : "relics") + " must have the same quality, below Legendary."));
            return;
        }
        int cost = COMBINE_COST[q + 1];
        if (!p.capabilities.isCreativeMode && !Coins.spend(p, cost)) {
            p.sendMessage(new TextComponentString("\u00a7cCombining costs " + cost + " Soul Coins."));
            return;
        }
        for (ItemStack used : new ItemStack[]{x, y}) {
            NBTTagList js = Gear.jewels(used);
            for (int i = 0; i < js.tagCount(); ++i) {
                ItemStack jw = Jewelry.jewel(js.getCompoundTagAt(i));
                if (p.inventory.addItemStackToInventory(jw)) continue;
                p.dropItem(jw, false);
            }
            used.shrink(1);
        }
        Gear.setQuality(k, q + 1);
        if (weapon) {
            Gear.topUpAffixes(k, p.getRNG());
        }
        Fx.at(p.world, Fx.v(6, 1), 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
        Fx.sound(p, "minecraft:block.anvil.use", 0.8f, 1.2f);
        p.sendMessage(new TextComponentString("\u00a7dThe forge raises " + k.getDisplayName() + "\u00a7d to " + Gear.QUALITY[q + 1] + "!"));
    }

    public static void reroll(EntityPlayerMP p, int slot) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.RELIC_ALTAR, 8)) {
            return;
        }
        ItemStack s = RelicAltar.at(p, slot);
        int def = Relics.defOf(s);
        if (def < 0 || !Gear.rolled(s)) {
            return;
        }
        List<Integer> same = Relics.sameKind(def);
        if (same.isEmpty()) {
            p.sendMessage(new TextComponentString("\u00a7cThere is no other relic of this kind."));
            return;
        }
        int cost = RelicAltar.rerollCost(Gear.quality(s));
        if (!p.capabilities.isCreativeMode && !Coins.spend(p, cost)) {
            p.sendMessage(new TextComponentString("\u00a7cRerolling costs " + cost + " Soul Coins."));
            return;
        }
        ItemStack out = new ItemStack(Relics.ITEMS[same.get(p.getRNG().nextInt(same.size()))]);
        out.setTagCompound(s.getTagCompound() == null ? null : s.getTagCompound().copy());
        p.inventory.setInventorySlotContents(slot, out);
        Fx.sound(p, "minecraft:block.enchantment_table.use", 0.8f, 1.0f);
        p.sendMessage(new TextComponentString("\u00a7dThe forge reshapes it into " + out.getDisplayName() + "\u00a7d."));
    }
}

