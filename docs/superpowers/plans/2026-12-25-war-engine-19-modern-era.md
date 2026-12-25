# Step 19: Modern Era Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Kingdoms use jets, helicopters, drones, guided missiles, radar and modern ships, and the war engine has all its eras.

**Architecture:** This step is mostly data and models. There are three new behaviours: a guided projectile, a hover movement and a radar area. If a task needs a different change in `sim/military/`, stop and report it to the author.

**Tech Stack:** Java 25, Fabric, Blocksmith models, JUnit, game tests.

**Spec:** M 1.1, 5.2 to 5.4, 5.6, 6.3, 9.2, 10 (step 17); D 2.4, 12.4, 13.2; [craft test report](../../craft-test-report.md).

**Gate:** Step 18 is complete.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- There are no atomic, chemical or biological weapons.
- Jet speed: 2.0 blocks in one tick. This is the highest speed at which no land was missing. Do not make it higher without a new measurement.
- Jet runway: 128 by 11. Take-off with 1.3 blocks/tick and 0.009 blocks/tick² needs 94 blocks.
- Assault rifle: damage 3.5, 30 shots, range 80. Guided missile launcher: a blast, 1 shot, range 160, follows a craft.
- Missiles keep the block limits of all blasts: 12 blocks in a radius of 2 blocks.

## Decisions of the agent

- Electronics: 2 metal and 10 energy make 1 electronics in the electronics factory (first value). The good has no other source.
- Units with no topic go to a near topic: `mechanised_infantry`, `infantry_carrier` and `mobile_anti_air` to `battle_tanks`; `missile_crew` and `rocket_artillery` to `guided_missiles`; `special_forces` to `helicopters`; `jet_bomber` to `jet_fighters`; `jet_carrier` and `modern_submarine` to `missile_destroyer`; the electronics factory to `radar`.
- The last topic of era 4 does not need electronics. The factory thus belongs to era 5.
- A missile that loses its target flies straight and explodes at its maximum range, in the air.

## Review Focus

- A missile follows a target into a town of a neutral kingdom: it explodes in the air and does not hit the town.
- A helicopter lands on a roof, a tree or a ship.
- Radar shows enemies to a player: the client gets only the data that the radar sees.
- A fast jet goes from a loaded area to an area that is not loaded with a missile behind it.
- A kingdom has no electricity: radar and missile site stop and tell the reason.

---

### Task 1: Electronics and power

**Files:** Create `civ_building/electronics_factory.json`; tests. Modify `Goods`, `KingBuildings`, `modern.json`, `en_us.json`.

**Consumes:** `Recipe`, `RecipeStep` of step 15. **Produces:** the good `civilizations:electronics`; `M/sim/economy/Power.java`: `Power.isOn(Village, Building) -> boolean` for buildings with the effect `energy_per_day`.

- [ ] Tests: `factoryMakesElectronics`; `radarWithoutEnergyIsOff`; `powerGoesToDefenceFirst`; `levelThreePowerStationGivesMoreEnergy`; `screenTellsWhyABuildingIsOff`. Commit.

### Task 2: Radar and data link

**Files:** Create `civ_building/radar_station.json`; `M/sim/military/news/Radar.java`, `DataLink.java`; tests. Modify `KnownEnemies`, `Missions`, `SeaSight`, map view.

**Produces:** `Radar.areas(state, kingdomId) -> List<Circle>`; `Radar.contacts(state, kingdomId) -> List<Contact(Vec3d place, Domain domain)>`; `DataLink.shared(state, kingdomId) -> Set<Integer>` for allies that also have radar.

- [ ] Tests: `radarSeesAircraft`; `lowAircraftBehindAMountainIsHidden`; `radarDoesNotNameTheType`; `alliesSeeTheSameEnemies`; `endOfTheAllianceEndsTheLink`; `destroyedRadarForgetsAfterItsTime`; `interceptStartsFromARadarContact`; `clientGetsNoHiddenContact`. Commit.

### Task 3: Guided missiles

**Files:** Create `civ_building/missile_site.json`; data `civ_unit/missile_crew.json`, `rocket_artillery.json`, `mobile_anti_air.json`, `guided_missile.json`, `civ_weapon/guided_missile.json`, `rocket_salvo.json`; `M/sim/military/battle/Guidance.java`, `M/military/craft/MissileProjectile.java`; tests. Modify `Calibration`, `FarBattle`, `WeaponClass`.

