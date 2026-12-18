package com.imba.undyingarcana;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * Real GPU GLSL + Multi-Pass Framebuffer (FBO) Post-Processing Engine (God Wand & JJK style):
 * - Isolates hardware depth-tested mod VFX via (worldPost - worldPre) FBO subtraction (zero bleed through walls!)
 * - Dual-scale separable 9-tap Gaussian HDR Bloom (half-res tight plasma glow + quarter-res wide light bleed)
 * - Screen-space 3D-projected shockwave refraction with RGB chromatic aberration
 * - Real JJK high-contrast black-and-white / inverted anime Impact Frames + radial zoom blur
 * - Full-world Domain color-grading (transforms real Minecraft blocks/trees/mobs into Domain atmosphere)
 */
@SideOnly(Side.CLIENT)
public final class ArcaneShaders {
    private static final Logger LOG = LogManager.getLogger("UA-Shaders");

    public static volatile boolean enabled = true;
    public static volatile float bloomIntensity = 0.48f;
    public static volatile boolean distortionEnabled = true;
    public static volatile boolean impactFramesEnabled = true;

    private static boolean initTried;
    private static boolean supported;

    private static int progCopy;
    private static int progExtract;
    private static int progBlur;
    private static int progComposite;

    // Uniform caches
    private static int uCopyTex;
    private static int uExtPre, uExtPost, uExtDomain;
    private static int uBlurTex, uBlurDir;
    private static int uCompScene, uCompBloom1, uCompBloom2, uCompBloomGain, uCompAspect;
    private static int uCompShock0, uCompShock1, uCompShock2;
    private static int uCompRadial, uCompGrade, uCompGradeTint, uCompImpact;

    private static Framebuffer preFbo;
    private static Framebuffer postFbo;
    private static Framebuffer bloomHalfA;
    private static Framebuffer bloomHalfB;
    private static Framebuffer bloomQtrA;
    private static Framebuffer bloomQtrB;
    private static int fboW, fboH;
    private static boolean preCaptured;

    // Captured camera matrices for projecting 3D world shockwaves onto screen UV
    private static final FloatBuffer MV_BUF = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private static final FloatBuffer PROJ_BUF = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private static double camX, camY, camZ;

    // Active screen-space shockwave distortion pulses (up to 3 simultaneous)
    private static final ShockPulse[] SHOCKS = new ShockPulse[3];

    // Impact frame & radial zoom blur states
    private static int impactLeft, impactTotal;
    private static boolean impactInvert;
    private static float radialPow;
    private static int radialLeft, radialTotal;
    private static Vec3d radialWorldPos;

    // Live Domain world color-grading targets (set each frame by DomainClient)
    private static float gradeStrength;
    private static float gradeDark = 1.0f;
    private static float gradeContrast = 1.0f;
    private static float gradeDesat;
    private static float gradeR = 1.0f, gradeG = 1.0f, gradeB = 1.0f;

    private static final class ShockPulse {
        Vec3d worldPos;
        float maxRadius;
        float strength;
        int age;
        int life;
    }

    // -------------------- GLSL #version 120 Shaders --------------------

    public static final String QUAD_VERT =
            "#version 120\n"
          + "varying vec2 vUv;\n"
          + "void main() {\n"
          + "    vUv = gl_MultiTexCoord0.xy;\n"
          + "    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n"
          + "}\n";

    private static final String COPY_FRAG =
            "#version 120\n"
          + "uniform sampler2D uTex;\n"
          + "varying vec2 vUv;\n"
          + "void main() {\n"
          + "    gl_FragColor = texture2D(uTex, vUv);\n"
          + "}\n";

