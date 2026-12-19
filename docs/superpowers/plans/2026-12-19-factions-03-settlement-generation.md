# Factions 3: Settlement Generation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A new overworld contains the planned capitals and villages on flat ground, with connected roads between them, and no vanilla villages. The player starts near a village.

**Architecture:** `WorldPlan` connects plans 1 and 2. `SettlementDecorator` writes the blocks of each chunk from the plan in the decoration step. It does not use the structure system of Minecraft. Each chunk writes only its own columns, so there is no limit of 8 chunks and no structure data to save.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, Mixin, JUnit 6.

**Spec:** `docs/superpowers/specs/2026-12-19-factions-territory-design.md`, sections 4.1, 4.5 and 5.1 to 5.4.

## Global Constraints

- All shared rules in `2026-12-19-factions-00-progress.md` apply.
- Plans 1 and 2 are merged, and the author approved the look of the slopes.
- The generated blocks are equal to the blocks of the baked templates. The generator and the simulation read the same `SettlementPlan`.
- Generation code runs on worker threads. It must not read `CivServer` or `CivWorldState`.
- Plant types come from the biome. Planned trees are small.

## Review Focus

1. **A building crosses a chunk border, and the chunks generate at different times.** Expected: a complete building. Check: `settlementMatchesItsPlan` (Task 2) generates the chunks in random order.
2. **A door, a bed or a stair at a rotated plot.** Expected: correct halves and directions. Check: `settlementMatchesItsPlan` compares full block states.
3. **A natural tree grows beside a house, and its leaves go into the house.** Expected: no logs or leaves in a plot. Check: `noNaturalTreeInAPlot` (Task 2).
4. **A road between two villages meets a river, a hill or an ocean.** Expected: a bridge over a river, stairs-free slopes on a hill, and no road over an ocean. Tests in Task 3.
5. **The player's world spawn would be in an ocean far from a kingdom.** Expected: the spawn moves to the nearest village within 6 cells; otherwise it does not change. Check: `spawnIsNearAVillage` (Task 4).

---

### Task 1: World plan in the generator

**Files:**
- Create in `worldgen/`: `WorldPlan.java`, `GeneratorSampler.java`, `GeneratorTemplates.java`, `LandTags.java`
- Create: biome tags `src/main/resources/data/civilizations/tags/worldgen/biome/{farmland,forest,jungle,rocky}.json`
- Create: `src/main/resources/data/minecraft/tags/worldgen/biome/has_structure/village_{plains,desert,savanna,snowy,taiga}.json`, each with `{"replace": true, "values": []}`. This removes vanilla villages.
- Modify: `PlannedLevel.java` (uses `WorldPlan` in place of the test property), `rail/NoiseTerrainProbe.java`
- Test: `src/gametest/java/.../worldgen/LandTagsGameTest.java`

**Interfaces:**
- Consumes: `SettlementSites`, `SettlementPlanner`, `GroundPad`, `PlannedLevel`.
- Produces:
  - `final class WorldPlan implements GroundPlan`: `List<GroundPad> padsNear(ChunkPos chunk, int reach)` (cached, because it runs for each feature), `SettlementSites sites()`, `SettlementPlan settlement(SiteKey key)` (cached), `List<SettlementPlan> touching(ChunkPos chunk)`, `WorldSampler sampler()`.
  - `static Optional<WorldPlan> WorldPlan.of(ServerLevel level)`.

Details:

