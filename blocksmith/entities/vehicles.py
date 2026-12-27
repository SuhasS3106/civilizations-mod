import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft, round_bar, spoked_wheel
from materials import FIELD, NAVAL, OAK, OLIVE, TARRED, beam, boards, disc, grille, iron, rope, tyred
from steel import (
    Tracks,
    bore,
    bronze,
    canvas,
    glazing,
    gun_tube,
    hazard,
    lay_tracks,
    openings,
    painted,
    pane,
    railing,
    rubber,
    slab,
    twin,
    tyre_wheel,
)

steel = iron("steel", 2)
bright = iron("bright", 3)
studded = iron("studded", 2, studs=4)
olive = painted("olive", OLIVE)
pale_olive = painted("olive", OLIVE, 3)
dark_olive = painted("olive", OLIVE, 1)
field = painted("field", FIELD)
pale_field = painted("field", FIELD, 3)
dark_field = painted("field", FIELD, 1)
brass = bronze()
cord = rope()
crate = boards("crate", OAK, 3, "z", width=4, butt=3)
tailboard = boards("tailboard", OAK, 3, "x", width=4)
tarp = canvas("tarp", 1)
vent = grille("vent", 3)


def lamps(craft, x, y, z, radius=2):
    for side in (-1, 1):
        lamp = craft.bone(craft.label("lamp"), "body", (side * x, y, z))
        round_bar(craft, lamp, radius, -1.6, 1.6, steel)
        slab(craft, (-radius * 0.7, radius * 0.7), (-radius * 0.7, radius * 0.7), (-2, -1.5), bronze("lamp", 3), lamp)


def hatch(craft, bone, x, y, z, radius, skin):
    for turn in range(4):
        craft.tilted("hatch_ring", bone, (x, y, z), (0, turn * 45, 0), (-radius * 0.42, -1.2, -radius), (radius * 0.84, 1.2, 2), steel)
        craft.tilted("hatch_ring", bone, (x, y, z), (0, turn * 45, 0), (-radius * 0.42, -1.2, radius - 2), (radius * 0.84, 1.2, 2), steel)
    craft.tilted("hatch_lid", bone, (x, y - 1, z + radius), (62, 0, 0), (-radius * 0.8, -1, 0), (radius * 1.6, 1, radius * 1.5), skin)


def machine_gun(craft, bone, at, length=14, name="mount"):
    mount = craft.bone(craft.label(name), bone, at)
    slab(craft, (-0.7, 0.7), (0, 4), (-0.7, 0.7), steel, mount)
    slab(craft, (-1.2, 1.2), (-2.4, 0), (-4, 5), steel, mount)
    slab(craft, (-0.6, 0.6), (-1.8, -0.6), (-length, -4), bright, mount)
    slab(craft, (1.2, 4), (-2, 1.4), (-2, 2), painted("ammunition", OLIVE, 2), mount)


def cannon_barrel(craft, turret, at, steps, brake, skin=steel, pitch=0):
    gun = craft.bone("barrel", turret, at, (pitch, 0, 0))
    gun_tube(craft, gun, steps, skin)
    end = max(step[2] for step in steps)
    if brake:
        round_bar(craft, gun, brake, -end - 4, -end, steel)
        bore(craft, gun, steps[-1][0] * 0.55, end + 4)
    else:
        bore(craft, gun, steps[-1][0] * 0.55, end)
    return gun


