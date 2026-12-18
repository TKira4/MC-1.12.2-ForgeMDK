package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Domain Expansion 2.0 Master Catalog:
 * Maps all 34 Masteries (8 Elements, 14 Weapon Archetypes, 6 Martial Styles, 6 Primal Beast Forms)
 * to 10 Distinct High-Contrast 3D Innate Realms, each with its own Signature Sure-Hit Authority,
 * bespoke atmosphere palette, and player unlock tracking (plus full Creative-mode testing access).
 */
public final class DomainCatalog {
    public static final int SHRINE = 0;
    public static final int FROZEN = 1;
    public static final int VOID = 2;
    public static final int CALDERA = 3;
    public static final int THUNDER = 4;
    public static final int CATHEDRAL = 5;
    public static final int GALE = 6;
    public static final int BASTION = 7;
    public static final int VENOM = 8;
    public static final int BLOODMOON = 9;
    public static final int COUNT = 10;

    public static final String[] NAME = {
        "Throne of the Undying Sovereign",
        "Cathedral of Shattered Frost",
        "Hall of the Astral Orrery",
        "Crucible of the Ashen Forge",
        "Spire of the Astral Tempest",
        "Sanctum of the Fallen Seraph",
        "Citadel of Emerald Zephyrs",
        "Vault of the Atlas Monolith",
        "Reliquary of Blighted Silk",
        "Silver Eclipse Hunting Woods"
    };

    public static final String[] AUTHORITY = {
        "Sovereign Rend",
        "Glacial Verdict",
        "Astral Stasis",
        "Molten Crucible",
        "Tempest Judgment",
        "Seraphic Lances",
        "Zephyr Maelstrom",
        "Tectonic Sundering",
        "Blighted Snare",
        "Apex Eclipse Hunt"
    };

    public static final String[] DESC = {
        "Spatial cleave slashes every 1.2s; +35% execute below 50% HP",
        "Hovering blades dive-impale & freeze enemies; shatter bursts",
        "Neural stasis locks enemies; +30% spell vuln & rapid mana surge",
        "Molten magma pillars erupt under enemies with fire & knock-up",
        "Chaining sky lightning strikes enemies; grants high-speed Haste",
        "Solar lances smite undead/bosses (1.5x) & heal you + allies",
        "Cyclone vortex pulls & juggles foes; boosts speed & mobility",
        "Earthquake spikes stun & sunder armor; grants Iron Resistance",
        "Spectral webs/chains snare with Poison + Wither & 15% lifesteal",
        "Marks all prey through mist; phantom wolf lunges + feral Fury"
    };

    public static final String[] UNLOCK_HINT = {
        "Katana (Iai), Fist, Tiger Claw, Brawler, or Bat Swarm",
        "Blade, Fencer, or Ice Element",
        "Caster, Shadow Element, or Arcane Fist",
        "Fire Element, Heavy, Gun, or Blaze Form",
        "Lightning Element, Reach Polearm, or Storm Form",
        "Light Element, Lance, Bow, or Flowing Palm",
        "Wind Element, Thrown, or Iron Leg",
        "Earth Element, Crusher, Stone Fist, or Terrain Golem",
        "Poison Element, Dual, Chain, or Spider Form",
        "Wolf Primal Form"
    };

    public static final int[] REALM_FX = {
        Fx.BLOOD, Fx.ICE, Fx.ARCANE, Fx.FIRE, Fx.LIGHTNING_E,
        Fx.HOLY, Fx.WIND, Fx.EARTH, Fx.POISON, Fx.BLOOD
    };

    public static final int[] ACCENT_RGB = {
        0xF5425C, 0x64E2FF, 0x9C88FF, 0xFF6B2B, 0x5CC8FF,
        0xFFD966, 0x4CE8B0, 0xE5A34C, 0x8CE64C, 0xE63956
    };

    /** Short labels for top icon ribbon tooltips & compact HUD pills. */
    public static final String[] SHORT_NAME = {
        "Sovereign", "Frost", "Orrery", "Ashen", "Tempest",
        "Seraph", "Zephyr", "Atlas", "Blight", "Eclipse"
    };

    /** Real registered item IDs rendered inside GuiDomain's 10-Realm Icon Ribbon. */
    public static final String[] REALM_ICON_ITEM = {
        "undyingarcana:legend_bloodthirst",
        "undyingarcana:legend_frostfang",
        "undyingarcana:legend_archon",
        "undyingarcana:legend_phoenix",
        "undyingarcana:legend_stormcaller",
        "undyingarcana:legend_seraph",
        "undyingarcana:legend_windpiercer",
        "undyingarcana:legend_earthbreaker",
        "undyingarcana:legend_venomstring",
        "undyingarcana:legend_shadowfang"
    };

    /** Concise Environmental World Physics callout line shown in GuiDomain (ElementalWorld integration). */
    public static final String[] PHYSICS_DESC = {
        "Shears fragile foliage & glass around strikes; shockwaves inflict Bleed & Wither.",
        "Flash-freezes nearby water into solid ice, dusts frost snow, and chills terrain.",
        "Warps local spacetime: suspends hostile arrows & fireballs mid-air (reflects at Tier II+).",
        "Ignites flammable ground, boils water to steam, and leaves sustained burning aftermath.",
        "Conducts chain-lightning through water/rain; electro-shocks foes in metal armor.",
        "Purifies fire & poison clouds in range, ignites Undead, and illuminates the sanctum.",
        "Gale winds deflect weak projectiles, disperse items, and fan nearby flames into gusts.",
        "Tectonic tremors shatter brittle stone/gravel and crush airborne enemies to the ground.",
        "Withers wild foliage into corrosive toxic clouds and traps foes in slowing webs.",
        "Blankets the woods in hunting mist that briefly blinds foes and reveals prey through walls."
    };

