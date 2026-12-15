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
    (14, 14, 16),
    (34, 34, 38),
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
    CAB_DARK,
    GLASS,
    GLASS_LIGHT,
    LAMP_GLOW,
    COAL_DARK,
    COAL_MID,
) = range(len(PALETTE))

FACES = ("up", "down", "north", "south", "west", "east")

entity = Entity("civilizations:train", texture_size=(1024, 1024))

chassis = entity.add_bone("chassis", pivot=(0, 24, 0))
chassis.add_cube((-8, -19, -72), (16, 10, 114))

frame_skirt_l = entity.add_bone("frame_skirt_l", parent="chassis", pivot=(0, 0, 0))
frame_skirt_l.add_cube((-17, -21, -66), (9, 2, 86))

frame_skirt_r = entity.add_bone("frame_skirt_r", parent="chassis", pivot=(0, 0, 0))
frame_skirt_r.add_cube((8, -21, -66), (9, 2, 86))

saddle = entity.add_bone("saddle", parent="chassis", pivot=(0, 0, 0))
saddle.add_cube((-9, -23, -57), (18, 5, 16))

front_beam = entity.add_bone("front_beam", parent="chassis", pivot=(0, 0, 0))
front_beam.add_cube((-17, -19, -75), (34, 7, 3))

front_buf_l = entity.add_bone("front_buf_l", parent="chassis", pivot=(0, 0, 0))
front_buf_l.add_cube((-14, -17, -78), (3, 3, 3))

front_buf_r = entity.add_bone("front_buf_r", parent="chassis", pivot=(0, 0, 0))
front_buf_r.add_cube((11, -17, -78), (3, 3, 3))

pilot_base_l = entity.add_bone("pilot_base_l", parent="chassis", pivot=(0, -3, -84), rotation=(0, 24, 0))
pilot_base_l.add_cube((-14, -1, 0), (14, 3, 3))

pilot_base_r = entity.add_bone("pilot_base_r", parent="chassis", pivot=(0, -3, -84), rotation=(0, -24, 0))
pilot_base_r.add_cube((0, -1, 0), (14, 3, 3))

pilot_bars = []
for idx, x_off in enumerate((-12, -9, -6, -3, 0, 3, 6, 9, 12)):
    z_off = -75 + abs(x_off) // 2
    name = f"pilot_bar_{idx}"
    bar = entity.add_bone(name, parent="chassis", pivot=(x_off, -15, z_off), rotation=(-34, 0, 0))
    bar.add_cube((-1, 0, -1), (2, 14, 2))
    pilot_bars.append(name)

pilot_deck = entity.add_bone("pilot_deck", parent="chassis", pivot=(0, 0, 0))
pilot_deck.add_cube((-13, -15, -78), (26, 3, 6))

bogie_f_l = entity.add_bone("bogie_f_l", parent="chassis", pivot=(0, 0, 0))
bogie_f_l.add_cube((-10, -6, -69), (2, 3, 18))

bogie_f_r = entity.add_bone("bogie_f_r", parent="chassis", pivot=(0, 0, 0))
bogie_f_r.add_cube((8, -6, -69), (2, 3, 18))

cyl_l_main = entity.add_bone("cyl_l_main", parent="chassis", pivot=(-13, -11, -45))
cyl_l_main.add_cube((-4, -4, -7), (8, 8, 14))
for k in range(8):
    c = entity.add_bone(f"cyl_l_{k}", parent="cyl_l_main", pivot=(0, 0, 0), rotation=(0, 0, k * 45))
    c.add_cube((-2, -6, -7), (4, 2, 14))

cyl_r_main = entity.add_bone("cyl_r_main", parent="chassis", pivot=(13, -11, -45))
cyl_r_main.add_cube((-4, -4, -7), (8, 8, 14))
for k in range(8):
    c = entity.add_bone(f"cyl_r_{k}", parent="cyl_r_main", pivot=(0, 0, 0), rotation=(0, 0, k * 45))
    c.add_cube((-2, -6, -7), (4, 2, 14))

