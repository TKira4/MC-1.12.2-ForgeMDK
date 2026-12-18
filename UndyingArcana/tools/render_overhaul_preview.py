"""
Real 3D textured Z-buffered software renderer (NumPy + Pillow) for visually QA'ing:
  1. Crossbow & Repeater 2-State progression (Unloaded -> Pulling 0/1/2 -> Charged)
  2. All 40 Armory 3D weapons + 4 Base Guns
  3. All 24 Bespoke 3D Legendary Weapons
  4. All 3 Mythic Armor sets (Front 3/4 + Back 3/4 worn on Steve biped + 12 RPG item icons)
"""
import os
import json
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFont

REPO = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
ASSETS = os.path.join(REPO, "src", "main", "resources", "assets", "undyingarcana")
MODELS_DIR = os.path.join(ASSETS, "models", "item")
TEX_ITEMS = os.path.join(ASSETS, "textures", "items")
TEX_ARMOR = os.path.join(ASSETS, "textures", "models", "armor")
ART_DIR = r"C:\Users\IMBA\.gemini\antigravity\brain\86f45dff-a16c-48ac-9e8a-8def60c30931"

TEX_CACHE = {}


def load_tex(path):
    if path not in TEX_CACHE:
        TEX_CACHE[path] = np.asarray(Image.open(path).convert("RGBA"), dtype=np.float32)
    return TEX_CACHE[path]


def rot_matrix(axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    if axis == "x":
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]], dtype=np.float32)
    if axis == "y":
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]], dtype=np.float32)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]], dtype=np.float32)


def _mc_box_tris(x1, y1, z1, x2, y2, z2, faces_uv, rot=None):
    """Return list of (v0, v1, v2, uv0, uv1, uv2, normal) for an MC JSON element."""
    # 8 corners
    c = np.array([
        [x1, y1, z1], [x2, y1, z1], [x2, y2, z1], [x1, y2, z1],  # 0..3 north (-z)
        [x1, y1, z2], [x2, y1, z2], [x2, y2, z2], [x1, y2, z2],  # 4..7 south (+z)
    ], dtype=np.float32)
    if rot is not None:
        orig = np.array(rot["origin"], dtype=np.float32)
        R = rot_matrix(rot["axis"], rot["angle"])
        c = (c - orig) @ R.T + orig
    # Face quad indices (CCW looking from outside)
    fdefs = [
        ("north", (1, 0, 3, 2)),
        ("south", (4, 5, 6, 7)),
        ("west",  (0, 4, 7, 3)),
        ("east",  (5, 1, 2, 6)),
        ("up",    (3, 7, 6, 2)),
        ("down",  (0, 1, 5, 4)),
    ]
    tris = []
    for fname, (i0, i1, i2, i3) in fdefs:
        if fname not in faces_uv:
            continue
        u1, v1, u2, v2 = faces_uv[fname]["uv"]
        u1, v1, u2, v2 = u1 / 16.0, v1 / 16.0, u2 / 16.0, v2 / 16.0
        p0, p1, p2, p3 = c[i0], c[i1], c[i2], c[i3]
        n = np.cross(p1 - p0, p2 - p0)
        nl = np.linalg.norm(n)
        if nl < 1e-6:
            continue
        n /= nl
        uv0, uv1, uv2, uv3 = (u1, v2), (u2, v2), (u2, v1), (u1, v1)
        tris.append((p0, p1, p2, uv0, uv1, uv2, n))
        tris.append((p0, p2, p3, uv0, uv2, uv3, n))
    return tris


