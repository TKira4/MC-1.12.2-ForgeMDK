"""
24 Bespoke Sculpted 3D Legendary Weapon JSON model builders for UndyingArcana.
Each legendary weapon uses its own custom 128x128 thematic material atlas (legend_mat_<key>.png)
and a unique high-detail multi-part silhouette matching its exact SkillCatalog.legendType!
"""
import os
import math
from gen_weapons_3d import (
    ModelBuilder, DISPLAY, add_grip, add_double_blade, add_pole_shaft, add_crystal_core, save_json
)


# ===========================================================================
# 8 BESPOKE LEGENDARY MELEE WEAPONS
# ===========================================================================
def build_stormcaller(m):
    """Lightning Katana: curved cobalt-storm blade, jagged lightning spine, crescent storm-wheel tsuba."""
    # Silk diamond-wrapped long tsuka + storm pommel gem
    m.cbox(8.0, 2.8, 8.0, 1.3, 6.8, 1.05, mat="cloth")
    m.cbox(8.0, -0.8, 8.0, 1.55, 1.0, 1.35, mat="gold")
    add_crystal_core(m, 8.0, -1.6, 8.0, size=0.85, mat="glow")
    # Ornate crescent storm-wheel tsuba guard
    m.cbox(8.0, 6.6, 8.0, 4.2, 0.65, 3.6, mat="gold")
    m.cbox(8.0, 6.6, 8.0, 3.6, 0.65, 4.2, mat="gold", rot=([8.0, 6.6, 8.0], "y", 45))
    m.cbox(8.0, 6.6, 8.0, 2.4, 0.9, 2.4, mat="dark_metal")
    m.cbox(8.0, 7.5, 8.0, 1.85, 1.15, 1.15, mat="gold")
    # Sweeping lightning-forged katana blade (-X razor edge, +X crackling jagged storm spine)
    segs = [
        (8.0, 13.4, 0.0,  1.65),
        (13.3, 18.8, 0.25, 1.58),
        (18.7, 24.0, 0.65, 1.44),
        (23.9, 28.0, 1.18, 1.15),
    ]
    for i, (ya, yb, xoff, w) in enumerate(segs):
        cx = 8.0 + xoff
        m.box(cx - w * 0.60, ya, 7.80, cx + w * 0.08, yb, 8.20, mat="blade_edge")
        m.box(cx + w * 0.02, ya, 7.64, cx + w * 0.52, yb, 8.36, mat="rune_metal")
        # Glowing plasma core strip down the hamon line
        m.box(cx - 0.18, ya, 7.58, cx + 0.16, yb, 8.42, mat="glow")
        # Jagged lightning fins projecting from back spine (+X)
        if i < 3:
            m.box(cx + 0.55, ya + 1.4, 7.82, cx + 1.85, ya + 3.6, 8.18,
                  mat="glow_edge", rot=([cx + 0.6, ya + 1.6, 8.0], "z", -22.5))
    m.box(9.0, 27.8, 7.82, 9.8, 30.2, 8.18, mat="blade_edge", rot=([9.4, 27.8, 8.0], "z", -22.5))
    return DISPLAY["katana"]


def build_earthbreaker(m):
    """Titanic Tectonic Warhammer: beveled obsidian-bronze anvil blocks, blazing magma fissures, crown spikes."""
    add_pole_shaft(m, -6.5, 26.0, r=0.80, mat="wood", band_mat="gold", tier=3)
    # Massive multi-layered beveled tectonic hammer head
    m.cbox(8.0, 21.8, 8.0, 9.6, 5.4, 5.4, mat="dark_metal")
    m.cbox(8.0, 21.8, 8.0, 4.0, 6.1, 6.1, mat="gold")
    # Glowing molten magma core fissure wrapping the head!
    m.cbox(8.0, 21.8, 8.0, 10.0, 1.5, 5.8, mat="glow")
    m.cbox(8.0, 21.8, 8.0, 1.4, 6.3, 6.3, mat="glow")
    # Front & rear stepped armored striking faces (-X and +X)
    for sign in (-1, 1):
        xf = 8.0 + sign * 5.2
        m.cbox(xf, 21.8, 8.0, 1.8, 6.2, 6.2, mat="blade_light")
        m.cbox(xf + sign * 1.0, 21.8, 8.0, 0.9, 5.2, 5.2, mat="gold")
        # Corner tectonic spikes on striking plates
        for sy in (-2.2, 2.2):
            for sz in (-2.2, 2.2):
                m.cbox(xf + sign * 1.4, 21.8 + sy, 8.0 + sz, 1.1, 0.9, 0.9, mat="blade_edge")
    # Crown spire & butt-breaker spike
    m.cbox(8.0, 26.6, 8.0, 2.4, 3.6, 2.4, mat="gold")
    m.cbox(8.0, 29.2, 8.0, 1.2, 2.2, 1.2, mat="glow")
    m.cbox(8.0, -8.2, 8.0, 1.6, 2.8, 1.6, mat="gold")
    return DISPLAY["greatsword"]


