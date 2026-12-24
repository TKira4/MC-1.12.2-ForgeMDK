package com.imba.undyingarcana;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * The stage for the story: the camera, the dead man, the ghosts and lights that only this player's client knows of, and the
 * lullaby. Each line of a scene has a cue, "shot pose events"; {@link GuiStory} gives them as it goes along.
 *
 * The camera never leaves the player as far as the game is concerned: the view matrix is moved and the player's own look
 * is lent to the camera while a frame is drawn. All of it holds only while a live talk is on screen, so whatever closes
 * the screen (an attack, death, logging out) gives the view back.
 */
@SideOnly(Side.CLIENT)
public final class StoryStage {
    /** One cue for each step of StoryClient.SCRIPT; for a choice, what follows a "|" is played with the answer ("a:" one answer only). */
    static final String[][] CUES = {{
            "lantern stand corpse,hush", "over stand -", "close stand -|closel stand -", "wide sit -", "corpse sit stir", "rise sit groan",
            "face raise@ halt", "gone low@ leave", "close stand -", "sky sky -", "back stand hum"
        }, {
            "over stand hush", "low raise red", "ring raise@ king", "king raise@ split", "turn low@ morph", "profile away -|a:bier low@ -",
            "mid stand empty", "close stand normal"
        }, {
            "close listen quiet,breath", "over stand -", "closel stand -|profile listen breath", "wisp sky wisp", "home low@ home", "sitclose hum tune",
            "sitclose sit homeless|profile sit -", "wide sit -", "sitclose sitlook -|closel stand -", "high stand hum"
        }, {
            "wide sit hush,kindle", "close stand -", "=1.6,1.2,6.9>1.1,1.5,6.0/0.2,1.5,2>0,2.2,-1/58>62/8 raise@ gate", "over stand -|closel stand -",
            "=-0.7,1.7,6.6>-1.15,1.65,5.0/-2.2,1.3,-1>-3.8,1.15,-1/56>48/8 raise@ street", "=-0.8,1.35,1.8>0,1.25,0.8/1.6,0.9,-2.6>1.7,0.9,-2.8/46>38/8 stand@ -",
            "closel stand -|profile away -", "=0.9,1.9,6.7>0.6,2.3,7.5/0,1.1,-1>0,1,-2/54>58/8 stand@ bow", "close low -", "high stand normal,hum"
        }, {
            "wide sit hush", "sitclose sitlook -", "sitclose sit -|profile sitlook -", "sitclose hum tune",
            "=2.1,1.2,0.9>1.4,1.1,0/0.1,1,-2.5>0.2,1.05,-2.4/46>40/10 stand singing", "=0.9,1.35,-1.1>-0.3,2.5,-0.3/0,1,-2.5>-1.7,0.6,-3/44>50/7 stand -",
            "sitclose sitlook normal|profile sit -", "sitclose hum lastnote", "profile sit -", "high sit hush"
        }, {
            "wide sit hush", "=2.6,1.0,8.6>2.2,1.3,7.6/0,1.6,3>-0.3,3.4,0/60>66/9 sit oak", "sitclose sit -|profile sit -",
            "=1.6,0.8,3.2>0.9,0.75,2.5/-0.1,0.6,0.1>-0.1,0.55,0.1/44>40/9 stand sapling", "=2.0,0.7,3.6>4.6,2.4,11.5/0,0.7,0.5>0.6,3.4,1.5/48>72/7 sit@ grown",
            "sitclose sitlook -|sitclose sit -", "sitclose sit -", "profile sitlook -", "sitclose sit -|a:sitclose sitlook -", "high sit hum"
        }, {
            "=1.7,4.0,6.4>1.3,1.7,5.2/0,0.6,0>0,1.15,1.6/60>50/8 stand ten,hush", "=0.8,1.55,3.9>0.65,1.55,3.6/0,1.4,1.9>0,1.43,1.9/40>38/8 stand -|=-0.95,1.5,3.8>-0.8,1.5,3.5/0,1.4,1.9>0,1.42,1.9/38>35/8 aside name",
            "=2.3,2.5,2.9>1.5,1.7,1.7/0,0.7,-0.2>0,0.5,-0.05/54>44/9 stand king", "=2.3,1.55,-2.0>2.0,1.45,-1.2/0.95,1.25,1.2>0.95,1.3,1.5/52>44/8 stand unseen",
            "=0.7,1.5,-0.3>0.1,1.3,-0.9/-0.6,0.95,-2.8>-0.75,0.9,-2.8/54>48/9 stand father", "=1.7,1.1,4.6>2.2,0.8,5.3/0,1.5,1.9>0,3.0,0.2/50>66/9 sky rise",
            "=0.8,1.55,3.9>0.65,1.55,3.6/0,1.4,1.9>0,1.43,1.9/40>38/8 low -|=-0.95,1.5,3.8>-0.8,1.5,3.5/0,1.4,1.9>0,1.42,1.9/38>35/8 stand -",
            "=1.7,0.7,5.2>1.4,0.9,4.4/0,1.6,-7>0,1.7,-2.5/46>54/9 stand comes"
        }, {
            "=-1.9,1.3,3.1>-1.4,1.1,2.6/0.15,0.8,0>0.0,0.83,0/48>43/10 sit hill", "=-1.0,1.0,1.9>-0.85,0.98,1.65/-0.45,0.88,0>-0.45,0.9,0/42>38/10 sit -|=0.55,1.05,2.1>0.45,1.0,1.8/-0.4,0.88,0>-0.4,0.9,0/40>37/9 sit beside",
            "=0.2,2.5,-5.4>0.2,2.0,-4.2/0.2,0.35,4>0.2,0.4,6/60>56/12 sit east", "=0.2,1.95,-4.0>0.2,1.6,-3.2/0.2,0.6,6>0.2,1.2,8/56>58/12 sit sunrise",
            "=0.45,1.12,2.4>0.2,1.08,2.1/-0.4,0.88,0>-0.42,0.9,0/42>38/9 sit warm", "=0.2,1.9,-3.9>0.2,1.75,-3.4/0.15,0.7,4>0.15,0.8,5/54>56/6 sit goes"
        }, {
            "va stand child", "vb stand ninth", "vc stand lord", "vd stand hand", "ve stand sick"
        }};
    /** From here on the scenes are memories, one for each of the keepers. */
    static final int VISION = Story.COUNT;
    static final int BLUE = 0x9FD0FF, PALE = 0xE8F0FF, SICK = 0xB8E89A, WARM = 0xFFB454, RED = 0xFF5038;
    /** Who stood around the king: as they were, and what they became. The last place stayed empty. */
    private static final String[][] TEN = {{"npc/healer", "boss/plague_mother"}, {"npc/guard", "boss/bone_colossus"}, {"npc/physician", "boss/frost_lich"},
        {"npc/smith", "boss/infernal_brute"}, {"npc/queen", "boss/crimson_matriarch"}, {"npc/captain", "boss/thunder_warden"}, {"npc/rider", "boss/gale_sovereign"},
        {"npc/scribe", "boss/mirror_lich"}, {"npc/herald", "boss/fallen_seraph"}};
    /** The queen would not leave her song that night, and the king's brother was still on his way home: their places stayed empty too. */
    private static boolean away(int keeper) {
        return keeper == 4 || keeper == 6;
    }


    /**
     * The lullaby in 3/4, as steps above F sharp and lengths in beats, with the chord under each bar. Nell knows the first
     * KNOWN notes. The queen knows more, up to one note before the end: nobody remembers that one until the very last scene.
     */
    static final int KNOWN = 12;
    private static final int REFRAIN = 6;
    static final int[][] TUNE = {{12, 2}, {15, 1}, {17, 3}, {15, 2}, {12, 1}, {10, 3}, {8, 2}, {10, 1}, {12, 2}, {15, 1}, {10, 2}, {7, 1},
        {12, 2}, {15, 1}, {17, 3}, {15, 2}, {12, 1}, {10, 3}};
    private static final int[][] CHORDS = {{5, 12, 17}, {1, 8, 13}, {8, 12, 15}, {3, 10, 15}, {1, 8, 13}, {8, 12, 15}, {0, 7, 12},
        {5, 12, 17}, {1, 8, 13}, {8, 12, 15}, {3, 10, 15}};
    static final float BEAT = 0.52f;
    /** The note that nobody remembers: heard once, when she is no longer there to hear it. */
    private static final int LAST = 8;
    private static final int[] LAST_CHORD = {8, 12, 15};

    /** Someone on stage. */
    static final class Actor {
        final String was;
        String is;
        double x, y, z;
        float yaw, size = 1.0f;
        int tint = BLUE;
        private float[] a, b;
        private float from, over = 0.01f;
        private float dim, shown, since, fade = 0.01f;
        float walk, walkFrom, morph = Float.MAX_VALUE;
        /** A bone that is not shown, and a straight way it moves while its time runs. */
        String hide;
        private Vec3d drift = Vec3d.ZERO;
        private float driftFrom, driftTo;

        Actor(String geo, Vec3d at, float yaw, String pose) {
            this.was = this.is = geo;
            this.x = at.x;
            this.y = at.y;
            this.z = at.z;
            this.yaw = yaw;
            this.a = this.b = StoryPose.get(pose);
        }

