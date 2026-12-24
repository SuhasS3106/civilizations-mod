# State of the mod

Date: 2026-12-13. Branch: main. This document replaces the state document of 2026-12-13 (287ef7a). It describes main at commit 9a520f2.

This document records what the code does now. It lists the build result, the plan progress, the author playtest bugs, the open issues, and the next tasks.

## 1. Build result

- Command: `./gradlew.bat build` on main at 9a520f2.
- Result: BUILD SUCCESSFUL. Exit code 0. Checkstyle passed for main, test and gametest.
- Unit tests: 334 run, 0 failed, 0 errors, 0 skipped. Source: `build/test-results/test`. The test task was up to date, so the results come from the last run on the same Java code.
- Game tests: not run in this pass. See section 5.3.

## 2. Plan progress

Task numbers follow the plan files in `docs/superpowers/plans/`. SHAs come from `git log` on main. Plans 1 and 2 have no SHAs in this document. Their tasks are in the early history.

| Plan | Status | Tasks done | Open tasks |
|---|---|---|---|
| 1. Sim core (`2026-12-07-sim-core.md`) | Done | 1 to 9 | none |
| 2. Adapters, persistence, commands (`2026-12-09-adapters-persistence-commands.md`) | Done | 1 to 8 | none |
| 3. Construction executor and placement (`2026-12-09-construction-executor-placement.md`) | Partly done | 1 to 7 (ef32ff5, 4a08911, 5f8635f, de0ff1e, 7ae1514, 94f8c96, 4b05758) | 8: slice path check in game (manual) |
| 4. Citizens (`2026-12-09-citizens.md`) | Partly done | 1 to 8 (509f205, ad2c06e, 4f27909, 1050f41, ba02487, 1dac0b8, 1a895d7, ea2b9d1) | 9: slice citizen path check (manual) |
| 5. Royal screen (`2026-12-09-royal-screen.md`) | Partly done | 1 (ca2f560), 2 (287ef7a), 3 (ff8fbb9), 4 and 5 (cf917c6), 6 logic (be22d2e) | 6: toast display. 7: client theme and client model screens. 8: client screens. 9: screenshots (manual) |
| 6. Approval, raids, open issues (`2026-12-12-approval-raids-issues.md`) | Partly done | 1 (46d0f55), 2 (213b7b5), 3 (a32a16a), 4 (741518b, ea2b9d1), 5 (a0c5de0, 5165f1d), 6 (b640327), 7 (90eed34), 8 (33baefc), 9 in part (fe29422: overlay cap, build guard) | 9: save path in `CivSavedData.load` is still built by hand. 10: this document and `docs/issues.md` are kept current |
| 7. Village growth (`2026-12-12-village-growth.md`) | Partly done | 1 (b5db39a), 2 (0ec7bce), 3 (1182f64, fix 9040bac), 4 (e249487), 5 (51819a0) | 6: royal screen growth switch and status. 7: growth hint done; slice growth path check is manual (`docs/to-be-tested.md`). Open question on the FOOD need, see section 4 |

Note: the plan files have no ticked checkboxes. This table comes from the commit history, not from the plan files.

## 3. Builders

- Builder dispatch is on main. Commits 1a895d7 and 0c671cf hold it.
- `BuilderDispatch` gives work from the backlog to idle builders through `NearWork`. An item that is already correct needs no labour.
- A builder walks to its work item, swings, and then reports the item as reached.
- ADR 0008 records that builders apply near work in order.
- ADR 0009 records the own batch and forced chunks of behaviour game tests.

### 3.1 Author playtest report

- The author reports that the spawn command works, but the author does not know where the builders went.
- The author reports that `/civ build place civilizations:town_hall` does not place the town hall, even in a cleared area near the path.

## 4. Author decisions and new templates

### 4.1 Blocked by the author

