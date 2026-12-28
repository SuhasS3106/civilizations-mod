import math
from dataclasses import dataclass

from craft import disc_wheel, round_bar
from hull import Strake, plank_side
from materials import (
    BRASS,
    CLEAR,
    GLASS,
    IRON,
    LINEN,
    MADDER,
    Skin,
    cutout,
    disc,
    iron,
    linen,
    patch_level,
    pick,
)

CHUNK = 64
LONGEST_KEEL = 800


def flat_axes(point):
    return [axis for axis in range(3) if axis != point.normal]


def seam(point, axis, panel):
    position = int(point.at[axis])
    return position % panel == panel - 1 and position < point.size[axis] - 2


def painted(name, ramp, level=2, panel=18):
    def shade(point):
        first, second = flat_axes(point)
        shift = {"up": 1, "down": -1}.get(point.face, 0)
        if seam(point, first, panel) or seam(point, second, panel):
            return pick(ramp, level + shift - 1)
        rivet = any(
            point.size[line] > panel and int(point.at[line]) % panel == 1 and int(point.at[other]) % 5 == 2
            for line, other in ((first, second), (second, first))
        )
        if rivet:
            return pick(ramp, level + shift + 1)
        wear = patch_level(point, first, second, 11)
        shift += 1 if wear > 0.7 else -1 if wear < 0.27 else 0
        if point.normal != 1 and point.size[1] >= 5:
            shift += 1 if point.at[1] < 1 else -1 if point.at[1] > point.size[1] - 1 else 0
        return pick(ramp, level + shift)

    return Skin(f"{name}_{level}_{panel}", shade)


def windows(name, inner, top, height, wide=5, gap=4, ends=True):
    def shade(point):
        if point.normal == 1 or (point.normal == 2 and not ends):
            return inner(point)
        along = 2 if point.normal == 0 else 0
        period = wide + gap
        spare = (point.size[along] - gap) % period / 2
        across = point.at[along] - gap - spare
        inside = 0 <= across < point.size[along] - 2 * gap - 2 * spare + 0.5
        row = point.at[1] - top
        if not inside or across % period >= wide or not 0 <= row < height:
            return inner(point)
        edge = across % period < 1 or row < 1
        return GLASS[3] if edge and row < 1.0 else GLASS[2] if edge else GLASS[1 if row + across % period < height else 0]

    return Skin(f"{name}_windows", shade)


def openings(name, inner, holes):
    def shade(point):
        along = 2 if point.normal == 0 else 0
        is_open = any(
            normal == point.normal and start <= point.at[along] < end and top <= point.at[1] < bottom
            for normal, (start, end), (top, bottom) in holes
        )
        return CLEAR if is_open else inner(point)

    return Skin(f"{name}_openings", shade)


def portholes(name, inner, rows, period=14, radius=1.6):
    def shade(point):
        if point.normal == 1:
            return inner(point)
        along = 2 if point.normal == 0 else 0
        for row in rows:
            across = point.at[along] % period - period / 2
            reach = math.hypot(across, point.at[1] - row)
            if reach < radius:
                return GLASS[1]
            if reach < radius + 1:
                return BRASS[1]
        return inner(point)

    return Skin(f"{name}_portholes", shade)


def glazing(name, ramp, step=7):
    def shade(point):
        first, second = flat_axes(point)
        margin = min(min(point.at[axis], point.size[axis] - point.at[axis]) for axis in (first, second))
        if margin < 1 or any(int(point.at[axis]) % step == step - 1 for axis in (first, second)):
            return pick(ramp, 3)
        glint = int(point.at[first] + point.at[second]) % 9
        return GLASS[3] if glint == 2 else CLEAR

    return Skin(f"{name}_glazing", shade)


def pane(name="pane"):
    def shade(point):
        first, second = flat_axes(point)
        margin = min(min(point.at[axis], point.size[axis] - point.at[axis]) for axis in (first, second))
        glint = int(point.at[first] + point.at[second]) % 11
        return IRON[1] if margin < 0.8 else GLASS[3 if glint == 3 else 2 if glint < 5 else 1]

    return Skin(name, shade)