        void to(String pose, float delay, float seconds) {
            this.a = this.pose();
            this.b = StoryPose.get(pose);
            this.from = now + delay;
            this.over = seconds;
        }

        float[] pose() {
            return StoryPose.mix(this.a, this.b, (now - this.from) / this.over);
        }

        Actor show(float alpha, float delay, float seconds) {
            this.dim = this.alpha();
            this.shown = alpha;
            this.since = now + delay;
            this.fade = seconds;
            return this;
        }

        /** Moves by this much within so many seconds. */
        Actor move(Vec3d by, float delay, float seconds) {
            this.drift = by.scale(1.0 / seconds);
            this.driftFrom = now + delay;
            this.driftTo = now + delay + seconds;
            return this;
        }

        /** Turns into somebody else. */
        void become(String geo, float delay) {
            this.is = geo;
            this.morph = now + delay;
        }

        float alpha() {
            return this.dim + (this.shown - this.dim) * StoryPose.smooth((now - this.since) / this.fade);
        }

        Vec3d at(double up) {
            return new Vec3d(this.x, this.y + up, this.z);
        }
    }

    /** A light that travels through its points, then rests on the last until it goes out. */
    static final class Light {
        final Vec3d[] path;
        final float from, over, rest, size;
        final int color;

        Light(int color, float size, float delay, float seconds, float rest, Vec3d... path) {
            this.color = color;
            this.size = size;
            this.from = now + delay;
            this.over = seconds;
            this.rest = rest;
            this.path = path;
        }

        Vec3d at(float t) {
            float u = StoryPose.smooth((t - this.from) / this.over) * (this.path.length - 1);
            int i = Math.min(this.path.length - 2, (int) u);
            if (i < 0) {
                return this.path[0];
            }
            Vec3d p0 = this.path[Math.max(0, i - 1)], p1 = this.path[i], p2 = this.path[i + 1], p3 = this.path[Math.min(this.path.length - 1, i + 2)];
            double f = u - i, f2 = f * f, f3 = f2 * f;
            return p1.scale(2.0).add(p2.subtract(p0).scale(f)).add(p0.scale(2.0).subtract(p1.scale(5.0)).add(p2.scale(4.0)).subtract(p3).scale(f2))
                    .add(p1.scale(3.0).subtract(p0).subtract(p2.scale(3.0)).add(p3).scale(f3)).scale(0.5);
        }
    }

    private static boolean on;
    private static int scene;
    private static EntityNell nell;
    private static long begun;
    static float now;
    private static float last;
    /** Nell's place and the stage beyond her, each with the direction that is "forward" there. */
    private static Vec3d home, homeF;
    static Vec3d stage, stageF;
    private static double apart;
    static final List<Actor> CAST = new ArrayList<Actor>();
    static final List<Light> LIGHTS = new ArrayList<Light>();
    private static Actor dead, king, midwife, child;
    /** The place drawn instead of the world, the key of its name, and since when it comes out of the dark. */
    static StorySet place;
    static String placeName = "";
    private static String placeKey = "";
    private static float cut;
    private static boolean nellThere, seated;
    /** Where the player stands on stage, or null. */
    private static Vec3d playerAt;
    /** How far the day is on the hill: from, to, since when, for how long; and where the seated player looks. */
    private static float dayA, dayB, dayFrom, dayOver, daySet, headA, headB, headFrom;
    private static float[] poseA, poseB;
    private static float poseFrom, turn, turnTo;
    private static boolean quiet;
    // the shot: from, to, looked at from, to
    private static Vec3d camA = Vec3d.ZERO, camB = Vec3d.ZERO, lookA = Vec3d.ZERO, lookB = Vec3d.ZERO, cam = Vec3d.ZERO, look = Vec3d.ZERO;
    private static float fovA, fovB, fov, shotFrom, shotOver, camYaw, camPitch;
    private static Light followed;
    private static int side = 1;
    /** Shots of Nell alone, which can be taken from closer. */
    private static final List<String> NEAR = java.util.Arrays.asList("closel", "profile", "over", "sitclose", "high", "sky");
    // the player's own look, while the camera has it
    private static boolean lent;
    private static int person;
    private static final float[] OWN = new float[4];
    private static final List<float[]> NOTES = new ArrayList<float[]>();
    private static final FloatBuffer MATRIX = GLAllocation.createDirectFloatBuffer(16);
    private static final float[] VIEW = new float[16];
    /** Where Nell's lantern is, seen from the camera, and whether it was drawn in this frame. */
    private static final float[] LAMP = new float[3];
    private static boolean lampSeen;

    /** True while a live talk or a memory is on screen. */
    static boolean active() {
        GuiScreen s = Minecraft.getMinecraft().currentScreen;
        return on && s instanceof GuiStory && ((GuiStory) s).live();
    }

    // ------------------------------------------------------------------------------------------ the scenes

    /** Sets up for a talk with Nell. */
    static void begin(int which, EntityNell who) {
        EntityPlayer p = Minecraft.getMinecraft().player;
        reset(which);
        nell = who;
        home = who.getPositionVector();
        homeF = flat(p.getPositionVector().subtract(home));
        enter(graves(), "graves", BY_GRAVE);
        poseA = poseB = StoryPose.get("stand");
    }

    /** Sets up for a memory at the place where a boss fell. */
    static void begin(int which, Vec3d at) {
        EntityPlayer p = Minecraft.getMinecraft().player;
        reset(which);
        stage = home = at;
        stageF = homeF = flat(p.getPositionVector().subtract(at));
        apart = 2.0;
        poseA = poseB = StoryPose.get("stand");
    }

    /** Where she waits, as it is by now: the first grave filled, and a fire once there was wood for one. */
    private static StorySet graves() {
        return StoryPlaces.graves(false, scene >= Story.BREATH, GuiStory.fact(Story.WOOD));
    }

    private static void reset(int which) {
        end();
        on = true;
        scene = which;
        begun = System.nanoTime();
        now = last = 0.0f;
        Minecraft.getMinecraft().getSoundHandler().stop("", SoundCategory.MUSIC);
    }

    static void end() {
        on = false;
        nell = null;
        CAST.clear();
        LIGHTS.clear();
        NOTES.clear();
        LATER.clear();
        dead = king = midwife = child = null;
        StoryVision.home = null;
        followed = null;
        if (place != null) {
            place.free();
            place = null;
        }
        cut = -9.0f;
        nellThere = seated = false;
        playerAt = null;
        dayOver = 0.0f;
        turn = turnTo = 0.0f;
        placeName = placeKey = "";
        quiet = false;
    }

    /** How far in front of the middle Nell sits among the graves, and how far from her the player stands. */
    private static final double BY_GRAVE = 4.4, NEAR_HER = 3.0;

    /** Goes to a place through the dark; Nell stands so far in front of its middle, or is not there. */
    static void enter(StorySet s, String name, double nellAt) {
        if (place != null) {
            place.free();
        }
        place = s;
        placeName = name.equals(placeKey) ? "" : name;
        placeKey = name;
        cut = now;
        Vec3d mid = home;
        stage = mid;
        stageF = homeF;
        nellThere = nell != null && nellAt > 0.0;
        playerAt = null;
        seated = false;
        dayOver = 0.0f;
        if (nellThere) {
            home = s(0.0, 0.0, nellAt);
            apart = NEAR_HER;
        }
        if (nellThere && nellAt == BY_GRAVE) {
            playerAt = home.add(homeF.scale(apart));
        }
        CAST.clear();
        LIGHTS.clear();
        turn = turnTo = 0.0f;
    }

    /** Whether the player is drawn sitting. */
    static boolean sits(Entity e) {
        return lent && seated && e == Minecraft.getMinecraft().player;
    }

    /** Lets the day on the hill go on to this point. */
    private static void day(float to, float seconds) {
        dayA = dayOver > 0.0f ? today() : to;
        dayB = to;
        dayFrom = now;
        dayOver = seconds;
        daySet = -1.0f;
    }

    private static float today() {
        return dayA + (dayB - dayA) * MathHelper.clamp((now - dayFrom) / dayOver, 0.0f, 1.0f);
    }

    /** The seated player turns the head, in degrees to the right. */
    private static void head(float to) {
        headA = headNow();
        headB = to;
        headFrom = now;
    }

    private static float headNow() {
        return headA + (headB - headA) * StoryPose.smooth((now - headFrom) / 1.4f);
    }

    /** The same place in another state: whoever is there stays. */
    static void swap(StorySet s) {
        place.free();
        place = s;
    }

    /** Seconds since the last change of place. */
    static float since() {
        return now - cut;
    }

    /** Plays the cue of a step; with an answer given, the part of the cue that belongs to it. */
    static void cue(int step, String picked) {
        if (on && scene > VISION) {
            StoryVision.play(scene - VISION, step);
            return;
        }
        if (!on || step >= CUES[scene].length) {
            return;
        }
        String[] parts = CUES[scene][step].split("\\|");
        String c = parts[0];
        if (picked != null) {
            if (parts.length < 2 || parts[1].indexOf(':') == 1 && !parts[1].startsWith(picked)) {
                return;
            }
            c = parts[1].substring(parts[1].indexOf(':') + 1);
        }
        String[] w = c.split(" ");
        for (String e : w[2].split(",")) {
            event(e);
        }
        boolean there = w[1].endsWith("@");
        poseA = nellPose();
        poseB = StoryPose.get(there ? w[1].substring(0, w[1].length() - 1) : w[1]);
        poseFrom = now;
        turnTo = there ? toStage() : 0.0f;
        shot(w[0]);
    }

