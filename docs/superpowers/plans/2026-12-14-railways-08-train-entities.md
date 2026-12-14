# Railways 8: Train Entities and Riding Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Trains show as smooth entities where entities tick. Players can board a coach and ride it safely, also through unbuilt or unloaded track.

**Architecture:** Each `CarKind` gets its own length and half wheelbase. `TrainEntity` becomes a plain `Entity` that is never saved. `TrainBodies` mirrors each `TrainState` onto one entity for each car, found by `(trainId, carIndex)`. The pure helper `CarPose` places a car from two bogie points on the `RouteChain`. The pure helper `Lookahead` gives `maxDistance` for a train with a rider. `TrainRiders` keeps the seat of each rider.

**Tech Stack:** Java 25, Minecraft 26.2 entities and client rendering, Fabric lifecycle and networking events.

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md` ("Car sizes", "Safety stop", "Train entities", "Passengers").

**Before you start:** the current train model work must be committed (see the index).

## Global Constraints

- No comments in Java files. `sim/` has no Minecraft imports.
- `TrainEntity` extends `Entity`. `shouldBeSaved()` returns false. `isPickable()` returns true.
- The entity type uses `updateInterval(1)`. The entity uses an `InterpolationHandler` through `getInterpolation()`.
- A car shows only where `level.isPositionEntityTicking(pos)` is true, checked for each car.
- Car lengths and half wheelbases come from the spec table: `LOCOMOTIVE` 11.3 and 4.0, `COACH` 8.0 and 2.8, `WAGON` 6.0 and 2.1. `TrainState.CAR_LENGTH` is removed.
- Bogie points are at `s + w` and `s - w` on the whole route chain, with `w` of the car kind.
- `Lookahead` gets `isPositionEntityTicking` as its chunk test, not "chunk loaded".
- A rider cannot get off while the train moves. Disconnect and server stop still dismount the rider at once.
- The ADR of this plan is 0033. ADRs 0030 to 0032 are used.
- Animation from the phase: `IDLE` for `DOCKED`; `BELL` for `DEPARTING` and `ARRIVING`; `WALK` for `ACCELERATING` and `BRAKING`; `RUN` for `CRUISING`.
- `maxDistance` is measured from the front of the train. The lookahead is longer than the braking distance at full speed.
- `getDismountLocationForPassenger` puts the player on the centre line of the track.
- Dismount riders on `ServerPlayConnectionEvents.DISCONNECT` and on `ServerLifecycleEvents.SERVER_STOPPING`.
- A train pushes mobs, citizens and players out of the way. It does no damage.

## Review Focus

1. A chunk unload and reload must not make a second entity for the same car. Test: `TrainBodiesGameTest.reloadMakesNoDuplicate`.
2. A train whose cars span two chunks, with only the front chunk ticking, must show only the front cars. Test: `TrainBodiesGameTest.onlyTickingCarsShow`.
3. A rider must stop before an unstamped entry, at full speed. Test: `LookaheadTest.limitStopsBeforeUnbuiltTrack`.
4. A player who presses Shift in a tunnel must land on the track, not in the wall. Test: `TrainRidingGameTest.dismountInATunnelLandsOnTheTrack`.
5. A player who leaves a single-player world while riding must not be saved inside the coach. Test: `TrainRidingGameTest.stoppingDismountsRiders`.
6. Every car kind must stay inside a tunnel on the tightest curve. Test: `CarSizeTest.everyKindClearsATunnelAtMinRadius` (Task 0).
7. A train that does not fit on a throat edge must not be bought. Test: `TrainDispatchTest.trainLongerThanTheThroatIsRefused` (Task 0).
8. A seat at the end of a coach must stay on the floor on a 1:10 grade. Test: `TrainRidingGameTest.seatFollowsThePitch` (Task 5).

---

### Task 0: Car sizes

**Files:**
- Modify: `sim/rail/train/CarKind.java`, `sim/rail/train/TrainState.java`, `sim/rail/train/TrainDispatch.java`, and every user of `TrainState.CAR_LENGTH`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/CarSizeTest.java`, `TrainDispatchTest`

