package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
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

@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Quests {
    private static final Logger LOG = LogManager.getLogger("UndyingArcana-Quests");
    public static final String RULE = "uaJournal";
    private static final int PACK_VERSION = 6;
    private static final int DAILY_COUNT = 4;
    private static final int DAILY_BONUS_NEED = 3;
    private static final int REROLL_COST = 25;
    private static final Set<UUID> DIRTY = new HashSet<UUID>();
    private static String defsJson = "{\"version\":6,\"chapters\":[],\"quests\":[],\"dailies\":[]}";

    private static final Map<String, String> LEGACY_MAP = new HashMap<String, String>();
    static {
        LEGACY_MAP.put("story_first_night", "q_first_night");
        LEGACY_MAP.put("story_combat_basics", "q_steel_reflex");
        LEGACY_MAP.put("story_level5", "q_awakening_stats");
        LEGACY_MAP.put("story_survival", "q_cooking_pot");
        LEGACY_MAP.put("story_first_armory", "q_weapon_forge");
        LEGACY_MAP.put("story_screamer", "q_screamer");
        LEGACY_MAP.put("story_build", "q_class_build");
        LEGACY_MAP.put("story_elites", "q_marked_elites");
        LEGACY_MAP.put("story_bloodmoon", "q_bloodmoon");
        LEGACY_MAP.put("story_jeweler", "q_jeweler_bench");
        LEGACY_MAP.put("story_exchange", "q_soul_exchange");
        LEGACY_MAP.put("story_grimoire", "q_grimoire");
        LEGACY_MAP.put("story_altar", "q_relic_altar");
        LEGACY_MAP.put("story_boss", "q_boss_plague");
        LEGACY_MAP.put("story_domain", "q_domain_expand");
        LEGACY_MAP.put("story_undying_king", "q_boss_king");
        LEGACY_MAP.put("story_level100", "q_sovereign");
        LEGACY_MAP.put("m_blade", "q_style_melee");
        LEGACY_MAP.put("m_bow", "q_style_ranged");
        LEGACY_MAP.put("m_gun", "q_style_gun");
        LEGACY_MAP.put("m_fist", "q_style_martial");
        LEGACY_MAP.put("m_legend", "q_legend_weapon");
    }

    private Quests() {
    }

    /** A quest file written by an older version still tells new players to press skills they do not have yet. Edited tips are left alone. */
    private static void retip(QuestDefs.Quest q) {
        if ("Hold any weapon and press Z / X / C for skills. Tap Left Alt on amber attack glints to parry, or double-tap WASD to dodge.".equals(q.tip)) {
            q.tip = "Zombies come out after dark. Hold any weapon, hold X until its Heavy skill is charged, then let go. Tap Left Alt on amber attack glints to parry, or double-tap WASD to dodge.";
        } else if ("Press Z (Quick), hold X (Heavy), or press C (Art). Double-tap WASD to dodge or tap Left Alt on an amber glint. Pick 1 Iron weapon below!".equals(q.tip)) {
            q.tip = "X (Heavy) works from the start: hold it, then let go. Z opens at 9 WPN points and C at 47. Double-tap WASD to dodge or tap Left Alt on an amber glint. Pick 1 Iron weapon below!";
        }
    }

    public static void load() {
        File dir = new File(Loader.instance().getConfigDir(), "undyingarcana/quests");
        try {
            File defFile = new File(dir, "default.json");
            File[] existing = dir.isDirectory() ? dir.listFiles((d, n) -> n.endsWith(".json")) : null;
            boolean needRefresh = existing == null || existing.length == 0;
            if (!needRefresh && defFile.isFile()) {
                try (InputStreamReader dr = new InputStreamReader(Files.newInputStream(defFile.toPath(), new OpenOption[0]), StandardCharsets.UTF_8)) {
                    QuestDefs.Pack oldPack = QuestDefs.GSON.fromJson((Reader) dr, QuestDefs.Pack.class);
                    if (oldPack == null || oldPack.version < PACK_VERSION) {
                        needRefresh = true;
                        File bak = new File(dir, "default.json.pre020.bak");
                        if (!bak.exists()) {
                            Files.copy(defFile.toPath(), bak.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        }
                        LOG.info("Upgrading quest pack default.json to v" + PACK_VERSION + " (old file backed up to default.json.pre020.bak)");
                    }
                } catch (Exception ignore) {
                    needRefresh = true;
                }
            }
            if (needRefresh) {
                dir.mkdirs();
                try (InputStream in = Quests.class.getResourceAsStream("/assets/undyingarcana/quests/default.json")) {
                    if (in != null) {
                        Files.copy(in, defFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            try (InputStream in = Quests.class.getResourceAsStream("/assets/undyingarcana/quests/overrides.json")) {
                if (in != null) {
                    dir.mkdirs();
                    Files.copy(in, new File(dir, "zz_ua_overrides.json").toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            LinkedHashMap<String, QuestDefs.Chapter> chapters = new LinkedHashMap<String, QuestDefs.Chapter>();
            LinkedHashMap<String, QuestDefs.Quest> all = new LinkedHashMap<String, QuestDefs.Quest>();
            LinkedHashMap<String, QuestDefs.Quest> dailies = new LinkedHashMap<String, QuestDefs.Quest>();
            File[] files = dir.listFiles((d, n) -> n.endsWith(".json"));
            if (files != null) {
                Arrays.sort(files);
                for (File f : files) {
                    try (InputStreamReader r = new InputStreamReader(Files.newInputStream(f.toPath(), new OpenOption[0]), StandardCharsets.UTF_8)) {
                        QuestDefs.Pack pack = QuestDefs.GSON.fromJson((Reader) r, QuestDefs.Pack.class);
                        if (pack == null) continue;
                        if (pack.remove != null) {
                            for (String rem : pack.remove) {
                                all.remove(rem);
                                dailies.remove(rem);
                            }
                        }
                        if (pack.chapters != null) {
                            for (QuestDefs.Chapter ch : pack.chapters) {
                                if (ch != null && ch.id != null && !ch.id.isEmpty()) {
                                    chapters.put(ch.id, ch);
                                }
                            }
                        }
                        if (pack.quests != null) {
                            for (QuestDefs.Quest q : pack.quests) {
                                if (q == null || q.id == null || q.id.isEmpty()) continue;
                                Quests.retip(q);
                                if ("daily".equals(q.repeat) && (q.chapter == null || q.chapter.isEmpty() || "ch_daily".equals(q.chapter))) {
                                    q.chapter = "ch_daily";
                                    q.retro = false;
                                    dailies.put(q.id, q);
                                } else {
                                    all.put(q.id, q);
                                }
                            }
                        }
                        if (pack.dailies != null) {
                            for (QuestDefs.Quest q : pack.dailies) {
                                if (q == null || q.id == null || q.id.isEmpty()) continue;
                                q.chapter = "ch_daily";
                                q.repeat = "daily";
                                q.retro = false;
                                dailies.put(q.id, q);
                            }
                        }
                    } catch (Exception e) {
                        LOG.error("Bad quest file " + f.getName() + ": " + e.getMessage());
                    }
                }
            }
            if (chapters.isEmpty()) {
                QuestDefs.Chapter defCh = new QuestDefs.Chapter();
                defCh.id = "ch_awakening";
                defCh.title = "Quests";
                defCh.shortTitle = "Quests";
                chapters.put(defCh.id, defCh);
            }
            QuestDefs.CHAPTERS = chapters;
            QuestDefs.ALL = all;
            QuestDefs.DAILIES = dailies;
            QuestDefs.Pack out = new QuestDefs.Pack();
            out.version = PACK_VERSION;
            out.chapters.addAll(chapters.values());
            out.quests.addAll(all.values());
            out.dailies.addAll(dailies.values());
            defsJson = new Gson().toJson(out);
            LOG.info("Loaded " + chapters.size() + " chapters, " + all.size() + " quests, " + dailies.size() + " daily bounties from " + dir);
        } catch (Exception e) {
            LOG.error("Could not load quests", (Throwable) e);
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

    public static int playerTier(EntityPlayer p) {
        int lv = Stats.on(p.world) ? Stats.level(p) : 1;
        return lv < 16 ? 1 : (lv < 45 ? 2 : 3);
    }

    private static boolean isDaily(QuestDefs.Quest q) {
        return q != null && ("daily".equals(q.repeat) || "ch_daily".equals(q.chapter) || QuestDefs.DAILIES.containsKey(q.id));
    }

    private static NBTTagCompound dailyTag(EntityPlayer p) {
        NBTTagCompound pp = Quests.pp(p);
        NBTTagCompound dt = pp.getCompoundTag("ua_daily");
        long day = Quests.today(p);
        NBTTagList ids = dt.getTagList("ids", 8);
        boolean valid = dt.getLong("day") == day && ids.tagCount() > 0;
        if (valid) {
            for (int i = 0; i < ids.tagCount(); ++i) {
                if (!QuestDefs.DAILIES.containsKey(ids.getStringTagAt(i))) {
                    valid = false;
                    break;
                }
            }
        }
        if (!valid && !QuestDefs.DAILIES.isEmpty()) {
            int tier = Quests.playerTier(p);
            List<String> picked = Quests.rollDailyIds(p, tier, Collections.<String>emptySet(), Collections.<String>emptyList(), DAILY_COUNT);
            NBTTagCompound allQ = pp.getCompoundTag("ua_q");
            for (String oldId : QuestDefs.DAILIES.keySet()) {
                allQ.removeTag(oldId);
            }
            pp.setTag("ua_q", allQ);
            dt = new NBTTagCompound();
            dt.setLong("day", day);
            dt.setInteger("tier", tier);
            dt.setBoolean("freeReroll", true);
            dt.setBoolean("bonusClaimed", false);
            dt.setInteger("seed", 0);
            NBTTagList nl = new NBTTagList();
            for (String id : picked) {
                nl.appendTag(new NBTTagString(id));
            }
            dt.setTag("ids", nl);
            pp.setTag("ua_daily", dt);
        }
        return dt;
    }

    private static List<String> rollDailyIds(EntityPlayer p, int tier, Set<String> exclude, List<String> keep, int want) {
        ArrayList<String> primary = new ArrayList<String>();
        ArrayList<String> fallback = new ArrayList<String>();
        for (QuestDefs.Quest q : QuestDefs.DAILIES.values()) {
            if (exclude.contains(q.id) || keep.contains(q.id)) continue;
            if (q.tier == tier) {
                primary.add(q.id);
            } else {
                fallback.add(q.id);
            }
        }
        Random rng = new Random(p.getUniqueID().getLeastSignificantBits() ^ (Quests.today(p) * 31337L) ^ System.nanoTime());
        Collections.shuffle(primary, rng);
        Collections.shuffle(fallback, rng);
        ArrayList<String> out = new ArrayList<String>(keep);
        for (String id : primary) {
            if (out.size() >= want) break;
            out.add(id);
        }
        for (String id : fallback) {
            if (out.size() >= want) break;
            out.add(id);
        }
        return out;
    }

    private static List<QuestDefs.Quest> activeDailies(EntityPlayer p) {
        ArrayList<QuestDefs.Quest> out = new ArrayList<QuestDefs.Quest>();
        if (QuestDefs.DAILIES.isEmpty()) {
            return out;
        }
        NBTTagCompound dt = Quests.dailyTag(p);
        NBTTagList ids = dt.getTagList("ids", 8);
        for (int i = 0; i < ids.tagCount(); ++i) {
            QuestDefs.Quest q = QuestDefs.DAILIES.get(ids.getStringTagAt(i));
            if (q != null) {
                out.add(q);
            }
        }
        return out;
    }

    private static List<QuestDefs.Quest> allCandidates(EntityPlayer p) {
        ArrayList<QuestDefs.Quest> out = new ArrayList<QuestDefs.Quest>(QuestDefs.ALL.size() + DAILY_COUNT);
        out.addAll(QuestDefs.ALL.values());
        out.addAll(Quests.activeDailies(p));
        return out;
    }

    private static NBTTagCompound entry(EntityPlayer p, QuestDefs.Quest q) {
        int[] prog;
        NBTTagCompound all = Quests.pp(p).getCompoundTag("ua_q");
        Quests.pp(p).setTag("ua_q", all);
        NBTTagCompound e = all.getCompoundTag(q.id);
        if (Quests.isDaily(q) && e.getBoolean("c") && e.getLong("day") < Quests.today(p)) {
            e = new NBTTagCompound();
        }
        if ((prog = e.getIntArray("p")).length != q.goals.size()) {
            e.setIntArray("p", Arrays.copyOf(prog, q.goals.size()));
        }
        all.setTag(q.id, e);
        if (!Quests.isDaily(q)) {
            Quests.shareClan(p, q, e);
        }
        return e;
    }

    /** The clan's shared record for a quest, or null outside a clan. */
    static NBTTagCompound clanEntry(EntityPlayer p, QuestDefs.Quest q) {
        if (Quests.isDaily(q)) {
            return null;
        }
        Clans.Clan c = Clans.clanOf(p);
        if (c == null) {
            return null;
        }
        NBTTagCompound ce = c.quests.getCompoundTag(q.id);
        int[] cp = ce.getIntArray("p");
        if (cp.length != q.goals.size()) {
            ce.setIntArray("p", Arrays.copyOf(cp, q.goals.size()));
        }
        c.quests.setTag(q.id, ce);
        return ce;
    }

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

    static int[] progress(EntityPlayer p, QuestDefs.Quest q) {
        return Quests.entry(p, q).getIntArray("p").clone();
    }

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
            } catch (IllegalArgumentException ignore) {}
        }
        return out;
    }

    public static boolean claimed(EntityPlayer p, QuestDefs.Quest q) {
        return Quests.entry(p, q).getBoolean("c");
    }

    public static boolean complete(EntityPlayer p, QuestDefs.Quest q) {
        int[] prog = Quests.entry(p, q).getIntArray("p");
        for (int i = 0; i < q.goals.size(); ++i) {
            if (prog[i] >= q.goals.get(i).count) continue;
            return false;
        }
        return true;
    }

    public static boolean unlocked(EntityPlayer p, QuestDefs.Quest q) {
        for (String r : q.requires) {
            QuestDefs.Quest req = QuestDefs.find(r);
            if (req == null || Quests.claimed(p, req) || Quests.complete(p, req)) continue;
            return false;
        }
        return true;
    }

    private static boolean active(EntityPlayer p, QuestDefs.Quest q) {
        return Quests.unlocked(p, q) && !Quests.claimed(p, q);
    }

    private static void bump(EntityPlayer p, QuestDefs.Quest q, int goal, int amount, boolean set) {
        NBTTagCompound e = Quests.entry(p, q);
        int[] prog = e.getIntArray("p");
        if (goal < 0 || goal >= prog.length) {
            return;
        }
        int cap = q.goals.get(goal).count;
        int v = set ? Math.min(cap, amount) : Math.min(cap, prog[goal] + amount);
        boolean inClan = !Quests.isDaily(q) && Quests.clanEntry(p, q) != null;
        if (set && (inClan || q.retro)) {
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
        if (!Quests.isDaily(q)) {
            Quests.shareClan(p, q, e);
        }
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
        EntityPlayerMP killer = src instanceof EntityPlayerMP ? (EntityPlayerMP) src : PackSystems.lastHitPlayer(dead);
        boolean sharedBoss = dead instanceof EntityLSBoss || dead.getTags().contains("ua_warlord") || dead.getTags().contains("ua_miniboss");
        ArrayList<EntityPlayerMP> credit = new ArrayList<EntityPlayerMP>();
        if (killer != null && killer.world == dead.world) {
            credit.add(killer);
        }
        if (sharedBoss) {
            for (EntityPlayer o : dead.world.playerEntities) {
                if (!(o instanceof EntityPlayerMP) || o.isDead || o.isSpectator() || !(o.getDistanceSq(dead) <= 2304.0) || credit.contains(o)) continue;
                credit.add((EntityPlayerMP) o);
            }
        }
        HashSet<String> clansDone = new HashSet<String>();
        for (EntityPlayerMP p : credit) {
            Clans.Clan pc = Clans.clanOf(p);
            boolean clanSkip = pc != null && !clansDone.add(pc.id);
            String with = Quests.weaponKind(p);
            for (QuestDefs.Quest q : Quests.allCandidates(p)) {
                if (clanSkip && !Quests.isDaily(q)) continue;
                if (!Quests.active(p, q)) continue;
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
            EntityUAZombie z = (EntityUAZombie) e;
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
        ResourceLocation key = EntityList.getKey((Entity) e);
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

    private static void recordCraftHistory(EntityPlayer p, String itemId) {
        if (p == null || itemId == null || itemId.isEmpty()) {
            return;
        }
        NBTTagCompound hist = Quests.pp(p).getCompoundTag("ua_q_craft");
        hist.setInteger(itemId, hist.getInteger(itemId) + 1);
        Quests.pp(p).setTag("ua_q_craft", hist);
    }

    private static int craftHistoryCount(EntityPlayer p, String pattern) {
        NBTTagCompound hist = Quests.pp(p).getCompoundTag("ua_q_craft");
        int total = 0;
        for (String k : hist.getKeySet()) {
            if (QuestDefs.glob(pattern, k)) {
                total += hist.getInteger(k);
            }
        }
        return total;
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent e) {
        if (e.player.world.isRemote || e.crafting.isEmpty() || !Quests.on(e.player.world)) {
            return;
        }
        String id = String.valueOf(e.crafting.getItem().getRegistryName());
        Quests.recordCraftHistory(e.player, id);
        for (QuestDefs.Quest q : Quests.allCandidates(e.player)) {
            if (!Quests.active(e.player, q)) continue;
            for (int i = 0; i < q.goals.size(); ++i) {
                QuestDefs.Goal g = q.goals.get(i);
                if (!("craft".equals(g.type) || "craft_or_have".equals(g.type)) || !QuestDefs.glob(g.target, id)) continue;
                Quests.bump(e.player, q, i, e.crafting.getCount(), false);
            }
        }
        if (e.player instanceof EntityPlayerMP && DIRTY.remove(e.player.getUniqueID())) {
            Quests.syncProgress((EntityPlayerMP) e.player);
        }
    }

    public static void recordAction(EntityPlayer p, String action, int amount) {
        if (p != null && !p.world.isRemote && amount > 0) {
            Tutorial.onAction(p, action);
        }
        if (p == null || p.world.isRemote || amount <= 0 || !Quests.on(p.world)) {
            return;
        }
        NBTTagCompound hist = Quests.pp(p).getCompoundTag("ua_q_act");
        hist.setInteger(action, hist.getInteger(action) + amount);
        Quests.pp(p).setTag("ua_q_act", hist);
        for (QuestDefs.Quest q : Quests.allCandidates(p)) {
            if (!Quests.active(p, q)) continue;
            for (int i = 0; i < q.goals.size(); ++i) {
                QuestDefs.Goal g = q.goals.get(i);
                if (!"action".equals(g.type) || !action.equals(g.target)) continue;
                Quests.bump(p, q, i, amount, false);
            }
        }
        if (p instanceof EntityPlayerMP && DIRTY.remove(p.getUniqueID())) {
            Quests.syncProgress((EntityPlayerMP) p);
        }
    }

    public static void bloodMoonSurvived(EntityPlayer p) {
        Story.moonSurvived(p);
        if (!Quests.on(p.world)) {
            return;
        }
        Clans.Clan c = Clans.clanOf(p);
        boolean clanAlready = false;
        if (c != null) {
            if (c.quests.getLong("_bm") == Quests.today(p) + 1L) {
                clanAlready = true;
            } else {
                c.quests.setLong("_bm", Quests.today(p) + 1L);
            }
        }
        for (QuestDefs.Quest q : Quests.allCandidates(p)) {
            if (clanAlready && !Quests.isDaily(q)) continue;
            if (!Quests.active(p, q)) continue;
            for (int i = 0; i < q.goals.size(); ++i) {
                if (!"bloodmoon".equals(q.goals.get(i).type)) continue;
                Quests.bump(p, q, i, 1, false);
            }
        }
    }

    private static int maxWeaponLevel(EntityPlayer p) {
        int best = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (!s.isEmpty() && WeaponLevel.levelable(s)) {
                best = Math.max(best, WeaponLevel.level(s));
            }
        }
        return best;
    }

    private static int pickedWeaponTalents(EntityPlayer p) {
        int total = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (!s.isEmpty() && WeaponLevel.levelable(s)) {
                for (int t = 0; t < 3; ++t) {
                    if (WeaponLevel.picked(s, t) > 0) {
                        ++total;
                    }
                }
            }
        }
        return total;
    }

    private static int socketedJewelsCount(EntityPlayer p) {
        int total = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (!s.isEmpty() && Gear.isGear(s)) {
                total += Gear.jewels(s).tagCount();
            }
        }
        return total;
    }

    private static int maxElementLevel(EntityPlayer p) {
        int best = 1;
        for (int el = 0; el < 8; ++el) {
            best = Math.max(best, ElementMastery.level(p, el));
        }
        return best;
    }

    private static boolean hasGateRank(EntityPlayer p, int minRank) {
        int mask = Stats.data(p).getInteger("ua_gate_first");
        for (int r = Math.max(0, minRank); r < 6; ++r) {
            if ((mask & (1 << r)) != 0) {
                return true;
            }
        }
        return false;
    }

    private static void evaluateRetroactive(EntityPlayer p, String biome) {
        NBTTagCompound actHist = Quests.pp(p).getCompoundTag("ua_q_act");
        for (QuestDefs.Quest q : Quests.allCandidates(p)) {
            if (!Quests.active(p, q) || Quests.complete(p, q)) continue;
            for (int i = 0; i < q.goals.size(); ++i) {
                QuestDefs.Goal g = q.goals.get(i);
                int v = -1;
                switch (g.type) {
                    case "item": {
                        v = Quests.countItems(p, g.target);
                        break;
                    }
                    case "craft_or_have": {
                        int inv = Quests.countItems(p, g.target);
                        int hist = q.retro ? Quests.craftHistoryCount(p, g.target) : 0;
                        v = Math.max(inv, hist);
                        break;
                    }
                    case "level": {
                        int lv = Stats.level(p);
                        v = lv >= g.count ? lv : 0;
                        break;
                    }
                    case "build": {
                        int b = Stats.build(p);
                        boolean ok = "any".equals(g.target) || g.target.isEmpty() ? b != 0 && b != 30 : Builds.NAME[b].equalsIgnoreCase(g.target);
                        v = ok ? 1 : 0;
                        break;
                    }
                    case "biome": {
                        if (biome != null && biome.contains(g.target.toLowerCase())) {
                            v = 1;
                        }
                        break;
                    }
                    case "wpn_level": {
                        int wl = Quests.maxWeaponLevel(p);
                        v = wl >= g.count ? wl : wl;
                        break;
                    }
                    case "el_level": {
                        int el = Quests.maxElementLevel(p);
                        v = el >= g.count ? el : el;
                        break;
                    }
                    case "relic_worn": {
                        v = Stats.data(p).getTagList("relics", 10).tagCount();
                        break;
                    }
                    case "gate_rank": {
                        int minR = 0;
                        try {
                            minR = Integer.parseInt(g.target);
                        } catch (Exception ignore) {}
                        v = Quests.hasGateRank(p, minR) ? 1 : 0;
                        break;
                    }
                    case "grimoire_bound": {
                        v = Magic.hasGrimoire(p) || Quests.countItems(p, "undyingarcana:grimoire") > 0 ? 1 : 0;
                        break;
                    }
                    case "action": {
                        if (!q.retro) break;
                        int h = actHist.getInteger(g.target);
                        if ("spend_stat".equals(g.target)) {
                            int spent = 0;
                            for (int sv : Stats.stats(p)) spent += sv;
                            h = Math.max(h, spent);
                        } else if ("weapon_talent".equals(g.target)) {
                            h = Math.max(h, Quests.pickedWeaponTalents(p));
                        } else if ("socket_gem".equals(g.target)) {
                            h = Math.max(h, Quests.socketedJewelsCount(p));
                        } else if ("gate_enter".equals(g.target) || "gate_clear".equals(g.target)) {
                            h = Math.max(h, Integer.bitCount(Stats.data(p).getInteger("ua_gate_first")));
                        } else if ("cook_stew".equals(g.target)) {
                            h = Math.max(h, Quests.countItems(p, "undyingarcana:stew"));
                        }
                        if (h > 0) {
                            v = h;
                        }
                        break;
                    }
                }
                if (v >= 0) {
                    Quests.bump(p, q, i, v, true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || p.ticksExisted % 40 != 7 || !(p instanceof EntityPlayerMP) || !Quests.on(p.world)) {
            return;
        }
        // Check day roll for rotating daily bounties
        NBTTagCompound dtBefore = Quests.pp(p).getCompoundTag("ua_daily");
        long prevDay = dtBefore.getLong("day");
        Quests.dailyTag(p);
        if (prevDay != Quests.today(p)) {
            DIRTY.add(p.getUniqueID());
        }
        String biome = String.valueOf(p.world.getBiome(p.getPosition()).getRegistryName()).toLowerCase();
        Quests.evaluateRetroactive(p, biome);
        if (DIRTY.remove(p.getUniqueID())) {
            Quests.syncProgress((EntityPlayerMP) p);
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
        Quests.act(p, op, id, 0);
    }

    public static void act(EntityPlayerMP p, int op, String id, int arg) {
        if (op >= Story.OP_FINISH) {
            Story.act(p, op, id, arg);
            return;
        }
        if (op >= Tutorial.OP_OPENED) {
            Tutorial.act(p, op);
            return;
        }
        if (!Quests.on(p.world)) {
            return;
        }
        QuestDefs.Quest q = QuestDefs.find(id);
        NBTTagCompound pp = Quests.pp(p);
        List<String> tracked = Quests.tracked(p);
        switch (op) {
            case 0: {
                if (q == null || !Quests.unlocked(p, q) || Quests.claimed(p, q) || !Quests.complete(p, q)) {
                    return;
                }
                Quests.claim(p, q, arg);
                tracked.remove(q.id);
                Quests.evaluateRetroactive(p, null);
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
            case 4: {
                int claimedCount = 0;
                for (QuestDefs.Quest cq : Quests.allCandidates(p)) {
                    if (id != null && !id.isEmpty() && !id.equals(cq.effectiveChapter())) continue;
                    if (cq.choices != null && !cq.choices.isEmpty()) continue; // never auto-claim choice quests
                    if (!Quests.unlocked(p, cq) || Quests.claimed(p, cq) || !Quests.complete(p, cq)) continue;
                    Quests.claim(p, cq, 0);
                    tracked.remove(cq.id);
                    ++claimedCount;
                }
                if (claimedCount > 0) {
                    Quests.evaluateRetroactive(p, null);
                    for (QuestDefs.Quest next : QuestDefs.ALL.values()) {
                        if (tracked.size() >= 2 || !Quests.active(p, next) || tracked.contains(next.id)) continue;
                        tracked.add(next.id);
                    }
                }
                break;
            }
            case 5: {
                Quests.claimMilestone(p, id, arg);
                break;
            }
            case 6: {
                Quests.rerollDailies(p);
                break;
            }
            case 7: {
                Quests.claimDailyBonus(p);
                break;
            }
            default: {
                return;
            }
        }
        Quests.setTracked(p, tracked);
        Quests.syncProgress(p);
    }

    private static void giveRewards(EntityPlayerMP p, String title, int xp, List<String> fixed, List<String> choices, int choiceIdx) {
        ArrayList<ItemStack> parsed = new ArrayList<ItemStack>();
        if (fixed != null) {
            for (String spec : fixed) {
                try {
                    ItemStack s = Quests.parseStack(spec);
                    if (!s.isEmpty()) parsed.add(s);
                } catch (RuntimeException ex) {
                    LOG.warn("Bad quest reward '{}' in {}", spec, title);
                }
            }
        }
        if (choices != null && !choices.isEmpty()) {
            int idx = Math.max(0, Math.min(choices.size() - 1, choiceIdx));
            try {
                ItemStack s = Quests.parseStack(choices.get(idx));
                if (!s.isEmpty()) parsed.add(s);
            } catch (RuntimeException ex) {
                LOG.warn("Bad choice reward '{}' in {}", choices.get(idx), title);
            }
        }
        if (xp > 0) {
            if (Stats.on(p.world)) {
                Stats.addXp(p, xp);
            } else {
                p.addExperience(xp);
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
        p.sendMessage(new TextComponentString("\u00a76Claimed: \u00a7f" + title + (xp > 0 ? "\u00a77 (+" + xp + " XP)" : "") + (pouch.tagCount() > 0 ? "\u00a7e - overflow sent to Reward Pouch" : "")));
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.player.levelup", 0.8f, 1.2f);
    }

    private static void claim(EntityPlayerMP p, QuestDefs.Quest q, int choiceIdx) {
        NBTTagCompound e = Quests.entry(p, q);
        e.setBoolean("c", true);
        e.setLong("day", Quests.today(p));
        Quests.giveRewards(p, q.title, q.xp, q.items, q.choices, choiceIdx);
    }

    private static Set<String> claimedMilestones(EntityPlayer p) {
        HashSet<String> out = new HashSet<String>();
        NBTTagList l = Quests.pp(p).getTagList("ua_q_mc", 8);
        for (int i = 0; i < l.tagCount(); ++i) {
            out.add(l.getStringTagAt(i));
        }
        return out;
    }

    private static void claimMilestone(EntityPlayerMP p, String chapterId, int choiceIdx) {
        QuestDefs.Chapter ch = QuestDefs.CHAPTERS.get(chapterId);
        if (ch == null || ch.daily || ch.milestoneNeed <= 0) {
            return;
        }
        Set<String> mc = Quests.claimedMilestones(p);
        if (mc.contains(ch.id)) {
            return;
        }
        int done = 0;
        for (QuestDefs.Quest q : QuestDefs.ALL.values()) {
            if (ch.id.equals(q.effectiveChapter()) && Quests.claimed(p, q)) {
                ++done;
            }
        }
        if (done < ch.milestoneNeed) {
            return;
        }
        NBTTagList l = Quests.pp(p).getTagList("ua_q_mc", 8);
        l.appendTag(new NBTTagString(ch.id));
        Quests.pp(p).setTag("ua_q_mc", l);
        Quests.giveRewards(p, ch.shortTitle + " Milestone Chest", ch.milestoneXp, ch.milestoneItems, ch.milestoneChoices, choiceIdx);
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:ui.toast.challenge_complete", 0.9f, 1.0f);
    }

    private static void rerollDailies(EntityPlayerMP p) {
        if (QuestDefs.DAILIES.isEmpty()) {
            return;
        }
        NBTTagCompound dt = Quests.dailyTag(p);
        boolean free = dt.getBoolean("freeReroll");
        if (!free) {
            if (!Coins.spend(p, REROLL_COST)) {
                p.sendMessage(new TextComponentString("\u00a7cNeed " + REROLL_COST + " Soul Coins to reroll Daily Bounties."));
                return;
            }
        } else {
            dt.setBoolean("freeReroll", false);
        }
        ArrayList<String> keep = new ArrayList<String>();
        HashSet<String> exclude = new HashSet<String>();
        NBTTagList oldIds = dt.getTagList("ids", 8);
        NBTTagCompound allQ = Quests.pp(p).getCompoundTag("ua_q");
        for (int i = 0; i < oldIds.tagCount(); ++i) {
            String oid = oldIds.getStringTagAt(i);
            QuestDefs.Quest q = QuestDefs.DAILIES.get(oid);
            if (q != null && Quests.claimed(p, q)) {
                keep.add(oid);
            } else {
                exclude.add(oid);
                allQ.removeTag(oid);
            }
        }
        int tier = Quests.playerTier(p);
        dt.setInteger("tier", tier);
        List<String> rolled = Quests.rollDailyIds(p, tier, exclude, keep, DAILY_COUNT);
        if (rolled.size() < DAILY_COUNT) {
            rolled = Quests.rollDailyIds(p, tier, Collections.<String>emptySet(), keep, DAILY_COUNT);
        }
        NBTTagList nl = new NBTTagList();
        for (String nid : rolled) {
            nl.appendTag(new NBTTagString(nid));
        }
        dt.setTag("ids", nl);
        Quests.pp(p).setTag("ua_daily", dt);
        Quests.pp(p).setTag("ua_q", allQ);
        p.sendMessage(new TextComponentString("\u00a7b\u2726 Daily Bounties refreshed" + (free ? " \u00a77(Free daily reroll used)." : " \u00a77(-" + REROLL_COST + " Soul Coins).")));
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:ui.button.click", 0.7f, 1.3f);
    }

    private static void claimDailyBonus(EntityPlayerMP p) {
        NBTTagCompound dt = Quests.dailyTag(p);
        if (dt.getBoolean("bonusClaimed")) {
            return;
        }
        int done = 0;
        for (QuestDefs.Quest dq : Quests.activeDailies(p)) {
            if (Quests.claimed(p, dq)) ++done;
        }
        if (done < DAILY_BONUS_NEED) {
            return;
        }
        dt.setBoolean("bonusClaimed", true);
        Quests.pp(p).setTag("ua_daily", dt);
        int tier = Math.max(1, Math.min(3, dt.getInteger("tier")));
        int xp = tier == 1 ? 150 : (tier == 2 ? 300 : 500);
        int coins = tier == 1 ? 30 : (tier == 2 ? 60 : 100);
        int shards = tier == 1 ? 1 : (tier == 2 ? 2 : 4);
        List<String> items = Arrays.asList("undyingarcana:soul_coin*" + coins, "undyingarcana:relic_shard*" + shards);
        Quests.giveRewards(p, "Daily Bonus Chest (Tier " + tier + ")", xp, items, null, 0);
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:ui.toast.challenge_complete", 0.9f, 1.0f);
    }

    static ItemStack parseStack(String spec) {
        if (spec == null || spec.trim().isEmpty()) {
            return ItemStack.EMPTY;
        }
        String s = spec.trim();
        int count = 1;
        int meta = 0;
        int star = s.lastIndexOf(42);
        if (star > 0) {
            count = Integer.parseInt(s.substring(star + 1));
            s = s.substring(0, star);
        }
        int at = s.indexOf(64);
        if (at > 0) {
            meta = Integer.parseInt(s.substring(at + 1));
            s = s.substring(0, at);
        }
        Item item = Item.getByNameOrId(s);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count, meta);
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

    private static void migrateLegacy(EntityPlayerMP p) {
        NBTTagCompound pp = Quests.pp(p);
        if (pp.getBoolean("ua_q_mig4")) {
            return;
        }
        pp.setBoolean("ua_q_mig4", true);
        NBTTagCompound allQ = pp.getCompoundTag("ua_q");
        for (Map.Entry<String, String> me : LEGACY_MAP.entrySet()) {
            String oldId = me.getKey();
            String newId = me.getValue();
            if (!allQ.hasKey(oldId) || allQ.hasKey(newId)) continue;
            NBTTagCompound oe = allQ.getCompoundTag(oldId);
            QuestDefs.Quest nq = QuestDefs.ALL.get(newId);
            if (nq == null) continue;
            if (oe.getBoolean("c")) {
                NBTTagCompound ne = new NBTTagCompound();
                int[] full = new int[nq.goals.size()];
                for (int i = 0; i < full.length; ++i) full[i] = nq.goals.get(i).count;
                ne.setIntArray("p", full);
                ne.setBoolean("c", true);
                ne.setLong("day", oe.getLong("day"));
                allQ.setTag(newId, ne);
            }
        }
        pp.setTag("ua_q", allQ);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        boolean on = Quests.on(p.world);
        int chunk = 10000;
        int total = Math.max(1, (defsJson.length() + chunk - 1) / chunk);
        for (int i = 0; i < total; ++i) {
            String part = on ? defsJson.substring(i * chunk, Math.min(defsJson.length(), (i + 1) * chunk)) : "";
            SkillNet.NET.sendTo(new SkillNet.MsgQuestDefs(on, i, on ? total : 1, part), p);
            if (!on) break;
        }
        if (on) {
            Quests.migrateLegacy(p);
            Quests.dailyTag(p);
            Quests.evaluateRetroactive(p, null);
            List<String> curTracked = Quests.tracked(p);
            curTracked.removeIf(id -> {
                QuestDefs.Quest q = QuestDefs.find(id);
                return q == null || Quests.claimed(p, q);
            });
            if (curTracked.isEmpty()) {
                for (QuestDefs.Quest q : QuestDefs.ALL.values()) {
                    if (curTracked.size() >= 2 || !Quests.active(p, q)) continue;
                    curTracked.add(q.id);
                }
            }
            Quests.setTracked(p, curTracked);
            Quests.syncProgress(p);
        }
    }

    static void syncProgress(EntityPlayerMP p) {
        JsonObject root = new JsonObject();
        JsonObject qs = new JsonObject();
        for (QuestDefs.Quest q : Quests.allCandidates(p)) {
            NBTTagCompound e = Quests.entry(p, q);
            int[] arr = e.getIntArray("p");
            boolean c = e.getBoolean("c");
            boolean any = c;
            if (!any) {
                for (int v : arr) {
                    if (v > 0) {
                        any = true;
                        break;
                    }
                }
            }
            if (!any) continue;
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            for (int v : arr) {
                a.add(new JsonPrimitive(v));
            }
            o.add("p", a);
            o.addProperty("c", Boolean.valueOf(c));
            qs.add(q.id, o);
        }
        root.add("q", qs);
        JsonArray t = new JsonArray();
        for (String s : Quests.tracked(p)) {
            t.add(new JsonPrimitive(s));
        }
        root.add("t", t);
        JsonArray mc = new JsonArray();
        for (String cid : Quests.claimedMilestones(p)) {
            mc.add(new JsonPrimitive(cid));
        }
        root.add("mc", mc);
        root.addProperty("pouch", Integer.valueOf(Quests.pp(p).getTagList("ua_pouch", 10).tagCount()));

        NBTTagCompound dt = Quests.dailyTag(p);
        JsonObject dj = new JsonObject();
        dj.addProperty("day", Long.valueOf(dt.getLong("day")));
        dj.addProperty("tier", Integer.valueOf(Math.max(1, dt.getInteger("tier"))));
        dj.addProperty("freeReroll", Boolean.valueOf(dt.getBoolean("freeReroll")));
        dj.addProperty("bonusClaimed", Boolean.valueOf(dt.getBoolean("bonusClaimed")));
        JsonArray dids = new JsonArray();
        NBTTagList dl = dt.getTagList("ids", 8);
        for (int i = 0; i < dl.tagCount(); ++i) {
            dids.add(new JsonPrimitive(dl.getStringTagAt(i)));
        }
        dj.add("ids", dids);
        root.add("daily", dj);
        SkillNet.NET.sendTo(new SkillNet.MsgQuestProg(root.toString()), p);
    }

    public static class Command extends CommandBase {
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
                    Command.notifyCommandListener(sender, (ICommand) this, "Reloaded " + QuestDefs.CHAPTERS.size() + " chapters, " + QuestDefs.ALL.size() + " quests, " + QuestDefs.DAILIES.size() + " dailies", new Object[0]);
                    return;
                }
                case "complete": {
                    if (args.length < 2) {
                        throw new WrongUsageException(this.getUsage(sender), new Object[0]);
                    }
                    EntityPlayerMP p = args.length > 2 ? Command.getPlayer(server, sender, args[2]) : Command.getCommandSenderAsPlayer(sender);
                    QuestDefs.Quest q = QuestDefs.find(args[1]);
                    if (q == null) {
                        throw new CommandException("No quest " + args[1], new Object[0]);
                    }
                    for (int i = 0; i < q.goals.size(); ++i) {
                        Quests.bump(p, q, i, q.goals.get(i).count, true);
                    }
                    Quests.syncProgress(p);
                    return;
                }
                case "reset": {
                    EntityPlayerMP p = args.length > 1 ? Command.getPlayer(server, sender, args[1]) : Command.getCommandSenderAsPlayer(sender);
                    NBTTagCompound pp = Quests.pp(p);
                    pp.removeTag("ua_q");
                    pp.removeTag("ua_qt");
                    pp.removeTag("ua_q_mc");
                    pp.removeTag("ua_q_craft");
                    pp.removeTag("ua_q_act");
                    pp.removeTag("ua_daily");
                    pp.removeTag("ua_q_mig4");
                    Clans.Clan clan = Clans.clanOf(p);
                    if (clan != null) {
                        clan.quests = new NBTTagCompound();
                        Clans.data(p.world).markDirty();
                    }
                    Quests.dailyTag(p);
                    Quests.syncProgress(p);
                    Command.notifyCommandListener(sender, (ICommand) this, "Quests of " + p.getName() + " reset", new Object[0]);
                    return;
                }
            }
            throw new WrongUsageException(this.getUsage(sender), new Object[0]);
        }

        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
            if (args.length == 1) {
                return Command.getListOfStringsMatchingLastWord(args, new String[]{"reload", "complete", "reset"});
            }
            if (args.length == 2 && "complete".equalsIgnoreCase(args[0])) {
                ArrayList<String> ids = new ArrayList<String>(QuestDefs.ALL.keySet());
                ids.addAll(QuestDefs.DAILIES.keySet());
                return Command.getListOfStringsMatchingLastWord(args, ids);
            }
            return new ArrayList<String>();
        }
    }
}
