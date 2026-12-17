# Rail Route Lengthening Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** If a line fails as "too steep", the planner tries detours that are long enough for the climb. If a line fails as "curve too tight", the planner tries longer straight run-outs at the stations.

**Architecture:** The fitter reports a failure kind. `RouteSearch` gets a run-out length, a search leg through a via point, and a shared node budget. A new pure class `LineSurvey` runs the retry order of the spec. `RailRoutePlanner.compute` calls `LineSurvey` in place of its current search-then-fit code.

**Tech Stack:** Java 21, Fabric (Minecraft), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-17-rail-route-lengthening-design.md`

## Global Constraints

- No comments in Java code (`CLAUDE.md`). Checkstyle fails the build on them.
- The first try must give the same route as today. Tests in Task 3 pin this.
- The detour length target is `RailSplineFitter.trackToClimb(rise) * 1.10`.
- Detour candidates: both sides, at 1/3, 1/2 and 2/3 along the line, with offsets `h`, `1.25 h` and `1.5 h`. That is 18 at most.
- Run-out retries: 2 cells, then 3 cells. The first try uses 1 cell, as today.
- Total node budget for one line: `4 * settings.maxSearchNodes()`, as the named constant `LineSurvey.BUDGET_FACTOR = 4`.
- All work stays on the planning executor. Do not touch the server thread.
- Do this plan after the rail line quote plan, from a clean working tree.
- Unit tests: `./gradlew test`. Full check: `./gradlew check`.

## Review Focus

1. **Stations at the same height that are close and face each other.** Expected: the first try fits, and no retry runs. Test: `fittingLineKeepsTheFirstRoute` in Task 3.
2. **A climb that no detour can fit** (too much rise for `maxRouteLength`). Expected: "too steep ... needs N" as today, in bounded time. Test: `impossibleClimbFailsWithTheNeededLength` in Task 3.
3. **A via point in ocean or in a closed cell.** Expected: the candidate is skipped, with no exception. Test: `candidatesInOceanAreSkipped` in Task 3.
4. **A run-out cell that is closed** (another line runs next to the station). Expected: that try fails, and the next try runs. Test: `closedRunOutCellFailsTheTry` in Task 2.
5. **A node budget that runs out in the middle of the detour candidates.** Expected: a failure with the last real reason, not "route too long" for a line that is short. Test: `budgetExhaustionKeepsTheSteepReason` in Task 3.

---

### Task 0: Confirm where tight curves come from

**Files:** none changed.

- [ ] **Step 1: Look at real failures**

In a dev world, order lines between stations that face away from each other or are close together. Use the planner debug command (`RailPlanDebug`, see its `register` method for the command name) on lines that fail with "curve too tight". Note where the tight points (`PlanTrace.Point.tight()`) are along the line.

- [ ] **Step 2: Decide**

If most tight points are within 48 blocks of a station end, continue with Task 1. If they are not, stop. Report what you found to the user, because the run-out fix in the spec does not solve that case.

---

### Task 1: Failure kinds from the fitter

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/FailureKind.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/FitOutcome.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/RailSplineFitter.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/RailSplineFitterTest.java`

**Interfaces:**
- Produces:
  - `enum FailureKind { TOO_STEEP, CURVE_TOO_TIGHT, OTHER }`
  - `record FitOutcome.Unfit(FailureKind kind, String reason, List<CubicBezier3D> tried)`
  - `RailSplineFitter.Shaped` carries the kind. `tooSteep(...)` → `TOO_STEEP`, `CURVE_TOO_TIGHT` → `CURVE_TOO_TIGHT`, `BRIDGE_HEIGHTS` and `CROSSES_OCEAN` → `OTHER`.

- [ ] **Step 1: Add kind assertions to the current failure tests**

Next to each `reason()` assertion in `RailSplineFitterTest` (the tight-curve test near line 114, the steep test near line 156, the ocean test near line 166), add `assertEquals(FailureKind.CURVE_TOO_TIGHT, …kind())`, `TOO_STEEP` and `OTHER` respectively.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew test --tests "*RailSplineFitterTest"`
Expected: compile error on `kind()`.

- [ ] **Step 3: Implement the kind as described in Interfaces**

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/sim/rail/plan src/test/java/io/github/suhass3106/civilizations/sim/rail/plan
git commit -m "refactor(rail): fitter failures carry a kind"
```

