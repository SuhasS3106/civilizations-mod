# Vehicle overhaul 6b: guided missile. Implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The operator of a missile launcher sees from the nose of the missile and steers it, with a limited turn and limited fuel.

**Architecture:** `SteeredFlight` is a pure class next to `MissileFlight`. `MissileProjectile` has one of the two. The client sends only the wanted direction and speed. The server calculates the path, thus a changed client cannot make a better missile. The view uses `RemoteView` of plan 6a.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-27-vehicle-overhaul-design.md`, part 6, "Guided missile".

**Order:** Plan 6a must be complete.

## Global Constraints

- No comments in Java code. The decisions go into ADR 0111 (remote view).
- Speed: between 50 and 120 blocks each second (2.5 to 6 blocks in a tick). It cannot stop.
- Fuel: 12 seconds (240 ticks) at the middle speed. A higher speed uses more. Without fuel it falls in an arc.
- Explosion: power 6. Its limit for blocks is 80.
- It turns slowly, and it turns less at a higher speed. The path follows the nose with a delay.
- A missile that the player does not steer (right button at the launch) follows its target, as now.
- Missiles of jets and helicopters have no remote view.
- One missile for each player at a time.

## Decisions of this plan

- **Turn of the nose:** 3 degrees in a tick at 2.5 blocks in a tick, and 1.25 degrees at 6. Between them the product of turn and speed is constant (7.5).
- **Delay of the path:** in each tick the path takes 20 percent of the difference to the nose.
- **Fuel in a tick** = (speed / 4.25)². The middle speed 4.25 uses 1, thus 240 is a full tank. At the highest speed it is enough for 6 seconds and 720 blocks, at the lowest for 34 seconds and 1700 blocks.
- **Largest distance:** 1000 blocks from the launcher. Then the signal ends as for the drone. Without this, the land that the server loads has no limit.
- **Block limit 80** is a value of the weapon, and `Blasts.MOST_BLOCKS` becomes the limit for all other weapons.
- **Launchers:** `guided_missile`, `missile_crew`, and the missile seat of `missile_destroyer`, `jet_carrier` and `modern_submarine`.

## Review Focus

- The missile is faster than the server loads land: it keeps its motion and does not explode in missing land.
- The launcher is destroyed during the flight: the player keeps the view until the missile ends.
- The missile flies at 6 blocks in a tick through a thin wall: it hits the wall.
- A player looks away and does nothing: the missile flies straight on, loses fuel and falls.
- An enemy jet uses decoys: they act only on missiles that follow a target.

## Tasks

`J` is `src/main/java/io/github/suhass3106/civilizations`, `C` is `src/client/java/io/github/suhass3106/civilizations/client`. Tests have the same package below `src/test/java` or `src/gametest/java`. Run a unit test with `./gradlew test --tests '*ClassName'`. Run the game tests with `./gradlew runGameTest`.

### Task 1: Flight that a player steers

**Files:** Create `J/sim/military/battle/SteeredFlight.java`. Test: `SteeredFlightTest`.

**Interfaces:**
- Produces: `SteeredFlight(Vec3d place, Vec3d nose, Vec3d speed, double pace, double fuel)`, `launch(Vec3d from, Vec3d way): SteeredFlight`, `next(Vec3d wantedWay, int lever): SteeredFlight` (lever -1, 0 or 1), `hasFuel(): boolean`, `fuelShare(): double`
- Constants: `SLOWEST = 2.5`, `FASTEST = 6`, `MIDDLE = 4.25`, `FULL = 240`, `PACE_STEP = 0.1`

- [ ] Write the tests: `itTurnsAtMostThreeDegreesInATick`, `itTurnsLessWhenItIsFast` (1.25 degrees at 6), `thePathFollowsTheNose` (after 1 tick the angle of the path is smaller than the angle of the nose), `itCannotStop` (lever -1 for 200 ticks: pace 2.5), `itCannotBeFasterThanTheLimit`, `twelveSecondsAtTheMiddleSpeed` (240 ticks), `highSpeedUsesMoreFuel` (at 6: 120 or 121 ticks), `withoutFuelItFalls` (the vertical speed decreases by 0.05 in each tick, and the nose follows the path).
- [ ] Run them. Expected: they do not compile. Implement. Run them. Expected: PASS.
- [ ] Commit: `feat(battle): a missile flight that a player steers`.

### Task 2: Launch, view and end

**Files:** Create `J/military/craft/MissileControl.java`, `civ_weapon/steered_missile.json`. Modify `MissileProjectile`, `CraftGuns.launch`, `Blasts` (limit of the weapon), `RemotePayloads`, `craft_guns.json`. Test: `SteeredMissileGameTest`.

**Interfaces:**
- Consumes: `RemoteView.start`, `RemoteView.end`, `SteeredFlight`.
- Produces: packet to the server `MissileSteer(float yaw, float pitch, byte lever)` (at most 40 each second), to the client `MissileState(float fuel, float speed)` (each 5 ticks)

- [ ] Write the game tests: `theLeftButtonStartsTheView`, `theRightButtonFollowsATarget`, `itHitsWhereThePlayerSteers`, `itDoesNotTunnelThroughAWall`, `theExplosionBreaksMoreThanFortyBlocks` (and at most 80), `itFallsWithoutFuel`, `damageToTheBodyEndsTheViewAndTheMissileFliesOn`, `aSecondMissileIsRefusedDuringTheView`, `aMissileOfAJetHasNoView`, `itEndsAtOneThousandBlocks`.
- [ ] Run them. Expected: FAIL. Implement. The missile loads the land ahead of it with a ticket of the radius 3. If the land ahead is not ready, the missile waits for at most 40 ticks and uses no fuel.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): the operator steers the missile from its nose`.

### Task 3: Display

**Files:** Create `C/craft/MissileSeat.java`, `C/craft/MissileHud.java`. Modify `en_us.json`, `CraftVoices` (the own missile has its sound in the view). Test: `MissileSeatTest`.

- [ ] Write the tests: `theMouseTurnsTheWantedDirection`, `theWantedDirectionStaysInFrontOfTheNose` (at most 30 degrees away), `wAndSMoveTheLever`.
- [ ] Implement. A circle shows the wanted direction, a cross shows the path. Fuel bar, speed in blocks each second, height, and the distance to the ground ahead. The camera is at the nose and turns with it, without the model of the missile in front of it.
- [ ] At the impact, the screen shows the noise of plan 6a for 1 second and the view goes back to the launcher.
- [ ] Look at a picture of the display in the sizes 1920×1080 and 854×480.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): display of the guided missile`.

### Task 4: End of part 6b

- [ ] Measure the time of a tick with 4 steered missiles in the air at 6 blocks in a tick. Write the result into `docs/battle-load-report.md`. Limit: p95 at most 10 ms more than without them.
- [ ] Extend ADR 0111. Add the test list to `docs/to-be-tested.md`.
- [ ] `./gradlew build` and the full `./gradlew runGameTest`. Expected: no failure. Commit. Start the game for the user.
