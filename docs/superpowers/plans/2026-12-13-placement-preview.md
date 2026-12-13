# Placement Preview, Two-Way Rotation and Stair Entrance Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The placement ghost shows the real building, the entrance is a real stair block that the author marks in the model file, and the player can turn the building both ways.

**Architecture:** The model baker accepts `@entrance` after a block state and writes that block with entrance metadata in its NBT. The loader reads the metadata and keeps the block. A pure helper gives the outward direction of the entrance. The client ghost builds a see-through block-model mesh once for each rotation and draws the entrance outline and an arrow.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2 render submit API, JUnit 5, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-13-placement-preview-design.md`

## Global Constraints

- No comments in code (`CLAUDE.md`). The comment ratchet in `config/checkstyle/comment-baseline.txt` must not go up.
- The old form `key E @entrance` stays valid.
- Exactly one entrance cell in each model.
- The entrance must be on the outer edge of the footprint.
- The road rule does not change (`RoadNetwork.touches`).
- Do not build the ghost mesh again on each frame. Build it once for each start payload and rotation.
- Ghost tint: green valid, red invalid, amber armed for demolition, grey pending (keep the existing `GREEN`, `RED`, `AMBER`, `PENDING` values in `GhostRenderer`).
- Rotation is a value from 0 to 3. Clockwise is `(r + 1) % 4`. Counter-clockwise is `(r + 3) % 4`.
- Documents in ASD-STE100 style.

## Review Focus

1. A model where the entrance key marks a block in a corner cell, with two neighbours outside the footprint. The arrow must point in one stable direction, not flicker. Test: `outwardPicksFirstOutsideSideInFixedOrder` (Task 3).
2. A model that uses the old form `key E @entrance` (house, storehouse, wheat field). It must still bake and load, with the entrance as air. Test: `oldEntranceFormStillBakesAsMarker` (Task 1) and the game test in Task 2.
3. Entrance key on a cell inside the building (not on the edge). The baker must refuse it with the file and line. Test: `rejectsEntranceInsideFootprint` (Task 1).
4. The template has blocks with no visible model (door upper half, air-like states). The ghost must skip them and not crash. Covered by the manual check in Task 5, step 6 (place the town hall, which has doors).
5. The player holds Shift and presses R several times in one tick. Each press turns once counter-clockwise. Test: `counterClockwiseFromZeroIsThree` and `fourTurnsReturnToStart` (Task 4).

---

### Task 1: Baker accepts `@entrance` after a block state

**Files:**
- Modify: `src/test/java/io/github/suhass3106/civilizations/tools/TemplateBaker.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/tools/TemplateBakerTest.java`

**Interfaces:**
- Produces: a baked block entry for a marked real block has `"state"` = the real block's palette index and `"nbt"` = `{metadata: "entrance"}` (no `id`, no `mode`). The old form keeps the current structure-block entry with `id`, `mode`, `metadata`.
- Produces: `TemplateBaker.ENTRANCE_KEY` stays `"@entrance"`. A key value is a marked block when it ends with `" @entrance"`; the block state is the text before it, trimmed.

- [ ] **Step 1: Write the failing tests**

```java
@Test
void bakesEntranceOnRealBlock() {
	CompoundTag baked = TemplateBaker.bake("ok.txt", List.of(
		"size 3 1 1",
		"key # minecraft:stone",
		"key S minecraft:oak_stairs[facing=north,half=bottom] @entrance",
		"layer 0",
		"S##"));
	ListTag blocks = baked.getListOrEmpty("blocks");
	CompoundTag entrance = blocks.getCompoundOrEmpty(0);
	String name = baked.getListOrEmpty("palette")
		.getCompoundOrEmpty(entrance.getIntOr("state", -1)).getStringOr("Name", "");
	assertEquals("minecraft:oak_stairs", name);
	assertEquals("entrance", entrance.getCompoundOrEmpty("nbt").getStringOr("metadata", ""));
	assertEquals(3, blocks.size());
}

@Test
void oldEntranceFormStillBakesAsMarker() {
	CompoundTag baked = TemplateBaker.bake("ok.txt", source("E##"));
	CompoundTag entrance = baked.getListOrEmpty("blocks").getCompoundOrEmpty(0);
	assertEquals("minecraft:structure_block", entrance.getCompoundOrEmpty("nbt").getStringOr("id", ""));
}

