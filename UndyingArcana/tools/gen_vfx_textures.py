"""Generates high-resolution seamless skyboxes, Jujutsu barrier, 4x-supersampled Mahou Tsukai
magic circle, and SlashBlade/Epic Fight painterly slash trail PNGs for Undying Arcana.
"""
import glob
import math
import os
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

DEFAULT_RAW_DIR = r"C:\Users\IMBA\.gemini\antigravity\brain\86f45dff-a16c-48ac-9e8a-8def60c30931\scratch\raw_art"


def _find_raw(prefix, raw_dir):
    if not raw_dir or not os.path.isdir(raw_dir):
        return None
    matches = sorted(glob.glob(os.path.join(raw_dir, prefix + "*")))
    return matches[-1] if matches else None


def periodic_fbm(w, h, octaves=5, seed=1, tile_y=False):
    """Horizontally (and optionally vertically) seamless fractal noise in [0, 1]."""
    rng = np.random.default_rng(seed)
    acc = np.zeros((h, w), dtype=np.float32)
    amp = 1.0
    norm = 0.0
    u = np.linspace(0.0, 2.0 * np.pi, w, endpoint=False, dtype=np.float32)[None, :]
    v = np.linspace(0.0, 2.0 * np.pi if tile_y else np.pi * 1.7, h, endpoint=False, dtype=np.float32)[:, None]
    for o in range(octaves):
        freq = 1 << o
        comp = np.zeros((h, w), dtype=np.float32)
        for _ in range(3):
            fx = max(1, int(round(freq * rng.uniform(0.8, 1.5))))
            fy = max(1, int(round(freq * rng.uniform(0.8, 1.5)))) if tile_y else rng.uniform(0.8, 1.6) * freq
            px = rng.uniform(0.0, 2.0 * np.pi)
            py = rng.uniform(0.0, 2.0 * np.pi)
            comp += np.sin(fx * u + px) * np.cos(fy * v + py)
        acc += (comp / 3.0) * amp
        norm += amp
        amp *= 0.52
    out = (acc / max(1e-5, norm)) * 0.5 + 0.5
    return np.clip(out, 0.0, 1.0)


def _crop_to_aspect(im, target_w, target_h):
    sw, sh = im.size
    target_ar = target_w / float(target_h)
    src_ar = sw / float(sh)
    if src_ar > target_ar:
        new_w = int(round(sh * target_ar))
        x0 = (sw - new_w) // 2
        im = im.crop((x0, 0, x0 + new_w, sh))
    elif src_ar < target_ar:
        new_h = int(round(sw / target_ar))
        y0 = (sh - new_h) // 2
        im = im.crop((0, y0, sw, y0 + new_h))
    return im.resize((target_w, target_h), Image.LANCZOS)


def _seamless_wrap_x(arr, overlap_frac=0.16):
    """Makes an image seamlessly tileable horizontally with zero edge discontinuity."""
    h, w, c = arr.shape
    K = max(16, int(round(w * overlap_frac)))
    base = arr[:, K:].astype(np.float32).copy()
    left_strip = arr[:, :K].astype(np.float32)
    right_strip = arr[:, w - K:].astype(np.float32)
    alpha = np.linspace(0.0, 1.0, K, dtype=np.float32)[None, :, None]
    alpha = 0.5 - 0.5 * np.cos(alpha * np.pi)
    # At i=0 (left boundary of overlap) alpha=0 -> right_strip[0] matches base[-K-1]
    # At i=K-1 (wraps to base[0]) alpha=1 -> left_strip[K-1] matches base[0]
    base[:, -K:] = right_strip * (1.0 - alpha) + left_strip * alpha
    # Roll half-overlap so the blended zone sits cleanly inside and resize back to w
    base = np.roll(base, K // 2, axis=1)
    out = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8)).resize((w, h), Image.LANCZOS)
    return np.array(out, dtype=np.uint8)


def _seamless_wrap_xy(arr, overlap_frac=0.14):
    a = _seamless_wrap_x(arr, overlap_frac)
    t = np.transpose(a, (1, 0, 2))
    t = _seamless_wrap_x(t, overlap_frac)
    return np.transpose(t, (1, 0, 2))