---

### Task 2: Run-out, via legs and node budget in the route search

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/NodeBudget.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/RouteSearch.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/RouteSearchTest.java`

**Interfaces:**
- Produces:
  - `final class NodeBudget { NodeBudget(long nodes); boolean spend(); long left(); }`. `spend()` returns false when nothing is left.
  - `static SearchResult RouteSearch.find(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut, Set<Long> closed, SearchLimits limits, int runOutCells, NodeBudget budget)`. The current 7-argument `find` calls it with `1` and an unlimited budget.
  - `static SearchResult RouteSearch.findVia(TerrainProbe probe, Vec3d start, CardinalDir startOut, int viaX, int viaZ, Vec3d end, CardinalDir endOut, Set<Long> closed, SearchLimits limits, int runOutCells, NodeBudget budget)`. It searches start → via cell with a free arrival heading, then via → end starting with the arrival heading of the first leg, and returns one joined `Found` path with the via cell once.
  - `static final String RouteSearch.OUT_OF_BUDGET = "planning budget used up"`. `NotFound` has this reason when the budget runs out.

- [ ] **Step 1: Write the failing tests in `RouteSearchTest`**

```java
@Test
void runOutOfOneGivesTheSamePathAsToday() {
	SearchResult today = find(FakeTerrain.flat(), Set.of(), LIMITS);
	SearchResult runOut = RouteSearch.find(FakeTerrain.flat(), START, CardinalDir.EAST, END, CardinalDir.WEST,
		Set.of(), LIMITS, 1, new NodeBudget(Long.MAX_VALUE));
	assertEquals(today, runOut);
}

@Test
void runOutOfThreeGoesStraightForThreeCells() {
	List<Waypoint> path = path(RouteSearch.find(FakeTerrain.flat(), START, CardinalDir.EAST,
		new Vec3d(0.5, 64, 400.5), CardinalDir.NORTH, Set.of(), LIMITS, 3, new NodeBudget(Long.MAX_VALUE)));
	assertTrue(path.get(0).x() >= 48);
	assertTrue(Math.abs(path.get(0).z()) < 16);
}

@Test
void closedRunOutCellFailsTheTry() {
	Set<Long> closed = Set.of(new ChunkKey(2, 0).packed());
	assertInstanceOf(NotFound.class, RouteSearch.find(FakeTerrain.flat(), START, CardinalDir.EAST, END,
		CardinalDir.WEST, closed, LIMITS, 3, new NodeBudget(Long.MAX_VALUE)));
}

@Test
void viaPathPassesTheViaCellOnce() {
	List<Waypoint> path = path(RouteSearch.findVia(FakeTerrain.flat(), START, CardinalDir.EAST, 200, 160, END,
		CardinalDir.WEST, Set.of(), LIMITS, 1, new NodeBudget(Long.MAX_VALUE)));
	assertEquals(1, path.stream().filter(w -> w.x() >> 4 == 12 && w.z() >> 4 == 10).count());
	assertTrue(length(path) > 400);
}

@Test
void viaPathHasNoSharpTurnAtTheVia() {
	List<Waypoint> path = path(RouteSearch.findVia(FakeTerrain.flat(), START, CardinalDir.EAST, 200, 160, END,
		CardinalDir.WEST, Set.of(), LIMITS, 1, new NodeBudget(Long.MAX_VALUE)));
	for (int i = 1; i < path.size() - 1; i++) {
		double ax = path.get(i).x() - path.get(i - 1).x();
		double az = path.get(i).z() - path.get(i - 1).z();
		double bx = path.get(i + 1).x() - path.get(i).x();
		double bz = path.get(i + 1).z() - path.get(i).z();
		assertTrue(ax * bx + az * bz > 0, "turn of 90 degrees or more at " + path.get(i));
	}
}

@Test
void emptyBudgetFailsWithTheBudgetReason() {
	assertEquals(new NotFound(RouteSearch.OUT_OF_BUDGET), RouteSearch.find(FakeTerrain.flat(), START,
		CardinalDir.EAST, END, CardinalDir.WEST, Set.of(), LIMITS, 1, new NodeBudget(10)));
}
```

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew test --tests "*RouteSearchTest"`
Expected: compile errors.

- [ ] **Step 3: Implement**

