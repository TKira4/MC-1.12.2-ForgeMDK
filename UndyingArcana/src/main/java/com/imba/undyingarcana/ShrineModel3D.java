package com.imba.undyingarcana;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * V14 Craftsmanship & Atmospheric Depth 3D Domain Expansion Architecture Renderer:
 * - Uses 2048x2048 16-Material Photorealistic PBR Atlas (shrine_atlas.png), alpha-cutout tattered cobweb curtains
 *   (domain_web_drape.png), and soft volumetric ground mist / god-ray sprites (domain_mist.png).
 * - Multi-part sculpted architectural silhouettes across all 10 Realms (zero primitive cones/boxes/tubes!):
 *     0 SHRINE    : Carved Torii with kusabi wedges & shimenawa + curved-roof Toro lanterns + craggy cliffs + distant peaks
 *     1 FROZEN    : 3-type fallen weapon field (Gothic greatswords, curved Nodachi, frost halberds) + jagged glacier ridges
 *     2 VOID      : Machined notched brass armillary rings + floating ruined marble observatory arches & broken stairs
 *     3 CALDERA   : Multi-shard volcanic basalt crags + ruined blackened-iron arches + 6 heavy forged sky-anchor chains
 *     4 THUNDER   : 4-legged iron lattice truss Tesla towers + stacked ceramic insulators + brass coils + storm cage arcs
 *     5 CATHEDRAL : Bundled fluted marble piers + flying buttresses + double-ribbed Gothic vaults + volumetric god-rays
 *     6 GALE      : Multi-tier stepped mossy sky islands + hanging rock stalactites + gnarled bonsai pines + mist waterfalls
 *     7 BASTION   : 12-column stepped sandstone-basalt Giant's Causeway massifs + cyclopean stone gateways + distant mesas
 *     8 VENOM     : Segmented vertebral bone ribs + root buttresses + alpha-cutout tattered spiderweb drapes + spore pods
 *     9 BLOODMOON : 3-level branching gnarled deadwood trees + flared roots + gravestones/Celtic crosses/iron fences + wolf eyes
 * - Distant Horizon Mega-Silhouette Ring + Low-Altitude Drifting Volumetric Ground Mist for true colossal world scale!
 */
@SideOnly(Side.CLIENT)
public final class ShrineModel3D {
    private static final ResourceLocation SHRINE_ATLAS = new ResourceLocation("undyingarcana", "textures/fx/shrine_atlas.png");
    private static final ResourceLocation DOMAIN_MIST  = new ResourceLocation("undyingarcana", "textures/fx/domain_mist.png");
    private static final ResourceLocation DOMAIN_WEB   = new ResourceLocation("undyingarcana", "textures/fx/domain_web_drape.png");

    /** V10 Tripo 3D sculpted landmark model IDs mapped 1-to-1 with DomainCatalog realms 0..9. */
    public static final String[] HERO_ID = {
        "throne_sovereign", "frost_altar", "astral_orrery", "ashen_forge", "tempest_spire",
        "seraph_wings", "zephyr_gate", "atlas_monolith", "blighted_reliquary", "silver_eclipse"
    };
    public static final float[] HERO_HEIGHT = {
        12.4f, 12.0f, 11.6f, 10.6f, 13.2f, 11.8f, 11.2f, 11.4f, 12.6f, 11.8f
    };
    public static final float[] HERO_YAW = {
        -90.0f, -90.0f, -60.0f, -45.0f, 0.0f, -90.0f, -90.0f, -90.0f, -30.0f, -72.0f
    };

    // 4x4 2048x2048 PBR Material Atlas UVs (with 0.004 margin to guarantee zero cross-tile bleed under linear filtering!)
    private static double[] tileUV(int col, int row) {
        return new double[] { col * 0.25 + 0.004, row * 0.25 + 0.004, (col + 1) * 0.25 - 0.004, (row + 1) * 0.25 - 0.004 };
    }
    private static final double[] UV_ROOF      = tileUV(0, 0);
    private static final double[] UV_WOOD      = tileUV(1, 0);
    private static final double[] UV_STONE     = tileUV(2, 0);
    private static final double[] UV_FROST     = tileUV(3, 0);
    private static final double[] UV_MARBLE    = tileUV(0, 1);
    private static final double[] UV_BRASS     = tileUV(1, 1);
    private static final double[] UV_STEEL     = tileUV(2, 1);
    private static final double[] UV_IRON      = tileUV(3, 1);
    private static final double[] UV_BARK      = tileUV(0, 2);
    private static final double[] UV_MOSS      = tileUV(1, 2);
    private static final double[] UV_BONE      = tileUV(2, 2);
    private static final double[] UV_MASONRY   = tileUV(3, 2);
    private static final double[] UV_PINE      = tileUV(0, 3);
    private static final double[] UV_SLATE     = tileUV(1, 3);
    private static final double[] UV_SANDSTONE = tileUV(2, 3);
    private static final double[] UV_QUARTZ    = tileUV(3, 3);

    // Unified 60-30-10 Dark-Fantasy Cinema Palette per Realm (matching DomainClient & ArcaneSurfaceShaders!)
    private static final float[][] REALM_KEY = {
        {0.96f,0.88f,0.82f}, {0.88f,0.92f,0.98f}, {0.90f,0.92f,0.98f}, {0.96f,0.80f,0.62f}, {0.82f,0.88f,0.96f},
        {0.98f,0.90f,0.76f}, {0.94f,0.95f,0.90f}, {0.96f,0.86f,0.70f}, {0.82f,0.88f,0.84f}, {0.94f,0.82f,0.82f}
    };
    private static final float[][] REALM_RIM = {
        {0.82f,0.24f,0.22f}, {0.42f,0.68f,0.82f}, {0.48f,0.62f,0.86f}, {0.88f,0.36f,0.12f}, {0.46f,0.68f,0.86f},
        {0.82f,0.68f,0.42f}, {0.52f,0.74f,0.68f}, {0.78f,0.54f,0.28f}, {0.38f,0.68f,0.46f}, {0.74f,0.24f,0.30f}
    };
    private static final float[][] REALM_FOG = {
        {0.095f,0.068f,0.075f}, {0.085f,0.115f,0.155f}, {0.024f,0.030f,0.058f}, {0.125f,0.088f,0.075f}, {0.072f,0.085f,0.120f},
        {0.300f,0.270f,0.240f}, {0.240f,0.320f,0.360f}, {0.165f,0.140f,0.120f}, {0.055f,0.075f,0.082f}, {0.085f,0.048f,0.060f}
    };

    private ShrineModel3D() {
    }

    private static double easeOutCubic(double u) {
        double inv = 1.0 - Math.max(0.0, Math.min(1.0, u));
        return 1.0 - inv * inv * inv;
    }

    private static double stage(double openK, double start, double end) {
        return easeOutCubic((openK - start) / Math.max(1.0E-4, end - start));
    }

    public static void render(Minecraft mc, Tessellator tes, BufferBuilder b, int theme,
            double cx, double cy, double cz, double r, double t, double openK, double fade,
            float[] cr, float[] mn, Vec3d cam) {
        if (fade <= 0.02 || openK <= 0.01) {
            return;
        }
        float a = (float) fade;
        int realm = Math.max(0, Math.min(DomainCatalog.COUNT - 1, theme));

        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(SHRINE_ATLAS);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager.disableLighting();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);

