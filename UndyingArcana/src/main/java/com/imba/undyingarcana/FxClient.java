/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.FxMesh;
import com.imba.undyingarcana.FxParticle;
import com.imba.undyingarcana.SkillNet;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class FxClient {
    static final Random RNG = new Random();
    static float shakePower;
    static int shakeLeft;
    static int shakeTotal;
    static final List<Job> JOBS;
    static World lastWorld;
    static final float[][][] PAL;
    static final float[][] PAL_RING;
    static int palNext;
    static int spawnedThisTick;
    static double distMul;
    static final int LIVE_CAP = 3000;
    static int live;
    static int quietTicks;
    static FxParticle dummy;
    static World dummyWorld;
    static final Vec3d METEOR_FROM;
    static final double METEOR_EASE = 1.8;

    static float[] pal(int el, int which) {
        el = RNG.nextBoolean() ? Fx.primary(el) : Fx.secondary(el);
        float[][] p = PAL[el >= 0 && el < PAL.length ? el : 0];
        float[] c = p[which];
        float j = 0.08f;
        float[] out = PAL_RING[palNext];
        palNext = palNext + 1 & 7;
        out[0] = FxClient.clamp(c[0] + (RNG.nextFloat() - 0.5f) * j);
        out[1] = FxClient.clamp(c[1] + (RNG.nextFloat() - 0.5f) * j);
        out[2] = FxClient.clamp(c[2] + (RNG.nextFloat() - 0.5f) * j);
        return out;
    }

    public static float[] palette(int el, int which) {
        el = which == 1 ? Fx.secondary(el) : Fx.primary(el);
        return PAL[el >= 0 && el < PAL.length ? el : 0][which];
    }

    static float clamp(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    static float[] core(int el) {
        return FxClient.pal(el, 0);
    }

    static float[] main(int el) {
        return FxClient.pal(el, 1);
    }

    static float[] dark(int el) {
        return FxClient.pal(el, 2);
    }

    static World world() {
        return Minecraft.getMinecraft().world;
    }

    static float dens() {
        int s = Minecraft.getMinecraft().gameSettings.particleSetting;
        return (s == 0 ? 1.0f : (s == 1 ? 0.55f : 0.25f)) * FxPerf.q;
    }

    static int n(double count) {
        return Math.max(1, (int)Math.round(count * (double)FxClient.dens() * distMul));
    }

    static int budget() {
        return (int)(350.0f * FxClient.dens());
    }

    static boolean overBudget() {
        return ++spawnedThisTick > FxClient.budget();
    }

    static FxParticle dummy(World w) {
        if (dummy == null || dummyWorld != w) {
            dummy = new FxParticle(w, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0);
            dummyWorld = w;
        }
        return dummy;
    }

    static double rnd(double s) {
        return (RNG.nextDouble() - 0.5) * 2.0 * s;
    }

    static FxParticle P(double x, double y, double z, double vx, double vy, double vz, int sheet) {
        World w = FxClient.world();
        if (!Double.isFinite(x + y + z + vx + vy + vz)) {
            DebugToggles.report("non-finite particle at " + x + " " + y + " " + z);
            return FxClient.dummy(w);
        }
        if (DebugToggles.skipParticle(sheet == 1, x, y, z)) {
            return FxClient.dummy(w);
        }
        if (live >= FxPerf.liveCap() || FxClient.overBudget()) {
            return FxClient.dummy(w);
        }
        Counted p = new Counted(w, x, y, z, vx, vy, vz, sheet);
        ++live;
        quietTicks = 0;
        if (sheet > 1 || !FxSprite.take(p)) {
            Minecraft.getMinecraft().effectRenderer.addEffect(p);
        }
        return p;
    }

    static void vanilla(EnumParticleTypes t, double x, double y, double z, double vx, double vy, double vz, int ... args) {
        if (DebugToggles.noVanilla || DebugToggles.skipParticle(false, x, y, z) || FxClient.overBudget()) {
            return;
        }
        FxClient.world().spawnParticle(t, true, x, y, z, vx, vy, vz, args);
    }

    static void puff(int el, double x, double y, double z, double vx, double vy, double vz, float scale) {
        switch (RNG.nextBoolean() ? Fx.primary(el) : Fx.secondary(el)) {
            case 1: {
                if (RNG.nextInt(3) == 0) {
                    FxClient.P(x, y, z, vx * 0.5, vy * 0.5 + 0.02, vz * 0.5, 2).color(FxClient.dark(el)).scale(scale * 1.6f).life(18 + RNG.nextInt(10)).glow(false).alpha(0.7f).drag(0.92f);
                    break;
                }
                FxClient.P(x, y, z, vx, vy + 0.01, vz, 4).color(1.0f, 1.0f, 1.0f).scale(scale).life(10 + RNG.nextInt(8)).shrink(0.2f);
                break;
            }
            case 2: {
                FxClient.P(x, y, z, vx, vy, vz, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(scale * 0.9f).life(14 + RNG.nextInt(8)).gravity(0.15f);
                break;
            }
            case 4: 
            case 13: {
                FxClient.P(x, y, z, vx, vy + 0.01, vz, Fx.is(el, 13) && RNG.nextBoolean() ? 7 : 3).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(scale).life(16 + RNG.nextInt(8));
                break;
            }
            case 5: {
                FxClient.P(x, y, z, vx, vy, vz, 2).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(scale * 1.5f).life(18 + RNG.nextInt(10)).glow(false).gravity(0.05f);
                break;
            }
            case 10: {
                FxClient.P(x, y, z, vx, vy, vz, 2).color(FxClient.dark(el)).scale(scale * 1.6f).life(16 + RNG.nextInt(8)).glow(false).alpha(0.85f);
                break;
            }
            case 11: {
                FxClient.P(x, y, z, vx, vy, vz, 2).color(FxClient.core(el)).scale(scale * 1.3f).life(10 + RNG.nextInt(6)).alpha(0.6f);
                break;
            }
            case 6: 
            case 8: {
                FxClient.P(x, y, z, vx, vy, vz, RNG.nextInt(4) == 0 ? 6 : 3).color(FxClient.main(el)).toColor(FxClient.core(el)).scale(scale).life(14 + RNG.nextInt(8));
                break;
            }
            case 7: 
            case 12: {
                FxClient.P(x, y, z, vx, vy + 0.015, vz, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(scale).life(16 + RNG.nextInt(8));
                break;
            }
            case 9: {
                FxClient.P(x, y, z, vx, vy, vz, 9).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(scale * 0.8f).life(14 + RNG.nextInt(6)).gravity(0.6f).glow(false);
                break;
            }
            default: {
                FxClient.P(x, y, z, vx, vy, vz, 0).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(scale).life(10 + RNG.nextInt(6));
            }
        }
    }

    static FxParticle glow(int el, double x, double y, double z, float scale, int life) {
        return FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(scale).life(life).shrink(0.3f).style(FxSprite.glowStyle(el));
    }

    static void spark(int el, double x, double y, double z, double vx, double vy, double vz, float scale, int life) {
        FxClient.P(x, y, z, vx, vy, vz, 0).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(scale).life(life).style(FxSprite.sparkStyle(el));
    }

    static void debrisAt(double x, double y, double z, double r, int count) {
        BlockPos bp;
        World w = FxClient.world();
        IBlockState st = w.getBlockState(bp = new BlockPos(x, y - 0.5, z));
        if (st.getMaterial() == Material.AIR) {
            st = w.getBlockState(bp.down());
        }
        if (st.getMaterial() == Material.AIR) {
            return;
        }
        int id = Block.getStateId((IBlockState)st);
        for (int i = 0; i < FxClient.n(count); ++i) {
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double d = RNG.nextDouble() * r;
            FxClient.vanilla(EnumParticleTypes.BLOCK_CRACK, x + Math.cos(a) * d, y + 0.1, z + Math.sin(a) * d, Math.cos(a) * 0.15, 0.3 + RNG.nextDouble() * 0.4, Math.sin(a) * 0.15, id);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void play(SkillNet.MsgFx m) {
        if (FxClient.world() == null || DebugToggles.noFx) {
            return;
        }
        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        double far = view == null ? 0.0 : view.getDistance(m.x, m.y, m.z);
        int n = m.kind == 25 ? 220 : 72;
        if (far > (double)n && m.kind != 50) {
            return;
        }
        double before = distMul;
        distMul = far > 36.0 ? 0.5 : 1.0;
        try {
            FxClient.playAt(m);
        }
        finally {
            distMul = before;
        }
    }

    static void playAt(SkillNet.MsgFx m) {
        // beams, dashes and lightning run to an end point: with none given they ran to the world's origin
        int bare = m.kind & 0xFF;
        if (m.ax == 0.0f && m.ay == 0.0f && m.az == 0.0f && (bare == Fx.LIGHTNING || bare == Fx.M_BOLT || bare == Fx.BEAM || bare == Fx.DASH)) {
            m.ax = m.x;
            m.ay = m.y;
            m.az = m.z;
            m.y += bare == Fx.DASH ? 1.0f : 12.0f; // out of the sky
        }
        Entity follow;
        Entity entity = follow = m.entity >= 0 ? FxClient.world().getEntityByID(m.entity) : null;
        if (!DebugToggles.noMeshFx) {
            FxMesh.fromMsg(m, follow);
        }
        RNG.setSeed(m.seed);
        FxHits.onFx(m);
        FxCine.onFx(m);
        if (m.kind == Fx.CINE) {
            FxCine.play(m);
            return;
        }
        if (m.variant > 0 && FxVariants.particles(m, follow)) {
            return;
        }
        double x = m.x;
        double y = m.y;
        double z = m.z;
        int el = m.element;
        switch (m.kind) {
            case 0: {
                FxClient.slash(el, x, y, z, m.ax, m.az, m.size, m.extra > 0.0f ? (double)m.extra : 2.4, (m.seed & 1) == 0 ? 0.35 : -0.35);
                break;
            }
            case 1: {
                FxClient.xslash(el, x, y, z, m.ax, m.az, m.size);
                break;
            }
            case 2: {
                FxClient.ring(el, x, y, z, m.size, Math.max(3, m.dur));
                break;
            }
            case 3: {
                FxClient.nova(el, x, y, z, m.size);
                break;
            }
            case 4: {
                FxClient.beam(el, x, y, z, m.ax, m.ay, m.az, m.size, Math.max(2, m.dur));
                break;
            }
            case 5: {
                FxClient.explosion(el, x, y, z, m.size);
                break;
            }
            case 6: {
                FxClient.pillar(el, x, y, z, m.size, m.extra > 0.0f ? (double)m.extra : 1.0);
                break;
            }
            case 7: {
                FxClient.spiral(el, x, y, z, m.size, m.extra > 0.0f ? (double)m.extra : 2.5, Math.max(4, m.dur));
                break;
            }
            case 8: {
                FxClient.gather(el, follow, x, y, z, m.size, (int)m.extra);
                break;
            }
            case 9: {
                FxClient.dash(el, x, y, z, m.ax, m.ay, m.az);
                break;
            }
            case 10: {
                FxClient.impact(el, x, y, z, m.size, m.ax, m.ay, m.az);
                break;
            }
            case 11: {
                FxClient.meteor(el, x, y, z, m.size, Math.max(4, m.dur));
                break;
            }
            case 12: {
                FxClient.runes(el, x, y, z, m.size, Math.max(4, m.dur));
                break;
            }
            case 13: {
                FxClient.field(el, x, y, z, m.size, Math.max(4, m.dur));
                break;
            }
            case 14: {
                FxClient.crescent(el, x, y, z, m.ax, m.az, m.size, m.extra > 0.0f ? (double)m.extra : 0.8, Math.max(2, m.dur));
                break;
            }
            case 15: {
                FxClient.lightning(el, x, y, z, m.ax, m.ay, m.az, m.size > 0.0f ? (double)m.size : 1.0);
                break;
            }
            case 16: {
                FxClient.spikes(el, x, y, z, m.ax, m.az, m.size, m.extra, Math.max(1, m.dur));
                break;
            }
            case 17: {
                FxClient.debrisAt(x, y, z, m.size, (int)(12.0f * m.size));
                break;
            }
            case 18: {
                FxClient.heal(el, x, y, z, m.size);
                break;
            }
            case 19: {
                FxClient.aura(el, follow, m.size, Math.max(4, m.dur));
                break;
            }
            case 20: {
                FxClient.tierUp(el, follow, x, y, z, (int)m.extra);
                break;
            }
            case 21: {
                FxClient.spin(el, follow, x, y, z, m.size, Math.max(4, m.dur));
                break;
            }
            case 22: {
                FxClient.barrage(el, x, y, z, m.size);
                break;
            }
            case 23: {
                FxClient.flash(el, x, y, z, m.size);
                break;
            }
            case 24: {
                FxClient.spellHit(el, x, y, z, m.size);
                break;
            }
            case 25: {
                FxClient.nuke(el, x, y, z, Math.max(4.0f, m.size));
                break;
            }
        }
    }

    public static void shake(float power, int ticks) {
        if (power > shakePower * ((float)shakeLeft / (float)shakeTotal)) {
            shakePower = Math.min(power, 5.0f);
            shakeLeft = ticks;
            shakeTotal = Math.max(1, ticks);
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.world != lastWorld) {
            JOBS.clear();
            shakeLeft = 0;
            live = 0;
            lastWorld = mc.world;
            if (mc.world == null) {
                return;
            }
        }
        if (mc.isGamePaused()) {
            return;
        }
        spawnedThisTick = 0;
        if (++quietTicks > 200) {
            live = 0;
        }
        if (shakeLeft > 0) {
            --shakeLeft;
        }
        ArrayList<Job> snapshot = new ArrayList<Job>(JOBS);
        JOBS.clear();
        for (Job j : snapshot) {
            boolean done;
            distMul = j.distMul;
            try {
                done = j.r.tick(j.age++);
            }
            catch (RuntimeException ex) {
                done = true;
            }
            if (done) continue;
            JOBS.add(j);
        }
        distMul = 1.0;
    }

    @SubscribeEvent
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        if (shakeLeft <= 0 || DebugToggles.noShake || ClientSettings.shakeScale <= 0.01f) {
            return;
        }
        float s = shakePower * ClientSettings.shakeScale * ((float)shakeLeft / (float)Math.max(1, shakeTotal));
        double t = (double)(shakeTotal - shakeLeft) + e.getRenderPartialTicks();
        if (net.minecraft.client.Minecraft.getMinecraft().gameSettings.thirdPersonView == 0) {
            if (shakePower < 1.5f) {
                return;
            }
            float micro = Math.min(0.25f, s * 0.14f);
            e.setPitch(e.getPitch() + micro * (float)Math.sin(t * 2.4));
            return;
        }
        e.setPitch(e.getPitch() + (float)Math.sin(t * 2.7) * s * 0.65f);
        e.setYaw(e.getYaw() + (float)Math.cos(t * 2.1) * s * 0.45f);
        e.setRoll(e.getRoll() + (float)Math.sin(t * 1.9) * s * 0.3f);
    }

    static void run(Running r) {
        if (!DebugToggles.noJobs && JOBS.size() < 200) {
            JOBS.add(new Job(r, distMul));
        }
    }

    static void slash(int el, double x, double y, double z, double dx, double dz, double r, double span, double tilt) {
        double len = Math.sqrt(dx * dx + dz * dz);
        double fx = len < 1.0E-4 ? 0.0 : dx / len;
        double fz = len < 1.0E-4 ? 1.0 : dz / len;
        int steps = 3;
        int per = FxClient.n(10.0 + r * 5.0);
        FxClient.run(age -> {
            if (age >= 3) {
                return true;
            }
            for (int i = 0; i < per; ++i) {
                double t = ((double)age + (double)i / (double)per) / 3.0;
                double a = -span / 2.0 + span * t;
                double ca = Math.cos(a);
                double sa = Math.sin(a);
                double ox = fx * ca - fz * sa;
                double oz = fz * ca + fx * sa;
                double py = y + sa * tilt * r;
                double px = x + ox * r;
                double pz = z + oz * r;
                FxClient.P(px, py, pz, ox * 0.02, 0.0, oz * 0.02, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.4f).life(5 + RNG.nextInt(3)).shrink(0.2f);
                FxClient.spark(el, x + ox * r * 0.86, py, z + oz * r * 0.86, ox * 0.06, 0.01, oz * 0.06, 0.9f, 8 + RNG.nextInt(4));
                if (RNG.nextInt(3) == 0) {
                    FxClient.puff(el, px, py, pz, ox * 0.05, 0.02, oz * 0.05, 0.9f);
                }
                if (!Fx.is(el, 0) || i % 4 != 0) continue;
                FxClient.vanilla(EnumParticleTypes.SWEEP_ATTACK, x + ox * r * 0.7, py, z + oz * r * 0.7, 0.0, 0.0, 0.0, new int[0]);
            }
            return false;
        });
    }

    static void xslash(int el, double x, double y, double z, double dx, double dz, double s) {
        double len = Math.sqrt(dx * dx + dz * dz);
        double rx = len < 1.0E-4 ? 1.0 : -dz / len;
        double rz = len < 1.0E-4 ? 0.0 : dx / len;
        FxClient.run(age -> {
            if (age == 0 || age == 2) {
                double sign = age == 0 ? 1.0 : -1.0;
                int c = Math.max(2, FxClient.n(18.0 * s));
                for (int i = 0; i < c; ++i) {
                    double t = (double)i / (double)(c - 1) * 2.0 - 1.0;
                    double px = x + rx * t * s;
                    double pz = z + rz * t * s;
                    double py = y + sign * t * s;
                    FxClient.P(px, py, pz, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.5f).life(6).shrink(0.2f);
                    FxClient.spark(el, px, py, pz, FxClient.rnd(0.05), FxClient.rnd(0.05), FxClient.rnd(0.05), 0.8f, 10);
                }
            }
            if (age == 3) {
                FxClient.flash(el, x, y, z, s * 0.8);
                return true;
            }
            return false;
        });
    }

    static void ring(int el, double x, double y, double z, double rMax, int dur) {
        FxClient.run(age -> {
            double a;
            int i;
            if (age > dur) {
                return true;
            }
            double t = (double)(age + 1) / (double)(dur + 1);
            double r = rMax * (1.0 - (1.0 - t) * (1.0 - t));
            int c = FxClient.n(10.0 + r * 7.0);
            for (i = 0; i < c; ++i) {
                a = Math.PI * 2 * (double)i / (double)c + RNG.nextDouble() * 0.1;
                double ca = Math.cos(a);
                double sa = Math.sin(a);
                FxClient.puff(el, x + ca * r, y + 0.15, z + sa * r, ca * 0.08, 0.04, sa * 0.08, 1.1f);
                if (i % 2 != 0) continue;
                FxClient.P(x + ca * r, y + 0.35, z + sa * r, ca * 0.05, 0.02, sa * 0.05, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.1f).life(5).shrink(0.2f);
            }
            if ((Fx.is(el, 0) || Fx.is(el, 5)) && age % 2 == 0) {
                for (i = 0; i < FxClient.n(r * 1.5); ++i) {
                    a = RNG.nextDouble() * Math.PI * 2.0;
                    FxClient.debrisAt(x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0.3, 1);
                }
            }
            return false;
        });
    }

    static void nova(int el, double x, double y, double z, double r) {
        int c = FxClient.n(30.0 + r * 14.0);
        for (int i = 0; i < c; ++i) {
            double u = RNG.nextDouble() * 2.0 - 1.0;
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double s = Math.sqrt(1.0 - u * u);
            double vx = s * Math.cos(a);
            double vy = u * 0.6;
            double vz = s * Math.sin(a);
            double sp = r * 0.1 * (0.6 + RNG.nextDouble() * 0.5);
            FxClient.P(x, y, z, vx * sp, vy * sp, vz * sp, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.2f).life(8 + RNG.nextInt(4)).drag(0.86f);
            if (i % 2 != 0) continue;
            FxClient.puff(el, x, y, z, vx * sp * 0.8, vy * sp * 0.8, vz * sp * 0.8, 1.2f);
        }
        FxClient.flash(el, x, y, z, r * 0.5);
    }

    static void beam(int el, double x, double y, double z, double tx, double ty, double tz, double width, int dur) {
        double dx = tx - x;
        double dy = ty - y;
        double dz = tz - z;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.1) {
            return;
        }
        double ux = dx / len;
        double uy = dy / len;
        double uz = dz / len;
        double px0 = -uz;
        double pz0 = ux;
        double py0 = 0.0;
        double pl = Math.sqrt(px0 * px0 + pz0 * pz0);
        if (pl < 0.001) {
            px0 = 1.0;
            pz0 = 0.0;
            pl = 1.0;
        }
        double ax = px0 / pl;
        double ay = py0;
        double az = pz0 / pl;
        double bx = uy * az - uz * ay;
        double by = uz * ax - ux * az;
        double bz = ux * ay - uy * ax;
        FxClient.flash(el, x, y, z, width);
        FxClient.run(age -> {
            if (age >= dur) {
                for (int i = 0; i < FxClient.n(len * 3.0); ++i) {
                    double d = RNG.nextDouble() * len;
                    FxClient.puff(el, x + ux * d, y + uy * d, z + uz * d, FxClient.rnd(0.05), FxClient.rnd(0.05), FxClient.rnd(0.05), 0.9f);
                }
                return true;
            }
            double step = 0.4;
            for (double d = 0.0; d < len; d += step) {
                double cx = x + ux * d;
                double cy = y + uy * d;
                double cz = z + uz * d;
                FxClient.P(cx, cy, cz, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(1.6 * width)).life(3).shrink(0.5f);
                double ang = d * 1.6 + (double)age * 0.9;
                for (int s = 0; s < 2; ++s) {
                    double a = ang + (double)s * Math.PI;
                    double ox = (ax * Math.cos(a) + bx * Math.sin(a)) * width * 0.55;
                    double oy = (ay * Math.cos(a) + by * Math.sin(a)) * width * 0.55;
                    double oz = (az * Math.cos(a) + bz * Math.sin(a)) * width * 0.55;
                    if (RNG.nextInt(2) != 0) continue;
                    FxClient.spark(el, cx + ox, cy + oy, cz + oz, 0.0, 0.0, 0.0, 0.7f, 4);
                }
            }
            for (int i = 0; i < FxClient.n(4.0); ++i) {
                FxClient.puff(el, tx, ty, tz, FxClient.rnd(0.15), FxClient.rnd(0.15), FxClient.rnd(0.15), 1.0f);
            }
            return false;
        });
    }

    static void explosion(int el, double x, double y, double z, double r) {
        int i;
        FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(4.0 + r * 2.0)).life(5).shrink(0.1f);
        int c = FxClient.n(20.0 + r * 10.0);
        for (i = 0; i < c; ++i) {
            double u = RNG.nextDouble() * 1.4 - 0.4;
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double s = Math.sqrt(Math.max(0.0, 1.0 - u * u));
            double sp = r * 0.09 * (0.5 + RNG.nextDouble());
            double vx = s * Math.cos(a) * sp;
            double vy = Math.abs(u) * sp;
            double vz = s * Math.sin(a) * sp;
            FxClient.puff(el, x, y + 0.3, z, vx, vy, vz, 2.0f);
            if (i % 2 != 0) continue;
            FxClient.P(x, y + 0.3, z, vx * 1.6, vy * 1.6 + 0.1, vz * 1.6, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(0.9f).life(16 + RNG.nextInt(10)).gravity(0.5f).drag(0.95f);
        }
        for (i = 0; i < FxClient.n(8.0 + r * 3.0); ++i) {
            FxClient.P(x + FxClient.rnd(r * 0.4), y + 0.3 + RNG.nextDouble(), z + FxClient.rnd(r * 0.4), FxClient.rnd(0.02), 0.04 + RNG.nextDouble() * 0.03, FxClient.rnd(0.02), 2).color(FxClient.dark(el)).scale((float)(2.5 + r * 0.4)).life(30 + RNG.nextInt(20)).glow(false).alpha(0.75f).drag(0.96f);
        }
        if (Fx.is(el, 0) || Fx.is(el, 1) || Fx.is(el, 5)) {
            FxClient.vanilla(EnumParticleTypes.EXPLOSION_LARGE, x, y + 0.5, z, 0.0, 0.0, 0.0, new int[0]);
        }
        FxClient.ring(el, x, y, z, r * 1.3, 6);
        FxClient.debrisAt(x, y, z, r * 0.8, (int)(10.0 + r * 6.0));
    }

    static void pillar(int el, double x, double y, double z, double h, double w) {
        FxClient.run(age -> {
            if (age > 8) {
                return true;
            }
            double top = h * Math.min(1.0, (double)(age + 1) / 4.0);
            for (double d = 0.0; d < top; d += 0.35) {
                double a = d * 2.2 + (double)age * 0.6;
                FxClient.P(x + Math.cos(a) * w * 0.4, y + d, z + Math.sin(a) * w * 0.4, 0.0, 0.03, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(1.2 * w)).life(4).shrink(0.3f);
                if (RNG.nextInt(3) != 0) continue;
                FxClient.puff(el, x + FxClient.rnd(w * 0.5), y + d, z + FxClient.rnd(w * 0.5), FxClient.rnd(0.03), 0.06, FxClient.rnd(0.03), 1.0f);
            }
            return false;
        });
    }

    static void spiral(int el, double x, double y, double z, double r, double h, int dur) {
        FxClient.run(age -> {
            if (age >= dur) {
                return true;
            }
            for (int s = 0; s < 2; ++s) {
                for (int k = 0; k < 3; ++k) {
                    double t = (double)(age * 3 + k) / ((double)dur * 3.0);
                    double a = t * Math.PI * 6.0 + (double)s * Math.PI;
                    double rr = r * (1.0 - t * 0.5);
                    FxClient.P(x + Math.cos(a) * rr, y + t * h, z + Math.sin(a) * rr, 0.0, 0.01, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.1f).life(10).shrink(0.2f);
                    if (!RNG.nextBoolean()) continue;
                    FxClient.puff(el, x + Math.cos(a) * rr, y + t * h, z + Math.sin(a) * rr, 0.0, 0.02, 0.0, 0.8f);
                }
            }
            return false;
        });
    }

    static void gather(int el, Entity e, double x, double y, double z, double r, int tier) {
        double cx = e != null ? e.posX : x;
        double cy = (e != null ? e.posY : y) + 1.1;
        double cz = e != null ? e.posZ : z;
        int c = FxClient.n(6 + tier * 4);
        for (int i = 0; i < c; ++i) {
            double u = RNG.nextDouble() * 2.0 - 1.0;
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double s = Math.sqrt(1.0 - u * u);
            double ox = s * Math.cos(a) * r;
            double oy = u * r * 0.7;
            double oz = s * Math.sin(a) * r;
            int life = 7;
            FxClient.P(cx + ox, cy + oy, cz + oz, -ox / (double)life, -oy / (double)life, -oz / (double)life, tier >= 2 ? 1 : 0).color(tier >= 3 ? FxClient.core(el) : FxClient.main(el)).scale(0.9f + (float)tier * 0.2f).life(life).drag(1.0f).shrink(0.4f);
        }
        if (tier >= 1) {
            double a0 = RNG.nextDouble() * Math.PI * 2.0;
            double gy = e != null ? e.posY + 0.05 : y;
            for (int i = 0; i < FxClient.n(6.0); ++i) {
                double a = a0 + Math.PI * 2 * (double)i / 6.0;
                FxClient.P(cx + Math.cos(a) * 1.2, gy, cz + Math.sin(a) * 1.2, 0.0, 0.005, 0.0, 6).color(FxClient.main(el)).scale(1.0f).life(10);
            }
        }
    }

    static void dash(int el, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x;
        double dy = ty - y;
        double dz = tz - z;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.1) {
            return;
        }
        for (double d = 0.0; d < len; d += 0.3) {
            double t = d / len;
            double px = x + dx * t;
            double py = y + dy * t;
            double pz = z + dz * t;
            for (int k = 0; k < 2; ++k) {
                FxClient.P(px + FxClient.rnd(0.3), py + 0.3 + RNG.nextDouble() * 1.4, pz + FxClient.rnd(0.3), dx / len * 0.05, 0.0, dz / len * 0.05, 1).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(0.8f).life(6 + RNG.nextInt(5)).shrink(0.2f);
            }
            if (RNG.nextInt(2) != 0) continue;
            FxClient.puff(el, px, py + 0.2, pz, 0.0, 0.01, 0.0, 1.0f);
        }
    }

    static void impact(int el, double x, double y, double z, double s) {
        FxClient.impact(el, x, y, z, s, 0.0, 0.0, 0.0);
    }

    static void impact(int el, double x, double y, double z, double s, double dx, double dy, double dz) {
        FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(2.0 * Math.max(0.6, s))).life(3).shrink(0.2f);
        boolean dir = dx * dx + dy * dy + dz * dz > 1.0E-4;
        for (int i = 0; i < FxClient.n(8.0 * Math.max(0.6, s)); ++i) {
            double sp = dir ? 0.18 + RNG.nextDouble() * 0.25 * s : 0.0;
            FxClient.spark(el, x, y, z, FxClient.rnd(0.25) + dx * sp, FxClient.rnd(0.2) + 0.05 + dy * sp, FxClient.rnd(0.25) + dz * sp, 0.8f, 8 + RNG.nextInt(4));
        }
        FxClient.vanilla(EnumParticleTypes.CRIT, x, y, z, FxClient.rnd(0.3), 0.2, FxClient.rnd(0.3), new int[0]);
    }

    static void meteor(int el, double x, double y, double z, double r, int dur) {
        double sx = x + FxClient.METEOR_FROM.x;
        double sy = y + FxClient.METEOR_FROM.y;
        double sz = z + FxClient.METEOR_FROM.z;
        FxClient.run(age -> {
            double t = Math.pow((double)age / (double)dur, 1.8);
            if (age >= dur) {
                FxClient.explosion(el, x, y, z, r);
                FxClient.afterglow(el, x, y, z, r);
                return true;
            }
            double hx = sx + (x - sx) * t;
            double hy = sy + (y - sy) * t;
            double hz = sz + (z - sz) * t;
            FxClient.P(hx, hy, hz, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale(5.0f).life(3).shrink(0.4f);
            for (int i = 0; i < FxClient.n(10.0); ++i) {
                FxClient.puff(el, hx + FxClient.rnd(0.6), hy + FxClient.rnd(0.6), hz + FxClient.rnd(0.6), FxClient.rnd(0.05), 0.05, FxClient.rnd(0.05), 1.8f);
            }
            int c = FxClient.n(14.0);
            double rr = r * (1.0 - t * 0.3);
            for (int i = 0; i < c; ++i) {
                double a = Math.PI * 2 * (double)i / (double)c + (double)age * 0.2;
                FxClient.P(x + Math.cos(a) * rr, y + 0.1, z + Math.sin(a) * rr, 0.0, 0.0, 0.0, 0).color(FxClient.main(el)).scale(0.8f).life(3);
            }
            return false;
        });
    }

    static void afterglow(int el, double x, double y, double z, double r) {
        int dur = 60;
        FxClient.run(age -> {
            if (age >= 60) {
                return true;
            }
            double left = 1.0 - (double)age / 60.0;
            if (age % 2 == 0) {
                for (int i = 0; i < FxClient.n(3.0 * left + 0.5); ++i) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    double rr = Math.sqrt(RNG.nextDouble()) * r * 0.7;
                    FxClient.spark(el, x + Math.cos(a) * rr, y + 0.15, z + Math.sin(a) * rr, FxClient.rnd(0.02), 0.03 + RNG.nextDouble() * 0.06, FxClient.rnd(0.02), 0.7f, 16 + RNG.nextInt(10));
                }
            }
            if (age % 3 == 0) {
                FxClient.P(x + FxClient.rnd(r * 0.4), y + 0.4, z + FxClient.rnd(r * 0.4), FxClient.rnd(0.01), 0.05 + 0.03 * left, FxClient.rnd(0.01), 2).color(0.16f, 0.15f, 0.15f).scale((float)(2.2 + r * 0.4)).life(34 + RNG.nextInt(12)).glow(false).alpha((float)(0.6 * left + 0.15)).drag(0.96f);
            }
            return false;
        });
    }

    static void runes(int el, double x, double y, double z, double r, int dur) {
        FxClient.run(age -> {
            if (age >= dur) {
                return true;
            }
            int c = FxClient.n(10.0 + r * 3.0);
            for (int i = 0; i < c; ++i) {
                double a = Math.PI * 2 * (double)i / (double)c + (double)age * 0.12;
                FxClient.P(x + Math.cos(a) * r, y + 0.1, z + Math.sin(a) * r, 0.0, 0.004, 0.0, 0).color(FxClient.main(el)).scale(0.7f).life(3);
                if (i % 3 != 0) continue;
                double b = -a * 1.3;
                FxClient.P(x + Math.cos(b) * r * 0.6, y + 0.1, z + Math.sin(b) * r * 0.6, 0.0, 0.01, 0.0, 6).color(FxClient.core(el)).scale(1.1f).life(6);
            }
            return false;
        });
    }

    static void field(int el, double x, double y, double z, double r, int dur) {
        FxClient.run(age -> {
            if (age >= dur) {
                return true;
            }
            int c = FxClient.n(4.0 + r * 2.0);
            for (int i = 0; i < c; ++i) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                double d = Math.sqrt(RNG.nextDouble()) * r;
                double px = x + Math.cos(a) * d;
                double pz = z + Math.sin(a) * d;
                if (Fx.is(el, 2)) {
                    FxClient.P(px, y + 2.5 + RNG.nextDouble(), pz, FxClient.rnd(0.01), -0.08, FxClient.rnd(0.01), 0).color(FxClient.core(el)).scale(0.7f).life(30);
                    continue;
                }
                if (Fx.is(el, 6) || Fx.is(el, 8)) {
                    FxClient.P(px, y + 0.2 + RNG.nextDouble() * 1.5, pz, (x - px) * 0.05, 0.0, (z - pz) * 0.05, 3).color(FxClient.main(el)).toColor(FxClient.core(el)).scale(1.0f).life(18);
                    continue;
                }
                FxClient.puff(el, px, y + 0.1, pz, FxClient.rnd(0.01), 0.03 + RNG.nextDouble() * 0.04, FxClient.rnd(0.01), 1.1f);
            }
            if (age % 4 == 0) {
                int e = FxClient.n(12.0 + r * 4.0);
                for (int i = 0; i < e; ++i) {
                    double a = Math.PI * 2 * (double)i / (double)e + (double)age * 0.05;
                    FxClient.P(x + Math.cos(a) * r, y + 0.12, z + Math.sin(a) * r, 0.0, 0.02, 0.0, 1).color(FxClient.main(el)).scale(0.9f).life(8).shrink(0.3f);
                }
            }
            if (Fx.is(el, 3) && age % 6 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                double b = a + 1.0 + RNG.nextDouble() * 2.0;
                FxClient.lightning(el, x + Math.cos(a) * r, y + 0.2, z + Math.sin(a) * r, x + Math.cos(b) * r * 0.5, y + 1.2, z + Math.sin(b) * r * 0.5, 0.7);
            }
            return false;
        });
    }

    static void crescent(int el, double x, double y, double z, double dx, double dz, double width, double speed, int dur) {
        double len = Math.sqrt(dx * dx + dz * dz);
        double fx = len < 1.0E-4 ? 0.0 : dx / len;
        double fz = len < 1.0E-4 ? 1.0 : dz / len;
        double rx = -fz;
        double rz = fx;
        FxClient.run(age -> {
            if (age >= dur) {
                return true;
            }
            double cx = x + fx * speed * (double)age;
            double cz = z + fz * speed * (double)age;
            int c = Math.max(2, FxClient.n(10.0 + width * 5.0));
            for (int i = 0; i < c; ++i) {
                double t = (double)i / (double)(c - 1) * 2.0 - 1.0;
                double back = -t * t * width * 0.35;
                double px = cx + rx * t * width / 2.0 + fx * back;
                double pz = cz + rz * t * width / 2.0 + fz * back;
                double py = y + (1.0 - t * t) * 0.4;
                FxClient.P(px, py, pz, fx * 0.1, 0.0, fz * 0.1, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(1.5 - Math.abs(t) * 0.6)).life(4).shrink(0.3f);
                if (RNG.nextInt(3) != 0) continue;
                FxClient.puff(el, px, py - 0.3, pz, fx * 0.04, 0.02, fz * 0.04, 1.0f);
            }
            if (Fx.is(el, 0) && age % 2 == 0) {
                FxClient.vanilla(EnumParticleTypes.SWEEP_ATTACK, cx, y, cz, 0.0, 0.0, 0.0, new int[0]);
            }
            if ((Fx.is(el, 5) || Fx.is(el, 0)) && age % 2 == 0) {
                FxClient.debrisAt(cx, y - 1.0, cz, width * 0.4, 4);
            }
            return false;
        });
    }

    static void lightning(int el, double x, double y, double z, double tx, double ty, double tz, double thick) {
        int segs = 8 + RNG.nextInt(5);
        double px = x;
        double py = y;
        double pz = z;
        double dx = tx - x;
        double dy = ty - y;
        double dz = tz - z;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double jit = Math.min(1.2, len * 0.12);
        for (int i = 1; i <= segs; ++i) {
            double t = (double)i / (double)segs;
            double nx = x + dx * t + (i < segs ? FxClient.rnd(jit) : 0.0);
            double ny = y + dy * t + (i < segs ? FxClient.rnd(jit) : 0.0);
            double nz = z + dz * t + (i < segs ? FxClient.rnd(jit) : 0.0);
            FxClient.line(el, px, py, pz, nx, ny, nz, thick);
            if (i == segs / 2 && RNG.nextBoolean()) {
                FxClient.line(el, nx, ny, nz, nx + FxClient.rnd(1.5), ny + FxClient.rnd(1.0), nz + FxClient.rnd(1.5), thick * 0.6);
            }
            px = nx;
            py = ny;
            pz = nz;
        }
        FxClient.impact(el, tx, ty, tz, 1.0);
    }

    static void line(int el, double x, double y, double z, double tx, double ty, double tz, double thick) {
        double dx = tx - x;
        double dy = ty - y;
        double dz = tz - z;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double d = 0.0; d <= len; d += 0.22) {
            double t = len < 1.0E-4 ? 0.0 : d / len;
            FxClient.P(x + dx * t, y + dy * t, z + dz * t, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(0.9 * thick)).life(4 + RNG.nextInt(2)).shrink(0.4f);
        }
    }

    static void spikes(int el, double x, double y, double z, double dx, double dz, double r, double lineLen, int dur) {
        double fz;
        double l = Math.sqrt(dx * dx + dz * dz);
        double fx = l < 1.0E-4 ? 0.0 : dx / l;
        double d = fz = l < 1.0E-4 ? 1.0 : dz / l;
        if (lineLen > 0.0) {
            FxClient.run(age -> {
                if (age >= dur) {
                    return true;
                }
                double from = lineLen * (double)age / (double)dur;
                double to = lineLen * (double)(age + 1) / (double)dur;
                for (double step = from; step < to; step += 1.0) {
                    FxClient.spike(el, x + fx * step, y, z + fz * step, 1.0 + RNG.nextDouble() * 0.8);
                }
                return false;
            });
        } else {
            int c = Math.max(5, (int)(r * 3.0));
            for (int i = 0; i < c; ++i) {
                double a = Math.PI * 2 * (double)i / (double)c + FxClient.rnd(0.15);
                FxClient.spike(el, x + Math.cos(a) * r, y, z + Math.sin(a) * r, 1.2 + RNG.nextDouble());
            }
        }
    }

    static void spike(int el, double x, double y, double z, double h) {
        for (double d = 0.0; d < h; d += 0.2) {
            double w = (1.0 - d / h) * 0.35;
            FxClient.P(x + FxClient.rnd(w), y + d, z + FxClient.rnd(w), 0.0, 0.02, 0.0, Fx.is(el, 2) ? 1 : 2).color(Fx.is(el, 2) ? FxClient.core(el) : FxClient.main(el)).toColor(FxClient.dark(el)).scale((float)(1.4 * (1.0 - d / h) + 0.4)).life(12 + RNG.nextInt(6)).glow(Fx.is(el, 2)).drag(0.8f);
        }
        FxClient.debrisAt(x, y, z, 0.5, 5);
    }

    static void heal(int el, double x, double y, double z, double r) {
        int i;
        for (i = 0; i < FxClient.n(16.0 + r * 4.0); ++i) {
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double d = RNG.nextDouble() * r;
            FxClient.P(x + Math.cos(a) * d, y + RNG.nextDouble() * 0.5, z + Math.sin(a) * d, 0.0, 0.05 + RNG.nextDouble() * 0.04, 0.0, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.0f).life(20 + RNG.nextInt(10)).drag(0.95f);
        }
        for (i = 0; i < FxClient.n(4.0); ++i) {
            FxClient.P(x + FxClient.rnd(r * 0.5), y + 1.0 + RNG.nextDouble(), z + FxClient.rnd(r * 0.5), 0.0, 0.03, 0.0, 8).color(1.0f, 1.0f, 1.0f).scale(1.2f).life(16).glow(false);
        }
    }

    static void aura(int el, Entity e, double r, int dur) {
        if (e == null) {
            return;
        }
        FxClient.run(age -> {
            if (age >= dur || e.isDead) {
                return true;
            }
            for (int s = 0; s < 3; ++s) {
                double a = (double)age * 0.35 + (double)s * Math.PI * 2.0 / 3.0;
                double h = (double)(age % 20) / 20.0 * 2.0;
                FxClient.P(e.posX + Math.cos(a) * r, e.posY + h, e.posZ + Math.sin(a) * r, 0.0, 0.01, 0.0, 1).color(FxClient.main(el)).toColor(FxClient.core(el)).scale(0.9f).life(8).shrink(0.2f);
            }
            if (age % 3 == 0) {
                FxClient.puff(el, e.posX + FxClient.rnd(r), e.posY + 0.1, e.posZ + FxClient.rnd(r), 0.0, 0.04, 0.0, 1.0f);
            }
            return false;
        });
    }

    static void tierUp(int el, Entity e, double x, double y, double z, int tier) {
        float[] fArray;
        double cz;
        double cx = e != null ? e.posX : x;
        double cy = (e != null ? e.posY : y) + 1.0;
        double d = cz = e != null ? e.posZ : z;
        if (tier <= 1) {
            float[] fArray2 = new float[3];
            fArray2[0] = 1.0f;
            fArray2[1] = 1.0f;
            fArray = fArray2;
            fArray2[2] = 1.0f;
        } else if (tier == 2) {
            float[] fArray3 = new float[3];
            fArray3[0] = 1.0f;
            fArray3[1] = 0.85f;
            fArray = fArray3;
            fArray3[2] = 0.3f;
        } else {
            fArray = FxClient.core(el);
        }
        float[] col = fArray;
        int c = FxClient.n(16 + tier * 6);
        for (int i = 0; i < c; ++i) {
            double a = Math.PI * 2 * (double)i / (double)c;
            FxClient.P(cx, cy, cz, Math.cos(a) * 0.35, 0.0, Math.sin(a) * 0.35, 1).color(col).toColor(FxClient.main(el)).scale(1.0f + (float)tier * 0.2f).life(7).drag(0.8f).shrink(0.2f);
        }
        FxClient.P(cx, cy, cz, 0.0, 0.0, 0.0, 1).color(col).scale(3.0f + (float)tier).life(4).shrink(0.2f);
    }

    static void spin(int el, Entity e, double x, double y, double z, double r, int dur) {
        FxClient.run(age -> {
            if (age >= dur) {
                return true;
            }
            double cx = e != null ? e.posX : x;
            double cy = (e != null ? e.posY : y) + 1.0;
            double cz = e != null ? e.posZ : z;
            for (int s = 0; s < 2; ++s) {
                double base = (double)age * 1.1 + (double)s * Math.PI;
                for (int k = 0; k < FxClient.n(8.0); ++k) {
                    double a = base + (double)k * 0.18;
                    double tilt = Math.sin(a * 0.5 + (double)s) * 0.4;
                    FxClient.P(cx + Math.cos(a) * r, cy + tilt, cz + Math.sin(a) * r, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(1.3 - (double)k * 0.1)).life(4).shrink(0.2f);
                }
            }
            if (age % 2 == 0) {
                double a = (double)age * 1.1;
                if (Fx.is(el, 0)) {
                    FxClient.vanilla(EnumParticleTypes.SWEEP_ATTACK, cx + Math.cos(a) * r * 0.7, cy, cz + Math.sin(a) * r * 0.7, 0.0, 0.0, 0.0, new int[0]);
                } else {
                    FxClient.puff(el, cx + Math.cos(a) * r, cy, cz + Math.sin(a) * r, 0.0, 0.02, 0.0, 1.2f);
                }
            }
            return false;
        });
    }

    static void barrage(int el, double x, double y, double z, double s) {
        for (int k = 0; k < 3; ++k) {
            double a = RNG.nextDouble() * Math.PI;
            double b = RNG.nextDouble() * Math.PI * 2.0;
            double dx = Math.cos(b) * Math.sin(a);
            double dy = Math.cos(a);
            double dz = Math.sin(b) * Math.sin(a);
            FxClient.line(el, x - dx * s, y - dy * s, z - dz * s, x + dx * s, y + dy * s, z + dz * s, 1.0);
        }
        FxClient.impact(el, x, y, z, 0.8);
    }

    static void flash(int el, double x, double y, double z, double s) {
        FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(3.0 + s * 2.0)).life(3).shrink(0.1f);
        for (int i = 0; i < FxClient.n(6.0 + s * 4.0); ++i) {
            FxClient.P(x, y, z, FxClient.rnd(0.3), FxClient.rnd(0.3), FxClient.rnd(0.3), 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(0.8f).life(8).drag(0.85f);
        }
    }

    public static void boltTrail(Entity b, int el, float size, int kind) {
        if (FxClient.world() == null) {
            return;
        }
        if (b.isInvisible()) {
            return;
        }
        double x = b.posX;
        double y = b.posY;
        double z = b.posZ;
        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        if (view != null && view.getDistanceSq(x, y, z) > 2304.0) {
            return;
        }
        if (kind >= 3) {
            if (b.ticksExisted % 2 == 0) {
                FxClient.spark(el, x - b.motionX * 0.5, y - b.motionY * 0.5, z - b.motionZ * 0.5, FxClient.rnd(0.03), FxClient.rnd(0.03), FxClient.rnd(0.03), 0.5f, 5);
            }
            return;
        }
        if (kind == 1) {
            FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(size * 1.5f).life(4).shrink(0.3f);
            double mx = b.motionX;
            double my = b.motionY;
            double mz = b.motionZ;
            for (int i = 1; i <= 3; ++i) {
                double t = (double)i / 3.0;
                FxClient.spark(el, x - mx * t, y - my * t, z - mz * t, FxClient.rnd(0.02), FxClient.rnd(0.02), FxClient.rnd(0.02), 0.6f, 6);
            }
            return;
        }
        if (FxMesh.trackBolt(b, el, size, kind)) {
            if (b.ticksExisted % 2 == 0) {
                FxClient.spark(el, x + FxClient.rnd((double)size * 0.4), y + FxClient.rnd((double)size * 0.4), z + FxClient.rnd((double)size * 0.4), FxClient.rnd(0.04) - b.motionX * 0.1, FxClient.rnd(0.04) - b.motionY * 0.1, FxClient.rnd(0.04) - b.motionZ * 0.1, 0.6f, 8);
            }
            FxClient.puff(el, x - b.motionX * 0.6 + FxClient.rnd((double)size * 0.3), y - b.motionY * 0.6 + FxClient.rnd((double)size * 0.3), z - b.motionZ * 0.6 + FxClient.rnd((double)size * 0.3), FxClient.rnd(0.02), FxClient.rnd(0.02), FxClient.rnd(0.02), size * (kind == 2 ? 1.5f : 1.0f));
            return;
        }
        FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(size * (kind == 2 ? 4.5f : 3.0f)).life(3).shrink(0.5f);
        for (int i = 0; i < FxClient.n(kind == 2 ? 6.0 : 3.0); ++i) {
            FxClient.puff(el, x + FxClient.rnd((double)size * 0.3), y + FxClient.rnd((double)size * 0.3), z + FxClient.rnd((double)size * 0.3), FxClient.rnd(0.03), FxClient.rnd(0.03), FxClient.rnd(0.03), size * (kind == 2 ? 1.8f : 1.2f));
        }
    }

    static void spellHit(int el, double x, double y, double z, double r) {
        if (r >= 2.0) {
            FxClient.explosion(el, x, y, z, r);
        } else {
            FxClient.impact(el, x, y, z, Math.max(0.8, r));
            FxClient.ring(el, x, y, z, Math.max(1.0, r * 1.2), 3);
        }
        double rr = Math.max(0.8, r);
        int c = FxClient.n(10.0 + rr * 6.0);
        int kind = RNG.nextBoolean() ? Fx.primary(el) : Fx.secondary(el);
        block10: for (int i = 0; i < c; ++i) {
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double sp = 0.08 + RNG.nextDouble() * 0.12 * rr;
            double vx = Math.cos(a) * sp;
            double vz = Math.sin(a) * sp;
            switch (kind) {
                case 1: {
                    FxClient.P(x + FxClient.rnd(rr * 0.5), y + 0.2, z + FxClient.rnd(rr * 0.5), vx * 0.4, 0.08 + RNG.nextDouble() * 0.12, vz * 0.4, 4).color(1.0f, 1.0f, 1.0f).scale(1.2f + RNG.nextFloat()).life(14 + RNG.nextInt(10)).shrink(0.3f).drag(0.93f);
                    continue block10;
                }
                case 2: {
                    FxClient.P(x, y + 0.4, z, vx * 1.5, 0.15 + RNG.nextDouble() * 0.2, vz * 1.5, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.0f).life(18 + RNG.nextInt(8)).gravity(0.8f);
                    continue block10;
                }
                case 3: {
                    FxClient.P(x, y + 0.4, z, vx * 3.0, FxClient.rnd(0.25), vz * 3.0, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(0.7f).life(6 + RNG.nextInt(5)).drag(0.8f);
                    continue block10;
                }
                case 4: 
                case 10: {
                    double d = rr * (1.0 + RNG.nextDouble());
                    FxClient.P(x + Math.cos(a) * d, y + 0.2 + RNG.nextDouble(), z + Math.sin(a) * d, -Math.cos(a) * d * 0.09, 0.01, -Math.sin(a) * d * 0.09, 2).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(1.6f).life(11).alpha(0.8f);
                    continue block10;
                }
                case 11: {
                    FxClient.P(x + Math.cos(a) * 0.4, y + 0.3, z + Math.sin(a) * 0.4, vx * 2.0 - vz, 0.03, vz * 2.0 + vx, 2).color(FxClient.core(el)).scale(1.4f).life(12).alpha(0.55f).drag(0.9f);
                    continue block10;
                }
                case 7: 
                case 12: {
                    FxClient.P(x + FxClient.rnd(rr * 0.6), y + 0.1, z + FxClient.rnd(rr * 0.6), 0.0, 0.06 + RNG.nextDouble() * 0.08, 0.0, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.0f).life(20 + RNG.nextInt(10));
                    continue block10;
                }
                case 13: {
                    FxClient.P(x + FxClient.rnd(rr * 0.7), y + 0.1, z + FxClient.rnd(rr * 0.7), vx * 0.3, 0.03 + RNG.nextDouble() * 0.05, vz * 0.3, RNG.nextBoolean() ? 7 : 3).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(1.3f).life(24 + RNG.nextInt(12)).drag(0.95f);
                    continue block10;
                }
                case 5: {
                    FxClient.P(x, y + 0.2, z, vx * 1.5, 0.2 + RNG.nextDouble() * 0.2, vz * 1.5, 9).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale(1.2f).life(20).gravity(1.0f).glow(false);
                    continue block10;
                }
                default: {
                    FxClient.P(x, y + 0.4, z, vx * 1.6, FxClient.rnd(0.15), vz * 1.6, RNG.nextInt(3) == 0 ? 6 : 0).color(FxClient.main(el)).toColor(FxClient.core(el)).scale(0.9f).life(12 + RNG.nextInt(6)).drag(0.88f);
                }
            }
        }
        if (Fx.is(el, 5) || r >= 2.0) {
            FxClient.debrisAt(x, y, z, rr, (int)(8.0 + rr * 4.0));
        }
        if (Fx.is(el, 2)) {
            FxClient.vanilla(EnumParticleTypes.SNOW_SHOVEL, x, y + 0.3, z, 0.0, 0.1, 0.0, new int[0]);
        }
    }

    public static void chargeMote(int el, double x, double y, double z, float charge, boolean near) {
        if (FxClient.world() == null || DebugToggles.noFx) {
            return;
        }
        float s = near ? 0.45f : 1.0f;
        FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(s * (0.6f + charge * 1.6f)).life(2).shrink(0.2f);
        int c = 1 + (int)(charge * 2.5f);
        for (int i = 0; i < c; ++i) {
            double d = (near ? 0.35 : 0.8) * (0.7 + RNG.nextDouble() * 0.6);
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double b = (RNG.nextDouble() - 0.5) * Math.PI;
            double ox = Math.cos(a) * Math.cos(b) * d;
            double oy = Math.sin(b) * d;
            double oz = Math.sin(a) * Math.cos(b) * d;
            FxClient.P(x + ox, y + oy, z + oz, -ox / 7.0, -oy / 7.0, -oz / 7.0, RNG.nextInt(4) == 0 ? 6 : 0).color(FxClient.main(el)).toColor(FxClient.core(el)).scale(s * 0.7f).life(7).drag(1.0f);
        }
        if (!near && RNG.nextInt(3) == 0) {
            FxClient.puff(el, x + FxClient.rnd(0.2), y + FxClient.rnd(0.2), z + FxClient.rnd(0.2), FxClient.rnd(0.02), 0.01, FxClient.rnd(0.02), 0.8f);
        }
    }

    public static void handBurst(int el, double x, double y, double z, double dx, double dy, double dz, boolean near) {
        int i;
        if (FxClient.world() == null || DebugToggles.noFx) {
            return;
        }
        float s = near ? 0.5f : 1.0f;
        FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(s * 3.2f).life(4).shrink(0.1f);
        for (i = 0; i < FxClient.n(12.0); ++i) {
            double sp = 0.15 + RNG.nextDouble() * 0.35;
            FxClient.P(x, y, z, dx * sp + FxClient.rnd(0.12), dy * sp + FxClient.rnd(0.12), dz * sp + FxClient.rnd(0.12), 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(s * 0.8f).life(6 + RNG.nextInt(5)).drag(0.82f);
        }
        for (i = 0; i < FxClient.n(4.0); ++i) {
            FxClient.puff(el, x, y, z, dx * 0.1 + FxClient.rnd(0.05), dy * 0.1 + FxClient.rnd(0.05), dz * 0.1 + FxClient.rnd(0.05), s * 1.0f);
        }
    }

    static void nuke(int el, double x, double y, double z, double R) {
        FxClient.P(x, y + R * 0.3, z, 0.0, 0.0, 0.0, 1).color(1.0f, 1.0f, 1.0f).scale((float)(R * 8.0)).life(6).shrink(0.1f);
        for (int i = 0; i < FxClient.n(140.0); ++i) {
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double u = RNG.nextDouble();
            double sp = R * (0.06 + RNG.nextDouble() * 0.1);
            FxClient.P(x, y + 1.0, z, Math.cos(a) * sp * (1.0 - u * 0.5), u * sp * 1.2 + 0.2, Math.sin(a) * sp * (1.0 - u * 0.5), 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.6f).life(30 + RNG.nextInt(25)).gravity(0.35f).drag(0.96f);
        }
        FxClient.debrisAt(x, y, z, R * 0.7, (int)(40.0 + R * 4.0));
        float[] smoke = new float[]{0.33f, 0.31f, 0.3f};
        float[] dk = FxClient.dark(el);
        float[] mix = new float[]{(smoke[0] * 2.0f + dk[0]) / 3.0f, (smoke[1] * 2.0f + dk[1]) / 3.0f, (smoke[2] * 2.0f + dk[2]) / 3.0f};
        FxClient.run(age -> {
            double a;
            int i;
            if (age > 60) {
                return true;
            }
            double k = Math.min(1.0, (double)age / 45.0);
            double e = 1.0 - (1.0 - k) * (1.0 - k);
            double capY = y + R * 0.6 + R * 2.3 * e;
            double capR = R * (0.6 + 0.8 * e);
            if (age < 48) {
                for (i = 0; i < FxClient.n(4.0); ++i) {
                    FxClient.P(x + FxClient.rnd(R * 0.22), y + RNG.nextDouble() * (capY - y), z + FxClient.rnd(R * 0.22), FxClient.rnd(0.02), 0.06 + RNG.nextDouble() * 0.04, FxClient.rnd(0.02), 2).color(mix).scale((float)(R * 3.2)).life(60 + RNG.nextInt(30)).glow(false).alpha(0.85f).drag(0.95f);
                }
            }
            for (i = 0; i < FxClient.n(age < 45 ? 7.0 : 2.0); ++i) {
                a = RNG.nextDouble() * Math.PI * 2.0;
                double rr = capR * (0.6 + RNG.nextDouble() * 0.5);
                FxClient.P(x + Math.cos(a) * rr, capY + FxClient.rnd(R * 0.35), z + Math.sin(a) * rr, Math.cos(a) * 0.04, 0.02, Math.sin(a) * 0.04, 2).color(mix).scale((float)(R * 4.5)).life(70 + RNG.nextInt(40)).glow(false).alpha(0.9f).drag(0.97f);
            }
            if (age < 42) {
                for (i = 0; i < FxClient.n(3.0); ++i) {
                    a = RNG.nextDouble() * Math.PI * 2.0;
                    FxClient.P(x + Math.cos(a) * capR * 0.7, capY - R * 0.35, z + Math.sin(a) * capR * 0.7, 0.0, 0.02, 0.0, 1).color(FxClient.main(el)).toColor(FxClient.dark(el)).scale((float)(R * 2.6)).life(22).shrink(0.2f);
                }
            }
            if (age < 32) {
                double kk = (double)age / 36.0;
                double fr = R * (0.6 + 4.6 * (1.0 - (1.0 - kk) * (1.0 - kk)));
                for (int i2 = 0; i2 < FxClient.n(10.0); ++i2) {
                    double a2 = RNG.nextDouble() * Math.PI * 2.0;
                    FxClient.P(x + Math.cos(a2) * fr, y + 0.4, z + Math.sin(a2) * fr, Math.cos(a2) * 0.35, 0.05, Math.sin(a2) * 0.35, 2).color(0.72f, 0.66f, 0.56f).scale((float)(R * 2.6)).life(26 + RNG.nextInt(10)).glow(false).alpha(0.7f).drag(0.88f);
                }
            }
            return false;
        });
    }

    static {
        shakeTotal = 1;
        JOBS = new ArrayList<Job>();
        PAL = new float[][][]{new float[][]{{1.0f, 1.0f, 1.0f}, {0.82f, 0.9f, 1.0f}, {0.5f, 0.56f, 0.68f}}, new float[][]{{1.0f, 0.95f, 0.6f}, {1.0f, 0.48f, 0.08f}, {0.35f, 0.1f, 0.04f}}, new float[][]{{1.0f, 1.0f, 1.0f}, {0.55f, 0.86f, 1.0f}, {0.22f, 0.48f, 0.95f}}, new float[][]{{1.0f, 1.0f, 1.0f}, {1.0f, 0.95f, 0.45f}, {0.5f, 0.6f, 1.0f}}, new float[][]{{0.75f, 1.0f, 0.65f}, {0.32f, 0.85f, 0.4f}, {0.22f, 0.05f, 0.28f}}, new float[][]{{1.0f, 0.9f, 0.6f}, {0.72f, 0.56f, 0.34f}, {0.34f, 0.24f, 0.14f}}, new float[][]{{1.0f, 0.8f, 1.0f}, {0.75f, 0.33f, 1.0f}, {0.2f, 0.04f, 0.35f}}, new float[][]{{1.0f, 1.0f, 0.85f}, {1.0f, 0.85f, 0.35f}, {0.5f, 1.0f, 0.5f}}, new float[][]{{0.95f, 0.85f, 1.0f}, {0.58f, 0.45f, 1.0f}, {0.24f, 0.14f, 0.6f}}, new float[][]{{1.0f, 0.6f, 0.6f}, {0.9f, 0.08f, 0.1f}, {0.35f, 0.0f, 0.0f}}, new float[][]{{0.72f, 0.6f, 0.92f}, {0.35f, 0.24f, 0.5f}, {0.05f, 0.03f, 0.1f}}, new float[][]{{1.0f, 1.0f, 1.0f}, {0.78f, 1.0f, 0.95f}, {0.45f, 0.75f, 0.7f}}, new float[][]{{1.0f, 1.0f, 0.9f}, {1.0f, 0.88f, 0.45f}, {1.0f, 0.66f, 0.18f}}, new float[][]{{0.85f, 1.0f, 0.5f}, {0.45f, 0.85f, 0.15f}, {0.15f, 0.35f, 0.05f}}};
        PAL_RING = new float[8][3];
        distMul = 1.0;
        METEOR_FROM = new Vec3d(-8.0, 28.0, -4.0);
    }

    static final class Counted
    extends FxParticle {
        private boolean counted = true;

        Counted(World w, double x, double y, double z, double vx, double vy, double vz, int sheet) {
            super(w, x, y, z, vx, vy, vz, sheet);
        }

        public void setExpired() {
            if (this.counted) {
                this.counted = false;
                live = Math.max(0, live - 1);
                quietTicks = 0;
            }
            super.setExpired();
        }
    }

    static final class Job {
        final Running r;
        final double distMul;
        int age;

        Job(Running r, double distMul) {
            this.r = r;
            this.distMul = distMul;
        }
    }

    static interface Running {
        public boolean tick(int var1);
    }
}

