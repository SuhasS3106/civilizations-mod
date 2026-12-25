import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft, round_bar, spoked_wheel
from materials import LINEN, OAK, TARRED, beam, boards, hide, iron, rope, stone, tyred

craft = Craft("catapult", 512)

timber = beam("timber", OAK, 2)
pale_timber = beam("pale_timber", OAK, 3)
dark_timber = beam("dark_timber", TARRED, 4)
arm_wood = beam("arm_wood", OAK, 4, "z")
deck = boards("deck", OAK, 3, "x", width=4)
strap = iron("strap", 2)
studded = iron("studded", 2, studs=4)
bright = iron("bright", 3)
cord = rope()
wheel_skins = (iron("hub", 1), beam("spoke", OAK, 4, "y"), tyred("felloe", OAK, 2))

SILL_X = 13.5
WHEEL_RADIUS = 9
ARM_PIVOT = (0, -19.5, -2)
ARM_REST = 7
WINCH = (0, -15.5, 34)

for side in (-1, 1):
    x = side * SILL_X
    craft.beam("sill", (x, -14.5, -38), (x, -14.5, 38), 6, 5, timber)
    craft.beam("post", (x, -16, -9.5), (x, -43.6, -9.5), 5, 4.4, pale_timber)
    craft.beam("front_brace", (x, -16.5, -31), (x, -39, -11), 3.4, 3, timber)
    craft.beam("back_brace", (x, -16.5, 8), (x, -35, -8), 3, 2.6, timber)
    craft.beam("gusset", (side * 16, -16, -14), (side * 16, -16, -5), 7, 1, studded)
    craft.beam("post_band", (side * 15.95, -38.6, -12.4), (side * 15.95, -38.6, -6.6), 3, 0.9, studded)
    craft.beam("sill_cap", (side * 16.1, -14.5, 32), (side * 16.1, -14.5, 36.5), 4.4, 0.8, studded)
    craft.beam("cheek", (side * 13.6, -19.5, -6.6), (side * 13.6, -19.5, 3), 5.6, 5.6, dark_timber)
    washer = craft.bone(f"washer_{'l' if side < 0 else 'r'}", "body", (side * 17, *ARM_PIVOT[1:]))
    craft.box(washer, (-0.7, -3, -3), (1.4, 6, 6), strap)
    craft.tilted("washer_turn", washer, (0, 0, 0), (45, 0, 0), (-0.95, -2.6, -2.6), (1.9, 5.2, 5.2), bright)
    craft.tilted("washer_key", washer, (0, 0, 0), (20, 0, 0), (-1.3, -4.4, -0.7), (2.6, 8.8, 1.4), strap)

craft.beam("cross_front", (-17, -14.5, -35), (17, -14.5, -35), 4.6, 4.6, timber)
craft.beam("cross_middle", (-12, -13.6, 11), (12, -13.6, 11), 4, 4, timber)
craft.beam("cross_back", (-12, -14, 28), (12, -14, 28), 3.6, 3.6, timber)
craft.beam("deck", (-11, -16.6, -22), (11, -16.6, -22), 1.2, 21, deck)
craft.beam("lintel", (-18, -44, -9.5), (18, -44, -9.5), 5.4, 5.2, pale_timber)
for x in (-13.5, 13.5):
    craft.beam("lintel_band", (x - 2, -44, -9.5), (x + 2, -44, -9.5), 6, 5.8, strap)
craft.beam("pad", (-8, -43.6, -6.6), (8, -43.6, -6.6), 6.6, 3, hide("pad", 2))
craft.beam("pad_back", (-7.6, -44.1, -9.5), (7.6, -44.1, -9.5), 6.8, 6.6, hide("pad", 1))
for x in (-6, 0, 6):
    craft.beam("pad_rope", (x - 0.7, -43.9, -8.2), (x + 0.7, -43.9, -8.2), 7.6, 6.8, cord)

skein = craft.bone("skein", "body", ARM_PIVOT)
round_bar(craft, skein, 3.4, -11.5, 11.5, cord, "x")
for turn in (28, 62):
    half = 10 + turn / 100
    craft.tilted("skein_turn", skein, (0, 0, 0), (turn, 0, 0), (-half, -2.6, -2.6), (2 * half, 5.2, 5.2), cord)

arm = craft.bone("arm", "body", ARM_PIVOT, (ARM_REST, 0, 0))
craft.box(arm, (-2.5, -2.5, -5), (5, 5, 20), arm_wood)
craft.box(arm, (-2, -2, 15), (4, 4, 15), arm_wood)
for z, half in ((-4, 2.9), (4.6, 2.9), (13.4, 2.9), (22, 2.4)):
    craft.box(arm, (-half, -half, z), (2 * half, 2 * half, 2), cord if z > 5 else strap)
spoon = beam("spoon", OAK, 3, "z")
craft.box(arm, (-5.5, -1.4, 29), (11, 2.4, 11.2), spoon)
craft.box(arm, (-4, -2.6, 28), (8, 3.2, 1.8), spoon)
for x in (-6.4, 5):
    craft.box(arm, (x, -4.4, 29.4), (1.4, 4.6, 10.6), spoon)
craft.box(arm, (-5, -4.4, 39), (10, 4.6, 1.4), spoon)
craft.box(arm, (-5, -4.2, 28.7), (10, 1.8, 1.2), spoon)
craft.box(arm, (-1.2, 1, 27), (2.4, 1.8, 3.2), strap)

shot = craft.bone("stone", arm, (0, -5, 34.4))
rock = stone()
for size in ((8.4, 5.4, 5.8), (5.6, 8.4, 5.2), (5.2, 5.8, 8.4), (7, 7.2, 7.1)):
    craft.box(shot, tuple(-value / 2 for value in size), size, rock)

winch = craft.bone("winch", "body", WINCH)
round_bar(craft, winch, 2.2, -12, 12, dark_timber, "x")
round_bar(craft, winch, 3.1, -5, 5, cord, "x")
for side in (-1, 1):
    craft.box(winch, (side * 17.5 - 2, -1, -1), (4, 2, 2), strap)
    for turn in (0, 90):
        half = 0.7 + turn / 900
        origin, size = (-half, -5.8, -0.7), (2 * half, 11.6, 1.4)
        craft.tilted("winch_bar", winch, (side * 18.3, 0, 0), (turn + 20, 0, 0), origin, size, pale_timber)

for side in (-1, 1):
    craft.beam("winch_block", (side * 13.5, -16.5, 31), (side * 13.5, -16.5, 37), 5, 3.6, dark_timber)

for axle, z in (("f", -25), ("b", 19)):
    craft.beam("axle", (-19, -9, z), (19, -9, z), 3.2, 3.2, dark_timber)
    for side, x in (("l", -20), ("r", 20)):
        spoked_wheel(craft, f"wheel_{axle}{side}", (x, -WHEEL_RADIUS, z), WHEEL_RADIUS, 3.4, 8, 12, wheel_skins)

pile = craft.bone("pile", "body", (0, -17.2, -24))
for x, y, z, size in ((-6, -2.6, 2, 5.2), (0.5, -2.8, -3, 5.6), (6.5, -2.4, 2.4, 4.8), (0.2, -6.6, 0.6, 4.6)):
    craft.tilted("pile_stone", pile, (x, y, z), (12 * x, 20 + 9 * z, 8), (-size / 2,) * 3, (size,) * 3, rock)

craft.save()
