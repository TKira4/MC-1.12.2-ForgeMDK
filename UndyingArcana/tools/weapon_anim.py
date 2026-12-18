"""Generates assets/undyingarcana/anim/weapons.json (weapon animation clips) and, with --preview DIR,
stick-figure contact sheets (side / front / top views + first-person item) to check the poses.

Angles are written in degrees here. Body channels are stored in radians, first-person channels in degrees.
Model space follows ModelBiped: y down, forward is -Z. Arm X -90 = arm straight forward, -180 = straight up.
Right arm: +Y swings it out to the right, +Z raises it sideways. Left arm: +Y swings it across to the right,
-Z raises it sideways. Body Y + turns the torso right (wind-up for a right-to-left sweep). Body X + leans forward.
Legs: X - steps forward; right leg Z + / left leg Z - spreads them.
First person (tx, ty, tz, rx, ry, rz): tx right, ty up, tz toward the camera; rx - tips the item away,
ry + turns it left, rz + rolls it counter-clockwise (tip to the left).
"""
import json
import math
import os
import sys

BLADE, IAI, FENCER, DUAL, HEAVY, CRUSHER, REACH, LANCE, CHAIN, FIST, THROWN, CASTER, BOW, GUN = range(14)
NAMES = ["blade", "iai", "fencer", "dual", "heavy", "crusher", "reach", "lance", "chain", "fist", "thrown", "caster", "bow", "gun"]
HITS = [4, 3, 5, 4, 3, 3, 3, 2, 3, 3, 2, 3, 3, 3]
P_FINISH, P_THROW, P_CAST, P_RELOAD, P_LOAD, P_FIRE = 15, 12, 11, 10, 9, 8


def pose_id(arch, step):
    return 200 + arch * 16 + step


IDLE = dict(B=(0, 0), R=(0, 0, 3), L=(0, 0, -3), RL=(0, 0, 0), LL=(0, 0, 0))


def P(base=None, **kw):
    d = dict(base or IDLE)
    d.update(kw)
    return d


F0 = (0, 0, 0, 0, 0, 0)


def vec(p, fp=F0):
    # Allow bold expressive first-person wind-ups, raises and diagonal slashes without clipping into the eye plane
    fp = (fp[0], fp[1], min(fp[2], 0.35), max(-110.0, min(fp[3], 78.0)), fp[4], fp[5])
    r = math.radians
    b, ra, la, rl, ll = p["B"], p["R"], p["L"], p["RL"], p["LL"]
    v = [r(b[0]), r(b[1]), r(ra[0]), r(ra[1]), r(ra[2]), r(la[0]), r(la[1]), r(la[2]),
         r(rl[0]), r(rl[1]), r(rl[2]), r(ll[0]), r(ll[1]), r(ll[2])]
    return [round(x, 4) for x in v] + [round(float(x), 3) for x in fp]


def jvec(re=0.0, le=0.0, rk=0.0, lk=0.0, wp=0.0, wr=0.0):
    """Articulated joint vector in degrees: [rightElbow(<=0), leftElbow(<=0), rightKnee(>=0), leftKnee(>=0), wristPitch, wristRoll]."""
    return [round(math.radians(re), 4), round(math.radians(le), 4),
            round(math.radians(rk), 4), round(math.radians(lk), 4),
            round(float(wp), 2), round(float(wr), 2)]


# --------------------------------------------------------------------------- holds
HOLD = {}


def hold(arch, p, typ=""):
    HOLD[(arch, typ)] = p


hold(IAI, P(R=(-18, -42, -8), L=(-28, 36, 8)))
hold(FENCER, P(R=(-35, 10, 0), L=(15, 0, -20)))
hold(DUAL, P(R=(-22, 0, 10), L=(-22, 0, -10)))
hold(HEAVY, P(R=(-35, -15, 0), L=(-40, 35, 0)))
hold(REACH, P(R=(-25, -10, 0), L=(-45, 30, 0)))
hold(REACH, P(R=(-60, -10, 0), L=(-55, 30, 0)), "staff")
hold(REACH, P(R=(-40, 0, 15), L=(-55, 35, 0)), "scythe")
hold(LANCE, P(R=(-12, 0, 15), L=(-20, 20, -5)))
hold(CASTER, P(R=(-45, 0, 0), L=(-10, 0, -8)))
hold(CASTER, P(R=(-40, -10, 0), L=(-40, 25, 0)), "m_staff")
hold(CASTER, P(R=(-45, -10, 0), L=(-45, 10, 0)), "m_orb")
hold(GUN, P(R=(-12, -8, 0), L=(-20, 40, 0)))
hold(GUN, P(R=(-15, -5, 0), L=(0, 0, -3)), "pistol")
hold(GUN, P(R=(-5, 0, 15), L=(-25, 30, 0)), "cannon")


def rest(arch, typ=""):
    return HOLD.get((arch, typ)) or HOLD.get((arch, "")) or IDLE


# --------------------------------------------------------------------------- first-person motions
def fp_slash_down():   # high right -> low left
    return [(0.1, 0.15, 0.05, 20, -8, -20), (0.25, 0.3, 0.1, 40, -15, -40), (-0.35, -0.3, -0.15, -70, 20, 40)]


def fp_slash_up():     # low left -> high right
    return [(-0.15, -0.1, 0, -20, 12, 25), (-0.3, -0.25, -0.05, -40, 25, 50), (0.3, 0.3, -0.1, 45, -20, -45)]


def fp_sweep():        # horizontal right -> left (consistently rolled flat ~+84 deg so blade never stands vertical mid-swing)
    return [(0.28, 0.02, 0.04, -10, -35, 82), (0.42, 0.03, 0.06, -14, -58, 86), (-0.48, -0.02, -0.22, -20, 64, 84)]


def fp_sweep_back():   # horizontal left -> right draw (consistently rolled flat ~-84 deg)
    return [(-0.28, 0.02, 0.04, -10, 35, -82), (-0.42, 0.03, 0.06, -14, 58, -86), (0.48, -0.02, -0.22, -20, -64, -84)]


def fp_thrust(depth=0.55, low=0.0):
    return [(0, -0.02 - low * 0.5, 0.12, -10, 0, 0), (0, -0.05 - low, 0.25, -20, 0, 0), (-0.05, 0.02 - low, -depth, -60, 0, 0)]


def fp_chop():         # overhead -> down
    return [(0.03, 0.2, 0.08, 30, 0, 0), (0.05, 0.38, 0.15, 60, 0, 0), (-0.05, -0.38, -0.25, -95, 0, 0)]


def fp_rise():         # low -> high
    return [(0, -0.15, 0, -30, 0, 0), (0, -0.3, -0.05, -55, 0, 0), (0, 0.3, -0.15, 55, 0, 0)]


def fp_throw():
    return [(0.1, 0.1, 0.2, 25, 0, 0), (0.2, 0.2, 0.4, 50, 0, -10), (-0.05, 0.05, -0.5, -60, 0, 0)]


def fp_flick():
    return [(0, 0.05, 0.03, 15, 0, 0), (0, 0.1, 0.06, 30, 0, 0), (0, -0.05, -0.25, -40, 0, 0)]


def fp_recoil(power=1.0):
    return [(0, 0.02 * power, 0.06 * power, 10 * power, 0, 0), (0, 0.05 * power, 0.16 * power, 28 * power, 0, 0), (0, 0.01, 0.02, 4, 0, 0)]


# --------------------------------------------------------------------------- clips
CLIPS = []


def _infer_trail(fp, times, spin=0, arch=BLADE):
    if arch in (BOW, GUN, CASTER):
        return None
    if len(times) < 3 or not fp:
        return None
    f2 = fp[-1] if isinstance(fp, list) else fp
    tx, ty, tz, rx, ry, rz = f2
    t0 = round(max(0.05, times[1] * 0.85), 3)
    t1 = round(min(0.92, (times[3] if len(times) > 3 else times[2]) + 0.08), 3)
    rad = round(min(3.2, 2.2 + WEIGHT.get(arch, 1.0) * 0.45), 2)
    if tz <= -0.45 and abs(ry) < 15:
        return [t0, t1, 32, 0, round(rad + 0.35, 2), 3]
    if ty <= -0.25 and abs(rz) <= 25:
        return [t0, t1, 125, 82, rad, 2]
    if spin >= 360:
        return [t0, round(min(0.95, t1 + 0.14), 3), 320, 6, rad, 4]
    if ty >= 0.25 and abs(rz) <= 25:
        return [t0, t1, -115, 84, rad, 2]
    if tx < -0.15 and ty < -0.15:
        return [t0, t1, 135, 34, rad, 0]
    if tx > 0.15 and ty > 0.15:
        return [t0, t1, -135, -32, rad, 0]
    if ry > 15:
        return [t0, t1, 145, 5, rad, 0]
    if ry < -15:
        return [t0, t1, -145, -5, rad, 0]
    return [t0, t1, 120, 12, rad, 0]


def _swing_joints(n, w=1.0, heavy=False, horiz=False):
    if horiz and n == 6:
        return [
            jvec(-42, -32, 26, 20, 74, 80),
            jvec(-64, -52, 50, 36, 80, 84),
            jvec(-8, -32, 46, 22, 84, 86),
            jvec(-12, -28, 36, 20, 82, 84),
            jvec(-22, -22, 20, 14, 45, 42),
            jvec(-18, -18, 12, 10, 0, 0),
        ]
    if n == 6:
        k = min(1.35, w)
        return [
            jvec(-32 * k, -26, 22, 16, 14, 0),
            jvec(-68 * k, -52, 46 * k, 32, -24, 0),
            jvec(-10, -34, 42 * k, 18, 54 * k, 0),
            jvec(-16, -28, 34, 20, 40, 0),
            jvec(-24, -22, 20, 14, 15, 0),
            jvec(-18, -18, 12, 10, 0, 0),
        ]
    return [jvec(-58 if i == 0 else (-12 if i == 1 else -20), -30, 36 if i <= 1 else 14, 24 if i == 0 else 12, 24 if i == 0 else (48 if i == 1 else 0), 0) for i in range(n)]


def clip(arch, step, keys, typ="", spin=0, legs=False, times=None, ease=None, roots=None, trail=None, joints=None):
    """keys: list of (pose, fp) for the frames; the last frame returns to the archetype's rest pose."""
    n = len(keys) + 1
    times = times or ([0, 0.22, 0.48][:n - 1] + [1.0] if n == 4 else [round(i / (n - 1), 3) for i in range(n)])
    frames = [vec(p, f) for p, f in keys] + [vec(rest(arch, typ), F0)]
    assert len(times) == len(frames), (arch, step, typ, times)
    c = {"pose": pose_id(arch, step), "t": times, "k": frames}
    if typ:
        c["type"] = typ
    if spin:
        c["spin"] = spin
    if legs:
        c["legs"] = True
    if ease is None:
        if step == P_FINISH and len(times) >= 4:
            ease = [1] + [2] * max(1, len(times) - 3) + [0]
        elif step in (P_THROW, P_CAST, P_FIRE) and len(times) >= 3:
            ease = [2] + [3] + [0] * max(0, len(times) - 3)
    if ease:
        assert len(ease) == len(times) - 1, (arch, step, ease, times)
        c["e"] = ease
    if roots is None and step == P_FINISH:
        roots = [[0.0, 0.0, 0.0, 0.0] for _ in range(len(times))]
        if len(roots) >= 4:
            w = min(1.4, WEIGHT.get(arch, 1.0))
            roots[0] = [-0.08 * w, -0.06, -4.0, -5.0]
            roots[1] = [-0.14 * w, 0.22 * w, 6.0, 6.0]
            roots[2] = [-0.08 * w, 0.30 * w, 8.0, 8.0]
    if roots:
        assert len(roots) == len(times), (arch, step, roots)
        c["root"] = [[round(float(x), 3) for x in r] for r in roots]
    if joints is None:
        joints = _swing_joints(len(times), WEIGHT.get(arch, 1.0), step == P_FINISH)
    if joints:
        assert len(joints) == len(times), (arch, step, joints)
        c["j"] = joints
    if trail is None and step == P_FINISH and arch not in (BOW, GUN, CASTER):
        t_st = round(times[1] * 0.85, 3) if len(times) > 2 else 0.15
        t_en = round(min(0.92, times[-2] + 0.06), 3) if len(times) > 2 else 0.72
        if spin >= 360:
            trail = [t_st, t_en, 340, 8, round(2.7 + WEIGHT.get(arch, 1.0) * 0.3, 2), 4]
        elif arch in (DUAL,):
            trail = [t_st, t_en, 240, 20, 2.5, 1]
        elif arch in (FENCER, LANCE):
            trail = [t_st, t_en, 40, 0, 3.1, 3]
        elif arch in (CRUSHER, HEAVY):
            trail = [t_st, t_en, 150, 75, 3.0, 2]
        else:
            trail = [t_st, t_en, 160, 14, 2.7, 0]
    if trail:
        c["trail"] = trail
    CLIPS.append(c)


# How much body each archetype throws into a blow: the wind-up coils further, the strike steps in and carries
# past its line, and the blade settles before it returns.
WEIGHT = {BLADE: 1.0, IAI: 0.8, FENCER: 0.55, DUAL: 0.7, HEAVY: 1.6, CRUSHER: 1.4, REACH: 1.0, LANCE: 1.3, CHAIN: 1.1,
          FIST: 0.6, THROWN: 0.7, CASTER: 0.5, BOW: 0.4, GUN: 0.4}


def _sign(x):
    return 1 if x > 0 else -1 if x < 0 else 0


def _legs_free(p):
    return p["RL"] == IDLE["RL"] and p["LL"] == IDLE["LL"]


def weighted(arch, wind, strike):
    """Wind-up loaded onto the back foot with the hips coiled; strike stepping in; follow-through past the line;
    a settled recovery a little lower than rest."""
    w = WEIGHT.get(arch, 1.0)
    turn = strike["B"][1] - wind["B"][1]
    wd = dict(wind)
    wd["B"] = (wind["B"][0] - 3 * w, wind["B"][1] - _sign(turn) * 7 * w)
    if _legs_free(wind):
        wd["RL"], wd["LL"] = (9 * w, 0, 3), (-5 * w, 0, -3)
    st = dict(strike)
    st["B"] = (strike["B"][0] + 4 * w, strike["B"][1])
    if _legs_free(strike):
        st["RL"], st["LL"] = (-13 * w, 0, 4), (9 * w, 0, -4)
    fo = dict(st)
    fo["B"] = (st["B"][0] + 3 * w, st["B"][1] + _sign(turn) * 6 * w)
    fo["R"] = tuple(a + (a - b) * 0.07 * w for a, b in zip(st["R"], wd["R"]))
    fo["L"] = tuple(a + (a - b) * 0.05 * w for a, b in zip(st["L"], wd["L"]))
    return wd, st, fo


def swing(arch, step, wind, strike, fp, typ="", spin=0, legs=False, times=None, pre=None):
    """A swing with weight: coiled anticipation (ease_in), explosive whip strike (whip_out),
    follow-through (overshoot), settled recovery, plus root crouch/lunge and 3D slash trail."""
    r = rest(arch, typ)
    wd, st, fo = weighted(arch, wind, strike)
    start = pre or blend(r, wd, 0.6)
    settle = blend(fo, r, 0.4)
    w = WEIGHT.get(arch, 1.0)
    settle["B"] = (settle["B"][0] + 2 * w, settle["B"][1])
    t = times or [0, 0.22, 0.48, 1.0]
    a, b = t[1], t[2]
    tt = [0, a, b, round(b + (1 - b) * 0.16, 3), round(b + (1 - b) * 0.5, 3), 1.0]
    f2 = fp[2]
    turn = _sign(strike["B"][1] - wind["B"][1])
    cw = min(1.4, w)
    roots = [
        [-0.04 * cw, -0.04 * cw, -2.0 * cw, -3.0 * turn * cw],
        [-0.11 * cw, -0.08 * cw, -5.0 * cw, -6.0 * turn * cw],
        [-0.08 * cw, 0.24 * cw, 7.0 * cw, 6.0 * turn * cw],
        [-0.05 * cw, 0.28 * cw, 8.0 * cw, 8.0 * turn * cw],
        [-0.02 * cw, 0.12 * cw, 3.0 * cw, 3.0 * turn * cw],
        [0.0, 0.0, 0.0, 0.0],
    ]
    ease = [1, 2, 3, 0, 0]
    tr = _infer_trail(fp, tt, spin, arch)
    clip(arch, step, [(start, fp[0]), (wd, fp[1]), (st, f2), (fo, f2), (settle, tuple(x * 0.45 for x in f2))],
         typ, spin, True, tt, ease=ease, roots=roots, trail=tr)


def blend(a, b, w):
    out = {}
    for k in a:
        out[k] = tuple(x + (y - x) * w for x, y in zip(a[k], b[k]))
    return out


FAST = [0, 0.15, 0.38, 1.0]
HEAVYT = [0, 0.32, 0.55, 1.0]

# ---- Blade: longsword, saber, cleaver
swing(BLADE, 0, P(B=(0, 25), R=(-160, 35, 25), L=(-10, 0, -10)), P(B=(5, -25), R=(-40, -45, 0), L=(10, 10, -15)), fp_slash_down())
swing(BLADE, 1, P(B=(0, -30), R=(-40, -60, 0), L=(0, 0, -10)), P(B=(-5, 30), R=(-150, 40, 20), L=(-5, 0, -15)), fp_slash_up())
swing(BLADE, 2, P(B=(0, 40), R=(-95, 70, 10), L=(0, 0, -10)), P(B=(0, -40), R=(-90, -70, 0), L=(0, 0, -20)), fp_sweep())
swing(BLADE, 3, P(B=(0, 25), R=(5, 25, 0), L=(5, 0, -10)), P(B=(10, -10), R=(-25, -5, 0), L=(25, 0, -15), RL=(-25, 0, 0), LL=(15, 0, 0)), fp_thrust(), legs=True)
clip(BLADE, P_FINISH, [
    (P(B=(0, 45), R=(-95, 75, 10), L=(0, 0, -15)), (0.35, 0.05, 0.05, -10, -40, -80)),
    (P(B=(5, 10), R=(-90, 10, 0), L=(0, 0, -40), RL=(-15, 0, 8), LL=(10, 0, -8)), (0, 0, -0.1, -10, 0, 0)),
    (P(B=(5, -40), R=(-90, -70, 0), L=(0, 0, -30), RL=(-15, 0, 8), LL=(10, 0, -8)), (-0.45, 0, -0.2, -10, 40, 80)),
], spin=360, legs=True, times=[0, 0.2, 0.6, 1.0])

# ---- Iai: katana (hand on hilt, scabbard in the left hand)
swing(IAI, 0, P(B=(0, -30), R=(-45, -55, 0), L=(-20, 30, 0)), P(B=(0, 35), R=(-95, 70, 0), L=(-10, 15, -25)), fp_sweep_back(), times=FAST)
swing(IAI, 1, P(B=(-5, 0), R=(-170, 5, 10), L=(-160, -10, -10)), P(B=(15, 0), R=(-50, -10, 0), L=(-50, 20, 0)), fp_chop())
swing(IAI, 2, P(B=(0, -30), R=(-40, -55, 0), L=(-35, -20, 0)), P(B=(-5, 30), R=(-150, 40, 20), L=(-140, 20, 10)), fp_slash_up())
swing(IAI, 3, P(B=(0, 40), R=(-100, 70, 10), L=(-95, 85, 0)), P(B=(0, -40), R=(-90, -70, 0), L=(-90, -55, 0)), fp_sweep())
clip(IAI, P_FINISH, [
    (P(B=(25, -35), R=(-40, -60, 0), L=(-20, 30, 0), RL=(-30, 0, 0), LL=(25, 0, 0)), (-0.2, -0.1, 0.05, -10, 30, 60)),
    (P(B=(30, -35), R=(-45, -60, 0), L=(-20, 30, 0), RL=(-45, 0, 0), LL=(35, 0, 0)), (-0.35, -0.15, 0.05, -10, 40, 80)),
    (P(B=(30, 40), R=(-90, 75, 0), L=(0, 0, -35), RL=(-50, 0, 0), LL=(40, 0, 0)), (0.45, 0.05, -0.2, -10, -40, -80)),
    (P(B=(15, 30), R=(-80, 60, 0), L=(0, 0, -30), RL=(-25, 0, 0), LL=(20, 0, 0)), (0.35, 0, -0.1, -5, -30, -60)),
], legs=True, times=[0, 0.12, 0.3, 0.6, 1.0])

