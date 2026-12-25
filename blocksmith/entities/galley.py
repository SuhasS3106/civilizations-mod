import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft, round_bar
from hull import Strake, plank_side, plate
from materials import LINEN, MADDER, OAK, TARRED, beam, boards, grille, iron, lateen, linen, rope, shield

craft = Craft("galley", 1024)

timber = beam("timber", OAK, 2)
pale_timber = beam("pale_timber", OAK, 3)
dark_timber = beam("dark_timber", TARRED, 4)
painted_timber = beam("painted_timber", MADDER, 1)
spar = beam("spar", OAK, 4)
mast_wood = beam("mast_wood", OAK, 3, "y")
tarred_strake = boards("tarred_strake", TARRED, 3, "x", width=5, joint=44, nail=TARRED[5], butt=1)
oak_strake = boards("oak_strake", OAK, 2, "x", width=5, joint=44, butt=0)
pale_strake = boards("pale_strake", OAK, 3, "x", width=5, joint=44, butt=1)
deck_boards = boards("deck_boards", OAK, 4, "z", width=6, joint=46)
poop_boards = boards("poop_boards", OAK, 3, "z", width=5, joint=60)
panel = boards("panel", OAK, 3, "x", width=4, joint=60)
strap = iron("strap", 2)
bright = iron("bright", 3)
studded = iron("studded", 2, studs=4)
cord = rope()
awning = linen("awning", "z", seam=0, level=2, stripes=9)
red_shield = shield("red_shield", MADDER[1], LINEN[2])
pale_shield = shield("pale_shield", LINEN[1], OAK[1])

NODES = (-1, -0.93, -0.8, -0.56, -0.19, 0.19, 0.56, 0.8, 0.93, 1)
DECK = -24
LONG = {"fullness": 3.4, "taper": 0.85, "nodes": NODES}
STRAKES = (
    Strake(12, 21.6, 14, -176, 199, 6, tarred_strake, **LONG),
    Strake(1, 12, 24, -183, 204, 12, tarred_strake, **LONG),
    Strake(-10, 1, 30.5, -188, 208, 9, tarred_strake, **LONG),
    Strake(-20, -7.6, 34, -192, 212, 6, oak_strake, 3, **LONG),
    Strake(-30, -16, 35.4, -196, 216, 3.4, pale_strake, 7, **LONG),
)
RAIL = Strake(-32.4, -29.6, 36.6, -198, 218, 4.4, painted_timber, 7.4, **LONG)

for strake in STRAKES:
    plank_side(craft, "strake", strake, overlap=2.2 if strake.sheer else 0.4)
plank_side(craft, "rail", RAIL, overlap=0)

for start, end in ((-187, -62), (-62, 70), (70, 208)):
    plate(craft, STRAKES[4], DECK, start, end, 1.4, deck_boards)
for start, end in ((-173, 8), (8, 196)):
    plate(craft, STRAKES[0], 21, start, end, 1, tarred_strake)
craft.beam("keel", (0, 21.8, -176), (0, 21.8, 10), 3.2, 4.4, dark_timber)
craft.beam("keel", (0, 21.8, 9), (0, 21.8, 200), 3.2, 4.4, dark_timber)

craft.beam("stem", (0, 21, -174), (0, -10, -193), 7, 4.4, timber)
craft.chain("stem_head", [(0, -8, -192), (0, -30, -200), (0, -47, -199)], 6, 4.2, timber, overlap=1)
craft.box("body", (-2.6, -53, -203.4), (5.2, 6, 6), painted_timber)
craft.chain(
    "stern_post",
    [(0, 21, 198), (0, -14, 212), (0, -38, 220.4), (0, -56, 219.4), (0, -68, 210)],
    6,
    4.2,
    timber,
    overlap=1.2,
)
for side in (-1, 1):
    craft.beam("stern_fan", (side * 1.4, -62, 215), (side * 5.4, -77, 205), 3, 1.4, painted_timber)

