import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import ShelfCraft as Craft
from craft import round_bar
from materials import IRON, LINEN, MADDER, NAVAL, OAK, SKY, TARRED, Skin, beam, boards, grille, iron, linen, pick, rope
from steel import (
    ShipPlan,
    bore,
    bronze,
    build_hull,
    canvas,
    flag,
    funnel,
    gun_tube,
    hazard,
    lay_deck,
    lifeboat,
    naval_turret,
    painted,
    pane,
    portholes,
    rails,
    railing,
    rubber,
    ship_screw,
    slab,
    smooth,
    steering,
    tube_body,
    twin,
    windows,
)

steel = iron("steel", 2)
bright = iron("bright", 3)
dark = iron("dark", 1)
grey = painted("naval", NAVAL, 2, 32)
pale = painted("naval", NAVAL, 3, 32)
pale_plain = painted("naval", NAVAL, 3)
deep = painted("naval", NAVAL, 1, 32)
black = painted("black", IRON, 1, 32)
under = painted("under", MADDER, 0, 32)
cream = painted("cream", LINEN, 3)
teak = boards("teak", OAK, 4, "z", width=4, joint=46)
steel_deck = painted("steel_deck", SKY, 0, 32)
timber = beam("timber", OAK, 2)
pale_timber = beam("pale_timber", OAK, 3)
dark_timber = beam("dark_timber", TARRED, 4)
cord = rope()
brass = bronze()
buff = painted("buff", (25, 26, 27, 5, 22), 2)


def bridge(craft, half, y, front, back, storeys, skin, window_skin, height=17, step=5):
    level = y
    for index in range(storeys):
        inset = index * 3
        zs = (front + index * step, back - index * step * 1.4)
        painting = window_skin if index == storeys - 1 else skin
        slab(craft, (-half + inset, half - inset), (level - height, level), zs, painting)
        slab(craft, (-half + inset - 1.6, half - inset + 1.6), (level - height - 1, level - height), (zs[0] - 1.6, zs[1] + 1.6), steel_deck)
        level -= height + 1
    return level


def mast(craft, z, base, top, skin=steel, yards=(0.55, 0.8), reach=16, width=1.6):
    slab(craft, (-width, width), (top, base), (z - width, z + width), skin)
    for share in yards:
        y = base + (top - base) * share
        span = reach * (1.3 - share)
        slab(craft, (-span, span), (y - 0.7, y + 0.7), (z - 0.7, z + 0.7), skin)
        for side in (-1, 1):
            craft.beam("stay", (side * span, y, z), (0, top + 2, z), 0.5, 0.5, cord)


def tripod(craft, z, base, top, skin):
    mast(craft, z, base, top, skin)
    for side in (-1, 1):
        craft.beam("mast_leg", (side * 9, base, z + 12), (side * 1, top + 14, z + 1), 1.8, 1.8, skin)


def vents(craft, y, places):
    for x, z in places:
        for side in (-1, 1):
            slab(craft, (side * x - 1.6, side * x + 1.6), (y - 9, y), (z - 1.6, z + 1.6), buff)
            slab(craft, (side * x - 2.6, side * x + 2.6), (y - 13, y - 8), (z - 3, z + 1.8), buff)
            slab(craft, (side * x - 1.8, side * x + 1.8), (y - 12.2, y - 8.8), (z - 3.4, z - 2.8), rubber("vent"))


def anchors(craft, side, y, z):
    x = side.half_width_at(z) + 0.4
    for mark in (-1, 1):
        slab(craft, (mark * (x - 1), mark * (x + 1.6)), (y - 1, y + 7), (z - 0.8, z + 0.8), dark)
        slab(craft, (mark * (x - 1), mark * (x + 1.8)), (y + 5, y + 7.4), (z - 3.4, z + 3.4), dark)


def capstan(craft, y, z):
    round_bar(craft, craft.bone(craft.label("capstan"), "body", (0, y, z)), 3, -5, 0, bright, "y")
    for side in (-1, 1):
        craft.beam("chain", (side * 2.6, y - 1, z), (side * 3, y - 1, z - 16), 1.2, 1.2, dark)


def square_sail(craft, bone, y, half, height, billow, cloth, spar):
    yard = craft.bone(craft.label("yard"), bone, (0, y, -4.6))
    craft.beam("spar", (-half - 3, 0, 0), (half + 3, 0, 0), 2.8, 2.8, spar, yard)
    sail = craft.bone(craft.label("sail"), yard, (0, 1.4, -1))
    steps = 5
    curve = [(0, height * i / steps, -billow * (1 - (2 * i / steps - 1) ** 2)) for i in range(steps + 1)]
    craft.chain("panel", curve, 0.7, half * 2, cloth, sail, (0, 0, 1), overlap=0.15, stagger=0.05)
    for x in (-0.7, -0.25, 0.25, 0.7):
        slab(craft, (x * half - 0.5, x * half + 0.5), (-1.8, 1.8), (-1.8, 1.8), cord, yard)


