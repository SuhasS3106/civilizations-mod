# State of the mod

Date: 2026-12-12. Branch: main. This document replaces the earlier analysis of commit 04e2cbb.

This document records what the code does now. It lists the plan progress, the spec gaps, the open issues, the unfinished branch, the build result, and the next tasks.

## 1. Build result

- Command: `./gradlew.bat build` in `E:\civilization mod`, on main, after the fast-forward merge of `worktree-plan-2`.
- Result: BUILD SUCCESSFUL. Exit code 0.
- Unit tests: 221 run, 0 failed, 0 errors. Source: `build/test-results/test`.
- Checkstyle for main, test and gametest passed.
- Game tests are not run by `build`. The `runGameTest` task was not run in this check.
- `runClient` was not run. Manual in-game checks are open (section 6).

## 2. What is done and works

### 2.1 Packages

- `sim`: the simulation core. It has no Minecraft imports. It holds villages, citizens, the treasury, taxes, approval, jobs, the daily step, the clock, reputation, and construction planning.
- `sim/construction`, `sim/placement`, `sim/reputation`, `sim/debug`: subsets of the core for construction, placement rules, reputation, and debug actions.
- `command`: the `/civ` commands and the debug overlay.
- `construction`: the world adapters. They place templates, clear terrain, lay roads, run the world executor, and scan legacy buildings.
- `citizen`: the citizen entity, body registry, schedule, and goals (flee, sleep, farm, stay in village).
- `village`: vanilla villager and golem watchers. They feed reputation events.
- `economy`: coins, the seat of government (bell and town hall), and exchange.
- `network`, `placement`, `persist`, `world`, `mixin`, `config`, `data`: payloads, confirm flow, codecs, saved data, time driver, mixins, config, and building definitions from datapacks.
- `src/client`: key bindings, and placement mode with a ghost renderer and a HUD.
- `src/gametest`: Fabric game tests for commands, construction, citizens, data, economy, reputation, and time.

### 2.2 Plan progress

Commit hashes come from `git log` on main.

| Plan | Status | Evidence |
|---|---|---|
| 1. Sim core (`2026-12-07-sim-core.md`) | Done. All 9 tasks. | Commits cc12e0c to 29b622e. |
| 2. Adapters, persistence, commands (`2026-12-09-adapters-persistence-commands.md`) | Done. All 8 tasks. | Commits d6bc9ee to 02409f1, with fixes. |
| 3. Construction executor and placement (`2026-12-09-construction-executor-placement.md`) | Tasks 1 to 7 done. Task 8 (slice path check in game) not done. | Commits ef32ff5 to 4b05758. |
| 4. Citizens (`2026-12-09-citizens.md`) | Tasks 1 to 6 done. Task 7 (builders) is only in the wip branch. Tasks 8 and 9 not done. | Commits 509f205, ad2c06e, 4f27909, 839b917, 1050f41, 83ccce3, ba02487, 1dac0b8. |
| 5. Royal screen (`2026-12-09-royal-screen.md`) | Not started. No screen code. | No commit. The client has only keys and placement. |
| 6. Approval, raids, open issues (`2026-12-12-approval-raids-issues.md`) | Not started. Plan document only. | Commit 6abe829 is the plan. No code commit. |
| 7. Village growth (`2026-12-12-village-growth.md`) | Not started. Plan document only. | Commit d4276d5 is the plan. No code commit. |

The `docs/superpowers/plans` folder has 7 plans. Earlier notes said 5.

### 2.3 Review fixes

- Each reviewed commit has a verdict in `docs/review-log.md`.
- Citizen defects from reviews were fixed in 839b917 and 83ccce3.
- The flee defect (no line of sight, from 1dac0b8) has a fix in the wip branch. It is not on main.

## 3. Partly done: the wip branch `wip/builder-dispatch`

Branch: `wip/builder-dispatch`. It holds one commit, "wip: builder dispatch (unfinished)". It is not merged to main. The worktree branch is `worktree-plan-2`, which holds the same code as main.