def tank():
    craft = Craft("tank", 512)
    lay_tracks(craft, Tracks(17, 25.4, -39, 39, -15, 5, 6, olive))
    slab(craft, (-17, 17), (-13, -5), (-33, 34), dark_olive)
    slab(craft, (-24, 24), (-22, -15.4), (-22, 36), olive)
    craft.beam("glacis", (0, -21.6, -22), (0, -12.6, -36), 2.4, 40, olive, down=(0, 0, 1))
    craft.beam("nose", (0, -13, -36), (0, -6, -31), 2.4, 34, olive, down=(0, 0, 1))
    twin(craft, (16.6, 25.6), (-17, -15.6), (-40, 40), pale_olive)
    twin(craft, (17, 25.2), (-20, -16.8), (24, 37), pale_olive)
    slab(craft, (-15, 15), (-23, -21.8), (18, 34), vent)
    slab(craft, (-16, 16), (-20, -8), (35, 37), vent)
    twin(craft, (9, 13), (-19, -15), (36, 41), rubber("exhaust"))
    twin(craft, (20, 24.6), (-19, -17), (-20, 14), crate)
    craft.beam("spare_link", (-12, -17.6, -31), (12, -17.6, -31), 3, 5, iron("spare_links", 1, studs=5), down=(0, 0, 1))
    lamps(craft, 20, -19, -31)
    slab(craft, (-8, -2), (-26, -22), (-19, -13), pale_olive)
    slab(craft, (-7, -3), (-25, -23.4), (-19.6, -18.8), pane())
    slab(craft, (6, 9), (-20.4, -17), (-28, -22), steel)
    craft.beam("hull_gun", (7.4, -18.6, -27), (7.4, -18.2, -34), 1.6, 1.6, bright)
    turret = craft.bone("turret", "body", (0, -22, 0))
    round_bar(craft, turret, 15, -1.6, 0.4, steel, "y")
    slab(craft, (-15, 15), (-13, -1.4), (-9, 14), olive, turret)
    slab(craft, (-12, 12), (-12.4, -2), (-14, -8.8), olive, turret)
    slab(craft, (-11, 11), (-11.4, -3), (13.8, 21), pale_olive, turret)
    twin(craft, (14.8, 17), (-11, -4), (2, 12), crate, turret)
    slab(craft, (-8, 8), (-11, -3), (-17, -13.8), dark_olive, turret)
    hatch(craft, turret, 0, -13, 2, 7, olive)
    slab(craft, (8.6, 12.6), (-14, -13), (-6, 0), steel, turret)
    gun = cannon_barrel(craft, turret, (0, -7, -14), ((2.7, 0, 10), (2, 10, 26)), 2.8)
    slab(craft, (-5, 5), (-3.6, 3.6), (-4.6, -1.4), olive, gun)
    machine_gun(craft, turret, (-9, -17, 6))
    slab(craft, (13, 13.6), (-34, -13), (12, 12.6), steel, turret)
    craft.save()


def battle_tank():
    craft = Craft("battle_tank", 512)
    lay_tracks(craft, Tracks(18, 27.4, -46, 46, -15, 4.8, 7, field))
    slab(craft, (-18, 18), (-13, -5), (-40, 42), dark_field)
    slab(craft, (-27.4, 27.4), (-21, -15.4), (-30, 45), field)
    craft.beam("glacis", (0, -20.6, -29.6), (0, -13.4, -47), 2.4, 54, pale_field, down=(0, 0, 1))
    craft.beam("nose", (0, -13.6, -47), (0, -5.4, -40), 2.4, 36, field, down=(0, 0, 1))
    for index in range(6):
        z = -40 + index * 13.4
        twin(craft, (27.5, 28.8), (-16.6, -7 - 0.1 * (index % 2)), (z + 0.3, z + 13.1), pale_field if index % 2 else field)
    slab(craft, (-20, 20), (-22, -20.8), (24, 43), vent)
    twin(craft, (4, 20), (-18, -9), (44, 46.6), vent)
    slab(craft, (-24, 24), (-20, -18.6), (45, 47), hazard())
    lamps(craft, 22, -19, -39)
    twin(craft, (9, 13), (-22, -20.6), (-29, -24), steel)
    turret = craft.bone("turret", "body", (0, -21, 0))
    round_bar(craft, turret, 17, -1.4, 0.4, steel, "y")
    slab(craft, (-17, 17), (-13, -1.2), (-10, 18), field, turret)
    slab(craft, (-20, 20), (-11.6, -2), (-6, 17), field, turret)
    for side in (-1, 1):
        craft.beam("cheek", (side * 4, -7, -23), (side * 19, -7, -7), 9.6, 5, pale_field, turret)
        slab(craft, (side * 3, side * 15), (-12, -2.2), (-15, -8), field, turret)
        slab(craft, (side * 19.8, side * 22), (-9, -5), (4, 14), steel, turret)
        for index in range(3):
            craft.beam("smoke", (side * 20.6, -7, -1 + index * 2.6), (side * 25, -9.6, -2.6 + index * 2.6), 2, 2, steel, turret)
    slab(craft, (-18, 18), (-10.6, -3), (18, 26), railing("basket", 6), turret)
    slab(craft, (-15, 15), (-8, -3), (18.4, 25), tarp, turret)
    hatch(craft, turret, 0, -13, 2, 7.4, field)
    slab(craft, (-12.6, -7.4), (-17, -13), (-9, -3), pale_field, turret)
    slab(craft, (-12, -8), (-16.4, -13.8), (-9.6, -8.8), pane(), turret)
    gun = cannon_barrel(craft, turret, (0, -7, -14), ((3.2, 0, 12), (2.3, 12, 40)), 0)
    round_bar(craft, gun, 3.4, -26, -20, pale_field)
    slab(craft, (-5.4, 5.4), (-4, 4), (-7, -1), dark_field, gun)
    machine_gun(craft, turret, (10, -17, 4))
    for x in (-15, 15):
        slab(craft, (x - 0.3, x + 0.3), (-32, -13), (16, 16.6), steel, turret)
    craft.save()


