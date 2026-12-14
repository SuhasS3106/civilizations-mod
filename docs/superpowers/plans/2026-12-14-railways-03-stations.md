# Railways 3: Stations, Junction Nodes and Throat Edges Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Each train station gets two fixed junction nodes, throat edges to its platform tracks, and a reserved throat area. An upgrade never moves a node.

**Architecture:** `TemplateLoader` finds the track ports of each template with the pure function `TrackPorts.find`. The pure class `StationGeometry` turns ports into world ports, junction nodes, throat curves and reserved columns. The world class `StationRail` reconciles the network with the station buildings every 20 ticks.

**Tech Stack:** Java 25, JUnit 6, Minecraft 26.2, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md` ("Network", "Stations and junction points").

## Global Constraints

- No comments in Java files. `sim/` has no Minecraft imports.
- A node is 40 blocks past the end of the level 5 tracks, on the track axis, at the centre of the level 5 group of tracks.
- The mod calculates the nodes once and saves them. An upgrade never moves a node.
- `StationPorts` adds `building.origin()` only. It never rotates a second time.
- The template id comes from the level definition, as in `PlacementService.blocksOf`.
- A throat edge costs no labour. Its built distance is its length when it is made.
- At an upgrade, the old throat edges go to `RailNetwork.retiredThroats`. Plan 5 removes their `rail_bed` blocks.
- When a station is demolished, its throat edges go to `retiredThroats`, and its nodes keep their position with `NO_STATION`.

## Review Focus

1. A template with a rail that does not reach the edge of the footprint (a dead-end siding) has no port at that end. Test: `TrackPortsTest.innerRailEndIsNotAPort`.
2. A station placed with rotation 1, 2 or 3 must have nodes on its rotated track axis. Test: `StationGeometryTest.nodesFollowRotation`.
3. Two stations with the same building id in different villages must not share nodes. Test: `StationRailGameTest.sameBuildingIdInTwoVillages`.
4. Running the reconciler twice must change nothing the second time. Test: `StationRailGameTest.reconcileIsIdempotent`.
5. A curved ascending rail (`ascending_east`) in a template is not a port. Test: `TrackPortsTest.ascendingRailIsNotAPort`.

---

### Task 1: Track ports in templates

**Files:**
- Create: `sim/rail/TrackPort.java`, `sim/rail/TrackPorts.java`
- Modify: `sim/construction/Template.java`, `construction/TemplateLoader.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/TrackPortsTest.java`, `src/gametest/java/io/github/suhass3106/civilizations/construction/TemplateGameTest.java`

**Interfaces:**
- Consumes: `Pos`, `CardinalDir` (plan 1).
- Produces:
  - `record TrackPort(Pos localPos, CardinalDir outward, int trackIndex)`.
  - `static List<TrackPort> TrackPorts.find(Map<Pos, String> blocks, Set<Pos> footprint)`.
  - `Template` gets a sixth component `List<TrackPort> trackPorts`, and keeps a five-argument constructor that passes `List.of()`. `Template.at(origin)` does not use ports.

Rules for `find`:
- It reads only cells with `y == 1` whose block string starts with `minecraft:rail[` or `minecraft:powered_rail[`, and whose `shape` is `east_west` or `north_south`.
- `blocks` and `footprint` are already rotated, so the result is already rotated. This gives the same result as finding the ports before the rotation and then rotating them.
- A cell is a port in direction `d` when the next cell along `d` is not in `footprint` (compare the column `(x, 0, z)`).
- `trackIndex`: the ports are grouped by their coordinate across the track (z for `east_west`). The groups are sorted ascending. Both ends of one track get the same index.
- The result is sorted by `trackIndex`, then by `outward`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void levelOneStationHasTwoPorts() { /* rails x 0..16 at y=1 z=2, footprint 17x13 */ assertEquals(List.of(new TrackPort(new Pos(16,1,2), EAST, 0), new TrackPort(new Pos(0,1,2), WEST, 0)), find(...)); }
@Test void twoTracksGetTwoIndices() { /* rows z=2 and z=7 */ assertEquals(Set.of(0, 1), indices); }
@Test void northSouthRailsGiveNorthAndSouthPorts() { /* rotated data */ }
@Test void innerRailEndIsNotAPort() { /* rail x 3..10 inside footprint 17 wide: empty */ }
@Test void ascendingRailIsNotAPort() { /* shape=ascending_east at the edge: empty */ }
```

In `TemplateGameTest`, add `stationPortsMatchTrackCounts`: levels 1 to 5 of `civilizations:train_station` have 2, 2, 4, 6 and 10 ports. With rotation 1, every port of level 1 faces NORTH or SOUTH.

- [ ] **Step 2: Run the tests and see them fail**

Run: `./gradlew test --tests '*TrackPortsTest'`
Expected: FAIL.

- [ ] **Step 3: Write `TrackPort` and `TrackPorts`, add the component to `Template`, and call `find` at the end of `TemplateLoader.convert`**

- [ ] **Step 4: Run the tests and see them pass**

Run: `./gradlew test --tests '*TrackPortsTest' --tests '*TemplateTest' --tests '*CoreIsolationTest'`, then `./gradlew runGameTest -PgameTestFilter=TemplateGameTest` in the background.
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): find track ports in station templates"
```

### Task 2: Station geometry

**Files:**
- Create: `sim/rail/WorldPort.java`, `sim/rail/JunctionSpec.java`, `sim/rail/StationGeometry.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/StationGeometryTest.java`

**Interfaces:**
- Consumes: `TrackPort`, `Vec3d`, `CubicBezier3D`, `RailSpline`, `Pos`.
- Produces:
  - `record WorldPort(Vec3d position, CardinalDir outward, int trackIndex)`. The position is the centre of the rail cell: `(x + 0.5, y, z + 0.5)`.
  - `record JunctionSpec(Vec3d position, CardinalDir outward)`.
  - `StationGeometry.THROAT_LENGTH = 40`.
  - `static List<WorldPort> worldPorts(List<TrackPort> ports, Pos origin)`.
  - `static List<JunctionSpec> junctions(List<WorldPort> level5Ports)`. It returns two specs, one for each outward direction, sorted by `outward`.
  - `static List<CubicBezier3D> throatSegments(WorldPort end, WorldPort otherEnd, JunctionSpec node)`.
  - `static Set<Pos> reservedColumns(List<WorldPort> level5Ports, JunctionSpec node)`.

Rules:
- Junction position: along the axis, the end coordinate of the level 5 ports on that side plus 40. Across the axis, the middle of the smallest and the largest port coordinate. `y` = the `y` of the ports.
- Throat segments, from the node into the station:
  1. An S-curve from the node to the port end. `p1 = p0 - outward * 40/3`, `p2 = p3 + outward * 40/3`.
  2. A straight line from the port end to the middle point of `end` and `otherEnd`. The stop point of a train is the end of this segment.
- Reserved columns: all columns between the port line and the node, inclusive. Across the axis, from the smallest port coordinate − 2 to the largest + 2.

- [ ] **Step 1: Write the failing tests**

```java
@Test void nodeIsFortyPastTheTrackEnd() { /* level-5-like ports, east end x=52 at origin 0: node x = 52.5 + 40 */ }
@Test void nodeIsCentredOnTheTrackGroup() { /* ports z 8..29: node z == (8.5 + 29.5) / 2 */ }
@Test void nodesFollowRotation() { /* ports facing NORTH/SOUTH: the nodes differ only in z */ }
@Test void throatStartsAtTheNodeAndEndsAtThePlatformMiddle() { /* spline.sampleAt(0) == node, sampleAt(length) == middle */ }
@Test void throatLeavesTheNodeAlongTheAxis() { /* tangentAt(0) == outward.opposite().vector() within 1e-6 */ }
@Test void throatIsSmoothAtTheJoint() { /* tangent just before and just after the port end differ by less than 1e-3 */ }
@Test void outerThroatCurveRadiusIsAtLeast24() { /* offset 10.5 over 40: minimum radius over samples every 0.5 >= 24 */ }
@Test void reservedColumnsCoverTheGap() { /* contains node column and port column; not a column 3 past the outer track */ }
```

`outerThroatCurveRadiusIsAtLeast24` is the first test that the spec asks for. If it fails, do not change the test. Stop and report the measured radius. A longer throat is a spec decision.

- [ ] **Step 2: Run the tests and see them fail**

Run: `./gradlew test --tests '*StationGeometryTest'`
Expected: FAIL.

- [ ] **Step 3: Write the three types**

The radius of three sample points is `|a||b||c| / (2 |a × b|)`, with `a`, `b` and `c` the sides of the triangle. Put this in `StationGeometry` as `static double minRadius(RailSpline spline, double step)`. Plan 4 uses it again.

- [ ] **Step 4: Run the tests and see them pass**

Run: `./gradlew test --tests '*StationGeometryTest'`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): station junction and throat geometry"
```

### Task 3: Reconcile stations with the network

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/rail/StationPorts.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/rail/StationRail.java`
- Modify: `CivilizationsMod.java` (call `StationRail.register()`)
- Test: `src/gametest/java/io/github/suhass3106/civilizations/rail/StationRailGameTest.java`

**Interfaces:**
- Consumes: `StationGeometry`, `RailNetwork`, `RailEdge`, `RailNode`, `Templates`, `BuildingDefinitions`.
- Produces:
  - `StationPorts.STATION = "civilizations:train_station"`.
  - `static List<WorldPort> StationPorts.ports(CivServer civ, Building building, int level)`. It uses the template of `level`.
  - `static void StationRail.reconcile(CivServer civ)`.
  - `static void StationRail.register()`: `END_SERVER_TICK`, every 20 ticks, calls `reconcile` and `civ.markDirty()` when it changed the network.
  - `static List<RailEdge> StationRail.throatEdges(RailNetwork network, int villageId, int buildingId)`.

Rules of `reconcile`, for each ruled village and each building with `definitionId == STATION`, sorted by village id and building id:
1. If no node has this `(villageId, stationBuildingId)`, make two nodes from `junctions(ports(civ, building, 5))`, and store `reservedColumns` in `reservedByNode`.
2. If the throat edges of the station do not have `stationLevel == building.level()`, move them to `retiredThroats`. Then make one throat edge for each port of the current level: kind `THROAT`, status `BUILDING`, `builtDistance = length`, `platformTrack = trackIndex`, `stationVillageId`, `stationBuildingId`, `stationLevel`. Its `fromNode` is the node on the side of the port, and `toNode` is the same node. A throat edge runs from its node into the station.

For each node with a station whose building no longer exists in its village: move its throat edges to `retiredThroats`, replace the node with `withoutStation()`, and remove its `reservedByNode` entry.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void levelOneStationGetsTwoNodesAndTwoThroats(GameTestHelper h) { }
@GameTest public void upgradeKeepsNodesAndReplacesThroats(GameTestHelper h) { /* level 1 → 3: node positions equal, 4 throat edges at level 3, 2 retired */ }
@GameTest public void demolishedStationLeavesNodesWithoutStation(GameTestHelper h) { }
@GameTest public void reconcileIsIdempotent(GameTestHelper h) { /* second call: network equals a copy taken after the first */ }
@GameTest public void sameBuildingIdInTwoVillages(GameTestHelper h) { /* 4 nodes, each pair has its own villageId */ }
```

Make the villages and the station buildings directly in the state, with the helpers in `TestVillages` and `Fixture`. The reconciler needs no built blocks.

- [ ] **Step 2: Run the game tests and see them fail**

Run: `./gradlew runGameTest -PgameTestFilter=StationRailGameTest`
Expected: FAIL.

- [ ] **Step 3: Write `StationPorts` and `StationRail`**

- [ ] **Step 4: Run the game tests and see them pass**

Run: `./gradlew runGameTest -PgameTestFilter=StationRailGameTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): reconcile station nodes and throat edges"
```

### Task 4: Reserved throat area in placement

**Files:**
- Create: `sim/rail/RailReservations.java`
- Modify: `sim/placement/PlacementValidator.java` (new `Invalid.RAIL_RESERVED`)
- Modify: `construction/PlacementService.java`, `sim/growth/SiteSearch.java` (or its caller in `GrowthService`)
- Modify: `construction/PlacementService.describe` and `en_us.json` (text for the new reason)
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/RailReservationsTest.java`

**Interfaces:**
- Produces: `static boolean RailReservations.blocked(RailNetwork network, Set<Pos> footprint, int villageId, int buildingId)`. It is true when a footprint column is in a reserved set of a node that does not belong to `(villageId, buildingId)`. A station upgrade passes its own ids, so its own reserve never blocks it.

- [ ] **Step 1: Write the failing tests**

```java
@Test void footprintInAReserveIsBlocked() { }
@Test void ownStationIsNotBlockedByItsReserve() { }
@Test void footprintBesideTheReserveIsFree() { }
```

- [ ] **Step 2: Run the tests and see them fail**

Run: `./gradlew test --tests '*RailReservationsTest'`
Expected: FAIL.

- [ ] **Step 3: Write `RailReservations` and call it**

`PlacementService.evaluate` adds `RAIL_RESERVED` to the problems. The growth site search skips a site that `blocked` refuses. Text: "Too close to the tracks of a train station."

- [ ] **Step 4: Run the tests and see them pass**

Run: `./gradlew test`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): keep the station throat area free"
```

### Task 5: ADR

**Files:**
- Create: `docs/adr/0027-fixed-junction-nodes-and-throat-edges.md`

- [ ] **Step 1: Write the ADR**

Context: a station upgrade moves the tracks and widens the footprint from 17 to 53. Decision: two fixed nodes from the level 5 template, 40 blocks past the track ends, calculated once. The station owns the throat edges and replaces them at an upgrade. The reconciler runs every 20 ticks and is idempotent. Consequences: main edges never change at an upgrade. The throat area is reserved and blocks placement.

- [ ] **Step 2: Commit**

```bash
git add docs/adr/0027-fixed-junction-nodes-and-throat-edges.md
git commit -m "docs(adr): fixed junction nodes and throat edges"
```
