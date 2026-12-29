# Civilizations Mod — Open Items + Plans 10, 20, 22, 23 Implementation Summary

## Commits Included (Incremental on top of origin/main + first 7 patches)
```
94d3b6ad Implement Plan 10: ArmyViews, MemberViews, OrderSlots, ArmyPayloads, ArmyOrders, HornItem, SavedReport, and SquadMind target resolution
a111e12f Implement Plan 23: CraftParts3d models for all 43 craft, item models, and missing building level templates
5c6d1e8b Implement Plan 20: kingdom members, role rights, votes, offline grace, and payload guard
d29f4a49 Wire State 2-4 open items into live simulation, world, and tests
b0ac2e3c Implement Plan 22 Tasks 4-7: sinking, broken-block rep, portals, fabric, train price
e9c6d252 Implement Plan 22 tasks 1-3 (weapon tuning config, rifle balance, 3-min stalemate, 75% easy victory) and fix KingBuildingsTest
```

## What Was Fixed & Implemented
1. **State 1 Fix (`KingBuildingsTest`)**:
   - Fixed `KingBuildingsTest.aggressiveKingAttacksANeighbourWithoutAnArmy()` (`KingTrade.buyFromMarket`, `KingBuildings` naval deferral until `army_camp`, `KingWar.act` direct war on `WEAKNESS`).
2. **State 2, 3, and 4 Open Items Wired Into Live Gameplay**:
   - `MilitaryComplex` (`trainingBonus` in `Recruitment`, `healingBonus` in `Healing`).
   - `TrainMarch.planTroopTrain` wired into `RoutePlanner` and `LandRoutes`.
   - `CarrierDeck` hosting/movement wired into `ArmyLife` and `Missions` (carrier deck takeoff).
   - `Telegraph.polePositions` wired into `TelegraphPoles` (live world placement on loaded chunks).
   - `Brains.accuracyFactor` wired into `FarBattle`; `Brains.choose` wired into `SquadMind`.
   - `TrenchLine.damageFactor` wired into `FarBattle`; `TrenchLine.wireSpeedFactor` wired into `SoldierDriver`; `Minefields.clear` wired into `ArmyLife` for engineer squads.
   - `DiveMovement.canHitSubmerged` wired into `SeaBattles`; `DiveMovement.renderPosition` wired into `CraftBodies`.
   - `Mission.Kind.ESCORT` auto-assignment wired into `Missions`; ground taxiing (`TAXI_SPEED`) wired into `WingMovement`.
   - `KingTrade.tradeGood` (other goods) and `KingWar.seekAlliesAndWeapons` (weapon ammunition purchases).
   - `GrowthService.queueUnloaded` builds full template blocks & footprint from `civ.templates()`.
   - `WreckDisplay` renders craft wrecks & smoke on loaded chunks.
   - `WaterSupply` (water demand, well/source supply, rail water delivery) wired into `Simulation.daily`.
   - `RailMaintenance` (max grade, min curve radius, arch pillars, road crossings, broken bed repair, `worldPlanVersion` & old rail save migration wired into `CivServer`).
3. **Plan 22 (Author Decisions)**:
   - `/civ war weapon` runtime tuning + `config/civilizations-weapons.json` (`WeaponChange`, `WeaponTuning`, `WeaponCommands`).
   - `Fighter.takeBullet` burst fix + rifle rebalance (`AllErasTest.riflemenDoNotCrushLaterInfantry` & `eachEraPairGivesAReasonableResult` pass).
   - `WarReason.EASY_VICTORY = 0.75`, 3-minute (`3_600` ticks) stalemate timeout with 1-day cooldown (`WarRecords.Stalemate`).
   - `SeaBattles.sink` coast swim/rescue distances & `SeaMarch.landWhenBlocked`.
   - `ReputationEvent.BROKEN_BLOCK` + `BrokenBlocks` listener (`PlayerBlockBreakEvents.AFTER` + `Bullets`).
   - NPC kings build `portal_building` when settlements are `> 1000` blocks apart.
   - `Goods.WOOL` / `Goods.FABRIC` / `Goods.WATER`, refinery wool-to-fabric, `field_camp`/`hospital` fabric cost, crown cost for trains (`TrainDispatch.buy`).
4. **Plan 20 (Large Multiplayer)**:
   - `Right`, `Member`, `Rights`, `Members`, `Kingdom` persistence (`StateCodecs`), `Roles.mayOrder`.
   - `Ballot`, `Vote`, `Votes` (1-day duration, early close, quorum, ruler peace tiebreak, absent ruler replacement, `WarCodecs`, `Simulation`).
   - `TownHallClock` 5-minute combat offline grace (`6_000` ticks within 128 blocks), any member online check, last settlement safe, `KingWar` offline skip.
   - `MemberViews`, `PayloadGuard` (rate limit, finite coords, text length, throttled logging).
5. **Plan 10 (Army Screens)**:
   - `ArmyViews` (9-slot order bar, rough enemy size rounded to 5, radar tracks, saved reports, role `canOrder`).
   - `OrderSlots` (`Selection`, `RaisedMapState`, mixed-type 5-slot cap, max 6 groups, wheel, lost target fallback, field command range).
   - `ArmyPayloads.OrderSquads`, `ArmyOrders.give` (guarded by `PayloadGuard` + `Roles.mayOrder`).
   - `SquadMind.resolveTarget` (place, area, squad, craft, settlement, structure, route, player + last-known fallback).
   - `HornItem` + `CivItems.HORN` / `CivItems.FABRIC`, era `command_tool` mapping, `WarRecords.SavedReport` (last 20 per kingdom persisted in `WarCodecs`).
6. **Plan 23 (Models & Structures)**:
   - `CraftParts3d` + `CraftLook.of(unitId)` covering all 43 craft units (0 box fallbacks left!) + 64x64 entity PNG textures.
   - Item models & textures (`assault_rifle`, `horn`, `field_telephone`, `radio`, `data_link`, `fabric`, `sniper_rifle`, `rocket_launcher`).
   - Missing building level templates (`power_station` L2/3, `gunpowder_factory` L2/3, `gunsmith_shop` L2/3, `army_camp` L3, `university` L2/3, `rail_depot`, `trench`).
   - **Untouched**: `bunker/level_1.txt`, `coal_mine/level_1.txt`, and `missile_site/level_1.txt` (author's stashed WIP preserved).

## Verification
All targeted unit tests (`OrderSlotsTest`, `RightsTest`, `VotesTest`, `CraftModelFilesTest`, `OpenItemsWiringTest`, `Plan22DecisionsTest`, `WeaponTuningTest`, `FarBulletsTest`, `WarOpenItemsTest`, `KingBuildingsTest`, `KingWarTest`, `StateCodecsTest`, `CoreIsolationTest`) and `checkstyleMain`, `checkstyleClient`, `checkstyleTest` PASS.
