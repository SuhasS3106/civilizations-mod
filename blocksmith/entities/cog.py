import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft, round_bar
from hull import Strake, plank_side, plate
from materials import OAK, TARRED, beam, boards, grille, iron, linen, rope

craft = Craft("cog", 1024)

timber = beam("timber", OAK, 2)
pale_timber = beam("pale_timber", OAK, 3)
dark_timber = beam("dark_timber", TARRED, 4)
spar = beam("spar", OAK, 4)
mast_wood = beam("mast_wood", OAK, 3, "y")
tarred_strake = boards("tarred_strake", TARRED, 3, "x", width=5, joint=40, nail=TARRED[5], butt=1)
oak_strake = boards("oak_strake", OAK, 2, "x", width=5, joint=40, butt=0)
pale_strake = boards("pale_strake", OAK, 3, "x", width=5, joint=40, butt=1)
deck_boards = boards("deck_boards", OAK, 4, "z", width=6, joint=46)
castle_boards = boards("castle_boards", OAK, 3, "x", width=4, joint=36)
castle_floor = boards("castle_floor", OAK, 4, "z", width=6, joint=70)
rudder_boards = boards("rudder_boards", OAK, 2, "y", width=4, joint=90)
strap = iron("strap", 2)
studded = iron("studded", 2, studs=4)
cord = rope()
sailcloth = linen("sailcloth", "z", seam=0, level=2, stripes=11)

NODES = (-1, -0.92, -0.76, -0.45, 0.45, 0.76, 0.92, 1)
DECK = -24
STRAKES = (
    Strake(13, 22.4, 18, -78, 80, 6, tarred_strake, taper=0.9),
    Strake(3, 13, 28, -83, 83, 12, tarred_strake, taper=0.85),
    Strake(-7, 3, 34, -88, 86, 8, tarred_strake, taper=0.8),
    Strake(-17, -7, 37, -93, 89, 5, oak_strake, 1.4),
    Strake(-27, -17, 38, -98, 92, 4, pale_strake, 4),
    Strake(-36, -25.6, 38.8, -102, 95, 3, oak_strake, 6.4),
)
RAIL = Strake(-38.6, -36, 39.9, -103.4, 96.4, 5, timber, 6.8)

for strake in STRAKES:
    plank_side(craft, "strake", strake, NODES, overlap=2.2 if strake.sheer else 0.4)
plank_side(craft, "rail", RAIL, NODES, overlap=0)

plate(craft, STRAKES[4], DECK, -92, 87, 1.6, deck_boards)
plate(craft, STRAKES[0], 21.9, -76, 78, 1, tarred_strake)

craft.beam("keel", (0, 22.4, -77), (0, 22.4, 82), 3.2, 4.6, dark_timber)
craft.beam("stem", (0, 22.4, -75), (0, -50, -108), 6.4, 4.4, timber)
craft.beam("stern_post", (0, 22.6, 80.6), (0, -44.4, 98), 7, 4.4, timber)
for y, z in ((14, -79), (-4, -87.2), (-22, -95.3), (-38, -102.5)):
    craft.beam("stem_strap", (0, y, z - 1.6), (0, y - 2.2, z - 2.6), 7.4, 5.2, strap)

for side in (-1, 1):
    for z in (-52, -18, 18, 50):
        reach = STRAKES[4].half_width_at(z)
        craft.beam("beam_end", (side * (reach - 3), -20.4, z), (side * min(40, reach + 2.2), -20.4, z), 4, 4, dark_timber)
    for z in (-70, -36, 0, 36):
        reach = STRAKES[5].half_width_at(z)
        craft.beam("rib", (side * (reach - 3.4), DECK, z), (side * (reach - 3.4), -37, z), 2.4, 2.4, timber)

craft.box("body", (-11, DECK - 0.6, 16), (22, 1, 22), grille("hatch"))
craft.beam("mast_step", (-7, DECK - 1, -8), (7, DECK - 1, -8), 2.4, 14, dark_timber)

mast = craft.bone("mast", "body", (0, DECK, -8))
round_bar(craft, mast, 4, -86, 0.4, mast_wood, "y")
round_bar(craft, mast, 3.2, -140, -86, mast_wood, "y")
for y in (-14, -40, -66, -88):
    round_bar(craft, mast, 4.5, y, y + 2, cord if y > -80 else strap, "y")

TUB = -128
craft.box(mast, (-8, TUB, -8), (16, 1.6, 16), timber)
for side in (-1, 1):
    craft.box(mast, (side * 8.6 - 0.8, TUB - 7, -9.4), (1.6, 8.8, 18.8), boards("tub_side", OAK, 3, "y", width=4))
    craft.box(mast, (-7.8, TUB - 6.9, side * 8.6 - 0.8), (15.6, 8.6, 1.6), boards("tub_end", OAK, 3, "y", width=4))
    craft.box(mast, (side * 9 - 1.1, TUB - 8.2, -10.2), (2.2, 1.4, 20.4), dark_timber)
    craft.box(mast, (-7.9, TUB - 8.1, side * 9 - 1.1), (15.8, 1.4, 2.2), dark_timber)

pennant = craft.bone("pennant", mast, (0, -139, -3))
flag_line = [(0, 0, 0), (1.6, 0.8, -11), (-0.6, 2, -22), (1.4, 3, -33)]
for index, (start, end) in enumerate(zip(flag_line, flag_line[1:], strict=False)):
    height = 9 - 2.4 * index
    cloth = linen(f"flag_{index}", "y", seam=0, level=2, stripes=height / 3)
    craft.beam("flag", start, end, height, 0.5, cloth, pennant)

