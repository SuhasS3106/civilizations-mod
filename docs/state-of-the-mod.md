# State of the mod

Date: 2026-12-12. Branch: main. This document replaces the earlier analysis of commit 04e2cbb. Sections 3, 4 and 8 match main after queue 4.

This document records what the code does now. It lists the plan progress, the spec gaps, the open issues, the build result, and the next tasks.

## 1. Build result

- Command: `./gradlew.bat build` in `E:\civilization mod`, on main, after the fast-forward merge of `worktree-plan-2`.
- Result: BUILD SUCCESSFUL. Exit code 0.
- Unit tests: 221 run, 0 failed, 0 errors. Source: `build/test-results/test`.
- Checkstyle for main, test and gametest passed.
- Game tests are not run by `build`. The `runGameTest` task was not run in this check.
- `runClient` was not run. Manual in-game checks are open (section 6).

## 2. What is done and works

### 2.1 Packages

- `sim`: the simulation core. It has no Minecraft imports. It holds villages, citizens, the treasury, taxes, approval, jobs, the daily step, the daily account, the clock, reputation, and construction planning.
- `sim/construction`, `sim/placement`, `sim/reputation`, `sim/debug`: subsets of the core for construction, placement rules, reputation, and debug actions.
- `command`: the `/civ` commands and the debug overlay.
- `construction`: the world adapters. They place templates, clear terrain, lay roads, run the world executor, and scan legacy buildings.
- `citizen`: the citizen entity, body registry, schedule, and goals (flee, sleep, farm, stay in village, build).
- `village`: vanilla villager and golem watchers, the hero watcher, and the raid outcome. They feed reputation and approval events.
- `economy`: coins, the seat of government (bell and town hall), and exchange.
- `network`, `placement`, `persist`, `world`, `mixin`, `config`, `data`: payloads, confirm flow, codecs, saved data, time driver, mixins, config, and building definitions from datapacks.
- `src/client`: key bindings, and placement mode with a ghost renderer and a HUD.
- `src/gametest`: Fabric game tests for commands, construction, citizens, data, economy, reputation, raids, heroes, and time.

### 2.2 Plan progress

Commit hashes come from `git log` on main.

| Plan | Status | Evidence |
|---|---|---|
| 1. Sim core (`2026-12-07-sim-core.md`) | Done. All 9 tasks. | Commits cc12e0c to 29b622e. |
| 2. Adapters, persistence, commands (`2026-12-09-adapters-persistence-commands.md`) | Done. All 8 tasks. | Commits d6bc9ee to 02409f1, with fixes. |
| 3. Construction executor and placement (`2026-12-09-construction-executor-placement.md`) | Tasks 1 to 7 done. Task 8 (slice path check in game) not done. | Commits ef32ff5 to 4b05758. |
| 4. Citizens (`2026-12-09-citizens.md`) | Tasks 1 to 8 done. Task 9 (slice path check) not done. | Builders: 1a895d7. Raid wiring: ea2b9d1. |
| 5. Royal screen (`2026-12-09-royal-screen.md`) | Task 1 (core) done. Tasks 2 to 9 not started. | Commit ca2f560. |
| 6. Approval, raids, open issues (`2026-12-12-approval-raids-issues.md`) | Tasks 1 to 8 done. Tasks 9 and 10 open. | Commits 46d0f55 to 33baefc. |
| 7. Village growth (`2026-12-12-village-growth.md`) | Not started. Plan document only. | Commit d4276d5 is the plan. |

### 2.3 Review fixes

- Each reviewed commit has a verdict in `docs/review-log.md`.
- Citizen defects from reviews were fixed in 839b917 and 83ccce3.

## 3. Builders, flee goal and the wip branch

The builder dispatch is on main. Commit 1a895d7 holds it. It also holds the line-of-sight check of the flee goal.