def sailing_warship():
    craft = Craft("sailing_warship", 1024)
    dark_plank = boards("dark_plank", TARRED, 3, "x", width=5, joint=44, nail=TARRED[5], butt=1)
    buff_plank = boards("buff_plank", OAK, 4, "x", width=5, joint=44, butt=2)
    plan = ShipPlan(50, -196, 200, -24, 26, dark_plank, painted("copper", (54, 54, 55, 55, 56), 1, 14), teak, 0.62, 12, 13, 22, buff_plank)
    hull = build_hull(craft, plan)
    for side in (-1, 1):
        for y, size in ((-12, 6), (-29, 5)):
            for index in range(9):
                z = -112 + index * 30 + (15 if y < -20 else 0)
                if z > 150:
                    continue
                x = hull.half_width_at(z)
                slab(craft, (side * (x - 1), side * (x + 0.7)), (y - size, y + size), (z - size, z + size), pale_timber)
                slab(craft, (side * (x - 1), side * (x + 0.9)), (y - size + 1.4, y + size - 1.4), (z - size + 1.4, z + size - 1.4), rubber("port"))
                slab(craft, (side * x, side * (x + 7)), (y - 1.5, y + 1.5), (z - 1.5, z + 1.5), brass)
                craft.beam("port_lid", (side * (x + 0.4), y - size, z), (side * (x + 5.4), y - size - 4, z), 0.9, size * 2 - 1, buff_plank)
    slab(craft, (-32, 32), (-46, -25), (136, 188), boards("cabin", OAK, 3, "x", width=5))
    slab(craft, (-34, 34), (-48, -46), (133, 200), teak)
    slab(craft, (-27, 27), (-44, -24), (188, 201), windows("stern", boards("stern", OAK, 2, "x", width=5), 5, 9, 6, 4))
    slab(craft, (-28, 28), (-22, -10), (195, 202), windows("stern_low", boards("stern", OAK, 2, "x", width=5), 2, 7, 6, 4))
    for y in (-46, -23, -9):
        slab(craft, (-29, 29), (y, y + 2), (194, 203.4), brass)
    for z0, z1 in ((133, 200),):
        for side in (-1, 1):
            slab(craft, (side * 33, side * 34), (-58, -48), (z0, z1), railing("quarter", 8))
    slab(craft, (-33, 33), (-58, -48), (199, 200), railing("quarter", 8))
    helm = craft.bone("helm", "body", (0, -57, 146))
    for turn in range(4):
        craft.tilted("helm_spoke", helm, (0, 0, 0), (0, 0, turn * 45), (-0.8, -6.5, -0.5), (1.6, 13, 1), pale_timber)
    slab(craft, (-2, 2), (-54, -48), (147, 151), timber)
    slab(craft, (-10, 10), (-25.6, -24), (-34, -12), grille("hatch"))
    slab(craft, (-10, 10), (-25.6, -24), (52, 74), grille("hatch"))
    cloth = linen("sailcloth", "z", seam=12, level=3)
    spar = beam("spar", OAK, 4)
    mast_wood = beam("mast_wood", OAK, 3, "y")
    for name, z, height, half in (("fore", -112, 128, 44), ("main", 12, 142, 50), ("mizzen", 116, 116, 38)):
        pole = craft.bone(f"mast_{name}", "body", (0, -24, z))
        round_bar(craft, pole, 4, -height * 0.55, 0.4, mast_wood, "y")
        round_bar(craft, pole, 2.8, -height, -height * 0.55, mast_wood, "y")
        slab(craft, (-9, 9), (-height * 0.55 - 1.6, -height * 0.55), (-7, 7), timber, pole)
        square_sail(craft, pole, -height * 0.52, half, height * 0.36, 10, cloth, spar)
        square_sail(craft, pole, -height * 0.93, half * 0.76, height * 0.36, 8, cloth, spar)
        for side in (-1, 1):
            foot = side * (hull.half_width_at(z) + 1)
            for shift in (4, 14, 24):
                craft.beam("shroud", (foot, -36, z + shift), (side * 5, -24 - height * 0.54, z + 2), 0.8, 0.8, cord)
            for step in range(1, 5):
                share = step / 6
                x = foot + (side * 5 - foot) * share
                y = -36 + (12 - height * 0.54) * share
                craft.beam("ratline", (x, y, z + 4 - 2 * share), (x, y, z + 24 - 22 * share), 0.6, 0.6, cord)
        streamer = craft.bone(f"pennant_{name}", pole, (0, -height, 0))
        slab(craft, (-0.3, 0.3), (0, 5), (0, 22), linen("streamer", "y", seam=0, level=2, stripes=1.7), streamer)
    craft.beam("bowsprit", (0, -38, -186), (0, -62, -238), 4, 4, spar)
    craft.beam("fore_stay", (0, -60, -234), (0, -148, -112), 0.9, 0.9, cord)
    craft.beam("fore_stay", (0, -50, -212), (0, -94, -112), 0.9, 0.9, cord)
    craft.beam("main_stay", (0, -26, -108), (0, -160, 10), 0.9, 0.9, cord)
    craft.beam("mizzen_stay", (0, -26, 16), (0, -136, 114), 0.9, 0.9, cord)
    figure = craft.bone("figurehead", "body", (0, -34, -204), (-24, 0, 0))
    slab(craft, (-2.6, 2.6), (-7, 7), (-3, 3), brass, figure)
    slab(craft, (-2, 2), (-11, -7), (-3.4, 1), brass, figure)
    lifeboat(craft, 0, -32, 30, 34, timber, canvas("cover", 2))
    steering(craft, -20, 25, 201, boards("rudder_boards", OAK, 2, "y", width=4, joint=90), 11)
    anchors(craft, hull, -24, -158)
    craft.save()


