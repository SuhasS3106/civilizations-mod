import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/civilizations"
CENTRE = 8
DENSITY = 2
TINTS = {"wood": 0, "steel": 1}
TEXTURES = ("wood", "steel", "dark", "brass", "polymer", "olive", "glass", "canvas")
SIDES = ("north", "south", "east", "west", "up", "down")
DISPLAY = {
    "thirdperson_righthand": ([0, 0, 0], [0, 1, -2], 0.9),
    "thirdperson_lefthand": ([0, 0, 0], [0, 1, -2], 0.9),
    "firstperson_righthand": ([0, 0, 0], [0, 2.5, -5], 0.6),
    "firstperson_lefthand": ([0, 0, 0], [0, 2.5, -5], 0.6),
    "gui": ([30, -60, 0], [0.5, 0.5, 0], 0.55),
    "ground": ([0, 0, 0], [0, 2, 0], 0.5),
    "fixed": ([0, 90, 0], [0, 0, 0], 0.6),
    "head": ([0, 0, 0], [0, 14, 0], 0.8),
}


def rounded(value):
    return round(value, 3)


def face_uv(side, size, seed):
    wide, tall, long = size
    across, along = {"north": (wide, tall), "south": (wide, tall), "east": (long, tall), "west": (long, tall),
                     "up": (long, wide), "down": (long, wide)}[side]
    width, height = min(16, across * DENSITY), min(16, along * DENSITY)
    left = random.Random(f"{seed}{side}").uniform(0, 16 - width) // 1
    return [rounded(left), 0, rounded(left + width), rounded(height)]


