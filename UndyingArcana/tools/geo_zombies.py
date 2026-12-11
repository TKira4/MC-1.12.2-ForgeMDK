"""The eight other zombies for geo_gen.py: runner, crawler, brute, screamer, spitter, bloater, armored, necromancer.

Same frame as the walker (neck 24, shoulders +-5 at 22, hips +-1.9 at 12) unless a body needs wider shoulders, so
the old pose code and the 0.17 clips fit; the crawler keeps the hip at 12 because its model is tipped forward about
that point when drawn.
"""
import math


def register(G):
    hexc, ramp, pick, shade, h3, vnoise, lerp = G.hexc, G.ramp, G.pick, G.shade, G.h3, G.vnoise, G.lerp
    ROT, BLOOD = G.ROT, G.BLOOD

    # ------------------------------------------------------------------------------------------ materials
    HOOD = ramp('17181c', '23252b', '31343c', '42464f', '575c66')

    def m_hoodie(t):
        v = shade(t, 0.48, 0.14, 0.06, 0.5, 201)
        if t.face in ('front', 'back') and t.cube.tag == 'torso' and t.fw >= 6 and t.j == 3 and 1 <= t.i <= t.fw - 2:
            v -= 0.25  # pocket seam
        if vnoise(t.x * 0.4, t.y * 0.4, t.z * 0.4, 203) > 0.8:
            return pick(BLOOD, v, t),
        return pick(HOOD, v, t),

    def m_track(t):
        v = shade(t, 0.42, 0.12, 0.05, 0.5, 211)
        if t.face in ('left', 'right') and t.i == t.fw // 2:
            return pick(ramp('9a9a9a', 'c8c8c8', 'e8e8e8'), v + 0.1, t),  # white side stripe
        if vnoise(t.x * 0.7, t.y * 0.7, t.z * 0.7, 213) > 0.82:
            return G.m_zskin(t)
        return pick(ramp('101318', '1a1f27', '262d38', '343d4b'), v, t),

    def m_sneaker(t):
        v = shade(t, 0.55, 0.1, 0.05, 0.6, 221)
        if t.j == t.fh - 1 and t.face != 'top':
            return pick(ramp('5a5a5a', '8a8a8a'), v, t),  # sole
        if t.face == 'front' and t.i in (1, 2):
            return pick(ramp('6b1414', '8f2020'), v, t),  # red flash
        return pick(ramp('7d7a74', 'a8a59e', 'cfccc4', 'e6e3dc'), v - 0.1 * (vnoise(t.x, t.y, t.z, 223) > 0.6), t),

    PALE = ramp('5c5e5a', '7c7f79', '9a9d96', 'b5b8b0', 'ccd0c6', 'e0e3da')

    def m_pale(t):
        v = shade(t, 0.55, 0.18, 0.07, 0.45, 231)
        if t.cube.tag == 'ribs' and t.face == 'front' and 14 < t.y < 21 and 1 <= t.i <= t.fw - 2:
            if int(t.y) % 2 == 0:
                return pick(ramp('8c8270', 'c2b89e', 'e6dcc0'), v + 0.1, t),
            return pick(ramp('2a0d0d', '4a1414', '6e1d18'), 0.5, t),
        if vnoise(t.x * 0.5, t.y * 0.5, t.z * 0.5, 233) > 0.76 or h3(int(t.x * 2), int(t.y * 2), int(t.z * 2), 235) > 0.95:
            return pick(BLOOD, v, t),
        if vnoise(t.x * 0.9, t.y * 0.9, t.z * 0.9, 237) > 0.74:
            return pick(ramp('4a4d5a', '626678', '7c8090'), v, t),  # veins and bruises
        return pick(PALE, v, t),

    def m_gore(t):
        v = shade(t, 0.5, 0.25, 0.1, 0.8, 241)
        if h3(int(t.x * 3), int(t.y * 3), int(t.z * 3), 243) > 0.85:
            return pick(ramp('b39a80', 'd8c4a8'), v, t),  # a sliver of bone
        return pick(ramp('2e0606', '4e0c0c', '701612', '922a1e', 'b04a36'), v, t),

    def m_apron(t):
        v = shade(t, 0.5, 0.16, 0.06, 0.5, 251)
        b = vnoise(t.x * 0.35, t.y * 0.35, t.z * 0.35, 253) + (12 - t.y) * 0.02
        if b > 0.62:
            return pick(BLOOD, v, t),
        if t.face in ('front', 'back') and t.j >= t.fh - 1 and h3(t.i, t.j, 5, 255) > 0.5:
            return None,
        return pick(ramp('2a1c12', '3e2a1a', '5a3e26', '765434', '8e6a44'), v, t),

    def m_chain(t):
        """Mail: rows of rings, light and dark every other pixel."""
        v = shade(t, 0.45, 0.08, 0.04, 0.6, 261)
        ring = (t.i + (t.j % 2)) % 2 == 0
        if h3(int(t.x * 2), int(t.y * 2), int(t.z * 2), 263) > 0.88:
            return pick(ramp('3a2010', '5a3018', '7a4a26'), v, t),  # rust
        return pick(ramp('16181e', '2c3038', '474c57', '6a707c', '969ca8'), v + (0.18 if ring else -0.12), t),

    STEEL = ramp('0e1118', '1a1f2a', '283041', '38435a', '4f5d78', '7384a3', 'a8b6cf')

    def m_plate(t):
        v = shade(t, 0.42, 0.08, 0.04, 0.6, 271)
        if t.edge and t.face != 'bottom':
            v += 0.3  # bevelled rim
        if t.face in ('front', 'back', 'left', 'right') and t.fh >= 4 and (t.j == 1 or t.j == t.fh - 2) and t.i % 3 == 1:
            return hexc('c8cfdb'),  # rivets
        if abs(math.sin(t.x * 1.7 + t.y * 2.3 + t.z)) > 0.992:
            v += 0.4  # scratches
        if vnoise(t.x * 0.6, t.y * 0.6, t.z * 0.6, 273) > 0.8:
            return pick(BLOOD, v, t),
        return pick(STEEL, v, t),

    def m_shield(t):
        if t.face == 'bottom' or t.face == 'top':
            # the face: a steel rim around oak boards, a red skull-and-bar sigil
            fw, fh, i, j = t.fw, t.fh, t.i, t.j
            if i == 0 or j == 0 or i == fw - 1 or j == fh - 1:
                return m_plate(t)
            cx, cy = (fw - 1) / 2.0, (fh - 1) / 2.0
            if t.face == 'bottom' and abs(i - cx) <= 1.5 and abs(j - cy) <= 2.5:
                return pick(ramp('5c1010', '8a1a16', 'b02a20'), 0.6 + (0.2 if j < cy else 0), t),
            if t.face == 'bottom' and abs(j - cy) <= 0.5:
                return pick(ramp('5c1010', '8a1a16'), 0.5, t),
            v = shade(t, 0.45, 0.1, 0.05, 0.7, 281) + (0.12 if (i // 3) % 2 else 0)
            return pick(ramp('2a1c10', '3e2a18', '563c22', '6e4e2e'), v, t),
        return m_plate(t)

    def m_robe(t):
        v = shade(t, 0.45, 0.14, 0.05, 0.5, 291)
        trim = (t.face in ('front', 'back', 'left', 'right') and t.j >= t.fh - 1) or \
               (t.cube.tag in ('mantle', 'sleeve') and t.edge and t.face != 'top')
        if t.cube.tag == 'torso' and t.face == 'front' and t.i in (t.fw // 2 - 1, t.fw // 2):
            trim = True  # the robe's opening
        if trim:
            return pick(ramp('5a3d0e', '8a641c', 'b8902e', 'e0bc52'), v + 0.1, t),
        if t.face in ('front', 'back') and t.cube.tag == 'skirt' and t.j >= t.fh - 2 and h3(t.i, t.j, 3, 293) > 0.6:
            return None,  # frayed hem
        return pick(ramp('120a18', '1d1028', '2b1a3a', '3c2650', '533668'), v, t),

    def m_gold(t):
        return pick(ramp('4a3008', '7a5414', 'b08626', 'dcb648', 'f6e08a'), shade(t, 0.6, 0.1, 0.06, 0.8, 301) + (0.2 if t.edge else 0), t),

    SKULL = ramp('6e6655', '9a907a', 'c2b89e', 'ddd4bb', 'f0e8d2')

    def m_skull(t):
        return pick(SKULL, shade(t, 0.6, 0.12, 0.06, 0.6, 311), t),

    def m_crystal(t):
        v = 0.45 + 0.45 * t.ly + (0.25 if t.edge else 0) + (h3(t.i, t.j, 7, 313) - 0.5) * 0.3
        c = pick(ramp('3a0a5a', '6a1a9a', '9a3ad0', 'c879f0', 'f0d0ff'), v, t)
        return c, c

    def m_staff(t):
        v = shade(t, 0.4, 0.08, 0.05, 0.9, 321)
        if int(t.z) % 5 == 0:
            return pick(ramp('2a1d08', '6a4c14', 'a07a24'), v + 0.2, t),  # bands
        return pick(ramp('120c0a', '1f1612', '30221a', '423024'), v, t),

    def m_dress(t):
        v = shade(t, 0.55, 0.14, 0.06, 0.5, 331)
        v -= max(0.0, 0.5 - t.ly) * 0.25
        if vnoise(t.x * 0.45, t.y * 0.45, t.z * 0.45, 333) > 0.78:
            return pick(BLOOD, v, t),
        if vnoise(t.x * 0.6, t.y * 0.6, t.z * 0.6, 335) > 0.8 and t.face != 'top':
            return m_pale(t)  # torn through
        return pick(ramp('3a3e48', '535866', '6c7282', '8a90a0', 'a8aebc'), v, t),

    def m_longhair(t):
        v = shade(t, 0.4, 0.1, 0.2, 1.0, 341)
        if t.face in ('front', 'back', 'left', 'right') and t.j >= t.fh - 3 and h3(t.i, 0, int(t.x + t.z), 343) * 3 < t.j - (t.fh - 4):
            return None,  # uneven ends
        stripe = (t.i % 2 == 0) if t.face in ('front', 'back') else (t.i % 2 == 1)
        return pick(ramp('0a0908', '161311', '231e1a', '322a24'), v + (0.1 if stripe else -0.05), t),

    ACID = ramp('3a5a06', '5e8a0c', '86b814', 'b6e22c', 'e6ff7a')

    def m_spitskin(t):
        r = G.m_zskin(t)
        if h3(int(t.x * 1.5), int(t.y * 1.5), int(t.z * 1.5), 351) > 0.9 and t.face != 'bottom':
            c = pick(ACID, 0.6 + (0.3 if t.edge else 0.15), t)
            return c, lerp(c, (0, 0, 0), 0.4)  # pustules
        return r

    def m_sac(t):
        v = 0.4 + 0.35 * vnoise(t.x * 0.6, t.y * 0.6, t.z * 0.6, 361) + (0.15 if t.face == 'top' else 0)
        if t.edge:
            v -= 0.25
        if (t.i + t.j) % 5 == 0:
            v -= 0.2  # veins across the sac
        c = pick(ACID, v, t)
        return c, lerp(c, (0, 0, 0), 0.25)

    def m_acid(t):
        c = pick(ACID, 0.7 + 0.25 * t.ly, t)
        return c, c

    BLOAT = ramp('4e5a3a', '66764a', '7e9058', '98a86c', 'b2bf86', 'c8d29e')

    def m_bloat(t):
        v = shade(t, 0.55, 0.16, 0.06, 0.35, 371)
        if t.cube.tag == 'belly' and t.face == 'front' and t.i == t.fw // 2 and 1 <= t.j <= t.fh - 2:
            return (hexc('2a1810') if t.j % 2 else hexc('c9b98c')),  # stitched seam
        if abs(math.sin(t.x * 0.9 + vnoise(t.x * 0.3, t.y * 0.3, t.z * 0.3, 373) * 5) * math.cos(t.y * 0.7)) > 0.94:
            return pick(ramp('3e2a46', '5a3a62', '764e7e'), v, t),  # purple veins
        if h3(int(t.x * 1.3), int(t.y * 1.3), int(t.z * 1.3), 375) > 0.965 and t.face != 'bottom':
            return pick(ramp('6a6a14', '8a8a1a', 'a8a830'), 0.6, t),  # pus
        return pick(BLOAT, v, t),

    def m_boil(t):
        c = pick(ramp('8a8a1a', 'b8b82a', 'e2e25a', 'fafaa8'), 0.5 + (0.4 if not t.edge else 0) + t.ly * 0.1, t)
        return c, lerp(c, (0, 0, 0), 0.3)

    def m_scalp(t):
        """Bald, scarred: zombie skin with stitched cuts."""
        if t.face == 'top' and (t.i == t.fw // 2 or t.j == t.fh // 3) and (t.i + t.j) % 2 == 0:
            return hexc('2a1410'),
        return G.m_zskin(t)

    G.MATERIALS.update({
        'hoodie': m_hoodie, 'track': m_track, 'sneaker': m_sneaker, 'pale': m_pale, 'gore': m_gore, 'apron': m_apron,
        'chain': m_chain, 'plate': m_plate, 'shield': m_shield, 'robe': m_robe, 'gold': m_gold, 'skull': m_skull,
        'crystal': m_crystal, 'staff': m_staff, 'dress': m_dress, 'longhair': m_longhair, 'spitskin': m_spitskin,
        'sac': m_sac, 'acid': m_acid, 'bloat': m_bloat, 'boil': m_boil, 'scalp': m_scalp,
    })

    # ------------------------------------------------------------------------------------------ faces
    def eyes(t, row, cols, col, glow=False):
        if t.j == row and t.i in cols:
            c = hexc(col)
            return (c, c) if glow else (c,)
        return None

    def d_runner(t):  # 8 x 8, snarling, red eyes
        i, j = t.i, t.j
        if j == 2 and i in (1, 2, 5, 6):
            return pick(ROT, 0.15, t),
        r = eyes(t, 3, (2, 5), 'ff4a3a', True)
        if r:
            return r
        if j == 3 and i in (1, 6):
            return hexc('1a0d0a'),
        if j == 5 and 1 <= i <= 6:
            return hexc('2a0c0a'),
        if j == 6 and 1 <= i <= 6:
            return hexc('d8ccaa') if i % 2 else hexc('3a0e0c'),
        return None

    def d_crawler(t):  # 8 x 7: huge sunken eyes
        i, j = t.i, t.j
        if j in (2, 3) and i in (1, 2, 5, 6):
            if j == 3 and i in (2, 5):
                return hexc('f2e06a'), hexc('a08a20')
            return hexc('0e0a0a'),
        if j == 5 and i in (3, 4):
            return hexc('1a1010'),
        return None

    def d_teeth(t):
        if t.j == 0 and 0 < t.i < t.fw - 1:
            return hexc('d8ccaa') if t.i % 2 == 0 else hexc('2a0808'),
        if t.j == 1 and 0 < t.i < t.fw - 1:
            return hexc('3a0c0a'),
        return None

    def d_brute(t):  # 7 x 7: small angry eyes under a heavy brow, a scar
        i, j = t.i, t.j
        if j == 2 and 0 <= i <= 6:
            return pick(ROT, 0.1, t),
        r = eyes(t, 3, (1, 5), 'f0d040', True)
        if r:
            return r
        if j == 3 and i in (2, 4):
            return hexc('1a120c'),
        if i == 4 and 1 <= j <= 5 and j != 3:
            return hexc('5a1c18'),  # scar
        if j == 6 and 1 <= i <= 5:
            return hexc('d8ccaa') if i in (1, 5) else hexc('2a0c0a'),  # tusks of an underbite
        return None

    def d_screamer(t):  # 7 x 8: hollow black eyes running black
        i, j = t.i, t.j
        if j in (2, 3) and i in (1, 2, 4, 5):
            return hexc('050505'),
        if j in (4, 5) and i in (1, 5) and h3(i, j, 1) > 0.3:
            return hexc('151515'),
        if j >= 6 and 2 <= i <= 4:
            return hexc('0a0404'),
        return None

    def d_scream_jaw(t):
        if t.j == 0 and 0 < t.i < t.fw - 1:
            return hexc('cfc5a8') if t.i % 2 else hexc('0a0404'),
        if 0 < t.i < t.fw - 1 and t.j < t.fh - 1:
            return hexc('1a0606'),
        return None

    def d_spitter(t):  # 8 x 7: yellow eyes, acid in the mouth
        i, j = t.i, t.j
        r = eyes(t, 2, (2, 5), 'e2ff4a', True)
        if r:
            return r
        if j == 2 and i in (1, 6):
            return hexc('1a240a'),
        if j == 5 and 2 <= i <= 5:
            c = pick(ACID, 0.8, t)
            return c, c
        if j == 6 and 2 <= i <= 5:
            return hexc('d8ccaa') if i % 2 else hexc('2a3a08'),
        return None

    def d_bloater(t):  # 7 x 6: puffed eyelids, slack mouth
        i, j = t.i, t.j
        if j == 2 and i in (1, 2, 4, 5):
            return pick(BLOAT, 0.1, t),
        if j == 3 and i in (2, 4):
            return hexc('e8e0a0'),
        if j == 4 and 2 <= i <= 4:
            return hexc('2a1a10'),
        if j == 5 and i == 3:
            c = hexc('c2c22a')
            return c, lerp(c, (0, 0, 0), 0.5)  # drool
        return None

    def d_helmet(t):  # visor slit with red eyes on the helmet front (8 x 8)
        i, j = t.i, t.j
        if j == 3 and 1 <= i <= 6:
            if i in (2, 5):
                c = hexc('ff3a2a')
                return c, c
            return hexc('050608'),
        if j in (5, 6) and i in (2, 3, 4, 5) and (i + j) % 2 == 0:
            return hexc('0c0e14'),  # breathing holes
        if i in (3, 4) and j <= 2:
            return pick(STEEL, 0.85, t),  # nasal ridge
        return None

    def d_necro(t):  # skull, 7 x 7: violet fire in the sockets
        i, j = t.i, t.j
        if j in (2, 3) and i in (1, 2, 4, 5):
            if j == 3 and i in (2, 4) or j == 2 and i in (1, 5):
                c = hexc('c060ff')
                return c, c
            return hexc('0a0410'),
        if j == 4 and i == 3:
            return hexc('1a1410'),
        if j == 5 and 1 <= i <= 5:
            return hexc('e8e0c8') if i % 2 else hexc('1a1410'),
        return None

    G.DECALS.update({'runner_face': d_runner, 'crawler_face': d_crawler, 'teeth': d_teeth, 'zbrute_face': d_brute,
                     'screamer_face': d_screamer, 'scream_jaw': d_scream_jaw, 'spitter_face': d_spitter,
                     'bloater_face': d_bloater, 'helmet': d_helmet, 'necro_face': d_necro})

    # ------------------------------------------------------------------------------------------ models
    def frame(g, sh=(5, 22), hip=(1.9, 12), elbow=17, knee=6, jaw=None):
        g.bone('body', (0, 24, 0))
        g.bone('head', (0, 24, 0))
        if jaw:
            g.bone('jaw', jaw[0], 'head', jaw[1])
        for side, sx in (('right', -1), ('left', 1)):
            g.bone(side + 'Arm', (sx * sh[0], sh[1], 0))
            g.bone(side + 'Forearm', (sx * (sh[0] + 1), elbow, 0), side + 'Arm')
            g.bone(side + 'Leg', (sx * hip[0], hip[1], 0))
            g.bone(side + 'Shin', (sx * hip[0], knee, 0), side + 'Leg')

    def ax(sx, x_right, w):
        """Left-side x of a part placed at x_right on the right side, mirrored."""
        return x_right if sx < 0 else -x_right - w

    def runner():
        g = G.Geo('zombie/runner')
        frame(g)
        g.box('body', (-4, 12, -2), (8, 12, 4), 'hoodie', tag='torso')
        g.box('body', (-3.5, 21.5, 1.6), (7, 3, 2), 'hoodie', inflate=0.3)  # hood down on the back
        g.box('body', (-4, 10.5, -2.35), (8, 2, 0), 'rag', tag='hoodie')
        g.box('head', (-4, 24, -4), (8, 8, 8), 'zskin', decal='runner_face')
        g.box('head', (-4, 31, -4), (8, 1, 8), 'hair', inflate=0.25)
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -7.5, 3)
            g.box(side + 'Arm', (x, 17, -1.5), (3, 7, 3), 'hoodie')
            g.box(side + 'Forearm', (x, 11, -1.5), (3, 6, 3), 'zskin')
            g.box(side + 'Forearm', (x, 9, -1.5), (3, 2, 3), 'zskin')
            g.box(side + 'Forearm', (x, 15.5, -1.5), (3, 1, 3), 'hoodie', inflate=0.3)  # pushed-up cuff
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), 'track')
            g.box(side + 'Shin', (lx, 2, -2), (4, 4, 4), 'track')
            g.box(side + 'Shin', (lx, 0, -3), (4, 2, 5), 'sneaker')
        return g

    def crawler():
        g = G.Geo('zombie/crawler')
        frame(g, elbow=16, jaw=((0, 25, -1), (22, 0, 0)))
        g.box('body', (-4, 12, -2), (8, 12, 4), 'pale', tag='ribs')
        for k in range(5):
            g.box('body', (-0.5, 13 + k * 2.2, 2), (1, 1, 1), 'bone')  # spine
        g.box('body', (-2, 9, -1.5), (4, 3, 3), 'gore')  # what hangs out
        g.box('head', (-4, 25, -4.5), (8, 7, 8), 'pale', decal='crawler_face')
        g.box('jaw', (-3.5, 23, -5), (7, 2, 6), 'pale', decal='teeth')
        g.box('head', (-4, 31, -3), (8, 1, 6), 'hair', inflate=0.2)
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -8, 4)
            g.box(side + 'Arm', (x, 16, -2), (4, 8, 4), 'pale')
            g.box(side + 'Forearm', (x + 0.25, 9, -1.75), (4, 7, 4), 'pale', inflate=-0.25)
            g.box(side + 'Forearm', (x + 0.5, 7, -1.5), (3, 2, 3), 'pale')
            g.box(side + 'Forearm', (x + 0.5, 6, -2), (3, 1, 1), 'bone')  # claws
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 7, -2), (4, 5, 4), 'pale')
            g.box(side + 'Leg', (lx, 6, -2), (4, 1, 4), 'gore')  # torn off above the knee
            g.box(side + 'Shin', (lx + 1.5, 4, -0.5), (1, 2, 1), 'bone')
        return g

    def zbrute():
        g = G.Geo('zombie/brute')
        frame(g, sh=(7, 21), hip=(2.8, 12), elbow=14)
        g.box('body', (-6, 12, -3), (12, 12, 6), 'zskin')
        g.box('body', (-4, 19, 2.5), (8, 5, 2), 'zskin')  # the back of a bull
        for k in range(4):
            g.box('body', (-0.5, 14 + k * 2.4, 3), (1, 1, 1), 'bone')
        g.box('body', (-4.5, 5, -3.35), (9, 13, 0), 'apron')
        g.box('body', (-4.5, 18, -3.3), (1, 6, 0), 'apron')
        g.box('body', (3.5, 18, -3.3), (1, 6, 0), 'apron')
        g.box('body', (-6, 12, -3), (12, 1, 6), 'leather', inflate=0.3)
        g.box('head', (-3.5, 23, -5), (7, 7, 7), 'scalp', decal='zbrute_face')
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -11, 5)
            g.box(side + 'Arm', (x, 14, -2.5), (5, 8, 5), 'zskin')
            g.box(side + 'Forearm', (x - (0.25 if sx < 0 else -0.25), 7, -2.75), (5, 7, 5), 'zskin', inflate=0.25)
            g.box(side + 'Forearm', (ax(sx, -11.5, 6), 3, -3), (6, 4, 6), 'zskin')
            if sx < 0:
                g.box(side + 'Forearm', (x, 9, -2.5), (5, 1, 5), 'iron', inflate=0.4)  # shackle
                for k in range(3):
                    g.box(side + 'Forearm', (x + 2, 6.5 - k * 2, 2.6), (1, 2, 1), 'iron')  # broken chain
            lx = ax(sx, -5.3, 5)
            g.box(side + 'Leg', (lx, 6, -2.5), (5, 6, 5), 'pants', tag='thigh')
            g.box(side + 'Shin', (lx, 2, -2.5), (5, 4, 5), 'pants')
            g.box(side + 'Shin', (lx, 0, -3.5), (5, 2, 6), 'shoe')
        return g

    def screamer():
        g = G.Geo('zombie/screamer')
        frame(g, sh=(4.5, 22), hip=(1.6, 12), elbow=16, jaw=((0, 25, -1), (34, 0, 0)))
        g.box('body', (-3.5, 12, -1.5), (7, 12, 3), 'dress')
        g.box('body', (-4, 4, -2.2), (8, 8, 0), 'rag', tag='dress')
        g.box('body', (-4, 4, 2.2), (8, 8, 0), 'rag', tag='dress')
        g.box('body', (-3.5, 15, -1.6), (7, 4, 0), 'pale', tag='ribs')
        g.box('head', (-3.5, 25, -3.5), (7, 7, 7), 'pale', decal='screamer_face')
        g.box('jaw', (-3, 21, -4), (6, 4, 5), 'pale', decal='scream_jaw')
        g.box('head', (-4, 31, -4), (8, 1, 8), 'longhair')
        g.box('head', (-4, 18, 3), (8, 14, 1), 'longhair')
        g.box('head', (-4.2, 20, -1), (1, 12, 4), 'longhair')
        g.box('head', (3.2, 20, -1), (1, 12, 4), 'longhair')
        g.box('head', (-4.2, 26, -3.5), (1, 6, 3), 'longhair')  # strands in front of the ears
        g.box('head', (3.2, 26, -3.5), (1, 6, 3), 'longhair')
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -6.5, 2)
            g.box(side + 'Arm', (x, 16, -1), (2, 8, 2), 'pale')
            g.box(side + 'Arm', (ax(sx, -6.75, 3), 21, -1.5), (3, 3, 3), 'dress', inflate=0.2)
            g.box(side + 'Forearm', (x, 9, -1), (2, 7, 2), 'pale')
            g.box(side + 'Forearm', (x, 7, -1.5), (2, 2, 2), 'pale')
            lx = ax(sx, -3, 3)
            g.box(side + 'Leg', (lx, 6, -1.5), (3, 6, 3), 'pale')
            g.box(side + 'Shin', (lx, 1, -1.5), (3, 5, 3), 'pale')
            g.box(side + 'Shin', (lx, 0, -2.5), (3, 1, 4), 'pale')
        return g

    def spitter():
        g = G.Geo('zombie/spitter')
        frame(g)
        g.box('body', (-4, 12, -2), (8, 12, 4), 'spitskin')
        g.box('body', (-3, 19, 2), (6, 4, 2), 'sac')  # acid glands on the back
        g.box('body', (-4, 12, -2), (8, 4, 4), 'pants', inflate=0.3)
        g.box('head', (-4, 25, -4), (8, 7, 8), 'spitskin', decal='spitter_face')
        g.box('head', (-2, 22, -4.5), (4, 3, 3), 'sac')  # the throat sac
        g.box('head', (-0.5, 19, -5), (1, 2, 1), 'acid')
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -8, 4)
            g.box(side + 'Arm', (x, 17, -2), (4, 7, 4), 'spitskin')
            g.box(side + 'Forearm', (x + 0.25, 11, -1.75), (4, 6, 4), 'spitskin', inflate=-0.25)
            g.box(side + 'Forearm', (x + 0.5, 9, -1.5), (3, 2, 3), 'zskin')
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), 'pants', tag='thigh')
            g.box(side + 'Shin', (lx, 1, -2), (4, 5, 4), 'pants')
            g.box(side + 'Shin', (lx, 0, -3), (4, 1, 5), 'shoe')
        return g

    def bloater():
        g = G.Geo('zombie/bloater')
        frame(g, sh=(6, 21), hip=(2.2, 12), elbow=15)
        g.box('body', (-4, 15, -2), (8, 9, 4), 'bloat')
        g.box('body', (-6, 7, -6.5), (12, 11, 9), 'bloat', tag='belly')
        for k, (x, y, z) in enumerate(((-5, 12, -7), (3, 9.5, -7), (-1.5, 15, -7), (4.5, 14, -5), (-6.5, 9, -3))):
            g.box('body', (x, y, z), (2, 2, 1) if k < 3 else (1, 2, 2), 'boil')
        g.box('head', (-3.5, 24, -3.5), (7, 6, 7), 'bloat', decal='bloater_face')
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -9, 4)
            g.box(side + 'Arm', (x, 15, -2), (4, 7, 4), 'bloat', inflate=0.3)
            g.box(side + 'Forearm', (x, 10, -2), (4, 5, 4), 'bloat')
            g.box(side + 'Forearm', (x + 0.5, 8, -1.5), (3, 2, 3), 'bloat')
            lx = ax(sx, -4.2, 4)
            g.box(side + 'Leg', (lx, 7, -2), (4, 5, 4), 'pants', inflate=0.3, tag='thigh')
            g.box(side + 'Shin', (lx, 1, -2), (4, 6, 4), 'bloat')
            g.box(side + 'Shin', (lx, 0, -3), (4, 1, 5), 'bloat')
        return g

    def armored():
        g = G.Geo('zombie/armored')
        frame(g)
        g.bone('shield', (6, 10, 0), 'leftForearm')
        g.box('body', (-4, 12, -2), (8, 12, 4), 'chain')
        g.box('body', (-4, 17, -2), (8, 7, 4), 'plate', inflate=0.5)
        g.box('body', (-4, 10, -2), (8, 3, 4), 'plate', inflate=0.45)
        g.box('head', (-4, 24, -4), (8, 8, 8), 'plate', inflate=0.5, decal='helmet')
        g.box('head', (-0.5, 32, -4), (1, 2, 8), 'plate')
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -8, 4)
            g.box(side + 'Arm', (ax(sx, -9, 5), 20, -3), (5, 4, 6), 'plate')
            g.box(side + 'Arm', (x, 17, -2), (4, 7, 4), 'chain')
            g.box(side + 'Forearm', (x, 11, -2), (4, 6, 4), 'plate', inflate=0.3)
            g.box(side + 'Forearm', (x, 9, -2), (4, 2, 4), 'plate', inflate=0.2)
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 6, -2), (4, 6, 4), 'chain')
            g.box(side + 'Leg', (lx, 8, -2.4), (4, 4, 1), 'plate')
            g.box(side + 'Shin', (lx, 1, -2), (4, 5, 4), 'plate', inflate=0.3)
            g.box(side + 'Shin', (lx, 0, -3), (4, 1, 5), 'plate', inflate=0.1)
        # a tower shield held out from the left fist, square to the forearm
        g.box('shield', (0.5, 8.5, -7), (11, 1, 14), 'shield')
        return g

    def necromancer():
        g = G.Geo('zombie/necromancer')
        frame(g)
        g.bone('staff', (-6, 10, 0), 'rightForearm')
        g.box('body', (-4, 12, -2), (8, 12, 4), 'robe', tag='torso')
        g.box('body', (-5, 20, -3), (10, 4, 6), 'robe', inflate=0.2, tag='mantle')
        g.box('body', (-4.5, 12, -2.5), (9, 1, 5), 'gold')
        g.box('head', (-3.5, 24, -3.5), (7, 7, 7), 'skull', decal='necro_face')
        g.box('head', (-4.5, 31, -4.5), (9, 2, 9), 'robe')
        g.box('head', (-4.5, 23, 2.5), (9, 8, 2), 'robe')
        g.box('head', (-4.5, 23, -4.5), (1, 8, 7), 'robe')
        g.box('head', (3.5, 23, -4.5), (1, 8, 7), 'robe')
        g.box('head', (-4.5, 30, -5), (9, 1, 1), 'robe')
        for side, sx in (('right', -1), ('left', 1)):
            x = ax(sx, -8, 4)
            g.box(side + 'Arm', (x, 16, -2), (4, 8, 4), 'robe', inflate=0.3)
            g.box(side + 'Forearm', (ax(sx, -8.5, 5), 11, -2.5), (5, 6, 5), 'robe', tag='sleeve')
            g.box(side + 'Forearm', (x + 0.5, 9, -1.5), (3, 2, 3), 'skull')
            lx = ax(sx, -3.9, 4)
            g.box(side + 'Leg', (lx, 3, -2), (4, 9, 4), 'robe', inflate=0.35, tag='skirt')
            g.box(side + 'Shin', (lx, 0, -2.5), (4, 3, 5), 'shoe')
        g.box('staff', (-6.5, 9.5, -16), (1, 1, 26), 'staff')
        g.box('staff', (-8, 8, -17), (4, 4, 1), 'gold')
        g.box('staff', (-7.5, 8.5, -20), (3, 3, 3), 'crystal')
        return g

    for f in (runner, crawler, zbrute, screamer, spitter, bloater, armored, necromancer):
        G.MODELS[f().id] = f
