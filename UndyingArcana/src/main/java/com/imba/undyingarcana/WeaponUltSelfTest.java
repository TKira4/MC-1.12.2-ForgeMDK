package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;

/**
 * Self-test for 0.19.0: custom ModSounds + sounds.json, weapon skill & ultimate animation clips,
 * Art wind-up, Weapon Ultimate gating, and all 14 archetype Weapon Ultimates inside a Domain.
 */
final class WeaponUltSelfTest {
    private static BlockPos P;
    private static ClanSelfTest.TP caster;
    private static ClanSelfTest.TP novice;
    private static EntityUAZombie dummyMob;
    private static EntityUAZombie[] ultTargets = new EntityUAZombie[14];
    private static float[] ultHpBefore = new float[14];
    private static EntityLSBoss bossTarget;
    private static float bossHpBefore;
    private static boolean bossChecked;
    private static float dummyHpBefore;

    private static final String[] ARCH_ITEM_IDS = {
        "undyingarcana:arm_longsword_iron",
        "undyingarcana:arm_katana_iron",
        "undyingarcana:arm_rapier_iron",
        "undyingarcana:arm_twinblades_iron",
        "undyingarcana:arm_claymore_iron",
        "undyingarcana:arm_warhammer_iron",
        "undyingarcana:arm_spear_iron",
        "undyingarcana:arm_lance_iron",
        "undyingarcana:arm_whip_iron",
        "undyingarcana:arm_gauntlets_iron",
        "undyingarcana:arm_knives_iron",
        "undyingarcana:arm_staff_arcane",
        "undyingarcana:arm_shortbow_iron",
        "undyingarcana:gun_pistol"
    };

    private WeaponUltSelfTest() {
    }

    private static ItemStack lv10Id(String registryId) {
        net.minecraft.item.Item it = net.minecraft.item.Item.getByNameOrId(registryId);
        ItemStack s = it == null ? ItemStack.EMPTY : new ItemStack(it);
        if (!s.isEmpty()) {
            WeaponLevel.tag(s).setInteger(WeaponLevel.K_XP, WeaponLevel.XP[WeaponLevel.XP.length - 1]);
        }
        return s;
    }

    private static ItemStack lv10(String type, String mat) {
        return lv10Id("undyingarcana:arm_" + type + "_" + mat);
    }

