# Construction World Executor, Templates and Placement Preview Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The player can order a building, see a ghost of it at the cursor, confirm a valid position, and watch the site get cleared, levelled and built in the world. Upgrades and demolition also work. The work that becomes due while the player is far away is applied in budgeted batches when the chunks load.

**Architecture:** The core in `sim/` gets the pure parts: the `Template` value, construction orders (validate, pay, plan, enqueue), the salvage split for demolition, the rule that decides what one work item does to one block, and the per-tick budget. The adapters load structure templates, read the world as a `TerrainView`, scan roads, register legacy buildings, and apply the backlog to the world. The client shows the ghost and the HUD. The server stays the authority: the client asks the server for the validity of each ghost position and the server answers.

**Tech Stack:** Java 25, Fabric Loom 1.19.7, Minecraft 26.2 (Mojang mappings), Fabric API 0.161.1+26.2 (networking-api-v1, rendering-v1, key-binding-api-v1, lifecycle-events-v1, gametest-api-v1), owo-lib 0.13.1+26.2 (owo-config), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-06-civilizations-slice-design.md` (sections 5.2 road network, 5.3, 5.4, 5.6 legacy buildings, 5.8 seat, 5.9 placement HUD, 6). Plan 1: `docs/superpowers/plans/2026-12-07-sim-core.md`. Plan 2: `docs/superpowers/plans/2026-12-09-adapters-persistence-commands.md`.

This is plan 3 of 5. **Plan 2 must be executed first.** This plan uses its `CivServer`, `StateCodecs`, `CivConfigModel`, `BuildingDefinitions`, `CivCommands`, `BellInteraction` and game test setup.

**Out of scope here (by decision):**
- Builder citizens that walk to each item and swing (plan 4). In this plan, near work is applied at a visible pace with a sound and particles, one block at a time. The anti-goal "blocks popping in" stays open until plan 4 replaces the near pacer with citizens. `NearPacer` is the seam that plan 4 replaces.
- The Build section of the royal screen and completion toasts (plan 5). In this plan, `/civ build place|upgrade|demolish|list` are the entry points. The royal screen will send the same payloads.
- Bed and job-block markers in templates. Effects come from the definition (spec 5.4). Plan 4 finds beds through vanilla POIs.
- The open items in `docs/issues.md`.

## Global Constraints

- Fabric, Minecraft 26.2, Java 25, Mojang mappings. Dependencies: Fabric API and owo-lib only.
- No Minecraft, Mojang or Fabric imports in `io.github.suhass3106.civilizations.sim` (`CoreIsolationTest`).
- All game logic runs on the logical server. The client only renders, reads keys and sends requests. The server validates every request again.
- All rendering goes through Blaze3D and vanilla render types. Never call OpenGL directly (26.2 has a Vulkan backend).
- Raw input constants (GLFW key codes) live only in `client/input/RawKeys.java` (26.3 changes the input layer to SDL).
- Balance numbers live in owo-config, not in code. Block lists that are data live in block tags under `data/civilizations/tags/block/`.
- No code comments (CLAUDE.md). Checkstyle fails the build above `config/checkstyle/comment-baseline.txt`. Decisions go in ADRs in `docs/adr/NNNN-short-title.md` (use the next free number).
- Mod id `civilizations`. Base package `io.github.suhass3106.civilizations`. All `/civ` commands need permission level 2.
- Templates are vanilla structure `.nbt` files at `data/civilizations/structure/<name>/level_<n>.nbt`, id `civilizations:<name>/level_<n>`. A template change needs no code change.
- Template conventions (this plan fixes them): layer `y = 0` is the ground layer, placed at the levelled ground height (`targetY = origin.y`). Exactly one entrance marker: a data-mode structure block with metadata `entrance`, on layer 1, at the edge of the footprint. The marker becomes air. The town hall has exactly one `minecraft:lectern`: it is the ledger (seat of government). A higher level contains the footprint of the lower level, with the same origin and the same entrance.
- Rotation is an int `0..3`, quarter turns clockwise: `Rotation.values()[r]` is `NONE, CLOCKWISE_90, CLOCKWISE_180, COUNTERCLOCKWISE_90`. The pivot is the template origin `(0, 0, 0)`.
- Block strings in the core are full block-state strings (`minecraft:oak_door[facing=north,half=lower,...]`). Comparisons of "the same block" for expected blocks use the id part before `[`.
- Run Gradle with the wrapper (`./gradlew`). The JDK is set in `gradle.properties`.

## Review Focus

1. **A player's chest is inside the site or the buffer.** Its items must never vanish. Clearing skips blocks that are not the planned loose block. When a PLACE, LEVEL or REMOVE item replaces a container, the container's items drop on the ground first. Test in Task 6.
2. **A site is partly in an unloaded chunk, or the player walks away during catch-up.** The executor applies items strictly in order, stops at the first item in an unloaded chunk, and never loads a chunk. Test in Task 6.
3. **The footprint or buffer covers the village bell.** Levelling would delete the centre. The order is refused with `OVERLAPS_CENTRE`. Test in Task 2.
4. **Doors and beds.** The executor places each half as a separate item. No half may break the other half. Test in Task 6.
5. **A template file is missing or broken, or `/reload` runs during placement.** Placement is refused with a red message, no crash. Jobs that are already planned keep their items (spec 5.4: a job is planned once). Test in Task 4.

---

## File structure

```
src/main/java/io/github/suhass3106/civilizations/
  sim/construction/
    Template.java              relative template (already rotated) + PlacedTemplate
    ConstructionOrders.java    build, upgrade, demolish orders
    WorkApplication.java       one work item + current block → action
    ExecutionBudget.java       items to apply this tick
    ConstructionPlanner.java   planDemolition salvage split (modify)
    WorkKind.java              SALVAGE (modify)
  sim/placement/
    PlacementValidator.java    new reasons, validateUpgrade (modify)
    RoadNetwork.java           seed radius (modify)
  sim/LegacyBuildings.java     register legacy buildings
  sim/Simulation.java          residents homeless on demolition (modify)
  sim/SimConfig.java           demolition numbers (modify)
  construction/
    TemplateTransform.java     rotation of positions, states, boxes (server and client)
    TemplateLoader.java        StructureTemplate → Template
    Templates.java             cache per (id, rotation), cleared on reload
    WorldTerrain.java          TerrainView over a ServerLevel
    WorldRoads.java            road scan + cache
    PlacementService.java      evaluate and confirm (server)
    WorldExecutor.java         applies the backlog
    NearPacer.java             near pace (plan 4 replaces it)
    LegacyScan.java            vanilla village pieces → legacy buildings, legacy blocks
    SeatLocator.java           bell or town hall ledger
  network/
    CivPayloads.java           payload records, codecs, registration
    PlacementPayloadHandler.java
  economy/SeatInteraction.java renamed from BellInteraction (modify)
  command/CivCommands.java     build place|upgrade|demolish|list (modify)
  placement/ConfirmFlow.java   pure confirm/demolish double-press rule (shared)
src/client/java/io/github/suhass3106/civilizations/client/
  CivilizationsClient.java     client entrypoint
  input/RawKeys.java, input/CivKeys.java
  placement/PlacementSession.java, GhostRenderer.java, PlacementHud.java
src/main/templates/<name>/level_<n>.txt   readable template sources
src/main/resources/data/civilizations/
  structure/<name>/level_<n>.nbt
  tags/block/{clearable,attachment,natural_ground}.json
src/test/java/.../tools/TemplateBaker.java  .txt → .nbt
```

---

### Task 1: Core pieces: template value, salvage split, work application, budget, road seed

**Files:**
- Create: `sim/construction/Template.java`, `sim/construction/WorkApplication.java`, `sim/construction/ExecutionBudget.java`
- Modify: `sim/construction/WorkKind.java`, `sim/construction/ConstructionPlanner.java`, `sim/placement/RoadNetwork.java`
- Test: `sim/construction/TemplateTest.java`, `WorkApplicationTest.java`, `ExecutionBudgetTest.java`, `ConstructionPlannerTest.java` (modify), `sim/placement/RoadNetworkTest.java` (add)

**Interfaces:**
- Produces:
  - `record Template(String id, Map<Pos, String> blocks, Set<Pos> footprint, Pos entrance, Optional<Pos> ledger)`: all positions relative to the origin and already rotated. `footprint` is the set of columns `(x, 0, z)` of the template box. `blocks` has no air. `PlacedTemplate at(Pos origin)`.
  - `record PlacedTemplate(Map<Pos, String> blocks, Set<Pos> footprint, Pos entrance, Optional<Pos> ledger)`: world positions. `footprint` is at `y = origin.y`.
  - `WorkKind.SALVAGE`: a demolition REMOVE that credits the stockpile.
  - `ConstructionPlanner.planDemolition(Map<Pos, String> blocks, double refund)` replaces the one-argument form. Top to bottom as before. The item at index `k` is `SALVAGE` when `floor((k + 1) × refund) > floor(k × refund)`, else `REMOVE`.
  - `WorkApplication.decide(WorkItem item, String current) -> Action`, with `record Action(Kind kind, String credit)` and `enum Kind { SKIP, SET, SET_AND_CREDIT }` (`credit` is the block id, or null). `current` is a full state string; all air variants arrive as `minecraft:air`. Rules, in order:
    1. `current` equals `targetBlock` (full string) → `SKIP`.
    2. `CLEAR`: id of `current` equals id of `expectedBlock` → `SET_AND_CREDIT` with that id; else `SKIP`.
    3. `LEVEL` with target air, or `SALVAGE`: same id as expected → `SET_AND_CREDIT`; else `SET`.
    4. Otherwise `SET`.
  - `record ExecutionSettings(int catchUpPerTick, int nearTicksPerItem, int nearCatchUpThreshold, int nearCatchUpSpeed)`.
  - `ExecutionBudget.itemsThisTick(int backlog, boolean playerNear, int builders, long tick, ExecutionSettings s) -> int`: `0` when `backlog == 0`. Not near → `min(backlog, catchUpPerTick)`. Near → `interval = backlog > nearCatchUpThreshold ? max(1, nearTicksPerItem / nearCatchUpSpeed) : nearTicksPerItem`; `tick % interval == 0 ? min(backlog, max(1, builders)) : 0`.
  - `RoadNetwork.connected(Pos centre, Set<Pos> pathBlocks, int seedRadius)`: the flood starts from every path block within `seedRadius` horizontally and `±2` vertically of the centre. The two-argument form calls it with `seedRadius 1`.

- [ ] **Step 1: Write the failing tests:**
  - `TemplateTest.atTranslatesEverything`: template with block `(1,0,2)`, entrance `(3,1,0)`, ledger `(2,1,2)`, footprint `{(0,0,0),(1,0,0)}`; `at(new Pos(10,64,20))` → block at `(11,64,22)`, entrance `(13,65,20)`, ledger `(12,65,22)`, footprint `{(10,64,20),(11,64,20)}`.
  - `ConstructionPlannerTest.demolitionSalvagesTheRefundFraction`: 100 blocks, refund 0.25 → exactly 25 `SALVAGE` and 75 `REMOVE`, still top to bottom; count equals `demolitionRefund(100, defaults)`. Update `demolitionIsTopToBottom` to accept `REMOVE` or `SALVAGE`. 3 blocks → 0 `SALVAGE`.
  - `WorkApplicationTest`: `placeOnCorrectBlockSkips`; `clearOfPlannedPlantCredits` (CLEAR expected `minecraft:poppy`, current `minecraft:poppy` → credit `minecraft:poppy`); `clearOfChangedBlockSkips` (current `minecraft:chest[facing=north]` → `SKIP`); `levelRemovalCreditsOnlyOnMatch` (expected `minecraft:grass_block[snowy=false]`, current `minecraft:grass_block[snowy=true]` → credit `minecraft:grass_block`; current `minecraft:stone` → `SET`); `placeOverOtherBlockSets`; `removeNeverCredits`.
  - `ExecutionBudgetTest`: `farUsesCatchUpBudget` (200, false → 64 with settings `64, 10, 64, 4`); `nearPacesOnePerInterval` (10 items, 2 builders: tick 20 → 2, tick 21 → 0); `nearLargeBacklogGoesFaster` (100 items, 2 builders, interval `10 / 4 = 2`: tick 22 → 2, tick 23 → 0); `emptyIsZero`; `noBuildersStillMoves` (builders 0 → 1 at tick 10).
  - `RoadNetworkTest.bellTwoBlocksFromPathStillSeeds`: path from `(2,64,0)` east; centre `(0,64,0)`; `connected(centre, paths, 3)` contains the path; `connected(centre, paths)` is empty.
- [ ] **Step 2: Run** `./gradlew test`. Expected: FAIL (types missing).
- [ ] **Step 3: Implement** the interfaces above. Update the callers of `planDemolition`.
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `feat(sim): template value, salvage split, work application, execution budget`.

### Task 2: Construction orders

**Files:**
- Create: `sim/construction/ConstructionOrders.java`, `sim/LegacyBuildings.java`
- Modify: `sim/placement/PlacementValidator.java`, `sim/SimConfig.java`, `sim/Simulation.java`, `config/CivConfigModel.java` (plan 2), `persist/StateCodecs.java` only if needed for `SALVAGE`
- Test: `sim/construction/ConstructionOrdersTest.java`, `sim/LegacyBuildingsTest.java`, `sim/placement/PlacementValidatorTest.java` (add), `config/CivConfigModelTest.java` (still passes)

**Interfaces:**
- Consumes: `Template`/`PlacedTemplate`, `planDemolition(blocks, refund)` (Task 1).
- Produces:
  - `SimConfig` new components with defaults: `long demolitionCoins` = 10, `double demolitionApprovalDrop` = 5, `double demolitionApprovalEvent` = -10. `CivConfigModel` gets the same three fields.
  - `PlacementValidator.Invalid` new values: `CANNOT_AFFORD`, `OVERLAPS_CENTRE`, `NOT_UPGRADABLE`, `BUSY`. The signature becomes `validate(Village v, LevelDefinition level, Set<Pos> footprint, Pos entrance, Set<Pos> network, int buffer, boolean demolishConfirmed)`. It also adds `OVERLAPS_CENTRE` when the footprint plus `buffer` contains the centre column, and `CANNOT_AFFORD` when any cost of the level cannot be paid. Levels are 1-based: level `n` is `def.levels().get(n - 1)`, and its `effects()` give the target building's beds and job slots.
  - `PlacementValidator.validateUpgrade(Village v, Building b, BuildingDefinition def, Set<Pos> newFootprint) -> List<Invalid>`: `NOT_UPGRADABLE` when `b.legacy()` or `b.level() >= def.levels().size()`; `BUSY` when a queued job targets `b.id()`; `OUTSIDE_RADIUS`; `OVERLAPS_JOB`; `REQUIREMENTS` and `CANNOT_AFFORD` for level `b.level() + 1`; `OVERLAPS_BUILDING` for any other building. No road check (the entrance does not move).
  - `ConstructionOrders` with `sealed interface Result permits Ordered, Rejected`, `record Ordered(List<Integer> jobIds)`, `record Rejected(List<Invalid> problems)`:
    - `build(Village v, BuildingDefinition def, int level, PlacedTemplate site, Pos origin, int rotation, Set<Pos> network, boolean demolishConfirmed, Function<Building, Map<Pos, String>> blocksOf, TerrainView terrain, SimConfig config) -> Result`. Validate. With `demolishConfirmed`, the overlapped buildings add `demolitionCoins` each to the cost check. Any problem → `Rejected`, and the village is unchanged. Else: one demolition order per overlapped building (ascending id), then pay the level costs, then plan with `planNew(site.blocks(), site.footprint(), def.buffer(), origin.y(), network, <footprints of all other buildings that are not demolished>, terrain)` and enqueue a `BUILD` job. Building and job ids come from `v.newId()`. The target is `new Building(id, def.id(), level, origin, rotation, site.footprint(), false, effects.beds(), effects.jobSlots())`. Log `"<definition id> ordered"`.
    - `upgrade(Village v, Building b, BuildingDefinition def, PlacedTemplate from, PlacedTemplate to, TerrainView terrain, Set<Pos> network, SimConfig config) -> Result`: `validateUpgrade`; plan with `planUpgrade(from.blocks(), to.blocks(), to.footprint(), from.footprint(), def.buffer(), b.origin().y(), network, <other footprints>, terrain)`; the job target keeps `b.id()`, origin and rotation with `level + 1`.
    - `demolish(Village v, Building b, Map<Pos, String> blocks, SimConfig config) -> Result`: `BUSY` if a job targets `b`; `CANNOT_AFFORD` if the treasury has less than `demolitionCoins`. Else pay, `approval.set(value − demolitionApprovalDrop)`, `approval.addEvent("demolition", demolitionApprovalEvent, config)`, enqueue a `DEMOLISH` job with `planDemolition(blocks, config.demolitionRefund())` and target `b`.
  - `Simulation.complete` for `DEMOLISH`: every citizen with `homeBuildingId == id` gets `null`.
  - `record LegacyPiece(String definitionId, Pos origin, Set<Pos> footprint, Effects effects)` and `LegacyBuildings.register(Village v, List<LegacyPiece> pieces)`: one `Building(v.newId(), ..., rotation 0, legacy true, beds, jobSlots)` and its `buildingEffects` entry per piece, in list order. Skips a piece whose footprint overlaps an already registered building.

- [ ] **Step 1: Write the failing tests** (`ConstructionOrdersTest` uses `FlatTerrain` and a RULED village with treasury 200, centre `(0,64,0)`, a road east of the centre):
  - `buildPaysPlansAndQueues`: house (cost 30) next to the road → `Ordered` with one id; treasury 170; one `BUILD` job whose items start with `CLEAR`/`LEVEL` and end with `PLACE`.
  - `rejectedOrderChangesNothing`: the same order far from the road → `Rejected([NOT_ON_ROAD])`; `village.equals(copyBefore)`.
  - `confirmedDemolitionQueuesFirst`: an existing building under the footprint, `demolishConfirmed` → two jobs, the first is `DEMOLISH` of that building; treasury `200 − 10 − 30`; approval value down by 5.
  - `demolitionCostCountsInAffordability`: treasury 35, house 30 + one demolition 10 → `Rejected([CANNOT_AFFORD])`.
  - `footprintOnTheBellIsRefused`: footprint 2 blocks from the centre with buffer 3 → contains `OVERLAPS_CENTRE`.
  - `upgradeKeepsOriginAndPlansOnlyTheDifference`: town hall L1 at origin O, L2 template larger → job target level 2, origin O, same id; no `PLACE` item for a block that is equal in both levels.
  - `legacyAndMaxLevelAreNotUpgradable`; `upgradeWhileBusyIsRefused`.
  - `demolitionMakesResidentsHomeless`: citizen with home `b.id()`; demolish; `Simulation.finishJob` → home `null`.
  - `LegacyBuildingsTest.registersInOrderAndSkipsOverlaps`.
- [ ] **Step 2: Run** `./gradlew test`. Expected: FAIL.
- [ ] **Step 3: Implement** the interfaces. Update the existing `PlacementValidatorTest` calls for the new `buffer` parameter.
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL, including `CivConfigModelTest.defaultsMatchSimConfigDefaults`.
- [ ] **Step 5: Commit** `feat(sim): construction orders for build, upgrade and demolition`.

### Task 3: Templates: sources, baker, loader

**Files:**
- Create: `src/test/java/.../tools/TemplateBaker.java`, `src/test/java/.../tools/TemplateBakerTest.java`, `src/main/templates/{town_hall/level_1,town_hall/level_2,house/level_1,wheat_field/level_1,storehouse/level_1}.txt`, the 5 baked `.nbt` files, `construction/TemplateTransform.java`, `construction/TemplateLoader.java`, `construction/Templates.java`, `mixin/StructureTemplateAccessor.java` (if needed), `docs/adr/NNNN-template-sources-and-conventions.md`
- Modify: `build.gradle` (task `bakeTemplates`), `civilizations.mixins.json`, `world/CivServer.java` (`Templates templates()`)
- Test: `src/gametest/java/.../construction/TemplateGameTest.java`

**Interfaces:**
- Source format (`.txt`, one file per level). Lines: `size <x> <y> <z>`; `key <char> <block state string>` or `key <char> @entrance`; then for each `y` from 0, a line `layer <y>` and `z` rows of `x` characters. `.` is always air. The baker rejects a file with a wrong row length, row count or layer count, an unknown character, or not exactly one `@entrance` (message names the file and line).
- `TemplateBaker.main(String[] args)`: `args[0]` source dir, `args[1]` output dir (`src/main/resources/data/civilizations/structure`). Writes vanilla structure NBT (`size`, `palette` with `Name`/`Properties`, `blocks` with `pos`/`state`, an `nbt` compound `{id:"minecraft:structure_block", mode:"DATA", metadata:"entrance"}` for the marker, empty `entities`, `DataVersion` of 26.2) with `NbtIo.writeCompressed`. Gradle task `bakeTemplates` (`JavaExec` on the test runtime classpath).
- `TemplateTransform`: `BlockPos rotate(BlockPos rel, int rotation)`, `BlockState rotate(BlockState s, int rotation)`, `Set<Pos> footprint(Vec3i size, int rotation)`. Both the server and the client use it.
- `TemplateLoader.load(StructureTemplateManager m, String id, int rotation) -> Optional<Template>`: empty when the template is missing, has no entrance marker or more than one. Air, `structure_void` and the marker are not in `blocks`. `ledger` is the position of the first `minecraft:lectern`. States are serialised with `BlockStateParser.serialize`.
- `Templates`: `Optional<Template> get(String id, int rotation)` (cached), `void clear()` on `ServerLifecycleEvents.END_DATA_PACK_RELOAD`.
- Template content (first versions; the author replaces them later):

  | Template | Footprint (x × z) | Must contain |
  |---|---|---|
  | `town_hall/level_1` | 7 × 7 | entrance at `(3,1,0)`, one lectern |
  | `town_hall/level_2` | 9 × 9, contains the L1 box | the same entrance, one lectern |
  | `house/level_1` | at most 7 × 7 | exactly 3 beds |
  | `wheat_field/level_1` | 9 × 9 | farmland, wheat, a water source in the middle, a gap for the entrance |
  | `storehouse/level_1` | at most 7 × 7 | at least 2 chests |

- [ ] **Step 1: Write the failing tests:**
  - `TemplateBakerTest.rejectsWrongRowLength`, `rejectsMissingEntrance`, `rejectsTwoEntrances`.
  - `TemplateBakerTest.bakedFilesMatchSources`: bake each source in memory and compare the decoded NBT (not the bytes) with the committed `.nbt`. Fails when someone edits a `.txt` and forgets `bakeTemplates`.
  - `TemplateGameTest.allSliceTemplatesLoad`: each of the 5 ids loads for rotations 0–3 with an entrance on layer 1 at the footprint edge.
  - `TemplateGameTest.townHallHasLedger`, `level2ContainsLevel1ForEveryRotation` (footprint and entrance), `rotationKeepsBlockCount`, `missingTemplateIsEmpty`.
- [ ] **Step 2: Run** `./gradlew test` and `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the baker, write the 5 sources, run `./gradlew bakeTemplates`, then implement the transform, loader and cache. If `SharedConstants` needs a bootstrapped game in JUnit, set the data version from a constant in the baker and add a game test that it equals the running game's data version.
- [ ] **Step 4: Write the ADR** with the conventions (ground layer, entrance marker, lectern ledger, origin and pivot, ASCII sources).
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(construction): templates, baker and loader`.

### Task 4: World terrain, roads, placement service, legacy buildings, seat

**Files:**
- Create: `construction/WorldTerrain.java`, `construction/WorldRoads.java`, `construction/PlacementService.java`, `construction/LegacyScan.java`, `construction/SeatLocator.java`, `data/civilizations/tags/block/{clearable,attachment,natural_ground}.json`, `docs/adr/NNNN-road-cache-and-server-side-validity.md`
- Modify: `config/CivConfigModel.java` (`pathBlocks`, executor settings), `economy/BellInteraction.java` → `economy/SeatInteraction.java`, `command/CivCommands.java` (crown registers legacy buildings), `world/CivServer.java` (`WorldRoads roads()`)
- Test: `construction/LegacyScanRulesTest.java` (JUnit, pure part), `src/gametest/java/.../construction/PlacementGameTest.java`

**Interfaces:**
- Consumes: `Templates`, `ConstructionOrders`, `RoadNetwork.connected(centre, paths, 3)`, `LegacyBuildings.register`, `BuildingDefinitions`.
- Produces:
  - Config fields: `pathBlocks` = `["minecraft:dirt_path", "minecraft:gravel", "minecraft:cobblestone", "minecraft:mossy_cobblestone", "minecraft:stone_bricks"]`; `visibleRadius` 48; `nearTicksPerItem` 10; `nearCatchUpThreshold` 64; `nearCatchUpSpeed` 4. `ExecutionSettings executionSettings()` on the model (with `catchUpBlocksPerTick` from `SimConfig`).
  - Tags: `clearable` (logs, leaves, flowers, saplings, short and tall grass, ferns, dead bush, vines, snow layer, mushrooms, sugar cane, sweet berry bush, pumpkin, melon, bamboo; not water); `attachment` (doors, beds, trapdoors, buttons, all signs, torches, wall torches, lanterns, ladder, carpets, flower pot, lever, banners, bell, chain, rails, crops); `natural_ground` (dirt, grass block, coarse dirt, podzol, stone, deepslate, sand, gravel, dirt path). Use the vanilla tags where they exist.
  - `WorldTerrain implements TerrainView` over a `ServerLevel`: `blockAt` = full state string, air variants as `minecraft:air`; `surfaceY` = the highest block at the column that blocks motion, is not air, not a fluid and not in `clearable` (start at the `MOTION_BLOCKING` heightmap and step down); `isLoose`/`isAttachment` parse the string (cached) and test the tags.
  - `WorldRoads.network(ServerLevel, Village) -> Set<Pos>`: the path blocks at `surfaceY` of every column within `buildRadius + 8` of the centre, then `RoadNetwork.connected(centre, paths, 3)`. Cached per village id for 20 ticks.
  - `PlacementService`:
    - `record Evaluation(Village village, PlacedTemplate site, List<Invalid> problems, List<Building> overlapped, long cost)`.
    - `Either<String, Evaluation> evaluate(ServerPlayer p, String definitionId, int level, BlockPos origin, int rotation, boolean demolishConfirmed)`: `Left` with a message when the player rules no village (`you rule no village`), the definition or level does not exist, or the template does not load (`template <id> is missing`). Else the problems from `PlacementValidator.validate` and the overlapped buildings.
    - `Either<String, Integer> confirm(...)`: evaluates again and calls `ConstructionOrders.build`; returns the job count or the first problem as text. `markDirty()` on success.
    - `blocksOf(ServerLevel, Building) -> Map<Pos, String>`: the template blocks for non-legacy buildings; `LegacyScan.blocks` for legacy buildings.
  - `LegacyScan.classify(String elementId) -> Optional<String>` (pure, JUnit): contains `/houses/` and `farm` → `civilizations:wheat_field`; contains `/houses/` → `civilizations:house`; else empty.
  - `LegacyScan.pieces(ServerLevel, Village) -> List<LegacyPiece>`: the village structure starts whose pieces lie within `discoveryRadius` of the centre; each `PoolElementStructurePiece` classified by its element id; origin = box minimum; footprint = box columns at `minY`; house effects = `beds` counted as bed heads in the box; field effects = the wheat field level-1 effects from the definition.
  - `LegacyScan.blocks(ServerLevel, Building) -> Map<Pos, String>`: non-air blocks in the footprint columns from `origin.y` to `origin.y + 24` that are not in `natural_ground` and not in the road network.
  - The crown command (plan 2) calls `LegacyBuildings.register(v, LegacyScan.pieces(level, v))` after a successful crown and adds the count to its reply: `crowned ruler of <name> (<n> citizens, <m> buildings)`.
  - `SeatLocator.seat(CivServer, Village) -> Pos`: the ledger of the non-legacy town hall at its level, rotation and origin, if it exists; else the centre. `SeatInteraction` (renamed from `BellInteraction`) acts on the block at `seat(...)` and otherwise behaves as in plan 2.

- [ ] **Step 1: Write the failing tests:**
  - `LegacyScanRulesTest`: `minecraft:village/plains/houses/plains_small_house_1` → house; `.../houses/plains_large_farm_1` → wheat field; `.../streets/...` and `.../town_centers/...` → empty.
  - `PlacementGameTest.entranceOnConnectedPathIsValid`: flat test area, bell as centre of a RULED village (treasury 200), a dirt path from 2 blocks east of the bell going east for 12 blocks. Evaluate a house whose entrance touches the path → no problems. Move it 5 blocks north → `NOT_ON_ROAD`.
  - `PlacementGameTest.isolatedPathPatchDoesNotCount`: 3 path blocks next to the entrance, not connected → `NOT_ON_ROAD`.
  - `PlacementGameTest.missingTemplateRefusesWithMessage`: a definition whose template id does not exist → `Left("template ... is missing")`, state unchanged.
  - `PlacementGameTest.plannedJobSurvivesReload`: confirm an order, run `/reload`, the job's `items()` are unchanged.
  - `PlacementGameTest.seatMovesToLedgerWhenTownHallIsDone`: order a town hall, `Simulation.finishJob`, `SeatLocator.seat` → the lectern position.
- [ ] **Step 2: Run** `./gradlew test` and `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the interfaces, the tags and the config fields.
- [ ] **Step 4: Write the ADR**: the road network is a cached scan with a 20-tick lifetime, not a block-change listener; the client asks the server for validity instead of validating locally.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Manual check** in `runClient`: find a plains village, `/civ crown`, `/civ debug village`. The legacy houses show as outlines. The crown reply counts the buildings.
- [ ] **Step 7: Commit** `feat(construction): world terrain, roads, placement service, legacy buildings, seat`.

### Task 5: Commands and payloads

**Files:**
- Create: `network/CivPayloads.java`, `network/PlacementPayloadHandler.java`
- Modify: `command/CivCommands.java`, `CivilizationsMod.java`, `assets/civilizations/lang/en_us.json`
- Test: `src/gametest/java/.../command/BuildCommandsGameTest.java`

**Interfaces:**
- Consumes: `PlacementService`, `ConstructionOrders.upgrade/demolish`, `Templates`.
- Produces:
  - Payloads (`CustomPacketPayload` records with `StreamCodec`s, registered with Fabric's payload type registry for 26.2):
    - S2C `PlacementStart(String definitionId, int level, Vec3i size, List<TemplateBlock> blocks, BlockPos entrance, int buffer, long cost)`, with `record TemplateBlock(BlockPos pos, int stateId)` (`Block.getId`), rotation 0. Sent by `/civ build place`.
    - C2S `PlacementQuery(String definitionId, int level, BlockPos origin, int rotation)` → S2C `PlacementVerdict(BlockPos origin, int rotation, List<String> problems, int overlapped)`. `problems` are `Invalid` names. A message error is sent as the single problem `MESSAGE:<text>`.
    - C2S `PlacementConfirm(String definitionId, int level, BlockPos origin, int rotation, boolean demolishConfirmed)` → S2C `PlacementEnd(boolean ordered, String message)`.
  - The server ignores a `PlacementQuery` from a player who sent one less than 2 ticks before.
  - Commands under `/civ build`:

    | Command | Action | Reply |
    |---|---|---|
    | `place <building> [level]` (`building` suggests the definition ids; level default 1) | sends `PlacementStart` to the source player | `placing <id>` |
    | `upgrade <buildingId>` | `ConstructionOrders.upgrade` with the templates of both levels | `upgrade of <id> ordered (job <n>)` or the problem in red |
    | `demolish <buildingId>` | `ConstructionOrders.demolish` with `PlacementService.blocksOf` | `demolition of <id> ordered` or red |
    | `list` | one line per building and per queued job | `#<id> <definition> L<level>[ legacy]`, `job <id> <type> <next>/<total>` |
  - Lang keys `civilizations.invalid.<name>` for every `Invalid` value: `Outside the build radius`, `Overlaps a construction site`, `Requirements not met`, `The entrance must touch the village road`, `Overlaps a building`, `Not enough crowns`, `Too close to the village bell`, `Cannot be upgraded`, `A job already works on it`.

- [ ] **Step 1: Write the failing game tests:**
  - `upgradeTownHallRaisesRadiusAfterFinish`: a finished town hall L1 and 2 houses; `/civ build upgrade <id>` → job queued; `/civ build finish` → `buildRadius` 64.
  - `upgradeWithoutHousesIsRefused`: red reply, no job.
  - `demolishQueuesJobAndCostsCoins`: treasury down by 10, one `DEMOLISH` job.
  - `unknownBuildingIdGivesMessage`: returns 0, no stack trace.
  - `placementQueryAnswersVerdict`: send a `PlacementQuery` through the handler with a mock player; the verdict has `NOT_ON_ROAD` for a position away from roads.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the payloads, the handler and the commands.
- [ ] **Step 4: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(network): placement payloads and /civ build commands`.

### Task 6: World executor

**Files:**
- Create: `construction/WorldExecutor.java`, `construction/NearPacer.java`, `docs/adr/NNNN-stockpile-credit-on-actual-removal.md`
- Modify: `CivilizationsMod.java` (register after `TimeDriver`)
- Test: `src/gametest/java/.../construction/ExecutorGameTest.java`

**Interfaces:**
- Consumes: `WorkApplication.decide`, `ExecutionBudget.itemsThisTick`, `executionSettings()`, `Village.backlog`, `Village.stockpile`.
- Produces:
  - `WorldExecutor.tick(MinecraftServer)` on `END_SERVER_TICK`, after `TimeDriver`. For each RULED village with a backlog, in ascending id order, with one shared catch-up budget for the tick:
    - `next` = the first backlog item. If its chunk is not loaded (check without loading), skip the village.
    - `near` = a player in the overworld within `visibleRadius` (horizontal) of `next.pos()`.
    - `n = NearPacer.items(...)`, which calls `ExecutionBudget.itemsThisTick(backlog size, near, living non-striking builders, game time, settings)`; far items also use up the shared budget.
    - Apply up to `n` items in order. Stop at the first item in an unloaded chunk. Remove the applied items from the front of the backlog. `markDirty()` when any item was applied.
  - Applying one item: `Action a = WorkApplication.decide(item, current)`. For `SET` and `SET_AND_CREDIT`: if the current block entity is a `Container`, drop its contents first (`Containers.dropContents`). Then `level.setBlock(pos, target, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)`. For `SET_AND_CREDIT`: `stockpile.add(<item id of the credited block>, 1)` when `Block.asItem()` is not air. Near items also play the block's place sound (PLACE, LEVEL fill) or break sound (others) and show block particles.
  - Blocks that the player breaks never reach the stockpile: only the executor credits it.

- [ ] **Step 1: Write the failing game tests** (no players in game tests, so all work is far work):
  - `clearsLevelsAndBuildsSmallSite`: flat test area; a RULED village; a poppy in the buffer, a 2-block dirt bump and a 1-block dip in the footprint; a 3 × 3 test template (stone floor, one torch). Order it with `ConstructionOrders.build` and `WorldTerrain`, then `Simulation.finishJob`. After enough ticks for the backlog: the poppy is air, the footprint ground is at `origin.y`, the template blocks are in place, the stockpile has `minecraft:poppy` 1, the backlog is empty.
  - `catchUpRespectsBudget`: 200 backlog items → after 1 tick, 136 remain; after 4 ticks, 0.
  - `unloadedChunkWaits`: first backlog item at a position 2000 blocks away, then 5 items in the test area → after 10 ticks the backlog is unchanged and that chunk is still not loaded.
  - `containerItemsDropBeforeReplacement`: a chest with 5 diamonds where a `PLACE` item puts stone → stone placed, 5 diamonds as item entities on the ground.
  - `clearSkipsAPlayersBlock`: a `CLEAR` item planned for a poppy, but the position now holds a chest → the chest stays.
  - `doorAndBedHalvesSurvive`: a template with an oak door and a red bed → both halves of each exist after execution.
  - `brokenBlockGivesNoCredit`: a planned log broken before its `CLEAR` item runs → the stockpile does not change.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** `WorldExecutor` and `NearPacer`.
- [ ] **Step 4: Write the ADR**: the stockpile is credited only when the executor removes the planned block; the salvage split is fixed at planning time; the executor uses no neighbour updates so that halves survive.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(construction): world executor with budgeted catch-up`.

### Task 7: Client placement mode, ghost and HUD

**Files:**
- Create: `placement/ConfirmFlow.java` (main source set, no client imports), `src/client/java/.../client/CivilizationsClient.java`, `client/input/RawKeys.java`, `client/input/CivKeys.java`, `client/placement/PlacementSession.java`, `client/placement/GhostRenderer.java`, `client/placement/PlacementHud.java`
- Modify: `fabric.mod.json` (`"client"` entrypoint), `assets/civilizations/lang/en_us.json`
- Test: `placement/ConfirmFlowTest.java`

**Interfaces:**
- Consumes: the payloads of Task 5, `TemplateTransform`.
- Produces:
  - `ConfirmFlow.onConfirm(List<String> problems, int overlapped, boolean armed) -> Step`, `enum Step { SEND, SEND_DEMOLISH, ARM, REFUSE }`: no problems → `SEND`; the only problem is `OVERLAPS_BUILDING` and not armed → `ARM`; the same and armed → `SEND_DEMOLISH`; else `REFUSE`. A change of origin or rotation disarms.
  - `CivKeys`: rebindable `KeyMapping`s in the category `key.categories.civilizations`: rotate (default `R`), confirm (default `Enter`), cancel (default `Backspace`). The codes come from `RawKeys`.
  - `PlacementSession` (client singleton): starts on `PlacementStart`; each client tick it ray-casts from the camera up to 96 blocks; the hit block is the ground; origin = hit − (centre of the rotated footprint); rotate turns `rotation = (rotation + 1) % 4`; when origin or rotation changes, it sends a `PlacementQuery` at most every 4 ticks; it keeps the last `PlacementVerdict` for the current origin and rotation; confirm follows `ConfirmFlow`; cancel, `PlacementEnd(true, ...)`, a disconnect or a dimension change ends it.
  - `GhostRenderer`: through Fabric's 26.2 world render event and vanilla render types (no OpenGL): the rotated template blocks as translucent block models, tinted green (no problems), red (problems) or amber (armed demolition). If 26.2 has no usable translucent block render type, draw tinted translucent cubes and file an issue in `docs/issues.md`. The buffer is a dashed outline (0.5-block dashes) at ground height. The entrance is a box outline: green when the problems do not include `NOT_ON_ROAD`, else red. Build the mesh once per (template, rotation) and translate it.
  - `PlacementHud` (Fabric HUD element): `<building name> L<level> — <cost> crowns`; the key hints with the bound key names (`<rotate> rotate · <confirm> confirm · <cancel> cancel`); then `Valid position` in green, or the first problem from `civilizations.invalid.*` in red, or, when armed, `Overlaps <n> building(s): press <confirm> again to demolish (<coins> crowns, approval −<drop>)`.
- [ ] **Step 1: Write the failing test** `ConfirmFlowTest`: `validSends`, `overlapArmsThenSendsDemolish`, `otherProblemRefuses`, `overlapPlusOtherProblemRefuses`.
- [ ] **Step 2: Run** `./gradlew test --tests '*ConfirmFlow*'`. Expected: FAIL.
- [ ] **Step 3: Implement** `ConfirmFlow`, then the client classes.
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Manual check** in `runClient` (also with the Vulkan backend if 26.2 offers it in the video settings): `/civ build place civilizations:house`. The ghost follows the cursor. `R` turns it. It is red away from the road and green with the entrance on a connected path. The buffer dashes and the entrance box show. Enter orders it. Over a legacy house, the first Enter arms (amber, HUD message) and the second orders a demolition and the house. Backspace cancels. Rebind rotate in Controls and check that the HUD hint shows the new key.
- [ ] **Step 6: Commit** `feat(client): placement mode with ghost preview and HUD`.

### Task 8: Slice construction path check

**Files:**
- Modify: only files that the check shows are wrong, and `docs/issues.md` for problems outside this plan.

- [ ] **Step 1: Run** `./gradlew build runGameTest`. Expected: all pass.
- [ ] **Step 2: Manual run** in `runClient`, new world, with `/civ` shortcuts where useful:
  1. Find a vanilla village. `/civ crown`. The reply counts citizens and legacy buildings.
  2. `/civ citizen spawn builder` twice. `/civ build place civilizations:town_hall`, put the entrance on a village path, confirm. Watch the site: plants and logs go first, then the ground levels, then the walls rise from the bottom, torches and doors last.
  3. Order a house and a wheat field the same way.
  4. Walk or teleport 1,000+ blocks away. `/civ sim advance 1 days`. `/civ build list` shows the progress numbers. Return. The backlog is applied with no visible lag spike (check the frame and tick times with the debug screen), and the site matches the numbers.
  5. When 2 houses are done, `/civ build upgrade <town hall id>`, then `/civ build finish`. `/civ debug village` shows the radius ring at 64.
  6. Deposit at the town hall lectern (the bell no longer takes coins).
- [ ] **Step 3: Fix** the problems that the run shows, each with a test where a test can show it. File the others in `docs/issues.md`.
- [ ] **Step 4: Commit** `fix(construction): issues from the slice construction run` (only if there were fixes).