    public static final String EXTRACT_FRAG =
            "#version 120\n"
          + "uniform sampler2D uPre;\n"
          + "uniform sampler2D uPost;\n"
          + "uniform float uDomain;\n"
          + "varying vec2 vUv;\n"
          + "void main() {\n"
          + "    vec3 pre = texture2D(uPre, vUv).rgb;\n"
          + "    vec3 post = texture2D(uPost, vUv).rgb;\n"
          + "    vec3 diff = max(vec3(0.0), post - pre);\n"
          + "    float m = max(diff.r, max(diff.g, diff.b));\n"
          + "    float luma = dot(post, vec3(0.2126, 0.7152, 0.0722));\n"
          + "    // Selective high-threshold natural optical bloom: glows softly around hot 3D cores, zero white-out fog!\n"
          + "    float vfxMask = smoothstep(0.10, 0.36, m);\n"
          + "    float hotPeak = smoothstep(0.58, 0.94, luma);\n"
          + "    vec3 trueHue = mix(diff, post, 0.88);\n"
          + "    vec3 vfxGlow = trueHue * vfxMask * hotPeak * 1.05;\n"
          + "    vec3 domGlow = post * smoothstep(0.86, 1.0, luma) * (0.18 * uDomain);\n"
          + "    gl_FragColor = vec4(vfxGlow + domGlow, 1.0);\n"
          + "}\n";

    public static final String BLUR_FRAG =
            "#version 120\n"
          + "uniform sampler2D uTex;\n"
          + "uniform vec2 uDir;\n"
          + "varying vec2 vUv;\n"
          + "void main() {\n"
          + "    vec3 c = texture2D(uTex, vUv).rgb * 0.227027;\n"
          + "    c += texture2D(uTex, vUv + uDir * 1.384615).rgb * 0.316216;\n"
          + "    c += texture2D(uTex, vUv - uDir * 1.384615).rgb * 0.316216;\n"
          + "    c += texture2D(uTex, vUv + uDir * 3.230769).rgb * 0.070270;\n"
          + "    c += texture2D(uTex, vUv - uDir * 3.230769).rgb * 0.070270;\n"
          + "    gl_FragColor = vec4(c, 1.0);\n"
          + "}\n";

