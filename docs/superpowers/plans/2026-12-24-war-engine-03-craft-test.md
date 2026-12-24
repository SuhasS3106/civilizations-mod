# Step 3: Craft Test Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player flies, drives and steers three box craft, and a report gives the highest speed at which the land loads in time.

**Architecture:** Movement is plain Java with one class for each movement kind. The client of the driver calculates the movement, and the server checks it with the same code. `CraftBody` is an entity that is not alive. A long ship is a line of parts.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2 vehicle packets, worldgen check harness.

**Spec:** M 3, 5.1 to 5.3, 5.5, and step 2 of M 10; D 11 (step 3).

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- No weapons, crew, fuel or health in this step.
- Speeds in blocks each tick: tank 0.25 to 0.4, ship 0.25 to 0.6, propeller aircraft 1.2 to 1.8, jet 2.2 to 2.8. The land test covers 1.0 to 3.0.
- Highest flight: height 400. If the next 4 chunks are not ready, the maximum speed decreases to the minimum flight speed. If land is still missing, the aircraft turns in a circle and shows "waiting for the world".
- The server check has its own limits. It does not use the limits of `handleMoveVehicle`.

## Review Focus

- The player disconnects in the air: the player is safe on the ground after the next login.
- A client sends a position 50 blocks away: the server puts the craft back.
- A ship of 64 blocks turns at a dock: no jump, and a player on the deck does not fall.
- The aircraft flies straight at a mountain: it stops at it and does not go through.
- Two players use the driver seat in the same tick: one gets it.

---

### Task 1: Movement in plain Java

**Files:** Create in `M/sim/military/craft/`: `CraftMotion.java`, `CraftControl.java`, `MovementProfile.java`, `Movement.java`, `TrackMovement.java`, `WingMovement.java`, `HullMovement.java`, `MotionCheck.java`; tests with the same names in `T/sim/military/craft/`.

**Produces:**
- `record CraftMotion(Vec3d position, double yaw, double pitch, double roll, double speed)`
- `record CraftControl(double power, double turn, double noseYaw, double nosePitch, boolean brake)`
- `record MovementProfile(String kind, double minSpeed, double maxSpeed, double acceleration, double turnDegrees, double maxSlope, int waterDepth)`
- `interface Movement { CraftMotion step(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground); }`
- `interface MotionGround { double height(double x, double z); double waterDepth(double x, double z); boolean ready(int chunkX, int chunkZ); }`
- `MotionCheck.accepts(CraftMotion before, CraftMotion after, MovementProfile, int ticks) -> boolean`

- [ ] Tests: `tankStopsAtASteepSlope`; `tankTurnsOnTheSpot`; `aircraftTakesOffIn51Blocks` (0.9 blocks each tick, acceleration 0.008, difference 2 blocks); `aircraftNeverStopsInTheAir`; `aircraftCannotSpin` (pitch stays between -60 and 60); `aircraftStaysBelow400`; `missingChunksSlowTheAircraft`; `aircraftCirclesWhenLandIsMissing`; `aircraftStopsAtAMountain` (also at 3.0 blocks each tick); `shipStopsInShallowWater`; `checkRefusesTwoTimesTheSpeed`; `checkRefusesAFastTurn`; `checkAcceptsEachStepOfTheSameCode`. Commit.

### Task 2: The body, seats and controls

**Files:** Create `M/military/craft/CraftBody.java`, `CraftPart.java`, `CraftDriving.java`, `M/network/CraftPayloads.java`, `C/craft/CraftInput.java`, `C/craft/CraftPrediction.java`, `C/craft/BoxCraftRenderer.java`, `G/military/CraftGameTest.java`, `docs/adr/0067-craft-bodies.md`. Modify `CivEntities.java`, `BattleCommands.java` (or `CivCommands.java`).

**Produces:** `CraftBody extends Entity` with `List<CraftPart> parts()`, `Optional<ServerPlayer> driver()`, `boolean shouldBeSaved()` = false; `/civ debug craft <tank|aircraft|ship> [length]`; serverbound `CraftMove(CraftMotion)`; clientbound `CraftCorrect(CraftMotion)`.

- [ ] Game tests: `rightClickGivesTheDriverSeat`, `secondPlayerGetsNoDriverSeat`, `sneakLeavesTheTank`, `movingAircraftNeedsOneSecondOfSneak`, `serverPutsACheatingCraftBack`, `disconnectPutsThePlayerOnSafeGround`, `shipPartsFollowTheTurn` (all 9 parts of a 64-block ship stay within 0.1 blocks of the line), `deckCarriesAPlayer` (through an anchor, as ADR 0034).
- [ ] Controls as M 3.2. Update interval 1, with interpolation as `TrainEntity`. Landing help only when the aircraft is in the landing box with a safe speed and angle. Commit.

### Task 3: The land test

**Files:** Create `G/worldgen/FlightCheck.java`, `docs/craft-test-report.md`. Modify `WorldgenCheck.java`, `docs/testing.md`.

- [ ] Check `flightSpeed`: a fake player flies 5 straight flights of 5,000 blocks over new land for each speed 1.0, 1.5, 2.0, 2.5 and 3.0, at a view distance of 12, without the speed rule of the aircraft. Count ticks in which one of the next 4 chunks is not ready. Report the highest speed with 0 such ticks.
- [ ] Run seeds 1, 2 and 3, alone. Write the report. If the jet speeds fail, the highest speed that passes becomes the jet speed in M 5.2. Commit.

### Task 4: Manual checks

- [ ] Add to `docs/to-be-tested.md`: take off, fly and land in less than 5 attempts; turn a 64-block ship at a dock; drive a tank through a town; a second player looks at each craft with a delay of 100 ms. Commit.

**Proof:** the report gives a speed, the game tests pass, and the author confirms that the movement is smooth for two players.
