# Railways 1: Core Math and Network State Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give the mod plain-Java vector and curve math and a saved rail network of nodes and edges.

**Architecture:** All types live in `sim/rail` and have no Minecraft imports. `RailSpline` measures a chain of cubic Bézier segments by arc length with a lookup table. `RouteChain` joins edges, in either direction, into one distance line. `RailNetwork` is a new field of `CivWorldState`, saved through a new `RailCodecs` class.

**Tech Stack:** Java 25, JUnit 6, Mojang `Codec` (only in `persist/`).

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md` ("Package boundaries", "Network", "Saved state").

## Global Constraints

- No comments in Java files. The Checkstyle comment ratchet must not increase.
- `sim/` has no `net.minecraft`, `com.mojang` or `net.fabricmc` imports (`CoreIsolationTest`).
- New saved fields use `optionalFieldOf` with a default. `StateCodecs.strict` fails the whole load on any error.
- `CivWorldState.copy`, `equals` and `hashCode` include the network.
- Indent with tabs.

## Review Focus

1. A save written before this plan has no `rail` field. It must load with an empty network. Test: `RailCodecsTest.oldSaveWithoutRailLoadsEmptyNetwork`.
2. A distance below 0 or above the length must clamp, not throw. Test: `RailSplineTest.sampleClampsOutsideTheCurve`.
3. A segment with all four points equal (zero length) must not give `NaN`. Test: `RailSplineTest.zeroLengthSegmentGivesNoNaN`.
4. `copy()` must be a deep copy. A change to the copy must not change the original. Test: `RailNetworkTest.copyIsIndependent`.
5. A reversed edge in a route must give the tangent in the travel direction. Test: `RouteChainTest.reversedEdgeTangentPointsInTravelDirection`.

---

### Task 1: Value types

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/Vec3d.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/CardinalDir.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/ChunkKey.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/ValueTypesTest.java`

**Interfaces:**
- Produces:
  - `record Vec3d(double x, double y, double z)` with `add(Vec3d)`, `subtract(Vec3d)`, `scale(double)`, `dot(Vec3d)`, `cross(Vec3d)`, `length()`, `horizontalLength()`, `normalize()` (returns `ZERO` for a zero vector), `lerp(Vec3d, double)`, constants `ZERO` and `UP`.
  - `enum CardinalDir { NORTH, EAST, SOUTH, WEST }` with `int dx()`, `int dz()`, `CardinalDir rotate(int quarterTurnsClockwise)`, `CardinalDir opposite()`, `Vec3d vector()`. NORTH is `-z`, EAST is `+x`. Clockwise: NORTH → EAST → SOUTH → WEST. This matches the rotation of `TemplateTransform`.
  - `record ChunkKey(int x, int z)` with `static ChunkKey ofBlock(int blockX, int blockZ)`, `long packed()`, `static ChunkKey unpack(long)`.

- [ ] **Step 1: Write the failing test**

```java
@Test void crossOfXAndUpIsMinusZ() { assertEquals(new Vec3d(0, 0, -1), new Vec3d(1, 0, 0).cross(Vec3d.UP)); }
@Test void normalizeOfZeroIsZero() { assertEquals(Vec3d.ZERO, Vec3d.ZERO.normalize()); }
@Test void eastTurnsToSouthClockwise() { assertEquals(CardinalDir.SOUTH, CardinalDir.EAST.rotate(1)); assertEquals(CardinalDir.WEST, CardinalDir.EAST.rotate(-2)); }
@Test void northVectorIsMinusZ() { assertEquals(new Vec3d(0, 0, -1), CardinalDir.NORTH.vector()); }
@Test void chunkOfNegativeBlock() { assertEquals(new ChunkKey(-1, 1), ChunkKey.ofBlock(-1, 17)); }
@Test void packedRoundTrip() { ChunkKey k = new ChunkKey(-123, 4567); assertEquals(k, ChunkKey.unpack(k.packed())); }
```

- [ ] **Step 2: Run the test and see it fail**

Run: `./gradlew test --tests '*ValueTypesTest'`
Expected: FAIL, the classes do not compile.