# ---- Fencer: rapier, dagger
swing(FENCER, 0, P(B=(0, 20), R=(5, 25, 0), L=(20, 0, -25)), P(B=(5, -15), R=(-25, -5, 0), L=(30, 0, -30), RL=(-20, 0, 0), LL=(10, 0, 0)), fp_thrust(), legs=True, times=FAST)
swing(FENCER, 1, P(B=(10, 20), R=(15, 25, 0), L=(20, 0, -25)), P(B=(20, -15), R=(-10, -5, 0), L=(30, 0, -30), RL=(-25, 0, 0), LL=(15, 0, 0)), fp_thrust(0.5, 0.2), legs=True, times=FAST)
swing(FENCER, 2, P(B=(-5, 20), R=(-10, 30, 0), L=(20, 0, -25)), P(B=(0, -15), R=(-45, -5, 0), L=(30, 0, -30)), fp_thrust(0.5, -0.15), times=FAST)
swing(FENCER, 3, P(B=(0, 30), R=(-80, 45, 0), L=(20, 0, -25)), P(B=(0, -30), R=(-85, -40, 0), L=(25, 0, -30)), fp_sweep(), times=FAST)
clip(FENCER, P_FINISH, [
    (P(B=(-5, 30), R=(10, 30, 0), L=(30, 0, -30)), (0, -0.05, 0.2, -15, 0, 0)),
    (P(B=(-8, 35), R=(15, 35, 0), L=(35, 0, -35), RL=(-5, 0, 0)), (0, -0.05, 0.3, -20, 0, 0)),
    (P(B=(20, -10), R=(-25, -5, 0), L=(45, 0, -40), RL=(-60, 0, 0), LL=(45, 0, 0)), (-0.05, 0, -0.75, -65, 0, 0)),
    (P(B=(20, -10), R=(-25, -5, 0), L=(45, 0, -40), RL=(-60, 0, 0), LL=(45, 0, 0)), (-0.05, 0, -0.7, -60, 0, 0)),
], legs=True, times=[0, 0.15, 0.35, 0.6, 1.0])

# ---- Dual: twinblades, sickles
swing(DUAL, 0, P(B=(0, 25), R=(-160, 35, 25), L=(-25, 0, -10)), P(B=(5, -25), R=(-40, -45, 0), L=(-25, 0, -10)), fp_slash_down(), times=FAST)
swing(DUAL, 1, P(B=(0, -25), R=(-25, 0, 10), L=(-160, -35, -25)), P(B=(5, 25), R=(-25, 0, 10), L=(-40, 45, 0)), fp_slash_up(), times=FAST)
swing(DUAL, 2, P(B=(0, 40), R=(-95, 70, 10), L=(-20, 0, -15)), P(B=(0, -40), R=(-90, -70, 0), L=(-20, 0, -15)), fp_sweep(), times=FAST)
swing(DUAL, 3, P(B=(-5, 0), R=(-160, 30, 20), L=(-160, -30, -20)), P(B=(15, 0), R=(-50, -45, 0), L=(-50, 45, 0)), fp_chop())
clip(DUAL, P_FINISH, [
    (P(B=(0, 30), R=(-90, 60, 10), L=(-90, 40, -10)), (0.3, 0.05, 0.05, -10, -35, -70)),
    (P(B=(5, 0), R=(-10, 0, 85), L=(-10, 0, -85), RL=(-10, 0, 8), LL=(10, 0, -8)), (0, 0, -0.1, -10, 30, 85)),
    (P(B=(5, 0), R=(-10, 0, 85), L=(-10, 0, -85), RL=(10, 0, 8), LL=(-10, 0, -8)), (-0.3, 0, -0.1, -10, 40, 80)),
], spin=720, legs=True, times=[0, 0.15, 0.7, 1.0])

# ---- Heavy: greatsword, greataxe, battleaxe (two hands)
swing(HEAVY, 0, P(B=(-5, 35), R=(-165, 35, 15), L=(-160, 10, 0)), P(B=(20, -30), R=(-35, -40, 0), L=(-30, 10, 0), RL=(-15, 0, 0), LL=(10, 0, 0)), fp_slash_down(), legs=True, times=HEAVYT)
swing(HEAVY, 1, P(B=(0, 55), R=(-95, 70, 0), L=(-95, 80, 0)), P(B=(5, -55), R=(-90, -65, 0), L=(-90, -55, 0)), fp_sweep(), times=HEAVYT)
swing(HEAVY, 2, P(B=(-12, 0), R=(-175, 0, 5), L=(-175, 0, -5)), P(B=(30, 0), R=(-40, -10, 0), L=(-40, 10, 0), RL=(-25, 0, 0), LL=(20, 0, 0)), fp_chop(), legs=True, times=HEAVYT)
swing(HEAVY, 3, P(B=(0, -40), R=(-40, -50, 0), L=(-40, -35, 0)), P(B=(-5, 40), R=(-150, 45, 15), L=(-145, 55, 0)), fp_slash_up(), times=HEAVYT)
clip(HEAVY, P_FINISH, [
    (P(B=(10, 50), R=(-95, 70, 0), L=(-95, 85, 0), RL=(-20, 0, 15), LL=(15, 0, -15)), (0.35, 0.05, 0.05, -10, -40, -80)),
    (P(B=(25, 50), R=(-90, 75, 0), L=(-90, 85, 0), RL=(-30, 0, 20), LL=(20, 0, -20)), (0.4, 0, 0.05, -10, -45, -85)),
    (P(B=(25, -40), R=(-85, -60, 0), L=(-85, -50, 0), RL=(-30, 0, 20), LL=(20, 0, -20)), (-0.45, -0.05, -0.2, -15, 40, 80)),
], spin=360, legs=True, times=[0, 0.25, 0.7, 1.0])

# ---- Crusher: warhammer, mace (one hand)
hold(CRUSHER, P(R=(-15, 0, 6), L=(0, 0, -3)))
swing(CRUSHER, 0, P(B=(-10, 10), R=(-175, 10, 10), L=(-10, 0, -15)), P(B=(25, -5), R=(-50, 0, 0), L=(15, 0, -15), RL=(-15, 0, 0), LL=(10, 0, 0)), fp_chop(), legs=True, times=HEAVYT)
swing(CRUSHER, 1, P(B=(0, 45), R=(-95, 75, 10), L=(0, 0, -15)), P(B=(5, -45), R=(-90, -70, 0), L=(0, 0, -25)), fp_sweep(), times=HEAVYT)
swing(CRUSHER, 2, P(B=(15, -10), R=(-20, -10, 0), L=(0, 0, -15)), P(B=(-15, 10), R=(-160, 10, 10), L=(-5, 0, -20)), fp_rise(), times=HEAVYT)
clip(CRUSHER, P_FINISH, [
    (P(B=(10, 0), R=(-40, 0, 5), L=(-20, 0, -10), RL=(-20, 0, 0), LL=(-20, 0, 0)), (0, 0, 0.05, 10, 0, 0)),
    (P(B=(-15, 0), R=(-180, 0, 0), L=(-170, 0, 0), RL=(-35, 0, 0), LL=(-35, 0, 0)), (0.05, 0.45, 0.15, 65, 0, 0)),
    (P(B=(35, 0), R=(-40, -5, 0), L=(-40, 5, 0), RL=(-40, 0, 15), LL=(30, 0, -15)), (-0.05, -0.45, -0.25, -100, 0, 0)),
    (P(B=(30, 0), R=(-35, -5, 0), L=(-35, 5, 0), RL=(-35, 0, 15), LL=(25, 0, -15)), (-0.05, -0.4, -0.2, -95, 0, 0)),
], legs=True, times=[0, 0.15, 0.45, 0.6, 1.0])

# ---- Reach: spear / trident / pike default (two-handed thrusts)
swing(REACH, 0, P(B=(0, 30), R=(10, 20, 0), L=(-5, 40, 0)), P(B=(10, -15), R=(-25, -5, 0), L=(-25, 25, 0), RL=(-25, 0, 0), LL=(15, 0, 0)), fp_thrust(0.7), legs=True)
swing(REACH, 1, P(B=(10, 30), R=(15, 20, 0), L=(0, 40, 0)), P(B=(25, -15), R=(-10, -5, 0), L=(-10, 25, 0), RL=(-30, 0, 0), LL=(20, 0, 0)), fp_thrust(0.65, 0.2), legs=True)
swing(REACH, 2, P(B=(0, 50), R=(-80, 65, 0), L=(-80, 80, 0)), P(B=(0, -50), R=(-85, -60, 0), L=(-85, -45, 0)), fp_sweep())
clip(REACH, P_FINISH, [
    (P(B=(-5, 40), R=(10, 30, 0), L=(-5, 50, 0), RL=(5, 0, 0)), (0, -0.05, 0.25, -15, 0, 0)),
    (P(B=(-8, 45), R=(15, 35, 0), L=(0, 55, 0), RL=(10, 0, 0), LL=(-5, 0, 0)), (0, -0.05, 0.35, -20, 0, 0)),
    (P(B=(20, -20), R=(-25, -5, 0), L=(-25, 25, 0), RL=(-55, 0, 0), LL=(40, 0, 0)), (-0.05, 0, -0.85, -65, 0, 0)),
], legs=True, times=[0, 0.25, 0.5, 1.0])
# scythe: reaping sweeps
swing(REACH, 0, P(B=(0, 50), R=(-140, 60, 10), L=(-110, 70, 0)), P(B=(15, -50), R=(-60, -60, 0), L=(-50, -30, 0)), fp_slash_down(), typ="scythe", times=HEAVYT)
swing(REACH, 1, P(B=(10, -45), R=(-50, -55, 0), L=(-45, -30, 0)), P(B=(-5, 45), R=(-140, 55, 10), L=(-120, 70, 0)), fp_slash_up(), typ="scythe", times=HEAVYT)
clip(REACH, P_FINISH, [
    (P(B=(5, 40), R=(-100, 60, 0), L=(-95, 75, 0)), (0.3, 0, 0.05, -10, -35, -70)),
    (P(B=(10, 0), R=(-60, 0, 70), L=(-60, 0, -70), RL=(-15, 0, 10), LL=(10, 0, -10)), (0, -0.05, -0.1, -10, 20, 60)),
    (P(B=(15, -45), R=(-70, -60, 0), L=(-60, -35, 0), RL=(-15, 0, 10), LL=(10, 0, -10)), (-0.45, -0.05, -0.2, -15, 40, 80)),
], typ="scythe", spin=360, legs=True, times=[0, 0.2, 0.6, 1.0])
# glaive / halberd: overhead cleave, then a wide spin
for t in ("glaive", "halberd"):
    swing(REACH, 0, P(B=(-12, 0), R=(-170, 0, 5), L=(-160, 15, 0)), P(B=(25, 0), R=(-55, -10, 0), L=(-50, 15, 0), RL=(-20, 0, 0), LL=(15, 0, 0)), fp_chop(), typ=t, legs=True, times=HEAVYT)
    swing(REACH, 1, P(B=(0, 50), R=(-85, 65, 0), L=(-85, 80, 0)), P(B=(5, -50), R=(-85, -60, 0), L=(-85, -45, 0)), fp_sweep(), typ=t, times=HEAVYT)
    clip(REACH, P_FINISH, [
        (P(B=(5, 50), R=(-90, 65, 0), L=(-90, 80, 0), RL=(-15, 0, 12), LL=(10, 0, -12)), (0.35, 0.05, 0.05, -10, -40, -80)),
        (P(B=(15, -50), R=(-85, -60, 0), L=(-85, -45, 0), RL=(-20, 0, 15), LL=(15, 0, -15)), (-0.45, 0, -0.2, -10, 40, 80)),
    ], typ=t, spin=360, legs=True, times=[0, 0.25, 1.0])
# bostaff: alternating end strikes and a twirl
swing(REACH, 0, P(B=(0, -35), R=(-60, -30, 0), L=(-60, 40, 0)), P(B=(0, 35), R=(-90, 45, 0), L=(-90, -20, 0)), fp_sweep_back(), typ="staff", times=FAST)
swing(REACH, 1, P(B=(0, 35), R=(-90, 40, 0), L=(-90, -15, 0)), P(B=(0, -35), R=(-60, -35, 0), L=(-60, 35, 0)), fp_sweep(), typ="staff", times=FAST)
swing(REACH, 2, P(B=(-5, 25), R=(10, 20, 0), L=(-5, 40, 0)), P(B=(10, -10), R=(-25, -5, 0), L=(-25, 25, 0), RL=(-20, 0, 0), LL=(15, 0, 0)), fp_thrust(0.6), typ="staff", legs=True, times=FAST)
clip(REACH, P_FINISH, [
    (P(B=(0, 20), R=(-90, 20, 0), L=(-90, 30, 0)), (0.1, 0.05, 0, 0, 0, -60)),
    (P(B=(0, -20), R=(-160, 0, 10), L=(-150, 10, -10)), (-0.1, 0.25, 0, 0, 0, 120)),
    (P(B=(15, -10), R=(-25, -5, 0), L=(-25, 25, 0), RL=(-30, 0, 0), LL=(25, 0, 0)), (0, 0, -0.5, -60, 0, 0)),
], typ="staff", spin=360, legs=True, times=[0, 0.25, 0.6, 1.0])

# ---- Lance (couched)
swing(LANCE, 0, P(B=(-5, 10), R=(5, 15, 15), L=(-20, 20, -5)), P(B=(15, -5), R=(-40, 0, 5), L=(-30, 20, -5), RL=(-25, 0, 0), LL=(15, 0, 0)), fp_thrust(0.7), legs=True)
swing(LANCE, 1, P(B=(0, 15), R=(0, 20, 15), L=(-20, 20, -5)), P(B=(25, -5), R=(-25, -5, 5), L=(-30, 20, -5), RL=(-30, 0, 0), LL=(20, 0, 0)), fp_thrust(0.7, 0.15), legs=True)
clip(LANCE, P_FINISH, [
    (P(B=(15, 0), R=(-10, 5, 12), L=(-25, 20, -5), RL=(-40, 0, 0), LL=(35, 0, 0)), (0, -0.05, 0.2, -15, 0, 0)),
    (P(B=(25, 0), R=(-15, 5, 12), L=(-25, 20, -5), RL=(35, 0, 0), LL=(-40, 0, 0)), (0, -0.05, 0.25, -20, 0, 0)),
    (P(B=(30, -5), R=(-45, 0, 5), L=(-30, 20, -5), RL=(-50, 0, 0), LL=(40, 0, 0)), (-0.05, 0, -0.9, -65, 0, 0)),
], legs=True, times=[0, 0.25, 0.55, 1.0])

# ---- Chain: flail default, whip, nunchaku
swing(CHAIN, 0, P(B=(-5, 20), R=(-170, 30, 30), L=(-10, 0, -15)), P(B=(20, -15), R=(-55, -25, 0), L=(10, 0, -20), RL=(-15, 0, 0), LL=(10, 0, 0)), fp_chop(), legs=True, times=HEAVYT,
      pre=P(B=(-5, -10), R=(-170, -30, -10), L=(-10, 0, -15)))
swing(CHAIN, 1, P(B=(0, 45), R=(-90, 80, 15), L=(0, 0, -15)), P(B=(5, -45), R=(-85, -70, 0), L=(0, 0, -25)), fp_sweep(), times=HEAVYT)
swing(CHAIN, 2, P(B=(15, -10), R=(-15, -10, 0), L=(0, 0, -15)), P(B=(-15, 10), R=(-165, 10, 10), L=(-5, 0, -20)), fp_rise(), times=HEAVYT)
clip(CHAIN, P_FINISH, [
    (P(B=(0, 30), R=(-100, 80, 30), L=(0, 0, -20)), (0.3, 0.1, 0, 0, -30, -70)),
    (P(B=(5, 0), R=(-90, 0, 70), L=(0, 0, -40), RL=(-10, 0, 8), LL=(10, 0, -8)), (0, 0.05, -0.1, -10, 30, 80)),
    (P(B=(20, -20), R=(-50, -30, 0), L=(10, 0, -25), RL=(-20, 0, 0), LL=(15, 0, 0)), (-0.05, -0.35, -0.25, -90, 0, 0)),
], spin=360, legs=True, times=[0, 0.25, 0.6, 1.0])
swing(CHAIN, 0, P(B=(-8, 25), R=(-170, 20, 15), L=(-10, 0, -15)), P(B=(15, -10), R=(-70, -5, 0), L=(10, 0, -20)), fp_chop(), typ="whip", times=FAST)
swing(CHAIN, 1, P(B=(0, 45), R=(-95, 80, 10), L=(0, 0, -15)), P(B=(5, -40), R=(-85, -60, 0), L=(0, 0, -25)), fp_sweep(), typ="whip", times=FAST)
clip(CHAIN, P_FINISH, [
    (P(B=(5, 0), R=(-95, 0, 0), L=(0, 0, -15)), (0, 0, -0.3, -50, 0, 0)),
    (P(B=(10, -5), R=(-100, -5, 0), L=(5, 0, -15), RL=(-15, 0, 0)), (0, 0, -0.45, -60, 0, 0)),
    (P(B=(-15, 20), R=(-20, 30, 0), L=(-10, 0, -15), RL=(15, 0, 0), LL=(-10, 0, 0)), (0.1, 0.1, 0.35, 40, 0, 0)),
], typ="whip", legs=True, times=[0, 0.2, 0.45, 1.0])
for i, (w, s, f) in enumerate([
        (P(B=(0, 25), R=(-120, 40, 20)), P(B=(0, -20), R=(-60, -40, 0)), fp_slash_down()),
        (P(B=(0, -25), R=(-55, -45, 0)), P(B=(0, 20), R=(-125, 40, 20)), fp_slash_up()),
        (P(B=(0, 30), R=(-90, 60, 0), L=(-20, 0, -15)), P(B=(0, -30), R=(-90, -55, 0), L=(-20, 0, -15)), fp_sweep()),
        (P(B=(5, 0), R=(-40, -10, 0), L=(-60, 20, 0)), P(B=(-5, 0), R=(-150, 0, 10), L=(-40, 10, 0)), fp_rise())]):
    swing(CHAIN, i, w, s, f, typ="nunchaku", times=FAST)
clip(CHAIN, P_FINISH, [
    (P(B=(0, 25), R=(-120, 40, 20), L=(-40, 0, -20)), (0.25, 0.3, 0.1, 40, -15, -40)),
    (P(B=(0, -25), R=(-60, -40, 0), L=(-40, 0, -20)), (-0.3, -0.25, -0.1, -60, 20, 40)),
    (P(B=(0, 25), R=(-125, 40, 20), L=(-40, 0, -20)), (0.25, 0.3, 0.1, 40, -15, -40)),
    (P(B=(0, -25), R=(-60, -40, 0), L=(-40, 0, -20)), (-0.3, -0.25, -0.1, -60, 20, 40)),
    (P(B=(10, 0), R=(-100, -5, 0), L=(-30, 0, -20), RL=(-20, 0, 0), LL=(15, 0, 0)), (0, 0, -0.5, -60, 0, 0)),
], typ="nunchaku", legs=True, times=[0, 0.14, 0.28, 0.42, 0.56, 1.0])

