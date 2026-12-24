# Step 2a: Battle Load Test Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Prove with numbers that 240 soldiers with real Minecraft hits stay in the budgets, or show what fails.

**Architecture:** `SoldierBody` is a `Mob` with no goals. A bench script moves the bodies and makes them hit. The server part is a worldgen check, as `TickBenchCheck`. The client part is a debug command and a frame recorder.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, worldgen check harness.

**Spec:** M 8.3 to 8.5, S 10.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- All hits are real: `doHurtTarget`, arrow entities, armour, shields, knockback, protection time. No weapon gets `bypasses_cooldown`.
- Limits at p95: soldiers 13 ms, blasts 2 ms, total server tick 30 ms, longest tick 100 ms one time, 5 ms more for one frame, 16.7 ms for a frame at a view distance of 12 chunks, 100 KB each second for a player.
- 120 arrows in the air for each battle. An arrow of a soldier disappears 20 ticks after it lands. 2 blasts and 20 bullet rays in one tick.
- `SoldierBody` and `SoldierArrow` are for the game. `M/military/bench/` is only for the check and the debug command. No other code uses it.

## Review Focus

- A soldier dies during the measurement: a new one replaces it, and the number stays constant.
- A body goes to the Nether or is saved with a chunk: it must not come back after a restart.
- Knockback pushes a soldier off a cliff: it falls with normal physics.
- Bodies do not push each other. Thus, the script must never give one place to two soldiers.
- The server stops in the bench: the report shows FAIL and is not empty.

---

### Task 1: The light body

**Files:** Create `M/military/body/SoldierBody.java`, `M/military/body/SoldierArrow.java`, `C/military/SoldierRenderer.java`, `G/military/SoldierBodyGameTest.java`, `docs/adr/0065-light-soldier-bodies.md`. Modify `M/citizen/CivEntities.java`, `C/CivilizationsClient.java`.

**Produces:**
- `CivEntities.SOLDIER`: `EntityType<SoldierBody>`, size 0.6 by 1.9, tracking range 10 chunks
- `SoldierBody extends Mob`: `void walkTo(Vec3 place, double speed)`, `void hit(ServerLevel, LivingEntity)`, `void shoot(ServerLevel, LivingEntity, double spread)`, `void raiseShield(boolean)`, `boolean inKnockback()`
- `SoldierArrow extends Arrow` with `LANDED_TICKS = 20`

- [ ] Game tests in `SoldierBodyGameTest`:
  - `hasNoGoals`: `goalSelector` and `targetSelector` are empty after 20 ticks.
  - `swordHitEqualsAZombieWithTheSameSword`: the damage to an armoured target is equal within 0.01.
  - `secondEqualHitInTenTicksDoesNothing`, `raisedShieldStopsAnArrowFromTheFront`, `knockbackMovesTheBody`.
  - `bodiesDoNotPushEachOther`: two bodies 0.3 blocks apart do not move each other. A player still pushes them.
  - `landedArrowDisappears`: gone 20 ticks after it lands. `arrowHitsAFriend`: damage is above 0.
  - `isNotSaved`: `shouldBeSaved()` is false. `bodyDoesNotGoThroughAPortal`: it stays in its dimension.
  - `knockbackOffACliffIsANormalFall`: the body gets fall damage.
- [ ] Implement. `walkTo` sets the movement straight to the place with no path search, and stops while `inKnockback()`. Override `pushEntities` so that a soldier ignores soldiers. The renderer uses `CitizenModel` with an armour layer and held items.
- [ ] Commit: `feat(military): add the light soldier body`.

### Task 2: The server bench

**Files:** Create `G/worldgen/BattleBenchCheck.java`, `M/military/bench/BenchScript.java`, `M/military/bench/TickSections.java`, `T/military/bench/TickSectionsTest.java`. Modify `G/worldgen/WorldgenCheck.java`, `docs/testing.md`.

**Consumes:** `SoldierBody`, the fake player and percentile code of `TickBenchCheck` (move both to `G/worldgen/BenchSupport.java`).

**Produces:** checks `battleCitizens240`, `battleBodies80`, `battleBodies120`, `battleBodies160`, `battleBodies200`, `battleBodies240`, `battleBodies300` and `battleBlasts240`. `TickSections.time(Section, Runnable)` with `MOVEMENT, THINKING, HITS, ARROWS, BLASTS`, and `p50/p95/max(Section)`.

- [ ] Unit test: `percentilesOfAKnownList` (1 to 100 gives p50 = 50, p95 = 95, max = 100), `ticksWithoutASectionCountAsZero`, and `noTwoSoldiersGetOnePlace` for 240 places of `BenchScript`.
- [ ] Scene: two sides 24 blocks apart on the ground of the capital of the normal world, with 20 kingdoms active and 80 other citizens. For 240 bodies: 140 close combat and 100 archers, one half with iron armour, one quarter with shields. Scale the other sizes in proportion.
- [ ] `BenchScript`: each soldier keeps one target, stands 0.6 blocks from its friends, hits each 20 ticks, and shoots each 40 ticks. A dead soldier is replaced in the next tick.
- [ ] `battleBlasts240` adds 2 blasts each second and 20 rays each tick. `battleCitizens240` uses `CitizenEntity` and only reports.
- [ ] Measure 12,000 ticks after 200 warm-up ticks. Report each section, the total tick, the number of arrows, sent bytes, and used memory. Name the processor. FAIL if a limit in Global Constraints is exceeded, or if the live count changes. Write the report line FAIL "not complete" before the first tick, and replace it at the end. A stop in the middle thus shows FAIL.
- [ ] Write each attack as one CSV line in `build/battle-bench/<name>.csv`: `tick,weapon_class,distance,ground,hit,damage,blocked,stopped_by_protection`. Plan 5a reads this format.
- [ ] Run with seed 1 `"-PworldgenCheckFilter=battleBodies.*"`, alone, five times. Commit.

### Task 3: The client bench

**Files:** Create `M/command/BattleCommands.java`, `C/debug/FrameBench.java`. Modify `M/command/CivCommands.java`.

**Produces:** `/civ debug battle <size> [town]` and `/civ debug battle stop`; `FrameBench` writes `logs/frame-bench.txt` with p50, p95 and maximum frame time, before and during the battle.

- [ ] The command and the check use the same `BenchScript`. Game test `battleCommandMakesAndRemovesBodies`: 80 bodies, then 0 after `stop`.
- [ ] The command needs operator permission. The town scene uses the nearest settlement.
- [ ] Add the client run to `docs/to-be-tested.md`: 240 bodies, 10 minutes, open field and town, view distance 12, one and two players. Commit.

### Task 4: Decide

**Files:** Create `docs/battle-load-report.md`. Modify the index and `docs/issues.md`.

- [ ] Write the report: tables for all sizes, computer, settings, and which limits pass.
- [ ] If a limit fails, do the actions of M 8.3 in their order, one at a time, and measure again after each one. To remove fixed `Mob` work, use a mixin on `serverAiStep`, because it is `final`.
- [ ] If 200 bodies still fail, stop. Ask the author the question of M 8.3, action 5. Do not choose an answer.
- [ ] Commit the report.

**Proof:** `battleBodies240` and `battleBlasts240` pass in five runs, and the author sees a frame p95 below 16.7 ms.
