package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.LogManager;

/** config/undyingarcana/balance.json: zombie numbers, weekly scaling, elites, bosses, bandits. Reload with /uareload. */
public final class Balance {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static final class Target {
        public int base, perWeek, max;

        Target() {
        }

        Target(int base, int perWeek, int max) {
            this.base = base;
            this.perWeek = perWeek;
            this.max = max;
        }

        public int at(long week) {
            return (int) Math.min(this.max, this.base + this.perWeek * week);
        }
    }

    public static final class Config {
        public String _help = "Zombie targets are per player within 64 blocks: base + perWeek * week, capped at max. Reload with /uareload.";
        public int zombieCap = 250;
        public int perPlayerCap = 60;
        public Target day = new Target(3, 1, 10);
        public Target night = new Target(12, 3, 40);
        public Target bloodMoon = new Target(36, 2, 48);
        public double weeklyHealth = 0.12;
        public double weeklyDamage = 0.06;
        public float eliteBase = 0.03f;
        public float elitePerWeek = 0.01f;
        public float eliteMax = 0.12f;
        public double bossHealth = 1.0;
        public boolean bandits = true;
        /** Chance per newly generated chunk (overworld, dry land) to hold a bandit camp. */
        public float banditCampChance = 0.004f;
        public int banditCampMinDistance = 400;
        /** Chance each night that a camp within 160 blocks of a clan base sends a raid. */
        public float banditRaidChance = 0.25f;
        public int mercenaryHire = 120;
        public int mercenaryDays = 3;
        public boolean biomeZombies = true;
        /** Share of zombies that take the local biome form where one exists. */
        public float biomeZombieShare = 0.35f;
        public boolean factions = true;
        /** Chance per new chunk (overworld, dry flat land) to hold a faction lair. */
        public float lairChance = 0.0015f;
        public int lairMinDistance = 700;
        public int lairMinFromSpawn = 500;
        /** Chance per player every 20 s to meet a faction group (night / day / underground). */
        public float factionNight = 0.10f;
        public float factionDay = 0.04f;
        public float factionDeep = 0.12f;
        /** No new faction mobs if this many are already within 64 blocks. */
        public int factionCap = 8;
    }

    static Config cfg = new Config();

    private Balance() {
    }

    public static Config get() {
        return cfg;
    }

    public static File file() {
        return new File(Loader.instance().getConfigDir(), "undyingarcana/balance.json");
    }

    public static String load() {
        File f = file();
        try {
            if (f.exists()) {
                Config c;
                try (Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                    c = GSON.fromJson(r, Config.class);
                }
                if (c == null) {
                    throw new IllegalStateException("empty file");
                }
                c._help = new Config()._help;
                cfg = c;
            }
            // rewrite so new keys show up with their defaults
            f.getParentFile().mkdirs();
            try (Writer w = Files.newBufferedWriter(f.toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(cfg, w);
            }
            return "balance.json loaded";
        } catch (Exception e) {
            LogManager.getLogger("UndyingArcana-Balance").error("Bad balance.json, keeping the previous values: " + e);
            return "§cbalance.json has an error, previous values kept: " + e.getMessage();
        }
    }
}