steam_chest_l = entity.add_bone("steam_chest_l", parent="chassis", pivot=(0, 0, 0))
steam_chest_l.add_cube((-16, -19, -51), (7, 4, 12))

steam_chest_r = entity.add_bone("steam_chest_r", parent="chassis", pivot=(0, 0, 0))
steam_chest_r.add_cube((9, -19, -51), (7, 4, 12))

slide_bar_l = entity.add_bone("slide_bar_l", parent="chassis", pivot=(0, 0, 0))
slide_bar_l.add_cube((-14, -14, -38), (2, 2, 14))

slide_bar_r = entity.add_bone("slide_bar_r", parent="chassis", pivot=(0, 0, 0))
slide_bar_r.add_cube((12, -14, -38), (2, 2, 14))

rod_l = entity.add_bone("rod_l", parent="chassis", pivot=(0, 0, 0))
rod_l.add_cube((-12, -10, -38), (2, 3, 52))

rod_r = entity.add_bone("rod_r", parent="chassis", pivot=(0, 0, 0))
rod_r.add_cube((10, -10, -38), (2, 3, 52))

valve_l = entity.add_bone("valve_l", parent="chassis", pivot=(0, 0, 0))
valve_l.add_cube((-12, -13, -39), (2, 2, 35))

valve_r = entity.add_bone("valve_r", parent="chassis", pivot=(0, 0, 0))
valve_r.add_cube((10, -13, -39), (2, 2, 35))

air_tank_l = entity.add_bone("air_tank_l", parent="chassis", pivot=(0, 0, 0))
air_tank_l.add_cube((-15, -24, -28), (4, 3, 30))

air_tank_r = entity.add_bone("air_tank_r", parent="chassis", pivot=(0, 0, 0))
air_tank_r.add_cube((11, -24, -28), (4, 3, 30))

handrail_l = entity.add_bone("handrail_l", parent="chassis", pivot=(0, 0, 0))
handrail_l.add_cube((-13, -33, -55), (1, 1, 75))

handrail_r = entity.add_bone("handrail_r", parent="chassis", pivot=(0, 0, 0))
handrail_r.add_cube((12, -33, -55), (1, 1, 75))

boiler_axis = entity.add_bone("boiler_axis", parent="chassis", pivot=(0, -31, 0))
boiler_axis.add_cube((-8, -8, -58), (16, 16, 1))

for k in range(12):
    sb = entity.add_bone(f"smokebox_{k}", parent="boiler_axis", pivot=(0, 0, 0), rotation=(0, 0, k * 30))
    sb.add_cube((-3, -11, -58), (6, 2, 17))
    bl = entity.add_bone(f"boiler_{k}", parent="boiler_axis", pivot=(0, 0, 0), rotation=(0, 0, k * 30))
    bl.add_cube((-3, -11, -41), (6, 2, 52))

firebox = entity.add_bone("firebox", parent="chassis", pivot=(0, 0, 0))
firebox.add_cube((-12, -41, 11), (24, 21, 9))

for k in range(12):
    sd = entity.add_bone(f"sb_door_{k}", parent="boiler_axis", pivot=(0, 0, 0), rotation=(0, 0, k * 30))
    sd.add_cube((-2, -8, -59), (4, 3, 1))

sb_center = entity.add_bone("sb_center", parent="boiler_axis", pivot=(0, 0, 0))
sb_center.add_cube((-5, -5, -60), (10, 10, 1))

sb_latch = entity.add_bone("sb_latch", parent="boiler_axis", pivot=(0, 0, 0))
sb_latch.add_cube((-1, -1, -61), (2, 2, 2))

lamp_axis = entity.add_bone("lamp_axis", parent="chassis", pivot=(0, -39, -60))
lamp_axis.add_cube((-2, -2, -3), (4, 4, 5))
for k in range(8):
    lp = entity.add_bone(f"lamp_{k}", parent="lamp_axis", pivot=(0, 0, 0), rotation=(0, 0, k * 45))
    lp.add_cube((-1, -3, -3), (3, 1, 5))

