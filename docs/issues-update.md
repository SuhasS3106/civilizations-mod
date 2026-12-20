# Issues Update (2026-12-19)

Audit of `docs/issues.md` against the codebase at commit `c679b1b` (`factions-03-settlement-generation` / `factions-02-settlement-layout`). Verified by code and git history inspection (Gradle game tests were not executed).

---

## 1. Issues No Longer Present (Safe to Remove or Mark Closed)

- **Railways plan 7 — Train has no body (`docs/issues.md:50`):**
  Trains now have server entities (`TrainEntity`, `TrainBodies`, `TrainAnchor`, `TrainRiders`) and Blocksmith client models and animations (`TrainRenderer`, `CarModel`, `TrainModel`, `CoachModel`, `WagonModel`, `blocksmith/entities/{train,coach,wagon}.py`), covered by `TrainEntityGameTest`, `TrainBodiesGameTest`, and `TrainRidingGameTest`.
- **Railways plan 7 — Rider limit not used (`docs/issues.md:51`):**
  `TrainBodies.tick` (`TrainBodies.java:113-140`) sets `train.maxDistance` via `Lookahead.limit` (`level.isPositionEntityTicking`) whenever a train is ridden, and `TrainMotion.tick` (`TrainMotion.java:20, 36`) enforces it.
- **Railways plan 10 — Old arch stairs (`docs/issues.md:70`):**
  `RailVoxelizer.ARCH` stairs were removed in commit `9ae8bf1` and replaced by `BridgePier.ARCH_SLAB = "minecraft:stone_brick_slab[type=top]"` (`BridgePier.java:11, 37, 41-47`), which has no `facing` property.
- **Royal screen — `Crown` button is always disabled (`docs/issues.md:91`):**
  The `Crown` button no longer exists in `RoyalScreen.bottomBar` (`RoyalScreen.java:208-221`), which now only has `Order Building`, `Deposit`, and `Close`.
- **Trader job target — Royal screen shows trader target as editable (`docs/issues.md:97`):**
  Fixed. `CitizensSection.TARGET_JOBS` (`CitizensSection.java:21`) only includes `Job.BUILDER` and `Job.FARMER`. `CitizensSection.traders` (`CitizensSection.java:76-84`) renders `"%s (auto)"` with no `-`/`+` buttons, and `RealmRequests.setJobTarget` (`RealmRequests.java:89-91`) refuses `Job.TRADER` (tested in `RealmRequestsGameTest.traderTargetIsRefused`).
- **Game tests that fail in some full runs — `executor_game_test_door_and_bed_halves_survive` (`docs/issues.md:123`):**
  The underlying bug ("lower door half on tick 0") was fixed in commit `9ae8bf1` in `BlockApplier.shaped` (`BlockApplier.java:50, 61-65`), which preserves an unpartnered half when `Block.updateFromNeighbourShapes` returns air before its partner is placed. *(Verified by code inspection; not executed with `runGameTest`.)*

---

## 2. Partially Resolved / Changed Issues

- **Royal screen client shortcuts (`docs/issues.md:86-90`):**
  - *Theme & PNGs (`L86`):* `Theme.java` and `assets/civilizations/themes/medieval.json` still only have `"colours"` (no texture or font tokens), and `Sections.java` still uses flat colour surfaces (`Surface.flat` / `Surface.outline`). However, map/GUI PNG sprites now exist under `textures/gui/map/{buildings,citizens,trees}/*.png` and `textures/item/crown.png`.
  - *Village card face, map, and bars icons (`L87`):* Mostly resolved. `Sections.face()` (`Sections.java:186-194`) renders villager faces (used in `RoyalScreen` Citizens tab and `CitizensSection` rows), `MapComponent` draws terrain, building/tree/citizen sprites, and callout icons, and item icons appear next to stats/rows (`RealmSection.right`, `ApprovalSection`, `BuildSection`, `RoyalScreen` tabs). Still missing: `RealmSection.left` village card has no villager face, and `Sections.bar` itself has no icon inside the bar.
  - *Demolish confirmation (`L89`):* Changed from `"Demolish? Click again"` to `"Confirm?"` (`civilizations.build.demolish_confirm` in `en_us.json:237`), still without coin or approval figures.
