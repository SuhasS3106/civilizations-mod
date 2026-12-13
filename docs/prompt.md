Implement scaffolding placement, climbing, and top-down teardown for `CitizenEntity` builders so they can build tall walls and roofs without stalling until `builderGraceTicks` expires.

Follow all repo rules strictly:
- Checkstyle forbids any `//` or `/* */` comments (`comment-baseline.txt` is 0). Do not add any comments in Java files. Preserve tab indentation.
- `CoreIsolationTest` forbids `net.minecraft`, `com.mojang`, and `net.fabricmc` imports inside `sim/` and `ui/view/`. Keep all Minecraft classes in `citizen/`, `construction/`, `world/`, and `persist/`.
- Verify exact method signatures on `WalkNodeEvaluator`, `GroundPathNavigation`, `PathNavigation`, and `ScaffoldingBlock` against the Minecraft 26.2 classes on the project classpath before writing code.

### 1. Persist tracked scaffolding on `Village` using `Pos`
- Add a pure-Java tracked scaffolding collection on `Village` (e.g., `public final Set<Pos> scaffolding = new LinkedHashSet<>();`).
- Serialize it in `StateCodecs.java` using `StateCodecs.POS.listOf().optionalFieldOf("scaffolding", List.of())` so teardown survives world save/reload and stays backwards-compatible with existing saves.

### 2. Custom scaffolding navigation on `CitizenEntity`
Override `createNavigation(Level)` in `CitizenEntity.java` to return a custom `GroundPathNavigation` using a custom `WalkNodeEvaluator` (placed in `citizen/`):

- **Custom `WalkNodeEvaluator`:**
    - `getStart(...)`: When the mob is currently inside `Blocks.SCAFFOLDING` or standing directly on top of `Blocks.SCAFFOLDING`, return the node at the mob's actual `blockPosition()` instead of letting vanilla scan downward to the ground below the tower.
    - `getPathType(...)`: When `(x, y, z)` or `(x, y - 1, z)` is `Blocks.SCAFFOLDING` and head clearance at `(x, y + 1, z)` is passable, return `PathType.WALKABLE`.
    - `getFloorLevel(BlockPos pos)`: When `pos` itself OR `pos.below()` is `Blocks.SCAFFOLDING`, return `pos.getY()` so builders can both walk across tower tops and step horizontally out of a scaffolding column onto intermediate walls/ledges/roofs.
    - `getNeighbors(...)`: After `super.getNeighbors(...)`:
        - If `(x, y, z)` is `Blocks.SCAFFOLDING` and `(x, y + 1, z)` + `(x, y + 2, z)` are passable, add vertical up neighbor `(x, y + 1, z)`.
        - If `(x, y - 1, z)` is `Blocks.SCAFFOLDING`, add vertical down neighbor `(x, y - 1, z)`.
- **Custom `GroundPathNavigation` + `CitizenEntity` tick behavior:**
    - Override `shouldTargetNextNodeInDirection(...)` to return `false` whenever the current or next path node involves a Y change or `Blocks.SCAFFOLDING`, so `followThePath()` never shortcuts past vertical climb entry/exit nodes.
    - Ensure `doStuckDetection` / path trimming does not prematurely cancel active vertical scaffolding climbs.
    - On each tick:
        - If navigation has an active path and `nextNode.y > mob.getBlockY()` while `mob.onClimbable()`, call `mob.getJumpControl().jump()` every tick and steer horizontally toward `(nextNode.x + 0.5, nextNode.z + 0.5)` via `MoveControl` so the builder stays centered in the column.
        - If navigation has an active path and `nextNode.y < mob.getBlockY()` and the block at or below feet is `Blocks.SCAFFOLDING`, call `mob.setShiftKeyDown(true)` to descend through the top face.
        - In ALL other cases (including when `path == null`, `navigation.isDone()`, or no longer descending scaffolding), explicitly call `mob.setShiftKeyDown(false)` so the citizen never gets stuck sneaking.

