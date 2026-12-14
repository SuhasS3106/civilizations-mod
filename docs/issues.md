# Issues

## Open items from the final review of plan 2

- **Container rule:** Closed. A take costs reputation only when the player carries more items at close (ADR 0023). A player who takes own smelted output in a village can still lose reputation. The author may change the rule.
- **Commands:** The advance test leaks a day into the shared state. No test asserts the text of the red message. The villager test radius can catch the villagers of neighbours. `DebugOverlay.show` still draws the nearest village at any distance. `onVillage` now turns an `IllegalStateException` (for example from `CoinsCost.pay`) into a red failure message. There is no automated test for it. (any)
- **Daylight gamerule:** Closed. The simulation follows server ticks when `advance_time` is off (ADR 0024).

## Open items from plan 3

- **Upgrades grow over the road:** The entrance of each level is now its own front stair. Higher levels of the town hall, warehouse and train station grow toward the front, so the new footprint can cover the road at the old stairs. `PlacementValidator.validateUpgrade` refuses the upgrade with `NOT_ON_ROAD` when the new stairs do not touch the road, but it does not refuse a footprint that covers road blocks. Decide if an upgrade must keep the road free, or if the levels must grow to the back. (any)
- **Placement HUD:** The HUD takes the demolition cost and approval drop from the start payload. A config change takes effect at the next server start. (any)
- **Legacy scan test:** `LegacyScan.pieces` has no automated test with a real village. `/place structure` does not record structure references, so the scan cannot find that village. Check it by hand with `/civ crown` in a generated village, or add a test with a generated world. (any)

## Open items from railways plans 1 to 3

- **Roads in the throat area:** The spec says that no building and no road can be in the throat area of a station. Placement and the growth site search refuse a building there (`RailReservations`). Road building does not check the reserve yet. (plan 4 or later)
- **Own reserve of a new station:** When a player places a new station, the mod does not check if buildings are already in the throat area that the station will reserve. The reserve is made later by `StationRail.reconcile`. Decide if the placement must refuse such a site. (any)
- **Edge with no segments:** `RailEdge.spline()` throws when an edge has no segments. The codec allows an empty `segments` list, so only a broken save can give this. Decide if the codec must refuse it. (any)
- **Layer blocks in the game:** Plan 2 step 6 (look at the blocks in the game, with a screenshot) is not done. See `docs/to-be-tested.md`.

## Open items from railways plan 4

- **Cost on the edge:** The mod does not save the cost of a line. `/civ rail edges` shows the length. The cost is in the chronicle of the village. (plan 6 or later)
- **Several lines at one node:** `RailClosedCells` closes the cells near all existing edges, including the cells near the node of the new line. A second line from a node that already has a main line can fail with "no land route". (plan 5 or later)
- **Chunk index after cancel:** Closed in plan 5. `ChunkIndex.reindex` runs in `RailOrders.cancel`.
- **Chunk index after planning:** Closed in plan 5. `ChunkIndex.reindex` runs in `RailOrders.planned`.
- **Fitter in tight bays:** `RailSplineFitter` can return no curve when a route must turn sharply around an ocean bay. The edge then becomes `FAILED` with the reason "no curve fits the route". A smoothing step for the knots can fix this.
- **Planner on one level:** The planner always reads the overworld. A node in another dimension is not supported.
- **Noise probe threads:** `NoiseTerrainProbe` calls the chunk generator from a pool thread. Check that this is safe for all generator types, for example modded ones.

## Open items from railways plan 5

- **Frontier claims test:** No game test checks that rail builder bodies claim the items of the frontier bucket near a player (`RailBuilderDispatch`). The check is in `docs/to-be-tested.md`.
- **Body far from the camp:** A rail builder body that is more than 64 blocks from its camp disappears and appears again at the camp after the respawn delay. A builder body that is more than 64 blocks outside the build radius of its village also disappears. This can surprise a player who leads a builder away.
- **Camp in an unloaded chunk:** `RailCamps.spot` gives the raw curve point when its chunk is not loaded. The body then waits until the chunk is loaded.
- **Small stamp windows:** The voxelizer runs for each new window of built distance. With slow builders this is about one small window for each entry every 20 ticks. Measure the cost on a long line.
- **Lantern on a diagonal tunnel:** A tunnel lantern goes in a column with an offset of at most 0.5. A diagonal tunnel can have no such column in a slice, so that slice gets no lantern.

