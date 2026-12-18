package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;

/**
 * Weapon animations: keyframe clips per archetype (combo steps, finisher, throw, cast, fire),
 * plus a holding pose. Clips live in assets/undyingarcana/anim/weapons.json: 14 body channels
 * (same layout as MartialAnim) and 6 first-person item channels (tx, ty, tz, rx, ry, rz in degrees).
 */
@SideOnly(Side.CLIENT)
public class WeaponAnim {
    static final int N = 20;
    private static final Map<String, Clip> CLIPS = new HashMap<>();
    private static final Map<String, float[]> HOLD = new HashMap<>();
    private static final Map<Integer, St> STATE = new HashMap<>();
    private static final Set<Integer> PUSHED = new HashSet<>();
    private static boolean loaded;
    private static World lastWorld;
    private static float prevStrength = 1.0f;
    /** Fraction of a finisher clip where the blow lands: the clip holds there during hit-stop. */
    static final float IMPACT = 0.4f;
    private static Boolean betterCombat;

    static final class Clip {
        final float[] t;
        final float[][] k;
        final int[] e;
        final float[][] root;
        final float[][] joints;
        final float[][] trails;
        final float spin;
        final boolean legs;

        Clip(float[] t, float[][] k, int[] e, float[][] root, float[][] joints, float[][] trails, float spin, boolean legs) {
            this.t = t;
            this.k = k;
            this.e = e;
            this.root = root;
            this.joints = joints;
            this.trails = trails;
            this.spin = spin;
            this.legs = legs;
        }

        float[] jointsAt(float x) {
            if (this.joints == null || this.joints.length != this.t.length) {
                return null;
            }
            x = Math.max(0.0f, Math.min(1.0f, x));
            for (int i = 1; i < this.t.length; ++i) {
                if (x > this.t[i]) {
                    continue;
                }
                float u = (x - this.t[i - 1]) / Math.max(1.0E-4f, this.t[i] - this.t[i - 1]);
                int kind = this.e != null && i - 1 < this.e.length ? this.e[i - 1] : 0;
                u = ease(u, kind);
                float[] o = new float[6];
                for (int j = 0; j < 6; ++j) {
                    o[j] = this.joints[i - 1][j] + (this.joints[i][j] - this.joints[i - 1][j]) * u;
                }
                return o;
            }
            return this.joints[this.joints.length - 1].clone();
        }

        private static float ease(float u, int kind) {
            switch (kind) {
                case 1: // ease_in: coiled anticipation
                    return u * u * u;
                case 2: { // whip_out: explosive quartic snap
                    float inv = 1.0f - u;
                    return 1.0f - inv * inv * inv * inv;
                }
                case 3: { // overshoot: weight & momentum carry-through
                    float m = u - 1.0f;
                    return 1.0f + 2.4f * m * m * m + 1.4f * m * m;
                }
                default:
                    return u * u * (3.0f - 2.0f * u);
            }
        }

        float[] at(float x) {
            x = Math.max(0.0f, Math.min(1.0f, x));
            for (int i = 1; i < this.t.length; ++i) {
                if (x > this.t[i]) {
                    continue;
                }
                float u = (x - this.t[i - 1]) / Math.max(1.0E-4f, this.t[i] - this.t[i - 1]);
                int kind = this.e != null && i - 1 < this.e.length ? this.e[i - 1] : 0;
                u = ease(u, kind);
                float[] o = new float[N];
                for (int j = 0; j < N; ++j) {
                    o[j] = this.k[i - 1][j] + (this.k[i][j] - this.k[i - 1][j]) * u;
                }
                return o;
            }
            return this.k[this.k.length - 1].clone();
        }

        float[] rootAt(float x) {
            if (this.root == null || this.root.length != this.t.length) {
                return null;
            }
            x = Math.max(0.0f, Math.min(1.0f, x));
            for (int i = 1; i < this.t.length; ++i) {
                if (x > this.t[i]) {
                    continue;
                }
                float u = (x - this.t[i - 1]) / Math.max(1.0E-4f, this.t[i] - this.t[i - 1]);
                int kind = this.e != null && i - 1 < this.e.length ? this.e[i - 1] : 0;
                u = ease(u, kind);
                float[] o = new float[4];
                for (int j = 0; j < 4; ++j) {
                    o[j] = this.root[i - 1][j] + (this.root[i][j] - this.root[i - 1][j]) * u;
                }
                return o;
            }
            return this.root[this.root.length - 1].clone();
        }

        float spinAt(float x) {
            if (this.spin == 0.0f) {
                return 0.0f;
            }
            x = Math.max(0.0f, Math.min(1.0f, (x - 0.08f) / 0.72f));
            return this.spin * ease(x, 2);
        }
    }