def ironclad():
    craft = Craft("ironclad", 1024)
    plan = ShipPlan(52, -240, 246, -24, 30, black, under, teak, 0.4, 3, 0, -10, painted("white_line", LINEN, 3, 90))
    hull = build_hull(craft, plan)
    rails(craft, hull, -24, -222, 238, 8)
    citadel = painted("citadel", IRON, 2, 26)
    slab(craft, (-46, 46), (-44, -24), (-86, 86), citadel)
    slab(craft, (-48, 48), (-46, -44), (-89, 89), teak)
    for side in (-1, 1):
        for index in range(5):
            z = -68 + index * 34
            slab(craft, (side * 46, side * 47), (-40, -29), (z - 7, z + 7), rubber("gun_port"))
            slab(craft, (side * 46, side * 58), (-37, -32), (z - 2.5, z + 2.5), steel)
            slab(craft, (side * 57, side * 60), (-38, -31), (z - 3.4, z + 3.4), bright)
        for z in (-60, 0, 60):
            slab(craft, (side * 47, side * 48.4), (-55, -46), (z - 27, z + 27), railing())
    naval_turret(craft, "turret", -140, -25, (24, 15, 46), 2, citadel, steel, calibre=2.6, reach=32)
    naval_turret(craft, "turret_back", 140, -25, (24, 15, 46), 2, citadel, steel, True, 2.6, 32)
    funnel(craft, 0, -18, -46, -98, 9, buff, black)
    funnel(craft, 0, 26, -46, -98, 9, buff, black)
    round_bar(craft, craft.bone("tower", "body", (0, -46, -58)), 12, -17, 0, citadel, "y")
    slab(craft, (-26, 26), (-64, -62), (-68, -44), teak)
    slab(craft, (-10, 10), (-74, -64), (-64, -50), windows("chart", cream, 2, 5, 5, 3))
    for z, top in ((-74, -118), (66, -112)):
        slab(craft, (-2, 2), (top, -46), (z - 2, z + 2), pale_timber)
        slab(craft, (-6, 6), (top + 26, top + 34), (z - 6, z + 6), citadel)
        slab(craft, (-22, 22), (top + 14, top + 16), (z - 1, z + 1), pale_timber)
        for side in (-1, 1):
            craft.beam("shroud", (side * 44, -46, z + 8), (side * 2, top + 24, z), 0.8, 0.8, cord)
    for side in (-1, 1):
        for z in (4, 48):
            lifeboat(craft, side * 36, -56, z, 30, cream, canvas("cover", 2))
    vents(craft, -46, ((20, -30), (20, 40)))
    capstan(craft, -24, -196)
    anchors(craft, hull, -18, -206)
    craft.beam("ram", (0, 14, -232), (0, 10, -258), 9, 6, under)
    flag(craft, 0, -24, 236, 30)
    ship_screw(craft, "propeller", 0, 18, 232, 9)
    steering(craft, 2, 29, 240, black)
    craft.save()


def gunboat():
    craft = Craft("gunboat", 1024)
    hull = build_hull(craft, ShipPlan(37, -124, 126, -19.2, 20, grey, under, teak, 0.5, 9, 0, 14, black))
    rails(craft, hull, -19.2, -100, 120, 8)
    naval_turret(craft, "turret", -72, -20, (13, 11, 28), 1, pale, steel, calibre=2.2, reach=28)
    bridge(craft, 21, -19.2, -36, 14, 2, cream, windows("wheelhouse", cream, 3, 6, 6, 3), 14)
    slab(craft, (-14, 14), (-32, -19.2), (14, 62), portholes("cabin", cream, (6,), 12, 1.6))
    slab(craft, (-15, 15), (-33.4, -32), (13, 64), teak)
    funnel(craft, 0, 30, -33, -74, 6.6, buff, black, 5)
    mast(craft, -4, -48, -86, pale_timber)
    gun = craft.bone("pedestal", "body", (0, -19.2, 88))
    round_bar(craft, gun, 4, -8, 0, steel, "y")
    slab(craft, (-7, 7), (-17, -5), (-2, 0), pale, gun)
    slab(craft, (-1.4, 1.4), (-12, -9), (-8, 22), bright, gun)
    lifeboat(craft, 22, -28, 40, 24, cream, canvas("cover", 2))
    lifeboat(craft, -22, -28, 40, 24, cream, canvas("cover", 2))
    vents(craft, -33.4, ((9, 50),))
    capstan(craft, -19.2, -98)
    anchors(craft, hull, -16, -100)
    flag(craft, 0, -19.2, 120)
    ship_screw(craft, "propeller", 0, 12, 118, 7)
    steering(craft, 0, 20, 122, black)
    craft.save()


def transport_steamer():
    craft = Craft("transport_steamer", 1024)
    hull = build_hull(craft, ShipPlan(52, -210, 214, -24, 26, black, under, teak, 0.45, 9, 0, 10, painted("white_line", LINEN, 3, 90)))
    rails(craft, hull, -24, -190, 206, 9)
    cabins = windows("cabins", cream, 5, 6, 6, 5)
    slab(craft, (-40, 40), (-41, -24), (-56, 66), portholes("lower_cabins", cream, (8,), 13, 2))
    slab(craft, (-45, 45), (-42.4, -41), (-62, 72), teak)
    slab(craft, (-32, 32), (-59, -42.4), (-50, 54), cabins)
    slab(craft, (-36, 36), (-60.4, -59), (-56, 60), teak)
    for side in (-1, 1):
        slab(craft, (side * 44, side * 45), (-51, -42.4), (-62, 5), railing())
        slab(craft, (side * 44, side * 45), (-51, -42.4), (5, 72), railing())
        for z in (-44, -12, 20, 52):
            slab(craft, (side * 42, side * 43.6), (-41, -24), (z, z + 1.6), pale_timber)
        for z in (-22, 24):
            lifeboat(craft, side * 38, -68, z, 32, cream, canvas("cover", 2))
    slab(craft, (-24, 24), (-73, -60.4), (-48, -20), windows("wheelhouse", boards("wheelhouse", OAK, 3, "x", width=4), 2, 7, 6, 3))
    slab(craft, (-27, 27), (-74.4, -73), (-52, -16), teak)
    funnel(craft, 0, 14, -60, -122, 11, painted("red_funnel", MADDER, 1), black, 4)
    vents(craft, -60, ((18, 0), (18, 40)))
    for z in (-126, 130):
        slab(craft, (-2.4, 2.4), (-104, -24), (z - 2.4, z + 2.4), pale_timber)
        for turn, reach in ((-1, 36), (1, 36)):
            craft.beam("boom", (0, -34, z + turn * 3), (0, -72, z + turn * reach), 2, 2, pale_timber)
            craft.beam("fall", (0, -72, z + turn * reach), (0, -102, z), 0.7, 0.7, cord)
        for shift in (-34, 14):
            slab(craft, (-17, 17), (-29, -24), (z + shift, z + shift + 21), timber)
            slab(craft, (-18, 18), (-30.4, -29), (z + shift - 1, z + shift + 22), canvas("hatch_cover", 1))
        for side in (-1, 1):
            craft.beam("shroud", (side * 40, -26, z + 9), (side * 2, -98, z), 0.8, 0.8, cord)
    slab(craft, (22, 34), (-34, -24), (-106, -94), boards("cargo", OAK, 4, "z", width=4))
    slab(craft, (-33, -21), (-34, -24), (106, 118), boards("cargo", OAK, 4, "z", width=4))
    capstan(craft, -24, -176)
    anchors(craft, hull, -18, -180)
    flag(craft, 0, -24, 206, 30)
    ship_screw(craft, "propeller", 0, 16, 202, 9)
    steering(craft, 0, 26, 208, black)
    craft.save()