**Produces:** `Guidance.turn(Vec3d place, Vec3d speed, Vec3d target, double maximumTurn) -> Vec3d`; the weapon class `guided`.

- [ ] Tests: `missileFollowsAJet`; `hardTurnCanEscape`; `decoyTakesTheMissile`; `lostTargetMeansNoGroundHit`; `missileAgainstAStructureNeedsAWar`; `siteNeedsARadarContact`; `missileKeepsTheBlockLimits`; `salvoStaysInTheBlastBudget` (2 ms at p95); `missileInTheAirIsCalculatedWhenTheAreaStops`; `farMissileAgreesWithTheNearMissile`. Commit.

### Task 4: Jets

**Files:** Create `civ_building/jet_airfield.json`; data `civ_unit/jet_fighter.json`, `jet_bomber.json`; models; tests. Modify only data and the calibration.

- [ ] Tests: `jetTakeOffFitsTheRunway`; `jetDoesNotUseAShortRunway`; `noLandIsMissingAtTheJetSpeed` with three seeds; `jetSlowsBeforeMissingLand`; `jetFightsWithMissilesThenGuns`; `propellerAircraftCanStillHide`; `craftCoreHasNoChange` (`TestPackTest`). Commit.

### Task 5: Helicopter and drone

**Files:** Create `civ_building/helicopter_pad.json`; data `civ_unit/helicopter.json`, `drone.json`, `special_forces.json`; `M/sim/military/craft/HoverMovement.java`; models; `G/military/HelicopterGameTest.java`. Modify `MovementFactory`, `Missions`, `AirDrop`.

**Produces:** the movement kind `hover`; `HoverMovement.landing(Ground, Vec3d near, UnitType) -> Optional<Vec3d>`.

- [ ] Tests: `helicopterStaysInTheAir`; `helicopterLandsOnFlatGround`; `helicopterDoesNotLandOnATreeOrAnAlly`; `helicopterTakesASquadAway`; `helicopterStaysBehindAHill`; `brokenRotorMeansAFastLanding`; `droneSeesAndDoesNotFight`; `droneReturnsWithoutARadio`; `specialForcesEnterATownAtNight`; `helicopterLandsOnACarrier`. Commit.

### Task 6: Battle tank and mechanised infantry

**Files:** Data `civ_unit/battle_tank.json`, `infantry_carrier.json`, `mechanised_infantry.json`, `civ_weapon/assault_rifle.json`; models; tests.

- [ ] Tests: `battleTankFiresInMotion`; `soldiersLeaveTheCarrierUnderFire`; `carrierProtectsItsSoldiers`; `oldTankUpgradesToABattleTank`; `assaultRifleIsInTheGunTable`; `eraFourArmyCanStillWinWithMoreSoldiers`; `noNewCoreClass` (`TestPackTest`). Commit.

### Task 7: Modern sea

**Files:** Data `civ_unit/missile_destroyer.json`, `jet_carrier.json`, `modern_submarine.json`; models; tests.

- [ ] Tests: `destroyerProtectsTheFleetAgainstMissiles`; `jetCarrierStartsJets`; `modernSubmarineFiresAMissile`; `submarineIsSeenAfterItsMissile`; `fleetStaysTogether`; `farFleetAgreesWithTheNearFleet`. Commit.

### Task 8: Commanders and the last proof

**Files:** Create `civ_strategy/air_strike_first.json`, `themes/modern.json`; `T/sim/military/AllErasTest.java`. Modify `Generals`, `KingWar`, `BrainLevel` data, `docs/to-be-tested.md`.

- [ ] Tests: `kingReachesTheModernEra`; `professionalSoldiersUseBrainLevel4`; `airStrikeFirstAttacksRadarAndRunways`; `eachEraPairGivesAReasonableResult` for all 10 pairs; `kingdomGoesFromEra1ToEra5` in a long simulation; `noKingdomIsStuck` in 20 kingdoms and 200 days; `battleOf240StaysInTheLimits`. Commit.

**Proof:** all eras work with no change in the core. The report lists each file in `sim/military/` that is not a new registry entry and tells why it changed.
