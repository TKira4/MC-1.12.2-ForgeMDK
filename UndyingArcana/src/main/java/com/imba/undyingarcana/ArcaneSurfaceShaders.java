package com.imba.undyingarcana;

import java.nio.FloatBuffer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * V9 Cinema Real-Time 3D GLSL #version 120 Surface Shaders:
 * 1) ENERGY_SHADER: 3D vertex turbulence displacement + Fresnel volumetric shading
 *    (uMode=0: volumetric beams/pillars, uMode=1: Fresnel blast domes/orbs, uMode=2: billowing 3D smoke/dust rings & Mach cones).
 * 2) MONUMENT_SHADER: High-contrast anime-cinema 3D PBR lighting (front-key + opposing fill + bright hemisphere bounce +
 *    crisp Blinn-Phong specular + strong Fresnel eclipse rim + colored ground underglow bounce + atmospheric fog).
 * 3) FLOOR_SHADER: Seamless horizon-blended reflective mirror water / lava-cracked magma / glacial frost / starlight mirror floor.
 * 4) DOMAIN_SKY_SHADER: 4K-crisp procedural GLSL skyboxes for ALL 10 Domain Expansion 2.0 Realms!
 */
@SideOnly(Side.CLIENT)
public final class ArcaneSurfaceShaders {
    private static boolean initTried;
    private static boolean ready;

    private static int progEnergy;
    private static int uEnTex, uEnTime, uEnHot, uEnMode, uEnDisp;

    private static int progMonument;
    private static int uMonTex, uMonUseTex, uMonBaseY, uMonHScale, uMonHOff, uMonSunView, uMonKeyCol, uMonRimCol, uMonFogCol;
    private static int uMonSpecPow, uMonSpecStr, uMonFogDens;

    private static int progFloor;
    private static int uFlTime, uFlRealm, uFlRadius, uFlFog, uFlAccent, uFlCenter, uFlOpen, uFlCam;

    private static int progSky;
    private static int uSkyTime, uSkyTheme, uSkyOpen, uSkyFog, uSkyCore, uSkyMain;

    private static final FloatBuffer MV_MAT = BufferUtils.createFloatBuffer(16);

    public static final String ENERGY_VERT =
            "#version 120\n"
          + "uniform float uTime;\n"
          + "uniform float uDisp;\n"
          + "varying vec2 vUv;\n"
          + "varying vec4 vCol;\n"
          + "varying vec3 vViewPos;\n"
          + "varying vec3 vViewNrm;\n"
          + "void main() {\n"
          + "    vec3 pos = gl_Vertex.xyz;\n"
          + "    vec3 nrm = length(gl_Normal) > 0.001 ? normalize(gl_Normal) : vec3(0.0, 1.0, 0.0);\n"
          + "    if (uDisp > 0.0001) {\n"
          + "        float w1 = sin(pos.x * 2.1 + pos.y * 2.7 - uTime * 5.6 + pos.z * 1.9);\n"
          + "        float w2 = cos(pos.y * 3.8 - pos.z * 3.1 + uTime * 7.8 + pos.x * 2.3);\n"
          + "        pos += nrm * ((w1 * 0.6 + w2 * 0.4) * uDisp);\n"
          + "    }\n"
          + "    vec4 vp = gl_ModelViewMatrix * vec4(pos, 1.0);\n"
          + "    vViewPos = vp.xyz;\n"
          + "    vViewNrm = normalize(gl_NormalMatrix * nrm);\n"
          + "    vUv = gl_MultiTexCoord0.xy;\n"
          + "    vCol = gl_Color;\n"
          + "    gl_Position = gl_ProjectionMatrix * vp;\n"
          + "}\n";

    public static final String ENERGY_FRAG =
            "#version 120\n"
          + "uniform sampler2D uTex;\n"
          + "uniform float uTime;\n"
          + "uniform float uHot;\n"
          + "uniform float uMode;\n"
          + "varying vec2 vUv;\n"
          + "varying vec4 vCol;\n"
          + "varying vec3 vViewPos;\n"
          + "varying vec3 vViewNrm;\n"
          + "void main() {\n"
          + "    vec3 N = normalize(vViewNrm);\n"
          + "    vec3 V = normalize(-vViewPos);\n"
          + "    float ndotv = clamp(abs(dot(N, V)), 0.0, 1.0);\n"
          + "    float fres = pow(max(0.0001, 1.0 - ndotv), 2.0);\n"
          + "    vec2 uv1 = vec2(vUv.x + sin(vUv.y * 4.5 + uTime * 2.4) * 0.06, vUv.y - uTime * 0.72);\n"
          + "    vec4 s1 = texture2D(uTex, uv1);\n"
          + "    vec2 warp = vec2(s1.r - 0.5, s1.a - 0.5) * 0.24;\n"
          + "    vec2 uv2 = vec2(vUv.x * 1.9 - uTime * 0.26, vUv.y * 1.6 - uTime * 1.15) + warp;\n"
          + "    vec4 s2 = texture2D(uTex, uv2);\n"
          + "    float turb = clamp(s1.a * 0.58 + s2.a * 0.74, 0.0, 1.0);\n"
          + "    float filament = pow(clamp(s1.a * s2.a * 2.25, 0.0001, 1.0), 2.0);\n"
          + "    if (uMode < 0.5) {\n"
          + "        float vol = pow(max(0.0001, ndotv), 1.25);\n"
          + "        float coreLine = pow(max(0.0001, ndotv), 3.8);\n"
          + "        vec3 deepCol = vCol.rgb * 0.45;\n"
          + "        vec3 plasmaCol = mix(deepCol, vCol.rgb * 1.24, smoothstep(0.16, 0.76, turb));\n"
          + "        vec3 hotCol = mix(plasmaCol, vec3(0.99, 0.99, 1.0), clamp(filament * uHot * 0.80 + coreLine * uHot * 0.72, 0.0, 0.95));\n"
          + "        float a = clamp((0.36 + turb * 0.66) * vol * vCol.a + filament * vol * 0.40, 0.0, 1.0);\n"
          + "        gl_FragColor = vec4(hotCol, a);\n"
          + "    } else if (uMode < 1.5) {\n"
          + "        vec3 deepCol = vCol.rgb * 0.26;\n"
          + "        vec3 surfCol = mix(deepCol, vCol.rgb * 1.22, smoothstep(0.18, 0.74, turb));\n"
          + "        vec3 rimCol = mix(vCol.rgb * 1.30, vec3(0.96, 0.99, 1.0), 0.58);\n"
          + "        vec3 col = mix(surfCol, rimCol, clamp(fres * 0.88 + filament * uHot * 0.70, 0.0, 0.96));\n"
          + "        float a = clamp((0.20 + turb * 0.46 + fres * 0.82 + filament * 0.38) * vCol.a, 0.0, 0.97);\n"
          + "        gl_FragColor = vec4(col, a);\n"
          + "    } else {\n"
          + "        // Mode 2: Billowing volumetric 3D smoke/dust torus clouds with top-lit & core-rim lighting!\n"
          + "        float lit = clamp(N.y * 0.45 + 0.55, 0.15, 1.0);\n"
          + "        vec3 darkSmoke = vCol.rgb * (0.42 + 0.42 * lit);\n"
          + "        vec3 brightRim = mix(vCol.rgb * 1.35, vec3(0.95, 0.98, 1.0), uHot * 0.55);\n"
          + "        vec3 col = mix(darkSmoke, brightRim, clamp(fres * 0.65 + filament * uHot * 0.45, 0.0, 0.88));\n"
          + "        float puff = smoothstep(0.14, 0.78, turb);\n"
          + "        float a = clamp((0.25 + puff * 0.65) * (0.35 + 0.65 * ndotv) * vCol.a, 0.0, 0.92);\n"
          + "        gl_FragColor = vec4(col, a);\n"
          + "    }\n"
          + "}\n";

    public static final String MONUMENT_VERT =
            "#version 120\n"
          + "uniform float uBaseY;\n"
          + "uniform float uHScale;\n"
          + "uniform float uHOff;\n"
          + "varying vec2 vUv;\n"
          + "varying vec4 vCol;\n"
          + "varying vec3 vViewPos;\n"
          + "varying vec3 vViewNrm;\n"
          + "varying vec3 vObjPos;\n"
          + "varying vec3 vObjNrm;\n"
          + "varying float vHeight;\n"
          + "void main() {\n"
          + "    vec4 vp = gl_ModelViewMatrix * gl_Vertex;\n"
          + "    vViewPos = vp.xyz;\n"
          + "    vec3 nrm = length(gl_Normal) > 0.001 ? normalize(gl_Normal) : vec3(0.0, 1.0, 0.0);\n"
          + "    vObjPos = gl_Vertex.xyz * max(0.01, uHScale) + vec3(0.0, uHOff, 0.0);\n"
          + "    vObjNrm = nrm;\n"
          + "    vViewNrm = normalize(gl_NormalMatrix * nrm);\n"
          + "    vHeight = gl_Vertex.y * uHScale + uHOff - uBaseY;\n"
          + "    vUv = gl_MultiTexCoord0.xy;\n"
          + "    vCol = gl_Color;\n"
          + "    gl_Position = gl_ProjectionMatrix * vp;\n"
          + "}\n";

