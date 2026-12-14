# Railways 7: Train Simulation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Trains run in the simulation between two stations, reserve track safely, and carry goods and citizens. They keep working while every chunk on the way is unloaded.

**Architecture:** All train rules are pure Java in `sim/rail/train`. `Trains.advance` runs once for each tick from `lastTick + 1` to `toTick`, inside `Simulation.advance`. So a forward clock jump gives the same result as normal play. A trip is a `RouteChain` of three directed edges: the origin throat, the main edge, and the destination throat. A train reserves all three in one step before it departs.

**Tech Stack:** Java 25, JUnit 6.

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md` ("Track use", "Trains", "Safety stop", "Goods", "Passengers", "Stations and junction points").

## Global Constraints

- No comments in Java files. `sim/` has no Minecraft imports.
- Train ids are `int`, from `RailNetwork.newId()`.
- Phases: `DOCKED`, `DEPARTING`, `ACCELERATING`, `CRUISING`, `BRAKING`, `ARRIVING`.
- Each edge is a block section: one train at a time. A station holds as many trains as it has platform tracks.
- Before a train departs, it reserves the main edge, the throat edge and a free destination platform in one step, or nothing.
- A line has at most `platforms(A) + platforms(B) - 1` trains.
- The front of a train never passes `maxDistance`. A train with no rider has no limit (`Double.POSITIVE_INFINITY`).
- Arrivals and departures are handled in tick order, sorted by train id.
- No crew, no fares, no fees inside one kingdom.
- Food goes from a village above its reserve to a village below its reserve. The reserve is `growthFoodBufferDays × daily consumption`, as in `GrowthNeeds`.
- Goods that do not fit stay on the train and go back. A train whose destination is gone goes back and loses nothing.
- A citizen who arrives gets a new id from `village.nextId`. Home and job are cleared.
- If the destination is gone, citizens go back to their origin village. If that is also gone or not ruled, they go to the nearest ruled village of the same kingdom.
- The mod blocks an upgrade or a demolition of a station while a train is docked there or on one of its throat edges.

## Review Focus

1. Two stations with one platform each and two trains on the line must be refused at purchase, not deadlock later. Test: `TrainDispatchTest.lineLimitRefusesTheSecondTrain`.
2. Advancing 24000 ticks in one call must give the same state as 240 calls of 100 ticks. Test: `TrainsTest.timeJumpEqualsNormalPlay`.
3. A train must never stop past the platform stop point, also at full speed. Test: `TrainMotionTest.stopsExactlyAtTheEnd`.
4. A destination stockpile that is full must keep the goods on the train. Test: `TrainCargoTest.overflowStaysOnTheTrain`.
5. Citizens on a train whose destination and origin are both gone must reach another ruled village of the kingdom. Test: `TrainPassengersTest.citizensFallBackToTheNearestRuledVillage`.

---

### Task 1: Train state and save

**Files:**
- Create: `sim/rail/train/CarKind.java`, `sim/rail/train/TrainPhase.java`, `sim/rail/train/TrainState.java`, `sim/rail/train/Passenger.java`
- Modify: `sim/rail/RailNetwork.java` (`final List<TrainState> trains`, `final Map<Integer, Integer> edgeHolder`), `persist/RailCodecs.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/TrainStateTest.java`, `persist/RailCodecsTest.java`

**Interfaces:**
- Produces:
  - `enum CarKind { LOCOMOTIVE, WAGON, COACH }`.
  - `enum TrainPhase { DOCKED, DEPARTING, ACCELERATING, CRUISING, BRAKING, ARRIVING }`.
  - `record Passenger(int originVillageId, Citizen citizen)`.
  - `final class TrainState` with public fields: `final int id`, `final int villageId`, `final int mainEdgeId`, `int atNode` (the node of the station where it is, or where it goes), `List<DirectedEdge> route`, `double distance`, `double velocity`, `TrainPhase phase`, `int phaseTicks`, `final List<CarKind> cars`, `final Map<String, Long> cargo` (`TreeMap`), `long food`, `final List<Passenger> passengers`, `final Map<String, Long> orders` (`TreeMap`), `double maxDistance`, `int platformEdgeId`. Methods `copy()`, `equals`, `hashCode`, `double length()` (`cars.size() × CAR_LENGTH`, `CAR_LENGTH = 6.0`).
  - `RailNetwork.edgeHolder`: edge id → train id.
  - Codecs: `RailCodecs.TRAIN`. The passenger citizen uses the existing citizen codec from `StateCodecs` (make it package-visible). `maxDistance` saves only when finite.

- [ ] **Step 1: Write the failing tests:** copy is equal and independent; a train round-trips in JSON and NBT; a network with trains and holders round-trips; an old save without `trains` loads an empty list.
- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*TrainStateTest' --tests '*RailCodecsTest'`
- [ ] **Step 3: Write the types and the codecs.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): train state and its save"`

