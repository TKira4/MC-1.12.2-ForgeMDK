"""
High-DPI (256x256, 4x logical UV density) Mythic Armor Texture + 3D Geometry + 64x64 Item Icon Generator
for UndyingArcana's 3 Endgame Mythic Armor Sets:
  - mythic_warrior : Titan's Bulwark (Obsidian-Crimson & Imperial Gold Sovereign Warlord)
  - mythic_ranger  : Windrunner (Twilight Emerald, Storm-Obsidian & Pale Silver-Gold Eclipse Hunter)
  - mythic_mage    : Archon's Vestments (Midnight Astral-Indigo, Starlight-Gold & Amethyst-Cyan Sovereign)

Outputs:
  1. textures/models/armor/mythic_{warrior,ranger,mage}_mythic_layer_{1,2}.png (256x256, 4x texels per MC UV unit)
  2. textures/items/mythic_{warrior,ranger,mage}_{helmet,chestplate,leggings,boots}.png (64x64 crisp RPG icons)
  3. java/com/imba/undyingarcana/MythicArmorGeometry.java (exact 3D ModelRenderer hierarchy + live cape/halo/crystal animation)
  4. tools/mythic_armor_spec.json (for real 3D software preview rendering!)
"""
import os
import json
import math
import numpy as np
from PIL import Image, ImageDraw

S = 4  # 4x supersampling: logical 64x64 MC UV -> 256x256 crisp PNG!


def _clamp(a):
    return np.clip(a, 0, 255).astype(np.uint8)


def _lerp(c1, c2, t):
    c1 = np.array(c1, dtype=np.float32)
    c2 = np.array(c2, dtype=np.float32)
    return c1 * (1.0 - t[..., None]) + c2 * t[..., None]


def _fill_rect_shaded(img, x, y, w, h, base, hi, lo, border=None, border_w=2, runes=None,
                      mode="plate", seed=1, alpha=255):
    """Paint a richly shaded high-DPI armor face directly into a 256x256 RGBA canvas."""
    if w <= 0 or h <= 0:
        return
    rng = np.random.RandomState(seed)
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    nx = xx / max(1.0, w - 1.0)
    ny = yy / max(1.0, h - 1.0)

    if mode == "plate":
        # Curved metallic plate highlight + brushed grain
        curve = np.sin(nx * math.pi) * 0.45 + (1.0 - ny) * 0.42 + 0.13
        grain = rng.uniform(-0.04, 0.04, (h, w)).astype(np.float32)
        t = np.clip(curve + grain, 0.0, 1.0)
    elif mode == "gold":
        diag = np.sin((nx * 0.7 + ny * 0.5) * math.pi) * 0.55 + (1.0 - ny) * 0.35 + 0.1
        t = np.clip(diag + rng.uniform(-0.03, 0.03, (h, w)).astype(np.float32), 0.0, 1.0)
    elif mode == "cloth":
        folds = np.sin(nx * math.pi * 3.0) * 0.22 + (1.0 - ny * 0.55) * 0.55 + 0.15
        weave = (((xx.astype(int) + yy.astype(int)) % 2) * 0.06 - 0.03)
        t = np.clip(folds + weave + rng.uniform(-0.025, 0.025, (h, w)).astype(np.float32), 0.0, 1.0)
    elif mode == "leather":
        strap = np.sin(ny * math.pi * 4.0) * 0.18 + np.sin(nx * math.pi) * 0.32 + 0.35
        t = np.clip(strap + rng.uniform(-0.05, 0.05, (h, w)).astype(np.float32), 0.0, 1.0)
    elif mode == "glow":
        d = np.sqrt((nx - 0.5) ** 2 + (ny - 0.5) ** 2) * 1.9
        t = np.clip(1.0 - d, 0.0, 1.0)
    elif mode == "bone":
        stri = np.sin(nx * 14.0) * 0.12 + (1.0 - ny * 0.4) * 0.5 + 0.25
        t = np.clip(stri + rng.uniform(-0.04, 0.04, (h, w)).astype(np.float32), 0.0, 1.0)
    else:
        t = np.full((h, w), 0.5, dtype=np.float32)

    col = np.where(t[..., None] > 0.5,
                   _lerp(base, hi, (t - 0.5) * 2.0),
                   _lerp(lo, base, t * 2.0))

    # Crisp 3D bevel rim
    if h >= 4 and w >= 4:
        col[0:2, :] = np.clip(col[0:2, :] * 0.65 + np.array(hi) * 0.45, 0, 255)
        col[h-2:h, :] = col[h-2:h, :] * 0.52
        col[:, 0:2] = np.clip(col[:, 0:2] * 0.72 + np.array(hi) * 0.32, 0, 255)
        col[:, w-2:w] = col[:, w-2:w] * 0.56

    if border is not None and border_w > 0 and w > border_w * 2 and h > border_w * 2:
        bw = border_w
        b_col = np.array(border, dtype=np.float32)
        b_hi = np.clip(b_col * 1.25, 0, 255)
        b_lo = b_col * 0.58
        col[0:bw, :] = b_hi
        col[h-bw:h, :] = b_lo
        col[:, 0:bw] = b_col
        col[:, w-bw:w] = b_lo
        # Dark recessed inner filigree shadow next to gold trim
        if w > bw * 2 + 2 and h > bw * 2 + 2:
            col[bw, bw:w-bw] *= 0.55
            col[h-bw-1, bw:w-bw] *= 0.55
            col[bw:h-bw, bw] *= 0.55
            col[bw:h-bw, w-bw-1] *= 0.55

    if runes is not None and w >= 12 and h >= 12:
        r_core, r_mid = np.array(runes[0], dtype=np.float32), np.array(runes[1], dtype=np.float32)
        cx, cy = w // 2, h // 2
        # Clean vertical glowing center rune channel + diamond center emblem
        col[3:h-3, max(0, cx-1):min(w, cx+1)] = r_mid
        for dy in range(-3, 4):
            span = max(0, 3 - abs(dy))
            if 0 <= cy + dy < h:
                col[cy + dy, max(0, cx-span):min(w, cx+span+1)] = r_mid
                if span >= 1:
                    col[cy + dy, max(0, cx-span+1):min(w, cx+span)] = r_core

    rgba = np.zeros((h, w, 4), dtype=np.uint8)
    rgba[:, :, :3] = _clamp(col)
    rgba[:, :, 3] = alpha
    img[y:y+h, x:x+w] = rgba


def paint_box_net(img, u, v, bw, bh, bd, pal, style="plate", seed=1):
    """Paint all 6 unfolded faces of an MC ModelBox(u, v, bw, bh, bd) at 4x resolution.
    Uses sleek dark metallic edge shading instead of clunky yellow outlines on every face;
    only selective crest/trim pieces receive gold filigree edges!"""
    style_map = {
        "plate":    (pal["plate"], pal["plate_hi"], pal["plate_lo"], None, 0, None, "plate"),
        "plate_g":  (pal["plate"], pal["plate_hi"], pal["plate_lo"], pal["gold"], 1, None, "plate"),
        "plate_r":  (pal["plate"], pal["plate_hi"], pal["plate_lo"], pal["gold"], 1, (pal["glow_hi"], pal["glow"]), "plate"),
        "dark":     (pal["dark"],  pal["dark_hi"],  pal["dark_lo"],  None, 0, None, "plate"),
        "gold":     (pal["gold"],  pal["gold_hi"],  pal["gold_lo"],  None, 0, None, "gold"),
        "cloth":    (pal["cloth"], pal["cloth_hi"], pal["cloth_lo"], None, 0, None, "cloth"),
        "cloth_r":  (pal["cloth"], pal["cloth_hi"], pal["cloth_lo"], pal["gold"], 1, (pal["glow_hi"], pal["glow"]), "cloth"),
        "leather":  (pal["leather"], pal["leather_hi"], pal["leather_lo"], None, 0, None, "leather"),
        "glow":     (pal["glow"],  pal["glow_hi"],  pal["glow_lo"],  None, 0, None, "glow"),
        "bone":     (pal["bone"],  pal["bone_hi"],  pal["bone_lo"],  None, 0, None, "bone"),
    }
    base, hi, lo, border, border_w, runes, mode = style_map[style]
    faces = [
        (u + bd, v, bw, bd, False, False),
        (u + bd + bw, v, bw, bd, False, False),
        (u, v + bd, bd, bh, False, False),
        (u + bd, v + bd, bw, bh, True, True),
        (u + bd + bw, v + bd, bd, bh, False, False),
        (u + 2 * bd + bw, v + bd, bw, bh, True, True),
    ]
    for idx, (fx, fy, fw, fh, allow_runes, allow_trim) in enumerate(faces):
        _fill_rect_shaded(
            img, int(fx * S), int(fy * S), int(fw * S), int(fh * S),
            base, hi, lo,
            border=border if (allow_trim and fw >= 3 and fh >= 3) else None,
            border_w=border_w,
            runes=runes if allow_runes else None,
            mode=mode, seed=seed + idx * 7,
        )


