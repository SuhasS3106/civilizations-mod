# Railways: plan index

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md`

The spec has eight subsystems. Each plan below gives working, tested software on its own. Do the plans in this order. A plan can start only when the plans in its "Needs" column are merged.

| # | Plan | Gives | Needs |
|---|---|---|---|
| 1 | `2026-12-14-railways-01-core.md` | Vector math, curves, network state, save and load | none |
| 2 | `2026-12-14-railways-02-layer-blocks.md` | The three layer blocks, their models and the `rail_bed` tag | none |
| 3 | `2026-12-14-railways-03-stations.md` | Track ports, junction nodes, throat edges, reserved throat area | 1 |
| 4 | `2026-12-14-railways-04-planner.md` | Route search, curve fitting, orders, cost, planner pool | 1, 3 |
| 5 | `2026-12-14-railways-05-construction.md` | Voxelizer, rail work queue, stamping, repair, rail builders | 1, 2, 3, 4 |
| 6 | `2026-12-14-railways-06-client.md` | Rail sync payload and smooth track render | 1, 5 |
| 7 | `2026-12-14-railways-07-trains.md` | Train state, motion, reservation, goods, passengers | 1, 3, 5 |
| 8 | `2026-12-14-railways-08-train-entities.md` | Train entities, riding, safety stop, disconnect | 7 |
| 9 | `2026-12-14-railways-09-bridge-planning.md` | Axis-aligned bridge spans, two-pass fit, cantilever cost | 4, 5 |
| 10 | `2026-12-14-railways-10-cantilever-bridges.md` | Cantilever bridge blocks: piers, truss, lanterns | 9 |
| 11 | `2026-12-14-railways-11-train-interiors.md` (spec: `docs/superpowers/specs/2026-12-14-train-interiors-design.md`) | Walking inside coaches, seats, driving from the cab | 8 |

Plans 1 and 2 can run at the same time. Plans 6 and 7 can run at the same time.

## Before plan 8

The current train model work is not committed (`TrainEntity`, `TrainRenderer`, the generated model and animations, `/civ train` commands). Commit it before plan 8 starts. Plan 8 changes these files.

## ADRs written by the plans

| ADR | Plan |
|---|---|
| `0026-layer-blocks-for-the-track-bed.md` | 2 |
| `0027-fixed-junction-nodes-and-throat-edges.md` | 3 |
| `0028-rail-work-is-stamped-per-chunk-entry.md` | 5 |
| `0029-edge-reservation-and-line-train-limit.md` | 7 |
| `0033-train-entities-mirror-train-state.md` | 8 |
| `0032-axis-aligned-bridge-spans.md` | 9 |

ADR 0030 is `0030-gametest-cleanup-and-entity-ticking-wait.md` and ADR 0031 is the per-slice track light. Plan 8 uses 0033. Plan 11 uses 0034.

## Progress and rulings

Plans 1, 2 and 3 are done on branch `railways` (commits ed48624, c93aee0 and d11f470). The plans were done inline, with a self-review and no fresh reviewer. Plans 4 to 8 are not started.

The builder made these decisions where the plan was wrong or silent. Later plans must use them:

- **Cross product sign.** Plan 1 expected `(1, 0, 0) × UP = (0, 0, -1)`. The correct result is `(0, 0, 1)`. When you face east, the right side is south (+z). Use this sign for the side offset in the voxelizer.
- **Save test.** `SaveFileTest` only checks the save path. The rail network round trip is in `StateCodecsTest.fullState` (JSON and NBT).
- **Codec load order.** `StateCodecs.STATE_RECORD` reads `rail` through `Codec.lazyInitialized`. `RailCodecs` uses `StateCodecs.POS` and `enumCodec`, so a direct reference makes a static initialization cycle with a null codec.
- **Game test filter.** `-PgameTestFilter` takes the test id glob in snake case, for example `civilizations-gametest:station_rail*`. A class name finds no tests.
- **Minecraft 26.2 names.** Entity types are in `EntityTypes` (`EntityTypes.ZOMBIE`, `EntityTypes.ITEM`). A block tint uses `BlockColorRegistry.register(List.of(BlockTintSources.grassBlock()), block)`.
- **Full layer model.** `layers=16` uses the generated element model with cull faces on all sides. `cube_bottom_top` has no `tintindex`, so the grass top would be grey.
- **Line ends.** `.gitattributes` keeps the generated blockstate and model files at LF. With `core.autocrlf=true`, a checkout on Windows would break `LayerModelGeneratorTest.generatedFilesMatch`.
- **Throat curve handles.** The S-curve control points are at the real axis distance between the node and the port, divided by 3. At level 5 this is 40/3, as the plan says. Lower levels get a smoother curve.
- **Station game tests.** Game tests share one world state. `StationRailGameTest` compares only the nodes and throat edges of its own village. It removes its villages and rail parts at the end.
- **Growth site search.** `SiteSearch.find` has an overload with a `RailNetwork`. `SiteSearchTest.skipsASiteInAStationThroatArea` covers it.

Open items from plans 1 to 3 are in `docs/issues.md` ("Open items from railways plans 1 to 3"). The check of the layer blocks in the game is in `docs/to-be-tested.md`.

### Plan 4 (planner): done on branch `rail-4-7`

Commits: e147754 (settings), a931682 (route search), 64f2009 (fitter), 668f555 (orders), cb42b6e (planner and commands). Unit tests: 462, all pass. Full game test run: 194 tests, 193 pass. The one failure, `executor_game_test_door_and_bed_halves_survive`, is known and is in `docs/issues.md`. The 4 tests of `RailRoutePlannerGameTest` pass. Each of the three tests that change the planner executor or the stop flag has its own test environment (ADR 0009).

Rulings of plan 4. Later plans must use them:

- **Search cells.** The search state is `(cell, heading)` with 8 headings. A step may turn by at most 90 degrees. The search area is the box of the two end cells with a margin of at least 16 cells (half of the longer side when that is more). A route that leaves the box does not exist, so a world with no land route ends with "no land route". The start and end cells are always open.
- **Grade cost.** Above 1:10 the extra cost is `distance * 0.4 + (|dy| - 0.1 * distance) * 6`. The plan formula had a jump at 1:10. The extra `distance * 0.4` makes the cost continuous.
- **Length limit.** A step that makes the path longer than `maxLength` is dropped. If the search then ends with no path, the reason is "route too long".
- **Fitter points.** The first and last waypoint (the lead-out cells) are not used. The two lead-out points `node + out * 16` replace them.
- **Junction at the lead-out point.** The curve is C1 everywhere except at the two lead-out points. There the tangent direction is continuous, but the handle lengths differ (the first 16 blocks are a straight line, and the next handle is 0.4 of the next chord). A C1 join gave a radius of about 6 blocks.
- **Fitter retries.** The fitter tries the simplification tolerances 8, 4 and 0. For each, it lowers the grade limit by factors 1, 0.85, 0.7, 0.55 and 0.4 until the curve passes a check on the curve itself (grade at most 1:10 and a change of grade of at most 0.02 over 8 blocks). It removes the sharpest inner point only if the new chord does not cross an ocean cell. It rejects a curve that crosses an ocean cell, apart from the 16 lead-out blocks.
- **Earthwork and bridge.** As the plan says, earthwork counts every block with a gap above 1, also on a bridge. `FitResult.length()` gives the length for the cost.
- **Orders.** A `FAILED` edge between two nodes does not stop a new order. The new order removes the old edge. A village must be `RULED`, and the ordering village and both node villages must be in one kingdom. `RailEdge.segments` is not final now (`setSegments`), because the edge is created before the planner finishes.
- **Cancel.** A cancelled `BUILDING` or `BLOCKED` edge becomes `ACTIVE` with `ownerVillageId = -1`, the segments cut at `builtDistance` and `builtDistance` set to the new length. With `builtDistance` 0 the edge is removed. `cancel` ignores an `ACTIVE` edge. `RailSpline.locate` is public for this.
- **Cost display.** The mod does not save the cost. `/civ rail edges` shows the length, and the chronicle of the village shows the cost.
- **Closed cells.** Footprints and reserved throat columns are closed with a buffer of one cell for footprints. The cells near every other edge are closed, except throat edges of the two end nodes.
- **Pool.** `CivServer` creates the pool of 2 daemon threads. The `SERVER_STOPPED` handler sets `planningStopped`, stops the pool and removes the instance. The game tests use `setPlanningExecutor(Runnable::run)`. The callback still goes through `server.execute`, so a test waits some ticks with `runAfterDelay`.
- **Game test registration.** A new game test class must be listed in `src/gametest/resources/fabric.mod.json`, or the filter finds no tests.

Open items of plan 4 are in `docs/issues.md` ("Open items from railways plan 4"). The manual check is in `docs/to-be-tested.md`.

### Plan 5 (construction): done on branch `rail-4-7`

Plan 5 was done inline, without subagents. Commits: 1283956 (ignore rule) to 30e9b69. Unit tests pass. Full game test run: 2 of the new total fail, the known door test and `behaviour_game_test_returns_into_village`, which passes alone and is a known flaky test in full runs. `RailConstructionGameTest` (5), `WorldRailTerrainGameTest` (4) and `RailBuildersGameTest` (1) pass.

- **Frontier dispatch.** `RailBuilderDispatch` holds the first queued bucket of an edge when a player is near its first item and a rail builder body exists. The shared drain then skips that bucket, and the builders claim its items through `NearWork` (a separate map, `CivServer.railNearWork`, keyed by edge id). Items that builders apply show the near effects.
- **Bodies.** A rail builder body farther than 64 blocks from the camp is discarded. A builder body (job `BUILDER`, not a rail builder) farther than `buildRadius + 64` from the village centre is discarded, so a released rail builder comes home.
- **Builders game test.** `RailBuildersGameTest` checks only the spawn spot (camp and home). The claim of frontier items is a manual check.

### Plan 6 (client): done on branch `rail-4-7`

Commits e3dc151 and 2a42a73. Rulings:

- **Edge view.** `EdgeView` is a record in `network`. A throat edge is sent with its full length as the built distance.
- **Send rule.** `RailSync.delta` sends an edge when it is new, its status changes, its segments change, or its built distance passes a multiple of 16. An edge with no segments is not sent. The last sent views are in `CivServer.railSent` and are not saved.
- **Client store.** `RailTrackRenderer` owns the `ClientRail` store and its receiver. A disconnect clears the store.
- **Texture.** The track uses its own texture `textures/block/rail_track.png` with `RenderTypes.entityCutout`, not the block atlas. The rails use the top-left quarter, the sleepers the top-right quarter, the ballast the bottom half.
- **Mesh key.** A window that is fully built has the bucket `-1`, so it is not built again when the line grows.
- **Light.** Each window uses the light at its centre.
- **Not done.** No frustum culling: windows are culled by distance only. No game test for the join sync (`RailSyncGameTest`): the join handler is one line. Both are in `docs/issues.md`.

### Plan 7 (trains): done on branch `rail-4-7`

Commits d4828fe to 341351f. All unit tests pass. Rulings:

- **Settings.** All train settings of tasks 2 and 5 were added in one change, with config values in `CivConfigModel`.
- **Train loop in the simulation.** `Simulation.advance` runs the trains up to each step tick before the step of the villages, and to `toTick` at the end. So one call of 24000 ticks and 240 calls of 100 ticks give the same state (`TrainsTest.timeJumpEqualsNormalPlay` compares the whole state).
- **Load time.** The goods and passengers load on the first tick of `DEPARTING`. Then `DEPARTING` lasts `bellTicks + loaded / itemsPerDwellTick` ticks. `ARRIVING` does the same with the unloaded amount. `phaseTicks` counts down in these two phases. A docked train waits `dwellTicks` and then tries to depart on each tick.
- **Docked node.** At arrival `atNode` is the node of the last throat edge of the route. This also works for a train that turned back.
- **Turn back.** When an edge of the route is gone, the train turns back at once: the new route is the main edge and a free platform at the origin node. If no platform is free, it takes its old platform edge and may share it (`docs/issues.md`).
- **Destination village gone.** If the destination village is gone or not ruled at arrival, the goods stay on the train. The passengers go to `TrainPassengers.fallback`.
- **Free job slots.** `TrainPassengers.freeJobs` is the sum of `jobTargets` minus the living adults in that job, for builder, farmer and trader.
- **Guards.** The station guard is in `BuildActions` (the only caller of upgrade and demolish), not in `validateUpgrade` and `ConstructionOrders.demolish`. So no signature changes. The text is in `PlacementService.describe`.
- **Commands.** `/civ rail train list`, `/civ rail train buy <edge> <cars>` (cars as `L,W,C`, the rest of the line), `/civ rail train order <train> <item> <count>` (count 0 removes the order). A train costs nothing.
- **Realm screen.** The lines part is `ViewPart.LinesPart` with `LineRow` and `TrainRow`, built by `ui/view/RailLines.of(state, villageId)`. The royal screen has a new `RAIL` tab.

Rulings of plan 5. Later plans must use them:

- **Ignored folder.** `.gitignore` ignored every folder named `build`, also the package `sim/rail/build`. The rule `!src/**/build/` keeps source packages.
- **Chunk index band.** The band of 12 blocks is lateral only: each sample touches the chunks of the points from -12 to +12 blocks on the right axis. The band does not reach past the two ends of the edge.
- **Reindex.** `ChunkIndex.reindex(edge)` rebuilds the index and keeps `stampedTo` of the entries that still exist, clamped to the new `sMax`. `RailOrders.planned`, `RailOrders.cancel` and the throat edges call it. The construction service also indexes an edge that has segments but no index (old saves).
- **First window.** An entry that has no `stampedTo` starts at `sMin - 1`, so the column at `s = 0` is included.
- **Ground height.** `RailTerrain.groundY` is the surface height: the top ground block plus 1. `WorldRailTerrain` uses `WorldTerrain.surfaceY + 1` in a loaded chunk and the noise height in an unloaded chunk. So the track on flat ground is at grade.
- **Bed top.** `bedTop` adds `1e-6` before the floor, because spline samples give `63.9999...` for `64`.
- **Column reach.** All cases keep columns to `1.5 + 1` for walls and lining. Cuttings and embankments keep `1.5 + max(1, |gap|)`.
- **Bed blocks.** The bed is one full base block (`layers=16`) at `layerY - 1` and the top layer at `layerY` when the layer count is not 0. The clearance starts at the first block above the bed and is 4 blocks high.
- **Slices.** A slice is `floor(s)`. Ribs, lanterns and piers use the slice index (`% 5`, `% 10`, `% 12`). The arch is upside-down stone brick stairs (`half=top`) under the deck next to a pier that stopped at `maxPierHeight`. A bridge wall gets a standing lantern on top.
- **Fluids.** A fluid never blocks an edge. The voxelizer clears or replaces it.
- **Remove bed.** `removeBed` clears a block only when its id is the id of the bed block at that place.
- **Rail settings in the config.** `CivConfigModelTest` wants every `RailSettings` component in `CivConfigModel`. So `labourPerBlock`, `buildersPerEdge` and `maxPierHeight` are config values.
- **Queue callbacks.** `RailWorkQueue.drain` gives the bucket to both callbacks (`BiConsumer<Bucket, WorkItem>` and `Consumer<Bucket>`). The apply step needs the owner village, and the completion step needs the repair flag. An empty bucket completes without budget.
- **Owner village.** `BlockApplier.apply` takes `Optional<Village>`. Rail items credit cleared blocks to the owner village (the station village for a throat edge). Dead track has no owner and credits nothing.
- **Blocked edge.** A blocked edge loses its queued buckets. When it is unblocked, a main edge gets rail builders again with `RailProgress.assign`.
- **Construction game tests.** Each test of `RailConstructionGameTest` has its own test environment. In one batch, the floors of the tests overlap and remove the blocks of other tests.

### Plans 8 and 11 (train entities and interiors): done on `main`

The plans were done on `main`, with no worktree and no branch. Plan 8 Task 5 and plan 11 Task 3 were built as one change, with anchors (ADR 0034). ADRs 0033 and 0034. Unit tests, Checkstyle and the `train_*` game tests (17) pass. The game checks are in `docs/to-be-tested.md`. Open items are in `docs/issues.md`, "Open items from railways plans 8 and 11".

### Plans 9 and 10 (bridges): done on `main`

The plans were done on `main`, with no worktree and no branch. Commits of plan 9: fcee39e (spans), 0e4f642 (cost), 7a1a857 (search), 9d9c73f (runs), 3ead0c1 (fixed points), 52f35fa (two-pass fit). Commits of plan 10: d005716 (hanging stage and wide columns, Tasks 1 and 2 in one commit), 76b1e21 (shape), 5095b6a (voxelizer). The game test commit follows. Unit tests and Checkstyle pass. `rail_route_planner*` (6) and `rail_bridge*` (1) game tests pass.

Rulings of plans 9 and 10:

- **ADR number.** ADR 0030 is the game test cleanup and ADR 0031 is the per-slice track light. Plan 9 uses 0032.
- **Width index.** For a column in a span, `w` is the block cross coordinate minus `crossCoord`. On a straight span this equals the offset from the curve.
- **Haunch floor.** `RailVoxelizer` finds the floor by moving up from `groundY` while the block is a fluid, at most 64 blocks.
- **Changed plan tests.** See "Open items from railways plan 9" and "Open items from railways plan 10" in `docs/issues.md`.

## Shared rules for all plans

- Java files contain no comments. Checkstyle fails the build on a comment. The ratchet in `config/checkstyle/comment-baseline.txt` must never increase.
- Code in `src/main/java/io/github/suhass3106/civilizations/sim/` imports no `net.minecraft`, `com.mojang` or `net.fabricmc` type. `CoreIsolationTest` enforces this.
- Every new saved field uses `optionalFieldOf` with a default. `copy`, `equals` and `hashCode` include it.
- The mod never loads or forces a chunk for rail work.
- Indent with tabs.
- Documents use ASD-STE100 Simplified Technical English, to approximately 80%.
- Commit messages have no attribution lines.
- The test sketches in the plans use `/* ... */` to say what a test asserts. Write real assertions in their place. Do not copy these comments into the code, because Checkstyle fails on them.
- Unit tests: `./gradlew test --tests '<pattern>'`. Game tests: `./gradlew runGameTest -PgameTestFilter=<name>`. Game tests are slow. Run them in the background, and continue with the next task while they run.
