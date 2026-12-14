# Railways: decisions and open issues

Date: 2026-12-14. This file covers plans 0 to 7. Plans 1 to 3 were built on `railways`. Plans 4 to 7 were built on branch `rail-4-7` and merged into `railways` (fast-forward to `e428f97`). The full rulings are in `docs/superpowers/plans/2026-12-14-railways-00-index.md`. The open items are in `docs/issues.md`.

## 1. Process decisions

- Plan 4 was built by a Sonnet subagent. Plans 5, 6 and 7 were built inline, with no subagent and no reviewer model, as the user asked.
- Each plan was committed in small commits on `rail-4-7`. The user's uncommitted train-model work in the main checkout was never touched.
- The merge was a fast-forward. The user's work was set aside in a tagged stash and applied again. There was one conflict in `CivCommands.java`. Both command trees are kept: `/civ rail train buy|order|list` (simulation trains) and `/civ train spawn|state` (the model debug command).
- Shortcuts are recorded in `docs/issues.md`, not in code comments, because the project bans comments.
- Checks that need a person in the game are in `docs/to-be-tested.md`.

## 2. ADRs

| ADR | Decision |
|---|---|
| 0026 | Three layer blocks (`ballast_layer`, `stone_brick_layer`, `grass_layer`) with `layers` 1 to 16 make the track bed. |
| 0027 | Each station has two fixed junction nodes, calculated once from the level 5 template. Throat edges connect the node to the platforms. |
| 0028 | Rail work has its own queue, `RailWorkQueue`, which is not saved. Work is stamped once for each chunk entry of an edge, up to the built distance. |
| 0029 | One train at a time holds an edge. A train reserves its whole route and a free destination platform before it departs. A line has at most (platforms at A + platforms at B - 1) trains, so trains cannot lock each other. |

## 3. Plan 0 (index and plan order)

- The spec has eight subsystems. Each plan gives working, tested software on its own.
- Order and needs: 1 core (none), 2 layer blocks (none), 3 stations (1), 4 planner (1, 3), 5 construction (1 to 4), 6 client (1, 5), 7 trains (1, 3, 5), 8 train entities (7).
- Plans 1 and 2 can run at the same time. Plans 6 and 7 can run at the same time.
- Before plan 8: commit the train model work (`TrainEntity`, `TrainRenderer`, the generated model and animations, the `/civ train` commands). Plan 8 changes these files.

## 4. Plans 1 to 3 (core, layer blocks, stations)

Plans 1, 2 and 3 were done on branch `railways` (commits ed48624, c93aee0 and d11f470), inline, with a self-review.

- **Cross product sign.** Plan 1 expected `(1, 0, 0) × UP = (0, 0, -1)`. The correct result is `(0, 0, 1)`: when you face east, the right side is south (+z). The voxelizer uses this sign for the side offset.
- **Save test.** `SaveFileTest` only checks the save path. The rail network round trip is in `StateCodecsTest.fullState` (JSON and NBT).
- **Codec load order.** `StateCodecs.STATE_RECORD` reads `rail` through `Codec.lazyInitialized`. A direct reference makes a static initialization cycle with a null codec.
- **Game test filter.** `-PgameTestFilter` takes the test id glob in snake case, for example `civilizations-gametest:station_rail*`. A class name finds no tests.
- **Minecraft 26.2 names.** Entity types are in `EntityTypes`. A block tint uses `BlockColorRegistry.register(List.of(BlockTintSources.grassBlock()), block)`.
- **Full layer model.** `layers=16` uses the generated element model with cull faces on all sides. `cube_bottom_top` has no `tintindex`, so the grass top would be grey.
- **Line ends.** `.gitattributes` keeps the generated blockstate and model files at LF. Otherwise `LayerModelGeneratorTest.generatedFilesMatch` breaks on Windows.
- **Throat curve handles.** The S-curve control points are at the real axis distance between the node and the port, divided by 3. At level 5 this is 40/3. Lower levels get a smoother curve.
- **Station game tests.** Game tests share one world state. `StationRailGameTest` checks only the nodes and throat edges of its own village, and removes its villages and rail parts at the end.
- **Growth site search.** `SiteSearch.find` has an overload with a `RailNetwork`. A growth site is not placed in a station throat area.

## 5. Plan 4 (route planner)

- **Search cells.** The search state is (cell, heading) with 8 headings. A step turns at most 90 degrees. The search box is the box of the two end cells plus a margin of at least 16 cells.
- **Grade cost.** Above 1:10 the extra cost is `distance * 0.4 + (|dy| - 0.1 * distance) * 6`. The plan formula had a jump at 1:10.
- **Length limit.** A step that makes the path longer than `maxLength` is dropped. No path then gives "route too long".
- **Fitter.** The two lead-out points `node + out * 16` replace the first and last waypoint. The curve is straight for 16 blocks at each end. The fitter tries simplification tolerances 8, 4 and 0, and lowers the grade limit step by step until the curve passes a grade check. It rejects a curve that crosses an ocean cell.
- **Orders.** A village must be ruled, and all villages must be in one kingdom. A new order replaces a `FAILED` edge.
- **Cancel.** A cancelled edge that is under construction becomes dead track: `ACTIVE`, with no owner, cut at the built distance. With no built distance, the edge is removed.
- **Cost.** The cost is not saved. The village chronicle shows it.
- **Closed cells.** Building footprints, reserved throat columns and the cells near other edges are closed to the search.
- **Threads.** `CivServer` owns a pool of 2 daemon threads. The result goes back to the server thread.

## 6. Plan 5 (construction)

