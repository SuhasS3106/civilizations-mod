# Step 15: Industrial Era Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Kingdoms claim coal, make steel and fight with rifles, machine guns, trenches, armoured trains, ironclads and balloons. News travels along a telegraph wire.

**Architecture:** A deposit is a small land that a kingdom can claim, next to the existing resource lands. A factory reads its recipes from its data file. Cover is one search for each squad. The telegraph is a new way for the messages of step 9.

**Tech Stack:** Java 25, Fabric, Blocksmith models, JUnit, game tests.

**Spec:** M 1.1, 1.2, 2.4 (suppression), 4.2, 5.4, 5.5, 6.3, 6.4, 6.6, 6.7, 7.3, 10 (step 13); D 2.4, 3, 13.2.

**Gate:** Step 14 is complete. Tasks 1 to 3 have no such dependency. They can start after the merge of `war/3` and `war/13`.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- The keys of deposits (`d:<tile>:<tile>:<kind>`) and of resource lands (`r:...`) do not change. Saved claims stay correct.
- Rifle: damage 12, 5 shots, good range 100. Revolver: 7, 6, 40. Machine gun: 3, 50, 80, and it must stand on the ground.
- Suppression changes speed, spread and behaviour. It does not change the damage.
- `refinery` stays the metal building. The oil building has the name "fuel works".
- The truck and the ironclad use the craft code of step 11 with no change in the core.

## Decisions of the agent

- **Correction of a blocker:** the topic `steam_and_steel` of era 2 needs a coal mine. The file `civ_deposit/coal.json` shows coal only from era 3. No kingdom could thus go to era 3. The value of `era` becomes `gunpowder`. This agrees with M 1.2: a key building can be built one era early.
- The land of a deposit is the square of 5 by 5 chunks around it (`RADIUS = 2`). It does not change the borders on the map before the claim.
- A settlement in the foreign land around a deposit does not stop the claim if the holder is the same kingdom. If the holder is a different kingdom, the claim gives `HELD_BY_OTHER`.
- Units with no topic go to a near topic: `engineer` to `trenches`, `howitzer` to `field_guns`, `truck` to `armoured_train`, `gunboat` and `transport_steamer` to `ironclad`.
- The paved roads wait for the road work of the settlement design. A truck uses the existing roads.

## Review Focus

- Two kingdoms claim the same deposit on the same day: one gets it, and the other gets its goods back.
- A deposit lies under a player building, in water or on a cliff: the claim gives a reason and takes no goods.
- Steelworks and refineries both want the last coal: the order is always the same, and no good goes below 0.
- An enemy cuts the telegraph wire while a message is on its way: a messenger takes the message.
- A squad in a trench gets an order to attack: it leaves the trench and does not stay in it.

---

### Task 1: Claim a deposit

**Files:** Create `M/sim/world/DepositLand.java`; `T/sim/world/DepositLandTest.java`, `T/sim/kingdom/DepositClaimTest.java`. Modify `ResourceLands.Resource` (add `COAL`, `OIL` at the end), `DistrictKey`, `Claims`, `Territory`, `LandSurvey`, `ViewSync`, `TerritoryMap`, `CampStep.goodOf`, `OutpostNeeds.campFor`, `TownNames`, `GoodLabels`, `Goods`, `civ_deposit/coal.json`, `en_us.json`.

**Produces:**
- `DepositLand.RADIUS = 2`; `DepositLand.near(Deposits, Set<Kind> visible, int chunkX, int chunkZ) -> Optional<Territory.District>`; `DepositLand.chunks(Deposit) -> Set<Long>`.
- `DistrictKey.isDeposit(String)`; `DistrictKey.isClaimable(String)` is true for both forms. `Claims.refusal` uses it.
- `Territory.holder` for a deposit: the kingdom in `claimedLands`, or else the holder of the land below it.
- `LandSurvey.claimAt(civ, overworld, player, pos)`: a visible deposit has priority over the resource land.
- The goods `civilizations:coal` and `civilizations:oil`.

`Territory.districtChunks` sends each key that does not start with `r:` to `SiteKey.parse`. A key `d:` stops there with an error. Correct this first.

- [ ] Tests: `depositCanBeClaimed`; `depositOfALaterEraCannotBeClaimed`; `landOfAnotherKingdomIsRefused`; `depositInTheForeignForestOfNobodyIsFree`; `secondClaimIsRefusedAndPaysBack`; `forestAroundTheDepositCanStillBeClaimed`; `neighboursOfADepositLoadWithoutAnError`; `captureMovesTheClaim`; `gunpowderKingdomSeesCoalButNotOil`; `savedClaimLoadsAgain`; `outpostOnCoalHasTheNameOfCoal`. Commit.

