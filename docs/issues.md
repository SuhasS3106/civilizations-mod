# Issues

## Open items from the final review of plan 2

- **Reputation listeners:** No test covers the `ServerPlayerMixin` injections. The tests call `ContainerWatcher` directly. (any)
- **Container rule:** The net-count rule gives a false penalty for a hopper drain. A player who takes their own smelted output in a village loses reputation. The author must decide the rule. (author)
- **Bell:** `ruledBy` uses `findFirst`, so only the first village can be a seat. (after the slice)
- **Commands:** The advance test leaks a day into the shared state. No test asserts the text of the red message. The villager test radius can catch the villagers of neighbours. `DebugOverlay.show` still draws the nearest village at any distance. Other commands can still throw `IllegalStateException` out of the command framework, for example `CoinsCost.pay`. (any)
- **Daylight gamerule:** The simulation stops when the daylight cycle gamerule (`advance_time`) is off, because the overworld clock is the time source. The author must decide and record the answer. (author, plan 3)

## Open items from plan 3

- **Ghost render:** The ghost draws tinted translucent cubes for every exposed template face, not the translucent block models. Switch to block models when the 26.2 render API for tinted translucent block parts is clear. (plan 5 or later)
- **Placement HUD:** The HUD takes the demolition cost and approval drop from the start payload. A config change takes effect at the next server start. (any)
- **Legacy scan test:** `LegacyScan.pieces` has no automated test with a real village. `/place structure` does not record structure references, so the scan cannot find that village. Check it by hand with `/civ crown` in a generated village, or add a test with a generated world. (any)

## Open items from the audit of 2026-12-12

See `docs/audit-2026-12-12.md` for the scenarios.

- **Clock jump:** A forward jump of the overworld clock (`/time add`) runs all missed simulation steps in one tick, with no limit. The server can stop on the watchdog. Limit the forward step in `SimClock.simTime`. (any)
- **Other villages:** Placement checks only the buildings and jobs of the ruled village. A ruler can build over the buildings of a near village. Reject overlaps with any other village. (any)

## Trader job target has no trade rule

A TRADER job target fills with any citizen that is not a nitwit, also with no trade data. The trader earns the levy with no trades. The royal screen shows the trader target as read-only until the author decides the rule.

## Builder reach may miss high roof items

The builder stops within `builderReach` (3.5 blocks) of the item. The distance is from the feet. A high roof item (town hall level 2, layer 4) may stay out of reach. The builder then waits for the grace time each time. Not confirmed. Fix: measure the distance from the eye, or walk to a spot below the item.

## Full game test run can hang in batch 2

In about half of 8 full runs on 2026-12-13, `runGameTest` did not finish. The last batch (31 tests) stayed with about 10 tests that never ended. The log shows no error. The runs happened while other Gradle runs used the machine. `citizen_bodies_game_test_respawns_in_own_bed` failed in 4 of 5 full runs that did end, and passed alone. Find the stuck tests: print the names of the tests that are still running after a time limit.

## Config file keeps old defaults

owo writes `config/civilizations.json5` with the defaults of the first run. A player who ran the game before the 64 block radius change keeps `initialBuildRadius` and `discoveryRadius` at 32 until the file is edited or deleted. The game test run writes its own config with `discoveryRadius` 32, because the test sites are less than 64 blocks apart.

## Behaviour test stalls: probable cause fixed

`TestVillages.release` and `GrowthSite.close` unforced chunks that tests next to them still needed. The floor of one test is 53 blocks wide, so it overlaps its neighbours. A body in an unforced chunk stops moving, and `areEntitiesLoaded` is false there. This also caused `citizen_bodies` "no body yet" failures. `ForcedChunks` now counts the forcing tests of each chunk. After the change, 10 filtered `behaviour*` runs and 3 full runs had no failure. Before, the rate was about 1 in 8. If a stall shows again, this entry is wrong: check the chunk status at the body.



## Full game test run hang: which tests stay stuck (found 2026-12-13)

The game test run now logs `TESTBEGIN`, `TESTSTART` and `TESTEND` for each test (`LogTestLifecycleMixin`). In a full run, batch 1 of `minecraft:default` stopped with 9 tests that began but never started, and the batches after it never ran. Every test that started also ended. The 9 tests are:

- `builder_dispatch_game_test`: `builder_beside_its_item_is_not_walled_in`, `builder_standing_on_its_item_is_not_walled_in`, `builder_under_aroof_stays_below_it`, `items_apply_in_order_after_the_builder_arrives`, `tasks_clear_when_the_player_leaves`.
- `executor_game_test`: `broken_block_gives_no_credit`, `catch_up_respects_budget`, `unloaded_chunk_waits`.
- `citizen_entity_game_test_trade_data_round_trips`.

Probable cause (not confirmed): a test never reaches its start because the chunks of its structure are not loaded. The tests `executor_game_test_unloaded_chunk_waits` and the builder tests change forced chunks. Next step: log the chunk status of the test origin in `TESTBEGIN`, and check which test unloads it.
