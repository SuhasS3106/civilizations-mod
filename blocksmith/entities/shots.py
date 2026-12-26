import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from craft import ShelfCraft, round_bar
from materials import BRASS, FIELD, IRON, LINEN, MADDER, OLIVE, ROPE, Skin
from steel import canvas, painted, slab

steel = painted("casing", IRON, 2)
olive = painted("bomb", OLIVE, 2)
white = painted("missile", LINEN, 3)
grey = painted("torpedo", FIELD, 1)
red = painted("warning", MADDER, 1)
brass = painted("brass", BRASS, 2)
straps = Skin("strap", lambda point: ROPE[1])
crate = canvas("parcel", 1, "x", 8)
silk = canvas("silk", 3, "x", 6)


class Shot(ShelfCraft):
    SIZES = ((64, 64), (128, 64), (128, 128), (256, 128), (256, 256))

    def __init__(self, name):
        super().__init__(name, 256)

    def tube(self, steps, skin):
        for radius, front, back in steps:
            round_bar(self, "body", radius, front, back, skin)

    def fins(self, reach, zs, skin, turn=45, thick=0.6):
        for index in range(4):
            bone = self.bone(f"fin_{self.label('turn')}", "body", (0, 0, 0), (0, 0, turn + 90 * index))
            slab(self, (-thick / 2, thick / 2), (-reach, -1), zs, skin, bone)


def bomb():
    shot = Shot("bomb")
    shot.tube(((1.6, -11, -9), (3, -9.4, -6), (3.8, -6.4, 5), (2.8, 4.6, 8), (1.6, 7.6, 12)), olive)
    shot.tube(((3.95, -4, -3),), red)
    shot.fins(5, (7, 13), olive)
    for y in (-4.4, 3.8):
        slab(shot, (-4.4, 4.4), (y, y + 0.6), (11, 13), olive)
    for x in (-4.4, 3.8):
        slab(shot, (x, x + 0.6), (-3.8, 3.8), (11, 13), olive)
    shot.save()


def shell():
    shot = Shot("shell")
    shot.tube(((0.7, -6, -4.6), (1.3, -5, -2.6), (1.8, -3, 4)), steel)
    shot.tube(((2, 2, 3),), brass)
    shot.save()


def torpedo():
    shot = Shot("torpedo")
    shot.tube(((2.2, -21, -19), (3.2, -19.6, 13), (2.4, 12.6, 16), (1.4, 15.6, 19)), grey)
    shot.tube(((3.3, -16, -11),), red)
    shot.fins(5, (13, 17), grey, 0)
    for turn in (20, 80, 140):
        blade = shot.bone(f"propeller_{turn}", "body", (0, 0, 18), (0, 0, turn))
        slab(shot, (-3.6, 3.6), (-0.7, 0.7), (-0.4, 0.4), brass, blade)
    shot.save()


def missile():
    shot = Shot("missile")
    shot.tube(((0.9, -16, -14), (1.6, -14.4, -11.6), (2.1, -12, 12)), white)
    shot.tube(((2.2, -9, -7.6), (2.2, 9, 10)), red)
    shot.tube(((1.6, 11.8, 13.4),), steel)
    shot.fins(5.4, (7, 12), steel)
    shot.fins(3.8, (-6, -3), steel)
    shot.save()


def parcel():
    shot = Shot("parcel")
    slab(shot, (-7, 7), (-5, 5), (-7, 7), crate)
    for x in (-4.4, 3.4):
        slab(shot, (x, x + 1), (-5.3, 5.3), (-7.3, 7.3), straps)
    slab(shot, (-7.3, 7.3), (-5.2, 5.2), (-0.5, 0.5), straps)
    for x in (-6.4, 6.4):
        for z in (-6.4, 6.4):
            shot.beam("cord", (x, -5, z), (x * 2, -29, z * 2), 0.5, 0.5, straps)
    slab(shot, (-15, 15), (-32, -28.6), (-15, 15), silk)
    slab(shot, (-11, 11), (-35, -31.8), (-11, 11), silk)
    slab(shot, (-6, 6), (-37, -34.8), (-6, 6), silk)
    shot.save()


for make in (bomb, shell, torpedo, missile, parcel):
    make()
