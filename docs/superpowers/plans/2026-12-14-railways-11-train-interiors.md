# Railways 11: Walking Inside Trains and Driving from the Cab Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A rider can stand, walk through the coaches, sit on a bench, and drive the locomotive with a throttle, while the simulation keeps control of every stop.

**Architecture:** Each rider rides an invisible `TrainAnchor` entity. The pure class `CarInterior` moves a `RiderSpot` inside the train from the movement keys. The pure class `SpotPose` turns a spot into a world position from the `CarPose` of plan 8. `TrainBodies` moves each anchor to its spot every tick. The client predicts its own spot with the same `CarInterior` code. A throttle notch in `TrainState` limits the top speed in `TrainMotion`.

**Tech Stack:** Java 25, Minecraft 26.2 entities and client rendering, Fabric lifecycle events, Mixin (client).

**Spec:** `docs/superpowers/specs/2026-12-14-train-interiors-design.md`. Also read the base spec `docs/superpowers/specs/2026-12-14-railways-design.md` ("Car sizes", "Train entities").

**Before you start:** plan 8 must be done. This plan changes its `TrainRiders`, `TrainEntity.interact` and `TrainBodies`.

## Global Constraints

- No comments in Java files. `sim/` has no Minecraft imports.
- `TrainAnchor` extends `Entity`. `shouldBeSaved()` returns false. `isPickable()` returns false. It has no model.
- A rider changes car without a dismount: the anchor entity stays the same.
- Walk speed 0.215 blocks per tick. Sprint and jump do nothing.
- Coach walkable area: `|localZ| <= 0.6`, `|localX| <= length / 2 - 0.5`.
- Cab walkable area (locomotive, car-local, model length centred on the car centre): `-1.9 <= localX <= -0.8`, `|localZ| <= 0.55`. These values come from `cab_lower` in `TrainModel` (model z 20 to 42 px, inner width 28 px). Wagon: no walkable area.
- Floor: 1 block above the bed top. A seated rider is `SEAT_DROP = 0.5` below the floor height of a standing rider.
- Seats: `coachSeats` (8) per coach, 4 on each side at `localZ = ±0.6`, 1 block apart, centred on the car.
- Sit: nearest free seat within 1.5 blocks, in car-local coordinates.
- Notch 0 to 4. Target speed `notch / 4 * maxSpeed`. `driverNotch = -1` means automatic. It is not saved.
- A catch-up of more than one tick ignores `driverNotch`.
- Only a ruler of the kingdom that holds `train.villageId` can drive. The cab is boarded only from the platform, when the train is `DOCKED`.
- Shift: `SEATED` stands up. `WALKING` and `DRIVING` get off only when the train is `DOCKED` (plan 8 rule).
- Glass: `RenderTypes.entityTranslucent(texture)`. Lamps: `RenderTypes.eyes(texture)`. Both names are checked in the Minecraft 26.2 jar.
- The ADR of this plan is 0034.

## Review Focus

1. A rider who walks into the gangway at a coach that is the last car must stop at the car end, not fall out. Test: `CarInteriorTest.lastCoachEndStops`.
2. Two riders must never sit on the same seat. Test: `CarInteriorTest.takenSeatIsSkipped`.
3. A driver who holds notch 4 must still stop at the route end and at `maxDistance`. Test: `TrainMotionTest.driverCannotPassAStop`.
4. A driver who disconnects at notch 0 on open track must not leave the train stopped forever. Test: `TrainDrivingGameTest.disconnectMakesTheTrainAutomatic`.
5. A clock jump with a driver must give the same result as with no driver. Test: `TrainsTest.catchUpIgnoresTheNotch`.

---

### Task 1: Car interior

**Files:**
- Create: `sim/rail/train/RiderMode.java`, `sim/rail/train/RiderSpot.java`, `sim/rail/train/CarInterior.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/CarInteriorTest.java`

