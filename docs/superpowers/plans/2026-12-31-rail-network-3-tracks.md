# Rail network, step 3: lines with more tracks

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. The author wants native work: no agents. Do not stop between tasks.

**Goal:** A line has 1 to 5 tracks, wide level bridges and tunnels, passing places, junctions and safe crossings, and each track has its own place at the gate of a station.

**Architecture:** `RailEdge` stays the line. It gets a number of tracks and a side. A **lane** is one curve of an edge: a track of a line, or the curve from one gate place to one platform. `RailEdge.spline(lane)` is the only owner of these curves. `DirectedEdge` and `Section` get a lane, so the traffic rules of step 2 work for each track without a new rule.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-31-rail-network-design.md`, sections 5, 6 and 15.2.

## Global Constraints

- `sim` imports no Minecraft class. No comments in code. Documents are in Simplified Technical English.
- Before each new helper: look in `docs/owners.md`, then search the code for the calls that the helper makes. Never add a line to a list in `config/architecture/`.
- An old save must load. An old line has 1 track, starts at gate place 2 (the middle) at both ends, and does not move.
- Tracks are 4 blocks apart. The bed is `4 * (tracks - 1) + 5` blocks wide. A bridge is `7 + 4 * (tracks - 1)` blocks wide.
- Curve radius: at least 48 blocks on each track with 2 or more tracks, at least 24 with one track.
- Most tracks of a line: the smaller of its two stations: 1, 1, 2, 3, 5 for levels 1 to 5.
- Track 1 does not move in an upgrade. All new tracks go to the same side.
- A bridge is straight and level, for 1 to 5 tracks.
- Passing place: after approximately each 800 blocks, for a train of up to 160 blocks, slope at most 3 %, radius at least 48, not on a bridge or in a tunnel, up to 200 blocks from the best place.
- Junction: slope at most 3 %, not on a bridge or in a tunnel.
- Flat crossing: the same height, an angle of 45° or more. One train at a time.

## Review Focus

- An old save with a train on the way: the train continues, and its sections stay held.
- A line at a gate where a different line already uses the places that the upgrade needs: the quote says so.
- An upgrade while a train is on track 1: the train continues.
- A player cancels an upgrade: the line stays open with its old number of tracks.
- A chest or a house in the way of the second track only: the upgrade is blocked, and the old track stays open.

## Facts about the present code

- One node for each side of a station, 40 blocks in front of it (`StationGeometry.THROAT_LENGTH`). `StationRail.ensureThroats` makes one `THROAT` edge for each port. Its segments are an S-curve from the node and a straight line to the middle of the platform. `RailRules.platformLength` uses the last segment.
- `RailEdge.spline()` keeps one `RailSpline`. `RailColumns.of` finds the nearest sample of the centre curve for each block column. `Column.offset` is the sideways distance, positive to the right (`ChunkIndex.right`).
- `RailVoxelizer.Plan.column` compares `abs(offset)` with `RailColumns.HALF_WIDTH` (2.5) and `WALL_REACH` (3.5). `CantileverBridge.pieces` gets the sideways place `w` from `BridgeSpan.crossCoord`.
- `BridgeSpan` with the style `CANTILEVER` is straight on an axis. Other bridges can be curved now.
- `RailRoutePlanner.compute` calls `LineSurvey.survey` with closed chunks (`RailClosedCells`). `RailOrders.cost` gives the price. The planner does not know the old lines.
- `RailEdge.stampedTo` says for each chunk how far the bed is built. `RailConstructionService` builds in chunks.
- `RailCodecs`: a group has at most 16 fields, thus the `EDGE_CORE` part.
- `RailTraffic.clearance` reads `comesToward`, the first section, and a free track at the end. `RailTraffic.entry` gives the first section of a leg.

---

### Task 1: The curve of a lane

**Files:** `sim/rail/RailSpline`, `sim/rail/RailEdge`, `sim/rail/Section`, `sim/rail/DirectedEdge`, `persist/RailCodecs`. Tests: `RailSplineTest`, `LaneTest`, `RailCodecsTest`.

**Interfaces:**
- `RailSpline.beside(double right)`: the curve that is `right` blocks to the right, at the same height.
- `RailEdge.tracks` (1), `RailEdge.side` (+1 = right), `RailEdge.TRACK_GAP` = 4, `RailEdge.spline(int lane)`, `RailEdge.length(int lane)`, `RailEdge.bed()` returns `Bed(left, right)`: the sideways limits of the bed.
- `DirectedEdge(edgeId, reversed, lane)`, `Section(edgeId, lane, index)`. In a save, a missing lane is 0.

- [ ] Test: two lanes stay 4 blocks apart (difference less than 0.05) in a curve with a radius of 48, for 5 lanes. Two car shapes on adjacent lanes never touch.
- [ ] Test: lane 0 is the centre curve, with `tracks` 1 and with `tracks` 5.
- [ ] Test: an old save loads with lane 0. A save and a load keep tracks, side and lanes.
- [ ] Commit: `feat(rail): a line can have more than one curve`

### Task 2: Gates with 5 places

**Files:** new `sim/rail/Gate`, `sim/rail/StationGeometry`, `rail/StationRail`, `sim/rail/RailEdge` (`fromPlace`, `toPlace`), `sim/rail/train/RailTraffic`, `sim/rail/train/TrainDispatch`. Tests: `GateTest`, `RailTrafficTest`, `StationRailGameTest`.

**Interfaces:**
- `Gate.PLACES` = 5, `Gate.MIDDLE` = 2, `Gate.position(RailNode, int place)`: places are numbered to the right, seen in the direction `outward`.
- `Gate.placeAtStart(RailEdge, int lane)` = `fromPlace + side * lane`; `Gate.placeAtEnd(RailEdge, int lane)` = `toPlace - side * lane`.
- `Gate.freePlaces(RailNetwork, int nodeId)`: the places that no line uses.
- `Gate.crosses(placeA, trackA, placeB, trackB)`: the two curves meet in front of the station.
- The lane of a `THROAT` edge is the gate place. Only the curves of used places are built and drawn.

**Decisions:**
- The places have the numbers -2 to 2, and 0 is the middle. A missing number in an old save is then correct for a line and for a throat. This replaces the numbers 0 to 4 in this plan.
- Each place has a curve to each station track. The gate itself is the crossover, so there are no crossovers in front of it. The radius is 14.4 blocks for the largest change (18.5 blocks sideways in the 40 blocks of the gate, from an outer place to the opposite outer track of level 5). A gate must not move, so a radius of 48 is not possible there.
- A new line gets its places from `Gate.choose`: first the places with room for two tracks at the two gates, then the places that are far from the used places, then the places with the most room. The first line of a gate gets -2 and 2. A gate with five used places refuses a line. A failed or abandoned line gives its place free, but its bed at the station stays.
- The planner and the plan command start and end at the place, not at the node.
- The land that a station reserves (rows 6 to 31 of level 5) already holds the beds of all five places. It does not change.
- `RailEdge.spline(place)` of a throat finds its direction from its own curve. `StationRail` gives it no side.
- A way in front of a station (`Section.way`) is held like a section: the code that holds, releases and saves sections does all the work. A train takes the way before it leaves its platform. `RailNetwork.mayTake` refuses a way that crosses a way of a different train. This replaces the rule in `RailTraffic.clearance`.
- The nose of a docked train stands on the curve, because a locomotive is 17 blocks long. A docked train does not hold the way. Else, one docked train would close the station.
- `TrainState.exitPlace` keeps the place that a docked train faces. `RailNetwork.curves` gives the used curves of an edge.
- Task 1 made the curves (`e185ab7c`). The lane in `DirectedEdge` and `Section` comes in this task, because `TrainDispatch.append` and `dockedParts` learn the place here. Each caller gives its lane. There is no short constructor.
- The two throats of a platform stay one reserved track, whatever the gate place is. Thus `Section` of a `THROAT` always has lane 0. Only `DirectedEdge` has the place.
- The coaches of a docked train are in the middle of the platform. Only the locomotive is on the S-curve in front of it. `dockedParts` takes the place from the preferred lane of `RailTraffic.nextLeg`. Without a next leg it is `Gate.MIDDLE`.
- `RailEdge.spline(lane)` of a `THROAT` starts at `Gate.position(node, lane)`. The edge does not know its node, so `StationRail` gives the edge its side (`outward`), and the curve moves its first point sideways.
- `TrainDispatch.chain` uses `edge.spline(part.lane())`.
- Two trains in front of one gate: `Gate.crosses` compares the order of the places with the order of the station tracks. The rule is a part of `RailTraffic.clearance` and of `TrainSections.take`, for all trains whose body or way is on a throat of that node.

- [ ] Test: each place gives a curve to each platform track with a radius of at least 24.
- [ ] Test: two lines at one gate never use the same place. A train that crosses the way of a different train in front of the gate waits.
- [ ] Test: a new line starts at the outer place (0 or 4), so that it can grow to 5 tracks. An old line stays at place 2.
- [ ] Commit: `feat(rail): a gate has a place for each track`

### Task 3: Station tracks 4 blocks apart

**Files:** the templates of the train station, levels 4 and 5, and their builder. Tests: the template tests, `TrackPortsTest`.

- [ ] Find how the templates are made (`docs/` and `src/main` tools). Change the distance in the source of the model, not in the output.
- [ ] Test: each pair of adjacent station tracks is at least 4 blocks apart, for each level.
- [ ] Render the two models with headless Blender, two perspective views, no top view. Add them to `docs/to-be-tested.md` for the approval of the author.
- [ ] Commit: `feat(rail): trains side by side in a station do not touch`

**Decisions:**
- The size, the roof, the hall, the entrance and the gate of the two models do not change. Thus an old station and an old line stay correct.
- Level 5 has its tracks in the rows 8, 12, 21, 25 and 29 (before: 8, 11, 23, 26 and 29). The middle platform is 6 blocks wide (before: 9). The outer tracks do not move, so the curves at the gate stay as wide as before.
- Level 4 has its tracks in the rows 6, 10 and 14 (before: 8, 11 and 14). The platform behind the tracks is 5 blocks wide (before: 7). A move to the other side makes the curve to the gate too tight.

### Task 4: Trains on more tracks

**Files:** `sim/rail/RailPaths`, `sim/rail/train/RailTraffic`, `Timetable`, `TrainDispatch`, `TrainSections`, `Signals`, `CraftSections`, `sim/rail/RailTrack`. Tests: `RailTrafficTest`, `TrafficStormTest`, `SignalsTest`.

**Interfaces:** `RailTraffic.lanes(RailEdge, boolean reversed)`: the lanes for this direction, the best one first. With 2 or more tracks, trains keep to the right. The other lanes come after them, and a train uses them only if its own lanes are closed. With an odd number, the middle track is for both directions.

- [ ] Test: two trains go toward each other on a double line at the same time.
- [ ] Test: the storm has lines with 1 to 5 tracks, and each train arrives again and again.
- [ ] Test: signals stand beside the outer tracks, not between the tracks.
- [ ] Commit: `feat(rail): trains keep to the right on a line with more tracks`

**Decisions:**
- `RailEdge.lanesToKeepRight(reversed)` gives the tracks of a direction, the outer one first. `Signals` and `RailTraffic` use it.
- A track is closed for trains while a craft (the armoured train of a player) holds a section of it. Then a train uses each open track.
- A lamp of an inner track stands beside the outer track too, one block farther out for each track. Thus no post is between two tracks.
- A list of stops is refused if no line goes from the train to its next stop. The storm test found trains that waited forever because of such a list.

### Task 5: The wide bed, tunnel and bridge

**Files:** `sim/rail/build/RailColumns`, `RailVoxelizer`, `CantileverBridge`, `BridgePier`, `ChunkIndex`, `sim/rail/BridgeSpan`, the track renderer. Tests: `RailVoxelizerTest`, `CantileverBridgeTest`.

**Interfaces:** `Column.outside`: the distance from the bed, 0 on the bed. It replaces each comparison with `HALF_WIDTH`. `BridgeSpan.width`.

- [ ] Test: with one track, each block of the old output stays the same (compare the full result of a line with cutting, bank, bridge and tunnel).
- [ ] Test: the bed, the opening of a tunnel and the deck have the correct width for 1 to 5 tracks. No block is in the clearance of a train on any track.
- [ ] Commit: `feat(rail): wide beds, tunnels and bridges`

**Decisions:**
- Between two tracks of a wide bridge is a strip of brick. The girders are only on the outer sides.
- Each track decides by its own ground if it has a tunnel, a bridge or a bank.

### Task 6: Straight and level bridges

**Files:** `sim/rail/plan/BridgeRuns`, `RailSplineFitter`, `LineSurvey`. Tests: `BridgeRunsTest`, a test with random land.

- [ ] Test: on 200 random lands, each bridge is straight and level, for 1 to 5 tracks. The track is straight and level before the first pier.
- [ ] If no such bridge is possible at one place, `LineSurvey` tries a via point at a different place.
- [ ] Lines with 2 or more tracks use a radius of at least 48 blocks.
- [ ] Commit: `feat(rail): each bridge is straight and level`

**Decisions:**
- A line is a list of straight legs with circular curves between them (`TrackLegs`, `TrackPlan`). The old free curve is gone. The radius is thus correct from the start, and only the heights (`TrackHeights`) need a search.
- A bridge is only on a leg to the north, east, south or west, and not in the first 16 blocks in front of a station.
- Water always gets a bridge. A dry low place gets a bank. The planner first tries banks up to 8 blocks high, then up to 16 blocks. A deeper place gets a bridge. This replaces the small dry bridges of the past.
- The foot of a bank goes at most 8 blocks out from the bed, because the list of chunks of a line knows only 12 blocks beside it. Below that, the side is steep.
- The search for a route gives each step across water a high cost if the step is diagonal or near a curve. A river that has only a diagonal crossing gives no route.
- `LineBrief` holds the two ends, the land, the closed chunks, the number of tracks and the side. All parts of the planner take it.

### Task 7: Price, order and upgrade

**Files:** `sim/rail/RailOrders`, `LineQuote`, `rail/RailRoutePlanner`, `rail/RailConstructionService`, `sim/rail/build/RailProgress`, `network/RealmPayloads`. Tests: `RailOrdersTest`, `RailProgressTest`, a game test.

**Interfaces:** `RailOrders.mostTracks(state, edge)`; `RailEdge.quotes`: the price for each permitted number of tracks; `RailEdge.widening`: the wanted number of tracks and the built distance, empty without an upgrade; `OrderLine(from, to)` and `LineAction(edgeId, verb, tracks)`.

- [ ] Test: the prices increase with the number of tracks. The upgrade costs the difference of the work.
- [ ] Test: track 1 is in the same place before and after. Trains use the old tracks during the work.
- [ ] Test: the old bridge stays, and one train at a time goes over it (*Keep the bridge*). *Wide bridge* closes the line.
- [ ] Commit: `feat(rail): a line gets more tracks`

**Decisions:**
- The price of a number of tracks is the sum of the work of its tracks. One more track on a bridge costs 4/7 of a bridge block.
- A new line is planned for 2 tracks when that is possible, so that it can grow later.
- An upgrade keeps the line open if the line has no bridge. If not, the line closes until the wide bridge is ready.
- *Keep the bridge* comes with Task 9, because it uses the same part: a place where all tracks are one track.

### Task 8: Old lines are obstacles

**Files:** new `sim/rail/plan/LineCrossings`, `RailSplineFitter`, `sim/rail/train/RailTraffic`. Tests: `LineCrossingsTest`, storm with crossings.

**Interfaces:** `LineCrossings.of(network, spline)`: each place where a curve meets an old line, with height difference and angle. `RailEdge.crossings`: the flat crossings of a line. A crossing is held like a section: `Section(crossingId, 0, 0)`.

- [ ] Test: a new line never goes through an old line without a bridge, a tunnel or a flat crossing.
- [ ] Test: two trains are never on one crossing.
- [ ] Commit: `feat(rail): a new line crosses an old line safely`

**Decisions:**
- The network keeps the crossings (`RailNetwork.crossings`), not the line, because a crossing belongs to two lines. All tracks of a crossing are one section.
- The planner makes a choice for each place where the new line meets an old line: flat, above or below. It takes the cheapest permitted line. Above and below need 9 blocks between the two tracks.
- A flat crossing needs an angle of at least 45°, the same height, and an old line on the ground.
- Crossings are marked when the order is paid. A crossing keeps its number when the line gets a track, thus a train on it keeps its hold.
- Two lines can be planned at the same time. The second one is checked again when its plan is ready. If it is not safe, it is planned again.
- An old line closes no route cell. A cell with an old line costs 48 more.
- A train takes a crossing only if all sections up to its own length behind the crossing are free. Thus it never stops on a crossing.

### Task 9: Passing places

**Files:** new `sim/rail/Joints`, `sim/rail/Range`, `sim/rail/plan/PassingPlaces`, `sim/rail/plan/Joined`, `RailEdge.joints`, `LineQuote.joints`, `RailTraffic`. Tests: `PassingPlacesTest`, `JointsTest`, `PassingTrafficTest`, `RailOrdersTest`, storm.

**Decisions:**
- One part does two tasks. A joint is a part of a line where all tracks are one track. A single line with passing places has 2 tracks that are joined almost everywhere. A line that keeps its narrow bridge has tracks that are joined on the bridge.
- A joint is held like a flat crossing (`RailNetwork.crossings`). Thus the rules for trains, signals and saves stay the same.
- A train takes a joint only if it can go on to the next place to wait. A train leaves a station only if it can come to its first place to wait. Thus two trains never stand nose to nose.
- Each direction has its own side of a passing place. A train that is longer than the place does not wait there. It goes through its side.
- The quote holds the joints that the line gets. *Wide bridge* has no joint and closes the line. *Keep the bridge* leaves the line open.
- The game offers *keep the bridge* only for a line with one track, or for a line whose tracks already join on its bridges.
- An order that closes the line or changes its joints waits until no train is on the line. No train enters during the wait. A stop during the wait gives all crowns back.

- [ ] Test: a line of 2,400 blocks gets two places. No place is on a bridge, in a tunnel, or on a slope of more than 3 %.
- [ ] Test: two trains that go toward each other on a single line pass each other at the place. A train that is too long stays on the main track.
- [ ] Commit: `feat(rail): trains pass each other on a single line`

### Task 10: Junctions

**Files:** new `sim/rail/plan/JunctionPlaces`, `BranchSite`, `Branch`; `FitResult`, `RailEdge.sharedFrom`, `RailOrders.planned`, `RailProgress`, `RailRoutePlanner`. Tests: `JunctionPlacesTest`, `BranchSiteTest`.

**Decisions**

- A branch is a usual line between two stations. Its last part has the same track as the old line. Thus routes, signals and saves stay the same, and no node is necessary on the old line.
- The shared part is one long flat crossing. One train at a time holds it.
- The planner compares the direct line with a branch at each permitted place. It takes the cheaper one. The player pays only for the new part.
- A branch has one track. It cannot get more tracks. The old line cannot get more tracks at the junction.
- The old track at a junction is almost level (0.5 %), because the end of a planned line is level. The design permits 3 %.

- [ ] Test: the cheapest permitted place is selected. A train goes from A over the junction to C.
- [ ] Test: the old line keeps its owner, its trains and its history.
- [ ] Commit: `feat(rail): a line can start on a different line`

### Task 11: Screen and commands

- [x] The order card shows the price of each number of tracks and the wider bridge. The line card shows the tracks, the next station upgrade that gives a track, and the upgrade button.
- [x] Commit: `feat(rail): the player selects the number of tracks`

**Decisions:**
- A single line with a bridge has one more offer: a bridge with room for two tracks. The verb is `BUILD_A_WIDER_BRIDGE`.
- A second search (`TrackClimb.WithGrade`) finds ways from mountains. It starts only if the quick search fails.
- **A changed test.** `RecordedLandTest` no longer counts a station at a cliff as an error of the planner. It counts as a line that is not possible, the same as a line with no way over land. The limits of 10 % and 48 lines stay.

### Task 12: Records

- [x] ADR 0126 (lanes, tracks and gates; replaces the single node of ADR 0027), ADR 0127 (passing places, junctions and crossings), `docs/owners.md`, `docs/to-be-tested.md`.
- [x] Run `check`, all game tests and the world check `railLinesFitTheLand`. Two old reputation game tests still fail (`docs/issues.md`).
- [x] Commit: `docs(rail): decision records, owners and the test list of step 3`
