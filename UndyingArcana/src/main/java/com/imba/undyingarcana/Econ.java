/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 */
package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.imba.undyingarcana.Armory;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.RelicAltar;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.Shop;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UABlock;
import com.imba.undyingarcana.UndyingArcana;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Econ {
    private static final Gson GSON = new Gson();
    public static final int REPAIR_HELD = 0;
    public static final int REPAIR_ALL = 1;
    public static final int WARD = 2;
    public static final int RECALL = 3;
    public static final int CLEANSE = 4;
    public static final int WARD_COST = 150;
    public static final int RECALL_COST = 25;
    public static final int CLEANSE_COST = 90;
    public static Item RECALL_SCROLL;
    public static final String[] BLESSING;
    public static final String[] BLESSING_DESC;
    public static final int[] GOAL;
    public static final int BLESS_TICKS = 72000;

    private Econ() {
    }

    public static List<MarketOffer> market(EntityPlayer p) {
        long day = p.world.getWorldTime() / 24000L;
        Random r = new Random(p.world.getSeed() ^ day * 25214903917L);
        ArrayList<MarketOffer> out = new ArrayList<MarketOffer>();
        NBTTagCompound d = Stats.data(p);
        int mask = d.getLong("bm_day") == day ? d.getInteger("bm_bought") : 0;
        HashSet<String> used = new HashSet<String>();
        for (int i = 0; i < 4; ++i) {
            MarketOffer o = new MarketOffer();
            for (int tries = 0; tries < 12; ++tries) {
                switch ((i + r.nextInt(6)) % 6) {
                    case 0: {
                        int q = 2 + r.nextInt(3);
                        o.item = "relic:" + Relics.shopDef(r).id + ":" + q;
                        o.rarity = q - 2;
                        o.price = (new int[]{650, 1000, 1600})[q - 2];
                        break;
                    }
                    case 1: {
                        o.item = "arcane:" + r.nextInt(SpellArts.ART.length);
                        o.rarity = 1;
                        o.price = 220;
                        break;
                    }
                    case 2: {
                        o.item = "undyingarcana:gem_" + Gear.GEM[18 + r.nextInt(Gear.GEM.length - 18)];
                        o.rarity = 2;
                        o.price = 800;
                        break;
                    }
                    case 3: {
                        o.item = "undyingarcana:sigil_" + ModItems.BOSSES[r.nextInt(ModItems.BOSSES.length - 1)];
                        o.rarity = 0;
                        o.price = 400;
                        break;
                    }
                    case 4: {
                        o.item = "manual:" + (1 + r.nextInt(Martial.ID.length - 1));
                        o.rarity = 1;
                        o.price = 180;
                        break;
                    }
                    default: {
                        o.item = "undyingarcana:arm_" + Armory.TYPE[r.nextInt(Armory.TYPE.length)] + "_arcane";
                        o.rarity = 1;
                        o.price = 750;
                    }
                }
                if (used.add(o.item)) break;
            }
            o.owned = (mask & 1 << i) != 0;
            o.price = RelicFx.price(p, o.price);
            out.add(o);
        }
        return out;
    }

    public static int restock(World w) {
        return (int)(24000L - w.getWorldTime() % 24000L);
    }

    static void buyMarket(EntityPlayerMP p, int i) {
        List<MarketOffer> m = Econ.market(p);
        if (i < 0 || i >= m.size() || m.get((int)i).owned) {
            return;
        }
        MarketOffer o = m.get(i);
        if (!Coins.spend(p, o.price)) {
            p.sendStatusMessage(new TextComponentString("\u00a7cYou need " + o.price + " Soul Coins."), true);
            return;
        }
        NBTTagCompound d = Stats.data(p);
        long day = p.world.getWorldTime() / 24000L;
        if (d.getLong("bm_day") != day) {
            d.setLong("bm_day", day);
            d.setInteger("bm_bought", 0);
        }
        d.setInteger("bm_bought", d.getInteger("bm_bought") | 1 << i);
        Econ.give(p, Shop.stack(o.item));
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.villager.yes", 0.8f, 0.9f);
    }

    static void give(EntityPlayer p, ItemStack s) {
        if (!s.isEmpty() && !p.inventory.addItemStackToInventory(s)) {
            p.dropItem(s, false);
        }
        p.inventoryContainer.detectAndSendChanges();
    }

    private static int repairCost(ItemStack s) {
        if (s.isEmpty() || !s.isItemStackDamageable() || s.getItemDamage() <= 0) {
            return 0;
        }
        return Math.max(1, Math.round((float)s.getItemDamage() * 0.14f * (1.0f + 0.15f * (float)Gear.quality(s))));
    }

    public static int[] services(EntityPlayer p) {
        int all = Econ.repairCost(p.getHeldItemMainhand());
        for (ItemStack a : p.getArmorInventoryList()) {
            all += Econ.repairCost(a);
        }
        int[] e = Gear.enchant(p.getHeldItemMainhand());
        return new int[]{RelicFx.price(p, Econ.repairCost(p.getHeldItemMainhand())), RelicFx.price(p, all), Stats.data(p).getBoolean("ward") ? 0 : RelicFx.price(p, 150), RelicFx.price(p, 25), e != null && Gear.cursed(e[0]) ? RelicFx.price(p, 90) : -1};
    }

    static void service(EntityPlayerMP p, int s) {
        int[] c = Econ.services(p);
        if (s < 0 || s > 4 || c[s] <= 0) {
            return;
        }
        if (!Coins.spend(p, c[s])) {
            p.sendStatusMessage(new TextComponentString("\u00a7cYou need " + c[s] + " Soul Coins."), true);
            return;
        }
        switch (s) {
            case 0: {
                ItemStack held = p.getHeldItemMainhand();
                if (!held.isItemStackDamageable()) break;
                held.setItemDamage(0);
                break;
            }
            case 1: {
                ItemStack held = p.getHeldItemMainhand();
                if (held.isItemStackDamageable()) {
                    held.setItemDamage(0);
                }
                for (ItemStack a : p.getArmorInventoryList()) {
                    if (!a.isItemStackDamageable()) continue;
                    a.setItemDamage(0);
                }
                break;
            }
            case 2: {
                Stats.data(p).setBoolean("ward", true);
                p.sendMessage(new TextComponentString("\u00a7bSoul Ward: your next death keeps your hotbar, relics and coins."));
                break;
            }
            case 3: {
                Econ.give(p, new ItemStack(RECALL_SCROLL));
                break;
            }
            default: {
                Gear.tag(p.getHeldItemMainhand()).removeTag("e");
            }
        }
        p.inventoryContainer.detectAndSendChanges();
        Fx.sound(p.world, p.posX, p.posY, p.posZ, s <= 1 ? "minecraft:block.anvil.use" : "minecraft:entity.villager.yes", 0.7f, 1.1f);
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (!(t instanceof EntityPlayerMP) || t.world.isRemote || !Stats.on(t.world)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)t;
        if (p.world.getGameRules().getBoolean("keepInventory") || p.capabilities.isCreativeMode) {
            return;
        }
        NBTTagCompound d = Stats.data(p);
        if (d.getBoolean("ward")) {
            d.setBoolean("ward", false);
            d.setBoolean("ward_now", true);
            NBTTagList hot = new NBTTagList();
            for (int i = 0; i < 9; ++i) {
                ItemStack s = (ItemStack)p.inventory.mainInventory.get(i);
                if (s.isEmpty()) continue;
                NBTTagCompound c = s.writeToNBT(new NBTTagCompound());
                c.setInteger("Slot", i);
                hot.appendTag(c);
                p.inventory.mainInventory.set(i, ItemStack.EMPTY);
            }
            d.setTag("ward_hotbar", hot);
            p.sendMessage(new TextComponentString("\u00a7bYour Soul Ward breaks: hotbar, relics and coins are kept."));
            return;
        }
        int lose = Coins.balance(p) / 10;
        if (lose > 0) {
            Coins.spend(p, lose);
            p.sendMessage(new TextComponentString("\u00a7cYou lost " + lose + " Soul Coins (10%)."));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        EntityPlayer p = e.player;
        if (p.world.isRemote) {
            return;
        }
        NBTTagCompound d = Stats.data(p);
        d.removeTag("ward_now");
        NBTTagList hot = d.getTagList("ward_hotbar", 10);
        for (int i = 0; i < hot.tagCount(); ++i) {
            NBTTagCompound c = hot.getCompoundTagAt(i);
            ItemStack s = new ItemStack(c);
            int slot = c.getInteger("Slot");
            if (slot >= 0 && slot < 9 && ((ItemStack)p.inventory.mainInventory.get(slot)).isEmpty()) {
                p.inventory.mainInventory.set(slot, s);
                continue;
            }
            Econ.give(p, s);
        }
        d.removeTag("ward_hotbar");
    }

    public static void register(List<Item> all) {
        RECALL_SCROLL = new ItemRecall();
        RECALL_SCROLL.setRegistryName("undyingarcana", "recall_scroll");
        RECALL_SCROLL.setUnlocalizedName("undyingarcana.recall_scroll");
        RECALL_SCROLL.setCreativeTab(UndyingArcana.TAB);
        RECALL_SCROLL.setMaxStackSize(16);
        all.add(RECALL_SCROLL);
    }

    public static ShrineData shrine(World w) {
        World ow = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0) : w;
        ShrineData d = (ShrineData)ow.getMapStorage().getOrLoadData(ShrineData.class, "ua_shrine");
        if (d == null) {
            d = new ShrineData("ua_shrine");
            ow.getMapStorage().setData("ua_shrine", d);
        }
        return d;
    }

    public static boolean blessed(World w, int b) {
        if (w.isRemote || w.getMinecraftServer() == null) {
            return false;
        }
        return w.getMinecraftServer().getWorld(0).getTotalWorldTime() < Econ.shrine((World)w).until[b];
    }

    static void donate(EntityPlayerMP p, int b, int amount) {
        if (b < 0 || b > 2 || amount <= 0 || amount > 100000) {
            return;
        }
        ShrineData d = Econ.shrine(p.world);
        long now = p.getServer().getWorld(0).getTotalWorldTime();
        if (now < d.until[b]) {
            p.sendStatusMessage(new TextComponentString("\u00a77" + BLESSING[b] + " is already active."), true);
            return;
        }
        if (!Coins.spend(p, amount = Math.min(amount, GOAL[b] - d.progress[b]))) {
            p.sendStatusMessage(new TextComponentString("\u00a7cNot enough Soul Coins."), true);
            return;
        }
        int n = b;
        d.progress[n] = d.progress[n] + amount;
        NBTTagCompound don = d.donors.getCompoundTag("b" + b);
        don.setInteger(p.getName(), don.getInteger(p.getName()) + amount);
        d.donors.setTag("b" + b, don);
        if (d.progress[b] >= GOAL[b]) {
            d.progress[b] = 0;
            d.until[b] = now + 72000L;
            d.donors.removeTag("b" + b);
            for (EntityPlayer o : p.getServer().getPlayerList().getPlayers()) {
                o.sendMessage(new TextComponentString("\u00a76The Soul Shrine grants " + BLESSING[b] + " (" + BLESSING_DESC[b] + ") to everyone for 1 hour!"));
            }
        }
        d.markDirty();
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:block.note.chime", 0.8f, 1.4f);
    }

    public static String state(EntityPlayer p) {
        State s = new State();
        s.market = Econ.market(p);
        s.restock = Econ.restock(p.world);
        s.svc = Econ.services(p);
        if (p.getServer() != null) {
            s.library = SpellLibrary.rows(p);
            s.libFee = Balance.get().libraryFee;
            s.libTax = Balance.get().libraryTax;
        }
        ShrineData d = Econ.shrine(p.world);
        long now = p.getServer() != null ? p.getServer().getWorld(0).getTotalWorldTime() : 0L;
        for (int b = 0; b < 3; ++b) {
            s.prog[b] = d.progress[b];
            s.left[b] = (int)Math.max(0L, d.until[b] - now);
            NBTTagCompound don = d.donors.getCompoundTag("b" + b);
            ArrayList names = new ArrayList(don.getKeySet());
            names.sort((x, y) -> don.getInteger((String)y) - don.getInteger((String)x));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(3, names.size()); ++i) {
                sb.append(i > 0 ? ", " : "").append((String)names.get(i)).append(' ').append(don.getInteger((String)names.get(i)));
            }
            s.top[b] = sb.toString();
        }
        return GSON.toJson((Object)s);
    }

    public static void sendState(EntityPlayerMP p) {
        SkillNet.NET.sendTo(new SkillNet.MsgEcon(Econ.state(p)), p);
    }

    static void act(EntityPlayerMP p, int op, int a, int b) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return;
        }
        if (op == 1) {
            if (UABlock.near(p, ModItems.EXCHANGE, 8)) {
                Econ.buyMarket(p, a);
            }
        } else if (op == 2) {
            if (UABlock.near(p, ModItems.EXCHANGE, 8)) {
                Econ.service(p, a);
            }
        } else if (op == 3) {
            if (UABlock.near(p, ModItems.SHRINE, 8)) {
                Econ.donate(p, a, b);
            }
        } else if (op == 5) {
            RelicAltar.combine(p, a, b & 0xFF, b >> 8 & 0xFF);
            p.inventoryContainer.detectAndSendChanges();
        } else if (op == 6) {
            RelicAltar.reroll(p, a);
            p.inventoryContainer.detectAndSendChanges();
        } else if (op == 7) {
            RelicAltar.reforge(p, a);
            p.inventoryContainer.detectAndSendChanges();
        } else if (op == 8) {
            RelicAltar.forgeFromShards(p);
            p.inventoryContainer.detectAndSendChanges();
        } else if (op == 9) {
            RelicAltar.breakthrough(p, a);
            p.inventoryContainer.detectAndSendChanges();
        } else if (op >= 10 && op <= 12) {
            if (UABlock.near(p, ModItems.EXCHANGE, 8)) {
                if (op == 10) {
                    SpellLibrary.publish(p, a, b);
                } else if (op == 11) {
                    SpellLibrary.buy(p, a);
                } else {
                    SpellLibrary.remove(p, a);
                }
            }
        } else if (op == 13) {
            WorldEvents.buyMerchant(p, a, b);
            return;
        }
        Econ.sendState(p);
    }

    static {
        BLESSING = new String[]{"Wisdom", "Fortune", "Vigor"};
        BLESSING_DESC = new String[]{"+25% XP", "+10% coins", "+20% regen"};
        GOAL = new int[]{1000, 1500, 1000};
    }

    public static class PayCommand
    extends CommandBase {
        public String getName() {
            return "pay";
        }

        public String getUsage(ICommandSender s) {
            return "/pay <player> <amount>";
        }

        public int getRequiredPermissionLevel() {
            return 0;
        }

        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (args.length != 2) {
                throw new WrongUsageException(this.getUsage(sender), new Object[0]);
            }
            EntityPlayerMP from = PayCommand.getCommandSenderAsPlayer((ICommandSender)sender);
            EntityPlayerMP to = PayCommand.getPlayer((MinecraftServer)server, (ICommandSender)sender, (String)args[0]);
            int n = PayCommand.parseInt((String)args[1], (int)1);
            if (to == from) {
                return;
            }
            if (!Coins.spend(from, n)) {
                from.sendMessage(new TextComponentString("\u00a7cYou have only " + Coins.balance(from) + " Soul Coins."));
                return;
            }
            Coins.add(to, n);
            from.sendMessage(new TextComponentString("\u00a76Sent " + n + " Soul Coins to " + to.getName() + "."));
            to.sendMessage(new TextComponentString("\u00a76" + from.getName() + " sent you " + n + " Soul Coins."));
        }

        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
            return args.length == 1 ? PayCommand.getListOfStringsMatchingLastWord((String[])args, (String[])server.getOnlinePlayerNames()) : Collections.emptyList();
        }
    }

    public static final class State {
        public List<MarketOffer> market;
        public int restock;
        public int[] svc;
        public int[] prog = new int[3];
        public int[] goal = GOAL;
        public int[] left = new int[3];
        public String[] top = new String[3];
        public List<SpellLibrary.Row> library;
        public int libFee;
        public int libTax;
    }

    public static class ShrineData
    extends WorldSavedData {
        public int[] progress = new int[3];
        public long[] until = new long[3];
        public NBTTagCompound donors = new NBTTagCompound();

        public ShrineData(String name) {
            super(name);
        }

        public void readFromNBT(NBTTagCompound n) {
            int[] pr = n.getIntArray("p");
            for (int i = 0; i < 3 && i < pr.length; ++i) {
                this.progress[i] = pr[i];
                this.until[i] = n.getLong("u" + i);
            }
            this.donors = n.getCompoundTag("d");
        }

        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            n.setIntArray("p", this.progress);
            for (int i = 0; i < 3; ++i) {
                n.setLong("u" + i, this.until[i]);
            }
            n.setTag("d", this.donors);
            return n;
        }
    }

    public static class ItemRecall
    extends Item {
        public int getMaxItemUseDuration(ItemStack s) {
            return 40;
        }

        public EnumAction getItemUseAction(ItemStack s) {
            return EnumAction.BOW;
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            if (p.dimension != 0) {
                if (!w.isRemote) {
                    p.sendStatusMessage(new TextComponentString("\u00a77The scroll only works in the Overworld."), true);
                }
                return new ActionResult<ItemStack>(EnumActionResult.FAIL, p.getHeldItem(hand));
            }
            p.setActiveHand(hand);
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, p.getHeldItem(hand));
        }

        public ItemStack onItemUseFinish(ItemStack s, World w, EntityLivingBase e) {
            if (!w.isRemote && e instanceof EntityPlayerMP) {
                BlockPos to;
                EntityPlayerMP p = (EntityPlayerMP)e;
                BlockPos bed = p.getBedLocation(0);
                BlockPos blockPos = to = bed != null ? EntityPlayer.getBedSpawnLocation((World)w, (BlockPos)bed, (boolean)p.isSpawnForced(0)) : null;
                if (to == null) {
                    to = w.getTopSolidOrLiquidBlock(w.getSpawnPoint());
                }
                Fx.at(w, Fx.v(6, 3), 8, p.posX, p.posY, p.posZ, 1.0);
                p.setPositionAndUpdate((double)to.getX() + 0.5, (double)to.getY() + 0.1, (double)to.getZ() + 0.5);
                Fx.sound(p, "minecraft:entity.endermen.teleport", 0.8f, 1.2f);
                if (!p.capabilities.isCreativeMode) {
                    s.shrink(1);
                }
            }
            return s;
        }
    }

    public static final class MarketOffer {
        public String item = "";
        public int price;
        public int rarity;
        public boolean owned;
    }
}

