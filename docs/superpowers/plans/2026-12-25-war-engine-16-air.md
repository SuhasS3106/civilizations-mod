# Step 16: Air, Oil and Fuel Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Kingdoms get fuel and use fighters, bombers and transport aircraft from airfields. A player can fly each one.

**Architecture:** An aircraft is a craft record with a mission. It has a body only where entities tick. A runway permits one aircraft at a time, as a track section permits one train. Missions, manoeuvres and air fights are plain Java in `sim/`.

**Tech Stack:** Java 25, Fabric, Blocksmith models, JUnit, game tests.

**Spec:** M 1.1, 2.4, 2.5, 4.3, 4.6, 5.1 to 5.4, 6.3, 6.6, 6.7, 9.2, 10 (step 14); [craft test report](../../craft-test-report.md).

**Gate:** Step 15 is complete. Task 1 needs only tasks 1 to 3 of step 15.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Speed of propeller aircraft: 1.2 to 1.8 blocks in one tick. The highest flight is at height 400.
- Runway: 80 by 9. Take-off with 0.9 blocks/tick and 0.008 blocks/tick² needs 51 blocks. The code reads the length from the template.
- If the next 4 chunks are not ready, the speed goes down smoothly to the minimum flight speed. If land is still missing, the aircraft turns in a circle and shows "waiting for the world". It never flies into empty space, and it never stops in the air.
- The mod never loads or forces a chunk for an aircraft.
- No unit needs oil directly. Units need fuel. 3 coal make 1 fuel.
- Aircraft use no path search.

## Decisions of the agent

- 1 oil makes 1 fuel. This is a first value.
- An airfield is an outpost of a new kind with a road. It is a maximum of 400 blocks from its town (first value). It does not need space in the town.
- Units with no topic go to a near topic: `scout_plane`, `anti_air_gun` and `airfield` to `fighters`; `transport_plane` to `bombers`.
- The player gives an aircraft a mission on the map. The spec says that this is not approved. The commands come first, and the map screen waits for step 10.

## Review Focus

- A player leaves the server in an aircraft in the air: an AI pilot takes the aircraft home.
- The home airfield falls while its aircraft are in the air: they go to a different own airfield or an ally, or else they land and are lost.
- Two aircraft with low fuel want the same runway: the one with less fuel lands first.
- An aircraft flies near the simulation edge back and forth: it does not lose or double its bombs.
- The airfield template of the author gets a different size: runway, places and take-off are still correct.

---

### Task 1: Oil well and fuel works

**Files:** Create `civ_building/oil_well.json`, `fuel_works.json`; tests. Modify `OutpostNeeds.campFor`, `Goods`, `KingBuildings`, `WarReason`, `machine.json`, `en_us.json`. Create also `M/sim/kingdom/GoodsTrade.java`, because kingdoms cannot trade goods now.

**Consumes:** `DepositLand`, `Recipe`, `RecipeStep` of step 15.

**Produces:** `GoodsTrade.buy(CivWorldState, int buyerKingdom, int sellerKingdom, String good, long amount) -> Result` with `BOUGHT, NOT_FRIENDLY, NOT_IN_STOCK, CANNOT_PAY`; the good `civilizations:fuel`. Recipes of the fuel works, in this order: 1 oil to 1 fuel; 3 coal and 6 energy to 1 fuel.

- [ ] Tests: `outpostOnOilBuildsAWell`; `fuelWorksUseOilFirst`; `threeCoalMakeOneFuel`; `kingdomWithoutOilStillGetsFuel`; `kingBuysFuelFromAnAlly`; `kingWantsAWarForOil` (a war reason); `burnedFuelStoreExplodesWithinTheLimits`; `wellInShallowWaterIsPossible`. Commit.

### Task 2: Airfield and runway control

**Files:** Create `M/sim/military/air/Airfields.java`, `Runway.java`, `M/sim/kingdom/AirfieldSite.java`, `civ_building/airfield.json`, `aircraft_works.json`; `T/sim/military/air/RunwayTest.java`. Modify `Claims`, `Structures`, template markers.

**Produces:** the markers `runway_start`, `runway_end` and `aircraft_place` in the template; `Airfields.of(state, buildingId, TemplateSizes) -> Airfield(Vec3d start, Vec3d end, List<Vec3d> places)`; `Runway.request(state, airfieldId, craftId, Use use, long tick) -> boolean`; `Runway.release(...)`.

- [ ] Tests: `oneAircraftUsesTheRunway`; `lowestFuelLandsFirst`; `landingHasPriorityOverTakeOff`; `destroyedAircraftReleasesTheRunway`; `damagedRunwayStopsFlights`; `repairOpensTheRunway`; `eachAircraftHasItsPlace`; `siteNeedsFlatGround` with a reason; `airfieldGetsARoad`; `sizeComesFromTheTemplate`; `runwayStateSurvivesALoad`. Commit.

### Task 3: Flight, take-off and landing

**Files:** Create `M/sim/military/air/Flight.java`, `Manoeuvre.java`, `M/military/craft/AircraftBodies.java`; `G/military/FlightGameTest.java`. Modify `WingMovement`, `LandingHelp`, `CraftBodies`, `CraftDriving`.

