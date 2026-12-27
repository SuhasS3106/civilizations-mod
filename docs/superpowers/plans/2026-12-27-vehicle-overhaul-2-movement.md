# Vehicle overhaul 2: movement. Implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Vehicles have weight, aircraft without a pilot obey physics, helicopters fly like the jets, and large vehicles are solid.

**Architecture:** The pure classes in `sim/military/craft` calculate each motion. The client predicts with the same classes, and the server checks the result. New effects (crash, crush, collision) run on the server.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-27-vehicle-overhaul-design.md`, part 2.

## Global Constraints

- No comments in Java code. Decisions go to an ADR.
- Speeds in the data are blocks for each tick. 20 ticks are one second.
- Armoured car: 8 blocks each second (0.4). Battle tank: 4 seconds to full speed, 2 seconds to stop.
- Reverse of aircraft on the ground: 2 blocks each second (0.1).
- Helicopter: mouse as in the jets, Space up, Shift down, G exit, hovers without input.
- An aircraft on a mission of the computer does not change.
- A crash breaks blocks only by the rules of `Blasts`. Part 4 changes these rules.

## Review Focus

- A player leaves an aircraft while it stands on the ground: it stays there and does not explode.
- The chunk below a falling aircraft unloads: the aircraft stops and continues later. It does not fall out of the world.
- A tank stands on a slope of one block: its body does not shake between two angles.
- A player stands on a deck when the ship turns or sinks: the player is not pushed into the hull.
- The computer drives a heavy tank: `VehicleDriver` still stops before a wall with the slower brake.

---

### Task 1: Weight classes

**Files:** Create `sim/military/craft/Weight.java`. Modify `UnitType.Travel`, `CraftShape`, `CraftShapes`, `MovementProfile`, `Heading`, `TrackMovement`, `MotionCheck`, `civ_unit/*.json`. Test `WeightTest`, `TrackMovementTest`.

**Interfaces:** Produces `enum Weight { LIGHT, MEDIUM, HEAVY }` with `secondsToFullSpeed()` (2, 3, 4), `secondsToStop()` (1, 1.5, 2), `lean()` in degrees (3, 4, 5), and `CraftShape.weight()`. `MovementProfile` gets `braking()`.

Heavy: `battle_tank`, `tank`, `self_propelled_gun`, `armoured_train`. Medium: `infantry_carrier`, `mobile_anti_air`, `rocket_artillery`, `half_track`, `truck`. Light: `armoured_car` and all other land units.

- [ ] Test `battleTankNeedsFourSecondsToFullSpeed`: full power for 80 ticks gives 0.5, and 70 ticks give less than 0.5. `battleTankStopsInTwoSeconds`: 40 ticks.
- [ ] Test `heavyTankTurnsSlowlyAtTheStart`: the first tick of a turn gives less than a third of `turnDegrees`; after 20 ticks it gives all of it.
- [ ] Test `armouredCarHasEightBlocksEachSecond`: data speed is 0.4.
- [ ] Implement. The turn rate needs a memory: the client and the driver of the computer keep it in the movement object, not in `CraftMotion`.
- [ ] Run `*craft*` unit tests. Commit.

### Task 2: The body leans and follows the ground

**Files:** Create `sim/military/craft/Suspension.java`. Modify `CraftBody`, `CraftRenderer`, `GunCrew`. Test `SuspensionTest`.

**Interfaces:** Produces `Suspension.tick(Input)` and `View view(partialTick)` with pitch, roll and back shift. It is for the display only. The pitch of the ground comes from heights below the front, back, left and right of the body.

- [ ] Test `bodyFollowsTheSlope`: ground that rises 1 block over the length of 6 gives a pitch of 9.5 degrees up after 20 ticks.
- [ ] Test `bodyLeansBackAtTheStartAndForwardAtAStop`, with at most `Weight.lean()`.
- [ ] Test `bodyMovesBackAfterAShot`: at most 0.15 blocks, and 0 after 20 ticks.
- [ ] Test `bodyIsStillOnAStep`: at rest across a step, the change between two ticks is less than 0.01 degrees after 40 ticks.
- [ ] The barrels use the same slope on the server, so that shots still start at the end of the barrel. `BarrelFireGameTest` gets a case on a slope.
- [ ] Commit.

### Task 3: Aircraft without a pilot

**Files:** Create `sim/military/craft/EmptyFlight.java`, `military/craft/Crash.java`. Modify `CraftBody`, `CraftBodies`, `CraftGameTest`. Test `EmptyFlightTest`, `CrashGameTest`.

**Interfaces:** Produces `EmptyFlight.step(CraftMotion, CraftShape, MotionGround, int ticksEmpty) -> CraftMotion` and `Crash.power(double mass, double speed) -> float` (0 for less than 0.35 blocks each tick, at most 6).

- [ ] Test `planeGlidesAndItsNoseFalls`: a fighter at 60 blocks with 1.5 speed goes more than 60 blocks ahead, the pitch increases in each second, and it hits the ground with a pitch of more than 10 degrees.
- [ ] Test `helicopterFallsFasterWithTimeAndTurns`: the fall in second 2 is larger than in second 1.
- [ ] Test `aircraftOnTheGroundStays`, and `aircraftWaitsWhenItsLandIsNotReady`.
- [ ] Game test `emptyAircraftInTheAirCrashes` replaces `emptyAircraftInTheAirGoesAway`: it does not vanish in the first second, and it explodes at the ground. The record of the craft goes away and leaves a wreck.
- [ ] Game test `softLandingWithoutAPilotDoesNoDamage`.
- [ ] Implement. An aircraft with a mission or a crew of the computer keeps its code.
- [ ] Commit.

### Task 4: Reverse

**Files:** Modify `PilotMovement`, `PilotCheck`, `PilotSeat`, `AircraftFlight`. Test `PilotMovementTest`, `PilotCheckTest`.

- [ ] Test `planeGoesBackOnTheGround`: brake at zero throttle and zero speed gives -0.1 after 20 ticks. `planeDoesNotGoBackInTheAir`.
- [ ] Test `serverAcceptsTheReverseOnlyOnTheGround`.
- [ ] Commit.

### Task 5: Helicopter controls

**Files:** Create `sim/military/craft/RotorMovement.java`, `RotorStick.java`. Modify `PilotSeat`, `CraftInput`, `CraftPrediction`, `ChaseView`, `PilotHud`, `CraftBody.mayLeave`, `CraftLeave`. Test `RotorMovementTest`, `RotorStickTest`, `RotorCheckTest`.

**Interfaces:** Produces `RotorMovement.step(Flight now, Attitude next, double lift, PilotLimits, MotionGround) -> Flight`. Lift is -1, 0 or 1. Nose down 25 degrees gives full speed ahead. The most pitch is 35 degrees, the most roll is 40 degrees.

- [ ] Test `noseDownMovesAhead`, `noseUpMovesBack`, `rollMovesToTheSide`, `hoversWithoutInput`: speed below 0.02 and level after 3 seconds.
- [ ] Test `spaceGoesUpAndShiftGoesDown`: 0.45 blocks each tick at most.
- [ ] Shift does not remove the pilot. G does. The display shows the keys, the speed and the height.
- [ ] The computer keeps `HoverMovement`.
- [ ] Commit.

### Task 6: Collision

**Files:** Create `sim/military/craft/HullBoxes.java`, `military/craft/CraftCollision.java`. Modify `CraftBody`, `CraftPart`, `DeckAnchor`. Test `HullBoxesTest`, `CraftCollisionGameTest`.

**Interfaces:** Produces `HullBoxes.of(CraftShape) -> List<Box>` in local coordinates. Boxes have a width of at most half of the hull, so that they follow the rotation.

- [ ] Game test `playerStandsOnTheDeckOfACarrier` and `playerMovesWithTheShip`: after 40 ticks at 0.3 the player is at the same place of the deck, within 0.3 blocks.
- [ ] Game test `playerDoesNotGoThroughATank`.
- [ ] Game test `carsPushEachOtherApart`, with the lighter one moving more.
- [ ] The people in a vehicle and its own shots do not collide with it.
- [ ] Commit.

### Task 7: Crush

**Files:** Create `military/craft/Crush.java`, block tag `civilizations:crushed_by_tanks` (leaves, plants, glass, panes, fences, fence gates). Test `CrushGameTest`.

- [ ] Game test `battleTankBreaksAFence`, `armouredCarDoesNotBreakAFence`, `tankDoesNotBreakStone`.
- [ ] The rules of `Blasts` decide if the vehicle may break the block.
- [ ] Commit.

### Task 8: End of part 2

- [ ] `./gradlew build` and the full `runGameTest`.
- [ ] Fill the columns collision, weight and crash of the table in `docs/craft-test-report.md`.
- [ ] ADR 0107: weight, empty aircraft and solid vehicles.
- [ ] Add the test list to `docs/to-be-tested.md` and start the game for the user.