lamp_bracket = entity.add_bone("lamp_bracket", parent="chassis", pivot=(0, 0, 0))
lamp_bracket.add_cube((-3, -35, -62), (6, 2, 4))

stack_axis = entity.add_bone("stack_axis", parent="chassis", pivot=(0, -42, -50))
stack_axis.add_cube((-2, -12, -2), (4, 12, 4))
for k in range(8):
    st = entity.add_bone(f"stack_{k}", parent="stack_axis", pivot=(0, 0, 0), rotation=(0, k * 45, 0))
    st.add_cube((-1, -12, -3), (3, 13, 1))

stack_crown = entity.add_bone("stack_crown", parent="stack_axis", pivot=(0, -12, 0))
stack_crown.add_cube((-3, -2, -3), (6, 2, 6))
for k in range(8):
    sc = entity.add_bone(f"stack_crown_{k}", parent="stack_crown", pivot=(0, 0, 0), rotation=(0, k * 45, 0))
    sc.add_cube((-2, -3, -4), (4, 3, 1))

bell_yoke_l = entity.add_bone("bell_yoke_l", parent="chassis", pivot=(0, 0, 0))
bell_yoke_l.add_cube((-3, -45, -35), (1, 4, 1))

bell_yoke_r = entity.add_bone("bell_yoke_r", parent="chassis", pivot=(0, 0, 0))
bell_yoke_r.add_cube((2, -45, -35), (1, 4, 1))

bell_body = entity.add_bone("bell_body", parent="chassis", pivot=(0, -45, -35))
bell_body.add_cube((-2, 0, -2), (4, 4, 4))

dome_axis = entity.add_bone("dome_axis", parent="chassis", pivot=(0, -42, -22))
dome_axis.add_cube((-3, -7, -3), (6, 7, 6))
for k in range(8):
    dm = entity.add_bone(f"dome_{k}", parent="dome_axis", pivot=(0, 0, 0), rotation=(0, k * 45, 0))
    dm.add_cube((-2, -6, -5), (5, 7, 2))

dome_top = entity.add_bone("dome_top", parent="dome_axis", pivot=(0, -7, 0))
dome_top.add_cube((-3, -2, -3), (6, 2, 6))

sand_axis = entity.add_bone("sand_axis", parent="chassis", pivot=(0, -42, -3))
sand_axis.add_cube((-3, -6, -3), (6, 6, 6))
for k in range(8):
    sn = entity.add_bone(f"sand_{k}", parent="sand_axis", pivot=(0, 0, 0), rotation=(0, k * 45, 0))
    sn.add_cube((-2, -5, -4), (4, 6, 1))

whistle_pipe = entity.add_bone("whistle_pipe", parent="chassis", pivot=(0, 0, 0))
whistle_pipe.add_cube((3, -48, 15), (2, 7, 2))

cab_lower = entity.add_bone("cab_lower", parent="chassis", pivot=(0, 0, 0))
cab_lower.add_cube((-17, -34, 20), (34, 15, 22))

cab_glass = entity.add_bone("cab_glass", parent="chassis", pivot=(0, 0, 0))
cab_glass.add_cube((-15, -45, 21), (30, 11, 20))

cab_posts = [
    ("cab_post_fl", (-17, -47, 20), (3, 13, 3)),
    ("cab_post_fr", (14, -47, 20), (3, 13, 3)),
    ("cab_post_rl", (-17, -47, 39), (3, 13, 3)),
    ("cab_post_rr", (14, -47, 39), (3, 13, 3)),
    ("cab_post_ml", (-17, -47, 29), (3, 13, 3)),
    ("cab_post_mr", (14, -47, 29), (3, 13, 3)),
    ("cab_head_f", (-14, -47, 20), (28, 3, 3)),
    ("cab_head_r", (-14, -47, 39), (28, 3, 3)),
    ("cab_head_l", (-17, -47, 23), (3, 3, 16)),
    ("cab_head_e", (14, -47, 23), (3, 3, 16)),
]
for name, origin, size in cab_posts:
    b = entity.add_bone(name, parent="chassis", pivot=(0, 0, 0))
    b.add_cube(origin, size)