def railing(name="railing", post=10):
    def shade(point):
        along = 2 if point.size[2] > point.size[0] else 0
        if point.normal in (1, along):
            return CLEAR
        row = int(point.at[1])
        if row in (0, int(point.size[1] / 2)) or int(point.at[along]) % post == 0:
            return IRON[4 if row == 0 else 3]
        return CLEAR

    return Skin(name, shade)


def bronze(name="bronze", level=2):
    def shade(point):
        value = point.chance(point.face, *(int(value / 2) for value in point.at))
        shift = (1 if point.face == "up" else -1 if point.face == "down" else 0) + (value > 0.88) - (value < 0.14)
        return pick(BRASS, level + shift)

    return Skin(f"{name}_{level}", shade)


def tread(name="tread"):
    def shade(point):
        along = max((axis for axis in flat_axes(point)), key=lambda axis: point.size[axis])
        step = int(point.at[along]) % 5
        return IRON[0 if step == 0 else 2 if step == 2 else 1]

    return Skin(name, shade)


def rubber(name="rubber"):
    return iron(name, 0)


def canvas(name, level=1, axis="z", seam_step=16):
    return linen(name, axis, seam=seam_step, level=level)


def hazard(name="hazard"):
    def shade(point):
        first, second = flat_axes(point)
        return LINEN[4] if int(point.at[first] + point.at[second]) % 8 < 4 else MADDER[1]

    return Skin(name, shade)


def slab(craft, xs, ys, zs, skin, bone="body"):
    low = tuple(min(pair) for pair in (xs, ys, zs))
    size = tuple(abs(pair[1] - pair[0]) for pair in (xs, ys, zs))
    return craft.box(bone, low, size, skin)


def twin(craft, xs, ys, zs, skin, bone="body"):
    slab(craft, xs, ys, zs, skin, bone)
    slab(craft, (-xs[0], -xs[1]), ys, zs, skin, bone)


def gun_tube(craft, bone, steps, skin):
    for radius, start, end in steps:
        round_bar(craft, bone, radius, -end, -start, skin)


def bore(craft, bone, radius, end):
    slab(craft, (-radius, radius), (-radius, radius), (-end - 0.3, -end + 0.5), rubber("bore"), bone)


def tyre_wheel(craft, name, x, radius, z, thickness, hub, segments=10, parent="body"):
    face = disc(f"{hub.name}_face", hub)
    return disc_wheel(craft, name, (x, -radius, z), radius, thickness, segments, (iron("nut", 3), face, rubber()), parent)


@dataclass(frozen=True)
class Tracks:
    inner: float
    outer: float
    front: float
    back: float
    top: float
    radius: float
    wheels: int
    paint: object


