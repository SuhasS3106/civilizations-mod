# State of the mod

Date: 2026-12-13. Branch: main. This document replaces the state document of 2026-12-12. It describes main at commit 287ef7a.

This document records what the code does now. It lists the build result, the plan progress, the open issues, and the next tasks.

## 1. Build result

- Command: `./gradlew.bat build` in `E:\civilization mod`, on main at 287ef7a.
- Result: BUILD SUCCESSFUL. Exit code 0.
- Unit tests: 303 run, 0 failed, 0 errors, 0 skipped. Source: `build/test-results/test`.
- Checkstyle for main, test and gametest passed as part of the build.
- Game tests: see section 1.1.

### 1.1 Game tests

- Command: `./gradlew.bat runGameTest`.
- Result: not finished. The run hit the 10 minute cap (exit 124) with no summary.
- Before the cap, one game test failed: `citizen_bodies_game_test_missing_body_respawns_after_delay` ("no body yet on tick 402"). Open. Check it in `BehaviourGameTest` or the citizen game tests, or run that filter alone.
- Game test runs need more than 10 minutes. Run them in the background with no cap.
- `runClient` was not run. Manual in-game checks are open (section 6).

## 2. What is done and works

### 2.1 Packages

- `sim`: the simulation core. It has no Minecraft imports. It holds villages, citizens, the treasury, taxes, approval, jobs, the daily step, the daily account, the clock, reputation, and construction planning.
- `sim/construction`, `sim/placement`, `sim/reputation`, `sim/debug`: subsets of the core for construction, placement rules, reputation, and debug actions.
- `ui/view`: a pure view model, a diff of its parts, and a client model for the royal screen. It has no Minecraft imports.
- `command`: the `/civ` commands and the debug overlay.
- `construction`: the world adapters. They place templates, clear terrain, lay roads, run the world executor, scan legacy buildings, and dispatch builders.
- `citizen`: the citizen entity, body registry, schedule, and goals (flee, sleep, farm, stay in village, build).
- `village`: vanilla villager and golem watchers, the hero watcher, the raid outcome, and the crowning flow. They feed reputation and approval events.
- `economy`: coins, the seat of government (bell and town hall), and exchange.
- `network`, `placement`, `persist`, `world`, `mixin`, `config`, `data`: payloads, confirm flow, codecs, saved data, time driver, mixins, config, and building definitions from datapacks.
- `src/client`: key bindings, and placement mode with a ghost renderer and a HUD.
- `src/gametest`: Fabric game tests for commands, construction, citizens, data, economy, reputation, raids, heroes, and time.

### 2.2 Plan progress

Commit hashes come from `git log` on main. Task numbers follow the plan files in `docs/superpowers/plans/`.

| Plan | Status | Tasks done | Open tasks |
|---|---|---|---|
| 1. Sim core (`2026-12-07-sim-core.md`) | Done | 1 to 9 | none |
| 2. Adapters, persistence, commands (`2026-12-09-adapters-persistence-commands.md`) | Done | 1 to 8 | none |
| 3. Construction executor and placement (`2026-12-09-construction-executor-placement.md`) | Partly done | 1 to 7 | 8 (slice path check in game, manual) |
| 4. Citizens (`2026-12-09-citizens.md`) | Partly done | 1 to 8 | 9 (slice citizen path check, manual) |
| 5. Royal screen (`2026-12-09-royal-screen.md`) | Partly done | 1 (ca2f560), 2 (287ef7a) | 3 to 9 |
| 6. Approval, raids, open issues (`2026-12-12-approval-raids-issues.md`) | Partly done | 1 to 8 | 9 (commands, overlay, build guard, save path), 10 (issues and state document, in progress) |
| 7. Village growth (`2026-12-12-village-growth.md`) | Not started | none | 1 to 7 |

Evidence for the done tasks:

- Plan 3: ef32ff5, 4a08911, 5f8635f, de0ff1e, 7ae1514, 94f8c96, 4b05758.
- Plan 4: 509f205 (T1), ad2c06e (T2), 4f27909 (T3), 1050f41 (T4), ba02487 (T5), 1dac0b8 (T6), 1a895d7 (T7), ea2b9d1 (T8).
- Plan 5: ca2f560 (T1), 287ef7a (T2).
- Plan 6: 46d0f55 (T1), 213b7b5 (T2), a32a16a (T3), ea2b9d1 and 741518b (T4), a0c5de0 and 5165f1d (T5), b640327 (T6), 90eed34 (T7), 33baefc (T8).

### 2.3 Review fixes

- Each reviewed commit has a verdict in `docs/review-log.md`.
- Citizen defects from reviews were fixed in 839b917 and 83ccce3.

### 2.4 Branches and worktrees

- Branch `main`: current. Holds all work.
- Branch `sim-core`: no commit that main lacks. Nothing to merge.
- Branch `worktree-plan-2`, worktree `.claude/worktrees/plan-2`: no commit that main lacks. The worktree has no uncommitted changes.
- Branch `wip/builder-dispatch`: one commit (cffaec4) that main does not contain as is. It is based on an old main (365ba96). Its tree differs from main by 103 files, mostly removals of later work. Its builder files are superseded by 1a895d7. Four files hold test or tuning lines that main does not have: a `BehaviourGameTest` wait change, `FleeHostilesGoal` clip context, and two `@GameTest` timing values. These lines are not merged. Decide whether to keep them. The branch can be deleted.

## 3. Builders

- Builder dispatch is on main. Commit 1a895d7 holds it. It also holds the line-of-sight check of the flee goal.
- A builder walks to its due work item, swings, and then reports the item as reached.
- `BuilderDispatch` gives work from the backlog to idle builders through `NearWork`. An item that is already correct needs no labour.
- ADR 0008 records that builders apply near work in order.
- ADR 0009 records the own batch and forced chunks of behaviour game tests.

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
| 5.5 daily account | `DailyAccount` and the 7 day ledger exist. The royal screen does not read them yet. | Plan 5 Task 3 on. |
| 5.5 population growth | One citizen arrives when beds and food allow it. Growth of buildings is plan 7. | Done. |
| 5.6 reputation decay | Implemented. | Done. |
| 5.6 Hero of the village and raid defence | `HeroWatcher` and `RaidOutcomes` work. A defended raid adds an approval event in a ruled village. | Done. |
| 5.7 citizens as entities | Implemented on main: entity, bodies, looks, trades, goals. | Done. |
| 5.7 mood | Derived by `Mood.of`. See ADR 0011. | Done. |
| 5.8 economy | Coins, bell deposit, withdrawal, and exchange exist. The bell refuses spectators and other dimensions. Overflow coins drop at the feet. | Done. The `ruledBy` limit is open. |
| 5.9 royal screen, coronation screen, reputation screen, toasts | Pure view model exists. Payloads, requests, screens and toasts are not implemented. | Plan 5 Tasks 3 to 9. |
| 5.9 placement ghost and HUD | Implemented. The ghost uses cubes, not block models. | Done, with a known issue. |
| 5.10 persistence and config | Implemented. The ledger is an optional save field. | Done. |
| 5.11 debug commands | Implemented. Some paths lack tests. | Done, with open tests. |
| 6 testing: fast-forward equivalence | Tests cover approval, strike, emigration and the ledger. | Done. |
| 6 testing: integration in game | Game tests exist. Slice path check in game is not done. | Manual. |
| Trader rule | A TRADER target takes any citizen that is not a nitwit. | Author decision. See `docs/issues.md`. |
| Village growth and placement by AI (vision, later) | Plan document exists. Not implemented. | Plan 7. |

## 5. Known issues

Sources: `docs/issues.md`, `docs/audit-2026-12-12.md`, `docs/review-log.md`, `docs/awaiting-author.md`, and the build output.

### 5.1 From the audit of 2026-12-12

- Items 1 to 4 are fixed (commits 26d2bc7, cc7d75c, b4af94b, 8b841b6).
- Item 5 (moved bell creates a second village) is fixed by commit 784fa49. It has no game test that proves it yet.

### 5.2 Open from `docs/issues.md`

