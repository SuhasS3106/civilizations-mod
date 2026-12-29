import json
import os
import runpy
import shutil
import subprocess
import sys
from pathlib import Path

import pytest

MOD = Path(__file__).resolve().parents[2]
DATA = "src/main/resources/data/civilizations"
BOX = {"back": -1, "front": 1, "left": -1, "right": 1, "bottom": 2.6, "top": 3}


@pytest.fixture
def copy(tmp_path):
    for folder in ("blocksmith/entities", "blocksmith/kit", "blocksmith/textures/entity", DATA):
        shutil.copytree(MOD / folder, tmp_path / folder)
    (tmp_path / "blocksmith/hand_edits.json").unlink(missing_ok=True)
    return tmp_path


def read(copy, name):
    return json.loads((copy / DATA / f"{name}.json").read_text(encoding="utf-8"))


def write(copy, name, document):
    (copy / DATA / f"{name}.json").write_text(json.dumps(document), encoding="utf-8")


def mark(copy, **parts):
    marks = {f"civilizations:{name}": found for name, found in parts.items()}
    (copy / "blocksmith/hand_edits.json").write_text(json.dumps(marks), encoding="utf-8")


def run(copy, script):
    for name in ("hand_edits", "craft", "materials", "steel"):
        sys.modules.pop(name, None)
    path = list(sys.path)
    try:
        runpy.run_path(str(copy / f"blocksmith/entities/{script}.py"), run_name="__main__")
    finally:
        sys.path[:] = path


def test_seats_of_a_marked_vehicle_stay(copy):
    seats = read(copy, "craft_seats")
    original = json.loads(json.dumps(seats))
    for name in ("tank", "truck"):
        seats[f"civilizations:{name}"]["driver"]["place"] = [9, 9, 9]
    del seats["civilizations:tank"]["loader"]
    write(copy, "craft_seats", seats)
    mark(copy, tank=["seats"], truck=["model"])
    run(copy, "seat_places")
    after = read(copy, "craft_seats")
    assert after["civilizations:tank"]["driver"]["place"] == [9, 9, 9]
    assert "loader" in after["civilizations:tank"]
    assert after["civilizations:truck"]["driver"]["place"] != [9, 9, 9]
    assert after.keys() == original.keys()


def test_boxes_of_marked_vehicles_stay(copy):
    solids = read(copy, "craft_solids")
    solids["civilizations:tank"] = solids["civilizations:cruiser"] = solids["civilizations:destroyer"] = [BOX]
    write(copy, "craft_solids", solids)
    mark(copy, tank=["solids"], cruiser=["solids"])
    run(copy, "solid_places")
    after = read(copy, "craft_solids")
    assert after["civilizations:tank"] == after["civilizations:cruiser"] == [BOX]
    assert len(after["civilizations:destroyer"]) > 1


def test_model_script_does_not_change_a_marked_model(copy):
    folder = copy / "blocksmith/entities"
    for name in ("tank", "truck"):
        path = folder / f"{name}.entity.json"
        path.write_text(path.read_text(encoding="utf-8").replace('"pivot"', '"pivot" ', 1), encoding="utf-8")
    before = {name: (folder / f"{name}.entity.json").read_bytes() for name in ("tank", "truck")}
    mark(copy, tank=["model"])
    subprocess.run([sys.executable, "entities/vehicles.py"], cwd=copy / "blocksmith", check=True, env=dict(os.environ))
    assert (folder / "tank.entity.json").read_bytes() == before["tank"]
    assert (folder / "truck.entity.json").read_bytes() != before["truck"]
