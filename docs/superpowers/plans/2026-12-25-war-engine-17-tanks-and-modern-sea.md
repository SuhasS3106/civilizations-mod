# Step 17: Tanks and Modern Sea Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tanks fight in the open and in towns, and destroyers, cruisers, submarines and carriers control the sea.

**Architecture:** Vehicles get one coarse path search for each squad on a grid of 4 blocks. Tanks, bunkers and ships are data on the craft code. The aircraft on a carrier are a part of the record of the ship.

**Tech Stack:** Java 25, Fabric, Blocksmith models, JUnit, game tests.

**Spec:** M 1.1, 2.4 (craft as targets), 4.2, 4.4, 5.5, 5.6, 7.3, 10 (step 15); D 2.4, 13.2.

**Gate:** Step 16 is complete. Tasks 1 to 3 need only step 15 and the fuel works (step 16, task 1).

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Speed of a tank: 0.25 to 0.4 blocks in one tick. Speed of a ship: 0.25 to 0.6.
- Sizes and depths: destroyer 28 by 7, depth 3. Cruiser and landing ship 40 by 9, depth 4. Carrier 64 by 17, depth 5. Submarine 24 by 5, depth 8 to go under water.
- A hit below the armour threshold of a side does nothing. Above it: the Minecraft armour formula and 10 ticks of protection for each part.
- Vehicles break no blocks, except leaves, crops, tall plants and snow layers. A tank also breaks fences.
- A craft cannot hold a town hall.
- Work with full staff: tank 2 days, destroyer 4 days, carrier 10 days.
- Submachine gun: damage 2.5, 30 shots, range 32. Sniper rifle: 18, 5, 160. Rocket launcher: a blast, 1 shot, range 80.

## Decisions of the agent

- Units with no topic go to a near topic: `armoured_car`, `half_track`, `self_propelled_gun`, `assault_infantry` and `anti_tank_crew` to `tanks`; `destroyer`, `cruiser` and `landing_ship` to `submarine`; minefield, anti-tank barrier and `coast_battery` to `bunkers`.
- A minefield is one record with an area and a density. It is not one block for each mine. Near a player it shows some signs of mines.
- A mine never hurts a person who is not in a war with its owner.

## Review Focus

- A tank stands on a narrow bridge or in a gate, and a second tank comes from the other side: one goes back.
- A player drives a tank into the building of an ally: it stops and breaks nothing.
- A submarine is under water when its water becomes too shallow or its chunk unloads.
- A carrier sinks with aircraft in the air: they look for a different place or are lost with a report.
- An era 2 army fights against tanks: explosive charges and ambush give it a chance.

---

### Task 1: Path for vehicles

**Files:** Create `M/sim/military/march/VehiclePath.java`, `VehicleSteering.java`; `T/sim/military/march/VehiclePathTest.java`, `G/military/VehicleGameTest.java`. Modify `TrackMovement`, `PathBudget`, `MarchCosts`.

**Produces:** `VehiclePath.find(PathGround, Vec3d from, Vec3d to, Profile profile) -> Optional<List<Vec3d>>` with `record Profile(double width, double length, double slope, double softGround, double waterDepth)` on a grid of 4 blocks; `VehicleSteering.next(Craft, List<Vec3d> path, List<Craft> others) -> Lever`.

- [ ] Tests: `pathIsAsWideAsTheVehicle`; `narrowStreetIsAvoided` (width plus one block on each side); `streetIsPreferredInATown`; `steepSlopeIsAvoided`; `pathDoesNotCrossDeepWater`; `leavesDoNotStopATank`; `twoTanksOnABridgeSolveIt`; `stuckVehicleGoesBackIn5Seconds`; `oneSearchForOneSquad`; `noPathGivesAReport`; `loadedAndFarGroundGiveTheSameWay`. Commit.

### Task 2: Tanks and vehicles

**Files:** Create data `civ_unit/tank.json`, `armoured_car.json`, `half_track.json`, `self_propelled_gun.json`, `civ_weapon/tank_gun.json`; models; `M/sim/military/mind/VehicleMind.java`; tests. Modify `SquadMind`, `Calibration`, `FarBattle`.

**Produces:** `VehicleMind.choose(VehicleView) -> VehicleAction`; the behaviour `vehicle` in `Behaviour`.

- [ ] Tests: `tankShowsItsFrontToTheDanger`; `tankGoesFirstInTheOpen`; `tankStaysWithSoldiersInATown`; `swordDoesNothingToATank`; `shotInTheBackIsMoreDangerous`; `brokenTrackStopsOnlyTheMovement`; `crewLeavesABurningTank`; `tankWithoutFuelFightsWhereItIs`; `vehicleContactHurtsOneTimeIn10Ticks`; `halfTrackCarriesASquad`; `tankSquadCrossesATown` with no tank that is stuck for more than 5 seconds; `farTankBattleAgreesWithTheNearBattle`. Commit.

### Task 3: Soldiers of era 4

