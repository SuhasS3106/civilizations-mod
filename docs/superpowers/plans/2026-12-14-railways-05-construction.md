# Railways 5: Construction and Lazy Realization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rail builders advance a main edge in the simulation. The world gets the cuttings, tunnels, embankments, bridges and track bed only where chunks are loaded. Near a player, the builders do the work in view.

**Architecture:** `ChunkIndex` and the voxelizer are pure Java in `sim/rail/build`. The voxelizer reads the terrain through `RailTerrain`. `RailWorkQueue` keeps one bucket of work items for each chunk index entry. It is not saved. `WorldExecutor` gives it the rest of the shared budget. `RailConstructionService` finds entries to stamp each tick. `stampedTo` moves only after a bucket is fully placed.

**Tech Stack:** Java 25, JUnit 6, Minecraft 26.2, Fabric API lifecycle events.

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md` ("Terrain shaping", "Construction", "Lazy realization", "Ownership").

## Global Constraints

- No comments in Java files. `sim/` has no Minecraft imports.
- Never put rail work items into `village.backlog`. Never place blocks inside the `CHUNK_LOAD` callback.
- The rail queue uses the same shared budget as the village backlogs (`catchUpBlocksPerTick`).
- `stampedTo` is keyed by chunk index entry. It moves only after all items of the bucket are placed.
- After `stampedTo` of an entry reaches its `sMax`, the voxelizer never runs on that entry again. Repair places `rail_bed` blocks only, never sets `BLOCKED`, and never stops an `ACTIVE` edge.
- Cases by `gap` (ground minus track): cutting 1 to 6 above, tunnel more than 6 above, embankment 1 to 4 below, bridge more than 4 below or water.
- Track bed top: `floor(16 × y) / 16`. Clearance: 3 wide, 4 high. Lantern every 10 blocks in tunnels and on bridges. Pier every 12 blocks.
- Only blocks in `civilizations:rail_removable` may be removed, plus wood, fences and rails inside a mineshaft piece. Any other block gives `BLOCKED` with its position. Stronghold and ancient city blocks give `BLOCKED`.
- A pier that reaches the maximum pier height stops there, and the deck gets an arch. The edge never stops because of a deep gap.
- Clear a rail builder's assignment when the edge becomes `ACTIVE`, `FAILED` or `BLOCKED`, when the edge is cancelled, or when the village is no longer ruled.

## Review Focus

1. An unloaded rail chunk must not stop the town hall backlog of the same village. Test: `RailWorkQueueTest.unloadedBucketBlocksNothing`.
2. A server stop with items still queued must not lose track. After a reload, the same entry is stamped again. Test: `RailWorkQueueTest.stampedToMovesOnlyWhenTheBucketIsEmpty`.
3. A diagonal or curved edge must have no holes in the track bed. Test: `RailVoxelizerTest.diagonalBedHasNoHoles`.
4. A player who digs next to a finished line must not make the next chunk load change the cutting. Test: `RailConstructionGameTest.finishedEntryIsNotVoxelizedAgain`.
5. A player chest in a tunnel's path must give `BLOCKED` at that position and never be opened. Test: `RailVoxelizerTest.chestBlocksAndIsNotRemoved`.

---

### Task 1: Chunk index

**Files:**
- Create: `sim/rail/build/ChunkIndex.java`
- Modify: `sim/rail/RailOrders.java` (index on `BUILDING`), `rail/StationRail.java` (index throat edges)
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/build/ChunkIndexTest.java`

**Interfaces:**
- Produces: `static final int BAND = 12`. `static List<ChunkSpan> ChunkIndex.build(RailSpline spline)`. It walks the spline every 0.5 blocks. Each sample touches the chunks of the columns within `BAND` of the sample. While the walk stays in a chunk, the entry grows. When the walk leaves a chunk and comes back later, a new entry starts. The list is sorted by `sMin`, then by chunk key.

- [ ] **Step 1: Write the failing tests**

