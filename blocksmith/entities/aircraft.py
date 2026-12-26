import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft, round_bar
from materials import FIELD, LINEN, MADDER, OAK, OLIVE, SKY, TARRED, Skin, beam, boards, grille, iron, rope
from steel import (
    bore,
    canvas,
    glazing,
    hazard,
    painted,
    pane,
    propeller,
    rubber,
    slab,
    smooth,
    tube_body,
    twin,
    tyre_wheel,
    windows,
    wing,
)

steel = iron("steel", 2)
bright = iron("bright", 3)
dark = iron("dark", 1)
olive = painted("olive", OLIVE)
pale_olive = painted("olive", OLIVE, 3)
field = painted("field", FIELD)
belly = painted("sky", SKY, 3)
sky = painted("sky", SKY, 2)
pale_sky = painted("sky", SKY, 4)
dark_sky = painted("sky", SKY, 1)
red = painted("red", MADDER, 1)
cream = painted("cream", LINEN, 3)
blade = iron("blade", 1)
cord = rope()


def leg(craft, name, x, top, z, radius, width=3, twin_wheels=False):
    gear = craft.bone(name, "body", (x, top, z))
    drop = -top - radius
    slab(craft, (-0.8, 0.8), (0, drop + 1), (-0.8, 0.8), bright, gear)
    slab(craft, (-0.6, 0.6), (drop * 0.4, drop), (-2.6, -0.8), steel, gear)
    offsets = (-width * 0.75, width * 0.75) if twin_wheels else (0,)
    for index, offset in enumerate(offsets):
        wheel = craft.bone(f"tyre_{name}_{index}", gear, (offset, drop, 0))
        round_bar(craft, wheel, radius, -width / 2, width / 2, rubber(), "x")
        round_bar(craft, wheel, radius * 0.45, -width / 2 - 0.4, width / 2 + 0.4, bright, "x")


def tail(craft, root, half, y, back, height, skin, tip, lean=6):
    wing(craft, "tailplane", (1.5, back - root, back), (half, back - root * 0.7, back - 1), y, 2, skin, slices=3)
    for index in range(4):
        low = y - height * index / 4
        front = back - root + lean * index / 4
        painting = tip if index == 3 else skin
        slab(craft, (-1, 1), (low - height / 4, low), (front, back - 5), painting)
    rudder = craft.bone("rudder", "body", (0, y, back - 5))
    slab(craft, (-0.8, 0.8), (-height * 0.96, 1), (0, 6), skin, rudder)
    slab(craft, (-0.9, 0.9), (-height * 0.97, -height * 0.76), (0, 6.2), tip, rudder)


def canopy(craft, half, low, high, front, back, ramp):
    glass = glazing("canopy", ramp, 6)
    slab(craft, (-half, half), (high, low), (front, back), glass)
    slab(craft, (-half * 0.75, half * 0.75), (high - 1, high + 0.1), (front + 1.4, back - 1.4), painted("canopy_top", ramp, 3))
    craft.beam("screen", (0, low, front - 5), (0, high + 0.6, front), 0.8, half * 1.8, glass, down=(0, 0, 1))


def star_engine(craft, x, y, z, radius, skin, length=16):
    pod = craft.bone(craft.label("cowling"), "body", (x, y, z))
    round_bar(craft, pod, radius, -2, length, skin)
    round_bar(craft, pod, radius * 0.78, length, length + 7, skin)
    round_bar(craft, pod, radius * 0.45, length + 7, length + 12, skin)
    round_bar(craft, pod, radius * 0.82, -2.6, -1.8, dark)
    for turn in range(3):
        craft.tilted("cylinder", pod, (0, 0, -2.8), (0, 0, turn * 60), (-1.2, -radius * 0.76, -0.5), (2.4, radius * 1.52, 1), steel)
    twin(craft, (radius * 0.85, radius * 1.05), (1, 3), (6, 12), rubber("exhaust"), pod)


