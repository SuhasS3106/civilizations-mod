import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import ShelfCraft
from materials import (
    BRASS,
    DYED,
    DYED_SAMPLE,
    FACE,
    FIELD,
    HIDE,
    IRON,
    LINEN,
    NAVAL,
    OLIVE,
    TARRED,
    Skin,
    patch_level,
    pick,
)
from steel import flat_axes, pane, slab

PREVIEW = "preview" in sys.argv
SIDES = ((-1, "right"), (1, "left"))


def cloth(name, ramp, level=2, folds=0):
    def shade(point):
        first, second = flat_axes(point)
        shift = {"up": 1, "down": -1}.get(point.face, 0)
        wear = patch_level(point, first, second, 5)
        shift += 1 if wear > 0.72 else -1 if wear < 0.25 else 0
        if point.normal != 1:
            if point.size[1] >= 5 and point.at[1] > point.size[1] - 1:
                shift -= 1
            across = 2 if point.normal == 0 else 0
            if folds and int(point.at[across]) % folds == folds - 1:
                shift -= 1
        return pick(ramp, level + shift)

    return Skin(f"{name}_{level}_{folds}", shade)


def camouflage(name, ramps):
    def shade(point):
        first, second = flat_axes(point)
        blot = patch_level(point, first, second, 4)
        ramp, level = ramps[0] if blot < 0.42 else ramps[1] if blot < 0.62 else ramps[2]
        return pick(ramp, level + {"up": 1, "down": -1}.get(point.face, 0))

    return Skin(name, shade)


def buttons(name, inner, step=3):
    def shade(point):
        middle = abs(point.at[0] - point.size[0] / 2)
        if point.face == "north" and 1.2 < middle < 2.2 and int(point.at[1]) % step == 1:
            return BRASS[3]
        return inner(point)

    return Skin(f"{name}_buttons", shade)


def emblem(name, inner):
    def shade(point):
        across = abs(point.at[0] - point.size[0] / 2)
        down = abs(point.at[1] - 5.5)
        if point.normal == 2 and 1.6 < across + down < 3.4:
            return LINEN[4]
        return inner(point)

    return Skin(f"{name}_emblem", shade)


dye = cloth("dye", DYED_SAMPLE if PREVIEW else DYED, 3)
folded_dye = cloth("dye", DYED_SAMPLE if PREVIEW else DYED, 3, 3)
leather = cloth("leather", HIDE, 1)
strap = cloth("strap", HIDE, 2)
boot = cloth("boot", TARRED, 1)
white = cloth("white", LINEN, 4)
rough = cloth("rough", LINEN, 1, 3)
brass = cloth("brass", BRASS, 2)
metal = cloth("metal", IRON, 3)
black = cloth("black", IRON, 1)


