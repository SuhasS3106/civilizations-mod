import math

from blocksmith.core.authoring import Entity, Texture
from blocksmith.core.authoring.texture import TRANSPARENT

PALETTE = [
    (18, 20, 24),
    (30, 33, 38),
    (48, 52, 60),
    (76, 82, 92),
    (124, 132, 144),
    (178, 186, 196),
    (60, 28, 20),
    (86, 40, 28),
    (110, 52, 36),
    (136, 68, 46),
    (146, 108, 34),
    (198, 156, 56),
    (222, 214, 190),
    (36, 36, 40),
    (54, 54, 60),
    (78, 78, 86),
    (96, 60, 34),
    (132, 86, 48),
]
(
    IRON_BLACK,
    IRON_DEEP,
    IRON_DARK,
    IRON_MID,
    IRON_LIGHT,
    STEEL,
    OXIDE_SHADOW,
    OXIDE_DARK,
    OXIDE,
    OXIDE_LIGHT,
    BRASS_DARK,
    BRASS,
    CHALK,
    ROOF_DARK,
    ROOF,
    ROOF_LIGHT,
    WOOD_DARK,
    WOOD,
) = range(len(PALETTE))

FACES = ("up", "down", "north", "south", "west", "east")
HALF = 48
BODY = 42
FLOOR = -16
TOP = -44
AXLES = (("a", -34), ("b", 34))
WHEEL_X = 9
WHEEL_RADIUS = 6
DOOR = 11
ROOF_RADIUS = 40
ROOF_ANGLES = (-20, -10, 0, 10, 20)
PANELS = ((-40, -27), (-27, -13), (13, 27), (27, 40))

entity = Entity("civilizations:wagon", texture_size=(1024, 1024))
colours = {}


def part(name, origin, size, colour, parent="body", pivot=(0, 0, 0), rotation=(0, 0, 0)):
    bone = entity.add_bone(name, parent=parent, pivot=pivot, rotation=rotation)
    bone.add_cube(origin, size)
    colours[name] = colour
    return name


body = entity.add_bone("body", pivot=(0, 24, 0))
body.add_cube((-17, FLOOR, -44), (34, 3, 88))
colours["body"] = IRON_DARK

part("sole_l", (-17, -13, -44), (2, 3, 88), IRON_BLACK)
part("sole_r", (15, -13, -44), (2, 3, 88), IRON_BLACK)
part("centre_sill", (-4, -13, -44), (8, 2, 88), IRON_DEEP)

for end, sign in (("f", -1), ("b", 1)):
    beam_z = -46 if sign < 0 else 44
    part(f"headstock_{end}", (-17, -15, beam_z), (34, 5, 2), OXIDE_DARK)
    shank_z = -47 if sign < 0 else 46
    head_z = -48 if sign < 0 else 47
    for side, x in (("l", -14), ("r", 11)):
        part(f"buffer_shank_{end}{side}", (x, -14, shank_z), (3, 3, 1), IRON_DEEP)
        part(f"buffer_head_{end}{side}", (x - 1, -15, head_z), (5, 5, 1), STEEL)
    part(f"coupler_{end}", (-2, -13, head_z - sign), (4, 2, 2), IRON_MID)

wheels = []
for axle, z in AXLES:
    part(f"axle_{axle}", (-WHEEL_X, -WHEEL_RADIUS - 1, z - 1), (2 * WHEEL_X, 2, 2), IRON_DEEP)
    for side, x in (("l", -12), ("r", 11)):
        part(f"w_iron_{axle}{side}", (x, -13, z - 5), (1, 7, 10), IRON_DARK)
        box_x = x - 1 if side == "l" else x
        part(f"axlebox_{axle}{side}", (box_x, -9, z - 2), (2, 5, 4), IRON_MID)
        spring_x = -13 if side == "l" else 11
        part(f"spring_{axle}{side}", (spring_x, -10, z - 8), (2, 1, 16), IRON_LIGHT)
        part(f"spring_leaf_{axle}{side}", (spring_x, -11, z - 5), (2, 1, 10), IRON_MID)
    for side, x in (("l", -WHEEL_X), ("r", WHEEL_X)):
        name = f"wheel_{axle}{side}"
        hub = entity.add_bone(name, parent="body", pivot=(x, -WHEEL_RADIUS, z))
        hub.add_cube((-1, -1.5, -1.5), (2, 3, 3))
        colours[name] = BRASS
        for k in range(6):
            part(f"{name}_spoke_{k}", (-0.5, -5, -0.5), (1, 5, 1), IRON_DARK, parent=name, rotation=(k * 60, 0, 0))
        for k in range(12):
            part(f"{name}_rim_{k}", (-1, -WHEEL_RADIUS, -1.5), (2, 1, 3), IRON_DEEP, parent=name, rotation=(k * 30, 0, 0))
        wheels.append(name)
    part(f"brake_block_{axle}", (-10, -9, z + (7 if z < 0 else -9)), (20, 2, 2), IRON_DEEP)