def fighter():
    craft = Craft("fighter", 512)
    body = smooth([(-48, 7.4, -33, -14), (-24, 7.8, -34, -13), (10, 7, -33, -14), (56, 2.2, -29, -21)], 9)
    tube_body(craft, body, olive, belly=belly)
    star_engine(craft, 0, -23.4, -51, 9, pale_olive, 14)
    slab(craft, (-3, 3), (-15, -11.6), (-44, -22), dark)
    propeller(craft, "propeller", 0, -23.4, -56, 17, blade, red)
    canopy(craft, 5.4, -32, -42, -12, 12, OLIVE)
    slab(craft, (-4.6, 4.6), (-38, -32), (12, 22), olive)
    wing(craft, "wing", (6, -25, 6), (70, -16, 0), -15.6, 3.4, olive, pale_olive, slices=6, droop=-4)
    for x in (24, 28):
        twin(craft, (x, x + 1.4), (-18, -16.6), (-32, -20), bright)
    twin(craft, (34, 58), (-18.2, -17), (-2, 5), pale_olive)
    tail(craft, 15, 23, -28, 58, 17, olive, red)
    for side, mark in ((-1, "l"), (1, "r")):
        leg(craft, f"gear_{mark}", side * 18, -15, -2, 5, 3)
    leg(craft, "gear_nose", 0, -14, -40, 4, 2.4)
    for side in (-1, 1):
        for index in range(3):
            slab(craft, (side * 7.4, side * 9.4), (-27 + index * 2.4, -25.4 + index * 2.4), (-38, -34), rubber("exhaust"))
    craft.save()


def bomber():
    craft = Craft("bomber", 512)
    body = smooth([(-68, 7, -40, -24), (-54, 9.4, -44, -20), (18, 9.4, -44, -20), (76, 3.4, -40, -31)], 11)
    tube_body(craft, body, olive, belly=belly)
    nose = glazing("nose", OLIVE, 5)
    slab(craft, (-6, 6), (-39, -26), (-78, -67.8), nose)
    slab(craft, (-4, 4), (-37, -28), (-80, -78), nose)
    slab(craft, (-0.7, 0.7), (-33, -31.6), (-90, -79), bright)
    canopy(craft, 6.4, -43, -51, -40, -18, OLIVE)
    slab(craft, (-5.4, 5.4), (-49, -43), (-18, -8), olive)
    slab(craft, (-7, 7), (-46, -43), (-9, 9), olive)
    canopy(craft, 6, -45, -50, -6, 8, OLIVE)
    turret = craft.bone("turret", "body", (0, -44, 20))
    round_bar(craft, turret, 7, -1.6, 2, steel, "y")
    round_bar(craft, turret, 6, -7, -1.4, glazing("ball", OLIVE, 4), "y")
    gun = craft.bone("barrel", turret, (0, -4, 0), (0, 180, 0))
    for x in (-1.6, 1.6):
        slab(craft, (x - 0.6, x + 0.6), (-0.6, 0.6), (-16, -3), bright, gun)
    wing(craft, "wing", (8, -28, 12), (79, -14, 6), -30, 4.4, olive, pale_olive, slices=6, droop=-3)
    for side, mark in ((-1, "l"), (1, "r")):
        star_engine(craft, side * 28, -29, -38, 8.6, pale_olive, 34)
        propeller(craft, f"propeller_{mark}", side * 28, -29, -43, 17.4, blade, red)
        leg(craft, f"gear_{mark}", side * 28, -24, 2, 6.4, 4)
        slab(craft, (side * 22, side * 24), (-53, -38), (62, 78), olive)
        slab(craft, (side * 21.8, side * 24.2), (-55, -51), (62, 76), red)
    leg(craft, "gear_nose", 0, -21, -56, 5, 3)
    wing(craft, "tailplane", (2, 58, 76), (24, 62, 76), -40, 2.4, olive, slices=3)
    rudder = craft.bone("rudder", "body", (0, -40, 74))
    slab(craft, (-0.8, 0.8), (-3, 3), (0, 6), olive, rudder)
    slab(craft, (-6, 6), (-20.4, -19.4), (-24, 12), painted("bay", OLIVE, 1))
    craft.save()


