# Railways 2: Layer Blocks Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the mod's first custom blocks: three layer blocks with 16 heights of 1/16 block for the track bed.

**Architecture:** One `LayerBlock` class with an integer property `layers` (1 to 16). `CivBlocks` registers three instances. A generator in the test source set writes the blockstate and model files. A test fails when the committed files do not match the generator, the same method as `TemplateBaker` (ADR 0003).

**Tech Stack:** Java 25, Minecraft 26.2, Fabric API 0.161.1+26.2, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md` ("Layer blocks").

## Global Constraints

- No comments in Java files. The Checkstyle comment ratchet must not increase.
- Block ids: `civilizations:ballast_layer`, `civilizations:stone_brick_layer`, `civilizations:grass_layer`.
- Property `layers` goes from 1 to 16. Each layer is 1/16 of a block high.
- The collision shape is `box(0, 0, 0, 16, layers, 16)`. The visible shape is the same.
- The block does not fall. The block properties use `forceSolidOn()`. The block cannot hold water.
- `isValidSpawn` returns false.
- At 16 layers the block hides the faces of its neighbours. Below 16 it does not.
- The block has no item. Mining drops nothing.
- All three blocks are in the tag `civilizations:rail_bed`.
- The grass colour of `grass_layer` comes from the biome.

## Review Focus

1. Flowing water next to a 1-layer block must not remove it. Test: `LayerBlockGameTest.waterDoesNotWashAwayALayer`.
2. A mob must not spawn on a 16-layer block in the dark. Test: `LayerBlockGameTest.noSpawnOnAFullLayer`.
3. A 15-layer block must not hide the side face of its neighbour; a 16-layer block must. Test: `LayerBlockGameTest.onlyAFullLayerOccludes`.
4. A player who breaks a layer block gets no item. Test: `LayerBlockGameTest.breakingDropsNothing`.
5. A model file edited by hand must fail the build. Test: `LayerModelGeneratorTest.generatedFilesMatch`.

---

### Task 1: The block and its registration

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/block/LayerBlock.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/block/CivBlocks.java`
- Create: `src/main/resources/data/civilizations/tags/block/rail_bed.json`
- Modify: `src/main/java/io/github/suhass3106/civilizations/CivilizationsMod.java` (call `CivBlocks.register()` before `CivItems.register()`)
- Modify: `src/main/resources/assets/civilizations/lang/en_us.json`
- Test: `src/gametest/java/io/github/suhass3106/civilizations/block/LayerBlockGameTest.java`

**Interfaces:**
- Produces:
  - `public class LayerBlock extends Block` with `public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, 16)` and `public static String state(String blockId, int layers)`, which returns for example `"civilizations:ballast_layer[layers=7]"`.
  - `CivBlocks.BALLAST_LAYER`, `CivBlocks.STONE_BRICK_LAYER`, `CivBlocks.GRASS_LAYER` (`LayerBlock`) and `CivBlocks.register()`.
  - `CivBlocks.RAIL_BED` (`TagKey<Block>` for `civilizations:rail_bed`).

Block properties, after the pattern of `CivItems` (each `Properties` needs `.setId(key)`):

| Block | Base | Sound | Strength |
|---|---|---|---|
| ballast_layer | gravel | `SoundType.GRAVEL` | 0.6 |
| stone_brick_layer | stone bricks | `SoundType.STONE` | 1.5 |
| grass_layer | grass block | `SoundType.GRASS` | 0.6 |

All three use `.noLootTable()`, `.forceSolidOn()` and `.isValidSpawn((state, level, pos, type) -> false)`. Override `getShape` and `getCollisionShape` with one cached `VoxelShape` for each `layers` value. Override `useShapeForLightOcclusion` to return true. Do not register a `BlockItem`.

- [ ] **Step 1: Write the failing game tests**

```java
@GameTest public void shapeHeightFollowsLayers(GameTestHelper h) { /* place ballast_layer[layers=5]; assert collision shape max Y == 5/16 */ }
@GameTest public void waterDoesNotWashAwayALayer(GameTestHelper h) { /* stone floor, layer=1 at (1,1,1), water source at (0,1,1); runAfterDelay(40): block at (1,1,1) is still ballast_layer */ }
@GameTest public void noSpawnOnAFullLayer(GameTestHelper h) { /* layers=16; assert !state.isValidSpawn(level, pos, EntityType.ZOMBIE) */ }
@GameTest public void onlyAFullLayerOccludes(GameTestHelper h) { /* layers=15: Block.shouldRenderFace for neighbour side is true; layers=16: false */ }
@GameTest public void breakingDropsNothing(GameTestHelper h) { /* level.destroyBlock(pos, true); no ItemEntity in the test area after 5 ticks */ }
@GameTest public void layersAreInTheRailBedTag(GameTestHelper h) { /* all three default states are in CivBlocks.RAIL_BED */ }
```

- [ ] **Step 2: Run the game tests and see them fail**

Run: `./gradlew runGameTest -PgameTestFilter=LayerBlockGameTest`
Expected: FAIL, the classes do not compile.

