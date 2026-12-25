import math
import sys
from pathlib import Path

from blocksmith.core.authoring import AnimationSet

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from motion import sample_times, track, wave

animations = AnimationSet("civilizations:cog")


def sail_with_wind(animation, lean, flutter, swell, cycles):
    times = sample_times(animation.length, 24)

    def turn(time):
        return 2 * math.pi * cycles * time / animation.length

    track(animation, "sail", "rotation", times, lambda time: (lean + flutter * math.sin(turn(time)), 0, 0))
    track(animation, "sail", "scale", times, lambda time: (1, 1, swell + 0.08 * math.sin(turn(time) + 0.8)))
    track(
        animation,
        "pennant",
        "rotation",
        times,
        lambda time: (3 * math.sin(turn(time)), 12 * math.sin(2 * turn(time)), 0),
    )


def ride(animation, heave, roll, pitch):
    wave(animation, "body", "position", (0, heave, 0))
    wave(animation, "body", "rotation", (pitch, 0, roll), phase=0.25)


idle = animations.add("idle", 6.0, looping=True)
ride(idle, 0.5, 0.6, 0.2)
sail_with_wind(idle, 0, 1.0, 0.75, 2)

walk = animations.add("walk", 5.0, looping=True)
ride(walk, 0.7, 0.8, 0.4)
sail_with_wind(walk, 1, 1.0, 1.05, 2)
wave(walk, "rudder", "rotation", (0, 5, 0))

run = animations.add("run", 3.0, looping=True)
ride(run, 0.9, 1.0, 0.7)
sail_with_wind(run, 2, 1.2, 1.3, 2)
wave(run, "rudder", "rotation", (0, 7, 0))

animations.save("animations/cog.anim.json")