    public static final String MONUMENT_FRAG =
            "#version 120\n"
          + "uniform sampler2D uTex;\n"
          + "uniform float uUseTex;\n"
          + "uniform vec3 uSunView;\n"
          + "uniform vec3 uKeyCol;\n"
          + "uniform vec3 uRimCol;\n"
          + "uniform vec3 uFogCol;\n"
          + "uniform float uSpecPow;\n"
          + "uniform float uSpecStr;\n"
          + "uniform float uFogDens;\n"
          + "varying vec2 vUv;\n"
          + "varying vec4 vCol;\n"
          + "varying vec3 vViewPos;\n"
          + "varying vec3 vViewNrm;\n"
          + "varying vec3 vObjPos;\n"
          + "varying vec3 vObjNrm;\n"
          + "varying float vHeight;\n"
          + "float mHash(vec2 p) {\n"
          + "    p = fract(p * vec2(127.1, 311.7));\n"
          + "    p += dot(p, p + 34.5);\n"
          + "    return fract(p.x * p.y);\n"
          + "}\n"
          + "float mNoise(vec2 p) {\n"
          + "    vec2 i = floor(p); vec2 f = fract(p);\n"
          + "    vec2 u = f * f * (3.0 - 2.0 * f);\n"
          + "    return mix(mix(mHash(i), mHash(i + vec2(1.0, 0.0)), u.x), mix(mHash(i + vec2(0.0, 1.0)), mHash(i + vec2(1.0, 1.0)), u.x), u.y);\n"
          + "}\n"
          + "float mFbm(vec2 p) {\n"
          + "    float v = 0.0; float a = 0.5;\n"
          + "    for (int i = 0; i < 3; ++i) { v += a * mNoise(p); p = p * 2.11 + vec2(11.3, 23.7); a *= 0.5; }\n"
          + "    return v;\n"
          + "}\n"
          + "// Seamless 3D Triplanar Surface Relief (eliminates plastic smoothness on every curved prop!)\n"
          + "float triGrain(vec3 p, vec3 w) {\n"
          + "    return mFbm(p.yz) * w.x + mFbm(p.xz) * w.y + mFbm(p.xy) * w.z;\n"
          + "}\n"
          + "vec3 acesFilmic(vec3 x) {\n"
          + "    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);\n"
          + "}\n"
          + "void main() {\n"
          + "    vec3 N0 = normalize(vViewNrm);\n"
          + "    if (!gl_FrontFacing) N0 = -N0;\n"
          + "    vec3 V = normalize(-vViewPos);\n"
          + "    vec3 L = normalize(uSunView);\n"
          + "    vec3 Lfill = normalize(vec3(-0.42, 0.35, 0.84));\n"
          + "    float dist = length(vViewPos);\n"
          + "    float aa = clamp(1.0 / (1.0 + dist * 0.055), 0.20, 1.0);\n"
          + "    // 3D triplanar weights & multi-scale procedural stone/bark/metal relief + bump-normal perturbation!\n"
          + "    vec3 wn = abs(normalize(vObjNrm));\n"
          + "    wn = pow(wn, vec3(3.0));\n"
          + "    wn /= max(0.001, wn.x + wn.y + wn.z);\n"
          + "    float macro = triGrain(vObjPos * 0.58, wn);\n"
          + "    float mid = triGrain(vObjPos * 2.35, wn);\n"
          + "    float fine = triGrain(vObjPos * 6.80, wn);\n"
          + "    float eps = 0.065;\n"
          + "    float gx = triGrain((vObjPos + vec3(eps, 0.0, 0.0)) * 2.35, wn) - mid;\n"
          + "    float gy = triGrain((vObjPos + vec3(0.0, eps, 0.0)) * 2.35, wn) - mid;\n"
          + "    float gz = triGrain((vObjPos + vec3(0.0, 0.0, eps)) * 2.35, wn) - mid;\n"
          + "    vec3 bumpObj = vec3(gx, gy, gz) * (1.85 * aa);\n"
          + "    vec3 bumpView = gl_NormalMatrix * bumpObj;\n"
          + "    vec3 N = normalize(N0 - bumpView * (uUseTex > 0.5 ? 0.42 : 0.72));\n"
          + "    vec3 H1 = normalize(L + V);\n"
          + "    vec3 H2 = normalize(Lfill + V);\n"
          + "    vec4 tex = uUseTex > 0.5 ? texture2D(uTex, vUv) : vec4(1.0);\n"
          + "    // Weathered organic albedo modulation (stone pores, carved strata, subtle base grime)\n"
          + "    float wear = mix(0.76, 1.12, macro * 0.55 + mid * 0.30 + fine * 0.15);\n"
          + "    float crevice = smoothstep(0.22, 0.68, mid);\n"
          + "    vec3 albedo = tex.rgb * vCol.rgb * wear * mix(0.84, 1.04, crevice);\n"
          + "    // Physically grounded directional key + cool opposing fill + hemisphere sky bounce (NO blown-out 2x wash!)\n"
          + "    float ndotl = clamp(dot(N, L), 0.0, 1.0);\n"
          + "    float wrap = clamp(dot(N, L) * 0.5 + 0.5, 0.0, 1.0);\n"
          + "    float diffKey = ndotl * 0.78 + pow(wrap, 2.2) * 0.22;\n"
          + "    float diffFill = clamp(dot(N, Lfill), 0.0, 1.0) * 0.22;\n"
          + "    float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);\n"
          + "    vec3 amb = mix(uFogCol * 0.75 + vec3(0.045), uKeyCol * 0.26 + uFogCol * 0.35 + vec3(0.06), hemi);\n"
          + "    // Roughness-broken micro-specular (shimmers across stone/metal grain instead of plastic sheen!)\n"
          + "    float roughBreak = mix(0.35, 1.15, fine * 0.65 + mid * 0.35);\n"
          + "    float spec = (pow(max(0.0001, dot(N, H1)), max(4.0, uSpecPow)) + pow(max(0.0001, dot(N, H2)), max(6.0, uSpecPow * 0.8)) * 0.28) * uSpecStr * 0.52 * roughBreak;\n"
          + "    // Material-tinted subtle Fresnel grazing rim (NEVER unmultiplied neon glow!)\n"
          + "    float fres = pow(max(0.0001, 1.0 - max(0.0, dot(N, V))), 3.4);\n"
          + "    vec3 rimTint = mix(albedo * 1.15, uRimCol, 0.38);\n"
          + "    // Subtle grounded contact AO at base + delicate bounced floor light\n"
          + "    float baseAO = mix(0.54, 1.0, smoothstep(0.0, 1.6, vHeight));\n"
          + "    float under = exp(-max(0.0, vHeight) * 0.65) * clamp(-N.y * 0.5 + 0.4, 0.0, 1.0) * 0.16;\n"
          + "    vec3 lit = (albedo * (amb + uKeyCol * diffKey + mix(uFogCol, uKeyCol, 0.45) * diffFill + uRimCol * under) + mix(uKeyCol, vec3(1.0), 0.35) * spec + rimTint * fres * 0.24) * baseAO;\n"
          + "    lit = acesFilmic(lit * 1.08);\n"
          + "    float fogK = 1.0 - exp(-dist * uFogDens);\n"
          + "    vec3 finalCol = mix(lit, acesFilmic(uFogCol * 1.05), clamp(fogK, 0.0, 0.90));\n"
          + "    gl_FragColor = vec4(clamp(finalCol, 0.0, 1.0), vCol.a * tex.a);\n"
          + "}\n";

    public static final String FLOOR_VERT =
            "#version 120\n"
          + "uniform vec3 uCenter;\n"
          + "varying vec2 vLocal;\n"
          + "varying vec3 vWorldPos;\n"
          + "varying vec3 vViewPos;\n"
          + "void main() {\n"
          + "    vec4 vp = gl_ModelViewMatrix * gl_Vertex;\n"
          + "    vViewPos = vp.xyz;\n"
          + "    vWorldPos = gl_Vertex.xyz;\n"
          + "    vLocal = gl_Vertex.xz - uCenter.xz;\n"
          + "    gl_Position = gl_ProjectionMatrix * vp;\n"
          + "}\n";