def self_propelled_gun():
    craft = Craft("self_propelled_gun", 512)
    lay_tracks(craft, Tracks(15.4, 23.6, -38, 38, -15, 5, 6, olive))
    slab(craft, (-15.4, 15.4), (-14, -5), (-33, 36), dark_olive)
    slab(craft, (-23.4, 23.4), (-18, -15.4), (-30, 38), olive)
    craft.beam("glacis", (0, -17.6, -24), (0, -9, -36), 2.4, 31, olive, down=(0, 0, 1))
    slab(craft, (-21, 21), (-22, -17.8), (-24, -9), olive)
    slab(craft, (-10, 10), (-23, -21.8), (-22, -12), vent)
    lamps(craft, 18, -20, -28)
    for side in (-1, 1):
        craft.beam("shield", (side * 13.4, -29.4, -11), (side * 13.4, -29.4, -8), 24, 16, pale_olive)
        slab(craft, (side * 21, side * 23), (-37, -17.8), (-8.2, 22), olive)
        slab(craft, (side * 21, side * 23), (-29, -17.8), (22, 37), olive)
        slab(craft, (side * 23, side * 24.6), (-30, -20), (-3, 12), crate)
        slab(craft, (side * 15, side * 20.8), (-23, -18), (16, 34), crate)
        for z in (-4, 10):
            slab(craft, (side * 20.8, side * 23.4), (-38, -36.4), (z, z + 8), steel)
    slab(craft, (-5.6, 5.6), (-23, -17.8), (-11, -8), olive)
    slab(craft, (-5.6, 5.6), (-41, -33), (-11, -8), pale_olive)
    slab(craft, (-21, 21), (-23, -17.8), (36, 38), olive)
    slab(craft, (-18, 18), (-7, -5), (36, 42), studded)
    gun = cannon_barrel(craft, "body", (0, -28, -4), ((4, -4, 14), (3, 14, 32)), 3.8, pitch=-6)
    slab(craft, (-4.6, 4.6), (3, 6.4), (-20, 10), olive, gun)
    slab(craft, (-5.4, 5.4), (-5, 5), (4, 13), steel, gun)
    slab(craft, (5.4, 8), (-1, 1), (8, 9.6), brass, gun)
    for index in range(4):
        slab(craft, (-14 + index * 3.6, -11.4 + index * 3.6), (-26, -18), (28, 30.6), brass)
    machine_gun(craft, "body", (-17, -42, -4), 13)
    slab(craft, (-3, 3), (-18.6, -17.8), (4, 34), boards("fighting_floor", OAK, 2, "z", width=4))
    craft.save()


