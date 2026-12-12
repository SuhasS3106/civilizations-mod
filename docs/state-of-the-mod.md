# State of the mod

Date: 2026-12-12. Branch: worktree-plan-2 (commit 04e2cbb). Same commit as main and sim-core.

This document records what the code does now. It lists the plan progress, the spec gaps, the open issues, and the build result.

## 1. What exists and works

### 1.1 Packages

- `src/main` (`io.github.suhass3106.civilizations`): the server mod.
  - `sim`: the pure simulation. It has no Minecraft imports. It holds villages, citizens, the treasury, taxes, approval, jobs, the daily step, the clock, and construction planning.
  - `sim/construction`, `sim/placement`, `sim/reputation`, `sim/debug`: subsets of `sim` for construction, placement rules, reputation, and debug actions.
  - `command`: the `/civ` commands and the server debug overlay.
  - `construction`: the world adapters. They place templates, clear terrain, lay roads, run the world executor, and scan legacy buildings.
  - `data`: building definitions read from datapacks.
  - `economy`: coins, the seat of government (bell and town hall), and exchange.
  - `village`: vanilla villager and golem watchers. They feed reputation events.
  - `network`: payloads and the server side of placement mode.
  - `persist`: codecs for the world state and the definitions.
  - `placement`: the confirm flow for placement.
  - `world`: saved data, the server holder, the time driver, and positions.
  - `mixin`: three mixins for villagers, iron golems, and players.
  - `config`: owo-config model and mapping of balance numbers.
- `src/client`: the client entry point, key bindings, and placement mode. Placement mode has a session, a ghost renderer, and a HUD. There are no royal screens yet.
- `src/gametest`: ten Fabric game tests. They cover commands, construction, data, economy, reputation, and time.
- `src/test`: JUnit unit tests for the simulation core and the codecs. It also has a template baker tool under `tools`.

### 1.2 Test counts

- Unit tests (`build/test-results/test`): 193 tests, 0 failures, 0 errors.
- Game tests are not run by `./gradlew build`. The build step `runGameTest` was not run in this check.

## 2. Progress against plans

Commit hashes come from `git log --oneline`.

### 2.1 Plan sim-core (`2026-12-07-sim-core.md`): done

| Task | Commits | Status |
|---|---|---|
| 1. Gradle project, comment ratchet, skill | cc12e0c | Done |
| 2. Core value types | a5bd5ea | Done |
| 3. Treasury and taxes | 2bebb5e | Done |
| 4. Job assignment | 7b3692d | Done |
| 5. Approval and daily step | 4f16c9b | Done |
| 6. Time and loop | cde7dd9 | Done |
| 7. Building definitions, planning, labour, stockpile | 7bea800 | Done |
| 8. Road network and placement validation | 930da23 | Done |
| 9. Reputation and crowning | 29b622e | Done |

Review fixes: d20efa6.

### 2.2 Plan adapters, persistence, commands (`2026-12-09-adapters-persistence-commands.md`): done

| Task | Commits | Status |
|---|---|---|
| 1. Core additions: clock, restore, labour, village lookup, debug actions | d6bc9ee | Done |
| 2. State codecs | 14fc061 | Done |
| 3. Config | 6d54ba1 | Done |
| 4. Saved data, server holder, time driver, game tests | b6e0b45, 4757c72 | Done |
| 5. Building definitions from datapacks | b3e20ec | Done |
| 6. Village discovery and reputation listeners | 668e081, 36215cc | Done |
| 7. Coins and seat of government | ed52815, fb728df | Done |
| 8. `/civ` commands and debug overlay | 02409f1, e57f321 | Done |

Fixes: 7237a20, cb50091, d965404.

### 2.3 Plan construction executor and placement (`2026-12-09-construction-executor-placement.md`): tasks 1 to 7 done, task 8 not done

| Task | Commits | Status |
|---|---|---|
| 1. Template value, salvage, work application, budget | ef32ff5 | Done |
| 2. Construction orders | 4a08911 | Done |
| 3. Templates: sources, baker, loader | 5f8635f | Done |
| 4. World terrain, roads, placement, legacy, seat | de0ff1e | Done |
| 5. Commands and payloads | 7ae1514 | Done |
| 6. World executor | 94f8c96 | Done |
| 7. Client placement mode, ghost, HUD | 4b05758 | Done |
| 8. Slice construction path check | none | Not done |

Task 8 needs a manual run in `runClient`. That run has no commit. This check did not run `runClient`.

### 2.4 Plan citizens (`2026-12-09-citizens.md`): not started

No commit matches a task of this plan. The code has only the citizen record from sim-core (`sim/Citizen.java`). It has fields for home, child, nitwit, and striking. It also has `VillagerConversion` and `NameGenerator`, which came from plan 2.

Missing parts:
- Citizen entity and body registry (tasks 3 and 4).
- Arrivals, child growth, raid event, and near-work claims (tasks 1 and 2).
- Behaviour when near, builders at work, raid defence (tasks 6 to 8).
- Slice citizen path check (task 9).