craft.beam("ram_beam", (0, -4, -178), (0, -4, -212), 9, 8, dark_timber)
craft.beam("ram_brace", (0, -16, -190), (0, -7, -209), 4, 5, timber)
craft.beam("ram_sheath", (0, -4, -199), (0, -4, -214), 10, 9, studded)
craft.beam("ram_middle", (0, -4, -213), (0, -4, -224), 2.6, 9.6, bright)
for y in (-7.4, -0.6):
    craft.beam("ram_fin", (0, y, -213), (0, y, -222), 2.2, 7.4, bright)
craft.beam("ram_spine", (0, -4, -213), (0, -4, -221), 9, 2.4, strap)
for side in (-1, 1):
    craft.box("body", (side * 4.7 - 0.4, -30, -193), (0.8, 5, 5), red_shield)

OUT = 45.5
RAIL_Y = -31
OARS = tuple(-126 + 20 * index for index in range(13))
for side in (-1, 1):
    for start, end in ((-140, -48), (-48, 44), (44, 136)):
        craft.beam("outrigger", (side * OUT, RAIL_Y, start), (side * OUT, RAIL_Y, end), 3, 3.4, painted_timber)
    for z in (-139, -96, -56, -16, 24, 64, 104, 135):
        inner = RAIL.half_width_at(z) - 1
        craft.beam("bracket", (side * inner, RAIL_Y + 0.5, z), (side * (OUT - 1), RAIL_Y + 0.5, z), 2.4, 3, timber)
        craft.beam("knee", (side * (inner - 1.6), -20, z), (side * (OUT - 3), RAIL_Y + 1.6, z), 2, 2, timber)
    for index, z in enumerate(OARS):
        name = f"oar_{'l' if side < 0 else 'r'}{index + 1}"
        oar = craft.bone(name, "body", (side * OUT, RAIL_Y - 2.4, z), (0, 0, side * 30))
        left = -14 if side > 0 else -52
        craft.box(oar, (left, -0.8, -0.8), (66, 1.6, 1.6), spar)
        craft.box(oar, (side * 60 - 10, -2.6, -0.5), (20, 5.2, 1), pale_timber)
        craft.beam("thole", (side * OUT, RAIL_Y - 1, z + 2), (side * OUT, RAIL_Y - 5, z + 2), 1.2, 1.2, dark_timber)
    for index in range(7):
        z = -116 + 40 * index
        skin = red_shield if index % 2 else pale_shield
        craft.box("body", (side * (OUT + 2) - 0.5, RAIL_Y - 5.6, z - 5.5), (1, 11, 11), skin)


def lateen_rig(name, z, height, sail_length, foot, tilt, cloth):
    mast = craft.bone(f"mast_{name}", "body", (0, DECK, z))
    round_bar(craft, mast, 3.4, -height, 0.4, mast_wood, "y")
    craft.box(mast, (-4.4, -height - 1.4, -4.4), (8.8, 2.4, 8.8), dark_timber)
    craft.box(mast, (-5, -2, -5), (10, 2.4, 10), dark_timber)
    rig = craft.bone(f"sail_{name}", mast, (4.6, 0, 0), (0, tilt, 0))
    half = sail_length / 2
    rise = sail_length * 0.94
    front, back = foot, foot - rise
    slope = rise / sail_length

    def yard_at(run):
        return front - slope * (run + half)

    craft.beam("yard", (0, yard_at(-half - 8), -half - 8), (0, yard_at(2), 2), 3.4, 3, spar, rig)
    craft.beam("yard", (0, yard_at(-2), -2), (0, yard_at(half + 6), half + 6), 2.6, 2.4, spar, rig)
    width = sail_length / 6
    belly = [2.2 * math.sin(math.pi * step / 6) * 3 for step in range(7)]
    for step in range(6):
        start, end = -half + step * width, -half + (step + 1) * width
        top = yard_at(end) - 0.8
        run = math.hypot(width, belly[step + 1] - belly[step])
        turn = math.degrees(math.atan2(belly[step + 1] - belly[step], width))
        drop = slope * width
        depth = front - top
        skin = lateen(f"lateen_{name}", cloth.variant(step), drop).variant(step)
        craft.tilted(f"panel_{name}", rig, (belly[step], top, start), (0, turn, 0), (-0.4, 0, 0), (0.8, depth, run + 0.1), skin)
    craft.beam("leech", (0, back, half), (0, front, half), 1, 1, cord, rig)
    craft.beam("sheet", (0, front, half), (-4, DECK - 8 - DECK, half + 20), 0.9, 0.9, cord, rig)
    craft.beam("sling", (-4, -height + 6, 0), (0.6, yard_at(0) - 1, 0), 2, 2, cord, rig)
    reach = STRAKES[4].half_width_at(z + 16)
    for side in (-1, 1):
        for step in (8, 24):
            craft.beam("shroud", (side * (reach - 0.4), -31, z + step), (side * 1.6, DECK - height + 4, z + 1), 0.9, 0.9, cord)
    return mast