@Test
void rejectsEntranceInsideFootprint() {
	IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> TemplateBaker.bake("bad.txt",
		List.of("size 3 1 3", "key # minecraft:stone", "key E @entrance", "layer 0", "###", "#E#", "###")));
	assertTrue(e.getMessage().startsWith("bad.txt:"), e.getMessage());
	assertTrue(e.getMessage().contains("outer edge"), e.getMessage());
}
```

The line number in the edge error is the line of the entrance row.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew test --tests "*TemplateBakerTest"`
Expected: the three new tests FAIL. `rejectsEntranceInsideFootprint` fails because no error is thrown.

- [ ] **Step 3: Implement in `TemplateBaker.bake` and `assemble`**

Parse a key value that ends with `" @entrance"` as a marked block. Store the real state in the palette. Mark the entry so `assemble` writes `nbt {metadata: "entrance"}`. Keep the line number of the entrance row.

Edge rule, checked after all layers are read: a column `(x, z)` is filled when any layer has a non-entrance-marker block or a marked block in it. The entrance is on the outer edge when one of `(x±1, z)`, `(x, z±1)` is outside `0..size[0]-1` / `0..size[2]-1` or is not filled. Else throw `error(file, entranceLine, "the entrance must be on the outer edge of the building")`.

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew test --tests "*TemplateBakerTest"`
Expected: all PASS except `bakedFilesMatchSources`, which may fail until Task 2 step 5 bakes again. If a shipped model fails the edge rule, report it; do not change the rule.

- [ ] **Step 5: Commit**

```bash
git add -- src/test/java/io/github/suhass3106/civilizations/tools/TemplateBaker.java src/test/java/io/github/suhass3106/civilizations/tools/TemplateBakerTest.java
git commit -m "feat(templates): entrance key can mark a real block, entrance must be on the edge"
```

### Task 2: Loader keeps the marked block; move entrances onto the stairs

**Files:**
- Modify: `src/main/java/io/github/suhass3106/civilizations/construction/TemplateLoader.java`
- Modify: `src/main/templates/town_hall/level_{1..5}.txt`, `src/main/templates/warehouse/level_{1..5}.txt`, `src/main/templates/train_station/level_{1..5}.txt`
- Modify: baked files under `src/main/resources/data/civilizations/structure/` (output of `./gradlew bakeTemplates`)
- Test: `src/gametest/java/io/github/suhass3106/civilizations/construction/TemplateGameTest.java`

**Interfaces:**
- Consumes: the baked entry format from Task 1.
- Produces: `Template.entrance()` is the marked block position. `Template.blocks()` contains that position with the real block state when the new form is used, and does not contain it for the old form.

- [ ] **Step 1: Change the game tests**

In `allSliceTemplatesLoad`, delete the assertion `"entrance is air"`. Keep the layer-1 and on-edge assertions. Add the warehouse and train station level 1 ids to `SLICE_TEMPLATES`. Add:

```java
@GameTest(setupTicks = 0)
public void stairEntrancesAreStairs(GameTestHelper context) {
	for (String building : List.of("town_hall", "warehouse", "train_station")) {
		for (int level = 1; level <= 5; level++) {
			String id = "civilizations:" + building + "/level_" + level;
			Template template = load(context, id, 0);
			context.assertTrue(template.blocks().getOrDefault(template.entrance(), "").contains("_stairs"),
				id + " entrance is a stair");
		}
	}
	context.succeed();
}

@GameTest(setupTicks = 0)
public void oldEntranceFormIsAir(GameTestHelper context) {
	Template house = load(context, "civilizations:house/level_1", 0);
	context.assertValueEqual(house.blocks().containsKey(house.entrance()), false, "house entrance is air");
	context.succeed();
}
```

Extend `level2ContainsLevel1ForEveryRotation` to compare level 1 and level 2 entrances of the warehouse and train station too.

- [ ] **Step 2: Run the game tests and make sure the new ones fail**

Run: `./gradlew runGametest`
Expected: `stairEntrancesAreStairs` FAILS (entrance is in the corner and is air).

- [ ] **Step 3: Change `TemplateLoader.convert`**

A block whose `nbt.metadata` is `"entrance"` and whose state is not a structure block is an entrance and also a placed block. The structure-block marker stays an entrance only.

- [ ] **Step 4: Move the entrances in the 15 model files**

In each file: delete the `@entrance` key line and the `!` in the corner. Add a new key for the middle front stair with the same block state plus ` @entrance`, and put that character on the middle stair. Positions for level 1: town hall layer 1 row 11 column 6 (`'`), warehouse layer 1 row 10 column 5 (`6`), train station layer 1 row 12 column 8 (`&`). For levels 2 to 5, use the stair at the same position when it is there; when the front stairs moved, use the middle front stair and report it. All levels of one building must give the same entrance, or `level2ContainsLevel1ForEveryRotation` fails.