**Interfaces:**
- Produces:
  - `CarKind.length()` and `CarKind.halfWheelbase()`, with the values of the spec table.
  - `TrainState.length()`: the sum of the car lengths.
  - `TrainState.carCentre(int carIndex)`: `distance - (sum of the lengths of cars 0 to carIndex-1) - length(carIndex) / 2`.
  - `public static final double NODE_MARGIN = 8` in `TrainDispatch`. A buy is refused when `train.length() > throatLength - NODE_MARGIN` for any throat edge of the two stations of the line. The message gives the longest train that fits.

- [ ] **Step 1: Write the failing tests**

```java
@Test void everyKindClearsATunnelAtMinRadius() {
	/* for each kind: a = length / 2, w = halfWheelbase,
	   1.0625 + max(w * w, a * a - w * w) / (2 * MIN_RADIUS) <= 1.4 */
}
@Test void lengthIsTheSumOfTheCars() { }
@Test void carCentresFollowTheLengths() { /* L, C, W: centres at d - 5.65, d - 15.3, d - 22.3 */ }
@Test void trainLongerThanTheThroatIsRefused() { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*CarSizeTest' --tests '*TrainDispatchTest'`
- [ ] **Step 3: Add the sizes, replace every use of `CAR_LENGTH`, and add the dispatch check.** Reservation and arrival code that uses the train length must use `length()`.
- [ ] **Step 4: Run them and see them pass.** Then run all unit tests and the `rail_route_planner*`, `station_rail*` and `train_entity*` game tests.
- [ ] **Step 5: Commit** `git commit -am "feat(train): each car kind has its own length and wheelbase"`

### Task 1: The train entity as a plain entity

**Files:**
- Modify: `train/TrainEntity.java`, `citizen/CivEntities.java`
- Modify: `client/train/TrainRenderer.java` (from `MobRenderer` to `EntityRenderer`), `client/train/TrainRenderState.java` (from `LivingEntityRenderState` to `EntityRenderState`)
- Modify: `command/CivCommands.java` (remove `/civ train spawn` and `/civ train state`; trains come from `/civ rail train buy`)
- Test: `src/gametest/java/io/github/suhass3106/civilizations/train/TrainEntityGameTest.java` (rewrite)

**Interfaces:**
- Produces:
  - `TrainEntity extends Entity` with synched data `TRAIN_ID` (int), `CAR_INDEX` (int), `CAR_KIND` (int, `CarKind` ordinal) and `ANIMATION_STATE` (int, as now).
  - `void bind(int trainId, int carIndex, CarKind kind)`, `int trainId()`, `int carIndex()`, `CarKind kind()`.
  - `void showPhase(TrainPhase phase)`: sets the animation state from the mapping above. It replaces `forceAnimationState`, `clearAnimationOverride` and the movement-based state. Keep the `State` enum and the four `AnimationState` fields.
  - `shouldBeSaved()` false, `isPickable()` true, `isPushable()` false, `getInterpolation()` returns an `InterpolationHandler` made in the constructor.
  - `CivEntities.TRAIN` uses `.updateInterval(1)`. Remove the attribute registration of `TRAIN` from `CivEntities.register`.
  - `TrainRenderer` draws `TrainModel` for a `LOCOMOTIVE`. For a `COACH` or a `WAGON` it draws a plain box with the length of the kind, the width 2.125 and the height 3.1, until those models exist.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void trainIsNotSaved(GameTestHelper h) { /* shouldBeSaved() is false */ }
