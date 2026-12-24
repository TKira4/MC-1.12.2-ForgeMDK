"""Each boss's own clips, one per move and move state: boss.<id>.m<move>.s<state>, plus boss.<id>.s1/.s2 for its
plain melee swing. A clip is 1 s long and is stretched over the state's ticks, so it always ends when the move's
code moves on. Wind-ups end loaded; a strike that follows its own wind-up starts from that pose with no blend
(ua_blend_in 0) and lands at ~8% of its time, the tick the move deals damage.

Angles as in make_clips.py (Bedrock degrees, Java = (-x, -y, z)): arm x 90 forward, 180 up, z > 0 swings the right
arm out (left arm z < 0); body x < 0 leans forward, y < 0 turns the right shoulder back; head x > 0 looks up;
leg x > 0 swings forward; root (x, y, z) pixels, y up, z < 0 forward. A held weapon sticks out perpendicular to
the arm: arm forward = blade up; to point it forward keep the arm low.
"""

BONE = {'body': 'body', 'head': 'head', 'ra': 'rightArm', 'la': 'leftArm', 'rl': 'rightLeg', 'll': 'leftLeg',
        'root': 'root', 'wl': 'wingL', 'wr': 'wingR'}

# the idle pose of each boss in ModelLSBoss, converted to clip degrees
def _rest(body=0.0, ra=(0, 0, 0), la=(0, 0, 0), rl=0.0, ll=0.0, wings=None):
    d = {'body': (body, 0, 0), 'head': (0, 0, 0), 'ra': ra, 'la': la, 'rl': (rl, 0, 0), 'll': (ll, 0, 0), 'root': (0, 0, 0)}
    if wings:
        d['wl'] = (-8.6, -wings, -14.3)
        d['wr'] = (-8.6, wings, 14.3)
    return {k: tuple(float(a) for a in v) for k, v in d.items()}


REST = {
    'infernal_brute': _rest(-8, (20, 0, 14), (20, 0, -14)),
    'bone_colossus': _rest(-4.6, (14, 0, 11.5), (14, 0, -11.5)),
    'plague_mother': _rest(-10.3, (63, 0, 10.3), (60, 0, -10.3)),
    'frost_lich': _rest(-3.4, (52, 0, 7), (39, 0, -10.3), -16, -12.6),
    'mirror_lich': _rest(-3.4, (52, 0, 7), (39, 0, -10.3), -16, -12.6),
    'thunder_warden': _rest(2.3, (28.6, 0, 11.5), (14.3, 0, -9.2)),
    'gale_sovereign': _rest(-2.9, (23, 0, 31.5), (23, 0, -31.5), -11.5, -6.9),
    'undying_king': _rest(-2.3, (41, 12.6, 8), (-8, 0, -10.3)),
    'fallen_seraph': _rest(-1.1, (34.4, 0, 6.9), (11.5, 0, -6.9), wings=31.5),
    'void_stalker': _rest(-15, (37, 0, 16), (37, 0, -16)),
    'crimson_matriarch': _rest(-1.7, (20, 0, 12.6), (20, 0, -12.6)),
    'zombie_warlord': _rest(-8.6, (54, 0, 8), (31.5, 0, -9.2)),
    'astral_calamity': _rest(-2.3, (44.7, 0, 12.6), (25.8, 0, -14.9), -13.8, -8),
}


import math


def arm(x, y, z, left=False):
    """An arm given as intent (x = raised from hanging 0 / forward 90 / up 180, z = spread out to the side, left
    arm z < 0) turned into the model's Z-Y-X Euler angles. Raw Euler bends a raised arm inward when z grows (the
    z turn happens about the body's forward axis after the lift), so wide raised arms need this."""
    e = math.radians(x)
    s = math.radians(-z if left else z)
    out = 1.0 if left else -1.0  # model x of the arm's outside
    E = (0.0, math.cos(e), -math.sin(e))  # model space: y down, z back
    D = (math.sin(s) * out, math.cos(s) * E[1], math.cos(s) * E[2])
    th1 = math.asin(max(-1.0, min(1.0, D[2])))
    c = math.cos(th1)
    if c < 1e-6:
        return (round(-math.degrees(th1), 2), y, 0.0)
    ph1 = math.atan2(-D[0] / c, D[1] / c)
    th2 = math.pi - th1
    ph2 = math.atan2(D[0] / c, -D[1] / c)
    th, ph = (th1, ph1) if abs(ph1) <= abs(ph2) else (th2, ph2)
    xd = -math.degrees(th)
    if xd > 200.0:
        xd -= 360.0
    elif xd < -160.0:
        xd += 360.0
    return (round(xd, 2), y, round(math.degrees(ph), 2))


def _t(v):
    if isinstance(v, (int, float)):
        return (float(v), 0.0, 0.0)
    v = tuple(float(a) for a in v)
    return v + (0.0,) * (3 - len(v))


def poser(b):
    rest = REST[b]

    def p(**kw):
        d = dict(rest)
        if 'A' in kw:  # both arms, mirrored: (x, z) or (x, z, y)
            a = _t(kw.pop('A'))
            d['ra'] = (a[0], a[2], a[1])
            d['la'] = (a[0], -a[2], -a[1])
        if 'L' in kw:  # both legs (x)
            d['rl'] = d['ll'] = _t(kw.pop('L'))
        if 'W' in kw:  # wings open: 0 folded flat to the back, 90 straight out to the sides
            y = float(kw.pop('W'))
            d['wl'] = (-8.6, -y, -14.3)
            d['wr'] = (-8.6, y, 14.3)
        for k, v in kw.items():
            d[k] = _t(v)
        for k in ('ra', 'la'):
            if d[k] is not rest[k]:
                d[k] = arm(*d[k], left=(k == 'la'))
        return d
    return p


def mix(p, q, t):
    return {k: tuple(a + (c - a) * t for a, c in zip(p[k], q.get(k, p[k]))) for k in p}


import random
import zlib


class St:
    """How a boss moves: laid over every clip it plays, so two bosses doing the same kind of move still read apart.

    tempo    a wind-up reaches its load at rise * tempo (> 1 a slow, late heave; < 1 snaps up early and waits coiled)
    antic    a small counter-move away from the load before it (fraction of the load)
    over     the blow swings past its impact pose by this much, then springs back to it
    recoil   heavy landings: the body bounces back up off the impact (1 = 6 deg and 1 px)
    tremble  jitter in degrees while straining or channelling: creaking bones, convulsions, twitches
    flow     channels: 0 every part sways together, 1 the parts follow one another in a wave
    hover    pixels of slow bob for floaters (between the first and the last key)
    linear   straight lines between keys: mechanical, snapping
    guard    after a blow, back into a low guard first (the posture, doubled), then up
    drag     after a blow the weight is hauled back slowly (a key halfway back at 3/4 of the recovery)
    posture  added to every pose but rest: how it carries itself in a fight
    elbow    forearm bend (right, left) in degrees per kind of key; 12.6 is the model's own rest bend
    """

    def __init__(self, tempo=1.0, antic=0.0, over=0.0, recoil=0.0, tremble=0.0, flow=0.0, hover=0.0, linear=False,
                 guard=False, drag=False, posture=None, elbow=None, gear=None):
        self.tempo, self.antic, self.over, self.recoil, self.tremble = tempo, antic, over, recoil, tremble
        self.flow, self.hover, self.linear, self.guard, self.drag = flow, hover, linear, guard, drag
        self.posture = {k: _t(v) for k, v in (posture or {}).items()}
        self.elbow = elbow or {}
        self.gear = gear or {}


def _elbow(rest=(12.6, 12.6), antic=None, load=None, tense=None, hit=None, chan=None, end=None):
    e = {'rest': rest}
    e['load'] = load or rest
    e['tense'] = tense or tuple(a * 1.08 for a in e['load'])
    e['antic'] = antic or tuple((a + b) / 2 for a, b in zip(rest, e['load']))
    e['hit'] = hit or rest
    e['chan'] = chan or e['load']
    e['end'] = end or tuple((a + b) / 2 for a, b in zip(rest, e['hit']))
    return e


def _swing(rest, load, hit, chan=0.0, axis=0):
    """A held weapon or tool: cocked by `load` degrees on the wind-up, `hit` on the blow (about one axis)."""
    def d(v):
        o = [0.0, 0.0, 0.0]
        o[axis] = v
        return tuple(r + a for r, a in zip(rest, o))
    return {'rest': rest, 'antic': d(load * 0.3), 'load': d(load), 'tense': d(load * 1.12), 'hit': d(hit),
            'chan': d(chan), 'end': d(hit * 0.35)}


def _jaw(rest, open_=-26.0, chan=-14.0):
    return {'rest': (rest, 0, 0), 'antic': (rest, 0, 0), 'load': (rest + 3, 0, 0), 'tense': (rest + 5, 0, 0),
            'hit': (rest + open_, 0, 0), 'chan': (rest + chan, 0, 0), 'end': (rest + open_ * 0.3, 0, 0)}


# bones that trail the body (cape, ribbons, collar): rest, how much they counter the lean and how much they fly
# back when the body lunges forward or throws itself about
LAG = {'cape': ((8.0, 0, 0), 0.8, 2.4), 'ribbon0': ((18.0, 0, -8.0), 0.9, 3.0), 'ribbon1': ((18.0, 0, 8.0), 0.9, 3.0),
       'collar': ((-15.0, 0, 0), 0.25, 0.8)}

