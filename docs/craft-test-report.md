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

## Vehicle overhaul: check of all vehicles

Started on 2026-12-27. Each part of the [vehicle overhaul](superpowers/specs/2026-12-27-vehicle-overhaul-design.md) fills its columns. "Yes" means that automatic tests or the shared code cover it. The user has not looked at these results in the game yet. "-" means that the column does not apply. An empty cell is not done.

The camera "sight" is above the barrel. "Seat" is the usual view of the player. "Cockpit" is the view of the pilot.

| Vehicle | Barrel | Impact marker | Reload | Camera | Sound | Collision | Weight | Seats | Crash |
|---|---|---|---|---|---|---|---|---|---|
| tank, battle_tank | Yes | Yes | Yes | Sight | Yes | Yes | Heavy | Yes | - |
| infantry_carrier | Yes | Yes | Yes | Sight | Yes | Yes | Medium | Yes | - |
| self_propelled_gun | Yes | Yes | Yes | Sight | Yes | Yes | Heavy | Yes | - |
| rocket_artillery, half_track, mobile_anti_air | Yes | Yes | Yes | Sight | Yes | Yes | Medium | Yes | - |
| armoured_car | Yes | Yes | Yes | Sight | Yes | Yes | Light | Yes | - |
| truck | - | - | - | Seat | Engine | Yes | Medium | Yes | - |
| supply_wagon | - | - | - | Seat | - | Yes | Light | Yes | - |
| armoured_train | Yes | Yes | Yes | Sight | Yes | Yes | Heavy | Yes | - |
| ram | - | - | Yes | Seat | Hit | Yes | Light | Yes | - |
| catapult, cannon, field_gun, howitzer, mortar | Yes | Yes | Yes | Sight | Shot | Yes | Light | Yes | - |
| bunker_gun, coast_gun, anti_air_gun | Yes | Yes | Yes | Sight | Shot | Yes | Light | Yes | - |
| guided_missile, missile_crew | Yes | Yes | Yes | Sight | Shot | Yes | Light | Yes | - |
| fighter, jet_fighter | Yes | Yes | Yes | Cockpit | Yes | People | - | Yes | Yes |
| bomber, jet_bomber | Yes | Yes | Yes | Cockpit | Yes | People | - | Yes | Yes |
| transport_plane | - | - | - | Cockpit | Engine | People | - | Yes | Yes |
| helicopter | Yes | Yes | Yes | Cockpit | Yes | People | - | Yes | Yes |
| balloon | - | - | - | Seat | - | - | - | Yes | - |
| galley, sailing_warship | Yes | One barrel | Yes | Seat | Shot | Yes | - | Yes | - |
| gunboat, ironclad, cruiser, destroyer, missile_destroyer | Yes | Yes | Yes | Seat | Yes | Yes | - | Yes | - |
| submarine, modern_submarine | Yes | Yes | Yes | Seat | Yes | Yes | - | Yes | - |
| aircraft_carrier, jet_carrier | Yes | Yes | Yes | Seat | Yes | Yes | - | Yes | - |
| cog | - | - | - | Seat | - | Yes | - | Yes | - |
| landing_ship, transport_steamer | - | - | - | Seat | Engine | Yes | - | Yes | - |
| drone (new in part 6) | Yes (remote view) | Yes (hover, return) | Yes (drone_gun, blast 2) | Yes (hover, no passenger) | Engine, radio static | Yes | Yes (falls on loss) | Yes | Yes |

In the column "Sound", "Yes" means engine and shot. "Engine", "Shot" and "Hit" mean only that sound. No person has listened to the sounds in the game yet. In the column "Collision", "People" means that people collide with it, but other vehicles do not. The balloon has a rope, so it does not crash.

## Open

- Repeat with `-Pflights=5` on a computer with no other work before step 17 (jets). If 2.5 passes then, increase the jet speed in the data file.
- Two players in two different directions are not measured.