class Clothes(ShelfCraft):
    SIZES = ((64, 64), (128, 64), (128, 128), (256, 128), (256, 256))

    def __init__(self, name):
        super().__init__(f"preview_{name}" if PREVIEW else name, 256)
        self.entity.bone("body").pivot = (0, 24 if PREVIEW else 0, 0)
        self.base = 0
        root = "body" if PREVIEW else None
        self.shift = -24 if PREVIEW else 0
        self.torso = self.bone("torso", "body", (0, self.shift, 0)) if PREVIEW else "body"
        self.head = self.bone("head", root, (0, self.shift, 0))
        self.bone("hat", "head")
        for side, mark in SIDES:
            self.bone(f"{mark}_arm", root, (side * 5, 2 + self.shift, 0))
            self.bone(f"{mark}_leg", root, (side * 2, 12 + self.shift, 0))
        if PREVIEW:
            self.mannequin()

    def mannequin(self):
        face = cloth("face", FACE, 1)
        slab(self, (-4, 4), (-10, 0), (-4, 4), face, "head")
        slab(self, (-1, 1), (-3, 1), (-6, -4), face, "head")
        slab(self, (-4, 4), (0, 12), (-3, 3), rough, self.torso)
        for side, mark in SIDES:
            slab(self, (side * -1, side * 3), (-2, 10), (-2, 2), face, f"{mark}_arm")
            slab(self, (-2, 2), (0, 12), (-2, 2), rough, f"{mark}_leg")

    def dyed(self, parent):
        name = f"dye_{parent}"
        if name not in self.counter:
            self.counter[name] = 1
            self.bone(name, parent)
        return name

    def trunk(self, ys, skin, grow=0.5, dyed=False):
        bone = self.dyed(self.torso) if dyed else self.torso
        slab(self, (-4 - grow, 4 + grow), ys, (-3 - grow, 3 + grow), skin, bone)

    def sleeves(self, ys, skin, grow=0.3, dyed=False):
        for side, mark in SIDES:
            bone = self.dyed(f"{mark}_arm") if dyed else f"{mark}_arm"
            slab(self, (side * (-1 - grow), side * (3 + grow)), ys, (-2 - grow, 2 + grow), skin, bone)

    def legs(self, ys, skin, grow=0.2, dyed=False):
        for _, mark in SIDES:
            bone = self.dyed(f"{mark}_leg") if dyed else f"{mark}_leg"
            slab(self, (-2 - grow, 2 + grow), ys, (-2 - grow, 2 + grow), skin, bone)

    def hat(self, ys, skin, grow=0.5, dyed=False):
        bone = self.dyed("head") if dyed else "head"
        slab(self, (-4 - grow, 4 + grow), ys, (-4 - grow, 4 + grow), skin, bone)

    def cross_strap(self, side, skin, bone=None):
        for z in (-3.75, 3.35):
            self.tilted("strap", bone or self.torso, (0, 6, z), (0, 0, side * 36), (-0.8, -7.2, 0), (1.6, 14.4, 0.4), skin)


def tabard():
    craft = Clothes("tabard")
    craft.sleeves((-2.3, 9), rough)
    craft.legs((0, 7), cloth("hose", HIDE, 2))
    craft.legs((6.5, 12.2), leather, 0.4)
    craft.trunk((-0.3, 12.4), rough, 0.4)
    bone = craft.dyed(craft.torso)
    for z in ((-4.7, -4.3), (4.3, 4.7)):
        slab(craft, (-4.3, 4.3), (-0.6, 11), z, emblem("tabard", folded_dye), bone)
        for side, _ in SIDES:
            slab(craft, (side * 0.4, side * 4.5), (11, 17.5), z, folded_dye, bone)
    slab(craft, (-4.4, 4.4), (-1.1, -0.5), (-4.7, 4.7), dye, bone)
    craft.trunk((9.6, 11.2), leather, 1.8)
    slab(craft, (-1, 1), (9.4, 11.4), (-5.1, -4.7), brass, craft.torso)
    slab(craft, (3.4, 6), (11, 14), (-3.4, -0.6), strap, craft.torso)
    craft.hat((-10.4, -6), dye, 0.4, True)
    for side, _ in SIDES:
        slab(craft, (side * 3.6, side * 4.4), (-6, 0.2), (-3, 4.4), dye, craft.dyed("head"))
    slab(craft, (-3.6, 3.6), (-6, 0.2), (3.6, 4.4), dye, craft.dyed("head"))
    craft.save()