- [ ] **Step 3: Write the three types**

`ChunkKey.ofBlock` uses `blockX >> 4`. `packed()` puts `x` in the low 32 bits and `z` in the high 32 bits.

- [ ] **Step 4: Run the test and see it pass**

Run: `./gradlew test --tests '*ValueTypesTest' --tests '*CoreIsolationTest'`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/io/github/suhass3106/civilizations/sim/rail src/test/java/io/github/suhass3106/civilizations/sim/rail
git commit -m "feat(rail): vector, direction and chunk key types"
```

### Task 2: Bézier segments and the arc-length spline

**Files:**
- Create: `sim/rail/CubicBezier3D.java`, `sim/rail/RailSpline.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/RailSplineTest.java`

**Interfaces:**
- Consumes: `Vec3d`.
- Produces:
  - `record CubicBezier3D(Vec3d p0, Vec3d p1, Vec3d p2, Vec3d p3)` with `Vec3d point(double t)`, `Vec3d derivative(double t)`, `static CubicBezier3D line(Vec3d from, Vec3d to)` (control points at 1/3 and 2/3).
  - `final class RailSpline` with `RailSpline(List<CubicBezier3D> segments)`, `double length()`, `Vec3d sampleAt(double s)`, `Vec3d tangentAt(double s)` (unit vector), `List<CubicBezier3D> segments()`. `s` clamps to `[0, length()]`.
  - `static final int SAMPLES_PER_SEGMENT = 32`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void straightLineLength() { assertEquals(10.0, spline(line(0,0,0, 10,0,0)).length(), 1e-6); }
@Test void straightLineMidpoint() { assertEquals(5.0, spline(line(0,0,0, 10,0,0)).sampleAt(5).x(), 1e-6); }
@Test void tangentIsUnit() { assertEquals(1.0, curved().tangentAt(7.3).length(), 1e-9); }
@Test void arcLengthIsUniformOnACurve() {
	RailSpline s = curved();
	for (double d = 0; d + 1 < s.length(); d += 1) {
		assertEquals(1.0, s.sampleAt(d + 1).subtract(s.sampleAt(d)).length(), 0.01);
	}
}
@Test void sampleClampsOutsideTheCurve() { RailSpline s = curved(); assertEquals(s.sampleAt(0), s.sampleAt(-5)); assertEquals(s.sampleAt(s.length()), s.sampleAt(s.length() + 5)); }
@Test void twoSegmentsJoin() { /* segment A ends where B starts; sampleAt(lengthA) equals that point within 1e-6 */ }
@Test void zeroLengthSegmentGivesNoNaN() { RailSpline s = spline(line(1,2,3, 1,2,3)); assertFalse(Double.isNaN(s.tangentAt(0).x())); }
```

`curved()` is a quarter circle of radius 30 from `(0,0,0)` to `(30,0,30)`, made with control points at `0.5523 * 30`.

- [ ] **Step 2: Run the tests and see them fail**

Run: `./gradlew test --tests '*RailSplineTest'`
Expected: FAIL, the classes do not compile.

- [ ] **Step 3: Write `CubicBezier3D` and `RailSpline`**

Build a cumulative arc-length table with 32 samples for each segment. `sampleAt` does a binary search in the table, then interpolates `t` linearly in the sample interval. `tangentAt` normalizes `derivative(t)`. For a zero derivative, it returns the tangent of the nearest non-zero sample, or `(1, 0, 0)` if none exists.

- [ ] **Step 4: Run the tests and see them pass**