def build_bloodthirst(m):
    """Crimson Demon Battleaxe: twin sweeping jagged crimson-iron blades, bone fangs, glowing ruby heart."""
    add_pole_shaft(m, -4.5, 25.0, r=0.72, mat="wood", band_mat="dark_metal", tier=3)
    # Bone-ribbed collar rings
    for y in (1.5, 8.5, 15.0):
        m.cbox(8.0, y, 8.0, 1.85, 0.8, 1.85, mat="bone")
    # Central demon-crest axle housing a blazing ruby blood-heart
    m.cbox(8.0, 20.6, 8.0, 3.2, 5.2, 2.8, mat="dark_metal")
    add_crystal_core(m, 8.0, 20.6, 8.0, size=1.9, mat="glow")
    # Sweeping crimson demon crescent blades on both sides (asymmetric aggressive forward sweep!)
    for sign, span in [(-1, 7.6), (1, 5.8)]:
        x1 = 8.0 + sign * 1.2
        x2 = 8.0 + sign * (span * 0.72)
        x3 = 8.0 + sign * span
        m.box(min(x1, x2), 17.0, 7.50, max(x1, x2), 24.4, 8.50, mat="blade_light")
        m.box(min(x2, x3), 15.6, 7.76, max(x2, x3), 25.8, 8.24, mat="blade_edge")
        # Glowing blood-vein channel inside axe blade
        m.box(min(8.0 + sign * 2.2, 8.0 + sign * (span * 0.65)), 19.6, 7.42,
              max(8.0 + sign * 2.2, 8.0 + sign * (span * 0.65)), 21.6, 8.58, mat="glow")
        # Curved sweeping horns top & bottom
        m.box(min(8.0 + sign * (span * 0.45), 8.0 + sign * (span * 0.92)), 13.8, 7.78,
              max(8.0 + sign * (span * 0.45), 8.0 + sign * (span * 0.92)), 16.4, 8.22,
              mat="blade_edge", rot=([8.0 + sign * (span * 0.5), 16.0, 8.0], "z", -sign * 22.5))
        m.box(min(8.0 + sign * (span * 0.45), 8.0 + sign * (span * 0.92)), 25.0, 7.78,
              max(8.0 + sign * (span * 0.45), 8.0 + sign * (span * 0.92)), 27.6, 8.22,
              mat="blade_edge", rot=([8.0 + sign * (span * 0.5), 25.4, 8.0], "z", sign * 22.5))
    # Jagged demon horn crown finial
    m.cbox(8.0, 26.8, 8.0, 1.5, 4.2, 1.5, mat="bone")
    m.cbox(8.0, 29.2, 8.0, 0.85, 2.0, 0.85, mat="glow")
    return DISPLAY["greatsword"]


def build_frostfang(m):
    """Crystalline Glacier Rapier: snowflake swept-hilt guard, faceted ice-crystal needle blade."""
    add_grip(m, 0.6, 6.0, 1.0, 1.0, mat="leather", pommel_mat="gold", ring_mat="gold", tier=3)
    add_crystal_core(m, 8.0, -0.6, 8.0, size=1.05, mat="glow")
    # Ornate geometric crystalline snowflake cup-guard & swept ice-quillions
    m.cbox(8.0, 6.5, 8.0, 3.8, 0.75, 3.8, mat="gold")
    m.cbox(8.0, 6.5, 8.0, 3.8, 0.75, 3.8, mat="gold", rot=([8.0, 6.5, 8.0], "y", 45))
    # Sweeping crystal guard wings
    m.box(3.4, 6.4, 7.45, 7.2, 7.5, 8.55, mat="glow", rot=([7.0, 6.8, 8.0], "z", -22.5))
    m.box(8.8, 6.4, 7.45, 12.6, 7.5, 8.55, mat="glow", rot=([9.0, 6.8, 8.0], "z", 22.5))
    # Protective swept knuckle bow (-X)
    m.box(5.2, 1.2, 7.65, 5.95, 6.8, 8.35, mat="gold")
    m.box(5.4, 0.9, 7.65, 7.6, 1.55, 8.35, mat="gold")
    # Crystalline ice-fang faceted thrusting blade (with frost-crystal serrations at base)
    m.box(6.8, 7.2, 7.55, 9.2, 11.4, 8.45, mat="gem")
    m.box(7.35, 11.2, 7.65, 8.65, 18.8, 8.35, mat="blade_light")
    m.box(7.55, 18.7, 7.72, 8.45, 25.0, 8.28, mat="blade_edge")
    m.box(7.75, 24.9, 7.80, 8.25, 29.0, 8.20, mat="glow")
    # Glowing glacier spine core
    m.box(7.78, 7.6, 7.48, 8.22, 23.0, 8.52, mat="glow")
    return DISPLAY["rapier"]


def build_aegis_edge(m):
    """Gilded Paladin Longsword: angelic winged golden crossguard, shield crest hilt, radiant blade."""
    add_grip(m, 0.4, 6.2, 1.2, 1.2, mat="cloth", pommel_mat="gold", ring_mat="gold", tier=3)
    add_crystal_core(m, 8.0, -0.7, 8.0, size=1.0, mat="glow")
    # Sculpted angelic winged gold crossguard + central shield boss!
    m.cbox(8.0, 7.0, 8.0, 3.6, 2.2, 2.2, mat="gold")
    m.cbox(8.0, 7.0, 8.0, 2.2, 2.6, 2.5, mat="glow")
    for sign in (-1, 1):
        # Sweeping multi-feather golden wing quillions
        m.box(min(8.0 + sign * 1.4, 8.0 + sign * 5.2), 6.6, 7.40,
              max(8.0 + sign * 1.4, 8.0 + sign * 5.2), 8.0, 8.60,
              mat="gold", rot=([8.0 + sign * 1.6, 7.2, 8.0], "z", sign * 22.5))
        m.box(min(8.0 + sign * 3.2, 8.0 + sign * 6.4), 7.8, 7.55,
              max(8.0 + sign * 3.2, 8.0 + sign * 6.4), 9.0, 8.45,
              mat="gold", rot=([8.0 + sign * 3.4, 8.2, 8.0], "z", sign * 45.0))
    # Gleaming platinum-silver broad blade with golden radiant fuller
    add_double_blade(m, 8.0, 27.6, width=2.65, thick=0.64, fuller=True, tier=3, rune_core=True)
    return DISPLAY["sword_std"]


