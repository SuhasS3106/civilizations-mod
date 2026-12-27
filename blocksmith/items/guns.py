import json
import math
import sys

import numpy

from gunmaker import ASSETS, Gun, checker, patch, ribs, rounded, screw, slots, turn_matrix

RIGHT, LEFT, BOTH = ("east",), ("west",), ("east", "west")
TOP, ENDS = ("up",), ("north", "south")
AXIS = 8.75
HANDGUN, HANDGUN_PULL = (-3, 3.4, 0.4, 0.9), -0.12
FIRST_PERSON_ARM = (0.56, -0.52, -0.72)
HAND = {
    "thirdperson_righthand": ([0, 0, 0], [0, 1, -2], 0.9),
    "thirdperson_lefthand": ([0, 0, 0], [0, 1, -2], 0.9),
    "ground": ([0, 0, 0], [0, 2, 0], 0.5),
    "fixed": ([0, 90, 0], [0, 0, 0], 0.6),
    "head": ([0, 0, 0], [0, 14, 0], 0.8),
}
ICON_TURN = turn_matrix("z", 36) @ turn_matrix("x", 16) @ turn_matrix("y", -76)
ICON_SIZE = 15.6
DARK_OAK = -10993878
PLACES = {"barrel": 0, "sight": 1, "stock": 2, "extra_1": 3}


def flintlock(gun, z=0):
    gun.box("lock_plate", "steel", 8.5, 8.74, 7.72, 8.52, 2.5 + z, 6.5 + z,
            marks=(screw(RIGHT, 3.3 + z, 8.0, 0.13), screw(RIGHT, 5.9 + z, 7.95, 0.13)))
    gun.box("lock_tail", "steel", 8.5, 8.72, 7.86, 8.36, 6.5 + z, 7.15 + z)
    gun.box("pan", "steel", 8.62, 9.14, 8.42, 8.68, 3.3 + z, 4.3 + z)
    gun.box("frizzen_foot", "blued", 8.66, 9.08, 8.68, 8.84, 3.15 + z, 4.25 + z)
    gun.box("frizzen", "blued", 8.66, 9.08, 8.75, 9.95, 3.1 + z, 3.3 + z, ("x", 14, (8.9, 8.75, 3.2 + z)))
    gun.box("frizzen_spring", "blued", 8.72, 8.84, 7.86, 8.02, 2.3 + z, 4.1 + z)
    gun.box("cock_foot", "steel", 8.72, 8.92, 8.02, 8.86, 5.0 + z, 5.8 + z, marks=(screw(RIGHT, 5.4 + z, 8.42, 0.14),))
    gun.box("cock_neck", "steel", 8.74, 8.92, 8.7, 9.75, 5.5 + z, 5.86 + z, ("x", -8, (8.8, 8.7, 5.6 + z)))
    gun.box("cock_comb", "steel", 8.76, 8.92, 9.5, 10.25, 5.62 + z, 5.86 + z, ("x", 12, (8.8, 9.5, 5.7 + z)))
    gun.box("jaw_low", "steel", 8.66, 9.06, 9.42, 9.56, 4.72 + z, 5.7 + z)
    gun.box("flint", "parkerized", 8.7, 9.02, 9.56, 9.76, 4.3 + z, 5.1 + z)
    gun.box("jaw_high", "steel", 8.66, 9.06, 9.76, 9.9, 4.76 + z, 5.6 + z)
    gun.box("jaw_screw", "steel", 8.78, 8.94, 9.9, 10.12, 5.0 + z, 5.16 + z)


def shoulder_stock(gun, wrist, comb, end, plate="steel", width=1.34):
    (z0, top0, low0), (z1, top1, low1), (z2, top2, low2) = wrist, comb, end
    slope = (low1 - low2) / (z2 - z1)
    thick = (top2 - low2) * 0.4
    back = z2 - thick * slope - 0.05
    middle1, middle2 = (top1 + low1) / 2, (top2 + low2) / 2
    gun.slab("wrist_top", "wood", 1.0, (z0, top0), (z1 + 0.5, top1 - 0.1), 0.9)
    gun.slab("wrist_low", "wood", 0.98, (z0, low0), (z1 + 0.5, low1 + 0.05), 0.95, below=False)
    gun.slab("comb", "wood", width * 0.78, (z1, top1), (z2, top2), 0.9)
    gun.slab("cheek", "wood", width - 0.04, (z1 + 0.3, top1 - 0.26), (z2, top2 - 0.24), thick * 0.9)
    gun.slab("middle", "wood", width, (z1 + 0.2, middle1 + thick * 0.55), (z2 - 0.1, middle2 + thick * 0.55), thick * 1.1)
    gun.slab("toe", "wood", width - 0.02, (z1 + 0.25, low1 + 0.12), (back, low2 + 0.12 + (z2 - back) * slope), thick,
             below=False)
    gun.slab("toe_line", "wood", width * 0.86, (z1 + 0.1, low1), (z2 - 0.02, low2 + 0.02), 0.5, below=False)
    gun.bar("butt_end", "wood", width - 0.04, low2 + 0.1 + (z2 - back + 0.3) * slope, top2 - 0.24, back - 0.3, z2)
    gun.bar("butt_plate", plate, width * 0.94, low2 - 0.02, top2 + 0.04, z2 - 0.04, z2 + 0.16)
    gun.bar("butt_heel", plate, width * 0.5, top2 - 0.05, top2 + 0.1, z2 - 0.8, z2 + 0.12)


def post(gun, y, z, height, material="blued", width=0.18, length=0.4):
    gun.bar("front_sight", material, width, y, y + height, z, z + length)


def notch(gun, y, z, width=0.7, height=0.35):
    gun.bar("rear_base", "blued", width, y, y + 0.16, z, z + 0.8)
    for side, sign in (("left", -1), ("right", 1)):
        middle = 8 + sign * (width / 2 - 0.13)
        gun.box(f"rear_{side}", "blued", middle - 0.13, middle + 0.13, y + 0.16, y + height, z, z + 0.24)