def frock_coat():
    craft = Clothes("frock_coat")
    craft.trunk((-0.4, 12), buttons("frock", dye), 0.5, True)
    craft.sleeves((-2.4, 7.5), dye, 0.35, True)
    craft.sleeves((7, 9.4), white, 0.7)
    craft.legs((0, 7), white)
    craft.legs((6, 12.2), black, 0.4)
    bone = craft.dyed(craft.torso)
    for side, _ in SIDES:
        slab(craft, (side * 0.6, side * 4.8), (12, 19), (3, 3.9), folded_dye, bone)
        slab(craft, (side * 4, side * 4.8), (12, 18), (-1.5, 3), folded_dye, bone)
        slab(craft, (side * 0.7, side * 2.8), (17.4, 19.1), (3.8, 4), white, craft.torso)
        slab(craft, (side * 3.4, side * 6.6), (-0.9, 0.3), (-2.4, 2.4), brass, craft.torso)
        craft.cross_strap(side, white)
    slab(craft, (-2, 2), (-1.2, 0.8), (-3.8, -3.2), white, craft.torso)
    craft.trunk((10.6, 11.8), white, 0.7)
    slab(craft, (-6.6, -4.4), (10.5, 15), (-1, 3.6), leather, craft.torso)
    craft.hat((-13, -8.4), black, 0.1)
    for turn in (0, 120, 240):
        craft.tilted("brim", "head", (0, -8.4, 0), (0, turn, 0), (-6.4, -2.6, 3.4), (12.8, 2.8, 1), black)
        craft.tilted("lace", "head", (0, -8.4, 0), (0, turn, 0), (-6.4, -3.2, 3.3), (12.8, 0.7, 1.2), white)
    slab(craft, (-5.8, 5.8), (-8.8, -8), (-5.4, 5.4), black, "head")
    slab(craft, (2.4, 4.6), (-12.6, -10.2), (-5, -4.4), dye, craft.dyed("head"))
    slab(craft, (2.9, 4.1), (-16.2, -12), (-4.8, -4), dye, craft.dyed("head"))
    slab(craft, (-2, 2), (-1.6, 1.4), (4, 5), black, "head")
    craft.save()


def field_tunic():
    craft = Clothes("field_tunic")
    tunic = cloth("tunic", NAVAL, 0)
    craft.trunk((-0.4, 14.6), buttons("tunic", tunic), 0.5)
    craft.sleeves((-2.4, 8.8), tunic, 0.35)
    craft.sleeves((7.2, 9), dye, 0.6, True)
    craft.legs((0, 8), dye, 0.25, True)
    craft.legs((7, 12.2), boot, 0.4)
    bone = craft.dyed(craft.torso)
    slab(craft, (-3.4, 3.4), (-1.3, 0.3), (-3.8, 3.8), dye, bone)
    for side, _ in SIDES:
        slab(craft, (side * 3, side * 6.8), (-1, 0), (-1.8, 1.8), dye, bone)
        slab(craft, (side * 1, side * 3.6), (9.6, 12.4), (-4.6, -3.4), leather, craft.torso)
    craft.trunk((10.2, 11.4), leather, 0.7)
    slab(craft, (-1, 1), (10, 11.6), (-4.2, -3.6), brass, craft.torso)
    craft.cross_strap(1, strap)
    slab(craft, (-3.8, 3.8), (1.2, 9.4), (3.5, 6.4), leather, craft.torso)
    slab(craft, (-4.6, 4.6), (-0.8, 1.8), (3.6, 6.2), cloth("blanket", LINEN, 1), craft.torso)
    for side, _ in SIDES:
        slab(craft, (side * 2.2, side * 3), (-1, 9.6), (3.4, 6.6), strap, craft.torso)
    craft.hat((-12, -7), dye, 0.4, True)
    slab(craft, (-3.8, 3.8), (-13.2, -12), (-3.2, 4.2), dye, craft.dyed("head"))
    craft.hat((-7.6, -6.4), black, 0.55)
    slab(craft, (-3.8, 3.8), (-7, -6.3), (-7, -4.4), black, "head")
    slab(craft, (-1, 1), (-10.6, -8.6), (-4.9, -4.3), brass, "head")
    craft.save()


