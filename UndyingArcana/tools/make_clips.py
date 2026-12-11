"""Writes the pilot mob attack clips as Bedrock animation JSON (rotations in degrees, positions in pixels).

Conventions (as in MobAnim): Java angle = (-x, -y, z). So for an arm, x = 90 is straight forward, 180 straight up,
negative x behind; z > 0 swings the right arm outward (left arm: z < 0). Body x < 0 leans forward (about the hip),
body y < 0 turns the right shoulder back (wind-up of a right-handed swing), y > 0 brings it through.
Root position z < 0 steps forward, y moves the whole body up.
"""
import json, os, sys

OUT = sys.argv[1]


def clip(length, keys, timeline=None, red=False, blend_in=None, smooth=True):
    """keys: {time: {bone: {'r': (x,y,z), 'p': (x,y,z)}}}; bones missing at a time are interpolated."""
    bones = {}
    for t in sorted(keys):
        for bone, ch in keys[t].items():
            for c, v in ch.items():
                chan = 'rotation' if c == 'r' else 'position'
                kv = {'post': [round(a, 2) for a in v]}
                if smooth:
                    kv['lerp_mode'] = 'catmullrom'
                bones.setdefault(bone, {}).setdefault(chan, {})['%.2f' % t] = kv
    a = {'animation_length': length, 'bones': bones}
    if timeline:
        a['timeline'] = {('%.2f' % t): v for t, v in timeline.items()}
    if red:
        a['ua_unparryable'] = True
    if blend_in is not None:
        a['ua_blend_in'] = blend_in
    return a


def R(x=0, y=0, z=0):
    return {'r': (x, y, z)}


def P(x=0, y=0, z=0):
    return {'p': (x, y, z)}


def RP(r, p):
    return {'r': r, 'p': p}


Z_ARMS = 82  # the zombie's arms-out rest
files = {}

# ------------------------------------------------------------------ biped (shared)
files['biped'] = {
    'biped.stagger': clip(1.5, {
        0.00: {'body': R(0), 'head': R(0), 'rightArm': R(30, 0, 10), 'leftArm': R(30, 0, -10), 'root': P()},
        0.15: {'body': R(26, 0, 4), 'head': R(28, 0, -8), 'rightArm': R(-25, 0, 38), 'leftArm': R(-20, 0, -42), 'root': P(0, 0, 4)},
        0.45: {'body': R(16, 6, -5), 'head': R(-10, 20, 10), 'rightArm': R(-5, 0, 28), 'leftArm': R(0, 0, -30), 'root': P(0, -1, 5)},
        0.80: {'body': R(-14, -6, 4), 'head': R(-25, -18, -6), 'rightArm': R(12, 0, 18), 'leftArm': R(8, 0, -20), 'root': P(0, -1.5, 4)},
        1.20: {'body': R(-4, 0, 0), 'head': R(-6, 0, 0), 'rightArm': R(10, 0, 6), 'leftArm': R(10, 0, -6), 'root': P(0, 0, 2)},
        1.50: {'body': R(0), 'head': R(0), 'rightArm': R(0), 'leftArm': R(0), 'root': P()},
    }),
}

