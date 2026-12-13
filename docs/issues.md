# Issues

## Open items from the final review of plan 2

- **Container rule:** Closed. A take costs reputation only when the player carries more items at close (ADR 0023). A player who takes own smelted output in a village can still lose reputation. The author may change the rule.
- **Commands:** The advance test leaks a day into the shared state. No test asserts the text of the red message. The villager test radius can catch the villagers of neighbours. `DebugOverlay.show` still draws the nearest village at any distance. Other commands can still throw `IllegalStateException` out of the command framework, for example `CoinsCost.pay`. (any)
- **Daylight gamerule:** Closed. The simulation follows server ticks when `advance_time` is off (ADR 0024).

## Open items from plan 3

- **Ghost render:** The ghost draws tinted translucent cubes for every exposed template face, not the translucent block models. Switch to block models when the 26.2 render API for tinted translucent block parts is clear. (plan 5 or later)
- **Placement HUD:** The HUD takes the demolition cost and approval drop from the start payload. A config change takes effect at the next server start. (any)
- **Legacy scan test:** `LegacyScan.pieces` has no automated test with a real village. `/place structure` does not record structure references, so the scan cannot find that village. Check it by hand with `/civ crown` in a generated village, or add a test with a generated world. (any)

## Open items from the audit of 2026-12-12

See `docs/audit-2026-12-12.md` for the scenarios.

- **Clock jump:** A forward jump of the overworld clock (`/time add`) runs all missed simulation steps in one tick, with no limit. The server can stop on the watchdog. Limit the forward step in `SimClock.simTime`. (any)
- **Other villages:** Placement checks only the buildings and jobs of the ruled village. A ruler can build over the buildings of a near village. Reject overlaps with any other village. (any)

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

`reputation_game_test`: closed. The cause was not the floor. `ReputationListeners.villageAt` first looks for a village that contains the event position. A village from a test that runs at the same time in the default batch captured the event, so no village was found at the bell. The 17 tests now use their own test environment `civilizations:reputation`, which is its own batch. Three full runs after the change had no reputation failure.

Open game defect found by the reputation fix: `Villages.containing` returns the first village whose radius contains the event position. Two villages near each other (radius 64 or more) overlap. An event near village B can then go to village A. Fix: choose the village with the nearest centre. Add a unit test with two overlapping villages. (any)

`behaviour_game_test_returns_into_village` ("distance 10.0 at tick 400"): open. The cause is not the floor. The test already has its own batch, and no other mob is near the body. In a failing run the body does not move, `activity` is IDLE and the navigation is done. In another run the body walked away from the village. The test passes alone and in some full runs. A forced-chunk refresh after 10 ticks did not fix it. Next step: log which goal runs in the body at tick 50, 200 and 400, and check `StayInVillageGoal` against `WaterAvoidingRandomStrollGoal`.