- Missing tests: `SimClock` pause and backward clock, four-argument restore, `VillagerConversion`, `VillagesTest` ties, dead citizen fixture.
- Build guard for `runGameTest` uses a string match. No guard fails when the match finds nothing (`build.gradle`). Plan 6 Task 9.
- Save path is built by hand in `CivSavedData.load`. Plan 6 Task 9.
- Reputation listeners lack tests for TRADE, HURT_VILLAGER, KILL_GOLEM, the wandering trader, and disconnect. Commit a0c5de0 adds some listener tests. Check the rest.
- Container rule gives false penalties for hopper drain. Author decision (`docs/awaiting-author.md`). Commit a0c5de0 changed the disconnect case.
- Bell: `ruledBy` uses `findFirst`. Only the first village can be a seat.
- Commands: missing tests for several paths. Overlay has no packet cap. Plan 6 Task 9.
- Daylight gamerule: simulation stops when `advance_time` is off. Author decision.
- Ghost render uses cubes, not block models.
- Placement HUD: config changes apply at server start only.
- Legacy scan has no automated test with a real village.
- Trader job target has no trade rule. Author decision.
- Builder reach may miss high roof items. Not confirmed.
- Rare `BehaviourGameTest` stall. Cause not found.

### 5.3 Open from build output

- The build reports deprecated `makeMockServerPlayerInLevel` in game test files. A warning only. The build passes.

### 5.4 Other checks

- `docs/to-be-tested.md` lists manual checks. None were run in this pass.
- Plan 7 decisions wait for the author. See `docs/awaiting-author.md`. The orchestrator accepted them provisionally.

## 6. Manual checks still open

See `docs/to-be-tested.md`. It lists the checks for each queue.

## 7. Knowledge graph

- Output folder: `graphify-out/`. Ignored by git (`.gitignore`). It is not committed.
- Graph: 1771 nodes, 6690 edges, 86 communities. Files: `graphify-out/graph.json`, `graphify-out/graph.html`, `graphify-out/GRAPH_REPORT.md`.
- The document layer was written by hand. Its coverage is partial.
- Many community nodes are external library names (Minecraft, Brigadier, Gson). Filter them when reading the report.
- The ignore file is `.graphifyignore`. It excludes `build/`, `run/`, `test-server/`, `.gradle/`, `.claude/`, `gradle/`, `*.jar`, `graphify-out/`, `.tools/`, `.idea/`.

## 8. Proposed next tasks

Each task is about one commit. Order is by value and risk. "Auto" means the task has an automatic test and needs no playtest.

1. Plan 7 Task 1: needs, switch and growth state. Files: `sim/*`. Auto.
2. Plan 7 Task 2: definition for a need, and growth orders. Files: `sim/construction/*`. Auto.
3. Plan 7 Task 3: site search on the road network, capped at 2000 placements. Files: `sim/placement/*`. Auto.
4. Plan 5 Task 3: royal screen payloads, map tiles and view sync. Files: `network/RealmPayloads.java`, `realm/*`. Auto (game tests).
5. Plan 5 Task 4: requests from the royal screen, validated on the server. Auto (game tests). Depends on item 4.
6. Plan 6 Task 9: command tests, overlay packet cap, build guard for `runGameTest`, save path in `CivSavedData.load`. Files: `command/*`, `build.gradle`, `persist/CivSavedData.java`. Auto.
7. Plan 7 Task 4 and Task 5: growth service adapter and commands. Auto (game tests). Depends on tasks 1 to 3.
8. Plan 5 Task 5: crowning at the bell and the reputation reply. Auto (game tests), with one manual check at the bell.
9. Plan 5 Task 6: completion toasts and hint toasts. Auto for the logic, manual for the look.
10. Plan 5 Tasks 7 to 9: client screens, theme and screenshots. Manual.

Blocked by author decisions: trader rule (`docs/issues.md`), daylight gamerule, container rule, plan 7 design decisions (`docs/awaiting-author.md`).

## 9. Rules for the next work

- No code comments. Use names and tests. See `CLAUDE.md`.
- Each task has its own test. Run `./gradlew.bat build` before a commit.
- Document style: ASD-STE100, to about 80 percent.
