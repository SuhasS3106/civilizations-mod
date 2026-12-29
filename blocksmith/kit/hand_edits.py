import json
from pathlib import Path

MARKS = Path(__file__).resolve().parents[1] / "hand_edits.json"


def is_hand_edited(model, part):
    if not MARKS.is_file():
        return False
    return part in json.loads(MARKS.read_text(encoding="utf-8")).get(model, ())


def kept_seats(model, generated, saved):
    if not is_hand_edited(model, "seats"):
        return generated
    return {role: saved.get(model, {}).get(role, seat) for role, seat in generated.items()}


def kept_solids(generated, saved):
    kept = {model: saved.get(model, []) if is_hand_edited(model, "solids") else boxes
            for model, boxes in generated.items()}
    extra = {model: boxes for model, boxes in saved.items() if model not in kept and is_hand_edited(model, "solids")}
    return {model: boxes for model, boxes in {**kept, **extra}.items() if boxes}