**Files:** Data `civ_unit/assault_infantry.json`, `anti_tank_crew.json`, `civ_weapon/submachine_gun.json`, `sniper_rifle.json`, `rocket_launcher.json`; `M/military/craft/RocketProjectile.java`; gun models; tests.

- [ ] Tests: `rocketGoesThroughTheSideOfATank`; `crewWaitsForTheSideOfTheTank`; `crewDoesNotFireWithAFriendBehindIt`; `assaultInfantryClearsATrench`; `sniperMovesAfterThreeShots`; `chargeOfEra2StopsATank`; `riflemanUpgradesToAssaultInfantry`. Commit.

### Task 4: Bunker, mines and coast battery

**Files:** Create `civ_building/bunker.json`, `coast_battery.json`; `M/sim/military/siege/Minefield.java`, `M/military/siege/Mines.java`; tests. Modify `Structures`, `SeaRoute`, `Commander`, `MilitaryState`, `MilitaryCodecs`.

**Produces:** `record Minefield(int id, int kingdomId, Area area, int mines)`; `Minefield.step(state, Craft or Soldier, double blocks, Dice) -> boolean`.

- [ ] Tests: `soldiersFireFromABunker`; `bunkerNeedsHeavyWeapons`; `mineStopsATank`; `ownSoldiersKnowTheMinefield`; `neutralPlayerIsNotHurt`; `engineersClearAMinefield`; `treatyRemovesTheMines`; `enemyDoesNotSeeAnUnknownBatteryOnTheMap`; `shipsStopOutsideTheBattery`; `shipWithTheOrderAttackGoesOn`. Commit.

### Task 5: Destroyer, cruiser and landing ship

**Files:** Data `civ_unit/destroyer.json`, `cruiser.json`, `landing_ship.json`, `civ_weapon/ship_gun.json`, `torpedo.json`, `depth_charge.json`; models; `M/military/craft/TorpedoProjectile.java`; tests. Modify `SeaFight`, `Voyages`, `Encounters`.

- [ ] Tests: `cruiserKeepsALongerRange`; `destroyerStaysNearTheTransport`; `torpedoRunsUnderWaterAndHitsAShip`; `torpedoStopsOnLand`; `landingShipCarriesTwoTanks` (first value); `landingShipOpensAtABeach`; `longShipTurnsAtADockWithNoJump`; `shipAntiAirGunsFire`; `farSeaBattleAgreesWithTheNearBattle`. Commit.

### Task 6: Submarine

**Files:** Create data `civ_unit/submarine.json`; `M/sim/military/craft/DiveMovement.java`, `M/sim/military/news/SeaSight.java`; model; tests. Modify `MovementFactory`, `KnownEnemies`, map view.

**Produces:** `SeaSight.sees(state, kingdomId, Craft) -> boolean`.

- [ ] Tests: `submarineIsNotOnTheMapOfTheEnemy`; `submarineIsSeenAfterItsAttack`; `destroyerFindsASubmarine`; `coastStationFindsASubmarine`; `submarineNeedsDepth8`; `submarineComesUpInShallowWater`; `submarineMustComeUpForAir`; `clientGetsNoDataOfAHiddenSubmarine`; `depthChargeHitsOnlyUnderWater`. Commit.

### Task 7: Carrier

**Files:** Create data `civ_unit/aircraft_carrier.json`; `M/sim/military/air/CarrierDeck.java`; model; `G/military/CarrierGameTest.java`. Modify `Craft`, `MilitaryCodecs`, `Missions`, `Airfields`, `DeckAnchor`.

**Produces:** `CarrierDeck.launch(Craft ship, int place) -> Optional<Craft>` gives the speed of the ship plus the push; `CarrierDeck.land(Craft ship, Craft aircraft) -> boolean` when the aircraft is in the landing box. `Airfields.home(state, craftId)` gives an airfield or a carrier. Missions thus need no special case.

- [ ] Tests: `carrierStartsAndLandsSixAircraft`; `aircraftOnTheDeckAreNotEntities`; `launchAddsTheSpeedOfTheShip`; `fullDeckSendsTheAircraftToADifferentPlace`; `sunkCarrierLosesTheAircraftOnDeck`; `playerWalksOnTheDeck`; `carrierStaysAwayFromTheCoast`; `deckSurvivesSaveAndLoad`; `missionStartsFromACarrier`. Commit.

### Task 8: Kings and tactics

**Files:** Create `civ_strategy/tank_breakthrough.json`; tests. Modify `KingWar`, `KingBuildings`, `Generals`, `docs/to-be-tested.md`.

- [ ] Tests: `kingBuildsTanksForOpenLand`; `kingWithoutACoastBuildsNoShips`; `kingKeepsFuelForItsTanks`; `breakthroughUsesTanksThenSoldiers`; `craftCannotHoldATownHall`; `twelveCraftStayInTheBudget` (2 ms at p95). Commit.

**Proof:** a tank squad goes through a town with no tank that is stuck for more than 5 seconds. A carrier starts and lands 6 aircraft. `TestPackTest` needs no core change.