# ---- Thrown weapons: light melee + throws
swing(THROWN, 0, P(B=(0, 25), R=(-130, 35, 20), L=(-10, 0, -10)), P(B=(5, -20), R=(-50, -40, 0), L=(5, 0, -15)), fp_slash_down(), times=FAST)
swing(THROWN, 1, P(B=(0, 30), R=(-85, 55, 5), L=(-10, 0, -10)), P(B=(0, -30), R=(-85, -55, 0), L=(0, 0, -15)), fp_sweep(), times=FAST)
swing(THROWN, P_FINISH, P(B=(0, 20), R=(5, 25, 0), L=(10, 0, -15)), P(B=(10, -10), R=(-25, -5, 0), L=(20, 0, -20), RL=(-20, 0, 0), LL=(10, 0, 0)), fp_thrust(), legs=True, times=FAST)
clip(THROWN, P_THROW, [
    (P(B=(0, 30), R=(-80, 60, 0), L=(-10, 0, -15)), (0.25, 0.05, 0.05, 0, -30, -60)),
    (P(B=(0, -20), R=(-90, -40, 0), L=(-10, 0, -20)), (-0.2, 0, -0.35, -30, 30, 60)),
    (P(B=(0, 25), R=(-85, 50, 0), L=(-10, 0, -15)), (0.2, 0.05, 0.05, 0, -25, -50)),
    (P(B=(0, -20), R=(-90, -40, 0), L=(-10, 0, -20)), (-0.2, 0, -0.35, -30, 30, 60)),
], typ="knives", times=[0, 0.2, 0.45, 0.65, 1.0])
clip(THROWN, P_THROW, [
    (P(B=(0, -40), R=(-80, -70, 0), L=(-10, 0, -15)), (-0.3, 0, 0.05, 0, 40, 85)),
    (P(B=(0, -45), R=(-85, -75, 0), L=(-5, 0, -20)), (-0.35, 0, 0.1, 0, 45, 90)),
    (P(B=(0, 30), R=(-90, 50, 0), L=(-10, 0, -20)), (0.3, 0, -0.4, -20, -30, 80)),
], typ="chakram", times=[0, 0.2, 0.45, 1.0])
clip(THROWN, P_THROW, [
    (P(B=(0, 35), R=(-140, 55, 25), L=(-10, 0, -15)), (0.2, 0.2, 0.15, 35, -10, -30)),
    (P(B=(0, 40), R=(-150, 60, 30), L=(-10, 0, -15)), (0.25, 0.25, 0.2, 45, -15, -40)),
    (P(B=(10, -30), R=(-60, -40, 0), L=(0, 0, -20)), (-0.2, -0.1, -0.45, -50, 20, 40)),
], typ="boomerang", times=[0, 0.22, 0.45, 1.0])
clip(THROWN, P_THROW, [
    (P(B=(-5, 30), R=(-140, 30, 10), L=(-60, 0, -10), RL=(-5, 0, 0), LL=(10, 0, 0)), (0.1, 0.15, 0.25, 30, 0, 0)),
    (P(B=(-10, 45), R=(-160, 40, 10), L=(-80, 0, -10), RL=(-10, 0, 0), LL=(20, 0, 0)), (0.2, 0.25, 0.45, 55, 0, -10)),
    (P(B=(20, -20), R=(-110, -10, 0), L=(10, 0, -20), RL=(-35, 0, 0), LL=(25, 0, 0)), (-0.05, 0.05, -0.55, -65, 0, 0)),
], typ="javelin", legs=True, times=[0, 0.3, 0.5, 1.0])
clip(THROWN, P_THROW, [
    (P(B=(-10, 15), R=(-170, 10, 10), L=(-10, 0, -15)), (0.05, 0.3, 0.15, 50, 0, 0)),
    (P(B=(-15, 20), R=(-175, 10, 10), L=(-10, 0, -15)), (0.05, 0.38, 0.2, 65, 0, 0)),
    (P(B=(20, -10), R=(-60, -10, 0), L=(5, 0, -20)), (-0.05, -0.1, -0.5, -70, 0, 0)),
], typ="handaxe", times=[0, 0.22, 0.45, 1.0])

# ---- Casters
clip(CASTER, P_CAST, [
    (P(B=(0, 5), R=(-60, 15, 0), L=(-5, 0, -10)), fp_flick()[0]),
    (P(B=(0, 10), R=(-70, 20, 0), L=(-5, 0, -10)), fp_flick()[1]),
    (P(B=(5, -5), R=(-100, -5, 0), L=(0, 0, -15)), fp_flick()[2]),
], typ="m_wand", times=[0, 0.15, 0.4, 1.0])
clip(CASTER, P_CAST, [
    (P(B=(-8, 0), R=(-140, 0, 0), L=(-130, 20, 0)), (0, 0.25, 0.1, 30, 0, 0)),
    (P(B=(-12, 0), R=(-165, 0, 0), L=(-150, 20, 0)), (0, 0.4, 0.15, 45, 0, 0)),
    (P(B=(15, 0), R=(-80, -5, 0), L=(-80, 25, 0), RL=(-15, 0, 0), LL=(10, 0, 0)), (0, -0.15, -0.35, -50, 0, 0)),
], typ="m_staff", legs=True, times=[0, 0.3, 0.55, 1.0])
clip(CASTER, P_CAST, [
    (P(B=(-5, 0), R=(-45, 0, 10), L=(-45, 0, -10)), (0, 0, 0.15, 10, 0, 0)),
    (P(B=(-8, 0), R=(-40, 0, 15), L=(-40, 0, -15)), (0, -0.02, 0.2, 15, 0, 0)),
    (P(B=(10, 0), R=(-95, -15, 0), L=(-95, 15, 0)), (0, 0.05, -0.4, -20, 0, 0)),
], typ="m_orb", times=[0, 0.25, 0.5, 1.0])
clip(CASTER, P_CAST, [
    (P(B=(0, 30), R=(-90, 55, 5), L=(-5, 0, -10)), (0.25, 0.05, 0.03, -5, -25, -50)),
    (P(B=(0, 35), R=(-95, 65, 8), L=(-5, 0, -10)), (0.3, 0.05, 0.05, -10, -35, -70)),
    (P(B=(0, -25), R=(-90, -30, 0), L=(0, 0, -15)), (-0.3, 0, -0.15, -10, 30, 60)),
], typ="m_scepter", times=[0, 0.2, 0.45, 1.0])
clip(CASTER, P_CAST, [
    (P(B=(20, 0), R=(-60, 0, 0), L=(-10, 0, -10), RL=(-20, 0, 0), LL=(10, 0, 0)), (0, -0.1, 0, -10, 0, 0)),
    (P(B=(40, 0), R=(-30, -5, 0), L=(-20, 5, -10), RL=(-45, 0, 0), LL=(15, 0, 0)), (0, -0.35, -0.1, -60, 0, 0)),
    (P(B=(40, 0), R=(-25, -5, 0), L=(-20, 5, -10), RL=(-45, 0, 0), LL=(15, 0, 0)), (0, -0.4, -0.1, -70, 0, 0)),
], typ="m_rune", legs=True, times=[0, 0.25, 0.6, 1.0])
clip(CASTER, P_CAST, [
    (P(B=(0, 5), R=(-60, 15, 0), L=(-5, 0, -10)), fp_flick()[0]),
    (P(B=(0, 10), R=(-70, 20, 0), L=(-5, 0, -10)), fp_flick()[1]),
    (P(B=(5, -5), R=(-100, -5, 0), L=(0, 0, -15)), fp_flick()[2]),
], times=[0, 0.15, 0.4, 1.0])
clip(CASTER, P_FINISH, [
    (P(B=(-10, 0), R=(-150, 15, 15), L=(-150, -15, -15)), (0, 0.25, 0.1, 35, 0, 0)),
    (P(B=(-15, 0), R=(-170, 20, 20), L=(-170, -20, -20)), (0, 0.38, 0.15, 50, 0, 0)),
    (P(B=(15, 0), R=(-90, -10, 0), L=(-90, 10, 0), RL=(-20, 0, 0), LL=(15, 0, 0)), (0, 0, -0.45, -40, 0, 0)),
], legs=True, times=[0, 0.3, 0.55, 1.0])

# ---- Crossbows (fire recoil) and guns
for t, pw in (("crossbow", 1.0), ("repeater", 0.6)):
    clip(BOW, P_FIRE, [
        (P(R=(-90, -5, 0), L=(-90, 25, 0)), fp_recoil(pw)[0]),
        (P(B=(-6 * pw, 0), R=(-90 - 22 * pw, -5, 0), L=(-90 - 20 * pw, 25, 0)), fp_recoil(pw)[1]),
        (P(R=(-90, -5, 0), L=(-90, 25, 0)), fp_recoil(pw)[2]),
    ], typ=t, times=[0, 0.12, 0.5, 1.0])
for t, pw, two in (("pistol", 1.0, False), ("shotgun", 1.6, True), ("rifle", 1.2, True), ("cannon", 2.0, True)):
    # gun models point along the hand when the arm hangs down: aim low, the kick tips the muzzle up
    left = P(R=(-12, -8, 0), L=(-20, 40, 0)) if two else P(R=(-15, -5, 0))
    kick = P(left, B=(-6 * pw, 0), R=(left["R"][0] - 15 * pw, left["R"][1], 0), L=(left["L"][0] - 14 * pw if two else 0, left["L"][1], left["L"][2]))
    clip(GUN, P_FIRE, [(left, fp_recoil(pw)[0]), (kick, fp_recoil(pw)[1]), (left, fp_recoil(pw)[2])], typ=t, times=[0, 0.12, 0.55, 1.0])
clip(GUN, P_RELOAD, [
    (P(B=(5, 0), R=(-5, -15, 0), L=(-20, 35, 0)), (0, -0.15, 0.05, 15, 0, 20)),
    (P(B=(10, 0), R=(10, -25, 0), L=(-5, 20, 0)), (0, -0.4, 0.1, 30, 0, 25)),
    (P(B=(10, 0), R=(10, -25, 0), L=(-35, 40, 0)), (0, -0.4, 0.1, 30, 0, 25)),
    (P(B=(10, 0), R=(10, -25, 0), L=(-10, 25, 0)), (0, -0.38, 0.1, 28, 0, 22)),
], times=[0, 0.15, 0.4, 0.65, 1.0])


# --------------------------------------------------------------------------- weapon skills & ultimates (500..713)
SK_QUICK, SK_CHARGE, SK_HEAVY, SK_ART_WIND, SK_ART_STRIKE = range(5)
SKILL_BASE, SKILL_SLOTS, EXTRA_BASE, ULT_BASE = 500, 5, 600, 700


def raw_clip(pose, arch, keys, typ="", spin=0, legs=False, times=None, keep_end=False, ease=None, roots=None, trail=None, joints=None, trails=None):
    """Appends an authored clip with an explicit pose id (500+ skill, 600+ extra, 700+ ultimate)."""
    frames = [vec(p, f) for p, f in keys]
    if not keep_end:
        frames.append(vec(rest(arch, typ), F0))
    n = len(frames)
    times = times or [round(i / max(1, n - 1), 3) for i in range(n)]
    assert len(times) == len(frames), (pose, typ, len(times), len(frames))
    c = {"pose": pose, "t": times, "k": frames}
    if typ:
        c["type"] = typ
    if spin:
        c["spin"] = spin
    if legs:
        c["legs"] = True
    if ease is None:
        if len(times) >= 4:
            if pose >= ULT_BASE:
                ease = [1, 2, 2, 2, 2] + [3] + [0] * max(0, len(times) - 7)
                ease = ease[:len(times) - 1]
                while len(ease) < len(times) - 1:
                    ease.append(0)
            elif pose >= SKILL_BASE and pose < EXTRA_BASE and (pose - SKILL_BASE) % SKILL_SLOTS == SK_ART_STRIKE:
                ease = [2, 2, 3, 0, 0][:len(times) - 1]
                while len(ease) < len(times) - 1:
                    ease.append(0)
        if ease is None and keep_end:
            ease = [1] * (len(times) - 1)
    if ease:
        assert len(ease) == len(times) - 1, (pose, typ, ease, times)
        c["e"] = ease
    if roots is None:
        is_charge = pose >= SKILL_BASE and pose < EXTRA_BASE and (pose - SKILL_BASE) % SKILL_SLOTS in (SK_CHARGE, SK_ART_WIND)
        is_art_strike = pose >= SKILL_BASE and pose < EXTRA_BASE and (pose - SKILL_BASE) % SKILL_SLOTS == SK_ART_STRIKE
        if is_charge and len(times) == 3:
            roots = [[0.0, 0.0, 0.0, 0.0], [-0.14, -0.08, 6.0, -4.0], [-0.26, -0.14, 12.0, -7.0]]
        elif is_art_strike and len(times) >= 4:
            w = min(1.4, WEIGHT.get(arch, 1.0))
            roots = [[-0.14 * w, 0.36 * w, 12.0, 9.0], [-0.08 * w, 0.48 * w, 14.0, 10.0], [-0.04 * w, 0.22 * w, 5.0, 4.0], [0.0, 0.0, 0.0, 0.0]]
            while len(roots) < len(times):
                roots.append([0.0, 0.0, 0.0, 0.0])
            roots = roots[:len(times)]
        elif pose >= ULT_BASE and len(times) >= 6:
            w = min(1.4, WEIGHT.get(arch, 1.0))
            roots = [[-0.22 * w, -0.12, 8.0, -8.0], [-0.30 * w, -0.18, 12.0, -10.0], [0.10 * w, 0.48 * w, 14.0, 10.0], [-0.12 * w, 0.44 * w, 12.0, -8.0], [-0.06 * w, 0.20 * w, 5.0, 0.0], [0.0, 0.0, 0.0, 0.0]]
            while len(roots) < len(times):
                roots.append([0.0, 0.0, 0.0, 0.0])
            roots = roots[:len(times)]
    if roots:
        assert len(roots) == len(times), (pose, typ, len(roots), len(times))
        c["root"] = [[round(float(x), 3) for x in r] for r in roots]

    trs = trails
    if trs is None and trail is not None:
        trs = [trail]
    if trs is None and arch not in (BOW, GUN, CASTER):
        if pose >= SKILL_BASE and pose < EXTRA_BASE and (pose - SKILL_BASE) % SKILL_SLOTS == SK_ART_STRIKE:
            st = 5 if arch == IAI else (4 if spin >= 360 else (3 if arch in (FENCER, LANCE) else (1 if arch == DUAL else (2 if arch in (HEAVY, CRUSHER) else 0))))
            trs = [[0.12 if arch == IAI else 0.04, 0.65 if arch == IAI else 0.58, 220 if arch == IAI else (320 if spin >= 360 else (180 if arch in (DUAL, BLADE, CHAIN) else 145)), 12 if arch == IAI else (22 if arch in (HEAVY, CRUSHER) else 12), 3.3 if arch == IAI else 2.9, st]]
        elif pose >= ULT_BASE:
            st = 5 if arch == IAI else (4 if spin >= 360 else (3 if arch in (FENCER, LANCE) else (1 if arch == DUAL else (2 if arch in (HEAVY, CRUSHER) else 0))))
            trs = [[0.34, 0.78, 280 if arch == IAI else (360 if spin >= 360 else 200), 14 if arch == IAI else 18, 3.8 if arch == IAI else 3.6, st]]
    if trs:
        c["trail"] = trs[0]
        if len(trs) > 1:
            c["trails"] = trs
    first_tr = trs[0] if trs else None
    is_horiz = (first_tr is not None and abs(first_tr[3]) <= 24 and first_tr[5] != 3) or arch == IAI
    if joints is None:
        is_charge = pose >= SKILL_BASE and pose < EXTRA_BASE and (pose - SKILL_BASE) % SKILL_SLOTS in (SK_CHARGE, SK_ART_WIND)
        is_art_strike = pose >= SKILL_BASE and pose < EXTRA_BASE and (pose - SKILL_BASE) % SKILL_SLOTS == SK_ART_STRIKE
        if is_charge and len(times) == 3:
            if arch == IAI:
                joints = [jvec(-28, -32, 22, 18, 52, 65), jvec(-56, -52, 48, 38, 76, 80), jvec(-68, -64, 64, 52, 84, 84)]
            else:
                joints = [jvec(-22, -20, 14, 12, 10, 0), jvec(-62, -50, 42, 34, 24, 0), jvec(-84, -68, 64, 52, 34, 0)]
        elif is_art_strike and len(times) >= 4:
            j0 = jvec(-52, -48, 50, 36, 82, 84) if is_horiz else jvec(-8, -32, 46, 22, 54, 0)
            j1 = jvec(-6, -34, 46, 22, 85, 86) if is_horiz else jvec(-12, -30, 40, 26, 42, 0)
            j2 = jvec(-12, -26, 30, 18, 78, 80) if is_horiz else jvec(-24, -22, 20, 16, 15, 0)
            jend = jvec(-18, -20, 14, 12, 0, 0)
            joints = [j0, j1, j2] + [j2] * max(0, len(times) - 4) + [jend]
        elif pose >= ULT_BASE and len(times) >= 6:
            j_start = jvec(-64, -56, 54, 42, 80, 82) if is_horiz else jvec(-68, -56, 48, 36, -15, 0)
            j_hit = jvec(-6, -32, 46, 22, 85, 86) if is_horiz else jvec(-8, -28, 50, 22, 58, 0)
            j_rec = jvec(-24, -22, 20, 16, 48, 44) if is_horiz else jvec(-24, -22, 20, 16, 16, 0)
            joints = [j_start] + [j_hit] * max(1, len(times) - 3) + [j_rec, jvec(-18, -18, 14, 12, 0, 0)]
        else:
            joints = _swing_joints(len(times), WEIGHT.get(arch, 1.0), True, horiz=is_horiz)
    if joints:
        assert len(joints) == len(times), (pose, typ, len(joints), len(times))
        c["j"] = joints
    CLIPS.append(c)


def skill_clip(arch, kind, keys, typ="", spin=0, legs=False, times=None, keep_end=False, ease=None, roots=None, trail=None, joints=None, trails=None):
    raw_clip(SKILL_BASE + arch * SKILL_SLOTS + kind, arch, keys, typ, spin, legs, times, keep_end, ease=ease, roots=roots, trail=trail, joints=joints, trails=trails)


def skill_swing(arch, kind, wind, strike, fp, typ="", spin=0, times=None):
    r = rest(arch, typ)
    wd, st, fo = weighted(arch, wind, strike)
    start = blend(r, wd, 0.65)
    settle = blend(fo, r, 0.45)
    t = times or [0, 0.22, 0.48, 0.62, 0.82, 1.0]
    f2 = fp[2]
    w = WEIGHT.get(arch, 1.0)
    cw = min(1.4, w)
    turn = _sign(strike["B"][1] - wind["B"][1])
    roots = [
        [-0.10 * cw, -0.08 * cw, 5.0 * cw, -5.0 * turn * cw],
        [-0.24 * cw, -0.14 * cw, 11.0 * cw, -9.0 * turn * cw],
        [-0.14 * cw, 0.44 * cw, 14.0 * cw, 10.0 * turn * cw],
        [-0.09 * cw, 0.46 * cw, 12.0 * cw, 11.0 * turn * cw],
        [-0.04 * cw, 0.20 * cw, 4.0 * cw, 4.0 * turn * cw],
        [0.0, 0.0, 0.0, 0.0],
    ]
    ease = [1, 2, 3, 0, 0]
    tr = _infer_trail(fp, t, spin, arch)
    is_horiz = (tr is not None and abs(tr[3]) <= 24 and tr[5] != 3) or arch == IAI
    jts = _swing_joints(len(t), w, True, horiz=is_horiz)
    skill_clip(arch, kind, [(start, fp[0]), (wd, fp[1]), (st, f2), (fo, f2), (settle, tuple(x * 0.45 for x in f2))],
               typ, spin, True, t, ease=ease, roots=roots, trail=tr, joints=jts)


