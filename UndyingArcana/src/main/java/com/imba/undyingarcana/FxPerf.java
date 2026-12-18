package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * VFX wave 5, performance: a governor that watches the frame time and how much of it the mod's effects take, and
 * turns the effect quality down (fewer particles, coarser meshes, simpler sprites, a lower live cap) when the game
 * drops below 45 FPS while effects cost real time, and back up once it recovers. /uadebug quality pins it,
 * /uadebug fxstats shows the numbers.
 */
@SideOnly(value=Side.CLIENT)
public final class FxPerf {
    /** Current quality, 0.3..1; multiplies particle counts, mesh detail and the live cap. */
    static float q = 1.0f;
    /** -1 auto, otherwise a pinned quality. */
    static float pinned = -1.0f;
    static boolean stats;
    private static long lastFrame;
    private static double frameMs = 16.7;
    private static double fxMs;
    private static long fxStart;
    private static double fxFrameMs;
    private static int ticks;

    /** Wrap the mod's own render passes: begin() ... end(). */
    static void begin() {
        fxStart = System.nanoTime();
    }

    static void end() {
        fxFrameMs += (double)(System.nanoTime() - fxStart) / 1.0E6;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START) {
            return;
        }
        long now = System.nanoTime();
        if (lastFrame != 0L) {
            double ms = Math.min(250.0, (double)(now - lastFrame) / 1.0E6);
            frameMs += (ms - frameMs) * 0.05;
            fxMs += (fxFrameMs - fxMs) * 0.05;
        }
        fxFrameMs = 0.0;
        lastFrame = now;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || Minecraft.getMinecraft().world == null) {
            return;
        }
        if (pinned >= 0.0f) {
            q = pinned;
            return;
        }
        // decide twice a second: drop fast when effects are a real share of a slow frame, climb back slowly
        if (++ticks % 10 != 0) {
            return;
        }
        double fps = 1000.0 / Math.max(1.0, frameMs);
        if (fps < 45.0 && fxMs > 1.0 && fxMs > frameMs * 0.08) {
            q = Math.max(0.3f, q - (fps < 30.0 ? 0.15f : 0.08f));
        } else if (fps > 55.0 || fxMs < 0.5) {
            q = Math.min(1.0f, q + 0.04f);
        }
    }

    static String setQuality(String arg) {
        switch (arg) {
            case "low": {
                pinned = 0.35f;
                break;
            }
            case "medium": {
                pinned = 0.65f;
                break;
            }
            case "high": {
                pinned = 1.0f;
                break;
            }
            default: {
                pinned = -1.0f;
            }
        }
        q = pinned >= 0.0f ? pinned : q;
        return "Effect quality: " + (pinned < 0.0f ? "auto (drops below 45 FPS when effects cost time)" : arg + " (" + Math.round(pinned * 100.0f) + "%)");
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Text e) {
        if (!stats) {
            return;
        }
        String[] lines = {
            String.format("§dUA fx§f  %.0f FPS  fx %.2f ms  quality %d%%%s", 1000.0 / Math.max(1.0, frameMs), fxMs, Math.round(q * 100.0f), pinned < 0.0f ? " auto" : " pinned"),
            String.format("particles %d / %d   sprites %d   meshes %d   jobs %d", FxClient.live, FxPerf.liveCap(), FxSprite.size(), FxMesh.MESHES.size(), FxClient.JOBS.size())
        };
        for (String s : lines) {
            e.getRight().add(s);
        }
    }

    static int liveCap() {
        return Math.max(450, Math.round(1800.0f * q));
    }

    static String toggleStats() {
        stats = !stats;
        return stats ? "FX stats on (right side of F3 area)" : "FX stats off";
    }

    static double currentFps() {
        return 1000.0 / Math.max(1.0, frameMs);
    }

    static double currentFxMs() {
        return fxMs;
    }

    static float currentQuality() {
        return q;
    }
}