### 2.5 Plan royal screen (`2026-12-09-royal-screen.md`): not started

No commit matches a task of this plan. The `client` tree has no screens, no owo-ui XML, and no view package.

## 3. Spec coverage

Spec: `docs/superpowers/specs/2026-12-06-civilizations-slice-design.md`.

| Spec section | State |
|---|---|
| 5.1 to 5.4 layers, data model, building definitions, construction pipeline | Implemented. |
| 5.5 daily and continuous simulation | Taxes, food, approval, and labour exist. Food uses a hard-coded wheat field id. Population growth, strikes, and emigration have no logic in the daily step. The `striking` flag exists but nothing sets it. Gap, owned by plan 4 (growth) and no plan (strikes and emigration). |
| 5.6 reputation and crowning | Implemented for events, decay, and crowning. Hero of the village is partly done by `HeroWatcher`. Raid defence is not wired to approval. Plan 4 owns the raid work. |
| 5.7 citizens (actors) | Not implemented. Plan 4 owns it. |
| 5.8 economy | Coins, deposit, withdrawal, and exchange exist. |
| 5.9 client UI | Not implemented, except placement mode. Plan 5 owns the royal screen, the coronation screen, the reputation screen, and the toasts. The owo-ui medieval theme is in plan 5. |
| 5.10 persistence and config | Implemented. `schemaVersion` exists. Config covers the balance numbers. |
| 5.11 debug commands | Implemented. The `/civ` subcommands in the table exist. |
| 6 testing | Unit and game tests exist. Fast-forward equivalence test lacks approval, strike, and emigration cases. |

Spec items with no plan: strikes and emigration under 5.5. Add them to plan 4, or add a new plan.

## 4. Open items from `docs/issues.md`

Grouped by the plan that should fix them. Items marked "verify" are not confirmed in code.

### 4.1 Plan 4 (citizens)

- Reputation listener tests: TRADE, HURT_VILLAGER, KILL_GOLEM, wandering trader, `ServerPlayerMixin` injections, clearing on disconnect. `HeroWatcher` has no test.
- `HeroWatcher` has a side effect inside `filter`.
- The same-tick `openMenu` heuristic can use the wrong key with other mods.
- A player who takes an item and disconnects avoids the container penalty.
- Surface test hard-codes the y value.
- Strikes and emigration under 5.5 (new, see section 3).
- Food from building effects. `DailyStep` still counts the wheat field id (`DailyStep.java` line 33). `Effects.foodPerDay` and `Effects.jobSlots` remain unused.

### 4.2 Plan 5 (royal screen)

- Definitions: `Map.copyOf` loses order. The catalogue needs a stable order. Type keys live in `knownKey` and in a switch.
- Trader target editing: the UI must show the trader target as read-only. `JobAssigner.java` line 45 now rejects nitwit traders. Verify that the UI follows this rule.
- Bell: creative withdrawal destroys overflow coins. Spectators are not blocked. The bell has no overworld check. `ruledBy` uses `findFirst`.
- Ghost render: uses tinted cubes, not block models. Switch when the render API is clear.

### 4.3 Any plan

- `Simulation.setLabourMultiplier` accepts NaN and Infinity. The check is `multiplier <= 0`, which lets NaN through. Still open.
- Stockpile base capacity starts from `SimConfig.defaults()` in `Village.java` line 38. Still open.
- Missing tests: `SimClock` pause and backward clock, four-argument restore, `VillagesTest` ties, dead citizen fixture. Still open.
- Chronicle: trimming happens in `Village.java` line 62. Verify that loading also respects `CHRONICLE_SIZE`.
- Build guard: the build removes the `check` to `runGameTest` dependency by string match (`build.gradle` line 64). Add a guard that fails when no match is found.
- Save path: `CivSavedData.load` (line 61) still builds the file path by hand from the type id. Verify, and use the standard saved data path if one exists.
- Commands: advance test leaks a day into shared state. Missing tests for several command paths. `VillagerConversion.records` has an unused `SimConfig` parameter. Overlay packet volume has no cap. Crown command tries `ruledBy` first. Default village has no distance limit. `onVillage` catches `IllegalStateException` too broadly.
- Placement HUD: config changes take effect at the next server start.
- Legacy scan: no automated test with a real village. Check by hand with `/civ crown`.
- Reputation decay: `Reputation.java` uses `daysSinceContact`. Verify that the village stores the last contact. Issue may be closed.

### 4.4 Author decisions (no plan)

- Container rule: the net-count rule gives a false penalty for hopper drain. The author must decide.
- Daylight gamerule: the simulation stops when `advance_time` is off. The author must decide and record it in an ADR.
- Static `DEFINITIONS` holder: needs an ADR or a move to a per-server object.

## 5. Build health

- Command: `./gradlew build` in the plan-2 worktree.
- Result: BUILD SUCCESSFUL. Exit code 0.
- Unit tests: 193 run, 0 failed.
- Game tests: not run by this build. `runGameTest` was not run.
- `runClient` was not run.