```java
@Test void straightEdgeAlongXCoversThreeRowsOfChunks() { /* x 0..100, z 8: chunks x 0..6, z -1..1 */ }
@Test void entriesCoverTheWholeLength() { /* min sMin == 0, max sMax == length */ }
@Test void loopBackGivesASecondEntry() { /* curve leaves chunk (0,0) and comes back: two entries for (0,0) with separate ranges */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*ChunkIndexTest'`
- [ ] **Step 3: Write `ChunkIndex`.** `RailOrders.planned` and `StationRail` fill `edge.chunkIndex` when they set the segments.
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): chunk index of an edge"`

### Task 2: Rail builders in the simulation

**Files:**
- Modify: `sim/Citizen.java` (`public Integer railEdgeId`, `boolean townBuilder()`, `boolean railBuilder()`), `persist/StateCodecs.java` (optional `railEdgeId`)
- Modify: `sim/Simulation.java` (`continuousStep`), `construction/BuilderDispatch.java` (`builders`), `construction/WorldExecutor.java` (builder count)
- Modify: `sim/rail/RailOrders.java` (`planned` calls `RailProgress.assign`; `failed` and `cancel` call `RailProgress.release`), `world/CivServer.java` (pass `railSettings` to `Simulation`)
- Create: `sim/rail/build/RailProgress.java`
- Modify: `sim/rail/RailSettings.java` (add `double labourPerBlock` default `4.0`, `int buildersPerEdge` default `2`, `int maxPierHeight` default `24`)
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/build/RailProgressTest.java`, `sim/SimulationTest.java`

**Interfaces:**
- Produces:
  - `Citizen.townBuilder()`: living adult, `job == BUILDER`, not striking, `railEdgeId == null`. `Citizen.railBuilder()`: the same with `railEdgeId != null`.
  - `static void RailProgress.assign(Village village, RailEdge edge, RailSettings settings)`: gives `buildersPerEdge` town builders, lowest ids first, the edge id. Called by `RailOrders.planned` after payment.
  - `static void RailProgress.step(CivWorldState state, Village village, double labourPerBuilder, RailSettings settings)`: for each rail builder, adds `labourPerBuilder / labourPerBlock` to the built distance of its edge, up to the length. When the built distance reaches the length, the status becomes `ACTIVE`.
  - `static void RailProgress.release(CivWorldState state)`: clears `railEdgeId` for every citizen whose edge is missing, not `BUILDING`, or whose village is not `RULED`.
  - `Simulation.continuousStep` counts only town builders for town labour. It calls `RailProgress.step` with the same labour per builder (`config.labourPerBuilderStep() × (0.5 + approval / 100) × labourMultiplier`). `Simulation.advance` calls `RailProgress.release` once in each step.
  - `Simulation` gets `RailSettings` through a new constructor `Simulation(SimConfig, RailSettings)`. The old constructor uses `RailSettings.defaults()`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void assignTakesTheLowestTownBuilders() { }
@Test void railBuildersAdvanceTheEdge() { /* 2 builders, 100 steps: builtDistance == expected */ }
@Test void railBuildersDoNotWorkOnTheTownQueue() { /* town job labour unchanged by rail builders */ }
@Test void edgeBecomesActiveAtItsLength() { }
@Test void assignmentIsClearedWhenTheEdgeIsActive() { }
@Test void assignmentIsClearedWhenTheEdgeIsBlocked() { }
@Test void assignmentIsClearedWhenTheVillageIsNotRuled() { }
@Test void railEdgeIdRoundTrips() { /* in StateCodecsTest */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*RailProgressTest' --tests '*SimulationTest' --tests '*StateCodecsTest'`
- [ ] **Step 3: Write the changes.** Replace the three builder filters with `Citizen::townBuilder`.
- [ ] **Step 4: Run all unit tests.** Run: `./gradlew test`. Expected: PASS.
- [ ] **Step 5: Commit** `git commit -am "feat(rail): rail builders and their labour"`

### Task 3: Voxelizer geometry

**Files:**
- Create: `sim/rail/build/RailTerrain.java`, `sim/rail/build/Column.java`, `sim/rail/build/ColumnCase.java`, `sim/rail/build/RailColumns.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/build/RailColumnsTest.java`, `FakeRailTerrain.java` (test helper)

