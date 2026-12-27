import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/civilizations/textures"
LONG = 64
WIDE = 16
FRAMES = 4
DIAMONDS = 5
WHITE = (255, 255, 255)
BLUE = (150, 200, 255)
YELLOW = (255, 214, 110)
ORANGE = (255, 140, 40)
RED = (214, 66, 22)


def mixed(a, b, part):
    return tuple(round(x + (y - x) * part) for x, y in zip(a, b))


def coloured(distance, along):
    if distance < 0.35:
        return mixed(WHITE, BLUE, min(1, distance / 0.35 * 0.7 + along * 0.5))
    if distance < 0.5:
        return mixed(BLUE, YELLOW, (distance - 0.35) / 0.15)
    return mixed(mixed(YELLOW, ORANGE, min(1, (distance - 0.5) / 0.25)), RED, along * 0.7)


def pixel(x, y, edge, boosts):
    along = x / LONG
    across = abs(y + 0.5 - WIDE / 2) / (WIDE / 2)
    half = (1 - along ** 1.6) * edge
    if across >= half:
        return 0, 0, 0, 0
    distance = across / half
    core = distance
    if boosts:
        swell = 0.6 + 0.4 * abs(math.cos(math.pi * along * DIAMONDS))
        core = min(1, distance / swell)
    solid = 1 if distance < 0.5 else 1 - (distance - 0.5) * 1.3
    alpha = solid * (1 - along ** 2.2)
    return *coloured(core, along), round(255 * max(0, min(1, alpha)))


def frame(image, top, boosts, seed):
    dice = random.Random(seed)
    edges = [0.82 + 0.18 * dice.random() for _ in range(LONG // 4 + 1)]
    for x in range(LONG):
        for y in range(WIDE):
            image.putpixel((x, top + y), pixel(x, y, edges[x // 4], boosts))


def disc(image, left, top, colour_of):
    for x in range(WIDE):
        for y in range(WIDE):
            distance = math.hypot(x + 0.5 - WIDE / 2, y + 0.5 - WIDE / 2) / (WIDE / 2)
            image.putpixel((left + x, top + y), colour_of(distance))


def glow(distance):
    return (*coloured(distance, 0), round(255 * (1 - distance ** 2))) if distance < 1 else (0, 0, 0, 0)


def ring(distance):
    return (*mixed(WHITE, BLUE, distance), 210) if 0.55 < distance < 0.95 else (0, 0, 0, 0)


def exhaust():
    image = Image.new("RGBA", (LONG, WIDE * (2 * FRAMES + 1)))
    for number in range(FRAMES):
        frame(image, number * WIDE, False, number)
        frame(image, (FRAMES + number) * WIDE, True, 50 + number)
    disc(image, 0, 2 * FRAMES * WIDE, glow)
    disc(image, WIDE, 2 * FRAMES * WIDE, ring)
    return image


def flash(seed):
    dice = random.Random(seed)
    points = [0.75 + 0.25 * dice.random() for _ in range(10)]
    image = Image.new("RGBA", (WIDE, WIDE))

    def star(x, y):
        dx, dy = x + 0.5 - WIDE / 2, y + 0.5 - WIDE / 2
        turn = (math.atan2(dy, dx) / math.tau % 1) * len(points)
        near = 1 - abs(turn % 1 - 0.5) * 2
        reach = points[int(turn) % len(points)] * (0.5 + 0.5 * near)
        distance = math.hypot(dx, dy) / (WIDE / 2) / reach
        if distance >= 1:
            return 0, 0, 0, 0
        return *(WHITE if distance < 0.5 else mixed(YELLOW, ORANGE, distance)), 255 if distance < 0.8 else 170

    for x in range(WIDE):
        for y in range(WIDE):
            image.putpixel((x, y), star(x, y))
    return image


if __name__ == "__main__":
    exhaust().save(ASSETS / "entity/exhaust_flame.png")
    for number in range(FRAMES):
        flash(number).save(ASSETS / f"particle/muzzle_flash_{number}.png")
