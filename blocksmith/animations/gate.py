import sys
from pathlib import Path

from blocksmith.core.authoring import AnimationSet

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from motion import ease, sample_times, track

WINGS = (("wing_left", -90), ("wing_right", 90))

animations = AnimationSet("civilizations:gate")

for name in ("idle", "walk", "run"):
    still = animations.add(name, 2.0, looping=True)
    for wing, _ in WINGS:
        still.key(wing, "rotation", 0.0, (0, 0, 0), "linear")
        still.key(wing, "rotation", 2.0, (0, 0, 0), "linear")


def turn_wings(name, start, end):
    animation = animations.add(name, 1.0)
    for wing, angle in WINGS:
        track(
            animation,
            wing,
            "rotation",
            sample_times(1.0, 12),
            lambda time, angle=angle: (0, angle * ease(start, end, time), 0),
        )


turn_wings("open", 0, 1)
turn_wings("close", 1, 0)

animations.save("animations/gate.anim.json")