def transport_plane():
    craft = Craft("transport_plane", 512)
    side = windows("transport", field, 8, 5, 5, 7)
    front = smooth([(-76, 5, -41, -27), (-66, 9, -46, -20), (-54, 12.4, -53, -16)], 5)
    tube_body(craft, front, field, belly=belly)
    tube_body(craft, [(-54, 12.6, -53.4, -15.6), (24, 12.6, -53.4, -15.6)], side, belly=belly)
    tube_body(craft, smooth([(24, 12.4, -53, -16), (78, 4, -48, -37)], 10), field, belly=belly)
    slab(craft, (-9, 9), (-50, -43), (-62, -56), pane("windscreen"))
    slab(craft, (-7, 7), (-52, -49), (-59, -53), field)
    slab(craft, (-5.6, 5.6), (-57.6, -53), (-9, 9), painted("hatch_rim", FIELD, 3))
    slab(craft, (12.4, 13.4), (-42, -20), (4, 20), painted("door", FIELD, 3))
    slab(craft, (13.2, 14), (-32, -30), (6, 8), bright)
    wing(craft, "wing", (11, -26, 14), (79, -12, 8), -25, 4.6, field, painted("field", FIELD, 3), slices=6, droop=-5)
    for turn, mark in ((-1, "l"), (1, "r")):
        star_engine(craft, turn * 31, -27, -36, 8.6, painted("field", FIELD, 3), 32)
        propeller(craft, f"propeller_{mark}", turn * 31, -27, -41, 18, blade, cream)
        leg(craft, f"gear_{mark}", turn * 31, -21, 4, 6.6, 4)
    leg(craft, "gear_nose", 0, -18, -52, 5, 3)
    tail(craft, 18, 30, -46, 80, 11.6, field, cream, 8)
    craft.save()


def jet_fighter():
    craft = Craft("jet_fighter", 512)
    body = smooth([(-80, 1.2, -29, -26), (-52, 5.6, -35, -22), (-24, 7.4, -37, -19), (40, 9.4, -36, -20), (62, 9, -34, -21)], 9)
    tube_body(craft, body, sky, belly=belly)
    slab(craft, (-0.4, 0.4), (-28, -27.2), (-88, -79), bright)
    canopy(craft, 5.2, -35, -44, -14, 14, SKY)
    tube_body(craft, smooth([(14, 5, -42, -34), (46, 3, -37, -33)], 8), sky)
    for side, mark in ((-1, "l"), (1, "r")):
        slab(craft, (side * 7, side * 14), (-34, -20), (-28, 34), sky)
        slab(craft, (side * 7.6, side * 13.6), (-33.4, -20.6), (-28.6, -27.6), dark)
        slab(craft, (side * 7, side * 14.4), (-35, -33.8), (-34, 6), dark_sky)
        burner = craft.bone(craft.label("burner"), "body", (side * 7.4, -27.4, 62))
        round_bar(craft, burner, 6, -6, 9, steel)
        round_bar(craft, burner, 4.4, 8.6, 9.4, dark)
        leg(craft, f"gear_{mark}", side * 14, -20, 14, 4.6, 3.4)
        fin = craft.bone(f"rudder_{mark}", "body", (side * 13, -34, 48), (0, 0, side * 14))
        for index in range(4):
            y = -index * 4.4
            slab(craft, (-0.8, 0.8), (y - 4.4, y), (-8 + index * 5, 16 + index * 1.4), sky if index < 3 else dark_sky, fin)
        slab(craft, (side * 71, side * 72.6), (-31, -29), (12, 34), bright)
        rocket = craft.bone(craft.label("missile"), "body", (side * 44, -23.4, 8))
        round_bar(craft, rocket, 1.6, -16, 18, cream)
        round_bar(craft, rocket, 1, -20, -16, dark)
        for turn in range(2):
            craft.tilted("missile_fin", rocket, (0, 0, 14), (0, 0, 45 + turn * 90), (-4, -0.3, -2), (8, 0.6, 5), steel)
        slab(craft, (side * 43.4, side * 44.6), (-29, -25), (0, 12), sky)
    leg(craft, "gear_nose", 0, -21, -44, 4, 2.6)
    wing(craft, "wing", (9, -20, 40), (71, 20, 38), -30, 3, sky, dark_sky, slices=8)
    wing(craft, "tailplane", (9, 46, 66), (34, 60, 74), -26, 2, sky, dark_sky, slices=4)
    craft.save()