def build_dawnbreaker(m):
    """Radiant Solar Greatsword: monumental sunburst guard + split solar blade cradling a blazing sun crystal!"""
    add_grip(m, -3.2, 5.8, 1.38, 1.38, mat="leather", pommel_mat="gold", ring_mat="gold", tier=3)
    # Sunburst pommel
    m.cbox(8.0, -4.4, 8.0, 2.6, 2.6, 1.6, mat="gold", rot=([8.0, -4.4, 8.0], "z", 45))
    add_crystal_core(m, 8.0, -4.4, 8.0, size=1.1, mat="glow")
    # Monumental Sunburst Crossguard (flared gold solar rays)
    m.cbox(8.0, 6.8, 8.0, 5.2, 2.0, 2.3, mat="gold")
    for sign in (-1, 1):
        m.box(min(8.0 + sign * 2.0, 8.0 + sign * 6.8), 6.4, 7.35,
              max(8.0 + sign * 2.0, 8.0 + sign * 6.8), 8.2, 8.65,
              mat="gold", rot=([8.0 + sign * 2.0, 7.2, 8.0], "z", sign * 22.5))
        m.box(min(8.0 + sign * 3.6, 8.0 + sign * 6.2), 5.0, 7.50,
              max(8.0 + sign * 3.6, 8.0 + sign * 6.2), 6.5, 8.50,
              mat="trim" if False else "metal_trim", rot=([8.0 + sign * 3.6, 6.0, 8.0], "z", -sign * 22.5))
    # Split Solar Ring Cradle right above crossguard holding a floating blazing sun prism!
    for sign in (-1, 1):
        m.box(8.0 + sign * 2.1 - 0.55, 7.8, 7.55, 8.0 + sign * 2.1 + 0.55, 14.2, 8.45, mat="gold")
    add_crystal_core(m, 8.0, 11.0, 8.0, size=2.3, mat="glow")
    # Colossal radiant greatsword blade above the solar core!
    add_double_blade(m, 13.8, 31.6, width=3.55, thick=0.76, fuller=True, tier=3, rune_core=True)
    # Solar flame wing-fins flanking mid-blade
    for sign in (-1, 1):
        m.box(min(8.0 + sign * 1.4, 8.0 + sign * 3.0), 14.2, 7.72,
              max(8.0 + sign * 1.4, 8.0 + sign * 3.0), 18.8, 8.28,
              mat="gold", rot=([8.0 + sign * 1.6, 14.5, 8.0], "z", -sign * 22.5))
    return DISPLAY["greatsword"]


def build_gravewarden(m):
    """Bone-Iron Necrotic Halberd: gothic executioner axe head, bone rib-guard, cursed jade soul-lantern."""
    add_pole_shaft(m, -10.5, 25.0, r=0.66, mat="wood", band_mat="dark_metal", tier=3)
    # Bleached bone vertebra rings up the shaft
    for y in (-2.0, 9.5, 16.5):
        m.cbox(8.0, y, 8.0, 1.75, 0.85, 1.75, mat="bone")
    # Gothic wrought-iron socket + bone skull-boss
    m.cbox(8.0, 22.6, 8.0, 2.5, 4.4, 2.4, mat="dark_metal")
    m.cbox(8.0, 22.6, 8.0, 2.1, 2.4, 2.75, mat="bone")
    # Sweeping wicked executioner halberd axe blade (-X)
    m.box(2.8, 19.6, 7.58, 7.2, 25.4, 8.42, mat="blade_light")
    m.box(1.2, 18.4, 7.78, 3.0, 26.8, 8.22, mat="blade_edge")
    m.box(2.0, 17.0, 7.80, 4.6, 19.4, 8.20, mat="blade_edge", rot=([4.4, 19.0, 8.0], "z", 22.5))
    m.box(2.0, 26.0, 7.80, 4.6, 28.4, 8.20, mat="blade_edge", rot=([4.4, 26.4, 8.0], "z", -22.5))
    m.box(2.4, 22.0, 7.48, 6.8, 23.0, 8.52, mat="glow")
    # Rear raven-beak spike (+X) + suspended cursed emerald soul-lantern cage hanging underneath!
    m.box(9.0, 22.8, 7.62, 13.6, 24.4, 8.38, mat="bone", rot=([9.2, 23.4, 8.0], "z", -22.5))
    # Hanging lantern chain & glowing cursed jade phylactery lantern
    m.cbox(11.4, 20.8, 8.0, 0.45, 2.0, 0.45, mat="string")
    m.cbox(11.4, 18.8, 8.0, 2.2, 2.6, 2.2, mat="dark_metal")
    m.cbox(11.4, 18.8, 8.0, 1.5, 1.9, 2.45, mat="glow")
    m.cbox(11.4, 18.8, 8.0, 2.45, 1.9, 1.5, mat="glow")
    # Tall bone-iron thrusting finial
    m.box(7.15, 24.8, 7.68, 8.85, 28.8, 8.32, mat="blade_light")
    m.box(7.5, 28.7, 7.78, 8.5, 31.6, 8.22, mat="glow")
    return DISPLAY["polearm"]


def build_shadowfang(m):
    """Void-Obsidian Assassin Dagger: sleek undulating recurved kris blade, twin-fang guard, void shard pommel."""
    add_grip(m, 2.0, 6.5, 1.0, 1.0, mat="leather", pommel_mat="dark_metal", ring_mat="gold", tier=3)
    # Floating void-shard pommel
    add_crystal_core(m, 8.0, 0.5, 8.0, size=0.95, mat="glow")
    # Twin-fang swept shadow guard
    m.cbox(8.0, 7.0, 8.0, 4.2, 0.9, 1.55, mat="dark_metal")
    m.box(4.8, 6.6, 7.55, 6.8, 7.6, 8.45, mat="gold", rot=([6.6, 7.0, 8.0], "z", -22.5))
    m.box(9.2, 6.6, 7.55, 11.2, 7.6, 8.45, mat="gold", rot=([9.4, 7.0, 8.0], "z", 22.5))
    # Sleek razor-thin undulating void-kris wavy dagger blade with blazing magenta-violet cutting edge!
    wave = [
        (7.4, 10.2, -0.22, 1.65),
        (10.1, 13.0, 0.28, 1.48),
        (12.9, 15.8, -0.20, 1.18),
        (15.7, 18.6, 0.14, 0.72),
    ]
    for ya, yb, xoff, w in wave:
        cx = 8.0 + xoff
        m.box(cx - w * 0.45, ya, 7.80, cx + w * 0.45, yb, 8.20, mat="blade_light")
        m.box(cx - w * 0.56, ya, 7.86, cx - w * 0.24, yb, 8.14, mat="glow")
        m.box(cx + w * 0.24, ya, 7.86, cx + w * 0.56, yb, 8.14, mat="glow_edge")
    m.box(7.85, 18.5, 7.86, 8.25, 20.2, 8.14, mat="glow")
    return DISPLAY["dagger"]


