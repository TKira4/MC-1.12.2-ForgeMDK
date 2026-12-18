package com.imba.undyingarcana;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Jujutsu Kaisen & God Wand inspired enclosed Domain Expansion renderer:
 * - 3-beat expansion: Hand seal -> pitch-black liquid barrier dome sealing overhead -> Innate Domain manifestation
 * - Infinite-depth skybox via WorldProvider.setSkyRenderer (Blood Eclipse, Unlimited Void Black Hole + Galactic Info Streams)
 * - Tight GL_LINEAR horizon fog hiding 100% of vanilla terrain beyond the barrier perimeter
 * - Translucent inner cursed-energy barrier shell that shimmers when approached + glowing shatter cracks on collapse
 * - Theme-unique 3D interior phenomena: Shrine air Dismantle cuts, 24 floating Spirit Blades, Caster-only floor circles.
 */
@SideOnly(Side.CLIENT)
public final class DomainClient {
    private static final ResourceLocation SKY_VOID = new ResourceLocation("undyingarcana", "textures/fx/domain_sky_void.png");
    private static final ResourceLocation SKY_SHRINE = new ResourceLocation("undyingarcana", "textures/fx/domain_sky_shrine.png");
    private static final ResourceLocation SKY_ARCANE = new ResourceLocation("undyingarcana", "textures/fx/domain_sky_arcane.png");
    private static final ResourceLocation SKY_INFERNO = new ResourceLocation("undyingarcana", "textures/fx/domain_sky_inferno.png");
    private static final ResourceLocation BARRIER_OUTER = new ResourceLocation("undyingarcana", "textures/fx/domain_barrier_outer.png");
    private static final ResourceLocation CIRCLE_RUNES = new ResourceLocation("undyingarcana", "textures/fx/domain_circle_runes.png");
    private static final ResourceLocation SLASH_TEX = new ResourceLocation("undyingarcana", "textures/fx/slash_trail.png");
    private static final ResourceLocation FLARE_TEX = new ResourceLocation("undyingarcana", "textures/fx/vfx_flare.png");

    private static final Map<Long, LiveDom> LIVE = new LinkedHashMap<>();
    private static final Random PARTICLE_RNG = new Random();

    public static boolean hasActive() {
        return !LIVE.isEmpty() || openFxLeft > 0;
    }
    private static World lastWorld;
    private static World skyWorld;
    private static int skyDim = Integer.MIN_VALUE;
    private static boolean skyActive;
    private static IRenderHandler prevSky;
    private static IRenderHandler prevClouds;

    private static String bannerTitle = "";
    private static String bannerSub = "";
    private static int bannerEl;
    private static int bannerLeft;
    private static int bannerTotal = 66;
    private static int openFxLeft;
    private static int openFxTotal = 20;
    private static int openFxEl;
    private static boolean openSnapFired;
    private static Vec3d openSnapPos;

    private static final IRenderHandler EMPTY_CLOUDS = new IRenderHandler() {
        @Override
        public void render(float partialTicks, WorldClient world, Minecraft mc) {
        }
    };

    private static final IRenderHandler SKY_RENDERER = new IRenderHandler() {
        @Override
        public void render(float pt, WorldClient world, Minecraft mc) {
            Entity view = mc.getRenderViewEntity();
            LiveDom d = interiorAt(view, pt);
            if (d == null || DebugToggles.noFx || FxCine.off) {
                if (prevSky != null) {
                    prevSky.render(pt, world, mc);
                }
                return;
            }
            renderInfiniteSky(mc, d, pt);
        }
    };

    private static final class LiveDom {
        final long id;
        double x, y, z;
        float radius;
        int shape, pattern, fxEl, src, arch, law, realm;
        int totalTicks;
        float ageTicks;
        long lastSyncTick;
        int clientAge;
        boolean closing;
        boolean hold;
        int closeLeft;
        String title = "";
        String sub = "";

        LiveDom(long id) {
            this.id = id;
        }
    }

    private static final class ClashState {
        boolean active;
        float balance = 0.5f;
        float renderBalance = 0.5f;
        int ticksLeft;
        int totalTicks = 100;
        int playerRealm;
        int bossRealm;
        String playerName = "";
        String bossName = "";
        float midX, midY, midZ;
        float dirX = 1.0f, dirZ;
        int surgeCd;
    }

    private static final ClashState CLASH = new ClashState();

    public static void receiveClash(SkillNet.MsgClashSync m) {
        if (m == null || !m.active) {
            CLASH.active = false;
            CLASH.ticksLeft = 0;
            return;
        }
        if (!CLASH.active) {
            CLASH.renderBalance = m.balance;
        }
        CLASH.active = true;
        CLASH.balance = Math.max(0.0f, Math.min(1.0f, m.balance));
        CLASH.ticksLeft = Math.max(0, m.ticksLeft);
        CLASH.totalTicks = Math.max(1, m.totalTicks);
        CLASH.playerRealm = Math.max(0, Math.min(DomainCatalog.COUNT - 1, m.playerRealm));
        CLASH.bossRealm = Math.max(0, Math.min(DomainCatalog.COUNT - 1, m.bossRealm));
        CLASH.playerName = m.playerName == null ? "" : m.playerName;
        CLASH.bossName = m.bossName == null ? "" : m.bossName;
        CLASH.midX = m.midX;
        CLASH.midY = m.midY;
        CLASH.midZ = m.midZ;
        CLASH.dirX = m.dirX;
        CLASH.dirZ = m.dirZ;
        CLASH.surgeCd = Math.max(0, m.surgeCd);
    }

    public static void receive(SkillNet.MsgDomainSync m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            return;
        }
        if (lastWorld != mc.world) {
            restoreSky(mc);
            LIVE.clear();
            lastWorld = mc.world;
        }
        if (!m.active) {
            LiveDom old = LIVE.get(m.id);
            if (old != null) {
                old.closing = true;
                old.closeLeft = 14;
            }
            return;
        }
        LiveDom d = LIVE.get(m.id);
        boolean isNew = d == null;
        if (isNew) {
            d = new LiveDom(m.id);
            LIVE.put(m.id, d);
        }
        d.x = m.x;
        d.y = m.y;
        d.z = m.z;
        d.radius = Math.max(2.0f, m.radius);
        d.shape = m.shape;
        d.pattern = m.pattern;
        d.fxEl = m.fxEl;
        d.src = m.src;
        d.arch = m.arch;
        d.law = m.law;
        d.realm = Math.max(0, Math.min(DomainCatalog.COUNT - 1, m.realm));
        d.totalTicks = Math.max(40, m.totalTicks);
        d.ageTicks = m.ageTicks;
        d.lastSyncTick = mc.world.getTotalWorldTime();
        d.closing = false;
        d.hold = m.hold;
        if (m.title != null && !m.title.isEmpty()) {
            d.title = m.title;
        }
        if (m.subtitle != null) {
            d.sub = m.subtitle;
        }