- Trader job rule: a TRADER target takes any citizen that is not a nitwit (`docs/issues.md`).
- Container rule: the net-count rule gives a false penalty for hopper drain (`docs/awaiting-author.md`).
- Daylight gamerule: the simulation stops when `advance_time` is off (`docs/issues.md`).
- Plan 7 design decisions: accepted provisionally on 2026-12-12 (`docs/awaiting-author.md`).
- Plan 7 FOOD need: must growth stop the need when no farmer is available?
- Royal screen: flat map or painted view. Must the mod support more than one ruled village?

### 4.2 New author templates

- Town hall levels 3 to 5: ASCII sources exist in `src/main/templates/town_hall/`. No `.nbt` file is baked. `src/main/resources/data/civilizations/structure/town_hall/` holds only levels 1 and 2. `civ_building/town_hall.json` defines only levels 1 and 2.
- Train station: sources exist in `src/main/templates/train_station/` (levels 1 to 5). No `.nbt` file, no building definition, and no code reference exists.
- Warehouse: sources exist in `src/main/templates/warehouse/` (levels 1 to 5). No `.nbt` file, no building definition, and no code reference exists.
- The bake step is `./gradlew bakeTemplates` (ADR 0003). Costs and requirements for each new level need the author's values.

## 5. Open issues

Sources: `docs/issues.md`, `docs/audit-2026-12-12.md`, `docs/review-log.md`, `docs/awaiting-author.md`, `docs/to-be-tested.md`, and the build output.

### 5.1 From the playtest

- Town hall placement refused near a path (see section 3.1).
- Spawned builders have no visible location report (see section 3.1).

### 5.2 Code issues

- Bell: `ruledBy` uses `findFirst`. Only the first village can be a seat.
- Commands: some paths throw `IllegalStateException` out of the command framework, for example `CoinsCost.pay`.
- Missing tests: `SimClock` pause and backward clock, four-argument restore, `VillagesTest` ties, `VillagerConversion`, dead citizen fixture.
- Reputation listeners: no tests for TRADE, HURT_VILLAGER, KILL_GOLEM, the wandering trader, and disconnect. `ServerPlayerMixin` injections have no test.
- Placement: the HUD takes cost from the start payload. A config change applies at the next server start.
- Ghost render uses tinted cubes, not block models.
- Legacy scan has no automated test with a real village.
- Builder reach may miss high roof items. The reach is measured from the feet (3.5 blocks). Not confirmed.
- Rare `BehaviourGameTest` stall. The likely cause was fixed: tests never unforce chunks (see `docs/issues.md`). Check it again if a stall shows.
- Build guard for `runGameTest` uses a string match. The guard does not fail when the match finds nothing.
- (done) save path in `CivSavedData.saveFile`.
- Deprecated `makeMockServerPlayerInLevel` in game test files. A warning only.

### 5.3 Test harness

- The full `runGameTest` hang is fixed: tests no longer unforce chunks (see `docs/issues.md`). Two citizen tests still fail in some full runs.
- `config/civilizations.json5` keeps old defaults until the file is edited or deleted.
- `runGameTest` was not run in this pass. Game test runs need more than 10 minutes. Run them in the background with no cap.

### 5.4 Manual checks

See `docs/to-be-tested.md`. None were run in this pass.

## 6. Branches and worktrees

- Author work committed on main as 9a520f2 (`chore: commit author templates and playtest notes`). The templates and the playtest notes are not edited.
- Worktrees removed: `agent-a086c9b8f50097c5a`, `agent-a8dd484558a9a8d8e`, `agent-aaa9409a83868f37e`, `agent-af6db6cb075f7933a`, `plan-2`. Each had 0 commits ahead of main and no changes. No worktree was skipped.
- Branches kept (0 commits ahead of main): `worktree-agent-*`, `worktree-plan-2`, `sim-core`. No branch was deleted.
- Branch `wip/builder-dispatch` (commit cffaec4): superseded by main. Main has the same `BuilderDispatch.java` and `BuildTaskGoal.java` (equal apart from line endings). The branch was not merged. Before deleting it, check the test tuning lines in `BehaviourGameTest`, `FleeHostilesGoal`, and the two `@GameTest` timing values. This check was not done in this pass.

