/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.apache.logging.log4j.LogManager
 */
package com.imba.undyingarcana;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;

@SideOnly(value=Side.CLIENT)
public final class DebugToggles {
    public static volatile boolean noFx;
    public static volatile boolean noMesh;
    public static volatile boolean noShake;
    public static volatile boolean noHud;
    public static volatile boolean noPair;
    public static volatile boolean noSound;
    public static volatile boolean noGlow;
    public static volatile boolean noNear;
    public static volatile boolean noVanilla;
    public static volatile boolean noMeshFx;
    public static volatile boolean noJobs;
    private static long lastReport;

    public static boolean skipParticle(boolean glowSheet, double x, double y, double z) {
        if (noGlow && glowSheet) {
            return true;
        }
        if (noNear) {
            Entity v = Minecraft.getMinecraft().getRenderViewEntity();
            return v != null && v.getDistanceSq(x, y - (double)v.getEyeHeight(), z) < 9.0;
        }
        return false;
    }

    public static void report(String msg) {
        LogManager.getLogger((String)"UndyingArcana-Debug").warn(msg);
        long now = System.currentTimeMillis();
        Minecraft mc = Minecraft.getMinecraft();
        if (now - lastReport > 1000L && mc.player != null) {
            lastReport = now;
            mc.player.sendMessage(new TextComponentString("\u00a7c[UA debug] " + msg));
        }
    }

    private DebugToggles() {
    }