**Interfaces:**
- Produces:
  - `enum RiderMode { WALKING, SEATED, DRIVING }`
  - `record RiderSpot(int trainId, int carIndex, double localX, double localZ, RiderMode mode, int seat)`. `seat` is `-1` when not `SEATED`.
  - `static boolean CarInterior.walkable(CarKind kind)`: true for `COACH` and `LOCOMOTIVE`.
  - `static RiderSpot CarInterior.move(List<CarKind> cars, RiderSpot spot, double dx, double dz)`: moves a `WALKING` spot by `(dx, dz)` in car-local blocks. A coach spot past `+(length / 2 - 0.5)` goes to car `carIndex - 1` if that car is a coach, at `localX = -(length / 2 - 0.5)` of that car. Past the other end, the same with `carIndex + 1`. Otherwise it clamps. A cab spot only clamps. Other modes do not move.
  - `static List<double[]> CarInterior.seats(CarKind kind, int coachSeats)`: `{localX, localZ}` for each seat. Empty for other kinds.
  - `static OptionalInt CarInterior.nearestFreeSeat(RiderSpot spot, CarKind kind, int coachSeats, Set<Integer> taken)`: within 1.5 blocks.

- [ ] **Step 1: Write the failing tests**

```java
@Test void aisleClampsTheSide() { /* move(COACH, z 0 -> dz 2): localZ == 0.6 */ }
@Test void lastCoachEndStops() { /* [L, C]: car 1 at -3.4, dx -0.215: no car 2, so carIndex 1, localX -3.5 */ }
@Test void noGangwayIntoTheLocomotive() { /* [L, C]: car 1 at 3.4, dx 0.215: carIndex 1, localX 3.5 */ }
@Test void gangwayMovesToTheNextCoach() { /* [L, C, C]: car 2 at localX 3.4, dx 0.215 -> carIndex 1, localX -3.5 */ }
@Test void noGangwayIntoAWagon() { /* [L, C, W]: car 1 at -3.4, dx -0.215 -> carIndex 1, localX -3.5 */ }
@Test void cabClampsToTheCabBox() { /* LOCOMOTIVE spot dx 5 -> localX -0.8; dz 5 -> localZ 0.55 */ }
@Test void seatsAreEightAlongTheSides() { /* 8 seats, localX -1.5..1.5 step 1, localZ ±0.6 */ }
@Test void takenSeatIsSkipped() { /* nearest seat taken: the next nearest within 1.5 is returned */ }
@Test void noSeatFurtherThanOneAndAHalf() { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*CarInteriorTest'`
- [ ] **Step 3: Write `RiderMode`, `RiderSpot` and `CarInterior`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -m "feat(train): walkable car interiors and seats" -- src/main/java src/test/java`

### Task 2: Throttle in the simulation

**Files:**
- Modify: `sim/rail/train/TrainState.java`, `sim/rail/train/TrainMotion.java`, `sim/rail/train/Trains.java`
- Test: `TrainMotionTest`, `TrainsTest` (create a test class if one does not exist)

**Interfaces:**
- Produces:
  - `public int driverNotch = NONE` in `TrainState`. Not in the codec, not in `equals` or `hashCode`. `copy()` does not keep it.
  - `public static final int MAX_NOTCH = 4` in `TrainMotion`.
  - `TrainMotion.tick(TrainState train, double routeLength, RailSettings settings, boolean driven)`: top speed is `settings.maxSpeed() * train.driverNotch / MAX_NOTCH` when `driven` and `driverNotch >= 0`, otherwise `maxSpeed`. Above the top speed it brakes with `deceleration` (phase `BRAKING`). The stop logic for `routeLength` and `maxDistance` does not change. The old 3-argument `tick` calls it with `false`.
  - `Trains.advance`: `driven = toTick - fromTick == 1`. In `DOCKED`, when driven and `driverNotch == 0`, the train does not call `tryDepart`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void notchTwoCruisesAtHalfSpeed() { /* velocity settles at 0.4 */ }
@Test void notchZeroStopsTheTrainOnTheTrack() { /* velocity reaches 0, distance < routeLength, phase != ARRIVING */ }
@Test void driverCannotPassAStop() { /* notch 4, maxDistance 50: distance never > 50 */ }
@Test void dockedTrainWaitsForTheNotch() { /* driverNotch 0: phase stays DOCKED after dwellTicks; notch 1: departs */ }
@Test void catchUpIgnoresTheNotch() { /* advance(0, 200) with notch 0 == advance(0, 200) with no driver */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*TrainMotionTest' --tests '*TrainsTest'`
- [ ] **Step 3: Add the notch.**
- [ ] **Step 4: Run them and see them pass.** Then run all unit tests.
- [ ] **Step 5: Commit** `git commit -m "feat(train): throttle notch limits the top speed" -- src/main/java src/test/java`