# ------------------------------------------------------------------ zombies
files['zombie'] = {
    # the plain swipe every zombie without its own set uses
    'zombie.swipe': clip(1.05, {
        0.00: {'body': R(0, 0, 0), 'rightArm': R(Z_ARMS, 0, 0), 'leftArm': R(Z_ARMS, 0, 0)},
        0.40: {'body': R(8, -28, 0), 'rightArm': R(150, 10, 32), 'leftArm': R(70, 0, -8)},
        0.50: {'body': R(10, -32, 0), 'rightArm': R(158, 12, 36), 'leftArm': R(66, 0, -8)},
        0.58: {'body': R(-16, 30, 0), 'rightArm': R(38, -10, -18), 'leftArm': R(50, 0, -4), 'root': P(0, 0, -2.5)},
        0.75: {'body': R(-12, 24, 0), 'rightArm': R(30, -10, -16), 'leftArm': R(55, 0, -4), 'root': P(0, 0, -2.5)},
        1.05: {'body': R(0), 'rightArm': R(Z_ARMS, 0, 0), 'leftArm': R(Z_ARMS, 0, 0), 'root': P()},
    }, {0.55: 'hit'}),
    # Walker: both claws come down from overhead
    'zombie.walker.claw': clip(1.15, {
        0.00: {'body': R(0), 'head': R(0), 'rightArm': R(Z_ARMS, 0, 0), 'leftArm': R(Z_ARMS, 0, 0), 'root': P()},
        0.42: {'body': R(12, 0, 0), 'head': R(16, 0, 0), 'rightArm': R(160, 0, 22), 'leftArm': R(160, 0, -22), 'root': P(0, 0.5, 1)},
        0.55: {'body': R(15, 0, 0), 'head': R(18, 0, 0), 'rightArm': R(168, 0, 26), 'leftArm': R(166, 0, -26), 'root': P(0, 0.8, 1.2)},
        0.66: {'body': R(-26, 0, 0), 'head': R(-8, 0, 0), 'rightArm': R(40, 0, 6), 'leftArm': R(42, 0, -6), 'root': P(0, -1, -3.5)},
        0.85: {'body': R(-20, 0, 0), 'head': R(-4, 0, 0), 'rightArm': R(32, 0, 4), 'leftArm': R(34, 0, -4), 'root': P(0, -0.8, -3.5)},
        1.15: {'body': R(0), 'head': R(0), 'rightArm': R(Z_ARMS, 0, 0), 'leftArm': R(Z_ARMS, 0, 0), 'root': P()},
    }, {0.65: 'hit'}),
    # Walker, held: arms high, a long hold, then the drop (punishes early parries)
    'zombie.walker.overhead': clip(1.45, {
        0.00: {'body': R(0), 'head': R(0), 'rightArm': R(Z_ARMS, 0, 0), 'leftArm': R(Z_ARMS, 0, 0), 'root': P()},
        0.38: {'body': R(16, 0, 0), 'head': R(20, 0, 0), 'rightArm': R(172, 0, -8), 'leftArm': R(172, 0, 8), 'root': P(0, 1, 1.5)},
        0.62: {'body': R(18, 0, 3), 'head': R(22, 0, 4), 'rightArm': R(176, 0, -10), 'leftArm': R(174, 0, 10), 'root': P(0, 1.2, 1.5)},
        0.86: {'body': R(19, 0, -3), 'head': R(22, 0, -4), 'rightArm': R(178, 0, -10), 'leftArm': R(176, 0, 10), 'root': P(0, 1.3, 1.6)},
        0.96: {'body': R(-36, 0, 0), 'head': R(-12, 0, 0), 'rightArm': R(28, 0, -4), 'leftArm': R(28, 0, 4), 'root': P(0, -1.5, -4)},
        1.15: {'body': R(-30, 0, 0), 'head': R(-8, 0, 0), 'rightArm': R(22, 0, -2), 'leftArm': R(22, 0, 2), 'root': P(0, -1.2, -4)},
        1.45: {'body': R(0), 'head': R(0), 'rightArm': R(Z_ARMS, 0, 0), 'leftArm': R(Z_ARMS, 0, 0), 'root': P()},
    }, {0.95: 'hit'}),
    # Brute: the hammer of both fists, raised high and held
    'zombie.brute.smash': clip(1.85, {
        0.00: {'body': R(0), 'head': R(0), 'rightArm': R(40, 0, 10), 'leftArm': R(40, 0, -10), 'root': P()},
        0.55: {'body': R(20, 0, 0), 'head': R(22, 0, 0), 'rightArm': R(170, 0, -6), 'leftArm': R(170, 0, 6), 'root': P(0, 1.5, 2)},
        0.90: {'body': R(23, 0, 0), 'head': R(24, 0, 0), 'rightArm': R(176, 0, -8), 'leftArm': R(176, 0, 8), 'root': P(0, 2, 2.2)},
        1.01: {'body': R(-42, 0, 0), 'head': R(-14, 0, 0), 'rightArm': R(18, 0, -4), 'leftArm': R(18, 0, 4), 'root': P(0, -2.5, -4)},
        1.35: {'body': R(-38, 0, 0), 'head': R(-10, 0, 0), 'rightArm': R(14, 0, -3), 'leftArm': R(14, 0, 3), 'root': P(0, -2.2, -4)},
        1.85: {'body': R(0), 'head': R(0), 'rightArm': R(40, 0, 10), 'leftArm': R(40, 0, -10), 'root': P()},
    }, {1.0: 'hit'}),
    # Brute: a wide backhand from its right side across
    'zombie.brute.sweep': clip(1.5, {
        0.00: {'body': R(0), 'rightArm': R(40, 0, 10), 'leftArm': R(40, 0, -10), 'root': P()},
        0.55: {'body': R(6, -55, 0), 'rightArm': R(85, 0, 75), 'leftArm': R(35, 0, -15), 'root': P(0, 0, 1)},
        0.72: {'body': R(8, -60, 0), 'rightArm': R(88, 0, 80), 'leftArm': R(30, 0, -18), 'root': P(0, 0, 1)},
        0.86: {'body': R(-10, 58, 0), 'rightArm': R(92, 0, 15), 'leftArm': R(25, 0, -25), 'root': P(0, 0, -3)},
        1.10: {'body': R(-8, 50, 0), 'rightArm': R(80, 0, 8), 'leftArm': R(25, 0, -20), 'root': P(0, 0, -3)},
        1.50: {'body': R(0), 'rightArm': R(40, 0, 10), 'leftArm': R(40, 0, -10), 'root': P()},
    }, {0.85: 'hit'}),
    # Brute: crouch, arms wide, then a lunge to seize - red, cannot be parried
    'zombie.brute.grab': clip(1.65, {
        0.00: {'body': R(0), 'head': R(0), 'rightArm': R(40, 0, 10), 'leftArm': R(40, 0, -10), 'root': P()},
        0.50: {'body': R(-24, 0, 0), 'head': R(-14, 0, 0), 'rightArm': R(92, 0, 48), 'leftArm': R(92, 0, -48), 'root': P(0, -2.5, 1.5)},
        0.72: {'body': R(-28, 0, 0), 'head': R(-16, 0, 0), 'rightArm': R(96, 0, 55), 'leftArm': R(96, 0, -55), 'root': P(0, -3, 2)},
        0.92: {'body': R(-30, 0, 0), 'head': R(-18, 0, 0), 'rightArm': R(88, 0, 4), 'leftArm': R(88, 0, -4), 'root': P(0, -1.5, -11)},
        1.25: {'body': R(-20, 0, 0), 'head': R(-10, 0, 0), 'rightArm': R(80, 0, 2), 'leftArm': R(80, 0, -2), 'root': P(0, -1, -9)},
        1.65: {'body': R(0), 'head': R(0), 'rightArm': R(40, 0, 10), 'leftArm': R(40, 0, -10), 'root': P()},
    }, {0.90: 'hit_red'}),
}