## Open items from railways plan 6

- **No frustum culling:** `RailTrackRenderer` culls track windows by distance only. Windows behind the camera are still submitted. Add a frustum check if the frame time is high.
- **No join game test:** No game test checks that a player who joins gets all edges. The check is in `docs/to-be-tested.md`.
- **Light per window:** A window of 32 blocks uses the light of its centre. A track that goes into a tunnel can show the wrong light near the tunnel mouth.

## Open items from railways plan 7

- **Train has no body:** Trains exist only in the simulation. No entity or model moves on the track yet. The train model work of the user is separate.
- **Rider limit not used:** `TrainState.maxDistance` exists, but nothing sets it. It is for a player who rides a train into unloaded chunks.
- **Shared platform after turn back:** A train that turns back and finds no free platform at its origin takes its old platform edge, which another train can hold.
- **Train price:** A train costs nothing. Add a coin cost to `/civ rail train buy` if the game needs it.
- **Game test regression from plan 7 (open, important):** Full game test runs on `e94f139` fail many `reputation_game_test_*` tests ("villages discovered at the bell ... was 0 on tick 0"), and also `growth_commands_game_test_on_off_toggles`, `behaviour_game_test_sleeps_in_bed_at_night` and `behaviour_game_test_flees_from_zombie`. The failed set changes between runs (8 and 14 failures). Each test passes alone. Full runs on `cd11939` (2 runs), `30e9b69` (end of plan 5) and `a7cf506` (end of plan 6) show only the known door test and one known flake. So a plan 7 commit (`d4828fe` to `341351f`) causes it. No exception from the mod is in the log. Next step: bisect `947a859` and `aa2f586` with full runs, then look for state that leaks between tests (for example a village that `Villages.containing` finds at the bell).
- **Guard in the order layer:** The station guard is in `BuildActions`. A future caller of `ConstructionOrders.upgrade` or `demolish` must also check `RailRules.stationBusy`.

## Open items from the audit of 2026-12-12

See `docs/audit-2026-12-12.md` for the scenarios.

- **Clock jump:** Closed. `Simulation.advanceAtMostOneDay` limits the forward step to one day per tick, and the rest catches up on later ticks (ADR 0025).
- **Other villages:** Closed. `PlacementValidator.overlapsOtherVillage` rejects a footprint that overlaps a building, a job or the centre of any other village. `PlacementService.evaluate` adds `OTHER_VILLAGE`, and `PlacementValidatorTest` and `PlacementGameTest` cover it.

## Royal screen client shortcuts

The royal screen is built in Java with owo components, not in XML templates (owo 0.13 names differ from the plan). `ThemeLintTest` scans the screen sources for literal colours instead of XML. Known gaps against the plan and the visual target:

- The theme has colours only. It has no texture or font tokens, and no placeholder PNGs. Panels are flat colour surfaces.
- The village card has no villager face. The map and the bars have no icons.
- The tax control uses minus and plus buttons in steps of 0.05, not a slider.
- The demolish confirmation shows `Demolish? Click again`, with no coin or approval figure, because the view has no such figures.
- A part update rebuilds the open section, so a scroll position can jump.
- The `Crown` button is always disabled, because the screen opens only for a ruler.
- `Theme` caches per era and does not reload with resource packs.
- No client game test for screenshots (`enableClientGameTests = false`). See `docs/to-be-tested.md`.

## Trader job target has no trade rule

Closed. A TRADER job fills only with a citizen that has trade data (ADR 0022). The royal screen can show the trader target as editable.

## Builder reach may miss high roof items

