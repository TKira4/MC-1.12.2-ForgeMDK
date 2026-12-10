/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonPrimitive
 *  org.apache.logging.log4j.LogManager
 *  org.apache.logging.log4j.Logger
 */
package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.imba.undyingarcana.Builds;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.PackSystems;
import com.imba.undyingarcana.QuestDefs;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.Stats;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Quests {
    private static final Logger LOG = LogManager.getLogger((String)"UndyingArcana-Quests");
    public static final String RULE = "uaJournal";
    private static final Set<UUID> DIRTY = new HashSet<UUID>();
    private static String defsJson = "{\"quests\":[]}";

    private Quests() {
    }

    public static void load() {
        File dir = new File(Loader.instance().getConfigDir(), "undyingarcana/quests");
        try {
            Throwable throwable;
            InputStream in;
            if (!dir.isDirectory() || dir.listFiles((d, n) -> n.endsWith(".json")).length == 0) {
                dir.mkdirs();
                in = Quests.class.getResourceAsStream("/assets/undyingarcana/quests/default.json");
                throwable = null;
                try {
                    if (in != null) {
                        Files.copy(in, new File(dir, "default.json").toPath(), new CopyOption[0]);
                    }
                }
                catch (Throwable throwable2) {
                    throwable = throwable2;
                    throw throwable2;
                }
                finally {
                    if (in != null) {
                        if (throwable != null) {
                            try {
                                in.close();
                            }
                            catch (Throwable throwable3) {
                                throwable.addSuppressed(throwable3);
                            }
                        } else {
                            in.close();
                        }
                    }
                }
            }
            in = Quests.class.getResourceAsStream("/assets/undyingarcana/quests/overrides.json");
            throwable = null;
            try {
                if (in != null) {
                    Files.copy(in, new File(dir, "zz_ua_overrides.json").toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            catch (Throwable throwable4) {
                throwable = throwable4;
                throw throwable4;
            }
            finally {
                if (in != null) {
                    if (throwable != null) {
                        try {
                            in.close();
                        }
                        catch (Throwable throwable5) {
                            throwable.addSuppressed(throwable5);
                        }
                    } else {
                        in.close();
                    }
                }
            }
            LinkedHashMap<String, QuestDefs.Quest> all = new LinkedHashMap<String, QuestDefs.Quest>();
            Object[] files = dir.listFiles((d, n) -> n.endsWith(".json"));
            Arrays.sort(files);
            for (Object f : files) {
                try (InputStreamReader r = new InputStreamReader(Files.newInputStream(((File)f).toPath(), new OpenOption[0]), StandardCharsets.UTF_8);){
                    QuestDefs.Pack pack = (QuestDefs.Pack)QuestDefs.GSON.fromJson((Reader)r, QuestDefs.Pack.class);
                    for (QuestDefs.Quest q : pack.quests) {
                        all.put(q.id, q);
                    }
                }
                catch (Exception e) {
                    LOG.error("Bad quest file " + ((File)f).getName() + ": " + e.getMessage());
                }
            }
            QuestDefs.ALL = all;
            QuestDefs.Pack out = new QuestDefs.Pack();
            out.quests.addAll(all.values());
            defsJson = new Gson().toJson((Object)out);
            LOG.info("Loaded " + all.size() + " quests from " + dir);
        }
        catch (Exception e) {
            LOG.error("Could not load quests", (Throwable)e);
        }
    }

    public static boolean on(World w) {
        GameRules r = w.getGameRules();
        return r.hasRule(RULE) && r.getBoolean(RULE);
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load e) {
        World w = e.getWorld();
        if (!w.isRemote && w.provider.getDimension() == 0 && !w.getGameRules().hasRule(RULE)) {
            w.getGameRules().addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
        }
    }

    private static NBTTagCompound pp(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey("PlayerPersisted")) {
            root.setTag("PlayerPersisted", new NBTTagCompound());
        }
        return root.getCompoundTag("PlayerPersisted");
    }

    private static long today(EntityPlayer p) {
        return p.world.getWorldTime() / 24000L;
    }

    private static NBTTagCompound entry(EntityPlayer p, QuestDefs.Quest q) {
        int[] prog;
        NBTTagCompound all = Quests.pp(p).getCompoundTag("ua_q");
        Quests.pp(p).setTag("ua_q", all);
        NBTTagCompound e = all.getCompoundTag(q.id);
        if ("daily".equals(q.repeat) && e.getBoolean("c") && e.getLong("day") < Quests.today(p)) {
            e = new NBTTagCompound();
        }
        if ((prog = e.getIntArray("p")).length != q.goals.size()) {
            e.setIntArray("p", Arrays.copyOf(prog, q.goals.size()));
        }
        all.setTag(q.id, e);
        Quests.shareClan(p, q, e);
        return e;
    }

    /** The clan's shared record for a quest (daily records only count for today), or null outside a clan. */
    static NBTTagCompound clanEntry(EntityPlayer p, QuestDefs.Quest q) {
        Clans.Clan c = Clans.clanOf(p);
        if (c == null) {
            return null;
        }
        NBTTagCompound ce = c.quests.getCompoundTag(q.id);
        long day = Quests.today(p);
        if ("daily".equals(q.repeat) && ce.getLong("day") != day) {
            ce = new NBTTagCompound();
            ce.setLong("day", day);
        }
        int[] cp = ce.getIntArray("p");
        if (cp.length != q.goals.size()) {
            ce.setIntArray("p", Arrays.copyOf(cp, q.goals.size()));
        }
        c.quests.setTag(q.id, ce);
        return ce;
    }

    /** Clan members share quest progress: each goal is the best of the member's own and the clan's record, both ways. */
    private static void shareClan(EntityPlayer p, QuestDefs.Quest q, NBTTagCompound e) {
        NBTTagCompound ce = Quests.clanEntry(p, q);
        if (ce == null) {
            return;
        }
        int[] mine = e.getIntArray("p").clone();
        int[] ours = ce.getIntArray("p").clone();
        boolean down = false;
        boolean up = false;
        for (int i = 0; i < mine.length && i < ours.length; ++i) {
            int cap = q.goals.get(i).count;
            if (ours[i] > mine[i]) {
                mine[i] = Math.min(cap, ours[i]);
                down = true;
            } else if (mine[i] > ours[i]) {
                ours[i] = Math.min(cap, mine[i]);
                up = true;
            }
        }
        if (down) {
            e.setIntArray("p", mine);
        }
        if (up) {
            ce.setIntArray("p", ours);
            Clans.data(p.world).markDirty();
        }
    }

    /** Current progress of each goal (shared with the clan), for tests. */
    static int[] progress(EntityPlayer p, QuestDefs.Quest q) {
        return Quests.entry(p, q).getIntArray("p").clone();
    }

    /** Online clan mates of p (not p). */
    private static List<EntityPlayerMP> mates(EntityPlayer p) {
        ArrayList<EntityPlayerMP> out = new ArrayList<EntityPlayerMP>();
        Clans.Clan c = Clans.clanOf(p);
        MinecraftServer srv = p.getServer();
        if (c == null || srv == null) {
            return out;
        }
        for (String u : c.members.keySet()) {
            try {
                EntityPlayerMP m = srv.getPlayerList().getPlayerByUUID(UUID.fromString(u));
                if (m == null || m == p) continue;
                out.add(m);
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // skip a bad id
            }
        }
        return out;
    }

    public static boolean claimed(EntityPlayer p, QuestDefs.Quest q) {
        return Quests.entry(p, q).getBoolean("c");
    }

    public static boolean complete(EntityPlayer p, QuestDefs.Quest q) {
        int[] prog = Quests.entry(p, q).getIntArray("p");
        for (int i = 0; i < q.goals.size(); ++i) {
            if (prog[i] >= q.goals.get((int)i).count) continue;
            return false;
        }
        return true;
    }

    public static boolean unlocked(EntityPlayer p, QuestDefs.Quest q) {
        for (String r : q.requires) {
            QuestDefs.Quest req = QuestDefs.ALL.get(r);
            if (req == null || Quests.claimed(p, req) || Quests.complete(p, req)) continue;
            return false;
        }
        return true;
    }

    private static boolean active(EntityPlayer p, QuestDefs.Quest q) {
        return Quests.unlocked(p, q) && !Quests.claimed(p, q);
    }

    private static void bump(EntityPlayer p, QuestDefs.Quest q, int goal, int amount, boolean set) {
        int v;
        NBTTagCompound e = Quests.entry(p, q);
        int[] prog = e.getIntArray("p");
        int cap = q.goals.get((int)goal).count;
        int n = v = set ? Math.min(cap, amount) : Math.min(cap, prog[goal] + amount);
        boolean inClan = Quests.clanEntry(p, q) != null;
        if (set && inClan) {
            // shared values never drop: one member's level or haul counts for the clan
            v = Math.max(v, prog[goal]);
        }
        if (v == prog[goal]) {
            return;
        }
        ArrayList<EntityPlayerMP> waiting = new ArrayList<EntityPlayerMP>();
        List<EntityPlayerMP> mates = inClan ? Quests.mates(p) : new ArrayList<EntityPlayerMP>();
        for (EntityPlayerMP m : mates) {
            if (Quests.claimed(m, q) || Quests.complete(m, q)) continue;
            waiting.add(m);
        }
        boolean was = Quests.complete(p, q);
        prog[goal] = v;
        e.setIntArray("p", prog);
        Quests.shareClan(p, q, e);
        DIRTY.add(p.getUniqueID());
        if (!was && Quests.complete(p, q)) {
            p.sendMessage(new TextComponentString("\u00a7a\u2714 Quest complete: \u00a7f" + q.title + "\u00a77 - claim it in the Journal (U)."));
            Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.player.levelup", 0.7f, 1.6f);
        }
        for (EntityPlayerMP m : mates) {
            DIRTY.add(m.getUniqueID());
            if (!waiting.contains(m) || !Quests.complete(m, q)) continue;
            m.sendMessage(new TextComponentString("\u00a7a\u2714 Clan quest complete: \u00a7f" + q.title + "\u00a77 (with " + p.getName() + ") - claim it in the Journal (U)."));
            Fx.sound(m.world, m.posX, m.posY, m.posZ, "minecraft:entity.player.levelup", 0.7f, 1.6f);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        DIRTY.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote || dead instanceof EntityPlayer || !Quests.on(dead.world)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        EntityPlayerMP killer = src instanceof EntityPlayerMP ? (EntityPlayerMP)src : PackSystems.lastHitPlayer(dead);
        boolean sharedBoss = dead instanceof EntityLSBoss || dead.getTags().contains("ua_warlord") || dead.getTags().contains("ua_miniboss");
        ArrayList<EntityPlayerMP> credit = new ArrayList<EntityPlayerMP>();
        if (killer != null && killer.world == dead.world) {
            credit.add(killer);
        }
        if (sharedBoss) {
            for (EntityPlayer o : dead.world.playerEntities) {
                if (!(o instanceof EntityPlayerMP) || o.isDead || o.isSpectator() || !(o.getDistanceSq(dead) <= 2304.0) || credit.contains(o)) continue;
                credit.add((EntityPlayerMP)o);
            }
        }
        HashSet<String> clansDone = new HashSet<String>();
        for (EntityPlayerMP p : credit) {
            Clans.Clan pc = Clans.clanOf(p);
            if (pc != null && !clansDone.add(pc.id)) {
                // one kill counts once for a clan; mates get it through the shared record
                continue;
            }
            String with = Quests.weaponKind(p);
            ArrayList<QuestDefs.Quest> act = new ArrayList<QuestDefs.Quest>();
            for (QuestDefs.Quest q : QuestDefs.ALL.values()) {
                if (!Quests.active(p, q)) continue;
                act.add(q);
            }
            for (QuestDefs.Quest q : act) {
                for (int i = 0; i < q.goals.size(); ++i) {
                    QuestDefs.Goal g = q.goals.get(i);
                    if (!"kill".equals(g.type) || !g.with.isEmpty() && !g.with.equals(with) || !Quests.matches(g.target, dead)) continue;
                    Quests.bump(p, q, i, 1, false);
                }
            }
        }
    }

    private static String weaponKind(EntityPlayer p) {
        ItemStack held = p.getHeldItemMainhand();
        if (Martial.bareOrWraps(p)) {
            return "unarmed";
        }
        SkillCatalog.Info in = SkillCatalog.identify(held);
        if (in == null) {
            return "melee";
        }
        return in.isGun() ? "gun" : (in.isRanged() ? "bow" : (in.isWand() ? "wand" : "melee"));
    }

    private static boolean matches(String target, EntityLivingBase e) {
        if ("elite".equals(target) && !(e instanceof EntityUAZombie) && Affixes.isElite(e)) {
            return true;
        }
        if (e instanceof EntityUAZombie) {
            EntityUAZombie z = (EntityUAZombie)e;
            if (z.owner != null) {
                return false;
            }
            if ("zombie".equals(target)) {
                return true;
            }
            if ("elite".equals(target)) {
                return z.isElite();
            }
            if (target.startsWith("zombie:")) {
                return target.substring(7).equals(z.type().id());
            }
        }
        ResourceLocation key = EntityList.getKey((Entity)e);
        if ("miniboss".equals(target) && (e instanceof EntityLSBoss || e.getTags().contains("ua_warlord") || e.getTags().contains("ua_miniboss"))) {
            return true;
        }
        if (e instanceof EntityLSBoss) {
            if ("boss".equals(target)) {
                return true;
            }
            if (target.startsWith("boss:")) {
                return key != null && target.substring(5).equals(key.getResourcePath());
            }
        }
        return key != null && QuestDefs.glob(target, key.toString());
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent e) {
        if (e.player.world.isRemote || e.crafting.isEmpty() || !Quests.on(e.player.world)) {
            return;
        }
        String id = String.valueOf(e.crafting.getItem().getRegistryName());
        for (QuestDefs.Quest q : QuestDefs.ALL.values()) {
            for (int i = 0; i < q.goals.size(); ++i) {
                QuestDefs.Goal g = q.goals.get(i);
                if (!"craft".equals(g.type) || !QuestDefs.glob(g.target, id) || !Quests.active(e.player, q)) continue;
                Quests.bump(e.player, q, i, e.crafting.getCount(), false);
            }
        }
    }

    public static void bloodMoonSurvived(EntityPlayer p) {
        if (!Quests.on(p.world)) {
            return;
        }
        Clans.Clan c = Clans.clanOf(p);
        if (c != null) {
            // one survived Blood Moon counts once for the whole clan
            if (c.quests.getLong("_bm") == Quests.today(p) + 1L) {
                return;
            }
            c.quests.setLong("_bm", Quests.today(p) + 1L);
        }
        for (QuestDefs.Quest q : QuestDefs.ALL.values()) {
            for (int i = 0; i < q.goals.size(); ++i) {
                if (!"bloodmoon".equals(q.goals.get((int)i).type) || !Quests.active(p, q)) continue;
                Quests.bump(p, q, i, 1, false);
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || p.ticksExisted % 40 != 7 || !(p instanceof EntityPlayerMP) || !Quests.on(p.world)) {
            return;
        }
        String biome = String.valueOf(p.world.getBiome(p.getPosition()).getRegistryName()).toLowerCase();
        NBTTagCompound allQ = Quests.pp(p).getCompoundTag("ua_q");
        long day = Quests.today(p);
        block12: for (QuestDefs.Quest q : QuestDefs.ALL.values()) {
            NBTTagCompound qe;
            if ("daily".equals(q.repeat) && allQ.hasKey(q.id) && (qe = allQ.getCompoundTag(q.id)).getBoolean("c") && qe.getLong("day") < day) {
                Quests.entry(p, q);
                DIRTY.add(p.getUniqueID());
            }
            boolean checked = false;
            for (int i = 0; i < q.goals.size(); ++i) {
                QuestDefs.Goal g = q.goals.get(i);
                int v = -1;
                switch (g.type) {
                    case "item": {
                        if (!checked) {
                            if (!Quests.active(p, q) || Quests.complete(p, q)) {
                                v = -2;
                                break;
                            }
                            checked = true;
                        }
                        v = Quests.countItems(p, g.target);
                        break;
                    }
                    case "level": {
                        v = Stats.level(p);
                        break;
                    }
                    case "build": {
                        int b = Stats.build(p);
                        boolean ok = "any".equals(g.target) || g.target.isEmpty() ? b != 0 && b != 30 : Builds.NAME[b].equalsIgnoreCase(g.target);
                        v = ok ? 1 : 0;
                        break;
                    }
                    case "biome": {
                        v = biome.contains(g.target.toLowerCase()) ? 1 : -1;
                        break;
                    }
                }
                if (v == -2) continue block12;
                if (v < 0) continue;
                if (!checked) {
                    if (!Quests.active(p, q) || Quests.complete(p, q)) continue block12;
                    checked = true;
                }
                if ("level".equals(g.type) && v < g.count) {
                    v = 0;
                }
                Quests.bump(p, q, i, v, true);
            }
        }
        if (DIRTY.remove(p.getUniqueID())) {
            Quests.syncProgress((EntityPlayerMP)p);
        }
    }

    private static int countItems(EntityPlayer p, String pattern) {
        int n = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s.isEmpty() || !QuestDefs.glob(pattern, String.valueOf(s.getItem().getRegistryName()))) continue;
            n += s.getCount();
        }
        return n;
    }

    public static void act(EntityPlayerMP p, int op, String id) {
        if (!Quests.on(p.world)) {
            return;
        }
        QuestDefs.Quest q = QuestDefs.ALL.get(id);
        NBTTagCompound pp = Quests.pp(p);
        List<String> tracked = Quests.tracked(p);
        switch (op) {
            case 0: {
                if (q == null || !Quests.unlocked(p, q) || Quests.claimed(p, q) || !Quests.complete(p, q)) {
                    return;
                }
                Quests.claim(p, q);
                tracked.remove(q.id);
                for (QuestDefs.Quest next : QuestDefs.ALL.values()) {
                    if (tracked.size() >= 3 || !next.requires.contains(q.id) || !Quests.active(p, next) || tracked.contains(next.id)) continue;
                    tracked.add(next.id);
                }
                break;
            }
            case 1: {
                if (q == null || tracked.contains(id)) break;
                if (tracked.size() >= 3) {
                    tracked.remove(0);
                }
                tracked.add(id);
                break;
            }
            case 2: {
                tracked.remove(id);
                break;
            }
            case 3: {
                NBTTagList pouch = pp.getTagList("ua_pouch", 10);
                NBTTagList keep = new NBTTagList();
                for (int i = 0; i < pouch.tagCount(); ++i) {
                    ItemStack s = new ItemStack(pouch.getCompoundTagAt(i));
                    if (p.inventory.addItemStackToInventory(s) || s.isEmpty()) continue;
                    keep.appendTag(s.writeToNBT(new NBTTagCompound()));
                }
                pp.setTag("ua_pouch", keep);
                break;
            }
            default: {
                return;
            }
        }
        Quests.setTracked(p, tracked);
        Quests.syncProgress(p);
    }

    private static void claim(EntityPlayerMP p, QuestDefs.Quest q) {
        ArrayList<ItemStack> parsed = new ArrayList<ItemStack>();
        for (String spec : q.items) {
            try {
                ItemStack s = Quests.parseStack(spec);
                if (s.isEmpty()) continue;
                parsed.add(s);
            }
            catch (RuntimeException ex) {
                LOG.warn("Bad quest reward '{}' in quest {}", (Object)spec, (Object)q.id);
            }
        }
        NBTTagCompound e = Quests.entry(p, q);
        e.setBoolean("c", true);
        e.setLong("day", Quests.today(p));
        if (q.xp > 0) {
            if (Stats.on(p.world)) {
                Stats.addXp(p, q.xp);
            } else {
                p.addExperience(q.xp);
            }
        }
        NBTTagList pouch = Quests.pp(p).getTagList("ua_pouch", 10);
        for (ItemStack s : parsed) {
            if (s.getItem() == ModItems.SOUL_COIN && Stats.on(p.world)) {
                Coins.add(p, s.getCount());
                continue;
            }
            if (p.inventory.addItemStackToInventory(s) || s.isEmpty()) continue;
            pouch.appendTag(s.writeToNBT(new NBTTagCompound()));
        }
        Quests.pp(p).setTag("ua_pouch", pouch);
        p.sendMessage(new TextComponentString("\u00a76Claimed: \u00a7f" + q.title + (q.xp > 0 ? "\u00a77 (+" + q.xp + " XP)" : "") + (pouch.tagCount() > 0 ? "\u00a7e - some rewards went to your reward pouch" : "")));
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.player.levelup", 0.8f, 1.2f);
    }

    static ItemStack parseStack(String spec) {
        Item item;
        int at;
        String s = spec.trim();
        int count = 1;
        int meta = 0;
        int star = s.lastIndexOf(42);
        if (star > 0) {
            count = Integer.parseInt(s.substring(star + 1));
            s = s.substring(0, star);
        }
        if ((at = s.indexOf(64)) > 0) {
            meta = Integer.parseInt(s.substring(at + 1));
            s = s.substring(0, at);
        }
        return (item = Item.getByNameOrId((String)s)) == null ? ItemStack.EMPTY : new ItemStack(item, count, meta);
    }

    private static List<String> tracked(EntityPlayer p) {
        ArrayList<String> l = new ArrayList<String>();
        NBTTagList t = Quests.pp(p).getTagList("ua_qt", 8);
        for (int i = 0; i < t.tagCount(); ++i) {
            l.add(t.getStringTagAt(i));
        }
        return l;
    }

    private static void setTracked(EntityPlayer p, List<String> l) {
        NBTTagList t = new NBTTagList();
        for (String s : l) {
            t.appendTag(new NBTTagString(s));
        }
        Quests.pp(p).setTag("ua_qt", t);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.player;
        boolean on = Quests.on(p.world);
        int chunk = 10000;
        int total = Math.max(1, (defsJson.length() + chunk - 1) / chunk);
        for (int i = 0; i < total; ++i) {
            String part = on ? defsJson.substring(i * chunk, Math.min(defsJson.length(), (i + 1) * chunk)) : "";
            SkillNet.NET.sendTo(new SkillNet.MsgQuestDefs(on, i, on ? total : 1, part), p);
            if (!on) break;
        }
        if (on) {
            if (Quests.tracked(p).isEmpty()) {
                ArrayList<String> t = new ArrayList<String>();
                for (QuestDefs.Quest q : QuestDefs.ALL.values()) {
                    if (t.size() >= 1 || !"story".equals(q.tab) || !Quests.active(p, q)) continue;
                    t.add(q.id);
                }
                Quests.setTracked(p, t);
            }
            Quests.syncProgress(p);
        }
    }

    static void syncProgress(EntityPlayerMP p) {
        JsonObject root = new JsonObject();
        JsonObject qs = new JsonObject();
        for (QuestDefs.Quest q : QuestDefs.ALL.values()) {
            NBTTagCompound e = Quests.entry(p, q);
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            for (int v : e.getIntArray("p")) {
                a.add((JsonElement)new JsonPrimitive((Number)v));
            }
            o.add("p", (JsonElement)a);
            o.addProperty("c", Boolean.valueOf(e.getBoolean("c")));
            qs.add(q.id, (JsonElement)o);
        }
        root.add("q", (JsonElement)qs);
        JsonArray t = new JsonArray();
        for (String s : Quests.tracked(p)) {
            t.add((JsonElement)new JsonPrimitive(s));
        }
        root.add("t", (JsonElement)t);
        root.addProperty("pouch", (Number)Quests.pp(p).getTagList("ua_pouch", 10).tagCount());
        SkillNet.NET.sendTo(new SkillNet.MsgQuestProg(root.toString()), p);
    }

    public static class Command
    extends CommandBase {
        public String getName() {
            return "uaquest";
        }

        public String getUsage(ICommandSender sender) {
            return "/uaquest reload | /uaquest complete <id> [player] | /uaquest reset [player]";
        }

        public int getRequiredPermissionLevel() {
            return 2;
        }

        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (args.length == 0) {
                throw new WrongUsageException(this.getUsage(sender), new Object[0]);
            }
            switch (args[0].toLowerCase()) {
                case "reload": {
                    Quests.load();
                    for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
                        Quests.onLogin(new PlayerEvent.PlayerLoggedInEvent(p));
                    }
                    Command.notifyCommandListener((ICommandSender)sender, (ICommand)this, (String)("Reloaded " + QuestDefs.ALL.size() + " quests"), (Object[])new Object[0]);
                    return;
                }
                case "complete": {
                    if (args.length < 2) {
                        throw new WrongUsageException(this.getUsage(sender), new Object[0]);
                    }
                    EntityPlayerMP p = args.length > 2 ? Command.getPlayer((MinecraftServer)server, (ICommandSender)sender, (String)args[2]) : Command.getCommandSenderAsPlayer((ICommandSender)sender);
                    QuestDefs.Quest q = QuestDefs.ALL.get(args[1]);
                    if (q == null) {
                        throw new CommandException("No quest " + args[1], new Object[0]);
                    }
                    for (int i = 0; i < q.goals.size(); ++i) {
                        Quests.bump(p, q, i, q.goals.get((int)i).count, true);
                    }
                    Quests.syncProgress(p);
                    return;
                }
                case "reset": {
                    EntityPlayerMP p = args.length > 1 ? Command.getPlayer((MinecraftServer)server, (ICommandSender)sender, (String)args[1]) : Command.getCommandSenderAsPlayer((ICommandSender)sender);
                    Quests.pp(p).removeTag("ua_q");
                    Quests.pp(p).removeTag("ua_qt");
                    Clans.Clan clan = Clans.clanOf(p);
                    if (clan != null) {
                        // shared progress would hand it straight back
                        clan.quests = new NBTTagCompound();
                        Clans.data(p.world).markDirty();
                    }
                    Quests.syncProgress(p);
                    Command.notifyCommandListener((ICommandSender)sender, (ICommand)this, (String)("Quests of " + p.getName() + " reset"), (Object[])new Object[0]);
                    return;
                }
            }
            throw new WrongUsageException(this.getUsage(sender), new Object[0]);
        }

        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
            if (args.length == 1) {
                return Command.getListOfStringsMatchingLastWord((String[])args, (String[])new String[]{"reload", "complete", "reset"});
            }
            if (args.length == 2 && "complete".equalsIgnoreCase(args[0])) {
                return Command.getListOfStringsMatchingLastWord((String[])args, QuestDefs.ALL.keySet());
            }
            return new ArrayList<String>();
        }
    }
}