lateen_rig("main", 4, 116, 126, -34, 14, linen("main_cloth", "z", seam=0, level=2, stripes=10.5))
lateen_rig("fore", -112, 88, 92, -30, 14, linen("fore_cloth", "z", seam=0, level=2))

pennant = craft.bone("pennant", "mast_main", (0, -122, 0))
craft.beam("flag_pole", (0, -116, 0), (0, -131, 0), 1.2, 1.2, timber, "mast_main")
flag_line = [(0, 0, 0.4), (1.6, 0.8, 12), (-0.6, 2, 23), (1.4, 3, 34)]
for index, (start, end) in enumerate(zip(flag_line, flag_line[1:], strict=False)):
    height = 8 - 2.2 * index
    flag = linen(f"flag_{index}", "y", seam=0, level=2, stripes=height / 3)
    craft.beam("flag", start, end, height, 0.5, flag, pennant)

POOP = -30
craft.box("body", (-23, POOP, 142), (46, 1.6, 40), poop_boards)
craft.beam("poop_front", (-23, POOP + 3.6, 142.8), (23, POOP + 3.6, 142.8), 5, 1.4, panel)
craft.beam("poop_step", (-6, DECK - 1.6, 140), (6, DECK - 1.6, 140), 3, 4, timber)
ARCH = [(23, -31), (23.4, -48), (17, -59), (6, -64), (-6, -64), (-17, -59), (-23.4, -48), (-23, -31)]
for z in (145, 163, 181):
    craft.chain("hoop", [(x, y, z) for x, y in ARCH], 1.4, 1.6, pale_timber, overlap=0.3)
cover = [(x * 1.05, -31 + (y + 31) * 1.05, 163) for x, y in ARCH[1:-1]]
craft.chain("awning", cover, 0.8, 40, awning, overlap=0.2, stagger=0.1)
for side in (-1, 1):
    craft.beam("lantern", (side * 23.6, -48.6, 142.6), (side * 23.6, -44, 142.6), 0.8, 0.8, cord)
    craft.beam("awning_hem", (side * 24.5, -47.6, 143.4), (side * 24.5, -47.6, 182.6), 2.4, 1.1, painted_timber)

for name, side in (("rudder_l", -1), ("rudder_r", 1)):
    rudder = craft.bone(name, "body", (side * 23, -31, 184), (24, 0, side * -6))
    craft.box(rudder, (-1.2, -16, -1.2), (2.4, 40, 2.4), spar)
    craft.box(rudder, (-0.8, 20, -2), (1.6, 24, 9), pale_timber)
    craft.beam("tiller", (0, -14, 0), (side * -12, -15, -5), 1.6, 1.6, timber, rudder)
    craft.beam("rudder_beam", (side * 12, -31.6, 183), (side * 25, -31.6, 183), 3, 3, dark_timber)

craft.box("body", (-7, DECK - 0.7, 46), (14, 1, 20), grille("hatch"))
craft.box("body", (-6, DECK - 0.7, -60), (12, 1, 16), grille("hatch"))

craft.save()