### 3. Detect unreachable build targets and stack scaffolding from the base in `BuildTaskGoal`
- **Reachability check:** Before placing scaffolding for `WorkItem item`, check if the builder is already within `civ.builderReach()` or if `getNavigation().createPath(tx, ty, tz, 1)` produces a path whose end node is within `civ.builderReach()` of the target. If reachable, walk normally and do not place scaffolding (this preserves `BuilderDispatchGameTest#builderUnderARoofStaysBelowIt`).
- **Column selection:** If unreachable, search candidate `(sx, sz)` columns near `(tx, ty, tz)` that:
    - Have solid support at the base and clear/replaceable blocks (or existing scaffolding) up to `targetY` (`ty - 1` or `ty`).
    - Have a walkable path from the builder to the base of the column.
    - Prefer columns whose coordinates do not overlap upcoming `WorkItem` positions in `village.backlog` (so scaffolding goes on the exterior).
    - For wide roofs beyond reach from the perimeter, allow stepping onto already-placed outer roof blocks or extending horizontal scaffolding within `ScaffoldingBlock.STABILITY_MAX_DISTANCE` (7).
- **Stack upward from the base:** Have the builder walk to the column base and place `Blocks.SCAFFOLDING` upward one block at a time (throttled with arm swing and `NearPacer.show(...)` effects), rather than placing mid-climb.
    - Compute real scaffolding state before setting each block: `int dist = ScaffoldingBlock.getDistance(level, pos);` — skip if `dist >= ScaffoldingBlock.STABILITY_MAX_DISTANCE`, and set `ScaffoldingBlock.DISTANCE` to `dist` and `ScaffoldingBlock.BOTTOM` to `dist > 0 && !level.getBlockState(pos.below()).is(Blocks.SCAFFOLDING)` so blocks never pop on neighbor ticks.
    - Record each placed `Pos` in `village.scaffolding`.
    - If a `WorkItem` later targets a `Pos` occupied by tracked `Blocks.SCAFFOLDING`, allow normal placement to overwrite it and remove that `Pos` from `village.scaffolding`.
- **`NearWork` grace handling:**
    - Do NOT alter fast catch-up behavior when `village.backlog.size() > nearCatchUpThreshold` (`catchUpGraceTicks = 10`).
    - When `village.backlog.size() <= nearCatchUpThreshold`, add a bounded grace extension/refresh mechanism on `NearWork` (e.g., refreshing `since` while the builder is actively placing or climbing scaffolding, up to a hard cap such as `2 * builderGraceTicks` total elapsed ticks per claim) so tall structures don't time out mid-climb while genuinely stuck builders still recover.

### 4. Safe descent and top-down teardown
- **Trigger:** Once `village.backlog.isEmpty()` and `!village.scaffolding.isEmpty()`:
    - **When a player is near (`WorldExecutor` near mode):** Add a dedicated `TeardownScaffoldingGoal` on `CitizenEntity` (priority 2, active only when `body.task().isEmpty() && village.backlog.isEmpty() && !village.scaffolding.isEmpty()` and citizen is a living adult builder).
        - **Descend first:** Before dismantling any scaffolding, check if any builder in the village is elevated (on scaffolding or above ground on a roof). Guide elevated builders down to ground level first, and do not remove any scaffolding blocks until all builders are safely off the roof/scaffolding so nobody is stranded.
        - **Top-down removal:** Dismantle tracked `village.scaffolding` sorted by descending `Y` (never bottom-up, which collapses columns and drops item entities). Walk within `builderReach()`, swing, verify `level.getBlockState(pos).is(Blocks.SCAFFOLDING)`, set to `Blocks.AIR` with `Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS`, call `NearPacer.show(level, pos, state, false)`, and remove from `village.scaffolding`. If a tracked pos is no longer scaffolding, just remove it from `village.scaffolding`.
    - **When no player is near (`WorldExecutor` catch-up mode):** Once `village.backlog.isEmpty()`, remove remaining `village.scaffolding` top-down (descending `Y`) cleanly during catch-up ticks and clear the set.

### 5. Verification
- Run `.\gradlew.bat check` and verify compilation, unit tests (including `CoreIsolationTest`), and checkstyle all pass with 0 violations.
- Add a GameTest in `BuilderDispatchGameTest.java` for a tall structure/roof (e.g., 5–6 blocks high) asserting that the builder places scaffolding, climbs up to place the upper blocks before `builderGraceTicks` would force-place them, climbs back down safely, and tears down all scaffolding blocks leaving zero `Blocks.SCAFFOLDING` and zero dropped scaffolding item entities.
- Run `.\gradlew.bat runGameTest -PgameTestFilter="*BuilderDispatch*"` and confirm all tests (including `builderUnderARoofStaysBelowIt` and the new test) pass.