package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * 10 Signature Domain Expansion Erection Sequences (56 ticks = 2.8 seconds):
 * Each Innate Realm constructs its reality with its own distinct 3D choreography:
 *   0 SHRINE    : Spatial-Cleave Reality Tears slicing open crimson curtains around the arena
 *   1 FROZEN    : 6-Spoke Hexagonal Flash-Freeze Wave + 24 Ice-Blade Comets slamming down from sky
 *   2 VOID      : Singularity Implosion -> Dimensional Inversion + descending golden geometric planes
 *   3 CALDERA   : Concentric Volcanic Tectonic Rings + 8 erupting magma geyser pillars
 *   4 THUNDER   : 8 Clockwise Sky-to-Ground Lightning Strikes igniting a live horizontal Tesla storm cage
 *   5 CATHEDRAL : 8 Descending Celestial God-Ray Pillars + unfurling golden cathedral arch-ribs
 *   6 GALE      : Twin Spiraling Emerald-White Cyclone Helixes carving outward from r=1 -> R
 *   7 BASTION   : 4 Heavy Concentric Seismic Shock-Rings + staggered rising amber rune monolith columns
 *   8 VENOM     : 8 Creeping Bioluminescent Root Tendrils climbing the rim & shooting overhead silk-web threads
 *   9 BLOODMOON : Sweeping Linear Ink-Shadow Wave across the marsh + snapping overhead Crimson Eclipse Ring
 */
@SideOnly(Side.CLIENT)
public final class DomainErectionFX {
    private DomainErectionFX() {
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
    }

    private static double smooth(double a, double b, double x) {
        double u = clamp01((x - a) / Math.max(1e-4, b - a));
        return u * u * (3.0 - 2.0 * u);
    }

    private static double easeOut(double u) {
        double inv = 1.0 - clamp01(u);
        return 1.0 - inv * inv * inv;
    }

    /** Plays tactile per-realm layered audio cues during the 56-tick erection sequence. */
    public static void tickSound(Minecraft mc, int realm, int clientAge, double cx, double cy, double cz) {
        if (mc.world == null || mc.player == null || clientAge <= 0 || clientAge > 56) {
            return;
        }
        if (mc.player.getDistanceSq(cx, cy, cz) > 56.0 * 56.0) {
            return;
        }
        String snd = null;
        float vol = 0.85f;
        float pitch = 1.0f;
        switch (realm) {
            case DomainCatalog.SHRINE:
                if (clientAge == 6 || clientAge == 12 || clientAge == 18 || clientAge == 24) {
                    snd = "minecraft:entity.player.attack.sweep"; pitch = 0.65f + (clientAge * 0.02f); vol = 0.95f;
                } else if (clientAge == 44) {
                    snd = "minecraft:entity.wither.spawn"; pitch = 1.35f; vol = 0.55f;
                }
                break;
            case DomainCatalog.FROZEN:
                if (clientAge == 8 || clientAge == 20 || clientAge == 30 || clientAge == 38) {
                    snd = "minecraft:block.glass.break"; pitch = 0.72f + clientAge * 0.015f; vol = 0.9f;
                }
                break;
            case DomainCatalog.VOID:
                if (clientAge == 6) {
                    snd = "minecraft:block.portal.trigger"; pitch = 0.55f; vol = 0.75f;
                } else if (clientAge == 24) {
                    snd = "minecraft:entity.endermen.teleport"; pitch = 0.52f; vol = 1.0f;
                }
                break;
            case DomainCatalog.CALDERA:
                if (clientAge == 10 || clientAge == 22 || clientAge == 34) {
                    snd = "minecraft:entity.generic.explode"; pitch = 0.55f + clientAge * 0.008f; vol = 0.68f;
                }
                break;
            case DomainCatalog.THUNDER:
                if (clientAge >= 6 && clientAge <= 42 && (clientAge - 6) % 5 == 0) {
                    snd = "minecraft:entity.lightning.impact"; pitch = 0.95f + (clientAge * 0.015f); vol = 0.75f;
                }
                break;
            case DomainCatalog.CATHEDRAL:
                if (clientAge == 8 || clientAge == 22 || clientAge == 36) {
                    snd = "minecraft:block.note.chime"; pitch = 0.75f + clientAge * 0.014f; vol = 1.0f;
                }
                break;
            case DomainCatalog.GALE:
                if (clientAge == 6 || clientAge == 18 || clientAge == 32) {
                    snd = "minecraft:entity.enderdragon.flap"; pitch = 1.15f; vol = 0.85f;
                }
                break;
            case DomainCatalog.BASTION:
                if (clientAge == 8 || clientAge == 18 || clientAge == 28 || clientAge == 38) {
                    snd = "minecraft:block.anvil.land"; pitch = 0.48f + clientAge * 0.006f; vol = 0.82f;
                }
                break;
            case DomainCatalog.VENOM:
                if (clientAge == 10 || clientAge == 24 || clientAge == 36) {
                    snd = "minecraft:entity.spider.ambient"; pitch = 0.58f; vol = 0.8f;
                }
                break;
            default: // BLOODMOON
                if (clientAge == 8) {
                    snd = "minecraft:entity.wolf.howl"; pitch = 0.62f; vol = 0.95f;
                } else if (clientAge == 34) {
                    snd = "minecraft:ambient.cave"; pitch = 0.72f; vol = 0.85f;
                }
                break;
        }
        if (snd != null) {
            net.minecraft.util.SoundEvent ev = net.minecraft.util.SoundEvent.REGISTRY.getObject(new net.minecraft.util.ResourceLocation(snd));
            if (ev != null) {
                mc.world.playSound(mc.player, cx, cy + 1.5, cz, ev, net.minecraft.util.SoundCategory.PLAYERS, vol, pitch);
            }
        }
    }

