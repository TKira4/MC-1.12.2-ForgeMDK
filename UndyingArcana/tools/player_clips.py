"""The player's own movement: player.<group>.<state> clips, read by PlayerMotion.

Groups (by what the main hand holds): fist (empty hand, fist weapons, thrown, bow, gun), blade (sword, katana,
rapier, dual, chain), heavy (greatsword, hammer, axe, spear, lance), caster (staff, wand, tome).

States
  idle, combat      loops played by time (combat = 8 s after hitting or being hit, guard up)
  walk, run         one stride, played by the walk phase (limbSwing) so the feet never slide; run = sprint
  jump, fall        held poses while rising / falling
  land, land_heavy  after a drop of 1.5+ / 4+ blocks
Shared: player.hurt (flinch), player.dodge.f/b/l/r (double-tap dodge), the forward one a full roll.

Angles as in make_clips.py (Bedrock degrees; arm x 90 = forward, z > 0 swings the right arm out, left arm z < 0;
body x < 0 leans forward, y < 0 turns the right shoulder back; leg x > 0 forward; head is added to where the
player looks; root pixels y up, z < 0 forward, about the feet). Vanilla phase 0 of a stride: right leg back, left
leg forward, right arm forward.
"""
import math


def build(clip, R, P):
    out = {}

    def loop(name, length, keys):
        out[name] = clip(length, keys)

    def cycle(name, frames, length=1.0):
        """frames: poses at t = 0, .25, .5, .75 of a stride; closed back to the first."""
        keys = {}
        for i, f in enumerate(frames + [frames[0]]):
            keys[round(i * length / 4.0, 3)] = f
        out[name] = clip(length, keys)

    def stride(legs, arms_r, arms_l, lean, twist, bob, sway=0.0, base=None):
        """A walk/run cycle: legs swing +-legs, arms (x, z) tuples per phase."""
        base = base or {}
        fr = []
        for k in range(4):
            ph = k * math.pi / 2  # 0, 90, 180, 270 degrees of the stride
            c, s = math.cos(ph), math.sin(ph)
            f = {
                'rightLeg': R(-legs * c, 0, 2), 'leftLeg': R(legs * c, 0, -2),
                'body': R(lean, twist * c, sway * s),
                'root': P(0, -bob if k % 2 == 0 else bob * 0.6, 0),
                'head': R(-lean * 0.5, -twist * c * 0.6, 0),
            }
            rx, ry, rz = arms_r(c)
            lx, ly, lz = arms_l(c)
            f['rightArm'] = R(rx, ry, rz)
            f['leftArm'] = R(lx, ly, lz)
            for b, v in base.items():
                f[b] = v
            fr.append(f)
        return fr

    def breathe(name, pose, length, amp=1.0, arms=3.0):
        """A loop that breathes: chest rises, arms ease out."""
        def at(k):
            f = {}
            for b, v in pose.items():
                x, y, z = v['r'] if 'r' in v else (0, 0, 0)
                if b == 'body':
                    x += amp * k
                if b == 'rightArm':
                    z += arms * k * 0.5
                if b == 'leftArm':
                    z -= arms * k * 0.5
                f[b] = R(x, y, z) if 'p' not in v else {'r': (x, y, z), 'p': v['p']}
            f.setdefault('root', P(0, -0.15 * k, 0))
            return f
        loop(name, length, {0.0: at(0), length / 2: at(1), length: at(0)})

    # ----------------------------------------------------------------- fist: loose and light on its feet; a boxer's guard
    # weight on one leg at rest, big natural arm swing, arms pumping when it runs
    breathe('player.fist.idle', {'body': R(-1, 0, 3), 'head': R(0, 0, -2), 'rightArm': R(8, 0, 12), 'leftArm': R(12, 0, -10),
                                 'rightLeg': R(0, 8, 8), 'leftLeg': R(0, -4, -5), 'root': P(-0.8, 0, 0)}, 3.0)
    breathe('player.fist.combat', {'body': R(-8, -18, 0), 'head': R(4, 14, 0), 'rightArm': R(82, -18, 6),
                                   'leftArm': R(94, 14, -8), 'rightLeg': R(-14, 10, 5), 'leftLeg': R(16, -6, -4),
                                   'root': P(0, -0.6, 0)}, 1.6, amp=1.5, arms=2)
    cycle('player.fist.walk', stride(30, lambda c: (36 * c + 4, 0, 10), lambda c: (-36 * c + 4, 0, -10), 1, 10, 0.5))
    cycle('player.fist.run', stride(54, lambda c: (70 * c + 30, 0, 12), lambda c: (-70 * c + 30, 0, -12), -18, 12, 1.0, 2))

    # ----------------------------------------------------------------- blade: sword low and across, the free hand on the hip
    # it walks turned a little sideways, and runs leaning in with the blade trailing low behind
    breathe('player.blade.idle', {'body': R(-2, 20, 0), 'head': R(0, -14, 0), 'rightArm': R(36, -44, 18), 'leftArm': R(6, 0, -34),
                                  'rightLeg': R(-12, 10, 3), 'leftLeg': R(14, -8, -3)}, 3.0)
    breathe('player.blade.combat', {'body': R(-9, 22, 0), 'head': R(4, -16, 0), 'rightArm': R(48, -28, 6),
                                    'leftArm': R(34, 18, -26), 'rightLeg': R(16, 8, 6), 'leftLeg': R(-14, -10, -5),
                                    'root': P(0, -0.7, 0)}, 1.6, amp=1.5, arms=2)
    cycle('player.blade.walk', stride(32, lambda c: (40 + 4 * c, -50, 22), lambda c: (10 - 20 * c, 0, -30), -12, 14, 0.4,
                                      base={'head': R(2, -8, 0)}))
    cycle('player.blade.run', stride(56, lambda c: (-46 + 6 * c, 14, 26), lambda c: (-70 * c + 14, 0, -12), -26, 6, 0.9, 2))

    # ----------------------------------------------------------------- heavy: on the shoulder, even at a run; two hands low in a fight
    breathe('player.heavy.idle', {'body': R(-2, -6, 0), 'rightArm': R(150, -12, 22), 'leftArm': R(10, 0, -8),
                                  'rightLeg': R(0, 6, 3), 'leftLeg': R(0, -6, -3)}, 3.4)
    breathe('player.heavy.combat', {'body': R(-12, -24, 0), 'head': R(6, 18, 0), 'rightArm': R(38, 16, -12),
                                    'leftArm': R(44, -30, 30), 'rightLeg': R(-14, 12, 7), 'leftLeg': R(18, -8, -6),
                                    'root': P(0, -1.0, 0)}, 2.0, amp=2.0, arms=2)
    cycle('player.heavy.walk', stride(26, lambda c: (148 + 4 * c, -12, 22), lambda c: (-20 * c + 4, 0, -7), -5, 4, 0.7, 3))
    cycle('player.heavy.run', stride(44, lambda c: (140 + 4 * c, -14, 24), lambda c: (-60 * c + 10, 0, -14), -12, 5, 1.4, 4))

    # ----------------------------------------------------------------- caster: upright; the staff a walking stick, the free hand ready
    breathe('player.caster.idle', {'body': R(1, 4, 0), 'head': R(4, 0, 0), 'rightArm': R(56, -8, 10), 'leftArm': R(60, 30, -16),
                                   'rightLeg': R(0, 2, 0), 'leftLeg': R(0, -2, 0)}, 3.2, arms=4)
    breathe('player.caster.combat', {'body': R(-4, 10, 0), 'head': R(2, -8, 0), 'rightArm': R(96, -10, 10),
                                     'leftArm': R(120, 20, -30), 'rightLeg': R(12, 6, 4), 'leftLeg': R(-12, -8, -4),
                                     'root': P(0, -0.3, 0)}, 1.8, amp=1.2, arms=3)
    cycle('player.caster.walk', stride(22, lambda c: (56 + 16 * c, -8, 10), lambda c: (44 - 6 * c, 24, -18), 2, 2, 0.35))
    cycle('player.caster.run', stride(50, lambda c: (64 + 4 * c, -36, -6), lambda c: (56 + 4 * c, 34, 20), -14, 4, 0.9, 2))

    # ----------------------------------------------------------------- iai: the right hand rests on the hilt at the left hip
    # a low iaido crouch in a fight, short gliding steps, runs with both arms swept back
    breathe('player.iai.idle', {'body': R(-1, -10, 0), 'head': R(0, 8, 0), 'rightArm': R(30, 40, -10), 'leftArm': R(20, 20, 6),
                                'rightLeg': R(0, 4, 2), 'leftLeg': R(0, -4, -2)}, 3.4, arms=1)
    breathe('player.iai.combat', {'body': R(-14, -30, 0), 'head': R(6, 26, 0), 'rightArm': R(40, 50, 0), 'leftArm': R(30, 30, 0),
                                  'rightLeg': R(-24, 16, 6), 'leftLeg': R(26, -10, -6), 'root': P(0, -1.6, 0)}, 2.2, amp=1.0, arms=1)
    cycle('player.iai.walk', stride(24, lambda c: (30 + 2 * c, 40, -8), lambda c: (24, 20, 4), -6, 3, 0.25))
    cycle('player.iai.run', stride(60, lambda c: (-20 + 4 * c, 30, 10), lambda c: (-50 + 4 * c, 0, -16), -30, 4, 0.8, 1))

    # ----------------------------------------------------------------- fencer: upright and side-on, the free hand behind the back
    breathe('player.fencer.idle', {'body': R(2, 12, 0), 'head': R(2, -8, 0), 'rightArm': R(30, -10, 12), 'leftArm': R(-30, 30, -10),
                                   'rightLeg': R(0, 10, 3), 'leftLeg': R(4, -12, -3)}, 3.2)
    breathe('player.fencer.combat', {'body': R(-4, 40, 0), 'head': R(2, -34, 0), 'rightArm': R(70, -30, 8), 'leftArm': R(110, 30, -40),
                                     'rightLeg': R(-20, 30, 6), 'leftLeg': R(18, -10, -6), 'root': P(0, -0.8, 0)}, 1.5, amp=1.0, arms=2)
    cycle('player.fencer.walk', stride(26, lambda c: (28 + 4 * c, -10, 12), lambda c: (-30, 30, -10), 2, 6, 0.3))
    cycle('player.fencer.run', stride(52, lambda c: (84 + 6 * c, -10, 8), lambda c: (-40 + 6 * c, 30, -30), -14, 4, 0.85, 2))

    # ----------------------------------------------------------------- dual: a blade in each hand held low and out; an X guard
    breathe('player.dual.idle', {'body': R(-3, 0, 0), 'head': R(-4, 0, 0), 'rightArm': R(-8, 0, 28), 'leftArm': R(-8, 0, -28),
                                 'rightLeg': R(0, 10, 8), 'leftLeg': R(0, -10, -8)}, 2.8, arms=2)
    breathe('player.dual.combat', {'body': R(-16, 0, 0), 'head': R(10, 0, 0), 'rightArm': R(70, 30, 10), 'leftArm': R(70, -30, -10),
                                   'rightLeg': R(-20, 10, 8), 'leftLeg': R(22, -10, -8), 'root': P(0, -1.4, 0)}, 1.4, amp=1.5, arms=2)
    cycle('player.dual.walk', stride(30, lambda c: (-6 + 12 * c, 0, 30), lambda c: (-6 - 12 * c, 0, -30), -6, 6, 0.45))
    cycle('player.dual.run', stride(62, lambda c: (-50 + 4 * c, 0, 14), lambda c: (-50 - 4 * c, 0, -14), -32, 6, 0.8, 1))

    # ----------------------------------------------------------------- crusher: the mace hangs at the side, the body leans to it
    breathe('player.crusher.idle', {'body': R(-6, 0, 0), 'head': R(4, 0, 0), 'rightArm': R(34, 24, -6), 'leftArm': R(34, -24, 6),
                                    'rightLeg': R(0, 12, 9), 'leftLeg': R(0, -12, -9)}, 3.6, amp=1.5, arms=1)
    breathe('player.crusher.combat', {'body': R(-14, -26, 0), 'head': R(4, 20, 0), 'rightArm': R(150, -10, 10), 'leftArm': R(70, 20, -30),
                                      'rightLeg': R(-12, 10, 6), 'leftLeg': R(14, -6, -6), 'root': P(0, -0.9, 0)}, 2.0, amp=2.0, arms=2)
    cycle('player.crusher.walk', stride(26, lambda c: (30 + 6 * c, 30, -6), lambda c: (30 + 6 * c, -30, 6), -8, 9, 0.7, 5))
    cycle('player.crusher.run', stride(46, lambda c: (36 + 10 * c, 30, -6), lambda c: (36 + 10 * c, -30, 6), -16, 8, 1.1, 3))

    # ----------------------------------------------------------------- reach: the spear upright in one hand; levelled in two
    breathe('player.reach.idle', {'body': R(0, 8, 0), 'head': R(2, -6, 0), 'rightArm': R(64, -10, 10), 'leftArm': R(6, 0, -6),
                                  'rightLeg': R(-6, 6, 2), 'leftLeg': R(6, -6, -2)}, 3.4)
    breathe('player.reach.combat', {'body': R(-6, 30, 0), 'head': R(4, -24, 0), 'rightArm': R(30, -20, 6), 'leftArm': R(60, 30, -10),
                                    'rightLeg': R(-18, 20, 6), 'leftLeg': R(18, -10, -6), 'root': P(0, -0.8, 0)}, 1.8, amp=1.2, arms=2)
    cycle('player.reach.walk', stride(28, lambda c: (52 + 3 * c, 0, 6), lambda c: (-24 * c, 0, -8), -2, 4, 0.4))
    cycle('player.reach.run', stride(54, lambda c: (60 + 4 * c, -20, 6), lambda c: (70 + 4 * c, 30, -10), -20, 4, 0.9, 2))

    # ----------------------------------------------------------------- lance: couched under the right arm, a heavy march
    breathe('player.lance.idle', {'body': R(4, -14, 0), 'head': R(0, 10, 0), 'rightArm': R(20, 0, 24), 'leftArm': R(40, 30, -10),
                                  'rightLeg': R(0, 4, 3), 'leftLeg': R(0, -4, -3)}, 3.6)
    breathe('player.lance.combat', {'body': R(-10, -20, 0), 'head': R(6, 14, 0), 'rightArm': R(14, 0, 20), 'leftArm': R(40, 24, -4),
                                    'rightLeg': R(-24, 10, 6), 'leftLeg': R(22, -6, -6), 'root': P(0, -1.0, 0)}, 2.2, amp=1.5, arms=1)
    cycle('player.lance.walk', stride(22, lambda c: (16 + 2 * c, 0, 22), lambda c: (40 - 6 * c, 30, -10), 2, 2, 0.6, 2))
    cycle('player.lance.run', stride(44, lambda c: (6, 0, 18), lambda c: (-50 * c + 8, 0, -12), -14, 4, 1.2, 3))

    # ----------------------------------------------------------------- chain: the flail dangles out to the side, ready to whirl
    breathe('player.chain.idle', {'body': R(0, -14, 0), 'head': R(0, 10, 0), 'rightArm': R(40, 0, 40), 'leftArm': R(8, 0, -8),
                                  'rightLeg': R(0, 6, 4), 'leftLeg': R(0, -6, -4)}, 2.0, arms=10)
    breathe('player.chain.combat', {'body': R(-8, -20, 0), 'head': R(4, 16, 0), 'rightArm': R(100, -20, 40), 'leftArm': R(40, 20, -20),
                                    'rightLeg': R(-14, 10, 6), 'leftLeg': R(16, -8, -6), 'root': P(0, -0.8, 0)}, 1.2, amp=1.2, arms=5)
    cycle('player.chain.walk', stride(30, lambda c: (30 + 10 * c, 0, 44), lambda c: (-26 * c, 0, -8), -3, 7, 0.45))
    cycle('player.chain.run', stride(54, lambda c: (50 + 20 * c, 0, 70), lambda c: (-62 * c + 10, 0, -12), -16, 9, 0.9, 2))

    # ----------------------------------------------------------------- thrown: the throwing hand ready at the waist; cocked to throw
    breathe('player.thrown.idle', {'body': R(-2, -12, 0), 'head': R(0, 8, 0), 'rightArm': R(76, -56, 0), 'leftArm': R(24, 10, -16),
                                   'rightLeg': R(0, 6, 3), 'leftLeg': R(0, -6, -3)}, 2.8)
    breathe('player.thrown.combat', {'body': R(-6, -30, 0), 'head': R(4, 24, 0), 'rightArm': R(120, -40, 50), 'leftArm': R(90, 30, -10),
                                     'rightLeg': R(-16, 14, 6), 'leftLeg': R(16, -10, -6), 'root': P(0, -0.6, 0)}, 1.6, amp=1.2, arms=2)
    cycle('player.thrown.walk', stride(30, lambda c: (70 + 6 * c, -44, 20), lambda c: (30 - 10 * c, 20, -14), -3, 6, 0.45))
    cycle('player.thrown.run', stride(56, lambda c: (84 + 6 * c, -56, 0), lambda c: (-60 * c + 20, 0, -10), -22, 10, 0.95, 2))

    # ----------------------------------------------------------------- bow: side-on (the arms follow the aim while drawing)
    breathe('player.bow.idle', {'body': R(0, 24, 4), 'head': R(0, -20, 0), 'rightArm': R(8, 0, 6), 'leftArm': R(30, 0, -8),
                                'rightLeg': R(-10, 20, 6), 'leftLeg': R(10, -6, -6)}, 3.2)
    breathe('player.bow.combat', {'body': R(-4, 50, 0), 'head': R(0, -40, 0), 'rightArm': R(70, 50, 0), 'leftArm': R(90, 40, -10),
                                  'rightLeg': R(-10, 30, 8), 'leftLeg': R(12, -10, -8), 'root': P(0, -0.5, 0)}, 2.0, amp=1.0, arms=1)
    cycle('player.bow.walk', stride(26, lambda c: (16 * c, 0, 6), lambda c: (34 - 6 * c, 0, -10), -6, 5, 0.4, base={'head': R(0, -14, 0)}))
    cycle('player.bow.run', stride(54, lambda c: (54 * c + 6, 0, 10), lambda c: (30 - 20 * c, 0, -10), -20, 10, 0.9, 2))

    # ----------------------------------------------------------------- gun: feet wide; a low ready crouch, a tactical walk
    breathe('player.gun.idle', {'body': R(4, -16, 0), 'head': R(2, 10, 0), 'rightArm': R(60, -20, 0), 'leftArm': R(56, 40, 0),
                                'rightLeg': R(0, 0, 10), 'leftLeg': R(0, 0, -10)}, 3.0, arms=1)
    breathe('player.gun.combat', {'body': R(-10, 20, 0), 'head': R(4, -16, 0), 'rightArm': R(80, -8, 0), 'leftArm': R(80, 40, 0),
                                  'rightLeg': R(-20, 12, 6), 'leftLeg': R(20, -8, -6), 'root': P(0, -1.2, 0)}, 1.8, amp=1.0, arms=1)
    cycle('player.gun.walk', stride(22, lambda c: (86, -10, 0), lambda c: (86, 44, 0), -12, 2, 0.2))
    cycle('player.gun.run', stride(52, lambda c: (30 + 4 * c, -50, 0), lambda c: (74 + 4 * c, 50, 0), -18, 5, 0.9, 2))

    # ----------------------------------------------------------------- air and landing (every group)
    out['player.jump'] = clip(0.4, {
        0.0: {'body': R(-4), 'rightLeg': R(0), 'leftLeg': R(0), 'rightArm': R(10, 0, 8), 'leftArm': R(10, 0, -8)},
        0.2: {'body': R(-8), 'rightLeg': R(42, 0, 3), 'leftLeg': R(-18, 0, -3), 'rightArm': R(-24, 0, 22), 'leftArm': R(40, 0, -18)},
        0.4: {'body': R(-6), 'rightLeg': R(36, 0, 3), 'leftLeg': R(-12, 0, -3), 'rightArm': R(-14, 0, 26), 'leftArm': R(30, 0, -24)},
    })
    out['player.fall'] = clip(1.0, {
        0.0: {'body': R(2), 'rightLeg': R(12, 0, 6), 'leftLeg': R(-6, 0, -6), 'rightArm': R(24, 0, 38), 'leftArm': R(20, 0, -40)},
        0.5: {'body': R(3), 'rightLeg': R(6, 0, 7), 'leftLeg': R(-2, 0, -7), 'rightArm': R(30, 0, 44), 'leftArm': R(26, 0, -46)},
        1.0: {'body': R(2), 'rightLeg': R(12, 0, 6), 'leftLeg': R(-6, 0, -6), 'rightArm': R(24, 0, 38), 'leftArm': R(20, 0, -40)},
    })
    out['player.land'] = clip(0.35, {
        0.0: {'body': R(-16), 'head': R(10), 'rightLeg': R(14, 0, 8), 'leftLeg': R(-10, 0, -8), 'rightArm': R(36, 0, 26), 'leftArm': R(32, 0, -26), 'root': P(0, -1.0, 0)},
        0.12: {'body': R(-20), 'head': R(12), 'rightLeg': R(16, 0, 9), 'leftLeg': R(-12, 0, -9), 'rightArm': R(42, 0, 30), 'leftArm': R(38, 0, -30), 'root': P(0, -1.2, 0)},
        0.35: {'body': R(0), 'head': R(0), 'rightLeg': R(0), 'leftLeg': R(0), 'rightArm': R(8, 0, 6), 'leftArm': R(8, 0, -6), 'root': P()},
    })
    out['player.land_heavy'] = clip(0.75, {
        0.0: {'body': R(-38), 'head': R(26), 'rightLeg': R(34, 0, 12), 'leftLeg': R(-40, 0, -10), 'rightArm': R(28, 0, 40), 'leftArm': R(64, 0, -24), 'root': P(0, -2.6, 0)},
        0.25: {'body': R(-36), 'head': R(24), 'rightLeg': R(34, 0, 12), 'leftLeg': R(-40, 0, -10), 'rightArm': R(26, 0, 44), 'leftArm': R(62, 0, -26), 'root': P(0, -2.6, 0)},
        0.55: {'body': R(-10), 'head': R(6), 'rightLeg': R(8, 0, 4), 'leftLeg': R(-8, 0, -4), 'rightArm': R(14, 0, 14), 'leftArm': R(18, 0, -12), 'root': P(0, -0.4, 0)},
        0.75: {'body': R(0), 'head': R(0), 'rightLeg': R(0), 'leftLeg': R(0), 'rightArm': R(6, 0, 6), 'leftArm': R(6, 0, -6), 'root': P()},
    })
    out['player.hurt'] = clip(0.45, {
        0.0: {'body': R(0), 'head': R(0), 'rightArm': R(10, 0, 6), 'leftArm': R(10, 0, -6), 'root': P()},
        0.06: {'body': R(16, -10, 4), 'head': R(22, 8, -6), 'rightArm': R(-18, 0, 34), 'leftArm': R(-12, 0, -38), 'root': P(0, 0.3, 1.4)},
        0.2: {'body': R(8, -5, 2), 'head': R(10, 4, -3), 'rightArm': R(2, 0, 20), 'leftArm': R(6, 0, -22), 'root': P(0, 0, 0.8)},
        0.45: {'body': R(0), 'head': R(0), 'rightArm': R(10, 0, 6), 'leftArm': R(10, 0, -6), 'root': P()},
    })

    # ----------------------------------------------------------------- execution (0.8 s): coil, leap, plunge to a knee, rise
    out['player.execute'] = clip(0.8, {
        0.0: {'body': R(-4), 'head': R(2), 'rightArm': R(30, 0, 10), 'leftArm': R(30, 0, -10), 'rightLeg': R(0), 'leftLeg': R(0), 'root': P()},
        0.1: {'body': R(-24, 20), 'head': R(16, -14), 'rightArm': R(166, -10, 20), 'leftArm': R(156, 20, -10),
              'rightLeg': R(-30, 0, 6), 'leftLeg': R(34, 0, -4), 'root': P(0, -1.8, 0)},
        0.22: {'body': R(-8, 10), 'head': R(4, -6), 'rightArm': R(188, -6, 14), 'leftArm': R(182, 12, -8),
               'rightLeg': R(30, 0, 4), 'leftLeg': R(64, 0, -4), 'root': P(0, 2.6, -1.5)},
        0.36: {'body': R(-50, -8), 'head': R(32, 6), 'rightArm': R(66, 10, 6), 'leftArm': R(74, -20, -6),
               'rightLeg': R(-56, 0, 8), 'leftLeg': R(74, 0, -6), 'root': P(0, -4.2, -1.0)},
        0.56: {'body': R(-46, -6), 'head': R(28, 4), 'rightArm': R(62, 8, 8), 'leftArm': R(70, -18, -8),
               'rightLeg': R(-54, 0, 8), 'leftLeg': R(72, 0, -6), 'root': P(0, -4.0, -1.0)},
        0.8: {'body': R(-6), 'head': R(2), 'rightArm': R(28, 0, 10), 'leftArm': R(28, 0, -10), 'rightLeg': R(0), 'leftLeg': R(0), 'root': P()},
    })

    # ----------------------------------------------------------------- dodges (0.45 s, the dash's 9 ticks)
    # forward: a tucked roll about the waist, not the feet: root rotation plus the offset that keeps the waist put
    keys = {}
    for k in range(9):
        t = k / 8.0
        e = t * t * (3 - 2 * t)
        ang = -360.0 * e
        a = math.radians(-ang)
        # the middle of the tucked body, 16 px up; rotating about the feet moves it, move it back (y up, z forward<0)
        cy, cz = 16.0, 0.0
        ry = cy * math.cos(a) - cz * math.sin(a)
        rz = cy * math.sin(a) + cz * math.cos(a)
        tuck = math.sin(math.pi * t)
        keys[round(0.45 * t, 3)] = {
            'root': {'r': (ang, 0, 0), 'p': (0, cy - ry - 2.0 * tuck, rz)},
            'body': R(-30 * tuck), 'head': R(-30 * tuck),
            'rightArm': R(40 * tuck, 0, 18 * tuck), 'leftArm': R(40 * tuck, 0, -18 * tuck),
            'rightLeg': R(70 * tuck, 0, 4), 'leftLeg': R(64 * tuck, 0, -4),
        }
    out['player.dodge.f'] = clip(0.45, keys, smooth=False)
    out['player.dodge.b'] = clip(0.45, {
        0.0: {'body': R(0), 'root': {'r': (0, 0, 0), 'p': (0, 0, 0)}, 'rightArm': R(10, 0, 8), 'leftArm': R(10, 0, -8), 'rightLeg': R(0), 'leftLeg': R(0)},
        0.1: {'body': R(14), 'head': R(-8), 'root': {'r': (14, 0, 0), 'p': (0, 1.2, 1)}, 'rightArm': R(40, 0, 30), 'leftArm': R(40, 0, -30), 'rightLeg': R(30), 'leftLeg': R(-6)},
        0.3: {'body': R(10), 'head': R(-6), 'root': {'r': (8, 0, 0), 'p': (0, 0.4, 0.6)}, 'rightArm': R(30, 0, 26), 'leftArm': R(30, 0, -26), 'rightLeg': R(14), 'leftLeg': R(-14)},
        0.45: {'body': R(-4), 'head': R(0), 'root': {'r': (0, 0, 0), 'p': (0, -0.6, 0)}, 'rightArm': R(14, 0, 10), 'leftArm': R(14, 0, -10), 'rightLeg': R(0), 'leftLeg': R(0)},
    })
    for d, sx in (('l', 1), ('r', -1)):
        out['player.dodge.' + d] = clip(0.45, {
            0.0: {'body': R(0), 'root': {'r': (0, 0, 0), 'p': (0, 0, 0)}, 'rightArm': R(10, 0, 8), 'leftArm': R(10, 0, -8), 'rightLeg': R(0, 0, 2), 'leftLeg': R(0, 0, -2)},
            0.1: {'body': R(-10, 0, 10 * sx), 'head': R(0, 0, -8 * sx), 'root': {'r': (0, 0, 22 * sx), 'p': (0, 1.0, 0)},
                  'rightArm': R(30, 0, 40 if sx < 0 else 12), 'leftArm': R(30, 0, -40 if sx > 0 else -12),
                  'rightLeg': R(0, 0, 26 if sx > 0 else -6), 'leftLeg': R(0, 0, -26 if sx < 0 else 6)},
            0.3: {'body': R(-8, 0, 6 * sx), 'head': R(0, 0, -5 * sx), 'root': {'r': (0, 0, 12 * sx), 'p': (0, 0.3, 0)},
                  'rightArm': R(24, 0, 28 if sx < 0 else 10), 'leftArm': R(24, 0, -28 if sx > 0 else -10),
                  'rightLeg': R(0, 0, 14 if sx > 0 else -2), 'leftLeg': R(0, 0, -14 if sx < 0 else 2)},
            0.45: {'body': R(-4), 'head': R(0), 'root': {'r': (0, 0, 0), 'p': (0, -0.5, 0)}, 'rightArm': R(12, 0, 8), 'leftArm': R(12, 0, -8), 'rightLeg': R(0, 0, 2), 'leftLeg': R(0, 0, -2)},
        })
    return out