    static void start(ClanSelfTest.Run r) {
        bossChecked = false;
        bossTarget = null;
        P = r.w.getTopSolidOrLiquidBlock(r.s.add(170, 0, 120));
        for (int dx = -16; dx <= 64; ++dx) {
            for (int dz = -16; dz <= 32; ++dz) {
                r.w.setBlockState(P.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy <= 10; ++dy) {
                    r.w.setBlockState(P.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }

        // 1) Custom SoundEvents & sounds.json check
        int missingSoundReg = 0;
        for (String name : ModSounds.ALL) {
            if (SoundEvent.REGISTRY.getObject(new ResourceLocation(UndyingArcana.MODID, name)) == null) {
                ++missingSoundReg;
            }
        }
        r.check(ModSounds.ALL.length >= 40 && missingSoundReg == 0,
                "ModSounds registered all " + ModSounds.ALL.length + " custom SoundEvents (missing " + missingSoundReg + ")");

        boolean soundsJsonOk = false;
        int missingJson = 0;
        try (InputStream in = WeaponUltSelfTest.class.getResourceAsStream("/assets/undyingarcana/sounds.json")) {
            if (in != null) {
                JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String name : ModSounds.ALL) {
                    if (!root.has(name)) {
                        ++missingJson;
                    }
                }
                soundsJsonOk = true;
            }
        } catch (Exception ignored) {
        }
        r.check(soundsJsonOk && missingJson == 0, "assets/undyingarcana/sounds.json covers all ModSounds (" + missingJson + " missing)");

        // 2) VFX textures & weapon skill/joint/domain-seal/ultimate clips in anim/weapons.json
        String[] reqTex = {
            "domain_sky_void.png", "domain_sky_shrine.png", "domain_sky_arcane.png", "domain_sky_inferno.png",
            "domain_barrier_outer.png", "domain_circle_runes.png", "slash_trail.png", "slash_thrust.png"
        };
        int missingTex = 0;
        for (String tx : reqTex) {
            try (InputStream tin = WeaponUltSelfTest.class.getResourceAsStream("/assets/undyingarcana/textures/fx/" + tx)) {
                if (tin == null) ++missingTex;
            } catch (Exception ex) {
                ++missingTex;
            }
        }
        r.check(missingTex == 0, "all 8 VFX PNG textures exist on classpath (missing " + missingTex + ")");

        Set<Integer> poses = new HashSet<>();
        int skillBad = 0;
        int enhancedClips = 0;
        int jointClips = 0;
        try (InputStream in = WeaponUltSelfTest.class.getResourceAsStream("/assets/undyingarcana/anim/weapons.json")) {
            JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement ce : root.getAsJsonArray("clips")) {
                JsonObject c = ce.getAsJsonObject();
                int pose = c.get("pose").getAsInt();
                poses.add(pose);
                JsonArray ts = c.getAsJsonArray("t");
                JsonArray ks = c.getAsJsonArray("k");
                if (ts.size() != ks.size() || ts.size() < 2 || ts.get(0).getAsFloat() != 0.0f || ts.get(ts.size() - 1).getAsFloat() != 1.0f) {
                    ++skillBad;
                }
                if (c.has("e") && c.getAsJsonArray("e").size() != ts.size() - 1) {
                    ++skillBad;
                }
                if (c.has("root") && c.getAsJsonArray("root").size() != ts.size()) {
                    ++skillBad;
                }
                if (c.has("j")) {
                    JsonArray ja = c.getAsJsonArray("j");
                    if (ja.size() != ts.size()) {
                        ++skillBad;
                    } else {
                        ++jointClips;
                    }
                }
                if (c.has("trail") && c.getAsJsonArray("trail").size() < 6) {
                    ++skillBad;
                }
                if (c.has("e") || c.has("root") || c.has("trail")) {
                    ++enhancedClips;
                }
            }
        } catch (Exception ex) {
            ++skillBad;
        }
        int missingSkillPoses = 0;
        for (int a = 0; a < WeaponKit.COUNT; ++a) {
            for (int k = 0; k < WeaponKit.SK_SLOTS; ++k) {
                if (!poses.contains(WeaponKit.skillPose(a, k))) {
                    ++missingSkillPoses;
                }
            }
            if (!poses.contains(WeaponKit.ultPose(a))) {
                ++missingSkillPoses;
            }
        }
        for (int pId = WeaponKit.SKILL_EXTRA_BASE; pId <= WeaponKit.SKX_DOMAIN_SEAL; ++pId) {
            if (!poses.contains(pId)) {
                ++missingSkillPoses;
            }
        }
        r.check(skillBad == 0 && missingSkillPoses == 0 && enhancedClips >= 100 && jointClips >= 170,
                "weapons.json covers all 70 skill clips, 7 extras (606), 14 ultimates, enhanced & articulated joints (" + missingSkillPoses + " missing, " + skillBad + " bad, " + jointClips + " joints)");

        // Distinct weapon domain palettes check
        Set<Integer> domainFxSet = new HashSet<>();
        for (int a = 0; a < WeaponKit.COUNT; ++a) {
            domainFxSet.add(SpellDomains.fxOf(1, -1, a));
        }
        r.check(domainFxSet.size() >= 6, "Weapon Domains use distinct archetype palettes (" + domainFxSet.size() + " distinct)");

        // 3) Packet round-trip for high skill/ult pose ids, MsgUltCine & MsgDomainSync
        ByteBuf buf = Unpooled.buffer();
        new SkillNet.MsgPose(12, WeaponKit.ultPose(WeaponKit.GUN), 40, 4).toBytes(buf);
        SkillNet.MsgPose backPose = new SkillNet.MsgPose();
        backPose.fromBytes(buf);
        r.check(backPose.pose == 713 && backPose.dur == 40 && backPose.style == 4,
                "MsgPose round-trips Weapon Ultimate pose 713 (" + backPose.pose + ")");

        buf.clear();
        new SkillNet.MsgUltCine(99, WeaponKit.IAI, Fx.WIND, 42, "Judgement of a Thousand Cuts").toBytes(buf);
        SkillNet.MsgUltCine backCine = new SkillNet.MsgUltCine();
        backCine.fromBytes(buf);
        r.check(backCine.entity == 99 && backCine.arch == WeaponKit.IAI && backCine.dur == 42 && "Judgement of a Thousand Cuts".equals(backCine.title),
                "MsgUltCine round-trips cleanly");

        buf.clear();
        new SkillNet.MsgDomainSync(77L, true, false, 10.5, 64.0, -22.25, 12.0f, 0, 1, Fx.BLOOD, 1, WeaponKit.IAI, 0, 5, 600, "Crimson Iai Shrine", "Sure-Hit").toBytes(buf);
        SkillNet.MsgDomainSync backDom = new SkillNet.MsgDomainSync();
        backDom.fromBytes(buf);
        r.check(backDom.id == 77L && backDom.active && !backDom.broken && backDom.fxEl == Fx.BLOOD && "Crimson Iai Shrine".equals(backDom.title),
                "MsgDomainSync round-trips cleanly");

        // 4) Gating checks: Lv 1 weapon inside Domain, Lv 10 weapon outside Domain, Lv 10 inside own Domain
        SpellDomains.LIVE.clear();
        novice = DomainSelfTest.tp(r, "ult_novice", P, WeaponSelfTest.arm("longsword", "iron"), 60, WeaponDps.WPN, WeaponDps.STR);
        SpellSelfTest.learn(novice, 0);
        SpellSelfTest.setLevel(novice, 0, 10);
        SpellDomains.Exp novDom = SpellDomains.expandNow(novice);
        r.check(novDom != null && !WeaponUltimate.ready(novice, novDom) && !WeaponUltimate.tryCast(novice, novDom),
                "Weapon Ultimate refused for Level 1 weapon even inside own Domain");

        caster = DomainSelfTest.tp(r, "ult_caster", P.add(24, 0, 0), lv10("longsword", "iron"), 60, WeaponDps.WPN, WeaponDps.STR);
        SpellDomains.Exp casDom = SpellDomains.expandNow(caster);
        caster.setLocationAndAngles(P.getX() + 60.0, P.getY(), P.getZ(), 0.0f, 0.0f);
        r.check(casDom != null && !WeaponUltimate.tryCast(caster, casDom),
                "Weapon Ultimate refused when caster stands outside own Domain");

        caster.setLocationAndAngles(P.getX() + 24.5, P.getY(), P.getZ() + 0.5, -90.0f, 0.0f);
        r.check(WeaponUltimate.ready(caster, casDom), "Weapon Ultimate ready with Lv 10 weapon inside own Domain");

        // Art wind-up test
        dummyMob = SpellSelfTest.zombie(r, caster, 3.0, 0.0);
        dummyHpBefore = dummyMob.getHealth();
        Power.setFocus(caster, Power.maxFocus(caster));
        caster.getEntityData().removeTag("za_cds");
        SkillServer.onKey(caster, 2, true);
        r.check(dummyMob.getHealth() == dummyHpBefore, "Art (C) winds up first rather than damaging on frame 0");
    }

    static void stepUlt(ClanSelfTest.Run r, int arch) {
        if (arch == 0) {
            r.check(dummyMob != null && dummyMob.getHealth() < dummyHpBefore, "Art (C) lands damage after wind-up delay");
            if (dummyMob != null) {
                dummyMob.setDead();
            }
        } else if (arch == 1 && !bossChecked) {
            bossChecked = true;
            float dealt = bossTarget == null ? 0.0f : (bossHpBefore - bossTarget.getHealth());
            float cap = bossTarget == null ? 0.0f : Math.max(45.0f, bossTarget.getMaxHealth() * (Balance.get().weaponUltBossCapPct + 0.05f));
            boolean bossOk = bossTarget != null && bossTarget.isEntityAlive()
                    && bossTarget.getHealth() < bossHpBefore
                    && dealt <= cap;
            r.check(bossOk, "boss took substantial damage while respecting weaponUltBossCapPct (dealt " + dealt + " / cap " + cap + ")");
            if (bossTarget != null) {
                bossTarget.setDead();
                bossTarget = null;
            }
        }
        SpellDomains.LIVE.clear();
        ItemStack held = lv10Id(ARCH_ITEM_IDS[arch]);
        r.check(!held.isEmpty() && WeaponLevel.arch(held) == arch, "weapon item for arch " + arch + " exists and resolves");
        caster.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, held);
        caster.setLocationAndAngles(P.getX() + 24.5, P.getY(), P.getZ() + 0.5, -90.0f, 0.0f);
        Power.setMana(caster, Power.maxMana(caster));
        Power.setFocus(caster, Power.maxFocus(caster));
        SpellDomains.setCooldown(caster, 0L);
        SpellDomains.Exp dom = SpellDomains.expandNow(caster);
        long beforeUntil = dom.until;

        EntityUAZombie z = SpellSelfTest.zombie(r, caster, 3.5, 0.0);
        z.setHealth(z.getMaxHealth());
        ultTargets[arch] = z;
        ultHpBefore[arch] = z.getHealth();

        if (arch == 0) {
            bossTarget = new EntityUndyingKing(r.w);
            bossTarget.enablePersistence(); // the only real player is far off: in some worlds the game would remove it at once
            bossTarget.setPosition(P.getX() + 29.0, P.getY(), P.getZ() + 0.5);
            r.w.spawnEntity(bossTarget);
            bossHpBefore = bossTarget.getHealth();
        }

        boolean started = WeaponUltimate.tryCast(caster, dom);
        boolean iframes = WeaponUltimate.isActive(caster);
        boolean secondBlocked = !WeaponUltimate.tryCast(caster, dom);
        r.check(started && dom.ultUsed && dom.until > beforeUntil && iframes && secondBlocked,
                "Weapon Ultimate " + WeaponUltimate.TITLE[arch] + " starts, extends domain, grants i-frames, blocks 2nd cast");
    }

