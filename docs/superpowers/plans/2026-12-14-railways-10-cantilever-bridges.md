# Railways 10: Cantilever Bridge Blocks Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The voxelizer builds a 7-block-wide cantilever bridge on each `CANTILEVER` span: abutments, piers, a haunch, a truss, portal beams and hanging lanterns. A protected block near a truss does not stop the line.

**Architecture:** `CantileverBridge` is a pure function. It gets a span, a column position `(u, w)` and the heights of that column, and returns the blocks of that column. `RailVoxelizer.Plan` asks it for every column inside the core of a `CANTILEVER` span and places the pieces with the existing stages, plus a new last stage, `HANGING`. Decoration pieces go through a separate place path that never sets `blockedAt`.

**Tech Stack:** Java 25, JUnit 6, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-14-rail-bridges-design.md`. This plan needs plan 9 (`BridgeSpan`, `RailEdge.bridges`).

## Global Constraints

- No comments in Java files. `sim/` has no Minecraft imports. Indent with tabs.
- Never load or force chunks.
- W = `BridgeSpan.HALF_WIDTH` = 3. The deck is `|w| <= 1`. The truss is at `|w| == 3`. The margin `M = W + 1 = 4` blocks at each end of a span is land, built as normal track.
- Constants in `CantileverBridge`: `PIER_SPACING = 28`, `PEAK_AT_PIER = 10`, `PEAK_AT_ABUTMENT = 6`, `POST_EVERY = 4`, `HAUNCH_DEPTH = 4`.
- Reuse `RailVoxelizer.CLEARANCE` (4), `BRICKS`, `WALL`, `ARCH` and `HANGING_LANTERN`. Do not add a second clearance value.
- The shape comes only from `sStart`, `sEnd` and these constants.
- Docs in ASD-STE100. No attribution lines in commits. Branch `rail-bridges`, worktree `E:/civ-wt-rail-bridges`.

## Review Focus

1. A span that crosses a chunk border must give the same piers and truss on both sides. Test: `RailVoxelizerTest.cantileverMatchesAcrossAChunkBorder` (Task 4).
2. A low deck over water must not put a haunch into the water. Test: `CantileverBridgeTest.haunchStaysAboveTheFloor` (Task 3).
3. A chest under a truss post must not block the line, and the chest must not be replaced. Test: `RailVoxelizerTest.chestUnderTheTrussDoesNotBlock` (Task 4).
4. A chest on the deck line must still block the line. Test: `RailVoxelizerTest.chestOnTheDeckStillBlocks` (Task 4).
5. A hanging lantern must be placed after the block it hangs from, in tunnels and on bridges. Tests: `RailVoxelizerTest.tunnelLanternComesAfterTheRoof` (Task 1) and `RailVoxelizerTest.bridgeLanternComesAfterThePortalBeam` (Task 4).

---

### Task 1: Hanging stage

**Files:**
- Modify: `sim/rail/build/RailVoxelizer.java`
- Test: `RailVoxelizerTest`

**Interfaces:**
- Produces: `Stage.HANGING`, after `DECO`. The tunnel lantern is placed in this stage.

- [ ] **Step 1: Write the failing test**

`tunnelLanternComesAfterTheRoof`: stamp `alongX(64)` over `FakeRailTerrain.flat(71)`. Find the index of the `HANGING_LANTERN` place item and the index of the `BRICKS` place item one block above it. Assert that the lantern index is larger.

- [ ] **Step 2: Run the test and make sure it fails**

Run: `./gradlew.bat test --tests "*RailVoxelizerTest" -q`
Expected: FAIL. The lantern comes first because `DECO` is sorted by `y` going up.

- [ ] **Step 3: Add `HANGING` to `Stage` and place the tunnel lantern in it**

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew.bat test --tests "*RailVoxelizerTest" -q`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "fix(rail): hanging lanterns are placed after the block above them"
```

---

### Task 2: Wide columns inside a span

**Files:**
- Modify: `sim/rail/build/RailColumns.java`, `sim/rail/build/RailVoxelizer.java` (the two calls of `RailColumns.of`)
- Test: `RailColumnsTest`

**Interfaces:**
- Consumes: `BridgeSpan` (plan 9).
- Produces:
  - `public static List<Column> of(RailSpline spline, List<BridgeSpan> spans, ChunkKey chunk, double s0, double s1, RailTerrain terrain)`.
  - The old five-argument `of` calls it with `List.of()`.
  - A column whose `s` is in a `CANTILEVER` span is kept when `|offset| <= BridgeSpan.HALF_WIDTH + 0.5`, whatever its `ColumnCase`.
  - `RailVoxelizer.stamp` and `centreColumns` pass `edge.bridges`.

- [ ] **Step 1: Write the failing tests**

- `cantileverSpanWidensTheColumns`: `alongX(64)` over `flat(64)`, with a `CANTILEVER` span over `s` from 0 to 200. Columns at `z = 5` and `z = 11` (offset ±3) are present.
- `withoutASpanTheWidthIsUnchanged`: the same terrain with no span gives no column at offset ±3.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*RailColumnsTest" -q`
Expected: compile failure on the six-argument `of`.