- `GeneratorSampler.land` reads `biomeSource.getNoiseBiome` at the natural surface. Order: ocean tag, river tag, then the four new tags, then `OTHER`.
- Farmland: plains, sunflower plains, meadow, savanna, savanna plateau, desert, snowy plains, taiga, snowy taiga. Forest: forest, flower forest, birch forest, old growth birch forest, dark forest, pale garden, old growth pine taiga, old growth spruce taiga. Jungle: jungle, sparse jungle, bamboo jungle. Rocky: the three badlands, windswept hills, windswept gravelly hills, stony shore, jagged peaks, frozen peaks, stony peaks.
- `GeneratorTemplates implements TemplateShapes`. It loads templates with the `StructureTemplateManager` of the server, through `TemplateLoader`. `templates(definitionId, level)` gives `LevelDefinition.templates()`, and `buffer(definitionId)` gives the buffer of the definition. `get` throws an error with the template id when a file is missing. The author supplies the files in `docs/template-dimensions.md`. Without the large field, no settlement can generate. Without the wall, corner and gate, no capital can generate.
- `SettlementPlan.square()` is the central square. It is not in `streets()`. `Street`, `Plot`, `WallPart`, `Plant` and `Exit` are nested in `SettlementPlan`.
- The pad of a settlement is its square with half side `HALF_VILLAGE` or `HALF_CAPITAL`.
- `NoiseTerrainProbe` gets its ground height from the vanilla noise. In an area with a shape, it must return the shaped height. If it does not, a rail line goes into a buried or floating position at a settlement.

