import math
import sys
from pathlib import Path

from blocksmith.core.authoring import AnimationSet

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from motion import sample_times, track, wave

OARS = 13

animations = AnimationSet("civilizations:galley")


def row(animation, sweep, lift, dip=0.0, steps=16):
    times = sample_times(animation.length, steps)
    for side_name, side in (("l", -1), ("r", 1)):
        for index in range(OARS):
            lag = 0.012 * index

            def stroke(time, side=side, lag=lag):
                turn = 2 * math.pi * (time / animation.length - lag)
                rise = dip - lift * math.sin(turn)
                return 0, side * sweep * math.cos(turn), -side * rise

            track(animation, f"oar_{side_name}{index + 1}", "rotation", times, stroke)


def ride(animation, heave, roll, pitch):
    wave(animation, "body", "position", (0, heave, 0))
    wave(animation, "body", "rotation", (pitch, 0, roll), phase=0.25)


def sails_with_wind(animation, flutter, swell, cycles):
    times = sample_times(animation.length, 16)

    def turn(time):
        return 2 * math.pi * cycles * time / animation.length

    for index, sail in enumerate(("sail_main", "sail_fore")):
        track(
            animation,
            sail,
            "rotation",
            times,
            lambda time, index=index: (0, flutter * math.sin(turn(time) + index), 0),
        )
        track(
            animation,
            sail,
            "scale",
            times,
            lambda time, index=index: (swell + 0.12 * math.sin(turn(time) + index + 0.8), 1, 1),
        )
    track(animation, "pennant", "rotation", times, lambda time: (0, 12 * math.sin(2 * turn(time)), 0))


idle = animations.add("idle", 6.0, looping=True)
ride(idle, 0.4, 0.5, 0.1)
row(idle, 1.5, 1.2)
sails_with_wind(idle, 1.5, 0.7, 2)

walk = animations.add("walk", 2.4, looping=True)
ride(walk, 0.4, 0.4, 0.1)
row(walk, 17, 7, 4)
sails_with_wind(walk, 1.5, 1.0, 1)

run = animations.add("run", 1.4, looping=True)
ride(run, 0.5, 0.4, 0.15)
row(run, 21, 8, 4)
sails_with_wind(run, 2, 1.3, 1)

animations.save("animations/galley.anim.json")
