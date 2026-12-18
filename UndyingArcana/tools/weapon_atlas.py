"""
High-detail 128x128 procedural PBR-shaded material atlas generator for UndyingArcana 3D weapons.
Each atlas is an 8x8 grid of 16x16 richly shaded material tiles (mapping to 2x2 UV units in MC 0..16).
"""
import os
import math
import numpy as np
from PIL import Image

TILE_INDEX = {
    "blade_light": (0, 0),
    "blade_dark":  (1, 0),
    "metal_trim":  (2, 0),
    "gold":        (3, 0),
    "wood":        (4, 0),
    "leather":     (5, 0),
    "glow":        (6, 0),
    "glow_edge":   (7, 0),
    "dark_metal":  (0, 1),
    "bone":        (1, 1),
    "cloth":       (2, 1),
    "string":      (3, 1),
    "gem":         (4, 1),
    "rune_metal":  (5, 1),
    "blade_edge":  (6, 1),
    "wood_dark":   (7, 1),
}

def tile_uv(name):
    c, r = TILE_INDEX[name]
    eps = 0.08
    return [round(c * 2 + eps, 3), round(r * 2 + eps, 3),
            round((c + 1) * 2 - eps, 3), round((r + 1) * 2 - eps, 3)]

def _clamp(arr):
    return np.clip(arr, 0, 255).astype(np.uint8)

def _lerp(c1, c2, t):
    c1 = np.array(c1, dtype=np.float32)
    c2 = np.array(c2, dtype=np.float32)
    return c1 * (1.0 - t[..., None]) + c2 * t[..., None]

def _hash_noise(w, h, seed):
    rng = np.random.RandomState(seed)
    return rng.uniform(-1.0, 1.0, (h, w)).astype(np.float32)

def _paint_metal(base, hi, lo, seed, diagonal=True, bevel=True, damascus=False):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32) / 15.0
    if diagonal:
        grad = np.clip(0.55 - 0.55 * (x * 0.65 + y * 0.35) + 0.35 * np.sin((x + y) * math.pi), 0, 1)
    else:
        grad = np.clip(1.0 - np.abs(x - 0.35) * 1.4, 0, 1)
    if damascus:
        wave = np.sin((x * 11.0 + y * 5.0) + np.sin(y * 9.0) * 1.3) * 0.14
        grad = np.clip(grad + wave, 0, 1)
    n = _hash_noise(16, 16, seed) * 0.055
    t = np.clip(grad + n, 0, 1)
    col = np.where(t[..., None] > 0.5,
                   _lerp(base, hi, (t - 0.5) * 2.0),
                   _lerp(lo, base, t * 2.0))
    if bevel:
        # Crisp bright top/left bevel, dark bottom/right shadow
        col[0, :] = col[0, :] * 0.72 + np.array(hi) * 0.38
        col[:, 0] = col[:, 0] * 0.78 + np.array(hi) * 0.28
        col[15, :] = col[15, :] * 0.58
        col[:, 15] = col[:, 15] * 0.62
        # Subtle corner rivets
        for ry, rx in [(2, 2), (2, 13), (13, 2), (13, 13)]:
            col[ry, rx] = col[ry, rx] * 0.6 + np.array(hi) * 0.45
    return _clamp(col)

def _paint_blade_edge(base, hi, lo, seed):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32) / 15.0
    # Sharp gleaming edge transition with vertical polish streaks
    streak = np.sin(y * 14.0 + x * 3.0) * 0.08 + _hash_noise(16, 16, seed) * 0.03
    t = np.clip(0.82 - x * 0.55 + streak, 0, 1)
    col = _lerp(base, hi, t)
    col[:, 0:3] = _lerp(col[:, 0:3], np.array(hi) * 1.08, np.full((16, 3), 0.75))
    col[:, 14:16] = _lerp(col[:, 14:16], lo, np.full((16, 2), 0.45))
    return _clamp(col)

