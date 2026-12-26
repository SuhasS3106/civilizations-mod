import math
import zlib
from dataclasses import dataclass, replace

PALETTE = [
    (40, 30, 21),
    (60, 44, 29),
    (82, 61, 40),
    (105, 79, 51),
    (128, 98, 64),
    (152, 119, 80),
    (31, 25, 21),
    (45, 36, 29),
    (60, 48, 38),
    (76, 61, 48),
    (24, 25, 28),
    (39, 41, 46),
    (57, 60, 66),
    (79, 83, 89),
    (108, 112, 117),
    (62, 41, 28),
    (86, 58, 39),
    (111, 78, 52),
    (138, 101, 69),
    (164, 129, 93),
    (128, 114, 90),
    (156, 141, 113),
    (182, 168, 138),
    (204, 192, 163),
    (222, 213, 188),
    (84, 66, 42),
    (116, 94, 61),
    (150, 125, 84),
    (92, 34, 27),
    (120, 47, 35),
    (146, 63, 46),
    (70, 70, 68),
    (94, 94, 90),
    (120, 119, 113),
    (44, 49, 30),
    (60, 66, 41),
    (78, 85, 54),
    (97, 104, 68),
    (118, 124, 85),
    (58, 66, 74),
    (77, 86, 95),
    (98, 108, 117),
    (120, 130, 138),
    (146, 154, 160),
    (56, 62, 54),
    (74, 81, 70),
    (93, 101, 87),
    (113, 121, 105),
    (136, 143, 126),
    (84, 94, 106),
    (106, 117, 129),
    (129, 140, 151),
    (154, 163, 172),
    (182, 189, 195),
    (92, 66, 28),
    (128, 94, 42),
    (166, 126, 60),
    (202, 163, 88),
    (28, 44, 58),
    (46, 72, 92),
    (84, 120, 140),
    (160, 192, 204),
    (138, 138, 138),
    (168, 168, 168),
    (196, 196, 196),
    (222, 222, 222),
    (244, 244, 244),
    (98, 30, 34),
    (124, 38, 42),
    (150, 48, 50),
    (174, 62, 60),
    (194, 82, 76),
    (150, 104, 78),
    (189, 139, 114),
    (204, 156, 130),
]
OAK = (0, 1, 2, 3, 4, 5)
TARRED = (6, 6, 7, 8, 9, 2)
IRON = (10, 11, 12, 13, 14)
HIDE = (15, 16, 17, 18, 19)
LINEN = (20, 21, 22, 23, 24)
ROPE = (25, 26, 27)
MADDER = (28, 29, 30)
STONE = (31, 32, 33)
OLIVE = (34, 35, 36, 37, 38)
NAVAL = (39, 40, 41, 42, 43)
FIELD = (44, 45, 46, 47, 48)
SKY = (49, 50, 51, 52, 53)
BRASS = (54, 55, 56, 57)
GLASS = (58, 59, 60, 61)
DYED = (62, 63, 64, 65, 66)
DYED_SAMPLE = (67, 68, 69, 70, 71)
FACE = (72, 73, 74)
CLEAR = -1
AXES = "xyz"
NORMALS = {"up": 1, "down": 1, "north": 2, "south": 2, "west": 0, "east": 0}


@dataclass(frozen=True)
class Point:
    face: str
    at: tuple[float, float, float]
    size: tuple[float, float, float]
    seed: int

    @property
    def normal(self):
        return NORMALS[self.face]

    def chance(self, *key):
        return zlib.crc32(repr((self.seed, *key)).encode()) / 2**32


@dataclass(frozen=True)
class Skin:
    name: str
    shade: object
    seed: int = 0

    def variant(self, seed):
        return replace(self, seed=seed)

    def __call__(self, point):
        return self.shade(point)


def pick(ramp, level):
    return ramp[max(0, min(len(ramp) - 1, level))]


def longest(size):
    return max(range(3), key=lambda axis: size[axis])


