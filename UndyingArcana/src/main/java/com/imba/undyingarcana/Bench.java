/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UABlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextComponentString;

public final class Bench {
    public static final int UNSOCKET_COST = 20;
    public static final int REAGENTS = 5;
    public static final int[] SOCKET_COST = new int[]{5, 15, 40};
    public static final int[] FUSE_COST = new int[]{0, 40, 120};

    public static ItemStack reagent(int i) {
        switch (i) {
            case 0: {
                return new ItemStack(Items.BLAZE_POWDER);
            }
            case 1: {
                return new ItemStack(Items.IRON_NUGGET);
            }
            case 2: {
                return new ItemStack(Items.SUGAR);
            }
            case 3: {
                return new ItemStack(Items.PRISMARINE_SHARD);
            }
            case 4: {
                return new ItemStack(Items.REDSTONE);
            }
            case 5: {
                return new ItemStack(Items.GLOWSTONE_DUST);
            }
            case 6: {
                return new ItemStack(Items.FLINT);
            }
            case 7: {
                return new ItemStack(Items.DYE, 1, 4);
            }
        }
        return new ItemStack(ModItems.RELIC_SHARD);
    }

    public static int grade(int shards) {
        return shards >= 3 ? 2 : (shards >= 1 ? 1 : 0);
    }

    private Bench() {
    }