def lay_tracks(craft, spec, name="wheel"):
    belt = tread()
    width = spec.outer - spec.inner
    middle = (spec.inner + spec.outer) / 2
    rise = spec.radius * 1.5
    low = 1.4
    for side, mark in ((-1, "l"), (1, "r")):
        x = side * middle
        path = [
            (x, -low, spec.front + rise),
            (x, -low, spec.back - rise),
            (x, spec.top * 0.62, spec.back),
            (x, spec.top, spec.back - rise * 0.6),
            (x, spec.top, spec.front + rise * 0.6),
            (x, spec.top * 0.62, spec.front),
            (x, -low, spec.front + rise),
        ]
        craft.chain("belt", path, 2.2, width, belt, overlap=0.7)
        start, end = spec.front + rise, spec.back - rise
        gap = (end - start) / max(1, spec.wheels - 1)
        for index in range(spec.wheels):
            z = start + gap * index
            tyre_wheel(craft, f"{name}_{mark}{index}", x, spec.radius, z, width - 1.5, spec.paint, 8)
        for phase in ("a", "b"):
            links = craft.bone(f"links_{phase}_{mark}_{name}")
            shift = 0 if phase == "a" else 4
            count = int((end - start) // 8)
            for index in range(count + 1):
                z = start + shift + index * 8
                if z + 2 > end:
                    continue
                slab(craft, (x - width / 2 - 0.5, x + width / 2 + 0.5), (-1.1, 0), (z, z + 2), iron("cleat", 2), links)
                slab(craft, (x - width / 2 - 0.5, x + width / 2 + 0.5), (spec.top - 1.9, spec.top - 1), (z, z + 2), iron("cleat", 2), links)


def tube_body(craft, stations, skin, bone="body", belly=None):
    for index, (start, end) in enumerate(zip(stations, stations[1:], strict=False)):
        half = (start[1] + end[1]) / 2 + 0.03 * (index % 2)
        top = (start[2] + end[2]) / 2 - 0.03 * (index % 2)
        bottom = (start[3] + end[3]) / 2
        zs = (start[0], end[0])
        cut = (bottom - top) * 0.2
        slab(craft, (-half, half), (top + cut, bottom - cut), zs, skin, bone)
        slab(craft, (-half * 0.72, half * 0.72), (top, top + cut + 0.1), zs, skin, bone)
        slab(craft, (-half * 0.72, half * 0.72), (bottom - cut - 0.1, bottom), zs, belly or skin, bone)


def smooth(stations, step):
    result = [stations[0]]
    for start, end in zip(stations, stations[1:], strict=False):
        pieces = max(1, round((end[0] - start[0]) / step)) if start[1:] != end[1:] else 1
        for index in range(1, pieces + 1):
            share = index / pieces
            result.append(tuple(a + (b - a) * share for a, b in zip(start, end, strict=True)))
    return result


def wing(craft, name, root, tip, y, thickness, skin, tip_skin=None, slices=5, bone="body", droop=0.0):
    root_x, root_front, root_back = root
    tip_x, tip_front, tip_back = tip
    for side in (-1, 1):
        for index in range(slices):
            near, far = index / slices, (index + 1) / slices
            x0, x1 = (root_x + (tip_x - root_x) * share for share in (near, far))
            front = root_front + (tip_front - root_front) * far
            back = root_back + (tip_back - root_back) * far
            thin = thickness * (1 - 0.45 * near)
            level = y + droop * (near + far) / 2
            painting = tip_skin if tip_skin and index == slices - 1 else skin
            slab(craft, (side * x0, side * x1), (level - thin / 2, level + thin / 2), (front, back), painting, bone)
        for edge, (start, end) in {"lead": (root_front, tip_front), "trail": (root_back, tip_back)}.items():
            if abs(start - end) < 0.5:
                continue
            sweep = 1.2 if edge == "lead" else -1.2
            line = ((side * root_x, y, start + sweep), (side * tip_x, y + droop, end + sweep))
            craft.beam(f"{name}_{edge}", *line, thickness * 0.72, 3.4, skin, bone)


def propeller(craft, name, x, y, z, radius, blade, hub, blades=3, parent="body"):
    spin = craft.bone(name, parent, (x, y, z))
    round_bar(craft, spin, 2.6, -4.5, 0.5, hub)
    for index in range(blades):
        turn = (0, 0, index * 360 / blades)
        craft.tilted(f"{name}_blade", spin, (0, 0, 0), turn, (-1.5, -radius, -2.6), (3, radius - 1, 0.9), blade)
    return spin


@dataclass(frozen=True)
class ShipSide(Strake):
    transom: float = 0.0
    entry: float = 1.8

    def half_width(self, fraction):
        if fraction <= 0:
            return max(1.5, self.half * (1 - min(1, -fraction) ** (self.fullness + 1)) ** self.entry)
        end = self.half * self.transom
        return max(1.5, end + (self.half - end) * (1 - min(1, fraction) ** self.fullness) ** self.taper)


def ship_nodes(length):
    middle = max(1, round(length * 0.45 / 110))
    span = [-0.4 + 0.9 * index / middle for index in range(middle + 1)]
    return (-1, -0.94, -0.85, -0.72, -0.56, *span, 0.68, 0.83, 0.93, 1)


@dataclass(frozen=True)
class ShipPlan:
    half: float
    bow: float
    stern: float
    deck: float
    keel: float
    side: object
    under: object
    boards: object
    transom: float = 0.55
    sheer: float = 6
    bulwark: float = 0
    rake: float = 12
    stripe: object = None


def build_hull(craft, plan):
    nodes = ship_nodes(plan.stern - plan.bow)
    top = plan.deck - plan.bulwark

    def strake(high, low, share, pull, skin, sheer):
        return ShipSide(
            high, low, plan.half * share, plan.bow + plan.rake * pull, plan.stern - pull * 5, 5, skin, sheer, nodes=nodes,
            transom=plan.transom,
        )

    middle = (top + 1) / 2
    upper = strake(top, middle, 1, 0, plan.side, plan.sheer)
    lower = strake(middle, 1, 0.985, 0.45, plan.side, plan.sheer * 0.5)
    line = strake(-0.5, 2.6, 0.99, 0.7, plan.stripe or iron("boot_line", 0), 0)
    under = strake(2, plan.keel * 0.6, 0.95, 0.8, plan.under, 0)
    bilge = strake(plan.keel * 0.6, plan.keel, 0.72, 1.3, plan.under, 0)
    for name, part in (("side", upper), ("low_side", lower), ("line", line), ("under", under), ("bilge", bilge)):
        plank_side(craft, name, part, overlap=plan.sheer * 0.5 + 0.6 if name in ("side", "low_side") else 0.4)
    if plan.boards:
        lay_deck(craft, upper, plan.deck, plan.bow + 5, plan.stern - 1, plan.boards)
    end = plan.half * plan.transom
    if end > 2:
        slab(craft, (-end, end), (top - plan.sheer, middle), (plan.stern - 3, plan.stern), plan.side)
        slab(craft, (-end * 0.95, end * 0.95), (middle, 2), (plan.stern - 6, plan.stern - 2.6), plan.side)
        slab(craft, (-end * 0.9, end * 0.9), (2, plan.keel * 0.6), (plan.stern - 8, plan.stern - 4), plan.under)
    craft.beam("stem", (0, plan.keel, plan.bow + plan.rake * 1.3), (0, top - plan.sheer - 1.5, plan.bow - 1), 4, 3.4, plan.side)
    fore, aft = plan.bow + plan.rake * 1.3, plan.stern - 12
    pieces = math.ceil((aft - fore) / LONGEST_KEEL)
    for index in range(pieces):
        ends = [fore + (aft - fore) * (index + end) / pieces for end in (0, 1)]
        slab(craft, (-2, 2), (plan.keel - 0.6, plan.keel + 1.6), ends, plan.under)
    return upper


def lay_deck(craft, side, y, start, end, skin, inset=1.6, thickness=1.0):
    pieces = max(1, round((end - start) / CHUNK))
    step = (end - start) / pieces
    for index in range(pieces):
        front = start + index * step
        widths = [side.half_width_at(front + step * share / 16) - inset for share in range(17)]
        reach = max(widths)
        shaped = skin
        if reach - min(widths) > 0.8:
            shaped = cutout(f"deck_{y}_{front:.1f}", skin, deck_edge(side, front, reach, inset))
        else:
            reach = min(widths)
        craft.box("body", (-reach, y, front), (2 * reach, thickness, step), shaped)


def deck_edge(side, front, reach, inset):
    return lambda point: abs(point.at[0] - reach) < side.half_width_at(front + point.at[2]) - inset


def rails(craft, side, y, start, end, height=9, inset=2.4, post=10):
    skin = railing(post=post)
    pieces = max(1, round((end - start) / 48))
    step = (end - start) / pieces
    for mark in (-1, 1):
        for index in range(pieces):
            z0, z1 = start + index * step, start + (index + 1) * step
            a, b = side.half_width_at(z0) - inset, side.half_width_at(z1) - inset
            if abs(a - b) < 0.3:
                slab(craft, (mark * a - 0.3, mark * a + 0.3), (y - height, y), (z0, z1), skin)
                continue
            turn = math.degrees(math.atan2(mark * (b - a), z1 - z0))
            size = (0.6, height, math.hypot(b - a, z1 - z0))
            craft.tilted("rail", "body", (mark * a, y, z0), (0, turn, 0), (-0.3, -height, 0), size, skin)


def funnel(craft, x, z, base, top, radius, skin, cap, rake=0.0):
    pipe = craft.bone(craft.label("funnel"), "body", (x, base, z), (-rake, 0, 0))
    height = base - top
    round_bar(craft, pipe, radius, -height, 0, skin, "y")
    round_bar(craft, pipe, radius + 0.5, -height, -height + max(4, height * 0.16), cap, "y")
    slab(craft, (-radius * 0.6, radius * 0.6), (-height - 0.3, -height + 1), (-radius * 0.6, radius * 0.6), rubber("soot"), pipe)
    return pipe


def naval_turret(craft, name, z, y, size, barrels, skin, steel, backwards=False, calibre=1.4, reach=30, x=0.0):
    half, height, depth = size
    round_bar(craft, craft.bone(craft.label("barbette"), "body", (x, y, z)), half * 0.92, -3, 1, steel, "y")
    turret = craft.bone(name, "body", (x, y - 3, z), (0, 180 if backwards else 0, 0))
    slab(craft, (-half, half), (-height, 0), (-depth * 0.35, depth * 0.6), skin, turret)
    slab(craft, (-half * 0.8, half * 0.8), (-height * 0.85, 0), (-depth * 0.55, -depth * 0.34), skin, turret)
    slab(craft, (-half * 0.6, half * 0.6), (-height * 0.9, -1), (depth * 0.59, depth * 0.72), skin, turret)
    twin(craft, (half - 0.2, half + 1.4), (-height * 0.8, -height * 0.45), (0, depth * 0.3), steel, turret)
    slab(craft, (half * 0.2, half * 0.6), (-height - 1.4, -height), (depth * 0.1, depth * 0.35), steel, turret)
    gun = craft.bone(f"barrel{name[6:]}", turret, (0, -height * 0.5, -depth * 0.5))
    spread = half * 1.1 / barrels
    for index in range(barrels):
        offset = (index - (barrels - 1) / 2) * spread
        for wide, start, end in ((calibre + 0.7, -1, reach * 0.35), (calibre, reach * 0.35, reach), (calibre + 0.4, reach - 2, reach + 0.4)):
            slab(craft, (offset - wide, offset + wide), (-wide, wide), (-end, -start), steel, gun)
        slab(craft, (offset - calibre * 0.6, offset + calibre * 0.6), (-calibre * 0.6, calibre * 0.6), (-reach - 0.8, -reach), rubber("bore"), gun)
    return turret


def lifeboat(craft, x, y, z, length, hull, cover):
    for half, height, drop, trim in ((4, 3, 0, 3), (3, 2, 3, 6)):
        slab(craft, (x - half, x + half), (y + drop, y + drop + height), (z - length / 2 + trim, z + length / 2 - trim), hull)
    slab(craft, (x - 2, x + 2), (y + 0.4, y + 4), (z - length / 2, z + length / 2), hull)
    slab(craft, (x - 3.4, x + 3.4), (y - 1, y), (z - length / 2 + 3, z + length / 2 - 3), cover)
    for end in (-1, 1):
        at = z + end * length * 0.3
        slab(craft, (x - 0.6, x + 0.6), (y - 5, y + 8), (at - 0.6, at + 0.6), iron("davit", 2))


def ship_screw(craft, name, x, y, z, radius=6):
    spin = craft.bone(name, "body", (x, y, z))
    round_bar(craft, spin, 1.6, -14, 2, iron("shaft", 2))
    for index in range(3):
        craft.tilted(f"{name}_blade", spin, (0, 0, 0), (0, 0, index * 120), (-2, -radius, -0.6), (4, radius - 1, 1.2), bronze())


def steering(craft, y, bottom, z, skin, depth=9):
    rudder = craft.bone("rudder", "body", (0, y, z))
    slab(craft, (-1.2, 1.2), (0, bottom - y), (0, depth), skin, rudder)


def flag(craft, x, y, z, height=26):
    slab(craft, (x - 0.5, x + 0.5), (y - height, y), (z - 0.5, z + 0.5), iron("flag_staff", 3))
    cloth = craft.bone(craft.label("pennant"), "body", (x, y - height + 1, z + 0.5))
    slab(craft, (-0.25, 0.25), (0, 8), (0, 13), linen("flag_cloth", "y", seam=0, level=3, stripes=2.7), cloth)
