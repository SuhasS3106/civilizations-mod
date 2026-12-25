import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft, disc_wheel, round_bar
from materials import OAK, TARRED, beam, boards, disc, hide, iron, rope, tyred

craft = Craft("ram", 512)

timber = beam("timber", OAK, 2)
pale_timber = beam("pale_timber", OAK, 3)
dark_timber = beam("dark_timber", TARRED, 4)
bark = beam("bark", OAK, 3, "z")
side_boards = boards("side_boards", OAK, 3, "x", width=3)
roof_boards = boards("roof_boards", TARRED, 4, "x", width=5)
strap = iron("strap", 2)
studded = iron("studded", 2, studs=4)
head_iron = iron("head", 3)
cord = rope()
wheel_face = disc("wheel_face", boards("wheel_boards", OAK, 3, "y", width=5))
wheel_skins = (iron("hub", 2), wheel_face, tyred("felloe", OAK, 2))

SILL_X = 14
POST_X = 15.5
RIDGE = -46.5
EAVE_X = 22.4
EAVE = -31.8
LOG_Y = -23
ROPE_TOP = -41.5
WHEEL_RADIUS = 9
HORN = (
    ((7.6, -5.6, -32), (8.2, -6.2, -26.5), 3),
    ((8.2, -6.6, -27), (8.7, -0.5, -23.5), 2.8),
    ((8.7, -1.2, -23.8), (9.1, 4, -28), 2.5),
    ((9.1, 3.6, -27.4), (9.6, 2.6, -33.5), 2.1),
)

for side in (-1, 1):
    craft.beam("sill", (side * SILL_X, -14, -37), (side * SILL_X, -14, 37), 5, 4, timber)
    craft.beam("plate", (side * POST_X, -33.8, -37.4), (side * POST_X, -33.8, 37.4), 2.6, 2.8, timber)
    craft.beam("side_wall", (side * 17, -18.5, -36), (side * 17, -18.5, 36), 6, 1, side_boards)
    for z in (-34, 0, 34):
        craft.beam("post", (side * POST_X, -12, z), (side * POST_X, -33, z), 3, 2.6, pale_timber)
        craft.beam("post_shoe", (side * 16.6, -14, z - 2.8), (side * 16.6, -14, z + 2.8), 3.4, 1.6, studded)
    for foot, top in ((-31, -20), (31, 20), (-3, -14), (3, 14)):
        craft.beam("brace", (side * 15.4, -16, foot), (side * 15.4, -33, top), 1.8, 1.8, timber)

for z in (-35, 35):
    craft.beam("cross_beam", (-13, -13.6, z), (13, -13.6, z), 4, 3.6, timber)
    craft.beam("tie_beam", (-14.2, -34.2, z), (14.2, -34.2, z), 2.6, 3.2, timber)
    craft.beam("king_post", (0, -35.4, z), (0, -44.5, z), 2.2, 2.2, pale_timber)
craft.beam("ridge", (0, RIDGE + 1, -38.6), (0, RIDGE + 1, 38.6), 3, 2.6, dark_timber)

for z in (-24, 24):
    craft.beam("axle", (-19, -9, z), (19, -9, z), 3, 3, dark_timber)

for side in (-1, 1):
    top, low = (0, RIDGE, 0), (side * EAVE_X, EAVE, 0)
    for z in (-35.2, 35.2):
        craft.beam("rafter", (side * 1, RIDGE + 2.4, z), (side * 21, EAVE + 0.8, z), 2, 2.4, pale_timber)
    craft.beam("roof", top, low, 1, 76, roof_boards)
    for index, (z, width, reach, skin) in enumerate(
        (
            (-28.5, 20, 1.03, hide("hide", 3, 0)),
            (-10, 21, 0.97, hide("hide", 2, 0).variant(2)),
            (9.5, 22, 1.04, hide("hide", 3, 0).variant(4)),
            (28.5, 20, 0.99, hide("hide", 1, 0).variant(3)),
        )
    ):
        end = (low[0] * reach, RIDGE + (EAVE - RIDGE) * reach, z)
        craft.beam("hide", (0, RIDGE, z), end, 0.8, width, skin, lift=0.6 + 0.35 * (index % 2))
    for z in (-38, -19, 0, 19, 38):
        end = (low[0] * 0.9, RIDGE + (EAVE - RIDGE) * 0.9, z * 0.99)
        craft.beam("lashing", (0, RIDGE, z * 0.99), end, 0.8, 0.9, cord, lift=1.3)
craft.beam("ridge_cap", (0, RIDGE - 1, -39), (0, RIDGE - 1, 39), 1.2, 4.4, hide("cap", 1))

for axle, z in (("f", -24), ("b", 24)):
    for side, x in (("l", -19.5), ("r", 19.5)):
        disc_wheel(craft, f"wheel_{axle}{side}", (x, -WHEEL_RADIUS, z), WHEEL_RADIUS, 4, 12, wheel_skins)

log = craft.bone("log", "body", (0, LOG_Y, 0))
round_bar(craft, log, 5, -28, 38, bark)
for z in (-20, -5, 10, 25):
    round_bar(craft, log, 5.4, z, z + 2.5, strap)
round_bar(craft, log, 6, -34, -27, studded)
craft.box(log, (-4, -4, -37), (8, 8, 3.2), head_iron)
craft.box(log, (-2.75, -2.75, -40), (5.5, 5.5, 3.2), iron("nose", 4))
for side in (-1, 1):
    craft.beam("horn", (side * 4, -4.6, -31.5), (side * 7.6, -5.6, -31), 3, 3, head_iron, log)
    for index, (start, end, thick) in enumerate(HORN):
        points = [(side * x, y, z) for x, y, z in (start, end)]
        craft.beam("horn", *points, thick, thick - 0.2 * (index % 2), head_iron, log)
    for z in (-14, 18):
        craft.beam("handle", (side * 3, 1, z), (side * 10, 1, z), 1.4, 1.4, pale_timber, log)

for end, z in (("f", -18.8), ("b", 26.2)):
    craft.beam("rope_bar", (-9, ROPE_TOP, z), (9, ROPE_TOP, z), 2.2, 2.2, timber)
    for side, x in (("l", -5.9), ("r", 5.9)):
        line = craft.bone(f"rope_{end}{side}", "body", (x, ROPE_TOP, z))
        craft.box(line, (-0.6, -1.6, -0.7), (1.2, LOG_Y - ROPE_TOP + 3, 1.4), cord)

craft.save()
