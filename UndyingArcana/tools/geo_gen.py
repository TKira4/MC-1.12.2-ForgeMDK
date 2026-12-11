"""Builds the mod's Blockbench models (Bedrock .geo.json) and paints their textures.

    python geo_gen.py [id ...]        writes assets/undyingarcana/geo/<id>.geo.json, geo/index.txt and
                                      textures/entity/geo/<id>.png (+ <id>_glow.png for glowing parts)

Coordinates are Bedrock's: y up from the feet, the mob faces -z, x as in the Java model (rightArm at x < 0). Cube
sizes are whole pixels (box UV); inflate thins or thickens a part. The six biped bones are top level and head and
body share the neck pivot, so the walk, the head look and every MobAnim clip drive the model; forearms and shins
are children named rightForearm/leftForearm/rightShin/leftShin.

Textures: every texel is painted from the material of its cube at its 3D rest position (seamless across faces),
with a few colour ramps per material, top light, bottom shade, a dark rim and ordered dither: pixel art, not noise.
"""
import json
import math
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'undyingarcana')
STD = ('head', 'body', 'rightArm', 'leftArm', 'rightLeg', 'leftLeg')


# ------------------------------------------------------------------------------------------------ model building
class Cube:
    def __init__(self, bone, origin, size, mat, inflate=0.0, decal=None, tag=None):
        self.bone = bone
        self.origin = [float(v) for v in origin]
        self.size = [int(round(v)) for v in size]
        self.mat = mat
        self.inflate = inflate
        self.decal = decal
        self.tag = tag
        self.uv = None


class Geo:
    def __init__(self, gid):
        self.id = gid
        self.bones = {}
        self.order = []
        self.cubes = []

    def bone(self, name, pivot, parent=None, rot=(0, 0, 0)):
        self.bones[name] = {'name': name, 'pivot': [float(v) for v in pivot], 'parent': parent, 'rotation': [float(v) for v in rot]}
        self.order.append(name)
        return name

    def box(self, bone, origin, size, mat, inflate=0.0, decal=None, tag=None):
        c = Cube(bone, origin, size, mat, inflate, decal, tag)
        self.cubes.append(c)
        return c

    def seg(self, parent, name, base, direction, length, thick, mat, inflate=0.0, tag=None):
        """A straight piece from base along direction (Bedrock), as its own bone: horns, spikes, tusks."""
        n = math.sqrt(sum(v * v for v in direction)) or 1.0
        ux, uy, uz = (v / n for v in direction)
        # Java tip direction of an upright cube after Rz(c) Rx(a): (sin c cos a, -cos c cos a, -sin a)
        jy = -uy
        a = math.asin(max(-1.0, min(1.0, -uz)))
        c = math.atan2(ux, -jy)
        rot = (-math.degrees(a), 0.0, math.degrees(c))
        self.bone(name, base, parent, rot)
        t = thick
        self.box(name, (base[0] - t / 2.0, base[1], base[2] - t / 2.0), (t, length, t), mat, inflate, tag=tag)
        return (base[0] + ux * length, base[1] + uy * length, base[2] + uz * length)

    # -------------------------------------------------------------- UV packing (box UV: 2(w+d) x (d+h))
    def pack(self, width=128):
        cubes = sorted(self.cubes, key=lambda c: (-(c.size[2] + c.size[1]), -(c.size[0] + c.size[2])))
        x = y = shelf = 0
        for c in cubes:
            w = 2 * (c.size[0] + c.size[2])
            h = c.size[2] + c.size[1]
            if w > width:
                raise ValueError('cube too wide for the texture: %s' % c.size)
            if x + w > width:
                x, y, shelf = 0, y + shelf, 0
            c.uv = (x, y)
            x += w
            shelf = max(shelf, h)
        used = y + shelf
        hgt = 32
        while hgt < used:
            hgt *= 2
        self.tex = (width, hgt)

    def json(self):
        bones = []
        for name in self.order:
            b = self.bones[name]
            o = {'name': name, 'pivot': b['pivot']}
            if b['parent']:
                o['parent'] = b['parent']
            if any(b['rotation']):
                o['rotation'] = [round(v, 3) for v in b['rotation']]
            cubes = []
            for c in self.cubes:
                if c.bone == name:
                    q = {'origin': [round(v, 4) for v in c.origin], 'size': c.size, 'uv': list(c.uv)}
                    if c.inflate:
                        q['inflate'] = c.inflate
                    cubes.append(q)
            if cubes:
                o['cubes'] = cubes
            bones.append(o)
        return {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.undyingarcana.' + self.id.replace('/', '.'),
                            'texture_width': self.tex[0], 'texture_height': self.tex[1],
                            'visible_bounds_width': 4, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1.5, 0]},
            'bones': bones}]}

    def check(self):
        for s in (() if self.id.startswith('beast/') else STD):
            assert s in self.bones and not self.bones[s]['parent'], s
        assert self.id.startswith('beast/') or self.bones['head']['pivot'] == self.bones['body']['pivot'], 'head and body must share the neck pivot'
        for b in self.bones.values():
            assert b['parent'] is None or b['parent'] in self.bones, b