# ------------------------------------------------------------------ the other zombie types (rest poses from ModelUAZombie.POSE)
RUN_R, RUN_L = R(-50, 0, 10), R(60, 0, -10)
CRW_R, CRW_L = R(110, 0, 15), R(60, 0, -15)
SCR_R, SCR_L = R(105, 0, 55), R(105, 0, -55)
SPT_R, SPT_L = R(40, 0, 10), R(20, 0, -15)
BLO_R, BLO_L = R(30, 0, 35), R(30, 0, -35)
ARM_R, ARM_L = R(85, 5, 0), R(70, -30, -10)
NEC_R, NEC_L = R(80, 0, 0), R(140, 0, -20)
files['zombie'].update({
    # Runner: right claw, left claw - quick, a glint each
    'zombie.runner.combo': clip(1.35, {
        0.00: {'body': R(0), 'rightArm': RUN_R, 'leftArm': RUN_L, 'root': P()},
        0.30: {'body': R(6, -32, 0), 'rightArm': R(150, 10, 32), 'leftArm': R(55, 0, -10), 'root': P(0, 0, 1)},
        0.38: {'body': R(8, -34, 0), 'rightArm': R(155, 10, 34), 'leftArm': R(55, 0, -10), 'root': P(0, 0, 1)},
        0.47: {'body': R(-14, 28, 0), 'rightArm': R(38, -10, -16), 'leftArm': R(60, 0, -6), 'root': P(0, 0, -3)},
        0.66: {'body': R(0, 34, 0), 'rightArm': R(50, 0, 0), 'leftArm': R(150, -10, -32), 'root': P(0, 0, -2)},
        0.78: {'body': R(2, 36, 0), 'rightArm': R(50, 0, 0), 'leftArm': R(155, -10, -34), 'root': P(0, 0, -2)},
        0.87: {'body': R(-14, -30, 0), 'rightArm': R(45, 0, 4), 'leftArm': R(38, 10, 16), 'root': P(0, 0, -5)},
        1.05: {'body': R(-8, -22, 0), 'rightArm': R(40, 0, 4), 'leftArm': R(34, 10, 12), 'root': P(0, 0, -4)},
        1.35: {'body': R(0), 'rightArm': RUN_R, 'leftArm': RUN_L, 'root': P()},
    }, {0.45: 'hit:0.7', 0.85: 'hit:0.8'}),
    # Runner: crouch, then a leap with both claws
    'zombie.runner.pounce': clip(1.3, {
        0.00: {'body': R(0), 'rightArm': RUN_R, 'leftArm': RUN_L, 'root': P()},
        0.35: {'body': R(-26, 0, 0), 'rightArm': R(-35, 0, 22), 'leftArm': R(-35, 0, -22), 'root': P(0, -3, 2)},
        0.45: {'body': R(-28, 0, 0), 'rightArm': R(-40, 0, 24), 'leftArm': R(-40, 0, -24), 'root': P(0, -3.5, 2.5)},
        0.55: {'body': R(-30, 0, 0), 'rightArm': R(165, 0, 14), 'leftArm': R(165, 0, -14), 'root': P(0, 3, -7)},
        0.63: {'body': R(-34, 0, 0), 'rightArm': R(60, 0, 8), 'leftArm': R(60, 0, -8), 'root': P(0, -1, -9)},
        0.90: {'body': R(-20, 0, 0), 'rightArm': R(45, 0, 6), 'leftArm': R(45, 0, -6), 'root': P(0, -1, -8)},
        1.30: {'body': R(0), 'rightArm': RUN_R, 'leftArm': RUN_L, 'root': P()},
    }, {0.60: 'hit'}),
    # Crawler: rears up on its arms, then drops on you jaws first
    'zombie.crawler.bite': clip(1.0, {
        0.00: {'body': R(0), 'rightArm': CRW_R, 'leftArm': CRW_L, 'root': P()},
        0.30: {'body': R(26, 0, 0), 'rightArm': R(150, 0, 26), 'leftArm': R(150, 0, -26), 'root': P(0, 0, 2)},
        0.38: {'body': R(28, 0, 0), 'rightArm': R(155, 0, 28), 'leftArm': R(155, 0, -28), 'root': P(0, 0, 2.5)},
        0.46: {'body': R(-6, 0, 0), 'rightArm': R(78, 0, 10), 'leftArm': R(78, 0, -10), 'root': P(0, 0, -7)},
        0.70: {'body': R(-4, 0, 0), 'rightArm': R(85, 0, 12), 'leftArm': R(85, 0, -12), 'root': P(0, 0, -6)},
        1.00: {'body': R(0), 'rightArm': CRW_R, 'leftArm': CRW_L, 'root': P()},
    }, {0.45: 'hit'}),
    # Screamer: draws both arms back and shoves you away
    'zombie.screamer.shove': clip(1.1, {
        0.00: {'body': R(0), 'rightArm': SCR_R, 'leftArm': SCR_L, 'root': P()},
        0.38: {'body': R(14, 0, 0), 'rightArm': R(35, 0, 28), 'leftArm': R(35, 0, -28), 'root': P(0, 0, 2)},
        0.46: {'body': R(15, 0, 0), 'rightArm': R(32, 0, 30), 'leftArm': R(32, 0, -30), 'root': P(0, 0, 2)},
        0.55: {'body': R(-20, 0, 0), 'rightArm': R(92, 0, -6), 'leftArm': R(92, 0, 6), 'root': P(0, 0, -4)},
        0.78: {'body': R(-16, 0, 0), 'rightArm': R(90, 0, -4), 'leftArm': R(90, 0, 4), 'root': P(0, 0, -4)},
        1.10: {'body': R(0), 'rightArm': SCR_R, 'leftArm': SCR_L, 'root': P()},
    }, {0.52: 'hit'}),
    # Spitter: a single raking claw
    'zombie.spitter.claw': clip(1.05, {
        0.00: {'body': R(0), 'rightArm': SPT_R, 'leftArm': SPT_L, 'root': P()},
        0.40: {'body': R(8, -30, 0), 'rightArm': R(152, 10, 32), 'leftArm': R(25, 0, -15), 'root': P(0, 0, 1)},
        0.50: {'body': R(10, -33, 0), 'rightArm': R(158, 12, 35), 'leftArm': R(25, 0, -15), 'root': P(0, 0, 1)},
        0.58: {'body': R(-16, 30, 0), 'rightArm': R(36, -10, -18), 'leftArm': R(20, 0, -10), 'root': P(0, 0, -2.5)},
        0.76: {'body': R(-12, 24, 0), 'rightArm': R(30, -10, -16), 'leftArm': R(20, 0, -10), 'root': P(0, 0, -2.5)},
        1.05: {'body': R(0), 'rightArm': SPT_R, 'leftArm': SPT_L, 'root': P()},
    }, {0.55: 'hit'}),
    # Bloater: leans far back, holds, then rams its belly into you
    'zombie.bloater.ram': clip(1.6, {
        0.00: {'body': R(0), 'rightArm': BLO_R, 'leftArm': BLO_L, 'root': P()},
        0.50: {'body': R(24, 0, 0), 'rightArm': R(-15, 0, 48), 'leftArm': R(-15, 0, -48), 'root': P(0, 0.5, 3)},
        0.85: {'body': R(26, 0, 0), 'rightArm': R(-20, 0, 52), 'leftArm': R(-20, 0, -52), 'root': P(0, 0.8, 3.5)},
        0.96: {'body': R(-24, 0, 0), 'rightArm': R(55, 0, 55), 'leftArm': R(55, 0, -55), 'root': P(0, -1, -7)},
        1.20: {'body': R(-20, 0, 0), 'rightArm': R(50, 0, 50), 'leftArm': R(50, 0, -50), 'root': P(0, -1, -6.5)},
        1.60: {'body': R(0), 'rightArm': BLO_R, 'leftArm': BLO_L, 'root': P()},
    }, {0.95: 'hit'}),
    # Armored: the right fist raised over the shield, held, then the chop
    'zombie.armored.chop': clip(1.5, {
        0.00: {'body': R(0), 'rightArm': ARM_R, 'leftArm': ARM_L, 'root': P()},
        0.50: {'body': R(10, -18, 0), 'rightArm': R(172, 0, -4), 'leftArm': R(80, -35, -8), 'root': P(0, 0.5, 1.5)},
        0.80: {'body': R(12, -20, 0), 'rightArm': R(176, 0, -6), 'leftArm': R(82, -35, -8), 'root': P(0, 0.6, 1.6)},
        0.91: {'body': R(-30, 12, 0), 'rightArm': R(30, 0, -2), 'leftArm': R(60, -25, -10), 'root': P(0, -1, -3.5)},
        1.15: {'body': R(-26, 10, 0), 'rightArm': R(26, 0, -2), 'leftArm': R(60, -25, -10), 'root': P(0, -1, -3.5)},
        1.50: {'body': R(0), 'rightArm': ARM_R, 'leftArm': ARM_L, 'root': P()},
    }, {0.90: 'hit'}),
    # Armored: turns and drives the shield into you
    'zombie.armored.bash': clip(1.1, {
        0.00: {'body': R(0), 'rightArm': ARM_R, 'leftArm': ARM_L, 'root': P()},
        0.40: {'body': R(4, 38, 0), 'rightArm': R(40, 0, 10), 'leftArm': R(40, -5, -12), 'root': P(0, -1, 2)},
        0.50: {'body': R(6, 42, 0), 'rightArm': R(38, 0, 12), 'leftArm': R(38, -5, -12), 'root': P(0, -1, 2.5)},
        0.58: {'body': R(-14, -30, 0), 'rightArm': R(30, 0, 8), 'leftArm': R(95, 5, -4), 'root': P(0, 0, -6)},
        0.80: {'body': R(-10, -24, 0), 'rightArm': R(35, 0, 8), 'leftArm': R(90, 8, -4), 'root': P(0, 0, -5)},
        1.10: {'body': R(0), 'rightArm': ARM_R, 'leftArm': ARM_L, 'root': P()},
    }, {0.55: 'hit'}),
    # Necromancer: raises its staff high, then brings it down on you
    'zombie.necro.swat': clip(1.2, {
        0.00: {'body': R(0), 'rightArm': NEC_R, 'leftArm': NEC_L, 'root': P()},
        0.45: {'body': R(12, -10, 0), 'rightArm': R(172, 0, 18), 'leftArm': R(120, 0, -30), 'root': P(0, 0.5, 1.5)},
        0.55: {'body': R(14, -12, 0), 'rightArm': R(176, 0, 20), 'leftArm': R(118, 0, -30), 'root': P(0, 0.6, 1.5)},
        0.64: {'body': R(-24, 6, 0), 'rightArm': R(8, 0, -4), 'leftArm': R(100, 0, -20), 'root': P(0, -1, -3)},
        0.88: {'body': R(-20, 4, 0), 'rightArm': R(12, 0, -4), 'leftArm': R(105, 0, -20), 'root': P(0, -1, -3)},
        1.20: {'body': R(0), 'rightArm': NEC_R, 'leftArm': NEC_L, 'root': P()},
    }, {0.60: 'hit'}),
})

