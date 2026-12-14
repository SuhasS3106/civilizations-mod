# Railways 9: Bridge Planning Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The planner gives each bridge a straight, axis-aligned crossing and saves it on the edge as a `BridgeSpan`. It gives no new "no land route" failure.

**Architecture:** The route search gets two soft costs near rivers. The fitter fits once as today (pass 1). Then it finds the bridge stretches, turns them into locked axis-aligned runs, and fits again with the run ends as fixed points (pass 2). If pass 2 fails, it drops runs (at most 3) and at last keeps pass 1. All new logic is pure Java in `sim/rail` and `sim/rail/plan`.

**Tech Stack:** Java 25, JUnit 6, Mojang DFU codecs.

**Spec:** `docs/superpowers/specs/2026-12-14-rail-bridges-design.md`. Base spec: `docs/superpowers/specs/2026-12-14-railways-design.md`.

## Global Constraints

- No comments in Java files. The comment ratchet must never increase.
- `sim/` has no `net.minecraft`, `com.mojang` or `fabric` imports. Codecs stay in `persist/RailCodecs.java`.
- Indent with tabs.
- New saved fields use `optionalFieldOf` with a default. Old saves must load.
- Never load or force chunks for rail work.
- Half width W = `BridgeSpan.HALF_WIDTH` = 3. Run margin = W + 1 = 4 blocks.
- Stretch test: `groundY - trackY < -4 || river`, the same as `RailSplineFitter.measure`.
- Minimum stretch for a run: 4 blocks. Merge distance: 32 blocks. Drop distance: 48 blocks (2 × `MIN_RADIUS`). At most 3 drops.
- New config: `cantileverMinLength` (int, default 16) and `coinsPerCantileverBlock` (long, default 4). No other new config.
- Docs in ASD-STE100 Simplified Technical English. No attribution lines in commits.
- Branch `rail-bridges`, worktree `E:/civ-wt-rail-bridges`. Do not touch the main checkout `E:/civilization mod`.
- ADR number: 0032. ADR 0030 is already used by the per-slice track light. Plan 8 must use 0031 for its ADR (Task 6 records this in the index).

## Review Focus

1. A route that can only cross a river diagonally must still be found. The search has soft costs only. Test: `RouteSearchTest.diagonalOnlyCrossingIsStillFound` (Task 3).
2. A river narrower than 16 blocks, which the search cells do not see, must still get a span. Test: `RailSplineFitterTest.narrowRiverGetsASpan` (Task 6).
3. A run whose new line goes through a building or a station throat must be dropped, and the fit must still succeed. Test: `RailSplineFitterTest.runInAClosedCellIsDropped` (Task 6).
4. A line abandoned in the middle of a cantilever span must keep that span whole, so the built part does not change shape. Test: `RailOrdersTest.cancelKeepsASpanThatTheCutGoesThrough` (Task 1).
5. A save from before this plan, with no `bridges` field, must load with no spans. Test: `StateCodecsTest.edgeWithoutBridgesLoads` (Task 1).

---

### Task 1: BridgeSpan, saved on the edge

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/BridgeStyle.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/BridgeSpan.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/sim/rail/RailEdge.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/persist/RailCodecs.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/sim/rail/RailOrders.java` (the cancel method that sets `ABANDONED`)
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/BridgeSpanTest.java`, `StateCodecsTest`, `RailOrdersTest`

**Interfaces:**
- Produces:
  - `public enum BridgeStyle { SIMPLE, CANTILEVER }`
  - `public record BridgeSpan(double sStart, double sEnd, CardinalDir axis, int crossCoord, BridgeStyle style)` with `public static final int HALF_WIDTH = 3;`, `public double length()` (`sEnd - sStart`) and `public boolean contains(double s)` (`sStart <= s && s < sEnd`).
  - `RailEdge.bridges`: `public List<BridgeSpan> bridges = List.of();`, copied in `copy()`, part of `equals` and `hashCode`.
  - `RailCodecs.BRIDGE_SPAN`: fields `from`, `to`, `axis`, `cross`, `style`.

- [ ] **Step 1: Write the failing tests**

