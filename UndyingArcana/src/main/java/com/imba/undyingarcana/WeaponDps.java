package com.imba.undyingarcana;

import java.io.File;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Selftest-only DPS measurement, for several setups at once (tier + player level with a matching
 * stat spread). Melee weapons swing at a dummy through the real attack path, one swing per full
 * attack cooldown: one warm-up combo, then two measured combos. Ranged weapons are computed from
 * the same damage functions the game uses, times the stat multiplier the game applies on hit.
 * Rare quality, no affixes, no talents, default stance, dummy with 0 armor, single target.
 * Writes run/ua_dps.txt.
 */
final class WeaponDps {
    private static final Logger LOG = LogManager.getLogger("UA-dps");
    static final int VIT = 0, MAG = 1, STR = 2, WPN = 3, AGI = 4;

    /** A setup to measure: weapon tier and player level (stats spent 2/3 main, 1/3 second). */
    static final class Setup {
        final String name;
        final int tier;
        final int level;
        final List<Melee> melee = new ArrayList<>();
        final Map<String, Double> dps = new LinkedHashMap<>();
        final Map<String, String> group = new LinkedHashMap<>();
        final List<String> mana = new ArrayList<>();

        Setup(String name, int tier, int level) {
            this.name = name;
            this.tier = tier;
            this.level = level;
        }
    }

    static final class Melee {
        String type;
        int arch;
        int len;
        int period;
        float hpStart = -1.0f;
        float hpEnd = -1.0f;
        EntityUAZombie z;
        ClanSelfTest.TP f;
        double x;
        double y;
        double z0;
    }

    static final Setup[] SETUPS = {new Setup("Steel L0", 1, 0), new Setup("Soul L30", 3, 30), new Setup("Soul L60", 3, 60)};

    private WeaponDps() {
    }

    static ItemStack weapon(String type, int tier) {
        Item it = Item.getByNameOrId("undyingarcana:arm_" + type + "_" + Armory.TIER[tier]);
        if (it == null) {
            return ItemStack.EMPTY;
        }
        ItemStack s = new ItemStack(it);
        Gear.setQuality(s, 2);
        Gear.tag(s).removeTag("ax");
        return s;
    }

    /** Spends a level's stat points: 2/3 in the main stat, the rest in the second. */
    static void stats(ClanSelfTest.TP p, int level, int main, int second) {
        NBTTagCompound d = Stats.data(p);
        for (int i = 0; i < Builds.COUNT; ++i) {
            d.setInteger("s" + i, 0);
        }
        d.setInteger("lvl", Math.max(1, level));
        if (level <= 0) {
            return;
        }
        int pts = Builds.points(level);
        int a = Math.round(pts * 2.0f / 3.0f);
        d.setInteger("s" + main, a);
        d.setInteger("s" + second, pts - a);
    }

    static boolean fist(String type) {
        return "gauntlets".equals(type) || "claws".equals(type) || "wraps".equals(type);
    }

    static ClanSelfTest.TP holder(ClanSelfTest.Run r, String name, BlockPos at, ItemStack held, Setup s, int main, int second) {
        ClanSelfTest.TP p = WeaponSelfTest.fighter(r, name, at, held);
        p.getAttributeMap().applyAttributeModifiers(held.getAttributeModifiers(EntityEquipmentSlot.MAINHAND));
        stats(p, s.level, main, second);
        return p;
    }

    static int period(ClanSelfTest.TP p) {
        return Math.max(1, (int) Math.ceil(p.getCooldownPeriod()));
    }

    static boolean melee(int t) {
        return t < 26 || (t >= 30 && t <= 33) || t == 39;
    }

