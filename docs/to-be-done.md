# To be done

This file lists the work that plan 6 still needs. Items marked **author** need a structure template or a decision from you. Items marked **code** are code work still open. Items marked [x] are done.

## Author work: structure templates

- [x] Templates for the outpost, the bunkhouse, the lumber camp and the mining camp exist and are baked.
- [ ] **author** Build `src/main/templates/refinery/level_1.txt`, `level_2.txt`, `level_3.txt`. Put a lava furnace block in each level.
- [ ] **author** Run `./gradlew.bat bakeTemplates` after each template is saved.

## Author work: game tests

- [x] `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:claim*"` tests the claim, the outpost, the camps and the link.
- [ ] **author** Run the same command with `refinery*` once the refinery tests exist.
- [ ] **author** Run `-PgameTestFilter=civilizations-gametest:road_links*` once the road order exists.

## Author decisions

- [ ] **author** Rich wood gives 150 % of the lumber camp rate (`CampStep.RICH_WOOD_PERCENT`). Confirm, or give rich wood its own camp definition.
- [ ] **author** Outpost build radius is 32 (`Claims.OUTPOST_BUILD_RADIUS`). It was 12, but a bunkhouse and a camp do not fit in 12. Confirm.
- [ ] **author** Outpost names are "Outpost <id>". Choose a naming rule.
- [ ] **author** Energy limit 6600, lava bucket 66, hamlet distance 400, town coins 100, town citizens 15, house points 8, idle days 14 and the service thresholds are constants in code. The project rule says config values belong in `CivConfigModel`. Decide where each one goes.
- [ ] **author** A link opens as a trail when an outpost holds its land (ADR 0061). It needs no road blocks. Confirm, or require a "Build road" order first.

## Code: Task 2 (outposts and claims)

- [ ] **code** `Claims.cancel` does not salvage the blocks of an outpost.
- [x] Claim order in the Resources tab (`ClaimActions`). The realm map shows the icon of free resource land.
- [x] Refusal tests: `ClaimRefusalTest` and `ClaimGameTest`.

## Code: Task 3 (camps)

- [ ] **code** `CampWorkGoal`: citizens walk to a work marker near a player.
- [ ] **code** Camp placement check against the land (`CampStep` refuses production on the wrong land, but placement is not checked).
- [x] An outpost orders its bunkhouse and its camp without the ruler (`OutpostService`).
- [x] A camp on free resource land also claims the land (`CampClaims`, ADR 0084).

## Code: Task 4 (links)

- [x] Route search (`RoadRoute.find`) and link assignment (`RoadRoute.assign`): 7 tests.
- [ ] **code** World terrain adapter for the route search. Use the noise probe (`NoiseTerrainProbe`). Do not load chunks.
- [ ] **code** A changed path block in a loaded chunk sets the link to `BROKEN` and starts a new search.
- [ ] **code** "Build road" order: 1 coin for 2 blocks, a builder backlog item, then `WORKING` when the road is built.
- [x] `Simulation` calls `LinkStep.run` in each step.
- [ ] **code** `TrainCargo.load` takes all goods of an outpost without an order.
- [ ] **code** `CartEntity` and `CartRenderer` (cosmetic, one cart per road shipment near a player).

## Code: Task 5 (refinery and energy)

- [ ] **code** Lava bucket use on a refinery furnace block (game side). `Energy.store` exists but nothing calls it.
- [ ] **code** Refinery templates (author work above) are needed before the refinery works in game.
- [ ] **code** Game tests `lavaBucketAddsEnergy` and `foreignPlayerCannotAddLava`.

## Code: Task 6 (public services)

- [x] Crown day stored on the kingdom (`Kingdom.crownedDay`, saved as `crowned_day`).
- [x] Approval reads the crown and whether a working line joins another village.
- [x] A missing service stops new houses (`GrowthNeeds.need(..., servicesMissing)`); food and storage still grow.
- [ ] **code** `ApprovalSection` lists each missing service in words (needs `en_us.json` keys).
- [ ] **code** `Hints` mentions the services.
- [ ] **code** `generatedSettlementsMissNothing` (20 seeds) test.
- [ ] **code** Measure the cost of `connectedByRail` and `Kingdoms.of` in the daily approval step. It runs for each village every tick.

## Code: Task 7 (station towns)

- [ ] **code** At 8 growth points the hamlet orders a house (it only logs "a house is due" now). Wire the order and the parent payment.
- [ ] **code** A new town orders its town hall and places a bell at the station.
- [ ] **code** The "goods moved this week" value resets on day 7, not as a rolling window.
- [ ] **code** Game test `hamletHouseIsBuiltAtTheStation`.

## Code: Task 8 (screens)

- [x] Resources data (`ResourcesViews`): settlement goods, energy, outposts and links.
- [x] Resources tab (`ResourcesSection`) and links on the realm map (green working, red broken, grey no route).
- [x] Lang keys for the resources tab and the link states.
- [x] The "Claim" button in the resources tab.
- [ ] **code** The "Build road" button in the resources tab.
- [ ] **code** `brokenLinkSaysWhy` test (the broken reason is on the screen; the test is not written).
- [ ] **code** Play test of the screen (recorded in `docs/to-be-tested.md`).

## Plan 7 (flags and politics)

- [ ] **author** Flag texture: `assets/civilizations/textures/item/settlement_flag.png`. The item uses the iron ingot as a placeholder.
- [ ] **author** Royal screen: show the flag layout and the amount for the player in `RealmSection` and `PreCrownScreen` (Plan 7 Task 1, Ruling 72). A placeholder text line is planned.
- [ ] **author** Settlement structures for flag villages, if they must be different from the usual town hall.
- [x] **code** Plan 7 Task 2: right-click planting, the place rule, the flag block and its return (`FlagPlanting`, `FlagGround`, ADR 0064).
- [x] **code** Plan 7 Task 2: a new flag settlement orders its first street and its town hall (`FlagTownService`). Automatic growth starts when the town hall exists.
- [ ] **code** Plan 7 Task 2: the flag preview screen, `Settlers` bodies that walk to the flag (now they appear at the flag), and the reputation loss (-30) in each kingdom that loses land.
- [ ] **code** Plan 7 Task 2: `Territory` reads the flag sites. Now a flag settlement owns no land on the map.
- [ ] **code** NPC kings plant a flag without a terrain check. The position is always 401 blocks east of the capital.
- [ ] **code** Plan 7 Task 2: `Flags.preview` uses `Territory` for the real chunks and the lost land (Ruling 76).
- [ ] **code** Plan 7 Task 3: `Relations.Borders` uses `Territory` for common borders and contested land (Ruling 77). Raise the land-taken event (-40) from the flag planting.
- [ ] **code** Plan 7 Task 4: NPC king rules 2 to 4 (targets, first public service, free resource land with road links) and the staggered daily ticks (Ruling 78).
- [x] **code** Plan 7 Task 4: the worldgen check `kingdomSurvivesAYear` (5 kingdoms, 365 days).
- [ ] **code** Plan 7 Task 5 Minecraft side: the annex offer button at the lectern and bell of a capital, the game test `offerAtTheCapitalWorks`, `Territory` reads `Kingdom.heldCells`, claims and links join the annexed kingdom (Ruling 79).
- [ ] **code** Plan 7 Task 6 Minecraft side: the exile state (guards attack, civilians ignore, one day for a citizen the exile hurt), the exile fine at 4 times the price, the game tests `guardsAttackAnExile`, `civiliansIgnoreAnExile`, `inventoryStays` (Ruling 80).
- [ ] **author** Kingdom name list for flag kingdoms (the placeholder is "Kingdom n").