```java
@Test
void containsIsHalfOpen() {
	BridgeSpan span = new BridgeSpan(10, 50, CardinalDir.EAST, 8, BridgeStyle.CANTILEVER);
	assertTrue(span.contains(10));
	assertFalse(span.contains(50));
	assertEquals(40, span.length(), 1e-9);
}
```

In `StateCodecsTest`:
- `edgeBridgesRoundTrip`: an edge with two spans round-trips through JSON and NBT and is `equals` to the original.
- `edgeWithoutBridgesLoads`: the JSON of an edge with no `bridges` key decodes to an edge with `bridges.isEmpty()`.

In `RailOrdersTest`:
- `cancelDropsSpansAfterTheCut`: a building edge with spans `[10, 40)` and `[120, 160)` and `builtDistance = 60` is cancelled. Then `edge.bridges` equals `List.of(span(10, 40))`.
- `cancelKeepsASpanThatTheCutGoesThrough`: spans `[40, 100)` and `builtDistance = 60`. After the cancel, the span `[40, 100)` is unchanged.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*BridgeSpanTest" --tests "*StateCodecsTest" --tests "*RailOrdersTest" -q`
Expected: compile failure, `BridgeSpan` not found.

- [ ] **Step 3: Implement**

- `RailCodecs.EDGE` already has 16 fields, the most that `RecordCodecBuilder.group` takes. Rename the current builder to `private static final MapCodec<RailEdge> EDGE_CORE = RecordCodecBuilder.mapCodec(...)` with the same fields. Then build `EDGE` from `EDGE_CORE.forGetter(e -> e)` and `BRIDGE_SPAN.listOf().optionalFieldOf("bridges", List.of()).forGetter(e -> e.bridges)`. The apply function sets `e.bridges = List.copyOf(bridges)` and returns `e`.
- In cancel, after the line that sets `builtDistance`: `edge.bridges = edge.bridges.stream().filter(b -> b.sStart() < cutDistance).toList();`. Use the built distance before the cut.

- [ ] **Step 4: Run the tests and make sure they pass**

Run: the command from Step 2, then `./gradlew.bat build -x runGameTest -q`.
Expected: PASS. Checkstyle passes.

- [ ] **Step 5: Commit**

```bash
git add -A src/main/java/io/github/suhass3106/civilizations/sim/rail src/main/java/io/github/suhass3106/civilizations/persist src/test
git commit -m "feat(rail): bridge spans saved on the edge"
```

---

### Task 2: Settings, fit result and cost

**Files:**
- Modify: `sim/rail/RailSettings.java`, `config/CivConfigModel.java`, `config/ConfigMapping.java`
- Modify: `sim/rail/plan/FitResult.java`
- Modify: `sim/rail/RailOrders.java` (`cost`, `planned`)
- Test: `RailOrdersTest`, the config mapping test if one exists

**Interfaces:**
- Consumes: `BridgeSpan` (Task 1).
- Produces:
  - `RailSettings` gets two new components at the end: `int cantileverMinLength` and `long coinsPerCantileverBlock`. `defaults()` passes `16, 4`.
  - `public record FitResult(List<CubicBezier3D> segments, double earthwork, double bridgeLength, double cantileverLength, List<BridgeSpan> bridges)`, plus a constructor `FitResult(List<CubicBezier3D> segments, double earthwork, double bridgeLength)` that passes `0, List.of()`.
  - `RailOrders.cost` adds `fit.cantileverLength() * settings.coinsPerCantileverBlock()`.
  - `RailOrders.planned` sets `edge.bridges = fit.bridges();`.

- [ ] **Step 1: Write the failing tests**

In `RailOrdersTest`:
- `costFormulaAddsCantileverBlocks`: a fit of length 100 with earthwork 30, bridge length 10 and cantilever length 20 costs `2 * 100 + 30 + 4 * 10 + 4 * 20`. Extend the test's existing `fit(length, earthwork, bridge)` helper with the cantilever length.
- `plannedEdgeKeepsTheSpans`: after `planned` with a fit that has one span, `edge.bridges` equals that list.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*RailOrdersTest" -q`
Expected: compile failure on the five-argument `FitResult`.

