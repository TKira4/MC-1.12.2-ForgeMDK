package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Keyframe attack animations for mobs and bosses, read from Bedrock/Blockbench animation files in
 * assets/undyingarcana/animations. The same files drive the server (when a blow lands, when the glint shows)
 * and the client (the pose), so what you see always matches when you get hit.
 *
 * <p>Clip format: Bedrock animation JSON. Rotations are degrees, positions are pixels; Java angles are
 * (-x, -y, z) like Blockbench's Java export, and a "root" bone moves the whole body (forward is -z).
 * Rotations are absolute, not added to the model's pose; arm angles are relative to the torso. The
 * "timeline" holds the blows: "hit", "hit:0.7" (damage multiplier) or "hit_red" (cannot be parried).
 * "ua_unparryable": true makes every blow red. The glint shows {@link #GLINT_LEAD} ticks before each blow.</p>
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class MobAnim {
    /** Ticks between the glint and the blow: one tick less than the parry window, so parrying on the glint lands. */
    public static final int GLINT_LEAD = 6;
    /** Fx element of the parryable glint (gold) and of the "dodge it" flash (blood red). */
    public static final int GLINT_EL = 12;
    public static final int RED_EL = 9;
    /** PlayerMotion's weapon groups (one per WeaponKit archetype, in its order) and dodge directions: its clips are
     *  player.<group>.<state> and player.dodge.<d>. */
    static final String[] PLAYER_GROUPS = {"blade", "iai", "fencer", "dual", "heavy", "crusher", "reach", "lance", "chain",
            "fist", "thrown", "caster", "bow", "gun"};
    static final String[] PLAYER_DODGES = {"f", "b", "l", "r"};

    /** Every clip PlayerMotion can ask for. */
    static java.util.List<String> playerClips() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String g : PLAYER_GROUPS) {
            for (String s : new String[]{"idle", "combat", "walk", "run"}) {
                out.add("player." + g + "." + s);
            }
        }
        for (String s : new String[]{"jump", "fall", "land", "land_heavy", "hurt", "execute"}) {
            out.add("player." + s);
        }
        for (String d : PLAYER_DODGES) {
            out.add("player.dodge." + d);
        }
        return out;
    }

    static final String[] FILES = {"biped", "zombie", "human", "beast", "boss_colossus", "boss", "boss_style", "player"};

    private static final Map<String, Clip> BY_NAME = new HashMap<>();
    private static Clip[] byId = new Clip[0];
    static String loadError;
    private static final Map<Integer, Active> ACTIVE = new HashMap<>();

    /** An entity that can play clips: it registers this VARINT key in entityInit. */
    public interface Animated {
        DataParameter<Integer> clipKey();
    }

    private MobAnim() {
    }

    // ------------------------------------------------------------------ registry

    static {
        load();
    }

    static synchronized void load() {
        BY_NAME.clear();
        // ids follow the names, client-only player clips last so the synced mob clip ids stay what 0.17 had
        TreeMap<String, JsonObject> all = new TreeMap<>((a, b) -> {
            boolean pa = a.startsWith("player.");
            boolean pb = b.startsWith("player.");
            return pa != pb ? (pa ? 1 : -1) : a.compareTo(b);
        });
        StringBuilder err = new StringBuilder();
        for (String f : FILES) {
            String path = "/assets/undyingarcana/animations/" + f + ".json";
            try (InputStream in = MobAnim.class.getResourceAsStream(path)) {
                if (in == null) {
                    err.append(path).append(" missing; ");
                    continue;
                }
                JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Map.Entry<String, JsonElement> a : root.getAsJsonObject("animations").entrySet()) {
                    String name = a.getKey().startsWith("animation.") ? a.getKey().substring(10) : a.getKey();
                    all.put(name, a.getValue().getAsJsonObject());
                }
            } catch (Exception ex) {
                err.append(path).append(": ").append(ex).append("; ");
            }
        }
        List<Clip> list = new ArrayList<>();
        for (Map.Entry<String, JsonObject> e : all.entrySet()) {
            try {
                Clip c = parse(e.getKey(), list.size() + 1, e.getValue());
                list.add(c);
                BY_NAME.put(c.name, c);
            } catch (Exception ex) {
                err.append(e.getKey()).append(": ").append(ex).append("; ");
            }
        }
        byId = new Clip[list.size() + 1];
        for (Clip c : list) {
            byId[c.id] = c;
        }
        loadError = err.length() == 0 ? null : err.toString();
        if (loadError != null) {
            System.err.println("[UndyingArcana] animation load problems: " + loadError);
        }
    }

    public static Clip get(String name) {
        return BY_NAME.get(name);
    }

    static Clip byId(int id) {
        return id > 0 && id < byId.length ? byId[id] : null;
    }

    static int count() {
        return BY_NAME.size();
    }

    static Iterable<Clip> all() {
        return BY_NAME.values();
    }

    private static int ticks(String sec) {
        return Math.round(Float.parseFloat(sec.trim()) * 20.0f);
    }

    private static Clip parse(String name, int id, JsonObject o) {
        int len = Math.max(1, Math.round(o.get("animation_length").getAsFloat() * 20.0f));
        boolean allRed = o.has("ua_unparryable") && o.get("ua_unparryable").getAsBoolean();
        TreeMap<Integer, String> marks = new TreeMap<>();
        if (o.has("timeline")) {
            for (Map.Entry<String, JsonElement> m : o.getAsJsonObject("timeline").entrySet()) {
                JsonElement v = m.getValue();
                if (v.isJsonArray()) {
                    for (JsonElement x : v.getAsJsonArray()) {
                        marks.put(ticks(m.getKey()), x.getAsString());
                    }
                } else {
                    marks.put(ticks(m.getKey()), v.getAsString());
                }
            }
        }
        List<int[]> hits = new ArrayList<>();
        List<Float> mult = new ArrayList<>();
        for (Map.Entry<Integer, String> m : marks.entrySet()) {
            String s = m.getValue().trim();
            if (!s.startsWith("hit")) {
                continue;
            }
            boolean red = allRed || s.startsWith("hit_red");
            int colon = s.indexOf(':');
            hits.add(new int[]{m.getKey(), red ? 1 : 0});
            mult.add(colon > 0 ? Float.parseFloat(s.substring(colon + 1)) : 1.0f);
        }
        List<Track> tracks = new ArrayList<>();
        if (o.has("bones")) {
            for (Map.Entry<String, JsonElement> b : o.getAsJsonObject("bones").entrySet()) {
                JsonObject bo = b.getValue().getAsJsonObject();
                if (bo.has("rotation")) {
                    tracks.add(Track.parse(b.getKey(), false, bo.get("rotation")));
                }
                if (bo.has("position")) {
                    tracks.add(Track.parse(b.getKey(), true, bo.get("position")));
                }
            }
        }
        int blendIn = o.has("ua_blend_in") ? Math.max(0, Math.round(o.get("ua_blend_in").getAsFloat() * 20.0f)) : 2;
        return new Clip(name, id, len, hits, mult, tracks, blendIn);
    }

    public static final class Clip {
        public final String name;
        public final int id;
        /** Length in ticks. */
        public final int length;
        /** Ticks (from the start) of each blow, and whether it is red. */
        public final int[] hits;
        public final boolean[] red;
        public final float[] mult;
        public final int blendIn;
        final Track[] tracks;
        final boolean hasBody;
        final boolean hasRoot;

        Clip(String name, int id, int length, List<int[]> hits, List<Float> mult, List<Track> tracks, int blendIn) {
            this.name = name;
            this.id = id;
            this.length = length;
            this.hits = new int[hits.size()];
            this.red = new boolean[hits.size()];
            this.mult = new float[hits.size()];
            for (int i = 0; i < hits.size(); ++i) {
                this.hits[i] = hits.get(i)[0];
                this.red[i] = hits.get(i)[1] != 0;
                this.mult[i] = mult.get(i);
            }
            this.tracks = tracks.toArray(new Track[0]);
            boolean body = false;
            boolean root = false;
            for (Track t : this.tracks) {
                body |= t.bone.equals("body");
                root |= t.bone.equals("root");
            }
            this.hasBody = body;
            this.hasRoot = root;
            this.blendIn = blendIn;
        }

        public boolean anyRed() {
            for (boolean r : this.red) {
                if (r) {
                    return true;
                }
            }
            return false;
        }

        /** The glint tick of blow i. */
        public int glint(int i) {
            return Math.max(0, this.hits[i] - GLINT_LEAD);
        }

        public int lastHit() {
            return this.hits.length == 0 ? 0 : this.hits[this.hits.length - 1];
        }

        Track track(String bone, boolean pos) {
            for (Track t : this.tracks) {
                if (t.pos == pos && t.bone.equals(bone)) {
                    return t;
                }
            }
            return null;
        }
    }

    /** One bone channel: keyframes in seconds, values in degrees or pixels. */
    static final class Track {
        final String bone;
        final boolean pos;
        final float[] time;
        final float[][] val;
        final boolean[] smooth;

        private Track(String bone, boolean pos, float[] time, float[][] val, boolean[] smooth) {
            this.bone = bone;
            this.pos = pos;
            this.time = time;
            this.val = val;
            this.smooth = smooth;
        }

        static Track parse(String bone, boolean pos, JsonElement e) {
            if (e.isJsonArray()) {
                return new Track(bone, pos, new float[]{0.0f}, new float[][]{vec(e)}, new boolean[]{false});
            }
            TreeMap<Float, JsonElement> keys = new TreeMap<>();
            for (Map.Entry<String, JsonElement> k : e.getAsJsonObject().entrySet()) {
                keys.put(Float.parseFloat(k.getKey().trim()), k.getValue());
            }
            int n = keys.size();
            float[] t = new float[n];
            float[][] v = new float[n][];
            boolean[] s = new boolean[n];
            int i = 0;
            for (Map.Entry<Float, JsonElement> k : keys.entrySet()) {
                t[i] = k.getKey();
                JsonElement kv = k.getValue();
                if (kv.isJsonObject()) {
                    JsonObject ko = kv.getAsJsonObject();
                    v[i] = vec(ko.has("post") ? ko.get("post") : (ko.has("vector") ? ko.get("vector") : ko.get("pre")));
                    s[i] = ko.has("lerp_mode") && "catmullrom".equals(ko.get("lerp_mode").getAsString());
                } else {
                    v[i] = vec(kv);
                }
                ++i;
            }
            return new Track(bone, pos, t, v, s);
        }

        private static float[] vec(JsonElement e) {
            JsonArray a = e.getAsJsonArray();
            return new float[]{num(a.get(0)), num(a.get(1)), num(a.get(2))};
        }

        private static float num(JsonElement e) {
            return e.getAsJsonPrimitive().isNumber() ? e.getAsFloat() : Float.parseFloat(e.getAsString().trim());
        }

        /** Samples at time sec into out (x, y, z). */
        void sample(float sec, float[] out) {
            int n = this.time.length;
            if (n == 1 || sec <= this.time[0]) {
                System.arraycopy(this.val[0], 0, out, 0, 3);
                return;
            }
            if (sec >= this.time[n - 1]) {
                System.arraycopy(this.val[n - 1], 0, out, 0, 3);
                return;
            }
            int i = 0;
            while (i < n - 2 && sec >= this.time[i + 1]) {
                ++i;
            }
            float f = (sec - this.time[i]) / Math.max(1.0E-4f, this.time[i + 1] - this.time[i]);
            float[] p1 = this.val[i];
            float[] p2 = this.val[i + 1];
            if (this.smooth[i] || this.smooth[i + 1]) {
                float[] p0 = this.val[Math.max(0, i - 1)];
                float[] p3 = this.val[Math.min(n - 1, i + 2)];
                for (int c = 0; c < 3; ++c) {
                    out[c] = catmull(p0[c], p1[c], p2[c], p3[c], f);
                }
            } else {
                for (int c = 0; c < 3; ++c) {
                    out[c] = p1[c] + (p2[c] - p1[c]) * f;
                }
            }
        }

        private static float catmull(float p0, float p1, float p2, float p3, float t) {
            float t2 = t * t;
            float t3 = t2 * t;
            return 0.5f * (2.0f * p1 + (-p0 + p2) * t + (2.0f * p0 - 5.0f * p1 + 4.0f * p2 - p3) * t2 + (-p0 + 3.0f * p1 - 3.0f * p2 + p3) * t3);
        }
    }

    // ------------------------------------------------------------------ which blow a mob throws

    /** Picks the melee clip a mob opens with against a target at distance dist, or null for the plain timed swing. */
    /** How each boss moves through its move states (see ModelLSBoss): "heavy", "caster", "blade" or "agile". */
    static String styleOf(String bossId) {
        switch (bossId) {
            case "infernal_brute":
            case "bone_colossus":
            case "plague_mother":
                return "heavy";
            case "frost_lich":
            case "mirror_lich":
            case "thunder_warden":
            case "gale_sovereign":
                return "caster";
            case "void_stalker":
            case "crimson_matriarch":
                return "agile";
            default:
                return "blade";
        }
    }

    /**
     * The clip a boss plays for a move state (1-10, not 5), stretched over the state's time: the move's own
     * ("boss.<id>.m<move>.s<state>"), else the boss's own for that state (its plain melee swing uses 1 and 2),
     * else its style's; null = the old pose.
     */
    static Clip forState(String bossId, int move, int state) {
        Clip c = move >= 0 ? get("boss." + bossId + ".m" + move + ".s" + state) : null;
        if (c == null) {
            c = get("boss." + bossId + ".s" + state);
        }
        return c != null ? c : get("boss." + styleOf(bossId) + ".s" + state);
    }

    static Clip attackFor(EntityLivingBase mob, double dist, java.util.Random r) {
        String n = null;
        if (mob instanceof EntityUAZombie) {
            switch (((EntityUAZombie) mob).type()) {
                case WALKER:
                    n = r.nextInt(3) == 0 ? "zombie.walker.overhead" : "zombie.walker.claw";
                    break;
                case BRUTE: {
                    int k = r.nextInt(100);
                    n = k < 25 && dist < 3.0 ? "zombie.brute.grab" : (k < 60 ? "zombie.brute.smash" : "zombie.brute.sweep");
                    break;
                }
                case RUNNER:
                    n = dist > 2.4 && r.nextInt(5) < 2 ? "zombie.runner.pounce" : "zombie.runner.combo";
                    break;
                case CRAWLER:
                    n = "zombie.crawler.bite";
                    break;
                case SCREAMER:
                    n = "zombie.screamer.shove";
                    break;
                case SPITTER:
                    n = "zombie.spitter.claw";
                    break;
                case BLOATER:
                    n = "zombie.bloater.ram";
                    break;
                case ARMORED:
                    n = r.nextInt(3) == 0 ? "zombie.armored.bash" : "zombie.armored.chop";
                    break;
                case NECROMANCER:
                    n = "zombie.necro.swat";
                    break;
                default:
                    n = "zombie.swipe";
            }
        } else if (mob instanceof EntityFaction) {
            switch (((EntityFaction) mob).kind()) {
                case EntityFaction.LEGIONARY:
                    n = r.nextInt(3) == 0 ? "human.legion.bash" : "human.legion.slash";
                    break;
                case EntityFaction.CULTIST:
                    n = "human.cultist.stab";
                    break;
                case EntityFaction.PRIEST:
                case EntityFaction.MAGE:
                    n = "human.staff.smash";
                    break;
                case EntityFaction.BONE_ARCHER:
                    n = "human.kick";
                    break;
                case EntityFaction.BEARER:
                    n = r.nextInt(2) == 0 ? "human.bearer.sweep" : "human.slash";
                    break;
                case EntityFaction.BOAR:
                    n = "boar.gore";
                    break;
                case EntityFaction.SPIDER:
                    n = dist > 2.5 && r.nextInt(2) == 0 ? "spider.pounce" : "spider.bite";
                    break;
                case EntityFaction.BURROWER:
                    n = "burrower.lunge";
                    break;
                default:
                    n = "human.slash";
            }
        } else if (mob instanceof EntityBandit) {
            switch (((EntityBandit) mob).type()) {
                case EntityBandit.THUG:
                    n = "human.thug.combo";
                    break;
                case EntityBandit.ARCHER:
                    n = "human.kick";
                    break;
                case EntityBandit.BRUTE:
                    n = "human.bandit.cleave";
                    break;
                case EntityBandit.CHIEF:
                    n = r.nextInt(2) == 0 ? "human.chief.combo" : "human.slash";
                    break;
                default:
                    n = "human.slash";
            }
        } else if (mob instanceof EntityBoneColossus) {
            n = "boss.colossus.cleave";
        } else if (mob instanceof EntityZombieWarlord) {
            n = r.nextInt(3) == 0 ? "boss.warlord.cleave" : "boss.warlord.combo";
        }
        return n == null ? null : get(n);
    }

    // ------------------------------------------------------------------ playing (server)

    private static final class Active {
        final EntityLivingBase e;
        final Clip clip;
        final long start;

        Active(EntityLivingBase e, Clip clip, long start) {
            this.e = e;
            this.clip = clip;
            this.start = start;
        }
    }

    /** Plays a clip on a mob (server side); false if the mob cannot animate or the clip does not exist. */
    public static boolean play(EntityLivingBase e, String name) {
        return play(e, get(name));
    }

    public static boolean play(EntityLivingBase e, Clip c) {
        if (c == null || e.world.isRemote || !(e instanceof Animated)) {
            return false;
        }
        DataParameter<Integer> key = ((Animated) e).clipKey();
        int seq = (e.getDataManager().get(key) >>> 16) + 1 & 0x7FFF;
        e.getDataManager().set(key, seq << 16 | c.id);
        ACTIVE.put(e.getEntityId(), new Active(e, c, e.world.getTotalWorldTime()));
        return true;
    }

    /** Stops the mob's clip (the client blends back to its normal pose). */
    public static void stop(EntityLivingBase e) {
        if (e.world.isRemote || !(e instanceof Animated)) {
            return;
        }
        DataParameter<Integer> key = ((Animated) e).clipKey();
        int seq = (e.getDataManager().get(key) >>> 16) + 1 & 0x7FFF;
        e.getDataManager().set(key, seq << 16);
        ACTIVE.remove(e.getEntityId());
    }

    /** The clip the mob is playing on the server, or null. */
    public static Clip playing(Entity e) {
        Active a = ACTIVE.get(e.getEntityId());
        return a != null && a.e == e && e.world.getTotalWorldTime() - a.start <= a.clip.length ? a.clip : null;
    }

    /** Ticks since the server clip started, or -1. */
    public static int elapsed(Entity e) {
        Active a = ACTIVE.get(e.getEntityId());
        return a != null && a.e == e ? (int) (e.world.getTotalWorldTime() - a.start) : -1;
    }

    /** True while the mob plays a clip whose blows cannot be parried (bosses' area attacks read this). */
    public static boolean redNow(Entity e) {
        Clip c = playing(e);
        return c != null && c.anyRed();
    }

    /** Where the glint shows: in front of the mob at chest height. */
    static Vec3d glintPos(EntityLivingBase e) {
        double yaw = Math.toRadians(e.renderYawOffset);
        double f = e.width * 0.6 + 0.2;
        return new Vec3d(e.posX - Math.sin(yaw) * f, e.posY + e.height * 0.72, e.posZ + Math.cos(yaw) * f);
    }

    /** The warning before a blow: gold = parry it, red = get out of the way. */
    static void glint(EntityLivingBase e, boolean red, boolean big) {
        Vec3d p = glintPos(e);
        Fx.at(e.world, Fx.v(23, 1), red ? RED_EL : GLINT_EL, p.x, p.y, p.z, (big ? 1.25 : 0.8) * (red ? 1.3 : 1.0));
        if (red) {
            Fx.sound(e.world, p.x, p.y, p.z, "minecraft:block.anvil.place", 0.55f, 0.5f);
            Fx.sound(e.world, p.x, p.y, p.z, "minecraft:entity.elder_guardian.curse", 0.18f, 1.9f);
        } else {
            Fx.sound(e.world, p.x, p.y, p.z, "minecraft:block.note.bell", 0.6f, big ? 1.5f : 1.9f);
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent ev) {
        World w = ev.world;
        if (ev.phase != TickEvent.Phase.END || w.isRemote || ACTIVE.isEmpty()) {
            return;
        }
        long now = w.getTotalWorldTime();
        Iterator<Active> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            Active a = it.next();
            if (a.e.world != w) {
                if (a.e.isDead) {
                    it.remove();
                }
                continue;
            }
            int t = (int) (now - a.start);
            if (a.e.isDead || t > a.clip.length) {
                it.remove();
                continue;
            }
            for (int i = 0; i < a.clip.hits.length; ++i) {
                if (a.clip.glint(i) == t) {
                    glint(a.e, a.clip.red[i], a.e instanceof EntityLSBoss);
                }
            }
        }
    }
}