    public static final String COMPOSITE_FRAG =
            "#version 120\n"
          + "uniform sampler2D uScene;\n"
          + "uniform sampler2D uBloom1;\n"
          + "uniform sampler2D uBloom2;\n"
          + "uniform float uBloomGain;\n"
          + "uniform float uAspect;\n"
          + "uniform vec4 uShock0;\n"
          + "uniform vec4 uShock1;\n"
          + "uniform vec4 uShock2;\n"
          + "uniform vec4 uRadial;\n"
          + "uniform vec4 uGrade;\n"
          + "uniform vec3 uGradeTint;\n"
          + "uniform vec2 uImpact;\n"
          + "varying vec2 vUv;\n"
          + "vec2 applyShock(vec2 uv, vec4 sh, out float chroma) {\n"
          + "    chroma = 0.0;\n"
          + "    if (sh.w <= 0.001) return uv;\n"
          + "    vec2 diff = uv - sh.xy;\n"
          + "    vec2 adiff = vec2(diff.x * uAspect, diff.y);\n"
          + "    float dist = length(adiff);\n"
          + "    float band = 0.055 + sh.z * 0.14;\n"
          + "    float dr = (dist - sh.z) / band;\n"
          + "    float ring = exp(-(dr * dr));\n"
          + "    if (ring < 0.01) return uv;\n"
          + "    vec2 dir = dist > 0.0001 ? normalize(diff) : vec2(0.0);\n"
          + "    float push = ring * sh.w * 0.048;\n"
          + "    chroma = ring * sh.w * 0.014;\n"
          + "    return clamp(uv - dir * push, vec2(0.002), vec2(0.998));\n"
          + "}\n"
          + "void main() {\n"
          + "    float c0, c1, c2;\n"
          + "    vec2 uv = applyShock(vUv, uShock0, c0);\n"
          + "    uv = applyShock(uv, uShock1, c1);\n"
          + "    uv = applyShock(uv, uShock2, c2);\n"
          + "    float chroma = min(0.022, c0 + c1 + c2);\n"
          + "    vec3 col;\n"
          + "    if (chroma > 0.0008) {\n"
          + "        vec2 ca = (uv - vec2(0.5)) * (chroma * 2.4);\n"
          + "        col.r = texture2D(uScene, clamp(uv + ca, vec2(0.002), vec2(0.998))).r;\n"
          + "        col.g = texture2D(uScene, uv).g;\n"
          + "        col.b = texture2D(uScene, clamp(uv - ca, vec2(0.002), vec2(0.998))).b;\n"
          + "    } else {\n"
          + "        col = texture2D(uScene, uv).rgb;\n"
          + "    }\n"
          + "    if (uRadial.z > 0.005) {\n"
          + "        vec2 dir = (uv - uRadial.xy) * (uRadial.z * 0.032);\n"
          + "        vec3 acc = col;\n"
          + "        acc += texture2D(uScene, clamp(uv - dir * 0.4, vec2(0.002), vec2(0.998))).rgb;\n"
          + "        acc += texture2D(uScene, clamp(uv - dir * 0.8, vec2(0.002), vec2(0.998))).rgb;\n"
          + "        acc += texture2D(uScene, clamp(uv - dir * 1.3, vec2(0.002), vec2(0.998))).rgb;\n"
          + "        acc += texture2D(uScene, clamp(uv - dir * 1.9, vec2(0.002), vec2(0.998))).rgb;\n"
          + "        col = mix(col, acc * 0.2, min(0.85, uRadial.z));\n"
          + "    }\n"
          + "    vec3 b1 = texture2D(uBloom1, uv).rgb;\n"
          + "    vec3 b2 = texture2D(uBloom2, uv).rgb;\n"
          + "    // Tight restrained optical sheen (zero milky bloom smear!)\n"
          + "    vec3 bloom = (b1 * 0.76 + b2 * 0.24) * uBloomGain;\n"
          + "    if (uGrade.x > 0.005) {\n"
          + "        float gStr = uGrade.x;\n"
          + "        float lum = dot(col, vec3(0.2126, 0.7152, 0.0722));\n"
          + "        vec3 graded = mix(col, vec3(lum), uGrade.w);\n"
          + "        graded = (graded - 0.5) * uGrade.z + 0.5;\n"
          + "        graded = max(vec3(0.0), graded) * uGrade.y * uGradeTint;\n"
          + "        col = mix(col, graded, gStr);\n"
          + "    }\n"
          + "    col = col + bloom;\n"
          + "    // Crisp cinema tone shoulder preserving deep shadows & rich color saturation\n"
          + "    vec3 mapped = col / (vec3(1.0) + max(vec3(0.0), col - 0.90) * 0.35);\n"
          + "    col = mix(col, mapped, clamp(max(bloom.r, max(bloom.g, bloom.b)) * 0.8, 0.0, 1.0));\n"
          + "    if (uImpact.x > 0.01) {\n"
          + "        // Clean 3D Cinematic Monochrome High-Contrast Impact Frame (smooth tonal 3D lighting, no wireframe grass noise!)\n"
          + "        float lumC = dot(col, vec3(0.299, 0.587, 0.114));\n"
          + "        float hiCon = smoothstep(0.18, 0.72, lumC);\n"
          + "        float mono = uImpact.y > 0.5 ? hiCon : (1.0 - hiCon);\n"
          + "        vec3 bw = vec3(mono) + bloom * 0.75;\n"
          + "        col = mix(col, clamp(bw, 0.0, 1.0), uImpact.x);\n"
          + "    }\n"
          + "    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);\n"
          + "}\n";

    // -------------------- Public Trigger API --------------------