# ------------------------------------------------------------------------------------------------ painting
def h3(x, y, z, seed=0):
    n = (x * 374761393 + y * 668265263 + z * 2147483647 + seed * 144665) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def vnoise(x, y, z, seed=0):
    xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
    xf, yf, zf = x - xi, y - yi, z - zi
    u, v, w = xf * xf * (3 - 2 * xf), yf * yf * (3 - 2 * yf), zf * zf * (3 - 2 * zf)
    out = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                k = (u if dx else 1 - u) * (v if dy else 1 - v) * (w if dz else 1 - w)
                out += k * h3(xi + dx, yi + dy, zi + dz, seed)
    return out


def worley(x, y, z, seed=0):
    """Distances to the nearest and second nearest feature point (cell size 1)."""
    xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
    d1 = d2 = 9.0
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            for dz in (-1, 0, 1):
                cx, cy, cz = xi + dx, yi + dy, zi + dz
                px = cx + h3(cx, cy, cz, seed)
                py = cy + h3(cx, cy, cz, seed + 1)
                pz = cz + h3(cx, cy, cz, seed + 2)
                d = math.sqrt((px - x) ** 2 + (py - y) ** 2 + (pz - z) ** 2)
                if d < d1:
                    d1, d2 = d, d1
                elif d < d2:
                    d2 = d
    return d1, d2


BAYER = ((0.0, 0.5), (0.75, 0.25))


def hexc(s):
    s = s.lstrip('#')
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def ramp(*cols):
    return [hexc(c) for c in cols]


class Ctx:
    """One texel: its 3D rest position, face normal, face-local coordinates and cube-local fractions."""
    __slots__ = ('x', 'y', 'z', 'n', 'face', 'i', 'j', 'fw', 'fh', 'lx', 'ly', 'lz', 'cube', 'edge')


def faces_of(c):
    """(name, normal, region u, region v, width, height, texel -> (x, y, z)) for the six faces of a cube."""
    ox, oy, oz = c.origin
    w, h, d = c.size
    u, v = c.uv
    return [
        ('front', (0, 0, -1), u + d, v + d, w, h, lambda i, j: (ox + i + .5, oy + h - j - .5, oz)),
        ('back', (0, 0, 1), u + 2 * d + w, v + d, w, h, lambda i, j: (ox + w - i - .5, oy + h - j - .5, oz + d)),
        ('right', (-1, 0, 0), u, v + d, d, h, lambda i, j: (ox, oy + h - j - .5, oz + d - i - .5)),
        ('left', (1, 0, 0), u + d + w, v + d, d, h, lambda i, j: (ox + w, oy + h - j - .5, oz + i + .5)),
        ('top', (0, 1, 0), u + d, v, w, d, lambda i, j: (ox + i + .5, oy + h, oz + d - j - .5)),
        ('bottom', (0, -1, 0), u + d + w, v, w, d, lambda i, j: (ox + i + .5, oy, oz + d - j - .5)),
    ]


