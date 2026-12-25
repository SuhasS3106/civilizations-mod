import math
from dataclasses import dataclass

from materials import cutout

TIP = 1.5
LAP = 0.12


@dataclass(frozen=True)
class Strake:
    top: float
    bottom: float
    half: float
    bow: float
    stern: float
    thickness: float
    skin: object
    sheer: float = 0.0
    fullness: float = 3.0
    taper: float = 0.7
    nodes: tuple[float, ...] = (-1, -0.92, -0.76, -0.45, 0.45, 0.76, 0.92, 1)

    def half_width(self, fraction):
        return max(TIP, self.half * (1 - min(1, abs(fraction)) ** self.fullness) ** self.taper)

    def fraction(self, z):
        return (2 * z - self.bow - self.stern) / (self.stern - self.bow)

    def half_width_at(self, z):
        fraction = max(-1, min(1, self.fraction(z)))
        for start, end in zip(self.nodes, self.nodes[1:], strict=False):
            if fraction <= end:
                share = (fraction - start) / (end - start)
                return self.half_width(start) * (1 - share) + self.half_width(end) * share
        return TIP

    def outer(self, fraction, side):
        z = (self.bow + self.stern + fraction * (self.stern - self.bow)) / 2
        y = (self.top + self.bottom) / 2 - self.sheer * abs(fraction) ** 3
        return side * self.half_width(fraction), y, z


def plank_side(craft, name, strake, parent="body", overlap=0.4):
    for side in (-1, 1):
        for index, (start, end) in enumerate(zip(strake.nodes, strake.nodes[1:], strict=False)):
            a, b = strake.outer(start, side), strake.outer(end, side)
            thin = min(strake.thickness, 1.5 + min(abs(a[0]), abs(b[0])))
            run = math.hypot(b[2] - a[2], b[0] - a[0])
            ahead = ((b[0] - a[0]) / run, (b[2] - a[2]) / run)
            shift = (-side * ahead[1] * thin / 2, side * ahead[0] * thin / 2)
            a, b = (
                (x + shift[0] + ahead[0] * lap, y, z + shift[1] + ahead[1] * lap)
                for (x, y, z), lap in ((a, -LAP), (b, LAP))
            )
            height = strake.bottom - strake.top + overlap + 0.12 * (index % 2)
            craft.beam(name, a, b, height, thin, strake.skin, parent)


def plate(craft, strake, y, start, end, inset, skin, thickness=1.0, bone="body"):
    reach = max(strake.half_width_at(start + (end - start) * step / 20) for step in range(21)) - inset

    def inside(point):
        return abs(point.at[0] - reach) < strake.half_width_at(start + point.at[2]) - inset

    shaped = cutout(f"plate_{y}_{start}", skin, inside)
    craft.box(bone, (-reach, y, start), (2 * reach, thickness, end - start), shaped)
