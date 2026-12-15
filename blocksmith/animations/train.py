import math
from blocksmith.core.authoring import AnimationSet

BIG_WHEELS = (
    "wheel_d1l",
    "wheel_d1r",
    "wheel_d2l",
    "wheel_d2r",
    "wheel_d3l",
    "wheel_d3r",
)
TRAILING_WHEELS = (
    "wheel_rl",
    "wheel_rr",
)
SMALL_WHEELS = (
    "wheel_f1l",
    "wheel_f1r",
    "wheel_f2l",
    "wheel_f2r",
    "wheel_t1l",
    "wheel_t1r",
    "wheel_t2l",
    "wheel_t2r",
    "wheel_t3l",
    "wheel_t3r",
    "wheel_t4l",
    "wheel_t4r",
)

animations = AnimationSet("civilizations:train")

idle = animations.add("idle", 2.0, looping=True)
idle.key("chassis", "position", 0.0, (0.0, 0.0, 0.0), "linear")
idle.key("chassis", "position", 2.0, (0.0, 0.0, 0.0), "linear")


def add_mechanical_drive(anim, length):
    steps = 32
    for i in range(steps + 1):
        f = i / steps
        t = round(f * length, 4)
        for w in BIG_WHEELS:
            anim.key(w, "rotation", t, (round(f * 1440.0, 4), 0.0, 0.0), "linear")
        for w in TRAILING_WHEELS:
            anim.key(w, "rotation", t, (round(f * 2160.0, 4), 0.0, 0.0), "linear")
        for w in SMALL_WHEELS:
            anim.key(w, "rotation", t, (round(f * 3240.0, 4), 0.0, 0.0), "linear")

        rad_l = math.radians(f * 1440.0)
        rad_r = math.radians(f * 1440.0 + 90.0)
        anim.key(
            "rod_l",
            "position",
            t,
            (0.0, round(3.5 * math.cos(rad_l), 4), round(-3.5 * math.sin(rad_l), 4)),
            "catmullrom",
        )
        anim.key(
            "rod_r",
            "position",
            t,
            (0.0, round(3.5 * math.cos(rad_r), 4), round(-3.5 * math.sin(rad_r), 4)),
            "catmullrom",
        )
        anim.key(
            "valve_l",
            "position",
            t,
            (0.0, 0.0, round(-2.8 * math.sin(rad_l), 4)),
            "catmullrom",
        )
        anim.key(
            "valve_r",
            "position",
            t,
            (0.0, 0.0, round(-2.8 * math.sin(rad_r), 4)),
            "catmullrom",
        )


walk = animations.add("walk", 4.8, looping=True)
add_mechanical_drive(walk, 4.8)

run = animations.add("run", 2.4, looping=True)
add_mechanical_drive(run, 2.4)

bell = animations.add("bell", 2.0, looping=True)
for t, rz in (
    (0.0, 0.0),
    (0.25, 32.0),
    (0.5, 0.0),
    (0.75, -32.0),
    (1.0, 0.0),
    (1.25, 32.0),
    (1.5, 0.0),
    (1.75, -32.0),
    (2.0, 0.0),
):
    bell.key("bell_body", "rotation", t, (0.0, 0.0, rz), "catmullrom")

animations.save("animations/train.anim.json")