def paint(geo, materials, decals):
    W, H = geo.tex
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    glow = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    px, gx = img.load(), glow.load()
    any_glow = False
    for c in geo.cubes:
        mat = materials[c.mat]
        for name, n, fu, fv, fw, fh, at in faces_of(c):
            for j in range(fh):
                for i in range(fw):
                    t = Ctx()
                    t.x, t.y, t.z = at(i, j)
                    t.n, t.face, t.i, t.j, t.fw, t.fh, t.cube = n, name, i, j, fw, fh, c
                    t.lx = (t.x - c.origin[0]) / max(1, c.size[0])
                    t.ly = (t.y - c.origin[1]) / max(1, c.size[1])
                    t.lz = (t.z - c.origin[2]) / max(1, c.size[2])
                    t.edge = i == 0 or j == 0 or i == fw - 1 or j == fh - 1
                    out = None
                    if c.decal and name == 'front':
                        out = decals[c.decal](t)
                    if out is None:
                        out = mat(t)
                    col, gl = out[0], out[1] if len(out) > 1 else None
                    if col is None:
                        continue
                    a = 255 if len(col) == 3 else col[3]
                    px[fu + i, fv + j] = (col[0], col[1], col[2], a)
                    if gl:
                        gx[fu + i, fv + j] = (gl[0], gl[1], gl[2], 255)
                        any_glow = True
    return img, glow if any_glow else None


def shade(t, base=0.5, rough=0.18, fine=0.07, scale=0.45, seed=0):
    """Base value of a texel: material value plus light from above, bottom shade, rim, and noise."""
    v = base
    v += (vnoise(t.x * scale, t.y * scale, t.z * scale, seed) - 0.5) * 2 * rough
    v += (h3(int(t.x * 4), int(t.y * 4), int(t.z * 4), seed + 9) - 0.5) * 2 * fine
    if t.face == 'top':
        v += 0.12
    elif t.face == 'bottom':
        v -= 0.25
    else:
        v += (t.ly - 0.5) * 0.16
        if t.j == 0:
            v += 0.08
        elif t.j == t.fh - 1:
            v -= 0.10
        if t.i == 0 or t.i == t.fw - 1:
            v -= 0.07
    return v


def pick(rmp, v, t):
    d = BAYER[t.j & 1][t.i & 1] - 0.375
    k = int(round(max(0.0, min(1.0, v)) * (len(rmp) - 1) + d * 0.6))
    return rmp[max(0, min(len(rmp) - 1, k))]


def lerp(a, b, f):
    return tuple(int(round(x + (y - x) * f)) for x, y in zip(a, b))


# ------------------------------------------------------------------------------------------------ materials
def m_flat(rmp, base=0.5, rough=0.18, fine=0.07, scale=0.45, seed=0):
    return lambda t: (pick(rmp, shade(t, base, rough, fine, scale, seed), t),)


LAVA = ramp('7a1604', 'c53a06', 'f27a12', 'ffb52e', 'ffe58a')


def m_magmarock(t):
    """Basalt hide split by glowing cracks; the cracks are brightest low on the body (heat pools)."""
    rock = ramp('1c1013', '2c1a1a', '3d2420', '52302a', '6a4234')
    v = shade(t, 0.45, 0.22, 0.08, 0.35, 3)
    d1, d2 = worley(t.x / 6.0, t.y / 6.0, t.z / 6.0, 11)
    edge = d2 - d1
    # the network is broken up: only some cell borders are open, more of them low on the body (heat pools)
    open_ = vnoise(t.x * 0.22, t.y * 0.22, t.z * 0.22, 7) + (14 - t.y) * 0.015
    if edge < 0.055 and open_ > 0.5:
        heat = 0.35 + 0.5 * vnoise(t.x * 0.3, t.y * 0.3, t.z * 0.3, 5) + (0.2 if edge < 0.025 else 0.0)
        col = pick(LAVA, heat, t)
        return col, lerp(col, (0, 0, 0), 0.35)
    if edge < 0.11 and open_ > 0.45:
        return pick(rock, v - 0.3, t),  # the crack's scorched lip
    return pick(rock, v, t),


def m_obsidian(t):
    obs = ramp('0d0812', '1a1024', '2a1a3a', '3f2a55', '5e4680', '8a72b0')
    v = shade(t, 0.38, 0.12, 0.05, 0.5, 21)
    if t.edge and t.face != 'bottom':
        v += 0.28  # bevelled, catching the light
    # long glassy streaks
    if abs(math.sin((t.x + t.y * 0.6 - t.z * 0.4) * 0.9)) > 0.985:
        v += 0.35
    return pick(obs, v, t),