for side, x in (("l", -16), ("r", 14)):
    part(f"wall_{side}", (x, TOP, -BODY), (2, FLOOR - TOP, 2 * BODY), OXIDE)
for end, z in (("f", -BODY), ("b", BODY - 2)):
    part(f"end_{end}", (-14, TOP, z), (28, FLOOR - TOP, 2), OXIDE)

for side, x in (("l", -17), ("r", 16)):
    part(f"top_rail_{side}", (x, TOP, -BODY), (1, 2, 2 * BODY), OXIDE_DARK)
    part(f"bottom_rail_{side}", (x, -18, -BODY), (1, 2, 2 * BODY), OXIDE_DARK)
    for k, z in enumerate((-BODY, -27.5, -13, 11, 26.5, BODY - 2)):
        part(f"stanchion_{side}_{k}", (x, TOP, z), (1, FLOOR - TOP, 2), OXIDE_DARK)
    height = (FLOOR - TOP) - 4
    for k, (start, end) in enumerate(PANELS):
        width = (end - start) - 2
        angle = math.degrees(math.atan2(width, height))
        length = math.hypot(width, height)
        lean = angle if k % 2 == 0 else -angle
        part(
            f"brace_{side}_{k}",
            (-0.5, -length / 2, -0.5),
            (1, length, 1),
            OXIDE_DARK,
            pivot=(x + 0.5, (TOP + FLOOR) / 2, (start + end) / 2),
            rotation=(lean, 0, 0),
        )
    door_x = x - 1 if side == "l" else x + 1
    part(f"door_{side}", (door_x, TOP + 2, -DOOR), (1, FLOOR - TOP - 3, 2 * DOOR), OXIDE_LIGHT)
    part(f"door_track_{side}", (door_x, TOP, -DOOR - 12), (1, 1, 2 * DOOR + 24), IRON_DARK)
    part(f"door_guide_{side}", (door_x, -17, -DOOR - 2), (1, 1, 2 * DOOR + 4), IRON_DARK)
    handle_x = door_x - 1 if side == "l" else door_x + 1
    part(f"door_handle_{side}", (handle_x, -32, DOOR - 4), (1, 5, 1), IRON_MID)

part("ladder_rail_l", (6, TOP, BODY), (1, FLOOR - TOP, 1), IRON_DARK)
part("ladder_rail_r", (12, TOP, BODY), (1, FLOOR - TOP, 1), IRON_DARK)
for k in range(6):
    part(f"ladder_rung_{k}", (7, TOP + 3 + k * 4, BODY), (5, 1, 1), IRON_MID)

part("brake_staff", (-11, TOP - 4, -BODY - 1), (1, FLOOR - TOP + 4, 1), IRON_DARK)
brake = entity.add_bone("brake_wheel", parent="body", pivot=(-10.5, TOP - 4, -BODY - 0.5))
brake.add_cube((-1, -0.5, -1), (2, 1, 2))
colours["brake_wheel"] = IRON_MID
for k in range(8):
    part(f"brake_wheel_{k}", (-0.5, -0.5, -3.5), (1, 1, 2), IRON_DARK, parent="brake_wheel", rotation=(0, k * 45, 0))

entity.add_bone("roof_axis", parent="body", pivot=(0, TOP - 1 + ROOF_RADIUS - 3, 0))
for k, angle in enumerate(ROOF_ANGLES):
    part(f"roof_{k}", (-4, -ROOF_RADIUS, -BODY - 1), (8, 2, 2 * BODY + 2), ROOF, parent="roof_axis", rotation=(0, 0, angle))
