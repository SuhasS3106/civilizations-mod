from blocksmith.core.authoring import Entity, Texture
from blocksmith.core.authoring.texture import TRANSPARENT

PALETTE = [
    (18, 20, 24),
    (30, 33, 38),
    (48, 52, 60),
    (76, 82, 92),
    (124, 132, 144),
    (178, 186, 196),
    (84, 16, 20),
    (118, 22, 26),
    (148, 30, 32),
    (176, 44, 42),
    (146, 108, 34),
    (198, 156, 56),
    (234, 198, 98),
    (28, 42, 54),
    (106, 166, 196),
    (178, 222, 240),
    (255, 232, 138),
    (64, 38, 22),
    (96, 60, 34),
    (132, 86, 48),
    (166, 116, 68),
    (34, 54, 40),
    (52, 82, 60),
    (74, 108, 80),
    (36, 36, 40),
    (54, 54, 60),
    (78, 78, 86),
]
(
    IRON_BLACK,
    IRON_DEEP,
    IRON_DARK,
    IRON_MID,
    IRON_LIGHT,
    STEEL,
    RED_SHADOW,
    RED_DARK,
    RED_MAIN,
    RED_LIGHT,
    BRASS_DARK,
    BRASS,
    BRASS_LIGHT,
    GLASS_DARK,
    GLASS,
    GLASS_LIGHT,
    LAMP_GLOW,
    WOOD_SHADOW,
    WOOD_DARK,
    WOOD,
    WOOD_LIGHT,
    CLOTH_DARK,
    CLOTH,
    CLOTH_LIGHT,
    ROOF_DARK,
    ROOF,
    ROOF_LIGHT,
) = range(len(PALETTE))

FACES = ("up", "down", "north", "south", "west", "east")
HALF = 64
CABIN = 51
PLATFORM = 60
FLOOR = -16
EAVES = -47
WINDOW_TOP = -38
WINDOW_BOTTOM = -26
PIER = 4
WINDOW = 10
WINDOWS = 7
SEAT_ROWS = (-24, -8, 8, 24)
LAMPS = (-32, 0, 32)
BOGIES = (-44, 44)
AXLE_OFFSET = 8
WHEEL_X = 9
WHEEL_RADIUS = 5
ROOF_RADIUS = 40
ROOF_ANGLES = (-20, -10, 0, 10, 20)

entity = Entity("civilizations:coach", texture_size=(1024, 1024))
colours = {}


def part(name, origin, size, colour, parent="body", pivot=(0, 0, 0), rotation=(0, 0, 0)):
    bone = entity.add_bone(name, parent=parent, pivot=pivot, rotation=rotation)
    bone.add_cube(origin, size)
    colours[name] = colour
    return name


body = entity.add_bone("body", pivot=(0, 24, 0))
body.add_cube((-17, FLOOR, -PLATFORM), (34, 3, 2 * PLATFORM))
colours["body"] = IRON_DARK

part("sole_l", (-17, -13, -58), (2, 3, 116), IRON_BLACK)
part("sole_r", (15, -13, -58), (2, 3, 116), IRON_BLACK)
part("centre_sill", (-4, -13, -58), (8, 2, 116), IRON_DEEP)
part("gas_tank", (-5, -11, -10), (10, 4, 20), IRON_DARK)
for side, x in (("l", -12), ("r", 10)):
    for end, z in (("f", -17), ("b", 15)):
        part(f"queen_post_{side}{end}", (x, -11, z), (2, 4, 2), IRON_DEEP)
    part(f"truss_{side}", (x, -8, -17), (2, 1, 34), IRON_MID)
    for end, sign in (("f", -1), ("b", 1)):
        part(
            f"truss_{side}{end}",
            (0, -0.5, -10.5),
            (2, 1, 21),
            IRON_MID,
            pivot=(x, -10, sign * 26.5),
            rotation=(sign * -11, 0, 0),
        )

for end, sign in (("f", -1), ("b", 1)):
    beam_z = -62 if sign < 0 else 60
    part(f"headstock_{end}", (-17, -15, beam_z), (34, 5, 2), RED_MAIN)
    shank_z = -63 if sign < 0 else 62
    head_z = -64 if sign < 0 else 63
    for side, x in (("l", -14), ("r", 11)):
        part(f"buffer_shank_{end}{side}", (x, -14, shank_z), (3, 3, 1), IRON_DEEP)
        part(f"buffer_head_{end}{side}", (x - 1, -15, head_z), (5, 5, 1), STEEL)
    part(f"coupler_{end}", (-2, -13, head_z - sign), (4, 2, 2), IRON_MID)