### Task 2: Motion

**Files:**
- Create: `sim/rail/train/TrainMotion.java`
- Modify: `sim/rail/RailSettings.java` (add `double maxSpeed` 0.8, `double acceleration` 0.004, `double deceleration` 0.008, `int dwellTicks` 100, `int bellTicks` 40, `int itemsPerDwellTick` 16)
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/TrainMotionTest.java`

**Interfaces:**
- Produces: `static void TrainMotion.tick(TrainState train, double routeLength, RailSettings settings)`. Units: blocks per tick. It moves one tick in the phases `ACCELERATING`, `CRUISING` and `BRAKING`:
  - `stop = min(routeLength, maxDistance)`;
  - `brakingDistance = velocity² / (2 × deceleration)`;
  - if `stop - distance <= brakingDistance + velocity`: `BRAKING`, `velocity = max(0, velocity - deceleration)`, and never pass `stop`;
  - else accelerate up to `maxSpeed` (`ACCELERATING`), then `CRUISING`;
  - at `distance == routeLength` with velocity 0: phase `ARRIVING`, `phaseTicks = 0`;
  - at `distance == maxDistance < routeLength` with velocity 0: stay in `BRAKING` with velocity 0 until `maxDistance` grows.

- [ ] **Step 1: Write the failing tests**

```java
@Test void reachesCruisingSpeed() { }
@Test void stopsExactlyAtTheEnd() { /* |distance - length| < 1e-9, velocity == 0, phase ARRIVING */ }
@Test void neverPassesMaxDistance() { /* maxDistance 50 on a 200 route: distance <= 50 on every tick */ }
@Test void resumesWhenMaxDistanceGrows() { }
@Test void shortRouteNeverReachesFullSpeed() { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*TrainMotionTest'`
- [ ] **Step 3: Write `TrainMotion`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): train motion with braking to a stop point"`

### Task 3: Trips, reservation and the line limit

**Files:**
- Create: `sim/rail/train/TrainDispatch.java`, `sim/rail/train/RailRules.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/TrainDispatchTest.java`

**Interfaces:**
- Consumes: `RailNetwork`, `RailEdge`, `DirectedEdge`, `RouteChain`.
- Produces:
  - `static int RailRules.platforms(RailNetwork network, int nodeId)`: the number of `ACTIVE` throat edges at that node.
  - `static int RailRules.maxTrains(RailNetwork network, RailEdge main)` = `platforms(from) + platforms(to) - 1`.
  - `static boolean RailRules.stationBusy(RailNetwork network, int villageId, int buildingId)`: a train is docked on, or holds, a throat edge of that station.
  - `static PurchaseResult TrainDispatch.buy(CivWorldState state, int villageId, int mainEdgeId, List<CarKind> cars)`. `record Bought(int trainId)`, `record Refused(String reason)`. It refuses: an edge that is not `ACTIVE` or not owned by the village, a full line, cars without exactly one locomotive first, and a station with no free platform. A new train is `DOCKED` on a free platform of the `from` station, and holds that throat edge.
  - `static boolean TrainDispatch.tryDepart(RailNetwork network, TrainState train)`: find a free `ACTIVE` throat edge at the other node. If the main edge and that throat edge are both free, hold both, build the route `[own throat reversed, main (reversed if the train starts at toNode), destination throat]`, set `distance = 0`, phase `DEPARTING`, and return true. Else change nothing and return false.
  - `static void TrainDispatch.release(RailNetwork network, TrainState train, RouteChain chain)`: when the rear of the train (`distance - length`) passes the end of a part, release that part's hold, but never the destination throat.
  - `static List<CarKind> TrainDispatch.parseCars(String spec)` for commands, for example `"L,W,W,C"`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void lineLimitRefusesTheSecondTrain() { /* 1 + 1 platforms */ }
@Test void onePlusTwoPlatformsAllowTwoTrains() { }
@Test void departReservesAllOrNothing() { /* destination platform taken: false, holders unchanged */ }
@Test void departReservesMainAndDestinationThroat() { }
@Test void rearPassingReleasesTheOriginThroat() { }
@Test void stationBusyWhileDocked() { }
@Test void noDeadlockWithTheLimitOver100000Ticks() { /* 1 + 2 platforms, 2 trains: both complete at least 5 trips */ }
```

`noDeadlockWithTheLimitOver100000Ticks` uses `Trains.advance` from Task 4. Write it in this task, and mark it `@Disabled` until Task 4. Task 4 removes `@Disabled`.

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*TrainDispatchTest'`
- [ ] **Step 3: Write `RailRules` and `TrainDispatch`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): atomic reservation and the line train limit"`