def torpedo_tubes(craft, y, z):
    mount = craft.bone(craft.label("tubes"), "body", (0, y, z), (0, 24, 0))
    round_bar(craft, mount, 8, -3, 0, steel, "y")
    for index in range(4):
        x = -9 + index * 6
        tube = craft.bone(craft.label("tube"), mount, (x, -6.4, 0))
        round_bar(craft, tube, 2.8, -22, 18, pale)
        round_bar(craft, tube, 3.1, -23, -20, steel)
    slab(craft, (-7, 7), (-13, -8), (6, 14), pale, mount)


def light_gun(craft, x, y, z, backwards=False):
    side = craft.bone(craft.label("light_gun"), "body", (x, y, z), (0, 180 if backwards else 0, 0))
    round_bar(craft, side, 3, -5, 0, steel, "y")
    slab(craft, (-6, 6), (-13, -4), (-3, -1.8), pale_plain, side)
    for at in (-1.8, 1.8):
        craft.beam("light_barrel", (at, -9, -2), (at, -14, -17), 1.2, 1.2, steel, side)
    slab(craft, (-3, 3), (-11, -6), (-2, 5), dark, side)


def destroyer():
    craft = Craft("destroyer", 2048)
    hull = build_hull(craft, ShipPlan(50, -278, 280, -24, 26, grey, under, steel_deck, 0.5, 13, 0, 18, black))
    rails(craft, hull, -24, -250, 270, 8)
    naval_turret(craft, "turret", -190, -25, (17, 14, 36), 2, pale, steel, calibre=1.7, reach=32)
    slab(craft, (-22, 22), (-40, -24), (-156, -96), pale)
    naval_turret(craft, "turret_fore", -134, -41, (16, 13, 34), 2, pale, steel, calibre=1.7, reach=30)
    top = bridge(craft, 28, -24, -106, -44, 3, pale, windows("bridge", pale, 3, 6, 6, 3), 17)
    slab(craft, (-9, 9), (top - 9, top), (-88, -72), grey)
    slab(craft, (-15, 15), (top - 7, top - 4), (-83, -80), steel)
    tripod(craft, -56, -60, -146, steel)
    funnel(craft, 0, -16, -24, -82, 10, pale, black, 6)
    funnel(craft, 0, 42, -24, -78, 10, pale, black, 6)
    slab(craft, (-22, 22), (-33, -24), (-34, 66), grey)
    torpedo_tubes(craft, -24, 96)
    slab(craft, (-20, 20), (-41, -24), (124, 186), portholes("after_house", pale, (8,), 13, 1.8))
    naval_turret(craft, "turret_after", 158, -42, (16, 13, 34), 2, pale, steel, True, 1.7, 30)
    naval_turret(craft, "turret_back", 220, -25, (17, 14, 36), 2, pale, steel, True, 1.7, 32)
    mast(craft, 130, -41, -96)
    for side in (-1, 1):
        light_gun(craft, side * 34, -24, 14)
        light_gun(craft, side * 34, -24, 74, True)
        lifeboat(craft, side * 34, -36, -18, 32, pale_plain, canvas("cover", 1))
        slab(craft, (side * 14, side * 24), (-30, -24), (252, 270), steel)
        for index in range(3):
            slab(craft, (side * 15, side * 23), (-34, -30), (253 + index * 6, 257 + index * 6), dark)
    vents(craft, -33, ((16, 14),))
    capstan(craft, -24, -232)
    anchors(craft, hull, -20, -240)
    flag(craft, 0, -24, 274, 28)
    for side, mark in ((-1, "l"), (1, "r")):
        ship_screw(craft, f"propeller_{mark}", side * 14, 18, 258, 7)
    steering(craft, 4, 26, 266, grey)
    craft.save()


