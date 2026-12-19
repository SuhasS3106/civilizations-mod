# Factions 6: Resources and Logistics Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A ruler can claim resource land, collect wood and ore, move them home by road or rail, and refine ore into metal. A busy outpost station becomes a town. People expect public services.

**Architecture:** An outpost is a `Village` with the kind `OUTPOST` and a parent settlement. Thus, its buildings, citizens, stations and trains use the current code with no second system. A `Link` moves goods from a camp to the parent each day. All rules are daily steps in the simulation core.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, Mojang codecs, owo-ui, JUnit 6, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-19-factions-territory-design.md`, sections 7.1, 8 and 9.

## Global Constraints

- All shared rules in `2026-12-19-factions-00-progress.md` apply. Plan 5 is merged.
- Houses, small fields, large fields and storehouses cost only coins.
- Goods leave a camp only through a working link. With no link, they stay. With a full store, production stops.
- A station town starts only if its station is 400 blocks or more from each settlement. It becomes a settlement at 15 citizens.
- NPC kings build no rail line. Their people do not expect one.
- All amounts in this plan are first values. They are in `KingdomSettings` or in the building definitions.

## Review Focus

1. **The player breaks one block of the road.** Expected: the link stops, the screen says why, and a repair starts it again. Test: `brokenRoadStopsTheLink` and `repairedRoadWorksAgain` (Task 4).
2. **The parent settlement has no storage space.** Expected: goods stay at the camp. Nothing disappears. Test: `fullStorehouseKeepsGoodsAtTheCamp` (Task 4).
3. **Two kingdoms build an outpost on the same land.** Expected: the first finished one gets the land, the other gets a full refund. Test: `slowerOutpostIsRefunded` (Task 2).
4. **The parent settlement changes kingdom or is gone.** Expected: the outpost goes with its parent, or gets the nearest settlement of its kingdom. Test: `outpostFollowsItsParent` (Task 2).
5. **A crowned capital is already behind on services.** Expected: 20 days for the rail line, and a clear list of what is missing. Test: `railLineHasTwentyDays` (Task 6).

---

### Task 1: Goods and costs

**Files:**
- Create: `sim/economy/Goods.java`, `sim/construction/GoodsCost.java`
- Modify: `WorkApplication.java`, `Cost.java`, `DefinitionCodecs.java`, `ConstructionOrders.java`, `GrowthNeeds.java`, `RealmViews.java`, `ViewPart.java`, `BuildSection.java`, `TreasurySection.java`, `civ_building/{town_hall,warehouse,train_station}.json`
- Test: `GoodsTest`, `GoodsCostTest`, `ConstructionOrdersTest`, `RealmViewsTest`, `DefinitionCodecsTest`

**Interfaces:**
- Produces:
  - `Goods.WOOD = "civilizations:wood"`, `Goods.ORE = "civilizations:ore"`, `Goods.METAL = "civilizations:metal"`, `static String Goods.fromItem(String itemId)`: an item whose path ends with `_log`, `_wood`, `_stem` or `_hyphae` gives `WOOD`. All other items stay the same.
  - `record GoodsCost(String good, long amount) implements Cost`, JSON `{ "type": "civilizations:goods", "good": "civilizations:wood", "amount": 60 }`.
  - `record ViewPart.CostRow(String good, long amount, long have)`. The views use a list of `CostRow` in place of one coin number. The good id for coins is `civilizations:coins`.

First costs, in addition to the coins: town hall 3 to 5, warehouse 3 to 5 and station 3 to 5 cost wood 100, 200, 400 and metal 20, 60, 150. A demolition refunds goods with the current rate of 0.25.

- [ ] **Step 1: Write the failing tests:** `logsBecomeWood` (oak log, stripped birch wood, crimson stem), `stoneStaysStone`, `goodsCostIsPaidFromTheStockpile`, `oneMissingGoodTakesNothing` (coins are enough, wood is not: both stay), `refundGivesGoodsBack`, `houseCostsOnlyCoins`, `viewShowsAllCosts`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.** Remove each cast to `CoinsCost` in `RealmViews` and `GrowthNeeds`.
- [ ] **Step 4: Run** `./gradlew.bat build`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(economy): wood, ore and metal as goods`.

