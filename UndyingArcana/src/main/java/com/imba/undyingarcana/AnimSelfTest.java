package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Selftest of the 0.17 attack animations: the clips load, blows land on their hit marks, a parry on the
 * glint works, an early one does not, red blows cannot be parried, combos need a parry per blow, and a
 * sidestep out of the cone makes the blow miss.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public class AnimSelfTest {
    static final String[] BONES = {"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg", "root", "wingL", "wingR", "frontLegR", "frontLegL", "midLegR", "midLegL",
            "rightForearm", "leftForearm", "weapon", "staff", "jaw", "cape", "collar", "ribbon0", "ribbon1", "rightMirror", "leftMirror"};
    /** World times each test player was hurt. */
    static final Map<ClanSelfTest.TP, List<Long>> HURT = new HashMap<>();
    static final List<Lane> LANES = new ArrayList<>();
    static long t0;

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        List<Long> l = e.getEntityLiving() instanceof ClanSelfTest.TP ? HURT.get(e.getEntityLiving()) : null;
        if (l != null && e.getAmount() > 0.0f) {
            l.add(e.getEntityLiving().world.getTotalWorldTime());
        }
    }

    static final class Lane {
        final String name;
        final EntityLivingBase mob;
        final ClanSelfTest.TP tp;
        CombatActive.PendingStrike ps;

        Lane(String name, EntityLivingBase mob, ClanSelfTest.TP tp) {
            this.name = name;
            this.mob = mob;
            this.tp = tp;
        }

        /** Ticks after the strike began at which the test player was hurt. */
        List<Long> hurt() {
            List<Long> out = new ArrayList<>();
            for (long t : HURT.get(this.tp)) {
                out.add(t - this.ps.start);
            }
            return out;
        }

        void press() {
            Power.setFocus(this.tp, 100.0f);
            CombatActive.setParryHeld(this.tp, true);
        }

        void release() {
            CombatActive.setParryHeld(this.tp, false);
        }
    }

    // ------------------------------------------------------------------ static checks

    static void staticChecks(ClanSelfTest.Run r) {
        r.check(MobAnim.loadError == null && MobAnim.count() >= 13, "attack clips load (" + MobAnim.count() + " clips" + (MobAnim.loadError == null ? "" : ", " + MobAnim.loadError) + ")");
        Set<String> known = new HashSet<>(Arrays.asList(BONES));
        List<String> bad = new ArrayList<>();
        for (MobAnim.Clip c : MobAnim.all()) {
            for (MobAnim.Track t : c.tracks) {
                if (!known.contains(t.bone)) {
                    bad.add(c.name + ":" + t.bone);
                }
            }
            for (int h : c.hits) {
                if (h < MobAnim.GLINT_LEAD || h >= c.length) {
                    bad.add(c.name + " blow at " + h);
                }
            }
        }
        r.check(bad.isEmpty(), "every clip uses known bones and leaves a full glint before each blow " + bad);
        String[] used = {"zombie.swipe", "zombie.walker.claw", "zombie.walker.overhead", "zombie.brute.smash", "zombie.brute.sweep", "zombie.brute.grab",
                "human.slash", "human.legion.slash", "human.legion.bash", "human.thug.combo", "boss.colossus.cleave", "boss.colossus.slam", "biped.stagger"};
        List<String> missing = new ArrayList<>();
        for (String n : used) {
            if (MobAnim.get(n) == null) {
                missing.add(n);
            }
        }
        r.check(missing.isEmpty(), "every clip the mobs pick exists " + missing);
        MobAnim.Clip slam = MobAnim.get("boss.colossus.slam");
        r.check(slam != null && slam.hits.length == 1 && slam.hits[0] == 15 && slam.red[0] && slam.length >= 26,
                "the Colossus slam clip lands on the move's damage tick (15) in red and lasts through the aftershock");
        MobAnim.Clip combo = MobAnim.get("human.thug.combo");
        r.check(combo != null && combo.hits.length == 2 && !combo.anyRed() && Math.abs(combo.mult[0] - 0.7f) < 1e-4f, "the thug combo has two parryable blows");
        // every zombie type has its own attacks
        java.util.Random rnd = new java.util.Random(5L);
        List<String> plain = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ZType t : ZType.values()) {
            EntityUAZombie z = zombie(r.w, t);
            for (int i = 0; i < 60; ++i) {
                MobAnim.Clip c = MobAnim.attackFor(z, i % 2 == 0 ? 1.5 : 3.0, rnd);
                if (c == null || c.name.equals("zombie.swipe")) {
                    plain.add(t.id());
                    break;
                }
                seen.add(c.name);
            }
        }
        r.check(plain.isEmpty() && seen.size() >= 14, "all nine zombie types swing their own attacks (" + seen.size() + " clips, plain: " + plain + ")");
        // faction mobs and bandits: every kind has its own attack (the bearer and chief mix in the plain slash)
        List<String> fPlain = new ArrayList<>();
        Set<String> fSeen = new HashSet<>();
        for (int k = 0; k <= EntityFaction.BURROWER; ++k) {
            EntityFaction f = new EntityFaction(r.w);
            f.setup(k, false);
            boolean own = false;
            for (int i = 0; i < 40; ++i) {
                MobAnim.Clip c = MobAnim.attackFor(f, i % 2 == 0 ? 1.5 : 3.5, rnd);
                if (c != null) {
                    fSeen.add(c.name);
                    own |= !c.name.equals("human.slash");
                }
            }
            if (!own) {
                fPlain.add("faction " + k);
            }
        }
        for (int b = EntityBandit.THUG; b <= EntityBandit.CHIEF; ++b) {
            EntityBandit e = new EntityBandit(r.w);
            e.setup(b);
            boolean own = false;
            for (int i = 0; i < 40; ++i) {
                MobAnim.Clip c = MobAnim.attackFor(e, 2.0, rnd);
                if (c != null) {
                    fSeen.add(c.name);
                    own |= !c.name.equals("human.slash");
                }
            }
            if (!own) {
                fPlain.add("bandit " + b);
            }
        }
        r.check(fPlain.isEmpty() && fSeen.size() >= 14, "every faction mob and bandit swings its own attacks (" + fSeen.size() + " clips, plain: " + fPlain + ")");
        // bosses: every move state of every boss has a clip; the Warlord swings its own melee
        String[] bosses = {"bone_colossus", "infernal_brute", "frost_lich", "mirror_lich", "void_stalker", "plague_mother", "thunder_warden",
                "undying_king", "crimson_matriarch", "gale_sovereign", "fallen_seraph", "zombie_warlord"};
        List<String> noClip = new ArrayList<>();
        for (String b : bosses) {
            for (int s = 1; s <= 10; ++s) {
                if (s != 5 && MobAnim.forState(b, -1, s) == null) {
                    noClip.add(b + ":" + s);
                }
            }
            if (MobAnim.forState(b, -1, 5) != null) {
                noClip.add(b + ":5 (stagger keeps its pose)");
            }
            for (int s = 1; s <= 2; ++s) {
                if (MobAnim.get("boss." + b + ".s" + s) == null) {
                    noClip.add(b + " own melee s" + s);
                }
            }
        }
        r.check(noClip.isEmpty(), "all twelve bosses have a clip for every move state, and their own melee swing " + noClip);
        // every move state each boss's code plays (read from the sources when the clips were made) has the move's own clip
        List<String> noMove = new ArrayList<>();
        int pairs = 0;
        for (String bm : MOVE_STATES.split(";")) {
            String b = bm.substring(0, bm.indexOf(':'));
            for (String ms : bm.substring(bm.indexOf(':') + 1).split(",")) {
                int m = Integer.parseInt(ms.substring(0, ms.indexOf('=')));
                for (String s : ms.substring(ms.indexOf('=') + 1).split("\\.")) {
                    ++pairs;
                    String want = "boss." + b + ".m" + m + ".s" + s;
                    MobAnim.Clip c = MobAnim.forState(b, m, Integer.parseInt(s));
                    if (c == null || !c.name.equals(want)) {
                        noMove.add(want);
                    }
                }
            }
        }
        r.check(noMove.isEmpty() && pairs >= 190, "each of the 11 bosses has its own clip for every move it makes (" + pairs + " move states) " + noMove);
        EntityZombieWarlord wl = new EntityZombieWarlord(r.w);
        MobAnim.Clip wc = MobAnim.attackFor(wl, 2.0, rnd);
        r.check(wl instanceof MobAnim.Animated && wc != null && wc.name.startsWith("boss.warlord."), "the Zombie Warlord swings its own melee (" + (wc == null ? "none" : wc.name) + ")");
        MobAnim.Clip charge = MobAnim.get("boar.charge");
        r.check(charge != null && charge.anyRed() && charge.hits[0] == EntityFaction.AICharge.WINDUP && charge.length >= EntityFaction.AICharge.WINDUP + 20,
                "the boar's charge flashes red as it ends its wind-up and lasts through the run");
        models(r);
        playerClips(r);
        distinct(r);
    }

    private static final String[] SIG_BONES = {"body", "rightArm", "leftArm", "rightLeg", "leftLeg", "head"};

    /** A clip's motion: the body, arm, leg and head angles and the root offset (x4) at 8 points of its length. */
    static float[] signature(MobAnim.Clip c) {
        float[] out = new float[8 * 21];
        float[] v = new float[3];
        int k = 0;
        for (int i = 0; i < 8; ++i) {
            float sec = c.length / 20.0f * i / 7.0f;
            for (String b : SIG_BONES) {
                MobAnim.Track t = c.track(b, false);
                v[0] = v[1] = v[2] = 0.0f;
                if (t != null) {
                    t.sample(sec, v);
                }
                out[k++] = v[0];
                out[k++] = v[1];
                out[k++] = v[2];
            }
            MobAnim.Track t = c.track("root", true);
            v[0] = v[1] = v[2] = 0.0f;
            if (t != null) {
                t.sample(sec, v);
            }
            out[k++] = 4 * v[0];
            out[k++] = 4 * v[1];
            out[k++] = 4 * v[2];
        }
        return out;
    }

    static float apart(float[] a, float[] b) {
        double s = 0;
        for (int i = 0; i < a.length; ++i) {
            s += (a[i] - b[i]) * (a[i] - b[i]);
        }
        return (float) Math.sqrt(s / a.length);
    }

    /**
     * Every boss moves its own way: no clip of one boss is closer than 9 degrees (RMS over its length) to any clip of
     * another, and the player's weapon groups stand, walk and run apart (12 degrees). tools/clip_diff.py is the same
     * check on the generated files.
     */
    static void distinct(ClanSelfTest.Run r) {
        Map<String, float[]> sig = new HashMap<>();
        for (MobAnim.Clip c : MobAnim.all()) {
            String[] p = c.name.split("\\.");
            if (p.length >= 3 && p[0].equals("boss") && !Arrays.asList("heavy", "caster", "blade", "agile").contains(p[1]) && p[p.length - 1].matches("s\\d+")) {
                sig.put(c.name, signature(c));
            }
        }
        float worst = Float.MAX_VALUE;
        String pair = "";
        for (Map.Entry<String, float[]> a : sig.entrySet()) {
            String ba = a.getKey().split("\\.")[1];
            for (Map.Entry<String, float[]> b : sig.entrySet()) {
                if (a.getKey().compareTo(b.getKey()) < 0 && !ba.equals(b.getKey().split("\\.")[1])) {
                    float d = apart(a.getValue(), b.getValue());
                    if (d < worst) {
                        worst = d;
                        pair = a.getKey() + " ~ " + b.getKey();
                    }
                }
            }
        }
        r.check(sig.size() >= 200 && worst >= 9.0f, "the bosses move apart: the closest clips of two bosses differ by "
                + String.format("%.1f", worst) + " deg (" + pair + ", " + sig.size() + " clips)");
        // fourteen weapon groups: no two may share a state outright, and over the four states together they stand well apart
        String[] groups = MobAnim.PLAYER_GROUPS;
        String[] states = {"idle", "combat", "walk", "run"};
        float pw = Float.MAX_VALUE, pc = Float.MAX_VALUE;
        String pp = "", pcp = "";
        for (int i = 0; i < groups.length; ++i) {
            for (int j = i + 1; j < groups.length; ++j) {
                float sum = 0.0f;
                for (String st : states) {
                    MobAnim.Clip a = MobAnim.get("player." + groups[i] + "." + st);
                    MobAnim.Clip b = MobAnim.get("player." + groups[j] + "." + st);
                    float d = a == null || b == null ? 0.0f : apart(signature(a), signature(b));
                    sum += d * d;
                    if (d < pw) {
                        pw = d;
                        pp = st + " " + groups[i] + "/" + groups[j];
                    }
                }
                float all = (float) Math.sqrt(sum / states.length);
                if (all < pc) {
                    pc = all;
                    pcp = groups[i] + "/" + groups[j];
                }
            }
        }
        r.check(groups.length == WeaponKit.COUNT && pw >= 7.0f && pc >= 12.0f, "the player's " + groups.length + " weapon groups stand, walk and run apart: closest state "
                + pp + " " + String.format("%.1f", pw) + " deg, closest overall " + pcp + " " + String.format("%.1f", pc) + " deg");
    }

    /** 0.18 models: every shipped geo model reads, has the biped bones, keeps its UVs on its texture, and is used. */
    /** Geo models the renderers ask for by name (RenderFaction, RenderBandit, RenderClanNPC, RenderArcanist, RenderNell). */
    static final List<String> WAVE3 = java.util.Arrays.asList("human/cultist", "human/priest", "human/rogue_mage", "human/bandit",
            "human/bandit_archer", "human/bandit_brute", "human/bandit_chief", "human/mercenary", "npc/guard", "npc/archer",
            "npc/healer", "npc/smith", "npc/merchant", "npc/nell", "npc/osric", "npc/child", "npc/queen", "npc/physician", "npc/captain", "npc/rider", "npc/scribe", "npc/herald", "npc/farmer", "npc/miner", "mage/pyromancer", "mage/cryomancer",
            "mage/stormcaller", "mage/hexer", "mage/arcanist", "bone/legionary", "bone/bone_archer", "bone/bearer", "beast/boar",
            "beast/spider", "beast/burrower");

    static void models(ClanSelfTest.Run r) {
        List<String> ids = GeoData.ids();
        List<String> bad = new ArrayList<>();
        int cubes = 0;
        for (String id : ids) {
            GeoData g = GeoData.get(id);
            if (g == null) {
                bad.add(id + " unreadable");
                continue;
            }
            bad.addAll(g.problems());
            for (GeoData.Bone b : g.bones.values()) {
                cubes += b.cubes.size();
            }
            if (AnimSelfTest.class.getResource("/assets/undyingarcana/textures/entity/geo/" + id + ".png") == null) {
                bad.add(id + " has no texture");
            }
            String[] part = id.split("/");
            boolean known = part.length == 2 && ("zombie".equals(part[0]) ? ZType.byId(part[1]) != null
                    : "boss".equals(part[0]) ? MobAnim.forState(part[1], -1, 1) != null : WAVE3.contains(id));
            if (!known) {
                bad.add(id + " is no mob of ours");
            }
            if (id.startsWith("beast/") ? !g.bones.containsKey("head") && !g.bones.containsKey("seg0")
                    : !g.bones.containsKey("rightForearm")) {
                bad.add(id + " has no elbow");
            }
        }
        for (String b : new String[]{"infernal_brute", "bone_colossus", "plague_mother", "frost_lich", "mirror_lich", "thunder_warden",
                "gale_sovereign", "undying_king", "fallen_seraph", "void_stalker", "crimson_matriarch", "zombie_warlord"}) {
            if (!ids.contains("boss/" + b)) {
                bad.add("boss " + b + " still on the old model");
            }
        }
        GeoData seraph = GeoData.get("boss/fallen_seraph");
        if (seraph == null || !seraph.bones.containsKey("wingL") || !seraph.bones.containsKey("wingR")) {
            bad.add("the seraph's clips move wingL/wingR: the model must have them");
        }
        for (String w : WAVE3) {
            if (!ids.contains(w)) {
                bad.add(w + " missing");
            }
        }
        for (ZType t : ZType.values()) {
            if (!ids.contains("zombie/" + t.id())) {
                bad.add("zombie " + t.id() + " still on the old model");
            }
        }
        r.check(ids.contains("boss/infernal_brute") && bad.isEmpty(),
                "the new models read: biped bones at the top, elbows, UVs on the texture (" + ids.size() + " models, " + cubes + " cubes) " + bad);
    }

    /** 0.18 player movement: every clip PlayerMotion asks for exists, strides loop, ids of mob clips did not move. */
    static void playerClips(ClanSelfTest.Run r) {
        List<String> missing = new ArrayList<>();
        List<String> seams = new ArrayList<>();
        float[] a = new float[3];
        float[] b = new float[3];
        for (String n : MobAnim.playerClips()) {
            MobAnim.Clip c = MobAnim.get(n);
            if (c == null) {
                missing.add(n);
                continue;
            }
            if (n.endsWith(".walk") || n.endsWith(".run") || n.endsWith(".idle") || n.endsWith(".combat")) {
                for (MobAnim.Track t : c.tracks) {
                    t.sample(0.0f, a);
                    t.sample(c.length / 20.0f, b);
                    if (Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]) > 0.01f) {
                        seams.add(n + ":" + t.bone);
                    }
                }
            }
        }
        r.check(missing.isEmpty() && seams.isEmpty(), "the player has a stance, stride and run for each weapon group, jumps, lands, flinches and dodges; loops close "
                + missing + seams);
        int lastMob = 0;
        int firstPlayer = Integer.MAX_VALUE;
        for (MobAnim.Clip c : MobAnim.all()) {
            if (c.name.startsWith("player.")) {
                firstPlayer = Math.min(firstPlayer, c.id);
            } else {
                lastMob = Math.max(lastMob, c.id);
            }
        }
        r.check(firstPlayer > lastMob && MobAnim.get("zombie.walker.claw") != null,
                "player clips are numbered after every mob clip, so mob clip ids match a 0.17 server (" + lastMob + " < " + firstPlayer + ")");
        r.check(CombatActive.POSE_DODGE == 60 && !ParryAnimRange.has(CombatActive.POSE_DODGE) && CombatActive.POSE_DODGE + 3 < CombatActive.POSE_EXEC
                && CombatActive.POSE_EXEC < 200 && MobAnim.get("player.execute") != null,
                "the dodge (60-63) and execution (64) poses are clear of spell, parry and weapon poses, and the execution clip ships");
    }

    /** Pose ids the client's other layers claim (kept here: those classes are client-only). */
    static final class ParryAnimRange {
        static boolean has(int pose) {
            return pose >= 40 && pose <= 54;
        }
    }

    // ------------------------------------------------------------------ lanes

    static ClanSelfTest.TP player(ClanSelfTest.Run r, String name, double x, double y, double z) {
        ClanSelfTest.TP tp = WeaponSelfTest.fighter(r, name, new BlockPos(x, y - 1, z), ItemStack.EMPTY);
        tp.makeVulnerable(1000.0f);
        tp.setPosition(x, y, z);
        r.w.spawnEntity(tp);
        HURT.put(tp, new ArrayList<>());
        return tp;
    }

    /** Puts the mob at the lane, facing +z, with the player 1.6 blocks in front. */
    static Lane lane(ClanSelfTest.Run r, String name, EntityLiving mob, BlockPos at) {
        mob.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0f, 0.0f);
        mob.rotationYawHead = 0.0f;
        mob.renderYawOffset = 0.0f;
        mob.setNoAI(true);
        r.w.spawnEntity(mob);
        ClanSelfTest.TP tp = player(r, "Anim" + name, at.getX() + 0.5, at.getY(), at.getZ() + 2.1);
        Lane l = new Lane(name, mob, tp);
        LANES.add(l);
        return l;
    }

    static EntityUAZombie zombie(WorldServer w, ZType t) {
        EntityUAZombie z = new EntityUAZombie(w);
        z.setup(t, 0, false, false);
        return z;
    }

    static Lane L(String name) {
        for (Lane l : LANES) {
            if (l.name.equals(name)) {
                return l;
            }
        }
        throw new IllegalStateException(name);
    }

    static void strike(Lane l, String clip) {
        l.ps = CombatActive.beginStrike(l.mob, l.tp, DamageSource.causeMobDamage(l.mob), 4.0f, clip == null ? null : MobAnim.get(clip));
    }

    static void start(ClanSelfTest.Run r) {
        staticChecks(r);
        WorldServer w = r.w;
        BlockPos p = new BlockPos(r.s.getX() + 300, 200, r.s.getZ() - 80);
        EliteSelfTest.floor(w, p, 34, 16);
        LANES.clear();
        HURT.clear();
        int x = -30;
        EntityUAZombie walker = zombie(w, ZType.WALKER);
        lane(r, "timing", walker, p.add(x, 0, 0));
        EntityBandit thug = new EntityBandit(w);
        thug.setup(EntityBandit.THUG);
        lane(r, "combo", thug, p.add(x += 6, 0, 0));
        lane(r, "parry", zombie(w, ZType.WALKER), p.add(x += 6, 0, 0));
        lane(r, "early", zombie(w, ZType.BRUTE), p.add(x += 6, 0, 0));
        lane(r, "red", zombie(w, ZType.BRUTE), p.add(x += 6, 0, 0));
        EntityBandit thug2 = new EntityBandit(w);
        thug2.setup(EntityBandit.THUG);
        lane(r, "comboparry", thug2, p.add(x += 6, 0, 0));
        lane(r, "cone", zombie(w, ZType.WALKER), p.add(x += 6, 0, 0));
        EntityFaction leg = new EntityFaction(w);
        leg.setup(EntityFaction.LEGIONARY, false);
        lane(r, "legion", leg, p.add(x += 6, 0, 0));
        lane(r, "legacy", new net.minecraft.entity.monster.EntityZombie(w), p.add(x += 6, 0, 0));
        EntityLSBoss col = BossSigil.create(w, "bone_colossus");
        col.markSummoned();
        col.onInitialSpawn(w.getDifficultyForLocation(p), null);
        col.tasks.taskEntries.clear();
        col.targetTasks.taskEntries.clear();
        lane(r, "colossus", col, p.add(x += 7, 0, 0));
        L("colossus").tp.setPosition(col.posX, col.posY, col.posZ + 3.0);
        lane(r, "runner", zombie(w, ZType.RUNNER), p.add(-30, 0, -10));
        lane(r, "bloater", zombie(w, ZType.BLOATER), p.add(-24, 0, -10));
        lane(r, "crawler", zombie(w, ZType.CRAWLER), p.add(-18, 0, -10));
        EntityFaction cult = new EntityFaction(w);
        cult.setup(EntityFaction.CULTIST, false);
        lane(r, "cultist", cult, p.add(-12, 0, -10));
        EntityFaction spider = new EntityFaction(w);
        spider.setup(EntityFaction.SPIDER, false);
        lane(r, "spider", spider, p.add(-6, 0, -10));
        EntityBandit chief = new EntityBandit(w);
        chief.setup(EntityBandit.CHIEF);
        lane(r, "chief", chief, p.add(0, 0, -10));

        strike(L("timing"), "zombie.walker.claw");
        strike(L("combo"), "human.thug.combo");
        strike(L("parry"), "zombie.walker.claw");
        strike(L("early"), "zombie.brute.smash");
        strike(L("red"), "zombie.brute.grab");
        strike(L("comboparry"), "human.thug.combo");
        strike(L("cone"), "zombie.walker.claw");
        strike(L("legion"), "human.legion.slash");
        strike(L("legacy"), null);
        strike(L("colossus"), "boss.colossus.cleave");
        strike(L("runner"), "zombie.runner.combo");
        strike(L("bloater"), "zombie.bloater.ram");
        strike(L("crawler"), "zombie.crawler.bite");
        strike(L("cultist"), "human.cultist.stab");
        strike(L("spider"), "spider.bite");
        strike(L("chief"), "human.chief.combo");
        // two bosses wind up: a spell (red) and a raised weapon (gold)
        BRED = boss(w, "infernal_brute", p.add(8, 0, -10));
        BGOLD = boss(w, "undying_king", p.add(16, 0, -10));
        BRED.move = 7;
        BRED.playAnim(4, 5);
        int movePicked = BRED.animMove();
        MobAnim.Clip shown = MobAnim.forState("infernal_brute", movePicked, 4);
        BRED.move = -1;
        r.check(movePicked == 7 && shown != null && shown.name.equals("boss.infernal_brute.m7.s4"),
                "a boss sends which move a pose belongs to, and the client picks that move's clip (" + movePicked + ", " + (shown == null ? "none" : shown.name) + ")");
        BRED.playAnim(3, 12);
        BGOLD.playAnim(1, 12);
        r.check(BRED.animMove() == -1, "a pose outside any move shows the boss's own plain clip");
        boolean synced = true;
        for (Lane l : LANES) {
            if (l.ps == null || l.ps.legacy != l.name.equals("legacy")) {
                synced = false;
            } else if (!l.ps.legacy) {
                int word = l.mob.getDataManager().get(((MobAnim.Animated) l.mob).clipKey());
                synced &= MobAnim.byId(word & 0xFFFF) == MobAnim.playing(l.mob) && MobAnim.playing(l.mob) != null;
            }
        }
        r.check(synced, "a mob that strikes plays its clip, synced to clients by id; one without a clip keeps the plain timed swing");
        t0 = w.getTotalWorldTime();
        r.say("§7[selftest] attack animations: " + LANES.size() + " mobs swing at " + LANES.size() + " test players...");
    }

    /** Runs at tick k after the strikes began. */
    static void at(ClanSelfTest.Run r, int k) {
        switch (k) {
            case 2:
                L("early").press();
                break;
            case 5:
                L("comboparry").press();
                break;
            case 7:
                L("parry").press();
                break;
            case 8: {
                // after the glint the walker is committed: step to its side
                Lane c = L("cone");
                c.tp.setPosition(c.mob.posX + 2.2, c.tp.posY, c.mob.posZ + 0.3);
                break;
            }
            case 9:
                L("early").release();
                L("colossus").press();
                r.check(BRED.redNow() && !BGOLD.redNow(), "a boss's spell wind-up flashes red 6 ticks before it ends (no parry); a raised weapon stays gold");
                break;
            case 12: {
                L("red").press();
                Lane cp = L("comboparry");
                cp.release();
                r.check(cp.hurt().isEmpty() && MobAnim.playing(cp.mob) == MobAnim.get("human.thug.combo") && cp.ps.next == 1,
                        "parrying the first blow of a combo does not stop it (hurt " + cp.hurt() + ", playing " + name(MobAnim.playing(cp.mob)) + ")");
                break;
            }
            case 3:
                r.check(!BRED.redNow() && !BGOLD.redNow(), "a boss's blows are not red before its wind-up flashes");
                break;
            case 13:
                L("bloater").press();
                break;
            case 14:
                L("comboparry").press();
                break;
            default:
        }
    }

    static EntityLSBoss BRED, BGOLD;
    /** boss:move=state.state.,move=...; written by the clip maker from the boss sources. */
    static final String MOVE_STATES = "infernal_brute:0=1.4.,1=1.4.,2=6.7.,3=3.4.,4=10.,5=3.4.,6=1.2.8.,7=3.4.,8=4.9.10.;bone_colossus:0=1.4.,1=1.4.,2=1.2.,3=2.10.,4=4.9.,5=4.6.7.,6=4.10.,7=4.9.10.;plague_mother:0=3.7.,1=3.4.,2=1.2.8.,3=4.10.,4=4.9.,5=3.4.,6=10.,7=4.9.10.;frost_lich:0=3.7.8.,1=4.10.,2=3.4.,3=3.4.,4=10.,5=1.2.,6=3.4.,7=3.,8=4.9.,9=4.9.10.;mirror_lich:0=3.4.,1=3.4.,2=3.4.,3=3.4.,4=3.4.,5=4.9.;thunder_warden:0=1.4.,1=3.,2=3.7.,3=3.10.,4=1.7.,5=6.7.,6=3.4.,7=10.,8=4.9.10.;gale_sovereign:0=1.7.,1=10.,2=10.,3=3.4.,4=4.6.9.,5=1.2.,6=4.10.,7=3.;undying_king:0=1.2.4.8.10.,1=6.7.,2=10.,3=1.4.,4=3.4.,5=1.2.3.,6=3.4.,7=10.,8=10.,9=3.4.,10=4.9.,11=4.9.10.;fallen_seraph:0=10.,1=3.,2=3.10.,3=4.9.,4=10.,5=1.4.,6=4.10.,7=3.4.;void_stalker:0=1.2.3.,1=1.2.6.7.8.,2=6.7.,3=4.10.,4=3.4.,5=3.8.,6=10.,7=4.9.10.,8=1.2.;crimson_matriarch:0=1.7.,1=3.,2=10.,3=10.,4=1.2.9.,5=1.2.8.,6=4.9.,7=10.";

    static EntityLSBoss boss(WorldServer w, String id, BlockPos at) {
        EntityLSBoss b = BossSigil.create(w, id);
        b.markSummoned();
        b.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0f, 0.0f);
        b.onInitialSpawn(w.getDifficultyForLocation(at), null);
        w.spawnEntity(b);
        b.tasks.taskEntries.clear();
        b.targetTasks.taskEntries.clear();
        return b;
    }

    static String name(MobAnim.Clip c) {
        return c == null ? "none" : c.name;
    }

    static void end(ClanSelfTest.Run r) {
        Lane t = L("timing");
        r.check(t.hurt().equals(Arrays.asList(13L)), "a walker's claw lands on its hit mark, tick 13 (hurt at " + t.hurt() + ")");
        Lane c = L("combo");
        r.check(c.hurt().equals(Arrays.asList(11L, 20L)) && c.ps.landed == 2, "both blows of the thug combo land, ticks 11 and 20 (hurt at " + c.hurt() + ")");
        Lane p = L("parry");
        r.check(p.hurt().isEmpty() && p.tp.lastStatus.contains("PARRY") && p.ps.landed == 0,
                "a parry on the glint stops the blow (" + p.hurt() + ", \"" + p.tp.lastStatus + "\")");
        r.check(MobAnim.get("biped.stagger") != null && p.ps.end >= MobAnim.get("biped.stagger").length,
                "a parried mob reels back and is held out of the fight (busy for " + p.ps.end + " ticks)");
        Lane e = L("early");
        r.check(e.hurt().equals(Arrays.asList(20L)), "parrying at the start of the brute's held smash is too early (hurt at " + e.hurt() + ")");
        Lane red = L("red");
        r.check(red.hurt().equals(Arrays.asList(18L)) && red.tp.lastStatus.contains("Unblockable"),
                "the brute's red grab cannot be parried (hurt at " + red.hurt() + ", \"" + red.tp.lastStatus + "\")");
        Lane cp = L("comboparry");
        r.check(cp.hurt().isEmpty() && cp.ps.landed == 0, "parrying each blow of the combo stops both (hurt at " + cp.hurt() + ")");
        r.check(cp.ps.end > MobAnim.get("human.thug.combo").length, "the last parry of a combo staggers the bandit (busy " + cp.ps.end + " ticks)");
        Lane cone = L("cone");
        r.check(cone.hurt().isEmpty() && cone.ps.missed == 1, "stepping aside after the glint makes the blow miss (hurt " + cone.hurt() + ", missed " + cone.ps.missed + ")");
        Lane leg = L("legion");
        r.check(leg.hurt().equals(Arrays.asList(13L)), "a legionary's cut lands on tick 13 (hurt at " + leg.hurt() + ")");
        Lane lg = L("legacy");
        r.check(lg.hurt().equals(Arrays.asList(10L)) && lg.ps.legacy, "a mob without a clip still swings on a timer, tick 10 (hurt at " + lg.hurt() + ")");
        Lane run = L("runner");
        r.check(run.hurt().equals(Arrays.asList(9L, 17L)), "a runner's two claws land on ticks 9 and 17 (hurt at " + run.hurt() + ")");
        Lane blo = L("bloater");
        r.check(blo.hurt().isEmpty() && blo.tp.lastStatus.contains("PARRY"), "the bloater's held ram is parried on its glint (hurt " + blo.hurt() + ")");
        Lane cr = L("crawler");
        r.check(cr.hurt().equals(Arrays.asList(9L)), "a crawler's bite lands on tick 9 (hurt at " + cr.hurt() + ")");
        Lane cu = L("cultist");
        r.check(cu.hurt().equals(Arrays.asList(9L, 17L)), "a cultist's two thrusts land on ticks 9 and 17 (hurt at " + cu.hurt() + ")");
        Lane sp = L("spider");
        r.check(sp.hurt().equals(Arrays.asList(9L)), "a spider's bite lands on tick 9 (hurt at " + sp.hurt() + ")");
        Lane ch = L("chief");
        r.check(ch.hurt().equals(Arrays.asList(9L, 17L, 26L)), "the bandit chief's three blows land on ticks 9, 17 and 26 (hurt at " + ch.hurt() + ")");
        Lane col = L("colossus");
        EntityLSBoss b = (EntityLSBoss) col.mob;
        r.check(col.hurt().isEmpty() && col.tp.lastStatus.contains("PARRY"), "the Colossus cleave is parried on its glint (hurt " + col.hurt() + ", \"" + col.tp.lastStatus + "\")");
        // its slam is red: a parry does nothing against the boss's area strike
        MobAnim.play(b, "boss.colossus.slam");
        ClanSelfTest.TP q = player(r, "AnimSlam", b.posX, b.posY, b.posZ + 2.0);
        Power.setFocus(q, 100.0f);
        CombatActive.setParryHeld(q, true);
        float hp = q.getHealth();
        boolean[] got = {false};
        CombatActive.runRawHit(MobAnim.redNow(b), () -> got[0] = q.attackEntityFrom(DamageSource.causeMobDamage(b), 5.0f));
        r.check(MobAnim.redNow(b) && got[0] && q.getHealth() < hp, "the Colossus slam is red: a parry does not stop it (" + hp + " -> " + q.getHealth() + ")");
        MobAnim.stop(b);
        int word = b.getDataManager().get(b.clipKey());
        r.check((word & 0xFFFF) == 0 && MobAnim.playing(b) == null, "stopping a clip clears it");
        for (Lane l : LANES) {
            if (l.mob instanceof EntityLiving) {
                EliteSelfTest.kill((EntityLiving) l.mob);
            }
            l.tp.setDead();
        }
        q.setDead();
        EliteSelfTest.kill(BRED);
        EliteSelfTest.kill(BGOLD);
        LANES.clear();
        HURT.clear();
    }
}