def _paint_wood(base, hi, lo, seed):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32) / 15.0
    grain = np.sin(x * 22.0 + np.sin(y * 7.0 + seed) * 1.4) * 0.35 + 0.5
    n = _hash_noise(16, 16, seed) * 0.10
    t = np.clip(grain + n, 0, 1)
    col = _lerp(lo, hi, t * 0.7 + 0.15)
    # Darken edge seams slightly for roundness
    edge = np.abs(x - 0.5) * 2.0
    col = col * (1.0 - 0.22 * (edge[..., None] ** 2))
    return _clamp(col)

def _paint_leather(base, hi, lo, seed):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32)
    # Diagonal overlapping wrap bands
    band = ((x + y * 1.6) % 5.0) / 5.0
    ridge = np.sin(band * math.pi)
    seam = (band < 0.18).astype(np.float32)
    n = _hash_noise(16, 16, seed) * 0.06
    t = np.clip(ridge * 0.75 + 0.18 + n - seam * 0.45, 0, 1)
    col = _lerp(lo, hi, t)
    return _clamp(col)

def _paint_glow(core, mid, edge, seed):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32) / 15.0
    d = np.sqrt((x - 0.5) ** 2 + (y - 0.5) ** 2) * 1.85
    # Diamond facet glow + inner hot core
    facet = np.abs(x - 0.5) + np.abs(y - 0.5)
    t = np.clip(1.0 - (d * 0.6 + facet * 0.5), 0, 1)
    n = _hash_noise(16, 16, seed) * 0.04
    t = np.clip(t + n, 0, 1)
    col = np.where(t[..., None] > 0.55,
                   _lerp(mid, core, (t - 0.55) / 0.45),
                   _lerp(edge, mid, t / 0.55))
    return _clamp(col)

def _paint_gem(core, mid, edge, seed):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32) / 15.0
    dx, dy = x - 0.5, y - 0.5
    # Crisp 4-quadrant cut crystal facets
    q = (dx < 0).astype(np.float32) * 0.22 + (dy < 0).astype(np.float32) * 0.28
    dist = np.maximum(np.abs(dx), np.abs(dy)) * 2.0
    t = np.clip(0.85 - dist * 0.65 + q * 0.45, 0, 1)
    col = np.where(t[..., None] > 0.6,
                   _lerp(mid, core, (t - 0.6) / 0.4),
                   _lerp(edge, mid, t / 0.6))
    # Specular sparkle pixel
    col[3:5, 4:6] = np.clip(np.array(core) * 1.15, 0, 255)
    col[0, :] = col[0, :] * 0.55
    col[15, :] = col[15, :] * 0.45
    col[:, 0] = col[:, 0] * 0.55
    col[:, 15] = col[:, 15] * 0.45
    return _clamp(col)

def _paint_rune_metal(metal_base, metal_lo, rune_core, rune_mid, seed):
    col = _paint_metal(metal_base, [min(255, int(c * 1.2)) for c in metal_base], metal_lo, seed, diagonal=False, bevel=True).astype(np.float32)
    # Etched glowing rune line down the center + geometric side glyphs
    for y in range(1, 15):
        col[y, 7:9] = rune_core
        col[y, 6] = col[y, 6] * 0.4 + np.array(rune_mid) * 0.6
        col[y, 9] = col[y, 9] * 0.4 + np.array(rune_mid) * 0.6
    for y in (3, 7, 11):
        col[y, 4:12] = col[y, 4:12] * 0.35 + np.array(rune_mid) * 0.65
        col[y, 6:10] = rune_core
    return _clamp(col)

def _paint_cloth(base, hi, lo, seed):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32)
    weave = (((x.astype(int) + y.astype(int)) % 2) * 0.14 - 0.07)
    fold = np.sin(x * 0.75 + y * 0.25) * 0.22 + 0.5
    t = np.clip(fold + weave + _hash_noise(16, 16, seed) * 0.04, 0, 1)
    return _clamp(_lerp(lo, hi, t))