YARD = -108
yard = craft.bone("yard", mast, (0, YARD, -7))
craft.beam("yard_middle", (-17, 0, 0), (17, 0, 0), 4.4, 4.4, spar, yard)
for side in (-1, 1):
    craft.beam("yard_arm", (side * 16, 0, 0), (side * 39.8, -0.4, 0), 3.2, 3.2, spar, yard)
    craft.beam("lift", (side * 34, -1, 0), (side * 2, -18, 5), 0.8, 0.8, cord, yard)
for x in (-32, -20, -8, 8, 20, 32):
    craft.beam("gasket", (x - 0.7, 0.3, -0.2), (x + 0.7, 0.3, -0.2), 5.4, 5.2, cord, yard)

sail = craft.bone("sail", yard, (0, 2, -1.6))
billow = [(0, 0, 0), (0, 11, -5.4), (0, 23, -9), (0, 35.4, -10.4), (0, 48, -9), (0, 60, -5), (0, 69, 0)]
craft.chain("sail_panel", billow, 0.8, 76.8, sailcloth, sail, (0, 0, 1), overlap=0.1, stagger=0.06)
craft.beam("bolt_rope", (-38.4, 69, 0), (38.4, 69, 0), 1.4, 1.4, cord, sail)
for side in (-1, 1):
    craft.beam("sheet", (side * 38, 69, 0), (side * 36, 96, 34), 0.8, 0.8, cord, sail)

for side in (-1, 1):
    for z in (2, 13, 24):
        craft.beam("shroud", (side * 37, -37, z), (side * 1.6, -149, -6.5), 1, 1, cord)
        craft.beam("deadeye", (side * 38.4, -35.6, z), (side * 37.2, -41, z - 0.3), 2.2, 2.2, dark_timber)
craft.beam("fore_stay", (0, -47, -104), (0, -151, -11), 1, 1, cord)
craft.beam("back_stay", (0, -151, -5), (0, -75, 107), 1, 1, cord)

FLOOR = -60
AFT, FORE = 110, 60
craft.box("body", (-26, FLOOR, FORE), (52, 2, AFT - FORE), castle_floor)
for z in (FORE + 1.6, 85, AFT - 2.6):
    craft.beam("castle_beam", (-27, FLOOR + 3.4, z), (27, FLOOR + 3.4, z), 3.2, 3.4, timber)
for side in (-1, 1):
    craft.beam("castle_post", (side * 24.4, -38, 61.6), (side * 24.4, FLOOR + 3, 61.6), 3, 3, pale_timber)
    craft.beam("castle_post", (side * 17, -41, 80), (side * 23, FLOOR + 3, 85), 3, 3, pale_timber)
    craft.beam("castle_brace", (side * 5, -42, 95), (side * 22, FLOOR + 3, AFT - 3), 3, 3, pale_timber)
    craft.beam("castle_side", (side * 26, FLOOR - 4, FORE + 0.2), (side * 26, FLOOR - 4, AFT - 0.2), 9, 1.8, castle_boards)
    craft.beam("castle_front", (side * 9, FLOOR - 4, FORE + 0.9), (side * 25, FLOOR - 4, FORE + 0.9), 8.8, 1.8, castle_boards)
    for z in (FORE + 4.4, FORE + 18, FORE + 32, AFT - 4.4):
        craft.beam("merlon", (side * 26, FLOOR - 11, z - 4), (side * 26, FLOOR - 11, z + 4), 5.4, 1.7, castle_boards)
    craft.beam("castle_sill", (side * 26.2, FLOOR + 0.6, FORE - 0.6), (side * 26.2, FLOOR + 0.6, AFT + 0.6), 2.4, 2.8, dark_timber)
    craft.beam("merlon", (side * 17, FLOOR - 11, FORE + 0.9), (side * 25, FLOOR - 11, FORE + 0.9), 5.4, 1.6, castle_boards)
    craft.beam("merlon", (side * 17 - 4, FLOOR - 11, AFT - 0.9), (side * 17 + 4, FLOOR - 11, AFT - 0.9), 5.4, 1.6, castle_boards)
    craft.beam("ladder_rail", (side * 5.4, DECK, 51), (side * 5.4, FLOOR - 3, 59.2), 1.8, 1.8, pale_timber)
craft.beam("castle_back", (-25, FLOOR - 4, AFT - 0.9), (25, FLOOR - 4, AFT - 0.9), 8.8, 1.7, castle_boards)
craft.beam("merlon", (-4, FLOOR - 11, AFT - 0.9), (4, FLOOR - 11, AFT - 0.9), 5.4, 1.6, castle_boards)
for step in range(5):
    y = DECK - 6 - step * 6.6
    craft.beam("ladder_rung", (-5, y, 51 + (DECK - y) * 0.21), (5, y, 51 + (DECK - y) * 0.21), 1.2, 1.4, timber)

LEAN = -math.degrees(math.atan2(17.4, 67.4))
hinge = craft.bone("rudder_hinge", "body", (0, 21, 83.2), (LEAN, 0, 0))
rudder = craft.bone("rudder", hinge, (0, 0, 0))
craft.box(rudder, (-1.3, -46, 0.4), (2.6, 46, 12), rudder_boards)
craft.box(rudder, (-1.2, -71, 0.4), (2.4, 25.2, 5), pale_timber)
for y in (-8, -24, -42):
    craft.box(rudder, (-1.7, y, -3), (3.4, 2.4, 13), studded)
craft.beam("tiller", (0, -69, 4), (0, -70.6, -30), 2, 2, pale_timber, rudder)

craft.save()