part("roof_walk", (-3, TOP - 5, -BODY - 1), (6, 1, 2 * BODY + 2), WOOD)
for k, z in enumerate((-30, -10, 10, 30)):
    part(f"roof_walk_saddle_{k}", (-4, TOP - 4, z - 1), (8, 1, 2), IRON_DARK)

texture = Texture.for_entity(entity)
texture.set_palette(PALETTE)
texture.fill(TRANSPARENT)


def region(name):
    return texture.box_region(name)


def paint_box(name, colour):
    for face in FACES:
        texture.rect(*region(name)[face], colour)


def planks(rectangle, base, seam, rows=True):
    (x0, y0), (x1, y1) = rectangle
    texture.rect((x0, y0), (x1, y1), base)
    if rows:
        for y in range(y0 + 3, y1 + 1, 4):
            texture.line((x0, y), (x1, y), seam)
    else:
        for x in range(x0 + 3, x1 + 1, 4):
            texture.line((x, y0), (x, y1), seam)


for name, colour in colours.items():
    paint_box(name, colour)

planks(region("body")["up"], WOOD_DARK, IRON_DEEP, rows=False)

for end in ("f", "b"):
    face = "north" if end == "f" else "south"
    (x0, y0), (x1, y1) = region(f"headstock_{end}")[face]
    texture.line((x0, y1), (x1, y1), OXIDE_SHADOW)
    for side in ("l", "r"):
        texture.rect(*region(f"buffer_head_{end}{side}")[face], IRON_LIGHT)
    planks(region(f"end_{end}")[face], OXIDE, OXIDE_DARK, rows=False)

for name in wheels:
    for k in range(12):
        texture.rect(*region(f"{name}_rim_{k}")["up"], STEEL)

for side in ("l", "r"):
    out_face = "west" if side == "l" else "east"
    planks(region(f"wall_{side}")[out_face], OXIDE, OXIDE_DARK)
    (x0, y0), (x1, y1) = region(f"wall_{side}")[out_face]
    texture.noise(31 if side == "l" else 47, [OXIDE_LIGHT, OXIDE_DARK], 0.06, ((x0, y0), (x1, y1)))
    (x0, y0), (x1, y1) = region(f"door_{side}")[out_face]
    planks(((x0, y0), (x1, y1)), OXIDE_LIGHT, OXIDE, rows=False)
    texture.line((x0, y0), (x1, y1), OXIDE_DARK)
    texture.line((x1, y0), (x0, y1), OXIDE_DARK)
    texture.rect((x0, y0), (x1, y0 + 1), OXIDE_DARK)
    texture.rect((x0, y1 - 1), (x1, y1), OXIDE_DARK)
    card_x = (x0 + x1) // 2 - 3
    card_y = y0 + 4
    texture.rect((card_x, card_y), (card_x + 6, card_y + 4), CHALK)
    texture.line((card_x + 1, card_y + 1), (card_x + 5, card_y + 1), IRON_DARK)
    texture.line((card_x + 1, card_y + 3), (card_x + 4, card_y + 3), IRON_DARK)
    (x0, y0), (x1, y1) = region(f"wall_{side}")[out_face]
    for start in (x0 + 3, x1 - 18):
        texture.rect((start, y0 + 4), (start + 1, y0 + 6), CHALK)
        texture.rect((start + 3, y0 + 4), (start + 5, y0 + 6), CHALK)
        texture.rect((start + 7, y0 + 4), (start + 8, y0 + 6), CHALK)
        texture.rect((start + 10, y0 + 4), (start + 13, y0 + 6), CHALK)

for k in range(len(ROOF_ANGLES)):
    (x0, y0), (x1, y1) = region(f"roof_{k}")["up"]
    texture.rect((x0, y0), (x1, y1), ROOF if k != 2 else ROOF_LIGHT)
    for y in range(y0, y1 + 1, 10):
        texture.line((x0, y), (x1, y), ROOF_DARK)
planks(region("roof_walk")["up"], WOOD, WOOD_DARK, rows=False)

texture.save("textures/entity/wagon.png")
entity.save("entities/wagon.entity.json")
