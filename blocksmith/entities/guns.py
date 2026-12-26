import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft, disc_wheel, round_bar, spoked_wheel
from materials import FIELD, OAK, OLIVE, TARRED, beam, boards, disc, iron, rope, staves, stone, tyred
from steel import bore, bronze, canvas, gun_tube, hazard, painted, pane, slab, twin, tyre_wheel

timber = beam("timber", OAK, 2)
pale_timber = beam("pale_timber", OAK, 3)
dark_timber = beam("dark_timber", TARRED, 4)
strap = iron("strap", 2)
studded = iron("studded", 2, studs=4)
steel = iron("steel", 2)
bright = iron("bright", 3)
olive = painted("olive", OLIVE)
pale_olive = painted("olive", OLIVE, 3)
field = painted("field", FIELD)
brass = bronze()
cord = rope()
wood_wheel = (iron("hub", 2), pale_timber, tyred("felloe", OAK, 2))
gun_wheel = (iron("hub", 2), beam("olive_spoke", OLIVE, 3), tyred("olive_felloe", OLIVE, 2))


def ball_stack(craft, x, z, radius=2):
    gap = radius * 2 + 0.2
    for column in range(2):
        for row in range(2):
            at = craft.bone(craft.label("ball"), "body", (x + column * gap, -radius, z + row * gap))
            round_bar(craft, at, radius, -radius, radius, iron("ball", 1))
    at = craft.bone(craft.label("ball"), "body", (x + gap / 2, -radius * 2.6, z + gap / 2))
    round_bar(craft, at, radius, -radius, radius, iron("ball", 1))


def shells(craft, x, z, count, bone="body", y=0.0):
    for index in range(count):
        at = x + index * 3.4
        slab(craft, (at, at + 2.6), (y - 7, y), (z, z + 2.6), brass, bone)
        slab(craft, (at + 0.4, at + 2.2), (y - 9.6, y - 7), (z + 0.4, z + 2.2), steel, bone)


def cannon():
    craft = Craft("cannon", 256)
    for side, mark in ((-1, "l"), (1, "r")):
        spoked_wheel(craft, f"wheel_{mark}", (side * 13, -11, -6), 11, 3, 10, 12, wood_wheel)
        craft.beam("cheek", (side * 5.4, -14, -14), (side * 5.4, -11, 6), 7, 2.6, timber)
        craft.beam("cheek_tail", (side * 5, -10, 5), (side * 3, -3, 30), 6, 2.6, timber)
        for z, y in ((-10, -13.7), (2, -11.8)):
            craft.beam("cheek_strap", (side * 5.4, y - 0.2, z - 1), (side * 5.4, y, z + 1), 7.4, 3.2, studded)
        craft.beam("cap_square", (side * 5.4, -18.4, -8), (side * 5.4, -18, -3), 1.6, 3.4, strap)
    craft.beam("axle", (-15, -11, -6), (15, -11, -6), 3.4, 3.4, dark_timber)
    for y, z, half in ((-13, -12, 4.4), (-9, 8, 4.2), (-4, 24, 3)):
        slab(craft, (-half, half), (y, y + 3), (z - 1.5, z + 1.5), dark_timber)
    slab(craft, (-3.6, 3.6), (-4, 0), (28, 31.5), studded)
    craft.beam("quoin", (0, -13.6, 4), (0, -14.4, 11), 3, 5, pale_timber)
    gun = craft.bone("barrel", "body", (0, -18, -5), (-4, 0, 0))
    gun_tube(craft, gun, ((4.6, -13, -3), (4.1, -3, 11), (3.5, 11, 26)), brass)
    gun_tube(craft, gun, ((5.1, -13.4, -11.4), (4.7, -3.6, -2), (4.2, 10, 11.6), (4.3, 23.8, 26.6)), bronze(level=3))
    round_bar(craft, gun, 2, 13, 17, brass)
    bore(craft, gun, 1.8, 26.6)
    slab(craft, (-7.4, 7.4), (-1.3, 1.3), (-1.3, 1.3), brass, gun)
    slab(craft, (-0.6, 0.6), (-5.6, -4.6), (9.6, 10.8), iron("vent", 0), gun)
    craft.beam("rammer", (9.2, -9, -16), (9.2, -5, 22), 1.2, 1.2, pale_timber)
    craft.beam("rammer_head", (9.2, -9.4, -20), (9.2, -9, -16), 2.8, 2.8, cord)
    slab(craft, (-11, -6.6), (-5, 0), (12, 16.4), staves("bucket", 3, (0.2, 0.8)))
    ball_stack(craft, 7.6, 24)
    craft.save()


