# Civilizations Mod — Open Items Implementation Summary

Base commit: `4b8d8e3` (`main`)
Branch: `war/open-items` (7 commits, all passing targeted unit tests, `CoreIsolationTest`, `StateCodecsTest`, `checkstyleMain`, and `checkstyleTest` on Java 25)

## Commits Included

1. **`abe0a9b` — Battle fixes & balance**
   - Accumulated burst hits within `HitRules.PROTECTED_ABOVE` (10 ticks) in `FarBattle`/`Fighter` + recalibrated `bomb` and `firearm` values in `civ_calibration/default.json`.
   - Removed the second-side advantage in `ArmyCommands.startBattle` (`FarBattleStatisticsTest.equalSidesWinHalfInOneWorld`).
   - Added stalemate timeout (`Battle.quietSteps`, `BattleReport.STALEMATE`, `FarBattle.STALEMATE_STEPS = 300`, `NearBattles`).
   - Fixed premature `TRAPPED` detection in `SoldierDriver.searchBack` (`canReachSteadyFriend`).
   - Fixed ignored order targets (`OrderTargets`, `SquadMind`, `Bands`) and squad following of player-steered craft.
   - Restricted `Repair.field` metal pulls to nearby own settlements or working-linked depots.

2. **`fa3d3d4` — Other bugs**
   - Added optional `topic` field to `GunsmithOffer` + `GunsmithCodecs.OFFER` and Era 3 guns (`revolver`, `rifle`, `machine_gun`) to `civ_gunsmith/shop.json`.
   - Synced fuel speed penalty (`SPEED_FACTOR`) and `FUEL_PERCENT` onto `CraftBody` and aircraft HUD (`CraftPrediction` / `en_us.json`).
   - Fixed Nether/End players counting as offline for capture (`PlayerPlaces.isOnline` / `CivServer`).
   - Persisted and updated cut-off town reports across restarts and messenger arrivals (`KnownVillages`).
   - Added Nether road wait timeout & rerouting (`Army.netherWaitTicks`) and retired Nether road block cleanup (`PortalLinks`, `NetherRoads`).
   - Required actual walls for closed gates to block armies (`Village.walled`, `Founding.placeGates`, `Gates.keepOut`).

3. **`eb785f7` — NPC kings**
   - Gave newly founded NPC settlements starter houses and wheat fields (`Flags.plant`) so they don't starve.
   - Seed-based deposit claiming (`KingClaims`) and unloaded NPC construction (`GrowthService.runUnloadedNpc`).
   - Naval building orders (`dock`, `shipyard`, `coast_battery`), wartime mine laying (`KingWar.layMines`), and sea-attack routing.
   - Inter-kingdom metal trade (`KingTrade.buyFromMarket`) and alliance/weapon-buying diplomacy (`KingWar.seekAlliesAndWeapons`).
   - Siege supply-line interception, starving besieger withdrawal, and `bombard_then_attack` siege strategy (`SiegeSupply` / `KingWar`).

4. **`3411da6` — Speed & performance**
   - Spatial hash grids in `Encounters` (cell 128) and `TownHallClock` (cell 64) eliminating `O(N^2)` army scans.
   - `Structures.near` in `Blasts` so explosions only inspect nearby structures instead of scanning every building/wall in the village.
   - Incremental settlement founding in `KingdomActivation` (`Founding.begin` / `Founding.addSettlement`, 1 settlement per tick).

5. **`a408556` — Trained brains, 1-day wrecks, gun relocation & moving tank accuracy**
   - Connected `BrainLevel` levels 1–4 (`Brains.java`), deterministic trained `Network` instances, and `professional_soldiers` topic to morale (`Experience`), suppression (`Suppression`), and tactical choices.
   - Persisted destroyed craft wrecks for 1 day (`WarRecords.Wreck`, `WarCodecs`, `Wrecks.STAY_TICKS`, `CraftLife` cleanup).
   - Added `GunRelocation` shoot-and-scoot on mobile artillery hit (`CraftHits`) and moving fire accuracy scaling (`moving_accuracy` in `tank.json`, `battle_tank.json`, `CraftGuns`).

6. **`f280048` — War engine units, trenches, submarines, carriers, telegraph poles & air missions**
   - Added unit JSONs: `engineer`, `sniper`, `anti_tank_crew`, `rocket_crew`, `armoured_car`, `half_track`, `armoured_train`, `balloon`, `aircraft_carrier`, `jet_carrier`.
   - Added weapon JSONs (`anti_tank_rifle`, `depth_charge`), building JSONs (`trench`, `rail_depot`), and strategy (`trench_defence`), plus `en_us.json` names.
   - Added `TrenchLine` cover & barbed-wire logic and `Minefields.clear` for engineers.
   - Added `DiveMovement` (submerged submarine depth + underwater torpedo/depth-charge targeting) and `CraftBody.broadcastToPlayer` stealth hiding submerged submarines from enemy clients; added `depth_charge` to `destroyer` and `missile_destroyer`.
   - Added `CarrierDeck` for aircraft/jet carriers and ship-based helicopters (`missile_destroyer`).
   - Added `Telegraph.polePositions` (16-block spacing), `Mission.Kind.ESCORT`, and `AirFire` ground-strafing of enemy soldiers.

7. **`8cd4065` — Military complex, troop trains, world plan version, async world locate & unit tests**
   - Added `MilitaryComplex` synergies and `TrainMarch` 3x-speed troop train routing along working rail links.
   - Added `CivWorldState.WORLD_PLAN_VERSION` / `worldPlanVersion` persisted in `StateCodecs`.
   - Made `/civ world locate` run off-thread on `CivServer.planningExecutor()`.
   - Added `WarOpenItemsTest` covering all new war engine features.

## Notes on Remaining Author-Dependent / Long In-Game Items
- **Custom 3D models & structure NBT files**: New units and buildings (`trench`, `rail_depot`, `balloon`, `aircraft_carrier`, `jet_carrier`, `armoured_train`, `armoured_car`, `half_track`) currently reference existing templates/models as safe fallbacks until author assets are added.
- **Long in-game soak / game tests**: `runGameTest` flaky batch isolation, 240-soldier live server load benchmark, and full real-economy Era 1–5 live soak require running the Minecraft server game test suite locally.
- **Older railway curve/arch geometry & truss bed repair**: Left untouched to keep the diff focused and risk-free; can be tackled in a dedicated railway follow-up branch.
