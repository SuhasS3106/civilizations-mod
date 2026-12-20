# To be done

This file lists the work that plan 6 still needs. Each item says what is missing and what unblocks it. Items marked **author** need a structure template or a decision from you. Items marked **code** are code work that I did not finish.

## Author work: structure templates

- [ ] **author** Build `src/main/templates/outpost/level_1.txt`. Size: `docs/template-dimensions.md`. Unblocks outpost placement and `OutpostGameTest`.
- [ ] **author** Build `src/main/templates/bunkhouse/level_1.txt`. Unblocks the bunkhouse.
- [ ] **author** Build `src/main/templates/lumber_camp/level_1.txt`. Put a `work` marker at a log pile.
- [ ] **author** Build `src/main/templates/mining_camp/level_1.txt`. Put a `work` marker at a stone pile.
- [ ] **author** Build `src/main/templates/refinery/level_1.txt`, `level_2.txt`, `level_3.txt`. Put a lava furnace block in each level.
- [ ] **author** Run `./gradlew.bat bakeTemplates` after each template is saved.

## Author work: game tests

- [ ] **author** Run `./gradlew.bat runGameTest -PgameTestFilter=civilizations-gametest:outpost*` once the outpost template exists.
- [ ] **author** Run the same filter with `camp*` and `refinery*`.
- [ ] **author** Run `-PgameTestFilter=civilizations-gametest:road_links*` after the road code below is done.

## Author decisions

- [ ] **author** Rich wood gives 150 % of the lumber camp rate (`CampStep.RICH_WOOD_PERCENT`). Confirm, or give rich wood its own camp definition.
- [ ] **author** Outpost build radius is 12 (`Claims.OUTPOST_BUILD_RADIUS`). Confirm.
- [ ] **author** Outpost names are "Outpost <id>". Choose a naming rule.
- [ ] **author** Energy limit 6600 and lava bucket 66 energy are fixed in `Energy`. The plan says amounts belong in a definition or settings. Decide where they go.
- [ ] **author** Hamlet distance 400, town coins 100, town citizens 15, house points 8 and the 14 idle days are fixed in `StationTowns`. The plan says amounts belong in settings. Decide where they go.
- [ ] **author** Public services timings (20 citizens for a storehouse, and so on) are fixed in `PublicServices`. Decide where they go.
- [ ] **author** `KingdomSettings` is not used by the link or station code. The plan named it. Decide if the link rules need a setting.

## Code: Task 2 (outposts and claims)

- [ ] **code** `Claims.cancel` does not salvage the blocks of an outpost. Blocks stay in the world.
- [ ] **code** `BuildActions` and the map do not start a claim yet. The order flow needs `Claims.start` and a camp order.
- [ ] **code** The refusal tests of `Claims.start` (not resource land, too far, parent cannot pay, not enough builders) need a `WorldPlanView` fixture.
- [ ] **code** The first outpost building is paid from the parent through `ConstructionOrders` funds. Check this in the game.

## Code: Task 3 (camps)

- [ ] **code** `CampWorkGoal` (citizens walk to a work marker near a player) is not written.
- [ ] **code** `CitizenSchedule`, `CitizenLooks` and `JobTargets` do not yet know `CAMP_WORKER` beyond the profession mapping.
- [ ] **code** Camps are not checked against the land on placement. `CampStep` refuses production on the wrong land, but the placement check is missing.

## Code: Task 4 (links)

- [ ] **code** `RoadLinks`: the path search (on the planner pool, up to 60,000 blocks, steps of one block). Needs `RoadPlanner` with a two-point method.
- [ ] **code** A changed path block in a loaded chunk sets the link to `BROKEN`, and a new search starts. Needs a block listener.
- [ ] **code** The "Build road" order (1 coin for 2 blocks, builder backlog items) and the `NO_ROUTE` state.
- [ ] **code** `TrainCargo.load` takes all goods of an outpost without an order. Not written.
- [ ] **code** `CartEntity` and `CartRenderer` (cosmetic only, one cart per road shipment near a player).
- [ ] **code** `LinkStep.run` takes `(state, fromTick, toTick)`. The plan named `KingdomSettings` as a parameter. The link rules need no settings today.
- [ ] **code** Links are not run from the daily loop yet. Add the `LinkStep.run` call in `Simulation`.
- [ ] **code** Links have no rail travel time of their own. Rail uses the road time.

## Code: Task 5 (refinery and energy)

- [ ] **code** The lava bucket use on a refinery furnace block (game side). `Energy.store` exists but nothing calls it.
- [ ] **code** The treasury section shows wood, ore, metal and energy. Not done.
- [ ] **code** The refinery building definition is in place, but its templates are missing (see author work).
- [ ] **code** `refinery` is a stub until a template exists; the game test `lavaBucketAddsEnergy` and `foreignPlayerCannotAddLava` are not written.

## Code: Task 6 (public services)

- [ ] **code** `Simulation` calls `Approval.target(village, config)`. The crowned capital is not passed (`playerRuled`, `daysSinceCrown`). The rail rule needs them. Add `Kingdom.crownedDay`.
- [ ] **code** `railToAnother` is always `false`. The rail network check is not written.
- [ ] **code** `GrowthNeeds` does not hold back `BEDS` while a service is missing. The rule "a missing service stops new houses" is not in the code.
- [ ] **code** The approval section lists each missing service in words. Not done (needs `en_us.json` keys).
- [ ] **code** `Hints` does not mention the services yet.
- [ ] **code** `generatedSettlementsMissNothing` (20 seeds) is not written.

## Code: Task 7 (station towns)

- [ ] **code** At 8 growth points the hamlet should order a house. Right now the outpost only logs "a house is due". Wire the order and the parent payment.
- [ ] **code** A new town should order its town hall and place a bell at the station. Not done.
- [ ] **code** The "goods moved in the last 7 days" value resets on day 7, not as a rolling window.
- [ ] **code** The idle stop (growth stops after 14 idle days) is in place. The game test `hamletHouseIsBuiltAtTheStation` is not written.

## Code: Task 8 (screens)

- [ ] **code** `RealmViews` does not build the `ResourcesPart` yet. `RealmModel` stores it but nothing reads it.
- [ ] **code** `ResourcesSection`: wood, ore, metal and energy, outposts and links (client screen).
- [ ] **code** The map draws links as lines (green working, red broken).
- [ ] **code** The orders "Claim", "Build road" and "Add camp" in the new section.
- [ ] **code** `en_us.json` keys for the new screen text and "why the link is broken".
- [ ] **code** `brokenLinkSaysWhy` test.