def streak(point, line, along):
    offset = int(point.chance("offset", line) * 13)
    return point.chance("streak", line, (int(along) + offset) // 7)


def end_grain(point, ramp, level):
    across = [axis for axis in range(3) if axis != point.normal]
    distance = max(abs(point.at[axis] - point.size[axis] / 2) for axis in across)
    return pick(ramp, level + (1 if int(distance) % 2 else 0))


def cross_axis(point, grain):
    return next(axis for axis in range(3) if axis not in (point.normal, grain))


def edge_shift(point, axis):
    position, size = point.at[axis], point.size[axis]
    if size < 3:
        return 0
    if position < 1:
        return 1
    return -1 if position > size - 1 else 0


def beam_level(point, grain):
    axis = cross_axis(point, grain)
    along = point.at[grain]
    value = streak(point, (point.face, int(point.at[axis])), along)
    level = 1 if value > 0.82 else -1 if value < 0.24 else 0
    if point.size[grain] > 6 and not 1 <= along <= point.size[grain] - 1:
        level -= 1
    return level + edge_shift(point, axis)


def beam(name, ramp, level, axis=None):
    def shade(point):
        grain = AXES.index(axis) if axis else longest(point.size)
        if point.normal == grain:
            return end_grain(point, ramp, level)
        return pick(ramp, level + beam_level(point, grain))

    return Skin(name, shade)


def boards(name, ramp, level, along, width=5, joint=34, nail=IRON[1], butt=None):
    grain = AXES.index(along)

    def shade(point):
        if point.normal == grain:
            return end_grain(point, ramp, level) if butt is None else pick(ramp, butt)
        axis = cross_axis(point, grain)
        across, length = point.at[axis], point.at[grain]
        if point.size[axis] < 4:
            return pick(ramp, level - 1 + beam_level(point, grain))
        board = int(across // width)
        row = int(across - board * width)
        if row == width - 1 and across < point.size[axis] - 1:
            return pick(ramp, level - 2)
        tone = point.chance("tone", board)
        shift = 1 if tone > 0.72 else -1 if tone < 0.25 else 0
        cut = int(length + point.chance("cut", board) * joint) % joint
        if joint < point.size[grain] and cut == 0:
            return pick(ramp, level - 2)
        near_end = int(length) == 1 or int(length) == int(point.size[grain]) - 2
        near_cut = joint < point.size[grain] and cut in (2, joint - 2)
        if row == (width - 1) // 2 and (near_end or near_cut):
            return nail
        value = streak(point, (point.face, int(across)), length)
        grainy = 1 if value > 0.86 else -1 if value < 0.2 else 0
        return pick(ramp, level + shift + grainy)

    return Skin(name, shade)


def plank(name, ramp, level, axis):
    wood = beam(name, ramp, level, axis)
    grain = AXES.index(axis)

    def shade(point):
        if point.normal != grain:
            across = cross_axis(point, grain)
            margin = min(point.at[across], point.size[across] - point.at[across])
            if margin < 1:
                return pick(ramp, level - 2)
        return wood(point)

    return Skin(name, shade)


def iron(name="iron", level=2, studs=0):
    def shade(point):
        across = [axis for axis in range(3) if axis != point.normal]
        across.sort(key=lambda axis: point.size[axis])
        short, long = across
        position, reach = point.at[short], point.size[short]
        if studs and reach >= 3:
            step = int(point.at[long]) % studs
            middle = int(reach / 2)
            if step == studs // 2 and int(position) == middle:
                return IRON[4]
            if step == studs // 2 + 1 and int(position) == middle:
                return IRON[0]
        value = point.chance(point.face, int(point.at[short]), int(point.at[long] / 2))
        shift = 1 if value > 0.86 else -1 if value < 0.16 else 0
        if reach >= 3:
            shift += 1 if position < 1 else -1 if position > reach - 1 else 0
        return pick(IRON, level + shift)

    return Skin(f"{name}_{level}_{studs}", shade)


def rope(name="rope"):
    def shade(point):
        long = longest(point.size)
        if point.normal == long:
            return ROPE[0]
        turn = int(point.at[long] + sum(point.at[axis] for axis in range(3) if axis != long)) % 3
        return ROPE[turn]

    return Skin(name, shade)


def mix(start, end, fraction):
    return start + (end - start) * fraction * fraction * (3 - 2 * fraction)


def patch_level(point, first, second, cell):
    column, row = point.at[first] / cell, point.at[second] / cell
    left, top = int(column), int(row)
    corners = [[point.chance("blot", left + a, top + b) for a in (0, 1)] for b in (0, 1)]
    upper, lower = (mix(*pair, column - left) for pair in corners)
    speckle = point.chance("fur", int(column * cell / 2), int(row * cell)) - 0.5
    return mix(upper, lower, row - top) + 0.18 * speckle


def hide(name, level, hem=None, hem_depth=3):
    def shade(point):
        across = [axis for axis in range(3) if axis != point.normal]
        blot = patch_level(point, *across, 8)
        shift = 1 if blot > 0.62 else -1 if blot < 0.38 else 0
        if hem is not None and point.normal != hem:
            left = point.size[hem] - point.at[hem]
            other = next(axis for axis in range(3) if axis not in (hem, 1))
            ragged = point.chance("hem", int(point.at[other] / 2)) * hem_depth
            if left < ragged:
                return CLEAR
            if left < ragged + 1:
                shift -= 1
        if point.chance("hair", *(int(value) for value in point.at)) > 0.93:
            shift -= 1
        margins = [min(point.at[axis], point.size[axis] - point.at[axis]) for axis in across]
        if min(margins) < 1 and min(point.size[axis] for axis in across) > 4:
            stitch = int(sum(point.at[axis] for axis in across)) % 4
            return pick(HIDE, 4 if stitch == 0 else level - 1)
        return pick(HIDE, level + shift)

    return Skin(f"{name}_{level}_{hem}_{hem_depth}", shade)


def linen(name, seam_axis, seam=14, level=3, stripes=None):
    line = AXES.index(seam_axis)

    def shade(point):
        if point.normal == line:
            return pick(LINEN, level - 2)
        other = cross_axis(point, line)
        position = point.at[line]
        crease = point.chance("crease", int(position), (int(point.at[other]) + int(position) * 5) // 9)
        shift = 1 if crease > 0.88 else -1 if crease < 0.16 else 0
        if seam and int(position) % seam == seam - 1:
            shift = -2 if int(point.at[other]) % 3 else -1
        if stripes and int(position / stripes) % 2:
            return pick(MADDER, 1 + (shift if shift > -2 else -1))
        return pick(LINEN, level + shift)

    return Skin(name, shade)


def staves(name, level, hoops):
    wood = boards(f"{name}_wood", OAK, level, "y", width=3, joint=99, nail=OAK[level])

    def shade(point):
        height = point.at[1] / point.size[1]
        if point.normal != 1 and any(abs(height - hoop) < 0.6 / point.size[1] for hoop in hoops):
            return IRON[2]
        return wood(point)

    return Skin(name, shade)


def stone(name="stone"):
    def shade(point):
        value = point.chance(point.face, *(int(value / 2) for value in point.at))
        return STONE[0 if value < 0.25 else 2 if value > 0.7 else 1]

    return Skin(name, shade)


def tyred(name, ramp, level):
    wood = beam(f"{name}_wood", ramp, level, "z")
    tyre = iron(f"{name}_tyre", 2)

    def shade(point):
        if point.face == "up" or (point.normal != 1 and point.at[1] < 1):
            return tyre(point)
        return wood(point)

    return Skin(name, shade)


def grille(name, step=4):
    def shade(point):
        across = [axis for axis in range(3) if axis != point.normal]
        margin = min(min(point.at[axis], point.size[axis] - point.at[axis]) for axis in across)
        flat = min(range(3), key=lambda axis: point.size[axis])
        if margin < 1.5 or point.normal != flat:
            return IRON[2 if margin > 1 else 3]
        bar = any(int(point.at[axis] - 1.5) % step == step - 1 for axis in across)
        return IRON[3] if bar else OAK[0]

    return Skin(name, shade)


def ring(name, thickness):
    metal = iron(f"{name}_metal", 3)

    def inside(point):
        if point.normal != 2:
            return False
        half = point.size[0] / 2
        reach = math.hypot(point.at[0] - half, point.at[1] - half)
        return half - thickness < reach < half

    return cutout(name, metal, inside)


def lateen(name, inner, drop):
    def below_yard(point):
        return point.normal != 1 and point.at[1] >= drop * (1 - point.at[2] / point.size[2])

    return cutout(name, inner, below_yard)


def shield(name, field, sign):
    def shade(point):
        reach = math.hypot(*(point.at[axis] - point.size[axis] / 2 for axis in (1, 2)))
        if reach < 1.6:
            return IRON[4]
        if reach > point.size[1] / 2 - 1:
            return IRON[2]
        quarter = (point.at[1] < point.size[1] / 2) == (point.at[2] < point.size[2] / 2)
        return field if quarter else sign

    return disc(name, Skin(f"{name}_field", shade))


def disc(name, inner):
    def inside(point):
        return point.normal == 0 and math.hypot(*(point.at[axis] - point.size[axis] / 2 for axis in (1, 2))) < point.size[1] / 2

    return cutout(name, inner, inside)


def cutout(name, inner, keep):
    def shade(point):
        return inner(point) if keep(point) else CLEAR

    return Skin(name, shade)