def m_lava(t):
    v = 0.55 + (vnoise(t.x * 0.5, t.y * 0.5, t.z * 0.5, 31) - 0.5) * 0.9 + (t.ly - 0.5) * 0.2
    col = pick(LAVA, v, t)
    return col, col


def m_horn(t):
    hr = ramp('1a1210', '3a2a22', '5d4535', '8a6d52', 'b99b74', 'e0c9a0')
    # darker at the root of each piece, pale toward the tip, ringed
    v = 0.25 + 0.6 * t.ly + (0.12 if int(t.ly * 6) % 2 else 0.0) + (vnoise(t.x, t.y, t.z, 41) - 0.5) * 0.15
    if t.face == 'top' and t.ly > 0.9:
        v += 0.2
    return pick(hr, v, t),


def m_iron(t):
    ir = ramp('1d1c22', '33333c', '4b4b56', '666874', '8b8e9a', 'b9bcc6')
    v = shade(t, 0.45, 0.10, 0.06, 0.6, 51)
    if t.edge and t.face != 'bottom':
        v += 0.22
    if t.face in ('front', 'back', 'left', 'right') and t.fh >= 3 and t.j == t.fh // 2 and t.i % 3 == 1:
        return ramp('2a2a30')[0], # rivet shadow
    return pick(ir, v, t),


def m_wood(t):
    wd = ramp('24160e', '3a2416', '553620', '6d472a')
    g = math.sin((t.x * 2.1 + t.y * 2.7) + vnoise(t.x, t.y, t.z * 0.2, 61) * 4)
    v = shade(t, 0.45 + 0.18 * g, 0.08, 0.05, 0.8, 63)
    # leather grip wraps every 3 px
    if int(t.z) % 3 == 0:
        return pick(ramp('2e1b12', '4a2c1c', '6b4129'), v, t),
    return pick(wd, v, t),


def m_leather(t):
    lt = ramp('22140c', '3a2414', '55361e', '70492a', '8c5f38')
    v = shade(t, 0.5, 0.14, 0.06, 0.5, 71)
    if t.face in ('front', 'back') and (t.i == 1 or t.i == t.fw - 2) and t.j % 2 == 0:
        v += 0.3  # stitches
    if t.face in ('front', 'back') and t.j >= t.fh - 2 and h3(t.i, t.j, 7) > 0.45:
        return None,  # frayed bottom
    return pick(lt, v, t),


# walker
ROT = ramp('2e3a24', '41532f', '56703c', '6c8a4a', '87a35e', 'a8bf7c')
BRUISE = ramp('3a2a3a', '553a4c', '6e4d5e')
BLOOD = ramp('3a0a0a', '5c1010', '7d1a16')


def m_zskin(t):
    v = shade(t, 0.5, 0.2, 0.08, 0.4, 81)
    b = vnoise(t.x * 0.35, t.y * 0.35, t.z * 0.35, 83)
    if b > 0.78:
        return pick(BRUISE, v, t),
    if h3(int(t.x * 2), int(t.y * 2), int(t.z * 2), 85) > 0.965:
        return pick(BLOOD, v, t),
    return pick(ROT, v, t),


SHIRT = ramp('1f2638', '2c3650', '3b4a6a', '4d5f84', '6577a0', '8393b8')


def m_shirt(t):
    v = shade(t, 0.5, 0.16, 0.06, 0.5, 91)
    # vertical weave every other pixel, dirt toward the hem
    if (t.i % 2 == 0) and t.face in ('front', 'back'):
        v -= 0.05
    v -= max(0.0, 0.5 - t.ly) * 0.35
    s = vnoise(t.x * 0.4, t.y * 0.4, t.z * 0.4, 93)
    if s > 0.84:
        return pick(BLOOD, v, t),
    # torn holes show the rotting skin, the lowest ones the ribs
    hole = vnoise(t.x * 0.55, t.y * 0.55, t.z * 0.55, 95)
    if hole > 0.76 and t.face != 'top':
        if t.y < 20 and t.face == 'front' and t.cube.tag == 'torso':
            return m_ribs(t)
        return m_zskin(t)
    if hole > 0.72 and t.face != 'top':
        return pick(SHIRT, v - 0.35, t),  # frayed edge
    return pick(SHIRT, v, t),


