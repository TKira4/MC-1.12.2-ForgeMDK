"""How each boss comes in (boss.<id>.s12) and how it dies (boss.<id>.s13): one clip each, its own.

Same angles and temperament as boss_clips.py. A clip is 1 s long and is stretched over the state's ticks: 44 for
an entrance, 48 for a death (EntityLSBoss.ARRIVE / DYING). RenderLSBoss draws the body forming out of its element
over the first part of some entrances and crumbling away over the second half of every death, so a death ends in a
held pose. "rr" turns the whole body about its feet: x < 0 topples forward, y spins.
"""


def build(kit, out):
    # ------------------------------------------------ Undying King: the grave opens, he comes up on one knee and stands
    k, p = kit('undying_king')
    knee = dict(body=-24, head=-22, ra=(62, 0, 4), la=(30, 0, -16), rl=78, ll=-62)
    k.seq('s12', {0.0: p(root=(0, -44, 0), **knee), 0.16: p(root=(0, -34, 0), **knee), 0.46: p(root=(0, -6, 0), **knee),
                  0.58: p(root=(0, -6, 0), **dict(knee, head=16)), 0.74: p(body=6, head=8, ra=(70, 0, 6), root=(0, 0, 0)),
                  0.84: p(body=12, head=24, ra=(172, 0, 16), la=(-20, 0, -34), root=(0, 1, 0)),
                  0.93: p(body=12, head=22, ra=(174, 0, 16), la=(-20, 0, -34), root=(0, 1, 0)), 1.0: k.rest})
    # struck back, the sword goes down as a crutch, the crown sinks
    k.seq('s13', {0.0: k.rest, 0.08: p(body=(20, 14, 0), head=26, A=(-20, 40), root=(0, 0, 3)),
                  0.2: p(body=(6, 0, 6), head=-6, ra=(50, 0, 10), la=(50, 0, 40), rl=20, ll=-30, root=(0, -1.5, 2)),
                  0.34: p(root=(0, -6.5, 1), **knee), 0.5: p(root=(0, -6, 1), **dict(knee, head=14, body=-14)),
                  0.72: p(root=(0, -7, 1), **dict(knee, head=-34, body=-32)), 1.0: p(root=(0, -7.5, 1), **dict(knee, head=-42, body=-38, la=(6, 0, -8)))})
    out.update(k.out)

    # ------------------------------------------------ Bone Colossus: claws its way out hands first / falls apart
    k, p = kit('bone_colossus')
    k.seq('s12', {0.0: p(A=(176, 16), root=(0, -58, 0)), 0.16: p(A=(176, 20), head=20, root=(0, -36, 0)),
                  0.28: p(body=-12, A=(120, 50), head=24, root=(0, -26, 0)), 0.38: p(body=-14, A=(116, 54), head=20, root=(0, -24, 0)),
                  0.54: p(body=-36, A=(40, 44), head=20, rl=50, ll=-40, root=(0, -5, 0)), 0.64: p(body=-32, A=(36, 40), head=14, rl=46, ll=-36, root=(0, -4.5, 0)),
                  0.78: p(body=16, head=-14, A=(84, 82), root=(0, 0.5, 0)), 0.9: p(body=18, head=-12, A=(90, 86), root=(0, 0.5, 0)), 1.0: k.rest})
    k.seq('s13', {0.0: k.rest, 0.08: p(body=18, head=24, A=(50, 70), root=(0, 0, 2)), 0.18: p(body=-8, head=(-20, 30, 0), A=(4, 10), root=(0, 0, 1)),
                  0.28: p(body=6, head=(-10, -34, 0), A=(10, 26), root=(0, -0.5, 1)), 0.4: p(body=(-20, 0, 14), head=(-40, 0, 20), ra=(-20, 0, 6), la=(20, 0, -4), rl=40, ll=-20, root=(0, -6, 0)),
                  0.55: p(body=(-34, 0, 18), head=(-48, 0, 30), ra=(-10, 0, 4), la=(6, 0, -4), rl=80, ll=60, root=(0, -13, 0)),
                  1.0: p(body=(-52, 0, 22), head=(-54, 0, 36), ra=(-6, 0, 4), la=(4, 0, -4), rl=88, ll=80, root=(0, -22, 0))})
    out.update(k.out)

    # ------------------------------------------------ Plague Mother: wells up out of her own pool / clutches her belly, bursts
    k, p = kit('plague_mother')
    k.seq('s12', {0.0: p(body=-56, head=-20, A=(20, 6), root=(0, -46, 0)), 0.22: p(body=-54, head=10, A=(60, 26), root=(0, -28, 0)),
                  0.46: p(body=(-46, 0, 10), head=(26, 0, -14), A=(34, 30), rl=40, ll=-30, root=(0, -5, 0)),
                  0.56: p(body=(-30, 0, -10), head=(10, 0, 20), ra=(70, 0, -40), la=(70, 0, 40), root=(0, -2, 0)),
                  0.66: p(body=(-42, 0, 8), head=(20, 0, -16), ra=(70, 0, -44), la=(70, 0, 44), root=(0, -3, 0)),
                  0.8: p(body=18, head=40, A=(70, 84), root=(0, 0.5, 0)), 0.9: p(body=16, head=36, A=(74, 88), root=(0, 0.5, 0)), 1.0: k.rest})
    clutch = dict(ra=(64, 0, -48), la=(64, 0, 48))
    k.seq('s13', {0.0: k.rest, 0.1: p(body=-44, head=10, root=(0, -1, 0), **clutch), 0.2: p(body=-24, head=30, root=(0, 0, 1), **clutch),
                  0.3: p(body=(-50, 0, 12), head=4, rl=20, ll=-10, root=(0, -2, 0), **clutch), 0.42: p(body=14, head=44, A=(40, 90), root=(0, 0, 2)),
                  0.6: p(body=10, head=30, A=(70, 96), rl=10, ll=10, rr=(80, 0, 0), root=(0, 3, 4)), 0.66: p(body=6, head=20, A=(84, 100), rl=30, ll=16, rr=(84, 0, 0), root=(0, 4.5, 4)),
                  0.72: p(body=6, head=14, A=(80, 104), rl=8, ll=4, rr=(86, 0, 0), root=(0, 3, 4)), 1.0: p(body=6, head=10, A=(78, 106), rl=4, ll=2, rr=(86, 0, 0), root=(0, 3, 4))})
    out.update(k.out)

    # ------------------------------------------------ Infernal Brute: drops out of the sky onto one fist, roars / falls like a tower
    k, p = kit('infernal_brute')
    land = dict(body=-46, head=24, ra=(18, 0, 4), la=(-50, 0, -40), rl=66, ll=-44)
    k.seq('s12', {0.0: p(body=10, A=(172, 26), rl=10, ll=-10, root=(0, 190, 0)), 0.1: p(body=10, A=(172, 26), rl=16, ll=-16, root=(0, 140, 0)),
                  0.2: p(body=4, A=(174, 20), rl=24, ll=-20, root=(0, 58, 0)), 0.27: p(root=(0, -4.5, 0), **land), 0.34: p(root=(0, -5.5, 0), **land),
                  0.52: p(root=(0, -4.5, 0), **dict(land, head=8)), 0.68: p(body=26, head=42, A=(120, 74), root=(0, 1.5, 0)),
                  0.88: p(body=28, head=44, A=(124, 78), root=(0, 1.5, 0)), 1.0: k.rest})
    k.seq('s13', {0.0: k.rest, 0.08: p(body=(22, -16, 0), head=26, A=(-30, 50), root=(0, 0, 4)), 0.24: p(body=-38, head=-20, A=(20, 20), rl=64, ll=-50, root=(0, -5.5, 2)),
                  0.38: p(body=-8, head=36, ra=(130, 0, 40), la=(40, 0, -60), rl=40, ll=-30, root=(0, -3, 2)), 0.48: p(body=2, head=30, ra=(150, 0, 30), la=(30, 0, -50), rl=10, ll=-10, root=(0, -0.5, 0)),
                  0.62: p(body=-6, head=0, A=(120, 40), rr=(-82, 0, 0), root=(0, 3, 4)), 0.68: p(body=-2, head=12, A=(130, 60), rr=(-80, 0, 0), root=(0, 4.5, 4)),
                  0.74: p(body=-6, head=0, A=(124, 56), rr=(-85, 0, 0), root=(0, 3, 4)), 1.0: p(body=-6, head=0, A=(124, 58), rr=(-85, 0, 0), root=(0, 3, 4))})
    out.update(k.out)

    # ------------------------------------------------ Thunder Warden: a bolt leaves him kneeling, he rises like a gate / topples like a statue
    k, p = kit('thunder_warden')
    vow = dict(body=-30, head=-16, ra=(30, 0, 4), la=(56, 0, 12), rl=78, ll=-60)
    k.seq('s12', {0.0: p(root=(0, -6, 0), **vow), 0.5: p(root=(0, -6, 0), **vow), 0.66: p(body=6, head=0, root=(0, 0, 0)), 0.72: p(body=6, head=0, root=(0, 0, 0)),
                  0.8: p(body=8, head=14, ra=(178, 0, 8), la=(8, 0, -20), root=(0, 0.5, 0)), 0.92: p(body=8, head=14, ra=(178, 0, 8), la=(8, 0, -20), root=(0, 0.5, 0)), 1.0: k.rest})
    stiff = dict(body=6, head=4, ra=(20, 0, 12), la=(12, 0, -12))
    k.seq('s13', {0.0: k.rest, 0.08: p(body=14, head=18, A=(10, 30), root=(0, 0, 2)), 0.2: p(root=(0, 0, 0), **stiff), 0.32: p(root=(0, 0, 0), rr=(6, 0, 0), **stiff),
                  0.42: p(root=(0, 0, 0), rr=(22, 0, 0), **stiff), 0.5: p(root=(0, 1, 0), rr=(54, 0, 0), **stiff), 0.56: p(root=(0, 3, 0), rr=(88, 0, 0), **stiff),
                  0.6: p(root=(0, 5, 0), rr=(84, 0, 0), **stiff), 0.65: p(root=(0, 3, 0), rr=(88, 0, 0), **stiff), 1.0: p(root=(0, 3, 0), rr=(88, 0, 0), **stiff)})
    out.update(k.out)

    # ------------------------------------------------ Frost Lich: sinks down out of the cold air / lifted, frozen stiff, shatters
    k, p = kit('frost_lich')
    k.seq('s12', {0.0: p(body=6, head=-30, A=(50, 74), rl=-24, ll=-30, root=(0, 46, 0)), 0.3: p(body=4, head=-24, A=(56, 80), rl=-24, ll=-32, root=(0, 28, 0)),
                  0.6: p(body=2, head=-10, A=(40, 60), rl=-18, ll=-24, root=(0, 4, 0)), 0.72: p(body=-6, head=6, ra=(60, 0, 10), la=(90, 0, -10), root=(0, 0, 0)),
                  0.85: p(body=8, head=20, ra=(150, 0, 20), la=(60, 0, -60), root=(0, 1.5, 0)), 0.93: p(body=8, head=20, ra=(152, 0, 20), la=(62, 0, -62), root=(0, 1.5, 0)), 1.0: k.rest})
    froze = dict(body=16, head=36, ra=(110, 0, 50), la=(70, 0, -76), rl=-20, ll=-34)
    k.seq('s13', {0.0: k.rest, 0.1: p(body=-20, head=-20, ra=(60, 0, -30), la=(70, 0, 30), root=(0, 0, 2)), 0.32: p(body=10, head=26, A=(80, 60), rl=-24, ll=-30, root=(0, 7, 1)),
                  0.46: p(root=(0, 10, 1), **froze), 1.0: p(root=(0, 10, 1), **froze)})
    out.update(k.out)

    # ------------------------------------------------ Mirror Lich: flickers between three places before it is one / the same, undone
    k, p = kit('mirror_lich')
    tilt = lambda s: dict(body=(0, 14 * s, -6 * s), head=(4, -20 * s, 24 * s), ra=(70, 0, 20), la=(80, 0, -30))
    k.seq('s12', {0.0: p(root=(-22, 3, 0), **tilt(1)), 0.14: p(root=(-22, 3, 0), **tilt(1)), 0.16: p(root=(20, 5, -4), **tilt(-1)), 0.3: p(root=(20, 5, -4), **tilt(-1)),
                  0.32: p(root=(-9, 2, 5), **tilt(1)), 0.44: p(root=(-9, 2, 5), **tilt(1)), 0.46: p(body=-20, head=-24, ra=(80, 0, -44), la=(80, 0, 44), root=(0, 1, 0)),
                  0.64: p(body=-20, head=-24, ra=(80, 0, -44), la=(80, 0, 44), root=(0, 1, 0)), 0.74: p(body=8, head=(10, 0, 30), A=(80, 80), root=(0, 2, 0)),
                  0.92: p(body=8, head=(10, 0, 30), A=(84, 84), root=(0, 2, 0)), 1.0: k.rest})
    k.seq('s13', {0.0: k.rest, 0.08: p(root=(9, 0, 2), **tilt(-1)), 0.14: p(root=(-9, 1, 0), **tilt(1)), 0.2: p(root=(7, 2, 2), **tilt(-1)), 0.27: p(root=(-6, 2, 0), **tilt(1)),
                  0.34: p(root=(4, 3, 1), **tilt(-1)), 0.42: p(body=-10, head=-20, ra=(90, 0, -50), la=(90, 0, 50), root=(0, 3, 0)),
                  0.55: p(body=-14, head=-26, ra=(94, 0, -56), la=(94, 0, 56), root=(0, 4, 0)), 1.0: p(body=22, head=(40, 0, 20), A=(60, 100), root=(0, 6, 2))})
    out.update(k.out)

    # ------------------------------------------------ Crimson Matriarch: takes shape with folded arms, opens them, bows / swoons
    k, p = kit('crimson_matriarch')
    hug = dict(ra=(74, 0, -60), la=(74, 0, 60))
    k.seq('s12', {0.0: p(body=-8, head=-26, root=(0, 3, 0), **hug), 0.44: p(body=-6, head=-24, root=(0, 1.5, 0), **hug), 0.6: p(body=12, head=24, A=(86, 88), root=(0, 1.5, 0)),
                  0.7: p(body=12, head=20, A=(88, 92), root=(0, 1.5, 0)), 0.82: p(body=-30, head=-16, ra=(70, 0, -60), la=(-10, 0, -60), rl=16, ll=-14, root=(0, -1, 0)),
                  0.91: p(body=-30, head=-6, ra=(70, 0, -62), la=(-10, 0, -62), rl=16, ll=-14, root=(0, -1, 0)), 1.0: k.rest})
    k.seq('s13', {0.0: k.rest, 0.1: p(body=(16, 20, 0), head=(28, 20, 0), ra=(120, 0, 30), la=(-10, 0, -40), root=(0, 0, 2)),
                  0.26: p(body=(-8, -10, 6), head=-10, ra=(74, 0, -50), la=(20, 0, -20), root=(0, -1, 1)), 0.4: p(body=10, head=30, ra=(168, 0, -10), la=(20, 0, -60), root=(0, 0, 1), rr=(6, 0, 0)),
                  0.62: p(body=14, head=40, ra=(174, 0, 10), la=(10, 0, -90), root=(0, 7, 0), rr=(48, 0, 0)), 0.8: p(body=14, head=44, ra=(170, 0, 30), la=(0, 0, -100), root=(0, 6, 0), rr=(74, 0, 0)),
                  1.0: p(body=14, head=44, ra=(160, 0, 40), la=(0, 0, -100), root=(0, 4, 0), rr=(82, 0, 0))})
    out.update(k.out)

    # ------------------------------------------------ Fallen Seraph: down out of the light, lands on a knee, opens the wings / the wings fail
    k, p = kit('fallen_seraph')
    genu = dict(body=-26, head=-14, ra=(40, 0, 6), la=(30, 0, -20), rl=76, ll=-58)
    k.seq('s12', {0.0: p(body=4, head=-20, A=(30, 46), rl=-14, ll=-26, root=(0, 90, 0), W=78), 0.22: p(body=2, head=-20, A=(34, 50), rl=-14, ll=-28, root=(0, 58, 0), W=40),
                  0.42: p(body=4, head=-16, A=(30, 46), rl=-10, ll=-24, root=(0, 20, 0), W=84), 0.55: p(root=(0, -6, 0), W=24, **genu), 0.66: p(root=(0, -6.5, 0), W=16, **genu),
                  0.8: p(body=12, head=24, ra=(172, 0, 12), la=(20, 0, -50), root=(0, 2.5, 0), W=92), 0.92: p(body=12, head=22, ra=(172, 0, 12), la=(20, 0, -52), root=(0, 3, 0), W=86), 1.0: k.rest})
    k.seq('s13', {0.0: k.rest, 0.1: p(body=20, head=30, A=(30, 70), root=(0, 7, 3), W=90), 0.2: p(body=8, head=6, A=(60, 50), root=(0, 6, 2), W=20),
                  0.32: p(root=(0, -6.5, 1), W=6, **dict(genu, head=-30, body=-40)), 0.48: p(body=-14, head=36, ra=(150, 0, 6), la=(10, 0, -16), rl=76, ll=-58, root=(0, -6.5, 1), W=14),
                  0.64: p(body=-10, head=42, ra=(166, 0, 4), la=(8, 0, -14), rl=76, ll=-58, root=(0, -6.5, 1), W=10), 0.84: p(root=(0, -7, 1), W=0, **dict(genu, head=-40, body=-42, ra=(20, 0, 4))),
                  1.0: p(root=(0, -7.5, 1), W=-4, **dict(genu, head=-46, body=-46, ra=(10, 0, 4), la=(8, 0, -6)))})
    out.update(k.out)

    # ------------------------------------------------ Void Stalker: a ball of dark that twitches, then springs open / folds back into it
    k, p = kit('void_stalker')
    ball = dict(body=-60, head=-30, ra=(40, 0, -44), la=(40, 0, 44), rl=84, ll=74)
    k.seq('s12', {0.0: p(root=(0, -5, 0), **ball), 0.36: p(root=(0, -5, 0), **ball), 0.42: p(root=(0, -4, 0), **dict(ball, head=(10, 50, 0))), 0.5: p(root=(0, -5, 0), **dict(ball, head=(10, -50, 0))),
                  0.58: p(root=(0, -5.5, 0), **dict(ball, head=20)), 0.64: p(body=30, head=36, A=(60, 104), rl=-16, ll=16, root=(0, 5, 0)), 0.76: p(body=26, head=30, A=(56, 104), rl=-10, ll=12, root=(0, 1, 0)),
                  0.88: p(body=-34, head=30, A=(10, 50), rl=30, ll=-24, root=(0, -3, 0)), 1.0: k.rest})
    k.seq('s13', {0.0: k.rest, 0.07: p(body=24, head=40, A=(50, 100), root=(0, 1, 3)), 0.15: p(body=-30, head=(0, 60, 0), A=(80, 10), root=(0, -2, 2)), 0.22: p(body=18, head=(20, -60, 0), A=(-20, 60), root=(0, 0, 1)),
                  0.3: p(body=-40, head=(10, 40, 0), A=(120, 30), rl=30, ll=-20, root=(0, -3, 1)), 0.42: p(root=(0, -5, 1), **ball), 0.52: p(root=(0, -4, 1), **dict(ball, head=(16, 0, 0), A=(110, 40))),
                  0.62: p(root=(0, -6, 1), **ball), 1.0: p(root=(0, -9, 1), **dict(ball, body=-58, head=-44))})
    out.update(k.out)

    # ------------------------------------------------ Gale Sovereign: spun together by the wind / unwound by it
    k, p = kit('gale_sovereign')
    top = dict(body=2, A=(70, 86), rl=-20, ll=-10)
    k.seq('s12', {0.0: p(root=(0, 30, 0), rr=(0, -1080, 0), **top), 0.2: p(root=(0, 22, 0), rr=(0, -620, 0), **top), 0.4: p(root=(0, 10, 0), rr=(0, -220, 0), **top),
                  0.56: p(root=(0, 3, 0), rr=(0, -30, 0), **dict(top, A=(60, 70))), 0.64: p(body=-10, head=-14, ra=(80, 0, -46), la=(80, 0, 46), root=(0, 1, 0), rr=(0, 0, 0)),
                  0.8: p(body=10, head=22, A=(110, 84), root=(0, 3, 0), rr=(0, 0, 0)), 0.92: p(body=10, head=20, A=(112, 88), root=(0, 3, 0), rr=(0, 0, 0)), 1.0: dict(k.rest, rr=(0, 0, 0))})
    k.seq('s13', {0.0: dict(k.rest, rr=(0, 0, 0)), 0.1: p(body=18, head=30, A=(40, 70), root=(0, 0, 3), rr=(0, 0, 0)), 0.24: p(body=-26, head=-24, ra=(80, 0, -50), la=(80, 0, 50), root=(0, 0, 1), rr=(0, 20, 0)),
                  0.42: p(root=(0, 4, 0), rr=(0, 200, 0), **top), 0.62: p(root=(0, 12, 0), rr=(0, 640, 0), **dict(top, A=(100, 92))),
                  0.82: p(root=(0, 24, 0), rr=(0, 1240, 0), **dict(top, A=(140, 80))), 1.0: p(root=(0, 38, 0), rr=(0, 1900, 0), **dict(top, A=(172, 30)))})
    out.update(k.out)

    # ------------------------------------------------ Astral Calamity: gathers high up out of starlight / collapses into itself
    k, p = kit('astral_calamity')
    k.seq('s12', {0.0: p(body=10, head=30, A=(60, 96), rl=-20, ll=-10, root=(0, 40, 0)), 0.36: p(body=8, head=26, A=(66, 100), rl=-22, ll=-12, root=(0, 34, 0)),
                  0.5: p(body=-14, head=-20, ra=(80, 0, -44), la=(80, 0, 44), rl=20, ll=26, root=(0, 28, 0)), 0.68: p(body=2, head=-8, A=(50, 50), rl=-12, ll=-6, root=(0, 5, 0)),
                  0.8: p(body=10, head=16, ra=(160, 0, 24), la=(50, 0, -64), root=(0, 2, 0)), 0.92: p(body=10, head=16, ra=(162, 0, 24), la=(52, 0, -66), root=(0, 2, 0)), 1.0: k.rest})
    k.seq('s13', {0.0: k.rest, 0.1: p(body=20, head=34, A=(40, 80), root=(0, 2, 3)), 0.3: p(body=16, head=36, A=(70, 104), rl=-20, ll=-30, root=(0, 12, 1)),
                  0.5: p(body=18, head=40, A=(80, 110), rl=-24, ll=-34, root=(0, 18, 0)), 0.64: p(body=-30, head=-30, ra=(84, 0, -50), la=(84, 0, 50), rl=60, ll=50, root=(0, 18, 0)),
                  1.0: p(body=-54, head=-40, ra=(70, 0, -56), la=(70, 0, 56), rl=88, ll=80, root=(0, 16, 0))})
    out.update(k.out)

    # ------------------------------------------------ Zombie Warlord: no entrance of its own; staggers a step, drops to his knees, falls on his face
    k, p = kit('zombie_warlord')
    k.seq('s13', {0.0: k.rest, 0.1: p(body=(20, 20, 0), head=(20, 0, 20), A=(0, 40), root=(0, 0, 3)), 0.22: p(body=(-10, 0, 14), head=(-10, 0, 30), A=(20, 20), rl=20, ll=-20, root=(2, -1, 0)),
                  0.38: p(body=-14, head=-20, A=(6, 10), rl=-4, ll=-4, root=(0, -10, 1)), 0.5: p(body=0, head=20, A=(6, 14), rl=-4, ll=-4, root=(0, -10, 1)),
                  0.64: p(body=-6, head=0, A=(-10, 20), rr=(-82, 0, 0), root=(0, 3, 6)), 0.7: p(body=-4, head=6, A=(-6, 24), rr=(-79, 0, 0), root=(0, 4, 6)), 0.76: p(body=-6, head=0, A=(-10, 24), rr=(-84, 0, 0), root=(0, 3, 6)),
                  1.0: p(body=-6, head=0, A=(-10, 24), rr=(-84, 0, 0), root=(0, 3, 6))})
    out.update(k.out)
