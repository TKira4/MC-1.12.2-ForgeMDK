"""How far apart the bosses' (and the player groups') clips are: for each boss clip, the nearest clip of another
boss, as the RMS of the body, arm, leg, head angles and root offset over 8 samples (degrees / pixels x 4).

    python clip_diff.py [animations dir] [--all]

Fails (exit 1) if two bosses share a clip closer than MIN, or the player groups' movement loops are closer than PMIN.
"""
import math
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import anim_preview as AP  # noqa: E402

MIN = 10.0
PMIN = 12.0   # player groups over their four movement states together
PSTATE = 7.0  # and in any one state
BONES = ('body', 'rightArm', 'leftArm', 'rightLeg', 'leftLeg', 'head')
STYLES = ('heavy', 'caster', 'blade', 'agile')


def sig(c):
    out = []
    for i in range(8):
        s = c.length / 20.0 * i / 7
        for b in BONES:
            out += list(c.rot[b].sample(s)) if b in c.rot else [0.0, 0.0, 0.0]
        out += [4 * v for v in c.pos['root'].sample(s)] if 'root' in c.pos else [0.0, 0.0, 0.0]
    return out


def dist(a, b):
    return math.sqrt(sum((x - y) ** 2 for x, y in zip(a, b)) / len(a))


def main():
    d = sys.argv[1] if len(sys.argv) > 1 and not sys.argv[1].startswith('--') else \
        os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'undyingarcana', 'animations')
    C = AP.load(d)
    boss = [k for k in C if re.match(r'boss\.[a-z_]+\.(m\d+\.)?s\d+$', k) and k.split('.')[1] not in STYLES]
    S = {k: sig(C[k]) for k in boss}
    near = []
    for k in boss:
        b = k.split('.')[1]
        o = min((dist(S[k], S[x]), x) for x in boss if x.split('.')[1] != b)
        near.append((o[0], k, o[1]))
    near.sort()
    show = near if '--all' in sys.argv else near[:15]
    print('closest clips of two bosses (deg RMS):')
    for v, a, b in show:
        print('  %6.1f  %s  ~  %s' % (v, a, b))
    ds = [v for v, _, _ in near]
    bad = [n for n in near if n[0] < MIN]
    print('boss clips %d, median nearest %.1f, under %.0f: %d' % (len(ds), sorted(ds)[len(ds) // 2], MIN, len(bad)))
    pbad = []
    groups = sorted({k.split('.')[1] for k in C if re.match(r'player\.[a-z]+\.idle$', k)})
    states = ('idle', 'combat', 'walk', 'run')
    for i, a in enumerate(groups):
        for b in groups[i + 1:]:
            ds2 = [dist(sig(C['player.%s.%s' % (a, st)]), sig(C['player.%s.%s' % (b, st)])) for st in states]
            for st, v in zip(states, ds2):
                if v < PSTATE:
                    pbad.append('%s %s/%s %.1f' % (st, a, b, v))
            allv = (sum(v * v for v in ds2) / len(ds2)) ** 0.5
            if allv < PMIN:
                pbad.append('overall %s/%s %.1f' % (a, b, allv))
    print('player groups %d: %s' % (len(groups), 'ok' if not pbad else pbad))
    if bad or pbad:
        print('TOO CLOSE: %d boss pairs, player %s' % (len(bad), pbad))
        sys.exit(1)
    print('DISTINCT OK')


if __name__ == '__main__':
    main()
