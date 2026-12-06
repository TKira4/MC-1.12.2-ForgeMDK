/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.CombatClient;
import com.imba.undyingarcana.MartialAnim;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.SkillNet;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public final class ParryAnim {
    private static final int GUARD = 50;
    private static final int END = 51;
    private static final int PARRY = 52;
    private static final int BLOCK = 53;
    private static final int BREAK = 54;
    private static final Map<Integer, St> STATE = new HashMap<Integer, St>();
    private static World lastWorld;
    private static final float[] GUARD_POSE;
    private static final float[] PARRY_POSE;
    private static final float[] BLOCK_POSE;
    private static final float[] BREAK_POSE;

    static boolean handles(int pose) {
        return pose >= 50 && pose <= 54;
    }

    private static float age(Entity e, float pt) {
        return (float)e.ticksExisted + pt;
    }

    private static St get(Entity e, boolean make) {
        St s;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world != lastWorld) {
            STATE.clear();
            lastWorld = mc.world;
        }
        if ((s = STATE.get(e.getEntityId())) != null && (s.owner == null || s.owner.get() != e)) {
            STATE.remove(e.getEntityId());
            s = null;
        }
        if (s == null && make) {
            if (STATE.size() > 64) {
                STATE.clear();
            }
            s = new St();
            s.owner = new WeakReference<Entity>(e);
            STATE.put(e.getEntityId(), s);
        }
        return s;
    }

    public static void receive(SkillNet.MsgPose m) {
        boolean me;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            return;
        }
        Entity e = mc.world.getEntityByID(m.entity);
        if (!(e instanceof EntityPlayer)) {
            return;
        }
        boolean bl = me = e == mc.player;
        if (me && m.pose == 50 && !CombatClient.parryHeld()) {
            return;
        }
        St s = ParryAnim.get(e, true);
        float now = ParryAnim.age(e, 0.0f);
        if (m.pose == 50) {
            ParryAnim.setGuard(s, true, now);
        } else if (m.pose == 51) {
            ParryAnim.setGuard(s, false, now);
        } else {
            s.evt = m.pose;
            s.evtStart = now;
            s.evtDur = Math.max(4, m.dur);
            if (m.pose == 54) {
                ParryAnim.setGuard(s, false, now);
            }
        }
    }

    private static void setGuard(St s, boolean on, float now) {
        if (s.guard == on) {
            return;
        }
        s.guard = on;
        if (on) {
            s.guardStart = now;
        } else {
            s.guardEnd = now;
        }
    }

    static void localGuard(boolean on) {
        SkillNet.MsgPower d;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) {
            return;
        }
        if (on && (d = PowerHud.data) != null && d.stamina < 8 && !mc.player.capabilities.isCreativeMode) {
            return;
        }
        ParryAnim.setGuard(ParryAnim.get(mc.player, true), on, ParryAnim.age(mc.player, 0.0f));
    }

    private static float smooth(float x) {
        x = Math.max(0.0f, Math.min(1.0f, x));
        return x * x * (3.0f - 2.0f * x);
    }

    private static float guardW(St s, float age) {
        if (age <= 0.0f) {
            return 0.0f;
        }
        if (s.guard) {
            return s.guardStart < 0.0f || age < s.guardStart ? 0.0f : ParryAnim.smooth((age - s.guardStart) / 2.5f);
        }
        return s.guardEnd < 0.0f || age < s.guardEnd ? 0.0f : 1.0f - ParryAnim.smooth((age - s.guardEnd) / 4.0f);
    }

    private static float evtT(St s, float age) {
        if (s.evt < 0) {
            return -1.0f;
        }
        float t = (age - s.evtStart) / s.evtDur;
        if (t >= 1.0f || t < 0.0f) {
            s.evt = -1;
            return -1.0f;
        }
        return t;
    }

    private static float pulse(float t, float in, float out) {
        return t < in ? ParryAnim.smooth(t / in) : (t < out ? 1.0f : 1.0f - ParryAnim.smooth((t - out) / (1.0f - out)));
    }

    private static float[] lerp(float[] a, float[] b, float t) {
        float[] o = new float[8];
        for (int i = 0; i < 8; ++i) {
            o[i] = a[i] + (b[i] - a[i]) * t;
        }
        return o;
    }

    static void apply(ModelBiped m, Entity e, float age) {
        float[] base;
        if (STATE.isEmpty() || !(e instanceof EntityPlayer) || age <= 0.0f) {
            return;
        }
        EntityPlayer p = (EntityPlayer)e;
        St s = ParryAnim.get(e, false);
        if (s == null || p.isHandActive() || p.isPlayerSleeping() || p.isElytraFlying() || p.getHealth() <= 0.0f) {
            return;
        }
        float g = ParryAnim.guardW(s, age);
        float t = ParryAnim.evtT(s, age);
        if (g <= 0.0f && t < 0.0f) {
            return;
        }
        float[] v = MartialAnim.vanilla(m);
        float[] target = base = ParryAnim.lerp(v, GUARD_POSE, g);
        if (t >= 0.0f) {
            if (s.evt == 52) {
                target = ParryAnim.lerp(ParryAnim.lerp(v, GUARD_POSE, Math.max(g, 1.0f - t)), PARRY_POSE, ParryAnim.pulse(t, 0.22f, 0.45f));
            } else if (s.evt == 53) {
                float k = ParryAnim.pulse(t, 0.18f, 0.3f);
                float[] b = (float[])BLOCK_POSE.clone();
                b[0] = b[0] + (float)Math.sin(t * 30.0f) * 0.04f * (1.0f - t);
                target = ParryAnim.lerp(base, b, k * Math.max(g, 0.6f));
            } else if (s.evt == 54) {
                float k = ParryAnim.pulse(t, 0.15f, 0.5f);
                float[] slump = new float[]{0.25f, 0.0f, -0.2f, 0.0f, 0.2f, -0.2f, 0.0f, -0.2f};
                target = ParryAnim.lerp(ParryAnim.lerp(v, slump, ParryAnim.smooth((t - 0.4f) / 0.3f) * (1.0f - ParryAnim.smooth((t - 0.8f) / 0.2f))), BREAK_POSE, k);
            }
        }
        MartialAnim.write(m, ParryAnim.mergeLegs(v, target), m.isSneak);
    }

    private static float[] mergeLegs(float[] v, float[] upper) {
        float[] o = (float[])v.clone();
        System.arraycopy(upper, 0, o, 0, 8);
        return o;
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public void onHand(RenderSpecificHandEvent e) {
        boolean main;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (p == null || STATE.isEmpty() || p.isHandActive()) {
            return;
        }
        St s = ParryAnim.get(p, false);
        if (s == null) {
            return;
        }
        float pt = e.getPartialTicks();
        float age = ParryAnim.age(p, pt);
        float g = ParryAnim.guardW(s, age);
        float t = ParryAnim.evtT(s, age);
        if (g <= 0.001f && t < 0.0f) {
            return;
        }
        boolean bl = main = e.getHand() == EnumHand.MAIN_HAND;
        ItemStack renderStack = e.getItemStack();
        if (!main && renderStack.isEmpty()) {
            renderStack = PairRender.copyFor(p);
            if (renderStack.isEmpty()) {
                return;
            }
        }
        float side = p.getPrimaryHand() == EnumHandSide.RIGHT == main ? 1.0f : -1.0f;
        float tx = (main ? -0.34f : 0.12f) * side * g;
        float ty = (main ? 0.1f : -0.06f) * g;
        float tz = -0.05f * g;
        float rz = (main ? 62.0f : 20.0f) * side * g;
        float rx = (main ? -18.0f : 0.0f) * g;
        float ry = 0.0f;
        if (t >= 0.0f) {
            if (s.evt == 52) {
                float k = ParryAnim.pulse(t, 0.2f, 0.4f);
                tx += 0.28f * side * k;
                ty += 0.06f * k;
                tz -= 0.12f * k;
                rz -= 58.0f * side * k;
                ry -= 28.0f * side * k;
            } else if (s.evt == 53) {
                float k = ParryAnim.pulse(t, 0.15f, 0.3f);
                ty -= 0.05f * k;
                tz += 0.14f * k;
                rx += 10.0f * k;
            } else if (s.evt == 54) {
                float k = ParryAnim.pulse(t, 0.12f, 0.45f);
                tx += 0.18f * side * k;
                ty -= 0.38f * k;
                tz += 0.1f * k;
                rz += 30.0f * side * k;
                rx += 25.0f * k;
            }
        }
        e.setCanceled(true);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float)tx, (float)ty, (float)tz);
        GlStateManager.rotate((float)rz, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.rotate((float)rx, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)ry, (float)0.0f, (float)1.0f, (float)0.0f);
        mc.getItemRenderer().renderItemInFirstPerson(p, pt, e.getInterpolatedPitch(), e.getHand(), e.getSwingProgress(), renderStack, e.getEquipProgress());
        GlStateManager.popMatrix();
    }

    static {
        GUARD_POSE = new float[]{0.08f, -0.2f, -1.45f, -0.62f, 0.12f, -1.05f, 0.62f, -0.05f};
        PARRY_POSE = new float[]{-0.05f, 0.45f, -1.95f, 0.55f, 0.35f, -0.7f, 0.35f, -0.25f};
        BLOCK_POSE = new float[]{-0.14f, -0.12f, -1.1f, -0.75f, 0.18f, -0.8f, 0.75f, -0.1f};
        BREAK_POSE = new float[]{-0.3f, 0.1f, -2.35f, 0.25f, 0.95f, -2.15f, -0.25f, -0.95f};
    }

    private static final class St {
        boolean guard;
        float guardStart = -1.0f;
        float guardEnd = -1.0f;
        int evt = -1;
        float evtStart;
        float evtDur;
        WeakReference<Entity> owner;

        private St() {
        }
    }
}

