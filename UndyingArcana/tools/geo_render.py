"""Renders the mod's .geo.json models with their textures, posed the way the game poses them.

    python geo_render.py sheet <id> out.png            front, three-quarter, side and back views + the texture
    python geo_render.py turn <id> out.gif             turntable, idle
    python geo_render.py walk <id> out.gif             walk cycle (elbows and knees bend)
    python geo_render.py clip <id> <clip> out.gif      a MobAnim clip, as the boss/zombie plays it

Posing follows GeoModel + MobAnimClient: the model's old pose code (rest pose and walk), then the clip (biped
bones blend toward it, a body lean pivots at the hips), forearms/shins bend with the stride unless a clip moves them.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import anim_preview as AP  # noqa: E402
import boss_clips as BC  # noqa: E402

RES = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'undyingarcana')
STD = ('head', 'body', 'rightArm', 'leftArm', 'rightLeg', 'leftLeg')
RAD = math.pi / 180
LIGHTS = [np.array(v) / np.linalg.norm(v) for v in ((0.2, 1.0, -0.7), (-0.2, 1.0, 0.7))]


class Model:
    def __init__(self, gid):
        self.id = gid
        doc = json.load(open(os.path.join(RES, 'geo', gid + '.geo.json'), encoding='utf-8'))
        g = doc['minecraft:geometry'][0]
        self.tw, self.th = g['description']['texture_width'], g['description']['texture_height']
        tp = os.path.join(RES, 'textures', 'entity', 'geo', gid + '.png')
        self.tex = np.asarray(Image.open(tp).convert('RGBA')).astype(np.float32)
        gp = tp[:-4] + '_glow.png'
        self.glow = np.asarray(Image.open(gp).convert('RGBA')).astype(np.float32) if os.path.exists(gp) else None
        self.bones = {}
        absp = {}
        for b in g['bones']:
            if b['name'] == 'root':
                continue
            p = b.get('pivot', [0, 0, 0])
            absp[b['name']] = (p[0], 24 - p[1], p[2])
        for b in g['bones']:
            n = b['name']
            if n == 'root':
                continue
            par = b.get('parent')
            if par == 'root':
                par = None
            if par is None and n not in STD and not gid.startswith('beast/'):
                par = 'body'
            j = absp[n]
            rp = j if par is None else tuple(a - c for a, c in zip(j, absp[par]))
            r = b.get('rotation', [0, 0, 0])
            cubes = []
            for c in b.get('cubes', []):
                o, s = c['origin'], c['size']
                x, y, z = o[0] - j[0], 24 - o[1] - s[1] - j[1], o[2] - j[2]
                cubes.append(((x, y, z), tuple(int(round(v)) for v in s), tuple(c['uv']), c.get('inflate', 0.0)))
            self.bones[n] = {'parent': par, 'rp': rp, 'rest': (-r[0] * RAD, -r[1] * RAD, r[2] * RAD), 'cubes': cubes}
        self.order = []
        seen = set()

        def visit(n):
            if n in seen:
                return
            par = self.bones[n]['parent']
            if par:
                visit(par)
            seen.add(n)
            self.order.append(n)
        for n in self.bones:
            visit(n)

    def frame(self):
        B = self.bones
        body, ra, la, rl, ll = (B[k]['rp'] for k in ('body', 'rightArm', 'leftArm', 'rightLeg', 'leftLeg'))
        return (body[0], body[1], body[2], rl[1] - body[1], ra[0], la[0], ra[1] - body[1], rl[1], (rl[2] + ll[2]) / 2)


# ------------------------------------------------------------------------------------------------ posing
def legacy(m, ls=0.0, amt=0.0, age=0.0):
    """The model's own pose code: rest angles of the biped parts (Java radians) at this point of the walk."""
    ang = {b: [0.0, 0.0, 0.0] for b in STD}
    walk = math.cos(ls * 0.6662) * amt
    ang['rightLeg'][0] = math.cos(ls * 0.6662) * 1.4 * amt
    ang['leftLeg'][0] = math.cos(ls * 0.6662 + math.pi) * 1.4 * amt
    breathe = math.sin(age * 0.067) * 0.05
    if m.id.startswith('boss/'):
        rest = BC.REST[m.id.split('/')[1]]
        for k, b in (('body', 'body'), ('ra', 'rightArm'), ('la', 'leftArm'), ('rl', 'rightLeg'), ('ll', 'leftLeg')):
            x, y, z = rest[k]
            ang[b] = [ang[b][0] - x * RAD, -y * RAD, z * RAD]
        ang['rightArm'][0] += walk * 0.55 + breathe
        ang['leftArm'][0] += -walk * 0.55 + breathe
    elif m.id.startswith('beast/'):
        return {}
    elif not m.id.startswith('zombie/'):
        # people and skeletons: the vanilla biped walk; arcanists hold their hands up a little
        ang['rightArm'] = [math.cos(ls * 0.6662 + math.pi) * amt, 0.0, math.cos(age * 0.09) * 0.05 + 0.05]
        ang['leftArm'] = [math.cos(ls * 0.6662) * amt, 0.0, -math.cos(age * 0.09) * 0.05 - 0.05]
        if m.id.startswith('mage/'):
            w = math.sin(age * 0.09) * 0.06
            ang['rightArm'][0] += -0.35 + w
            ang['leftArm'][0] += -0.25 - w
            ang['rightArm'][2] += 0.08
            ang['leftArm'][2] -= 0.08
    else:
        zt = m.id.split('/')[1]
        p = AP.ZPOSE.get({'necromancer': 'necro'}.get(zt, zt), AP.ZPOSE['walker'])
        ang['head'] = list(p[0:3])
        ang['rightArm'] = [p[3] + walk * 0.35 + breathe, p[4], p[5] + breathe]
        ang['leftArm'] = [p[6] - walk * 0.35 - breathe, p[7], p[8] - breathe]
    return ang


