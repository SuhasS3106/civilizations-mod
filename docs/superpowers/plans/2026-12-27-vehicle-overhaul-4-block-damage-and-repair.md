# Vehicle overhaul 4: block damage and repair. Implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Vehicle weapons break full blocks everywhere, strong structures need more hits, and the ruler pays to repair damaged buildings.

**Architecture:** `BlockStrain` keeps the damage of blocks that are not broken yet, in memory only. `Blasts` uses it in place of the fixed resistance limit and in place of the war rule. `StructureHealth` stops the free repair. `RepairPrice` and `Repairs` calculate, pay and start a repair. The builders do the work through `village.backlog`, as `Ruins` does now.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, owo-lib screens, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-27-vehicle-overhaul-design.md`, part 4.

## Global Constraints

- No comments in Java code. Decisions go to an ADR (next number: 0109).
- The server decides damage and prices. Each new packet has a rate limit and a check.
- Old worlds load. New saved fields are optional.
- Strength factors: houses and farms 1, workshops and stations 1.5, town walls 3, forts 4, bunkers and coast batteries 6. Outside a structure: 1.
- The server forgets the damage of a block after 5 minutes (6000 ticks).
- Most blocks for each explosion: 40.
- Price = missing blocks / all blocks × construction price at the current level. Each good is rounded up. The crowns are included.
- Chests and other blocks with contents, beds and the settlement flag do not break.

## Decisions of this plan

The spec leaves these points open:

- **Force of a hit.** `force = power × 3.5 × (2 - distance / radius)`, and 0 outside the radius. The number 3.5 is `RESISTANCE_FOR_ONE_POWER`, thus one hit breaks at least the same blocks in the open field as now. (Corrected during the work: the first formula broke fewer blocks than now.)
- **Largest radius.** It increases from 2 to 3. A ball with the radius 2 has only 33 blocks, thus the limit of 40 has no effect without this.
- **Place of the factor.** It is in `LevelDefinition`, not in `Effects`. A save contains the effects of each building, thus old buildings keep old effects.
- **Reputation.** One hit costs 1 point for each broken block of the town, at least 1 and at most 10. The relation between the kingdoms decreases by 2 for each hit. `WarReason.REVENGE_AT` is -20, thus 10 hits give a reason for war.
- **Missing block.** A block of the building is missing if its place in the world is air or a liquid. A block that a player replaced with a different block is not missing.
- **Gates.** Their free daily repair stays. The spec does not name them.

## Review Focus

- A block has damage and a player replaces it: the new block starts without damage.
- 200 explosions occur in one second: the server breaks at most 80 blocks in a tick, and no request is lost.
- A player changed the inside of a house: the price does not contain these blocks.
- The land of the building is not loaded: the screen shows the saved damage, not 0 percent.
- The player clicks "Repair" two times quickly: the town pays one time.

## Tasks

`J` is `src/main/java/io/github/suhass3106/civilizations`, `C` is `src/client/java/io/github/suhass3106/civilizations/client`. Tests have the same package below `src/test/java` or `src/gametest/java`. Run a unit test with `./gradlew test --tests '*ClassName'`. Run the game tests with `./gradlew runGameTest`, and register each new class in `src/gametest/resources/fabric.mod.json`.

### Task 1: Strength of blocks

**Files:** Create `J/sim/military/siege/BlockStrain.java`. Modify `J/sim/construction/LevelDefinition.java`, the codec of the level, `data/civilizations/civ_building/*.json`. Test: `BlockStrainTest`, `BuildingStrengthTest`.

**Interfaces:**
- Produces: `BlockStrain.force(double power, double radius, double distance): double`
- Produces: `BlockStrain.hit(Pos pos, String block, double strength, double force, long tick): boolean` (true = the block breaks)
- Produces: `BlockStrain.forget(long tick)`, `BlockStrain.size(): int`, `BlockStrain.FORGETS_AFTER = 6000`
- Produces: `LevelDefinition.strength(): double` (optional field `strength`, default 1), `StructureHealth.WALL_STRENGTH = 3`

- [ ] Write the tests:
  - `aWeakBlockBreaksAtOnce`: `hit(pos, "minecraft:oak_planks", 3, 8.75, 0)` is true.
  - `aWallNeedsMoreHits`: strength 18, force 7: false, false, true.
  - `damageIsForgottenAfterFiveMinutes`: strength 18, force 7 at tick 0, `forget(6001)`, then `size()` is 0 and the next two hits are false.
  - `aNewBlockStartsWithoutDamage`: two hits on `stone_bricks`, then a hit on `oak_log` with strength 18 at the same place is false.
  - `forceDecreasesWithDistance`: `force(2.5, 2, 0)` is 17.5, `force(2.5, 2, 2)` is 8.75, and `force(2.5, 2, 2.1)` is 0.
  - `eachBuildingHasItsStrength`: house 1, steelworks 1.5, `star_fort_gate` 4, bunker 6, coast_battery 6, wheat_field 1.
- [ ] Run them. Expected: they do not compile.
- [ ] Implement. The key of the map is `Pos`. A changed block name replaces the entry.
- [ ] Write `"strength"` into the building files: 1.5 for works, factories, mines, depots, stations, shipyard, dock and airfields; 4 for `star_fort*`, `cannon_post`, `anti_air_post`, `portal_guard` and trenches; 6 for `bunker`, `coast_battery` and `missile_site`. All others have no field.
- [ ] Run the tests. Expected: PASS. Commit: `feat(siege): strength of blocks and structures`.

### Task 2: Weapons break blocks everywhere

**Files:** Modify `J/military/siege/Blasts.java`, `J/military/craft/MissileProjectile.java` (`isAtWarHere`), `J/military/craft/Crush.java`, `J/config/CivConfigModel.java`, `civ_weapon/*.json`. Test: `BlastsGameTest` (extend), `SolidCraftGameTest` (extend, it has the crush tests).

**Interfaces:**
- Consumes: `BlockStrain`, `LevelDefinition.strength()`.
- Produces: `CivConfigModel.vehiclesBreakBlocksInPeace = true`.
- Produces: `Blasts.LARGEST_RADIUS = 3`, `Blasts.MOST_BLOCKS = 40`, `Blasts.BLOCKS_IN_A_TICK = 80`.
- Produces: `Blasts.Broken(Village village, int kingdomId, Entity shooter, int blocks)`, given to `HitsInPeace.report(...)` of task 3.

- [ ] Write the game tests:
  - `aTankShotBreaksAHouseInPeace`: a shot of a player at a town that is not an enemy breaks at least 1 block.
  - `aTankShotBreaksTheOwnTown`: the same in the town of the player.
  - `aWallNeedsMoreShotsThanAHouse`: count the shots until the first full block breaks. The wall needs more.
  - `peaceRuleProtectsTowns`: with `vehiclesBreakBlocksInPeace = false`, no block breaks.
  - `chestsBedsAndTheFlagStay`.
  - `manyBlastsBreakBlocksInMoreThanOneTick`: 10 blasts in one tick: after 1 tick at most 80 blocks are broken, after 20 ticks no work is left.
- [ ] Run them. Expected: FAIL, because `isAllowed` needs a war.
- [ ] Implement. `isAllowed` returns true for a vehicle or a player with a vehicle weapon, if the option permits it. Vehicles that the computer drives still fire only in a war. Remove the peace rule of `MissileProjectile.isAtWarHere` in the same way.
- [ ] Set `max_blocks` to 40 for bomb, battle_tank_gun, coast_gun, naval_gun, ship_gun, howitzer, guided_missile and rocket_salvo; to 24 for tank_gun, field_gun, mortar, cannon and ship_cannon. Set `block_radius` to 3 for bomb, coast_gun, ship_gun and guided_missile.
- [ ] A crash uses the same limits. Crush breaks the tag `civilizations:crushed_by_tanks` in towns too, with the same option.
- [ ] Run the game tests. Expected: PASS. Commit: `feat(siege): vehicle weapons break full blocks in peace and in war`.

### Task 3: Cost of a hit in peace

**Files:** Create `J/military/siege/HitsInPeace.java`. Modify `J/sim/reputation/ReputationEvent.java` (`SHELLED_TOWN`), `J/config/ReputationAmounts.java`, `J/village/ReputationListeners.java`, `en_us.json`. Test: `HitsInPeaceGameTest`.

**Interfaces:**
- Produces: `HitsInPeace.points(int blocks): int` = `clamp(blocks, 1, 10)`; `HitsInPeace.report(ServerLevel, CivServer, Broken)`.
- Consumes: `Relations.event(Kingdom owner, int attacker, "shelling", -2)`, `Reputation.apply`.

- [ ] Write the tests: `aHitInPeaceCostsReputation` (12 blocks: -10), `tenHitsGiveAReasonForWar` (`WarReason.of` gives `REVENGE`), `aHitInWarCostsNothing`, `aHitOnTheOwnTownCostsNothing`, `aPlayerWithoutAKingdomLosesOnlyReputation`.
- [ ] Run them. Expected: FAIL.
- [ ] Implement. The shooter gets one message for each town in 10 seconds: "Your shot damaged %s. Reputation %s."
- [ ] Run the tests. Expected: PASS. Commit: `feat(siege): a hit in peace costs reputation`.

### Task 4: Price and work of a repair

**Files:** Create `J/sim/military/siege/RepairPrice.java`, `J/sim/military/siege/Repairs.java`, `J/military/siege/DamageSurvey.java`, `data/civilizations/wall_prices.json`. Modify `StructureDamage`, `StructureHealth.daily`, `Ruins`, `SiegeCodecs`, `KingWork`. Test: `RepairPriceTest`, `RepairsTest`, `RepairGameTest`.

**Interfaces:**
- Produces: `RepairPrice.of(List<Cost> construction, double damage): List<Cost>` and `RepairPrice.missing(List<Cost> price, Village payer): List<Cost>`
- Produces: `DamageSurvey.share(ServerLevel, CivServer, Structure): double` = `max(missing / all, lost / full)`; if the land is not loaded, only `lost / full`
- Produces: `Repairs.start(CivWorldState, Village, StructureId, List<Cost> price): Repairs.Result` with `STARTED, NOT_DAMAGED, ALREADY_REPAIRING, UNDER_SIEGE, MISSING_GOODS`
- Produces: `StructureDamage.repairing(): boolean` (optional in the codec, default false)

- [ ] Write the tests:
  - `priceIsTheShareOfTheConstructionPrice`: house level 2 (40 crowns, 40 wood) at 25 percent: 10 crowns and 10 wood.
  - `eachGoodIsRoundedUp`: 15 wood at 10 percent is 2.
  - `wallsHaveAPrice`: each template below `structure/wall*` and `structure/gate` has an entry in `wall_prices.json`.
  - `theTownPaysOneTime`: two calls of `start`: `STARTED`, then `ALREADY_REPAIRING`. The stockpile decreases one time.
  - `noRepairInASiege`, `newDamageStopsTheRepair` (`repairing` is false after `damage`).
  - `noFreeRepairInATownOfAPlayer`: `StructureHealth.daily` for 10 days does not change `lost`.
  - `aKingPaysForARepair`: a king with goods starts the repair of the building with the most damage. A king without goods does not.
  - Game test `buildersPutTheBlocksBackFromTheBottom`: break 10 blocks, start the repair, and all 10 blocks are correct at the end. Each block is not lower than the one before it.
  - `oldSavesLoad`: a `StructureDamage` without the field `repairing` loads.
- [ ] Run them. Expected: FAIL.
- [ ] Implement. `Repairs.start` pays with `Cost.payAll`. `Ruins` then puts one `WorkItem` for each missing block into the backlog. When no item of the building is left, `lost` becomes 0 and `startWork` gives the effects back. In land that is not loaded, the daily labour of `StructureHealth` decreases `lost`, but only while `repairing` is true.
- [ ] A building that is hit but not in the list gets an entry with `lost` = 0, thus a building with broken blocks is always in the list.
- [ ] Run the tests. Expected: PASS. Commit: `feat(siege): a repair costs its share of the construction price`.

### Task 5: List of damaged buildings

**Files:** Create `C/screen/section/DamageCard.java`. Modify `J/ui/view/ViewPart.java`, `RealmViews`, `J/network/RealmPayloads.java`, `J/realm/RealmRequests.java`, `C/screen/section/RealmSection.java`, `en_us.json`. Test: `RealmViewsTest` (extend), `RepairRequestGameTest`.

**Interfaces:**
- Consumes: `DamageSurvey.share`, `RepairPrice`, `Repairs.start`.
- Produces: `ViewPart.DamagePart(List<DamageRow> rows)` with `DamageRow(StructureId id, String name, int percent, List<Cost> price, List<Cost> missing, boolean repairing, boolean siege)`
- Produces: packets `RepairRequest(StructureId id)` and `RepairAllRequest()`; both need `Right.BUILD` through `RealmRequests.withVillage`.

- [ ] Write the tests: `damagedBuildingsAreInTheList` (most damage first), `withoutTheRightNothingStarts`, `repairAllStopsWhenTheGoodsEnd` (it starts the repairs that the town can pay, in the order of the list, and tells how many), `aBuildingOfADifferentTownIsRefused`.
- [ ] Run them. Expected: FAIL.
- [ ] Implement. The card is in the left column of "Realm" below the approval bar. It shows only if a building is damaged. Each row has the name, the percent, the price and "Repair". The button is not active if goods are missing, and its tooltip shows them ("Missing: 12 wood"). "Repair all" is above the list. During a siege the buttons are not active, and the tooltip tells why.
- [ ] The survey runs at most one time each second, and only for a town with an open royal screen.
- [ ] Run the tests. Expected: PASS. Commit: `feat(realm): list of damaged buildings with a repair button`.

### Task 6: End of part 4

- [ ] Load test: 30 vehicles fire for 60 seconds at a town. Write the time of a tick (p95) into `docs/battle-load-report.md`. Limit: at most 5 ms more than without the shots.
- [ ] Write ADR 0109, and replace the last sentence of the point "Crush" in ADR 0107 with a link to it. Add the test list to `docs/to-be-tested.md`.
- [ ] `./gradlew build` and the full `./gradlew runGameTest`. Expected: no failure. Commit. Start the game for the user.