def infantry_carrier():
    craft = Craft("infantry_carrier", 512)
    lay_tracks(craft, Tracks(14.4, 23.4, -42, 42, -15, 4.8, 6, field))
    slab(craft, (-14.4, 14.4), (-14, -5), (-38, 41), dark_field)
    slab(craft, (-23.6, 23.6), (-27, -15.4), (-20, 42), field)
    craft.beam("glacis", (0, -26.4, -20), (0, -15, -42), 2.4, 47, pale_field, down=(0, 0, 1))
    craft.beam("nose", (0, -15, -42), (0, -6, -36), 2.4, 29, field, down=(0, 0, 1))
    slab(craft, (-21.6, 21.6), (-31, -27), (-14, 42), pale_field)
    slab(craft, (-23.4, 23.4), (-23, -15.4), (-26, -20), field)
    slab(craft, (-23.2, 23.2), (-19, -15.4), (-33, -26), field)
    for index in range(4):
        z = 0 + index * 10
        twin(craft, (23.6, 24.6), (-24, -20.6), (z, z + 4), pane("port"))
        twin(craft, (23.6, 25), (-20.4, -19), (z - 1, z + 5), steel)
    slab(craft, (-14, 14), (-29, -8), (42, 44), pale_field)
    slab(craft, (-6, 6), (-26, -11), (43.8, 45), field)
    slab(craft, (3, 5), (-19, -17), (45, 46), steel)
    twin(craft, (17, 21), (-28, -20), (42, 45), crate)
    lamps(craft, 18, -20, -36)
    twin(craft, (5, 13), (-28, -26), (-19, -12), field)
    twin(craft, (6, 12), (-27.6, -26), (-19.8, -18.8), pane())
    slab(craft, (-10, 10), (-18.6, -15), (-37.6, -36), studded)
    turret = craft.bone("turret", "body", (0, -31, 0))
    round_bar(craft, turret, 10.6, -1.4, 0.4, steel, "y")
    slab(craft, (-10, 10), (-9, -1.2), (-8, 10), field, turret)
    slab(craft, (-7, 7), (-8, -2), (-12, -7.8), pale_field, turret)
    hatch(craft, turret, 0, -9, 2, 6, field)
    slab(craft, (10, 14), (-9, -4), (-6, 8), dark_field, turret)
    slab(craft, (10.8, 13.2), (-8, -5), (-6.8, -5.8), rubber("tube_end"), turret)
    cannon_barrel(craft, turret, (0, -5, -12), ((1.6, 0, 9), (1.1, 9, 26)), 1.7)
    slab(craft, (-9.6, -9), (-24, -9), (8, 8.6), steel, turret)
    craft.save()


def mobile_anti_air():
    craft = Craft("mobile_anti_air", 512)
    lay_tracks(craft, Tracks(15.4, 23.6, -38, 38, -15, 4.8, 6, field))
    slab(craft, (-15.4, 15.4), (-14, -5), (-34, 37), dark_field)
    slab(craft, (-23.4, 23.4), (-22, -15.4), (-24, 38), field)
    craft.beam("glacis", (0, -21.6, -24), (0, -12, -38), 2.4, 46, pale_field, down=(0, 0, 1))
    slab(craft, (-14, 14), (-23, -21.8), (22, 36), vent)
    lamps(craft, 18, -19, -33)
    turret = craft.bone("turret", "body", (0, -22, 0))
    round_bar(craft, turret, 15, -1.4, 0.4, steel, "y")
    slab(craft, (-11, 11), (-16, -1.2), (-12, 16), field, turret)
    slab(craft, (-9, 9), (-14, -3), (-16, -11.8), pale_field, turret)
    slab(craft, (-6, 6), (-13, -8), (-16.8, -15.8), pane(), turret)
    hatch(craft, turret, 0, -16, 2, 6.4, field)
    mast = craft.bone("rotor_radar", turret, (0, -17, 14))
    slab(craft, (-1, 1), (-9, 1), (-1, 1), steel, mast)
    slab(craft, (-10, 10), (-16, -8), (-1, 0.6), vent, mast)
    slab(craft, (-11, 11), (-16.8, -15.8), (-1.4, 1), pale_field, mast)
    front = craft.bone("dish", turret, (0, -7, -17))
    round_bar(craft, front, 4.4, -1.4, 0, pale_field)
    gun = craft.bone("barrel", turret, (0, -9, 0), (-22, 0, 0))
    for side in (-1, 1):
        slab(craft, (side * 11, side * 16), (-3, 5), (-9, 10), dark_field, gun)
        for y in (-1, 2.6):
            slab(craft, (side * 12.6, side * 14.6), (y - 1, y + 1), (-30, -9), steel, gun)
            slab(craft, (side * 12.2, side * 15), (y - 1.4, y + 1.4), (-32, -29), bright, gun)
        for y in (-8, -13):
            tube = craft.bone(craft.label("tube"), gun, (side * 14, y, 0))
            round_bar(craft, tube, 2.6, -20, 12, pale_field)
            slab(craft, (-1.6, 1.6), (-1.6, 1.6), (-20.4, -19.6), hazard(), tube)
    craft.save()