def jet_bomber():
    craft = Craft("jet_bomber", 512)
    body = smooth([(-94, 3, -36, -28), (-78, 7.4, -43, -22), (-60, 9.6, -46, -19), (46, 9.6, -46, -19), (92, 4, -43, -34)], 11)
    tube_body(craft, body, sky, belly=belly)
    slab(craft, (-6.6, 6.6), (-44.6, -38), (-82, -76), pane("windscreen"))
    slab(craft, (-7, 7), (-48, -45), (-12, 12), dark_sky)
    canopy(craft, 6, -47, -52, -8, 8, SKY)
    slab(craft, (-7, 7), (-19.4, -18.2), (-24, 30), painted("bay", SKY, 1))
    wing(craft, "wing", (8, -30, 28), (95, 34, 54), -42, 4.6, sky, dark_sky, slices=9, droop=3)
    for side in (-1, 1):
        for x, z in ((34, -14), (62, 6)):
            pod = craft.bone(craft.label("engine"), "body", (side * x, -31, z))
            round_bar(craft, pod, 6.4, 0, 30, pale_sky)
            round_bar(craft, pod, 6.8, -1.6, 3, bright)
            round_bar(craft, pod, 5, -2, -1, dark)
            round_bar(craft, pod, 4, 30, 36, steel)
            slab(craft, (-1, 1), (-10, -5), (6, 26), sky, pod)
        slab(craft, (side * 46, side * 48), (-41, -34), (30, 38), sky)
    for name, z in (("gear_nose", -58), ("gear_main", 36)):
        leg(craft, name, 0, -20, z, 5, 3.4, twin_wheels=True)
    for mark, side in (("l", -1), ("r", 1)):
        leg(craft, f"gear_{mark}", side * 47, -34, 34, 3, 2)
    tail(craft, 24, 36, -43, 96, 14.4, sky, dark_sky, 16)
    craft.save()


