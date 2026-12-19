# Factions 1: Flat Ground Prototype Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The world generator makes a flat pad with smooth slopes at a given position, with no water, bare stone, caves or trees on it, and at an acceptable generation time.

**Architecture:** `GroundPad` (simulation core) is a pure function from a column to the wanted surface height. A wrapper around the vanilla `Beardifier` adds that height to the terrain density of each block. Mixins correct the preliminary surface height, carvers and features. A check run on a real dedicated server measures the result, because the game test world is flat and cannot test terrain.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2 (Mojang names), Mixin, JUnit 6, Gradle.

**Spec:** `docs/superpowers/specs/2026-12-19-factions-territory-design.md`, section 5.3. Background: `docs/terrain_generation_modding.md`.

## Global Constraints

- All shared rules in `2026-12-19-factions-00-progress.md` apply.
- No Lithostitched, no custom world preset, no replacement of `noise_settings/overworld.json`.
- The change applies only to the overworld with a `NoiseBasedChunkGenerator`. All other worlds generate as vanilla.
- The height difference on a pad is at most 3 blocks. This plan uses one height for each pad, so the difference is 0.
- The mean chunk generation time in an area with pads increases by at most 25 percent against the same area without pads.

## Review Focus

1. **A pad cuts deep into a mountain.** Expected: grass on the pad, no water and no bare stone. Test: `padInAMountainHasGrassAndNoWater` (Task 4).
2. **A pad lies partly in a river or a lake.** Expected: dry ground on the pad, and natural water outside the slope. Test: `padAtARiverIsDry` (Task 4).
3. **A cave or a ravine goes under the pad.** Expected: solid ground for 12 blocks below the surface. Test: `noCaveNearTheSurface` (Task 4).
4. **Two pads are near each other, so their slopes overlap.** Expected: no wall between them. Test: `overlappingSlopesUseTheNearestPad` (Task 1).
5. **The world is superflat, or the dimension is the Nether.** Expected: no change and no crash. Test: `noPlanOutsideANoiseOverworld` (Task 2).

---

### Task 1: The shape of a pad

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/world/GroundPad.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/world/GroundShape.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/world/GroundShapeTest.java`

**Interfaces:**
- Produces:
  - `record GroundPad(int centreX, int centreZ, int halfX, int halfZ, int surfaceY)`. `surfaceY` is the top solid block. `double distance(int x, int z)` is 0 inside the rectangle, and the Euclidean distance to its edge outside.
  - `final class GroundShape` with constructor `GroundShape(List<GroundPad> pads, IntBinaryOperator naturalY)`.
  - `record Column(double surfaceY, double weight)`; `Optional<Column> GroundShape.at(int x, int z)`. Empty where no pad has an effect.
  - `static double GroundShape.density(Column column, int y)`: the value to add to the vanilla density.
  - Constants `MIN_SLOPE = 8`, `MAX_SLOPE = 64`, `SOLID_DEPTH = 12`, `STRENGTH = 4.0`.

The slope width is `clamp(2 * |pad.surfaceY - naturalY|, 8, 64)`. With `t = distance / width` and `s = t * t * (3 - 2 * t)`, the surface is `pad.surfaceY + (naturalY - pad.surfaceY) * s` and the weight is `1 - s`. The column is empty for `t >= 1`. If more than one pad reaches a column, use the pad with the smallest `t`; on a tie, the first in the list.

`density`: above the surface (`y > surfaceY`), `-STRENGTH * weight * min(1, y - surfaceY)`. From `surfaceY` down to `surfaceY - 12`, `STRENGTH * weight`. Lower than that, 0. So deep caves stay.

- [ ] **Step 1: Write the failing tests**

```java
private static final GroundPad PAD = new GroundPad(0, 0, 40, 40, 70);

@Test
void padIsFlat() {
	GroundShape shape = new GroundShape(List.of(PAD), (x, z) -> 100);
	for (int x = -40; x <= 40; x += 5) {
		assertEquals(new GroundShape.Column(70, 1), shape.at(x, 40).orElseThrow());
	}
}

@Test
void slopeWidthGrowsWithTheHeightDifference() {
	assertTrue(new GroundShape(List.of(PAD), (x, z) -> 72).at(40 + 8, 0).isEmpty());
	assertTrue(new GroundShape(List.of(PAD), (x, z) -> 90).at(40 + 39, 0).isPresent());
	assertTrue(new GroundShape(List.of(PAD), (x, z) -> 90).at(40 + 40, 0).isEmpty());
	assertTrue(new GroundShape(List.of(PAD), (x, z) -> 200).at(40 + 64, 0).isEmpty());
}

