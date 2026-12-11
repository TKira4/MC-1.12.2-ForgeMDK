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
        final float spin;
        final boolean legs;

        Clip(float[] t, float[][] k, float spin, boolean legs) {
            this.t = t;
            this.k = k;
            this.spin = spin;
            this.legs = legs;
        }

        float[] at(float x) {
            x = Math.max(0.0f, Math.min(1.0f, x));
            for (int i = 1; i < this.t.length; ++i) {
                if (x > this.t[i]) {
                    continue;
                }
                float u = (x - this.t[i - 1]) / Math.max(1.0E-4f, this.t[i] - this.t[i - 1]);
                u = u * u * (3.0f - 2.0f * u);
                float[] o = new float[N];
                for (int j = 0; j < N; ++j) {
                    o[j] = this.k[i - 1][j] + (this.k[i][j] - this.k[i - 1][j]) * u;
                }
                return o;
            }
            return this.k[this.k.length - 1].clone();
        }

        float spinAt(float x) {
            if (this.spin == 0.0f) {
                return 0.0f;
            }
            x = Math.max(0.0f, Math.min(1.0f, (x - 0.1f) / 0.75f));
            return this.spin * (x * x * (3.0f - 2.0f * x));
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
    }

    /** Clip time 0..1 for a state, holding at the impact point for the hit-stop. */
    static float time(St s, float age) {
        float el = age - s.start;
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
                String type = c.has("type") ? c.get("type").getAsString() : "";
                CLIPS.put(c.get("pose").getAsInt() + "|" + type, new Clip(t, k, c.has("spin") ? c.get("spin").getAsFloat() : 0.0f, c.has("legs") && c.get("legs").getAsBoolean()));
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
        if (c == null && pose >= 200) {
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
        St s = get(e, true);
        s.hs = hs;
        s.pose = pose;
        s.start = age(e, Minecraft.getMinecraft().getRenderPartialTicks());
        s.dur = Math.max(2, dur);
    }

    /** Server pose for another player. */
    public static void receive(SkillNet.MsgPose m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            return;
        }
        Entity e = mc.world.getEntityByID(m.entity);
        if (e instanceof EntityPlayer && (e != mc.player || (m.pose - 200) % 16 == WeaponKit.P_RELOAD)) {
            int arch = (m.pose - 200) / 16;
            boolean fin = (m.pose - 200) % 16 == WeaponKit.P_FINISH;
            start(e, m.pose, m.dur, fin ? stopTicks(arch) : 0);
        }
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
        if (p.getHealth() <= 0.0f || p.isPlayerSleeping() || p.isElytraFlying() || Martial.martialHands(p)) {
            return false;
        }
        if (p.isHandActive() || dualWield(p)) {
            return false;
        }
        return WeaponKit.archOf(p) >= 0;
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
                    return new Object[]{c, t};
                }
            }
            s.pose = -1;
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
        Object[] cur = current(e, age, m.swingProgress);
        float[] v = MartialAnim.vanilla(m);
        float[] o = new float[14];
        float walk = Math.min(1.0f, limbAmount * 3.0f);
        if (cur != null && PlayerMotion.executing(e, age)) {
            return; // the execution lunge carries the arms
        }
        if (cur != null) {
            Clip c = (Clip) cur[0];
            float[] target = c.at((Float) cur[1]);
            float pitch = m.bipedHead.rotateAngleX;
            int arch = WeaponKit.archOf(p);
            float follow = arch == WeaponKit.GUN || arch == WeaponKit.CASTER || arch == WeaponKit.BOW ? 1.0f : 0.5f;
            for (int i = 0; i < 14; ++i) {
                float w = i >= 8 ? (c.legs ? 1.0f - 0.6f * walk : 0.0f) : 1.0f;
                float tv = target[i];
                if (i == 2 || i == 5) {
                    tv += pitch * follow;
                }
                o[i] = v[i] + (tv - v[i]) * w;
            }
        } else {
            if (PlayerMotion.armsPosed(e, age)) {
                return; // the stance and stride already carry the weapon
            }
            int arch = WeaponKit.archOf(p);
            String type = typeOf(p);
            float[] hold = HOLD.get(arch + "|" + type);
            if (hold == null) {
                hold = HOLD.get(arch + "|");
            }
            if (hold == null) {
                return;
            }
            float pitch = m.bipedHead.rotateAngleX;
            boolean aim = arch == WeaponKit.GUN || arch == WeaponKit.CASTER;
            for (int i = 0; i < 14; ++i) {
                float w = i >= 8 ? 0.0f : (i < 2 ? 0.6f * (1.0f - walk) : 0.85f);
                float tv = hold[i];
                if (aim && (i == 2 || i == 5)) {
                    tv += pitch;
                }
                o[i] = v[i] + (tv - v[i]) * w;
            }
        }
        MartialAnim.write(m, o, m.isSneak);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderPre(RenderPlayerEvent.Pre e) {
        EntityPlayer p = e.getEntityPlayer();
        St s = get(p, false);
        if (s == null || s.pose < 0 || !animates(p)) {
            return;
        }
        float t = time(s, age(p, e.getPartialRenderTick()));
        Clip c = clip(s.pose, typeOf(p));
        if (c == null || t < 0.0f || t >= 1.0f || c.spin == 0.0f) {
            return;
        }
        GlStateManager.pushMatrix();
        PUSHED.add(p.getEntityId());
        GlStateManager.translate(e.getX(), e.getY(), e.getZ());
        GlStateManager.rotate(c.spinAt(t), 0.0f, 1.0f, 0.0f);
        GlStateManager.translate(-e.getX(), -e.getY(), -e.getZ());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderPost(RenderPlayerEvent.Post e) {
        if (PUSHED.remove(e.getEntityPlayer().getEntityId())) {
            GlStateManager.popMatrix();
        }
    }

    // ------------------------------------------------------------------ first person

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onHand(RenderSpecificHandEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (e.getHand() != EnumHand.MAIN_HAND || e.isCanceled() || p == null || e.getItemStack().isEmpty() || !animates(p)) {
            return;
        }
        St s = get(p, false);
        if (s == null || s.pose < 0) {
            return;
        }
        float t = time(s, age(p, e.getPartialTicks()));
        Clip c = clip(s.pose, typeOf(p));
        if (c == null || t < 0.0f || t >= 1.0f) {
            return;
        }
        float[] v = c.at(t);
        boolean right = p.getPrimaryHand() == EnumHandSide.RIGHT;
        float side = right ? 1.0f : -1.0f;
        e.setCanceled(true);
        GlStateManager.pushMatrix();
        GlStateManager.translate(side * 0.56f, -0.52f + e.getEquipProgress() * -0.6f, -0.72f);
        GlStateManager.translate(side * v[14], v[15], v[16]);
        GlStateManager.rotate(side * v[18], 0.0f, 1.0f, 0.0f);
        GlStateManager.rotate(v[17], 1.0f, 0.0f, 0.0f);
        GlStateManager.rotate(side * v[19], 0.0f, 0.0f, 1.0f);
        mc.getItemRenderer().renderItemSide(p, e.getItemStack(), right ? ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND : ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND, !right);
        GlStateManager.popMatrix();
    }

    // ------------------------------------------------------------------ local swings

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (e.phase == TickEvent.Phase.END && p != null) {
            prevStrength = p.getCooledAttackStrength(0.0f);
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