- [ ] **Step 3: Implement**

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew.bat test --tests "*RailColumnsTest" --tests "*RailVoxelizerTest" -q`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): bridge spans widen the stamped columns"
```

---

### Task 3: CantileverBridge shape

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/build/CantileverBridge.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/build/CantileverBridgeTest.java`

**Interfaces:**
- Produces:
  - `public enum Role { STRUCTURE, DECORATION, HANGING }` (nested in `CantileverBridge`)
  - `public record Piece(int y, String block, Role role)` (nested)
  - `public static boolean inCore(BridgeSpan span, double s)`: true when `M <= u <= L - M`, where `u = floor(s - sStart)` and `L = floor(span.length())`.
  - `public static List<Piece> pieces(BridgeSpan span, double s, int w, int deckY, int clearFrom, int ground, int floor, int maxPierHeight)`
    - `deckY` is the y of the full deck block (`Bed.layerY - 1`).
    - `clearFrom` is `Bed.clearFrom`.
    - `ground` is `terrain.groundY` (the river bed under water).
    - `floor` is the lowest y the haunch may use: the first block above any fluid, and never below `ground`.

Shape, with `u`, `L` and `M` as above and `Lin = L - 2M`. If `Lin <= 0`, `pieces` returns `List.of()` and `inCore` returns false: a span that short is built as a column bridge. This guard prevents a division by zero when `cantileverMinLength` is set low.
- **Supports:**
  - Abutments at `u = M` and `u = L - M`.
  - Piers at `u_k = M + round(k * Lin / (n + 1))` for `k = 1..n`, with `n = max(0, ceil(Lin / 28.0) - 1)`.
  - For a column, `t` is the distance to the nearest support. `reach` is half the distance from that support to the next support on the same side of `u`. `peak` is `PEAK_AT_PIER` for a pier and `PEAK_AT_ABUTMENT` for an abutment.
- **Deck plate:**
  - For `2 <= |w| <= 3`: `BRICKS` at `deckY` (`STRUCTURE`).
  - For `|w| <= 1` this method adds nothing at `deckY`, because the bed code places it.
- **Abutment or pier column:** `BRICKS` from `deckY - 1` down to `bottom` (`STRUCTURE`), for `|w| <= 3`.
  - An abutment has `bottom = ground`.
  - A pier has `bottom = max(ground, deckY - maxPierHeight)`. When `deckY - ground > maxPierHeight`, add arch stairs at `deckY - 1` on `u_k ± 1` (`DECORATION`). The back of each stair is against the pier: `minecraft:stone_brick_stairs[facing=<axis>,half=top]` at `u_k - 1` and `facing=<axis opposite>` at `u_k + 1`. Here `<axis>` is the lower-case name of `span.axis()`. At `u_k ± 1`, the arch stair takes the place of the haunch block at `deckY - 1`. Return only one piece for each `y`.
- **Haunch:** at other columns, `depth = min(round(HAUNCH_DEPTH * (1 - t / reach)), deckY - 1 - floor)`. If `depth > 0`, place `BRICKS` from `deckY - 1` down to `deckY - depth` (`STRUCTURE`), for `|w| <= 3`.
- **Truss** (`|w| == 3` only):
  - The height is `h = max(1, round(peak * (1 - (t / reach)^2)))`.
  - The top chord is `BRICKS` at `deckY + h`.
  - A post is placed when `(u - M) % POST_EVERY == 0`, or when `(u - M) % 2 == 0` and `h >= 5`: `WALL` from `deckY + 1` to `deckY + h - 1`.
  - Every other column with `h >= 2` gets a parapet: `WALL` at `deckY + 1`. So there is no open drop beside the deck.
  - There are no diagonal braces. A single wall block in the air shows as a floating pillar.
  - All truss pieces are `DECORATION`.
- **Portal:** at post columns where `deckY + h >= clearFrom + CLEARANCE` (with `h` taken at `|w| == 3`):
  - `BRICKS` at `clearFrom + CLEARANCE` for `|w| < 3` (`DECORATION`);
  - `HANGING_LANTERN` at `clearFrom + CLEARANCE - 1` for `w == 0` (`HANGING`).

- [ ] **Step 1: Write the failing tests**

Use `span = new BridgeSpan(0, 100, CardinalDir.EAST, 8, BridgeStyle.CANTILEVER)` (so `Lin = 92`, `n = 3`, piers at `u = 27, 50, 73`), with `deckY = 70`, `clearFrom = 71`, `ground = 50`, `floor = 50` and `maxPierHeight = 24`.

- `piersAreEvenlySpaced`: `pieces(span, 27.5, 0, ...)` contains `BRICKS` at y 50 and at y 69.
- `deckIsSymmetric`: for `u` from 4 to 96, the pieces at `w = -3` equal the pieces at `w = 3`, and the pieces at `w = -2` equal those at `w = 2`.
- `trussPeaksOverPiersAndAbutments`: the chord at `u = 27, w = 3` is at y 80. The chord at `u = 4, w = 3` is at y 76.
- `haunchStaysAboveTheFloor`: with `floor = 68`, no piece at any `u` that is not a support has `y < 68`.
- `portalHasAHangingLantern`: at a post column with a tall enough truss, the pieces contain a `HANGING` lantern at `clearFrom + CLEARANCE - 1` and a `BRICKS` beam one block above it, for `w = 0`.
- `marginIsNotCore`: `inCore(span, 2.5)` is false and `inCore(span, 50)` is true.
- `shortSpanHasNoCore`: for `new BridgeSpan(0, 8, EAST, 8, CANTILEVER)`, `inCore(span, 4)` is false and `pieces(span, 4, 0, ...)` is empty.
- `trussHasNoFloatingWalls`: at `w = 3`, for every `u` in the core, each `WALL` piece has another truss piece directly above it, below it, or at `deckY` below it. No wall stands alone in the air.
- `parapetHasNoGap`: at `w = 3`, for every `u` in the core with `h >= 2`, there is a piece at `deckY + 1`.
- `archStairsFaceThePier`: with `deckY = 80` and `ground = 50` (so the pier is taller than 24), the piece at `u = 26` is `minecraft:stone_brick_stairs[facing=east,half=top]` and the piece at `u = 28` has `facing=west`.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*CantileverBridgeTest" -q`
Expected: compile failure, `CantileverBridge` not found.

