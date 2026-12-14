# Railways 4: Route Planner and Orders Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player orders a main edge between two nodes. A background planner finds a route around oceans with a gentle grade, fits a curve, and the village pays for it.

**Architecture:** The search and the fitting are pure Java in `sim/rail/plan`. They read the terrain through the interface `TerrainProbe`. The world class `NoiseTerrainProbe` reads noise height and noise biome, and loads no chunk. `RailRoutePlanner` runs the work on a pool that `CivServer` owns, or on the calling thread in tests. `RailOrders` holds the order rules in `sim/rail`.

**Tech Stack:** Java 25, JUnit 6, Minecraft 26.2 world generation API.

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md` ("Orders and cost", "Planner", "Ownership").

## Global Constraints

- No comments in Java files. `sim/` has no Minecraft imports.
- The planner loads no chunk. It reads `ChunkGenerator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState)` and `BiomeSource.getNoiseBiome(qx, qy, qz, randomState.sampler())`.
- Grid cell: 16 blocks. Straight lead-out: 16 blocks from each node.
- Ocean cells (`BiomeTags.IS_OCEAN`) are closed. River cells (`BiomeTags.IS_RIVER`) have an extra cost.
- Grade up to 1:16 has no extra cost. Up to 1:10 has an extra cost. The fitted grade is never more than 1:10.
- Curve radius is never less than 24 blocks.
- The footprints and throat areas of all villages, and the cells near existing edges, are closed.
- The mod charges nothing at the order. It charges through `CoinsCost` when the plan succeeds.
- A line can connect only stations in the same kingdom.
- The pool has 2 daemon threads. After the server stops, a late result is ignored, and the callback never calls `CivServer.get`.
- On world load, every `PLANNING` edge goes back to the planner.

## Review Focus

1. Two stations on different islands must give `FAILED` with a reason, not a search that never ends. Test: `RouteSearchTest.noLandPathFails`.
2. A simplified chord across a bay must not cut over the ocean. Test: `RailSplineFitterTest.chordDoesNotCrossOcean`.
3. A village that cannot pay must lose the edge, and its treasury must not change. Test: `RailOrdersTest.cannotPayRemovesTheEdge`.
4. An order between nodes of two kingdoms must be refused. Test: `RailOrdersTest.otherKingdomIsRefused`.
5. A planner result that arrives after the server stopped must change nothing. Test: `RailRoutePlannerGameTest.lateResultIsIgnored`.

---

### Task 1: Rail settings

**Files:**
- Create: `sim/rail/RailSettings.java`
- Modify: `config/CivConfigModel.java`, `config/ConfigMapping.java`, `world/CivServer.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/config/CivConfigModelTest.java`

**Interfaces:**
- Produces: `record RailSettings(int maxRouteLength, int maxSearchNodes, long coinsPerBlock, long coinsPerEarthworkBlock, long coinsPerBridgeBlock)` with `static RailSettings defaults()` = `(4096, 200000, 2, 1, 4)`. Later plans add components. `ConfigMapping.railSettings(CivConfig)`. `CivServer.railSettings()`.

- [ ] **Step 1: Write the failing test** `railDefaultsMatchTheRecord`: the config model defaults map to `RailSettings.defaults()`.
- [ ] **Step 2: Run it and see it fail.** Run: `./gradlew test --tests '*CivConfigModelTest'`
- [ ] **Step 3: Add the five config values, the mapping and the getter.**
- [ ] **Step 4: Run it and see it pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): rail settings"`

### Task 2: Route search

**Files:**
- Create: `sim/rail/plan/TerrainProbe.java`, `sim/rail/plan/Waypoint.java`, `sim/rail/plan/SearchLimits.java`, `sim/rail/plan/RouteSearch.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/RouteSearchTest.java`, `FakeTerrain.java` (test helper)