# ------------------------------------------------------------------ humans (cultists, mages, bandits, skeletons)
files['human'] = {
    'human.slash': clip(1.05, {
        0.00: {'body': R(0), 'rightArm': R(20, 0, 0), 'leftArm': R(0), 'root': P()},
        0.42: {'body': R(6, -35, 0), 'rightArm': R(150, 8, 32), 'leftArm': R(40, 0, -18), 'root': P(0, 0, 1)},
        0.52: {'body': R(8, -38, 0), 'rightArm': R(156, 10, 36), 'leftArm': R(42, 0, -20), 'root': P(0, 0, 1)},
        0.62: {'body': R(-16, 36, 0), 'rightArm': R(50, -10, -26), 'leftArm': R(25, 0, -8), 'root': P(0, 0, -2.5)},
        0.80: {'body': R(-12, 30, 0), 'rightArm': R(44, -10, -22), 'leftArm': R(20, 0, -6), 'root': P(0, 0, -2.5)},
        1.05: {'body': R(0), 'rightArm': R(20, 0, 0), 'leftArm': R(0), 'root': P()},
    }, {0.60: 'hit'}),
    # Legionary: a diagonal cut over the shield
    'human.legion.slash': clip(1.15, {
        0.00: {'body': R(0), 'rightArm': R(20, 0, 0), 'leftArm': R(55, 20, -10), 'root': P()},
        0.48: {'body': R(8, -30, 0), 'rightArm': R(165, 0, 18), 'leftArm': R(70, 28, -6), 'root': P(0, 0, 1)},
        0.58: {'body': R(10, -32, 0), 'rightArm': R(170, 0, 20), 'leftArm': R(72, 28, -6), 'root': P(0, 0, 1)},
        0.68: {'body': R(-20, 30, 0), 'rightArm': R(35, -15, -20), 'leftArm': R(60, 25, -10), 'root': P(0, 0, -3)},
        0.88: {'body': R(-15, 24, 0), 'rightArm': R(30, -12, -18), 'leftArm': R(58, 22, -10), 'root': P(0, 0, -3)},
        1.15: {'body': R(0), 'rightArm': R(20, 0, 0), 'leftArm': R(55, 20, -10), 'root': P()},
    }, {0.65: 'hit'}),
    # Legionary: drives the shield into you
    'human.legion.bash': clip(1.05, {
        0.00: {'body': R(0), 'rightArm': R(20, 0, 0), 'leftArm': R(55, 20, -10), 'root': P()},
        0.40: {'body': R(4, 38, 0), 'rightArm': R(10, 0, 10), 'leftArm': R(40, 10, -10), 'root': P(0, -1, 2)},
        0.50: {'body': R(6, 42, 0), 'rightArm': R(8, 0, 12), 'leftArm': R(38, 8, -10), 'root': P(0, -1, 2.5)},
        0.58: {'body': R(-14, -30, 0), 'rightArm': R(-10, 0, 8), 'leftArm': R(95, 5, -4), 'root': P(0, 0, -6)},
        0.78: {'body': R(-10, -24, 0), 'rightArm': R(-5, 0, 8), 'leftArm': R(90, 8, -4), 'root': P(0, 0, -5)},
        1.05: {'body': R(0), 'rightArm': R(20, 0, 0), 'leftArm': R(55, 20, -10), 'root': P()},
    }, {0.55: 'hit'}),
    # Bandit thug: forehand then backhand, each with its own glint
    'human.thug.combo': clip(1.65, {
        0.00: {'body': R(0), 'rightArm': R(20, 0, 0), 'leftArm': R(0), 'root': P()},
        0.38: {'body': R(6, -34, 0), 'rightArm': R(148, 8, 34), 'leftArm': R(35, 0, -15), 'root': P(0, 0, 1)},
        0.48: {'body': R(8, -36, 0), 'rightArm': R(152, 10, 36), 'leftArm': R(36, 0, -16), 'root': P(0, 0, 1)},
        0.57: {'body': R(-14, 34, 0), 'rightArm': R(62, -10, -32), 'leftArm': R(25, 0, -8), 'root': P(0, 0, -2.5)},
        0.80: {'body': R(-4, 42, 0), 'rightArm': R(110, -6, -42), 'leftArm': R(20, 0, -8), 'root': P(0, 0, -2.5)},
        0.92: {'body': R(-2, 45, 0), 'rightArm': R(115, -6, -46), 'leftArm': R(20, 0, -8), 'root': P(0, 0, -2.5)},
        1.02: {'body': R(-14, -36, 0), 'rightArm': R(72, 8, 44), 'leftArm': R(30, 0, -10), 'root': P(0, 0, -5)},
        1.25: {'body': R(-10, -30, 0), 'rightArm': R(60, 6, 36), 'leftArm': R(25, 0, -8), 'root': P(0, 0, -5)},
        1.65: {'body': R(0), 'rightArm': R(20, 0, 0), 'leftArm': R(0), 'root': P()},
    }, {0.55: 'hit:0.7', 1.00: 'hit:0.8'}),
}

