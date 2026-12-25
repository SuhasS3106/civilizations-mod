# Step 14: Gunpowder Era Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A kingdom of a player and an NPC kingdom go to era 2 and fight with muskets, cannons, star forts and sailing warships.

**Architecture:** Soldiers use the flying bullets of step 2c and the gun files of step 5c. Cannon, mortar and warship are data on the craft code of step 11. An upgrade changes the type of a soldier and keeps the person.

**Tech Stack:** Java 25, Fabric, Blocksmith models, JUnit, game tests.

**Spec:** M 1.1, 1.2, 2.4, 2.5, 4.2, 5.5, 7.3, 7.6, 10 (step 12); D 2.4, 12, 13.1, 13.2, 13.7.

## Before this plan

- Merge `war/3` and `war/13` first. `March.Leg` then needs the fields `way` and `portalLinkId`. A portal leg has length 0.
- Read what step 11 has on `war/3`: `CraftGuns`, `CraftHits`, `StoneProjectile`, `Lob`, `Voyages`, `CraftBuilding`. Use these classes. Do not write a second version.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Musket: damage 14, 1 shot, good range 60. Pistol: 8, 1, 24. Blunderbuss: 8 × 2.5, 1, 12.
- 1 wood and 1 ore make 2 powder. Ammunition decreases when the weapon fires, not when it hits.
- A blast breaks a maximum of 12 blocks in a radius of 2 blocks, and only in a war. Containers and beds never break.
- Each new weapon class has its calibration in the same task. The battle tests of M 7.1 must pass with it.

## Decisions of the agent

The spec does not give these points. The author can change each one.

- The family connects the types of an upgrade: archer, musketeer, rifleman have the family `archer`. Spearman and pikeman have the family `spearman`. Cavalry and dragoon have the family of the knight.
- Units with no topic go to a near topic: `pikeman` to `musketeers`, `dragoon` to `grenadiers`.
- An upgrade costs the difference of the goods of the two types, and half a day in an army camp. The soldier keeps name, experience and morale.
- The topic `cannon` unlocks the arsenal and the cannon post.

## Review Focus

- A squad has two weapon types after a part of it got an upgrade: each soldier uses the correct ammunition and range.
- A musket line fires while a friend walks through the line: the shooter waits.
- The arsenal or the gunpowder factory burns with a player inside: the blast keeps the block limits.
- A kingdom loses its gunpowder factory after the era change: the era stays, and the soldiers fight with bayonets when the powder is gone.
- A cannon crew dies while the cannon is loaded: the shot is not lost and does not fire alone.

---

### Task 1: Upgrade of units

**Files:** Create `M/sim/military/Upgrades.java`; `T/sim/military/UpgradesTest.java`. Modify `Soldier`, `ArmyLife`, `Recruitment`, `ArmyLifeCommands`, `MilitaryCodecs`.

**Produces:** `Upgrades.next(CivWorldState, TopicTree, MilitaryCatalog, int kingdomId, String unitId) -> Optional<UnitType>`; `Upgrades.order(state, topics, catalog, squadId) -> Result` with `STARTED, NOT_AT_A_CAMP, LOCKED, CANNOT_PAY, NEWEST`; `Upgrades.daily(state, catalog)`.

- [ ] Tests: `archerBecomesAMusketeer`; `upgradeKeepsNameExperienceAndMorale`; `upgradeNeedsTheTopic`; `upgradeNeedsACamp`; `costIsTheDifferenceOfTheGoods`; `halfASquadWithoutGoodsStaysOld`; `mixedSquadKeepsTwoAmmunitionTypes`; `kingUpgradesTheBestSquadFirst`; `upgradeSurvivesSaveAndLoad`. Commit.

### Task 2: Soldiers with guns

**Files:** Create data `civ_unit/musketeer.json`, `pikeman.json`, `dragoon.json`, `grenadier.json`, `civ_weapon/bayonet.json`, `grenade.json`; `M/military/body/SoldierGun.java`, `M/military/body/GrenadeProjectile.java`; `G/military/SoldierGunGameTest.java`. Modify `SoldierDriver`, `RuleMind`, `Formations`, `Calibration`, `civ_calibration/default.json`, `gunpowder.json`.

**Produces:** `SoldierGun.fire(ServerLevel, SoldierBody, Soldier, WeaponType, Vec3 aim) -> boolean`, which adds a bullet to `Bullets` and uses one ammunition; the formation `loose` as normal state when the enemy has a firearm.

- [ ] Tests: `musketeerReloadsBetweenShots`; `musketeerHoldsFireNearAFriend`; `musketeerUsesTheBayonetInCloseCombat`; `emptyMusketeerUsesTheBayonet`; `lineFiresTogetherAfterTheOrder`; `looseFormationAgainstGuns`; `dragoonLeavesTheHorseToFire`; `grenadeKeepsTheBlockLimits`; `grenadierDoesNotThrowNearFriends`; `farMusketBattleAgreesWithTheNearBattle`. Commit.

### Task 3: Powder, arsenal and ammunition

