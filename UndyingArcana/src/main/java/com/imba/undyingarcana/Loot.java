package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * config/undyingarcana/loot.json: what monsters drop. Only player kills drop anything; Looting adds +2% to every chance.
 * Zombie rates are percent chances per roll; elites roll twice. Tables list items or "special" drops.
 */
public final class Loot {
    private static final Logger LOG = LogManager.getLogger("UndyingArcana-Loot");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    /** Specials a table entry can name instead of an item. */
    public static final List<String> SPECIALS = Arrays.asList("supply", "mana_orb", "reagents", "gem", "legend_gem", "scroll", "rare_scroll",
            "arcane_art", "relic", "manual", "armory", "armory_rare", "shard", "blueprint", "tome",
            "manual_brawler", "manual_ironleg", "manual_tiger", "manual_stone", "manual_palm", "manual_arcane");

    public static final class Rates {
        public int supply, reagents, gem, scroll, shard;

        Rates() {
        }

        Rates(int supply, int reagents, int gem, int scroll, int shard) {
            this.supply = supply;
            this.reagents = reagents;
            this.gem = gem;
            this.scroll = scroll;
            this.shard = shard;
        }
    }

    public static final class Entry {
        public String item = "";
        public int meta;
        public String special = "";
        public int min = 1;
        public int max = 1;
        /** Percent, before Looting. */
        public float chance = 100.0f;

        static Entry item(String id, int min, int max, float chance) {
            Entry e = new Entry();
            e.item = id;
            e.min = min;
            e.max = max;
            e.chance = chance;
            return e;
        }

        static Entry special(String s, int min, int max, float chance) {
            Entry e = new Entry();
            e.special = s;
            e.min = min;
            e.max = max;
            e.chance = chance;
            return e;
        }
    }

    public static final class Config {
        public String _help = "Percent chances. Zombie rates: supply / reagents / gem / scroll / shard; elites roll twice with +eliteBonus on scroll and shard. "
                + "Table entries: either \"item\" (registry id, optional meta) or \"special\" (" + String.join(", ", SPECIALS) + "), with min/max count and chance. "
                + "Reload with /uareload.";
        public Map<String, Rates> zombies = new LinkedHashMap<>();
        public int eliteBonus = 2;
        public Map<String, List<Entry>> tables = new LinkedHashMap<>();
    }

    static Config cfg = defaults();

    private Loot() {
    }

