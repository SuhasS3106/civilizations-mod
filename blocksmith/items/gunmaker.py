import json
import math
import zlib
from pathlib import Path

import numpy
from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/civilizations"
CENTRE = 8
DENSITY = 6
PADDING = 1
TINTS = {"wood": 0, "steel": 1, "blued": 1}
SIDES = {"north": (2, -1), "south": (2, 1), "east": (0, 1), "west": (0, -1), "up": (1, 1), "down": (1, -1)}
LIGHT = {"north": 0.95, "south": 0.95, "east": 1.0, "west": 1.0, "up": 1.08, "down": 0.82}
OCTAGON = math.tan(math.pi / 8)
EDGE = 0.09
OCCLUSION_REACH = (0.22, 0.6)
OCCLUSION_STRENGTH = 0.42

FLAT = {
    "steel": ((120, 122, 126), (178, 181, 185), 0.07, 0.14, 0.75),
    "blued": ((60, 64, 72), (128, 134, 142), 0.06, 0.10, 0.6),
    "parkerized": ((60, 62, 64), (116, 118, 120), 0.07, 0.05, 0.55),
    "black": ((37, 39, 42), (88, 91, 95), 0.05, 0.05, 0.55),
    "polymer": ((49, 51, 52), (86, 88, 90), 0.09, 0.03, 0.45),
    "brass": ((134, 106, 62), (184, 156, 104), 0.06, 0.14, 0.6),
    "olive": ((82, 88, 60), (128, 132, 100), 0.05, 0.10, 0.5),
    "canvas": ((142, 128, 94), (166, 152, 118), 0.14, 0.05, 0.3),
    "leather": ((82, 56, 38), (124, 90, 62), 0.08, 0.10, 0.5),
    "red": ((226, 40, 30), (250, 70, 50), 0.0, 0.0, 0.0),
    "bore": ((13, 13, 15), (22, 22, 24), 0.02, 0.0, 0.2),
    "glass": ((44, 66, 84), (104, 142, 166), 0.02, 0.0, 0.4),
}
WOOD_LIGHT = numpy.array((255, 226, 190))
WOOD_DARK = numpy.array((158, 122, 96))


def rounded(value):
    return round(float(value), 4)


def lattice(cells, seed):
    mixed = numpy.zeros(cells.shape[:-1], dtype=numpy.uint64)
    for axis, prime in enumerate((73856093, 19349663, 83492791)):
        mixed ^= (cells[..., axis].astype(numpy.int64) + 4096).astype(numpy.uint64) * numpy.uint64(prime)
    mixed = (mixed ^ numpy.uint64(seed)) * numpy.uint64(2654435761) & numpy.uint64(0xFFFFFFFF)
    mixed ^= mixed >> numpy.uint64(15)
    mixed = mixed * numpy.uint64(2246822519) & numpy.uint64(0xFFFFFFFF)
    mixed ^= mixed >> numpy.uint64(13)
    return (mixed & numpy.uint64(0xFFFF)).astype(float) / 0xFFFF


def noise(points, scale, seed):
    scaled = points * numpy.array(scale)
    low = numpy.floor(scaled)
    part = scaled - low
    part = part * part * (3 - 2 * part)
    total = numpy.zeros(points.shape[:-1])
    for corner in range(8):
        step = numpy.array([corner & 1, corner >> 1 & 1, corner >> 2 & 1])
        weight = numpy.prod(numpy.where(step == 1, part, 1 - part), axis=-1)
        total += weight * lattice(low + step, seed)
    return total


def turn_matrix(axis, angle):
    first, second = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    matrix = numpy.eye(3)
    cosine, sine = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    matrix[first, first] = matrix[second, second] = cosine
    matrix[first, second], matrix[second, first] = -sine, sine
    return matrix


class Part:
    def __init__(self, name, material, low, high, turn, faces, marks):
        self.name, self.material = name, material
        self.low, self.high = numpy.array(low, float), numpy.array(high, float)
        self.turn, self.faces, self.marks = turn, faces, marks
        self.matrix = turn_matrix(turn[0], turn[1]) if turn else numpy.eye(3)
        self.origin = numpy.array(turn[2], float) if turn else numpy.zeros(3)

    def place(self, points):
        return (points - self.origin) @ self.matrix.T + self.origin

    def holds(self, points):
        local = (points - self.origin) @ self.matrix + self.origin
        return numpy.all((local > self.low + 0.004) & (local < self.high - 0.004), axis=-1)