- A builder walks to its due work item, swings, and then reports the item as reached.
- `BuilderDispatch` gives work from the backlog to idle builders through `NearWork`. An item that is already correct needs no labour.
- ADR 0008 records that builders apply near work in order.
- ADR 0009 records the own batch and forced chunks of behaviour game tests.
- The branch `wip/builder-dispatch` is old. It adds nothing that main does not have. It can be deleted.

Open points:
- `BehaviourGameTest` fails about 1 run in 8. See `docs/issues.md`.
- A high roof item can be out of builder reach. Not confirmed. See `docs/issues.md`.
- The slice path check in game (plan 3 Task 8, plan 4 Task 9) is not done. It is manual.

## 4. Slice spec status

Spec: `docs/superpowers/specs/2026-12-06-civilizations-slice-design.md`. Section numbers below refer to that spec.

| Spec section | State | Owner |
|---|---|---|
| 5.1 to 5.4 layers, data model, definitions, construction pipeline | Implemented on main. Definition files are validated and sorted by id. | Done. |
| 5.4 builders do the near work, in the world | Implemented on main. | Done. |
| 5.5 daily step: food | Food comes from building effects. | Done. |
| 5.5 daily step: strikes | Strikes set and clear in the daily step. | Done. |
| 5.5 daily step: emigration | One citizen leaves each day below the emigration threshold. The chronicle logs it. | Done. |
| 5.5 daily account | `DailyAccount` and the 7 day ledger exist. The royal screen does not read them yet. | Plan 5 Task 2 on. |
| 5.5 population growth | One citizen arrives when beds and food allow it. | Done. |
| 5.6 reputation decay | Implemented. | Done. |
| 5.6 Hero of the village and raid defence | `HeroWatcher` and `RaidOutcomes` work. A defended raid adds an approval event in a ruled village. | Done. |
| 5.7 citizens as entities | Implemented on main: entity, bodies, looks, trades, goals. | Done. |
| 5.7 mood | Derived by `Mood.of`. See ADR 0011. | Done. |
| 5.8 economy | Coins, bell deposit, withdrawal, and exchange exist. The bell refuses spectators and other dimensions. Overflow coins drop at the feet. | Done. The `ruledBy` limit is open. |
| 5.9 royal screen, coronation screen, reputation screen, toasts | Not implemented. | Plan 5 Tasks 2 to 9. |
| 5.9 placement ghost and HUD | Implemented. The ghost uses cubes, not block models. | Done, with a known issue. |
| 5.10 persistence and config | Implemented. The ledger is an optional save field. | Done. |
| 5.11 debug commands | Implemented. Some paths lack tests. | Done, with open tests. |
| 6 testing: fast-forward equivalence | Tests cover approval, strike, emigration and the ledger. | Done. |
| 6 testing: integration in game | Game tests exist. Slice path check in game is not done. | Manual. |
| Trader rule | A TRADER target takes any citizen that is not a nitwit. | Author decision. See `docs/issues.md`. |
| Village growth and placement by AI (vision, later) | Not started. | Plan 7. |

## 5. Known issues

Sources: `docs/issues.md`, `docs/audit-2026-12-12.md`, `docs/review-log.md`, `docs/awaiting-author.md`, and the build output.

### 5.1 From the audit of 2026-12-12 (Medium and Low)

Items 1 to 4 are fixed (commits 26d2bc7, cc7d75c, b4af94b, 8b841b6). Item 5 is open.

5. A moved bell creates a second village. Low. `sim/Villages.java`, `village/ReputationListeners.java`.

### 5.2 Open from `docs/issues.md`

- Missing tests: `SimClock` pause and backward clock, four-argument restore, `VillagesTest` ties, dead citizen fixture.
- Build guard for `runGameTest` uses a string match. No guard fails when the match finds nothing (`build.gradle`).
- Save path is built by hand in `CivSavedData.load`.
- Reputation listeners lack tests for TRADE, HURT_VILLAGER, KILL_GOLEM, the wandering trader, and disconnect.
- Container rule gives false penalties for hopper drain. Author decision (`docs/awaiting-author.md`).
- Bell: `ruledBy` uses `findFirst`.
- Commands: missing tests for several paths. Overlay has no packet cap.
- Daylight gamerule: simulation stops when `advance_time` is off. Author decision.
- Ghost render uses cubes, not block models.
- Placement HUD: config changes apply at server start only.
- Legacy scan has no automated test with a real village.