- [ ] **Step 3: Implement the changes listed in Interfaces**

Add the two config fields next to `coinsPerBridgeBlock` in `CivConfigModel` and map them in `ConfigMapping`, the same way as the fields near them.

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew.bat build -x runGameTest -q`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): cantilever cost and spans in the fit result"
```

---

### Task 3: Soft river costs in the route search

**Files:**
- Modify: `sim/rail/plan/RouteSearch.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/RouteSearchTest.java`

**Interfaces:**
- Produces: no new public API. Constants `DIAGONAL_RIVER_COST = 48` and `RIVER_TURN_COST = 16`.

- [ ] **Step 1: Write the failing tests**

- `crossesADiagonalRiverOnACardinalHeading`: river where `Math.abs(x - z - 200) < 20`, flat ground. Route from `(0.5, 64, 0.5)` EAST to `(400.5, 64, 0.5)` WEST. For each pair of waypoints `a, b` in the path with `b.river()`, assert `a.x() == b.x() || a.z() == b.z()`.
- `diagonalOnlyCrossingIsStillFound`: river where `192 <= x < 208` (cells with `cx == 12`). Same route. Close every cell in the search box except the cells with `cz == 0 && cx != 12` and the cell `(12, 1)`. The only way across is `(11, 0) → (12, 1) → (13, 0)`: two diagonal steps through a river cell. The result is `Found`, and the path contains a waypoint in cell `(12, 1)`.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*RouteSearchTest" -q`
Expected: `crossesADiagonalRiverOnACardinalHeading` fails. `diagonalOnlyCrossingIsStillFound` passes already, and must still pass after Step 3.

- [ ] **Step 3: Implement in `stepCost`**

Add `DIAGONAL_RIVER_COST` when `b.river` and the heading of `to` is odd. Add `RIVER_TURN_COST * turnSteps` when `a.river || b.river`. Pass the heading in, or read it from `to.heading`.

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew.bat test --tests "*RouteSearchTest" --tests "*RailSplineFitterTest" -q`
Expected: PASS, including all old tests.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): route search prefers straight river crossings"
```

---