**Interfaces:**
- Produces:
  - `interface TerrainProbe { int groundY(int x, int z); boolean ocean(int x, int z); boolean river(int x, int z); }`
  - `record Waypoint(int x, int z, int groundY, boolean river)`.
  - `record SearchLimits(int maxNodes, int maxLength)`.
  - `sealed interface SearchResult permits Found, NotFound`. `record Found(List<Waypoint> path)`. `record NotFound(String reason)`, with reason `"no land route"` or `"route too long"`.
  - `static SearchResult RouteSearch.find(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut, Set<Long> closedCells, SearchLimits limits)`. `start` and `end` are the nodes. The search starts and ends at the cell 16 blocks out along each direction. A closed cell is a `ChunkKey`-style packed key of the cell coordinates `(x >> 4, z >> 4)`.

Cost of a step between neighbour cells (8 neighbours):
- distance in blocks;
- `grade = |dy| / distance`. If `grade <= 1/16`: no extra. If `grade <= 0.10`: `+ distance * 4 * grade`. Above `0.10`: `+ (|dy| - 0.10 * distance) * 6` for earthwork;
- `+ 64` when the target cell is a river cell;
- `+ 8` for each 45 degrees of turn.

The heuristic is the straight distance (admissible). The search stops with `"route too long"` when the open set needs more than `maxNodes` nodes or the path length passes `maxLength`. It returns `"no land route"` when the open set is empty.

- [ ] **Step 1: Write the failing tests**

```java
@Test void flatGroundGivesANearlyStraightPath() { /* path length <= 1.1 * straight distance */ }
@Test void oceanWallWithAGapGoesThroughTheGap() { /* every waypoint not ocean; one waypoint in the gap cells */ }
@Test void noLandPathFails() { assertEquals(new NotFound("no land route"), result); }
@Test void riverBandIsCrossed() { /* river band 3 cells wide across the map: Found */ }
@Test void prefersAValleyToAHill() { /* hill of +60 on the straight line, valley beside it: max groundY on path < 40 */ }
@Test void closedCellsAreAvoided() { }
@Test void tooManyNodesStops() { assertEquals(new NotFound("route too long"), resultWith(new SearchLimits(10, 4096))); }
```

- [ ] **Step 2: Run the tests and see them fail.** Run: `./gradlew test --tests '*RouteSearchTest'`
- [ ] **Step 3: Write the search** with a `PriorityQueue` and a `HashMap<Long, Double>` of best costs. The node state is `(cell, heading)`, so the turn cost is exact.
- [ ] **Step 4: Run the tests and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): A* route search on noise terrain"`

### Task 3: Curve fitting

**Files:**
- Create: `sim/rail/plan/FitResult.java`, `sim/rail/plan/RailSplineFitter.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/RailSplineFitterTest.java`

**Interfaces:**
- Consumes: `Waypoint`, `TerrainProbe`, `CubicBezier3D`, `RailSpline`, `StationGeometry.minRadius` (plan 3).
- Produces: `record FitResult(List<CubicBezier3D> segments, double earthwork, double bridgeLength)`. `static Optional<FitResult> RailSplineFitter.fit(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut, List<Waypoint> path, TerrainProbe probe)`. Constants: `MAX_GRADE = 0.10`, `MIN_RADIUS = 24`, `MAX_GRADE_CHANGE_PER_BLOCK = 0.0025`, `LEAD_OUT = 16`, `CUT_WEIGHT = 2.0`, `FILL_WEIGHT = 1.0`.

Steps of `fit`:
1. Points: start, start + out × 16, the waypoint cell centres, end + endOut × 16, end.
2. Simplify the inner points with Ramer–Douglas–Peucker, tolerance 8 blocks. Keep a point if removing it makes a chord whose samples every 4 blocks touch an ocean cell.
3. Heights: lock the first two and the last two points to the node `y`. Repeat 50 times: move each inner `y` toward its ground `y` by `0.5 × weight`, with `CUT_WEIGHT` when the ground is above and `FILL_WEIGHT` when it is below. Then clamp the grade forward and backward to `MAX_GRADE`, then clamp the change of grade to `MAX_GRADE_CHANGE_PER_BLOCK × distance`.
4. Convert Catmull-Rom to Bézier: `p1 = P1 + (P2 - P0) / 6`, `p2 = P2 - (P3 - P1) / 6`. The first and last segments use the node directions as tangents.
5. If `minRadius(spline, 0.5) < 24`, remove the inner point with the sharpest turn and go to step 3. After 20 tries, return empty.
6. `earthwork` = the sum, every 1 block, of `|ground - track y|` where it is more than 1. `bridgeLength` = the number of blocks where the ground is more than 4 below the track, or the cell is a river.