    public static int count(EntityPlayer p, ItemStack like) {
        int n = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (!Bench.same(s, like)) continue;
            n += s.getCount();
        }
        return n;
    }

    private static boolean same(ItemStack s, ItemStack like) {
        return !s.isEmpty() && s.getItem() == like.getItem() && (!like.getHasSubtypes() || s.getMetadata() == like.getMetadata());
    }

    public static boolean take(EntityPlayer p, ItemStack like, int n) {
        if (p.capabilities.isCreativeMode) {
            return true;
        }
        if (Bench.count(p, like) < n) {
            return false;
        }
        for (int i = 0; i < p.inventory.getSizeInventory() && n > 0; ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (!Bench.same(s, like)) continue;
            int k = Math.min(n, s.getCount());
            s.shrink(k);
            n -= k;
        }
        return true;
    }

    private static void msg(EntityPlayer p, String s) {
        p.sendMessage(new TextComponentString(s));
    }

    public static void act(EntityPlayerMP p, int op, int a, int[] r) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.JEWELER, 8)) {
            return;
        }
        switch (op) {
            case 0: {
                Bench.cut(p, a, r);
                break;
            }
            case 1: {
                Bench.socket(p, a);
                break;
            }
            case 2: {
                Bench.unsocket(p, a);
                break;
            }
            case 3: {
                Bench.fuse(p, a);
                break;
            }
        }
        p.inventoryContainer.detectAndSendChanges();
    }

    private static void cut(EntityPlayerMP p, int gem, int[] r) {
        ItemStack out;
        int i;
        if (gem < 0 || gem >= Gear.GEM.length || r == null || r.length != 9) {
            return;
        }
        int total = 0;
        for (int v : r) {
            if (v < 0) {
                return;
            }
            total += v;
        }
        if (total != 5) {
            Bench.msg(p, "\u00a7cA jewel needs exactly 5 reagents.");
            return;
        }
        if (gem >= 18 && r[8] < 1) {
            Bench.msg(p, "\u00a7cA legendary gem needs at least 1 Relic Shard.");
            return;
        }
        int gr = Bench.grade(r[8]);
        int cost = Gear.GRADE_COST[gr];
        ItemStack gemStack = new ItemStack(Jewelry.GEMS[gem]);
        if (Bench.count(p, gemStack) < 1 && !p.capabilities.isCreativeMode) {
            Bench.msg(p, "\u00a7cYou have no uncut " + Gear.GEM_NAME[gem] + ".");
            return;
        }
        for (i = 0; i < 9; ++i) {
            if (r[i] <= 0 || Bench.count(p, Bench.reagent(i)) >= r[i] || p.capabilities.isCreativeMode) continue;
            Bench.msg(p, "\u00a7cNot enough " + Bench.reagent(i).getDisplayName() + ".");
            return;
        }
        if (Coins.count(p) < cost && !p.capabilities.isCreativeMode) {
            Bench.msg(p, "\u00a7cCutting a " + Gear.GRADE[gr] + " jewel costs " + cost + " Soul Coins.");
            return;
        }
        Bench.take(p, gemStack, 1);
        for (i = 0; i < 9; ++i) {
            if (r[i] <= 0) continue;
            Bench.take(p, Bench.reagent(i), r[i]);
        }
        Coins.spend(p, cost);
        NBTTagCompound j = new NBTTagCompound();
        j.setInteger("g", gem);
        j.setInteger("gr", gr);
        int[] sec = new int[14];
        for (int i2 = 0; i2 < 8; ++i2) {
            sec[i2] = r[i2] * (gr == 2 ? 2 : 1);
        }
        j.setIntArray("sec", sec);
        if (gr == 2) {
            int dr;
            while ((dr = p.getRNG().nextInt(14)) == Gear.GEM_STAT[gem] || dr >= 8) {
            }
            j.setInteger("dr", dr);
        }
        if (!p.inventory.addItemStackToInventory(out = Jewelry.jewel(j))) {
            p.dropItem(out, false);
        }
        Fx.at(p.world, Fx.v(23, 3), 8, p.posX, p.posY + 1.0, p.posZ, 0.8);
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:block.anvil.use", 0.6f, 1.6f);
        Bench.msg(p, "\u00a7dCut: " + Jewelry.jewelLine(j));
        Quests.recordAction(p, "cut_gem", 1);
    }

    private static void socket(EntityPlayerMP p, int slot) {
        ItemStack gear = p.getHeldItemMainhand();
        if (!Gear.isGear(gear) || !Gear.rolled(gear)) {
            Bench.msg(p, "\u00a7cHold the weapon or armor piece in your main hand.");
            return;
        }
        if (slot < 0 || slot >= p.inventory.getSizeInventory()) {
            return;
        }
        ItemStack js = p.inventory.getStackInSlot(slot);
        NBTTagCompound j = Jewelry.jewelData(js);
        if (j == null) {
            return;
        }
        NBTTagList list = Gear.tag(gear).getTagList("j", 10);
        if (list.tagCount() >= Gear.sockets(gear)) {
            Bench.msg(p, "\u00a7cNo free socket on this item.");
            return;
        }
        if (j.getInteger("g") >= 18) {
            for (int i = 0; i < list.tagCount(); ++i) {
                if (list.getCompoundTagAt(i).getInteger("g") < 18) continue;
                Bench.msg(p, "\u00a7cOnly one legendary jewel per item.");
                return;
            }
        }
        int fee = SOCKET_COST[Math.max(0, Math.min(2, j.getInteger("gr")))];
        if (!p.capabilities.isCreativeMode && !Coins.spend(p, fee)) {
            Bench.msg(p, "\u00a7cPutting this jewel in costs " + fee + " Soul Coins.");
            return;
        }
        list.appendTag(j);
        Gear.tag(gear).setTag("j", list);
        js.shrink(1);
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:block.end_portal_frame.fill", 1.0f, 1.2f);
        Quests.recordAction(p, "socket_gem", 1);
    }

    private static void unsocket(EntityPlayerMP p, int idx) {
        ItemStack gear = p.getHeldItemMainhand();
        NBTTagList list = Gear.jewels(gear);
        if (idx < 0 || idx >= list.tagCount()) {
            return;
        }
        if (!Coins.spend(p, 20)) {
            Bench.msg(p, "\u00a7cTaking a jewel out costs 20 Soul Coins.");
            return;
        }
        NBTTagCompound j = list.getCompoundTagAt(idx);
        list.removeTag(idx);
        Gear.tag(gear).setTag("j", list);
        ItemStack out = Jewelry.jewel(j);
        if (!p.inventory.addItemStackToInventory(out)) {
            p.dropItem(out, false);
        }
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.item.pickup", 1.0f, 0.8f);
    }

    public static List<Integer> fuseSet(EntityPlayer p, int a) {
        if (a < 0 || a >= p.inventory.getSizeInventory()) {
            return null;
        }
        NBTTagCompound j = Jewelry.jewelData(p.inventory.getStackInSlot(a));
        if (j == null || j.getInteger("gr") >= 2) {
            return null;
        }
        ArrayList<Integer> out = new ArrayList<Integer>();
        out.add(a);
        for (int i = 0; i < p.inventory.getSizeInventory() && out.size() < 3; ++i) {
            NBTTagCompound o;
            NBTTagCompound nBTTagCompound = o = i == a ? null : Jewelry.jewelData(p.inventory.getStackInSlot(i));
            if (o == null || o.getInteger("g") != j.getInteger("g") || o.getInteger("gr") != j.getInteger("gr")) continue;
            out.add(i);
        }
        return out.size() == 3 ? out : null;
    }

    public static NBTTagCompound fused(EntityPlayer p, List<Integer> set, Random r) {
        int v;
        NBTTagCompound first = Jewelry.jewelData(p.inventory.getStackInSlot(set.get(0)));
        int gr = first.getInteger("gr") + 1;
        int[] best = new int[14];
        for (int slot : set) {
            int[] o = Jewelry.jewelData(p.inventory.getStackInSlot(slot)).getIntArray("sec");
            for (int i = 0; i < Math.min(o.length, best.length); ++i) {
                best[i] = Math.max(best[i], o[i]);
            }
        }
        int[] sec = new int[14];
        int capEach = gr == 2 ? 3 : 2;
        int budget = gr == 2 ? 6 : 4;
        for (int pick = 0; pick < 2 && budget > 0; budget -= v, ++pick) {
            int top = -1;
            for (int i = 0; i < best.length; ++i) {
                if (sec[i] != 0 || best[i] <= 0 || top >= 0 && best[i] <= best[top]) continue;
                top = i;
            }
            if (top < 0) break;
            sec[top] = v = Math.min(budget, Math.min(capEach, gr == 2 ? best[top] + 1 : best[top]));
        }
        NBTTagCompound j = new NBTTagCompound();
        j.setInteger("g", first.getInteger("g"));
        j.setInteger("gr", gr);
        j.setIntArray("sec", sec);
        if (gr == 2 && r != null) {
            int dr;
            while ((dr = r.nextInt(14)) == Gear.GEM_STAT[first.getInteger("g")] || dr >= 8) {
            }
            j.setInteger("dr", dr);
        }
        return j;
    }

    private static void fuse(EntityPlayerMP p, int a) {
        List<Integer> set = Bench.fuseSet(p, a);
        if (set == null) {
            Bench.msg(p, "\u00a7cFusing needs three jewels of the same gem and grade (not Perfect).");
            return;
        }
        NBTTagCompound j = Bench.fused(p, set, p.getRNG());
        int cost = FUSE_COST[j.getInteger("gr")];
        if (!p.capabilities.isCreativeMode && !Coins.spend(p, cost)) {
            Bench.msg(p, "\u00a7cFusing into a " + Gear.GRADE[j.getInteger("gr")] + " jewel costs " + cost + " Soul Coins.");
            return;
        }
        for (int slot : set) {
            p.inventory.getStackInSlot(slot).shrink(1);
        }
        ItemStack out = Jewelry.jewel(j);
        if (!p.inventory.addItemStackToInventory(out)) {
            p.dropItem(out, false);
        }
        Fx.at(p.world, Fx.v(23, 2), 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:block.enchantment_table.use", 0.8f, 1.4f);
        Bench.msg(p, "\u00a7dFused: " + Jewelry.jewelLine(j));
    }
}

