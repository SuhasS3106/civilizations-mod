import sys
from pathlib import Path

from blocksmith.core.authoring import AnimationSet

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from motion import roll, wave

FRONT_RADIUS = 7
REAR_RADIUS = 9
FRONT_TURNS = 9
REAR_TURNS = 7
WHEELS = tuple((f"wheel_f{side}", FRONT_TURNS) for side in "lr") + tuple((f"wheel_b{side}", REAR_TURNS) for side in "lr")

animations = AnimationSet("civilizations:supply_wagon")

idle = animations.add("idle", 3.0, looping=True)
wave(idle, "bucket", "rotation", (1.5, 0, 0))

walk = animations.add("walk", 10.5, looping=True)
roll(walk, WHEELS)
wave(walk, "bucket", "rotation", (7, 0, 0), cycles=9, steps=108)

run = animations.add("run", 5.25, looping=True)
roll(run, WHEELS)
wave(run, "bucket", "rotation", (12, 0, 0), cycles=6, steps=72)

animations.save("animations/supply_wagon.anim.json")
