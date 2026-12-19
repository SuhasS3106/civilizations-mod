# Factions 2: World Plan and Settlement Layout Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The simulation core can calculate, from a seed only, where capitals and villages are, and the full layout of each one: streets, plots, wall and trees.

**Architecture:** Everything is in `sim/world` as pure functions with no Minecraft types. `WorldSampler` supplies biomes and heights. `SettlementSites` selects sites for one kingdom cell. `SettlementPlanner` makes one `SettlementPlan`. Plan 3 places the blocks, and plan 4 makes the citizens from the same plan.

**Tech Stack:** Java 25, JUnit 6.

**Spec:** `docs/superpowers/specs/2026-12-19-factions-territory-design.md`, sections 4.1, 5.1 and 5.2.

## Global Constraints

- All shared rules in `2026-12-19-factions-00-progress.md` apply.
- Kingdom cell: 1,536 × 1,536 blocks. At most one capital and 4 to 5 villages in each cell.
- Distance between settlement centres: 400 blocks or more, also across cell borders.
- Village: 10 to 15 houses and 2 to 3 large fields. Capital: 30 to 40 houses and 5 to 6 large fields. A house has 3 beds.
- Main streets are 5 blocks wide. Side streets are 3 blocks wide.
- All parts of a settlement are within 112 blocks of its centre on each axis.
- The same seed gives the same plan in all query orders. Use `SplittableRandom` with a seed mixed from the world seed and the cell. Do not use a shared random object.

## Review Focus

1. **The cells are asked in a different order, or from two threads.** Expected: equal plans. Test: `planDoesNotDependOnOrder` (Task 1).
2. **A cell is mostly ocean.** Expected: fewer villages or no kingdom, and no settlement in water. Test: `oceanCellHasNoSettlement` (Task 1).
3. **The author replaces a house model with a larger one.** Expected: the layout uses the new size and nothing overlaps. Test: `largerTemplatesStillFit` (Task 3).
4. **A template does not fit at all.** Expected: a clear error with the template name, not an endless loop. Test: `oversizedTemplateIsReported` (Task 3).
5. **A station and its tracks in a capital.** Expected: no building in the reserved track area. Test: `stationThroatIsFree` (Task 3).

---

### Task 1: Settlement sites

**Files:**
- Create in `src/main/java/io/github/suhass3106/civilizations/sim/world/`: `WorldSampler.java`, `Land.java`, `SiteKey.java`, `SettlementSite.java`, `SettlementSites.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/world/SettlementSitesTest.java`, `FakeSampler.java`

**Interfaces:**
- Produces:
  - `enum Land { FARMLAND, FOREST, JUNGLE, ROCKY, RIVER, OCEAN, OTHER }`
  - `interface WorldSampler { Land land(int x, int z); String biome(int x, int z); int naturalY(int x, int z); int seaLevel(); }`
  - `record SiteKey(int cellX, int cellZ, int index)`. Index 0 is the capital. `String text()` gives `"s:<cellX>:<cellZ>:<index>"`, and `static SiteKey parse(String)` reads it.
  - `record SettlementSite(SiteKey key, boolean capital, int x, int z, int surfaceY, String biome, long seed)`
  - `final class SettlementSites` with constructor `(long worldSeed, WorldSampler sampler)`, `List<SettlementSite> inCell(int cellX, int cellZ)` (cached, safe for threads), `List<SettlementSite> near(int x, int z, int radius)`, and `CELL = 1536`.

Algorithm for one cell:

1. The cell has nine slots. Their centres are at 256, 768 and 1,280 blocks on each axis. The jitter is at most 56 blocks. Thus, centres are always 400 blocks or more apart, also across cells.
2. Each slot tests four jittered positions. A position is possible if its `Land` is `FARMLAND` and at most 25 percent of a 9 × 9 sample grid over ±112 blocks is `OCEAN`. The best position has the lowest sum of `|naturalY - median|` over the grid.
3. `surfaceY` is the median of the grid, but at least `seaLevel + 2`.
4. The capital is the possible slot with the lowest distance to the cell centre. The number of villages is 4 or 5, from the cell random. Villages are the other possible slots in random order. If the cell has fewer than two possible slots, it has no kingdom.