- [ ] **Step 1: Write the failing tests**

```java
@Test void endpointsAreExact() { }
@Test void leavesTheNodeStraightFor16Blocks() { /* lateral distance from the axis line < 0.01 for s in [0, 16] */ }
@Test void gradeNeverPassesOneInTen() { /* steep terrain: every 1 block, |dy/ds| <= 0.10 + 1e-6 */ }
@Test void radiusIsAtLeast24() { /* zig-zag waypoints */ }
@Test void gradeChangesGradually() { /* change of grade over 8 blocks <= 0.02 + 1e-6 */ }
@Test void chordDoesNotCrossOcean() { /* bay of ocean inside a bend: no sample every 1 block in ocean */ }
@Test void impossibleBendGivesEmpty() { /* U-turn of 8 blocks between nodes: Optional.empty() */ }
```

- [ ] **Step 2: Run the tests and see them fail.** Run: `./gradlew test --tests '*RailSplineFitterTest'`
- [ ] **Step 3: Write the fitter.**
- [ ] **Step 4: Run the tests and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): fit smooth graded curves to routes"`

### Task 4: Orders and cost

**Files:**
- Create: `sim/rail/RailOrders.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/RailOrdersTest.java`

**Interfaces:**
- Consumes: `RailNetwork`, `RailEdge`, `CivWorldState`, `Kingdom.villageIds`, `CoinsCost`, `FitResult`, `RailSettings`.
- Produces:
  - `static OrderResult RailOrders.order(CivWorldState state, int villageId, int fromNode, int toNode)`. `sealed interface OrderResult permits Ordered, Refused`. `record Ordered(int edgeId)`. `record Refused(String reason)`.
  - `static void RailOrders.planned(CivWorldState state, int edgeId, FitResult fit, RailSettings settings)`.
  - `static void RailOrders.failed(CivWorldState state, int edgeId, String reason)`.
  - `static void RailOrders.cancel(CivWorldState state, int edgeId)`.
  - `static long RailOrders.cost(FitResult fit, RailSettings settings)` = `ceil(length × coinsPerBlock + earthwork × coinsPerEarthworkBlock + bridgeLength × coinsPerBridgeBlock)`.
  - Each change adds a line to the chronicle of the owning village, with `village.log`, so the realm view shows it.

Rules:
- `order` refuses: an unknown node, the same node twice, a node with `NO_STATION`, nodes whose villages are in different kingdoms (or not in a kingdom), and an existing main edge between the same two nodes. Otherwise it adds a `MAIN` edge with status `PLANNING` and owner `villageId`.
- `planned`: if the edge is not `PLANNING`, do nothing. If `CoinsCost(cost).canPay(village)`: pay, set the segments, and set status `BUILDING`. Otherwise remove the edge and log "Cannot pay N coins for the line".
- `failed`: status `FAILED`, log the reason.
- `cancel`: a `PLANNING` edge is removed. A `BUILDING` or `BLOCKED` edge becomes dead track: `ownerVillageId = -1`, `segments` cut to `builtDistance`. No refund.

- [ ] **Step 1: Write the failing tests**

```java
@Test void orderMakesAPlanningEdge() { }
@Test void orderChargesNothing() { }
@Test void otherKingdomIsRefused() { }
@Test void secondOrderForTheSameNodesIsRefused() { }
@Test void plannedEdgeIsPaidAndBuilding() { }
@Test void cannotPayRemovesTheEdge() { /* treasury unchanged, edge gone */ }
@Test void failedEdgeKeepsItsReason() { }
@Test void cancelAfterBuildingLeavesDeadTrack() { }
@Test void costFormula() { assertEquals(2 * 100 + 30 + 4 * 10, RailOrders.cost(fit(100, 30, 10), RailSettings.defaults())); }
```