        if (isNew && m.ageTicks > 65) {
            // Joined an already-open domain: skip erection replay
            d.clientAge = 60;
        } else if (isNew && m.ageTicks <= 30 && mc.player != null) {
            d.clientAge = 0;
            double distSq = mc.player.getDistanceSq(m.x, m.y, m.z);
            if (distSq <= 64.0 * 64.0 && m.title != null && !m.title.isEmpty()) {
                bannerTitle = m.title;
                bannerSub = m.subtitle == null ? "" : m.subtitle;
                bannerEl = m.fxEl;
                bannerTotal = 74;
                bannerLeft = 74;
            }
            if (distSq <= 54.0 * 54.0) {
                openFxTotal = 28;
                openFxLeft = 28;
                openFxEl = m.fxEl;
                openSnapFired = false;
                openSnapPos = new Vec3d(m.x, m.y + 1.5, m.z);
            }
        }
    }

    /** Where the player stood before this tick's movement. */
    private static Vec3d before;

    /**
     * The barrier as a solid wall for this player: movement that leads out is cut short, so one slides along it
     * instead of being thrown back by the server. Being moved by the server (between ticks) is never undone here.
     */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        Minecraft mc = Minecraft.getMinecraft();
        if (p != mc.player || LIVE.isEmpty()) {
            return;
        }
        if (e.phase == TickEvent.Phase.START) {
            before = new Vec3d(p.posX, p.posY, p.posZ);
            return;
        }
        Vec3d a = before;
        before = null;
        if (a == null || p.isCreative() || p.isSpectator() || p.isRiding() || !p.isEntityAlive()) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        for (LiveDom d : LIVE.values()) {
            if (!d.hold || d.closing || now - d.lastSyncTick > 60L || !walled(d, a.x, a.y, a.z) || walled(d, p.posX, p.posY, p.posZ)) {
                continue;
            }
            double x = a.x, y = a.y, z = a.z;
            // round walls: the same step, drawn in toward the middle just enough
            double lo = 0.0, hi = 1.0;
            for (int i = 0; i < 14 && d.shape != 3; ++i) {
                double k = (lo + hi) * 0.5;
                if (walled(d, d.x + (p.posX - d.x) * k, p.posY, d.z + (p.posZ - d.z) * k)) {
                    lo = k;
                } else {
                    hi = k;
                }
            }
            if (lo > 0.8) {
                x = d.x + (p.posX - d.x) * lo;
                y = p.posY;
                z = d.z + (p.posZ - d.z) * lo;
            }
            // flat walls, ceilings and the ring's inner wall: each direction that leads out is dropped
            for (int i = 0; i < 2 && lo <= 0.8; ++i) {
                x = walled(d, p.posX, y, z) ? p.posX : x;
                z = walled(d, x, y, p.posZ) ? p.posZ : z;
                y = walled(d, x, p.posY, z) ? p.posY : y;
            }
            if (!p.world.getCollisionBoxes(p, p.getEntityBoundingBox().offset(x - p.posX, y - p.posY, z - p.posZ)).isEmpty()) {
                x = a.x;
                y = a.y;
                z = a.z;
            }
            p.motionX = Math.abs(x - a.x) < Math.abs(p.motionX) ? x - a.x : p.motionX;
            p.motionY = y == p.posY ? p.motionY : 0.0;
            p.motionZ = Math.abs(z - a.z) < Math.abs(p.motionZ) ? z - a.z : p.motionZ;
            p.setPosition(x, y, z);
            if (now % 10L == 0L) {
                p.sendStatusMessage(new net.minecraft.util.text.TextComponentString(SpellDomains.NO_WAY_OUT), true);
            }
        }
    }

    private static boolean walled(LiveDom d, double x, double y, double z) {
        return SpellDomains.walled(d.shape, d.radius, x - d.x, y - d.y, z - d.z, 0.5);
    }

    private static void restoreSky(Minecraft mc) {
        if (!skyActive) {
            return;
        }
        if (mc != null && mc.world != null && mc.world.provider != null
                && mc.world == skyWorld && mc.world.provider.getDimension() == skyDim) {
            if (mc.world.provider.getSkyRenderer() == SKY_RENDERER) {
                mc.world.provider.setSkyRenderer(prevSky);
            }
            if (mc.world.provider.getCloudRenderer() == EMPTY_CLOUDS) {
                mc.world.provider.setCloudRenderer(prevClouds);
            }
        }
        skyActive = false;
        skyWorld = null;
        skyDim = Integer.MIN_VALUE;
        prevSky = null;
        prevClouds = null;
    }

    private static void ensureSky(Minecraft mc, boolean want) {
        if (mc == null || mc.world == null || mc.world.provider == null) {
            restoreSky(mc);
            return;
        }
        int curDim = mc.world.provider.getDimension();
        if (skyActive && (mc.world != skyWorld || curDim != skyDim || !want)) {
            restoreSky(mc);
        }
        if (want && !skyActive) {
            skyWorld = mc.world;
            skyDim = curDim;
            prevSky = mc.world.provider.getSkyRenderer();
            prevClouds = mc.world.provider.getCloudRenderer();
            mc.world.provider.setSkyRenderer(SKY_RENDERER);
            mc.world.provider.setCloudRenderer(EMPTY_CLOUDS);
            skyActive = true;
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        restoreSky(Minecraft.getMinecraft());
        ArcaneShaders.clearDomainGrading();
        LIVE.clear();
        CLASH.active = false;
        bannerLeft = 0;
        openFxLeft = 0;
        lastWorld = null;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            restoreSky(mc);
            LIVE.clear();
            bannerLeft = 0;
            openFxLeft = 0;
            lastWorld = null;
            return;
        }
        if (lastWorld != mc.world) {
            restoreSky(mc);
            LIVE.clear();
            bannerLeft = 0;
            openFxLeft = 0;
            lastWorld = mc.world;
        }
        if (mc.isGamePaused()) {
            return;
        }
        if (bannerLeft > 0) {
            --bannerLeft;
        }
        if (CLASH.active) {
            CLASH.renderBalance += (CLASH.balance - CLASH.renderBalance) * 0.28f;
            if (CLASH.ticksLeft > 0) {
                --CLASH.ticksLeft;
            }
            if (CLASH.surgeCd > 0) {
                --CLASH.surgeCd;
            }
        }
        if (openFxLeft > 0) {
            --openFxLeft;
            if (!openSnapFired && openFxLeft <= 20 && openSnapPos != null) {
                openSnapFired = true;
                ArcaneShaders.triggerShockwave(openSnapPos, 1.35f, 22);
                ArcaneShaders.triggerRadialBlur(openSnapPos, 0.38f, 14);
            }
        }
        long now = mc.world.getTotalWorldTime();
        Iterator<LiveDom> it = LIVE.values().iterator();
        while (it.hasNext()) {
            LiveDom d = it.next();
            d.clientAge++;
            if (d.closing) {
                if (--d.closeLeft <= 0) {
                    it.remove();
                }
                continue;
            }
            if (d.clientAge <= 56 && !DebugToggles.noFx && !FxCine.off) {
                DomainErectionFX.tickSound(mc, themeIndex(d), d.clientAge, d.x, d.y, d.z);
            }
            if (now - d.lastSyncTick > 100L) {
                it.remove();
            }
        }
        LiveDom inside = (!DebugToggles.noFx && !FxCine.off) ? interiorAt(mc.getRenderViewEntity(), 1.0f) : null;
        ensureSky(mc, inside != null);
        applyDomainGrading(inside, 1.0f);
        if (inside != null && now % 2L == 0L && !DebugToggles.noMeshFx) {
            spawnAmbientParticles(mc, inside);
        }
    }

    private static void spawnAmbientParticles(Minecraft mc, LiveDom d) {
        ResourceLocation sky = skyFor(d);
        EnumParticleTypes type = sky == SKY_SHRINE ? EnumParticleTypes.SMOKE_NORMAL
                : (sky == SKY_INFERNO ? EnumParticleTypes.FLAME
                : (sky == SKY_ARCANE ? EnumParticleTypes.ENCHANTMENT_TABLE : EnumParticleTypes.PORTAL));
        double spread = Math.max(6.0, d.radius * 0.78);
        for (int i = 0; i < 3; ++i) {
            double ang = PARTICLE_RNG.nextDouble() * Math.PI * 2.0;
            double rr = Math.sqrt(PARTICLE_RNG.nextDouble()) * spread;
            double px = d.x + Math.cos(ang) * rr;
            double pz = d.z + Math.sin(ang) * rr;
            double py = d.y + 0.3 + PARTICLE_RNG.nextDouble() * 5.5;
            double vy = sky == SKY_ARCANE ? 0.025 : (sky == SKY_VOID ? -0.015 : 0.02);
            mc.world.spawnParticle(type, px, py, pz, (PARTICLE_RNG.nextDouble() - 0.5) * 0.02, vy, (PARTICLE_RNG.nextDouble() - 0.5) * 0.02);
        }
    }

    private static LiveDom interiorAt(Entity view, float pt) {
        if (view == null || LIVE.isEmpty()) {
            return null;
        }
        double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt + view.getEyeHeight();
        double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        LiveDom best = null;
        double bd = Double.MAX_VALUE;
        for (LiveDom d : LIVE.values()) {
            if (d.closing) {
                continue;
            }
            double dx = vx - d.x;
            double dy = vy - d.y;
            double dz = vz - d.z;
            double distSq = dx * dx + dy * dy + dz * dz;
            double rr = d.radius + 0.65;
            if (distSq <= rr * rr && distSq < bd) {
                bd = distSq;
                best = d;
            }
        }
        return best;
    }

    private static float[] fogRgb(LiveDom d) {
        switch (themeIndex(d)) {
            case DomainCatalog.SHRINE:    return new float[] { 0.095f, 0.068f, 0.075f };
            case DomainCatalog.FROZEN:    return new float[] { 0.085f, 0.115f, 0.155f };
            case DomainCatalog.VOID:      return new float[] { 0.024f, 0.030f, 0.058f };
            case DomainCatalog.CALDERA:   return new float[] { 0.125f, 0.088f, 0.075f };
            case DomainCatalog.THUNDER:   return new float[] { 0.072f, 0.085f, 0.120f };
            case DomainCatalog.CATHEDRAL: return new float[] { 0.300f, 0.270f, 0.240f };
            case DomainCatalog.GALE:      return new float[] { 0.240f, 0.320f, 0.360f };
            case DomainCatalog.BASTION:   return new float[] { 0.165f, 0.140f, 0.120f };
            case DomainCatalog.VENOM:     return new float[] { 0.055f, 0.075f, 0.082f };
            default:                      return new float[] { 0.085f, 0.048f, 0.060f };
        }
    }

    private static int themeIndex(LiveDom d) {
        return d == null ? 0 : Math.max(0, Math.min(DomainCatalog.COUNT - 1, d.realm));
    }

    private static void applyDomainGrading(LiveDom d, float pt) {
        if (d == null || DebugToggles.noFx || FxCine.off) {
            ArcaneShaders.clearDomainGrading();
            return;
        }
        float openK = Math.min(1.0f, Math.max(0.15f, (float) ((d.clientAge + pt) / 34.0)));
        switch (themeIndex(d)) {
            case DomainCatalog.SHRINE:
                ArcaneShaders.setDomainGrading(openK * 0.46f, 0.88f, 1.09f, 0.22f, 1.05f, 0.96f, 0.96f); break;
            case DomainCatalog.FROZEN:
                ArcaneShaders.setDomainGrading(openK * 0.44f, 0.86f, 1.08f, 0.18f, 0.94f, 0.99f, 1.06f); break;
            case DomainCatalog.VOID:
                ArcaneShaders.setDomainGrading(openK * 0.52f, 0.86f, 1.12f, 0.26f, 0.95f, 0.98f, 1.07f); break;
            case DomainCatalog.CALDERA:
                ArcaneShaders.setDomainGrading(openK * 0.48f, 0.86f, 1.10f, 0.22f, 1.07f, 0.96f, 0.91f); break;
            case DomainCatalog.THUNDER:
                ArcaneShaders.setDomainGrading(openK * 0.46f, 0.85f, 1.10f, 0.24f, 0.94f, 0.98f, 1.06f); break;
            case DomainCatalog.CATHEDRAL:
                ArcaneShaders.setDomainGrading(openK * 0.40f, 0.92f, 1.06f, 0.12f, 1.05f, 1.01f, 0.95f); break;
            case DomainCatalog.GALE:
                ArcaneShaders.setDomainGrading(openK * 0.40f, 0.90f, 1.06f, 0.14f, 0.96f, 1.02f, 1.03f); break;
            case DomainCatalog.BASTION:
                ArcaneShaders.setDomainGrading(openK * 0.44f, 0.86f, 1.08f, 0.18f, 1.05f, 0.99f, 0.92f); break;
            case DomainCatalog.VENOM:
                ArcaneShaders.setDomainGrading(openK * 0.46f, 0.86f, 1.09f, 0.22f, 0.94f, 1.03f, 0.97f); break;
            default:
                ArcaneShaders.setDomainGrading(openK * 0.48f, 0.85f, 1.10f, 0.26f, 1.06f, 0.94f, 0.96f); break;
        }
    }

    @SubscribeEvent
    public void onFogColor(EntityViewRenderEvent.FogColors e) {
        if (DebugToggles.noFx || FxCine.off) {
            ensureSky(Minecraft.getMinecraft(), false);
            ArcaneShaders.clearDomainGrading();
            return;
        }
        LiveDom d = interiorAt(e.getEntity(), (float) e.getRenderPartialTicks());
        ensureSky(Minecraft.getMinecraft(), d != null);
        applyDomainGrading(d, (float) e.getRenderPartialTicks());
        if (d == null) {
            return;
        }
        float openK = Math.min(1.0f, Math.max(0.15f, (float) ((d.clientAge + e.getRenderPartialTicks()) / 32.0)));
        float[] tgt = fogRgb(d);
        float k = 0.94f * openK;
        e.setRed(e.getRed() + (tgt[0] - e.getRed()) * k);
        e.setGreen(e.getGreen() + (tgt[1] - e.getGreen()) * k);
        e.setBlue(e.getBlue() + (tgt[2] - e.getBlue()) * k);
    }

    @SubscribeEvent
    public void onRenderFog(EntityViewRenderEvent.RenderFogEvent e) {
        if (DebugToggles.noFx || FxCine.off) {
            return;
        }
        LiveDom d = interiorAt(e.getEntity(), (float) e.getRenderPartialTicks());
        if (d == null) {
            return;
        }
        float openK = Math.min(1.0f, Math.max(0.18f, (float) ((d.clientAge + e.getRenderPartialTicks()) / 36.0)));
        float curFar = Math.max(24.0f, e.getFarPlaneDistance());
        // Reach 100% fog opacity right at barrier perimeter (r * 1.04) so zero outside vanilla trees/hills leak through!
        float far = Math.max(14.0f, d.radius * 1.04f);
        float start = Math.max(3.5f, d.radius * 0.34f);
        float targetFar = curFar + (far - curFar) * openK;
        float targetStart = curFar * 0.25f + (start - curFar * 0.25f) * openK;
        GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
        GlStateManager.setFogStart(targetStart);
        GlStateManager.setFogEnd(Math.max(targetStart + 5.0f, targetFar));
    }

    private static void renderInfiniteSky(Minecraft mc, LiveDom d, float pt) {
        ResourceLocation sky = skyFor(d);
        float[] cr = FxClient.core(d.fxEl);
        float[] mn = FxClient.main(d.fxEl);
        float[] fog = fogRgb(d);
        double t = d.ageTicks + pt;
        float openK = (float) Math.min(1.0, (d.clientAge + pt) / 34.0);
        float q = Math.max(0.5f, Math.min(1.25f, FxPerf.q));
        int slices = Math.max(24, Math.round(36 * q));
        int stacks = Math.max(12, Math.round(18 * q));

        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        GlStateManager.disableLighting();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.enableTexture2D();

        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();

        // 1) Real-time 4K-crisp procedural GLSL Domain Skybox (zero PNG stretch or seams!)
        double r = 96.0;
        double phiMin = -Math.PI * 0.48;
        double phiMax = Math.PI * 0.48;
        double phiSpan = phiMax - phiMin;
        if (ArcaneSurfaceShaders.beginDomainSky((float) (t * 0.05), themeIndex(d), openK, fog, cr, mn)) {
            GlStateManager.disableTexture2D();
            try {
                b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
                for (int s = 0; s < stacks; ++s) {
                    double u0 = (double) s / (double) stacks;
                    double u1 = (double) (s + 1) / (double) stacks;
                    double p0 = phiMin + phiSpan * u0;
                    double p1 = phiMin + phiSpan * u1;
                    double y0 = Math.sin(p0) * r;
                    double y1 = Math.sin(p1) * r;
                    double rr0 = Math.cos(p0) * r;
                    double rr1 = Math.cos(p1) * r;
                    for (int i = 0; i < slices; ++i) {
                        double th0 = 2.0 * Math.PI * i / slices;
                        double th1 = 2.0 * Math.PI * (i + 1) / slices;
                        double c0 = Math.cos(th0), s0 = Math.sin(th0);
                        double c1 = Math.cos(th1), s1 = Math.sin(th1);
                        b.pos(c0 * rr0, y0, s0 * rr0).endVertex();
                        b.pos(c1 * rr0, y0, s1 * rr0).endVertex();
                        b.pos(c1 * rr1, y1, s1 * rr1).endVertex();
                        b.pos(c0 * rr1, y1, s0 * rr1).endVertex();
                    }
                }
                tes.draw();
            } finally {
                ArcaneSurfaceShaders.end();
            }
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.depthMask(true);
            GlStateManager.enableCull();
            GlStateManager.enableAlpha();
            GlStateManager.shadeModel(GL11.GL_FLAT);
            GlStateManager.disableBlend();
            GlStateManager.enableFog();
            GlStateManager.enableTexture2D();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            return;
        }

        // Fallback PNG skybox if driver lacks GLSL 1.20 support
        mc.getTextureManager().bindTexture(sky);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        double uShift = t * 0.00055;
        float tr = Math.min(1.0f, 0.78f + mn[0] * 0.14f);
        float tg = Math.min(1.0f, 0.78f + mn[1] * 0.14f);
        float tb = Math.min(1.0f, 0.78f + mn[2] * 0.14f);

        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int s = 0; s < stacks; ++s) {
            double u0 = (double) s / (double) stacks;
            double u1 = (double) (s + 1) / (double) stacks;
            double p0 = phiMin + phiSpan * u0;
            double p1 = phiMin + phiSpan * u1;
            double y0 = Math.sin(p0) * r;
            double y1 = Math.sin(p1) * r;
            double rr0 = Math.cos(p0) * r;
            double rr1 = Math.cos(p1) * r;
            float tv0 = (float) (1.0 - u0);
            float tv1 = (float) (1.0 - u1);
            for (int i = 0; i < slices; ++i) {
                double th0 = 2.0 * Math.PI * i / slices;
                double th1 = 2.0 * Math.PI * (i + 1) / slices;
                float tu0 = (float) ((double) i / slices * 2.0 + uShift);
                float tu1 = (float) ((double) (i + 1) / slices * 2.0 + uShift);
                double c0 = Math.cos(th0), s0 = Math.sin(th0);
                double c1 = Math.cos(th1), s1 = Math.sin(th1);
                b.pos(c0 * rr0, y0, s0 * rr0).tex(tu0, tv0).color(tr, tg, tb, openK).endVertex();
                b.pos(c1 * rr0, y0, s1 * rr0).tex(tu1, tv0).color(tr, tg, tb, openK).endVertex();
                b.pos(c1 * rr1, y1, s1 * rr1).tex(tu1, tv1).color(tr, tg, tb, openK).endVertex();
                b.pos(c0 * rr1, y1, s0 * rr1).tex(tu0, tv1).color(tr, tg, tb, openK).endVertex();
            }
        }
        tes.draw();

        // 2) Seamless horizon fog band blending linear ground fog cleanly into skybox
        GlStateManager.disableTexture2D();
        double hr = 93.0;
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < slices; ++i) {
            double th0 = 2.0 * Math.PI * i / slices;
            double th1 = 2.0 * Math.PI * (i + 1) / slices;
            double c0 = Math.cos(th0) * hr, s0 = Math.sin(th0) * hr;
            double c1 = Math.cos(th1) * hr, s1 = Math.sin(th1) * hr;
            b.pos(c0, -32.0, s0).color(fog[0], fog[1], fog[2], openK).endVertex();
            b.pos(c1, -32.0, s1).color(fog[0], fog[1], fog[2], openK).endVertex();
            b.pos(c1, 4.0, s1).color(fog[0], fog[1], fog[2], 0.92f * openK).endVertex();
            b.pos(c0, 4.0, s0).color(fog[0], fog[1], fog[2], 0.92f * openK).endVertex();

            b.pos(c0, 4.0, s0).color(fog[0], fog[1], fog[2], 0.92f * openK).endVertex();
            b.pos(c1, 4.0, s1).color(fog[0], fog[1], fog[2], 0.92f * openK).endVertex();
            b.pos(c1, 26.0, s1).color(fog[0], fog[1], fog[2], 0.0f).endVertex();
            b.pos(c0, 26.0, s0).color(fog[0], fog[1], fog[2], 0.0f).endVertex();
        }
        tes.draw();

        // 3) Unlimited Void exclusive: blazing galactic white-blue horizon streak + sweeping information streams!
        if (sky == SKY_VOID) {
            GlStateManager.blendFunc(770, 1);
            double gr = 88.0;
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < slices; ++i) {
                double th0 = 2.0 * Math.PI * i / slices;
                double th1 = 2.0 * Math.PI * (i + 1) / slices;
                double c0 = Math.cos(th0) * gr, s0 = Math.sin(th0) * gr;
                double c1 = Math.cos(th1) * gr, s1 = Math.sin(th1) * gr;
                b.pos(c0, 3.0, s0).color(0.35f, 0.72f, 1.0f, 0.0f).endVertex();
                b.pos(c1, 3.0, s1).color(0.35f, 0.72f, 1.0f, 0.0f).endVertex();
                b.pos(c1, 8.0, s1).color(0.75f, 0.94f, 1.0f, 0.42f * openK).endVertex();
                b.pos(c0, 8.0, s0).color(0.75f, 0.94f, 1.0f, 0.42f * openK).endVertex();

                b.pos(c0, 8.0, s0).color(0.75f, 0.94f, 1.0f, 0.42f * openK).endVertex();
                b.pos(c1, 8.0, s1).color(0.75f, 0.94f, 1.0f, 0.42f * openK).endVertex();
                b.pos(c1, 14.5, s1).color(0.45f, 0.55f, 1.0f, 0.0f).endVertex();
                b.pos(c0, 14.5, s0).color(0.45f, 0.55f, 1.0f, 0.0f).endVertex();
            }
            // 16 streaming light ribbons of "Infinite Information" across the upper void sky
            for (int k = 0; k < 16; ++k) {
                double baseAz = (k * 0.3927) + t * (0.008 + (k % 3) * 0.003);
                double elev = 0.24 + (k % 5) * 0.14;
                double sr = 85.0 * Math.cos(elev);
                double sy = 85.0 * Math.sin(elev);
                double span = 0.38;
                double halfH = 0.45 + (k % 2) * 0.35;
                float sa = (0.35f + 0.25f * (float) Math.sin(t * 0.08 + k)) * openK;
                double ca0 = Math.cos(baseAz), sa0 = Math.sin(baseAz);
                double ca1 = Math.cos(baseAz + span * 0.5), sa1 = Math.sin(baseAz + span * 0.5);
                double ca2 = Math.cos(baseAz + span), sa2 = Math.sin(baseAz + span);
                b.pos(ca0 * sr, sy - halfH, sa0 * sr).color(0.45f, 0.85f, 1.0f, 0.0f).endVertex();
                b.pos(ca1 * sr, sy - halfH * 0.5, sa1 * sr).color(0.85f, 0.96f, 1.0f, sa).endVertex();
                b.pos(ca1 * sr, sy + halfH * 0.5, sa1 * sr).color(0.85f, 0.96f, 1.0f, sa).endVertex();
                b.pos(ca0 * sr, sy + halfH, sa0 * sr).color(0.45f, 0.85f, 1.0f, 0.0f).endVertex();

                b.pos(ca1 * sr, sy - halfH * 0.5, sa1 * sr).color(0.85f, 0.96f, 1.0f, sa).endVertex();
                b.pos(ca2 * sr, sy - halfH, sa2 * sr).color(0.65f, 0.50f, 1.0f, 0.0f).endVertex();
                b.pos(ca2 * sr, sy + halfH, sa2 * sr).color(0.65f, 0.50f, 1.0f, 0.0f).endVertex();
                b.pos(ca1 * sr, sy + halfH * 0.5, sa1 * sr).color(0.85f, 0.96f, 1.0f, sa).endVertex();
            }
            tes.draw();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        }

        // 4) High-altitude celestial phenomenon (Blood Eclipse / Event Horizon Black Hole / Starlight Eclipse)
        renderSkyCelestial(mc, tes, b, sky, t, openK, cr, mn);

        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableFog();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void renderSkyCelestial(Minecraft mc, Tessellator tes, BufferBuilder b,
            ResourceLocation sky, double t, float fade, float[] cr, float[] mn) {
        double yaw = 0.65;
        double elev = Math.toRadians(sky == SKY_VOID ? 34.0 : 38.0);
        double dist = 80.0;
        double dx = Math.cos(elev) * Math.cos(yaw);
        double dy = Math.sin(elev);
        double dz = Math.cos(elev) * Math.sin(yaw);
        double cx = dx * dist, cy = dy * dist, cz = dz * dist;

        double rx = -Math.sin(yaw), ry = 0.0, rz = Math.cos(yaw);
        double ux = -Math.sin(elev) * Math.cos(yaw), uy = Math.cos(elev), uz = -Math.sin(elev) * Math.sin(yaw);

        boolean isVoid = sky == SKY_VOID;
        boolean isArcane = sky == SKY_ARCANE;
        int segs = 40;

        // Pitch-black eclipse / singularity disc high in sky
        double coreR = isVoid ? 11.5 : (isArcane ? 8.5 : 12.2);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        b.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        b.pos(cx, cy, cz).color(0.01f, 0.01f, 0.02f, 0.99f * fade).endVertex();
        for (int i = 0; i <= segs; ++i) {
            double a = 2.0 * Math.PI * i / segs;
            double ca = Math.cos(a) * coreR;
            double sa = Math.sin(a) * coreR;
            b.pos(cx + rx * ca + ux * sa, cy + ry * ca + uy * sa, cz + rz * ca + uz * sa)
                    .color(0.02f, 0.01f, 0.03f, 0.97f * fade).endVertex();
        }
        tes.draw();

        // Blazing corona / lensing halo
        GlStateManager.blendFunc(770, 1);
        double rIn = coreR * 0.95;
        double rOut = coreR * 1.68;
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < segs; ++i) {
            double a0 = 2.0 * Math.PI * i / segs;
            double a1 = 2.0 * Math.PI * (i + 1) / segs;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            float pulse = 0.86f + 0.14f * (float) Math.sin(t * 0.12 + a0 * 3.0);
            b.pos(cx + rx * c0 * rIn + ux * s0 * rIn, cy + ry * c0 * rIn + uy * s0 * rIn, cz + rz * c0 * rIn + uz * s0 * rIn)
                    .color(cr[0], cr[1], cr[2], 0.95f * fade * pulse).endVertex();
            b.pos(cx + rx * c1 * rIn + ux * s1 * rIn, cy + ry * c1 * rIn + uy * s1 * rIn, cz + rz * c1 * rIn + uz * s1 * rIn)
                    .color(cr[0], cr[1], cr[2], 0.95f * fade * pulse).endVertex();
            b.pos(cx + rx * c1 * rOut + ux * s1 * rOut, cy + ry * c1 * rOut + uy * s1 * rOut, cz + rz * c1 * rOut + uz * s1 * rOut)
                    .color(mn[0], mn[1], mn[2], 0.0f).endVertex();
            b.pos(cx + rx * c0 * rOut + ux * s0 * rOut, cy + ry * c0 * rOut + uy * s0 * rOut, cz + rz * c0 * rOut + uz * s0 * rOut)
                    .color(mn[0], mn[1], mn[2], 0.0f).endVertex();
        }
        // Tilted accretion disk around Void Event Horizon
        if (isVoid) {
            double arIn = coreR * 1.15;
            double arOut = coreR * 2.55;
            for (int i = 0; i < segs; ++i) {
                double a0 = 2.0 * Math.PI * i / segs + t * 0.015;
                double a1 = 2.0 * Math.PI * (i + 1) / segs + t * 0.015;
                double c0 = Math.cos(a0), s0 = Math.sin(a0) * 0.25;
                double c1 = Math.cos(a1), s1 = Math.sin(a1) * 0.25;
                double tc0 = c0 * 0.93 - s0 * 0.36, ts0 = c0 * 0.36 + s0 * 0.93;
                double tc1 = c1 * 0.93 - s1 * 0.36, ts1 = c1 * 0.36 + s1 * 0.93;
                b.pos(cx + rx * tc0 * arIn + ux * ts0 * arIn + dx * s0 * 4.0,
                      cy + ry * tc0 * arIn + uy * ts0 * arIn + dy * s0 * 4.0,
                      cz + rz * tc0 * arIn + uz * ts0 * arIn + dz * s0 * 4.0).color(0.75f, 0.95f, 1.0f, 0.85f * fade).endVertex();
                b.pos(cx + rx * tc1 * arIn + ux * ts1 * arIn + dx * s1 * 4.0,
                      cy + ry * tc1 * arIn + uy * ts1 * arIn + dy * s1 * 4.0,
                      cz + rz * tc1 * arIn + uz * ts1 * arIn + dz * s1 * 4.0).color(0.75f, 0.95f, 1.0f, 0.85f * fade).endVertex();
                b.pos(cx + rx * tc1 * arOut + ux * ts1 * arOut + dx * s1 * 6.0,
                      cy + ry * tc1 * arOut + uy * ts1 * arOut + dy * s1 * 6.0,
                      cz + rz * tc1 * arOut + uz * ts1 * arOut + dz * s1 * 6.0).color(mn[0], mn[1], mn[2], 0.0f).endVertex();
                b.pos(cx + rx * tc0 * arOut + ux * ts0 * arOut + dx * s0 * 6.0,
                      cy + ry * tc0 * arOut + uy * ts0 * arOut + dy * s0 * 6.0,
                      cz + rz * tc0 * arOut + uz * ts0 * arOut + dz * s0 * 6.0).color(mn[0], mn[1], mn[2], 0.0f).endVertex();
            }
        }
        tes.draw();

        // Anamorphic horizon glint flare across celestial body
        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(FLARE_TEX);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        drawSkyBillboard(b, cx, cy, cz, rx, ry, rz, ux, uy, uz, coreR * 2.4, 0.0, cr[0], cr[1], cr[2], 0.48f * fade);
        tes.draw();
        GlStateManager.disableTexture2D();
    }

    private static void drawSkyBillboard(BufferBuilder b, double cx, double cy, double cz,
            double rx, double ry, double rz, double ux, double uy, double uz,
            double rad, double rot, float r, float g, float bl, float a) {
        double cr = Math.cos(rot) * rad;
        double sr = Math.sin(rot) * rad;
        double[] su = { -cr + sr, cr + sr, cr - sr, -cr - sr };
        double[] sv = { -sr - cr, sr - cr, sr + cr, -sr + cr };
        double[] tu = { 0.0, 1.0, 1.0, 0.0 };
        double[] tv = { 0.0, 0.0, 1.0, 1.0 };
        for (int i = 0; i < 4; ++i) {
            b.pos(cx + rx * su[i] + ux * sv[i], cy + ry * su[i] + uy * sv[i], cz + rz * su[i] + uz * sv[i])
                    .tex(tu[i], tv[i]).color(r, g, bl, a).endVertex();
        }
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (LIVE.isEmpty() || DebugToggles.noFx || DebugToggles.noMeshFx) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (mc.world == null || view == null) {
            return;
        }
        float pt = e.getPartialTicks();
        double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        double eyeY = vy + view.getEyeHeight();
        Vec3d cam = new Vec3d(vx, eyeY, vz);
        float q = Math.max(0.4f, Math.min(1.25f, FxPerf.q));

        GlStateManager.pushMatrix();
        GlStateManager.translate(-vx, -vy, -vz);
        GlStateManager.enableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);

        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();

        for (LiveDom d : LIVE.values()) {
            double distSq = (vx - d.x) * (vx - d.x) + (eyeY - d.y) * (eyeY - d.y) + (vz - d.z) * (vz - d.z);
            if (distSq > 140.0 * 140.0) {
                continue;
            }
            double dist = Math.sqrt(distSq);
            double t = d.ageTicks + pt;
            double erect = Math.min(1.0, (d.clientAge + pt) / 56.0);
            double fade = d.closing ? Math.max(0.0, (d.closeLeft - pt) / 14.0) : Math.min(1.0, (d.clientAge + pt) / 7.0);
            boolean inside = dist <= d.radius + 0.65;
            renderDomain(mc, tes, b, d, t, erect, fade, inside, dist, cam, q);
        }
        if (CLASH.active) {
            renderClashFissure(tes, b, mc.world.getTotalWorldTime() + pt);
        }

        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }

    /** Renders the 3D Spatial Fissure Wall + crackling two-color lightning where Player & Boss Domains collide! */
    private static void renderClashFissure(Tessellator tes, BufferBuilder b, double t) {
        double shift = (CLASH.renderBalance - 0.5) * 9.0;
        double cx = CLASH.midX + CLASH.dirX * shift;
        double cy = CLASH.midY;
        double cz = CLASH.midZ + CLASH.dirZ * shift;
        // Tangent perpendicular to clash normal
        double tx = -CLASH.dirZ;
        double tz = CLASH.dirX;
        double halfW = 8.0;
        double topY = cy + 14.0;
        double botY = cy - 2.0;

        int pRgb = DomainCatalog.ACCENT_RGB[CLASH.playerRealm];
        int bRgb = DomainCatalog.ACCENT_RGB[CLASH.bossRealm];
        float pr = ((pRgb >> 16) & 255) / 255.0f, pg = ((pRgb >> 8) & 255) / 255.0f, pb = (pRgb & 255) / 255.0f;
        float br = ((bRgb >> 16) & 255) / 255.0f, bg = ((bRgb >> 8) & 255) / 255.0f, bb = (bRgb & 255) / 255.0f;

        GlStateManager.disableTexture2D();
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        // Translucent fractured wall curtain (player side glow + boss side glow)
        int segs = 12;
        for (int i = 0; i < segs; ++i) {
            double u0 = -1.0 + 2.0 * i / segs;
            double u1 = -1.0 + 2.0 * (i + 1) / segs;
            double j0 = Math.sin(u0 * 5.0 + t * 0.45) * 0.35;
            double j1 = Math.sin(u1 * 5.0 + t * 0.45) * 0.35;
            double x0 = cx + tx * (u0 * halfW) + CLASH.dirX * j0;
            double z0 = cz + tz * (u0 * halfW) + CLASH.dirZ * j0;
            double x1 = cx + tx * (u1 * halfW) + CLASH.dirX * j1;
            double z1 = cz + tz * (u1 * halfW) + CLASH.dirZ * j1;
            float edge = 1.0f - (float) Math.min(1.0, Math.abs((u0 + u1) * 0.5));
            float a = 0.24f * (0.35f + 0.65f * edge);
            // Player-side sheet
            b.pos(x0 - CLASH.dirX * 0.14, botY, z0 - CLASH.dirZ * 0.14).color(pr, pg, pb, a).endVertex();
            b.pos(x1 - CLASH.dirX * 0.14, botY, z1 - CLASH.dirZ * 0.14).color(pr, pg, pb, a).endVertex();
            b.pos(x1 - CLASH.dirX * 0.14, topY, z1 - CLASH.dirZ * 0.14).color(pr, pg, pb, 0.0f).endVertex();
            b.pos(x0 - CLASH.dirX * 0.14, topY, z0 - CLASH.dirZ * 0.14).color(pr, pg, pb, 0.0f).endVertex();
            // Boss-side sheet
            b.pos(x0 + CLASH.dirX * 0.14, botY, z0 + CLASH.dirZ * 0.14).color(br, bg, bb, a).endVertex();
            b.pos(x1 + CLASH.dirX * 0.14, botY, z1 + CLASH.dirZ * 0.14).color(br, bg, bb, a).endVertex();
            b.pos(x1 + CLASH.dirX * 0.14, topY, z1 + CLASH.dirZ * 0.14).color(br, bg, bb, 0.0f).endVertex();
            b.pos(x0 + CLASH.dirX * 0.14, topY, z0 + CLASH.dirZ * 0.14).color(br, bg, bb, 0.0f).endVertex();
        }
        // Crackling jagged lightning arcs dancing along the clash seam
        Random rng = new Random((long) (t * 0.6) * 7919L + 131L);
        for (int bolt = 0; bolt < 8; ++bolt) {
            double su = (rng.nextDouble() * 1.7 - 0.85) * halfW;
            double py = botY + 1.0 + rng.nextDouble() * 8.0;
            double px = cx + tx * su;
            double pz = cz + tz * su;
            boolean pSide = (bolt & 1) == 0;
            float lr = pSide ? pr : br, lg = pSide ? pg : bg, lb = pSide ? pb : bb;
            for (int s = 0; s < 5; ++s) {
                double nx = px + tx * (rng.nextDouble() - 0.5) * 2.2 + CLASH.dirX * (rng.nextDouble() - 0.5) * 1.4;
                double ny = py + 0.8 + rng.nextDouble() * 1.6;
                double nz = pz + tz * (rng.nextDouble() - 0.5) * 2.2 + CLASH.dirZ * (rng.nextDouble() - 0.5) * 1.4;
                double hw = 0.10;
                b.pos(px, py - hw, pz).color(1.0f, 1.0f, 1.0f, 0.92f).endVertex();
                b.pos(nx, ny - hw, nz).color(lr, lg, lb, 0.85f).endVertex();
                b.pos(nx, ny + hw, nz).color(lr, lg, lb, 0.85f).endVertex();
                b.pos(px, py + hw, pz).color(1.0f, 1.0f, 1.0f, 0.92f).endVertex();
                px = nx; py = ny; pz = nz;
            }
        }
        tes.draw();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableTexture2D();
    }

    private static double easeOutCubic(double u) {
        double inv = 1.0 - Math.max(0.0, Math.min(1.0, u));
        return 1.0 - inv * inv * inv;
    }

    private static ResourceLocation skyFor(LiveDom d) {
        if ((d.src == 1 && (d.arch == WeaponKit.IAI || d.arch == WeaponKit.BLADE || d.arch == WeaponKit.FIST))
                || d.src == 2 || d.fxEl == Fx.BLOOD) {
            return SKY_SHRINE;
        }
        if ((d.src == 1 && (d.arch == WeaponKit.HEAVY || d.arch == WeaponKit.CRUSHER || d.arch == WeaponKit.GUN))
                || d.fxEl == Fx.FIRE || d.fxEl == Fx.EARTH) {
            return SKY_INFERNO;
        }
        if ((d.src == 1 && (d.arch == WeaponKit.CASTER || d.arch == WeaponKit.FENCER || d.arch == WeaponKit.LANCE || d.arch == WeaponKit.BOW))
                || d.fxEl == Fx.ARCANE || d.fxEl == Fx.HOLY || d.fxEl == Fx.WIND) {
            return SKY_ARCANE;
        }
        return SKY_VOID;
    }

    private static boolean isCasterDomain(LiveDom d) {
        return d.src == 0 || (d.src == 1 && d.arch == WeaponKit.CASTER);
    }

    private static void renderDomain(Minecraft mc, Tessellator tes, BufferBuilder b, LiveDom d,
            double t, double erect, double fade, boolean inside, double camDist, Vec3d cam, float q) {
        float[] cr = FxClient.core(d.fxEl);
        float[] mn = FxClient.main(d.fxEl);
        double r = d.radius;
        double cx = d.x, cy = d.y, cz = d.z;
        int slices = Math.max(20, Math.round(36 * q));
        int stacks = Math.max(10, Math.round(16 * q));
        double domeSweep = easeOutCubic(Math.min(1.0, erect / 0.78));
        double phiMin = -Math.PI * 0.42;
        double phiSpan = Math.PI * 0.92;
        double phiMax = phiMin + phiSpan * domeSweep;

        // 1) JJK Liquid-Ink Barrier Shell:
        //    - Outside: opaque pitch-black cursed barrier sphere
        //    - Inside during expansion (domeSweep < 0.995): translucent dark ink dome rising overhead without blinding interior VFX
        //    - Inside settled: subtle translucent barrier veil that shimmers softly as you near the perimeter wall
        float shellAlpha = 0.0f;
        if (!inside) {
            shellAlpha = (float) (0.98 * fade);
        } else if (domeSweep < 0.995) {
            shellAlpha = (float) (0.56 * (1.0 - Math.max(0.0, (domeSweep - 0.52) / 0.48)) * fade);
        } else {
            double edgeNear = Math.max(0.0, Math.min(1.0, (camDist - (r - 5.5)) / 5.5));
            shellAlpha = (float) ((0.10 + 0.65 * edgeNear) * fade);
        }

        if (shellAlpha > 0.02f) {
            mc.getTextureManager().bindTexture(BARRIER_OUTER);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            double sr = inside ? r * 0.995 : r;
            double uShift = t * 0.0018;
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            for (int s = 0; s < stacks; ++s) {
                double u0 = (double) s / (double) stacks;
                double u1 = (double) (s + 1) / (double) stacks;
                double p0 = phiMin + (phiMax - phiMin) * u0;
                double p1 = phiMin + (phiMax - phiMin) * u1;
                double y0 = cy + Math.sin(p0) * sr;
                double y1 = cy + Math.sin(p1) * sr;
                double rr0 = Math.cos(p0) * sr;
                double rr1 = Math.cos(p1) * sr;
                float texV0 = (float) Math.max(0.0, Math.min(1.0, 1.0 - (p0 - phiMin) / phiSpan));
                float texV1 = (float) Math.max(0.0, Math.min(1.0, 1.0 - (p1 - phiMin) / phiSpan));
                // Fade translucent inner veil overhead so the infinite skybox remains crystal-clear
                float topFade0 = (inside && domeSweep >= 0.995) ? (float) Math.max(0.0, 1.0 - Math.max(0.0, p0) / 0.85) : 1.0f;
                float topFade1 = (inside && domeSweep >= 0.995) ? (float) Math.max(0.0, 1.0 - Math.max(0.0, p1) / 0.85) : 1.0f;
                float a0 = shellAlpha * topFade0;
                float a1 = shellAlpha * topFade1;
                if (a0 <= 0.008f && a1 <= 0.008f) continue;
                for (int i = 0; i < slices; ++i) {
                    double th0 = 2.0 * Math.PI * i / slices;
                    double th1 = 2.0 * Math.PI * (i + 1) / slices;
                    float texU0 = (float) ((double) i / slices * 2.0 + uShift);
                    float texU1 = (float) ((double) (i + 1) / slices * 2.0 + uShift);
                    double c0 = Math.cos(th0), s0 = Math.sin(th0);
                    double c1 = Math.cos(th1), s1 = Math.sin(th1);
                    b.pos(cx + c0 * rr0, y0, cz + s0 * rr0).tex(texU0, texV0).color(0.95f, 0.95f, 0.98f, a0).endVertex();
                    b.pos(cx + c1 * rr0, y0, cz + s1 * rr0).tex(texU1, texV0).color(0.95f, 0.95f, 0.98f, a0).endVertex();
                    b.pos(cx + c1 * rr1, y1, cz + s1 * rr1).tex(texU1, texV1).color(0.95f, 0.95f, 0.98f, a1).endVertex();
                    b.pos(cx + c0 * rr1, y1, cz + s0 * rr1).tex(texU0, texV1).color(0.95f, 0.95f, 0.98f, a1).endVertex();
                }
            }
            tes.draw();
        }

        if (inside) {
            renderMistBoundary(tes, b, cx, cy, cz, r, slices, fade, fogRgb(d), mn);
        }

        // 1.5) Crisp 3D-Parallax Architectural Domain Floor with per-realm erection wave propagation!
        if (inside && erect > 0.03) {
            int thFloor = themeIndex(d);
            float[] fog = fogRgb(d);
            float floorOpen = (float) easeOutCubic(Math.min(1.0, Math.max(0.0, (erect - 0.03) / 0.65)));
            if (ArcaneSurfaceShaders.beginDomainFloor((float) (t * 0.05), thFloor, (float) (r * 1.18), floorOpen, fog, cr, cx, cy, cz, cam.x, cam.y, cam.z)) {
                GlStateManager.disableTexture2D();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                double fr = r * 1.18;
                double fy = cy + 0.042;
                int rings = 5;
                int segs = 48;
                b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
                for (int rg = 0; rg < rings; ++rg) {
                    double r0 = fr * rg / rings;
                    double r1 = fr * (rg + 1) / rings;
                    for (int i = 0; i < segs; ++i) {
                        double a0 = 2.0 * Math.PI * i / segs;
                        double a1 = 2.0 * Math.PI * (i + 1) / segs;
                        double c0 = Math.cos(a0), s0 = Math.sin(a0);
                        double c1 = Math.cos(a1), s1 = Math.sin(a1);
                        b.pos(cx + c0 * r0, fy, cz + s0 * r0).endVertex();
                        b.pos(cx + c1 * r0, fy, cz + s1 * r0).endVertex();
                        b.pos(cx + c1 * r1, fy, cz + s1 * r1).endVertex();
                        b.pos(cx + c0 * r1, fy, cz + s0 * r1).endVertex();
                    }
                }
                tes.draw();
                ArcaneSurfaceShaders.end();
                GlStateManager.enableTexture2D();
            }
        }

        // 2) Floor magic circles STRICTLY ONLY for Spell / Caster Domains
        if (isCasterDomain(d) && erect > 0.25) {
            float circleOpen = (float) Math.min(1.0, (erect - 0.25) / 0.45);
            mc.getTextureManager().bindTexture(CIRCLE_RUNES);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GlStateManager.blendFunc(770, 1);
            double gy = cy + 0.068;
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            drawTexturedCircle(b, cx, gy, cz, r * 0.92 * circleOpen, t * 0.014, cr[0], cr[1], cr[2], (float) (0.72 * fade * circleOpen));
            drawTexturedCircle(b, cx, gy + 0.018, cz, r * 0.45 * circleOpen, -t * 0.025, mn[0], mn[1], mn[2], (float) (0.64 * fade * circleOpen));
            tes.draw();
        }

        // 3) Realm-Unique Full-Arena 3D Architectures + Staggered Manifestation Choreography
        if (inside && erect > 0.12) {
            double mOpen = Math.min(1.0, Math.max(0.0, (erect - 0.12) / 0.74));
            int th = themeIndex(d);
            ShrineModel3D.render(mc, tes, b, th, cx, cy, cz, r, t, mOpen, fade, cr, mn, cam);
            if (th == DomainCatalog.SHRINE && erect > 0.78 && !d.closing) {
                renderShrineCuts(mc, tes, b, cx, cy, cz, r, t, fade * Math.min(1.0, (erect - 0.78) / 0.22), cr, mn);
            }
        }

        // 3.5) 10 Signature Domain Erection 3D Choreography Sequences (56 ticks = 2.8 seconds)
        if (erect > 0.005 && erect < 0.998 && !d.closing) {
            DomainErectionFX.render(mc, tes, b, themeIndex(d), cx, cy, cz, r, erect, t, fade, cr, mn, cam);
        }

        // 4) Glowing leading barrier rim during opening dome sweep
        if (domeSweep < 0.995) {
            GlStateManager.disableTexture2D();
            GlStateManager.blendFunc(770, 1);
            double er = Math.max(0.4, Math.cos(phiMax) * r);
            double ey = cy + Math.sin(phiMax) * r;
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < slices; ++i) {
                double a0 = 2.0 * Math.PI * i / slices;
                double a1 = 2.0 * Math.PI * (i + 1) / slices;
                double c0 = Math.cos(a0), s0 = Math.sin(a0);
                double c1 = Math.cos(a1), s1 = Math.sin(a1);
                b.pos(cx + c0 * er, ey - 0.2, cz + s0 * er).color(cr[0], cr[1], cr[2], (float) (0.98 * fade)).endVertex();
                b.pos(cx + c1 * er, ey - 0.2, cz + s1 * er).color(cr[0], cr[1], cr[2], (float) (0.98 * fade)).endVertex();
                b.pos(cx + c1 * er, ey + 0.55, cz + s1 * er).color(mn[0], mn[1], mn[2], 0.0f).endVertex();
                b.pos(cx + c0 * er, ey + 0.55, cz + s0 * er).color(mn[0], mn[1], mn[2], 0.0f).endVertex();
            }
            tes.draw();
            GlStateManager.enableTexture2D();
        }

        // 5) JJK Domain Shatter glowing crack fractures on collapse
        if (d.closing) {
            renderShatterCracks(tes, b, cx, cy, cz, r * 0.98, d.id, fade, cr);
        }
    }

    /** Malevolent Shrine razor-sharp JJK Spatial-Tear Cleave/Dismantle cuts (pitch-black reality crack + needle shear edge!). */
    private static void renderShrineCuts(Minecraft mc, Tessellator tes, BufferBuilder b, double cx, double cy, double cz,
            double r, double t, double fade, float[] cr, float[] mn) {
        int cycle = (int) (t / 22.0);
        double u = (t % 22.0) / 22.0;
        if (u > 0.55) {
            return;
        }
        GlStateManager.disableTexture2D();
        // Pass 1: Pitch-black diamond-tapered Spatial Tear Void (slices open the air without neon bloom bulk!)
        Random rr = new Random((long) cycle * 9187L + 13L);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 6; ++i) {
            double cu = (u - i * 0.045) / 0.24;
            if (cu <= 0.0 || cu >= 1.0) {
                rr.nextDouble(); rr.nextDouble(); rr.nextDouble(); rr.nextDouble(); rr.nextDouble();
                continue;
            }
            float a = (float) (Math.sin(cu * Math.PI) * fade);
            double ang = rr.nextDouble() * Math.PI * 2.0;
            double dist = r * (0.24 + rr.nextDouble() * 0.50);
            double px = cx + Math.cos(ang) * dist;
            double py = cy + 1.2 + rr.nextDouble() * 4.5;
            double pz = cz + Math.sin(ang) * dist;
            double da = rr.nextDouble() * Math.PI * 2.0;
            double dp = (rr.nextDouble() - 0.5) * 1.1;
            Vec3d dir = new Vec3d(Math.cos(da) * Math.cos(dp), Math.sin(dp), Math.sin(da) * Math.cos(dp)).normalize();
            Vec3d perp = dir.crossProduct(new Vec3d(0.0, 1.0, 0.0));
            if (perp.lengthSquared() < 1.0E-4) perp = new Vec3d(1.0, 0.0, 0.0);
            perp = perp.normalize();
            double hl = 2.8 + cu * 2.1;
            double hw = 0.13 * (1.0 - cu * 0.55);
            Vec3d mid = new Vec3d(px, py, pz);
            Vec3d p0 = mid.subtract(dir.scale(hl));
            Vec3d p1 = mid.add(dir.scale(hl));
            // Tapered needle-sharp black tear diamond (zero width at tips!)
            b.pos(p0.x, p0.y, p0.z).color(0.02f, 0.005f, 0.012f, a * 0.95f).endVertex();
            b.pos(mid.x - perp.x * hw, mid.y - perp.y * hw, mid.z - perp.z * hw).color(0.02f, 0.005f, 0.012f, a * 0.95f).endVertex();
            b.pos(p1.x, p1.y, p1.z).color(0.02f, 0.005f, 0.012f, a * 0.95f).endVertex();
            b.pos(mid.x + perp.x * hw, mid.y + perp.y * hw, mid.z + perp.z * hw).color(0.02f, 0.005f, 0.012f, a * 0.95f).endVertex();
        }
        tes.draw();

        // Pass 2: Razor-thin crimson & white-hot shear edge framing the spatial crack
        rr = new Random((long) cycle * 9187L + 13L);
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 6; ++i) {
            double cu = (u - i * 0.045) / 0.24;
            if (cu <= 0.0 || cu >= 1.0) {
                rr.nextDouble(); rr.nextDouble(); rr.nextDouble(); rr.nextDouble(); rr.nextDouble();
                continue;
            }
            float a = (float) (Math.sin(cu * Math.PI) * fade);
            double ang = rr.nextDouble() * Math.PI * 2.0;
            double dist = r * (0.24 + rr.nextDouble() * 0.50);
            double px = cx + Math.cos(ang) * dist;
            double py = cy + 1.2 + rr.nextDouble() * 4.5;
            double pz = cz + Math.sin(ang) * dist;
            double da = rr.nextDouble() * Math.PI * 2.0;
            double dp = (rr.nextDouble() - 0.5) * 1.1;
            Vec3d dir = new Vec3d(Math.cos(da) * Math.cos(dp), Math.sin(dp), Math.sin(da) * Math.cos(dp)).normalize();
            Vec3d perp = dir.crossProduct(new Vec3d(0.0, 1.0, 0.0));
            if (perp.lengthSquared() < 1.0E-4) perp = new Vec3d(1.0, 0.0, 0.0);
            perp = perp.normalize();
            double hl = 2.9 + cu * 2.2;
            double cw = 0.026 * (1.0 - cu * 0.45);
            Vec3d mid = new Vec3d(px, py, pz);
            Vec3d p0 = mid.subtract(dir.scale(hl));
            Vec3d p1 = mid.add(dir.scale(hl));
            b.pos(p0.x, p0.y, p0.z).color(mn[0], mn[1], mn[2], a * 0.9f).endVertex();
            b.pos(mid.x - perp.x * cw, mid.y - perp.y * cw, mid.z - perp.z * cw).color(1.0f, 0.94f, 0.96f, a).endVertex();
            b.pos(p1.x, p1.y, p1.z).color(mn[0], mn[1], mn[2], a * 0.9f).endVertex();
            b.pos(mid.x + perp.x * cw, mid.y + perp.y * cw, mid.z + perp.z * cw).color(1.0f, 0.94f, 0.96f, a).endVertex();
        }
        tes.draw();
        GlStateManager.enableTexture2D();
    }

    /** God Wand Sword-Rain / Ice-Domain inspired 24 levitating 3D Spirit Blades suspended around perimeter. */
    private static void renderFloatingSpiritBlades(Minecraft mc, Tessellator tes, BufferBuilder b, double cx, double cy, double cz,
            double r, double t, double fade, float[] cr, float[] mn, Vec3d cam) {
        GlStateManager.disableTexture2D();
        GlStateManager.blendFunc(770, 1);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        float a = (float) (0.86 * fade);
        for (int ring = 0; ring < 2; ++ring) {
            int count = 12;
            double rr = r * (ring == 0 ? 0.68 : 0.84);
            double baseY = cy + (ring == 0 ? 5.6 : 8.4);
            double dirSpin = ring == 0 ? 0.008 : -0.006;
            for (int i = 0; i < count; ++i) {
                double ang = (2.0 * Math.PI * i / count) + t * dirSpin + ring * 0.26;
                double bob = Math.sin(t * 0.08 + i * 0.9 + ring * 2.0) * 0.42;
                double px = cx + Math.cos(ang) * rr;
                double py = baseY + bob;
                double pz = cz + Math.sin(ang) * rr;
                // Blade points downward and gently inward toward arena center
                Vec3d downIn = new Vec3d(-Math.cos(ang) * 0.28, -0.96, -Math.sin(ang) * 0.28).normalize();
                Vec3d tang = new Vec3d(-Math.sin(ang), 0.0, Math.cos(ang));
                Vec3d rad = downIn.crossProduct(tang).normalize();
                double len = ring == 0 ? 2.8 : 3.4;
                double w = 0.16;
                double th = 0.05;
                Vec3d tip = new Vec3d(px, py, pz).add(downIn.scale(len));
                Vec3d mid = new Vec3d(px, py, pz).add(downIn.scale(len * 0.28));
                Vec3d hilt = new Vec3d(px, py, pz);
                Vec3d[] rm = { mid.add(tang.scale(w)), mid.add(rad.scale(th)), mid.subtract(tang.scale(w)), mid.subtract(rad.scale(th)) };
                Vec3d[] rh = { hilt.add(tang.scale(w * 0.85)), hilt.add(rad.scale(th)), hilt.subtract(tang.scale(w * 0.85)), hilt.subtract(rad.scale(th)) };
                for (int k = 0; k < 4; ++k) {
                    int kn = (k + 1) % 4;
                    float[] col = (k % 2 == 0) ? cr : mn;
                    // Tip taper quad (degenerate to tri)
                    b.pos(tip.x, tip.y, tip.z).color(1.0f, 1.0f, 1.0f, a).endVertex();
                    b.pos(rm[k].x, rm[k].y, rm[k].z).color(col[0], col[1], col[2], a * 0.9f).endVertex();
                    b.pos(rm[kn].x, rm[kn].y, rm[kn].z).color(col[0], col[1], col[2], a * 0.9f).endVertex();
                    b.pos(tip.x, tip.y, tip.z).color(1.0f, 1.0f, 1.0f, a).endVertex();
                    // Blade body
                    b.pos(rm[k].x, rm[k].y, rm[k].z).color(col[0], col[1], col[2], a * 0.85f).endVertex();
                    b.pos(rm[kn].x, rm[kn].y, rm[kn].z).color(col[0], col[1], col[2], a * 0.85f).endVertex();
                    b.pos(rh[kn].x, rh[kn].y, rh[kn].z).color(mn[0], mn[1], mn[2], a * 0.55f).endVertex();
                    b.pos(rh[k].x, rh[k].y, rh[k].z).color(mn[0], mn[1], mn[2], a * 0.55f).endVertex();
                }
                // Crossguard bar
                Vec3d g0 = hilt.subtract(tang.scale(w * 2.6));
                Vec3d g1 = hilt.add(tang.scale(w * 2.6));
                Vec3d gd = downIn.scale(0.08);
                b.pos(g0.x, g0.y, g0.z).color(1.0f, 1.0f, 1.0f, a).endVertex();
                b.pos(g1.x, g1.y, g1.z).color(1.0f, 1.0f, 1.0f, a).endVertex();
                b.pos(g1.x + gd.x, g1.y + gd.y, g1.z + gd.z).color(cr[0], cr[1], cr[2], a * 0.85f).endVertex();
                b.pos(g0.x + gd.x, g0.y + gd.y, g0.z + gd.z).color(cr[0], cr[1], cr[2], a * 0.85f).endVertex();
            }
        }
        tes.draw();

        // Crisp optical flare glints on the inner ring sword hilts
        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(FLARE_TEX);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < 12; ++i) {
            double ang = (2.0 * Math.PI * i / 12.0) + t * 0.008;
            double bob = Math.sin(t * 0.08 + i * 0.9) * 0.42;
            Vec3d hp = new Vec3d(cx + Math.cos(ang) * r * 0.68, cy + 5.6 + bob, cz + Math.sin(ang) * r * 0.68);
            FxMesh.texBillboard(b, hp, cam, 1.15, 0.0, cr, 0.55 * fade);
        }
        tes.draw();
    }

    private static void renderShatterCracks(Tessellator tes, BufferBuilder b, double cx, double cy, double cz,
            double r, long seed, double fade, float[] cr) {
        GlStateManager.disableTexture2D();
        GlStateManager.blendFunc(770, 1);
        Random rr = new Random(seed * 31L + 7L);
        float a = (float) (0.95 * fade);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 14; ++i) {
            double th = rr.nextDouble() * Math.PI * 2.0;
            double ph = 0.08 + rr.nextDouble() * 0.72;
            double prevX = cx + Math.cos(ph) * Math.cos(th) * r;
            double prevY = cy + Math.sin(ph) * r;
            double prevZ = cz + Math.cos(ph) * Math.sin(th) * r;
            for (int seg = 0; seg < 4; ++seg) {
                th += (rr.nextDouble() - 0.5) * 0.28;
                ph += (rr.nextDouble() - 0.4) * 0.22;
                double nx = cx + Math.cos(ph) * Math.cos(th) * r;
                double ny = cy + Math.sin(ph) * r;
                double nz = cz + Math.cos(ph) * Math.sin(th) * r;
                double hw = 0.12 * (1.0 - seg * 0.2);
                b.pos(prevX, prevY - hw, prevZ).color(1.0f, 1.0f, 1.0f, a).endVertex();
                b.pos(nx, ny - hw, nz).color(cr[0], cr[1], cr[2], a * 0.85f).endVertex();
                b.pos(nx, ny + hw, nz).color(cr[0], cr[1], cr[2], a * 0.85f).endVertex();
                b.pos(prevX, prevY + hw, prevZ).color(1.0f, 1.0f, 1.0f, a).endVertex();
                prevX = nx; prevY = ny; prevZ = nz;
            }
        }
        tes.draw();
        GlStateManager.enableTexture2D();
    }

    private static void renderMistBoundary(Tessellator tes, BufferBuilder b, double cx, double cy, double cz,
            double r, int slices, double fade, float[] fog, float[] mn) {
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        double pr = r * 0.975;
        double botY = cy - 1.5;
        double topY = cy + 7.5;
        float rCol = fog[0] * 0.78f + mn[0] * 0.22f;
        float gCol = fog[1] * 0.78f + mn[1] * 0.22f;
        float bCol = fog[2] * 0.78f + mn[2] * 0.22f;
        float aBot = (float) (0.32 * fade);
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < slices; ++i) {
            double a0 = 2.0 * Math.PI * i / slices;
            double a1 = 2.0 * Math.PI * (i + 1) / slices;
            double c0 = Math.cos(a0) * pr, s0 = Math.sin(a0) * pr;
            double c1 = Math.cos(a1) * pr, s1 = Math.sin(a1) * pr;
            b.pos(cx + c0, botY, cz + s0).color(rCol, gCol, bCol, aBot).endVertex();
            b.pos(cx + c1, botY, cz + s1).color(rCol, gCol, bCol, aBot).endVertex();
            b.pos(cx + c1, topY, cz + s1).color(rCol, gCol, bCol, 0.0f).endVertex();
            b.pos(cx + c0, topY, cz + s0).color(rCol, gCol, bCol, 0.0f).endVertex();
        }
        tes.draw();
        GlStateManager.enableTexture2D();
    }

    private static void drawTexturedCircle(BufferBuilder b, double cx, double y, double cz, double rad, double rotRad,
            float r, float g, float bl, float a) {
        double c = Math.cos(rotRad) * rad;
        double s = Math.sin(rotRad) * rad;
        double x0 = -c + s, z0 = -s - c;
        double x1 = c + s, z1 = s - c;
        double x2 = c - s, z2 = s + c;
        double x3 = -c - s, z3 = -s + c;
        b.pos(cx + x0, y, cz + z0).tex(0.0, 0.0).color(r, g, bl, a).endVertex();
        b.pos(cx + x1, y, cz + z1).tex(1.0, 0.0).color(r, g, bl, a).endVertex();
        b.pos(cx + x2, y, cz + z2).tex(1.0, 1.0).color(r, g, bl, a).endVertex();
        b.pos(cx + x3, y, cz + z3).tex(0.0, 1.0).color(r, g, bl, a).endVertex();
    }

    @SubscribeEvent
    public void onOverlayPost(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || DebugToggles.noHud || FxCine.off) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        LiveDom inside = interiorAt(mc.getRenderViewEntity(), e.getPartialTicks());
        if (bannerLeft <= 0 && openFxLeft <= 0 && inside == null && !CLASH.active) {
            return;
        }
        FontRenderer fr = mc.fontRenderer;
        ScaledResolution sr = e.getResolution();
        int sw = sr.getScaledWidth();
        int sh = sr.getScaledHeight();

        // Continuous moody JJK Domain pressure vignette while standing inside an active Domain
        if (inside != null || openFxLeft > 0) {
            float vigA = inside != null ? 0.24f : 0.0f;
            float flashA = 0.0f;
            if (openFxLeft > 0) {
                float ticks = Math.max(0.0f, Math.min((float) openFxTotal, (openFxTotal - openFxLeft + e.getPartialTicks())));
                float openVig = ticks < 7.0f ? (ticks / 7.0f) * 0.36f : Math.max(0.0f, 0.36f * (1.0f - (ticks - 7.0f) / 21.0f));
                vigA = Math.max(vigA, openVig);
                flashA = (ticks >= 4.0f && ticks <= 8.5f) ? 0.15f * (1.0f - Math.abs(ticks - 6.0f) / 2.5f) : 0.0f;
            }
            GlStateManager.disableTexture2D();
            GlStateManager.enableBlend();
            Tessellator tes = Tessellator.getInstance();
            BufferBuilder b = tes.getBuffer();
            if (vigA > 0.02f) {
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                double bw = sw * 0.16;
                double bh = sh * 0.16;
                b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
                b.pos(0, 0, 0).color(0.015f, 0.01f, 0.03f, vigA).endVertex();
                b.pos(sw, 0, 0).color(0.015f, 0.01f, 0.03f, vigA).endVertex();
                b.pos(sw, bh, 0).color(0.015f, 0.01f, 0.03f, 0.0f).endVertex();
                b.pos(0, bh, 0).color(0.015f, 0.01f, 0.03f, 0.0f).endVertex();

                b.pos(0, sh - bh, 0).color(0.015f, 0.01f, 0.03f, 0.0f).endVertex();
                b.pos(sw, sh - bh, 0).color(0.015f, 0.01f, 0.03f, 0.0f).endVertex();
                b.pos(sw, sh, 0).color(0.015f, 0.01f, 0.03f, vigA).endVertex();
                b.pos(0, sh, 0).color(0.015f, 0.01f, 0.03f, vigA).endVertex();

                b.pos(0, 0, 0).color(0.015f, 0.01f, 0.03f, vigA).endVertex();
                b.pos(bw, 0, 0).color(0.015f, 0.01f, 0.03f, 0.0f).endVertex();
                b.pos(bw, sh, 0).color(0.015f, 0.01f, 0.03f, 0.0f).endVertex();
                b.pos(0, sh, 0).color(0.015f, 0.01f, 0.03f, vigA).endVertex();

                b.pos(sw - bw, 0, 0).color(0.015f, 0.01f, 0.03f, 0.0f).endVertex();
                b.pos(sw, 0, 0).color(0.015f, 0.01f, 0.03f, vigA).endVertex();
                b.pos(sw, sh, 0).color(0.015f, 0.01f, 0.03f, vigA).endVertex();
                b.pos(sw - bw, sh, 0).color(0.015f, 0.01f, 0.03f, 0.0f).endVertex();
                tes.draw();
            }
            if (flashA > 0.02f) {
                float[] cr = FxClient.core(openFxEl);
                float frC = 0.5f + 0.5f * cr[0], fgC = 0.5f + 0.5f * cr[1], fbC = 0.5f + 0.5f * cr[2];
                GlStateManager.blendFunc(770, 1);
                b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
                b.pos(0, 0, 0).color(frC, fgC, fbC, flashA).endVertex();
                b.pos(sw, 0, 0).color(frC, fgC, fbC, flashA).endVertex();
                b.pos(sw, sh, 0).color(frC, fgC, fbC, flashA).endVertex();
                b.pos(0, sh, 0).color(frC, fgC, fbC, flashA).endVertex();
                tes.draw();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            }
            GlStateManager.enableTexture2D();
        }
        // Interactive Domain Clash 2.0 Tug-of-War HUD OR Sleek Active Domain Status Bar
        if (CLASH.active) {
            renderClashHud(fr, sw, e.getPartialTicks());
        } else if (inside != null && bannerLeft <= 0) {
            renderActiveDomainHud(fr, sw, inside, e.getPartialTicks());
        }
        if (bannerLeft <= 0) {
            return;
        }

        float u = (float) (bannerTotal - bannerLeft + e.getPartialTicks()) / (float) Math.max(1, bannerTotal);
        u = Math.max(0.0f, Math.min(1.0f, u));
        float alpha = Math.min(1.0f, Math.min(u / 0.16f, (1.0f - u) / 0.22f));
        float smooth = alpha * alpha * (3.0f - 2.0f * alpha);
        int ia = Math.round(255.0f * smooth);
        if (ia < 12) {
            return;
        }
        float[] cr = FxClient.core(bannerEl);
        float[] mn = FxClient.main(bannerEl);
        double cy = sh * 0.21;
        double lineHalf = (115.0 + fr.getStringWidth(bannerTitle) * 0.65) * Math.min(1.0f, u / 0.18f);

        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder b = tes.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_COLOR);
        b.pos(sw * 0.5 - lineHalf, cy - 1.0, 0.0).color(mn[0], mn[1], mn[2], 0.0f).endVertex();
        b.pos(sw * 0.5, cy - 1.0, 0.0).color(cr[0], cr[1], cr[2], 0.90f * smooth).endVertex();
        b.pos(sw * 0.5, cy + 1.0, 0.0).color(cr[0], cr[1], cr[2], 0.90f * smooth).endVertex();
        b.pos(sw * 0.5 - lineHalf, cy + 1.0, 0.0).color(mn[0], mn[1], mn[2], 0.0f).endVertex();

        b.pos(sw * 0.5, cy - 1.0, 0.0).color(cr[0], cr[1], cr[2], 0.90f * smooth).endVertex();
        b.pos(sw * 0.5 + lineHalf, cy - 1.0, 0.0).color(mn[0], mn[1], mn[2], 0.0f).endVertex();
        b.pos(sw * 0.5 + lineHalf, cy + 1.0, 0.0).color(mn[0], mn[1], mn[2], 0.0f).endVertex();
        b.pos(sw * 0.5, cy + 1.0, 0.0).color(cr[0], cr[1], cr[2], 0.90f * smooth).endVertex();
        tes.draw();
        GlStateManager.enableTexture2D();

        String top = "§d§l✦ DOMAIN EXPANSION ✦";
        int tw = fr.getStringWidth(top);
        fr.drawStringWithShadow(top, sw / 2 - tw / 2, (int) (cy - 26), 0xFFFFFF | (ia << 24));

        String main = "§f§l" + bannerTitle;
        int mw = fr.getStringWidth(main);
        float scale = 1.48f;
        AllyHud.topBar((int) (sw * 0.5f - mw * scale * 0.5f), (int) cy + 15);
        GlStateManager.pushMatrix();
        GlStateManager.translate(sw * 0.5f - (mw * scale) * 0.5f, (float) (cy - 14.0), 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        fr.drawStringWithShadow(main, 0, 0, 0xFFFFFF | (ia << 24));
        GlStateManager.popMatrix();

        if (!bannerSub.isEmpty()) {
            String sub = "§7[ " + bannerSub + " ]";
            int swd = fr.getStringWidth(sub);
            fr.drawStringWithShadow(sub, sw / 2 - swd / 2, (int) (cy + 6), 0xDDDDDD | (ia << 24));
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        RenderHelper.disableStandardItemLighting();
    }

    private static void renderClashHud(FontRenderer fr, int sw, float pt) {
        int barW = 248;
        int barH = 10;
        int x0 = (sw - barW) / 2;
        int y0 = 24;
        int pRgb = DomainCatalog.ACCENT_RGB[CLASH.playerRealm];
        int bRgb = DomainCatalog.ACCENT_RGB[CLASH.bossRealm];
        float bal = Math.max(0.02f, Math.min(0.98f, CLASH.renderBalance));
        int splitX = x0 + Math.round(barW * bal);
        String sec = String.format("%.1fs", Math.max(0.0f, (CLASH.ticksLeft - pt) / 20.0f));

        // Backdrop pill
        AllyHud.topBar(x0 - 8, y0 + barH + 18);
        UiKit.rect(x0 - 8, y0 - 16, x0 + barW + 8, y0 + barH + 18, 0xCC0E0C10);
        UiKit.rect(x0 - 8, y0 - 16, x0 + barW + 8, y0 - 15, 0xFFD8A848);
        UiKit.rect(x0 - 8, y0 + barH + 17, x0 + barW + 8, y0 + barH + 18, 0x90604828);

        String head = "\u00a76\u00a7l\u2694 DOMAIN CLASH \u00a7f" + sec;
        fr.drawStringWithShadow(head, sw / 2 - fr.getStringWidth(head) / 2, y0 - 13, 0xFFFFFF);

        // Side labels
        String pLbl = UiKit.fit(fr, "", CLASH.playerName, barW / 2 - 42);
        String bLbl = UiKit.fit(fr, "", CLASH.bossName, barW / 2 - 42);
        fr.drawStringWithShadow(pLbl, x0, y0 - 12, 0xFF000000 | pRgb);
        fr.drawStringWithShadow(bLbl, x0 + barW - fr.getStringWidth(bLbl), y0 - 12, 0xFF000000 | bRgb);

        // Tug-of-War split bar
        UiKit.rect(x0 - 1, y0 - 1, x0 + barW + 1, y0 + barH + 1, 0xFF2C2420);
        UiKit.rect(x0, y0, splitX, y0 + barH, 0xE8000000 | pRgb);
        UiKit.rect(splitX, y0, x0 + barW, y0 + barH, 0xE8000000 | bRgb);
        // Center 50% threshold tick
        UiKit.rect(x0 + barW / 2, y0 - 2, x0 + barW / 2 + 1, y0 + barH + 2, 0x90FFFFFF);
        // Glowing clash collision spark at boundary
        UiKit.rect(splitX - 2, y0 - 2, splitX + 2, y0 + barH + 2, 0xFFFFFFFF);

        // Action prompt underneath
        String key = PowerHud.domainKeyName();
        String surgeTxt = CLASH.surgeCd <= 0 ? "\u00a7b[" + key + "] Surge +10%" : "\u00a78[" + key + "] Surge...";
        String prompt = surgeTxt + "  \u00a77\u00b7  \u00a7fAttack +4%  \u00a77\u00b7  \u00a7ePerfect Parry +18%";
        fr.drawStringWithShadow(prompt, sw / 2 - fr.getStringWidth(prompt) / 2, y0 + barH + 5, 0xFFFFFF);
    }

    private static void renderActiveDomainHud(FontRenderer fr, int sw, LiveDom d, float pt) {
        float remTicks = Math.max(0.0f, d.totalTicks - (d.ageTicks + pt));
        float frac = Math.max(0.0f, Math.min(1.0f, remTicks / Math.max(1.0f, (float) d.totalTicks)));
        int rgb = DomainCatalog.ACCENT_RGB[Math.max(0, Math.min(DomainCatalog.COUNT - 1, d.realm))];
        String title = (d.title != null && !d.title.isEmpty()) ? d.title : DomainCatalog.NAME[d.realm];
        String sec = String.format("%.1fs", remTicks / 20.0f);

        int w = 204;
        int x0 = (sw - w) / 2;
        int y0 = 12;
        AllyHud.topBar(x0, y0 + 18);
        UiKit.rect(x0, y0, x0 + w, y0 + 18, 0xB8100E0C);
        UiKit.rect(x0, y0, x0 + 2, y0 + 18, 0xFF000000 | rgb);
        UiKit.rect(x0, y0, x0 + w, y0 + 1, 0x60483C2E);
        fr.drawStringWithShadow(UiKit.fit(fr, "\u00a7f", title, w - 42), x0 + 6, y0 + 3, 0xFFFFFF);
        fr.drawStringWithShadow(sec, x0 + w - 5 - fr.getStringWidth(sec), y0 + 3, 0xFF000000 | rgb);
        // Slim countdown drain bar
        UiKit.rect(x0 + 6, y0 + 14, x0 + w - 5, y0 + 16, 0xFF221E1A);
        int fw = Math.max(2, Math.round((w - 11) * frac));
        UiKit.rect(x0 + 6, y0 + 14, x0 + 6 + fw, y0 + 16, 0xFF000000 | rgb);
    }
}