def _process_raw_sky(raw_path, out_path, w=1024, h=512, horizon_fade=(18, 6, 12)):
    im = Image.open(raw_path).convert("RGB")
    im = _crop_to_aspect(im, w, h)
    arr = _seamless_wrap_x(np.array(im, dtype=np.uint8), overlap_frac=0.14).astype(np.float32)
    # Darken very top zenith edge slightly & softly tint lowest 6% into horizon color
    v = np.linspace(0.0, 1.0, h, dtype=np.float32)[:, None, None]
    zenith_dim = 0.72 + 0.28 * np.clip(v / 0.14, 0.0, 1.0)
    bot_t = np.clip((v - 0.90) / 0.10, 0.0, 1.0) ** 1.4
    hc = np.array(horizon_fade, dtype=np.float32)[None, None, :]
    arr = arr * zenith_dim * (1.0 - bot_t * 0.55) + hc * (bot_t * 0.55)
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB").save(out_path, optimize=True)


def make_sky_void(path, raw_dir=DEFAULT_RAW_DIR, w=1024, h=512):
    raw = _find_raw("raw_sky_void", raw_dir)
    if raw:
        _process_raw_sky(raw, path, w, h, horizon_fade=(14, 24, 52))
        return
    n1 = periodic_fbm(w, h, 5, seed=11)
    n2 = periodic_fbm(w, h, 4, seed=23)
    v = np.linspace(0.0, 1.0, h, dtype=np.float32)[:, None]
    horizon = np.clip((v - 0.35) / 0.65, 0.0, 1.0) ** 1.4
    nebula = np.clip((n1 * 0.65 + n2 * 0.35 - 0.38) * 2.1, 0.0, 1.0) ** 1.3
    r = 0.03 + 0.14 * nebula + 0.14 * horizon
    g = 0.03 + 0.10 * nebula + 0.18 * horizon
    b = 0.10 + 0.38 * nebula + 0.35 * horizon
    img = np.stack([r, g, b], axis=-1) * 255.0
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(path)


def make_sky_shrine(path, raw_dir=DEFAULT_RAW_DIR, w=1024, h=512):
    raw = _find_raw("raw_sky_shrine", raw_dir)
    if raw:
        _process_raw_sky(raw, path, w, h, horizon_fade=(48, 8, 12))
        return
    n1 = periodic_fbm(w, h, 5, seed=31)
    v = np.linspace(0.0, 1.0, h, dtype=np.float32)[:, None]
    horizon = np.clip((v - 0.32) / 0.68, 0.0, 1.0) ** 1.35
    r = 0.05 + 0.24 * n1 + 0.55 * horizon
    g = 0.01 + 0.04 * n1 + 0.09 * horizon
    b = 0.02 + 0.05 * n1 + 0.11 * horizon
    img = np.stack([r, g, b], axis=-1) * 255.0
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(path)


def make_sky_arcane(path, raw_dir=DEFAULT_RAW_DIR, w=1024, h=512):
    raw = _find_raw("raw_sky_arcane", raw_dir)
    if raw:
        _process_raw_sky(raw, path, w, h, horizon_fade=(22, 16, 46))
        return
    n1 = periodic_fbm(w, h, 5, seed=53)
    v = np.linspace(0.0, 1.0, h, dtype=np.float32)[:, None]
    horizon = np.clip((v - 0.42) / 0.58, 0.0, 1.0) ** 1.5
    r = 0.04 + 0.22 * n1 + 0.22 * horizon
    g = 0.03 + 0.16 * n1 + 0.16 * horizon
    b = 0.12 + 0.42 * n1 + 0.42 * horizon
    img = np.stack([r, g, b], axis=-1) * 255.0
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(path)


def make_sky_inferno(path, raw_dir=DEFAULT_RAW_DIR, w=1024, h=512):
    raw = _find_raw("raw_sky_inferno", raw_dir)
    if raw:
        _process_raw_sky(raw, path, w, h, horizon_fade=(58, 18, 6))
        return
    n1 = periodic_fbm(w, h, 5, seed=71)
    v = np.linspace(0.0, 1.0, h, dtype=np.float32)[:, None]
    horizon = np.clip((v - 0.28) / 0.72, 0.0, 1.0) ** 1.3
    r = 0.05 + 0.25 * n1 + 0.68 * horizon
    g = 0.02 + 0.07 * n1 + 0.30 * horizon
    b = 0.02 + 0.03 * n1 + 0.06 * horizon
    img = np.stack([r, g, b], axis=-1) * 255.0
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(path)