wheels = []
for bogie_index, centre in enumerate(BOGIES):
    prefix = f"bogie_{bogie_index}"
    part(f"{prefix}_bolster", (-13, -12, centre - 3), (26, 2, 6), IRON_DEEP)
    for side, x in (("l", -13), ("r", 11)):
        part(f"{prefix}_frame_{side}", (x, -9, centre - 12), (2, 3, 24), IRON_DARK)
        part(f"{prefix}_spring_{side}", (x, -11, centre - 5), (2, 2, 10), IRON_MID)
        for axle, offset in (("a", -AXLE_OFFSET), ("b", AXLE_OFFSET)):
            box_x = x - 1 if side == "l" else x
            part(f"{prefix}_axlebox_{side}{axle}", (box_x, -7, centre + offset - 2), (3, 3, 4), BRASS_DARK)
    for axle, offset in (("a", -AXLE_OFFSET), ("b", AXLE_OFFSET)):
        z = centre + offset
        part(f"{prefix}_axle_{axle}", (-WHEEL_X, -WHEEL_RADIUS - 1, z - 1), (2 * WHEEL_X, 2, 2), IRON_DEEP)
        for side, x in (("l", -WHEEL_X), ("r", WHEEL_X)):
            name = f"{prefix}_wheel_{axle}{side}"
            hub = entity.add_bone(name, parent="body", pivot=(x, -WHEEL_RADIUS, z))
            hub.add_cube((-1, -1.5, -1.5), (2, 3, 3))
            colours[name] = STEEL
            for k in range(4):
                part(f"{name}_disc_{k}", (-0.5, -4, -1.5), (1, 8, 3), IRON_DARK, parent=name, rotation=(k * 45, 0, 0))
            for k in range(8):
                part(f"{name}_rim_{k}", (-1, -WHEEL_RADIUS, -2), (2, 1, 4), IRON_DEEP, parent=name, rotation=(k * 45, 0, 0))
            wheels.append(name)

for side, x in (("l", -17), ("r", 15)):
    part(f"wall_low_{side}", (x, WINDOW_BOTTOM, -CABIN), (2, FLOOR - WINDOW_BOTTOM, 2 * CABIN), RED_MAIN)
    part(f"wall_top_{side}", (x, EAVES, -CABIN), (2, WINDOW_TOP - EAVES, 2 * CABIN), RED_MAIN)
    for k in range(WINDOWS + 1):
        part(f"pier_{side}_{k}", (x, WINDOW_TOP, -CABIN + k * (PIER + WINDOW)), (2, WINDOW_BOTTOM - WINDOW_TOP, PIER), RED_MAIN)
    for k in range(WINDOWS):
        z = -CABIN + PIER + k * (PIER + WINDOW)
        part(f"glass_{side}_{k}", (x + 0.5, WINDOW_TOP, z), (1, WINDOW_BOTTOM - WINDOW_TOP, WINDOW), GLASS)
    rack_x = x + 2 if side == "l" else x - 4
    part(f"rack_{side}", (rack_x, -41, -44), (4, 1, 88), BRASS_DARK)

for end, z in (("f", -CABIN), ("b", CABIN - 2)):
    part(f"end_wall_{end}l", (-15, EAVES, z), (9, FLOOR - EAVES, 2), RED_MAIN)
    part(f"end_wall_{end}r", (6, EAVES, z), (9, FLOOR - EAVES, 2), RED_MAIN)
    part(f"door_head_{end}", (-6, EAVES, z), (12, 3, 2), RED_MAIN)
    sign = -1 if end == "f" else 1
    outside = z - 0.5 if sign < 0 else z + 1.5
    for side, x in (("l", -13), ("r", 8)):
        part(f"end_glass_{end}{side}", (x, -40, outside), (5, 9, 1), GLASS)
        part(f"marker_{end}{side}", (x + 1, -46, outside - sign), (3, 3, 1), BRASS)

for row, z in enumerate(SEAT_ROWS):
    for side, x in (("l", -15), ("r", 6)):
        part(f"seat_base_{side}{row}", (x + 1, -21, z - 3), (7, 5, 6), WOOD_DARK)
        part(f"seat_{side}{row}", (x, -24, z - 5), (9, 3, 10), CLOTH)
        part(f"seat_back_{side}{row}", (x, -36, z + 5), (9, 12, 2), CLOTH)
        part(f"seat_frame_{side}{row}", (x, -37, z + 5), (9, 1, 2), WOOD)