class Gun:
    def __init__(self, name, muzzle=-14, sight=9.6, hold=(-2.5, 2.85, 2.4, 0.9), pull=0.1, barrel=8.75):
        self.name, self.muzzle, self.sight, self.barrel = name, muzzle, sight, barrel
        self.hold, self.pull = hold, pull
        self.parts = []

    def box(self, name, material, x0, x1, y0, y1, z0, z1, turn=None, faces=tuple(SIDES), marks=()):
        self.parts.append(Part(name, material, (x0, y0, z0), (x1, y1, z1), turn, faces, marks))
        return self

    def bar(self, name, material, width, y0, y1, z0, z1, turn=None, marks=(), faces=tuple(SIDES)):
        if turn and len(turn) == 2:
            turn = (*turn, (CENTRE, (y0 + y1) / 2, (z0 + z1) / 2))
        return self.box(name, material, CENTRE - width / 2, CENTRE + width / 2, y0, y1, z0, z1, turn, faces, marks)

    def slab(self, name, material, width, start, end, thick, below=True, marks=(), over=0.0):
        (z0, y0), (z1, y1) = start, end
        length = math.hypot(z1 - z0, y1 - y0)
        turn = ("x", -math.degrees(math.atan2(y1 - y0, z1 - z0)), (CENTRE, y0, z0))
        low, high = (y0 - thick, y0) if below else (y0, y0 + thick)
        return self.box(name, material, CENTRE - width / 2, CENTRE + width / 2, low, high, z0 - over, z0 + length + over,
                        turn, marks=marks)

    def round(self, name, material, radius, y, z0, z1, x=CENTRE, marks=(), ends=("north", "south")):
        flat = radius * OCTAGON
        for index in range(4):
            wide = index % 2 == 0
            across, tall = (radius, flat) if wide else (flat, radius)
            turn = ("z", 45, (x, y, 0)) if index > 1 else None
            trim = 0.003 * index
            sides = ("east", "west") if wide else ("up", "down")
            self.box(f"{name}_{index}", material, x - across, x + across, y - tall, y + tall, z0 + trim, z1 - trim, turn,
                     sides + tuple(ends), marks)
        return self

    def bore(self, radius, y, z, x=CENTRE):
        return self.round("bore", "bore", radius, y, z - 0.02, z + 0.1, x, ends=("north",))

    def guard(self, material, z0, z1, top, bottom, width=0.42, thick=0.16, trigger=0.45):
        lean = (z1 - z0) * 0.22
        self.bar("guard_floor", material, width, bottom, bottom + thick, z0 + lean, z1 - lean)
        self.slab("guard_front", material, width, (z0, top), (z0 + lean + 0.05, bottom + thick), thick)
        self.slab("guard_back", material, width, (z1 - lean - 0.05, bottom + thick), (z1, top), thick)
        middle = z0 + (z1 - z0) * trigger
        half = (top + bottom) / 2
        self.bar("trigger", "steel", 0.22, half - 0.1, top + 0.15, middle, middle + 0.2)
        return self.bar("trigger_tip", "steel", 0.22, bottom + thick * 2, half, middle - 0.14, middle + 0.05)

    def solid(self, points):
        inside = numpy.zeros(points.shape[:-1], dtype=bool)
        for part in self.parts:
            inside |= part.holds(points)
        return inside

    def write(self, parent=None, display=None):
        painted = [paint for part in self.parts for paint in self.painted(part)]
        size, places = pack([paint["pixels"].shape[:2] for paint in painted])
        atlas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        elements = {}
        for paint, (left, top) in zip(painted, places):
            pixels = numpy.pad(paint["pixels"], ((PADDING, PADDING), (PADDING, PADDING), (0, 0)), mode="edge")
            opaque = numpy.full(pixels.shape[:2] + (1,), 255)
            image = numpy.concatenate((pixels, opaque), axis=2).astype(numpy.uint8)
            atlas.paste(Image.fromarray(image), (left - PADDING, top - PADDING))
            tall, wide = paint["pixels"].shape[:2]
            unit = 16 / size
            face = {"uv": [rounded(v * unit) for v in (left, top, left + wide, top + tall)], "texture": "#gun"}
            if paint["part"].material in TINTS:
                face["tintindex"] = TINTS[paint["part"].material]
            elements.setdefault(id(paint["part"]), (paint["part"], {}))[1][paint["side"]] = face
        folder = "attachment" if parent else "item"
        texture = f"civilizations:item/gun/{self.name}"
        body = {"parent": parent} if parent else {"gui_light": "front"}
        body["textures"] = {"gun": texture, "particle": texture}
        body["elements"] = [element(part, faces) for part, faces in elements.values()]
        if display:
            body["display"] = display
        atlas.save(ASSETS / f"textures/item/gun/{self.name}.png", optimize=True)
        (ASSETS / f"models/{folder}/{self.name}.json").write_text(json.dumps(body, indent=1) + "\n", encoding="utf-8",
                                                                  newline="\n")
        return len(body["elements"]), len(painted), size

    def painted(self, part):
        for side in part.faces:
            axis, sign = SIDES[side]
            points, across, along = texels(part, side)
            normal = part.matrix[:, axis] * sign
            placed = part.place(points)
            if self.solid(placed + normal * 0.02).all():
                continue
            colour = self.colours(part, side, points, placed, normal, across, along)
            yield {"part": part, "side": side, "pixels": numpy.clip(colour, 0, 255)}

    def colours(self, part, side, points, placed, normal, across, along):
        seed = zlib.crc32(part.material.encode())
        axis = SIDES[side][0]
        worn = self.edges(part, points, normal, across, along)
        if part.material == "wood":
            colour = wood(placed, worn, seed)
        else:
            base, light, grain, stain, wear = FLAT[part.material]
            speckle = noise(placed, (5.7, 5.7, 5.7), seed) - 0.5
            brushed = noise(placed, (7, 7, 0.8), seed + 1) - 0.5
            stains = noise(placed, (1.1, 1.1, 0.7), seed + 2) - 0.5
            value = 1 + grain * (speckle + brushed) + 2 * stain * stains
            patchy = 0.45 + 0.9 * noise(placed, (2.3, 2.3, 1.7), seed + 3)
            share = numpy.clip(worn * wear * patchy, 0, 1)[..., None]
            colour = numpy.array(base) * value[..., None] * (1 - share) + numpy.array(light) * share
        colour = colour * (LIGHT[side] * self.shadow(placed, part, normal, axis))[..., None]
        for mark in part.marks:
            colour = mark(colour, side, points)
        return colour

    def edges(self, part, points, normal, across, along):
        worn = numpy.zeros(points.shape[:-1])
        for direction in (across, along):
            size = part.high[direction] - part.low[direction]
            if size < 0.25:
                worn = numpy.maximum(worn, 0.35)
                continue
            for bound, sign in ((part.low[direction], -1), (part.high[direction], 1)):
                near = numpy.abs(points[..., direction] - bound) < 1 / DENSITY * 0.98
                border = points.copy()
                border[..., direction] = bound + sign * EDGE
                outside = part.place(border) - normal * EDGE
                worn = numpy.where(near & ~self.solid(outside), worn + 0.75, worn)
        return numpy.minimum(worn, 1.15)

    def shadow(self, placed, part, normal, axis):
        others = [part.matrix[:, other] for other in range(3) if other != axis]
        blocked = numpy.zeros(placed.shape[:-1])
        leans = ((0, 0), (0.9, 0), (-0.9, 0), (0, 0.9), (0, -0.9))
        for reach in OCCLUSION_REACH:
            for first, second in leans:
                blocked += self.solid(placed + (normal + others[0] * first + others[1] * second) * reach)
        return 1 - OCCLUSION_STRENGTH * 1.6 * blocked / (len(leans) * len(OCCLUSION_REACH))


