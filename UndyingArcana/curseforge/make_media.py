"""CurseForge media: lineups of the 0.18 models, posed mid-attack, rendered with their real textures.
Run from tools/: python ../curseforge/make_media.py"""
import os, sys, math
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'tools'))
import geo_render as G
import anim_preview as A
from PIL import Image, ImageDraw, ImageFont

C = A.load(os.path.join(G.RES, 'animations'))
FONT = ImageFont.truetype('C:/Windows/Fonts/georgiab.ttf', 46)
SMALL = ImageFont.truetype('C:/Windows/Fonts/consola.ttf', 18)
BG = (24, 22, 30)
ZOOM = 2.15


def clip_for(prefixes):
    for p in prefixes:
        names = sorted(k for k in C if k.startswith(p))
        if names:
            return C[names[0]]
    return None


def tile(gid, prefixes, w, h, scale, yaw=-32, lead=3):
    m = G.Model(gid)
    c = clip_for(prefixes) if prefixes else None
    if c is not None:
        t = max(0, (c.hits[0][0] if c.hits else c.length // 2) - lead)
        P, root = G.pose(m, clip=c, t=t)
    else:
        P, root = G.pose(m)
    return G.render(m, P, root, yaw * G.RAD, size=(w, h), scale=scale * ZOOM, bg=BG)


def sheet(out, title, sub, rows):
    W = 1600
    hs = [h for h, _ in rows]
    img = Image.new('RGB', (W, 110 + sum(hs)), BG)
    d = ImageDraw.Draw(img)
    d.text((40, 22), title, font=FONT, fill=(236, 196, 120))
    d.text((44, 78), sub, font=SMALL, fill=(170, 170, 185))
    y = 110
    for h, items in rows:
        w = W // len(items)
        for i, (gid, pre, scale, label) in enumerate(items):
            im = tile(gid, pre, w, h, scale)
            img.paste(im, (i * w, y))
            ImageDraw.Draw(img).text((i * w + 12, y + h - 26), label, font=SMALL, fill=(210, 210, 220))
        y += h
    img.save(out)
    print(out)


B = lambda n: ('boss/' + n, ['boss.' + n + '.m1.', 'boss.' + n + '.m0.'])
sheet(os.path.join(HERE, 'media_bosses.png'), 'Eleven bosses and the Zombie Warlord', 'Undying Arcana 0.18: new models, every move with its own wind-up', [
    (430, [B('infernal_brute') + (4.2, 'Infernal Brute'), B('bone_colossus') + (4.0, 'Bone Colossus'), B('undying_king') + (4.2, 'Undying King'),
           B('fallen_seraph') + (4.0, 'Fallen Seraph'), B('void_stalker') + (4.0, 'Void Stalker'), B('crimson_matriarch') + (4.0, 'Crimson Matriarch')]),
    (430, [B('frost_lich') + (3.7, 'Frost Lich'), B('mirror_lich') + (3.7, 'Mirror Lich'), B('thunder_warden') + (3.3, 'Thunder Warden'),
           B('gale_sovereign') + (3.6, 'Gale Sovereign'), B('plague_mother') + (3.9, 'Plague Mother'), B('zombie_warlord') + (3.8, 'Zombie Warlord')]),
])
Z = lambda n: ('zombie/' + n, ['zombie.' + n + '.', 'zombie.swipe'])
sheet(os.path.join(HERE, 'media_zombies.png'), 'Nine kinds of undead', 'Each with its own model and its own attacks', [
    (460, [Z('walker') + (3.7, 'Walker'), Z('runner') + (3.7, 'Runner'), Z('crawler') + (3.7, 'Crawler'), Z('screamer') + (3.7, 'Screamer'), Z('spitter') + (3.7, 'Spitter')]),
    (460, [Z('bloater') + (3.3, 'Bloater'), Z('brute') + (3.2, 'Brute'), Z('armored') + (3.6, 'Armored'), Z('necromancer') + (3.6, 'Necromancer'),
           ('beast/boar', ['boar.'], 3.4, 'Mutant Boar')]),
])
H = lambda g, n, pre, label: (g + '/' + n, pre, 3.6, label)
sheet(os.path.join(HERE, 'media_factions.png'), 'Factions, bandits, mages and your clan', 'Cultists, the bone legion, bandit camps, five schools of wandering mages, clan NPCs', [
    (440, [H('human', 'cultist', ['human.cultist.'], 'Cultist'), H('human', 'priest', ['human.staff.'], 'Priest'), H('bone', 'legionary', ['human.legion.'], 'Legionary'),
           H('bone', 'bearer', ['human.bearer.'], 'Bearer'), H('human', 'bandit_chief', ['human.thug.'], 'Bandit Chief'), H('human', 'bandit_brute', ['human.thug.'], 'Bandit Brute'),
           H('human', 'mercenary', ['human.slash'], 'Mercenary')]),
    (440, [H('mage', 'pyromancer', [], 'Pyromancer'), H('mage', 'cryomancer', [], 'Cryomancer'), H('mage', 'stormcaller', [], 'Stormcaller'), H('mage', 'hexer', [], 'Hexer'),
           H('npc', 'guard', [], 'Clan Guard'), H('npc', 'healer', [], 'Healer'), H('npc', 'miner', [], 'Miner')]),
])
