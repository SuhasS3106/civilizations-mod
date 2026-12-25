import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import Craft
from materials import OAK, TARRED, beam, grille, iron, plank, ring

craft = Craft("gate", 512)

WIDTH = 40
HEIGHT = 96
BACK = 8
PLANK = 8
STRAPS = (-84, -52, -16)

planks = [plank(f"plank_{level}", OAK, level, "y").variant(index) for index, level in enumerate((3, 2, 3, 2, 3))]
frame_wood = beam("frame_wood", OAK, 2)
brace_wood = beam("brace_wood", TARRED, 4)
strap = iron("strap", 2)
edge = iron("edge", 1, studs=8)
bolt = iron("bolt", 4)
pin = iron("pin", 1)

for wing_name, side in (("wing_left", 1), ("wing_right", -1)):
    wing = craft.bone(wing_name, "body", (-side * WIDTH, 0, BACK))

    def slab(x, y, z, size, skin):
        left = x if side > 0 else -x - size[0]
        craft.box(wing, (left, y, z), size, skin)

    def bar(name, start, end, height, width, skin):
        ends = [(side * x, y, z) for x, y, z in (start, end)]
        craft.beam(name, *ends, height, width, skin, wing)

    for index, skin in enumerate(planks):
        depth = 9.6 - 0.7 * (index % 2)
        slab(index * PLANK, -HEIGHT, -4 - depth, (PLANK, HEIGHT, depth), skin)

    for y in (-HEIGHT + 0.06, -5.06):
        slab(0.05, y, -14.2, (WIDTH - 0.1, 5, 1.2), edge)
    slab(WIDTH - 3, -91, -14, (2.95, 86, 1), strap)

    for y in STRAPS:
        slab(0.1, y - 3, -15, (28, 6, 1.6), strap)
        slab(27, y - 2, -14.9, (7, 4, 1.5), strap)
        craft.tilted("strap_tip", wing, (side * 34, y, -14.1), (0, 0, 45), (-2.2, -2.2, -0.7), (4.4, 4.4, 1.4), strap)
        for x in (3, 10, 17, 24):
            slab(x, y - 1, -16, (2, 2, 1.4), bolt)
        slab(0.06, y - 5, -4.1, (4, 10, 4.1), pin)

    slab(11, -74, -14.6, (14, 12, 1.4), grille("grille"))
    for x, y in ((6, -70), (30, -70), (6, -36), (17, -36)):
        slab(x, y, -14.7, (2, 2, 1.4), bolt)

    slab(28.5, -42, -14.6, (6, 6, 1.4), strap)
    craft.tilted("pull_ring", wing, (side * 31.5, -39, -14.6), (-3, 0, 0), (-4.5, -0.8, -0.9), (9, 9, 0.7), ring("ring", 1.8))

    slab(0.02, -95.95, -4.05, (6, 95.9, 2.8), frame_wood)
    slab(WIDTH - 6, -95.9, -4.05, (5.95, 95.8, 2.8), frame_wood)
    for y in (-94, -52, -8):
        slab(5.9, y, -4.05, (WIDTH - 11.8, 7, 2.6), frame_wood)
    bar("brace", (7, -9, -3), (34, -45, -3), 5, 1.8, brace_wood)
    bar("brace", (7, -53, -3), (34, -87, -3), 5, 1.8, brace_wood)
    slab(24, -54, -2, (4, 11, 2), strap)
    slab(8, -54, -2, (4, 11, 2), strap)

craft.save()
