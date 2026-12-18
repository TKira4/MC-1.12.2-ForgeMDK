"""
Sculpted 3D JSON item model generator for UndyingArcana's 40 Armory weapon types (x4 tiers)
+ 4 Base Guns. Uses 128x128 shaded material atlases from weapon_atlas.py.

Orientation conventions (verified against MC 1.12.2 GlStateManager.quatToGlMatrix):
- Vertical weapons (swords, axes, polearms, bows, staves, etc.):
    +Y = up (pommel near Y=0..2, grip center at (8, 4, 8), blade/head upward)
    -X = front / cutting edge / arrow forward direction
    +X = spine / back / bowstring
     Z = left-right thickness centered at 8.0
    thirdperson_righthand rotation = [0, -90, +10] -> -X maps to -Z (forward!), +Y tilts 10 deg forward.
- Horizontal forward weapons (crossbow, repeater, guns, fist gauntlets/claws/wraps):
    -Z = forward (barrel / bolt / claws pointing straight forward!)
    +Y = up
     X = left-right centered at 8.0 (crossbow bow limbs span horizontally along X!)
    thirdperson_righthand rotation = [0, 0, 0] -> -Z is already straight forward!
"""
import os
import json
import math
from weapon_atlas import tile_uv, generate_all_atlases

VALID_ANGLES = (-45.0, -22.5, 0.0, 22.5, 45.0)
FACES = ("north", "south", "east", "west", "up", "down")


def _r(v):
    return round(float(v), 3)


def _snap_angle(deg):
    return min(VALID_ANGLES, key=lambda a: abs(a - deg))


class ModelBuilder:
    def __init__(self, tex_ref):
        self.tex_ref = tex_ref
        self.elements = []

    def box(self, x1, y1, z1, x2, y2, z2, mat="blade_light", rot=None, faces=None):
        """Add a 3D cuboid with optional MC-valid axis rotation (origin, axis, angle) and per-face materials."""
        lo = [max(-15.9, min(31.9, min(x1, x2))),
              max(-15.9, min(31.9, min(y1, y2))),
              max(-15.9, min(31.9, min(z1, z2)))]
        hi = [max(-15.9, min(31.9, max(x1, x2))),
              max(-15.9, min(31.9, max(y1, y2))),
              max(-15.9, min(31.9, max(z1, z2)))]
        for i in range(3):
            if hi[i] - lo[i] < 0.04:
                mid = (lo[i] + hi[i]) * 0.5
                lo[i], hi[i] = mid - 0.02, mid + 0.02
        face_dict = {}
        for f in FACES:
            fm = faces.get(f, mat) if faces else mat
            face_dict[f] = {"uv": tile_uv(fm), "texture": "#t"}
        el = {
            "from": [_r(lo[0]), _r(lo[1]), _r(lo[2])],
            "to": [_r(hi[0]), _r(hi[1]), _r(hi[2])],
            "faces": face_dict,
        }
        if rot is not None:
            origin, axis, angle = rot
            ang = _snap_angle(angle)
            if abs(ang) > 0.01:
                el["rotation"] = {
                    "origin": [_r(origin[0]), _r(origin[1]), _r(origin[2])],
                    "axis": axis,
                    "angle": ang,
                }
        self.elements.append(el)
        return self

    def cbox(self, cx, cy, cz, sx, sy, sz, mat="blade_light", rot=None, faces=None):
        """Centered box at (cx, cy, cz) with full dimensions (sx, sy, sz)."""
        return self.box(cx - sx * 0.5, cy - sy * 0.5, cz - sz * 0.5,
                        cx + sx * 0.5, cy + sy * 0.5, cz + sz * 0.5,
                        mat=mat, rot=rot, faces=faces)

    def sym_x(self, dx, y1, z1, sx, y2, z2, mat="metal_trim", angle_z=0.0, angle_y=0.0, origin_y=None, origin_z=8.0):
        """Add a symmetric pair mirrored around X=8."""
        oy = (y1 + y2) * 0.5 if origin_y is None else origin_y
        for sign in (-1, 1):
            cx = 8.0 + sign * dx
            rot = None
            if abs(angle_z) > 0.01:
                rot = ([8.0 + sign * (dx - sx * 0.35), oy, origin_z], "z", sign * angle_z)
            elif abs(angle_y) > 0.01:
                rot = ([8.0 + sign * (dx - sx * 0.35), oy, origin_z], "y", sign * angle_y)
            self.box(cx - sx * 0.5, y1, z1, cx + sx * 0.5, y2, z2, mat=mat, rot=rot)
        return self

    def build(self, display, overrides=None):
        data = {
            "ambientocclusion": False,
            "textures": {"t": self.tex_ref, "particle": self.tex_ref},
            "elements": self.elements,
            "display": display,
        }
        if overrides:
            data["overrides"] = overrides
        return data


# ---------------------------------------------------------------------------
# Display Transform Presets (mathematically aligned with MC 1.12.2 hand space)
# ---------------------------------------------------------------------------
def _vert_display(tp_scale=0.88, fp_scale=0.66, tp_ty=3.4, tp_tz=1.0,
                  fp_tx=1.2, fp_ty=3.2, fp_tz=1.1,
                  tp_rz=10, fp_rz=-16,
                  gui_scale=0.66, gui_tx=0.0, gui_ty=-1.6, gui_rot=(10, -24, -42)):
    return {
        "thirdperson_righthand": {"rotation": [0, -90, tp_rz], "translation": [0.0, tp_ty, tp_tz], "scale": [tp_scale]*3},
        "thirdperson_lefthand":  {"rotation": [0,  90, -tp_rz], "translation": [0.0, tp_ty, tp_tz], "scale": [tp_scale]*3},
        "firstperson_righthand": {"rotation": [0, -90, fp_rz], "translation": [fp_tx, fp_ty, fp_tz], "scale": [fp_scale]*3},
        "firstperson_lefthand":  {"rotation": [0,  90, -fp_rz], "translation": [fp_tx, fp_ty, fp_tz], "scale": [fp_scale]*3},
        "gui":    {"rotation": list(gui_rot), "translation": [gui_tx, gui_ty, 0.0], "scale": [gui_scale]*3},
        "ground": {"rotation": [0, 0, -45], "translation": [0.0, 3.0, 0.0], "scale": [0.48, 0.48, 0.48]},
        "fixed":  {"rotation": [0, 180, -45], "translation": [0.0, -1.0, 0.0], "scale": [0.72, 0.72, 0.72]},
    }