- [ ] **Step 1: Write the failing game test** `everyOverworldBiomeHasALand`: each biome of the vanilla overworld that is not underground gives a `Land`, and the lists above are exact.
- [ ] **Step 2: Run** the filter `civilizations-gametest:land_tags*`. Expected: FAIL.
- [ ] **Step 3: Implement, and add the check** `noVanillaVillage` to `WorldgenCheck`: `findNearestMapStructure` for the tag `minecraft:village` within 100 chunks finds nothing.
- [ ] **Step 4: Run the game test and** `./gradlew.bat runWorldgenCheck -Pseed=1`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(worldgen): settlement sites in the generator, no vanilla villages`.

### Task 2: Place the blocks

**Files:**
- Create in `worldgen/`: `SettlementDecorator.java`, `PlanBlocks.java`, `PlantPalette.java`
- Modify: `ChunkGeneratorMixin.java` (call at the start of `applyBiomeDecoration`), `PlannedLevel.keepsFree`
- Test: `src/gametest/java/.../worldgen/SettlementChecks.java`, `src/test/java/.../worldgen/PlantPaletteTest.java`

**Interfaces:**
- Produces:
  - `static void SettlementDecorator.decorate(WorldGenLevel level, ChunkAccess chunk, WorldPlan plan)`
  - `static Map<Pos, String> PlanBlocks.blocks(SettlementPlan plan, TemplateShapes shapes, ChunkPos chunk)`: the wanted blocks of one chunk. Streets and the square are `minecraft:dirt_path` at `surfaceY`. In a desert biome they are `minecraft:smooth_sandstone`. Add that block to the default `pathBlocks` of the configuration.
  - `record PlantPalette(String log, String leaves, List<String> flowers, String bush)` and `static PlantPalette PlantPalette.of(String biome)`: oak as the default, acacia for savanna, spruce for taiga and snowy plains. For desert: cactus for a tree, dead bush for a bush and a flower.

A planned tree is a trunk of 4 logs with 2 layers of leaves, radius 1 (one for each column, with no dependency on a vanilla feature). Trees of neighbour chunks write only their own columns, as all other blocks do.

Use `setBlock` with flag 2 and without neighbour updates, so that beds and doors stay complete. Clear the blocks from `surfaceY + 1` to the top of the template or 6 blocks, whichever is higher, in each plot column before you place the template.

`keepsFree` is now true for plots with their buffer, streets with 3 blocks, the square, the wall and the planned plants. Other ground keeps its natural trees.

- [ ] **Step 1: Write the checks:** `settlementMatchesItsPlan` (all chunks of one village and one capital, in a random order; each block of `PlanBlocks` is in the world with its full state), `noNaturalTreeInAPlot`, `streetsFormOneNetwork` (`WorldRoads` network from the bell contains all entrances), `noFluidOnStreets`.
- [ ] **Step 2: Write `PlantPaletteTest`** for plains, savanna, taiga, desert and an unknown biome.
- [ ] **Step 3: Run them.** Expected: FAIL.
- [ ] **Step 4: Implement.** Run the checks for seeds 1 to 3. Expected: PASS, and `generationTime` stays within the limit of plan 1.
- [ ] **Step 5: Commit** `feat(worldgen): place settlements from the plan`.

### Task 3: Roads between settlements

**Files:**
- Create in `sim/world/`: `RoadPlan.java`, `RoadPlanner.java`
- Create: `worldgen/RoadDecorator.java`
- Modify: `WorldPlan.java` (`List<RoadPlan> roads(int cellX, int cellZ)`), `GroundShape.java`
- Test: `src/test/java/.../sim/world/RoadPlannerTest.java`, check `roadIsWalkable`

**Interfaces:**
- Produces:
  - `record RoadPlan(SiteKey from, SiteKey to, List<RoadColumn> columns)` and `record RoadColumn(int x, int z, int y, boolean bridge)`
  - `static List<RoadPlan> RoadPlanner.plan(List<SettlementPlan> settlements, WorldSampler sampler)` for one cell.

Rules:

- Connect the settlements of one kingdom with a minimum spanning tree by distance. Each road goes from the nearest `Exit` of one to the nearest `Exit` of the other.
- Use A* on an 8-block grid. Cost: distance, plus 4 for each block of height difference, plus 6 in a river cell. Ocean cells and pads of other settlements are closed. No route gives no road, and that is a correct result.
- Make the line smooth, 3 blocks wide. The height changes by at most 1 block for each 2 blocks of length. A column is a bridge when the ground is more than 3 blocks lower or is water: oak planks at road height, with fences at the two sides and a log pillar each 8 blocks.
- The ground beside the road gets a slope of 3 blocks. `GroundShape` has one blend width for all pads (192 blocks and a wavy edge of up to 48 blocks), so give each pad its own width first. A road uses 3 blocks and no wavy edge.
- `keepsFree` is true on a road with 2 blocks on each side.

- [ ] **Step 1: Write the failing tests:** `allSettlementsAreConnected` on flat land, `riverGetsABridge`, `oceanHasNoRoad`, `gradeIsAtMostOneInTwo` on hills, `roadDoesNotCrossAnotherPad`, `roadsAreDeterministic`.
- [ ] **Step 2: Run** `./gradlew.bat test --tests '*RoadPlannerTest'`. Expected: FAIL.
- [ ] **Step 3: Implement.** Add the check `roadIsWalkable`: each step along the centre line has a height difference of at most 1 and two free blocks above.
- [ ] **Step 4: Run the unit tests and the checks for seeds 1 to 3.** Expected: PASS.
- [ ] **Step 5: Commit** `feat(worldgen): roads and bridges between settlements`.

### Task 4: Start position, commands and look

**Files:**
- Create: `mixin/MinecraftServerMixin.java`, `command/WorldPlanCommands.java`
- Modify: `command/CivCommands.java`, `docs/to-be-tested.md`

**Interfaces:**
- Produces: `/civ world here` (the cell, the nearest site and the land type), `/civ world locate <capital|village>` (the nearest one, with a teleport link). Vanilla `/locate` cannot find the settlements.

- [ ] **Step 1: Write the check** `spawnIsNearAVillage`: the world spawn is 90 to 140 blocks from a village centre, on dry ground.
- [ ] **Step 2: Implement.** After `setInitialSpawn`, find the nearest village within 6 cells of the vanilla spawn. Set the spawn at the end of one of its main streets, 10 blocks outside the pad.
- [ ] **Step 3: Run the checks for seeds 1 to 10.** Expected: PASS. Write the list of seeds and times in `docs/testing.md`.
- [ ] **Step 4: Write the manual checks in `docs/to-be-tested.md`:** look at one capital, one village and one road on 10 seeds; slopes, trees, wall and gates.
- [ ] **Step 5: Write `docs/adr/0040-settlements-are-not-structures.md`,** update the progress file and commit `feat(worldgen): start near a village`.
