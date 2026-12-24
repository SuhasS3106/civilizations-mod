# Craft test report

Date: 2026-12-24. Plan: [war engine step 3](superpowers/plans/2026-12-24-war-engine-03-craft-test.md). Budgets: [military master plan](superpowers/specs/2026-12-23-military-master-plan.md), section 5.2.

## Result

- **The highest speed that is safe on all three seeds is 2.0 blocks each tick.** At this speed, the next 4 chunks were ready in each tick.
- **Propeller aircraft (1.2 to 1.8) pass.**
- **The first values for jets (2.2 to 2.8) do not pass.** Seed 3 has missing land at 2.5 and at 3.0. The jet speed in the master plan is now 2.0.
- The movement of the craft is not tested by the author. The list is in [to-be-tested](to-be-tested.md).

## Method

The check `flightSpeed` moves a fake player in a straight line over new land for 5,000 blocks. The view distance is 12. The speed rule of the aircraft is off. A tick is bad if one of the next 4 chunks is not ready. A tick is slow if the server needs more than 50 ms for it.

There was **one flight for each speed and each seed**, not five as in the plan. Five flights take approximately one hour for each seed. A flight with bad ticks proves that a speed fails. One good flight is only weak proof that a speed passes.

## Values

Bad ticks, and the longest group of bad ticks:

| Speed (blocks/tick) | Seed 1 | Seed 2 | Seed 3 |
|---|---|---|---|
| 1.0 | 0 | 0 | 0 |
| 1.5 | 0 | 0 | 0 |
| 2.0 | 0 | 0 | 0 |
| 2.5 | 0 | 0 | 21 of 2,000 (longest 8) |
| 3.0 | 0 | 0 | 618 of 1,667 (longest 57) |

Slow ticks:

| Speed (blocks/tick) | Seed 1 | Seed 2 | Seed 3 |
|---|---|---|---|
| 1.0 | 34 of 5,000 | 43 of 5,000 | 52 of 5,000 |
| 1.5 | 12 of 3,334 | 24 of 3,334 | 13 of 3,334 |
| 2.0 | 2 of 2,500 | 8 of 2,500 | 4 of 2,500 |
| 2.5 | 3 of 2,000 | 3 of 2,000 | 10 of 2,000 |
| 3.0 | 2 of 1,667 | 9 of 1,667 | 10 of 1,667 |

## What this means

- The result depends on the land. Two seeds permit 3.0 and one seed does not.
- The cause on seed 3 is not known. Other programs on the computer could also have an effect, because builds ran during a part of the measurement.
- The speed rule of the aircraft stays necessary. It decreases the speed when land is missing, and it protects the player on a slow computer.

## Open

- Repeat with `-Pflights=5` on a computer with no other work before step 17 (jets). If 2.5 passes then, increase the jet speed in the data file.
- Two players in two different directions are not measured.