@GameTest public void trainIsPickable(GameTestHelper h) { }
@GameTest public void phaseSetsTheAnimation(GameTestHelper h) { /* each TrainPhase maps to its State */ }
@GameTest public void bindIsSynched(GameTestHelper h) { /* trainId, carIndex and kind read back */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew runGameTest -PgameTestFilter=TrainEntityGameTest`
- [ ] **Step 3: Rewrite the entity, the registration and the renderer.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(train): train entity is a plain entity that is never saved"`

### Task 2: Car poses

**Files:**
- Create: `sim/rail/train/CarPose.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/CarPoseTest.java`

**Interfaces:**
- Consumes: `RouteChain`, `Vec3d`, `TrainState.carCentre`, `CarKind.halfWheelbase()` (Task 0).
- Produces: `record CarPose(Vec3d position, float yaw, float pitch)`. `static CarPose CarPose.of(RouteChain chain, double s, double halfWheelbase)`. The caller passes `train.carCentre(i)` and the `halfWheelbase()` of car `i`.
  - `front = chain.sampleAt(s + halfWheelbase)`, `back = chain.sampleAt(s - halfWheelbase)`, `position = (front + back) / 2`.
  - `yaw` in Minecraft degrees: `atan2(-dx, dz)` in degrees. `pitch = -atan2(dy, horizontal length)` in degrees.

- [ ] **Step 1: Write the failing tests**

```java
@Test void straightEastFacesEast() { assertEquals(-90f, pose.yaw(), 1e-4f); }
@Test void slopeGivesPitch() { /* grade 0.1: pitch == -atan(0.1) in degrees */ }
@Test void carAcrossTwoEdgesSitsOnTheChord() { /* corner of two lines: position is the middle point of the two bogie points */ }
@Test void coachOnTheTightestCurveSitsOnTheChord() { /* R = 24, w = 2.8: position is 0.163 blocks inside the curve */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*CarPoseTest'`
- [ ] **Step 3: Write `CarPose`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(train): car pose from two bogie points"`

### Task 3: Train bodies

**Files:**
- Create: `rail/TrainBodies.java`
- Modify: `CivilizationsMod.java`
- Test: `src/gametest/java/io/github/suhass3106/civilizations/rail/TrainBodiesGameTest.java`

**Interfaces:**
- Consumes: `TrainState`, `CarPose`, `RouteChain`, `TrainEntity`.
- Produces:
  - `static void TrainBodies.register()`: `END_SERVER_TICK`, after `TimeDriver`.
  - `static void tick(MinecraftServer server)`: for each train and each car: compute the pose. If `isPositionEntityTicking(pos)`: find the entity by `(trainId, carIndex)` in a map of entity UUIDs. If none, spawn one and `bind` it. Then move it to the pose (`moveOrInterpolateTo`, or `setPos` and `setYRot` and `setXRot`), and call `showPhase`. If not ticking: discard the entity and remove it from the map. Discard every `TrainEntity` whose train no longer exists.
  - Pushing: for the locomotive only, find living entities in its bounding box grown by 0.5 in the travel direction, and push each one sideways by 0.3 away from the centre line. Never call `hurt`.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void dockedTrainShowsAllCars(GameTestHelper h) { }
@GameTest public void onlyTickingCarsShow(GameTestHelper h) { }
@GameTest public void reloadMakesNoDuplicate(GameTestHelper h) { /* save and reload the chunk through ForcedChunks: one entity per car */ }
@GameTest public void removedTrainLosesItsEntities(GameTestHelper h) { }
@GameTest public void trainPushesAZombieWithoutDamage(GameTestHelper h) { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew runGameTest -PgameTestFilter=TrainBodiesGameTest`
- [ ] **Step 3: Write `TrainBodies`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(train): mirror train state onto car entities"`

### Task 4: Safety stop

**Files:**
- Create: `sim/rail/train/Lookahead.java`
- Modify: `rail/TrainBodies.java` (set `maxDistance` for a train with a rider, and set it back to `POSITIVE_INFINITY` when it has none)
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/LookaheadTest.java`

**Interfaces:**
- Produces: `static double Lookahead.limit(RouteChain chain, List<RailEdge> parts, double front, double maxSpeed, double deceleration, Predicate<ChunkKey> loaded)`. `TrainBodies` passes a test that is true only when `isPositionEntityTicking` is true for the chunk. The lookahead length is `maxSpeed² / (2 × deceleration) + 32`. Walk the chunk index entries of each part ahead of `front`, up to that length. Return the route distance of the first entry where the chunk is not loaded or `stampedTo < sMax` (the start of that entry). If none, return `POSITIVE_INFINITY`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void allBuiltAndLoadedGivesNoLimit() { }
@Test void limitStopsBeforeUnbuiltTrack() { /* entry ahead with stampedTo < sMax: limit == its sMin in route distance */ }
@Test void unloadedChunkAheadGivesALimit() { }
@Test void lookaheadIsLongerThanTheBrakingDistance() { /* an entry just past the braking distance is found */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*LookaheadTest'`
- [ ] **Step 3: Write `Lookahead` and set the limit in `TrainBodies`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(train): stop a ridden train before unbuilt track"`

### Task 5: Riding, dismount and disconnect

**Files:**
- Modify: `train/TrainEntity.java` (`interact`, seat offsets, `positionRider`, `getDismountLocationForPassenger`)
- Create: `rail/TrainRiders.java`
- Modify: `CivilizationsMod.java`
- Create: `docs/adr/0033-train-entities-mirror-train-state.md`
- Test: `src/gametest/java/io/github/suhass3106/civilizations/rail/TrainRidingGameTest.java`

**Interfaces:**
- Produces:
  - `TrainEntity.interact`: a player right-clicks a `COACH` car whose train is `DOCKED`, and starts to ride it if a seat is free. `coachSeats` seats, with offsets every 1 block along the car.
  - `TrainRiders` keeps `record Seat(int trainId, int carIndex, int seat)` for each riding player, keyed by the player UUID. Boarding adds it. Every dismount removes it.
  - `TrainEntity.positionRider`: reads the seat from `TrainRiders`, and turns the seat offset by the yaw and the pitch of the car (a full 3D turn, not yaw only).
  - Shift while the train is not `DOCKED` does nothing. Find the hook that lets a vehicle keep its rider (for example the vehicle side of `stopRiding`, or a small mixin), and record the choice in the ADR.
  - `TrainEntity.getDismountLocationForPassenger`: the point on the route chain at the car centre, at the bed top + 1/16.
  - `static void TrainRiders.dismountOntoTrack(ServerPlayer player)`: if the player rides a `TrainEntity`, stop riding and teleport to the centre line 4 blocks behind the last car. This works at any phase.
  - `static void TrainRiders.register()`: `ServerPlayConnectionEvents.DISCONNECT` calls it for the player. `ServerLifecycleEvents.SERVER_STOPPING` calls it for every player.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void playerBoardsADockedCoach(GameTestHelper h) { }
@GameTest public void playerCannotBoardAMovingTrain(GameTestHelper h) { }
@GameTest public void shiftDoesNothingWhileMoving(GameTestHelper h) { }
@GameTest public void seatFollowsThePitch(GameTestHelper h) { /* coach on a 1:10 grade: the end seat is at floor height within 0.05 */ }
@GameTest public void dismountInATunnelLandsOnTheTrack(GameTestHelper h) { /* 3x4 clearance: the player is not inside a block */ }
@GameTest public void stoppingDismountsRiders(GameTestHelper h) { /* call the SERVER_STOPPING handler body: the player is not a passenger */ }
@GameTest public void disconnectFiresBeforeThePlayerIsSaved(GameTestHelper h) { }
```

`disconnectFiresBeforeThePlayerIsSaved` is the check that the spec leaves to the builder. Record the order of the `DISCONNECT` handler and `PlayerList.remove` with a test-only mixin in the game test source set, as the existing mixins there do. If `DISCONNECT` fires after the save, stop and report it. The fix is then a mixin at the head of `PlayerList.remove`, which is a design change.

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew runGameTest -PgameTestFilter=TrainRidingGameTest`
- [ ] **Step 3: Write the interaction, the dismount and `TrainRiders`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Ride it in the game.** Buy a train on a finished line. Board a coach, ride to the other station, and record a video or screenshots: smooth motion, the bell at departure and arrival, a stop before an unbuilt part, and a safe dismount in a tunnel. At full speed (0.8 blocks per tick), look at a fixed part of the car near the camera. If the car shakes against the camera, write it in `docs/issues.md`: the fix is a payload with the train distance and speed, so that the client computes the car pose from the track. Do not add that payload before this check. Then leave the world while riding, join again, and confirm that the player stands on the track.
- [ ] **Step 6: Write the ADR.** Context: the simulation owns the trains, and entities unload with their chunks. Decision: train entities are never saved; `TrainBodies` makes one for each car where entities tick, found by train id and car index; riders are dismounted at disconnect and at server stop. Consequences: no duplicates after a reload. A rider never stays in a saved coach.
- [ ] **Step 7: Commit** `git commit -am "feat(train): ride trains, safe dismount, and ADR 0033"`