# ===========================================================================
# 5 BESPOKE LEGENDARY BOWS (each with idle + pulling_0/1/2!)
# ===========================================================================
def build_legend_bow(m, kind, pull_stage=-1):
    is_long = kind in ("windpiercer", "starfall")
    span = 15.0 if is_long else 11.5
    flex = (pull_stage + 1) * (0.72 if is_long else 0.58) if pull_stage >= 0 else 0.0
    # Ornate central riser grip
    m.cbox(7.1, 8.0, 8.0, 1.65, 4.2, 1.65, mat="leather")
    m.cbox(6.4, 10.2, 8.0, 2.1, 1.0, 2.0, mat="gold")
    m.cbox(6.4, 5.8, 8.0, 2.1, 1.0, 2.0, mat="gold")
    add_crystal_core(m, 5.9, 8.0, 8.0, size=1.35, mat="glow")

    for sign in (-1, 1):
        y1 = 8.0 + sign * 2.4
        y2 = 8.0 + sign * (span * 0.54)
        y3 = 8.0 + sign * span
        # Inner decorated limb
        m.box(6.0, min(y1, y2), 7.35, 7.5, max(y1, y2), 8.65, mat="blade_light")
        m.box(5.7, min(y1 + sign * 1.0, y2 - sign * 1.0), 7.55, 6.2, max(y1 + sign * 1.0, y2 - sign * 1.0), 8.45, mat="glow")
        # Outer sweeping limb
        x_tip = 9.2 + flex
        m.box(6.8, min(y2, y3 - sign * 1.5), 7.45, x_tip, max(y2, y3 - sign * 1.5), 8.55,
              mat="blade_light", rot=([6.8, y2, 8.0], "z", -sign * 22.5))

        # Unique Legendary Limb Ornaments per Bow!
        if kind == "windpiercer":
            # Sweeping feathered wind-wings fanning off both limbs
            for k in range(3):
                fy = y2 + sign * (k * 2.1)
                m.box(3.0 + k * 0.8, fy - 0.55, 7.75, 6.6 + k * 0.5, fy + 0.55, 8.25,
                      mat="blade_edge" if k % 2 == 0 else "glow",
                      rot=([6.4, fy, 8.0], "z", sign * 22.5))
            m.cbox(x_tip + 0.7, y3, 8.0, 1.4, 1.6, 1.4, mat="gold")
        elif kind == "starfall":
            # Celestial crescent-moon gold limb finials + star sight ring!
            m.cbox(x_tip + 0.6, y3, 8.0, 2.4, 1.1, 1.4, mat="gold", rot=([x_tip, y3, 8.0], "z", sign * 45))
            m.cbox(x_tip + 1.4, y3 + sign * 0.9, 8.0, 1.2, 1.2, 1.2, mat="glow", rot=([x_tip + 1.4, y3 + sign * 0.9, 8.0], "z", 45))
            if sign == 1:
                m.cbox(4.6, 8.0, 8.0, 0.55, 3.6, 3.6, mat="gold")
                m.cbox(4.6, 8.0, 8.0, 0.8, 1.4, 1.4, mat="glow")
        elif kind == "thunderstring":
            # Tesla copper conductor coils along limbs + forked lightning prongs at tips!
            for cy_off in (3.6, 6.2):
                m.cbox(6.7, 8.0 + sign * cy_off, 8.0, 2.4, 0.9, 2.4, mat="gold")
            m.cbox(x_tip + 0.6, y3, 8.0, 1.6, 1.6, 1.6, mat="glow", rot=([x_tip + 0.6, y3, 8.0], "z", 45))
            m.box(x_tip - 1.8, y3 - 0.35, 7.75, x_tip + 0.6, y3 + 0.35, 8.25, mat="gold", rot=([x_tip, y3, 8.0], "z", -sign * 22.5))
        elif kind == "hydra":
            # Sculpted fanged twin serpent heads at upper & lower limb tips!
            m.cbox(x_tip + 0.5, y3, 8.0, 2.6, 2.0, 2.2, mat="blade_light")
            m.cbox(x_tip - 0.8, y3 + sign * 0.4, 8.0, 1.4, 1.1, 1.8, mat="gold")  # serpent snout
            m.cbox(x_tip - 1.2, y3 - sign * 0.3, 7.45, 0.6, 1.1, 0.45, mat="bone")  # fangs
            m.cbox(x_tip - 1.2, y3 - sign * 0.3, 8.55, 0.6, 1.1, 0.45, mat="bone")
            m.cbox(x_tip + 0.2, y3 + sign * 0.5, 8.0, 0.8, 0.6, 2.4, mat="glow")  # glowing eyes
        elif kind == "venomstring":
            # Spiked organic chitin-bone predator bow + glowing emerald venom sacs!
            m.cbox(5.4, 8.0 + sign * 3.8, 8.0, 1.6, 2.4, 2.2, mat="glow")  # venom sac
            for k in range(3):
                sy = 8.0 + sign * (4.5 + k * 2.2)
                m.box(4.6, sy - 0.35, 7.75, 6.4, sy + 0.35, 8.25, mat="bone", rot=([6.2, sy, 8.0], "z", sign * 22.5))
            m.cbox(x_tip + 0.7, y3, 8.0, 1.4, 1.6, 1.4, mat="bone")

    # Razor-thin taut bowstring (straight when idle, smoothly rotated 22.5/45 deg V-strings when drawn!)
    sx_tip = 9.5 + flex
    if pull_stage < 0:
        m.box(sx_tip - 0.14, 8.0 - span, 7.86, sx_tip + 0.14, 8.0 + span, 8.14, mat="string")
    else:
        ang_deg = 22.5 if pull_stage <= 1 else 45.0
        seg_len = math.hypot(span * math.tan(math.radians(ang_deg)), span)
        for sign in (-1, 1):
            y_tip = 8.0 + sign * span
            if sign > 0:
                m.box(sx_tip - 0.14, y_tip - seg_len, 7.86, sx_tip + 0.14, y_tip, 8.14,
                      mat="string", rot=([sx_tip, y_tip, 8.0], "z", ang_deg))
            else:
                m.box(sx_tip - 0.14, y_tip, 7.86, sx_tip + 0.14, y_tip + seg_len, 8.14,
                      mat="string", rot=([sx_tip, y_tip, 8.0], "z", -ang_deg))
        actual_nx = sx_tip + span * math.tan(math.radians(ang_deg))
        ax_back = actual_nx
        ax_tip = ax_back - (16.5 if is_long else 14.2)
        m.box(ax_tip + 2.4, 8.30, 7.76, ax_back, 8.76, 8.24, mat="gold")
        m.box(ax_tip, 8.05, 7.66, ax_tip + 2.6, 9.02, 8.34, mat="glow")
        m.box(ax_back - 2.6, 7.85, 7.90, ax_back - 0.2, 9.22, 8.10, mat="glow_edge")
        m.box(ax_back - 2.6, 8.42, 7.40, ax_back - 0.2, 8.64, 8.60, mat="glow_edge")
    return DISPLAY["longbow" if is_long else "bow"]


