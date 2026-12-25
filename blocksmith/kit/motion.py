import math

DIGITS = 4


def settle(values):
    return tuple(round(value, DIGITS) + 0.0 for value in values)


def ease(start, end, fraction, sharpness=0.0):
    smooth = (1 - math.cos(math.pi * fraction)) / 2
    return start + (end - start) * (smooth * (1 - sharpness) + fraction**2 * sharpness)


def follow(stops, time):
    previous = stops[0]
    for stop in stops[1:]:
        if time <= stop[0]:
            fraction = (time - previous[0]) / (stop[0] - previous[0])
            return ease(previous[1], stop[1], fraction, stop[2] if len(stop) > 2 else 0.0)
        previous = stop
    return stops[-1][1]


def sample_times(length, steps, stops=()):
    times = {round(length * index / steps, DIGITS) for index in range(steps + 1)}
    return sorted(times | {round(stop[0], DIGITS) for stop in stops})


def track(animation, bone, channel, times, pose):
    for time in times:
        animation.key(bone, channel, time, settle(pose(time)), "linear")


def roll(animation, wheels, turns=1):
    for wheel, factor in wheels:
        animation.key(wheel, "rotation", 0.0, (0, 0, 0), "linear")
        animation.key(wheel, "rotation", animation.length, (360 * turns * factor, 0, 0), "linear")


def wave(animation, bone, channel, amplitude, cycles=1, phase=0.0, steps=16):
    def pose(time):
        angle = 2 * math.pi * (cycles * time / animation.length + phase)
        return tuple(value * math.sin(angle) for value in amplitude)

    track(animation, bone, channel, sample_times(animation.length, steps), pose)
