import math
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/civilizations"
SIZE = 1024
CENTRE = SIZE / 2
RADIUS = 480
SHADOW = 90
LINE = 1.0
POST = 4.0
POST_FROM = 250
MARK_STEP = 62
MARK_HALF = 9
GAP = 6
INK = (12, 12, 14)
RIM = (46, 48, 52)


def smooth(low, high, value):
    share = min(1, max(0, (value - low) / (high - low)))
    return share * share * (3 - 2 * share)


def cross(along, across):
    if along < GAP or along > RADIUS:
        return 0
    half = POST if along > POST_FROM else LINE
    line = 1 - smooth(half, half + 1, across)
    marks = [abs(along - MARK_STEP * step) for step in (1, 2, 3)]
    mark = (1 - smooth(LINE, LINE + 1, min(marks))) * (1 - smooth(MARK_HALF, MARK_HALF + 1, across))
    return max(line, mark)


def pixel(x, y):
    across, down = abs(x + 0.5 - CENTRE), abs(y + 0.5 - CENTRE)
    away = math.hypot(across, down)
    if away > RADIUS:
        rim = smooth(RADIUS + 14, RADIUS + 5, away) if away > RADIUS + 5 else 1
        shade = tuple(round(channel * rim * 0.7) for channel in RIM)
        return shade + (255,)
    dark = 0.9 * smooth(RADIUS - SHADOW, RADIUS, away) ** 1.6
    dot = 1 - smooth(1.6, 2.6, away)
    ink = 0.92 * max(cross(across, down), cross(down, across), dot)
    alpha = 1 - (1 - dark) * (1 - ink)
    return INK + (round(255 * alpha),)


if __name__ == "__main__":
    image = Image.new("RGBA", (SIZE, SIZE))
    image.putdata([pixel(x, y) for y in range(SIZE) for x in range(SIZE)])
    folder = ASSETS / "textures/gui"
    image.save(folder / "gun_scope.png", optimize=True)
    (folder / "gun_scope.png.mcmeta").write_text('{\n\t"texture": { "blur": true, "clamp": true }\n}\n',
                                                 encoding="utf-8", newline="\n")
