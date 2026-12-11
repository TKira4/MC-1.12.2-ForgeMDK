/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.FxClient;
import com.imba.undyingarcana.FxMesh;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.MartialAnim;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellKeys;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public final class SpellAnim {
    public static final int CHARGE = 40;
    public static final int THRUST = 41;
    public static final int SLAM = 42;
    public static final int CLEAR = 43;
    private static final String SLAM_SHAPES = ",3,5,7,8,11,12,14,";
    private static final Map<Integer, St> STATE = new HashMap<Integer, St>();
    private static World lastWorld;
    private static int prevSlot;
    private static long seenCast;
    private static float kickAmp;
    private static float kickStart;
    private static final float KICK_TICKS = 10.0f;

    private static void startCircles(EntityLivingBase p, St s) {
        SpellAnim.stopCircles(s);
        s.circles = FxMesh.castCircles(p, s.el);
        s.circles.max = s.maxRings;
        s.ultCue = false;
    }

    private static void stopCircles(St s) {
        if (s.circles != null) {
            s.circles.kill();
            s.circles = null;
        }
    }

    static boolean handles(int pose) {
        return pose >= 40 && pose <= 43;
    }

    private static float age(Entity e, float pt) {
        return (float)e.ticksExisted + pt;
    }

    private static boolean checkWorld(Minecraft mc) {
        if (mc.world != lastWorld) {
            STATE.clear();
            lastWorld = mc.world;
            prevSlot = -1;
        }
        return mc.world != null;
    }

    private static St get(Entity e) {
        St s = STATE.get(e.getEntityId());
        if (s != null && (s.owner == null || s.owner.get() != e)) {
            SpellAnim.stopCircles(s);
            STATE.remove(e.getEntityId());
            return null;
        }
        return s;
    }

    private static St st(Entity e) {
        St s;
        if (STATE.size() > 64) {
            for (St s2 : STATE.values()) {
                SpellAnim.stopCircles(s2);
            }
            STATE.clear();
        }
        if ((s = SpellAnim.get(e)) == null) {
            s = new St();
            s.owner = new WeakReference<Entity>(e);
            STATE.put(e.getEntityId(), s);
        }
        return s;
    }

    public static void receive(SkillNet.MsgPose m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!SpellAnim.checkWorld(mc)) {
            return;
        }
        Entity e = mc.world.getEntityByID(m.entity);
        if (!(e instanceof EntityLivingBase) || e == mc.player) {
            return;
        }
        EntityLivingBase c = (EntityLivingBase)e;
        St s = SpellAnim.st(e);
        int el = m.style >= 100 ? m.style - 100 : (m.style >= 0 && m.style < Magic.ELEMENT_FX.length ? Magic.ELEMENT_FX[m.style] : 8);
        if (m.pose == 40) {
            s.chargeStart = SpellAnim.age(e, 0.0f);
            s.el = el;
            s.maxRings = Math.max(0, m.dur);
            SpellAnim.startCircles(c, s);
            mc.world.playSound(e.posX, e.posY + 1.0, e.posZ, SoundEvents.EVOCATION_ILLAGER_PREPARE_ATTACK, e instanceof EntityPlayer ? SoundCategory.PLAYERS : SoundCategory.HOSTILE, 0.5f, 1.4f, false);
        } else if (m.pose == 43) {
            s.chargeStart = -1.0f;
            SpellAnim.stopCircles(s);
        } else {
            SpellAnim.release(c, s, m.pose, el);
        }
    }

    private static void release(EntityLivingBase p, St s, int kind, int el) {
        if (p == Minecraft.getMinecraft().player) {
            boolean ult;
            float rings = s.circles != null ? s.circles.rings : 0.0f;
            boolean bl = ult = s.circles != null && s.circles.ult;
            kickAmp = ult ? 0.16f : 0.025f + 0.011f * Math.min(6.0f, rings) + (kind == 42 ? 0.01f : 0.0f);
            kickStart = SpellAnim.age(p, 0.0f);
        }
        s.chargeStart = -1.0f;
        s.relStart = SpellAnim.age(p, 0.0f);
        s.rel = kind == 42 ? 42 : 41;
        s.relDur = s.rel == 42 ? 12.0f : 9.0f;
        s.el = el;
        if (s.circles == null) {
            s.circles = FxMesh.castCircles(p, el);
            s.circles.rings = 1.0f;
        }
        s.circles.release();
        s.circles = null;
        boolean near = SpellAnim.firstPerson(p);
        Vec3d f = SpellAnim.focus(p, near);
        Vec3d look = p.getLookVec();
        FxClient.handBurst(el, f.x, f.y, f.z, look.x, look.y, look.z, near);
    }

    private static int slotEl(int slot) {
        int e2;
        Magic.Spell[] sp = PowerHud.spells();
        int[] el = PowerHud.elements();
        if (sp == null || el == null || slot < 0 || slot >= sp.length || sp[slot] == null) {
            return 8;
        }
        Magic.Spell s = sp[slot];
        int e1 = s.which >= 0 && s.which < 8 && el[s.which] >= 0 ? el[s.which] : el[0];
        int n = e2 = s.which2 >= 0 && s.which2 < 8 ? el[s.which2] : -1;
        if (e1 < 0 || e1 >= Magic.ELEMENT_FX.length) {
            return 8;
        }
        return e2 >= 0 && e2 != e1 && e2 < Magic.ELEMENT_FX.length ? Fx.combo(e1, e2) : Magic.ELEMENT_FX[e1];
    }

    private static int slotKind(int slot) {
        Magic.Spell[] sp = PowerHud.spells();
        if (sp == null || slot < 0 || slot >= sp.length || sp[slot] == null) {
            return 41;
        }
        return SLAM_SHAPES.contains("," + sp[slot].shape + ",") ? 42 : 41;
    }

    private static boolean firstPerson(EntityLivingBase p) {
        Minecraft mc = Minecraft.getMinecraft();
        return p == mc.getRenderViewEntity() && mc.gameSettings.thirdPersonView == 0;
    }

    private static Vec3d focus(EntityLivingBase p, boolean near) {
        Vec3d look = p.getLookVec();
        if (near) {
            Vec3d right = new Vec3d(-look.z, 0.0, look.x);
            right = right.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : right.normalize();
            return p.getPositionEyes(1.0f).add(look.scale(0.8)).add(right.scale(0.2)).addVector(0.0, -0.2, 0.0);
        }
        float yaw = p.renderYawOffset * ((float)Math.PI / 180);
        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
        return new Vec3d(p.posX, p.posY + (p.isSneaking() ? 1.0 : 1.3) + look.y * 0.35, p.posZ).add(fwd.scale(0.6));
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        int cs;
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (!SpellAnim.checkWorld(mc) || mc.player == null || mc.isGamePaused()) {
            return;
        }
        EntityPlayerSP me = mc.player;
        St ms = SpellAnim.st(me);
        if (me.isDead || me.getHealth() <= 0.0f) {
            ms.chargeStart = -1.0f;
            ms.relStart = -1.0f;
            SpellAnim.stopCircles(ms);
        }
        boolean cast = false;
        if (SpellKeys.lastCast != seenCast) {
            boolean fresh = seenCast != Long.MIN_VALUE;
            seenCast = SpellKeys.lastCast;
            if (fresh) {
                int slot = prevSlot >= 0 ? prevSlot : SpellKeys.activeSlot;
                SpellAnim.release(me, ms, SpellAnim.slotKind(slot), SpellAnim.slotEl(slot));
                cast = true;
            }
        }
        if ((cs = SpellKeys.chargeSlot) != prevSlot) {
            if (cs >= 0) {
                ms.chargeStart = SpellAnim.age(me, 0.0f);
                ms.el = SpellAnim.slotEl(cs);
                ms.maxRings = SpellKeys.maxRings();
                SpellAnim.startCircles(me, ms);
                SkillNet.NET.sendToServer(new SkillNet.MsgAct(24, cs, ""));
                me.playSound(SoundEvents.EVOCATION_ILLAGER_PREPARE_ATTACK, 0.45f, 1.45f);
            } else {
                ms.chargeStart = -1.0f;
                if (!cast) {
                    SpellAnim.stopCircles(ms);
                    SkillNet.NET.sendToServer(new SkillNet.MsgAct(25, prevSlot, ""));
                }
            }
            prevSlot = cs;
        }
        for (St s : new ArrayList<St>(STATE.values())) {
            float lvl;
            Entity oe = s.owner == null ? null : (Entity)s.owner.get();
            if (!(oe instanceof EntityLivingBase) || s.chargeStart < 0.0f) continue;
            EntityLivingBase p = (EntityLivingBase)oe;
            float now = SpellAnim.age(p, 0.0f);
            if (p != me && (now - s.chargeStart > 140.0f || now < s.chargeStart || p.isDead || p.getHealth() <= 0.0f)) {
                s.chargeStart = -1.0f;
                SpellAnim.stopCircles(s);
                continue;
            }
            if (p.getDistanceSq(me) > 1600.0) continue;
            float f = lvl = p == me ? SpellKeys.charge() : Math.min(1.0f, (now - s.chargeStart) / 60.0f);
            if (s.circles != null) {
                float rings;
                s.circles.rings = rings = p == me ? (float)SpellKeys.rings() + (SpellKeys.rings() < SpellKeys.maxRings() ? SpellKeys.ringProgress() : 0.0f) : Math.min((float)s.maxRings, (now - s.chargeStart) / 12.0f);
                boolean bl = s.circles.ult = s.maxRings >= 10 && rings >= (float)s.maxRings;
                if (s.circles.ult && !s.ultCue) {
                    s.ultCue = true;
                    mc.world.playSound(p.posX, p.posY + 1.0, p.posZ, SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.PLAYERS, 0.35f, 1.6f, false);
                    mc.world.playSound(p.posX, p.posY + 1.0, p.posZ, SoundEvents.EVOCATION_ILLAGER_PREPARE_SUMMON, SoundCategory.PLAYERS, 0.9f, 0.8f, false);
                    if (p == me) {
                        me.sendStatusMessage(new TextComponentString("\u00a7b\u2726 ULTIMATE READY \u00a7f- release to fire at the crosshair"), true);
                    }
                }
            }
            boolean near = SpellAnim.firstPerson(p);
            Vec3d f2 = SpellAnim.focus(p, near);
            FxClient.chargeMote(s.el, f2.x, f2.y, f2.z, lvl, near);
        }
    }

    @SubscribeEvent
    public void onFov(FOVUpdateEvent e) {
        if (kickStart < 0.0f || e.getEntity() != Minecraft.getMinecraft().player) {
            return;
        }
        float d = SpellAnim.age(e.getEntity(), 0.0f) - kickStart;
        if (d < 0.0f || d > 10.0f) {
            kickStart = -1.0f;
            return;
        }
        float f = 1.0f - d / 10.0f;
        e.setNewfov(e.getNewfov() * (1.0f + kickAmp * f * f));
    }

    private static float smooth(float x) {
        x = Math.max(0.0f, Math.min(1.0f, x));
        return x * x * (3.0f - 2.0f * x);
    }

    private static float[] lerp(float[] a, float[] b, float t) {
        float[] o = new float[8];
        for (int i = 0; i < 8; ++i) {
            o[i] = a[i] + (b[i] - a[i]) * t;
        }
        return o;
    }

    /** Degrees to the 8 channels (body x, y; right arm x, y, z; left arm x, y, z) in radians. */
    private static float[] deg(float... d) {
        float[] o = new float[8];
        for (int i = 0; i < 8; ++i) {
            o[i] = d[i] * 0.017453292f;
        }
        return o;
    }

    /** The element a pose follows: a combo uses its first element. */
    static int poseEl(int el) {
        return Fx.primary(el);
    }

    /**
     * Charging stance by element (arm x negative = forward, -180 = straight up; body x positive leans in):
     * fire gathers a ball at the right hip, ice spreads both palms low and still, lightning calls the sky with the
     * right hand, wind circles the hands, earth sinks with fists down, shadow shields the face with a clawed hand
     * back, holy raises both arms in a V, poison cups the hands at the belly; anything else holds the hand out.
     */
    static float[] chargePose(int el, float pitch, float lvl, float age) {
        float tr = (float) Math.sin(age * 2.7) * 0.035f * lvl;
        float sw = (float) Math.sin(age * 0.35);
        float cw = (float) Math.cos(age * 0.35);
        float[] o;
        switch (poseEl(el)) {
            case Fx.FIRE:
                o = deg(-6 + 6 * lvl, 30 + 10 * lvl, -40 - 10 * lvl, -10, 10, -40 - 10 * lvl, 45, -10);
                break;
            case Fx.ICE:
                o = deg(-4, 0, -30 - 20 * lvl, 0, 40 - 10 * lvl, -30 - 20 * lvl, 0, -40 + 10 * lvl);
                tr *= 0.3f;
                break;
            case Fx.LIGHTNING_E:
                o = deg(-12 - 6 * lvl, 16, -165 - 10 * lvl, -10, 14, -85, 20, -10);
                o[5] += pitch * 0.7f;
                tr *= 2.2f;
                break;
            case Fx.WIND:
                o = deg(0, 20 * sw, -80 + 25 * sw, 30 * cw, 10, -80 - 25 * sw, -30 * cw, -10);
                break;
            case Fx.EARTH:
                o = deg(14 + 8 * lvl, 0, -10 + 10 * lvl, 0, 26, -10 + 10 * lvl, 0, -26);
                break;
            case Fx.SHADOW:
                o = deg(16, -20, 30, 20, 20, -110, 60, 0);
                break;
            case Fx.HOLY:
                o = deg(-12 - 8 * lvl, 0, -160, 0, 28 + 6 * lvl, -160, 0, -28 - 6 * lvl);
                break;
            case Fx.POISON:
                o = deg(18, 0, -40, -30, 0, -40, 30, 0);
                break;
            default:
                return new float[]{-0.06f, 0.18f, -1.25f - 0.25f * lvl + pitch * 0.7f + tr, -0.25f, 0.05f, -1.05f - 0.2f * lvl + pitch * 0.5f - tr, 0.6f, -0.05f};
        }
        o[2] += tr;
        o[5] -= tr;
        return o;
    }

    /** Release by element: where the hands end when the spell leaves them (a thrust), before the slam is shared. */
    static float[] thrustPose(int el, float pitch) {
        switch (poseEl(el)) {
            case Fx.FIRE: // both palms driven forward from the hip
                return add(deg(16, -10, -90, -12, 0, -90, 12, 0), pitch, pitch);
            case Fx.ICE: // palms pressed straight ahead, locked
                return add(deg(4, 0, -95, -6, 0, -95, 6, 0), pitch, pitch);
            case Fx.LIGHTNING_E: // the raised hand whips down to point
                return add(deg(18, -20, -100, -14, 0, -20, 10, -30), pitch, 0);
            case Fx.WIND: // a flat sweep across the body
                return add(deg(4, -40, -90, -60, 0, -70, 30, -20), pitch, 0);
            case Fx.EARTH: // a punch driven at the ground
                return deg(30, 0, -50, -10, 0, -30, 10, -20);
            case Fx.SHADOW: // a clawed rake forward
                return add(deg(20, 30, -110, -50, 0, 10, 0, -30), pitch, 0);
            case Fx.HOLY: // both arms brought down onto the target
                return add(deg(10, 0, -100, -8, 6, -100, 8, -6), pitch, pitch);
            case Fx.POISON: // a flicked throw from the belly
                return add(deg(12, -20, -120, -30, 0, -30, 20, -10), pitch, 0);
            default:
                return new float[]{0.12f, -0.35f, -1.65f + pitch, 0.05f, 0.0f, -0.35f, 0.2f, -0.15f};
        }
    }

    private static float[] add(float[] o, float right, float left) {
        o[2] += right;
        o[5] += left;
        return o;
    }

    private static float[] releasePose(int kind, int el, float t, float pitch, float[] charge) {
        if (kind == 42) {
            float[] up = new float[]{-0.18f, 0.0f, -2.9f, 0.1f, 0.15f, -2.9f, -0.1f, -0.15f};
            float[] down = new float[]{0.35f, 0.0f, -0.7f + pitch * 0.3f, 0.25f, 0.0f, -0.7f + pitch * 0.3f, -0.25f, 0.0f};
            if (t < 0.3f) {
                return SpellAnim.lerp(charge, up, SpellAnim.smooth(t / 0.3f));
            }
            return SpellAnim.lerp(up, down, SpellAnim.smooth((t - 0.3f) / 0.2f));
        }
        return SpellAnim.lerp(charge, thrustPose(el, pitch), SpellAnim.smooth(t / 0.22f));
    }

    private static float relWeight(float t) {
        return t < 0.6f ? 1.0f : 1.0f - SpellAnim.smooth((t - 0.6f) / 0.4f);
    }

    static void apply(ModelBiped m, Entity e, float age) {
        if (STATE.isEmpty() || !(e instanceof EntityLivingBase) || age <= 0.0f) {
            return;
        }
        St s = SpellAnim.get(e);
        if (s == null || s.chargeStart < 0.0f && s.relStart < 0.0f) {
            return;
        }
        EntityLivingBase p = (EntityLivingBase)e;
        if (p.isPlayerSleeping() || p.isElytraFlying() || p.getHealth() <= 0.0f) {
            return;
        }
        float pitch = m.bipedHead.rotateAngleX;
        float lvl = s.chargeStart < 0.0f ? 0.0f : (p == Minecraft.getMinecraft().player ? SpellKeys.charge() : Math.min(1.0f, (age - s.chargeStart) / 60.0f));
        float[] charge = SpellAnim.chargePose(s.el, pitch, lvl, age);
        float[] target = null;
        float w = 0.0f;
        if (s.relStart >= 0.0f) {
            float t = (age - s.relStart) / s.relDur;
            if (t >= 1.0f) {
                s.relStart = -1.0f;
            } else if (t >= 0.0f) {
                target = SpellAnim.releasePose(s.rel, s.el, t, pitch, charge);
                w = SpellAnim.relWeight(t);
            }
        }
        if (target == null && s.chargeStart >= 0.0f) {
            target = charge;
            w = SpellAnim.smooth((age - s.chargeStart) / 4.0f);
        }
        if (target == null || w <= 0.0f) {
            return;
        }
        float[] v = MartialAnim.vanilla(m);
        float[] o = (float[])v.clone();
        for (int i = 0; i < 8; ++i) {
            o[i] = v[i] + (target[i] - v[i]) * w;
        }
        MartialAnim.write(m, o, m.isSneak);
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public void onHand(RenderSpecificHandEvent e) {
        float t;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (p == null || STATE.isEmpty()) {
            return;
        }
        St s = SpellAnim.get(p);
        if (s == null || s.chargeStart < 0.0f && s.relStart < 0.0f) {
            return;
        }
        float pt = e.getPartialTicks();
        float age = SpellAnim.age(p, pt);
        float lift = s.chargeStart >= 0.0f ? SpellAnim.smooth((age - s.chargeStart) / 4.0f) : 0.0f;
        float dx = 0.0f;
        float dy = 0.0f;
        float dz = 0.0f;
        if (s.relStart >= 0.0f && (t = (age - s.relStart) / s.relDur) >= 0.0f && t < 1.0f) {
            float w = SpellAnim.relWeight(t);
            if (s.rel == 42) {
                float up = SpellAnim.smooth(t / 0.3f);
                float down = SpellAnim.smooth((t - 0.3f) / 0.2f);
                dy = (0.32f * up * (1.0f - down) - 0.1f * down) * w;
                dz = -0.2f * down * w;
            } else {
                float hit = SpellAnim.smooth(t / 0.22f);
                dy = 0.05f * hit * w;
                dz = -0.4f * hit * w;
            }
        }
        if (lift <= 0.001f && Math.abs(dy) + Math.abs(dz) < 0.001f) {
            return;
        }
        boolean mainHand = e.getHand() == EnumHand.MAIN_HAND;
        ItemStack renderStack = e.getItemStack();
        if (!mainHand && renderStack.isEmpty()) {
            renderStack = PairRender.copyFor(p);
            if (renderStack.isEmpty()) {
                return;
            }
        }
        float side = p.getPrimaryHand() == EnumHandSide.RIGHT == mainHand ? 1.0f : -1.0f;
        float lvl = s.chargeStart >= 0.0f ? SpellKeys.charge() : 0.0f;
        float tremble = (float)Math.sin((double)age * 2.7) * 0.012f * lvl * lift;
        e.setCanceled(true);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)(-0.1f * side * lift + dx), (float)(0.13f * lift + tremble + dy), (float)(-0.08f * lift + dz));
        GlStateManager.rotate((float)(-10.0f * lift), (float)1.0f, (float)0.0f, (float)0.0f);
        mc.getItemRenderer().renderItemInFirstPerson(p, pt, e.getInterpolatedPitch(), e.getHand(), e.getSwingProgress(), renderStack, e.getEquipProgress());
        GlStateManager.popMatrix();
    }

    static {
        prevSlot = -1;
        seenCast = Long.MIN_VALUE;
        kickStart = -1.0f;
    }

    private static final class St {
        float chargeStart = -1.0f;
        int el = 8;
        float relStart = -1.0f;
        int rel = 41;
        float relDur = 9.0f;
        int maxRings;
        FxMesh.CastCircles circles;
        boolean ultCue;
        WeakReference<Entity> owner;

        private St() {
        }
    }
}

