# Step 7: Near Battles and Calibration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The same battle runs with bodies near a player and as numbers far away, and the two agree.

**Architecture:** `SoldierBodies` follows the records, as `TrainBodies` does. `Handover` changes a battle between near and far. `HitRecorder` writes the near hits, and the calibration tool of plan 5a makes the numbers.

**Tech Stack:** Java 25, Fabric, worldgen check harness, game tests.

**Spec:** M 7.1, 8.3, 8.4; S 9.3 to 9.6, 14.4.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- The near battle is the truth. Change the calibration, never the near battle, to make a test pass.
- 240 bodies for each battle, 320 for the server. The limit of 80 for daily life stays separate.
- A battle becomes near when its area and 2 more chunks are active. It becomes far when its centre is not active.
- New bodies: not nearer than 64 blocks to a player, except after a teleport, login or respawn.
- Near to far waits a maximum of 40 ticks for arrows in the air. Then an arrow is a miss.
- Levels of detail: below 32 blocks, 32 to 96, above 96. They never change hits, health, orders or morale.
- Permitted differences: wins 15 points, survivors 15 percent of the start number, duration 25 percent, ammunition 20 percent.

## Review Focus

- A player goes in and out of the border each second: no healing, no free hit, no double soldier.
- `/kill`, the void or a data pack removes a body: only a real death kills the record.
- The server stops or crashes in the middle of a near battle.
- `/time add` or a skipped night during a near battle: the battle ignores it.
- A reserve soldier has no hidden place to appear: it comes from the border of the active area.

---

### Task 1: Bodies follow records

**Files:** Create `M/military/body/SoldierBodies.java`, `M/military/body/SoldierSync.java`, `M/military/body/Equipment.java`, `G/military/SoldierBodiesGameTest.java`, `docs/adr/0072-soldier-bodies-follow-the-record.md`. Modify `SoldierBody`, `CitizenBodies` (no citizen body for a soldier in an active army), `ReputationListeners`.

**Produces:** `SoldierBodies.tick(server, civ)`, `Optional<SoldierBody> body(SoldierId)`; `Equipment.wear(SoldierBody, UnitType)`, `Equipment.values(SoldierBody) -> CombatValues`.

- [ ] Game tests: `bodyStartsWithTheRecordedHealth` (7 of 20); `hitIsInTheRecordInTheSameTick`; `deathIsInTheRecordInTheSameTick`; `discardIsNotADeath`; `killCommandAndVoidAreDeaths`; `arrowOnAFriendCostsTwoMorale` (first value); `hitOnAnAllyLowersTheRelationByOneAndADeathByFive` (first values) and `startsNoWar`; `aDeadSoldierGetsNoBody`; `protectionTimeAndAttackTimeComeFromTheRecord`; `combatValuesIncludeEnchantments`; `reloadedChunkMakesNoSecondBody`; `guardGetsALightBodyInALargeBattle`; `enemyKillInAWarCostsNoReputation`. Commit.

### Task 2: Handover

**Files:** Create `M/military/battle/NearBattles.java`, `Handover.java`, `BodyPlaces.java`; tests `HandoverGameTest`, `T/military/battle/BodyPlacesTest.java`. Modify `Battles`, `TimeDriver`.

**Produces:** `Handover.toNear(server, Battle)`, `toFar(server, Battle)`; `NearBattles.active(server, Battle) -> boolean`.

- [ ] Tests: `farNearFarWithNoTimeChangesNothing` (the full record is equal); `tenChangesInTenSecondsHealNobody`; `sumOfSoldiersIsConstant`; `arrowInTheAirIsAMissAfter40Ticks`; `trappedSoldierStaysAtItsPlace`; `timeJumpDoesNotTouchANearBattle`; `serverRestartContinuesTheBattle`; `loadOfAnOlderSaveMakesNoDoubleSoldier` (a crash); `reserveWithNoHiddenPlaceComesFromTheBorder`; `bodiesAppearAtOnceAfterALogin`; `noBodyAppearsNearerThan64Blocks`; `neverTwoWaysForOneSoldier`. Commit.

### Task 3: Many bodies

**Files:** Create `M/military/body/Detail.java`, `M/military/body/BodyShares.java`, `C/military/FarSoldiers.java`; tests `BodySharesTest`, `DetailGameTest`. Modify `SoldierRenderer`, `SoldierDriver`, `CivConfigModel` (`battleBodyLimit` 240, `serverBodyLimit` 320, client setting `visibleSoldiers`).

- [ ] Tests: `sharesFollowTheNumbers` (270 and 90 give 180 and 60); `twoBattlesShare320`; `reserveSoldierAppearsBehindItsLine`; `soldierInContactHasNormalPhysicsAtAllDistances`; `levelChangesNoHit` (same seed, player at 10 and at 100 blocks: the same attack interval and damage).
- [ ] Draw soldiers above 96 blocks as one mesh for each squad. Show no items above 64 blocks. Commit.

### Task 4: Recorder and calibration

**Files:** Create `M/military/battle/HitRecorder.java`, `G/worldgen/BattlePairsCheck.java`. Modify `CalibrationTool`, `BattleCommands` (`/civ debug battle record`), `civ_calibration/default.json`, `docs/testing.md`.

- [ ] The recorder writes the CSV of plan 2a, with the real soldier AI. Checks run without a player who fights, on open ground, forest, narrow place and town.
- [ ] `./gradlew.bat calibrate` writes the data file. Commit the file with the seed and the date of the run.

### Task 5: The two ways agree

**Files:** Modify `BattlePairsCheck`, `docs/battle-load-report.md`, the index.

- [ ] Checks `pairs.*`: 5 against 5, 10 against 10, 10 against 6, archers against swords, armour against none, shields against archers, a gate. 100 near and 1,000 far battles each.
- [ ] Check `largePairs`: 100 against 100 and 120 against 80, 20 near and 1,000 far. The share of wins is only a report line.
- [ ] Check `changedPairs`: the small pairs with one change from near to far in the middle.
- [ ] If a pair is out of the limits after a new calibration, add one number to `Calibration` for the cause. Record it in the index.
- [ ] Measure how long one pair takes and write it into `docs/testing.md`. These checks run before each merge that changes combat, not in each test run.
- [ ] Run the bench of plan 2a with the real AI, 5 times, in the field and in the town. All limits of M 8.4 pass. Commit.

**Proof:** all pairs are in the limits, and 240 soldiers with the real AI are in the budgets.
