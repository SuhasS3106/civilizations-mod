import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
TARGET = HERE.parents[1] / "src/main/resources/data/civilizations/craft_guns.json"
PIXELS = 16
SAME_FRONT = 0.2
LOWEST = 8
HIGHEST = -30
STEEP = {"anti_air_gun": -85, "mobile_anti_air": -85, "guided_missile": -80, "missile_crew": -60, "mortar": -85,
         "howitzer": -70, "self_propelled_gun": -70, "rocket_artillery": -60}
TURN_SPEED = {"anti_air_gun": 8, "mobile_anti_air": 8, "armoured_car": 8, "half_track": 8, "gunboat": 5,
              "coast_gun": 2, "guided_missile": 4, "missile_crew": 5}
SIGHTS = {"anti_air_gun": (0, 2.6, 0), "armoured_car": (0, 2.75, 0), "armoured_train": (0, 4, 0),
          "battle_tank": (0, 2.95, 0), "bunker_gun": (0, 2.25, 0), "cannon": (0, 2, -0.6), "catapult": (0, 4, -0.5),
          "coast_gun": (0, 3.3, 0), "field_gun": (0, 2.3, -0.4), "guided_missile": (1.3, 3, 0),
          "half_track": (0, 3, 0), "howitzer": (0, 2.6, -0.4), "infantry_carrier": (0, 3, 0),
          "missile_crew": (0, 1.9, 0), "mobile_anti_air": (0, 3.8, 0), "mortar": (0, 2.1, -0.6),
          "rocket_artillery": (2.2, 3.6, 0), "self_propelled_gun": (0, 4.1, 0), "tank": (0, 3, 0)}
USUAL_TURN_SPEED = 3
NOT_A_GUN = {"supply_wagon", "bomber"}


def mount(kind, weapon, ends, down=0):
    return {"weapon": f"civilizations:{weapon}", "mount": kind, "pivot": [0, 0, 0], "rest": down, "highest": down,
            "lowest": down, "ends": [list(end) for end in ends]}


def fixed(weapon, *ends, down=0):
    return mount("fixed", weapon, ends, down)


def free(weapon, *ends):
    return mount("free", weapon, ends)


def both_sides(right, up, ahead):
    return (-right, up, ahead), (right, up, ahead)


def along_the_sides(right, up, *places):
    return [end for ahead in places for end in both_sides(right, up, ahead)]


TABLE = {
    "aircraft_carrier": [free("anti_air_gun", *along_the_sides(16.7, 4.4, 28.6, -5.2, -36.4))],
    "jet_carrier": [free("anti_air_gun", *along_the_sides(19.7, 4.4, 33, -6, -42)),
                    free("guided_missile", *along_the_sides(19.7, 4.8, 33))],
    "sailing_warship": [free("ship_cannon", *along_the_sides(3.5, 1.3, 5.1, 3.3, 1.4, -0.5, -2.4, -4.3, -6.1))],
    "galley": [free("catapult", (0, 3, 3))],
    "destroyer": [free("depth_charge", *both_sides(1.5, 1.8, -17))],
    "fighter": [fixed("aircraft_gun", *both_sides(1.54, 1.08, 2.1), *both_sides(1.79, 1.08, 2.1))],
    "jet_fighter": [fixed("aircraft_gun", *both_sides(0.66, 2.16, 2.2)),
                    fixed("guided_missile", *both_sides(2.75, 1.46, 0.8))],
    "drone": [fixed("drone_gun", (0.0, 0.3, 1.0))],
    "helicopter": [fixed("guided_missile", *both_sides(1.06, 0.9, 0.7))],
    "bomber": [fixed("bomb", (0, 1.1, 0), down=90)],
    "jet_bomber": [fixed("bomb", (0, 1.1, 0), down=90)],
    "catapult": [mount("carriage", "catapult", [(0, 3.2, 0.4)])],
    "missile_destroyer": [free("guided_missile", *both_sides(2, 2.3, -3.1)), free("anti_air_gun", (0, 3.8, -10.8)),
                          free("depth_charge", *both_sides(1.5, 1.8, -17))],
    "submarine": [free("torpedo", (0, 0.8, 13.5))],
    "modern_submarine": [free("torpedo", (0, 0.8, 13.5)), free("guided_missile", (0, 4.4, 3))],
}


def rounded(values):
    return [round(value, 4) for value in values]


def local(point):
    x, y, z = point
    return rounded((-x / PIXELS, -y / PIXELS, -z / PIXELS))


def ends_of(bone):
    front = min(cube["origin"][2] for cube in bone["cubes"])
    middles = {(round(cube["origin"][0] + cube["size"][0] / 2, 2), round(cube["origin"][1] + cube["size"][1] / 2, 2))
               for cube in bone["cubes"] if cube["origin"][2] - front < SAME_FRONT}
    return [local((x, y, front)) for x, y in sorted(middles)]


def barrel(model, bone, turret):
    pitch, yaw, _ = bone["rotation"]
    if yaw:
        raise ValueError(f"{model}: the barrel {bone['name']} is turned to the side")
    place = {"mount": "turret" if turret else "carriage", "pivot": local(bone["pivot"]), "rest": pitch,
             "highest": STEEP.get(model, HIGHEST), "lowest": LOWEST, "ends": ends_of(bone),
             "turn_speed": TURN_SPEED.get(model, USUAL_TURN_SPEED)}
    if turret:
        place["turret"] = local(turret["pivot"])
        place["turret_yaw"] = turret["rotation"][1]
    return place


def barrels(model, bones, turret=None):
    found = []
    for bone in bones:
        if bone["name"].startswith("barrel"):
            found.append(barrel(model, bone, turret))
        else:
            found += barrels(model, bone.get("children", []), bone if bone["name"].startswith("turret") else turret)
    return found


def with_sight(model, places):
    if model in SIGHTS:
        places[0]["sight"] = list(SIGHTS[model])
    return places


def place_of(path):
    model = path.name.removesuffix(".entity.json")
    body = json.loads(path.read_text(encoding="utf-8"))["bones"][0]
    moving = [] if model in NOT_A_GUN else barrels(model, body.get("children", []))
    return model, with_sight(model, TABLE.get(model, []) + moving)


if __name__ == "__main__":
    places = {f"civilizations:{model}": found
              for model, found in map(place_of, sorted(HERE.glob("*.entity.json"))) if found}
    TARGET.write_text(json.dumps(places, indent=1) + "\n", encoding="utf-8", newline="\n")
    print(len(places), "models with guns")