def _paint_bone(base, hi, lo, seed):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32) / 15.0
    stri = np.sin(x * 26.0 + np.sin(y * 5.0) * 0.6) * 0.14 + 0.55 - np.abs(x - 0.45) * 0.45
    t = np.clip(stri + _hash_noise(16, 16, seed) * 0.06, 0, 1)
    col = _lerp(lo, hi, t)
    col[0, :] = col[0, :] * 0.72
    col[15, :] = col[15, :] * 0.68
    return _clamp(col)

def _paint_string(base, hi, lo, seed):
    y, x = np.mgrid[0:16, 0:16].astype(np.float32)
    braid = np.sin((x + y) * 1.8) * 0.3 + 0.5
    t = np.clip(braid + _hash_noise(16, 16, seed) * 0.06, 0, 1)
    return _clamp(_lerp(lo, hi, t))

def _scale(rgb, f):
    return [int(max(0, min(255, c * f))) for c in rgb]

def _mix(a, b, t):
    return [int(a[i] * (1 - t) + b[i] * t) for i in range(3)]

def build_atlas(palette, out_path, seed=1):
    """
    palette keys:
      blade, blade_hi, blade_lo,
      trim, gold, wood, wood_dark, leather,
      glow_core, glow_mid, glow_edge,
      dark_metal, bone, cloth, string, gem_core, gem_mid, gem_edge
    """
    img = np.zeros((128, 128, 4), dtype=np.uint8)
    img[:, :, 3] = 255

    def put(name, arr):
        c, r = TILE_INDEX[name]
        img[r*16:(r+1)*16, c*16:(c+1)*16, :3] = arr

    b = palette["blade"]
    b_hi = palette.get("blade_hi", _mix(b, [255, 255, 255], 0.48))
    b_lo = palette.get("blade_lo", _scale(b, 0.52))
    tr = palette["trim"]
    gd = palette["gold"]
    wd = palette["wood"]
    wdd = palette.get("wood_dark", _scale(wd, 0.62))
    lt = palette["leather"]
    gc = palette["glow_core"]
    gm = palette["glow_mid"]
    ge = palette["glow_edge"]
    dm = palette.get("dark_metal", _scale(tr, 0.58))
    bn = palette.get("bone", [222, 212, 190])
    cl = palette.get("cloth", lt)
    st = palette.get("string", [205, 195, 178])
    gem_c = palette.get("gem_core", gc)
    gem_m = palette.get("gem_mid", gm)
    gem_e = palette.get("gem_edge", ge)
    damascus = palette.get("damascus", False)

    put("blade_light", _paint_metal(b, b_hi, b_lo, seed + 1, diagonal=True, bevel=False, damascus=damascus))
    put("blade_dark",  _paint_metal(_scale(b, 0.72), b, _scale(b, 0.36), seed + 2, diagonal=False, bevel=True, damascus=damascus))
    put("metal_trim",  _paint_metal(tr, _mix(tr, [255, 255, 255], 0.38), _scale(tr, 0.45), seed + 3, diagonal=True, bevel=True))
    put("gold",        _paint_metal(gd, _mix(gd, [255, 252, 225], 0.55), _scale(gd, 0.48), seed + 4, diagonal=True, bevel=True))
    put("wood",        _paint_wood(wd, _scale(wd, 1.25), _scale(wd, 0.58), seed + 5))
    put("leather",     _paint_leather(lt, _scale(lt, 1.32), _scale(lt, 0.48), seed + 6))
    put("glow",        _paint_glow(gc, gm, ge, seed + 7))
    put("glow_edge",   _paint_glow(_mix(gc, gm, 0.35), gm, _scale(ge, 0.7), seed + 8))
    put("dark_metal",  _paint_metal(dm, _mix(dm, [215, 225, 240], 0.28), _scale(dm, 0.42), seed + 9, diagonal=False, bevel=True))
    put("bone",        _paint_bone(bn, _mix(bn, [255, 252, 244], 0.42), _scale(bn, 0.58), seed + 10))
    put("cloth",       _paint_cloth(cl, _scale(cl, 1.28), _scale(cl, 0.52), seed + 11))
    put("string",      _paint_string(st, _scale(st, 1.22), _scale(st, 0.62), seed + 12))
    put("gem",         _paint_gem(gem_c, gem_m, gem_e, seed + 13))
    put("rune_metal",  _paint_rune_metal(dm, _scale(dm, 0.45), gc, gm, seed + 14))
    put("blade_edge",  _paint_blade_edge(b, b_hi, b_lo, seed + 15))
    put("wood_dark",   _paint_wood(wdd, _scale(wdd, 1.25), _scale(wdd, 0.55), seed + 16))

    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    Image.fromarray(img, "RGBA").save(out_path)

