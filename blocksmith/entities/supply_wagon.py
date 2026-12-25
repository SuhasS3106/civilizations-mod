import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft, spoked_wheel
from materials import OAK, TARRED, beam, boards, iron, linen, rope, staves, tyred

craft = Craft("supply_wagon", 512)

timber = beam("timber", OAK, 2)
pale_timber = beam("pale_timber", OAK, 3)
dark_timber = beam("dark_timber", TARRED, 4)
side_boards = boards("side_boards", OAK, 3, "x", width=4, joint=60)
floor_boards = boards("floor_boards", OAK, 2, "z", width=5)
strap = iron("strap", 2)
studded = iron("studded", 2, studs=4)
cord = rope()
seat_boards = boards("seat_boards", OAK, 3, "x", width=3)
canvas = linen("canvas", "z", seam=0, level=2)
sack = linen("sack", "x", seam=0, level=1)
pail = staves("pail", 4, (0.3,))
cask = staves("cask", 4, (0.08, 0.3, 0.7, 0.92))
wheel_skins = (iron("hub", 1), beam("spoke", OAK, 4, "y"), tyred("felloe", OAK, 2))

FRONT = -17
REAR = 32
BED = -14
SIDE_FOOT = (12.6, -15)
SIDE_TOP = (14.6, -24)
ARCH = [(14.8, -23), (15.2, -32), (11.6, -39.6), (4.6, -43.8)]
ARCH = ARCH + [(-x, y) for x, y in reversed(ARCH)]


def arch(name, scale, z, height, width, skin):
    points = [(x * scale, -23 + (y + 23) * scale, z) for x, y in ARCH]
    craft.chain(name, points, height, width, skin, down=(0, 1, 0.0001), overlap=0.25, stagger=0.08)


for side in (-1, 1):
    foot, top = SIDE_FOOT, SIDE_TOP
    middle = [(a + b) / 2 for a, b in zip(foot, top, strict=True)]
    lean = math.degrees(math.atan2(top[0] - foot[0], foot[1] - top[1]))
    length = REAR - FRONT - 2
    centre = (side * middle[0], middle[1], (FRONT + REAR) / 2)
    panel = craft.bone(craft.label("side"), "body", centre, (0, side * -90, 0))
    leaning = craft.bone(craft.label("side_lean"), panel, (0, 0, 0), (lean, 0, 0))
    craft.box(leaning, (-length / 2, -4.7, -0.6), (length, 9.4, 1.2), side_boards)
    craft.box(leaning, (-length / 2 - 0.4, -5.6, -1), (length + 0.8, 1.6, 2), timber)
    for z in (-21, -7, 7, 21):
        craft.box(leaning, (z - 1, -5.2, -1.6), (2, 10.6, 1.2), pale_timber)
    craft.beam("bed_rail", (side * 11.6, BED + 0.8, FRONT), (side * 11.6, BED + 0.8, REAR - 0.6), 3, 2.4, timber)

craft.box("body", (-11, BED - 1, FRONT + 0.5), (22, 1.4, REAR - FRONT - 1.5), floor_boards)
craft.beam("tail", (-13.2, -19.4, REAR - 1.4), (13.2, -19.4, REAR - 1.4), 9, 1.2, side_boards)
craft.beam("front_board", (-13.2, -19.8, FRONT + 1.6), (13.2, -19.8, FRONT + 1.6), 9.6, 1.2, side_boards)
for x in (-8, 8):
    craft.beam("tail_strap", (x, -14.4, REAR - 0.6), (x, -24.2, REAR - 0.6), 0.8, 2, studded, down=(0, 0, 1))
craft.beam("seat", (-12, -23.4, FRONT - 0.6), (12, -23.4, FRONT - 0.6), 1.4, 5.4, seat_boards)
for x in (-9, 9):
    craft.beam("seat_leg", (x, -13, FRONT + 0.4), (x, -23, FRONT - 1.6), 1.6, 1.6, pale_timber)
craft.beam("foot_board", (-10, -13.6, FRONT - 2), (10, -13.6, FRONT - 2), 1.2, 4.4, seat_boards)

for index, (start, end) in enumerate(((-15.4, 0.6), (0.2, 15.8), (15.4, 31.4))):
    scale = 1 + 0.018 * (index % 2)
    arch("canvas", scale, (start + end) / 2, 0.9, end - start, canvas)