# ------------------------------------------------------------------ more humans (faction mobs and bandits)
H_R, H_L = R(20, 0, 0), R(0)
SH_L = R(55, 20, -10)
files['human'].update({
    # Cultist: two quick dagger thrusts
    'human.cultist.stab': clip(1.35, {
        0.00: {'body': R(0), 'rightArm': H_R, 'leftArm': H_L, 'root': P()},
        0.30: {'body': R(4, -28, 0), 'rightArm': R(-30, 10, 10), 'leftArm': R(30, 0, -15), 'root': P(0, 0, 1)},
        0.38: {'body': R(5, -30, 0), 'rightArm': R(-35, 10, 12), 'leftArm': R(30, 0, -15), 'root': P(0, 0, 1)},
        0.46: {'body': R(-14, 18, 0), 'rightArm': R(25, -5, -4), 'leftArm': R(20, 0, -10), 'root': P(0, 0, -3.5)},
        0.62: {'body': R(2, -26, 0), 'rightArm': R(-30, 10, 10), 'leftArm': R(30, 0, -15), 'root': P(0, 0, -1)},
        0.76: {'body': R(4, -30, 0), 'rightArm': R(-35, 10, 12), 'leftArm': R(30, 0, -15), 'root': P(0, 0, -1)},
        0.86: {'body': R(-16, 20, 0), 'rightArm': R(28, -5, -4), 'leftArm': R(20, 0, -10), 'root': P(0, 0, -5)},
        1.05: {'body': R(-10, 14, 0), 'rightArm': R(22, -4, -4), 'leftArm': R(20, 0, -10), 'root': P(0, 0, -4)},
        1.35: {'body': R(0), 'rightArm': H_R, 'leftArm': H_L, 'root': P()},
    }, {0.45: 'hit:0.7', 0.85: 'hit:0.8'}),
    # Priest, rogue mage: the rod raised high, brought down
    'human.staff.smash': clip(1.2, {
        0.00: {'body': R(0), 'rightArm': H_R, 'leftArm': H_L, 'root': P()},
        0.45: {'body': R(12, -10, 0), 'rightArm': R(172, 0, 18), 'leftArm': R(35, 0, -22), 'root': P(0, 0.5, 1.5)},
        0.55: {'body': R(14, -12, 0), 'rightArm': R(176, 0, 20), 'leftArm': R(35, 0, -22), 'root': P(0, 0.6, 1.5)},
        0.64: {'body': R(-24, 6, 0), 'rightArm': R(8, 0, -4), 'leftArm': R(20, 0, -12), 'root': P(0, -1, -3)},
        0.88: {'body': R(-20, 4, 0), 'rightArm': R(12, 0, -4), 'leftArm': R(20, 0, -12), 'root': P(0, -1, -3)},
        1.20: {'body': R(0), 'rightArm': H_R, 'leftArm': H_L, 'root': P()},
    }, {0.60: 'hit'}),
    # archers pressed close: lean back, chamber the knee, front kick
    'human.kick': clip(1.0, {
        0.00: {'body': R(0), 'rightArm': H_R, 'leftArm': H_L, 'rightLeg': R(0), 'root': P()},
        0.32: {'body': R(12, 0, 0), 'rightArm': R(30, 0, 18), 'leftArm': R(40, 0, -22), 'rightLeg': R(60, 0, 0), 'root': P(0, 0, 1)},
        0.40: {'body': R(13, 0, 0), 'rightArm': R(30, 0, 18), 'leftArm': R(42, 0, -22), 'rightLeg': R(64, 0, 0), 'root': P(0, 0, 1)},
        0.48: {'body': R(16, 0, 0), 'rightArm': R(20, 0, 22), 'leftArm': R(30, 0, -26), 'rightLeg': R(95, 0, 0), 'root': P(0, 0, -3)},
        0.68: {'body': R(12, 0, 0), 'rightArm': R(20, 0, 18), 'leftArm': R(30, 0, -22), 'rightLeg': R(78, 0, 0), 'root': P(0, 0, -2.5)},
        1.00: {'body': R(0), 'rightArm': H_R, 'leftArm': H_L, 'rightLeg': R(0), 'root': P()},
    }, {0.45: 'hit'}),
    # Standard-Bearer: the weapon drawn far back on the right, held, then a wide sweep
    'human.bearer.sweep': clip(1.6, {
        0.00: {'body': R(0), 'rightArm': H_R, 'leftArm': SH_L, 'root': P()},
        0.60: {'body': R(6, -58, 0), 'rightArm': R(88, 0, 78), 'leftArm': R(60, 25, -10), 'root': P(0, 0, 1)},
        0.90: {'body': R(8, -62, 0), 'rightArm': R(90, 0, 82), 'leftArm': R(62, 25, -10), 'root': P(0, 0, 1.2)},
        1.03: {'body': R(-10, 55, 0), 'rightArm': R(95, 0, -60), 'leftArm': R(40, 15, -20), 'root': P(0, 0, -3)},
        1.25: {'body': R(-8, 48, 0), 'rightArm': R(85, 0, -50), 'leftArm': R(40, 15, -20), 'root': P(0, 0, -3)},
        1.60: {'body': R(0), 'rightArm': H_R, 'leftArm': SH_L, 'root': P()},
    }, {1.00: 'hit'}),
    # Bandit brute: the axe over its head in both hands, held, then the cleave
    'human.bandit.cleave': clip(1.7, {
        0.00: {'body': R(0), 'rightArm': H_R, 'leftArm': H_L, 'root': P()},
        0.55: {'body': R(14, -8, 0), 'rightArm': R(174, 0, 8), 'leftArm': R(160, 0, -14), 'root': P(0, 1, 2)},
        0.88: {'body': R(16, -9, 0), 'rightArm': R(178, 0, 10), 'leftArm': R(164, 0, -14), 'root': P(0, 1.2, 2.2)},
        0.99: {'body': R(-34, 4, 0), 'rightArm': R(6, 0, -6), 'leftArm': R(14, 0, 8), 'root': P(0, -1.5, -4)},
        1.30: {'body': R(-30, 4, 0), 'rightArm': R(10, 0, -6), 'leftArm': R(18, 0, 8), 'root': P(0, -1.2, -4)},
        1.70: {'body': R(0), 'rightArm': H_R, 'leftArm': H_L, 'root': P()},
    }, {0.95: 'hit'}),
    # Bandit chief: cut, backhand, then a thrust behind the shield
    'human.chief.combo': clip(1.95, {
        0.00: {'body': R(0), 'rightArm': H_R, 'leftArm': SH_L, 'root': P()},
        0.32: {'body': R(6, -34, 0), 'rightArm': R(148, 8, 34), 'leftArm': R(60, 20, -10), 'root': P(0, 0, 1)},
        0.40: {'body': R(8, -36, 0), 'rightArm': R(152, 10, 36), 'leftArm': R(60, 20, -10), 'root': P(0, 0, 1)},
        0.48: {'body': R(-14, 34, 0), 'rightArm': R(62, -10, -32), 'leftArm': R(50, 20, -10), 'root': P(0, 0, -2.5)},
        0.70: {'body': R(-4, 42, 0), 'rightArm': R(112, -6, -44), 'leftArm': R(50, 20, -10), 'root': P(0, 0, -2.5)},
        0.80: {'body': R(-2, 45, 0), 'rightArm': R(115, -6, -46), 'leftArm': R(50, 20, -10), 'root': P(0, 0, -2.5)},
        0.88: {'body': R(-14, -36, 0), 'rightArm': R(72, 8, 44), 'leftArm': R(55, 20, -10), 'root': P(0, 0, -4.5)},
        1.10: {'body': R(2, -22, 0), 'rightArm': R(-30, 10, 10), 'leftArm': R(60, 22, -10), 'root': P(0, 0, -3)},
        1.22: {'body': R(4, -25, 0), 'rightArm': R(-35, 10, 12), 'leftArm': R(60, 22, -10), 'root': P(0, 0, -3)},
        1.32: {'body': R(-18, 14, 0), 'rightArm': R(25, -5, -4), 'leftArm': R(50, 20, -10), 'root': P(0, 0, -8)},
        1.55: {'body': R(-12, 10, 0), 'rightArm': R(22, -4, -4), 'leftArm': R(50, 20, -10), 'root': P(0, 0, -7)},
        1.95: {'body': R(0), 'rightArm': H_R, 'leftArm': SH_L, 'root': P()},
    }, {0.45: 'hit:0.6', 0.85: 'hit:0.7', 1.30: 'hit'}),
})

