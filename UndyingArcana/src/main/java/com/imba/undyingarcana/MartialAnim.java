/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.apache.logging.log4j.LogManager
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.ParryAnim;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellAnim;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.client.renderer.entity.layers.LayerCustomHead;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;

@SideOnly(value=Side.CLIENT)
public final class MartialAnim {
    private static final int N = 14;
    private static final float[] STANCE = new float[]{0.05f, -0.25f, -1.1f, -0.2f, 0.15f, -1.35f, 0.55f, -0.1f, 0.15f, 0.0f, 0.06f, -0.18f, 0.0f, -0.06f};
    private static final int BX = 0;
    private static final int BY = 1;
    private static final int RAX = 2;
    private static final int RAY = 3;
    private static final int RAZ = 4;
    private static final int LAX = 5;
    private static final int LAY = 6;
    private static final int LAZ = 7;
    private static final int RLX = 8;
    private static final int RLY = 9;
    private static final int RLZ = 10;
    private static final int LLX = 11;
    private static final int LLY = 12;
    private static final int LLZ = 13;
    private static final Clip JAB_R = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.4f), MartialAnim.mod(STANCE, 1.0f, 0.45f, 2.0f, -1.62f, 3.0f, -0.05f, 4.0f, 0.0f, 5.0f, -1.3f, 6.0f, 0.75f), Float.valueOf(1.0f), STANCE);
    private static final Clip JAB_L = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.4f), MartialAnim.mod(STANCE, 1.0f, -0.6f, 5.0f, -1.62f, 6.0f, 0.05f, 7.0f, 0.0f, 2.0f, -1.15f, 3.0f, -0.45f), Float.valueOf(1.0f), STANCE);
    private static final Clip HOOK = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.25f), MartialAnim.mod(STANCE, 1.0f, -0.5f, 2.0f, -1.45f, 3.0f, 0.7f, 4.0f, 0.3f), Float.valueOf(0.55f), MartialAnim.mod(STANCE, 1.0f, 0.6f, 2.0f, -1.5f, 3.0f, -0.6f, 4.0f, 0.1f, 5.0f, -1.2f), Float.valueOf(0.75f), MartialAnim.mod(STANCE, 1.0f, 0.75f, 2.0f, -1.4f, 3.0f, -0.9f, 4.0f, 0.1f, 5.0f, -1.1f), Float.valueOf(1.0f), STANCE);
    private static final Clip UPPERCUT = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.3f), MartialAnim.mod(STANCE, 0.0f, 0.25f, 1.0f, -0.3f, 2.0f, -0.25f, 3.0f, 0.0f, 4.0f, 0.25f, 8.0f, 0.25f, 11.0f, -0.35f), Float.valueOf(0.55f), MartialAnim.mod(STANCE, 0.0f, -0.2f, 1.0f, 0.35f, 2.0f, -2.9f, 3.0f, -0.2f, 4.0f, 0.05f, 5.0f, -1.2f), Float.valueOf(0.75f), MartialAnim.mod(STANCE, 0.0f, -0.15f, 1.0f, 0.3f, 2.0f, -2.75f, 3.0f, -0.2f, 4.0f, 0.05f, 5.0f, -1.2f), Float.valueOf(1.0f), STANCE);
    private static final Clip KICK_R = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.3f), MartialAnim.mod(STANCE, 0.0f, -0.12f, 8.0f, -1.0f, 10.0f, 0.0f, 2.0f, -0.8f), Float.valueOf(0.5f), MartialAnim.mod(STANCE, 0.0f, -0.3f, 8.0f, -1.65f, 10.0f, 0.05f, 2.0f, -0.4f, 4.0f, 0.35f, 5.0f, -1.2f), Float.valueOf(0.75f), MartialAnim.mod(STANCE, 0.0f, -0.15f, 8.0f, -1.0f, 2.0f, -0.8f), Float.valueOf(1.0f), STANCE);
    private static final Clip KICK_L = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.3f), MartialAnim.mod(STANCE, 0.0f, -0.12f, 11.0f, -1.0f, 13.0f, 0.0f, 5.0f, -0.9f), Float.valueOf(0.5f), MartialAnim.mod(STANCE, 0.0f, -0.3f, 11.0f, -1.65f, 13.0f, -0.05f, 5.0f, -0.45f, 7.0f, -0.35f, 2.0f, -1.2f), Float.valueOf(0.75f), MartialAnim.mod(STANCE, 0.0f, -0.15f, 11.0f, -1.0f, 5.0f, -0.9f), Float.valueOf(1.0f), STANCE);
    private static final float[] SPIN_POSE = MartialAnim.mod(STANCE, 0.0f, -0.1f, 1.0f, 0.0f, 2.0f, -0.2f, 3.0f, 0.0f, 4.0f, 1.3f, 5.0f, -0.2f, 6.0f, 0.0f, 7.0f, -1.3f, 8.0f, -0.3f, 10.0f, 1.2f, 11.0f, 0.0f, 13.0f, -0.05f);
    private static final Clip SPIN = new Clip(-720.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.15f), SPIN_POSE, Float.valueOf(0.85f), SPIN_POSE, Float.valueOf(1.0f), STANCE);
    private static final float[] SWEEP_POSE = MartialAnim.mod(STANCE, 0.0f, 0.4f, 1.0f, 0.0f, 2.0f, -0.4f, 3.0f, 0.0f, 4.0f, 0.6f, 5.0f, -0.4f, 6.0f, 0.0f, 7.0f, -0.6f, 8.0f, -1.4f, 10.0f, 0.0f, 11.0f, 0.2f);
    private static final Clip SWEEP = new Clip(-360.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.15f), SWEEP_POSE, Float.valueOf(0.8f), SWEEP_POSE, Float.valueOf(1.0f), STANCE);
    private static final Clip SKYDROP = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.1f), MartialAnim.mod(STANCE, 0.0f, 0.0f, 1.0f, 0.0f, 2.0f, -2.8f, 3.0f, 0.0f, 4.0f, 0.3f, 5.0f, -2.8f, 6.0f, 0.0f, 7.0f, -0.3f, 8.0f, 0.3f, 11.0f, 0.3f), Float.valueOf(0.55f), MartialAnim.mod(STANCE, 0.0f, 0.3f, 1.0f, 0.0f, 2.0f, -1.5f, 3.0f, 0.0f, 4.0f, 0.2f, 5.0f, -1.5f, 6.0f, 0.0f, 7.0f, -0.2f, 8.0f, -1.3f, 11.0f, -1.3f), Float.valueOf(0.65f), MartialAnim.mod(STANCE, 0.0f, 0.0f, 1.0f, 0.0f, 2.0f, -2.6f, 3.0f, 0.0f, 4.0f, 0.2f, 5.0f, -2.6f, 6.0f, 0.0f, 7.0f, -0.2f, 8.0f, 0.0f, 11.0f, 0.3f), Float.valueOf(0.85f), MartialAnim.mod(STANCE, 0.0f, 0.45f, 1.0f, 0.0f, 2.0f, -0.5f, 3.0f, 0.0f, 4.0f, 0.9f, 5.0f, -0.5f, 6.0f, 0.0f, 7.0f, -0.9f, 8.0f, -0.4f, 11.0f, 0.4f), Float.valueOf(1.0f), STANCE);
    private static final Clip CLAW_R = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.3f), MartialAnim.mod(STANCE, 1.0f, 0.35f, 2.0f, -2.6f, 3.0f, 0.3f, 4.0f, 0.5f), Float.valueOf(0.6f), MartialAnim.mod(STANCE, 0.0f, 0.2f, 1.0f, -0.45f, 2.0f, -0.9f, 3.0f, -0.6f, 4.0f, -0.2f), Float.valueOf(1.0f), STANCE);
    private static final Clip CLAW_L = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.3f), MartialAnim.mod(STANCE, 1.0f, -0.35f, 5.0f, -2.6f, 6.0f, -0.3f, 7.0f, -0.5f), Float.valueOf(0.6f), MartialAnim.mod(STANCE, 0.0f, 0.2f, 1.0f, 0.45f, 5.0f, -0.9f, 6.0f, 0.6f, 7.0f, 0.2f), Float.valueOf(1.0f), STANCE);
    private static final Clip STONE_R = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.35f), MartialAnim.mod(STANCE, 1.0f, 0.6f, 2.0f, -0.6f, 3.0f, 0.4f), Float.valueOf(0.6f), MartialAnim.mod(STANCE, 0.0f, 0.3f, 1.0f, -0.55f, 2.0f, -1.65f, 3.0f, -0.1f, 11.0f, -0.5f), Float.valueOf(1.0f), STANCE);
    private static final Clip STONE_L = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.35f), MartialAnim.mod(STANCE, 1.0f, -0.6f, 5.0f, -0.6f, 6.0f, -0.4f), Float.valueOf(0.6f), MartialAnim.mod(STANCE, 0.0f, 0.3f, 1.0f, 0.55f, 5.0f, -1.65f, 6.0f, 0.1f, 8.0f, -0.5f), Float.valueOf(1.0f), STANCE);
    private static final Clip PALM_R = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.25f), MartialAnim.mod(STANCE, 0.0f, -0.08f, 1.0f, 0.70f, 2.0f, -0.35f, 3.0f, 0.35f, 4.0f, 0.25f, 5.0f, -0.70f, 6.0f, -0.55f, 8.0f, 0.25f, 11.0f, -0.35f), Float.valueOf(0.45f), MartialAnim.mod(STANCE, 0.0f, 0.32f, 1.0f, -0.60f, 2.0f, -1.62f, 3.0f, -0.30f, 5.0f, -0.25f, 6.0f, -0.20f, 7.0f, -0.45f, 8.0f, -0.75f, 11.0f, 0.65f), Float.valueOf(0.7f), MartialAnim.mod(STANCE, 0.0f, 0.32f, 1.0f, -0.60f, 2.0f, -1.62f, 3.0f, -0.30f, 5.0f, -0.25f, 6.0f, -0.20f, 7.0f, -0.45f, 8.0f, -0.75f, 11.0f, 0.65f), Float.valueOf(1.0f), STANCE);
    private static final Clip PALM_L = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.25f), MartialAnim.mod(STANCE, 0.0f, -0.08f, 1.0f, -0.70f, 5.0f, -0.35f, 6.0f, -0.35f, 7.0f, -0.25f, 2.0f, -0.70f, 3.0f, 0.55f, 11.0f, 0.25f, 8.0f, -0.35f), Float.valueOf(0.45f), MartialAnim.mod(STANCE, 0.0f, 0.32f, 1.0f, 0.60f, 5.0f, -1.62f, 6.0f, 0.30f, 2.0f, -0.25f, 3.0f, 0.20f, 4.0f, 0.45f, 11.0f, -0.75f, 8.0f, 0.65f), Float.valueOf(0.7f), MartialAnim.mod(STANCE, 0.0f, 0.32f, 1.0f, 0.60f, 5.0f, -1.62f, 6.0f, 0.30f, 2.0f, -0.25f, 3.0f, 0.20f, 4.0f, 0.45f, 11.0f, -0.75f, 8.0f, 0.65f), Float.valueOf(1.0f), STANCE);
    private static final Clip ARC_R = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.3f), MartialAnim.mod(STANCE, 1.0f, -0.2f, 2.0f, -0.8f, 5.0f, -1.6f), Float.valueOf(0.55f), MartialAnim.mod(STANCE, 1.0f, 0.3f, 2.0f, -2.1f, 3.0f, -0.1f, 5.0f, -0.4f), Float.valueOf(1.0f), STANCE);
    private static final Clip ARC_L = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.3f), MartialAnim.mod(STANCE, 1.0f, 0.2f, 5.0f, -0.8f, 2.0f, -1.6f), Float.valueOf(0.55f), MartialAnim.mod(STANCE, 1.0f, -0.3f, 5.0f, -2.1f, 6.0f, 0.1f, 2.0f, -0.4f), Float.valueOf(1.0f), STANCE);
    private static final Clip REND = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.3f), MartialAnim.mod(STANCE, 2.0f, -2.7f, 4.0f, 0.4f, 5.0f, -2.7f, 7.0f, -0.4f, 0.0f, -0.15f), Float.valueOf(0.55f), MartialAnim.mod(STANCE, 0.0f, 0.35f, 2.0f, -0.6f, 3.0f, -0.6f, 5.0f, -0.6f, 6.0f, 0.6f), Float.valueOf(0.8f), MartialAnim.mod(STANCE, 0.0f, 0.3f, 2.0f, -0.5f, 3.0f, -0.7f, 5.0f, -0.5f, 6.0f, 0.7f), Float.valueOf(1.0f), STANCE);
    private static final Clip SLAM = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.35f), MartialAnim.mod(STANCE, 0.0f, -0.2f, 2.0f, -3.0f, 5.0f, -3.0f), Float.valueOf(0.6f), MartialAnim.mod(STANCE, 0.0f, 0.6f, 2.0f, -0.9f, 5.0f, -0.9f, 8.0f, -0.4f, 11.0f, 0.3f), Float.valueOf(0.8f), MartialAnim.mod(STANCE, 0.0f, 0.6f, 2.0f, -0.8f, 5.0f, -0.8f, 8.0f, -0.4f, 11.0f, 0.3f), Float.valueOf(1.0f), STANCE);
    private static final Clip BLAST = new Clip(0.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.25f), MartialAnim.mod(STANCE, 0.0f, -0.15f, 2.0f, -0.7f, 5.0f, -0.7f), Float.valueOf(0.5f), MartialAnim.mod(STANCE, 0.0f, 0.35f, 2.0f, -1.6f, 3.0f, -0.2f, 5.0f, -1.6f, 6.0f, 0.2f, 8.0f, -0.9f, 11.0f, 0.4f), Float.valueOf(0.8f), MartialAnim.mod(STANCE, 0.0f, 0.35f, 2.0f, -1.6f, 3.0f, -0.2f, 5.0f, -1.6f, 6.0f, 0.2f, 8.0f, -0.9f, 11.0f, 0.4f), Float.valueOf(1.0f), STANCE);
    private static final Clip BURST = new Clip(360.0f, Float.valueOf(0.0f), STANCE, Float.valueOf(0.2f), MartialAnim.mod(STANCE, 0.0f, -0.2f, 2.0f, -0.3f, 4.0f, 2.4f, 5.0f, -0.3f, 7.0f, -2.4f), Float.valueOf(0.8f), MartialAnim.mod(STANCE, 0.0f, -0.2f, 2.0f, -0.3f, 4.0f, 2.4f, 5.0f, -0.3f, 7.0f, -2.4f), Float.valueOf(1.0f), STANCE);
    private static final Map<Integer, St> STATE;
    private static World lastWorld;
    private static final float GUARD_TICKS = 100.0f;
    private static final float FADE = 10.0f;
    private static final Set<RenderPlayer> SWAPPED;
    private static boolean failed;
    private static final Set<Integer> PUSHED;
    private static Method armFirstPerson;
    private static boolean armLookup;

    private static float[] mod(float[] base, float ... kv) {
        float[] o = (float[])base.clone();
        int i = 0;
        while (i + 1 < kv.length) {
            o[(int)kv[i]] = kv[i + 1];
            i += 2;
        }
        return o;
    }

    private static Clip clip(int pose) {
        switch (pose) {
            case 1: {
                return UPPERCUT;
            }
            case 2: {
                return HOOK;
            }
            case 3: {
                return JAB_L;
            }
            case 4: {
                return JAB_R;
            }
            case 5: {
                return KICK_R;
            }
            case 9: {
                return KICK_L;
            }
            case 6: {
                return SPIN;
            }
            case 7: {
                return SWEEP;
            }
            case 8: {
                return SKYDROP;
            }
            case 10: {
                return REND;
            }
            case 11: {
                return SLAM;
            }
            case 12: {
                return BLAST;
            }
            case 13: {
                return BURST;
            }
        }
        return null;
    }

    private static St get(Entity e) {
        St s = STATE.get(e.getEntityId());
        if (s != null && (s.owner == null || s.owner.get() != e)) {
            STATE.remove(e.getEntityId());
            return null;
        }
        return s;
    }

    private static float age(Entity e, float partial) {
        return (float)e.ticksExisted + partial;
    }

    public static void receive(SkillNet.MsgPose m) {
        St s;
        Entity e;
        if (SpellAnim.handles(m.pose)) {
            SpellAnim.receive(m);
            return;
        }
        if (ParryAnim.handles(m.pose)) {
            ParryAnim.receive(m);
            return;
        }
        if (PlayerMotion.handles(m.pose)) {
            PlayerMotion.receive(m);
            return;
        }
        if (m.pose >= 200) {
            WeaponAnim.receive(m);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            STATE.clear();
            lastWorld = null;
            return;
        }
        if (mc.world != lastWorld) {
            STATE.clear();
            lastWorld = mc.world;
        }
        if (!((e = mc.world.getEntityByID(m.entity)) instanceof EntityPlayer)) {
            return;
        }
        if (STATE.size() > 64) {
            STATE.clear();
        }
        if ((s = MartialAnim.get(e)) == null) {
            s = new St();
            s.owner = new WeakReference<Entity>(e);
            STATE.put(m.entity, s);
        }
        float now = MartialAnim.age(e, mc.getRenderPartialTicks());
        s.style = m.style;
        s.combatUntil = now + 100.0f;
        if (m.pose != 0 && MartialAnim.clip(m.pose) != null) {
            s.pose = m.pose;
            s.start = now;
            s.dur = Math.max(2, m.dur);
        }
    }

    private static void trackSwing(St s, float sp) {
        if (sp > 0.01f) {
            if (!s.swinging || sp < s.lastSwing - 0.15f) {
                s.left = !s.left;
            }
            s.swinging = true;
            s.lastSwing = sp;
        } else if (sp <= 0.001f) {
            s.swinging = false;
            s.lastSwing = 0.0f;
        }
    }

    private static boolean animates(Entity e) {
        return e instanceof EntityPlayer && !e.isDead && ((EntityPlayer)e).getHealth() > 0.0f && !e.isRiding() && !((EntityPlayer)e).isPlayerSleeping() && !((EntityPlayer)e).isElytraFlying() && Martial.martialHands((EntityPlayer)e) && !((EntityPlayer)e).isHandActive();
    }

    private static Object[] current(St s, Entity e, float age, float swing) {
        if (s.pose >= 0) {
            float t = (age - s.start) / s.dur;
            if (t >= 0.0f && t < 1.0f) {
                return new Object[]{MartialAnim.clip(s.pose), Float.valueOf(t)};
            }
            s.pose = -1;
        }
        if (swing > 0.0f) {
            Clip c;
            switch (s.style) {
                case 1: c = s.left ? KICK_L : KICK_R; break;
                case 2: c = s.left ? CLAW_L : CLAW_R; break;
                case 3: c = s.left ? STONE_L : STONE_R; break;
                case 4: c = s.left ? PALM_L : PALM_R; break;
                case 5: c = s.left ? ARC_L : ARC_R; break;
                default: c = s.left ? JAB_L : JAB_R;
            }
            return new Object[]{c, Float.valueOf(swing)};
        }
        return null;
    }

    static void apply(ModelBiped m, Entity e, float age, float limbAmount) {
        if (!(e instanceof EntityPlayer) || age <= 0.0f) {
            return;
        }
        St s = MartialAnim.get(e);
        if (s == null || s.style < 0 || !MartialAnim.animates(e)) {
            return;
        }
        MartialAnim.trackSwing(s, m.swingProgress);
        Object[] cur = MartialAnim.current(s, e, age, m.swingProgress);
        float guard = Math.max(0.0f, Math.min(1.0f, (s.combatUntil - age) / 10.0f));
        if (cur == null && guard <= 0.0f) {
            return;
        }
        float[] v = MartialAnim.vanilla(m);
        float[] target = cur != null ? ((Clip)cur[0]).at(((Float)cur[1]).floatValue()) : STANCE;
        float wArms = cur != null ? 1.0f : guard;
        float walk = Math.min(1.0f, limbAmount * 3.0f);
        float wLegs = cur != null && ((Clip)cur[0]).legs ? 1.0f : Math.max(guard, cur != null ? 1.0f : 0.0f) * (1.0f - walk);
        float[] o = new float[14];
        for (int i = 0; i < 14; ++i) {
            float w = i >= 8 ? wLegs : wArms;
            o[i] = v[i] + (target[i] - v[i]) * w;
        }
        MartialAnim.write(m, o, m.isSneak);
    }

    static float[] vanilla(ModelBiped m) {
        return new float[]{m.bipedBody.rotateAngleX, m.bipedBody.rotateAngleY, m.bipedRightArm.rotateAngleX, m.bipedRightArm.rotateAngleY - m.bipedBody.rotateAngleY, m.bipedRightArm.rotateAngleZ, m.bipedLeftArm.rotateAngleX, m.bipedLeftArm.rotateAngleY - m.bipedBody.rotateAngleY, m.bipedLeftArm.rotateAngleZ, m.bipedRightLeg.rotateAngleX, m.bipedRightLeg.rotateAngleY, m.bipedRightLeg.rotateAngleZ, m.bipedLeftLeg.rotateAngleX, m.bipedLeftLeg.rotateAngleY, m.bipedLeftLeg.rotateAngleZ};
    }

    static void write(ModelBiped m, float[] o, boolean sneak) {
        float b = o[1];
        m.bipedBody.rotateAngleX = sneak ? Math.max(o[0], 0.5f) : o[0];
        m.bipedBody.rotateAngleY = b;
        m.bipedRightArm.rotationPointZ = (float)Math.sin(b) * 5.0f;
        m.bipedRightArm.rotationPointX = (float)(-Math.cos(b)) * 5.0f;
        m.bipedLeftArm.rotationPointZ = (float)(-Math.sin(b)) * 5.0f;
        m.bipedLeftArm.rotationPointX = (float)Math.cos(b) * 5.0f;
        m.bipedRightArm.rotateAngleX = o[2];
        m.bipedRightArm.rotateAngleY = o[3] + b;
        m.bipedRightArm.rotateAngleZ = o[4];
        m.bipedLeftArm.rotateAngleX = o[5];
        m.bipedLeftArm.rotateAngleY = o[6] + b;
        m.bipedLeftArm.rotateAngleZ = o[7];
        m.bipedRightLeg.rotateAngleX = o[8];
        m.bipedRightLeg.rotateAngleY = o[9];
        m.bipedRightLeg.rotateAngleZ = o[10];
        m.bipedLeftLeg.rotateAngleX = o[11];
        m.bipedLeftLeg.rotateAngleY = o[12];
        m.bipedLeftLeg.rotateAngleZ = o[13];
        if (Math.abs(m.bipedBody.rotateAngleX) > 0.02f || Math.abs(m.bipedBody.rotateAngleY) > 0.02f
                || m.bipedBody.rotationPointY != 0.0f || m.bipedBody.rotationPointZ != 0.0f) {
            // Keep torso, neck, shoulders and head attached to the hips whenever the body leans or twists
            MobAnimClient.hipPivot(m, false);
        }
        ModelBase.copyModelAngles((ModelRenderer)m.bipedHead, (ModelRenderer)m.bipedHeadwear);
        if (m instanceof PlayerModel) {
            PlayerModel pm = (PlayerModel) m;
            pm.syncJointWear();
        }
        if (m instanceof ModelPlayer) {
            ModelPlayer p = (ModelPlayer)m;
            ModelBase.copyModelAngles((ModelRenderer)m.bipedLeftLeg, (ModelRenderer)p.bipedLeftLegwear);
            ModelBase.copyModelAngles((ModelRenderer)m.bipedRightLeg, (ModelRenderer)p.bipedRightLegwear);
            ModelBase.copyModelAngles((ModelRenderer)m.bipedLeftArm, (ModelRenderer)p.bipedLeftArmwear);
            ModelBase.copyModelAngles((ModelRenderer)m.bipedRightArm, (ModelRenderer)p.bipedRightArmwear);
            ModelBase.copyModelAngles((ModelRenderer)m.bipedBody, (ModelRenderer)p.bipedBodyWear);
        }
    }

    /** Writes articulated elbow, knee and held-item wrist angles when running on our PlayerModel. */
    static void writeJoints(ModelBiped m, float rElbow, float lElbow, float rKnee, float lKnee, float wristPitch, float wristRoll, boolean rightPrimary) {
        if (!(m instanceof PlayerModel)) {
            return;
        }
        PlayerModel pm = (PlayerModel) m;
        pm.rightForearm.rotateAngleX = Math.min(0.0f, rElbow);
        pm.leftForearm.rotateAngleX = Math.min(0.0f, lElbow);
        pm.rightShin.rotateAngleX = Math.max(0.0f, rKnee);
        pm.leftShin.rotateAngleX = Math.max(0.0f, lKnee);
        pm.wristPitch = wristPitch;
        pm.wristRoll = wristRoll;
        pm.rightPrimary = rightPrimary;
        pm.syncJointWear();
    }

    private static void swap(RenderPlayer r) {
        if (failed || SWAPPED.contains(r)) {
            return;
        }
        SWAPPED.add(r);
        try {
            if (!(r.getMainModel() instanceof ModelPlayer)) {
                return;
            }
            if (r.getMainModel().getClass() != ModelPlayer.class) {
                LogManager.getLogger((String)"undyingarcana").debug("Skipping ModelPlayer swap for custom renderer model {}", r.getMainModel().getClass().getName());
                return;
            }
            boolean slim = r == Minecraft.getMinecraft().getRenderManager().getSkinMap().get("slim");
            PlayerModel model = new PlayerModel(0.0f, slim);
            List layers = null;
            for (Field f : RenderLivingBase.class.getDeclaredFields()) {
                f.setAccessible(true);
                if (f.getType() == ModelBase.class) {
                    f.set(r, model);
                    continue;
                }
                if (f.getType() != List.class) continue;
                layers = (List)f.get(r);
            }
            for (Object e : layers == null ? Collections.emptyList() : layers) {
                if (e instanceof LayerArmorBase) {
                    int n = 0;
                    Field[] fieldArray = LayerArmorBase.class.getDeclaredFields();
                    int n2 = fieldArray.length;
                    for (int i = 0; i < n2; ++i) {
                        Field lf = fieldArray[i];
                        if (lf.getType() != ModelBase.class) continue;
                        lf.setAccessible(true);
                        Object old = lf.get(e);
                        if (old != null && old.getClass() == ModelBiped.class) {
                            lf.set(e, new ArmorModel(n == 0 ? 0.5f : 1.0f));
                        }
                        ++n;
                    }
                    continue;
                }
                if (!(e instanceof LayerCustomHead)) continue;
                for (Field lf : LayerCustomHead.class.getDeclaredFields()) {
                    if (lf.getType() != ModelRenderer.class) continue;
                    lf.setAccessible(true);
                    lf.set(e, model.bipedHead);
                }
            }
        }
        catch (ReflectiveOperationException | RuntimeException ex) {
            failed = true;
            LogManager.getLogger((String)"undyingarcana").warn("Martial animation disabled: could not swap the player model", (Throwable)ex);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void onRenderPre(RenderPlayerEvent.Pre e) {
        MartialAnim.swap(e.getRenderer());
        EntityPlayer p = e.getEntityPlayer();
        St s = MartialAnim.get(p);
        float spin = 0.0f;
        if (s != null && s.pose >= 0 && MartialAnim.animates(p)) {
            float t = (MartialAnim.age(p, e.getPartialRenderTick()) - s.start) / s.dur;
            Clip c = MartialAnim.clip(s.pose);
            if (c != null && t >= 0.0f && t < 1.0f) {
                spin = c.spinAt(t);
            }
        }
        if (spin != 0.0f) {
            GlStateManager.pushMatrix();
            PUSHED.add(p.getEntityId());
            GlStateManager.translate((double)e.getX(), (double)e.getY(), (double)e.getZ());
            GlStateManager.rotate((float)spin, (float)0.0f, (float)1.0f, (float)0.0f);
            GlStateManager.translate((double)(-e.getX()), (double)(-e.getY()), (double)(-e.getZ()));
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void onRenderPost(RenderPlayerEvent.Post e) {
        if (PUSHED.remove(e.getEntityPlayer().getEntityId())) {
            GlStateManager.popMatrix();
        }
    }

    private static Method armMethod() {
        if (!armLookup) {
            armLookup = true;
            for (Method m : ItemRenderer.class.getDeclaredMethods()) {
                Class<?>[] t = m.getParameterTypes();
                if (m.getReturnType() != Void.TYPE || t.length != 3 || t[0] != Float.TYPE || t[1] != Float.TYPE || t[2] != EnumHandSide.class) continue;
                m.setAccessible(true);
                armFirstPerson = m;
            }
        }
        return armFirstPerson;
    }

    @SubscribeEvent
    public void onHand(RenderSpecificHandEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (e.getHand() != EnumHand.MAIN_HAND || !e.getItemStack().isEmpty() || p == null || !p.getHeldItemOffhand().isEmpty()) {
            return;
        }
        St s = MartialAnim.get(p);
        if (s == null || s.style < 0 || !MartialAnim.animates(p) || MartialAnim.armMethod() == null) {
            return;
        }
        float age = MartialAnim.age(p, e.getPartialTicks());
        float sp = e.getSwingProgress();
        MartialAnim.trackSwing(s, sp);
        float guardFade = Math.max(0.0f, Math.min(1.0f, (s.combatUntil - age) / 12.0f));
        boolean guard = guardFade > 0.005f;
        float right = sp;
        float left = 0.0f;
        if (s.pose >= 0 && (age - s.start) / s.dur < 1.0f) {
            float t = (age - s.start) / s.dur;
            if (s.pose == 3) {
                left = t;
                right = 0.0f;
            } else if (s.pose == 4 || s.pose == 2 || s.pose == 1) {
                right = t;
            }
        } else if (sp > 0.0f && s.style != 1 && s.left) {
            left = sp;
            right = 0.0f;
        }
        if (!guard && left == 0.0f) {
            return;
        }
        e.setCanceled(true);
        EnumHandSide main = p.getPrimaryHand();
        float offLift = left > 0.0f ? 1.0f : guardFade;
        try {
            GlStateManager.pushMatrix();
            armFirstPerson.invoke(mc.getItemRenderer(), new Object[]{Float.valueOf(e.getEquipProgress()), Float.valueOf(right), main});
            GlStateManager.popMatrix();
            if (offLift > 0.005f) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(0.0f, -0.42f * (1.0f - offLift), 0.0f);
                armFirstPerson.invoke(mc.getItemRenderer(), new Object[]{Float.valueOf(e.getEquipProgress()), Float.valueOf(left), main.opposite()});
                GlStateManager.popMatrix();
            }
        }
        catch (ReflectiveOperationException ex) {
            GlStateManager.popMatrix();
            armFirstPerson = null;
        }
    }

    static {
        MartialAnim.JAB_R.legs = false;
        MartialAnim.JAB_L.legs = false;
        MartialAnim.HOOK.legs = false;
        STATE = new HashMap<Integer, St>();
        SWAPPED = Collections.newSetFromMap(new WeakHashMap());
        PUSHED = new HashSet<Integer>();
    }

    private static void resetArmPivots(ModelBiped m) {
        m.bipedBody.rotateAngleX = 0.0f;
        m.bipedBody.rotateAngleY = 0.0f;
        m.bipedRightArm.rotationPointZ = 0.0f;
        m.bipedRightArm.rotationPointX = -5.0f;
        m.bipedRightArm.rotateAngleY = 0.0f;
        m.bipedRightArm.rotateAngleZ = 0.0f;
        m.bipedLeftArm.rotationPointZ = 0.0f;
        m.bipedLeftArm.rotationPointX = 5.0f;
        m.bipedLeftArm.rotateAngleY = 0.0f;
        m.bipedLeftArm.rotateAngleZ = 0.0f;
        if (m instanceof ModelPlayer) {
            ModelPlayer p = (ModelPlayer)m;
            ModelBase.copyModelAngles(m.bipedLeftArm, p.bipedLeftArmwear);
            ModelBase.copyModelAngles(m.bipedRightArm, p.bipedRightArmwear);
            ModelBase.copyModelAngles(m.bipedBody, p.bipedBodyWear);
        }
    }

    static final class ArmorModel
    extends ModelBiped {
        ArmorModel(float size) {
            super(size);
        }

        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            MartialAnim.resetArmPivots(this);
            PlayerMotion.begin(this);
            super.setRotationAngles(limbSwing, limbAmount, age, yaw, pitch, scale, e);
            if (StoryStage.sits(e)) {
                return;
            }
            if (age == 0.0f && limbSwing == 0.0f && limbAmount == 0.0f && yaw == 0.0f && pitch == 0.0f) {
                return;
            }
            PlayerMotion.apply(this, e, limbSwing, limbAmount, age);
            MartialAnim.apply(this, e, age, limbAmount);
            WeaponAnim.apply(this, e, age, limbAmount);
            SpellAnim.apply(this, e, age);
            ParryAnim.apply(this, e, age);
        }
    }

    static final class PlayerModel
    extends ModelPlayer {
        private final boolean slim;
        final ModelRenderer rightForearm;
        final ModelRenderer leftForearm;
        final ModelRenderer rightShin;
        final ModelRenderer leftShin;
        final ModelRenderer rightForearmWear;
        final ModelRenderer leftForearmWear;
        final ModelRenderer rightShinWear;
        final ModelRenderer leftShinWear;
        float wristPitch;
        float wristRoll;
        boolean rightPrimary = true;

        PlayerModel(float size, boolean slim) {
            super(size, slim);
            this.slim = slim;
            int armW = slim ? 3 : 4;
            float armX = slim ? -2.0f : -3.0f;

            // Right arm -> upper 6px + articulated forearm 6px
            this.bipedRightArm.cubeList.clear();
            this.bipedRightArm.setTextureOffset(40, 16);
            this.bipedRightArm.addBox(armX, -2.0f, -2.0f, armW, 6, 4, size);
            this.rightForearm = new ModelRenderer(this, 40, 22);
            this.rightForearm.setRotationPoint(0.0f, 4.0f, 0.0f);
            this.rightForearm.addBox(armX, 0.0f, -2.0f, armW, 6, 4, size);
            this.bipedRightArm.addChild(this.rightForearm);

            this.bipedRightArmwear.cubeList.clear();
            this.bipedRightArmwear.setTextureOffset(40, 32);
            this.bipedRightArmwear.addBox(armX, -2.0f, -2.0f, armW, 6, 4, size + 0.25f);
            this.rightForearmWear = new ModelRenderer(this, 40, 38);
            this.rightForearmWear.setRotationPoint(0.0f, 4.0f, 0.0f);
            this.rightForearmWear.addBox(armX, 0.0f, -2.0f, armW, 6, 4, size + 0.25f);
            this.bipedRightArmwear.addChild(this.rightForearmWear);

            // Left arm -> upper 6px + articulated forearm 6px
            this.bipedLeftArm.cubeList.clear();
            this.bipedLeftArm.setTextureOffset(32, 48);
            this.bipedLeftArm.addBox(-1.0f, -2.0f, -2.0f, armW, 6, 4, size);
            this.leftForearm = new ModelRenderer(this, 32, 54);
            this.leftForearm.setRotationPoint(0.0f, 4.0f, 0.0f);
            this.leftForearm.addBox(-1.0f, 0.0f, -2.0f, armW, 6, 4, size);
            this.bipedLeftArm.addChild(this.leftForearm);

            this.bipedLeftArmwear.cubeList.clear();
            this.bipedLeftArmwear.setTextureOffset(48, 48);
            this.bipedLeftArmwear.addBox(-1.0f, -2.0f, -2.0f, armW, 6, 4, size + 0.25f);
            this.leftForearmWear = new ModelRenderer(this, 48, 54);
            this.leftForearmWear.setRotationPoint(0.0f, 4.0f, 0.0f);
            this.leftForearmWear.addBox(-1.0f, 0.0f, -2.0f, armW, 6, 4, size + 0.25f);
            this.bipedLeftArmwear.addChild(this.leftForearmWear);

            // Right leg -> thigh 6px + articulated shin 6px
            this.bipedRightLeg.cubeList.clear();
            this.bipedRightLeg.setTextureOffset(0, 16);
            this.bipedRightLeg.addBox(-2.0f, 0.0f, -2.0f, 4, 6, 4, size);
            this.rightShin = new ModelRenderer(this, 0, 22);
            this.rightShin.setRotationPoint(0.0f, 6.0f, 0.0f);
            this.rightShin.addBox(-2.0f, 0.0f, -2.0f, 4, 6, 4, size);
            this.bipedRightLeg.addChild(this.rightShin);

            this.bipedRightLegwear.cubeList.clear();
            this.bipedRightLegwear.setTextureOffset(0, 32);
            this.bipedRightLegwear.addBox(-2.0f, 0.0f, -2.0f, 4, 6, 4, size + 0.25f);
            this.rightShinWear = new ModelRenderer(this, 0, 38);
            this.rightShinWear.setRotationPoint(0.0f, 6.0f, 0.0f);
            this.rightShinWear.addBox(-2.0f, 0.0f, -2.0f, 4, 6, 4, size + 0.25f);
            this.bipedRightLegwear.addChild(this.rightShinWear);

            // Left leg -> thigh 6px + articulated shin 6px
            this.bipedLeftLeg.cubeList.clear();
            this.bipedLeftLeg.setTextureOffset(16, 48);
            this.bipedLeftLeg.addBox(-2.0f, 0.0f, -2.0f, 4, 6, 4, size);
            this.leftShin = new ModelRenderer(this, 16, 54);
            this.leftShin.setRotationPoint(0.0f, 6.0f, 0.0f);
            this.leftShin.addBox(-2.0f, 0.0f, -2.0f, 4, 6, 4, size);
            this.bipedLeftLeg.addChild(this.leftShin);

            this.bipedLeftLegwear.cubeList.clear();
            this.bipedLeftLegwear.setTextureOffset(0, 48);
            this.bipedLeftLegwear.addBox(-2.0f, 0.0f, -2.0f, 4, 6, 4, size + 0.25f);
            this.leftShinWear = new ModelRenderer(this, 0, 54);
            this.leftShinWear.setRotationPoint(0.0f, 6.0f, 0.0f);
            this.leftShinWear.addBox(-2.0f, 0.0f, -2.0f, 4, 6, 4, size + 0.25f);
            this.bipedLeftLegwear.addChild(this.leftShinWear);
        }

        void syncJointWear() {
            this.rightForearmWear.rotateAngleX = this.rightForearm.rotateAngleX;
            this.leftForearmWear.rotateAngleX = this.leftForearm.rotateAngleX;
            this.rightShinWear.rotateAngleX = this.rightShin.rotateAngleX;
            this.leftShinWear.rotateAngleX = this.leftShin.rotateAngleX;
        }

        @Override
        public void postRenderArm(float scale, EnumHandSide side) {
            ModelRenderer upper = this.getArmForSide(side);
            ModelRenderer fore = side == EnumHandSide.RIGHT ? this.rightForearm : this.leftForearm;
            if (this.slim) {
                float ox = side == EnumHandSide.RIGHT ? 0.5f : -0.5f;
                upper.rotationPointX += ox;
                upper.postRender(scale);
                upper.rotationPointX -= ox;
            } else {
                upper.postRender(scale);
            }
            fore.postRender(scale);
            GlStateManager.translate(0.0f, -4.0f * scale, 0.0f);
            boolean isMain = (side == EnumHandSide.RIGHT) == this.rightPrimary;
            if (isMain && (this.wristPitch != 0.0f || this.wristRoll != 0.0f)) {
                GlStateManager.translate(0.0f, 10.0f * scale, 0.0f);
                if (this.wristPitch != 0.0f) GlStateManager.rotate(this.wristPitch, 1.0f, 0.0f, 0.0f);
                if (this.wristRoll != 0.0f) GlStateManager.rotate(this.wristRoll, 0.0f, 0.0f, 1.0f);
                GlStateManager.translate(0.0f, -10.0f * scale, 0.0f);
            }
        }

        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            MartialAnim.resetArmPivots(this);
            PlayerMotion.begin(this);
            this.isRiding |= StoryStage.sits(e);
            super.setRotationAngles(limbSwing, limbAmount, age, yaw, pitch, scale, e);
            this.wristPitch = 0.0f;
            this.wristRoll = 0.0f;
            // Mo' Bends style baseline articulation: natural elbow bend + stride knee flexion
            float walk = Math.min(1.0f, limbAmount * 1.4f);
            float sprint = e instanceof EntityPlayer && e.isSprinting() ? 1.0f : 0.0f;
            float baseElbow = -0.14f - 0.24f * sprint;
            this.rightForearm.rotateAngleX = baseElbow - Math.max(0.0f, (float) Math.sin(limbSwing * 0.6662f)) * walk * 0.35f;
            this.leftForearm.rotateAngleX = baseElbow - Math.max(0.0f, (float) -Math.sin(limbSwing * 0.6662f)) * walk * 0.35f;
            this.rightShin.rotateAngleX = (this.isSneak ? 0.42f : 0.05f) + Math.max(0.0f, (float) -Math.sin(limbSwing * 0.6662f)) * walk * (0.65f + 0.35f * sprint);
            this.leftShin.rotateAngleX = (this.isSneak ? 0.42f : 0.05f) + Math.max(0.0f, (float) Math.sin(limbSwing * 0.6662f)) * walk * (0.65f + 0.35f * sprint);
            this.syncJointWear();
            if (StoryStage.sits(e)) {
                return;
            }
            if (age == 0.0f && limbSwing == 0.0f && limbAmount == 0.0f && yaw == 0.0f && pitch == 0.0f) {
                ModelBase.copyModelAngles(this.bipedLeftArm, this.bipedLeftArmwear);
                ModelBase.copyModelAngles(this.bipedRightArm, this.bipedRightArmwear);
                return;
            }
            PlayerMotion.apply(this, e, limbSwing, limbAmount, age);
            MartialAnim.apply(this, e, age, limbAmount);
            WeaponAnim.apply(this, e, age, limbAmount);
            SpellAnim.apply(this, e, age);
            ParryAnim.apply(this, e, age);
        }
    }

    private static final class St {
        int style = -1;
        float combatUntil;
        int pose = -1;
        float start;
        float dur;
        float lastSwing;
        boolean swinging;
        boolean left;
        WeakReference<Entity> owner;

        private St() {
        }
    }

    private static final class Clip {
        final float[] t;
        final float[][] k;
        final float spin;
        boolean legs = true;

        Clip(float spin, Object ... tk) {
            this.spin = spin;
            this.t = new float[tk.length / 2];
            this.k = new float[tk.length / 2][];
            for (int i = 0; i < this.t.length; ++i) {
                this.t[i] = ((Float)tk[i * 2]).floatValue();
                this.k[i] = (float[])tk[i * 2 + 1];
            }
        }

        float[] at(float x) {
            x = Math.max(0.0f, Math.min(1.0f, x));
            for (int i = 1; i < this.t.length; ++i) {
                if (!(x <= this.t[i])) continue;
                float u = (x - this.t[i - 1]) / Math.max(1.0E-4f, this.t[i] - this.t[i - 1]);
                u = u * u * (3.0f - 2.0f * u);
                float[] o = new float[14];
                for (int j = 0; j < 14; ++j) {
                    o[j] = this.k[i - 1][j] + (this.k[i][j] - this.k[i - 1][j]) * u;
                }
                return o;
            }
            return (float[])this.k[this.k.length - 1].clone();
        }

        float spinAt(float x) {
            if (this.spin == 0.0f) {
                return 0.0f;
            }
            x = Math.max(0.0f, Math.min(1.0f, (x - 0.1f) / 0.75f));
            return this.spin * (x * x * (3.0f - 2.0f * x));
        }
    }
}