**Interfaces:**
- Produces:
  - `interface RailTerrain { String blockAt(Pos pos); int groundY(int x, int z); boolean removable(Pos pos, String block); boolean fluid(String block); boolean gravity(String block); boolean water(int x, int z); }`
  - `enum ColumnCase { AT_GRADE, CUTTING, TUNNEL, EMBANKMENT, BRIDGE }`
  - `record Column(int x, int z, double s, double offset, double trackY, ColumnCase kind)`. `offset` is signed: positive on the right of the travel direction.
  - `static List<Column> RailColumns.of(RailSpline spline, ChunkKey chunk, double s0, double s1, RailTerrain terrain)`. For each column of the chunk: find the nearest spline point, measured horizontally, by sampling every 0.25 blocks in `[s0 - BAND, s1 + BAND]`. Keep the column if its `s` is in `(s0, s1]` and `|offset| <= 1.5 + slope reach`. The slope reach is `|gap|` for cuttings and embankments (1:1 side slopes), else 0. Sort by `s`, then `x`, then `z`.
  - `static double RailColumns.bedTop(double trackY)` = `Math.floor(16 * trackY) / 16`.

Case rules, with `gap = groundY - trackY` at the centre line:
- `water(x, z)` or `gap < -4`: `BRIDGE`.
- `gap > 6`: `TUNNEL`. `gap >= 1`: `CUTTING`. `gap <= -1`: `EMBANKMENT`. Else `AT_GRADE`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void bedTopRoundsDown() { assertEquals(64.25, RailColumns.bedTop(64.30), 1e-9); assertEquals(64.0, RailColumns.bedTop(64.0), 1e-9); }
@Test void flatGroundIsAtGrade() { }
@Test void sevenAboveIsATunnel() { }
@Test void fiveBelowIsABridge() { }
@Test void waterIsABridge() { }
@Test void diagonalBedHasNoHoles() { /* 45-degree edge: every column whose centre is within 1.5 of the line, in the window, is in the result */ }
@Test void columnsOutsideTheWindowAreSkipped() { }
@Test void cuttingWidensWithDepth() { /* gap 4: columns up to offset 1.5 + 4 */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*RailColumnsTest'`
- [ ] **Step 3: Write the types.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): column geometry of the voxelizer"`

### Task 4: Voxelizer blocks

**Files:**
- Create: `sim/rail/build/VoxelResult.java`, `sim/rail/build/RailVoxelizer.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/build/RailVoxelizerTest.java`

**Interfaces:**
- Consumes: `RailColumns`, `RailTerrain`, `WorkItem`, `WorkKind`, `RailSettings.maxPierHeight`.
- Produces:
  - `record VoxelResult(List<WorkItem> items, Optional<Pos> blockedAt)`.
  - `static VoxelResult RailVoxelizer.stamp(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain, RailSettings settings)`.
  - `static List<WorkItem> RailVoxelizer.bedOnly(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain)`: only the `rail_bed` items of the track bed. Used by repair.
  - `static List<WorkItem> RailVoxelizer.removeBed(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain)`: `CLEAR` items for blocks of the old bed that are in `rail_bed`. Used for retired throat edges.
  - Block strings: `civilizations:ballast_layer[layers=N]`, `civilizations:stone_brick_layer[layers=N]`, `civilizations:grass_layer[layers=N]`, `minecraft:stone_bricks`, `minecraft:stone_brick_wall`, `minecraft:spruce_log[axis=y]`, `minecraft:lantern[hanging=true]`, `minecraft:dirt`, `minecraft:stone`, `minecraft:air`.