- [ ] **Step 3: Implement the shape above**

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew.bat test --tests "*CantileverBridgeTest" -q`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/io/github/suhass3106/civilizations/sim/rail/build/CantileverBridge.java src/test/java/io/github/suhass3106/civilizations/sim/rail/build/CantileverBridgeTest.java
git commit -m "feat(rail): cantilever bridge shape"
```

---

### Task 4: Cantilever spans in the voxelizer

**Files:**
- Modify: `sim/rail/build/RailVoxelizer.java`
- Test: `RailVoxelizerTest`

**Interfaces:**
- Consumes: Tasks 1 to 3.
- Produces:
  - `Plan.column` finds the `CANTILEVER` span with `contains(s)` and `inCore`.
  - For such a column with `|offset| <= 1.5`, `centre()` runs as before, but `pier()` is not called. The pieces are added.
  - For `|offset| > 1.5`, only the pieces are placed. `tunnelWall`, `bridgeWall`, `lineSides` and the slopes are not called.
  - For `|w| == 2`, the walkway, also call `clear` from `clearFrom` to `clearFrom + CLEARANCE - 1`, as `centre()` does for the deck. A protected block there blocks the line, the same as on the deck.
  - `floor` is `ground` moved up while `terrain.fluid(blockAt)` is true, at most 64 blocks.
  - Pieces are placed as follows:
    - `STRUCTURE` with `y < deckY` goes to `Stage.FILL`;
    - `STRUCTURE` at `deckY` goes to `Stage.BED`;
    - `DECORATION` goes to `Stage.DECO`;
    - `HANGING` goes to `Stage.HANGING`.
  - `DECORATION` and `HANGING` use a new method `decorate(Stage, Pos, String)`. It skips a position that is not air and not allowed, and it never sets `blockedAt`.