- [ ] **Step 1: Write the failing tests.** `FakeSampler` has settable functions for land and height.
  - `planDoesNotDependOnOrder`: cells `(0,0)`, `(1,0)`, `(0,1)` asked in two orders, by two `SettlementSites` objects, give equal lists.
  - `sitesAreFarApart`: for cells -3 to 3 on all-farmland, each pair of sites has a distance of 400 or more.
  - `cellHasOneCapitalAndFourOrFiveVillages`, on all-farmland for 49 cells.
  - `oceanCellHasNoSettlement`: land is `OCEAN` for `x < 1536`. Cell `(0,0)` is empty.
  - `flatterPositionIsPreferred`: height is `x % 97` in one half of a slot and 70 in the other half. The site is in the flat half when a candidate is there.
  - `surfaceIsAboveTheSea`: natural height 50, sea level 63. `surfaceY` is 65.
- [ ] **Step 2: Run** `./gradlew.bat test --tests '*SettlementSitesTest'`. Expected: compile failure.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run again.** Expected: PASS.
- [ ] **Step 5: Commit** `feat(world): settlement sites from the seed`.

### Task 2: New templates

**Files:**
- Create in `src/main/templates/`: `large_field/level_1.txt` (17 × 2 × 17, one entrance, farmland and wheat with two water rows), `wall/level_1.txt` (8 × 6 × 3), `wall_corner/level_1.txt` (5 × 7 × 5), `gate/level_1.txt` (9 × 8 × 3, with a free passage 5 wide and 5 high)
- Create: `src/main/resources/data/civilizations/civ_building/large_field.json`
- Modify: `LevelDefinition.java` and `DefinitionCodecs.java` (variants), the baked `.nbt` files
- Test: `DefinitionCodecsTest`, `TemplateBakerTest`, `BuildingDefinitionsGameTest`

**Interfaces:**
- Produces:
  - `List<String> LevelDefinition.templates()`: the `template` value, followed by the optional JSON list `variants`. `template()` stays the first one.
  - `civilizations:large_field`: cost 60 coins, `"effects": { "job_slots": 4, "food_per_day": 40 }`, `buffer` 2. At 2 food for each citizen, it feeds 20 citizens.
  - Wall, wall corner and gate are templates only. They have no building definition. They still have one `entrance` marker, because `TemplateLoader` needs it.

Growth always takes the cheapest building that gives food. So it continues to select the small `wheat_field`, and the player can order the large one.