    public static final String FLOOR_FRAG =
            "#version 120\n"
          + "uniform float uTime;\n"
          + "uniform float uRealm;\n"
          + "uniform float uRadius;\n"
          + "uniform float uOpen;\n"
          + "uniform vec3 uFog;\n"
          + "uniform vec3 uAccent;\n"
          + "uniform vec3 uCamPos;\n"
          + "varying vec2 vLocal;\n"
          + "varying vec3 vWorldPos;\n"
          + "varying vec3 vViewPos;\n"
          + "float hash21(vec2 p) {\n"
          + "    p = fract(p * vec2(127.1, 311.7));\n"
          + "    p += dot(p, p + 34.5);\n"
          + "    return fract(p.x * p.y);\n"
          + "}\n"
          + "vec2 hash22(vec2 p) {\n"
          + "    float n = sin(dot(p, vec2(41.0, 289.0)));\n"
          + "    return fract(vec2(262144.0, 32768.0) * n);\n"
          + "}\n"
          + "float vnoise(vec2 p) {\n"
          + "    vec2 i = floor(p); vec2 f = fract(p);\n"
          + "    vec2 u = f * f * (3.0 - 2.0 * f);\n"
          + "    return mix(mix(hash21(i), hash21(i + vec2(1.0, 0.0)), u.x), mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), u.x), u.y);\n"
          + "}\n"
          + "float fbm(vec2 p) {\n"
          + "    float v = 0.0; float a = 0.5;\n"
          + "    for (int i = 0; i < 4; ++i) { v += a * vnoise(p); p = p * 2.07 + vec2(13.3, 29.1); a *= 0.5; }\n"
          + "    return v;\n"
          + "}\n"
          + "float fbm3(vec2 p) {\n"
          + "    float v = 0.0; float a = 0.5;\n"
          + "    for (int i = 0; i < 3; ++i) { v += a * vnoise(p); p = p * 2.13 + vec2(7.7, 19.3); a *= 0.5; }\n"
          + "    return v;\n"
          + "}\n"
          + "// Crisp Voronoi distance to nearest cell border (edge=0 right on fracture) + cellId\n"
          + "vec2 voronoiEdge(vec2 x) {\n"
          + "    vec2 n = floor(x); vec2 f = fract(x);\n"
          + "    float md1 = 8.0; float md2 = 8.0; float cid = 0.0;\n"
          + "    for (int j = -1; j <= 1; ++j) {\n"
          + "        for (int i = -1; i <= 1; ++i) {\n"
          + "            vec2 g = vec2(float(i), float(j));\n"
          + "            vec2 o = hash22(n + g);\n"
          + "            vec2 r = g + (0.14 + 0.72 * o) - f;\n"
          + "            float d = dot(r, r);\n"
          + "            if (d < md1) { md2 = md1; md1 = d; cid = hash21(n + g); }\n"
          + "            else if (d < md2) { md2 = d; }\n"
          + "        }\n"
          + "    }\n"
          + "    return vec2(sqrt(md2) - sqrt(md1), cid);\n"
          + "}\n"
          + "// Exact Hexagonal Basalt Column Grid: returns (edgeDist 0..0.5, cellId)\n"
          + "vec2 hexGrid(vec2 p) {\n"
          + "    vec2 r = vec2(1.0, 1.7320508);\n"
          + "    vec2 h = r * 0.5;\n"
          + "    vec2 a = mod(p, r) - h;\n"
          + "    vec2 b = mod(p - h, r) - h;\n"
          + "    vec2 gv = dot(a, a) < dot(b, b) ? a : b;\n"
          + "    vec2 id = p - gv;\n"
          + "    float ed = 0.5 - max(abs(gv.x), dot(abs(gv), normalize(r)));\n"
          + "    return vec2(ed, hash21(floor(id * 2.0 + vec2(0.5))));\n"
          + "}\n"
          + "float starField(vec2 p, float t) {\n"
          + "    vec2 sid = floor(p); vec2 sf = fract(p) - vec2(0.5);\n"
          + "    float sh = hash21(sid);\n"
          + "    if (sh < 0.82) return 0.0;\n"
          + "    vec2 j = (hash22(sid + vec2(3.1, 7.7)) - vec2(0.5)) * 0.55;\n"
          + "    float tw = 0.65 + 0.35 * sin(t * 3.0 + sh * 50.0);\n"
          + "    return smoothstep(0.14, 0.015, length(sf - j)) * tw;\n"
          + "}\n"
          + "// Unified 3D Heightfield (0.0 = deep recessed crevice/abyss, 1.0 = raised stone/ice surface) for 10-step POM + Normals!\n"
          + "float sampleHeight(int th, vec2 p, float t, out float outId, out float outEdge) {\n"
          + "    outId = 0.5; outEdge = 0.5;\n"
          + "    if (th == 0) {\n"
          + "        // Submerged weathered imperial flagstones with soft carved bevels\n"
          + "        vec2 tp = p * 0.52; vec2 tf = abs(fract(tp) - vec2(0.5));\n"
          + "        float ed = 0.5 - max(tf.x, tf.y);\n"
          + "        float cid = hash21(floor(tp));\n"
          + "        outId = cid; outEdge = ed;\n"
          + "        float micro = fbm3(p * 1.45) * 0.14;\n"
          + "        return clamp(smoothstep(0.012, 0.055, ed) * (0.68 + 0.18 * cid) + micro, 0.0, 1.0);\n"
          + "    } else if (th == 1) {\n"
          + "        // Thick fractured glacial ice sheets separated by deep recessed crevasses\n"
          + "        vec2 vo = voronoiEdge(p * 0.34 + vec2(fbm3(p * 0.4) * 0.22));\n"
          + "        outId = vo.y; outEdge = vo.x;\n"
          + "        float shelf = smoothstep(0.015, 0.075, vo.x);\n"
          + "        float grain = fbm3(p * 1.6) * 0.12;\n"
          + "        return clamp(shelf * (0.76 + 0.14 * vo.y) + grain * shelf, 0.0, 1.0);\n"
          + "    } else if (th == 3) {\n"
          + "        // Real stepped 3D hexagonal basalt columns at varied elevations over deep lava pit!\n"
          + "        vec2 hx = hexGrid(p * 0.52);\n"
          + "        outId = hx.y; outEdge = hx.x;\n"
          + "        float colMask = smoothstep(0.032, 0.088, hx.x);\n"
          + "        float colH = 0.42 + 0.48 * hx.y;\n"
          + "        float rough = (fbm3(p * 2.1) - 0.5) * 0.12;\n"
          + "        return clamp(colMask * (colH + rough), 0.0, 1.0);\n"
          + "    } else if (th == 4) {\n"
          + "        // Weathered uneven storm-slate cobble slabs with recessed rainwater drainage channels\n"
          + "        vec2 tp = p * 0.46; vec2 rowOff = vec2(mod(floor(tp.y), 2.0) * 0.5, 0.0);\n"
          + "        vec2 sp = tp + rowOff; vec2 tf = abs(fract(sp) - vec2(0.5));\n"
          + "        float ed = 0.5 - max(tf.x, tf.y);\n"
          + "        float cid = hash21(floor(sp));\n"
          + "        outId = cid; outEdge = ed;\n"
          + "        float rock = fbm3(p * 1.8) * 0.18;\n"
          + "        return clamp(smoothstep(0.018, 0.072, ed) * (0.52 + 0.34 * cid) + rock, 0.0, 1.0);\n"
          + "    } else if (th == 5) {\n"
          + "        // Chiseled Carrara marble ashlar pavers with subtle recessed hairline mortar & rosette inlays\n"
          + "        vec2 tp = p * 0.44; vec2 tf = abs(fract(tp) - vec2(0.5));\n"
          + "        float ed = 0.5 - max(tf.x, tf.y);\n"
          + "        float cid = hash21(floor(tp));\n"
          + "        float rL = length(p);\n"
          + "        float inlay = smoothstep(0.06, 0.01, abs(mod(rL, 5.5) - 2.75));\n"
          + "        outId = cid; outEdge = min(ed, (1.0 - inlay) * 0.5);\n"
          + "        float bevel = smoothstep(0.006, 0.028, ed) * (1.0 - inlay * 0.24);\n"
          + "        return clamp(0.66 + 0.30 * bevel + fbm3(p * 1.2) * 0.04, 0.0, 1.0);\n"
          + "    } else if (th == 6) {\n"
          + "        // Carved raised 3D jade stone terrace rings hovering physically above the cloud sea!\n"
          + "        float rL = length(p);\n"
          + "        float ringD = abs(mod(rL, 6.2) - 3.1);\n"
          + "        float stoneMask = smoothstep(0.82, 0.58, ringD);\n"
          + "        float blockAng = fract(atan(p.y, p.x) * 4.7746);\n"
          + "        float blockSeam = smoothstep(0.02, 0.06, min(blockAng, 1.0 - blockAng));\n"
          + "        outId = hash21(vec2(floor(rL / 6.2), floor(atan(p.y, p.x) * 4.7746)));\n"
          + "        outEdge = stoneMask;\n"
          + "        return clamp(stoneMask * (0.78 + 0.14 * blockSeam + fbm3(p * 1.4) * 0.08), 0.0, 1.0);\n"
          + "    } else if (th == 7) {\n"
          + "        // Stepped tectonic Voronoi monolith flagstones with real varied stone elevations!\n"
          + "        vec2 vo = voronoiEdge(p * 0.34);\n"
          + "        outId = vo.y; outEdge = vo.x;\n"
          + "        float slab = smoothstep(0.025, 0.088, vo.x);\n"
          + "        float rockH = 0.42 + 0.48 * vo.y + (fbm3(p * 1.9) - 0.5) * 0.14;\n"
          + "        return clamp(slab * rockH, 0.0, 1.0);\n"
          + "    } else if (th == 8) {\n"
          + "        // Organic sculpted mossy cavern stone plateaus carved by deep glowing bio-chasm channels!\n"
          + "        float warp = fbm3(p * 0.36) * 0.65;\n"
          + "        vec2 vo = voronoiEdge(p * 0.36 + vec2(warp, -warp * 0.7));\n"
          + "        outId = vo.y; outEdge = vo.x;\n"
          + "        float plateau = smoothstep(0.032, 0.13, vo.x);\n"
          + "        float crag = fbm3(p * 1.55) * 0.24;\n"
          + "        return clamp(plateau * (0.64 + 0.18 * vo.y) + crag * plateau, 0.0, 1.0);\n"
          + "    } else {\n"
          + "        // 9 BLOODMOON: Raised organic wet peat & slate marsh hummocks rising out of dark flooded mirror water\n"
          + "        float rL = length(p);\n"
          + "        float mound = fbm(p * 0.32 + vec2(2.4, -1.7)) + smoothstep(8.0, 22.0, rL) * 0.22;\n"
          + "        outId = mound; outEdge = smoothstep(0.56, 0.64, mound);\n"
          + "        return clamp(smoothstep(0.52, 0.74, mound) * (0.65 + fbm3(p * 1.8) * 0.28), 0.0, 1.0);\n"
          + "    }\n"
          + "}\n"
          + "// Real 10-step Parallax Occlusion Mapping (POM) with linear height interpolation!\n"
          + "vec2 tracePOM(int th, vec2 uv, vec2 rayXZ, float depthScale, float t, out float hitH, out float hitId, out float hitEdge) {\n"
          + "    const int STEPS = 10;\n"
          + "    float dz = 1.0 / float(STEPS);\n"
          + "    vec2 dUV = rayXZ * (depthScale / float(STEPS));\n"
          + "    vec2 curUV = uv;\n"
          + "    float curZ = 1.0;\n"
          + "    float prevH = 0.0;\n"
          + "    float curH = sampleHeight(th, curUV, t, hitId, hitEdge);\n"
          + "    for (int i = 0; i < STEPS; ++i) {\n"
          + "        if (curH >= curZ) break;\n"
          + "        prevH = curH;\n"
          + "        curUV += dUV;\n"
          + "        curZ -= dz;\n"
          + "        curH = sampleHeight(th, curUV, t, hitId, hitEdge);\n"
          + "    }\n"
          + "    // Sub-step linear refinement eliminates POM layer banding completely!\n"
          + "    float afterD = curH - curZ;\n"
          + "    float beforeD = prevH - (curZ + dz);\n"
          + "    float w = clamp(afterD / max(0.0001, afterD - beforeD), 0.0, 1.0);\n"
          + "    vec2 finalUV = curUV - dUV * w;\n"
          + "    hitH = sampleHeight(th, finalUV, t, hitId, hitEdge);\n"
          + "    return finalUV;\n"
          + "}\n"
          + "vec3 calcHeightNormal(int th, vec2 p, float t, float eps, float strength) {\n"
          + "    float i0, e0;\n"
          + "    float hL = sampleHeight(th, p - vec2(eps, 0.0), t, i0, e0);\n"
          + "    float hR = sampleHeight(th, p + vec2(eps, 0.0), t, i0, e0);\n"
          + "    float hD = sampleHeight(th, p - vec2(0.0, eps), t, i0, e0);\n"
          + "    float hU = sampleHeight(th, p + vec2(0.0, eps), t, i0, e0);\n"
          + "    return normalize(vec3((hL - hR) * strength, 2.0 * eps, (hD - hU) * strength));\n"
          + "}\n"
          + "void main() {\n"
          + "    float rad = length(vLocal);\n"
          + "    float rn = rad / max(1.0, uRadius);\n"
          + "    if (rn > 1.05) discard;\n"
          + "    int th = int(floor(uRealm + 0.5));\n"
          + "    float ang = atan(vLocal.y, vLocal.x);\n"
          + "    // Realm-unique floor materialization wave front during Domain Erection (uOpen 0..1)!\n"
          + "    float wavePos = rn;\n"
          + "    if (th == 1) wavePos = rn - 0.14 * abs(cos(ang * 3.0));\n"
          + "    else if (th == 2) wavePos = (1.0 - rn) * 0.85 + 0.08;\n"
          + "    else if (th == 3) wavePos = rn + sin(ang * 5.0) * 0.09;\n"
          + "    else if (th == 4) wavePos = fract((ang + 3.14159) / 6.28318) * 0.72 + rn * 0.28;\n"
          + "    else if (th == 5) wavePos = abs(vLocal.x) / max(1.0, uRadius) * 0.72 + rn * 0.32;\n"
          + "    else if (th == 6) wavePos = rn + sin(ang * 2.0 - rad * 0.25) * 0.12;\n"
          + "    else if (th == 7) wavePos = floor(rn * 5.0) * 0.19 + abs(ang) * 0.02;\n"
          + "    else if (th == 8) wavePos = rn - 0.18 * cos(ang * 5.0);\n"
          + "    else if (th == 9) wavePos = (vLocal.y / max(1.0, uRadius)) * 0.5 + 0.5;\n"
          + "    float front = uOpen * 1.18;\n"
          + "    if (uOpen < 0.995 && wavePos > front + 0.06) discard;\n"
          + "    float frontGlow = (uOpen < 0.995) ? smoothstep(0.11, 0.0, abs(wavePos - front)) * (1.0 - smoothstep(0.92, 1.0, uOpen)) : 0.0;\n"
          + "    float openAlpha = (uOpen < 0.995) ? smoothstep(front + 0.05, front - 0.04, wavePos) : 1.0;\n"
          + "    // True world-space camera ray, distance AA, & directional PBR key light matching MONUMENT_FRAG!\n"
          + "    vec3 toCam = uCamPos - vWorldPos;\n"
          + "    float camDist = length(toCam);\n"
          + "    vec3 W = toCam / max(0.001, camDist);\n"
          + "    vec2 rayXZ = -W.xz / max(0.30, abs(W.y) + 0.12);\n"
          + "    float aa = clamp(1.0 / (1.0 + camDist * 0.045), 0.22, 1.0);\n"
          + "    vec3 L = normalize(vec3(0.25, 0.68, -0.69));\n"
          + "    vec3 Hvec = normalize(L + W);\n"
          + "    float fresBase = pow(clamp(1.0 - max(0.0, W.y), 0.0, 1.0), 4.0);\n"
          + "    vec3 col = uFog;\n"
          + "    float a = 0.97;\n"
          + "    if (th == 0) {\n"
          + "        // 0 SHRINE: Realistic dark crimson mirror water with 3D wave normals refracting onto POM submerged temple flagstones!\n"
          + "        float w1 = fbm(vLocal * 0.72 + vec2(uTime * 0.24, -uTime * 0.18));\n"
          + "        float w2 = fbm(vLocal * 1.65 - vec2(uTime * 0.18, uTime * 0.28));\n"
          + "        float rip = sin(rad * 1.8 - uTime * 2.2 + w1 * 2.5) * 0.035;\n"
          + "        vec3 Nw = normalize(vec3((w1 - 0.5) * 0.16 + (w2 - 0.5) * 0.09 + cos(ang) * rip, 1.0, (w2 - 0.5) * 0.16 - (w1 - 0.5) * 0.09 + sin(ang) * rip));\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(0, vLocal + Nw.xz * 0.35, rayXZ, 0.24, uTime, hH, hId, hEd);\n"
          + "        vec3 Ns = calcHeightNormal(0, pUV, uTime, 0.04, 0.42 * aa);\n"
          + "        float diffS = clamp(dot(Ns, L), 0.0, 1.0);\n"
          + "        float grain = fbm(pUV * 2.6);\n"
          + "        vec3 stone = mix(vec3(0.045, 0.014, 0.020), vec3(0.14, 0.032, 0.044), hId * 0.55 + grain * 0.45) * (0.45 + 0.85 * diffS) * smoothstep(0.05, 0.65, hH);\n"
          + "        // Physical Fresnel sky/eclipse mirror reflection on water surface!\n"
          + "        float fresW = 0.06 + 0.94 * pow(clamp(1.0 - max(0.0, dot(Nw, W)), 0.0, 1.0), 4.5);\n"
          + "        float specW = pow(max(0.0001, dot(Nw, Hvec)), 96.0) * 1.35 + pow(max(0.0001, dot(Nw, Hvec)), 18.0) * 0.24;\n"
          + "        vec3 skyRefl = mix(vec3(0.18, 0.024, 0.036), vec3(0.62, 0.10, 0.12), smoothstep(0.25, 0.85, w1) * (0.45 + 0.55 * fresW));\n"
          + "        col = mix(stone, skyRefl, clamp(fresW * 0.82 + 0.16, 0.0, 0.92)) + vec3(1.0, 0.44, 0.38) * specW;\n"
          + "    } else if (th == 1) {\n"
          + "        // 1 FROZEN: Thick 3D Raymarched Translucent Black-Glacier Ice with Deep Refracted Crevasses & Aurora Specular!\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(1, vLocal, rayXZ, 0.44, uTime, hH, hId, hEd);\n"
          + "        vec3 N = calcHeightNormal(1, pUV, uTime, 0.045, 0.65 * aa);\n"
          + "        float scratch = fbm(vLocal * 3.4 + vec2(vLocal.y * 0.8, 0.0));\n"
          + "        vec3 Ntop = normalize(vec3((scratch - 0.5) * 0.10, 1.0, (fbm3(vLocal * 2.8) - 0.5) * 0.10));\n"
          + "        vec3 Nuse = mix(N, Ntop, smoothstep(0.68, 0.88, hH));\n"
          + "        float diff = clamp(dot(Nuse, L) * 0.6 + 0.4, 0.0, 1.0);\n"
          + "        float spec = pow(max(0.0001, dot(Nuse, Hvec)), 84.0) * 0.95 + pow(max(0.0001, dot(Nuse, Hvec)), 16.0) * 0.22;\n"
          + "        float fresI = 0.08 + 0.92 * pow(clamp(1.0 - max(0.0, dot(Nuse, W)), 0.0, 1.0), 4.0);\n"
          + "        // Deep subsurface parallax ice cracks receding below the polished glacier surface!\n"
          + "        float dIce = fbm(vLocal * 0.42 + rayXZ * 0.85);\n"
          + "        float subFrost = smoothstep(0.55, 0.85, fbm((vLocal + rayXZ * 0.55) * 1.15));\n"
          + "        vec3 iceBody = mix(vec3(0.025, 0.065, 0.145), vec3(0.11, 0.28, 0.46), hId * 0.4 + dIce * 0.6) * diff;\n"
          + "        // Hairline frost crystal catching light ONLY on steep 3D fissure bevel edges!\n"
          + "        float bevelLip = smoothstep(0.09, 0.02, hEd) * smoothstep(0.25, 0.72, hH) * aa;\n"
          + "        vec3 deepWall = mix(vec3(0.02, 0.09, 0.20), vec3(0.18, 0.52, 0.76), smoothstep(0.0, 0.6, hH));\n"
          + "        vec3 aurRefl = mix(vec3(0.12, 0.52, 0.76), vec3(0.38, 0.48, 0.88), smoothstep(0.25, 0.80, dIce));\n"
          + "        col = mix(deepWall, iceBody, smoothstep(0.20, 0.72, hH)) + vec3(0.20, 0.58, 0.82) * subFrost * 0.22;\n"
          + "        col = mix(col, aurRefl, clamp(fresI * 0.68, 0.0, 0.82));\n"
          + "        col += vec3(0.76, 0.94, 1.0) * (bevelLip * 0.48 + spec);\n"
          + "    } else if (th == 2) {\n"
          + "        // 2 VOID: Glossy Wet-Black Obsidian Crystal Floor over a 5-Layer Raymarched Volumetric 3D Galaxy Abyss!\n"
          + "        vec3 space = vec3(0.008, 0.011, 0.036);\n"
          + "        for (int ly = 1; ly <= 5; ++ly) {\n"
          + "            float d = float(ly) * 0.88;\n"
          + "            vec2 lp = vLocal + rayXZ * d;\n"
          + "            float neb = fbm3(lp * (0.14 + float(ly) * 0.035) + vec2(uTime * 0.03 * float(ly), -uTime * 0.02));\n"
          + "            vec3 nCol = mix(vec3(0.08, 0.22, 0.58), vec3(0.42, 0.18, 0.66), float(ly) * 0.22);\n"
          + "            space += nCol * smoothstep(0.42, 0.86, neb) * (0.28 / (0.6 + float(ly) * 0.35));\n"
          + "            space += vec3(0.90, 0.96, 1.0) * starField(lp * (0.65 + float(ly) * 0.28) + vec2(float(ly) * 4.1, float(ly) * 2.7), uTime + float(ly)) * (0.72 / (0.7 + float(ly) * 0.22));\n"
          + "        }\n"
          + "        // Subtle physical hairline etched brass astrolabe arcs embedded in the dark glass floor\n"
          + "        float gRing = smoothstep(0.032, 0.006, abs(mod(rad, 6.0) - 3.0)) * aa;\n"
          + "        float gSpoke = smoothstep(0.012, 0.002, abs(sin(ang * 6.0))) * smoothstep(0.92, 0.15, rn) * aa;\n"
          + "        float glassGrain = fbm3(vLocal * 2.4);\n"
          + "        vec3 Ng = normalize(vec3((glassGrain - 0.5) * 0.05, 1.0, (fbm3(vLocal * 2.4 + vec2(3.1)) - 0.5) * 0.05));\n"
          + "        float specG = pow(max(0.0001, dot(Ng, Hvec)), 96.0) * 0.55;\n"
          + "        col = space + vec3(0.86, 0.72, 0.42) * max(gRing * 0.48, gSpoke * 0.26);\n"
          + "        col = mix(col, vec3(0.16, 0.34, 0.64), fresBase * 0.42) + vec3(0.80, 0.92, 1.0) * specG;\n"
          + "    } else if (th == 3) {\n"
          + "        // 3 CALDERA: Real 10-Step Raymarched 3D Stepped Hexagonal Basalt Columns over Deep Shadowed Magma Chasms!\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(3, vLocal, rayXZ, 0.62, uTime, hH, hId, hEd);\n"
          + "        vec3 N = calcHeightNormal(3, pUV, uTime, 0.035, 1.15 * aa);\n"
          + "        float diff = clamp(dot(N, L), 0.0, 1.0);\n"
          + "        float spec = pow(max(0.0001, dot(N, Hvec)), 28.0) * 0.32;\n"
          + "        float rockGrain = fbm(pUV * 3.2);\n"
          + "        float topMask = smoothstep(0.32, 0.44, hH) * smoothstep(0.04, 0.11, hEd);\n"
          + "        float wallMask = smoothstep(0.08, 0.36, hH) * (1.0 - topMask);\n"
          + "        // Volcanic basalt tops + vertical shadowed 3D pillar sidewalls illuminated from below by molten magma!\n"
          + "        vec3 basaltCol = mix(vec3(0.045, 0.038, 0.042), vec3(0.16, 0.125, 0.115), hId * 0.45 + rockGrain * 0.55);\n"
          + "        float ao = smoothstep(0.05, 0.68, hH);\n"
          + "        vec3 litStone = basaltCol * (vec3(0.24, 0.14, 0.10) + vec3(1.0, 0.78, 0.52) * (diff * 0.92 + 0.10)) * (0.45 + 0.55 * ao) + vec3(1.0, 0.76, 0.48) * spec * topMask;\n"
          + "        float pulse = 0.78 + 0.22 * sin(uTime * 2.4 + hId * 12.0 + rad * 0.35);\n"
          + "        // Magma bounce light climbing realistically up the lower vertical basalt column walls!\n"
          + "        float underGlow = exp(-max(0.0, hH - 0.08) * 5.2) * (0.55 + 0.45 * wallMask) * pulse;\n"
          + "        litStone += vec3(1.0, 0.32, 0.04) * underGlow * 0.72;\n"
          + "        // Glowing lava sits DEEP DOWN in the bottom of the crevices (hH < 0.14), naturally occluded at grazing angles!\n"
          + "        float lavaMask = smoothstep(0.16, 0.04, hH);\n"
          + "        float lavaFlow = fbm(pUV * 1.8 + vec2(uTime * 0.18, -uTime * 0.14));\n"
          + "        vec3 lavaCol = mix(vec3(0.95, 0.22, 0.02), vec3(1.0, 0.90, 0.45), smoothstep(0.35, 0.85, lavaFlow) * pulse);\n"
          + "        col = mix(litStone, lavaCol, lavaMask);\n"
          + "    } else if (th == 4) {\n"
          + "        // 4 THUNDER: 3D Raymarched Wet Chiseled Storm-Basalt Cobbles with Glossy Rainwater Puddles & 3D Rain Ripples!\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(4, vLocal, rayXZ, 0.32, uTime, hH, hId, hEd);\n"
          + "        vec3 Ns = calcHeightNormal(4, pUV, uTime, 0.04, 0.85 * aa);\n"
          + "        float rockG = fbm(pUV * 3.0);\n"
          + "        float puddle = smoothstep(0.56, 0.42, hH);\n"
          + "        // Real 3D normal-mapped expanding raindrop ripples inside wet puddles (NOT painted blue dots!)\n"
          + "        vec2 rp = vLocal * 0.65; vec2 rid = floor(rp); vec2 rf = fract(rp) - vec2(0.5);\n"
          + "        float rSeed = hash21(rid + vec2(4.1, 9.2));\n"
          + "        float rt = fract(uTime * 0.82 + hash21(rid));\n"
          + "        float rd = length(rf); float rRing = (rSeed > 0.66) ? sin((rd - rt * 0.42) * 38.0) * exp(-abs(rd - rt * 0.42) * 16.0) * (1.0 - rt) : 0.0;\n"
          + "        vec2 rGrad = (rd > 0.001) ? (rf / rd) * rRing * 0.22 : vec2(0.0);\n"
          + "        vec3 Nw = normalize(vec3(rGrad.x, 1.0, rGrad.y));\n"
          + "        vec3 N = normalize(mix(Ns, Nw, puddle));\n"
          + "        float diff = clamp(dot(N, L), 0.0, 1.0);\n"
          + "        float spec = pow(max(0.0001, dot(N, Hvec)), mix(32.0, 110.0, puddle)) * mix(0.45, 1.25, puddle);\n"
          + "        float fresT = 0.06 + 0.94 * pow(clamp(1.0 - max(0.0, dot(N, W)), 0.0, 1.0), 4.2);\n"
          + "        vec3 slate = mix(vec3(0.04, 0.055, 0.11), vec3(0.13, 0.17, 0.27), hId * 0.45 + rockG * 0.55) * (0.35 + 0.85 * diff) * smoothstep(0.05, 0.72, hH);\n"
          + "        vec3 stormSky = mix(vec3(0.06, 0.10, 0.24), vec3(0.32, 0.56, 0.86), fresT);\n"
          + "        col = mix(slate, stormSky, clamp(fresT * mix(0.45, 0.90, puddle) + puddle * 0.22, 0.0, 0.90));\n"
          + "        float surge = pow(sin(rad * 0.95 - uTime * 4.2 + hId * 6.28) * 0.5 + 0.5, 5.0);\n"
          + "        col += vec3(0.55, 0.90, 1.0) * (spec + smoothstep(0.24, 0.05, hH) * surge * 0.45 * aa);\n"
          + "    } else if (th == 5) {\n"
          + "        // 5 CATHEDRAL: 3D Chiseled Polished White Carrara Marble Slabs with Sunlit Bevels & Recessed Brushed-Gold Hairlines!\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(5, vLocal, rayXZ, 0.18, uTime, hH, hId, hEd);\n"
          + "        vec3 N = calcHeightNormal(5, pUV, uTime, 0.035, 0.58 * aa);\n"
          + "        float diff = clamp(dot(N, L) * 0.65 + 0.35, 0.0, 1.0);\n"
          + "        float spec = pow(max(0.0001, dot(N, Hvec)), 76.0) * 0.72;\n"
          + "        float fresM = 0.05 + 0.95 * pow(clamp(1.0 - max(0.0, dot(N, W)), 0.0, 1.0), 4.5);\n"
          + "        float vn1 = fbm(pUV * 0.48 + vec2(hId * 3.1));\n"
          + "        float vein = pow(max(0.0001, 1.0 - abs(fbm(pUV * 0.58 + vec2(vn1 * 2.4)) * 2.0 - 1.0)), 5.2);\n"
          + "        vec3 marble = mix(vec3(0.68, 0.67, 0.64), vec3(0.90, 0.88, 0.84), vn1 * 0.7 + hId * 0.3) - vec3(0.24, 0.23, 0.22) * vein * 0.55;\n"
          + "        float isGold = smoothstep(0.024, 0.006, hEd) * aa;\n"
          + "        vec3 gold = mix(vec3(0.76, 0.56, 0.18), vec3(1.0, 0.90, 0.52), clamp(diff * 0.7 + spec, 0.0, 1.0));\n"
          + "        vec3 base = mix(marble * diff * (0.78 + 0.25 * smoothstep(0.45, 0.92, hH)), gold, isGold * 0.85);\n"
          + "        col = mix(base, vec3(0.96, 0.90, 0.78), fresM * 0.42) + vec3(1.0, 0.95, 0.84) * spec;\n"
          + "    } else if (th == 6) {\n"
          + "        // 6 GALE: Real 3D Raymarched Carved Celadon-Limestone Terrace Rings over a 6-Layer Sunlit Morning Cloud Sea!\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(6, vLocal, rayXZ, 0.36, uTime, hH, hId, hEd);\n"
          + "        vec3 cloudCol = vec3(0.18, 0.26, 0.30);\n"
          + "        float cAcc = 0.0;\n"
          + "        for (int ly = 0; ly < 6; ++ly) {\n"
          + "            float d = 0.9 + float(ly) * 0.65;\n"
          + "            vec2 cp = vLocal + rayXZ * d + vec2(uTime * (0.38 - float(ly) * 0.03), -uTime * 0.20);\n"
          + "            float dens = smoothstep(0.36, 0.82, fbm3(cp * (0.14 + float(ly) * 0.025)));\n"
          + "            float sunLit = smoothstep(0.32, 0.78, fbm3((cp + L.xz * 0.75) * (0.14 + float(ly) * 0.025)));\n"
          + "            vec3 puff = mix(vec3(0.24, 0.34, 0.39), vec3(0.88, 0.90, 0.87), clamp(1.0 - sunLit * 0.45 + (1.0 - float(ly) / 6.0) * 0.55, 0.0, 1.0));\n"
          + "            float w = dens * (1.0 - cAcc) * 0.48;\n"
          + "            cloudCol = mix(cloudCol, puff, w);\n"
          + "            cAcc += w;\n"
          + "        }\n"
          + "        float jadeMask = smoothstep(0.28, 0.55, hH);\n"
          + "        if (jadeMask > 0.01) {\n"
          + "            vec3 Nj = calcHeightNormal(6, pUV, uTime, 0.04, 0.82 * aa);\n"
          + "            float diffJ = clamp(dot(Nj, L) * 0.65 + 0.35, 0.0, 1.0);\n"
          + "            float specJ = pow(max(0.0001, dot(Nj, Hvec)), 52.0) * 0.42;\n"
          + "            float jGrain = fbm(pUV * 2.4);\n"
          + "            vec3 jadeStone = mix(vec3(0.22, 0.34, 0.32), vec3(0.46, 0.56, 0.50), hId * 0.35 + jGrain * 0.65) * diffJ + vec3(0.88, 0.92, 0.88) * specJ;\n"
          + "            col = mix(cloudCol, jadeStone, jadeMask);\n"
          + "        } else {\n"
          + "            col = cloudCol;\n"
          + "        }\n"
          + "        a = 0.95;\n"
          + "    } else if (th == 7) {\n"
          + "        // 7 BASTION: Real 10-Step Raymarched 3D Stepped Tectonic Runestone Monolith Slabs + Deep Amber Fault Chasms!\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(7, vLocal, rayXZ, 0.56, uTime, hH, hId, hEd);\n"
          + "        vec3 N = calcHeightNormal(7, pUV, uTime, 0.04, 1.05 * aa);\n"
          + "        float diff = clamp(dot(N, L), 0.0, 1.0);\n"
          + "        float spec = pow(max(0.0001, dot(N, Hvec)), 24.0) * 0.24;\n"
          + "        float grain = fbm(pUV * 3.1);\n"
          + "        vec3 rock = mix(vec3(0.11, 0.088, 0.072), vec3(0.30, 0.23, 0.17), hId * 0.45 + grain * 0.55);\n"
          + "        float ao = smoothstep(0.05, 0.68, hH);\n"
          + "        vec3 litRock = rock * (vec3(0.28, 0.18, 0.11) + vec3(1.0, 0.86, 0.62) * (diff * 0.92 + 0.10)) * (0.42 + 0.58 * ao) + vec3(1.0, 0.84, 0.54) * spec;\n"
          + "        float pulse = 0.78 + 0.22 * sin(uTime * 2.0 - rad * 0.4 + hId * 8.0);\n"
          + "        // Subtle warm tectonic amber glow ONLY deep down inside the recessed stone fault crevices!\n"
          + "        float deepFault = smoothstep(0.18, 0.03, hH);\n"
          + "        litRock += vec3(0.95, 0.56, 0.14) * exp(-max(0.0, hH - 0.06) * 5.8) * 0.42 * pulse;\n"
          + "        col = mix(litRock, vec3(1.0, 0.78, 0.30) * pulse, deepFault);\n"
          + "    } else if (th == 8) {\n"
          + "        // 8 VENOM: 3D Raymarched Wet Mossy Cavern Basalt Plateaus + Subtle Deep Bioluminescent Sage Pools!\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(8, vLocal, rayXZ, 0.48, uTime, hH, hId, hEd);\n"
          + "        vec3 N = calcHeightNormal(8, pUV, uTime, 0.045, 0.95 * aa);\n"
          + "        float diff = clamp(dot(N, L), 0.0, 1.0);\n"
          + "        float spec = pow(max(0.0001, dot(N, Hvec)), 48.0) * 0.38;\n"
          + "        float mossG = fbm(pUV * 2.6);\n"
          + "        vec3 rock = mix(vec3(0.055, 0.062, 0.072), vec3(0.11, 0.135, 0.10), smoothstep(0.35, 0.78, mossG));\n"
          + "        float ao = smoothstep(0.08, 0.70, hH);\n"
          + "        vec3 litStone = rock * (vec3(0.14, 0.17, 0.18) + vec3(0.76, 0.84, 0.78) * (diff * 0.85 + 0.12)) * (0.45 + 0.55 * ao) + vec3(0.62, 0.82, 0.70) * spec;\n"
          + "        float pulse = 0.78 + 0.22 * sin(uTime * 2.0 - rad * 0.35 + hId * 8.0);\n"
          + "        float chasm = smoothstep(0.22, 0.05, hH);\n"
          + "        litStone += vec3(0.24, 0.62, 0.36) * exp(-max(0.0, hH - 0.10) * 5.2) * 0.38 * pulse;\n"
          + "        vec3 poolCol = mix(vec3(0.05, 0.18, 0.12), vec3(0.38, 0.76, 0.42), smoothstep(0.25, 0.85, fbm(pUV * 1.4 + vec2(uTime * 0.12))) * pulse);\n"
          + "        col = mix(litStone, poolCol, chasm);\n"
          + "    } else {\n"
          + "        // 9 BLOODMOON: Realistic Dark Rippling Mirror Marsh with 3D Wave Normals, Raised Wet Peat Hummocks & Lunar Glitter!\n"
          + "        float hH, hId, hEd;\n"
          + "        vec2 pUV = tracePOM(9, vLocal, rayXZ, 0.28, uTime, hH, hId, hEd);\n"
          + "        float isLand = smoothstep(0.28, 0.52, hH);\n"
          + "        float w1 = fbm(vLocal * 1.15 + vec2(uTime * 0.16, -uTime * 0.28));\n"
          + "        float w2 = fbm(vLocal * 2.65 - vec2(uTime * 0.22, uTime * 0.19));\n"
          + "        vec3 Nw = normalize(vec3((w1 - 0.5) * 0.22 + (w2 - 0.5) * 0.12, 1.0, (w2 - 0.5) * 0.22 - (w1 - 0.5) * 0.12));\n"
          + "        vec3 Nl = calcHeightNormal(9, pUV, uTime, 0.05, 0.78 * aa);\n"
          + "        vec3 N = normalize(mix(Nw, Nl, isLand));\n"
          + "        float fresM = 0.06 + 0.94 * pow(clamp(1.0 - max(0.0, dot(N, W)), 0.0, 1.0), 4.2);\n"
          + "        // Real physically-based Blood Moon specular glitter path dancing across the water ripples!\n"
          + "        vec3 moonL = normalize(vec3(0.0, 0.34, -0.94));\n"
          + "        vec3 Hm = normalize(moonL + W);\n"
          + "        float moonGlint = pow(max(0.0001, dot(Nw, Hm)), 140.0) * 1.85 + pow(max(0.0001, dot(Nw, Hm)), 22.0) * 0.38;\n"
          + "        vec3 waterCol = mix(vec3(0.018, 0.008, 0.018), vec3(0.20, 0.042, 0.072), fresM * 0.85);\n"
          + "        waterCol += mix(vec3(0.92, 0.18, 0.28), vec3(1.0, 0.84, 0.86), clamp(moonGlint * 0.65, 0.0, 1.0)) * moonGlint * (1.0 - isLand);\n"
          + "        float mudG = fbm(pUV * 3.4);\n"
          + "        float diffL = clamp(dot(Nl, moonL) * 0.6 + 0.4, 0.0, 1.0);\n"
          + "        vec3 landCol = mix(vec3(0.045, 0.022, 0.028), vec3(0.14, 0.062, 0.074), mudG) * diffL + vec3(0.65, 0.18, 0.26) * pow(max(0.0001, dot(Nl, Hm)), 32.0) * 0.25;\n"
          + "        col = mix(waterCol, landCol, isLand);\n"
          + "    }\n"
          + "    // Blazing leading-edge materialization front during Domain Erection!\n"
          + "    col += mix(uAccent, vec3(1.0, 0.97, 0.92), 0.55) * frontGlow * 1.25;\n"
          + "    // ACES Filmic Tone Mapping for natural cinema highlight rolloff (zero neon clipping!)\n"
          + "    col = clamp((col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14), 0.0, 1.0);\n"
          + "    vec3 fogTone = clamp((uFog * (2.51 * uFog + 0.03)) / (uFog * (2.43 * uFog + 0.59) + 0.14), 0.0, 1.0);\n"
          + "    // Seamless outer horizon fog feather matching linear scene fog\n"
          + "    float edgeFade = 1.0 - smoothstep(0.72, 1.01, rn);\n"
          + "    col = mix(fogTone, col, edgeFade);\n"
          + "    gl_FragColor = vec4(clamp(col, 0.0, 1.0), a * openAlpha * smoothstep(1.04, 0.78, rn));\n"
          + "}\n";