DISPLAY = {
    "sword_std":   _vert_display(tp_scale=0.90, fp_scale=0.68, tp_ty=3.4, tp_tz=1.0, gui_scale=0.68, gui_tx=0.5, gui_ty=-1.8),
    "greatsword":  _vert_display(tp_scale=1.02, fp_scale=0.72, tp_ty=4.2, tp_tz=1.2, gui_scale=0.52, gui_tx=0.8, gui_ty=-2.4),
    "katana":      _vert_display(tp_scale=0.94, fp_scale=0.68, tp_ty=3.6, tp_tz=1.0, gui_scale=0.62, gui_tx=0.6, gui_ty=-2.0),
    "rapier":      _vert_display(tp_scale=0.92, fp_scale=0.68, tp_ty=3.6, tp_tz=1.0, gui_scale=0.64, gui_tx=0.6, gui_ty=-1.8),
    "dagger":      _vert_display(tp_scale=0.76, fp_scale=0.58, tp_ty=2.6, tp_tz=0.8, gui_scale=0.92, gui_tx=0.0, gui_ty=-0.6),
    "dagger_pair": _vert_display(tp_scale=0.82, fp_scale=0.60, tp_ty=2.8, tp_tz=0.9, gui_scale=0.84, gui_tx=0.2, gui_ty=-1.0),
    "heavy_1h":    _vert_display(tp_scale=0.92, fp_scale=0.66, tp_ty=3.6, tp_tz=1.0, gui_scale=0.68, gui_tx=0.6, gui_ty=-1.8),
    "polearm":     _vert_display(tp_scale=1.02, fp_scale=0.68, tp_ty=2.2, tp_tz=1.0, tp_rz=8, fp_rz=-12, gui_scale=0.45, gui_tx=0.3, gui_ty=-0.8),
    "lance":       _vert_display(tp_scale=1.05, fp_scale=0.72, tp_ty=1.8, tp_tz=1.2, tp_rz=14, fp_rz=-10, gui_scale=0.48, gui_tx=0.4, gui_ty=-1.2),
    "wand":        _vert_display(tp_scale=0.78, fp_scale=0.62, tp_ty=2.8, tp_tz=0.8, tp_rz=18, fp_rz=-12, gui_scale=0.86, gui_tx=0.2, gui_ty=-1.0),
    "chakram":     _vert_display(tp_scale=0.76, fp_scale=0.58, tp_ty=2.2, tp_tz=0.8, tp_rz=0, fp_rz=0, gui_scale=0.95, gui_tx=0.0, gui_ty=0.0, gui_rot=(12, -22, 0)),
    "bow": {
        "thirdperson_righthand": {"rotation": [0, -90, 0], "translation": [0.0, 0.2, 1.2], "scale": [0.92, 0.92, 0.92]},
        "thirdperson_lefthand":  {"rotation": [0,  90, 0], "translation": [0.0, 0.2, 1.2], "scale": [0.92, 0.92, 0.92]},
        "firstperson_righthand": {"rotation": [0, -90, 12], "translation": [1.2, 1.8, 1.1], "scale": [0.72, 0.72, 0.72]},
        "firstperson_lefthand":  {"rotation": [0,  90, -12], "translation": [1.2, 1.8, 1.1], "scale": [0.72, 0.72, 0.72]},
        "gui":    {"rotation": [8, -22, -38], "translation": [-0.4, 0.0, 0.0], "scale": [0.62, 0.62, 0.62]},
        "ground": {"rotation": [0, 0, -45], "translation": [0.0, 2.5, 0.0], "scale": [0.46, 0.46, 0.46]},
        "fixed":  {"rotation": [0, 180, -45], "translation": [0.0, 0.0, 0.0], "scale": [0.68, 0.68, 0.68]},
    },
    "longbow": {
        "thirdperson_righthand": {"rotation": [0, -90, 0], "translation": [0.0, 0.2, 1.2], "scale": [0.98, 0.98, 0.98]},
        "thirdperson_lefthand":  {"rotation": [0,  90, 0], "translation": [0.0, 0.2, 1.2], "scale": [0.98, 0.98, 0.98]},
        "firstperson_righthand": {"rotation": [0, -90, 12], "translation": [1.2, 1.8, 1.1], "scale": [0.70, 0.70, 0.70]},
        "firstperson_lefthand":  {"rotation": [0,  90, -12], "translation": [1.2, 1.8, 1.1], "scale": [0.70, 0.70, 0.70]},
        "gui":    {"rotation": [8, -22, -40], "translation": [-0.3, 0.0, 0.0], "scale": [0.48, 0.48, 0.48]},
        "ground": {"rotation": [0, 0, -45], "translation": [0.0, 2.5, 0.0], "scale": [0.42, 0.42, 0.42]},
        "fixed":  {"rotation": [0, 180, -45], "translation": [0.0, 0.0, 0.0], "scale": [0.58, 0.58, 0.58]},
    },
    "crossbow": {
        # Built facing -Z (NORTH) with horizontal bow prod along X!
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0.0, 0.5, -2.5], "scale": [0.86, 0.86, 0.86]},
        "thirdperson_lefthand":  {"rotation": [0, 0, 0], "translation": [0.0, 0.5, -2.5], "scale": [0.86, 0.86, 0.86]},
        "firstperson_righthand": {"rotation": [2, 0, 0], "translation": [0.5, 1.8, -1.0], "scale": [0.74, 0.74, 0.74]},
        "firstperson_lefthand":  {"rotation": [2, 0, 0], "translation": [0.5, 1.8, -1.0], "scale": [0.74, 0.74, 0.74]},
        "gui":    {"rotation": [32, -138, 0], "translation": [0.0, -0.4, 0.0], "scale": [0.74, 0.74, 0.74]},
        "ground": {"rotation": [0, 0, 0], "translation": [0.0, 2.5, 0.0], "scale": [0.50, 0.50, 0.50]},
        "fixed":  {"rotation": [0, 90, 0], "translation": [0.0, 0.0, 0.0], "scale": [0.75, 0.75, 0.75]},
    },
    "gun_pistol": {
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0.0, 2.2, -1.0], "scale": [0.84, 0.84, 0.84]},
        "thirdperson_lefthand":  {"rotation": [0, 0, 0], "translation": [0.0, 2.2, -1.0], "scale": [0.84, 0.84, 0.84]},
        "firstperson_righthand": {"rotation": [2, 0, 0], "translation": [1.0, 3.0, -0.5], "scale": [0.78, 0.78, 0.78]},
        "firstperson_lefthand":  {"rotation": [2, 0, 0], "translation": [1.0, 3.0, -0.5], "scale": [0.78, 0.78, 0.78]},
        "gui":    {"rotation": [16, -122, 0], "translation": [0.2, 0.4, 0.0], "scale": [1.05, 1.05, 1.05]},
        "ground": {"rotation": [0, 0, 0], "translation": [0.0, 2.5, 0.0], "scale": [0.52, 0.52, 0.52]},
        "fixed":  {"rotation": [0, 90, 0], "translation": [0.0, 0.0, 0.0], "scale": [0.95, 0.95, 0.95]},
    },
    "gun_long": {
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0.0, 1.8, -2.5], "scale": [0.90, 0.90, 0.90]},
        "thirdperson_lefthand":  {"rotation": [0, 0, 0], "translation": [0.0, 1.8, -2.5], "scale": [0.90, 0.90, 0.90]},
        "firstperson_righthand": {"rotation": [2, 0, 0], "translation": [0.8, 2.4, -1.6], "scale": [0.76, 0.76, 0.76]},
        "firstperson_lefthand":  {"rotation": [2, 0, 0], "translation": [0.8, 2.4, -1.6], "scale": [0.76, 0.76, 0.76]},
        "gui":    {"rotation": [18, -126, 0], "translation": [-0.3, 0.0, 0.0], "scale": [0.68, 0.68, 0.68]},
        "ground": {"rotation": [0, 0, 0], "translation": [0.0, 2.5, 0.0], "scale": [0.46, 0.46, 0.46]},
        "fixed":  {"rotation": [0, 90, 0], "translation": [0.0, 0.0, 0.0], "scale": [0.72, 0.72, 0.72]},
    },
    "gun_cannon": {
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0.0, 1.2, -2.0], "scale": [0.95, 0.95, 0.95]},
        "thirdperson_lefthand":  {"rotation": [0, 0, 0], "translation": [0.0, 1.2, -2.0], "scale": [0.95, 0.95, 0.95]},
        "firstperson_righthand": {"rotation": [2, 0, 0], "translation": [0.6, 1.8, -1.2], "scale": [0.76, 0.76, 0.76]},
        "firstperson_lefthand":  {"rotation": [2, 0, 0], "translation": [0.6, 1.8, -1.2], "scale": [0.76, 0.76, 0.76]},
        "gui":    {"rotation": [20, -128, 0], "translation": [-0.2, -0.3, 0.0], "scale": [0.72, 0.72, 0.72]},
        "ground": {"rotation": [0, 0, 0], "translation": [0.0, 2.5, 0.0], "scale": [0.48, 0.48, 0.48]},
        "fixed":  {"rotation": [0, 90, 0], "translation": [0.0, 0.0, 0.0], "scale": [0.74, 0.74, 0.74]},
    },
    "fist": {
        # Wraps directly over the fist, claws/knuckles pointing -Z forward!
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0.0, -0.6, 0.8], "scale": [0.88, 0.88, 0.88]},
        "thirdperson_lefthand":  {"rotation": [0, 0, 0], "translation": [0.0, -0.6, 0.8], "scale": [0.88, 0.88, 0.88]},
        "firstperson_righthand": {"rotation": [12, 18, -8], "translation": [0.8, 2.2, 0.5], "scale": [0.74, 0.74, 0.74]},
        "firstperson_lefthand":  {"rotation": [12, -18, 8], "translation": [0.8, 2.2, 0.5], "scale": [0.74, 0.74, 0.74]},
        "gui":    {"rotation": [24, -132, 0], "translation": [0.0, 0.0, 0.0], "scale": [0.98, 0.98, 0.98]},
        "ground": {"rotation": [0, 0, 0], "translation": [0.0, 2.5, 0.0], "scale": [0.55, 0.55, 0.55]},
        "fixed":  {"rotation": [0, 90, 0], "translation": [0.0, 0.0, 0.0], "scale": [0.90, 0.90, 0.90]},
    },
    "orb": {
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0.0, 2.2, -1.2], "scale": [0.72, 0.72, 0.72]},
        "thirdperson_lefthand":  {"rotation": [0, 0, 0], "translation": [0.0, 2.2, -1.2], "scale": [0.72, 0.72, 0.72]},
        "firstperson_righthand": {"rotation": [8, 25, 0], "translation": [1.0, 2.6, 0.5], "scale": [0.64, 0.64, 0.64]},
        "firstperson_lefthand":  {"rotation": [8, -25, 0], "translation": [1.0, 2.6, 0.5], "scale": [0.64, 0.64, 0.64]},
        "gui":    {"rotation": [22, -32, 0], "translation": [0.0, 0.0, 0.0], "scale": [1.02, 1.02, 1.02]},
        "ground": {"rotation": [0, 0, 0], "translation": [0.0, 3.0, 0.0], "scale": [0.52, 0.52, 0.52]},
        "fixed":  {"rotation": [0, 0, 0], "translation": [0.0, 0.0, 0.0], "scale": [0.90, 0.90, 0.90]},
    },
}


# ---------------------------------------------------------------------------
# Reusable Sculpting Helpers (tapered beveled blades, hilts, sockets, crystals)
# ---------------------------------------------------------------------------
def add_grip(m, y1, y2, w=1.2, d=1.2, mat="leather", pommel_mat="metal_trim", ring_mat="gold", tier=0):
    m.cbox(8.0, (y1 + y2) * 0.5, 8.0, w, y2 - y1, d, mat=mat)
    # Grip wrap rings
    mid = (y1 + y2) * 0.5
    m.cbox(8.0, y1 + 0.4, 8.0, w + 0.28, 0.5, d + 0.28, mat=pommel_mat)
    m.cbox(8.0, y2 - 0.35, 8.0, w + 0.28, 0.5, d + 0.28, mat=pommel_mat)
    if tier >= 2:
        m.cbox(8.0, mid, 8.0, w + 0.22, 0.45, d + 0.22, mat=ring_mat)
    # Sculpted beveled pommel
    m.cbox(8.0, y1 - 0.55, 8.0, w + 0.65, 1.0, d + 0.65, mat=pommel_mat)
    m.cbox(8.0, y1 - 1.15, 8.0, w + 0.15, 0.55, d + 0.15, mat=ring_mat if tier >= 1 else pommel_mat)
    if tier >= 2:
        m.cbox(8.0, y1 - 0.55, 8.0, 0.65, 0.65, d + 0.85, mat="gem", rot=([8.0, y1 - 0.55, 8.0], "z", 45))


def add_double_blade(m, y0, y_tip, width=2.2, thick=0.55, fuller=True, tier=0, rune_core=False):
    """Tapered beveled double-edged sword blade centered at X=8, Z=8."""
    length = y_tip - y0
    segs = 4
    for i in range(segs):
        t0 = i / segs
        t1 = (i + 1) / segs
        ya = y0 + length * (t0 * 0.84)
        yb = y0 + length * (t1 * 0.84)
        # Taper slightly toward tip
        w = width * (1.0 - 0.22 * t0)
        th = thick * (1.0 - 0.18 * t0)
        # Outer razor edge plate (thin)
        m.box(8.0 - w * 0.5, ya, 8.0 - th * 0.45, 8.0 + w * 0.5, yb, 8.0 + th * 0.45,
              mat="blade_edge", faces={"north": "blade_light", "south": "blade_light", "west": "blade_edge", "east": "blade_edge"})
        # Raised central ridge / bevel
        m.box(8.0 - w * 0.28, ya, 8.0 - th * 0.72, 8.0 + w * 0.28, yb, 8.0 + th * 0.72, mat="blade_light")
    if fuller:
        f_mat = "glow" if (rune_core or tier >= 3) else ("rune_metal" if tier == 2 else "blade_dark")
        m.box(8.0 - width * 0.13, y0 + 0.6, 8.0 - thick * 0.82,
              8.0 + width * 0.13, y0 + length * 0.64, 8.0 + thick * 0.82, mat=f_mat)
    # Tapered diamond sword point (3 stepped converging plates)
    yp0 = y0 + length * 0.84
    rem = y_tip - yp0
    for k, (wf, hf0, hf1) in enumerate([(0.64, 0.0, 0.40), (0.42, 0.40, 0.74), (0.20, 0.74, 1.0)]):
        w = width * wf
        th = thick * (0.65 - k * 0.15)
        m.box(8.0 - w * 0.5, yp0 + rem * hf0, 8.0 - th * 0.5,
              8.0 + w * 0.5, yp0 + rem * hf1, 8.0 + th * 0.5, mat="blade_edge")


def add_pole_shaft(m, y1, y2, r=0.58, mat="wood", band_mat="metal_trim", tier=0):
    m.box(8.0 - r, y1, 8.0 - r, 8.0 + r, y2, 8.0 + r, mat=mat)
    # Lower leather grip wrap around hand (Y=2..7.5)
    m.box(8.0 - r - 0.14, 1.8, 8.0 - r - 0.14, 8.0 + r + 0.14, 7.6, 8.0 + r + 0.14, mat="leather")
    # Decorative metal collars + butt counterweight
    m.box(8.0 - r - 0.22, y1 - 0.8, 8.0 - r - 0.22, 8.0 + r + 0.22, y1 + 1.0, 8.0 + r + 0.22, mat=band_mat)
    m.box(8.0 - r * 0.7, y1 - 1.9, 8.0 - r * 0.7, 8.0 + r * 0.7, y1 - 0.8, 8.0 + r * 0.7, mat="gold" if tier >= 2 else band_mat)
    m.box(8.0 - r - 0.24, y2 - 1.6, 8.0 - r - 0.24, 8.0 + r + 0.24, y2 + 0.2, 8.0 + r + 0.24, mat=band_mat)
    if tier >= 2:
        m.box(8.0 - r - 0.28, y2 - 0.9, 8.0 - r - 0.28, 8.0 + r + 0.28, y2 - 0.3, 8.0 + r + 0.28, mat="gold")


def add_crystal_core(m, cx, cy, cz, size=1.4, mat="glow"):
    m.cbox(cx, cy, cz, size, size * 1.35, size, mat=mat, rot=([cx, cy, cz], "y", 45))
    m.cbox(cx, cy, cz, size * 0.78, size * 1.55, size * 0.78, mat="gem", rot=([cx, cy, cz], "z", 45))


# ---------------------------------------------------------------------------
# 40 Armory Weapon Geometry Builders
# ---------------------------------------------------------------------------
def build_longsword(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 0.5, 6.2, 1.15, 1.15, mat="leather", pommel_mat="metal_trim", ring_mat=trim, tier=tier)
    # Sculpted crossguard with swept quillions
    m.cbox(8.0, 6.8, 8.0, 4.4, 1.0, 1.75, mat="metal_trim")
    m.cbox(8.0, 6.8, 8.0, 2.2, 1.35, 1.95, mat=trim)
    m.box(3.8, 6.5, 7.35, 6.1, 7.35, 8.65, mat=trim, rot=([5.8, 6.8, 8.0], "z", -22.5))
    m.box(9.9, 6.5, 7.35, 12.2, 7.35, 8.65, mat=trim, rot=([10.2, 6.8, 8.0], "z", 22.5))
    if tier >= 2:
        m.cbox(8.0, 6.8, 8.0, 1.1, 1.1, 2.15, mat="glow", rot=([8.0, 6.8, 8.0], "z", 45))
    add_double_blade(m, 7.3, 25.0, width=2.25, thick=0.58, fuller=True, tier=tier)
    return DISPLAY["sword_std"]