def mortar():
    craft = Craft("mortar", 256)
    for side, mark in ((-1, "l"), (1, "r")):
        disc_wheel(
            craft, f"wheel_{mark}", (side * 13, -7, -2), 7, 3, 10,
            (iron("hub", 2), disc("wheel_face", boards("wheel_boards", OAK, 3, "y", width=4)), tyred("felloe", OAK, 2)),
        )
        slab(craft, (side * 6.4, side * 10.4), (-15, -4), (-12, 14), timber)
        slab(craft, (side * 6.2, side * 10.6), (-13, -4), (13.8, 20), pale_timber)
        for z in (-9, 9):
            slab(craft, (side * 6, side * 10.8), (-15.4, -3.8), (z, z + 2.4), studded)
        slab(craft, (side * 6.2, side * 10.6), (-17, -15), (-5, 5), strap)
    slab(craft, (-6.6, 6.6), (-7, -3.6), (-14, 21), boards("bed", OAK, 3, "z", width=4))
    craft.beam("axle", (-14, -7, -2), (14, -7, -2), 3, 3, dark_timber)
    slab(craft, (-6.4, 6.4), (-12, -7), (12, 15), dark_timber)
    gun = craft.bone("barrel", "body", (0, -15, 0), (-48, 0, 0))
    gun_tube(craft, gun, ((5, -8, 0), (6.4, -1, 12)), brass)
    gun_tube(craft, gun, ((5.4, -8.4, -6.8), (6.9, -1.4, 0.4), (6.9, 5, 6.6), (7.1, 10, 12.6)), bronze(level=3))
    bore(craft, gun, 3.8, 12.6)
    slab(craft, (-9.6, 9.6), (-1.6, 1.6), (-1.6, 1.6), brass, gun)
    twin(craft, (2, 3.4), (-8.4, -6.4), (-5.6, -2), strap, gun)
    slab(craft, (-5, 5), (-10.6, -3.6), (21, 24), pale_timber)
    keg = craft.bone("keg", "body", (-11, 0, 18))
    round_bar(craft, keg, 3.6, -8, 0, staves("keg", 3, (0.15, 0.85)), "y")
    ball_stack(craft, 8, -21, 2.6)
    craft.save()


def shielded_gun(name, wheel, tube, pitch, shield, trail, jacket):
    craft = Craft(name, 256)
    pivot = -wheel - 5
    for side, mark in ((-1, "l"), (1, "r")):
        spoked_wheel(craft, f"wheel_{mark}", (side * 13.4, -wheel, -4), wheel, 3, 12, 12, gun_wheel)
        craft.beam("trail", (side * 3.4, -wheel + 1, -4), (side * trail[1], -2.4, trail[0]), 4.4, 3, olive)
        craft.beam("spade", (side * trail[1], -4, trail[0] - 1), (side * trail[1], 0, trail[0] + 1.4), 1.4, 6, studded)
        craft.beam("shield_stay", (side * 8, pivot - 3, -9), (side * 5, -wheel, 3), 1.2, 1.2, steel)
        low, high, half = shield
        slab(craft, (side * 2.6, side * half), (pivot - high, pivot + 1), (-10.6, -9.4), pale_olive)
        slab(craft, (side * 2.6, side * (half - 1)), (pivot + 1, pivot + low), (-10.2, -9.2), olive)
        slab(craft, (side * 2.6, side * (half - 2)), (pivot - high - 2, pivot - high), (-10.2, -9), pale_olive)
        slab(craft, (side * 6, side * 9.6), (-wheel - 1.4, -wheel), (6, 10), dark_timber)
        slab(craft, (side * 7.4, side * 8.2), (-wheel, -wheel + 4), (7.6, 8.4), steel)
    slab(craft, (-2.6, 2.6), (pivot - high - 1, pivot - 4), (-10.4, -9.4), pale_olive)
    craft.beam("axle", (-15, -wheel, -4), (15, -wheel, -4), 3, 3, steel)
    slab(craft, (-4.4, 4.4), (-wheel - 3, -wheel + 2), (-8, 5), olive)
    gun = craft.bone("barrel", "body", (0, pivot, -4), (pitch, 0, 0))
    gun_tube(craft, gun, tube, steel)
    end = max(step[2] for step in tube)
    bore(craft, gun, tube[-1][0] * 0.5, end)
    round_bar(craft, gun, 1.5, -jacket, 8, olive)
    cradle = max(step[0] for step in tube)
    slab(craft, (-cradle, cradle), (cradle * 0.7, cradle * 0.7 + 3.6), (-jacket, 9), olive, gun)
    slab(craft, (-cradle - 0.8, cradle + 0.8), (-cradle - 0.6, cradle + 0.6), (9, 13.6), bright, gun)
    slab(craft, (cradle, cradle + 3), (-0.8, 0.8), (10.6, 12), brass, gun)
    slab(craft, (-6.8, -5.4), (-7, -2), (2, 3.6), brass, gun)
    slab(craft, (-7.2, -5), (-8.6, -7), (0.6, 3.8), steel, gun)
    round_bar(craft, craft.bone("hand_wheel", "body", (6.6, -wheel - 4, 4)), 2.6, -0.5, 0.5, bright, "x")
    slab(craft, (7.5, 14.5), (-5, 0), (17, 25), boards("ammunition_box", OLIVE, 3, "x", width=4))
    shells(craft, 7.6, 26, 2)
    craft.save()