### Task 4: Stretches and locked runs

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/BridgeRuns.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/BridgeRunsTest.java`

**Interfaces:**
- Consumes: `BridgeSpan.HALF_WIDTH`, `RailSplineFitter.LEAD_OUT`, `RailSplineFitter.MIN_RADIUS`, `ChunkKey.ofBlock(int, int).packed()`.
- Produces (all public in package `sim.rail.plan`):
  - `record Stretch(double sStart, double sEnd)`
  - `record LockedRun(CardinalDir axis, int crossCoord, Vec3d start, Vec3d end, double startS, double endS, double flatY)` with `double length()` (horizontal distance from `start` to `end`). `axis` is the direction of travel from `start` to `end`. `start.y()` and `end.y()` are the slope heights: the pass-1 heights at `startS` and `endS`, rounded to whole blocks. `flatY` is `Math.round((start.y() + end.y()) / 2)`. `startS` and `endS` are positions on the pass-1 curve.
  - `static List<Stretch> stretches(RailSpline spline, TerrainProbe probe)`
  - `static Optional<LockedRun> align(Stretch stretch, RailSpline spline, TerrainProbe probe, Set<Long> closedCells, CardinalDir startOut, CardinalDir endOut)`
  - `static List<LockedRun> resolve(List<LockedRun> runs)`

Rules:
- `stretches`: sample `s` from `LEAD_OUT` to `length - LEAD_OUT` in steps of 1 block. A sample is a bridge sample if `probe.groundY(x, z) - y < -4 || probe.river(x, z)` (with `x, z` as `floor` of the sample). Join bridge samples that are 2 blocks apart or less. Keep stretches of 4 blocks or more.
- `align`:
  - The axis is the `CardinalDir` with the largest dot product with the horizontal vector from `sampleAt(sStart)` to `sampleAt(sEnd)`.
  - The middle point is `m = sampleAt((sStart + sEnd) / 2)`. `crossCoord` is the `floor` of the cross coordinate of `m` (`z` for EAST and WEST, `x` for NORTH and SOUTH).
  - From the middle block, walk along the axis, one block at a time, in both directions, while the block is a bridge block: `river || groundY < m.y() - 4`. Stop after 512 blocks.
  - Add 4 blocks of margin at each end. The run end points are at block centres on the line `crossCoord + 0.5`.
  - `startS` and `endS` are the nearest `s` on the pass-1 curve, searched in steps of 1 block.
  - Return empty if a centre-line block of the run is in `closedCells`, if `startS < LEAD_OUT`, if `endS > length - LEAD_OUT`, or if `endS <= startS`.
  - Also return empty when the run axis is not the lead-out axis and the run is too near the station: `startS < LEAD_OUT + MIN_RADIUS` with `axis != startOut`, or `endS > length - LEAD_OUT - MIN_RADIUS` with `axis != endOut.opposite()`. A turn between the lead-out and the run needs this room, so such a run can only fail and waste a retry. `align` gets `startOut` and `endOut` as parameters for this check.
- `resolve`:
  - Sort by `startS`.
  - If two neighbours have the same axis and the same `crossCoord`, and `next.startS - prev.endS <= 32`, merge them: keep `prev.start`, `next.end` and their `s` values, and compute `flatY` again.
  - Else, if `next.startS - prev.endS < 48`, drop the shorter one.
  - Repeat until nothing changes.

- [ ] **Step 1: Write the failing tests**

- `riverGivesOneStretch`: a straight spline from `x = 0` to `x = 400` at `z = 0.5`, with river where `200 <= x < 206`. Assert one stretch with `sStart` near 200 and `sEnd` near 206, within 1 block.
- `narrowGapsJoin`: river at `200..203` and `205..208` gives one stretch.
- `diagonalStretchPicksTheNearestAxis`: a spline heading 30° from east. Assert `axis == EAST` and that `start.z() == end.z() == crossCoord + 0.5`.
- `runHasFourBlocksOfMarginOnEachSide`: for river `200 <= x < 206` on an east line, `start.x() == 196.5` and `end.x() == 209.5`. The bridge blocks are `x = 200..205`, and the margin adds 4 blocks at each end.
- `crossAxisRunNearTheStationIsDropped`: a NORTH run with `startS = 30` on a line that leaves the start node EAST gives `Optional.empty()`. An EAST run with `startS = 30` is kept.
- `closedCellDropsTheRun`: the same river with `ChunkKey.ofBlock(202, 0).packed()` closed gives `Optional.empty()`.
- `runsOnTheSameLineMerge`: two EAST runs on the same `crossCoord`, 20 blocks apart, give one run.
- `closeRunsOnDifferentAxesKeepTheLonger`: an EAST run 30 blocks long and a SOUTH run 12 blocks long, 20 blocks apart, give only the EAST run.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*BridgeRunsTest" -q`
Expected: compile failure, `BridgeRuns` not found.

- [ ] **Step 3: Implement `BridgeRuns` with the rules above**

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew.bat test --tests "*BridgeRunsTest" -q`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/BridgeRuns.java src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/BridgeRunsTest.java
git commit -m "feat(rail): find bridge stretches and make locked runs"
```

---

### Task 5: Fixed points in the fitter

**Files:**
- Modify: `sim/rail/plan/RailSplineFitter.java`
- Test: `RailSplineFitterTest`

**Interfaces:**
- Consumes: `LockedRun` (Task 4).
- Produces (package-private in `RailSplineFitter`):
  - `record Flat(double x, double z)`: the key of a point. A key without `y` stays the same when `withHeights` changes the height.
  - `record Fixed(Vec3d direction, double flatY, double slopeY, boolean runStart)`
  - `static Optional<List<CubicBezier3D>> shape(List<Vec3d> points, Map<Flat, Fixed> fixed, CardinalDir startOut, CardinalDir endOut, TerrainProbe probe, boolean riverBlocksChords)`. With an empty map, it does exactly what `shape` does today.
  - `static List<Vec3d> simplify(List<Vec3d> points, double tolerance, TerrainProbe probe, Map<Flat, Fixed> fixed, boolean riverBlocksChords)`