**Files:** Create `civ_building/arsenal.json` (level 1 uses the existing structure), `M/sim/economy/ArsenalStep.java`, `M/military/siege/PowderStore.java`; tests. Modify `Effects`, `DefinitionCodecs`, `DailyStep`, `Supply`, `Goods`, `Gunsmith`, `en_us.json`.

`DefinitionCodecs.EFFECTS` has 16 fields and is full. Divide it into two `MapCodec` parts before you add a field.

**Produces:** the good `civilizations:heavy_ammunition`; the effects `cartridges_per_day` and `shells_per_day`; `ArsenalStep.run(Village, SimConfig)`; `PowderStore.blast(ServerLevel, Village, Building)`.

First values: 1 powder and 1 metal make 8 light ammunition. 2 powder and 2 metal make 1 heavy ammunition.

- [ ] Tests: `arsenalMakesCartridgesFromPowder`; `arsenalWithoutStaffMakesNothing`; `arsenalKeepsAReserveOfMetal`; `gunTablesOfTheArsenalWork`; `burnedFactoryExplodesOnce`; `explosionRemovesTheStoredPowder`; `explosionKeepsTheBlockLimits`; `oldBuildingFilesStillLoad`. Commit.

### Task 4: Cannon and mortar

**Files:** Create data `civ_unit/cannon.json`, `mortar.json`, `civ_weapon/cannon.json`, `mortar.json`, `civ_building/cannon_post.json`; models with a box as stand-in; `G/military/CannonGameTest.java`. Modify `CraftGuns`, `Bombardment`, `Commander`, `Calibration`.

**Produces:** unit parameter `arc` with the values `flat` and `high`. `CraftGuns` reads it. No Java class has the name of a unit.

- [ ] Tests: `cannonNeedsAFreeLine`; `mortarFiresOverAWall`; `cannonBreaksAMedievalWallIn12Shots` (first value); `ballGoesThroughTwoSoldiers`; `artilleryStaysBehindTheFront`; `artilleryDoesNotMoveWithoutProtection`; `cannonCrewIsANormalTarget`; `loadedCannonWaitsForANewCrew`; `horsesPullACannonOnAMarch`; `cannonPostTurnsToTheEnemy`; `farSiegeAgreesWithTheNearSiege`. Commit.

### Task 5: Star fort

**Files:** Create `M/sim/construction/StarFort.java`, `civ_building/star_fort.json`; tests. Modify `WallRing`, `SiegeDamage`, `Structures`, `KingBuildings`. The structures `star_fort_wall`, `star_fort_corner` and `star_fort_gate` exist.

**Produces:** `StarFort.plan(WallRing, TemplateShapes) -> List<Part>` with `record Part(Kind kind, Pos origin, int rotation)` and the kinds `WALL, CORNER, GATE`. It reads each size from the template. The old wall stays until the new part is ready.

- [ ] Tests: `partsConnectWithoutAGap`; `sizeComesFromTheTemplate`; `eachCornerHasACannonPlace`; `townStaysClosedDuringTheWork`; `starFortResistsACannonThreeTimesLonger` (first value); `gateItemFitsTheOpening`; `playerBuildingInTheWayStopsThePart` with a reason; `kingWithAnEnemyWithCannonsBuildsIt`. Commit.

### Task 6: Sailing warship

**Files:** Create data `civ_unit/sailing_warship.json`, `civ_weapon/ship_cannon.json`; model; `G/military/WarshipGameTest.java`. Modify `Voyages`, `CraftGuns`, `Encounters`.

Size 28 by 7, water depth 3. The guns are at the two sides.

**Produces:** `M/sim/military/craft/SeaFight.java`: `SeaFight.course(CraftView own, CraftView enemy, double bestRange) -> Heading`. The ship shows the side with loaded guns.

- [ ] Tests: `warshipShowsItsSide`; `warshipKeepsItsBestRange`; `sideWithoutLoadedGunsTurnsAway`; `warshipDoesNotEnterWaterOfDepth2`; `warshipStopsBeforeACannonPost`; `warshipBombardsATownInAWar`; `sunkShipLosesItsPassengers`; `transportWaitsForItsProtection`; `farSeaFightAgreesWithTheNearFight`. Commit.

### Task 7: The era change

**Files:** Create `themes/gunpowder.json`, `civ_building/university.json`; `T/sim/research/EraChangeTest.java`; `G/military/MixedEraGameTest.java`. Modify `Research`, `KingBuildings`, `Strategies`, `themes` texts, `docs/to-be-tested.md`.

- [ ] Tests: `kingReachesTheGunpowderEra` in the simulation of a year; `eraStaysWhenAKeyBuildingFalls`; `factoryStopsWithoutItsKeyBuilding`; `capturedTownGetsTheEraOfItsRuler`; `soldEarlyGunCanBeUsedButNotMade`; `drilledSoldiersUseBrainLevel2`; `mixedEraBattleFavoursMuskets` on open ground; `medievalAmbushCanStillWin` in a forest; `themeChangesWithTheEra`; `universityGivesKnowledge`. Commit.

**Proof:** a kingdom of a player and an NPC kingdom change the era. A mixed-era battle gives the expected result. 240 soldiers with muskets stay in the limits of M 8.4.