    public static final String SKY_VERT =
            "#version 120\n"
          + "varying vec3 vDir;\n"
          + "void main() {\n"
          + "    vDir = gl_Vertex.xyz;\n"
          + "    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n"
          + "}\n";

    public static final String SKY_FRAG =
            "#version 120\n"
          + "uniform float uTime;\n"
          + "uniform float uTheme;\n"
          + "uniform float uOpen;\n"
          + "uniform vec3 uFog;\n"
          + "uniform vec3 uCore;\n"
          + "uniform vec3 uMain;\n"
          + "varying vec3 vDir;\n"
          + "float sq(float x) { return x * x; }\n"
          + "float hash21(vec2 p) {\n"
          + "    p = fract(p * vec2(123.34, 456.21));\n"
          + "    p += dot(p, p + 45.32);\n"
          + "    return fract(p.x * p.y);\n"
          + "}\n"
          + "float vnoise(vec2 p) {\n"
          + "    vec2 i = floor(p); vec2 f = fract(p);\n"
          + "    vec2 u = f * f * (3.0 - 2.0 * f);\n"
          + "    return mix(mix(hash21(i), hash21(i + vec2(1.0, 0.0)), u.x), mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), u.x), u.y);\n"
          + "}\n"
          + "float fbm(vec2 p) {\n"
          + "    float v = 0.0; float a = 0.5;\n"
          + "    for (int i = 0; i < 4; ++i) { v += a * vnoise(p); p = p * 2.03 + vec2(17.1, 31.7); a *= 0.5; }\n"
          + "    return v;\n"
          + "}\n"
          + "float pinpointStar(vec2 uv, float thresh, float t) {\n"
          + "    vec2 sid = floor(uv); vec2 sf = fract(uv) - vec2(0.5);\n"
          + "    float sh = hash21(sid); if (sh < thresh) return 0.0;\n"
          + "    vec2 j = (vec2(hash21(sid + vec2(1.7, 3.1)), hash21(sid + vec2(5.3, 2.9))) - vec2(0.5)) * 0.55;\n"
          + "    return smoothstep(0.18, 0.02, length(sf - j)) * (0.65 + 0.35 * sin(t * 3.0 + sh * 45.0));\n"
          + "}\n"
          + "void main() {\n"
          + "    vec3 d = normalize(vDir);\n"
          + "    float az = atan(d.z, d.x); float el = d.y;\n"
          + "    vec2 skyUv = vec2(az * 0.95, el * 2.6);\n"
          + "    vec3 col = uFog;\n"
          + "    vec3 sunDir = normalize(vec3(0.0, 0.32, -0.947));\n"
          + "    vec3 sRight = normalize(cross(sunDir, vec3(0.0, 1.0, 0.0)));\n"
          + "    vec3 sUp = normalize(cross(sRight, sunDir));\n"
          + "    float sDot = dot(d, sunDir);\n"
          + "    vec2 sLocal = vec2(dot(d, sRight), dot(d, sUp));\n"
          + "    float sDist = length(sLocal);\n"
          + "    int th = int(floor(uTheme + 0.5));\n"
          + "    if (th == 0) {\n"
          + "        // 0 SHRINE: Ash-Slate Overcast Dusk + Restrained Crimson Cloud Veins & Sharp Blood Eclipse!\n"
          + "        float n1 = fbm(skyUv * 1.9 + vec2(uTime * 0.06, -uTime * 0.03));\n"
          + "        float n2 = fbm(skyUv * 3.8 + vec2(n1 * 1.6 - uTime * 0.08, n1 * 0.9));\n"
          + "        col = mix(vec3(0.085, 0.068, 0.078), vec3(0.32, 0.082, 0.095), smoothstep(0.28, 0.84, n2) * smoothstep(-0.08, 0.55, el));\n"
          + "        float veins = pow(max(0.0001, 1.0 - abs(n2 * 2.0 - 1.0)), 5.2);\n"
          + "        col += vec3(0.86, 0.26, 0.22) * veins * 0.34 * smoothstep(0.0, 0.45, el);\n"
          + "        if (sDot > 0.0) {\n"
          + "            float coreR = 0.135;\n"
          + "            float ring = exp(-sq((sDist - coreR) / 0.0085));\n"
          + "            float corona = exp(-max(0.0, sDist - coreR) * 14.0) * (0.78 + 0.22 * sin(atan(sLocal.y, sLocal.x) * 9.0 + uTime * 2.0));\n"
          + "            float hole = 1.0 - smoothstep(coreR - 0.003, coreR + 0.002, sDist);\n"
          + "            col = mix(col, vec3(0.012, 0.008, 0.010), hole);\n"
          + "            col += vec3(0.92, 0.22, 0.20) * corona * 0.78 * (1.0 - hole) + vec3(1.0, 0.86, 0.78) * ring * 1.05;\n"
          + "        }\n"
          + "    } else if (th == 1) {\n"
          + "        // 1 FROZEN: Cold Pewter-Slate Polar Night + Subtle Muted Boreal Aurora & Pale Silver Eclipse!\n"
          + "        col = mix(vec3(0.085, 0.115, 0.165), vec3(0.025, 0.038, 0.072), smoothstep(0.0, 0.78, el));\n"
          + "        float w1 = sin(az * 3.0 + uTime * 0.40) * 0.14 + sin(az * 7.0 - uTime * 0.26) * 0.05;\n"
          + "        float r1 = exp(-sq((el - (0.34 + w1)) / 0.15));\n"
          + "        float r2 = exp(-sq((el - (0.48 - w1 * 0.8)) / 0.12));\n"
          + "        float cur = fbm(vec2(az * 5.2 + uTime * 0.12, el * 2.4));\n"
          + "        col += mix(vec3(0.24, 0.62, 0.68), vec3(0.36, 0.42, 0.68), smoothstep(0.22, 0.56, el)) * (r1 + r2 * 0.55) * smoothstep(0.32, 0.80, cur) * 0.68;\n"
          + "        col += vec3(0.84, 0.90, 0.96) * pinpointStar(vec2(az * 42.0, el * 68.0), 0.94, uTime) * smoothstep(0.06, 0.36, el);\n"
          + "        if (sDot > 0.0) {\n"
          + "            float coreR = 0.115;\n"
          + "            float ring = exp(-sq((sDist - coreR) / 0.008));\n"
          + "            float corona = exp(-max(0.0, sDist - coreR) * 15.0);\n"
          + "            float hole = 1.0 - smoothstep(coreR - 0.003, coreR + 0.002, sDist);\n"
          + "            col = mix(col, vec3(0.015, 0.024, 0.042), hole);\n"
          + "            col += vec3(0.55, 0.78, 0.90) * corona * 0.68 * (1.0 - hole) + vec3(0.94, 0.97, 1.0) * ring * 1.02;\n"
          + "        }\n"
          + "    } else if (th == 2) {\n"
          + "        // 2 VOID: Deep Ink-Charcoal Cosmos + Restrained Dusty-Indigo Nebula & Silver-Gold Gargantua!\n"
          + "        float neb = fbm(skyUv * 2.3 + vec2(uTime * 0.04, -uTime * 0.02));\n"
          + "        col = mix(vec3(0.015, 0.018, 0.042), vec3(0.11, 0.15, 0.28), smoothstep(0.34, 0.86, neb) * smoothstep(0.0, 0.75, el));\n"
          + "        col += vec3(0.45, 0.62, 0.82) * exp(-sq((el - 0.11) / 0.042)) * 0.65 + vec3(0.95, 0.96, 1.0) * exp(-sq((el - 0.11) / 0.009)) * 0.78;\n"
          + "        float bId = floor(el * 28.0); float bFr = fract(el * 28.0);\n"
          + "        float spd = 0.65 + hash21(vec2(bId, 3.1)) * 1.45;\n"
          + "        float ph = fract(az * 0.50 + uTime * spd * 0.14 + hash21(vec2(bId, 7.7)));\n"
          + "        float strk = smoothstep(0.68, 0.97, ph) * exp(-sq((bFr - 0.5) / 0.11)) * smoothstep(0.12, 0.26, el) * smoothstep(0.94, 0.55, el);\n"
          + "        col += mix(vec3(0.62, 0.76, 0.92), vec3(0.86, 0.76, 0.58), hash21(vec2(bId, 9.2))) * strk * 0.58;\n"
          + "        col += vec3(0.90, 0.94, 0.98) * pinpointStar(vec2(az * 46.0, el * 74.0), 0.93, uTime) * smoothstep(0.08, 0.35, el);\n"
          + "        if (sDot > 0.0) {\n"
          + "            float coreR = 0.15;\n"
          + "            vec2 rot = vec2(sLocal.x * 0.94 - sLocal.y * 0.34, sLocal.x * 0.34 + sLocal.y * 0.94);\n"
          + "            float diskD = length(vec2(rot.x, rot.y * 4.9));\n"
          + "            float rings = 0.55 + 0.45 * sin(diskD * 92.0 - uTime * 2.0);\n"
          + "            float disk = exp(-sq((diskD - coreR * 1.92) / 0.072)) * smoothstep(coreR * 1.02, coreR * 1.25, diskD) * rings;\n"
          + "            float lens = exp(-sq((sDist - coreR) / 0.0085)) + exp(-max(0.0, sDist - coreR) * 18.0) * 0.42;\n"
          + "            float hole = 1.0 - smoothstep(coreR - 0.003, coreR + 0.002, sDist);\n"
          + "            float frontDisk = smoothstep(-0.012, 0.018, -rot.y);\n"
          + "            col = mix(col, vec3(0.005, 0.006, 0.012), hole);\n"
          + "            vec3 dkCol = mix(vec3(0.96, 0.94, 0.88), vec3(0.56, 0.68, 0.88), smoothstep(coreR * 1.25, coreR * 2.6, diskD));\n"
          + "            col += vec3(0.76, 0.86, 0.96) * lens * 0.95 * (1.0 - hole * 0.85) + dkCol * disk * (1.0 - hole * (1.0 - frontDisk)) * 0.96;\n"
          + "        }\n"
          + "    } else if (th == 3) {\n"
          + "        // 3 CALDERA: Dark Souls Smoky Volcanic Ash-Charcoal Sky + Distant Ember Glow (NO radioactive orange wash!)\n"
          + "        float n1 = fbm(skyUv * 2.1 + vec2(uTime * 0.05, -uTime * 0.08));\n"
          + "        float n2 = fbm(skyUv * 4.2 + vec2(-uTime * 0.07, n1 * 1.5));\n"
          + "        vec3 ashTop = vec3(0.075, 0.062, 0.062);\n"
          + "        vec3 ashLow = vec3(0.28, 0.125, 0.068);\n"
          + "        col = mix(ashLow, ashTop, smoothstep(0.04, 0.62, el));\n"
          + "        col = mix(col, vec3(0.46, 0.18, 0.07), smoothstep(0.40, 0.86, n2) * (1.0 - smoothstep(0.08, 0.68, el)) * 0.65);\n"
          + "        if (sDot > 0.0) {\n"
          + "            float corona = exp(-max(0.0, sDist - 0.10) * 11.5);\n"
          + "            col += vec3(0.92, 0.44, 0.14) * corona * 0.75 + vec3(1.0, 0.88, 0.70) * exp(-sq(sDist / 0.085)) * 0.88;\n"
          + "        }\n"
          + "    } else if (th == 4) {\n"
          + "        // 4 THUNDER: Heavy Gunmetal-Slate Rainstorm Supercell + Silver-Blue Sheet Lightning!\n"
          + "        float sw = fbm(vec2(az * 2.2 + el * 4.5 + uTime * 0.30, el * 3.6 - uTime * 0.15));\n"
          + "        col = mix(vec3(0.055, 0.068, 0.098), vec3(0.18, 0.22, 0.30), smoothstep(0.28, 0.82, sw));\n"
          + "        float flash = pow(max(0.0, sin(uTime * 4.4 + az * 2.0) * sin(el * 5.0 - uTime * 1.6)), 10.0) * smoothstep(0.45, 0.80, sw);\n"
          + "        col += vec3(0.74, 0.88, 1.0) * flash * 0.85;\n"
          + "        if (sDot > 0.0) {\n"
          + "            float eye = exp(-sq((sDist - 0.13) / 0.028));\n"
          + "            col += vec3(0.58, 0.80, 0.96) * eye * 0.68;\n"
          + "        }\n"
          + "    } else if (th == 5) {\n"
          + "        // 5 CATHEDRAL: Anor Londo Warm Hazy Dawn Horizon -> Cool Desaturated Slate-Blue Zenith!\n"
          + "        col = mix(vec3(0.62, 0.50, 0.36), vec3(0.22, 0.30, 0.44), smoothstep(0.04, 0.68, el));\n"
          + "        float cld = smoothstep(0.36, 0.80, fbm(skyUv * 2.4 + vec2(uTime * 0.04, 0.0)));\n"
          + "        col = mix(col, vec3(0.88, 0.82, 0.72), cld * 0.52);\n"
          + "        if (sDot > 0.0) {\n"
          + "            float rays = 0.62 + 0.38 * sin(atan(sLocal.y, sLocal.x) * 12.0 + uTime * 0.45);\n"
          + "            col += vec3(0.95, 0.82, 0.56) * exp(-sDist * 5.4) * rays * 0.62 + vec3(1.0, 0.96, 0.88) * exp(-sq(sDist / 0.09)) * 0.85;\n"
          + "        }\n"
          + "    } else if (th == 6) {\n"
          + "        // 6 GALE: High-Altitude Soft Morning Mist-Sky (Desaturated Cerulean-Slate + Creamy Sunlit Clouds!)\n"
          + "        col = mix(vec3(0.32, 0.44, 0.48), vec3(0.14, 0.23, 0.34), smoothstep(0.05, 0.72, el));\n"
          + "        float jet = smoothstep(0.35, 0.82, fbm(vec2(az * 3.8 + uTime * 0.40, el * 5.0)));\n"
          + "        col = mix(col, vec3(0.86, 0.89, 0.86), jet * 0.54);\n"
          + "        if (sDot > 0.0) col += vec3(0.94, 0.95, 0.90) * exp(-sDist * 6.8) * 0.65;\n"
          + "    } else if (th == 7) {\n"
          + "        // 7 BASTION: Dusty Ochre & Weathered Slate Canyon Dusk (NO neon yellow!)\n"
          + "        float cl = fbm(skyUv * 2.2 + vec2(uTime * 0.03, 0.0));\n"
          + "        col = mix(vec3(0.24, 0.18, 0.13), vec3(0.10, 0.095, 0.105), smoothstep(0.05, 0.70, el));\n"
          + "        col = mix(col, vec3(0.54, 0.40, 0.26), smoothstep(0.38, 0.84, cl) * 0.52);\n"
          + "        if (sDot > 0.0) col += vec3(0.92, 0.72, 0.42) * exp(-sDist * 6.5) * 0.75;\n"
          + "    } else if (th == 8) {\n"
          + "        // 8 VENOM: Damp Nocturnal Slate-Teal Subterranean Cavern Vault + Subtle Viridian Spore Haze!\n"
          + "        float n = fbm(skyUv * 3.0 + vec2(uTime * 0.035, -uTime * 0.04));\n"
          + "        col = mix(vec3(0.045, 0.072, 0.076), vec3(0.088, 0.068, 0.115), smoothstep(0.28, 0.80, n));\n"
          + "        float web = pow(max(0.0001, 1.0 - abs(n * 2.0 - 1.0)), 6.5);\n"
          + "        col += vec3(0.32, 0.68, 0.44) * web * 0.36;\n"
          + "        if (sDot > 0.0) col += vec3(0.46, 0.76, 0.54) * exp(-sq((sDist - 0.11) / 0.018)) * 0.58;\n"
          + "    } else {\n"
          + "        // 9 BLOODMOON: Bloodborne Nocturnal Slate-Burgundy Mist + Pale Silver-Crimson Cratered Moon!\n"
          + "        float n = fbm(skyUv * 2.6 + vec2(uTime * 0.04, 0.0));\n"
          + "        col = mix(vec3(0.095, 0.045, 0.058), vec3(0.032, 0.028, 0.048), smoothstep(0.05, 0.70, el));\n"
          + "        col = mix(col, vec3(0.28, 0.09, 0.12), smoothstep(0.38, 0.84, n) * 0.48);\n"
          + "        col += vec3(0.92, 0.86, 0.88) * pinpointStar(vec2(az * 40.0, el * 64.0), 0.945, uTime) * smoothstep(0.12, 0.40, el);\n"
          + "        if (sDot > 0.0) {\n"
          + "            float moonR = 0.165;\n"
          + "            float disc = 1.0 - smoothstep(moonR - 0.004, moonR + 0.004, sDist);\n"
          + "            float crater = fbm(sLocal * 16.0 + vec2(4.2, 1.9));\n"
          + "            vec3 mCol = mix(vec3(0.68, 0.18, 0.22), vec3(0.96, 0.86, 0.84), smoothstep(0.28, 0.78, crater));\n"
          + "            float halo = exp(-max(0.0, sDist - moonR) * 12.0);\n"
          + "            col = mix(col, mCol, disc) + vec3(0.86, 0.22, 0.28) * halo * 0.62 * (1.0 - disc);\n"
          + "        }\n"
          + "    }\n"
          + "    col = clamp((col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14), 0.0, 1.0);\n"
          + "    vec3 fogTone = clamp((uFog * (2.51 * uFog + 0.03)) / (uFog * (2.43 * uFog + 0.59) + 0.14), 0.0, 1.0);\n"
          + "    float horBlend = 1.0 - smoothstep(-0.04, 0.15, el);\n"
          + "    col = mix(col, fogTone, horBlend * 0.92);\n"
          + "    gl_FragColor = vec4(clamp(col, 0.0, 1.0), uOpen);\n"
          + "}\n";

