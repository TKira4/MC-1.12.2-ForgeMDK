package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The player's own movement in third person, from the player.* clips (tools/player_clips.py): a stance per weapon
 * group when standing (relaxed, or guard up for 8 s after a fight), a stride locked to the walk phase so the feet do
 * not slide, a run with the body leaning in, jump, fall, landings, a flinch when hit, and the dodge (a roll forward,
 * a hop back, a side lunge). It sits under the attack, spell and parry poses, which take over while they play.
 * Every client works it out from what it sees of each player, so it needs no sync except the dodge.
 */
@SideOnly(Side.CLIENT)
public final class PlayerMotion {
    /** Dodge poses sent by the server: 60 + direction (0 forward, 1 back, 2 left, 3 right). */
    public static final int POSE_DODGE = CombatActive.POSE_DODGE;
    public static final int POSE_EXEC = CombatActive.POSE_EXEC;
    static final String[] GROUPS = MobAnim.PLAYER_GROUPS;
    static final String[] DODGES = MobAnim.PLAYER_DODGES;
    private static final String[] BONES = {"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg"};
    private static final float RAD = (float) Math.PI / 180.0f;
    private static final int COMBAT_TICKS = 160;
    private static final Map<Entity, St> STATE = new WeakHashMap<>();
    private static final float[] V = new float[3];

    static final class St {
        int group = WeaponKit.FIST;
        /** Bow or gun: the arms are left to the aiming code. */
        boolean ranged;
        float combatUntil = -1.0f;
        boolean air;
        float airStart;
        double peak;
        float landAt = -1000.0f;
        boolean landHeavy;
        float hurtAt = -1000.0f;
        int lastHurt;
        float dodgeAt = -1000.0f;
        int dodgeDir;
        float execAt = -1000.0f;
        float sprint;
        float prevSprint;
        boolean rising;
        /** The render age at which this layer last posed the arms (WeaponAnim then skips its hold pose). */
        float armsAge = -1.0f;
        boolean pushed;
    }

    /** One clip to mix in: where to sample it, how strongly, and how strongly its arms count. */
    private static final class Layer {
        final MobAnim.Clip clip;
        final float sec;
        final float w;
        final float arms;

        Layer(MobAnim.Clip clip, float sec, float w, float arms) {
            this.clip = clip;
            this.sec = sec;
            this.w = w;
            this.arms = arms;
        }
    }

    public PlayerMotion() {
    }

    static boolean handles(int pose) {
        return pose >= POSE_DODGE && pose < POSE_DODGE + 4 || pose == POSE_EXEC;
    }

    /** One movement group per weapon archetype (PLAYER_GROUPS follows WeaponKit's numbering); bare hands use the fist group. */
    static int groupOf(int arch) {
        return arch >= 0 && arch < GROUPS.length ? arch : WeaponKit.FIST;
    }

    // ------------------------------------------------------------------------------------------------ state

    private static St get(Entity e) {
        return STATE.computeIfAbsent(e, k -> new St());
    }