# ===========================================================================
# 7 BESPOKE LEGENDARY ELEMENTAL STAVES / SCEPTER / ROD
# ===========================================================================
def build_phoenix(m):
    """Phoenix Staff: grand sweeping sculpted golden phoenix wings cradling a blazing sun orb."""
    add_pole_shaft(m, -10.5, 21.5, r=0.64, mat="wood", band_mat="gold", tier=3)
    m.cbox(8.0, 22.0, 8.0, 3.0, 1.8, 2.4, mat="gold")
    # Grand sweeping multi-layered golden & flame phoenix wings (4 tiered feathers each side!)
    for sign in (-1, 1):
        for k, (dx, dy, h, ang) in enumerate([(2.6, 24.4, 4.8, 22.5), (4.6, 26.8, 6.2, 45.0), (6.8, 29.0, 5.2, 45.0), (4.2, 23.0, 3.4, 45.0)]):
            cx = 8.0 + sign * dx
            m.cbox(cx, dy, 8.0, 1.4, h, 0.85, mat="gold" if k % 2 == 0 else "glow_edge",
                   rot=([cx, dy - h * 0.3, 8.0], "z", -sign * ang))
    # Blazing sun-fire phoenix orb core + solar crest crown
    add_crystal_core(m, 8.0, 26.6, 8.0, size=2.9, mat="glow")
    m.cbox(8.0, 30.8, 8.0, 1.6, 2.6, 1.6, mat="gold", rot=([8.0, 30.8, 8.0], "y", 45))
    return DISPLAY["polearm"]


def build_glacier(m):
    """Glacier Scepter: faceted frost-silver scepter crowned with a 3D crystalline ice-star snowflake."""
    add_grip(m, -1.5, 14.5, 1.2, 1.2, mat="wood", pommel_mat="gold", ring_mat="gold", tier=3)
    m.cbox(8.0, 4.5, 8.0, 1.4, 5.2, 1.4, mat="leather")
    m.cbox(8.0, 15.8, 8.0, 2.8, 1.8, 2.8, mat="gold")
    # 3D 8-pointed crystalline snowflake star crown!
    for ang in (0.0, 45.0):
        m.cbox(8.0, 21.0, 8.0, 8.8, 1.1, 0.9, mat="blade_light", rot=([8.0, 21.0, 8.0], "z", ang))
        m.cbox(8.0, 21.0, 8.0, 1.1, 8.8, 0.9, mat="blade_light", rot=([8.0, 21.0, 8.0], "z", ang))
        m.cbox(8.0, 21.0, 8.0, 0.9, 8.8, 1.1, mat="gem", rot=([8.0, 21.0, 8.0], "x", ang))
    add_crystal_core(m, 8.0, 21.0, 8.0, size=2.5, mat="glow")
    return DISPLAY["sword_std"]


def build_stormlord(m):
    """Stormlord Rod: forged storm-steel & copper Tesla rod with triple concentric rings & lightning prongs."""
    add_pole_shaft(m, -8.5, 22.0, r=0.64, mat="dark_metal", band_mat="gold", tier=3)
    # Triple stepped copper Tesla capacitor rings
    for y, r in [(16.5, 3.0), (19.0, 3.8), (21.5, 4.6)]:
        m.cbox(8.0, y, 8.0, r, 0.85, r, mat="gold")
        m.cbox(8.0, y, 8.0, r + 0.35, 0.35, r + 0.35, mat="glow")
    # Twin curved lightning conductor prongs + blazing cyan storm core
    for sign in (-1, 1):
        m.box(8.0 + sign * 2.8 - 0.5, 22.0, 7.55, 8.0 + sign * 2.8 + 0.5, 29.5, 8.45,
              mat="blade_light", rot=([8.0 + sign * 2.2, 22.4, 8.0], "z", -sign * 22.5))
        m.cbox(8.0 + sign * 3.8, 29.8, 8.0, 1.3, 1.3, 1.3, mat="gold")
    add_crystal_core(m, 8.0, 26.8, 8.0, size=2.45, mat="glow")
    return DISPLAY["polearm"]