roof_arc = entity.add_bone("roof_arc", parent="chassis", pivot=(0, -18, 31))
roof_arc.add_cube((-5, -31, -13), (10, 2, 26))

roof_panels = []
for idx, ang in enumerate((-28, -14, 14, 28)):
    name = f"roof_panel_{idx}"
    w = 7 if abs(ang) == 28 else 8
    x0 = -3 if abs(ang) == 28 else -4
    rp = entity.add_bone(name, parent="roof_arc", pivot=(0, 0, 0), rotation=(0, 0, ang))
    rp.add_cube((x0, -31, -13), (w, 2, 26))
    roof_panels.append(name)

roof_vent = entity.add_bone("roof_vent", parent="chassis", pivot=(0, 0, 0))
roof_vent.add_cube((-5, -51, 26), (10, 2, 11))

drawbar = entity.add_bone("drawbar", parent="chassis", pivot=(0, 0, 0))
drawbar.add_cube((-5, -17, 41), (10, 3, 7))

gangway = entity.add_bone("gangway", parent="chassis", pivot=(0, 0, 0))
gangway.add_cube((-9, -20, 42), (18, 2, 5))

tender_frame = entity.add_bone("tender_frame", parent="chassis", pivot=(0, 0, 0))
tender_frame.add_cube((-10, -18, 47), (20, 9, 44))

tender_deck = entity.add_bone("tender_deck", parent="chassis", pivot=(0, 0, 0))
tender_deck.add_cube((-16, -20, 47), (32, 2, 44))

tender_wall_l = entity.add_bone("tender_wall_l", parent="chassis", pivot=(0, 0, 0))
tender_wall_l.add_cube((-16, -39, 47), (3, 19, 44))

tender_wall_r = entity.add_bone("tender_wall_r", parent="chassis", pivot=(0, 0, 0))
tender_wall_r.add_cube((13, -39, 47), (3, 19, 44))

tender_wall_f = entity.add_bone("tender_wall_f", parent="chassis", pivot=(0, 0, 0))
tender_wall_f.add_cube((-13, -39, 47), (26, 19, 3))

tender_wall_b = entity.add_bone("tender_wall_b", parent="chassis", pivot=(0, 0, 0))
tender_wall_b.add_cube((-13, -39, 88), (26, 19, 3))

tender_core = entity.add_bone("tender_core", parent="chassis", pivot=(0, 0, 0))
tender_core.add_cube((-13, -35, 50), (26, 15, 38))

tender_rim_l = entity.add_bone("tender_rim_l", parent="chassis", pivot=(0, 0, 0))
tender_rim_l.add_cube((-17, -41, 47), (3, 2, 44))

tender_rim_r = entity.add_bone("tender_rim_r", parent="chassis", pivot=(0, 0, 0))
tender_rim_r.add_cube((14, -41, 47), (3, 2, 44))

tender_rim_b = entity.add_bone("tender_rim_b", parent="chassis", pivot=(0, 0, 0))
tender_rim_b.add_cube((-14, -41, 88), (28, 2, 3))

coal_mounds = [
    ("coal_1", (-11, -39, 51), (22, 4, 26)),
    ("coal_2", (-8, -42, 54), (16, 4, 19)),
    ("coal_3", (-5, -44, 58), (10, 3, 12)),
    ("coal_4", (-9, -41, 65), (9, 3, 11)),
    ("coal_5", (2, -41, 63), (9, 3, 12)),
]
for name, origin, size in coal_mounds:
    cm = entity.add_bone(name, parent="chassis", pivot=(0, 0, 0))
    cm.add_cube(origin, size)

water_hatch = entity.add_bone("water_hatch", parent="chassis", pivot=(0, 0, 0))
water_hatch.add_cube((-5, -38, 81), (10, 3, 6))

