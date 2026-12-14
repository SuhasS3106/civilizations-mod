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
