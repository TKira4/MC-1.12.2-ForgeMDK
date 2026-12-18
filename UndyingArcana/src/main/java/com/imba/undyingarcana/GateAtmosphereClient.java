package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * 3D Gate Portal & Multi-Level Dungeon Atmosphere Renderer (@SideOnly CLIENT):
 * - Overworld 3D Gate Portals: sculpted Tripo gothic archway (gate_archway.uam), twin swung-open
 *   lion-knocker double doors (gate_door_wing.uam), pointed-arch multi-layer dimensional Rift Vortex
 *   (no square voxel corners), floating arcane rune halo, ground summoning plinth, and crimson Gate Break FX.
 * - Dungeon 3D Interior Setpieces: animated hinged 3D double doors on every room doorway (slamming
 *   shut when sealed, swinging open when cleared + arcane seal veil), Boss Cathedral 3D theme .uam
 *   Monuments, standing 3D braziers with animated theme flame cores, 3D Sanctuary Fountain (Rest) &
 *   3D Cursed Altar (Treasure), volumetric god-ray shafts, and rotating floor magic sigils.
 * - Per-Theme Dynamic Fog/Sky & Living Ambient Particles across all 8 Gate Themes.
 * - Zero forced full-screen post-processing (ArcaneShaders stays idle at 0.00 ms); uses lightweight
 *   V9 geometry PBR shader (ArcaneSurfaceShaders.beginMonument) with clean fixed-function fallback.
 */
@SideOnly(Side.CLIENT)
public final class GateAtmosphereClient {
    private static final ResourceLocation TEX_RUNES = new ResourceLocation("undyingarcana", "textures/fx/domain_circle_runes.png");
    private static final ResourceLocation TEX_CIRCLE_A = new ResourceLocation("undyingarcana", "textures/fx/circle_a.png");
    private static final ResourceLocation TEX_CIRCLE_B = new ResourceLocation("undyingarcana", "textures/fx/circle_b.png");
    private static final ResourceLocation TEX_PLASMA = new ResourceLocation("undyingarcana", "textures/fx/vfx_plasma.png");
    private static final ResourceLocation TEX_FLARE = new ResourceLocation("undyingarcana", "textures/fx/vfx_flare.png");
    private static final ResourceLocation TEX_SHOCK = new ResourceLocation("undyingarcana", "textures/fx/vfx_shockwave.png");

    /** 8 Gate Theme Boss Monuments (pre-baked Tripo .uam meshes in models/domain/). */
    private static final String[] BOSS_MONUMENT = {
            "throne_sovereign",   // 0 Crypt
            "atlas_monolith",     // 1 Legion Fort
            "blighted_reliquary", // 2 Mutant Den
            "astral_orrery",      // 3 Mage Sanctum
            "frost_altar",        // 4 Frost Vault
            "ashen_forge",        // 5 Inferno
            "tempest_spire",      // 6 Storm Spire
            "silver_eclipse"      // 7 Void Rift
    };

    /** Per-theme atmospheric fog colors (RGB 0..1). */
    private static final float[][] THEME_FOG = {
            {0.075f, 0.068f, 0.105f}, // 0 Crypt: cold gothic slate-violet
            {0.125f, 0.062f, 0.055f}, // 1 Legion Fort: smoky iron-ember
            {0.058f, 0.105f, 0.068f}, // 2 Mutant Den: venomous swamp-emerald
            {0.065f, 0.072f, 0.150f}, // 3 Mage Sanctum: deep astral indigo
            {0.095f, 0.145f, 0.195f}, // 4 Frost Vault: glacial frost-blue
            {0.155f, 0.058f, 0.035f}, // 5 Inferno: volcanic magma-crimson
            {0.078f, 0.105f, 0.142f}, // 6 Storm Spire: thunderhead slate-teal
            {0.045f, 0.028f, 0.088f}  // 7 Void Rift: deep obsidian-amethyst
    };

    /** Per-theme luminous accent colors (flames, seals, god-rays, rim light). */
    private static final float[][] THEME_ACCENT = {
            {0.62f, 0.56f, 0.95f}, // 0 Crypt: ghostly violet
            {1.00f, 0.44f, 0.22f}, // 1 Legion Fort: forged crimson-orange
            {0.34f, 0.94f, 0.42f}, // 2 Mutant Den: toxic emerald
            {0.48f, 0.72f, 1.00f}, // 3 Mage Sanctum: starlight sapphire
            {0.58f, 0.92f, 1.00f}, // 4 Frost Vault: glacial cyan
            {1.00f, 0.46f, 0.14f}, // 5 Inferno: solar lava flame
            {0.45f, 0.86f, 1.00f}, // 6 Storm Spire: electric arc blue
            {0.78f, 0.36f, 1.00f}  // 7 Void Rift: abyssal magenta-violet
    };

    /** Per-theme PBR directional key light color. */
    private static final float[][] THEME_KEY = {
            {0.82f, 0.80f, 0.92f},
            {1.00f, 0.84f, 0.74f},
            {0.78f, 0.94f, 0.76f},
            {0.82f, 0.88f, 1.00f},
            {0.88f, 0.95f, 1.00f},
            {1.00f, 0.80f, 0.66f},
            {0.84f, 0.92f, 1.00f},
            {0.85f, 0.72f, 0.98f}
    };

    private static final float[] OW_KEY = {0.96f, 0.94f, 0.90f};
    private static final float[] OW_FOG = {0.10f, 0.10f, 0.14f};
    private static final Random RNG = new Random();

    // ---- Synced Overworld Gates ----
    static final class OwGate {
        final int x, y, z, axis, rank, theme, id;
        final boolean broken;