    /** 3 unified Innate Authority lines per Realm (merges the best of the old 5 Laws + signature Sure-Hit). */
    public static final String[][] AUTHORITY_BULLETS = {
        {
            "Sure-Hit Spatial Cleaves every 1.2s (+35% execute below 50% HP)",
            "Owner gains +20% damage & +2.0 block melee reach inside the Throne",
            "Ghost-piercing projectiles auto-track targets inside the barrier"
        },
        {
            "Hovering frost blades impale & lock foes in Permafrost (Slowness IV)",
            "Striking frozen/slowed enemies triggers explosive Shatter Bursts",
            "Sure-Hit tracking (+12% dmg) while enemies suffer -35% action speed"
        },
        {
            "Catches & orbits hostile projectiles in stasis (reflects at Tier II+)",
            "Enemies suffer severe time-dilation & take +25% amplified damage",
            "Rapid Mana Surge (+12%/s) fuels relentless spellcasting"
        },
        {
            "Molten magma pillars erupt & spawn sustained burning aftermath zones",
            "Chain Detonation: slain foes explode for 25% Max HP in cascading blasts",
            "Owner gains Fire Immunity & +20% damage inside the Crucible"
        },
        {
            "Sky lightning arcs across up to 4 targets (+35% & stun vs metal/wet)",
            "Owner & allies gain extreme Speed II + Haste II storm acceleration",
            "Sure-Hit charged strikes (+15% dmg) crackle across the arena"
        },
        {
            "Solar lances smite Undead & Bosses for 1.5x radiant judgment damage",
            "Shared Pain transfers 40% of incoming ally damage onto trapped foes",
            "Continuously heals and cleanses Poison, Wither & Weakness from allies"
        },
        {
            "Inverted Gravity lifts trapped foes helplessly (+20% vuln) & slams on end",
            "Cyclone vortex draws targets inward while catching enemy projectiles",
            "Owner gains Speed III, Jump Boost II & full Fall Damage immunity"
        },
        {
            "Seismic spikes stun & sunder enemy armor while crushing flyers downward",
            "Owner gains steadfast Resistance II & +15% crushing damage",
            "Heavy gravity press pins agile enemies in place"
        },
        {
            "Spectral silk chains drag foes inward with Poison II & Wither",
            "Drains 18% of authority damage back to the caster as Lifesteal",
            "Lingering corrosive clouds continuously erode trapped enemies"
        },
        {
            "Marks all enemies through mist (+20% damage to Glowing prey)",
            "Phantom eclipse pack lunges relentlessly with Sure-Hit strikes",
            "Owner gains Strength + Speed II & restores Stamina on marked hits"
        }
    };

    /** Domain Breakthrough Tier (1=Awakened, 2=Ascended, 3=Sovereign) combining saved tier & Lv 10 weapons. */
    public static int realmTier(EntityPlayer p, int realm) {
        if (p == null || realm < 0 || realm >= COUNT) {
            return 1;
        }
        int tier = Math.max(1, (int) Stats.data(p).getByte("ua_dom_tier_" + realm));
        for (ItemStack s : p.inventory.mainInventory) {
            if (WeaponLevel.levelable(s) && WeaponLevel.level(s) >= WeaponLevel.MAX) {
                int a = WeaponLevel.arch(s);
                if (a >= 0 && defaultRealm(1, -1, a) == realm) {
                    tier = Math.max(tier, WeaponLevel.breakthrough(s) + 1);
                }
            }
        }
        return Math.max(1, Math.min(3, tier));
    }

    public static void setRealmTier(EntityPlayer p, int realm, int tier) {
        if (p == null || realm < 0 || realm >= COUNT) {
            return;
        }
        int clamped = Math.max(1, Math.min(3, tier));
        NBTTagCompound d = Stats.data(p);
        int prev = Math.max(1, (int) d.getByte("ua_dom_tier_" + realm));
        if (clamped > prev) {
            d.setByte("ua_dom_tier_" + realm, (byte) clamped);
        }
    }

    public static int[] allRealmTiers(EntityPlayer p) {
        int[] out = new int[COUNT];
        for (int i = 0; i < COUNT; ++i) {
            out[i] = realmTier(p, i);
        }
        return out;
    }

    public static int tierRadiusBonus(int tier) {
        return tier >= 3 ? 5 : (tier == 2 ? 3 : 0);
    }

    public static int tierDurationBonusSec(int tier) {
        return tier >= 3 ? 4 : (tier == 2 ? 2 : 0);
    }

    public static int tierCooldownSaveSec(int tier) {
        return tier >= 3 ? 14 : (tier == 2 ? 8 : 0);
    }

    public static int tierClashPct(int tier) {
        return tier >= 3 ? 125 : (tier == 2 ? 115 : 100);
    }

    public static int radiusForTier(int tier) {
        return Math.max(12, Balance.get().domainRadius) + tierRadiusBonus(tier);
    }

    public static int durationForTier(int tier) {
        return Math.max(10, Balance.get().domainSeconds) + tierDurationBonusSec(tier);
    }

    public static int cooldownForTier(int tier) {
        return Math.max(20, Balance.get().domainCooldown - tierCooldownSaveSec(tier));
    }