    private static boolean ensureInit() {
        if (initTried) {
            return ready;
        }
        initTried = true;
        try {
            if (!GLContext.getCapabilities().OpenGL20) {
                ready = false;
                return false;
            }
            progEnergy = ArcaneShaders.linkProgram(ENERGY_VERT, ENERGY_FRAG, "energy_v9");
            progMonument = ArcaneShaders.linkProgram(MONUMENT_VERT, MONUMENT_FRAG, "monument_v9");
            progFloor = ArcaneShaders.linkProgram(FLOOR_VERT, FLOOR_FRAG, "floor_v9");
            progSky = ArcaneShaders.linkProgram(SKY_VERT, SKY_FRAG, "domain_sky_v9");
            if (progEnergy != 0) {
                uEnTex = GL20.glGetUniformLocation(progEnergy, "uTex");
                uEnTime = GL20.glGetUniformLocation(progEnergy, "uTime");
                uEnHot = GL20.glGetUniformLocation(progEnergy, "uHot");
                uEnMode = GL20.glGetUniformLocation(progEnergy, "uMode");
                uEnDisp = GL20.glGetUniformLocation(progEnergy, "uDisp");
            }
            if (progMonument != 0) {
                uMonTex = GL20.glGetUniformLocation(progMonument, "uTex");
                uMonUseTex = GL20.glGetUniformLocation(progMonument, "uUseTex");
                uMonBaseY = GL20.glGetUniformLocation(progMonument, "uBaseY");
                uMonHScale = GL20.glGetUniformLocation(progMonument, "uHScale");
                uMonHOff = GL20.glGetUniformLocation(progMonument, "uHOff");
                uMonSunView = GL20.glGetUniformLocation(progMonument, "uSunView");
                uMonKeyCol = GL20.glGetUniformLocation(progMonument, "uKeyCol");
                uMonRimCol = GL20.glGetUniformLocation(progMonument, "uRimCol");
                uMonFogCol = GL20.glGetUniformLocation(progMonument, "uFogCol");
                uMonSpecPow = GL20.glGetUniformLocation(progMonument, "uSpecPow");
                uMonSpecStr = GL20.glGetUniformLocation(progMonument, "uSpecStr");
                uMonFogDens = GL20.glGetUniformLocation(progMonument, "uFogDens");
            }
            if (progFloor != 0) {
                uFlTime = GL20.glGetUniformLocation(progFloor, "uTime");
                uFlRealm = GL20.glGetUniformLocation(progFloor, "uRealm");
                uFlRadius = GL20.glGetUniformLocation(progFloor, "uRadius");
                uFlOpen = GL20.glGetUniformLocation(progFloor, "uOpen");
                uFlFog = GL20.glGetUniformLocation(progFloor, "uFog");
                uFlAccent = GL20.glGetUniformLocation(progFloor, "uAccent");
                uFlCenter = GL20.glGetUniformLocation(progFloor, "uCenter");
                uFlCam = GL20.glGetUniformLocation(progFloor, "uCamPos");
            }
            if (progSky != 0) {
                uSkyTime = GL20.glGetUniformLocation(progSky, "uTime");
                uSkyTheme = GL20.glGetUniformLocation(progSky, "uTheme");
                uSkyOpen = GL20.glGetUniformLocation(progSky, "uOpen");
                uSkyFog = GL20.glGetUniformLocation(progSky, "uFog");
                uSkyCore = GL20.glGetUniformLocation(progSky, "uCore");
                uSkyMain = GL20.glGetUniformLocation(progSky, "uMain");
            }
            ready = (progEnergy != 0 || progMonument != 0 || progFloor != 0 || progSky != 0);
            return ready;
        } catch (Throwable t) {
            ready = false;
            return false;
        }
    }