    public static void init() {
        ClientCommandHandler.instance.registerCommand(new Cmd());
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    private static String state() {
        return "\u00a7efx " + DebugToggles.off(noFx) + " mesh " + DebugToggles.off(noMesh) + " shake " + DebugToggles.off(noShake) + " hud " + DebugToggles.off(noHud) + " pair " + DebugToggles.off(noPair) + " sound " + DebugToggles.off(noSound) + " | glow " + DebugToggles.off(noGlow) + " near " + DebugToggles.off(noNear) + " vanilla " + DebugToggles.off(noVanilla) + " meshfx " + DebugToggles.off(noMeshFx) + " jobs " + DebugToggles.off(noJobs);
    }

    private static String off(boolean b) {
        return b ? "\u00a7cOFF\u00a7e" : "\u00a7aon\u00a7e";
    }

    private static final class Cmd
    extends CommandBase {
        private Cmd() {
        }

        public String getName() {
            return "uadebug";
        }

        public String getUsage(ICommandSender sender) {
            return "/uadebug <fx|mesh|shake|hud|pair|sound|glow|near|vanilla|meshfx|jobs|all|off|classic|gain <0.2-2>|bloom <0-2>|shader|impact|distort|hits|shapes|cine|quality <auto|low|medium|high>|fxstats|fxtest <explosion|nova|impact|pillar|ring|flash> [0-4|all] [element]>";
        }

        public int getRequiredPermissionLevel() {
            return 0;
        }

        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
            return args.length == 1 ? Cmd.getListOfStringsMatchingLastWord((String[])args, Arrays.asList("fx", "mesh", "shake", "hud", "pair", "sound", "glow", "near", "vanilla", "meshfx", "jobs", "all", "off", "classic", "gain", "bloom", "shader", "impact", "distort", "hits", "shapes", "cine", "quality", "fxstats", "fxtest")) : args.length == 2 && "fxtest".equals(args[0]) ? Cmd.getListOfStringsMatchingLastWord((String[])args, Arrays.asList(FxVariants.KIND_NAMES)) : args.length == 3 && "fxtest".equals(args[0]) ? Cmd.getListOfStringsMatchingLastWord((String[])args, Arrays.asList("all", "0", "1", "2", "3", "4")) : Collections.emptyList();
        }

        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            String a;
            switch (a = args.length > 0 ? args[0] : "") {
                case "fx": {
                    noFx = !noFx;
                    break;
                }
                case "mesh": {
                    noMesh = !noMesh;
                    break;
                }
                case "shake": {
                    noShake = !noShake;
                    break;
                }
                case "hud": {
                    noHud = !noHud;
                    break;
                }
                case "pair": {
                    noPair = !noPair;
                    break;
                }
                case "sound": {
                    noSound = !noSound;
                    break;
                }
                case "glow": {
                    noGlow = !noGlow;
                    break;
                }
                case "near": {
                    noNear = !noNear;
                    break;
                }
                case "vanilla": {
                    noVanilla = !noVanilla;
                    break;
                }
                case "meshfx": {
                    noMeshFx = !noMeshFx;
                    break;
                }
                case "jobs": {
                    noJobs = !noJobs;
                    break;
                }
                case "classic": {
                    FxSprite.classic = !FxSprite.classic;
                    sender.sendMessage(new TextComponentString(FxSprite.classic ? "§eGlow and spark particles: classic (vanilla sheet)" : "§eGlow and spark particles: soft sprites"));
                    break;
                }
                case "quality": {
                    sender.sendMessage(new TextComponentString("\u00a7e" + FxPerf.setQuality(args.length > 1 ? args[1] : "auto")));
                    return;
                }
                case "fxstats": {
                    sender.sendMessage(new TextComponentString("\u00a7e" + FxPerf.toggleStats()));
                    return;
                }
                case "cine": {
                    sender.sendMessage(new TextComponentString("§e" + FxCine.toggle()));
                    return;
                }
                case "shapes": {
                    FxMesh.noShapes = !FxMesh.noShapes;
                    sender.sendMessage(new TextComponentString("§eElement shapes (hex ice, flame rims, zigzag lightning, holy rays, dark shadow): " + (FxMesh.noShapes ? "off" : "on")));
                    return;
                }
                case "hits": {
                    sender.sendMessage(new TextComponentString("§e" + FxHits.toggle()));
                    return;
                }
                case "fxtest": {
                    int el = 1;
                    if (args.length > 3) {
                        try {
                            el = Integer.parseInt(args[3]);
                        }
                        catch (NumberFormatException ex) {
                            el = Fx.elementOf(args[3].toLowerCase());
                        }
                    }
                    sender.sendMessage(new TextComponentString("§e" + FxVariants.demo(args.length > 1 ? args[1] : "", args.length > 2 ? args[2] : "all", el)));
                    return;
                }
                case "gain": {
                    try {
                        FxSprite.gain = Math.max(0.2f, Math.min(2.0f, Float.parseFloat(args.length > 1 ? args[1] : "1")));
                    }
                    catch (NumberFormatException ex) {
                        FxSprite.gain = 1.0f;
                    }
                    sender.sendMessage(new TextComponentString("§eSprite brightness x" + FxSprite.gain));
                    break;
                }
                case "bloom": {
                    try {
                        ArcaneShaders.bloomIntensity = Math.max(0.0f, Math.min(2.5f, Float.parseFloat(args.length > 1 ? args[1] : "1.15")));
                    }
                    catch (NumberFormatException ex) {
                        ArcaneShaders.bloomIntensity = 1.15f;
                    }
                    sender.sendMessage(new TextComponentString("§eGPU HDR Bloom intensity: " + ArcaneShaders.bloomIntensity + " (GLSL active: " + ArcaneShaders.isAvailable() + ")"));
                    return;
                }
                case "shader": {
                    ArcaneShaders.enabled = !ArcaneShaders.enabled;
                    sender.sendMessage(new TextComponentString("§eGLSL FBO Shaders (Bloom/Distortion/Grading): " + (ArcaneShaders.enabled ? "§aON" : "§cOFF")));
                    return;
                }
                case "impact": {
                    ArcaneShaders.impactFramesEnabled = !ArcaneShaders.impactFramesEnabled;
                    sender.sendMessage(new TextComponentString("§eJJK Impact Frames: " + (ArcaneShaders.impactFramesEnabled ? "§aON" : "§cOFF")));
                    return;
                }
                case "distort": {
                    ArcaneShaders.distortionEnabled = !ArcaneShaders.distortionEnabled;
                    sender.sendMessage(new TextComponentString("§eShockwave Space Distortion & Radial Blur: " + (ArcaneShaders.distortionEnabled ? "§aON" : "§cOFF")));
                    return;
                }
                case "all": {
                    noSound = true;
                    noPair = true;
                    noHud = true;
                    noShake = true;
                    noMesh = true;
                    noFx = true;
                    break;
                }
                case "off": {
                    noSound = false;
                    noPair = false;
                    noHud = false;
                    noShake = false;
                    noMesh = false;
                    noFx = false;
                    noJobs = false;
                    noMeshFx = false;
                    noVanilla = false;
                    noNear = false;
                    noGlow = false;
                    break;
                }
                default: {
                    sender.sendMessage(new TextComponentString(this.getUsage(sender)));
                }
            }
            sender.sendMessage(new TextComponentString(DebugToggles.state()));
        }
    }

    public static final class Events {
        @SubscribeEvent
        public void onSound(PlaySoundEvent e) {
            if (noSound) {
                e.setResultSound(null);
            }
        }
    }
}