- [ ] **Step 1: Write the failing tests:** a definition with `"variants": ["civilizations:house/level_1_b"]` gives two templates in that order; one with no `variants` gives one; `large_field` feeds 20 citizens (`food_per_day / SimConfig.defaults().foodPerCitizen() == 20`).
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement, write the template sources, and run** `./gradlew.bat bakeTemplates`.
- [ ] **Step 4: Run** `./gradlew.bat build` and the game tests `civilizations-gametest:building_definitions*` and `civilizations-gametest:template*`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(templates): large field, wall and gate, and template variants`.

### Task 3: Settlement layout

**Files:**
- Create in `sim/world/`: `TemplateShapes.java`, `SettlementPlan.java`, `SettlementPlanner.java`, `StreetGrid.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/world/SettlementPlannerTest.java`, `PlanPrinter.java`

**Interfaces:**
- Consumes: `SettlementSite` (Task 1), `sim.construction.Template`, `sim.rail.JunctionSpec` and `StationGeometry` for the reserved station area.
- Produces:
  - `interface TemplateShapes { Template get(String templateId, int rotation); List<String> templates(String definitionId, int level); }`
  - `record Plot(String definitionId, int level, String templateId, Pos origin, int rotation)`
  - `record Street(int minX, int minZ, int maxX, int maxZ, boolean main)`
  - `record WallPart(String templateId, Pos origin, int rotation)`
  - `record Plant(Pos pos, PlantKind kind)` and `enum PlantKind { TREE, FLOWER, BUSH }`
  - `record SettlementPlan(SettlementSite site, Pos bell, List<Street> streets, List<Plot> plots, List<WallPart> wall, List<Plant> plants, List<Exit> exits)` and `record Exit(int x, int z, int dx, int dz)`: the outer ends of the four main streets.
  - `static SettlementPlan SettlementPlanner.plan(SettlementSite site, TemplateShapes shapes)`; `HALF_VILLAGE = 80`, `HALF_CAPITAL = 112`.

Layout rules:

1. The central square is 25 × 25. The bell is at its centre, one block above `surfaceY`. The town hall has its entrance on the square. The square is path blocks, with plants at its edge.
2. Two main streets cross at the square and go to the four edges. Side streets leave a main street each 22 to 34 blocks (random), and have a random length of 24 blocks to the full inner width.
3. Put plots along both sides of each street, from the square to the outside. A plot needs its footprint and its `buffer` free. The entrance is on the street, as `RoadNetwork.touches` needs.
4. Order: town hall, storehouse, warehouse (capital), station (capital), houses, large fields. Fields go in the outer ring. In a capital, the ring is outside the wall.
5. The number of fields is `ceil(houses * 3 * 2 / 40.0)`.
6. Start levels. Village: town hall 1 (2 if the beds are 40 or more), storehouse 1. Capital: town hall 3, storehouse 1, warehouse 1, station 1.
7. The station is in the outer ring of a capital. Its tracks point away from the centre. The area of its throat tracks must be free of plots, streets, wall and plants.
8. A capital wall is a square with half side 76. It has a gate at each main street and a corner part at each corner. Change the length of the last wall part at each side by overlap, not by a gap.
9. Plants: a tree each 7 blocks on both sides of the main streets, two blocks from the street, but not within 3 blocks of an entrance, a street crossing or a footprint. One or two parks of 16 × 16 in a capital, with a path, trees and flowers. One garden plant in the free ground beside about half of the houses.

If a plot does not fit, try the next position. If houses do not fit in the area, use a smaller number, but never fewer than the minimum. If the minimum does not fit, throw `IllegalStateException` with the template id and its size.

- [ ] **Step 1: Write the failing tests.** Use the real baked templates through a test loader for `.txt` sources. `PlanPrinter` prints a plan as text, to look at failures. Run each test for 50 seeds, for a village and for a capital.
  - `everythingIsInsideTheArea`, `nothingOverlaps` (footprints with buffer, streets, wall), `everyEntranceTouchesAStreet` (through `RoadNetwork.touches` with the street columns), `streetsAreConnectedToTheSquare`
  - `houseAndFieldCountsAreInRange`, `foodIsEnough` (field production is equal to or more than 2 food for each bed)
  - `wallIsClosedExceptAtGates`: a flood fill from the square over non-wall columns gets outside only through gate passages
  - `stationThroatIsFree`, `noPlantBlocksADoorOrStreet`
  - `largerTemplatesStillFit`: houses with a footprint of 11 × 11
  - `oversizedTemplateIsReported`: a house of 120 × 120 throws, and the text contains its id
  - `planIsDeterministic`
- [ ] **Step 2: Run** `./gradlew.bat test --tests '*SettlementPlannerTest'`. Expected: compile failure.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run again.** Expected: PASS, in less than 10 seconds.
- [ ] **Step 5: Put one printed village and one printed capital in `docs/design/settlement-layouts.md`.** Ask the author to look at them.
- [ ] **Step 6: Update the progress file and commit** `feat(world): settlement layout with streets, wall and plants`.