- **Railways plan 4 — `Fitter in tight bays` & `Steep climb between near stations` (`docs/issues.md:29-30`):**
  Partially mitigated by route lengthening / arch detours: `LineSurvey.explain` (`LineSurvey.java:83-110`) retries `CURVE_TOO_TIGHT` with `LONGER_RUN_OUTS = {2, 3}` (helps station exits) and retries `TOO_STEEP` with `ArchPath.between` / `RouteSearch.findVia` and `RailSplineFitter.evenClimb`. However, `RouteSearch` still has no grade limit or climb mode, and `RailSplineFitter` still has no knot smoothing or fixed-radius fillets (`removeSharpest` still deletes corners), leaving tight bays/mid-route curves and overly long arches open (`L175`, `L181`).
- **Flaky / full-run game tests (`docs/issues.md:73, 124, 153`):**
  - `citizen_bodies_game_test_missing_body_respawns_after_delay` (`CitizenBodiesGameTest.java:31-82`) now registers `TestCleanup.onFinish` and forces a 1-chunk margin via `TestVillages.floor`, **but** still runs in the default batch (no custom `environment`) and does not wait for `TestVillages.assertEntityTicking`.
  - `builder_dispatch_game_test_builder_tears_down_tall_tower_from_ground` (`BuilderDispatchGameTest.java:424-473`) is unchanged (default batch, no `TestCleanup.onFinish`).
  - `RailConstructionGameTest` (`RailConstructionGameTest.java:25-51`) already isolates its 6 tests in separate `environment`s (`rail_stamp`, `rail_finished`, `rail_repair`, `rail_blocked`, `rail_retire`, `rail_fluids`) and bumped `WAIT` to `100` in `b6ea544`, **but** `floor(h)` still only pre-clears `-4..22` with no pre-test terrain check. `RailRoutePlannerGameTest` still has 2 tests (`probeReadsNoiseHeightWithoutLoading`, `buildOnAMissingLineFails`) in the default batch without custom `environment`s.
- **1.5x train scale — `Station platforms fit fewer cars` (`docs/issues.md:151`):**
  Still true (`CarKind.SCALE = 1.5`), and commit `bce6617` (ADR 0038) updated `TrainDispatch.longestTrain` (`TrainDispatch.java:68-78`) so docked coaches sit centred on the platform while the locomotive extends onto the far throat.

---

## 3. Issues That Still Exist

### Plan 2 (`docs/issues.md:6`)
- **Advance test state leak:** `CivCommandsGameTest` advance tests (`CivCommandsGameTest.java:189-217, 449-457`) mutate `civ.clock()` and `civ.state().lastTick` without restoring them.
- **Red failure message text:** Command game tests (`CivCommandsGameTest`, `CitizenCommandsGameTest`, `GrowthCommandsGameTest`, `BuildCommandsGameTest`) assert `run(...) == 0` and unchanged state, never asserting `sendFailure` text.
- **Villager test radius:** `CivCommandsGameTest.villagerRecordsFollowEntityIdAndProfession` (`CivCommandsGameTest.java:350`) still calls `VillagerConversion.prepare(..., 16)`.
- **Debug overlay distance:** `DebugOverlay.renderFor` (`DebugOverlay.java:55-60`) still calls `Villages.nearest` with no distance cap.
- **`onVillage` `IllegalStateException`:** `CivCommands.onVillage` (`CivCommands.java:626-635`) catches `IllegalStateException` with no automated test.

### Plan 3 (`docs/issues.md:11-13`)
- **Upgrades grow over the road:** `PlacementValidator.validateUpgrade` (`PlacementValidator.java:96-136`) checks `NOT_ON_ROAD` only for the new entrance and does not refuse footprints covering road blocks.
- **Placement HUD:** `PlacementPayloadHandler.start` (`PlacementPayloadHandler.java:124-126`) reads config values snapshotted at `SERVER_STARTED`.
- **Legacy scan test:** `LegacyScan.pieces` (`LegacyScan.java:42-77`) still has no automated test with a real generated village.

### Railways plans 1 to 3 (`docs/issues.md:19-20`)
- **Edge with no segments:** `RailCodecs.EDGE_CORE` (`RailCodecs.java:88`) still accepts empty `segments`, and `RailEdge.spline()` / `RailSpline` (`RailSpline.java:12-15`) still throws `IllegalArgumentException` when empty.
- **Layer blocks in the game:** Manual visual/screenshot checks in `docs/to-be-tested.md:152-160` remain unchecked (though `LayerBlockGameTest` exists).