    /** Unified Innate Realm DomainRules (replaces selecting separate 5 Laws on standard expansions). */
    public static DomainRules rulesForRealm(int realm, int tier) {
        DomainRules r = new DomainRules();
        int t = Math.max(1, Math.min(3, tier));
        int extra = t - 1;
        switch (realm) {
            case SHRINE:
                r.steer = 0.85;
                r.ghost = true;
                r.ampOwner = 1.20f + 0.05f * extra;
                r.reach = 2.0 + (t >= 3 ? 0.5 : 0.0);
                break;
            case FROZEN:
                r.steer = 0.65;
                r.slowPct = 35 + 10 * extra;
                r.ampOwner = 1.12f + 0.04f * extra;
                break;
            case VOID:
                r.orbitOwn = true;
                r.catchShots = true;
                r.reflect = t >= 2;
                r.slowPct = 40 + 10 * extra;
                r.ampAll = 1.25f + 0.05f * extra;
                break;
            case CALDERA:
                r.chain = 0.25f + 0.05f * extra;
                r.chainRadius = 4.5 + extra;
                r.ampOwner = 1.20f + 0.04f * extra;
                break;
            case THUNDER:
                r.steer = 0.70;
                r.hastePct = 40 + 10 * extra;
                r.ampOwner = 1.15f + 0.05f * extra;
                break;
            case CATHEDRAL:
                r.pain = 0.40f + 0.05f * extra;
                r.heal = 1.5f + 0.5f * extra;
                break;
            case GALE:
                r.gravity = 2;
                r.liftHeight = 3.2 + 0.4 * extra;
                r.floatAmp = 1.20f + 0.05f * extra;
                r.crash = true;
                r.catchShots = true;
                break;
            case BASTION:
                r.gravity = -2;
                r.slowPct = 30 + 8 * extra;
                r.ampOwner = 1.15f + 0.05f * extra;
                break;
            case VENOM:
                r.slowPct = 35 + 8 * extra;
                r.tickEl = ElementalWorld.POISON;
                r.tickPow = 6.0f + 2.0f * extra;
                break;
            case BLOODMOON:
                r.steer = 0.75;
                r.ampOwner = 1.20f + 0.05f * extra;
                r.stamina = 6.0f + 2.0f * extra;
                break;
            default:
                r.steer = 0.75;
                r.ampOwner = 1.15f;
                break;
        }
        return r;
    }

    /** True if the target wears metallic armor (Iron, Gold, or Chainmail), conducting Tempest shocks. */
    private static boolean wearsMetalArmor(EntityLivingBase t) {
        for (ItemStack ar : t.getArmorInventoryList()) {
            if (!ar.isEmpty() && ar.getItem() instanceof ItemArmor) {
                ItemArmor.ArmorMaterial mat = ((ItemArmor) ar.getItem()).getArmorMaterial();
                if (mat == ItemArmor.ArmorMaterial.IRON || mat == ItemArmor.ArmorMaterial.GOLD
                        || mat == ItemArmor.ArmorMaterial.CHAIN) {
                    return true;
                }
            }
        }
        return false;
    }

    private DomainCatalog() {
    }

    /** Resolves the default Innate Realm (0..9) for any Mastery source (0=Spell, 1=Weapon, 2=Martial, 3=Primal) + sub-id. */
    public static int defaultRealm(int src, int el, int arch) {
        if (src == 1) {
            switch (arch) {
                case WeaponKit.IAI:
                case WeaponKit.FIST:      return SHRINE;
                case WeaponKit.BLADE:
                case WeaponKit.FENCER:    return FROZEN;
                case WeaponKit.CASTER:    return VOID;
                case WeaponKit.HEAVY:
                case WeaponKit.GUN:       return CALDERA;
                case WeaponKit.REACH:     return THUNDER;
                case WeaponKit.LANCE:
                case WeaponKit.BOW:       return CATHEDRAL;
                case WeaponKit.THROWN:    return GALE;
                case WeaponKit.CRUSHER:   return BASTION;
                case WeaponKit.DUAL:
                case WeaponKit.CHAIN:     return VENOM;
                default:                  return FROZEN;
            }
        }
        if (src == 2) {
            switch (arch) {
                case Martial.BRAWLER:
                case Martial.TIGER:       return SHRINE;
                case Martial.IRONLEG:     return GALE;
                case Martial.STONE:       return BASTION;
                case Martial.PALM:        return CATHEDRAL;
                case Martial.ARCANE:      return VOID;
                default:                  return SHRINE;
            }
        }
        if (src == 3) {
            switch (arch) {
                case Forms.WOLF:          return BLOODMOON;
                case Forms.SPIDER:        return VENOM;
                case Forms.GOLEM:         return BASTION;
                case Forms.STORM:         return THUNDER;
                case Forms.BATS:          return SHRINE;
                case Forms.BLAZE:         return CALDERA;
                default:                  return BLOODMOON;
            }
        }
        // Source 0 (Elemental Spell Mastery) & Boss Domains
        switch (el) {
            case 0: return CALDERA;     // Fire
            case 1: return FROZEN;      // Ice
            case 2: return THUNDER;     // Lightning
            case 3: return GALE;        // Wind
            case 4: return BASTION;     // Earth
            case 5: return VOID;        // Shadow
            case 6: return CATHEDRAL;   // Light / Holy
            case 7: return VENOM;       // Poison
            default: return VOID;
        }
    }