def build_lich(m):
    """Lich Staff: gnarled iron-bone necromancer staff with 4 skeletal claw prongs gripping a cursed skull-orb."""
    add_pole_shaft(m, -10.5, 21.5, r=0.66, mat="dark_metal", band_mat="bone", tier=3)
    # Skeletal spine knuckle rings
    for y in (0.0, 9.5, 16.5):
        m.cbox(8.0, y, 8.0, 1.9, 0.9, 1.9, mat="bone")
    m.cbox(8.0, 22.0, 8.0, 3.0, 2.0, 3.0, mat="bone")
    # 4 curving skeletal rib-claw prongs cradling the phylactery!
    for sign in (-1, 1):
        m.box(8.0 + sign * 2.6 - 0.48, 22.4, 7.52, 8.0 + sign * 2.6 + 0.48, 28.6, 8.48,
              mat="bone", rot=([8.0 + sign * 1.8, 22.8, 8.0], "z", -sign * 22.5))
        m.box(8.0 + sign * 2.2 - 0.42, 27.6, 7.58, 8.0 + sign * 2.2 + 0.42, 30.8, 8.42,
              mat="bone", rot=([8.0 + sign * 3.2, 28.0, 8.0], "z", sign * 22.5))
        m.box(7.52, 22.4, 8.0 + sign * 2.6 - 0.48, 8.48, 28.2, 8.0 + sign * 2.6 + 0.48,
              mat="dark_metal", rot=([8.0, 22.8, 8.0 + sign * 1.8], "x", sign * 22.5))
    # Glowing cursed jade phylactery skull-orb!
    m.cbox(8.0, 26.4, 8.0, 3.1, 3.3, 3.1, mat="glow")
    m.cbox(8.0, 26.4, 8.0, 2.5, 3.7, 2.5, mat="gem", rot=([8.0, 26.4, 8.0], "y", 45))
    return DISPLAY["polearm"]


def build_gaia(m):
    """Gaia Staff: ancient twisting living-root druid staff with branching boughs & emerald world-heart."""
    add_pole_shaft(m, -10.5, 21.0, r=0.70, mat="wood", band_mat="gold", tier=3)
    # Twisting organic vine/root wrap spirals
    for k, y in enumerate([2.0, 7.0, 12.0, 17.0]):
        m.cbox(8.0 + (0.45 if k % 2 == 0 else -0.45), y, 8.0, 1.9, 1.1, 1.9,
               mat="cloth", rot=([8.0, y, 8.0], "z", 22.5 if k % 2 == 0 else -22.5))
    # Branching curved tree-root cradle + emerald leaf crests
    for sign in (-1, 1):
        m.box(8.0 + sign * 2.4 - 0.55, 21.0, 7.45, 8.0 + sign * 2.4 + 0.55, 27.6, 8.55,
              mat="wood", rot=([8.0 + sign * 1.4, 21.5, 8.0], "z", -sign * 22.5))
        m.cbox(8.0 + sign * 4.4, 26.8, 8.0, 2.2, 1.2, 0.9, mat="blade_light",
               rot=([8.0 + sign * 3.8, 26.8, 8.0], "z", sign * 22.5))
        m.cbox(8.0 + sign * 3.2, 29.4, 8.0, 1.8, 1.1, 0.85, mat="blade_edge",
               rot=([8.0 + sign * 3.0, 29.4, 8.0], "z", -sign * 22.5))
    add_crystal_core(m, 8.0, 26.0, 8.0, size=2.65, mat="glow")
    return DISPLAY["polearm"]


def build_archon(m):
    """Archon Staff: High-Arcana sovereign staff with nested golden celestial astrolabe rings & floating prism."""
    add_pole_shaft(m, -10.5, 21.0, r=0.62, mat="dark_metal", band_mat="gold", tier=3)
    m.cbox(8.0, 21.4, 8.0, 2.8, 1.5, 2.8, mat="gold")
    # Nested golden celestial astrolabe rings orbiting the levitating amethyst prism!
    cy = 26.4
    for r, ax, ang in [(4.2, "z", 22.5), (3.4, "x", 45.0)]:
        for d in (-r, r):
            m.cbox(8.0 + d, cy, 8.0, 0.65, r * 2.0, 0.65, mat="gold", rot=([8.0, cy, 8.0], ax, ang))
            m.cbox(8.0, cy + d, 8.0, r * 2.0, 0.65, 0.65, mat="gold", rot=([8.0, cy, 8.0], ax, ang))
    # Floating luminous arcane diamond prism + zenith star
    add_crystal_core(m, 8.0, cy, 8.0, size=2.4, mat="glow")
    m.cbox(8.0, 31.0, 8.0, 1.4, 1.4, 1.4, mat="gold", rot=([8.0, 31.0, 8.0], "z", 45))
    return DISPLAY["polearm"]