rear_beam = entity.add_bone("rear_beam", parent="chassis", pivot=(0, 0, 0))
rear_beam.add_cube((-17, -19, 90), (34, 7, 3))

rear_buf_l = entity.add_bone("rear_buf_l", parent="chassis", pivot=(0, 0, 0))
rear_buf_l.add_cube((-14, -17, 93), (3, 3, 3))

rear_buf_r = entity.add_bone("rear_buf_r", parent="chassis", pivot=(0, 0, 0))
rear_buf_r.add_cube((11, -17, 93), (3, 3, 3))

coupler = entity.add_bone("coupler", parent="chassis", pivot=(0, 0, 0))
coupler.add_cube((-3, -17, 93), (6, 3, 4))

ladder_l = entity.add_bone("ladder_l", parent="chassis", pivot=(0, 0, 0))
ladder_l.add_cube((6, -39, 91), (1, 20, 1))

ladder_r = entity.add_bone("ladder_r", parent="chassis", pivot=(0, 0, 0))
ladder_r.add_cube((11, -39, 91), (1, 20, 1))

tender_bogies = [
    ("tbogie_fl", (-11, -7, 52), (2, 4, 17)),
    ("tbogie_fr", (9, -7, 52), (2, 4, 17)),
    ("tbogie_rl", (-11, -7, 73), (2, 4, 17)),
    ("tbogie_rr", (9, -7, 73), (2, 4, 17)),
]
for name, origin, size in tender_bogies:
    tb = entity.add_bone(name, parent="chassis", pivot=(0, 0, 0))
    tb.add_cube(origin, size)

small_wheels = [
    ("wheel_f1l", (-8, -4, -66)),
    ("wheel_f1r", (8, -4, -66)),
    ("wheel_f2l", (-8, -4, -55)),
    ("wheel_f2r", (8, -4, -55)),
    ("wheel_t1l", (-8, -4, 55)),
    ("wheel_t1r", (8, -4, 55)),
    ("wheel_t2l", (-8, -4, 65)),
    ("wheel_t2r", (8, -4, 65)),
    ("wheel_t3l", (-8, -4, 76)),
    ("wheel_t3r", (8, -4, 76)),
    ("wheel_t4l", (-8, -4, 86)),
    ("wheel_t4r", (8, -4, 86)),
]
for name, pivot in small_wheels:
    hub = entity.add_bone(name, parent="chassis", pivot=pivot)
    hub.add_cube((-1, -1, -1), (2, 2, 2))
    for k in range(8):
        rim = entity.add_bone(f"{name}_rim_{k}", parent=name, pivot=(0, 0, 0), rotation=(k * 45, 0, 0))
        rim.add_cube((-1, -4, -1), (2, 1, 3))

trailing_wheels = [
    ("wheel_rl", (-8, -6, 32)),
    ("wheel_rr", (8, -6, 32)),
]
for name, pivot in trailing_wheels:
    hub = entity.add_bone(name, parent="chassis", pivot=pivot)
    hub.add_cube((-1, -2, -2), (2, 4, 4))
    for k in range(12):
        rim = entity.add_bone(f"{name}_rim_{k}", parent=name, pivot=(0, 0, 0), rotation=(k * 30, 0, 0))
        rim.add_cube((-1, -6, -1), (2, 1, 3))
    for k in range(6):
        sp = entity.add_bone(f"{name}_sp_{k}", parent=name, pivot=(0, 0, 0), rotation=(k * 60, 0, 0))
        sp.add_cube((0, -5, 0), (1, 4, 1))