    /** Renders the realm-unique 3D manifestation / erection choreography during erect in (0.0 .. 1.0). */
    public static void render(Minecraft mc, Tessellator tes, BufferBuilder b, int realm,
            double cx, double cy, double cz, double r, double erect, double t, double fade,
            float[] cr, float[] mn, Vec3d cam) {
        if (erect <= 0.005 || erect >= 0.998 || fade <= 0.02) {
            return;
        }
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);

        switch (Math.max(0, Math.min(DomainCatalog.COUNT - 1, realm))) {
            case DomainCatalog.SHRINE:    erectShrine(tes, b, cx, cy, cz, r, erect, fade); break;
            case DomainCatalog.FROZEN:    erectFrozen(tes, b, cx, cy, cz, r, erect, fade); break;
            case DomainCatalog.VOID:      erectVoid(tes, b, cx, cy, cz, r, erect, t, fade); break;
            case DomainCatalog.CALDERA:   erectCaldera(tes, b, cx, cy, cz, r, erect, fade); break;
            case DomainCatalog.THUNDER:   erectThunder(tes, b, cx, cy, cz, r, erect, t, fade, cam); break;
            case DomainCatalog.CATHEDRAL: erectCathedral(tes, b, cx, cy, cz, r, erect, fade); break;
            case DomainCatalog.GALE:      erectGale(tes, b, cx, cy, cz, r, erect, fade); break;
            case DomainCatalog.BASTION:   erectBastion(tes, b, cx, cy, cz, r, erect, fade); break;
            case DomainCatalog.VENOM:     erectVenom(tes, b, cx, cy, cz, r, erect, fade); break;
            default:                      erectBloodmoon(tes, b, cx, cy, cz, r, erect, fade); break;
        }