## 7. Knowledge graph

- Output folder: `graphify-out/`. Ignored by git. It is not committed.
- Last full build: 2026-12-12. Graph: 1771 nodes, 6690 edges, 86 communities.
- Incremental update for `src/` and `docs/` was not run in this pass. The update was not quick under the current usage limit.
- Many community nodes are external library names (Minecraft, Brigadier, Gson). Filter them when reading the report.
- The ignore file is `.graphifyignore`.

## 8. Proposed next tasks

Each task is one commit. The order is by value and risk. "Auto" means the task has an automatic test. A task marked manual needs a playtest.

1. Town hall placement refused near a path (author bug). Reproduce with a game test in a cleared area next to a path, then fix the rule that refuses it. Files: `sim/placement/PlacementValidator.java`, `construction/PlacementService.java`. Auto (game test).
2. Builder location report (author bug). The spawn reply gives the builder id and position. `/civ citizen list` shows where each builder is. Files: `command/CivCommands.java`, `citizen/*`. Auto (command test).
3. Bake and define the new templates: town hall levels 3 to 5, train station, warehouse. Run `bakeTemplates`. Add definitions in `civ_building/`. Costs and requirements need the author's values. Files: `civ_building/*.json`, `structure/*`. Auto (`BuildingDefinitionsGameTest`, `DefinitionCodecsTest`).
4. Plan 6 task 9: build the save path in `CivSavedData.load` from one helper. Files: `persist/CivSavedData.java`. Auto (persist test).
5. Reputation listener tests: TRADE, HURT_VILLAGER, KILL_GOLEM, wandering trader, disconnect. Files: `village/ReputationListeners.java`, its tests. Auto.
6. Bell seat: `ruledBy` returns the village of the bell, not the first village. Files: `economy/SeatInteraction.java`, `sim/Villages.java`. Auto.
7. Missing sim tests: clock pause and backward clock, four-argument restore, `VillagesTest` ties. Files: `sim/SimClockTest.java`, `sim/VillagesTest.java`. Auto.
8. Plan 7 task 6: royal screen growth switch and status. Files: `ui/view/*`, `network/RealmPayloads.java`. Auto (view model tests).
9. Test harness: print the names of tests still running after a time limit, to find the hang in batch 2. Files: `build.gradle`, game test support. Auto: no. Check with a full `runGameTest` run.
10. Plan 5 tasks 6 to 9 and plan 7 task 7: toast display, client screens, screenshots, and the growth slice path. Manual.

Blocked by the author: see section 4.1. Do not start tasks that depend on those decisions.

## 9. Rules for the next work

- No code comments. Use names and tests. See `CLAUDE.md`.
- Each task has its own test. Run `./gradlew.bat build` before a commit.
- Document style: ASD-STE100, to about 80 percent.

## Flags and politics (plan 7)

The sim core is in place. Each part has unit tests.

- Settlement flag: crafted from a grid. The king amount is 16 of each slot and the kingless amount is 64.
- Flag planting: a right-click plants the flag on dry, even ground in the Overworld, 400 blocks from every settlement and flag (ADR 0064). The nearest settlement of a king sends 5 adults. A kingless player gets a new kingdom and 5 settlers. The town hall is not automatic yet, and the settlement has no land on the map yet.
- Relations: each pair of kingdoms has a value from -100 to 100. Personality, trade and alliance rules apply. Borders do not change the relation yet.
- NPC kings: the tax rule and the flag rule. Staffing, public services and outposts are not done.
- Annexation: the price, the refusals, the join and the relation events. The offer button is not built.
- Revolt: five days of unrest below 15 approval removes the crown. The ruler becomes an exile.
- Commands: `/civ relation get|set`, `/civ kingdom revolt <id>` and `/civ flag give`.

Open work is in `docs/to-be-done.md`. Manual checks are in `docs/to-be-tested.md`.