### Task 4: The train loop in the simulation

**Files:**
- Create: `sim/rail/train/Trains.java`
- Modify: `sim/Simulation.java` (`advance` calls `Trains.advance(state, state.lastTick, toTick, railSettings)` before it sets `lastTick`)
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/TrainsTest.java`

**Interfaces:**
- Produces: `static void Trains.advance(CivWorldState state, long fromTick, long toTick, RailSettings settings)`. For each tick from `fromTick + 1` to `toTick`, for each train sorted by id:
  - `DOCKED`: count `phaseTicks`. After `dwellTicks + loadedItems / itemsPerDwellTick`, call `tryDepart`.
  - `DEPARTING`: on its first tick, load the goods and the passengers (Task 5). After `bellTicks`, `ACCELERATING`.
  - Moving phases: `TrainMotion.tick`, then `release`.
  - `ARRIVING`: on its first tick, unload. After `bellTicks`: `DOCKED`, release the main edge, keep the destination throat as `platformEdgeId`, and set `atNode` to the other node.
  - If the destination station no longer exists (its throat edge is gone), the train goes back: it reverses the route at its current distance and keeps its cargo and passengers.

- [ ] **Step 1: Write the failing tests**

```java
@Test void trainCompletesARoundTrip() { }
@Test void timeJumpEqualsNormalPlay() { /* copy state; advance A 0→24000 once; advance B in 240 steps of 100: A.rail equals B.rail */ }
@Test void dockedTrainWaitsLongerWhenItLoadsMore() { }
@Test void trainReturnsWhenTheDestinationIsDemolished() { }
```

Remove `@Disabled` from `noDeadlockWithTheLimitOver100000Ticks`.

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*TrainsTest' --tests '*TrainDispatchTest'`
- [ ] **Step 3: Write `Trains` and the call in `Simulation.advance`.**
- [ ] **Step 4: Run all unit tests.** Run: `./gradlew test`. Expected: PASS.
- [ ] **Step 5: Commit** `git commit -am "feat(rail): run trains in the simulation"`

### Task 5: Goods

**Files:**
- Create: `sim/rail/train/TrainCargo.java`
- Modify: `sim/rail/RailSettings.java` (add `long wagonItems` 256, `long wagonFood` 64, `int coachSeats` 8)
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/TrainCargoTest.java`

**Interfaces:**
- Produces:
  - `static int TrainCargo.load(Village origin, Village destination, TrainState train, SimConfig config, RailSettings settings)`: returns the number of items and food loaded. Food: `min(origin.food - reserve(origin), reserve(destination) - destination.food, wagons × wagonFood)`, never below 0. Items: for each order, sorted by item id, the smaller of the order, the origin stockpile count and the free wagon space. It removes what it loads from the origin.
  - `static void TrainCargo.unload(Village destination, TrainState train)`: adds food to `destination.food`. Adds items with `stockpile.add`, and keeps the rest that `add` returns.
  - `static long TrainCargo.reserve(Village village, SimConfig config)` = `growthFoodBufferDays × DailyStep.foodConsumption(village, config)`.
  - Add `Stockpile.remove(String item, long amount)` that returns the removed amount, with a test in `StockpileTest`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void foodGoesFromSurplusToNeed() { }
@Test void noFoodWhenTheDestinationIsAboveItsReserve() { }
@Test void ordersLoadOnlyWhatTheOriginHas() { }
@Test void wagonSpaceLimitsTheLoad() { }
@Test void overflowStaysOnTheTrain() { }
@Test void removeTakesAtMostTheCount() { /* StockpileTest */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*TrainCargoTest' --tests '*StockpileTest'`
- [ ] **Step 3: Write `TrainCargo`, `Stockpile.remove`, and the calls in `Trains`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): trains carry food and ordered goods"`

### Task 6: Citizens who move house

**Files:**
- Create: `sim/rail/train/TrainPassengers.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/TrainPassengersTest.java`

**Interfaces:**
- Produces:
  - `static void TrainPassengers.board(Village origin, Village destination, TrainState train, RailSettings settings)`: moves living adults with no job (`job == IDLE` and not a child) or no home (`homeBuildingId == null`) while the destination has free beds and free job slots. The count is the smallest of the movers, the free beds, the free job slots and `coaches × coachSeats`. The lowest citizen ids go first. Each record leaves `origin.citizens` and becomes a `Passenger`.
  - `static void TrainPassengers.alight(CivWorldState state, Village destination, TrainState train)`: each citizen gets a new `Citizen` with `id = destination.newId()`, the same name, child, nitwit and variant, `job = IDLE`, `homeBuildingId = null`. Then `Homes.assign` and `JobAssigner` run for the destination.
  - `static Village TrainPassengers.fallback(CivWorldState state, Passenger passenger, Village gone)`: the origin village if ruled, else the nearest ruled village of the same kingdom by distance between village centres, else the origin anyway.
  - Free beds come from `Homes`, free job slots from the building job slots minus employed citizens. Use the methods that `GrowthNeeds` already uses.

