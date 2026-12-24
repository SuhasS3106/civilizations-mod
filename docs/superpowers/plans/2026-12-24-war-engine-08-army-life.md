# Step 8: Army Life Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A kingdom recruits, equips, pays, feeds and moves an army, and the army follows a strategy.

**Architecture:** All rules are steps of the simulation. A march is a position on a coarse route, and bodies show it near a player. The military complex is a new `VillageKind` that uses the flag code.

**Tech Stack:** Java 25, JUnit, game tests, NBT export.

**Spec:** M 2.5, 2.6, 6.1 to 6.3, 11.4 (row 8); D 5, 8, 12.1 to 12.3; W "Camps", "Supply and travel"; S 7.3.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Soldiers are citizens. A recruit leaves the job. The dead do not return. 40 to 60 soldiers for 250 citizens.
- Pay: 1 crown for each soldier each day from the war chest. Morale decreases after 2 days without pay. Soldiers go home after 5 days, alive.
- An army carries supply for 1 day. Without supply: slow, then less morale, then desertion or death.
- Speed: road or claimed trail link 100 percent, open ground 70 percent, forest and mountain 50 percent (first value).
- Complex: on land of the kingdom, claims nothing, no town hall, no civilians, the player places the buildings.
- The lots of the larger settlements design must be merged first.

## Review Focus

- The camp is destroyed during recruitment: the recruits go home, and the goods that were not used come back.
- A march of 1,400 blocks goes over a river, a sea or land that nobody explored.
- The kingdom has 0 crowns and 0 food at the same time.
- A complex loses its land because the settlement is captured.
- A player walks into a march that was a number: soldiers appear in a column, not in one place.

---

### Task 1: War chest and pay

**Files:** Create `M/sim/military/WarChest.java`, `Pay.java`; tests. Modify `MilitaryState` (chest and tax share for each kingdom), `DailyStep` or `Simulation` (after the taxes), `TreasurySection`, `ViewPart.TreasuryPart`.

**Produces:** `WarChest.balance(state, kingdomId)`, `deposit`, `withdraw`, `setShare(state, kingdomId, double part)`; `Pay.daily(state, day)`.

- [ ] Tests: `shareOfTaxesGoesToTheChest` (10 percent as default), `soldierCostsOneCrown`, `crewCostsTwo`, `moraleFallsAfterTwoDays`, `soldiersGoHomeAfterFiveDays` and `theyAreAlive`, `partPayGoesToTheOldestSquadsFirst`. Commit.

### Task 2: Recruit, train, equip, heal

**Files:** Create `civ_building/army_camp.json` (3 levels), `field_camp.json`, `hospital.json`, `supply_depot.json`; `M/sim/military/Recruitment.java`, `Healing.java`, `M/sim/economy/AmmunitionStep.java`; tests. Modify `Goods` (`FABRIC`, `LIGHT_AMMUNITION`, `HEAVY_AMMUNITION`), `Effects`, `KingWork`, `ArmyCommands`.

**Produces:** `Recruitment.order(state, catalog, villageId, unitId, count) -> Result`, `Recruitment.daily(state)`; `Healing.daily(state)`.

- [ ] Tests: `recruitLeavesTheJob`; `limitIs24PercentOfTheCitizens`; `childrenAndNitwitsAreRefused`; `equipmentCostsMetalAndWood`; `noMetalMeansNoSwordsman`; `trainingNeedsTwoDays`; `campLevelLimitsTheNumber` (20, 40, 60 as first values); `lostCampSendsRecruitsHome`; `woundedSoldierHealsInACamp` (20 percent each day) and `doesNotHealOutside`; `disbandedSoldierGetsAJobAgain`; `experienceGivesAtMost15Percent`. Commit.

### Task 3: Supply and marches

**Files:** Create in `M/sim/military/march/`: `March.java`, `Marches.java`, `MarchRoute.java`, `Supply.java`; tests; `G/military/MarchGameTest.java`. Modify `Simulation`, `SoldierBodies`, `Formations`.