def rasterize_tris(tris, tex, W, H, yaw=35.0, pitch=-18.0, bg=(20, 22, 30), auto_fit=True, cam_center=None, cam_scale=None, roll=0.0):
    """Fast vectorized Z-buffered textured triangle rasterizer with key+rim shading."""
    fb = np.zeros((H, W, 3), dtype=np.float32)
    # Subtle dark studio gradient background
    gy = np.linspace(0, 1, H, dtype=np.float32)[:, None, None]
    fb[:, :, 0] = bg[0] * (1.2 - 0.35 * gy[:, :, 0])
    fb[:, :, 1] = bg[1] * (1.2 - 0.35 * gy[:, :, 0])
    fb[:, :, 2] = bg[2] * (1.25 - 0.30 * gy[:, :, 0])
    zb = np.full((H, W), -1e9, dtype=np.float32)

    if not tris:
        return Image.fromarray(np.clip(fb, 0, 255).astype(np.uint8), "RGB")

    # View rotation matrix
    R = rot_matrix("z", roll) @ rot_matrix("x", pitch) @ rot_matrix("y", yaw)
    pts = np.array([[t[0], t[1], t[2]] for t in tris], dtype=np.float32).reshape(-1, 3)
    pts_v = pts @ R.T
    if auto_fit:
        mn = pts_v.min(axis=0)
        mx = pts_v.max(axis=0)
        ctr = (mn + mx) * 0.5
        span = max(mx[0] - mn[0], mx[1] - mn[1], 1.0)
        sc = min(W, H) * 0.78 / span
    else:
        ctr = np.array(cam_center, dtype=np.float32) @ R.T
        sc = cam_scale

    th, tw = tex.shape[0], tex.shape[1]
    light_key = np.array([0.45, 0.72, 0.53], dtype=np.float32)
    light_key /= np.linalg.norm(light_key)
    light_rim = np.array([-0.62, 0.38, -0.68], dtype=np.float32)
    light_rim /= np.linalg.norm(light_rim)

    for (p0, p1, p2, uv0, uv1, uv2, n) in tris:
        v0 = (p0 @ R.T - ctr) * sc
        v1 = (p1 @ R.T - ctr) * sc
        v2 = (p2 @ R.T - ctr) * sc
        nv = n @ R.T
        # Screen coords (x right, y down)
        sx0, sy0, sz0 = v0[0] + W * 0.5, -v0[1] + H * 0.5, v0[2]
        sx1, sy1, sz1 = v1[0] + W * 0.5, -v1[1] + H * 0.5, v1[2]
        sx2, sy2, sz2 = v2[0] + W * 0.5, -v2[1] + H * 0.5, v2[2]

        area = (sx1 - sx0) * (sy2 - sy0) - (sy1 - sy0) * (sx2 - sx0)
        if abs(area) < 0.05:
            continue
        x_min = max(0, int(math.floor(min(sx0, sx1, sx2))))
        x_max = min(W - 1, int(math.ceil(max(sx0, sx1, sx2))))
        y_min = max(0, int(math.floor(min(sy0, sy1, sy2))))
        y_max = min(H - 1, int(math.ceil(max(sy0, sy1, sy2))))
        if x_min > x_max or y_min > y_max:
            continue

        xs = np.arange(x_min, x_max + 1, dtype=np.float32) + 0.5
        ys = np.arange(y_min, y_max + 1, dtype=np.float32) + 0.5
        gx, gy = np.meshgrid(xs, ys)

        w0 = ((sx1 - gx) * (sy2 - gy) - (sy1 - gy) * (sx2 - gx)) / area
        w1 = ((sx2 - gx) * (sy0 - gy) - (sy2 - gy) * (sx0 - gx)) / area
        w2 = 1.0 - w0 - w1
        mask = (w0 >= -1e-4) & (w1 >= -1e-4) & (w2 >= -1e-4)
        if not np.any(mask):
            continue

        z = w0 * sz0 + w1 * sz1 + w2 * sz2
        sub_z = zb[y_min:y_max+1, x_min:x_max+1]
        vis = mask & (z > sub_z)
        if not np.any(vis):
            continue

        u = np.clip(w0 * uv0[0] + w1 * uv1[0] + w2 * uv2[0], 0.0, 0.999)
        v = np.clip(w0 * uv0[1] + w1 * uv1[1] + w2 * uv2[1], 0.0, 0.999)
        tx = np.clip((u * tw).astype(np.int32), 0, tw - 1)
        ty = np.clip((v * th).astype(np.int32), 0, th - 1)
        sample = tex[ty, tx]
        vis = vis & (sample[:, :, 3] > 20.0)
        if not np.any(vis):
            continue

        # Smooth directional + hemisphere lighting (double-sided safe)
        nd = abs(float(np.dot(nv, light_key)))
        nr = max(0.0, float(np.dot(nv, light_rim)))
        shade = 0.42 + 0.62 * nd + 0.16 * nr
        # Keep bright emissive glow vivid!
        lit = sample[:, :, :3] * shade

        sub_z[vis] = z[vis]
        sub_fb = fb[y_min:y_max+1, x_min:x_max+1]
        sub_fb[vis] = np.clip(lit[vis], 0, 255)

    return Image.fromarray(np.clip(fb, 0, 255).astype(np.uint8), "RGB")


