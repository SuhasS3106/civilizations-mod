import sys
from pathlib import Path

from blocksmith.core.authoring import AnimationSet

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from motion import follow, roll, sample_times, track, wave

WHEELS = tuple((f"wheel_{axle}{side}", 1) for axle in "fb" for side in "lr")
THROW = ((0.0, 0), (0.15, -2), (0.4, 80, 0.7), (0.5, 70), (0.6, 78), (0.85, 76), (2.8, 0), (3.0, 0))
WIND = ((0.0, 0), (0.15, 0), (0.4, -300), (0.85, -300), (2.8, 360), (3.0, 360))
RELEASE = 0.4
RELOAD = 2.8

animations = AnimationSet("civilizations:catapult")

idle = animations.add("idle", 3.0, looping=True)
wave(idle, "arm", "rotation", (0.4, 0, 0))

walk = animations.add("walk", 2.0, looping=True)
roll(walk, WHEELS)
wave(walk, "arm", "rotation", (0.7, 0, 0), cycles=2)

run = animations.add("run", 1.0, looping=True)
roll(run, WHEELS)
wave(run, "arm", "rotation", (1.0, 0, 0), cycles=2)

attack = animations.add("attack", 3.0)
track(attack, "arm", "rotation", sample_times(3.0, 60, THROW), lambda time: (follow(THROW, time), 0, 0))
track(attack, "winch", "rotation", sample_times(3.0, 30, WIND), lambda time: (follow(WIND, time), 0, 0))
for time, size in ((0.0, 1), (RELEASE, 1), (RELEASE + 0.05, 0), (RELOAD, 0), (3.0, 1)):
    attack.key("stone", "scale", time, (size, size, size), "linear")

animations.save("animations/catapult.anim.json")