    static Config defaults() {
        Config c = new Config();
        for (ZType t : ZType.values()) {
            switch (t) {
                case BRUTE:
                    c.zombies.put(t.id(), new Rates(35, 10, 3, 1, 8));
                    break;
                case ARMORED:
                    c.zombies.put(t.id(), new Rates(35, 10, 3, 1, 5));
                    break;
                case NECROMANCER:
                    c.zombies.put(t.id(), new Rates(60, 20, 6, 3, 20));
                    break;
                case SCREAMER:
                case SPITTER:
                case BLOATER:
                    c.zombies.put(t.id(), new Rates(18, 5, 1, 0, 1));
                    break;
                default:
                    c.zombies.put(t.id(), new Rates(10, 3, 0, 0, 0));
            }
        }
        c.tables.put("bandit", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:iron_ingot", 1, 3, 30),
                Entry.item("minecraft:bread", 1, 3, 35),
                Entry.item("minecraft:arrow", 2, 6, 25),
                Entry.item("minecraft:emerald", 1, 2, 10),
                Entry.special("supply", 1, 1, 15),
                Entry.special("gem", 1, 1, 3),
                Entry.special("scroll", 1, 1, 2),
                Entry.special("shard", 1, 1, 4))));
        c.tables.put("bandit_chief", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:gold_ingot", 2, 5, 100),
                Entry.item("minecraft:emerald", 2, 4, 60),
                Entry.special("shard", 2, 4, 100),
                Entry.special("gem", 1, 1, 50),
                Entry.special("rare_scroll", 1, 1, 30),
                Entry.special("armory", 1, 1, 25),
                Entry.special("manual_ironleg", 1, 1, 12))));
        c.tables.put("bandit_camp_chest", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:iron_ingot", 2, 6, 70),
                Entry.item("minecraft:gold_ingot", 1, 3, 40),
                Entry.item("minecraft:bread", 2, 6, 80),
                Entry.item("minecraft:arrow", 4, 12, 60),
                Entry.item("minecraft:leather", 2, 5, 50),
                Entry.special("gem", 1, 1, 20),
                Entry.special("scroll", 1, 1, 20),
                Entry.special("shard", 1, 3, 40),
                Entry.special("relic", 1, 1, 4))));
        c.tables.put("frost_zombie", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:snowball", 1, 4, 40),
                Entry.item("minecraft:packed_ice", 1, 1, 8),
                Entry.special("supply", 1, 1, 12),
                Entry.special("shard", 1, 1, 2))));
        c.tables.put("husk_zombie", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:sand", 1, 3, 30),
                Entry.item("minecraft:gold_nugget", 1, 4, 20),
                Entry.special("supply", 1, 1, 12),
                Entry.special("shard", 1, 1, 2))));
        c.tables.put("bog_zombie", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:slime_ball", 1, 3, 35),
                Entry.item("minecraft:fermented_spider_eye", 1, 1, 8),
                Entry.special("reagents", 1, 1, 10),
                Entry.special("shard", 1, 1, 2))));
        c.tables.put("cinder_zombie", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:blaze_powder", 1, 2, 30),
                Entry.item("minecraft:magma_cream", 1, 2, 15),
                Entry.special("supply", 1, 1, 12),
                Entry.special("shard", 1, 1, 4))));
        c.tables.put("cultist", new ArrayList<>(Arrays.asList(
                Entry.special("reagents", 1, 1, 30),
                Entry.special("mana_orb", 1, 1, 30),
                Entry.special("scroll", 1, 1, 6),
                Entry.special("shard", 1, 1, 10),
                Entry.special("arcane_art", 1, 1, 1),
                Entry.special("manual_arcane", 1, 1, 1))));
        c.tables.put("bone_legion", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:bone", 1, 4, 60),
                Entry.item("minecraft:arrow", 2, 5, 30),
                Entry.special("supply", 1, 1, 15),
                Entry.special("shard", 1, 1, 6),
                Entry.special("gem", 1, 1, 2),
                Entry.special("manual_stone", 1, 1, 1))));
        c.tables.put("mutant", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:rotten_flesh", 1, 3, 50),
                Entry.item("minecraft:leather", 1, 3, 40),
                Entry.special("reagents", 1, 1, 25),
                Entry.special("shard", 1, 1, 8),
                Entry.special("manual_tiger", 1, 1, 1))));
        c.tables.put("rogue_mage", new ArrayList<>(Arrays.asList(
                Entry.special("mana_orb", 1, 1, 45),
                Entry.special("reagents", 1, 1, 30),
                Entry.special("scroll", 1, 1, 8),
                Entry.special("arcane_art", 1, 1, 3),
                Entry.special("shard", 1, 1, 8),
                Entry.special("manual_palm", 1, 1, 1))));
        c.tables.put("wraith", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:ghast_tear", 1, 1, 10),
                Entry.special("mana_orb", 1, 1, 40),
                Entry.special("gem", 1, 1, 5),
                Entry.special("shard", 1, 2, 15),
                Entry.special("scroll", 1, 1, 4))));
        c.tables.put("faction_boss", new ArrayList<>(Arrays.asList(
                Entry.special("shard", 6, 9, 100),
                Entry.item("minecraft:diamond", 2, 4, 100),
                Entry.special("rare_scroll", 1, 1, 100),
                Entry.special("gem", 2, 3, 100),
                Entry.special("relic", 1, 1, 30),
                Entry.special("arcane_art", 1, 1, 35),
                Entry.special("manual", 1, 1, 30),
                Entry.special("legend_gem", 1, 1, 25),
                Entry.special("armory", 1, 1, 50))));
        // gate dungeon chests, one roll each (reward chests roll several times)
        c.tables.put("gate_e", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:iron_ingot", 2, 5, 60),
                Entry.item("minecraft:gold_ingot", 1, 3, 35),
                Entry.special("shard", 1, 2, 50),
                Entry.special("gem", 1, 1, 25),
                Entry.special("scroll", 1, 1, 25),
                Entry.special("mana_orb", 1, 1, 20))));
        c.tables.put("gate_d", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:gold_ingot", 2, 4, 45),
                Entry.item("minecraft:diamond", 1, 1, 15),
                Entry.special("shard", 1, 3, 60),
                Entry.special("gem", 1, 1, 35),
                Entry.special("scroll", 1, 1, 30),
                Entry.special("relic", 1, 1, 4))));
        c.tables.put("gate_c", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:diamond", 1, 2, 30),
                Entry.special("shard", 2, 4, 70),
                Entry.special("gem", 1, 2, 45),
                Entry.special("rare_scroll", 1, 1, 15),
                Entry.special("armory", 1, 1, 12),
                Entry.special("relic", 1, 1, 7))));
        c.tables.put("gate_b", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:diamond", 1, 3, 40),
                Entry.special("shard", 3, 5, 80),
                Entry.special("gem", 1, 2, 55),
                Entry.special("rare_scroll", 1, 1, 25),
                Entry.special("arcane_art", 1, 1, 8),
                Entry.special("armory", 1, 1, 18),
                Entry.special("relic", 1, 1, 11))));
        c.tables.put("gate_a", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:diamond", 2, 4, 55),
                Entry.special("shard", 4, 7, 90),
                Entry.special("gem", 2, 3, 60),
                Entry.special("rare_scroll", 1, 1, 35),
                Entry.special("arcane_art", 1, 1, 12),
                Entry.special("manual", 1, 1, 10),
                Entry.special("armory_rare", 1, 1, 14),
                Entry.special("legend_gem", 1, 1, 8),
                Entry.special("relic", 1, 1, 15))));
        c.tables.put("gate_s", new ArrayList<>(Arrays.asList(
                Entry.item("minecraft:diamond", 3, 6, 70),
                Entry.item("minecraft:nether_star", 1, 1, 8),
                Entry.special("shard", 6, 10, 100),
                Entry.special("gem", 2, 4, 70),
                Entry.special("rare_scroll", 1, 2, 45),
                Entry.special("arcane_art", 1, 1, 18),
                Entry.special("manual", 1, 1, 15),
                Entry.special("armory_rare", 1, 1, 22),
                Entry.special("legend_gem", 1, 1, 15),
                Entry.special("relic", 1, 1, 22))));
        return c;
    }

    public static File file() {
        return new File(Loader.instance().getConfigDir(), "undyingarcana/loot.json");
    }

    /** Reads loot.json (writes it with the defaults if it is missing). Bad files are reported and the old values kept. */
    public static String load() {
        File f = file();
        Config d = defaults();
        try {
            if (!f.exists()) {
                f.getParentFile().mkdirs();
                try (Writer w = Files.newBufferedWriter(f.toPath(), StandardCharsets.UTF_8)) {
                    GSON.toJson(d, w);
                }
                cfg = d;
                return "loot.json written with defaults";
            }
            Config c;
            try (Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                c = GSON.fromJson(r, Config.class);
            }
            if (c == null) {
                throw new IllegalStateException("empty file");
            }
            boolean added = false;
            for (Map.Entry<String, Rates> e : d.zombies.entrySet()) {
                if (c.zombies.putIfAbsent(e.getKey(), e.getValue()) == null) {
                    added = true;
                }
            }
            for (Map.Entry<String, List<Entry>> e : d.tables.entrySet()) {
                if (c.tables.putIfAbsent(e.getKey(), e.getValue()) == null) {
                    added = true;
                }
            }
            c._help = d._help;
            if (added) {
                try (Writer w = Files.newBufferedWriter(f.toPath(), StandardCharsets.UTF_8)) {
                    GSON.toJson(c, w);
                }
            }
            cfg = c;
            return "loot.json loaded: " + c.zombies.size() + " zombie types, " + c.tables.size() + " tables" + (added ? " (new defaults added)" : "");
        } catch (Exception e) {
            LOG.error("Bad loot.json, keeping the previous loot: " + e);
            return "§cloot.json has an error, previous loot kept: " + e.getMessage();
        }
    }

    public static Rates zombie(ZType t) {
        Rates r = cfg.zombies.get(t.id());
        return r != null ? r : defaults().zombies.get(t.id());
    }

    /** Rolls a table for a dead mob and drops the result at its feet. */
    public static void roll(String table, EntityLivingBase dead, int looting) {
        List<Entry> list = cfg.tables.get(table);
        if (list == null) {
            return;
        }
        Random r = dead.getRNG();
        for (Entry e : list) {
            if (r.nextFloat() * 100.0f >= e.chance + 2.0f * looting) {
                continue;
            }
            int n = e.min + (e.max > e.min ? r.nextInt(e.max - e.min + 1) : 0);
            for (ItemStack s : make(e, n, dead, r)) {
                if (!s.isEmpty()) {
                    dead.entityDropItem(s, 0.5f);
                }
            }
        }
    }

    /** Rolls a table into a list (chests). */
    public static List<ItemStack> roll(String table, Random r) {
        List<ItemStack> out = new ArrayList<>();
        List<Entry> list = cfg.tables.get(table);
        if (list == null) {
            return out;
        }
        for (Entry e : list) {
            if (r.nextFloat() * 100.0f >= e.chance) {
                continue;
            }
            int n = e.min + (e.max > e.min ? r.nextInt(e.max - e.min + 1) : 0);
            out.addAll(make(e, n, null, r));
        }
        return out;
    }

    private static List<ItemStack> make(Entry e, int n, EntityLivingBase dead, Random r) {
        List<ItemStack> out = new ArrayList<>();
        if (!e.item.isEmpty()) {
            Item it = Item.REGISTRY.getObject(new ResourceLocation(e.item));
            if (it == null) {
                LOG.warn("loot.json: unknown item " + e.item);
                return out;
            }
            out.add(new ItemStack(it, n, e.meta));
            return out;
        }
        for (int i = 0; i < n; ++i) {
            switch (e.special) {
                case "supply":
                case "mana_orb":
                    if (dead != null) {
                        SupplyOrbs.drop(dead, e.special.equals("mana_orb") ? 0 : 1);
                    }
                    break;
                case "reagents":
                    out.add(EntityUAZombie.reagentBundle(r));
                    break;
                case "gem":
                    out.add(Coins.randomGem(r));
                    break;
                case "legend_gem":
                    out.add(Coins.legendGem(r));
                    break;
                case "scroll":
                    out.add(Jewelry.ItemEnchantScroll.of(r.nextInt(22), 1));
                    break;
                case "rare_scroll":
                    out.add(Coins.rareScroll(r));
                    break;
                case "arcane_art":
                    out.add(SpellArts.randomScroll(r));
                    break;
                case "ancient_scroll":
                    if (SpellScrolls.SPELL != null) {
                        out.add(SpellScrolls.randomAncient(r));
                    }
                    break;
                case "relic":
                    out.add(Relics.random(r));
                    break;
                case "manual":
                    out.add(Martial.randomManual(r));
                    break;
                case "armory":
                    out.add(Armory.random(r, 2));
                    break;
                case "armory_rare":
                    out.add(Armory.random(r, 3));
                    break;
                case "shard":
                    out.add(new ItemStack(ModItems.RELIC_SHARD));
                    break;
                case "blueprint":
                    if (!ModItems.BLUEPRINTS.isEmpty()) {
                        out.add(new ItemStack(ModItems.BLUEPRINTS.get(r.nextInt(ModItems.BLUEPRINTS.size()))));
                    }
                    break;
                case "tome":
                    if (!ModItems.TOMES.isEmpty()) {
                        out.add(new ItemStack(ModItems.TOMES.get(r.nextInt(ModItems.TOMES.size()))));
                    }
                    break;
                default:
                    if (e.special.startsWith("manual_")) {
                        int st = Arrays.asList(Martial.ID).indexOf(e.special.substring(7));
                        if (st >= 0) {
                            out.add(Martial.manual(st));
                            break;
                        }
                    }
                    LOG.warn("loot.json: unknown special " + e.special);
                    return out;
            }
        }
        return out;
    }
}