### Task 2: Outposts and claims

**Files:**
- Create: `sim/VillageKind.java`, `sim/kingdom/Claims.java`, `src/main/templates/{outpost,bunkhouse}/level_1.txt`, `civ_building/{outpost,bunkhouse}.json`
- Modify: `sim/Village.java`, `sim/DailyStep.java`, `sim/DailyAccount.java`, `sim/Simulation.java` (`complete`), `PlacementValidator.java`, `PlacementService.java`, `StateCodecs.java`, `realm/BuildActions.java`, `MapComponent.java`
- Test: `ClaimsTest`, `DailyAccountTest`, `StateCodecsTest`, `src/gametest/java/.../construction/OutpostGameTest.java`

**Interfaces:**
- Consumes: `Territory`, `CivWorldState.claimedLands`, `Resource` (plan 5).
- Produces:
  - `enum VillageKind { SETTLEMENT, OUTPOST }`, `Village.kind`, `Village.parentId` (`Integer`), `Village.districtKey` (`String`, the resource land of an outpost).
  - `Claims.ClaimResult Claims.start(CivWorldState state, Territory territory, Village parent, Pos centre, long day)`, sealed as `Started(int villageId)` or `Refused(String reason)`.
  - `static void Claims.finish(CivWorldState state, Village outpost, SimConfig config)`: called from `Simulation.complete` for the first building.
  - `static Optional<Village> Claims.payer(CivWorldState state, Village village)`: the parent for an outpost, the village itself for a settlement.

Rules:

- The outpost costs 120 coins and 60 wood. The definition has the effect `"seat_of_government": true` and 8 storage slots for tools. Its footprint is 9 × 9.
- `start` refuses: land that is not resource land, land that a kingdom holds, a second outpost of the same kingdom on this land, a distance of more than 3,000 blocks to the parent, and a parent that cannot pay.
- The first outpost has no road near it. `PlacementValidator` accepts an outpost as the first building of an `OUTPOST` village without a road. Its entrance path is the start of its road network.
- `start` makes the village with 4 builders that leave the parent. `finish` writes `claimedLands`. If a different kingdom has the land already, the outpost is cancelled: full refund, the builders return, the blocks are salvaged.
- An outpost pays and gets money through its parent. It has no approval, no emigration and no growth by itself. Its citizens keep the approval of the parent.
- The bunkhouse has 8 beds and costs 40 coins and 30 wood. It can be built only at an outpost. A house cannot be built at an outpost by an order (Task 7 builds them).

- [ ] **Step 1: Write the failing tests:** `outpostClaimsTheLand`, one refusal test for each rule above, `slowerOutpostIsRefunded`, `outpostUsesTheTreasuryOfItsParent`, `outpostFollowsItsParent`, `outpostRoundTrips`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.** Write the two templates and run `./gradlew.bat bakeTemplates`.
- [ ] **Step 4: Write and run the game test** `outpostIsBuiltInAForest`: an order, then a complete outpost and a changed holder. Expected: PASS.
- [ ] **Step 5: Write `docs/adr/0042-an-outpost-is-a-village.md` and commit** `feat(kingdom): outposts claim resource land`.

### Task 3: Camps

**Files:**
- Create: `sim/economy/CampStep.java`, `citizen/goal/CampWorkGoal.java`, `src/main/templates/{lumber_camp,mining_camp}/level_1.txt`, `civ_building/{lumber_camp,mining_camp}.json`
- Modify: `sim/Job.java` (`CAMP_WORKER`), `Effects.java` and codecs, `JobAssigner.java`, `JobTargets.java`, `CitizenLooks.java`, `CitizenSchedule.java`
- Test: `CampStepTest`, `JobAssignerTest`, `OutpostGameTest`

**Interfaces:**
- Produces: `Effects.produces` (`String` good, or `null`) and `Effects.producesPerDay` (`long`); `static void CampStep.run(Village outpost, Resource resource)`, called from the daily step.