# ---------------------------------------------------------------------------
# Color Palettes for the 3 Mythic Armor Sets
# ---------------------------------------------------------------------------
MYTHIC_PALETTES = {
    "mythic_warrior": {
        "name": "Titan's Bulwark",
        "plate": [122, 24, 30], "plate_hi": [206, 62, 62], "plate_lo": [44, 8, 12],
        "dark": [42, 40, 48], "dark_hi": [92, 90, 104], "dark_lo": [18, 16, 22],
        "gold": [228, 178, 66], "gold_hi": [255, 242, 168], "gold_lo": [116, 76, 20],
        "cloth": [146, 22, 28], "cloth_hi": [212, 54, 52], "cloth_lo": [58, 8, 12],
        "leather": [74, 38, 28], "leather_hi": [118, 64, 46], "leather_lo": [34, 16, 12],
        "glow": [255, 148, 38], "glow_hi": [255, 248, 202], "glow_lo": [172, 46, 12],
        "bone": [228, 214, 188], "bone_hi": [252, 246, 230], "bone_lo": [126, 112, 92],
    },
    "mythic_ranger": {
        "name": "Windrunner",
        "plate": [34, 96, 74], "plate_hi": [84, 172, 134], "plate_lo": [14, 42, 34],
        "dark": [34, 46, 52], "dark_hi": [82, 108, 116], "dark_lo": [16, 22, 26],
        "gold": [224, 206, 124], "gold_hi": [255, 250, 208], "gold_lo": [118, 102, 52],
        "cloth": [26, 82, 64], "cloth_hi": [66, 148, 114], "cloth_lo": [10, 36, 28],
        "leather": [98, 62, 38], "leather_hi": [148, 98, 62], "leather_lo": [46, 28, 18],
        "glow": [66, 238, 198], "glow_hi": [226, 255, 248], "glow_lo": [18, 122, 102],
        "bone": [232, 236, 228], "bone_hi": [255, 255, 252], "bone_lo": [132, 142, 136],
    },
    "mythic_mage": {
        "name": "Archon's Vestments",
        "plate": [58, 34, 118], "plate_hi": [126, 86, 212], "plate_lo": [22, 12, 54],
        "dark": [28, 22, 58], "dark_hi": [74, 62, 128], "dark_lo": [12, 8, 28],
        "gold": [242, 198, 86], "gold_hi": [255, 246, 186], "gold_lo": [128, 88, 24],
        "cloth": [48, 28, 104], "cloth_hi": [104, 66, 188], "cloth_lo": [18, 10, 46],
        "leather": [64, 34, 92], "leather_hi": [112, 66, 148], "leather_lo": [28, 14, 44],
        "glow": [104, 226, 255], "glow_hi": [244, 252, 255], "glow_lo": [84, 52, 224],
        "bone": [236, 232, 248], "bone_hi": [255, 255, 255], "bone_lo": [138, 132, 168],
    },
    "mythic_assassin": {
        "name": "Shadow Sovereign",
        "plate": [38, 28, 56], "plate_hi": [88, 68, 124], "plate_lo": [14, 10, 24],
        "dark": [20, 18, 30], "dark_hi": [54, 48, 76], "dark_lo": [8, 6, 14],
        "gold": [188, 196, 218], "gold_hi": [244, 248, 255], "gold_lo": [88, 94, 118],
        "cloth": [48, 18, 72], "cloth_hi": [102, 42, 148], "cloth_lo": [18, 6, 28],
        "leather": [34, 26, 44], "leather_hi": [68, 52, 86], "leather_lo": [14, 10, 18],
        "glow": [192, 68, 255], "glow_hi": [250, 222, 255], "glow_lo": [92, 18, 168],
        "bone": [224, 226, 238], "bone_hi": [252, 252, 255], "bone_lo": [118, 122, 142],
    },
    "mythic_paladin": {
        "name": "Dawnforged Aegis",
        "plate": [216, 220, 232], "plate_hi": [252, 254, 255], "plate_lo": [118, 126, 148],
        "dark": [56, 62, 88], "dark_hi": [106, 116, 152], "dark_lo": [26, 30, 46],
        "gold": [244, 198, 78], "gold_hi": [255, 248, 186], "gold_lo": [146, 102, 24],
        "cloth": [196, 46, 58], "cloth_hi": [244, 102, 106], "cloth_lo": [92, 16, 26],
        "leather": [118, 74, 46], "leather_hi": [168, 114, 72], "leather_lo": [56, 32, 18],
        "glow": [112, 224, 255], "glow_hi": [252, 255, 255], "glow_lo": [34, 126, 218],
        "bone": [252, 248, 236], "bone_hi": [255, 255, 255], "bone_lo": [168, 160, 142],
    },
}


# ---------------------------------------------------------------------------
# Base Vanilla Armor UV Painting (0..64 x 0..32 at 4x = 256x128)
# ---------------------------------------------------------------------------
def paint_base_layer1(img, pal, path):
    """Paint high-detail 4x base armor layer 1 (HEAD, CHEST, ARMS, BOOTS)."""
    # 1. Head box (u=0, v=0, 8x8x8)
    paint_box_net(img, 0, 0, 8, 8, 8, pal, style="plate", seed=11)
    # Sculpted dark helmet visor opening + glowing sovereign eyes on Front face (x=8..16, y=8..16 logical -> 32..64, 32..64 px)!
    fx, fy = 8 * S, 8 * S
    # Dark obsidian visor recess
    _fill_rect_shaded(img, fx + 4, fy + 10, 24, 13, pal["dark"], pal["dark_hi"], pal["dark_lo"],
                      border=pal["gold"], border_w=2, mode="plate", seed=15)
    if path in ("mythic_warrior", "mythic_paladin"):
        # T-shaped gothic knight visor + twin blazing eyes
        _fill_rect_shaded(img, fx + 14, fy + 11, 4, 11, pal["gold"], pal["gold_hi"], pal["gold_lo"], mode="gold", seed=16)
        _fill_rect_shaded(img, fx + 7, fy + 14, 6, 3, pal["glow"], pal["glow_hi"], pal["glow_lo"], mode="glow", seed=17)
        _fill_rect_shaded(img, fx + 19, fy + 14, 6, 3, pal["glow"], pal["glow_hi"], pal["glow_lo"], mode="glow", seed=18)
        # Crown V-crest on brow
        _fill_rect_shaded(img, fx + 12, fy + 3, 8, 6, pal["gold"], pal["gold_hi"], pal["gold_lo"], mode="gold", seed=19)
    elif path in ("mythic_ranger", "mythic_assassin"):
        # Shadowed hood face opening + twin glowing eyes + cloth face mask
        _fill_rect_shaded(img, fx + 5, fy + 12, 22, 8, [14, 18, 22], [28, 36, 42], [6, 8, 10], mode="cloth", seed=20)
        _fill_rect_shaded(img, fx + 8, fy + 14, 5, 3, pal["glow"], pal["glow_hi"], pal["glow_lo"], mode="glow", seed=21)
        _fill_rect_shaded(img, fx + 19, fy + 14, 5, 3, pal["glow"], pal["glow_hi"], pal["glow_lo"], mode="glow", seed=22)
        _fill_rect_shaded(img, fx + 4, fy + 21, 24, 9, pal["cloth"], pal["cloth_hi"], pal["cloth_lo"],
                          border=pal["gold"], border_w=1, mode="cloth", seed=23)
    else:
        # Archon: regal open face under golden diadem + radiant astral brow jewel
        img[fy + 10:fy + 28, fx + 5:fx + 27, 3] = 0  # open face so player's face shows cleanly beneath crown!
        _fill_rect_shaded(img, fx + 2, fy + 2, 28, 7, pal["gold"], pal["gold_hi"], pal["gold_lo"], mode="gold", seed=24)
        _fill_rect_shaded(img, fx + 13, fy + 3, 6, 6, pal["glow"], pal["glow_hi"], pal["glow_lo"], mode="glow", seed=25)

    # 2. Body / Chestplate (u=16, v=16, 8x12x4) — continuous dark-fantasy armor / robe texture (no boxy grid!)
    paint_box_net(img, 16, 16, 8, 12, 4, pal, style="plate" if path in ("mythic_warrior", "mythic_paladin") else "cloth", seed=31)
    bx, by = 20 * S, 20 * S
    # Sculpted layered chest cuirass / robe V-neckline + glowing chest sigil
    _fill_rect_shaded(img, bx + 3, by + 3, 26, 18, pal["plate"], pal["plate_hi"], pal["plate_lo"],
                      border=pal["gold"], border_w=1, mode="plate", seed=33)
    _fill_rect_shaded(img, bx + 11, by + 6, 10, 10, pal["gold"], pal["gold_hi"], pal["gold_lo"], mode="gold", seed=34)
    _fill_rect_shaded(img, bx + 13, by + 8, 6, 6, pal["glow"], pal["glow_hi"], pal["glow_lo"], mode="glow", seed=35)
    # Waist belt & ornate buckle
    _fill_rect_shaded(img, bx, by + 34, 32, 7, pal["dark"], pal["dark_hi"], pal["dark_lo"], mode="leather", seed=36)
    _fill_rect_shaded(img, bx + 11, by + 33, 10, 9, pal["gold"], pal["gold_hi"], pal["gold_lo"], mode="gold", seed=37)
    _fill_rect_shaded(img, bx + 14, by + 36, 4, 3, pal["glow"], pal["glow_hi"], pal["glow_lo"], mode="glow", seed=38)
    # Back armor detail (x=32..40, y=20..32 logical)
    bkx, bky = 32 * S, 20 * S
    _fill_rect_shaded(img, bkx + 4, bky + 4, 24, 34, pal["dark"], pal["dark_hi"], pal["dark_lo"],
                      runes=(pal["glow_hi"], pal["glow"]), mode="plate", seed=39)

    # 3. Arms / Sleeves / Gauntlets (u=40, v=16, 4x12x4)
    paint_box_net(img, 40, 16, 4, 12, 4, pal, style="dark" if path in ("mythic_warrior", "mythic_paladin") else "cloth", seed=41)
    for ax in (40, 44, 48, 52):
        _fill_rect_shaded(img, ax * S, 26 * S, 4 * S, 5 * S, pal["plate"], pal["plate_hi"], pal["plate_lo"],
                          mode="plate", seed=42 + ax)
        _fill_rect_shaded(img, ax * S, 26 * S, 4 * S, 2, pal["gold"], pal["gold_hi"], pal["gold_lo"], mode="gold", seed=49 + ax)

    # 4. Boots (u=0, v=16, 4x12x4 — bottom half only for boots!)
    paint_box_net(img, 0, 16, 4, 12, 4, pal, style="dark", seed=51)
    img[16 * S:24 * S, 0:16 * S, 3] = 0
    for lx in (0, 4, 8, 12):
        _fill_rect_shaded(img, lx * S, 24 * S, 4 * S, 8 * S, pal["plate"], pal["plate_hi"], pal["plate_lo"],
                          mode="plate", seed=52 + lx)
        _fill_rect_shaded(img, lx * S, 24 * S, 4 * S, 2, pal["gold"], pal["gold_hi"], pal["gold_lo"], mode="gold", seed=57 + lx)
        _fill_rect_shaded(img, lx * S + 4, 27 * S, 8, 2, pal["glow"], pal["glow_hi"], pal["glow_lo"], mode="glow", seed=59 + lx)