    /** Spawns a fighter and a dummy per melee weapon and setup, and schedules their swings. */
    static int start(ClanSelfTest.Run r) {
        int longest = 0;
        for (int si = 0; si < SETUPS.length; ++si) {
            Setup s = SETUPS[si];
            s.melee.clear();
            s.dps.clear();
            s.group.clear();
            s.mana.clear();
            int row = 0;
            for (int t = 0; t < Armory.TYPE.length; ++t) {
                if (!melee(t)) {
                    continue;
                }
                String type = Armory.TYPE[t];
                ItemStack w = weapon(type, s.tier);
                if (w.isEmpty()) {
                    continue;
                }
                BlockPos at = r.w.getTopSolidOrLiquidBlock(r.s.add(-60 + si * 52 + (row % 6) * 8, 0, 40 + (row / 6) * 8));
                ++row;
                Melee m = new Melee();
                m.type = type;
                m.f = holder(r, "D" + si + type, at, w, s, fist(type) ? STR : WPN, fist(type) ? WPN : STR);
                m.arch = WeaponKit.archOf(m.f);
                SkillCatalog.Info in = SkillCatalog.identify(w);
                m.len = WeaponKit.hits(m.arch, in == null ? "" : in.type, MeleeCombat.stance(m.f), 0);
                m.period = period(m.f);
                m.z = WeaponSelfTest.dummy(r, m.f, 1.5);
                // monsters far from every player despawn: keep the dummy
                m.z.enablePersistence();
                m.z.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(1000.0);
                m.z.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(0.0);
                m.z.getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).setBaseValue(0.0);
                m.z.setHealth(1000.0f);
                m.x = m.z.posX;
                m.y = m.z.posY;
                m.z0 = m.z.posZ;
                s.melee.add(m);
                int swings = 3 * m.len;
                for (int k = 0; k < swings; ++k) {
                    final int idx = k;
                    SkillServer.schedule((k + 1) * m.period, () -> swing(m, idx));
                }
                SkillServer.schedule((swings + 1) * m.period, () -> m.hpEnd = m.z.getHealth());
                longest = Math.max(longest, (swings + 1) * m.period);
            }
        }
        return longest + 20;
    }

    static void swing(Melee m, int idx) {
        if (m.z.isDead) {
            return;
        }
        if (idx == m.len) {
            // measured window starts: full health, so warm-up damage does not count
            m.z.setHealth(1000.0f);
            m.hpStart = 1000.0f;
        }
        m.z.setPositionAndUpdate(m.x, m.y, m.z0);
        m.z.motionX = 0.0;
        m.z.motionY = 0.0;
        m.z.motionZ = 0.0;
        m.z.hurtResistantTime = 0;
        m.f.charged();
        m.f.attackTargetEntityWithCurrentItem(m.z);
    }

    static float field(String name, int i) {
        try {
            Field f = Armory.class.getDeclaredField(name);
            f.setAccessible(true);
            return ((float[]) f.get(null))[i];
        } catch (Exception e) {
            return Float.NaN;
        }
    }

    /** Damage multiplier Stats applies on hit: Magic for spells, Weapons for weapon projectiles. */
    static double statMult(ClanSelfTest.TP p, boolean magic) {
        int[] st = Stats.stats(p);
        return magic ? 1.0 + 0.006 * st[MAG] : 1.0 + 0.006 * st[WPN];
    }

    static void put(Setup s, String group, String type, double dps) {
        s.dps.put(group + ":" + type, dps);
        s.group.put(group + ":" + type, group);
    }

    static void ranged(ClanSelfTest.Run r, Setup s) {
        BlockPos at = r.s.add(-40, 1, 30);
        for (String type : new String[]{"knives", "chakram", "boomerang", "javelin", "handaxe"}) {
            ItemStack w = weapon(type, s.tier);
            ClanSelfTest.TP p = holder(r, "T" + type, at, w, s, WPN, AGI);
            float d = SkillServer.previewPrepare(p, SkillCatalog.identify(w), 0).basic(WeaponActions.throwBase(type));
            put(s, "throw", type, d * statMult(p, false) * 20.0 / WeaponActions.throwCooldown(type));
        }
        for (String[] c : new String[][]{{"wand", "m_wand"}, {"staff", "m_staff"}, {"orb", "m_orb"}, {"scepter", "m_scepter"}, {"runefocus", "m_rune"}}) {
            ItemStack w = weapon(c[0], s.tier);
            ClanSelfTest.TP p = holder(r, "C" + c[0], at, w, s, MAG, WPN);
            float d = SkillServer.previewPrepare(p, SkillCatalog.identify(w), 0).basic(WeaponActions.castBase(c[1]));
            int iv = WeaponActions.castInterval(p);
            put(s, "cast", c[0], d * 1.075 * statMult(p, true) * 20.0 / iv);
            // mana: how long the bolt can be fired without a break
            double use = Power.cost(p, WeaponActions.castCost(c[1])) * 20.0 / iv;
            int max = Power.maxMana(p);
            float fight = Power.manaRegen(p, false);
            float calm = Power.manaRegen(p, true);
            s.mana.add(String.format("%-9s | %-9s | %5d | %5.1f | %4.1f / %4.1f | %s | %s", s.name, c[0], max, use, fight, calm, last(max, use - fight), last(max, use - calm)));
        }
        int[] draw = {12, 28};
        for (int b = 0; b < 2; ++b) {
            ItemStack w = weapon(Armory.TYPE[26 + b], s.tier);
            ClanSelfTest.TP p = holder(r, "B" + b, at, w, s, WPN, AGI);
            SkillCtx c = SkillServer.previewPrepare(p, SkillCatalog.identify(w), 0);
            double base = 2.0 * field("BOW_DMG", b) * field("TIER_ARROW", s.tier) * c.basicMult();
            int i = (int) Math.ceil(3.0 * base);
            double avg = (i + (i / 2 + 1) / 2.0) * statMult(p, false);
            put(s, "bow", Armory.TYPE[26 + b], avg * 20.0 / (draw[b] + 2));
        }
        for (int b = 0; b < 2; ++b) {
            boolean rep = b == 1;
            ItemStack w = weapon(rep ? "repeater" : "crossbow", s.tier);
            ClanSelfTest.TP p = holder(r, rep ? "Rep" : "Xbow", at, w, s, WPN, AGI);
            float d = SkillServer.previewPrepare(p, SkillCatalog.identify(w), 0).basic(WeaponActions.boltBase(rep));
            int shots = WeaponActions.loadCount(w, rep);
            int cycle = WeaponActions.loadTicks(w, rep) + shots * (rep ? 5 : 8);
            put(s, "bow", rep ? "repeater" : "crossbow", d * statMult(p, false) * shots * 20.0 / cycle);
        }
        for (String g : new String[]{"pistol", "shotgun", "rifle", "cannon"}) {
            Item it = Item.getByNameOrId("undyingarcana:gun_" + g);
            if (it == null) {
                continue;
            }
            ItemStack w = new ItemStack(it);
            WeaponLevel.tag(w).setInteger("ua_tier", s.tier);
            ClanSelfTest.TP p = holder(r, "G" + g, at, w, s, WPN, AGI);
            float d = SkillServer.previewPrepare(p, SkillCatalog.identify(w), 0).basic(GunLogic.baseDamage(g));
            int pellets = "shotgun".equals(g) ? 8 : 1;
            int mag = GunLogic.magSize(w, g);
            int iv = GunLogic.ranger(p) ? Math.max(3, GunLogic.interval(g) * 85 / 100) : GunLogic.interval(g);
            double cycle = mag * iv + GunLogic.reloadTicks(g);
            put(s, "gun", g, d * statMult(p, false) * pellets * mag * 20.0 / cycle);
        }
    }

    /**
     * Beast forms: basic hits only, like the weapons (Blaze: one fireball per 12 ticks). Stats 2/3 Primal,
     * 1/3 Vitality, mastery 0. Target: 1.2-1.4 x the melee median of the setup.
     */
    static void forms(ClanSelfTest.Run r, Setup s) {
        BlockPos at = r.s.add(-40, 1, 34);
        for (int f = 0; f < Forms.ID.length; ++f) {
            ClanSelfTest.TP p = holder(r, "F" + f, at, ItemStack.EMPTY, s, Builds.PRI, VIT);
            // measured even where the Primal points or the boss soul would not teach it yet
            Stats.data(p).setInteger("fm_learn", (1 << Forms.ID.length) - 1);
            Forms.shift(p, f, true);
            int per = f == Forms.BLAZE ? 12 : period(p);
            double dmg = Balance.get().formBasic[f] * Forms.mult(p, f);
            put(s, "form", Forms.ID[f], Forms.form(p) == f ? dmg * 20.0 / per : Double.NaN);
            Forms.revert(p, false, true);
        }
    }

    /** Seconds of non-stop casting before the mana runs out, or "never". */
    static String last(int max, double drain) {
        return drain <= 0.0 ? "   never" : String.format("%6.0f s", max / drain);
    }

    static double median(Setup s, boolean meleeOnly) {
        double[] v = s.dps.entrySet().stream().filter(e -> (!meleeOnly || e.getKey().startsWith("melee:")) && !e.getValue().isNaN()).mapToDouble(Map.Entry::getValue).sorted().toArray();
        return v.length == 0 ? 0.0 : v[v.length / 2];
    }

    /** Collects the melee results, computes the ranged ones, logs and writes the table. */
    static void report(ClanSelfTest.Run r) {
        int measured = 0;
        int total = 0;
        for (Setup s : SETUPS) {
            for (Melee m : s.melee) {
                // a dummy killed by another test running nearby is left out (n/a), not counted as zero
                boolean good = !m.z.isDead && m.hpStart > 0.0f && m.hpEnd >= 0.0f && m.hpStart > m.hpEnd;
                ++total;
                measured += good ? 1 : 0;
                double secs = 2 * m.len * m.period / 20.0;
                put(s, "melee", m.type, good ? (m.hpStart - m.hpEnd) / secs : Double.NaN);
                m.z.setDead();
            }
            ranged(r, s);
            forms(r, s);
        }
        double[] med = new double[SETUPS.length];
        for (int i = 0; i < SETUPS.length; ++i) {
            med[i] = median(SETUPS[i], true);
        }
        List<String> out = new ArrayList<>();
        out.add("Weapon DPS. Rare, no affixes or talents, default stance, single target with 0 armor.");
        out.add("Stats: 2 points per level, 2/3 in the main stat and 1/3 in the second (melee WPN+STR, fist STR+WPN, ranged and throws WPN+AGI, casters MAG+WPN).");
        StringBuilder h = new StringBuilder(String.format("%-6s | %-11s", "group", "weapon"));
        for (Setup s : SETUPS) {
            h.append(String.format(" | %8s", s.name));
        }
        for (Setup s : SETUPS) {
            h.append(String.format(" | %5s", "x" + s.level));
        }
        out.add(h.toString() + "   (x = DPS / melee median of that setup)");
        for (String k : SETUPS[0].dps.keySet()) {
            String[] gk = k.split(":");
            StringBuilder b = new StringBuilder(String.format("%-6s | %-11s", gk[0], gk[1]));
            for (Setup s : SETUPS) {
                b.append(String.format(" | %8.1f", s.dps.getOrDefault(k, Double.NaN)));
            }
            for (int i = 0; i < SETUPS.length; ++i) {
                b.append(String.format(" | %5.2f", SETUPS[i].dps.getOrDefault(k, Double.NaN) / med[i]));
            }
            out.add(b.toString());
        }
        StringBuilder mb = new StringBuilder(String.format("%-6s | %-11s", "", "melee median"));
        for (double m : med) {
            mb.append(String.format(" | %8.1f", m));
        }
        out.add(mb.toString());
        out.add("");
        out.add("Caster mana: non-stop basic bolts (the weapon in hand counts as its catalyst).");
        out.add(String.format("%-9s | %-9s | %5s | %5s | %11s | %8s | %8s", "setup", "weapon", "max", "use/s", "regen fight/calm", "lasts (fight)", "lasts (calm)"));
        for (Setup s : SETUPS) {
            out.addAll(s.mana);
        }
        for (String s : out) {
            LOG.info(s);
        }
        try (PrintWriter pw = new PrintWriter(new File("ua_dps.txt"), StandardCharsets.UTF_8.name())) {
            for (String s : out) {
                pw.println(s);
            }
        } catch (Exception e) {
            LOG.warn("could not write ua_dps.txt", e);
        }
        StringBuilder bad = new StringBuilder();
        for (int i = 0; i < SETUPS.length; ++i) {
            for (Map.Entry<String, Double> e : SETUPS[i].dps.entrySet()) {
                if (!e.getKey().startsWith("form:")) {
                    continue;
                }
                double x = e.getValue() / med[i];
                if (!(x >= 1.1 && x <= 1.5)) {
                    bad.append(' ').append(e.getKey().substring(5)).append('@').append(SETUPS[i].name).append('=').append(String.format("%.2f", x));
                }
            }
        }
        r.check(bad.length() == 0, "every beast form deals 1.1-1.5 x the melee median (basic hits)" + (bad.length() == 0 ? "" : ":" + bad));
        r.check(total > 0 && measured >= total * 9 / 10, "DPS table: " + measured + "/" + total + " melee runs measured in " + SETUPS.length + " setups (" + Arrays.toString(Arrays.stream(med).map(x -> Math.round(x * 10) / 10.0).toArray()) + " melee medians, see ua_dps.txt)");
    }
}