STYLE = {
    # a bull: slow heave, strains under the load, slams through it and bounces, hauls the hammer back up
    'infernal_brute': St(tempo=1.3, antic=0.18, over=0.12, recoil=1.0, tremble=1.2, flow=0.3, drag=True,
                         posture={'body': -4, 'root': (0, -0.5, 0)},
                         elbow=_elbow(load=(80, 64), hit=(4, 6), chan=(46, 46)),
                         gear={'jaw': _jaw(8.0), 'weapon': _swing((-50.0, 0, 0), 14, -38)}),
    # a heap of bones: the slowest heave, everything rattles, barely recoils, sinks back
    'bone_colossus': St(tempo=1.45, antic=0.08, over=0.05, recoil=1.5, tremble=2.4, flow=0.15, drag=True,
                        posture={'body': -8, 'head': 12, 'root': (0, -1, 0)},
                        elbow=_elbow(rest=(16, 30), load=(46, 74), hit=(0, 34), chan=(30, 70)),
                        gear={'jaw': _jaw(10.0, -30.0, -20.0), 'weapon': _swing((-22.0, 0, 0), 12, -30)}),
    # a lurching zombie general: lopsided, swings past the target and staggers after it
    'zombie_warlord': St(tempo=1.1, antic=0.15, over=0.2, recoil=0.7, tremble=0.8, flow=0.4, drag=True,
                         posture={'body': (-6, 0, 5), 'head': (6, 0, -8)},
                         elbow=_elbow(load=(66, 40), hit=(6, 22)),
                         gear={'cape': 'lag'}),
    # a stone soldier: no wind-up flourish, rigid straight lines, stops dead
    'thunder_warden': St(tempo=0.9, over=0.03, recoil=0.5, linear=True,
                         posture={'body': 4, 'head': -4},
                         elbow=_elbow(rest=(8, 8), load=(30, 44), hit=(0, 10), chan=(20, 30))),
    # a king: upright and deliberate, a measured wind-up, the sword follows through and is brought back with poise
    'undying_king': St(tempo=1.0, antic=0.12, over=0.08, recoil=0.4, flow=0.5,
                       posture={'body': 5, 'head': 4},
                       elbow=_elbow(load=(58, 36), hit=(4, 14), chan=(24, 34)),
                       gear={'weapon': _swing((-50.0, 0, 0), 30, -26, chan=-10)}),
    # an angel: hovers, wings and arms lead in a wave, dives through the blow
    'fallen_seraph': St(tempo=0.8, antic=0.2, over=0.16, flow=0.6, hover=1.3,
                        posture={'root': (0, 1.5, 0), 'rl': -12, 'll': -22},
                        elbow=_elbow(load=(42, 26), hit=(2, 10)),
                        gear={'weapon': _swing((-50.0, 0, 0), 24, -30)}),
    # a predator: coiled low, twitching, snaps up at once and lunges past, drops straight back into its crouch
    'void_stalker': St(tempo=0.5, antic=0.3, over=0.25, tremble=2.6, flow=0.2, guard=True,
                       posture={'body': -10, 'head': 14, 'root': (0, -1.5, 0), 'rl': 24, 'll': -14},
                       elbow=_elbow(rest=(40, 40), load=(104, 104), hit=(10, 10), chan=(84, 84))),
    # a vampire noble: leans back, never hurries, fingers curled, flows from one motion to the next
    'crimson_matriarch': St(tempo=0.65, antic=0.15, over=0.2, flow=0.8, hover=0.5,
                            posture={'body': 6, 'head': 6, 'root': (0, 0.5, 0)},
                            elbow=_elbow(load=(86, 86), hit=(12, 12), chan=(62, 40)),
                            gear={'collar': 'lag'}),
    # a plague hag: hunched and lopsided, convulses while she works, clutches
    'plague_mother': St(tempo=1.0, antic=0.2, over=0.1, tremble=3.0, flow=0.4,
                        posture={'body': (-8, 0, 6), 'head': (16, 0, -8)},
                        elbow=_elbow(load=(70, 70), hit=(30, 30), chan=(96, 96))),
    # a lich: floats, slow and fluid, the hands lead and the body follows
    'frost_lich': St(tempo=1.0, antic=0.05, over=0.05, flow=1.0, hover=1.2,
                     posture={'root': (0, 1, 0), 'rl': -8, 'll': -14},
                     elbow=_elbow(load=(36, 46), hit=(14, 20), chan=(40, 56)),
                     gear={'staff': _swing((0.0, 0, 0), -16, 22, chan=-8)}),
    # the mirror lich: jerky, snapping between poses, its head tilted; the left hand casts
    'mirror_lich': St(tempo=0.7, over=0.1, hover=0.6, linear=True,
                      posture={'body': (0, 0, -4), 'head': (0, 0, 12)},
                      elbow=_elbow(load=(20, 72), hit=(6, 4), chan=(60, 64)),
                      gear={'staff': _swing((0.0, 0, 0), 10, -14),
                            'rightMirror': {'rest': (0, -20.0, -10.0), 'load': (0, -36, -18), 'tense': (0, -40, -20), 'hit': (-18, 6, -4),
                                            'chan': [(0, -50, -12), (0, 6, -8)], 'end': (0, -14, -10), 'antic': (0, -24, -10)},
                            'leftMirror': {'rest': (0, 20.0, 10.0), 'load': (0, 36, 18), 'tense': (0, 40, 20), 'hit': (-18, -6, 4),
                                           'chan': [(0, 50, 12), (0, -6, 8)], 'end': (0, 14, 10), 'antic': (0, 24, 10)}}),
    # a storm spirit: hovers high, everything sways in waves, the ribbons stream
    'gale_sovereign': St(tempo=0.85, antic=0.1, over=0.12, flow=1.0, hover=1.6,
                         posture={'root': (0, 1.5, 0), 'rl': -16, 'll': -6},
                         elbow=_elbow(rest=(6, 6), load=(10, 10), hit=(0, 0), chan=(16, 16)),
                         gear={'ribbon0': 'lag', 'ribbon1': 'lag'}),
    # something from between the stars: weightless, nothing about it hurries (its moves use the shared blade style)
    'astral_calamity': St(flow=0.8, hover=1.4),
}

# the parts each kind of key moves: a channel's sway puts the head behind the body and the arms either side of it
FLOW = {'body': 0.0, 'head': -0.7, 'ra': 0.55, 'la': -0.55, 'rl': 0.3, 'll': -0.3, 'root': 0.2, 'wl': 0.8, 'wr': 0.8}
JIT = {'body': (1, 0.3, 0.6), 'head': (1, 1, 0.5), 'ra': (1, 0, 0.8), 'la': (1, 0, 0.8)}