def m_ribs(t):
    bone = ramp('6b6050', '9c907a', 'c9bc9e', 'e6dcc0')
    if int(t.y) % 2 == 0:
        return pick(bone, shade(t, 0.62, 0.1, 0.05), t),
    return pick(ramp('1a0d0d', '3a1414', '5c1c18'), 0.4 + (h3(t.i, t.j, 3) - .5) * .4, t),


PANTS = ramp('1d1a18', '2d2824', '3f3731', '544941', '6b5e52')


def m_pants(t):
    v = shade(t, 0.5, 0.18, 0.07, 0.5, 101)
    if t.face in ('front', 'back') and t.i == t.fw // 2 and t.cube.tag == 'thigh':
        v -= 0.2  # seam
    hole = vnoise(t.x * 0.6, t.y * 0.6, t.z * 0.6, 103)
    if hole > 0.83 and t.face != 'top':
        return m_zskin(t)
    return pick(PANTS, v, t),


def m_rag(t):
    """Ragged strip: the bottom rows torn away at random."""
    keep = t.fh - 1 - int(h3(t.i, 0, int(t.cube.origin[2] * 10), 111) * (t.fh - 0.5))
    if t.j > keep:
        return None,
    base = MATERIALS.get(t.cube.tag or 'shirt', m_shirt)
    return base(t) if base is not m_rag else m_shirt(t)


def m_hair(t):
    hr = ramp('120d0a', '231a14', '33271e', '463628')
    v = shade(t, 0.45, 0.2, 0.15, 0.9, 121)
    if t.face in ('front', 'left', 'right', 'back') and t.j >= t.fh - 1 and h3(t.i, t.j, int(t.z * 3), 123) > 0.5:
        return None,  # wispy fringe
    if h3(int(t.x * 2), int(t.y * 2), int(t.z * 2), 125) > 0.72:
        return None,  # bald patches
    return pick(hr, v, t),


def m_shoe(t):
    return pick(ramp('15100d', '261c16', '3a2b21', '4e3a2c'), shade(t, 0.45, 0.12, 0.06, 0.6, 131), t),


def m_bone(t):
    return pick(ramp('5e5444', '8c7f68', 'b8aa8c', 'ddd2b4', 'f2ead2'), shade(t, 0.6, 0.1, 0.05, 0.7, 141), t),


def m_teeth(t):
    if t.face in ('front', 'left', 'right') and t.j == 0 and t.i % 2 == 0:
        return hexc('d9cfae'),
    return m_zskin(t)


# ------------------------------------------------------------------------------------------------ decals
def d_walker_face(t):
    i, j = t.i, t.j  # head front 8 x 6
    if j in (2, 3) and i in (1, 2, 5, 6):
        # sunken sockets; the right one has lost its eye
        if j == 2 and i in (2, 5):
            return (hexc('e8f0a0'), None) if i == 5 else (hexc('0e0a08'), None)
        return hexc('1a1410'),
    if j == 1 and i in (1, 2, 5, 6):
        return pick(ROT, 0.2, t),  # heavy brow
    if j == 4 and i in (3, 4):
        return hexc('1a120e'),  # nose hole
    if j == 5 and 1 <= i <= 6:
        return (hexc('d9cfae') if i % 2 else hexc('2a0e0c')),  # upper teeth
    return None


def d_walker_jaw(t):
    if t.j == 0 and 0 < t.i < t.fw - 1:
        return (hexc('cfc3a0') if t.i % 2 == 0 else hexc('3a0e0c')),
    return None


def d_brute_face(t):
    i, j = t.i, t.j  # head front 7 x 6
    if j == 1:
        return pick(ramp('0f0809', '1e1212'), 0.3, t),  # brow ridge
    if j == 2 and i in (1, 2, 4, 5):
        c = hexc('fff2a0') if i in (2, 4) else hexc('ff9a1e')
        return c, c  # burning eyes
    if j == 4 and i in (2, 4):
        c = hexc('c53a06')
        return c, c  # nostrils glow
    return None