def musket():
    gun = Gun("musket", -14, 9.5)
    gun.round("barrel", "steel", 0.42, AXIS, -14, -2).bore(0.24, AXIS, -14)
    gun.round("breech", "steel", 0.52, AXIS, -2, 5.4)
    gun.bar("tang", "steel", 0.4, 8.7, 8.94, 5.3, 7.0, marks=(screw(TOP, 6.5, 8),))
    gun.bar("forestock", "wood", 1.12, 7.7, 8.72, -11.6, 2.2)
    gun.bar("fore_belly", "wood", 0.78, 7.44, 7.72, -11.4, 2.4)
    gun.bar("lock_bed", "wood", 1.24, 7.5, 8.86, 2.0, 7.0)
    gun.bar("ramrod", "steel", 0.2, 7.2, 7.4, -13.7, -3.0)
    gun.bar("ramrod_tip", "steel", 0.3, 7.15, 7.45, -13.9, -13.5)
    for index, (z, length) in enumerate(((-11.8, 1.3), (-6.6, 0.42), (-1.6, 0.42))):
        gun.bar(f"band_low_{index}", "steel", 1.24, 7.12, 8.76, z, z + length)
        gun.round(f"band_{index}", "steel", 0.56, AXIS, z, z + length)
    gun.bar("sling_ring", "steel", 0.7, 6.55, 6.68, -6.48, -6.34)
    for x in (7.72, 8.28):
        gun.box("sling_side", "steel", x - 0.06, x + 0.06, 6.6, 7.2, -6.48, -6.34)
    post(gun, 9.14, -13.2, 0.36, "brass", 0.14, 0.5)
    notch(gun, 9.2, -1.4, 0.6, 0.3)
    flintlock(gun)
    gun.box("side_plate", "steel", 7.28, 7.4, 7.9, 8.3, 3.0, 6.2,
            marks=(screw(LEFT, 3.4, 8.1, 0.13), screw(LEFT, 5.8, 8.1, 0.13)))
    gun.guard("steel", 4.6, 8.6, 7.4, 6.35)
    shoulder_stock(gun, (6.4, 8.86, 7.5), (9.9, 8.36, 6.7), (17, 7.86, 4.5), plate="brass")
    return gun


def blunderbuss():
    gun = Gun("blunderbuss", -9, 10.29)
    gun.round("barrel", "blued", 0.62, AXIS, -5.6, 1.4)
    gun.round("breech", "blued", 0.76, AXIS, 1.4, 5.2)
    gun.round("breech_ring", "steel", 0.8, AXIS, 1.2, 1.45)
    for index, (radius, z0, z1) in enumerate(((0.74, -6.6, -5.6), (0.92, -7.5, -6.6), (1.14, -8.3, -7.5))):
        gun.round(f"flare_{index}", "blued", radius, AXIS, z0, z1)
    gun.round("mouth", "steel", 1.34, AXIS, -9, -8.3).bore(1.04, AXIS, -9)
    gun.bar("tang", "blued", 0.44, 8.8, 9.0, 5.1, 6.9, marks=(screw(TOP, 6.4, 8),))
    gun.bar("forestock", "wood", 1.36, 7.35, 8.6, -4.8, 2.2)
    gun.bar("fore_belly", "wood", 0.96, 7.05, 7.4, -4.6, 2.4)
    gun.bar("nose", "steel", 1.42, 7.05, 8.62, -5.2, -4.7)
    gun.bar("lock_bed", "wood", 1.32, 7.2, 8.9, 2.0, 7.0)
    gun.bar("ramrod", "wood", 0.28, 6.78, 7.06, -7.0, -1.0)
    gun.bar("ramrod_pipe", "steel", 0.46, 6.7, 7.1, -3.2, -2.2)
    flintlock(gun)
    gun.box("side_plate", "steel", 7.22, 7.36, 7.7, 8.4, 3.0, 6.2,
            marks=(screw(LEFT, 3.5, 8.05, 0.14), screw(LEFT, 5.7, 8.05, 0.14)))
    gun.guard("steel", 4.4, 8.4, 7.1, 5.95, width=0.5)
    shoulder_stock(gun, (6.4, 8.9, 7.2), (9.4, 8.2, 6.4), (15.4, 7.6, 3.8), plate="steel", width=1.6)
    gun.bar("small_box", "steel", 0.1, 5.5, 6.7, 11.4, 13.6)
    post(gun, 10.05, -8.7, 0.24, "steel", 0.2, 0.3)
    return gun


def pistol():
    gun = Gun("pistol", -3, 9.5, HANDGUN, HANDGUN_PULL)
    gun.round("barrel", "steel", 0.4, AXIS, -3, 1.6).bore(0.24, AXIS, -3)
    gun.round("breech", "steel", 0.52, AXIS, 1.6, 5.3)
    gun.bar("tang", "steel", 0.36, 8.7, 8.94, 5.2, 6.8, marks=(screw(TOP, 6.3, 8),))
    gun.bar("forestock", "wood", 1.08, 7.66, 8.7, -2.0, 2.2)
    gun.bar("fore_belly", "wood", 0.74, 7.42, 7.7, -1.9, 2.4)
    gun.bar("nose", "steel", 1.14, 7.4, 8.72, -2.3, -1.9)
    gun.bar("lock_bed", "wood", 1.22, 7.5, 8.86, 2.0, 6.9)
    gun.bar("ramrod", "wood", 0.2, 7.2, 7.4, -2.9, 1.0)
    gun.bar("ramrod_pipe", "steel", 0.36, 7.14, 7.46, -0.5, 0.2)
    post(gun, 9.1, -2.6, 0.4, "steel", 0.16, 0.4)
    flintlock(gun)
    gun.box("side_plate", "steel", 7.28, 7.4, 7.9, 8.3, 3.0, 6.2,
            marks=(screw(LEFT, 3.4, 8.1, 0.13), screw(LEFT, 5.8, 8.1, 0.13)))
    gun.guard("steel", 3.9, 7.3, 7.4, 6.3)
    back = ((6.6, 8.86), (8.2, 8.3), (9.3, 7.2), (10.0, 5.6), (10.2, 4.4))
    front = ((6.6, 7.5), (7.4, 7.0), (8.1, 6.0), (8.6, 4.8), (8.7, 4.2))
    for index in range(4):
        gun.slab(f"grip_back_{index}", "wood", 1.04 + 0.05 * index, back[index], back[index + 1], 0.85)
        gun.slab(f"grip_front_{index}", "wood", 1.0 + 0.05 * index, front[index], front[index + 1], 0.85, below=False,
                 over=0.16)
    gun.bar("pommel", "brass", 1.3, 3.75, 4.5, 8.5, 10.35, ("x", 8))
    gun.bar("pommel_cap", "brass", 0.9, 3.55, 3.8, 8.85, 10.0, ("x", 8))
    return gun