def build_claymore(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, -2.5, 6.0, 1.3, 1.3, mat="leather", pommel_mat="metal_trim", ring_mat=trim, tier=tier)
    # Scottish V-swept broad crossguard with quatrefoil tips
    m.cbox(8.0, 6.6, 8.0, 4.2, 1.3, 2.1, mat="metal_trim")
    m.box(2.5, 6.7, 7.2, 6.5, 7.75, 8.8, mat=trim, rot=([6.2, 6.8, 8.0], "z", -22.5))
    m.box(9.5, 6.7, 7.2, 13.5, 7.75, 8.8, mat=trim, rot=([9.8, 6.8, 8.0], "z", 22.5))
    m.cbox(2.6, 8.2, 8.0, 1.25, 1.25, 1.5, mat=trim, rot=([2.6, 8.2, 8.0], "z", 45))
    m.cbox(13.4, 8.2, 8.0, 1.25, 1.25, 1.5, mat=trim, rot=([13.4, 8.2, 8.0], "z", 45))
    # Ricasso + heavy beveled greatsword blade
    m.cbox(8.0, 8.6, 8.0, 2.5, 2.8, 1.0, mat="dark_metal")
    if tier >= 2:
        add_crystal_core(m, 8.0, 6.7, 8.0, size=1.05, mat="glow")
    add_double_blade(m, 9.8, 30.8, width=3.1, thick=0.72, fuller=True, tier=tier, rune_core=(tier >= 3))
    return DISPLAY["greatsword"]


