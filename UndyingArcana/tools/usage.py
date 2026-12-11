"""Every (boss, move, state) pair the boss code plays, read from the sources."""
import re, os
SRC = 'C:/Users/IMBA/Documents/GitHub/MC-1.12.2-ForgeMDK/UndyingArcana/src/main/java/com/imba/undyingarcana'
A = dict(IDLE=0, WINDUP=1, CLEAVE=2, CHANNEL=3, SLAM=4, STUNNED=5, LUNGE=6, THRUST=7, BACKHAND=8, KNEEL=9, RAISE=10)
IDS = {'InfernalBrute': 'infernal_brute', 'BoneColossus': 'bone_colossus', 'PlagueMother': 'plague_mother', 'FrostLich': 'frost_lich',
       'MirrorLich': 'mirror_lich', 'ThunderWarden': 'thunder_warden', 'GaleSovereign': 'gale_sovereign', 'UndyingKing': 'undying_king',
       'FallenSeraph': 'fallen_seraph', 'VoidStalker': 'void_stalker', 'CrimsonMatriarch': 'crimson_matriarch'}
def body_of(src, sig):
    mm = re.search(sig, src)
    if not mm: return ''
    b = src[mm.end():]; d = 1; i = 0
    while d and i < len(b):
        d += b[i] == '{'; d -= b[i] == '}'; i += 1
    return b[:i]
def states(body):
    out = set()
    for expr in re.findall(r'playAnim\((.+?), [^,;]+\);', body):
        if '?' in expr:
            expr = expr.split('?', 1)[1]
        for tok in re.split(r'[\s:()]+', expr):
            tok = tok.replace('ANIM_', '').replace('EntityLSBoss.', '')
            if tok.isdigit(): out.add(int(tok))
            elif tok in A: out.add(A[tok])
    out.discard(0)
    return out
def usage():
    res = {}
    for cls, bid in IDS.items():
        src = open(os.path.join(SRC, 'Entity%s.java' % cls), encoding='utf-8').read()
        rm = body_of(src, r'protected void runMove\(int \w+, EntityLivingBase \w+\) \{')
        consts = {k: int(v) for k, v in re.findall(r'\b([A-Z_0-9]+) = (\d+)', src[:4000])}
        cases = re.findall(r'case (\w+):\s*\{?\s*(?:this\.)?(\w+)\(', rm)
        moves = {}
        if cases:
            for c, m in cases:
                idx = int(c) if c.isdigit() else consts[c]
                moves[idx] = states(body_of(src, r'private (?:void|int) %s\(EntityLivingBase \w+[^)]*\) \{' % m))
        else:  # Mirror Lich: one body for every spell, SHIFT has its own
            n = consts['SHIFT']
            common = states(rm.split('return;', 1)[1])
            for i in range(n):
                moves[i] = set(common)
            moves[n] = states(body_of(src, r'private void shift\(EntityLivingBase \w+\) \{'))
        res[bid] = moves
    return res
if __name__ == '__main__':
    import json, sys
    u = usage()
    have = set()
    for f in os.listdir(sys.argv[1]):
        have |= {n.replace('animation.', '', 1) for n in json.load(open(os.path.join(sys.argv[1], f)))['animations']}
    miss, extra = [], []
    for b, moves in u.items():
        for m, ss in sorted(moves.items()):
            for s in sorted(ss):
                if s != 5 and 'boss.%s.m%d.s%d' % (b, m, s) not in have: miss.append('%s m%d s%d' % (b, m, s))
    for n in sorted(have):
        g = re.match(r'boss\.(\w+)\.m(\d+)\.s(\d+)$', n)
        if g and int(g.group(3)) not in u.get(g.group(1), {}).get(int(g.group(2)), set()): extra.append(n)
    print('pairs', sum(len(s) for mv in u.values() for s in mv.values()), 'missing', miss, 'unused', extra)
    print('JAVA', ';'.join('%s:%s' % (b, ','.join('%d=%s' % (m, ''.join('%d.' % s for s in sorted(ss))) for m, ss in sorted(mv.items()))) for b, mv in u.items()))