### Railways plan 4 (`docs/issues.md:26, 31-32`)
- **Old dead `ACTIVE` edges:** `RailCodecs` has no migration converting legacy `EdgeStatus.ACTIVE` edges with `ownerVillageId == RailEdge.NONE` to `EdgeStatus.ABANDONED`.
- **Planner on one level:** `RailRoutePlanner.submit` (`RailRoutePlanner.java:83`) still hardcodes `server.overworld()`.
- **Noise probe threads:** `NoiseTerrainProbe.column` (`NoiseTerrainProbe.java:49-55`) still calls `generator.getBaseHeight` and `biomeSource.getNoiseBiome` from `civ.planningExecutor()` pool threads.

### Railways plan 5 (`docs/issues.md:36-39`)
- **Frontier claims test:** No game test covers `RailBuilderDispatch` claiming frontier bucket items near a player.
- **Body far from the camp:** `CitizenBodies.outOfPlace` (`CitizenBodies.java:157-173`) still discards bodies > 64 blocks from camp or > 64 blocks outside village build radius.
- **Camp in an unloaded chunk:** `RailCamps.spot` (`RailCamps.java:17-24`) still returns the raw curve point when the chunk is unloaded.
- **Small stamp windows:** `RailConstructionService.stamp` (`RailConstructionService.java:115-133`) still stamps windows incrementally as described.

### Railways plan 6 (`docs/issues.md:45`)
- **No join game test:** No game test checks `RailSync` (`RailSync.java:29-30`) edge sync on player join.

### Railways plan 7 (`docs/issues.md:52-53`)
- **Shared platform after turn back:** `Trains.turnBack` (`Trains.java:100-105`) still falls back via `.orElse(originNear)` when no free platform exists at origin, sharing the platform edge.
- **Train price:** `TrainDispatch.buy` (`TrainDispatch.java:32-66`) still has no coin cost or treasury deduction.

### Railways plan 9 (`docs/issues.md:62-65`)
- **Planner time:** Real-world timing is still unmeasured.
- **Diagonal crossing:** `RailSplineFitter.attempt` (`RailSplineFitter.java:109`) still falls back to the diagonal crossing / column bridge when all runs are dropped.
- **Sloped run join:** `RailSplineFitter.pass2Points` (`RailSplineFitter.java:134-155`) still sets non-run adjacent points to `probe.groundY(...)` instead of aligning them with a sloped run.
- **Plan test changed:** `RailSplineFitterTest.slopedRunIsAStraightLine` (`L281-296`) and `infeasibleFlatDeckFallsBackToASlope` (`L298-307`) still test `segments` and `heights` directly.

### Railways plan 10 (`docs/issues.md:69, 71-72`)
- **Truss repair:** `RailConstructionService.repair` (`RailConstructionService.java:147-162`) still only calls `RailVoxelizer.bedOnly` and does not rebuild damaged trusses.
- **Plan test changed / Column test line:** `RailVoxelizerTest.cantileverMatchesAcrossAChunkBorder` (`L447-463`) and `RailColumnsTest.alongX` (`L22-24`) still match the notes.

### Royal screen remaining items (`docs/issues.md:88, 90, 92-93`)
- **Tax control:** `TreasurySection` (`TreasurySection.java:29, 72-84`) still uses `-` and `+` buttons in `0.05` steps (no slider).
- **Scroll jump on sync:** `RoyalScreen.onParts` -> `refill()` (`RoyalScreen.java:232-273`) still clears and rebuilds the section body.
- **Theme cache:** `Theme.clearCache()` (`Theme.java:17, 25-31`) has no callers or resource reload listener.
- **Client game tests:** `build.gradle:50` still sets `enableClientGameTests = false`.

### Builder reach & Config (`docs/issues.md:99-101, 107-109`)
- **Builder reach may miss high roof items:** `BuildTaskGoal` (`BuildTaskGoal.java:102-111, 216-218`) and `ScaffoldingSupport.reachesTarget` (`ScaffoldingSupport.java:52-64`) still measure `builderReach` (`3.5`) from the builder's feet.
- **Config file keeps old defaults:** `CivConfigModel` defaults are `64`, existing `config/civilizations.json5` files keep old keys across updates, and `build.gradle:66-68` still writes `discoveryRadius: 32` for `runGameTest`.