# ---- Archetype Quick (Z), Charge-Hold (X hold), Heavy Strike (X release), Art Wind-up (C p1), Art Strike (C p2)
SKILL_SPECS = {
    BLADE: {
        "quick": (P(B=(0, 30), R=(-155, 35, 20), L=(-10, 0, -10)), P(B=(10, -35), R=(-45, -55, 0), L=(10, 15, -18)), fp_slash_down(), 0),
        "charge": [(P(B=(-5, 35), R=(-120, 60, 15), L=(-25, 20, -10), RL=(10, 0, 4), LL=(-12, 0, -4)), (0.25, 0.08, 0.1, 25, -20, -35)),
                   (P(B=(-10, 52), R=(-145, 78, 22), L=(-35, 35, -10), RL=(16, 0, 5), LL=(-18, 0, -5)), (0.35, 0.12, 0.12, 35, -30, -50))],
        "heavy": (P(B=(-8, 55), R=(-145, 78, 22), L=(-35, 35, -10)), P(B=(16, -55), R=(-80, -75, -10), L=(15, -20, -25)), fp_sweep(), 360),
        "art_wind": [(P(B=(12, 30), R=(-85, 65, 10), L=(-35, 35, -10), RL=(-15, 0, 6), LL=(10, 0, -6)), (0.2, -0.05, 0.08, 15, -25, -45)),
                     (P(B=(18, 65), R=(-155, 85, 20), L=(-60, 55, -10), RL=(-22, 0, 8), LL=(18, 0, -8)), (0.35, 0.18, 0.12, 30, -35, -70))],
        "art_strike": [(P(B=(15, 60), R=(-150, 80, 15), L=(-30, 30, -15), RL=(-20, 0, 10), LL=(15, 0, -10)), (0.35, 0.04, 0.08, -10, -45, 82)),
                       (P(B=(10, 0), R=(-90, 0, 0), L=(0, 0, -40), RL=(-25, 0, 10), LL=(20, 0, -10)), (0, 0, -0.25, -16, 0, 86)),
                       (P(B=(15, -60), R=(-75, -80, -10), L=(10, 0, -35), RL=(-18, 0, 10), LL=(15, 0, -10)), (-0.45, -0.04, -0.2, -20, 55, 84))],
        "art_spin": 360,
    },
    IAI: {
        "quick": (P(B=(16, -42), R=(-18, -55, -10), L=(-32, 40, 8)), P(B=(16, 48), R=(-88, 82, 14), L=(-10, 15, -28)), fp_sweep_back(), 0),
        "charge": [(P(B=(24, -40), R=(-20, -52, -10), L=(-32, 42, 8), RL=(-32, 0, 6), LL=(26, 0, -6)), (-0.24, -0.10, 0.08, -12, 34, -78)),
                   (P(B=(34, -52), R=(-18, -58, -12), L=(-36, 46, 10), RL=(-48, 0, 8), LL=(38, 0, -8)), (-0.38, -0.14, 0.12, -16, 52, -84))],
        "heavy": (P(B=(34, -52), R=(-18, -58, -12), L=(-36, 46, 10)), P(B=(18, 62), R=(-88, 86, 18), L=(10, 0, -40)), fp_sweep_back(), 0),
        "art_wind": [(P(B=(26, -38), R=(-20, -54, -10), L=(-34, 42, 8), RL=(-36, 0, 8), LL=(28, 0, -8)), (-0.28, -0.12, 0.10, -14, 40, -80)),
                     (P(B=(38, -56), R=(-16, -62, -14), L=(-38, 48, 12), RL=(-54, 0, 10), LL=(44, 0, -10)), (-0.42, -0.16, 0.14, -18, 58, -86))],
        "art_strike": [(P(B=(32, -52), R=(-18, -58, -12), L=(-34, 44, 10), RL=(-48, 0, 8), LL=(40, 0, -8)), (-0.36, -0.12, 0.08, -14, 52, -84)),
                       (P(B=(18, 62), R=(-88, 86, 18), L=(12, 0, -45), RL=(-58, 0, 10), LL=(46, 0, -10)), (0.48, 0.02, -0.28, -20, -64, -86)),
                       (P(B=(12, 42), R=(-76, 68, 10), L=(-20, 28, -10), RL=(-24, 0, 6), LL=(20, 0, -6)), (0.30, 0.0, -0.12, -12, -40, -80))],
        "art_spin": 360,
    },
    FENCER: {
        "quick": (P(B=(-5, 25), R=(10, 30, 0), L=(20, 0, -25)), P(B=(15, -15), R=(-25, -5, 0), L=(35, 0, -35)), fp_thrust(0.65), 0),
        "charge": [(P(B=(-6, 32), R=(12, 35, 0), L=(28, 0, -30), RL=(10, 0, 0), LL=(-8, 0, 0)), (0, -0.05, 0.22, -14, 0, 0)),
                   (P(B=(-10, 42), R=(22, 45, 0), L=(38, 0, -38), RL=(18, 0, 0), LL=(-12, 0, 0)), (0, -0.08, 0.34, -22, 0, 0))],
        "heavy": (P(B=(-10, 42), R=(22, 45, 0), L=(38, 0, -38)), P(B=(25, -12), R=(-25, -5, 0), L=(50, 0, -45)), fp_thrust(0.85), 0),
        "art_wind": [(P(B=(5, 25), R=(8, 28, 0), L=(25, 0, -30), RL=(-10, 0, 0), LL=(8, 0, 0)), (0, -0.05, 0.2, -15, 0, 0)),
                     (P(B=(12, 45), R=(25, 45, 0), L=(40, 0, -40), RL=(-22, 0, 0), LL=(18, 0, 0)), (0, -0.08, 0.36, -24, 0, 0))],
        "art_strike": [(P(B=(18, -15), R=(-25, -5, 0), L=(45, 0, -40), RL=(-55, 0, 0), LL=(42, 0, 0)), (-0.06, 0.04, -0.78, -68, 0, 0)),
                       (P(B=(14, 20), R=(-35, 18, 0), L=(40, 0, -35), RL=(-40, 0, 0), LL=(30, 0, 0)), (0.06, -0.04, -0.65, -60, 12, 0)),
                       (P(B=(18, -15), R=(-25, -8, 0), L=(45, 0, -42), RL=(-60, 0, 0), LL=(45, 0, 0)), (-0.04, 0.02, -0.82, -72, -10, 0))],
        "art_spin": 0,
    },
    DUAL: {
        "quick": (P(B=(0, 30), R=(-155, 35, 20), L=(-155, -35, -20)), P(B=(10, -25), R=(-35, -45, 0), L=(-35, 45, 0)), fp_slash_down(), 0),
        "charge": [(P(B=(10, 0), R=(-25, -30, 28), L=(-25, 30, -28), RL=(-12, 0, 6), LL=(12, 0, -6)), (0.2, -0.05, 0.12, 15, -25, -40)),
                   (P(B=(18, 0), R=(-15, -45, 45), L=(-15, 45, -45), RL=(-22, 0, 10), LL=(22, 0, -10)), (0.3, -0.1, 0.18, 25, -35, -55))],
        "heavy": (P(B=(15, 0), R=(-15, -45, 45), L=(-15, 45, -45)), P(B=(5, 0), R=(-15, 0, 88), L=(-15, 0, -88)), fp_sweep(), 720),
        "art_wind": [(P(B=(15, 20), R=(-55, 40, 30), L=(-55, 10, -30), RL=(-18, 0, 8), LL=(16, 0, -8)), (0.25, 0.05, 0.1, 15, -25, -45)),
                     (P(B=(25, 40), R=(-30, 55, 50), L=(-30, -55, -50), RL=(-28, 0, 12), LL=(24, 0, -12)), (0.35, 0.12, 0.15, 25, -35, -65))],
        "art_strike": [(P(B=(8, 0), R=(-15, 0, 88), L=(-15, 0, -88), RL=(-14, 0, 10), LL=(14, 0, -10)), (0.35, 0.05, -0.1, -10, -40, -80)),
                       (P(B=(12, 0), R=(-150, 35, 20), L=(-150, -35, -20), RL=(-20, 0, 12), LL=(20, 0, -12)), (0, 0.25, -0.15, -35, 0, 0)),
                       (P(B=(15, 0), R=(-35, -45, 0), L=(-35, 45, 0), RL=(-25, 0, 10), LL=(25, 0, -10)), (-0.35, -0.2, -0.2, -75, 25, 45))],
        "art_spin": 720,
    },
    HEAVY: {
        "quick": (P(B=(-10, 40), R=(-165, 35, 15), L=(-160, 15, 0)), P(B=(25, -30), R=(-35, -40, 0), L=(-30, 10, 0)), fp_slash_down(), 0),
        "charge": [(P(B=(-12, 42), R=(-170, 42, 12), L=(-165, 20, -5), RL=(14, 0, 8), LL=(-14, 0, -8)), (0.12, 0.28, 0.1, 40, -10, -20)),
                   (P(B=(-18, 58), R=(-178, 52, 18), L=(-172, 32, -8), RL=(22, 0, 12), LL=(-20, 0, -12)), (0.2, 0.36, 0.15, 55, -18, -35))],
        "heavy": (P(B=(-20, 58), R=(-185, 45, 14), L=(-178, 22, -10)), P(B=(44, -40), R=(-32, -48, 0), L=(-32, -15, 0)), fp_chop(), 360),
        "art_wind": [(P(B=(-12, 30), R=(-170, 20, 10), L=(-170, -10, -10), RL=(12, 0, 10), LL=(-12, 0, -10)), (0.05, 0.28, 0.12, 42, 0, 0)),
                     (P(B=(-22, 55), R=(-180, 45, 18), L=(-176, 25, -10), RL=(24, 0, 14), LL=(-20, 0, -14)), (0.15, 0.4, 0.18, 62, -15, -25))],
        "art_strike": [(P(B=(10, 40), R=(-110, 65, 0), L=(-110, 75, 0), RL=(-20, 0, 14), LL=(15, 0, -14)), (0.35, 0.1, 0.05, -10, -40, -80)),
                       (P(B=(35, 0), R=(-35, -10, 0), L=(-35, 10, 0), RL=(-38, 0, 12), LL=(28, 0, -12)), (0.05, -0.45, -0.3, -95, 0, 0)),
                       (P(B=(30, -45), R=(-45, -50, 0), L=(-45, -35, 0), RL=(-28, 0, 12), LL=(20, 0, -12)), (-0.35, -0.25, -0.2, -70, 35, 65))],
        "art_spin": 360,
    },
    CRUSHER: {
        "quick": (P(B=(-12, 20), R=(-172, 15, 8), L=(-168, -10, -8)), P(B=(35, -15), R=(-30, -15, 0), L=(-30, 15, 0)), fp_chop(), 0),
        "charge": [(P(B=(-14, 15), R=(-175, 12, 10), L=(-175, -12, -10), RL=(14, 0, 10), LL=(-14, 0, -10)), (0.04, 0.3, 0.12, 45, 0, 0)),
                   (P(B=(-22, 22), R=(-182, 18, 12), L=(-182, -18, -12), RL=(22, 0, 14), LL=(-22, 0, -14)), (0.06, 0.42, 0.16, 65, 0, 0))],
        "heavy": (P(B=(-22, 22), R=(-182, 18, 12), L=(-182, -18, -12)), P(B=(45, 0), R=(-25, -10, 0), L=(-25, 10, 0)), fp_chop(), 0),
        "art_wind": [(P(B=(-15, 0), R=(-175, 10, 10), L=(-175, -10, -10), RL=(10, 0, 12), LL=(-10, 0, -12)), (0.03, 0.3, 0.14, 48, 0, 0)),
                     (P(B=(-25, 0), R=(-185, 15, 14), L=(-185, -15, -14), RL=(18, 0, 16), LL=(-18, 0, -16)), (0.05, 0.44, 0.18, 68, 0, 0))],
        "art_strike": [(P(B=(25, 0), R=(-95, -5, 0), L=(-95, 5, 0), RL=(-30, 0, 14), LL=(25, 0, -14)), (0.05, 0.05, -0.2, -45, 0, 0)),
                       (P(B=(48, 0), R=(-22, -8, 0), L=(-22, 8, 0), RL=(-45, 0, 16), LL=(35, 0, -16)), (-0.04, -0.45, -0.35, -95, 0, 0)),
                       (P(B=(42, 0), R=(-30, -8, 0), L=(-30, 8, 0), RL=(-35, 0, 14), LL=(28, 0, -14)), (-0.02, -0.32, -0.22, -75, 0, 0))],
        "art_spin": 0,
    },
    REACH: {
        "quick": (P(B=(-5, 30), R=(-20, 35, 0), L=(-60, 45, 0)), P(B=(15, -20), R=(-85, -10, 0), L=(-85, 25, 0)), fp_thrust(0.65), 0),
        "charge": [(P(B=(5, 35), R=(15, 35, 0), L=(-55, 50, 0), RL=(12, 0, 6), LL=(-12, 0, -6)), (0.02, -0.05, 0.2, -12, 0, 0)),
                   (P(B=(12, 48), R=(25, 45, 0), L=(-65, 65, 0), RL=(20, 0, 10), LL=(-18, 0, -10)), (0.04, -0.08, 0.34, -22, 0, 0))],
        "heavy": (P(B=(12, 48), R=(25, 45, 0), L=(-65, 65, 0)), P(B=(18, -35), R=(-95, -45, 0), L=(-90, -15, 0)), fp_sweep(), 360),
        "art_wind": [(P(B=(-5, 35), R=(-110, 50, 15), L=(-95, 65, 0), RL=(-12, 0, 8), LL=(12, 0, -8)), (0.2, 0.05, 0.1, 10, -25, -45)),
                     (P(B=(-10, 55), R=(-145, 70, 22), L=(-120, 80, 0), RL=(-20, 0, 12), LL=(18, 0, -12)), (0.35, 0.15, 0.15, 25, -40, -70))],
        "art_strike": [(P(B=(10, 20), R=(-95, 40, 0), L=(-95, 60, 0), RL=(-25, 0, 12), LL=(20, 0, -12)), (0.35, 0.03, -0.15, -10, -45, 82)),
                       (P(B=(16, -45), R=(-90, -65, 0), L=(-90, -35, 0), RL=(-32, 0, 12), LL=(24, 0, -12)), (-0.45, 0.0, -0.28, -18, 55, 86)),
                       (P(B=(12, -35), R=(-75, -50, 0), L=(-75, -20, 0), RL=(-22, 0, 10), LL=(18, 0, -10)), (-0.3, 0.0, -0.15, -10, 30, 80))],
        "art_spin": 360,
    },
    LANCE: {
        "quick": (P(B=(0, 25), R=(10, 25, 0), L=(-25, 25, -5)), P(B=(18, -10), R=(-75, 0, 0), L=(-50, 35, 0)), fp_thrust(0.75), 0),
        "charge": [(P(B=(10, 22), R=(15, 25, 10), L=(-35, 35, 0), RL=(-12, 0, 8), LL=(12, 0, -8)), (0.05, -0.04, 0.2, -12, 0, 0)),
                   (P(B=(20, 32), R=(25, 35, 15), L=(-45, 45, 0), RL=(-24, 0, 10), LL=(22, 0, -10)), (0.08, -0.08, 0.34, -22, 0, 0))],
        "heavy": (P(B=(20, 32), R=(25, 35, 15), L=(-45, 45, 0)), P(B=(32, -15), R=(-85, -10, 0), L=(-30, 30, -15)), fp_thrust(0.95), 0),
        "art_wind": [(P(B=(18, 20), R=(15, 20, 12), L=(-45, 40, 0), RL=(-22, 0, 10), LL=(18, 0, -10)), (0.05, -0.06, 0.24, -16, 0, 0)),
                     (P(B=(30, 32), R=(28, 32, 18), L=(-60, 55, 0), RL=(-35, 0, 14), LL=(30, 0, -14)), (0.08, -0.1, 0.38, -26, 0, 0))],
        "art_strike": [(P(B=(35, -10), R=(-88, -5, 0), L=(20, 10, -25), RL=(-55, 0, 10), LL=(45, 0, -10)), (-0.05, 0.02, -0.85, -75, 0, 0)),
                       (P(B=(32, -12), R=(-85, -8, 0), L=(25, 10, -30), RL=(-50, 0, 10), LL=(40, 0, -10)), (-0.05, 0.02, -0.8, -70, 0, 0)),
                       (P(B=(18, -5), R=(-60, -5, 0), L=(10, 15, -20), RL=(-25, 0, 8), LL=(20, 0, -8)), (0, 0, -0.45, -40, 0, 0))],
        "art_spin": 0,
    },
    CHAIN: {
        "quick": (P(B=(0, 35), R=(-110, 65, 15), L=(-10, 0, -15)), P(B=(10, -35), R=(-85, -55, 0), L=(10, 0, -25)), fp_sweep(), 0),
        "charge": [(P(B=(-5, 15), R=(-165, 20, 25), L=(-15, 10, -20), RL=(10, 0, 6), LL=(-10, 0, -6)), (0.15, 0.25, 0.08, 25, -20, -45)),
                   (P(B=(-10, 30), R=(-175, 45, 35), L=(-25, 15, -30), RL=(16, 0, 8), LL=(-16, 0, -8)), (0.25, 0.32, 0.12, 35, -35, -70))],
        "heavy": (P(B=(-10, 30), R=(-175, 45, 35), L=(-25, 15, -30)), P(B=(20, -45), R=(-65, -70, 0), L=(15, 0, -35)), fp_sweep(), 360),
        "art_wind": [(P(B=(5, 35), R=(-120, 65, 20), L=(-20, 20, -20), RL=(-12, 0, 8), LL=(12, 0, -8)), (0.25, 0.15, 0.08, 15, -30, -55)),
                     (P(B=(12, 55), R=(-150, 85, 35), L=(-35, 30, -30), RL=(-20, 0, 10), LL=(18, 0, -10)), (0.35, 0.25, 0.12, 30, -45, -80))],
        "art_strike": [(P(B=(15, -40), R=(-85, -65, 0), L=(10, 0, -35), RL=(-22, 0, 12), LL=(18, 0, -12)), (-0.45, 0.0, -0.35, -18, 50, 86)),
                       (P(B=(15, 40), R=(-85, 65, 0), L=(-20, 20, -25), RL=(-22, 0, 12), LL=(18, 0, -12)), (0.45, 0.0, -0.35, -18, -50, 86)),
                       (P(B=(10, -25), R=(-75, -45, 0), L=(5, 0, -25), RL=(-16, 0, 8), LL=(14, 0, -8)), (-0.3, 0.0, -0.2, -10, 35, 80))],
        "art_spin": 720,
    },
    FIST: {
        "quick": (P(B=(5, -30), R=(-75, -20, 10), L=(-75, 30, -10)), P(B=(10, 35), R=(-95, -5, 0), L=(-60, 20, -10)), fp_thrust(0.5), 0),
        "charge": [(P(B=(8, 35), R=(-30, 35, 15), L=(-85, 25, -10), RL=(14, 0, 6), LL=(-14, 0, -6)), (0.15, -0.1, 0.18, 10, -15, 0)),
                   (P(B=(14, 52), R=(-15, 50, 22), L=(-95, 35, -15), RL=(22, 0, 10), LL=(-22, 0, -10)), (0.25, -0.15, 0.28, 18, -25, 0))],
        "heavy": (P(B=(14, 52), R=(-15, 50, 22), L=(-95, 35, -15)), P(B=(20, -45), R=(-105, -25, 0), L=(-35, 35, -20)), fp_thrust(0.75), 0),
        "art_wind": [(P(B=(18, 25), R=(-35, 30, 18), L=(-85, 25, -12), RL=(-22, 0, 8), LL=(18, 0, -8)), (0.15, -0.12, 0.2, 12, -15, 0)),
                     (P(B=(26, 48), R=(-20, 48, 25), L=(-100, 40, -18), RL=(-34, 0, 12), LL=(28, 0, -12)), (0.25, -0.18, 0.3, 20, -25, 0))],
        "art_strike": [(P(B=(18, -40), R=(-98, -15, 0), L=(-45, 30, -15), RL=(-40, 0, 10), LL=(30, 0, -10)), (-0.1, 0.05, -0.55, -25, 0, 0)),
                       (P(B=(18, 40), R=(-45, -30, 15), L=(-98, 15, 0), RL=(-35, 0, 10), LL=(25, 0, -10)), (0.1, 0.05, -0.45, -20, 0, 0)),
                       (P(B=(22, -30), R=(-115, -10, 0), L=(-30, 25, -20), RL=(-45, 0, 10), LL=(35, 0, -10)), (-0.08, 0.12, -0.65, -35, 0, 0))],
        "art_spin": 0,
    },
    THROWN: {
        "quick": (P(B=(-5, 25), R=(-155, 30, 15), L=(-15, 0, -15)), P(B=(16, -20), R=(-60, -15, 0), L=(10, 0, -25)), fp_throw(), 0),
        "charge": [(P(B=(-6, 35), R=(-155, 50, 25), L=(-45, 35, -10), RL=(10, 0, 6), LL=(-10, 0, -6)), (0.15, 0.18, 0.25, 30, -15, -20)),
                   (P(B=(-12, 50), R=(-168, 65, 32), L=(-65, 50, -10), RL=(16, 0, 8), LL=(-16, 0, -8)), (0.22, 0.25, 0.35, 45, -25, -35))],
        "heavy": (P(B=(-12, 50), R=(-168, 65, 32), L=(-65, 50, -10)), P(B=(20, -35), R=(-70, -45, 0), L=(15, 0, -30)), fp_throw(), 360),
        "art_wind": [(P(B=(8, 30), R=(-140, 45, 20), L=(-130, -35, -20), RL=(-14, 0, 8), LL=(14, 0, -8)), (0.15, 0.2, 0.22, 30, -15, -25)),
                     (P(B=(14, 48), R=(-165, 65, 30), L=(-155, -55, -30), RL=(-24, 0, 10), LL=(20, 0, -10)), (0.22, 0.28, 0.32, 48, -25, -40))],
        "art_strike": [(P(B=(16, -40), R=(-80, -55, 0), L=(-80, 55, 0), RL=(-32, 0, 12), LL=(24, 0, -12)), (-0.25, 0.05, -0.5, -55, 25, 35)),
                       (P(B=(12, 20), R=(-95, 30, 0), L=(-95, -30, 0), RL=(-24, 0, 12), LL=(18, 0, -12)), (0.2, 0.08, -0.45, -50, -25, -35)),
                       (P(B=(8, -10), R=(-70, -20, 0), L=(0, 0, -20), RL=(-16, 0, 8), LL=(12, 0, -8)), (-0.1, 0.04, -0.35, -40, 10, 15))],
        "art_spin": 360,
    },
    CASTER: {
        "quick": (P(B=(-5, 10), R=(-80, 15, 0), L=(-15, 0, -10)), P(B=(8, -10), R=(-108, -5, 0), L=(0, 0, -18)), fp_flick(), 0),
        "charge": [(P(B=(-6, 0), R=(-135, 10, 10), L=(-125, -10, -10), RL=(8, 0, 6), LL=(-8, 0, -6)), (0, 0.24, 0.12, 28, 0, 0)),
                   (P(B=(-12, 0), R=(-165, 18, 18), L=(-155, -18, -18), RL=(12, 0, 8), LL=(-12, 0, -8)), (0, 0.36, 0.18, 42, 0, 0))],
        "heavy": (P(B=(-12, 0), R=(-165, 18, 18), L=(-155, -18, -18)), P(B=(18, 0), R=(-95, -10, 0), L=(-95, 10, 0)), fp_flick(), 0),
        "art_wind": [(P(B=(-10, 0), R=(-145, 20, 20), L=(-145, -20, -20), RL=(-10, 0, 8), LL=(10, 0, -8)), (0, 0.26, 0.14, 34, 0, 0)),
                     (P(B=(-18, 0), R=(-175, 25, 28), L=(-175, -25, -28), RL=(-16, 0, 12), LL=(16, 0, -12)), (0, 0.4, 0.2, 52, 0, 0))],
        "art_strike": [(P(B=(18, 0), R=(-90, -8, 0), L=(-90, 8, 0), RL=(-24, 0, 10), LL=(20, 0, -10)), (0, -0.15, -0.45, -45, 0, 0)),
                       (P(B=(15, 0), R=(-85, -15, 5), L=(-85, 15, -5), RL=(-20, 0, 10), LL=(18, 0, -10)), (0, -0.1, -0.4, -40, 0, 0)),
                       (P(B=(8, 0), R=(-70, -5, 0), L=(-70, 5, 0), RL=(-10, 0, 6), LL=(10, 0, -6)), (0, -0.05, -0.2, -20, 0, 0))],
        "art_spin": 0,
    },
    BOW: {
        "quick": (P(B=(0, -15), R=(-95, -25, 0), L=(-90, 20, 0)), P(B=(4, -10), R=(-90, -35, 0), L=(-90, 22, 0)), fp_recoil(0.7), 0),
        "charge": [(P(B=(-2, -20), R=(-92, -15, 0), L=(-92, 25, 0), RL=(8, 0, 6), LL=(-12, 0, -6)), (-0.05, 0.02, 0.08, 6, 0, 0)),
                   (P(B=(-6, -28), R=(-96, -8, 0), L=(-94, 30, 0), RL=(14, 0, 8), LL=(-18, 0, -8)), (-0.08, 0.04, 0.14, 12, 0, 0))],
        "heavy": (P(B=(-6, -28), R=(-96, -8, 0), L=(-94, 30, 0)), P(B=(4, -15), R=(-92, -45, 0), L=(-90, 20, 0)), fp_recoil(1.3), 0),
        "art_wind": [(P(B=(-10, -25), R=(-115, -10, 0), L=(-115, 25, 0), RL=(-12, 0, 8), LL=(14, 0, -8)), (-0.05, 0.12, 0.12, 18, 0, 0)),
                     (P(B=(-18, -32), R=(-135, -5, 0), L=(-135, 28, 0), RL=(-18, 0, 10), LL=(20, 0, -10)), (-0.08, 0.2, 0.18, 28, 0, 0))],
        "art_strike": [(P(B=(-4, -20), R=(-115, -45, 0), L=(-115, 20, 0), RL=(-15, 0, 8), LL=(15, 0, -8)), (0, 0.08, 0.18, 28, 0, 0)),
                       (P(B=(5, -15), R=(-95, -35, 0), L=(-95, 22, 0), RL=(-10, 0, 6), LL=(10, 0, -6)), (0, 0.02, 0.08, 12, 0, 0)),
                       (P(B=(2, -10), R=(-85, -20, 0), L=(-85, 18, 0), RL=(-5, 0, 4), LL=(5, 0, -4)), (0, 0, 0.02, 4, 0, 0))],
        "art_spin": 0,
    },
    GUN: {
        "quick": (P(B=(0, -5), R=(-15, -8, 0), L=(-20, 40, 0)), P(B=(-6, 0), R=(-32, -8, 0), L=(-35, 40, 0)), fp_recoil(1.1), 0),
        "charge": [(P(B=(8, 0), R=(-16, -6, 0), L=(-24, 42, 0), RL=(-10, 0, 6), LL=(10, 0, -6)), (0, 0.02, 0.08, 8, 0, 0)),
                   (P(B=(14, -10), R=(-22, -10, 0), L=(-28, 45, 0), RL=(-18, 0, 8), LL=(18, 0, -8)), (0, 0.04, 0.14, 16, 0, 0))],
        "heavy": (P(B=(14, -10), R=(-22, -10, 0), L=(-28, 45, 0)), P(B=(-12, 5), R=(-45, -8, 0), L=(-45, 40, 0)), fp_recoil(1.8), 0),
        "art_wind": [(P(B=(10, 20), R=(-30, 35, 10), L=(-25, 30, 0), RL=(-16, 0, 8), LL=(14, 0, -8)), (0.12, 0.05, 0.08, 15, -20, -25)),
                     (P(B=(16, 35), R=(-45, 50, 15), L=(-30, 40, 0), RL=(-24, 0, 10), LL=(20, 0, -10)), (0.2, 0.1, 0.12, 24, -35, -45))],
        "art_strike": [(P(B=(-14, 0), R=(-48, -8, 0), L=(-48, 40, 0), RL=(-20, 0, 10), LL=(20, 0, -10)), (0, 0.06, 0.18, 32, 0, 0)),
                       (P(B=(-10, -15), R=(-42, -20, 0), L=(-40, 35, 0), RL=(-15, 0, 8), LL=(15, 0, -8)), (-0.08, 0.04, 0.14, 24, 12, 0)),
                       (P(B=(-6, 15), R=(-36, 10, 0), L=(-35, 38, 0), RL=(-10, 0, 6), LL=(10, 0, -6)), (0.08, 0.02, 0.08, 14, -12, 0))],
        "art_spin": 0,
    },
}