def paint_base_layer2(img, pal, path):
    """Paint high-detail 4x base armor layer 2 (LEGS / GREAVES) with continuous plate/cloth shading."""
    paint_box_net(img, 16, 16, 8, 12, 4, pal, style="dark", seed=61)
    img[16 * S:26 * S, 16 * S:40 * S, 3] = 0
    for wx in (20, 32):
        _fill_rect_shaded(img, wx * S, 27 * S, 8 * S, 5 * S, pal["plate"], pal["plate_hi"], pal["plate_lo"],
                          mode="plate", seed=63 + wx)
    paint_box_net(img, 0, 16, 4, 12, 4, pal, style="dark" if path != "mythic_mage" else "cloth", seed=65)
    for lx in (0, 4, 8, 12):
        _fill_rect_shaded(img, lx * S, 20 * S, 4 * S, 5 * S, pal["plate"], pal["plate_hi"], pal["plate_lo"],
                          mode="plate", seed=67 + lx)
        _fill_rect_shaded(img, lx * S + 5, 25 * S, 6, 4, pal["gold"], pal["gold_hi"], pal["gold_lo"], mode="gold", seed=73 + lx)


# ---------------------------------------------------------------------------
# 3D Sculpted Mythic Armor Parts (ALL 4 SLOTS: HEAD, CHEST, LEGS, FEET!)
# Each part: dict(slot, parent, name, rx, ry, rz, px, py, pz, bx, by, bz, w, h, d, style, anim=None, mirror=False)
# Automatic UV shelf packer places every unique part cleanly inside (0..64, 32..64) with ZERO overlap!
# ---------------------------------------------------------------------------
def build_mythic_parts():
    specs = {}

    # =======================================================================
    # 1. TITAN'S BULWARK (mythic_warrior)
    # =======================================================================
    w_parts = []
    # --- HEAD: Sovereign Horned Greathelm + Visor Crown + Battle Plume ---
    # Crown brow crest + V-visor brow ridge
    w_parts.append(dict(slot="HEAD", parent="head", name="mw_brow", px=0, py=-7.6, pz=-4.7, bx=-4.5, by=-1.2, bz=-0.8, w=9, h=2, d=1, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    w_parts.append(dict(slot="HEAD", parent="head", name="mw_crest_base", px=0, py=-9.0, pz=0.0, bx=-1.0, by=-1.5, bz=-5.0, w=2, h=2, d=10, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    w_parts.append(dict(slot="HEAD", parent="head", name="mw_plume_top", px=0, py=-10.6, pz=0.8, bx=-0.8, by=-1.8, bz=-4.0, w=2, h=2, d=9, rx=-0.12, ry=0.0, rz=0.0, style="cloth"))
    w_parts.append(dict(slot="HEAD", parent="head", name="mw_plume_tail", px=0, py=-9.2, pz=5.2, bx=-1.0, by=0.0, bz=-0.5, w=2, h=6, d=2, rx=0.38, ry=0.0, rz=0.0, style="cloth", anim="plume"))
    # Sweeping seamlessly chained 3-segment curved dragon horns (parent -> child so zero gaps!)
    for sgn, tag in [(1, "L"), (-1, "R")]:
        w_parts.append(dict(slot="HEAD", parent="head", name=f"mw_horn1_{tag}", px=sgn*4.4, py=-6.8, pz=-0.8, bx=-1.0, by=-3.2, bz=-1.0, w=2, h=4, d=2, rx=-0.24, ry=0.0, rz=sgn*0.85, style="bone"))
        w_parts.append(dict(slot="HEAD", parent=f"mw_horn1_{tag}", name=f"mw_horn2_{tag}", px=0.0, py=-3.0, pz=0.0, bx=-0.8, by=-3.2, bz=-0.8, w=2, h=4, d=2, rx=-0.28, ry=0.0, rz=-sgn*0.42, style="gold"))
        w_parts.append(dict(slot="HEAD", parent=f"mw_horn2_{tag}", name=f"mw_horn3_{tag}", px=0.0, py=-3.0, pz=0.0, bx=-0.5, by=-2.6, bz=-0.5, w=1, h=3, d=1, rx=-0.24, ry=0.0, rz=-sgn*0.28, style="glow"))

    # --- CHEST: Sculpted Breastplate Relief, Sweeping Layered Dragon Pauldrons, Bracers & Split Animated Battle-Cape ---
    w_parts.append(dict(slot="CHEST", parent="body", name="mw_cuirass", px=0, py=0.4, pz=-2.6, bx=-4.2, by=0.0, bz=-0.8, w=8, h=7, d=1, rx=0.0, ry=0.0, rz=0.0, style="plate_r"))
    w_parts.append(dict(slot="CHEST", parent="body", name="mw_collar", px=0, py=-0.8, pz=0.2, bx=-4.8, by=-1.2, bz=-3.0, w=10, h=2, d=6, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    w_parts.append(dict(slot="CHEST", parent="body", name="mw_belt", px=0, py=9.6, pz=0.0, bx=-4.8, by=-0.5, bz=-2.8, w=10, h=2, d=6, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    # Broad Sweeping Layered Imperial Dragon Pauldrons (Right & Left Arms)
    for parent, sgn, tag in [("rightArm", -1, "R"), ("leftArm", 1, "L")]:
        x_in = -4.6 if sgn < 0 else -1.4
        w_parts.append(dict(slot="CHEST", parent=parent, name=f"mw_pauld_base_{tag}", px=0, py=-0.2, pz=0.0, bx=x_in, by=-3.4, bz=-3.4, w=6, h=4, d=7, rx=0.0, ry=0.0, rz=sgn*0.18, style="plate_g"))
        w_parts.append(dict(slot="CHEST", parent=f"mw_pauld_base_{tag}", name=f"mw_pauld_wing_{tag}", px=sgn*3.2, py=-2.2, pz=0.0, bx=-2.2 if sgn < 0 else -1.8, by=-1.6, bz=-3.2, w=4, h=2, d=6, rx=0.0, ry=0.0, rz=sgn*0.32, style="gold"))
        w_parts.append(dict(slot="CHEST", parent=f"mw_pauld_wing_{tag}", name=f"mw_pauld_fin_{tag}", px=sgn*1.6, py=-1.4, pz=0.0, bx=-0.6, by=-2.4, bz=-1.0, w=1, h=3, d=2, rx=-0.16, ry=0.0, rz=sgn*0.28, style="glow"))
        # Armored gauntlet bracer cuff
        w_parts.append(dict(slot="CHEST", parent=parent, name=f"mw_bracer_{tag}", px=0, py=5.4, pz=0.0, bx=-3.4 if sgn < 0 else -1.6, by=0.0, bz=-2.6, w=5, h=4, d=5, rx=0.0, ry=0.0, rz=0.0, style="dark"))
    # Split Animated Sovereign Battle-Cape (left & right flowing panels + gilded clasp)
    w_parts.append(dict(slot="CHEST", parent="body", name="mw_cape_L", px=2.2, py=0.4, pz=2.8, bx=-2.1, by=0.0, bz=0.0, w=4, h=14, d=1, rx=0.14, ry=0.0, rz=-0.05, style="cloth_r", anim="cape_l"))
    w_parts.append(dict(slot="CHEST", parent="body", name="mw_cape_R", px=-2.2, py=0.4, pz=2.8, bx=-2.1, by=0.0, bz=0.0, w=4, h=14, d=1, rx=0.14, ry=0.0, rz=0.05, style="cloth_r", anim="cape_r"))

    # --- LEGS (layer_2!): Hip Tasset Plates & Sculpted Knee Guards ---
    for parent, sgn, tag in [("rightLeg", -1, "R"), ("leftLeg", 1, "L")]:
        w_parts.append(dict(slot="LEGS", parent=parent, name=f"mw_tasset_{tag}", px=sgn*2.4, py=0.4, pz=0.0, bx=-0.6, by=0.0, bz=-2.6, w=1, h=6, d=5, rx=0.0, ry=0.0, rz=-sgn*0.18, style="plate"))
        w_parts.append(dict(slot="LEGS", parent=parent, name=f"mw_knee_{tag}", px=0.0, py=4.8, pz=-2.6, bx=-1.8, by=-1.2, bz=-0.8, w=4, h=3, d=1, rx=0.0, ry=0.0, rz=0.0, style="gold"))

    # --- FEET: Armored Sabatons & Winged Ankle Spurs ---
    for parent, sgn, tag in [("rightLeg", -1, "R"), ("leftLeg", 1, "L")]:
        w_parts.append(dict(slot="FEET", parent=parent, name=f"mw_toe_{tag}", px=0.0, py=10.0, pz=-3.0, bx=-2.0, by=-0.8, bz=-1.0, w=4, h=2, d=2, rx=0.0, ry=0.0, rz=0.0, style="gold"))
        w_parts.append(dict(slot="FEET", parent=parent, name=f"mw_spur_{tag}", px=sgn*2.5, py=9.0, pz=0.8, bx=-0.5, by=-1.5, bz=0.0, w=1, h=3, d=3, rx=0.25, ry=sgn*0.25, rz=0.0, style="gold"))

    specs["mythic_warrior"] = w_parts

    # =======================================================================
    # 2. WINDRUNNER (mythic_ranger)
    # =======================================================================
    r_parts = []
    # --- HEAD: Tapered Draped Stalker Cowl Hood + Swept Falcon Wing Ear-Crests ---
    r_parts.append(dict(slot="HEAD", parent="head", name="mr_hood_top", px=0, py=-8.6, pz=0.2, bx=-4.6, by=-1.2, bz=-5.0, w=9, h=2, d=10, rx=0.10, ry=0.0, rz=0.0, style="cloth"))
    r_parts.append(dict(slot="HEAD", parent="head", name="mr_hood_brow", px=0, py=-7.8, pz=-4.9, bx=-4.8, by=-1.0, bz=-0.8, w=10, h=2, d=1, rx=-0.22, ry=0.0, rz=0.0, style="plate_g"))
    r_parts.append(dict(slot="HEAD", parent="head", name="mr_hood_back", px=0, py=-4.2, pz=4.6, bx=-4.6, by=-4.4, bz=-0.5, w=9, h=9, d=2, rx=0.14, ry=0.0, rz=0.0, style="cloth"))
    r_parts.append(dict(slot="HEAD", parent="head", name="mr_hood_tip", px=0, py=-8.4, pz=5.4, bx=-2.2, by=-0.8, bz=0.0, w=4, h=3, d=5, rx=-0.42, ry=0.0, rz=0.0, style="cloth", anim="plume"))
    # Sweeping silver-emerald falcon wing-crests flanking the hood
    for sgn, tag in [(1, "L"), (-1, "R")]:
        r_parts.append(dict(slot="HEAD", parent="head", name=f"mr_wing1_{tag}", px=sgn*4.9, py=-6.4, pz=-0.8, bx=-0.5, by=-1.5, bz=0.0, w=1, h=3, d=5, rx=0.28, ry=sgn*0.26, rz=sgn*0.18, style="gold"))
        r_parts.append(dict(slot="HEAD", parent=f"mr_wing1_{tag}", name=f"mr_wing2_{tag}", px=0.0, py=-0.8, pz=4.2, bx=-0.4, by=-1.0, bz=0.0, w=1, h=2, d=4, rx=0.16, ry=sgn*0.08, rz=sgn*0.10, style="glow"))

    # --- CHEST: Draped Ranger Mantle, Asymmetric Hunter Pauldron, Fletched Quiver & Flowing Dual Scarves ---
    r_parts.append(dict(slot="CHEST", parent="body", name="mr_mantle", px=0, py=-0.6, pz=0.0, bx=-4.8, by=-0.8, bz=-3.0, w=10, h=3, d=6, rx=0.0, ry=0.0, rz=0.0, style="cloth"))
    # Asymmetric Master Hunter Shoulders (sleek feather-plate on bow-arm Left, leather strap guard on draw-arm Right)
    r_parts.append(dict(slot="CHEST", parent="leftArm", name="mr_pauld_L1", px=0.8, py=-0.8, pz=0.0, bx=-2.2, by=-3.0, bz=-3.2, w=6, h=4, d=6, rx=0.0, ry=0.0, rz=0.28, style="plate_g"))
    r_parts.append(dict(slot="CHEST", parent="leftArm", name="mr_pauld_L2", px=2.8, py=-2.2, pz=0.0, bx=-1.6, by=-1.5, bz=-3.4, w=4, h=2, d=7, rx=0.0, ry=0.0, rz=0.44, style="gold"))
    r_parts.append(dict(slot="CHEST", parent="rightArm", name="mr_pauld_R", px=-0.8, py=-0.6, pz=0.0, bx=-3.6, by=-2.4, bz=-2.8, w=5, h=3, d=6, rx=0.0, ry=0.0, rz=-0.18, style="leather"))
    # Detailed 3D Diagonal Leather Quiver + 3 Distinct Fletched Arrows!
    r_parts.append(dict(slot="CHEST", parent="body", name="mr_quiver", px=1.4, py=1.8, pz=3.4, bx=-1.8, by=-1.5, bz=-1.0, w=4, h=10, d=3, rx=0.06, ry=0.0, rz=-0.42, style="leather"))
    r_parts.append(dict(slot="CHEST", parent="mr_quiver", name="mr_qband", px=0.0, py=-1.4, pz=0.0, bx=-2.0, by=-0.5, bz=-1.2, w=4, h=2, d=3, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    for k, ax in enumerate((-1.0, 0.0, 1.0)):
        r_parts.append(dict(slot="CHEST", parent="mr_quiver", name=f"mr_arr_{k}", px=ax, py=-2.2, pz=0.0, bx=-0.4, by=-3.2, bz=-0.4, w=1, h=3, d=1, rx=0.0, ry=0.0, rz=0.0, style="glow" if k == 1 else "bone"))
    # Animated Flowing Twin Hunter Scarf Tails
    r_parts.append(dict(slot="CHEST", parent="body", name="mr_scarf_L", px=2.6, py=0.8, pz=2.8, bx=-1.2, by=0.0, bz=0.0, w=2, h=13, d=1, rx=0.18, ry=0.0, rz=-0.12, style="cloth_r", anim="cape_l"))
    r_parts.append(dict(slot="CHEST", parent="body", name="mr_scarf_R", px=-2.6, py=0.8, pz=2.8, bx=-1.2, by=0.0, bz=0.0, w=2, h=13, d=1, rx=0.18, ry=0.0, rz=0.12, style="cloth_r", anim="cape_r"))

    # --- LEGS (layer_2!): Hunter Thigh Pouches & Armored Knees ---
    for parent, sgn, tag in [("rightLeg", -1, "R"), ("leftLeg", 1, "L")]:
        r_parts.append(dict(slot="LEGS", parent=parent, name=f"mr_pouch_{tag}", px=sgn*2.4, py=1.6, pz=0.2, bx=-0.8, by=-1.2, bz=-1.6, w=2, h=4, d=3, rx=0.0, ry=0.0, rz=0.0, style="leather"))
        r_parts.append(dict(slot="LEGS", parent=parent, name=f"mr_knee_{tag}", px=0.0, py=5.0, pz=-2.4, bx=-1.5, by=-1.0, bz=-0.6, w=3, h=2, d=1, rx=0.0, ry=0.0, rz=0.0, style="gold"))

    # --- FEET: Gale-Winged Ranger Boots ---
    for parent, sgn, tag in [("rightLeg", -1, "R"), ("leftLeg", 1, "L")]:
        r_parts.append(dict(slot="FEET", parent=parent, name=f"mr_bwing_{tag}", px=sgn*2.5, py=8.4, pz=0.6, bx=-0.4, by=-1.8, bz=0.0, w=1, h=3, d=4, rx=0.35, ry=sgn*0.28, rz=0.0, style="glow"))

    specs["mythic_ranger"] = r_parts

    # =======================================================================
    # 3. ARCHON'S VESTMENTS (mythic_mage)
    # =======================================================================
    m_parts = []
    # --- HEAD: Celestial Horned Sovereign Diadem + Living Rotating Octagonal Astral Rune Halo! ---
    m_parts.append(dict(slot="HEAD", parent="head", name="mm_circlet", px=0, py=-8.2, pz=0.0, bx=-4.8, by=-1.0, bz=-4.8, w=10, h=2, d=10, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    m_parts.append(dict(slot="HEAD", parent="head", name="mm_spire_C", px=0, py=-10.2, pz=-4.7, bx=-1.0, by=-2.8, bz=-0.6, w=2, h=4, d=1, rx=-0.12, ry=0.0, rz=0.0, style="gold"))
    m_parts.append(dict(slot="HEAD", parent="head", name="mm_gem_C", px=0, py=-10.0, pz=-5.1, bx=-0.8, by=-1.4, bz=-0.4, w=2, h=2, d=1, rx=0.0, ry=0.0, rz=0.0, style="glow"))
    for sgn, tag in [(1, "L"), (-1, "R")]:
        m_parts.append(dict(slot="HEAD", parent="head", name=f"mm_spire_{tag}", px=sgn*3.8, py=-9.6, pz=-4.2, bx=-0.6, by=-2.4, bz=-0.6, w=1, h=3, d=1, rx=-0.16, ry=0.0, rz=sgn*0.36, style="gold"))
        m_parts.append(dict(slot="HEAD", parent="head", name=f"mm_twing_{tag}", px=sgn*4.8, py=-6.6, pz=-0.2, bx=-0.4, by=-2.0, bz=0.0, w=1, h=4, d=4, rx=0.22, ry=sgn*0.24, rz=0.0, style="gold"))
    # Living Rotating Octagonal Celestial Halo suspended majestically ABOVE & BEHIND the crown!
    m_parts.append(dict(slot="HEAD", parent="head", name="mm_halo_hub", px=0, py=-10.6, pz=5.4, bx=-0.8, by=-0.8, bz=-0.4, w=2, h=2, d=1, rx=0.0, ry=0.0, rz=0.0, style="glow", anim="halo"))
    for idx in range(8):
        ang = idx * (math.pi / 4.0)
        hx = math.cos(ang) * 6.2
        hy = math.sin(ang) * 6.2
        m_parts.append(dict(slot="HEAD", parent="mm_halo_hub", name=f"mm_halo_{idx}",
                            px=round(hx, 2), py=round(hy, 2), pz=0.0,
                            bx=-2.0, by=-0.5, bz=-0.4, w=4, h=1, d=1,
                            rx=0.0, ry=0.0, rz=round(ang + math.pi / 2.0, 4),
                            style="gold" if idx % 2 == 0 else "glow"))
    # 4 golden cardinal star-rays projecting outward from the halo!
    for idx in range(4):
        ang = idx * (math.pi / 2.0)
        hx = math.cos(ang) * 7.8
        hy = math.sin(ang) * 7.8
        m_parts.append(dict(slot="HEAD", parent="mm_halo_hub", name=f"mm_ray_{idx}",
                            px=round(hx, 2), py=round(hy, 2), pz=0.0,
                            bx=-0.5, by=-1.2, bz=-0.4, w=1, h=2, d=1,
                            rx=0.0, ry=0.0, rz=round(ang + math.pi / 2.0, 4),
                            style="gold"))

    # --- CHEST: Dramatic Swept-Up High-Arcana Collar, Gilded Shoulder Mantles, Levitating Faceted Crystal Obelisks & Coattails ---
    m_parts.append(dict(slot="CHEST", parent="body", name="mm_collar_B", px=0, py=-0.8, pz=2.8, bx=-5.2, by=-4.6, bz=-0.6, w=10, h=5, d=1, rx=-0.34, ry=0.0, rz=0.0, style="plate_r"))
    m_parts.append(dict(slot="CHEST", parent="body", name="mm_collar_L", px=4.8, py=-0.8, pz=0.8, bx=-0.6, by=-4.2, bz=-2.4, w=1, h=4, d=5, rx=0.0, ry=-0.18, rz=0.32, style="gold"))
    m_parts.append(dict(slot="CHEST", parent="body", name="mm_collar_R", px=-4.8, py=-0.8, pz=0.8, bx=-0.6, by=-4.2, bz=-2.4, w=1, h=4, d=5, rx=0.0, ry=0.18, rz=-0.32, style="gold"))
    m_parts.append(dict(slot="CHEST", parent="body", name="mm_stole", px=0, py=0.4, pz=-2.6, bx=-2.2, by=0.0, bz=-0.5, w=4, h=10, d=1, rx=0.0, ry=0.0, rz=0.0, style="cloth_r"))
    for parent, sgn, tag in [("rightArm", -1, "R"), ("leftArm", 1, "L")]:
        x_in = -4.4 if sgn < 0 else -1.6
        m_parts.append(dict(slot="CHEST", parent=parent, name=f"mm_mantle_{tag}", px=0, py=-0.4, pz=0.0, bx=x_in, by=-3.2, bz=-3.2, w=6, h=3, d=6, rx=0.0, ry=0.0, rz=sgn*0.24, style="plate_g"))
        # Slender levitating tapered arcane crystal obelisk hovering cleanly outside & above the shoulder!
        m_parts.append(dict(slot="CHEST", parent=parent, name=f"mm_shard_{tag}", px=sgn*4.2, py=-5.8, pz=0.0, bx=-0.75, by=-2.4, bz=-0.75, w=2, h=5, d=2, rx=0.0, ry=0.7854, rz=sgn*0.14, style="glow", anim=f"crystal_{tag.lower()}"))
        m_parts.append(dict(slot="CHEST", parent=f"mm_shard_{tag}", name=f"mm_shard_cap_{tag}", px=0.0, py=0.0, pz=0.0, bx=-1.1, by=-0.5, bz=-1.1, w=2, h=1, d=2, rx=0.0, ry=0.0, rz=0.0, style="gold"))
        m_parts.append(dict(slot="CHEST", parent=parent, name=f"mm_cuff_{tag}", px=0, py=6.4, pz=0.0, bx=-3.6 if sgn < 0 else -1.4, by=0.0, bz=-2.6, w=5, h=3, d=5, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    # Split Animated Arcane Coattails
    m_parts.append(dict(slot="CHEST", parent="body", name="mm_coat_L", px=2.2, py=9.4, pz=2.4, bx=-2.1, by=0.0, bz=-0.4, w=4, h=9, d=1, rx=0.14, ry=0.0, rz=-0.06, style="cloth_r", anim="cape_l"))
    m_parts.append(dict(slot="CHEST", parent="body", name="mm_coat_R", px=-2.2, py=9.4, pz=2.4, bx=-2.1, by=0.0, bz=-0.4, w=4, h=9, d=1, rx=0.14, ry=0.0, rz=0.06, style="cloth_r", anim="cape_r"))

    # --- LEGS (layer_2!): Ceremonial Arcane Side Coat Panels & Front Sash ---
    for parent, sgn, tag in [("rightLeg", -1, "R"), ("leftLeg", 1, "L")]:
        m_parts.append(dict(slot="LEGS", parent=parent, name=f"mm_panel_{tag}", px=sgn*2.4, py=0.2, pz=0.0, bx=-0.5, by=0.0, bz=-2.4, w=1, h=7, d=5, rx=0.0, ry=0.0, rz=-sgn*0.14, style="cloth_r"))

    # --- FEET: Gilded Starstep Arcane Boots ---
    for parent, sgn, tag in [("rightLeg", -1, "R"), ("leftLeg", 1, "L")]:
        m_parts.append(dict(slot="FEET", parent=parent, name=f"mm_anklet_{tag}", px=0.0, py=8.2, pz=0.0, bx=-2.6, by=-0.6, bz=-2.6, w=5, h=2, d=5, rx=0.0, ry=0.0, rz=0.0, style="gold"))

    specs["mythic_mage"] = m_parts

    # =======================================================================
    # 4. SHADOW SOVEREIGN (mythic_assassin)
    # =======================================================================
    a_parts = []
    # HEAD: Razor-Cowl Shadow Hood + Swept Phantom Blades + Floating Shadow Ribbon
    a_parts.append(dict(slot="HEAD", parent="head", name="ma_hood_top", px=0, py=-8.6, pz=0.2, bx=-4.6, by=-1.2, bz=-5.0, w=9, h=2, d=10, rx=0.12, ry=0.0, rz=0.0, style="cloth"))
    a_parts.append(dict(slot="HEAD", parent="head", name="ma_brow", px=0, py=-7.8, pz=-4.9, bx=-4.6, by=-1.0, bz=-0.8, w=9, h=2, d=1, rx=-0.26, ry=0.0, rz=0.0, style="dark"))
    a_parts.append(dict(slot="HEAD", parent="head", name="ma_hood_back", px=0, py=-4.2, pz=4.6, bx=-4.6, by=-4.4, bz=-0.5, w=9, h=9, d=2, rx=0.14, ry=0.0, rz=0.0, style="cloth"))
    a_parts.append(dict(slot="HEAD", parent="head", name="ma_tail", px=0, py=-8.4, pz=5.4, bx=-1.6, by=-0.6, bz=0.0, w=3, h=2, d=6, rx=-0.38, ry=0.0, rz=0.0, style="glow", anim="plume"))
    for sgn, tag in [(1, "L"), (-1, "R")]:
        a_parts.append(dict(slot="HEAD", parent="head", name=f"ma_fang_{tag}", px=sgn*4.8, py=-6.6, pz=-1.2, bx=-0.5, by=-1.2, bz=0.0, w=1, h=2, d=6, rx=0.35, ry=sgn*0.28, rz=sgn*0.18, style="gold"))
    # CHEST: High Ninja Scarf Collar + Razor Shoulder Blades + Twin Animated Shadow Cloaks + Wrist Blades
    a_parts.append(dict(slot="CHEST", parent="body", name="ma_scarf_col", px=0, py=-0.6, pz=0.0, bx=-4.8, by=-1.6, bz=-3.1, w=10, h=3, d=6, rx=0.0, ry=0.0, rz=0.0, style="cloth_r"))
    for parent, sgn, tag in [("rightArm", -1, "R"), ("leftArm", 1, "L")]:
        x_in = -4.2 if sgn < 0 else -1.8
        a_parts.append(dict(slot="CHEST", parent=parent, name=f"ma_pauld_{tag}", px=0, py=-0.4, pz=0.0, bx=x_in, by=-3.0, bz=-3.0, w=6, h=3, d=6, rx=0.0, ry=0.0, rz=sgn*0.26, style="plate_g"))
        a_parts.append(dict(slot="CHEST", parent=f"ma_pauld_{tag}", name=f"ma_blade_{tag}", px=sgn*2.8, py=-1.8, pz=0.0, bx=-0.5, by=-3.0, bz=-1.0, w=1, h=4, d=2, rx=-0.28, ry=0.0, rz=sgn*0.42, style="glow"))
        a_parts.append(dict(slot="CHEST", parent=parent, name=f"ma_wblade_{tag}", px=sgn*2.4, py=7.0, pz=0.0, bx=-0.4, by=-1.0, bz=-3.6, w=1, h=2, d=5, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    a_parts.append(dict(slot="CHEST", parent="body", name="ma_cloak_L", px=2.2, py=0.4, pz=2.8, bx=-1.8, by=0.0, bz=0.0, w=3, h=15, d=1, rx=0.16, ry=0.0, rz=-0.10, style="cloth_r", anim="cape_l"))
    a_parts.append(dict(slot="CHEST", parent="body", name="ma_cloak_R", px=-2.2, py=0.4, pz=2.8, bx=-1.8, by=0.0, bz=0.0, w=3, h=15, d=1, rx=0.16, ry=0.0, rz=0.10, style="cloth_r", anim="cape_r"))
    # LEGS & FEET: Thigh Kunai Holsters + Silent Shadow Greaves
    for parent, sgn, tag in [("rightLeg", -1, "R"), ("leftLeg", 1, "L")]:
        a_parts.append(dict(slot="LEGS", parent=parent, name=f"ma_holst_{tag}", px=sgn*2.4, py=1.4, pz=0.0, bx=-0.6, by=-1.0, bz=-1.6, w=1, h=5, d=3, rx=0.0, ry=0.0, rz=-sgn*0.10, style="gold"))
        a_parts.append(dict(slot="FEET", parent=parent, name=f"ma_spur_{tag}", px=sgn*2.4, py=8.6, pz=0.6, bx=-0.4, by=-1.4, bz=0.0, w=1, h=2, d=4, rx=0.38, ry=sgn*0.25, rz=0.0, style="glow"))
    specs["mythic_assassin"] = a_parts

    # =======================================================================
    # 5. DAWNFORGED AEGIS (mythic_paladin)
    # =======================================================================
    p_parts = []
    # HEAD: Winged Seraphic Greathelm + Radiant Halo Crown + Flowing Crimson-Gold Plume
    p_parts.append(dict(slot="HEAD", parent="head", name="mp_brow", px=0, py=-7.8, pz=-4.7, bx=-4.6, by=-1.2, bz=-0.8, w=9, h=2, d=1, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    p_parts.append(dict(slot="HEAD", parent="head", name="mp_crest", px=0, py=-9.2, pz=0.0, bx=-1.0, by=-1.6, bz=-5.0, w=2, h=2, d=10, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    p_parts.append(dict(slot="HEAD", parent="head", name="mp_plume", px=0, py=-9.4, pz=5.0, bx=-1.2, by=0.0, bz=-0.5, w=2, h=7, d=2, rx=0.35, ry=0.0, rz=0.0, style="cloth", anim="plume"))
    for sgn, tag in [(1, "L"), (-1, "R")]:
        p_parts.append(dict(slot="HEAD", parent="head", name=f"mp_hwing1_{tag}", px=sgn*4.6, py=-6.4, pz=-0.4, bx=-0.5, by=-3.2, bz=-0.5, w=1, h=4, d=5, rx=0.22, ry=sgn*0.28, rz=sgn*0.35, style="gold"))
        p_parts.append(dict(slot="HEAD", parent=f"mp_hwing1_{tag}", name=f"mp_hwing2_{tag}", px=0.0, py=-2.4, pz=2.0, bx=-0.4, by=-2.4, bz=-0.5, w=1, h=3, d=4, rx=0.18, ry=sgn*0.14, rz=sgn*0.20, style="glow"))
    # Radiant Floating Halo behind Paladin Helm
    p_parts.append(dict(slot="HEAD", parent="head", name="mp_halo_hub", px=0, py=-10.6, pz=5.4, bx=-0.8, by=-0.8, bz=-0.4, w=2, h=2, d=1, rx=0.0, ry=0.0, rz=0.0, style="glow", anim="halo"))
    for idx in range(6):
        ang = idx * (math.pi / 3.0)
        p_parts.append(dict(slot="HEAD", parent="mp_halo_hub", name=f"mp_halo_{idx}",
                            px=round(math.cos(ang) * 5.6, 2), py=round(math.sin(ang) * 5.6, 2), pz=0.0,
                            bx=-2.2, by=-0.5, bz=-0.4, w=4, h=1, d=1,
                            rx=0.0, ry=0.0, rz=round(ang + math.pi / 2.0, 4), style="gold"))
    # CHEST: Heavy Radiant Cuirass + Winged Dawn Pauldrons + Split Royal Paladin Cape
    p_parts.append(dict(slot="CHEST", parent="body", name="mp_cuirass", px=0, py=0.4, pz=-2.6, bx=-4.4, by=0.0, bz=-0.8, w=9, h=8, d=1, rx=0.0, ry=0.0, rz=0.0, style="plate_g"))
    p_parts.append(dict(slot="CHEST", parent="body", name="mp_collar", px=0, py=-0.8, pz=0.2, bx=-5.0, by=-1.4, bz=-3.0, w=10, h=2, d=6, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    p_parts.append(dict(slot="CHEST", parent="body", name="mp_belt", px=0, py=9.6, pz=0.0, bx=-4.8, by=-0.5, bz=-2.8, w=10, h=2, d=6, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    for parent, sgn, tag in [("rightArm", -1, "R"), ("leftArm", 1, "L")]:
        x_in = -4.6 if sgn < 0 else -1.4
        p_parts.append(dict(slot="CHEST", parent=parent, name=f"mp_pauld_{tag}", px=0, py=-0.2, pz=0.0, bx=x_in, by=-3.4, bz=-3.4, w=6, h=4, d=7, rx=0.0, ry=0.0, rz=sgn*0.20, style="plate_g"))
        p_parts.append(dict(slot="CHEST", parent=f"mp_pauld_{tag}", name=f"mp_pwing_{tag}", px=sgn*3.0, py=-2.4, pz=0.0, bx=-1.6, by=-2.8, bz=-2.8, w=3, h=3, d=6, rx=0.0, ry=0.0, rz=sgn*0.36, style="gold"))
        p_parts.append(dict(slot="CHEST", parent=parent, name=f"mp_bracer_{tag}", px=0, py=5.4, pz=0.0, bx=-3.4 if sgn < 0 else -1.6, by=0.0, bz=-2.6, w=5, h=4, d=5, rx=0.0, ry=0.0, rz=0.0, style="gold"))
    p_parts.append(dict(slot="CHEST", parent="body", name="mp_cape_L", px=2.2, py=0.4, pz=2.8, bx=-2.1, by=0.0, bz=0.0, w=4, h=14, d=1, rx=0.14, ry=0.0, rz=-0.05, style="cloth_r", anim="cape_l"))
    p_parts.append(dict(slot="CHEST", parent="body", name="mp_cape_R", px=-2.2, py=0.4, pz=2.8, bx=-2.1, by=0.0, bz=0.0, w=4, h=14, d=1, rx=0.14, ry=0.0, rz=0.05, style="cloth_r", anim="cape_r"))
    # LEGS & FEET: Cathedral Tassets + Winged Golden Sabatons
    for parent, sgn, tag in [("rightLeg", -1, "R"), ("leftLeg", 1, "L")]:
        p_parts.append(dict(slot="LEGS", parent=parent, name=f"mp_tasset_{tag}", px=sgn*2.4, py=0.4, pz=0.0, bx=-0.6, by=0.0, bz=-2.6, w=1, h=6, d=5, rx=0.0, ry=0.0, rz=-sgn*0.18, style="gold"))
        p_parts.append(dict(slot="LEGS", parent=parent, name=f"mp_knee_{tag}", px=0.0, py=4.8, pz=-2.6, bx=-1.8, by=-1.2, bz=-0.8, w=4, h=3, d=1, rx=0.0, ry=0.0, rz=0.0, style="gold"))
        p_parts.append(dict(slot="FEET", parent=parent, name=f"mp_toe_{tag}", px=0.0, py=10.0, pz=-3.0, bx=-2.0, by=-0.8, bz=-1.0, w=4, h=2, d=2, rx=0.0, ry=0.0, rz=0.0, style="gold"))
        p_parts.append(dict(slot="FEET", parent=parent, name=f"mp_spur_{tag}", px=sgn*2.5, py=8.8, pz=0.8, bx=-0.5, by=-1.6, bz=0.0, w=1, h=3, d=4, rx=0.25, ry=sgn*0.25, rz=0.0, style="glow"))
    specs["mythic_paladin"] = p_parts

    return specs


def pack_part_uvs(parts, layer_slots):
    """
    Shelf-pack all parts belonging to layer_slots into logical UV (0..128, 32..128).
    Parts sharing the same (w, h, d, style) cleanly reuse the same UV tile.
    """
    cache = {}
    cur_x, cur_y, row_h = 0, 32, 0
    for p in parts:
        if p["slot"] not in layer_slots:
            continue
        key = (p["w"], p["h"], p["d"], p["style"])
        if key in cache:
            p["u"], p["v"] = cache[key]
            continue
        uw = 2 * p["d"] + 2 * p["w"]
        uh = p["d"] + p["h"]
        if cur_x + uw > 128:
            cur_x = 0
            cur_y += row_h
            row_h = 0
        if cur_y + uh > 128:
            raise RuntimeError(f"UV atlas overflow packing {p['name']} ({uw}x{uh}) at ({cur_x},{cur_y})")
        p["u"], p["v"] = cur_x, cur_y
        cache[key] = (cur_x, cur_y)
        cur_x += uw
        row_h = max(row_h, uh)
    return cache


# ---------------------------------------------------------------------------
# Crisp 64x64 Dark-Fantasy RPG Item Icon Generator (12 Mythic Armor Icons!)
# ---------------------------------------------------------------------------
def _draw_rpg_armor_icon(pal, path, slot, out_path):
    """Render a crisp, shadowed, gold-filigreed 64x64 RPG inventory icon for each Mythic armor piece."""
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    dr = ImageDraw.Draw(im)

    plate = tuple(pal["plate"]) + (255,)
    plate_hi = tuple(pal["plate_hi"]) + (255,)
    plate_lo = tuple(pal["plate_lo"]) + (255,)
    dark = tuple(pal["dark"]) + (255,)
    gold = tuple(pal["gold"]) + (255,)
    gold_hi = tuple(pal["gold_hi"]) + (255,)
    gold_lo = tuple(pal["gold_lo"]) + (255,)
    glow = tuple(pal["glow"]) + (255,)
    glow_hi = tuple(pal["glow_hi"]) + (255,)
    bone = tuple(pal["bone"]) + (255,)
    cloth = tuple(pal["cloth"]) + (255,)
    outline = (16, 12, 20, 255)

    def poly(pts, fill, edge=outline):
        dr.polygon(pts, fill=fill, outline=edge)

    if slot == "helmet":
        if path in ("mythic_warrior", "mythic_paladin"):
            # Sweeping horns / seraphic helm wings
            poly([(14, 28), (5, 16), (8, 8), (15, 14), (20, 22)], bone if path == "mythic_warrior" else gold)
            poly([(50, 28), (59, 16), (56, 8), (49, 14), (44, 22)], bone if path == "mythic_warrior" else gold)
            poly([(8, 8), (11, 5), (14, 12)], glow)
            poly([(56, 8), (53, 5), (50, 12)], glow)
            # Crown plume
            poly([(28, 6), (36, 6), (38, 18), (26, 18)], cloth)
            poly([(30, 8), (34, 8), (35, 18), (29, 18)], gold)
            # Greathelm dome + cheek plates
            poly([(18, 22), (32, 14), (46, 22), (48, 48), (38, 56), (26, 56), (16, 48)], plate)
            poly([(21, 24), (32, 17), (43, 24), (42, 34), (22, 34)], plate_hi, None)
            # Gold brow crown & T-visor
            poly([(17, 26), (32, 20), (47, 26), (45, 32), (32, 27), (19, 32)], gold)
            poly([(21, 33), (43, 33), (41, 47), (32, 52), (23, 47)], dark)
            poly([(30, 31), (34, 31), (34, 53), (30, 53)], gold)
            dr.rectangle([23, 36, 29, 40], fill=glow)
            dr.rectangle([35, 36, 41, 40], fill=glow)
            dr.rectangle([25, 37, 27, 39], fill=glow_hi)
            dr.rectangle([37, 37, 39, 39], fill=glow_hi)
        elif path in ("mythic_ranger", "mythic_assassin"):
            # Falcon wing-crests flanking cowl
            poly([(12, 26), (4, 14), (16, 18), (20, 28)], gold)
            poly([(52, 26), (60, 14), (48, 18), (44, 28)], gold)
            poly([(6, 15), (14, 19), (15, 22)], glow, None)
            poly([(58, 15), (50, 19), (49, 22)], glow, None)
            # Deep draped hunter cowl hood
            poly([(15, 24), (32, 9), (49, 24), (52, 50), (32, 56), (12, 50)], cloth)
            poly([(20, 24), (32, 13), (44, 24), (45, 48), (32, 52), (19, 48)], plate, gold)
            # Shadowed face + glowing gale eyes + silver mask
            poly([(22, 27), (42, 27), (41, 44), (32, 48), (23, 44)], dark)
            dr.rectangle([24, 33, 29, 37], fill=glow)
            dr.rectangle([35, 33, 40, 37], fill=glow)
            dr.rectangle([26, 34, 28, 36], fill=glow_hi)
            dr.rectangle([36, 34, 38, 36], fill=glow_hi)
            poly([(21, 42), (32, 47), (43, 42), (40, 52), (32, 55), (24, 52)], plate_hi, gold)
        else:
            # Radiant Astral Halo behind crown
            dr.ellipse([8, 6, 56, 42], outline=gold, width=3)
            dr.ellipse([11, 9, 53, 39], outline=glow, width=2)
            # Regal pointed Archon Crown Diadem
            poly([(14, 32), (18, 18), (25, 26), (32, 10), (39, 26), (46, 18), (50, 32), (48, 48), (16, 48)], gold)
            poly([(18, 34), (46, 34), (44, 46), (20, 46)], plate, gold_lo)
            poly([(32, 18), (37, 27), (32, 36), (27, 27)], glow)
            poly([(32, 22), (34, 27), (32, 32), (30, 27)], glow_hi, None)

    elif slot == "chestplate":
        # Sweeping pauldrons
        poly([(4, 20), (18, 10), (24, 22), (16, 32), (6, 28)], plate, gold)
        poly([(60, 20), (46, 10), (40, 22), (48, 32), (58, 28)], plate, gold)
        poly([(6, 17), (16, 11), (18, 16), (9, 22)], gold_hi, outline)
        poly([(58, 17), (48, 11), (46, 16), (55, 22)], gold_hi, outline)
        # Sculpted cuirass torso
        poly([(16, 16), (25, 16), (32, 22), (39, 16), (48, 16), (46, 52), (32, 58), (18, 52)], plate)
        poly([(20, 20), (44, 20), (42, 40), (32, 46), (22, 40)], plate_hi, gold)
        # Belt & glowing chest core emblem
        dr.rectangle([19, 44, 45, 50], fill=dark, outline=gold)
        poly([(32, 24), (39, 31), (32, 39), (25, 31)], gold)
        poly([(32, 27), (36, 31), (32, 36), (28, 31)], glow)
        dr.rectangle([31, 30, 33, 33], fill=glow_hi)
        if path == "mythic_mage":
            # High arcane collar + floating shoulder shards
            poly([(19, 16), (14, 6), (26, 12)], plate, gold)
            poly([(45, 16), (50, 6), (38, 12)], plate, gold)
            poly([(10, 6), (13, 12), (10, 17), (7, 12)], glow)
            poly([(54, 6), (57, 12), (54, 17), (51, 12)], glow)
        elif path == "mythic_ranger":
            # Fletched arrows peeking over shoulder
            poly([(44, 6), (49, 4), (47, 16), (42, 16)], glow)
            poly([(49, 9), (54, 7), (51, 18), (47, 17)], bone)

    elif slot == "leggings":
        # Ornate waist belt + tassets + armored greaves
        poly([(14, 10), (50, 10), (48, 22), (16, 22)], gold)
        poly([(28, 12), (36, 12), (36, 20), (28, 20)], glow)
        poly([(14, 22), (30, 22), (28, 56), (14, 56)], plate, outline)
        poly([(34, 22), (50, 22), (50, 56), (36, 56)], plate, outline)
        # Side tassets & armored knee caps
        poly([(10, 22), (18, 22), (16, 38), (11, 35)], gold)
        poly([(46, 22), (54, 22), (53, 35), (48, 38)], gold)
        poly([(16, 34), (27, 34), (26, 44), (17, 44)], gold)
        poly([(37, 34), (48, 34), (47, 44), (38, 44)], gold)
        dr.rectangle([20, 37, 23, 41], fill=glow)
        dr.rectangle([41, 37, 44, 41], fill=glow)

    else:  # boots — cleanly mirrored left & right armored boots side by side!
        for flip in (1, -1):
            bx = 8
            pts = [(bx + 4, 16), (bx + 18, 16), (bx + 18, 44), (bx + 22, 48), (bx + 22, 56), (bx, 56), (bx, 46), (bx + 4, 42)]
            if flip < 0:
                pts = [(64 - x, y) for (x, y) in pts]
            poly(pts, plate)
            # Gold cuff & glowing rune band
            cx = (bx + 4) if flip > 0 else (64 - (bx + 18))
            dr.rectangle([cx, 16, cx + 14, 23], fill=gold, outline=outline)
            dr.rectangle([cx + 4, 27, cx + 10, 32], fill=glow)
            wing = [(bx + 2, 26), (bx - 5, 19), (bx - 2, 32), (bx + 4, 34)]
            if flip < 0:
                wing = [(64 - x, y) for (x, y) in wing]
            poly(wing, gold_hi if path != "mythic_ranger" else glow)

    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    im.save(out_path)


def emit_java_helper(specs, java_path):
    """Emit MythicArmorGeometry.java with exact UV-packed sculpted parts & live smooth animations."""
    lines = [
        "package com.imba.undyingarcana;",
        "",
        "import net.minecraft.client.model.ModelBiped;",
        "import net.minecraft.client.model.ModelRenderer;",
        "import net.minecraft.entity.Entity;",
        "import net.minecraft.inventory.EntityEquipmentSlot;",
        "import net.minecraft.util.math.MathHelper;",
        "import net.minecraftforge.fml.relauncher.Side;",
        "import net.minecraftforge.fml.relauncher.SideOnly;",
        "",
        "/** Sculpted 3D Mythic Armor geometry (all 4 slots) & live cloak/halo/crystal animation. Generated by tools/gen_mythic_armor.py. */",
        "@SideOnly(Side.CLIENT)",
        "final class MythicArmorGeometry {",
        "    private MythicArmorGeometry() {}",
        "",
        "    static final class AnimRefs {",
        "        ModelRenderer capeL, capeR, plume, halo, crystalL, crystalR;",
        "    }",
        "",
        "    static boolean isMythic(String path) {",
        "        return \"mythic_warrior\".equals(path) || \"mythic_ranger\".equals(path) || \"mythic_mage\".equals(path) || \"mythic_assassin\".equals(path) || \"mythic_paladin\".equals(path);",
        "    }",
        "",
        "    static AnimRefs build(ModelBiped m, String path, EntityEquipmentSlot slot) {",
        "        AnimRefs a = new AnimRefs();",
        "        java.util.Map<String, ModelRenderer> byName = new java.util.HashMap<String, ModelRenderer>();",
        "        byName.put(\"head\", m.bipedHead);",
        "        byName.put(\"body\", m.bipedBody);",
        "        byName.put(\"rightArm\", m.bipedRightArm);",
        "        byName.put(\"leftArm\", m.bipedLeftArm);",
        "        byName.put(\"rightLeg\", m.bipedRightLeg);",
        "        byName.put(\"leftLeg\", m.bipedLeftLeg);",
    ]
    for path, parts in specs.items():
        by_slot = {}
        for p in parts:
            by_slot.setdefault(p["slot"], []).append(p)
        for slot_name, sparts in by_slot.items():
            lines.append(f"        if (\"{path}\".equals(path) && slot == EntityEquipmentSlot.{slot_name}) {{")
            for p in sparts:
                vn = p["name"]
                lines.append(f"            ModelRenderer {vn} = new ModelRenderer(m, {p['u']}, {p['v']});")
                lines.append(f"            {vn}.setRotationPoint({p['px']:.2f}f, {p['py']:.2f}f, {p['pz']:.2f}f);")
                lines.append(f"            {vn}.addBox({p['bx']:.2f}f, {p['by']:.2f}f, {p['bz']:.2f}f, {p['w']}, {p['h']}, {p['d']}, 0.0f);")
                if abs(p["rx"]) > 1e-4:
                    lines.append(f"            {vn}.rotateAngleX = {p['rx']:.4f}f;")
                if abs(p["ry"]) > 1e-4:
                    lines.append(f"            {vn}.rotateAngleY = {p['ry']:.4f}f;")
                if abs(p["rz"]) > 1e-4:
                    lines.append(f"            {vn}.rotateAngleZ = {p['rz']:.4f}f;")
                lines.append(f"            byName.get(\"{p['parent']}\").addChild({vn});")
                lines.append(f"            byName.put(\"{vn}\", {vn});")
                anim = p.get("anim")
                if anim == "cape_l":
                    lines.append(f"            a.capeL = {vn};")
                elif anim == "cape_r":
                    lines.append(f"            a.capeR = {vn};")
                elif anim == "plume":
                    lines.append(f"            a.plume = {vn};")
                elif anim == "halo":
                    lines.append(f"            a.halo = {vn};")
                elif anim == "crystal_l":
                    lines.append(f"            a.crystalL = {vn};")
                elif anim == "crystal_r":
                    lines.append(f"            a.crystalR = {vn};")
            lines.append("        }")
    lines += [
        "        return a;",
        "    }",
        "",
        "    static void animate(AnimRefs a, float limbSwing, float limbSwingAmount, float ageInTicks, Entity entity) {",
        "        if (a == null) return;",
        "        float move = Math.min(1.0f, limbSwingAmount);",
        "        float sprint = entity != null && entity.isSprinting() ? 1.0f : 0.0f;",
        "        float sway = MathHelper.sin(ageInTicks * 0.09f) * 0.045f;",
        "        float flutter = MathHelper.sin(limbSwing * 0.7f) * 0.08f * move;",
        "        if (a.capeL != null) {",
        "            a.capeL.rotateAngleX = 0.14f + move * 0.34f + sprint * 0.24f + sway + flutter;",
        "            a.capeL.rotateAngleZ = -0.06f - move * 0.05f;",
        "        }",
        "        if (a.capeR != null) {",
        "            a.capeR.rotateAngleX = 0.14f + move * 0.34f + sprint * 0.24f + sway - flutter;",
        "            a.capeR.rotateAngleZ = 0.06f + move * 0.05f;",
        "        }",
        "        if (a.plume != null) {",
        "            a.plume.rotateAngleX = 0.34f + move * 0.22f + sway * 1.4f;",
        "        }",
        "        if (a.halo != null) {",
        "            a.halo.rotateAngleZ = ageInTicks * 0.022f;",
        "            a.halo.rotationPointY = -10.6f + MathHelper.sin(ageInTicks * 0.08f) * 0.32f;",
        "        }",
        "        if (a.crystalL != null) {",
        "            a.crystalL.rotationPointY = -5.8f + MathHelper.sin(ageInTicks * 0.11f) * 0.45f;",
        "            a.crystalL.rotateAngleY = ageInTicks * 0.05f;",
        "        }",
        "        if (a.crystalR != null) {",
        "            a.crystalR.rotationPointY = -5.8f + MathHelper.sin(ageInTicks * 0.11f + 3.1416f) * 0.45f;",
        "            a.crystalR.rotateAngleY = -ageInTicks * 0.05f;",
        "        }",
        "    }",
        "}",
        "",
    ]
    with open(java_path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))
    print(f"Wrote {java_path} ({len(lines)} lines)")


def main():
    repo = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
    armor_tex_dir = os.path.join(repo, "src", "main", "resources", "assets", "undyingarcana", "textures", "models", "armor")
    item_tex_dir = os.path.join(repo, "src", "main", "resources", "assets", "undyingarcana", "textures", "items")
    java_path = os.path.join(repo, "src", "main", "java", "com", "imba", "undyingarcana", "MythicArmorGeometry.java")
    spec_out = os.path.join(repo, "tools", "mythic_armor_spec.json")

    specs = build_mythic_parts()
    for p_idx, (path, parts) in enumerate(specs.items()):
        pal = MYTHIC_PALETTES[path]
        # Layer 1: HEAD + CHEST + FEET (128x128 logical UV -> 512x512 crisp 4x high-DPI PNG!)
        l1 = np.zeros((128 * S, 128 * S, 4), dtype=np.uint8)
        paint_base_layer1(l1, pal, path)
        pack_part_uvs(parts, {"HEAD", "CHEST", "FEET"})
        painted = set()
        for k, part in enumerate(parts):
            if part["slot"] in {"HEAD", "CHEST", "FEET"}:
                uvk = (part["u"], part["v"], part["w"], part["h"], part["d"])
                if uvk not in painted:
                    paint_box_net(l1, part["u"], part["v"], part["w"], part["h"], part["d"], pal, style=part["style"], seed=200 + p_idx * 100 + k)
                    painted.add(uvk)
        Image.fromarray(l1, "RGBA").save(os.path.join(armor_tex_dir, f"{path}_mythic_layer_1.png"))

        # Layer 2: LEGS (128x128 logical UV -> 512x512 crisp 4x high-DPI PNG!)
        l2 = np.zeros((128 * S, 128 * S, 4), dtype=np.uint8)
        paint_base_layer2(l2, pal, path)
        pack_part_uvs(parts, {"LEGS"})
        painted2 = set()
        for k, part in enumerate(parts):
            if part["slot"] == "LEGS":
                uvk = (part["u"], part["v"], part["w"], part["h"], part["d"])
                if uvk not in painted2:
                    paint_box_net(l2, part["u"], part["v"], part["w"], part["h"], part["d"], pal, style=part["style"], seed=500 + p_idx * 100 + k)
                    painted2.add(uvk)
        Image.fromarray(l2, "RGBA").save(os.path.join(armor_tex_dir, f"{path}_mythic_layer_2.png"))

        # 4 Crisp 64x64 RPG Item Icons per Mythic Set!
        for slot_name in ("helmet", "chestplate", "leggings", "boots"):
            _draw_rpg_armor_icon(pal, path, slot_name, os.path.join(item_tex_dir, f"{path}_{slot_name}.png"))

    emit_java_helper(specs, java_path)
    with open(spec_out, "w", encoding="utf-8") as f:
        json.dump(specs, f, indent=2)
    print("Generated 6x 256x256 Mythic Armor layer textures, 12x 64x64 RPG armor icons, and MythicArmorGeometry.java!")


if __name__ == "__main__":
    main()