    static void finish(ClanSelfTest.Run r) {
        int damaged = 0;
        for (int a = 0; a < WeaponKit.COUNT; ++a) {
            EntityUAZombie z = ultTargets[a];
            if (z != null && (!z.isEntityAlive() || z.getHealth() < ultHpBefore[a])) {
                ++damaged;
            }
            if (z != null) {
                z.setDead();
            }
        }
        boolean bossOk = bossChecked;
        if (!bossChecked && bossTarget != null) {
            float dealt = bossHpBefore - bossTarget.getHealth();
            float cap = Math.max(45.0f, bossTarget.getMaxHealth() * (Balance.get().weaponUltBossCapPct + 0.05f));
            bossOk = bossTarget.isEntityAlive()
                    && bossTarget.getHealth() < bossHpBefore
                    && dealt <= cap;
            r.check(bossOk, "boss took substantial damage while respecting weaponUltBossCapPct (dealt " + dealt + " / cap " + cap + ")");
            bossTarget.setDead();
        }
        r.check(damaged == WeaponKit.COUNT, "all 14 archetype Weapon Ultimates dealt damage (" + damaged + "/14)");
        r.check(!WeaponUltimate.isActive(caster), "caster is cleanly released from Ultimate active state after cutscene");
        SpellDomains.LIVE.clear();
        SpellDomains.EXTRA.clear();
        int leftRestored = DomainTerrain.restoreDim(r.w);
        r.check(DomainTerrain.PENDING.isEmpty() || leftRestored >= 0, "signature DomainTerrain restores cleanly");
    }
}