def render_item_model(model_name, W=220, H=220, yaw=38.0, pitch=-18.0, roll=0.0, bg=(20, 22, 30)):
    with open(os.path.join(MODELS_DIR, f"{model_name}.json"), "r", encoding="utf-8") as f:
        data = json.load(f)
    tex_ref = data["textures"]["t"].split("/")[-1]
    tex = load_tex(os.path.join(TEX_ITEMS, f"{tex_ref}.png"))
    tris = []
    for el in data["elements"]:
        x1, y1, z1 = el["from"]
        x2, y2, z2 = el["to"]
        tris.extend(_mc_box_tris(x1, y1, z1, x2, y2, z2, el["faces"], el.get("rotation")))
    return rasterize_tris(tris, tex, W, H, yaw=yaw, pitch=pitch, roll=roll, bg=bg)


# ---------------------------------------------------------------------------
# Mythic Armor 3D Biped Renderer (uses exact ModelBiped + MythicArmorGeometry coords!)
# ---------------------------------------------------------------------------
def _modelbox_tris_mc(bx, by, bz, bw, bh, bd, u, v, tw, th, mat4, inflate=0.0):
    """Build MC ModelBox triangles in entity-up space (+Y UP, -Z FRONT) from ModelBiped coords (+Y DOWN!)."""
    x1, y1, z1 = bx - inflate, by - inflate, bz - inflate
    x2, y2, z2 = bx + bw + inflate, by + bh + inflate, bz + bd + inflate
    # Transform corners by hierarchical ModelRenderer matrix (in MC model space where +Y is DOWN, -Z is FRONT)
    corners = np.array([
        [x1, y1, z1, 1], [x2, y1, z1, 1], [x2, y2, z1, 1], [x1, y2, z1, 1],  # 0..3 front (-z)
        [x1, y1, z2, 1], [x2, y1, z2, 1], [x2, y2, z2, 1], [x1, y2, z2, 1],  # 4..7 back (+z)
    ], dtype=np.float32)
    world = (corners @ mat4.T)[:, :3]
    # Flip Y for viewer (+Y up)
    world[:, 1] = -world[:, 1]
    # Unfolded MC ModelBox UVs
    uv_faces = [
        ((0, 1, 2, 3), (u + bd, v + bd, u + bd + bw, v + bd + bh)),                  # front (-z)
        ((5, 4, 7, 6), (u + 2*bd + bw, v + bd, u + 2*bd + 2*bw, v + bd + bh)),       # back (+z)
        ((4, 0, 3, 7), (u, v + bd, u + bd, v + bd + bh)),                            # right (-x)
        ((1, 5, 6, 2), (u + bd + bw, v + bd, u + 2*bd + bw, v + bd + bh)),           # left (+x)
        ((4, 5, 1, 0), (u + bd, v, u + bd + bw, v + bd)),                            # top (-y MC -> +y up)
        ((3, 2, 6, 7), (u + bd + bw, v, u + bd + 2*bw, v + bd)),                     # bottom (+y MC)
    ]
    tris = []
    for (i0, i1, i2, i3), (u1, v1, u2, v2) in uv_faces:
        p0, p1, p2, p3 = world[i0], world[i1], world[i2], world[i3]
        n = np.cross(p1 - p0, p2 - p0)
        nl = np.linalg.norm(n)
        if nl < 1e-6:
            continue
        n /= nl
        uv0 = (u1 / tw, v1 / th)
        uv1 = (u2 / tw, v1 / th)
        uv2 = (u2 / tw, v2 / th)
        uv3 = (u1 / tw, v2 / th)
        tris.append((p0, p1, p2, uv0, uv1, uv2, n))
        tris.append((p0, p2, p3, uv0, uv2, uv3, n))
    return tris