# ------------------------------------------------------------------ beasts (boar = pig body, spider, burrower = silverfish)
SPL7, SPL8, SPL5, SPL6 = R(0, 45, -45), R(0, -45, 45), R(0, 22.5, -33), R(0, -22.5, 33)
files['beast'] = {
    # Mutant Boar's charge: paws the ground, head down - red; then the run (AICharge moves it)
    'boar.charge': clip(1.7, {
        0.00: {'root': RP((0, 0, 0), (0, 0, 0)), 'head': R(0)},
        0.15: {'root': RP((6, 0, 0), (0, 1, 1)), 'head': R(-10)},
        0.30: {'root': RP((-6, 0, 0), (0, 0, 1.5)), 'head': R(-25)},
        0.45: {'root': RP((6, 0, 0), (0, 1, 1.5)), 'head': R(-15)},
        0.60: {'root': RP((-10, 0, 0), (0, 0, 2)), 'head': R(-35)},
        0.70: {'root': RP((-12, 0, 0), (0, 0, 0)), 'head': R(-40)},
        1.60: {'root': RP((-12, 0, 0), (0, 0, 0)), 'head': R(-40)},
        1.70: {'root': RP((0, 0, 0), (0, 0, 0)), 'head': R(0)},
    }, {0.70: 'hit_red'}),
    # Boar up close: head low, then a goring toss
    'boar.gore': clip(1.1, {
        0.00: {'root': RP((0, 0, 0), (0, 0, 0)), 'head': R(0)},
        0.40: {'root': RP((-10, 0, 0), (0, 0, 2)), 'head': R(-38)},
        0.50: {'root': RP((-12, 0, 0), (0, 0, 2.2)), 'head': R(-40)},
        0.58: {'root': RP((10, 0, 0), (0, 0, -4)), 'head': R(28)},
        0.80: {'root': RP((6, 0, 0), (0, 0, -3)), 'head': R(18)},
        1.10: {'root': RP((0, 0, 0), (0, 0, 0)), 'head': R(0)},
    }, {0.55: 'hit'}),
    # Spider: rears up, front legs high, then leaps on you
    'spider.pounce': clip(1.25, {
        0.00: {'root': RP((0, 0, 0), (0, 0, 0)), 'frontLegR': SPL7, 'frontLegL': SPL8, 'midLegR': SPL5, 'midLegL': SPL6},
        0.35: {'root': RP((16, 0, 0), (0, 0, 2)), 'frontLegR': R(0, 60, 28), 'frontLegL': R(0, -60, -28), 'midLegR': R(0, 30, 5), 'midLegL': R(0, -30, -5)},
        0.45: {'root': RP((18, 0, 0), (0, 0, 2.5)), 'frontLegR': R(0, 62, 32), 'frontLegL': R(0, -62, -32), 'midLegR': R(0, 30, 8), 'midLegL': R(0, -30, -8)},
        0.55: {'root': RP((-10, 0, 0), (0, 4, -8)), 'frontLegR': R(0, 70, -5), 'frontLegL': R(0, -70, 5), 'midLegR': SPL5, 'midLegL': SPL6},
        0.65: {'root': RP((-6, 0, 0), (0, 0, -9)), 'frontLegR': R(0, 50, -45), 'frontLegL': R(0, -50, 45), 'midLegR': SPL5, 'midLegL': SPL6},
        0.95: {'root': RP((-4, 0, 0), (0, 0, -8)), 'frontLegR': SPL7, 'frontLegL': SPL8, 'midLegR': SPL5, 'midLegL': SPL6},
        1.25: {'root': RP((0, 0, 0), (0, 0, 0)), 'frontLegR': SPL7, 'frontLegL': SPL8, 'midLegR': SPL5, 'midLegL': SPL6},
    }, {0.60: 'hit'}),
    # Spider up close: front legs up, then a quick bite
    'spider.bite': clip(0.95, {
        0.00: {'root': RP((0, 0, 0), (0, 0, 0)), 'head': R(0), 'frontLegR': SPL7, 'frontLegL': SPL8},
        0.30: {'root': RP((10, 0, 0), (0, 0, 1.5)), 'head': R(12), 'frontLegR': R(0, 55, 15), 'frontLegL': R(0, -55, -15)},
        0.38: {'root': RP((11, 0, 0), (0, 0, 1.8)), 'head': R(14), 'frontLegR': R(0, 56, 18), 'frontLegL': R(0, -56, -18)},
        0.46: {'root': RP((-10, 0, 0), (0, 0, -4)), 'head': R(-22), 'frontLegR': R(0, 50, -40), 'frontLegL': R(0, -50, 40)},
        0.65: {'root': RP((-6, 0, 0), (0, 0, -3)), 'head': R(-14), 'frontLegR': SPL7, 'frontLegL': SPL8},
        0.95: {'root': RP((0, 0, 0), (0, 0, 0)), 'head': R(0), 'frontLegR': SPL7, 'frontLegL': SPL8},
    }, {0.45: 'hit'}),
    # Deep Burrower: rears its head off the ground, then lunges
    'burrower.lunge': clip(1.2, {
        0.00: {'root': RP((0, 0, 0), (0, 0, 0))},
        0.40: {'root': RP((20, 0, 0), (0, 0, 3))},
        0.50: {'root': RP((24, 0, 0), (0, 0.5, 3.5))},
        0.58: {'root': RP((-12, 0, 0), (0, 1, -6))},
        0.68: {'root': RP((-4, 0, 0), (0, 0, -6.5))},
        0.90: {'root': RP((-2, 0, 0), (0, 0, -5))},
        1.20: {'root': RP((0, 0, 0), (0, 0, 0))},
    }, {0.60: 'hit'}),
}

