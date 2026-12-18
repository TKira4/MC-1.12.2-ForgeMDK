package com.imba.undyingarcana;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;

/**
 * Weapon identity: every weapon type belongs to one archetype with its own combo length, per-hit
 * multipliers, finisher and passive. MeleeCombat reads this table instead of the old 4 families.
 */
public final class WeaponKit {
    public static final int BLADE = 0, IAI = 1, FENCER = 2, DUAL = 3, HEAVY = 4, CRUSHER = 5, REACH = 6, LANCE = 7, CHAIN = 8, FIST = 9, THROWN = 10, CASTER = 11, BOW = 12, GUN = 13, COUNT = 14;
    public static final String[] NAME = {"Blade", "Iai", "Fencer", "Dual", "Heavy", "Crusher", "Reach", "Lance", "Chain", "Fist", "Thrown", "Caster", "Bow", "Gun"};
    /** Base combo length (hits until the finisher) per archetype. */
    static final int[] HITS = {4, 3, 5, 4, 3, 3, 3, 2, 3, 3, 2, 3, 3, 3};
    /** Damage multiplier of each combo hit; the last entry is the finisher. */
    static final float[][] STEP = {
        {1.0f, 1.1f, 1.2f, 1.45f},
        {1.0f, 1.15f, 1.5f},
        {1.0f, 1.05f, 1.1f, 1.15f, 1.6f},
        {1.0f, 1.08f, 1.15f, 1.35f},
        {1.15f, 1.35f, 1.85f},
        {1.15f, 1.35f, 1.9f},
        {1.0f, 1.12f, 1.4f},
        {1.0f, 1.6f},
        {1.0f, 1.12f, 1.35f},
        {1.0f, 1.12f, 1.35f},
        {1.0f, 1.3f},
        {1.0f, 1.1f, 1.3f},
        {1.0f, 1.1f, 1.3f},
        {1.0f, 1.1f, 1.3f}};
    public static final String[] FINISHER = {
        "Whirl: cuts everyone around the target",
        "Iaido dash: slices everything along a 3-block line",
        "Lunge: x1.6 and a step forward",
        "Cross spin: hits everyone around you",
        "Great arc: wide 4-block arc, staggers",
        "Earthshock: shockwave that stuns around the target",
        "Thrust, sweep or reap depending on the polearm",
        "Charge: huge knockback",
        "Lash: whip drags, flail crushes guards, nunchaku flurry",
        "Follow-up strike",
        "Spinning cut",
        "Arcane burst around the target",
        "Stock bash: knockback",
        "Stock bash: knockback"};

    private WeaponKit() {
    }

    /** Archetype of a weapon type name (Armory MOVE id, legacy/compat type or legend type). */
    public static int arch(String type, String family) {
        if (type == null) {
            type = "";
        }
        if (type.startsWith("fist_") || type.startsWith("form_")) {
            return FIST;
        }
        if (type.startsWith("m_") || type.startsWith("wand_")) {
            return CASTER;
        }
        switch (type) {
            case "longsword": case "saber": case "cleaver": case "vanilla_sword":
                return BLADE;
            case "katana":
                return IAI;
            case "rapier": case "dagger": case "parrying_dagger":
                return FENCER;
            case "twinblades": case "sickles":
                return DUAL;
            case "greatsword": case "greataxe": case "battleaxe": case "vanilla_axe":
                return HEAVY;
            case "warhammer": case "mace": case "hammer":
                return CRUSHER;
            case "spear": case "glaive": case "halberd": case "scythe": case "trident": case "pike": case "staff":
                return REACH;
            case "lance":
                return LANCE;
            case "flail": case "whip": case "nunchaku":
                return CHAIN;
            case "gauntlets": case "claws": case "wraps":
                return FIST;
            case "knives": case "chakram": case "boomerang": case "javelin": case "handaxe":
                return THROWN;
            case "bow": case "longbow": case "crossbow": case "repeater": case "switch":
                return BOW;
            case "pistol": case "shotgun": case "rifle": case "cannon":
                return GUN;
            default:
                break;
        }
        if (family == null) {
            return BLADE;
        }
        switch (family) {
            case "heavy": return HEAVY;
            case "polearm": return REACH;
            case "fist": return FIST;
            case "wand": return CASTER;
            case "bow": return BOW;
            case "gun": return GUN;
            default: return BLADE;
        }
    }