### Task 2: Coal mine

**Files:** Create `civ_building/coal_mine.json` from `mining_camp.json`; `civ_energy/coal.json`; tests. Modify `TemplateContractTest`, `DefinitionCodecsTest`, `EnergySources`, `KingBuildings`, `OutpostService`.

First values: 4 workers, 24 coal in one day. 1 coal gives 8 units of energy.

**Produces:** `KingBuildings.wantsADeposit(state, kingdom, Kind) -> boolean`. A king claims coal when the topic `steam_and_steel` is the next one.

- [ ] Tests: `outpostOnCoalBuildsAMine`; `mineNeedsWorkers`; `mineOnOreLandGivesNothing`; `coalGivesEnergy`; `furnaceUsesWoodWhenCoalIsKeptForSteel`; `kingClaimsCoalBeforeTheIndustrialEra`; `outpostSendsCoalToTheTown`; `coalMineCountsForTheTopic`; `villagesWithoutCoalGiveTheSameEnergyAsBefore`. Commit.

### Task 3: Recipes, steelworks and power station

**Files:** Create `M/sim/economy/Recipe.java`, `RecipeStep.java`, `civ_building/steelworks.json`, `power_station.json`; `T/sim/economy/RecipeStepTest.java`. Modify `Effects`, `DefinitionCodecs`, `DailyStep`, `ResourcesViews`, `ResourcesSection`, `Production`.

**Produces:** `record Recipe(Map<String, Long> uses, long energy, String makes, long amount, long timesPerDay)`; `Effects.recipes() -> List<Recipe>`; `RecipeStep.plan(Village, EnergySources) -> List<Made>` and `RecipeStep.run(...)`. The buildings work in the order of their ids, after `FactoryStep`.

First values: 1 metal and 1 coal make 1 steel, 24 times in one day at level 1. A power station makes 160 energy from 10 coal. The good `civilizations:steel` is new.

- [ ] Tests: `steelNeedsMetalAndCoal`; `lessStaffMakesLessSteel`; `twoFactoriesNeverUseTheSameCoal`; `fullWarehouseStopsTheRecipe`; `secondRecipeUsesTheRestOfTheWork`; `powerStationGivesEnergyToTheTown`; `refineryResultDoesNotChange`; `resourcesScreenShowsSteel`; `unknownGoodInARecipeIsReported`; `steelworksCountsForTheTopic`. Commit.

### Task 4: Rifles, machine gun and suppression

**Files:** Create data `civ_unit/rifleman.json`, `machine_gun.json`, `civ_weapon/rifle.json`, `revolver.json`, `machine_gun.json`; `M/sim/military/mind/Suppression.java`; gun models. Modify `Squad`, `SquadMind`, `Bullets`, `HitRules`, `FarBattle`, `Calibration`, gun table data.

**Produces:** `Suppression.near(Squad, int bullets, long tick)`; `Suppression.of(Squad, long tick) -> double` from 0 to 1. It goes from 1 to 0 in 100 ticks. At 0.5 a squad looks for cover. At 1 it does not go forward.

- [ ] Tests: `bulletsNearASquadSuppressIt`; `suppressionEndsAfterFiveSeconds`; `suppressedSquadFiresLessAccurately`; `damageDoesNotChange`; `machineGunMovesFromTargetToTarget`; `machineGunNeedsTimeToStand`; `machineGunStopsAChargeInTheOpen`; `veteranSquadIsLessSuppressed`; `farSuppressionAgreesWithTheNearBattle`; `bulletCostStaysInTheLimit` with 12 machine guns. Commit.

### Task 5: Cover and trenches

**Files:** Create `M/sim/military/mind/Cover.java`, `M/sim/military/siege/TrenchLine.java`, `civ_building/trench.json`, `civ_unit/engineer.json`; `G/military/TrenchGameTest.java`. Modify `SquadGround`, `RuleMind`, `Commander`, `MovementProfile`.

**Produces:** `Cover.search(SquadGround, Vec3d middle, Vec3d danger, int radius) -> List<Vec3d>`, one search for a squad, a maximum of one in 20 ticks; `TrenchLine.plan(Ground, Vec3d from, Vec3d to, TemplateShapes) -> Optional<List<Part>>` with `record Part(boolean corner, Pos origin, int rotation)`. The structures `trench_straight` and `trench_corner` exist.