    /** Bespoke poetic Domain Expansion title per specific Mastery (or Realm default if player manually picked another Realm). */
    public static String signatureTitle(int src, int el, int arch, int realm) {
        if (realm >= 0 && realm < COUNT && realm != defaultRealm(src, el, arch)) {
            return NAME[realm];
        }
        if (src == 1 && arch >= 0 && arch < WeaponKit.COUNT) {
            String[] wt = {
                "Cathedral of a Thousand Blades",
                "Sovereign Crimson Iai Throne",
                "Mirror-Frost Glass Pavilion",
                "Reliquary of Twin Venom Fangs",
                "Crucible of the Ashen Greatsword",
                "Vault of Crushing Monoliths",
                "Spire of the Halberd Tempest",
                "Sanctum of the Comet Seraph",
                "Blighted Labyrinth of Chains",
                "Blood-Oath Sovereign Dais",
                "Citadel of Phantom Zephyrs",
                "Grand Hall of the Astral Orrery",
                "Seraphic Starfall Canopy",
                "Crucible of Ballistic Ruin"
            };
            return wt[arch];
        }
        if (src == 2 && arch >= 0 && arch < Martial.NAME.length) {
            String[] mt = {
                "Iron-Blood Sovereign Throne",
                "Zephyr Iron-Leg Citadel",
                "Crimson Claw Sovereign Dais",
                "Atlas Stone-Fist Vault",
                "Seraphic Lotus Sanctum",
                "Astral Orrery Fist Hall"
            };
            return mt[arch];
        }
        if (src == 3 && arch >= 0 && arch < Forms.NAME.length) {
            String[] ft = {
                "Silver Eclipse Alpha Woods",
                "Blighted Silk Reliquary",
                "Primordial Atlas Monolith Vault",
                "Spire of the Storm Sovereign",
                "Nocturne Crimson Throne",
                "Ashen Forge Blaze Crucible"
            };
            return ft[arch];
        }
        if (src == 0 && el >= 0 && el < 8) {
            String[] et = {
                "Crucible of the Ashen Forge",
                "Cathedral of Shattered Frost",
                "Spire of the Astral Tempest",
                "Citadel of Emerald Zephyrs",
                "Vault of the Atlas Monolith",
                "Hall of the Astral Orrery",
                "Sanctum of the Fallen Seraph",
                "Reliquary of Blighted Silk"
            };
            return et[el];
        }
        return NAME[Math.max(0, Math.min(COUNT - 1, realm))];
    }

    /** Bitmask (bits 0..9) of all Innate Realms unlocked by the player's maxed Masteries. Creative unlocks all 10! */
    public static int unlockedMask(EntityPlayer p) {
        if (p == null) {
            return 0;
        }
        if (p.capabilities.isCreativeMode) {
            return (1 << COUNT) - 1;
        }
        int mask = 0;
        for (int el = 0; el < 8; ++el) {
            if (ElementMastery.level(p, el) >= ElementMastery.MAX_LEVEL) {
                mask |= (1 << defaultRealm(0, el, -1));
            }
        }
        for (ItemStack s : p.inventory.mainInventory) {
            if (WeaponLevel.levelable(s) && WeaponLevel.level(s) >= WeaponLevel.MAX) {
                int a = WeaponLevel.arch(s);
                if (a >= 0) {
                    mask |= (1 << defaultRealm(1, -1, a));
                }
            }
        }
        for (int st = 0; st < Martial.ID.length; ++st) {
            if (Martial.mastery(p, st) >= Martial.MASTERY.length - 1) {
                mask |= (1 << defaultRealm(2, -1, st));
            }
        }
        for (int f = 0; f < Forms.ID.length; ++f) {
            if (Forms.mastery(p, f) >= Forms.MASTERY.length - 1) {
                mask |= (1 << defaultRealm(3, -1, f));
            }
        }
        return mask;
    }

    public static boolean isRealmUnlocked(EntityPlayer p, int realm) {
        return realm >= 0 && realm < COUNT && (unlockedMask(p) & (1 << realm)) != 0;
    }

    /** Player's preferred Realm (-1 = Auto match active Mastery, or 0..9 for manual selection). */
    public static int chosenRealm(EntityPlayer p) {
        if (p == null) {
            return -1;
        }
        int v = Stats.data(p).getInteger("ua_dom_realm") - 1; // stored as 0=Auto, 1..10=Realm 0..9
        if (v >= 0 && v < COUNT && isRealmUnlocked(p, v)) {
            return v;
        }
        return -1;
    }

    public static void setChosenRealm(EntityPlayer p, int realm) {
        if (p == null) {
            return;
        }
        if (realm < 0 || realm >= COUNT || !isRealmUnlocked(p, realm)) {
            Stats.data(p).setInteger("ua_dom_realm", 0);
        } else {
            Stats.data(p).setInteger("ua_dom_realm", realm + 1);
        }
    }