    public static void triggerShockwave(Vec3d worldPos, float strength, int lifeTicks) {
        if (!enabled || !distortionEnabled || DebugToggles.noFx || FxCine.off) {
            return;
        }
        int slot = 0;
        float bestAge = -1.0f;
        for (int i = 0; i < SHOCKS.length; ++i) {
            if (SHOCKS[i] == null) {
                slot = i;
                break;
            }
            float prog = (float) SHOCKS[i].age / (float) Math.max(1, SHOCKS[i].life);
            if (prog > bestAge) {
                bestAge = prog;
                slot = i;
            }
        }
        ShockPulse sp = new ShockPulse();
        sp.worldPos = worldPos;
        sp.maxRadius = 0.85f;
        sp.strength = Math.max(0.15f, Math.min(2.2f, strength));
        sp.age = 0;
        sp.life = Math.max(6, lifeTicks);
        SHOCKS[slot] = sp;
    }

    public static void triggerImpactFrame(int ticks, boolean invert) {
        if (!enabled || !impactFramesEnabled || DebugToggles.noFx || FxCine.off) {
            return;
        }
        impactTotal = Math.max(2, Math.min(6, ticks));
        impactLeft = impactTotal;
        impactInvert = invert;
    }

    public static void triggerRadialBlur(Vec3d worldPos, float power, int ticks) {
        if (!enabled || !distortionEnabled || DebugToggles.noFx || FxCine.off) {
            return;
        }
        radialWorldPos = worldPos;
        radialPow = Math.max(radialPow, Math.min(1.4f, power));
        radialTotal = Math.max(4, ticks);
        radialLeft = Math.max(radialLeft, radialTotal);
    }

    /** Called by DomainClient every tick/frame while player is inside an active Domain. */
    public static void setDomainGrading(float strength, float darkMul, float contrast, float desat, float tr, float tg, float tb) {
        gradeStrength = Math.max(0.0f, Math.min(1.0f, strength));
        gradeDark = darkMul;
        gradeContrast = contrast;
        gradeDesat = desat;
        gradeR = tr;
        gradeG = tg;
        gradeB = tb;
    }

    public static void clearDomainGrading() {
        gradeStrength = 0.0f;
    }

    public static boolean isAvailable() {
        return supported && enabled;
    }

    // -------------------- Lifecycle & Compilation --------------------

    private static boolean ensureInit() {
        if (initTried) {
            return supported;
        }
        initTried = true;
        try {
            if (!OpenGlHelper.isFramebufferEnabled() || !GLContext.getCapabilities().OpenGL20) {
                LOG.warn("FBO or OpenGL 2.0 not supported; disabling ArcaneShaders.");
                supported = false;
                return false;
            }
            progCopy = linkProgram(QUAD_VERT, COPY_FRAG, "copy");
            progExtract = linkProgram(QUAD_VERT, EXTRACT_FRAG, "extract");
            progBlur = linkProgram(QUAD_VERT, BLUR_FRAG, "blur");
            progComposite = linkProgram(QUAD_VERT, COMPOSITE_FRAG, "composite");
            if (progCopy == 0 || progExtract == 0 || progBlur == 0 || progComposite == 0) {
                LOG.warn("ArcaneShaders failed to compile/link; falling back to vanilla pipeline.");
                disposePrograms();
                supported = false;
                return false;
            }
            uCopyTex = GL20.glGetUniformLocation(progCopy, "uTex");
            uExtPre = GL20.glGetUniformLocation(progExtract, "uPre");
            uExtPost = GL20.glGetUniformLocation(progExtract, "uPost");
            uExtDomain = GL20.glGetUniformLocation(progExtract, "uDomain");
            uBlurTex = GL20.glGetUniformLocation(progBlur, "uTex");
            uBlurDir = GL20.glGetUniformLocation(progBlur, "uDir");
            uCompScene = GL20.glGetUniformLocation(progComposite, "uScene");
            uCompBloom1 = GL20.glGetUniformLocation(progComposite, "uBloom1");
            uCompBloom2 = GL20.glGetUniformLocation(progComposite, "uBloom2");
            uCompBloomGain = GL20.glGetUniformLocation(progComposite, "uBloomGain");
            uCompAspect = GL20.glGetUniformLocation(progComposite, "uAspect");
            uCompShock0 = GL20.glGetUniformLocation(progComposite, "uShock0");
            uCompShock1 = GL20.glGetUniformLocation(progComposite, "uShock1");
            uCompShock2 = GL20.glGetUniformLocation(progComposite, "uShock2");
            uCompRadial = GL20.glGetUniformLocation(progComposite, "uRadial");
            uCompGrade = GL20.glGetUniformLocation(progComposite, "uGrade");
            uCompGradeTint = GL20.glGetUniformLocation(progComposite, "uGradeTint");
            uCompImpact = GL20.glGetUniformLocation(progComposite, "uImpact");
            supported = true;
            LOG.info("ArcaneShaders GLSL + Multi-Pass FBO Bloom/Distortion initialized.");
            return true;
        } catch (Throwable t) {
            LOG.warn("ArcaneShaders init failed: " + t.getMessage());
            disposePrograms();
            supported = false;
            return false;
        }
    }