def field_gun():
    shielded_gun("field_gun", 12, ((3, -9, 8), (2.4, 8, 22), (2, 22, 36), (2.6, 34, 37.4)), -3, (12, 9, 11), (32, 2.6), 16)


def howitzer():
    shielded_gun("howitzer", 9.5, ((4.4, -9, 6), (3.7, 6, 14), (3.3, 14, 22), (4, 20, 23)), -28, (9, 9, 11), (24, 9), 13)


def anti_air_gun():
    craft = Craft("anti_air_gun", 256)
    for turn in range(4):
        arm = craft.bone(craft.label("arm"), "body", (0, 0, 0), (0, 45 + 90 * turn, 0))
        slab(craft, (-2, 2), (-4, -1), (4, 21), olive, arm)
        slab(craft, (-3, 3), (-1.4, 0), (17, 23), studded, arm)
    round_bar(craft, craft.bone("pedestal", "body", (0, 0, 0)), 6, -10, -1, olive, "y")
    for side, mark in ((-1, "l"), (1, "r")):
        tyre_wheel(craft, f"wheel_{mark}", side * 14, 5.4, 0, 3.4, olive)
    craft.beam("axle", (-14, -5.4, 0), (14, -5.4, 0), 2, 2, steel)
    turret = craft.bone("turret", "body", (0, -10, 0))
    round_bar(craft, turret, 9, -1.8, 0, steel, "y")
    twin(craft, (5.4, 7.4), (-15, -1.8), (-4, 5), olive, turret)
    twin(craft, (8, 12), (-5.4, -4), (4, 9), beam("seat", OAK, 2), turret)
    twin(craft, (9.4, 10.6), (-4, -1), (6, 7), steel, turret)
    twin(craft, (8, 12), (-10, -5.4), (8.6, 9.8), beam("seat", OAK, 2), turret)
    twin(craft, (5, 13), (-18, -6), (-7.4, -6.4), pale_olive, turret)
    gun = craft.bone("barrel", turret, (0, -14, 0), (-32, 0, 0))
    slab(craft, (-5.4, 5.4), (-3, 3), (-7, 9), olive, gun)
    for x in (-2.8, 2.8):
        for radius, start, end in ((1.7, 7, 16), (1.1, 16, 31), (1.8, 30, 34)):
            slab(craft, (x - radius, x + radius), (-radius, radius), (-end, -start), steel, gun)
        slab(craft, (x - 1.4, x + 1.4), (-8, -3), (-3, 3), brass, gun)
    slab(craft, (-0.4, 0.4), (-8, -3), (-9, -8), steel, gun)
    ring = craft.bone("sight", gun, (0, -9, -8.4))
    for turn in range(6):
        craft.tilted("sight_ring", ring, (0, 0, 0), (0, 0, turn * 60), (-1.6, -3, -0.3), (3.2, 0.7, 0.6), bright)
    slab(craft, (-12, -5), (-5, 0), (15, 21), boards("ammunition_box", OLIVE, 3, "x", width=4))
    craft.save()


