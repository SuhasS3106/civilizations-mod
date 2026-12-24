# Step 5a: Hit Prediction and Far Battles Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Armies fight without bodies, with a result that predicts normal Minecraft hits.

**Architecture:** `HitRules` copies the exact formulas. `Calibration` holds the numbers that come from movement. `FarBattle` runs in each simulation step of 20 ticks with zones. A second, small simulator with two dimensions is for the training in plan 7b.

**Tech Stack:** Java 25, JUnit, one game test.

**Spec:** M 4.6, 7.1, 8.3 (body limit); S 6.5, 9.1, 9.2, 9.5; D 12.7.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- One step with 240 soldiers and 20 craft takes less than 0.2 ms. More than 200 ms of battle work in one jump continues in the next ticks.
- Random numbers come from the battle id, the step number and the soldier id only.
- Permitted difference of a single hit: 0.01 health.
- Front limit 240 for each battle, shared in proportion. Server limit 320.

## Review Focus

- One side has 0 soldiers, or only crews with no weapon: the battle ends in one step.
- All archers have no ammunition: they fight in close combat or retreat.
- A battle with no possible hit (two squads that only hold): it pauses and does not use time for ever.
- Three kingdoms meet at one place: allies fight on one side, and a neutral army stays out.
- The save is made in the middle of a battle.

---

### Task 1: The exact part

**Files:** Create `M/sim/military/battle/HitRules.java`, `Hit.java`, `HitResult.java`; tests `T/sim/military/battle/HitRulesTest.java`, `G/military/SingleHitGameTest.java`.

**Produces:** `record Hit(double damage, boolean fromTheFront, int tickInStep)`; `record HitResult(double healthLost, boolean blocked, boolean stoppedByProtection, double lastDamage, int protectionTicks)`; `HitRules.apply(Hit, CombatValues, double lastDamage, int protectionTicks, boolean shieldRaised) -> HitResult`.

Order: shield, protection time (more than 10 of 20 ticks left: only the difference to the last damage), armour `clamp(armour - damage / (2 + toughness / 4), armour * 0.2, 20) / 25`, then protection by enchantments `clamp(protection, 0, 20) / 25`.

- [ ] Unit tests: damage 14 on armour 20 gives 6.7 within 0.05; damage 6 on armour 20 gives 1.9 within 0.05; `equalHitInTheProtectionTimeDoesNothing`; `strongerHitDoesTheDifference`; `shieldStopsAFrontHitOnly`.
- [ ] Game test `twoHundredCombinationsAgree`: 200 combinations with seed 1 of damage, armour, toughness, protection, shield and hit order, on a `SoldierBody` and in `HitRules`. Each difference is at most 0.01. It runs in each full game test run. Commit.

### Task 2: Calibration file

**Files:** Create `M/sim/military/battle/Calibration.java`, `Ground.java` (`OPEN, FOREST, NARROW, TOWN`), `M/data/CalibrationData.java`, `src/main/resources/data/civilizations/civ_calibration/default.json`, `T/tools/CalibrationTool.java` with its test, Gradle task `calibrate`.

**Produces:** `Calibration.of(WeaponClass, Ground) -> Values(double contact, double[] hitChance, double shieldShare, double gapTicks, double blastCount, double closingTicks)`; `hitChance` has 5 distances, linear between them; `CalibrationTool.main(csvFolder, outputFile)`.

- [ ] Tests: `hitChanceBetweenTwoDistances`, `unknownClassUsesTheNearestKnownClassAndLogs`, `toolReadsTheCsvOfPlan2a` (10 lines with 4 hits give 0.4), `sameInputGivesTheSameFile`.
- [ ] Make the first file from `build/battle-bench/battleBodies240.csv` of plan 2a. Commit.

### Task 3: Morale and claims

**Files:** Create `M/sim/military/Morale.java`, `M/sim/military/battle/Reach.java`; tests.

**Produces:** `Morale.change(MoraleInput) -> double`, `Morale.state(double) -> STEADY, SHAKEN, BROKEN` with limits 40 and 20 (first values); `Reach.fighters(int own, int enemy, double frontWidth, int attackInterval) -> int`, with a maximum of `attackInterval / 10` soldiers for one enemy. Plan 6 uses both also near a player.

- [ ] Tests: `lossesDecreaseMorale`; `deadLeaderCosts15`; `enemiesOnTwoSidesCost10`; `playerLeaderAdds10`; `winAdds10`; `holdOrderDelaysTheBreakButDoesNotStopIt`; `sixAgainstThreeGivesTwoForEachEnemy`; `gateOfFiveBlocksLimitsTheFront`. Commit.

### Task 4: The far battle

**Files:** Create `M/sim/military/battle/FarBattle.java`, `Zone.java` (`FRONT, SUPPORT, REAR, AIR, SEA`), `Battles.java`, `BattleReport.java`; tests `FarBattleTest`, `FarBattleStatisticsTest`; `docs/adr/0070-far-battles-predict-near-battles.md`. Modify `Simulation.java`, `TestPackTest`.

**Produces:** `Battles.start(state, armyA, armyB, place, step) -> Battle`; `Battles.advance(state, catalog, calibration, long step)`; `FarBattle.step(Battle, state, catalog, calibration, long step) -> BattleReport`; `BattleReport(int winnerSide, List<SoldierId> dead, List<SoldierId> missing, int steps, String reason)`.

- [ ] Unit tests:
  - `oneJumpEqualsManySteps` (1,200 steps); `saveInTheMiddleChangesNothing`; `livingDeadAndMissingAreTheStartNumber`
  - `armyBreaksBeforeAllDie`; `noAmmunitionMeansCloseCombat`; `noPossibleHitPausesTheBattle`; `emptySideEndsInOneStep`
  - `reserveEntersWhenSoldiersFall`; `270Against90GivesAFrontOf180And60`; `twoBattlesShareTheServerLimitOf320`
  - `neutralArmyStaysOut`; `alliesFightOnOneSide`; `airUnitIsHitOnlyByWeaponsThatReachAir`
- [ ] Statistics (1,000 battles each, fixed seeds): equal sides win 50 percent, plus or minus 4; for 5 to 20 soldiers, one more soldier never decreases the share of wins by more than 2 points; a narrow front helps the smaller side.
- [ ] `TestPackTest`: the test tank, aircraft and ship fight a far battle.
- [ ] Cost test `farStepCost`: 240 soldiers and 20 craft, mean below 0.2 ms after warm-up. Add it to `kingdomTickCost` as one battle for each four kingdoms. Commit.

### Task 5: The training simulator

**Files:** Create `M/sim/military/battle/arena/Arena.java`, `ArenaFighter.java`, `ArenaGround.java`, `ArenaResult.java`; test `ArenaTest`.

This simulator has real positions on a flat field with walls, forest and height. It is only for plan 7b and for tests of plan 6. The game does not use it.

**Produces:** `Arena.run(ArenaSetup, ArenaMind red, ArenaMind blue, long seed) -> ArenaResult`; `interface ArenaMind { ActionKind act(ArenaView view); }`; `enum ActionKind { HOLD, ATTACK, BLOCK, DODGE, COVER, BACK, HELP }` in `M/sim/military/mind/`. Plans 6 and 7b use the same enum.

- [ ] Tests: `sameSeedSameResult`, `wallStopsAnArrow`, `nobodyWalksThroughAWall`, `hitsUseHitRules`, `twelveAgainstTwelveTakesLessThanFiveMilliseconds`. Commit.

**Proof:** `twoHundredCombinationsAgree`, the statistics tests and the cost test pass.