def rocket_artillery():
    craft = Craft("rocket_artillery", 512)
    slab(craft, (-9, 9), (-13, -9), (-44, 46), dark_field)
    for side, mark in ((-1, "l"), (1, "r")):
        for index, z in enumerate((-33, 14, 31)):
            tyre_wheel(craft, f"wheel_{mark}{index}", side * 18.6, 7.6, z, 7, field, 12)
        slab(craft, (side * 14, side * 23.6), (-17.4, -15.8), (-43, -23), pale_field)
        slab(craft, (side * 14, side * 23.6), (-18, -16.4), (4, 41), pale_field)
        slab(craft, (side * 12, side * 19), (-13, -6), (-14, 1), crate)
        slab(craft, (side * 20, side * 23), (-32, -28), (-46, -44.6), steel)
    slab(craft, (-21, 21), (-25, -13), (-47, -22), field)
    slab(craft, (-20, 20), (-41, -25), (-45, -23), pale_field)
    slab(craft, (-18, 18), (-38, -27), (-46, -44.8), pane("windscreen"))
    twin(craft, (20, 20.8), (-38, -27), (-42, -30), pane())
    slab(craft, (-14, 14), (-22, -15), (-48, -46.8), vent)
    slab(craft, (-21, 21), (-13, -9), (-48.4, -46), steel)
    lamps(craft, 17, -18, -47)
    slab(craft, (-18, 18), (-18, -13), (-16, 44), field)
    turret = craft.bone("turret", "body", (0, -18, 18))
    round_bar(craft, turret, 13, -2, 0, steel, "y")
    twin(craft, (10, 14), (-14, -2), (0, 13), dark_field, turret)
    pod = craft.bone("barrel", turret, (0, -13, 10), (-16, 0, 0))
    slab(craft, (-15, 15), (0, 2.4), (-42, 14), dark_field, pod)
    tube_end = disc_end()
    for row in range(3):
        for column in range(5):
            x, y = -12 + column * 6, -3 - row * 5.8
            slab(craft, (x - 2.7, x + 2.7), (y - 2.6, y + 2.6), (-44, 15), field, pod)
            slab(craft, (x - 2, x + 2), (y - 2, y + 2), (-44.5, -43.8), tube_end, pod)
    for z in (-34, -12, 10):
        slab(craft, (-15.6, 15.6), (-17.8, 0.4), (z, z + 2), steel, pod)
    craft.save()


def disc_end():
    return hazard("rocket_tip")


def armoured_car():
    craft = Craft("armoured_car", 512)
    slab(craft, (-10, 10), (-11, -7), (-34, 35), dark_olive)
    for side, mark in ((-1, "l"), (1, "r")):
        for index, z in enumerate((-22, 22)):
            tyre_wheel(craft, f"wheel_{mark}{index}", side * 15.6, 7.4, z, 6, olive, 12)
            slab(craft, (side * 12, side * 19), (-17, -15.6), (z - 9.6, z + 9.6), pale_olive)
        slab(craft, (side * 13, side * 17), (-13, -8), (-10, 10), crate)
    slab(craft, (-13, 13), (-24, -10), (-14, 30), olive)
    slab(craft, (-10, 10), (-20, -10), (-35, -14), olive)
    slab(craft, (-8, 8), (-19, -11), (-36.4, -35), vent)
    twin(craft, (10, 10.8), (-18, -13), (-32, -18), vent)
    craft.beam("screen", (0, -28, -9), (0, -20, -16), 2, 24, pale_olive, down=(0, 0, 1))
    slab(craft, (-9, -2), (-25.6, -23), (-14, -12), pane())
    slab(craft, (2, 9), (-25.6, -23), (-14, -12), pane())
    slab(craft, (-12, 12), (-28, -24), (-9, 26), olive)
    twin(craft, (13, 13.8), (-22, -12), (-4, 6), pale_olive)
    twin(craft, (13.8, 14.6), (-18, -16.6), (3, 5), steel)
    lamps(craft, 13, -17, -35)
    spare = craft.bone("spare", "body", (0, -17, 33))
    round_bar(craft, spare, 6.6, -2.4, 2.4, rubber())
    round_bar(craft, spare, 2.4, -2.8, 2.8, olive)
    turret = craft.bone("turret", "body", (0, -28, 0))
    round_bar(craft, turret, 10, -8, 0.4, pale_olive, "y")
    hatch(craft, turret, 0, -8, 1, 6, olive)
    cannon_barrel(craft, turret, (0, -4, -9), ((1.6, 0, 7), (1, 7, 17)), 1.5)
    craft.beam("coaxial", (4, -4, -9), (4, -4, -17), 1.2, 1.2, bright, turret)
    craft.save()