def d_brute_jaw(t):
    if t.j == 0 and 0 < t.i < t.fw - 1:
        c = pick(LAVA, 0.7 if t.i % 2 else 0.95, t)
        return c, c  # molten maw
    return None


def d_skull_buckle(t):
    cx = t.fw / 2.0
    if abs(t.i + 0.5 - cx) <= 1.5 and t.fh >= 2:
        if t.j == 0 or abs(t.i + 0.5 - cx) < 1.0:
            return hexc('d8cdb0'),
        return hexc('2a1a14'),
    return None


MATERIALS = {
    'magmarock': m_magmarock, 'obsidian': m_obsidian, 'lava': m_lava, 'horn': m_horn, 'iron': m_iron,
    'wood': m_wood, 'leather': m_leather, 'zskin': m_zskin, 'shirt': m_shirt, 'pants': m_pants, 'rag': m_rag,
    'hair': m_hair, 'shoe': m_shoe, 'bone': m_bone, 'teeth': m_teeth,
}
DECALS = {'walker_face': d_walker_face, 'walker_jaw': d_walker_jaw, 'brute_face': d_brute_face,
          'brute_jaw': d_brute_jaw, 'buckle': d_skull_buckle}


# ------------------------------------------------------------------------------------------------ models
def build_walker():
    g = Geo('zombie/walker')
    g.bone('body', (0, 24, 0))
    g.bone('head', (0, 24, 0))
    g.bone('jaw', (0, 26, -1), 'head', (14, 0, 0))
    g.bone('rightArm', (-5, 22, 0))
    g.bone('rightForearm', (-6, 17, 0), 'rightArm')
    g.bone('leftArm', (5, 22, 0))
    g.bone('leftForearm', (6, 17, 0), 'leftArm')
    g.bone('rightLeg', (-1.9, 12, 0))
    g.bone('rightShin', (-1.9, 6, 0), 'rightLeg')
    g.bone('leftLeg', (1.9, 12, 0))
    g.bone('leftShin', (1.9, 6, 0), 'leftLeg')
    # torso: shirt over the ribs, a sagging belt, a neck stub, torn hem strips
    g.box('body', (-4, 12, -2), (8, 12, 4), 'shirt', tag='torso')
    g.box('body', (-2, 23, -1.5), (4, 2, 3), 'zskin')
    g.box('body', (-4, 12, -2), (8, 1, 4), 'leather', inflate=0.3, decal='buckle')
    g.box('body', (-4, 9.5, -2.35), (4, 3, 0), 'rag')
    g.box('body', (0.5, 10, -2.35), (3, 2, 0), 'rag')
    g.box('body', (-3.5, 9, 2.35), (7, 3, 0), 'rag')
    g.box('body', (-4, 21, -2), (8, 3, 4), 'shirt', inflate=0.35)  # collar and shoulders of the shirt
    # head: cranium, hanging jaw, thinning hair
    g.box('head', (-4, 26, -4), (8, 6, 8), 'zskin', decal='walker_face')
    g.box('jaw', (-3.5, 24, -4.6), (7, 2, 5), 'zskin', decal='walker_jaw')
    g.box('head', (-4, 31, -3), (8, 1, 7), 'hair', inflate=0.3)
    g.box('head', (-4, 28, 2), (8, 3, 2), 'hair', inflate=0.3)
    g.box('head', (-1, 32, -1), (3, 1, 3), 'hair')
    # arms: upper arm with a torn sleeve, forearm, hand
    for side, sx in (('right', -1), ('left', 1)):
        x0 = -8 if sx < 0 else 4
        g.box(side + 'Arm', (x0, 17, -2), (4, 7, 4), 'zskin')
        g.box(side + 'Arm', (x0, 19 if sx < 0 else 16, -2), (4, 5 if sx < 0 else 8, 4), 'shirt', inflate=0.3)
        g.box(side + 'Forearm', (x0 + 0.25, 11, -1.75), (4, 6, 4), 'zskin', inflate=-0.25)
        g.box(side + 'Forearm', (x0 + 0.5, 9, -1.5), (3, 2, 3), 'zskin')
        if sx > 0:
            g.box(side + 'Forearm', (x0 + 1, 12, -2.1), (2, 4, 1), 'bone')  # the bone shows through
        g.box(side + 'Arm', (x0, 16.5, -2), (4, 1, 4), 'rag', inflate=0.32)
    # legs: trousers, the left one torn off at the knee, worn shoes
    for side, sx in (('right', -1), ('left', 1)):
        x0 = -3.9 if sx < 0 else -0.1
        g.box(side + 'Leg', (x0, 6, -2), (4, 6, 4), 'pants', tag='thigh')
        if sx < 0:
            g.box(side + 'Shin', (x0, 1, -2), (4, 5, 4), 'pants')
        else:
            g.box(side + 'Shin', (x0 + 0.25, 1, -1.75), (4, 5, 4), 'zskin', inflate=-0.25)
            g.box(side + 'Leg', (x0, 5, -2), (4, 1, 4), 'rag', inflate=0.3, tag='pants')
        g.box(side + 'Shin', (x0, 0, -3), (4, 1.5, 5), 'shoe')
    return g