Rules:
- **`simplify`:** `keep[i]` is true for every fixed point. Douglas-Peucker runs on each range between two neighbouring kept indices.
- **`chordClear`:** when `riverBlocksChords` is true, a sample with `probe.river` also makes the chord not clear.
- **`removeSharpest`:** never removes a fixed point.
- **`heights`:**
  - The fixed indices are 0, 1, n-2, n-1 and every point in `fixed`. A fixed point takes `flatY`.
  - Check each pair of neighbouring fixed indices, with `D` as the sum of `d` between them, `g = MAX_GRADE * scale` and `c = MAX_GRADE_CHANGE_PER_BLOCK * scale`. The pair is feasible if `|Δy| <= g * (D - g / c)` when `D >= 2 * g / c`, else if `|Δy| <= c * D * D / 4`.
  - If a pair next to a run is not feasible, set both points of that run to their `slopeY` and check again. If it is still not feasible, return `null`.
  - In `clampGrade`, replace `y[1]` and `y[n-2]`, and `fromStart` and `toEnd`, with the nearest fixed index before and after `i` and the distances to them. `clampGrade`, `clampChange` and the relaxation loop do not change fixed indices.
- **`segments`:** for a run start `i` (and its end `i + 1`), use the 3D points after `heights()`:
  - `chord = p[i + 1] - p[i]` and `runDir = chord.normalize()`. On a flat deck, `runDir` is horizontal. On a sloped run, it follows the slope.
  - `out[i] = chord * (1.0 / 3)` and `in[i + 1] = chord * (1.0 / 3)`, so the run is one straight 3D line.
  - `in[i] = runDir * (d[i - 1] * LEAD_OUT_HANDLE)` and `out[i + 1] = runDir * (d[i + 1] * LEAD_OUT_HANDLE)`, so the land curves join the run with the same tangent (C1).
  - Do not use the horizontal `Fixed.direction` for these handles. On a sloped run it gives a vertical S-curve. `Fixed.direction` is only for the run order and for sorting.
  - Other points keep the current handles.

- [ ] **Step 1: Write the failing tests**

- `fixedRunIsStraightFlatAndOnTheBlockCentre`: points on a flat east line from `x = 0.5` to `x = 400.5`, with a run from `(196.5, 64, 8.5)` to `(209.5, 64, 8.5)`. Land points are every 16 blocks at `z = 0.5`, except within 48 blocks of the run, so the curve has room for its minimum radius. Assert that for `s` inside the run, `z == 8.5` and `y == 64` within `1e-6`.
- `fixedPointsSurviveTolerance8`: the same input through `simplify(points, 8, probe, fixed, true)` keeps both run points.
- `slopedRunIsAStraightLine`: a run with `slopeY` of 64 and 68 that is used as a slope. For each `s` inside the run, the grade is the same within `1e-6`, and it equals `4 / runLength`.
- `infeasibleFlatDeckFallsBackToASlope`: choose the run length, the run heights and the distance to the end node with the feasibility formula. The flat deck must fail against the end node, and the slope heights must pass both the run pair and the end pair. For example: a run 200 blocks long, 120 blocks of land after it, end node at y 76, `flatY = 64`, and `slopeY` of 64 and 72. Assert that `shape` is present and that `y` at the run end is the run end's `slopeY`.
- The existing `RailSplineFitterTest` tests still pass with an empty map.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*RailSplineFitterTest" -q`
Expected: compile failure on the new `shape` and `simplify` signatures.

- [ ] **Step 3: Implement the rules above.** The current private `shape` and `simplify` become these methods. `fit` calls them with `Map.of()` and `false`.

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew.bat test --tests "*RailSplineFitterTest" --tests "*RouteSearchTest" -q`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): fitter keeps fixed run points"
```

---

### Task 6: Two-pass fit, planner wiring, ADR

**Files:**
- Modify: `sim/rail/plan/RailSplineFitter.java` (`fit`, `measure`)
- Modify: `rail/RailRoutePlanner.java` (`compute`)
- Create: `docs/adr/0032-axis-aligned-bridge-spans.md`
- Modify: `docs/superpowers/plans/2026-12-14-railways-00-index.md`, `docs/issues.md`
- Test: `RailSplineFitterTest`