big_wheels = [
    ("wheel_d1l", (-8, -9, -26)),
    ("wheel_d1r", (8, -9, -26)),
    ("wheel_d2l", (-8, -9, -7)),
    ("wheel_d2r", (8, -9, -7)),
    ("wheel_d3l", (-8, -9, 12)),
    ("wheel_d3r", (8, -9, 12)),
]
for name, pivot in big_wheels:
    hub = entity.add_bone(name, parent="chassis", pivot=pivot)
    hub.add_cube((-1, -3, -3), (2, 6, 6))
    for k in range(16):
        rim = entity.add_bone(f"{name}_rim_{k}", parent=name, pivot=(0, 0, 0), rotation=(k * 22.5, 0, 0))
        rim.add_cube((-1, -9, -2), (2, 2, 4))
    for k in range(8):
        sp = entity.add_bone(f"{name}_sp_{k}", parent=name, pivot=(0, 0, 0), rotation=(k * 45, 0, 0))
        sp.add_cube((0, -8, 0), (1, 7, 1))
    cw = entity.add_bone(f"{name}_cw", parent=name, pivot=(0, 0, 0))
    cw.add_cube((-1, 4, -4), (2, 3, 8))

texture = Texture.for_entity(entity)
texture.set_palette(PALETTE)
texture.fill(TRANSPARENT)


def paint_box(bone_name, color):
    for face in FACES:
        texture.rect(*texture.box_region(bone_name)[face], color)


paint_box("chassis", IRON_BLACK)
paint_box("saddle", IRON_DEEP)
paint_box("pilot_deck", IRON_DARK)
paint_box("pilot_base_l", IRON_DEEP)
paint_box("pilot_base_r", IRON_DEEP)
for name in pilot_bars:
    paint_box(name, IRON_MID)

for name in ("frame_skirt_l", "frame_skirt_r"):
    paint_box(name, IRON_DARK)
    texture.rect(*texture.box_region(name)["up"], IRON_MID)
    side = "west" if name == "frame_skirt_l" else "east"
    texture.rect(*texture.box_region(name)[side], BRASS)

for name in ("front_beam", "rear_beam"):
    paint_box(name, RED_MAIN)
    face = "north" if name == "front_beam" else "south"
    (x0, y0), (x1, y1) = texture.box_region(name)[face]
    texture.line((x0, y0), (x1, y0), BRASS)
    texture.line((x0, y1), (x1, y1), RED_SHADOW)

for name in ("front_buf_l", "front_buf_r", "rear_buf_l", "rear_buf_r"):
    paint_box(name, IRON_DEEP)
    face = "north" if name.startswith("front") else "south"
    texture.rect(*texture.box_region(name)[face], IRON_LIGHT)

paint_box("coupler", IRON_MID)
paint_box("bogie_f_l", IRON_DARK)
paint_box("bogie_f_r", IRON_DARK)

paint_box("cyl_l_main", IRON_DEEP)
paint_box("cyl_r_main", IRON_DEEP)
for side_prefix in ("cyl_l", "cyl_r"):
    for k in range(8):
        paint_box(f"{side_prefix}_{k}", IRON_DARK if k in (0, 1, 7) else IRON_DEEP)
        texture.rect(*texture.box_region(f"{side_prefix}_{k}")["north"], BRASS_DARK)
        texture.rect(*texture.box_region(f"{side_prefix}_{k}")["south"], BRASS_DARK)

paint_box("steam_chest_l", IRON_MID)
paint_box("steam_chest_r", IRON_MID)
paint_box("slide_bar_l", IRON_LIGHT)
paint_box("slide_bar_r", IRON_LIGHT)

for name in ("rod_l", "rod_r", "valve_l", "valve_r"):
    paint_box(name, STEEL)

paint_box("air_tank_l", IRON_DARK)
paint_box("air_tank_r", IRON_DARK)
paint_box("handrail_l", BRASS_LIGHT)
paint_box("handrail_r", BRASS_LIGHT)