def _make_art6(keys5, roots6, joints6, trails, ease5=None, spin=0):
    return {"keys": keys5, "times": [0.0, 0.16, 0.36, 0.56, 0.78, 1.0],
            "ease": ease5 or [2, 2, 3, 0, 0], "roots": roots6, "joints": joints6, "trails": trails, "spin": spin}


ART_MULTI = {
    BLADE: _make_art6([
        (P(B=(16, 62), R=(-148, 80, 18), L=(-30, 32, -15), RL=(-24, 0, 10), LL=(20, 0, -10)), (0.35, 0.12, 0.10, 22, -25, -45)),
        (P(B=(18, -58), R=(-85, -78, -12), L=(10, 0, -38), RL=(-42, 0, 10), LL=(32, 0, -10)), (-0.42, -0.18, -0.22, -45, 32, 55)),
        (P(B=(16, 56), R=(-95, 78, 14), L=(-25, 35, -18), RL=(-46, 0, 10), LL=(36, 0, -10)), (0.44, 0.14, -0.24, -35, -38, -62)),
        (P(B=(14, -64), R=(-88, -82, 10), L=(12, 0, -42), RL=(-34, 0, 10), LL=(26, 0, -10)), (-0.46, 0.02, -0.28, -20, 58, 84)),
        (P(B=(8, -32), R=(-70, -45, 6), L=(-15, 20, -20), RL=(-16, 0, 6), LL=(14, 0, -6)), (-0.24, 0.0, -0.12, -12, 28, 72)),
    ], [[-0.20, 0.05, 8.0, -6.0], [-0.14, 0.42, 12.0, 8.0], [0.24, 0.56, 10.0, -9.0], [-0.16, 0.68, 14.0, 10.0], [-0.06, 0.28, 5.0, 3.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-64, -48, 54, 40, 20, -25), jvec(-10, -34, 48, 22, 42, -32), jvec(-14, -30, 36, 26, 48, 34), jvec(-8, -32, 46, 22, 85, 86), jvec(-22, -22, 20, 14, 42, 40), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.12, 0.42, 175, 34, 3.1, 0], [0.32, 0.62, -175, -32, 3.1, 0], [0.52, 0.84, 240, 8, 3.5, 0]], spin=360),
    IAI: _make_art6([
        (P(B=(32, -52), R=(-18, -58, -12), L=(-34, 44, 10), RL=(-48, 0, 8), LL=(40, 0, -8)), (-0.36, -0.12, 0.08, -14, 52, -84)),
        (P(B=(18, 66), R=(-88, 86, 18), L=(12, 0, -45), RL=(-58, 0, 10), LL=(46, 0, -10)), (0.48, 0.02, -0.32, -20, -64, -86)),
        (P(B=(-8, -42), R=(-112, -68, -12), L=(-25, 35, -24), RL=(-32, 0, 12), LL=(26, 0, -12)), (-0.38, 0.14, -0.26, -16, 56, -86)),
        (P(B=(24, 60), R=(-86, 84, 14), L=(14, 0, -44), RL=(-54, 0, 10), LL=(42, 0, -10)), (0.46, 0.0, -0.28, -18, -62, -92)),
        (P(B=(16, -34), R=(-22, -52, -10), L=(-32, 42, 8), RL=(-28, 0, 6), LL=(24, 0, -6)), (-0.28, -0.10, 0.06, -12, 38, -80)),
    ], [[-0.28, -0.14, 12.0, -8.0], [-0.14, 0.54, 14.0, 10.0], [0.38, 0.42, -6.0, -11.0], [-0.22, 0.64, 15.0, 9.0], [-0.12, 0.24, 6.0, -3.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-66, -58, 62, 48, 84, 84), jvec(-6, -34, 48, 22, 85, 86), jvec(-12, -32, 34, 28, 80, 86), jvec(-8, -32, 48, 24, 85, 86), jvec(-52, -46, 28, 22, 76, 80), jvec(-18, -18, 14, 12, 0, 0)],
       [[0.14, 0.44, 215, 6, 3.4, 0], [0.34, 0.64, -185, -26, 3.4, 0], [0.52, 0.88, 255, 10, 3.7, 5]], spin=360),
    FENCER: _make_art6([
        (P(B=(18, -18), R=(-88, -6, 0), L=(45, 0, -40), RL=(-52, 0, 6), LL=(40, 0, -6)), (-0.06, 0.04, -0.68, -62, 0, 0)),
        (P(B=(16, 22), R=(-92, 16, 0), L=(40, 0, -35), RL=(-44, 0, 8), LL=(34, 0, -8)), (0.08, -0.02, -0.78, -68, 12, 0)),
        (P(B=(22, -24), R=(-90, -14, 0), L=(48, 0, -42), RL=(-58, 0, 6), LL=(44, 0, -6)), (-0.08, 0.04, -0.84, -74, -10, 0)),
        (P(B=(26, 0), R=(-94, -4, 0), L=(52, 0, -46), RL=(-62, 0, 8), LL=(48, 0, -8)), (0.0, 0.02, -0.95, -82, 0, 0)),
        (P(B=(12, 0), R=(-65, -4, 0), L=(28, 0, -28), RL=(-24, 0, 4), LL=(20, 0, -4)), (0.0, 0.0, -0.35, -30, 0, 0)),
    ], [[-0.18, 0.22, 10.0, -5.0], [-0.14, 0.46, 12.0, 6.0], [-0.16, 0.64, 14.0, -6.0], [-0.20, 0.82, 16.0, 0.0], [-0.08, 0.34, 6.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-52, -38, 46, 32, 62, 0), jvec(-6, -34, 48, 22, 82, 0), jvec(-10, -34, 46, 24, 82, 0), jvec(-4, -36, 54, 22, 86, 0), jvec(-22, -24, 22, 16, 35, 0), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.12, 0.38, 34, 0, 3.2, 3], [0.34, 0.62, 36, 0, 3.4, 3], [0.54, 0.86, 40, 0, 3.8, 3]], spin=0),
    DUAL: _make_art6([
        (P(B=(12, 0), R=(-85, 88, 16), L=(-85, -88, -16), RL=(-20, 0, 12), LL=(20, 0, -12)), (0.35, 0.03, 0.05, -10, -45, 84)),
        (P(B=(-12, 0), R=(-165, 35, 22), L=(-165, -35, -22), RL=(-32, 0, 14), LL=(26, 0, -14)), (0.0, 0.32, 0.14, 48, 0, 0)),
        (P(B=(28, 0), R=(-32, -62, 0), L=(-32, 62, 0), RL=(-48, 0, 12), LL=(36, 0, -12)), (-0.38, -0.22, -0.26, -80, 35, 58)),
        (P(B=(22, 0), R=(-45, -72, 10), L=(-45, 72, -10), RL=(-40, 0, 12), LL=(30, 0, -12)), (0.38, -0.10, -0.22, -30, -45, -82)),
        (P(B=(10, 0), R=(-30, -15, 16), L=(-30, 15, -16), RL=(-16, 0, 8), LL=(16, 0, -8)), (0.0, -0.05, -0.10, -15, 0, 0)),
    ], [[-0.16, 0.25, 8.0, 0.0], [0.56, 0.45, -8.0, 0.0], [-0.24, 0.68, 16.0, 0.0], [-0.18, 0.56, 12.0, 0.0], [-0.08, 0.22, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-12, -12, 34, 34, 82, 84), jvec(-58, -58, 56, 48, -18, 0), jvec(-10, -10, 48, 24, 52, 24), jvec(-14, -14, 40, 24, 82, 84), jvec(-24, -24, 18, 16, 30, 20), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.12, 0.44, 340, 6, 3.1, 4], [0.40, 0.72, 195, 28, 3.3, 1], [0.58, 0.88, 250, 8, 3.5, 4]], spin=720),
    HEAVY: _make_art6([
        (P(B=(14, 45), R=(-92, 72, 12), L=(-92, 84, 0), RL=(-24, 0, 14), LL=(18, 0, -14)), (0.35, 0.04, 0.06, -12, -48, 84)),
        (P(B=(18, -58), R=(-88, -76, 0), L=(-88, -42, 0), RL=(-34, 0, 14), LL=(26, 0, -14)), (-0.42, 0.02, -0.22, -16, 52, 84)),
        (P(B=(-22, 0), R=(-188, 12, 12), L=(-188, -12, -12), RL=(-38, 0, 16), LL=(28, 0, -16)), (0.04, 0.44, 0.18, 66, 0, 0)),
        (P(B=(46, 0), R=(-24, -8, 0), L=(-24, 8, 0), RL=(-54, 0, 18), LL=(40, 0, -18)), (-0.04, -0.48, -0.36, -96, 0, 0)),
        (P(B=(28, 0), R=(-42, -10, 0), L=(-42, 10, 0), RL=(-32, 0, 12), LL=(24, 0, -12)), (-0.02, -0.26, -0.18, -55, 0, 0)),
    ], [[-0.18, 0.18, 8.0, 9.0], [0.82, 0.40, -10.0, -8.0], [0.68, 0.52, -8.0, 0.0], [-0.30, 0.64, 18.0, 0.0], [-0.14, 0.28, 8.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-22, -24, 40, 30, 82, 84), jvec(-10, -28, 44, 28, 84, 84), jvec(-64, -56, 60, 44, -22, 0), jvec(-8, -14, 66, 36, 56, 0), jvec(-22, -22, 34, 22, 24, 0), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.14, 0.42, 260, 8, 3.4, 0], [0.50, 0.82, 145, 82, 3.8, 2], [0.54, 0.85, 360, 4, 3.6, 4]], spin=360),
    CRUSHER: _make_art6([
        (P(B=(18, 42), R=(-90, 68, 10), L=(-90, 80, 0), RL=(-24, 0, 16), LL=(18, 0, -16)), (0.32, 0.04, 0.06, -10, -45, 82)),
        (P(B=(20, -48), R=(-86, -68, 0), L=(-86, -32, 0), RL=(-32, 0, 16), LL=(24, 0, -16)), (-0.38, 0.02, -0.20, -14, 48, 84)),
        (P(B=(-24, 0), R=(-190, 14, 14), L=(-190, -14, -14), RL=(-34, 0, 18), LL=(26, 0, -18)), (0.04, 0.46, 0.20, 70, 0, 0)),
        (P(B=(52, 0), R=(-18, -8, 0), L=(-18, 8, 0), RL=(-56, 0, 18), LL=(42, 0, -18)), (-0.04, -0.50, -0.40, -98, 0, 0)),
        (P(B=(32, 0), R=(-36, -8, 0), L=(-36, 8, 0), RL=(-34, 0, 14), LL=(26, 0, -14)), (-0.02, -0.28, -0.20, -60, 0, 0)),
    ], [[-0.20, 0.14, 8.0, 8.0], [0.68, 0.36, -8.0, -7.0], [0.54, 0.48, -6.0, 0.0], [-0.34, 0.60, 20.0, 0.0], [-0.16, 0.25, 10.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-26, -26, 42, 32, 80, 82), jvec(-12, -26, 44, 28, 82, 84), jvec(-62, -56, 56, 42, -24, 0), jvec(-8, -14, 68, 38, 60, 0), jvec(-22, -22, 34, 22, 24, 0), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.14, 0.42, 230, 10, 3.4, 0], [0.48, 0.84, 140, 84, 3.9, 2], [0.52, 0.86, 360, 4, 3.8, 4]], spin=360),
    REACH: _make_art6([
        (P(B=(14, 38), R=(-92, 55, 10), L=(-92, 70, 0), RL=(-24, 0, 12), LL=(20, 0, -12)), (0.35, 0.03, 0.05, -10, -45, 82)),
        (P(B=(18, -55), R=(-88, -72, 0), L=(-88, -40, 0), RL=(-34, 0, 12), LL=(26, 0, -12)), (-0.45, 0.0, -0.28, -18, 55, 86)),
        (P(B=(16, 52), R=(-94, 70, 10), L=(-94, 80, 0), RL=(-38, 0, 12), LL=(28, 0, -12)), (0.42, 0.02, -0.26, -16, -52, 84)),
        (P(B=(24, -12), R=(-95, -5, 0), L=(-85, 25, 0), RL=(-54, 0, 12), LL=(40, 0, -12)), (-0.04, -0.02, -0.82, -72, 0, 0)),
        (P(B=(12, -10), R=(-70, -15, 0), L=(-70, 15, 0), RL=(-22, 0, 8), LL=(18, 0, -8)), (0.0, 0.0, -0.30, -30, 0, 0)),
    ], [[-0.16, 0.22, 8.0, 8.0], [-0.14, 0.45, 12.0, -9.0], [0.22, 0.56, 10.0, 9.0], [-0.20, 0.76, 15.0, 0.0], [-0.08, 0.30, 5.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-24, -28, 38, 28, 82, 84), jvec(-8, -28, 44, 24, 85, 86), jvec(-10, -30, 44, 24, 84, -84), jvec(-4, -24, 52, 22, 84, 0), jvec(-20, -24, 24, 16, 35, 0), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.12, 0.44, 280, 10, 3.5, 0], [0.34, 0.64, -220, -14, 3.5, 0], [0.54, 0.84, 40, 0, 4.0, 3]], spin=360),
    LANCE: _make_art6([
        (P(B=(32, -8), R=(-88, -5, 0), L=(20, 10, -26), RL=(-52, 0, 10), LL=(42, 0, -10)), (-0.05, 0.02, -0.78, -68, 0, 0)),
        (P(B=(38, -12), R=(-92, -8, 0), L=(26, 10, -32), RL=(-60, 0, 10), LL=(50, 0, -10)), (-0.06, 0.04, -0.92, -82, 0, 0)),
        (P(B=(18, 45), R=(-90, 62, 12), L=(-25, 35, -15), RL=(-42, 0, 12), LL=(32, 0, -12)), (0.38, 0.04, -0.22, -14, -48, 82)),
        (P(B=(22, -52), R=(-86, -68, -10), L=(18, 10, -30), RL=(-48, 0, 12), LL=(38, 0, -12)), (-0.42, 0.02, -0.28, -18, 52, 84)),
        (P(B=(12, -12), R=(-60, -8, 0), L=(0, 10, -18), RL=(-22, 0, 6), LL=(18, 0, -6)), (0.0, 0.0, -0.32, -28, 0, 0)),
    ], [[-0.20, 0.36, 12.0, -4.0], [-0.22, 0.78, 16.0, 0.0], [0.22, 0.62, 10.0, 9.0], [-0.14, 0.52, 12.0, -9.0], [-0.06, 0.22, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-32, -28, 48, 32, 72, 0), jvec(-4, -26, 56, 24, 86, 0), jvec(-10, -30, 44, 24, 82, 84), jvec(-8, -32, 46, 22, 84, 84), jvec(-22, -22, 22, 16, 35, 0), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.12, 0.44, 36, 0, 4.0, 3], [0.42, 0.78, 210, 10, 3.5, 0]], spin=360),
    CHAIN: _make_art6([
        (P(B=(16, -42), R=(-86, -68, 0), L=(10, 0, -35), RL=(-24, 0, 12), LL=(20, 0, -12)), (-0.45, 0.0, -0.35, -18, 50, 86)),
        (P(B=(16, 42), R=(-86, 68, 0), L=(-20, 20, -25), RL=(-24, 0, 12), LL=(20, 0, -12)), (0.45, 0.0, -0.35, -18, -50, 86)),
        (P(B=(12, -55), R=(-90, -82, 10), L=(12, 0, -40), RL=(-32, 0, 14), LL=(24, 0, -14)), (-0.48, 0.02, -0.28, -16, 56, 86)),
        (P(B=(18, 60), R=(-88, 84, -10), L=(-25, 25, -30), RL=(-36, 0, 14), LL=(28, 0, -14)), (0.48, 0.02, -0.28, -16, -56, 84)),
        (P(B=(10, -25), R=(-72, -40, 0), L=(5, 0, -22), RL=(-16, 0, 8), LL=(14, 0, -8)), (-0.25, 0.0, -0.18, -12, 32, 78)),
    ], [[-0.16, 0.24, 8.0, 7.0], [-0.12, 0.44, 10.0, -8.0], [0.24, 0.56, 12.0, 9.0], [-0.14, 0.62, 12.0, -9.0], [-0.06, 0.25, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-14, -26, 38, 28, 84, 86), jvec(-14, -26, 38, 28, 84, -84), jvec(-10, -30, 44, 24, 85, 86), jvec(-10, -30, 44, 24, 85, -84), jvec(-20, -22, 20, 16, 40, 35), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.12, 0.42, 220, 12, 3.5, 0], [0.34, 0.64, -220, -14, 3.5, 0], [0.52, 0.86, 360, 6, 3.9, 4]], spin=720),
    FIST: _make_art6([
        (P(B=(18, -40), R=(-98, -15, 0), L=(-45, 30, -15), RL=(-42, 0, 10), LL=(32, 0, -10)), (-0.12, 0.05, -0.58, -28, 0, 0)),
        (P(B=(18, 40), R=(-45, -30, 15), L=(-98, 15, 0), RL=(-38, 0, 10), LL=(28, 0, -10)), (0.12, 0.05, -0.52, -24, 0, 0)),
        (P(B=(10, -35), R=(-75, -40, 25), L=(-75, 40, -25), RL=(-92, 0, 12), LL=(24, 0, -12)), (0.0, 0.14, -0.45, -20, -18, -32)),
        (P(B=(-14, 22), R=(-168, -15, 10), L=(-35, 30, -20), RL=(-48, 0, 10), LL=(36, 0, -10)), (0.08, 0.34, -0.24, 52, 0, 0)),
        (P(B=(12, -15), R=(-80, -10, 0), L=(-60, 20, -12), RL=(-22, 0, 8), LL=(18, 0, -8)), (0.0, 0.04, -0.20, -15, 0, 0)),
    ], [[-0.20, 0.25, 10.0, -6.0], [-0.14, 0.48, 12.0, 7.0], [0.28, 0.56, 6.0, -9.0], [0.68, 0.62, -10.0, 8.0], [0.12, 0.22, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-24, -48, 44, 28, 0, 0), jvec(-48, -20, 40, 28, 0, 0), jvec(-46, -46, 12, 34, 0, 0), jvec(-16, -34, 48, 22, 42, 0), jvec(-32, -32, 24, 18, 0, 0), jvec(-24, -24, 14, 12, 0, 0)],
       [[0.12, 0.40, 32, 0, 2.8, 3], [0.34, 0.62, 165, 14, 3.0, 0], [0.50, 0.84, 130, 82, 3.1, 2]], spin=360),
    THROWN: _make_art6([
        (P(B=(16, -40), R=(-80, -55, 0), L=(-80, 55, 0), RL=(-32, 0, 12), LL=(24, 0, -12)), (-0.25, 0.05, -0.5, -55, 25, 35)),
        (P(B=(12, 35), R=(-95, 35, 0), L=(-95, -35, 0), RL=(-28, 0, 12), LL=(22, 0, -12)), (0.25, 0.06, -0.45, -50, -25, -35)),
        (P(B=(-16, 0), R=(-145, 30, 25), L=(-145, -30, -25), RL=(-45, 0, 14), LL=(35, 0, -14)), (0.0, 0.22, 0.08, 30, 0, 0)),
        (P(B=(18, 0), R=(-82, -10, 0), L=(-82, 10, 0), RL=(-32, 0, 10), LL=(26, 0, -10)), (0.0, -0.05, -0.55, -62, 0, 0)),
        (P(B=(8, -10), R=(-65, -20, 0), L=(0, 0, -20), RL=(-16, 0, 8), LL=(12, 0, -8)), (-0.10, 0.02, -0.25, -30, 10, 15)),
    ], [[-0.14, 0.28, 10.0, -6.0], [-0.10, 0.42, 8.0, 6.0], [0.46, -0.18, -12.0, 0.0], [0.18, -0.28, 12.0, 0.0], [-0.04, -0.10, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-16, -16, 40, 28, 45, 30), jvec(-16, -16, 38, 28, 45, -30), jvec(-54, -54, 58, 42, -20, 0), jvec(-12, -12, 42, 26, 52, 0), jvec(-22, -24, 20, 16, 20, 0), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.14, 0.46, 240, 10, 3.0, 1], [0.48, 0.80, 36, 0, 3.4, 3]], spin=360),
    CASTER: _make_art6([
        (P(B=(-14, 0), R=(-168, 22, 24), L=(-168, -22, -24), RL=(-14, 0, 12), LL=(14, 0, -12)), (0, 0.36, 0.16, 48, 0, 0)),
        (P(B=(18, -12), R=(-92, -12, 0), L=(-92, 12, 0), RL=(-26, 0, 10), LL=(22, 0, -10)), (0, -0.14, -0.45, -45, 0, 0)),
        (P(B=(22, 14), R=(-94, 18, -10), L=(-94, -18, 10), RL=(-30, 0, 12), LL=(24, 0, -12)), (0, -0.18, -0.52, -55, 0, 0)),
        (P(B=(-16, 0), R=(-176, 28, 30), L=(-176, -28, -30), RL=(-18, 0, 14), LL=(18, 0, -14)), (0, 0.42, 0.18, 56, 0, 0)),
        (P(B=(8, 0), R=(-75, -5, 0), L=(-75, 5, 0), RL=(-10, 0, 6), LL=(10, 0, -6)), (0, -0.05, -0.20, -20, 0, 0)),
    ], [[0.14, -0.06, -8.0, 0.0], [-0.14, 0.34, 12.0, 0.0], [-0.16, 0.44, 14.0, 0.0], [0.34, 0.14, -10.0, 0.0], [0.06, 0.06, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-32, -32, 34, 34, 0, 0), jvec(-10, -10, 42, 26, 42, 0), jvec(-10, -10, 44, 26, 45, 0), jvec(-24, -24, 48, 40, -18, 0), jvec(-22, -22, 20, 16, 0, 0), jvec(-18, -18, 12, 10, 0, 0)],
       None, spin=0),
    BOW: _make_art6([
        (P(B=(-12, -22), R=(-120, -42, 0), L=(-120, 22, 0), RL=(-32, 0, 8), LL=(24, 0, -8)), (0, 0.12, 0.18, 28, 0, 0)),
        (P(B=(6, -15), R=(-100, -35, 0), L=(-100, 22, 0), RL=(-22, 0, 8), LL=(18, 0, -8)), (0, 0.04, 0.10, 14, 0, 0)),
        (P(B=(-14, -20), R=(-118, -40, 0), L=(-118, 20, 0), RL=(-34, 0, 10), LL=(26, 0, -10)), (0, 0.14, 0.22, 32, 0, 0)),
        (P(B=(8, -12), R=(-95, -30, 0), L=(-95, 20, 0), RL=(-20, 0, 6), LL=(16, 0, -6)), (0, 0.02, 0.08, 12, 0, 0)),
        (P(B=(2, -10), R=(-85, -20, 0), L=(-85, 18, 0), RL=(-8, 0, 4), LL=(8, 0, -4)), (0, 0, 0.02, 4, 0, 0)),
    ], [[0.44, -0.18, -10.0, 0.0], [0.48, -0.24, 4.0, 0.0], [0.28, -0.28, -8.0, 0.0], [-0.14, -0.18, 6.0, 0.0], [-0.05, -0.05, 2.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-52, -14, 52, 42, 0, 0), jvec(-38, -12, 46, 36, 0, 0), jvec(-52, -14, 52, 42, 0, 0), jvec(-24, -18, 38, 28, 0, 0), jvec(-20, -18, 18, 14, 0, 0), jvec(-18, -18, 12, 10, 0, 0)],
       None, spin=0),
    GUN: _make_art6([
        (P(B=(-14, 0), R=(-48, -8, 0), L=(-48, 40, 0), RL=(-24, 0, 10), LL=(22, 0, -10)), (0, 0.06, 0.18, 32, 0, 0)),
        (P(B=(-10, -25), R=(-44, -28, 0), L=(-42, 28, 0), RL=(-20, 0, 10), LL=(18, 0, -10)), (-0.12, 0.04, 0.14, 24, 14, 0)),
        (P(B=(-10, 25), R=(-44, 22, 0), L=(-42, 48, 0), RL=(-20, 0, 10), LL=(18, 0, -10)), (0.12, 0.04, 0.14, 24, -14, 0)),
        (P(B=(-18, 0), R=(-58, -8, 0), L=(-55, 40, 0), RL=(-30, 0, 12), LL=(26, 0, -12)), (0, 0.10, 0.28, 42, 0, 0)),
        (P(B=(-6, 10), R=(-34, 8, 0), L=(-34, 38, 0), RL=(-12, 0, 6), LL=(12, 0, -6)), (0.06, 0.02, 0.08, 14, -10, 0)),
    ], [[-0.14, 0.18, 8.0, -8.0], [-0.10, 0.34, 6.0, 9.0], [0.16, 0.24, -6.0, -9.0], [-0.18, -0.14, -10.0, 0.0], [-0.06, -0.05, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-16, -24, 40, 28, 0, 0), jvec(-14, -22, 36, 26, 0, 0), jvec(-14, -22, 36, 26, 0, 0), jvec(-12, -22, 46, 32, 0, 0), jvec(-20, -22, 20, 16, 0, 0), jvec(-18, -18, 12, 10, 0, 0)],
       None, spin=360),
}