- **Stamping.** The bed is stamped only in loaded chunks. Chunks are never loaded or forced for rail work.
- **Ground height.** The ground height is the top ground block plus 1, from the world in a loaded chunk and from noise in an unloaded chunk.
- **Bed blocks.** The bed is one full base block with a top layer. Above the bed there is a 4-block clearance.
- **Fluids.** A fluid never blocks a line. The voxelizer clears or replaces it.
- **Blocked line.** A chest or another protected block blocks a line. The line loses its queued work, and `/civ rail resume` restarts it.
- **Repair.** A finished chunk entry is not voxelized again. A broken bed block is repaired as bed-only work.
- **Retired throats.** The bed of a retired throat is removed. A block is cleared only when it is still the bed block that the mod placed.
- **Owner village.** Cleared blocks go to the owner village. Dead track has no owner.
- **Rail builders.** Rail builders camp 8 blocks behind the frontier (at most 64 blocks away). Near a player, they claim the frontier work through `NearWork`. A body far from its camp is removed and comes back at the camp.
- **Settings.** `labourPerBlock`, `buildersPerEdge` and `maxPierHeight` are config values.
- **Game tests.** Each construction game test has its own test environment, because floors in one batch overlap.

## 7. Plan 6 (client)

- **Sync.** `RailSyncPayload` sends all edges when a player joins and a delta every 20 ticks. An edge is sent again when its status or segments change, or when its built distance passes a multiple of 16.
- **Client store.** `RailTrackRenderer` owns the client store. A disconnect clears it.
- **Texture.** The track has its own texture, `rail_track.png`, with the rails, sleepers and ballast in parts of it. It uses `entityCutout`, not the block atlas.
- **Mesh.** The mesh is built in windows of 32 blocks. A fully built window is cached and not built again.
- **Light.** Each window uses the light at its centre.
- **Culling.** Windows are culled by distance only.

## 8. Plan 7 (trains)

- **Settings.** All train settings were added at once: max speed 0.8, acceleration 0.004, deceleration 0.008, dwell 100 ticks, bell 40 ticks, 16 items for each dwell tick, wagon 256 items or 64 food, coach 8 seats.
- **Simulation loop.** Trains run inside `Simulation.advance`, between the village step ticks. One long time jump and many short steps give the same state.
- **Phases.** Docked, then departing, moving, arriving, and docked again. Goods and passengers load at the first departing tick and unload at the first arriving tick. Each of these phases lasts `bellTicks + moved / itemsPerDwellTick` ticks.
- **Turn back.** When an edge of the route is gone, the train turns back at once. If no platform is free, it may share its old platform.
- **Destination gone.** If the destination village is gone, the goods stay on the train and the passengers go to a fallback village.
- **Migration.** Free job slots are `jobTargets` minus the living adults in that job (builder, farmer, trader).
- **Station guard.** You cannot upgrade or demolish a station while a train is there ("a train is at this station"). The guard is in `BuildActions`.
- **Commands.** `/civ rail train list`, `buy <edge> <cars>` (for example `L,W,C`) and `order <train> <item> <count>`. A count of 0 removes the order.
- **Price.** A train costs nothing.
- **Realm screen.** The royal screen has a new Railways tab that shows each line, its status, its built percent and its trains.
- **No train body.** Trains have no entity in the world yet. That is plan 8, with the user's train model.

## 9. Open issues

### Important

- **Plan 7 game test regression (an agent is working on it).** Full game test runs fail 8 to 14 tests that are not rail tests: most `reputation_game_test_*` ("villages discovered at the bell ... was 0"), `growth_commands_game_test_on_off_toggles` and two behaviour tests. Each test passes alone. Runs before plan 7 are clean. The cause is not found.
- **Commit the train model work before plan 8.** It is still uncommitted in the main checkout.

### Railways plans 1 to 3

- Road building does not check the throat reserve of a station.
- A new station does not check for buildings that are already in its future throat area.
- `RailEdge.spline()` throws when an edge has no segments. Only a broken save can cause this.
- The layer blocks are not checked in the game yet.

### Plan 4

- The cost of a line is not saved.
- A second line from a node that already has a line can fail with "no land route", because the cells near existing edges are closed.
- The fitter can find no curve around a tight ocean bay.
- The planner reads only the overworld.
- `NoiseTerrainProbe` calls the chunk generator from a pool thread. This is not checked for modded generators.

### Plan 5

- No game test checks the frontier claims of rail builders.
- A body led more than 64 blocks from its camp disappears and comes back later.
- A camp in an unloaded chunk waits until that chunk loads.
- Stamp windows are small with slow builders. The cost on a long line is not measured.
- A diagonal tunnel can miss some lanterns.

### Plan 6

- There is no frustum culling.
- No game test checks the sync when a player joins.
- The light of each 32-block window comes from its centre, so it can be wrong near a tunnel mouth.

### Plan 7

- Trains have no body in the world.
- `TrainState.maxDistance` (the rider limit) is not used.
- A train that turns back can share a platform with another train.
- A train costs nothing.
- Any future caller of `ConstructionOrders.upgrade` or `demolish` must also check `RailRules.stationBusy`.

### Game tests in general

- `executor_game_test_door_and_bed_halves_survive` always fails. The test is broken.
- `behaviour_game_test_returns_into_village` and a few others fail now and then in full runs.

## 10. Manual checks still to do

These are listed in `docs/to-be-tested.md`:

- the layer blocks in the game;
- planning a line in the game;
- construction, blocking, resume and repair in the game;
- track rendering, with screenshots of a curve, a slope and a bridge;
- buying a train and watching it run;
- moving cargo, ordered goods and citizens;
- the station-busy refusal;
- the Railways tab.