def cruiser():
    craft = Craft("cruiser", 2048)
    hull = build_hull(craft, ShipPlan(66, -372, 374, -24, 32, grey, under, teak, 0.5, 14, 0, 22, black))
    rails(craft, hull, -24, -340, 362, 8)
    naval_turret(craft, "turret", -266, -25, (25, 16, 54), 3, pale, steel, calibre=2, reach=42)
    round_bar(craft, craft.bone("barbette_fore", "body", (0, -24, -196)), 25, -18, 0, pale, "y")
    naval_turret(craft, "turret_fore", -196, -42, (25, 16, 54), 3, pale, steel, calibre=2, reach=42)
    top = bridge(craft, 38, -24, -150, -58, 4, pale, windows("bridge", pale, 3, 7, 6, 3), 18, 6)
    slab(craft, (-8, 8), (top - 12, top), (-116, -98), grey)
    slab(craft, (-20, 20), (top - 9, top - 5), (-110, -105), steel)
    tripod(craft, -72, -78, -160, steel)
    slab(craft, (-42, 42), (-40, -24), (-58, 128), portholes("house", pale, (7,), 14, 2))
    slab(craft, (-44, 44), (-41.4, -40), (-58, 130), teak)
    funnel(craft, 0, -20, -41, -106, 13, pale, black, 5)
    funnel(craft, 0, 54, -41, -102, 13, pale, black, 5)
    slab(craft, (-26, 26), (-60, -41), (92, 140), pale)
    slab(craft, (-14, 14), (-74, -60), (100, 128), windows("after_control", pale, 3, 6, 6, 3))
    mast(craft, 114, -74, -140)
    round_bar(craft, craft.bone("barbette_after", "body", (0, -24, 190)), 25, -18, 0, pale, "y")
    naval_turret(craft, "turret_after", 190, -42, (25, 16, 54), 3, pale, steel, True, 2, 42)
    naval_turret(craft, "turret_back", 266, -25, (25, 16, 54), 3, pale, steel, True, 2, 42)
    for side in (-1, 1):
        for z in (-36, 14, 86):
            light_gun(craft, side * 36, -41.4, z)
        for z in (-10, 48):
            lifeboat(craft, side * 34, -54, z, 36, pale_plain, canvas("cover", 1))
        slab(craft, (side * 64, side * 67), (-8, 4), (-170, -50), deep)
        slab(craft, (side * 64, side * 67), (-8, 4), (-50, 70), deep)
        slab(craft, (side * 64, side * 67), (-8, 4), (70, 180), deep)
        round = craft.bone(craft.label("raft"), "body", (side * 30, -30, 152))
        slab(craft, (-6, 6), (-5, 5), (-2, 2), canvas("raft", 2), round)
    crane = craft.bone("crane", "body", (0, -24, 340))
    round_bar(craft, crane, 3, -26, 0, steel, "y")
    craft.beam("crane_arm", (0, -25, 0), (0, -44, 28), 2.4, 2.4, bright, crane)
    capstan(craft, -24, -314)
    anchors(craft, hull, -20, -326)
    flag(craft, 0, -24, 366, 30)
    for side, mark in ((-1, "l"), (1, "r")):
        ship_screw(craft, f"propeller_{mark}", side * 20, 22, 348, 9)
    steering(craft, 4, 32, 358, grey, 12)
    craft.save()


def landing_ship():
    craft = Craft("landing_ship", 2048)
    half, front, back = 68, -240, 250
    floor = painted("well_deck", SKY, 0, 32)
    side_skin = painted("naval", NAVAL, 2, 32)
    pieces = 7
    step = (back - front) / pieces
    for index in range(pieces):
        zs = (front + index * step, front + (index + 1) * step)
        slab(craft, (-half + 4, half - 4), (-24, -22), zs, floor)
        for side in (-1, 1):
            slab(craft, (side * (half - 8), side * half), (-44, 0), zs, side_skin)
            slab(craft, (side * (half - 0.4), side * (half + 0.8)), (-46, -42), zs, steel)
            slab(craft, (side * (half - 7), side * (half - 6)), (-53, -44), zs, railing())
            slab(craft, (side * (half - 8), side * (half - 1)), (0, 16), zs, under)
        slab(craft, (-half + 8, half - 8), (14, 16), zs, under)
        slab(craft, (-half + 8, half - 8), (-22, -20), zs, dark)
    for side in (-1, 1):
        slab(craft, (side * (half - 9), side * (half + 1)), (-52, 6), (front - 6, front), pale)
        craft.beam("bow_side", (side * (half - 4), -26, front), (side * (half - 12), -26, front - 14), 40, 6, grey)
        for z in (-190, -130, -70, -10):
            slab(craft, (side * (half - 9.4), side * (half - 8)), (-40, -24), (z, z + 3), steel)
    slab(craft, (-half + 8, half - 8), (-24, 16), (front + 2, front + 5), deep)
    ramp = craft.bone("ramp", "body", (0, -23, front - 2))
    slab(craft, (-52, 52), (-34, 0), (-3, 0), painted("ramp", NAVAL, 3, 26), ramp)
    for index in range(6):
        y = -31 + index * 5.4
        slab(craft, (-48, 48), (y, y + 1.4), (0, 1.2), steel, ramp)
    slab(craft, (-52, 52), (-37, -34), (-3.4, 0.4), hazard(), ramp)
    slab(craft, (-half, half), (-44, 0), (back - 5, back), side_skin)
    slab(craft, (-half + 6, half - 6), (0, 15), (back - 6, back - 2), under)
    slab(craft, (-56, 56), (-46, -24), (150, 234), portholes("quarters", pale, (9,), 14, 2))
    slab(craft, (-62, 62), (-47.6, -46), (146, 246), steel_deck)
    top = bridge(craft, 38, -47.6, 160, 224, 2, pale, windows("bridge", pale, 3, 7, 6, 3), 17)
    mast(craft, 196, top, -128)
    for side in (-1, 1):
        funnel(craft, side * 46, 222, -47.6, -78, 6, pale, black)
        light_gun(craft, side * 50, -47.6, 164)
        light_gun(craft, side * 46, -47.6, 238, True)
        lifeboat(craft, side * 55, -58, 192, 30, pale_plain, canvas("cover", 1))
        slab(craft, (side * 26, side * 46), (-36, -24), (96, 118), boards("cargo", OAK, 4, "z", width=4))
        slab(craft, (side * 24, side * 40), (-34, -24), (124, 142), canvas("stores", 1))
    for x in (-24, 0, 24):
        for index in range(6):
            z = -210 + index * 50
            slab(craft, (x - 1, x + 1), (-24.3, -23.8), (z, z + 26), Skin("lane", lambda point: LINEN[3]))
    flag(craft, 0, -47.6, 244, 26)
    for side, mark in ((-1, "l"), (1, "r")):
        ship_screw(craft, f"propeller_{mark}", side * 34, 8, 252, 7)
    steering(craft, 0, 16, 250, grey)
    craft.save()