def build_brute():
    g = Geo('boss/infernal_brute')
    g.bone('body', (0, 24, 0))
    g.bone('head', (0, 24, 0))
    g.bone('jaw', (0, 21, -3), 'head', (8, 0, 0))
    g.bone('rightArm', (-9, 21, 0))
    g.bone('rightForearm', (-9.5, 14, 0), 'rightArm')
    g.bone('weapon', (-9.5, 5.5, 0), 'rightForearm', (-50, 0, 0))
    g.bone('leftArm', (9, 21, 0))
    g.bone('leftForearm', (9.5, 14, 0), 'leftArm')
    g.bone('rightLeg', (-3.2, 11, 0))
    g.bone('rightShin', (-3.2, 6, 0), 'rightLeg')
    g.bone('leftLeg', (3.2, 11, 0))
    g.bone('leftShin', (3.2, 6, 0), 'leftLeg')
    # torso: a slab of a chest over a narrow waist, a hump behind the neck, obsidian shards down the spine
    g.box('body', (-7, 16, -4.5), (14, 9, 9), 'magmarock')
    g.box('body', (-5, 11, -3), (10, 5, 6), 'magmarock')
    g.box('body', (-5, 23, -1), (10, 4, 6), 'magmarock')
    g.box('body', (-5.5, 11, -3.5), (11, 2, 7), 'iron', decal='buckle')
    g.box('body', (-3.5, 4, -3.6), (7, 7, 0), 'leather')
    g.box('body', (-3.5, 5, 3.6), (7, 6, 0), 'leather')
    g.box('body', (-5, 18, -5.2), (10, 5, 1), 'obsidian')  # breast plate
    for k, (y, z, ln) in enumerate(((27, 2.0, 5), (24.5, 4.0, 4), (21.5, 4.4, 3.5))):
        g.seg('body', 'spike%d' % k, (0, y, z), (0, 0.8, 1), ln, 2, 'obsidian', inflate=-0.2 * k)
    # head: low and forward of the shoulders, burning eyes, a heavy jaw with tusks, bull horns
    g.box('head', (-3.5, 21, -8.5), (7, 6, 7), 'magmarock', decal='brute_face')
    g.box('jaw', (-3, 19, -8.8), (6, 2, 5), 'magmarock', decal='brute_jaw')
    for sx in (-1, 1):
        g.seg('jaw', 'tusk%s' % ('R' if sx < 0 else 'L'), (sx * 2.2, 20.5, -8.2), (sx * 0.2, 1, -0.3), 2.5, 1, 'horn')
        tip = g.seg('head', 'horn%s1' % ('R' if sx < 0 else 'L'), (sx * 3.2, 25, -5), (sx, 0.2, 0.1), 3.5, 2, 'horn')
        tip = g.seg('head', 'horn%s2' % ('R' if sx < 0 else 'L'), tip, (sx * 0.8, 0.8, -0.2), 3, 2, 'horn', inflate=-0.2)
        g.seg('head', 'horn%s3' % ('R' if sx < 0 else 'L'), tip, (sx * 0.15, 1, -0.5), 3, 1, 'horn')
    # arms: pauldron, upper arm, a forearm like a pillar, molten fist
    for side, sx in (('right', -1), ('left', 1)):
        A, F = side + 'Arm', side + 'Forearm'
        x0 = -12 if sx < 0 else 7
        g.box(A, (x0, 14, -2.5), (5, 8, 5), 'magmarock')
        g.box(A, (x0 - 1 if sx < 0 else x0 - 1, 19.5, -4), (7, 4, 8), 'obsidian')
        g.seg(A, 'pauldronSpike' + side[0].upper(), (sx * 10, 23, 0), (sx * 0.6, 1, 0.2), 4, 2, 'obsidian', inflate=-0.3)
        g.box(F, (-12.5 if sx < 0 else 6.5, 7, -3), (6, 7, 6), 'magmarock')
        g.box(F, (-13 if sx < 0 else 6, 2.5, -3.5), (7, 5, 7), 'obsidian')
        g.box(F, (-12.5 if sx < 0 else 6.5, 2.2, -3.8), (6, 1, 1), 'lava')  # knuckles glow
        g.box(F, (-12.75 if sx < 0 else 6.25, 9, -3.25), (6, 1, 6), 'iron', inflate=0.3)  # wrist band
    # the hammer: a long haft forward from the fist, an obsidian head bound with iron, lava at the core
    g.box('weapon', (-10.5, 4.5, -15), (2, 2, 19), 'wood')
    g.box('weapon', (-13.5, 0.5, -21), (8, 9, 7), 'obsidian')
    g.box('weapon', (-13.5, 0.5, -19), (8, 9, 1), 'iron', inflate=0.3)
    g.box('weapon', (-13.5, 0.5, -16.5), (8, 9, 1), 'iron', inflate=0.3)
    g.box('weapon', (-12.5, 2.5, -21.2), (6, 5, 0), 'lava')  # glowing striking face
    # legs: thick thighs, shins, obsidian hooves and greaves
    for side, sx in (('right', -1), ('left', 1)):
        L, S = side + 'Leg', side + 'Shin'
        x0 = -5.7 if sx < 0 else 0.7
        g.box(L, (x0, 6, -2.5), (5, 5, 5), 'magmarock')
        g.box(S, (x0 - 0.25, 1, -2.75), (5, 5, 5), 'magmarock', inflate=0.25)
        g.box(S, (x0 + 0.5, 2, -3.4), (4, 4, 1), 'obsidian')
        g.box(S, (x0 - 0.5, 0, -4), (6, 2, 6), 'obsidian')
    return g