# ---------------------------------------------------------------------------
# 4 Armory Tier Palettes
# ---------------------------------------------------------------------------
ARMORY_PALETTES = {
    "iron": {
        "blade": [182, 188, 196], "blade_hi": [235, 240, 248], "blade_lo": [92, 98, 108],
        "trim": [108, 114, 124], "gold": [168, 146, 104],
        "wood": [126, 86, 52], "wood_dark": [78, 50, 30],
        "leather": [112, 68, 42], "cloth": [132, 48, 44],
        "glow_core": [205, 214, 226], "glow_mid": [155, 166, 182], "glow_edge": [96, 106, 120],
        "dark_metal": [72, 76, 84], "bone": [215, 206, 188], "string": [206, 196, 174],
        "gem_core": [175, 198, 220], "gem_mid": [115, 138, 165], "gem_edge": [64, 78, 96],
    },
    "steel": {
        "blade": [210, 220, 232], "blade_hi": [252, 254, 255], "blade_lo": [106, 118, 136],
        "trim": [84, 92, 106], "gold": [216, 180, 96],
        "wood": [92, 60, 40], "wood_dark": [54, 34, 24],
        "leather": [116, 44, 42], "cloth": [48, 66, 98],
        "glow_core": [228, 242, 255], "glow_mid": [162, 196, 232], "glow_edge": [88, 118, 158],
        "dark_metal": [58, 64, 76], "bone": [228, 220, 204], "string": [218, 212, 196],
        "gem_core": [212, 238, 255], "gem_mid": [122, 174, 228], "gem_edge": [52, 86, 138],
        "damascus": True,
    },
    "arcane": {
        "blade": [118, 166, 228], "blade_hi": [212, 242, 255], "blade_lo": [42, 68, 124],
        "trim": [64, 88, 148], "gold": [238, 196, 92],
        "wood": [146, 154, 176], "wood_dark": [74, 84, 118],
        "leather": [56, 52, 112], "cloth": [44, 88, 174],
        "glow_core": [220, 254, 255], "glow_mid": [62, 216, 255], "glow_edge": [22, 98, 210],
        "dark_metal": [40, 52, 92], "bone": [224, 232, 248], "string": [162, 234, 255],
        "gem_core": [230, 255, 255], "gem_mid": [54, 210, 255], "gem_edge": [18, 72, 176],
        "damascus": True,
    },
    "soulforged": {
        "blade": [116, 78, 156], "blade_hi": [232, 184, 255], "blade_lo": [34, 20, 58],
        "trim": [58, 40, 82], "gold": [234, 186, 116],
        "wood": [54, 36, 68], "wood_dark": [32, 20, 44],
        "leather": [68, 26, 54], "cloth": [148, 36, 118],
        "glow_core": [255, 224, 255], "glow_mid": [226, 72, 248], "glow_edge": [108, 18, 162],
        "dark_metal": [34, 24, 52], "bone": [228, 210, 232], "string": [242, 138, 255],
        "gem_core": [255, 232, 255], "gem_mid": [220, 62, 238], "gem_edge": [96, 14, 146],
        "damascus": True,
    },
}