def pose(m, ls=0.0, amt=0.0, age=0.0, clip=None, t=-1):
    """Per bone (rotation point, angles) and the root transform."""
    P = {n: [list(b['rp']), list(b['rest'])] for n, b in m.bones.items()}
    for b, a in legacy(m, ls, amt, age).items():
        P[b][1] = a
    ph = ls * 0.6662
    a = min(1.0, amt)
    for n, x in (('rightForearm', -0.22 - 0.3 * a * max(0, math.cos(ph))), ('leftForearm', -0.22 - 0.3 * a * max(0, -math.cos(ph))),
                 ('rightShin', 0.04 + 1.1 * a * max(0, math.sin(ph))), ('leftShin', 0.04 + 1.1 * a * max(0, -math.sin(ph)))):
        if n in P:
            P[n][1][0] = m.bones[n]['rest'][0] + x
    if m.id.startswith('beast/'):
        gait(m, P, ls, amt, age)
    root = None
    if clip is None or t < 0:
        return P, root
    w = 1.0 if clip.blend_in <= 0 else min(1.0, (t + 1.0) / (clip.blend_in + 1.0))
    if t > clip.length:
        w *= max(0.0, 1.0 - (t - clip.length) / 3.0)
        t = clip.length
    sec = t / 20.0
    beast = m.id.startswith('beast/')
    for n in P:
        if n in clip.rot:
            x, y, z = clip.rot[n].sample(sec)
            tgt = (-x * RAD, -y * RAD, z * RAD)
            if beast:
                tgt = tuple(r + q for r, q in zip(m.bones[n]['rest'], tgt))
            P[n][1] = [c + (d - c) * w for c, d in zip(P[n][1], tgt)]
    if 'body' in clip.rot and not beast:
        f = m.frame()
        ln = f[3]
        a, yaw = P['body'][1][0], P['body'][1][1]
        ca, sa, cy, sy = math.cos(a), math.sin(a), math.cos(yaw), math.sin(yaw)
        nx, ny, nz = f[0] - ln * sa * sy, f[1] + ln - ln * ca, f[2] - ln * sa * cy
        P['body'][0] = [nx, ny, nz]
        P['head'][0] = [nx, ny, nz]
        P['head'][1][0] += a * 0.6
        P['head'][1][1] += yaw * 0.5
        for arm, sx0 in (('rightArm', f[4]), ('leftArm', f[5])):
            sx = sx0 - f[0]
            dr = f[6]
            P[arm][0] = [nx + sx * cy + dr * sa * sy, ny + dr * ca, nz - sx * sy + dr * sa * cy]
            P[arm][1][0] += a
            P[arm][1][1] += yaw
        for leg in ('rightLeg', 'leftLeg'):
            P[leg][0][1] = f[7]
            P[leg][0][2] = f[8]
    for n in P:
        if n in clip.pos and n != 'body':
            x, y, z = clip.pos[n].sample(sec)
            P[n][0] = [P[n][0][0] - x * w, P[n][0][1] - y * w, P[n][0][2] + z * w]
    for fa in ('rightForearm', 'leftForearm'):
        if fa in P and fa not in clip.rot:
            r = m.bones[fa]['rest'][0] - 0.08
            P[fa][1][0] += (r - P[fa][1][0]) * w
    if 'root' in clip.rot or 'root' in clip.pos:
        rp = clip.pos['root'].sample(sec) if 'root' in clip.pos else (0, 0, 0)
        rr = clip.rot['root'].sample(sec) if 'root' in clip.rot else (0, 0, 0)
        root = ((-rp[0] * w, -rp[1] * w, rp[2] * w), (-rr[0] * w * RAD, -rr[1] * w * RAD, rr[2] * w * RAD))
    return P, root


