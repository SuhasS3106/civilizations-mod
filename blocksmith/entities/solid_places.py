import json
import math
import sys
from itertools import product
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from hand_edits import kept_solids

HERE = Path(__file__).resolve().parent
DATA = HERE.parents[1] / "src/main/resources/data/civilizations"
TARGET = DATA / "craft_solids.json"
PIXELS = 16
LOOSE = ("sail", "panel", "yard", "stay", "back_stay", "fore_stay", "main_stay", "mizzen_stay", "shroud", "ratline",
         "pennant", "oar", "rail", "jump_wire", "boom", "fall", "rotor", "awning")
ABOVE_THE_DECK = 0.3
PLATFORM = 0.9
POST = 0.3
POST_HEIGHT = 1.2
MOST_TURNED = 1.6
SAME = 0.15


def times(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def turned(rotation):
    x, y, z = (math.radians(angle) for angle in rotation)
    about_x = [[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]]
    about_y = [[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]]
    about_z = [[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]]
    return times(about_z, times(about_y, about_x))


def moved(place, turn, point):
    return [place[i] + sum(turn[i][k] * point[k] for k in range(3)) for i in range(3)]


def cubes(bone, place, turn):
    if bone["name"].startswith(LOOSE):
        return
    here = moved(place, turn, bone["pivot"])
    way = times(turn, turned(bone["rotation"]))
    for cube in bone["cubes"]:
        corners = [moved(here, way, [cube["origin"][i] + cube["size"][i] * part[i] for i in range(3)])
                   for part in product((0, 1), repeat=3)]
        low = [min(corner[i] for corner in corners) / PIXELS for i in range(3)]
        high = [max(corner[i] for corner in corners) / PIXELS for i in range(3)]
        faces = sorted(size / PIXELS for size in cube["size"])
        yield {"back": -high[2], "front": -low[2], "left": -high[0], "right": -low[0], "bottom": -high[1],
               "top": -low[1]}, faces
    for child in bone["children"]:
        yield from cubes(child, here, way)


def is_solid(box, faces, deck):
    length, width, height = (box["front"] - box["back"], box["right"] - box["left"], box["top"] - box["bottom"])
    narrow = min(length, width)
    is_straight = length * width * height <= MOST_TURNED * faces[0] * faces[1] * faces[2]
    is_large = narrow >= PLATFORM or narrow >= POST and height >= POST_HEIGHT
    return box["top"] > deck + ABOVE_THE_DECK and is_straight and is_large


def contains(outer, inner):
    return (all(outer[side] <= inner[side] + SAME for side in ("back", "left", "bottom"))
            and all(outer[side] >= inner[side] - SAME for side in ("front", "right", "top")))


def volume(box):
    return (box["front"] - box["back"]) * (box["right"] - box["left"]) * (box["top"] - box["bottom"])


def solids(model, deck):
    body = json.loads((HERE / f"{model}.entity.json").read_text(encoding="utf-8"))["bones"][0]
    level = [[1, 0, 0], [0, 1, 0], [0, 0, 1]]
    found = [{**box, "bottom": max(box["bottom"], deck)}
             for box, faces in cubes({**body, "pivot": [0, 0, 0]}, [0, 0, 0], level) if is_solid(box, faces, deck)]
    kept = []
    for box in sorted(found, key=volume, reverse=True):
        if not any(contains(other, box) for other in kept):
            kept.append(box)
    return [{side: round(value, 3) for side, value in box.items()} for box in kept]


def ships():
    for path in sorted((DATA / "civ_unit").glob("*.json")):
        unit = json.loads(path.read_text(encoding="utf-8"))
        if unit["movement"]["kind"] == "hull":
            yield unit["body"]["model"], unit["body"]["seat_height"]


if __name__ == "__main__":
    places = kept_solids({model: solids(model.split(":")[1], deck) for model, deck in ships()},
                         json.loads(TARGET.read_text(encoding="utf-8")))
    lines = [f' "{model}": [\n' + ",\n".join(f"  {json.dumps(box)}" for box in boxes) + "\n ]"
             for model, boxes in places.items()]
    TARGET.write_text("{\n" + ",\n".join(lines) + "\n}\n", encoding="utf-8", newline="\n")
    print({model: len(boxes) for model, boxes in places.items()})