**Interfaces:**
- Consumes: Tasks 1, 2, 4 and 5.
- Produces:
  - `public static Optional<FitResult> fit(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut, List<Waypoint> path, TerrainProbe probe, Set<Long> closedCells, int cantileverMinLength)`
  - The old six-argument `fit` stays and calls the new one with `Set.of()` and `16`.
  - `FitResult.bridges()` holds the spans, sorted by `sStart`.

Algorithm of `fit`:
1. Pass 1: the current loop over `TOLERANCES`, with `Map.of()` and `riverBlocksChords = false`. If it fails, return empty.
2. `runs = resolve(stretches(pass1).flatMap(align))`.
3. Up to 4 tries (all runs, then drop the shortest run each time, at most 3 drops, and stop when no runs are left):
   1. Build pass-2 points: `start`, the start lead-out point, then samples of the pass-1 curve every 16 blocks from `LEAD_OUT + 16` to `length - LEAD_OUT - 16`, with `y = probe.groundY`. Skip samples inside `[run.startS - 16, run.endS + 16]` of any run. Add each run's `start` and `end` in `startS` order. Then the end lead-out point and `end`.
   2. Run the `TOLERANCES` loop with the fixed map and `riverBlocksChords = true`. Also check `crossesOcean`.
   3. On success, return `measure(segments, probe, spans)`.
4. If all tries fail, return `measure(pass1, probe, List.of())`.

Spans:
- `sStart` and `sEnd` are the nearest `s` of `run.start` and `run.end` on the final curve, searched in steps of 0.25.
- The style is `CANTILEVER` when `sEnd - sStart > cantileverMinLength`, else `SIMPLE`.
- `cantileverLength` is the sum of the `length()` of the `CANTILEVER` spans.

`RailRoutePlanner.compute` passes `closed` and `settings.cantileverMinLength()`. Read the setting before the planner pool runs, as `limits` is read now.

- [ ] **Step 1: Write the failing tests**

- `diagonalRiverCrossingBecomesAnAxisAlignedSpan`: route from `(0.5, 64, 0.5)` EAST to `(400.5, 64, 120.5)` WEST, with river where `196 <= x < 212`. Assert one span with axis EAST or WEST. For each `s` in `[sStart, sEnd]` in steps of 0.5, `z` equals `crossCoord + 0.5` within `1e-6`, and `y` is constant.
- `narrowRiverGetsASpan`: river `200 <= x < 206` on the straight route. Assert one span.
- `runInAClosedCellIsDropped`: the same river. The route search gets no closed cells. The fit gets the chunk of `(202, 0)` as closed. The fit is present and `bridges()` is empty.
- `longSpanIsCantilever`: river `180 <= x < 230`. The span style is `CANTILEVER`, and `cantileverLength()` equals the span length.
- `noRiverGivesNoSpans`: flat terrain gives `bridges().isEmpty()` and `cantileverLength() == 0`.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*RailSplineFitterTest" -q`
Expected: the new tests fail. The eight-argument `fit` does not exist yet.

- [ ] **Step 3: Implement the algorithm and the planner change**

- [ ] **Step 4: Run all tests**

Run: `./gradlew.bat build -x runGameTest -q`, then `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:rail_route_planner*"`.
Expected: PASS.

- [ ] **Step 5: Write the docs**

- ADR 0032: the context (diagonal voxel bridges, cells of 16 blocks miss narrow rivers), the decision (soft search costs, two-pass fit, block-centred runs, at most 3 drops, pass-1 fallback, spans keep their shape on abandon), and the consequences (planner time, a diagonal crossing that is still there keeps a column bridge).
- Index: add plans 9 and 10 to the table (9 needs 4 and 5; 10 needs 9). Add a line under the ADR table: 0030 is the per-slice track light, so plan 8 uses 0031, and 0032 is plan 9.
- `docs/issues.md`: measure the planner time on one long route before and after this plan, and write down both numbers. Also write down that a crossing left diagonal after pass 2 keeps a column bridge.

- [ ] **Step 6: Commit**

```bash
git add -A src docs
git commit -m "feat(rail): two-pass fit gives axis-aligned bridge spans"
```