    /** Degrees Nell must turn from facing the player to face the stage. */
    private static float toStage() {
        return MathHelper.wrapDegrees(yaw(stage.subtract(home)) - yaw(homeF));
    }

    static float[] nellPose() {
        return StoryPose.mix(poseA, poseB, (now - poseFrom) / 0.9f);
    }

    static Actor add(String geo, Vec3d at, float yaw, String pose) {
        Actor a = new Actor(geo, at, yaw, pose);
        CAST.add(a);
        return a;
    }

    private static void event(String e) {
        switch (e) {
            case "hush":
                sound(SoundEvents.BLOCK_NOTE_CHIME, 0.35f, 0.5f);
                break;
            case "corpse":
                dead = add("zombie/walker", stage, yaw(stageF) + 24.0f, "dead").show(1.0f, 0.0f, 0.01f);
                break;
            case "stir":
                sound(SoundEvents.BLOCK_GRAVEL_STEP, 0.5f, 0.6f);
                break;
            case "groan":
                dead.to("propped", 0.7f, 1.6f);
                Actor d = dead;
                later(2.5f, () -> d.to("crouch", 0.0f, 1.1f));
                later(3.8f, () -> d.to("undead", 0.0f, 1.3f));
                later(0.6f, () -> sound(SoundEvents.ENTITY_ZOMBIE_AMBIENT, 0.55f, 0.55f));
                later(2.6f, () -> sound(SoundEvents.BLOCK_GRAVEL_STEP, 0.7f, 0.7f));
                later(4.0f, () -> sound(SoundEvents.ENTITY_ZOMBIE_AMBIENT, 0.7f, 0.7f));
                break;
            case "halt":
                skip();
                dead.yaw = yaw(stageF);
                dead.to("undead", 0.0f, 0.6f);
                later(1.6f, () -> dead.to("lost", 0.0f, 1.8f));
                later(0.3f, () -> sound(SoundEvents.BLOCK_NOTE_BELL, 0.35f, pitch(5)));
                break;
            case "leave":
                skip();
                dead.to("lost", 0.0f, 0.5f);
                dead.yaw = yaw(stageF.scale(-1.0));
                dead.walk = 0.62f;
                dead.walkFrom = now + 0.4f;
                dead.show(0.0f, 5.0f, 3.0f);
                for (int i = 0; i < 6; ++i) {
                    later(0.9f + i * 0.95f, () -> sound(SoundEvents.ENTITY_ZOMBIE_STEP, 0.28f, 0.7f));
                }
                break;
            case "red":
                enter(StoryPlaces.graves(true, false, false), "graves", BY_GRAVE);
                cut = now - 0.8f;
                sound(ModSounds.EVENTS.get("eclipse_horn"), 0.5f, 0.7f);
                break;
            case "king":
                enter(StoryPlaces.vault(), "vault", StoryPlaces.DOOR);
                for (int i = 0; i < TEN.length; ++i) {
                    double r = Math.PI * 2.0 * (i + 1) / 10.0;
                    Vec3d at = s(Math.sin(r) * 3.6, 0.0, Math.cos(r) * 3.6);
                    Actor a = add(TEN[i][0], at, yaw(stage.subtract(at)), "mourn").show(away(i) ? 0.0f : 1.0f, 0.0f, 0.01f);
                    a.tint = PALE;
                    if (i == 0) {
                        midwife = a;
                    }
                }
                Vec3d by = s(0.0, 0.0, -1.5);
                king = add("npc/osric", by, yaw(stage.subtract(by)), "kneel").show(1.0f, 0.0f, 0.01f);
                king.tint = PALE;
                sound(SoundEvents.BLOCK_NOTE_HARP, 0.5f, pitch(0));
                later(1.2f, () -> sound(SoundEvents.BLOCK_NOTE_HARP, 0.5f, pitch(1)));
                break;
            case "split":
                king.to("arise", 0.4f, 1.6f);
                sound(ModSounds.EVENTS.get("magic_light"), 0.4f, 0.6f);
                LIGHTS.add(new Light(PALE, 1.1f, 0.6f, 1.6f, 0.2f, stage.addVector(0.0, 0.8, 0.0), stage.addVector(0.0, 2.6, 0.0), king.at(3.0)));
                for (int i = 0; i < 10; ++i) {
                    double r = Math.PI * 2.0 * (i + 1) / 10.0;
                    // the tenth finds nobody: it drops to the ground and stays there; others fly off to whom they are meant for
                    Vec3d to = away(i) ? king.at(3.0).add(s(Math.sin(r) * 16.0, 11.0, Math.cos(r) * 16.0).subtract(stage)) : i < TEN.length ? CAST.get(CAST.indexOf(midwife) + i).at(1.15) : s(0.0, 0.0, 3.6).addVector(0.0, 0.2, 0.0);
                    Vec3d top = king.at(3.0);
                    LIGHTS.add(new Light(i < TEN.length ? PALE : RED, 0.42f, 2.4f + i * 0.09f, 1.7f, i < TEN.length ? 0.8f : 60.0f, top,
                            top.add(s(Math.sin(r) * 2.0, 1.1, Math.cos(r) * 2.0).subtract(stage)), to));
                }
                later(2.4f, () -> sound(ModSounds.EVENTS.get("obelisk_chime"), 0.5f, 0.8f));
                break;
            case "morph":
                skip();
                king.show(0.0f, 0.0f, 0.01f);
                for (int i = 0; i < TEN.length; ++i) {
                    Actor a = CAST.get(CAST.indexOf(midwife) + i);
                    if (away(i)) {
                        continue;
                    }
                    a.is = TEN[i][1];
                    a.morph = now + 0.7f + i * 0.5f;
                    a.to("still", 0.7f + i * 0.5f, 0.8f);
                    LIGHTS.add(new Light(RED, 1.0f, 0.55f + i * 0.5f, 0.3f, 0.25f, a.at(1.2), a.at(1.3)));
                    StorySet.Lamp candle = place.lamps.get(i);
                    later(0.7f + i * 0.5f, () -> {
                        place.light(candle, false);
                        sound(SoundEvents.BLOCK_NOTE_BASEDRUM, 0.6f, 0.5f);
                    });
                }
                break;
            case "empty":
                skip();
                for (Actor a : CAST) {
                    if (a != midwife) {
                        a.show(0.0f, 0.0f, 0.01f);
                    }
                }
                LIGHTS.clear();
                // one candle more, for the one she speaks of
                for (int i = 0; i < 10; ++i) {
                    place.light(place.lamps.get(i), i == 0);
                }
                midwife.is = midwife.was;
                midwife.morph = Float.MAX_VALUE;
                midwife.to("still", 0.0f, 1.0f);
                break;
            case "normal":
                enter(graves(), "graves", BY_GRAVE);
                break;
            case "quiet":
                quiet = true;
                break;
            case "breath":
                sound(SoundEvents.ENTITY_PLAYER_BREATH, 0.5f, 0.6f);
                break;
            case "wisp":
                quiet = false;
                Vec3d over = n(0.9, 1.9, apart + 1.0);
                followed = new Light(BLUE, 0.55f, 0.2f, 5.5f, 1.2f, over, n(0.7, 1.4, apart * 0.6), n(0.45, 1.65, 0.75), n(-0.5, 1.8, 0.2), n(-0.4, 2.3, -1.4),
                        stage.addVector(0.0, 4.5, 0.0), stage.addVector(0.0, 9.0, 0.0));
                LIGHTS.add(followed);
                sound(SoundEvents.ENTITY_PLAYER_BREATH, 0.45f, 0.75f);
                later(1.0f, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.3f, pitch(12)));
                later(1.6f, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.3f, pitch(15)));
                later(2.2f, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.35f, pitch(17)));
                break;
            case "home":
                skip();
                boolean sick = GuiStory.fact(Story.ALT);
                if (!sick && StoryVision.healed((GuiStory.facts() >> Story.FIRST & 15) - 1)) {
                    break;
                }
                enter(StoryPlaces.house(sick ? StoryPlaces.MORNING : StoryPlaces.FAMILY), sick ? "morning" : "family", 0.0);
                LIGHTS.add(new Light(BLUE, 0.55f, 0.6f, 3.4f, 0.4f, s(-4.6, 2.2, 1.5), s(-2.2, 2.3, 1.4), s(0.6, 2.0, 0.6), s(0.0, 0.85, -0.2)));
                Actor lies = add(sick ? "npc/child" : "npc/smith", s(0.0, 0.42, sick ? 0.1 : 0.85), yaw(stageF), "asleep").show(1.0f, 0.0f, 0.01f);
                lies.size = sick ? 0.55f : 0.92f;
                add("npc/farmer", s(1.0, 0.0, -0.75), yaw(stageF.rotateYaw(1.3f)), "tend").show(1.0f, 0.0f, 0.01f);
                add("npc/archer", s(-1.05, 0.0, 0.1), yaw(stageF.rotateYaw(-1.5708f)), "kneel").show(1.0f, 0.0f, 0.01f);
                Actor small = add("npc/child", s(-1.0, 0.0, 1.15), yaw(stageF.rotateYaw(-2.1f)), "mourn").show(1.0f, 0.0f, 0.01f);
                small.size = 0.62f;
                if (sick) {
                    lies.to("wake", 4.0f, 1.8f);
                }
                later(3.8f, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.4f, pitch(17)));
                break;
            case "ten":
                enter(StoryPlaces.room(1023, false, false, false, false), "room", 1.9);
                playerAt = s(0.0, 0.0, 3.95);
                break;
            case "name":
                for (int i = 0; i < 3; ++i) {
                    int k = TUNE[i][0];
                    later(0.4f + i * 0.7f, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.35f, pitch(k)));
                }
                break;
            case "homeless":
                break;
            case "tune":
                enter(graves(), "graves", BY_GRAVE);
                lullaby(0, KNOWN, 1.0f, true);
                break;
            case "hum":
                lullaby(0, 4, 0.6f, false);
                break;
            case "lastnote":
                // the queen's end once more, and then nothing where the last note should be
                lullaby(TUNE.length - 3, TUNE.length, 0.7f, false);
                break;
            case "child":
                enter(StoryPlaces.house(StoryPlaces.WINTER), "winter", 0.0);
                child = add("npc/child", s(0.0, 0.42, 0.1), yaw(stageF), "asleep").show(1.0f, 0.0f, 0.01f);
                child.size = 0.55f;
                child.tint = SICK;
                midwife = add("npc/healer", s(-1.0, 0.0, 0.05), yaw(stageF.rotateYaw(-1.5708f)), "tend").show(1.0f, 0.0f, 0.01f);
                midwife.tint = PALE;
                for (int i = 0; i < 3; ++i) {
                    later(0.5f + i * 1.7f, () -> sound(SoundEvents.ENTITY_PLAYER_BREATH, 0.4f, 1.6f));
                }
                break;
            case "ninth":
                skip();
                child.show(0.25f, 0.3f, 2.5f);
                midwife.to("grief", 0.6f, 1.8f);
                LIGHTS.add(new Light(SICK, 0.35f, 0.4f, 3.0f, 0.0f, child.at(0.3), child.at(1.6), child.at(3.4)));
                sound(SoundEvents.BLOCK_NOTE_HARP, 0.45f, pitch(5));
                later(0.9f, () -> sound(SoundEvents.BLOCK_NOTE_HARP, 0.4f, pitch(1)));
                later(1.8f, () -> sound(SoundEvents.BLOCK_NOTE_HARP, 0.35f, pitch(0)));
                break;
            default:
                if (!StoryVision.walk(e)) {
                    vision(e);
                }
        }
    }

    private static void vision(String e) {
        switch (e) {
            case "unseen":
                enter(StoryPlaces.vault(true), "vault_empty", 0.0);
                for (int i = 0; i < 10; ++i) {
                    place.light(place.lamps.get(i), false);
                }
                place.lamp(1.3, 0.9, 1.1, 5.5f, 0xFFD4A8, 0.85f, 0.0f);
                child = add("npc/nell", s(0.95, 0.0, 1.5), yaw(stageF.scale(-1.0)), "stand").show(1.0f, 0.0f, 0.01f);
                child.tint = 0xFFFFFF;
                Vec3d from = s(0.95, 0.0, -1.5);
                king = add("npc/osric", from, yaw(stageF), "lost").show(1.0f, 0.0f, 0.01f);
                king.tint = PALE;
                king.walk = 0.95f;
                king.walkFrom = now + 1.3f;
                // straight through her
                Actor she = child;
                later(3.6f, () -> {
                    sound(SoundEvents.BLOCK_NOTE_CHIME, 0.3f, 0.6f);
                    she.to("low", 0.4f, 1.6f);
                });
                for (int i = 0; i < 6; ++i) {
                    later(1.4f + i * 0.62f, () -> sound(SoundEvents.BLOCK_STONE_STEP, 0.3f, 0.7f));
                }
                break;
            case "father":
                enter(StoryHalls.nursery(StoryHalls.COLD), "cold", 0.0);
                Vec3d bed = s(-0.35, 0.0, -2.7);
                king = add("npc/osric", bed, yaw(s(-1.7, 0.0, -3.1).subtract(bed)), "tend").show(1.0f, 0.0f, 0.01f);
                king.tint = PALE;
                king.to("kneel", 3.4f, 2.6f);
                sound(SoundEvents.BLOCK_NOTE_HARP, 0.4f, pitch(12));
                later(0.9f, () -> sound(SoundEvents.BLOCK_NOTE_HARP, 0.35f, pitch(8)));
                later(1.8f, () -> sound(SoundEvents.BLOCK_NOTE_HARP, 0.35f, pitch(5)));
                break;
            case "rise":
                enter(StoryPlaces.room(1023, false, false, false, false), "room", 1.9);
                playerAt = s(0.0, 0.0, 3.95);
                for (int i = 0; i < 10; ++i) {
                    double r = Math.PI * 2.0 * (i + 1) / 10.0;
                    Vec3d at = s(Math.sin(r) * 5.0, 1.45, Math.cos(r) * 5.0);
                    LIGHTS.add(new Light(StoryVision.GLOW[i], 0.5f, 0.5f + i * 0.14f, 4.6f, 0.5f, at, s(Math.sin(r + 0.5) * 3.6, 2.7, Math.cos(r + 0.5) * 3.6), s(Math.sin(r + 1.2) * 1.6, 4.2, Math.cos(r + 1.2) * 1.6), s(0.0, 7.5, 0.0)));
                    int k = i;
                    later(0.6f + i * 0.28f, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.22f, pitch(new int[]{5, 8, 12, 15, 17}[k % 5])));
                }
                // and one that has nowhere to go yet
                LIGHTS.add(new Light(BLUE, 0.42f, 2.6f, 2.6f, 60.0f, s(0.0, 0.6, 0.0), s(0.5, 1.6, 0.9), s(-0.3, 2.35, 1.95)));
                break;
            case "comes":
                enter(StoryPlaces.graves(false, true, false), "graves_night", 0.0);
                place.ambient = new float[]{0.33f, 0.35f, 0.49f};
                place.lamp(0.0, 1.5, -10.5, 9.0f, RED, 0.9f, 2.4f);
                place.low = 0x2C3858;
                place.high = 0x070A1A;
                Vec3d gate = s(0.0, 0.0, -8.6);
                king = add("boss/undying_king", gate, yaw(stageF), "undead").show(1.0f, 0.0f, 0.8f);
                king.size = 1.35f;
                king.tint = 0xFFFFFF;
                king.walk = 0.62f;
                king.walkFrom = now;
                sound(ModSounds.EVENTS.get("eclipse_horn"), 0.35f, 0.55f);
                for (int i = 0; i < 8; ++i) {
                    later(0.5f + i * 1.0f, () -> sound(SoundEvents.ENTITY_IRONGOLEM_STEP, 0.35f, 0.6f));
                }
                break;
            case "hill":
                enter(StoryHalls.dawn(), "dawn", 0.0);
                child = add("npc/nell", s(-0.5, 0.0, 0.0), yaw(stageF), "sitlow").show(1.0f, 0.0f, 0.01f);
                child.tint = 0xFFFFFF;
                // it stands between them, and will stay there
                child.hide = "lantern";
                place.from(0.22, 0.0, 0.62, 12.0, 0.0, 0.0);
                StoryPlaces.lantern(place, 0.0, 0.0, 0.0, 0.0);
                place.lamp(0.22, 0.2, 0.62, 3.4f, WARM, 0.62f, 0.55f);
                playerAt = s(0.78, 0.0, -0.05);
                seated = true;
                headA = headB = -6.0f;
                day(0.0f, 1.0f);
                day(0.16f, 18.0f);
                sound(ModSounds.EVENTS.get("magic_wind"), 0.16f, 0.8f);
                break;
            case "beside":
                child.to("sitbeside", 0.0f, 1.0f);
                head(-38.0f);
                break;
            case "east":
                skip();
                child.to("sitfar", 0.3f, 1.4f);
                head(0.0f);
                day(0.42f, 11.0f);
                lullaby(0, REFRAIN, 0.5f, true);
                break;
            case "sunrise":
                day(0.8f, 11.0f);
                lullaby(REFRAIN, TUNE.length, 0.8f, true);
                break;
            case "warm":
                day(0.9f, 6.0f);
                child.to("warm", 0.0f, 1.2f);
                head(-30.0f);
                break;
            case "goes":
                skip();
                day(1.0f, 7.0f);
                child.to("sitfar", 0.0f, 1.2f);
                child.show(0.0f, 0.5f, 3.0f);
                for (int i = 0; i < 16; ++i) {
                    double r = i * 2.39996, out = 0.1 + i % 4 * 0.09;
                    Vec3d at = child.at(0.15 + i % 6 * 0.17).addVector(Math.sin(r) * out, 0.0, Math.cos(r) * out);
                    LIGHTS.add(new Light(i % 3 == 0 ? WARM : PALE, 0.13f, 0.6f + i * 0.13f, 3.4f, 0.2f, at, at.add(s(-0.1, 0.8, 0.9).subtract(stage)), at.add(s(0.2, 1.9, 3.0).subtract(stage))));
                }
                lullaby(TUNE.length - 3, TUNE.length, 0.7f, false);
                head(-42.0f);
                later(4.3f, () -> {
                    // the end of the song
                    view("=-0.5,0.62,-1.35>-0.35,0.55,-1.0/0.4,0.45,2.0>0.35,0.55,2.5/58>54/6");
                    head(-12.0f);
                    for (int c : LAST_CHORD) {
                        sound(SoundEvents.BLOCK_NOTE_HARP, 0.24f, pitch(c));
                    }
                    sound(SoundEvents.BLOCK_NOTE_FLUTE, 0.42f, pitch(LAST));
                    sound(SoundEvents.BLOCK_NOTE_CHIME, 0.2f, pitch(LAST));
                });
                break;
            case "lord":
                skip();
                Vec3d at0 = s(-1.25, 0.0, -1.7);
                king = add("npc/osric", at0, yaw(midwife.at(0.0).subtract(at0)), "still").show(1.0f, 0.0f, 0.01f);
                king.tint = PALE;
                sound(SoundEvents.BLOCK_WOODEN_DOOR_CLOSE, 0.35f, 0.7f);
                sound(SoundEvents.BLOCK_NOTE_HARP, 0.5f, pitch(0));
                later(0.9f, () -> sound(SoundEvents.BLOCK_NOTE_HARP, 0.45f, pitch(1)));
                break;
            case "hand":
                midwife.to("take", 0.5f, 1.6f);
                Vec3d m = midwife.at(1.1), k = king.at(1.7);
                king.to("give", 0.2f, 1.2f);
                midwife.yaw = yaw(king.at(0.0).subtract(midwife.at(0.0)));
                LIGHTS.add(new Light(SICK, 0.55f, 1.2f, 2.4f, 1.0f, k, k.add(m).scale(0.5).addVector(0.0, 0.5, 0.0), m));
                later(1.2f, () -> sound(ModSounds.EVENTS.get("obelisk_chime"), 0.4f, 0.6f));
                break;
            case "sick":
                skip();
                king.show(0.0f, 0.0f, 0.01f);
                place.ambient = new float[]{0.25f, 0.31f, 0.24f};
                place.stale();
                midwife.is = "boss/plague_mother";
                midwife.morph = now + 1.2f;
                midwife.yaw = yaw(stageF);
                midwife.to("still", 0.0f, 1.5f);
                LIGHTS.add(new Light(SICK, 1.2f, 1.0f, 0.4f, 0.4f, midwife.at(1.2), midwife.at(1.4)));
                child.show(1.0f, 0.0f, 0.4f);
                child.to("wake", 0.6f, 1.8f);
                // every bed is taken again
                for (int i = 0; i < StoryPlaces.BEDS.length; ++i) {
                    double[] b = StoryPlaces.BEDS[i];
                    double in = b[0] < 0.0 ? 1.0 : -1.0;
                    Actor a = add("npc/child", s(b[0] + in * 0.1, 0.42, b[1]), yaw(in(Vec3d.ZERO, stageF, in, 0.0, 0.0)), "asleep").show(1.0f, 1.4f + i * 0.35f, 0.9f);
                    a.size = 0.5f + (i * 3 % 4) * 0.04f;
                    a.tint = SICK;
                    if (i % 3 != 2) {
                        a.to("wake", 2.4f + i * 0.35f, 1.8f);
                    }
                    later(1.8f + i * 0.45f, () -> sound(SoundEvents.ENTITY_PLAYER_BREATH, 0.3f, 1.5f));
                }
                lullaby(0, 4, 0.5f, true);
                break;
            default:
        }
    }

    // ------------------------------------------------------------------------------------------ time and sound

    private static final List<Object[]> LATER = new ArrayList<Object[]>();

    static void later(float seconds, Runnable r) {
        LATER.add(new Object[]{now + seconds, r});
    }

    /** Things still to come belong to the line before: the next one starts from a clean table. */
    static void skip() {
        LATER.clear();
    }

    static float pitch(int steps) {
        return (float) Math.pow(2.0, (steps - 12) / 12.0);
    }

    static void sound(SoundEvent s, float vol, float pitch) {
        if (s != null) {
            Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(s.getSoundName(), SoundCategory.RECORDS, vol, pitch, false, 0, ISound.AttenuationType.NONE, 0.0f, 0.0f, 0.0f));
        }
    }

    /** What the queen sings: she goes on where Nell no longer knows the tune. */
    static void refrain(float vol) {
        lullaby(REFRAIN, TUNE.length, vol, true);
    }

    private static void lullaby(int first, int end, float vol, boolean chords) {
        NOTES.clear();
        float t = now + 0.6f;
        int beats = 0;
        for (int i = 0; i < first; ++i) {
            beats += TUNE[i][1];
        }
        for (int i = first; i < end; ++i) {
            NOTES.add(new float[]{t, 0, TUNE[i][0], 0.42f * vol});
            NOTES.add(new float[]{t, 1, TUNE[i][0], 0.16f * vol});
            t += TUNE[i][1] * BEAT;
        }
        int bars = Math.round((t - now - 0.6f) / BEAT / 3.0f);
        for (int b = 0; chords && b < bars; ++b) {
            for (int k = 0; k < 3; ++k) {
                NOTES.add(new float[]{now + 0.6f + (b * 3 + k) * BEAT, 2, CHORDS[beats / 3 + b][k], 0.26f * vol});
            }
        }
    }

    private static void play() {
        for (int i = NOTES.size() - 1; i >= 0; --i) {
            float[] n = NOTES.get(i);
            if (n[0] <= now) {
                NOTES.remove(i);
                sound(n[1] == 0 ? SoundEvents.BLOCK_NOTE_FLUTE : n[1] == 1 ? SoundEvents.BLOCK_NOTE_CHIME : SoundEvents.BLOCK_NOTE_HARP, n[3], pitch((int) n[2]));
            }
        }
        for (Object[] l : new ArrayList<Object[]>(LATER)) {
            if ((Float) l[0] <= now && LATER.remove(l)) {
                ((Runnable) l[1]).run();
            }
        }
    }

    // ------------------------------------------------------------------------------------------ places

    private static Vec3d flat(Vec3d v) {
        Vec3d f = new Vec3d(v.x, 0.0, v.z);
        return f.lengthSquared() < 1.0e-4 ? new Vec3d(0.0, 0.0, 1.0) : f.normalize();
    }

    static float yaw(Vec3d v) {
        return (float) Math.toDegrees(Math.atan2(-v.x, v.z));
    }

    private static Vec3d in(Vec3d o, Vec3d f, double right, double up, double fwd) {
        return new Vec3d(o.x - f.z * right + f.x * fwd, o.y + up, o.z + f.x * right + f.z * fwd);
    }

    /** From Nell: to her right, up, toward the player. */
    private static Vec3d n(double right, double up, double fwd) {
        return in(home, homeF, right, up, fwd);
    }

    /** From the middle of the stage: right, up, toward Nell. */
    static Vec3d s(double right, double up, double fwd) {
        return in(stage, stageF, right, up, fwd);
    }

    // ------------------------------------------------------------------------------------------ the camera

    /**
     * A shot given in numbers, all from the middle of the stage: "=camera>camera/looked at>looked at/angle>angle/seconds",
     * each point as right, up, forward.
     */
    static void view(String v) {
        String[] p = v.substring(1).split("[>/]");
        followed = null;
        side = 1;
        set(point(p[0]), point(p[1]), point(p[2]), point(p[3]), Float.parseFloat(p[4]), Float.parseFloat(p[5]), Float.parseFloat(p[6]));
        shotFrom = now;
    }

    private static Vec3d point(String p) {
        String[] c = p.split(",");
        return s(Double.parseDouble(c[0]), Double.parseDouble(c[1]), Double.parseDouble(c[2]));
    }

    private static void shot(String name) {
        if (name.startsWith("=")) {
            view(name);
            return;
        }
        followed = "wisp".equals(name) ? followed : null;
        // from the side only the half of her face she turns to can be seen
        side = "profile".equals(name) ? -1 : 1;
        frame(name);
        double free = free();
        if (free < 0.75 && side < 0) {
            side = 1;
            frame(StoryPose.down(poseB) > 4.0f ? "sitclose" : "close");
        } else if (free < 0.75) {
            side = -1;
            frame(name);
            if (free() <= free) {
                side = 1;
                frame(name);
            }
            if (free() < 0.6 && NEAR.contains(name)) {
                // a wall in the way on both sides
                frame(StoryPose.down(poseB) > 4.0f ? "sitclose" : "close");
            }
        }
        shotFrom = now;
    }

    /** How much of the way from what is looked at to the camera is clear, at the start and the end of the move. */
    private static double free() {
        return Math.min(clip(lookA, camA).distanceTo(lookA) / camA.distanceTo(lookA), clip(lookB, camB).distanceTo(lookB) / camB.distanceTo(lookB));
    }

    private static Vec3d clip(Vec3d from, Vec3d to) {
        if (place != null) {
            Vec3d d = to.subtract(from);
            double len = d.lengthVector();
            for (double t = 0.05; t < len; t += 0.05) {
                Vec3d v = from.add(d.scale(t / len)).subtract(stage);
                if (place.solid(v.z * stageF.x - v.x * stageF.z, v.y, v.x * stageF.x + v.z * stageF.z)) {
                    return from.add(d.scale(Math.max(0.3, t - 0.25) / len));
                }
            }
            return to;
        }
        return to;
    }

    private static void set(Vec3d a, Vec3d b, Vec3d la, Vec3d lb, float fa, float fb, float seconds) {
        camA = a;
        camB = b;
        lookA = la;
        lookB = lb;
        fovA = fa;
        fovB = fb;
        shotOver = seconds;
    }

    private static void frame(String name) {
        double m = side, d = apart, low = StoryPose.down(poseB) * 0.05625;
        switch (name) {
            case "lantern":
                set(n(-0.15 * m, 0.8, 1.5), n(-0.45 * m, 1.5, 1.6), n(0.3, 0.5, 0.35), n(0.0, 1.47, 0.0), 36, 42, 5.5f);
                break;
            case "over":
                set(n(-0.85 * m, 1.75, d + 1.5), n(-0.8 * m, 1.7, d + 1.15), n(0.15 * m, 1.3, 0.0), n(0.1 * m, 1.35, 0.0), 48, 46, 7);
                break;
            case "close":
                set(n(0.6 * m, 1.55, 1.55), n(0.5 * m, 1.53, 1.3), n(0.0, 1.47, 0.0), n(0.0, 1.48, 0.0), 40, 38, 9);
                break;
            case "closel":
                set(n(-0.75 * m, 1.42, 1.45), n(-0.65 * m, 1.45, 1.25), n(0.0, 1.47, 0.0), n(0.0, 1.48, 0.0), 40, 38, 9);
                break;
            case "profile":
                set(n(1.75 * m, 1.6 - low, 0.75), n(1.6 * m, 1.6 - low, 0.85), n(0.0, 1.5 - low, 0.1), n(0.0, 1.52 - low, 0.1), 42, 39, 9);
                break;
            case "wide":
                // with what lies behind her
                set(n(3.1 * m, 1.5, d + 1.4), n(2.7 * m, 1.3, d + 1.0), n(-0.1 * m, 0.95, 0.5), n(-0.1 * m, 0.9, 0.5), 52, 50, 10);
                break;
            case "sitclose":
                set(n(0.75 * m, 1.0, 1.7), n(0.6 * m, 0.98, 1.4), n(0.0, 0.85, 0.05), n(0.0, 0.88, 0.05), 42, 38, 11);
                break;
            case "back":
                set(n(-0.75 * m, 1.7, -1.3), n(-0.9 * m, 1.85, -1.9), n(0.1, 1.45, d), n(0.1, 1.4, d), 48, 50, 9);
                break;
            case "low":
                set(n(0.8 * m, 0.45, 1.9), n(0.6 * m, 0.4, 1.6), n(0.1, 1.55, 0.0), n(0.15, 1.75, 0.0), 58, 60, 8);
                break;
            case "sky":
                set(n(0.5 * m, 1.35, 1.9), n(0.7 * m, 1.0, 2.6), n(0.0, 1.5, 0.0), n(0.0, 3.4, -2.5), 46, 62, 7);
                break;
            case "high":
                set(n(1.7 * m, 1.8, 3.4), n(3.8 * m, 5.6, 6.2), n(0.0, 1.2, 0.5), n(0.0, 0.9, 1.0), 46, 54, 11);
                break;
            case "corpse":
                set(n(0.95 * m, 1.25, 1.35), n(0.8 * m, 1.2, 1.0), s(0.7, 0.5, 0.4), s(0.9, 0.35, 0.0), 46, 42, 7);
                break;
            case "rise":
                set(s(1.0 * m, 0.5, -2.3), s(1.25 * m, 1.35, -2.5), n(0.0, 0.7, -1.4), n(0.0, 1.1, -1.2), 50, 48, 5);
                break;
            case "face":
                set(in(home, stageF, 3.7 * m, 1.35, -2.2), in(home, stageF, 3.3 * m, 1.4, -2.1), in(home, stageF, 0.0, 1.2, -2.1), in(home, stageF, 0.0, 1.25, -2.1), 52, 50, 8);
                break;
            case "gone":
                set(in(home, stageF, 0.85 * m, 1.75, 1.7), in(home, stageF, 1.0 * m, 1.9, 2.1), s(0.0, 1.2, 0.0), s(0.0, 1.1, -3.0), 46, 44, 9);
                break;
            case "ring":
                // first over her shoulder
                set(s(1.0 * m, 1.8, 7.9), s(0.5 * m, 4.3, 6.1), s(0.0, 1.15, 0.0), s(0.0, 0.7, 0.0), 54, 60, 9);
                break;
            case "king":
                set(s(-1.4 * m, 0.7, 2.2), s(-1.0 * m, 0.6, 2.8), s(0.0, 1.3, -1.5), s(0.0, 2.35, -1.5), 50, 64, 3.5f);
                break;
            case "turn":
                // from the middle, along the faces
                set(s(0.0, 1.75, 0.0), s(0.0, 1.55, 0.0), s(0.0, 1.35, 3.0), s(0.0, 1.35, 3.0), 58, 54, 7);
                break;
            case "bier":
                set(s(1.7 * m, 1.8, 1.8), s(1.4 * m, 1.5, 1.6), s(0.0, 0.5, 0.35), s(0.0, 0.5, 0.45), 44, 38, 8);
                break;
            case "mid":
                Vec3d f = flat(stage.subtract(midwife.at(0.0)));
                set(in(midwife.at(0.0), f, 0.7 * m, 1.35, 2.7), in(midwife.at(0.0), f, 0.5 * m, 1.4, 2.0), midwife.at(1.2), midwife.at(1.35), 46, 42, 8);
                break;
            case "wisp":
                set(n(1.9 * m, 1.35, 2.6), n(2.3 * m, 1.2, 3.0), n(0.0, 1.5, 0.5), n(0.0, 1.5, 0.5), 52, 58, 6);
                break;
            case "home":
                if (StoryVision.home != null) {
                    view(StoryVision.home);
                    break;
                }
                set(s(2.7 * m, 2.3, 3.2), s(1.5 * m, 1.55, 2.3), s(-0.2 * m, 0.9, -0.2), s(-0.1 * m, 0.65, -0.3), 54, 46, 8);
                break;
            case "va":
                set(s(2.3, 1.35, 1.7), s(1.7, 1.05, 1.35), s(-0.3, 0.7, 0.0), s(-0.4, 0.75, 0.0), 46, 42, 9);
                break;
            case "vb":
                set(s(0.75, 0.95, 1.05), s(0.6, 0.85, 0.9), s(-0.75, 0.9, 0.05), s(-0.7, 0.75, 0.05), 46, 42, 9);
                break;
            case "vc":
                set(s(1.3, 1.05, 1.7), s(1.1, 0.95, 1.35), s(-0.9, 0.8, -0.6), s(-1.1, 1.5, -1.6), 50, 56, 6);
                break;
            case "vd":
                set(s(2.2, 1.45, -0.4), s(1.75, 1.4, -0.5), s(-1.0, 1.25, -0.8), s(-1.0, 1.25, -0.8), 50, 48, 8);
                break;
            default:
                // the children
                set(s(0.5, 1.1, 2.4), s(0.0, 2.9, 4.1), s(0.0, 0.8, -0.5), s(0.0, 0.5, -0.9), 48, 72, 8);
        }
    }

    /** Where the camera is right now. */
    private static void aim() {
        float u = (now - shotFrom) / shotOver, k = StoryPose.smooth(u);
        Vec3d to = lookA.add(lookB.subtract(lookA).scale(k)), at = camA.add(camB.subtract(camA).scale(k));
        // after the move it still drifts a little
        double t = now * 0.6;
        at = at.addVector(Math.sin(t) * 0.02, Math.sin(t * 0.7 + 1.0) * 0.015, Math.cos(t * 0.8) * 0.02);
        if (followed != null) {
            Vec3d l = followed.at(now);
            to = u <= 0.001f ? l : look.add(l.subtract(look).scale(Math.min(1.0, (now - last) * 5.0)));
        } else if (scene == Story.MOON && camA.x == stage.x && camA.z == stage.z) {
            double a = Math.PI * 2.0 * (0.4 + 8.2 * Math.min(1.0f, u)) / 10.0;
            to = s(Math.sin(a) * 3.0, 1.25, Math.cos(a) * 3.0);
        }
        look = to;
        cam = clip(to, at);
        fov = fovA + (fovB - fovA) * k;
        Vec3d v = look.subtract(cam);
        camYaw = yaw(v);
        // the lower bar is the taller one: what is looked at belongs a little above the middle
        camPitch = (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z))) + fov * 0.045f;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase == TickEvent.Phase.END) {
            if (lent) {
                lent = false;
                look(mc.player, OWN[0], OWN[1], OWN[2], OWN[3]);
                mc.gameSettings.thirdPersonView = person;
            }
            return;
        }
        if (on && (mc.world == null || mc.player == null || !active())) {
            end();
        }
        if (!on) {
            return;
        }
        last = now;
        now = (System.nanoTime() - begun) / 1.0e9f;
        float dt = Math.min(0.1f, now - last);
        play();
        if (dayOver > 0.0f && Math.abs(today() - daySet) > 0.004f) {
            daySet = today();
            StoryHalls.day(place, daySet);
        }
        for (Actor a : CAST) {
            float gone = Math.min(now, a.driftTo) - Math.max(last, a.driftFrom);
            if (gone > 0.0f) {
                a.x += a.drift.x * gone;
                a.y += a.drift.y * gone;
                a.z += a.drift.z * gone;
            }
            if (a.walk > 0.0f && now > a.walkFrom) {
                double r = Math.toRadians(a.yaw);
                a.x -= Math.sin(r) * a.walk * dt;
                a.z += Math.cos(r) * a.walk * dt;
            }
        }
        turn += (turnTo - turn) * (1.0f - (float) Math.exp(-dt * 5.0f));
        aim();
        // the game sorts chunks, turns particles and culls by the player's look: for this frame it is the camera's
        EntityPlayer p = mc.player;
        OWN[0] = p.rotationYaw;
        OWN[1] = p.prevRotationYaw;
        OWN[2] = p.rotationPitch;
        OWN[3] = p.prevRotationPitch;
        person = mc.gameSettings.thirdPersonView;
        lent = true;
        look(p, camYaw, camYaw, camPitch, camPitch);
        mc.gameSettings.thirdPersonView = 1;
    }

    private static void look(EntityPlayer p, float yaw, float prevYaw, float pitch, float prevPitch) {
        if (p != null) {
            p.rotationYaw = yaw;
            p.prevRotationYaw = prevYaw;
            p.rotationPitch = pitch;
            p.prevRotationPitch = prevPitch;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        if (!lent) {
            return;
        }
        float pt = (float) e.getRenderPartialTicks();
        Vec3d v = eye(e.getEntity(), pt).subtract(cam);
        double y = Math.toRadians(camYaw), q = Math.toRadians(camPitch);
        Vec3d f = new Vec3d(-Math.sin(y) * Math.cos(q), -Math.sin(q), Math.cos(y) * Math.cos(q)), r = new Vec3d(-Math.cos(y), 0.0, -Math.sin(y)), up = r.crossProduct(f);
        e.setYaw(camYaw + 180.0f);
        e.setPitch(camPitch);
        e.setRoll(0.0f);
        // the turns come after this, so the way from the player's eye to the camera is given as the camera sees it
        GlStateManager.loadIdentity();
        GlStateManager.translate((float) v.dotProduct(r), (float) v.dotProduct(up), (float) -v.dotProduct(f));
    }

    private static Vec3d eye(Entity e, float pt) {
        return new Vec3d(e.lastTickPosX + (e.posX - e.lastTickPosX) * pt, e.lastTickPosY + (e.posY - e.lastTickPosY) * pt + e.getEyeHeight(), e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        if (lent) {
            e.setFOV(fov);
        }
    }

    /** The player on stage keeps their own look, and is left out when the camera stands where they do or the place is not theirs. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayer(RenderPlayerEvent.Pre e) {
        if (!lent || e.getEntityPlayer() != Minecraft.getMinecraft().player) {
            return;
        }
        if (playerAt == null || Math.pow(playerAt.x - cam.x, 2.0) + Math.pow(playerAt.z - cam.z, 2.0) < 0.8) {
            e.setCanceled(true);
        } else if (!seated) {
            look(e.getEntityPlayer(), OWN[0], OWN[1], OWN[2], OWN[3]);
        }
    }

    @SubscribeEvent
    public void onPlayer(RenderPlayerEvent.Post e) {
        if (lent && e.getEntityPlayer() == Minecraft.getMinecraft().player) {
            if (seated) {
                // the arms of the first person use the same model
                e.getRenderer().getMainModel().isRiding = false;
            }
            look(e.getEntityPlayer(), camYaw, camYaw, camPitch, camPitch);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onHud(RenderGameOverlayEvent.Pre e) {
        if (e.getType() == RenderGameOverlayEvent.ElementType.ALL && active()) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onOutline(DrawBlockHighlightEvent e) {
        if (lent) {
            e.setCanceled(true);
        }
    }

    /** Only Nell hears it, and for a moment nothing else can be heard. */
    @SubscribeEvent
    public void onSound(net.minecraftforge.client.event.sound.PlaySoundEvent e) {
        ISound s = e.getSound();
        if (on && s != null && (s.getCategory() == SoundCategory.MUSIC || quiet && s.getCategory() != SoundCategory.RECORDS && s.getCategory() != SoundCategory.MASTER)) {
            e.setResultSound(null);
        }
    }

    // ------------------------------------------------------------------------------------------ Nell

    /** Called by GeoHuman for Nell, after the usual angles. */
    static void pose(ModelBiped m, EntityNell e, float age) {
        float t = age / 20.0f;
        boolean mine = on && e == nell;
        StoryPose.apply(m, mine ? nellPose() : StoryPose.get(e.atHome() ? "sitting" : t % 23.0f > 17.0f ? "sky" : "stand"), t, StoryPose.blinks(t), 0.0f, 0.0f);
    }

    /** Degrees she is turned away from the player. */
    static float turned(EntityNell e) {
        return on && e == nell ? turn : 0.0f;
    }

    static float sunk(EntityNell e) {
        return on && e == nell ? StoryPose.down(nellPose()) : e.atHome() ? StoryPose.down(StoryPose.get("sitting")) : 0.0f;
    }

    /** Whether she is the one on stage. */
    static boolean with(EntityNell e) {
        return on && e == nell;
    }

    /** Remembers where the lantern is drawn; the matrix is that of the lantern. */
    static void lamp() {
        float[] m = new float[16];
        read(m);
        LAMP[0] = m[12];
        LAMP[1] = m[13];
        LAMP[2] = m[14];
        lampSeen = true;
    }

    /** Takes the view of this frame, for {@link #spot}. */
    static void view() {
        read(VIEW);
    }

    private static void read(float[] into) {
        MATRIX.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MATRIX);
        MATRIX.get(into);
    }

    // ------------------------------------------------------------------------------------------ drawing

    @SubscribeEvent
    public void onWorldLast(RenderWorldLastEvent e) {
        boolean lit = lampSeen, waits = StoryClient.rests(), fog = GL11.glIsEnabled(GL11.GL_FOG);
        lampSeen = false;
        if (!on && !lit && !waits) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Vec3d eye = eye(mc.getRenderViewEntity(), e.getPartialTicks()).subtract(0.0, mc.getRenderViewEntity().getEyeHeight(), 0.0);
        read(VIEW);
        GlStateManager.pushMatrix();
        GlStateManager.disableFog();
        if (on && place != null) {
            // instead of the world
            GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
            place.sky(cam.subtract(eye), yaw(stageF), now);
            place.draw(stage.subtract(eye), yaw(stageF));
            lit = nellThere && !nell.isDead;
            if (lit || playerAt != null) {
                boolean shadow = mc.getRenderManager().isRenderShadow();
                mc.getRenderManager().setRenderShadow(false);
                mc.entityRenderer.enableLightmap();
                RenderHelper.enableStandardItemLighting();
                if (lit) {
                    this.guest(nell, home, eye, e.getPartialTicks());
                }
                if (playerAt != null && !seated) {
                    this.guest(mc.player, playerAt, eye, e.getPartialTicks());
                } else if (playerAt != null) {
                    this.sitting(mc.player, eye, e.getPartialTicks());
                }
                RenderHelper.disableStandardItemLighting();
                mc.getRenderManager().setRenderShadow(shadow);
                lampSeen = false;
            }
        }
        if (on) {
            for (Actor a : CAST) {
                this.actor(a, eye);
            }
        }
        mc.entityRenderer.disableLightmap();
        GlStateManager.loadIdentity();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        if (lit) {
            float f = 1.0f + (float) Math.sin(System.nanoTime() / 1.6e8) * 0.05f;
            glow(LAMP[0], LAMP[1], LAMP[2], 1.5f * f, WARM, 0.20f);
            glow(LAMP[0], LAMP[1], LAMP[2], 0.42f * f, WARM, 0.55f);
        }
        if (on) {
            for (Light l : LIGHTS) {
                this.light(l, eye);
            }
            for (int i = 0; place != null && i < place.lamps.size(); ++i) {
                StorySet.Lamp l = place.lamps.get(i);
                if (l.lit && l.glow > 0.0f) {
                    float f = 1.0f + 0.07f * (float) Math.sin(now * 9.0 + i * 2.0) + 0.05f * (float) Math.sin(now * 23.0 + i);
                    Vec3d at = s(l.right, l.up, l.fwd).subtract(eye);
                    spot(at, l.glow * f, l.color, 0.42f);
                    if (l.glow < 0.85f) {
                        spot(at, 0.1f * f, PALE, 0.95f);
                    }
                }
            }
        }
        if (waits) {
            Vec3d r = StoryClient.rest;
            float t = (System.nanoTime() / 1000000L % 1000000L) / 1000.0f, b = 0.75f + 0.25f * (float) Math.sin(t * 1.5f);
            Vec3d at = r.addVector(Math.sin(t * 0.5) * 0.12, 1.0 + Math.sin(t * 0.9) * 0.12, Math.cos(t * 0.6) * 0.12).subtract(eye);
            spot(at, 0.9f * b, StoryVision.GLOW[MathHelper.clamp(StoryClient.restScene - VISION, 0, StoryVision.GLOW.length - 1)], 0.5f);
            spot(at, 0.25f, PALE, 0.9f);
        }
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        if (on) {
            // out of the dark after a change of place
            veil(1.0f - StoryPose.smooth((now - cut - 0.15f) / 1.1f));
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (fog) {
            GlStateManager.enableFog();
        }
        GlStateManager.popMatrix();
    }

    /** Someone from the world, drawn at a point of the place and in its light. */
    private void guest(Entity g, Vec3d at, Vec3d eye, float pt) {
        float[] c = this.lightAt(at.addVector(0.0, 1.0, 0.0));
        // never quite dark, she always has her lantern; the light level that is this bright, as levels are not even steps
        float b = MathHelper.clamp((c[0] + c[1] + c[2]) * 0.42f, 0.52f, seated ? 0.58f + 0.42f * today() : 1.0f);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 960.0f * b / (1.0f + 3.0f * b), 0.0f);
        Vec3d v = at.subtract(eye);
        Minecraft.getMinecraft().getRenderManager().renderEntity(g, v.x, v.y, v.z, g.rotationYaw, pt, false);
    }

    /** The player on the ground, turned the way the stage looks. */
    private void sitting(EntityPlayer p, Vec3d eye, float pt) {
        float[] was = {p.renderYawOffset, p.prevRenderYawOffset, p.rotationYawHead, p.prevRotationYawHead, p.rotationYaw, p.prevRotationYaw, p.rotationPitch, p.prevRotationPitch};
        float to = yaw(stageF);
        p.renderYawOffset = p.prevRenderYawOffset = to;
        p.rotationYawHead = p.prevRotationYawHead = to + headNow();
        look(p, to, to, 4.0f, 4.0f);
        this.guest(p, playerAt.addVector(0.0, -0.58, 0.0), eye, pt);
        p.renderYawOffset = was[0];
        p.prevRenderYawOffset = was[1];
        p.rotationYawHead = was[2];
        p.prevRotationYawHead = was[3];
        look(p, was[4], was[5], was[6], was[7]);
    }

    private float[] lightAt(Vec3d p) {
        Vec3d v = p.subtract(stage);
        return place.at(v.z * stageF.x - v.x * stageF.z, v.y, v.x * stageF.x + v.z * stageF.z);
    }

    /** Darkness over all that is drawn so far. */
    private static void veil(float a) {
        if (a < 0.01f) {
            return;
        }
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        b.pos(-1.0, -1.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(1.0, -1.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(1.0, 1.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        b.pos(-1.0, 1.0, 0.0).color(0.0f, 0.0f, 0.0f, a).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
    }

    private void actor(Actor a, Vec3d eye) {
        float alpha = a.alpha();
        if (alpha < 0.02f) {
            return;
        }
        float m = StoryPose.smooth((now - a.morph) / 0.7f);
        if (m < 0.5f) {
            this.figure(a, a.was, alpha * (1.0f - 2.0f * m), a.tint, eye);
        } else {
            this.figure(a, a.is, alpha * (2.0f * m - 1.0f), a.is.equals(a.was) ? a.tint : 0xFFC0B0, eye);
        }
    }

    private void figure(Actor a, String geo, float alpha, int tint, Vec3d eye) {
        ModelBase mb = GeoHuman.of(geo, false, null);
        if (!(mb instanceof ModelBiped) || alpha < 0.02f) {
            return;
        }
        ModelBiped m = (ModelBiped) mb;
        Minecraft mc = Minecraft.getMinecraft();
        float[] p = a.pose();
        m.isChild = m.isSneak = m.isRiding = false;
        m.swingProgress = 0.0f;
        m.rightArmPose = m.leftArmPose = ModelBiped.ArmPose.EMPTY;
        float t = now + (a.hashCode() & 63);
        m.setRotationAngles(0.0f, 0.0f, t * 20.0f, 0.0f, 0.0f, 0.0625f, null);
        StoryPose.apply(m, p, t, false, now * 6.0f, a.walk > 0.0f && now > a.walkFrom ? 1.0f : 0.0f);
        net.minecraft.client.model.ModelRenderer hidden = a.hide == null ? null : GeoModel.rigOf(m).bones.get(a.hide);
        if (hidden != null) {
            hidden.showModel = false;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(a.x - eye.x, a.y - eye.y, a.z - eye.z);
        GlStateManager.rotate(180.0f - a.yaw, 0.0f, 1.0f, 0.0f);
        float k = 0.9375f * a.size, tip = StoryPose.tip(p);
        if (tip != 0.0f) {
            // lying on the back, the thickness of the body stays above the ground
            GlStateManager.translate(0.0f, 0.13f * k * Math.max(0.0f, -tip / 1.5708f), 0.0f);
            GlStateManager.rotate((float) -Math.toDegrees(tip), 1.0f, 0.0f, 0.0f);
        }
        GlStateManager.scale(-k, -k, k);
        GlStateManager.translate(0.0f, -1.501f + StoryPose.down(p) * 0.0625f, 0.0f);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.enableAlpha();
        mc.getTextureManager().bindTexture(GeoModel.texture(m, null));
        boolean clear = alpha < 0.99f;
        if (clear) {
            // depth first, so that only the outside is seen; a little behind, or the two would not meet and leave stripes
            GlStateManager.colorMask(false, false, false, false);
            GlStateManager.enablePolygonOffset();
            GlStateManager.doPolygonOffset(1.0f, 4.0f);
            this.parts(m);
            GlStateManager.doPolygonOffset(0.0f, 0.0f);
            GlStateManager.disablePolygonOffset();
            GlStateManager.colorMask(true, true, true, true);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.004f);
        }
        float[] c = this.lightAt(a.at(a.size));
        RenderHelper.enableStandardItemLighting();
        GlStateManager.color(Math.min(1.0f, c[0] * 1.25f) * (0.6f + (tint >> 16 & 255) / 637.5f), Math.min(1.0f, c[1] * 1.25f) * (0.6f + (tint >> 8 & 255) / 637.5f),
                Math.min(1.0f, c[2] * 1.25f) * (0.6f + (tint & 255) / 637.5f), alpha);
        this.parts(m);
        if (clear) {
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
            GlStateManager.disableBlend();
        }
        if (hidden != null) {
            hidden.showModel = true;
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.enableCull();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }

    private void parts(ModelBiped m) {
        m.bipedHead.render(0.0625f);
        m.bipedBody.render(0.0625f);
        m.bipedRightArm.render(0.0625f);
        m.bipedLeftArm.render(0.0625f);
        m.bipedRightLeg.render(0.0625f);
        m.bipedLeftLeg.render(0.0625f);
    }

    private void light(Light l, Vec3d eye) {
        float t = now - l.from, end = l.over + l.rest;
        if (t < 0.0f || t > end + 0.6f) {
            return;
        }
        float a = Math.min(1.0f, t / 0.25f) * MathHelper.clamp((end + 0.6f - t) / 0.6f, 0.0f, 1.0f);
        for (int i = 0; t < l.over && i < 16; ++i) {
            float back = now - i * 0.045f;
            if (back > l.from) {
                spot(l.at(back).subtract(eye), l.size * 0.5f * (1.0f - i / 17.0f), l.color, a * 0.22f * (1.0f - i / 16.0f));
            }
        }
        Vec3d at = l.at(now).subtract(eye);
        spot(at, l.size, l.color, a * 0.5f);
        spot(at, l.size * 0.28f, PALE, a);
    }

    /** A glow at a point given from the player's feet. */
    static void spot(Vec3d v, float size, int color, float a) {
        float x = (float) v.x, y = (float) v.y, z = (float) v.z;
        glow(VIEW[0] * x + VIEW[4] * y + VIEW[8] * z + VIEW[12], VIEW[1] * x + VIEW[5] * y + VIEW[9] * z + VIEW[13], VIEW[2] * x + VIEW[6] * y + VIEW[10] * z + VIEW[14], size, color, a);
    }

    /** A round soft light, in the space of the camera. */
    private static void glow(float x, float y, float z, float size, int color, float a) {
        if (z > -0.15f || a < 0.004f) {
            return;
        }
        float near = Math.min(0.3f, size * 0.5f) / -z;
        if (near < 0.8f) {
            // a little toward the camera, or what holds the light would cut it in half
            x -= x * near;
            y -= y * near;
            z -= z * near;
            size *= 1.0f - near;
        }
        float r = (color >> 16 & 255) / 255.0f, g = (color >> 8 & 255) / 255.0f, b = (color & 255) / 255.0f;
        BufferBuilder t = Tessellator.getInstance().getBuffer();
        for (int k = 1; k <= 2; ++k) {
            t.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
            t.pos(x, y, z).color(r, g, b, a * 0.5f).endVertex();
            for (int i = 0; i <= 28; ++i) {
                double d = Math.PI * 2.0 * i / 28.0;
                t.pos(x + Math.cos(d) * size / k, y + Math.sin(d) * size / k, z).color(r, g, b, 0.0f).endVertex();
            }
            Tessellator.getInstance().draw();
        }
    }
}