@Test
void slopeNeverSteps() {
	GroundShape shape = new GroundShape(List.of(PAD), (x, z) -> 100);
	double last = 70;
	for (int x = 41; x < 100; x++) {
		double next = shape.at(x, 0).orElseThrow().surfaceY();
		assertTrue(next >= last && next - last <= 1.0);
		last = next;
	}
}

@Test
void overlappingSlopesUseTheNearestPad() {
	GroundShape shape = new GroundShape(List.of(PAD, new GroundPad(120, 0, 40, 40, 70)), (x, z) -> 110);
	assertEquals(shape.at(50, 0), new GroundShape(List.of(PAD), (x, z) -> 110).at(50, 0));
	assertEquals(shape.at(59, 0).orElseThrow().surfaceY(), shape.at(61, 0).orElseThrow().surfaceY(), 1e-9);
}

@Test
void densityIsSolidBelowAndAirAbove() {
	GroundShape.Column full = new GroundShape.Column(70, 1);
	assertEquals(4.0, GroundShape.density(full, 70));
	assertEquals(4.0, GroundShape.density(full, 58));
	assertEquals(0.0, GroundShape.density(full, 57));
	assertEquals(-4.0, GroundShape.density(full, 71));
}
```

- [ ] **Step 2: Run** `./gradlew.bat test --tests '*GroundShapeTest'`. Expected: compile failure, `GroundPad` is missing.
- [ ] **Step 3: Implement `GroundPad` and `GroundShape`** as above.
- [ ] **Step 4: Run the test again.** Expected: PASS. `CoreIsolationTest` also passes.
- [ ] **Step 5: Commit** `feat(world): shape of a flat pad with slopes`.

### Task 2: Connect the shape to the noise step

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/worldgen/GroundPlan.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/worldgen/PlannedLevel.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/worldgen/ShapedBeardifier.java`
- Create: `src/main/java/io/github/suhass3106/civilizations/mixin/ChunkMapMixin.java`, `RandomStateMixin.java`, `NoiseBasedChunkGeneratorMixin.java`, `NoiseChunkMixin.java`
- Modify: `src/main/resources/civilizations.mixins.json`
- Test: `src/gametest/java/io/github/suhass3106/civilizations/worldgen/GroundPlanGameTest.java`, and its entry in `src/gametest/resources/fabric.mod.json`

**Interfaces:**
- Consumes: `GroundShape` (Task 1).
- Produces:
  - `interface GroundPlan { List<GroundPad> padsNear(ChunkPos chunk); }` returns all pads with an effect in the chunk. `GroundPlan.NONE` returns an empty list.
  - `final class PlannedLevel`: the plan state of one overworld. `static Optional<PlannedLevel> of(RandomState state)`, `GroundPlan ground()`, `GroundShape shape(ChunkPos chunk)` (cached, at most 4,096 chunks, safe for more than one thread), `int naturalY(int x, int z)`.
  - `interface PlannedRandomState { PlannedLevel civ$planned(); void civ$plan(PlannedLevel planned); }`, added to `RandomState` by the mixin.

How it works:

- `ChunkMapMixin` runs at the end of the `ChunkMap` constructor. If the level is the overworld and the generator is a `NoiseBasedChunkGenerator`, it makes a `PlannedLevel` and attaches it to the `RandomState`. This is earlier than the spawn search, so the first chunks are correct. Do not use `CivServer`: it starts later.
- `naturalY` uses `ChunkGenerator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, randomState) - 1`. That method uses the vanilla beard marker, so it does not see the pads and there is no recursion. Sample it on an 8-block grid and interpolate linearly. Keep the grid values in a cache.
- `NoiseBasedChunkGeneratorMixin` wraps the value of `Beardifier.forStructuresInChunk` in `createNoiseChunk` with `ShapedBeardifier`, only if the chunk has pads.
- `ShapedBeardifier implements DensityFunctions.BeardifierOrMarker` holds the vanilla one and the `GroundShape`. `compute` returns vanilla plus `GroundShape.density`. Compute the `Column` one time for each `(x, z)`. `minValue` and `maxValue` include plus and minus `STRENGTH`.
- `NoiseChunkMixin` changes `preliminarySurfaceLevel(int, int)`: in a column with a shape, return the shaped surface, rounded down. Aquifers and surface rules use this value. Without this change, a cut in a mountain has water in it and has stone in place of grass.

For the prototype, `GroundPlan` comes from the system property `civilizations.testPads`, with entries `x,z,halfX,halfZ,y` separated by `;`. Plan 3 replaces the property.

- [ ] **Step 1: Write the failing game test** `noPlanOutsideANoiseOverworld`: in the game test world (superflat), `PlannedLevel.of(level.getChunkSource().randomState())` is empty.
- [ ] **Step 2: Run** `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:ground_plan*"`. Expected: compile failure.
- [ ] **Step 3: Implement the classes and mixins.**
- [ ] **Step 4: Run the game test and `./gradlew.bat build`.** Expected: PASS.
- [ ] **Step 5: Commit** `feat(worldgen): shape the terrain density from ground pads`.