SPIDER_LEGS = ('backLegR', 'backLegL', 'hindLegR', 'hindLegL', 'midLegR', 'midLegL', 'frontLegR', 'frontLegL')


def gait(m, P, ls, amt, age):
    """GeoBeast's gaits, on top of each bone's rest pose (same numbers as the Java)."""
    def add(n, x=0.0, y=0.0, z=0.0, px=0.0):
        if n in P:
            P[n][1] = [P[n][1][0] + x, P[n][1][1] + y, P[n][1][2] + z]
            P[n][0] = [P[n][0][0] + px, P[n][0][1], P[n][0][2]]
    if 'legFR' in P:
        for n, ph in (('legFR', math.pi), ('legFL', 0.0), ('legBR', 0.0), ('legBL', math.pi)):
            add(n, x=math.cos(ls * 0.6662 + ph) * 1.4 * amt)
    elif 'frontLegR' in P:
        q = math.pi / 4
        rz = (-q, q, -q * 0.74, q * 0.74, -q * 0.74, q * 0.74, -q, q)
        ry = (q, -q, q / 2, -q / 2, -q / 2, q / 2, -q, q)
        sw = [-(math.cos(ls * 0.6662 * 2 + o) * 0.4) * amt for o in (0, math.pi, math.pi / 2, math.pi * 1.5)]
        lf = [abs(math.sin(ls * 0.6662 + o) * 0.4) * amt for o in (0, math.pi, math.pi / 2, math.pi * 1.5)]
        for i, n in enumerate(SPIDER_LEGS):
            s = 1 if i % 2 == 0 else -1
            add(n, y=ry[i] + s * sw[i // 2], z=rz[i] + s * lf[i // 2])
    else:
        for i in range(7):
            k = age * 0.9 + i * 0.15 * math.pi
            add('seg%d' % i, y=math.cos(k) * math.pi * 0.05 * (1 + abs(i - 2)), px=math.sin(k) * math.pi * 0.2 * abs(i - 2))


# ------------------------------------------------------------------------------------------------ geometry
def mrot(ax, ay, az):
    cx, sx, cy, sy, cz, sz = math.cos(ax), math.sin(ax), math.cos(ay), math.sin(ay), math.cos(az), math.sin(az)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def box_faces(c):
    """The six faces of a cube: 4 corners (local) with their texel (u, v), and the outward normal."""
    (x, y, z), (w, h, d), (u, v), inf = c
    x1, y1, z1, x2, y2, z2 = x - inf, y - inf, z - inf, x + w + inf, y + h + inf, z + d + inf
    return [
        ([(x1, y1, z1), (x2, y1, z1), (x2, y2, z1), (x1, y2, z1)], [(u + d, v + d), (u + d + w, v + d), (u + d + w, v + d + h), (u + d, v + d + h)], (0, 0, -1)),
        ([(x2, y1, z2), (x1, y1, z2), (x1, y2, z2), (x2, y2, z2)], [(u + 2 * d + w, v + d), (u + 2 * d + 2 * w, v + d), (u + 2 * d + 2 * w, v + d + h), (u + 2 * d + w, v + d + h)], (0, 0, 1)),
        ([(x1, y1, z2), (x1, y1, z1), (x1, y2, z1), (x1, y2, z2)], [(u, v + d), (u + d, v + d), (u + d, v + d + h), (u, v + d + h)], (-1, 0, 0)),
        ([(x2, y1, z1), (x2, y1, z2), (x2, y2, z2), (x2, y2, z1)], [(u + d + w, v + d), (u + 2 * d + w, v + d), (u + 2 * d + w, v + d + h), (u + d + w, v + d + h)], (1, 0, 0)),
        ([(x1, y1, z2), (x2, y1, z2), (x2, y1, z1), (x1, y1, z1)], [(u + d, v), (u + d + w, v), (u + d + w, v + d), (u + d, v + d)], (0, -1, 0)),
        ([(x1, y2, z2), (x2, y2, z2), (x2, y2, z1), (x1, y2, z1)], [(u + d + w, v), (u + d + 2 * w, v), (u + d + 2 * w, v + d), (u + d + w, v + d)], (0, 1, 0)),
    ]


def world_quads(m, P, root):
    mats = {}
    for n in m.order:
        rp, ang = P[n]
        R = mrot(*ang)
        T = np.array(rp, dtype=float)
        par = m.bones[n]['parent']
        if par:
            PR, PT = mats[par]
            mats[n] = (PR @ R, PR @ T + PT)
        else:
            mats[n] = (R, T)
    out = []
    RR = None
    if root:
        RR = mrot(*root[1])
        RT = np.array(root[0])
    tilt = AP.ZTILT.get(m.id.split('/')[1], 0.0) if m.id.startswith('zombie/') else 0.0
    TR = mrot(tilt, 0, 0) if tilt else None
    for n in m.order:
        R, T = mats[n]
        for c in m.bones[n]['cubes']:
            for corners, uvs, nrm in box_faces(c):
                pts = np.array(corners, dtype=float) @ R.T + T
                nn = R @ np.array(nrm, dtype=float)
                if TR is not None:
                    # ModelUAZombie.render: translate 13, turn about x, translate -12
                    pts = (pts - (0, 12, 0)) @ TR.T + (0, 13, 0)
                    nn = TR @ nn
                if RR is not None:
                    pts = (pts - (0, 24, 0)) @ RR.T + (0, 24, 0) + RT
                    nn = RR @ nn
                out.append((pts, uvs, nn))
    return out


def render(m, P, root, yaw, size=(300, 360), scale=6.0, pitch=14.0, ground=0.86, bg=(30, 32, 40)):
    W, H = size
    img = np.zeros((H, W, 3), np.float32)
    img[:] = bg
    # soft vertical gradient behind
    img *= np.linspace(1.12, 0.82, H)[:, None, None]
    zb = np.full((H, W), np.inf, np.float32)
    cy, sy = math.cos(yaw), math.sin(yaw)
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    cp, sp = math.cos(pitch * RAD), math.sin(pitch * RAD)
    Rp = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]])
    C = Rp @ Ry
    ox, oy = W / 2, H * ground - 24 * scale * cp
    # shadow on the floor
    yy, xx = np.mgrid[0:H, 0:W]
    fy = H * ground
    ell = ((xx - ox) / (11 * scale)) ** 2 + ((yy - fy) / (3.2 * scale)) ** 2
    img[ell < 1] *= 0.6 + 0.4 * ell[ell < 1, None]
    for pts, uvs, nn in world_quads(m, P, root):
        cpts = pts @ C.T
        cn = C @ nn
        if cn[2] >= -1e-4:
            continue  # facing away (camera looks along +z)
        wn = np.array([nn[0], -nn[1], nn[2]])
        wn = Ry @ wn * np.array([1, 1, 1])
        lit = 0.4 + 0.6 * sum(max(0.0, float(wn @ L)) for L in LIGHTS)
        lit = min(1.0, lit)
        sx = ox + cpts[:, 0] * scale
        sy2 = oy + cpts[:, 1] * scale
        for tri in ((0, 1, 2), (0, 2, 3)):
            raster(img, zb, m, sx[list(tri)], sy2[list(tri)], cpts[list(tri), 2], [uvs[i] for i in tri], lit)
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))