- [ ] Tests: `squadUnderFireGoesToCover`; `coverIsBetweenTheSquadAndTheDanger`; `eachSoldierGetsADifferentPlace`; `noCoverMeansLieDownOrRetreat`; `engineersDigATrench`; `trenchFollowsTheGround`; `trenchPartsConnect`; `trenchIsNotDugInATown`; `barbedWireSlowsSoldiers`; `soldiersLeaveTheTrenchForAnAttack`; `farTrenchGivesCover`; `trenchIsFilledAfterTheWar`. Commit.

### Task 6: Field gun and howitzer

**Files:** Data `civ_unit/field_gun.json`, `howitzer.json`, `civ_weapon/field_gun.json`, `howitzer.json`; models; tests. Modify `Commander`, `civ_strategy`.

- [ ] Tests: `gunFiresAtAPlaceThatASquadSees`; `gunWithoutAnObserverDoesNotFire`; `howitzerHitsATrench`; `gunMovesAfterItsFireIsAnswered`; `fieldGunNeedsOneDayOfWork`; `trenchDefenceUsesGunsBehindTheLine`. Commit.

### Task 7: Telegraph

**Files:** Create `M/sim/military/news/Telegraph.java`, `TelegraphLine.java`, `civ_building/telegraph_office.json`, `M/construction/TelegraphPoles.java`; `T/sim/military/news/TelegraphTest.java`. Modify `Messages`, `NewsRoute`, `MilitaryState`, `MilitaryCodecs`, `LandRoutes`, map view.

**Produces:** `Telegraph.connected(state, villageA, villageB) -> boolean`; `Telegraph.cut(state, lineId, Vec3d place, long tick)`; `Telegraph.repair(...)`. A line follows a road between two offices, with one pole each 16 blocks. A message on a connected line arrives in the same step.

- [ ] Tests: `messageArrivesAtOnceOnAWire`; `threeOfficesMakeOneNetwork`; `brokenPoleCutsTheWire`; `cutWireSendsAMessenger`; `citizensRepairThePole`; `enemyCutsTheWireInAWar`; `wireDoesNotCrossEnemyLand`; `commandRangeAlongAWire` (256 blocks); `panelShowsTheStateOfTheWire`; `lineSurvivesSaveAndLoad`. Commit.

### Task 8: Armoured train and truck

**Files:** Data `civ_unit/armoured_train.json`, `truck.json`, `civ_building/rail_depot.json`, `vehicle_works.json`; models; tests. Modify `Trains` (only a new wagon kind), `Marches`, `Supply`, `MarchRoute`.

**Produces:** `M/sim/military/march/TrainMarch.java`: `TrainMarch.plan(state, armyId, fromStation, toStation) -> Optional<TrainMarch>`.

- [ ] Tests: `trainCarriesAnArmy`; `armouredTrainFiresFromTheTrack`; `brokenTrackStopsTheTrain`; `armyLeavesAStoppedTrain`; `trainDoesNotEnterAnEnemyStation`; `truckIsFastOnARoad`; `truckIsSlowOnSoftGround`; `truckCarriesSupply`; `craftCoreHasNoChange` (`TestPackTest`). Commit.

### Task 9: Shipyard, ironclad, gunboat and steamer

**Files:** Create `civ_building/shipyard.json`; data `civ_unit/ironclad.json`, `gunboat.json`, `transport_steamer.json`; models; tests. Modify `DockFront`, `Production`.

- [ ] Tests: `shipyardNeedsACoastAndTheDepth`; `ironcladResistsAShipCannon`; `ironcladUsesCoal`; `shipWithoutCoalReturnsInTime`; `gunboatGoesUpARiver`; `steamerCarriesTwoSquadsOfTen` (first value); `shipInConstructionIsVisible`; `kingWithoutACoastBuildsNoShipyard`. Commit.

### Task 10: Balloon and the era

**Files:** Create `civ_building/balloon_site.json`, `laboratory.json`, data `civ_unit/balloon.json`; `themes/industrial.json`; `M/sim/military/craft/TetherMovement.java`; tests. Modify `SquadSight`, `KingBuildings`, `Strategies`, `docs/to-be-tested.md`.

- [ ] Tests: `balloonStaysOnItsRope`; `balloonSeesOverAForest`; `balloonGivesATargetToAGun`; `hitBalloonComesDown`; `balloonStaysDownInAStorm`; `kingReachesTheIndustrialEra`; `trenchDefenceStrategyIsUsed`; `veteranSoldiersUseBrainLevel3`; `laboratoryGivesKnowledge`. Commit.

**Proof:** a squad under fire goes to cover. The truck and the ironclad need no change in the core. An NPC kingdom claims coal, makes steel and gets to era 3 without help.