- `cellOf(node, out, runOutCells)` puts the first cell `runOutCells * CELL` blocks out. Every cell between the node and that cell must pass `passable`. If one does not, return `NotFound(NO_ROUTE)` with no search.
- `Search` takes an optional end heading. With no end heading, `isEnd` accepts any heading and adds no turn cost. `Search.run` also returns the heading of the last state, so `findVia` can start the second leg with it.
- `expand` calls `budget.spend()` once for each expanded entry. When it returns false, the search ends with `OUT_OF_BUDGET`.
- The search box (`minX` … `maxZ`) of a via leg covers that leg's own start and end, with the current margin rule.

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew test`
Expected: PASS, and all the current `RouteSearchTest` tests stay green.

- [ ] **Step 5: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/sim/rail/plan src/test/java/io/github/suhass3106/civilizations/sim/rail/plan
git commit -m "feat(rail): route search with run-outs, via legs and a node budget"
```

---

### Task 3: Line survey with retries, used by the planner

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/LineSurvey.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/rail/RailRoutePlanner.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/LineSurveyTest.java`

**Interfaces:**
- Consumes: `FailureKind`, `FitOutcome.Unfit.kind()` (Task 1), `RouteSearch.find` with run-out and budget, `RouteSearch.findVia`, `NodeBudget` (Task 2).
- Produces:
  - `static FitOutcome LineSurvey.survey(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut, Set<Long> closed, SearchLimits limits, int cantileverMinLength)`.
  - `static List<int[]> LineSurvey.candidates(Vec3d start, Vec3d end, double neededLength)` returns the via points `{x, z}` in the spec order: offsets `h`, `1.25 h`, `1.5 h`; for each offset, the positions 1/2, 1/3, 2/3; for each position, the left side, then the right side.
  - `static final int BUDGET_FACTOR = 4`.

The retry order is the algorithm of the spec. Keep it in this shape:

```text
outcome = try(runOut 1)
if fits: return it
bestRunOut = 1
if outcome.kind == CURVE_TOO_TIGHT:
    for runOut in 2, 3:
        outcome = try(runOut); if fits: return it
        if outcome.kind != CURVE_TOO_TIGHT: bestRunOut = runOut; break
if outcome.kind == TOO_STEEP:
    needed = trackToClimb(|end.y - start.y|) * 1.10
    best = none
    for via in candidates(start, end, needed), skipping ocean and closed cells:
        fitted = tryVia(via, bestRunOut)
        keep the fitted one with the lowest route cost
    if best: return best
return the last real failure (never OUT_OF_BUDGET when an earlier try gave TOO_STEEP or CURVE_TOO_TIGHT)
```

To choose between detours, do not use `RailOrders.cost`. Use the fitted length plus earthwork plus bridge length from `FitResult`, so that the plan package does not depend on `RailSettings`.

- [ ] **Step 1: Write the failing tests in `LineSurveyTest`**

```java
private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);

@Test
void fittingLineKeepsTheFirstRoute() {
	Vec3d start = new Vec3d(0.5, 64, 0.5);
	Vec3d end = new Vec3d(400.5, 64, 0.5);
	SearchResult found = RouteSearch.find(FakeTerrain.flat(), start, CardinalDir.EAST, end, CardinalDir.WEST,
		Set.of(), LIMITS);
	FitOutcome today = RailSplineFitter.attempt(start, CardinalDir.EAST, end, CardinalDir.WEST,
		((SearchResult.Found) found).path(), FakeTerrain.flat(), Set.of(), 16);
	assertEquals(today, LineSurvey.survey(FakeTerrain.flat(), start, CardinalDir.EAST, end, CardinalDir.WEST,
		Set.of(), LIMITS, 16));
}

@Test
void steepPairFitsWithADetour() {
	FakeTerrain ramp = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(40, x / 5)));
	Vec3d start = new Vec3d(0.5, 64, 0.5);
	Vec3d end = new Vec3d(200.5, 104, 0.5);
	FitOutcome outcome = LineSurvey.survey(ramp, start, CardinalDir.EAST, end, CardinalDir.WEST, Set.of(), LIMITS, 16);
	FitResult fit = assertInstanceOf(FitOutcome.Fitted.class, outcome).fit();
	assertTrue(fit.length() >= RailSplineFitter.trackToClimb(40));
}