### Task 3: Anchor and spot to world

**Files:**
- Create: `sim/rail/train/SpotPose.java`, `train/TrainAnchor.java`
- Modify: `citizen/CivEntities.java` (register `TRAIN_ANCHOR`), `rail/TrainRiders.java`, `rail/TrainBodies.java`, `train/TrainEntity.java` (`interact`)
- Create: `docs/adr/0034-riders-ride-an-anchor.md`
- Test: `src/test/java/.../sim/rail/train/SpotPoseTest.java`, `src/gametest/java/.../rail/TrainInteriorGameTest.java` (register it in `src/gametest/resources/fabric.mod.json`)

**Interfaces:**
- Consumes: `CarPose` (plan 8), `RiderSpot`, `CarInterior` (Task 1).
- Produces:
  - `static Vec3d SpotPose.world(CarPose car, RiderSpot spot)`: the car position plus `(localX, FLOOR, localZ)` turned by the car yaw and pitch; `FLOOR - SEAT_DROP` when `SEATED`. `FLOOR` is the height of the coach floor above the car position. Set it so that the floor is 1 block above the bed top: read the height of the route chain point above the bed top in the game test `boardingRidesAnAnchor`, and assert the walking rider feet are at bed top + 1 within 0.05.
  - `TrainAnchor extends Entity`, synched data `TRAIN_ID`, `CAR_INDEX`, `LOCAL_X`, `LOCAL_Z` (float), `MODE` (int, ordinal). `void show(RiderSpot spot)` sets them. `RiderSpot spot()` reads them.
  - `TrainAnchor.positionRider`: puts the rider at the anchor position. It adds `getYRot() - yRotO` of the anchor to the rider yaw, as `Boat` does. This runs on the client too, so the camera turns with the car.
  - `TrainRiders`: `record Seat` of plan 8 becomes `RiderSpot`. `Map<UUID, RiderSpot>` and `Map<UUID, UUID>` (player to anchor). `board(ServerPlayer, TrainState, int carIndex, RiderMode mode)` spawns an anchor and starts riding it. Every dismount discards the anchor.
  - `TrainBodies.tick`: for each spot, set the anchor yaw to the car yaw, move it to `SpotPose.world`, and call `show`. Never discard an anchor because of its chunk.
  - `TrainEntity.interact` on a docked coach: `board(..., WALKING)` at `localX 0, localZ 0`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void spotOnAStraightEastCar() { /* yaw -90, spot (2, 0): world x = car x + 2 */ }