def bolt_action(gun, bent=False):
    gun.round("receiver", "blued", 0.58, AXIS, 1.4, 4.0)
    gun.round("bridge", "blued", 0.58, AXIS, 6.0, 7.5)
    gun.bar("receiver_bed", "blued", 1.12, 7.9, 8.72, 1.4, 7.6)
    gun.round("bolt", "steel", 0.36, AXIS, 3.9, 8.6)
    gun.round("cocking_piece", "blued", 0.26, AXIS, 8.6, 9.3)
    gun.bar("safety", "blued", 0.16, 9.0, 9.5, 8.6, 8.8)
    gun.box("bolt_root", "steel", 8.2, 8.7, 8.55, 8.85, 7.5, 7.86)
    if bent:
        gun.box("bolt_arm", "steel", 8.55, 8.8, 7.2, 8.8, 7.55, 7.81, ("z", 24, (8.65, 8.8, 7.7)))
        gun.box("bolt_knob", "steel", 9.12, 9.56, 6.95, 7.4, 7.46, 7.9)
    else:
        gun.box("bolt_arm", "steel", 8.6, 9.9, 8.55, 8.8, 7.55, 7.81, ("z", -14, (8.6, 8.7, 7.7)))
        gun.box("bolt_knob", "steel", 9.74, 10.2, 8.1, 8.56, 7.46, 7.9)


def rifle():
    gun = Gun("rifle", -13, 9.72)
    gun.round("barrel", "blued", 0.31, AXIS, -13, 1.6).bore(0.19, AXIS, -13)
    gun.bar("forestock", "wood", 1.08, 7.66, 8.72, -9.6, 1.6)
    gun.bar("fore_belly", "wood", 0.76, 7.4, 7.7, -9.4, 1.8, marks=())
    gun.bar("handguard", "wood", 0.86, 8.7, 9.2, -9.4, 0.0)
    gun.bar("receiver_wood", "wood", 1.2, 7.36, 8.42, 1.4, 8.4)
    gun.bar("nose_cap", "blued", 1.14, 7.38, 9.24, -9.9, -9.3)
    gun.bar("bayonet_lug", "blued", 0.4, 7.6, 7.95, -11.2, -9.8)
    gun.bar("band", "blued", 1.16, 7.36, 9.24, -4.6, -4.1)
    gun.bar("sling_loop", "blued", 0.7, 6.9, 7.0, -4.44, -4.28)
    for x in (7.7, 8.3):
        gun.box("sling_side", "blued", x - 0.05, x + 0.05, 6.95, 7.4, -4.44, -4.28)
    gun.bar("sight_base", "blued", 0.52, 9.0, 9.2, -12.7, -11.7)
    post(gun, 9.2, -12.3, 0.52, width=0.12, length=0.24)
    for x in (7.76, 8.24):
        gun.box("sight_ear", "blued", x - 0.04, x + 0.04, 9.2, 9.8, -12.4, -12.0)
    gun.bar("ladder", "blued", 0.6, 9.14, 9.34, 0.0, 2.0, marks=(slots(TOP, 0.3, 1.7, 7.75, 8.25, 0.34),))
    for x in (7.72, 8.28):
        gun.box("rear_ear", "blued", x - 0.14, x + 0.14, 9.3, 9.72, 1.7, 1.95)
    bolt_action(gun)
    gun.bar("magazine", "blued", 0.94, 6.55, 7.5, 2.0, 5.2, marks=(screw(BOTH, 2.5, 6.9, 0.12),))
    gun.guard("blued", 5.0, 8.4, 7.4, 6.25)
    shoulder_stock(gun, (8.0, 8.5, 7.36), (10.4, 8.42, 6.3), (17, 7.9, 4.7), plate="blued")
    gun.bar("stock_loop", "blued", 0.3, 5.0, 5.7, 13.6, 14.2)
    return gun