def build_katana(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    # Long two-handed diamond-wrapped tsuka
    m.cbox(8.0, 3.0, 8.0, 1.25, 6.6, 1.0, mat="cloth" if tier >= 1 else "leather")
    m.cbox(8.0, -0.5, 8.0, 1.38, 0.75, 1.15, mat=trim)
    m.cbox(8.0, 6.2, 8.0, 1.4, 0.6, 1.18, mat=trim)
    # Circular/octagonal sculpted tsuba guard
    m.cbox(8.0, 6.75, 8.0, 3.2, 0.55, 2.9, mat=trim)
    m.cbox(8.0, 6.75, 8.0, 2.8, 0.55, 3.2, mat=trim, rot=([8.0, 6.75, 8.0], "y", 45))
    # Habaki blade collar
    m.cbox(8.0, 7.45, 8.0, 1.55, 0.9, 0.92, mat="gold")
    # Sleek curved single-edged katana blade (cutting edge = -X, dark spine = +X)
    segs = [
        (7.9, 13.0, 0.0,  1.42, 0.0),
        (12.9, 18.2, 0.18, 1.34, 0.0),
        (18.1, 23.0, 0.48, 1.22, 0.0),
        (22.9, 26.8, 0.85, 0.98, 0.0),
    ]
    for ya, yb, xoff, w, ang in segs:
        cx = 8.0 + xoff
        # Razor edge on -X side
        m.box(cx - w * 0.55, ya, 7.80, cx + w * 0.15, yb, 8.20, mat="blade_edge")
        # Thick tempered spine on +X side
        m.box(cx + w * 0.10, ya, 7.66, cx + w * 0.50, yb, 8.34,
              mat="rune_metal" if tier >= 2 else "blade_dark")
        if tier >= 3:
            m.box(cx - 0.12, ya, 7.62, cx + 0.14, yb, 8.38, mat="glow")
    # Curved kissaki tip
    m.box(8.85, 26.7, 7.84, 9.45, 28.4, 8.16, mat="blade_edge", rot=([9.2, 26.7, 8.0], "z", -22.5))
    return DISPLAY["katana"]


def build_rapier(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 1.0, 5.8, 0.95, 0.95, mat="leather", pommel_mat=trim, ring_mat=trim, tier=tier)
    # Swept-hilt pierced cup-guard & knuckle bow
    m.cbox(8.0, 6.2, 8.0, 3.0, 0.65, 2.8, mat=trim)
    m.box(6.0, 6.4, 6.8, 10.0, 7.9, 9.2, mat="metal_trim",
          faces={"north": trim, "south": trim, "west": trim, "east": trim})
    # Knuckle bow protecting -X (front of fingers)
    m.box(5.6, 1.4, 7.65, 6.25, 6.5, 8.35, mat=trim)
    m.box(5.8, 1.1, 7.65, 7.6, 1.65, 8.35, mat=trim)
    # Crossbar quillions
    m.cbox(8.0, 7.4, 8.0, 5.4, 0.55, 0.75, mat=trim)
    if tier >= 2:
        m.cbox(8.0, 7.1, 8.0, 0.95, 0.95, 2.6, mat="glow")
    # Slender needle-thin thrusting blade
    m.box(7.55, 7.9, 7.65, 8.45, 11.2, 8.35, mat="blade_dark")
    m.box(7.65, 11.1, 7.72, 8.35, 18.0, 8.28, mat="blade_light")
    m.box(7.75, 17.9, 7.78, 8.25, 24.5, 8.22, mat="blade_edge")
    m.box(7.85, 24.4, 7.84, 8.15, 27.6, 8.16, mat="blade_edge")
    return DISPLAY["rapier"]


def build_scimitar(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 0.8, 5.8, 1.1, 1.1, mat="leather", pommel_mat=trim, ring_mat=trim, tier=tier)
    # S-curved Persian guard + knuckle bow
    m.cbox(8.0, 6.3, 8.0, 4.4, 0.85, 1.5, mat=trim)
    m.box(5.5, 1.5, 7.65, 6.2, 6.3, 8.35, mat=trim)
    # Sweeping curved saber blade (widening near belly, edge facing -X, curving back +X)
    segs = [
        (6.7, 11.5, 0.0, 1.8),
        (11.4, 16.0, 0.35, 2.15),
        (15.9, 20.4, 1.05, 2.45),
        (20.3, 23.8, 2.05, 2.2),
    ]
    for ya, yb, xoff, w in segs:
        cx = 8.0 + xoff
        m.box(cx - w * 0.58, ya, 7.78, cx + w * 0.1, yb, 8.22, mat="blade_edge")
        m.box(cx + w * 0.05, ya, 7.64, cx + w * 0.48, yb, 8.36, mat="blade_light" if tier < 2 else "rune_metal")
    m.box(9.8, 23.4, 7.8, 11.6, 25.8, 8.2, mat="blade_edge", rot=([10.5, 23.6, 8.0], "z", -22.5))
    return DISPLAY["sword_std"]


def build_dagger(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 2.2, 6.5, 1.0, 1.0, mat="leather", pommel_mat="metal_trim", ring_mat=trim, tier=tier)
    m.cbox(8.0, 7.0, 8.0, 3.6, 0.85, 1.55, mat=trim)
    m.box(5.2, 6.6, 7.45, 6.6, 7.3, 8.55, mat=trim, rot=([6.4, 7.0, 8.0], "z", 22.5))
    m.box(9.4, 6.6, 7.45, 10.8, 7.3, 8.55, mat=trim, rot=([9.6, 7.0, 8.0], "z", -22.5))
    add_double_blade(m, 7.4, 16.8, width=1.85, thick=0.52, fuller=True, tier=tier)
    return DISPLAY["dagger"]


def build_twinblades(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 1.8, 6.4, 1.05, 1.05, mat="leather", pommel_mat=trim, ring_mat=trim, tier=tier)
    # Sleek asymmetric swept guard
    m.box(5.4, 6.5, 7.25, 10.2, 7.4, 8.75, mat=trim)
    m.box(5.3, 2.0, 7.65, 5.95, 6.6, 8.35, mat="dark_metal")
    # Aggressive twin-notched curved saber-blade
    m.box(6.9, 7.4, 7.75, 8.8, 13.5, 8.25, mat="blade_light")
    m.box(6.5, 7.4, 7.82, 7.2, 14.2, 8.18, mat="blade_edge")
    m.box(7.3, 13.4, 7.76, 9.1, 18.2, 8.24, mat="blade_edge")
    m.box(8.1, 18.0, 7.82, 9.5, 20.4, 8.18, mat="blade_edge", rot=([8.8, 18.0, 8.0], "z", -22.5))
    if tier >= 2:
        m.box(7.55, 8.2, 7.66, 8.25, 16.0, 8.34, mat="glow")
    return DISPLAY["dagger_pair"]


def build_cleaver(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 0.2, 6.2, 1.3, 1.3, mat="leather", pommel_mat="dark_metal", ring_mat=trim, tier=tier)
    m.cbox(8.0, 6.7, 8.0, 3.6, 1.0, 1.9, mat="dark_metal")
    # Heavy butcher/executioner spine along +X, massive chopped cleaver blade projecting toward -X
    m.box(8.2, 7.2, 7.35, 9.6, 23.2, 8.65, mat="dark_metal")
    m.box(5.4, 7.6, 7.58, 8.3, 22.8, 8.42, mat="blade_light")
    m.box(4.2, 8.2, 7.78, 5.5, 22.0, 8.22, mat="blade_edge")
    # Top clipped nose bevel & iron binding straps
    m.box(5.0, 22.4, 7.68, 9.4, 24.0, 8.32, mat="blade_edge", rot=([9.2, 23.0, 8.0], "z", 22.5))
    m.box(7.2, 10.5, 7.30, 9.7, 11.4, 8.70, mat=trim)
    m.box(7.2, 18.5, 7.30, 9.7, 19.4, 8.70, mat=trim)
    if tier >= 2:
        m.box(6.4, 12.2, 7.46, 7.3, 17.8, 8.54, mat="glow")
    return DISPLAY["heavy_1h"]


def build_spear(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -10.5, 21.5, r=0.58, mat="wood", band_mat="metal_trim", tier=tier)
    # Winged spear socket lugs
    m.cbox(8.0, 22.0, 8.0, 1.7, 1.6, 1.7, mat=trim)
    m.box(5.8, 21.5, 7.6, 10.2, 22.4, 8.4, mat=trim)
    # Leaf-shaped sharp spearhead
    m.box(6.7, 22.7, 7.72, 9.3, 25.8, 8.28, mat="blade_light")
    m.box(6.4, 23.2, 7.82, 9.6, 25.5, 8.18, mat="blade_edge")
    m.box(7.1, 25.7, 7.78, 8.9, 28.4, 8.22, mat="blade_edge")
    m.box(7.55, 28.3, 7.84, 8.45, 30.8, 8.16, mat="blade_edge")
    if tier >= 2:
        m.box(7.7, 23.0, 7.60, 8.3, 27.6, 8.40, mat="glow")
    return DISPLAY["polearm"]


def build_glaive(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -10.5, 19.5, r=0.62, mat="wood", band_mat="metal_trim", tier=tier)
    m.cbox(8.0, 19.9, 8.0, 2.2, 1.4, 1.9, mat=trim)
    # Sweeping curved heavy pole-blade (cutting edge = -X, decorative back-spur = +X)
    m.box(6.8, 20.5, 7.65, 9.2, 25.5, 8.35, mat="blade_light")
    m.box(5.9, 21.0, 7.80, 7.0, 26.5, 8.20, mat="blade_edge")
    m.box(6.4, 25.4, 7.70, 9.4, 29.2, 8.30, mat="blade_edge")
    m.box(7.2, 29.0, 7.78, 9.6, 31.2, 8.22, mat="blade_edge", rot=([8.4, 29.0, 8.0], "z", -22.5))
    # Rear hook spur
    m.box(9.0, 21.8, 7.75, 10.6, 23.2, 8.25, mat=trim, rot=([9.2, 22.5, 8.0], "z", 22.5))
    if tier >= 2:
        m.box(7.55, 21.2, 7.58, 8.35, 27.8, 8.42, mat="glow")
    return DISPLAY["polearm"]


def build_halberd(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -10.5, 24.0, r=0.62, mat="wood", band_mat="metal_trim", tier=tier)
    m.cbox(8.0, 22.8, 8.0, 2.1, 3.6, 2.0, mat="dark_metal")
    # Front crescent chopping axe head (-X)
    m.box(3.8, 20.4, 7.65, 7.4, 24.8, 8.35, mat="blade_light")
    m.box(2.5, 19.6, 7.82, 4.1, 25.6, 8.18, mat="blade_edge")
    m.box(3.2, 18.7, 7.82, 5.2, 20.5, 8.18, mat="blade_edge", rot=([5.0, 20.2, 8.0], "z", 22.5))
    m.box(3.2, 24.7, 7.82, 5.2, 26.5, 8.18, mat="blade_edge", rot=([5.0, 25.0, 8.0], "z", -22.5))
    # Rear armor-piercing beak (+X)
    m.box(8.8, 22.6, 7.68, 12.2, 24.0, 8.32, mat="blade_dark", rot=([9.0, 23.3, 8.0], "z", -22.5))
    # Top thrusting spear spike
    m.box(7.2, 24.5, 7.72, 8.8, 28.2, 8.28, mat="blade_light")
    m.box(7.55, 28.1, 7.80, 8.45, 31.2, 8.20, mat="blade_edge")
    if tier >= 2:
        add_crystal_core(m, 8.0, 22.8, 8.0, size=1.1, mat="glow")
    return DISPLAY["polearm"]


def build_scythe(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -10.5, 27.5, r=0.60, mat="wood", band_mat="metal_trim", tier=tier)
    # Ornate scythe head socket + finial spike
    m.cbox(8.0, 27.4, 8.0, 2.3, 2.4, 2.1, mat=trim)
    m.box(7.45, 28.5, 7.60, 8.55, 30.8, 8.40, mat=trim)
    # Sweeping dramatic curved reaper blade projecting 11+ units forward (-X) with dark spine & razor inner curve!
    # Segment 1: heavy root
    m.box(2.6, 26.2, 7.58, 8.4, 28.6, 8.42, mat="blade_dark")
    m.box(2.4, 25.0, 7.78, 7.8, 26.4, 8.22, mat="blade_edge")
    # Segment 2: sweeping mid-arc (22.5 deg down)
    m.box(-2.4, 24.4, 7.64, 3.6, 27.0, 8.36, mat="blade_light", rot=([3.2, 26.8, 8.0], "z", 22.5))
    m.box(-2.6, 23.2, 7.80, 3.2, 24.6, 8.20, mat="blade_edge", rot=([3.2, 26.8, 8.0], "z", 22.5))
    # Segment 3: sharp downward-curving tip (45 deg)
    m.box(-6.6, 21.0, 7.72, -1.2, 23.2, 8.28, mat="blade_light", rot=([-1.4, 23.2, 8.0], "z", 45.0))
    m.box(-7.0, 20.0, 7.82, -1.6, 21.2, 8.18, mat="blade_edge", rot=([-1.4, 23.2, 8.0], "z", 45.0))
    if tier >= 2:
        m.box(1.6, 26.5, 7.50, 7.4, 27.3, 8.50, mat="glow")
        add_crystal_core(m, 8.0, 27.4, 8.0, size=1.1, mat="glow")
    return DISPLAY["polearm"]


def build_lance(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, -2.5, 4.8, 1.3, 1.3, mat="leather", pommel_mat="dark_metal", ring_mat=trim, tier=tier)
    # Counterweight butt
    m.cbox(8.0, -5.0, 8.0, 2.2, 4.2, 2.2, mat="metal_trim")
    # Iconic 3D conical vamplate hand-shield!
    m.cbox(8.0, 5.4, 8.0, 5.4, 1.2, 5.4, mat=trim)
    m.cbox(8.0, 6.7, 8.0, 4.2, 1.5, 4.2, mat="metal_trim")
    m.cbox(8.0, 8.2, 8.0, 3.1, 1.6, 3.1, mat=trim)
    # Long tapering spiraled armored lance cone
    m.cbox(8.0, 12.2, 8.0, 2.4, 6.5, 2.4, mat="blade_light")
    m.cbox(8.0, 18.2, 8.0, 1.85, 6.0, 1.85, mat="blade_light" if tier < 2 else "rune_metal")
    m.cbox(8.0, 23.8, 8.0, 1.3, 5.5, 1.3, mat="blade_edge")
    m.cbox(8.0, 28.8, 8.0, 0.78, 5.0, 0.78, mat="blade_edge")
    if tier >= 2:
        m.cbox(8.0, 10.5, 8.0, 2.65, 0.7, 2.65, mat="glow")
        m.cbox(8.0, 17.5, 8.0, 2.1, 0.6, 2.1, mat="glow")
    return DISPLAY["lance"]


def build_trident(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -10.0, 21.0, r=0.58, mat="wood", band_mat=trim, tier=tier)
    # Ornate fork crossbar
    m.cbox(8.0, 21.6, 8.0, 6.6, 1.15, 1.5, mat=trim)
    # Center barbed prong (tallest)
    m.box(7.35, 22.1, 7.65, 8.65, 28.6, 8.35, mat="blade_light")
    m.box(7.6, 28.5, 7.78, 8.4, 31.2, 8.22, mat="blade_edge")
    m.box(6.7, 27.2, 7.76, 9.3, 28.4, 8.24, mat="blade_edge")
    # Left & right outer curved barbed tines
    for sign in (-1, 1):
        cx = 8.0 + sign * 2.95
        m.box(cx - 0.5, 22.0, 7.70, cx + 0.5, 27.6, 8.30, mat="blade_light")
        m.box(cx - 0.35, 27.5, 7.78, cx + 0.35, 29.6, 8.22, mat="blade_edge")
        m.box(cx - 0.75, 26.2, 7.78, cx + 0.75, 27.3, 8.22, mat="blade_edge")
    if tier >= 2:
        add_crystal_core(m, 8.0, 21.6, 8.0, size=1.1, mat="glow")
    return DISPLAY["polearm"]


def build_battleaxe(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -1.5, 22.5, r=0.68, mat="wood", band_mat="metal_trim", tier=tier)
    m.cbox(8.0, 19.0, 8.0, 2.3, 4.2, 2.3, mat="dark_metal")
    # Sweeping bearded front axe blade (-X)
    m.box(3.4, 16.0, 7.55, 7.4, 21.8, 8.45, mat="blade_light")
    m.box(2.0, 15.0, 7.78, 3.6, 22.8, 8.22, mat="blade_edge")
    m.box(2.6, 13.8, 7.80, 4.8, 16.0, 8.20, mat="blade_edge", rot=([4.6, 15.6, 8.0], "z", 22.5))
    m.box(2.6, 21.8, 7.80, 4.8, 24.0, 8.20, mat="blade_edge", rot=([4.6, 22.2, 8.0], "z", -22.5))
    # Rear counterweight spike (+X)
    m.box(9.0, 18.2, 7.65, 11.4, 19.8, 8.35, mat=trim)
    m.box(11.0, 18.6, 7.75, 12.6, 19.4, 8.25, mat="blade_edge")
    # Top cap finial
    m.box(7.35, 22.2, 7.55, 8.65, 24.8, 8.45, mat=trim)
    if tier >= 2:
        add_crystal_core(m, 8.0, 19.0, 8.0, size=1.15, mat="glow")
    return DISPLAY["heavy_1h"]


def build_greataxe(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -6.0, 26.5, r=0.74, mat="wood_dark", band_mat="metal_trim", tier=tier)
    m.cbox(8.0, 21.8, 8.0, 2.8, 5.2, 2.6, mat="dark_metal")
    # Massive symmetric double-headed twin-crescent blades (-X and +X)
    for sign in (-1, 1):
        # Inner cheeks
        x_in = 8.0 + sign * 1.1
        x_mid = 8.0 + sign * 5.2
        x_out = 8.0 + sign * 6.8
        m.box(min(x_in, x_mid), 18.2, 7.52, max(x_in, x_mid), 25.4, 8.48, mat="blade_light")
        m.box(min(x_mid, x_out), 17.0, 7.78, max(x_mid, x_out), 26.6, 8.22, mat="blade_edge")
        # Curved top & bottom horns
        m.box(min(8.0 + sign * 3.4, 8.0 + sign * 6.2), 15.6, 7.80,
              max(8.0 + sign * 3.4, 8.0 + sign * 6.2), 17.8, 8.20,
              mat="blade_edge", rot=([8.0 + sign * 3.6, 17.4, 8.0], "z", -sign * 22.5))
        m.box(min(8.0 + sign * 3.4, 8.0 + sign * 6.2), 25.8, 7.80,
              max(8.0 + sign * 3.4, 8.0 + sign * 6.2), 28.0, 8.20,
              mat="blade_edge", rot=([8.0 + sign * 3.6, 26.2, 8.0], "z", sign * 22.5))
    # Crown spike finial
    m.box(7.2, 26.2, 7.6, 8.8, 29.8, 8.4, mat="blade_edge")
    if tier >= 2:
        add_crystal_core(m, 8.0, 21.8, 8.0, size=1.55, mat="glow")
    return DISPLAY["greatsword"]


def build_handaxe(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 1.2, 13.0, 1.05, 1.05, mat="wood", pommel_mat="metal_trim", ring_mat=trim, tier=tier)
    m.cbox(8.0, 14.2, 8.0, 1.9, 2.6, 1.9, mat="dark_metal")
    m.box(4.2, 12.2, 7.62, 7.2, 16.4, 8.38, mat="blade_light")
    m.box(3.2, 11.4, 7.80, 4.4, 17.0, 8.20, mat="blade_edge")
    m.box(8.9, 13.5, 7.55, 10.4, 15.1, 8.45, mat=trim)
    return DISPLAY["dagger"]


def build_warhammer(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -5.0, 25.5, r=0.72, mat="wood_dark", band_mat="metal_trim", tier=tier)
    # Massive 3D beveled architectural hammer head
    m.cbox(8.0, 21.8, 8.0, 7.8, 4.6, 4.6, mat="dark_metal")
    m.cbox(8.0, 21.8, 8.0, 3.2, 5.1, 5.1, mat=trim)
    # Front heavy striking anvil face (-X)
    m.box(2.8, 19.1, 5.4, 4.4, 24.5, 10.6, mat="blade_light")
    m.box(2.3, 19.6, 5.9, 2.9, 24.0, 10.1, mat="metal_trim")
    # Rear heavy anvil / war-pick beak (+X)
    m.box(11.6, 19.6, 6.0, 13.0, 24.0, 10.0, mat="blade_light")
    m.box(12.9, 20.8, 7.1, 14.6, 22.8, 8.9, mat="blade_edge")
    # Top crown spike
    m.box(7.1, 24.2, 7.1, 8.9, 27.6, 8.9, mat=trim)
    if tier >= 2:
        m.cbox(8.0, 21.8, 8.0, 8.2, 1.3, 5.0, mat="glow")
    return DISPLAY["greatsword"]


def build_mace(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 0.5, 13.5, 1.15, 1.15, mat="wood", pommel_mat="metal_trim", ring_mat=trim, tier=tier)
    m.cbox(8.0, 4.0, 8.0, 1.35, 5.5, 1.35, mat="leather")
    # Heavy 6-flanged radial medieval war mace head
    m.cbox(8.0, 17.5, 8.0, 2.6, 6.2, 2.6, mat="dark_metal")
    for ang in (0.0, 45.0):
        m.cbox(8.0, 17.5, 8.0, 5.6, 5.4, 0.72, mat="blade_light", rot=([8.0, 17.5, 8.0], "y", ang))
        m.cbox(8.0, 17.5, 8.0, 0.72, 5.4, 5.6, mat="blade_light", rot=([8.0, 17.5, 8.0], "y", ang))
    # Top finial spike
    m.cbox(8.0, 21.5, 8.0, 1.5, 2.2, 1.5, mat=trim)
    m.cbox(8.0, 23.0, 8.0, 0.75, 1.4, 0.75, mat="blade_edge")
    if tier >= 2:
        add_crystal_core(m, 8.0, 17.5, 8.0, size=1.45, mat="glow")
    return DISPLAY["heavy_1h"]


def build_flail(m, tier, swing_stage=0):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 0.5, 14.0, 1.15, 1.15, mat="wood", pommel_mat="metal_trim", ring_mat=trim, tier=tier)
    m.cbox(8.0, 4.2, 8.0, 1.35, 5.2, 1.35, mat="leather")
    m.cbox(8.0, 14.6, 8.0, 1.7, 1.4, 1.7, mat=trim)
    # Chain path depends on swing_stage: 0=hanging down-front, 1=swinging out, 2=extended horizontal, 3=whip forward
    if swing_stage == 0:
        links = [(7.1, 14.0), (6.1, 12.8), (5.5, 11.4), (5.3, 9.8)]
        bx, by = 5.2, 7.6
    elif swing_stage == 1:
        links = [(6.8, 15.2), (5.4, 15.6), (3.8, 15.6), (2.2, 15.2)]
        bx, by = 0.2, 14.4
    elif swing_stage == 2:
        links = [(6.5, 16.0), (4.8, 17.4), (3.0, 18.6), (1.2, 19.6)]
        bx, by = -1.0, 20.6
    else:
        links = [(6.4, 14.6), (4.5, 13.8), (2.6, 12.6), (0.8, 11.2)]
        bx, by = -1.2, 9.6
    for i, (lx, ly) in enumerate(links):
        if i % 2 == 0:
            m.cbox(lx, ly, 8.0, 1.35, 0.55, 0.55, mat="string")
        else:
            m.cbox(lx, ly, 8.0, 0.55, 1.35, 0.55, mat="string")
    # Heavy 3D spiked morningstar ball
    m.cbox(bx, by, 8.0, 3.2, 3.2, 3.2, mat="dark_metal")
    m.cbox(bx, by, 8.0, 2.7, 2.7, 2.7, mat="metal_trim", rot=([bx, by, 8.0], "y", 45))
    # 6 metallic spikes
    m.cbox(bx, by, 8.0, 5.2, 0.75, 0.75, mat="blade_edge")
    m.cbox(bx, by, 8.0, 0.75, 5.2, 0.75, mat="blade_edge")
    m.cbox(bx, by, 8.0, 0.75, 0.75, 5.2, mat="blade_edge")
    if tier >= 2:
        m.cbox(bx, by, 8.0, 3.45, 1.0, 1.0, mat="glow")
    return DISPLAY["sword_std"]