| Camp | Land | Good | Each day, full | Workers | Cost |
|---|---|---|---|---|---|
| Lumber | `WOOD` | Wood | 40 | 4 | 60 coins |
| Lumber | `RICH_WOOD` | Wood | 60 | 4 | 60 coins |
| Mining | `ORE` | Ore | 24 | 4 | 80 coins, 40 wood |

- The daily amount is in proportion to the workers, as for a field. The goods go into the stockpile of the outpost, which has a capacity of 256 plus storehouses.
- Workers come from the parent: idle adults, at most the free beds of the outpost. They move one time each day.
- Near a player, workers chop at a log pile or dig at a stone pile in the template (markers `work`). They do not change the world.

- [ ] **Step 1: Write the failing tests:** `fullCampMakesFortyWood`, `halfTheWorkersMakeHalf`, `jungleMakesMore`, `wrongLandIsRefused`, `fullStoreStopsProduction`, `idlePeopleOfTheParentMoveIn`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement, bake the templates, and run the build and** `civilizations-gametest:outpost*`. Expected: PASS.
- [ ] **Step 4: Commit** `feat(economy): lumber and mining camps`.

### Task 4: Links

**Files:**
- Create: `sim/economy/Link.java`, `sim/economy/LinkStep.java`, `world/RoadLinks.java`, `citizen/CartEntity.java`, `client/cart/CartRenderer.java`
- Modify: `CivWorldState.java`, `TrainDispatch.java` and `TrainCargo.java`, `StateCodecs.java`, `construction/WorldRoads.java`
- Test: `LinkStepTest`, `TrainCargoTest`, `src/gametest/java/.../world/RoadLinksGameTest.java`

**Interfaces:**
- Produces:
  - `final class Link`: `int fromVillageId`, `int toVillageId`, `LinkKind kind` (`ROAD`, `RAIL`), `LinkState state` (`WORKING`, `BROKEN`, `NO_ROUTE`), `int length`, `List<Pos> path`, `List<Shipment> shipments`. `record Shipment(String good, long amount, long arrivesAtTick)`.
  - `CivWorldState.links` (`List<Link>`).
  - `static void LinkStep.run(CivWorldState state, long fromTick, long toTick, KingdomSettings settings)`.
  - `RoadLinks.refresh(CivServer, Link)`: searches again from the outpost to the parent, on the planner pool.

Rules:

- Road: one load for each day, with at most `max(16, 128 - length / 20)` units. The time is `length / 0.1` ticks. The path is stored. A changed block on the path in a loaded chunk sets `BROKEN` and starts a new search. Unloaded chunks count as they were.
- The search uses path blocks, planned roads of plan 3 and bridge planks. It steps at most 1 block up or down. Its limit is 60,000 blocks.
- There is no automatic road. The player places path blocks, or uses the new order "Build road" for a link with `NO_ROUTE`. The order costs 1 coin for 2 blocks, uses `RoadPlanner` (plan 3; its signature is `RoadPlanner.plan(List<SettlementPlan>, WorldSampler)`, so this task must add a method for two points), and makes backlog items for the builders of the parent.
- Rail: a station at each end and a line between them. If a train runs, the link is `WORKING`. `TrainCargo.load` takes all goods of an `OUTPOST` without an order. Food goes the other way with the current reserve rule.
- If both links work, rail has priority. The road takes the rest.
- A shipment that finds a full stockpile waits at the parent and comes in later. A camp sends nothing while a shipment waits.
- Near a player, one donkey cart moves along the path for each road shipment. It has no effect on the numbers.