Block rules for one column:
- Bed: full blocks of the base up to below the bed top, then one layer block with `N = round((bedTop - floor(bedTop)) × 16)`. If `N == 0`, the top full block is a `layers=16` block. The base is ballast on ground, stone brick on a bridge or in a tunnel.
- Clearance: `CLEAR` from the bed top to `bedTop + 4`, for `|offset| <= 1.5`.
- Cutting: for `|offset| > 1.5`, the slope surface is `bedTop + (|offset| - 1.5)`. Clear everything above it, and put a `grass_layer` on the slope surface.
- Embankment: fill with stone below `trackY - (|offset| - 1.5)`, with dirt on the outer block, and a `grass_layer` on top.
- Tunnel: stone brick lining on the walls (`|offset|` from 1.5 to 2.5) and the roof (`bedTop + 4`). A spruce log rib every 5 blocks of `s`. A hanging lantern every 10 blocks.
- Bridge: stone brick deck, a wall block at `|offset|` from 1.5 to 2.5, a lantern on the wall every 10 blocks. A pier every 12 blocks: stone bricks down to the ground. If the pier reaches `maxPierHeight`, it stops there, and the deck at that place gets stone brick stairs under it as an arch.
- Lining also replaces every block next to the clearance that is a gravity block or a fluid.
- Each block to remove goes through `terrain.removable(pos, block)`. The first block that is not removable sets `blockedAt`, and `stamp` returns no items.
- Order: by `s`; in a slice, clearing from top to bottom, then fill from bottom to top, then bed, then lining and decoration.

- [ ] **Step 1: Write the failing tests**

```java
@Test void atGradeGivesBallastBedWithTheRightLayers() { /* trackY 64.30: block y=64 is ballast_layer[layers=4] */ }
@Test void integerBedTopUsesAFullLayer() { }
@Test void tunnelHasLiningAndALanternEvery10Blocks() { }
@Test void bridgeHasAPierEvery12Blocks() { }
@Test void deepGapStopsThePierAndAddsAnArch() { /* ground 60 below, maxPierHeight 24: pier height 24, no BLOCKED */ }
@Test void gravelAboveTheClearanceIsLined() { }
@Test void waterBesideTheClearanceIsLined() { }
@Test void chestBlocksAndIsNotRemoved() { /* blockedAt == chest pos; items empty */ }
@Test void bedOnlyGivesOnlyRailBedBlocks() { }
@Test void clearingComesBeforeTheBedInASlice() { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*RailVoxelizerTest'`
- [ ] **Step 3: Write the voxelizer.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): voxelizer for cuttings, tunnels, embankments and bridges"`

### Task 5: World terrain and the removable tag

**Files:**
- Create: `rail/WorldRailTerrain.java`
- Create: `src/main/resources/data/civilizations/tags/block/rail_removable.json`
- Test: `src/gametest/java/io/github/suhass3106/civilizations/rail/WorldRailTerrainGameTest.java`

**Interfaces:**
- Produces: `WorldRailTerrain(ServerLevel level)` implements `RailTerrain`. `groundY` uses the same rule as `WorldTerrain.surfaceY`. `removable` is true when the block is in `civilizations:rail_removable`, or when it is in `#minecraft:planks`, `#minecraft:fences` or `#minecraft:rails` and `level.structureManager().getStructureWithPieceAt(pos, BuiltinStructures.MINESHAFT)` (and `MINESHAFT_MESA`) is valid. It is false inside a stronghold or an ancient city piece. `water` is true when the block at the ground is water.