@Test
void impossibleClimbFailsWithTheNeededLength() {
	SearchLimits shortLimits = new SearchLimits(200000, 300);
	FakeTerrain ramp = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(80, x / 2)));
	FitOutcome outcome = LineSurvey.survey(ramp, new Vec3d(0.5, 64, 0.5), CardinalDir.EAST,
		new Vec3d(160.5, 144, 0.5), CardinalDir.WEST, Set.of(), shortLimits, 16);
	FitOutcome.Unfit unfit = assertInstanceOf(FitOutcome.Unfit.class, outcome);
	assertEquals(FailureKind.TOO_STEEP, unfit.kind());
	assertTrue(unfit.reason().contains("needs"), unfit.reason());
}

@Test
void candidatesInOceanAreSkipped() {
	FakeTerrain ramp = new FakeTerrain((x, z) -> 64 + Math.max(0, Math.min(40, x / 5)), (x, z) -> z > 40,
		(x, z) -> false);
	FitOutcome outcome = LineSurvey.survey(ramp, new Vec3d(0.5, 64, 0.5), CardinalDir.EAST,
		new Vec3d(200.5, 104, 0.5), CardinalDir.WEST, Set.of(), LIMITS, 16);
	assertInstanceOf(FitOutcome.Fitted.class, outcome);
}

@Test
void budgetExhaustionKeepsTheSteepReason() {
	SearchLimits tiny = new SearchLimits(2000, 4096);
	FakeTerrain ramp = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(40, x / 5)));
	FitOutcome outcome = LineSurvey.survey(ramp, new Vec3d(0.5, 64, 0.5), CardinalDir.EAST,
		new Vec3d(200.5, 104, 0.5), CardinalDir.WEST, Set.of(), tiny, 16);
	if (outcome instanceof FitOutcome.Unfit unfit) {
		assertEquals(FailureKind.TOO_STEEP, unfit.kind());
	}
}

@Test
void candidatesAreEighteenInSpecOrder() {
	List<int[]> via = LineSurvey.candidates(new Vec3d(0, 64, 0), new Vec3d(200, 64, 0), 300);
	assertEquals(18, via.size());
	assertEquals(100, via.get(0)[0]);
	assertTrue(via.get(0)[1] < 0 && via.get(1)[1] > 0);
	assertEquals(Math.round(Math.sqrt(150.0 * 150 - 100 * 100)), Math.abs(via.get(0)[1]), 1);
}
```

"Left" is the left side when you look from `start` to `end`. For a line to the east, left is negative z (north).

`FitResult.length()` may not exist. If it does not, use the length of `new RailSpline(fit.segments())`.

Also write `stationsThatFaceAwayFitWithALongerRunOut`. Use the finding of Task 0 to build a pair of stations on flat ground where `RailSplineFitter.attempt` on the plain `RouteSearch.find` path gives `CURVE_TOO_TIGHT`, and `LineSurvey.survey` gives `Fitted`. Assert both. Start from `START` facing `WEST` and an end 160 blocks east facing `EAST`, and change the geometry until the first assertion holds.
- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew test --tests "*LineSurveyTest"`
Expected: compile error on `LineSurvey`.

- [ ] **Step 3: Implement `LineSurvey`, then make `RailRoutePlanner.compute` call `LineSurvey.survey` and map `Fitted` and `Unfit` to `Outcome` as today**

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew check` and `./gradlew runGameTest -PgameTestFilter=RailRoutePlannerGameTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/sim/rail/plan/LineSurvey.java src/main/java/io/github/suhass3106/civilizations/rail/RailRoutePlanner.java src/test/java/io/github/suhass3106/civilizations/sim/rail/plan/LineSurveyTest.java
git commit -m "feat(rail): retry steep and tight lines with detours and longer run-outs"
```

---

### Task 4: In-game check

**Files:**
- Modify: `docs/to-be-tested.md`

- [ ] **Step 1: Add the manual checks**

- A pair of stations on a hillside that failed "too steep" now gets a quote with a curved detour. Note how the detour looks.
- A pair of stations that face away from each other and failed "curve too tight" now gets a quote.
- Planning time of a hard line: the server does not lag, and the quote arrives within about 30 seconds.

- [ ] **Step 2: Commit**

```bash
git add -- docs/to-be-tested.md
git commit -m "docs: manual checks for rail route lengthening"
```