def coast_gun():
    craft = Craft("coast_gun", 512)
    base = stone("concrete")
    for turn in range(4):
        slabs = craft.bone(craft.label("footing"), "body", (0, 0, 0), (0, turn * 22.5, 0))
        slab(craft, (-22, 22), (-5 - 0.05 * turn, 0), (-9, 9), base, slabs)
        slab(craft, (-9, 9), (-5 - 0.05 * turn, 0), (-22, 22), base, slabs)
    round_bar(craft, craft.bone("race", "body", (0, 0, 0)), 15, -7.4, -4, studded, "y")
    turret = craft.bone("turret", "body", (0, -7.4, 0))
    round_bar(craft, turret, 13, -2.4, 0, olive, "y")
    twin(craft, (7, 10), (-22, -2.4), (-8, 12), olive, turret)
    twin(craft, (6.8, 20), (-36, -5), (-14, -11.4), pale_olive, turret)
    twin(craft, (18.6, 21), (-36.2, -5), (-12, 10), pale_olive, turret)
    slab(craft, (-7, 7), (-36, -27), (-14.2, -11.6), pale_olive, turret)
    slab(craft, (-7, 7), (-15, -4), (-14.2, -11.6), pale_olive, turret)
    slab(craft, (-20, 20), (-38, -36), (-13, 10), olive, turret)
    slab(craft, (-10, 10), (-4, -2.4), (12, 24), boards("platform", OAK, 3, "x", width=4), turret)
    twin(craft, (9, 10), (-13, -4), (22, 23), steel, turret)
    slab(craft, (-10, 10), (-14, -13), (22, 23), steel, turret)
    gun = craft.bone("barrel", turret, (0, -21, 0), (-6, 0, 0))
    gun_tube(craft, gun, ((5.6, -12, 12), (4.4, 12, 28), (3.4, 28, 50), (4, 48, 52)), steel)
    bore(craft, gun, 2, 52)
    round_bar(craft, gun, 6.4, 12, 18, bright)
    twin(craft, (2, 4.6), (4.6, 7.4), (-20, 10), olive, gun)
    slab(craft, (6, 9), (-1, 1), (15, 16.6), brass, gun)
    shells(craft, -17, 17, 3, y=-5)
    slab(craft, (10, 17), (-10, -5), (14, 21), boards("ammunition_box", OLIVE, 3, "x", width=4))
    craft.save()


def bunker_gun():
    craft = Craft("bunker_gun", 256)
    slab(craft, (-12, 12), (-3, 0), (-10, 16), stone("concrete"))
    round_bar(craft, craft.bone("pedestal", "body", (0, 0, 2)), 6.4, -12, -2, olive, "y")
    turret = craft.bone("turret", "body", (0, -12, 2))
    slab(craft, (-8, 8), (-2, 0), (-8, 9), steel, turret)
    twin(craft, (5, 7.4), (-10, -2), (-5, 6), olive, turret)
    twin(craft, (4.4, 15), (-17, 5), (-12, -8.6), pale_olive, turret)
    slab(craft, (-4.4, 4.4), (-17, -11), (-12, -8.6), pale_olive, turret)
    slab(craft, (-4.4, 4.4), (-3, 5), (-12, -8.6), pale_olive, turret)
    twin(craft, (9, 12), (-13, -10.6), (-12.5, -8.4), pane(), turret)
    gun = craft.bone("barrel", turret, (0, -7, -2))
    gun_tube(craft, gun, ((3.8, -9, 12), (2.6, 12, 22), (3.4, 21, 25)), steel)
    bore(craft, gun, 1.5, 25)
    slab(craft, (-4.4, 4.4), (-4, 4), (8, 13), bright, gun)
    slab(craft, (4.4, 7.4), (-0.8, 0.8), (10, 11.4), brass, gun)
    slab(craft, (-9.4, -8), (-6, -4), (-6, 6), steel, turret)
    shells(craft, 5, 12, 2, y=-3)
    shells(craft, -11.6, 12, 2, y=-3)
    craft.save()


def missile(craft, bone, radius, front, back, fin):
    white = painted("missile", (20, 21, 22, 23, 24), 3)
    round_bar(craft, bone, radius, front + 8, back, white)
    round_bar(craft, bone, radius * 0.78, front + 4, front + 8.2, hazard())
    round_bar(craft, bone, radius * 0.45, front, front + 4.2, bright)
    round_bar(craft, bone, radius + 0.3, front + 20, front + 21.4, steel)
    round_bar(craft, bone, radius * 0.7, back, back + 2, iron("nozzle", 0))
    for turn in range(4):
        spin = craft.bone(craft.label("fin"), bone, (0, 0, 0), (0, 0, 45 + 90 * turn))
        slab(craft, (-0.5, 0.5), (-radius - fin, -radius + 0.5), (back - 9, back - 0.4), steel, spin)
        slab(craft, (-0.4, 0.4), (-radius - fin * 0.55, -radius + 0.5), (front + 24, front + 30), steel, spin)


