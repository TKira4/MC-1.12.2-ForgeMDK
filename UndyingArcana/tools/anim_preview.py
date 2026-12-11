"""Renders mob attack clips (assets/undyingarcana/animations/*.json) to GIFs, without starting the game.

    python tools/anim_preview.py <animations dir> <out dir> [clip name ...]

It poses a blocky biped with the same math as MobAnimClient (Java angles (-x, -y, z), torso leaning about
the hip, arms carried by the torso, "root" moving the whole body) and draws it from the front-right and
from the side. A bar at the bottom marks the gold glint (parry now), the blow (white, red if it cannot
be parried) and the playhead; the frame flashes on glints and blows. One frame = one game tick.
"""
import json, math, os, sys
from PIL import Image, ImageDraw, ImageFont

GLINT_LEAD = 6
BLEND_IN = 2

# box: (bone, x, y, z, w, h, d, colour); pivots below. Java model space: y down, front is -z.
BOXES = [
    ('head', -4, -8, -4, 8, 8, 8, (112, 150, 96)),
    ('body', -4, 0, -2, 8, 12, 4, (70, 96, 140)),
    ('rightArm', -3, -2, -2, 4, 12, 4, (200, 120, 70)),
    ('leftArm', -1, -2, -2, 4, 12, 4, (112, 150, 96)),
    ('rightLeg', -2, 0, -2, 4, 12, 4, (60, 70, 110)),
    ('leftLeg', -2, 0, -2, 4, 12, 4, (60, 70, 110)),
]
WEAPON = ('rightArm', -1.5, 8, -16, 1, 1, 18, (215, 215, 225))   # a blade held forward from the fist
SHIELD = ('leftArm', 2.5, 0, -5, 1, 10, 10, (150, 110, 60))
# per zombie type, as ModelUAZombie: rest pose (POSE, Java radians: head, right arm, left arm) and props
ZPOSE = {
    'walker': (0.1396, -0.2094, 0.1047, -1.3963, -0.1047, 0.0, -1.6581, 0.1396, 0.0),
    'runner': (-0.1745, 0.0, 0.0, 0.8727, 0.0, 0.1745, -1.0472, 0.0, -0.1745),
    'crawler': (-1.309, 0.0, 0.0, -1.9199, 0.0, 0.2618, -1.0472, 0.0, -0.2618),
    'brute': (0.3491, 0.0, 0.0, -0.4363, 0.0, 0.2094, -0.2618, 0.0, -0.2094),
    'screamer': (-0.4363, 0.0, 0.0, -1.8326, 0.0, 0.9599, -1.8326, 0.0, -0.9599),
    'spitter': (-0.2618, 0.0, 0.0, -0.6981, 0.0, 0.1745, -0.3491, 0.0, -0.2618),
    'bloater': (0.1745, 0.0, 0.0, -0.5236, 0.0, 0.6109, -0.5236, 0.0, -0.6109),
    'armored': (0.0873, 0.0, 0.0, -1.4835, -0.0873, 0.0, -1.2217, 0.5236, -0.1745),
    'necro': (-0.0873, 0.0, 0.0, -1.3963, 0.0, 0.0, -2.4435, 0.0, -0.3491),
}
ZPROPS = {
    'armored': [('leftArm', 2.8, -2, -6, 1, 14, 10, (120, 125, 135))],
    'necro': [('rightArm', -1.5, 9.5, -16, 1, 1, 26, (110, 80, 50))],
    'bloater': [('body', -5.5, 2, -6.5, 11, 10, 9, (120, 140, 90))],
}
ZTILT = {'crawler': 1.3963}
# non-biped bodies (vanilla ModelPig, ModelSpider, ModelSilverfish): boxes, pivots, rest angles (Java radians)
Q4 = math.pi / 4
Q8 = math.pi / 8
BEASTS = {
    'pig': ([('head', -4, -4, -8, 8, 8, 8, (200, 120, 110)), ('head', -2, 0, -9, 4, 3, 1, (230, 150, 140)),
             ('body', -5, -10, -7, 10, 16, 8, (190, 110, 100)),
             ('leg1', -2, 0, -2, 4, 6, 4, (160, 90, 80)), ('leg2', -2, 0, -2, 4, 6, 4, (160, 90, 80)),
             ('leg3', -2, 0, -2, 4, 6, 4, (160, 90, 80)), ('leg4', -2, 0, -2, 4, 6, 4, (160, 90, 80))],
            {'head': (0, 12, -6), 'body': (0, 11, 2), 'leg1': (-3, 18, 7), 'leg2': (3, 18, 7), 'leg3': (-3, 18, -5), 'leg4': (3, 18, -5)},
            {'body': (math.pi / 2, 0, 0)}, {}),
    'spider': ([('head', -4, -4, -8, 8, 8, 8, (90, 150, 80)), ('neck', -3, -3, -3, 6, 6, 6, (70, 110, 60)), ('body', -5, -4, -6, 10, 8, 12, (70, 110, 60))]
               + [('leg%d' % i, -15 if i % 2 else -1, -1, -1, 16, 2, 2, (60, 90, 50)) for i in range(1, 9)],
               dict({'head': (0, 15, -3), 'neck': (0, 15, 0), 'body': (0, 15, 9)},
                    **{'leg%d' % i: (-4 if i % 2 else 4, 15, (2, 1, 0, -1)[(i - 1) // 2]) for i in range(1, 9)}),
               {'leg1': (0, 2 * Q8, -Q4), 'leg2': (0, -2 * Q8, Q4), 'leg3': (0, Q8, -Q4 * 0.74), 'leg4': (0, -Q8, Q4 * 0.74),
                'leg5': (0, -Q8, -Q4 * 0.74), 'leg6': (0, Q8, Q4 * 0.74), 'leg7': (0, -2 * Q8, -Q4), 'leg8': (0, 2 * Q8, Q4)},
               {'frontLegR': 'leg7', 'frontLegL': 'leg8', 'midLegR': 'leg5', 'midLegL': 'leg6'}),
}
_sf, _z = [], -3.5
_SIZES = [(3, 2, 2), (4, 3, 2), (6, 4, 3), (3, 3, 3), (2, 2, 3), (2, 1, 2), (1, 1, 2)]
_piv = {}
for _i, (_w, _h, _d) in enumerate(_SIZES):
    _sf.append(('seg%d' % _i, -_w / 2, 0, -_d / 2, _w, _h, _d, (150, 140, 130)))
    _piv['seg%d' % _i] = (0, 24 - _h, _z)
    if _i + 1 < len(_SIZES):
        _z += (_d + _SIZES[_i + 1][2]) * 0.5
BEASTS['silverfish'] = (_sf, _piv, {}, {})
BEAST_OF = {'boar': 'pig', 'spider': 'spider', 'burrower': 'silverfish'}
PIVOT = {'head': (0, 0, 0), 'body': (0, 0, 0), 'rightArm': (-5, 2, 0), 'leftArm': (5, 2, 0), 'rightLeg': (-1.9, 12, 0), 'leftLeg': (1.9, 12, 0)}
RAD = math.pi / 180


def rest_pose(kind):
    """The pose the mob is in before the clip (its walk/idle pose) as Java angles."""
    p = {b: [0.0, 0.0, 0.0] for b in PIVOT}
    if kind.startswith('zombie'):
        z = ZPOSE[kind.split(':')[1] if ':' in kind else 'walker']
        p['head'], p['rightArm'], p['leftArm'] = list(z[0:3]), list(z[3:6]), list(z[6:9])
    return p


# ------------------------------------------------------------------ clip sampling (as MobAnim.Track)
class Track:
    def __init__(self, ch):
        if isinstance(ch, list):
            self.k = [(0.0, [float(v) for v in ch], False)]
            return
        ks = []
        for t, v in ch.items():
            if isinstance(v, dict):
                vec = v.get('post', v.get('vector', v.get('pre')))
                ks.append((float(t), [float(a) for a in vec], v.get('lerp_mode') == 'catmullrom'))
            else:
                ks.append((float(t), [float(a) for a in v], False))
        self.k = sorted(ks)

    def sample(self, sec):
        k = self.k
        n = len(k)
        if n == 1 or sec <= k[0][0]:
            return k[0][1]
        if sec >= k[-1][0]:
            return k[-1][1]
        i = 0
        while i < n - 2 and sec >= k[i + 1][0]:
            i += 1
        f = (sec - k[i][0]) / max(1e-4, k[i + 1][0] - k[i][0])
        p1, p2 = k[i][1], k[i + 1][1]
        if k[i][2] or k[i + 1][2]:
            p0, p3 = k[max(0, i - 1)][1], k[min(n - 1, i + 2)][1]
            return [0.5 * (2 * b + (-a + c) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (-a + 3 * b - 3 * c + d) * f ** 3)
                    for a, b, c, d in zip(p0, p1, p2, p3)]
        return [a + (b - a) * f for a, b in zip(p1, p2)]


class Clip:
    def __init__(self, name, o):
        self.name = name
        self.length = max(1, round(o['animation_length'] * 20))
        red_all = o.get('ua_unparryable', False)
        self.hits = []
        for t, v in sorted(((round(float(t) * 20), v) for t, v in o.get('timeline', {}).items())):
            for s in (v if isinstance(v, list) else [v]):
                if s.startswith('hit'):
                    self.hits.append((t, red_all or s.startswith('hit_red')))
        self.blend_in = round(o.get('ua_blend_in', BLEND_IN / 20) * 20) if 'ua_blend_in' in o else BLEND_IN
        self.rot, self.pos = {}, {}
        for b, ch in o.get('bones', {}).items():
            if 'rotation' in ch:
                self.rot[b] = Track(ch['rotation'])
            if 'position' in ch:
                self.pos[b] = Track(ch['position'])


def load(dirpath):
    clips = {}
    for f in sorted(os.listdir(dirpath)):
        if f.endswith('.json'):
            doc = json.load(open(os.path.join(dirpath, f), encoding='utf-8'))
            for k, v in doc['animations'].items():
                n = k[10:] if k.startswith('animation.') else k
                clips[n] = Clip(n, v)
    return clips


# ------------------------------------------------------------------ posing (as MobAnimClient.applyBiped)
def pose(clip, t, kind):
    """Returns per-bone (pivot, angles) and the root transform at tick t (t < 0 = rest)."""
    if kind in BEASTS:
        return pose_beast(clip, t, kind)
    rest = rest_pose(kind)
    piv = {b: list(v) for b, v in PIVOT.items()}
    ang = {b: list(v) for b, v in rest.items()}
    root = None
    if t < 0:
        return piv, ang, root
    w = 1.0 if clip.blend_in <= 0 else min(1.0, (t + 1.0) / (clip.blend_in + 1.0))
    if t > clip.length:
        w *= max(0.0, 1.0 - (t - clip.length) / 3.0)
        t = clip.length
    sec = t / 20.0
    for b in PIVOT:
        if b in clip.rot:
            x, y, z = clip.rot[b].sample(sec)
            target = (-x * RAD, -y * RAD, z * RAD)
            ang[b] = [a + (c - a) * w for a, c in zip(ang[b], target)]
    if 'body' in clip.rot:
        a, yaw = ang['body'][0], ang['body'][1]
        ca, sa, cy, sy = math.cos(a), math.sin(a), math.cos(yaw), math.sin(yaw)
        nx, ny, nz = -12 * sa * sy, 12 - 12 * ca, -12 * sa * cy
        piv['body'] = [nx, ny, nz]
        piv['head'] = [nx, ny, nz]
        ang['head'][0] += a * 0.6
        ang['head'][1] += yaw * 0.5
        for side, arm in ((-1, 'rightArm'), (1, 'leftArm')):
            sx = 5 * side
            piv[arm] = [nx + sx * cy + 2 * sa * sy, ny + 2 * ca, nz - sx * sy + 2 * sa * cy]
            ang[arm][0] += a
            ang[arm][1] += yaw
    for b in PIVOT:
        if b in clip.pos and b != 'body':
            x, y, z = clip.pos[b].sample(sec)
            piv[b] = [piv[b][0] - x * w, piv[b][1] - y * w, piv[b][2] + z * w]
    if 'root' in clip.rot or 'root' in clip.pos:
        rp = clip.pos['root'].sample(sec) if 'root' in clip.pos else (0, 0, 0)
        rr = clip.rot['root'].sample(sec) if 'root' in clip.rot else (0, 0, 0)
        root = ((-rp[0] * w, -rp[1] * w, rp[2] * w), (-rr[0] * w * RAD, -rr[1] * w * RAD, rr[2] * w * RAD))
    return piv, ang, root


def pose_beast(clip, t, kind):
    boxes, pivots, rest, alias = BEASTS[kind]
    piv = {b: list(v) for b, v in pivots.items()}
    ang = {b: list(rest.get(b, (0, 0, 0))) for b in pivots}
    root = None
    if t < 0:
        return piv, ang, root
    w = 1.0 if clip.blend_in <= 0 else min(1.0, (t + 1.0) / (clip.blend_in + 1.0))
    if t > clip.length:
        w *= max(0.0, 1.0 - (t - clip.length) / 3.0)
        t = clip.length
    sec = t / 20.0
    for name, tr in clip.rot.items():
        b = alias.get(name, name)
        if b in ang and name != 'root' and (name == 'head' or name in alias):
            x, y, z = tr.sample(sec)
            target = (-x * RAD, -y * RAD, z * RAD)
            ang[b] = [a + (c - a) * w for a, c in zip(ang[b], target)]
    if 'root' in clip.rot or 'root' in clip.pos:
        rp = clip.pos['root'].sample(sec) if 'root' in clip.pos else (0, 0, 0)
        rr = clip.rot['root'].sample(sec) if 'root' in clip.rot else (0, 0, 0)
        root = ((-rp[0] * w, -rp[1] * w, rp[2] * w), (-rr[0] * w * RAD, -rr[1] * w * RAD, rr[2] * w * RAD))
    return piv, ang, root


def rx(v, a):
    c, s = math.cos(a), math.sin(a)
    return (v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c)


def ry(v, a):
    c, s = math.cos(a), math.sin(a)
    return (v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c)


def rz(v, a):
    c, s = math.cos(a), math.sin(a)
    return (v[0] * c - v[1] * s, v[0] * s + v[1] * c, v[2])


def xform(v, piv, ang):
    """ModelRenderer: translate(pivot) * Rz * Ry * Rx applied to a local vertex."""
    v = rz(ry(rx(v, ang[0]), ang[1]), ang[2])
    return (v[0] + piv[0], v[1] + piv[1], v[2] + piv[2])


def faces(box, piv, ang, root, tilt=0.0):
    bone, x, y, z, w, h, d, col = box
    xs, ys, zs = (x, x + w), (y, y + h), (z, z + d)
    corners = {}
    for i in range(2):
        for j in range(2):
            for k in range(2):
                v = xform((xs[i], ys[j], zs[k]), piv[bone], ang[bone])
                if tilt:
                    # ModelUAZombie.render: translate 13, rotate about x, translate -12
                    q = rx((v[0], v[1] - 12, v[2]), tilt)
                    v = (q[0], q[1] + 13, q[2])
                if root:
                    # about the feet (0, 24, 0): root rotation then translation
                    q = (v[0], v[1] - 24, v[2])
                    q = rz(ry(rx(q, root[1][0]), root[1][1]), root[1][2])
                    v = (q[0] + root[0][0], q[1] + 24 + root[0][1], q[2] + root[0][2])
                corners[(i, j, k)] = v
    quads = [((0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)), ((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)),
             ((0, 0, 0), (0, 1, 0), (0, 1, 1), (0, 0, 1)), ((1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)),
             ((0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)), ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1))]
    return [([corners[c] for c in q], col) for q in quads]


def project(v, yaw):
    """Camera: model space (y down, front -z) seen from the given yaw (0 = face on), slightly above."""
    x, y, z = ry(v, yaw)
    pitch = 14 * RAD
    y, z = y * math.cos(pitch) - z * math.sin(pitch), y * math.sin(pitch) + z * math.cos(pitch)
    return x, y, z


def draw_view(d, cx, cy, scale, piv, ang, root, yaw, kind):
    polys = []
    light = (0.35, -0.8, -0.5)
    zt = kind.split(':')[1] if ':' in kind else ''
    if kind in BEASTS:
        boxes = BEASTS[kind][0]
    else:
        boxes = list(BOXES) + ([WEAPON] if kind in ('human', 'boss') else []) + ([SHIELD] if kind == 'legion' else []) + ZPROPS.get(zt, [])
    for box in boxes:
        for quad, col in faces(box, piv, ang, root, ZTILT.get(zt, 0.0)):
            pts = [project(v, yaw) for v in quad]
            # normal for shading (in camera space)
            a, b, c = pts[0], pts[1], pts[2]
            u = (b[0] - a[0], b[1] - a[1], b[2] - a[2])
            v = (c[0] - a[0], c[1] - a[1], c[2] - a[2])
            n = (u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0])
            ln = math.sqrt(sum(q * q for q in n)) or 1
            sh = abs(sum(q * l for q, l in zip(n, light)) / ln)
            k = 0.45 + 0.55 * sh
            depth = sum(p[2] for p in pts) / 4
            polys.append((depth, [(cx + p[0] * scale, cy + p[1] * scale) for p in pts], tuple(int(cc * k) for cc in col)))
    polys.sort(key=lambda p: -p[0])
    for _, pts, col in polys:
        d.polygon(pts, fill=col, outline=tuple(max(0, c - 40) for c in col))


def kind_of(name):
    if name.startswith('zombie.'):
        part = name.split('.')[1]
        return 'zombie:' + part if part in ZPOSE else 'zombie'
    if name.split('.')[0] in BEAST_OF:
        return BEAST_OF[name.split('.')[0]]
    if name.startswith('boss.'):
        return 'boss'
    if 'legion' in name:
        return 'legion'
    if name.startswith('human.'):
        return 'human'
    if name.startswith('player.') and name.split('.')[1] not in ('fist', 'jump', 'fall', 'land', 'land_heavy', 'hurt', 'dodge'):
        return 'human'
    return 'plain'


def render(clip, out):
    W, H = 640, 420
    try:
        font = ImageFont.truetype('C:/Windows/Fonts/consola.ttf', 15)
    except OSError:
        font = ImageFont.load_default()
    kind = kind_of(clip.name)
    frames = []
    ticks = list(range(-6, clip.length + 8))
    glints = {max(0, t - GLINT_LEAD): red for t, red in clip.hits}
    hits = {t: red for t, red in clip.hits}
    for t in ticks:
        im = Image.new('RGB', (W, H), (30, 32, 40))
        d = ImageDraw.Draw(im)
        piv, ang, root = pose(clip, t, kind)
        for vx, yaw in ((180, -35 * RAD), (470, -90 * RAD)):
            d.line([(vx - 110, 300), (vx + 110, 300)], fill=(70, 72, 84), width=2)
            draw_view(d, vx, 300 - 24 * 6.5, 6.5, piv, ang, root, yaw, kind)
        if t in glints:
            d.rectangle([2, 2, W - 3, H - 3], outline=(230, 60, 50) if glints[t] else (255, 205, 70), width=6)
        if t in hits:
            d.rectangle([8, 8, W - 9, H - 9], outline=(255, 90, 80) if hits[t] else (250, 250, 250), width=3)
        # timeline
        x0, x1, ty = 30, W - 30, 360
        span = clip.length + 8
        def tx(tt):
            return x0 + (x1 - x0) * (tt + 6) / (span + 6)
        d.line([(tx(-6), ty), (tx(clip.length + 8), ty)], fill=(90, 92, 104), width=2)
        d.line([(tx(0), ty - 6), (tx(0), ty + 6)], fill=(140, 140, 150), width=1)
        d.line([(tx(clip.length), ty - 6), (tx(clip.length), ty + 6)], fill=(140, 140, 150), width=1)
        for g, red in glints.items():
            d.ellipse([tx(g) - 5, ty - 5, tx(g) + 5, ty + 5], fill=(230, 60, 50) if red else (255, 205, 70))
        for h, red in hits.items():
            d.rectangle([tx(h) - 2, ty - 10, tx(h) + 2, ty + 10], fill=(255, 90, 80) if red else (250, 250, 250))
        d.polygon([(tx(t), ty + 12), (tx(t) - 5, ty + 20), (tx(t) + 5, ty + 20)], fill=(120, 200, 255))
        label = '%s   tick %d / %d' % (clip.name, t, clip.length)
        d.text((14, 12), label, font=font, fill=(220, 220, 230))
        legend = 'gold dot = glint (parry now)   bar = blow' + ('   RED = dodge, cannot parry' if any(r for _, r in clip.hits) else '')
        d.text((14, 390), legend, font=font, fill=(160, 162, 175))
        frames.append(im)
    frames[0].save(out, save_all=True, append_images=frames[1:], duration=50, loop=0)


def main():
    src, out = sys.argv[1], sys.argv[2]
    want = set(sys.argv[3:])
    os.makedirs(out, exist_ok=True)
    clips = load(src)
    for n, c in clips.items():
        if want and n not in want:
            continue
        render(c, os.path.join(out, n + '.gif'))
        print('wrote', n, c.length, 'ticks, blows at', [t for t, _ in c.hits])


if __name__ == '__main__':
    main()