Tag values: `#civilizations:natural_ground`, `#minecraft:base_stone_overworld`, `#minecraft:dirt`, `#minecraft:sand`, `minecraft:gravel`, `minecraft:clay`, `{"id": "#c:ores", "required": false}`, `#minecraft:logs`, `#minecraft:leaves`, `#minecraft:replaceable`, `#minecraft:flowers`, `minecraft:snow_block`, `#minecraft:ice`, `minecraft:dripstone_block`, `minecraft:pointed_dripstone`, `minecraft:calcite`, `minecraft:amethyst_block`, `minecraft:budding_amethyst`, `minecraft:amethyst_cluster`, `minecraft:small_amethyst_bud`, `minecraft:medium_amethyst_bud`, `minecraft:large_amethyst_bud`, `minecraft:smooth_basalt`, `minecraft:cobweb`, `minecraft:moss_block`, `minecraft:mud`, `#civilizations:rail_bed`.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void graniteAndTuffAreRemovable(GameTestHelper h) { }
@GameTest public void chestIsNotRemovable(GameTestHelper h) { }
@GameTest public void planksOutsideAMineshaftAreNotRemovable(GameTestHelper h) { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew runGameTest -PgameTestFilter=WorldRailTerrainGameTest`
- [ ] **Step 3: Write the terrain and the tag.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): world terrain view and removable blocks"`

### Task 6: Rail work queue and the shared budget

**Files:**
- Create: `construction/BlockApplier.java` (move `WorldExecutor.apply` and its helpers here, public)
- Create: `rail/RailWorkQueue.java`, `rail/Bucket.java`
- Modify: `construction/WorldExecutor.java`, `world/CivServer.java` (`railWorkQueue()`)
- Test: `src/test/java/io/github/suhass3106/civilizations/rail/RailWorkQueueTest.java`

**Interfaces:**
- Produces:
  - `record Bucket(int edgeId, int entry, double targetS, ChunkKey chunk, Deque<WorkItem> items, boolean repair)`.
  - `final class RailWorkQueue` with `boolean has(int edgeId, int entry)`, `void add(Bucket bucket)`, `int drain(Predicate<ChunkKey> loaded, int budget, Consumer<WorkItem> apply, BiConsumer<Integer, Integer> completed)`, `void clear()`. `drain` takes items only from buckets whose chunk is loaded, in the order the buckets were added. It calls `completed(edgeId, entry)` when a bucket becomes empty, and removes it. It returns the number of applied items.
  - `WorldExecutor.tick` passes the rest of `sharedBudget` to `civ.railWorkQueue().drain(...)` after the villages. The completion callback sets `edge.stampedTo.put(entry, targetS)` for a non-repair bucket, then `civ.markDirty()`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void unloadedBucketBlocksNothing() { /* bucket A unloaded, bucket B loaded: B drains */ }
@Test void drainUsesAtMostTheBudget() { }
@Test void completedFiresOnlyWhenTheBucketIsEmpty() { }
@Test void stampedToMovesOnlyWhenTheBucketIsEmpty() { /* half drained: no completion; queue cleared (restart): no completion */ }
@Test void oneBucketForEachEntry() { /* has(edge, entry) true after add */ }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*RailWorkQueueTest'`
- [ ] **Step 3: Write the queue, move `apply` to `BlockApplier`, and connect the budget.**
- [ ] **Step 4: Run all tests.** Run: `./gradlew test`, then `./gradlew runGameTest -PgameTestFilter=ExecutorGameTest` in the background. Expected: PASS. `ExecutorGameTest` proves the move of `apply` changed nothing.
- [ ] **Step 5: Commit** `git commit -am "feat(rail): rail work queue on the shared budget"`

### Task 7: Construction service: stamping, blocking, repair and retired throats

**Files:**
- Create: `rail/RailConstructionService.java`
- Modify: `CivilizationsMod.java`, `command/CivCommands.java` (`/civ rail resume <edgeId>`)
- Test: `src/gametest/java/io/github/suhass3106/civilizations/rail/RailConstructionGameTest.java`

**Interfaces:**
- Produces:
  - `static void RailConstructionService.register()`: `CHUNK_LOAD` adds the chunk key to a set and does nothing else. `END_SERVER_TICK` calls `tick`.
  - `static void tick(MinecraftServer server)`, for each edge sorted by id:
    1. For a `BUILDING` or `ACTIVE` edge (main or throat): for each entry where the chunk is loaded, `stampedTo < min(builtDistance, sMax)`, and no bucket is queued: call `RailVoxelizer.stamp` for `(stampedTo, min(builtDistance, sMax)]`. If `blockedAt` is set: status `BLOCKED`, store the position, notify the rulers with the position. Else add a bucket.
    2. For each chunk in the loaded set: for each entry of that chunk with `stampedTo >= sMax`, add a repair bucket from `bedOnly`. Then empty the set.
    3. For a `BLOCKED` edge: when the chunk of `blockedAt` is in the loaded set, or after `/civ rail resume`, check the block again. If it is now removable or gone, clear `blockedAt` and set `BUILDING`.
    4. For each edge in `retiredThroats`: add buckets from `removeBed` for its loaded entries. Remove it from the list when all its entries are done.
    5. A throat edge becomes `ACTIVE` when every entry has `stampedTo >= sMax`.
  - The service never loads a chunk. It checks `level.getChunkSource().getChunkNow(x, z) != null`.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void builtWindowIsStampedInALoadedChunk(GameTestHelper h) { /* short straight edge on flat ground: after 40 ticks bed blocks exist and stampedTo == built */ }
@GameTest public void loadedButFarChunkIsStamped(GameTestHelper h) { /* no player near: still stamped */ }
@GameTest public void finishedEntryIsNotVoxelizedAgain(GameTestHelper h) { /* after stampedTo == sMax, dig a block of the cutting slope, mark the chunk loaded: only bed items are queued */ }
@GameTest public void brokenBedIsRepaired(GameTestHelper h) { }
@GameTest public void chestGivesBlockedAndResumeWorksAfterItIsGone(GameTestHelper h) { }
@GameTest public void retiredThroatBedIsRemoved(GameTestHelper h) { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew runGameTest -PgameTestFilter=RailConstructionGameTest`
- [ ] **Step 3: Write the service and the command.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): stamp, block, repair and retire rail work"`

### Task 8: Builders at the frontier

**Files:**
- Create: `rail/RailBuilderDispatch.java`, `rail/RailCamps.java`
- Modify: `citizen/CitizenBodies.java` (`spot`, and discard a far rail builder body), `citizen/goal/StayInVillageGoal.java`, `rail/RailConstructionService.java`
- Test: `src/gametest/java/io/github/suhass3106/civilizations/rail/RailBuildersGameTest.java`

**Interfaces:**
- Produces:
  - `static BlockPos RailCamps.spot(ServerLevel level, RailEdge edge)`: `SpawnSpots.near` of `edge.spline().sampleAt(max(0, builtDistance - 8))`.
  - `CitizenBodies.spot` returns `RailCamps.spot` for a rail builder. A rail builder body farther than 64 blocks from its camp spot is discarded, so it appears at the camp after the respawn delay.
  - `StayInVillageGoal.canUse()` returns false for a rail builder.
  - `RailBuilderDispatch`: when a player is within `visibleRadius` of the frontier and the edge has rail builder bodies, the bucket of the frontier entry is applied through `NearWork` claims, the same way `BuilderDispatch.itemsToApply` works on `village.backlog`. Other buckets use the shared budget.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void railBuilderSpawnsAtTheCamp(GameTestHelper h) { }
@GameTest public void railBuilderIsNotPulledHome(GameTestHelper h) { }
@GameTest public void releasedBuilderComesHome(GameTestHelper h) { /* edge ACTIVE: body discarded, respawns near the village */ }
@GameTest public void nearFrontierItemsAreClaimedByBuilders(GameTestHelper h) { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew runGameTest -PgameTestFilter=RailBuildersGameTest`
- [ ] **Step 3: Write the camp, the body rules, the goal change and the dispatch.**
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Watch it in the game.** Order a line, stand at the frontier, and record that the builders dig and place blocks in order. Take a screenshot of a cutting, a tunnel mouth and a bridge pier.
- [ ] **Step 6: Commit** `git commit -am "feat(rail): rail builders work at the frontier"`

### Task 9: ADR

**Files:**
- Create: `docs/adr/0028-rail-work-is-stamped-per-chunk-entry.md`

- [ ] **Step 1: Write the ADR.** Context: lines are long, chunks unload, and the village backlog stops at its first unloaded item. Decision: a separate queue with one bucket for each chunk index entry, on the shared budget. `stampedTo` moves after the bucket is placed. The voxelizer never runs again on a finished entry. Repair places the bed only. Consequences: no lost track after a restart. A player change near a finished line stays.
- [ ] **Step 2: Commit** `git commit -m "docs(adr): rail work is stamped per chunk entry"`