@Test void spotFollowsThePitch() { /* grade 0.1, spot localX 3.5: world y differs from the centre by 3.5 * sin(atan(0.1)) within 1e-6 */ }
@Test void seatedSpotIsLower() { }
```

```java
@GameTest public void boardingRidesAnAnchor(GameTestHelper h) { /* vehicle is a TrainAnchor, spot WALKING at 0, 0 */ }
@GameTest public void walkerStaysInsideOnTheTightestCurve(GameTestHelper h) { /* R = 24, full speed, spot localZ 0.6: distance from the car centre line <= 0.6 + 0.17 every tick */ }
@GameTest public void gangwayKeepsTheSameAnchor(GameTestHelper h) { /* set the spot across the gangway: anchor UUID unchanged, still a passenger */ }
@GameTest public void dismountDiscardsTheAnchor(GameTestHelper h) { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*SpotPoseTest'` and `./gradlew runGameTest -PgameTestFilter=civilizations-gametest:train_interior*`
- [ ] **Step 3: Write `SpotPose`, `TrainAnchor`, and move `TrainRiders` and `TrainBodies` to anchors.** Plan 8 riding tests must still pass.
- [ ] **Step 4: Run them and see them pass.** Also run `train_riding*` and `train_bodies*` game tests.
- [ ] **Step 5: Write the ADR.** Context: Minecraft cannot let a player stand on a moving entity. Decision: each rider rides its own invisible anchor; the movement keys change a car-local spot; the anchor follows the spot. Consequences: no collision code, no remount at a gangway; the client must predict the spot (Task 6).
- [ ] **Step 6: Commit** `git commit -m "feat(train): riders ride an anchor at a spot in the car" -- src docs/adr`

### Task 4: Walking and seats

**Files:**
- Modify: `rail/TrainRiders.java`, `train/TrainEntity.java` (`interact`), `train/TrainAnchor.java`
- Test: `TrainInteriorGameTest`

**Interfaces:**
- Consumes: `CarInterior.move`, `nearestFreeSeat`, `ServerPlayer.getLastClientInput()`.
- Produces:
  - `TrainRiders.tick(MinecraftServer)`, called by `TrainBodies.tick` before the anchors move: for a `WALKING` rider, `forward`/`backward`/`left`/`right` of `getLastClientInput()` give a unit vector in the rider look direction, turned into car-local axes by `playerYaw - carYaw`, times 0.215. Then `CarInterior.move`.
  - `TrainEntity.interact` by a `WALKING` rider of the same train: sit on `nearestFreeSeat`. `taken` comes from the other `SEATED` spots of that car.
  - Shift: `SEATED` becomes `WALKING` at `localZ 0` next to the seat. `WALKING` follows the plan 8 rule.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void forwardKeyWalksAlongTheCar(GameTestHelper h) { /* setLastClientInput(forward), facing the car front: localX grows 0.215 per tick */ }
@GameTest public void rightClickSitsOnTheNearestSeat(GameTestHelper h) { }
@GameTest public void shiftStandsUpWhileMoving(GameTestHelper h) { /* SEATED to WALKING, still a passenger */ }
@GameTest public void walkerCannotEnterTheLocomotive(GameTestHelper h) { }
```

- [ ] **Step 2: Run them and see them fail.**
- [ ] **Step 3: Write the walk input, the sit and the stand.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -m "feat(train): walk through coaches and sit on benches" -- src`

### Task 5: Driving

**Files:**
- Modify: `train/TrainEntity.java` (`interact` on the locomotive), `rail/TrainRiders.java`, `sim/rail/train/RailRules.java`
- Test: `src/gametest/java/.../rail/TrainDrivingGameTest.java` (register it), `RailRulesTest`

**Interfaces:**
- Consumes: `TrainState.driverNotch`, `MAX_NOTCH` (Task 2), `TrainRiders.board` (Task 3).
- Produces:
  - `static boolean RailRules.canDrive(CivWorldState state, TrainState train, UUID player)`: true when the kingdom whose `villageIds` holds `train.villageId` has the player in `rulers`.
  - `TrainEntity.interact` on a docked `LOCOMOTIVE`: if `driverNotch == NONE` and `canDrive`, board in `DRIVING` at the cab centre and set `driverNotch = 0`. Else board in `WALKING` in the cab.
  - `TrainRiders.tick` for a `DRIVING` rider: a rising edge of `forward` adds 1 to the notch, of `backward` subtracts 1, clamped to 0 to `MAX_NOTCH`. Each tick it sends the action bar: `Notch n/4 · v blocks/s · d blocks to stop`.
  - Every dismount of the driver sets `driverNotch = NONE`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void rulerCanDrive() { }
@Test void otherPlayerCannotDrive() { }
```

```java
@GameTest public void rulerBoardsTheCabAsDriver(GameTestHelper h) { }
@GameTest public void secondPlayerInTheCabDoesNotDrive(GameTestHelper h) { }
@GameTest public void drivenTrainWaitsUntilTheNotchIsAboveZero(GameTestHelper h) { }
@GameTest public void forwardPressRaisesTheNotchOnce(GameTestHelper h) { /* forward held for 10 ticks: notch 1 */ }
@GameTest public void disconnectMakesTheTrainAutomatic(GameTestHelper h) { /* notch 0 on open track, disconnect handler: driverNotch NONE, train moves again */ }
```

- [ ] **Step 2: Run them and see them fail.**
- [ ] **Step 3: Write the cab boarding, the notch and the action bar.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -m "feat(train): drive the locomotive from the cab" -- src`

### Task 6: Client prediction and standing riders

**Files:**
- Create: `src/client/java/.../client/train/AnchorPrediction.java`
- Create: `src/client/java/.../client/mixin/AvatarRendererMixin.java`, `src/client/resources/civilizations.client.mixins.json` (add it to `fabric.mod.json` `mixins` with `"environment": "client"`)
- Modify: `train/TrainAnchor.java` (`tick` calls a client hook), `CivilizationsClient.java`

**Interfaces:**
- Consumes: `CarInterior.move` (Task 1), `SpotPose.world` (Task 3), the client `TrainEntity` of the car (found by `trainId` and `carIndex` among loaded entities).
- Produces:
  - `public static Consumer<TrainAnchor> TrainAnchor.clientTick`: a no-op on the server. `TrainAnchor.tick()` calls it after `super.tick()` on the client.
  - `AnchorPrediction.tick(TrainAnchor anchor)`: only for the anchor of the local player. It keeps a predicted spot, moves it with the local `input.keyPresses` and `CarInterior.move`, and sets the anchor position from the client car pose and `SpotPose.world`. It resets to the synched spot when the car or the mode differs, or when the position differs by more than 0.5.
  - `AvatarRendererMixin`: at the tail of `extractRenderState`, set `isPassenger = false` when the vehicle is a `TrainAnchor` whose mode is not `SEATED`.
- Note: the spec named a `RiderSpotPayload`. The synched data of the anchor carries the same values, so there is no payload. The spec named `shouldRiderSit()`; Minecraft 26.2 has no such method, so the mixin sets the pose.

- [ ] **Step 1: Build.** Run: `./gradlew build -x runGameTest`. Expected: PASS.
- [ ] **Step 2: Check it in the game.** Run the client. Board a coach at a station, then ride at full speed. Walk forward and back: the movement must show at once, with no jump back. Look at a window frame near the camera: write any shake in `docs/issues.md`. In third person, a walking rider stands and a seated rider sits. On a curve, the camera turns with the car.
- [ ] **Step 3: Commit** `git commit -m "feat(train): predict the rider spot on the client" -- src`

### Task 7: Coach model

**Files:**
- Create: `src/client/java/.../generated/CoachModel.java`, `assets/civilizations/textures/entity/coach.png`
- Modify: `client/train/TrainRenderer.java`, `train/TrainEntity.java` (`getBoundingBoxForCulling`)
- Modify: `docs/to-be-tested.md`, `docs/superpowers/plans/2026-12-14-railways-00-index.md`

**Interfaces:**
- Produces:
  - `CoachModel` from the same model pipeline as `TrainModel`: length 8.0, width 2.125, the floor and the inner roof from the base spec ("Coach inside"). Parts: `shell` (outer and inner wall faces, floor, roof), `benches` (8, at the `CarInterior.seats` positions), `glass`, `lamps`.
  - `TrainRenderer` draws a `COACH` with `CoachModel`: `shell` and `benches` with the solid entity render type, `glass` with `RenderTypes.entityTranslucent`, `lamps` with `RenderTypes.eyes`. The plain box of plan 8 stays only for the `WAGON`.
  - `TrainEntity.getBoundingBoxForCulling()`: a box of the car length, 2.125 wide and 3.1 high, turned by the car yaw, around the position.

- [ ] **Step 1: Make the model and the texture.**
- [ ] **Step 2: Build.** Run: `./gradlew build -x runGameTest`. Expected: PASS.
- [ ] **Step 3: Check it in the game.** Inside a coach: the world shows through the windows, the lamps are lit in a tunnel at night, and the coach does not disappear when the camera is at one end of it.
- [ ] **Step 4: Write the manual checks.** Add a "Train interiors" section to `docs/to-be-tested.md` with the checks of Task 6 Step 2 and Task 7 Step 3. Mark plan 11 as done in the index.
- [ ] **Step 5: Commit** `git commit -m "feat(train): coach model with windows and lamps" -- src docs`
