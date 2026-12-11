import math, random, sys
from PIL import Image
N = 48; S = 10
random.seed(7)
img = Image.new('RGB', (N, N))
px = img.load()
cx = cy = (N - 1) / 2
# night sky: dark violet with a vignette and dithered stars
for y in range(N):
    for x in range(N):
        d = math.hypot(x - cx, y - cy) / (N / 2)
        k = max(0.0, 1.0 - d * 0.75)
        px[x, y] = (int(14 + 26 * k), int(10 + 12 * k), int(26 + 40 * k))
for _ in range(40):
    x, y = random.randrange(N), random.randrange(N)
    if math.hypot(x - cx, y - cy) > 19:
        px[x, y] = (120, 110, 160)
# arcane rune circle
for a in range(720):
    t = a / 720 * 2 * math.pi
    for r, c in ((19.5, (150, 80, 230)), (17.0, (95, 45, 160))):
        x, y = int(round(cx + math.cos(t) * r)), int(round(cy + math.sin(t) * r))
        px[x, y] = c
for i in range(12):
    t = i / 12 * 2 * math.pi
    for r in (17.8, 18.6):
        x, y = int(round(cx + math.cos(t) * r)), int(round(cy + math.sin(t) * r))
        px[x, y] = (215, 160, 255)
# glow inside the circle
for y in range(N):
    for x in range(N):
        d = math.hypot(x - cx, y - cy)
        if d < 16.5:
            g = (1 - d / 16.5) ** 1.5
            r0, g0, b0 = px[x, y]
            px[x, y] = (int(r0 + 40 * g), int(g0 + 70 * g), int(b0 + 30 * g))
SKULL = [
    "......########......",
    "....############....",
    "...##############...",
    "..################..",
    ".##################.",
    ".##################.",
    ".##################.",
    ".###EEEE####EEEE###.",
    ".##EEEEEE##EEEEEE##.",
    ".##EEgEEE##EEEgEE##.",
    ".##EEEEEE##EEEEEE##.",
    "..##EEEE####EEEE##..",
    "..#######NN#######..",
    "...######NN######...",
    "....############....",
    "....#T#T#T#T#T#T....",
    "....############....",
    ".....##########.....",
]
ox, oy = int(cx - 9.5), int(cy - 9.5)
for j, row in enumerate(SKULL):
    for i, ch in enumerate(row):
        x, y = ox + i, oy + j
        if ch == '#':
            shade = 0.82 + 0.18 * (1 - j / len(SKULL)) - (0.12 if i < 4 or i > 15 else 0)
            n = random.uniform(-0.05, 0.05)
            px[x, y] = tuple(int(v * (shade + n)) for v in (196, 214, 178))
        elif ch == 'E':
            px[x, y] = (18, 40, 20)
        elif ch == 'g':
            px[x, y] = (140, 255, 120)
        elif ch == 'N':
            px[x, y] = (30, 34, 28)
        elif ch == 'T':
            px[x, y] = (40, 30, 50)
# eye glow halo
for ex in (ox + 5, ox + 14):
    ey = oy + 9
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            if (dx or dy) and px[ex + dx, ey + dy] == (18, 40, 20):
                px[ex + dx, ey + dy] = (60, 150, 60)
# a crack and a drip of green ichor
for x, y in ((ox + 12, oy + 1), (ox + 12, oy + 2), (ox + 13, oy + 3), (ox + 13, oy + 4), (ox + 14, oy + 5)):
    px[x, y] = (90, 96, 80)
for k in range(3):
    px[ox + 4, oy + 12 + k] = (90, 200, 80)
img.resize((N * S, N * S), Image.NEAREST).save(sys.argv[1])
print('ok')
