import math
from collections import Counter

from blocksmith.core.authoring import Entity, Texture
from blocksmith.core.authoring.entity_geometry import cube_polygons
from blocksmith.core.authoring.texture import TRANSPARENT
from blocksmith.core.authoring.uv import region_size
from hand_edits import is_hand_edited
from materials import PALETTE, Point

GROUND = 24
DOWN = (0.0, 1.0, 0.0)
SIZE_DIGITS = 3


def subtract(left, right):
    return tuple(a - b for a, b in zip(left, right, strict=True))


def dot(left, right):
    return sum(a * b for a, b in zip(left, right, strict=True))


def cross(left, right):
    return (
        left[1] * right[2] - left[2] * right[1],
        left[2] * right[0] - left[0] * right[2],
        left[0] * right[1] - left[1] * right[0],
    )


def unit(vector):
    length = math.sqrt(dot(vector, vector))
    return tuple(value / length for value in vector)


def rounded(values):
    return tuple(round(value, SIZE_DIGITS) for value in values)


def frame_rotation(direction, down):
    along = unit(direction)
    if abs(dot(unit(down), along)) > 1 - 1e-6:
        down = (0.0, 0.0, 1.0)
    lean = dot(down, along)
    below = unit(tuple(d - lean * a for d, a in zip(down, along, strict=True)))
    side = cross(along, below)
    pitch = math.asin(max(-1.0, min(1.0, -along[2])))
    if abs(along[2]) > 1 - 1e-9:
        return tuple(math.degrees(value) for value in (math.atan2(-side[1], below[1]), pitch, 0.0))
    angles = (math.atan2(below[2], side[2]), pitch, math.atan2(along[1], along[0]))
    return tuple(math.degrees(value) for value in angles)


class Craft:
    def __init__(self, name, texture=512):
        self.name = name
        self.entity = Entity(f"civilizations:{name}", texture_size=(texture, texture))
        self.atlas = Entity(f"civilizations:{name}_atlas", texture_size=(texture, texture))
        self.swatches = {}
        self.pending = []
        self.counter = Counter()
        self.body = self.bone("body", None, (0, GROUND, 0))

    def bone(self, name, parent="body", pivot=(0, 0, 0), rotation=(0, 0, 0)):
        self.entity.add_bone(name, parent=parent, pivot=rounded(pivot), rotation=rounded(rotation))
        return name

    def label(self, name):
        self.counter[name] += 1
        return f"{name}_{self.counter[name]}"

    def box(self, bone, origin, size, skin):
        size = rounded(size)
        key = (skin.name, skin.seed, size)
        if key not in self.swatches:
            name = f"swatch_{len(self.swatches)}"
            swatch = self.atlas.add_bone(name).add_cube((0, 0, 0), size)
            self.swatches[key] = (skin, swatch)
        cube = self.entity.bone(bone).add_cube(rounded(origin), size)
        self.pending.append((cube, self.swatches[key][1]))
        return bone

    def tilted(self, name, parent, pivot, rotation, origin, size, skin):
        return self.box(self.bone(self.label(name), parent, pivot, rotation), origin, size, skin)

    def beam(self, name, start, end, height, width, skin, parent="body", down=DOWN, lift=0.0):
        length = math.dist(start, end)
        rotation = frame_rotation(subtract(end, start), down)
        origin = (0, -height / 2 - lift, -width / 2)
        return self.tilted(name, parent, start, rotation, origin, (length, height, width), skin)

    def chain(self, name, points, height, width, skin, parent="body", down=DOWN, overlap=0.0, stagger=0.04):
        for index, (start, end) in enumerate(zip(points, points[1:], strict=False)):
            along = unit(subtract(end, start))
            start = tuple(a - overlap * d for a, d in zip(start, along, strict=True))
            end = tuple(a + overlap * d for a, d in zip(end, along, strict=True))
            extra = stagger * (index % 2)
            self.beam(name, start, end, height + extra, width + extra, skin, parent, down)

    def cube_count(self):
        return sum(len(bone.cubes) for bone in self.entity.walk())

    def paint(self):
        texture = Texture.for_entity(self.atlas)
        texture.set_palette(PALETTE)
        texture.fill(TRANSPARENT)
        for skin, cube in self.swatches.values():
            for polygon in cube_polygons(cube, self.atlas.texture_size):
                paint_face(texture, polygon, cube.size, skin)
        return texture

    def save(self):
        if is_hand_edited(self.entity.identifier, "model"):
            print(f"{self.name} is edited by hand. The script did not change it.")
            return
        texture = self.paint()
        for cube, swatch in self.pending:
            cube.uv = swatch.uv
        texture.save(f"textures/entity/{self.name}.png")
        self.entity.save(f"entities/{self.name}.entity.json")