def sniper_rifle():
    gun = Gun("sniper_rifle", -14, 11.05)
    gun.round("barrel", "blued", 0.37, AXIS, -14, -5.2).bore(0.2, AXIS, -14)
    gun.round("muzzle_ring", "steel", 0.42, AXIS, -14.02, -13.6)
    gun.round("barrel_thick", "blued", 0.44, AXIS, -5.2, 1.6)
    gun.bar("forestock", "wood", 1.16, 7.6, 8.62, -4.6, 1.8)
    gun.bar("fore_belly", "wood", 0.84, 7.26, 7.64, -4.2, 2.0)
    gun.bar("fore_tip", "black", 1.1, 7.3, 8.56, -5.6, -4.6)
    gun.bar("receiver_wood", "wood", 1.24, 7.26, 8.42, 1.4, 8.4)
    bolt_action(gun, bent=True)
    gun.bar("magazine", "blued", 0.9, 6.0, 7.4, 2.2, 5.0, marks=(ribs(BOTH, 2.5, 4.7, 6.2, 7.2, 0.34),))
    gun.guard("blued", 5.0, 8.4, 7.3, 6.15)
    gun.round("scope_tube", "parkerized", 0.42, 11.05, -0.4, 8.0)
    gun.round("scope_bell", "parkerized", 0.56, 11.05, -1.4, -0.4)
    gun.round("scope_shade", "parkerized", 0.68, 11.05, -3.2, -1.4)
    gun.round("scope_lens", "glass", 0.52, 11.05, -3.24, -3.1, ends=("north",))
    gun.round("scope_eye", "parkerized", 0.6, 11.05, 8.0, 9.6)
    gun.round("scope_eye_lens", "glass", 0.46, 11.05, 9.5, 9.64, ends=("south",))
    gun.round("scope_ring", "steel", 0.62, 11.05, 7.8, 8.0)
    gun.bar("turret", "parkerized", 0.44, 11.4, 11.86, 3.0, 3.5, marks=(slots(BOTH + ENDS, 2.9, 3.6, 11.5, 11.9, 0.2),))
    gun.box("turret_side", "parkerized", 8.36, 8.8, 10.83, 11.27, 3.03, 3.47)
    for index, z in enumerate((1.6, 6.2)):
        gun.bar(f"mount_{index}", "blued", 0.56, 9.2, 10.75, z, z + 0.6, marks=(screw(BOTH, z + 0.3, 9.7, 0.13),))
        gun.round(f"mount_ring_{index}", "blued", 0.52, 11.05, z, z + 0.6)
    shoulder_stock(gun, (8.0, 8.5, 7.26), (10.6, 8.36, 6.1), (17, 8.1, 4.6), plate="black", width=1.4)
    gun.bar("grip_curve", "wood", 1.02, 5.9, 8.1, 9.3, 11.3)
    gun.slab("pistol_grip", "wood", 1.08, (8.1, 7.3), (9.5, 5.4), 1.5, below=False,
             marks=(checker(BOTH, 8.5, 10.2, 7.35, 8.2),))
    gun.slab("grip_cap", "black", 1.02, (9.46, 5.4), (10.72, 6.33), 0.18)
    gun.bar("cheek_pad", "leather", 1.54, 6.9, 8.66, 11.4, 15.0)
    gun.bar("cheek_pad_top", "leather", 1.2, 8.6, 8.84, 11.6, 14.8)
    for index, z in enumerate((12.0, 14.0)):
        gun.bar(f"pad_strap_{index}", "canvas", 1.6, 6.3 - index * 0.5, 8.68, z, z + 0.3)
        gun.bar(f"pad_strap_top_{index}", "canvas", 1.26, 8.66, 8.88, z, z + 0.3)
    return gun


def revolver():
    gun = Gun("revolver", -2, 10.06, HANDGUN, HANDGUN_PULL)
    gun.round("barrel", "blued", 0.4, AXIS, -2, 3.1).bore(0.22, AXIS, -2)
    gun.bar("barrel_rib", "blued", 0.34, 9.1, 9.36, -1.8, 3.2)
    gun.round("ejector", "blued", 0.24, 8.05, -0.9, 3.0)
    gun.round("ejector_head", "steel", 0.28, 8.05, -1.2, -0.85)
    post(gun, 9.34, -1.5, 0.72, "blued", 0.14, 0.26)
    gun.slab("sight_ramp", "blued", 0.14, (-1.3, 10.0), (0.4, 9.36), 0.6)
    gun.bar("top_strap", "blued", 0.8, 9.42, 9.78, 2.7, 7.0)
    gun.round("cylinder", "parkerized", 0.94, 8.42, 3.3, 6.1, marks=(patch(("east", "west", "up", "down"), 3.2, 4.9, 8.25, 8.6, 0.55),
                                                               patch(("up", "down"), 3.2, 4.9, 7.85, 8.15, 0.55)))
    gun.round("cylinder_ring", "parkerized", 0.97, 8.42, 5.6, 5.8)
    gun.bar("frame_front", "blued", 0.92, 7.2, 9.6, 2.6, 3.24)
    gun.bar("frame_floor", "blued", 0.84, 7.0, 7.5, 2.7, 7.0)
    gun.bar("frame_back", "blued", 0.96, 7.0, 9.7, 6.16, 7.6, marks=(screw(BOTH, 6.9, 8.0, 0.14),))
    gun.round("shield", "blued", 0.88, 8.42, 6.14, 6.6)
    gun.bar("frame_hump", "blued", 0.8, 7.4, 9.2, 7.5, 8.3)
    gun.bar("rear_notch", "blued", 0.5, 9.78, 9.92, 6.3, 6.9)
    for x in (7.82, 8.18):
        gun.box("rear_ear", "blued", x - 0.08, x + 0.08, 9.9, 10.06, 6.6, 6.85)
    gun.bar("hammer", "steel", 0.3, 8.8, 10.1, 7.4, 7.8, ("x", 18))
    gun.bar("hammer_spur", "steel", 0.36, 9.9, 10.1, 7.6, 8.7, ("x", -14), marks=(slots(TOP, 8.0, 8.6, 7.7, 8.3, 0.2),))
    gun.guard("blued", 3.5, 6.9, 7.1, 5.7)
    back = ((7.7, 8.9), (8.5, 7.7), (9.0, 6.0), (9.8, 4.0))
    front = ((6.8, 7.2), (7.2, 6.4), (7.5, 5.2), (8.1, 3.7))
    for index in range(3):
        gun.slab(f"grip_back_{index}", "wood", 0.9 + 0.12 * index, back[index], back[index + 1], 0.95,
                 marks=(checker(BOTH, 7, 11, back[index][1] - 0.8, back[index][1] - 0.16),))
        gun.slab(f"grip_front_{index}", "wood", 0.88 + 0.12 * index, front[index], front[index + 1], 0.9, below=False,
                 over=0.14)
        gun.slab(f"back_strap_{index}", "blued", 0.4, back[index], back[index + 1], 0.12, below=False)
    gun.bar("grip_cap", "blued", 1.1, 3.55, 3.85, 8.0, 9.95, ("x", -12))
    gun.bar("lanyard", "steel", 0.42, 3.05, 3.5, 8.9, 9.05)
    gun.box("grip_screw", "steel", 7.4, 8.6, 5.7, 5.95, 8.15, 8.4)
    return gun