    public static boolean beginEnergy(float timeSec, float hotCore) {
        return beginEnergy(timeSec, hotCore, 0.0f, 0.06f);
    }

    public static boolean beginEnergy(float timeSec, float hotCore, float mode, float dispAmp) {
        if (!ArcaneShaders.enabled || !ensureInit() || progEnergy == 0) {
            return false;
        }
        GL20.glUseProgram(progEnergy);
        GL20.glUniform1i(uEnTex, 0);
        GL20.glUniform1f(uEnTime, timeSec);
        GL20.glUniform1f(uEnHot, hotCore);
        GL20.glUniform1f(uEnMode, mode);
        GL20.glUniform1f(uEnDisp, dispAmp);
        return true;
    }

    public static boolean beginMonument(boolean useTex, float baseY, float[] keyCol, float[] rimCol, float[] fogCol,
            float specPow, float specStr, float fogDens) {
        if (!ArcaneShaders.enabled || !ensureInit() || progMonument == 0) {
            return false;
        }
        MV_MAT.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MV_MAT);
        float wx = 0.25f, wy = 0.68f, wz = -0.69f;
        float vx = MV_MAT.get(0) * wx + MV_MAT.get(4) * wy + MV_MAT.get(8) * wz;
        float vy = MV_MAT.get(1) * wx + MV_MAT.get(5) * wy + MV_MAT.get(9) * wz;
        float vz = MV_MAT.get(2) * wx + MV_MAT.get(6) * wy + MV_MAT.get(10) * wz;