def build_whip(m, tier, swing_stage=0):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 1.0, 8.2, 1.15, 1.15, mat="leather", pommel_mat=trim, ring_mat=trim, tier=tier)
    m.cbox(8.0, 8.6, 8.0, 1.5, 0.9, 1.5, mat=trim)
    lash_mat = "glow_edge" if tier >= 3 else ("rune_metal" if tier == 2 else "leather")
    if swing_stage == 0:
        # Clean slender braided coiled lash looping smoothly off the pommel/handle tip
        m.box(7.68, 9.0, 7.68, 8.32, 13.5, 8.32, mat=lash_mat)
        m.box(5.6, 13.1, 7.72, 8.2, 13.7, 8.28, mat=lash_mat)
        m.box(5.3, 9.8, 7.74, 5.9, 13.5, 8.26, mat=lash_mat)
        m.box(5.5, 9.5, 7.76, 7.4, 10.05, 8.24, mat=lash_mat)
        m.box(4.2, 7.2, 7.78, 5.6, 9.8, 8.22, mat=lash_mat, rot=([5.5, 9.6, 8.0], "z", -22.5))
        m.cbox(3.8, 6.4, 8.0, 0.9, 1.1, 0.45, mat="blade_edge", rot=([3.8, 6.4, 8.0], "z", -22.5))
    elif swing_stage == 1:
        m.box(7.65, 9.0, 7.65, 8.35, 14.5, 8.35, mat=lash_mat, rot=([8.0, 9.0, 8.0], "z", 22.5))
        m.box(4.4, 14.0, 7.72, 5.0, 19.6, 8.28, mat=lash_mat, rot=([5.8, 14.2, 8.0], "z", 45.0))
        m.cbox(0.6, 19.4, 8.0, 1.4, 0.55, 0.45, mat="blade_edge", rot=([0.6, 19.4, 8.0], "z", 22.5))
    elif swing_stage == 2:
        m.box(2.5, 11.4, 7.70, 8.4, 12.1, 8.30, mat=lash_mat, rot=([8.0, 9.2, 8.0], "z", -22.5))
        m.box(-4.2, 13.6, 7.75, 2.8, 14.2, 8.25, mat=lash_mat)
        m.box(-10.5, 13.2, 7.80, -4.0, 13.7, 8.20, mat=lash_mat, rot=([-4.0, 13.6, 8.0], "z", 22.5))
        m.cbox(-11.2, 10.8, 8.0, 1.6, 0.50, 0.40, mat="blade_edge", rot=([-11.2, 10.8, 8.0], "z", 22.5))
    else:
        m.box(1.5, 9.2, 7.70, 8.2, 9.85, 8.30, mat=lash_mat)
        m.box(-5.8, 8.9, 7.76, 1.8, 9.45, 8.24, mat=lash_mat, rot=([1.6, 9.2, 8.0], "z", 22.5))
        m.cbox(-6.6, 6.2, 8.0, 1.5, 0.50, 0.40, mat="blade_edge", rot=([-6.6, 6.2, 8.0], "z", 45.0))
    return DISPLAY["sword_std"]