def submachine_gun():
    gun = Gun("submachine_gun", -7, 10.08)
    gun.round("barrel", "steel", 0.3, AXIS, -7, -6.0).bore(0.18, AXIS, -7)
    holes = tuple(patch(("east", "west", "up", "down"), z, z + 0.55, low, low + 0.3, 0.25)
                  for z in numpy.arange(-5.7, 1.2, 0.95) for low in (7.85, 8.6))
    gun.round("jacket", "blued", 0.6, AXIS, -6.2, 1.8, marks=holes)
    gun.round("jacket_ring", "steel", 0.66, AXIS, -6.3, -6.0)
    gun.round("receiver", "blued", 0.72, AXIS, 1.8, 9.2)
    gun.round("receiver_cap", "blued", 0.76, AXIS, 9.2, 9.7)
    gun.box("bolt_slot", "bore", 8.6, 8.74, 8.72, 8.94, 2.6, 7.4)
    gun.box("bolt_handle", "steel", 8.6, 9.5, 8.7, 8.96, 3.4, 3.66)
    gun.box("bolt_knob", "steel", 9.4, 9.72, 8.6, 9.06, 3.3, 3.76)
    gun.box("ejection_port", "steel", 7.26, 7.34, 8.8, 9.2, 3.0, 4.4)
    gun.bar("magazine_well", "blued", 1.0, 6.7, 8.2, 2.6, 4.7, marks=(screw(BOTH, 4.3, 7.4, 0.13),))
    gun.slab("magazine", "parkerized", 0.72, (3.0, 6.8), (2.3, 2.0), 1.35, below=False,
             marks=(ribs(BOTH, 3.0, 8.0, 7.1, 7.9, 0.5, 0.3),))
    gun.bar("magazine_foot", "blued", 0.84, 1.75, 2.05, 2.2, 3.75, ("x", -8))
    gun.bar("stock_bed", "wood", 1.3, 7.2, 8.36, 4.6, 9.6)
    gun.bar("stock_belly", "wood", 1.0, 6.94, 7.3, 4.8, 9.4)
    gun.guard("blued", 5.4, 8.4, 6.95, 5.85)
    gun.bar("sight_base", "blued", 0.44, 9.3, 9.5, -5.8, -5.0)
    post(gun, 9.5, -5.5, 0.58, width=0.14, length=0.26)
    gun.bar("rear_base", "blued", 0.62, 9.4, 9.72, 2.6, 3.9)
    for x in (7.8, 8.2):
        gun.box("rear_ear", "blued", x - 0.1, x + 0.1, 9.7, 10.08, 3.5, 3.75)
    shoulder_stock(gun, (9.2, 8.36, 7.0), (11.2, 7.9, 6.0), (16.4, 7.5, 4.2), plate="blued")
    gun.bar("sling_loop", "steel", 0.16, 4.5, 5.2, 14.2, 14.8)
    return gun


def machine_gun():
    gun = Gun("machine_gun", -14, 11.3, (-2.5, 1.6, 0.4, 0.9), 0.1, barrel=8.6)
    gun.round("barrel", "steel", 0.34, 8.6, -13.2, -12.2)
    gun.round("booster", "blued", 0.52, 8.6, -14, -13).bore(0.2, 8.6, -14)
    corrugation = (ribs(("east", "west", "up", "down"), -11.7, 0.4, 7.0, 10.2, 0.34, 0.34, 0.78),)
    gun.round("jacket", "olive", 1.02, 8.6, -12, 0.8, marks=corrugation)
    for index, z in enumerate((-12.4, 0.5)):
        gun.round(f"jacket_cap_{index}", "blued", 1.1, 8.6, z, z + 0.5)
    gun.bar("water_plug", "steel", 0.4, 9.5, 9.95, -1.4, -0.9)
    gun.box("steam_pipe", "blued", 8.9, 9.2, 7.6, 7.9, -11.6, -9.4)
    gun.bar("receiver", "blued", 1.5, 6.6, 9.8, 0.9, 9.0,
            marks=tuple(screw(BOTH, z, y, 0.13) for z in (1.6, 5.6, 8.5) for y in (7.0, 9.4)))
    gun.bar("feed_block", "steel", 1.86, 8.2, 9.5, 1.8, 4.0, marks=(patch(BOTH, 2.1, 3.7, 8.5, 9.0, 0.3),))
    gun.bar("top_cover", "blued", 1.6, 9.8, 10.1, 1.4, 8.6, marks=(screw(TOP, 2.0, 8), screw(TOP, 8.0, 8)))
    gun.box("crank", "steel", 8.75, 9.0, 7.2, 8.6, 6.2, 6.6, ("x", 24, (8.8, 8.4, 6.4)))
    gun.box("crank_knob", "wood", 9.0, 9.5, 7.0, 7.5, 5.6, 6.1)
    gun.box("belt", "canvas", 8.9, 10.7, 8.5, 8.75, 2.2, 3.6)
    gun.box("belt_drop", "canvas", 10.55, 10.8, 5.4, 8.7, 2.2, 3.6, marks=(ribs(BOTH, 2, 4, 5.4, 8.6, 0.45, 0.3),))
    for index in range(4):
        gun.box(f"round_{index}", "brass", 9.05 + index * 0.44, 9.27 + index * 0.44, 8.75, 8.97, 2.0, 3.8)
    for index in range(6):
        gun.box(f"round_low_{index}", "brass", 10.78, 10.98, 5.65 + index * 0.48, 5.87 + index * 0.48, 2.0, 3.8)
    gun.bar("back_plate", "blued", 1.7, 6.6, 9.9, 9.0, 9.3)
    gun.bar("grip_high", "blued", 2.5, 9.3, 9.6, 9.3, 9.9)
    gun.bar("grip_low", "blued", 2.5, 6.8, 7.05, 9.3, 9.9)
    for index, x in enumerate((6.75, 8.95)):
        gun.box(f"grip_{index}", "wood", x, x + 0.44, 7.0, 9.4, 9.9, 10.4)
    gun.bar("thumb_piece", "steel", 0.5, 7.7, 8.7, 9.3, 9.55)
    gun.bar("front_base", "blued", 0.5, 9.5, 9.9, -11.4, -10.8)
    post(gun, 9.9, -11.2, 1.4)
    for x in (7.72, 8.28):
        gun.box("ladder_side", "blued", x - 0.07, x + 0.07, 10.1, 11.9, 6.2, 6.4)
    gun.bar("ladder_top", "blued", 0.7, 11.8, 11.96, 6.2, 6.4)
    gun.bar("ladder_slide", "blued", 0.7, 10.86, 11.12, 6.16, 6.44)
    gun.bar("cradle", "olive", 1.1, 5.7, 6.7, -0.4, 3.0)
    gun.bar("pivot", "steel", 1.5, 5.9, 6.2, 0.9, 1.5)
    gun.bar("leg_front", "olive", 0.5, 0.2, 6.1, 0.6, 1.1, ("x", -36, (8, 6.0, 0.9)))
    for index, (x, angle) in enumerate(((7.6, -24), (8.4, 24))):
        gun.box(f"leg_{index}", "olive", x - 0.25, x + 0.25, 0.1, 6.1, 1.6, 2.1, ("z", angle, (x, 6.0, 1.8)))
    return gun