def raster(img, zb, m, xs, ys, zs, uvs, lit):
    H, W = zb.shape
    x0, x1 = max(0, int(math.floor(xs.min()))), min(W - 1, int(math.ceil(xs.max())))
    y0, y1 = max(0, int(math.floor(ys.min()))), min(H - 1, int(math.ceil(ys.max())))
    if x0 > x1 or y0 > y1:
        return
    den = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
    if abs(den) < 1e-9:
        return
    yy, xx = np.mgrid[y0:y1 + 1, x0:x1 + 1].astype(np.float32)
    px, py = xx + 0.5, yy + 0.5
    a = ((ys[1] - ys[2]) * (px - xs[2]) + (xs[2] - xs[1]) * (py - ys[2])) / den
    b = ((ys[2] - ys[0]) * (px - xs[2]) + (xs[0] - xs[2]) * (py - ys[2])) / den
    c = 1 - a - b
    inside = (a >= -1e-4) & (b >= -1e-4) & (c >= -1e-4)
    if not inside.any():
        return
    z = a * zs[0] + b * zs[1] + c * zs[2]
    u = a * uvs[0][0] + b * uvs[1][0] + c * uvs[2][0]
    v = a * uvs[0][1] + b * uvs[1][1] + c * uvs[2][1]
    ui = np.clip(np.floor(u).astype(int), 0, m.tw - 1)
    vi = np.clip(np.floor(v).astype(int), 0, m.th - 1)
    texel = m.tex[vi, ui]
    sub = zb[y0:y1 + 1, x0:x1 + 1]
    ok = inside & (texel[..., 3] > 25) & (z < sub)
    if not ok.any():
        return
    col = texel[..., :3] * lit
    if m.glow is not None:
        gl = m.glow[vi, ui]
        col = np.where(gl[..., 3:4] > 0, np.maximum(col, gl[..., :3]) + gl[..., :3] * 0.25, col)
    region = img[y0:y1 + 1, x0:x1 + 1]
    region[ok] = col[ok]
    sub[ok] = z[ok]