    /** Executes the active Signature Sure-Hit Authority + ElementalWorld Physics unique to each of the 10 Innate Realms. */
    public static void tickAuthority(World w, SpellDomains.Exp d, EntityPlayerMP owner,
            List<EntityLivingBase> in, long now, long age) {
        if (w == null || d == null || owner == null || d.bossId >= 0) {
            return;
        }
        int realm = Math.max(0, Math.min(COUNT - 1, d.realm));
        int tier = Math.max(1, Math.min(3, d.tier));

        // Environmental World Physics pulse (respects uaSpellGrief, !GateDimension, Clans.canBuild inside ElementalWorld)
        int envStep = tier >= 3 ? 28 : (tier == 2 ? 36 : 46);
        if (age == 18L || (age > 24L && age % envStep == 0L)) {
            Vec3d pulsePos = in.isEmpty() ? d.at : in.get((int) (age % in.size())).getPositionVector();
            double envR = Math.min(d.radius * 0.65, 4.5 + tier * 1.5);
            switch (realm) {
                case SHRINE:
                    ElementalWorld.pulseWorldFromOwner(w, owner, pulsePos, Math.min(5.0, 2.5 + tier), ElementalWorld.WIND);
                    break;
                case FROZEN:
                    ElementalWorld.pulseWorldFromOwner(w, owner, d.at, Math.min(d.radius * 0.72, 5.5 + tier * 2.0), ElementalWorld.ICE);
                    if (!in.isEmpty()) {
                        ElementalWorld.pulseWorldFromOwner(w, owner, pulsePos, 3.0 + tier * 0.8, ElementalWorld.ICE);
                    }
                    break;
                case VOID:
                    ElementalWorld.pulseWorldFromOwner(w, owner, d.at, Math.min(d.radius * 0.6, 4.5 + tier), ElementalWorld.SHADOW);
                    break;
                case CALDERA:
                    ElementalWorld.pulseWorldFromOwner(w, owner, pulsePos, envR, ElementalWorld.FIRE);
                    break;
                case THUNDER:
                    ElementalWorld.pulseWorldFromOwner(w, owner, pulsePos, envR, ElementalWorld.LIGHTNING);
                    break;
                case CATHEDRAL:
                    ElementalWorld.pulseWorldFromOwner(w, owner, d.at, Math.min(d.radius * 0.7, 5.5 + tier * 1.5), ElementalWorld.HOLY);
                    break;
                case GALE:
                    ElementalWorld.pulseWorldFromOwner(w, owner, d.at, Math.min(d.radius * 0.7, 5.5 + tier * 1.5), ElementalWorld.WIND);
                    break;
                case BASTION:
                    ElementalWorld.pulseWorldFromOwner(w, owner, pulsePos, Math.min(5.5, 3.2 + tier), ElementalWorld.EARTH);
                    break;
                case VENOM:
                    ElementalWorld.pulseWorldFromOwner(w, owner, pulsePos, envR, ElementalWorld.POISON);
                    break;
                case BLOODMOON:
                    for (EntityLivingBase prey : in) {
                        prey.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 70, 0, false, false));
                        if (age == 18L || age % 60L == 0L) {
                            prey.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 32, 0, false, false));
                        }
                    }
                    break;
                default:
                    break;
            }
        }

        if (age < 32L) {
            return;
        }
        int baseInterval = (realm == SHRINE) ? 24
                : (realm == FROZEN || realm == BLOODMOON) ? 26
                : (realm == GALE || realm == VENOM) ? 28
                : (realm == THUNDER) ? 30
                : (realm == CATHEDRAL) ? 32
                : (realm == CALDERA) ? 34 : 36;
        int interval = Math.max(16, baseInterval - (tier - 1) * 3);

        // Continuous Realm Aura Buffs for owner inside their own Domain (every 1s)
        if (age % 20L == 5L && d.contains(owner)) {
            switch (realm) {
                case VOID:
                    Power.setMana(owner, Math.min((float) Power.maxMana(owner), Power.mana(owner) + Math.max(18.0f, Power.maxMana(owner) * (0.12f + 0.02f * (tier - 1)))));
                    break;
                case CALDERA:
                    owner.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 40, 0, false, false));
                    owner.extinguish();
                    break;
                case THUNDER:
                    owner.addPotionEffect(new PotionEffect(MobEffects.SPEED, 32, 1, false, false));
                    owner.addPotionEffect(new PotionEffect(MobEffects.HASTE, 32, 1, false, false));
                    break;
                case CATHEDRAL:
                    for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(d, 0.0))) {
                        if (!d.contains(pl)) continue;
                        if (pl.getHealth() < pl.getMaxHealth()) {
                            pl.heal(1.5f + 0.5f * (tier - 1));
                        }
                        pl.removePotionEffect(MobEffects.POISON);
                        pl.removePotionEffect(MobEffects.WITHER);
                        pl.removePotionEffect(MobEffects.WEAKNESS);
                        pl.extinguish();
                    }
                    break;
                case GALE:
                    owner.addPotionEffect(new PotionEffect(MobEffects.SPEED, 32, 2, false, false));
                    owner.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 32, 1, false, false));
                    owner.fallDistance = 0.0f;
                    break;
                case BASTION:
                    owner.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 32, 1, false, false));
                    break;
                case BLOODMOON:
                    owner.addPotionEffect(new PotionEffect(MobEffects.SPEED, 32, 1, false, false));
                    owner.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 32, tier >= 3 ? 1 : 0, false, false));
                    break;
                default:
                    break;
            }
        }

        if (in.isEmpty() || (age - 32L) % interval != 0L) {
            return;
        }

        int fx = d.fx();
        float tierDmgMult = 1.0f + 0.12f * (tier - 1);
        float baseDmg = Math.min(14.5f, Math.max(4.5f, (4.5f + (float) SpellDomains.mainStat(owner, d.src) * 0.07f) * tierDmgMult));
        int maxHits = ((realm == SHRINE || realm == THUNDER || realm == GALE) ? 4 : 3) + (tier >= 3 ? 1 : 0);
        int strikes = Math.min(maxHits, in.size());

        for (int i = 0; i < strikes; ++i) {
            EntityLivingBase t = in.get(i);
            if (!t.isEntityAlive()) {
                continue;
            }
            float dmg = baseDmg;
            if (realm == SHRINE && t.getHealth() < t.getMaxHealth() * 0.5f) {
                dmg *= 1.35f; // Sovereign Cleave execute scaling
            } else if (realm == CATHEDRAL && (t.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD || t instanceof EntityLSBoss)) {
                dmg *= 1.50f; // Solar Lance smite
            } else if (realm == THUNDER && (t.isWet() || wearsMetalArmor(t))) {
                dmg *= 1.35f; // Electro-conduction shock on wet or metal-armored foes
            }
            if (t instanceof EntityLSBoss || !t.isNonBoss() || t.getMaxHealth() >= 250.0f) {
                dmg = Math.min(dmg, Math.max(4.5f, t.getMaxHealth() * 0.045f));
            }

            switch (realm) {
                case SHRINE: {
                    double ang = now * 0.8 + i * 1.9;
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 1), Fx.BLOOD, t.posX, t.posY + t.height * 0.55, t.posZ,
                            Math.cos(ang), 0.35, Math.sin(ang), 2.8, 0.0, 7, -1, 56.0);
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 0), Fx.BLOOD, t.posX, t.posY + t.height * 0.45, t.posZ,
                            -Math.sin(ang), -0.35, Math.cos(ang), 2.4, 0.0, 7, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, ModSounds.id("slash_heavy"), 0.52f, 1.25f + i * 0.08f);
                    t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 50, 0, false, false));
                    break;
                }
                case FROZEN: {
                    Fx.sendFar(w, 15, Fx.ICE, t.posX + (i - 1) * 1.4, t.posY + 9.0, t.posZ,
                            t.posX, t.posY + t.height * 0.45, t.posZ, 0.72, 0.0, 8, -1, 56.0);
                    Fx.sendFar(w, 2, Fx.ICE, t.posX, t.posY + 0.15, t.posZ, 0.0, 0.0, 0.0, 2.2, 0.0, 10, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, ModSounds.id("thrust_pierce"), 0.55f, 1.35f);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 55, 3, false, false));
                    t.getEntityData().setLong("ua_dom_frozen", now + 60L);
                    SkillStatus.applyElement(owner, t, 1, dmg);
                    break;
                }
                case VOID: {
                    Fx.sendFar(w, 12, Fx.ARCANE, t.posX, t.posY + t.height * 0.6, t.posZ, 0.0, 0.0, 0.0, 1.9, 0.0, 14, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, "minecraft:block.beacon.ambient", 0.45f, 1.65f);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 48, 3, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 55, 1, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 55, 2, false, false));
                    t.motionX *= 0.2;
                    t.motionZ *= 0.2;
                    t.velocityChanged = true;
                    break;
                }
                case CALDERA: {
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.FIRE, t.posX, t.posY, t.posZ, 0.0, 1.0, 0.0, 2.4, 1.4, 11, -1, 56.0);
                    Fx.sendFar(w, 5, Fx.FIRE, t.posX, t.posY + 0.4, t.posZ, 0.0, 0.0, 0.0, 2.2, 0.0, 9, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, "minecraft:entity.blaze.shoot", 0.7f, 0.72f);
                    t.setFire(5 + tier);
                    t.motionY = Math.max(t.motionY, 0.38);
                    t.velocityChanged = true;
                    SkillStatus.applyElement(owner, t, 0, dmg);
                    if (i == 0) {
                        ElementalWorld.sustainWeaponExplosion(owner, t.getPositionVector(), 2.6 + tier * 0.5,
                                3.5f + tier * 1.5f, Fx.FIRE, 12, 48 + tier * 14, 14);
                    }
                    break;
                }
                case THUNDER: {
                    Fx.sendFar(w, 4, Fx.LIGHTNING_E, t.posX, t.posY + 13.0, t.posZ,
                            t.posX, t.posY + t.height * 0.4, t.posZ, 0.78, 0.0, 8, -1, 64.0);
                    if (i + 1 < strikes) {
                        EntityLivingBase nx = in.get(i + 1);
                        Fx.sendFar(w, 4, Fx.LIGHTNING_E, t.posX, t.posY + t.height * 0.5, t.posZ,
                                nx.posX, nx.posY + nx.height * 0.5, nx.posZ, 0.45, 0.0, 7, -1, 56.0);
                    }
                    Fx.sound(w, t.posX, t.posY, t.posZ, "minecraft:entity.lightning.impact", 0.55f, 1.35f);
                    if (t.isWet() || wearsMetalArmor(t)) {
                        t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 36, 4, false, false));
                        Fx.sendFar(w, 2, Fx.LIGHTNING_E, t.posX, t.posY + 0.4, t.posZ, 0.0, 0.0, 0.0, 2.5, 0.0, 8, -1, 56.0);
                    }
                    SkillStatus.applyElement(owner, t, 2, dmg);
                    break;
                }
                case CATHEDRAL: {
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.HOLY, t.posX, t.posY, t.posZ, 0.0, 1.0, 0.0, 1.8, 1.1, 10, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, "minecraft:block.note.bell", 0.65f, 1.45f);
                    t.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 70, 0, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 36, 0, false, false));
                    if (t.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD) {
                        t.setFire(5);
                    }
                    SkillStatus.applyElement(owner, t, 6, dmg);
                    break;
                }
                case GALE: {
                    Vec3d pull = new Vec3d(d.at.x - t.posX, 0.0, d.at.z - t.posZ);
                    if (pull.lengthSquared() > 1.5) {
                        pull = pull.normalize().scale(0.45);
                        t.motionX += pull.x;
                        t.motionZ += pull.z;
                    }
                    t.motionY = Math.max(t.motionY, 0.34);
                    t.velocityChanged = true;
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 0), Fx.WIND, t.posX, t.posY + t.height * 0.5, t.posZ,
                            Math.cos(now * 0.5 + i), 0.12, Math.sin(now * 0.5 + i), 2.5, 0.0, 8, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, ModSounds.id("slash_light"), 0.5f, 1.45f);
                    SkillStatus.applyElement(owner, t, 3, dmg);
                    break;
                }
                case BASTION: {
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.EARTH, t.posX, t.posY, t.posZ, 0.0, 1.0, 0.0, 2.5, 1.3, 10, -1, 56.0);
                    Fx.sendFar(w, 2, Fx.EARTH, t.posX, t.posY + 0.15, t.posZ, 0.0, 0.0, 0.0, 3.0, 0.0, 10, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, ModSounds.id("blunt_slam"), 0.65f, 0.78f);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 4, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 55, 0, false, false));
                    SkillStatus.applyElement(owner, t, 4, dmg);
                    break;
                }
                case VENOM: {
                    Vec3d snare = new Vec3d(d.at.x - t.posX, 0.0, d.at.z - t.posZ);
                    if (snare.lengthSquared() > 2.0) {
                        snare = snare.normalize().scale(0.28);
                        t.motionX += snare.x;
                        t.motionZ += snare.z;
                        t.velocityChanged = true;
                    }
                    Fx.sendFar(w, 4, Fx.POISON, d.at.x, d.at.y + 1.8, d.at.z,
                            t.posX, t.posY + t.height * 0.5, t.posZ, 0.42, 0.0, 9, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, "minecraft:entity.spider.ambient", 0.5f, 0.75f);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 2, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 1, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0, false, false));
                    if (owner.getHealth() < owner.getMaxHealth()) {
                        owner.heal(Math.max(0.6f, dmg * 0.18f));
                    }
                    if (i == 0) {
                        ElementalWorld.sustainWeaponExplosion(owner, t.getPositionVector(), 2.8 + tier * 0.5,
                                3.0f + tier * 1.2f, Fx.POISON, 12, 50 + tier * 14, 15);
                    }
                    break;
                }
                case BLOODMOON: {
                    double ang = now * 0.9 + i * 2.2;
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 1), Fx.BLOOD, t.posX, t.posY + t.height * 0.5, t.posZ,
                            Math.cos(ang), 0.15, Math.sin(ang), 2.7, 0.0, 8, -1, 56.0);
                    Fx.sound(w, t.posX, t.posY, t.posZ, "minecraft:entity.wolf.growl", 0.55f, 0.85f);
                    t.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 80, 0, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0, false, false));
                    t.getEntityData().setLong("ua_dom_mark", now + 90L);
                    break;
                }
                default: {
                    Fx.sendFar(w, 15, fx, t.posX, t.posY + 7.0, t.posZ, t.posX, t.posY + t.height * 0.5, t.posZ, 0.65, 0.0, 7, -1, 48.0);
                    break;
                }
            }
            SpellDomains.hurt(t, owner, dmg);
        }
    }

    /** Maps every EntityLSBoss to its matching signature 3D Innate Realm (0..9). */
    public static int bossRealm(EntityLSBoss b) {
        if (b instanceof EntityUndyingKing) {
            return SHRINE;
        }
        if (b instanceof EntityFrostLich) {
            return FROZEN;
        }
        if (b instanceof EntityVoidStalker || b instanceof EntityMirrorLich) {
            return VOID;
        }
        if (b instanceof EntityInfernalBrute) {
            return CALDERA;
        }
        if (b instanceof EntityThunderWarden) {
            return THUNDER;
        }
        if (b instanceof EntityFallenSeraph) {
            return CATHEDRAL;
        }
        if (b instanceof EntityGaleSovereign) {
            return GALE;
        }
        if (b instanceof EntityBoneColossus) {
            return BASTION;
        }
        if (b instanceof EntityPlagueMother) {
            return VENOM;
        }
        if (b instanceof EntityCrimsonMatriarch) {
            return BLOODMOON;
        }
        return SHRINE;
    }

    /** Bespoke poetic Domain Expansion title for each of the 11 Bosses. */
    public static String bossTitle(EntityLSBoss b) {
        if (b instanceof EntityUndyingKing)     return "Throne of the Undying Sovereign";
        if (b instanceof EntityFrostLich)       return "Cathedral of Eternal Rime";
        if (b instanceof EntityVoidStalker)     return "Abyss of the Astral Orrery";
        if (b instanceof EntityMirrorLich)      return "Mirrored Orrery of Reflections";
        if (b instanceof EntityInfernalBrute)   return "Crucible of the Ashen Titan";
        if (b instanceof EntityThunderWarden)   return "Spire of the Astral Tempest";
        if (b instanceof EntityFallenSeraph)    return "Sanctum of the Fallen Seraph";
        if (b instanceof EntityGaleSovereign)   return "Citadel of Emerald Zephyrs";
        if (b instanceof EntityBoneColossus)    return "Vault of the Bone Atlas";
        if (b instanceof EntityPlagueMother)    return "Reliquary of Blighted Silk";
        if (b instanceof EntityCrimsonMatriarch)return "Crimson Eclipse Hunting Grounds";
        return b != null ? b.getName() + "'s Domain" : "Sovereign Abyss";
    }

    /** Executes each Boss's bespoke Realm Sure-Hit Authority inside its active Boss Domain. */
    public static void tickBossAuthority(World w, SpellDomains.Exp d, EntityLSBoss boss, long now) {
        if (w == null || d == null || boss == null || (now - d.started) % 40L != 39L) {
            return;
        }
        int realm = Math.max(0, Math.min(COUNT - 1, d.realm));
        float pct = (float) Balance.get().bossDomainTickPct / 100.0f;
        for (EntityPlayer p : SpellDomains.players(w, SpellDomains.box(d, 0.0))) {
            if (!d.contains(p) || p.isCreative() || p.isSpectator()) continue;
            float dmg = Math.max(1.0f, p.getMaxHealth() * pct);
            switch (realm) {
                case SHRINE: {
                    double ang = now * 0.7;
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 1), Fx.BLOOD, p.posX, p.posY + 1.0, p.posZ,
                            Math.cos(ang), 0.35, Math.sin(ang), 2.8, 0.0, 8, -1, 64.0);
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 0), Fx.BLOOD, p.posX, p.posY + 0.9, p.posZ,
                            -Math.sin(ang), -0.35, Math.cos(ang), 2.5, 0.0, 8, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("slash_heavy"), 0.65f, 0.92f);
                    p.addPotionEffect(new PotionEffect(MobEffects.WITHER, 45, 0, false, false));
                    break;
                }
                case FROZEN: {
                    Fx.sendFar(w, 15, Fx.ICE, p.posX + 0.8, p.posY + 9.0, p.posZ,
                            p.posX, p.posY + 0.8, p.posZ, 0.75, 0.0, 8, -1, 64.0);
                    Fx.sendFar(w, 2, Fx.ICE, p.posX, p.posY + 0.15, p.posZ, 0.0, 0.0, 0.0, 2.4, 0.0, 10, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("thrust_pierce"), 0.6f, 1.25f);
                    p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 45, 1, false, false));
                    break;
                }
                case VOID: {
                    Fx.sendFar(w, 12, Fx.ARCANE, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, 2.1, 0.0, 14, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:block.beacon.ambient", 0.5f, 1.55f);
                    p.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 45, 0, false, false));
                    p.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 45, 0, false, false));
                    break;
                }
                case CALDERA: {
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.FIRE, p.posX, p.posY, p.posZ, 0.0, 1.0, 0.0, 2.3, 1.3, 11, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:entity.blaze.shoot", 0.7f, 0.75f);
                    p.setFire(3);
                    p.motionY = Math.max(p.motionY, 0.30);
                    p.velocityChanged = true;
                    break;
                }
                case THUNDER: {
                    Fx.sendFar(w, 4, Fx.LIGHTNING_E, p.posX, p.posY + 14.0, p.posZ,
                            p.posX, p.posY + 0.7, p.posZ, 0.85, 0.0, 8, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:entity.lightning.impact", 0.65f, 1.2f);
                    break;
                }
                case CATHEDRAL: {
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.HOLY, p.posX, p.posY, p.posZ, 0.0, 1.0, 0.0, 1.9, 1.2, 11, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:block.note.bell", 0.75f, 1.35f);
                    p.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 60, 0, false, false));
                    p.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 22, 0, false, false));
                    break;
                }
                case GALE: {
                    Vec3d pull = new Vec3d(d.at.x - p.posX, 0.0, d.at.z - p.posZ);
                    if (pull.lengthSquared() > 2.0) {
                        pull = pull.normalize().scale(0.35);
                        p.motionX += pull.x;
                        p.motionZ += pull.z;
                    }
                    p.motionY = Math.max(p.motionY, 0.28);
                    p.velocityChanged = true;
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 0), Fx.WIND, p.posX, p.posY + 0.9, p.posZ,
                            Math.cos(now * 0.5), 0.12, Math.sin(now * 0.5), 2.6, 0.0, 8, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("slash_light"), 0.55f, 1.35f);
                    break;
                }
                case BASTION: {
                    Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.EARTH, p.posX, p.posY, p.posZ, 0.0, 1.0, 0.0, 2.4, 1.2, 10, -1, 64.0);
                    Fx.sendFar(w, 2, Fx.EARTH, p.posX, p.posY + 0.15, p.posZ, 0.0, 0.0, 0.0, 2.8, 0.0, 10, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("blunt_slam"), 0.7f, 0.72f);
                    p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 35, 2, false, false));
                    break;
                }
                case VENOM: {
                    Fx.sendFar(w, 4, Fx.POISON, d.at.x, d.at.y + 1.8, d.at.z,
                            p.posX, p.posY + 0.9, p.posZ, 0.45, 0.0, 9, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:entity.spider.ambient", 0.55f, 0.72f);
                    p.addPotionEffect(new PotionEffect(MobEffects.POISON, 65, 0, false, false));
                    p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1, false, false));
                    break;
                }
                case BLOODMOON: {
                    double ang = now * 0.85;
                    Fx.sendFar(w, Fx.v(Fx.SLASH, 1), Fx.BLOOD, p.posX, p.posY + 1.0, p.posZ,
                            Math.cos(ang), 0.18, Math.sin(ang), 2.8, 0.0, 8, -1, 64.0);
                    Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:entity.wolf.growl", 0.6f, 0.8f);
                    p.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 60, 0, false, false));
                    if (boss.getHealth() < boss.getMaxHealth()) {
                        boss.heal(Math.max(1.0f, dmg * 0.4f));
                    }
                    break;
                }
                default: {
                    Fx.send(w, 15, d.fx(), p.posX, p.posY + 6.0, p.posZ, p.posX, p.posY, p.posZ, 0.6, 0.0, 6, -1);
                    break;
                }
            }
            d.struck++;
            SpellDomains.hurt(p, boss, dmg);
        }
    }
}