**Produces:** `enum Manoeuvre { TAKE_OFF, CLIMB, CRUISE, APPROACH, ATTACK_RUN, TURN_AWAY, DIVE, RETURN, LAND }`; `Flight.step(Craft, UnitType, Vec3d target, AirGround ground, int ticks) -> Manoeuvre`. `AirGround` gives the height from the terrain sampler for far aircraft and from the world for near aircraft.

- [ ] Tests: `takeOffFitsTheRunway`; `aircraftKeepsTheMinimumHeight`; `aircraftFliesOverAMountain`; `turnRadiusIsKept`; `aircraftWithLowFuelGoesHome`; `damagedAircraftGoesHome`; `missingChunksSlowTheAircraft`; `aircraftCirclesWhenLandIsMissing`; `bodyBecomesANumberWithTheSameSpeed`; `numberBecomesABodyAtTheEdge`; `bombsAndFuelStayTheSame`; `landingHelpPutsThePlayerOnTheRunway`; `loggedOutPilotIsReplaced`. Commit.

### Task 4: Missions

**Files:** Create `M/sim/military/air/Mission.java`, `Missions.java`; tests. Modify `Orders`, `MilitaryState`, `MilitaryCodecs`, `civ_order` files, `ArmyLifeCommands`.

**Produces:** `record Mission(int id, Kind kind, List<Integer> crafts, OrderTarget target, long startTick, Phase phase)` with the kinds `SCOUT, PATROL, INTERCEPT, ESCORT, STRIKE, SUPPORT, TRANSPORT`; `Missions.give(state, catalog, giver, kind, crafts, target) -> Result` with `GIVEN, NO_RUNWAY, NO_FUEL, OUT_OF_RANGE, NO_CREW, NO_PERMISSION`; `Missions.advance(state, rules, tick)`.

- [ ] Tests: `scoutShowsEnemiesOnTheMap`; `patrolAttacksEnemyAircraft`; `interceptWaitsOnTheRunway`; `escortStaysNearTheBombers`; `strikeHitsOneStructure`; `supportAnswersASquad`; `transportCarriesGoods`; `missionBeyondTheFuelIsRefused`; `aircraftAvoidKnownAntiAir`; `farMissionHasAnArrivalAndAReturn`; `lostTargetEndsTheMission`; `missionSurvivesSaveAndLoad`. Commit.

### Task 5: Air fight

**Files:** Create data `civ_unit/scout_plane.json`, `fighter.json`, `civ_weapon/aircraft_gun.json`; `M/sim/military/air/AirFight.java`; models. Modify `FarBattle`, `Zone`, `Encounters`, `Calibration`, `Bullets`.

**Produces:** `AirFight.choose(AirView own, List<AirView> enemies) -> AirAction`; the zone `AIR` in far battles.

- [ ] Tests: `fighterTurnsBehindTheEnemy`; `fighterDoesNotFlyIntoTheGround`; `fighterLeavesWithoutAmmunition`; `moreFightersNeverMakeASideWeaker`; `brokenEngineMeansGlide`; `pilotCanSurviveWithAParachute`; `fighterFiresAtSoldiers`; `farAirFightAgreesWithTheNearFight`; `twentyAircraftStayInTheBudget`. Commit.

### Task 6: Bombers and transport

**Files:** Create data `civ_unit/bomber.json`, `transport_plane.json`, `civ_weapon/bomb.json`; `M/military/craft/BombProjectile.java`; models; tests. Modify `Blasts`, `Bombardment`, `SiegeDamage`, `Supply`.

- [ ] Tests: `bombFallsWithTheSpeedOfTheAircraft`; `bombKeepsTheBlockLimits`; `bombInTheAirIsCalculatedWhenTheAreaStops`; `bomberDamagesARunway`; `bomberDamagesABridge`; `noBombWithoutAWar`; `bomberDoesNotBombItsOwnSoldiers`; `transportSuppliesATownInASiege`; `farBombingAgreesWithTheNearBombing`. Commit.

### Task 7: Anti-air and radio

**Files:** Create `civ_building/anti_air_post.json`, `radio_mast.json`, data `civ_unit/anti_air_gun.json`; `M/sim/military/air/AirDefence.java`, `M/sim/military/news/Radio.java`; tests. Modify `Messages`, `KnownEnemies`, `KingBuildings`.

**Produces:** `AirDefence.areas(state, kingdomId) -> List<Circle>` from known posts only; `Radio.connected(state, villageA, villageB)`.

- [ ] Tests: `gunLeadsItsTarget`; `gunFiresOnlyAtEnemies`; `aircraftUnderFireClimbs`; `unknownPostIsNotOnTheMap`; `radioMessageArrivesAtOnce`; `townWithoutAMastUsesTheTelegraph`; `destroyedMastStopsTheRadio`; `radioGivesOrdersInTheFullBattle`; `kingWithEnemyBombersBuildsAntiAir`. Commit.

### Task 8: The era and the player

**Files:** Create `themes/machine.json`; `T/sim/military/air/AirWarTest.java`. Modify `Generals`, `KingWar`, HUD for speed, height and fuel, `docs/to-be-tested.md`.

- [ ] Tests: `kingReachesTheMachineEra`; `kingUsesFightersBeforeBombers`; `twentyAircraftTakeOffAndLand`; `hudShowsFuelBelow25Percent`; `noSoundOfAFarAircraft`; `craftCoreHasNoChange` (`TestPackTest`). Commit.

**Proof:** 20 aircraft take off and land with no block. Far and near air fights agree. A new player lands in less than 5 attempts (manual).