What the branch does:
- `citizen/goal/BuildTaskGoal.java` (new, 80 lines). A builder walks to its due work item, swings, and then reports the item as reached.
- `construction/BuilderDispatch.java` (new, 83 lines). It assigns idle builders to the backlog of a village through `NearWork`. It applies items that are already correct without labour. It clears tasks on finish and on reset.
- `world/CivServer.java` (+30). It holds the near-work map and the grace settings.
- `config/CivConfigModel.java` (+8). New config values for builder reach, swing ticks, grace ticks, and catch-up.
- `citizen/goal/FleeHostilesGoal.java`. It adds a line-of-sight check. This closes the review defect of 1dac0b8.
- `citizen/CitizenEntity.java` and `citizen/SpawnSpots.java` (small changes).
- `src/gametest/.../citizen/BehaviourGameTest.java` (+47 lines).

What is missing:
- No build or test run on the branch. It is not known to compile.
- The ADR that plan 4 Task 7 asks for (`docs/adr/NNNN-builders-apply-near-work-in-order.md`) is not written.
- The `BuildTaskGoal` swing and reach values have no game test that proves them.
- The review of the branch has not run (`docs/review-log.md` has no entry).

Diff size: 8 files, 262 insertions, 5 deletions.

## 4. Not started, mapped to the slice spec

Spec: `docs/superpowers/specs/2026-12-06-civilizations-slice-design.md`. Section numbers below refer to that spec.

| Spec section | State | Owner |
|---|---|---|
| 5.1 to 5.4 layers, data model, definitions, construction pipeline | Implemented on main. | Done. |
| 5.4 builders do the near work, in the world | Partly. Only the wip branch. | Plan 4 Task 7. |
| 5.5 daily step: food | Food counts a hard-coded wheat field id. Building effects are not used. | Plan 6 Task 2. |
| 5.5 daily step: strikes | The `striking` flag exists. Nothing sets it. | Not planned. Gap. |
| 5.5 daily step: emigration | No code. Search for emigration finds no match. | Plan 6 Task 1. |
| 5.5 population growth | Not in the daily step. | Plan 7 (village growth). |
| 5.6 reputation decay | Implemented. The issue list still lists it as open. Verify. | Plan 6 Task 3. |
| 5.6 Hero of the village and raid defence | `HeroWatcher` exists. Raid defence is not wired to approval. | Plan 6 Task 4. |
| 5.7 citizens as entities | Implemented on main: entity, bodies, looks, trades, goals. | Plan 4, Tasks 1 to 6. |
| 5.7 builders, farmers, sleep, flee | Sleep, flee, farm, and stay in village are on main. Builders are on the wip branch. | Plan 4, Task 7. |
| 5.7 raid events for citizens | Partly. `CitizenArrival` and raid events exist in the core. Wiring is in plan 4 Task 8. | Plan 4, Task 8. |
| 5.8 economy | Coins, bell deposit, withdrawal, and exchange exist. | Done. Bell defects are open. |
| 5.9 royal screen, coronation screen, reputation screen, toasts | Not implemented. | Plan 5. |
| 5.9 placement ghost and HUD | Implemented. The ghost uses cubes, not block models. | Done, with a known issue. |
| 5.10 persistence and config | Implemented. | Done. |
| 5.11 debug commands | Implemented. Some paths lack tests. | Done, with open tests. |
| 6 testing: fast-forward equivalence | Test lacks approval, strike, and emigration. | Plan 6, Task 1. |
| 6 testing: integration in game | Game tests exist. Slice path check in game (plan 3 Task 8, plan 4 Task 9) is not done. | Manual. |
| Village growth and placement by AI (vision, later) | Not started. | Plan 7. |

Spec items with no owner: strikes (5.5). Add to plan 6 or to a new plan.

## 5. Known issues

Sources: `docs/issues.md`, `docs/audit-2026-12-12.md`, `docs/review-log.md`, `docs/awaiting-author.md`, and the build output.

### 5.1 From the audit of 2026-12-12 (Medium and Low)