def helicopter():
    craft = Craft("helicopter", 512)
    glass = glazing("bubble", FIELD, 7)
    slab(craft, (-13, 13), (-15, -8), (-26, 28), field)
    slab(craft, (-10, 10), (-9, -6), (-22, 24), painted("field", FIELD, 1))
    slab(craft, (-12, 12), (-34, -15), (-26, -12), glass)
    slab(craft, (-9, 9), (-28, -10), (-34, -26), glass)
    slab(craft, (-7, 7), (-15, -9), (-37, -33), field)
    slab(craft, (-12.6, 12.6), (-44, -40), (-20, 30), field)
    craft.beam("brow", (0, -41, -19), (0, -33, -27), 2, 24, glass, down=(0, 0, 1))
    slab(craft, (-12.6, 12.6), (-40, -15), (12, 30), field)
    for z in (-13, 10):
        twin(craft, (11, 13), (-41, -14), (z, z + 2.6), field)
    twin(craft, (4, 10), (-20, -15), (-8, -1), canvas("seat", 1))
    twin(craft, (4, 10), (-30, -20), (-1, 1), canvas("seat", 1))
    slab(craft, (-9, 9), (-49, -44), (-8, 24), painted("field", FIELD, 3))
    twin(craft, (4, 9.6), (-48.6, -44.4), (-9.6, -7.6), dark)
    twin(craft, (3, 7), (-48, -44.6), (24, 30), rubber("exhaust"))
    tube_body(craft, smooth([(29, 9, -41, -20), (44, 5, -40, -29), (98, 2.4, -39, -33)], 9), field)
    for index in range(4):
        z = 92 + index * 2.6
        slab(craft, (-1, 1), (-40 - index * 4.6, -35.4 - index * 4.6), (z, z + 9), field if index < 3 else hazard())
    wing(craft, "stabiliser", (2, 76, 86), (17, 78, 86), -37, 1.6, field, slices=2)
    rotor = craft.bone("tail_rotor", "body", (3.4, -50, 104))
    round_bar(craft, rotor, 1.6, -2, 1.4, steel, "x")
    for turn in range(4):
        craft.tilted("tail_blade", rotor, (0, 0, 0), (turn * 90, 0, 0), (0.4, -13, -1.4), (0.6, 12, 2.8), blade)
    mast = craft.bone("rotor", "body", (0, -49, 3))
    round_bar(craft, mast, 2, -7, 1, steel, "y")
    round_bar(craft, mast, 4, -7, -4.4, bright, "y")
    for turn in range(4):
        arm = craft.bone(craft.label("arm"), mast, (0, -5.6, 0), (0, turn * 90 + 45, 0))
        slab(craft, (-1, 1), (-0.8, 0.8), (3, 14), steel, arm)
        slab(craft, (-3, 3), (-0.6, 0.5), (13, 66), blade, arm)
        slab(craft, (-3, 3), (-0.7, 0.6), (66, 70), hazard(), arm)
    for side in (-1, 1):
        slab(craft, (side * 15, side * 17), (-1.6, 0), (-30, 28), steel)
        craft.beam("skid_tip", (side * 16, -0.8, -30), (side * 16, -5, -35), 1.6, 2, steel)
        for z in (-16, 18):
            craft.beam("strut", (side * 9, -9, z), (side * 16, -1, z), 1.6, 1.6, steel)
        slab(craft, (side * 13, side * 21), (-17, -15.4), (-4, 10), field)
        pod = craft.bone(craft.label("pod"), "body", (side * 18, -12, 3))
        round_bar(craft, pod, 3.2, -11, 11, painted("field", FIELD, 1))
        slab(craft, (-2, 2), (-2, 2), (-11.4, -10.6), grille("rockets", 2), pod)
    craft.save()


def drone():
    craft = Craft("drone", 256)
    slab(craft, (-5, 5), (-9, -5), (-8, 8), dark_sky)
    slab(craft, (-3.6, 3.6), (-10.4, -9), (-6, 5), sky)
    slab(craft, (-2, 2), (-5, -2), (-7, -3), dark)
    slab(craft, (-1.2, 1.2), (-4.4, -2.4), (-7.6, -6.8), pane())
    slab(craft, (-0.4, 0.4), (-13, -10), (5, 5.8), steel)
    for side in (-1, 1):
        slab(craft, (side * 6, side * 7), (-1, 0), (-7, 7), steel)
        for z in (-5, 5):
            craft.beam("foot", (side * 4, -5, z), (side * 6.5, -0.5, z), 1, 1, steel)
        for depth, mark in ((-1, "f"), (1, "b")):
            craft.beam("arm", (side * 3, -7.4, depth * 5), (side * 12, -7.8, depth * 12), 1.6, 2, sky)
            motor = craft.bone(craft.label("motor"), "body", (side * 12, -7.8, depth * 12))
            round_bar(craft, motor, 2, -3, 1.4, bright, "y")
            spin = craft.bone(f"rotor_{mark}{'l' if side < 0 else 'r'}", motor, (0, -3.4, 0))
            slab(craft, (-4, 4), (-0.4, 0.2), (-0.8, 0.8), blade, spin)
            slab(craft, (-0.8, 0.8), (-0.3, 0.3), (-4, 4), blade, spin)
        slab(craft, (side * 4.4, side * 5.4), (-8, -6), (-8.6, -7.8), Skin("lamp", lambda point: MADDER[2]))
    craft.save()