    /** Archetype of what the player holds, or -1 for nothing weapon-like. */
    public static int archOf(EntityPlayer p) {
        ItemStack h = p.getHeldItemMainhand();
        if (Forms.form(p) >= 0 || Martial.martialHands(p)) {
            return FIST;
        }
        SkillCatalog.Info in = SkillCatalog.identify(h);
        if (in != null) {
            return arch(in.type, in.family);
        }
        if (h.getItem() instanceof ItemAxe) {
            return HEAVY;
        }
        if (h.getItem() instanceof ItemSword) {
            return BLADE;
        }
        return -1;
    }

    public static String typeOf(ItemStack h) {
        SkillCatalog.Info in = SkillCatalog.identify(h);
        return in == null ? "" : in.type;
    }

    /** Combo length for a weapon type in a stance (Agile +1, Breaker -1), plus weapon talents. */
    public static int hits(int arch, String type, int stance, int bonus) {
        int n = arch < 0 ? 3 : HITS[arch];
        if ("nunchaku".equals(type)) {
            n = 6;
        } else if ("scythe".equals(type)) {
            n = 4;
        }
        n += stance == MeleeCombat.STANCE_AGILE ? 1 : -1;
        return Math.max(2, Math.min(8, n + bonus));
    }

    /** Multiplier of combo hit {@code idx} (0-based) in a combo of {@code len} hits; the last one is the finisher. */
    public static float stepMult(int arch, int idx, int len) {
        float[] s = STEP[arch < 0 ? 0 : arch];
        if (idx >= len - 1) {
            return s[s.length - 1];
        }
        return s[Math.min(idx, s.length - 2)];
    }

    /** Attack charge needed for a swing to count toward the combo. */
    public static float minCharge(int arch) {
        switch (arch) {
            case FENCER: case DUAL: case FIST: case THROWN:
                return 0.55f;
            case HEAVY: case CRUSHER:
                return 0.9f;
            case LANCE:
                return 0.8f;
            default:
                return 0.72f;
        }
    }

    /** Extra melee reach in blocks beyond the vanilla 3. */
    public static double reach(String type) {
        switch (type == null ? "" : type) {
            case "pike": return 2.0;
            case "spear": case "glaive": case "halberd": case "lance": return 1.5;
            case "trident": return 1.2;
            case "scythe": case "staff": case "javelin": return 1.0;
            case "whip": return 2.5;
            case "flail": return 0.5;
            default: return 0.0;
        }
    }

    static void knock(EntityLivingBase t, Vec3d dir, double h, double v) {
        t.motionX += dir.x * h;
        t.motionZ += dir.z * h;
        t.motionY = Math.max(t.motionY, v);
        t.velocityChanged = true;
    }