def make_barrier_outer(path, raw_dir=DEFAULT_RAW_DIR, s=512):
    raw = _find_raw("raw_barrier_outer", raw_dir)
    if raw:
        im = Image.open(raw).convert("RGB")
        im = _crop_to_aspect(im, s, s)
        arr = _seamless_wrap_xy(np.array(im, dtype=np.uint8), overlap_frac=0.14).astype(np.float32)
        lum = arr.max(axis=-1) / 255.0
        # High-opacity dark obsidian liquid ink (alpha 238..255) + bright glowing cracks
        alpha = np.clip(238.0 + lum * 17.0, 238.0, 255.0)[..., None]
        rgba = np.concatenate([arr, alpha], axis=-1).astype(np.uint8)
        Image.fromarray(rgba, "RGBA").save(path, optimize=True)
        return
    n1 = periodic_fbm(s, s, 5, seed=97, tile_y=True)
    crack = np.exp(-np.abs(n1 - 0.50) * 32.0)
    r = (0.04 + 0.35 * crack) * 255
    g = (0.03 + 0.25 * crack) * 255
    b = (0.07 + 0.55 * crack) * 255
    a = (0.93 + 0.07 * crack) * 255
    img = np.stack([np.clip(r, 0, 255), np.clip(g, 0, 255), np.clip(b, 0, 255), np.clip(a, 0, 255)], axis=-1).astype(np.uint8)
    Image.fromarray(img, "RGBA").save(path)


def make_magic_circle(path, s=512):
    """4x-supersampled (2048->512 LANCZOS) Mahou Tsukai filigree magic circle with 2-pass bloom."""
    hi = s * 4
    base = Image.new("RGBA", (hi, hi), (0, 0, 0, 0))
    d = ImageDraw.Draw(base)
    cx = cy = hi / 2.0

    def ring(r_frac, w_px, alpha=250):
        rp = hi * r_frac
        d.ellipse((cx - rp, cy - rp, cx + rp, cy + rp), outline=(255, 255, 255, alpha), width=w_px)

    def poly(sides, r_frac, rot_deg, w_px, alpha=240):
        rp = hi * r_frac
        pts = []
        for i in range(sides + 1):
            a = math.radians(rot_deg + i * 360.0 / sides)
            pts.append((cx + math.cos(a) * rp, cy + math.sin(a) * rp))
        d.line(pts, fill=(255, 255, 255, alpha), width=w_px, joint="curve")

    # Crisp high-contrast concentric rings (thick enough to read clearly at low 3D pitch angles)
    ring(0.472, 16, 255)
    ring(0.450, 7, 215)
    ring(0.388, 14, 255)
    ring(0.368, 6, 200)
    ring(0.264, 11, 235)
    ring(0.162, 11, 245)
    ring(0.068, 8, 235)

    # 12-pointed sacred geometry + dual hexagram + central diamond
    poly(4, 0.368, 0, 10, 240)
    poly(4, 0.368, 45, 10, 240)
    poly(3, 0.368, 0, 8, 215)
    poly(3, 0.368, 60, 8, 215)
    poly(6, 0.264, 15, 8, 220)
    poly(4, 0.162, 22.5, 7, 220)

    # 12 radial spokes & orbital medallion circles
    for i in range(12):
        a = math.radians(i * 30.0)
        ca, sa = math.cos(a), math.sin(a)
        r0 = hi * (0.162 if i % 2 == 0 else 0.264)
        r1 = hi * 0.388
        d.line([(cx + ca * r0, cy + sa * r0), (cx + ca * r1, cy + sa * r1)], fill=(255, 255, 255, 210), width=7)
        mx, my = cx + ca * (hi * 0.388), cy + sa * (hi * 0.388)
        d.ellipse((mx - 28, my - 28, mx + 28, my + 28), outline=(255, 255, 255, 255), width=8)
        d.ellipse((mx - 12, my - 12, mx + 12, my + 12), fill=(255, 255, 255, 255))

    # 48 sharp runic glyphs inside outer ring band (0.398..0.440)
    for i in range(48):
        a = math.radians(i * 7.5)
        ca, sa = math.cos(a), math.sin(a)
        tx, ty = -sa, ca
        rmid = hi * 0.419
        gx, gy = cx + ca * rmid, cy + sa * rmid
        h_g = 28.0
        w_g = 16.0
        p_top = (gx + ca * h_g, gy + sa * h_g)
        p_bot = (gx - ca * h_g, gy - sa * h_g)
        p_l = (gx - tx * w_g, gy - ty * w_g)
        p_r = (gx + tx * w_g, gy + ty * w_g)
        d.line([p_top, p_bot], fill=(255, 255, 255, 240), width=7)
        if i % 4 == 0:
            d.line([p_top, p_r, p_bot], fill=(255, 255, 255, 230), width=6)
        elif i % 4 == 1:
            d.line([p_l, p_r], fill=(255, 255, 255, 230), width=6)
            d.line([p_top, p_l], fill=(255, 255, 255, 230), width=6)
        elif i % 4 == 2:
            d.line([p_top, p_l, p_r, p_bot], fill=(255, 255, 255, 230), width=6)
        else:
            d.line([p_l, p_top, p_r], fill=(255, 255, 255, 230), width=6)

    # 2-pass Gaussian bloom behind sharp core, then LANCZOS 4x downsample -> ultra crisp anti-aliased circle!
    glow_wide = base.filter(ImageFilter.GaussianBlur(18.0))
    glow_tight = base.filter(ImageFilter.GaussianBlur(6.0))
    arr = np.array(base, dtype=np.float32) + np.array(glow_tight, dtype=np.float32) * 0.55 + np.array(glow_wide, dtype=np.float32) * 0.42
    yy, xx = np.mgrid[0:hi, 0:hi]
    dist = np.sqrt(((xx - cx) / (hi * 0.5)) ** 2 + ((yy - cy) / (hi * 0.5)) ** 2)
    edge_mask = np.clip((0.99 - dist) / 0.05, 0.0, 1.0)[..., None]
    out = np.clip(arr, 0, 255) * edge_mask
    Image.fromarray(out.astype(np.uint8), "RGBA").resize((s, s), Image.LANCZOS).save(path, optimize=True)


