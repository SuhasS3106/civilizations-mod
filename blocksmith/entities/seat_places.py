import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from hand_edits import kept_seats

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
UNITS_DIR = ROOT / "src/main/resources/data/civilizations/civ_unit"
TARGET = ROOT / "src/main/resources/data/civilizations/craft_seats.json"

CLOSED_MODELS = {
    "civilizations:armoured_car",
    "civilizations:armoured_train",
    "civilizations:battle_tank",
    "civilizations:bomber",
    "civilizations:bunker_gun",
    "civilizations:fighter",
    "civilizations:helicopter",
    "civilizations:infantry_carrier",
    "civilizations:jet_bomber",
    "civilizations:jet_fighter",
    "civilizations:modern_submarine",
    "civilizations:rocket_artillery",
    "civilizations:self_propelled_gun",
    "civilizations:submarine",
    "civilizations:tank",
    "civilizations:transport_plane",
}

EDGE_OF_THE_DECK = 0.6
STANDING_SEATS ={"sailor", "spotter", "guard", "pusher", "loader"}


def seat_pose(seat: str, inside: bool, kind: str) -> str:
    if inside:
        return "sits"
    base = seat.split("_")[0]
    if base in STANDING_SEATS or kind in ("hull", "tether", "wheel"):
        return "stands"
    return "sits"


def seat_yaw(seat: str, index: int) -> float:
    if seat == "gunner_2":
        return 90.0
    if seat == "gunner_3":
        return -90.0
    if seat == "guard":
        return 180.0
    if seat.startswith("rower_"):
        return 90.0 if index % 2 == 0 else -90.0
    return 0.0


def carrier_seats(seats: list, body: dict) -> dict:
    helm = body["helm"]
    result = {"driver": {"place": [helm["right"], helm["height"], helm["ahead"]], "yaw": 0.0, "pose": "stands",
                         "inside": False}}
    edge = body["deck"]["width"] / 2 - EDGE_OF_THE_DECK
    for index, seat in enumerate(seat for seat in seats if seat != "driver"):
        side = -1 if index % 2 == 0 else 1
        ahead = body["length"] * (0.29 - 0.29 * (index // 2))
        result[seat] = {"place": [side * edge, body["deck"]["height"], round(ahead, 3)], "yaw": 90.0 * side,
                        "pose": "stands", "inside": False}
    return result


def build_seats(unit: dict) -> dict:
    body = unit.get("body", {})
    model = body.get("model", unit["id"])
    seats = unit.get("crew", {}).get("seats", [])
    if not seats:
        return {}
    length = float(body.get("length", 3))
    width = float(body.get("width", 2))
    height = float(body.get("height", 2))
    kind = unit.get("movement", {}).get("kind", "track")
    inside = model in CLOSED_MODELS
    helm = body.get("helm", {})
    base_y = round(float(helm.get("height", max(0.4, height * 0.45))), 3)

    max_z = max(0.6, length / 2.0 - 0.35)
    max_x = max(0.35, width / 2.0 - 0.3)

    if "deck" in body:
        return carrier_seats(seats, body)

    n = len(seats)
    result = {}
    placed = []

    for i, seat in enumerate(seats):
        if n == 1:
            x, z = 0.0, round(float(helm.get("ahead", 0.0)), 3)
            z = max(-max_z, min(max_z, z))
        else:
            rows = max(2, math.ceil(n / 2.0))
            if n <= 3:
                frac = i / (n - 1)
                z = max_z * (1.0 - 2.0 * frac)
                x = 0.0 if n == 2 or i == 1 else (0.3 if i == 0 else -0.3)
                x = max(-max_x, min(max_x, x))
            else:
                row = i // 2
                col = i % 2
                frac = row / max(1, rows - 1)
                z = max_z * (1.0 - 2.0 * frac)
                side = -1.0 if col == 0 else 1.0
                x = side * min(max_x, max(0.35, max_x * 0.65))

        y = base_y
        if seat.startswith("gunner") and not inside and kind == "hull":
            y = round(base_y + 0.25, 3)

        for px, py, pz in placed:
            dist = math.sqrt((x - px) ** 2 + (y - py) ** 2 + (z - pz) ** 2)
            if dist < 0.55:
                if abs(x) + 0.6 <= max_x + 0.45:
                    x = x + 0.6 if x >= 0 else x - 0.6
                else:
                    z = z - 0.6 if z >= 0 else z + 0.6

        x = round(x, 3)
        y = round(y, 3)
        z = round(z, 3)
        placed.append((x, y, z))
        result[seat] = {
            "place": [x, y, z],
            "yaw": seat_yaw(seat, i),
            "pose": seat_pose(seat, inside, kind),
            "inside": inside,
        }

    return result


def main():
    by_model = {}
    saved = json.loads(TARGET.read_text(encoding="utf-8"))
    for path in sorted(UNITS_DIR.glob("*.json")):
        unit = json.loads(path.read_text(encoding="utf-8"))
        seats = unit.get("crew", {}).get("seats", [])
        if not seats:
            continue
        model = unit.get("body", {}).get("model", unit["id"])
        by_model[model] = kept_seats(model, build_seats(unit), saved)
    TARGET.write_text(json.dumps(by_model, indent=1) + "\n", encoding="utf-8", newline="\n")
    print(f"Wrote seats for {len(by_model)} models to {TARGET}")


if __name__ == "__main__":
    main()
