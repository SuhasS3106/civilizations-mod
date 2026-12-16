from blocksmith.core.authoring import AnimationSet

WHEEL_RADIUS = 5
LOCOMOTIVE_TRAVEL_PER_LOOP = 4 * 2 * 9
WHEELS = tuple(
    f"bogie_{bogie}_wheel_{axle}{side}" for bogie in (0, 1) for axle in ("a", "b") for side in ("l", "r")
)
TURN_PER_LOOP = 360.0 * LOCOMOTIVE_TRAVEL_PER_LOOP / (2 * WHEEL_RADIUS)

animations = AnimationSet("civilizations:coach")

idle = animations.add("idle", 2.0, looping=True)
idle.key("body", "position", 0.0, (0.0, 0.0, 0.0), "linear")
idle.key("body", "position", 2.0, (0.0, 0.0, 0.0), "linear")


def add_rolling(animation, length):
    steps = 32
    for i in range(steps + 1):
        fraction = i / steps
        time = round(fraction * length, 4)
        for wheel in WHEELS:
            animation.key(wheel, "rotation", time, (round(fraction * TURN_PER_LOOP, 4), 0.0, 0.0), "linear")


add_rolling(animations.add("walk", 4.8, looping=True), 4.8)
add_rolling(animations.add("run", 2.4, looping=True), 2.4)

animations.save("animations/coach.anim.json")