- [ ] **Step 5: Bake and run all tests**

Run: `./gradlew bakeTemplates test runGametest`
Expected: all PASS, including `bakedFilesMatchSources`, `stairEntrancesAreStairs`, `oldEntranceFormIsAir`.

- [ ] **Step 6: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/construction/TemplateLoader.java src/main/templates src/main/resources/data/civilizations/structure src/gametest/java/io/github/suhass3106/civilizations/construction/TemplateGameTest.java
git commit -m "feat(templates): entrances of town hall, warehouse and train station are their front stairs"
```

### Task 3: Outward direction of the entrance

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/placement/EntranceSide.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/placement/EntranceSideTest.java`

**Interfaces:**
- Produces: `public static Optional<Pos> EntranceSide.outward(Set<Pos> footprint, Pos entrance)` returns a unit step `(dx, 0, dz)` to the first horizontal neighbour column outside `footprint`, checked in the order north `(0,0,-1)`, east `(1,0,0)`, south `(0,0,1)`, west `(-1,0,0)`. Empty when no neighbour is outside. `footprint` holds columns with `y = 0`.

- [ ] **Step 1: Write the failing tests**

```java
private static Set<Pos> square(int size) {
	Set<Pos> out = new HashSet<>();
	for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) out.add(new Pos(x, 0, z));
	return out;
}

@Test
void southEdgePointsSouth() {
	assertEquals(Optional.of(new Pos(0, 0, 1)), EntranceSide.outward(square(3), new Pos(1, 1, 2)));
}

@Test
void outwardPicksFirstOutsideSideInFixedOrder() {
	assertEquals(Optional.of(new Pos(0, 0, -1)), EntranceSide.outward(square(3), new Pos(0, 1, 0)));
}

@Test
void insideHasNoOutward() {
	assertEquals(Optional.empty(), EntranceSide.outward(square(3), new Pos(1, 1, 1)));
}
```

- [ ] **Step 2: Run and make sure they fail**

Run: `./gradlew test --tests "*EntranceSideTest"`
Expected: FAIL, class not found.

- [ ] **Step 3: Implement `EntranceSide.outward`**

- [ ] **Step 4: Run and make sure they pass**

Run: `./gradlew test --tests "*EntranceSideTest"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/sim/placement/EntranceSide.java src/test/java/io/github/suhass3106/civilizations/sim/placement/EntranceSideTest.java
git commit -m "feat(placement): outward side of the entrance"
```

### Task 4: Two-way rotation

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/placement/Turn.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/placement/TurnTest.java`
- Modify: `src/client/java/io/github/suhass3106/civilizations/client/placement/PlacementSession.java`
- Modify: `src/client/java/io/github/suhass3106/civilizations/client/placement/PlacementHud.java`
- Modify: `src/main/resources/assets/civilizations/lang/en_us.json`

**Interfaces:**
- Produces: `public static int Turn.apply(int rotation, boolean counterClockwise)`.
- Decision: one key mapping (R). Shift held while R is pressed turns counter-clockwise. Do not add a second key mapping.

- [ ] **Step 1: Write the failing tests**

```java
@Test
void clockwiseFromThreeIsZero() {
	assertEquals(0, Turn.apply(3, false));
}

@Test
void counterClockwiseFromZeroIsThree() {
	assertEquals(3, Turn.apply(0, true));
}