- [ ] **Step 1: Write the failing tests:** `roadMovesGoodsAfterTheTravelTime`, `longerRoadMovesLess`, `brokenRoadStopsTheLink`, `repairedRoadWorksAgain`, `fullStorehouseKeepsGoodsAtTheCamp`, `trainTakesCampGoodsWithoutAnOrder`, `railHasPriority`, `nothingIsLostInTenDays` (the sum of produced goods is equal to the stored plus the moving goods), `linkRoundTrips`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement the core, then the adapter and the cart.**
- [ ] **Step 4: Run** the build and the filter `civilizations-gametest:road_links*`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(economy): road and rail links for goods`.

### Task 5: Refinery and energy

**Files:**
- Create: `sim/economy/Energy.java`, `sim/economy/RefineryStep.java`, `economy/LavaInput.java`, `src/main/templates/refinery/level_1.txt` to `level_3.txt`, `civ_building/refinery.json`
- Modify: `Village.java` (`long energy`), `Effects.java` (`long refinesPerDay`), `DailyStep.java`, `StateCodecs.java`, `TreasurySection.java`
- Test: `RefineryStepTest`, `src/gametest/java/.../economy/RefineryGameTest.java`

**Interfaces:**
- Produces:
  - `enum Energy.Source { WOOD(1), LAVA_BUCKET(66) }` with `long units()`. One lava bucket is the same as 66 wood, from the burn times 20,000 and 300.
  - `static void RefineryStep.run(Village village, KingdomSettings settings)`.

Rules: 1 ore and 1 energy make 1 metal. Level 1, 2 and 3 refine 24, 60 and 140 ore each day, multiplied by `Staffing.ratio`. Staff: 2, 4, 6. Cost: 150 coins and 60 wood; 400 and 150; 900 and 400, plus 60 metal at level 3. The refinery uses stored energy first, then wood from the stockpile, but it keeps `woodReserve` (default 64). A player who uses a lava bucket on a furnace block of a refinery adds 66 energy and gets the empty bucket. The limit is 6,600 energy.

- [ ] **Step 1: Write the failing tests:** `oreAndWoodMakeMetal`, `lavaIsUsedBeforeWood`, `woodReserveStays`, `noEnergyStopsTheRefinery`, `halfStaffRefinesHalf`, `fullStockpileStopsTheRefinery`, and the game tests `lavaBucketAddsEnergy`, `foreignPlayerCannotAddLava`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement, bake, and run the build and** `civilizations-gametest:refinery*`. Expected: PASS.
- [ ] **Step 4: Commit** `feat(economy): refinery with wood and lava energy`.

### Task 6: Public services

**Files:**
- Create: `sim/PublicServices.java`
- Modify: `Approval.java`, `ApprovalBreakdown.java`, `SimConfig.java` (`ApprovalWeights` gets `services`), `GrowthNeeds.java`, `Kingdom.java` (`long crownedDay`), `ApprovalSection.java`, `Hints.java`
- Test: `PublicServicesTest`, `ApprovalTest`, `GrowthNeedsTest`

**Interfaces:**
- Produces: `static List<Service> PublicServices.expected(Village village, boolean playerRuled, long daysSinceCrown, KingdomSettings settings)`, `static List<Service> PublicServices.missing(...)` with the same parameters plus `RailNetwork`, and `enum Service { FOOD_FIELDS, STOREHOUSE, TOWN_HALL_2, WAREHOUSE, TRAIN_STATION, TOWN_HALL_3, RAIL_LINE }`.

| Citizens | Expected |
|---|---|
| Any | `FOOD_FIELDS`: the food production is equal to the consumption or more |
| 20 | `STOREHOUSE` |
| 40 | `TOWN_HALL_2` |
| 70 | `WAREHOUSE`, `TRAIN_STATION` |
| 100 | `TOWN_HALL_3`, `RAIL_LINE` to another settlement |

- The approval score is `1 - missing / expected`. The new weights are food 20, beds 15, employment 15, tax 20, services 20, events 10.
- With one or more missing, `GrowthNeeds` gives `BEDS` no more. Food and storage growth continue, so the settlement cannot get stuck.
- Outposts and hamlets expect nothing. An NPC kingdom does not expect `RAIL_LINE`. After a crowning, `RAIL_LINE` starts after 20 days.
- The king of an NPC kingdom orders missing buildings in plan 7.

- [ ] **Step 1: Write the failing tests:** `eachLimitIsExact` (19, 20, 39, 40, 69, 70, 99, 100), `housesDoNotCount`, `missingServiceStopsNewHouses`, `missingServiceAllowsNewFields`, `railLineHasTwentyDays`, `npcKingdomExpectsNoRail`, `generatedSettlementsMissNothing` (each founded village and capital of 20 seeds).
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.** The Approval section lists each missing service in words.
- [ ] **Step 4: Run** `./gradlew.bat build`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(sim): people expect public services`.

