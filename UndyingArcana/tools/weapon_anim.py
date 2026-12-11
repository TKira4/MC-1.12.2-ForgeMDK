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
    # keep the first-person item away from the camera: no big tilts toward it, no pulling it into the lens
    fp = (fp[0], fp[1], min(fp[2], 0.12), min(fp[3], 25), fp[4], fp[5])
    r = math.radians
    b, ra, la, rl, ll = p["B"], p["R"], p["L"], p["RL"], p["LL"]
    v = [r(b[0]), r(b[1]), r(ra[0]), r(ra[1]), r(ra[2]), r(la[0]), r(la[1]), r(la[2]),
         r(rl[0]), r(rl[1]), r(rl[2]), r(ll[0]), r(ll[1]), r(ll[2])]
    return [round(x, 4) for x in v] + [round(float(x), 3) for x in fp]


# --------------------------------------------------------------------------- holds
HOLD = {}


def hold(arch, p, typ=""):
    HOLD[(arch, typ)] = p


hold(IAI, P(R=(-25, -35, 0), L=(-15, 25, 5)))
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


def fp_sweep():        # horizontal right -> left
    return [(0.2, 0.03, 0.03, -5, -20, -40), (0.35, 0.05, 0.05, -10, -40, -80), (-0.45, 0, -0.2, -10, 40, 80)]


def fp_sweep_back():   # horizontal left -> right
    return [(-0.2, 0.03, 0.03, -5, 20, 40), (-0.35, 0.05, 0.05, -10, 40, 80), (0.45, 0, -0.2, -10, -40, -80)]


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


def clip(arch, step, keys, typ="", spin=0, legs=False, times=None):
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
    """A swing with weight: start between rest and the wind-up, a coiled wind-up, the strike (stepping in), a
    follow-through past the line, a settled recovery, back to rest."""
    r = rest(arch, typ)
    wd, st, fo = weighted(arch, wind, strike)
    start = pre or blend(r, wd, 0.6)
    settle = blend(fo, r, 0.4)
    settle["B"] = (settle["B"][0] + 2 * WEIGHT.get(arch, 1.0), settle["B"][1])
    t = times or [0, 0.22, 0.48, 1.0]
    a, b = t[1], t[2]
    tt = [0, a, b, round(b + (1 - b) * 0.16, 3), round(b + (1 - b) * 0.5, 3), 1.0]
    f2 = fp[2]
    clip(arch, step, [(start, fp[0]), (wd, fp[1]), (st, f2), (fo, f2), (settle, tuple(x * 0.45 for x in f2))], typ, spin, True, tt)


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
