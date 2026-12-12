# Issues

Open items from the final review of plan 1 (simulation core). Fix them in the plan that touches the code.

- **Reputation decay** moves 1 point for each call and `Village` has no last-contact field. Decay by `max(0, days − reputationDecayDays)` in one call, and store the last contact. (plan 2)
- **Stockpile base capacity** starts from `SimConfig.defaults()` in `Village`, not the loaded config, until the first building completes. Set it from the config at the crowning. (plan 2)
- **Food is not data-driven:** `DailyStep` counts a hardcoded wheat field id. `Effects.foodPerDay` and `Effects.jobSlots` are not used. Drive food from building effects. (plan 2)
- **Equivalence tests** do not cover approval events, strikes or emigration under fast-forward. Add a low-approval village to `SimulationTest`.

## Open items from the final review of plan 2

- **Labour multiplier:** `Simulation.setLabourMultiplier` accepts NaN and Infinity. The commands bound the value. (any)
- **Missing tests:** `SimClock` with pause and a backward clock, and the four-argument restore. `VillagesTest` tie and several-village cases. A fixture with a dead citizen. (any)
- **Chronicle size:** The chronicle loads past `CHRONICLE_SIZE`. Load it through `log`, or cut it. (any)
- **Build guard:** The build removes the `check` to `runGameTest` dependency with a string match. Add a guard that fails when the match finds nothing. (any)
- **Save path:** `CivSavedData.load` builds the save path by hand. (any)
- **Definitions:** The static `DEFINITIONS` holder needs an ADR, or it must move to a per-server object. `Map.copyOf` loses the order, and the catalogue of plan 5 needs a stable order. The type keys are in both `knownKey` and the switch. No test covers a bad file that is skipped, or an id that does not match. A negative `min` and `buffer` are accepted. (plan 5 for the order, any for the rest)
- **Reputation listeners:** No test covers TRADE, HURT_VILLAGER, KILL_GOLEM, the wandering trader, the `ServerPlayerMixin` injections or the clearing on disconnect. `HeroWatcher` has no test. Write that test with the raids work. `HeroWatcher` has a side effect inside `filter`. The surface test hard-codes the y value. The same-tick `openMenu` heuristic can use the wrong key with other mods. A player who takes an item and then disconnects avoids the container penalty. (plan 4)
- **Container rule:** The net-count rule gives a false penalty for a hopper drain. A player who takes their own smelted output in a village loses reputation. The author must decide the rule. (author)
- **Bell:** A creative withdrawal destroys the overflow coins. Spectators are not blocked. The bell has no overworld check. `ruledBy` uses `findFirst`, so only the first village can be a seat. No game test covers a small-balance withdrawal. (plan 5, and after the slice for `ruledBy`)
- **Commands:** The advance test leaks a day into the shared state. No test asserts the red message. No test covers these paths: no village nearby, the console source, `rep set` and `rep add`, `approval set`, `advance` with ticks, the over-limit advance, and explicit ids. The overlay test asserts nothing that a player can see. The villager test radius can catch the villagers of neighbours. `onVillage` catches `IllegalStateException` too broadly. The overlay packet volume has no cap. `VillagerConversion.records` has an unused `SimConfig` parameter. The crown command tries `ruledBy` first, which gives a confusing message. The default village choice has no distance limit. No automated test covers the long-range overlay particles. (any)
- **Daylight gamerule:** The simulation stops when the daylight cycle gamerule (`advance_time`) is off, because the overworld clock is the time source. The author must decide and record the answer. (author, plan 3)

## Open items from plan 3

- **Ghost render:** The ghost draws tinted translucent cubes for every exposed template face, not the translucent block models. Switch to block models when the 26.2 render API for tinted translucent block parts is clear. (plan 5 or later)
- **Placement HUD:** The HUD takes the demolition cost and approval drop from the start payload. A config change takes effect at the next server start. (any)
- **Legacy scan test:** `LegacyScan.pieces` has no automated test with a real village. `/place structure` does not record structure references, so the scan cannot find that village. Check it by hand with `/civ crown` in a generated village, or add a test with a generated world. (any)

## Open items from the audit of 2026-12-12

See `docs/audit-2026-12-12.md` for the scenarios.

- **Clock jump:** A forward jump of the overworld clock (`/time add`) runs all missed simulation steps in one tick, with no limit. The server can stop on the watchdog. Limit the forward step in `SimClock.simTime`. (any)
- **Other villages:** Placement checks only the buildings and jobs of the ruled village. A ruler can build over the buildings of a near village. Reject overlaps with any other village. (any)
- **Fewer levels:** After a data pack reload with fewer levels, `SeatLocator.ledger` and `PlacementService.blocksOf` throw `IndexOutOfBoundsException` on each block use of the ruler. Read the level through a safe helper. (any)

## Upgrade can overlap another village

`PlacementValidator.validateUpgrade` does not check the other villages. Only `evaluate` and `confirm` do. Fix: call `overlapsOtherVillage` for the new footprint of an upgrade.

## Builder reach may miss high roof items

The builder stops within `builderReach` (3.5 blocks) of the item. The distance is from the feet. A high roof item (town hall level 2, layer 4) may stay out of reach. The builder then waits for the grace time each time. Not confirmed. Fix: measure the distance from the eye, or walk to a spot below the item.

## Reached flag marks old claims

`NearWork.reached(citizenId)` marks every claim of the citizen. After a body respawn, the old claim can be marked reached with no body at the item. Fix: pass the index of the current task.

## Behaviour game tests are unstable

`BehaviourGameTest` (flees, sleeps, farming, returns, wall) fails on some runs, also on main before the builder dispatch commit. Citizen bodies sometimes do not move. The cause is not found. Fix: find out why the bodies do not tick, then remove the `setupTicks` windows.