Run: `./gradlew test --tests '*RailSplineTest'`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): cubic Bezier segments and arc-length spline"
```

### Task 3: Route chain across edges

**Files:**
- Create: `sim/rail/DirectedEdge.java`, `sim/rail/RouteChain.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/RouteChainTest.java`

**Interfaces:**
- Consumes: `RailSpline`.
- Produces:
  - `record DirectedEdge(int edgeId, boolean reversed)`.
  - `final class RouteChain` with `RouteChain(List<RailSpline> splines, List<Boolean> reversed)`, `double length()`, `Vec3d sampleAt(double s)`, `Vec3d tangentAt(double s)`, `int partAt(double s)` (index of the part that holds `s`), `double startOf(int part)`.
  - A reversed part runs from the end of its spline to its start. Its tangent is the negated spline tangent.

- [ ] **Step 1: Write the failing tests**

```java
@Test void lengthIsTheSum() { assertEquals(30.0, chain(line10, false, line20, false).length(), 1e-6); }
@Test void sampleCrossesTheBoundary() { assertEquals(12.0, chain(lineX0to10, false, lineX10to30, false).sampleAt(12).x(), 1e-6); }
@Test void reversedEdgeStartsAtItsEnd() { assertEquals(10.0, chain(lineX0to10, true).sampleAt(0).x(), 1e-6); }
@Test void reversedEdgeTangentPointsInTravelDirection() { assertEquals(-1.0, chain(lineX0to10, true).tangentAt(3).x(), 1e-9); }
@Test void partAtBoundaryBelongsToTheNextPart() { assertEquals(1, chain(line10, false, line20, false).partAt(10.0)); }
```

- [ ] **Step 2: Run the tests and see them fail**

Run: `./gradlew test --tests '*RouteChainTest'`
Expected: FAIL.

- [ ] **Step 3: Write `DirectedEdge` and `RouteChain`**

Keep a cumulative start distance for each part. For a reversed part, the local distance is `spline.length() - (s - start)`.

- [ ] **Step 4: Run the tests and see them pass**

Run: `./gradlew test --tests '*RouteChainTest'`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): route chain across directed edges"
```

### Task 4: Network state

**Files:**
- Create: `sim/rail/EdgeKind.java`, `sim/rail/EdgeStatus.java`, `sim/rail/ChunkSpan.java`, `sim/rail/RailNode.java`, `sim/rail/RailEdge.java`, `sim/rail/RailNetwork.java`
- Modify: `sim/CivWorldState.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/RailNetworkTest.java`, `src/test/java/io/github/suhass3106/civilizations/sim/StateEqualityTest.java`

**Interfaces:**
- Consumes: `Vec3d`, `CardinalDir`, `ChunkKey`, `CubicBezier3D`, `RailSpline`, `Pos`.
- Produces:
  - `enum EdgeKind { MAIN, THROAT }`.
  - `enum EdgeStatus { PLANNING, BUILDING, BLOCKED, ACTIVE, FAILED }`.
  - `record ChunkSpan(ChunkKey chunk, double sMin, double sMax)`.
  - `record RailNode(int id, Vec3d position, CardinalDir outward, int villageId, int stationBuildingId)` with `static final int NO_STATION = -1` and `RailNode withoutStation()`.
  - `final class RailEdge` with public fields, following the style of `Village`:
    - `final int id`, `final EdgeKind kind`, `final int fromNode`, `final int toNode`;
    - `int ownerVillageId` (`-1` for no owner);
    - `final List<CubicBezier3D> segments`;
    - `EdgeStatus status`, `double builtDistance`;
    - `final List<ChunkSpan> chunkIndex`;
    - `final Map<Integer, Double> stampedTo` (a `TreeMap` keyed by `chunkIndex` entry index);
    - `Pos blockedAt` (nullable);
    - `int stationVillageId`, `int stationBuildingId`, `int stationLevel`, `int platformTrack` (all `-1` for a main edge);
    - `RailSpline spline()` (built when needed, not part of `equals`);
    - `double length()`, `RailEdge copy()`, `equals`, `hashCode`.
  - `final class RailNetwork` with `final List<RailNode> nodes`, `final List<RailEdge> edges`, `final Map<Integer, Set<Pos>> reservedByNode`, `final List<RailEdge> retiredThroats`, `int nextId = 1`, `int newId()`, `Optional<RailNode> node(int)`, `Optional<RailEdge> edge(int)`, `void replaceNode(RailNode)`, `RailNetwork copy()`, `equals`, `hashCode`.
  - `CivWorldState`: `public RailNetwork rail = new RailNetwork();`, included in `copy`, `equals` and `hashCode`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void newIdsIncrease() { RailNetwork n = new RailNetwork(); assertEquals(1, n.newId()); assertEquals(2, n.newId()); }