### Task 3: Keep carvers and features off the pad

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/mixin/ConfiguredFeatureMixin.java`, `ChunkGeneratorMixin.java`
- Modify: `NoiseBasedChunkGeneratorMixin.java`, `civilizations.mixins.json`

**Interfaces:**
- Consumes: `PlannedLevel` (Task 2).
- Produces: `boolean PlannedLevel.keepsFree(int x, int y, int z)`. In this plan it is true on a pad with a margin of 3 blocks, for `y >= surfaceY - 4`. Plan 3 makes it smaller: only streets and plots.

- [ ] **Step 1: Carvers.** Cancel `applyCarvers` at its start for a chunk that touches a pad (not the slope).
- [ ] **Step 2: Features.** In `ConfiguredFeature.place`, return `false` if `keepsFree` is true for the position. The position there is the real place of the tree, not the chunk corner. Underground ores stay, because their `y` is lower.
- [ ] **Step 3: Structures.** In `ChunkGenerator.tryGenerateStructure`, cancel a structure with step `SURFACE_STRUCTURES` if its chunk is within 10 chunks of a pad centre.
- [ ] **Step 4: Run `./gradlew.bat build`.** Expected: PASS. Task 4 tests the behaviour.
- [ ] **Step 5: Commit** `feat(worldgen): no carvers, trees or structures on a pad`.

### Task 4: Check on a real world

**Files:**
- Create: `src/gametest/java/io/github/suhass3106/civilizations/worldgen/WorldgenCheck.java`
- Create: `src/gametest/java/io/github/suhass3106/civilizations/worldgen/PadChecks.java`
- Modify: `build.gradle` (task `runWorldgenCheck`), `src/gametest/resources/fabric.mod.json` (a `main` entrypoint for `WorldgenCheck`), `docs/testing.md`

**Interfaces:**
- Produces: `./gradlew.bat runWorldgenCheck -Pseed=<long>`. It starts a dedicated server with the `gametest` source set in `build/run/worldgenCheck`, with `level-type=minecraft:normal`, the seed and an empty world folder. `WorldgenCheck` runs only with the system property `civilizations.worldgenCheck=true`. When the server starts, it runs all registered checks, writes `build/worldgen-check/<seed>.txt`, and stops the server. The Gradle task fails if a line starts with `FAIL`.
- Produces: `WorldgenCheck.register(String name, Consumer<CheckContext> check)`. `CheckContext` gives `ServerLevel level()`, `void generate(int x, int z, int radius)`, `void fail(String text)` and `void note(String text)`.

The checks find their own sites. Sample `naturalY` and biomes in a spiral around the origin, then generate the chunks. Use seeds `1`, `2` and `3`.

- [ ] **Step 1: Write the checks in `PadChecks`:**
  - `padIsFlat`: the top solid block is at `surfaceY` in each pad column.
  - `padInAMountainHasGrassAndNoWater`: a pad 30 or more blocks lower than its natural centre height has no fluid from `surfaceY` to `surfaceY + 8`, and its top block is in the tag `civilizations:natural_ground` and is not stone.
  - `padAtARiverIsDry`: a pad with a river biome in its area has no fluid on it.
  - `noCaveNearTheSurface`: no air and no fluid from `surfaceY - 10` to `surfaceY - 1`.
  - `noTreeOnThePad`: no log and no leaves above a pad column.
  - `generationTime`: the mean time for 400 chunks with pads and for 400 similar chunks without pads. Write both as notes. Fail if the increase is more than 25 percent.
- [ ] **Step 2: Run the three seeds before you connect the test pads.** Expected: FAIL on `padIsFlat`. This proves that the check works.
- [ ] **Step 3: Connect the pads and run the seeds again.** Correct Tasks 2 and 3 until all checks pass.
- [ ] **Step 4: Look at it in the game.** Make one pad in hills, one at a river and one in a mountain. Put three screenshots in `docs/design/`. Ask the author to approve the look of the slopes.
- [ ] **Step 5: Commit** `test(worldgen): check flat pads in a real world`.

### Task 5: Decision

- [ ] **Step 1: Write `docs/adr/0039-ground-pads-in-the-density-step.md`.** Context: the vanilla beard reaches 12 blocks. Decision: the density step, the preliminary surface, and no carvers or trees. Consequences: the measured times, and the mixins to check after a game update.
- [ ] **Step 2: If a check cannot pass, stop.** Use the alternative in the spec (block levelling after the noise step), write that in the ADR, and tell the author before plan 3 starts. `GroundShape` stays the same for the two methods.
- [ ] **Step 3: Update the progress file and commit** `docs: record the flat ground decision`.