def half_track():
    craft = Craft("half_track", 512)
    lay_tracks(craft, Tracks(13, 20, -4, 42, -14, 4.6, 4, olive), "wheel_t")
    slab(craft, (-10, 10), (-12, -7), (-42, 40), dark_olive)
    for side, mark in ((-1, "l"), (1, "r")):
        tyre_wheel(craft, f"wheel_{mark}", side * 15.6, 7, -30, 6, olive, 12)
        slab(craft, (side * 11, side * 19), (-16.4, -15), (-39, -20), pale_olive)
        craft.beam("fender", (side * 15, -15.6, -20), (side * 15, -9, -12), 1.6, 8, pale_olive)
        slab(craft, (side * 18.4, side * 20.2), (-31, -14.4), (-6, 43), olive)
        slab(craft, (side * 20.2, side * 21), (-24, -18), (12, 28), crate)
        slab(craft, (side * 10, side * 18.4), (-20, -14.4), (8, 41), beam("bench", OAK, 3, "z"))
        slab(craft, (side * 17, side * 19), (-30, -15), (-14, -6), olive)
    slab(craft, (-10.6, 10.6), (-24, -11), (-42, -15), olive)
    slab(craft, (-8.4, 8.4), (-22, -12), (-43.4, -41.8), vent)
    slab(craft, (-7, 7), (-13, -9), (-45.4, -43), steel)
    roller = craft.bone("roller", "body", (0, -9, -45))
    round_bar(craft, roller, 2.4, -14, 14, steel, "x")
    slab(craft, (-19, 19), (-24, -13), (-15, -12), olive)
    slab(craft, (-19, 19), (-34, -24), (-15, -13.6), glazing("windscreen", OLIVE, 12))
    slab(craft, (-18.4, 18.4), (-15.4, -13.6), (-14, 42), boards("floor", OAK, 2, "z", width=5))
    slab(craft, (-18.4, 18.4), (-31, -14), (41.6, 43.4), olive)
    slab(craft, (-8, 8), (-30, -15), (43.2, 44.4), pale_olive)
    lamps(craft, 14, -20, -39)
    twin(craft, (5, 14), (-21, -15), (-8, -1), beam("seat", TARRED, 4))
    twin(craft, (5, 14), (-30, -21), (-2, 0), beam("seat", TARRED, 4))
    ring = craft.bone("turret", "body", (0, -33, 14))
    round_bar(craft, ring, 1.6, 0, 19, steel, "y")
    gun = craft.bone("barrel", ring, (0, -2, 0))
    slab(craft, (-1.6, 1.6), (-2, 2), (-7, 8), steel, gun)
    slab(craft, (-0.8, 0.8), (-1, 1), (-22, -7), bright, gun)
    slab(craft, (1.6, 5), (-2, 3), (-3, 3), olive, gun)
    twin(craft, (2, 9), (-7, 4), (-9, -8), pale_olive, gun)
    craft.save()


