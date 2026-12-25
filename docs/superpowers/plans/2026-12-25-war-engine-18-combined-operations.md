# Step 18: Combined Operations Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Soldiers, guns, tanks, ships and aircraft help each other, and commanders use plans with more than one phase.

**Architecture:** A squad that needs help writes one request. The commander gives it to the nearest free squad that can answer, in all domains. A battle plan is a data file with phases and conditions. It extends the strategies of step 7b.

**Tech Stack:** Java 25, Fabric, JUnit, game tests, the battle arena of `sim/military/battle/arena`.

**Spec:** M 4.1, 4.3 to 4.6, 7.6, 10 (step 16); D 2.4, 12.

**Gate:** Step 17 is complete.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- The commander knows only what its side can see. The difficulty changes the skill, not the information.
- If the best score is too low, the commander holds or retreats.
- Code compares capabilities, not unit names. A new unit answers requests through its data.
- Far battles: 240 soldiers and 20 craft take less than 0.2 ms for each step of 20 ticks.

## Decisions of the agent

- A request ends after 600 ticks (first value), or when its target is gone. One squad has a maximum of one open request.
- `civ_strategy` gets the optional field `phases`. The existing files with no phases stay valid.
- "Suggested plan" for the player is the last task. It gives a list with a command. The map screen waits for step 10.

## Review Focus

- The squad that answers is destroyed on its way: the request opens again.
- Two commanders of allies both answer the same request: only one does it.
- The player gives an order to a squad that has a phase of a plan: the order of the player wins, and the plan continues without the squad or stops.
- The beach is taken by the enemy while the ships are on their way: they stop outside the range and select a different beach or return.
- Paratroopers fall over water, lava or a town of an ally.

---

### Task 1: Requests

**Files:** Create `M/sim/military/tactic/HelpRequest.java`, `HelpRequests.java`; `T/sim/military/tactic/HelpRequestsTest.java`. Modify `Battle`, `SquadMind`, `Commander`, `MilitaryCodecs`.

**Produces:** `record HelpRequest(int id, int squadId, Vec3d place, Target target, long tick, OptionalInt answeredBy)` with `Target { SOLDIERS, CRAFT, STRUCTURE, AIRCRAFT, SHIP, OBSTACLE }`; `HelpRequests.ask(...)`, `assign(state, rules, battle)`, `close(...)`; the unit data field `answers`, a list of targets.

- [ ] Tests: `suppressedSquadAsks`; `squadThatReachesItsTargetDoesNotAsk`; `nearestFreeSquadAnswers`; `gunAnswersWithFire`; `aircraftOnSupportAnswers`; `shipNearTheCoastBombards`; `engineerOpensAWall`; `lostHelperOpensTheRequestAgain`; `oneHelperForOneRequest`; `fireStopsWhenFriendsAreNear`; `alliesShareRequests`; `requestSurvivesSaveAndLoad`. Commit.

### Task 2: Battle plans

**Files:** Create `M/sim/military/tactic/BattlePlan.java`, `PlanPhase.java`, `PlanProgress.java`; tests. Modify `Strategy`, `Strategies`, `Condition`, `Appeal`, the codec of strategies; data `bombard_then_attack.json`, `front_and_side.json`, `air_strike_then_march.json`, `scout_bombard_land_camp.json`.

**Produces:** `record PlanPhase(String id, Map<String, String> tasksByCapability, List<Condition> done, List<Condition> failed, int maximumTicks)`; `PlanProgress.advance(Battle, BattlefieldView, long tick) -> Outcome` with `CONTINUE, NEXT, FAILED, COMPLETE`; `Strategies.best(...)` also gives a score to each plan.

- [ ] Tests: `phaseEndsWithItsCondition`; `phaseEndsAfterItsMaximumTime`; `failedPhaseSelectsANewPlan`; `planWithoutTheNecessaryUnitsIsNotSelected`; `badScoreMeansHoldOrRetreat`; `planUsesOnlyKnownEnemies`; `oldStrategyFilesStillWork`; `playerOrderWinsAgainstThePlan`; `unknownConditionIsReported`; `progressSurvivesSaveAndLoad`. Commit.

### Task 3: Far zones for all domains

**Files:** Modify `Zone`, `Reach`, `FarBattle`, `WorkBudget`; tests.

**Produces:** the zones `FRONT, SUPPORT, REAR, AIR, SEA`. Weapon data say which zones a weapon hits and from where. No code has a case for a unit.

- [ ] Tests: `shipHitsTheFrontNearACoast`; `inlandBattleHasNoSeaZone`; `aircraftHitsTheRear`; `antiAirProtectsItsZone`; `helpWorksInAFarBattle`; `planWorksInAFarBattle`; `farAndNearBattleOfAllDomainsAgree`; `costOf240SoldiersAnd20Craft`; `longJumpContinuesInTheNextTicks`. Commit.

### Task 4: Landing from the sea

**Files:** Create `M/sim/military/tactic/Landing.java`; `G/military/LandingGameTest.java`; `civ_strategy/sea_landing.json`. Modify `SeaRoute.beach`, `Voyages`, `KingWar`.

**Produces:** `Landing.plan(state, WorldSampler, armyId, Village target) -> Optional<Landing>` with `scout, bombard, land, camp`; a list of a maximum of 3 beaches in the order of their score.

- [ ] Tests: `beachIsFarFromABattery`; `beachWithDefendersGetsALowScore`; `shipsBombardBeforeTheLanding`; `tanksLandAfterSoldiers`; `armyMakesACampAfterTheLanding`; `lostBeachSelectsTheSecondBeach`; `noBeachGivesAReason`; `armyWithoutSupplyReturnsToTheShips`; `landingWorksFarFromAPlayer`. Commit.

### Task 5: Paratroopers

**Files:** Create data `civ_unit/paratrooper.json`; `M/sim/military/air/AirDrop.java`, `M/military/body/ParachuteBody.java`; model; tests. Modify `Missions`, `SoldierBodies`.

**Produces:** `AirDrop.places(Ground, Vec3d target, int soldiers) -> List<Vec3d>`. It gives dry places with free sky only.

- [ ] Tests: `soldiersFallSlowly`; `noSoldierLandsInWaterOrLava`; `soldiersMeetAfterTheLanding`; `dropOverAnAllyIsRefused`; `lostAircraftLosesItsSoldiers`; `paratroopersTakeABridge`; `supplyDropFeedsThem`; `dropWorksFarFromAPlayer`. Commit.

### Task 6: Kings and the proof

**Files:** Create `T/sim/military/tactic/CombinedArenaTest.java`; `M/command/PlanCommands.java`. Modify `Generals`, `KingWar`, `docs/to-be-tested.md`, the arena.

**Produces:** the arena option `withoutRequests` for one side; the command `/civ war plans`, which shows a maximum of 3 suggested plans with reasons.

- [ ] Tests: `requestsWinAtLeast65PercentOfTheBattles` with 400 battles of equal commanders and fixed seeds; `kingUsesAllItsDomains`; `kingWinsTheAirBeforeABombing`; `eraTwoKingAvoidsOpenBattle`; `suggestedPlansUseOnlyKnownEnemies`; `worldOf20KingdomsRuns200Days` in era 4 with wars that end. Commit.

**Proof:** the commander wins against an equal commander that has no requests in at least 65 percent of the battles. **Era 4 is complete.**
