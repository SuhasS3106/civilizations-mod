# Railways 6: Rail Sync and Track Render Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Every client receives the edges and their built distances, and draws smooth rails and sleepers along the curves.

**Architecture:** A separate payload `RailSyncPayload` sends the rail state to all players. Rails are world visuals for every player, not realm screen data, so this plan does not use a realm view part. Pure geometry in `client/rail/RailGeometry` makes the quads. `RailTrackMesh` follows the `GhostMesh` pattern and caches one mesh for each segment window. `RailTrackRenderer` submits the meshes on `LevelRenderEvents.COLLECT_SUBMITS`.

**Tech Stack:** Java 25, Minecraft 26.2 client rendering, Fabric networking and rendering API.

**Spec:** `docs/superpowers/specs/2026-12-14-railways-design.md` ("Client").

## Global Constraints

- No comments in Java files.
- The render hook is `LevelRenderEvents.COLLECT_SUBMITS`, as in `GhostRenderer.register`.
- A mesh is built again only when the built distance of its edge changes. The track render must not cost more frame time than the placement ghost.
- Rails, sleepers and a thin ballast bed are drawn up to the built distance only.
- The server sends an edge again only when its status changes or its built distance passes a multiple of 16 blocks.

## Review Focus

1. A player who joins after lines exist must see them. Test: `RailSyncGameTest.joinSendsAllEdges`.
2. A removed edge (cancelled while `PLANNING`, or a retired throat) must disappear from the client. Test: `RailSyncPayloadTest.removedEdgeIsInTheRemovals`.
3. An edge with a built distance of 0 must draw nothing and must not throw. Test: `RailGeometryTest.zeroBuiltDistanceGivesNoQuads`.
4. A line of 4000 blocks must not send one huge packet every tick. Test: `RailSyncTest.smallProgressSendsNothing`.
5. Leaving a world and joining another must clear the client rail store. Test: `ClientRailTest.disconnectClearsTheStore`.

---

### Task 1: Rail sync payload

**Files:**
- Create: `network/RailSyncPayload.java`, `rail/RailSync.java`
- Modify: `network/CivPayloads.java` (register the payload type), `CivilizationsMod.java`
- Create: `src/client/java/io/github/suhass3106/civilizations/client/rail/ClientRail.java`
- Modify: `client/CivilizationsClient.java` (receiver, disconnect clear)
- Test: `src/test/java/io/github/suhass3106/civilizations/network/RailSyncPayloadTest.java`, `src/test/java/io/github/suhass3106/civilizations/rail/RailSyncTest.java`, `src/test/java/io/github/suhass3106/civilizations/client/rail/ClientRailTest.java`, `src/gametest/java/io/github/suhass3106/civilizations/rail/RailSyncGameTest.java`

**Interfaces:**
- Produces:
  - `record EdgeView(int id, EdgeKind kind, EdgeStatus status, List<CubicBezier3D> segments, double builtDistance)`.
  - `record RailSyncPayload(boolean full, List<EdgeView> edges, List<Integer> removed) implements CustomPacketPayload`, with a `StreamCodec` after the pattern of the placement payloads in `CivPayloads`.
  - `final class RailSync` with `static boolean changed(EdgeView sent, RailEdge now)` (status differs, or `floor(built / 16)` differs, or segments differ) and `static void register()`: on `ServerPlayConnectionEvents.JOIN`, send a full payload. Every 20 ticks, send one delta payload to all players with the changed and the removed edges.
  - `final class ClientRail` with `static void accept(RailSyncPayload)`, `static Collection<EdgeView> edges()`, `static void clear()`, `static long version()` (increases on each change).

- [ ] **Step 1: Write the failing tests**

```java
@Test void payloadRoundTrips() { }
@Test void removedEdgeIsInTheRemovals() { }
@Test void smallProgressSendsNothing() { assertFalse(RailSync.changed(view(built 32.0), edge(built 40.0))); }
@Test void progressPastSixteenIsSent() { assertTrue(RailSync.changed(view(built 32.0), edge(built 48.0))); }
@Test void statusChangeIsSent() { }
@Test void fullPayloadReplacesTheStore() { }
@Test void disconnectClearsTheStore() { }
```

