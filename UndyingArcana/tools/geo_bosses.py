"""The other ten bosses and the Zombie Warlord for geo_gen.py (0.18 wave 4).

Each keeps its old silhouette and rest pose (boss_clips.REST) so its clips read the same; weapons that were part of
the old model are bones under the right forearm (the Warlord's sword stays a held item). The Fallen Seraph's wings
keep the old pivots and rest angles, since its clips move wingL/wingR by name.
"""
import math


def register(G, H):
    hexc, ramp, pick, shade, h3, vnoise, lerp, worley = G.hexc, G.ramp, G.pick, G.shade, G.h3, G.vnoise, G.lerp, G.worley
    cloth, shell, glowing, band, runes, chain_of = H.cloth, H.shell, H.glowing, H.band, H.runes, H.chain_of
    face, skull_face, emblem, hood_shell, hair_shell, strap = H.face, H.skull_face, H.emblem, H.hood_shell, H.hair_shell, H.strap
    ax, sides, reg = H.ax, H.sides, H.reg
    MAT, DEC = G.MATERIALS, G.DECALS
    GOLD, STEELC = H.GOLD, H.STEELC
    gold, steel, leather, dleather = H.gold, H.steel, H.leather, H.dleather

    def bframe(g, sh=(5, 22), hip=(1.9, 12), elbow=17, knee=6, fx=None):
        g.bone('body', (0, 24, 0))
        g.bone('head', (0, 24, 0))
        for side, sx in sides():
            g.bone(side + 'Arm', (sx * sh[0], sh[1], 0))
            g.bone(side + 'Forearm', (sx * (fx if fx is not None else sh[0] + 1), elbow, 0), side + 'Arm')
            g.bone(side + 'Leg', (sx * hip[0], hip[1], 0))
            g.bone(side + 'Shin', (sx * hip[0], knee, 0), side + 'Leg')

    def cracked(rock_cols, glow_cols, cell=5.0, seed=0, low_heat=True):
        """Stone split by glowing cracks (the Infernal Brute's hide, in other colours)."""
        rock, hot = ramp(*rock_cols), ramp(*glow_cols)

        def m(t):
            v = shade(t, 0.45, 0.22, 0.08, 0.35, 500 + seed)
            d1, d2 = worley(t.x / cell, t.y / cell, t.z / cell, 510 + seed)
            e = d2 - d1
            op = vnoise(t.x * 0.22, t.y * 0.22, t.z * 0.22, 520 + seed) + ((14 - t.y) * 0.015 if low_heat else 0)
            if e < 0.055 and op > 0.5:
                c = pick(hot, 0.4 + 0.5 * vnoise(t.x * 0.3, t.y * 0.3, t.z * 0.3, 530 + seed) + (0.2 if e < 0.025 else 0), t)
                return c, lerp(c, (0, 0, 0), 0.3)
            if e < 0.11 and op > 0.45:
                return pick(rock, v - 0.3, t),
            return pick(rock, v, t),
        return reg(MAT, m, 'ck')

    def ribcage(inner):
        f = MAT[inner]
        return reg(MAT, lambda t: (None,) if t.face in ('front', 'back', 'left', 'right') and t.j % 2 == 1 and 0 < t.i < t.fw - 1 and t.j < t.fh - 1 else f(t), 'rc')

    def specks(cols, glow_cols, density=0.05, seed=0, **kw):
        sp = ramp(*glow_cols)

        def p(t, v):
            if t.face != 'bottom' and h3(int(t.x * 2), int(t.y * 2), int(t.z * 2), 600 + seed) < density:
                c = pick(sp, 0.5 + h3(t.i, t.j, seed) * 0.5, t)
                return c, c
            return None
        return cloth(cols, pattern=p, seed=seed, **kw)

    def feathers(cols, tip_cols, seed=0):
        R, T = ramp(*cols), ramp(*tip_cols)

        def m(t):
            v = shade(t, 0.55, 0.06, 0.04, 0.5, 620 + seed)
            # rows of overlapping feathers: each row lighter at its top, a dark seam under it
            row = int((t.y + (t.z * 0.5)) / 3.0)
            fy = ((t.y + t.z * 0.5) / 3.0) - row
            v += (fy - 0.5) * 0.35
            if fy < 0.12:
                v -= 0.25
            if t.ly < 0.22:
                return pick(T, v, t),
            return pick(R, v + (0.08 if (t.i + row) % 3 == 0 else 0), t),
        return reg(MAT, m, 'ft')

    def ermine(t):
        v = shade(t, 0.7, 0.06, 0.04, 0.5, 640)
        if (t.i * 3 + t.j * 5) % 11 == 0 and t.face != 'bottom':
            return hexc('101010'),
        return pick(ramp('a8a8a8', 'd0d0cc', 'eeeee8', 'fafaf6'), v, t),
    ERMINE = reg(MAT, ermine, 'er')

    def gem(col):
        return glowing((col[0], col[1], col[2], 'ffffff'))

    # ------------------------------------------------------------------------------------------ face decals
    def zface(eye, glow=True, mouth='2a0c0a', jaw_teeth=True):
        E = hexc(eye)

        def d(t):
            i, j = t.i, t.j
            if j == 3 and 1 <= i <= t.fw - 2:
                return pick(ramp('1a2a10', '2a3a18'), 0.3, t),
            if j == 4 and i in (1, 2, t.fw - 3, t.fw - 2):
                if i in (2, t.fw - 3):
                    return (E, E) if glow else (E,)
                return hexc('0c0a08'),
            if jaw_teeth and j == 6 and 2 <= i <= t.fw - 3:
                return hexc('d8ccaa') if i % 2 else hexc(mouth),
            if j == 7 and 2 <= i <= t.fw - 3:
                return hexc(mouth),
            return None
        return reg(DEC, d, 'zf')

    def visor(col, rows=(3,), slit_cols=None):
        C = hexc(col)

        def d(t):
            if t.j in rows and 1 <= t.i <= t.fw - 2:
                if slit_cols is None or t.i in slit_cols:
                    return C, C
                return hexc('050608'),
            return None
        return reg(DEC, d, 'vz')

    def hag_face(t):
        i, j = t.i, t.j
        if j == 3 and i in (1, 5):
            c = hexc('d8ff40')
            return c, c
        if j == 3 and i in (2, 4):
            return hexc('1a240a'),
        if j in (4, 5) and i == 3:
            return pick(ramp('3a4a20', '4e6030'), 0.3, t),
        if j == 6 and 1 <= i <= 5:
            return (hexc('c8c098') if i in (2, 5) else hexc('140a06')),
        return None
    HAG = reg(DEC, hag_face, 'hg')

    def vamp_face(t):
        i, j = t.i, t.j
        if j == 3 and i in (1, 2, 5, 6):
            return hexc('120808'),
        if j == 4 and i in (2, 5):
            c = hexc('ff2a3a')
            return c, c
        if j == 4 and i in (1, 6):
            return hexc('e6e0e0'),
        if j == 6 and i in (3, 4):
            return hexc('8a0a14'),
        if j == 7 and i in (3,):
            return hexc('f0f0f0'),  # a fang
        return None
    VAMP = reg(DEC, vamp_face, 'vp')

    def void_eyes(t):
        if (t.j, t.i) in ((2, 1), (2, 4), (3, 2), (3, 3), (1, 0), (1, 5), (4, 1), (4, 4)):
            c = hexc('d070ff') if t.j in (2, 3) else hexc('8a30d0')
            return c, c
        if t.j >= 6 and 0 < t.i < t.fw - 1:
            return (hexc('e0d0ff') if t.i % 2 else hexc('0a0410')),
        return None
    VOID_EYES = reg(DEC, void_eyes, 've')

    def mask(t):
        if t.j == 3 and t.i in (1, 2, 5, 6):
            c = hexc('70ffe0')
            return c, c
        if t.j == 6 and 2 <= t.i <= 5:
            return hexc('3a5a5a'),
        return None
    MASK = reg(DEC, mask, 'mk')

    # ------------------------------------------------------------------------------------------ bosses
    def bone_colossus():
        B = cloth(('6e6050', '978670', 'bba98a', 'd6c6a4', 'ece0c2'), base=0.55, rough=0.14, seed=701, dirt=0.25, edge=0.12)
        rag = cloth(('5a4428', '7a5e38', '9a7c4c', 'b89a64'), seed=702, hem=('3a2a18', '5a4428'))
        g = G.Geo('boss/bone_colossus')
        bframe(g, sh=(7, 21), hip=(3, 12), elbow=14, knee=6)
        g.box('head', (-4, 25, -5), (8, 7, 8), B, decal=skull_face(glow='ffb020', jaw=False))
        g.bone('jaw', (0, 25.5, -1), 'head', (10, 0, 0))
        g.box('jaw', (-3.5, 23, -5.5), (7, 3, 6), B, decal='teeth')
        for side, sx in sides():
            end = g.seg('head', side + 'Horn', (sx * 3.5, 30, -2), (sx * 1, 0.5, 0.5), 5, 2, B)
            g.seg('head', side + 'HornTip', end, (sx * 0.2, 1, 0.6), 4, 1, B)
        g.box('body', (-7, 21, -2.5), (14, 2, 5), B)  # collar bones
        g.box('body', (-5.5, 14, -3), (11, 7, 6), ribcage(B))
        g.box('body', (-1, 10, 0.5), (2, 14, 2), B)  # spine
        g.box('body', (-4.5, 8, -2.5), (9, 3, 5), B)  # pelvis
        g.box('body', (-3.5, 2, -2.9), (7, 7, 0), rag)
        g.box('body', (-3.5, 2, 2.9), (7, 7, 0), rag)
        for k in range(4):
            g.seg('body', 'spine%d' % k, (0, 13 + k * 3, 2.5), (0, 0.5, 1), 3 - (k % 2), 1, B)
        for side, sx in sides():
            x = ax(sx, -9, 3)
            g.box(side + 'Arm', (x, 14, -1.5), (3, 7, 3), B)
            g.box(side + 'Arm', (ax(sx, -10, 5), 19, -2.5), (5, 4, 5), B, decal=skull_face(glow='ffb020', jaw=False))
            g.box(side + 'Forearm', (x, 7, -1.5), (3, 7, 3), B)
            g.box(side + 'Forearm', (ax(sx, -9.5, 4), 3, -2), (4, 4, 4), B)
            lx = ax(sx, -4.5, 3)
            g.box(side + 'Leg', (lx, 6, -1.5), (3, 6, 3), B)
            g.box(side + 'Shin', (lx, 1, -1.5), (3, 5, 3), B)
            g.box(side + 'Shin', (ax(sx, -5, 4), 0, -3), (4, 1, 5), B)
        g.bone('weapon', (-7.5, 4.5, 0), 'rightForearm', (-22, 0, 0))
        g.box('weapon', (-8.5, 3.5, -15), (2, 2, 18), B)  # a giant's femur
        g.box('weapon', (-10, 2, -21), (5, 5, 6), B)
        for k in range(3):
            g.seg('weapon', 'club%d' % k, (-7.5, 6.5, -19 + k * 2), (0.3 * (k - 1), 1, -0.2), 3, 1, cloth(('4a3a2a', '6a5a44'), seed=703))
        return g

    def plague_mother():
        sk = cloth(('2e3a1e', '42522a', '586c36', '708646', '8aa05a'), seed=711, rough=0.18,
                   pattern=lambda t, v: ((lambda c: (c, lerp(c, (0, 0, 0), 0.4)))(pick(ramp('6a8a10', 'a8d020', 'e0ff70'), 0.7, t))
                                         if h3(int(t.x * 1.3), int(t.y * 1.3), int(t.z * 1.3), 712) > 0.95 and t.face != 'bottom' else None))
        rag = cloth(('1e1a12', '2c261a', '3c3424', '4c4430'), seed=713, hem=('120e0a', '1e1a12'), dirt=0.2)
        sac = glowing(('2a6a10', '4e9a1c', '86c83a', 'c8f080'))
        g = G.Geo('boss/plague_mother')
        bframe(g, sh=(6, 20), hip=(2.5, 11), elbow=14, knee=5)
        g.box('head', (-3.5, 22, -7), (7, 7, 7), sk, decal=HAG)
        g.seg('head', 'nose', (0, 25, -7), (0, -0.4, -1), 3, 1, sk)
        g.box('head', (-3.5, 22, -7), (7, 7, 7), hair_shell('grey', 'long', 711), inflate=0.3)
        g.box('head', (-4, 22, -7.5), (8, 8, 8), hood_shell(rag, 1), inflate=0.5)
        g.box('body', (-6, 9, -5), (12, 13, 9), sk)
        g.box('body', (-6.5, 16, -5.5), (13, 6, 10), shell(rag, lambda t: t.face == 'front' and 3 <= t.i <= t.fw - 4 and t.j >= 2), inflate=0.2)
        for k, (x, y, z) in enumerate(((-4, 15, 4), (0.5, 17, 4.5), (-1.5, 12, 4.2), (3, 13, 4))):
            g.box('body', (x, y, z), (3, 3, 3), sac)  # egg sacs on the hump
        g.box('body', (-6, 3, -5.2), (12, 7, 0), rag)
        for side, sx in sides():
            x = ax(sx, -9, 3)
            g.box(side + 'Arm', (x, 13, -1.5), (3, 7, 3), sk)
            g.box(side + 'Forearm', (x, 7, -1.5), (3, 7, 3), sk)
            g.box(side + 'Forearm', (ax(sx, -9.5, 4), 5, -2), (4, 2, 4), sk)
            for k in range(3):
                g.seg(side + 'Forearm', side + 'Claw%d' % k, (sx * 7.5 + (k - 1) * 1.2, 5, -1), (0, -1, -0.5), 4, 1, 'horn')
            lx = ax(sx, -4.5, 4)
            g.box(side + 'Leg', (lx, 5, -2), (4, 6, 4), sk)
            g.box(side + 'Leg', (lx, 3, -2), (4, 8, 4), rag, inflate=0.4)
            g.box(side + 'Shin', (lx, 1, -2), (4, 4, 4), sk)
            g.box(side + 'Shin', (lx, 0, -3), (4, 1, 5), sk)
        return g

    def lich(gid, robe_cols, hem_cols, glow_cols, eye, crown_cols, staff_head, shards=False):
        robe = cloth(robe_cols, seed=720, hem=hem_cols, hem_rows=2, pattern=chain_of(band(hem_cols, 2), runes(glow_cols, 0.05, 7)))
        skull = cloth(('6e6a70', '9a96a0', 'c2beca', 'e0dce6'), base=0.6, rough=0.08, seed=721)
        crown = glowing(crown_cols)
        g = G.Geo(gid)
        bframe(g)
        g.box('head', (-4, 24, -4), (8, 8, 8), skull, decal=skull_face(glow=eye))
        g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(robe, 2), inflate=0.5)
        g.box('head', (-4.5, 30.5, -4.5), (9, 1, 9), shell(cloth(crown_cols[:3], seed=722, edge=0.2), lambda t: t.face == 'top'), inflate=0.3)
        for k in range(5):
            a = (k - 2) * 0.35
            g.seg('head', 'crown%d' % k, (math.sin(a) * 4.2, 31, -math.cos(a) * 4.2), (math.sin(a) * 0.3, 1, -math.cos(a) * 0.2), 3 + (2 if k == 2 else 0), 1, crown)
        g.box('body', (-4, 12, -2), (8, 12, 4), robe)
        g.box('body', (-5.5, 19, -3), (11, 5, 6), cloth(('5a5a66', '8a8a96', 'b8b8c4', 'e0e0ea'), seed=723, rough=0.3, fine=0.2))
        g.box('body', (-2, 15, -2.3), (4, 3, 0), robe, decal=emblem(glow_cols, 'diamond', glow=True))
        for side, sx in sides():
            x = ax(sx, -8, 4)
            g.box(side + 'Arm', (x, 17, -2), (4, 7, 4), robe)
            g.box(side + 'Forearm', (x, 12, -2), (4, 5, 4), robe)
            g.box(side + 'Forearm', (ax(sx, -8.5, 5), 11, -2.5), (5, 3, 5), robe)
            g.box(side + 'Forearm', (x + 0.5, 9, -1.5), (3, 2, 3), skull)
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), robe)
            g.box(side + 'Leg', (lx, 0, -2), (4, 12, 4), robe, inflate=0.45)
            g.box(side + 'Shin', (lx, 0, -2), (4, 6, 4), robe)
            if shards:
                g.bone(side + 'Mirror', (sx * 8, 26, 2), 'body', (0, sx * 20, sx * 10))
                g.box(side + 'Mirror', (sx * 8 - 1.5, 23, 2), (3, 6, 0), glowing(('8a6ad0', 'c8b0ff', 'f4eaff', 'ffffff')))
        g.bone('staff', (-6, 10, 0), 'rightForearm')
        g.box('staff', (-6.5, 9.5, -16), (1, 1, 26), cloth(('101418', '1c2430', '2a3644'), seed=724, edge=0.1))
        g.box('staff', (-8, 8, -17), (4, 4, 1), cloth(crown_cols[:3], seed=725, edge=0.2))
        g.box('staff', (-7.5, 8.5, -20), (3, 3, 3), glowing(staff_head))
        for k in range(2):
            g.seg('staff', 'prong%d' % k, (-6 + (k * 2 - 1) * 1.5, 10, -17), ((k * 2 - 1) * 0.3, 0, -1), 4, 1, cloth(crown_cols[:3], seed=726))
        return g

    def frost_lich():
        return lich('boss/frost_lich', ('0a1428', '12203e', '1c3058', '284274', '365690'), ('a8c8e0', 'd0e8f8', 'f4fcff'),
                    ('8ad8ff', 'd0f4ff', 'ffffff'), '70e0ff', ('3a7ab0', '7ac0e8', 'c8f0ff', 'ffffff'), ('3a7ab0', '7ac0e8', 'c8f0ff', 'ffffff'))

    def mirror_lich():
        return lich('boss/mirror_lich', ('1a0a2a', '2a1242', '3c1c5c', '502a78', '643a90'), ('c0b0d8', 'e0d8f0', 'fcf8ff'),
                    ('c8a0ff', 'eedcff', 'ffffff'), 'e0b0ff', ('6a4aa8', 'a888e0', 'e8dcff', 'ffffff'), ('8a6ad0', 'c8b0ff', 'f4eaff', 'ffffff'), shards=True)

    def thunder_warden():
        st = cracked(('16181c', '24272e', '343842', '464b56', '5c6270'), ('1a6a9a', '30a8e0', '80e0ff', 'e0faff'), cell=5.0, seed=1, low_heat=False)
        copper = cloth(('3a1e0e', '6a3a18', '9a5a28', 'c88040'), seed=731, edge=0.2)
        g = G.Geo('boss/thunder_warden')
        bframe(g, sh=(8, 21), hip=(3, 11), elbow=14, knee=5, fx=9)
        g.box('head', (-3, 22, -5), (6, 6, 6), st, decal=visor('80f0ff', rows=(2,)))
        g.box('head', (-3.5, 26, -5.5), (7, 2, 3), st)  # brow
        g.box('body', (-7, 10, -4), (14, 12, 8), st, decal=emblem(('30a8e0', '80e0ff', 'e0faff'), 'diamond', glow=True))
        g.box('body', (-5, 6, -3), (10, 4, 6), st)
        for k, x in enumerate((-4, 0, 4)):
            end = g.seg('body', 'rod%d' % k, (x, 18, 3.5), (x * 0.08, 1, 0.5), 6 + (2 if k == 1 else 0), 1, copper)
            g.box('body', (end[0] - 1, end[1], end[2] - 1), (2, 2, 2), glowing(('30a8e0', '80e0ff', 'e0faff', 'ffffff')))
        for side, sx in sides():
            g.box(side + 'Arm', (ax(sx, -13, 6), 17, -3.5), (6, 6, 7), st)
            g.box(side + 'Arm', (ax(sx, -11, 4), 13, -2), (4, 5, 4), st)
            g.box(side + 'Forearm', (ax(sx, -11.5, 5), 7, -2.5), (5, 7, 5), st)
            g.box(side + 'Forearm', (ax(sx, -12, 6), 2, -3), (6, 5, 6), st)
            lx = ax(sx, -5, 4)
            g.box(side + 'Leg', (lx, 5, -2), (4, 6, 4), st)
            g.box(side + 'Shin', (ax(sx, -5.5, 5), 0, -2.5), (5, 5, 5), st)
        return g

    def gale_sovereign():
        robe = cloth(('5a7a7a', '7a9c9c', 'a0c0c0', 'c8e0e0', 'eaf8f8'), seed=741, hem=('2a6a6a', '3a9090', '60c0b8'), hem_rows=2,
                     pattern=chain_of(band(('2a6a6a', '3a9090', '60c0b8'), 2), runes(('60ffe0', 'c0fff4', 'ffffff'), 0.05, 3)))
        fth = feathers(('a8b8b8', 'ccdada', 'eaf4f4', 'ffffff'), ('2a6a6a', '3a9090'), seed=1)
        wind = cloth(('6ac8c0', '9ae0d8', 'd0f8f4'), seed=742, rough=0.05)
        g = G.Geo('boss/gale_sovereign')
        bframe(g)
        g.box('head', (-4, 24, -4), (8, 8, 8), cloth(('c8d0d0', 'e0e8e8', 'f8ffff'), seed=743, base=0.6), decal=MASK)
        g.box('head', (-4, 24, -4), (8, 8, 8), hood_shell(robe, 1), inflate=0.45)
        for k in range(5):
            a = (k - 2) * 0.45
            g.seg('head', 'plume%d' % k, (math.sin(a) * 3, 31, 1 + abs(k - 2) * 0.5), (math.sin(a) * 0.6, 1, 0.5), 6 - abs(k - 2), 1, fth)
        g.box('body', (-4, 12, -2), (8, 12, 4), robe)
        g.box('body', (-5, 20, -3), (10, 4, 6), fth)
        for k, x in enumerate((-3.5, 2.5)):
            g.bone('ribbon%d' % k, (x, 22, 2.4), 'body', (18, 0, (k * 2 - 1) * 8))
            g.box('ribbon%d' % k, (x - 1, 4, 2.4), (2, 18, 0), wind)
        for side, sx in sides():
            x = ax(sx, -8, 4)
            for k in range(3):
                g.seg(side + 'Arm', side + 'Quill%d' % k, (sx * (6.5 + k), 24, -1 + k), (sx * 0.9, 0.6, 0.3), 5 - k, 1, fth)
            g.box(side + 'Arm', (x, 17, -2), (4, 7, 4), robe)
            g.box(side + 'Forearm', (x, 12, -2), (4, 5, 4), robe)
            g.box(side + 'Forearm', (x, 12, -2), (4, 2, 4), glowing(('2a9a90', '60e0d0', 'c0fff4', 'ffffff')), inflate=0.3)
            g.box(side + 'Forearm', (x + 0.5, 10, -1.5), (3, 2, 3), cloth(('c8d0d0', 'e0e8e8'), seed=744))
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), robe)
            g.box(side + 'Leg', (lx, 0, -2), (4, 12, 4), robe, inflate=0.5)
            g.box(side + 'Shin', (lx, 0, -2), (4, 6, 4), robe)
        return g

    def undying_king():
        robe = cloth(('3a0606', '580c0c', '781616', '962420'), seed=751, hem=GOLD, hem_rows=1, pattern=band(GOLD, 2))
        zsk = 'zskin'
        g = G.Geo('boss/undying_king')
        bframe(g, sh=(6, 22), hip=(2, 12), elbow=16)
        g.box('head', (-4, 24, -4), (8, 8, 8), zsk, decal=zface('ff3020'))
        g.box('head', (-4, 30, -4), (8, 2, 8), shell(gold, lambda t: t.face == 'top'), inflate=0.45)
        for k in range(5):
            a = (k - 2) * 0.6
            g.seg('head', 'crown%d' % k, (math.sin(a) * 4.3, 32, -math.cos(a) * 4.3), (0, 1, 0), 3 if k % 2 == 0 else 2, 1, gold)
        g.box('head', (-0.5, 31, -4.8), (1, 1, 0), gem(('8a0a0a', 'd02020', 'ff6a6a')))
        g.box('body', (-4, 12, -2), (8, 12, 4), robe)
        g.box('body', (-4, 14, -2), (8, 9, 4), gold, inflate=0.4, decal=emblem(('6a0a0a', 'b01a1a', 'ff4a4a'), 'skull', glow=True))
        g.box('body', (-6, 20, -3.5), (12, 4, 7), ERMINE)
        g.box('body', (-5, 1, 2.6), (10, 21, 0), robe)  # royal mantle
        for side, sx in sides():
            x = ax(sx, -9, 4)
            g.box(side + 'Arm', (ax(sx, -10, 6), 20, -3), (6, 4, 6), gold)
            g.box(side + 'Arm', (x, 16, -2), (4, 6, 4), robe)
            g.box(side + 'Forearm', (x, 11, -2), (4, 5, 4), robe)
            g.box(side + 'Forearm', (x, 9, -2), (4, 2, 4), zsk)
            lx = ax(sx, -4, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), robe)
            g.box(side + 'Leg', (lx, 2, -2), (4, 10, 4), robe, inflate=0.4)
            g.box(side + 'Shin', (lx, 0, -2), (4, 6, 4), robe)
            g.box(side + 'Shin', (lx, 0, -3), (4, 2, 5), gold)
        g.bone('weapon', (-7, 9.5, 0), 'rightForearm', (-50, 0, 0))
        g.box('weapon', (-7.5, 9, -3), (1, 1, 6), dleather)
        g.box('weapon', (-10, 8, -4), (6, 3, 1), gold)
        g.box('weapon', (-7.5, 7.5, -22), (1, 4, 18), cloth(('2a2c34', '4a4e5a', '7a808e', 'b0b6c4'), seed=752, edge=0.3))
        g.box('weapon', (-7.5, 9, -21.8), (1, 1, 17), glowing(('8a0a0a', 'd02020', 'ff6a6a', 'ffd0d0')), inflate=0.1)
        g.box('weapon', (-8, 8.5, 3), (2, 2, 2), gold)
        return g

    def fallen_seraph():
        armor = cloth(('3a2a0e', '6a4e18', '9a7426', 'c89c3a', 'e8c46a'), seed=761, edge=0.25,
                      pattern=lambda t, v: ((lambda c: (c, c))(pick(ramp('ffe8a0', 'fffbe0', 'ffffff'), 0.7, t))
                                            if t.cube.size[0] >= 6 and abs(math.sin(t.x * 0.9 + t.y * 1.7 - t.z * 0.5)) > 0.996 and t.face in ('front', 'back') else None))
        cloth_w = cloth(('9a948a', 'bcb6aa', 'dcd6ca', 'f4f0e6'), seed=762, hem=GOLD, blood=0.06)
        wing = feathers(('7a7670', 'a8a49c', 'd0ccc4', 'f2eee6'), ('1a1816', '2e2a26'), seed=2)
        halo = glowing(('c89c3a', 'ffe060', 'fff8c0', 'ffffff'))
        g = G.Geo('boss/fallen_seraph')
        bframe(g)
        g.box('head', (-4, 24, -4), (8, 8, 8), armor, decal=visor('fff4c0', rows=(3,), slit_cols=(1, 2, 5, 6)))
        g.box('head', (-0.5, 32, -4.5), (1, 2, 8), armor)
        g.box('head', (-3, 35, -3), (6, 1, 1), halo)
        g.box('head', (-3, 35, 2), (6, 1, 1), halo)
        g.box('head', (-3, 35, -2), (1, 1, 4), halo)
        g.box('head', (2, 35, -2), (1, 1, 4), halo)
        g.box('body', (-4, 12, -2), (8, 12, 4), armor, inflate=0.3, decal=emblem(('ffe060', 'fff8c0', 'ffffff'), 'sun', glow=True))
        g.box('body', (-4, 2, -2.6), (8, 10, 0), cloth_w)
        g.box('body', (-4, 2, 2.6), (8, 10, 0), cloth_w)
        # wings: the old pivots and rest angles (the clips turn wingL/wingR)
        g.bone('wingL', (2, 22.5, 2), 'body', (-8.6, -31.5, -14.3))
        g.box('wingL', (2, 7.5, 2), (1, 19, 13), wing)
        g.box('wingL', (2.6, 15, 4), (1, 13, 9), wing)
        g.bone('wingR', (-2, 22.5, 2), 'body', (-8.6, 31.5, 14.3))
        g.box('wingR', (-3, 7.5, 2), (1, 19, 13), wing)
        g.box('wingR', (-3.6, 15, 4), (1, 13, 9), wing)
        for side, sx in sides():
            x = ax(sx, -8, 4)
            g.box(side + 'Arm', (ax(sx, -8.5, 5), 20, -2.5), (5, 4, 5), armor)
            g.box(side + 'Arm', (x, 17, -2), (4, 7, 4), cloth_w)
            g.box(side + 'Forearm', (x, 11, -2), (4, 6, 4), armor, inflate=0.2)
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), cloth_w)
            g.box(side + 'Shin', (lx, 0, -2), (4, 6, 4), armor, inflate=0.2)
            g.box(side + 'Shin', (lx, 0, -3), (4, 2, 5), armor)
        g.bone('weapon', (-6, 10, 0), 'rightForearm', (-50, 0, 0))
        g.box('weapon', (-6.5, 9.5, -3), (1, 1, 6), dleather)
        g.box('weapon', (-9, 8.5, -4), (6, 2, 1), armor)
        g.box('weapon', (-6.5, 8, -22), (1, 3, 18), halo)
        return g

    def void_stalker():
        void = specks(('050208', '0c0614', '160c22', '221434', '301c48'), ('8a30d0', 'd070ff', 'ffffff'), 0.035, 3, rough=0.2, edge=0.1)
        claw = cloth(('1a0a2a', '3a1a5a', '6a3aa0'), seed=771, edge=0.3)
        g = G.Geo('boss/void_stalker')
        bframe(g, sh=(5, 23), hip=(2, 12), elbow=15, knee=6)
        g.box('head', (-3, 24, -7), (6, 6, 9), void, decal=VOID_EYES)
        for side, sx in sides():
            g.seg('head', side + 'Horn', (sx * 2.5, 29, 0), (sx * 0.3, 0.4, 1), 6, 1, claw)
        g.box('body', (-4, 12, -2), (8, 12, 4), void)
        g.box('body', (-3, 15, -2.4), (6, 6, 0), ribcage(void))
        for k in range(5):
            g.seg('body', 'spine%d' % k, (0, 13 + k * 2.4, 2), (0, 0.6, 1), 3 + (k % 2), 1, claw)
        for side, sx in sides():
            x = ax(sx, -7, 3)
            g.box(side + 'Arm', (x, 15, -1.5), (3, 9, 3), void)
            g.box(side + 'Forearm', (x, 6, -1.5), (3, 9, 3), void)
            for k in range(3):
                g.seg(side + 'Forearm', side + 'Claw%d' % k, (sx * 5.5 + (k - 1) * 0.9, 6, -0.5), (0, -1, -0.4), 5, 1, claw)
            lx = ax(sx, -3.5, 3)
            g.box(side + 'Leg', (lx, 6, -1.5), (3, 6, 3), void)
            g.box(side + 'Shin', (lx, 2, -1.5), (3, 4, 3), void)
            g.box(side + 'Shin', (lx, 0, -3.5), (3, 2, 4), claw)
        return g

    def crimson_matriarch():
        gown = cloth(('1a0206', '30060c', '4a0a14', '66101c', '801a26'), seed=781, hem=GOLD, pattern=band(GOLD, 2))
        black = cloth(('050405', '0e0a0e', '1a141a', '262026'), seed=782)
        g = G.Geo('boss/crimson_matriarch')
        bframe(g)
        g.box('head', (-4, 24, -4), (8, 8, 8), H.skin('pale', 783), decal=VAMP)
        g.box('head', (-4, 24, -4), (8, 8, 8), hair_shell('black', 'long', 784), inflate=0.3)
        g.box('head', (-2, 31.5, 0), (4, 3, 4), H.hairmat('black', 785))  # the knot of her hair
        g.box('head', (-4, 30, -4), (8, 1, 8), shell(gold, lambda t: t.face == 'top' or t.face == 'back'), inflate=0.4)
        g.box('head', (-0.5, 31, -4.6), (1, 1, 0), gem(('6a0a0a', 'd02020', 'ff6a6a')))
        g.bone('collar', (0, 23, 1.5), 'body', (-15, 0, 0))
        g.box('collar', (-5, 23, 1.5), (10, 8, 0), gown)
        g.box('body', (-4, 12, -2), (8, 12, 4), gown)
        g.box('body', (-4, 13, -2), (8, 6, 4), strap(black, 2.0), inflate=0.2)
        g.box('body', (-5, 0, 2.7), (10, 22, 0), black)  # cape
        for side, sx in sides():
            x = ax(sx, -8, 4)
            g.seg('body', side + 'Spine', (sx * 4.5, 23, 1), (sx * 0.7, 1, 0.3), 4, 1, gown)
            g.box(side + 'Arm', (x, 17, -2), (4, 7, 4), black)
            g.box(side + 'Forearm', (x, 11, -2), (4, 6, 4), gown)
            g.box(side + 'Forearm', (x + 0.5, 9, -1.5), (3, 2, 3), H.skin('pale', 786))
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), gown)
            g.box(side + 'Leg', (lx, 0, -2), (4, 12, 4), gown, inflate=0.6)
            g.box(side + 'Shin', (lx, 0, -2), (4, 6, 4), gown)
        return g

    def zombie_warlord():
        plate = cloth(STEELC, base=0.48, rough=0.1, seed=791, edge=0.25, blood=0.1)
        cape = cloth(('3a0606', '580c0c', '781616'), seed=792, hem=('1a0404', '2a0606'), blood=0.1)
        g = G.Geo('boss/zombie_warlord')
        bframe(g)
        g.box('head', (-4, 24, -4), (8, 8, 8), 'zskin', decal=zface('ffb020'))
        g.box('head', (-4, 24, -4), (8, 8, 8), shell(plate, lambda t: t.face == 'front' and t.j >= 3 and 1 <= t.i <= 6 or t.face in ('left', 'right') and t.lz < 0.4 and t.j >= 5), inflate=0.5)
        for side, sx in sides():
            end = g.seg('head', side + 'Horn', (sx * 4, 30, -1), (sx * 1, 0.3, 0), 4, 2, 'horn')
            g.seg('head', side + 'HornTip', end, (sx * 0.3, 1, -0.2), 3, 1, 'horn')
        g.box('body', (-4, 12, -2), (8, 12, 4), 'chain')
        g.box('body', (-4, 15, -2), (8, 9, 4), plate, inflate=0.5)
        g.box('body', (-4, 11, -2), (8, 2, 4), leather, inflate=0.6, decal='buckle')
        for k, x in enumerate((-3.5, 2.5)):
            g.box('body', (x, 9.5, -3.1), (1, 1, 1), 'skull')
        g.bone('cape', (0, 23, 2.4), 'body', (8, 0, 0))
        g.box('cape', (-4.5, 3, 2.4), (9, 20, 0), cape)
        for side, sx in sides():
            x = ax(sx, -8, 4)
            g.box(side + 'Arm', (ax(sx, -9, 6), 20, -3), (6, 4, 6), plate)
            g.seg(side + 'Arm', side + 'Spike', (sx * 7.5, 24, 0), (sx * 0.5, 1, 0), 3, 1, 'iron')
            g.box(side + 'Arm', (x, 17, -2), (4, 7, 4), 'chain')
            g.box(side + 'Forearm', (x, 11, -2), (4, 6, 4), plate, inflate=0.3)
            g.box(side + 'Forearm', (x, 9, -2), (4, 2, 4), 'zskin')
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), 'chain')
            g.box(side + 'Leg', (lx, 7, -2.6), (4, 5, 1), plate)
            g.box(side + 'Shin', (lx, 0, -2), (4, 6, 4), plate, inflate=0.3)
        return g

    for f in (bone_colossus, plague_mother, frost_lich, mirror_lich, thunder_warden, gale_sovereign, undying_king,
              fallen_seraph, void_stalker, crimson_matriarch, zombie_warlord):
        G.MODELS[f().id] = f