MODELS = {'zombie/walker': build_walker, 'boss/infernal_brute': build_brute}


def write(gid):
    g = MODELS[gid]()
    g.check()
    g.pack(128)
    gpath = os.path.join(RES, 'geo', gid + '.geo.json')
    os.makedirs(os.path.dirname(gpath), exist_ok=True)
    with open(gpath, 'w', encoding='utf-8') as f:
        json.dump(g.json(), f, indent=1)
    img, glow = paint(g, MATERIALS, DECALS)
    tpath = os.path.join(RES, 'textures', 'entity', 'geo', gid + '.png')
    os.makedirs(os.path.dirname(tpath), exist_ok=True)
    img.save(tpath)
    gl = tpath[:-4] + '_glow.png'
    if glow is not None:
        glow.save(gl)
    elif os.path.exists(gl):
        os.remove(gl)
    print('%-24s %3d bones %3d cubes  texture %dx%d%s' % (gid, len(g.bones), len(g.cubes), g.tex[0], g.tex[1], ' +glow' if glow else ''))
    return g


def main():
    import geo_zombies
    geo_zombies.register(sys.modules[__name__])
    import geo_humans
    H = geo_humans.register(sys.modules[__name__])
    import geo_bosses
    geo_bosses.register(sys.modules[__name__], H)
    ids = sys.argv[1:] or list(MODELS)
    for gid in ids:
        write(gid)
    with open(os.path.join(RES, 'geo', 'index.txt'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(sorted(MODELS)) + '\n')


if __name__ == '__main__':
    main()