1. Forward clock jump runs all missed steps in one tick. Medium. `world/TimeDriver.java`, `sim/Simulation.java`. A `/time add` of many days can stop the server.
2. A ruler can order a building over a building of another village. Medium. `sim/placement/PlacementValidator.java`, `construction/PlacementService.java`.
3. A data pack with fewer levels throws `IndexOutOfBoundsException` at each block use. Low. `construction/SeatLocator.java`, `construction/PlacementService.java`.
4. An upgrade can cover the village centre. Low. `sim/placement/PlacementValidator.java`, `validateUpgrade`.
5. A moved bell creates a second village. Low. `sim/Villages.java`, `village/ReputationListeners.java`.

### 5.2 Open from `docs/issues.md`

- Labour multiplier accepts NaN. `Simulation.setLabourMultiplier`.
- Stockpile base capacity comes from defaults until the first building completes. `Village.java`.
- Food is hard-coded to the wheat field id. `DailyStep.java`.
- Missing tests: `SimClock` pause and backward clock, four-argument restore, `VillagesTest` ties, dead citizen fixture.
- Chronicle size is not checked on load.
- Build guard for `runGameTest` uses a string match. No guard fails when the match finds nothing (`build.gradle`).
- Save path is built by hand in `CivSavedData.load`.
- Definitions holder `DEFINITIONS` needs an ADR or a move. `Map.copyOf` loses order.
- Reputation listeners lack tests for TRADE, HURT_VILLAGER, KILL_GOLEM, the wandering trader, and disconnect.
- `HeroWatcher` has a side effect inside `filter`.
- Container rule gives false penalties for hopper drain. Author decision (`docs/awaiting-author.md`).
- Bell: creative withdrawal destroys overflow coins. Spectators are not blocked. No overworld check.
- Commands: missing tests for several paths. Overlay has no packet cap.
- Daylight gamerule: simulation stops when `advance_time` is off. Author decision.
- Ghost render uses cubes, not block models.
- Placement HUD: config changes apply at server start only.
- Legacy scan has no automated test with a real village.

### 5.3 Open from review of 1dac0b8

- `FleeHostilesGoal` has no line-of-sight check. Fixed in the wip branch, not on main.

### 5.4 Open from build output

- The build reports deprecated `makeMockServerPlayerInLevel` in five game test files. A warning only. The build passes.

### 5.5 Other checks

- `docs/to-be-tested.md` lists manual checks for plan 3 Task 8. None were run.
- Graph health check: the semantic layer of the knowledge graph is hand-written. See section 7.

## 6. Manual checks still open

From `docs/to-be-tested.md`:
- Run `/civ crown` in a vanilla village. The reply counts citizens and legacy buildings.
- Run `/civ build place civilizations:town_hall` and confirm. Plants and logs go first, then the ground levels, then the walls.
- Order a house and a wheat field. Both sites build in the same order.
- Go 1,000 or more blocks away. Run `/civ sim advance 1 days`. Return. The backlog applies with no visible lag spike.
- Run `/civ build upgrade <town hall id>`, then `/civ build finish`. The radius ring shows at 64.
- Deposit at the town hall lectern. The bell does not take coins.

## 7. Knowledge graph

- Output folder: `graphify-out/`. Ignored by git (`.gitignore`). It is not committed.
- Graph: 1771 nodes, 6690 edges, 86 communities. Files: `graphify-out/graph.json`, `graphify-out/graph.html`, `graphify-out/GRAPH_REPORT.md`.
- Inputs: 179 code files (AST, no model) and 32 documents. One image (`crown.png`) was skipped.
- The document layer was written by hand from the reading of the specs, plans, ADRs, and issues. It was not produced by parallel subagents. Its coverage is partial.
- Many community nodes are external library names (Minecraft, Brigadier, Gson). Filter them when reading the report.
- The ignore file is `.graphifyignore`. It excludes `build/`, `run/`, `test-server/`, `.gradle/`, `.claude/`, `gradle/`, `*.jar`, `graphify-out/`, `.tools/`, `.idea/`.

## 8. Proposed next tasks

Each task is about one commit, and about 30 to 60 minutes of agent work. Order is by value and risk.

### Task 1. Finish builder dispatch (plan 4 Task 7)