def wood(points, worn, seed):
    wave = noise(points, (0.5, 0.5, 0.16), seed) * 1.6
    shifted = points.copy()
    shifted[..., 1] += wave
    shifted[..., 0] += wave * 0.5
    figure = noise(shifted, (1.5, 2.6, 0.22), seed + 1)
    pores = noise(shifted, (6, 7, 0.75), seed + 2)
    share = numpy.clip(0.62 * figure + 0.42 * pores, 0, 1) ** 1.1
    colour = WOOD_DARK + (WOOD_LIGHT - WOOD_DARK) * share[..., None]
    colour = numpy.where((pores < 0.22)[..., None], colour * 0.88, colour)
    patchy = 0.12 + 0.22 * noise(points, (1.4, 1.4, 0.8), seed + 3)
    return colour * (1 + worn * patchy)[..., None]


def texels(part, side):
    axis = SIDES[side][0]
    across, along = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
    size = part.high - part.low
    wide = max(1, round(size[across] * DENSITY))
    tall = max(1, round(size[along] * DENSITY))
    step_u, step_v = (numpy.arange(wide) + 0.5) / wide, (numpy.arange(tall) + 0.5) / tall
    if side in ("north", "east"):
        step_u = 1 - step_u
    if side != "up":
        step_v = 1 - step_v
    points = numpy.zeros((tall, wide, 3))
    points[..., axis] = part.high[axis] if SIDES[side][1] > 0 else part.low[axis]
    points[..., across] = part.low[across] + size[across] * step_u[None, :]
    points[..., along] = part.low[along] + size[along] * step_v[:, None]
    return points, across, along


