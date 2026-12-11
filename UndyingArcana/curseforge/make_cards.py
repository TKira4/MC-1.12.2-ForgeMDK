"""Feature cards for the CurseForge page, built from the mod's own textures (not in-game screenshots)."""
import math, random, sys, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

T = sys.argv[1]          # textures folder
OUT = sys.argv[2]        # output folder
W, H = 1600, 900
F = 'C:/Windows/Fonts/'
def font(name, size): return ImageFont.truetype(F + name, size)
TITLE = font('georgiab.ttf', 64)
SUB = font('segoeui.ttf', 28)
LBL = font('seguisb.ttf', 22)
SMALL = font('segoeui.ttf', 19)
FOOT = font('segoeuii.ttf', 17)
GOLD = (236, 196, 92)
TEXT = (226, 220, 236)
DIM = (160, 150, 180)


def bg(seed, tint=(40, 22, 66)):
    random.seed(seed)
    im = Image.new('RGB', (W, H))
    px = im.load()
    for y in range(H):
        for x in range(0, W):
            d = math.hypot((x - W * 0.5) / W, (y - H * 0.42) / H) * 1.9
            k = max(0.0, 1.0 - d)
            n = random.randint(-4, 4)
            px[x, y] = (int(10 + tint[0] * k) + n, int(8 + tint[1] * k) + n, int(16 + tint[2] * k) + n)
    d = ImageDraw.Draw(im)
    for _ in range(90):
        x, y = random.randrange(W), random.randrange(H)
        c = random.randint(70, 140)
        d.rectangle([x, y, x + 2, y + 2], fill=(c, c - 10, c + 30))
    return im


def tex(path, size, frame_h=None):
    t = Image.open(os.path.join(T, path)).convert('RGBA')
    if frame_h:
        t = t.crop((0, 0, t.width, frame_h))
    return t.resize((size, size), Image.NEAREST)


def slot(im, x, y, s):
    d = ImageDraw.Draw(im)
    d.rectangle([x - 6, y - 6, x + s + 5, y + s + 5], fill=(22, 16, 32), outline=(96, 70, 140), width=2)
    d.line([x - 4, y + s + 3, x + s + 3, y + s + 3], fill=(60, 44, 88), width=2)


def put(im, icon, x, y):
    im.paste(icon, (x, y), icon)


def glow(im, x, y, r, col):
    g = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(g).ellipse([x - r, y - r, x + r, y + r], fill=col + (90,))
    g = g.filter(ImageFilter.GaussianBlur(r * 0.45))
    im.paste(g, (0, 0), g)


def header(im, title, sub):
    d = ImageDraw.Draw(im)
    tw = d.textlength(title, font=TITLE)
    d.text(((W - tw) / 2 + 3, 47), title, font=TITLE, fill=(0, 0, 0))
    d.text(((W - tw) / 2, 44), title, font=TITLE, fill=GOLD)
    sw = d.textlength(sub, font=SUB)
    d.text(((W - sw) / 2, 128), sub, font=SUB, fill=TEXT)
    d.line([W / 2 - 260, 178, W / 2 + 260, 178], fill=(120, 80, 190), width=2)


def footer(im):
    d = ImageDraw.Draw(im)
    s = 'Undying Arcana  \u00b7  Minecraft 1.12.2 Forge  \u00b7  artwork made from the mod\u2019s own textures'
    d.text(((W - d.textlength(s, font=FOOT)) / 2, H - 42), s, font=FOOT, fill=DIM)


def center_text(d, cx, y, s, f, fill):
    d.text((cx - d.textlength(s, font=f) / 2, y), s, font=f, fill=fill)