    /** The server says a player dodged (the local player starts it on the key press). */
    static void receive(SkillNet.MsgPose m) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity e = mc.world == null ? null : mc.world.getEntityByID(m.entity);
        if (e instanceof EntityPlayer && m.pose == POSE_EXEC) {
            St s = get(e);
            s.execAt = e.ticksExisted;
            s.combatUntil = e.ticksExisted + COMBAT_TICKS;
        } else if (e instanceof EntityPlayer) {
            dodge(e, m.pose - POSE_DODGE);
        }
    }

    static void dodgeLocal(int dir) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null) {
            dodge(mc.player, dir);
        }
    }

    private static void dodge(Entity e, int dir) {
        St s = get(e);
        if (s.dodgeDir == dir && e.ticksExisted - s.dodgeAt < 5.0f) {
            return; // our own press, echoed back by the server
        }
        s.dodgeAt = e.ticksExisted;
        s.dodgeDir = MathHelper.clamp(dir, 0, 3);
        s.combatUntil = e.ticksExisted + COMBAT_TICKS;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent ev) {
        Minecraft mc = Minecraft.getMinecraft();
        if (ev.phase != TickEvent.Phase.END || mc.world == null || mc.isGamePaused()) {
            return;
        }
        for (EntityPlayer p : mc.world.playerEntities) {
            update(p);
        }
    }

    private static void update(EntityPlayer p) {
        St s = get(p);
        float age = p.ticksExisted;
        int arch = WeaponKit.archOf(p);
        s.group = groupOf(arch);
        s.ranged = arch == WeaponKit.BOW || arch == WeaponKit.GUN;
        if (p.isSwingInProgress || p.hurtTime > 0 || p.isHandActive() && arch >= 0) {
            s.combatUntil = age + COMBAT_TICKS;
        }
        if (p.hurtTime > s.lastHurt) {
            s.hurtAt = age;
        }
        s.lastHurt = p.hurtTime;
        s.prevSprint = s.sprint;
        s.sprint += ((p.isSprinting() ? 1.0f : 0.0f) - s.sprint) * 0.3f;
        boolean free = !p.onGround && !p.isInWater() && !p.isInLava() && !p.isOnLadder() && !p.capabilities.isFlying
                && !p.isElytraFlying() && !p.isRiding();
        s.rising = p.posY - p.prevPosY > 0.02;
        if (free) {
            if (!s.air) {
                s.air = true;
                s.airStart = age;
                s.peak = p.posY;
            }
            s.peak = Math.max(s.peak, p.posY);
        } else if (s.air) {
            s.air = false;
            double fall = s.peak - p.posY;
            if (p.onGround && fall >= 1.5) {
                s.landAt = age;
                s.landHeavy = fall >= 4.0;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ mixing

    private static boolean moves(EntityPlayer p) {
        return !p.isDead && p.getHealth() > 0.0f && !p.isRiding() && !p.isPlayerSleeping() && !p.isElytraFlying()
                && !p.isSneaking() && !p.isInWater() && !p.capabilities.isFlying && !p.isSpectator();
    }

    private static float fade(float el, int len) {
        if (el < 0.0f || el >= len) {
            return 0.0f;
        }
        float in = Math.min(1.0f, (el + 1.0f) / 2.0f);
        float tail = len * 0.35f;
        float out = el > len - tail ? (len - el) / tail : 1.0f;
        return in * out;
    }

    private static MobAnim.Clip clip(String name) {
        return MobAnim.get(name);
    }

    /** The clips that make up the pose right now, in the order they are laid over each other. */
    private static List<Layer> mix(EntityPlayer p, St s, float age, float limbSwing, float amount) {
        List<Layer> out = new ArrayList<>(6);
        String g = "player." + GROUPS[s.group] + ".";
        boolean combat = age < s.combatUntil;
        MobAnim.Clip base = clip(g + (combat ? "combat" : "idle"));
        if (base != null) {
            float len = base.length / 20.0f;
            out.add(new Layer(base, (age / 20.0f) % len, 1.0f, 1.0f));
        }
        float move = MathHelper.clamp(amount * 2.2f, 0.0f, 1.0f);
        if (move > 0.01f && !s.air) {
            float run = s.prevSprint + (s.sprint - s.prevSprint) * (age - (float) Math.floor(age));
            float phase = limbSwing * 0.6662f / ((float) Math.PI * 2.0f);
            phase -= (float) Math.floor(phase);
            float arms = combat ? 0.35f : 1.0f;
            MobAnim.Clip walk = clip(g + "walk");
            MobAnim.Clip sprint = clip(g + "run");
            if (walk != null && run < 0.99f) {
                out.add(new Layer(walk, phase * walk.length / 20.0f, move, arms));
            }
            if (sprint != null && run > 0.01f) {
                out.add(new Layer(sprint, phase * sprint.length / 20.0f, move * run, 1.0f));
            }
        }
        if (s.air) {
            float el = age - s.airStart;
            boolean up = s.rising || el < 4.0f;
            MobAnim.Clip c = clip(up ? "player.jump" : "player.fall");
            if (c != null) {
                float w = Math.min(1.0f, (el + 1.0f) / 3.0f) * (up ? 1.0f : Math.min(1.0f, el / 10.0f));
                float sec = up ? Math.min(el / 20.0f, c.length / 20.0f) : (el / 20.0f) % (c.length / 20.0f);
                out.add(new Layer(c, sec, w, s.group == WeaponKit.FIST ? 1.0f : 0.5f));
            }
        }
        MobAnim.Clip land = clip(s.landHeavy ? "player.land_heavy" : "player.land");
        if (land != null) {
            float el = age - s.landAt;
            float w = fade(el, land.length);
            if (w > 0.0f) {
                out.add(new Layer(land, el / 20.0f, w, s.group == WeaponKit.FIST ? 1.0f : 0.6f));
            }
        }
        MobAnim.Clip hurt = clip("player.hurt");
        if (hurt != null) {
            float el = age - s.hurtAt;
            float w = fade(el, hurt.length) * 0.85f;
            if (w > 0.0f) {
                out.add(new Layer(hurt, el / 20.0f, w, 0.8f));
            }
        }
        MobAnim.Clip exec = clip("player.execute");
        if (exec != null) {
            float el = age - s.execAt;
            if (el >= 0.0f && el < exec.length) {
                out.add(new Layer(exec, el / 20.0f, Math.min(1.0f, (el + 1.0f) / 1.5f), 1.0f));
            }
        }
        MobAnim.Clip dodge = clip("player.dodge." + DODGES[s.dodgeDir]);
        if (dodge != null) {
            float el = age - s.dodgeAt;
            if (el >= 0.0f && el < dodge.length) {
                out.add(new Layer(dodge, el / 20.0f, Math.min(1.0f, (el + 1.0f) / 1.5f), 1.0f));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the model

    /** Call before ModelBiped.setRotationAngles: undo the pivots a lean moved last frame. */
    static void begin(ModelBiped m) {
        m.bipedBody.setRotationPoint(0.0f, 0.0f, 0.0f);
        m.bipedHead.rotationPointX = 0.0f;
        m.bipedHead.rotationPointZ = 0.0f;
        m.bipedRightArm.rotationPointY = 2.0f;
        m.bipedLeftArm.rotationPointY = 2.0f;
    }

    /**
     * Call after ModelBiped.setRotationAngles, before the attack/spell/parry layers. True when it posed the body.
     */
    static boolean apply(ModelBiped m, Entity e, float limbSwing, float amount, float age) {
        if (!(e instanceof EntityPlayer) || age <= 0.0f) {
            return false;
        }
        EntityPlayer p = (EntityPlayer) e;
        St s = STATE.get(p);
        if (s == null || !moves(p) || WeaponAnim.skillActive(p)) {
            return false;
        }
        List<Layer> layers = mix(p, s, age, limbSwing, amount);
        if (layers.isEmpty()) {
            return false;
        }
        boolean swinging = m.swingProgress > 0.0f && !WeaponAnim.animates(p);
        boolean armsFree = !swinging && !p.isHandActive() && !s.ranged && !WeaponAnim.dualWield(p);
        float[][] rot = new float[6][3];
        float headX = m.bipedHead.rotateAngleX;
        float headY = m.bipedHead.rotateAngleY;
        rot[0] = new float[]{0.0f, 0.0f, 0.0f};
        for (int b = 1; b < 6; ++b) {
            net.minecraft.client.model.ModelRenderer r = part(m, b);
            rot[b] = new float[]{-r.rotateAngleX / RAD, -r.rotateAngleY / RAD, r.rotateAngleZ / RAD};
        }
        for (Layer l : layers) {
            for (int b = 0; b < 6; ++b) {
                MobAnim.Track t = l.clip.track(BONES[b], false);
                if (t == null) {
                    continue;
                }
                float w = l.w * (b == 2 || b == 3 ? (armsFree ? l.arms : 0.0f) : 1.0f);
                if (swinging && b == 1) {
                    w = 0.0f; // the vanilla swing turns the body
                }
                if (w <= 0.0f) {
                    continue;
                }
                t.sample(l.sec, V);
                for (int k = 0; k < 3; ++k) {
                    rot[b][k] += (V[k] - rot[b][k]) * w;
                }
            }
        }
        m.bipedHead.rotateAngleX = headX - rot[0][0] * RAD;
        m.bipedHead.rotateAngleY = headY - rot[0][1] * RAD;
        m.bipedHead.rotateAngleZ = rot[0][2] * RAD;
        for (int b = 1; b < 6; ++b) {
            net.minecraft.client.model.ModelRenderer r = part(m, b);
            r.rotateAngleX = -rot[b][0] * RAD;
            r.rotateAngleY = -rot[b][1] * RAD;
            r.rotateAngleZ = rot[b][2] * RAD;
        }
        MobAnimClient.hipPivot(m, true);
        if (m instanceof ModelPlayer) {
            ModelPlayer mp = (ModelPlayer) m;
            ModelBase.copyModelAngles(m.bipedLeftLeg, mp.bipedLeftLegwear);
            ModelBase.copyModelAngles(m.bipedRightLeg, mp.bipedRightLegwear);
            ModelBase.copyModelAngles(m.bipedLeftArm, mp.bipedLeftArmwear);
            ModelBase.copyModelAngles(m.bipedRightArm, mp.bipedRightArmwear);
            ModelBase.copyModelAngles(m.bipedBody, mp.bipedBodyWear);
        }
        ModelBase.copyModelAngles(m.bipedHead, m.bipedHeadwear);
        if (armsFree) {
            s.armsAge = age;
        }
        return true;
    }

    private static net.minecraft.client.model.ModelRenderer part(ModelBiped m, int b) {
        switch (b) {
            case 0: return m.bipedHead;
            case 1: return m.bipedBody;
            case 2: return m.bipedRightArm;
            case 3: return m.bipedLeftArm;
            case 4: return m.bipedRightLeg;
            default: return m.bipedLeftLeg;
        }
    }

    /** True when this layer already put the arms in the weapon's carry pose this frame. */
    /** True while the execution lunge plays: the weapon's own swing stays out of it. */
    static boolean executing(Entity e, float age) {
        St s = STATE.get(e);
        MobAnim.Clip c = s == null ? null : MobAnim.get("player.execute");
        return c != null && age - s.execAt >= 0.0f && age - s.execAt < c.length;
    }

    static boolean armsPosed(Entity e, float age) {
        St s = STATE.get(e);
        return s != null && s.armsAge == age;
    }

    // ------------------------------------------------------------------------------------------------ the root

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderPre(RenderPlayerEvent.Pre e) {
        EntityPlayer p = e.getEntityPlayer();
        St s = STATE.get(p);
        if (s == null || !moves(p) || WeaponAnim.skillActive(p)) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (p == mc.player && mc.currentScreen != null) {
            return; // the inventory's paper doll stays put
        }
        float pt = e.getPartialRenderTick();
        float age = p.ticksExisted + pt;
        float amount = p.prevLimbSwingAmount + (p.limbSwingAmount - p.prevLimbSwingAmount) * pt;
        float swing = p.limbSwing - p.limbSwingAmount * (1.0f - pt);
        float[] pos = new float[3];
        float[] rot = new float[3];
        boolean any = false;
        for (Layer l : mix(p, s, age, swing, amount)) {
            MobAnim.Track tp = l.clip.track("root", true);
            MobAnim.Track tr = l.clip.track("root", false);
            if (tp != null) {
                tp.sample(l.sec, V);
                for (int k = 0; k < 3; ++k) {
                    pos[k] += (V[k] - pos[k]) * l.w;
                }
                any = true;
            }
            if (tr != null) {
                tr.sample(l.sec, V);
                for (int k = 0; k < 3; ++k) {
                    rot[k] += (V[k] - rot[k]) * l.w;
                }
                any = true;
            }
        }
        if (!any) {
            return;
        }
        float yaw = p.prevRenderYawOffset + MathHelper.wrapDegrees(p.renderYawOffset - p.prevRenderYawOffset) * pt;
        GlStateManager.pushMatrix();
        s.pushed = true;
        // into the model's frame (as RenderLivingBase turns and flips it), move it, and back out
        GlStateManager.translate(e.getX(), e.getY(), e.getZ());
        GlStateManager.rotate(180.0f - yaw, 0.0f, 1.0f, 0.0f);
        GlStateManager.scale(-1.0f, -1.0f, 1.0f);
        GlStateManager.translate(-pos[0] / 16.0f, -pos[1] / 16.0f, pos[2] / 16.0f);
        GlStateManager.rotate(rot[2], 0.0f, 0.0f, 1.0f);
        GlStateManager.rotate(-rot[1], 0.0f, 1.0f, 0.0f);
        GlStateManager.rotate(-rot[0], 1.0f, 0.0f, 0.0f);
        GlStateManager.scale(-1.0f, -1.0f, 1.0f);
        GlStateManager.rotate(-(180.0f - yaw), 0.0f, 1.0f, 0.0f);
        GlStateManager.translate(-e.getX(), -e.getY(), -e.getZ());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderPost(RenderPlayerEvent.Post e) {
        St s = STATE.get(e.getEntityPlayer());
        if (s != null && s.pushed) {
            s.pushed = false;
            GlStateManager.popMatrix();
        }
    }
}