The builder stops within `builderReach` (3.5 blocks) of the item. The distance is from the feet. A high roof item (town hall level 2, layer 4) may stay out of reach. The builder then waits for the grace time each time. Not confirmed. Fix: measure the distance from the eye, or walk to a spot below the item.

## Config file keeps old defaults

owo writes `config/civilizations.json5` with the defaults of the first run. A player who ran the game before the 64 block radius change keeps `initialBuildRadius` and `discoveryRadius` at 32 until the file is edited or deleted. The game test run writes its own config with `discoveryRadius` 32, because the test sites are less than 64 blocks apart.

## Full game test run hang: fixed (2026-12-13)

Cause: the game test runner waits until all chunks of a test structure have their entities loaded. Tests that ran in the same tick unforced chunks (`ForcedChunks.release`, `TestVillages.release`, `GrowthSite.close`, `Fixture.forget`). Those chunks were also forced by the runner for neighbour tests that had not started. The chunks unloaded, and no code forced them again. The neighbour tests then waited without end. The affected tests were the 9 tests of `builder_dispatch_game_test`, `executor_game_test` and `citizen_entity_game_test_trade_data_round_trips`.

Fix: the tests never unforce chunks. The runner unforces all chunks at the end of each batch. `ForcedChunks.force` only forces. The earlier reference count of `ForcedChunks` could not know about chunks that the runner forced, so it was not enough.

`LogTestLifecycleMixin` also logs `TESTWAIT` with the chunk status for each test that waits for its chunks. If a hang shows again, read these lines first.

## Game tests that fail in some full runs

Status on 2026-12-14, branch `railways` and `main` (d596dea):

- `executor_game_test_door_and_bed_halves_survive` ("lower door half on tick 0") fails on `main` alone and in a full run. It is not a flake: the test is broken. Fix open.
- In full runs, the set of failed tests changes from run to run. One full run on `main` failed `behaviour_game_test_returns_into_village`, `citizen_bodies_game_test_missing_body_respawns_after_delay` and the door test. One full run on `railways` failed `builder_dispatch_game_test_builder_tears_down_tall_tower_from_ground` and the door test. The tower test passes alone on both branches.

`reputation_game_test`: closed. The cause was not the floor. `ReputationListeners.villageAt` first looks for a village that contains the event position. A village from a test that runs at the same time in the default batch captured the event, so no village was found at the bell. The 17 tests now use their own test environment `civilizations:reputation`, which is its own batch. Three full runs after the change had no reputation failure.

Overlapping villages: closed. `Villages.containing` returns the village with the nearest centre among the villages that contain the position. `VillagesTest.severalVillagesPickNearest` and `containingPrefersLowerIdOnTie` cover it.

`behaviour_game_test_returns_into_village` ("distance 10.0 at tick 400"): cause found, fix open. Temporary logging at ticks 5, 50, 200 and 399 (removed again) gave this. In every failing run the chunk of the body is not entity ticking for the whole test (`isPositionEntityTicking` false, `onGround` false, no goal running, position never changes). The village, the goals and the navigation are fine. In passing runs the chunk is not entity ticking at tick 5 and is ticking by tick 50. `StayInVillageGoal` (priority 5) beats `WaterAvoidingRandomStrollGoal` (priority 7), so the goal priority is not the cause. `TestVillages.floor` forces the chunks of the test area, but in a failing run they do not reach entity ticking. Forcing the body chunk again on every tick of the test did not fix it (2 failures in about 6 runs). The failure rate is about 1 in 4 runs. Next step: find why a forced chunk does not reach entity ticking in this batch (the runner unforces chunks at the end of the previous batch, which may race with the force of this test). The test already has its own batch, and no other mob is near the body. In a failing run the body does not move, `activity` is IDLE and the navigation is done. In another run the body walked away from the village. The test passes alone and in some full runs. A forced-chunk refresh after 10 ticks did not fix it. Next step: log which goal runs in the body at tick 50, 200 and 400, and check `StayInVillageGoal` against `WaterAvoidingRandomStrollGoal`.