def missile_destroyer():
    craft = Craft("missile_destroyer", 2048)
    plain = painted("naval", NAVAL, 3, 40)
    hull = build_hull(craft, ShipPlan(52, -280, 282, -24, 26, plain, under, steel_deck, 0.78, 15, 0, 26, black))
    rails(craft, hull, -24, -240, 276, 8)
    naval_turret(craft, "turret", -196, -25, (12, 14, 30), 1, plain, steel, calibre=2, reach=38)
    cells = grille("cells", 6)
    slab(craft, (-20, 20), (-30, -24), (-160, -118), pale)
    slab(craft, (-18, 18), (-31, -30), (-158, -120), cells)
    sensor = Skin("sensor", lambda point: pick(IRON, 3 if min(point.at[0] % 4, point.at[1] % 4) < 1 else 2))
    for index, (half, front, back) in enumerate(((44, -108, -8), (38, -100, -14), (30, -92, -26))):
        y = -24 - index * 18
        slab(craft, (-half, half), (y - 18, y), (front, back), windows("bridge", plain, 5, 6, 7, 3) if index == 1 else plain)
        slab(craft, (-half + 2, half - 2), (y - 19, y - 18), (front + 2, back - 2), steel_deck)
    for side in (-1, 1):
        craft.tilted("array", "body", (side * 25, -56, -91), (0, side * -40, 0), (-8, -9, -4), (16, 18, 2), sensor)
        slab(craft, (side * 29.6, side * 30.8), (-74, -62), (-64, -48), pane())
    slab(craft, (-7, 7), (-112, -78), (-66, -50), plain)
    slab(craft, (-24, 24), (-104, -101), (-60, -56), steel)
    radar = craft.bone("rotor_radar", "body", (0, -114, -58))
    slab(craft, (-15, 15), (-7, -1), (-1, 1), grille("radar", 3), radar)
    slab(craft, (-1, 1), (-1, 2), (-1, 1), steel, radar)
    slab(craft, (-0.6, 0.6), (-134, -112), (-52, -50.8), steel)
    for z in (22, 74):
        slab(craft, (-26, 26), (-52, -24), (z, z + 34), plain)
        slab(craft, (-20, 20), (-60, -52), (z + 4, z + 28), plain)
        slab(craft, (-14, 14), (-63, -60), (z + 7, z + 25), rubber("uptake"))
        slab(craft, (-24, 24), (-46, -34), (z - 0.6, z + 0.2), grille("intake", 4))
    for side in (-1, 1):
        rack = craft.bone(craft.label("rack"), "body", (0, -34, 62), (0, 0, 0))
        for row in range(2):
            tube = craft.bone(craft.label("canister"), rack, (side * 4, 2 - row * 7, 0), (0, side * 66, 0))
            for shift in (-4, 4):
                slab(craft, (shift - 3, shift + 3), (-3, 3), (-30, -4), pale_plain, tube)
                slab(craft, (shift - 2.2, shift + 2.2), (-2.2, 2.2), (-30.5, -29.8), hazard(), tube)
        lifeboat(craft, side * 40, -38, 48, 30, cream, canvas("cover", 1))
    slab(craft, (-38, 38), (-54, -24), (114, 184), plain)
    slab(craft, (-30, 30), (-50, -25), (183.6, 185), painted("hangar_door", NAVAL, 1, 7))
    slab(craft, (-12, 12), (-55, -54), (124, 160), cells)
    dome = craft.bone("close_gun", "body", (0, -54, 172))
    round_bar(craft, dome, 5, -14, -5, cream, "y")
    slab(craft, (-5, 5), (-6, 0), (-5, 5), plain, dome)
    slab(craft, (-1.2, 1.2), (-6, -3), (-14, -4), steel, dome)
    slab(craft, (-34, 34), (-24.6, -24), (190, 268), landing_mark())
    capstan(craft, -24, -232)
    anchors(craft, hull, -20, -238)
    flag(craft, 34, -24, 274, 24)
    for side, mark in ((-1, "l"), (1, "r")):
        ship_screw(craft, f"propeller_{mark}", side * 18, 18, 262, 8)
    steering(craft, 4, 26, 268, plain)
    craft.save()


def landing_mark():
    def shade(point):
        x, z = point.at[0] - point.size[0] / 2, point.at[2] - point.size[2] / 2
        ring = 24 < (x * x + z * z) ** 0.5 < 27
        letter = (4 < abs(x) + 2 < 12 and abs(z) < 12 and abs(x) > 6) or (abs(z) < 2 and abs(x) < 8)
        return LINEN[4] if ring or letter else steel_deck(point)

    return Skin("landing_mark", shade)


def flight_deck(edge):
    base = painted("flight_deck", IRON, 1, 32)

    def shade(point):
        if point.face != "up":
            return grey(point)
        across = point.at[0] - point.size[0] / 2
        if abs(across) < 1.2 and int(point.at[2]) % 24 < 14:
            return LINEN[4]
        if edge and point.size[0] / 2 - 4 < abs(across) < point.size[0] / 2 - 2.6:
            return LINEN[3]
        return base(point)

    return Skin(f"flight_deck_{edge}", shade)


def parked(craft, x, y, z, turn, jet):
    plane = craft.bone(craft.label("parked"), "body", (x, y, z), (0, turn, 0))
    skin = painted("sky", SKY, 3) if jet else painted("deck_plane", NAVAL, 1)
    slab(craft, (-3, 3), (-11, -5), (-24, 26), skin, plane)
    slab(craft, (-1.6, 1.6), (-9.6, -6), (-34, -24), skin, plane)
    slab(craft, (-2, 2), (-14, -11), (-12, 2), pane("canopy"), plane)
    if jet:
        for index in range(4):
            reach = 24 - index * 5
            slab(craft, (-reach, reach), (-8.4, -7.2 + index * 0.05), (14 - index * 8, 22 - index * 8), skin, plane)
        twin(craft, (4, 5), (-18, -9), (17, 26), skin, plane)
    else:
        slab(craft, (-20, 20), (-7, -5.4), (-14, -3), skin, plane)
        slab(craft, (-0.6, 0.6), (-18, -10), (18, 26), skin, plane)
        slab(craft, (-9, 9), (-9.4, -8.2), (19, 25), skin, plane)
        slab(craft, (-0.8, 0.8), (-15, 0), (-35, -34), dark, plane)
    twin(craft, (5, 7), (-6, 0), (0, 4), rubber("tyre"), plane)
    slab(craft, (-1, 1), (-6, 0), (-20 if jet else 20, -17 if jet else 23), rubber("tyre"), plane)


