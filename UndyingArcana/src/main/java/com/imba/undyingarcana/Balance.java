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
        /** Element mastery: total XP (spell damage dealt to hostile mobs) needed for levels 1-10. */
        public int[] masteryCurve = new int[]{0, 2500, 8000, 15000, 26000, 45000, 70000, 100000, 140000, 190000};
        /** Horde adaptation: zombies resist the element a player leans on (share of their recent spell damage). */
        public boolean adaptEnabled = true;
        /** Share in percent of recent spell damage for adaptation levels I / II / III. */
        public int[] adaptThresholds = new int[]{40, 55, 70};
        /** Resistance in percent at levels I / II / III. */
        public int[] adaptResist = new int[]{15, 30, 45};
        /** Extra damage in percent from the counter element (fire-ice, lightning-earth, wind-poison, shadow-light). */
        public int adaptCounterBonus = 20;
        /** Ticks for remembered spell damage to fade by half (6000 = 5 min). */
        public int adaptHalfLife = 6000;
        /** No adaptation below this much recent spell damage. */
        public int adaptMinDamage = 1500;
        /** Spell engraving: Soul Coins to engrave a spell on a weapon. */
        public int engraveCost = 150;
        /** Damage of each engraved swing as a share of one cast of the spell's main shape. */
        public float engraveSwingMult = 0.35f;
        /** Damage multiplier of the engraved spell the finisher releases. */
        public float engraveFinisherMult = 0.7f;
        /** Mana in percent of the spell's cost for a swing / for the finisher's spell. */
        public int engraveSwingMana = 12;
        public int engraveFinisherMana = 50;
        /** Ticks before the finisher can release the engraved spell again. */
        public int engraveFinisherCd = 60;
        public String _scrolls = "Spell scrolls: charges per written scroll, damage x the writer's frozen power, write costs (coins, % of one cast's mana), Spell Library fee/tax %/entries per player, ancient scroll boss drop %.";
        public int scrollUses = 3;
        public float scrollMult = 0.85f;
        public int scrollWriteCoins = 30;
        public int scrollWriteMana = 150;
        public int libraryFee = 20;
        public int libraryTax = 10;
        public int libraryPerPlayer = 5;
        public int ancientChance = 40;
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
        /** Soul Coins from kills: base x coinMult x (1 + min(coinWeekMax, coinPerWeek * week)), x bloodMoonCoinMult in a Blood Moon. */
        public float coinMult = 1.0f;
        public float coinPerWeek = 0.05f;
        public float coinWeekMax = 0.5f;
        public float bloodMoonCoinMult = 1.5f;
        /** Coins for each defender when a world event (siege) is survived. */
        public int eventCoins = 60;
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