@Test
void fourTurnsReturnToStart() {
	int r = 2;
	for (int i = 0; i < 4; i++) r = Turn.apply(r, true);
	assertEquals(2, r);
}
```

- [ ] **Step 2: Run and make sure they fail**

Run: `./gradlew test --tests "*TurnTest"`
Expected: FAIL, class not found.

- [ ] **Step 3: Implement `Turn.apply`. In `PlacementSession.tick`, replace `rotation = (rotation + 1) % 4` with `rotation = Turn.apply(rotation, shiftDown(minecraft))`**

`shiftDown` reads left or right Shift from the client window input (use the shift check that this Minecraft version gives on `Minecraft` or `InputConstants.isKeyDown`; find it in the generated sources).

- [ ] **Step 4: Change the HUD key line**

Change `civilizations.placement.keys` to `"%s rotate (Shift+%s back) · %s confirm · %s cancel"` and pass the rotate key name twice in `PlacementHud`.

- [ ] **Step 5: Run all unit tests**

Run: `./gradlew test`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/placement/Turn.java src/test/java/io/github/suhass3106/civilizations/placement/TurnTest.java src/client/java/io/github/suhass3106/civilizations/client/placement/PlacementSession.java src/client/java/io/github/suhass3106/civilizations/client/placement/PlacementHud.java src/main/resources/assets/civilizations/lang/en_us.json
git commit -m "feat(placement): Shift+R turns the building counter-clockwise"
```

### Task 5: Ghost shows the real blocks and the entrance arrow

**Files:**
- Modify: `src/client/java/io/github/suhass3106/civilizations/client/placement/GhostRenderer.java`
- Possibly create: `src/client/java/io/github/suhass3106/civilizations/client/placement/GhostMesh.java` (the cached mesh, built from the start payload and rotation)
- Modify: `docs/issues.md` (close the ghost render issue)
- Create, if the cause is not obvious from the code: `docs/adr/0026-ghost-render-type.md`

**Interfaces:**
- Consumes: `EntranceSide.outward` (Task 3), `TemplateTransform.rotate(BlockState, int)`, `TemplateTransform.footprint`.

This task has no automated test. The game tests cannot see rendering. Proof is screenshots from a running client.

- [ ] **Step 1: Find why the current face shell does not show**

Start the client with the run skill. Place a house. Confirm that only the entrance box and the dashed rectangle show. Test these causes one at a time, and stop at the first that makes the shell show:
1. `RenderTypes.debugQuads()` is not drawn in the `COLLECT_SUBMITS` phase in 26.2 (try a different translucent position-colour render type).
2. The quads have back-face culling and the winding is inverted for the faces the camera sees.
3. The mesh is empty because `start.blocks()` is empty on the client (log the size once).

Write the cause in the commit message. If the cause needs a render type choice that is not obvious, write ADR 0026.

- [ ] **Step 2: Build the block-model mesh once for each start payload and rotation**

For each `TemplateBlock`, get the state with `Block.stateById`, turn it with `TemplateTransform.rotate(state, rotation)`, and get the block model from the client block model manager. Collect its quads at the turned block position, with neighbour-face culling against the other template blocks. Store position, UV and normal in a cached array. Skip states with no model or no quads. Find the exact 26.2 names in the generated sources (`./gradlew genSources`).

- [ ] **Step 3: Draw the mesh**

Submit the cached mesh in one custom-geometry call with a translucent block-atlas render type. Vertex colour is the tint (existing `GREEN`, `RED`, `AMBER`, `PENDING`). If no translucent block-atlas render type can take a vertex colour in 26.2, use the spec fallback: draw block edges as lines in the tint colour, and record the choice in ADR 0026.

- [ ] **Step 4: Draw the entrance**

Keep the entrance box in its verdict colour. Add an arrow of lines on the ground (y = `GROUND_OFFSET`) in the column in front of the entrance, in the direction of `EntranceSide.outward(footprint, entrance)`. No arrow when the result is empty.

- [ ] **Step 5: Close the issue**

Delete the "Ghost render" item in `docs/issues.md`.

- [ ] **Step 6: Check in the game**

Start the client. Place a house, a town hall and a train station. For each: turn with R and Shift+R, and take a screenshot. Expected: the real blocks show see-through and tinted; the town hall doors do not crash the ghost; the entrance box is on the middle front stair; the arrow points away from the building; the frame rate does not drop by a visible amount.

- [ ] **Step 7: Run all tests and commit**

Run: `./gradlew check runGametest`
Expected: PASS, comment ratchet unchanged.

```bash
git add -- src/client/java/io/github/suhass3106/civilizations/client/placement docs/issues.md docs/adr
git commit -m "feat(placement): ghost shows the real blocks and an entrance arrow"
```
