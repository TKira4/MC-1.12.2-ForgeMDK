package com.imba.undyingarcana;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentFrostWalker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.FoodStats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**
 * Data-driven relic effects. A relic (or a set tier) carries triples (type, condition, value); they are summed per
 * player whenever the condition holds. Bespoke effects of legendary relics, active relics and set tiers live here too.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class RelicFx {
    // ---------------------------------------------------------------- effect types (value units in comments)
    public static final int DMG = 0, DMG_MELEE = 1, DMG_RANGED = 2, DMG_MAGIC = 3;           // % damage dealt
    public static final int DR = 4, DR_FIRE = 5, DR_FALL = 6, DR_BLAST = 7, DR_PROJ = 8, DR_MAGIC = 9, DR_LIGHTNING = 10; // % less damage taken
    public static final int SPEED = 11, MINE = 12, CHOP = 13, XP = 14, COIN = 15;              // %
    public static final int MANA_REGEN = 16, STAM_REGEN = 17;                                  // %
    public static final int MAX_HP = 18, MAX_HP_PCT = 19, MAX_MANA = 20, MAX_MANA_PCT = 21, ATK_SPEED = 22; // flat, %, flat, %, %
    public static final int KILL_HEAL = 23, KILL_MANA = 24, KILL_STAM = 25, KILL_HEAL_ALLY = 26, KILL_AFFLICT = 27; // flat / potion code
    public static final int HIT_POISON = 28, HIT_WITHER = 29, HIT_SLOW = 30, HIT_FIRE = 31, HIT_WEAK = 32, HIT_BOLT = 33, HIT_SLAM = 34, STEAL = 35; // % chance
    public static final int LIFESTEAL = 36, LIFESTEAL_MAGIC = 37, MANA_ON_MAGIC = 38;          // %, %, flat
    public static final int KEEP = 39, IMMUNE = 40, AURA = 41, AFFLICT = 42;                   // potion code: id * 10 + amplifier (IMMUNE: id)
    public static final int AURA_DR = 43, AURA_COIN = 44;                                      // %
    public static final int HUNGER = 45, THIRST = 46, DODGE = 47, THORNS = 48, REGEN = 49, HEAL = 50; // %, %, %, %, health per 10 s, %
    public static final int SPRINT_COST = 51, JUMP_COST = 52, COOLDOWN = 53, PRICE = 54, KB_RES = 55, ARMOR = 56, AMMO_SAVE = 57, STEP = 58, BLOCK_STAM = 59;
    public static final int TYPES = 60;

    // ---------------------------------------------------------------- conditions (bits); 20+ look at the target
    public static final int ALWAYS = 0, NIGHT = 1, DAY = 2, RAIN = 3, BLOODMOON = 4, LOW_HP = 5, FULL_HP = 6, UNDERGROUND = 7, WATER = 8,
            IN_BASE = 9, NEAR_CLAN = 10, ALONE = 11, SNEAKING = 12, SPRINTING = 13, HALF_HP = 14, DARK = 15, UNARMED = 16, SUNLIT = 17,
            NIGHT_SNEAK = 18, OUT_COMBAT = 19;
    public static final int VS_UNDEAD = 20, VS_HUNTED = 21, VS_BOSSLIKE = 22, VS_SLOWED = 23, VS_LOW = 24, VS_IN_BASE = 25, VS_BOUNTY = 26,
            VS_FAR = 27, DAY_UNDEAD = 28;
    private static final int TARGET_BITS = 0xFFF00000;

    // ---------------------------------------------------------------- relic ids (appended after the 0.5 relics)
    public static final int STORMCROWN = 53, MOONLIT_CIRCLET = 54, MINER_CIRCLET = 55, SCHOLAR_CIRCLET = 56, BERSERKER_EARRING = 57,
            SUNSTONE_EARRING = 58, STORM_EARRING = 59, BANE_EARRING = 60, THORNHEART = 61, VAMPIRE_AMULET = 62, SEA_AMULET = 63,
            BLOODMOON_AMULET = 64, NIGHTSTALKER_CLOAK = 65, RAIN_CLOAK = 66, EMBER_CLOAK = 67, ARROWWARD_CLOAK = 68, MERCHANT_BELT = 69,
            FORAGER_BELT = 70, BANDOLIER = 71, TITAN_BELT = 72, RANGER_BRACERS = 73, RIPOSTE_BRACERS = 74, BRAWLER_BRACERS = 75,
            VENOM_BRACERS = 76, PICKPOCKET_GLOVES = 77, FROST_GLOVES = 78, LUMBERJACK_GLOVES = 79, EXECUTIONER_GLOVES = 80,
            FROSTWALKER = 81, SPRINTER_ANKLET = 82, SHADOWSTEP = 83, SIGIL_HUNT = 84, SIGIL_TIDES = 85, SIGIL_DEEP = 86,
            RING_THORNS = 87, RING_FORTUNE = 88, RING_ARCANA = 89, RING_SWIFTNESS = 90, RING_BULWARK = 91, COMPASS = 92,
            BOUNTY_LEDGER = 93, TOME_INSIGHT = 94, SECOND_WIND = 95, RESOLVE = 96, GOURMAND = 97;
    public static final int CLAN_BANNER = 98, WARDEN_SIGIL = 99, OATH_RING = 100, RALLY_HORN = 101, HEARTH_BELT = 102,
            SHIELD_BRACERS = 103, QUARTERMASTER = 104, BROTHERHOOD = 105, LONE_WOLF = 106, SIEGE_GLOVES = 107, CLAN_SIGNET = 108,
            BEACON_CIRCLET = 109;
    public static final int BLOODTHIRST = 110, GLASS_CIRCLET = 111, MISER_COIN = 112, GLUTTONY = 113, HOLLOW = 114, RECKLESS = 115,
            VAMPIRE_FANG = 116, BERSERK_BRACERS = 117, DOOMED_CLOAK = 118, WILD_GLOVES = 119, LEADEN = 120, BLIND_FAITH = 121,
            CURSED_HOURGLASS = 122, THIEF_CHARM = 123, SINNER_RING = 124;
    public static final int COLOSSUS_SPINE = 125, PHYLACTERY = 126, BRUTE_CROWN = 127, MOTHER_EMBRACE = 128, WARDEN_COIL = 129,
            VOID_HEART = 130, UNDYING_CROWN = 131, HERETIC = 132, AQUILA = 133, MUTAGEN = 134, ARCHMAGE_FOCUS = 135, WRAITH_SHROUD = 136,
            ABYSSAL = 137, WARLORD_BANNER = 138, CONQUEROR = 139, CHIEF_SIGNET = 140, CHALICE = 141, PRISM = 142;
    public static final int BULWARK = 143, INFERNO = 144, FROST_NOVA = 145, HARVEST = 146, RECALL = 147, BLOOD_PACT = 148,
            EARTHSHATTER = 149, SMOKE_BOMB = 150, WAR_HORN = 151, SOUL_LANTERN = 152, GRAPPLE = 153, MIRROR = 154, PLAGUE_JAR = 155,
            GRAVITY_WELL = 156, PHOENIX_FEATHER = 157,
            MYTHIC_ASTRAL_CROWN = 158, MYTHIC_ECLIPSE_MANTLE = 159, MYTHIC_INFINITY_SIGNET = 160, MYTHIC_CALAMITY_CORE = 161;

    // ---------------------------------------------------------------- sets (0-2 are the 0.5 sets)
    public static final int BOUNTY = 3, CLAN_GUARD = 4, LEGEND_DEAD = 5, STORM = 6, NIGHTSET = 7, FROST = 8, RANGER = 9, BERSERKER = 10,
            TIDE = 11, DELVER = 12, SUN = 13, WANDERER = 14, ARCHMAGE = 15, RUIN = 16;
    /** Effects of each set tier: [set][0] two pieces, [1] three, [2] four. */
    static final int[][][] SET_FX = new int[17][][];

    private static final int[] NONE = new int[0];
    private static final Map<UUID, int[]> FX = new HashMap<>();
    private static final Map<UUID, int[]> MASK = new HashMap<>();
    private static final UUID SPEED_ID = UUID.fromString("3f1a2b7c-6d5e-4a90-8b1c-2d3e4f5a6b70");
    private static final UUID ATK_ID = UUID.fromString("3f1a2b7c-6d5e-4a90-8b1c-2d3e4f5a6b71");
    private static final UUID HP_ID = UUID.fromString("3f1a2b7c-6d5e-4a90-8b1c-2d3e4f5a6b72");
    private static final UUID HPP_ID = UUID.fromString("3f1a2b7c-6d5e-4a90-8b1c-2d3e4f5a6b73");
    private static final UUID ARMOR_ID = UUID.fromString("3f1a2b7c-6d5e-4a90-8b1c-2d3e4f5a6b74");
    private static Field exhaustion;
    /** Guards bonus damage dealt from inside a hurt event against re-triggering the same procs. */
    private static boolean busy;

    static {
        SET_FX[BOUNTY] = new int[][]{{COIN, ALWAYS, 10}, {DMG, VS_HUNTED, 20}, {COIN, VS_BOSSLIKE, 25}};
        SET_FX[CLAN_GUARD] = new int[][]{{AURA, ALWAYS, 100}, {KB_RES, IN_BASE, 100, ARMOR, IN_BASE, 4}, {}};
        SET_FX[LEGEND_DEAD] = new int[][]{{DMG, VS_UNDEAD, 15}, {}};
        SET_FX[STORM] = new int[][]{{}, {HIT_BOLT, ALWAYS, 10}, {DR_LIGHTNING, ALWAYS, 100, KEEP, RAIN, 10}};
        SET_FX[NIGHTSET] = new int[][]{{DMG, NIGHT, 10}, {KEEP, NIGHT_SNEAK, 140}, {KILL_STAM, NIGHT, 20}};
        SET_FX[FROST] = new int[][]{{}, {DMG, VS_SLOWED, 20}, {}};
        SET_FX[RANGER] = new int[][]{{DMG_RANGED, ALWAYS, 10}, {DMG_RANGED, VS_FAR, 15}, {AMMO_SAVE, ALWAYS, 30}};
        SET_FX[BERSERKER] = new int[][]{{LIFESTEAL, HALF_HP, 5}, {}, {ATK_SPEED, LOW_HP, 20, IMMUNE, LOW_HP, 2}};
        SET_FX[TIDE] = new int[][]{{SPEED, WATER, 30}, {REGEN, WATER, 2, REGEN, RAIN, 2}, {DMG, WATER, 20, DMG, RAIN, 20}};
        SET_FX[DELVER] = new int[][]{{MINE, ALWAYS, 20}, {}};
        SET_FX[SUN] = new int[][]{{DMG, DAY, 10, REGEN, DAY, 1}, {HIT_FIRE, DAY_UNDEAD, 100}, {}};
        SET_FX[WANDERER] = new int[][]{{THIRST, ALWAYS, -20}, {STEP, ALWAYS, 1, SPRINT_COST, OUT_COMBAT, -100}, {}};
        SET_FX[ARCHMAGE] = new int[][]{{MAX_MANA, ALWAYS, 60}, {MANA_ON_MAGIC, ALWAYS, 5}, {}};
        SET_FX[RUIN] = new int[][]{{}, {}, {DMG, ALWAYS, 20, HEAL, ALWAYS, -30}};
    }

    private RelicFx() {
    }

    // ================================================================ aggregation

    /** Called from Relics.recompute: every triple that currently applies to the player (plus Relic Awakening bonuses). */
    static void rebuild(EntityPlayer p, boolean[] has, int[] sets, int awHp, int awMana, int awDmg) {
        ArrayList<Integer> out = new ArrayList<>();
        boolean soften = sets.length > RUIN && sets[RUIN] >= 2;
        int cursed = 0;
        for (int d = 0; d < has.length && d < Relics.DEFS.length; ++d) {
            if (!has[d]) continue;
            Relics.Def x = Relics.DEFS[d];
            if (x.cursed) {
                ++cursed;
            }
            for (int i = 0; i + 2 < x.fx.length; i += 3) {
                int v = x.fx[i + 2];
                if (soften && x.cursed && downside(x.fx[i], v)) {
                    v = Math.round(v * 0.75f);
                }
                out.add(x.fx[i]);
                out.add(x.fx[i + 1]);
                out.add(v);
            }
        }
        for (int s = 0; s < sets.length && s < SET_FX.length; ++s) {
            if (SET_FX[s] == null) continue;
            for (int t = 0; t < SET_FX[s].length; ++t) {
                if (sets[s] < t + 2) continue;
                for (int v : SET_FX[s][t]) {
                    out.add(v);
                }
            }
        }
        if (sets.length > RUIN && sets[RUIN] >= 3 && cursed > 0) {
            out.add(DMG);
            out.add(ALWAYS);
            out.add(4 * cursed);
        }
        if (awHp > 0) {
            out.add(MAX_HP);
            out.add(ALWAYS);
            out.add(awHp);
        }
        if (awMana > 0) {
            out.add(MAX_MANA);
            out.add(ALWAYS);
            out.add(awMana);
        }
        if (awDmg > 0) {
            out.add(DMG);
            out.add(ALWAYS);
            out.add(awDmg);
        }
        int[] f = new int[out.size()];
        for (int i = 0; i < f.length; ++i) {
            f[i] = out.get(i);
        }
        FX.put(p.getUniqueID(), f);
    }

    static boolean downside(int type, int v) {
        return type == HUNGER || type == THIRST ? v > 0 : v < 0;
    }

    private static int[] fx(EntityPlayer p) {
        int[] f = FX.get(p.getUniqueID());
        if (f == null) {
            Gear.recompute(p);
            f = FX.get(p.getUniqueID());
        }
        return f == null ? NONE : f;
    }

    /** Sum of one effect type for p, against an optional target. */
    public static float sum(EntityPlayer p, int type, EntityLivingBase target) {
        if (p == null || !Stats.on(p.world)) {
            return 0.0f;
        }
        int[] f = fx(p);
        if (f.length == 0) {
            return 0.0f;
        }
        int m = -1;
        float s = 0.0f;
        for (int i = 0; i + 2 < f.length; i += 3) {
            if (f[i] != type) continue;
            if (m == -1) {
                m = mask(p);
            }
            int c = f[i + 1];
            if ((1 << c & TARGET_BITS) != 0) {
                if (target == null || (targetBits(p, target) & 1 << c) == 0) continue;
            } else if ((m & 1 << c) == 0) {
                continue;
            }
            s += f[i + 2];
        }
        return s;
    }

    /** 1 + sum / 100, never below 0.1 (for multipliers). */
    public static float mult(EntityPlayer p, int type) {
        return Math.max(0.1f, 1.0f + RelicFx.sum(p, type, null) / 100.0f);
    }

    private static List<int[]> codes(EntityPlayer p, int type) {
        ArrayList<int[]> out = new ArrayList<>();
        int[] f = fx(p);
        int m = -1;
        for (int i = 0; i + 2 < f.length; i += 3) {
            if (f[i] != type) continue;
            if (m == -1) {
                m = mask(p);
            }
            if ((m & 1 << f[i + 1]) == 0) continue;
            out.add(new int[]{f[i + 2] / 10, f[i + 2] % 10});
        }
        return out;
    }

    static int mask(EntityPlayer p) {
        int[] m = MASK.computeIfAbsent(p.getUniqueID(), k -> new int[]{-99, 0, -99, 0});
        int now = p.ticksExisted;
        if (now - m[2] >= 20 || now < m[2]) {
            m[2] = now;
            m[3] = RelicFx.slowBits(p);
        }
        if (now != m[0]) {
            m[0] = now;
            m[1] = RelicFx.fastBits(p) | m[3];
        }
        return m[1];
    }

    private static int fastBits(EntityPlayer p) {
        World w = p.world;
        int b = 1 << ALWAYS;
        boolean day = w.isDaytime();
        b |= day ? 1 << DAY : 1 << NIGHT;
        BlockPos pos = new BlockPos(p.posX, p.posY + 1.0, p.posZ);
        boolean rain = w.isRainingAt(pos);
        if (rain) {
            b |= 1 << RAIN;
        }
        if (ZombieDirector.isBloodMoon(w)) {
            b |= 1 << BLOODMOON;
        }
        float hp = p.getHealth() / Math.max(1.0f, p.getMaxHealth());
        if (hp < 0.35f) {
            b |= 1 << LOW_HP;
        }
        if (hp < 0.5f) {
            b |= 1 << HALF_HP;
        }
        if (hp >= 0.95f) {
            b |= 1 << FULL_HP;
        }
        if (p.isInWater()) {
            b |= 1 << WATER;
        }
        if (p.isSneaking()) {
            b |= 1 << SNEAKING;
            if (!day) {
                b |= 1 << NIGHT_SNEAK;
            }
        }
        if (p.isSprinting()) {
            b |= 1 << SPRINTING;
        }
        if (Martial.bareOrWraps(p)) {
            b |= 1 << UNARMED;
        }
        if (day && !rain && w.canSeeSky(pos)) {
            b |= 1 << SUNLIT;
        }
        long now = w.getTotalWorldTime();
        NBTTagCompound d = p.getEntityData();
        if (now - d.getLong("ua_lasthurt") > 100L && now - d.getLong("ua_lastatk") > 100L) {
            b |= 1 << OUT_COMBAT;
        }
        return b;
    }

    private static int slowBits(EntityPlayer p) {
        World w = p.world;
        int b = 0;
        BlockPos pos = new BlockPos(p);
        if (p.posY < 50.0 && !w.canSeeSky(pos.up())) {
            b |= 1 << UNDERGROUND;
        }
        if (w.getLightFromNeighbors(pos.up()) < 5) {
            b |= 1 << DARK;
        }
        Clans.Clan mine = Clans.clanOf(p);
        if (mine != null && mine.contains(w, pos)) {
            b |= 1 << IN_BASE;
        }
        boolean mate = false;
        boolean anyone = false;
        for (EntityPlayer o : w.playerEntities) {
            if (o == p || !o.isEntityAlive() || o.isSpectator()) continue;
            double d = o.getDistanceSq(p);
            if (d <= 576.0) {
                anyone = true;
            }
            if (d <= 256.0 && Clans.friendly(p, o)) {
                mate = true;
            }
        }
        if (mate) {
            b |= 1 << NEAR_CLAN;
        }
        if (!anyone) {
            b |= 1 << ALONE;
        }
        return b;
    }

    static boolean hunted(Entity t) {
        return t instanceof EntityBandit || t instanceof EntityFaction;
    }

    static boolean bossLike(Entity t) {
        return t instanceof EntityLSBoss || t.getTags().contains("ua_warlord") || t.getTags().contains("ua_miniboss")
                || t instanceof EntityFaction && ((EntityFaction) t).isBoss()
                || t instanceof EntityBandit && ((EntityBandit) t).type() == EntityBandit.CHIEF
                || Affixes.isElite(t);
    }

    static int targetBits(EntityPlayer p, EntityLivingBase t) {
        int b = 0;
        boolean undead = t.isEntityUndead();
        if (undead) {
            b |= 1 << VS_UNDEAD;
            if (t.world.isDaytime()) {
                b |= 1 << DAY_UNDEAD;
            }
        }
        boolean h = RelicFx.hunted(t);
        boolean bl = RelicFx.bossLike(t);
        if (h) {
            b |= 1 << VS_HUNTED;
        }
        if (bl) {
            b |= 1 << VS_BOSSLIKE;
        }
        if (h || bl) {
            b |= 1 << VS_BOUNTY;
        }
        if (t.isPotionActive(MobEffects.SLOWNESS)) {
            b |= 1 << VS_SLOWED;
        }
        if (t.getHealth() < t.getMaxHealth() * 0.25f) {
            b |= 1 << VS_LOW;
        }
        Clans.Clan mine = Clans.clanOf(p);
        if (mine != null && mine.contains(t.world, new BlockPos(t))) {
            b |= 1 << VS_IN_BASE;
        }
        if (t.getDistanceSq(p) > 144.0) {
            b |= 1 << VS_FAR;
        }
        return b;
    }

    // ================================================================ small hooks used elsewhere

    /** Soul Coin multiplier from relics and from Clan Signets worn by friends nearby. */
    public static float coinMult(EntityPlayer p, EntityLivingBase dead) {
        float pct = RelicFx.sum(p, COIN, dead);
        float aura = RelicFx.sum(p, AURA_COIN, null);
        for (EntityPlayer o : p.world.playerEntities) {
            if (o == p || o.getDistanceSq(p) > 576.0 || !Clans.friendly(p, o)) continue;
            aura = Math.max(aura, RelicFx.sum(o, AURA_COIN, null));
        }
        return Math.max(0.1f, 1.0f + (pct + aura) / 100.0f);
    }

    /** Shop, market and shrine service price multiplier. */
    public static float priceMult(EntityPlayer p) {
        return Math.max(0.5f, 1.0f - RelicFx.sum(p, PRICE, null) / 100.0f);
    }

    public static int price(EntityPlayer p, int cost) {
        return cost <= 0 ? cost : Math.max(1, Math.round(cost * RelicFx.priceMult(p)));
    }

    /** Cooldown multiplier for an active relic, from set tiers. */
    static float activeCd(EntityPlayer p, int d) {
        if (d == INFERNO && Relics.set(p, Relics.PYRO) >= 4) return 0.6f;
        if (d == Relics.STORM && Relics.set(p, STORM) >= 4) return 0.7f;
        if (d == SMOKE_BOMB && Relics.set(p, NIGHTSET) >= 4) return 0.5f;
        if (d == Relics.WINDSTEP && Relics.set(p, WANDERER) >= 4) return 0.5f;
        if (d == Relics.HOURGLASS && Relics.set(p, ARCHMAGE) >= 4) return 0.6f;
        return 1.0f;
    }

    /** Stamina recovery threshold after running dry. */
    static float recover(EntityPlayer p) {
        return Relics.has(p, SECOND_WIND) ? 0.15f : Exertion.RECOVER;
    }

    static boolean coldProof(EntityPlayer p) {
        return Relics.set(p, FROST) >= 4;
    }

    static int ammoSaved(EntityPlayer p, int rounds, Random r) {
        float c = Math.min(80.0f, RelicFx.sum(p, AMMO_SAVE, null)) / 100.0f;
        int n = 0;
        for (int i = 0; i < rounds && c > 0.0f; ++i) {
            if (r.nextFloat() < c) ++n;
        }
        return n;
    }

    private static boolean cd(EntityPlayer p, String key, int ticks) {
        NBTTagCompound d = p.getEntityData();
        long now = p.world.getTotalWorldTime();
        if (now < d.getLong("ua_rfx_" + key)) {
            return false;
        }
        d.setLong("ua_rfx_" + key, now + ticks);
        return true;
    }

    private static boolean roll(EntityPlayer p, float pct) {
        return pct > 0.0f && p.getRNG().nextFloat() * 100.0f < pct;
    }

    // ================================================================ damage

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || !Stats.on(t.world)) {
            return;
        }
        DamageSource s = e.getSource();
        Entity src = s.getTrueSource();
        Entity imm = s.getImmediateSource();
        long now = t.world.getTotalWorldTime();
        if (src instanceof EntityPlayer && src != t) {
            RelicFx.outgoing(e, (EntityPlayer) src, t, s, imm, now);
        }
        if (t instanceof EntityPlayer) {
            RelicFx.incoming(e, (EntityPlayer) t, s, src, imm, now);
        }
    }

    private static void outgoing(LivingHurtEvent e, EntityPlayer p, EntityLivingBase t, DamageSource s, Entity imm, long now) {
        p.getEntityData().setLong("ua_lastatk", now);
        boolean magic = Pierce.isMagic(s);
        boolean melee = !magic && imm == p;
        boolean ranged = !magic && imm != null && imm != p;
        float pct = RelicFx.sum(p, DMG, t);
        if (melee) pct += RelicFx.sum(p, DMG_MELEE, t);
        if (ranged) pct += RelicFx.sum(p, DMG_RANGED, t);
        if (magic) pct += RelicFx.sum(p, DMG_MAGIC, t);
        if (Relics.has(p, WARLORD_BANNER)) {
            pct += 2 * p.getEntityData().getInteger("ua_wlb");
        }
        float amt = e.getAmount() * Math.max(0.1f, 1.0f + pct / 100.0f);
        if (melee && Relics.has(p, WRAITH_SHROUD) && p.isPotionActive(MobEffects.INVISIBILITY)) {
            amt *= 2.0f;
            p.removePotionEffect(MobEffects.INVISIBILITY);
            Fx.at(p.world, 3, 8, t.posX, t.posY + 1.0, t.posZ, 0.8);
        }
        if (magic && Relics.has(p, WILD_GLOVES) && p.getRNG().nextFloat() < 0.1f) {
            amt *= 0.5f;
        }
        if (busy) {
            e.setAmount(amt);
            return;
        }
        World w = p.world;
        // procs that add to this hit
        if (!magic || imm == p) {
            if (RelicFx.roll(p, RelicFx.sum(p, HIT_BOLT, t)) && RelicFx.cd(p, "bolt", 160)) {
                w.addWeatherEffect(new EntityLightningBolt(w, t.posX, t.posY, t.posZ, true));
                amt += 4.0f + 0.1f * Stats.stats(p)[1];
            }
            if (Relics.has(p, WARDEN_COIL)) {
                NBTTagCompound d = p.getEntityData();
                int n = d.getInteger("ua_coil") + 1;
                if (n >= 4) {
                    n = 0;
                    w.addWeatherEffect(new EntityLightningBolt(w, t.posX, t.posY, t.posZ, true));
                    amt += 6.0f + 0.1f * Stats.stats(p)[1];
                }
                d.setInteger("ua_coil", n);
            }
        }
        e.setAmount(amt);
        float ls = RelicFx.sum(p, LIFESTEAL, t) + (magic ? RelicFx.sum(p, LIFESTEAL_MAGIC, t) : 0.0f);
        if (ls > 0.0f) {
            p.heal(Math.min(6.0f, amt * ls / 100.0f));
        }
        if (magic) {
            float mm = RelicFx.sum(p, MANA_ON_MAGIC, t);
            if (mm > 0.0f && RelicFx.cd(p, "mom", 10)) {
                Power.addMana(p, mm);
            }
            return;
        }
        boolean frost = Relics.set(p, FROST) >= 2;
        if (RelicFx.roll(p, RelicFx.sum(p, HIT_POISON, t)) && RelicFx.cd(p, "poison", 20)) {
            t.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 0));
        }
        if (RelicFx.roll(p, RelicFx.sum(p, HIT_WITHER, t)) && RelicFx.cd(p, "wither", 20)) {
            t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0));
        }
        if (RelicFx.roll(p, RelicFx.sum(p, HIT_SLOW, t)) && RelicFx.cd(p, "slow", 20)) {
            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, frost ? 90 : 60, 1));
        }
        if (RelicFx.roll(p, RelicFx.sum(p, HIT_FIRE, t))) {
            t.setFire(3);
        }
        if (RelicFx.roll(p, RelicFx.sum(p, HIT_WEAK, t)) && RelicFx.cd(p, "weak", 20)) {
            t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 80, 0));
        }
        if (melee && RelicFx.roll(p, RelicFx.sum(p, HIT_SLAM, t)) && RelicFx.cd(p, "slam", 20)) {
            t.knockBack(p, 1.5f, p.posX - t.posX, p.posZ - t.posZ);
            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1));
        }
        if (t instanceof net.minecraft.entity.monster.IMob && !t.getEntityData().getBoolean("ua_stolen") && RelicFx.roll(p, RelicFx.sum(p, STEAL, t))) {
            t.getEntityData().setBoolean("ua_stolen", true);
            Coins.add(p, 1);
            Fx.sound(p, "minecraft:entity.experience_orb.pickup", 0.6f, 1.6f);
        }
        if (Relics.has(p, COLOSSUS_SPINE) && RelicFx.cd(p, "stun", 100)) {
            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 4));
            t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 30, 1));
        }
        if (Relics.has(p, MOTHER_EMBRACE) && RelicFx.cd(p, "plague", 20)) {
            t.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 1));
        }
        if (ranged && Relics.set(p, RANGER) >= 4) {
            p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 0, true, false));
        }
        if (melee && Relics.has(p, BRUTE_CROWN) && RelicFx.cd(p, "splash", 10)) {
            busy = true;
            try {
                for (EntityLivingBase o : SkillShapes.around(w, t.posX, t.posY, t.posZ, 3.0)) {
                    if (o == t || o == p || !SkillShapes.isTarget(o)) continue;
                    o.attackEntityFrom(DamageSource.causePlayerDamage(p), amt * 0.3f);
                }
            } finally {
                busy = false;
            }
            Fx.at(w, 3, 1, t.posX, t.posY + 0.5, t.posZ, 1.2);
            Fx.sound(w, t.posX, t.posY, t.posZ, "minecraft:entity.generic.explode", 0.4f, 1.4f);
        }
    }

    private static void incoming(LivingHurtEvent e, EntityPlayer p, DamageSource s, Entity src, Entity imm, long now) {
        EntityLivingBase att = src instanceof EntityLivingBase ? (EntityLivingBase) src : null;
        float dr = RelicFx.sum(p, DR, att);
        if (s.isFireDamage()) dr += RelicFx.sum(p, DR_FIRE, att);
        if (s.isExplosion()) dr += RelicFx.sum(p, DR_BLAST, att);
        if (s == DamageSource.FALL) dr += RelicFx.sum(p, DR_FALL, att);
        if (s.isProjectile()) dr += RelicFx.sum(p, DR_PROJ, att);
        if (s.isMagicDamage() || Pierce.isMagic(s)) dr += RelicFx.sum(p, DR_MAGIC, att);
        if (s == DamageSource.LIGHTNING_BOLT) dr += RelicFx.sum(p, DR_LIGHTNING, att);
        dr += RelicFx.auraDr(p);
        float amt = e.getAmount() * Math.max(0.0f, Math.min(2.0f, 1.0f - dr / 100.0f));
        e.setAmount(amt);
        if (amt > 0.0f && Relics.has(p, WARLORD_BANNER)) {
            p.getEntityData().setInteger("ua_wlb", 0);
        }
        if (busy || att == null || imm != att || att == p) {
            return;
        }
        float th = RelicFx.sum(p, THORNS, att);
        boolean mirror = now < p.getEntityData().getLong("ua_mirror");
        if (th <= 0.0f && !mirror) {
            return;
        }
        float back = mirror ? amt : Math.min(6.0f, amt * th / 100.0f);
        busy = true;
        try {
            att.attackEntityFrom(DamageSource.causeThornsDamage(p), back);
        } finally {
            busy = false;
        }
    }

    /** Best Shieldbearer aura from friends within 12 blocks. */
    private static float auraDr(EntityPlayer p) {
        float best = 0.0f;
        for (EntityPlayer o : p.world.playerEntities) {
            if (o == p || o.getDistanceSq(p) > 144.0 || !Clans.friendly(p, o)) continue;
            best = Math.max(best, RelicFx.sum(o, AURA_DR, null));
        }
        return best;
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayer) || e.getEntityLiving().world.isRemote || !Stats.on(e.getEntityLiving().world)) {
            return;
        }
        EntityPlayer p = (EntityPlayer) e.getEntityLiving();
        DamageSource s = e.getSource();
        Entity src = s.getTrueSource();
        if (p.isActiveItemStackBlocking() && src != null) {
            float st = RelicFx.sum(p, BLOCK_STAM, null);
            if (st > 0.0f && RelicFx.cd(p, "block", 10)) {
                Power.addFocus(p, st);
            }
            return;
        }
        if (src == null || s.isUnblockable() || src == p) {
            return;
        }
        float dodge = Math.min(40.0f, RelicFx.sum(p, DODGE, src instanceof EntityLivingBase ? (EntityLivingBase) src : null));
        if (!RelicFx.roll(p, dodge)) {
            return;
        }
        e.setCanceled(true);
        Fx.at(p.world, 2, 8, p.posX, p.posY + 1.0, p.posZ, 0.6);
        if (Relics.has(p, VOID_HEART) && src instanceof EntityLivingBase && src.getDistanceSq(p) < 64.0 && RelicFx.cd(p, "blink", 60)) {
            Vec3d look = src.getLookVec();
            double x = src.posX - look.x * 1.5;
            double z = src.posZ - look.z * 1.5;
            BlockPos at = new BlockPos(x, src.posY, z);
            if (p.world.isAirBlock(at) && p.world.isAirBlock(at.up())) {
                p.setPositionAndUpdate(x, src.posY, z);
                Fx.sound(p, "minecraft:entity.endermen.teleport", 0.6f, 1.4f);
            }
        }
    }

    @SubscribeEvent
    public static void onCrit(CriticalHitEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p.world.isRemote || !Stats.on(p.world)) {
            return;
        }
        boolean crit = e.getResult() == Event.Result.ALLOW || e.getResult() == Event.Result.DEFAULT && e.isVanillaCritical();
        if (crit && Relics.set(p, Relics.DUELIST) >= 4 && RelicFx.cd(p, "duel", 10)) {
            SkillServer.reduceCooldown(p, -1, 20);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayer && !e.getEntityLiving().world.isRemote) {
            float m = RelicFx.mult((EntityPlayer) e.getEntityLiving(), HEAL);
            if (m != 1.0f) {
                e.setAmount(e.getAmount() * m);
            }
        }
    }

    // ================================================================ kills and drops

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || !Stats.on(t.world) || t instanceof EntityPlayer && e.isCanceled()) {
            return;
        }
        if (t instanceof EntityPlayer && RelicFx.phylactery((EntityPlayer) t, e)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        if (!(src instanceof EntityPlayer) || src == t) {
            return;
        }
        EntityPlayer p = (EntityPlayer) src;
        float heal = RelicFx.sum(p, KILL_HEAL, t);
        if (heal > 0.0f) p.heal(heal);
        float mana = RelicFx.sum(p, KILL_MANA, t);
        if (mana > 0.0f) Power.addMana(p, mana);
        float stam = RelicFx.sum(p, KILL_STAM, t);
        if (stam > 0.0f) Power.addFocus(p, stam);
        float ally = RelicFx.sum(p, KILL_HEAL_ALLY, t);
        if (ally > 0.0f) {
            EntityPlayer best = null;
            for (EntityPlayer o : p.world.playerEntities) {
                if (o == p || o.getDistanceSq(p) > 144.0 || !Clans.friendly(p, o) || o.getHealth() >= o.getMaxHealth()) continue;
                if (best == null || o.getDistanceSq(p) < best.getDistanceSq(p)) best = o;
            }
            if (best != null) {
                best.heal(ally);
                Fx.at(p.world, Fx.v(6, 3), 12, best.posX, best.posY + 1.0, best.posZ, 0.6);
            }
        }
        int[] f = fx(p);
        for (int i = 0; i + 2 < f.length; i += 3) {
            if (f[i] != KILL_AFFLICT) continue;
            int c = f[i + 1];
            boolean ok = (1 << c & TARGET_BITS) != 0 ? (RelicFx.targetBits(p, t) & 1 << c) != 0 : (RelicFx.mask(p) & 1 << c) != 0;
            Potion pot = Potion.getPotionById(f[i + 2] / 10);
            if (ok && pot != null) {
                p.addPotionEffect(new PotionEffect(pot, 60, f[i + 2] % 10));
            }
        }
        if (Relics.has(p, WARLORD_BANNER)) {
            NBTTagCompound d = p.getEntityData();
            d.setInteger("ua_wlb", Math.min(10, d.getInteger("ua_wlb") + 1));
        }
        if (Relics.set(p, BERSERKER) >= 3) {
            for (int which = 0; which < 2; ++which) {
                int d = Relics.defOf(Relics.inv(p).getStackInSlot(which == 0 ? Relics.ACTIVE_1 : Relics.ACTIVE_2));
                if (d != BLOOD_PACT) continue;
                NBTTagCompound sd = Stats.data(p);
                sd.setLong("rcd" + which, sd.getLong("rcd" + which) - 200L);
            }
        }
    }

    private static boolean phylactery(EntityPlayer p, LivingDeathEvent e) {
        if (e.getSource().canHarmInCreative() || !Relics.has(p, PHYLACTERY)) {
            return false;
        }
        NBTTagCompound d = Stats.data(p);
        long now = p.world.getTotalWorldTime();
        if (now < d.getLong("phylactery")) {
            return false;
        }
        e.setCanceled(true);
        d.setLong("phylactery", now + 12000L);
        p.setHealth(p.getMaxHealth() * 0.5f);
        for (EntityLivingBase o : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 6.0)) {
            if (o == p || !SkillShapes.isTarget(o)) continue;
            o.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 100, 4));
        }
        Fx.at(p.world, 1, 10, p.posX, p.posY + 1.0, p.posZ, 2.0);
        Fx.sound(p, "minecraft:block.glass.break", 1.0f, 0.6f);
        p.sendStatusMessage(new TextComponentString("§bThe Lich's Phylactery pulls you back from death!"), true);
        return true;
    }

    /** Where a legendary relic can drop: the key of the dead mob, or "". */
    static String dropKey(EntityLivingBase dead) {
        if (dead.getTags().contains("ua_warlord")) {
            int tier = 1;
            for (String tg : dead.getTags()) {
                if (tg.startsWith("ua_wl_t")) {
                    try {
                        tier = Integer.parseInt(tg.substring(7));
                    } catch (NumberFormatException ignored) {
                        // keep 1
                    }
                }
            }
            return tier >= 4 ? "wl:high" : "wl:low";
        }
        if (dead instanceof EntityUndyingKing) {
            return "king";
        }
        if (dead instanceof EntityLSBoss) {
            if (((EntityLSBoss) dead).isLesser()) {
                return "";
            }
            net.minecraft.util.ResourceLocation k = net.minecraft.entity.EntityList.getKey(dead);
            return k == null ? "" : "e:" + k.getResourcePath();
        }
        if (dead instanceof EntityFaction) {
            EntityFaction f = (EntityFaction) dead;
            return f.isBoss() ? "fb:" + f.faction() : (f.faction() == EntityFaction.F_DEEP ? "deep" : "");
        }
        if (dead instanceof EntityWraith) {
            return "wraith";
        }
        if (dead instanceof EntityBandit && ((EntityBandit) dead).type() == EntityBandit.CHIEF) {
            return "chief";
        }
        if (dead instanceof EntityArcanist && ((EntityArcanist) dead).adept()) {
            return "adept";
        }
        if (Affixes.isElite(dead) && ZombieDirector.isBloodMoon(dead.world)) {
            return "bloodmoon";
        }
        return "";
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote || dead instanceof EntityPlayer || !Stats.on(dead.world)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        EntityPlayer killer = src instanceof EntityPlayer ? (EntityPlayer) src : PackSystems.lastHitPlayer(dead);
        if (killer == null) {
            return;
        }
        Random r = dead.world.rand;
        String key = RelicFx.dropKey(dead);
        if (!key.isEmpty()) {
            for (int d = 0; d < Relics.DEFS.length; ++d) {
                Relics.Def x = Relics.DEFS[d];
                if (!x.legend || !key.equals(x.dropFrom) || r.nextFloat() >= x.dropChance) continue;
                e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, new ItemStack(Relics.ITEMS[d])));
                Fx.sound(dead.world, dead.posX, dead.posY, dead.posZ, "minecraft:ui.toast.challenge_complete", 0.8f, 1.2f);
            }
        }
        boolean big = dead instanceof EntityLSBoss && !((EntityLSBoss) dead).isLesser() || dead instanceof EntityFaction && ((EntityFaction) dead).isBoss()
                || dead instanceof EntityBandit && ((EntityBandit) dead).type() == EntityBandit.CHIEF;
        if (big && Relics.set(killer, BOUNTY) >= 4) {
            e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, new ItemStack(ModItems.RELIC_SHARD)));
        }
    }

    // ================================================================ gathering

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p == null || !Stats.on(p.world)) {
            return;
        }
        float pct = RelicFx.sum(p, MINE, null);
        if (e.getState().getMaterial() == Material.WOOD) {
            pct += RelicFx.sum(p, CHOP, null);
        }
        if (pct != 0.0f) {
            e.setNewSpeed(e.getNewSpeed() * Math.max(0.1f, 1.0f + pct / 100.0f));
        }
    }

    @SubscribeEvent
    public static void onHarvest(BlockEvent.HarvestDropsEvent e) {
        EntityPlayer p = e.getHarvester();
        if (p == null || e.getWorld().isRemote || e.isSilkTouching() || !Stats.on(e.getWorld()) || Relics.set(p, DELVER) < 3) {
            return;
        }
        IBlockState st = e.getState();
        String name = String.valueOf(st.getBlock().getRegistryName());
        if (!name.contains("ore")) {
            return;
        }
        List<ItemStack> drops = e.getDrops();
        for (int i = 0; i < drops.size(); ++i) {
            ItemStack out = FurnaceRecipes.instance().getSmeltingResult(drops.get(i));
            if (out.isEmpty() || e.getWorld().rand.nextFloat() >= 0.25f) continue;
            ItemStack s = out.copy();
            s.setCount(Math.max(1, drops.get(i).getCount() * out.getCount()));
            drops.set(i, s);
        }
    }

    @SubscribeEvent
    public static void onLoose(ArrowLooseEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p.world.isRemote || p.capabilities.isCreativeMode || !e.hasAmmo() || !Stats.on(p.world)) {
            return;
        }
        if (RelicFx.ammoSaved(p, 1, p.getRNG()) > 0) {
            ItemStack a = new ItemStack(Items.ARROW);
            if (!p.inventory.addItemStackToInventory(a)) {
                p.dropItem(a, false);
            }
        }
    }

    // ================================================================ every tick

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (p.world.isRemote || !(p instanceof EntityPlayerMP) || !Stats.on(p.world)) {
            return;
        }
        if (e.phase != TickEvent.Phase.END) {
            RelicFx.hunger(p);
            return;
        }
        if (Relics.has(p, FROSTWALKER) && p.onGround) {
            EnchantmentFrostWalker.freezeNearby(p, p.world, new BlockPos(p), 1);
        }
        if (p.ticksExisted % 10 != 3) {
            return;
        }
        RelicFx.attributes(p);
        for (int[] c : RelicFx.codes(p, KEEP)) {
            Potion pot = Potion.getPotionById(c[0]);
            if (pot != null) Relics.keep(p, pot, c[1]);
        }
        for (int[] c : RelicFx.codes(p, IMMUNE)) {
            Potion pot = Potion.getPotionById(c[0] * 10 + c[1]);
            if (pot != null) p.removePotionEffect(pot);
        }
        for (int[] c : RelicFx.codes(p, AFFLICT)) {
            Potion pot = Potion.getPotionById(c[0]);
            if (pot != null) p.addPotionEffect(new PotionEffect(pot, 60, c[1], true, false));
        }
        List<int[]> aura = RelicFx.codes(p, AURA);
        if (!aura.isEmpty()) {
            for (EntityPlayer o : p.world.playerEntities) {
                if (o != p && (o.getDistanceSq(p) > 144.0 || !Clans.friendly(p, o))) continue;
                for (int[] c : aura) {
                    Potion pot = Potion.getPotionById(c[0]);
                    if (pot == null) continue;
                    PotionEffect cur = o.getActivePotionEffect(pot);
                    if (cur == null || cur.getAmplifier() <= c[1] && cur.getDuration() < 60) {
                        o.addPotionEffect(new PotionEffect(pot, pot == MobEffects.NIGHT_VISION ? 300 : 100, c[1], true, false));
                    }
                }
            }
        }
        if (p.ticksExisted % 200 == 3) {
            float rg = RelicFx.sum(p, REGEN, null);
            if (rg > 0.0f) {
                p.heal(rg);
            } else if (rg < 0.0f && p.getHealth() > 2.0f) {
                p.setHealth(Math.max(2.0f, p.getHealth() + rg));
            }
        }
        RelicFx.bespoke(p);
    }

    /** Drops the cached conditions (tests move players without ticking them). */
    static void refresh(EntityPlayer p) {
        MASK.remove(p.getUniqueID());
    }

    static void attributes(EntityPlayer p) {
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_ID, "UA relic speed", RelicFx.sum(p, SPEED, null) / 100.0, 1);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED), ATK_ID, "UA relic attack speed", RelicFx.sum(p, ATK_SPEED, null) / 100.0, 1);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.ARMOR), ARMOR_ID, "UA relic armor", RelicFx.sum(p, ARMOR, null), 0);
        IAttributeInstance hp = p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        Stats.setModifier(hp, HP_ID, "UA relic health", RelicFx.sum(p, MAX_HP, null), 0);
        Stats.setModifier(hp, HPP_ID, "UA relic health %", Math.max(-0.8, RelicFx.sum(p, MAX_HP_PCT, null) / 100.0), 1);
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
    }

    /**
     * Scales the vanilla exhaustion gained since the last tick. It must run every tick, before the food bar does: healing
     * adds 6 at once and anything above 4 is turned into lost food on the very next tick.
     * At -100% the food bar never drops; saturation is still used up, so the fast healing after a meal ends as usual.
     */
    private static void hunger(EntityPlayer p) {
        float pct = RelicFx.sum(p, HUNGER, null);
        NBTTagCompound d = p.getEntityData();
        try {
            if (exhaustion == null) {
                exhaustion = ReflectionHelper.findField(FoodStats.class, "foodExhaustionLevel", "field_75126_c");
            }
            FoodStats fs = p.getFoodStats();
            float cur = exhaustion.getFloat(fs);
            float v = cur;
            if (pct <= -100.0f) {
                v = fs.getSaturationLevel() > 0.0f ? cur : 0.0f;
            } else if (pct != 0.0f && d.hasKey("ua_lexh")) {
                float gained = cur - d.getFloat("ua_lexh");
                if (gained < -0.001f) {
                    gained += 4.0f; // gained and used up within one tick
                }
                v = Math.max(0.0f, cur + Math.max(0.0f, gained) * pct / 100.0f);
            }
            if (v != cur) {
                exhaustion.setFloat(fs, v);
            }
            d.setFloat("ua_lexh", v > 4.0f ? v - 4.0f : v); // what the food bar will leave of it this tick
        } catch (Exception ex) {
            // field not found: no hunger scaling
        }
    }

    private static void bespoke(EntityPlayer p) {
        World w = p.world;
        if (Relics.has(p, BERSERK_BRACERS) && p.isActiveItemStackBlocking()) {
            p.resetActiveHand();
            p.sendStatusMessage(new TextComponentString("§cBerserk Bracers: you cannot block."), true);
        }
        if (Relics.has(p, MOTHER_EMBRACE)) {
            for (PotionEffect pe : new ArrayList<>(p.getActivePotionEffects())) {
                if (pe.getPotion().isBadEffect()) p.removePotionEffect(pe.getPotion());
            }
        }
        boolean crown = Relics.has(p, UNDYING_CROWN);
        boolean flee = Relics.set(p, LEGEND_DEAD) >= 3 && p.getHealth() > p.getMaxHealth() * 0.5f;
        if (crown || flee) {
            for (EntityUAZombie z : w.getEntitiesWithinAABB(EntityUAZombie.class, p.getEntityBoundingBox().grow(24.0))) {
                if (z.getAttackTarget() != p || z.isElite() || z.owner != null || z.getRevengeTarget() == p) continue;
                z.setAttackTarget(null);
            }
        }
        if (Relics.has(p, CHIEF_SIGNET)) {
            for (EntityBandit b : w.getEntitiesWithinAABB(EntityBandit.class, p.getEntityBoundingBox().grow(24.0))) {
                if (b.getAttackTarget() != p || b.getRevengeTarget() == p) continue;
                b.setAttackTarget(null);
            }
        } else if (Relics.has(p, THIEF_CHARM)) {
            for (EntityBandit b : w.getEntitiesWithinAABB(EntityBandit.class, p.getEntityBoundingBox().grow(32.0))) {
                if (b.getAttackTarget() == null) b.setAttackTarget(p);
            }
        }
        if (Relics.has(p, ABYSSAL) && (RelicFx.mask(p) & 1 << UNDERGROUND) != 0) {
            for (EntityLiving m : w.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(16.0), x -> x instanceof net.minecraft.entity.monster.IMob)) {
                m.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 30, 0, true, false));
            }
        }
    }

    // ================================================================ active relics

    /** Active relics added in 0.6.0; false when nothing happened (no cooldown). */
    static boolean fire(EntityPlayerMP p, int d) {
        World w = p.world;
        switch (d) {
            case BULWARK: {
                int dur = Relics.set(p, Relics.WARDEN) >= 4 ? 200 : 120;
                p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, dur, 2));
                p.getEntityData().setLong("ua_bulwark", w.getTotalWorldTime() + dur);
                Fx.at(w, 4, 8, p.posX, p.posY + 1.0, p.posZ, 1.2);
                Fx.sound(p, "minecraft:item.shield.block", 1.0f, 0.6f);
                return true;
            }
            case INFERNO: {
                List<EntityLivingBase> l = RelicFx.foes(p, 6.0);
                if (l.isEmpty()) return RelicFx.none(p);
                for (EntityLivingBase t : l) {
                    t.setFire(6);
                    t.attackEntityFrom(DamageSource.causePlayerDamage(p).setFireDamage(), 4.0f + 0.1f * Stats.stats(p)[1]);
                    t.knockBack(p, 1.2f, p.posX - t.posX, p.posZ - t.posZ);
                }
                Fx.at(w, Fx.v(3, 2), 1, p.posX, p.posY + 1.0, p.posZ, 2.5);
                Fx.sound(p, "minecraft:entity.blaze.shoot", 1.0f, 0.6f);
                return true;
            }
            case FROST_NOVA: {
                List<EntityLivingBase> l = RelicFx.foes(p, 8.0);
                if (l.isEmpty()) return RelicFx.none(p);
                boolean frost4 = Relics.set(p, FROST) >= 4;
                for (EntityLivingBase t : l) {
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, frost4 ? 200 : 100, 3));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, frost4 ? 200 : 100, 0));
                }
                Fx.at(w, 1, 10, p.posX, p.posY + 1.0, p.posZ, 2.5);
                Fx.sound(p, "minecraft:block.glass.break", 1.0f, 1.4f);
                return true;
            }
            case HARVEST: {
                int n = 0;
                BlockPos c = new BlockPos(p);
                for (BlockPos q : BlockPos.getAllInBoxMutable(c.add(-6, -2, -6), c.add(6, 2, 6))) {
                    IBlockState st = w.getBlockState(q);
                    if (!(st.getBlock() instanceof net.minecraft.block.IGrowable)) continue;
                    net.minecraft.block.IGrowable g = (net.minecraft.block.IGrowable) st.getBlock();
                    if (st.getBlock() instanceof net.minecraft.block.BlockGrass || !g.canGrow(w, q, st, false)) continue;
                    BlockPos fixed = q.toImmutable();
                    for (int i = 0; i < 8 && g.canGrow(w, fixed, w.getBlockState(fixed), false); ++i) {
                        g.grow(w, w.rand, fixed, w.getBlockState(fixed));
                        if (!(w.getBlockState(fixed).getBlock() instanceof net.minecraft.block.IGrowable)) break;
                        g = (net.minecraft.block.IGrowable) w.getBlockState(fixed).getBlock();
                    }
                    ++n;
                }
                if (n == 0) {
                    p.sendStatusMessage(new TextComponentString("§7Nothing to grow nearby."), true);
                    return false;
                }
                Fx.at(w, Fx.v(6, 1), 12, p.posX, p.posY + 0.5, p.posZ, 3.0);
                Fx.sound(p, "minecraft:item.bone_meal.use", 1.0f, 1.0f);
                return true;
            }
            case RECALL:
                return RelicFx.recall(p);
            case BLOOD_PACT: {
                float cost = p.getMaxHealth() * 0.3f;
                if (p.getHealth() <= cost + 1.0f) {
                    p.sendStatusMessage(new TextComponentString("§7Too weak for a Blood Pact."), true);
                    return false;
                }
                p.setHealth(p.getHealth() - cost);
                p.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 160, 1));
                Fx.at(w, Fx.v(5, 3), 1, p.posX, p.posY + 1.0, p.posZ, 1.0);
                Fx.sound(p, "minecraft:entity.player.hurt", 1.0f, 0.6f);
                return true;
            }
            case EARTHSHATTER: {
                List<EntityLivingBase> l = RelicFx.foes(p, 5.0);
                if (l.isEmpty()) return RelicFx.none(p);
                for (EntityLivingBase t : l) {
                    t.attackEntityFrom(DamageSource.causePlayerDamage(p), 6.0f + 0.1f * Stats.stats(p)[0]);
                    t.motionY = 0.9;
                    t.velocityChanged = true;
                }
                Fx.at(w, 4, 4, p.posX, p.posY + 0.2, p.posZ, 2.5);
                Fx.sound(p, "minecraft:entity.generic.explode", 0.8f, 0.7f);
                return true;
            }
            case SMOKE_BOMB: {
                p.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 100, 0));
                for (EntityLiving m : w.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(16.0))) {
                    if (m.getAttackTarget() == p) m.setAttackTarget(null);
                }
                Fx.at(w, Fx.v(2, 3), 7, p.posX, p.posY + 1.0, p.posZ, 2.0);
                Fx.sound(p, "minecraft:block.fire.extinguish", 1.0f, 0.8f);
                return true;
            }
            case WAR_HORN: {
                for (EntityPlayer o : w.playerEntities) {
                    if (o != p && (o.getDistanceSq(p) > 256.0 || !Clans.friendly(p, o))) continue;
                    o.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 300, 0));
                    o.addPotionEffect(new PotionEffect(MobEffects.SPEED, 300, 0));
                }
                Fx.at(w, Fx.v(5, 4), 12, p.posX, p.posY + 1.0, p.posZ, 2.0);
                Fx.sound(p, "minecraft:entity.evocation_illager.prepare_summon", 1.0f, 0.8f);
                return true;
            }
            case SOUL_LANTERN: {
                int n = 0;
                for (EntityItem it : w.getEntitiesWithinAABB(EntityItem.class, p.getEntityBoundingBox().grow(24.0))) {
                    if (it.isDead) continue;
                    it.setPosition(p.posX, p.posY + 0.5, p.posZ);
                    it.setNoPickupDelay();
                    ++n;
                }
                for (net.minecraft.entity.item.EntityXPOrb o : w.getEntitiesWithinAABB(net.minecraft.entity.item.EntityXPOrb.class, p.getEntityBoundingBox().grow(24.0))) {
                    o.setPosition(p.posX, p.posY + 0.5, p.posZ);
                    ++n;
                }
                if (n == 0) {
                    p.sendStatusMessage(new TextComponentString("§7Nothing to gather nearby."), true);
                    return false;
                }
                Fx.at(w, Fx.v(3, 3), 12, p.posX, p.posY + 1.0, p.posZ, 1.5);
                Fx.sound(p, "minecraft:entity.experience_orb.pickup", 1.0f, 0.8f);
                return true;
            }
            case GRAPPLE: {
                Vec3d eye = p.getPositionEyes(1.0f);
                Vec3d end = eye.add(p.getLookVec().scale(20.0));
                net.minecraft.util.math.RayTraceResult hit = w.rayTraceBlocks(eye, end, false, true, false);
                if (hit == null || hit.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK) {
                    p.sendStatusMessage(new TextComponentString("§7No block in reach (20)."), true);
                    return false;
                }
                Vec3d dir = hit.hitVec.subtract(p.getPositionVector());
                double dist = dir.lengthVector();
                Vec3d v = dir.normalize().scale(Math.min(3.0, 0.6 + dist / 5.0));
                p.motionX = v.x;
                p.motionY = v.y + 0.35;
                p.motionZ = v.z;
                p.velocityChanged = true;
                p.fallDistance = 0.0f;
                Fx.sound(p, "minecraft:entity.bobber.throw", 1.0f, 0.7f);
                return true;
            }
            case MIRROR: {
                p.getEntityData().setLong("ua_mirror", w.getTotalWorldTime() + 80L);
                Fx.at(w, Fx.v(6, 4), 8, p.posX, p.posY + 1.0, p.posZ, 1.2);
                Fx.sound(p, "minecraft:block.glass.place", 1.0f, 1.6f);
                return true;
            }
            case PLAGUE_JAR: {
                Vec3d eye = p.getPositionEyes(1.0f);
                net.minecraft.util.math.RayTraceResult hit = w.rayTraceBlocks(eye, eye.add(p.getLookVec().scale(16.0)), false, true, false);
                Vec3d at = hit != null ? hit.hitVec : eye.add(p.getLookVec().scale(8.0));
                net.minecraft.entity.EntityAreaEffectCloud cloud = new net.minecraft.entity.EntityAreaEffectCloud(w, at.x, at.y, at.z);
                cloud.setOwner(p);
                cloud.setRadius(3.0f);
                cloud.setDuration(120);
                cloud.setRadiusOnUse(0.0f);
                cloud.setColor(0x4E9331);
                cloud.addEffect(new PotionEffect(MobEffects.POISON, 100, 1));
                w.spawnEntity(cloud);
                Fx.sound(p, "minecraft:entity.splash_potion.break", 1.0f, 0.8f);
                return true;
            }
            case GRAVITY_WELL: {
                List<EntityLivingBase> l = RelicFx.foes(p, 8.0);
                if (l.isEmpty()) return RelicFx.none(p);
                for (EntityLivingBase t : l) {
                    t.motionY = 1.1;
                    t.velocityChanged = true;
                    t.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), 3.0f);
                }
                Fx.at(w, Fx.v(3, 4), 10, p.posX, p.posY + 1.0, p.posZ, 2.5);
                Fx.sound(p, "minecraft:entity.shulker.shoot", 1.0f, 0.6f);
                return true;
            }
            case PHOENIX_FEATHER: {
                p.setHealth(p.getMaxHealth());
                for (PotionEffect pe : new ArrayList<>(p.getActivePotionEffects())) {
                    if (pe.getPotion().isBadEffect()) p.removePotionEffect(pe.getPotion());
                }
                p.extinguish();
                for (EntityPlayer o : w.playerEntities) {
                    if (o == p || o.getDistanceSq(p) > 64.0 || !Clans.friendly(p, o) || o.getHealth() >= o.getMaxHealth() * 0.2f) continue;
                    o.setHealth(o.getMaxHealth() * 0.5f);
                }
                Fx.at(w, Fx.v(3, 1), 1, p.posX, p.posY + 1.0, p.posZ, 2.0);
                Fx.sound(p, "minecraft:item.totem.use", 0.8f, 1.2f);
                return true;
            }
            case MYTHIC_CALAMITY_CORE: {
                List<EntityLivingBase> l = RelicFx.foes(p, 14.0);
                if (l.isEmpty()) return RelicFx.none(p);
                l.sort((a, b) -> Double.compare(a.getDistanceSq(p), b.getDistanceSq(p)));
                float dmg = 18.0f + 0.25f * (float) Stats.stats(p)[1];
                int hits = Math.min(6, l.size());
                for (int i = 0; i < hits; ++i) {
                    EntityLivingBase t = l.get(i);
                    Fx.sendFar(w, Fx.BEAM, Fx.ARCANE, t.posX, t.posY + 18.0, t.posZ, t.posX, t.posY + 0.4, t.posZ, 1.4, 0.0, 14, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.HOLY, t.posX, t.posY, t.posZ, 0.0, 1.0, 0.0, 2.8, 1.5, 14, -1, 64.0);
                    t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 80, 1));
                    t.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), dmg);
                }
                Fx.sound(p, ModSounds.id("meteor_impact"), 1.0f, 1.15f);
                return true;
            }
        }
        return false;
    }

    private static List<EntityLivingBase> foes(EntityPlayer p, double r) {
        List<EntityLivingBase> l = SkillShapes.around(p.world, p.posX, p.posY, p.posZ, r);
        l.removeIf(x -> x == p || !SkillShapes.isTarget(x));
        return l;
    }

    private static boolean none(EntityPlayer p) {
        p.sendStatusMessage(new TextComponentString("§7No enemies nearby."), true);
        return false;
    }

    private static boolean recall(EntityPlayerMP p) {
        World w = p.world;
        if (w.getTotalWorldTime() - p.getEntityData().getLong("ua_lasthurt") < 200L) {
            p.sendStatusMessage(new TextComponentString("§7You cannot recall within 10 s of being hurt."), true);
            return false;
        }
        BlockPos to = null;
        Clans.Clan c = Clans.clanOf(p);
        if (c != null && c.hasBase && c.dim == p.dimension) {
            to = RelicFx.safeNear(w, new BlockPos(c.x, c.y + 1, c.z));
        }
        if (to == null) {
            BlockPos bed = p.getBedLocation(p.dimension);
            if (bed != null) {
                to = EntityPlayer.getBedSpawnLocation(w, bed, p.isSpawnForced(p.dimension));
            }
        }
        if (to == null && p.dimension == 0) {
            to = w.getTopSolidOrLiquidBlock(w.getSpawnPoint());
        }
        if (to == null) {
            p.sendStatusMessage(new TextComponentString("§7Nowhere to recall to in this dimension."), true);
            return false;
        }
        Fx.at(w, Fx.v(3, 2), 12, p.posX, p.posY + 1.0, p.posZ, 1.5);
        p.setPositionAndUpdate(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        p.fallDistance = 0.0f;
        Fx.sound(p, "minecraft:entity.endermen.teleport", 1.0f, 0.8f);
        p.sendStatusMessage(new TextComponentString("§bRecalled."), true);
        return true;
    }

    private static BlockPos safeNear(World w, BlockPos at) {
        for (int r = 1; r <= 3; ++r) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    for (int dy = -1; dy <= 2; ++dy) {
                        BlockPos q = at.add(dx, dy, dz);
                        if (w.isAirBlock(q) && w.isAirBlock(q.up()) && w.getBlockState(q.down()).getMaterial().isSolid()) {
                            return q;
                        }
                    }
                }
            }
        }
        return null;
    }

    /** Bulwark: knockback immunity while it lasts. */
    static boolean bulwark(EntityPlayer p) {
        return p.world.getTotalWorldTime() < p.getEntityData().getLong("ua_bulwark");
    }

    static void forget(UUID u) {
        FX.remove(u);
        MASK.remove(u);
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent e) {
        RelicFx.forget(e.player.getUniqueID());
    }
}