@Test void copyIsEqual() { RailNetwork n = sample(); assertEquals(n, n.copy()); }
@Test void copyIsIndependent() { RailNetwork n = sample(); RailNetwork c = n.copy(); c.edges.get(0).builtDistance = 99; c.edges.get(0).stampedTo.put(0, 5.0); assertNotEquals(n, c); }
@Test void replaceNodeKeepsOrder() { /* replace node 1 with withoutStation(); nodes.get(0).stationBuildingId() == NO_STATION */ }
@Test void edgeLengthComesFromSegments() { assertEquals(10.0, sampleEdgeWithLine10().length(), 1e-6); }
```

In `StateEqualityTest`, add a case: two states that differ only in `rail.nextId` are not equal, and `state.copy()` equals `state` when the network has one node and one edge.

- [ ] **Step 2: Run the tests and see them fail**

Run: `./gradlew test --tests '*RailNetworkTest' --tests '*StateEqualityTest'`
Expected: FAIL.

- [ ] **Step 3: Write the types and change `CivWorldState`**

- [ ] **Step 4: Run the tests and see them pass**

Run: `./gradlew test --tests '*RailNetworkTest' --tests '*StateEqualityTest' --tests '*CoreIsolationTest'`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): rail network state in the world state"
```

### Task 5: Save and load

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/persist/RailCodecs.java`
- Modify: `persist/StateCodecs.java` (the `STATE_RECORD` group)
- Test: `src/test/java/io/github/suhass3106/civilizations/persist/RailCodecsTest.java`, `persist/SaveFileTest.java`

**Interfaces:**
- Consumes: all types from Task 4.
- Produces: `RailCodecs.VEC3D`, `CUBIC`, `CHUNK_SPAN`, `NODE`, `EDGE`, `NETWORK` (all `Codec`). `StateCodecs.STATE_RECORD` reads `rail` with `RailCodecs.NETWORK.optionalFieldOf("rail")` and uses `orElseGet(RailNetwork::new)`. Do not pass one shared `new RailNetwork()` as the default, because it is mutable.

Field rules:
- Enums use the same lower-case name codec as `StateCodecs.enumCodec`. Make that method package-visible and use it.
- `stampedTo` saves as a list of `{entry, s}` pairs, because a map key must be a string in JSON.
- `blockedAt` uses `optionalFieldOf`.
- All fields except `id`, `kind`, `fromNode` and `toNode` use `optionalFieldOf` with a default.
- `CivWorldState.SCHEMA_VERSION` does not change.

- [ ] **Step 1: Write the failing tests**

```java
@Test void networkRoundTripsInJson() { RailNetwork n = RailNetworkTest.sample(); assertEquals(n, decode(JsonOps.INSTANCE, encode(JsonOps.INSTANCE, n))); }
@Test void networkRoundTripsInNbt() { /* same with NbtOps.INSTANCE */ }
@Test void oldSaveWithoutRailLoadsEmptyNetwork() { CivWorldState s = StateCodecs.STATE.parse(JsonOps.INSTANCE, jsonOfStateWithoutRail()).getOrThrow(); assertTrue(s.rail.nodes.isEmpty()); assertEquals(1, s.rail.nextId); }
@Test void twoDefaultStatesDoNotShareANetwork() { CivWorldState a = parseEmpty(); CivWorldState b = parseEmpty(); a.rail.newId(); assertEquals(1, b.rail.nextId); }
```

In `SaveFileTest`, add a node and a `BUILDING` edge with one `stampedTo` entry to the state that the test saves and loads.

- [ ] **Step 2: Run the tests and see them fail**

Run: `./gradlew test --tests '*RailCodecsTest' --tests '*SaveFileTest'`
Expected: FAIL.

- [ ] **Step 3: Write `RailCodecs` and add the field to `STATE_RECORD`**

- [ ] **Step 4: Run all unit tests**

Run: `./gradlew test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): save and load the rail network"
```