def assault_rifle():
    gun = Gun("assault_rifle", -11.6, 11.1)
    gun.round("barrel", "parkerized", 0.28, AXIS, -10.4, -5.4)
    gun.round("flash_hider", "black", 0.4, AXIS, -11.6, -10.0,
              marks=(slots(("east", "west", "up", "down"), -11.3, -10.3, 7, 10, 0.5, 0.5, 0.3),)).bore(0.22, AXIS, -11.6)
    gun.bar("gas_block", "black", 0.62, 8.5, 9.5, -6.6, -5.9)
    vents = (slots(BOTH, -5.0, 0.8, 8.5, 8.95, 1.15, 0.68, 0.3),)
    gun.bar("handguard", "polymer", 1.3, 8.1, 9.4, -5.6, 1.4, marks=vents)
    gun.bar("handguard_low", "polymer", 0.96, 7.74, 8.12, -5.4, 1.4, marks=(slots(("down",), -5, 1, 7.7, 8.3, 0.6),))
    gun.bar("handguard_high", "polymer", 0.96, 9.38, 9.66, -5.6, 1.4)
    gun.bar("rail", "black", 0.7, 9.64, 9.96, -5.4, 9.2, marks=(slots(BOTH + TOP, -5.4, 9.2, 7, 10, 0.5, 0.45, 0.5),))
    gun.bar("upper", "parkerized", 1.12, 8.3, 9.66, 1.4, 9.4, marks=(patch(BOTH, 1.4, 9.4, 8.3, 8.42, 0.5),))
    gun.bar("lower", "parkerized", 1.06, 7.2, 8.32, 1.9, 9.2,
            marks=(screw(BOTH, 8.7, 7.9, 0.12), screw(BOTH, 5.5, 7.9, 0.12), screw(BOTH, 7.4, 7.75, 0.14)))
    gun.bar("magazine_well", "parkerized", 1.12, 6.5, 8.2, 2.0, 4.7, marks=(patch(BOTH, 2.3, 4.4, 6.8, 6.92, 0.55),))
    gun.box("ejection_port", "steel", 8.54, 8.6, 8.56, 9.1, 2.6, 4.6)
    gun.box("port_cover", "black", 8.54, 8.66, 8.36, 8.54, 2.5, 4.7)
    gun.box("forward_assist", "black", 8.5, 8.86, 8.7, 9.1, 7.2, 7.8)
    gun.bar("charging_handle", "black", 1.4, 9.3, 9.56, 8.9, 9.6)
    for index, (z, y, angle) in enumerate(((3.35, 5.7, 8), (3.05, 4.3, 16), (2.55, 3.0, 24))):
        gun.bar(f"magazine_{index}", "polymer", 0.8, y - 0.8, y + 0.95, z - 1.05, z + 1.05, ("x", angle, (8, y, z)),
                marks=(ribs(BOTH, z - 0.7, z + 0.7, y - 0.7, y + 0.9, 0.42, 0.35, 0.66),))
    gun.bar("magazine_foot", "black", 0.92, 1.95, 2.25, 1.1, 3.35, ("x", 24, (8, 2.1, 2.2)))
    gun.guard("parkerized", 4.7, 7.5, 7.25, 6.1, width=0.36)
    gun.slab("grip", "polymer", 0.98, (7.4, 7.3), (8.9, 3.9), 1.35, below=False,
             marks=(checker(BOTH, 8.2, 10.6, 7.4, 8.5),))
    gun.bar("grip_tang", "polymer", 0.8, 6.9, 7.6, 7.9, 9.3)
    gun.round("buffer_tube", "black", 0.46, 8.7, 9.4, 14.4, marks=(slots(("down",), 9.8, 14, 7, 9, 0.8),))
    gun.bar("stock_body", "polymer", 1.02, 8.1, 9.3, 11.6, 16.2, marks=(patch(BOTH, 12.4, 15.2, 8.6, 8.85, 0.45),))
    gun.slab("stock_strut", "polymer", 0.7, (11.9, 8.1), (15.8, 5.7), 0.7)
    gun.bar("stock_back", "polymer", 1.08, 5.2, 9.3, 15.3, 16.4)
    gun.bar("butt_pad", "black", 1.0, 5.15, 9.36, 16.4, 16.8, marks=(ribs(("south", "east", "west"), 7, 17, 5.2, 9.3, 0.4),))
    gun.bar("optic_base", "black", 0.86, 9.94, 10.3, 5.2, 7.2, marks=(screw(BOTH, 6.2, 10.1, 0.13),))
    gun.bar("optic_body", "black", 0.8, 10.3, 10.6, 4.9, 7.2)
    for x in (7.42, 8.58):
        gun.box("optic_side", "black", x - 0.09, x + 0.09, 10.3, 11.6, 5.0, 5.5)
    gun.bar("optic_top", "black", 1.34, 11.54, 11.72, 5.0, 5.5)
    gun.bar("optic_dot", "red", 0.09, 11.055, 11.145, 5.2, 5.24)
    gun.bar("front_flip", "black", 0.5, 9.94, 10.24, -5.0, -3.6)
    return gun


