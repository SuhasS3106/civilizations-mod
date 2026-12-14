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
| `0030-train-entities-mirror-train-state.md` | 8 |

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
