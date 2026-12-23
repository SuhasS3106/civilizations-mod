# Smarter Builders Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Builders choose sensible work, place every watched block themselves, and never teleport while a player watches.

**Architecture:** The backlog stays an ordered list. Pure classes in `sim/construction` find the open work and hold one claim for each builder. `BuilderDispatch` connects them to bodies, `BuildTaskGoal` does the movement, and a new goal takes citizens out of a place that will close.

**Tech Stack:** Java, Fabric, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-23-smarter-builders-design.md`

## Global Constraints

- Work only on branch `feat/smarter-builders`. Do not merge or push.
- No comments in Java. No attribution lines in commits.
- Eye reach 4.5 blocks. Backlog limit 64 for a watched site. Look ahead: the first three stages.
- Railway builders keep `NearWork`, their order and their grace time.
- Sites with no player near keep the present pacing.

## Review Focus

- The player leaves and comes back in the middle of a job: claims clear, and no item is lost or done twice.
- A builder dies with a claim: a different builder takes the item.
- The player demolishes or cancels a job while a builder works: the claim ends.
- A block that nobody can reach: the site continues with other work and does not stop.
- A saved backlog from before this change: it loads and builds.

---

### Task 1: Measure the behaviour

**Files:** Create `src/gametest/java/.../construction/BuilderBehaviourGameTest.java`; modify `src/gametest/resources/fabric.mod.json`.

- [ ] Test `watchedHouseIsBuiltOnlyByBuilders`: two builders, a 7 x 7 house with a floor, walls 4 high, an inner wall and a flat roof (more than 64 items). Each tick, record body jumps of more than 1.5 blocks and placed blocks with no builder within 6 blocks. Assert that both counts are 0, the backlog is empty, all blocks are correct and no scaffolding remains.
- [ ] Test `builderWalksAroundALongWallWithoutTeleporting`: a wall between the builder and its item, with a long way around. Assert no jumps, and that the item is placed.
- [ ] Run them on the present code. Expected: they fail with counts above 0. Record the counts. Commit.

### Task 2: Open work and claims

**Files:** Create `OpenWork.java`, `SiteClaims.java`, `WorkChooser.java` in `sim/construction`, with a unit test for each.

**Produces:**
- `OpenWork.of(List<WorkItem> backlog) -> List<OpenWork.Item>`, `record Item(WorkItem work, int stage)`
- `SiteClaims`: `claim(int citizen, WorkItem)`, `Optional<WorkItem> claimOf(int)`, `reached(int)`, `Map<Integer, WorkItem> reached()`, `finish(int)`, `release(int)`, `giveUp(int, long tick)`, `postpone(int, long untilTick)`, `hold(WorkItem, long untilTick)`, `boolean available(WorkItem, int citizen, long tick)`, `int failures(WorkItem)`, `retain(Collection<WorkItem>)`
- `WorkChooser.choose(Builder, List<OpenWork.Item>, SiteClaims, long tick) -> Optional<WorkItem>`

- [ ] Tests: a roof block waits for the wall next to it; the same layer is free in order; attachments wait for their neighbour; cleared columns open from the top; the fourth stage stays closed; a given-up item is free for others at once and for the same builder later; two builders choose different ends of a wall; an item in reach wins.
- [ ] Implement, run `./gradlew.bat test --tests "*sim.construction*"`, commit.

### Task 3: Construction clock

**Files:** Modify `sim/Simulation.java`, `world/TimeDriver.java`; test `JobCompletionTest`.

**Produces:** `Simulation.setWatchedSites(IntPredicate villageIdIsWatched)`

- [ ] Tests: a watched village stops at 64 waiting items; its job completes only after the backlog empties; a village that is not watched behaves as before.
- [ ] Implement, run, commit.

### Task 4: Reach, movement and dispatch

**Files:** Create `construction/BuilderReach.java`, `construction/StandFinder.java`; modify `BuildTaskGoal`, `BuilderDispatch`, `WorldExecutor`, `ScaffoldingSupport`, `BlockApplier`, `CitizenBodies`, `CivServer`, `CivConfigModel`.

**Produces:** `BuilderReach.fromFeet(x, y, z, BlockPos target, double reach) -> boolean`; config `builderEyeReach = 4.5`.

- [ ] Replace the prefix claims with `SiteClaims` for villages. Remove `rescue` and the catch-up path from `BuildTaskGoal`.
- [ ] Add tests: the player leaves and returns; a builder dies with a claim; a claimed item disappears; an item that cannot be reached does not stop the others.
- [ ] Change old tests only where the approved design changes the rule. Run `builder_dispatch*`, `builder_behaviour*` and `executor*`. Commit.

### Task 5: Ways out

**Files:** Create `citizen/goal/LeaveSiteGoal.java`, `construction/WayOut.java`; modify `TrapGuard`, `CitizenEntity`.

- [ ] Change the seal test: the builder has its AI, no exit exists, and it must leave with no jump. The opened wall must be complete at the end.
- [ ] Implement, run, commit.

### Task 6: Records and full check

- [ ] Write ADR 0062, update ADR 0008 and ADR 0035 with a pointer to it, and update `docs/issues.md` and `docs/to-be-tested.md`.
- [ ] Run `./gradlew.bat check`. Report the counts before and after.