        OwGate(int x, int y, int z, int axis, int rank, int theme, boolean broken, int id) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.axis = axis;
            this.rank = Math.max(0, Math.min(5, rank));
            this.theme = Math.max(0, Math.min(7, theme));
            this.broken = broken;
            this.id = id;
        }
    }

    // ---- Synced Dungeon Room ----
    static final class ClientRoom {
        final int gx, gz, type, state, doorMask, dy, doorDy, style, cursedState;

        ClientRoom(int gx, int gz, int type, int state, int doorMask, int dy, int doorDy, int style, int cursedState) {
            this.gx = gx;
            this.gz = gz;
            this.type = type;
            this.state = state;
            this.doorMask = doorMask;
            this.dy = dy;
            this.doorDy = doorDy;
            this.style = style;
            this.cursedState = cursedState;
        }

        int half() {
            if (this.type == GateLayout.BOSS) return GateLayout.BOSS_HALF;
            if (this.type == GateLayout.MINIBOSS) return GateLayout.MINIBOSS_HALF;
            if (this.type == GateLayout.COMBAT || this.type == GateLayout.ELITE) {
                return GateLayout.COMBAT_HALF;
            }
            return GateLayout.ROOM;
        }
    }

    private static final List<OwGate> OW_GATES = new ArrayList<OwGate>();
    private static final List<ClientRoom> DUNGEON_ROOMS = new ArrayList<ClientRoom>();
    private static final Map<Long, Float> DOOR_ANGLES = new HashMap<Long, Float>();

    private static int curTheme = 0;
    private static int curRank = 0;
    private static int curRunState = 0;
    private static int originX = 0, originY = GateBuilder.Y, originZ = 0;
    private static boolean hasDungeon = false;
    private static long dungeonUpdatedMs = 0L;

    private static float fogR = 0.06f, fogG = 0.05f, fogB = 0.09f;
    private static long clientTicks = 0L;
    private static long nextAmbientTick = 140L;

    public static void setOverworldGates(JsonArray arr) {
        OW_GATES.clear();
        if (arr == null) return;
        for (int i = 0; i < arr.size(); ++i) {
            try {
                JsonArray g = arr.get(i).getAsJsonArray();
                if (g.size() < 7) continue;
                int id = g.size() >= 8 ? g.get(7).getAsInt() : i;
                OW_GATES.add(new OwGate(
                        g.get(0).getAsInt(), g.get(1).getAsInt(), g.get(2).getAsInt(),
                        g.get(3).getAsInt(), g.get(4).getAsInt(), g.get(5).getAsInt(),
                        g.get(6).getAsInt() != 0, id));
            } catch (RuntimeException ignored) {
            }
        }
    }

    public static void setDungeonState(JsonObject o) {
        if (o == null) {
            clearDungeon();
            return;
        }
        try {
            if (o.has("ti")) curTheme = Math.max(0, Math.min(7, o.get("ti").getAsInt()));
            if (o.has("r")) curRank = Math.max(0, Math.min(5, o.get("r").getAsInt()));
            if (o.has("st")) curRunState = o.get("st").getAsInt();
            if (o.has("ox") && o.has("oy") && o.has("oz")) {
                int nx = o.get("ox").getAsInt();
                int ny = o.get("oy").getAsInt();
                int nz = o.get("oz").getAsInt();
                if (!hasDungeon || nx != originX || nz != originZ) {
                    DOOR_ANGLES.clear();
                }
                originX = nx;
                originY = ny;
                originZ = nz;
                hasDungeon = true;
            }
            if (o.has("rooms")) {
                JsonArray arr = o.getAsJsonArray("rooms");
                DUNGEON_ROOMS.clear();
                for (int i = 0; i < arr.size(); ++i) {
                    JsonArray rm = arr.get(i).getAsJsonArray();
                    if (rm.size() < 5) continue;
                    int gx = rm.get(0).getAsInt();
                    int gz = rm.get(1).getAsInt();
                    int type = rm.get(2).getAsInt();
                    int state = rm.get(3).getAsInt();
                    int dm = rm.get(4).getAsInt();
                    int dy = rm.size() > 5 ? rm.get(5).getAsInt() : 0;
                    int doorDy = rm.size() > 6 ? rm.get(6).getAsInt() : dy;
                    int style = rm.size() > 7 ? rm.get(7).getAsInt() : 0;
                    int cursed = rm.size() > 8 ? rm.get(8).getAsInt() : 0;
                    DUNGEON_ROOMS.add(new ClientRoom(gx, gz, type, state, dm, dy, doorDy, style, cursed));
                }
            }
            dungeonUpdatedMs = System.currentTimeMillis();
        } catch (RuntimeException ignored) {
        }
    }

    public static void clearDungeon() {
        hasDungeon = false;
        DUNGEON_ROOMS.clear();
        DOOR_ANGLES.clear();
    }

    public static void clearAll() {
        clearDungeon();
        OW_GATES.clear();
    }

    public static Vec3d fogColor() {
        float[] f = THEME_FOG[curTheme];
        return new Vec3d(f[0], f[1], f[2]);
    }

    public static Vec3d skyColor() {
        float[] f = THEME_FOG[curTheme];
        return new Vec3d(f[0] * 0.45, f[1] * 0.45, f[2] * 0.45);
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        clearAll();
    }

    // =========================================================================
    //  1. CLIENT TICK: Smooth Door Animation & Living Theme Ambient Particles
    // =========================================================================

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.isGamePaused()) return;
        ++clientTicks;

        int dim = mc.player.dimension;
        if (dim == GateDimension.ID) {
            // Smoothly blend atmospheric fog toward active dungeon theme
            float[] tgt = THEME_FOG[curTheme];
            fogR += (tgt[0] - fogR) * 0.08f;
            fogG += (tgt[1] - fogG) * 0.08f;
            fogB += (tgt[2] - fogB) * 0.08f;

            // Animate hinged 3D dungeon double doors (fast slam shut ~0.35s, stately swing open ~0.65s!)
            if (hasDungeon) {
                for (int i = 0; i < DUNGEON_ROOMS.size(); ++i) {
                    ClientRoom rm = DUNGEON_ROOMS.get(i);
                    float targetDeg = (rm.state == 1) ? 0.0f : 104.0f;
                    for (int d = 0; d < 4; ++d) {
                        if ((rm.doorMask & (1 << d)) == 0) continue;
                        long key = doorKey(rm.gx, rm.gz, d);
                        Float cur = DOOR_ANGLES.get(key);
                        if (cur == null) {
                            DOOR_ANGLES.put(key, targetDeg);
                        } else {
                            float speed = (targetDeg < cur) ? 18.0f : 9.5f;
                            float next = cur + Math.max(-speed, Math.min(speed, targetDeg - cur));
                            DOOR_ANGLES.put(key, next);
                        }
                    }
                }
            }

            // Lightweight living theme ambient particles around player (4-5/tick)
            if (!DebugToggles.noFx && ClientSettings.dungeonParticles && mc.gameSettings.particleSetting < 2) {
                spawnDungeonAmbientParticles(mc);
            }
            // Periodic subtle theme-matched dungeon ambient audio stinger
            if (ClientSettings.dungeonAmbientSfx && clientTicks >= nextAmbientTick) {
                nextAmbientTick = clientTicks + 440L + RNG.nextInt(260);
                String amb = curTheme == 5 ? "ambient_inferno"
                        : ((curTheme == 4 || curTheme == 6) ? "ambient_frost"
                        : ((curTheme == 3 || curTheme == 7) ? "ambient_void" : "ambient_crypt"));
                SoundEvent ev = SoundEvent.REGISTRY.getObject(new ResourceLocation(ModSounds.id(amb)));
                if (ev != null) {
                    mc.world.playSound(mc.player.posX, mc.player.posY, mc.player.posZ, ev, SoundCategory.AMBIENT, 0.30f, 0.92f + RNG.nextFloat() * 0.16f, false);
                }
            }
        } else if (dim == 0 && !OW_GATES.isEmpty() && !DebugToggles.noFx && ClientSettings.dungeonParticles && mc.gameSettings.particleSetting < 2) {
            // Subtle rising rift sparks & crimson break embers on nearby Overworld Gates
            for (OwGate g : OW_GATES) {
                double dx = mc.player.posX - (g.x + 0.5);
                double dz = mc.player.posZ - (g.z + 0.5);
                if (dx * dx + dz * dz > 48.0 * 48.0) continue;
                int count = g.broken ? 3 : 1;
                for (int k = 0; k < count; ++k) {
                    double along = (RNG.nextDouble() - 0.5) * 2.8;
                    double perp = (RNG.nextDouble() - 0.5) * 1.1;
                    double px = g.x + 0.5 + (g.axis == 0 ? along : perp);
                    double pz = g.z + 0.5 + (g.axis == 0 ? perp : along);
                    double py = g.y + 0.3 + RNG.nextDouble() * 3.8;
                    EnumParticleTypes pt = g.broken ? (RNG.nextBoolean() ? EnumParticleTypes.FLAME : EnumParticleTypes.SMOKE_LARGE)
                            : (RNG.nextInt(3) == 0 ? EnumParticleTypes.ENCHANTMENT_TABLE : EnumParticleTypes.PORTAL);
                    mc.world.spawnParticle(pt, px, py, pz, (RNG.nextDouble() - 0.5) * 0.04, 0.03 + RNG.nextDouble() * 0.04, (RNG.nextDouble() - 0.5) * 0.04);
                }
            }
        }
    }

    private static void spawnDungeonAmbientParticles(Minecraft mc) {
        int count = mc.gameSettings.particleSetting == 1 ? 2 : 5;
        double px = mc.player.posX;
        double py = mc.player.posY + 1.5;
        double pz = mc.player.posZ;
        for (int i = 0; i < count; ++i) {
            double ox = (RNG.nextDouble() - 0.5) * 24.0;
            double oy = (RNG.nextDouble() - 0.35) * 10.0;
            double oz = (RNG.nextDouble() - 0.5) * 24.0;
            switch (curTheme) {
                case 0: // Crypt: ghostly ash motes
                    mc.world.spawnParticle(RNG.nextInt(3) == 0 ? EnumParticleTypes.SPELL_WITCH : EnumParticleTypes.TOWN_AURA,
                            px + ox, py + oy, pz + oz, 0.0, 0.015, 0.0);
                    break;
                case 1: // Legion Fort: rising forge embers & smoke
                    mc.world.spawnParticle(RNG.nextBoolean() ? EnumParticleTypes.FLAME : EnumParticleTypes.SMOKE_NORMAL,
                            px + ox, py + oy - 1.5, pz + oz, (RNG.nextDouble() - 0.5) * 0.02, 0.045, (RNG.nextDouble() - 0.5) * 0.02);
                    break;
                case 2: // Mutant Den: drifting emerald toxic spores
                    mc.world.spawnParticle(EnumParticleTypes.SLIME, px + ox, py + oy, pz + oz, 0.0, 0.01, 0.0);
                    if (i == 0) mc.world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, px + ox, py + oy, pz + oz, 0.0, 0.02, 0.0);
                    break;
                case 3: // Mage Sanctum: floating golden-blue arcane glyphs
                    mc.world.spawnParticle(EnumParticleTypes.ENCHANTMENT_TABLE, px + ox, py + oy + 1.5, pz + oz,
                            (RNG.nextDouble() - 0.5) * 0.08, -0.02, (RNG.nextDouble() - 0.5) * 0.08);
                    break;
                case 4: // Frost Vault: drifting snowflakes & frost mist
                    mc.world.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, px + ox, py + oy + 2.5, pz + oz,
                            (RNG.nextDouble() - 0.5) * 0.03, -0.045, (RNG.nextDouble() - 0.5) * 0.03);
                    break;
                case 5: // Inferno: volcanic lava embers & hot ash
                    mc.world.spawnParticle(RNG.nextInt(4) == 0 ? EnumParticleTypes.LAVA : EnumParticleTypes.FLAME,
                            px + ox, py + oy - 2.0, pz + oz, (RNG.nextDouble() - 0.5) * 0.03, 0.055, (RNG.nextDouble() - 0.5) * 0.03);
                    break;
                case 6: // Storm Spire: crisp static sparks & high-altitude mist
                    mc.world.spawnParticle(RNG.nextBoolean() ? EnumParticleTypes.CRIT_MAGIC : EnumParticleTypes.CLOUD,
                            px + ox, py + oy, pz + oz, (RNG.nextDouble() - 0.5) * 0.05, 0.02, (RNG.nextDouble() - 0.5) * 0.05);
                    break;
                default: // Void Rift: rising amethyst void shards
                    mc.world.spawnParticle(EnumParticleTypes.PORTAL, px + ox, py + oy, pz + oz,
                            (RNG.nextDouble() - 0.5) * 0.06, 0.04, (RNG.nextDouble() - 0.5) * 0.06);
                    break;
            }
        }
    }

    // =========================================================================
    //  2. PER-THEME DYNAMIC FOG (High Priority so Domain Expansion overrides cleanly)
    // =========================================================================

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onFogColor(EntityViewRenderEvent.FogColors e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.dimension != GateDimension.ID || DebugToggles.noFx) {
            return;
        }
        e.setRed(fogR);
        e.setGreen(fogG);
        e.setBlue(fogB);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onRenderFog(EntityViewRenderEvent.RenderFogEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.dimension != GateDimension.ID || DebugToggles.noFx) {
            return;
        }
        float far = Math.max(48.0f, Math.min(e.getFarPlaneDistance(), (curTheme == 3 || curTheme == 4 || curTheme == 6) ? 104.0f : 84.0f));
        float start = far * 0.28f;
        GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
        GlStateManager.setFogStart(start);
        GlStateManager.setFogEnd(far);
    }

    // =========================================================================
    //  3. WORLD 3D RENDERING (Overworld Gates + Dungeon 3D Architecture & Props)
    // =========================================================================

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (mc.world == null || mc.player == null || view == null || DebugToggles.noMeshFx) {
            return;
        }
        int dim = mc.player.dimension;
        boolean doOverworld = (dim == 0 && !OW_GATES.isEmpty());
        boolean doDungeon = (dim == GateDimension.ID && hasDungeon && !DUNGEON_ROOMS.isEmpty()
                && System.currentTimeMillis() - dungeonUpdatedMs < 15000L);
        if (!doOverworld && !doDungeon) {
            return;
        }

        float pt = e.getPartialTicks();
        double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        double t = (clientTicks + pt) * 0.05;

        GlStateManager.pushMatrix();
        GlStateManager.translate(-vx, -vy, -vz);

        if (doOverworld) {
            renderOverworldGates(mc, vx, vy, vz, t);
        }
        if (doDungeon) {
            renderDungeonSetpieces(mc, vx, vy, vz, t);
        }

        // Restore clean GL state
        ArcaneSurfaceShaders.end();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }

    // -------------------------------------------------------------------------
    //  A. OVERWORLD 3D GATE PORTALS (Sculpted Gothic Archway + Double Doors + Rift)
    // -------------------------------------------------------------------------

    private static void renderOverworldGates(Minecraft mc, double vx, double vy, double vz, double t) {
        ArcaneObjModel arch = ArcaneObjModel.getGate("gate_archway");
        ArcaneObjModel wing = ArcaneObjModel.getGate("gate_door_wing");
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();

        // Pass 1: Opaque 3D Sculpted Gothic Archways & Swung-Open Double Doors (with PBR rim shader)
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();

        for (OwGate g : OW_GATES) {
            double cx = g.x + 0.5;
            double cy = g.y;
            double cz = g.z + 0.5;
            double distSq = (vx - cx) * (vx - cx) + (vy - cy) * (vy - cy) + (vz - cz) * (vz - cz);
            if (distSq > 132.0 * 132.0) continue;

            float[] rim = g.broken ? new float[]{1.0f, 0.22f, 0.18f} : rgbOf(GateBlocks.RGB[g.rank]);
            boolean sh = ArcaneSurfaceShaders.beginMonument(true, (float) (cy - 0.5), OW_KEY, rim, OW_FOG, 26.0f, 0.28f, 0.004f);
            if (!sh) {
                GlStateManager.enableLighting();
                RenderHelper.enableStandardItemLighting();
            }

            float yaw = g.axis == 1 ? 90.0f : 0.0f;
            float tintR = g.broken ? 1.0f : 0.94f;
            float tintG = g.broken ? 0.72f : 0.94f;
            float tintB = g.broken ? 0.70f : 0.98f;

            // Sculpted Gothic Stone Archway (sits seamlessly over the 5x6 FRAME blocks)
            if (arch != null && arch.isValid()) {
                arch.renderScaled(mc, cx, cy - 0.42, cz, 6.50f, 6.55f, 6.00f, yaw, tintR, tintG, tintB, 1.0f);
            }

            // Twin 3D Hinged Gothic Double Doors swung wide open outward, framing the Rift Vortex!
            if (wing != null && wing.isValid()) {
                float openDeg = g.broken ? (124.0f + (float) Math.sin(t * 9.0 + g.id) * 2.5f)
                        : (112.0f + (float) Math.sin(t * 1.1 + g.id) * 1.4f);
                renderDoubleDoors(mc, wing, cx, cy, cz, yaw, 1.56f, 4.62f, openDeg, tintR, tintG, tintB);
            }

            if (sh) {
                ArcaneSurfaceShaders.end();
            } else {
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableLighting();
            }
        }

        // Pass 2: Pointed-Arch Multi-Layer Dimensional Rift Vortex, Arcane Halo, Ground Plinth & Broken Fissures
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);

        for (OwGate g : OW_GATES) {
            double cx = g.x + 0.5;
            double cy = g.y;
            double cz = g.z + 0.5;
            double distSq = (vx - cx) * (vx - cx) + (vy - cy) * (vy - cy) + (vz - cz) * (vz - cz);
            if (distSq > 132.0 * 132.0) continue;

            float[] col = g.broken ? new float[]{1.0f, 0.16f, 0.14f} : rgbOf(GateBlocks.RGB[g.rank]);
            float yaw = g.axis == 1 ? 90.0f : 0.0f;

            GlStateManager.pushMatrix();
            GlStateManager.translate(cx, cy, cz);
            if (yaw != 0.0f) GlStateManager.rotate(yaw, 0.0f, 1.0f, 0.0f);

            // 1. Deep Event-Horizon Abyssal Backdrop (pointed gothic ogive shape — zero square corner leaks!)
            GlStateManager.disableTexture2D();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            drawPointedArchFill(tes, b, 1.50f, 4.40f, 0.0f, col[0] * 0.10f, col[1] * 0.08f, col[2] * 0.14f, 0.90f,
                    col[0] * 0.35f, col[1] * 0.28f, col[2] * 0.48f, 0.72f);

            // 2. Swirling Dimensional Plasma Vortex Layer (additive, UV-twisted inside pointed arch!)
            GlStateManager.enableTexture2D();
            GlStateManager.blendFunc(770, 1);
            mc.getTextureManager().bindTexture(TEX_PLASMA);
            drawPointedArchSwirl(tes, b, 1.48f, 4.36f, 0.03f, (float) t * (g.broken ? 1.9f : 0.95f), col[0], col[1], col[2], 0.86f);
            drawPointedArchSwirl(tes, b, 1.44f, 4.28f, -0.03f, (float) (-t * 0.70 + 1.7),
                    Math.min(1.0f, col[0] + 0.35f), Math.min(1.0f, col[1] + 0.35f), Math.min(1.0f, col[2] + 0.35f), 0.52f);

            // 3. Strictly Arch-Clipped Arcane Rune Circle & Inner Vortex Pulse (ZERO spillover past stone archway!)
            float pulse = 0.92f + 0.08f * (float) Math.sin(t * 2.8 + g.id);
            mc.getTextureManager().bindTexture(TEX_RUNES);
            drawPointedArchSwirl(tes, b, 1.42f, 4.22f, 0.05f, (float) (t * 0.34),
                    Math.min(1.0f, col[0] + 0.20f), Math.min(1.0f, col[1] + 0.20f), Math.min(1.0f, col[2] + 0.20f), 0.56f);
            drawPointedArchSwirl(tes, b, 1.42f, 4.22f, -0.05f, (float) (-t * 0.34),
                    Math.min(1.0f, col[0] + 0.20f), Math.min(1.0f, col[1] + 0.20f), Math.min(1.0f, col[2] + 0.20f), 0.56f);

            mc.getTextureManager().bindTexture(TEX_SHOCK);
            drawVerticalDisc(tes, b, 0.0f, 2.02f, 0.07f, 1.06f * pulse, (float) (t * 0.85), col[0], col[1], col[2], 0.52f);
            drawVerticalDisc(tes, b, 0.0f, 2.02f, -0.07f, 1.06f * pulse, (float) (-t * 0.85), col[0], col[1], col[2], 0.52f);

            // 4. Crisp Luminous Arch Rim Edge & Tight Threshold Summoning Ring
            GlStateManager.disableTexture2D();
            drawPointedArchRim(tes, b, 1.48f, 4.36f, 0.06f, Math.min(1.0f, col[0] + 0.35f), Math.min(1.0f, col[1] + 0.35f), Math.min(1.0f, col[2] + 0.35f), 0.82f);

            GlStateManager.enableTexture2D();
            mc.getTextureManager().bindTexture(TEX_CIRCLE_A);
            drawFlatCircle(tes, b, 0.0, 0.04, 0.0, 2.48, t * 0.24, col[0], col[1], col[2], 0.42f);

            // 5. Gate Break Crimson Spatial Cracks & Crackling Lightning Arcs!
            if (g.broken) {
                GlStateManager.disableTexture2D();
                drawBreakCracks(tes, b, t, g.id);
            }

            GlStateManager.popMatrix();
        }
    }

    // -------------------------------------------------------------------------
    //  B. DUNGEON 3D INTERIOR SETPIECES (Animated Doors, Boss Monuments, Shrines, Braziers, Rays)
    // -------------------------------------------------------------------------

    private static void renderDungeonSetpieces(Minecraft mc, double vx, double vy, double vz, double t) {
        ArcaneObjModel wing = ArcaneObjModel.getGate("gate_door_wing");
        ArcaneObjModel arch = ArcaneObjModel.getGate("gate_archway");
        ArcaneObjModel fountain = ArcaneObjModel.getGate("sanctuary_fountain");
        ArcaneObjModel altar = ArcaneObjModel.getGate("cursed_altar");
        ArcaneObjModel brazier = ArcaneObjModel.getGate("dungeon_brazier");
        ArcaneObjModel bossMon = ArcaneObjModel.get(BOSS_MONUMENT[curTheme]);

        float[] fog = THEME_FOG[curTheme];
        float[] acc = THEME_ACCENT[curTheme];
        float[] key = THEME_KEY[curTheme];

        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();

        // Collect brazier flame points & glowing seals for Pass 2 (additive pass)
        List<double[]> flames = new ArrayList<double[]>(16);

        // Pass 1: All Opaque 3D Tripo Meshes (Doors, Boss Monument, Sanctuary Fountain, Cursed Altar, Braziers)
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();

        boolean sh = ArcaneSurfaceShaders.beginMonument(true, (float) originY, key, acc, fog, 24.0f, 0.26f, 0.011f);
        if (!sh) {
            GlStateManager.enableLighting();
            RenderHelper.enableStandardItemLighting();
        }

        for (ClientRoom rm : DUNGEON_ROOMS) {
            double cx = originX + rm.gx * GateLayout.CELL + 0.5;
            double cy = originY + rm.dy;
            double cz = originZ + rm.gz * GateLayout.CELL + 0.5;
            double dRoomSq = (vx - cx) * (vx - cx) + (vy - cy) * (vy - cy) + (vz - cz) * (vz - cz);
            if (dRoomSq > 64.0 * 64.0) continue;

            int half = rm.half();
            double doorY = originY + rm.doorDy;

            // 1. Animated 3D Hinged Double Gate Doors on EVERY doorway of this room!
            if (wing != null && wing.isValid()) {
                for (int d = 0; d < 4; ++d) {
                    if ((rm.doorMask & (1 << d)) == 0) continue;
                    int[] dir = GateLayout.DIR[d];
                    double dx = originX + rm.gx * GateLayout.CELL + dir[0] * half + 0.5;
                    double dz = originZ + rm.gz * GateLayout.CELL + dir[1] * half + 0.5;
                    if ((vx - dx) * (vx - dx) + (vy - doorY) * (vy - doorY) + (vz - dz) * (vz - dz) > 54.0 * 54.0) {
                        continue;
                    }
                    // Orient so doors swing cleanly INWARD into the room chamber (zero corridor wall clipping!)
                    float doorYaw = doorYawInward(d);
                    Float angObj = DOOR_ANGLES.get(doorKey(rm.gx, rm.gz, d));
                    float openDeg = angObj != null ? angObj.floatValue() : (rm.state == 1 ? 0.0f : 104.0f);
                    // Boss Cathedral doorway also gets a monumental 3D gothic archway frame!
                    if (rm.type == GateLayout.BOSS && arch != null && arch.isValid()) {
                        arch.renderScaled(mc, dx, doorY - 0.36, dz, 6.20f, 5.75f, 5.40f, doorYaw, 0.92f, 0.92f, 0.96f, 1.0f);
                    }
                    renderDoubleDoors(mc, wing, dx, doorY, dz, doorYaw, 1.50f, 4.18f, openDeg, 0.94f, 0.93f, 0.96f);
                }
            }

            // 2. Boss Cathedral: Majestic Theme 3D Monument on Rear 2-Tier Royal Boss Dais + 4 Gothic Braziers!
            if (rm.type == GateLayout.BOSS) {
                if (bossMon != null && bossMon.isValid()) {
                    float monY = (float) (cy + 2.0);
                    if (sh) ArcaneSurfaceShaders.setMonumentMaterial(true, 32.0f, 0.34f);
                    bossMon.render(mc, cx, monY, cz + 10.5, 9.2f, 180.0f, 0.96f, 0.95f, 1.0f, 1.0f);
                    if (sh) ArcaneSurfaceShaders.setMonumentMaterial(true, 24.0f, 0.26f);
                }
                if (brazier != null && brazier.isValid()) {
                    double[][] bPos = {{5.0, -7.5}, {-5.0, -7.5}, {5.5, 5.5}, {-5.5, 5.5}};
                    for (double[] bp : bPos) {
                        brazier.render(mc, cx + bp[0], cy, cz + bp[1], 2.95f, 0.0f, 0.94f, 0.94f, 0.96f, 1.0f);
                        flames.add(new double[]{cx + bp[0], cy + 2.88, cz + bp[1], 1.15});
                    }
                }
            }

            // 3. Entrance Room: 4 Standing 3D Gothic Braziers framing the Exit Sanctuary!
            if (rm.type == GateLayout.START && brazier != null && brazier.isValid()) {
                double[][] bPos = {{4.0, 4.0}, {-4.0, 4.0}, {-4.0, -4.0}, {4.0, -4.0}};
                for (double[] bp : bPos) {
                    brazier.render(mc, cx + bp[0], cy, cz + bp[1], 2.45f, 45.0f, 0.92f, 0.92f, 0.95f, 1.0f);
                    flames.add(new double[]{cx + bp[0], cy + 2.38, cz + bp[1], 0.92});
                }
            }

            // 4. Rest Room: Sculpted 3D Sanctuary Fountain with Emerald Crystal at center!
            if (rm.type == GateLayout.REST && fountain != null && fountain.isValid()) {
                fountain.render(mc, cx, cy, cz, 2.75f, (float) (t * 6.0), 0.96f, 1.0f, 0.98f, 1.0f);
            }

            // 5. Treasure Room: Sculpted 3D Cursed Altar with Chained Blood Crystal at (+4, 0, -4)!
            if (rm.type == GateLayout.TREASURE && altar != null && altar.isValid()) {
                boolean spent = rm.cursedState == 2;
                float tr = spent ? 0.55f : 1.0f;
                float tg = spent ? 0.55f : 0.88f;
                float tb = spent ? 0.60f : 0.88f;
                altar.render(mc, cx + 4.0, cy, cz - 4.0, 2.55f, 225.0f, tr, tg, tb, 1.0f);
            }

            // 6. Distinct 3D Braziers in Mini-boss Crucible, Temple Ziggurat (Style 5), and Octagonal Rotunda (Style 0)!
            if (brazier != null && brazier.isValid()) {
                if (rm.type == GateLayout.MINIBOSS) {
                    double[][] bPos = {{5.0, 5.0}, {-5.0, 5.0}, {-5.0, -5.0}, {5.0, -5.0}};
                    for (double[] bp : bPos) {
                        brazier.render(mc, cx + bp[0], cy, cz + bp[1], 2.75f, 45.0f, 0.94f, 0.92f, 0.95f, 1.0f);
                        flames.add(new double[]{cx + bp[0], cy + 2.68, cz + bp[1], 1.05});
                    }
                } else if ((rm.type == GateLayout.COMBAT || rm.type == GateLayout.ELITE) && rm.style == GateLayout.STYLE_ZIGGURAT) {
                    double[][] bPos = {{3.0, 3.0}, {-3.0, 3.0}, {-3.0, -3.0}, {3.0, -3.0}};
                    for (double[] bp : bPos) {
                        brazier.render(mc, cx + bp[0], cy, cz + bp[1], 2.35f, 45.0f, 0.94f, 0.92f, 0.95f, 1.0f);
                        flames.add(new double[]{cx + bp[0], cy + 2.28, cz + bp[1], 0.90});
                    }
                } else if ((rm.type == GateLayout.COMBAT || rm.type == GateLayout.ELITE) && rm.style == GateLayout.STYLE_OCTAGONAL) {
                    double[][] bPos = {{5.0, -5.0}, {-5.0, 5.0}};
                    for (double[] bp : bPos) {
                        brazier.render(mc, cx + bp[0], cy, cz + bp[1], 2.35f, 45.0f, 0.92f, 0.92f, 0.95f, 1.0f);
                        flames.add(new double[]{cx + bp[0], cy + 2.28, cz + bp[1], 0.88});
                    }
                }
            }
        }

        if (sh) {
            ArcaneSurfaceShaders.end();
        } else {
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
        }

        // Pass 2: Luminous Additive Atmospheric FX (Sealed Doorway Runes, Brazier Flames, God-Rays, Floor Sigils, Monument Halo)
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 1);
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.enableTexture2D();

        // 2a. Brazier Elemental Flame Cores (billboarded toward camera)
        if (!flames.isEmpty()) {
            mc.getTextureManager().bindTexture(TEX_FLARE);
            for (double[] fl : flames) {
                float flick = 0.86f + 0.18f * (float) Math.sin(t * 9.0 + fl[0] * 1.7 + fl[2]);
                double rad = fl[3] * flick;
                drawCameraBillboard(mc, tes, b, fl[0], fl[1], fl[2], rad, acc[0], acc[1], acc[2], 0.82f);
                drawCameraBillboard(mc, tes, b, fl[0], fl[1] + 0.08, fl[2], rad * 0.48, 1.0f, 0.97f, 0.92f, 0.90f);
            }
        }

        // 2b. Per-room Magic Sigils, Volumetric God-Rays, Sealed Door Veils, and Boss Monument Halo
        for (ClientRoom rm : DUNGEON_ROOMS) {
            double cx = originX + rm.gx * GateLayout.CELL + 0.5;
            double cy = originY + rm.dy;
            double cz = originZ + rm.gz * GateLayout.CELL + 0.5;
            double dRoomSq = (vx - cx) * (vx - cx) + (vy - cy) * (vy - cy) + (vz - cz) * (vz - cz);
            if (dRoomSq > 64.0 * 64.0) continue;

            int half = rm.half();
            double doorY = originY + rm.doorDy;

            // Sealed doorway arcane rune veil (glows gently across closed double doors!)
            if (rm.state == 1) {
                for (int d = 0; d < 4; ++d) {
                    if ((rm.doorMask & (1 << d)) == 0) continue;
                    int[] dir = GateLayout.DIR[d];
                    double dx = originX + rm.gx * GateLayout.CELL + dir[0] * half + 0.5;
                    double dz = originZ + rm.gz * GateLayout.CELL + dir[1] * half + 0.5;
                    float doorYaw = doorYawInward(d);
                    float pulse = 0.65f + 0.25f * (float) Math.sin(t * 4.5 + d);
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(dx, doorY, dz);
                    if (doorYaw != 0.0f) GlStateManager.rotate(doorYaw, 0.0f, 1.0f, 0.0f);
                    mc.getTextureManager().bindTexture(TEX_RUNES);
                    drawVerticalDisc(tes, b, 0.0f, 2.0f, 0.24f, 1.45f, (float) (t * 0.65), acc[0], acc[1], acc[2], 0.52f * pulse);
                    drawVerticalDisc(tes, b, 0.0f, 2.0f, -0.24f, 1.45f, (float) (-t * 0.65), acc[0], acc[1], acc[2], 0.52f * pulse);
                    GlStateManager.popMatrix();
                }
            }

            if (rm.type == GateLayout.START) {
                // Entrance Exit Pad sigil + descending sanctuary god-ray
                float[] col = (curRunState == Gates.CLEARED) ? new float[]{0.35f, 1.0f, 0.62f} : acc;
                mc.getTextureManager().bindTexture(TEX_CIRCLE_A);
                drawFlatCircle(tes, b, cx, cy + 0.08, cz, 2.6, t * 0.25, col[0], col[1], col[2], 0.50f);
                drawGodRayCone(tes, b, cx, cy + 0.1, cz, 1.6, 2.7, 9.6, col[0], col[1], col[2], 0.14f);
            } else if (rm.type == GateLayout.REST) {
                // Emerald-Gold Healing Sanctuary Fountain aura + celestial sunbeam shaft
                mc.getTextureManager().bindTexture(TEX_CIRCLE_B);
                drawFlatCircle(tes, b, cx, cy + 0.06, cz, 3.2, -t * 0.22, 0.30f, 0.96f, 0.72f, 0.55f);
                mc.getTextureManager().bindTexture(TEX_FLARE);
                drawCameraBillboard(mc, tes, b, cx, cy + 2.45, cz, 0.95 + 0.12 * Math.sin(t * 3.0), 0.35f, 1.0f, 0.78f, 0.75f);
                drawGodRayCone(tes, b, cx, cy + 0.1, cz, 1.3, 2.5, 9.5, 0.42f, 1.0f, 0.78f, 0.17f);
            } else if (rm.type == GateLayout.TREASURE && rm.cursedState != 2) {
                // Pulsing Crimson Cursed Altar aura (intensifies during active ambush!)
                float intensity = rm.cursedState == 1 ? 1.0f : 0.62f;
                float pulse = 0.85f + 0.15f * (float) Math.sin(t * 5.2);
                mc.getTextureManager().bindTexture(TEX_CIRCLE_A);
                drawFlatCircle(tes, b, cx + 4.0, cy + 0.06, cz - 4.0, 2.1, t * 0.6, 1.0f, 0.14f, 0.18f, 0.58f * intensity * pulse);
                mc.getTextureManager().bindTexture(TEX_FLARE);
                drawCameraBillboard(mc, tes, b, cx + 4.0, cy + 2.30, cz - 4.0, 0.85 * pulse, 1.0f, 0.20f, 0.22f, 0.85f * intensity);
                drawGodRayCone(tes, b, cx + 4.0, cy + 0.1, cz - 4.0, 0.9, 1.8, 9.2, 1.0f, 0.16f, 0.18f, 0.15f * intensity);
            } else if (rm.type == GateLayout.MERCHANT) {
                // Mysterious Peddler Alcove: 3 glowing trade pedestals (Red Elixir, Cyan Boon, Gold Relic)
                float pulse = 0.86f + 0.14f * (float) Math.sin(t * 3.6);
                double[][] peds = {{-3.0, 0.0, 1.0, 0.25, 0.30}, {0.0, -2.0, 0.32, 0.90, 1.0}, {3.0, 0.0, 1.0, 0.82, 0.26}};
                for (double[] pd : peds) {
                    mc.getTextureManager().bindTexture(TEX_CIRCLE_A);
                    drawFlatCircle(tes, b, cx + pd[0], cy + 0.06, cz + pd[1], 1.35, t * 0.45, (float) pd[2], (float) pd[3], (float) pd[4], 0.55f * pulse);
                    mc.getTextureManager().bindTexture(TEX_FLARE);
                    drawCameraBillboard(mc, tes, b, cx + pd[0], cy + 2.15, cz + pd[1], 0.65 * pulse, (float) pd[2], (float) pd[3], (float) pd[4], 0.82f);
                }
                drawGodRayCone(tes, b, cx, cy + 0.1, cz, 1.4, 2.6, 9.2, 1.0f, 0.84f, 0.44f, 0.13f);
            } else if (rm.type == GateLayout.TRAP && rm.style == GateLayout.TRAP_LASER_SWEEP && rm.state != 2) {
                // Pulsing Arcane Crystal Emitter core in the center of Laser Sweep Trap
                float pulse = 0.82f + 0.18f * (float) Math.sin(t * 7.0);
                mc.getTextureManager().bindTexture(TEX_FLARE);
                drawCameraBillboard(mc, tes, b, cx, cy + 1.55, cz, 1.05 * pulse, 0.78f, 0.42f, 1.0f, 0.92f);
                mc.getTextureManager().bindTexture(TEX_CIRCLE_A);
                drawFlatCircle(tes, b, cx, cy + 0.08, cz, 1.8, -t * 1.4, 0.78f, 0.42f, 1.0f, 0.52f);
            } else if (rm.type == GateLayout.PUZZLE) {
                if (rm.style == GateLayout.PUZ_STEPPING_STONES) {
                    // Elevated Golden Crown Beacon (+5 above floor)
                    mc.getTextureManager().bindTexture(TEX_CIRCLE_B);
                    drawFlatCircle(tes, b, cx, cy + 5.06, cz, 2.2, t * 0.4, 1.0f, 0.85f, 0.35f, 0.65f);
                    mc.getTextureManager().bindTexture(TEX_FLARE);
                    drawCameraBillboard(mc, tes, b, cx, cy + 6.3, cz, 0.95 + 0.12 * Math.sin(t * 3.5), 1.0f, 0.88f, 0.42f, 0.85f);
                    drawGodRayCone(tes, b, cx, cy + 5.1, cz, 1.0, 2.0, 7.2, 1.0f, 0.85f, 0.38f, 0.18f);
                } else {
                    mc.getTextureManager().bindTexture(TEX_CIRCLE_B);
                    drawFlatCircle(tes, b, cx, cy + 0.05, cz, 3.2, t * 0.22, 0.45f, 0.82f, 1.0f, 0.48f);
                    drawGodRayCone(tes, b, cx, cy + 0.1, cz, 1.1, 2.2, 11.8, 0.45f, 0.82f, 1.0f, 0.14f);
                    if (rm.style == GateLayout.PUZ_SIMON_PILLARS) {
                        drawObservatoryBeams(tes, b, cx, cy, cz, t);
                    }
                }
            } else if (rm.type == GateLayout.MINIBOSS) {
                // Champion Crucible Arena sigil + overhead beam
                mc.getTextureManager().bindTexture(TEX_RUNES);
                drawFlatCircle(tes, b, cx, cy + 0.06, cz, 4.4, -t * 0.22, 1.0f, 0.36f, 0.22f, 0.44f);
                drawGodRayCone(tes, b, cx, cy + 0.1, cz, 1.8, 3.4, 13.0, acc[0], acc[1], acc[2], 0.12f);
            } else if ((rm.type == GateLayout.COMBAT || rm.type == GateLayout.ELITE) && rm.style == GateLayout.STYLE_SUSPENSION) {
                // Hanging Suspension Arena: dramatic abyssal light shaft piercing the 15-block cavern!
                mc.getTextureManager().bindTexture(TEX_CIRCLE_A);
                drawFlatCircle(tes, b, cx, cy + 0.06, cz, 3.1, t * 0.20, acc[0], acc[1], acc[2], 0.42f);
                drawGodRayCone(tes, b, cx, cy - 6.0, cz, 2.0, 3.8, 19.5, acc[0], acc[1], acc[2], 0.12f);
            } else if ((rm.type == GateLayout.COMBAT || rm.type == GateLayout.ELITE) && rm.style == GateLayout.STYLE_ZIGGURAT) {
                // Temple Ziggurat summit sigil
                mc.getTextureManager().bindTexture(TEX_CIRCLE_B);
                drawFlatCircle(tes, b, cx, cy + 0.06, cz, 3.0, -t * 0.24, acc[0], acc[1], acc[2], 0.44f);
            } else if (rm.type == GateLayout.BOSS) {
                // Giant Rotating Boss Arena Floor Sigil + Cathedral Dome God-Ray + Rotating Monument Halo!
                mc.getTextureManager().bindTexture(TEX_RUNES);
                drawFlatCircle(tes, b, cx, cy + 0.05, cz, 6.2, t * 0.14, acc[0], acc[1], acc[2], 0.36f);
                mc.getTextureManager().bindTexture(TEX_CIRCLE_A);
                drawFlatCircle(tes, b, cx, cy + 0.07, cz, 3.4, -t * 0.26, acc[0], acc[1], acc[2], 0.44f);
                drawGodRayCone(tes, b, cx, cy + 0.1, cz, 2.8, 5.2, 18.2, acc[0], acc[1], acc[2], 0.11f);
                // Monumental rotating celestial halo behind the 3D Boss Monument
                GlStateManager.pushMatrix();
                GlStateManager.translate(cx, cy + 7.4, cz + 11.1);
                mc.getTextureManager().bindTexture(TEX_RUNES);
                drawVerticalDisc(tes, b, 0.0f, 0.0f, 0.0f, 5.2f, (float) (t * 0.18), acc[0], acc[1], acc[2], 0.44f);
                mc.getTextureManager().bindTexture(TEX_CIRCLE_B);
                drawVerticalDisc(tes, b, 0.0f, 0.0f, -0.06f, 3.8f, (float) (-t * 0.28), acc[0], acc[1], acc[2], 0.32f);
                GlStateManager.popMatrix();
            }
        }
    }

    // =========================================================================
    //  GEOMETRY & RENDERING HELPERS
    // =========================================================================

    /** Renders symmetric Left & Right 3D Hinged Gothic Double Doors (hinges at ±halfW, opening toward local +Z). */
    private static void renderDoubleDoors(Minecraft mc, ArcaneObjModel wing,
            double cx, double cy, double cz, float yawDeg, float halfW, float doorH, float openDeg,
            float r, float g, float bl) {
        // Baked gate_door_wing.uam spans X in [0.000, 0.320], Y in [0, 1], Z in [-0.070, 0.070]
        float sx = halfW / 0.320f;
        float sz = doorH * 0.85f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, cz);
        if (yawDeg != 0.0f) {
            GlStateManager.rotate(yawDeg, 0.0f, 1.0f, 0.0f);
        }
        // Left Wing: hinged at x = -halfW, swings outward toward +Z by -openDeg
        wing.renderScaled(mc, -halfW, 0.0, 0.0, sx, doorH, sz, -openDeg, r, g, bl, 1.0f);
        // Right Wing: mirrored (-sx), hinged at x = +halfW, swings outward toward +Z by +openDeg
        wing.renderScaled(mc, halfW, 0.0, 0.0, -sx, doorH, sz, openDeg, r, g, bl, 1.0f);
        GlStateManager.popMatrix();
    }

    /** Maps room wall direction (0 +X, 1 -X, 2 +Z, 3 -Z) to yaw so local +Z points INWARD into the room. */
    private static float doorYawInward(int d) {
        switch (d) {
            case 0: return -90.0f; // +X wall -> local +Z maps to -X (inward)
            case 1: return 90.0f;  // -X wall -> local +Z maps to +X (inward)
            case 2: return 180.0f; // +Z wall -> local +Z maps to -Z (inward)
            default: return 0.0f;  // -Z wall -> local +Z maps to +Z (inward)
        }
    }

    private static long doorKey(int gx, int gz, int d) {
        return (((long) gx & 0xFFFFL) << 24) | (((long) gz & 0xFFFFL) << 8) | (d & 0xFFL);
    }

    private static float[] rgbOf(int rgb) {
        return new float[]{
                ((rgb >> 16) & 0xFF) / 255.0f,
                ((rgb >> 8) & 0xFF) / 255.0f,
                (rgb & 0xFF) / 255.0f
        };
    }

    /** Evaluates perimeter point (x, y) on a pointed gothic ogive arch contour (24 segments). */
    private static void archPerimeter(int idx, int segs, float halfW, float fullH, float[] out) {
        // 0..segs: left bottom -> left jamb -> pointed apex -> right jamb -> right bottom
        float u = (float) idx / (float) segs;
        float jambH = fullH * 0.58f;
        if (u <= 0.20f) {
            float k = u / 0.20f;
            out[0] = -halfW;
            out[1] = 0.04f + k * (jambH - 0.04f);
        } else if (u <= 0.50f) {
            float k = (u - 0.20f) / 0.30f; // left ogive curve to pointed apex
            double ang = k * Math.PI * 0.5;
            out[0] = -halfW * (float) Math.cos(ang);
            out[1] = jambH + (fullH - jambH) * (float) Math.pow(Math.sin(ang), 0.78);
        } else if (u <= 0.80f) {
            float k = (u - 0.50f) / 0.30f; // pointed apex down right ogive curve
            double ang = k * Math.PI * 0.5;
            out[0] = halfW * (float) Math.sin(ang);
            out[1] = jambH + (fullH - jambH) * (float) Math.pow(Math.cos(ang), 0.78);
        } else {
            float k = (u - 0.80f) / 0.20f;
            out[0] = halfW;
            out[1] = jambH - k * (jambH - 0.04f);
        }
    }

    private static void drawPointedArchFill(Tessellator tes, BufferBuilder b, float halfW, float fullH, float z,
            float cr, float cg, float cb, float ca, float er, float eg, float eb, float ea) {
        final int segs = 24;
        float[] p0 = new float[2];
        float[] p1 = new float[2];
        float cy = fullH * 0.45f;
        b.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < segs; ++i) {
            archPerimeter(i, segs, halfW, fullH, p0);
            archPerimeter(i + 1, segs, halfW, fullH, p1);
            b.pos(0.0, cy, z).color(cr, cg, cb, ca).endVertex();
            b.pos(p0[0], p0[1], z).color(er, eg, eb, ea).endVertex();
            b.pos(p1[0], p1[1], z).color(er, eg, eb, ea).endVertex();
        }
        // Close bottom edge cleanly
        b.pos(0.0, cy, z).color(cr, cg, cb, ca).endVertex();
        b.pos(halfW, 0.04f, z).color(er, eg, eb, ea).endVertex();
        b.pos(-halfW, 0.04f, z).color(er, eg, eb, ea).endVertex();
        tes.draw();
    }

    private static void drawPointedArchSwirl(Tessellator tes, BufferBuilder b, float halfW, float fullH, float z,
            float spin, float r, float g, float bl, float a) {
        final int segs = 24;
        float[] p0 = new float[2];
        float[] p1 = new float[2];
        float cy = fullH * 0.46f;
        float cs = (float) Math.cos(spin);
        float sn = (float) Math.sin(spin);
        b.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < segs; ++i) {
            archPerimeter(i, segs, halfW, fullH, p0);
            archPerimeter(i + 1, segs, halfW, fullH, p1);
            float u0 = (p0[0] / (halfW * 2.0f));
            float v0 = ((p0[1] - cy) / (fullH * 0.92f));
            float u1 = (p1[0] / (halfW * 2.0f));
            float v1 = ((p1[1] - cy) / (fullH * 0.92f));
            float tu0 = 0.5f + u0 * cs - v0 * sn;
            float tv0 = 0.5f + u0 * sn + v0 * cs;
            float tu1 = 0.5f + u1 * cs - v1 * sn;
            float tv1 = 0.5f + u1 * sn + v1 * cs;
            b.pos(0.0, cy, z).tex(0.5, 0.5).color(Math.min(1.0f, r + 0.4f), Math.min(1.0f, g + 0.4f), Math.min(1.0f, bl + 0.4f), a).endVertex();
            b.pos(p0[0], p0[1], z).tex(tu0, tv0).color(r, g, bl, a * 0.55f).endVertex();
            b.pos(p1[0], p1[1], z).tex(tu1, tv1).color(r, g, bl, a * 0.55f).endVertex();
        }
        tes.draw();
    }

    private static void drawPointedArchRim(Tessellator tes, BufferBuilder b, float halfW, float fullH, float z,
            float r, float g, float bl, float a) {
        final int segs = 24;
        float[] p0 = new float[2];
        float[] p1 = new float[2];
        float cy = fullH * 0.45f;
        float inner = 0.91f;
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < segs; ++i) {
            archPerimeter(i, segs, halfW, fullH, p0);
            archPerimeter(i + 1, segs, halfW, fullH, p1);
            float ix0 = p0[0] * inner, iy0 = cy + (p0[1] - cy) * inner;
            float ix1 = p1[0] * inner, iy1 = cy + (p1[1] - cy) * inner;
            b.pos(p0[0], p0[1], z).color(r, g, bl, a).endVertex();
            b.pos(p1[0], p1[1], z).color(r, g, bl, a).endVertex();
            b.pos(ix1, iy1, z).color(r, g, bl, 0.0f).endVertex();
            b.pos(ix0, iy0, z).color(r, g, bl, 0.0f).endVertex();
            b.pos(p0[0], p0[1], -z).color(r, g, bl, a).endVertex();
            b.pos(p1[0], p1[1], -z).color(r, g, bl, a).endVertex();
            b.pos(ix1, iy1, -z).color(r, g, bl, 0.0f).endVertex();
            b.pos(ix0, iy0, -z).color(r, g, bl, 0.0f).endVertex();
        }
        tes.draw();
    }

    private static void drawBreakCracks(Tessellator tes, BufferBuilder b, double t, int seed) {
        Random rr = new Random((long) (t * 4.0) * 197L + seed * 31L);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 6; ++i) {
            double ang = (i * Math.PI * 2.0 / 6.0) + (rr.nextDouble() - 0.5) * 0.5;
            double len = 1.4 + rr.nextDouble() * 1.4;
            double px = 0.0, py = 2.2;
            for (int seg = 0; seg < 3; ++seg) {
                double step = len / 3.0;
                double nx = px + Math.cos(ang) * step + (rr.nextDouble() - 0.5) * 0.35;
                double ny = py + Math.sin(ang) * step + (rr.nextDouble() - 0.5) * 0.35;
                double hw = 0.055 * (1.0 - seg * 0.25);
                b.pos(px, py - hw, 0.14).color(1.0f, 0.20f, 0.15f, 0.90f).endVertex();
                b.pos(nx, ny - hw, 0.14).color(1.0f, 0.85f, 0.75f, 0.85f).endVertex();
                b.pos(nx, ny + hw, 0.14).color(1.0f, 0.85f, 0.75f, 0.85f).endVertex();
                b.pos(px, py + hw, 0.14).color(1.0f, 0.20f, 0.15f, 0.90f).endVertex();
                px = nx;
                py = ny;
            }
        }
        tes.draw();
    }

    private static void drawVerticalDisc(Tessellator tes, BufferBuilder b, float cx, float cy, float z,
            float rad, float rot, float r, float g, float bl, float a) {
        float c = (float) Math.cos(rot) * rad;
        float s = (float) Math.sin(rot) * rad;
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        b.pos(cx - c + s, cy - s - c, z).tex(0.0, 0.0).color(r, g, bl, a).endVertex();
        b.pos(cx + c + s, cy + s - c, z).tex(1.0, 0.0).color(r, g, bl, a).endVertex();
        b.pos(cx + c - s, cy + s + c, z).tex(1.0, 1.0).color(r, g, bl, a).endVertex();
        b.pos(cx - c - s, cy - s + c, z).tex(0.0, 1.0).color(r, g, bl, a).endVertex();
        tes.draw();
    }

    private static void drawFlatCircle(Tessellator tes, BufferBuilder b, double cx, double y, double cz,
            double rad, double rot, float r, float g, float bl, float a) {
        double c = Math.cos(rot) * rad;
        double s = Math.sin(rot) * rad;
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        b.pos(cx - c + s, y, cz - s - c).tex(0.0, 0.0).color(r, g, bl, a).endVertex();
        b.pos(cx + c + s, y, cz + s - c).tex(1.0, 0.0).color(r, g, bl, a).endVertex();
        b.pos(cx + c - s, y, cz + s + c).tex(1.0, 1.0).color(r, g, bl, a).endVertex();
        b.pos(cx - c - s, y, cz - s + c).tex(0.0, 1.0).color(r, g, bl, a).endVertex();
        tes.draw();
    }

    /** Soft descending volumetric cathedral light shaft (untextured additive cone fading smoothly top & bottom). */
    private static void drawGodRayCone(Tessellator tes, BufferBuilder b, double cx, double baseY, double cz,
            double rTop, double rBot, double height, float r, float g, float bl, float a) {
        GlStateManager.disableTexture2D();
        final int slices = 14;
        double topY = baseY + height;
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < slices; ++i) {
            double a0 = 2.0 * Math.PI * i / slices;
            double a1 = 2.0 * Math.PI * (i + 1) / slices;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            b.pos(cx + c0 * rBot, baseY, cz + s0 * rBot).color(r, g, bl, 0.0f).endVertex();
            b.pos(cx + c1 * rBot, baseY, cz + s1 * rBot).color(r, g, bl, 0.0f).endVertex();
            b.pos(cx + c1 * rTop, topY, cz + s1 * rTop).color(r, g, bl, a).endVertex();
            b.pos(cx + c0 * rTop, topY, cz + s0 * rTop).color(r, g, bl, a).endVertex();
        }
        tes.draw();
        GlStateManager.enableTexture2D();
    }

    /** Glowing 3D arcane ley-beams connecting the 4 Puzzle Observatory obelisk tops to the central dome crystal. */
    private static void drawObservatoryBeams(Tessellator tes, BufferBuilder b, double cx, double cy, double cz, double t) {
        GlStateManager.disableTexture2D();
        double[][] obs = {{4.0, 4.0}, {-4.0, 4.0}, {-4.0, -4.0}, {4.0, -4.0}};
        double topY = cy + 11.8;
        float pulse = 0.65f + 0.25f * (float) Math.sin(t * 3.2);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (double[] o : obs) {
            double x0 = cx + o[0], y0 = cy + 6.4, z0 = cz + o[1];
            double hw = 0.12;
            b.pos(x0 - hw, y0, z0).color(0.45f, 0.84f, 1.0f, 0.55f * pulse).endVertex();
            b.pos(x0 + hw, y0, z0).color(0.45f, 0.84f, 1.0f, 0.55f * pulse).endVertex();
            b.pos(cx + hw * 0.6, topY, cz).color(0.85f, 0.96f, 1.0f, 0.80f * pulse).endVertex();
            b.pos(cx - hw * 0.6, topY, cz).color(0.85f, 0.96f, 1.0f, 0.80f * pulse).endVertex();

            b.pos(x0, y0, z0 - hw).color(0.45f, 0.84f, 1.0f, 0.55f * pulse).endVertex();
            b.pos(x0, y0, z0 + hw).color(0.45f, 0.84f, 1.0f, 0.55f * pulse).endVertex();
            b.pos(cx, topY, cz + hw * 0.6).color(0.85f, 0.96f, 1.0f, 0.80f * pulse).endVertex();
            b.pos(cx, topY, cz - hw * 0.6).color(0.85f, 0.96f, 1.0f, 0.80f * pulse).endVertex();
        }
        tes.draw();
        GlStateManager.enableTexture2D();
    }

    private static void drawCameraBillboard(Minecraft mc, Tessellator tes, BufferBuilder b,
            double cx, double cy, double cz, double rad, float r, float g, float bl, float a) {
        double rx = ActiveRenderInfo.getRotationX() * rad;
        double rz = ActiveRenderInfo.getRotationZ() * rad;
        double ux = ActiveRenderInfo.getRotationYZ() * rad;
        double uy = ActiveRenderInfo.getRotationXZ() * rad;
        double uz = ActiveRenderInfo.getRotationXY() * rad;
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        b.pos(cx - rx - ux, cy - uy, cz - rz - uz).tex(0.0, 0.0).color(r, g, bl, a).endVertex();
        b.pos(cx - rx + ux, cy + uy, cz - rz + uz).tex(0.0, 1.0).color(r, g, bl, a).endVertex();
        b.pos(cx + rx + ux, cy + uy, cz + rz + uz).tex(1.0, 1.0).color(r, g, bl, a).endVertex();
        b.pos(cx + rx - ux, cy - uy, cz + rz - uz).tex(1.0, 0.0).color(r, g, bl, a).endVertex();
        tes.draw();
    }
}