def rocket_launcher():
    gun = Gun("rocket_launcher", -16, 12.1, (-2.5, 2.2, 1.4, 0.9), 0.3, barrel=9.2)
    gun.round("tube", "olive", 0.72, 9.2, -5.6, 12.4)
    gun.round("tube_lip", "parkerized", 0.82, 9.2, -5.9, -5.4)
    gun.round("heat_guard", "wood", 0.98, 9.2, -1.2, 4.6)
    for index, z in enumerate((-1.4, 4.5)):
        gun.round(f"guard_ring_{index}", "parkerized", 1.02, 9.2, z, z + 0.3)
    for index, (radius, z0, z1) in enumerate(((0.9, 12.4, 13.4), (1.14, 13.4, 14.4), (1.4, 14.4, 15.4))):
        gun.round(f"nozzle_{index}", "parkerized", radius, 9.2, z0, z1)
    gun.round("nozzle_bore", "bore", 1.1, 9.2, 15.3, 15.42, ends=("south",))
    gun.round("rocket_stem", "steel", 0.4, 9.2, -7.4, -5.8)
    for index, (radius, z0, z1) in enumerate(((0.72, -8.4, -7.4), (1.06, -9.2, -8.4), (1.28, -11.6, -9.2),
                                              (1.02, -13.0, -11.6), (0.74, -14.2, -13.0), (0.46, -15.2, -14.2))):
        gun.round(f"warhead_{index}", "olive", radius, 9.2, z0, z1)
    gun.round("warhead_band", "brass", 1.3, 9.2, -10.2, -9.95)
    gun.round("fuse", "steel", 0.26, 9.2, -16, -15.2)
    gun.bar("grip_mount", "parkerized", 0.9, 7.6, 8.7, 4.6, 8.2, marks=(screw(BOTH, 5.2, 8.0, 0.13), screw(BOTH, 7.6, 8.0, 0.13)))
    gun.slab("grip", "wood", 0.9, (6.6, 7.7), (7.7, 4.2), 1.2, below=False, marks=(checker(BOTH, 7.4, 10, 7.8, 8.7),))
    gun.guard("parkerized", 4.4, 6.9, 7.65, 6.4)
    gun.slab("rear_grip", "wood", 0.9, (9.4, 8.6), (10.1, 5.6), 1.1, below=False)
    gun.bar("rear_mount", "parkerized", 0.96, 8.2, 8.7, 9.1, 11.0)
    gun.bar("front_post", "parkerized", 0.4, 9.8, 11.9, -4.4, -4.1)
    gun.bar("front_bead", "steel", 0.16, 11.9, 12.1, -4.35, -4.15)
    gun.bar("rear_leaf", "parkerized", 0.9, 9.8, 11.7, 3.6, 3.8)
    for x in (7.7, 8.3):
        gun.box("rear_ear", "parkerized", x - 0.15, x + 0.15, 11.6, 12.1, 3.6, 3.8)
    gun.box("optic_rail", "parkerized", 6.7, 7.2, 9.3, 10.4, 5.4, 7.6)
    gun.box("optic", "black", 6.1, 7.0, 10.3, 11.4, 4.6, 8.0, marks=(screw(LEFT, 6.4, 10.9, 0.2),))
    gun.round("optic_eye", "black", 0.36, 10.85, 8.0, 9.0, 6.55)
    gun.round("optic_front", "black", 0.42, 10.85, 3.6, 4.6, 6.55)
    gun.round("optic_glass", "glass", 0.3, 10.85, 3.56, 3.7, 6.55, ends=("north",))
    return gun


def bayonet():
    gun = Gun("bayonet")
    gun.round("socket", "blued", 0.56, AXIS, -0.4, 1.8)
    gun.round("socket_ring", "blued", 0.62, AXIS, 0.4, 0.7)
    gun.bar("elbow", "blued", 0.24, 7.5, 8.4, -0.5, 0.0, ("x", 20))
    gun.bar("blade", "steel", 0.16, 7.2, 7.8, -8.4, -0.4, marks=(patch(BOTH, -7.6, -0.8, 7.42, 7.56, 0.62),))
    gun.bar("point", "steel", 0.14, 7.36, 7.74, -9.4, -8.4)
    gun.bar("tip", "steel", 0.12, 7.52, 7.7, -10.0, -9.4)
    return gun


def long_barrel():
    gun = Gun("long_barrel")
    gun.round("collar", "blued", 0.6, AXIS, -0.3, 1.0, marks=(ribs(("east", "west", "up", "down"), -0.2, 0.9, 7, 10, 0.3),))
    gun.round("tube", "blued", 0.44, AXIS, -5, -0.3).bore(0.24, AXIS, -5)
    gun.round("crown", "steel", 0.5, AXIS, -5.02, -4.6)
    return gun


def ring_sight():
    gun = Gun("ring_sight")
    gun.bar("base", "blued", 0.7, 9.5, 9.76, 2.8, 4.0, marks=(screw(TOP, 3.4, 8, 0.14),))
    gun.bar("stem", "blued", 0.24, 9.7, 10.1, 3.2, 3.5)
    radius, middle = 0.62, 10.7
    for index in range(8):
        gun.bar(f"ring_{index}", "blued", 0.62, middle + radius - 0.08, middle + radius + 0.08, 3.22, 3.48,
                ("z", 45 * index, (8, middle, 3.35)))
    return gun


def heavy_stock():
    gun = Gun("heavy_stock")
    gun.bar("pad", "leather", 1.5, 4.36, 8.02, 16.9, 17.7, marks=(ribs(BOTH + ("south",), 6, 18, 4.4, 8, 0.4),))
    gun.slab("weight_low", "blued", 1.5, (13.2, 5.62), (16.9, 4.5), 1.1, below=False,
             marks=(screw(BOTH, 13.8, 6.1, 0.15), screw(BOTH, 16.2, 6.1, 0.15)))
    gun.slab("strap", "blued", 1.46, (12.2, 8.34), (12.7, 8.3), 3.0)
    return gun