    /**
     * Archetype passives on any melee hit, before the combo multiplier.
     * {@code idle} is how many ticks passed since the swing before this one.
     */
    static float passive(EntityPlayerMP p, EntityLivingBase t, int arch, String type, float dmg, long idle, int combo, int stance, Vec3d dir) {
        long now = p.world.getTotalWorldTime();
        if (stance == MeleeCombat.STANCE_BREAKER && t.getTotalArmorValue() > 0) {
            dmg *= 1.08f;
        }
        switch (arch) {
            case IAI:
                if (combo == 0 && idle >= 40L) {
                    float iai = 1.5f + WeaponLevel.talent(p, WeaponLevel.T_IAI_DRAW);
                    dmg *= iai;
                    Fx.send(p.world, 1, 0, t.posX, t.posY + t.height * 0.6, t.posZ, dir.x, 0.0, dir.z, 2.0, 0.0, 5, -1);
                    Fx.sound(p, "minecraft:entity.player.attack.sweep", 1.0f, 1.7f);
                    p.sendStatusMessage(new TextComponentString("§f✦ IAI DRAW! §7x" + String.format("%.2f", iai).replaceAll("0+$", "").replaceAll("\\.$", "")), true);
                }
                break;
            case FENCER: {
                Vec3d tl = t.getLookVec();
                Vec3d toP = new Vec3d(p.posX - t.posX, 0.0, p.posZ - t.posZ);
                if (toP.lengthSquared() > 1.0E-4 && new Vec3d(tl.x, 0.0, tl.z).normalize().dotProduct(toP.normalize()) < -0.3) {
                    float bs = 1.4f + WeaponLevel.talent(p, WeaponLevel.T_BACKSTAB);
                    dmg *= bs;
                    Fx.at(p.world, Fx.v(10, 3), 12, t.posX, t.posY + t.height * 0.6, t.posZ, 1.0);
                    p.sendStatusMessage(new TextComponentString("§5✦ BACKSTAB! §7x" + String.format("%.2f", bs).replaceAll("0+$", "").replaceAll("\\.$", "")), true);
                }
                break;
            }
            case CRUSHER:
                if ("mace".equals(type)) {
                    Pierce.addSunder(t, now, 1 + (int) WeaponLevel.talent(p, WeaponLevel.T_SUNDER));
                }
                break;
            case LANCE:
                if (p.isSprinting()) {
                    double sp = Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ);
                    float bonus = (float) Math.min(0.6, sp * 2.5);
                    dmg *= 1.0f + bonus;
                    knock(t, dir, 0.6 + bonus, 0.25);
                }
                break;
            case CASTER:
                dmg *= 0.5f;
                break;
            default:
                break;
        }
        return dmg;
    }

    private static void hitAround(EntityPlayerMP p, EntityLivingBase skip, double x, double y, double z, double r, float dmg, Vec3d arcDir, double minDot) {
        MeleeCombat.runProc(() -> {
            for (EntityLivingBase o : SkillShapes.around(p.world, x, y, z, r)) {
                if (o == skip || o == p || !SkillShapes.isTarget(o)) {
                    continue;
                }
                if (arcDir != null) {
                    Vec3d to = new Vec3d(o.posX - p.posX, 0.0, o.posZ - p.posZ);
                    if (to.lengthSquared() > 1.0E-4 && to.normalize().dotProduct(arcDir) < minDot) {
                        continue;
                    }
                }
                o.hurtResistantTime = 0;
                o.attackEntityFrom(DamageSource.causePlayerDamage(p), dmg);
            }
        });
    }

    private static void stagger(EntityPlayerMP p, EntityLivingBase t, int posture, int slowAmp) {
        long now = p.world.getTotalWorldTime();
        int extra = (int) WeaponLevel.talent(p, WeaponLevel.T_STUN_LONG);
        SkillShapes.mark(t, "za_stg_", String.valueOf(now + 80L + extra), true);
        t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40 + extra, slowAmp));
        if (t instanceof EntityLSBoss) {
            ((EntityLSBoss) t).addPosture(p, posture);
        }
    }

    /** The finisher of a full combo. */
    static void finisher(EntityPlayerMP p, EntityLivingBase t, int arch, String type, int stance, float finDmg, int fxEl, Vec3d dir) {
        boolean brk = stance == MeleeCombat.STANCE_BREAKER;
        float area = 1.0f + WeaponLevel.talent(p, WeaponLevel.T_FINISH_AREA);
        final float fin = finDmg * (1.0f + WeaponLevel.talent(p, WeaponLevel.T_FINISH_DMG));
        int stunExtra = (int) WeaponLevel.talent(p, WeaponLevel.T_STUN_LONG);
        switch (arch) {
            case IAI: {
                // dash 3 blocks along the look and cut everything on the line
                Fx.send(p.world, 9, fxEl, p.posX, p.posY + 0.9, p.posZ, p.posX + dir.x * 3.5, p.posY + 0.9, p.posZ + dir.z * 3.5, 1.2, 0.0, 6, -1);
                SkillShapes.launch(p, dir.x * 1.2, 0.05, dir.z * 1.2);
                float cut = fin * 0.7f;
                for (int i = 1; i <= 3; ++i) {
                    hitAround(p, t, p.posX + dir.x * i, p.posY + 0.5, p.posZ + dir.z * i, 1.4 * area, cut, null, 0.0);
                }
                Fx.sound(p, "minecraft:entity.player.attack.sweep", 1.0f, 1.9f);
                Power.addFocus(p, stance == 0 ? 10.0f : 6.0f);
                break;
            }
            case FENCER:
                SkillShapes.launch(p, dir.x * 0.7, 0.05, dir.z * 0.7);
                Fx.send(p.world, 31, fxEl, p.posX, p.posY + 1.1, p.posZ, t.posX + dir.x, t.posY + 1.0, t.posZ + dir.z, 0.6, 0.0, 5, -1);
                if ("dagger".equals(type) || "parrying_dagger".equals(type)) {
                    t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0));
                }
                Power.addFocus(p, stance == 0 ? 12.0f : 8.0f);
                break;
            case DUAL:
                Fx.at(p.world, 17, fxEl == 0 ? 11 : fxEl, p.posX, p.posY + 0.9, p.posZ, 2.6);
                hitAround(p, t, p.posX, p.posY + 0.5, p.posZ, 3.0 * area, fin * 0.5f, null, 0.0);
                if ("sickles".equals(type)) {
                    for (EntityLivingBase o : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 5.0)) {
                        if (o != p && SkillShapes.isTarget(o)) {
                            Vec3d in = new Vec3d(p.posX - o.posX, 0.0, p.posZ - o.posZ);
                            if (in.lengthSquared() > 1.0) {
                                knock(o, in.normalize(), 0.5, 0.1);
                            }
                        }
                    }
                }
                Power.addFocus(p, stance == 0 ? 12.0f : 8.0f);
                break;
            case HEAVY:
                stagger(p, t, brk ? 2 : 1, 1);
                Fx.at(p.world, 32, 5, t.posX, t.posY + 0.08, t.posZ, 2.6);
                hitAround(p, t, p.posX + dir.x * 2.0, p.posY + 0.5, p.posZ + dir.z * 2.0, 4.0 * area, fin * 0.6f, dir, 0.34);
                break;
            case CRUSHER:
                stagger(p, t, brk ? 3 : 2, 3);
                Fx.at(p.world, 3, 5, t.posX, t.posY + 0.1, t.posZ, 3.6 * area);
                Fx.at(p.world, 17, 5, t.posX, t.posY + 0.1, t.posZ, 2.6 * area);
                Fx.shake(p.world, p.posX, p.posY, p.posZ, 8.0, 0.7f, 4);
                Fx.sound(p, "minecraft:entity.generic.explode", 0.55f, 1.3f);
                MeleeCombat.runProc(() -> {
                    for (EntityLivingBase o : SkillShapes.around(p.world, t.posX, t.posY, t.posZ, 4.0 * area)) {
                        if (o == t || o == p || !SkillShapes.isTarget(o)) {
                            continue;
                        }
                        o.hurtResistantTime = 0;
                        o.attackEntityFrom(DamageSource.causePlayerDamage(p), fin * 0.5f);
                        o.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30 + stunExtra, 3));
                        o.motionY = Math.max(o.motionY, 0.35);
                        o.velocityChanged = true;
                    }
                });
                break;
            case REACH:
                if ("scythe".equals(type)) {
                    Fx.at(p.world, 17, 4, p.posX, p.posY + 0.9, p.posZ, 3.2);
                    float reap = fin * 0.55f;
                    int[] n = {0};
                    MeleeCombat.runProc(() -> {
                        for (EntityLivingBase o : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 3.5 * area)) {
                            if (o == t || o == p || !SkillShapes.isTarget(o)) {
                                continue;
                            }
                            o.hurtResistantTime = 0;
                            if (o.attackEntityFrom(DamageSource.causePlayerDamage(p), reap)) {
                                ++n[0];
                            }
                        }
                    });
                    p.heal((fin + reap * n[0]) * 0.1f);
                } else if ("glaive".equals(type) || "halberd".equals(type) || "staff".equals(type)) {
                    Fx.send(p.world, 1, fxEl, t.posX, t.posY + t.height * 0.6, t.posZ, dir.x, 0.0, dir.z, 2.2, 0.0, 6, -1);
                    hitAround(p, t, p.posX + dir.x * 2.5, p.posY + 0.5, p.posZ + dir.z * 2.5, 3.2 * area, fin * 0.6f, dir, 0.2);
                    if ("halberd".equals(type)) {
                        stagger(p, t, brk ? 2 : 1, 1);
                    }
                } else {
                    Fx.send(p.world, 31, fxEl, p.posX, p.posY + 1.1, p.posZ, p.posX + dir.x * 5.5, p.posY + 1.1, p.posZ + dir.z * 5.5, 1.0, 0.0, 6, -1);
                    float pierce = fin * 0.6f;
                    for (int i = 2; i <= 5; i += 1) {
                        hitAround(p, t, p.posX + dir.x * i, p.posY + 0.5, p.posZ + dir.z * i, 1.3 * area, pierce, null, 0.0);
                    }
                    if ("trident".equals(type) && p.world.isRaining()) {
                        p.world.addWeatherEffect(new EntityLightningBolt(p.world, t.posX, t.posY, t.posZ, true));
                        MeleeCombat.runProc(() -> {
                            t.hurtResistantTime = 0;
                            t.attackEntityFrom(DamageSource.LIGHTNING_BOLT, fin * 0.4f);
                        });
                    }
                }
                Power.addFocus(p, stance == 0 ? 10.0f : 6.0f);
                break;
            case LANCE:
                knock(t, dir, 1.6, 0.45);
                Fx.shake(p.world, p.posX, p.posY, p.posZ, 6.0, 0.6f, 3);
                if (t instanceof EntityLSBoss) {
                    ((EntityLSBoss) t).addPosture(p, brk ? 2 : 1);
                }
                break;
            case CHAIN:
                if ("whip".equals(type)) {
                    Vec3d in = new Vec3d(p.posX - t.posX, 0.0, p.posZ - t.posZ);
                    if (in.lengthSquared() > 2.0) {
                        knock(t, in.normalize(), 0.9, 0.2);
                    }
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1));
                } else if ("flail".equals(type)) {
                    stagger(p, t, brk ? 3 : 2, 1);
                    MeleeCombat.runProc(() -> {
                        t.hurtResistantTime = 0;
                        t.attackEntityFrom(DamageSource.causePlayerDamage(p).setDamageBypassesArmor(), fin * 0.3f);
                    });
                } else {
                    float flurry = fin * 0.2f;
                    SkillServer.repeat(2, 2, 3, i -> {
                        if (!p.isDead && t.isEntityAlive() && p.getDistanceSq(t) <= 25.0) {
                            MeleeCombat.runProc(() -> {
                                t.hurtResistantTime = 0;
                                t.attackEntityFrom(DamageSource.causePlayerDamage(p), flurry);
                            });
                            Fx.at(p.world, Fx.v(10, 1), 9, t.posX, t.posY + t.height * 0.5, t.posZ, 0.7);
                        }
                    });
                }
                Power.addFocus(p, stance == 0 ? 10.0f : 6.0f);
                break;
            case FIST: {
                float followDmg = fin * 0.35f;
                SkillServer.schedule(3, () -> {
                    if (!p.isDead && t.isEntityAlive() && p.getDistanceSq(t) <= 25.0) {
                        MeleeCombat.runProc(() -> {
                            t.hurtResistantTime = 0;
                            t.attackEntityFrom(DamageSource.causePlayerDamage(p), followDmg);
                            Fx.at(p.world, Fx.v(10, 4), 9, t.posX, t.posY + t.height * 0.5, t.posZ, 1.1);
                            Fx.sound(p, "minecraft:entity.player.attack.strong", 0.85f, 1.35f);
                        });
                    }
                });
                Power.addFocus(p, stance == 0 ? 10.0f : 6.0f);
                break;
            }
            case CASTER:
                Fx.at(p.world, 17, fxEl == 0 ? 8 : fxEl, t.posX, t.posY + 0.5, t.posZ, 2.0);
                hitAround(p, t, t.posX, t.posY, t.posZ, 2.5 * area, fin * 0.5f, null, 0.0);
                Power.addMana(p, 4.0f);
                break;
            case BOW:
            case GUN:
                knock(t, dir, 1.0, 0.3);
                break;
            default: {
                // BLADE and THROWN: cleave around the target
                Power.addFocus(p, stance == 0 ? 12.0f : 8.0f);
                hitAround(p, t, t.posX, t.posY, t.posZ, 2.8 * area, fin * 0.55f, null, 0.0);
                if ("cleaver".equals(type)) {
                    t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0));
                }
                break;
            }
        }
        if (brk && arch != HEAVY && arch != CRUSHER) {
            stagger(p, t, 1, 1);
        }
        float stam = WeaponLevel.talent(p, WeaponLevel.T_FINISH_STAMINA);
        if (stam > 0.0f) {
            Power.addFocus(p, stam);
        }
        float kb = WeaponLevel.talent(p, WeaponLevel.T_KNOCK);
        if (kb > 0.0f) {
            knock(t, dir, kb * 1.4, 0.3);
        }
        WeaponLevel.onFinisher(p);
    }

    /** Pose id of a weapon clip for MsgPose: 200 + archetype*16 + step (step 15 = finisher). */
    public static int pose(int arch, int step) {
        return 200 + arch * 16 + Math.max(0, Math.min(15, step));
    }

    public static final int P_FINISH = 15, P_THROW = 12, P_CAST = 11, P_RELOAD = 10, P_LOAD = 9, P_FIRE = 8;

    public static final int SKILL_POSE_BASE = 500;
    public static final int SK_QUICK = 0, SK_CHARGE = 1, SK_HEAVY = 2, SK_ART_WIND = 3, SK_ART_STRIKE = 4, SK_SLOTS = 5;
    public static final int SKILL_EXTRA_BASE = 600;
    public static final int SKX_LEAP = 600, SKX_SLAM = 601, SKX_SPIN = 602, SKX_FLURRY = 603, SKX_CHANNEL = 604, SKX_BACKHOP = 605, SKX_DOMAIN_SEAL = 606;
    public static final int ULT_POSE_BASE = 700;

    public static int skillPose(int arch, int kind) {
        int a = Math.max(0, Math.min(COUNT - 1, arch));
        int k = Math.max(0, Math.min(SK_SLOTS - 1, kind));
        return SKILL_POSE_BASE + a * SK_SLOTS + k;
    }

    public static int ultPose(int arch) {
        return ULT_POSE_BASE + Math.max(0, Math.min(COUNT - 1, arch));
    }

    public static boolean isSkillPose(int pose) {
        return pose >= SKILL_POSE_BASE;
    }

    public static boolean isChargePose(int pose) {
        return pose >= SKILL_POSE_BASE && pose < SKILL_EXTRA_BASE && (pose - SKILL_POSE_BASE) % SK_SLOTS == SK_CHARGE;
    }

    public static boolean isUltPose(int pose) {
        return pose >= ULT_POSE_BASE && pose < ULT_POSE_BASE + COUNT;
    }

    /** Tells everyone tracking the player which weapon clip to play. */
    static void sendPose(EntityPlayerMP p, int arch, int step, int dur) {
        if (arch < 0) {
            return;
        }
        SkillNet.NET.sendToAllTracking(new SkillNet.MsgPose(p.getEntityId(), pose(arch, step), Math.max(2, Math.min(120, dur)), 0), p);
    }

    /** Sends a skill, charge-hold, or ultimate pose to both the caster and everyone tracking them. */
    public static void sendSkillPose(EntityPlayerMP p, int pose, int dur, int style) {
        if (p == null || pose < SKILL_POSE_BASE) {
            return;
        }
        SkillNet.MsgPose msg = new SkillNet.MsgPose(p.getEntityId(), pose, Math.max(0, Math.min(120, dur)), style);
        if (p.connection != null) {
            SkillNet.NET.sendTo(msg, p);
        }
        SkillNet.NET.sendToAllTracking(msg, p);
    }
}