def truck():
    craft = Craft("truck", 512)
    slab(craft, (-8, 8), (-13, -9), (-37, 38), dark_olive)
    for side, mark in ((-1, "l"), (1, "r")):
        for index, z in enumerate((-26, 24)):
            spoked_wheel(
                craft, f"wheel_{mark}{index}", (side * 15.6, -8, z), 8, 4, 8, 12,
                (iron("hub", 2), beam("olive_spoke", OLIVE, 3), tyred("tyre", TARRED, 1)),
            )
        slab(craft, (side * 11.6, side * 19), (-18.4, -17), (-35, -17), pale_olive)
        craft.beam("fender", (side * 15.3, -17.6, -17), (side * 15.3, -9, -8), 1.4, 7.4, pale_olive)
        slab(craft, (side * 11, side * 19), (-10, -8.6), (-9, 7), boards("step", OAK, 3, "z", width=4))
        slab(craft, (side * 17, side * 18.6), (-28, -18), (11, 40), crate)
        for z in (12, 24, 36):
            slab(craft, (side * 18.4, side * 19.8), (-29, -16), (z, z + 2), studded)
        slab(craft, (side * 13.6, side * 15.4), (-26, -14), (-9, 6), olive)
        slab(craft, (side * 15.4, side * 18), (-16.6, -11.4), (12, 21), crate)
    slab(craft, (-9.6, 9.6), (-26, -12), (-36, -13), olive)
    slab(craft, (-8, 8), (-27.4, -26), (-35, -13), olive)
    slab(craft, (-8.4, 8.4), (-27, -13), (-37.6, -36), vent)
    slab(craft, (-9.4, 9.4), (-28.4, -27), (-38, -35.6), brass)
    round_bar(craft, craft.bone("cap", "body", (0, -28, -36.6)), 1.4, -2.6, 0, brass, "y")
    twin(craft, (9.6, 10.2), (-24, -16), (-32, -18), vent)
    slab(craft, (-15.4, 15.4), (-27, -12), (-13, -10.6), olive)
    slab(craft, (-15, 15), (-39, -27), (-12.6, -11.4), glazing("windscreen", TARRED, 14))
    lamps(craft, 12, -23, -36, 2.6)
    slab(craft, (-15.4, 15.4), (-14.4, -12.4), (-11, 8), boards("cab_floor", OAK, 2, "x", width=5))
    slab(craft, (-13.4, 13.4), (-20, -14), (-1, 7), beam("bench", TARRED, 4, "x"))
    slab(craft, (-13.4, 13.4), (-31, -20), (6, 8.6), beam("bench", TARRED, 4, "x"))
    craft.beam("column", (-7, -18, -10), (-7, -25, -5.4), 1, 1, steel)
    helm = craft.bone("helm", "body", (-7, -25.4, -5), (34, 0, 0))
    for turn in range(4):
        craft.tilted("helm_rim", helm, (0, 0, 0), (0, 0, turn * 45), (-1.6, -3.8, -0.4), (3.2, 7.6, 0.8), beam("rim", TARRED, 3))
    slab(craft, (-18.6, 18.6), (-18, -15.6), (9, 40), boards("bed", OAK, 3, "x", width=5))
    slab(craft, (-17, 17), (-30, -18), (9, 10.6), tailboard)
    slab(craft, (-17, 17), (-27, -18), (38.8, 40.2), tailboard)
    slab(craft, (-15, -3), (-26, -18), (13, 24), boards("cargo", OAK, 4, "z", width=4))
    slab(craft, (1, 15), (-24, -18), (14, 27), tarp)
    slab(craft, (-14, 4), (-23, -18), (26, 37), tarp)
    for x in (-11, -6):
        slab(craft, (x - 0.4, x + 0.4), (-26.4, -18), (12.6, 24.4), cord)
    craft.save()