def carrier(name, half, long, height, jet):
    craft = Craft(name, 2048)
    deck = -32
    skin = grey if not jet else pale
    front, back = -long, long
    hull = build_hull(craft, ShipPlan(half * 0.8, front + 14, back - 8, deck + 9, 34, skin, under, steel_deck, 0.7, 2, 0, 34, black))
    marking, plain = flight_deck(True), flight_deck(False)
    pieces = round((back - front) / 96)
    step = (back - front) / pieces
    for index in range(pieces):
        zs = (front + index * step, front + (index + 1) * step)
        reach = half * (0.62 if index == 0 else 0.86 if index in (1, pieces - 1) else 1)
        slab(craft, (-reach, reach), (deck, deck + 3), zs, marking if 1 < index < pieces - 1 else plain)
        for side in (-1, 1):
            inner = hull.half_width_at(sum(zs) / 2)
            if reach - inner > 3:
                for share in (0.2, 0.7):
                    z = zs[0] + step * share
                    craft.beam("deck_knee", (side * (inner - 2), deck + 22, z), (side * (reach - 2), deck + 4, z), 3, 3, steel)
                slab(craft, (side * (reach - 1), side * (reach + 7)), (deck + 5, deck + 6.4), (zs[0] + 10, zs[1] - 10), steel_deck)
                slab(craft, (side * (reach + 6), side * (reach + 7)), (deck - 1, deck + 5), (zs[0] + 10, zs[1] - 10), railing("catwalk", 8))
    for z in (-long * 0.42, long * 0.34):
        slab(craft, (-22, 22), (deck - 0.3, deck + 0.4), (z - 24, z + 24), painted("lift", IRON, 2, 12))
    for index in range(4):
        z = long * 0.56 + index * 16
        slab(craft, (-half * 0.72, half * 0.72), (deck - 0.7, deck - 0.1), (z, z + 0.8), bright)
    island = 15 - half
    levels = ((14, -84, 60), (13, -76, 40), (11, -66, 16), (9, -58, -8)) if not jet else ((14, 40, 150), (13, 48, 136), (12, 56, 116), (9, 62, 96))
    y = deck
    for index, (wide, near, far) in enumerate(levels):
        tall = 17 if index < 3 else 12
        painting = windows("island", skin, 4, 6, 6, 3) if index in (1, 2) else skin
        slab(craft, (island - wide, island + wide), (y - tall, y), (near, far), painting)
        slab(craft, (island - wide - 1, island + wide + 1), (y - tall - 1, y - tall), (near - 1, far + 1), steel_deck)
        y -= tall + 1
    middle = (levels[-1][1] + levels[-1][2]) / 2
    radar = craft.bone("rotor_radar", "body", (island, y - 22, middle))
    slab(craft, (island - 1.4, island + 1.4), (y - 22, y), (middle - 1.4, middle + 1.4), steel)
    slab(craft, (-14, 14), (-9, -1), (-1, 1), grille("radar", 3), radar)
    slab(craft, (island - 12, island + 12), (y - 12, y - 10.6), (middle - 0.8, middle + 0.8), steel)
    slab(craft, (island - 0.6, island + 0.6), (y - 52, y - 22), (middle + 4, middle + 5.2), steel)
    if jet:
        for side in (-1, 1):
            slab(craft, (side * 18 - 0.8, side * 18 + 0.8), (deck - 0.4, deck + 0.4), (front + 20, front + 200), bright)
            craft.beam("blast_fence", (side * 18 - 14, deck, front + 214), (side * 18 + 14, deck, front + 214), 14, 1.4, pale, down=(0, 1, 0.6))
        spots = [(half - 26, long * 0.5, 40), (half - 26, long * 0.66, 40), (half - 26, long * 0.82, 40), (-half + 28, -long * 0.18, -36), (-half + 28, 0, -36), (half - 30, -long * 0.2, 30), (0, long * 0.12, 0)]
    else:
        funnel(craft, island, 26, deck - 34, deck - 78, 9, skin, black, 5)
        spots = [(-28, long * 0.5, 0), (24, long * 0.58, 0), (-28, long * 0.72, 0), (24, long * 0.8, 0), (-30, long * 0.16, 20), (0, -long * 0.6, 0)]
    for x, z, turn in spots:
        parked(craft, -x, deck, z, -turn, jet)
    for side in (-1, 1):
        for z in (-long * 0.55, long * 0.1, long * 0.7):
            light_gun(craft, side * (half + 4), deck + 5, z)
        lifeboat(craft, side * (half * 0.8 + 6), deck + 16, -long * 0.3, 34, cream, canvas("cover", 1))
    anchors(craft, hull, -14, front + 70)
    flag(craft, -half * 0.6, deck, back - 8, 26)
    for side, mark in ((-1, "l"), (1, "r")):
        ship_screw(craft, f"propeller_{mark}", side * 28, 22, back - 30, 11)
    steering(craft, 4, 34, back - 18, skin, 12)
    craft.save()


def aircraft_carrier():
    carrier("aircraft_carrier", 96, 508, 11, False)


def jet_carrier():
    carrier("jet_carrier", 112, 572, 12, True)


def submarine_hull(craft, skin, belly, half, top, bottom, front, back):
    middle = (top + bottom) / 2
    stations = [
        (front, half * 0.24, middle - 5, middle + 5),
        (front + 26, half * 0.72, top + 5, bottom - 7),
        (front + 62, half, top, bottom),
        (back - 96, half, top, bottom),
        (back - 40, half * 0.6, top + 6, bottom - 10),
        (back, half * 0.16, middle - 5, middle + 3),
    ]
    dense = []
    for station in smooth(stations, 13):
        if dense and dense[-1][1:] == station[1:] and station[0] - dense[-1][0] > 100:
            start = dense[-1]
            pieces = round((station[0] - start[0]) / 70)
            dense += [(start[0] + (station[0] - start[0]) * i / pieces, *station[1:]) for i in range(1, pieces)]
        dense.append(station)
    tube_body(craft, dense, skin, belly=belly)