def pack(shapes):
    order = sorted(range(len(shapes)), key=lambda index: -shapes[index][0])
    for size in (64, 128, 256, 512):
        places, left, top, row = {}, 0, 0, 0
        for index in order:
            tall, wide = (value + 2 * PADDING for value in shapes[index])
            if left + wide > size:
                left, top, row = 0, top + row, 0
            places[index] = (left + PADDING, top + PADDING)
            left += wide
            row = max(row, tall)
        if top + row <= size and max(wide for _, wide in shapes) + 2 * PADDING <= size:
            return size, [places[index] for index in range(len(shapes))]
    raise ValueError("the faces do not fit in one texture")


def element(part, faces):
    made = {"name": part.name, "from": [rounded(v) for v in part.low], "to": [rounded(v) for v in part.high]}
    if part.turn:
        axis, angle, origin = part.turn
        made["rotation"] = {"origin": [rounded(v) for v in origin], "axis": axis, "angle": rounded(angle)}
    return made | {"faces": faces}


def flat(points, side):
    axis = SIDES[side][0]
    if axis == 2:
        return points[..., 0], points[..., 1]
    return points[..., 2], points[..., 1 if axis == 0 else 0]


def region(points, side, z0, z1, y0, y1):
    along, up = flat(points, side)
    return along, up, (along > z0) & (along < z1) & (up > y0) & (up < y1)


def patch(sides, z0, z1, y0, y1, factor=0.4, colour=None):
    def mark(pixels, side, points):
        if side not in sides:
            return pixels
        inside = region(points, side, z0, z1, y0, y1)[2]
        wanted = numpy.array(colour, float) if colour else pixels * factor
        return numpy.where(inside[..., None], wanted, pixels)
    return mark


def slots(sides, z0, z1, y0, y1, step, share=0.5, factor=0.4):
    def mark(pixels, side, points):
        if side not in sides:
            return pixels
        along, _, inside = region(points, side, z0, z1, y0, y1)
        return numpy.where((inside & ((along - z0) % step < step * share))[..., None], pixels * factor, pixels)
    return mark


def ribs(sides, z0, z1, y0, y1, step, share=0.4, factor=0.6):
    def mark(pixels, side, points):
        if side not in sides:
            return pixels
        _, up, inside = region(points, side, z0, z1, y0, y1)
        return numpy.where((inside & ((up - y0) % step < step * share))[..., None], pixels * factor, pixels)
    return mark


def checker(sides, z0, z1, y0, y1, step=0.34, factor=0.72):
    def mark(pixels, side, points):
        if side not in sides:
            return pixels
        along, up, inside = region(points, side, z0, z1, y0, y1)
        lines = (numpy.floor(along / step * 2) + numpy.floor(up / step * 2)) % 2 == 0
        return numpy.where((inside & lines)[..., None], pixels * factor, pixels)
    return mark


def screw(sides, z, y, radius=0.17, colour=(150, 153, 158)):
    def mark(pixels, side, points):
        if side not in sides:
            return pixels
        along, up = flat(points, side)
        away = numpy.hypot(along - z, up - y)
        ringed = numpy.where((away < radius + 0.11)[..., None], pixels * 0.78, pixels)
        return numpy.where((away < radius)[..., None], numpy.array(colour, float), ringed)
    return mark