`RailSyncGameTest.joinSendsAllEdges`: a mock player joins (`MockPlayers`), and the sent payload has every edge of the network.

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*RailSync*' --tests '*ClientRailTest'`
- [ ] **Step 3: Write the payload, the server sync and the client store.**
- [ ] **Step 4: Run them and see them pass,** and run `./gradlew runGameTest -PgameTestFilter=RailSyncGameTest` in the background.
- [ ] **Step 5: Commit** `git commit -am "feat(rail): sync rail edges to clients"`

### Task 2: Track geometry

**Files:**
- Create: `src/client/java/io/github/suhass3106/civilizations/client/rail/Quad.java`, `client/rail/RailGeometry.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/client/rail/RailGeometryTest.java`

**Interfaces:**
- Consumes: `RailSpline`, `Vec3d`.
- Produces:
  - `record Quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, Part part)` with `enum Part { RAIL, SLEEPER, BALLAST }`.
  - `static List<Quad> RailGeometry.window(RailSpline spline, double from, double to)`. This class has no Minecraft imports, so it is a plain unit test.
  - Constants: `GAUGE = 1.0` (rail centres at ±0.5), `RAIL_WIDTH = 0.1`, `RAIL_HEIGHT = 0.12`, `SLEEPER_SPACING = 0.75`, `SLEEPER_LENGTH = 1.8`, `SLEEPER_WIDTH = 0.25`, `SLEEPER_HEIGHT = 0.1`, `BALLAST_WIDTH = 2.6`, `BALLAST_DEPTH = 0.12`, `STEP = 0.5`.
  - The sleeper top is at the curve `y`. The rails sit on the sleepers. The ballast bed reaches from the curve `y` down by `BALLAST_DEPTH`.

- [ ] **Step 1: Write the failing tests**

```java
@Test void thirtyBlocksHaveFortySleepers() { assertEquals(40, count(window(line30, 0, 30), SLEEPER) / 6); }
@Test void everyVertexIsNearTheCentreLine() { /* lateral distance <= BALLAST_WIDTH / 2 + 1e-9 */ }
@Test void zeroBuiltDistanceGivesNoQuads() { assertTrue(RailGeometry.window(line30, 0, 0).isEmpty()); }
@Test void railsFollowACurve() { /* quarter circle: every rail vertex is at radius 30 ± 0.5 + RAIL_WIDTH */ }
@Test void sleeperTopIsAtTheCurveHeight() { }
```

- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew test --tests '*RailGeometryTest'`
- [ ] **Step 3: Write the geometry.** Each part is a box made of 6 quads, oriented by the tangent and `right = tangent × UP`.
- [ ] **Step 4: Run them and see them pass.**
- [ ] **Step 5: Commit** `git commit -am "feat(rail): track geometry along a curve"`

### Task 3: Track mesh and renderer

**Files:**
- Create: `src/client/java/io/github/suhass3106/civilizations/client/rail/RailTrackMesh.java`, `client/rail/RailTrackRenderer.java`
- Modify: `client/CivilizationsClient.java` (`RailTrackRenderer.register()`)
- Create: textures `src/main/resources/assets/civilizations/textures/block/rail_track.png` (rails and sleepers in one atlas texture, 16 × 16)

**Interfaces:**
- Consumes: `ClientRail`, `RailGeometry`, the `GhostMesh` pattern.
- Produces:
  - `RailTrackMesh`: built from the quads of one window of 32 blocks. The cache key is `(edgeId, windowIndex, floor(builtDistance / 16))`.
  - `RailTrackRenderer.register()` on `LevelRenderEvents.COLLECT_SUBMITS`. It skips windows whose centre is farther than the render distance × 16 from the camera, and windows outside the frustum. It drops cache entries when `ClientRail.version()` shows that an edge changed or was removed.

- [ ] **Step 1: Write the mesh and the renderer** after `GhostMesh` and `GhostRenderer`. Use an opaque, cutout render type with the block atlas, not the see-through type of the ghost.
- [ ] **Step 2: Build.** Run: `./gradlew build -x runGameTest`. Expected: PASS.
- [ ] **Step 3: Check it in the game.** Run the client with a world that has a `BUILDING` line (plans 4 and 5). Confirm:
  - the rails follow the curve, also through a throat S-curve;
  - the rails stop at the built distance and grow as the builders work;
  - the track sits on the layer blocks with no visible gap;
  - the frame time with 2 lines on screen is near the frame time with none (F3 frame graph).
  Take screenshots of a curve, a slope and a bridge as proof.
- [ ] **Step 4: Commit** `git commit -am "feat(rail): draw smooth tracks on the client"`