**Produces:** `MarchRoute.find(WorldSampler, MarchCosts, Pos from, Pos to) -> Optional<List<Pos>>` (grid of 16 blocks, no chunk load, roads and links are cheap); `Marches.start(state, armyId, route)`, `advance(state, long ticks)`; `Supply.step(state, long ticks)`.

- [ ] Tests: `routePrefersARoad`; `routeGoesAroundASea` or gives the reason `no_land_route`; `forestIsSlower`; `oneDayWithoutSupplySlowsTheArmy`; `threeDaysWithoutSupplyCauseDesertion`; `riverOrWellGivesWater`; `depotSendsWagonsOnALink`; `cutLinkStopsTheSupply`; `trainMovesTroops`; `noCrownsAndNoFoodLoseNoPersonWithoutARecord`; `goodsAndPeopleBeforeAndAfterAreEqual`; `oneJumpEqualsManySteps`.
- [ ] Game tests: `marchGetsBodiesInAColumn`, `leaderWaitsForTheLastSoldiers`, `marchGoesThroughAGate`. Then a manual check with a player on the way. Commit.

### Task 4: Strategies and the general

**Files:** Create in `M/sim/military/tactic/`: `Strategy.java`, `StrategyStep.java`, `Condition.java`, `Strategies.java`, `Generals.java`; `M/data/StrategyDefinitions.java`; data `civ_strategy/` for `hold_the_line, all_out_charge, flank, feigned_retreat, ambush, harass, fighting_retreat`; tests. Plan 12 adds `siege`.

**Produces:** `record Strategy(String id, String topic, List<StrategyStep> steps)`; `record StrategyStep(String group, Order order, Condition until)`; `Strategies.step(state, catalog, Army, BattlefieldView, long tick) -> List<SquadOrder>`; `Generals.choose(Army)`, `reactionTicks(int experience)`.

- [ ] Tests: `chargeSelectsTheWeakestPlace` (gap, tired squad, archers with no protection); `flankHoldsWithOneGroup`; `feignedRetreatTurnsWhenFollowed`; `ambushWaitsUntilTheEnemyIsNear`; `takenSquadLeavesTheStrategyAndTheOthersContinue`; `deadGeneralCostsMoraleAndTheNextLeads`; `strategyWithoutItsTopicIsRefused`; `playerStrategyIsSavedWithAName`; `unknownConditionHolds`. In the arena and the far battle, flank wins more than 50 percent against hold with equal numbers. Commit.

### Task 5: Military complex

**Files:** Create `M/sim/military/Complexes.java`, `M/village/ComplexPlanting.java`, `src/main/resources/data/civilizations/recipe/complex_flag.json`; tests `ComplexesTest`, `G/military/ComplexGameTest.java`. Modify `VillageKind` (`COMPLEX`), `FlagGround`, `PlacementValidator`, `Territory`, `GrowthService`, all `switch` statements on `VillageKind`.

- [ ] Tests: `needsLandOfTheKingdom`; `claimsNothing`; `noTownHallAndNoCivilians`; `noAutomaticGrowth`; `buildersFlattenTheRealSizeOfTheTemplate`; `tooSteepGroundIsRefusedWithAReason`; `campFitsInAComplexAndNearASettlement`; `flagFallsAfterTenMinutesWithoutDefenders` (12,000 real ticks) and `defenderStopsTheClock`; `lostLandMakesTheComplexNeutral`. Commit.

### Task 6: Export command

**Files:** Create `M/command/StructureExport.java`, `G/command/StructureExportGameTest.java`. Modify `CivCommands`, `docs/template-dimensions.md`.

- [ ] `/civ structure export <from> <to> <name>` (operator) writes `<world>/generated/civilizations/structure/<name>.nbt` in the format of Minecraft, also above 48 blocks. Tests: `exports96By48AndLoadsAgain` (all blocks and markers are equal), `missingEntranceIsAWarning`, `notLoadedChunkIsRefused`, `nameWithAPathIsRefused`. Commit.

**Proof:** a test army marches one day with and without supply, and goods and people agree with the plan. The bench limits of M 8.4 still pass.