def build_sickles(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_grip(m, 1.5, 9.4, 1.05, 1.05, mat="wood", pommel_mat=trim, ring_mat=trim, tier=tier)
    m.cbox(8.0, 5.2, 8.0, 1.25, 4.4, 1.25, mat="leather")
    m.cbox(8.0, 9.8, 8.0, 1.75, 1.1, 1.55, mat=trim)
    # Sleek tapered curving kama / crescent assassin sickle blade (-X)
    m.box(4.8, 9.6, 7.72, 8.2, 11.1, 8.28, mat="blade_dark")
    m.box(4.8, 9.0, 7.82, 7.6, 9.7, 8.18, mat="blade_edge")
    m.box(2.0, 8.2, 7.76, 5.4, 9.6, 8.24, mat="blade_light", rot=([5.0, 9.8, 8.0], "z", 22.5))
    m.box(0.0, 6.2, 7.82, 2.8, 7.4, 8.18, mat="blade_edge", rot=([2.4, 7.6, 8.0], "z", 45.0))
    if tier >= 2:
        m.box(3.8, 10.2, 7.64, 7.6, 10.7, 8.36, mat="glow")
    return DISPLAY["dagger_pair"]


def build_gauntlets(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    # True 3D fist-wrapping gauntlet (forward knuckles = -Z, wrist cuff = +Z)
    m.cbox(8.0, 8.0, 8.2, 4.8, 4.8, 5.2, mat="metal_trim")
    # Forearm armored cuff extending back (+Z)
    m.cbox(8.0, 8.0, 12.2, 5.2, 5.2, 3.2, mat="dark_metal")
    m.cbox(8.0, 8.0, 13.6, 5.5, 5.5, 0.9, mat=trim)
    # Reinforced armored knuckle ridge (-Z) + 4 spiked knuckle studs
    m.cbox(8.0, 8.2, 5.2, 5.2, 4.2, 1.4, mat="blade_light")
    for kx in (6.1, 7.35, 8.65, 9.9):
        m.cbox(kx, 8.4, 4.2, 0.75, 1.1, 1.1, mat="blade_edge")
    # Dorsal hand plate + arcane crest
    m.cbox(8.0, 10.4, 8.4, 4.4, 0.9, 4.8, mat=trim)
    if tier >= 2:
        add_crystal_core(m, 8.0, 10.9, 8.2, size=1.2, mat="glow")
    return DISPLAY["fist"]


def build_claws(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    # Forearm & knuckle bracer wrapping the fist
    m.cbox(8.0, 8.0, 9.2, 4.6, 4.4, 4.6, mat="leather")
    m.cbox(8.0, 8.6, 7.4, 5.0, 3.6, 2.2, mat="dark_metal")
    m.cbox(8.0, 10.4, 8.2, 4.4, 0.85, 3.8, mat=trim)
    # 3 long razor-sharp parallel curved Wolverine talons projecting straight forward (-Z)!
    for cx, length in [(6.2, 8.4), (8.0, 9.6), (9.8, 8.4)]:
        m.box(cx - 0.25, 8.0, 7.2 - length * 0.65, cx + 0.25, 9.5, 7.2, mat="blade_light")
        m.box(cx - 0.18, 7.6, 7.2 - length, cx + 0.18, 8.9, 7.2 - length * 0.60,
              mat="blade_edge", rot=([cx, 8.6, 7.2 - length * 0.62], "x", 22.5))
        if tier >= 2:
            m.box(cx - 0.28, 8.8, 7.2 - length * 0.52, cx + 0.28, 9.2, 7.0, mat="glow")
    return DISPLAY["fist"]


def build_nunchaku(m, tier, swing_stage=0):
    trim = "gold" if tier >= 2 else "metal_trim"
    # Held octagonal hardwood rod
    m.cbox(8.0, 4.8, 8.0, 1.35, 8.4, 1.35, mat="wood")
    m.cbox(8.0, 0.6, 8.0, 1.5, 0.9, 1.5, mat=trim)
    m.cbox(8.0, 9.0, 8.0, 1.5, 0.9, 1.5, mat=trim)
    if tier >= 2:
        m.cbox(8.0, 4.8, 8.0, 1.48, 0.8, 1.48, mat="glow")
    # Chain & second rod
    if swing_stage == 0:
        m.cbox(7.2, 10.0, 8.0, 1.4, 0.5, 0.5, mat="string")
        m.cbox(6.0, 9.8, 8.0, 1.2, 0.5, 0.5, mat="string")
        m.cbox(5.4, 5.4, 8.0, 1.35, 8.4, 1.35, mat="wood")
        m.cbox(5.4, 9.6, 8.0, 1.5, 0.9, 1.5, mat=trim)
        m.cbox(5.4, 1.2, 8.0, 1.5, 0.9, 1.5, mat=trim)
    elif swing_stage == 1:
        m.cbox(7.2, 10.4, 8.0, 0.6, 1.8, 0.6, mat="string")
        m.cbox(5.0, 13.8, 8.0, 1.35, 8.2, 1.35, mat="wood", rot=([6.8, 11.2, 8.0], "z", 45))
    elif swing_stage == 2:
        m.cbox(8.0, 10.6, 8.0, 0.6, 2.2, 0.6, mat="string")
        m.cbox(8.0, 15.8, 8.0, 1.35, 8.4, 1.35, mat="wood")
        m.cbox(8.0, 19.9, 8.0, 1.5, 0.9, 1.5, mat=trim)
    else:
        m.cbox(6.8, 10.0, 8.0, 2.0, 0.6, 0.6, mat="string")
        m.cbox(1.8, 10.0, 8.0, 8.4, 1.35, 1.35, mat="wood")
        m.cbox(-2.4, 10.0, 8.0, 0.9, 1.5, 1.5, mat=trim)
    return DISPLAY["dagger"]


def build_bostaff(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -11.0, 29.5, r=0.68, mat="wood", band_mat=trim, tier=tier)
    # Extra balanced grip rings & armored caps at both ends
    for y in (-6.0, 1.5, 8.0, 15.5, 23.0):
        m.cbox(8.0, y, 8.0, 1.65, 0.75, 1.65, mat=trim)
    m.cbox(8.0, 30.2, 8.0, 1.75, 1.6, 1.75, mat="metal_trim")
    if tier >= 2:
        m.cbox(8.0, 29.0, 8.0, 1.85, 0.65, 1.85, mat="glow")
        m.cbox(8.0, -9.8, 8.0, 1.85, 0.65, 1.85, mat="glow")
    return DISPLAY["polearm"]


def build_bow(m, tier, is_long=False, pull_stage=-1):
    """True 3D curved bow upright (+Y), belly curving forward (-X), bowstring at +X, arrow pointing -X."""
    trim = "gold" if tier >= 2 else "metal_trim"
    limb_mat = "wood" if tier < 2 else ("rune_metal" if tier == 2 else "dark_metal")
    span = 14.5 if is_long else 9.8
    flex = (pull_stage + 1) * (0.65 if is_long else 0.48) if pull_stage >= 0 else 0.0
    # Center sculpted riser grip at (8, 8, 8)
    m.cbox(7.2, 8.0, 8.0, 1.5, 3.8, 1.5, mat="leather")
    m.cbox(6.7, 9.8, 8.0, 1.7, 0.85, 1.7, mat=trim)
    m.cbox(6.7, 6.2, 8.0, 1.7, 0.85, 1.7, mat=trim)
    if tier >= 2:
        m.cbox(6.3, 8.0, 8.0, 0.9, 1.4, 1.75, mat="glow")
    # Upper & lower curving bow limbs (3 articulated segments each)
    for sign in (-1, 1):
        y1 = 8.0 + sign * 2.2
        y2 = 8.0 + sign * (span * 0.56)
        y3 = 8.0 + sign * span
        # Inner limb
        m.box(6.4, min(y1, y2), 7.45, 7.6, max(y1, y2), 8.55, mat=limb_mat)
        # Outer flexing limb curving back toward +X
        x_tip = 9.0 + flex
        m.box(7.0, min(y2, y3 - sign * 1.4), 7.52, x_tip, max(y2, y3 - sign * 1.4), 8.48,
              mat=limb_mat, rot=([7.0, y2, 8.0], "z", -sign * 22.5))
        # Horn / gilded nock tip
        m.cbox(x_tip + 0.6, y3, 8.0, 1.15, 1.2, 1.15, mat="bone" if tier < 2 else trim)
    # Bowstring: razor-thin taut rod (straight when idle, smoothly angled 22.5/45 deg V-strings when drawn!)
    sx_tip = 9.3 + flex
    if pull_stage < 0:
        m.box(sx_tip - 0.14, 8.0 - span, 7.86, sx_tip + 0.14, 8.0 + span, 8.14, mat="string")
    else:
        draw = 2.6 + pull_stage * 2.1
        nx = sx_tip + draw
        ang_deg = 22.5 if pull_stage <= 1 else 45.0
        # Exact length from limb tip (sx_tip, 8 +- span) to nock (nx, 8)
        seg_len = math.hypot(draw, span)
        # Rotate a razor-thin vertical rod anchored at (sx_tip, 8 + sign*span) toward the nock!
        for sign in (-1, 1):
            y_tip = 8.0 + sign * span
            if sign > 0:
                m.box(sx_tip - 0.14, y_tip - seg_len, 7.86, sx_tip + 0.14, y_tip, 8.14,
                      mat="string", rot=([sx_tip, y_tip, 8.0], "z", ang_deg))
            else:
                m.box(sx_tip - 0.14, y_tip, 7.86, sx_tip + 0.14, y_tip + seg_len, 8.14,
                      mat="string", rot=([sx_tip, y_tip, 8.0], "z", -ang_deg))
        # Compute actual nock X from rotated angle so arrow meets the string cleanly!
        actual_nx = sx_tip + span * math.tan(math.radians(ang_deg))
        ax_back = actual_nx
        ax_tip = ax_back - (14.8 if is_long else 12.6)
        m.box(ax_tip + 1.8, 8.3, 7.78, ax_back, 8.74, 8.22, mat="wood")
        m.box(ax_tip, 8.12, 7.72, ax_tip + 2.0, 8.92, 8.28, mat="glow" if tier >= 2 else "blade_edge")
        m.box(ax_back - 2.4, 7.9, 7.92, ax_back - 0.2, 9.15, 8.08, mat="cloth")
        m.box(ax_back - 2.4, 8.44, 7.45, ax_back - 0.2, 8.60, 8.55, mat="cloth")
    return DISPLAY["longbow" if is_long else "bow"]


def build_crossbow(m, tier, is_repeater=False, state="idle"):
    """
    TRUE 3D HORIZONTAL T-SHAPED CROSSBOW / REPEATER facing -Z (NORTH)!
    States: 'idle', 'pulling_0', 'pulling_1', 'pulling_2', 'charged'
    """
    trim = "gold" if tier >= 2 else "metal_trim"
    stock_mat = "wood_dark" if tier >= 1 else "wood"
    prod_mat = "blade_light" if tier < 2 else ("rune_metal" if tier == 2 else "dark_metal")

    # 1. Main horizontal wooden/steel stock + grooved bolt rail along Z (butt Z=15.5 -> front Z=0.5)
    m.box(7.0, 6.8, 1.0, 9.0, 8.8, 12.2, mat=stock_mat)
    # Top twin rail walls creating a visible bolt groove down the middle!
    m.box(6.9, 8.8, 1.0, 7.55, 9.35, 11.4, mat="metal_trim")
    m.box(8.45, 8.8, 1.0, 9.1, 9.35, 11.4, mat="metal_trim")
    # Ergonomic angled rear buttstock + pistol grip
    m.box(7.1, 5.4, 11.8, 8.9, 8.4, 15.6, mat=stock_mat, rot=([8.0, 7.6, 12.0], "x", 22.5))
    m.box(7.2, 3.8, 9.8, 8.8, 7.0, 11.5, mat="leather", rot=([8.0, 6.8, 10.6], "x", 22.5))
    # Trigger guard & trigger
    m.box(7.55, 5.2, 7.6, 8.45, 5.65, 10.2, mat=trim)
    m.box(7.75, 5.65, 8.6, 8.25, 6.8, 9.1, mat=trim)
    # Front iron foot stirrup loop (Z = -1.4..1.0)
    m.box(6.4, 7.4, -1.2, 9.6, 8.2, -0.5, mat="dark_metal")
    m.box(6.4, 7.4, -1.2, 7.1, 8.2, 1.2, mat="dark_metal")
    m.box(8.9, 7.4, -1.2, 9.6, 8.2, 1.2, mat="dark_metal")
    # Heavy front prod bracket housing
    m.cbox(8.0, 8.0, 2.2, 3.0, 2.4, 2.4, mat="dark_metal")
    m.cbox(8.0, 8.2, 2.2, 3.25, 1.2, 1.2, mat=trim)

    # 2. Horizontal 3D Bow Prod (Limbs) spanning LEFT-RIGHT along X!
    pull_map = {"idle": 0.0, "pulling_0": 0.35, "pulling_1": 0.70, "pulling_2": 1.0, "charged": 1.0}
    p = pull_map[state]
    half_span = 7.6 if not is_repeater else 6.8
    # Limb tip Z advances smoothly back as prod flexes (2.8 idle -> 3.6 full draw), so 45 deg V-string hits latch Z = 11.2 dead-on!
    tip_z = 2.6 + p * 1.0
    for sign in (-1, 1):
        # Inner sturdy limb arm
        x_mid = 8.0 + sign * (half_span * 0.56)
        m.box(min(8.0 + sign * 1.2, x_mid), 7.45, 1.6, max(8.0 + sign * 1.2, x_mid), 8.65, 2.8, mat=prod_mat)
        # Outer sweeping curved limb tip angling back (+Z) cleanly to (8 + sign*half_span, tip_z)
        x_tip = 8.0 + sign * half_span
        m.box(min(x_mid - sign * 0.4, x_tip), 7.55, 1.8, max(x_mid - sign * 0.4, x_tip), 8.55, 2.75,
              mat=prod_mat, rot=([x_mid, 8.0, 2.2], "y", -sign * 22.5))
        # Gilded limb tip nock cap sitting cleanly at the rotated outer tip
        m.cbox(x_tip, 8.05, tip_z, 1.15, 1.25, 1.15, mat=trim)
        if is_repeater:
            # Double-tier compact mechanical lower spring limb on Repeater
            m.box(min(8.0 + sign * 1.2, x_mid), 6.2, 1.8, max(8.0 + sign * 1.2, x_mid), 7.0, 2.6, mat=trim)

    # 3. Repeater Top Magazine Hopper Box + Lever Crank!
    if is_repeater:
        m.box(6.75, 9.35, 3.8, 9.25, 12.4, 10.6, mat="dark_metal")
        m.box(7.05, 12.3, 4.2, 8.95, 12.85, 10.2, mat=trim)
        # Brass side gear & cocking lever
        m.cbox(9.5, 8.6, 8.8, 0.65, 2.2, 2.2, mat="gold", rot=([9.5, 8.6, 8.8], "x", 45))
        m.box(9.35, 8.5, 8.8, 9.85, 11.4, 9.5, mat=trim, rot=([9.6, 8.8, 9.1], "x", -22.5 if p > 0.5 else 22.5))
        if tier >= 2:
            m.box(6.65, 10.4, 4.8, 9.35, 11.2, 9.6, mat="glow")
    elif tier >= 2:
        m.box(6.82, 7.6, 3.4, 9.18, 8.2, 9.8, mat="glow")

    # 4. Razor-Thin Taut Horizontal Bowstring anchored DEAD-ON BOTH golden limb caps & meeting exact bolt nock!
    if p < 0.05:
        m.box(8.0 - half_span, 8.92, tip_z - 0.14, 8.0 + half_span, 9.20, tip_z + 0.14, mat="string")
        latch_z = tip_z
    else:
        ang_deg = 22.5 if state in ("pulling_0", "pulling_1") else 45.0
        cos_a = math.cos(math.radians(ang_deg))
        tan_a = math.tan(math.radians(ang_deg))
        latch_z = tip_z + half_span * tan_a
        seg_len = half_span / cos_a
        for sign in (-1, 1):
            xt = 8.0 + sign * half_span
            if sign > 0:
                m.box(xt - seg_len, 8.94, tip_z - 0.14, xt, 9.20, tip_z + 0.14,
                      mat="string", rot=([xt, 9.07, tip_z], "y", ang_deg))
            else:
                m.box(xt, 8.94, tip_z - 0.14, xt + seg_len, 9.20, tip_z + 0.14,
                      mat="string", rot=([xt, 9.07, tip_z], "y", -ang_deg))

    # 5. Prominent 3D Seated Bolt on the Rail (slides onto rail during loading -> LOCKED & PROMINENT in State 2 'charged'!)
    if state in ("pulling_1", "pulling_2", "charged"):
        bolt_z_back = latch_z
        bolt_z_front = bolt_z_back - (15.2 if state == "charged" else 11.4)
        m.box(7.74, 9.02, bolt_z_front + 2.6, 8.26, 9.52, bolt_z_back, mat="wood")
        # Razor-sharp winged broadhead bolt tip protruding boldly past the front stirrup!
        tip_mat = "glow" if (state == "charged" or tier >= 2) else "blade_edge"
        m.box(7.35, 8.90, bolt_z_front + 0.6, 8.65, 9.65, bolt_z_front + 2.8, mat=tip_mat)
        m.box(7.62, 9.02, bolt_z_front - 0.8, 8.38, 9.52, bolt_z_front + 0.7, mat=tip_mat)
        # Prominent feathered fletching vanes at back of bolt
        fletch_mat = "glow_edge" if state == "charged" else "cloth"
        m.box(7.05, 9.18, bolt_z_back - 2.6, 8.95, 9.38, bolt_z_back - 0.3, mat=fletch_mat)
        m.box(7.90, 9.22, bolt_z_back - 2.6, 8.10, 10.25, bolt_z_back - 0.3, mat=fletch_mat)
        if state == "charged":
            # Distinct State-2 visual lock indicators: golden cocked nut + glowing charged side rail fins!
            m.cbox(8.0, 9.75, 11.2, 1.35, 0.9, 1.15, mat="gold")
            m.cbox(8.0, 10.15, 11.2, 0.75, 0.55, 0.75, mat="glow")
            m.box(7.15, 9.05, -2.6, 8.85, 9.48, -1.5, mat="glow")  # glowing charged broadhead barbs!

    return DISPLAY["crossbow"]


def build_knives(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    # Fanned pair of sleek throwing kunai/knives
    for ang, dx, dy in [(0.0, 0.0, 0.0), (22.5, -1.6, -0.5)]:
        rot = ([8.0, 4.5, 8.0], "z", ang) if ang else None
        # Ring pommel + wrapped handle
        m.cbox(8.0 + dx, 2.2 + dy, 8.0, 1.6, 1.6, 0.55, mat=trim, rot=rot)
        m.cbox(8.0 + dx, 5.2 + dy, 8.0, 0.9, 4.4, 0.75, mat="leather", rot=rot)
        # Aerodynamic diamond throwing leaf blade
        m.cbox(8.0 + dx, 10.6 + dy, 8.0, 1.9, 6.6, 0.48, mat="blade_light", rot=rot)
        m.cbox(8.0 + dx, 15.2 + dy, 8.0, 1.1, 3.0, 0.38, mat="blade_edge", rot=rot)
    if tier >= 2:
        m.cbox(8.0, 10.2, 8.0, 0.55, 4.2, 0.62, mat="glow")
    return DISPLAY["dagger"]


def build_chakram(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    # Hollow 3D octagonal razor throwing ring centered at (8, 8, 8)
    R = 5.4
    for i in range(8):
        ang = i * (math.pi / 4.0)
        cx = 8.0 + math.cos(ang) * R
        cy = 8.0 + math.sin(ang) * R
        rot_deg = -45.0 if i in (1, 5) else (45.0 if i in (3, 7) else 0.0)
        if i in (0, 4):
            m.cbox(cx, cy, 8.0, 1.65, 4.4, 0.65, mat="blade_light")
            m.cbox(cx + (0.75 if i == 0 else -0.75), cy, 8.0, 0.55, 4.8, 0.38, mat="blade_edge")
        elif i in (2, 6):
            m.cbox(cx, cy, 8.0, 4.4, 1.65, 0.65, mat="blade_light")
            m.cbox(cx, cy + (0.75 if i == 2 else -0.75), 8.0, 4.8, 0.55, 0.38, mat="blade_edge")
        else:
            m.cbox(cx, cy, 8.0, 4.0, 1.5, 0.62, mat="blade_edge", rot=([cx, cy, 8.0], "z", rot_deg))
    # Lower leather grip wrap + inner trim
    m.cbox(8.0, 2.7, 8.0, 3.6, 1.85, 0.95, mat="leather")
    m.cbox(8.0, 13.3, 8.0, 2.2, 1.8, 0.9, mat=trim)
    if tier >= 2:
        m.cbox(8.0, 13.3, 8.0, 1.2, 1.2, 1.05, mat="glow", rot=([8.0, 13.3, 8.0], "z", 45))
    return DISPLAY["chakram"]


def build_boomerang(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    # True aerodynamic 90-degree sweeping curved V-wing boomerang!
    m.cbox(8.0, 8.0, 8.0, 2.5, 2.5, 0.95, mat=trim)
    # Lower gripping wing angled down-right
    m.box(7.1, 1.4, 7.60, 8.9, 8.2, 8.40, mat="wood", rot=([8.0, 8.0, 8.0], "z", -22.5))
    m.box(7.0, 2.2, 7.52, 9.0, 5.2, 8.48, mat="leather", rot=([8.0, 8.0, 8.0], "z", -22.5))
    # Upper sweeping forward wing angled 45 deg toward -X!
    m.box(0.8, 7.1, 7.62, 8.2, 8.9, 8.38, mat="wood", rot=([8.0, 8.0, 8.0], "z", -22.5))
    m.box(0.6, 8.7, 7.80, 7.8, 9.35, 8.20, mat="blade_edge", rot=([8.0, 8.0, 8.0], "z", -22.5))
    m.cbox(1.4, 10.6, 8.0, 1.3, 1.3, 0.85, mat=trim)
    if tier >= 2:
        m.cbox(8.0, 8.0, 8.0, 1.4, 1.4, 1.15, mat="glow", rot=([8.0, 8.0, 8.0], "z", 45))
    return DISPLAY["dagger"]


def build_javelin(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    add_pole_shaft(m, -7.5, 21.5, r=0.48, mat="wood", band_mat=trim, tier=tier)
    # Feathered aerodynamic stabilizer fins at butt
    m.box(6.6, -6.8, 7.9, 9.4, -3.4, 8.1, mat="cloth")
    m.box(7.9, -6.8, 6.6, 8.1, -3.4, 9.4, mat="cloth")
    # Slim armor-piercing needle leaf head
    m.box(7.0, 21.6, 7.72, 9.0, 25.0, 8.28, mat="blade_light")
    m.box(7.4, 24.9, 7.78, 8.6, 28.4, 8.22, mat="blade_edge")
    m.box(7.7, 28.3, 7.84, 8.3, 30.8, 8.16, mat="blade_edge")
    if tier >= 2:
        m.box(7.75, 22.0, 7.62, 8.25, 26.8, 8.38, mat="glow")
    return DISPLAY["polearm"]


def build_wand(m, tier):
    trim = "gold" if tier >= 2 else "metal_trim"
    m.cbox(8.0, 4.5, 8.0, 1.15, 5.2, 1.15, mat="leather")
    m.cbox(8.0, 1.5, 8.0, 1.45, 1.1, 1.45, mat=trim)
    m.cbox(8.0, 7.3, 8.0, 1.55, 0.85, 1.55, mat=trim)
    m.cbox(8.0, 11.4, 8.0, 0.92, 7.6, 0.92, mat="wood")
    m.cbox(8.0, 15.6, 8.0, 1.45, 0.85, 1.45, mat=trim)
    # Faceted glowing arcane crystal tip + tiny prongs
    add_crystal_core(m, 8.0, 17.6, 8.0, size=1.35, mat="glow")
    for sign in (-1, 1):
        m.box(8.0 + sign * 0.9 - 0.25, 15.8, 7.75, 8.0 + sign * 0.9 + 0.25, 17.6, 8.25, mat=trim)
    return DISPLAY["wand"]


def build_staff(m, tier):
    trim = "gold" if tier >= 1 else "metal_trim"
    add_pole_shaft(m, -10.0, 22.0, r=0.62, mat="wood", band_mat=trim, tier=tier)
    # Ornate curved metallic cradle housing a levitating crystal
    m.cbox(8.0, 22.6, 8.0, 2.4, 1.4, 2.4, mat=trim)
    for sign in (-1, 1):
        m.box(8.0 + sign * 2.1 - 0.4, 23.0, 7.55, 8.0 + sign * 2.1 + 0.4, 28.4, 8.45,
              mat=trim, rot=([8.0 + sign * 1.4, 23.4, 8.0], "z", -sign * 22.5))
        m.box(7.55, 23.0, 8.0 + sign * 2.1 - 0.4, 8.45, 28.4, 8.0 + sign * 2.1 + 0.4,
              mat=trim, rot=([8.0, 23.4, 8.0 + sign * 1.4], "x", sign * 22.5))
    # Floating luminous arcane crystal sphere in cradle
    add_crystal_core(m, 8.0, 26.6, 8.0, size=2.3, mat="glow")
    m.cbox(8.0, 30.2, 8.0, 1.6, 0.7, 1.6, mat=trim, rot=([8.0, 30.2, 8.0], "y", 45))
    return DISPLAY["polearm"]


def build_orb(m, tier):
    trim = "gold" if tier >= 1 else "metal_trim"
    # Faceted glowing arcane crystal sphere cradled by nested tilted gyroscopic rune rings!
    m.cbox(8.0, 8.2, 8.0, 4.4, 4.4, 4.4, mat="glow")
    m.cbox(8.0, 8.2, 8.0, 3.8, 5.2, 3.8, mat="gem", rot=([8.0, 8.2, 8.0], "y", 45))
    m.cbox(8.0, 8.2, 8.0, 5.2, 3.8, 3.8, mat="gem", rot=([8.0, 8.2, 8.0], "z", 45))
    # Outer equatorial & tilted metal rune rings
    for s1, s2 in [(-3.6, 3.6)]:
        for d in (s1, s2):
            m.cbox(8.0 + d, 8.2, 8.0, 0.7, 0.7, 7.4, mat=trim, rot=([8.0, 8.2, 8.0], "z", 22.5))
            m.cbox(8.0, 8.2, 8.0 + d, 7.4, 0.7, 0.7, mat=trim, rot=([8.0, 8.2, 8.0], "z", 22.5))
    # Second vertical ring
    for d in (-3.9, 3.9):
        m.cbox(8.0, 8.2 + d, 8.0, 7.8, 0.65, 0.65, mat="metal_trim", rot=([8.0, 8.2, 8.0], "x", 45))
        m.cbox(8.0 + d, 8.2, 8.0, 0.65, 7.8, 0.65, mat="metal_trim", rot=([8.0, 8.2, 8.0], "x", 45))
    return DISPLAY["orb"]


def build_scepter(m, tier):
    trim = "gold" if tier >= 1 else "metal_trim"
    add_grip(m, 0.5, 11.5, 1.15, 1.15, mat="wood_dark", pommel_mat=trim, ring_mat=trim, tier=tier)
    m.cbox(8.0, 4.5, 8.0, 1.35, 5.0, 1.35, mat="leather")
    # Royal flanged scepter crown head
    m.cbox(8.0, 13.0, 8.0, 2.6, 1.8, 2.6, mat=trim)
    for ang in (0.0, 45.0):
        m.cbox(8.0, 16.5, 8.0, 5.2, 5.2, 0.65, mat=trim, rot=([8.0, 16.5, 8.0], "y", ang))
        m.cbox(8.0, 16.5, 8.0, 0.65, 5.2, 5.2, mat=trim, rot=([8.0, 16.5, 8.0], "y", ang))
    add_crystal_core(m, 8.0, 16.8, 8.0, size=2.1, mat="glow")
    m.cbox(8.0, 20.6, 8.0, 1.2, 2.2, 1.2, mat=trim)
    return DISPLAY["sword_std"]


def build_runefocus(m, tier):
    trim = "gold" if tier >= 1 else "metal_trim"
    # Floating beveled darkstone arcane rune monolith tablet with gold corner brackets & sigil core!
    m.cbox(8.0, 8.2, 8.0, 5.6, 8.4, 1.5, mat="dark_metal")
    m.cbox(8.0, 8.2, 8.0, 4.6, 7.4, 1.8, mat="rune_metal")
    # 4 sculpted gold corner brackets
    for sx in (-2.7, 2.7):
        for sy in (-3.9, 3.9):
            m.cbox(8.0 + sx, 8.2 + sy, 8.0, 1.5, 1.5, 2.0, mat=trim)
    # Central luminous runic diamond crystal
    add_crystal_core(m, 8.0, 8.2, 8.0, size=1.85, mat="glow")
    return DISPLAY["orb"]


def build_wraps(m, tier):
    trim = "gold" if tier >= 2 else "cloth"
    # Layered martial cloth fist bandages wrapping the hand + trailing ribbon
    m.cbox(8.0, 8.0, 8.2, 4.6, 4.6, 5.0, mat="bone")
    m.cbox(8.0, 8.0, 11.4, 4.8, 4.8, 2.4, mat="cloth")
    # Overlapping knuckle bandage bands
    for z in (6.0, 7.4, 8.8, 10.2):
        m.cbox(8.0, 8.0, z, 4.9, 4.9, 0.72, mat="bone" if int(z) % 2 == 0 else trim)
    # Trailing loose cloth wrap streaming behind wrist (+Z)
    m.box(9.8, 6.4, 11.8, 10.5, 8.6, 15.8, mat="cloth", rot=([10.1, 7.8, 12.0], "x", -22.5))
    if tier >= 2:
        m.cbox(8.0, 10.45, 7.5, 2.4, 0.4, 2.4, mat="glow", rot=([8.0, 10.45, 7.5], "y", 45))
    return DISPLAY["fist"]


# ---------------------------------------------------------------------------
# 4 Base Guns (all built cleanly facing -Z forward!)
# ---------------------------------------------------------------------------
def build_gun_pistol(m):
    # Barrel & slide facing -Z (muzzle at Z=0.5, rear hammer at Z=11.5)
    m.box(7.0, 9.0, 1.2, 9.0, 11.4, 11.5, mat="blade_light")
    m.box(7.35, 9.5, 0.2, 8.65, 10.9, 1.4, mat="dark_metal")
    # Lower frame & trigger guard
    m.box(7.15, 7.8, 2.2, 8.85, 9.0, 11.2, mat="dark_metal")
    m.box(7.6, 5.8, 7.0, 8.4, 6.25, 9.8, mat="gold")
    m.box(7.6, 5.8, 7.0, 8.4, 7.8, 7.45, mat="gold")
    m.box(7.8, 6.5, 8.3, 8.2, 7.8, 8.75, mat="gold")
    # Ergonomically swept-back wooden pistol grip (bottom tilts toward +Z, away from muzzle!)
    m.box(7.05, 2.6, 9.2, 8.95, 8.4, 11.6, mat="wood", rot=([8.0, 8.2, 10.4], "x", -22.5))
    m.box(6.95, 2.0, 9.0, 9.05, 2.9, 11.8, mat="gold", rot=([8.0, 8.2, 10.4], "x", -22.5))
    # Iron sights & hammer
    m.box(7.75, 11.4, 1.5, 8.25, 12.1, 2.3, mat="gold")
    m.box(7.25, 11.4, 10.4, 8.75, 12.0, 11.2, mat="dark_metal")
    m.box(7.6, 10.5, 11.4, 8.4, 12.0, 12.4, mat="gold", rot=([8.0, 10.8, 11.5], "x", -22.5))
    return DISPLAY["gun_pistol"]


def build_gun_rifle(m):
    # Long precision barrel facing -Z (muzzle at Z=-8.5, buttstock at Z=17.5)
    m.box(7.35, 9.2, -8.5, 8.65, 10.5, 7.0, mat="blade_light")
    m.box(7.2, 9.0, -9.2, 8.8, 10.7, -8.0, mat="dark_metal")  # muzzle brake
    # Receiver & bolt action handle
    m.box(6.9, 8.0, 4.5, 9.1, 10.8, 11.6, mat="dark_metal")
    m.box(9.0, 9.2, 7.8, 10.6, 9.8, 8.5, mat="gold")
    # Full wooden forend & stock
    m.box(7.0, 7.6, -2.5, 9.0, 9.2, 7.5, mat="wood")
    m.box(7.1, 5.2, 11.2, 8.9, 9.2, 17.8, mat="wood", rot=([8.0, 8.4, 11.4], "x", 22.5))
    m.box(7.0, 4.8, 17.2, 9.0, 9.0, 18.2, mat="metal_trim", rot=([8.0, 8.4, 11.4], "x", 22.5))
    # Magazine & trigger guard
    m.box(7.35, 5.2, 5.5, 8.65, 8.0, 8.2, mat="dark_metal")
    m.box(7.6, 6.2, 8.2, 8.4, 6.65, 11.0, mat="gold")
    # Top brass telescopic sniper scope
    m.box(7.55, 10.8, 5.4, 8.45, 11.6, 6.4, mat="gold")
    m.box(7.55, 10.8, 9.4, 8.45, 11.6, 10.4, mat="gold")
    m.box(7.25, 11.4, 3.2, 8.75, 12.9, 11.6, mat="dark_metal")
    m.box(7.1, 11.25, 2.2, 8.9, 13.05, 3.4, mat="gold")
    m.box(7.3, 11.5, 2.0, 8.7, 12.8, 2.3, mat="glow")
    return DISPLAY["gun_long"]


def build_gun_shotgun(m):
    # Heavy side-by-side double barrel facing -Z
    m.box(6.6, 9.0, -5.5, 7.9, 10.5, 8.2, mat="blade_light")
    m.box(8.1, 9.0, -5.5, 9.4, 10.5, 8.2, mat="blade_light")
    m.box(6.5, 8.8, -6.0, 9.5, 10.7, -4.6, mat="gold")  # muzzle band
    m.box(6.7, 8.6, 0.4, 9.3, 10.6, 1.6, mat="gold")    # mid barrel band
    # Chunky wooden pump/foregrip
    m.box(6.75, 7.4, -2.2, 9.25, 9.0, 4.8, mat="wood")
    # Brass-trimmed receiver & wooden stock
    m.box(6.7, 7.6, 6.2, 9.3, 10.8, 11.8, mat="dark_metal")
    m.box(6.65, 8.4, 7.0, 9.35, 9.8, 10.8, mat="metal_trim")
    m.box(7.0, 4.8, 11.4, 9.0, 9.0, 17.6, mat="wood", rot=([8.0, 8.2, 11.6], "x", 22.5))
    m.box(7.55, 6.0, 8.2, 8.45, 6.5, 11.0, mat="gold")
    return DISPLAY["gun_long"]


def build_gun_cannon(m):
    # Heavy reinforced bronze-banded hand-cannon facing -Z
    m.box(6.0, 7.8, -5.8, 10.0, 11.8, 8.8, mat="dark_metal")
    # Flared bell muzzle
    m.box(5.4, 7.2, -7.2, 10.6, 12.4, -5.2, mat="metal_trim")
    m.box(5.2, 7.0, -7.8, 10.8, 12.6, -6.9, mat="gold")
    # Reinforced bronze barrel bands
    for zb in (-3.2, 0.8, 4.8, 8.0):
        m.box(5.8, 7.6, zb, 10.2, 12.0, zb + 1.0, mat="gold")
    # Heavy oak cannon cradle stock & recoil grip
    m.box(6.4, 5.8, -1.0, 9.6, 8.0, 11.8, mat="wood")
    m.box(6.8, 3.6, 10.8, 9.2, 8.2, 16.4, mat="wood_dark", rot=([8.0, 7.6, 11.0], "x", 22.5))
    m.box(7.3, 4.2, 7.2, 8.7, 6.2, 9.2, mat="leather")
    m.cbox(8.0, 12.2, 6.4, 1.4, 1.0, 2.2, mat="glow")
    return DISPLAY["gun_cannon"]


ARMORY_BUILDERS = {
    "longsword": build_longsword,
    "claymore": build_claymore,
    "katana": build_katana,
    "rapier": build_rapier,
    "scimitar": build_scimitar,
    "dagger": build_dagger,
    "twinblades": build_twinblades,
    "cleaver": build_cleaver,
    "spear": build_spear,
    "glaive": build_glaive,
    "halberd": build_halberd,
    "scythe": build_scythe,
    "lance": build_lance,
    "trident": build_trident,
    "battleaxe": build_battleaxe,
    "greataxe": build_greataxe,
    "handaxe": build_handaxe,
    "warhammer": build_warhammer,
    "mace": build_mace,
    "flail": build_flail,
    "whip": build_whip,
    "sickles": build_sickles,
    "gauntlets": build_gauntlets,
    "claws": build_claws,
    "nunchaku": build_nunchaku,
    "bostaff": build_bostaff,
    "shortbow": build_bow,
    "longbow": build_bow,
    "crossbow": build_crossbow,
    "repeater": build_crossbow,
    "knives": build_knives,
    "chakram": build_chakram,
    "boomerang": build_boomerang,
    "javelin": build_javelin,
    "wand": build_wand,
    "staff": build_staff,
    "orb": build_orb,
    "scepter": build_scepter,
    "runefocus": build_runefocus,
    "wraps": build_wraps,
}

TIERS = ["iron", "steel", "arcane", "soulforged"]


def save_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, separators=(",", ":"))


def generate_armory_and_guns(models_dir, tex_items_dir):
    generate_all_atlases(tex_items_dir)
    count = 0
    for wtype, fn in ARMORY_BUILDERS.items():
        for tier_idx, tier_name in enumerate(TIERS):
            base_name = f"arm_{wtype}_{tier_name}"
            tex_ref = f"undyingarcana:items/arm_mat_{tier_name}"

            if wtype in ("shortbow", "longbow"):
                is_long = (wtype == "longbow")
                overrides = [
                    {"predicate": {"pulling": 1}, "model": f"undyingarcana:item/{base_name}_pulling_0"},
                    {"predicate": {"pulling": 1, "pull": 0.65}, "model": f"undyingarcana:item/{base_name}_pulling_1"},
                    {"predicate": {"pulling": 1, "pull": 0.9}, "model": f"undyingarcana:item/{base_name}_pulling_2"},
                ]
                mb = ModelBuilder(tex_ref)
                disp = build_bow(mb, tier_idx, is_long=is_long, pull_stage=-1)
                save_json(os.path.join(models_dir, f"{base_name}.json"), mb.build(disp, overrides))
                count += 1
                for ps in (0, 1, 2):
                    mb = ModelBuilder(tex_ref)
                    disp = build_bow(mb, tier_idx, is_long=is_long, pull_stage=ps)
                    save_json(os.path.join(models_dir, f"{base_name}_pulling_{ps}.json"), mb.build(disp))
                    count += 1

            elif wtype in ("crossbow", "repeater"):
                is_rep = (wtype == "repeater")
                overrides = [
                    {"predicate": {"pulling": 1}, "model": f"undyingarcana:item/{base_name}_pulling_0"},
                    {"predicate": {"pulling": 1, "pull": 0.50}, "model": f"undyingarcana:item/{base_name}_pulling_1"},
                    {"predicate": {"pulling": 1, "pull": 0.85}, "model": f"undyingarcana:item/{base_name}_pulling_2"},
                    {"predicate": {"charged": 1}, "model": f"undyingarcana:item/{base_name}_charged"},
                ]
                mb = ModelBuilder(tex_ref)
                disp = build_crossbow(mb, tier_idx, is_repeater=is_rep, state="idle")
                save_json(os.path.join(models_dir, f"{base_name}.json"), mb.build(disp, overrides))
                count += 1
                for st in ("pulling_0", "pulling_1", "pulling_2", "charged"):
                    mb = ModelBuilder(tex_ref)
                    disp = build_crossbow(mb, tier_idx, is_repeater=is_rep, state=st)
                    save_json(os.path.join(models_dir, f"{base_name}_{st}.json"), mb.build(disp))
                    count += 1

            elif wtype in ("flail", "whip", "nunchaku"):
                overrides = [
                    {"predicate": {"undyingarcana:swing": 0.01}, "model": f"undyingarcana:item/{base_name}_swing_0"},
                    {"predicate": {"undyingarcana:swing": 0.34}, "model": f"undyingarcana:item/{base_name}_swing_1"},
                    {"predicate": {"undyingarcana:swing": 0.67}, "model": f"undyingarcana:item/{base_name}_swing_2"},
                ]
                mb = ModelBuilder(tex_ref)
                disp = fn(mb, tier_idx, swing_stage=0)
                save_json(os.path.join(models_dir, f"{base_name}.json"), mb.build(disp, overrides))
                count += 1
                for ss in (1, 2, 3):
                    mb = ModelBuilder(tex_ref)
                    disp = fn(mb, tier_idx, swing_stage=ss)
                    save_json(os.path.join(models_dir, f"{base_name}_swing_{ss-1}.json"), mb.build(disp))
                    count += 1
            else:
                mb = ModelBuilder(tex_ref)
                disp = fn(mb, tier_idx)
                save_json(os.path.join(models_dir, f"{base_name}.json"), mb.build(disp))
                count += 1

    # 4 Base Guns
    for gname, gfn in [
        ("gun_pistol", build_gun_pistol),
        ("gun_rifle", build_gun_rifle),
        ("gun_shotgun", build_gun_shotgun),
        ("gun_cannon", build_gun_cannon),
    ]:
        mb = ModelBuilder(f"undyingarcana:items/{gname}_atlas")
        disp = gfn(mb)
        save_json(os.path.join(models_dir, f"{gname}.json"), mb.build(disp))
        count += 1

    print(f"Generated {count} Armory & Base Gun 3D JSON models in {models_dir}")


if __name__ == "__main__":
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "undyingarcana"))
    generate_armory_and_guns(os.path.join(root, "models", "item"), os.path.join(root, "textures", "items"))
