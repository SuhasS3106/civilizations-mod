# Step 6: Soldier AI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Guards fight as a group with fixed rules that soldiers use later without a change.

**Architecture:** The squad decides what: enemies, claims, formation, morale. The soldier decides how. Both are plain Java in `sim/military/mind/`. `SoldierDriver` connects them to a body, a citizen body for guards now and a light body in plan 7.

**Tech Stack:** Java 25, JUnit, game tests.

**Spec:** S 4.2, 5 to 8, 10.2, 14.1 to 14.3; D 5, 12.1, 12.3, 12.5.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- A squad looks for enemies one time each 10 ticks. A soldier decides at a change, or each 10 ticks. Not all in the same tick.
- A maximum of 8 path searches in one tick for the server. One soldier starts a maximum of one search each 10 ticks.
- A failed goal is tried again only after the enemy moved, a block changed near the way, or 200 ticks passed.
- No teleport. No timeout counts as a success. `isDone()` never means "arrived": read `Path.canReach()` and the real distance.
- Sight: 48 blocks in the day, 24 at night, one half in a forest. Guards against monsters: 24. A gunshot is heard at 100 blocks.
- An archer does not shoot if a friend is directly in front of it. An arrow hits each body in its way.
- The limits of S 14.3 for idle, blocked, wasted hits and queues.

## Review Focus

- A guard first sees a zombie at 4 blocks: it attacks and does not flee.
- The enemy is a player who flies, or stands on a pillar: no search without end.
- A guard dies in the fight: the weapons of the others do not change.
- An alarm at night with all guards asleep.
- The squad leader is the only soldier left.

---

### Task 1: Measure the guards of today

**Files:** Create `M/military/FightCounters.java`, `G/military/SoldierSceneGameTest.java`, `G/military/Scenes.java`.

**Produces:** `FightCounters` with one counter for each row of S 14.3; `Scenes.open`, `door`, `bridge`, `pillar`, `pit`, `closedWall`.

- [ ] Write the scenes of S 14.2 that need one to eight soldiers, with the current guards. Run them. Record the counts in `docs/issues.md`. Expected: several fail. Mark them `manualOnly` until the task that repairs them. Commit.

### Task 2: The soldier decides

**Files:** Create in `M/sim/military/mind/`: `SoldierMind`, `RuleMind`, `SoldierView`, `SoldierAction`, `SquadPlan`, `Blocked`, `FailedGoals`; tests `RuleMindTest`, `BlockedTest`.

**Produces:**
- `interface SoldierMind { SoldierAction decide(SoldierView view, SquadPlan plan); }`
- `sealed interface SoldierAction`: `GetOut, FallBack(Vec3d), Hit(int target), Shoot(int target), GoToSlot(int target, int slot), TakeClaim(int target), GoToPlace(Vec3d), Watch(double yaw), Patrol(Vec3d), RaiseShield, ReportTrapped`; `ActionKind kind()` uses the enum of plan 5a (`Watch`, `Patrol`, `GetOut` and `ReportTrapped` give `HOLD`)
- `record SoldierView` with the 48 inputs of D 12.5 as named fields, and the facts for the rules: `inDanger`, `path` (`GOOD, PARTIAL, NONE, STUCK`), `claim`, `lineToTarget`, `friendInFront`
- `record SquadPlan(Order order, Map<SoldierId, Vec3d> places, Map<SoldierId, Integer> claims, Vec3d retreat, MoraleState morale)`

- [ ] Tests: one for each of the 8 rows of S 6.1, in order, and `earlierRowWins` for each pair of neighbours; one for each of the 7 rows of S 6.6; `archerStepsBackAtSixBlocks`; `archerWithAFriendInFrontDoesNotShoot`; `onlyArchersAttackCreepers`; `failedGoalWaits200Ticks` and `movedEnemyPermitsANewTry`; `knockbackIsNotBlockedFor20Ticks`. Commit.

### Task 3: The squad decides

**Files:** Create `SquadMind`, `EnemyClaims`, `KnownEnemies`, `Formations`, `TargetScore` in the same package; tests for each.

**Produces:** `SquadMind.plan(Squad, KnownEnemies, SquadGround, long tick) -> SquadPlan`; `EnemyClaims.max(int attackInterval, boolean strong)`, `assign(...)`; `Formations.places(String formation, int count, Vec3d point, double yaw, SquadGround) -> List<Vec3d>` for `column, line, loose, arc`; `interface SquadGround { boolean canStand(Vec3d); boolean narrow(Vec3d); double height(Vec3d); }`.

- [ ] Tests: `sixSoldiersAndThreeEnemiesGiveTwoClaimsEach`; `deadEnemyReleasesClaimsAtOnce`; `strongEnemyGetsTwoMoreClaims`; `almostEqualEnemiesCauseNoChange`; `squadsOfOneSideShareClaims`; `lastKnownPlaceKeepsItsAge`; `twoSoldiersSearchTheOthersHold`; `badGroundMovesThePlace`; `doorGivesAnArcInside`; `retreatChangesHalves`; `woundedSoldierChangesPlace` (below 30 percent health); `flexibleSquadReturnsToItsOrder` and `strictSquadHolds`; `unreachableEnemyIsReportedWithAReason`; `flyingPlayerCausesNoNewSearchFor200Ticks`; `lastSoldierLeadsTheSquadAlone`. Commit.

### Task 4: One good guard

**Files:** Create `M/military/SoldierDriver.java`, `M/military/PathBudget.java`, `M/citizen/goal/GuardGoal.java`. Modify `CitizenEntity`, `CitizenTargets`, `FleeHostilesGoal`, `AttackTargetGoal` (only for citizens with an axe after this), `PatrolGoal`, `Hostility`.

- [ ] `GuardGoal` replaces attack and patrol for guards. It asks for each tick (`requiresUpdateEveryTick`), so the interval of 20 is really 20 ticks. The weapon is saved in the soldier record.
- [ ] Game tests: `guardAttacksAZombieAtFourBlocks`; `weaponStaysWhenAGuardDies`; `patrolSkipsAClosedPoint`; `noSecondSearchForTheSameFailedPath`; `guardInAPitReportsTrapped` and joins after a block opens the way; `hitIntervalIsTwentyTicks`. The three manual guard tests in `docs/testing.md` pass 20 times: then remove `manualOnly`. Commit.

### Task 5: The garrison

**Files:** Create `M/military/Garrisons.java`, `M/sim/military/Alarm.java`; tests. Modify `DoorwayTraffic` (sides), `CitizenSchedule`, `FleeHostilesGoal`, `GolemSpawns` if golems must join.

**Produces:** `Garrisons.of(state, village) -> Army` (guards are its first squad); `Alarm.active(state, villageId)`, `raise`, `end`.

- [ ] Game tests: `sixGuardsDivideThreeEnemies`; `noQueueAtADoor`; `enemyNeverGetsTheRightOfWay`; `archerShootsTheEnemyOnAPillar`; `noArcherMeansCover`; `alarmWakesTheSleepingShift`; `alarmEndsAfterTheSearch`; `civiliansRunFromEnemySoldiers`; `golemFightsEnemySoldiersInItsSettlement`; `guardsOpenFenceGates` and `nobodyClimbsWalls`.
- [ ] Run all scenes of Task 1 with the limits of S 14.3. Write the counts before and after into `docs/issues.md`. Run `kingdomTickCost` and the bench of plan 2a: the thinking section is below 3 ms at p95. Commit.

**Proof:** all scenes are in the limits, and the thinking of 240 soldiers is below 3 ms at p95.
