package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * 0.11.0 Spell Library, a tab of the Soul Exchange. Players publish a Grimoire spell with a price; buyers get a Spell
 * Blueprint and the author gets the price minus the tax, paid at the next login when offline.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
final class SpellLibrary {
    static final int MAX = 200, SHOWN = 60, MAX_PRICE = 1000;
    /** Finds an online player by UUID; tests swap it to reach fake players. */
    static Function<UUID, EntityPlayerMP> lookup = null;

    private SpellLibrary() {
    }

    /** One entry as the client sees it (no graph). */
    public static final class Row {
        public int id;
        public String n;
        public String by;
        public String desc;
        public int nodes;
        public int rings;
        public int cost;
        public int price;
        public int sold;
        public boolean mine;
        public long t;
    }

    public static class Data extends WorldSavedData {
        public NBTTagList list = new NBTTagList();
        public NBTTagCompound pending = new NBTTagCompound();
        public int next = 1;

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            this.list = n.getTagList("l", 10);
            this.pending = n.getCompoundTag("p");
            this.next = Math.max(1, n.getInteger("next"));
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            n.setTag("l", this.list);
            n.setTag("p", this.pending);
            n.setInteger("next", this.next);
            return n;
        }
    }

    static Data get(World w) {
        World ow = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0) : w;
        Data d = (Data)ow.getMapStorage().getOrLoadData(Data.class, "ua_library");
        if (d == null) {
            d = new Data("ua_library");
            ow.getMapStorage().setData("ua_library", d);
        }
        return d;
    }

    static int index(Data d, int id) {
        for (int i = 0; i < d.list.tagCount(); ++i) {
            if (d.list.getCompoundTagAt(i).getInteger("id") == id) {
                return i;
            }
        }
        return -1;
    }

    static int countBy(Data d, UUID id) {
        int n = 0;
        for (int i = 0; i < d.list.tagCount(); ++i) {
            if (id.toString().equals(d.list.getCompoundTagAt(i).getString("byId"))) {
                ++n;
            }
        }
        return n;
    }

    static EntityPlayerMP online(EntityPlayerMP near, UUID id) {
        if (lookup != null) {
            EntityPlayerMP o = lookup.apply(id);
            if (o != null) {
                return o;
            }
        }
        return near.getServer() == null ? null : near.getServer().getPlayerList().getPlayerByUUID(id);
    }

    static void say(EntityPlayerMP p, String s) {
        p.sendMessage(new TextComponentString(s));
    }

    // ------------------------------------------------------------ actions

    /** Econ op 10: publish Grimoire slot `slot` at `price` coins. Returns the new entry id, or 0. */
    static int publish(EntityPlayerMP p, int slot, int price) {
        Balance.Config c = Balance.get();
        if (slot < 0 || slot >= Math.min(6, Magic.spellSlots(p)) || !Magic.hasGrimoire(p)) {
            say(p, "§7That spell slot is not open.");
            return 0;
        }
        SpellGraph g = Magic.graph(p, slot);
        if (g.mainShape() == null || Magic.check(p, slot, g) != null) {
            say(p, "§cThat spell is not valid for you right now.");
            return 0;
        }
        Data d = get(p.world);
        if (countBy(d, p.getUniqueID()) >= c.libraryPerPlayer) {
            say(p, "§cYou already have " + c.libraryPerPlayer + " spells in the library. Remove one first.");
            return 0;
        }
        if (d.list.tagCount() >= MAX) {
            say(p, "§cThe library is full.");
            return 0;
        }
        price = Math.max(0, Math.min(MAX_PRICE, Math.round(price / 10.0f) * 10));
        if (!Coins.spend(p, c.libraryFee)) {
            say(p, "§cPublishing costs " + c.libraryFee + " Soul Coins.");
            return 0;
        }
        SpellGraph.Node m = g.mainShape();
        NBTTagCompound e = new NBTTagCompound();
        int id = d.next++;
        e.setInteger("id", id);
        e.setTag("g", g.toNBT());
        e.setString("n", g.name);
        e.setString("by", p.getName());
        e.setString("byId", p.getUniqueID().toString());
        e.setInteger("sh", m.p[0]);
        e.setInteger("el", m.p[1]);
        e.setInteger("el2", m.p[2]);
        e.setInteger("nodes", g.nodes.size());
        e.setInteger("rings", g.maxRings());
        e.setInteger("cost", Magic.graphCost(p, slot, g));
        e.setInteger("price", price);
        e.setInteger("sold", 0);
        e.setLong("t", p.world.getTotalWorldTime());
        d.list.appendTag(e);
        d.markDirty();
        say(p, "§b✦ Published §f" + g.name + "§b in the Spell Library for §e" + price + "§b coins.");
        Fx.sound(p, "minecraft:block.enchantment_table.use", 0.8f, 1.2f);
        return id;
    }

    /** Econ op 11: buy entry `id`. Returns true when a blueprint was given. */
    static boolean buy(EntityPlayerMP p, int id) {
        Data d = get(p.world);
        int i = index(d, id);
        if (i < 0) {
            say(p, "§7That spell is no longer in the library.");
            return false;
        }
        NBTTagCompound e = d.list.getCompoundTagAt(i);
        UUID author;
        try {
            author = UUID.fromString(e.getString("byId"));
        } catch (IllegalArgumentException ex) {
            author = null;
        }
        boolean mine = p.getUniqueID().equals(author);
        int price = mine ? 0 : e.getInteger("price");
        if (price > 0 && !Coins.spend(p, price)) {
            say(p, "§cYou need " + price + " Soul Coins.");
            return false;
        }
        SpellGraph g = SpellGraph.fromNBT(e.getCompoundTag("g"));
        Econ.give(p, SpellScrolls.blueprint(g, e.getString("by")));
        if (!mine) {
            e.setInteger("sold", e.getInteger("sold") + 1);
            int share = price * (100 - Math.max(0, Math.min(100, Balance.get().libraryTax))) / 100;
            if (author != null) {
                EntityPlayerMP a = online(p, author);
                if (a != null) {
                    Coins.add(a, share);
                    say(a, "§b✦ " + p.getName() + " bought your spell §f" + e.getString("n") + "§b: §e+" + share + "§b coins.");
                } else {
                    String k = author.toString();
                    d.pending.setInteger("c" + k, d.pending.getInteger("c" + k) + share);
                    d.pending.setInteger("s" + k, d.pending.getInteger("s" + k) + 1);
                }
            }
        }
        d.markDirty();
        say(p, "§b✦ Got a Spell Blueprint of §f" + e.getString("n") + "§b by " + e.getString("by") + (price > 0 ? " for §e" + price + "§b coins" : "") + ". Right-click it to learn it.");
        Fx.sound(p, "minecraft:entity.villager.yes", 0.8f, 1.1f);
        return true;
    }

    /** Econ op 12: remove entry `id` (its author or an operator). */
    static boolean remove(EntityPlayerMP p, int id) {
        Data d = get(p.world);
        int i = index(d, id);
        if (i < 0) {
            return false;
        }
        NBTTagCompound e = d.list.getCompoundTagAt(i);
        if (!p.getUniqueID().toString().equals(e.getString("byId")) && !p.canUseCommand(2, "")) {
            say(p, "§cOnly its author can remove that spell.");
            return false;
        }
        d.list.removeTag(i);
        d.markDirty();
        say(p, "§7Removed §f" + e.getString("n") + "§7 from the Spell Library.");
        return true;
    }

    /** Pays what an author earned while offline. */
    static void payPending(EntityPlayerMP p) {
        Data d = get(p.world);
        String k = p.getUniqueID().toString();
        int coins = d.pending.getInteger("c" + k);
        int sales = d.pending.getInteger("s" + k);
        if (coins <= 0 && sales <= 0) {
            return;
        }
        d.pending.removeTag("c" + k);
        d.pending.removeTag("s" + k);
        d.markDirty();
        if (coins > 0) {
            Coins.add(p, coins);
        }
        say(p, "§b✦ While you were away, " + sales + " cop" + (sales == 1 ? "y" : "ies") + " of your spells sold in the Spell Library: §e+" + coins + "§b coins.");
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP && !e.player.world.isRemote) {
            SpellLibrary.payPending((EntityPlayerMP)e.player);
        }
    }

    // ------------------------------------------------------------ client view

    /** The best-selling and newest entries (and all of the player's own), at most SHOWN. */
    static List<Row> rows(EntityPlayer p) {
        Data d = get(p.world);
        String me = p.getUniqueID().toString();
        List<Row> all = new ArrayList<>();
        for (int i = 0; i < d.list.tagCount(); ++i) {
            NBTTagCompound e = d.list.getCompoundTagAt(i);
            Row r = new Row();
            r.id = e.getInteger("id");
            r.n = e.getString("n");
            r.by = e.getString("by");
            r.desc = Engrave.describe(e);
            r.nodes = e.getInteger("nodes");
            r.rings = e.getInteger("rings");
            r.cost = e.getInteger("cost");
            r.price = e.getInteger("price");
            r.sold = e.getInteger("sold");
            r.mine = me.equals(e.getString("byId"));
            r.t = e.getLong("t");
            all.add(r);
        }
        all.sort((a, b) -> a.mine != b.mine ? (a.mine ? -1 : 1) : (b.sold != a.sold ? b.sold - a.sold : Long.compare(b.t, a.t)));
        return all.size() > SHOWN ? new ArrayList<>(all.subList(0, SHOWN)) : all;
    }
}