# ------------------------------------------------------------------ Bone Colossus
files['boss_colossus'] = {
    # its plain melee: a two-handed diagonal cleave
    'boss.colossus.cleave': clip(1.35, {
        0.00: {'body': R(0), 'rightArm': R(30, 0, 10), 'leftArm': R(30, 0, -10), 'root': P()},
        0.55: {'body': R(10, -45, 0), 'rightArm': R(160, 0, 22), 'leftArm': R(158, 0, -2), 'root': P(0, 0.5, 1.5)},
        0.66: {'body': R(12, -48, 0), 'rightArm': R(165, 0, 24), 'leftArm': R(162, 0, -2), 'root': P(0, 0.6, 1.5)},
        0.77: {'body': R(-26, 40, 0), 'rightArm': R(40, 0, -8), 'leftArm': R(40, 0, -26), 'root': P(0, -1, -4)},
        1.00: {'body': R(-22, 34, 0), 'rightArm': R(34, 0, -6), 'leftArm': R(34, 0, -22), 'root': P(0, -1, -4)},
        1.35: {'body': R(0), 'rightArm': R(30, 0, 10), 'leftArm': R(30, 0, -10), 'root': P()},
    }, {0.75: 'hit'}),
    # the bone-line slam: red, it splits the ground; stays down for the aftershock
    'boss.colossus.slam': clip(1.55, {
        0.00: {'body': R(0), 'head': R(0), 'rightArm': R(30, 0, 10), 'leftArm': R(30, 0, -10), 'root': P()},
        0.55: {'body': R(16, 0, 0), 'head': R(18, 0, 0), 'rightArm': R(174, 0, -6), 'leftArm': R(174, 0, 6), 'root': P(0, 2.5, 1.5)},
        0.65: {'body': R(18, 0, 0), 'head': R(20, 0, 0), 'rightArm': R(178, 0, -8), 'leftArm': R(178, 0, 8), 'root': P(0, 3, 1.5)},
        0.76: {'body': R(-46, 0, 0), 'head': R(-14, 0, 0), 'rightArm': R(14, 0, -4), 'leftArm': R(14, 0, 4), 'root': P(0, -3.5, -3)},
        1.25: {'body': R(-40, 0, 0), 'head': R(-10, 0, 0), 'rightArm': R(10, 0, -3), 'leftArm': R(10, 0, 3), 'root': P(0, -3, -3)},
        1.55: {'body': R(0), 'head': R(0), 'rightArm': R(30, 0, 10), 'leftArm': R(30, 0, -10), 'root': P()},
    }, {0.75: 'hit_red'}),
}

# ------------------------------------------------------------------ bosses: move states, stretched over each state's time
# 1 raise (gold wind-up), 2 slash, 3 channel (red), 4 slam, 6 crouch before a charge (red), 7 lunge,
# 8 sweep, 9 gather before a leap (red), 10 sky cast (red). Wind-ups end in their loaded pose; strikes hit
# at ~12-15% and are back at rest by the end. Clip length 1 s = the whole state, however long it runs.
def mir(r):
    x, y, z = r['r']
    return R(x, -y, -z)


def sc(r, k):
    x, y, z = r['r']
    return R(x * k, y * k, z * k)