Cutting the segments to `builtDistance` in `cancel`: keep the whole segments before that distance and split the segment that holds it at its `t` with de Casteljau. Add `CubicBezier3D.splitAt(double t)` that returns the first part, with a test in `RailSplineTest`.

- [ ] **Step 2: Run the tests and see them fail.** Run: `./gradlew test --tests '*RailOrdersTest' --tests '*RailSplineTest'`
- [ ] **Step 3: Write `RailOrders` and `splitAt`.**
- [ ] **Step 4: Run the tests and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): rail orders and line cost"`

### Task 5: Noise probe, planner pool and commands

**Files:**
- Create: `rail/NoiseTerrainProbe.java`, `rail/RailRoutePlanner.java`, `rail/RailClosedCells.java`
- Modify: `world/CivServer.java`, `command/CivCommands.java`, `CivilizationsMod.java`
- Test: `src/gametest/java/io/github/suhass3106/civilizations/rail/RailRoutePlannerGameTest.java`

**Interfaces:**
- Consumes: everything above.
- Produces:
  - `NoiseTerrainProbe(ServerLevel level)`. It takes the generator, the random state, the biome source and the level as the height accessor in the constructor, on the server thread.
  - `static Set<Long> RailClosedCells.of(CivWorldState state, int fromNode, int toNode)`: the cells of all village footprints with their buffer, all `reservedByNode` columns except those of the two end nodes, and the cells within 1 cell of each existing edge, sampled every 8 blocks.
  - `CivServer.planningExecutor()` and `CivServer.setPlanningExecutor(Executor)` (test use). `CivServer.planningStopped()` (`AtomicBoolean`).
  - `static void RailRoutePlanner.submit(MinecraftServer server, CivServer civ, int edgeId)`. On the worker: `RouteSearch.find`, then `RailSplineFitter.fit`. Back on the server thread through `server.execute`: if `civ.planningStopped().get()`, return; else call `RailOrders.planned` or `RailOrders.failed`, `civ.markDirty()`, and send a notification to the rulers through `Notifications`.
  - `static void RailRoutePlanner.register()`: on `SERVER_STARTED` (after `CivServer.start`), submit every `PLANNING` edge.
  - In `CivServer.register`, the `SERVER_STOPPED` handler sets `planningStopped`, calls `shutdownNow()` on the pool, and then removes the instance.
  - Commands under `/civ rail`: `nodes`, `edges`, `order <fromNode> <toNode>` (for the village of the player who runs it), `cancel <edgeId>`.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void probeReadsNoiseHeightWithoutLoading(GameTestHelper h) { /* x,z 20000 blocks away: getChunkNow is null before and after the probe call */ }
@GameTest public void planOnFlatGroundBecomesBuilding(GameTestHelper h) { /* synchronous executor; two stations 200 apart; edge BUILDING with segments */ }
@GameTest public void lateResultIsIgnored(GameTestHelper h) { /* set planningStopped, run the callback: edge still PLANNING */ }
@GameTest public void planningEdgesResumeOnStart(GameTestHelper h) { /* call the SERVER_STARTED handler body: edge planned */ }
```

Each test sets `civ.setPlanningExecutor(Runnable::run)` first, and puts the old executor back at the end.

- [ ] **Step 2: Run the game tests and see them fail.** Run: `./gradlew runGameTest -PgameTestFilter=RailRoutePlannerGameTest`
- [ ] **Step 3: Write the probe, the closed cells, the planner, the pool and the commands.**
- [ ] **Step 4: Run the game tests and see them pass.**
- [ ] **Step 5: Try it in the game.** Make two villages of one kingdom with a level 1 station each, 300 blocks apart. Run `/civ rail order`. Then `/civ rail edges` shows `BUILDING` and a cost, and the treasury went down by that cost.
- [ ] **Step 6: Commit** `git commit -am "feat(rail): background route planner and rail commands"`