for arch, spec in SKILL_SPECS.items():
    qw, qs, qfp, qsp = spec["quick"]
    skill_swing(arch, SK_QUICK, qw, qs, qfp, spin=qsp, times=[0, 0.18, 0.42, 0.58, 0.80, 1.0])
    ch0, ch1 = spec["charge"]
    skill_clip(arch, SK_CHARGE, [(rest(arch), F0), ch0, ch1], legs=True, times=[0, 0.45, 1.0], keep_end=True)
    hw, hs, hfp, hsp = spec["heavy"]
    skill_swing(arch, SK_HEAVY, hw, hs, hfp, spin=hsp, times=[0, 0.16, 0.40, 0.56, 0.78, 1.0])
    aw0, aw1 = spec["art_wind"]
    skill_clip(arch, SK_ART_WIND, [(rest(arch), F0), aw0, aw1], legs=True, times=[0, 0.45, 1.0], keep_end=True)
    art = ART_MULTI[arch]
    skill_clip(arch, SK_ART_STRIKE, art["keys"], spin=art["spin"], legs=True, times=art["times"], ease=art["ease"], roots=art["roots"], joints=art["joints"], trails=art["trails"])

# ---- Type-specific skill overrides (pose|type) for signature weapons
def override_art(arch, typ, wind_keys, strike_keys, spin=0):
    skill_clip(arch, SK_ART_WIND, [(rest(arch, typ), F0)] + wind_keys, typ=typ, legs=True, times=[0, 0.45, 1.0], keep_end=True)
    skill_clip(arch, SK_ART_STRIKE, strike_keys, typ=typ, spin=spin, legs=True, times=[0, 0.25, 0.55, 1.0])


override_art(REACH, "scythe", [
    (P(B=(8, 45), R=(-110, 65, 15), L=(-95, 75, 0), RL=(-16, 0, 8), LL=(14, 0, -8)), (0.2, 0.04, 0.1, -10, -35, 80)),
    (P(B=(14, 70), R=(-155, 85, 20), L=(-120, 85, 0), RL=(-24, 0, 12), LL=(20, 0, -12)), (0.35, 0.08, 0.14, -14, -50, 84)),
], [
    (P(B=(12, 35), R=(-95, 55, 0), L=(-95, 70, 0), RL=(-22, 0, 12), LL=(18, 0, -12)), (0.35, 0.03, 0.05, -12, -45, 84)),
    (P(B=(16, -65), R=(-85, -75, 0), L=(-85, -45, 0), RL=(-28, 0, 12), LL=(22, 0, -12)), (-0.45, 0.0, -0.3, -20, 55, 86)),
    (P(B=(10, -40), R=(-70, -50, 0), L=(-70, -25, 0), RL=(-18, 0, 8), LL=(14, 0, -8)), (-0.3, 0.0, -0.15, -12, 30, 80)),
], spin=720)

override_art(REACH, "trident", [
    (P(B=(-8, 30), R=(-145, 35, 12), L=(-65, 30, -10), RL=(10, 0, 6), LL=(-10, 0, -6)), (0.1, 0.15, 0.25, 30, 0, 0)),
    (P(B=(-16, 48), R=(-168, 45, 16), L=(-85, 40, -12), RL=(18, 0, 8), LL=(-18, 0, -8)), (0.18, 0.25, 0.4, 52, 0, -10)),
], [
    (P(B=(22, -20), R=(-105, -10, 0), L=(10, 0, -25), RL=(-38, 0, 0), LL=(28, 0, 0)), (-0.05, 0.05, -0.6, -65, 0, 0)),
    (P(B=(18, -15), R=(-90, -8, 0), L=(5, 0, -20), RL=(-28, 0, 0), LL=(22, 0, 0)), (-0.04, 0.03, -0.45, -50, 0, 0)),
    (P(B=(10, -8), R=(-65, -5, 0), L=(0, 0, -15), RL=(-16, 0, 0), LL=(12, 0, 0)), (0, 0, -0.2, -25, 0, 0)),
])

override_art(CASTER, "m_rune", [
    (P(B=(20, 0), R=(-80, 0, 0), L=(-80, 0, 0), RL=(-20, 0, 8), LL=(20, 0, -8)), (0, 0.05, 0.1, 15, 0, 0)),
    (P(B=(35, 0), R=(-145, 15, 15), L=(-145, -15, -15), RL=(-38, 0, 12), LL=(32, 0, -12)), (0, 0.25, 0.15, 40, 0, 0)),
], [
    (P(B=(45, 0), R=(-30, -5, 0), L=(-30, 5, 0), RL=(-50, 0, 14), LL=(35, 0, -14)), (0, -0.4, -0.2, -75, 0, 0)),
    (P(B=(45, 0), R=(-25, -5, 0), L=(-25, 5, 0), RL=(-50, 0, 14), LL=(35, 0, -14)), (0, -0.42, -0.22, -80, 0, 0)),
    (P(B=(25, 0), R=(-45, -5, 0), L=(-45, 5, 0), RL=(-25, 0, 8), LL=(20, 0, -8)), (0, -0.2, -0.1, -35, 0, 0)),
])

override_art(CASTER, "m_staff", [
    (P(B=(-12, 0), R=(-155, 5, 10), L=(-145, 20, 0), RL=(10, 0, 8), LL=(-10, 0, -8)), (0, 0.25, 0.1, 35, 0, 0)),
    (P(B=(-20, 0), R=(-178, 8, 15), L=(-170, 25, 0), RL=(16, 0, 10), LL=(-16, 0, -10)), (0, 0.42, 0.16, 55, 0, 0)),
], [
    (P(B=(22, 0), R=(-80, -5, 0), L=(-80, 20, 0), RL=(-26, 0, 10), LL=(20, 0, -10)), (0, -0.25, -0.45, -60, 0, 0)),
    (P(B=(28, 0), R=(-60, -5, 0), L=(-60, 20, 0), RL=(-32, 0, 10), LL=(24, 0, -10)), (0, -0.35, -0.5, -75, 0, 0)),
    (P(B=(14, 0), R=(-70, -5, 0), L=(-70, 20, 0), RL=(-16, 0, 6), LL=(14, 0, -6)), (0, -0.15, -0.25, -35, 0, 0)),
])

for gun_t, pw in (("pistol", 1.1), ("shotgun", 1.7), ("cannon", 2.2)):
    skill_clip(GUN, SK_CHARGE, [
        (rest(GUN, gun_t), F0),
        (P(B=(8, 0), R=(-20, -6, 0), L=(-20, 35, 0) if gun_t != "pistol" else (0, 0, -3)), (0, 0.02, 0.08, 8 * pw * 0.6, 0, 0)),
        (P(B=(14, -8), R=(-26, -10, 0), L=(-26, 40, 0) if gun_t != "pistol" else (0, 0, -3)), (0, 0.05, 0.14, 14 * pw * 0.6, 0, 0)),
    ], typ=gun_t, legs=True, times=[0, 0.45, 1.0], keep_end=True)
    skill_clip(GUN, SK_ART_STRIKE, [
        (P(B=(-14 * pw * 0.6, 0), R=(-45 * pw * 0.65, -8, 0), L=(-42 * pw * 0.65, 38, 0) if gun_t != "pistol" else (0, 0, -5)), fp_recoil(pw)[1]),
        (P(B=(-10 * pw * 0.5, -10), R=(-36 * pw * 0.6, -12, 0), L=(-34 * pw * 0.6, 36, 0) if gun_t != "pistol" else (0, 0, -5)), fp_recoil(pw * 0.8)[1]),
        (rest(GUN, gun_t), fp_recoil(pw)[2]),
    ], typ=gun_t, legs=True, times=[0, 0.3, 0.65, 1.0])