def submarine():
    craft = Craft("submarine", 1024)
    submarine_hull(craft, grey, under, 36, -15, 32, -200, 204)
    for index in range(5):
        zs = (-164 + index * 62, -102 + index * 62)
        slab(craft, (-15, 15), (-24, -14), zs, deep)
        slab(craft, (-14, 14), (-24.6, -24), zs, teak)
    for side in (-1, 1):
        for index in range(5):
            z = -160 + index * 62
            slab(craft, (side * 14, side * 14.6), (-32, -24.4), (z, z + 58), railing("deck_rail", 14))
            slab(craft, (side * 15, side * 15.5), (-20, -18), (z + 6, z + 50), rubber("flood"))
        wing_x = (side * 30, side * 54)
        slab(craft, wing_x, (4, 6.4), (-168, -146), grey)
        slab(craft, (side * 8, side * 40), (6, 8.4), (178, 196), grey)
    slab(craft, (-12, 12), (-52, -24), (-38, 38), grey)
    slab(craft, (-8, 8), (-51, -24), (-48, -38), grey)
    slab(craft, (-8, 8), (-51, -24), (38, 50), grey)
    slab(craft, (-14, 14), (-54, -51), (-41, 41), pale)
    slab(craft, (-9, 9), (-48, -44), (-48.6, -47.4), pane())
    slab(craft, (-10, 10), (-54.4, -53.8), (-36, 36), teak)
    for side in (-1, 1):
        slab(craft, (side * 13, side * 14), (-63, -54), (-41, 41), railing("tower_rail", 9))
    for z, height in ((-8, 34), (4, 26)):
        round_bar(craft, craft.bone(craft.label("periscope"), "body", (0, -54, z)), 1.8, -height, 0, steel, "y")
        slab(craft, (-1.4, 1.4), (-54 - height - 3, -54 - height), (z - 2.6, z + 1.4), dark)
    gun = craft.bone("deck_gun", "body", (0, -24.6, -84))
    round_bar(craft, gun, 5, -7, 0, steel, "y")
    slab(craft, (-3.4, 3.4), (-14, -7), (-6, 9), pale, gun)
    slab(craft, (-1.4, 1.4), (-12, -9), (-34, -6), steel, gun)
    light_gun(craft, 0, -24.6, 74, True)
    craft.beam("jump_wire", (0, -62, -40), (0, -25, -166), 0.6, 0.6, cord)
    craft.beam("jump_wire", (0, -62, 40), (0, -20, 176), 0.6, 0.6, cord)
    for side in (-1, 1):
        for y in (4, 13):
            slab(craft, (side * 7 - 3, side * 7 + 3), (y - 3, y + 3), (-199, -186), rubber("tube_door"))
    for side, mark in ((-1, "l"), (1, "r")):
        ship_screw(craft, f"propeller_{mark}", side * 15, 14, 196, 8)
    steering(craft, -2, 26, 200, grey, 10)
    flag(craft, 0, -54, 38, 18)
    craft.save()


def modern_submarine():
    craft = Craft("modern_submarine", 1024)
    hide = painted("hide", IRON, 1, 24)
    submarine_hull(craft, hide, painted("hide_under", IRON, 0, 24), 40, -23.6, 36, -200, 196)
    for index in range(4):
        zs = (-130 + index * 60, -70 + index * 60)
        slab(craft, (-13, 13), (-24.6, -22), zs, painted("walk", IRON, 2, 20))
    for row in range(5):
        for side in (-1, 1):
            z = 14 + row * 18
            slab(craft, (side * 2, side * 11), (-25.2, -24.4), (z, z + 12), painted("silo", IRON, 3, 6))
    slab(craft, (-7.4, 7.4), (-62, -23), (-66, -16), hide)
    slab(craft, (-5, 5), (-61.6, -23), (-74, -66), hide)
    slab(craft, (-4.6, 4.6), (-61, -23), (-16, -4), hide)
    slab(craft, (-6, 6), (-63, -62), (-62, -22), painted("walk", IRON, 2, 20))
    slab(craft, (-5.4, 5.4), (-58, -54), (-74.6, -73.6), pane())
    for side in (-1, 1):
        slab(craft, (side * 7, side * 34), (-46, -43.6), (-60, -44), hide)
    for z, height in ((-54, 18), (-44, 26), (-34, 13)):
        slab(craft, (-1.4, 1.4), (-63 - height, -62), (z - 1.4, z + 1.4), steel)
        slab(craft, (-2, 2), (-66 - height, -63 - height), (z - 2.4, z + 1.6), dark)
    slab(craft, (-34, 34), (4.6, 7), (160, 180), hide)
    slab(craft, (-1.2, 1.2), (-26, 34), (160, 178), hide)
    rudder = craft.bone("rudder", "body", (0, -26, 178))
    slab(craft, (-1, 1), (0, 22), (0, 9), hide, rudder)
    slab(craft, (-1, 1), (38, 60), (0, 9), hide, rudder)
    spin = craft.bone("propeller", "body", (0, 6, 196))
    round_bar(craft, spin, 4, -2, 6, brass)
    for index in range(7):
        craft.tilted("propeller_blade", spin, (0, 0, 0), (0, 0, index * 360 / 7), (-2.4, -17, 0), (4.8, 15, 1.4), brass)
    twin(craft, (39.6, 41), (-2, 8), (-110, -30), painted("sonar", IRON, 2, 9))
    slab(craft, (-3, 3), (-26, -23.6), (120, 132), hazard())
    craft.save()


for make in (
    sailing_warship, ironclad, gunboat, transport_steamer, destroyer, cruiser, landing_ship, missile_destroyer,
    aircraft_carrier, jet_carrier, submarine, modern_submarine,
):
    make()