def _mc_part_mat(px, py, pz, rx, ry, rz):
    """MC ModelRenderer transform: T(p) * Rz(rz) * Ry(ry) * Rx(rx)."""
    M = np.eye(4, dtype=np.float32)
    R = rot_matrix("z", math.degrees(rz)) @ rot_matrix("y", math.degrees(ry)) @ rot_matrix("x", math.degrees(rx))
    M[:3, :3] = R
    M[:3, 3] = [px, py, pz]
    return M


def render_mythic_armor_set(path, specs, yaw=28.0, pitch=-8.0, W=340, H=440):
    tex1 = load_tex(os.path.join(TEX_ARMOR, f"{path}_mythic_layer_1.png"))
    tex2 = load_tex(os.path.join(TEX_ARMOR, f"{path}_mythic_layer_2.png"))
    # Slight heroic contrapposto stance!
    roots = {
        "head":     _mc_part_mat(0, 0, 0, 0.04, -0.10, 0),
        "body":     _mc_part_mat(0, 0, 0, 0, 0, 0),
        "rightArm": _mc_part_mat(-5, 2, 0, -0.16, 0, 0.14),
        "leftArm":  _mc_part_mat(5, 2, 0, 0.12, 0, -0.14),
        "rightLeg": _mc_part_mat(-1.9, 12, 0, -0.10, 0, 0.04),
        "leftLeg":  _mc_part_mat(1.9, 12, 0, 0.10, 0, -0.04),
    }
    # Base Steve mannequin (subtle dark silhouette underneath open helmet/joints)
    mannequin_tex = np.full((16, 16, 4), [48, 44, 54, 255], dtype=np.float32)
    mannequin_tex[4:10, 4:12, :3] = [188, 152, 126]  # skin tone for face

    # Combine layer1 + layer2 into one composite atlas (stacked vertically 512x1024 -> easy single Z-buffer pass!)
    H1, W1 = tex1.shape[0], tex1.shape[1]
    comb = np.zeros((H1 * 2, W1, 4), dtype=np.float32)
    comb[:H1, :W1] = tex1
    comb[H1:, :W1] = tex2
    # Put skin swatch at bottom-right of layer2 unused corner (u=112..128, v=112..128 of layer2)
    comb[H1 + 112*4:H1 + 128*4, 112*4:128*4] = [188, 152, 126, 255]
    comb[H1 + 96*4:H1 + 112*4, 112*4:128*4] = [34, 34, 42, 255]

    tris = []
    # Inner dark mannequin + face
    tris.extend(_modelbox_tris_mc(-4, -8, -4, 8, 8, 8, 112, 128 + 112, 128, 256, roots["head"], 0.0))
    tris.extend(_modelbox_tris_mc(-4, 0, -2, 8, 12, 4, 112, 128 + 96, 128, 256, roots["body"], 0.0))
    tris.extend(_modelbox_tris_mc(-3, -2, -2, 4, 12, 4, 112, 128 + 96, 128, 256, roots["rightArm"], 0.0))
    tris.extend(_modelbox_tris_mc(-1, -2, -2, 4, 12, 4, 112, 128 + 96, 128, 256, roots["leftArm"], 0.0))
    tris.extend(_modelbox_tris_mc(-2, 0, -2, 4, 12, 4, 112, 128 + 96, 128, 256, roots["rightLeg"], 0.0))
    tris.extend(_modelbox_tris_mc(-2, 0, -2, 4, 12, 4, 112, 128 + 96, 128, 256, roots["leftLeg"], 0.0))

    # Base Armor Layer 1 (HEAD, CHEST, ARMS, BOOTS -> v offset 0 in 128x256)
    tris.extend(_modelbox_tris_mc(-4, -8, -4, 8, 8, 8, 0, 0, 128, 256, roots["head"], 0.85))
    tris.extend(_modelbox_tris_mc(-4, 0, -2, 8, 12, 4, 16, 16, 128, 256, roots["body"], 0.85))
    tris.extend(_modelbox_tris_mc(-3, -2, -2, 4, 12, 4, 40, 16, 128, 256, roots["rightArm"], 0.85))
    tris.extend(_modelbox_tris_mc(-1, -2, -2, 4, 12, 4, 40, 16, 128, 256, roots["leftArm"], 0.85))
    tris.extend(_modelbox_tris_mc(-2, 0, -2, 4, 12, 4, 0, 16, 128, 256, roots["rightLeg"], 0.85))
    tris.extend(_modelbox_tris_mc(-2, 0, -2, 4, 12, 4, 0, 16, 128, 256, roots["leftLeg"], 0.85))

    # Base Armor Layer 2 (LEGS -> v offset +128 in 128x256)
    tris.extend(_modelbox_tris_mc(-4, 0, -2, 8, 12, 4, 16, 128 + 16, 128, 256, roots["body"], 0.5))
    tris.extend(_modelbox_tris_mc(-2, 0, -2, 4, 12, 4, 0, 128 + 16, 128, 256, roots["rightLeg"], 0.5))
    tris.extend(_modelbox_tris_mc(-2, 0, -2, 4, 12, 4, 0, 128 + 16, 128, 256, roots["leftLeg"], 0.5))

    # All custom 3D Mythic Armor parts!
    mats = dict(roots)
    for p in specs[path]:
        M = mats[p["parent"]] @ _mc_part_mat(p["px"], p["py"], p["pz"], p["rx"], p["ry"], p["rz"])
        mats[p["name"]] = M
        v_off = 128 if p["slot"] == "LEGS" else 0
        tris.extend(_modelbox_tris_mc(p["bx"], p["by"], p["bz"], p["w"], p["h"], p["d"],
                                      p["u"], v_off + p["v"], 128, 256, M, 0.0))

    return rasterize_tris(tris, comb, W, H, yaw=yaw, pitch=pitch, bg=(18, 20, 28))


