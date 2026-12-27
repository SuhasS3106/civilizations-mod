import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
TARGET = HERE.parents[1] / "src/main/resources/data/civilizations/craft_exhausts.json"
PIXELS = 16
NOZZLES = {"jet_fighter": ("burner_", 4.68), "jet_bomber": ("engine_", 5), "missile": ("body", 1.6)}


def nozzles(bone, prefix, above=(0, 0, 0)):
    pivot = [a + b for a, b in zip(above, bone["pivot"])]
    if bone["name"].startswith(prefix):
        end = max(cube["origin"][2] + cube["size"][2] for cube in bone["cubes"])
        yield [round(value / PIXELS, 4) for value in (pivot[0], pivot[1], pivot[2] + end)]
    for child in bone.get("children", []):
        yield from nozzles(child, prefix, pivot)


def exhausts(model, prefix, radius):
    body = json.loads((HERE / f"{model}.entity.json").read_text(encoding="utf-8"))["bones"][0]
    return {"radius": round(radius / PIXELS, 4), "places": list(nozzles(body, prefix))}


if __name__ == "__main__":
    found = {f"civilizations:{model}": exhausts(model, *nozzle) for model, nozzle in NOZZLES.items()}
    TARGET.write_text(json.dumps(found, indent=1) + "\n", encoding="utf-8", newline="\n")
    print(found)
