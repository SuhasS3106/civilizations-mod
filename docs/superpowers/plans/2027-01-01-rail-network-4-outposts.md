# Rail network, step 4: outpost stations, sidings and station towns

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. The author wants native work: no agents. Do not stop between tasks.

**Goal:** A mine gets a station, sends its goods by train, and grows into a town.

**Architecture:** `Stations` is the owner of the question "what stops here?". A siding is a usual `RailEdge` of the kind `MAIN` that ends at a loading platform and not at a gate. A small record `Siding` in `RailNetwork` says which camp it serves. The planner, the price, the construction, the sections and the renderer of a line do all the work. A train keeps its station track while it is on a siding, so the traffic rules do not change.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-31-rail-network-design.md`, sections 8.1 and 9.

## Global Constraints

- `sim` imports no Minecraft class. No comments in code. Documents are in Simplified Technical English.
- Before each new helper: look in `docs/owners.md`, then search the code for the calls that the helper makes. Never add a line to a list in `config/architecture/`.
- An old save must load. A missing list of sidings is empty.
- The result near a player and far from a player is equal. If a place must be read from the world, the server loads the land of the town, and the same code runs.
- Values with [Call] are settings: building radius of an outpost with a station 96, longest siding 200.
- Step 5 owns the rail depot, war damage, troop trains, and news and water over rail. This step does not change them.
- ADR numbers 0128 and 0129.

## Review Focus

- A train is on a siding, and a different train wants its station track: the track stays held.
- The player cancels a siding, or demolishes the camp or the platform, while a train is on the siding.
- A train with the stops outpost A, outpost B and town: the coal of A does not stay in B.
- A train is sold: the road starts again on the same day.
- The parent town cannot pay for a house: the house stays due, and no points are lost.
- A save in the middle of a trip to a siding.

## Facts about the present code

- `Simulation.refreshRadius` sets the radius of each village each day and after each job. Thus the 96 blocks must come from there.
- `PlacementService.evaluate` gives the nearest village of the kingdom. `Claims.payer` gives the parent for an outpost.
- `RailClosedCells` closes the chunk of each building and the chunks around it. Nothing is open in an outpost of 96 blocks.
- `RailTraffic.track` gives `route.getLast()` if the last part is not a throat. For a siding with `fromNode` at the station, `Timetable` then counts the train at its station.
- `TrainSections.release` gives a section free when the last car left it, but not the last edge of the route.
- `TrainCargo.unload` puts all goods into each stop.
- `RailNode.NO_STATION` keeps a node out of `RailOrders.stationNodes`, `RailPaths` exits and `StationRail`.
- `DailyStep` deletes the need of an outpost each day.
- `DockPaths.loadTheTown` loads the land of a town with a ticket.
- `Village.landKey` gives a planted seat to each settlement without a site. Thus a new town holds land with no more code.

---

### Task 1: What stops at a station

**Files:** new `sim/rail/Stations`, `sim/rail/Stop`, `sim/construction/Effects`, `persist/DefinitionCodecs`, `train_station.json`, `rail_depot.json`, and each caller of the old checks. Tests: `StationsTest`.

- [x] Test: a train station gives passengers, goods and army. A rail depot gives goods and army. A damaged station stays a station.
- [x] Commit: `feat(rail): one owner says what stops at a station`

**Decisions:** `stops` is data in the effects of a building. The definitions are the source, and a save does not decide.

### Task 2: An outpost orders a station

**Files:** `sim/placement/PlacementValidator`, `sim/construction/BuildingDefinition`, `sim/Simulation`, `sim/SimConfig`, `config/CivConfigModel`, `config/ConfigMapping`, `construction/PlacementService`, `ui/view/RealmViews`. Tests: `OutpostStationTest`, `PlacementGameTest`.

**Interfaces:**
- `PlacementValidator.requirementsMet(Village village, Village funds, LevelDefinition level)`: for a station, `funds` must meet the requirements. For each other building, `village` must meet them.
- `SimConfig.outpostStationRadius()` = 96.
- `Simulation.refreshRadius`: an outpost with a station, or with a station in its queue, has this radius.

- [x] Test: an outpost without a town hall can order a station at 90 blocks from its centre, and the parent pays.
- [x] Test: the same outpost cannot order a different building that needs a town hall, or a house at 90 blocks.
- [x] Test: the radius is 96 each day after the station is built, also when the outpost becomes a town. No test covers a save and a load.
- [x] Commit: `feat(rail): an outpost can order a train station`

### Task 3: Trains fill themselves

**Files:** `sim/rail/train/TrainCargo`, `sim/rail/train/Trains`. Tests: `TrainCargoTest`, `TrainsTest`.

**Interfaces:**
- `TrainCargo.load(CivWorldState, Village origin, TrainState, SimConfig, RailSettings)`
- `TrainCargo.unload(CivWorldState, Village stop, TrainState, SimConfig)`
- `TrainCargo.hasGoodsToLoad(...)`: with the same arguments as `load`.

**Decisions:**
- Only an outpost gives automatic goods, because the road takes goods only from an outpost. `KingSupply.wantsFromACamp` gives no limit for a town of a player. Without this rule, a train would carry the goods of a town to the next town and back.
- A stop gets the goods that it needs. Goods that only a later stop needs stay on the train. Goods that the player ordered go to the next stop, as before.
- If no later stop needs a good, the train unloads it. Else it would stay on the train for ever after a change of the stops.
- Water is not an automatic good, as on the road.
- Automatic goods count as goods that moved (`goodsMovedThisWeek`). Without this, a camp with a train could not grow.

- [x] Test: orders come first, and automatic goods use only the remaining space.
- [x] Test: with the stops A, B and town, coal of A goes to the town, and food of the town goes to A and B.
- [x] Test: a full town gets no more goods than it has room for.
- [x] Commit: `feat(rail): trains take what a later stop needs`

### Task 4: Rail links

**Files:** `sim/economy/OutpostLinks`, `sim/economy/LinkStep`. Tests: `OutpostLinksTest`, `LinkStepTest`.

**Interfaces:**
- `OutpostLinks.refresh` also keeps the links of the kind `RAIL`: one for each pair of places with an open line between their stations.
- `OutpostLinks.trainsCarry(CivWorldState, int outpostId, int parentId)`: a train has both places in its stops and can go from one to the other.

- [x] Test: a line opens, and a link comes. The line closes, and the link goes.
- [x] Test: a train with both stops stops the road. The sale of the train and the end of the way start it again.
- [x] Test: `LinkStep` sends nothing on a rail link.
- [x] Commit: `feat(rail): rail links, and the road stops when a train carries the goods`

### Task 5: The loading platform and the rails of the lumber camp

**Files:** `src/main/templates/loading_platform/level_1.txt`, `src/main/templates/lumber_camp/level_1.txt`, `civ_building/loading_platform.json`, `docs/template-dimensions.md`, language file. Tests: the template tests.

**Decisions:** The model has no track in it. It stands beside the track of the siding, and the siding lays its own track. Thus the platform has no gate, and it can never be a station by mistake.

- [x] Render both models with headless Blender, two perspective views, no top view. Add them to `docs/to-be-tested.md` for the approval of the author.
- [x] Commit: `feat(rail): a loading platform, and rails at the lumber camp`

### Task 6: Order a siding

**Files:** new `sim/rail/Siding`, `sim/rail/plan/SidingSurvey`, `rail/SidingOffers`; `sim/rail/RailNetwork`, `persist/RailCodecs`, `sim/rail/RailOrders`, `sim/rail/RailSettings`, `rail/RailRoutePlanner`, `ui/view/RailLines`, the rail screen. Tests: `SidingSurveyTest`, `SidingOrdersTest`, `RailCodecsTest`, `SidingGameTest`.

**Interfaces:**
- `Siding(int edgeId, int campId, Pos platform, int rotation)`, `RailNetwork.siding(int edgeId)`, `RailNetwork.sidings`.
- `SidingSurvey.of(...)`: the cheapest way from a free place at the gate to a platform beside the camp. It calls `LineSurvey` for the way.
- `RailOrders.offerSiding(...)`, and `RailOrders.confirm` also orders the platform.

**Decisions:**
- The game searches for the place of the platform: four sides of the camp, two directions each. The player does not place it.
- Only the exact blocks of buildings close the way, not their chunks. If the way goes through a building, the survey closes that cell and searches again.
- An offer of a siding has no end date. It stays in the rail section until the player accepts it. Thus the game does not repeat the message each day.
- A camp for which the ground permits no siding keeps a failed entry. To cancel that entry starts a new search.
- The price of the platform is a part of the quote, in crowns. The platform is ordered when the track is open.
- The way is a set of exact arcs (`TrackArcs`) and not a search on the grid. The grid is too coarse between the buildings of a camp.
- A siding is a dead end: no train can be bought on it, and no line can start at it.

- [x] Test: on flat land each camp of a usual outpost gets a siding of 200 blocks or less, and the way goes through no building.
- [x] Test: no way: the entry is failed, and the station still works.
- [x] Test: a save and a load keep the siding. An old save has none.
- [x] Test: to cancel, to demolish the camp and to demolish the platform close the siding.
- [x] Commit: `feat(rail): the game offers a siding to each camp`

### Task 7: Trains on a siding

**Files:** new `sim/rail/train/SidingTrips`; `sim/rail/train/Trains`, `TrainState`, `TrainSections`, `persist/RailCodecs`. Tests: `SidingTripsTest`, `TrafficStormTest`.

**Interfaces:** `TrainState.siding`: the siding of the present stop, or `NONE`. `SidingTrips.tryEnter`, `SidingTrips.turnBack`.

**Decisions:**
- A train goes to a siding if it has no coach, if it is not longer than the siding, if no player drives it, and if there are goods to load. Else it loads at the station.
- The train keeps its station track for the full trip. It thus cannot be locked out, and `Timetable` does not change.
- The train goes to one siding at each stop. All camps of an outpost use one store.
- If the siding or its gate is not free, the train loads at the station and continues. It does not wait.
- The storm test found two old faults at flat crossings, which also occur without sidings. Both are corrected in `TrainSections` (ADR 0128).

- [x] Test: a goods train loads on the siding and then goes to the town. A train with a coach loads at the station.
- [x] Test: two trains at a station with one siding: each train arrives again and again.
- [x] Test: the storm has sidings.
- [x] Commit: `feat(rail): goods trains load on a siding`

### Task 8: Station towns build houses

**Files:** `sim/growth/OutpostNeeds`, `sim/kingdom/StationTowns`, `growth/OutpostService`, `growth/FlagTownService`, `construction/WorldRoads` (`loadScanArea`, from `DockPaths`). Tests: `StationTownsTest`, `OutpostNeedsTest`, `OutpostGrowthGameTest`, `FlagTownGameTest`.

**Decisions:**
- The points of a house go away when the house is ordered, and not when it is due. Points do not go over the price of one house.
- The house is the building that `GrowthNeeds.definitionFor` gives for `BEDS`, as in a town.
- Far from a player, the server loads the land of the place and runs the same search. It does this only if a house or a town hall is due and the payer can pay.
- `FlagTownService` keeps its name, because the specification uses it. It now works for each settlement with automatic growth and no town hall.

- [x] Test: a house is due, the parent pays, and the house is ordered. With no player near, the land is loaded.
- [x] Test: at 15 citizens, the place has a name, is a seat, and gets a town hall near a player. Far from a player, the game test shows only that a due house loads the land. After that, the same code runs.
- [x] Commit: `feat(rail): station towns build houses and a town hall`

### Task 9: Documents and the full run

- [x] ADR 0128 (a siding is a line, and the train keeps its station track) and ADR 0129 (automatic goods, and when the road stops).
- [x] `docs/owners.md`, `docs/to-be-tested.md`, `docs/issues.md`.
- [x] `./gradlew check`, and all game tests, on `a77d9567`. Result: 1 of 3,304 unit tests failed (`ArenaTest`, a speed test that passes alone). 4 game tests failed. All four are old failures, and `docs/issues.md` lists them.
- [x] Commit: `docs(rail): decision records, owners and the test list of step 4`