        // 1) Distant Horizon Mega-Silhouette Ring (gives every Domain massive endless-world depth!)
        renderDistantHorizon3D(tes, b, realm, cx, cy, cz, r, openK, a);
        // 2) Real 3D Physical Ground Relief Outcrops fusing seamlessly with the 10-step POM floor
        renderFloorRelief3D(tes, b, realm, cx, cy, cz, r, t, openK, a);
        // 3) Realm-Unique Multi-Part Sculpted Arena Architecture
        switch (realm) {
            case DomainCatalog.SHRINE:    renderShrine(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
            case DomainCatalog.FROZEN:    renderFrozen(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
            case DomainCatalog.VOID:      renderVoid(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
            case DomainCatalog.CALDERA:   renderCaldera(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
            case DomainCatalog.THUNDER:   renderThunder(mc, tes, b, cx, cy, cz, r, t, openK, a, cam); break;
            case DomainCatalog.CATHEDRAL: renderCathedral(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
            case DomainCatalog.GALE:      renderGale(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
            case DomainCatalog.BASTION:   renderBastion(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
            case DomainCatalog.VENOM:     renderVenom(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
            default:                      renderBloodmoon(mc, tes, b, cx, cy, cz, r, t, openK, a); break;
        }
        // 4) Low-Altitude Drifting Volumetric Ground Mist + Realm-Specific Atmospheric Shafts (God-Rays / Waterfalls)
        renderVolumetricAtmosphere(mc, tes, b, realm, cx, cy, cz, r, t, openK, a, cam);

        ArcaneSurfaceShaders.end();
        GlStateManager.depthMask(false);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableTexture2D();
    }

    private static boolean drawHeroCenterpiece(Minecraft mc, boolean shMon, int realm,
            double x, double y, double z, float heightScale, float yawDeg,
            float specPow, float specStr, float tr, float tg, float tb, float a) {
        ArcaneObjModel hero = ArcaneObjModel.get(HERO_ID[realm]);
        if (hero == null || !hero.isValid()) return false;
        if (shMon) ArcaneSurfaceShaders.setMonumentMaterial(true, specPow, specStr);
        GlStateManager.enableTexture2D();
        hero.render(mc, x, y, z, heightScale, yawDeg, tr, tg, tb, a);
        mc.getTextureManager().bindTexture(SHRINE_ATLAS);
        return true;
    }

    // ==================== 1. DISTANT HORIZON MEGA-SILHOUETTE RING (COLOSSAL WORLD SCALE!) ====================

    private static void renderDistantHorizon3D(Tessellator tes, BufferBuilder b, int realm,
            double cx, double cy, double cz, double r, double openK, float a) {
        double hk = stage(openK, 0.10, 0.72);
        if (hk <= 0.02) return;
        float[] fog = REALM_FOG[realm];
        float[] silCol = { fog[0] * 1.15f + 0.08f, fog[1] * 1.15f + 0.08f, fog[2] * 1.15f + 0.09f };
        // Higher fogDens (0.026) softens distant horizons naturally into atmospheric perspective!
        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[realm], REALM_RIM[realm], fog, 16.0f, 0.14f, 0.026f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            Random rng = new Random(8800L + realm * 419L);
            int count = (realm == DomainCatalog.BLOODMOON) ? 24 : 16;
            for (int i = 0; i < count; ++i) {
                double ang = (2.0 * Math.PI * i / count) + (rng.nextDouble() - 0.5) * 0.22;
                double dist = r * (1.42 + rng.nextDouble() * 0.42);
                double sx = cx + Math.cos(ang) * dist;
                double sz = cz + Math.sin(ang) * dist;
                double h = (12.0 + rng.nextDouble() * 14.0) * hk;
                double w = 2.6 + rng.nextDouble() * 3.4;
                if (realm == DomainCatalog.CATHEDRAL) {
                    // Distant towering Gothic cathedral spires & ruined bell towers
                    texTaperPillar(b, sx, cy - 2.0, sz, w * 0.65, w * 0.48, h * 0.62, 8, UV_MASONRY, silCol, a);
                    sculptedQuartzPrism(b, sx, cy - 2.0 + h * 0.60, sz, 0, 1, 0, w * 0.52, h * 0.18, h * 0.26, 6, UV_MASONRY, silCol, a);
                } else if (realm == DomainCatalog.GALE) {
                    // Distant floating sky-mesa islands suspended in far clouds
                    double fy = cy + 3.0 + rng.nextDouble() * 14.0;
                    texBeveledPlinth(b, sx, fy, sz, w * 1.4, w * 1.1, 1.4, UV_MOSS, silCol, a);
                    texTaperPillar(b, sx, fy - h * 0.35, sz, 0.4, w * 1.25, h * 0.36, 7, UV_STONE, silCol, a);
                } else if (realm == DomainCatalog.BASTION) {
                    // Distant colossal flat-topped canyon mesas & ruined aqueduct pillars
                    texTaperPillar(b, sx, cy - 2.0, sz, w * 1.25, w * 1.05, h * 0.85, 6, UV_SANDSTONE, silCol, a);
                } else if (realm == DomainCatalog.BLOODMOON) {
                    // Dense distant haunting deadwood treeline silhouettes behind the marsh
                    curvedHornOrFangTex(b, sx, cy - 1.5, sz, (rng.nextDouble() - 0.5) * 0.3, 1, (rng.nextDouble() - 0.5) * 0.3,
                            (rng.nextDouble() - 0.5) * 0.4, 1, (rng.nextDouble() - 0.5) * 0.4, h * 0.78, 0.75, 0.12, 5, 6, UV_BARK, silCol, a);
                } else if (realm == DomainCatalog.VOID) {
                    // Distant towering fractured obsidian celestial monoliths drifting in deep space
                    double fy = cy - 4.0 + rng.nextDouble() * 12.0;
                    sculptedDiamondShard(b, sx, fy + h * 0.45, sz, (rng.nextDouble() - 0.5) * 0.3, 1, (rng.nextDouble() - 0.5) * 0.3, w * 0.55, h * 0.85, UV_QUARTZ, silCol, a);
                } else {
                    // Broad jagged multi-ridge mountain massifs / glacial ridges / volcanic caldera walls (NO sharp pyramids!)
                    double[] uv = (realm == DomainCatalog.FROZEN) ? UV_FROST : (realm == DomainCatalog.THUNDER ? UV_SLATE : UV_STONE);
                    double mH = h * (0.58 + rng.nextDouble() * 0.28);
                    double mW = w * 1.45;
                    double tx = -Math.sin(ang), tz = Math.cos(ang);
                    // Broad stepped flat-ridge main massif + 2 asymmetric offset rocky shoulders
                    texTaperPillar(b, sx, cy - 2.5, sz, mW * 1.15, mW * 0.42, mH * 0.82, 7, uv, silCol, a);
                    sculptedQuartzPrism(b, sx + tx * mW * 0.35, cy - 2.5, sz + tz * mW * 0.35, tx * 0.14, 1.0, tz * 0.14,
                            mW * 0.72, mH * 0.72, mH * 0.28, 6, uv, silCol, a);
                    texTaperPillar(b, sx - tx * mW * 0.68, cy - 2.5, sz - tz * mW * 0.68, mW * 0.92, mW * 0.36, mH * 0.56, 6, uv, silCol, a);
                }
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }
    }

    // ==================== 2. REAL 3D PHYSICAL GROUND RELIEF OUTCROPS ====================

    private static void renderFloorRelief3D(Tessellator tes, BufferBuilder b, int realm,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        double rk = stage(openK, 0.04, 0.56);
        if (rk <= 0.02) return;
        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[realm], REALM_RIM[realm], REALM_FOG[realm],
                realm == DomainCatalog.FROZEN ? 64.0f : 38.0f, realm == DomainCatalog.FROZEN ? 0.72f : 0.42f, 0.015f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            Random rng = new Random(12000L + realm * 577L);
            if (realm == DomainCatalog.SHRINE) {
                float[] st = { 0.42f, 0.38f, 0.40f };
                for (int i = 0; i < 16; ++i) {
                    double ang = (2.0 * Math.PI * i / 16.0) + 0.12, dist = r * (0.48 + (i % 2) * 0.22);
                    double h = (0.16 + rng.nextDouble() * 0.20) * rk;
                    texBeveledPlinth(b, cx + Math.cos(ang) * dist, cy - 0.04, cz + Math.sin(ang) * dist,
                            0.85 + rng.nextDouble() * 0.45, 0.55 + rng.nextDouble() * 0.32, h, UV_MASONRY, st, a);
                }
            } else if (realm == DomainCatalog.FROZEN) {
                float[] ice = { 0.72f, 0.84f, 0.94f };
                for (int i = 0; i < 20; ++i) {
                    double ang = rng.nextDouble() * Math.PI * 2.0, dist = r * (0.30 + rng.nextDouble() * 0.52);
                    double h = (0.35 + rng.nextDouble() * 0.78) * rk;
                    sculptedQuartzPrism(b, cx + Math.cos(ang) * dist, cy - 0.10, cz + Math.sin(ang) * dist,
                            (rng.nextDouble() - 0.5) * 0.8, 1.0, (rng.nextDouble() - 0.5) * 0.8,
                            0.34 + rng.nextDouble() * 0.44, h * 0.62, h * 0.38, 6, UV_FROST, ice, a);
                }
            } else if (realm == DomainCatalog.VOID) {
                float[] sh = { 0.65f, 0.70f, 0.84f };
                for (int i = 0; i < 14; ++i) {
                    double ang = rng.nextDouble() * Math.PI * 2.0, dist = r * (0.34 + rng.nextDouble() * 0.48);
                    double sy = cy + (0.14 + rng.nextDouble() * 0.30) * rk + Math.sin(t * 0.06 + i) * 0.08;
                    sculptedDiamondShard(b, cx + Math.cos(ang) * dist, sy, cz + Math.sin(ang) * dist,
                            rng.nextDouble() - 0.5, 0.35, rng.nextDouble() - 0.5, 0.40 + rng.nextDouble() * 0.40, 0.45 + rng.nextDouble() * 0.50, UV_QUARTZ, sh, a);
                }
            } else if (realm == DomainCatalog.CALDERA || realm == DomainCatalog.BASTION) {
                float[] cA = realm == DomainCatalog.CALDERA ? new float[] { 0.34f, 0.30f, 0.30f } : new float[] { 0.56f, 0.50f, 0.44f };
                float[] cB = realm == DomainCatalog.CALDERA ? new float[] { 0.24f, 0.22f, 0.23f } : new float[] { 0.44f, 0.39f, 0.35f };
                double[] uv = realm == DomainCatalog.CALDERA ? UV_STONE : UV_SANDSTONE;
                int n = realm == DomainCatalog.CALDERA ? 26 : 24;
                for (int i = 0; i < n; ++i) {
                    double ang = (2.0 * Math.PI * i / n) + (rng.nextDouble() - 0.5) * 0.24;
                    double dist = r * (0.35 + rng.nextDouble() * 0.46);
                    double sx = cx + Math.cos(ang) * dist, sz = cz + Math.sin(ang) * dist;
                    double rad = 0.68 + rng.nextDouble() * 0.48, h = (0.18 + rng.nextDouble() * 0.65) * rk;
                    drawFlatHexColumn(b, sx, cy - 0.08, sz, rad, h, uv, i % 2 == 0 ? cA : cB, a);
                }
            } else if (realm == DomainCatalog.THUNDER) {
                float[] sl = { 0.46f, 0.50f, 0.58f };
                for (int i = 0; i < 16; ++i) {
                    double ang = (2.0 * Math.PI * i / 16.0), dist = r * (0.50 + (i % 2) * 0.22);
                    double h = (0.15 + rng.nextDouble() * 0.20) * rk;
                    texBeveledPlinth(b, cx + Math.cos(ang) * dist, cy - 0.04, cz + Math.sin(ang) * dist, 0.92, 0.70, h, UV_SLATE, sl, a);
                }
            } else if (realm == DomainCatalog.CATHEDRAL) {
                float[] mb = { 0.84f, 0.82f, 0.78f }, gd = { 0.84f, 0.74f, 0.48f };
                double aisleX = Math.max(6.2, r * 0.44);
                for (int side = -1; side <= 1; side += 2) {
                    texBeveledPlinth(b, cx + side * aisleX, cy - 0.04, cz, 1.38, r * 0.56, 0.24 * rk, UV_MARBLE, mb, a);
                    texBeveledPlinth(b, cx + side * (aisleX - 1.40), cy - 0.04, cz, 0.14, r * 0.56, 0.28 * rk, UV_BRASS, gd, a);
                }
            } else if (realm == DomainCatalog.GALE) {
                float[] ms = { 0.80f, 0.85f, 0.78f }, st = { 0.70f, 0.72f, 0.70f };
                for (int i = 0; i < 10; ++i) {
                    double ang = (2.0 * Math.PI * i / 10.0) + 0.18, dist = r * (0.48 + (i % 2) * 0.16);
                    double sx = cx + Math.cos(ang) * dist, sz = cz + Math.sin(ang) * dist;
                    double sy = cy + (0.16 + (i % 3) * 0.12) * rk + Math.sin(t * 0.06 + i) * 0.06;
                    drawFlatHexColumn(b, sx, sy, sz, 1.08, 0.24, UV_MOSS, ms, a);
                    drawFlatHexColumn(b, sx + 0.48, sy - 0.08, sz + 0.30, 0.66, 0.22, UV_MOSS, ms, a);
                    sculptedQuartzPrism(b, sx, sy + 0.04, sz, 0.08, -1.0, -0.06, 0.82, 0.48, 0.42, 6, UV_STONE, st, a);
                }
            } else if (realm == DomainCatalog.VENOM) {
                float[] ms = { 0.62f, 0.68f, 0.58f }, bk = { 0.58f, 0.54f, 0.56f };
                for (int i = 0; i < 18; ++i) {
                    double ang = rng.nextDouble() * Math.PI * 2.0, dist = r * (0.34 + rng.nextDouble() * 0.48);
                    double h = (0.24 + rng.nextDouble() * 0.52) * rk;
                    sculptedQuartzPrism(b, cx + Math.cos(ang) * dist, cy - 0.08, cz + Math.sin(ang) * dist,
                            (rng.nextDouble() - 0.5) * 0.45, 1.0, (rng.nextDouble() - 0.5) * 0.45,
                            0.55 + rng.nextDouble() * 0.42, h * 0.68, h * 0.32, 6, i % 3 == 0 ? UV_BARK : UV_MOSS, i % 3 == 0 ? bk : ms, a);
                }
            } else {
                float[] st = { 0.52f, 0.46f, 0.48f };
                for (int i = 0; i < 16; ++i) {
                    double ang = rng.nextDouble() * Math.PI * 2.0, dist = r * (0.36 + rng.nextDouble() * 0.44);
                    double h = (0.22 + rng.nextDouble() * 0.48) * rk;
                    sculptedQuartzPrism(b, cx + Math.cos(ang) * dist, cy - 0.08, cz + Math.sin(ang) * dist,
                            (rng.nextDouble() - 0.5) * 0.4, 1.0, (rng.nextDouble() - 0.5) * 0.4,
                            0.46 + rng.nextDouble() * 0.38, h * 0.65, h * 0.35, 6, UV_SLATE, st, a);
                }
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }
    }

    // ==================== REALM 0: IMPERIAL BLOOD-WATER COURTYARD (CARVED TORII + CURVED-ROOF TORO + HORIZON THRONE) ====================

    private static void renderShrine(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        double rise = easeOutCubic(openK);
        float[] wood   = { 0.90f, 0.82f, 0.80f }; // UV_WOOD already carries authentic weathered vermilion cedar!
        float[] capCol = { 0.86f, 0.84f, 0.88f }; // UV_ROOF dark Kawara tiles
        float[] stone  = { 0.82f, 0.80f, 0.82f }; // UV_MASONRY
        float[] cragC  = { 0.56f, 0.52f, 0.56f }; // UV_STONE
        float[] bone   = { 0.88f, 0.84f, 0.78f }; // UV_BONE
        float[] brass  = { 0.90f, 0.82f, 0.62f }; // UV_BRASS

        double toriiDist = Math.max(8.0, r * 0.56);
        double gateW = stage(openK, 0.04, 0.58), gateE = stage(openK, 0.12, 0.66), backK = stage(openK, 0.28, 0.94);

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[0], REALM_RIM[0], REALM_FOG[0], 42.0f, 0.50f, 0.014f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            if (gateW > 0.02) drawCraftedToriiGate(b, cx - toriiDist, cy - (1.0 - gateW) * 8.5, cz - r * 0.08, Math.PI * 0.5, 1.18, wood, capCol, stone, brass, bone, a);
            if (gateE > 0.02) drawCraftedToriiGate(b, cx + toriiDist, cy - (1.0 - gateE) * 8.5, cz - r * 0.08, -Math.PI * 0.5, 1.18, wood, capCol, stone, brass, bone, a);

            double[][] lants = {
                { -r * 0.42,  r * 0.30, 1.02 }, {  r * 0.42,  r * 0.30, 1.02 },
                { -r * 0.48, -r * 0.16, 1.08 }, {  r * 0.48, -r * 0.16, 1.08 },
                { -r * 0.36, -r * 0.56, 1.14 }, {  r * 0.36, -r * 0.56, 1.14 }
            };
            for (int i = 0; i < lants.length; ++i) {
                double lk = stage(openK, 0.06 + i * 0.06, 0.42 + i * 0.06);
                if (lk > 0.02) drawCraftedToroLantern(b, cx + lants[i][0], cy - (1.0 - lk) * 3.4, cz + lants[i][1], lants[i][2], stone, capCol, a);
            }
            // Clustered jagged basalt crag massifs instead of single cones!
            double[][] crags = { { -2.62, 0.86, 6.8 }, { -1.96, 0.88, 8.4 }, { -1.16, 0.88, 7.8 }, { -0.46, 0.86, 6.2 }, { 0.52, 0.88, 5.2 }, { 2.58, 0.88, 5.6 } };
            for (int i = 0; i < crags.length; ++i) {
                double ck = stage(openK, 0.14 + i * 0.05, 0.62 + i * 0.05);
                if (ck <= 0.02) continue;
                double ca = Math.cos(crags[i][0]), sa = Math.sin(crags[i][0]), d = r * crags[i][1];
                drawVolcanicCragSpire(b, cx + ca * d, cy - 0.4, cz + sa * d, crags[i][0], crags[i][2] * ck, 0.88, 1001L + i * 73L, UV_STONE, cragC, a);
            }
            // Sculpted weathered vertebral ossuary rib arches flanking the rear rim
            double[] ribAngs = { -2.42, -2.14, -1.86, -1.28, -1.00, -0.72 };
            for (int i = 0; i < ribAngs.length; ++i) {
                double rk = stage(openK, 0.16 + i * 0.05, 0.68 + i * 0.04);
                if (rk <= 0.02) continue;
                double ang = ribAngs[i], ca = Math.cos(ang), sa = Math.sin(ang), dist = r * 0.79;
                drawSegmentedBoneRib(b, cx + ca * dist, cy - 0.1, cz + sa * dist, ang, (5.2 + (i % 3) * 1.4) * rk, 0.34, bone, a);
            }
            tes.draw();

            if (backK > 0.02) {
                double farZ = cz - Math.max(11.5, r * 0.78);
                drawHeroCenterpiece(mc, shMon, DomainCatalog.SHRINE, cx, cy - (1.0 - backK) * 10.5, farZ, HERO_HEIGHT[0] * 0.92f, HERO_YAW[0], 46.0f, 0.50f, 0.96f, 0.92f, 0.92f, a);
            }
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }

        // Restrained warm firebox embers inside the 6 Toro stone lanterns
        float pulse = 0.88f + 0.12f * (float) Math.sin(t * 0.18);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float[] fOut = { 0.92f * pulse, 0.24f * pulse, 0.14f * pulse }, fIn = { 1.0f, 0.88f, 0.72f };
        double[][] lants = { { -r*0.42, r*0.30, 1.02 }, { r*0.42, r*0.30, 1.02 }, { -r*0.48, -r*0.16, 1.08 }, { r*0.48, -r*0.16, 1.08 }, { -r*0.36, -r*0.56, 1.14 }, { r*0.36, -r*0.56, 1.14 } };
        for (int i = 0; i < lants.length; ++i) {
            double lk = stage(openK, 0.06 + i * 0.06, 0.42 + i * 0.06);
            if (lk < 0.7) continue;
            double lx = cx + lants[i][0], lz = cz + lants[i][1], sc = lants[i][2], ly = cy - (1.0 - lk) * 3.4;
            taperPillarFlat(b, lx, ly + 1.96 * sc, lz, 0.20, 0.04, 0.42, 8, fOut, a * 0.75f * (float) rise);
            taperPillarFlat(b, lx, ly + 2.02 * sc, lz, 0.09, 0.02, 0.26, 6, fIn, a * 0.90f * (float) rise);
        }
        tes.draw();
        GlStateManager.depthMask(true);
    }

    // ==================== REALM 1: INFINITE FROZEN BLADE FIELD (3 WEAPON SILHOUETTES + STEPPED GLACIER MASSIFS!) ====================

    private static void renderFrozen(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        float[] frost = { 0.82f, 0.90f, 0.96f }, frostDark = { 0.56f, 0.68f, 0.80f };
        float[] steel = { 0.92f, 0.94f, 0.98f }, dSteel = { 0.68f, 0.74f, 0.82f };
        float[] iron  = { 0.58f, 0.62f, 0.70f }, grip = { 0.42f, 0.36f, 0.36f }, brass = { 0.82f, 0.76f, 0.58f };

        double[][] cliffs = {
            { -2.65, 0.85, 14.2, 0.22, 1.28 }, { -2.02, 0.88, 10.8, 0.18, 0.98 },
            { -1.42, 0.84, 13.6, 0.20, 1.22 }, { -0.78, 0.87, 11.4, 0.24, 1.08 },
            {  0.12, 0.88,  8.8, 0.18, 0.90 }, {  0.96, 0.86, 10.6, 0.20, 1.00 },
            {  1.88, 0.87,  9.6, 0.22, 0.94 }, {  2.62, 0.85, 11.2, 0.26, 1.05 }
        };

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[1], REALM_RIM[1], REALM_FOG[1], 68.0f, 0.78f, 0.016f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            for (int i = 0; i < cliffs.length; ++i) {
                double ck = stage(openK, 0.02 + i * 0.05, 0.52 + i * 0.04);
                if (ck <= 0.02) continue;
                double sx = cx + Math.cos(cliffs[i][0]) * r * cliffs[i][1], sz = cz + Math.sin(cliffs[i][0]) * r * cliffs[i][1];
                sculptedAsymmetricCrystalCliff(b, sx, cy - 0.2, sz, cliffs[i][0], cliffs[i][2] * ck, cliffs[i][3], cliffs[i][4], i * 97L + 11L, UV_FROST, frost, frostDark, a);
            }
            // 44 Sky-dropping varied fallen weapons: Winged Gothic Greatswords, Curved Nodachi Katanas, & Bearded Halberds!
            Random rng = new Random(4049L);
            double[] clusterAngs = { -2.55, -1.85, -1.25, -0.55, 0.35, 1.15, 2.05, 2.82 };
            for (int i = 0; i < 44; ++i) {
                double baseA = clusterAngs[i % clusterAngs.length] + (rng.nextDouble() - 0.5) * 0.68;
                double dist = r * (0.24 + rng.nextDouble() * 0.54);
                double gx = cx + Math.cos(baseA) * dist, gz = cz + Math.sin(baseA) * dist;
                int kind = i % 5; // 0,1: Gothic Greatsword | 2,3: Curved Nodachi | 4: Bearded Frost Halberd
                double fullLen = (kind == 0 ? 6.2 + rng.nextDouble() * 2.0 : (kind == 4 ? 5.8 + rng.nextDouble() * 1.6 : 3.6 + rng.nextDouble() * 1.4));
                double w = (kind == 0 ? 0.34 : (kind == 1 ? 0.24 : 0.16));
                double tiltA = rng.nextDouble() * Math.PI * 2.0, tiltMag = 0.08 + rng.nextDouble() * 0.46;
                Vec3d down = new Vec3d(Math.cos(tiltA) * Math.sin(tiltMag), -Math.cos(tiltMag), Math.sin(tiltA) * Math.sin(tiltMag)).normalize();
                double yaw = rng.nextDouble() * Math.PI * 2.0;
                Vec3d rawT = new Vec3d(Math.cos(yaw), 0, Math.sin(yaw));
                Vec3d tang = rawT.subtract(down.scale(rawT.dotProduct(down))).normalize();
                double wd = (i % 11) * 0.055;
                double dropK = stage(openK, 0.04 + wd, 0.34 + wd);
                if (dropK <= 0.01) continue;
                double skyDrop = (1.0 - dropK) * 16.5;
                Vec3d hilt = new Vec3d(gx - down.x * skyDrop, cy + fullLen * 0.68 - down.y * skyDrop, gz - down.z * skyDrop);
                if (kind <= 1) {
                    drawHighPolyGothicBlade(b, hilt, down, tang, fullLen, w, w * 0.28, UV_STEEL, kind == 0 ? steel : dSteel, a);
                    drawCraftedGothicHilt(b, hilt, down, tang, w, iron, grip, brass, a);
                } else if (kind <= 3) {
                    drawCurvedNodachi(b, hilt, down, tang, fullLen, w * 0.82, steel, iron, grip, a);
                } else {
                    drawFrostHalberd(b, hilt, down, tang, fullLen, iron, steel, brass, a);
                }
            }
            // 26 Hovering Spirit Blades high in twin sky ribbons
            double hoverK = stage(openK, 0.32, 0.92);
            if (hoverK > 0.02) {
                Random hrng = new Random(8821L);
                for (int i = 0; i < 26; ++i) {
                    double ang = hrng.nextDouble() * Math.PI * 2.0 + t * (0.0035 + hrng.nextDouble() * 0.005) * (i % 3 == 0 ? -1.0 : 1.0);
                    double radR = r * (0.42 + hrng.nextDouble() * 0.44);
                    double ry = 5.4 + (Math.sin(ang + 0.6) * 0.5 + 0.5) * 6.4 + (hrng.nextDouble() - 0.5) * 2.8;
                    Vec3d hHilt = new Vec3d(cx + Math.cos(ang) * radR, cy + ry + (1.0 - hoverK) * 11.0 + Math.sin(t * 0.07 + i) * 0.45, cz + Math.sin(ang) * radR);
                    Vec3d hDown = new Vec3d(-Math.cos(ang) * 0.35, -0.92, -Math.sin(ang) * 0.35).normalize();
                    Vec3d hTang = new Vec3d(-Math.sin(ang), 0, Math.cos(ang)).normalize();
                    double hLen = 2.6 + hrng.nextDouble() * 1.9, hW = 0.16 + hrng.nextDouble() * 0.10;
                    drawHighPolyGothicBlade(b, hHilt, hDown, hTang, hLen, hW, hW * 0.28, UV_STEEL, steel, a * (float) hoverK);
                    drawCraftedGothicHilt(b, hHilt, hDown, hTang, hW, iron, grip, brass, a * (float) hoverK);
                }
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }
    }

    // ==================== REALM 2: SHATTERED ZERO-GRAVITY CELESTIAL OBSERVATORY (MACHINED BRASS ARMILLARY + FLOATING RUINED ARCHES) ====================

    private static void renderVoid(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        double rise = easeOutCubic(openK), skyDrop = stage(openK, 0.14, 0.88);
        float[] brass = { 0.88f, 0.82f, 0.68f }, silver = { 0.78f, 0.82f, 0.88f }, quartz = { 0.76f, 0.80f, 0.92f }, ruin = { 0.64f, 0.66f, 0.72f };

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[2], REALM_RIM[2], REALM_FOG[2], 74.0f, 0.80f, 0.014f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            // 1) Machined Beveled Flat-Band Brass & Silver Armillary Sphere with degree-tick studs (ZERO bare wire hoops!)
            double oY = cy + 9.4 + (1.0 - skyDrop) * 12.0 + Math.sin(t * 0.045) * 0.35;
            double oZ = cz - r * 0.18;
            double r1K = stage(openK, 0.08, 0.62), r2K = stage(openK, 0.18, 0.74), r3K = stage(openK, 0.28, 0.86);
            if (r1K > 0.02) drawMachinedArmillaryRing(b, cx, oY, oZ, r * 0.66 * r1K, 0.36, 0.14, 48, t * 0.008, 0.26 * r1K, UV_BRASS, brass, a);
            if (r2K > 0.02) drawMachinedArmillaryRing(b, cx, oY, oZ, r * 0.48 * r2K, 0.28, 0.12, 42, -t * 0.012, -0.48 * r2K, UV_STEEL, silver, a);
            if (r3K > 0.02) drawMachinedArmillaryRing(b, cx, oY, oZ, r * 0.32 * r3K, 0.24, 0.10, 36, t * 0.017, 0.68 * r3K, UV_BRASS, brass, a);
            if (skyDrop > 0.02) {
                drawMachinedArmillaryRing(b, cx, oY, oZ, r * 0.19 * skyDrop, 0.20, 0.09, 32, -t * 0.024, 1.15 * skyDrop, UV_BRASS, brass, a);
                sculptedDiamondShard(b, cx, oY, oZ, 0, 1, 0, 1.05 * skyDrop, 3.4 * skyDrop, UV_BRASS, brass, a);
                sculptedDiamondShard(b, cx, oY, oZ, 1, 0, 0, 0.82 * skyDrop, 2.4 * skyDrop, UV_QUARTZ, quartz, a);
            }
            // 2) 8 Shattered Floating Ruined Observatory Stone Arches & Broken Marble Staircases drifting in zero-gravity!
            for (int i = 0; i < 8; ++i) {
                double ak = stage(openK, 0.08 + i * 0.05, 0.56 + i * 0.05);
                if (ak <= 0.02) continue;
                double ang = (2.0 * Math.PI * i / 8.0) + 0.32 + t * 0.0016 * (i % 2 == 0 ? 1 : -1);
                double dist = r * (0.64 + (i % 2) * 0.14);
                double ax = cx + Math.cos(ang) * dist, az = cz + Math.sin(ang) * dist;
                double ay = cy + (2.6 + (i % 3) * 2.8) * ak + Math.sin(t * 0.04 + i * 1.4) * 0.45;
                drawRuinedObservatoryArch(b, ax, ay, az, ang + Math.PI * 0.5, 0.85 + (i % 3) * 0.22, ruin, brass, a);
            }
            // 3) 14 Faceted Smoky Quartz Crystal Shards
            Random rng = new Random(7193L);
            for (int i = 0; i < 14; ++i) {
                double sk = stage(openK, 0.05 + (i % 6) * 0.07, 0.55 + (i % 6) * 0.06);
                double ang = rng.nextDouble() * Math.PI * 2.0 + t * 0.002 * (i % 2 == 0 ? 1 : -1);
                double dist = r * (0.52 + rng.nextDouble() * 0.38);
                double sy = cy + (2.4 + rng.nextDouble() * 9.5) * sk;
                double dx = rng.nextDouble() - 0.5, dy = 0.7 + rng.nextDouble() * 0.8, dz = rng.nextDouble() - 0.5, sc = 0.40 + rng.nextDouble() * 0.55;
                if (sk > 0.02) sculptedDiamondShard(b, cx + Math.cos(ang) * dist, sy, cz + Math.sin(ang) * dist, dx, dy, dz, sc * 0.85, sc * 2.8, UV_QUARTZ, quartz, a);
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }

        // Restrained thin silver-indigo orbital light ribbons
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int rb = 0; rb < 5; ++rb) {
            float[] c0 = (rb % 2 == 0) ? new float[] { 0.48f, 0.72f, 0.94f } : new float[] { 0.78f, 0.68f, 0.48f };
            drawCosmicRibbon3D(b, cx, cy + (3.6 + rb * 1.7) * rise, cz, r * (0.44 + (rb % 3) * 0.18),
                    (rb % 2 == 0 ? 1 : -1) * (0.20 + (rb % 3) * 0.12), t * (rb % 2 == 0 ? 0.014 : -0.011) + rb * 1.1,
                    0.22, 42, c0, new float[] { 0.92f, 0.94f, 0.98f }, a * 0.52f);
        }
        tes.draw();
        GlStateManager.depthMask(true);
    }

    // ==================== REALM 3: SMOULDERING VOLCANIC RUIN PIT (CRAGGY SPIRES + RUINED IRON ARCHES + 6 HEAVY CHAINS!) ====================

    private static void renderCaldera(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        float[] basalt = { 0.36f, 0.32f, 0.32f }, iron = { 0.28f, 0.26f, 0.28f }, magma = { 0.96f, 0.36f, 0.06f }, hot = { 1.0f, 0.84f, 0.44f };
        double[][] spires = {
            { -2.85, 0.88, 12.0, 1.12 }, { -2.28, 0.84, 15.6, 1.32 }, { -1.68, 0.90, 10.6, 0.98 },
            { -1.05, 0.84, 14.4, 1.24 }, { -0.42, 0.88, 11.4, 1.04 }, {  0.22, 0.84, 15.2, 1.30 },
            {  0.90, 0.90,  9.8, 0.94 }, {  1.54, 0.88, 13.4, 1.18 }, {  2.18, 0.86, 12.2, 1.08 }, { 2.82, 0.88, 10.8, 0.98 }
        };

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[3], REALM_RIM[3], REALM_FOG[3], 34.0f, 0.36f, 0.015f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            // 1) 10 Jagged Multi-Shard Fractured Volcanic Basalt Crag Spires (ZERO smooth cones!)
            for (int i = 0; i < spires.length; ++i) {
                double fk = stage(openK, 0.02 + (i % 5) * 0.07, 0.46 + (i % 5) * 0.07);
                if (fk <= 0.02) continue;
                double ca = Math.cos(spires[i][0]), sa = Math.sin(spires[i][0]), rr = r * spires[i][1];
                drawVolcanicCragSpire(b, cx + ca * rr, cy - 0.4, cz + sa * rr, spires[i][0], spires[i][2] * fk, spires[i][3], 3031L + i * 97L, UV_STONE, basalt, a);
            }
            // 2) 3 Charred Half-Collapsed Forged-Iron & Basalt Bastion Arches framing the caldera
            double[] archAngs = { -2.25, -1.57, -0.88 };
            for (int i = 0; i < archAngs.length; ++i) {
                double ak = stage(openK, 0.14 + i * 0.09, 0.64 + i * 0.09);
                if (ak <= 0.02) continue;
                double ang = archAngs[i], dist = r * 0.74;
                drawRuinedIronArch(b, cx + Math.cos(ang) * dist, cy - (1.0 - ak) * 6.0, cz + Math.sin(ang) * dist, ang + Math.PI * 0.5, 1.15, iron, basalt, a);
            }
            // 3) 6 Colossal Forged-Iron Sky-Anchor Chains locked to banded volcanic moorings!
            for (int c = 0; c < 6; ++c) {
                double ck = stage(openK, 0.14 + c * 0.08, 0.56 + c * 0.07);
                if (ck <= 0.02) continue;
                double ang = (2.0 * Math.PI * c / 6.0) + 0.34, ca = Math.cos(ang), sa = Math.sin(ang);
                double x0 = cx + ca * r * 0.70, z0 = cz + sa * r * 0.70;
                double x1 = cx + ca * r * 1.26 + Math.sin(ang) * 2.2, z1 = cz + sa * r * 1.26 - Math.cos(ang) * 2.2;
                // Stepped iron-banded basalt anchor block
                drawFlatHexColumn(b, x0, cy - 0.1, z0, 1.45, 0.85 * ck, UV_STONE, basalt, a);
                draw3DTorusRingTex(b, x0, cy + 0.82 * ck, z0, 0.62, 0.16, 12, 6, ang, 0.6, UV_IRON, iron, a);
                drawForgedChain(b, x0, cy + 0.75 * ck, z0, x1, cy + (16.5 + (c % 2) * 3.0) * ck, z1, 1.45, 1.32, 0.34, UV_IRON, iron, a);
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }

        // Restrained glowing molten ember fissures & drifting rising volcanic cinders
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.blendFunc(770, 1);
        float pulse = 0.85f + 0.15f * (float) Math.sin(t * 0.22);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        Random erng = new Random(3319L);
        for (int i = 0; i < 36; ++i) {
            double ang = erng.nextDouble() * Math.PI * 2.0 + t * 0.004;
            double dist = r * (0.25 + erng.nextDouble() * 0.62);
            double ey = cy + ((erng.nextDouble() + t * 0.0045) % 1.0) * 12.0;
            float[] ec = (i % 3 == 0) ? hot : magma;
            taperPillarFlat(b, cx + Math.cos(ang) * dist, ey, cz + Math.sin(ang) * dist, 0.06, 0.015, 0.18, 5, ec, a * 0.78f * pulse);
        }
        tes.draw();
        GlStateManager.depthMask(true);
    }

    // ==================== REALM 4: INDUSTRIAL-GOTHIC TESLA STORM CAGE (4-LEG IRON LATTICE TRUSS TOWERS + CERAMIC INSULATORS!) ====================

    private static void renderThunder(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a, Vec3d cam) {
        float[] slate = { 0.68f, 0.72f, 0.78f }, iron = { 0.68f, 0.72f, 0.78f }, brass = { 0.90f, 0.80f, 0.56f }, quartz = { 0.78f, 0.88f, 0.96f };
        int n = 8;
        double[][] tips = new double[n][3];
        double[] pk = new double[n];

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[4], REALM_RIM[4], REALM_FOG[4], 66.0f, 0.72f, 0.015f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            for (int i = 0; i < n; ++i) {
                pk[i] = stage(openK, i * 0.075, i * 0.075 + 0.34);
                double ang = (2.0 * Math.PI * i / n) - Math.PI * 0.5;
                double sx = cx + Math.cos(ang) * r * 0.80, sz = cz + Math.sin(ang) * r * 0.80;
                double h = (9.6 + (i % 2) * 1.5) * pk[i];
                tips[i] = new double[] { sx, cy + h + 0.55, sz };
                if (pk[i] <= 0.04) continue;
                drawTeslaLatticeTower(b, sx, cy, sz, h, ang, t, slate, iron, brass, quartz, a);
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }

        // Live crackling high-voltage silver-cyan perimeter + cross-arena lightning cage!
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.blendFunc(770, 1);
        int snap = (int) (t / 3.0);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            if (pk[i] > 0.65 && pk[j] > 0.65) {
                FxMesh.jaggedArc(b, new Vec3d(tips[i][0], tips[i][1], tips[i][2]), new Vec3d(tips[j][0], tips[j][1], tips[j][2]),
                        0.92, 0.072, 10, snap * 29 + i * 17, cam, new float[] { 0.46f, 0.78f, 0.96f }, new float[] { 0.95f, 0.98f, 1.0f }, a * 0.86f);
            }
            if (i < 4 && pk[i] > 0.85 && pk[i + 4] > 0.85 && ((snap + i) % 2 == 0)) {
                Vec3d mid = new Vec3d(cx, cy + 12.0 + Math.sin(t * 0.12 + i) * 0.9, cz);
                FxMesh.jaggedArc(b, new Vec3d(tips[i][0], tips[i][1], tips[i][2]), mid, 1.05, 0.058, 8, snap * 41 + i * 13, cam,
                        new float[] { 0.52f, 0.76f, 0.95f }, new float[] { 0.98f, 0.97f, 0.92f }, a * 0.68f);
                FxMesh.jaggedArc(b, mid, new Vec3d(tips[i + 4][0], tips[i + 4][1], tips[i + 4][2]), 1.05, 0.058, 8, snap * 53 + i * 19, cam,
                        new float[] { 0.52f, 0.76f, 0.95f }, new float[] { 0.98f, 0.97f, 0.92f }, a * 0.68f);
            }
        }
        tes.draw();
        GlStateManager.depthMask(true);
    }

    // ==================== REALM 5: ANOR LONDO GRAND RIBBED GOTHIC NAVE (BUNDLED PIERS + FLYING BUTTRESSES + DOUBLE VAULT + GOD-RAYS!) ====================

    private static void renderCathedral(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        float[] marble = { 0.88f, 0.86f, 0.82f }, stone = { 0.82f, 0.79f, 0.74f }, brass = { 0.90f, 0.80f, 0.56f };
        double aisleX = Math.max(6.2, r * 0.44);
        double[] rowZ = { r * 0.44, r * 0.14, -r * 0.16, -r * 0.46 };
        double colH = 8.2;

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[5], REALM_RIM[5], REALM_FOG[5], 58.0f, 0.58f, 0.012f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            for (int i = 0; i < 4; ++i) {
                double pk = stage(openK, i * 0.10, i * 0.10 + 0.44);
                if (pk <= 0.02) continue;
                double h = colH * pk, pz = cz + rowZ[i];
                for (int side = -1; side <= 1; side += 2) {
                    drawGothicBundledPier(b, cx + side * aisleX, cy, pz, h, side, marble, stone, brass, a);
                }
                // Double-Ribbed Pointed Gothic Vault Arch with pierced vertical tracery & hanging keystone!
                double ak = stage(openK, 0.18 + i * 0.10, 0.58 + i * 0.10);
                if (ak > 0.04) {
                    drawGothicDoubleVault(b, cx - aisleX, cy + h + 0.12, pz, cx + aisleX, cy + h + 0.12, pz, 4.7 * ak, brass, marble, a);
                }
            }
            // Longitudinal pointed arcade ribs connecting piers down each aisle
            double beamK = stage(openK, 0.36, 0.78);
            if (beamK > 0.04) {
                for (int side = -1; side <= 1; side += 2) {
                    double px = cx + side * aisleX;
                    for (int i = 0; i < 3; ++i) {
                        drawGothicArchTex(b, px, cy + colH, cz + rowZ[i], px, cy + colH, cz + rowZ[i + 1], 1.8 * beamK, 0.22, 10, UV_BRASS, brass, a);
                    }
                }
            }
            double haloK = stage(openK, 0.32, 0.88);
            if (haloK > 0.04) {
                drawMachinedArmillaryRing(b, cx, cy + 13.6 * haloK, cz - r * 0.06, r * 0.40 * haloK, 0.32, 0.12, 44, t * 0.008, 0.16, UV_BRASS, brass, a);
            }
            tes.draw();

            double apseK = stage(openK, 0.34, 0.94);
            if (apseK > 0.02) {
                drawHeroCenterpiece(mc, shMon, DomainCatalog.CATHEDRAL, cx, cy + 0.4 - (1.0 - apseK) * 10.0, cz - Math.max(11.5, r * 0.80),
                        HERO_HEIGHT[DomainCatalog.CATHEDRAL], HERO_YAW[DomainCatalog.CATHEDRAL], 48.0f, 0.36f, 0.94f, 0.92f, 0.88f, a);
            }
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }
    }

    // ==================== REALM 6: FLOATING SKY-ISLAND ARCHIPELAGO (STEPPED MOSSY CLIFFS + BONSAI PINES + MIST WATERFALLS!) ====================

    private static void renderGale(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        double rise = easeOutCubic(openK);
        float[] moss = { 0.86f, 0.90f, 0.82f }, rock = { 0.78f, 0.80f, 0.78f }, bark = { 0.72f, 0.66f, 0.62f }, pine = { 0.82f, 0.90f, 0.80f }, mason = { 0.80f, 0.86f, 0.82f };

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[6], REALM_RIM[6], REALM_FOG[6], 40.0f, 0.44f, 0.013f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            Random rng = new Random(6061L);
            for (int i = 0; i < 12; ++i) {
                double ang = (2.0 * Math.PI * i / 12.0) + (rng.nextDouble() - 0.5) * 0.24 + t * (0.0025 + (i % 3) * 0.001);
                double dist = r * (0.58 + (i % 3) * 0.13);
                double targetH = 2.8 + (i % 4) * 2.45 + rng.nextDouble() * 1.2;
                double sc = 0.95 + (i % 3) * 0.38;
                double ik = stage(openK, (i % 6) * 0.07, 0.48 + (i % 6) * 0.07);
                if (ik <= 0.02) continue;
                double sx = cx + Math.cos(ang) * dist, sz2 = cz + Math.sin(ang) * dist;
                double sy2 = cy + targetH * ik + Math.sin(t * 0.05 + i * 1.2) * 0.42;
                drawCraftedSkyIsland(b, sx, sy2, sz2, sc, 6200L + i * 113L, i % 2 == 0, moss, rock, bark, pine, mason, a);
            }
            tes.draw();

            double gateK = stage(openK, 0.24, 0.90);
            if (gateK > 0.02) {
                drawHeroCenterpiece(mc, shMon, DomainCatalog.GALE, cx, cy + 5.0 * gateK + Math.sin(t * 0.045) * 0.40 - (1.0 - gateK) * 6.0,
                        cz - Math.max(11.0, r * 0.78), HERO_HEIGHT[DomainCatalog.GALE] * 0.94f, HERO_YAW[DomainCatalog.GALE], 44.0f, 0.34f, 0.92f, 0.94f, 0.92f, a);
            }
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }

        // Restrained flowing creamy-celadon wind ribbons!
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int rb = 0; rb < 5; ++rb) {
            drawCosmicRibbon3D(b, cx, cy + (2.4 + rb * 2.0) * rise, cz, r * (0.48 + rb * 0.09), 0.14 * (rb % 2 == 0 ? 1 : -1),
                    t * (0.036 + rb * 0.007) + rb * 1.1, 0.28, 44, new float[] { 0.54f, 0.78f, 0.74f }, new float[] { 0.92f, 0.95f, 0.92f }, a * 0.46f);
        }
        tes.draw();
        // Soft translucent misty waterfalls dropping off 4 alternating sky-islands (alpha-blended mist, NOT harsh additive beams!)
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        Random wrng = new Random(6061L);
        for (int i = 0; i < 12; ++i) {
            double ang = (2.0 * Math.PI * i / 12.0) + (wrng.nextDouble() - 0.5) * 0.24 + t * (0.0025 + (i % 3) * 0.001);
            double dist = r * (0.58 + (i % 3) * 0.13);
            double targetH = 2.8 + (i % 4) * 2.45 + wrng.nextDouble() * 1.2;
            if (i % 3 != 0) continue;
            double ik = stage(openK, (i % 6) * 0.07, 0.48 + (i % 6) * 0.07);
            if (ik < 0.7) continue;
            double sx = cx + Math.cos(ang) * dist - Math.cos(ang) * 1.1, sz2 = cz + Math.sin(ang) * dist - Math.sin(ang) * 1.1;
            double topY = cy + targetH * ik - 0.25, botY = cy + 0.15;
            double rTop = 0.20, rBot = 0.72;
            for (int s = 0; s < 6; ++s) {
                double a0 = 2.0 * Math.PI * s / 6.0, a1 = 2.0 * Math.PI * (s + 1) / 6.0;
                double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
                b.pos(sx + c0 * rBot, botY, sz2 + s0 * rBot).color(0.76f, 0.88f, 0.90f, 0.0f).endVertex();
                b.pos(sx + c1 * rBot, botY, sz2 + s1 * rBot).color(0.76f, 0.88f, 0.90f, 0.0f).endVertex();
                b.pos(sx + c1 * rTop, topY, sz2 + s1 * rTop).color(0.84f, 0.94f, 0.96f, a * 0.34f).endVertex();
                b.pos(sx + c0 * rTop, topY, sz2 + s0 * rTop).color(0.84f, 0.94f, 0.96f, a * 0.34f).endVertex();
            }
        }
        tes.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
    }

    // ==================== REALM 7: CYCLOPEAN GIANT'S CAUSEWAY AMPHITHEATER (120 HEX SANDSTONE COLUMNS + STONE GATEWAYS!) ====================

    private static void renderBastion(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        float[] sand = { 0.78f, 0.74f, 0.68f }, rock = { 0.58f, 0.54f, 0.50f }, mason = { 0.74f, 0.68f, 0.60f }, brass = { 0.84f, 0.72f, 0.46f };

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[7], REALM_RIM[7], REALM_FOG[7], 34.0f, 0.42f, 0.015f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            // 10 Organic 12-Column Stepped Giant's Causeway Canyon Massifs (UV_SANDSTONE & UV_STONE — ZERO bricks!)
            for (int c = 0; c < 10; ++c) {
                double ang = (2.0 * Math.PI * c / 10.0) - Math.PI * 0.5 + 0.16;
                double dist = r * (0.86 + (c % 2) * 0.07);
                double ck = stage(openK, (c % 5) * 0.07, 0.46 + (c % 5) * 0.07);
                if (ck <= 0.02) continue;
                drawCyclopeanCausewayMassif(b, cx + Math.cos(ang) * dist, cy - 0.3, cz + Math.sin(ang) * dist, ang, 7741L + c * 131L, 8.6 + (c % 3) * 3.0, ck, sand, rock, a);
            }
            // 4 Weathered Ancient Cyclopean Stone Trilithon Gateways standing around the amphitheater!
            double[] gwAngs = { -2.35, -1.57, -0.78, 0.42 };
            for (int i = 0; i < gwAngs.length; ++i) {
                double gk = stage(openK, 0.18 + i * 0.08, 0.68 + i * 0.08);
                if (gk <= 0.02) continue;
                double ang = gwAngs[i], dist = r * 0.74;
                drawCyclopeanTrilithon(b, cx + Math.cos(ang) * dist, cy - (1.0 - gk) * 6.5, cz + Math.sin(ang) * dist, ang + Math.PI * 0.5, 1.12, mason, brass, a);
            }
            // 2 Hovering carved monolith rings high over the canyon
            double rk1 = stage(openK, 0.20, 0.76);
            if (rk1 > 0.02) {
                drawMachinedArmillaryRing(b, cx, cy + 11.4 * rk1, cz, r * 0.58 * rk1, 0.42, 0.22, 32, t * 0.004, 0.15, UV_MASONRY, mason, a);
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }
    }

    // ==================== REALM 8: SUBTERRANEAN OSSUARY & TATTERED COBWEB CAVERN (VERTEBRAL RIBS + ROOTS + ALPHA COBWEB DRAPES!) ====================

    private static void renderVenom(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        float[] bone = { 0.72f, 0.70f, 0.72f }, bark = { 0.56f, 0.52f, 0.54f }, podCap = { 0.44f, 0.52f, 0.44f };
        int ribs = 8;
        double[][] tips = new double[ribs][3], mids = new double[ribs][3], bases = new double[ribs][3];
        double[] rk = new double[ribs];

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[8], REALM_RIM[8], REALM_FOG[8], 44.0f, 0.52f, 0.015f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            for (int i = 0; i < ribs; ++i) {
                rk[i] = stage(openK, i * 0.055, i * 0.055 + 0.44);
                double ang = (2.0 * Math.PI * i / ribs) + 0.22, dist = r * (0.86 + (i % 2) * 0.05);
                double sx = cx + Math.cos(ang) * dist, sz2 = cz + Math.sin(ang) * dist;
                double len = (13.6 + (i % 3) * 2.2) * rk[i];
                bases[i] = new double[] { sx, cy, sz2 };
                tips[i]  = new double[] { sx - Math.cos(ang) * len * 0.56, cy + len * 0.78, sz2 - Math.sin(ang) * len * 0.56 };
                mids[i]  = new double[] { sx - Math.cos(ang) * len * 0.22, cy + len * 0.44, sz2 - Math.sin(ang) * len * 0.22 };
                if (rk[i] <= 0.02) continue;
                // Segmented vertebral bone-rib arch (with protruding bony joints!) + gnarled clinging root buttresses!
                drawSegmentedBoneRib(b, sx, cy - 0.2, sz2, ang, len, 0.82, bone, a);
                for (int rt = 0; rt < 3; ++rt) {
                    double ra = ang + Math.PI + (rt - 1) * 0.72;
                    curvedHornOrFangTex(b, sx, cy + 1.8 * rk[i], sz2, Math.cos(ra) * 0.65, -0.85, Math.sin(ra) * 0.65,
                            Math.cos(ra) * 1.2, -0.25, Math.sin(ra) * 1.2, 3.6 * rk[i], 0.34, 0.06, 5, 6, UV_BARK, bark, a);
                }
            }
            // Sculpted organic teardrop spore-pod caps dangling from silk cords (replacing plain white balls!)
            double spK = stage(openK, 0.36, 0.92);
            if (spK > 0.05) {
                for (int i = 0; i < 12; ++i) {
                    int ri = i % ribs;
                    double px = tips[ri][0] * 0.75 + mids[ri][0] * 0.25, pz = tips[ri][2] * 0.75 + mids[ri][2] * 0.25;
                    double topY = tips[ri][1] * 0.75 + mids[ri][1] * 0.25, drop = (2.2 + (i % 3) * 1.2) * spK;
                    double sway = Math.sin(t * 0.055 + i * 1.4) * 0.18;
                    texTaperPillar(b, px + sway, topY - drop - 0.15, pz, 0.30, 0.06, 0.42, 6, UV_BARK, podCap, a);
                }
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }

        // REAL Alpha-Cutout Tattered Draped Spiderweb Curtains (domain_web_drape.png) spanning between ribs!
        double webK = stage(openK, 0.28, 0.88);
        if (webK > 0.04) {
            mc.getTextureManager().bindTexture(DOMAIN_WEB);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GlStateManager.depthMask(false);
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            float wa = (float) (0.90 * webK * a);
            for (int i = 0; i < ribs; ++i) {
                int j = (i + 1) % ribs;
                if (rk[i] < 0.4 || rk[j] < 0.4) continue;
                // Upper canopy catenary-sagging cobweb drape between adjacent bone ribs
                drawWebCurtain(b, tips[i][0], tips[i][1], tips[i][2], tips[j][0], tips[j][1], tips[j][2], 6.4, 1.65, 0.88f, 0.96f, 0.86f, wa);
                // Lower flanking catenary-sagging cobweb curtain between mid-ribs
                drawWebCurtain(b, mids[i][0], mids[i][1] + 0.6, mids[i][2], mids[j][0], mids[j][1] + 0.6, mids[j][2], 4.8, 1.25, 0.78f, 0.90f, 0.78f, wa * 0.86f);
            }
            tes.draw();
            mc.getTextureManager().bindTexture(SHRINE_ATLAS);
        }

        // Delicate muted bioluminescent sage-emerald spore glow inside the tapered pods
        double spK = stage(openK, 0.36, 0.92);
        if (spK > 0.05) {
            GlStateManager.disableTexture2D();
            GlStateManager.depthMask(false);
            GlStateManager.blendFunc(770, 1);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < 12; ++i) {
                int ri = i % ribs;
                double px = tips[ri][0] * 0.75 + mids[ri][0] * 0.25, pz = tips[ri][2] * 0.75 + mids[ri][2] * 0.25;
                double topY = tips[ri][1] * 0.75 + mids[ri][1] * 0.25, drop = (2.2 + (i % 3) * 1.2) * spK;
                double sway = Math.sin(t * 0.055 + i * 1.4) * 0.18;
                float pulse = (0.68f + 0.32f * (float) Math.sin(t * 0.12 + i * 1.7)) * a * (float) spK;
                taperPillarFlat(b, px + sway, topY - drop, pz, 0.02, 0.015, drop, 4, new float[] { 0.45f, 0.72f, 0.48f }, pulse * 0.55f);
                taperPillarFlat(b, px + sway, topY - drop - 0.52, pz, 0.04, 0.22, 0.40, 6, new float[] { 0.48f, 0.86f, 0.50f }, pulse * 0.82f);
            }
            tes.draw();
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
        }
    }