# ---- 7 shared multi-phase skill & invocation clips (600..606)
SKX_LEAP, SKX_SLAM, SKX_SPIN, SKX_FLURRY, SKX_CHANNEL, SKX_BACKHOP, SKX_DOMAIN_SEAL = range(600, 607)
raw_clip(SKX_LEAP, HEAVY, [
    (P(B=(15, 0), R=(-55, 10, 10), L=(-55, -10, -10), RL=(-35, 0, 8), LL=(25, 0, -8)), (0, -0.1, 0.1, -15, 0, 0)),
    (P(B=(-18, 0), R=(-175, 15, 15), L=(-175, -15, -15), RL=(-45, 0, 12), LL=(35, 0, -12)), (0, 0.35, 0.15, 55, 0, 0)),
    (P(B=(-15, 0), R=(-170, 12, 12), L=(-170, -12, -12), RL=(-30, 0, 10), LL=(25, 0, -10)), (0, 0.32, 0.12, 48, 0, 0)),
], legs=True, times=[0, 0.35, 0.7, 1.0])
raw_clip(SKX_SLAM, HEAVY, [
    (P(B=(-15, 0), R=(-175, 10, 10), L=(-175, -10, -10), RL=(-20, 0, 12), LL=(15, 0, -12)), (0, 0.35, 0.15, 55, 0, 0)),
    (P(B=(48, 0), R=(-25, -10, 0), L=(-25, 10, 0), RL=(-50, 0, 14), LL=(35, 0, -14)), (0, -0.45, -0.35, -95, 0, 0)),
    (P(B=(40, 0), R=(-32, -10, 0), L=(-32, 10, 0), RL=(-38, 0, 12), LL=(28, 0, -12)), (0, -0.35, -0.25, -75, 0, 0)),
], legs=True, times=[0, 0.25, 0.65, 1.0])
raw_clip(SKX_SPIN, BLADE, [
    (P(B=(8, 40), R=(-90, 65, 15), L=(-90, -65, -15), RL=(-16, 0, 10), LL=(16, 0, -10)), (0.35, 0.03, 0.05, -10, -45, 84)),
    (P(B=(8, 0), R=(-90, 0, 20), L=(-90, 0, -20), RL=(-16, 0, 12), LL=(16, 0, -12)), (0, 0, -0.2, -15, 0, 86)),
    (P(B=(8, -40), R=(-90, -65, -15), L=(-90, 65, 15), RL=(-16, 0, 10), LL=(16, 0, -10)), (-0.35, 0.03, -0.2, -12, 45, 84)),
], spin=720, legs=True, times=[0, 0.3, 0.7, 1.0])
raw_clip(SKX_FLURRY, FENCER, [
    (P(B=(14, -20), R=(-35, -5, 0), L=(35, 0, -35), RL=(-35, 0, 0), LL=(25, 0, 0)), (-0.05, 0.02, -0.75, -65, 0, 0)),
    (P(B=(14, 20), R=(-45, 20, 0), L=(35, 0, -35), RL=(-30, 0, 0), LL=(20, 0, 0)), (0.08, -0.04, -0.65, -55, 15, 0)),
    (P(B=(18, -15), R=(-25, -10, 0), L=(40, 0, -40), RL=(-45, 0, 0), LL=(35, 0, 0)), (-0.06, 0.04, -0.8, -70, -10, 0)),
], legs=True, times=[0, 0.28, 0.62, 1.0])
raw_clip(SKX_CHANNEL, CASTER, [
    (P(B=(-12, 0), R=(-165, 15, 18), L=(-165, -15, -18), RL=(-10, 0, 8), LL=(10, 0, -8)), (0, 0.35, 0.15, 45, 0, 0)),
    (P(B=(-16, 0), R=(-178, 22, 24), L=(-178, -22, -24), RL=(-14, 0, 10), LL=(14, 0, -10)), (0, 0.42, 0.18, 55, 0, 0)),
    (P(B=(-10, 0), R=(-155, 12, 14), L=(-155, -12, -14), RL=(-8, 0, 6), LL=(8, 0, -6)), (0, 0.3, 0.12, 38, 0, 0)),
], legs=True, times=[0, 0.35, 0.72, 1.0])
raw_clip(SKX_BACKHOP, BOW, [
    (P(B=(-16, -20), R=(-110, -20, 0), L=(-110, 25, 0), RL=(-35, 0, 8), LL=(25, 0, -8)), (0, 0.12, 0.14, 22, 0, 0)),
    (P(B=(-12, -15), R=(-95, -40, 0), L=(-95, 22, 0), RL=(-25, 0, 6), LL=(20, 0, -6)), (0, 0.04, 0.1, 14, 0, 0)),
    (P(B=(4, -10), R=(-85, -20, 0), L=(-85, 18, 0), RL=(-10, 0, 4), LL=(10, 0, -4)), (0, 0, 0.04, 5, 0, 0)),
], legs=True, times=[0, 0.35, 0.7, 1.0], ease=[2, 0, 0], roots=[[0.22, -0.32, -8.0, 0.0], [0.16, -0.22, -5.0, 0.0], [0.04, -0.05, 0.0, 0.0], [0.0, 0.0, 0.0, 0.0]])
raw_clip(SKX_DOMAIN_SEAL, CASTER, [
    (P(B=(14, 0), R=(-65, -28, 12), L=(-65, 28, -12), RL=(-16, 0, 10), LL=(14, 0, -10)), (0, -0.05, 0.12, 12, 0, 0)),
    (P(B=(20, 0), R=(-85, -36, 18), L=(-85, 36, -18), RL=(-22, 0, 12), LL=(18, 0, -12)), (0, 0.05, 0.18, 20, 0, 0)),
    (P(B=(-14, 0), R=(-165, 25, 22), L=(-165, -25, -22), RL=(10, 0, 14), LL=(-10, 0, -14)), (0, 0.32, 0.08, 42, 0, 0)),
], legs=True, times=[0, 0.4, 0.78, 1.0], ease=[1, 2, 3], roots=[[-0.12, 0.0, 4.0, 0.0], [-0.18, -0.06, 6.0, 0.0], [0.10, 0.08, -8.0, 0.0], [0.0, 0.0, 0.0, 0.0]])

# ---- 14 Archetype Weapon Ultimate clips (700..713) - Multi-Act 8-to-10-Frame Choreographies
def _ult_spec(keys, spin, times, roots, joints, trails, ease=None):
    return {"keys": keys, "spin": spin, "times": times, "roots": roots, "joints": joints, "trails": trails, "ease": ease}


def _upgrade_ult(arch, keys5, sp, old_times):
    # Clean builder for archetypes using 9-keyframe cinematic template derived from their signature style
    k0, k1, k2, k3, k4 = keys5
    mid_air = (P(B=(-16, 0), R=(-168, 22, 18), L=(-168, -22, -18), RL=(-42, 0, 12), LL=(32, 0, -12)), (0.0, 0.32, 0.14, 48, 0, 0))
    settle_p = (blend(k4[0], rest(arch), 0.55), tuple(x * 0.45 for x in k4[1]))
    keys9 = [k0, k1, k2, mid_air, k3, k2, k4, settle_p, (rest(arch), F0)]
    times = [0.0, 0.14, 0.28, 0.40, 0.52, 0.64, 0.76, 0.88, 1.0]
    w = min(1.4, WEIGHT.get(arch, 1.0))
    roots = [
        [-0.22 * w, -0.14, 10.0, -8.0], [-0.30 * w, -0.18, 12.0, -10.0],
        [-0.14 * w, 0.48 * w, 14.0, 10.0], [0.72 * w, 0.56 * w, -10.0, 0.0],
        [-0.20 * w, 0.68 * w, 16.0, -9.0], [-0.26 * w, 0.76 * w, 16.0, 9.0],
        [-0.10 * w, 0.34 * w, 6.0, 0.0], [-0.04 * w, 0.12 * w, 2.0, 0.0], [0.0, 0.0, 0.0, 0.0],
    ]
    if arch in (BOW, GUN, CASTER):
        trs = None
        horiz = False
    elif arch in (FENCER, LANCE):
        trs = [[0.24, 0.48, 34, 0, 3.6, 3], [0.46, 0.72, 38, 0, 4.0, 3], [0.60, 0.90, 220, 10, 3.8, 4 if arch == LANCE else 3]]
        horiz = False
    elif arch in (CRUSHER,):
        trs = [[0.24, 0.50, 260, 10, 3.8, 0], [0.48, 0.82, 150, 84, 4.4, 2], [0.54, 0.88, 360, 4, 4.5, 4]]
        horiz = False
    elif arch == THROWN:
        trs = [[0.22, 0.48, 260, 12, 3.3, 1], [0.46, 0.74, 340, 8, 3.6, 4], [0.60, 0.88, 40, 0, 3.8, 3]]
        horiz = False
    elif arch == FIST:
        trs = [[0.22, 0.44, 34, 0, 2.9, 3], [0.44, 0.70, 240, 12, 3.2, 4], [0.58, 0.86, 145, 82, 3.5, 2]]
        horiz = False
    else:
        trs = [[0.24, 0.50, 220, 10, 3.5, 0], [0.42, 0.68, -210, -24, 3.6, 0], [0.58, 0.90, 340, 8, 4.1, 4 if sp >= 720 else 1]]
        horiz = True

    if horiz:
        jts = [
            jvec(-58, -50, 48, 36, 76, 80), jvec(-76, -64, 62, 48, 82, 84),
            jvec(-8, -32, 48, 22, 85, 86), jvec(-56, -48, 56, 44, -22, 0),
            jvec(-8, -32, 48, 24, 85, -86), jvec(-6, -34, 50, 22, 85, 86),
            jvec(-24, -24, 24, 18, 48, 44), jvec(-20, -20, 16, 14, 18, 16), jvec(-18, -18, 12, 10, 0, 0),
        ]
    elif arch == CRUSHER:
        jts = [
            jvec(-58, -52, 48, 36, 76, 80), jvec(-72, -62, 58, 44, 80, 82),
            jvec(-10, -28, 44, 24, 84, 84), jvec(-64, -56, 62, 48, -24, 0),
            jvec(-6, -12, 68, 40, 62, 0), jvec(-10, -16, 58, 34, 55, 0),
            jvec(-24, -24, 36, 24, 25, 0), jvec(-20, -20, 18, 14, 8, 0), jvec(-18, -18, 12, 10, 0, 0),
        ]
    else:
        jts = [
            jvec(-58, -50, 48, 36, 10, 0), jvec(-74, -62, 60, 46, 24, 0),
            jvec(-8, -28, 50, 22, 74, 0), jvec(-54, -48, 56, 42, -18, 0),
            jvec(-6, -30, 54, 24, 82, 0), jvec(-8, -28, 52, 24, 64, 0),
            jvec(-24, -22, 24, 18, 24, 0), jvec(-20, -20, 16, 14, 8, 0), jvec(-18, -18, 12, 10, 0, 0),
        ]
    return _ult_spec(keys9, max(360, sp) if arch not in (CASTER, BOW) else sp, times, roots, jts, trs, ease=[1, 2, 2, 2, 2, 3, 0, 0])


ULT_CUSTOM = {
    IAI: _ult_spec([
        (P(B=(34, -54), R=(-18, -58, -12), L=(-34, 42, 10), RL=(-48, 0, 8), LL=(40, 0, -8)), (-0.34, -0.12, 0.10, -14, 48, -82)),
        (P(B=(40, -64), R=(-16, -64, -14), L=(-38, 48, 12), RL=(-56, 0, 10), LL=(46, 0, -10)), (-0.42, -0.16, 0.14, -16, 60, -86)),
        (P(B=(20, 68), R=(-90, 88, 16), L=(12, 0, -48), RL=(-58, 0, 10), LL=(48, 0, -10)), (0.48, 0.02, -0.32, -20, -64, -86)),
        (P(B=(-12, -38), R=(-116, -68, -14), L=(-28, 36, -24), RL=(-34, 0, 14), LL=(26, 0, -14)), (-0.40, 0.14, -0.26, -16, 56, -86)),
        (P(B=(24, 62), R=(-86, 84, 14), L=(14, 0, -44), RL=(-52, 0, 10), LL=(42, 0, -10)), (0.46, 0.02, -0.28, -18, -62, -88)),
        (P(B=(22, -68), R=(-86, -84, -14), L=(-20, 32, -26), RL=(-44, 0, 10), LL=(34, 0, -10)), (-0.48, 0.02, -0.28, -18, 62, -92)),
        (P(B=(26, -42), R=(-18, -56, -12), L=(-34, 44, 10), RL=(-44, 0, 8), LL=(36, 0, -8)), (-0.32, -0.12, 0.08, -14, 42, -80)),
        (P(B=(18, -32), R=(-20, -48, -10), L=(-30, 40, 8), RL=(-30, 0, 6), LL=(24, 0, -6)), (-0.22, -0.08, 0.06, -10, 28, -76)),
        (rest(IAI), F0),
    ], 720, [0.0, 0.16, 0.28, 0.40, 0.52, 0.62, 0.74, 0.86, 1.0],
       [[-0.26, -0.14, 10.0, -8.0], [-0.34, -0.20, 14.0, -10.0], [-0.14, 0.72, 16.0, 11.0], [0.52, 0.55, -8.0, -12.0], [0.08, 0.42, 14.0, 10.0], [-0.22, 0.30, 16.0, -10.0], [-0.20, 0.18, 8.0, -4.0], [-0.10, 0.08, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-64, -56, 56, 44, 82, 82), jvec(-74, -64, 68, 54, 86, 86), jvec(-6, -32, 48, 22, 85, 86), jvec(-10, -34, 40, 28, 82, 86), jvec(-6, -32, 46, 22, 85, 86), jvec(-8, -34, 44, 24, 84, 86), jvec(-60, -52, 54, 42, 82, 82), jvec(-42, -38, 28, 22, 55, 58), jvec(-18, -18, 14, 12, 0, 0)],
       [[0.22, 0.46, 220, 6, 3.6, 0], [0.36, 0.60, -200, -26, 3.6, 0], [0.48, 0.74, 260, 10, 3.9, 1], [0.58, 0.88, 300, 12, 4.2, 5], [0.72, 0.96, 360, 0, 4.4, 5]],
       ease=[1, 2, 2, 2, 2, 3, 0, 0]),
    HEAVY: _ult_spec([
        (P(B=(16, 48), R=(-92, 68, 12), L=(-92, 80, 0), RL=(-24, 0, 14), LL=(18, 0, -14)), (0.35, 0.05, 0.08, -12, -45, 82)),
        (P(B=(20, -60), R=(-88, -78, 0), L=(-88, -44, 0), RL=(-34, 0, 14), LL=(26, 0, -14)), (-0.42, 0.02, -0.22, -16, 52, 84)),
        (P(B=(-18, 35), R=(-175, 38, 14), L=(-175, 18, -10), RL=(-36, 0, 16), LL=(28, 0, -16)), (0.10, 0.36, 0.16, 56, -15, -24)),
        (P(B=(-28, 0), R=(-190, 8, 8), L=(-190, -8, -8), RL=(-46, 0, 16), LL=(34, 0, -16)), (0.02, 0.48, 0.22, 72, 0, 0)),
        (P(B=(48, 0), R=(-22, -8, 0), L=(-22, 8, 0), RL=(-56, 0, 18), LL=(42, 0, -18)), (-0.04, -0.50, -0.40, -98, 0, 0)),
        (P(B=(44, 0), R=(-26, -8, 0), L=(-26, 8, 0), RL=(-52, 0, 18), LL=(38, 0, -18)), (-0.03, -0.46, -0.35, -92, 0, 0)),
        (P(B=(32, 0), R=(-38, -8, 0), L=(-38, 8, 0), RL=(-36, 0, 14), LL=(28, 0, -14)), (-0.02, -0.32, -0.22, -68, 0, 0)),
        (P(B=(16, 0), R=(-48, -10, 0), L=(-48, 10, 0), RL=(-20, 0, 10), LL=(16, 0, -10)), (0.0, -0.15, -0.10, -32, 0, 0)),
        (rest(HEAVY), F0),
    ], 360, [0.0, 0.18, 0.30, 0.44, 0.56, 0.66, 0.76, 0.88, 1.0],
       [[-0.22, -0.16, 8.0, -8.0], [-0.16, 0.35, 12.0, 10.0], [0.55, 0.38, -8.0, -6.0], [1.20, 0.45, -14.0, 0.0], [-0.34, 0.65, 22.0, 0.0], [-0.30, 0.60, 18.0, 0.0], [-0.20, 0.38, 10.0, 0.0], [-0.08, 0.14, 4.0, 0.0], [0.0, 0.0, 0.0, 0.0]],
       [jvec(-52, -44, 46, 36, 78, 82), jvec(-10, -26, 44, 26, 84, 84), jvec(-62, -56, 56, 44, -18, 0), jvec(-72, -64, 62, 48, -26, 0), jvec(-6, -12, 68, 42, 62, 0), jvec(-10, -16, 62, 36, 58, 0), jvec(-22, -22, 40, 26, 32, 0), jvec(-20, -20, 20, 16, 12, 0), jvec(-18, -18, 12, 10, 0, 0)],
       [[0.22, 0.46, 280, 8, 3.8, 0], [0.54, 0.84, 150, 84, 4.4, 2], [0.60, 0.90, 360, 4, 4.6, 4], [0.66, 0.94, 140, 84, 4.0, 2]],
       ease=[1, 2, 2, 2, 2, 3, 0, 0]),
}