def make_slash_trail(path, w=512, h=256):
    """4x-quality painterly SlashBlade/EpicFight brush ribbon:
    u=0..1 tail->razor tip, v=0..1 inner fade->outer blazing cutting edge.
    """
    hi_w, hi_h = w * 2, h * 2
    u = np.linspace(0.0, 1.0, hi_w, dtype=np.float32)[None, :]
    v = np.linspace(0.0, 1.0, hi_h, dtype=np.float32)[:, None]
    n = periodic_fbm(hi_w, hi_h, 4, seed=404, tile_y=False)

    # Sharp swept needle taper at the leading edge u -> 1.0, long trailing fade u -> 0.0
    width_env = np.clip((1.0 - u) / 0.22, 0.0, 1.0) ** 0.55
    head_tip = np.clip((1.0 - u) / 0.035, 0.0, 1.0)
    tail_taper = np.clip(u / 0.88, 0.0, 1.0) ** 1.35
    ridge_center = 0.86 - 0.06 * ((1.0 - u) ** 1.8)
    sigma_r = 0.055 * (0.35 + 0.65 * width_env)
    ridge = np.exp(-((v - ridge_center) / sigma_r) ** 2)
    inner_body = np.exp(-((v - 0.54) / (0.28 * (0.3 + 0.7 * width_env))) ** 2) * (0.45 + 0.55 * n)
    brush_lines = (0.30 + 0.70 * np.sin(v * 38.0 + n * 6.0) ** 2) * np.clip(v / 0.88, 0.0, 1.0) ** 1.2 * width_env
    outer_clip = np.clip((1.0 - v) / 0.10, 0.0, 1.0) ** 0.85

    splat = np.exp(-((v - 0.42 - 0.32 * (n - 0.5)) / 0.12) ** 2) * (1.0 - u) * np.clip((n - 0.56) * 4.2, 0.0, 1.0)
    alpha = np.clip((ridge * 1.0 + inner_body * 0.65 + brush_lines * 0.30 + splat * 0.42) * tail_taper * head_tip * outer_clip, 0.0, 1.0)
    whiteness = np.clip(0.66 + 0.34 * np.clip(ridge * 1.2, 0.0, 1.0), 0.0, 1.0)
    rgb = (whiteness * 255.0).astype(np.uint8)
    a8 = np.clip(alpha * 255.0, 0, 255).astype(np.uint8)
    rgba = np.stack([rgb, rgb, rgb, a8], axis=-1)
    Image.fromarray(rgba, "RGBA").resize((w, h), Image.LANCZOS).save(path, optimize=True)