for end, sign in (("f", -1), ("b", 1)):
    near = sign * (CABIN + 1)
    far = sign * (PLATFORM - 1)
    for side, x in (("l", -16), ("r", 15)):
        for post, z in (("in", near), ("out", far)):
            part(f"post_{end}{side}{post}", (x, -31, z - 0.5), (1, 15, 1), BRASS)
        rail_x0 = -16 if side == "l" else 7
        part(f"end_rail_{end}{side}", (rail_x0, -31, far - 0.5), (9, 1, 1), BRASS)
        part(f"end_mid_{end}{side}", (rail_x0, -24, far - 0.5), (9, 1, 1), BRASS_DARK)
        gate_x = -7.5 if side == "l" else 6.5
        part(f"gate_post_{end}{side}", (gate_x, -31, far - 0.5), (1, 15, 1), BRASS)
        step_x = -17 if side == "l" else 13
        z0 = min(near, far)
        part(f"step_hi_{end}{side}", (step_x, -10, z0), (4, 1, 8), IRON_DARK)
        part(f"step_lo_{end}{side}", (step_x, -5, z0), (4, 1, 8), IRON_DARK)
        hanger_x = -17 if side == "l" else 16
        part(f"step_hanger_{end}{side}", (hanger_x, -13, z0), (1, 8, 1), IRON_DEEP)

roof_axis = entity.add_bone("roof_axis", parent="body", pivot=(0, EAVES + ROOF_RADIUS - 3, 0))
for k, angle in enumerate(ROOF_ANGLES):
    part(f"roof_{k}", (-4, -ROOF_RADIUS, -PLATFORM - 1), (8, 2, 2 * PLATFORM + 2), ROOF, parent="roof_axis", rotation=(0, 0, angle))
part("clerestory", (-8, -52, -44), (16, 3, 88), RED_DARK)
part("clerestory_roof", (-9, -53, -46), (18, 1, 92), ROOF_DARK)
for k, z in enumerate(LAMPS):
    part(f"lamp_vent_{k}", (-2, -55, z - 2), (4, 2, 4), IRON_DARK)
    part(f"lamp_{k}", (-2, -48, z - 2), (4, 2, 4), LAMP_GLOW)

texture = Texture.for_entity(entity)
texture.set_palette(PALETTE)
texture.fill(TRANSPARENT)


def region(name):
    return texture.box_region(name)


def paint_box(name, colour):
    for face in FACES:
        texture.rect(*region(name)[face], colour)


def frame(rectangle, colour):
    (x0, y0), (x1, y1) = rectangle
    texture.line((x0, y0), (x1, y0), colour)
    texture.line((x0, y1), (x1, y1), colour)
    texture.line((x0, y0), (x0, y1), colour)
    texture.line((x1, y0), (x1, y1), colour)


def clear_glass(name, faces):
    paint_box(name, TRANSPARENT)
    for face in faces:
        (x0, y0), (x1, y1) = region(name)[face]
        texture.line((x0, y0), (x1, y0), GLASS_LIGHT)
        texture.line((x0, y0), (x0, y1), GLASS_LIGHT)
        texture.pixel(x1, y1, GLASS)
        span = min(x1 - x0, y1 - y0)
        texture.line((x0 + 2, y0 + 3), (x0 + 3, y0 + 2), GLASS_LIGHT)
        if span >= 6:
            texture.line((x0 + 2, y0 + 5), (x0 + 5, y0 + 2), GLASS_LIGHT)
            texture.line((x1 - 3, y1 - 1), (x1 - 1, y1 - 3), GLASS_LIGHT)


def side_faces(side):
    return ("west", "east") if side == "l" else ("east", "west")


for name, colour in colours.items():
    paint_box(name, colour)

(x0, y0), (x1, y1) = region("body")["up"]
texture.rect((x0, y0), (x1, y1), WOOD_DARK)
for x in range(x0, x1 + 1, 3):
    texture.line((x, y0), (x, y1), WOOD_SHADOW)
aisle_from = x0 + 11
aisle_to = x1 - 11
texture.rect((aisle_from, y0 + 10), (aisle_to, y1 - 10), RED_DARK)
texture.line((aisle_from, y0 + 10), (aisle_from, y1 - 10), BRASS_DARK)
texture.line((aisle_to, y0 + 10), (aisle_to, y1 - 10), BRASS_DARK)

for end in ("f", "b"):
    name = f"headstock_{end}"
    face = "north" if end == "f" else "south"
    (x0, y0), (x1, y1) = region(name)[face]
    texture.line((x0, y0), (x1, y0), BRASS)
    texture.line((x0, y1), (x1, y1), RED_SHADOW)
    for side in ("l", "r"):
        texture.rect(*region(f"buffer_head_{end}{side}")[face], IRON_LIGHT)

for name in wheels:
    texture.rect(*region(name)["west"], BRASS)
    texture.rect(*region(name)["east"], BRASS)
    for k in range(8):
        texture.rect(*region(f"{name}_rim_{k}")["up"], STEEL)