def make_sheet(title, cells, cols, cell_w, cell_h, out_path):
    rows = math.ceil(len(cells) / cols)
    pad = 10
    hdr = 44
    W = cols * (cell_w + pad) + pad
    H = hdr + rows * (cell_h + pad) + pad
    sheet = Image.new("RGB", (W, H), (12, 13, 19))
    dr = ImageDraw.Draw(sheet)
    dr.text((16, 12), title, fill=(242, 224, 174))
    for i, (label, img) in enumerate(cells):
        r, c = divmod(i, cols)
        x = pad + c * (cell_w + pad)
        y = hdr + r * (cell_h + pad)
        sheet.paste(img, (x, y))
        dr.rectangle([x, y, x + cell_w - 1, y + cell_h - 1], outline=(52, 56, 74))
        dr.rectangle([x + 1, y + cell_h - 22, x + cell_w - 2, y + cell_h - 2], fill=(14, 16, 24))
        dr.text((x + 6, y + cell_h - 18), label, fill=(224, 228, 240))
    sheet.save(out_path)
    print(f"Saved preview: {out_path} ({W}x{H})")


def main():
    # 1. Crossbow & Repeater 2-State Progression Sheet (3/4 + Top-Down 1st-Person Angle!)
    cb_cells = []
    for base, nice in [("arm_crossbow_iron", "Crossbow (Iron)"),
                       ("arm_crossbow_soulforged", "Crossbow (Soulforged)"),
                       ("arm_repeater_arcane", "Repeater (Arcane)")]:
        for suffix, st_lbl in [("", "State 1: Unloaded"),
                               ("_pulling_0", "Loading 33%"),
                               ("_pulling_1", "Loading 66%"),
                               ("_pulling_2", "Loading 100%"),
                               ("_charged", "STATE 2: CHARGED!")]:
            im = render_item_model(base + suffix, 230, 210, yaw=-138, pitch=28)
            cb_cells.append((f"{nice} | {st_lbl}", im))
    # Plus first-person sightline check row!
    for base, st_lbl in [("arm_crossbow_iron", "1P View: Crossbow Unloaded"),
                         ("arm_crossbow_iron_charged", "1P View: Crossbow CHARGED"),
                         ("arm_repeater_arcane", "1P View: Repeater Unloaded"),
                         ("arm_repeater_arcane_charged", "1P View: Repeater CHARGED"),
                         ("gun_pistol", "1P View: Pistol Forward (-Z)")]:
        im = render_item_model(base, 230, 210, yaw=-166, pitch=14)
        cb_cells.append((st_lbl, im))
    make_sheet("CROSSBOW & REPEATER 2-STATE OVERHAUL + 1P ORIENTATION CHECK", cb_cells, 5, 230, 210,
               os.path.join(ART_DIR, "preview_crossbow_states.png"))

    # 2. All 40 Armory Weapons (mixed across Iron/Steel/Arcane/Soulforged tiers) + 4 Base Guns!
    arm_types = [
        ("longsword", "steel"), ("claymore", "soulforged"), ("katana", "arcane"), ("rapier", "steel"),
        ("scimitar", "iron"), ("dagger", "steel"), ("twinblades", "soulforged"), ("cleaver", "iron"),
        ("spear", "iron"), ("glaive", "arcane"), ("halberd", "steel"), ("scythe", "soulforged"),
        ("lance", "arcane"), ("trident", "arcane"), ("battleaxe", "iron"), ("greataxe", "soulforged"),
        ("handaxe", "iron"), ("warhammer", "steel"), ("mace", "steel"), ("flail", "iron"),
        ("whip", "soulforged"), ("sickles", "steel"), ("gauntlets", "arcane"), ("claws", "soulforged"),
        ("nunchaku", "iron"), ("bostaff", "steel"), ("shortbow", "iron"), ("longbow", "arcane"),
        ("crossbow", "steel"), ("repeater", "arcane"), ("knives", "steel"), ("chakram", "arcane"),
        ("boomerang", "iron"), ("javelin", "steel"), ("wand", "arcane"), ("staff", "soulforged"),
        ("orb", "arcane"), ("scepter", "soulforged"), ("runefocus", "arcane"), ("wraps", "iron"),
    ]
    arm_cells = []
    for wt, tr in arm_types:
        mname = f"arm_{wt}_{tr}"
        if wt in ("crossbow", "repeater"):
            im = render_item_model(mname + "_charged", 185, 185, yaw=-135, pitch=28)
        elif wt in ("gauntlets", "claws", "wraps"):
            im = render_item_model(mname, 185, 185, yaw=-132, pitch=22)
        elif wt in ("orb", "runefocus"):
            im = render_item_model(mname, 185, 185, yaw=32, pitch=-18)
        elif wt in ("shortbow", "longbow"):
            im = render_item_model(mname + "_pulling_2", 185, 185, yaw=28, pitch=-12)
        else:
            im = render_item_model(mname, 185, 185, yaw=34, pitch=-16, roll=-24)
        arm_cells.append((f"{wt} ({tr})", im))
    for gn in ("gun_pistol", "gun_rifle", "gun_shotgun", "gun_cannon"):
        im = render_item_model(gn, 185, 185, yaw=-125, pitch=18)
        arm_cells.append((gn, im))
    make_sheet("ALL 40 ARMORY 3D WEAPON TYPES + 4 BASE GUNS", arm_cells, 8, 185, 185,
               os.path.join(ART_DIR, "preview_armory_showcase.png"))

    # 3. All 24 Bespoke Legendary Weapons!
    legends = [
        ("stormcaller", "Stormcaller (Katana)", "vert"),
        ("earthbreaker", "Earthbreaker (Hammer)", "vert"),
        ("bloodthirst", "Bloodthirst (Axe)", "vert"),
        ("frostfang", "Frostfang (Rapier)", "vert"),
        ("aegis_edge", "Aegis Edge (Sword)", "vert"),
        ("dawnbreaker", "Dawnbreaker (Greatsword)", "vert"),
        ("gravewarden", "Gravewarden (Halberd)", "vert"),
        ("shadowfang", "Shadowfang (Dagger)", "vert"),
        ("windpiercer_pulling_2", "Windpiercer (Longbow)", "bow"),
        ("starfall_pulling_2", "Starfall (Longbow)", "bow"),
        ("thunderstring_pulling_2", "Thunderstring (Bow)", "bow"),
        ("hydra_pulling_2", "Hydra (Bow)", "bow"),
        ("venomstring_pulling_2", "Venomstring (Bow)", "bow"),
        ("phoenix", "Phoenix Staff", "vert"),
        ("glacier", "Glacier Scepter", "vert"),
        ("stormlord", "Stormlord Rod", "vert"),
        ("lich", "Lich Staff", "vert"),
        ("gaia", "Gaia Staff", "vert"),
        ("archon", "Archon Staff", "vert"),
        ("seraph", "Seraph Staff", "vert"),
        ("peacemaker", "Peacemaker (Pistol)", "gun"),
        ("dragons_roar", "Dragon's Roar (Shotgun)", "gun"),
        ("widowmaker", "Widowmaker (Rifle)", "gun"),
        ("thunderclap", "Thunderclap (Cannon)", "gun"),
    ]
    leg_cells = []
    for key, lbl, kind in legends:
        if kind == "gun":
            im = render_item_model(f"legend_{key}", 220, 220, yaw=-126, pitch=18)
        elif kind == "bow":
            im = render_item_model(f"legend_{key}", 220, 220, yaw=28, pitch=-10)
        else:
            im = render_item_model(f"legend_{key}", 220, 220, yaw=32, pitch=-14, roll=-18)
        leg_cells.append((lbl, im))
    make_sheet("ALL 24 BESPOKE 3D LEGENDARY WEAPONS", leg_cells, 6, 220, 220,
               os.path.join(ART_DIR, "preview_legends_24.png"))

    # 4. All 3 Mythic Armor Sets (Front 3/4 + Back 3/4 + 64x64 RPG Item Icons!)
    with open(os.path.join(REPO, "tools", "mythic_armor_spec.json"), "r", encoding="utf-8") as f:
        specs = json.load(f)
    arm_sheet_cells = []
    for path, title in [("mythic_warrior", "Titan's Bulwark (Warrior)"),
                        ("mythic_ranger", "Windrunner (Ranger)"),
                        ("mythic_mage", "Archon's Vestments (Mage)")]:
        # Note: in MC model space front is -Z, so yaw=152 looks at front-3/4, yaw=-28 looks at back-3/4!
        front = render_mythic_armor_set(path, specs, yaw=154.0, pitch=-8.0, W=320, H=410)
        back = render_mythic_armor_set(path, specs, yaw=-28.0, pitch=-8.0, W=320, H=410)
        # Paste the 4 crisp 64x64 RPG item icons along the top-right/bottom corner of a composite card!
        card = Image.new("RGB", (650, 480), (16, 18, 26))
        card.paste(front, (0, 0))
        card.paste(back, (330, 0))
        dr = ImageDraw.Draw(card)
        dr.text((10, 6), "FRONT 3/4", fill=(180, 190, 210))
        dr.text((340, 6), "BACK 3/4", fill=(180, 190, 210))
        # Icon strip at bottom
        for k, sl in enumerate(("helmet", "chestplate", "leggings", "boots")):
            ic = Image.open(os.path.join(TEX_ITEMS, f"{path}_{sl}.png")).convert("RGBA")
            slot_bg = Image.new("RGBA", (64, 64), (28, 30, 42, 255))
            slot_bg.alpha_composite(ic)
            ix = 160 + k * 84
            card.paste(slot_bg.convert("RGB"), (ix, 412))
            dr.rectangle([ix, 412, ix + 63, 475], outline=(98, 86, 56))
        arm_sheet_cells.append((title, card))
    make_sheet("ALL 3 MYTHIC ARMOR SETS (3D FRONT + BACK + 64x64 RPG ICONS)", arm_sheet_cells, 3, 650, 480,
               os.path.join(ART_DIR, "preview_mythic_armor.png"))


if __name__ == "__main__":
    main()