class Kit:
    def __init__(self, clip, R, P, b):
        self.clip, self.R, self.P, self.b = clip, R, P, b
        self.rest = REST[b]
        self.st = STYLE.get(b, St())
        self.out = {}

    def ext(self, p, k=0.08):
        """p pushed a little further from rest: the held, straining top of a wind-up."""
        return mix(p, self.rest, -k)

    def is_rest(self, p):
        return all(all(abs(a - c) < 0.01 for a, c in zip(p[k], self.rest[k])) for k in self.rest)

    # ---- the boss's temperament, laid over the keys
    def emit(self, name, keys, chain=False):
        """keys: {t: (pose, kind)}, kind one of rest antic load tense hit chan end."""
        st = self.st
        rng = random.Random(zlib.crc32(('%s.%s' % (self.b, name)).encode()))
        seed = rng.random() * 6.28
        ts = sorted(keys)
        final = {}
        for t in ts:
            p, kind = keys[t]
            q = dict(p)
            if not self.is_rest(p):
                for k, v in st.posture.items():
                    q[k] = tuple(a + c for a, c in zip(q[k], v))
            inner = 0.0 < t < 1.0
            if inner and st.tremble and kind in ('tense', 'chan', 'load'):
                for k, (ax, ay, az) in JIT.items():
                    j = st.tremble
                    q[k] = (q[k][0] + rng.uniform(-j, j) * ax, q[k][1] + rng.uniform(-j, j) * ay, q[k][2] + rng.uniform(-j, j) * az)
            if inner and st.hover:
                r = q['root']
                q['root'] = (r[0], r[1] + st.hover * math.sin(t * 2 * math.pi * 1.4 + seed), r[2])
            b = q['body']
            q['body'] = (max(-58.0, min(40.0, b[0])), b[1], b[2])
            final[t] = (q, kind)
        if any('rr' in q for q, _ in final.values()):
            for q, _ in final.values():
                q.setdefault('rr', (0.0, 0.0, 0.0))
        used = {'body', 'ra', 'la'}
        for q, _ in final.values():
            for k, v in q.items():
                if k in self.rest and any(abs(a - c) > 0.01 for a, c in zip(v, self.rest[k])):
                    used.add(k)
        out = {}
        prev = None
        for i, t in enumerate(ts):
            q, kind = final[t]
            f = {BONE[k]: (self.P(*q[k]) if k == 'root' else self.R(*q[k])) for k in sorted(used)}
            el = st.elbow.get(kind) or st.elbow.get('rest') or (12.6, 12.6)
            # an arm raised overhead bends its elbow less: a full bend drops the hand (and the weapon) down the back
            el = tuple(e * (1.0 - 0.55 * max(0.0, min(1.0, (q[a][0] - 90.0) / 80.0))) for e, a in zip(el, ('ra', 'la')))
            if 'rf' in q or 'lf' in q:
                el = (q.get('rf', (el[0],))[0], q.get('lf', (el[1],))[0])
            if 'rr' in q:  # the whole body turned about its feet (falls, spins)
                f['root'] = dict(self.P(*q['root']), **self.R(*q['rr']))
            f['rightForearm'] = self.R(el[0], 0, 0)
            f['leftForearm'] = self.R(el[1], 0, 0)
            for g, spec in st.gear.items():
                if spec == 'lag':
                    rest, lean, fly = LAG[g]
                    bx = q['body'][0] - self.rest['body'][0]
                    v = 0.0
                    if prev is not None:
                        v = (prev['body'][0] - q['body'][0]) * 0.5 + (q['root'][2] - prev['root'][2]) * -fly
                    side = 0.0 if g == 'cape' else (1 if g == 'ribbon0' else -1) * 8 * math.sin(t * 9 + seed)
                    ang = rest[0] - lean * bx + max(-10.0, min(40.0, v * 1.5))
                    f[g] = self.R(max(rest[0] - 30, min(rest[0] + 70, ang)), side, rest[2])
                else:
                    val = spec.get(kind, spec['rest'])
                    if isinstance(val, list):
                        val = val[i % len(val)]
                    f[g] = self.R(*val)
            out[t] = f
            prev = q
        self.out['boss.%s.%s' % (self.b, name)] = self.clip(1.0, out, blend_in=0 if chain else None, smooth=not st.linear)

    # ---- shapes
    def wind(self, name, load, tense=None, rise=0.45):
        """rest -> (counter-move) -> load by `rise` (scaled by the boss's tempo), then strain to the end."""
        st = self.st
        r = max(0.12, min(0.85, rise * st.tempo))
        keys = {0.0: (self.rest, 'rest')}
        if st.antic:
            keys[round(r * 0.4, 3)] = (mix(self.rest, load, -st.antic), 'antic')
        keys[round(r, 3)] = (load, 'load')
        top = tense or self.ext(load)
        if st.tremble:
            n = max(1, int((1.0 - r) / 0.09))
            for i in range(1, n):
                t = round(r + (1.0 - r) * i / n, 3)
                keys[t] = (mix(load, top, i / n), 'tense')
        keys[1.0] = (top, 'tense')
        self.emit(name, keys)

    def strike(self, name, start, impact, at=0.08, hold=0.5, end=None, chain=True):
        """from `start` (the wind-up's last pose) through `impact` at `at`, held, then back to rest (or `end`)."""
        st = self.st
        keys = {0.0: (start, 'tense')}
        t = at
        if st.over:
            keys[round(at, 3)] = (mix(impact, start, -st.over), 'hit')
            t = min(at + 0.07, (at + hold) / 2)
            keys[round(t, 3)] = (impact, 'hit')
        else:
            keys[round(at, 3)] = (impact, 'hit')
        if st.recoil and hold - t > 0.2:
            up = dict(impact)
            up['body'] = (impact['body'][0] + 6 * st.recoil,) + impact['body'][1:]
            r = impact['root']
            up['root'] = (r[0], r[1] + 1.0 * st.recoil, r[2])
            keys[round(t + 0.08, 3)] = (up, 'hit')
        keys[round(hold, 3)] = (mix(impact, self.rest, 0.12), 'hit')
        fin = end or self.rest
        if end is None and st.guard:
            g = dict(self.rest)
            for k, v in st.posture.items():
                g[k] = tuple(a + c for a, c in zip(g[k], v))
            keys[round(hold + (1 - hold) * 0.45, 3)] = (g, 'chan')
        elif end is None and st.drag:
            keys[round(hold + (1 - hold) * 0.6, 3)] = (mix(impact, self.rest, 0.45), 'end')
        keys[1.0] = (fin, 'rest' if fin is self.rest else 'load')
        self.emit(name, keys, chain=chain)

    def channel(self, name, a, b, n=4, rise=0.3, end=None):
        """rest -> a, then swaying between a and b n times; with flow the parts follow one another."""
        st = self.st
        keys = {0.0: (self.rest, 'rest'), rise: (a, 'chan')}
        steps = n * 2 if st.flow else n
        step = (1.0 - rise) / steps
        for i in range(1, steps + 1):
            ph = math.pi * i * n / steps
            q = {}
            for k in a:
                off = FLOW.get(k, 0.0) * st.flow * math.pi
                w = 0.5 - 0.5 * math.cos(ph + off) if st.flow else (1.0 if i % 2 else 0.0)
                q[k] = tuple(x + (y - x) * w for x, y in zip(a[k], b[k]))
            keys[round(rise + step * i, 3)] = (q, 'chan')
        if end is not None:
            keys[1.0] = (end, 'load')
        self.emit(name, keys)

    def seq(self, name, keys, chain=False):
        ts = sorted(keys)
        tagged = {}
        for t in ts:
            p = keys[t]
            tagged[t] = (p, 'rest' if self.is_rest(p) else ('load' if t == ts[-1] else 'chan'))
        self.emit(name, tagged, chain=chain)

    def repeat(self, name, load, release, n=3, rise=0.3):
        """rest -> load, then n release/load beats (throws, stomps)."""
        st = self.st
        keys = {0.0: (self.rest, 'rest'), rise: (load, 'load')}
        step = (1.0 - rise) / n
        rel = mix(release, load, -st.over) if st.over else release
        for i in range(n):
            t0 = rise + step * i
            keys[round(t0 + step * 0.3, 3)] = (rel, 'hit')
            keys[round(t0 + step, 3)] = (load, 'load') if i < n - 1 else (release, 'hit')
        self.emit(name, keys)