paint_box("boiler_axis", IRON_BLACK)
sb_shades = [
    IRON_MID,
    IRON_DARK,
    IRON_DARK,
    IRON_DEEP,
    IRON_DEEP,
    IRON_BLACK,
    IRON_BLACK,
    IRON_BLACK,
    IRON_DEEP,
    IRON_DEEP,
    IRON_DARK,
    IRON_DARK,
]
bl_shades = [
    RED_LIGHT,
    RED_MAIN,
    RED_MAIN,
    RED_DARK,
    RED_DARK,
    RED_SHADOW,
    RED_SHADOW,
    RED_SHADOW,
    RED_DARK,
    RED_DARK,
    RED_MAIN,
    RED_MAIN,
]
for k in range(12):
    paint_box(f"smokebox_{k}", sb_shades[k])
    (x0, y0), (x1, y1) = texture.box_region(f"smokebox_{k}")["up"]
    texture.line((x0, y0), (x1, y0), IRON_LIGHT)
    texture.line((x0, y1), (x1, y1), IRON_LIGHT)
    paint_box(f"boiler_{k}", bl_shades[k])
    (x0, y0), (x1, y1) = texture.box_region(f"boiler_{k}")["up"]
    for band in (8, 20, 32, 44):
        texture.line((x0, y0 + band), (x1, y0 + band), BRASS)
    paint_box(f"sb_door_{k}", IRON_DARK)

paint_box("firebox", RED_DARK)
texture.rect(*texture.box_region("firebox")["up"], RED_MAIN)

paint_box("sb_center", IRON_MID)
paint_box("sb_latch", BRASS)

paint_box("lamp_bracket", IRON_DARK)
paint_box("lamp_axis", BRASS_DARK)
texture.rect(*texture.box_region("lamp_axis")["north"], LAMP_GLOW)
for k in range(8):
    paint_box(f"lamp_{k}", BRASS if k in (0, 1, 7) else BRASS_DARK)

paint_box("stack_axis", IRON_BLACK)
for k in range(8):
    paint_box(f"stack_{k}", IRON_DARK if k in (0, 1, 7) else IRON_DEEP)
paint_box("stack_crown", IRON_BLACK)
for k in range(8):
    paint_box(f"stack_crown_{k}", IRON_DARK)
    (x0, y0), (x1, y1) = texture.box_region(f"stack_crown_{k}")["north"]
    texture.line((x0, y0), (x1, y0), BRASS)

paint_box("bell_yoke_l", IRON_DARK)
paint_box("bell_yoke_r", IRON_DARK)
paint_box("bell_body", BRASS)
texture.rect(*texture.box_region("bell_body")["up"], BRASS_LIGHT)

paint_box("dome_axis", RED_MAIN)
for k in range(8):
    paint_box(f"dome_{k}", BRASS if k in (0, 1, 7) else BRASS_DARK)
paint_box("dome_top", BRASS_LIGHT)

paint_box("sand_axis", RED_DARK)
for k in range(8):
    paint_box(f"sand_{k}", RED_MAIN if k in (0, 1, 7) else RED_DARK)

paint_box("whistle_pipe", BRASS_LIGHT)

paint_box("cab_lower", RED_MAIN)
for face in ("north", "south", "east", "west"):
    (x0, y0), (x1, y1) = texture.box_region("cab_lower")[face]
    texture.line((x0, y0), (x1, y0), BRASS)
    texture.rect((x0, y1 - 3), (x1, y1), RED_DARK)
    texture.line((x0, y1), (x1, y1), RED_SHADOW)
for face in ("east", "west"):
    (x0, y0), (x1, y1) = texture.box_region("cab_lower")[face]
    texture.rect((x0 + 7, y0 + 3), (x0 + 14, y0 + 8), BRASS_DARK)
    texture.rect((x0 + 8, y0 + 4), (x0 + 13, y0 + 7), BRASS_LIGHT)

paint_box("cab_glass", CAB_DARK)
for face in ("east", "west"):
    (x0, y0), (x1, y1) = texture.box_region("cab_glass")[face]
    texture.rect((x0 + 1, y0 + 1), (x0 + 7, y1 - 1), GLASS)
    texture.line((x0 + 2, y0 + 1), (x0 + 1, y0 + 2), GLASS_LIGHT)
    texture.rect((x0 + 11, y0 + 1), (x0 + 17, y1 - 1), GLASS)
    texture.line((x0 + 12, y0 + 1), (x0 + 11, y0 + 2), GLASS_LIGHT)
