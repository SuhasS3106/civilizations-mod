import math
import sys
from pathlib import Path

from blocksmith.core.authoring import AnimationSet

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "kit"))

from motion import follow, roll, sample_times, track

ROPE_LENGTH = 18.5
ROPES = ("rope_fl", "rope_fr", "rope_bl", "rope_br")
WHEELS = tuple((f"wheel_{axle}{side}", 1) for axle in "fb" for side in "lr")
STRIKE = ((0.0, 0), (0.6, 33), (0.85, -38, 0.8), (0.98, -20), (1.22, 7), (1.5, 0))

animations = AnimationSet("civilizations:ram")


def swing(animation, angle, times):
    def log_position(time):
        turn = math.radians(angle(time))
        return 0, ROPE_LENGTH * (1 - math.cos(turn)), ROPE_LENGTH * math.sin(turn)

    track(animation, "log", "position", times, log_position)
    for rope in ROPES:
        track(animation, rope, "rotation", times, lambda time: (angle(time), 0, 0))


def sway(animation, degrees):
    times = sample_times(animation.length, 16)
    swing(animation, lambda time: degrees * math.sin(2 * math.pi * time / animation.length), times)


idle = animations.add("idle", 3.0, looping=True)
sway(idle, 0.8)

walk = animations.add("walk", 2.0, looping=True)
roll(walk, WHEELS)
sway(walk, 2.5)

run = animations.add("run", 1.0, looping=True)
roll(run, WHEELS)
sway(run, 4)

attack = animations.add("attack", 1.5)
swing(attack, lambda time: follow(STRIKE, time), sample_times(1.5, 30, STRIKE))

animations.save("animations/ram.anim.json")