- [ ] **Step 1: Write the failing tests**

```java
@Test void unemployedCitizensBoardWhenTheDestinationHasRoom() { }
@Test void nobodyBoardsWhenTheDestinationIsFull() { }
@Test void coachSeatsLimitTheBoarding() { }
@Test void arrivingCitizenGetsANewIdAndNoHome() { }
@Test void citizensReturnToTheOriginWhenTheDestinationIsGone() { }
@Test void citizensFallBackToTheNearestRuledVillage() { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*TrainPassengersTest'`
- [ ] **Step 3: Write `TrainPassengers` and the calls in `Trains`.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): citizens move house by train"`

### Task 7: Station guards and commands

**Files:**
- Modify: `sim/placement/PlacementValidator.java` (new `Invalid.STATION_BUSY` in `validateUpgrade`), `sim/construction/ConstructionOrders.java` (`demolish` refuses a busy station), `construction/PlacementService.describe`, `en_us.json`
- Modify: `command/CivCommands.java`: `/civ rail train buy <mainEdgeId> <cars>`, `/civ rail train order <trainId> <item> <count>`, `/civ rail train list`
- Create: `docs/adr/0029-edge-reservation-and-line-train-limit.md`
- Test: `sim/placement/PlacementValidatorTest.java`, `sim/construction/ConstructionOrdersTest.java`

**Interfaces:**
- Consumes: `RailRules.stationBusy`. `validateUpgrade` and `demolish` get the `RailNetwork` as a new parameter. Update every caller.

- [ ] **Step 1: Write the failing tests:** `upgradeIsRefusedWhileATrainIsDocked`, `demolishIsRefusedWhileATrainIsOnTheThroat`, `upgradeIsAllowedWhenTheStationIsFree`.
- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*PlacementValidatorTest' --tests '*ConstructionOrdersTest'`
- [ ] **Step 3: Write the guards and the commands.** Text: "A train is at this station."
- [ ] **Step 4: Run all unit tests.** Run: `./gradlew test`. Expected: PASS.
- [ ] **Step 5: Write the ADR.** Context: single track, many trains, stations with 1 to 5 platforms. Decision: each edge is a block section; a train reserves the main edge, the destination throat and a platform in one step; a line has at most `platforms(A) + platforms(B) - 1` trains. Consequences: no deadlock and no signals. Passing places can come later as new nodes.
- [ ] **Step 6: Commit** `git commit -am "feat(rail): station guards, train commands and ADR 0029"`

### Task 8: Lines and trains on the realm screen

**Files:**
- Create: `ui/view/RailLines.java` (a view part, after the existing parts in `ui/view` and ADR 0014)
- Modify: `ui/view/RealmView.java`, `ui/view/RealmViews.java`, `network/RealmPartCodec.java`
- Create: `src/client/java/io/github/suhass3106/civilizations/client/screen/section/RailSection.java`
- Modify: `client/screen/Sections.java`, `en_us.json`
- Test: `src/test/java/io/github/suhass3106/civilizations/ui/view/RailLinesTest.java`, `network/RealmPayloadsTest.java`

**Interfaces:**
- Produces: `record RailLines(List<LineRow> lines)` with `record LineRow(int edgeId, String from, String to, EdgeStatus status, double builtDistance, double length, List<TrainRow> trains)` and `record TrainRow(int trainId, TrainPhase phase, long food, Map<String, Long> cargo, int passengers)`. `static RailLines RailLines.of(CivWorldState state, Kingdom kingdom)`: the main edges owned by villages of the kingdom, sorted by edge id. `from` and `to` are the village names of the two nodes.

- [ ] **Step 1: Write the failing tests:** `onlyLinesOfTheKingdomAreListed`, `trainsAreListedUnderTheirLine`, and a round trip of the new part in `RealmPayloadsTest`. The view diff (ADR 0014) sends the part only when it changes.
- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*RailLinesTest' --tests '*RealmPayloadsTest'`
- [ ] **Step 3: Write the part, the codec entry and the client section.** The section shows one row for each line (from, to, status, built percent) and its trains (phase, food, item count, passengers). It uses `Theme` tokens only (`ThemeLintTest`).
- [ ] **Step 4: Run all unit tests.** Run: `./gradlew test`. Expected: PASS.
- [ ] **Step 5: Look at it in the game.** Open the realm screen with one line and one train, and take a screenshot.
- [ ] **Step 6: Commit** `git commit -am "feat(rail): lines and trains on the realm screen"`