def armoured_train():
    craft = Craft("armoured_train", 1024)
    grey = painted("naval", NAVAL, 2)
    pale = painted("naval", NAVAL, 3)
    dark = painted("naval", NAVAL, 1)
    rail_wheel = disc("rail_wheel", iron("rail_iron", 2))
    wagon = openings("wagon", grey, [(0, (9 + 18 * slit, 15 + 18 * slit), (8, 9)) for slit in range(4)])
    cab = openings("cab", grey, [(0, (6, 18), (9, 17)), (2, (2, 10), (2, 10)), (2, (30, 38), (2, 10))])

    def bogie(z0, wheels, radius=6, gap=14):
        for index in range(wheels):
            for side, mark in ((-1, "l"), (1, "r")):
                name = f"wheel_{mark}_{int(z0)}_{index}".replace("-", "m")
                wheel = craft.bone(name, "body", (side * 12, -radius, z0 + index * gap))
                slab(craft, (-1.6, 1.6), (-radius, radius), (-radius, radius), rail_wheel, wheel)
                slab(craft, (-2.4, 2.4), (-2, 2), (-2, 2), bright, wheel)
        end = z0 + (wheels - 1) * gap
        for side in (-1, 1):
            slab(craft, (side * 14.4, side * 16.6), (-10, -5), (z0 - 5, end + 5), studded)

    def gun_wagon(front, back, name, backwards):
        middle = (front + back) / 2
        slab(craft, (-20, 20), (-17, -12), (front, back), dark)
        slab(craft, (-21, 21), (-38, -17), (front + 2, back - 2), wagon)
        slab(craft, (-18, 18), (-41, -38), (front + 4, back - 4), pale)
        for side in (-1, 1):
            for index in range(4):
                z = front + 10 + index * 18
                slab(craft, (side * 21, side * 21.8), (-31, -28), (z, z + 8), glazing("slit", NAVAL, 20))
                slab(craft, (side * 21, side * 22.4), (-32.4, -31), (z - 1, z + 9), steel)
        bogie(front + 14, 2)
        bogie(back - 28, 2)
        turret = craft.bone(name, "body", (0, -41, middle), (0, 180 if backwards else 0, 0))
        round_bar(craft, turret, 17, -2, 0.4, steel, "y")
        round_bar(craft, turret, 15, -14, -1.6, pale, "y")
        slab(craft, (-6, 6), (-16, -14), (2, 12), grey, turret)
        gun = craft.bone(f"barrel{name[6:]}", turret, (0, -8, -13))
        gun_tube(craft, gun, ((3, 0, 8), (2.2, 8, 24), (3, 22, 25)), steel)
        bore(craft, gun, 1.4, 25)

    gun_wagon(-144, -56, "turret", False)
    gun_wagon(56, 144, "turret_back", True)
    slab(craft, (-20, 20), (-16, -11), (-50, 50), dark)
    bogie(-36, 4, 8, 18)
    boiler = craft.bone("boiler", "body", (0, -30, 0))
    round_bar(craft, boiler, 15, -46, 8, grey)
    for z in (-34, -18, -2):
        round_bar(craft, boiler, 15.6, z, z + 2, steel)
    round_bar(craft, boiler, 12, -48, -46, bright)
    twin(craft, (15.6, 21), (-26, -11), (-46, 8), pale)
    twin(craft, (21, 21.8), (-24, -13), (-40, 2), grey)
    stack = craft.bone("stack", "body", (0, -44, -36))
    round_bar(craft, stack, 5, -12, 2, grey, "y")
    round_bar(craft, stack, 6, -13, -10, steel, "y")
    round_bar(craft, craft.bone("dome", "body", (0, -44, -16)), 6, -6, 2, brass, "y")
    slab(craft, (-20, 20), (-54, -16), (8, 34), cab)
    slab(craft, (-22, 22), (-57, -54), (5, 37), pale)
    twin(craft, (20, 20.8), (-46, -36), (13, 27), glazing("cab", NAVAL, 20))
    slab(craft, (-18, 18), (-34, -16), (34, 50), dark)
    slab(craft, (-15, 15), (-37, -34), (36, 49), iron("coal", 0))
    slab(craft, (-4, 4), (-14, -10), (-57, -49), steel)
    slab(craft, (-4, 4), (-14, -10), (49, 57), steel)
    craft.beam("rod", (-14.8, -8, -36), (-14.8, -8, 18), 2, 1.4, bright)
    craft.beam("rod", (14.8, -8, -36), (14.8, -8, 18), 2, 1.4, bright)
    for front, back in ((-147, -143), (143, 147)):
        twin(craft, (12, 18), (-16, -11), (front, back), steel)
    craft.save()


for make in (
    tank, battle_tank, self_propelled_gun, infantry_carrier, mobile_anti_air, rocket_artillery, armoured_car, half_track,
    truck, armoured_train,
):
    make()