### 5.3 Open from build output

- The build reports deprecated `makeMockServerPlayerInLevel` in six game test files. A warning only. The build passes.

### 5.4 Other checks

- `docs/to-be-tested.md` lists manual checks. None were run.
- Graph health check: the semantic layer of the knowledge graph is hand-written. See section 7.

## 6. Manual checks still open

See `docs/to-be-tested.md`. It lists the checks for each queue.

## 7. Knowledge graph

- Output folder: `graphify-out/`. Ignored by git (`.gitignore`). It is not committed.
- Graph: 1771 nodes, 6690 edges, 86 communities. Files: `graphify-out/graph.json`, `graphify-out/graph.html`, `graphify-out/GRAPH_REPORT.md`.
- Inputs: 179 code files (AST, no model) and 32 documents. One image (`crown.png`) was skipped.
- The document layer was written by hand from the reading of the specs, plans, ADRs, and issues. It was not produced by parallel subagents. Its coverage is partial.
- Many community nodes are external library names (Minecraft, Brigadier, Gson). Filter them when reading the report.
- The ignore file is `.graphifyignore`. It excludes `build/`, `run/`, `test-server/`, `.gradle/`, `.claude/`, `gradle/`, `*.jar`, `graphify-out/`, `.tools/`, `.idea/`.

## 8. Proposed next tasks

Each task is about one commit. Order is by value and risk.

### Task 1. Royal screen view model (plan 5 Task 2)

- Goal: a pure view model, a diff of its parts, and a client model. It reads the ledger, mood, job stage and approval breakdown.
- Files: `ui/view/*`. Tests in `ui/view`.
- Automatic test: unit tests for the view and the diff.
- Manual: none.

### Task 2. Royal screen payloads and requests (plan 5 Tasks 3 and 4)

- Goal: payloads, map tiles, view sync and validated requests from the screen.
- Files: `network/RealmPayloads.java`, `realm/*`.
- Automatic test: game tests in `src/gametest/.../realm`.
- Manual: open the screen in `runClient` and order a building.

### Task 3. Crowning at the bell and toasts (plan 5 Tasks 5 and 6)

- Goal: the coronation offer at the bell and completion toasts.
- Files: `village/CrowningFlow.java`, `economy/SeatInteraction.java`, `realm/Notifications.java`.
- Automatic test: game tests for the crown flow.
- Manual: ring the bell in an eligible village. The offer shows.

### Task 4. Client screens (plan 5 Tasks 7 to 9)

- Goal: theme, royal key, screens and screenshots.
- Files: `src/client/.../screen/*`, `src/client/.../theme/*`.
- Automatic test: the client game test of screenshots.
- Manual: look at each screen.

### Task 5. Trader rule and bell seats

- Goal: the author decides the trader rule. Then fix `ruledBy` so that each village of a kingdom can be a seat.
- Files: `sim/JobAssigner.java`, `sim/Villages.java`.
- Automatic test: unit tests for both rules.
- Manual: ring the bell of a second village of one kingdom.

### Task 6. Plan 6 Tasks 9 and 10

- Goal: command tests, overlay cap, build guard and save path. Then the issue and state documents.
- Files: `command/*`, `build.gradle`, `persist/CivSavedData.java`.
- Automatic test: `./gradlew.bat build` and `runGameTest`.
- Manual: none.

## 9. Rules for the next work

- No code comments. Use names and tests. See `CLAUDE.md`.
- Each task has its own test. Run `./gradlew.bat build` before a commit.
- Document style: ASD-STE100, to about 80 percent.