def striped_envelope():
    def shade(point):
        across = 2 if point.normal == 0 else 0
        position = abs(point.at[across] - point.size[across] / 2)
        ramp = MADDER if int((position + 4) / 8) % 2 else LINEN
        fold = int(position + 4) % 8 == 7
        shadow = 1 if point.face == "down" or fold else 0
        return ramp[len(ramp) - 1 - shadow - (0 if point.normal == 1 else ramp is LINEN)]

    return Skin("envelope", shade)


def balloon():
    craft = Craft("balloon", 1024)
    wicker = boards("wicker", OAK, 4, "x", width=3, joint=9)
    rim = beam("rim", TARRED, 4)
    slab(craft, (-14, 14), (-3, 0), (-14, 14), boards("basket_floor", OAK, 3, "x", width=5))
    for side in (-1, 1):
        slab(craft, (side * 13, side * 14.6), (-17, -2), (-14.6, 14.6), boards("wicker_side", OAK, 4, "z", width=3, joint=9))
        slab(craft, (-13, 13), (-17, -2), (side * 13, side * 14.6), wicker)
        slab(craft, (side * 12.6, side * 15.2), (-19, -17), (-15.2, 15.2), rim)
        slab(craft, (-12.6, 12.6), (-19, -17), (side * 12.6, side * 15.2), rim)
        for depth in (-1, 1):
            craft.beam("line", (side * 14, -18, depth * 14), (side * 17, -44, depth * 17), 0.9, 0.9, cord)
            sack = craft.bone(craft.label("sack"), "body", (side * 16, -11, depth * 7))
            slab(craft, (-1.8, 1.8), (-4, 4), (-2.4, 2.4), canvas("sack", 1), sack)
    slab(craft, (-5, 5), (-40, -36), (-5, 5), steel)
    slab(craft, (-15, 15), (-37, -36), (-0.6, 0.6), steel)
    slab(craft, (-0.6, 0.6), (-37, -36), (-15, 15), steel)
    for turn in range(3):
        craft.tilted("flame", "body", (0, -40, 0), (0, turn * 60, 0), (-2, -5, -0.4), (4, 5, 0.8), Skin("flame", lambda point: (57 if point.at[1] > 2 else 30)))
    gores = striped_envelope()
    layers = (
        (17, -47, -43), (22, -53, -47), (27, -60, -53), (31, -84, -60), (28, -90, -84), (23, -95, -90), (15, -98, -95),
    )
    for index, (half, top, bottom) in enumerate(layers):
        slab(craft, (-half, half), (top, bottom), (-half * 0.62, half * 0.62), gores)
        slab(craft, (-half * 0.62, half * 0.62), (top - 0.05, bottom + 0.05), (-half, half), gores)
        slab(craft, (-half * 0.84, half * 0.84), (top - 0.1, bottom + 0.1), (-half * 0.84, half * 0.84), gores)
    for half, y in ((31.6, -70), (31.6, -64)):
        for side in (-1, 1):
            slab(craft, (-half * 0.64, half * 0.64), (y, y + 1.4), (side * (half - 0.6), side * half), cord)
            slab(craft, (side * (half - 0.6), side * half), (y, y + 1.4), (-half * 0.64, half * 0.64), cord)
    craft.save()


for make in (fighter, bomber, transport_plane, jet_fighter, jet_bomber, helicopter, drone, balloon):
    make()