        GL20.glUseProgram(progMonument);
        GL20.glUniform1i(uMonTex, 0);
        GL20.glUniform1f(uMonUseTex, useTex ? 1.0f : 0.0f);
        GL20.glUniform1f(uMonBaseY, baseY);
        GL20.glUniform1f(uMonHScale, 1.0f);
        GL20.glUniform1f(uMonHOff, 0.0f);
        GL20.glUniform3f(uMonSunView, vx, vy, vz);
        GL20.glUniform3f(uMonKeyCol, keyCol[0], keyCol[1], keyCol[2]);
        GL20.glUniform3f(uMonRimCol, rimCol[0], rimCol[1], rimCol[2]);
        GL20.glUniform3f(uMonFogCol, fogCol[0], fogCol[1], fogCol[2]);
        GL20.glUniform1f(uMonSpecPow, specPow);
        GL20.glUniform1f(uMonSpecStr, specStr);
        GL20.glUniform1f(uMonFogDens, fogDens);
        return true;
    }

    public static void setMonumentMaterial(boolean useTex, float specPow, float specStr) {
        if (progMonument != 0) {
            GL20.glUniform1f(uMonUseTex, useTex ? 1.0f : 0.0f);
            GL20.glUniform1f(uMonSpecPow, specPow);
            GL20.glUniform1f(uMonSpecStr, specStr);
        }
    }

    public static void setMonumentHeightTransform(float scaleY, float offsetY) {
        if (progMonument != 0) {
            GL20.glUniform1f(uMonHScale, scaleY);
            GL20.glUniform1f(uMonHOff, offsetY);
        }
    }

    public static boolean beginDomainFloor(float timeSec, int realm, float radius, float[] fog, float[] accent, double cx, double cy, double cz) {
        return beginDomainFloor(timeSec, realm, radius, 1.0f, fog, accent, cx, cy, cz, cx, cy + 4.0, cz + 6.0);
    }

    public static boolean beginDomainFloor(float timeSec, int realm, float radius, float openK, float[] fog, float[] accent,
            double cx, double cy, double cz, double camX, double camY, double camZ) {
        if (!ArcaneShaders.enabled || !ensureInit() || progFloor == 0) {
            return false;
        }
        GL20.glUseProgram(progFloor);
        GL20.glUniform1f(uFlTime, timeSec);
        GL20.glUniform1f(uFlRealm, (float) realm);
        GL20.glUniform1f(uFlRadius, radius);
        GL20.glUniform1f(uFlOpen, openK);
        GL20.glUniform3f(uFlFog, fog[0], fog[1], fog[2]);
        GL20.glUniform3f(uFlAccent, accent[0], accent[1], accent[2]);
        GL20.glUniform3f(uFlCenter, (float) cx, (float) cy, (float) cz);
        GL20.glUniform3f(uFlCam, (float) camX, (float) camY, (float) camZ);
        return true;
    }

    public static boolean beginDomainSky(float timeSec, int theme, float openK, float[] fog, float[] core, float[] main) {
        if (!ArcaneShaders.enabled || !ensureInit() || progSky == 0) {
            return false;
        }
        GL20.glUseProgram(progSky);
        GL20.glUniform1f(uSkyTime, timeSec);
        GL20.glUniform1f(uSkyTheme, (float) theme);
        GL20.glUniform1f(uSkyOpen, openK);
        GL20.glUniform3f(uSkyFog, fog[0], fog[1], fog[2]);
        GL20.glUniform3f(uSkyCore, core[0], core[1], core[2]);
        GL20.glUniform3f(uSkyMain, main[0], main[1], main[2]);
        return true;
    }

    public static void end() {
        if (ready) {
            GL20.glUseProgram(0);
        }
    }
}
