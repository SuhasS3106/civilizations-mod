# Step 11: Medieval Units and Craft Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Era 1 has all its units, craft and gates, and the craft code is ready for tanks, ships and aircraft.

**Architecture:** The box craft of plan 3 get records, crew, parts, weapons and production. Each unit is a data file. A gate is one block entity with parts. Energy sources and deposits become data.

**Tech Stack:** Java 25, Fabric, Blocksmith models, JUnit, game tests.

**Spec:** M 1.1, 2.4 (craft), 2.6, 3, 4.2, 4.4, 5.5, 6.3 to 6.7, 7.3 (gate); D 7, 8, 9.2 (vehicles), 11 (step 11).

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Craft are ready when the workers did the work, not when a timer ends.
- A hit below the armour threshold of a part does nothing. Above it: the Minecraft armour formula and 10 ticks of protection for each part.
- Gate: one item, open and closed, animated, a maximum of 9 by 9 blocks, one state and one health value. The template opening of 5 by 6 stays.
- Deposits have keys `d:<tile>:<index>`. Existing resource land keys do not change.
- Name of the oil building: "fuel works". `refinery` stays the metal building.
- Agents make models in Blocksmith, and the author approves them.

## Review Focus

- A craft loses its last crew member in motion: it stops, and an enemy can capture it in 10 seconds.
- A gate closes on a player, a horse or an item: nobody suffocates.
- A chunk border goes through a gate or a ship.
- A player leaves the server in the driver seat in a battle.
- Horses of cavalry: the soldier dies and the horse lives, or the horse dies first.

---

### Task 1: Craft with crew and parts

**Files:** Create `M/sim/military/craft/CraftParts.java`, `Crew.java`, `Seats.java`, `Repair.java`, `M/military/craft/CraftBodies.java`; tests. Modify `CraftBody`, `CraftDriving`, `FarBattle`, `TestPackTest`.

**Produces:** `CraftParts.hit(Craft, UnitType, String part, String side, double damage) -> PartResult`; `Crew.board(state, craftId, SoldierId)`, `leave`; `Seats.forPlayer(...)` with the order driver, gunner, passenger; `CraftBodies.tick(server, civ)`.

- [ ] Tests: `weakHitDoesNothing`; `brokenEngineStopsTheCraft`; `brokenBodyDestroysItAndSomeCrewSurvive`; `playerTakesTheDriverSeatAndTheSoldierMoves`; `numberKeysChangeTheSeat`; `crewContinuesWhenThePlayerLeaves`; `emptyCraftIsCapturedAfterTenSeconds`; `fieldRepairStopsAt30Percent`; `wreckGives30PercentOfItsMetal`; `squadFollowsThePlayersCraft`; `partHealthStaysNearAndFar`; `disconnectGivesTheCraftToTheCrew`. Commit.

### Task 2: Production and energy as data

**Files:** Create `civ_building/stable.json`, `siege_workshop.json`, `dock.json`; `M/sim/military/Production.java`, `M/data/EnergySources.java`, data `civ_energy/`; tests. Modify `Energy`, `Effects`.

**Produces:** `Production.order(state, catalog, buildingId, unitId) -> Result`, `daily(state)`; `EnergySources.units(String item)`.

- [ ] Tests: `craftNeedsLabourAndGoods`; `emptyStaffMakesNothing`; `queueContinuesAfterALoad`; `reserveCostsTwentyPercent`; `unpaidUpkeepLowersTheCondition`; `woodAndLavaGiveTheSameEnergyAsBefore`; `parkingPlacesLimitTheCraft`. Commit.

### Task 3: Foot and horse units

**Files:** Data for `militia`, `spearman`, `scout`, `cavalry`; `M/military/body/HorseBody.java` if the bench shows that a Minecraft horse is too expensive; tests and scenes.

- [ ] Tests: `spearHasMoreReachThanASword`; `militiaJoinsOnlyAfterAnOrder`; `scoutSeesTwoTimesAsFar`; `cavalryDoesNotChargeAtSpears`; `cavalryAttacksArchersFromTheSide`; `riderFightsOnFootWhenTheHorseDies`; `horseWithNoRiderLeavesTheBattle`; `forestHidesASquad`; `highGroundGivesArchersMoreRange`. No direct bonus of one type against a different type. Scenes for each unit, and calibration for each new weapon class. Commit.

### Task 4: Ram, catapult, wagon

**Files:** Data and models; `M/military/craft/StoneProjectile.java`, `M/sim/military/siege/StructureHealth.java`, `M/military/siege/Blasts.java`; tests.

**Produces:** `StructureHealth.damage(state, StructureId, double) -> Stage` with `WHOLE, DAMAGED, BROKEN, RUIN`; `Blasts.explode(ServerLevel, Vec3, Blast, Entity shooter)`. Plan 12 uses both.

- [ ] Tests: `blastBreaksAtMost12BlocksIn2BlocksRadius`; `noBlockBreaksWithoutAWar`; `containerAndBedNeverBreak`; `settingOffProtectsPlayerBuildings`; `settingOffStillBreaksWalls`; `highThinBlocksFallFirst`; `farDamageShowsWhenTheChunkLoads`; `citizensRepairAStage`; `damagedBuildingStopsItsWork`; `ramHitsOnlyGates`; `catapultHoldsFireNearFriends`; `twoBlastsInOneTickAtMost`; `wagonCarriesSupply`. Commit.

### Task 5: Ships

**Files:** Data for `cog`, `galley`; `M/sim/military/craft/SeaRoute.java`, `M/construction/DockGround.java`; tests.

**Produces:** `SeaRoute.find(WorldSampler, Pos, Pos, int depth) -> Optional<List<Pos>>` on a grid of 16 blocks; `SeaRoute.beach(...)`.

- [ ] Tests: `routeKeepsTheDepth`; `wallOfAPlayerGivesBlockedAndANewRoute`; `noCoastMeansNoSeaGroup`; `dockNeedsACoastAndTheDepth` with a reason; `cogMovesAnArmyAndLandsIt`; `sailorsAreSoldiers`. Commit.

### Task 6: The gate

**Files:** Create `M/block/GateBlock.java`, `GateBlockEntity.java`, `GateItem.java`, `M/sim/military/siege/Gates.java`, `C/gate/GateRenderer.java`; `G/block/GateGameTest.java`; `docs/adr/0075-the-gate.md`.

- [ ] Game tests: `gateFillsAnOpeningOf5By6`; `openingAbove9By9IsRefused`; `openingWithAHoleIsRefused`; `collisionAgreesWithTheState`; `alarmClosesTheGate`; `citizenAndAllyOpenIt`; `enemyDoesNot`; `redstoneWorksAsWithADoor`; `closingDoesNotHurtAPlayer`; `brokenPartDamagesTheWholeGate`; `gateOverAChunkBorderKeepsOneState`. Commit.

### Task 7: Deposits

**Files:** Create `M/sim/world/Deposits.java`, `DepositsTest`. Modify `Claims` or its map view only for the display.

**Produces:** `Deposits.at(int chunkX, int chunkZ)`, `byKey(String)`, `record Deposit(String key, Kind kind, Pos place)` with `COAL, OIL`.

- [ ] Tests: `existingLandKeysDoNotChange` (a fixed list for seeds 1 to 3); `eachSquareOf6By6CellsHasOil`; `oilIsRarerThanCoal`; `noChunkIsLoaded`; `depositIsHiddenBeforeItsEra`. Commit.

**Proof:** a player steers, fires and leaves each craft, and the crew continues. One army crosses the sea. `TestPackTest` still needs no core change.