- [ ] **Step 1: Write the failing tests**

All tests use an `alongX(70)` edge over `flat(60)` with `bridges = List.of(new BridgeSpan(12, 92, EAST, 8, CANTILEVER))`.
- A column at block `x` has `s = x + 40.5`, so `u = x + 28`.
- `L = 80`, `Lin = 72`, `n = 2`. The piers are at `u = 28` and `u = 52`, which is `x = 0` and `x = 24`.
- The bed has its full block at y 69, so `deckY = 69` and `clearFrom = 70`. The portal beam is at y 74 and the lantern at y 73.

- `cantileverBuildsAPier`: the stamp of chunk `ORIGIN` places `BRICKS` at `(0, 60, 8)` and at `(0, 60, 11)`.
- `oldPiersAreNotPlacedInACantileverSpan`: no `BRICKS` at `(8, 60, 8)`. That column has `floor(s) = 48`, a `PIER_EVERY` slice of the old column bridge, and `u = 36`, which is not a cantilever pier.
- `bridgeLanternComesAfterThePortalBeam`: the index of each `HANGING_LANTERN` item is larger than the index of the `BRICKS` item one block above it.
- `chestUnderTheTrussDoesNotBlock`: a chest at `(0, 79, 11)`, the top chord over the pier at `x = 0` (`deckY + PEAK_AT_PIER`). Then `blockedAt` is empty, and no item has that position.
- `walkwayIsCleared`: with dirt at `(5, 70, 10)` and `(5, 72, 6)` (`|w| == 2`, inside the clearance), the items contain a `CLEAR` for both positions.
- `chestOnTheDeckStillBlocks`: a chest at `(5, 70, 8)`. Then `blockedAt` is that position.
- `cantileverMatchesAcrossAChunkBorder`: stamp chunk `(0, 0)` and chunk `(1, 0)`. The `BRICKS` at the pier `x = 24` are in the second stamp. The truss chord heights at `x = 15` and `x = 16` differ by at most 1.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew.bat test --tests "*RailVoxelizerTest" -q`
Expected: the new tests fail.

- [ ] **Step 3: Implement**

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew.bat build -x runGameTest -q`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git commit -am "feat(rail): voxelizer builds cantilever spans"
```

---

### Task 5: Game test and docs

**Files:**
- Create: `src/gametest/java/io/github/suhass3106/civilizations/rail/RailBridgeGameTest.java`
- Create: `src/gametest/resources/data/civilizations/test_environment/rail_bridge.json` (copy `rail_fluids.json`)
- Modify: `src/gametest/resources/fabric.mod.json`, `docs/issues.md`, `docs/to-be-tested.md`, `docs/superpowers/plans/2026-12-14-railways-00-index.md`

**Interfaces:**
- Consumes: `RailVoxelizer.stamp` and `WorldRailTerrain`, as in `RailConstructionGameTest`'s fluid test.

- [ ] **Step 1: Write the game test `straightRiverGetsACantileverBridge`**

- Build a water channel 20 blocks wide and 4 blocks deep across the test area.
- Make an edge straight along X over it with one `CANTILEVER` span. Stamp every chunk it touches, and apply the items in order, as the fluid game test does.
- Assert:
  - every block in the clear space above the deck is air;
  - there is no fluid in the clear space;
  - every `HANGING_LANTERN` position still holds a lantern after 40 ticks;
  - no item entity is in the test area.
- The test removes its rail parts at the end.

- [ ] **Step 2: Register the class, run the test and make sure it passes**

Run: `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:rail_bridge*"`
Expected: PASS. Then run `rail_construction*` and `station_rail*`. Expected: PASS.

- [ ] **Step 3: Write the docs**

- `docs/issues.md`: bed repair does not rebuild a damaged truss. Also: the arch stairs of the old column bridge (`RailVoxelizer.ARCH`, with no `facing`) face north on every line, so they face the wrong way on most bridges.
- `docs/to-be-tested.md`: plan a line over a wide river in the game. Check:
  - the bridge is straight and axis-aligned;
  - the truss and the lanterns are there;
  - a screenshot of one bridge.
- Index: mark plans 9 and 10 as done, with the commit ids.

- [ ] **Step 4: Commit**

```bash
git add -A src/gametest docs
git commit -m "test(rail): game test for a cantilever bridge over a river"
```
