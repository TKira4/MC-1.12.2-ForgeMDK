"""Humans, skeletons and mutant beasts for geo_gen.py (0.18 wave 3).

Humans keep the vanilla biped frame (shoulders +-5 at 22, hips +-1.9 at 12, 8-px head) so armour layers, held
items and the human clips still fit; arms and legs gain elbows and knees. Beasts ("beast/...") have no biped bones:
GeoBeast drives them (legFR.. for a quadruped, the vanilla spider's leg set, the silverfish's body segments).
"""
import math


def register(G):
    hexc, ramp, pick, shade, h3, vnoise, lerp = G.hexc, G.ramp, G.pick, G.shade, G.h3, G.vnoise, G.lerp
    BLOOD = G.BLOOD
    MAT, DEC = G.MATERIALS, G.DECALS

    # ------------------------------------------------------------------------------------------ factories
    def reg(table, fn, prefix):
        name = '%s%d' % (prefix, len(table))
        table[name] = fn
        return name

    def cloth(cols, base=0.5, rough=0.14, fine=0.06, scale=0.5, seed=0, hem=None, hem_rows=1, blood=0.0, dirt=0.0,
              pattern=None, edge=0.0):
        R = ramp(*cols)
        H = ramp(*hem) if hem else None

        def m(t):
            v = shade(t, base, rough, fine, scale, seed)
            if edge and t.edge and t.face != 'bottom':
                v += edge
            if pattern:
                r = pattern(t, v)
                if r is not None:
                    return r
            if H and t.face in ('front', 'back', 'left', 'right') and t.j >= t.fh - hem_rows:
                return pick(H, v + 0.1, t),
            if blood and vnoise(t.x * 0.45, t.y * 0.45, t.z * 0.45, seed + 7) > 1 - blood:
                return pick(BLOOD, v, t),
            if dirt and vnoise(t.x * 0.8, t.y * 0.8, t.z * 0.8, seed + 5) > 1 - dirt:
                v -= 0.22
            return pick(R, v, t),
        return reg(MAT, m, 'cl')

    def shell(inner, open_fn):
        """A layer over a part (hair, hood): transparent where open_fn says, else the inner material."""
        f = MAT[inner]
        return reg(MAT, lambda t: (None,) if t.face == 'bottom' or open_fn(t) else f(t), 'sh')

    def glowing(cols):
        R = ramp(*cols)

        def m(t):
            c = pick(R, 0.45 + 0.4 * t.ly + (0.2 if not t.edge else 0) + (h3(t.i, t.j, 3) - 0.5) * 0.2, t)
            return c, c
        return reg(MAT, m, 'gl')

    # patterns: (t, v) -> texel or None
    def band(cols, w=2, faces=('front',), glow=False):
        R = ramp(*cols)

        def p(t, v):
            if t.face in faces and t.cube.size[0] >= 7 and abs(t.i - (t.fw - 1) / 2.0) < w / 2.0:
                c = pick(R, v + 0.15, t)
                return (c, c) if glow else (c,)
            return None
        return p

    def runes(cols, density=0.1, seed=0):
        R = ramp(*cols)

        def p(t, v):
            if t.face != 'bottom' and t.face != 'top' and h3(t.i * 3 + int(t.x), t.j, int(t.z) + seed, 77) < density and (t.i + t.j) % 2 == 0:
                c = pick(R, 0.7, t)
                return c, c
            return None
        return p

    def chain_of(*ps):
        def p(t, v):
            for q in ps:
                r = q(t, v)
                if r is not None:
                    return r
            return None
        return p

    def plaid(cols2):
        R2 = ramp(*cols2)

        def p(t, v):
            if t.face in ('front', 'back', 'left', 'right') and (t.i % 4 == 1 or t.j % 4 == 1):
                return pick(R2, v + (0.15 if (t.i % 4 == 1 and t.j % 4 == 1) else 0), t),
            return None
        return p

    SKIN = {
        'fair': ('8a5a44', 'b07a5e', 'c99474', 'deae8c', 'eec3a2'),
        'tan': ('6a4028', '8e5a3a', 'a8704a', 'c08a60', 'd4a07a'),
        'dark': ('2e1a12', '45281a', '5c3824', '744a32', '8c5e42'),
        'pale': ('6e6a70', '8e8a90', 'aaa6aa', 'c4c0c2', 'dcd8d8'),
        'grey': ('4a4a48', '62625e', '7a7a74', '92928a', 'a8a8a0'),
    }

    def skin(tone, seed=0, tattoo=None):
        R = ramp(*SKIN[tone])
        T = ramp(*tattoo) if tattoo else None

        def m(t):
            v = shade(t, 0.55, 0.08, 0.04, 0.6, 400 + seed)
            if T and t.face in ('front', 'left', 'right') and t.y < 23.5 and abs(math.sin(t.y * 1.1 + t.x * 0.5 + t.z * 0.3)) > 0.95:
                return pick(T, 0.5, t),
            return pick(R, v, t),
        return reg(MAT, m, 'sk')

    HAIR = {
        'black': ('0c0a0a', '1a1614', '2a2420', '3a3230'),
        'brown': ('241408', '3a2212', '52321c', '6c4428'),
        'blond': ('7a5a24', 'a07a34', 'c49c48', 'dcbc6a'),
        'red': ('4a1408', '6e2010', '943018', 'b44a24'),
        'grey': ('4a4a4a', '6e6e6e', '929292', 'b4b4b4'),
        'white': ('9a9aa2', 'bcbcc4', 'd8d8e0', 'f0f0f6'),
    }

    def hairmat(col, seed=0):
        R = ramp(*HAIR[col])

        def m(t):
            v = shade(t, 0.45, 0.12, 0.18, 0.9, 410 + seed)
            stripe = (t.i % 2 == 0) if t.face in ('front', 'back', 'left', 'right') else ((t.i + t.j) % 3 == 0)
            return pick(R, v + (0.12 if stripe else -0.04), t),
        return reg(MAT, m, 'hr')

    def hair_shell(col, style='short', seed=0):
        h = hairmat(col, seed)

        def open_fn(t):
            if style == 'short':
                if t.face == 'front':
                    return t.j >= 2 - (1 if h3(t.i, 0, seed) > 0.6 else 0)
                if t.face in ('left', 'right'):
                    return (t.lz < 0.45 and t.j >= 3) or t.j >= 5
                if t.face == 'back':
                    return t.j >= 6
            if style == 'long':
                if t.face == 'front':
                    return t.j >= 2 and 1 <= t.i <= t.fw - 2
                if t.face in ('left', 'right'):
                    return t.lz < 0.3 and t.j >= 3 and t.j < 7
                return False
            if style == 'crop':
                if t.face == 'front':
                    return t.j >= 1
                if t.face in ('left', 'right'):
                    return t.j >= 3
                if t.face == 'back':
                    return t.j >= 4
            return False
        return shell(h, open_fn)

    def strap(inner, w=1.2):
        """A strap across the chest, shoulder to hip: everything else of the layer is open."""
        def open_fn(t):
            if t.face in ('front', 'back'):
                i = t.i if t.face == 'front' else t.fw - 1 - t.i
                return abs(i - (t.fw - 1) + t.j * (t.fw - 1) / max(1.0, t.fh - 1)) >= w
            if t.face == 'top':
                return not (t.i >= t.fw - 3)
            return not (t.face == 'left' and t.j < 2)
        return shell(inner, open_fn)

    def hood_shell(inner, depth=2):
        return shell(inner, lambda t: t.face == 'front' and t.j >= depth and 1 <= t.i <= t.fw - 2)

    def face(eye='3b5f8a', brow=('2a1d14',), mouth='6a3428', beard=None, glow=False, mask=None, patch=False, scar=False,
             shadow=0, wrinkles=False):
        E = hexc(eye)
        B = ramp(*brow) if not isinstance(brow, str) else ramp(brow)
        BR = ramp(*HAIR[beard]) if beard else None
        MK = ramp(*mask) if mask else None

        def d(t):
            i, j = t.i, t.j
            if shadow and j < shadow:
                return pick(ramp('0a0808', '181212', '241a18'), 0.3 + 0.2 * j / shadow, t),
            if MK and j >= 5:
                return pick(MK, shade(t, 0.5, 0.1, 0.05, 0.8, 9) + (0.15 if j == 5 else 0), t),
            if BR and (j >= 6 or (j == 5 and i in (0, 1, 6, 7))):
                if j == 6 and i in (3, 4) and not MK:
                    return hexc(mouth),
                return pick(BR, 0.45 + (0.15 if (i + j) % 2 else 0), t),
            if j == 3 and i in (1, 2, 5, 6):
                return pick(B, 0.4, t),
            if j == 4:
                if patch and i in (4, 5, 6):
                    return hexc('120c0a'),
                if i in (1, 6):
                    return (E, E) if glow else (hexc('e6e2dc'),)
                if i in (2, 5):
                    return (E, E) if glow else (E,)
            if patch and ((j == 3 and i == 7) or (j == 2 and i == 0)):
                return hexc('120c0a'),
            if scar and i == 2 and 2 <= j <= 6 and j != 4:
                return hexc('8a3a30'),
            if wrinkles and j == 5 and i in (1, 6):
                return None
            if j == 6 and i in (3, 4):
                return hexc(mouth),
            return None
        return reg(DEC, d, 'fc')

    def skull_face(socket='0a0808', glow=None, jaw=True):
        def d(t):
            i, j = t.i, t.j
            if j in (3, 4) and i in (1, 2, 5, 6):
                if glow and j == 4 and i in (2, 5):
                    c = hexc(glow)
                    return c, c
                return hexc(socket),
            if j == 5 and i in (3, 4):
                return hexc(socket),
            if jaw and j == 7 and 1 <= i <= 6:
                return (hexc('e8e0c8') if i % 2 else hexc(socket)),
            return None
        return reg(DEC, d, 'sf')

    def emblem(cols, shape='cross', glow=False):
        R = ramp(*cols)

        def d(t):
            cx, cy = (t.fw - 1) / 2.0, (t.fh - 1) / 2.0
            dx, dy = abs(t.i - cx), abs(t.j - cy)
            hit = {'cross': (dx < 0.6 and dy < 2.6) or (dy < 0.6 and dx < 1.6),
                   'diamond': dx + dy < 2.1,
                   'eye': (dy < 0.6 and dx < 2.1) or (dx < 0.6 and dy < 1.1),
                   'sun': dx < 0.6 or dy < 0.6 or abs(dx - dy) < 0.4 and dx < 2.2,
                   'skull': dy < 2.1 and dx < 1.6 and not (dy < 0.6 and dx > 0.4 and dx < 1.1 and t.j < cy)}[shape]
            if hit and dy < 3 and dx < 3:
                c = pick(R, 0.6 + (0.2 if t.j < cy else 0), t)
                return (c, c) if glow else (c,)
            return None
        return reg(DEC, d, 'em')

    LEATHER = ('2a1a10', '3e2818', '553820', '6e4a2c', '86603a')
    DLEATHER = ('140e0a', '22180f', '322418', '443222', '584230')
    STEELC = ('1a1e26', '2c323e', '444c5a', '626c7c', '8a94a4', 'b8c0cc')
    GOLD = ('4a3008', '7a5414', 'b08626', 'dcb648', 'f6e08a')
    FEATHER = cloth(('8a8a84', 'c8c8c0', 'eeeee6'), rough=0.05)
    WOOD = 'wood'
    leather = cloth(LEATHER, rough=0.12, seed=3)
    dleather = cloth(DLEATHER, rough=0.12, seed=4)
    steel = cloth(STEELC, base=0.5, rough=0.08, seed=5, edge=0.25)
    gold = cloth(GOLD, base=0.55, rough=0.08, seed=6, edge=0.2)
    rope = cloth(('5a4a2a', '7a6a3e', '9a8a54'), rough=0.2)
    boots = cloth(DLEATHER, base=0.45, rough=0.1, seed=8, hem=('0a0806', '141008'))

    # ------------------------------------------------------------------------------------------ frames
    def frame(g, arm=4, elbow=18, legw=4):
        g.bone('body', (0, 24, 0))
        g.bone('head', (0, 24, 0))
        for side, sx in (('right', -1), ('left', 1)):
            g.bone(side + 'Arm', (sx * 5, 22, 0))
            g.bone(side + 'Forearm', (sx * 6, elbow, 0), side + 'Arm')
            g.bone(side + 'Leg', (sx * 1.9, 12, 0))
            g.bone(side + 'Shin', (sx * 1.9, 6, 0), side + 'Leg')

    def ax(sx, x_right, w):
        return x_right if sx < 0 else -x_right - w

    def human(gid, *, sk, fc, top, sleeve, fore=None, hand=None, pants, shin=None, boot=boots, hair=None, slim=False):
        """A person in the vanilla frame; returns (g, per-side helper data)."""
        g = G.Geo(gid)
        frame(g)
        g.box('head', (-4, 24, -4), (8, 8, 8), sk, decal=fc)
        if hair:
            g.box('head', (-4, 24, -4), (8, 8, 8), hair, inflate=0.3)
        g.box('body', (-4, 12, -2), (8, 12, 4), top)
        aw = 3 if slim else 4
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -4 - aw, aw)
            g.box(side + 'Arm', (x, 18, -2), (aw, 6, 4), sleeve)
            g.box(side + 'Forearm', (x, 14, -2), (aw, 4, 4), fore or sleeve)
            g.box(side + 'Forearm', (x, 12, -2), (aw, 2, 4), hand or sk)
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), pants)
            g.box(side + 'Shin', (lx, 3, -2), (4, 3, 4), shin or pants)
            g.box(side + 'Shin', (lx, 0, -2.5), (4, 3, 5), boot)
        return g

    def sides():
        return (('right', -1), ('left', 1))

    def belt(g, mat=None, buckle=None, y=12):
        g.box('body', (-4, y, -2), (8, 1, 4), mat or leather, inflate=0.3, decal=buckle)

    def skirt(g, mat, y0=1, inflate=0.35):
        for side, sx in sides():
            g.box(side + 'Leg', (ax(sx, -3.9, 4), y0, -2), (4, 12 - y0, 4), mat, inflate=inflate)

    def pauldron(g, mat, w=5, h=3, d=6, spikes=None):
        for side, sx in sides():
            g.box(side + 'Arm', (ax(sx, -8.5, w), 22, -d / 2.0), (w, h, d), mat)
            if spikes:
                g.seg(side + 'Arm', side + 'Spike', (sx * 7.5, 25, 0), (sx * 0.6, 1, 0), 3, 1, spikes)

    def quiver(g, mat=None, fletch=None):
        g.bone('quiver', (2, 21, 2.5), 'body', rot=(0, 0, -28))
        g.box('quiver', (0.5, 11, 2), (3, 10, 3), mat or leather)
        for k in range(3):
            g.box('quiver', (0.6 + k * 0.9, 21, 2.6 + (k % 2) * 0.8), (1, 2, 1), fletch or FEATHER)

    def cape(g, mat, y0=4, w=8):
        g.box('body', (-w / 2.0, y0, 2.3), (w, 24 - y0 - 1, 0), mat)

    def hat(g, brim, crown, brim_w=12, y=31, crown_h=3, crown_w=8, tip=None):
        g.box('head', (-brim_w / 2.0, y, -brim_w / 2.0), (brim_w, 1, brim_w), brim)
        g.box('head', (-crown_w / 2.0, y + 1, -crown_w / 2.0), (crown_w, crown_h, crown_w), crown)
        if tip:
            g.bone('hatTip', (0, y + 1 + crown_h, 0), 'head', rot=(-24, 0, 6))
            g.box('hatTip', (-2, y + 1 + crown_h, -2), (4, 3, 4), tip)
            g.box('hatTip', (-1, y + 4 + crown_h, -1), (2, 3, 2), tip)

    # ------------------------------------------------------------------------------------------ faction humans
    def cultist():
        robe = cloth(('2a0606', '420a0a', '5e1212', '781c18', '8e2a22'), seed=11, hem=('120404', '1e0606'), blood=0.12)
        sash = cloth(('140c0a', '201610', '2e2018'), seed=12)
        g = human('human/cultist', sk=skin('pale', 1, tattoo=('3a0808', '5a0c0c')),
                  fc=face(eye='ff3a2a', glow=True, mask=('1a1010', '2a1a18', '3a2622'), shadow=2),
                  top=robe, sleeve=robe, fore=skin('pale', 2, tattoo=('3a0808', '5a0c0c')), pants=robe, shin=robe)
        g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(robe), inflate=0.5)
        g.box('head', (-2, 31.5, 2), (4, 2, 3), robe)  # the hood's point
        skirt(g, robe, y0=1)
        g.box('body', (-4, 12, -2), (8, 12, 4), strap(sash, 1.6), inflate=0.2)
        g.box('body', (-2, 18, -2.4), (4, 4, 0), cloth(('120808', '1e1010')), decal=emblem(('5a0a0a', '8a1414', 'c02a20'), 'eye', glow=True))
        belt(g, rope)
        return g

    def priest():
        robe = cloth(('120a16', '1e1024', '2c1836', '3c2248', '4c2e5a'), seed=21, hem=GOLD, hem_rows=1,
                     pattern=band(GOLD, 2))
        mantle = cloth(('3a0606', '5e1010', '84201a'), seed=22, edge=0.2)
        g = human('human/priest', sk=skin('pale', 3), fc=face(eye='c060ff', glow=True, shadow=2, beard='grey'),
                  top=robe, sleeve=robe, pants=robe)
        g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(robe), inflate=0.55)
        g.box('head', (-3, 32, -3), (6, 3, 6), mantle)  # mitre
        for side, sx in sides():
            g.seg('head', side + 'Horn', (sx * 2.5, 33, 0), (sx * 0.6, 1, 0.3), 4, 1, 'bone')
        g.box('body', (-5, 19, -3), (10, 5, 6), mantle, decal=emblem(GOLD, 'eye', glow=True))
        skirt(g, robe, y0=0)
        for k in range(5):
            g.box('body', (-3 + k * 1.5, 17 - abs(k - 2) * 0.8, -2.6), (1, 1, 1), 'skull')  # bone beads
        return g

    def rogue_mage():
        # light, plain cloth: the element tint colours it in game
        robe = cloth(('7a7a7e', '9a9a9e', 'b8b8bc', 'd2d2d6', 'ececf0'), seed=31, hem=('5a5a60', '7a7a80'),
                     pattern=band(('8a8a90', 'c8c8d0'), 2))
        g = human('human/rogue_mage', sk=skin('fair', 4), fc=face(eye='e8f0ff', glow=True, brow=('5a4a3a',), beard='brown'),
                  top=robe, sleeve=robe, pants=robe, hair=hair_shell('brown', 'long', 3))
        hat(g, robe, robe, brim_w=12, y=31, crown_h=3, crown_w=7, tip=robe)
        skirt(g, robe, y0=0)
        g.box('body', (-4.5, 21, -2.5), (9, 3, 5), cloth(('4a4a50', '6a6a70', '8a8a90'), seed=32), inflate=0.1)
        belt(g, leather)
        g.box('body', (-4, 9, -3.2), (2, 3, 1), cloth(('3a2a1a', '5a4028'), seed=33))  # a book at the hip
        return g

    # ------------------------------------------------------------------------------------------ bandits
    def bandit():
        shirt = cloth(('5a5040', '766a54', '928468', 'aa9c7e'), seed=41, dirt=0.25, blood=0.08)
        vest = cloth(LEATHER, seed=42, edge=0.15)
        pants = cloth(('2a2418', '3a3222', '4c422e'), seed=43, dirt=0.2)
        g = human('human/bandit', sk=skin('tan', 5), fc=face(eye='4a3a2a', mask=('5a0c0c', '8a1a16', 'a82a20'), scar=True),
                  top=shirt, sleeve=shirt, fore=skin('tan', 6), pants=pants, hair=hair_shell('black', 'short', 5))
        g.box('body', (-4, 13, -2), (8, 11, 4), shell(vest, lambda t: t.face == 'front' and 3 <= t.i <= 4), inflate=0.3)
        belt(g)
        g.box('body', (2, 10.5, -3), (2, 2, 1), leather)
        g.box('head', (-4.5, 30, -4.5), (9, 2, 9), shell(cloth(('5a0c0c', '8a1a16'), seed=44), lambda t: t.face == 'top'), inflate=0.1)
        return g

    def bandit_archer():
        cloak = cloth(('1e2414', '2c341c', '3c4626', '4e5a32'), seed=51, hem=('141a0c', '1e2414'), dirt=0.15)
        tunic = cloth(('3a2a1a', '4e3a24', '644c30'), seed=52)
        g = human('human/bandit_archer', sk=skin('fair', 7), fc=face(eye='3a6a3a', mask=('2c341c', '3c4626'), shadow=2),
                  top=tunic, sleeve=tunic, fore=leather, pants=cloth(('2a2418', '3a3222'), seed=53))
        g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(cloak), inflate=0.5)
        g.box('body', (-4.5, 18, -2.5), (9, 6, 5), cloak, inflate=0.1)
        cape(g, cloak, y0=6)
        quiver(g)
        belt(g)
        return g

    def bandit_brute():
        hide = skin('tan', 8, tattoo=('1a2a3a', '2a3a4a'))
        strapm = cloth(DLEATHER, seed=61)
        g = human('human/bandit_brute', sk=skin('tan', 9), fc=face(eye='5a2a1a', beard='red', scar=True, brow=('4a1408',)),
                  top=hide, sleeve=hide, pants=cloth(('2a1a12', '3a2618', '4e3420'), seed=62, dirt=0.2))
        g.box('body', (-4, 12, -2), (8, 12, 4), strap(strapm, 1.3), inflate=0.2)
        pauldron(g, cloth(('2a2c30', '44484e', '62666e'), seed=63, edge=0.2), w=5, h=3, d=6, spikes='iron')
        g.box('rightForearm', (-8, 14, -2), (4, 3, 4), strapm, inflate=0.3)
        g.box('leftForearm', (4, 14, -2), (4, 3, 4), strapm, inflate=0.3)
        belt(g, cloth(DLEATHER, seed=64), buckle='buckle')
        return g

    def bandit_chief():
        coat = cloth(('3a0a0a', '561212', '741c18', '8e2a20'), seed=71, hem=GOLD, pattern=band(GOLD, 1))
        fur = cloth(('2a2018', '40342a', '5a4a3c', '76644f'), rough=0.3, fine=0.2, seed=72)
        g = human('human/bandit_chief', sk=skin('tan', 9), fc=face(eye='6a4a2a', beard='black', patch=True),
                  top=coat, sleeve=coat, fore=coat, hand=leather, pants=cloth(('1a1410', '2a2018'), seed=73),
                  hair=hair_shell('black', 'long', 9))
        skirt(g, coat, y0=4, inflate=0.3)
        g.box('body', (-5, 20, -3), (10, 4, 6), fur)
        hat(g, cloth(('141010', '221a18', '322624'), seed=74), cloth(('141010', '221a18', '322624'), seed=75), brim_w=11, y=31, crown_h=2, crown_w=8)
        g.box('head', (-4.5, 33, -2), (1, 3, 1), FEATHER)
        belt(g, buckle='buckle')
        return g

    def mercenary():
        gamb = cloth(('1a2440', '24325a', '304274', '40548a'), seed=81, hem=('101830', '1a2440'))
        g = human('human/mercenary', sk=skin('fair', 10), fc=face(eye='3a5a8a', beard='brown', brow=('3a2212',)),
                  top=gamb, sleeve=gamb, fore=steel, hand=leather, pants=cloth(('2a2a2e', '3a3a40', '4a4a52'), seed=82),
                  shin=steel, hair=hair_shell('brown', 'crop', 10))
        g.box('body', (-4, 15, -2), (8, 9, 4), steel, inflate=0.45)
        pauldron(g, steel, w=5, h=3, d=6)
        cape(g, cloth(('1a2440', '24325a', '304274'), seed=83, hem=('7a6a2a', 'b8a040')), y0=5)
        skirt(g, gamb, y0=8, inflate=0.3)
        belt(g)
        return g

    # ------------------------------------------------------------------------------------------ clan NPCs
    def guard():
        tabard = cloth(('14204a', '1c2c66', '263a80', '344c98'), seed=91, hem=GOLD)
        g = human('npc/guard', sk=skin('fair', 11), fc=face(eye='3a5a8a', beard='blond', brow=('7a5a24',)),
                  top='chain', sleeve='chain', fore=leather, hand=leather, pants=cloth(('2a2a2e', '3a3a40'), seed=92),
                  hair=hair_shell('blond', 'crop', 11))
        g.box('body', (-3.5, 7, -2.3), (7, 16, 0), tabard, decal=emblem(GOLD, 'sun'))
        g.box('body', (-3.5, 7, 2.3), (7, 16, 0), tabard)
        belt(g, buckle='buckle')
        return g

    def npc_archer():
        hood = cloth(('1a3414', '24461c', '305a26', '3e7032'), seed=101, hem=('12240e', '1a3414'))
        g = human('npc/archer', sk=skin('tan', 12), fc=face(eye='4a7a3a', shadow=1),
                  top=cloth(('4a3a24', '604c30', '78603c'), seed=102), sleeve=hood, fore=leather,
                  pants=cloth(('2e2618', '40361f'), seed=103))
        g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(hood, 1), inflate=0.5)
        g.box('body', (-4.5, 19, -2.5), (9, 5, 5), hood, inflate=0.1)
        quiver(g)
        belt(g)
        return g

    def healer():
        robe = cloth(('8a8a84', 'aeaea6', 'cacac2', 'e2e2da', 'f4f4ee'), seed=111, hem=('7a1414', 'a82020'),
                     pattern=band(('7a1414', 'a82020'), 1))
        g = human('npc/healer', sk=skin('dark', 13), fc=face(eye='3a2a1a', brow=('140c08',)),
                  top=robe, sleeve=robe, pants=robe, hair=hair_shell('black', 'long', 13))
        g.box('head', (-4, 24, -4), (8, 8, 8), shell(cloth(('8a8a84', 'cacac2', 'f4f4ee'), seed=112),
                                                    lambda t: t.face == 'front' and t.j >= 1 or t.face in ('left', 'right') and t.lz < 0.3 and t.j >= 2), inflate=0.45)
        skirt(g, robe, y0=1)
        g.bone('satchel', (3, 20, 0), 'body', rot=(0, 0, 0))
        g.box('satchel', (3.5, 9, -2.5), (2, 4, 5), leather, decal=emblem(('7a1414', 'c02a20'), 'cross'))
        g.box('body', (-4, 12, -2), (8, 12, 4), strap(leather, 1.0), inflate=0.25)
        return g

    def smith():
        apron = cloth(('2a1a10', '3e2818', '553820', '6e4a2c'), seed=121, dirt=0.3)
        shirt = cloth(('5a4a3a', '76624e', '927a62'), seed=122, dirt=0.3)
        g = human('npc/smith', sk=skin('tan', 14), fc=face(eye='3a2a1a', beard='brown', brow=('2a1408',)),
                  top=shirt, sleeve=shirt, fore=skin('tan', 15), hand=dleather, pants=cloth(('2a2420', '3a322a'), seed=123))
        g.box('head', (-4, 30, -4), (8, 2, 8), shell(cloth(('3a2a1a', '5a4028'), seed=124), lambda t: t.face == 'top' and False), inflate=0.3)
        g.box('body', (-3.5, 5, -2.3), (7, 17, 0), apron)
        belt(g, dleather)
        g.box('body', (-4.5, 8.5, -3), (1, 4, 1), 'iron')  # tongs at the belt
        return g

    def merchant():
        coat = cloth(('16301e', '204428', '2a5a34', '387044'), seed=131, hem=GOLD, pattern=band(GOLD, 1))
        g = human('npc/merchant', sk=skin('fair', 16), fc=face(eye='6a4a2a', beard='grey', wrinkles=True, brow=('6e6e6e',)),
                  top=coat, sleeve=coat, fore=coat, pants=cloth(('2a1e14', '3a2a1c'), seed=132))
        skirt(g, coat, y0=5, inflate=0.3)
        hat(g, cloth(('3a0a3a', '561456', '6e1e6e'), seed=133), cloth(('3a0a3a', '561456', '6e1e6e'), seed=134), brim_w=10, y=31, crown_h=2, crown_w=8)
        g.seg('head', 'plume', (3, 33, 1), (0.4, 1, 0.8), 5, 1, cloth(('8a1414', 'c02a20', 'e85a40'), seed=135))
        belt(g, buckle='buckle')
        g.box('body', (2, 9, -3.2), (2, 3, 2), cloth(('5a4028', '7a5a38'), seed=136))  # coin purse
        return g

    def nell():
        """The girl with the lantern: a pale face, a long dark blue cloak worn thin, the only warm light is what she carries."""
        cloak = cloth(('141a2c', '1e2740', '2a3654', '384868'), seed=161, hem=('5a4a2a', '8a7440'), dirt=0.25)
        dress = cloth(('4a463e', '6a6458', '8a8272', 'a49c88'), seed=162, hem=('2a2620', '3a342c'), hem_rows=2, dirt=0.35)
        iron = cloth(('1a1816', '2c2824', '443e36', '5e564a'), seed=163)
        g = human('npc/nell', sk=skin('pale', 21), fc=face(eye='6a86a8', brow=('3a2212',), mouth='8a5a58'),
                  top=dress, sleeve=cloak, pants=dress, hair=hair_shell('brown', 'long', 21), slim=True)
        skirt(g, dress, y0=2, inflate=0.4)
        g.box('body', (-4, 17, -2), (8, 7, 4), cloak, inflate=0.55)  # the shoulders of the cloak
        g.box('body', (-4.5, 3, 2.8), (9, 20, 0), cloak)
        g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(cloak, 1), inflate=0.7)
        g.box('body', (-1, 21, -2.9), (2, 2, 1), cloth(GOLD, seed=164))  # clasp
        # the lantern: a bone of its own, so that it hangs straight down whatever the arm does
        g.bone('lantern', (-5.5, 13, 0), 'rightForearm')
        g.box('lantern', (-6, 11, -1), (1, 2, 2), iron, inflate=-0.1)
        g.box('lantern', (-7, 10, -1.5), (3, 1, 3), iron)
        g.box('lantern', (-6.5, 7, -1), (2, 3, 2), glowing(('ff9a28', 'ffc850', 'fff4c0')))
        for x in (-7, -5):
            for z in (-1.5, 0.5):
                g.box('lantern', (x, 7, z), (1, 3, 1), iron, inflate=-0.2)
        g.box('lantern', (-7, 6, -1.5), (3, 1, 3), iron)
        # her eyelids: shown for the moment she blinks
        g.bone('lids', (0, 24, 0), 'head')
        for x in (-3, 1):
            g.box('lids', (x, 27, -4.08), (2, 1, 0), cloth(('9c7868', 'a88474'), seed=165))
        return g

    def osric():
        """The king before the ritual, seen only in memories: a tired father under a plain gold crown."""
        robe = cloth(('3a0c10', '5a141a', '7c2026', '9a3034'), seed=171, hem=GOLD[1:4], hem_rows=2, dirt=0.05)
        cloak = cloth(('2a080c', '440e14', '5e181e'), seed=172, hem=('8a8478', 'c8c2b4', 'e8e4da'), hem_rows=3, dirt=0.05)
        gold = cloth(GOLD, seed=173)
        g = human('npc/osric', sk=skin('fair', 22), fc=face(eye='5a6a7a', beard='grey' if 'grey' in HAIR else 'white', brow=('6a6458',), wrinkles=True),
                  top=robe, sleeve=robe, pants=robe, hair=hair_shell('grey' if 'grey' in HAIR else 'white', 'long', 22))
        skirt(g, robe, y0=1, inflate=0.4)
        g.box('body', (-4.5, 2, 2.8), (9, 21, 0), cloak)
        g.box('body', (-4.5, 20.5, -2.5), (9, 3, 5), cloth(('8a8478', 'b8b2a4', 'd8d2c4', 'ece8de'), seed=174), inflate=0.2)  # ermine
        g.box('body', (-1, 14, -2.6), (2, 6, 0), gold)
        g.box('head', (-4, 30, -4), (8, 1, 8), gold, inflate=0.55)
        for k, (x, z) in enumerate(((-4, -4.6), (-0.5, -4.6), (3, -4.6), (-4.6, 0), (3.6, 0), (-0.5, 3.6))):
            g.box('head', (x, 31.4, z), (1, 2, 1), gold)
        return g

    def child():
        """A village child in a nightshirt, drawn small: the ones who never got well."""
        shirt = cloth(('6a665a', '8e8a7c', 'aca898', 'c6c2b2'), seed=181, dirt=0.3)
        g = human('npc/child', sk=skin('fair', 23), fc=face(eye='4a5a4a', brow=('52321c',)), top=shirt, sleeve=shirt, fore=skin('fair', 24),
                  pants=shirt, shin=skin('fair', 25), boot=skin('fair', 26), hair=hair_shell('brown', 'short', 23), slim=True)
        skirt(g, shirt, y0=5, inflate=0.35)
        return g

    # who kept a breath, as they were before the ritual; seen only in memories
    def queen():
        gown = cloth(('4a0c14', '6e141e', '921e2a', 'b03440'), seed=301, hem=GOLD[1:4], hem_rows=2)
        white = cloth(('9a948a', 'c0baae', 'dedad0', 'f4f0e8'), seed=302)
        crown = cloth(GOLD, seed=303, edge=0.2)
        g = human('npc/queen', sk=skin('fair', 31), fc=face(eye='5a7a9a', brow=('3a2212',), mouth='a04848'), top=gown, sleeve=gown, fore=white,
                  pants=gown, hair=hair_shell('brown', 'long', 31), slim=True)
        skirt(g, gown, y0=0, inflate=0.6)
        g.box('body', (-4.5, 9, 2.4), (9, 15, 0), hairmat('brown', 32))
        g.box('body', (-1.5, 12, -2.4), (3, 10, 0), white)
        g.box('body', (-4, 21, -2), (8, 3, 4), white, inflate=0.35)
        g.box('head', (-4, 29, -4), (8, 1, 8), shell(crown, lambda t: t.face == 'top'), inflate=0.45)
        for x in (-3, -0.5, 2):
            g.box('head', (x, 30, -4.6), (1, 2 if x == -0.5 else 1, 1), crown)
        return g

    def physician():
        robe = cloth(('5a6a7c', '7c8c9e', '9eaebe', 'c0ced8'), seed=311, hem=('1e3a5a', '2e5480'), hem_rows=2, dirt=0.1)
        sash = cloth(('16283e', '20405e', '2e5a82'), seed=312)
        g = human('npc/physician', sk=skin('fair', 33), fc=face(eye='4a6a8a', beard='white', brow=('b0b0b8',), wrinkles=True), top=robe, sleeve=robe,
                  pants=robe, hair=hair_shell('white', 'short', 33))
        skirt(g, robe, y0=0)
        g.box('head', (-4, 30, -4), (8, 3, 8), sash, inflate=0.4)
        g.box('body', (-1.5, 2, -2.7), (3, 21, 0), sash)
        for side, sx in sides():
            g.box(side + 'Forearm', (ax(sx, -8.5, 5), 13, -2.5), (5, 3, 5), robe)
        g.box('body', (3, 11, -3), (3, 4, 3), leather)  # his bag
        return g

    def captain():
        coat = cloth(('0e1a38', '162850', '223a6c', '304e8a'), seed=321, hem=GOLD[1:4])
        g = human('npc/captain', sk=skin('tan', 34), fc=face(eye='3a4a5a', beard='black', brow=('1a1614',), scar=True), top=steel, sleeve=steel,
                  pants=cloth(('1a1a20', '2a2a32'), seed=322), hair=hair_shell('black', 'short', 34))
        skirt(g, coat, y0=5)
        pauldron(g, steel)
        g.box('body', (-4, 12, -2), (8, 9, 4), coat, inflate=0.35, decal=emblem(GOLD, 'cross'))
        cape(g, coat, y0=2, w=10)
        belt(g)
        g.box('head', (-4, 29, -4), (8, 3, 8), steel, inflate=0.5)
        g.box('head', (-0.5, 32, -4), (1, 3, 8), cloth(('6a1014', '9a1c20', 'c03034'), seed=323))  # crest
        return g

    def rider():
        cloak = cloth(('1a4a4c', '246468', '348488', '58a8a8'), seed=331, hem=('8a8a84', 'c8c8c0'), dirt=0.2)
        shirt = cloth(('5a5648', '7c7664', 'a09a84'), seed=332)
        g = human('npc/rider', sk=skin('fair', 35), fc=face(eye='4a8a8a', beard='brown', brow=('3a2212',)), top=shirt, sleeve=shirt, fore=leather,
                  pants=cloth(('2a2420', '3e342a', '54483a'), seed=333), shin=leather, hair=hair_shell('brown', 'short', 35))
        g.box('body', (-4, 17, -2), (8, 7, 4), cloak, inflate=0.6)
        cape(g, cloak, y0=1, w=10)
        belt(g)
        g.box('body', (-1, 20, -3.1), (2, 2, 1), gold)
        g.box('body', (-6, 11, -1.5), (2, 5, 4), leather)
        return g

    def scribe():
        robe = cloth(('241232', '361e4a', '4a2c62', '60407c'), seed=341, hem=('8a7a5a', 'b0a078'), dirt=0.1)
        paper = cloth(('b0a484', 'd0c6a6', 'e8e0c6'), seed=342)
        g = human('npc/scribe', sk=skin('fair', 36), fc=face(eye='6a4a8a', brow=('6e6e6e',), mouth='8a5048', wrinkles=True), top=robe, sleeve=robe,
                  pants=robe, hair=hair_shell('grey', 'short', 36), slim=True)
        skirt(g, robe, y0=0)
        g.box('head', (-2, 31, 1), (4, 3, 4), hairmat('grey', 37))  # a bun, with a quill in it
        g.box('head', (1.5, 32, 2.5), (1, 5, 1), FEATHER, inflate=-0.2)
        g.box('body', (-4, 21, -2), (8, 3, 4), cloth(('8a7a5a', 'b0a078', 'd0c49a'), seed=343), inflate=0.3)
        g.box('body', (2.2, 11, -3), (2, 5, 2), paper)
        belt(g)
        return g

    def herald():
        # whoever comes for the dead, before they broke its wings
        robe = cloth(('a8a49a', 'cac6bc', 'e6e2da', 'fcfaf4'), seed=351, hem=GOLD[2:5], hem_rows=2)
        wing = cloth(('b8b8b8', 'd6d6d4', 'eeeeea', 'ffffff'), seed=352, rough=0.2)
        halo = glowing(('e0b040', 'ffe060', 'fff8c0', 'ffffff'))
        g = human('npc/herald', sk=skin('pale', 38), fc=face(eye='e8c040', brow=('c8a860',), mouth='a07a70'), top=robe, sleeve=robe, pants=robe,
                  boot=skin('pale', 39), hair=hair_shell('blond', 'long', 38), slim=True)
        skirt(g, robe, y0=2, inflate=0.5)
        belt(g, gold)
        g.box('body', (-4, 21, -2), (8, 3, 4), gold, inflate=0.3)
        for z in (-3, 2):
            g.box('head', (-3, 35, z), (6, 1, 1), halo)
        for x in (-3, 2):
            g.box('head', (x, 35, -2), (1, 1, 4), halo)
        for name, sx in (('wingL', 1), ('wingR', -1)):
            g.bone(name, (sx * 2, 22.5, 2), 'body', (-10, sx * -48, sx * -12))
            x = 2 if sx > 0 else -3
            g.box(name, (x, 14, 2), (1, 13, 7), wing)
            g.box(name, (x, 6, 8), (1, 20, 7), wing)
            g.box(name, (x + 0.2 * sx, 2, 11), (1, 9, 4), wing)
        return g

    def farmer():
        shirt = cloth(('5a1a14', '7a261c', '963226'), seed=141, pattern=plaid(('2a0c0a', '3a120e')))
        over = cloth(('1e2c4a', '2a3c60', '384e78'), seed=142, dirt=0.2)
        straw = cloth(('7a6024', 'a08434', 'c4a448', 'dcc068'), seed=143, rough=0.2)
        g = human('npc/farmer', sk=skin('tan', 17), fc=face(eye='3a5a2a', brow=('52321c',)),
                  top=shirt, sleeve=shirt, fore=skin('tan', 18), pants=over, hair=hair_shell('brown', 'short', 17))
        g.box('body', (-3.5, 12, -2.2), (7, 6, 0), over)
        for x in (-3, 2):
            g.box('body', (x, 18, -2.25), (1, 6, 0), over)
        hat(g, straw, straw, brim_w=12, y=31, crown_h=2, crown_w=8)
        return g

    def miner():
        shirt = cloth(('3a3a36', '4e4e48', '62625a'), seed=151, dirt=0.4)
        helm = cloth(('6a5a14', '8a7618', 'aa9220', 'c8ac30'), seed=152, edge=0.2)
        g = human('npc/miner', sk=skin('fair', 19), fc=face(eye='3a3a3a', beard='black', brow=('1a1614',)),
                  top=shirt, sleeve=shirt, fore=skin('fair', 20), pants=cloth(('2a2420', '3a322a'), seed=153, dirt=0.4))
        g.box('head', (-4.5, 29, -4.5), (9, 3, 9), helm)
        g.box('head', (-5, 29, -5), (10, 1, 10), helm)
        g.box('head', (-1, 30, -5.5), (2, 2, 1), glowing(('e0b040', 'ffe080', 'fffbd0')))  # the lamp
        for x in (-3, 2):
            g.box('body', (x, 12, -2.25), (1, 12, 0), leather)
        for side, sx in sides():
            g.box(side + 'Shin', (ax(sx, -3.9, 4), 4.5, -2.5), (4, 2, 1), leather)
        belt(g)
        return g

    # ------------------------------------------------------------------------------------------ arcanists
    def mage(gid, robe_cols, hem_cols, glow_cols, hairc, eye, headgear, beard=None, sk='fair', extra=None, seed=0):
        robe = cloth(robe_cols, seed=200 + seed, hem=hem_cols, hem_rows=2,
                     pattern=chain_of(band(hem_cols, 2), runes(glow_cols, 0.06, seed)))
        g = human(gid, sk=skin(sk, 200 + seed), fc=face(eye=eye, glow=True, beard=beard, brow=HAIR[hairc][1:3]),
                  top=robe, sleeve=robe, pants=robe, hair=hair_shell(hairc, 'long', 200 + seed))
        skirt(g, robe, y0=0)
        g.box('body', (-4.5, 20, -2.5), (9, 4, 5), cloth(hem_cols, seed=201 + seed, edge=0.2), decal=emblem(glow_cols, 'diamond', glow=True))
        for side, sx in sides():
            g.box(side + 'Forearm', (ax(sx, -8.5, 5), 13, -2.5), (5, 3, 5), robe)  # wide cuffs
        headgear(g, robe)
        if extra:
            extra(g, robe)
        return g

    def pyro():
        def hood(g, robe):
            g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(robe, 2), inflate=0.5)
            g.box('head', (-1.5, 32, -1), (3, 2, 4), robe)

        def flames(g, robe):
            fl = glowing(('a82004', 'e85a0c', 'ffa020', 'ffe070'))
            for k, x in enumerate((-4, -1.5, 1, 3)):
                g.box('body', (x, 0, -2.6), (1, 2 + (k % 2), 0), fl)
        return mage('mage/pyromancer', ('2a0604', '4a0e06', '6e1a08', '922c0c', 'b04412'), ('6a3a08', 'a86a14', 'e0a030'),
                    ('ff7a1a', 'ffc040', 'fff0a0'), 'red', 'ffa020', hood, sk='tan', extra=flames, seed=1)

    def cryo():
        def hood(g, robe):
            g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(robe, 2), inflate=0.5)

        def ice(g, robe):
            cr = glowing(('3a7ab0', '7ac0e8', 'c8f0ff', 'ffffff'))
            for side, sx in sides():
                g.seg(side + 'Arm', side + 'Ice', (sx * 7, 24, 0), (sx * 0.4, 1, -0.2), 3, 1, cr)
                g.seg(side + 'Arm', side + 'Ice2', (sx * 6.5, 24, 1.5), (sx * 0.2, 1, 0.3), 2, 1, cr)
        return mage('mage/cryomancer', ('7a8ea0', '96aabc', 'b4c6d6', 'd0e0ec', 'eaf4fa'), ('1a3a5a', '2a5a8a', '4a7ab0'),
                    ('8ad8ff', 'd0f4ff', 'ffffff'), 'white', '9ae8ff', hood, beard='white', sk='pale', extra=ice, seed=2)

    def storm():
        def circlet(g, robe):
            gl = gold
            g.box('head', (-4, 29, -4), (8, 1, 8), shell(gl, lambda t: t.face == 'top'), inflate=0.4)
            g.seg('head', 'spike', (0, 30, -4.2), (0, 1, -0.2), 3, 1, glowing(('c8a020', 'ffe060', 'fffbd0')))
        return mage('mage/stormcaller', ('0e1430', '16204a', '20306a', '2c4288', '3c56a0'), GOLD,
                    ('ffe060', 'fff8b0', 'ffffff'), 'grey', 'fff070', circlet, beard='grey', seed=3)

    def hexer():
        def witch(g, robe):
            hat(g, robe, robe, brim_w=12, y=31, crown_h=3, crown_w=6, tip=robe)

        def charms(g, robe):
            for k in range(5):
                g.box('body', (-3 + k * 1.5, 18 - abs(k - 2) * 0.8, -2.7), (1, 1, 1), 'skull' if k % 2 == 0 else 'bone')
        return mage('mage/hexer', ('0c140c', '142014', '1e2e1c', '2a3e26', '384e32'), ('2a1a3a', '3e2656', '5a3a7a'),
                    ('60ff70', 'b0ffb0', 'f0fff0'), 'black', '70ff60', witch, sk='grey', extra=charms, seed=4)

    def arcanist():
        def tall(g, robe):
            hat(g, robe, robe, brim_w=11, y=31, crown_h=4, crown_w=6, tip=robe)
            g.box('head', (-3, 32, -3), (6, 1, 6), shell(gold, lambda t: t.face == 'top'), inflate=0.3)
        return mage('mage/arcanist', ('1a0a2a', '2a1240', '3c1c5a', '502874', '64368c'), GOLD,
                    ('c070ff', 'e8b8ff', 'ffffff'), 'white', 'd080ff', tall, beard='white', seed=5)

    # ------------------------------------------------------------------------------------------ skeletons
    def skeleton(gid, bone_mat, fc, scale_w=2):
        g = G.Geo(gid)
        frame(g, elbow=17)
        g.box('head', (-4, 24, -4), (8, 8, 8), bone_mat, decal=fc)
        g.box('body', (-4, 21, -2), (8, 3, 4), bone_mat)  # collar
        g.box('body', (-3.5, 15, -1.5), (7, 6, 3), cloth_ribs(bone_mat))
        g.box('body', (-0.5, 12, -0.5), (1, 9, 1), bone_mat)  # spine
        g.box('body', (-3.5, 11, -1.5), (7, 2, 3), bone_mat)  # pelvis
        for side, sx in sides():
            x = ax(sx, -6, 2)
            g.box(side + 'Arm', (x, 17, -1), (2, 7, 2), bone_mat)
            g.box(side + 'Forearm', (x, 11, -1), (2, 6, 2), bone_mat)
            g.box(side + 'Forearm', (ax(sx, -6.5, 3), 10, -1.5), (3, 1, 3), bone_mat)
            lx = ax(sx, -2.9, 2)
            g.box(side + 'Leg', (lx, 6, -1), (2, 6, 2), bone_mat)
            g.box(side + 'Shin', (lx, 0, -1), (2, 6, 2), bone_mat)
            g.box(side + 'Shin', (ax(sx, -3.4, 3), 0, -2), (3, 1, 3), bone_mat)
        return g

    def cloth_ribs(bone_mat):
        f = MAT[bone_mat]
        return reg(MAT, lambda t: (None,) if t.face in ('front', 'back') and t.j % 2 == 1 and 0 < t.i < t.fw - 1 else f(t), 'rb')

    BONEW = cloth(('8c8270', 'aa9e88', 'c4b89e', 'dcd2b8', 'eee6d0'), base=0.55, rough=0.12, seed=301)
    BONED = cloth(('0c0c0e', '18181c', '242428', '323238', '42424a'), base=0.5, rough=0.12, seed=302, edge=0.12)

    def legionary():
        rust = cloth(('3a1e10', '5a2e14', '7a4420', '8a5a34', '6a6a6a'), seed=311, edge=0.2, dirt=0.3)
        crest = cloth(('5a0a0a', '8a1414', 'b02a20'), rough=0.25, seed=312)
        g = skeleton('bone/legionary', BONEW, skull_face())
        g.box('head', (-4, 27, -4), (8, 5, 8), shell(rust, lambda t: t.face == 'front' and t.j >= 1 and 1 <= t.i <= 6), inflate=0.5)
        for side, sx in sides():
            g.box('head', (ax(sx, -4.5, 1), 23, -3), (1, 4, 3), rust)  # cheek guards
        g.box('head', (-0.5, 32.5, -4), (1, 2, 8), crest)
        g.box('body', (-4, 14, -2), (8, 9, 4), rust, inflate=0.6)
        for k in range(4):
            g.box('body', (-4 + k * 2, 7, -2.6), (2, 5, 0), dleather)  # pteruges
        pauldron(g, rust, w=4, h=3, d=5)
        return g

    def bone_archer():
        rag = cloth(('2a2a24', '3a3a32', '4e4e44', '626258'), seed=321, hem=('1a1a16', '2a2a24'), dirt=0.3)
        g = skeleton('bone/bone_archer', BONEW, skull_face())
        g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(rag, 2), inflate=0.5)
        g.box('body', (-4.5, 17, -2.5), (9, 7, 5), shell(rag, lambda t: t.face in ('front',) and t.j >= 4 and h3(t.i, t.j, 4) > 0.4))
        quiver(g, mat=dleather)
        return g

    def bearer():
        plate = cloth(('0e0e12', '1a1a20', '28282e', '3a3a42', '50505a'), seed=331, edge=0.25)
        banner = cloth(('3a0606', '5a0c0c', '7a1414', '962018'), seed=332, hem=GOLD)
        g = skeleton('bone/bearer', BONED, skull_face(glow='60f0ff'))
        g.box('head', (-4, 27, -4), (8, 5, 8), shell(plate, lambda t: t.face == 'front' and t.j >= 2 and 1 <= t.i <= 6), inflate=0.5)
        for side, sx in sides():
            g.seg('head', side + 'Horn', (sx * 3.5, 31, -1), (sx * 0.8, 0.7, 0.2), 4, 1, 'horn')
        g.box('body', (-4, 14, -2), (8, 10, 4), plate, inflate=0.6)
        pauldron(g, plate, w=5, h=3, d=6, spikes='iron')
        g.bone('banner', (0, 24, 3), 'body')
        g.box('banner', (-0.5, 10, 2.5), (1, 26, 1), WOOD)
        g.box('banner', (-5, 34, 2.5), (10, 1, 1), WOOD)
        g.box('banner', (-4.5, 23, 3.6), (9, 11, 0), banner, decal=emblem(GOLD, 'skull'))
        return g

    # ------------------------------------------------------------------------------------------ beasts
    def boar():
        hide = cloth(('2a140e', '3e2014', '56301e', '6e4028', '865234'), seed=401, rough=0.22, fine=0.14, blood=0.08)
        bristle = cloth(('120a08', '1e140e', '2c2018', '3a2c22'), seed=402, rough=0.3, fine=0.25)
        bonep = cloth(('6e6655', '9a907a', 'c2b89e', 'ddd4bb'), seed=403, edge=0.2)
        g = G.Geo('beast/boar')
        g.bone('body', (0, 12, 0))
        g.box('body', (-6, 6, -9), (12, 10, 18), hide)
        g.box('body', (-5, 15, -9), (10, 4, 10), bristle)  # hump
        for k in range(5):
            g.seg('body', 'mane%d' % k, (0, 17.5 + (2 - abs(k - 1)) * 0.5, -8 + k * 3.5), (0, 1, 0.5 + k * 0.1), 4 - abs(k - 1) * 0.6, 1, 'bone')
        g.box('body', (-5.5, 13, 0), (11, 3, 7), bonep, inflate=0.2)  # bone plates down the back
        g.box('body', (-1, 11, 9), (2, 3, 2), bristle)  # tail stub
        g.bone('head', (0, 12, -9))
        g.box('head', (-4.5, 6, -17), (9, 9, 8), hide, decal=face(eye='ff3020', glow=True, brow=('120a08',), mouth='120a08'))
        g.box('head', (-2.5, 6, -19), (5, 4, 2), cloth(('5a2a22', '7a3c30', '985044'), seed=404), decal=nostrils())
        g.box('head', (-4.5, 13, -14), (9, 3, 6), bristle, inflate=0.1)
        for side, sx in sides():
            g.seg('head', side + 'Tusk', (sx * 3, 7, -18), (sx * 0.5, 1, -0.6), 5, 1, cloth(('8a8270', 'c4b89e', 'eee6d0'), base=0.6, rough=0.08, edge=0.15))
            g.seg('head', side + 'Ear', (sx * 4, 14, -11), (sx * 1, 0.6, 0.5), 3, 1, hide)
        for name, x, z in (('legFR', -3.5, -6), ('legFL', 3.5, -6), ('legBR', -3.5, 6), ('legBL', 3.5, 6)):
            g.bone(name, (x, 7, z))
            g.box(name, (x - 2, 2, z - 2), (4, 6, 4), hide)
            g.box(name, (x - 2, 0, z - 2), (4, 2, 4), cloth(('0e0a08', '1a1410', '2a201a'), seed=405))  # hooves
        return g

    def nostrils():
        def d(t):
            if t.j == 1 and t.i in (1, 3):
                return hexc('1a0a08'),
            return None
        return reg(DEC, d, 'ns')

    def spider():
        chitin = cloth(('08080a', '121216', '1c1c22', '28282e', '36363e'), seed=411, rough=0.12, edge=0.15,
                       pattern=lambda t, v: ((lambda c: (c, c))(pick(ramp('2a8a10', '5ad020', 'a8ff50'), 0.6, t))
                                             if t.face == 'top' and t.cube.size[2] >= 10 and (t.i % 5 == 2) and t.j % 3 != 0 else None))
        hairy = cloth(('100e0c', '1e1a16', '2e2822', '3e362e'), seed=412, rough=0.3, fine=0.25)
        venom = glowing(('2a8a10', '5ad020', 'a8ff50', 'e8ffc0'))
        g = G.Geo('beast/spider')
        g.bone('body', (0, 9, 0))
        g.box('body', (-3, 6, -3), (6, 6, 6), hairy)  # thorax
        g.bone('abdomen', (0, 9, 3), 'body', rot=(12, 0, 0))
        g.box('abdomen', (-6, 4, 3), (12, 10, 13), chitin)
        g.box('abdomen', (-2, 13.5, 5), (4, 2, 8), venom)
        for k in range(3):
            g.seg('abdomen', 'spine%d' % k, (0, 14, 5 + k * 3.5), (0, 1, 0.3), 3, 1, 'horn')
        g.bone('head', (0, 9, -3))
        g.box('head', (-4, 5, -11), (8, 8, 8), chitin, decal=spider_eyes())
        for side, sx in sides():
            g.seg('head', side + 'Fang', (sx * 1.5, 6, -10.5), (sx * 0.2, -1, -0.4), 3, 1, venom)
        legs = (('backLegR', -1, 2), ('backLegL', 1, 2), ('hindLegR', -1, 1), ('hindLegL', 1, 1),
                ('midLegR', -1, 0), ('midLegL', 1, 0), ('frontLegR', -1, -1), ('frontLegL', 1, -1))
        for name, sx, z in legs:
            g.bone(name, (sx * 4, 9, z), rot=(0, 0, 68.75 if sx < 0 else -68.75))
            g.box(name, (sx * 4 - 7 if sx < 0 else 4, 8, z - 1), (7, 2, 2), hairy)
            knee = sx * 11
            kn = name + 'Shin'
            g.bone(kn, (knee, 9, z), name, rot=(0, 0, -91.7 if sx < 0 else 91.7))
            g.box(kn, (knee - 10 if sx < 0 else knee, 8.5, z - 0.5), (10, 1, 1), chitin, inflate=0.2)
        return g

    def spider_eyes():
        def d(t):
            if (t.j, t.i) in ((2, 1), (2, 6), (3, 2), (3, 5), (2, 3), (2, 4), (4, 1), (4, 6)):
                c = hexc('a8ff50') if t.j != 2 or t.i in (3, 4) else hexc('5ad020')
                return c, c
            return None
        return reg(DEC, d, 'se')

    def burrower():
        plate = cloth(('2a2018', '3e3022', '54422e', '6a563c', '82704e'), seed=421, edge=0.25, rough=0.2)
        soft = cloth(('3a2a20', '503a2c', '6a4e3a'), seed=422)
        rock = cloth(('2e2e30', '444448', '5c5c60', '76767a'), seed=423, rough=0.3, fine=0.2)
        g = G.Geo('beast/burrower')
        sizes = ((5, 4, 3), (7, 5, 3), (10, 7, 4), (8, 6, 4), (6, 5, 4), (4, 3, 3), (2, 2, 3))
        z = -11.0
        for i, (w, h, d) in enumerate(sizes):
            n = 'seg%d' % i
            zc = z + d / 2.0
            g.bone(n, (0, h, zc))
            g.box(n, (-w / 2.0, 0, z), (w, h, d), plate if i else soft, decal=burrow_face() if i == 0 else None)
            if 1 <= i <= 4:
                g.box(n, (-w / 2.0 - 0.5, h - 1, z + 0.5), (w + 1, 2, d - 1), rock)
            z += d
        for side, sx in sides():
            g.seg('seg0', side + 'Mandible', (sx * 1.5, 1.5, -11), (sx * 0.5, 0, -1), 4, 1, 'horn')
        g.seg('seg6', 'stinger', (0, 1, z), (0, 0.3, 1), 3, 1, 'horn')
        return g

    def burrow_face():
        def d(t):
            if t.j == 1 and t.i in (0, 4):
                c = hexc('ffb030')
                return c, c
            if t.j >= 3 and 1 <= t.i <= 3:
                return hexc('1a0a06'),
            return None
        return reg(DEC, d, 'bf')

    BUILDERS = (cultist, priest, rogue_mage, bandit, bandit_archer, bandit_brute, bandit_chief, mercenary,
                guard, npc_archer, healer, smith, merchant, nell, osric, child, queen, physician, captain, rider, scribe, herald, farmer, miner, pyro, cryo, storm, hexer, arcanist,
                legionary, bone_archer, bearer, boar, spider, burrower)
    for f in BUILDERS:
        G.MODELS[f().id] = f
    import types
    return types.SimpleNamespace(**{k: v for k, v in locals().items() if k not in ('G', 'types')})