for side in ("l", "r"):
    out_face, in_face = side_faces(side)
    (x0, y0), (x1, y1) = region(f"wall_low_{side}")[out_face]
    texture.line((x0, y0), (x1, y0), BRASS)
    texture.line((x0, y1), (x1, y1), RED_SHADOW)
    for k in range(WINDOWS):
        left = x0 + PIER + k * (PIER + WINDOW)
        texture.rect((left + 1, y0 + 2), (left + WINDOW - 2, y1 - 2), RED_DARK)
        frame(((left + 1, y0 + 2), (left + WINDOW - 2, y1 - 2)), BRASS_DARK)
    (x0, y0), (x1, y1) = region(f"wall_top_{side}")[out_face]
    texture.line((x0, y0), (x1, y0), RED_SHADOW)
    texture.line((x0, y1), (x1, y1), BRASS)
    texture.line((x0, y0 + 2), (x1, y0 + 2), BRASS_DARK)
    middle = (x0 + x1) // 2
    for k, width in enumerate((5, 3, 4, 6, 3, 5, 4)):
        letter = middle - 22 + k * 6
        texture.rect((letter, y0 + 4), (letter + width - 2, y0 + 6), BRASS_LIGHT)
    for name in (f"wall_low_{side}", f"wall_top_{side}"):
        (x0, y0), (x1, y1) = region(name)[in_face]
        texture.rect((x0, y0), (x1, y1), WOOD)
        for x in range(x0, x1 + 1, 7):
            texture.line((x, y0), (x, y1), WOOD_DARK)
    for k in range(WINDOWS + 1):
        name = f"pier_{side}_{k}"
        (x0, y0), (x1, y1) = region(name)[out_face]
        texture.line((x0, y0), (x0, y1), BRASS_DARK)
        texture.line((x1, y0), (x1, y1), BRASS_DARK)
        texture.rect(*region(name)[in_face], WOOD)
    for k in range(WINDOWS):
        clear_glass(f"glass_{side}_{k}", (out_face, in_face))

for row in range(len(SEAT_ROWS)):
    for side in ("l", "r"):
        texture.rect(*region(f"seat_{side}{row}")["up"], CLOTH_LIGHT)
        (x0, y0), (x1, y1) = region(f"seat_back_{side}{row}")["north"]
        texture.rect((x0 + 1, y0 + 1), (x1 - 1, y1 - 1), CLOTH_DARK)
        texture.rect((x0 + 2, y0 + 2), (x1 - 2, y1 - 2), CLOTH)
        texture.rect(*region(f"seat_back_{side}{row}")["south"], WOOD)

for end in ("f", "b"):
    face = "north" if end == "f" else "south"
    for part_name in (f"end_wall_{end}l", f"end_wall_{end}r"):
        (x0, y0), (x1, y1) = region(part_name)[face]
        texture.line((x0, y1), (x1, y1), RED_SHADOW)
        texture.line((x0, y0 + 20), (x1, y0 + 20), BRASS)
        inside = "south" if end == "f" else "north"
        texture.rect(*region(part_name)[inside], WOOD)
    for side in ("l", "r"):
        clear_glass(f"end_glass_{end}{side}", ("north", "south"))
        (x0, y0), (x1, y1) = region(f"marker_{end}{side}")[face]
        texture.pixel(x0 + 1, y0 + 1, RED_LIGHT if end == "b" else LAMP_GLOW)

for k in range(len(ROOF_ANGLES)):
    name = f"roof_{k}"
    (x0, y0), (x1, y1) = region(name)["up"]
    texture.rect((x0, y0), (x1, y1), ROOF if k != 2 else ROOF_LIGHT)
    for y in range(y0, y1 + 1, 12):
        texture.line((x0, y), (x1, y), ROOF_DARK)
    texture.rect(*region(name)["down"], WOOD_LIGHT)

for face in ("west", "east"):
    (x0, y0), (x1, y1) = region("clerestory")[face]
    for x in range(x0 + 2, x1 - 3, 8):
        texture.rect((x, y0), (x + 4, y1 - 1), GLASS_DARK)
        texture.pixel(x + 1, y0, GLASS)
texture.rect(*region("clerestory")["down"], WOOD_LIGHT)

for k in range(len(LAMPS)):
    (x0, y0), (x1, y1) = region(f"lamp_{k}")["down"]
    texture.rect((x0, y0), (x1, y1), LAMP_GLOW)
    texture.rect(*region(f"lamp_{k}")["up"], BRASS)

texture.save("textures/entity/coach.png")
entity.save("entities/coach.entity.json")