- Goal: review, compile, and test the wip branch, then merge it to main as a real commit.
- Files: `citizen/goal/BuildTaskGoal.java`, `construction/BuilderDispatch.java`, `world/CivServer.java`, `config/CivConfigModel.java`, `construction/WorldExecutor.java`, `citizen/CitizenEntity.java`, `src/gametest/.../citizen/BehaviourGameTest.java`. Write `docs/adr/0008-builders-apply-near-work-in-order.md`.
- Automatic test: `./gradlew.bat build` and `./gradlew.bat runGameTest`. The game tests `BehaviourGameTest` and `ExecutorGameTest` must pass.
- Manual: `runClient`, one builder, one house order. The builder walks to each item and swings. Blocks appear in order.

### Task 2. Limit the forward clock jump (audit item 1)

- Goal: a forward jump of the overworld clock runs at most one day of steps in one tick. The rest runs in later ticks.
- Files: `sim/SimClock.java`, `world/TimeDriver.java`, `sim/Simulation.java`.
- Automatic test: a unit test in `SimClockTest` for the cap. A game test in `TimeDriverGameTest` for a jump of 10 days.
- Manual: run `/time add 10000000` on a world with three villages. The server does not freeze.

### Task 3. Reject overlaps with other villages (audit item 2)

- Goal: a placement or an order is refused when its footprint overlaps a building, a construction job, or the centre buffer of another village.
- Files: `sim/placement/PlacementValidator.java`, `construction/PlacementService.java`, `sim/construction/ConstructionOrders.java`. A new value in the invalid reasons enum.
- Automatic test: a unit test in `PlacementValidatorTest`. A game test in `PlacementGameTest` with two bells 40 blocks apart.
- Manual: two bells close together. Order a house over a house of the other village. The order is refused.

### Task 4. Emigration that works (plan 6 Task 1)

- Goal: at approval below 20, one citizen leaves each day. The chronicle logs it. The population drops.
- Files: `sim/DailyStep.java`, `sim/Villages.java` or `sim/Village.java`, `sim/Citizen.java`, `sim/reputation` if needed.
- Automatic test: a unit test in `DailyStepTest` for emigration. A fast-forward equivalence test with low approval in `SimulationTest`.
- Manual: `/civ approval set 10`, then `/civ sim advance 3 days`. One citizen leaves each day.

### Task 5. Food from building effects (issues, plan 6 Task 2)

- Goal: food production comes from the effects of buildings. The hard-coded wheat field id is removed.
- Files: `sim/DailyStep.java`, `sim/Building.java`, `sim/Effects` (or where `foodPerDay` lives), `sim/construction` definitions.
- Automatic test: a unit test in `DailyStepTest` with a field effect and no hard-coded id.
- Manual: `/civ sim advance 1 days`, then `/civ debug village`. Food numbers match the fields built.

### Task 6. Fewer levels does not throw (audit item 3)

- Goal: a level that is missing in the definition is read safely. The seat uses the village centre. `blocksOf` returns an empty map.
- Files: `construction/SeatLocator.java`, `construction/PlacementService.java`.
- Automatic test: a unit or game test that loads a definition with one level and a village at level 2.
- Manual: edit the data pack to one level, run `/reload`. Right-click a block as the ruler. No exception in the log.

### Task 7. Upgrade cannot cover the centre (audit item 4)

- Goal: `validateUpgrade` checks the centre buffer and the road rule like `validate`.
- Files: `sim/placement/PlacementValidator.java`.
- Automatic test: a unit test in `PlacementValidatorTest` with a level 2 footprint over the centre.
- Manual: upgrade the town hall in a village where the level 2 footprint is larger. The upgrade is refused with a message.

### Task 8. Strikes at approval below 40

- Goal: citizens strike at approval below 40 (spec 5.5). A striking citizen does no labour. The flag clears above the limit.
- Files: `sim/DailyStep.java`, `sim/Citizen.java`, `sim/Approval.java`, `sim/construction` labour.
- Automatic test: a unit test in `DailyStepTest` for strike set and clear.
- Manual: `/civ approval set 30`. Builders stop in-world. `/civ approval set 60`. They resume.

## 9. Rules for the next work

- No code comments. Use names and tests. See `CLAUDE.md`.
- Each task has its own test. Run `./gradlew.bat build` before a commit.
- Document style: ASD-STE100, to about 80 percent.