def battledress():
    craft = Clothes("battledress")
    dress = cloth("dress", OLIVE, 2)
    webbing = cloth("webbing", FIELD, 4)
    helmet = cloth("helmet", OLIVE, 1)
    craft.trunk((-0.4, 13), dress, 0.5)
    craft.sleeves((-2.4, 9), dress, 0.35)
    craft.sleeves((1.4, 4.4), dye, 0.6, True)
    craft.legs((0, 9), dress, 0.25)
    craft.legs((7.4, 10), webbing, 0.4)
    craft.legs((9.4, 12.2), boot, 0.4)
    craft.trunk((10, 11.4), webbing, 0.7)
    for side, _ in SIDES:
        slab(craft, (side * 1.8, side * 3.2), (-0.8, 10), (-3.8, 3.8), webbing, craft.torso)
        slab(craft, (side * 0.8, side * 3.8), (5.6, 9.6), (-4.8, -3.4), webbing, craft.torso)
        slab(craft, (side * 2.4, side * 4.6), (11, 14), (-4.2, -2), webbing, craft.torso)
    slab(craft, (-3.6, 3.6), (0.4, 9), (3.4, 6.6), cloth("pack", FIELD, 3), craft.torso)
    slab(craft, (-3.8, 3.8), (0, 4), (3.6, 6.9), dye, craft.dyed(craft.torso))
    slab(craft, (-1.6, 1.6), (9.6, 13), (3.6, 5.6), cloth("bottle", OLIVE, 3), craft.torso)
    slab(craft, (-3.2, 3.2), (-1.4, 0.8), (-4, 3.8), dye, craft.dyed(craft.torso))
    craft.hat((-11.6, -6.6), helmet, 0.7)
    slab(craft, (-3.8, 3.8), (-12.8, -11.4), (-3.8, 3.8), helmet, "head")
    slab(craft, (-5.8, 5.8), (-7.2, -6.4), (-6, 5.8), helmet, "head")
    craft.hat((-9, -7.4), dye, 0.95, True)
    for side, _ in SIDES:
        slab(craft, (side * 4, side * 4.4), (-6.6, 0.2), (-1.6, -0.6), strap, "head")
    craft.save()


def combat_gear():
    craft = Clothes("combat_gear")
    pattern = camouflage("pattern", ((FIELD, 2), (OLIVE, 1), (FIELD, 4)))
    plate = cloth("plate", FIELD, 1)
    pouch = cloth("pouch", FIELD, 2)
    craft.trunk((-0.4, 13), pattern, 0.4)
    craft.sleeves((-2.4, 8.6), pattern, 0.3)
    craft.sleeves((8.4, 10.3), black, 0.35)
    craft.sleeves((-1, 3), dye, 0.5, True)
    craft.legs((0, 9), pattern, 0.25)
    craft.legs((9, 12.2), strap, 0.4)
    for _, mark in SIDES:
        slab(craft, (-1.8, 1.8), (4.4, 7.4), (-3, -2), black, f"{mark}_leg")
    craft.trunk((0.6, 9.6), plate, 1.1)
    for side, _ in SIDES:
        slab(craft, (side * 1.8, side * 3.8), (-1.2, 1), (-4.1, 4.1), plate, craft.torso)
    for index in range(3):
        x = -3.6 + index * 2.5
        slab(craft, (x, x + 2.2), (5.2, 9.2), (-5.4, -4), pouch, craft.torso)
    slab(craft, (-3.2, 3.2), (1.4, 4.4), (-4.5, -4), dye, craft.dyed(craft.torso))
    slab(craft, (-3.4, 3.4), (1, 9), (4, 6.8), pouch, craft.torso)
    slab(craft, (-3, 3), (1.6, 5), (6.7, 7.2), dye, craft.dyed(craft.torso))
    slab(craft, (3.4, 4.2), (-8, 3), (5, 5.8), black, craft.torso)
    craft.trunk((10.4, 11.8), black, 0.8)
    for side in (-1, 1):
        slab(craft, (side * 4.4, side * 6.4), (10.6, 14.4), (-1.6, 1.8), pouch, craft.torso)
    craft.hat((-11.4, -6.8), pattern, 0.6)
    slab(craft, (-3.6, 3.6), (-12.3, -11.2), (-3.6, 3.8), pattern, "head")
    slab(craft, (-4.7, 4.7), (-10, -7.4), (1.4, 4.9), dye, craft.dyed("head"))
    for side, _ in SIDES:
        slab(craft, (side * 4.2, side * 5.6), (-7.4, -3.6), (-1.4, 2), black, "head")
        slab(craft, (side * 4.4, side * 5.1), (-9.4, -8.2), (-2.8, 1.4), black, "head")
    slab(craft, (-1.4, 1.4), (-10.8, -8.4), (-5.8, -4.4), metal, "head")
    slab(craft, (-4.4, 4.4), (-8.6, -6.6), (-5.3, -4.4), pane("goggles"), "head")
    slab(craft, (3.6, 4.2), (-3.4, -2.8), (-5.4, -1), black, "head")
    craft.save()


for make in (tabard, frock_coat, field_tunic, battledress, combat_gear):
    make()