class Gun:
    def __init__(self, name):
        self.name = name
        self.elements = []

    def box(self, name, texture, x0, x1, y0, y1, z0, z1, axis=None, angle=0, origin=None):
        faces = {}
        for side in SIDES:
            face = {"uv": face_uv(side, (x1 - x0, y1 - y0, z1 - z0), name), "texture": f"#{texture}"}
            if side in ("up", "down"):
                face["rotation"] = 90
            if texture in TINTS:
                face["tintindex"] = TINTS[texture]
            faces[side] = face
        element = {"name": name, "from": [rounded(v) for v in (x0, y0, z0)], "to": [rounded(v) for v in (x1, y1, z1)]}
        if axis:
            middle = origin or [(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2]
            element["rotation"] = {"origin": [rounded(v) for v in middle], "axis": axis, "angle": angle}
        element["faces"] = faces
        self.elements.append(element)
        return self

    def bar(self, name, texture, width, y0, y1, z0, z1, axis=None, angle=0, origin=None):
        return self.box(name, texture, CENTRE - width / 2, CENTRE + width / 2, y0, y1, z0, z1, axis, angle, origin)

    def tube(self, name, texture, radius, y, z0, z1, x=CENTRE):
        if radius >= 1.2:
            flat = radius * 0.414
            for index, (wide, tall) in enumerate(((radius, flat), (flat, radius))):
                sides = (texture, x - wide, x + wide, y - tall, y + tall)
                self.box(f"{name}_{index}", *sides, z0, z1)
                self.box(f"{name}_round_{index}", *sides, z0 + 0.02, z1 - 0.02, "z", 45)
            return self
        side = radius * 0.92
        self.box(name, texture, x - side, x + side, y - side, y + side, z0, z1)
        slim = radius * 0.9
        return self.box(f"{name}_round", texture, x - slim, x + slim, y - slim, y + slim, z0 + 0.02, z1 - 0.02, "z", 45)

    def muzzle(self, radius, y, z):
        return self.bar("bore", "dark", radius * 1.1, y - radius * 0.55, y + radius * 0.55, z - 0.06, z + 0.2)

    def guard(self, texture, y0, y1, z0, z1):
        self.bar("guard_floor", texture, 0.7, y0, y0 + 0.3, z0, z1)
        self.bar("guard_front", texture, 0.7, y0 + 0.3, y1, z0, z0 + 0.3)
        self.bar("guard_back", texture, 0.7, y0 + 0.3, y1, z1 - 0.3, z1)
        middle = (z0 + z1) / 2
        return self.bar("trigger", "dark", 0.4, y0 + 0.6, y1 + 0.2, middle, middle + 0.35, "x", -22.5)

    def bands(self, texture, width, y0, y1, *places):
        for index, z in enumerate(places):
            self.bar(f"band_{index}", texture, width, y0, y1, z, z + 0.7)
        return self

    def post_sight(self, y, z, height=0.8):
        return self.bar("front_sight", "dark", 0.35, y, y + height, z, z + 0.7)

    def notch_sight(self, y, z):
        self.bar("rear_base", "dark", 1.3, y, y + 0.3, z, z + 1)
        self.box("rear_left", "dark", 7.35, 7.75, y + 0.3, y + 0.8, z, z + 0.5)
        return self.box("rear_right", "dark", 8.25, 8.65, y + 0.3, y + 0.8, z, z + 0.5)

    def write(self):
        body = {
            "gui_light": "front",
            "textures": {name: f"civilizations:item/gun/{name}" for name in TEXTURES} | {
                "metal": "civilizations:item/gun/steel", "particle": "civilizations:item/gun/steel"},
            "elements": self.elements,
            "display": {view: {"rotation": turn, "translation": move, "scale": [scale] * 3}
                        for view, (turn, move, scale) in DISPLAY.items()},
        }
        if self.name != "musket":
            body = {"parent": "civilizations:item/musket", "elements": self.elements}
        path = ASSETS / f"models/item/{self.name}.json"
        path.write_text(json.dumps(body, indent=1) + "\n", encoding="utf-8", newline="\n")


def flintlock(gun, metal="brass"):
    gun.box("lock_plate", "dark", 8.9, 9.3, 7.4, 8.8, 3.2, 7.6)
    gun.box("pan", "steel", 9.1, 9.9, 8.6, 9, 4, 5.1)
    gun.box("frizzen", "steel", 9.1, 9.8, 9, 10.5, 3.8, 4.15, "x", 22.5)
    gun.box("cock", "dark", 9.15, 9.6, 8.4, 10.4, 6, 6.6, "x", -22.5)
    gun.box("cock_jaw", "steel", 9.05, 9.75, 10.1, 10.6, 5.1, 6.3)
    gun.box("flint", "dark", 9.2, 9.6, 10.2, 10.45, 4.6, 5.2)
    gun.box("side_plate", metal, 6.8, 7.1, 7.6, 8.5, 3.6, 7.2)


def long_stock(gun, plate):
    gun.bar("wrist", "wood", 1.9, 6.5, 8.7, 6.5, 9.4)
    gun.bar("wrist_drop", "wood", 1.8, 5.6, 7.9, 8.4, 11.4, "x", 22.5)
    gun.bar("comb", "wood", 2.1, 6, 8.2, 10.6, 17)
    gun.bar("butt", "wood", 2.2, 4.8, 6.2, 11.4, 17)
    gun.bar("toe", "wood", 2.1, 3.8, 5, 13.4, 17)
    gun.bar("butt_plate", plate, 2.3, 3.7, 8.3, 17, 17.4)


def musket():
    gun = Gun("musket")
    gun.tube("barrel", "steel", 0.8, 8.75, -14, 5.6).muzzle(0.8, 8.75, -14)
    gun.bar("breech", "steel", 1.7, 7.9, 9.6, 3.4, 6.6)
    gun.bar("forestock", "wood", 2, 7, 8.4, -11, 6.6)
    gun.bar("fore_belly", "wood", 1.5, 6.5, 7, -9, 6.6)
    gun.bar("ramrod", "dark", 0.5, 6.55, 7.05, -13.4, -9)
    gun.bands("brass", 2.2, 6.4, 9.6, -11, -5.4, 0.4)
    gun.post_sight(9.5, -13.2, 0.6)
    flintlock(gun)
    gun.guard("brass", 5, 6.6, 5.2, 8.4)
    long_stock(gun, "brass")
    return gun


def blunderbuss():
    gun = Gun("blunderbuss")
    gun.tube("barrel", "brass", 1, 8.75, -5, 5.4)
    gun.tube("flare", "brass", 1.35, 8.75, -7, -5)
    gun.tube("mouth", "brass", 1.85, 8.75, -8.4, -7).muzzle(1.85, 8.75, -8.4)
    gun.bar("breech", "steel", 2, 7.8, 9.8, 3.4, 6.6)
    gun.bar("forestock", "wood", 2.2, 6.8, 8.4, -4, 6.6)
    gun.bands("steel", 2.5, 6.6, 9.9, -4, 0.6)
    flintlock(gun)
    gun.guard("brass", 5, 6.6, 5.2, 8.4)
    long_stock(gun, "brass")
    return gun


def pistol():
    gun = Gun("pistol")
    gun.tube("barrel", "steel", 0.8, 8.75, -3, 5.6).muzzle(0.8, 8.75, -3)
    gun.bar("breech", "steel", 1.7, 7.9, 9.6, 3.6, 6.6)
    gun.bar("forestock", "wood", 2, 6.9, 8.4, -1.6, 8)
    gun.bar("ramrod", "dark", 0.5, 6.5, 7, -2.6, 2)
    gun.bands("brass", 2.2, 6.4, 9.6, -1.6)
    flintlock(gun)
    gun.guard("brass", 5, 6.9, 4.6, 7.6)
    gun.bar("wrist", "wood", 1.9, 6.2, 8.5, 7, 9.4)
    gun.bar("grip", "wood", 1.8, 2.8, 7.6, 7.6, 9.8, "x", -22.5, [8, 7.4, 8.6])
    gun.bar("pommel", "brass", 2.2, 2, 3.1, 9, 11.8, "x", -22.5)
    return gun


def rifle():
    gun = Gun("rifle")
    gun.tube("barrel", "steel", 0.62, 8.8, -14, 4).muzzle(0.62, 8.8, -14)
    gun.bar("forestock", "wood", 2, 7, 8.6, -8.6, 5)
    gun.bar("handguard", "wood", 1.7, 8.6, 9.5, -7.6, 1.6)
    gun.bands("dark", 2.2, 6.8, 9.6, -8.9, -3)
    gun.bar("nose", "dark", 1.5, 7.6, 8.4, -10, -8.6)
    gun.post_sight(9.4, -13.4)
    gun.bar("receiver", "steel", 1.8, 7.8, 9.5, 2, 9)
    gun.bar("bolt", "dark", 0.9, 9, 9.8, 4.2, 9.8)
    gun.box("bolt_arm", "steel", 8.8, 10.6, 8.7, 9.2, 7.4, 7.9, "z", -22.5)
    gun.box("bolt_knob", "steel", 10.2, 11.1, 7.8, 8.7, 7.2, 8.1)
    gun.notch_sight(9.5, 1.4)
    gun.bar("magazine", "dark", 1.4, 5.2, 7.2, 3.4, 6.2)
    gun.guard("dark", 5.2, 6.8, 6.2, 8.9)
    long_stock(gun, "dark")
    gun.bar("grip", "wood", 1.7, 4.9, 6.8, 9, 10.4, "x", -22.5)
    return gun


def sniper_rifle():
    gun = rifle()
    gun.name = "sniper_rifle"
    hidden = ("rear_base", "rear_left", "rear_right", "handguard")
    gun.elements = [element for element in gun.elements if element["name"] not in hidden]
    gun.tube("scope", "dark", 0.75, 11.2, 0.4, 8.2)
    gun.tube("scope_front", "dark", 1.05, 11.2, -1.6, 0.4)
    gun.tube("scope_back", "dark", 0.95, 11.2, 8.2, 9.6)
    gun.bar("scope_glass", "glass", 1.3, 10.55, 11.85, -1.66, -1.4)
    gun.bar("scope_eye", "glass", 1.1, 10.65, 11.75, 9.4, 9.66)
    gun.bar("scope_turret", "steel", 0.8, 11.9, 12.6, 4, 4.9)
    gun.box("scope_dial", "steel", 8.7, 9.4, 10.8, 11.6, 4, 4.9)
    for index, z in enumerate((2, 6.6)):
        gun.bar(f"scope_ring_{index}", "steel", 1.8, 9.4, 12, z, z + 0.8)
    gun.bar("cheek_rest", "wood", 1.8, 8.2, 9, 11.4, 15.6)
    for index, x in enumerate((7.1, 8.5)):
        gun.box(f"bipod_{index}", "dark", x, x + 0.4, 6.6, 7.1, -8, -2.8)
    return gun


def revolver():
    gun = Gun("revolver")
    gun.tube("barrel", "steel", 0.65, 8.75, -3, 3.2).muzzle(0.65, 8.75, -3)
    gun.bar("ejector", "steel", 0.7, 7.3, 8, -1.6, 3.2)
    gun.bar("top_strap", "steel", 1, 9.6, 10.2, 2.6, 7.4)
    gun.tube("cylinder", "dark", 1.35, 8.35, 3.3, 6.5)
    for index, (x, y) in enumerate(((6.95, 8.35), (9.05, 8.35), (7.5, 9.25), (8.5, 9.25))):
        gun.box(f"chamber_{index}", "steel", x - 0.25, x + 0.25, y - 0.25, y + 0.25, 3.2, 3.6)
    gun.bar("frame_floor", "steel", 1.2, 6.4, 7, 2.6, 7.4)
    gun.bar("frame_front", "steel", 1.2, 6.8, 9.8, 2.6, 3.2)
    gun.bar("frame_back", "steel", 1.4, 6.6, 9.8, 6.6, 8.4)
    gun.bar("hammer", "dark", 0.5, 9.2, 10.9, 8, 8.7, "x", -22.5)
    gun.bar("hammer_spur", "dark", 0.7, 10.5, 10.9, 8.2, 9.4)
    gun.post_sight(9.4, -2.6)
    gun.guard("brass", 4.9, 6.5, 3.8, 6.8)
    gun.bar("grip", "wood", 1.7, 2.9, 7.6, 7, 9.2, "x", -22.5, [8, 7.4, 8])
    gun.bar("grip_cap", "brass", 1.8, 2.5, 3, 8.8, 11, "x", -22.5)
    return gun


def submachine_gun():
    gun = Gun("submachine_gun")
    gun.tube("barrel", "steel", 0.55, 8.7, -6.4, -4.4).muzzle(0.55, 8.7, -6.4)
    gun.tube("jacket", "dark", 1, 8.7, -5, 2.6)
    for index in range(5):
        gun.bar(f"slot_{index}", "steel", 2.02, 8.4, 9, -4.4 + index * 1.4, -3.7 + index * 1.4)
    gun.post_sight(9.6, -4.6)
    gun.tube("receiver", "steel", 1.15, 8.7, 2.6, 10)
    gun.bar("lower", "dark", 1.7, 6.8, 8, 2.6, 9.8)
    gun.box("charging_handle", "dark", 8.9, 10.2, 8.8, 9.3, 4.6, 5.1)
    gun.box("ejection_port", "dark", 9, 9.2, 8.3, 9.3, 3, 4.4)
    gun.notch_sight(9.8, 7.8)
    gun.bar("magazine_well", "dark", 1.5, 5.8, 7, 2.9, 5.1)
    gun.bar("magazine", "steel", 1.1, 0.8, 6, 3.1, 4.9)
    gun.bar("magazine_foot", "dark", 1.3, 0.4, 0.9, 3, 5)
    gun.guard("dark", 5.2, 6.9, 5.4, 7.8)
    gun.bar("grip", "wood", 1.5, 3.4, 7, 7.8, 9.5, "x", -22.5)
    gun.bar("wrist", "wood", 1.7, 6.6, 8.2, 9.6, 12)
    gun.bar("comb", "wood", 1.9, 5.8, 8.2, 11.6, 16.2)
    gun.bar("butt", "wood", 1.9, 4.4, 5.9, 12.8, 16.2)
    gun.bar("butt_plate", "dark", 2, 4.3, 8.3, 16.2, 16.6)
    return gun


def machine_gun():
    gun = Gun("machine_gun")
    gun.tube("barrel", "steel", 0.6, 8.6, -14.6, -12).muzzle(0.6, 8.6, -14.6)
    gun.tube("jacket", "olive", 1.5, 8.6, -12.4, 1.8)
    for index, z in enumerate((-12.6, -8, -3.4, 1.2)):
        gun.tube(f"jacket_ring_{index}", "dark", 1.68, 8.6, z, z + 0.6)
    gun.bar("water_cap", "brass", 0.8, 10.2, 10.8, -1.2, -0.4)
    gun.bar("receiver", "dark", 3, 6.4, 10.2, 1.8, 10)
    gun.bar("feed_cover", "steel", 3.2, 10.2, 10.8, 2.6, 7)
    gun.bar("side_plate", "steel", 3.2, 7, 9.4, 7.4, 9.4)
    gun.box("belt", "canvas", 9.5, 12, 7.6, 8.8, 3.6, 5.8)
    gun.box("belt_drop", "canvas", 11.6, 12.1, 3.6, 8.2, 3.6, 5.8)
    for index in range(4):
        gun.box(f"round_{index}", "brass", 9.9 + index * 0.55, 10.2 + index * 0.55, 8.6, 9.1, 3, 6)
    gun.box("ammunition_box", "olive", 10.4, 13.2, 1.4, 4, 2.6, 6.8)
    gun.box("box_lid", "dark", 10.3, 13.3, 3.7, 4.1, 2.5, 6.9)
    gun.bar("grip_bar", "steel", 3.4, 9.2, 9.7, 10, 11)
    for index, x in enumerate((6.4, 8.8)):
        gun.box(f"grip_{index}", "wood", x, x + 0.8, 6.4, 9.6, 10.6, 11.6)
    gun.bar("thumb_trigger", "brass", 1, 7.4, 8.6, 10, 10.4)
    gun.post_sight(10.1, -11.8, 1)
    gun.notch_sight(10.8, 7.4)
    gun.bar("cradle", "dark", 1.8, 5.2, 6.8, -0.6, 3.6)
    gun.bar("leg_front", "olive", 0.8, 0.2, 6, -1, -0.2, "x", -22.5, [8, 5.6, 0])
    for index, (x, angle) in enumerate(((6.8, -22.5), (8.4, 22.5))):
        gun.box(f"leg_{index}", "olive", x, x + 0.8, 0.2, 5.8, 2.6, 3.4, "z", angle, [8, 5.6, 3])
    return gun


def assault_rifle():
    gun = Gun("assault_rifle")
    gun.tube("barrel", "steel", 0.5, 8.7, -10, -3).muzzle(0.5, 8.7, -10)
    gun.tube("flash_hider", "dark", 0.72, 8.7, -11.6, -9.8).muzzle(0.72, 8.7, -11.6)
    gun.bar("gas_block", "dark", 1, 8.3, 10.2, -6.4, -5.6)
    gun.bar("front_sight", "dark", 0.3, 10.2, 11.2, -6.2, -5.8)
    for index, x in enumerate((7.35, 8.45)):
        gun.box(f"sight_ear_{index}", "dark", x, x + 0.2, 10.1, 11.3, -6.3, -5.7)
    gun.bar("handguard", "polymer", 2, 7.5, 9.7, -5, 1.6)
    gun.bar("handguard_low", "polymer", 1.5, 7, 7.5, -4.8, 1.6)
    for index in range(4):
        gun.bar(f"vent_{index}", "dark", 2.06, 8.7, 9.2, -4.2 + index * 1.4, -3.4 + index * 1.4)
    gun.bar("upper", "dark", 1.8, 8.1, 9.8, 1.6, 9.8)
    gun.bar("lower", "steel", 1.6, 6.7, 8.1, 2, 9.4)
    gun.box("ejection_port", "steel", 8.8, 8.98, 8.4, 9.3, 3.8, 6)
    gun.box("forward_assist", "steel", 8.8, 9.4, 8.6, 9.2, 7.6, 8.2)
    gun.bar("rail", "steel", 1.1, 9.8, 10.2, 1.8, 9.2)
    for index in range(5):
        gun.bar(f"rail_tooth_{index}", "dark", 1.3, 10.1, 10.4, 2 + index * 1.5, 2.8 + index * 1.5)
    gun.bar("optic_base", "dark", 1.3, 10.3, 10.8, 3.6, 6.8)
    gun.box("optic_left", "dark", 7.2, 7.5, 10.8, 12.4, 3.8, 6.6)
    gun.box("optic_right", "dark", 8.5, 8.8, 10.8, 12.4, 3.8, 6.6)
    gun.bar("optic_top", "dark", 1.6, 12.4, 12.7, 3.8, 6.6)
    gun.bar("optic_glass", "glass", 1, 10.8, 12.4, 4.2, 4.4)
    gun.bar("magazine_well", "steel", 1.5, 6.1, 6.8, 2.4, 5)
    gun.bar("magazine_top", "dark", 1.2, 3.8, 6.4, 2.6, 4.8)
    gun.bar("magazine_bottom", "dark", 1.2, 1.4, 4.4, 2.1, 4.3, "x", 22.5, [8, 4.2, 3.7])
    gun.guard("dark", 5.2, 6.8, 5.2, 7.6)
    gun.bar("grip", "polymer", 1.4, 3, 7, 7.6, 9.2, "x", -22.5, [8, 6.8, 8.2])
    gun.tube("buffer_tube", "dark", 0.65, 8.7, 9.8, 13.6)
    gun.bar("stock_top", "polymer", 1.6, 7.8, 9.7, 11.6, 16.4)
    gun.bar("stock_strut", "polymer", 1.2, 5.8, 7, 12.4, 16.2, "x", 22.5)
    gun.bar("stock_back", "polymer", 1.6, 5, 9.7, 15.4, 16.6)
    gun.bar("butt_pad", "dark", 1.7, 4.9, 9.8, 16.6, 17)
    return gun


def rocket_launcher():
    gun = Gun("rocket_launcher")
    gun.tube("tube", "olive", 1.25, 9.4, -7, 13)
    gun.tube("heat_shield", "wood", 1.5, 9.4, 1, 6.6)
    for index, z in enumerate((-7.2, -1, 9.8)):
        gun.tube(f"ring_{index}", "dark", 1.42, 9.4, z, z + 0.6)
    gun.tube("nozzle", "dark", 1.5, 9.4, 13, 14.6)
    gun.tube("nozzle_mouth", "dark", 1.9, 9.4, 14.6, 16)
    gun.bar("nozzle_bore", "steel", 1.8, 8.5, 10.3, 15.9, 16.1)
    gun.tube("warhead_neck", "steel", 0.8, 9.4, -8.6, -7)
    gun.tube("warhead_base", "olive", 1.3, 9.4, -10, -8.6)
    gun.tube("warhead", "olive", 1.75, 9.4, -12.4, -10)
    gun.tube("warhead_front", "olive", 1.2, 9.4, -14, -12.4)
    gun.tube("fuse", "brass", 0.55, 9.4, -15.4, -14)
    gun.bar("front_grip", "wood", 1.3, 5, 8.4, -0.4, 1, "x", -22.5)
    gun.bar("grip_mount", "dark", 1.3, 7.4, 8.4, 3.4, 8)
    gun.bar("grip", "wood", 1.4, 4, 7.8, 6.4, 7.9, "x", -22.5)
    gun.guard("dark", 5.9, 7.5, 3.6, 6)
    gun.box("sight_mount", "dark", 6.2, 6.9, 9.6, 11.6, 0.6, 1.8)
    gun.box("sight", "dark", 5.9, 7.1, 11.4, 12.8, -1, 3.4)
    gun.box("sight_glass", "glass", 6.1, 6.9, 11.6, 12.6, -1.08, -0.9)
    gun.bar("iron_sight", "dark", 0.3, 10.6, 11.8, -5.6, -5.1)
    return gun


def shade(colour, factor):
    return tuple(max(0, min(255, round(channel * factor))) for channel in colour) + (255,)


def surface(name, colour, grain, edge=1.08, streaks=False, patches=0.0):
    source = random.Random(name)
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        row = source.uniform(-grain, grain)
        for x in range(16):
            if streaks and source.random() < 0.18:
                row = source.uniform(-grain, grain)
            noise = row if streaks else source.uniform(-grain, grain)
            light = edge if y == 0 else 1 - 0.012 * y
            worn = 1 + patches if patches and source.random() < 0.06 else 1
            image.putpixel((x, y), shade(colour, (light + noise) * worn))
    path = ASSETS / f"textures/item/gun/{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def textures():
    surface("wood", (244, 226, 200), 0.13, 1.05, streaks=True)
    surface("steel", (150, 154, 160), 0.045, 1.28, streaks=True)
    surface("dark", (62, 64, 70), 0.06, 1.35, patches=0.25)
    surface("brass", (196, 150, 66), 0.06, 1.25, streaks=True)
    surface("polymer", (48, 50, 50), 0.05, 1.3)
    surface("olive", (88, 94, 58), 0.05, 1.22, patches=0.2)
    surface("glass", (92, 150, 178), 0.05, 1.5)
    surface("canvas", (168, 150, 108), 0.09, 1.15)


GUNS = (musket, blunderbuss, pistol, rifle, sniper_rifle, revolver, submachine_gun, machine_gun, assault_rifle,
        rocket_launcher)

if __name__ == "__main__":
    textures()
    for make in GUNS:
        gun = make()
        gun.write()
        low = min(min(element["from"]) for element in gun.elements)
        high = max(max(element["to"]) for element in gun.elements)
        print(gun.name, len(gun.elements), low, high)