# ---------------------------------------------------------------- 1. bosses
def bosses():
    im = bg(1, (60, 18, 30))
    header(im, 'Eleven Bosses', 'Telegraphed moves, two phases, posture breaks and Executions. Summon them with crafted sigils.')
    B = [('bone_colossus', 'Bone Colossus', 'Desert & Mesa'), ('plague_mother', 'Plague Mother', 'Swamp'),
         ('mirror_lich', 'Mirror Lich', 'Copies your spells'), ('frost_lich', 'Frost Lich', 'Snowy lands'),
         ('infernal_brute', 'Infernal Brute', 'The Nether'), ('thunder_warden', 'Thunder Warden', 'Mountain peaks'),
         ('void_stalker', 'Void Stalker', 'The End & the deep'), ('crimson_matriarch', 'Crimson Matriarch', 'Dark forest, night'),
         ('gale_sovereign', 'Gale Sovereign', 'High in the hills'), ('fallen_seraph', 'Fallen Seraph', 'Open sky, by day'),
         ('undying_king', 'The Undying King', 'The final night')]
    d = ImageDraw.Draw(im)
    s = 96
    rows = [B[:6], B[6:]]
    y0 = 240
    for r, row in enumerate(rows):
        n = len(row)
        gap = 250
        x0 = W / 2 - (n - 1) * gap / 2
        for i, (bid, name, where) in enumerate(row):
            cx = int(x0 + i * gap)
            y = y0 + r * 280
            new = bid in ('crimson_matriarch', 'gale_sovereign', 'fallen_seraph')
            glow(im, cx, y + s // 2, 70, (230, 80, 70) if bid != 'undying_king' else (240, 200, 90))
            d = ImageDraw.Draw(im)
            slot(im, cx - s // 2, y, s)
            put(im, tex('items/sigil_%s.png' % bid, s), cx - s // 2, y)
            center_text(d, cx, y + s + 22, name, LBL, GOLD if bid == 'undying_king' else TEXT)
            center_text(d, cx, y + s + 52, where, SMALL, DIM)
            if new:
                d.rounded_rectangle([cx + 28, y - 22, cx + 92, y + 4], 6, fill=(200, 60, 50))
                center_text(d, cx + 60, y - 21, 'NEW', font('segoeuib.ttf', 17), (255, 240, 230))
    d.text((W / 2 - d.textlength('+ Boss Night every 7 days  \u00b7  roaming bosses on quiet nights  \u00b7  Blood Moon Warlord', font=SUB) / 2, 790),
           '+ Boss Night every 7 days  \u00b7  roaming bosses on quiet nights  \u00b7  Blood Moon Warlord', font=SUB, fill=(240, 150, 130))
    footer(im)
    im.save(os.path.join(OUT, 'card_bosses.png'))


# ---------------------------------------------------------------- 2. armory
def armory():
    im = bg(2, (30, 34, 70))
    header(im, 'The Armory', 'Every weapon levels up, rolls a quality and affixes, and climbs four tiers.')
    kinds = ['longsword', 'katana', 'claymore', 'greataxe', 'halberd', 'glaive', 'mace', 'claws', 'chakram', 'longbow']
    tiers = [('iron', 'Iron', (190, 190, 200)), ('steel', 'Steel', (150, 190, 230)), ('arcane', 'Arcane', (190, 130, 250)), ('soulforged', 'Soulforged', (110, 230, 190))]
    d = ImageDraw.Draw(im)
    s = 84
    gap = 116
    x0 = 330
    for c, k in enumerate(kinds):
        center_text(d, x0 + c * gap + s / 2, 214, k.capitalize(), SMALL, DIM)
    for r, (tid, tname, col) in enumerate(tiers):
        y = 258 + r * 132
        d.text((x0 - 40 - d.textlength(tname, font=LBL), y + s / 2 - 14), tname, font=LBL, fill=col)
        for c, k in enumerate(kinds):
            x = x0 + c * gap
            slot(im, x, y, s)
            put(im, tex('items/arm_%s_%s.png' % (k, tid), s), x, y)
        if r < 3:
            d.text((x0 - 40 - 22, y + s + 18), '\u25bc', font=SMALL, fill=(110, 90, 150))
    center_text(d, W / 2, 800, 'Plus martial arts, hand wraps and firearms  \u00b7  combos, stances, lock-on and finishers', SUB, (170, 200, 250))
    footer(im)
    im.save(os.path.join(OUT, 'card_armory.png'))


# ---------------------------------------------------------------- 3. magic
def magic():
    im = bg(3, (44, 24, 80))
    header(im, 'Craft Your Own Spells', 'Pick a shape and an element, set power and size in the Grimoire, then cast.')
    spells = ['bolt', 'blast', 'beam', 'nova', 'chain', 'barrage', 'rain', 'shards', 'orbit', 'wall', 'trap', 'shield', 'summon', 'blink']
    d = ImageDraw.Draw(im)
    s = 96
    gap = 182
    for i, sp in enumerate(spells):
        r, c = divmod(i, 7)
        cx = int(W / 2 + (c - 3) * gap)
        y = 230 + r * 205
        glow(im, cx, y + s // 2, 60, (150, 90, 255))
        d = ImageDraw.Draw(im)
        slot(im, cx - s // 2, y, s)
        put(im, tex('gui/spell_%s.png' % sp, s, 32), cx - s // 2, y)
        center_text(d, cx, y + s + 18, sp.capitalize(), LBL, TEXT)
    stats = ['strength', 'agility', 'vitality', 'defense', 'magic', 'weapons', 'primal', 'luck']
    center_text(d, W / 2, 652, 'Eight stats  \u00b7  39 class builds  \u00b7  elemental reactions  \u00b7  Domain Expansion  \u00b7  beast forms', SUB, (200, 170, 255))
    s2 = 48
    gap2 = 120
    for i, st in enumerate(stats):
        cx = int(W / 2 + (i - 3.5) * gap2)
        slot(im, cx - s2 // 2, 716, s2)
        put(im, tex('gui/stat_%s.png' % st, s2), cx - s2 // 2, 716)
        center_text(d, cx, 778, st.capitalize(), SMALL, DIM)
    footer(im)
    im.save(os.path.join(OUT, 'card_magic.png'))


# ---------------------------------------------------------------- 4. elites
def elites():
    im = bg(4, (60, 46, 20))
    header(im, 'Elites & Champions', 'Zombies, faction warriors and bandits roll affixes. More of them every week.')
    names = ['Shielded', 'Swift', 'Vampiric', 'Splitter', 'Bomber', 'Warded', 'Blinking', 'Thorned', 'Summoner', 'Frozen', 'Enraged', 'Mending']
    info = ['shield of 40% health, raised again at half',
            'moves 40% faster',
            'heals 40% of the damage it deals',
            'splits in two when it dies',
            'explodes when it dies',
            'takes 40% less magic damage',
            'blinks behind you from afar',
            'returns 25% of melee damage',
            'calls lesser kin to fight',
            'slowing hits, a freezing burst on death',
            'below 40% health: stronger and faster',
            'heals nearby kin']
    gems = ['sapphire', 'topaz', 'bloodstone', 'peridot', 'fire_opal', 'amethyst', 'void_crystal', 'thornstone', 'soulstone', 'aquamarine', 'ruby', 'jade']
    d = ImageDraw.Draw(im)
    s = 44
    for i, (n, t) in enumerate(zip(names, info)):
        col, row = divmod(i, 6)
        x = 170 + col * 650
        y = 222 + row * 76
        put(im, tex('items/gem_%s.png' % gems[i], s), x, y)
        d.text((x + 62, y - 2), n, font=LBL, fill=GOLD)
        d.text((x + 62, y + 24), t, font=SMALL, fill=TEXT)
        if i >= 6:
            d.rounded_rectangle([x + 62 + d.textlength(n, font=LBL) + 10, y + 2, x + 62 + d.textlength(n, font=LBL) + 62, y + 24], 5, fill=(200, 60, 50))
            d.text((x + 62 + d.textlength(n, font=LBL) + 17, y + 2), 'NEW', font=font('segoeuib.ttf', 15), fill=(255, 240, 230))
    # champion banner
    by = 700
    d.rounded_rectangle([250, by, W - 250, by + 92], 14, fill=(48, 30, 14), outline=(236, 196, 92), width=3)
    put(im, tex('items/relic_shard.png', 56), 286, by + 18)
    put(im, tex('items/relic_shard.png', 56), W - 342, by + 18)
    center_text(d, W / 2, by + 10, 'Champions', font('georgiab.ttf', 32), (255, 200, 90))
    center_text(d, W / 2, by + 52, 'Three affixes  \u00b7  a boss bar  \u00b7  four times the health  \u00b7  a relic shard every time', SMALL, TEXT)
    footer(im)
    im.save(os.path.join(OUT, 'card_elites.png'))


# ---------------------------------------------------------------- 5. treasures
def treasures():
    im = bg(5, (20, 50, 56))
    header(im, 'Gems, Relics & Mythic Gear', 'Socket jewels, wear relics, forge Mythic sets at the Relic Altar.')
    d = ImageDraw.Draw(im)
    gems = sorted(f[4:-4] for f in os.listdir(os.path.join(T, 'items')) if f.startswith('gem_'))
    relics = sorted(f[6:-4] for f in os.listdir(os.path.join(T, 'items')) if f.startswith('relic_') and f != 'relic_shard.png')
    def row(items, prefix, y, label, s=56, gap=70):
        center_text(d, W / 2, y - 44, label, LBL, GOLD)
        n = len(items)
        x0 = W / 2 - (n * gap - (gap - s)) / 2
        for i, it in enumerate(items):
            x = int(x0 + i * gap)
            slot(im, x, y, s)
            put(im, tex('items/%s%s.png' % (prefix, it), s), x, y)
    row(gems, 'gem_', 262, '%d gems' % len(gems))
    row(relics, 'relic_', 432, '%d relics' % len(relics))
    sets = ['warrior', 'ranger', 'mage']
    parts = ['helmet', 'chestplate', 'leggings', 'boots']
    center_text(d, W / 2, 558, 'Mythic sets', LBL, GOLD)
    s = 60
    for k, st in enumerate(sets):
        x0 = W / 2 - 1.5 * 360 + k * 360 + 30
        for j, p in enumerate(parts):
            x = int(x0 + j * 72)
            slot(im, x, 604, s)
            put(im, tex('items/mythic_%s_%s.png' % (st, p), s), x, 604)
        center_text(d, x0 + 1.5 * 72 + s / 2, 684, st.capitalize(), SMALL, DIM)
    center_text(d, W / 2, 760, 'Weapons roll quality from Common to Legendary  \u00b7  reforge and combine at the Altar', SUB, (150, 230, 220))
    footer(im)
    im.save(os.path.join(OUT, 'card_treasures.png'))


for f in (bosses, armory, magic, elites, treasures):
    f()
print('ok')