def build(clip, R, P):
    out = {}

    def kit(b):
        k = Kit(clip, R, P, b)
        return k, poser(b)

    # ============================================================== Infernal Brute: two-handed hammer, bull of a body
    k, p = kit('infernal_brute')
    over = p(body=14, A=(176, 8), root=(0, 1.5, 2), head=10)
    smashed = p(body=-40, A=(16, 4), root=(0, -3.5, -3), rl=-18, ll=28)
    k.wind('m0.s1', over)
    k.strike('m0.s4', k.ext(over), smashed, hold=0.55)
    knee = p(body=(4, 0, -8), A=(60, 42), rl=(78, 0, 6), root=(0, 1, 0))
    stomp = p(body=(-18, 0, 5), A=(30, 34), rl=(-6, 0, 0), ll=8, root=(0, -2.5, -0.5))
    k.wind('m1.s1', knee, rise=0.5)
    k.strike('m1.s4', k.ext(knee), stomp, at=0.12)
    bull = p(body=-46, head=32, A=(-32, 18), rl=-34, ll=40, root=(0, -3, 2))
    k.wind('m2.s6', bull, p(body=-48, head=34, A=(-36, 20), rl=-36, ll=42, root=(0, -3.5, 3)), rise=0.4)
    k.strike('m2.s7', p(body=-48, head=34, A=(-36, 20), rl=-36, ll=42, root=(0, -3.5, 3)),
             p(body=-50, head=30, A=(42, 10), rl=50, ll=-40, root=(0, -2, -7)), at=0.1, hold=0.75)
    fists = p(body=12, A=(150, 34), root=(0, 1, 0), head=18)
    k.channel('m3.s3', fists, p(body=14, A=(156, 30), root=(0, 1.4, 0), head=20), n=4)
    k.strike('m3.s4', fists, p(body=-48, A=(28, 6), rl=-20, ll=32, root=(0, -4.5, -2)), at=0.1)
    throw_load = p(body=(10, -30, 0), ra=(172, 10, 22), la=(60, 0, -30), root=(0, 0, 1.5))
    throw_go = p(body=(-16, 28, 0), ra=(64, -8, -12), la=(30, 0, -20), root=(0, 0, -2))
    k.repeat('m4.s10', throw_load, throw_go, n=4, rise=0.35)
    palms = p(body=8, A=(78, 72), head=12, root=(0, 0.5, 0))
    k.channel('m5.s3', palms, p(body=10, A=(84, 78), head=14, root=(0, 0.8, 0)), n=4)
    k.strike('m5.s4', palms, p(body=-20, A=(92, 4), root=(0, -1, -2.5)), at=0.1)
    side = p(body=(4, -62, 0), A=(88, 14), root=(0, 0, 1))
    across = p(body=(-10, 62, 0), A=(88, 10), root=(0, -0.5, -2.5))
    k.wind('m6.s1', side, rise=0.5)
    k.strike('m6.s8', k.ext(side), across, at=0.12, end=across)
    reload_ = p(body=(12, 30, 0), A=(172, 6), root=(0, 1, 1))
    k.strike('m6.s2', reload_, p(body=(-36, -8, 0), A=(24, 5), root=(0, -2.5, -3.5)), at=0.1, chain=False)
    high = p(body=20, head=22, A=(182, 4), root=(0, 2.5, 1.5), rl=-6, ll=-6)
    k.channel('m7.s3', high, p(body=22, head=24, A=(186, 6), root=(0, 3, 1.5), rl=-8, ll=-8), n=6)
    k.strike('m7.s4', high, p(body=-52, A=(10, 3), rl=-30, ll=40, root=(0, -5.5, -3)), at=0.08, hold=0.6)
    # shift: hunched, beats its chest with both fists (9), rears up with both fists high and roars (10)
    kneel = p(body=-30, head=10, ra=(100, 0, -56), la=(100, 0, 56), rl=40, ll=-40, root=(0, -3, 0))
    roar = p(body=24, head=40, A=(166, 40), root=(0, 2, 0))
    k.wind('m8.s9', kneel, rise=0.35)
    k.strike('m8.s10', k.ext(kneel), roar, at=0.3, hold=0.8, end=roar)
    k.strike('m8.s4', p(body=16, A=(176, 10), root=(0, 1.5, 1)), p(body=-46, A=(18, 6), rl=-22, ll=34, root=(0, -4.5, -3)))
    # melee: a short one-two hammer chop
    k.wind('s1', p(body=(10, -22, 0), A=(160, 10), root=(0, 1, 1.5)))
    k.strike('s2', k.ext(p(body=(10, -22, 0), A=(160, 10), root=(0, 1, 1.5))),
             p(body=(-32, 14, 0), A=(30, 6), root=(0, -2.5, -3)))
    out.update(k.out)

    # ============================================================== Bone Colossus: club in the right hand, the left a free fist
    # it swings across its body (the Brute hammers straight down), shoulders into a charge, stamps, falls apart
    k, p = kit('bone_colossus')
    club = p(body=(10, -42, 6), ra=(168, 10, 46), la=(70, 0, -36), rl=10, ll=-14, root=(0, 0.5, 1.5))
    k.wind('m0.s1', club)
    k.strike('m0.s4', k.ext(club), p(body=(-40, 34, -6), ra=(36, 0, -34), la=(-24, 0, -40), rl=-24, ll=30, root=(0, -3, -3)), hold=0.6)
    # bone line: claws the ground with the left hand, rips the line up
    dig = p(body=(-34, 12, 0), head=26, ra=(-20, 0, 30), la=(34, 0, -8), rl=44, ll=-30, root=(0, -3.5, 0))
    k.wind('m1.s1', dig)
    k.strike('m1.s4', k.ext(dig), p(body=(8, -14, 0), head=20, ra=(-30, 0, 34), la=(156, 0, -30), rl=10, ll=-6, root=(0, 0.5, -1)), at=0.1)
    # volley: tears ribs out of its chest with both hands and flings them wide
    ribs = p(body=-10, head=-14, ra=(70, 0, -52), la=(70, 0, 52), root=(0, -0.5, 1))
    k.wind('m2.s1', ribs, rise=0.5)
    k.strike('m2.s2', k.ext(ribs), p(body=-16, head=6, A=(64, 64), root=(0, -0.5, -1.5)), at=0.12)
    # boulder: squats, grabs it, heaves it up over its head (10), hurls it (2)
    lifted = p(body=14, head=20, A=(176, 24), root=(0, 0.5, 1))
    k.seq('m3.s10', {0.0: k.rest, 0.35: p(body=-42, head=24, A=(28, 24), rl=56, ll=-40, root=(0, -4.5, 0)),
                     0.7: p(body=-6, head=24, A=(120, 22), rl=20, ll=-10, root=(0, -1.5, 0.5)), 1.0: lifted})
    k.strike('m3.s2', lifted, p(body=-30, A=(80, 10), rl=-14, ll=30, root=(0, -1, -3.5)), at=0.1)
    # shield: crouched behind its crossed arms (9), bashes them apart (4)
    guard = p(body=-16, head=-10, ra=(100, 0, -46), la=(100, 0, 46), rl=28, ll=-30, root=(0, -3, 0))
    k.channel('m4.s9', guard, p(body=-18, head=-12, ra=(104, 0, -48), la=(104, 0, 48), rl=30, ll=-32, root=(0, -3.3, 0)), n=8, rise=0.1)
    k.strike('m4.s4', guard, p(body=12, head=20, A=(62, 82), root=(0, 1, 0)), at=0.1, chain=False)
    # charge: turns its left shoulder in (6) and rams (7), then hammers down with the left fist (4)
    shoulder = p(body=(-30, -62, 0), head=(20, 40, 0), ra=(-20, 0, 24), la=(46, 0, -6), rl=-30, ll=36, root=(0, -2, 2))
    k.wind('m5.s6', shoulder, rise=0.4)
    back = p(body=(6, -20, 0), ra=(40, 0, 20), la=(160, 0, -20), root=(0, 0.5, 0))
    k.strike('m5.s7', k.ext(shoulder), p(body=(-34, -72, 0), head=(20, 46, 0), ra=(-26, 0, 30), la=(40, 0, -4), rl=50, ll=-40, root=(0, -2, -8)),
             at=0.1, hold=0.7, end=back)
    k.strike('m5.s4', back, p(body=(-36, 20, 0), ra=(20, 0, 30), la=(40, 0, 10), rl=-14, ll=22, root=(0, -3, -2)), chain=False)
    # quake: arms straight out, lifts its left foot high (10) and stamps (4)
    knee = p(body=(6, 20, 0), head=10, A=(92, 92), ll=(84, 0, -4), rl=-6, root=(0, 1, 0))
    k.wind('m6.s10', knee, rise=0.5)
    k.strike('m6.s4', k.ext(knee), p(body=(-18, -10, 0), head=-6, A=(70, 96), ll=(-12, 0, -4), rl=12, root=(0, -3, -0.5)), hold=0.6)
    # shift: collapses into a heap of bones (9), pulls itself together tall, jaw wide (10), a low backhand sweep (4)
    heap = p(body=-56, head=-30, A=(-6, 4), rl=72, ll=-60, root=(0, -6, 0))
    tall = p(body=24, head=34, A=(120, 96), root=(0, 2, 0))
    k.wind('m7.s9', heap, rise=0.35)
    k.strike('m7.s10', k.ext(heap), tall, at=0.3, hold=0.8, end=tall)
    k.strike('m7.s4', p(body=(8, 50, 0), ra=(70, 0, -60), la=(50, 0, 30), root=(0, 0.5, 0)),
             p(body=(-24, -50, 0), ra=(70, 0, 70), la=(30, 0, -50), root=(0, -1.5, -2)), at=0.1, chain=False)
    # melee: the club low and back, an uppercut
    low = p(body=(-20, -30, 0), ra=(-40, 0, 20), la=(60, 0, -20), rl=20, ll=-10, root=(0, -1.5, 1))
    k.wind('s1', low)
    k.strike('s2', k.ext(low), p(body=(14, 20, 0), head=10, ra=(150, 0, -10), la=(20, 0, -30), root=(0, 1, -2)))
    out.update(k.out)

    # ============================================================== Plague Mother: swollen belly, grasping arms
    k, p = kit('plague_mother')
    rear = p(body=18, head=26, ra=(40, 0, -30), la=(40, 0, 30), root=(0, 0.5, 1.5))
    k.channel('m0.s3', rear, p(body=20, head=30, ra=(36, 0, -34), la=(36, 0, 34), root=(0, 0.8, 1.5)), n=5)
    k.strike('m0.s7', rear, p(body=-36, head=-14, A=(22, 36), root=(0, -1, -2.5)), at=0.1, hold=0.8)
    squat = p(body=-26, head=10, A=(52, 52), rl=40, ll=-30, root=(0, -3, 0))
    k.channel('m1.s3', squat, p(body=-28, head=6, A=(48, 56), rl=42, ll=-32, root=(0, -3.4, 0)), n=5)
    k.strike('m1.s4', squat, p(body=-42, head=0, A=(14, 26), rl=46, ll=-34, root=(0, -4.5, 0)))
    # mortar: both hands come up, then lob with the right (2) and the left (8) in turn
    lob = p(body=10, A=(150, 22), root=(0, 0.5, 1))
    k.wind('m2.s1', lob, rise=0.5)
    k.strike('m2.s2', lob, p(body=(-14, 18, 0), ra=(64, -8, -12), la=(150, 0, -22), root=(0, 0, -1.5)), at=0.25, hold=0.5, end=lob)
    k.strike('m2.s8', lob, p(body=(-14, -18, 0), ra=(150, 0, 22), la=(64, 8, 12), root=(0, 0, -1.5)), at=0.25, hold=0.5, end=lob)
    belly_up = p(body=26, head=22, A=(150, 62), rl=-14, ll=-14, root=(0, 2.5, 1))
    k.wind('m3.s10', belly_up, rise=0.5)
    k.strike('m3.s4', k.ext(belly_up), p(body=-52, head=10, A=(44, 72), rl=-22, ll=24, root=(0, -4.5, -3.5)), hold=0.6)
    hunch = p(body=-22, A=(-12, 40), rl=62, ll=-50, root=(0, -5, 0))
    k.wind('m4.s9', hunch, rise=0.4)
    k.strike('m4.s4', k.ext(hunch), p(body=-46, A=(10, 22), rl=64, ll=-52, root=(0, -5.5, -1)))
    exhale = p(body=12, head=32, A=(120, 70), root=(0, 0.5, 0))
    k.channel('m5.s3', exhale, p(body=8, head=28, A=(126, 76), root=(0, 0.2, 0)), n=5)
    k.strike('m5.s4', exhale, p(body=-22, head=-6, A=(30, 60), root=(0, -1, -0.5)), at=0.1)
    # pestilence: bent over, arms dangling and swinging, the head rolling
    k.channel('m6.s10', p(body=(-24, -16, 0), head=(22, 24, 12), A=(36, 10), root=(0, -1, 0)),
              p(body=(-24, 16, 0), head=(22, -24, -12), A=(44, 16), root=(0, -1.2, 0)), n=6)
    # shift: doubles over clutching her belly (9), convulses with her belly thrust out (10), retches forward (4)
    gather = p(body=-40, head=10, ra=(50, 0, -40), la=(50, 0, 40), rl=30, ll=30, root=(0, -3, 0))
    thrust = p(body=30, head=40, ra=(60, 0, -40), la=(60, 0, 40), rl=-10, ll=-10, root=(0, 1, 0))
    k.wind('m7.s9', gather, rise=0.35)
    k.strike('m7.s10', k.ext(gather), thrust, at=0.3, hold=0.8, end=thrust)
    k.strike('m7.s4', thrust, p(body=-44, head=24, A=(30, 46), rl=-14, ll=20, root=(0, -3, -1.5)), chain=False)
    grab = p(body=(6, -12, 0), A=(120, 40), root=(0, 0, 1))
    k.wind('s1', grab)
    k.strike('s2', k.ext(grab), p(body=(-24, 8, 0), A=(70, -6), root=(0, -1, -2.5)))
    out.update(k.out)

    # ============================================================== Frost Lich: staff in the right hand, floats
    k, p = kit('frost_lich')
    # melee: pulls the staff back and jabs it
    jab = p(body=(4, -24, 0), ra=(56, 0, 26), la=(60, 0, -30), root=(0, 0, 1.5))
    k.wind('s1', jab)
    k.strike('s2', k.ext(jab), p(body=(-14, 14, 0), ra=(100, 0, -6), la=(30, 0, -40), root=(0, 0, -3)))
    # lances: aim, then staff and free hand jab in turn (7 / 8, five ticks each)
    aim = p(body=(4, -10, 0), ra=(104, 0, 8), la=(80, 0, -20))
    k.wind('m0.s3', aim, aim, rise=0.6)
    k.strike('m0.s7', aim, p(body=(-10, 16, 0), ra=(96, 0, -4), la=(60, 0, -30), root=(0, 0, -1)), at=0.3, hold=0.55, end=aim)
    k.strike('m0.s8', aim, p(body=(-8, -16, 0), ra=(70, 0, 20), la=(100, 0, 6), root=(0, 0, -1)), at=0.3, hold=0.55, end=aim)
    cross = p(body=14, head=20, ra=(172, 0, 10), la=(170, 0, -30), root=(0, 2, 0))
    k.wind('m1.s10', cross, rise=0.5)
    k.strike('m1.s4', k.ext(cross), p(body=-16, ra=(70, 0, -10), la=(70, 0, 12), root=(0, 0, -1)))
    gale = p(body=(4, -20, 0), A=(100, 80))
    k.channel('m2.s3', gale, p(body=(6, 20, 0), A=(104, 84)), n=4)
    k.strike('m2.s4', gale, p(body=-12, A=(92, 14), root=(0, 0, -1.5)), at=0.12)
    curl = p(body=-16, head=-12, ra=(100, 0, -56), la=(100, 0, 56), rl=42, ll=34, root=(0, 1, 0))
    k.channel('m3.s3', curl, p(body=-18, head=-14, ra=(104, 0, -58), la=(104, 0, 58), rl=46, ll=38, root=(0, 1.2, 0)), n=5)
    k.strike('m3.s4', curl, p(body=16, head=24, A=(160, 62), rl=-30, ll=-26, root=(0, 1.5, 0)), at=0.08)
    spire = p(body=8, head=24, ra=(130, 0, 0), la=(160, 0, -10), root=(0, 2.5, 0))
    k.channel('m4.s10', spire, p(body=10, head=26, ra=(134, 0, 4), la=(166, 0, -16), root=(0, 3, 0)), n=8)
    # shatter: reaches out with the left hand (1) and crushes the ice with a fist pulled back (2)
    reach = p(body=(4, 30, 0), head=6, ra=(40, 0, 20), la=(110, 0, -14))
    k.wind('m5.s1', reach)
    k.strike('m5.s2', k.ext(reach), p(body=(-10, -16, 0), ra=(40, 0, 22), la=(64, 0, 30), lf=120, root=(0, -0.5, -1)))
    palm = p(body=(-3, 22, 0), ra=(40, 0, 22), la=(96, 0, 10))
    k.channel('m6.s3', palm, p(body=(-5, 24, 0), ra=(40, 0, 24), la=(100, 0, 6)), n=6)
    k.strike('m6.s4', palm, p(body=(-12, 26, 0), ra=(36, 0, 24), la=(104, 0, 0), root=(0, 0, -1.5)), at=0.12)
    k.wind('m7.s3', p(body=-22, A=(28, 42), rl=40, ll=40, root=(0, -1, 0)), rise=0.6)
    # absolute zero: rises with the palms down over the floor (9), flings the arms down and out (4)
    freeze = p(body=10, head=20, A=(70, 30), root=(0, 3, 0))
    k.channel('m8.s9', freeze, p(body=12, head=24, A=(74, 34), root=(0, 3.4, 0)), n=6, rise=0.15)
    k.strike('m8.s4', freeze, p(body=-10, A=(20, 60), root=(0, 0.5, -1)), at=0.1, hold=0.6)
    # shift: curls up in the air (9), unfurls with the staff high (10), pushes the cold out (4)
    furl = p(body=-34, head=-26, ra=(60, 0, -46), la=(60, 0, 46), rl=60, ll=52, root=(0, 2, 0))
    unfurl = p(body=18, head=30, ra=(178, 0, 6), la=(140, 0, -70), rl=-20, ll=-30, root=(0, 3.5, 0))
    k.wind('m9.s9', furl, rise=0.35)
    k.strike('m9.s10', k.ext(furl), unfurl, at=0.3, hold=0.8, end=unfurl)
    k.strike('m9.s4', unfurl, p(body=-12, A=(96, 20), root=(0, 1, -1.5)), chain=False)
    out.update(k.out)

    # ============================================================== Mirror Lich: jerky; the left hand casts, the right holds the staff
    k, p = kit('mirror_lich')
    casts = {
        0: (p(body=-5, ra=(96, 0, -22), la=(96, 0, 22)), p(body=8, ra=(90, 0, 40), la=(90, 0, -40))),            # shards: a triangle snaps open
        1: (p(body=2, A=(92, 30)), p(body=-6, A=(60, 96))),                                                      # ring: hands at the chest, flung out low
        2: (p(body=(-14, -30, 0), ra=(60, 0, 40), la=(30, 0, -60), rl=40, root=(0, -1, 1)),
            p(body=(-4, 40, 0), ra=(92, 0, -30), la=(40, 0, -40), root=(0, 0, -2))),                          # step: twist and lash
        3: (p(body=5, head=-10, ra=(116, 0, -26), la=(116, 0, 26)), p(body=-16, A=(96, 10), root=(0, 0, -1.5))),  # mirror: hands frame a glass, push
        4: (p(body=(6, 0, -10), head=(10, 0, 20), ra=(40, 0, 10), la=(160, 0, -20)),
            p(body=(-12, 20, 0), ra=(40, 0, 10), la=(90, 0, 30), root=(0, 0, -1))),                            # second mirror: the left hand high, swept down
    }
    for m, (a, b) in casts.items():
        k.channel('m%d.s3' % m, a, k.ext(a, 0.05), n=4, rise=0.4)
        k.strike('m%d.s4' % m, a, b, at=0.12)
    # shift: hands frame the face, head cocked (9); flung apart, one arm up and one down (4)
    frame = p(body=-6, head=(-10, 0, 20), ra=(150, 0, -34), la=(150, 0, 34), root=(0, 1, 0))
    k.wind('m5.s9', frame, rise=0.3)
    k.strike('m5.s4', frame, p(body=(6, 0, -14), head=(20, 0, -20), ra=(150, 0, 40), la=(30, 0, -70), root=(0, 1.5, 0)), at=0.1, chain=False)
    # melee: a left palm strike
    palm = p(body=(2, -26, 0), ra=(30, 0, 10), la=(50, 0, -56))
    k.wind('s1', palm)
    k.strike('s2', k.ext(palm), p(body=(-12, 24, 0), ra=(30, 0, 14), la=(96, 0, -4), root=(0, 0, -2)))
    out.update(k.out)

    # ============================================================== Thunder Warden: spear in the right hand, stone-stiff
    k, p = kit('thunder_warden')
    knee = p(body=10, ra=(150, 0, 20), la=(40, 0, -30), rl=86, root=(0, 1, 0))
    k.wind('m0.s1', knee)
    k.strike('m0.s4', k.ext(knee), p(body=-22, ra=(70, 0, 10), la=(30, 0, -30), rl=-6, ll=10, root=(0, -2.5, 0)))
    # marks: the spear levelled at the target, the left hand up beside the head
    k.channel('m1.s3', p(body=(2, -10, 0), head=8, ra=(92, 0, 6), la=(150, 0, -40)),
              p(body=(2, 10, 0), head=8, ra=(92, 0, -6), la=(150, 0, -20)), n=6)
    javelin = p(body=(5, -32, 0), ra=(150, 30, 60), la=(92, 0, -20), root=(0, 0, 1))
    k.channel('m2.s3', javelin, k.ext(javelin), n=4, rise=0.45)
    k.strike('m2.s7', javelin, p(body=(-16, 26, 0), ra=(88, -10, -10), la=(40, 0, -24), rl=30, ll=-20, root=(0, 0, -2.5)), at=0.1)
    brace = p(body=-6, ra=(62, 0, 6), la=(96, 0, 46), rl=-14, ll=16, root=(0, -1, 0))
    k.channel('m3.s3', brace, k.ext(brace, 0.05), n=4)
    k.strike('m3.s10', brace, p(body=10, head=22, A=(170, 26), root=(0, 1, 0)), at=0.2, hold=0.8)
    drawn = p(body=(5, -36, 0), ra=(-30, 0, 16), la=(90, 0, -10), rl=-20, ll=26, root=(0, -1, 1.5))
    k.wind('m4.s1', drawn)
    k.strike('m4.s7', k.ext(drawn), p(body=(-22, 26, 0), ra=(24, 0, 0), la=(40, 0, -30), rl=46, ll=-36, root=(0, -1, -6)), at=0.1, hold=0.6)
    couch = p(body=-36, head=30, ra=(10, 0, 6), la=(62, 0, -20), rl=-36, ll=40, root=(0, -2.5, 2))
    k.wind('m5.s6', couch, rise=0.4)
    k.strike('m5.s7', k.ext(couch), p(body=-40, head=30, ra=(20, 0, 2), la=(50, 0, -20), rl=56, ll=-46, root=(0, -2, -8)), at=0.1, hold=0.75)
    # static field: the spear planted, the left arm raised crackling (3); drives the spear down (4)
    plant = p(body=-4, ra=(50, 0, -6), la=(130, 0, -60))
    k.channel('m6.s3', plant, p(body=-4, ra=(50, 0, -6), la=(140, 0, -72)), n=6)
    k.strike('m6.s4', plant, p(body=-20, ra=(20, 0, 0), la=(20, 0, 10), rl=-10, ll=14, root=(0, -2.5, 0)))
    storm = p(body=(10, -20, 0), head=30, ra=(176, 0, 4), la=(110, 0, -70), root=(0, 2, 0))
    k.channel('m7.s10', storm, p(body=(10, 20, 0), head=30, ra=(176, 0, 4), la=(110, 0, -70), root=(0, 2, 0)), n=6, rise=0.2)
    # shift: drops to one knee, the left fist on the ground (9), thrusts it at the sky, the other arm straight out (10), plants it (4)
    across = p(body=-24, head=20, ra=(-10, 0, 24), la=(20, 0, -6), rl=70, ll=-50, root=(0, -4.5, 0))
    sky = p(body=6, head=36, ra=(180, 0, 0), la=(90, 0, -92), root=(0, 1, 0))
    k.wind('m8.s9', across, rise=0.35)
    k.strike('m8.s10', k.ext(across), sky, at=0.3, hold=0.8, end=sky)
    k.strike('m8.s4', sky, p(body=-12, ra=(46, 0, 0), la=(56, 0, 0), rl=-8, ll=12, root=(0, -2, 0)), chain=False)
    k.wind('s1', p(body=(4, -30, 0), ra=(-26, 0, 18), la=(84, 0, -12), root=(0, 0, 1)))
    k.strike('s2', k.ext(p(body=(4, -30, 0), ra=(-26, 0, 18), la=(84, 0, -12), root=(0, 0, 1))),
             p(body=(-18, 22, 0), ra=(22, 0, 0), la=(40, 0, -26), root=(0, 0, -4)))
    out.update(k.out)

    # ============================================================== Gale Sovereign: arms are wings, floats
    k, p = kit('gale_sovereign')
    drawn = p(body=16, head=16, A=(-40, 52), root=(0, 1, 2))
    k.wind('m0.s1', drawn)
    k.strike('m0.s7', k.ext(drawn), p(body=-26, head=-4, A=(102, 20), root=(0, 0, -3)), at=0.1)
    spiral = p(body=(10, -30, 0), ra=(172, 0, 40), la=(120, 0, -70), root=(0, 2, 0))
    k.channel('m1.s10', spiral, p(body=(10, 30, 0), ra=(120, 0, 70), la=(172, 0, -40), root=(0, 2.5, 0)), n=4, rise=0.25)
    up_ = p(body=8, A=(64, 104), root=(0, 1.5, 0))
    down = p(body=-6, A=(18, 58), root=(0, 0, 0))
    k.repeat('m2.s10', up_, down, n=6, rise=0.12)
    reach = p(body=-12, A=(96, 10), root=(0, 0, -1))
    k.seq('m3.s3', {0.0: k.rest, 0.25: reach, 1.0: p(body=10, head=12, A=(56, 24), root=(0, 0.5, 2))})
    k.strike('m3.s4', p(body=10, head=12, A=(56, 24), root=(0, 0.5, 2)), p(body=-32, A=(28, 12), root=(0, -2, -1)), at=0.1)
    k.wind('m4.s9', p(body=-26, A=(-34, 62), rl=72, ll=62, root=(0, -4, 0)), rise=0.5)
    k.wind('m4.s6', p(body=-62, head=40, A=(166, 14), rl=-20, ll=-20, root=(0, 0, -2)), rise=0.3)
    k.strike('m4.s4', p(body=-62, head=40, A=(166, 14), rl=-20, ll=-20, root=(0, 0, -2)),
             p(body=-30, A=(30, 74), rl=62, ll=-40, root=(0, -4, 0)), at=0.06, hold=0.55)
    # slash: both wing-arms swept to one side, then across to the other
    sweep = p(body=(4, -44, 0), ra=(86, 0, 84), la=(80, 0, 8), root=(0, 0, 1))
    swept = p(body=(-10, 44, 0), ra=(84, 0, -8), la=(86, 0, -84), root=(0, 0, -2))
    k.wind('m5.s1', sweep)
    k.strike('m5.s2', k.ext(sweep), swept)
    # shift: hugs itself small (curled legs), bursts open wide (10), a downward gust (4)
    burst = p(body=16, head=30, A=(150, 100), rl=-30, ll=20, root=(0, 3, 0))
    k.seq('m6.s10', {0.0: k.rest, 0.35: p(body=-16, head=-14, A=(70, -30), rl=40, ll=30, root=(0, 1, 0)),
                     0.55: p(body=-18, head=-16, A=(74, -34), rl=44, ll=34, root=(0, 0.8, 0)), 1.0: burst})
    k.strike('m6.s4', burst, p(body=-24, A=(60, 40), root=(0, 0, -1)))
    eye = p(body=(10, -25, 0), head=26, A=(142, 72), root=(0, 2, 0))
    k.channel('m7.s3', eye, p(body=(10, 25, 0), head=26, A=(150, 80), root=(0, 2.5, 0)), n=8, rise=0.1)
    k.wind('s1', sweep)
    k.strike('s2', k.ext(sweep), swept)
    out.update(k.out)

    # ============================================================== Undying King: greatsword in both hands, upright
    k, p = kit('undying_king')
    # combo: a two-handed horizontal sweep (1-2), the backhand back (8), the sword over the left shoulder (10) and a
    # diagonal cut down to the right (4)
    load = p(body=(10, -30, 0), ra=(160, 0, 34), la=(150, 0, 12), root=(0, 0, 1))
    k.wind('m0.s1', load, rise=0.5)
    k.strike('m0.s2', k.ext(load), p(body=(-12, 52, 0), ra=(88, 0, -46), la=(84, 0, -14), root=(0, 0, -2.5)))
    k.strike('m0.s8', k.ext(load), p(body=(-8, -56, 0), ra=(92, 0, 64), la=(60, 0, -8), root=(0, 0, -2)), at=0.12)
    left_sh = p(body=(10, 34, 0), ra=(150, 0, -40), la=(140, 0, -6), root=(0, 0.5, 0.5))
    k.wind('m0.s10', left_sh, rise=0.5)
    k.strike('m0.s4', k.ext(left_sh), p(body=(-34, -30, 6), ra=(30, 0, 30), la=(40, 0, 4), rl=-14, ll=24, root=(0, -2.5, -3)), hold=0.6)
    low = p(body=(-16, -30, 0), ra=(-30, 0, 16), la=(80, 0, -20), rl=-30, ll=36, root=(0, -2, 2))
    k.wind('m1.s6', low, rise=0.4)
    k.strike('m1.s7', k.ext(low), p(body=(-26, 24, 0), ra=(24, 0, 0), la=(-20, 0, -30), rl=56, ll=-40, root=(0, -1.5, -7)), at=0.1, hold=0.65)
    # swords: the greatsword levelled at the target in both hands
    k.channel('m2.s10', p(body=2, head=6, A=(90, -12)), p(body=4, head=8, A=(94, -14)), n=4)
    # spikes: the sword reversed in both hands at the chest (1), plunged into the ground on one knee (4)
    rev = p(body=8, head=-10, ra=(150, 0, -10), la=(146, 0, 10), root=(0, 1, 0))
    k.wind('m3.s1', rev)
    k.strike('m3.s4', k.ext(rev), p(body=-24, head=-16, A=(40, 4), rl=76, ll=-12, root=(0, -4.5, -1)), hold=0.7)
    k.seq('m4.s3', {0.0: k.rest, 0.2: p(body=4, ra=(50, 0, 10), la=(40, 0, -30)), 0.9: p(body=8, head=20, ra=(50, 0, 10), la=(150, 0, -30)), 1.0: p(body=8, head=20, ra=(50, 0, 10), la=(152, 0, -32))})
    k.strike('m4.s4', p(body=8, head=20, ra=(50, 0, 10), la=(152, 0, -32)), p(body=-12, head=-6, ra=(50, 0, 10), la=(86, 0, -10), root=(0, 0, -1)), at=0.12)
    # shadow step: sinks into the shadow (3), the sword drawn back at the hip (1), a thrust (2)
    k.wind('m5.s3', p(body=-26, A=(-10, 32), rl=50, ll=40, root=(0, -3, 0)), rise=0.6)
    hip = p(body=(-6, -44, 0), ra=(30, 0, 26), la=(60, 0, -30), root=(0, -0.5, 1.5))
    k.wind('m5.s1', hip, rise=0.5)
    k.strike('m5.s2', k.ext(hip), p(body=(-18, 20, 0), ra=(98, 0, -12), la=(30, 0, -50), rl=40, ll=-30, root=(0, -1, -5)))
    salute = p(body=-5, head=-5, ra=(80, 0, -22), la=(80, 0, 24))
    k.channel('m6.s3', salute, k.ext(salute, 0.05), n=5)
    k.strike('m6.s4', salute, p(body=-20, ra=(60, 0, -10), la=(100, 0, -6), root=(0, -1, -1)))
    # meteors: the left hand to the sky, the sword pointed at the ground
    k.channel('m7.s10', p(body=12, head=30, ra=(30, 0, 20), la=(176, 0, -10), root=(0, 1, 0)),
              p(body=14, head=32, ra=(26, 0, 24), la=(178, 0, -18), root=(0, 1.3, 0)), n=6)
    k.channel('m8.s10', p(body=(8, -40, 0), head=20, ra=(178, 0, 0), la=(60, 0, -60), root=(0, 1, 0)),
              p(body=(8, 40, 0), head=20, ra=(178, 0, 0), la=(60, 0, -60), root=(0, 1, 0)), n=4, rise=0.2)
    bow = p(body=-12, head=-26, ra=(62, 0, -16), la=(62, 0, 16), root=(0, -1, 0))
    k.channel('m9.s3', bow, p(body=-14, head=-30, ra=(64, 0, -16), la=(64, 0, 16), root=(0, -1.3, 0)), n=5)
    k.strike('m9.s4', bow, p(body=16, head=32, A=(150, 70), root=(0, 1, 0)), at=0.1, hold=0.6)
    # rite: kneels (9), rises with the sword lifted high (4)
    knee = p(body=-10, head=-30, ra=(56, 0, -10), la=(56, 0, 10), rl=82, ll=-20, root=(0, -5, 0))
    k.channel('m10.s9', knee, p(body=-12, head=-32, ra=(58, 0, -10), la=(58, 0, 10), rl=82, ll=-20, root=(0, -5.3, 0)), n=10, rise=0.08)
    k.strike('m10.s4', knee, p(body=20, head=26, ra=(178, 0, 10), la=(100, 0, -70), root=(0, 1, 0)), at=0.15, chain=False)
    # shift: plants the sword and bows, the left hand on the heart (9); draws itself up, the sword high to the right, the left fist on its chest (10); a
    # one-handed cut down (4)
    planted = p(body=-14, head=-30, ra=(40, 0, -6), la=(70, 0, 50), rl=40, ll=-10, root=(0, -2, 0))
    raised = p(body=14, head=20, ra=(160, 0, 30), la=(80, 0, 50), root=(0, 1.5, 0))
    k.wind('m11.s9', planted, rise=0.35)
    k.strike('m11.s10', k.ext(planted), raised, at=0.25, hold=0.8, end=raised)
    k.strike('m11.s4', raised, p(body=(-30, 30, 0), ra=(30, 0, -30), la=(40, 0, -60), root=(0, -2, -3)), chain=False)
    k.wind('s1', load)
    k.strike('s2', k.ext(load), p(body=(-12, 52, 0), ra=(88, 0, -46), la=(84, 0, -14), root=(0, 0, -2.5)))
    out.update(k.out)

    # ============================================================== Fallen Seraph: sword in the right hand, wings, hovers
    k, p = kit('fallen_seraph')
    # grid: the sword held up, the left palm out, wings spread
    k.channel('m0.s10', p(body=8, head=20, ra=(178, 0, 0), la=(100, 0, -24), W=80, root=(0, 2, 0)),
              p(body=10, head=22, ra=(178, 0, 4), la=(110, 0, -34), W=88, root=(0, 2.4, 0)), n=6)
    k.seq('m1.s3', {0.0: k.rest, 0.3: p(body=(-4, -52, 0), ra=(92, 0, 60), la=(30, 0, -20), W=60),
                    0.38: p(body=(-4, -54, 0), ra=(94, 0, 62), la=(30, 0, -20), W=62),
                    0.85: p(body=(-8, 52, 0), ra=(92, 0, -20), la=(20, 0, -30), W=60), 1.0: p(body=(-8, 54, 0), ra=(92, 0, -22), la=(20, 0, -30), W=60)})
    pray = p(body=-4, head=-16, ra=(70, 0, -36), la=(70, 0, 36), W=8, rl=58, root=(0, -2, 0))
    k.wind('m2.s3', pray, rise=0.5)
    k.strike('m2.s10', k.ext(pray), p(body=12, head=26, A=(150, 46), W=88, root=(0, 1, 0)), at=0.15, hold=0.8)
    # consecrate: hovers with the sword reversed at its chest (9), drives it into the ground (4)
    rev = p(body=6, head=-10, A=(130, -6), W=86, rl=-30, ll=-36, root=(0, 3, 0))
    k.wind('m3.s9', rev, rise=0.45)
    k.strike('m3.s4', k.ext(rev), p(body=-24, head=-10, A=(40, 0), W=60, rl=60, ll=-20, root=(0, -3, -0.5)), hold=0.65)
    k.wind('m4.s10', p(body=10, head=18, ra=(176, 0, 10), la=(100, 0, -42), W=70))
    # smite: arches back with the sword over its head in both hands, wings high (1); dives through the cut (4)
    arch = p(body=22, head=10, A=(176, -4), W=96, rl=-20, ll=-30, root=(0, 3, 1))
    k.wind('m5.s1', arch)
    k.strike('m5.s4', k.ext(arch), p(body=-34, A=(66, 0), W=20, rl=-30, ll=-40, root=(0, -1, -4)))
    # shift: wraps itself in its wings (then) bursts them open (10), a blow of light (4)
    burst = p(body=16, head=28, A=(120, 84), W=96, rl=-20, ll=-30, root=(0, 3, 0))
    k.seq('m6.s10', {0.0: k.rest, 0.4: p(body=-20, head=-20, ra=(70, 0, -50), la=(70, 0, 50), W=0, rl=30, ll=30, root=(0, 1, 0)),
                     0.6: p(body=-22, head=-22, ra=(72, 0, -52), la=(72, 0, 52), W=0, rl=32, ll=32, root=(0, 0.8, 0)), 1.0: burst})
    k.strike('m6.s4', burst, p(body=-20, ra=(30, 0, -6), la=(60, 0, 40), W=50, root=(0, -1, -1)))
    k.seq('m7.s3', {0.0: k.rest, 0.3: p(body=6, head=20, A=(90, 88), W=88, root=(0, 2, 0)), 1.0: p(body=14, head=30, A=(140, 72), W=92, root=(0, 4, 0))})
    k.strike('m7.s4', p(body=14, head=30, A=(140, 72), W=92, root=(0, 4, 0)), p(body=-22, ra=(100, 0, 0), la=(100, 0, 0), W=20, root=(0, 1, -1)), at=0.1, hold=0.6)
    # melee: a wide horizontal sweep at shoulder height, the wings flaring through it
    wide = p(body=(2, -52, 0), ra=(94, 0, 70), la=(40, 0, -30), W=40)
    k.wind('s1', wide)
    k.strike('s2', k.ext(wide), p(body=(-8, 48, 0), ra=(92, 0, -30), la=(20, 0, -40), W=84, root=(0, 0, -2)))
    out.update(k.out)

    # ============================================================== Void Stalker: crouched, a blade in each hand
    # it cuts through and past (its arms end behind it), rips upward, pounces; never brings both arms down in front
    k, p = kit('void_stalker')
    k.wind('m0.s3', p(body=-36, A=(-30, 26), rl=50, ll=40, root=(0, -3, 0)), rise=0.5)
    xhigh = p(body=6, ra=(150, 0, -30), la=(150, 0, 30), root=(0, 0.5, 0))
    k.wind('m0.s1', xhigh, rise=0.5)
    k.strike('m0.s2', k.ext(xhigh), p(body=-36, A=(20, 70), root=(0, -1, -3)), at=0.1)
    # rend: an upward rip with the right (1-2), the left down from above (8), a pounce (6-7)
    coil = p(body=(-24, -30, 0), ra=(-40, 0, 30), la=(-20, 0, -30), rl=30, ll=-20, root=(0, -2, 1))
    k.wind('m1.s1', coil, rise=0.5)
    k.strike('m1.s2', k.ext(coil), p(body=(10, 30, 0), ra=(160, 0, -20), la=(-30, 0, -30), root=(0, 1, -2.5)))
    k.strike('m1.s8', p(body=(10, -20, 0), ra=(140, 0, 10), la=(150, 0, -30)), p(body=(-30, 30, 0), ra=(30, 0, 20), la=(20, 0, -50), root=(0, -1, -2)),
             at=0.12, chain=False)
    crouch = p(body=-42, A=(-40, 20), rl=-34, ll=44, root=(0, -3, 2))
    k.wind('m1.s6', crouch, rise=0.5)
    k.strike('m1.s7', crouch, p(body=-30, head=30, A=(100, 30), rl=-50, ll=-40, root=(0, 1, -9)), at=0.1, hold=0.6)
    # lunges: on one knee, blades back (6); slashes through low, arms trailing (7)
    kneel = p(body=-50, head=36, A=(-60, 10), rl=50, ll=-30, root=(0, -4, 1))
    k.wind('m2.s6', kneel, rise=0.5)
    k.strike('m2.s7', k.ext(kneel), p(body=-50, head=30, A=(-50, 30), rl=-40, ll=50, root=(0, -2, -9)), at=0.1, hold=0.6)
    # levitate: floats with the arms spread back (10); dives and impales, arms swept behind (4)
    flt = p(body=24, head=20, A=(-30, 60), L=-30, root=(0, 5, 0))
    k.wind('m3.s10', flt, rise=0.5)
    k.strike('m3.s4', k.ext(flt), p(body=-56, head=36, A=(-46, 26), rl=-30, ll=40, root=(0, -3, -3)))
    tear = p(body=-10, ra=(100, 0, -20), la=(100, 0, 20))
    k.seq('m4.s3', {0.0: k.rest, 0.25: tear, 1.0: p(body=-4, head=10, ra=(100, 0, 64), la=(100, 0, -64))})
    k.strike('m4.s4', p(body=-4, head=10, ra=(100, 0, 64), la=(100, 0, -64)), p(body=-26, A=(94, 4), root=(0, 0, -3)), at=0.12)
    lean = p(body=(-4, 0, 34), A=(30, 60), root=(-4, -1, 0))
    k.wind('m5.s3', lean, rise=0.5)
    k.strike('m5.s8', k.ext(lean), p(body=(-12, 70, 0), ra=(92, 0, -50), la=(60, 0, -30), root=(1, 0, -2)), at=0.12)
    # umbral: arched, arms back, the head snapping side to side
    k.channel('m6.s10', p(body=12, head=(30, 40, 0), A=(-34, 30), root=(0, 1, 0)), p(body=8, head=(26, -40, 0), A=(-30, 36), root=(0, 1.2, 0)), n=6)
    # shift: folds into a ball (9), unfolds arched back with the arms flung wide behind (10), an X cut inward (4)
    ball = p(body=-62, head=-30, ra=(40, 0, -40), la=(40, 0, 40), rl=80, ll=70, root=(0, -5, 0))
    eagle = p(body=30, head=40, A=(40, 100), rl=-14, ll=14, root=(0, 1.5, 0))
    k.wind('m7.s9', ball, rise=0.35)
    k.strike('m7.s10', k.ext(ball), eagle, at=0.3, hold=0.8, end=eagle)
    k.strike('m7.s4', eagle, p(body=-40, ra=(60, 0, -50), la=(60, 0, 50), root=(0, -2, -2)), chain=False)
    # shade slash and its melee: the blade low and back, a flat cut across
    back = p(body=(-16, -36, 0), ra=(-34, 0, 36), la=(40, 0, -30), root=(0, -1, 0.5))
    across = p(body=(-20, 40, 0), ra=(90, 0, -40), la=(-10, 0, -30), root=(0, -0.5, -3))
    k.wind('m8.s1', back, rise=0.55)
    k.strike('m8.s2', k.ext(back), across)
    k.wind('s1', back)
    k.strike('s2', k.ext(back), across)
    out.update(k.out)

    # ============================================================== Crimson Matriarch: claws and blood magic, leans back
    # one hand at a time, backhands, arms flung wide; never a two-handed blow
    k, p = kit('crimson_matriarch')
    # lance: draws the blood spear back low behind her, the left hand on the target (1); flings it underarm (7)
    under = p(body=(14, -20, 0), ra=(-40, 0, 30), la=(100, 0, -10), root=(0, 0, 1))
    k.wind('m0.s1', under)
    k.strike('m0.s7', k.ext(under), p(body=(-16, 20, 0), ra=(110, 0, -10), la=(30, 0, -40), root=(0, 0, -2)), at=0.1, chain=False)
    k.channel('m1.s3', p(body=-6, head=4, ra=(70, 0, -30), la=(96, 0, 0), root=(0, 0, -0.5)),
              p(body=4, head=8, ra=(70, 0, -30), la=(84, 0, -8), root=(0, 0, 1)), n=10, rise=0.12)
    k.seq('m2.s10', {0.0: k.rest, 0.4: p(body=10, head=16, A=(132, 50), root=(0, 1, 0)), 0.55: p(body=12, head=18, A=(136, 52), root=(0, 1.2, 0)),
                     0.75: p(body=-12, A=(58, 62), root=(0, -0.5, 0)), 1.0: p(body=-10, A=(56, 60), root=(0, -0.5, 0))})
    # bats: hands crossed at the chest, then the arms (and the cape) spread wide
    k.seq('m3.s10', {0.0: k.rest, 0.3: p(body=-4, ra=(80, 0, -40), la=(80, 0, 40)), 0.55: p(body=10, head=20, A=(96, 96), root=(0, 1, 0)),
                     1.0: p(body=12, head=22, A=(100, 100), root=(0, 1.2, 0))})
    dash = p(body=-8, head=10, A=(-56, 14), rl=-20, ll=10, root=(0, 0.5, 1))
    k.wind('m4.s9', dash, rise=0.5)
    # step: the right claw high, the left low behind (1); both raked down past her hips (2)
    rake = p(body=(10, -20, 0), ra=(170, 0, 20), la=(-30, 0, -30), root=(0, 0, -2))
    k.strike('m4.s1', k.ext(dash), rake, at=0.35, hold=0.9, end=k.ext(rake))
    k.strike('m4.s2', k.ext(rake), p(body=-30, A=(-20, 40), root=(0, -1, -3)))
    # claw: a backhand with the right (1-2), the left back across (8)
    bh = p(body=(4, 34, 0), ra=(92, 0, -56), la=(40, 0, -30))
    out_r = p(body=(-10, -40, 0), ra=(100, 0, 76), la=(30, 0, -30), root=(0, 0, -2))
    k.wind('m5.s1', bh)
    k.strike('m5.s2', k.ext(bh), out_r)
    k.strike('m5.s8', p(body=(0, -30, 0), ra=(30, 0, 20), la=(92, 0, 56)), p(body=(-10, 40, 0), ra=(30, 0, 20), la=(100, 0, -76), root=(0, 0, -2)),
             at=0.12, chain=False)
    # shift (blood frenzy): wraps her arms around herself (9), arches back with the arms flung up and wide (4)
    hug = p(body=-10, head=-20, ra=(70, 0, -60), la=(70, 0, 60), root=(0, -0.5, 0))
    k.wind('m6.s9', hug, rise=0.3)
    k.strike('m6.s4', hug, p(body=16, head=34, A=(130, 85), root=(0, 1, 0)), at=0.1, hold=0.7, chain=False)
    # rain: the left hand raised high palm up, the right at her chest, head thrown back
    k.channel('m7.s10', p(body=(8, 0, 8), head=30, ra=(80, 0, -40), la=(176, 0, -10), root=(0, 1, 0)),
              p(body=(10, 0, 10), head=34, ra=(84, 0, -44), la=(178, 0, -18), root=(0, 1.3, 0)), n=8, rise=0.2)
    k.wind('s1', bh)
    k.strike('s2', k.ext(bh), out_r)
    out.update(k.out)

    # ============================================================== Zombie Warlord: only the melee states
    # a lurching backhand hack from over the left shoulder (the King cuts from the right)
    k, p = kit('zombie_warlord')
    hack = p(body=(8, 30, 0), ra=(130, 0, -40), la=(40, 0, -30), root=(0, 0.5, 1))
    k.wind('s1', hack)
    k.strike('s2', k.ext(hack), p(body=(-30, -30, 0), ra=(40, 0, 40), la=(30, 0, -40), root=(0, -3, -3)))
    out.update(k.out)
    import boss_stage_clips
    boss_stage_clips.build(kit, out)
    return out