        // Universal crisp lock-in ring pulse at Beat 3 (0.78..0.98)
        if (erect > 0.76) {
            double lu = (erect - 0.76) / 0.24;
            float la = (float) (Math.sin(lu * Math.PI) * 0.65 * fade);
            GlStateManager.blendFunc(770, 1);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            drawGroundRing(b, cx, cy + 0.14, cz, r * (0.82 + lu * 0.20), 0.75 * (1.0 - lu * 0.5), 48, cr, la);
            tes.draw();
        }

        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableTexture2D();
    }

    // 0) SHRINE: Spatial-Cleave Reality Tears slicing open vertical black-crimson rifts around the perimeter
    private static void erectShrine(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double fade) {
        float env = (float) (Math.sin(Math.min(1.0, e / 0.85) * Math.PI) * fade);
        if (env <= 0.01f) return;
        // Pass 1: Pitch-black spatial reality rifts tearing open in a ring
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 12; ++i) {
            double u = clamp01((e - i * 0.032) / 0.42);
            if (u <= 0.0 || u >= 1.0) continue;
            float a = (float) (Math.sin(u * Math.PI) * 0.92 * fade);
            double ang = (2.0 * Math.PI * i / 12.0) + 0.18;
            double dist = r * (0.58 + (i % 2) * 0.24);
            double px = cx + Math.cos(ang) * dist, pz = cz + Math.sin(ang) * dist;
            double tx = -Math.sin(ang), tz = Math.cos(ang);
            double h = (8.5 + (i % 3) * 3.5) * easeOut(u);
            double hw = (0.45 + 0.85 * Math.sin(u * Math.PI)) * (1.0 - u * 0.35);
            b.pos(px, cy - 0.5, pz).color(0.02f, 0.004f, 0.01f, a).endVertex();
            b.pos(px + tx * hw, cy + h * 0.5, pz + tz * hw).color(0.02f, 0.004f, 0.01f, a).endVertex();
            b.pos(px, cy + h, pz).color(0.02f, 0.004f, 0.01f, a).endVertex();
            b.pos(px - tx * hw, cy + h * 0.5, pz - tz * hw).color(0.02f, 0.004f, 0.01f, a).endVertex();
        }
        tes.draw();
        // Pass 2: Blazing crimson shear edges + outward ground blood-ink ring
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] crim = { 1.0f, 0.16f, 0.22f };
        float[] hot = { 1.0f, 0.82f, 0.84f };
        for (int i = 0; i < 12; ++i) {
            double u = clamp01((e - i * 0.032) / 0.42);
            if (u <= 0.0 || u >= 1.0) continue;
            float a = (float) (Math.sin(u * Math.PI) * 0.95 * fade);
            double ang = (2.0 * Math.PI * i / 12.0) + 0.18;
            double dist = r * (0.58 + (i % 2) * 0.24);
            double px = cx + Math.cos(ang) * dist, pz = cz + Math.sin(ang) * dist;
            double tx = -Math.sin(ang), tz = Math.cos(ang);
            double h = (9.5 + (i % 3) * 3.5) * easeOut(u);
            double w = 0.14;
            b.pos(px, cy - 0.5, pz).color(crim[0], crim[1], crim[2], a).endVertex();
            b.pos(px + tx * w, cy + h * 0.5, pz + tz * w).color(hot[0], hot[1], hot[2], a).endVertex();
            b.pos(px, cy + h, pz).color(crim[0], crim[1], crim[2], a).endVertex();
            b.pos(px - tx * w, cy + h * 0.5, pz - tz * w).color(hot[0], hot[1], hot[2], a).endVertex();
        }
        double rw = easeOut(clamp01(e / 0.62)) * r;
        drawGroundRing(b, cx, cy + 0.12, cz, rw, 1.3, 48, crim, (float) (0.85 * (1.0 - smooth(0.55, 0.80, e)) * fade));
        tes.draw();
    }

    // 1) FROZEN: 6-Spoke Hexagonal Flash-Freeze Wave + 24 Cyan Ice-Blade Comets slamming down from sky!
    private static void erectFrozen(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double fade) {
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] ice = { 0.42f, 0.92f, 1.0f };
        float[] core = { 0.92f, 0.99f, 1.0f };
        // Expanding 6-spoke frost star wave
        double wv = easeOut(clamp01(e / 0.55));
        float wa = (float) ((1.0 - smooth(0.45, 0.72, e)) * 0.92 * fade);
        if (wa > 0.01f) {
            drawGroundStarWave(b, cx, cy + 0.14, cz, r * wv, 6, 0.22, 1.15, ice, wa);
        }
        // 24 Ice-Blade Comets plunging vertically from sky & impacting with frost rings!
        for (int i = 0; i < 24; ++i) {
            double start = 0.14 + (i % 8) * 0.055 + (i / 8) * 0.08;
            double u = (e - start) / 0.28;
            if (u <= 0.0 || u >= 1.4) continue;
            double ang = (2.0 * Math.PI * i / 24.0) + (i % 3) * 0.21;
            double dist = r * (0.28 + (i % 5) * 0.14);
            double px = cx + Math.cos(ang) * dist, pz = cz + Math.sin(ang) * dist;
            if (u < 1.0) {
                double py = cy + (1.0 - u * u) * 22.0;
                drawBeamPillar(b, px, py, pz, py + 4.8, 0.18, 0.04, core, ice, (float) (0.92 * fade));
            } else {
                double iu = (u - 1.0) / 0.4;
                float ia = (float) ((1.0 - iu) * 0.85 * fade);
                drawGroundRing(b, px, cy + 0.12, pz, 0.4 + iu * 2.8, 0.35 * (1.0 - iu * 0.6), 16, ice, ia);
            }
        }
        tes.draw();
    }

    // 2) VOID: Singularity Contraction -> Dimensional Inversion + descending geometric cosmic planes
    private static void erectVoid(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double t, double fade) {
        // Phase A (0..0.30): Pitch-black singularity orb contracts intensely at center, then inverts outward!
        if (e < 0.45) {
            double u = e / 0.45;
            double sr = u < 0.48 ? (5.2 * (1.0 - u / 0.48) + 0.6) : (0.6 + Math.pow((u - 0.48) / 0.52, 2.0) * r * 1.1);
            float sa = (float) ((u < 0.55 ? 0.92 : (1.0 - (u - 0.55) / 0.45) * 0.85) * fade);
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            drawSimpleSphere(b, cx, cy + 2.2, cz, sr, 24, 12, 0.01f, 0.012f, 0.04f, sa);
            tes.draw();
        }
        // Phase B (0.24..0.92): Descending golden-cyan celestial coordinate rings locking from zenith!
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] cyan = { 0.48f, 0.90f, 1.0f };
        float[] gold = { 1.0f, 0.86f, 0.48f };
        for (int k = 0; k < 4; ++k) {
            double ku = clamp01((e - (0.18 + k * 0.11)) / 0.52);
            if (ku <= 0.0 || ku >= 1.0) continue;
            double ky = cy + (1.0 - easeOut(ku)) * (16.0 + k * 4.5) + 0.18 + k * 2.2;
            double kr = r * (0.32 + k * 0.20);
            float ka = (float) (Math.sin(ku * Math.PI) * 0.88 * fade);
            drawGroundRing(b, cx, ky, cz, kr, 0.42, 48, k % 2 == 0 ? gold : cyan, ka);
        }
        tes.draw();
    }

    // 3) CALDERA: Volcanic Magma Fracture Wave + 8 Erupting Lava Geyser Pillars around perimeter!
    private static void erectCaldera(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double fade) {
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] magma = { 1.0f, 0.32f, 0.04f };
        float[] whiteHot = { 1.0f, 0.92f, 0.56f };
        double rw = easeOut(clamp01(e / 0.62)) * r;
        float ra = (float) ((1.0 - smooth(0.55, 0.82, e)) * 0.90 * fade);
        if (ra > 0.01f) {
            drawGroundRing(b, cx, cy + 0.14, cz, rw, 1.8, 44, magma, ra);
        }
        for (int i = 0; i < 8; ++i) {
            double u = clamp01((e - (0.08 + (i % 4) * 0.08)) / 0.58);
            if (u <= 0.0 || u >= 1.0) continue;
            double ang = (2.0 * Math.PI * i / 8.0) + 0.35;
            double dist = r * (0.64 + (i % 2) * 0.16);
            double px = cx + Math.cos(ang) * dist, pz = cz + Math.sin(ang) * dist;
            double h = (12.0 + (i % 3) * 4.5) * easeOut(Math.min(1.0, u * 1.4));
            float a = (float) (Math.sin(u * Math.PI) * 0.92 * fade);
            drawBeamPillar(b, px, cy, pz, cy + h, 1.05 * (1.0 - u * 0.35), 0.32, whiteHot, magma, a);
            drawGroundRing(b, px, cy + 0.15, pz, 0.8 + u * 3.6, 0.55, 18, magma, a * 0.8f);
        }
        tes.draw();
    }

    // 4) THUNDER: 8 Clockwise Sky-to-Ground Lightning Strikes igniting a live horizontal Tesla cage!
    private static void erectThunder(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double t, double fade, Vec3d cam) {
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] elec = { 0.42f, 0.88f, 1.0f };
        float[] core = { 0.96f, 0.99f, 1.0f };
        int n = 8;
        double[][] pts = new double[n][3];
        for (int i = 0; i < n; ++i) {
            double ang = -Math.PI + (2.0 * Math.PI * i / n);
            pts[i] = new double[] { cx + Math.cos(ang) * r * 0.78, cy, cz + Math.sin(ang) * r * 0.78 };
        }
        int seedBase = (int) (t * 0.5);
        for (int i = 0; i < n; ++i) {
            double strikeAt = 0.06 + i * 0.075;
            double u = (e - strikeAt) / 0.24;
            if (u <= 0.0) continue;
            if (u < 1.0) {
                float a = (float) (Math.sin(u * Math.PI) * fade);
                Vec3d top = new Vec3d(pts[i][0] + Math.cos(i) * 1.5, cy + 28.0, pts[i][2] + Math.sin(i) * 1.5);
                Vec3d bot = new Vec3d(pts[i][0], cy + 0.2, pts[i][2]);
                FxMesh.jaggedArc(b, top, bot, 1.45, 0.16, 12, seedBase * 19 + i * 37, cam, elec, core, a);
                drawGroundRing(b, pts[i][0], cy + 0.16, pts[i][2], 0.6 + u * 4.2, 0.55 * (1.0 - u * 0.5), 20, elec, a);
            }
            // Once pylon i and i-1 have struck, snap live horizontal chain-lightning linking them!
            if (i > 0 && e < 0.96) {
                float linkA = (float) (Math.min(1.0, (e - strikeAt) / 0.08) * (1.0 - smooth(0.80, 0.96, e)) * 0.88 * fade);
                if (linkA > 0.02f) {
                    Vec3d p0 = new Vec3d(pts[i - 1][0], cy + 6.5, pts[i - 1][2]);
                    Vec3d p1 = new Vec3d(pts[i][0], cy + 6.5, pts[i][2]);
                    FxMesh.jaggedArc(b, p0, p1, 0.85, 0.09, 10, seedBase * 23 + i * 51, cam, elec, core, linkA);
                }
            }
        }
        tes.draw();
    }

    // 5) CATHEDRAL: 8 Descending Golden God-Ray Shafts + Unfurling Solar Halo Canopy!
    private static void erectCathedral(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double fade) {
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] gold = { 1.0f, 0.84f, 0.36f };
        float[] warm = { 1.0f, 0.98f, 0.88f };
        // Two parallel nave rows of 4 descending cathedral light shafts!
        for (int i = 0; i < 8; ++i) {
            int side = (i % 2 == 0) ? -1 : 1;
            int row = i / 2;
            double u = clamp01((e - row * 0.09) / 0.58);
            if (u <= 0.0 || u >= 1.0) continue;
            double px = cx + side * r * 0.44;
            double pz = cz + (1.5 - row) * (r * 0.42);
            double botY = cy + (1.0 - easeOut(Math.min(1.0, u * 1.8))) * 20.0;
            float a = (float) (Math.sin(u * Math.PI) * 0.78 * fade);
            drawBeamPillar(b, px, botY, pz, cy + 26.0, 1.35, 1.05, warm, gold, a);
            if (u > 0.45) {
                double ru = (u - 0.45) / 0.55;
                drawGroundRing(b, px, cy + 0.14, pz, 0.6 + ru * 3.2, 0.42, 20, gold, (float) ((1.0 - ru) * 0.75 * fade));
            }
        }
        // Overhead radiant solar halo unfurling at zenith
        double hu = clamp01((e - 0.26) / 0.64);
        if (hu > 0.0 && hu < 1.0) {
            float ha = (float) (Math.sin(hu * Math.PI) * 0.85 * fade);
            drawGroundRing(b, cx, cy + 13.5, cz, r * 0.56 * easeOut(hu), 0.95, 48, warm, ha);
        }
        tes.draw();
    }

    // 6) GALE: Twin Opposing Spiraling Cyclone Helixes carving outward from r=1 -> R!
    private static void erectGale(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double fade) {
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] mint = { 0.30f, 0.98f, 0.82f };
        float[] foam = { 0.90f, 1.0f, 0.98f };
        float env = (float) (Math.sin(clamp01(e / 0.94) * Math.PI) * 0.88 * fade);
        if (env <= 0.01f) { tes.draw(); return; }
        double curR = 1.5 + easeOut(e) * (r * 0.96);
        int segs = 40;
        for (int arm = 0; arm < 3; ++arm) {
            double baseA = arm * (Math.PI * 2.0 / 3.0) + e * 9.5;
            for (int s = 0; s < segs; ++s) {
                double u0 = (double) s / segs, u1 = (double) (s + 1) / segs;
                double a0 = baseA + u0 * 5.2, a1 = baseA + u1 * 5.2;
                double r0 = curR * (0.45 + 0.55 * u0), r1 = curR * (0.45 + 0.55 * u1);
                double y0 = cy + 0.4 + u0 * 14.5, y1 = cy + 0.4 + u1 * 14.5;
                double x0 = cx + Math.cos(a0) * r0, z0 = cz + Math.sin(a0) * r0;
                double x1 = cx + Math.cos(a1) * r1, z1 = cz + Math.sin(a1) * r1;
                double hh = 0.65 * Math.sin(u0 * Math.PI);
                float sa = (float) (env * Math.sin(u0 * Math.PI));
                b.pos(x0, y0 - hh, z0).color(mint[0], mint[1], mint[2], 0.0f).endVertex();
                b.pos(x1, y1 - hh, z1).color(mint[0], mint[1], mint[2], 0.0f).endVertex();
                b.pos(x1, y1, z1).color(foam[0], foam[1], foam[2], sa).endVertex();
                b.pos(x0, y0, z0).color(foam[0], foam[1], foam[2], sa).endVertex();
                b.pos(x0, y0, z0).color(foam[0], foam[1], foam[2], sa).endVertex();
                b.pos(x1, y1, z1).color(foam[0], foam[1], foam[2], sa).endVertex();
                b.pos(x1, y1 + hh, z1).color(mint[0], mint[1], mint[2], 0.0f).endVertex();
                b.pos(x0, y0 + hh, z0).color(mint[0], mint[1], mint[2], 0.0f).endVertex();
            }
        }
        tes.draw();
    }

    // 7) BASTION: 4 Heavy Concentric Seismic Shock-Rings + Staggered Amber Rune Columns Slamming Upward!
    private static void erectBastion(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double fade) {
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] amber = { 1.0f, 0.66f, 0.18f };
        float[] gold = { 1.0f, 0.92f, 0.56f };
        for (int k = 0; k < 4; ++k) {
            double u = clamp01((e - k * 0.14) / 0.42);
            if (u <= 0.0 || u >= 1.0) continue;
            double rr = r * (0.20 + k * 0.24) * easeOut(u);
            float a = (float) ((1.0 - u) * 0.92 * fade);
            drawGroundRing(b, cx, cy + 0.15, cz, rr, 1.35, 36, amber, a);
        }
        for (int i = 0; i < 10; ++i) {
            double u = clamp01((e - (0.12 + (i % 5) * 0.09)) / 0.48);
            if (u <= 0.0 || u >= 1.0) continue;
            double ang = (2.0 * Math.PI * i / 10.0);
            double px = cx + Math.cos(ang) * r * 0.78, pz = cz + Math.sin(ang) * r * 0.78;
            float a = (float) (Math.sin(u * Math.PI) * 0.85 * fade);
            drawBeamPillar(b, px, cy, pz, cy + 12.0 * easeOut(u), 0.75, 0.25, gold, amber, a);
        }
        tes.draw();
    }

    // 8) VENOM: 8 Creeping Bioluminescent Root Tendrils climbing the rim & shooting overhead silk-web strands!
    private static void erectVenom(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double fade) {
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] tox = { 0.42f, 1.0f, 0.36f };
        float[] vio = { 0.72f, 0.32f, 0.96f };
        int n = 8;
        double gProg = easeOut(clamp01(e / 0.48));
        double upProg = easeOut(clamp01((e - 0.32) / 0.36));
        double webProg = easeOut(clamp01((e - 0.52) / 0.38));
        float env = (float) ((1.0 - smooth(0.84, 1.0, e)) * 0.92 * fade);
        if (env <= 0.01f) { tes.draw(); return; }
        double[][] rimTop = new double[n][3];
        for (int i = 0; i < n; ++i) {
            double ang = (2.0 * Math.PI * i / n) + 0.2;
            double gx = cx + Math.cos(ang) * r * 0.82 * gProg;
            double gz = cz + Math.sin(ang) * r * 0.82 * gProg;
            // Ground creeping tendril line
            drawThickLine(b, cx, cy + 0.16, cz, gx, cy + 0.16, gz, 0.24, tox, env * 0.85f);
            // Climbing perimeter vine
            double rx = cx + Math.cos(ang) * r * 0.82, rz = cz + Math.sin(ang) * r * 0.82;
            double ty = cy + upProg * 11.5;
            if (upProg > 0.02) {
                drawBeamPillar(b, rx, cy, rz, ty, 0.32, 0.12, tox, vio, env);
            }
            rimTop[i] = new double[] { rx, cy + 11.5, rz };
        }
        // Overhead luminous web threads shooting across the canopy!
        if (webProg > 0.02) {
            for (int i = 0; i < n; ++i) {
                int j = (i + 3) % n;
                double x1 = rimTop[i][0] + (rimTop[j][0] - rimTop[i][0]) * webProg;
                double z1 = rimTop[i][2] + (rimTop[j][2] - rimTop[i][2]) * webProg;
                drawThickLine(b, rimTop[i][0], rimTop[i][1], rimTop[i][2], x1, rimTop[i][1] + 1.2 * Math.sin(webProg * Math.PI), z1, 0.14, tox, env);
            }
        }
        tes.draw();
    }

    // 9) BLOODMOON: Sweeping Linear Ink-Shadow Wave + Snapping Overhead Crimson-Silver Eclipse Ring!
    private static void erectBloodmoon(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double r, double e, double fade) {
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] crim = { 0.98f, 0.22f, 0.34f };
        float[] silv = { 0.96f, 0.88f, 0.92f };
        // Linear mist-wall wave sweeping from -Z to +Z across the hunting clearing
        if (e < 0.68) {
            double wu = e / 0.68;
            double wz = cz - r + wu * (2.0 * r);
            double span = Math.sqrt(Math.max(0.0, r * r - (wz - cz) * (wz - cz)));
            float wa = (float) (Math.sin(wu * Math.PI) * 0.85 * fade);
            b.pos(cx - span, cy, wz).color(crim[0], crim[1], crim[2], wa).endVertex();
            b.pos(cx + span, cy, wz).color(crim[0], crim[1], crim[2], wa).endVertex();
            b.pos(cx + span, cy + 4.8, wz).color(silv[0], silv[1], silv[2], 0.0f).endVertex();
            b.pos(cx - span, cy + 4.8, wz).color(silv[0], silv[1], silv[2], 0.0f).endVertex();
        }
        // Colossal overhead crimson-silver Eclipse Ring locking shut!
        double eu = clamp01((e - 0.28) / 0.62);
        if (eu > 0.0 && eu < 1.0) {
            float ea = (float) (Math.sin(eu * Math.PI) * 0.92 * fade);
            double er = r * (1.05 - 0.45 * easeOut(eu));
            drawGroundRing(b, cx, cy + 12.5, cz, er, 0.85, 48, crim, ea);
            drawGroundRing(b, cx, cy + 12.6, cz, er * 0.96, 0.28, 48, silv, ea);
        }
        tes.draw();
    }

    // -------------------- CLEAN GEOMETRY HELPERS --------------------

    private static void drawGroundRing(BufferBuilder b, double cx, double y, double cz, double rad, double width, int segs, float[] col, float a) {
        if (rad < 0.2 || a <= 0.01f) return;
        double r0 = Math.max(0.05, rad - width * 0.5);
        double r1 = rad + width * 0.5;
        for (int i = 0; i < segs; ++i) {
            double a0 = 2.0 * Math.PI * i / segs, a1 = 2.0 * Math.PI * (i + 1) / segs;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            b.pos(cx + c0 * r0, y, cz + s0 * r0).color(col[0], col[1], col[2], 0.0f).endVertex();
            b.pos(cx + c1 * r0, y, cz + s1 * r0).color(col[0], col[1], col[2], 0.0f).endVertex();
            b.pos(cx + c1 * rad, y, cz + s1 * rad).color(col[0], col[1], col[2], a).endVertex();
            b.pos(cx + c0 * rad, y, cz + s0 * rad).color(col[0], col[1], col[2], a).endVertex();

            b.pos(cx + c0 * rad, y, cz + s0 * rad).color(col[0], col[1], col[2], a).endVertex();
            b.pos(cx + c1 * rad, y, cz + s1 * rad).color(col[0], col[1], col[2], a).endVertex();
            b.pos(cx + c1 * r1, y, cz + s1 * r1).color(col[0], col[1], col[2], 0.0f).endVertex();
            b.pos(cx + c0 * r1, y, cz + s0 * r1).color(col[0], col[1], col[2], 0.0f).endVertex();
        }
    }

    private static void drawGroundStarWave(BufferBuilder b, double cx, double y, double cz, double rad, int points, double amp, double width, float[] col, float a) {
        if (rad < 0.3 || a <= 0.01f) return;
        int segs = 60;
        for (int i = 0; i < segs; ++i) {
            double a0 = 2.0 * Math.PI * i / segs, a1 = 2.0 * Math.PI * (i + 1) / segs;
            double rr0 = rad * (1.0 + amp * Math.abs(Math.cos(a0 * points * 0.5)));
            double rr1 = rad * (1.0 + amp * Math.abs(Math.cos(a1 * points * 0.5)));
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            b.pos(cx + c0 * (rr0 - width), y, cz + s0 * (rr0 - width)).color(col[0], col[1], col[2], 0.0f).endVertex();
            b.pos(cx + c1 * (rr1 - width), y, cz + s1 * (rr1 - width)).color(col[0], col[1], col[2], 0.0f).endVertex();
            b.pos(cx + c1 * rr1, y, cz + s1 * rr1).color(col[0], col[1], col[2], a).endVertex();
            b.pos(cx + c0 * rr0, y, cz + s0 * rr0).color(col[0], col[1], col[2], a).endVertex();
        }
    }

    private static void drawBeamPillar(BufferBuilder b, double x, double y0, double z, double y1, double rBot, double rTop, float[] core, float[] edge, float a) {
        int segs = 10;
        for (int i = 0; i < segs; ++i) {
            double a0 = 2.0 * Math.PI * i / segs, a1 = 2.0 * Math.PI * (i + 1) / segs;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            b.pos(x + c0 * rBot, y0, z + s0 * rBot).color(core[0], core[1], core[2], a).endVertex();
            b.pos(x + c1 * rBot, y0, z + s1 * rBot).color(core[0], core[1], core[2], a).endVertex();
            b.pos(x + c1 * rTop, y1, z + s1 * rTop).color(edge[0], edge[1], edge[2], 0.0f).endVertex();
            b.pos(x + c0 * rTop, y1, z + s0 * rTop).color(edge[0], edge[1], edge[2], 0.0f).endVertex();
        }
    }

    private static void drawThickLine(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1, double hw, float[] col, float a) {
        double dx = x1 - x0, dz = z1 - z0;
        double l = Math.sqrt(dx * dx + dz * dz);
        double px = l > 1e-4 ? -dz / l * hw : hw;
        double pz = l > 1e-4 ? dx / l * hw : 0.0;
        b.pos(x0 - px, y0, z0 - pz).color(col[0], col[1], col[2], a).endVertex();
        b.pos(x1 - px, y1, z1 - pz).color(col[0], col[1], col[2], a).endVertex();
        b.pos(x1 + px, y1, z1 + pz).color(col[0], col[1], col[2], a).endVertex();
        b.pos(x0 + px, y0, z0 + pz).color(col[0], col[1], col[2], a).endVertex();
    }

    private static void drawSimpleSphere(BufferBuilder b, double cx, double cy, double cz, double r, int slices, int stacks, float rc, float gc, float bc, float a) {
        for (int s = 0; s < stacks; ++s) {
            double p0 = -Math.PI * 0.5 + Math.PI * s / stacks;
            double p1 = -Math.PI * 0.5 + Math.PI * (s + 1) / stacks;
            double y0 = cy + Math.sin(p0) * r, y1 = cy + Math.sin(p1) * r;
            double rr0 = Math.cos(p0) * r, rr1 = Math.cos(p1) * r;
            for (int i = 0; i < slices; ++i) {
                double th0 = 2.0 * Math.PI * i / slices, th1 = 2.0 * Math.PI * (i + 1) / slices;
                double c0 = Math.cos(th0), s0 = Math.sin(th0), c1 = Math.cos(th1), s1 = Math.sin(th1);
                b.pos(cx + c0 * rr0, y0, cz + s0 * rr0).color(rc, gc, bc, a).endVertex();
                b.pos(cx + c1 * rr0, y0, cz + s1 * rr0).color(rc, gc, bc, a).endVertex();
                b.pos(cx + c1 * rr1, y1, cz + s1 * rr1).color(rc, gc, bc, a).endVertex();
                b.pos(cx + c0 * rr1, y1, cz + s0 * rr1).color(rc, gc, bc, a).endVertex();
            }
        }
    }
}