ULT_CLIPS = {
    BLADE: ([
        (P(B=(10, 45), R=(-120, 75, 15), L=(-30, 35, -10), RL=(-15, 0, 8), LL=(12, 0, -8)), (0.25, 0.05, 0.1, -10, -35, 80)),
        (P(B=(-12, 70), R=(-165, 85, 25), L=(-60, 55, -10), RL=(18, 0, 10), LL=(-18, 0, -10)), (0.4, 0.08, 0.15, -14, -55, 84)),
        (P(B=(18, 0), R=(-95, 10, 0), L=(0, 0, -45), RL=(-35, 0, 12), LL=(28, 0, -12)), (0, 0, -0.2, -18, 0, 86)),
        (P(B=(24, -70), R=(-80, -85, -15), L=(15, 0, -35), RL=(-40, 0, 12), LL=(32, 0, -12)), (-0.45, -0.05, -0.25, -22, 60, 86)),
        (P(B=(14, -50), R=(-70, -60, -10), L=(10, 0, -25), RL=(-20, 0, 8), LL=(16, 0, -8)), (-0.3, -0.02, -0.15, -12, 35, 80)),
    ], 720, [0, 0.22, 0.42, 0.58, 0.78, 1.0]),
    IAI: ([
        (P(B=(36, -56), R=(-18, -58, -12), L=(-34, 42, 10), RL=(-48, 0, 8), LL=(40, 0, -8)), (-0.34, -0.12, 0.10, -14, 48, -82)),
        (P(B=(40, -64), R=(-16, -64, -14), L=(-38, 48, 12), RL=(-56, 0, 10), LL=(46, 0, -10)), (-0.42, -0.16, 0.14, -16, 60, -86)),
        (P(B=(22, 68), R=(-92, 88, 16), L=(12, 0, -48), RL=(-58, 0, 10), LL=(48, 0, -10)), (0.48, 0.02, -0.30, -20, -64, -86)),
        (P(B=(18, -68), R=(-86, -84, -14), L=(-20, 32, -26), RL=(-40, 0, 8), LL=(32, 0, -8)), (-0.48, 0.02, -0.26, -18, 62, -94)),
        (P(B=(16, -34), R=(-22, -52, -10), L=(-32, 42, 8), RL=(-34, 0, 6), LL=(28, 0, -6)), (-0.26, -0.10, 0.08, -12, 36, -78)),
    ], 360, [0, 0.22, 0.40, 0.58, 0.78, 1.0]),
    FENCER: ([
        (P(B=(12, 45), R=(25, 45, 0), L=(40, 0, -40), RL=(-22, 0, 0), LL=(18, 0, 0)), (0, -0.08, 0.36, -24, 0, 0)),
        (P(B=(24, -20), R=(-25, -5, 0), L=(50, 0, -45), RL=(-60, 0, 0), LL=(45, 0, 0)), (-0.06, 0.04, -0.82, -72, 0, 0)),
        (P(B=(20, 35), R=(-45, 30, 0), L=(45, 0, -40), RL=(-45, 0, 0), LL=(35, 0, 0)), (0.1, -0.05, -0.75, -65, 18, 0)),
        (P(B=(28, -25), R=(-25, -10, 0), L=(52, 0, -45), RL=(-65, 0, 0), LL=(48, 0, 0)), (-0.08, 0.04, -0.85, -75, -12, 0)),
        (P(B=(10, 10), R=(-35, 10, 0), L=(25, 0, -30), RL=(-20, 0, 0), LL=(15, 0, 0)), (0, 0, -0.35, -30, 0, 0)),
    ], 360, [0, 0.22, 0.4, 0.56, 0.74, 1.0]),
    DUAL: ([
        (P(B=(24, 35), R=(-30, 50, 45), L=(-30, -50, -45), RL=(-28, 0, 12), LL=(24, 0, -12)), (0.35, 0.1, 0.15, 25, -35, -60)),
        (P(B=(8, 0), R=(-15, 0, 88), L=(-15, 0, -88), RL=(-15, 0, 12), LL=(15, 0, -12)), (0.35, 0.05, -0.1, -10, -40, -85)),
        (P(B=(12, 0), R=(-170, 25, 25), L=(-170, -25, -25), RL=(-25, 0, 12), LL=(25, 0, -12)), (0, 0.35, -0.15, -40, 0, 0)),
        (P(B=(26, 0), R=(-35, -55, 0), L=(-35, 55, 0), RL=(-38, 0, 12), LL=(28, 0, -12)), (-0.35, -0.25, -0.25, -80, 30, 55)),
        (P(B=(14, 0), R=(-25, 0, 30), L=(-25, 0, -30), RL=(-16, 0, 8), LL=(16, 0, -8)), (0, -0.1, -0.1, -25, 0, 0)),
    ], 1080, [0, 0.2, 0.45, 0.62, 0.80, 1.0]),
    HEAVY: ([
        (P(B=(-18, 45), R=(-178, 40, 15), L=(-175, 20, -10), RL=(22, 0, 14), LL=(-20, 0, -14)), (0.12, 0.38, 0.18, 58, -15, -25)),
        (P(B=(-25, 0), R=(-185, 10, 12), L=(-185, -10, -12), RL=(-40, 0, 14), LL=(30, 0, -14)), (0.04, 0.45, 0.2, 68, 0, 0)),
        (P(B=(42, 0), R=(-30, -10, 0), L=(-30, 10, 0), RL=(-48, 0, 14), LL=(35, 0, -14)), (0.05, -0.48, -0.38, -95, 0, 0)),
        (P(B=(35, -55), R=(-45, -60, 0), L=(-45, -35, 0), RL=(-35, 0, 14), LL=(25, 0, -14)), (-0.38, -0.25, -0.22, -75, 35, 65)),
        (P(B=(20, -25), R=(-55, -25, 0), L=(-55, 15, 0), RL=(-20, 0, 10), LL=(15, 0, -10)), (-0.15, -0.15, -0.12, -35, 15, 30)),
    ], 360, [0, 0.24, 0.44, 0.60, 0.78, 1.0]),
    CRUSHER: ([
        (P(B=(-22, 0), R=(-185, 15, 14), L=(-185, -15, -14), RL=(18, 0, 16), LL=(-18, 0, -16)), (0.05, 0.44, 0.18, 68, 0, 0)),
        (P(B=(-28, 0), R=(-188, 18, 16), L=(-188, -18, -16), RL=(-35, 0, 16), LL=(25, 0, -16)), (0.05, 0.48, 0.22, 72, 0, 0)),
        (P(B=(52, 0), R=(-18, -8, 0), L=(-18, 8, 0), RL=(-52, 0, 18), LL=(40, 0, -18)), (-0.04, -0.5, -0.4, -98, 0, 0)),
        (P(B=(45, 0), R=(-25, -8, 0), L=(-25, 8, 0), RL=(-42, 0, 16), LL=(32, 0, -16)), (-0.02, -0.38, -0.28, -82, 0, 0)),
        (P(B=(25, 0), R=(-45, -8, 0), L=(-45, 8, 0), RL=(-24, 0, 12), LL=(18, 0, -12)), (0, -0.2, -0.15, -40, 0, 0)),
    ], 0, [0, 0.22, 0.42, 0.58, 0.78, 1.0]),
    REACH: ([
        (P(B=(-10, 55), R=(-145, 70, 22), L=(-120, 80, 0), RL=(-20, 0, 12), LL=(18, 0, -12)), (0.35, 0.05, 0.15, -10, -42, 80)),
        (P(B=(12, 35), R=(-95, 55, 0), L=(-95, 75, 0), RL=(-28, 0, 14), LL=(22, 0, -14)), (0.38, 0.04, 0.05, -12, -50, 82)),
        (P(B=(20, -65), R=(-90, -78, 0), L=(-90, -45, 0), RL=(-38, 0, 14), LL=(28, 0, -14)), (-0.48, 0.0, -0.32, -20, 58, 86)),
        (P(B=(24, 0), R=(-105, -5, 0), L=(-95, 25, 0), RL=(-40, 0, 12), LL=(30, 0, -12)), (-0.05, -0.12, -0.45, -55, 0, 45)),
        (P(B=(10, -25), R=(-70, -35, 0), L=(-70, -10, 0), RL=(-18, 0, 8), LL=(14, 0, -8)), (-0.2, -0.05, -0.2, -20, 25, 45)),
    ], 720, [0, 0.2, 0.42, 0.58, 0.78, 1.0]),
    LANCE: ([
        (P(B=(25, 32), R=(25, 32, 18), L=(-55, 50, 0), RL=(-32, 0, 14), LL=(28, 0, -14)), (0.08, -0.1, 0.36, -24, 0, 0)),
        (P(B=(38, -10), R=(-90, -5, 0), L=(22, 10, -28), RL=(-58, 0, 10), LL=(48, 0, -10)), (-0.05, 0.02, -0.88, -78, 0, 0)),
        (P(B=(42, -12), R=(-92, -8, 0), L=(28, 10, -32), RL=(-62, 0, 10), LL=(52, 0, -10)), (-0.06, 0.04, -0.92, -82, 0, 0)),
        (P(B=(30, -8), R=(-80, -6, 0), L=(18, 10, -22), RL=(-42, 0, 10), LL=(35, 0, -10)), (-0.04, 0.02, -0.65, -55, 0, 0)),
        (P(B=(14, -4), R=(-50, -4, 0), L=(5, 15, -15), RL=(-20, 0, 6), LL=(16, 0, -6)), (0, 0, -0.3, -25, 0, 0)),
    ], 360, [0, 0.22, 0.42, 0.62, 0.80, 1.0]),
    CHAIN: ([
        (P(B=(12, 55), R=(-155, 85, 35), L=(-35, 30, -30), RL=(-20, 0, 10), LL=(18, 0, -10)), (0.35, 0.10, 0.12, -10, -48, 82)),
        (P(B=(18, -55), R=(-85, -75, 0), L=(10, 0, -38), RL=(-28, 0, 14), LL=(22, 0, -14)), (-0.48, 0.0, -0.35, -18, 56, 86)),
        (P(B=(18, 55), R=(-85, 75, 0), L=(-20, 20, -30), RL=(-28, 0, 14), LL=(22, 0, -14)), (0.48, 0.0, -0.35, -18, -56, 86)),
        (P(B=(28, 0), R=(-45, -15, 0), L=(-45, 15, 0), RL=(-38, 0, 12), LL=(28, 0, -12)), (0, -0.2, -0.45, -60, 0, 40)),
        (P(B=(12, -20), R=(-65, -30, 0), L=(5, 0, -20), RL=(-16, 0, 8), LL=(14, 0, -8)), (-0.2, -0.05, -0.2, -22, 25, 45)),
    ], 1080, [0, 0.2, 0.42, 0.60, 0.78, 1.0]),
    FIST: ([
        (P(B=(26, 48), R=(-20, 48, 25), L=(-100, 40, -18), RL=(-34, 0, 12), LL=(28, 0, -12)), (0.25, -0.18, 0.3, 20, -25, 0)),
        (P(B=(20, -40), R=(-98, -15, 0), L=(-45, 30, -15), RL=(-42, 0, 10), LL=(32, 0, -10)), (-0.1, 0.05, -0.55, -25, 0, 0)),
        (P(B=(20, 40), R=(-45, -30, 15), L=(-98, 15, 0), RL=(-38, 0, 10), LL=(28, 0, -10)), (0.12, 0.05, -0.48, -22, 0, 0)),
        (P(B=(28, -45), R=(-115, -20, 0), L=(-25, 35, -25), RL=(-52, 0, 12), LL=(40, 0, -12)), (-0.1, 0.1, -0.75, -45, 0, 0)),
        (P(B=(15, -20), R=(-90, -10, 0), L=(-50, 20, -15), RL=(-25, 0, 8), LL=(20, 0, -8)), (-0.05, 0.05, -0.35, -20, 0, 0)),
    ], 0, [0, 0.22, 0.38, 0.54, 0.72, 1.0]),
    THROWN: ([
        (P(B=(-15, 0), R=(-175, 25, 30), L=(-175, -25, -30), RL=(-18, 0, 12), LL=(18, 0, -12)), (0.15, 0.3, 0.25, 48, -20, -35)),
        (P(B=(16, -45), R=(-80, -60, 0), L=(-80, 60, 0), RL=(-32, 0, 12), LL=(24, 0, -12)), (-0.28, 0.05, -0.55, -60, 28, 40)),
        (P(B=(14, 45), R=(-95, 50, 0), L=(-95, -50, 0), RL=(-28, 0, 12), LL=(22, 0, -12)), (0.28, 0.08, -0.5, -55, -28, -40)),
        (P(B=(20, 0), R=(-95, -5, 0), L=(-95, 5, 0), RL=(-35, 0, 10), LL=(25, 0, -10)), (0, -0.1, -0.65, -70, 0, 0)),
        (P(B=(8, 0), R=(-65, -10, 0), L=(0, 0, -15), RL=(-14, 0, 6), LL=(12, 0, -6)), (0, 0, -0.25, -25, 0, 0)),
    ], 360, [0, 0.24, 0.42, 0.60, 0.78, 1.0]),
    CASTER: ([
        (P(B=(-18, 0), R=(-178, 25, 28), L=(-178, -25, -28), RL=(-14, 0, 12), LL=(14, 0, -12)), (0, 0.4, 0.2, 52, 0, 0)),
        (P(B=(-22, 0), R=(-184, 30, 34), L=(-184, -30, -34), RL=(-18, 0, 14), LL=(18, 0, -14)), (0, 0.48, 0.24, 62, 0, 0)),
        (P(B=(22, 0), R=(-88, -10, 0), L=(-88, 10, 0), RL=(-30, 0, 12), LL=(24, 0, -12)), (0, -0.2, -0.5, -55, 0, 0)),
        (P(B=(18, 0), R=(-82, -18, 8), L=(-82, 18, -8), RL=(-24, 0, 10), LL=(20, 0, -10)), (0, -0.15, -0.4, -45, 0, 0)),
        (P(B=(8, 0), R=(-65, -5, 0), L=(-65, 5, 0), RL=(-10, 0, 6), LL=(10, 0, -6)), (0, -0.05, -0.18, -20, 0, 0)),
    ], 0, [0, 0.24, 0.44, 0.62, 0.80, 1.0]),
    BOW: ([
        (P(B=(-18, -32), R=(-135, -5, 0), L=(-135, 28, 0), RL=(-18, 0, 10), LL=(20, 0, -10)), (-0.08, 0.22, 0.18, 28, 0, 0)),
        (P(B=(-24, -36), R=(-148, -5, 0), L=(-145, 32, 0), RL=(-24, 0, 12), LL=(24, 0, -12)), (-0.1, 0.28, 0.22, 36, 0, 0)),
        (P(B=(6, -20), R=(-130, -45, 0), L=(-130, 22, 0), RL=(-16, 0, 8), LL=(16, 0, -8)), (0, 0.12, 0.22, 34, 0, 0)),
        (P(B=(10, -15), R=(-95, -35, 0), L=(-95, 22, 0), RL=(-12, 0, 6), LL=(12, 0, -6)), (0, 0.04, 0.1, 14, 0, 0)),
        (P(B=(4, -10), R=(-80, -20, 0), L=(-80, 18, 0), RL=(-6, 0, 4), LL=(6, 0, -4)), (0, 0, 0.04, 5, 0, 0)),
    ], 0, [0, 0.24, 0.44, 0.60, 0.78, 1.0]),
    GUN: ([
        (P(B=(16, 35), R=(-45, 50, 15), L=(-30, 40, 0), RL=(-24, 0, 10), LL=(20, 0, -10)), (0.2, 0.1, 0.12, 24, -35, -45)),
        (P(B=(-10, -20), R=(-44, -22, 0), L=(-42, 35, 0), RL=(-18, 0, 8), LL=(18, 0, -8)), (-0.1, 0.04, 0.14, 24, 15, 0)),
        (P(B=(-10, 20), R=(-44, 18, 0), L=(-42, 42, 0), RL=(-18, 0, 8), LL=(18, 0, -8)), (0.1, 0.04, 0.14, 24, -15, 0)),
        (P(B=(-20, 0), R=(-58, -8, 0), L=(-55, 40, 0), RL=(-28, 0, 12), LL=(26, 0, -12)), (0, 0.08, 0.24, 38, 0, 0)),
        (P(B=(-8, 0), R=(-32, -8, 0), L=(-32, 40, 0), RL=(-12, 0, 6), LL=(12, 0, -6)), (0, 0.02, 0.08, 12, 0, 0)),
    ], 360, [0, 0.22, 0.38, 0.54, 0.72, 1.0]),
}

for arch, (keys, sp, times) in ULT_CLIPS.items():
    spec_u = ULT_CUSTOM.get(arch) or _upgrade_ult(arch, keys, sp, times)
    raw_clip(ULT_BASE + arch, arch, spec_u["keys"], spin=spec_u["spin"], legs=True, times=spec_u["times"], ease=spec_u["ease"], roots=spec_u["roots"], joints=spec_u["joints"], trails=spec_u["trails"], keep_end=True)


def validate():
    seen = set()
    for c in CLIPS:
        t = c["t"]
        assert t[0] == 0 and t[-1] == 1 and all(a < b for a, b in zip(t, t[1:])), c["pose"]
        assert all(len(k) == 20 for k in c["k"]) and len(c["k"]) == len(t), c["pose"]
        key = (c["pose"], c.get("type", ""))
        assert key not in seen, key
        seen.add(key)
    for arch in (BLADE, IAI, FENCER, DUAL, HEAVY, CRUSHER, REACH, LANCE, CHAIN, THROWN):
        assert (pose_id(arch, 0), "") in seen and (pose_id(arch, P_FINISH), "") in seen, NAMES[arch]
    for arch, st in ((THROWN, P_THROW), (CASTER, P_CAST), (CASTER, P_FINISH), (GUN, P_RELOAD)):
        assert any(p == pose_id(arch, st) for p, _ in seen), (NAMES[arch], st)
    for arch in range(14):
        for kind in range(SKILL_SLOTS):
            assert (SKILL_BASE + arch * SKILL_SLOTS + kind, "") in seen, (NAMES[arch], kind)
        assert (ULT_BASE + arch, "") in seen, ("ult", NAMES[arch])
    for p in range(600, 607):
        assert (p, "") in seen, ("extra", p)


def write(path):
    holds = []
    for (arch, typ), p in sorted(HOLD.items()):
        h = {"arch": arch, "k": vec(p)}
        if typ:
            h["type"] = typ
        holds.append(h)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write('{\n"clips": [\n')
        f.write(",\n".join(json.dumps(c, separators=(",", ":")) for c in CLIPS))
        f.write('\n],\n"hold": [\n')
        f.write(",\n".join(json.dumps(h, separators=(",", ":")) for h in holds))
        f.write("\n]\n}\n")


# --------------------------------------------------------------------------- preview
def smooth(u):
    return u * u * (3 - 2 * u)


def sample(c, x):
    t, k = c["t"], c["k"]
    for i in range(1, len(t)):
        if x <= t[i]:
            u = smooth((x - t[i - 1]) / max(1e-4, t[i] - t[i - 1]))
            return [a + (b - a) * u for a, b in zip(k[i - 1], k[i])]
    return list(k[-1])


def rot(v, x, y, z):
    """ModelRenderer order: vertex -> Rx -> Ry -> Rz."""
    a, b, c = v
    cb, sb = math.cos(x), math.sin(x)
    b, c = b * cb - c * sb, b * sb + c * cb
    cy, sy = math.cos(y), math.sin(y)
    a, c = a * cy + c * sy, -a * sy + c * cy
    cz, sz = math.cos(z), math.sin(z)
    a, b = a * cz - b * sz, a * sz + b * cz
    return (a, b, c)


def add(a, b):
    return tuple(x + y for x, y in zip(a, b))


def figure(v, spin_deg=0.0):
    """Segments (name, p0, p1) of the stick figure in model space (y down)."""
    bx, by = v[0], v[1]
    segs = []
    neck = (0, 0, 0)
    hip = rot((0, 12, 0), bx, by, 0)
    segs.append(("body", neck, hip))
    segs.append(("head", (0, 0, 0), (0, -8, 0)))
    rs = (-math.cos(by) * 5, 2, math.sin(by) * 5)
    ls = (math.cos(by) * 5, 2, -math.sin(by) * 5)
    segs.append(("sh", rs, ls))
    rh = add(rs, rot((0, 10, 0), v[2], v[3] + by, v[4]))
    lh = add(ls, rot((0, 10, 0), v[5], v[6] + by, v[7]))
    segs.append(("rarm", rs, rh))
    segs.append(("larm", ls, lh))
    blade = rot((0, -0.25, -1), v[2], v[3] + by, v[4])
    n = math.sqrt(sum(x * x for x in blade))
    segs.append(("item", rh, add(rh, tuple(14 * x / n for x in blade))))
    for name, px, o in (("rleg", -1.9, 8), ("lleg", 1.9, 11)):
        p0 = (px, 12, 0)
        segs.append((name, p0, add(p0, rot((0, 12, 0), v[o], v[o + 1], v[o + 2]))))
    if spin_deg:
        s = math.radians(spin_deg)
        cs, sn = math.cos(s), math.sin(s)
        segs = [(nm, (a[0] * cs + a[2] * sn, a[1], -a[0] * sn + a[2] * cs), (b[0] * cs + b[2] * sn, b[1], -b[0] * sn + b[2] * cs)) for nm, a, b in segs]
    return segs


COL = {"body": (90, 90, 90), "head": (90, 90, 90), "sh": (90, 90, 90), "rarm": (210, 50, 50), "larm": (50, 90, 210),
       "item": (235, 150, 20), "rleg": (150, 70, 70), "lleg": (70, 90, 150)}


def fp_tip(v):
    """First-person item segment (grip, tip) in camera space, for the right hand."""
    tx, ty, tz, rx, ry, rz = v[14:20]

    def tr(p):
        p = rot(p, 0, 0, math.radians(rz))           # GL: rotate Y, X, Z -> vertex Z first
        p = rot(p, math.radians(rx), 0, 0)
        p = rot(p, 0, math.radians(ry), 0)
        return add(p, (0.56 + tx, -0.52 + ty, -0.72 + tz))
    return tr((0, 0, 0)), tr((-0.25, 0.75, -0.4))


def preview(outdir):
    from PIL import Image, ImageDraw
    os.makedirs(outdir, exist_ok=True)
    W, H, FR = 112, 132, 5
    byarch = {}
    for c in CLIPS:
        byarch.setdefault((c["pose"] - 200) // 16, []).append(c)
    files = []
    for arch, clips in sorted(byarch.items()):
        cols = FR * 4
        img = Image.new("RGB", (cols * W + 150, len(clips) * H + 20), (250, 250, 248))
        d = ImageDraw.Draw(img)
        d.text((4, 4), "%s   side(fwd->right) | front(facing you) | top(fwd up) | first-person" % NAMES[arch], fill=(0, 0, 0))
        for row, c in enumerate(clips):
            y0 = 20 + row * H
            step = (c["pose"] - 200) % 16
            label = {P_FINISH: "FINISH", P_THROW: "throw", P_CAST: "cast", P_RELOAD: "reload", P_FIRE: "fire"}.get(step, "step %d" % step)
            d.text((4, y0 + 30), label, fill=(0, 0, 0))
            d.text((4, y0 + 44), c.get("type", "*"), fill=(80, 80, 80))
            if c.get("spin"):
                d.text((4, y0 + 58), "spin %d" % c["spin"], fill=(160, 40, 40))
            for view in range(4):
                for f in range(FR):
                    x = f / (FR - 1)
                    v = sample(c, x)
                    cx = 150 + (view * FR + f) * W
                    d.rectangle([cx, y0, cx + W - 2, y0 + H - 2], outline=(220, 220, 220))
                    if view == 3:
                        g, tp = fp_tip(v)
                        def pj(p):
                            return (cx + W / 2 + p[0] / -p[2] * 28, y0 + H / 2 - p[1] / -p[2] * 28)
                        d.line([pj(g), pj(tp)], fill=COL["item"], width=3)
                        d.ellipse([pj(g)[0] - 2, pj(g)[1] - 2, pj(g)[0] + 2, pj(g)[1] + 2], fill=(120, 60, 20))
                        continue
                    spin = 0
                    if c.get("spin"):
                        u = max(0, min(1, (x - 0.1) / 0.75))
                        spin = c["spin"] * smooth(u)
                    s = 2.9
                    for nm, a, b in figure(v, spin):
                        if view == 0:
                            pa, pb = (-a[2], a[1]), (-b[2], b[1])
                            oy = y0 + 50
                        elif view == 1:
                            pa, pb = (a[0], a[1]), (b[0], b[1])
                            oy = y0 + 50
                        else:
                            pa, pb = (a[0], a[2]), (b[0], b[2])
                            oy = y0 + H / 2
                        d.line([(cx + W / 2 + pa[0] * s, oy + pa[1] * s), (cx + W / 2 + pb[0] * s, oy + pb[1] * s)], fill=COL[nm], width=2)
                    if view != 2:
                        d.line([(cx + 2, y0 + 50 + 24 * s), (cx + W - 4, y0 + 50 + 24 * s)], fill=(200, 200, 200))
        half = 150 + FR * 2 * W
        a1 = img.crop((0, 0, half, img.height))
        a2 = Image.new("RGB", (img.width - half + 150, img.height), (250, 250, 248))
        a2.paste(img.crop((0, 0, 150, img.height)), (0, 0))
        a2.paste(img.crop((half, 0, img.width, img.height)), (150, 0))
        for suffix, im in (("a", a1), ("b", a2)):
            p = os.path.join(outdir, "anim_%02d_%s_%s.png" % (arch, NAMES[arch], suffix))
            im.save(p)
            files.append(p)
    return files


if __name__ == "__main__":
    validate()
    here = os.path.dirname(os.path.abspath(__file__))
    out = os.path.join(here, "..", "src", "main", "resources", "assets", "undyingarcana", "anim", "weapons.json")
    write(out)
    print("clips", len(CLIPS), "holds", len(HOLD), "->", os.path.normpath(out))
    if "--preview" in sys.argv:
        for f in preview(sys.argv[sys.argv.index("--preview") + 1]):
            print(f)