def build_seraph(m):
    """Seraph Staff: radiant ivory-and-gold celestial staff with grand sweeping angelic wings, halo & luminous pearl."""
    add_pole_shaft(m, -10.5, 21.5, r=0.62, mat="bone", band_mat="gold", tier=3)
    m.cbox(8.0, 22.0, 8.0, 2.8, 1.6, 2.6, mat="gold")
    # Grand sweeping ivory & gold angelic wing crests flanking the staff head
    for sign in (-1, 1):
        m.cbox(8.0 + sign * 3.0, 24.8, 8.0, 1.5, 5.6, 0.85, mat="bone",
               rot=([8.0 + sign * 2.2, 23.2, 8.0], "z", -sign * 22.5))
        m.cbox(8.0 + sign * 5.6, 27.6, 8.0, 1.4, 6.4, 0.80, mat="gold",
               rot=([8.0 + sign * 4.4, 25.4, 8.0], "z", -sign * 45.0))
        m.cbox(8.0 + sign * 7.4, 29.4, 8.0, 1.2, 4.4, 0.75, mat="bone",
               rot=([8.0 + sign * 6.4, 27.8, 8.0], "z", -sign * 45.0))
    # Celestial golden halo ring behind/above luminous pearl orb!
    cy = 26.8
    for d in (-3.2, 3.2):
        m.cbox(8.0 + d, cy, 8.0, 0.6, 6.4, 0.6, mat="gold")
        m.cbox(8.0, cy + d, 8.0, 6.4, 0.6, 0.6, mat="gold")
    add_crystal_core(m, 8.0, cy, 8.0, size=2.6, mat="glow")
    return DISPLAY["polearm"]


# ===========================================================================
# 4 BESPOKE LEGENDARY GUNS (all cleanly facing -Z forward!)
# ===========================================================================
def build_peacemaker(m):
    """Ornate Ivory & Gold 6-Shooter Arcane Revolver facing -Z."""
    # Long gleaming blued-silver & gilded octagonal barrel
    m.box(7.2, 9.5, -1.6, 8.8, 11.2, 6.2, mat="blade_light")
    m.box(7.4, 11.1, -1.2, 8.6, 11.8, 6.2, mat="gold")  # gilded top ventilated rib
    m.box(7.35, 8.7, -1.2, 8.65, 9.5, 5.6, mat="dark_metal")  # under-barrel ejector rod
    # Sculpted 6-chamber revolving gold-fluted cylinder!
    m.cbox(8.0, 9.8, 7.6, 2.9, 2.9, 3.2, mat="gold")
    m.cbox(8.0, 9.8, 7.6, 2.7, 2.7, 3.3, mat="dark_metal", rot=([8.0, 9.8, 7.6], "z", 45))
    # Engraved frame, hammer & trigger guard
    m.box(7.1, 8.0, 5.4, 8.9, 11.4, 11.4, mat="gold")
    m.box(7.6, 5.8, 6.8, 8.4, 6.3, 9.8, mat="gold")
    m.box(7.6, 5.8, 6.8, 8.4, 8.0, 7.3, mat="gold")
    m.box(7.6, 10.6, 11.3, 8.4, 12.3, 12.6, mat="gold", rot=([8.0, 10.8, 11.4], "x", -22.5))
    # Ergonomically swept-back pearl-ivory revolver grip (tilts toward +Z away from muzzle!)
    m.box(7.05, 2.4, 9.2, 8.95, 8.4, 11.8, mat="bone", rot=([8.0, 8.2, 10.5], "x", -22.5))
    m.box(6.95, 1.8, 9.0, 9.05, 2.8, 12.0, mat="gold", rot=([8.0, 8.2, 10.5], "x", -22.5))
    m.box(7.75, 11.8, -1.0, 8.25, 12.5, -0.1, mat="glow")
    return DISPLAY["gun_pistol"]


def build_dragons_roar(m):
    """Heavy Crimson & Brass Double-Barrel Dragon-Jaw Trench Shotgun facing -Z."""
    # Twin heavy crimson-forged barrels
    m.box(6.35, 9.0, -6.5, 7.85, 10.8, 8.0, mat="blade_light")
    m.box(8.15, 9.0, -6.5, 9.65, 10.8, 8.0, mat="blade_light")
    # Sculpted brass horned dragon-jaw muzzle shroud + fangs!
    m.box(6.0, 8.5, -7.8, 10.0, 11.3, -4.4, mat="gold")
    m.box(6.2, 11.1, -6.4, 7.0, 12.8, -4.8, mat="bone", rot=([6.6, 11.2, -5.4], "x", -22.5))  # horns
    m.box(9.0, 11.1, -6.4, 9.8, 12.8, -4.8, mat="bone", rot=([9.4, 11.2, -5.4], "x", -22.5))
    m.box(6.2, 7.6, -7.6, 6.9, 8.7, -6.6, mat="bone")  # muzzle fangs
    m.box(9.1, 7.6, -7.6, 9.8, 8.7, -6.6, mat="bone")
    # Blazing ember heat vents along barrel sides
    m.box(6.25, 9.5, -3.6, 9.75, 10.3, 4.4, mat="glow")
    # Heavy carved hardwood pump & dragon-plated receiver
    m.box(6.55, 7.2, -3.0, 9.45, 9.0, 4.6, mat="wood")
    m.box(6.5, 7.4, 5.8, 9.5, 11.2, 12.2, mat="dark_metal")
    m.box(6.4, 8.4, 6.8, 9.6, 10.2, 11.0, mat="gold")
    m.box(6.9, 4.4, 11.6, 9.1, 9.2, 18.2, mat="wood", rot=([8.0, 8.2, 11.8], "x", 22.5))
    m.box(7.5, 5.8, 8.2, 8.5, 6.4, 11.2, mat="gold")
    return DISPLAY["gun_long"]