- [ ] **Step 3: Write `LayerBlock`, `CivBlocks`, the tag and the lang names**

Lang: "Ballast Layer", "Stone Brick Layer", "Grass Layer".

- [ ] **Step 4: Run the game tests and see them pass**

Run: `./gradlew runGameTest -PgameTestFilter=LayerBlockGameTest`
Expected: PASS. If `waterDoesNotWashAwayALayer` fails, check that `forceSolidOn()` is in the properties of every block.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/io/github/suhass3106/civilizations/block src/main/resources/data/civilizations/tags/block/rail_bed.json src/gametest/java/io/github/suhass3106/civilizations/block
git commit -am "feat(blocks): layer blocks for the track bed"
```

### Task 2: Generated models and the grass tint

**Files:**
- Create: `src/test/java/io/github/suhass3106/civilizations/tools/LayerModelGenerator.java`
- Create: `src/test/java/io/github/suhass3106/civilizations/tools/LayerModelGeneratorTest.java`
- Create (generated): `src/main/resources/assets/civilizations/blockstates/<block>.json` (3 files), `src/main/resources/assets/civilizations/models/block/<block>_<n>.json` (48 files)
- Modify: `build.gradle` (task `generateLayerModels`, after the pattern of `bakeTemplates`)
- Modify: `src/client/java/io/github/suhass3106/civilizations/client/CivilizationsClient.java` (block colour for `GRASS_LAYER`)

**Interfaces:**
- Consumes: the block ids and the property name `layers` from Task 1.
- Produces: `LayerModelGenerator.main(String[] args)` with `args[0]` = the assets folder. `static Map<Path, String> files()` returns every file path and its exact text.

Model rules:
- `layers` from 1 to 15: one element from `[0, 0, 0]` to `[16, n, 16]`. Side faces use UV `[0, 16 - n, 16, 16]`. The down face has `cullface: down`. The side faces have a `cullface` only when `n == 16`.
- `layers` 16 uses the parent `minecraft:block/cube_bottom_top` (grass) or `minecraft:block/cube_all` (the others).
- Textures: ballast `minecraft:block/gravel`. Stone brick `minecraft:block/stone_bricks`. Grass: top `minecraft:block/grass_block_top` with `tintindex: 0`, sides `minecraft:block/dirt`, bottom `minecraft:block/dirt`.
- Blockstate: one variant for each `layers=n`, with model `civilizations:block/<block>_<n>`.
- The JSON uses two-space indent and a final new line, so the output is stable.

- [ ] **Step 1: Write the failing test**

```java
@Test void generatedFilesMatch() throws IOException {
	for (Map.Entry<Path, String> file : LayerModelGenerator.files().entrySet()) {
		assertEquals(file.getValue(), Files.readString(ASSETS.resolve(file.getKey())), file.getKey().toString());
	}
}
@Test void fiftyOneFiles() { assertEquals(51, LayerModelGenerator.files().size()); }
@Test void halfLayerIsEightHigh() { assertTrue(LayerModelGenerator.files().get(Path.of("models/block/ballast_layer_8.json")).contains("[16, 8, 16]")); }
```

- [ ] **Step 2: Run the test and see it fail**

Run: `./gradlew test --tests '*LayerModelGeneratorTest'`
Expected: FAIL.

- [ ] **Step 3: Write the generator and the Gradle task, then generate the files**

Run: `./gradlew generateLayerModels`

- [ ] **Step 4: Run the test and see it pass**

Run: `./gradlew test --tests '*LayerModelGeneratorTest'`
Expected: PASS.

- [ ] **Step 5: Add the grass tint**

In `CivilizationsClient`, register a block colour for `CivBlocks.GRASS_LAYER` that returns `BiomeColors.getAverageGrassColor(level, pos)`, or `GrassColor.getDefaultColor()` when the level is null.

- [ ] **Step 6: Look at the blocks in the game**

Run the client. Place each block with `/setblock ~ ~ ~ civilizations:grass_layer[layers=5]`. Confirm that the textures show, that the grass top has the biome colour, and that the side faces of a 5-layer block next to a full block show no holes. Take a screenshot as proof.

- [ ] **Step 7: Commit**

```bash
git add src/test/java/io/github/suhass3106/civilizations/tools src/main/resources/assets/civilizations/blockstates src/main/resources/assets/civilizations/models/block build.gradle
git commit -am "feat(blocks): generated layer models and grass tint"
```

### Task 3: ADR

**Files:**
- Create: `docs/adr/0026-layer-blocks-for-the-track-bed.md`

- [ ] **Step 1: Write the ADR**

Context: the client draws the rails along a curve. Full blocks and slabs leave steps of half a block under the rails. Decision: three layer blocks with 16 heights, `forceSolidOn()`, no item, generated models. A block with an angled top face is not selected, because it needs a custom model loader. Consequences: the step under the rails is at most 1/16 of a block. The models need a run of `generateLayerModels` after a change.

- [ ] **Step 2: Commit**

```bash
git add docs/adr/0026-layer-blocks-for-the-track-bed.md
git commit -m "docs(adr): layer blocks for the track bed"
```