    static int linkProgram(String vertSrc, String fragSrc, String label) {
        int vs = compileShader(GL20.GL_VERTEX_SHADER, vertSrc, label + ".vert");
        if (vs == 0) return 0;
        int fs = compileShader(GL20.GL_FRAGMENT_SHADER, fragSrc, label + ".frag");
        if (fs == 0) {
            GL20.glDeleteShader(vs);
            return 0;
        }
        int prog = GL20.glCreateProgram();
        GL20.glAttachShader(prog, vs);
        GL20.glAttachShader(prog, fs);
        GL20.glLinkProgram(prog);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            LOG.warn("Shader link error [" + label + "]: " + GL20.glGetProgramInfoLog(prog, 2048));
            GL20.glDeleteProgram(prog);
            return 0;
        }
        return prog;
    }

    private static int compileShader(int type, String src, String label) {
        int sh = GL20.glCreateShader(type);
        GL20.glShaderSource(sh, src);
        GL20.glCompileShader(sh);
        if (GL20.glGetShaderi(sh, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            LOG.warn("Shader compile error [" + label + "]: " + GL20.glGetShaderInfoLog(sh, 2048));
            GL20.glDeleteShader(sh);
            return 0;
        }
        return sh;
    }

    private static void disposePrograms() {
        if (progCopy != 0) { GL20.glDeleteProgram(progCopy); progCopy = 0; }
        if (progExtract != 0) { GL20.glDeleteProgram(progExtract); progExtract = 0; }
        if (progBlur != 0) { GL20.glDeleteProgram(progBlur); progBlur = 0; }
        if (progComposite != 0) { GL20.glDeleteProgram(progComposite); progComposite = 0; }
    }

    private static void ensureFbos(int w, int h) {
        if (w < 16 || h < 16) {
            return;
        }
        if (preFbo != null && fboW == w && fboH == h) {
            return;
        }
        deleteFbos();
        int hw = Math.max(8, w / 2);
        int hh = Math.max(8, h / 2);
        int qw = Math.max(4, w / 4);
        int qh = Math.max(4, h / 4);
        preFbo = makeFbo(w, h);
        postFbo = makeFbo(w, h);
        bloomHalfA = makeFbo(hw, hh);
        bloomHalfB = makeFbo(hw, hh);
        bloomQtrA = makeFbo(qw, qh);
        bloomQtrB = makeFbo(qw, qh);
        fboW = w;
        fboH = h;
    }

    private static Framebuffer makeFbo(int w, int h) {
        Framebuffer f = new Framebuffer(w, h, false);
        f.setFramebufferFilter(GL11.GL_LINEAR);
        f.setFramebufferColor(0.0f, 0.0f, 0.0f, 0.0f);
        return f;
    }

    private static void deleteFbos() {
        if (preFbo != null) { preFbo.deleteFramebuffer(); preFbo = null; }
        if (postFbo != null) { postFbo.deleteFramebuffer(); postFbo = null; }
        if (bloomHalfA != null) { bloomHalfA.deleteFramebuffer(); bloomHalfA = null; }
        if (bloomHalfB != null) { bloomHalfB.deleteFramebuffer(); bloomHalfB = null; }
        if (bloomQtrA != null) { bloomQtrA.deleteFramebuffer(); bloomQtrA = null; }
        if (bloomQtrB != null) { bloomQtrB.deleteFramebuffer(); bloomQtrB = null; }
        fboW = fboH = 0;
    }

    // -------------------- Event Hooks --------------------

    private static boolean hasActiveScreenFx() {
        if (gradeStrength > 0.001f || impactLeft > 0 || radialLeft > 0) {
            return true;
        }
        for (int i = 0; i < SHOCKS.length; ++i) {
            if (SHOCKS[i] != null) return true;
        }
        return false;
    }

    /** Zero-cost fast path: skip all 10 FBO shader passes when zero mod VFX/Domains/Trails/ScreenFX are active! */
    private static boolean hasActivePostWork() {
        return hasActiveScreenFx()
                || DomainClient.hasActive()
                || !FxMesh.MESHES.isEmpty()
                || FxSprite.size() > 0
                || WeaponTrail.hasActive();
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        for (int i = 0; i < SHOCKS.length; ++i) SHOCKS[i] = null;
        impactLeft = 0;
        radialLeft = 0;
        radialPow = 0.0f;
        gradeStrength = 0.0f;
        Minecraft.getMinecraft().addScheduledTask(() -> {
            deleteFbos();
            ArcaneObjModel.clearCache();
        });
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.isGamePaused()) {
            return;
        }
        for (int i = 0; i < SHOCKS.length; ++i) {
            if (SHOCKS[i] != null && ++SHOCKS[i].age >= SHOCKS[i].life) {
                SHOCKS[i] = null;
            }
        }
        if (impactLeft > 0) --impactLeft;
        if (radialLeft > 0) {
            if (--radialLeft <= 0) radialPow = 0.0f;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onWorldPreVfx(RenderWorldLastEvent e) {
        preCaptured = false;
        if (!enabled || DebugToggles.noFx || FxCine.off || !hasActivePostWork()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        Framebuffer main = mc.getFramebuffer();
        Entity view = mc.getRenderViewEntity();
        if (main == null || view == null || main.framebufferWidth < 16 || main.framebufferHeight < 16) {
            return;
        }
        if (!ensureInit()) {
            return;
        }
        ensureFbos(main.framebufferWidth, main.framebufferHeight);
        if (preFbo == null) {
            return;
        }

        FxPerf.begin();
        // Capture world matrices + camera pos BEFORE any VFX render
        float pt = e.getPartialTicks();
        camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        MV_BUF.clear();
        PROJ_BUF.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MV_BUF);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJ_BUF);

        beginPostState();
        try {
            copyFbo(main, preFbo);
            preCaptured = true;
        } finally {
            endPostState(main);
            FxPerf.end();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onWorldPostVfx(RenderWorldLastEvent e) {
        if (!preCaptured || !enabled || !supported || DebugToggles.noFx || FxCine.off) {
            return;
        }
        preCaptured = false;
        Minecraft mc = Minecraft.getMinecraft();
        Framebuffer main = mc.getFramebuffer();
        if (main == null || postFbo == null || main.framebufferWidth != fboW || main.framebufferHeight != fboH) {
            return;
        }
        float pt = e.getPartialTicks();

        FxPerf.begin();
        beginPostState();
        try {
            // 1) Copy post-VFX live screen (hardware depth-tested VFX included!)
            copyFbo(main, postFbo);

            // 2) Extract exact VFX emissive diff + bright Domain glows into half-res bloomHalfA
            bloomHalfA.bindFramebuffer(true);
            GL20.glUseProgram(progExtract);
            bindUnit(0, preFbo.framebufferTexture);
            bindUnit(1, postFbo.framebufferTexture);
            GL20.glUniform1i(uExtPre, 0);
            GL20.glUniform1i(uExtPost, 1);
            GL20.glUniform1f(uExtDomain, gradeStrength);
            drawFullscreenQuad();

            // 3) Tight HDR Bloom pass (half-res H + V)
            blurPass(bloomHalfA, bloomHalfB, 1.15f / (float) bloomHalfA.framebufferWidth, 0.0f);
            blurPass(bloomHalfB, bloomHalfA, 0.0f, 1.15f / (float) bloomHalfA.framebufferHeight);

            // 4) Downsample & Wide Atmospheric Bloom (1x Qtr pass normally; 2x only inside active Domain at high quality)
            copyFbo(bloomHalfA, bloomQtrA);
            blurPass(bloomQtrA, bloomQtrB, 1.95f / (float) bloomQtrA.framebufferWidth, 0.0f);
            blurPass(bloomQtrB, bloomQtrA, 0.0f, 1.95f / (float) bloomQtrA.framebufferHeight);
            if (DomainClient.hasActive() && FxPerf.q >= 0.75f) {
                blurPass(bloomQtrA, bloomQtrB, 2.4f / (float) bloomQtrA.framebufferWidth, 0.0f);
                blurPass(bloomQtrB, bloomQtrA, 0.0f, 2.4f / (float) bloomQtrA.framebufferHeight);
            }

            // 5) Final Composite onto main Minecraft framebuffer BEFORE HUD renders!
            main.bindFramebuffer(true);
            GL20.glUseProgram(progComposite);
            bindUnit(0, postFbo.framebufferTexture);
            bindUnit(1, bloomHalfA.framebufferTexture);
            bindUnit(2, bloomQtrA.framebufferTexture);
            GL20.glUniform1i(uCompScene, 0);
            GL20.glUniform1i(uCompBloom1, 1);
            GL20.glUniform1i(uCompBloom2, 2);
            GL20.glUniform1f(uCompBloomGain, Math.max(0.0f, bloomIntensity) * Math.max(0.45f, FxPerf.q));
            GL20.glUniform1f(uCompAspect, (float) fboW / (float) Math.max(1, fboH));

            uploadShock(uCompShock0, SHOCKS[0], pt);
            uploadShock(uCompShock1, SHOCKS[1], pt);
            uploadShock(uCompShock2, SHOCKS[2], pt);

            if (radialLeft > 0 && distortionEnabled) {
                float[] ruv = projectToUv(radialWorldPos);
                float rp = radialPow * Math.max(0.0f, ((float) radialLeft - pt) / (float) Math.max(1, radialTotal));
                GL20.glUniform4f(uCompRadial, ruv[0], ruv[1], rp, 0.0f);
            } else {
                GL20.glUniform4f(uCompRadial, 0.5f, 0.5f, 0.0f, 0.0f);
            }

            GL20.glUniform4f(uCompGrade, gradeStrength, gradeDark, gradeContrast, gradeDesat);
            GL20.glUniform3f(uCompGradeTint, gradeR, gradeG, gradeB);

            if (impactLeft > 0 && impactFramesEnabled) {
                float imp = Math.max(0.0f, Math.min(1.0f, ((float) impactLeft - pt) / (float) Math.max(1, impactTotal)));
                GL20.glUniform2f(uCompImpact, imp > 0.2f ? 0.92f : imp * 4.0f, impactInvert ? 1.0f : 0.0f);
            } else {
                GL20.glUniform2f(uCompImpact, 0.0f, 0.0f);
            }

            drawFullscreenQuad();
        } catch (RuntimeException ex) {
            LOG.warn("ArcaneShaders post-pass error: " + ex.getMessage());
        } finally {
            endPostState(main);
            FxPerf.end();
        }
    }

    private static void uploadShock(int loc, ShockPulse sp, float pt) {
        if (sp == null || !distortionEnabled) {
            GL20.glUniform4f(loc, 0.5f, 0.5f, 0.0f, 0.0f);
            return;
        }
        float u = Math.max(0.0f, Math.min(1.0f, ((float) sp.age + pt) / (float) Math.max(1, sp.life)));
        float ease = 1.0f - (1.0f - u) * (1.0f - u);
        float rad = sp.maxRadius * ease;
        float str = sp.strength * (1.0f - u) * Math.min(1.0f, u * 5.0f);
        float[] uv = projectToUv(sp.worldPos);
        GL20.glUniform4f(loc, uv[0], uv[1], rad, str);
    }

    private static float[] projectToUv(Vec3d pos) {
        if (pos == null) {
            return new float[] { 0.5f, 0.5f };
        }
        float x = (float) (pos.x - camX);
        float y = (float) (pos.y - camY);
        float z = (float) (pos.z - camZ);
        // Column-major OpenGL matrices
        float ex = MV_BUF.get(0) * x + MV_BUF.get(4) * y + MV_BUF.get(8) * z + MV_BUF.get(12);
        float ey = MV_BUF.get(1) * x + MV_BUF.get(5) * y + MV_BUF.get(9) * z + MV_BUF.get(13);
        float ez = MV_BUF.get(2) * x + MV_BUF.get(6) * y + MV_BUF.get(10) * z + MV_BUF.get(14);
        float ew = MV_BUF.get(3) * x + MV_BUF.get(7) * y + MV_BUF.get(11) * z + MV_BUF.get(15);

        float cx = PROJ_BUF.get(0) * ex + PROJ_BUF.get(4) * ey + PROJ_BUF.get(8) * ez + PROJ_BUF.get(12) * ew;
        float cy = PROJ_BUF.get(1) * ex + PROJ_BUF.get(5) * ey + PROJ_BUF.get(9) * ez + PROJ_BUF.get(13) * ew;
        float cw = PROJ_BUF.get(3) * ex + PROJ_BUF.get(7) * ey + PROJ_BUF.get(11) * ez + PROJ_BUF.get(15) * ew;
        if (cw <= 0.05f) {
            return new float[] { 0.5f, 0.5f };
        }
        float u = Math.max(0.05f, Math.min(0.95f, (cx / cw) * 0.5f + 0.5f));
        float v = Math.max(0.05f, Math.min(0.95f, (cy / cw) * 0.5f + 0.5f));
        return new float[] { u, v };
    }

    private static void copyFbo(Framebuffer src, Framebuffer dst) {
        dst.bindFramebuffer(true);
        GL20.glUseProgram(progCopy);
        bindUnit(0, src.framebufferTexture);
        GL20.glUniform1i(uCopyTex, 0);
        drawFullscreenQuad();
    }

    private static void blurPass(Framebuffer src, Framebuffer dst, float dx, float dy) {
        dst.bindFramebuffer(true);
        GL20.glUseProgram(progBlur);
        bindUnit(0, src.framebufferTexture);
        GL20.glUniform1i(uBlurTex, 0);
        GL20.glUniform2f(uBlurDir, dx, dy);
        drawFullscreenQuad();
    }

    private static void bindUnit(int unit, int texId) {
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE0 + unit);
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(texId);
    }

    private static void beginPostState() {
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0, 1.0, 0.0, 1.0, -1.0, 1.0);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.disableFog();
        GlStateManager.disableLighting();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void drawFullscreenQuad() {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0f, 0.0f); GL11.glVertex2f(0.0f, 0.0f);
        GL11.glTexCoord2f(1.0f, 0.0f); GL11.glVertex2f(1.0f, 0.0f);
        GL11.glTexCoord2f(1.0f, 1.0f); GL11.glVertex2f(1.0f, 1.0f);
        GL11.glTexCoord2f(0.0f, 1.0f); GL11.glVertex2f(0.0f, 1.0f);
        GL11.glEnd();
    }

    private static void endPostState(Framebuffer main) {
        GL20.glUseProgram(0);
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE2);
        GlStateManager.bindTexture(0);
        GlStateManager.setActiveTexture(GL13.GL_TEXTURE1);
        GlStateManager.bindTexture(0);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.popMatrix();
        if (main != null) {
            main.bindFramebuffer(true);
        }
    }
}