for face in ("north", "south"):
    (x0, y0), (x1, y1) = texture.box_region("cab_glass")[face]
    texture.rect((x0 + 3, y0 + 1), (x0 + 11, y1 - 1), GLASS)
    texture.line((x0 + 4, y0 + 1), (x0 + 3, y0 + 2), GLASS_LIGHT)
    texture.rect((x0 + 18, y0 + 1), (x0 + 26, y1 - 1), GLASS)
    texture.line((x0 + 19, y0 + 1), (x0 + 18, y0 + 2), GLASS_LIGHT)

for name, _, _ in cab_posts:
    paint_box(name, RED_MAIN)

paint_box("roof_arc", IRON_MID)
texture.rect(*texture.box_region("roof_arc")["up"], IRON_LIGHT)
for name in roof_panels:
    paint_box(name, IRON_DARK)
    texture.rect(*texture.box_region(name)["up"], IRON_MID)
paint_box("roof_vent", IRON_DEEP)

paint_box("drawbar", IRON_DEEP)
paint_box("gangway", IRON_MID)
paint_box("tender_frame", IRON_BLACK)
paint_box("tender_deck", IRON_DARK)
paint_box("tender_core", IRON_DEEP)

for name in ("tender_wall_l", "tender_wall_r"):
    paint_box(name, RED_MAIN)
    side = "west" if name == "tender_wall_l" else "east"
    (x0, y0), (x1, y1) = texture.box_region(name)[side]
    texture.line((x0, y0 + 1), (x1, y0 + 1), BRASS)
    texture.line((x0, y1 - 1), (x1, y1 - 1), BRASS)
    texture.rect((x0 + 3, y0 + 4), (x1 - 3, y1 - 4), RED_DARK)
    texture.rect((x0 + 17, y0 + 6), (x0 + 27, y0 + 11), BRASS)

paint_box("tender_wall_f", RED_DARK)
paint_box("tender_wall_b", RED_MAIN)
(x0, y0), (x1, y1) = texture.box_region("tender_wall_b")["south"]
texture.line((x0, y0 + 1), (x1, y0 + 1), BRASS)
texture.line((x0, y1 - 1), (x1, y1 - 1), BRASS)

paint_box("tender_rim_l", IRON_DARK)
paint_box("tender_rim_r", IRON_DARK)
paint_box("tender_rim_b", IRON_DARK)

for idx, (name, _, _) in enumerate(coal_mounds):
    paint_box(name, COAL_DARK if idx % 2 == 0 else COAL_MID)
    texture.noise(17 + idx * 7, [IRON_DARK, COAL_DARK], 0.35, texture.box_region(name)["up"])

paint_box("water_hatch", IRON_MID)
paint_box("ladder_l", IRON_LIGHT)
paint_box("ladder_r", IRON_LIGHT)

for name, _, _ in tender_bogies:
    paint_box(name, IRON_DARK)

for name, _ in small_wheels:
    paint_box(name, BRASS_DARK)
    for k in range(8):
        paint_box(f"{name}_rim_{k}", IRON_DARK)
        texture.rect(*texture.box_region(f"{name}_rim_{k}")["up"], STEEL)

for name, _ in trailing_wheels:
    paint_box(name, BRASS)
    for k in range(12):
        paint_box(f"{name}_rim_{k}", RED_DARK)
        texture.rect(*texture.box_region(f"{name}_rim_{k}")["up"], STEEL)
    for k in range(6):
        paint_box(f"{name}_sp_{k}", RED_SHADOW)

for name, _ in big_wheels:
    paint_box(name, BRASS)
    for k in range(16):
        paint_box(f"{name}_rim_{k}", RED_MAIN)
        texture.rect(*texture.box_region(f"{name}_rim_{k}")["up"], STEEL)
    for k in range(8):
        paint_box(f"{name}_sp_{k}", RED_DARK)
    paint_box(f"{name}_cw", RED_SHADOW)

texture.save("textures/entity/train.png")
entity.save("entities/train.entity.json")