def boss_states(style):
    heavy, caster, agile = style == 'heavy', style == 'caster', style == 'agile'
    amp = 1.15 if heavy else (1.25 if agile else 1.0)
    low = -1.5 if agile else 0.0
    if caster:
        rest_r, rest_l = R(40, 0, 12), R(30, 0, -14)
    elif heavy:
        rest_r, rest_l = R(25, 0, 14), R(25, 0, -14)
    else:
        rest_r, rest_l = R(35, 0, 8), R(10, 0, -10)

    def two(r, l):
        # heavy styles swing with both hands: the left arm follows the right
        return (r, mir(r)) if heavy else (r, l)

    def windup(load, load2=None, rise=0.45):
        load2 = load2 or load
        return {0.00: {'body': R(0), 'rightArm': rest_r, 'leftArm': rest_l, 'root': P(0, low, 0)}, rise: load, 1.00: load2}

    def strike(start, impact, at=0.14, hold=0.45):
        rest = {'body': R(0), 'rightArm': rest_r, 'leftArm': rest_l, 'rightLeg': R(0), 'leftLeg': R(0), 'root': P(0, low, 0)}
        return {0.00: start, at: impact, hold: impact, 1.00: rest}

    s = {}
    # 1 raise
    if caster:
        r1, l1 = R(170, 0, 20), R(60, 0, -40)
        b1 = R(8, -15, 0)
    else:
        r1, l1 = two(R(165, 10, 28 if not heavy else 14), R(40, 0, -20))
        b1 = sc(R(8, -32, 0), amp)
    load1 = {'body': b1, 'rightArm': r1, 'leftArm': l1, 'root': P(0, low + (1.5 if heavy else 0.5), 1.5)}
    tens1 = dict(load1, body=sc(b1, 1.08), rightArm=R(r1['r'][0] + 6, r1['r'][1], r1['r'][2]))
    s['s1'] = windup(load1, tens1)
    # 2 slash (from the raise)
    if caster:
        hit2 = {'body': R(-14, 10, 0), 'rightArm': R(98, -5, -4), 'leftArm': R(30, 0, -20), 'root': P(0, low, -2.5)}
    else:
        r2, l2 = two(R(45, -12, -28 if not heavy else -10), R(20, 0, -10))
        hit2 = {'body': sc(R(-16, 36, 0), amp), 'rightArm': r2, 'leftArm': l2, 'root': P(0, low - (1 if heavy else 0), -3 * amp)}
    s['s2'] = strike(tens1, hit2, at=0.10 if agile else 0.14)
    # 3 channel
    if caster:
        a3, a3b = {'body': R(10, 0, 0), 'rightArm': R(150, 0, 55), 'leftArm': R(150, 0, -55), 'root': P(0, 2, 0)}, \
                  {'body': R(12, 0, 0), 'rightArm': R(156, 0, 60), 'leftArm': R(156, 0, -60), 'root': P(0, 2.5, 0)}
    elif heavy:
        a3, a3b = {'body': R(-12, 0, 0), 'rightArm': R(120, 0, 45), 'leftArm': R(120, 0, -45), 'root': P(0, -1, 0)}, \
                  {'body': R(-14, 0, 0), 'rightArm': R(126, 0, 50), 'leftArm': R(126, 0, -50), 'root': P(0, -1.5, 0)}
    else:
        a3, a3b = {'body': R(-8, -10, 0), 'rightArm': R(110, 0, 20), 'leftArm': R(130, 0, -35), 'root': P(0, low, 0.5)}, \
                  {'body': R(-10, -12, 0), 'rightArm': R(116, 0, 24), 'leftArm': R(136, 0, -38), 'root': P(0, low, 0.5)}
    s['s3'] = windup(a3, a3b, rise=0.35)
    # 4 slam
    r4, l4 = R(18, 0, -6), R(18, 0, 6)
    hit4 = {'body': sc(R(-34, 0, 0), amp), 'rightArm': r4, 'leftArm': l4, 'root': P(0, low - 2 * amp, -3)}
    start4 = {'body': R(14, 0, 0), 'rightArm': R(170, 0, 10), 'leftArm': R(170, 0, -10), 'root': P(0, low + 1, 1)}
    s['s4'] = strike(start4, hit4, at=0.12)
    # 6 crouch before a charge
    c6 = {'body': sc(R(-26, -10, 0), amp), 'rightArm': R(-30, 0, 20), 'leftArm': R(70, 0, -10), 'rightLeg': R(-30, 0, 0), 'leftLeg': R(35, 0, 0),
          'root': P(0, low - 2.5, 1.5)}
    if caster:
        c6 = dict(c6, rightArm=R(-20, 0, 40), leftArm=R(-20, 0, -40))
    s['s6'] = windup(c6, dict(c6, root=P(0, low - 3, 2)), rise=0.4)
    # 7 lunge / thrust
    hit7 = {'body': sc(R(-22, 15, 0), amp), 'rightArm': R(95, -5, 0) if not caster else R(100, 0, 10), 'leftArm': R(-20, 0, -15) if not caster else R(100, 0, -10),
            'rightLeg': R(55, 0, 0), 'leftLeg': R(-40, 0, 0), 'root': P(0, low - 1, -6 * amp)}
    s['s7'] = strike(c6, hit7, at=0.10)
    # 8 sweep
    start8 = {'body': sc(R(6, -55, 0), amp), 'rightArm': R(90, 0, 80), 'leftArm': mir(R(90, 0, 80)) if heavy else R(40, 0, -20), 'root': P(0, low, 1)}
    hit8 = {'body': sc(R(-8, 55, 0), amp), 'rightArm': R(92, 0, -30), 'leftArm': mir(R(92, 0, -30)) if heavy else R(30, 0, -25), 'root': P(0, low, -2.5)}
    s['s8'] = strike(start8, hit8, at=0.15)
    # 9 gather before a leap
    g9 = {'body': R(-30, 0, 0), 'rightArm': R(-25, 0, 25), 'leftArm': R(-25, 0, -25), 'rightLeg': R(80, 0, 0), 'leftLeg': R(-70, 0, 0), 'root': P(0, low - 5, 0)}
    s['s9'] = windup(g9, dict(g9, root=P(0, low - 5.5, 0.5)), rise=0.3)
    # 10 sky cast
    k10 = {'body': R(14, 0, 0), 'rightArm': R(175, 0, 15), 'leftArm': R(160, 0, -30) if not heavy else R(175, 0, -15), 'root': P(0, low + (2.5 if caster else 0.5), 0)}
    s['s10'] = windup(k10, dict(k10, body=R(16, 0, 0), root=P(0, low + (3 if caster else 0.8), 0)), rise=0.35)
    return {'boss.%s.%s' % (style, n): clip(1.0, keys) for n, keys in s.items()}


sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import boss_clips
import player_clips
files['boss'] = boss_clips.build(clip, R, P)
files['player'] = player_clips.build(clip, R, P)

files['boss_style'] = {}
for _st in ('heavy', 'caster', 'blade', 'agile'):
    files['boss_style'].update(boss_states(_st))

# Zombie Warlord: its own melee
WL_R, WL_L = R(54, 0, 8), R(31, 0, -9)
files['boss_style'].update({
    'boss.warlord.cleave': clip(1.65, {
        0.00: {'body': R(0), 'rightArm': WL_R, 'leftArm': WL_L, 'root': P()},
        0.55: {'body': R(14, -12, 0), 'rightArm': R(175, 0, 12), 'leftArm': R(60, 0, -25), 'root': P(0, 1, 2)},
        0.86: {'body': R(16, -13, 0), 'rightArm': R(178, 0, 13), 'leftArm': R(62, 0, -25), 'root': P(0, 1.2, 2.2)},
        0.97: {'body': R(-32, 8, 0), 'rightArm': R(8, 0, -6), 'leftArm': R(20, 0, -10), 'root': P(0, -1.5, -4)},
        1.25: {'body': R(-28, 6, 0), 'rightArm': R(12, 0, -6), 'leftArm': R(20, 0, -10), 'root': P(0, -1.2, -4)},
        1.65: {'body': R(0), 'rightArm': WL_R, 'leftArm': WL_L, 'root': P()},
    }, {0.95: 'hit'}),
    'boss.warlord.combo': clip(1.6, {
        0.00: {'body': R(0), 'rightArm': WL_R, 'leftArm': WL_L, 'root': P()},
        0.40: {'body': R(6, -36, 0), 'rightArm': R(150, 8, 34), 'leftArm': R(35, 0, -15), 'root': P(0, 0, 1)},
        0.48: {'body': R(8, -38, 0), 'rightArm': R(154, 10, 36), 'leftArm': R(35, 0, -15), 'root': P(0, 0, 1)},
        0.57: {'body': R(-16, 34, 0), 'rightArm': R(55, -10, -32), 'leftArm': R(25, 0, -8), 'root': P(0, 0, -3)},
        0.82: {'body': R(-4, 44, 0), 'rightArm': R(112, -6, -44), 'leftArm': R(20, 0, -8), 'root': P(0, 0, -2.5)},
        0.92: {'body': R(-2, 46, 0), 'rightArm': R(116, -6, -46), 'leftArm': R(20, 0, -8), 'root': P(0, 0, -2.5)},
        1.02: {'body': R(-16, -38, 0), 'rightArm': R(70, 8, 44), 'leftArm': R(30, 0, -10), 'root': P(0, 0, -5)},
        1.25: {'body': R(-12, -30, 0), 'rightArm': R(60, 6, 36), 'leftArm': R(25, 0, -8), 'root': P(0, 0, -5)},
        1.60: {'body': R(0), 'rightArm': WL_R, 'leftArm': WL_L, 'root': P()},
    }, {0.55: 'hit:0.8', 1.00: 'hit'}),
})

os.makedirs(OUT, exist_ok=True)
for name, anims in files.items():
    doc = {'format_version': '1.8.0', 'animations': {'animation.' + k: v for k, v in anims.items()}}
    with open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8') as f:
        json.dump(doc, f, indent=1)
    print(name, len(anims))