### Railways plans 8 and 11 (`docs/issues.md:136-142`)
- **Disconnect order not tested:** No `disconnectFiresBeforeThePlayerIsSaved` test or mixin exists (`TrainRidingGameTest.stoppingDismountsRiders` calls `dismountOntoTrack` directly).
- **Unit tests / Standing boarding / Turn at platform / Notch 0 / Untested client prediction:** All still match reality (`CarInteriorTest`, `CarPoseTest`, `TrainsTest`, ADR 0034, ADR 0033 + ADR 0038/`bce6617`, `Trains.step` `driverNotch == 0`, and untested `AnchorPrediction` / `AvatarRendererMixin`).

### 1.5x train scale remaining items (`docs/issues.md:149-152`)
- **Slower rail construction:** `WorldExecutor.tick` (`WorldExecutor.java:29, 79`) still gives `RailConstructionService.drain` only the shared remainder budget after villages.
- **Old rail is too small:** No migration upgrades pre-1.5x 3×4 tunnels, cuttings, or beds.
- **Station structures not checked:** `train_station/level_1..5` templates and `.nbt` files have not been updated since Dec 13 (before `b6ea544`).

### Settlement layout (`docs/issues.md:161-168`)
Verified against commits `b47c233` and `c679b1b`:
- **The large field has no structure:** `civ_building/large_field.json` was added in `b47c233`, **but** no `structure/large_field/level_1.nbt` (or `.txt` template) exists yet, so `GrowthService.usableDefinitions` (`GrowthService.java:109-123`) still skips it in-game.
- **A placed building does not remember its variant:** `b47c233` added `variants` to `LevelDefinition` (`LevelDefinition.java:6-20`), **but** `Building` (`Building.java:5-15`) still has no `templateId` field, and `PlacementService`, `SeatLocator`, and `BuildActions` still read `LevelDefinition.template()`.
- **A station upgrade needs new streets & One throat of a station goes out of the area:** Both confirmed in `StationSite.outside` / `StationSite.tracks` (`StationSite.java:22-66`).

### Arch detours & Tight curves (`docs/issues.md:175, 181`)
- **Arches are long:** `LineSurvey` (`LineSurvey.java:15, 20-23, 128-170`) and `ArchPath` (`ArchPath.java:8-66`) still use the same fixed radii (`40, 64`) and `evenClimb` fitting.
- **Tight curves in the middle of a route:** `LineSurvey.explain` still only retries `CURVE_TOO_TIGHT` with longer station run-outs (`LONGER_RUN_OUTS = {2, 3}`), and `RouteSearch` / `RailSplineFitter` have no mid-route wider-turn search or fixed-radius fillets.

---

## 4. Items Already Marked Closed / Fixed in `docs/issues.md`

All items already marked **Closed** or **Fixed** in `docs/issues.md` were verified and remain closed/fixed in the current codebase:
- Container rule (ADR 0023 — smelted-output edge case also still behaves as noted in `ContainerWatcher`)
- Daylight gamerule (ADR 0024 — `WorldTimeFollower`)
- Roads in throat area (`WorldRoads`) & Own reserve of a new station (`PlacementValidator.validateThroat`)
- Cost on edge, Several lines at one node (`RailClosedCells`), Chunk index after cancel/planning (`RailOrders`)
- Lantern on diagonal tunnel (`RailVoxelizer.lanternAnchors`)
- Frustum culling & Light per window (`RailTrackRenderer`, `RailTrackMesh`)
- Game test regression from plan 7 (ADR 0030)
- Audit 2026-12-12: Clock jump (ADR 0025) & Other villages (`OTHER_VILLAGE`)
- Builders escaping high roofs (ADR 0035, 2026-12-15)
- Full game test run hang (`ForcedChunks`, `LogTestLifecycleMixin`, 2026-12-13)
- `reputation_game_test` isolation, Overlapping villages (`Villages.containing`), `behaviour_game_test_returns_into_village`
- Wagon has no model (`blocksmith/entities/{coach,wagon}.py`)
- Water can stay in a tunnel (ADR 0037)
- Game test server crashes on start (`build.gradle` `withoutLocalMods` for `runGameTest`)