GUNS = (musket, blunderbuss, pistol, rifle, sniper_rifle, revolver, submachine_gun, machine_gun, assault_rifle,
        rocket_launcher)
ATTACHMENTS = (bayonet, long_barrel, ring_sight, heavy_stock)
RING_CENTRE = 10.7
SIGHT_SEATS = {"musket": (0, -0.25, 0), "pistol": (0, -0.25, 0), "blunderbuss": (0, 0, 0), "rifle": (0, -0.2, 1.4),
               "revolver": (0, 0.28, 1.0), "submachine_gun": (0, -0.06, 2.0), "assault_rifle": (0, 0.46, -2.6)}
STOCK_SEATS = {"musket": (0, 0, 0), "rifle": (0, 0.1, 0), "sniper_rifle": (0, 0.3, 0),
               "blunderbuss": (0, -0.5, -1.6), "assault_rifle": (0, 1.0, -0.2)}


def icon(gun):
    corners = numpy.array([part.place(numpy.array([[x, y, z] for x in (part.low[0], part.high[0])
                                                   for y in (part.low[1], part.high[1])
                                                   for z in (part.low[2], part.high[2])])) for part in gun.parts])
    seen = (corners.reshape(-1, 3) - 8) @ ICON_TURN.T
    low, high = seen.min(axis=0), seen.max(axis=0)
    scale = ICON_SIZE / max(high[0] - low[0], high[1] - low[1])
    move = -(low + high) / 2 * scale
    turn = [math.degrees(value) for value in (math.atan2(-ICON_TURN[1, 2], ICON_TURN[2, 2]),
                                              math.asin(ICON_TURN[0, 2]),
                                              math.atan2(-ICON_TURN[0, 1], ICON_TURN[0, 0]))]
    return turn, [move[0], move[1], 0], scale


def display(gun):
    held = ([0, 0, 0], gun.hold[:3], gun.hold[3])
    views = HAND | {"firstperson_righthand": held, "firstperson_lefthand": held, "gui": icon(gun)}
    return {view: {"rotation": [rounded(v) for v in turn], "translation": [rounded(v) for v in move],
                   "scale": [rounded(scale)] * 3}
            for view, (turn, move, scale) in views.items()}


def seen_from_the_eye(gun, point):
    return [rounded(arm + (move + gun.hold[3] * (value - 8)) / 16)
            for arm, move, value in zip(FIRST_PERSON_ARM, gun.hold, point)]


def view_of(gun):
    sights = {"iron": seen_from_the_eye(gun, (8, gun.sight, 8))[1]}
    if gun.name in SIGHT_SEATS:
        sights["ring"] = seen_from_the_eye(gun, (8, RING_CENTRE + SIGHT_SEATS[gun.name][1], 8))[1]
    return {"muzzle": seen_from_the_eye(gun, (8, gun.barrel, gun.muzzle)), "pull": gun.pull} | sights


def seat(move):
    return {"translation": [rounded(value / 16) for value in move], "left_rotation": [0, 0, 0, 1],
            "scale": [1, 1, 1], "right_rotation": [0, 0, 0, 1]}


def write_json(path, body):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(body, indent=1) + "\n", encoding="utf-8", newline="\n")


def slot(gun, index, names, move, shown):
    for name in names:
        write_json(ASSETS / f"models/attachment/{gun.name}/{name}.json",
                   {"parent": f"civilizations:attachment/{name}", "display": shown})
    return {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": index,
            "transformation": seat(move),
            "cases": [{"when": f"civilizations:{name}", "model": {
                "type": "minecraft:model", "model": f"civilizations:attachment/{gun.name}/{name}"}} for name in names],
            "fallback": {"type": "minecraft:empty"}}


def item(gun, shown):
    weapon = ASSETS.parents[1] / f"data/civilizations/civ_weapon/{gun.name}.json"
    if not weapon.exists():
        return
    slots_of_gun = json.loads(weapon.read_text(encoding="utf-8"))["gun"].get("slots", [])
    models = [{"type": "minecraft:model", "model": f"civilizations:item/{gun.name}",
               "tints": [{"type": "minecraft:custom_model_data", "index": index, "default": colour}
                         for index, colour in enumerate((DARK_OAK, -1))]}]
    muzzle = (0, 0, gun.muzzle)
    if gun.name == "blunderbuss":
        muzzle = (0, -0.6, gun.muzzle)
    for name in slots_of_gun:
        if name == "barrel":
            models.append(slot(gun, PLACES["barrel"], ("bayonet", "long_barrel"), muzzle, shown))
            models.append(slot(gun, PLACES["extra_1"], ("bayonet", "long_barrel"), muzzle, shown))
        if name == "sight":
            models.append(slot(gun, PLACES["sight"], ("ring_sight",), SIGHT_SEATS[gun.name], shown))
        if name == "stock":
            models.append(slot(gun, PLACES["stock"], ("heavy_stock",), STOCK_SEATS[gun.name], shown))
    if gun.name == "blunderbuss":
        models.append(slot(gun, PLACES["extra_1"], ("ring_sight",), SIGHT_SEATS[gun.name], shown))
    write_json(ASSETS / f"items/{gun.name}.json", {"model": {"type": "minecraft:composite", "models": models}})


if __name__ == "__main__":
    chosen = sys.argv[1:]
    for make in ATTACHMENTS:
        if not chosen or make.__name__ in chosen:
            print(make.__name__, *make().write("civilizations:item/musket"))
    views = {}
    for make in GUNS:
        gun = make()
        views[gun.name] = view_of(gun)
        if chosen and gun.name not in chosen:
            continue
        shown = display(gun)
        print(gun.name, *gun.write(display=shown))
        item(gun, shown)
    write_json(ASSETS / "gun_views.json", views)