# ---------------------------------------------------------------------------
# 24 Bespoke Legendary Palettes
# ---------------------------------------------------------------------------
LEGEND_PALETTES = {
    "stormcaller": {  # Lightning Katana
        "blade": [98, 154, 228], "blade_hi": [226, 248, 255], "blade_lo": [26, 46, 98],
        "trim": [44, 62, 108], "gold": [244, 204, 88],
        "wood": [36, 48, 84], "leather": [28, 62, 128], "cloth": [42, 122, 212],
        "glow_core": [235, 255, 255], "glow_mid": [64, 226, 255], "glow_edge": [20, 96, 218],
        "dark_metal": [28, 36, 64], "damascus": True,
    },
    "earthbreaker": {  # Titanic Tectonic Warhammer
        "blade": [92, 82, 74], "blade_hi": [174, 156, 134], "blade_lo": [38, 32, 28],
        "trim": [126, 92, 54], "gold": [228, 164, 62],
        "wood": [86, 52, 32], "leather": [72, 40, 26], "cloth": [168, 86, 30],
        "glow_core": [255, 244, 182], "glow_mid": [252, 154, 34], "glow_edge": [176, 54, 12],
        "dark_metal": [44, 38, 36], "damascus": True,
    },
    "bloodthirst": {  # Crimson Demon Battleaxe
        "blade": [146, 30, 38], "blade_hi": [246, 106, 94], "blade_lo": [46, 10, 16],
        "trim": [52, 32, 38], "gold": [214, 146, 78],
        "wood": [56, 22, 26], "leather": [88, 18, 24], "cloth": [164, 22, 34],
        "glow_core": [255, 212, 208], "glow_mid": [242, 38, 54], "glow_edge": [124, 8, 20],
        "dark_metal": [34, 20, 26], "bone": [226, 210, 192], "damascus": True,
    },
    "frostfang": {  # Crystalline Glacier Rapier
        "blade": [162, 224, 248], "blade_hi": [248, 254, 255], "blade_lo": [54, 118, 168],
        "trim": [196, 222, 242], "gold": [212, 232, 248],
        "wood": [76, 114, 152], "leather": [36, 74, 126], "cloth": [68, 156, 218],
        "glow_core": [245, 255, 255], "glow_mid": [112, 232, 255], "glow_edge": [34, 118, 204],
        "dark_metal": [52, 82, 118], "damascus": True,
    },
    "aegis_edge": {  # Gilded Paladin Longsword
        "blade": [224, 230, 240], "blade_hi": [255, 255, 252], "blade_lo": [118, 128, 148],
        "trim": [228, 188, 86], "gold": [250, 212, 98],
        "wood": [58, 76, 126], "leather": [42, 68, 134], "cloth": [48, 96, 198],
        "glow_core": [255, 254, 230], "glow_mid": [248, 214, 108], "glow_edge": [182, 128, 34],
        "dark_metal": [62, 74, 108], "damascus": True,
    },
    "dawnbreaker": {  # Radiant Solar Greatsword
        "blade": [244, 192, 84], "blade_hi": [255, 250, 206], "blade_lo": [146, 74, 22],
        "trim": [218, 142, 46], "gold": [255, 218, 102],
        "wood": [114, 38, 24], "leather": [138, 34, 26], "cloth": [202, 54, 28],
        "glow_core": [255, 254, 228], "glow_mid": [255, 178, 44], "glow_edge": [218, 68, 18],
        "dark_metal": [78, 42, 28], "damascus": True,
    },
    "gravewarden": {  # Bone-Iron Necrotic Halberd
        "blade": [98, 108, 106], "blade_hi": [174, 192, 184], "blade_lo": [34, 40, 42],
        "trim": [62, 72, 70], "gold": [158, 152, 114],
        "wood": [48, 46, 44], "leather": [42, 54, 46], "cloth": [36, 98, 74],
        "glow_core": [218, 255, 232], "glow_mid": [66, 232, 148], "glow_edge": [18, 112, 68],
        "dark_metal": [32, 36, 38], "bone": [228, 220, 196], "damascus": True,
    },
    "shadowfang": {  # Void-Obsidian Assassin Dagger
        "blade": [68, 44, 98], "blade_hi": [176, 126, 236], "blade_lo": [20, 12, 34],
        "trim": [46, 34, 68], "gold": [196, 158, 228],
        "wood": [30, 20, 44], "leather": [38, 22, 56], "cloth": [112, 32, 168],
        "glow_core": [248, 214, 255], "glow_mid": [186, 62, 252], "glow_edge": [82, 14, 142],
        "dark_metal": [22, 16, 34], "damascus": True,
    },
    "windpiercer": {  # Gale-Wing Emerald Longbow
        "blade": [188, 232, 224], "blade_hi": [244, 255, 252], "blade_lo": [72, 134, 128],
        "trim": [156, 206, 194], "gold": [232, 212, 134],
        "wood": [54, 124, 110], "leather": [42, 84, 78], "cloth": [78, 198, 172],
        "glow_core": [232, 255, 248], "glow_mid": [82, 242, 206], "glow_edge": [22, 134, 118],
        "dark_metal": [44, 78, 78], "string": [206, 255, 244],
    },
    "starfall": {  # Celestial Astral Longbow
        "blade": [116, 132, 214], "blade_hi": [228, 234, 255], "blade_lo": [34, 40, 96],
        "trim": [62, 70, 132], "gold": [250, 216, 114],
        "wood": [36, 42, 88], "leather": [48, 42, 98], "cloth": [78, 86, 184],
        "glow_core": [255, 252, 228], "glow_mid": [168, 194, 255], "glow_edge": [58, 76, 192],
        "dark_metal": [26, 30, 68], "string": [255, 238, 172],
    },
    "thunderstring": {  # Voltaic Storm Recurve Bow
        "blade": [118, 152, 198], "blade_hi": [224, 244, 255], "blade_lo": [44, 62, 96],
        "trim": [146, 118, 76], "gold": [242, 198, 82],
        "wood": [64, 72, 94], "leather": [54, 58, 82], "cloth": [52, 146, 226],
        "glow_core": [238, 255, 255], "glow_mid": [74, 222, 255], "glow_edge": [28, 98, 214],
        "dark_metal": [42, 48, 66], "string": [148, 244, 255],
    },
    "hydra": {  # Twin-Serpent Abyssal Bow
        "blade": [68, 156, 144], "blade_hi": [174, 242, 228], "blade_lo": [24, 68, 68],
        "trim": [46, 108, 102], "gold": [216, 186, 94],
        "wood": [34, 82, 76], "leather": [30, 64, 68], "cloth": [42, 156, 146],
        "glow_core": [222, 255, 242], "glow_mid": [54, 236, 186], "glow_edge": [14, 118, 98],
        "dark_metal": [24, 54, 58], "bone": [222, 228, 206], "string": [148, 242, 212],
    },
    "venomstring": {  # Chitin Toxic Hunter Bow
        "blade": [74, 134, 54], "blade_hi": [182, 244, 112], "blade_lo": [26, 54, 22],
        "trim": [58, 52, 46], "gold": [176, 192, 78],
        "wood": [44, 48, 36], "leather": [54, 44, 38], "cloth": [84, 174, 42],
        "glow_core": [234, 255, 184], "glow_mid": [126, 242, 46], "glow_edge": [38, 128, 16],
        "dark_metal": [34, 38, 32], "bone": [214, 210, 182], "string": [168, 246, 98],
    },
    "phoenix": {  # Solar Phoenix Wing Staff
        "blade": [238, 138, 42], "blade_hi": [255, 234, 138], "blade_lo": [132, 34, 16],
        "trim": [218, 156, 52], "gold": [252, 208, 84],
        "wood": [92, 34, 24], "leather": [126, 30, 22], "cloth": [218, 58, 24],
        "glow_core": [255, 250, 212], "glow_mid": [255, 132, 28], "glow_edge": [196, 28, 14],
        "dark_metal": [68, 28, 24],
    },
    "glacier": {  # Royal Frost Scepter
        "blade": [164, 224, 252], "blade_hi": [248, 254, 255], "blade_lo": [54, 114, 172],
        "trim": [198, 220, 242], "gold": [218, 236, 252],
        "wood": [68, 98, 146], "leather": [38, 66, 118], "cloth": [78, 162, 236],
        "glow_core": [246, 255, 255], "glow_mid": [108, 224, 255], "glow_edge": [28, 102, 204],
        "dark_metal": [48, 72, 112],
    },
    "stormlord": {  # Tesla Storm Rod
        "blade": [114, 146, 192], "blade_hi": [222, 242, 255], "blade_lo": [38, 56, 94],
        "trim": [182, 128, 66], "gold": [236, 186, 86],
        "wood": [48, 58, 86], "leather": [42, 52, 78], "cloth": [46, 128, 218],
        "glow_core": [236, 255, 255], "glow_mid": [66, 222, 255], "glow_edge": [24, 92, 212],
        "dark_metal": [36, 44, 68],
    },
    "lich": {  # Necromancer Phylactery Staff
        "blade": [88, 96, 98], "blade_hi": [174, 186, 182], "blade_lo": [28, 32, 36],
        "trim": [64, 56, 78], "gold": [168, 154, 118],
        "wood": [42, 36, 48], "leather": [44, 34, 54], "cloth": [78, 34, 112],
        "glow_core": [218, 255, 226], "glow_mid": [74, 236, 146], "glow_edge": [22, 118, 74],
        "dark_metal": [30, 28, 38], "bone": [232, 224, 200],
    },
    "gaia": {  # Ancient Living-Root Earth Staff
        "blade": [116, 178, 86], "blade_hi": [212, 248, 168], "blade_lo": [44, 88, 34],
        "trim": [124, 98, 64], "gold": [218, 186, 96],
        "wood": [104, 72, 42], "leather": [76, 54, 34], "cloth": [58, 148, 64],
        "glow_core": [226, 255, 216], "glow_mid": [74, 234, 108], "glow_edge": [20, 124, 52],
        "dark_metal": [62, 52, 40],
    },
    "archon": {  # High-Arcana Astrolabe Staff
        "blade": [132, 104, 218], "blade_hi": [234, 216, 255], "blade_lo": [44, 30, 106],
        "trim": [78, 56, 134], "gold": [248, 212, 108],
        "wood": [48, 36, 88], "leather": [64, 36, 112], "cloth": [104, 54, 198],
        "glow_core": [246, 236, 255], "glow_mid": [174, 98, 255], "glow_edge": [74, 28, 188],
        "dark_metal": [34, 26, 66],
    },
    "seraph": {  # Celestial Winged Healing Staff
        "blade": [244, 238, 222], "blade_hi": [255, 255, 248], "blade_lo": [168, 154, 126],
        "trim": [242, 206, 104], "gold": [255, 224, 118],
        "wood": [218, 206, 182], "leather": [196, 172, 124], "cloth": [242, 226, 176],
        "glow_core": [255, 255, 240], "glow_mid": [255, 232, 138], "glow_edge": [212, 158, 48],
        "dark_metal": [164, 142, 92], "bone": [248, 244, 234],
    },
    "peacemaker": {  # Ivory & Gold Arcane Revolver
        "blade": [214, 220, 228], "blade_hi": [252, 254, 255], "blade_lo": [98, 108, 124],
        "trim": [236, 194, 84], "gold": [252, 216, 104],
        "wood": [236, 228, 210], "wood_dark": [182, 170, 146], "leather": [146, 86, 48],
        "glow_core": [255, 252, 218], "glow_mid": [255, 204, 74], "glow_edge": [184, 114, 22],
        "dark_metal": [48, 56, 74], "bone": [246, 240, 226],
    },
    "dragons_roar": {  # Dragon-Jaw Double-Barrel Shotgun
        "blade": [158, 42, 34], "blade_hi": [244, 126, 78], "blade_lo": [58, 16, 16],
        "trim": [196, 142, 54], "gold": [242, 188, 72],
        "wood": [98, 44, 28], "wood_dark": [58, 24, 18], "leather": [112, 30, 24],
        "glow_core": [255, 246, 192], "glow_mid": [255, 122, 28], "glow_edge": [182, 26, 12],
        "dark_metal": [46, 30, 30], "bone": [226, 212, 184],
    },
    "widowmaker": {  # Obsidian & Crimson Rune Sniper Rifle
        "blade": [68, 72, 82], "blade_hi": [148, 156, 174], "blade_lo": [24, 26, 32],
        "trim": [48, 50, 58], "gold": [204, 164, 78],
        "wood": [42, 28, 34], "wood_dark": [26, 18, 22], "leather": [98, 22, 30],
        "glow_core": [255, 216, 220], "glow_mid": [244, 34, 58], "glow_edge": [126, 10, 24],
        "dark_metal": [26, 28, 34],
    },
    "thunderclap": {  # Bronze & Storm-Arcane Hand-Cannon
        "blade": [148, 118, 76], "blade_hi": [228, 194, 132], "blade_lo": [64, 48, 28],
        "trim": [96, 108, 126], "gold": [238, 192, 84],
        "wood": [86, 54, 34], "wood_dark": [52, 32, 20], "leather": [78, 48, 30],
        "glow_core": [234, 255, 255], "glow_mid": [66, 224, 255], "glow_edge": [22, 98, 214],
        "dark_metal": [44, 50, 64],
    },
}