    static final class St {
        WeakReference<Entity> owner;
        int pose = -1;
        float start;
        float dur;
        int step;
        int lastSwing = -1000;
        /** Hit-stop ticks: the clip freezes at its impact point this long. */
        float hs;
        /** True for charge-hold clips that ramp in quickly and hold the end pose until released. */
        boolean hold;
        /** Smooth cross-fade & return-to-rest blending buffers (prevents snapping between skills). */
        float[] prevPose;
        float fadeInDur = 2.6f;
        float[] lastPose = new float[N];
        boolean hasLast;
        float outStart = -1000.0f;
        float outDur = 4.0f;
        float[] outPose;
        float[] prevJoints;
        float[] lastJoints = new float[6];
        boolean hasLastJoints;
        float[] outJoints;
        int trailMask;
        float nextGhostAt = 0.14f;
        float lastCt;
    }

    /** Clip time 0..1 for a state, holding at the impact point for the hit-stop. */
    static float time(St s, float age) {
        float el = age - s.start;
        if (s.hold) {
            if (el >= s.dur) {
                return 1.0f;
            }
            float ramp = Math.min(8.0f, Math.max(2.0f, s.dur * 0.45f));
            return Math.min(0.999f, Math.max(0.0f, el / ramp));
        }
        float imp = s.dur * IMPACT;
        if (s.hs > 0.0f && el > imp) {
            el = Math.max(imp, el - s.hs);
        }
        return el / s.dur;
    }

    /** Hit-stop length of a landed finisher: heavy weapons hang longer, light ones barely. */
    static int stopTicks(int arch) {
        switch (arch) {
            case WeaponKit.HEAVY:
            case WeaponKit.CRUSHER:
            case WeaponKit.LANCE:
                return 4;
            case WeaponKit.FENCER:
            case WeaponKit.DUAL:
            case WeaponKit.THROWN:
                return 2;
            case WeaponKit.CASTER:
            case WeaponKit.BOW:
            case WeaponKit.GUN:
                return 0;
            default:
                return 3;
        }
    }

    // ------------------------------------------------------------------ data