def guided_missile():
    craft = Craft("guided_missile", 512)
    slab(craft, (-9, 9), (-12, -8), (-28, 28), field)
    twin(craft, (9, 18), (-13, -11.4), (-14, 24), field)
    for side, mark in ((-1, "l"), (1, "r")):
        for index, z in enumerate((2, 16)):
            tyre_wheel(craft, f"wheel_{mark}{index}", side * 13.6, 6, z, 5, field)
        for z in (-24, 26):
            craft.beam("outrigger", (side * 8, -10, z), (side * 18, -10, z), 2.4, 3, steel)
            slab(craft, (side * 16, side * 19), (-10, -1), (z - 1.5, z + 1.5), bright)
            slab(craft, (side * 14, side * 20), (-1.2, 0), (z - 3, z + 3), studded)
    craft.beam("tow_bar", (0, -9, -27), (0, -5, -34), 2.6, 3, steel)
    slab(craft, (-8, 8), (-19, -12), (-27, -17), painted("field", FIELD, 3))
    slab(craft, (-6, 6), (-17, -14), (-27.4, -26.8), pane())
    turret = craft.bone("turret", "body", (0, -12, 8))
    round_bar(craft, turret, 8.6, -3, 0, steel, "y")
    twin(craft, (6, 8.4), (-15, -3), (-5, 8), field, turret)
    rail = craft.bone("barrel", turret, (0, -14, 2), (-38, 0, 0))
    slab(craft, (-3, 3), (-1, 2.4), (-32, 20), field, rail)
    for z in (-28, -14, 0, 14):
        slab(craft, (-4, 4), (-2, 2.8), (z, z + 2), steel, rail)
    rocket = craft.bone("rocket", rail, (0, -6.6, 0))
    missile(craft, rocket, 4.4, -38, 22, 6)
    for side in (-1, 1):
        craft.beam("ram", (side * 4.6, -4, -6), (side * 4.6, -21, -12), 2.2, 2.2, bright, turret)
    craft.save()


def missile_crew():
    craft = Craft("missile_crew", 256)
    for turn in (0, 125, 235):
        leg = craft.bone(craft.label("leg"), "body", (0, -12, 0), (0, turn, 0))
        craft.beam("leg", (0, 0, 1), (0, 11, 12), 1.8, 1.8, steel, leg)
        slab(craft, (-2, 2), (11, 12), (10, 14), studded, leg)
    round_bar(craft, craft.bone("post", "body", (0, 0, 0)), 2.4, -15, -10, steel, "y")
    turret = craft.bone("turret", "body", (0, -15, 0))
    slab(craft, (-4, 4), (-2, 0), (-4, 5), field, turret)
    twin(craft, (3, 4.2), (-7, -2), (-3, 4), field, turret)
    tube = craft.bone("barrel", turret, (0, -5.4, 0), (-3, 0, 0))
    gun_tube(craft, tube, ((2.9, -17, 18), (3.5, -19, -15), (3.5, 15, 19)), painted("field", FIELD, 3))
    bore(craft, tube, 1.9, 19)
    slab(craft, (3, 7.4), (-4, 2.4), (-5, 3), field, tube)
    slab(craft, (3.8, 6.6), (-3, 0.6), (-5.4, -4.8), pane(), tube)
    slab(craft, (4, 6.4), (-2, 1), (2.8, 5.4), iron("eyepiece", 0), tube)
    twin(craft, (1.4, 2.6), (2.4, 6), (8, 9.4), steel, tube)
    for index in range(2):
        spare = craft.bone(craft.label("spare"), "body", (-8.4 + 0.2 * index, -2.8 - 5.2 * index, 2))
        round_bar(craft, spare, 2.7, -14, 16, field)
        round_bar(craft, spare, 3, -15, -12, canvas("cap", 2))
    slab(craft, (6, 12), (-6, 0), (8, 18), boards("ammunition_box", FIELD, 3, "z", width=3))
    craft.save()


for make in (
    cannon, mortar, field_gun, howitzer, anti_air_gun, coast_gun, bunker_gun, guided_missile, missile_crew,
):
    make()