def make_slash_thrust(path, w=512, h=256):
    """High-res piercing spiral shock cone texture."""
    hi_w, hi_h = w * 2, h * 2
    u = np.linspace(0.0, 1.0, hi_w, dtype=np.float32)[None, :]
    v = np.linspace(0.0, 1.0, hi_h, dtype=np.float32)[:, None]
    n = periodic_fbm(hi_w, hi_h, 4, seed=505)
    core_line = np.exp(-((np.abs(v - 0.5)) / 0.11) ** 2)
    wings = np.exp(-((np.abs(v - 0.5)) / 0.34) ** 2) * (0.4 + 0.6 * n)
    tip_fade = np.clip((1.0 - u) / 0.08, 0.0, 1.0) ** 0.75
    tail_fade = np.clip(u / 0.85, 0.0, 1.0) ** 1.35
    alpha = np.clip((core_line * 1.0 + wings * 0.58) * tip_fade * tail_fade, 0.0, 1.0)
    rgb = np.broadcast_to(np.clip((0.68 + 0.32 * core_line) * 255.0, 0, 255).astype(np.uint8), alpha.shape)
    a8 = np.clip(alpha * 255.0, 0, 255).astype(np.uint8)
    rgba = np.stack([rgb, rgb, rgb, a8], axis=-1)
    Image.fromarray(rgba, "RGBA").resize((w, h), Image.LANCZOS).save(path, optimize=True)


def build_qa_sheet(out_dir, qa_path):
    names = [
        "domain_sky_shrine.png", "domain_sky_void.png",
        "domain_sky_arcane.png", "domain_sky_inferno.png",
        "domain_barrier_outer.png", "domain_circle_runes.png",
        "slash_trail.png", "slash_thrust.png",
    ]
    cw, ch = 320, 160
    sheet = Image.new("RGB", (cw * 2 + 12, ch * 4 + 20), (14, 16, 22))
    draw = ImageDraw.Draw(sheet)
    for idx, name in enumerate(names):
        p = os.path.join(out_dir, name)
        im = Image.open(p).convert("RGBA")
        bg = Image.new("RGBA", im.size, (18, 22, 32, 255))
        bg.alpha_composite(im)
        thumb = bg.convert("RGB").resize((cw, ch), Image.LANCZOS)
        col, row = idx % 2, idx // 2
        x = 4 + col * (cw + 4)
        y = 4 + row * (ch + 4)
        sheet.paste(thumb, (x, y))
        draw.rectangle([x, y, x + 170, y + 16], fill=(10, 12, 18))
        draw.text((x + 4, y + 2), f"{name} ({im.width}x{im.height})", fill=(235, 240, 255))
    os.makedirs(os.path.dirname(qa_path), exist_ok=True)
    sheet.save(qa_path)
    print("Saved texture QA sheet ->", qa_path)


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    out_dir = os.path.normpath(os.path.join(here, "..", "src", "main", "resources", "assets", "undyingarcana", "textures", "fx"))
    os.makedirs(out_dir, exist_ok=True)
    raw_dir = DEFAULT_RAW_DIR
    qa_path = os.path.join(os.path.dirname(DEFAULT_RAW_DIR), "qa_textures.png")
    for i, a in enumerate(sys.argv[1:]):
        if a == "--raw" and i + 2 < len(sys.argv):
            raw_dir = sys.argv[i + 2]
        elif a == "--qa" and i + 2 < len(sys.argv):
            qa_path = sys.argv[i + 2]

    make_sky_void(os.path.join(out_dir, "domain_sky_void.png"), raw_dir)
    make_sky_shrine(os.path.join(out_dir, "domain_sky_shrine.png"), raw_dir)
    make_sky_arcane(os.path.join(out_dir, "domain_sky_arcane.png"), raw_dir)
    make_sky_inferno(os.path.join(out_dir, "domain_sky_inferno.png"), raw_dir)
    make_barrier_outer(os.path.join(out_dir, "domain_barrier_outer.png"), raw_dir)
    make_magic_circle(os.path.join(out_dir, "domain_circle_runes.png"))
    make_slash_trail(os.path.join(out_dir, "slash_trail.png"))
    make_slash_thrust(os.path.join(out_dir, "slash_thrust.png"))
    build_qa_sheet(out_dir, qa_path)
    print("Generated 8 VFX textures ->", out_dir)