def build_widowmaker(m):
    """Matte-Obsidian & Crimson-Rune Precision Rail-Sniper Rifle facing -Z."""
    # Ultra-long fluted railgun sniper barrel with blazing crimson accelerator core
    m.box(7.25, 9.1, -11.5, 8.75, 10.6, 7.2, mat="dark_metal")
    m.box(7.10, 9.55, -10.8, 8.90, 10.15, 5.2, mat="glow")  # crimson rail core
    m.box(6.95, 8.85, -12.6, 9.05, 10.85, -11.0, mat="blade_light")  # heavy muzzle brake
    # Sleek angular carbon-obsidian chassis & crimson cheek-rest tactical stock
    m.box(6.75, 7.4, -3.0, 9.25, 9.3, 11.8, mat="dark_metal")
    m.box(6.65, 8.2, 2.0, 9.35, 9.0, 10.8, mat="gold")
    m.box(7.1, 4.8, 11.4, 8.9, 8.8, 18.4, mat="dark_metal", rot=([8.0, 8.2, 11.6], "x", 22.5))
    m.box(7.25, 7.6, 13.0, 8.75, 9.2, 16.8, mat="leather", rot=([8.0, 8.2, 11.6], "x", 22.5))
    # Extended sniper magazine & folded bipod lugs
    m.box(7.35, 4.2, 4.8, 8.65, 7.6, 7.8, mat="dark_metal")
    m.box(7.55, 6.0, 8.0, 8.45, 6.5, 11.0, mat="gold")
    # High-power crimson-lens brass sniper optic
    m.box(7.55, 10.6, 4.6, 8.45, 11.6, 5.6, mat="gold")
    m.box(7.55, 10.6, 9.0, 8.45, 11.6, 10.0, mat="gold")
    m.box(7.15, 11.4, 1.8, 8.85, 13.1, 11.6, mat="dark_metal")
    m.box(6.95, 11.2, 0.4, 9.05, 13.3, 2.0, mat="gold")
    m.box(7.2, 11.45, 0.1, 8.8, 13.05, 0.5, mat="glow")
    return DISPLAY["gun_long"]


def build_thunderclap(m):
    """Titanic Storm-Bronze & Arcane Hand-Cannon with triple glowing cyan capacitor coils facing -Z."""
    # Massive octagonal storm-iron & bronze main cannon bore
    m.box(5.8, 7.6, -6.8, 10.2, 12.0, 9.0, mat="dark_metal")
    # Flared dragon-bell muzzle with golden rim
    m.box(5.1, 6.9, -8.4, 10.9, 12.7, -6.2, mat="blade_light")
    m.box(4.8, 6.6, -9.2, 11.2, 13.0, -8.1, mat="gold")
    # Triple glowing cyan storm-capacitor coils wrapping the barrel!
    for zb in (-4.4, -0.6, 3.2):
        m.box(5.5, 7.3, zb, 10.5, 12.3, zb + 1.2, mat="gold")
        m.box(5.3, 7.5, zb + 0.3, 10.7, 12.1, zb + 0.9, mat="glow")
    # Twin side brass lightning-arc rails
    m.box(5.0, 9.2, -6.4, 5.7, 10.4, 7.6, mat="gold")
    m.box(10.3, 9.2, -6.4, 11.0, 10.4, 7.6, mat="gold")
    # Heavy oak cradle stock & glowing top storm-capacitor core
    m.box(6.3, 5.4, -1.6, 9.7, 7.8, 12.2, mat="wood")
    m.box(6.7, 3.2, 11.2, 9.3, 8.0, 17.0, mat="wood_dark", rot=([8.0, 7.4, 11.4], "x", 22.5))
    m.box(7.2, 3.8, 7.2, 8.8, 6.0, 9.4, mat="leather")
    add_crystal_core(m, 8.0, 12.8, 6.8, size=1.6, mat="glow")
    return DISPLAY["gun_cannon"]


LEGEND_MELEE_STAFF_GUN = {
    "stormcaller": build_stormcaller,
    "earthbreaker": build_earthbreaker,
    "bloodthirst": build_bloodthirst,
    "frostfang": build_frostfang,
    "aegis_edge": build_aegis_edge,
    "dawnbreaker": build_dawnbreaker,
    "gravewarden": build_gravewarden,
    "shadowfang": build_shadowfang,
    "phoenix": build_phoenix,
    "glacier": build_glacier,
    "stormlord": build_stormlord,
    "lich": build_lich,
    "gaia": build_gaia,
    "archon": build_archon,
    "seraph": build_seraph,
    "peacemaker": build_peacemaker,
    "dragons_roar": build_dragons_roar,
    "widowmaker": build_widowmaker,
    "thunderclap": build_thunderclap,
}

LEGEND_BOWS = ("windpiercer", "starfall", "thunderstring", "hydra", "venomstring")


def generate_all_legends(models_dir):
    count = 0
    for key, fn in LEGEND_MELEE_STAFF_GUN.items():
        tex_ref = f"undyingarcana:items/legend_mat_{key}"
        mb = ModelBuilder(tex_ref)
        disp = fn(mb)
        save_json(os.path.join(models_dir, f"legend_{key}.json"), mb.build(disp))
        count += 1

    for key in LEGEND_BOWS:
        base_name = f"legend_{key}"
        tex_ref = f"undyingarcana:items/legend_mat_{key}"
        overrides = [
            {"predicate": {"pulling": 1}, "model": f"undyingarcana:item/{base_name}_pulling_0"},
            {"predicate": {"pulling": 1, "pull": 0.65}, "model": f"undyingarcana:item/{base_name}_pulling_1"},
            {"predicate": {"pulling": 1, "pull": 0.9}, "model": f"undyingarcana:item/{base_name}_pulling_2"},
        ]
        mb = ModelBuilder(tex_ref)
        disp = build_legend_bow(mb, key, pull_stage=-1)
        save_json(os.path.join(models_dir, f"{base_name}.json"), mb.build(disp, overrides))
        count += 1
        for ps in (0, 1, 2):
            mb = ModelBuilder(tex_ref)
            disp = build_legend_bow(mb, key, pull_stage=ps)
            save_json(os.path.join(models_dir, f"{base_name}_pulling_{ps}.json"), mb.build(disp))
            count += 1

    print(f"Generated {count} bespoke 3D Legendary weapon JSON models (all 24 Legendaries + bow pull states)!")


if __name__ == "__main__":
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "undyingarcana"))
    generate_all_legends(os.path.join(root, "models", "item"))