# ------------------------------------------------------------------------------------------------ outputs
def font(sz=14):
    try:
        return ImageFont.truetype('C:/Windows/Fonts/consola.ttf', sz)
    except OSError:
        return ImageFont.load_default()


def sheet(m, out):
    P, root = pose(m)
    views = [render(m, P, root, y * RAD, size=(300, 380), scale=10.0 if m.id.startswith('zombie') else 6.4, ground=0.9)
             for y in (0, -35, -90, 180)]
    tex = Image.fromarray(m.tex.astype(np.uint8), 'RGBA')
    k = max(1, 380 // m.th)
    tex = tex.resize((m.tw * k, m.th * k), Image.NEAREST)
    W = 300 * 4 + tex.width + 20
    im = Image.new('RGB', (W, 400), (22, 23, 28))
    for i, v in enumerate(views):
        im.paste(v, (i * 300, 0))
    checker = Image.new('RGB', tex.size, (40, 40, 46))
    checker.paste(tex, (0, 0), tex)
    im.paste(checker, (1200 + 10, (400 - tex.height) // 2))
    ImageDraw.Draw(im).text((10, 6), m.id + '   front / 3-4 / side / back   +   texture %dx%d' % (m.tw, m.th), font=font(), fill=(220, 220, 230))
    im.save(out)


def turn(m, out, n=36):
    frames = []
    for i in range(n):
        P, root = pose(m, age=i * 2.0)
        frames.append(render(m, P, root, (-i * 360.0 / n) * RAD, scale=7.0 if m.id.startswith('zombie') else 5.6))
    frames[0].save(out, save_all=True, append_images=frames[1:], duration=70, loop=0)


def walk(m, out, n=24):
    frames = []
    for i in range(n):
        ls = i * (2 * math.pi / 0.6662) / n
        P, root = pose(m, ls=ls, amt=0.9, age=i)
        a = render(m, P, root, -90 * RAD, size=(300, 360), scale=7.0 if m.id.startswith('zombie') else 5.6)
        b = render(m, P, root, -30 * RAD, size=(300, 360), scale=7.0 if m.id.startswith('zombie') else 5.6)
        im = Image.new('RGB', (600, 360))
        im.paste(b, (0, 0))
        im.paste(a, (300, 0))
        frames.append(im)
    frames[0].save(out, save_all=True, append_images=frames[1:], duration=50, loop=0)


def clip(m, name, out):
    clips = AP.load(os.path.join(RES, 'animations'))
    c = clips[name]
    frames = []
    f = font()
    sc = 7.0 if m.id.startswith('zombie') else 5.2
    hits = {t for t, _ in c.hits}
    for t in range(-6, c.length + 8):
        P, root = pose(m, clip=c, t=t)
        a = render(m, P, root, -35 * RAD, size=(320, 380), scale=sc)
        b = render(m, P, root, -90 * RAD, size=(320, 380), scale=sc)
        im = Image.new('RGB', (640, 380))
        im.paste(a, (0, 0))
        im.paste(b, (320, 0))
        d = ImageDraw.Draw(im)
        d.text((10, 8), '%s   tick %d / %d' % (name, t, c.length), font=f, fill=(220, 220, 230))
        if t in hits:
            d.rectangle([3, 3, 636, 376], outline=(250, 250, 250), width=3)
        frames.append(im)
    frames[0].save(out, save_all=True, append_images=frames[1:], duration=50, loop=0)


def main():
    mode, gid = sys.argv[1], sys.argv[2]
    m = Model(gid)
    if mode == 'sheet':
        sheet(m, sys.argv[3])
    elif mode == 'turn':
        turn(m, sys.argv[3])
    elif mode == 'walk':
        walk(m, sys.argv[3])
    elif mode == 'clip':
        clip(m, sys.argv[3], sys.argv[4])


if __name__ == '__main__':
    main()