    static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (Reader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation("undyingarcana", "anim/weapons.json")).getInputStream(), StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(r).getAsJsonObject();
            for (JsonElement ce : root.getAsJsonArray("clips")) {
                JsonObject c = ce.getAsJsonObject();
                JsonArray ts = c.getAsJsonArray("t");
                JsonArray ks = c.getAsJsonArray("k");
                float[] t = new float[ts.size()];
                float[][] k = new float[ts.size()][];
                for (int i = 0; i < t.length; ++i) {
                    t[i] = ts.get(i).getAsFloat();
                    k[i] = floats(ks.get(i).getAsJsonArray());
                }
                int[] e = null;
                if (c.has("e")) {
                    JsonArray ea = c.getAsJsonArray("e");
                    e = new int[ea.size()];
                    for (int i = 0; i < e.length; ++i) {
                        e[i] = ea.get(i).getAsInt();
                    }
                }
                float[][] rArr = null;
                if (c.has("root")) {
                    JsonArray ra = c.getAsJsonArray("root");
                    rArr = new float[ra.size()][4];
                    for (int i = 0; i < rArr.length; ++i) {
                        JsonArray row = ra.get(i).getAsJsonArray();
                        for (int j = 0; j < 4 && j < row.size(); ++j) {
                            rArr[i][j] = row.get(j).getAsFloat();
                        }
                    }
                }
                float[][] jArr = null;
                if (c.has("j")) {
                    JsonArray ja = c.getAsJsonArray("j");
                    jArr = new float[ja.size()][6];
                    for (int i = 0; i < jArr.length; ++i) {
                        JsonArray row = ja.get(i).getAsJsonArray();
                        for (int j = 0; j < 6 && j < row.size(); ++j) {
                            jArr[i][j] = row.get(j).getAsFloat();
                        }
                    }
                }
                float[][] trs = null;
                if (c.has("trails")) {
                    JsonArray ta = c.getAsJsonArray("trails");
                    trs = new float[ta.size()][6];
                    for (int i = 0; i < trs.length; ++i) {
                        JsonArray row = ta.get(i).getAsJsonArray();
                        for (int j = 0; j < 6 && j < row.size(); ++j) {
                            trs[i][j] = row.get(j).getAsFloat();
                        }
                    }
                } else if (c.has("trail")) {
                    JsonArray ta = c.getAsJsonArray("trail");
                    float[] tr = new float[6];
                    for (int i = 0; i < 6 && i < ta.size(); ++i) {
                        tr[i] = ta.get(i).getAsFloat();
                    }
                    trs = new float[][]{tr};
                }
                String type = c.has("type") ? c.get("type").getAsString() : "";
                CLIPS.put(c.get("pose").getAsInt() + "|" + type, new Clip(t, k, e, rArr, jArr, trs, c.has("spin") ? c.get("spin").getAsFloat() : 0.0f, c.has("legs") && c.get("legs").getAsBoolean()));
            }
            for (JsonElement he : root.getAsJsonArray("hold")) {
                JsonObject h = he.getAsJsonObject();
                String type = h.has("type") ? h.get("type").getAsString() : "";
                HOLD.put(h.get("arch").getAsInt() + "|" + type, floats(h.getAsJsonArray("k")));
            }
        } catch (Exception ex) {
            LogManager.getLogger("undyingarcana").warn("Weapon animations disabled: could not read anim/weapons.json", ex);
        }
    }

    private static float[] floats(JsonArray a) {
        float[] o = new float[N];
        for (int i = 0; i < N && i < a.size(); ++i) {
            o[i] = a.get(i).getAsFloat();
        }
        return o;
    }

    public static int clipCount() {
        load();
        return CLIPS.size();
    }

    /** The clip for a pose and the held weapon type (type-specific first, then the archetype's). */
    static Clip clip(int pose, String type) {
        load();
        Clip c = CLIPS.get(pose + "|" + type);
        if (c == null) {
            c = CLIPS.get(pose + "|");
        }
        if (c == null && pose >= 200 && pose < WeaponKit.SKILL_POSE_BASE) {
            // combo steps past the authored ones cycle through steps 0-3
            int arch = (pose - 200) / 16;
            int step = (pose - 200) % 16;
            if (step < 8 && step > 0) {
                int alt = WeaponKit.pose(arch, step % 4);
                c = CLIPS.get(alt + "|" + type);
                if (c == null) {
                    c = CLIPS.get(alt + "|");
                }
            }
        }
        return c;
    }

    // ------------------------------------------------------------------ state

    private static St get(Entity e, boolean make) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world != lastWorld) {
            STATE.clear();
            lastWorld = mc.world;
        }
        St s = STATE.get(e.getEntityId());
        if (s != null && (s.owner == null || s.owner.get() != e)) {
            STATE.remove(e.getEntityId());
            s = null;
        }
        if (s == null && make) {
            if (STATE.size() > 64) {
                STATE.clear();
            }
            s = new St();
            s.owner = new WeakReference<>(e);
            STATE.put(e.getEntityId(), s);
        }
        return s;
    }

    private static float age(Entity e, float partial) {
        return (float) e.ticksExisted + partial;
    }

    static void start(Entity e, int pose, int dur) {
        start(e, pose, dur, 0);
    }

    static void start(Entity e, int pose, int dur, int hs) {
        start(e, pose, dur, hs, false);
    }

    static void start(Entity e, int pose, int dur, int hs, boolean hold) {
        St s = get(e, true);
        float now = age(e, Minecraft.getMinecraft().getRenderPartialTicks());
        if (s.pose >= 0 && s.hasLast) {
            s.prevPose = s.lastPose.clone();
            s.prevJoints = s.hasLastJoints ? s.lastJoints.clone() : null;
            s.fadeInDur = WeaponKit.isSkillPose(pose) ? 2.4f : 2.0f;
        } else {
            s.prevPose = null;
            s.prevJoints = null;
        }
        s.outPose = null;
        s.outJoints = null;
        s.hs = hs;
        s.hold = hold;
        s.pose = pose;
        s.start = now;
        s.dur = Math.max(2, dur);
        s.trailMask = 0;
        s.nextGhostAt = 0.14f;
        s.lastCt = 0.0f;
    }

    /** Server pose for local or remote player. */
    public static void receive(SkillNet.MsgPose m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            return;
        }
        Entity e = mc.world.getEntityByID(m.entity);
        if (!(e instanceof EntityPlayer)) {
            return;
        }
        if (WeaponKit.isSkillPose(m.pose)) {
            if (m.dur <= 0) {
                St s = get(e, false);
                if (s != null && WeaponKit.isChargePose(s.pose)) {
                    if (s.hasLast) {
                        s.outPose = s.lastPose.clone();
                        s.outJoints = s.hasLastJoints ? s.lastJoints.clone() : null;
                        s.outStart = age(e, mc.getRenderPartialTicks());
                    }
                    s.pose = -1;
                    s.hold = false;
                }
                return;
            }
            boolean hold = WeaponKit.isChargePose(m.pose);
            start(e, m.pose, m.dur, hold ? 0 : Math.max(0, m.style), hold);
            return;
        }
        if (e != mc.player || (m.pose - 200) % 16 == WeaponKit.P_RELOAD) {
            int arch = (m.pose - 200) / 16;
            boolean fin = (m.pose - 200) % 16 == WeaponKit.P_FINISH;
            start(e, m.pose, m.dur, fin ? stopTicks(arch) : 0);
        }
    }

    static boolean skillActive(Entity e) {
        St s = get(e, false);
        return s != null && WeaponKit.isSkillPose(s.pose) && time(s, age(e, Minecraft.getMinecraft().getRenderPartialTicks())) < 1.0f;
    }

    /** Local player: play a clip right away. */
    public static void local(int pose, int dur) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (p != null) {
            start(p, pose, dur);
        }
    }

    static String typeOf(EntityPlayer p) {
        return WeaponKit.typeOf(p.getHeldItemMainhand());
    }

    static boolean animates(Entity e) {
        if (!(e instanceof EntityPlayer) || e.isDead || e.isRiding()) {
            return false;
        }
        EntityPlayer p = (EntityPlayer) e;
        if (p.getHealth() <= 0.0f || p.isPlayerSleeping() || p.isElytraFlying() || Forms.form(p) >= 0) {
            return false;
        }
        St s = get(e, false);
        boolean activeSkill = s != null && WeaponKit.isSkillPose(s.pose);
        if (activeSkill) {
            return true;
        }
        if (Martial.martialHands(p) || dualWield(p)) {
            return false;
        }
        if (p.isHandActive()) {
            return isCrossbowStack(p.getActiveItemStack());
        }
        return WeaponKit.archOf(p) >= 0;
    }

    private static boolean isCrossbowStack(ItemStack s) {
        return !s.isEmpty() && s.getItem() instanceof Armory.Bow && ((Armory.Bow) s.getItem()).loader();
    }

    private static float crossbowPullProgress(EntityPlayer p, ItemStack s) {
        if (!isCrossbowStack(s) || !p.isHandActive() || p.getActiveItemStack() != s || WeaponActions.loaded(s) > 0) {
            return 0.0f;
        }
        int used = s.getMaxItemUseDuration() - p.getItemInUseCount();
        int need = WeaponActions.loadTicks(s, ((Armory.Bow) s.getItem()).kind() == 29);
        return Math.max(0.0f, Math.min(1.0f, (float) used / (float) Math.max(1, need)));
    }

    /** Better Combat Rebirth animates both arms when the offhand holds a weapon: leave those swings to it. */
    static boolean dualWield(EntityPlayer p) {
        if (betterCombat == null) {
            betterCombat = Loader.isModLoaded("bettercombatmod");
        }
        if (!betterCombat) {
            return false;
        }
        ItemStack off = p.getHeldItemOffhand();
        return !off.isEmpty() && (off.getItem() instanceof ItemSword || off.getItem() instanceof ItemTool || !WeaponKit.typeOf(off).isEmpty());
    }

    /** Current clip and its time for an entity, or null. */
    private static Object[] current(Entity e, float age, float swing) {
        St s = get(e, false);
        EntityPlayer p = (EntityPlayer) e;
        String type = typeOf(p);
        if (s != null && s.pose >= 0) {
            float t = time(s, age);
            if (t >= 0.0f && t < 1.0f) {
                Clip c = clip(s.pose, type);
                if (c != null) {
                    s.lastCt = t;
                    return new Object[]{c, t};
                }
            }
            if (s.hasLast) {
                s.outPose = s.lastPose.clone();
                s.outJoints = s.hasLastJoints ? s.lastJoints.clone() : null;
                s.outStart = age;
            }
            s.pose = -1;
            s.hold = false;
        }
        if (swing > 0.0f) {
            int arch = WeaponKit.archOf(p);
            if (arch == WeaponKit.BOW || arch == WeaponKit.GUN) {
                return null;
            }
            Clip c = clip(WeaponKit.pose(arch, 0), type);
            if (c != null) {
                return new Object[]{c, swing};
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ third person

    /** Called from MartialAnim's player model after the vanilla angles are set. */
    static void apply(ModelBiped m, Entity e, float age, float limbAmount) {
        if (age <= 0.0f || !animates(e)) {
            return;
        }
        EntityPlayer p = (EntityPlayer) e;
        St s = get(e, false);
        Object[] cur = current(e, age, m.swingProgress);
        float[] v = MartialAnim.vanilla(m);
        float[] o = new float[14];
        float walk = Math.min(1.0f, limbAmount * 3.0f);
        if (cur != null && PlayerMotion.executing(e, age)) {
            return; // the execution lunge carries the arms
        }
        if (cur != null) {
            Clip c = (Clip) cur[0];
            float ct = (Float) cur[1];
            float[] target = c.at(ct);
            if (s != null && s.prevPose != null) {
                float el = age - s.start;
                if (el >= 0.0f && el < s.fadeInDur) {
                    float fk = el / s.fadeInDur;
                    fk = fk * fk * (3.0f - 2.0f * fk);
                    for (int i = 0; i < N; ++i) {
                        target[i] = s.prevPose[i] + (target[i] - s.prevPose[i]) * fk;
                    }
                } else {
                    s.prevPose = null;
                }
            }
            if (s != null) {
                System.arraycopy(target, 0, s.lastPose, 0, N);
                s.hasLast = true;
            }
            float pitch = m.bipedHead.rotateAngleX;
            int arch = WeaponKit.archOf(p);
            float follow = arch == WeaponKit.GUN || arch == WeaponKit.CASTER || arch == WeaponKit.BOW ? 1.0f : 0.5f;
            float tremor = s != null && s.hold && ct > 0.78f ? (float) Math.sin(age * 2.6f) * 0.028f : 0.0f;
            for (int i = 0; i < 14; ++i) {
                float w = i >= 8 ? (c.legs ? 1.0f - 0.55f * walk : 0.0f) : 1.0f;
                float tv = target[i] + (i >= 2 && i < 8 ? tremor : 0.0f);
                if (i == 2 || i == 5) {
                    tv += pitch * follow;
                }
                o[i] = v[i] + (tv - v[i]) * w;
            }
            float[] jv = c.jointsAt(ct);
            if (jv != null) {
                if (s != null && s.prevJoints != null) {
                    float el = age - s.start;
                    if (el >= 0.0f && el < s.fadeInDur) {
                        float fk = el / s.fadeInDur;
                        fk = fk * fk * (3.0f - 2.0f * fk);
                        for (int j = 0; j < 6; ++j) {
                            jv[j] = s.prevJoints[j] + (jv[j] - s.prevJoints[j]) * fk;
                        }
                    } else {
                        s.prevJoints = null;
                    }
                }
                if (s != null) {
                    System.arraycopy(jv, 0, s.lastJoints, 0, 6);
                    s.hasLastJoints = true;
                }
                MartialAnim.writeJoints(m, jv[0], jv[1], jv[2], jv[3], jv[4], jv[5], p.getPrimaryHand() == EnumHandSide.RIGHT);
            }
        } else {
            // Dedicated 2-state Crossbow / Repeater 3rd-person poses:
            // State 1 (Unloaded idle): relaxed low carry; Loading: two-handed cranking string;
            // State 2 (Charged): iconic horizontal two-handed aim tracking look pitch!
            ItemStack main = p.getHeldItemMainhand();
            if (isCrossbowStack(main)) {
                float pitch = m.bipedHead.rotateAngleX;
                boolean loaded = WeaponActions.loaded(main) > 0;
                boolean loading = !loaded && p.isHandActive() && p.getActiveItemStack() == main;
                System.arraycopy(v, 0, o, 0, 14);
                if (loaded) {
                    // State 2: leveled horizontal two-handed aiming stance
                    o[2] = -1.52f + pitch;
                    o[3] = -0.34f;
                    o[4] = 0.0f;
                    o[5] = -1.48f + pitch;
                    o[6] = 0.62f;
                    o[7] = 0.0f;
                    MartialAnim.writeJoints(m, -0.18f, -0.36f, 0.14f - 0.08f * walk, 0.12f - 0.06f * walk, 0.0f, 0.0f, p.getPrimaryHand() == EnumHandSide.RIGHT);
                } else if (loading) {
                    // Winding State 1 -> State 2: arms crank bowstring inward toward chest
                    float pull = crossbowPullProgress(p, main);
                    o[2] = -0.78f - 0.18f * pull;
                    o[3] = -0.58f;
                    o[4] = 0.12f;
                    o[5] = -0.82f - 0.35f * pull;
                    o[6] = 0.72f + 0.22f * pull;
                    o[7] = -0.15f;
                    MartialAnim.writeJoints(m, -0.45f, -0.55f - 0.35f * pull, 0.12f, 0.10f, 0.0f, 0.0f, p.getPrimaryHand() == EnumHandSide.RIGHT);
                } else {
                    // State 1: unloaded casual carry (clearly distinct from Charged aim!)
                    o[2] = -0.52f + 0.12f * (float) Math.sin(age * 0.08f);
                    o[3] = -0.14f;
                    o[4] = 0.08f;
                    o[5] = v[5] * 0.55f - 0.18f;
                    o[6] = 0.18f;
                    o[7] = 0.0f;
                    MartialAnim.writeJoints(m, -0.26f, -0.18f, 0.10f - 0.05f * walk, 0.10f - 0.05f * walk, 0.0f, 0.0f, p.getPrimaryHand() == EnumHandSide.RIGHT);
                }
                MartialAnim.write(m, o, m.isSneak);
                return;
            }
            float[] holdPose = null;
            boolean outActive = s != null && s.outPose != null && age - s.outStart >= 0.0f && age - s.outStart < s.outDur;
            if (!PlayerMotion.armsPosed(e, age) || outActive) {
                int arch = WeaponKit.archOf(p);
                String type = typeOf(p);
                holdPose = HOLD.get(arch + "|" + type);
                if (holdPose == null) {
                    holdPose = HOLD.get(arch + "|");
                }
                if (holdPose == null && !outActive) {
                    return;
                }
            } else {
                return; // the stance and stride already carry the weapon
            }
            float pitch = m.bipedHead.rotateAngleX;
            int arch = WeaponKit.archOf(p);
            boolean aim = arch == WeaponKit.GUN || arch == WeaponKit.CASTER;
            float outRemain = outActive ? 1.0f - (age - s.outStart) / s.outDur : 0.0f;
            outRemain = outRemain * outRemain * (3.0f - 2.0f * outRemain);
            if (!outActive && s != null) {
                s.outPose = null;
            }
            for (int i = 0; i < 14; ++i) {
                float baseW = holdPose != null ? (i >= 8 ? 0.0f : (i < 2 ? 0.6f * (1.0f - walk) : 0.85f)) : 0.0f;
                float baseTv = holdPose != null ? holdPose[i] : v[i];
                if (holdPose != null && aim && (i == 2 || i == 5)) {
                    baseTv += pitch;
                }
                float baseVal = v[i] + (baseTv - v[i]) * baseW;
                if (outActive) {
                    float wOut = i >= 8 ? outRemain * (1.0f - 0.5f * walk) : outRemain;
                    o[i] = baseVal + (s.outPose[i] - baseVal) * wOut;
                } else {
                    o[i] = baseVal;
                }
            }
            if (outActive && s.outJoints != null) {
                MartialAnim.writeJoints(m,
                        -0.25f + (s.outJoints[0] + 0.25f) * outRemain,
                        -0.22f + (s.outJoints[1] + 0.22f) * outRemain,
                        0.15f + (s.outJoints[2] - 0.15f) * outRemain,
                        0.12f + (s.outJoints[3] - 0.12f) * outRemain,
                        s.outJoints[4] * outRemain, s.outJoints[5] * outRemain, p.getPrimaryHand() == EnumHandSide.RIGHT);
            } else if (holdPose != null) {
                // Combat ready elbow & knee bend when idle with a weapon
                MartialAnim.writeJoints(m, -0.34f, -0.28f, 0.18f - 0.10f * walk, 0.14f - 0.08f * walk, 0.0f, 0.0f, p.getPrimaryHand() == EnumHandSide.RIGHT);
            }
        }
        MartialAnim.write(m, o, m.isSneak);
    }

    private static void maybeFireTrail(EntityPlayer p, St s, Clip c, float t) {
        if (c.trails == null || c.trails.length == 0) {
            return;
        }
        int arch = WeaponKit.archOf(p);
        int el = WeaponTrail.elementForWeapon(p, arch);
        boolean heavy = WeaponKit.isSkillPose(s.pose) || (s.pose >= 200 && (s.pose - 200) % 16 == WeaponKit.P_FINISH);
        Minecraft mc = Minecraft.getMinecraft();
        boolean fpLocal = p == mc.player && mc.gameSettings.thirdPersonView == 0;
        int lim = Math.min(30, c.trails.length);
        for (int i = 0; i < lim; ++i) {
            int bit = 1 << i;
            if ((s.trailMask & bit) == 0 && t >= c.trails[i][0]) {
                s.trailMask |= bit;
                WeaponTrail.spawnSlash(p, c.trails[i], el, heavy);
                if (fpLocal) {
                    WeaponTrail.triggerFirstPerson(c.trails[i], el, heavy);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderPre(RenderPlayerEvent.Pre e) {
        EntityPlayer p = e.getEntityPlayer();
        St s = get(p, false);
        if (s == null || s.pose < 0 || !animates(p)) {
            return;
        }
        float ageNow = age(p, e.getPartialRenderTick());
        float t = time(s, ageNow);
        Clip c = clip(s.pose, typeOf(p));
        if (c == null || t < 0.0f || t >= 1.0f) {
            return;
        }
        maybeFireTrail(p, s, c, t);

        float[] r = c.rootAt(t);
        float spin = c.spinAt(t);
        boolean isArtOrUlt = s.pose >= WeaponKit.ULT_POSE_BASE
                || (WeaponKit.isSkillPose(s.pose) && s.pose < WeaponKit.SKILL_EXTRA_BASE && (s.pose - WeaponKit.SKILL_POSE_BASE) % WeaponKit.SK_SLOTS == WeaponKit.SK_ART_STRIKE);
        Minecraft mc = Minecraft.getMinecraft();
        if (isArtOrUlt && t >= 0.14f && t <= 0.78f && t >= s.nextGhostAt && s.hasLast && (p != mc.player || mc.gameSettings.thirdPersonView != 0)) {
            s.nextGhostAt = t + 0.13f;
            int el = WeaponTrail.elementForWeapon(p, WeaponKit.archOf(p));
            WeaponTrail.spawnAfterimage(p, s.lastPose, s.hasLastJoints ? s.lastJoints : null, r, spin, el);
        }
        if (r == null && spin == 0.0f) {
            return;
        }
        GlStateManager.pushMatrix();
        PUSHED.add(p.getEntityId());
        GlStateManager.translate(e.getX(), e.getY(), e.getZ());
        if (r != null) {
            float fadeIn = (s.prevPose == null && ageNow - s.start < 2.2f) ? Math.max(0.0f, Math.min(1.0f, (ageNow - s.start) / 2.2f)) : 1.0f;
            float dy = r[0] * fadeIn;
            float dz = r[1] * fadeIn;
            float lean = r[2] * fadeIn;
            float roll = r[3] * fadeIn;
            double yawRad = Math.toRadians(p.renderYawOffset);
            double fx = -Math.sin(yawRad) * dz;
            double fz = Math.cos(yawRad) * dz;
            GlStateManager.translate(fx, dy, fz);
            if (spin != 0.0f) {
                GlStateManager.rotate(spin, 0.0f, 1.0f, 0.0f);
            }
            if (roll != 0.0f || lean != 0.0f) {
                GlStateManager.rotate(-p.renderYawOffset, 0.0f, 1.0f, 0.0f);
                if (lean != 0.0f) GlStateManager.rotate(lean, 1.0f, 0.0f, 0.0f);
                if (roll != 0.0f) GlStateManager.rotate(roll, 0.0f, 0.0f, 1.0f);
                GlStateManager.rotate(p.renderYawOffset, 0.0f, 1.0f, 0.0f);
            }
        } else {
            GlStateManager.rotate(spin, 0.0f, 1.0f, 0.0f);
        }
        GlStateManager.translate(-e.getX(), -e.getY(), -e.getZ());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderPost(RenderPlayerEvent.Post e) {
        if (PUSHED.remove(e.getEntityPlayer().getEntityId())) {
            GlStateManager.popMatrix();
        }
    }

    // ------------------------------------------------------------------ first person

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onHand(RenderSpecificHandEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (e.getHand() != EnumHand.MAIN_HAND || e.isCanceled() || p == null || e.getItemStack().isEmpty() || !animates(p)) {
            return;
        }
        St s = get(p, false);
        float ageNow = age(p, e.getPartialTicks());
        boolean right = p.getPrimaryHand() == EnumHandSide.RIGHT;
        float side = right ? 1.0f : -1.0f;

        if (s == null || s.pose < 0) {
            // Smooth out-fade or subtle idle breathing poise for held modded weapons
            boolean outActive = s != null && s.outPose != null && ageNow - s.outStart >= 0.0f && ageNow - s.outStart < s.outDur;
            if (outActive) {
                float r = 1.0f - (ageNow - s.outStart) / s.outDur;
                r = r * r * (3.0f - 2.0f * r);
                float[] v = s.outPose;
                e.setCanceled(true);
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * 0.56f, -0.52f + e.getEquipProgress() * -0.6f, -0.72f);
                GlStateManager.translate(side * v[14] * r, v[15] * r, v[16] * r);
                GlStateManager.rotate(side * v[18] * r, 0.0f, 1.0f, 0.0f);
                GlStateManager.rotate(v[17] * r, 1.0f, 0.0f, 0.0f);
                GlStateManager.rotate(side * v[19] * r, 0.0f, 0.0f, 1.0f);
                mc.getItemRenderer().renderItemSide(p, e.getItemStack(), right ? ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND : ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND, !right);
                GlStateManager.popMatrix();
                return;
            }
            if (s != null) s.outPose = null;
            ItemStack held = e.getItemStack();
            if (isCrossbowStack(held)) {
                boolean loaded = WeaponActions.loaded(held) > 0;
                boolean loading = !loaded && p.isHandActive() && p.getActiveItemStack() == held;
                float breathe = (float) Math.sin(ageNow * 0.10f) * 0.008f;
                e.setCanceled(true);
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * 0.56f, -0.52f + e.getEquipProgress() * -0.6f, -0.72f);
                if (loaded) {
                    // State 2 (Charged): leveled horizontally toward center-right sight line, rock-steady
                    GlStateManager.translate(side * -0.14f, 0.06f + breathe * 0.6f, -0.05f);
                    GlStateManager.rotate(side * 5.0f, 0.0f, 1.0f, 0.0f);
                    GlStateManager.rotate(-2.0f, 1.0f, 0.0f, 0.0f);
                } else if (loading) {
                    // Loading animation: bring inward & tilt down while winding string back
                    float pull = crossbowPullProgress(p, held);
                    float jitter = pull > 0.75f ? (float) Math.sin(ageNow * 3.1f) * 0.005f * (pull - 0.75f) * 4.0f : 0.0f;
                    GlStateManager.translate(side * (-0.20f - 0.06f * pull + jitter), -0.08f - 0.04f * pull, 0.06f + 0.08f * pull);
                    GlStateManager.rotate(side * (24.0f + 16.0f * pull), 0.0f, 1.0f, 0.0f);
                    GlStateManager.rotate(-14.0f - 10.0f * pull, 1.0f, 0.0f, 0.0f);
                    GlStateManager.rotate(side * (-16.0f - 12.0f * pull), 0.0f, 0.0f, 1.0f);
                } else {
                    // State 1 (Unloaded idle): relaxed lowered carry angle
                    GlStateManager.translate(side * 0.02f, -0.06f + breathe, 0.02f);
                    GlStateManager.rotate(-12.0f, 1.0f, 0.0f, 0.0f);
                    GlStateManager.rotate(side * -6.0f, 0.0f, 0.0f, 1.0f);
                }
                mc.getItemRenderer().renderItemSide(p, held, right ? ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND : ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND, !right);
                GlStateManager.popMatrix();
                return;
            }
            if (WeaponKit.archOf(p) >= 0 && e.getSwingProgress() <= 0.001f) {
                float breathe = (float) Math.sin(ageNow * 0.11f) * 0.011f;
                float tilt = (float) Math.cos(ageNow * 0.08f) * 1.1f;
                e.setCanceled(true);
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * 0.56f, -0.52f + e.getEquipProgress() * -0.6f + breathe, -0.72f);
                GlStateManager.rotate(tilt, 1.0f, 0.0f, 0.0f);
                mc.getItemRenderer().renderItemSide(p, e.getItemStack(), right ? ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND : ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND, !right);
                GlStateManager.popMatrix();
            }
            return;
        }
        float t = time(s, ageNow);
        Clip c = clip(s.pose, typeOf(p));
        if (c == null || t < 0.0f || t >= 1.0f) {
            if (s.hasLast) {
                s.outPose = s.lastPose.clone();
                s.outStart = ageNow;
            }
            s.pose = -1;
            s.hold = false;
            return;
        }
        maybeFireTrail(p, s, c, t);
        float[] v = c.at(t);
        if (s.prevPose != null) {
            float el = ageNow - s.start;
            if (el >= 0.0f && el < s.fadeInDur) {
                float fk = el / s.fadeInDur;
                fk = fk * fk * (3.0f - 2.0f * fk);
                for (int i = 0; i < N; ++i) {
                    v[i] = s.prevPose[i] + (v[i] - s.prevPose[i]) * fk;
                }
            } else {
                s.prevPose = null;
            }
        }
        System.arraycopy(v, 0, s.lastPose, 0, N);
        s.hasLast = true;
        boolean windup = s.hold || (WeaponKit.isSkillPose(s.pose) && s.pose < WeaponKit.SKILL_EXTRA_BASE && (s.pose - WeaponKit.SKILL_POSE_BASE) % WeaponKit.SK_SLOTS == WeaponKit.SK_ART_WIND);
        float shakePow = windup && t > 0.45f ? Math.min(1.0f, (t - 0.45f) * 1.8f) : 0.0f;
        float shakeX = shakePow > 0.0f ? (float) Math.sin(ageNow * 2.8f) * 0.010f * shakePow : 0.0f;
        float shakeY = shakePow > 0.0f ? (float) Math.cos(ageNow * 3.2f) * 0.010f * shakePow : 0.0f;
        if (windup) {
            WeaponTrail.setChargeZoom(0.045f * Math.min(1.0f, t * 1.3f));
        }
        e.setCanceled(true);
        GlStateManager.pushMatrix();
        GlStateManager.translate(side * 0.56f, -0.52f + e.getEquipProgress() * -0.6f, -0.72f);
        GlStateManager.translate(side * (v[14] + shakeX), v[15] + shakeY, v[16]);
        GlStateManager.rotate(side * v[18], 0.0f, 1.0f, 0.0f);
        GlStateManager.rotate(v[17], 1.0f, 0.0f, 0.0f);
        GlStateManager.rotate(side * v[19], 0.0f, 0.0f, 1.0f);
        mc.getItemRenderer().renderItemSide(p, e.getItemStack(), right ? ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND : ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND, !right);
        GlStateManager.popMatrix();
    }

    // ------------------------------------------------------------------ local swings

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (e.phase == TickEvent.Phase.END && p != null) {
            prevStrength = p.getCooledAttackStrength(0.0f);
            if (!mc.isGamePaused() && mc.world != null) {
                for (EntityPlayer pl : mc.world.playerEntities) {
                    St st = get(pl, false);
                    if (st != null && st.pose >= 0) {
                        boolean isWind = st.hold || (WeaponKit.isSkillPose(st.pose) && st.pose < WeaponKit.SKILL_EXTRA_BASE && (st.pose - WeaponKit.SKILL_POSE_BASE) % WeaponKit.SK_SLOTS == WeaponKit.SK_ART_WIND) || st.pose == WeaponKit.SKX_DOMAIN_SEAL;
                        if (isWind) {
                            float ct = time(st, age(pl, 0.0f));
                            if (ct < 1.0f) {
                                WeaponTrail.chargeTick(pl, WeaponTrail.elementForWeapon(pl, WeaponKit.archOf(pl)), ct);
                            }
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onLeftEmpty(PlayerInteractEvent.LeftClickEmpty e) {
        if (e.getEntityPlayer() == Minecraft.getMinecraft().player) {
            localSwing(e.getEntityPlayer(), prevStrength, false);
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p.world.isRemote && p == Minecraft.getMinecraft().player) {
            localSwing(p, p.getCooledAttackStrength(0.5f), true);
        }
    }

    /** Predicts the combo step of a local melee swing and plays its clip at once; a finisher that connects gets hit-stop. */
    static void localSwing(EntityPlayer p, float charge, boolean hit) {
        if (!animates(p)) {
            return;
        }
        int arch = WeaponKit.archOf(p);
        if (arch < 0 || arch == WeaponKit.BOW || arch == WeaponKit.GUN || arch == WeaponKit.CASTER) {
            return;
        }
        St s = get(p, true);
        SkillNet.MsgPower d = PowerHud.data;
        int stance = d == null ? 0 : d.stance;
        int len = WeaponKit.hits(arch, typeOf(p), stance, (int) WeaponLevel.talent(p, WeaponLevel.T_COMBO));
        int window = stance == 0 ? 40 : 32;
        if (p.ticksExisted - s.lastSwing > window) {
            s.step = 0;
        }
        s.lastSwing = p.ticksExisted;
        int period = Math.max(5, Math.min(30, Math.round(p.getCooldownPeriod())));
        int pose;
        int dur = period;
        int hs = 0;
        if (charge >= WeaponKit.minCharge(arch)) {
            int idx = s.step;
            Engrave.clientSwing(p, idx, charge, idx >= len - 1);
            if (idx >= len - 1) {
                pose = WeaponKit.pose(arch, WeaponKit.P_FINISH);
                dur = period + period / 3;
                hs = hit ? stopTicks(arch) : 0;
                s.step = 0;
            } else {
                pose = WeaponKit.pose(arch, idx);
                s.step = idx + 1;
            }
        } else {
            pose = WeaponKit.pose(arch, 0);
            dur = Math.max(4, period * 2 / 3);
        }
        start(p, pose, dur, hs);
    }
}