BASE_GUN_PALETTES = {
    "gun_pistol": {
        "blade": [132, 138, 148], "blade_hi": [206, 214, 226], "blade_lo": [56, 60, 68],
        "trim": [86, 92, 102], "gold": [204, 168, 86],
        "wood": [116, 72, 42], "wood_dark": [72, 42, 24], "leather": [96, 58, 34],
        "glow_core": [238, 216, 148], "glow_mid": [204, 164, 76], "glow_edge": [126, 92, 34],
        "dark_metal": [48, 52, 60],
    },
    "gun_rifle": {
        "blade": [118, 124, 134], "blade_hi": [196, 204, 216], "blade_lo": [48, 52, 60],
        "trim": [78, 84, 94], "gold": [196, 162, 84],
        "wood": [108, 66, 38], "wood_dark": [66, 38, 22], "leather": [88, 52, 32],
        "glow_core": [196, 236, 255], "glow_mid": [96, 182, 238], "glow_edge": [38, 88, 148],
        "dark_metal": [44, 48, 56],
    },
    "gun_shotgun": {
        "blade": [104, 108, 118], "blade_hi": [182, 188, 200], "blade_lo": [42, 46, 52],
        "trim": [138, 106, 62], "gold": [210, 168, 78],
        "wood": [124, 74, 40], "wood_dark": [76, 42, 22], "leather": [102, 56, 32],
        "glow_core": [255, 220, 152], "glow_mid": [228, 132, 44], "glow_edge": [142, 54, 18],
        "dark_metal": [40, 44, 52],
    },
    "gun_cannon": {
        "blade": [84, 88, 98], "blade_hi": [156, 164, 178], "blade_lo": [34, 36, 44],
        "trim": [156, 122, 66], "gold": [216, 176, 82],
        "wood": [94, 58, 36], "wood_dark": [56, 34, 20], "leather": [82, 48, 28],
        "glow_core": [255, 232, 168], "glow_mid": [238, 146, 46], "glow_edge": [152, 62, 16],
        "dark_metal": [36, 40, 48],
    },
}

def generate_all_atlases(tex_items_dir):
    for i, (name, pal) in enumerate(ARMORY_PALETTES.items()):
        build_atlas(pal, os.path.join(tex_items_dir, f"arm_mat_{name}.png"), seed=100 + i * 31)
    for i, (name, pal) in enumerate(BASE_GUN_PALETTES.items()):
        build_atlas(pal, os.path.join(tex_items_dir, f"{name}_atlas.png"), seed=300 + i * 31)
    for i, (name, pal) in enumerate(LEGEND_PALETTES.items()):
        build_atlas(pal, os.path.join(tex_items_dir, f"legend_mat_{name}.png"), seed=500 + i * 31)
    print(f"Generated {len(ARMORY_PALETTES)} Armory + {len(BASE_GUN_PALETTES)} Gun + {len(LEGEND_PALETTES)} Legendary 128x128 atlases.")

if __name__ == "__main__":
    base = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "undyingarcana", "textures", "items"))
    generate_all_atlases(base)
