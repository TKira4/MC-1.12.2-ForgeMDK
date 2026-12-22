package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Persistent Client Graphics, Performance & HUD Settings (config/undyingarcana/client.json).
 * Every toggle and preset drives live client systems immediately with zero restart required.
 */
@SideOnly(Side.CLIENT)
public final class ClientSettings {
    private static final Logger LOG = LogManager.getLogger("UndyingArcana-ClientSettings");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final int PRESET_AUTO = 0;
    public static final int PRESET_LOW = 1;
    public static final int PRESET_MEDIUM = 2;
    public static final int PRESET_HIGH = 3;
    public static final int PRESET_ULTRA = 4;

    public static volatile int preset = PRESET_AUTO;
    public static volatile float vfxQuality = 1.0f;       // 0.35..1.00 when pinned; Auto uses FxPerf governor
    public static volatile float shakeScale = 0.85f;      // 0.0 (Off), 0.5 (Subtle), 0.85/1.0 (Full)
    public static volatile boolean bossPhaseAura = true;
    public static volatile boolean damageNumbers = true;
    public static volatile boolean dungeonParticles = true;
    public static volatile boolean dungeonAmbientSfx = true;
    public static volatile boolean showPowerHud = true;
    public static volatile boolean showSkillHud = true;
    public static volatile boolean showAllyHud = true;
    public static volatile boolean showBossHud = true;
    public static volatile boolean showQuickGuide = true;
    public static volatile int gateHudMode = 0;           // 0 Top-Left, 1 Bottom-Left, 2 Compact, 3 Hidden
    public static volatile boolean showFxStats = false;
    public static volatile boolean modMusic = true;       // MusicDirector: boss / Blood Moon / gate music

    private static final class Data {
        int preset = PRESET_AUTO;
        float vfxQuality = 1.0f;
        float shakeScale = 0.85f;
        boolean bossPhaseAura = true;
        boolean damageNumbers = true;
        boolean dungeonParticles = true;
        boolean dungeonAmbientSfx = true;
        boolean showPowerHud = true;
        boolean showSkillHud = true;
        boolean showAllyHud = true;
        boolean showBossHud = true;
        boolean showQuickGuide = true;
        int gateHudMode = 0;
        boolean showFxStats = false;
        boolean modMusic = true;
    }

    private ClientSettings() {
    }

    private static File file() {
        return new File(Loader.instance().getConfigDir(), "undyingarcana/client.json");
    }

    public static boolean isVi() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.getLanguageManager() != null && mc.getLanguageManager().getCurrentLanguage() != null) {
                String code = mc.getLanguageManager().getCurrentLanguage().getLanguageCode();
                return code != null && code.toLowerCase().startsWith("vi");
            }
        } catch (RuntimeException ignored) {
        }
        return false;
    }

    public static void load() {
        File f = file();
        if (f.isFile()) {
            try (BufferedReader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                Data d = GSON.fromJson(r, Data.class);
                if (d != null) {
                    preset = Math.max(0, Math.min(4, d.preset));
                    vfxQuality = Math.max(0.30f, Math.min(1.00f, d.vfxQuality));
                    shakeScale = Math.max(0.0f, Math.min(1.0f, d.shakeScale));
                    bossPhaseAura = d.bossPhaseAura;
                    damageNumbers = d.damageNumbers;
                    dungeonParticles = d.dungeonParticles;
                    dungeonAmbientSfx = d.dungeonAmbientSfx;
                    showPowerHud = d.showPowerHud;
                    showSkillHud = d.showSkillHud;
                    showAllyHud = d.showAllyHud;
                    showBossHud = d.showBossHud;
                    showQuickGuide = d.showQuickGuide;
                    gateHudMode = Math.max(0, Math.min(3, d.gateHudMode));
                    showFxStats = d.showFxStats;
                    modMusic = d.modMusic;
                }
            } catch (Exception ex) {
                LOG.warn("Could not read client.json, using defaults: " + ex.getMessage());
            }
        }
        apply();
    }

    public static void save() {
        apply();
        File f = file();
        try {
            if (f.getParentFile() != null) {
                f.getParentFile().mkdirs();
            }
            Data d = new Data();
            d.preset = preset;
            d.vfxQuality = vfxQuality;
            d.shakeScale = shakeScale;
            d.bossPhaseAura = bossPhaseAura;
            d.damageNumbers = damageNumbers;
            d.dungeonParticles = dungeonParticles;
            d.dungeonAmbientSfx = dungeonAmbientSfx;
            d.showPowerHud = showPowerHud;
            d.showSkillHud = showSkillHud;
            d.showAllyHud = showAllyHud;
            d.showBossHud = showBossHud;
            d.showQuickGuide = showQuickGuide;
            d.gateHudMode = gateHudMode;
            d.showFxStats = showFxStats;
            d.modMusic = modMusic;
            try (BufferedWriter w = Files.newBufferedWriter(f.toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(d, w);
            }
        } catch (Exception ex) {
            LOG.warn("Could not save client.json: " + ex.getMessage());
        }
    }

    public static void applyPreset(int p) {
        preset = Math.max(0, Math.min(4, p));
        switch (preset) {
            case PRESET_LOW:
                vfxQuality = 0.35f;
                shakeScale = 0.0f;
                bossPhaseAura = false;
                dungeonParticles = false;
                break;
            case PRESET_MEDIUM:
                vfxQuality = 0.65f;
                shakeScale = 0.5f;
                bossPhaseAura = true;
                dungeonParticles = true;
                break;
            case PRESET_HIGH:
                vfxQuality = 0.90f;
                shakeScale = 0.85f;
                bossPhaseAura = true;
                dungeonParticles = true;
                break;
            case PRESET_ULTRA:
                vfxQuality = 1.00f;
                shakeScale = 1.0f;
                bossPhaseAura = true;
                dungeonParticles = true;
                break;
            default: // AUTO
                vfxQuality = 1.00f;
                shakeScale = 0.85f;
                bossPhaseAura = true;
                dungeonParticles = true;
                break;
        }
        save();
    }

    public static void resetDefaults() {
        preset = PRESET_AUTO;
        vfxQuality = 1.0f;
        shakeScale = 0.85f;
        bossPhaseAura = true;
        damageNumbers = true;
        dungeonParticles = true;
        dungeonAmbientSfx = true;
        showPowerHud = true;
        showSkillHud = true;
        showAllyHud = true;
        showBossHud = true;
        showQuickGuide = true;
        gateHudMode = 0;
        showFxStats = false;
        modMusic = true;
        save();
    }

    public static void apply() {
        if (preset == PRESET_AUTO) {
            FxPerf.pinned = -1.0f;
        } else {
            FxPerf.pinned = vfxQuality;
            FxPerf.q = vfxQuality;
        }
        FxPerf.stats = showFxStats;
        GateHud.setMode(gateHudMode);
        Onboarding.Client.dismissedHud = !showQuickGuide;
    }
}