for z in (-15.5, 31.3):
    arch("hoop", 1.032, z, 1.5, 1.2, pale_timber)

for side in (-1, 1):
    for z in (0.4, 15.6):
        craft.beam("tie", (side * 15.8, -33, z), (side * 15.4, -21, z), 0.8, 0.9, cord)


def barrel(name, x, y, z, radius, height, turn=0):
    keg = craft.bone(name, "body", (x, y, z), (0, turn, 0))
    slim = radius * 0.72
    craft.box(keg, (-radius, -height + 0.6, -slim), (2 * radius, height - 1.2, 2 * slim), cask)
    craft.box(keg, (-slim, -height + 0.7, -radius), (2 * slim, height - 1.4, 2 * radius), cask)
    craft.box(keg, (-slim - 0.3, -height, -slim - 0.3), (2 * slim + 0.6, height, 2 * slim + 0.6), cask)


def bag(x, y, z, size, turn):
    name = craft.label("sack")
    craft.bone(name, "body", (x, y, z), (0, turn, 0))
    width, height, depth = size
    craft.box(name, (-width / 2, -height, -depth / 2), size, sack)
    craft.box(name, (-width / 2 + 0.8, -height - 1, -depth / 2 + 0.8), (width - 1.6, 2, depth - 1.6), sack)
    craft.box(name, (-1.2, -height - 2.6, -1.2), (2.4, 2, 2.4), cord)


LOAD = BED - 1
barrel("barrel_left", -6.4, LOAD, 24.4, 4.4, 13)
barrel("barrel_right", 5.6, LOAD, 24, 4.4, 13, 20)
barrel("barrel_front", 6.6, LOAD, -8.6, 4, 11.6, 12)
bag(-5.6, LOAD, -8.4, (9, 9, 8), 8)
bag(-5.2, LOAD - 9.6, -8, (7.6, 6.4, 6.6), -14)
bag(0, LOAD, 13, (17, 10, 9), 3)
bag(-1, LOAD - 13.4, 24.6, (9, 5.4, 6.6), 24)

craft.beam("reach", (0, -10.6, -9), (0, -10.6, 20), 2.4, 2.4, dark_timber)
for z, width in ((-8, 11), (20, 13)):
    craft.beam("bolster", (-width, -11.8, z), (width, -11.8, z), 2.6, 4, timber)
for name, z, radius, segments in (("f", -8, 7, 10), ("b", 20, 9, 12)):
    craft.beam("axle", (-15.6, -radius, z), (15.6, -radius, z), 2.6, 2.8, dark_timber)
    craft.beam("stanchion", (-6, -radius, z), (-6, -11, z), 2.2, 2.2, timber)
    craft.beam("stanchion", (6, -radius, z), (6, -11, z), 2.2, 2.2, timber)
    for side, x in (("l", -17.2), ("r", 17.2)):
        spoked_wheel(craft, f"wheel_{name}{side}", (x, -radius, z), radius, 3, 8, segments, wheel_skins)

craft.beam("drawbar", (0, -9.6, -6), (0, -11, -31.8), 2.4, 2.6, pale_timber)
for side in (-1, 1):
    craft.beam("hound", (side * 6, -8.8, -7), (side * 0.8, -10.2, -20), 1.8, 1.8, timber)
    craft.beam("trace", (side * 6.6, -10.8, -26.4), (side * 6.6, -10.8, -24.4), 2.2, 0.9, strap)
craft.beam("swingle", (-7.6, -11.4, -25.4), (7.6, -11.4, -25.4), 1.8, 1.8, pale_timber)
craft.beam("drawbar_band", (0, -10.6, -24.6), (0, -10.68, -26.2), 3, 3.2, strap)
craft.beam("drawbar_tip", (0, -10.86, -29.4), (0, -10.98, -31.9), 2.9, 3.1, strap)

bucket = craft.bone("bucket", "body", (6, -10.4, 29))
craft.box(bucket, (-2.4, 1.6, -2.4), (4.8, 4.8, 4.8), pail)
for x in (-2.3, 1.7):
    craft.box(bucket, (x, -1.4, -0.3), (0.6, 3.4, 0.6), cord)
craft.beam("bucket_bar", (3, -11.6, 29), (9, -11.6, 29), 1.2, 1.2, timber)

craft.save()