class ShelfCraft(Craft):
    SIZES = ((256, 256), (512, 256), (512, 512), (1024, 512), (1024, 1024), (2048, 1024), (2048, 2048), (4096, 2048))

    def paint(self):
        cubes = [cube for _, cube in self.swatches.values()]
        size = next(size for size in self.SIZES if on_shelves(cubes, size))
        self.entity.texture_size = size
        self.atlas.texture_size = size
        return super().paint()


def on_shelves(cubes, size):
    x = y = shelf = 0
    spots = []
    for cube in sorted(cubes, key=lambda cube: (-region_size(cube)[1], -region_size(cube)[0])):
        width, height = region_size(cube)
        if width > size[0]:
            return False
        if x + width > size[0]:
            x, y, shelf = 0, y + shelf, 0
        if y + height > size[1]:
            return False
        spots.append((cube, (x, y)))
        x += width
        shelf = max(shelf, height)
    for cube, spot in spots:
        cube.uv = spot
    return True


def paint_face(texture, polygon, size, skin):
    corners = [
        ((vertex.x, vertex.y, vertex.z), (vertex.u * texture.width, vertex.v * texture.height))
        for vertex in polygon.vertices
    ]
    low_u, high_u = min(uv[0] for _, uv in corners), max(uv[0] for _, uv in corners)
    low_v, high_v = min(uv[1] for _, uv in corners), max(uv[1] for _, uv in corners)
    if high_u - low_u < 1e-6 or high_v - low_v < 1e-6:
        return
    spots = {(round(uv[0] - low_u, 4) > 0, round(uv[1] - low_v, 4) > 0): xyz for xyz, uv in corners}
    base, right, below = spots[False, False], spots[True, False], spots[False, True]
    for v in range(math.floor(low_v + 1e-6), math.ceil(high_v - 1e-6)):
        for u in range(math.floor(low_u + 1e-6), math.ceil(high_u - 1e-6)):
            across = min(1 - 1e-6, max(1e-6, (u + 0.5 - low_u) / (high_u - low_u)))
            along = min(1 - 1e-6, max(1e-6, (v + 0.5 - low_v) / (high_v - low_v)))
            at = tuple(
                base[axis] + (right[axis] - base[axis]) * across + (below[axis] - base[axis]) * along
                for axis in range(3)
            )
            texture.pixel(u, v, skin(Point(polygon.direction, at, size, skin.seed)))


def round_bar(craft, bone, radius, start, end, skin, axis="z"):
    long = "xyz".index(axis)
    wide, slim, middle = radius, radius * 0.45, radius * 0.78
    for trim, *halves in ((0.0, middle, middle), (0.12, wide, slim), (0.24, slim, wide)):
        origin, size = [], []
        for index in range(3):
            if index == long:
                origin.append(start + trim)
                size.append(end - start - 2 * trim)
            else:
                half = halves.pop(0)
                origin.append(-half)
                size.append(2 * half)
        craft.box(bone, origin, size, skin)


def spoked_wheel(craft, name, pivot, radius, thickness, spokes, segments, skins, parent="body"):
    hub, spoke, felloe = skins
    wheel = craft.bone(name, parent, pivot)
    craft.box(wheel, (-thickness / 2 - 1, -2, -2), (thickness + 2, 4, 4), hub)
    for index in range(spokes):
        turn = ((index + 0.5) * 360 / spokes, 0, 0)
        origin, size = (-0.75, -radius + 1.5, -0.75), (1.5, radius - 2.5, 1.5)
        craft.tilted(f"{name}_spoke", wheel, (0, 0, 0), turn, origin, size, spoke)
    rim(craft, name, wheel, radius, thickness, segments, felloe)
    return wheel


def disc_wheel(craft, name, pivot, radius, thickness, segments, skins, parent="body"):
    hub, face, felloe = skins
    wheel = craft.bone(name, parent, pivot)
    craft.box(wheel, (-thickness / 2 - 1.5, -2.5, -2.5), (thickness + 3, 5, 5), hub)
    reach = radius - 0.5
    craft.box(wheel, (-thickness / 2 + 0.5, -reach, -reach), (thickness - 1, 2 * reach, 2 * reach), face)
    rim(craft, name, wheel, radius, thickness, segments, felloe)
    return wheel


def rim(craft, name, wheel, radius, thickness, segments, felloe, depth=2.5):
    chord = 2 * radius * math.tan(math.pi / segments)
    for index in range(segments):
        turn = (index * 360 / segments, 0, 0)
        wide = thickness - 0.1 * (index % 2)
        origin, size = (-wide / 2, -radius, -chord / 2), (wide, depth, chord)
        craft.tilted(f"{name}_rim", wheel, (0, 0, 0), turn, origin, size, felloe)
