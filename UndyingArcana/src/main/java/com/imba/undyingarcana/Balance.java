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
        public String _elites = "Elites: chance a spawning monster is an elite = eliteBase + elitePerWeek * week, capped at eliteMax (faction mobs x eliteFaction); champions (3 affixes, boss bar) on Blood Moon spawns, bandit raiders' elite chance; roaming boss chance on a quiet night, Boss Night every N days.";
        public float eliteBase = 0.06f;
        public float elitePerWeek = 0.015f;
        public float eliteMax = 0.25f;
        public float eliteFaction = 0.8f;
        public float championBloodMoon = 0.05f;
        public float banditRaidElite = 0.2f;
        public float roamingBossChance = 0.15f;
        public int bossNightEvery = 7;
        public double bossHealth = 1.0;
        /** The boss panel shows bosses within this many blocks; 0 turns it off for everyone. */
        public int bossHudRange = 1000;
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
        public String _domain = "Domain Expansion (key Y, any role with a maxed mastery): radius, seconds, cooldown s, min Mana+Stamina pool %, stamina weight in strength; boss domains below bossDomainHpPct % HP every bossDomainCooldown s, dealing bossDomainTickPct % max HP every 2 s; clash length in ticks.";
        public int domainRadius = 30;
        public int domainSeconds = 15;
        public int domainCooldown = 90;
        public int domainMinPoolPct = 50;
        public int domainFocusWeight = 4;
        public boolean bossDomain = true;
        public int bossDomainHpPct = 50;
        public int bossDomainCooldown = 45;
        public int bossDomainTickPct = 6;
        public int domainClashTicks = 40;
        public String _weaponUlt = "Weapon Ultimates (press Y inside your active Domain with a Level 10 weapon or Martial Mastery V): damage multiplier, boss max-HP cap %, enemy freeze ticks inside domain, consume domain after ultimate.";
        public float weaponUltDamageMult = 1.0f;
        public float weaponUltBossCapPct = 0.18f;
        public int weaponUltFreezeTicks = 26;
        public boolean weaponUltConsumeDomain = false;
        public String _domainWeave = "Domain Weave (woven domains): law points = domainWeaveBase + main stat / domainWeavePerPoint, at most domainWeaveMax; a woven domain's clash strength x (1 - W / domainWeaveWeight) and its cooldown + W x domainWeaveCdTenths / 10 s (W = points used); each event run costs domainWeaveEventMana % of its blocks' mana, paid from a reserve of domainWeaveReservePct % of the mana poured in, then from your mana; domainWeaveTerrainMax blocks at most.";
        public int domainWeaveBase = 10;
        public int domainWeavePerPoint = 4;
        public int domainWeaveMax = 40;
        public int domainWeaveWeight = 150;
        public int domainWeaveCdTenths = 15;
        public int domainWeaveEventMana = 50;
        public int domainWeaveReservePct = 30;
        public int domainWeaveTerrainMax = 3600;
        public String _gate = "Gate dungeons: gates on/off; gateDimension = id of the gate dimension (read at startup, server and clients must match; a taken id falls back to a free one); a wild gate roll every wildGateMinutes per Overworld player with wildGateChance %, at most wildGateMax wild gates; days before a wild gate breaks, run minutes, party size, monster health multiplier and Soul Coins per member for ranks E, D, C, B, A, S; Gate Key Shop prices for E, D, C; chance % a clear leaves the next rank's key.";
        public boolean gates = true;
        public int gateDimension = 77;
        public String _story = "The story: roomDimension = id of the Room of Ten Candles (read at startup, server and clients must match; a taken id falls back to a free one).";
        public int roomDimension = 78;
        public int wildGateMinutes = 40;
        public int wildGateChance = 30;
        public int wildGateMax = 3;
        public int[] gateBreakDays = {5, 4, 3, 3, 2, 2};
        public int[] gateMinutes = {10, 12, 15, 18, 22, 30};
        public int[] gateParty = {3, 4, 4, 5, 6, 6};
        public float[] gateHealth = {1.0f, 1.4f, 2.0f, 2.8f, 4.0f, 6.0f};
        public int[] gateCoins = {20, 40, 70, 110, 170, 260};
        public int[] gateKeyPrice = {60, 140, 280};
        public int gateKeyUpChance = 25;
        public String _forms = "Shapeshifting (key M, stat Primal): Primal points that teach Wolf / Spider / Terrain Golem; seconds in form (x (1 + Primal %)); cooldown s after the form runs out; early revert cooldown in % of the time used (at least formRevertMin s); boss soul drop chance; basic hit damage of Wolf, Spider, Golem, Storm, Bats, Blaze (Blaze: per fireball); level scaling of all form damage.";
        public int formWolfPri = 10;
        public int formSpiderPri = 25;
        public int formGolemPri = 40;
        public int formSeconds = 30;
        public int formExpireCooldown = 20;
        public int formRevertPct = 40;
        public int formRevertMin = 5;
        public float soulDropChance = 0.35f;
        public float[] formBasic = {3.5f, 4.25f, 7.0f, 4.25f, 3.5f, 10.0f};
        /** Form damage grows with the character level: x (1 + formLevelScale * min(level - 1, formLevelCap)), so forms keep up with better weapons. */
        public float formLevelScale = 0.012f;
        public int formLevelCap = 40;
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
                c._elites = new Config()._elites;
                // 0.16.0 doubled the elites: a file still holding the old defaults gets the new ones
                if (c.eliteBase == 0.03f && c.elitePerWeek == 0.01f && c.eliteMax == 0.12f) {
                    Config n = new Config();
                    c.eliteBase = n.eliteBase;
                    c.elitePerWeek = n.elitePerWeek;
                    c.eliteMax = n.eliteMax;
                }
                // wild gates came too often: a file still holding the old defaults gets the new ones
                if (c.wildGateMinutes == 20 && c.wildGateChance == 35 && c.wildGateMax == 6) {
                    Config n = new Config();
                    c.wildGateMinutes = n.wildGateMinutes;
                    c.wildGateChance = n.wildGateChance;
                    c.wildGateMax = n.wildGateMax;
                }
                // domains grew from 12, then 18 blocks: a file still holding an old default gets the new one
                if (c.domainRadius == 12 || c.domainRadius == 18) {
                    c.domainRadius = new Config().domainRadius;
                }
                if (c.domainWeaveTerrainMax == 1200) {
                    c.domainWeaveTerrainMax = new Config().domainWeaveTerrainMax;
                }
                if (c.bossNightEvery < 1) {
                    c.bossNightEvery = 7;
                }
                // 0.13.1 rebalanced the forms: a file still holding the old defaults gets the new ones
                if (java.util.Arrays.equals(c.formBasic, new float[]{5.0f, 4.0f, 8.0f, 4.0f, 3.0f, 4.0f})) {
                    c.formBasic = new Config().formBasic;
                }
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