### Task 7: Station towns

**Files:**
- Create: `sim/kingdom/StationTowns.java`, `sim/kingdom/TownNames.java`
- Modify: `Village.java` (`int goodsMovedThisWeek`, `int idleDays`), `growth/GrowthService.java`, `Simulation.java`, `Claims.java`, `Territory.java`
- Test: `StationTownsTest`, `src/gametest/java/.../growth/StationTownGameTest.java`

**Interfaces:**
- Produces: `enum Stage { OUTPOST, HAMLET, TOWN }`, `static Stage StationTowns.stage(CivWorldState state, Village outpost)`, `static void StationTowns.daily(CivWorldState state, Village outpost, KingdomSettings settings, NameGenerator names)`.

Rules for each day:

- `HAMLET` needs a station with a train line, goods moved in the last 7 days, and a free job. It must be 400 blocks or more from each settlement. Nearer, the outpost stays at stage 1, and its workers live in the near settlement.
- Growth points: `1 + freeJobs / 4 + goodsMoved / 200`, at most 4 each day. At 8 points, the hamlet orders one house. The parent pays it. Idle citizens of the same kingdom move in, at most 2 each day, and only to free beds.
- At 15 citizens the hamlet changes to a settlement: `kind = SETTLEMENT`, `parentId = null`, a name for the resource type from `TownNames` (for example "Oakford" for wood, "Ironridge" for ore), 100 coins from the parent, a bell at the station, and an order for a town hall. The district key stays, so the town keeps the land. The bell stands at the station until the town hall has one.
- `Claims.payer` then gives the town itself. Old links go from the town to the old parent.
- With no goods and no free job for 14 days, growth stops. Then one citizen each 2 days moves to the parent. A town never falls below 1 citizen.

- [ ] **Step 1: Write the failing tests:** `roadOnlyStaysAnOutpost`, `stationWithGoodsStartsAHamlet`, `busyStationGrowsFaster`, `nearStationStartsNoTown` (399 and 400 blocks), `fifteenCitizensMakeATown`, `townOrdersItsTownHall`, `townKeepsTheLand`, `noJobsMakePeopleLeave`, `brokenLineMakesATownHungry`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Write and run the game test** `hamletHouseIsBuiltAtTheStation`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(kingdom): stations at resources become towns`.

### Task 8: Screens and play test

**Files:**
- Create: `client/screen/section/ResourcesSection.java`
- Modify: `ViewPart.java`, `RealmPartCodec.java`, `RealmViews.java`, `MapComponent.java`, `TreasurySection.java`, `RealmSection.java`, `en_us.json`, `docs/to-be-tested.md`
- Test: `RealmPayloadsTest`, `RealmViewsTest`

**Interfaces:**
- Produces: `ViewPart.ResourcesPart(Map<String, Long> goods, long energy, List<OutpostRow> outposts, List<LinkRow> links)`, `OutpostRow(int villageId, String name, Resource resource, Stage stage, int workers, int workerSlots, long stored, long capacity)`, `LinkRow(int from, int to, LinkKind kind, LinkState state, int length)`.

- [ ] **Step 1: Write the failing round-trip and view tests** for the three records, and `brokenLinkSaysWhy`.
- [ ] **Step 2: Implement.** The map shows links as lines: green for working, red for broken. The Treasury section shows wood, ore, metal and energy. The orders "Claim", "Build road" and "Add camp" are in the new section.
- [ ] **Step 3: Run** `./gradlew.bat build` and the full `runGameTest`. Expected: PASS.
- [ ] **Step 4: Play success criterion 6 of the spec** in a new world, from the claim to the first metal. Write the time and the problems in `docs/to-be-tested.md`.
- [ ] **Step 5: Update the progress file and commit** `feat(ui): resources, links and outposts`.