    // ==================== REALM 9: BLOODBORNE HAUNTED ECLIPSE FOREST (3-LEVEL BRANCHING TREES + GRAVESTONES + IRON FENCE!) ====================

    private static void renderBloodmoon(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double r, double t, double openK, float a) {
        float[] bark = { 0.68f, 0.60f, 0.62f }, stone = { 0.46f, 0.43f, 0.46f }, iron = { 0.42f, 0.40f, 0.44f };

        boolean shMon = ArcaneSurfaceShaders.beginMonument(true, (float) cy, REALM_KEY[9], REALM_RIM[9], REALM_FOG[9], 28.0f, 0.36f, 0.015f);
        try {
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            Random rng = new Random(9091L);
            for (int i = 0; i < 14; ++i) {
                double ang = (2.0 * Math.PI * i / 14.0) + (rng.nextDouble() - 0.5) * 0.24;
                double dist = r * (0.64 + rng.nextDouble() * 0.24);
                double sx = cx + Math.cos(ang) * dist, sz2 = cz + Math.sin(ang) * dist;
                double zNorm = 0.5 + Math.sin(ang) * 0.5;
                double tk = stage(openK, zNorm * 0.42, zNorm * 0.42 + 0.45);
                double fullH = 7.6 + rng.nextDouble() * 5.2;
                long seed = 9500L + i * 173L;
                if (tk > 0.02) {
                    drawBranchingDeadwoodTree(b, sx, cy - 0.25, sz2, ang, fullH * tk, seed, bark, a);
                }
            }
            // 14 Weathered Tilted Ancient Gravestones, Broken Celtic Stone Crosses & Crooked Iron Cemetery Fence Posts!
            double gk = stage(openK, 0.22, 0.76);
            if (gk > 0.02) {
                Random grng = new Random(9911L);
                for (int i = 0; i < 14; ++i) {
                    double ang = (2.0 * Math.PI * i / 14.0) + 0.16;
                    double dist = r * (0.50 + grng.nextDouble() * 0.22);
                    double gx = cx + Math.cos(ang) * dist, gz = cz + Math.sin(ang) * dist;
                    drawGothicGraveProp(b, gx, cy - (1.0 - gk) * 2.2, gz, ang + Math.PI * 0.5, i % 3, stone, iron, a);
                }
            }
            tes.draw();
        } finally {
            if (shMon) ArcaneSurfaceShaders.end();
        }

        // Subtle glowing crimson stalking wolf eyes shifting in the dark treeline
        double eyeK = stage(openK, 0.42, 0.92);
        if (eyeK > 0.04) {
            GlStateManager.disableTexture2D();
            GlStateManager.depthMask(false);
            GlStateManager.blendFunc(770, 1);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < 10; ++i) {
                double ang = (2.0 * Math.PI * i / 10.0) + Math.sin(t * 0.018 + i * 1.3) * 0.10;
                double dist = r * (0.58 + (i % 3) * 0.07);
                double ex = cx + Math.cos(ang) * dist, ez = cz + Math.sin(ang) * dist, ey = cy + 1.35 + (i % 3) * 0.62;
                double tx = -Math.sin(ang) * 0.20, tz = Math.cos(ang) * 0.20;
                float blink = Math.sin(t * 0.09 + i * 2.7) > -0.82 ? 1.0f : 0.12f;
                float pulse = (0.74f + 0.26f * (float) Math.sin(t * 0.16 + i * 2.0)) * a * (float) eyeK * blink;
                taperPillarFlat(b, ex - tx, ey, ez - tz, 0.075, 0.02, 0.11, 6, new float[] { 0.96f, 0.18f, 0.24f }, pulse);
                taperPillarFlat(b, ex + tx, ey, ez + tz, 0.075, 0.02, 0.11, 6, new float[] { 0.96f, 0.18f, 0.24f }, pulse);
            }
            tes.draw();
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
        }
    }

    // ==================== 4. VOLUMETRIC GROUND MIST BANKS & CATHEDRAL DIAGONAL GOD-RAYS ====================

    private static void renderVolumetricAtmosphere(Minecraft mc, Tessellator tes, BufferBuilder b, int realm,
            double cx, double cy, double cz, double r, double t, double openK, float a, Vec3d cam) {
        double mk = stage(openK, 0.20, 0.85);
        if (mk <= 0.04) return;
        mc.getTextureManager().bindTexture(DOMAIN_MIST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager.enableTexture2D();
        GlStateManager.depthMask(false);

        // 1) Low-altitude drifting soft volumetric ground mist banks hugging the arena perimeter
        float[] fog = REALM_FOG[realm];
        float mr = Math.min(1.0f, fog[0] * 1.45f + 0.14f);
        float mg = Math.min(1.0f, fog[1] * 1.45f + 0.14f);
        float mb = Math.min(1.0f, fog[2] * 1.45f + 0.16f);
        float mistAlpha = (realm == DomainCatalog.VOID ? 0.14f : (realm == DomainCatalog.CATHEDRAL ? 0.16f : 0.24f)) * a * (float) mk;
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < 16; ++i) {
            double ang = (2.0 * Math.PI * i / 16.0) + t * (0.0014 * (i % 2 == 0 ? 1 : -1));
            double dist = r * (0.68 + (i % 3) * 0.14);
            double px = cx + Math.cos(ang) * dist, pz = cz + Math.sin(ang) * dist;
            double py = cy + 1.6 + (i % 3) * 0.9;
            double rad = 5.4 + (i % 4) * 1.8;
            drawFacingBillboard(b, px, py, pz, cam, rad, rad * 0.56, mr, mg, mb, mistAlpha);
        }
        tes.draw();

        // 2) Cathedral Exclusive: 6 Diagonal Slanting Volumetric Golden Sunbeams (God-Rays) through the Gothic arches!
        if (realm == DomainCatalog.CATHEDRAL) {
            GlStateManager.blendFunc(770, 1);
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            double[] rowZ = { r * 0.30, 0.0, -r * 0.30 };
            for (int i = 0; i < 3; ++i) {
                for (int side = -1; side <= 1; side += 2) {
                    double bx = cx + side * r * 0.20, bz = cz + rowZ[i];
                    double tx = bx + 5.2, ty = cy + 14.5, tz = bz - 3.6;
                    Vec3d p0 = new Vec3d(bx, cy + 0.1, bz), p1 = new Vec3d(tx, ty, tz);
                    Vec3d axis = p1.subtract(p0).normalize();
                    Vec3d toCam = cam.subtract(p0.add(p1).scale(0.5)).normalize();
                    Vec3d right = axis.crossProduct(toCam);
                    if (right.lengthSquared() < 1e-4) right = new Vec3d(1, 0, 0);
                    right = right.normalize();
                    double wBot = 2.6, wTop = 1.4;
                    float ga = 0.24f * a * (float) mk;
                    b.pos(p0.x - right.x * wBot, p0.y - right.y * wBot, p0.z - right.z * wBot).tex(0, 1).color(1.0f, 0.90f, 0.68f, ga * 0.5f).endVertex();
                    b.pos(p0.x + right.x * wBot, p0.y + right.y * wBot, p0.z + right.z * wBot).tex(1, 1).color(1.0f, 0.90f, 0.68f, ga * 0.5f).endVertex();
                    b.pos(p1.x + right.x * wTop, p1.y + right.y * wTop, p1.z + right.z * wTop).tex(1, 0).color(1.0f, 0.95f, 0.80f, ga).endVertex();
                    b.pos(p1.x - right.x * wTop, p1.y - right.y * wTop, p1.z - right.z * wTop).tex(0, 0).color(1.0f, 0.95f, 0.80f, ga).endVertex();
                }
            }
            tes.draw();
        }
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        mc.getTextureManager().bindTexture(SHRINE_ATLAS);
    }

    // ==================== V14 SCULPTED ARCHITECTURAL CRAFTSMANSHIP BUILDERS ====================

    /** Intricate Carved Torii Gateway: stone kamebara pedestals, nemaki collars, kusabi wedges, double kasagi + shimenawa + shide! */
    private static void drawCraftedToriiGate(BufferBuilder b, double cx, double yBase, double cz, double yaw, double sc,
            float[] wood, float[] roofCap, float[] stone, float[] brass, float[] ropeCol, float a) {
        double cos = Math.cos(yaw), sin = Math.sin(yaw), halfSpan = 2.75 * sc, h = 6.9 * sc;
        for (int s = -1; s <= 1; s += 2) {
            double bx = cx + s * halfSpan * cos, bz = cz + s * halfSpan * sin;
            // Flared stepped stone kamebara pedestal + dark slate nemaki moisture guard collar
            texTaperPillar(b, bx, yBase, bz, 0.72 * sc, 0.58 * sc, 0.52 * sc, 10, UV_MASONRY, stone, a);
            texTaperPillar(b, bx, yBase + 0.50 * sc, bz, 0.50 * sc, 0.44 * sc, 0.68 * sc, 12, UV_SLATE, roofCap, a);
            // Tapered aged vermilion cedar pillar + brass daiwa capital collar ring
            texTaperPillar(b, bx, yBase + 1.15 * sc, bz, 0.42 * sc, 0.34 * sc, h - 1.35 * sc, 12, UV_WOOD, wood, a);
            texTaperPillar(b, bx, yBase + h - 0.32 * sc, bz, 0.44 * sc, 0.46 * sc, 0.24 * sc, 12, UV_BRASS, brass, a);
        }
        int segs = 12;
        double nukiY = yBase + h * 0.76, nukiHalf = halfSpan * 1.42, kasagiY = yBase + h * 0.98, kasagiHalf = halfSpan * 1.58;
        for (int i = 0; i < segs; ++i) {
            double u0 = -1.0 + 2.0 * i / segs, u1 = -1.0 + 2.0 * (i + 1) / segs;
            orientedBeam(b, cx + u0 * nukiHalf * cos, nukiY, cz + u0 * nukiHalf * sin, cx + u1 * nukiHalf * cos, nukiY, cz + u1 * nukiHalf * sin, 0.22 * sc, 0.15 * sc, UV_WOOD, wood, a);
            double s0 = 0.72 * sc * Math.pow(Math.abs(u0), 3.2), s1 = 0.72 * sc * Math.pow(Math.abs(u1), 3.2);
            orientedBeam(b, cx + u0 * kasagiHalf * cos, kasagiY + s0, cz + u0 * kasagiHalf * sin, cx + u1 * kasagiHalf * cos, kasagiY + s1, cz + u1 * kasagiHalf * sin, 0.26 * sc, 0.34 * sc, UV_WOOD, wood, a);
            orientedBeam(b, cx + u0 * kasagiHalf * cos, kasagiY + 0.30 * sc + s0, cz + u0 * kasagiHalf * sin, cx + u1 * kasagiHalf * cos, kasagiY + 0.30 * sc + s1, cz + u1 * kasagiHalf * sin, 0.16 * sc, 0.46 * sc, UV_ROOF, roofCap, a);
        }
        // Protruding carved wooden kusabi locking wedges at both nuki/pillar joints + gilded central gakuzuka plaque
        for (int s = -1; s <= 1; s += 2) {
            double wx = cx + s * halfSpan * cos, wz = cz + s * halfSpan * sin;
            orientedBeam(b, wx - 0.55 * sc * cos, nukiY + 0.24 * sc, wz - 0.55 * sc * sin, wx + 0.55 * sc * cos, nukiY + 0.24 * sc, wz + 0.55 * sc * sin, 0.10 * sc, 0.22 * sc, UV_SLATE, roofCap, a);
        }
        texBox(b, cx, (nukiY + kasagiY) * 0.5, cz, 0.38 * sc, (kasagiY - nukiY) * 0.46, 0.24 * sc, UV_BRASS, brass, a);
        // Hanging braided Shimenawa sacred rope + 5 white paper shide talismans!
        double rx0 = cx - halfSpan * 0.92 * cos, rz0 = cz - halfSpan * 0.92 * sin;
        double rx1 = cx + halfSpan * 0.92 * cos, rz1 = cz + halfSpan * 0.92 * sin;
        drawSaggingRopeTex(b, rx0, nukiY - 0.15 * sc, rz0, rx1, nukiY - 0.15 * sc, rz1, 0.58 * sc, 0.16 * sc, 12, UV_BONE, ropeCol, a);
        for (int k = -2; k <= 2; ++k) {
            double u = 0.5 + k * 0.16, px = rx0 + (rx1 - rx0) * u, pz = rz0 + (rz1 - rz0) * u;
            double py = nukiY - 0.15 * sc - 4.0 * u * (1.0 - u) * 0.58 * sc;
            texBox(b, px, py - 0.36 * sc, pz, 0.08 * sc, 0.34 * sc, 0.03 * sc, UV_MARBLE, new float[] { 0.94f, 0.92f, 0.88f }, a);
        }
    }

    /** True Sculpted Stone Toro Lantern with hollow 4-pillar firebox & curved 4-eave Kawara pagoda cap + hoju finial! */
    private static void drawCraftedToroLantern(BufferBuilder b, double cx, double y0, double cz, double sc, float[] stone, float[] roof, float a) {
        drawFlatHexColumn(b, cx, y0, cz, 0.72 * sc, 0.34 * sc, UV_MASONRY, stone, a);
        texTaperPillar(b, cx, y0 + 0.34 * sc, cz, 0.34 * sc, 0.25 * sc, 1.24 * sc, 10, UV_MASONRY, stone, a);
        texTaperPillar(b, cx, y0 + 1.58 * sc, cz, 0.26 * sc, 0.62 * sc, 0.30 * sc, 8, UV_MASONRY, stone, a);
        for (int p = 0; p < 4; ++p) {
            double pa = p * Math.PI * 0.5 + 0.785;
            texTaperPillar(b, cx + Math.cos(pa) * 0.38 * sc, y0 + 1.88 * sc, cz + Math.sin(pa) * 0.38 * sc, 0.065 * sc, 0.06 * sc, 0.58 * sc, 6, UV_MASONRY, stone, a);
        }
        texHighPolyPagodaRoof(b, cx, y0 + 2.42 * sc, cz, 0.96 * sc, 0.96 * sc, 0.56 * sc, 0.26 * sc, 4, 4, UV_ROOF, roof, a);
        sculptedDiamondShard(b, cx, y0 + 3.12 * sc, cz, 0, 1, 0, 0.16 * sc, 0.38 * sc, UV_MASONRY, stone, a);
    }

    /** Sculpted Gothic Greatsword Hilt mapped with Forged Iron, Wrapped Grip & Antique Brass Gem Housing! */
    private static void drawCraftedGothicHilt(BufferBuilder b, Vec3d hilt, Vec3d down, Vec3d tang, double w,
            float[] iron, float[] grip, float[] brass, float a) {
        Vec3d up = down.scale(-1.0);
        for (int side = -1; side <= 1; side += 2) {
            curvedHornOrFangTex(b, hilt.x, hilt.y, hilt.z,
                    tang.x * side * 0.95 + down.x * 0.18, tang.y * side * 0.95 + down.y * 0.18, tang.z * side * 0.95 + down.z * 0.18,
                    tang.x * side * 0.62 + down.x * 0.78, tang.y * side * 0.62 + down.y * 0.78, tang.z * side * 0.62 + down.z * 0.78,
                    w * 3.5, w * 0.34, w * 0.06, 5, 6, UV_IRON, iron, a);
        }
        sculptedDiamondShard(b, hilt.x, hilt.y, hilt.z, up.x, up.y, up.z, w * 0.44, w * 0.95, UV_BRASS, brass, a);
        Vec3d pTop = hilt.add(up.scale(w * 3.8));
        curvedHornOrFangTex(b, hilt.x, hilt.y, hilt.z, up.x, up.y, up.z, up.x, up.y, up.z, w * 3.8, w * 0.32, w * 0.25, 3, 6, UV_BARK, grip, a);
        sculptedDiamondShard(b, pTop.x, pTop.y, pTop.z, up.x, up.y, up.z, w * 0.56, w * 0.92, UV_IRON, iron, a);
    }

    /** Curved Long Katana / Nodachi planted in the frozen battlefield! */
    private static void drawCurvedNodachi(BufferBuilder b, Vec3d hilt, Vec3d down, Vec3d tang, double len, double w,
            float[] steel, float[] iron, float[] grip, float a) {
        Vec3d up = down.scale(-1.0);
        curvedHornOrFangTex(b, hilt.x, hilt.y, hilt.z, down.x, down.y, down.z,
                down.x + tang.x * 0.28, down.y + tang.y * 0.28, down.z + tang.z * 0.28,
                len, w * 0.55, 0.02, 8, 6, UV_STEEL, steel, a);
        // Round iron tsuba guard disc + long curved wrapped tsuka handle
        sculptedDiamondShard(b, hilt.x, hilt.y, hilt.z, down.x, down.y, down.z, w * 1.85, w * 0.45, UV_IRON, iron, a);
        curvedHornOrFangTex(b, hilt.x, hilt.y, hilt.z, up.x, up.y, up.z, up.x - tang.x * 0.14, up.y - tang.y * 0.14, up.z - tang.z * 0.14,
                w * 7.2, w * 0.34, w * 0.30, 4, 6, UV_BARK, grip, a);
    }

    /** Bearded Executioner Frost Halberd (long iron-banded polearm + crescent axe head + top pike!). */
    private static void drawFrostHalberd(BufferBuilder b, Vec3d head, Vec3d down, Vec3d tang, double len,
            float[] iron, float[] steel, float[] brass, float a) {
        Vec3d up = down.scale(-1.0);
        curvedHornOrFangTex(b, head.x, head.y, head.z, down.x, down.y, down.z, down.x, down.y, down.z, len, 0.09, 0.075, 4, 6, UV_IRON, iron, a);
        // Top spear pike + crescent halberd axe blade + back beak hook
        drawHighPolyGothicBlade(b, head.add(up.scale(1.15)), down, tang, 1.35, 0.16, 0.045, UV_STEEL, steel, a);
        Vec3d axeC = head.add(down.scale(0.35)).add(tang.scale(0.45));
        sculptedDiamondShard(b, axeC.x, axeC.y, axeC.z, down.x, down.y, down.z, 0.46, 1.35, UV_STEEL, steel, a);
        curvedHornOrFangTex(b, head.x, head.y, head.z, -tang.x, -tang.y, -tang.z, -tang.x * 0.7 + down.x * 0.6, -tang.y * 0.7 + down.y * 0.6, -tang.z * 0.7 + down.z * 0.6,
                0.78, 0.10, 0.015, 4, 5, UV_IRON, iron, a);
        sculptedDiamondShard(b, head.x, head.y, head.z, up.x, up.y, up.z, 0.18, 0.35, UV_BRASS, brass, a);
    }

    /** Machined Flat-Band Astronomical Armillary Ring with 16 protruding engraved degree-tick studs! */
    private static void drawMachinedArmillaryRing(BufferBuilder b, double cx, double cy, double cz,
            double R, double bandW, double bandT, int segs, double rotY, double tiltX, double[] uv, float[] col, float a) {
        double ct = Math.cos(tiltX), st = Math.sin(tiltX), cyr = Math.cos(rotY), syr = Math.sin(rotY);
        for (int i = 0; i < segs; ++i) {
            double u0 = 2.0 * Math.PI * i / segs, u1 = 2.0 * Math.PI * (i + 1) / segs;
            Vec3d o0 = armPt(cx, cy, cz, R + bandT, -bandW * 0.5, u0, ct, st, cyr, syr);
            Vec3d o1 = armPt(cx, cy, cz, R + bandT, -bandW * 0.5, u1, ct, st, cyr, syr);
            Vec3d o2 = armPt(cx, cy, cz, R + bandT,  bandW * 0.5, u1, ct, st, cyr, syr);
            Vec3d o3 = armPt(cx, cy, cz, R + bandT,  bandW * 0.5, u0, ct, st, cyr, syr);
            Vec3d i0 = armPt(cx, cy, cz, R - bandT, -bandW * 0.5, u0, ct, st, cyr, syr);
            Vec3d i1 = armPt(cx, cy, cz, R - bandT, -bandW * 0.5, u1, ct, st, cyr, syr);
            Vec3d i2 = armPt(cx, cy, cz, R - bandT,  bandW * 0.5, u1, ct, st, cyr, syr);
            Vec3d i3 = armPt(cx, cy, cz, R - bandT,  bandW * 0.5, u0, ct, st, cyr, syr);
            texQuadAutoNrm(b, o0.x, o0.y, o0.z, o1.x, o1.y, o1.z, o2.x, o2.y, o2.z, o3.x, o3.y, o3.z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
            texQuadAutoNrm(b, i1.x, i1.y, i1.z, i0.x, i0.y, i0.z, i3.x, i3.y, i3.z, i2.x, i2.y, i2.z, uv[0], uv[1], uv[2], uv[3], col[0] * 0.85f, col[1] * 0.85f, col[2] * 0.85f, a);
            texQuadAutoNrm(b, i3.x, i3.y, i3.z, o3.x, o3.y, o3.z, o2.x, o2.y, o2.z, i2.x, i2.y, i2.z, uv[0], uv[1], uv[2], uv[3], col[0] * 1.06f, col[1] * 1.04f, col[2], a);
            texQuadAutoNrm(b, o0.x, o0.y, o0.z, i0.x, i0.y, i0.z, i1.x, i1.y, i1.z, o1.x, o1.y, o1.z, uv[0], uv[1], uv[2], uv[3], col[0] * 0.82f, col[1] * 0.82f, col[2] * 0.82f, a);
            // Engraved astronomical degree stud every 3rd segment!
            if (i % 3 == 0) {
                Vec3d stud = armPt(cx, cy, cz, R + bandT * 2.2, 0, u0, ct, st, cyr, syr);
                texBox(b, stud.x, stud.y, stud.z, bandT * 1.1, bandW * 0.62, bandT * 1.1, uv, col, a);
            }
        }
    }
    private static Vec3d armPt(double cx, double cy, double cz, double R, double y, double u, double ct, double st, double cyr, double syr) {
        double x = R * Math.cos(u), z = R * Math.sin(u);
        double y1 = y * ct - z * st, z1 = y * st + z * ct;
        return new Vec3d(cx + x * cyr + z1 * syr, cy + y1, cz - x * syr + z1 * cyr);
    }

    /** Shattered Floating Ruined Marble Observatory Arch + Broken Floating Stair Steps! */
    private static void drawRuinedObservatoryArch(BufferBuilder b, double cx, double cy, double cz, double yaw, double sc, float[] stone, float[] brass, float a) {
        double cos = Math.cos(yaw), sin = Math.sin(yaw), span = 2.1 * sc;
        texTaperPillar(b, cx - span * cos, cy, cz - span * sin, 0.44 * sc, 0.36 * sc, 3.8 * sc, 8, UV_MASONRY, stone, a);
        texTaperPillar(b, cx + span * cos, cy + 0.3 * sc, cz + span * sin, 0.44 * sc, 0.36 * sc, 2.7 * sc, 8, UV_MASONRY, stone, a);
        // Half-collapsed broken stone arch curving out from left pillar
        drawGothicArchTex(b, cx - span * cos, cy + 3.6 * sc, cz - span * sin, cx + span * 0.55 * cos, cy + 4.4 * sc, cz + span * 0.55 * sin,
                1.35 * sc, 0.24 * sc, 7, UV_MASONRY, stone, a);
        // 3 floating broken marble stair steps drifting underneath
        for (int st = 0; st < 3; ++st) {
            double off = (st - 1) * 1.2 * sc;
            texBox(b, cx + off * cos, cy - 0.5 * sc - st * 0.42 * sc, cz + off * sin, 0.72 * sc, 0.14 * sc, 0.46 * sc, UV_MARBLE, stone, a);
        }
        texBox(b, cx - span * cos, cy + 3.85 * sc, cz - span * sin, 0.54 * sc, 0.14 * sc, 0.54 * sc, UV_BRASS, brass, a);
    }

    /** Jagged Multi-Shard Fractured Volcanic Basalt Crag Massif (5 interlocking craggy rock needles, ZERO smooth cones!). */
    private static void drawVolcanicCragSpire(BufferBuilder b, double cx, double y0, double cz, double ang, double hMain, double sc, long seed, double[] uv, float[] col, float a) {
        Random rng = new Random(seed);
        double ix = -Math.cos(ang) * 0.32, iz = -Math.sin(ang) * 0.32;
        sculptedQuartzPrism(b, cx, y0, cz, ix, 1.0, iz, 1.15 * sc, hMain * 0.68, hMain * 0.32, 6, uv, col, a);
        for (int k = 0; k < 4; ++k) {
            double ka = ang + (k - 1.5) * 1.25 + (rng.nextDouble() - 0.5) * 0.4;
            double off = (0.75 + rng.nextDouble() * 0.95) * sc;
            double sh = hMain * (0.34 + rng.nextDouble() * 0.44);
            double sr = (0.52 + rng.nextDouble() * 0.45) * sc;
            sculptedQuartzPrism(b, cx + Math.cos(ka) * off, y0, cz + Math.sin(ka) * off,
                    ix * 0.8 + Math.cos(ka) * 0.18, 1.0, iz * 0.8 + Math.sin(ka) * 0.18, sr, sh * 0.66, sh * 0.34, 6, uv, col, a);
        }
    }

    /** Ruined Half-Collapsed Charred Forged-Iron Bastion Arch in the Volcanic Pit (stepped dark iron buttresses + collar bands!). */
    private static void drawRuinedIronArch(BufferBuilder b, double cx, double y0, double cz, double yaw, double sc, float[] iron, float[] basalt, float a) {
        double cos = Math.cos(yaw), sin = Math.sin(yaw), span = 2.8 * sc;
        for (int s = -1; s <= 1; s += 2) {
            double px = cx + s * span * cos, pz = cz + s * span * sin;
            drawFlatHexColumn(b, px, y0, pz, 1.05 * sc, 1.25 * sc, UV_STONE, basalt, a);
            texBeveledPlinth(b, px, y0 + 1.20 * sc, pz, 0.58 * sc, 0.58 * sc, 5.2 * sc, UV_IRON, iron, a);
            // Riveted iron structural reinforcement collar rings along the buttress pier
            texBox(b, px, y0 + 2.8 * sc, pz, 0.68 * sc, 0.16 * sc, 0.68 * sc, UV_IRON, iron, a);
            texBox(b, px, y0 + 4.8 * sc, pz, 0.68 * sc, 0.16 * sc, 0.68 * sc, UV_IRON, iron, a);
            texBox(b, px, y0 + 6.4 * sc, pz, 0.74 * sc, 0.22 * sc, 0.74 * sc, UV_STONE, basalt, a);
        }
        drawGothicArchTex(b, cx - span * cos, y0 + 6.4 * sc, cz - span * sin, cx + span * cos, y0 + 6.4 * sc, cz + span * sin,
                3.2 * sc, 0.36 * sc, 12, UV_IRON, iron, a);
    }

    /** 4-Legged Industrial-Gothic Iron Lattice Truss Tesla Tower + Stacked Ceramic Insulator Discs + Brass Coils + Collector Prongs! */
    private static void drawTeslaLatticeTower(BufferBuilder b, double cx, double y0, double cz, double h, double ang, double t,
            float[] slate, float[] iron, float[] brass, float[] quartz, float a) {
        // Heavy 2-tier storm-slate masonry foundation
        texBeveledPlinth(b, cx, y0, cz, 1.45, 1.45, 0.72, UV_SLATE, slate, a);
        texBeveledPlinth(b, cx, y0 + 0.70, cz, 1.15, 1.15, 0.48, UV_SLATE, slate, a);
        double legBotY = y0 + 1.12, legTopY = y0 + h * 0.76;
        double rBot = 0.96, rTop = 0.36;
        // 4 Angled Corner Iron Truss Legs + Horizontal Collars + Diagonal X-Bracing Struts!
        int tiers = 3;
        for (int c = 0; c < 4; ++c) {
            double ca = ang + c * Math.PI * 0.5 + 0.785, cn = ca + Math.PI * 0.5;
            orientedBeam(b, cx + Math.cos(ca) * rBot, legBotY, cz + Math.sin(ca) * rBot,
                    cx + Math.cos(ca) * rTop, legTopY, cz + Math.sin(ca) * rTop, 0.11, 0.11, UV_IRON, iron, a);
            for (int tr = 0; tr < tiers; ++tr) {
                double u0 = (double) tr / tiers, u1 = (double) (tr + 1) / tiers;
                double rr0 = rBot + (rTop - rBot) * u0, rr1 = rBot + (rTop - rBot) * u1;
                double ty0 = legBotY + (legTopY - legBotY) * u0, ty1 = legBotY + (legTopY - legBotY) * u1;
                // Horizontal truss collar + X-brace diagonal
                orientedBeam(b, cx + Math.cos(ca) * rr1, ty1, cz + Math.sin(ca) * rr1,
                        cx + Math.cos(cn) * rr1, ty1, cz + Math.sin(cn) * rr1, 0.08, 0.08, UV_IRON, iron, a);
                orientedBeam(b, cx + Math.cos(ca) * rr0, ty0, cz + Math.sin(ca) * rr0,
                        cx + Math.cos(cn) * rr1, ty1, cz + Math.sin(cn) * rr1, 0.06, 0.06, UV_IRON, iron, a);
            }
        }
        // Central conductor shaft + 4 Stacked Flared Dark Ceramic-Slate Insulator Discs!
        texTaperPillar(b, cx, legBotY, cz, 0.24, 0.18, h * 0.88, 10, UV_IRON, iron, a);
        for (int d = 0; d < 4; ++d) {
            double dy = legTopY + d * 0.48;
            double dr = 0.88 - d * 0.08;
            texTaperPillar(b, cx, dy, cz, dr, dr * 0.62, 0.22, 12, UV_SLATE, slate, a);
        }
        // 2 Machined Tarnished Brass Resonator Rings + 4 Curved Iron Collector Prongs + Crown Quartz Core!
        double crownY = y0 + h;
        drawMachinedArmillaryRing(b, cx, crownY - 1.15, cz, 1.38, 0.18, 0.08, 24, t * 0.04, 0.08, UV_BRASS, brass, a);
        drawMachinedArmillaryRing(b, cx, crownY - 2.05, cz, 1.64, 0.20, 0.09, 24, -t * 0.03, -0.06, UV_BRASS, brass, a);
        for (int p = 0; p < 4; ++p) {
            double pa = ang + p * Math.PI * 0.5;
            curvedHornOrFangTex(b, cx + Math.cos(pa) * 0.45, crownY - 0.85, cz + Math.sin(pa) * 0.45,
                    Math.cos(pa) * 0.9, 0.6, Math.sin(pa) * 0.9, Math.cos(pa) * 0.2, 1.0, Math.sin(pa) * 0.2,
                    1.55, 0.11, 0.02, 5, 6, UV_IRON, iron, a);
        }
        sculptedDiamondShard(b, cx, crownY + 0.42 + Math.sin(t * 0.14 + ang) * 0.14, cz, 0, 1, 0, 0.40, 1.05, UV_QUARTZ, quartz, a);
    }

    /** Bundled Fluted Gothic Cathedral Marble Pier (central shaft + 4 engaged colonnettes + tiered capital + outer flying buttress!). */
    private static void drawGothicBundledPier(BufferBuilder b, double cx, double y0, double cz, double h, int side,
            float[] marble, float[] stone, float[] brass, float a) {
        // 3-step octagonal masonry base plinth
        drawFlatHexColumn(b, cx, y0, cz, 1.24, 0.42, UV_MASONRY, stone, a);
        drawFlatHexColumn(b, cx, y0 + 0.40, cz, 1.02, 0.36, UV_MASONRY, stone, a);
        // Bundled Gothic pier: central veined Carrara marble shaft + 4 engaged side colonnettes!
        texTaperPillar(b, cx, y0 + 0.72, cz, 0.54, 0.48, Math.max(0.2, h - 1.15), 14, UV_MARBLE, marble, a);
        for (int k = 0; k < 4; ++k) {
            double ka = k * Math.PI * 0.5;
            texTaperPillar(b, cx + Math.cos(ka) * 0.48, y0 + 0.72, cz + Math.sin(ka) * 0.48, 0.19, 0.17, Math.max(0.2, h - 1.15), 8, UV_MARBLE, marble, a);
        }
        // Tiered carved antique bronze-gold Gothic capital molding
        texTaperPillar(b, cx, y0 + h - 0.48, cz, 0.54, 0.86, 0.36, 10, UV_BRASS, brass, a);
        texBox(b, cx, y0 + h + 0.04, cz, 1.04, 0.18, 1.04, UV_BRASS, brass, a);
        // Outer Flying Buttress pier & diagonal stone flyer arch bracing the cathedral wall!
        double bx = cx + side * 3.8;
        texBeveledPlinth(b, bx, y0, cz, 0.88, 0.88, h * 0.68, UV_MASONRY, stone, a);
        sculptedQuartzPrism(b, bx, y0 + h * 0.66, cz, 0, 1, 0, 0.62, 1.2, 1.4, 4, UV_MASONRY, stone, a);
        drawGothicArchTex(b, bx - side * 0.4, y0 + h * 0.56, cz, cx + side * 0.5, y0 + h * 0.86, cz, 1.1, 0.24, 8, UV_MASONRY, stone, a);
    }

    /** Double-Ribbed Pointed Gothic Vault Arch with pierced vertical tracery ribs & carved hanging keystone boss! */
    private static void drawGothicDoubleVault(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1,
            double apexH, float[] brass, float[] marble, float a) {
        drawGothicArchTex(b, x0, y0, z0, x1, y1, z1, apexH, 0.28, 16, UV_BRASS, brass, a);
        drawGothicArchTex(b, x0, y0 + 0.65, z0, x1, y1 + 0.65, z1, apexH + 0.45, 0.18, 16, UV_MARBLE, marble, a);
        // Pierced vertical Gothic tracery struts tying the inner & outer vault ribs together
        for (int k = 1; k <= 7; ++k) {
            double u = k / 8.0, d = Math.abs(u - 0.5) * 2.0;
            double px = x0 + (x1 - x0) * u, pz = z0 + (z1 - z0) * u;
            double yLo = y0 + apexH * (1.0 - Math.pow(d, 1.55));
            double yHi = y0 + 0.65 + (apexH + 0.45) * (1.0 - Math.pow(d, 1.55));
            texTaperPillar(b, px, yLo, pz, 0.09, 0.09, Math.max(0.2, yHi - yLo), 6, UV_BRASS, brass, a);
        }
        // Carved golden central keystone pendant at the pointed Gothic apex!
        sculptedDiamondShard(b, (x0 + x1) * 0.5, y0 + apexH - 0.28, (z0 + z1) * 0.5, 0, 1, 0, 0.42, 1.25, UV_BRASS, brass, a);
    }

    /** Irregular Multi-Tier Rocky Floating Sky Island with Hanging Rock Stalactites + Gnarled Mountain Bonsai Pine & Stone Arch! */
    private static void drawCraftedSkyIsland(BufferBuilder b, double cx, double y0, double cz, double sc, long seed, boolean withTree,
            float[] moss, float[] rock, float[] bark, float[] pine, float[] mason, float a) {
        Random rng = new Random(seed);
        // Multi-tier overlapping irregular mossy rock cliff ledges (ZERO flat rectangle + cone!)
        drawFlatHexColumn(b, cx, y0 - 0.45 * sc, cz, 2.25 * sc, 0.85 * sc, UV_MOSS, moss, a);
        drawFlatHexColumn(b, cx + 1.05 * sc, y0 - 0.72 * sc, cz + 0.65 * sc, 1.38 * sc, 0.75 * sc, UV_MOSS, moss, a);
        drawFlatHexColumn(b, cx - 1.10 * sc, y0 - 0.62 * sc, cz - 0.55 * sc, 1.48 * sc, 0.82 * sc, UV_MOSS, moss, a);
        // 5 Jagged Asymmetric Hanging Rock Stalactites underneath!
        sculptedQuartzPrism(b, cx, y0 - 0.35 * sc, cz, 0.06, -1.0, -0.05, 1.65 * sc, 1.6 * sc, 1.8 * sc, 6, UV_STONE, rock, a);
        for (int k = 0; k < 4; ++k) {
            double ka = k * Math.PI * 0.5 + rng.nextDouble() * 0.6;
            double off = (0.85 + rng.nextDouble() * 0.65) * sc;
            double len = (1.6 + rng.nextDouble() * 1.6) * sc;
            sculptedQuartzPrism(b, cx + Math.cos(ka) * off, y0 - 0.42 * sc, cz + Math.sin(ka) * off,
                    Math.cos(ka) * 0.14, -1.0, Math.sin(ka) * 0.14, (0.58 + rng.nextDouble() * 0.35) * sc, len * 0.55, len * 0.45, 6, UV_STONE, rock, a);
        }
        // Gnarled Mountain Bonsai Pine (twisted bark trunk + 3 layered tiered pine-needle pads!) OR Ruined Celadon Arch!
        if (withTree) {
            double tx = cx - 0.35 * sc, ty = y0 + 0.38 * sc, tz = cz + 0.15 * sc;
            curvedHornOrFangTex(b, tx, ty, tz, 0.35, 1.0, 0.12, -0.35, 0.85, 0.25, 2.6 * sc, 0.28 * sc, 0.09 * sc, 6, 6, UV_BARK, bark, a);
            drawFlatHexColumn(b, tx + 0.25 * sc, ty + 2.35 * sc, tz + 0.35 * sc, 1.45 * sc, 0.42 * sc, UV_PINE, pine, a);
            drawFlatHexColumn(b, tx - 0.65 * sc, ty + 1.85 * sc, tz - 0.15 * sc, 1.10 * sc, 0.36 * sc, UV_PINE, pine, a);
            drawFlatHexColumn(b, tx + 0.05 * sc, ty + 2.75 * sc, tz + 0.25 * sc, 0.92 * sc, 0.34 * sc, UV_PINE, pine, a);
        } else {
            double ay = y0 + 0.38 * sc;
            texTaperPillar(b, cx - 0.85 * sc, ay, cz, 0.24 * sc, 0.20 * sc, 2.2 * sc, 8, UV_MASONRY, mason, a);
            texTaperPillar(b, cx + 0.85 * sc, ay, cz, 0.24 * sc, 0.20 * sc, 1.7 * sc, 8, UV_MASONRY, mason, a);
            drawGothicArchTex(b, cx - 0.85 * sc, ay + 2.1 * sc, cz, cx + 0.55 * sc, ay + 2.3 * sc, cz, 0.8 * sc, 0.16 * sc, 6, UV_MASONRY, mason, a);
        }
    }

    /** 12-Column Organic Stepped Giant's Causeway Canyon Massif (stratified sandstone-basalt, ZERO bricks!). */
    private static void drawCyclopeanCausewayMassif(BufferBuilder b, double cx, double y0, double cz, double ang, long seed,
            double maxH, double ck, float[] sand, float[] rock, float a) {
        Random rng = new Random(seed);
        double rad = 1.05, sp = rad * 1.78;
        double cos = Math.cos(ang), sin = Math.sin(ang);
        double[][] layout = {
            {0,0,1.0}, {1,0,0.82}, {-1,0,0.78}, {0.5,0.866,0.70}, {-0.5,0.866,0.66}, {0.5,-0.866,0.62}, {-0.5,-0.866,0.58},
            {1.5,0.866,0.46}, {-1.5,0.866,0.42}, {0,1.732,0.38}, {1.5,-0.866,0.34}, {-1.5,-0.866,0.30}
        };
        for (int i = 0; i < layout.length; ++i) {
            double colK = Math.max(0.0, Math.min(1.0, (ck - (i % 6) * 0.05) / 0.65));
            if (colK <= 0.02) continue;
            double h = maxH * layout[i][2] * (0.85 + rng.nextDouble() * 0.28) * easeOutCubic(colK);
            double lx = layout[i][0] * sp, lz = layout[i][1] * sp;
            double px = cx + lx * cos - lz * sin, pz = cz + lx * sin + lz * cos;
            drawFlatHexColumn(b, px, y0, pz, rad, h, i % 3 == 0 ? UV_STONE : UV_SANDSTONE, i % 3 == 0 ? rock : sand, a);
        }
    }

    /** Ancient Cyclopean Carved Stone Trilithon Gateway standing in the Basalt Canyon! */
    private static void drawCyclopeanTrilithon(BufferBuilder b, double cx, double y0, double cz, double yaw, double sc, float[] mason, float[] brass, float a) {
        double cos = Math.cos(yaw), sin = Math.sin(yaw), span = 2.4 * sc, h = 6.2 * sc;
        for (int s = -1; s <= 1; s += 2) {
            double px = cx + s * span * cos, pz = cz + s * span * sin;
            texTaperPillar(b, px, y0, pz, 0.88 * sc, 0.68 * sc, h, 6, UV_MASONRY, mason, a);
            texBox(b, px, y0 + h * 0.5, pz, 0.78 * sc, 0.16 * sc, 0.78 * sc, UV_BRASS, brass, a);
        }
        orientedBeam(b, cx - span * 1.45 * cos, y0 + h + 0.45 * sc, cz - span * 1.45 * sin,
                cx + span * 1.45 * cos, y0 + h + 0.45 * sc, cz + span * 1.45 * sin, 0.58 * sc, 0.78 * sc, UV_MASONRY, mason, a);
    }

    /** Segmented Vertebral Ossuary Bone-Rib Arch (curving bone spine studded with protruding bony vertebra knuckles!). */
    private static void drawSegmentedBoneRib(BufferBuilder b, double x0, double y0, double z0, double ang, double len, double rBase, float[] bone, float a) {
        double ca = Math.cos(ang), sa = Math.sin(ang);
        curvedHornOrFangTex(b, x0, y0, z0, -ca * 0.30, 1.0, -sa * 0.30, -ca * 1.05, 0.18, -sa * 1.05, len, rBase, rBase * 0.12, 10, 8, UV_BONE, bone, a);
        // 6 Protruding bony vertebra joint knuckles along the curved spine!
        Vec3d t0 = new Vec3d(-ca * 0.30, 1.0, -sa * 0.30).normalize();
        Vec3d t1 = new Vec3d(-ca * 1.05, 0.18, -sa * 1.05).normalize();
        Vec3d cur = new Vec3d(x0, y0, z0);
        int segs = 10;
        double step = len / segs;
        for (int s = 1; s <= segs; ++s) {
            double u = (double) s / segs;
            Vec3d d = new Vec3d(t0.x * (1 - u) + t1.x * u, t0.y * (1 - u) + t1.y * u, t0.z * (1 - u) + t1.z * u).normalize();
            cur = cur.add(d.scale(step));
            if (s <= 7 && s % 2 == 1) {
                double kr = rBase * (1.0 - u * 0.72) * 1.38;
                sculptedDiamondShard(b, cur.x, cur.y, cur.z, d.x, d.y, d.z, kr, kr * 1.25, UV_BONE, bone, a);
            }
        }
    }

    /** True 3-Level Organic Branching Gnarled Deadwood Tree with EXACT spine attachment (ZERO floating branches!). */
    private static void drawBranchingDeadwoodTree(BufferBuilder b, double sx, double y0, double sz, double ang, double h, long seed, float[] bark, float a) {
        Random rng = new Random(seed);
        // 1) 4 Flared Gnarled Root Buttresses clutching the dark marsh floor
        for (int rt = 0; rt < 4; ++rt) {
            double ra = rt * Math.PI * 0.5 + rng.nextDouble() * 0.6;
            curvedHornOrFangTex(b, sx, y0 + h * 0.16, sz, Math.cos(ra) * 0.6, -0.9, Math.sin(ra) * 0.6,
                    Math.cos(ra) * 1.2, -0.25, Math.sin(ra) * 1.2, 1.8 + rng.nextDouble() * 1.1, 0.30, 0.06, 4, 6, UV_BARK, bark, a);
        }
        // 2) Crooked Gnarled Tapering Trunk + compute EXACT spine vertices for zero-gap limb joints!
        double lx = (rng.nextDouble() - 0.5) * 0.42, lz = (rng.nextDouble() - 0.5) * 0.42;
        double dx1 = -Math.cos(ang) * 0.40 + (rng.nextDouble() - 0.5) * 0.22;
        double dz1 = -Math.sin(ang) * 0.40 + (rng.nextDouble() - 0.5) * 0.22;
        curvedHornOrFangTex(b, sx, y0, sz, lx, 1.0, lz, dx1, 0.88, dz1, h, 0.62, 0.13, 8, 8, UV_BARK, bark, a);
        Vec3d t0 = new Vec3d(lx, 1.0, lz).normalize(), t1 = new Vec3d(dx1, 0.88, dz1).normalize();
        Vec3d[] trunkSpine = new Vec3d[9];
        trunkSpine[0] = new Vec3d(sx, y0, sz);
        double tStep = h / 8.0;
        for (int s = 1; s <= 8; ++s) {
            double u = s / 8.0;
            Vec3d d = new Vec3d(t0.x * (1 - u) + t1.x * u, t0.y * (1 - u) + t1.y * u, t0.z * (1 - u) + t1.z * u).normalize();
            trunkSpine[s] = trunkSpine[s - 1].add(d.scale(tStep));
        }
        // 3) 5 Primary Crooked Limbs attached directly to trunkSpine[4..8], each splitting into 2 exact-joint secondary twigs!
        for (int br = 0; br < 5; ++br) {
            Vec3d base = trunkSpine[Math.min(8, 4 + br)];
            double ba = ang + Math.PI + (br - 2.0) * 1.18 + (rng.nextDouble() - 0.5) * 0.4;
            double bLen = (2.8 + rng.nextDouble() * 2.4) * Math.min(1.0, h / 7.0);
            Vec3d bd0 = new Vec3d(Math.cos(ba) * 0.78, 0.68, Math.sin(ba) * 0.78).normalize();
            Vec3d bd1 = new Vec3d(Math.cos(ba + 0.35) * 1.15, 0.22 + rng.nextDouble() * 0.3, Math.sin(ba + 0.35) * 1.15).normalize();
            curvedHornOrFangTex(b, base.x, base.y, base.z, bd0.x, bd0.y, bd0.z, bd1.x, bd1.y, bd1.z, bLen, 0.19, 0.04, 5, 6, UV_BARK, bark, a);
            // Exact integrated midpoint along the parent bough so secondary twigs NEVER float!
            Vec3d midPt = base;
            double bStep = bLen / 5.0;
            for (int s = 1; s <= 3; ++s) {
                double u = s / 5.0;
                Vec3d d = new Vec3d(bd0.x * (1 - u) + bd1.x * u, bd0.y * (1 - u) + bd1.y * u, bd0.z * (1 - u) + bd1.z * u).normalize();
                midPt = midPt.add(d.scale(bStep));
            }
            for (int tw = -1; tw <= 1; tw += 2) {
                double ta = ba + tw * (0.55 + rng.nextDouble() * 0.35);
                curvedHornOrFangTex(b, midPt.x, midPt.y, midPt.z, Math.cos(ta) * 0.85, 0.72, Math.sin(ta) * 0.85,
                        Math.cos(ta) * 1.1, 0.95, Math.sin(ta) * 1.1, bLen * 0.56, 0.085, 0.015, 4, 5, UV_BARK, bark, a);
            }
        }
    }

    /** Weathered Tilted Ancient Gravestones, Broken Celtic Crosses & Crooked Wrought-Iron Cemetery Fence Posts! */
    private static void drawGothicGraveProp(BufferBuilder b, double cx, double y0, double cz, double yaw, int kind, float[] stone, float[] iron, float a) {
        double cos = Math.cos(yaw), sin = Math.sin(yaw);
        if (kind == 0) {
            // Tilted weathered Gothic arched stone headstone + stepped base
            texBeveledPlinth(b, cx, y0, cz, 0.56, 0.34, 0.24, UV_MASONRY, stone, a);
            orientedBeam(b, cx, y0 + 0.20, cz, cx + 0.16 * cos, y0 + 1.55, cz + 0.16 * sin, 0.13, 0.42, UV_MASONRY, stone, a);
            orientedBeam(b, cx + 0.16 * cos, y0 + 1.52, cz + 0.16 * sin, cx + 0.20 * cos, y0 + 1.82, cz + 0.20 * sin, 0.11, 0.28, UV_MASONRY, stone, a);
        } else if (kind == 1) {
            // Ancient Gothic Stone Cross with ring halo
            texBeveledPlinth(b, cx, y0, cz, 0.52, 0.52, 0.32, UV_MASONRY, stone, a);
            texTaperPillar(b, cx, y0 + 0.30, cz, 0.20, 0.16, 2.35, 6, UV_MASONRY, stone, a);
            orientedBeam(b, cx - 0.78 * cos, y0 + 1.82, cz - 0.78 * sin, cx + 0.78 * cos, y0 + 1.82, cz + 0.78 * sin, 0.16, 0.14, UV_MASONRY, stone, a);
        } else {
            // Crooked wrought-iron cemetery fence section (3 spiked iron pickets + rails)
            for (int p = -1; p <= 1; ++p) {
                double px = cx + p * 0.65 * cos, pz = cz + p * 0.65 * sin;
                texTaperPillar(b, px, y0, pz, 0.07, 0.05, 1.95 + (p == 0 ? 0.35 : 0.0), 6, UV_IRON, iron, a);
            }
            orientedBeam(b, cx - 0.85 * cos, y0 + 1.45, cz - 0.85 * sin, cx + 0.85 * cos, y0 + 1.45, cz + 0.85 * sin, 0.06, 0.06, UV_IRON, iron, a);
        }
    }

    /** Organic 6-segment catenary-sagging alpha-cutout cobweb drape between two 3D ribs (NO rigid straight top edge!). */
    private static void drawWebCurtain(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1,
            double dropH, double sag, float r, float g, float bl, float a) {
        int segs = 6;
        for (int i = 0; i < segs; ++i) {
            double u0 = (double) i / segs, u1 = (double) (i + 1) / segs;
            double sx0 = x0 + (x1 - x0) * u0, sy0 = y0 + (y1 - y0) * u0 - 4.0 * u0 * (1.0 - u0) * sag, sz0 = z0 + (z1 - z0) * u0;
            double sx1 = x0 + (x1 - x0) * u1, sy1 = y0 + (y1 - y0) * u1 - 4.0 * u1 * (1.0 - u1) * sag, sz1 = z0 + (z1 - z0) * u1;
            b.pos(sx0, sy0, sz0).tex(u0, 0.0).color(r, g, bl, a).endVertex();
            b.pos(sx1, sy1, sz1).tex(u1, 0.0).color(r, g, bl, a).endVertex();
            b.pos(sx1, sy1 - dropH, sz1).tex(u1, 1.0).color(r, g, bl, a).endVertex();
            b.pos(sx0, sy0 - dropH, sz0).tex(u0, 1.0).color(r, g, bl, a).endVertex();
        }
    }

    private static void drawFacingBillboard(BufferBuilder b, double px, double py, double pz, Vec3d cam,
            double hw, double hh, float r, float g, float bl, float a) {
        double dx = cam.x - px, dz = cam.z - pz;
        double len = Math.sqrt(dx * dx + dz * dz);
        double rx = len > 1e-4 ? -dz / len : 1.0, rz = len > 1e-4 ? dx / len : 0.0;
        b.pos(px - rx * hw, py - hh, pz - rz * hw).tex(0, 1).color(r, g, bl, a).endVertex();
        b.pos(px + rx * hw, py - hh, pz + rz * hw).tex(1, 1).color(r, g, bl, a).endVertex();
        b.pos(px + rx * hw, py + hh, pz + rz * hw).tex(1, 0).color(r, g, bl, a).endVertex();
        b.pos(px - rx * hw, py + hh, pz - rz * hw).tex(0, 0).color(r, g, bl, a).endVertex();
    }

    // ==================== LOW-LEVEL SCULPTED PRIMITIVES ====================

    private static void drawFlatHexColumn(BufferBuilder b, double px, double y0, double pz, double rad, double h, double[] uv, float[] col, float a) {
        texTaperPillar(b, px, y0, pz, rad, rad * 0.95, h, 6, uv, col, a);
        double topY = y0 + h, tr = rad * 0.95;
        for (int s = 0; s < 6; ++s) {
            double a0 = 2.0 * Math.PI * s / 6.0, a1 = 2.0 * Math.PI * (s + 1) / 6.0;
            texQuadNrm(b, px, topY, pz, px + Math.cos(a0) * tr, topY, pz + Math.sin(a0) * tr,
                    px + Math.cos(a1) * tr, topY, pz + Math.sin(a1) * tr, px, topY, pz,
                    uv[0], uv[1], uv[2], uv[3], 0f, 1f, 0f, col[0] * 1.05f, col[1] * 1.04f, col[2] * 1.02f, a);
        }
    }

    private static void orientedBeam(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1,
            double hy, double hw, double[] uv, float[] col, float a) {
        Vec3d p0 = new Vec3d(x0, y0, z0), p1 = new Vec3d(x1, y1, z1), dir = p1.subtract(p0).normalize();
        Vec3d side = dir.crossProduct(new Vec3d(0, 1, 0));
        if (side.lengthSquared() < 1e-4) side = dir.crossProduct(new Vec3d(1, 0, 0));
        side = side.normalize();
        Vec3d up = side.crossProduct(dir).normalize().scale(hy);
        side = side.scale(hw);
        Vec3d a0 = p0.subtract(side).subtract(up), b0 = p0.add(side).subtract(up), c0 = p0.add(side).add(up), d0 = p0.subtract(side).add(up);
        Vec3d a1 = p1.subtract(side).subtract(up), b1 = p1.add(side).subtract(up), c1 = p1.add(side).add(up), d1 = p1.subtract(side).add(up);
        texQuadAutoNrm(b, d0.x, d0.y, d0.z, c0.x, c0.y, c0.z, c1.x, c1.y, c1.z, d1.x, d1.y, d1.z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
        texQuadAutoNrm(b, a0.x, a0.y, a0.z, a1.x, a1.y, a1.z, b1.x, b1.y, b1.z, b0.x, b0.y, b0.z, uv[0], uv[1], uv[2], uv[3], col[0] * 0.85f, col[1] * 0.85f, col[2] * 0.85f, a);
        texQuadAutoNrm(b, b0.x, b0.y, b0.z, c0.x, c0.y, c0.z, c1.x, c1.y, c1.z, b1.x, b1.y, b1.z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
        texQuadAutoNrm(b, a0.x, a0.y, a0.z, a1.x, a1.y, a1.z, d1.x, d1.y, d1.z, d0.x, d0.y, d0.z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
        // End caps so angled struts, lintels & gravestones are solid sealed geometry!
        texQuadAutoNrm(b, a0.x, a0.y, a0.z, b0.x, b0.y, b0.z, c0.x, c0.y, c0.z, d0.x, d0.y, d0.z, uv[0], uv[1], uv[2], uv[3], col[0] * 0.90f, col[1] * 0.90f, col[2] * 0.90f, a);
        texQuadAutoNrm(b, d1.x, d1.y, d1.z, c1.x, c1.y, c1.z, b1.x, b1.y, b1.z, a1.x, a1.y, a1.z, uv[0], uv[1], uv[2], uv[3], col[0] * 1.04f, col[1] * 1.04f, col[2] * 1.02f, a);
    }

    private static void drawForgedChain(BufferBuilder b, double x0, double y0, double z0,
            double x1, double y1, double z1, double sag, double linkStep, double linkRad, double[] uv, float[] col, float a) {
        double totalLen = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        int links = Math.max(4, Math.min(24, (int) (totalLen / Math.max(0.4, linkStep))));
        for (int i = 0; i < links; ++i) {
            double u0 = (double) i / links, u1 = (double) (i + 1) / links, um = (u0 + u1) * 0.5;
            Vec3d c = new Vec3d(x0 + (x1 - x0) * um, y0 + (y1 - y0) * um - 4.0 * um * (1 - um) * sag, z0 + (z1 - z0) * um);
            Vec3d p0 = new Vec3d(x0 + (x1 - x0) * u0, y0 + (y1 - y0) * u0 - 4.0 * u0 * (1 - u0) * sag, z0 + (z1 - z0) * u0);
            Vec3d p1 = new Vec3d(x0 + (x1 - x0) * u1, y0 + (y1 - y0) * u1 - 4.0 * u1 * (1 - u1) * sag, z0 + (z1 - z0) * u1);
            Vec3d ax = p1.subtract(p0).normalize(), rx = ax.crossProduct(new Vec3d(0, 1, 0));
            if (rx.lengthSquared() < 1e-4) rx = new Vec3d(1, 0, 0);
            rx = rx.normalize();
            Vec3d ry = ax.crossProduct(rx).normalize(), pw = (i % 2 == 0) ? rx : ry, pn = (i % 2 == 0) ? ry : rx;
            double hl = linkStep * 0.64, thick = linkRad * 0.36;
            Vec3d[] ring = new Vec3d[8];
            for (int k = 0; k < 8; ++k) {
                double th = 2.0 * Math.PI * k / 8.0;
                ring[k] = c.add(ax.scale(Math.cos(th) * hl)).add(pw.scale(Math.sin(th) * linkRad));
            }
            for (int k = 0; k < 8; ++k) {
                Vec3d s0 = ring[k], s1 = ring[(k + 1) % 8];
                Vec3d out = s0.add(s1).scale(0.5).subtract(c).normalize().scale(thick), dn = pn.scale(thick);
                Vec3d v0 = s0.add(out), v1 = s1.add(out), v2 = s1.subtract(out), v3 = s0.subtract(out);
                texQuadAutoNrm(b, v0.x + dn.x, v0.y + dn.y, v0.z + dn.z, v1.x + dn.x, v1.y + dn.y, v1.z + dn.z, v2.x + dn.x, v2.y + dn.y, v2.z + dn.z, v3.x + dn.x, v3.y + dn.y, v3.z + dn.z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
                texQuadAutoNrm(b, v0.x - dn.x, v0.y - dn.y, v0.z - dn.z, v3.x - dn.x, v3.y - dn.y, v3.z - dn.z, v2.x - dn.x, v2.y - dn.y, v2.z - dn.z, v1.x - dn.x, v1.y - dn.y, v1.z - dn.z, uv[0], uv[1], uv[2], uv[3], col[0] * 0.85f, col[1] * 0.85f, col[2] * 0.85f, a);
                texQuadAutoNrm(b, v0.x - dn.x, v0.y - dn.y, v0.z - dn.z, v1.x - dn.x, v1.y - dn.y, v1.z - dn.z, v1.x + dn.x, v1.y + dn.y, v1.z + dn.z, v0.x + dn.x, v0.y + dn.y, v0.z + dn.z, uv[0], uv[1], uv[2], uv[3], col[0] * 1.06f, col[1] * 1.04f, col[2], a);
            }
        }
    }

    private static void drawGothicArchTex(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1,
            double apexH, double rTube, int segs, double[] uv, float[] col, float a) {
        Vec3d[] pts = new Vec3d[segs + 1];
        for (int i = 0; i <= segs; ++i) {
            double u = (double) i / segs, d = Math.abs(u - 0.5) * 2.0;
            pts[i] = new Vec3d(x0 + (x1 - x0) * u, y0 + (y1 - y0) * u + apexH * (1.0 - Math.pow(d, 1.55)), z0 + (z1 - z0) * u);
        }
        drawTubeTex(b, pts, rTube, 6, uv, col, a);
    }

    private static void drawSaggingRopeTex(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1,
            double sag, double rMid, int segs, double[] uv, float[] col, float a) {
        Vec3d[] pts = new Vec3d[segs + 1];
        for (int i = 0; i <= segs; ++i) {
            double u = (double) i / segs;
            pts[i] = new Vec3d(x0 + (x1 - x0) * u, y0 + (y1 - y0) * u - 4.0 * u * (1.0 - u) * sag, z0 + (z1 - z0) * u);
        }
        drawTubeTex(b, pts, rMid, 6, uv, col, a);
    }

    private static void drawTubeTex(BufferBuilder b, Vec3d[] pts, double rt, int sides, double[] uv, float[] col, float a) {
        double uSpan = uv[2] - uv[0], vSpan = uv[3] - uv[1];
        for (int i = 0; i < pts.length - 1; ++i) {
            Vec3d ax = pts[i + 1].subtract(pts[i]).normalize(), rx = ax.crossProduct(new Vec3d(0, 1, 0));
            if (rx.lengthSquared() < 1e-4) rx = new Vec3d(1, 0, 0);
            rx = rx.normalize();
            Vec3d ry = ax.crossProduct(rx).normalize();
            double tv0 = uv[1] + vSpan * ((double) i / (pts.length - 1)), tv1 = uv[1] + vSpan * ((double) (i + 1) / (pts.length - 1));
            for (int k = 0; k < sides; ++k) {
                double a0 = 2.0 * Math.PI * k / sides, a1 = 2.0 * Math.PI * (k + 1) / sides;
                Vec3d n0 = rx.scale(Math.cos(a0)).add(ry.scale(Math.sin(a0))), n1 = rx.scale(Math.cos(a1)).add(ry.scale(Math.sin(a1)));
                Vec3d v00 = pts[i].add(n0.scale(rt)), v10 = pts[i].add(n1.scale(rt)), v11 = pts[i + 1].add(n1.scale(rt)), v01 = pts[i + 1].add(n0.scale(rt));
                double tu0 = uv[0] + uSpan * ((double) k / sides), tu1 = uv[0] + uSpan * ((double) (k + 1) / sides);
                b.pos(v00.x, v00.y, v00.z).tex(tu0, tv0).color(col[0], col[1], col[2], a).normal((float) n0.x, (float) n0.y, (float) n0.z).endVertex();
                b.pos(v10.x, v10.y, v10.z).tex(tu1, tv0).color(col[0], col[1], col[2], a).normal((float) n1.x, (float) n1.y, (float) n1.z).endVertex();
                b.pos(v11.x, v11.y, v11.z).tex(tu1, tv1).color(col[0], col[1], col[2], a).normal((float) n1.x, (float) n1.y, (float) n1.z).endVertex();
                b.pos(v01.x, v01.y, v01.z).tex(tu0, tv1).color(col[0], col[1], col[2], a).normal((float) n0.x, (float) n0.y, (float) n0.z).endVertex();
            }
        }
    }

    private static void draw3DTorusRingTex(BufferBuilder b, double cx, double cy, double cz,
            double R, double rTube, int majorSegs, int minorSegs, double rotY, double tiltX, double[] uv, float[] col, float a) {
        double ct = Math.cos(tiltX), st = Math.sin(tiltX), cyr = Math.cos(rotY), syr = Math.sin(rotY);
        for (int i = 0; i < majorSegs; ++i) {
            double u0 = 2.0 * Math.PI * i / majorSegs, u1 = 2.0 * Math.PI * (i + 1) / majorSegs;
            for (int j = 0; j < minorSegs; ++j) {
                double v0 = 2.0 * Math.PI * j / minorSegs, v1 = 2.0 * Math.PI * (j + 1) / minorSegs;
                Vec3d p00 = torusPt(cx, cy, cz, R, rTube, u0, v0, ct, st, cyr, syr);
                Vec3d p10 = torusPt(cx, cy, cz, R, rTube, u1, v0, ct, st, cyr, syr);
                Vec3d p11 = torusPt(cx, cy, cz, R, rTube, u1, v1, ct, st, cyr, syr);
                Vec3d p01 = torusPt(cx, cy, cz, R, rTube, u0, v1, ct, st, cyr, syr);
                texQuadAutoNrm(b, p00.x, p00.y, p00.z, p10.x, p10.y, p10.z, p11.x, p11.y, p11.z, p01.x, p01.y, p01.z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
            }
        }
    }
    private static Vec3d torusPt(double cx, double cy, double cz, double R, double r, double u, double v, double ct, double st, double cyr, double syr) {
        double rr = R + r * Math.cos(v), x = rr * Math.cos(u), y = r * Math.sin(v), z = rr * Math.sin(u);
        double y1 = y * ct - z * st, z1 = y * st + z * ct;
        return new Vec3d(cx + x * cyr + z1 * syr, cy + y1, cz - x * syr + z1 * cyr);
    }

    private static void sculptedDiamondShard(BufferBuilder b, double cx, double cy, double cz,
            double dx, double dy, double dz, double rad, double len, double[] uv, float[] col, float a) {
        Vec3d dir = new Vec3d(dx, dy, dz).normalize(), ref = Math.abs(dir.y) > 0.92 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d u = dir.crossProduct(ref).normalize(), v = dir.crossProduct(u).normalize();
        Vec3d top = new Vec3d(cx, cy, cz).add(dir.scale(len * 0.56)), bot = new Vec3d(cx, cy, cz).subtract(dir.scale(len * 0.44)), mid = new Vec3d(cx, cy, cz).add(dir.scale(len * 0.08));
        Vec3d[] ring = new Vec3d[6];
        for (int i = 0; i < 6; ++i) {
            double ang = 2.0 * Math.PI * i / 6.0, asym = (i % 2 == 0) ? 1.15 : 0.72;
            ring[i] = mid.add(u.scale(Math.cos(ang) * rad * asym)).add(v.scale(Math.sin(ang) * rad * asym));
        }
        for (int i = 0; i < 6; ++i) {
            int in = (i + 1) % 6;
            texQuadAutoNrm(b, ring[i].x, ring[i].y, ring[i].z, ring[in].x, ring[in].y, ring[in].z, top.x, top.y, top.z, top.x, top.y, top.z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
            texQuadAutoNrm(b, ring[in].x, ring[in].y, ring[in].z, ring[i].x, ring[i].y, ring[i].z, bot.x, bot.y, bot.z, bot.x, bot.y, bot.z, uv[0], uv[1], uv[2], uv[3], col[0] * 0.84f, col[1] * 0.84f, col[2] * 0.86f, a);
        }
    }

    private static void drawCosmicRibbon3D(BufferBuilder b, double cx, double cy, double cz,
            double rad, double tilt, double phase, double halfH, int segs, float[] cEdge, float[] cCore, float a) {
        double ct = Math.cos(tilt), st = Math.sin(tilt);
        for (int i = 0; i < segs; ++i) {
            double u0 = (double) i / segs, u1 = (double) (i + 1) / segs;
            double a0 = phase + u0 * Math.PI * 1.65, a1 = phase + u1 * Math.PI * 1.65;
            float env0 = (float) Math.sin(u0 * Math.PI), env1 = (float) Math.sin(u1 * Math.PI);
            double r0 = rad * (1.0 + 0.14 * Math.sin(a0 * 2.0 + phase)), r1 = rad * (1.0 + 0.14 * Math.sin(a1 * 2.0 + phase));
            double lx0 = Math.cos(a0) * r0, lz0 = Math.sin(a0) * r0, ly0 = Math.sin(a0 * 2.0) * 1.5;
            double lx1 = Math.cos(a1) * r1, lz1 = Math.sin(a1) * r1, ly1 = Math.sin(a1 * 2.0) * 1.5;
            double x0 = cx + lx0, y0 = cy + ly0 * ct - lz0 * st, z0 = cz + ly0 * st + lz0 * ct;
            double x1 = cx + lx1, y1 = cy + ly1 * ct - lz1 * st, z1 = cz + ly1 * st + lz1 * ct;
            double h0 = halfH * env0, h1 = halfH * env1;
            b.pos(x0, y0 - h0, z0).color(cEdge[0], cEdge[1], cEdge[2], 0.0f).endVertex();
            b.pos(x1, y1 - h1, z1).color(cEdge[0], cEdge[1], cEdge[2], 0.0f).endVertex();
            b.pos(x1, y1, z1).color(cCore[0], cCore[1], cCore[2], a * env1).endVertex();
            b.pos(x0, y0, z0).color(cCore[0], cCore[1], cCore[2], a * env0).endVertex();
            b.pos(x0, y0, z0).color(cCore[0], cCore[1], cCore[2], a * env0).endVertex();
            b.pos(x1, y1, z1).color(cCore[0], cCore[1], cCore[2], a * env1).endVertex();
            b.pos(x1, y1 + h1, z1).color(cEdge[0], cEdge[1], cEdge[2], 0.0f).endVertex();
            b.pos(x0, y0 + h0, z0).color(cEdge[0], cEdge[1], cEdge[2], 0.0f).endVertex();
        }
    }

    private static void texHighPolyPagodaRoof(BufferBuilder b, double cx, double yBase, double cz,
            double rx, double rz, double h, double flare, int uSegs, int vSegs, double[] uv, float[] col, float a) {
        double u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        for (int face = 0; face < 4; ++face) {
            for (int iv = 0; iv < vSegs; ++iv) {
                double t0 = (double) iv / vSegs, t1 = (double) (iv + 1) / vSegs;
                double tv0 = v1 - (v1 - v0) * t0, tv1 = v1 - (v1 - v0) * t1;
                for (int iu = 0; iu < uSegs; ++iu) {
                    double s0 = -1.0 + 2.0 * iu / uSegs, s1 = -1.0 + 2.0 * (iu + 1) / uSegs;
                    double tu0 = u0 + (u1 - u0) * ((double) iu / uSegs), tu1 = u0 + (u1 - u0) * ((double) (iu + 1) / uSegs);
                    Vec3d p00 = roofPt(cx, yBase, cz, rx, rz, h, flare, face, s0, t0);
                    Vec3d p10 = roofPt(cx, yBase, cz, rx, rz, h, flare, face, s1, t0);
                    Vec3d p11 = roofPt(cx, yBase, cz, rx, rz, h, flare, face, s1, t1);
                    Vec3d p01 = roofPt(cx, yBase, cz, rx, rz, h, flare, face, s0, t1);
                    texQuadAutoNrm(b, p00.x, p00.y, p00.z, p10.x, p10.y, p10.z, p11.x, p11.y, p11.z, p01.x, p01.y, p01.z, tu0, tv0, tu1, tv1, col[0], col[1], col[2], a);
                }
            }
        }
    }
    private static Vec3d roofPt(double cx, double yBase, double cz, double rx, double rz, double h, double flare, int face, double s, double t) {
        double shrink = 1.0 - 0.58 * t, sx = rx * shrink, sz = rz * shrink;
        double y = yBase + h * (t * t * 0.74 + t * 0.26) + flare * Math.pow(1.0 - t, 2.2) * (0.25 + 0.75 * s * s);
        double lx = (face == 0) ? s * sx : ((face == 1) ? -s * sx : ((face == 2) ? -sx : sx));
        double lz = (face == 0) ? sz : ((face == 1) ? -sz : ((face == 2) ? s * sz : -s * sz));
        return new Vec3d(cx + lx, y, cz + lz);
    }

    private static void curvedHornOrFangTex(BufferBuilder b, double x0, double y0, double z0,
            double d0x, double d0y, double d0z, double d1x, double d1y, double d1z,
            double len, double rBase, double rTip, int segs, int sides, double[] uv, float[] col, float a) {
        Vec3d t0 = new Vec3d(d0x, d0y, d0z).normalize(), t1 = new Vec3d(d1x, d1y, d1z).normalize();
        Vec3d[] spine = new Vec3d[segs + 1], tangs = new Vec3d[segs + 1];
        spine[0] = new Vec3d(x0, y0, z0); tangs[0] = t0;
        double step = len / segs;
        for (int s = 1; s <= segs; ++s) {
            double u = (double) s / segs;
            Vec3d d = new Vec3d(t0.x * (1 - u) + t1.x * u, t0.y * (1 - u) + t1.y * u, t0.z * (1 - u) + t1.z * u).normalize();
            spine[s] = spine[s - 1].add(d.scale(step)); tangs[s] = d;
        }
        double uSpan = uv[2] - uv[0], vSpan = uv[3] - uv[1];
        for (int s = 0; s < segs; ++s) {
            double f0 = (double) s / segs, f1 = (double) (s + 1) / segs;
            double rad0 = rBase + (rTip - rBase) * Math.pow(f0, 0.85), rad1 = rBase + (rTip - rBase) * Math.pow(f1, 0.85);
            Vec3d rx0 = tangs[s].crossProduct(new Vec3d(0, 1, 0)); if (rx0.lengthSquared() < 1e-4) rx0 = new Vec3d(1, 0, 0);
            rx0 = rx0.normalize(); Vec3d ry0 = tangs[s].crossProduct(rx0).normalize();
            Vec3d rx1 = tangs[s + 1].crossProduct(new Vec3d(0, 1, 0)); if (rx1.lengthSquared() < 1e-4) rx1 = new Vec3d(1, 0, 0);
            rx1 = rx1.normalize(); Vec3d ry1 = tangs[s + 1].crossProduct(rx1).normalize();
            double tv0 = uv[3] - vSpan * f0, tv1 = uv[3] - vSpan * f1;
            for (int i = 0; i < sides; ++i) {
                double a0 = 2.0 * Math.PI * i / sides, a1 = 2.0 * Math.PI * (i + 1) / sides;
                Vec3d n00 = rx0.scale(Math.cos(a0)).add(ry0.scale(Math.sin(a0))), n10 = rx0.scale(Math.cos(a1)).add(ry0.scale(Math.sin(a1)));
                Vec3d n11 = rx1.scale(Math.cos(a1)).add(ry1.scale(Math.sin(a1))), n01 = rx1.scale(Math.cos(a0)).add(ry1.scale(Math.sin(a0)));
                Vec3d v00 = spine[s].add(n00.scale(rad0)), v10 = spine[s].add(n10.scale(rad0)), v11 = spine[s + 1].add(n11.scale(rad1)), v01 = spine[s + 1].add(n01.scale(rad1));
                double tu0 = uv[0] + uSpan * ((double) i / sides), tu1 = uv[0] + uSpan * ((double) (i + 1) / sides);
                b.pos(v00.x, v00.y, v00.z).tex(tu0, tv0).color(col[0], col[1], col[2], a).normal((float) n00.x, (float) n00.y, (float) n00.z).endVertex();
                b.pos(v10.x, v10.y, v10.z).tex(tu1, tv0).color(col[0], col[1], col[2], a).normal((float) n10.x, (float) n10.y, (float) n10.z).endVertex();
                b.pos(v11.x, v11.y, v11.z).tex(tu1, tv1).color(col[0], col[1], col[2], a).normal((float) n11.x, (float) n11.y, (float) n11.z).endVertex();
                b.pos(v01.x, v01.y, v01.z).tex(tu0, tv1).color(col[0], col[1], col[2], a).normal((float) n01.x, (float) n01.y, (float) n01.z).endVertex();
            }
        }
    }

    private static void sculptedAsymmetricCrystalCliff(BufferBuilder b, double cx, double y0, double cz,
            double ang, double hMain, double leanIn, double scaleR, long seed, double[] uv, float[] col1, float[] col2, float a) {
        Random cr = new Random(seed);
        sculptedQuartzPrism(b, cx, y0, cz, -Math.cos(ang) * leanIn, 1.0, -Math.sin(ang) * leanIn, 0.96 * scaleR, hMain * 0.74, hMain * 0.26, 6, uv, col1, a);
        for (int k = 0; k < 6; ++k) {
            double ka = ang + (cr.nextDouble() - 0.5) * 4.8, tilt = 0.16 + cr.nextDouble() * 0.42;
            double sh = hMain * (0.28 + cr.nextDouble() * 0.48), sr = (0.36 + cr.nextDouble() * 0.42) * scaleR, off = 0.55 + cr.nextDouble() * 1.25;
            sculptedQuartzPrism(b, cx + Math.cos(ka) * off, y0, cz + Math.sin(ka) * off,
                    Math.cos(ka) * Math.sin(tilt), Math.cos(tilt), Math.sin(ka) * Math.sin(tilt), sr, sh * 0.70, sh * 0.30, 6, uv, k % 2 == 0 ? col2 : col1, a);
        }
    }

    private static void sculptedQuartzPrism(BufferBuilder b, double x0, double y0, double z0,
            double dx, double dy, double dz, double rad, double hShaft, double hTip, int sides, double[] uv, float[] col, float a) {
        Vec3d ax = new Vec3d(dx, dy, dz).normalize(), rx = ax.crossProduct(new Vec3d(0, 1, 0));
        if (rx.lengthSquared() < 1e-4) rx = new Vec3d(1, 0, 0);
        rx = rx.normalize(); Vec3d ry = ax.crossProduct(rx).normalize();
        Vec3d base = new Vec3d(x0, y0, z0), shoulder = base.add(ax.scale(hShaft)), apex = shoulder.add(ax.scale(hTip));
        double uSpan = uv[2] - uv[0];
        for (int i = 0; i < sides; ++i) {
            double a0 = 2.0 * Math.PI * i / sides, a1 = 2.0 * Math.PI * (i + 1) / sides;
            Vec3d d0 = rx.scale(Math.cos(a0)).add(ry.scale(Math.sin(a0))), d1 = rx.scale(Math.cos(a1)).add(ry.scale(Math.sin(a1)));
            double tu0 = uv[0] + uSpan * ((double) i / sides), tu1 = uv[0] + uSpan * ((double) (i + 1) / sides);
            Vec3d b0 = base.add(d0.scale(rad)), b1 = base.add(d1.scale(rad)), s0 = shoulder.add(d0.scale(rad * 0.84)), s1 = shoulder.add(d1.scale(rad * 0.84));
            texQuadAutoNrm(b, b0.x, b0.y, b0.z, b1.x, b1.y, b1.z, s1.x, s1.y, s1.z, s0.x, s0.y, s0.z, tu0, uv[3], tu1, uv[1] + 0.06, col[0], col[1], col[2], a);
            texQuadAutoNrm(b, s0.x, s0.y, s0.z, s1.x, s1.y, s1.z, apex.x, apex.y, apex.z, apex.x, apex.y, apex.z, tu0, uv[1] + 0.06, tu1, uv[1], col[0], col[1], col[2], a);
        }
    }

    private static void drawHighPolyGothicBlade(BufferBuilder b, Vec3d hilt, Vec3d down, Vec3d tang,
            double len, double w, double th, double[] uv, float[] col, float a) {
        Vec3d rad = down.crossProduct(tang).normalize(), ric = hilt.add(down.scale(len * 0.12)), mid = hilt.add(down.scale(len * 0.74)), tip = hilt.add(down.scale(len));
        Vec3d[] sh0 = hexBladeRing(hilt, tang, rad, w * 0.72, th * 1.15), sh1 = hexBladeRing(ric, tang, rad, w * 1.05, th), sh2 = hexBladeRing(mid, tang, rad, w * 0.78, th * 0.82);
        for (int k = 0; k < 6; ++k) {
            int kn = (k + 1) % 6;
            texQuadAutoNrm(b, sh0[k].x, sh0[k].y, sh0[k].z, sh0[kn].x, sh0[kn].y, sh0[kn].z, sh1[kn].x, sh1[kn].y, sh1[kn].z, sh1[k].x, sh1[k].y, sh1[k].z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
            texQuadAutoNrm(b, sh1[k].x, sh1[k].y, sh1[k].z, sh1[kn].x, sh1[kn].y, sh1[kn].z, sh2[kn].x, sh2[kn].y, sh2[kn].z, sh2[k].x, sh2[k].y, sh2[k].z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
            texQuadAutoNrm(b, sh2[k].x, sh2[k].y, sh2[k].z, sh2[kn].x, sh2[kn].y, sh2[kn].z, tip.x, tip.y, tip.z, tip.x, tip.y, tip.z, uv[0], uv[1], uv[2], uv[3], col[0], col[1], col[2], a);
        }
    }
    private static Vec3d[] hexBladeRing(Vec3d c, Vec3d t, Vec3d r, double w, double th) {
        return new Vec3d[] { c.add(t.scale(w)), c.add(t.scale(w * 0.34)).add(r.scale(th)), c.subtract(t.scale(w * 0.34)).add(r.scale(th)),
                c.subtract(t.scale(w)), c.subtract(t.scale(w * 0.34)).subtract(r.scale(th)), c.add(t.scale(w * 0.34)).subtract(r.scale(th)) };
    }

    private static void texBeveledPlinth(BufferBuilder b, double cx, double y0, double cz, double hx, double hz, double h, double[] uv, float[] col, float a) {
        texBox(b, cx, y0 + h * 0.5, cz, hx, h * 0.5, hz, uv, col, a);
        texBox(b, cx, y0 + h + 0.04, cz, hx * 0.96, 0.04, hz * 0.96, uv, col, a);
    }

    private static void texTaperPillar(BufferBuilder b, double cx, double y0, double cz, double r0, double r1, double h, int sides, double[] uv, float[] col, float a) {
        double y1 = y0 + h, uSpan = uv[2] - uv[0];
        for (int i = 0; i < sides; ++i) {
            double a0 = 2.0 * Math.PI * i / sides, a1 = 2.0 * Math.PI * (i + 1) / sides;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            double tu0 = uv[0] + uSpan * ((double) i / sides), tu1 = uv[0] + uSpan * ((double) (i + 1) / sides);
            b.pos(cx + c0 * r0, y0, cz + s0 * r0).tex(tu0, uv[3]).color(col[0], col[1], col[2], a).normal((float) c0, 0f, (float) s0).endVertex();
            b.pos(cx + c1 * r0, y0, cz + s1 * r0).tex(tu1, uv[3]).color(col[0], col[1], col[2], a).normal((float) c1, 0f, (float) s1).endVertex();
            b.pos(cx + c1 * r1, y1, cz + s1 * r1).tex(tu1, uv[1]).color(col[0], col[1], col[2], a).normal((float) c1, 0f, (float) s1).endVertex();
            b.pos(cx + c0 * r1, y1, cz + s0 * r1).tex(tu0, uv[1]).color(col[0], col[1], col[2], a).normal((float) c0, 0f, (float) s0).endVertex();
        }
    }

    private static void texBox(BufferBuilder b, double cx, double cy, double cz, double hx, double hy, double hz, double[] uv, float[] col, float a) {
        double x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
        double u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        texQuadNrm(b, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, 0, 1, 0, col[0], col[1], col[2], a);
        texQuadNrm(b, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, u0, v1, u1, v0, 0, 0, 1, col[0], col[1], col[2], a);
        texQuadNrm(b, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, u0, v1, u1, v0, 0, 0, -1, col[0], col[1], col[2], a);
        texQuadNrm(b, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u0, v1, u1, v0, -1, 0, 0, col[0], col[1], col[2], a);
        texQuadNrm(b, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, u0, v1, u1, v0, 1, 0, 0, col[0], col[1], col[2], a);
        texQuadNrm(b, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, 0, -1, 0, col[0], col[1], col[2], a);
    }

    private static void texQuadAutoNrm(BufferBuilder b, double x1, double y1, double z1, double x2, double y2, double z2,
            double x3, double y3, double z3, double x4, double y4, double z4,
            double u0, double v0, double u1, double v1, float r, float g, float bl, float a) {
        double ux = x2 - x1, uy = y2 - y1, uz = z2 - z1, vx = x3 - x1, vy = y3 - y1, vz = z3 - z1;
        double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-5) { nx /= len; ny /= len; nz /= len; } else { nx = 0; ny = 1; nz = 0; }
        texQuadNrm(b, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, u0, v0, u1, v1, (float) nx, (float) ny, (float) nz, r, g, bl, a);
    }

    private static void texQuadNrm(BufferBuilder b, double x1, double y1, double z1, double x2, double y2, double z2,
            double x3, double y3, double z3, double x4, double y4, double z4,
            double u0, double v0, double u1, double v1, float nx, float ny, float nz, float r, float g, float bl, float a) {
        b.pos(x1, y1, z1).tex(u0, v0).color(r, g, bl, a).normal(nx, ny, nz).endVertex();
        b.pos(x2, y2, z2).tex(u1, v0).color(r, g, bl, a).normal(nx, ny, nz).endVertex();
        b.pos(x3, y3, z3).tex(u1, v1).color(r, g, bl, a).normal(nx, ny, nz).endVertex();
        b.pos(x4, y4, z4).tex(u0, v1).color(r, g, bl, a).normal(nx, ny, nz).endVertex();
    }

    private static void taperPillarFlat(BufferBuilder b, double cx, double y0, double cz, double r0, double r1, double h, int sides, float[] col, float a) {
        double y1 = y0 + h;
        for (int i = 0; i < sides; ++i) {
            double a0 = 2.0 * Math.PI * i / sides, a1 = 2.0 * Math.PI * (i + 1) / sides;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            b.pos(cx + c0 * r0, y0, cz + s0 * r0).color(col[0], col[1], col[2], a).endVertex();
            b.pos(cx + c1 * r0, y0, cz + s1 * r0).color(col[0], col[1], col[2], a).endVertex();
            b.pos(cx + c1 * r1, y1, cz + s1 * r1).color(col[0], col[1], col[2], a).endVertex();
            b.pos(cx + c0 * r1, y1, cz + s0 * r1).color(col[0], col[1], col[2], a).endVertex();
        }
    }
}
