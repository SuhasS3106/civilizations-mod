# Issues

## Speed of a near battle (2027-01-01)

- **`twelveAgainstTwelveTakesLessThanFiveMilliseconds` fails on a busy machine.** The limit is 5 ms. On a quiet machine, the median of four runs is 4.4 ms on `a9b9ee1f` (before step 6) and 4.4 ms on `7544d4ba` (steps 6 to 8), so these steps did not make a battle slower. Single runs of 5.0 and 5.2 ms occur also on a quiet machine. With other tests at the same time, a run takes 5.0 to 12 ms. `check -PwithoutSpeedTests` leaves this test out. Next step: use the median of some runs in the test, or make the battle faster.

## Military complex (2027-01-01)

- **The larger area of a complex can touch the area of a settlement.** `Complexes.enlarge` changes the radius from 112 to 144 blocks and does not compare it with other building areas. The nearest place gets a new building. Next step: refuse an enlargement that overlaps.
- **The anger of a player kingdom stays after a removal.** `Removals` keeps no record for a kingdom with a player as its ruler. The anger about a base becomes smaller each day only.

## Shared railways (2027-01-01)

- **A shared line cannot get more tracks or branches.** The price of the new work needs a second agreement. Next step: let the deal ask the partners for each new order.
- **A deal has no command.** Only the rail screen makes and answers proposals.
- **The client does not check the distance of a proposal.** The server refuses a line that is too long, but the button is active. Next step: use `RailForms.problem` for foreign stations, without the check for a second line.

## Rail crossing test (2027-01-01)

- On `a1d810bf` and `31317992`, `routeCrossingMiddleOfExistingLineFails` expects FAILED and gets QUOTED on tick 5. The lines meet at 90 degrees. Step 3 permits a safe crossing. Check the height and the reservation of the crossing in the fixture before changing the test.

## Game tests (2026-12-29)

- **Two reputation tests always fail.** `golemRepairCountsOnceForOneClick` gets 7 and not 5, and `surfaceKillNearBellGivesReputation` gets 10 and not 3. Closed on 2026-12-30: the tests were out of date. Commit `3db0aea3` increased the reputation amounts, but these two tests kept the old numbers. The tests now read the amounts from the configuration.
- **One test of the remote view fails in some runs.** `entitiesNearTheEyeAreTracked` waits 25 ticks for a far chunk, and on a slow run the entity is not in the level yet (`inLevel=false`). It failed in 1 of 3 runs of commit `c2f5e4ec`, and also in some later runs. Next step: wait until the chunk is loaded, not for a number of ticks.

## Old worlds (2026-12-31)

- **The game forgets which hints a player saw.** `HintsSeen` registers its saved value only when the class is used for the first time, after the data of the player loads. The log says "Found unknown attachment type civilizations:hints_seen", also before 2026-12-31, and the value is lost. Thus, the welcome text and the hints can come again after each start. Next step: register the value in the start of the mod, and add a test that loads it.

## Vehicle overhaul part 6 (2026-12-28)

- **The carriers have no visible catapult rail and no visible cable.** Closed on 2026-12-28: the larger models show both ([ADR 0114](adr/0114-large-carriers-with-real-aircraft.md)).
- **A dock does not examine the water for a full carrier.** `DockFront.soundings` examines 23 blocks in front of the dock, but a jet carrier needs 40 blocks and a length of 120 blocks. Next step: examine the water for the largest ship that the dock can make, or refuse the ship.
- **Aircraft go through each other on the deck.** Closed on 2026-12-29 for aircraft with a player as the pilot ([ADR 0119](adr/0119-collisions-damage-vehicles.md)). Aircraft of the computer still go through each other.
- **A drone that starts below a roof flies through the roof when it returns.** `DroneFlight.back` goes straight down to the start place and does not check blocks. Next step: stop above the roof and give the steering back to the player.
- **`/civ debug eye` leaves its armour stand in the world.** The command is only for tests. Next step: remove the armour stand at the end of the view.

## Vehicle overhaul part 5: seats (2026-12-27)

- **Closed vehicle models have no interior space for crew seats.** The models `armoured_car`, `armoured_train`, `battle_tank`, `bomber`, `bunker_gun`, `fighter`, `helicopter`, `infantry_carrier`, `jet_bomber`, `jet_fighter`, `modern_submarine`, `rocket_artillery`, `self_propelled_gun`, `submarine`, `tank` and `transport_plane` mark all crew seats as `inside` in `craft_seats.json` so riders are not drawn from outside. Open vehicle seats were generated from unit body dimensions without Blender renders because Blender is not installed in this build environment. Next step: verify open-vehicle seat visuals in-game or in Blender and add interior cutouts during model work.

## Decisions after the code audit (2026-12-27)

- **An aircraft cannot start from a carrier.** Closed on 2026-12-28: `AirBase` has an airfield form and a carrier form (ADR 0112).
- **The telegraph game test needed a second attempt in each full run.** Closed: the pole stood 16 blocks away, in the place of a neighbouring test, and that test changed the ground before tick 25. The pole now stands in the place of its own test. The code of the game was correct, and the changes S3 and S5 were not the cause.
- **Some game tests share the world state and need a second attempt in a full run.** Seen on 2026-12-27: `used_colour_is_refused`, `the_settlers_start_to_work`, `a_friend_opens_it_and_an_enemy_does_not` and `rail_builder_tells_the_railway_that_it_reached_its_work`. The cause is not examined. On 2026-12-28, one cause was found for `a_catapult_stone_damages_a_gate`: two tests used the same settlement number. `SiegeSite` now has its own range of numbers. The three `barrel_fire` tests also needed a second attempt.
- **A full run of the game tests is not reliable.** On 2026-12-28, the same code passed in one of three full runs. `network_soldier_stays_out_of_lava` failed most often: a soldier goes into the lava in some fights. It passed three times when only its group ran. Next step: find out if the soldier brain or the load of a full run is the cause.

## Soldier brains in mixed battles (2026-12-26)

- **Archers win less often as the first army of a battle.** The commander of the NPC king gave orders (hold, retreat) to the armies of a test. Its personality comes from the kingdom id, thus earlier results of the `brains.*` checks are not reliable. This is corrected: `Commander` ignores the armies in `armiesOfTheLastTest`. With the rules, 10 archers then won 8 of 40 near battles as the first army, 3 of 40 in a second run, and 26 of 40 as the second army. The cause of the remaining difference is not proved. The checks now change the order in each second battle. Next step: measure again.
- **The level 1 archer brain loses against swordsmen.** It won 0 of 40 near battles (`brains.archerAgainstTheOther1`). Two causes are corrected in the code: the archer did not decide again immediately after a shot, and the training arena did not agree with the game (speed of a step back, size of the open field). Next step: train again, then do the `brains.*` checks in Minecraft.
- **`ArenaTest.twelveAgainstTwelveTakesLessThanFiveMilliseconds` can fail.** One run gave a mean of 5.03 ms. It passed in the full run of 21:28 on 2026-12-26. It is not known if the code or the load on the machine caused the failure. Next step: run it on a machine without other work.

## Baseline test audit (2026-12-26)

- **Game test `army_life_game_test_strategy_needs_its_topic` is broken.** It failed in 3 of 3 isolated runs (`Expected strategies to be 13: was 14 on tick 0`). Fourteen strategy files exist in `data/civilizations/civ_strategy/` (`trench_defence.json` was added). Do not weaken the test without author approval.
- **Game tests that passed only on retry (flaky in full run):** `nether_road_game_test_soldiers_in_the_road_have_bodies_and_hit_back`, `growth_game_test_growth_waits_for_generated_chunks`, and `flag_game_test_the_settlers_start_to_work`.
- **Unit test failures (4 of 2,450, full run of 21:28 on 2026-12-26):**
  - `SeaSightTest.destroyerFindsASubmarineForItsFleet`: closed on 2026-12-27 (ADR 0090).
  - `BrainTest`, level `DRILLED`: it won 247 of 2,000 battles against `MILITIA`. A probable cause is that the files of level 2 are older than the files of level 1. Next step: train level 2 again.
  - `BrainTest`, levels `VETERAN` and `PROFESSIONAL`: no brain files exist. Next step: train levels 3 and 4.
  - The other failures of the first audit (13 of 2,262) pass now: `OutpostEconomyTest`, `UpgradesTest`, `ZonesTest`, `CombinedArenaTest` and `TemplateBakerTest`.

## War engine step 19: modern era

- **A far battle wastes the bullets of a burst.** The author decided (13.1) that bullets which hit in the 10 ticks of protection are added together. The near battle does this in `BulletTotals`. The far battle does not: `FarBattle.fight` gives each bullet to `HitRules` alone, and a second equal bullet has no effect. A correction was tested on 2026-12-26 and taken back. With it, the medieval ambush never wins (`MixedEraTest.medievalAmbushCanStillWin`), and `HelpRequestsTest.shipNearTheCoastBombards` and `ZonesTest.helpWorksInAFarBattle` also fail. Next step: correct this together with a new calibration of the class `firearm`.
- **Riflemen of era 3 win against the infantry of eras 4 and 5 without guns.** They won 100 percent and 77 percent of 40 far battles of 24 against 24. A rifle reaches 100 blocks and most of these battles end before the armies come near. The correction above changes the second number only to 64 percent. Decided on 2026-12-26: make the riflemen weaker. Next step: step 22, task 2.
- **The topic `professional_soldiers` has an effect in far battles only.** It gives a squad a higher `BrainLevel`, and far battles use this level. Near battles use it only when the playtest switch selects the trained brains. Next step: train the brains, then make them the default.
- **No jet carrier exists.** Closed on 2026-12-26: `civ_unit/jet_carrier.json` and its model exist, and a topic of the modern era unlocks it.
- **The assault rifle uses the model of the submachine gun, and the modern craft use simple boxes.** Closed on 2026-12-26: they have models of their own. No playtest yet.
- **An NPC kingdom does not reach the modern era with a real economy.** `EraEconomyTest` shows that a kingdom reaches the gunpowder era on day 53 to 57, the industrial era on day 145 to 161 and the machine era on day 415 to 462 (seeds 1 to 3, ADR 0087 and ADR 0088). The test runs 200 days. For a long run, set `CIV_ERA_DAYS=1500`. The limits of Plan 21, task 5, were day 60, 120 and 300 (modern). These items stay open:
  - The laboratory now has levels 2 and 3, and `ResearchLadderTest` shows that each topic has a building for its library level. No long run with an NPC kingdom has tested the modern era since this change. Next step: run `EraEconomyTest` with `CIV_ERA_DAYS=1500`.
  - Crowns and metal limit the industrial and the machine era. A king pays 20 crowns for one unit of metal. Next step: the author decides if the prices or the limits of the plan change.
  - The storage of a capital can become full. Then the king cannot buy the metal of an expensive topic (seed 2, 1,324 of 1,500). A wish of the king for a higher level of the warehouse gave no measured benefit in 900 days, so it is not in the game.
  - The test world has warehouse level 1 only, but the game has 5 levels. With level 2 in the test world, seed 2 reaches the gunpowder era on day 61, which is more than the limit of 60, and seed 1 has 37 topics on day 900. The cause is not known. Next step: find why a higher warehouse makes the kingdom slower, then give the test world all levels.
  - With seed 3, no settlement built the aircraft works in 1,500 days. The cause is not proved. A probable cause is that no settlement has a place.
- **A king does not search for water for a dock.** Closed on 2026-12-27 for a coast that a road touches: `SiteSearch` now examines all roads of the town and ignores each place that is not at deep water (`DockGround.of`). The game tests `kingFindsTheCoastForADock` and `kingRefusesADockOnDryLand` cover it.
- **A king builds no road to a coast.** Closed on 2026-12-27: a king searches for water up to 200 blocks from the town, and the dock gets a path to the town road (ADR 0102). An area that is not loaded still gets no dock, because the game does not know the water there.
- **The search of one king makes other kings wait.** `DockSearches` does one search at a time. A search without a result took 1562 ticks in a test. Next step: measure it in a world with many kingdoms at the coast.

## War engine step 18: combined operations

- **A king of an earlier era buys no weapons.** Closed on 2026-12-27: `ForeignHelp` buys an upgrade of a squad from a kingdom of a later era (ADR 0091). `ForeignHelpTest` covers the ally, the metal, the ammunition and the weapons.
- **The search for near enemies becomes slow with many armies at war.** Closed: commit `cb85fe8b` gave `Encounters` and `TownHallClock` a grid of armies by area. `EncountersTest.armiesAreFoundByCell` covers it. The test `worldOf20KingdomsRuns200Days` took 218 seconds before this commit and 106 seconds after it (one run each on 2026-12-27, with other work on the machine). The commit also contains other improvements of speed.
- **Suggested plans show only as text of the command `/civ war plans`.** Closed on 2026-12-26: `PlansSection` shows them on the royal screen. No playtest yet.
- **No engineer unit answers a request at an obstacle.** Closed on 2026-12-27: `civ_unit/engineer.json` already answers an obstacle, and `HelpRequestsTest.engineerOpensAWall` now proves it with a real engineer.

## War engine steps 15 to 17: industrial and machine era

- **The claim of a far king has no test.** Closed on 2026-12-27: the game test `kingClaimsFarLandWithoutLoadingIt` covers `FarOutposts.claim`. The selection of the deposit in `KingClaims` has no test of its own.
- **The gunsmith does not sell the rifle, the revolver and the machine gun.** Closed on 2026-12-26: an offer has a topic, and the shop sells these guns after the topics `riflemen` and `machine_guns`.
- **The poles of a telegraph line have no visible wire.** Closed on 2026-12-27: `TelegraphWireRenderer` draws four wires between two poles, and a cut line has none. No playtest yet.
- **The armoured train is 3.4 blocks wide.** Closed on 2026-12-27: the body and the model are 2.8 blocks wide, and a station has 3.0 blocks between two platforms. `ArmouredTrainWidthTest` covers it. No playtest yet.
- **A craft that a player drives does not become slow with an empty tank.** Closed on 2026-12-26: the server sends the speed factor and the fuel to the client, and the client uses them in the movement. No playtest yet.
- **Kings do not order a shipyard or a coast battery.** Closed on 2026-12-26: `KingBuildings` includes both. Since 2026-12-27 the king searches for water for a shipyard as for a dock (ADR 0102).
- **NPC kings do not lay mines, and no unit clears them.** Closed on 2026-12-26: `KingWar` lays land mines near a town, and an engineer squad clears enemy mines. `WarOpenItemsTest` tests the engineer. We found no test of the king who lays mines.
- **A submarine shows at the surface near a player.** Closed on 2026-12-26: `DiveMovement` draws it under water, and the client of an enemy gets no data of a submarine that its kingdom does not see. No playtest yet.
- **The modern ships, the aircraft and the submarine have no model of their own.** Closed on 2026-12-26: they have models. No playtest yet.
- **An airfield needs a flat place of 96 by 48 blocks in the settlement.** On hills, a town possibly never finds this place. Next step: an outpost for the airfield, as in the plan of step 16.

## Camps that claim their land

- **A lost claim does not give back the price of the camp.** Closed on 2026-12-27: each job keeps the price that was paid, and a lost claim gives it back. `ClaimsTest.lostClaimGivesBackThePriceOfTheJobsInTheQueue` covers it.

## War engine step 2a: battle load test

- **One tick of 468 ms at the start of a blast battle.** It occurred in 1 of 10 runs of `battleBlasts240`, at the first blast. The limit is 100 ms. The cause is not known. The check printed PASS, because it permits one battle tick of any length above 100 ms. Fix open: find the cause and give that one tick a limit.
- **Ticks of 35 to 60 ms in the soldier code.** They occur from 0 to 3 times in 12,000 ticks with 240 soldiers. The garbage collector is not the cause in most of them. Fix open. See `docs/battle-load-report.md`.

## War engine step 2b: settlements that a king founds

- **A settlement that an NPC king founds starves, but does not end.** It occurs on seeds 1 to 5. At the end of the year, 2 to 4 settlements of each world have 0 food. The first day without food is day 26. On seed 1, these settlements have 5 citizens, no beds and an approval of 24 from day 30 to day 360. The check `kingdomSurvivesAYear` accepts this, because the settlements are not empty. The cause: a new settlement had no buildings, and a far settlement could not build. Since 2026-12-26, a new settlement of an NPC king starts with two houses and one field (`Flags.starterBuildings`). The result is not measured. Next step: run `kingdomSurvivesAYear` on seeds 1 to 5 and make it fail on a settlement that has 0 food for 30 days.
- **Far settlements did not grow.** They stayed at the same number of citizens for the full year, because they had no free beds and `GrowthService` worked only in a loaded area. An NPC settlement can now also order a building in an area that is not loaded (`runUnloadedNpc`). The result is not measured. Next step: measure the growth in the same run.

## War engine step 2c: musket

- **Tests of `SoldierGunGameTest` sometimes need a second attempt.** It occurred in 1 of 5 full runs on 2026-12-25. The soldier moved away from the enemy and did not fire. A probable cause is the commander of the NPC king, which selects a new strategy on a timer. This is not proved. Next step: write the order and the strategy of the squad in the message of the test.
- **A player who breaks a block of a settlement pays nothing.** The mod has no reputation event for it. The plan expects "the usual reputation" for glass that a bullet breaks. Decided on 2026-12-26: a small loss, for hands and bullets alike. Closed on 2026-12-27: `BrokenBlocks` does this, and `BrokenBlocksGameTest` covers it.

## Open items from the final review of plan 2

- **Container rule:** Closed. A take costs reputation only when the player carries more items at close (ADR 0023). A player who takes own smelted output in a village can still lose reputation. The author may change the rule.
- **Commands:** The advance test leaks a day into the shared state. No test asserts the text of the red message. The villager test radius can catch the villagers of neighbours. `onVillage` now turns an `IllegalStateException` (for example from `CoinsCost.pay`) into a red failure message. There is no automated test for it. (any)
- **Daylight gamerule:** Closed. The simulation follows server ticks when `advance_time` is off (ADR 0024).

## Open items from 2026-12-22

- **Town hall upgrade test:** `build_commands_game_test_upgrade_town_hall_raises_radius_after_finish` Closed on 2026-12-24. The upgrade was refused with `not_on_road`. The test made a road to the entrance of an old structure file. It now reads the entrance from the file.
- **Upgrades grow into the street:** an upgrade keeps the origin corner, and the entrance is on the opposite side. From level 1 to level 5, the front of a town hall moves 12 blocks towards the street, and the front of a warehouse moves 16. Closed on 2026-12-25 for all buildings except the train station and the town square: the entrance stays at the same place, and the building grows backwards and to the sides. This is step 1 of `docs/superpowers/specs/2026-12-24-larger-settlements-design.md`. The train station keeps its corner, because its tracks are connected to it.
- **Sleeper tests:** `sleeperWithABrokenBedStaysUp` and `hurtSleeperStaysUpAndSleepsLater` fail in some filtered runs with "is not entity ticking". The test does not start, because a chunk of its floor is not ready. They passed in two full runs. (any)

## Open items from plan 3

- **Upgrades grow over the road:** The entrance of each level is now its own front stair. Higher levels of the town hall, warehouse and train station grow toward the front, so the new footprint can cover the road at the old stairs. `PlacementValidator.validateUpgrade` refuses the upgrade with `NOT_ON_ROAD` when the new stairs do not touch the road, but it does not refuse a footprint that covers road blocks. On 2026-12-25 the levels started to grow to the back, except for the train station. A wider level can still cover a street at the side, and no rule refuses it. (any)
- **Placement HUD:** The HUD takes the demolition cost and approval drop from the start payload. A config change takes effect at the next server start. (any)

## Rail network, step 4 (2027-01-01)

- **A mine that became a town gives no automatic goods.** Only an outpost gives them ([ADR 0129](adr/0129-goods-trains-replace-the-road-of-an-outpost.md)). The player must order the goods. Next step: give towns a limit for the goods that they want, and then let them give goods too.
- **One game test expects the rule from before step 3.** `routeCrossingMiddleOfExistingLineFails` expects a refusal, but a line can cross an old line since [ADR 0127](adr/0127-places-to-pass-branches-and-crossings.md). It gets `QUOTED`. It also fails on the last commit of step 3. Next step: let the test expect a quote with a crossing.
- **Other systems now see rail links.** `NewsRoute`, `WaterSupply.deliverByRail`, `Supply.depots` and `Telegraph` read links of the kind `RAIL`, and such links did not exist before. Step 5 decides the rules for news, water and troops.
- **A train uses one siding at each stop.** All camps of an outpost use one store, so the train takes all goods at the first free siding. A second siding helps only when the first one is not free.
- **A later level of a station can touch a siding.** The survey examines the land of today. Next step: keep the land of the largest station free.
- **A cancelled siding gives a new offer at once.** This also occurs when the track is partly built. Next step: keep the refusal until the player asks again.
- **An outpost of a player does not order its bunkhouse and its camp when no player is near.** Only the house and the town hall of a station town load the land. This was so before step 4.

## Open items from railways plans 1 to 3

- **Roads in the throat area:** Closed. `WorldRoads` skips columns in `RailNetwork.reservedByNode` so reserved throat columns stay off the road network.
- **Own reserve of a new station:** Closed. `PlacementValidator.validateThroat` and `PlacementService` refuse a new `train_station` when its level 5 throat area overlaps an existing building footprint or another station throat reserve.
- **Edge with no segments:** `RailEdge.spline()` throws when an edge has no segments. The codec allows an empty `segments` list, so only a broken save can give this. Decide if the codec must refuse it. (any)
- **Layer blocks in the game:** Plan 2 step 6 (look at the blocks in the game, with a screenshot) is not done. See `docs/to-be-tested.md`.

## Open items from railways plan 4

- **Cost on the edge:** Closed. `RailEdge.cost` saves the cost with `optionalFieldOf("cost", 0)`, `RailOrders.planned` sets it, and `RailSection` shows it in the Railways tab.
- **Several lines at one node:** Closed. `RailClosedCells` opens the 16-block lead-out cells of an existing edge at a shared end node while it keeps all other edge cells closed.
- **Old dead ACTIVE edges:** Old saves with dead track from cancelled lines keep status `ACTIVE` and no owner. New cancellations set `EdgeStatus.ABANDONED`, and old dead edges are not migrated.
- **Chunk index after cancel:** Closed in plan 5. `ChunkIndex.reindex` runs in `RailOrders.cancel`.
- **Chunk index after planning:** Closed in plan 5. `ChunkIndex.reindex` runs in `RailOrders.planned`.
- **Fitter in tight bays:** `RailSplineFitter` can return no curve when a route must turn sharply around an ocean bay. The edge then becomes `FAILED` with the reason "curve too tight" or "curve crosses ocean". A smoothing step for the knots can fix this.
- **Steep climb between near stations:** The route search does not know the grade limit. When two stations are close and at very different heights, it finds a short path and the fitter fails with "too steep". A test of a climb mode in `RouteSearch` (a minimum path length, gentle turns, no path near itself) on 2026-12-16 did not work: the search found no path, or a tight loop that the fitter cut too short because `removeSharpest` deletes corners. A fix needs corners rounded with a fixed radius (fillets) in the fitter first, or a steeper grade limit, or a spiral with a bridge over the own track.
- **Planner on one level:** The planner always reads the overworld. A node in another dimension is not supported.
- **Noise probe threads:** `NoiseTerrainProbe` calls the chunk generator from a pool thread. Check that this is safe for all generator types, for example modded ones.

## Open items from railways plan 5

- **Frontier claims test:** No game test checks that rail builder bodies claim the items of the frontier bucket near a player (`RailBuilderDispatch`). The check is in `docs/to-be-tested.md`.
- **Body far from the camp:** A rail builder body that is more than 64 blocks from its camp disappears and appears again at the camp after the respawn delay. A builder body that is more than 64 blocks outside the build radius of its village also disappears. This can surprise a player who leads a builder away.
- **Camp in an unloaded chunk:** `RailCamps.spot` gives the raw curve point when its chunk is not loaded. The body then waits until the chunk is loaded.
- **Small stamp windows:** Measured on a 1,000-block line with one builder (0.25 blocks per 20-tick step) and no player near: 4,127 calls to `RailVoxelizer.stamp`, mean 0.0327 ms per call (max 0.8725 ms), 134.93 ms total across the whole build.
- **Lantern on a diagonal tunnel:** Closed. `RailVoxelizer` sets lantern anchors at `s = 10, 20, 30, ...` and snaps each anchor to its nearest column.

## Open items from railways plan 6

- **No frustum culling:** Closed. `RailTrackRenderer` tests each window bounding box against `cameraRenderState.cullFrustum` before it submits the mesh.
- **No join game test:** No game test checks that a player who joins gets all edges. The check is in `docs/to-be-tested.md`.
- **Light per window:** Closed. `RailTrackMesh` groups each 32-block window into 1-block slices, and `RailTrackRenderer` reads world light per slice at submit time (ADR 0031).

## Open items from railways plan 7

- **Train has no body:** Trains exist only in the simulation. No entity or model moves on the track yet. The train model work of the user is separate.
- **Rider limit not used:** `TrainState.maxDistance` exists, but nothing sets it. It is for a player who rides a train into unloaded chunks.
- **Shared platform after turn back:** A train that turns back and finds no free platform at its origin takes its old platform edge, which another train can hold.
- **Train price:** A train costs nothing. Add a coin cost to `/civ rail train buy` if the game needs it.
- **Game test regression from plan 7:** Closed (was also present on `a7cf506`). Three causes worked together:
  1. `BehaviourGameTest` called `TestVillages.floor` and started entities before forced chunks outside the structure box became entity ticking (`isPositionEntityTicking`), so bodies froze (`flees_from_zombie`, `sleeps_in_bed_at_night`, `returns_into_village`, `zombie_behind_wall_does_not_wake_sleeper`).
  2. `BehaviourGameTest.setTimeOfDay` moved the overworld clock across midnight (`DAY_TICKS`), which triggered `Simulation.advance` and `Simulation.refreshRadius`, overwriting `returnsIntoVillage`'s `buildRadius` from `4` to `64`.
  3. Failed or timed-out behaviour tests did not run `forget`, so their `RULED` villages stayed in `CivWorldState.villages` with `buildRadius = 64` (capturing `ReputationGameTest` bells within 64 blocks via `Villages.containing`) and shared IDs `9401`–`9405` with `GrowthCommandsGameTest`.
  Fix: `TestVillages` forces a 1-chunk margin and waits for `isPositionEntityTicking`; `BehaviourGameTest` pauses `SimClock` during the test; `TestCleanup` runs cleanup on `GameTestInfo.finish`; `GrowthCommandsGameTest` (`9501`–`9505`) and `RailBuildersGameTest` (`9511`) use separate village IDs. Added `BehaviourGameTest.returnsIntoVillageAfterNight`. See ADR 0030.

## Open items from railways plan 9

- **Planner time:** Measured with a unit test: route search and fit on fake terrain, a route of 2000 blocks with two rivers (40 and 10 blocks wide), median of 7 runs. Before plan 9: 79 ms. After plan 9: 55 ms. The two-pass fit did not make the planner slower here. The soft river costs changed the route. Measure again on a real world.
- **Diagonal crossing:** A crossing that stays diagonal after pass 2 (all runs dropped) keeps the old column bridge.
- **Sloped run join:** When a run gets a slope, the land point next to it keeps its height from the ground. If that point is far below the run line, the curve joins the run with a sharp change of grade, the gentle-grade check fails and the run is dropped. Fix: put the land points next to a sloped run near the line of the run.
- **Plan test changed:** `slopedRunIsAStraightLine` and `infeasibleFlatDeckFallsBackToASlope` test `segments` and `heights` directly, not `shape`. With the plan example (ground at 64, end node at 76), the land heights stay on the maximum grade line into the flat lead-out, and `shape` fails the gentle-grade check. The old fitter does the same on any node that is higher than the ground near it.

## Open items from railways plan 10

- **Truss repair:** Bed repair does not rebuild a damaged truss.
- **Old arch stairs:** The arch stairs of the column bridge (`RailVoxelizer.ARCH`) have no `facing`. They face north on every line, so they face the wrong way on most bridges.
- **Plan test changed:** `cantileverMatchesAcrossAChunkBorder` checks that the truss chord in each chunk stamp is at the height that `CantileverBridge` gives for that column. The plan test asked for a difference of at most 1 block between `x = 15` and `x = 16`. The truss formula gives 4 and 6 there (near a pier), so the plan test was wrong, not the code.
- **Column test line:** `RailColumnsTest.alongX` puts the line on a block edge (`z = 8`). The new width tests use a line at `z = 8.5`, as a real span does.
- **Flaky construction game tests:** `rail_construction*` fails now and then, before and after plans 9 and 10. On `main` after plan 10, 2 of 7 runs had one failure: `built_window_is_stamped_in_aloaded_chunk_with_no_player_near` (`BLOCKED` at the relative position `(24, 9, 9)`, outside the box that the test clears) and `retired_throat_bed_is_removed` ("the retired throat is kept on tick 60"). On 3e20b70, before plan 9, 1 of 7 runs failed `retired_throat_bed_is_removed` in the same way. The tests run at random world positions. The natural terrain near the test box is a possible cause. Fix: clear a larger box around the line, or check the terrain before the test starts.

## Open items from the audit of 2026-12-12

See `docs/audit-2026-12-12.md` for the scenarios.

- **Clock jump:** Closed. `Simulation.advanceAtMostOneDay` limits the forward step to one day per tick, and the rest catches up on later ticks (ADR 0025).
- **Other villages:** Closed. `PlacementValidator.overlapsOtherVillage` rejects a footprint that overlaps a building, a job or the centre of any other village. `PlacementService.evaluate` adds `OTHER_VILLAGE`, and `PlacementValidatorTest` and `PlacementGameTest` cover it.

## Royal screen client shortcuts

The royal screen is built in Java with owo components, not in XML templates (owo 0.13 names differ from the plan). `ThemeLintTest` scans the screen sources for literal colours instead of XML. Known gaps against the plan and the visual target:

- The theme has colours only. It has no texture or font tokens, and no placeholder PNGs. Panels are flat colour surfaces.
- The village card has no villager face. The map and the bars have no icons.
- The tax control uses minus and plus buttons in steps of 0.05, not a slider.
- The demolish confirmation shows `Confirm?`, with no coin or approval figure, because the view has no such figures.
- The `Crown` button is always disabled, because the screen opens only for a ruler.
- `Theme` caches per era and does not reload with resource packs.
- No client game test for screenshots (`enableClientGameTests = false`). See `docs/to-be-tested.md`.

## Trader job target has no trade rule

Closed. A TRADER job fills only with a citizen that has trade data (ADR 0022). The royal screen can show the trader target as editable.

## Builder reach may miss high roof items

The builder stops within `builderReach` (3.5 blocks) of the item. The distance is from the feet. A high roof item (town hall level 2, layer 4) may stay out of reach. The builder then waits for the grace time each time. Not confirmed. Fix: measure the distance from the eye, or walk to a spot below the item.

## Builders stay on a roof that is higher than the tower: fixed (2026-12-15)

Builders walked up the roof slope while the rows went on. The finished roof cut them off from the tower. A builder that cannot find a path down now builds an escape route from an existing tower (ADR 0035).

## Config file keeps old defaults

owo writes `config/civilizations.json5` with the defaults of the first run. A player who ran the game before the 64 block radius change keeps `initialBuildRadius` at 32 until the file is edited or deleted. The game test run deletes its config first, thus it uses the defaults.

## Full game test run hang: fixed (2026-12-13)

Cause: the game test runner waits until all chunks of a test structure have their entities loaded. Tests that ran in the same tick unforced chunks (`ForcedChunks.release`, `TestVillages.release`, `GrowthSite.close`, `Fixture.forget`). Those chunks were also forced by the runner for neighbour tests that had not started. The chunks unloaded, and no code forced them again. The neighbour tests then waited without end. The affected tests were the 9 tests of `builder_dispatch_game_test`, `executor_game_test` and `citizen_entity_game_test_trade_data_round_trips`.

Fix: the tests never unforce chunks. The runner unforces all chunks at the end of each batch. `ForcedChunks.force` only forces. The earlier reference count of `ForcedChunks` could not know about chunks that the runner forced, so it was not enough.

`LogTestLifecycleMixin` also logs `TESTWAIT` with the chunk status for each test that waits for its chunks. If a hang shows again, read these lines first.

## Game tests that fail in some full runs

Status on 2026-12-14, branch `railways` and `main` (d596dea):

- `executor_game_test_door_and_bed_halves_survive` ("lower door half on tick 0") fails on `main` alone and in a full run. It is not a flake: the test is broken. Fix open.
- `build_commands_game_test_upgrade_town_hall_raises_radius_after_finish` ("upgrade command result to be 1: was 0") fails each time on `main` (be231b8), alone and in a full run (2026-12-22). Closed on 2026-12-24: the road of the test was at the wrong position.
- `citizen_bodies_game_test_trade_uses_survive_job_change` ("Index 0 out of bounds for length 0") fails in approximately 1 of 4 runs (e63cbf4, 2026-12-22). `citizen_bodies_game_test_death_marks_record_dead` failed 1 time in a parallel run: a newcomer joined the village, and thus the last line of the chronicle was different. Fix open.
- `time_driver_game_test_sleep_skip_counts_each_dawn_once` ("ticks gained: 96004 on tick 5") fails in 2 of 4 runs of `time_driver*` on a clean checkout (ae46341, 2026-12-23). `time_driver_game_test_dawn_runs_daily_step_once` failed in 1 of the same 4 runs. Fix open.
- The worldgen check `royalScreenNeverWaitsForTerritory` can fail with "the map is not complete" when other tests use the processor (2026-12-22). It passes alone. The check thinks that a slow map is a complete map. Fix open.
- The worldgen check `kingdomSurvivesAYear` fails on `main` (be231b8) with seed 1: "settlement Town 1 is empty" and the same for Towns 2 to 5 (2026-12-22). Closed on 2026-12-24: the check now uses real settlements, and the king sets the work. It passes with seeds 1 to 5 on branch `war/2b`.
- In full runs, the set of failed tests changes from run to run. One full run on `main` failed `behaviour_game_test_returns_into_village`, `citizen_bodies_game_test_missing_body_respawns_after_delay` and the door test. One full run on `railways` failed `builder_dispatch_game_test_builder_tears_down_tall_tower_from_ground` and the door test. The tower test passes alone on both branches.

`reputation_game_test`: closed. The cause was not the floor. `ReputationListeners.villageAt` first looks for a village that contains the event position. A village from a test that runs at the same time in the default batch captured the event, so no village was found at the bell. The 17 tests now use their own test environment `civilizations:reputation`, which is its own batch. Three full runs after the change had no reputation failure.

Overlapping villages: closed. `Villages.containing` returns the village with the nearest centre among the villages that contain the position. `VillagesTest.severalVillagesPickNearest` and `containingPrefersLowerIdOnTie` cover it.

`behaviour_game_test_returns_into_village`: closed. See "Game test regression from plan 7" and ADR 0030.

## Open items from railways plans 8 and 11

Status on 2026-12-14, branch `main`.

- **Disconnect order not tested.** Plan 8 asked for `disconnectFiresBeforeThePlayerIsSaved` with a test-only mixin. It was not written. If `DISCONNECT` fires after the player save, a rider is saved on the anchor position. Check it in the game (see `docs/to-be-tested.md`).
- **Game tests replaced by unit tests.** `seatFollowsThePitch` is `CarInteriorTest.spotFollowsThePitch`. `walkerStaysInsideOnTheTightestCurve` is covered by `CarPoseTest.coachOnTheTightestCurveSitsOnTheChord` and the aisle clamp. `drivenTrainWaitsUntilTheNotchIsAboveZero` is `TrainsTest.dockedTrainWaitsForTheNotch`.
- **Plan 8 Task 5 merged into plan 11.** Riding was built at once with anchors (ADR 0034). A coach is boarded standing, not seated.
- **Train turns at the platform.** A docked train lies with its front toward the node. At arrival the locomotive moves to the other end of the train (ADR 0033).
- **Wagon has no model.** Closed. The coach and the goods wagon are Blocksmith models (`blocksmith/entities/coach.py`, `wagon.py`) with wheel animations.
- **A driver at notch 0 holds the line.** The train stays on the track until the driver raises the notch or leaves.
- **Client prediction not checked.** `AnchorPrediction` and `AvatarRendererMixin` run only in the client. No test covers them.

## Open items from the 1.5x train scale

Status on 2026-12-16, branch `main`.

- **Water can stay in a tunnel.** Closed. The builders fill all fluid cells of a chunk with stone before they dig (ADR 0037).
- **Rail construction is slower.** The bed is 5 blocks wide and the clearance is 6 blocks, so a tunnel has about 2.5 times more work per block of track. The rail work queue uses the shared block budget that is left after the villages. The budget is not changed.
- **Old rail is too small.** Tunnels, cuttings and beds that were built before the change keep 3 by 4 blocks. A train clips through their walls and roof. Only new rail gets the new size.
- **Station platforms fit fewer cars.** A train must be shorter than the shortest platform edge of its line. Each car is 1.5 times longer, so a station takes fewer cars than before.
- **Station structures.** Closed. The stations give a train 3.0 blocks between two platforms, and the trains were 3.2 blocks wide. The game now draws the trains 8 percent narrower. Only the door handles of a wagon are wider than 3.0 blocks, and they are above the platform.
- **Rail game tests overlap for longer.** The rail construction tests now wait 100 ticks instead of 60. When they run together with the route planner tests, `rail_route_planner_game_test_planning_edges_resume_on_start` and `second_line_from_same_node_plans` sometimes end as `FAILED`. The filter `rail_route*` alone also fails now and then: on 8c25a32, 3 of 8 runs failed, with these two tests and `build_on_aquote_starts_construction` (2026-12-23). Thus, the overlap is not the only cause. In the same runs, `built_window_is_stamped_in_aloaded_chunk_with_no_player_near` and `chest_gives_blocked_and_resume_works_after_it_is_gone` sometimes get a line blocked at a position outside their own area, and `straight_river_gets_acantilever_bridge` sometimes finds an item entity. The cause is probably that the larger rail work of one test reaches into the area of a test next to it. Fix: give each rail construction test its own batch, or more space between the tests.

## Game test server crashes on start

Status on 2026-12-19, branch `main`.

- **Fixed: client mods loaded in game tests.** `build.gradle` adds every jar in `run/mods` to `runtimeOnly`. `xaerolib` (from `xaerominimap`) stopped the game test server before a test ran. `runGameTest` now removes the `run/mods` jars from its classpath.

## Settlement layout

Status on 2026-12-19, branch `factions-02-settlement-layout`.

- **The large field has no structure.** Closed on 2026-12-26. `large_field/level_1` exists, and automatic growth can build it.
- **A placed building does not remember its variant.** Closed on 2026-12-25. Each building keeps its model, and `BuildingModels` finds the model of an older building from its blocks (ADR 0085).
- **A station upgrade needs new streets.** A higher station level grows away from the capital. It covers the street in front of it, and it goes out of the 112 blocks. The player must build a new street and have sufficient build radius.
- **One throat of a station goes out of the area.** With the level 5 station, the outer junction is approximately 24 blocks outside the 112 blocks. Nothing is there in the plan. The roads of plan 3 must not cross it.

## Settlement generation

Status on 2026-12-19, branch `factions-03-settlement-generation`.

- **A layout that does not fit stops the generation of a chunk.** `WorldPlan.create` tries one village and one capital when the server starts. If a new template fits there, but not with the seed of a different settlement, `WorldPlan` throws an error during generation. The unit tests use 50 seeds for each type. After a change of a template size, run `SettlementPlannerTest` before you play.
- **The plan has no version.** A change to the plan code or to a template moves settlements in an old world (ADR 0040). Add a version number to the world before the first release.
- **`/civ world locate` can stop the server for some seconds.** It calculates each new cell on the server thread, and one cell takes approximately 0.5 seconds. In a large ocean it can read up to 169 cells. Move the search to a worker thread if players get this command.
- **Railways and roads do not know each other.** A railway of a player can cross a planned road at each height. The route planner of the railway sees the ground of the road, but not a bridge.
- **The slopes beside a road are steep.** The slope is 3 blocks wide, as the plan says. In a deep cut it looks like a wall. Examine this after the author looks at the roads (`docs/to-be-tested.md`).

## Arch detours are longer than the climb needs

Status on 2026-12-17, branch `rail-arch-detours`.

- **Fixed: most detours failed.** The fitter set the track height from the ground under each point. On a detour the ground goes up and down, so the grade changed too fast, and the fitter said "too steep" even for track that was long enough. The fitter now tries an even climb from A to B when the ground heights fail. Steep lines also try arches (turn out, straight, turn back) before the grid via routes. On flat test ramps (6 rises × 4 lengths), 24 of 24 lines fit, in 165 ms or less each.
- **Still open: the arches are long.** The shortest arch that fits is often about 2 times longer than the climb needs. For a climb of 24 blocks it is up to 2.8 times (713 blocks where 252 are enough). The shorter arches fail in the fitter. Real terrain was not measured.
- **2026-12-31: the arches are gone, and the detours are still long.** The planner now lays straight legs with circular curves ([plan](superpowers/plans/2026-12-31-rail-network-3-tracks.md), Task 6). For a climb of 24 blocks between stations 120 blocks apart, the shortest detour is 629 blocks where 252 are enough. For a climb of 40 blocks it is 873 blocks where 359 are enough. Next step: let the planner move the corners of a detour toward the straight line while the grade stays correct.

## Some lines with many tracks find no place for a bridge

Status on 2026-12-31, branch `rail-network`.

- **2027-01-01: lines from mountains.** The planner now has a second search that keeps the height of the track (ADR 0127). Some lines on the recorded land of `RecordedLandTest` are still refused. Lines 27 and 51 start on a mountain. Line 29 crosses a wide and shallow river. Lines from a station at a cliff are also refused, and the news on the Realm page gives that reason.
- **2027-01-01: some plans are slow.** In the world check `railLinesFitTheLand`, the slowest plan took 54 seconds with 2 tracks and 116 seconds with 5 tracks. Before the second search it was 55 and 99 seconds. The game does not stop, because the planner works in the background, but the player waits for the offer. Cause: `LineSurvey.widest` does the full survey again for each smaller number of tracks. Next step: measure how much time the land samples take, and use the work of one survey for the next one.
- **On 200 random test lands, 38 lines are refused.** The most frequent reason is "no place for a straight and level bridge", for lines with 2 to 5 tracks. The test lands have more rivers than the real world. The world check `railLinesFitTheLand` measures the real world.

## Tight curves in the middle of a route

Status on 2026-12-17, branch `rail-quote-and-lengthening`. Closed on 2026-12-31: the curves of a line are circular and have the correct radius from the start (`TrackLegs`). The two station pairs below now fit (`LineSurveyTest`).

- **Some "curve too tight" failures are not at a station.** A probe on flat test terrain gave 2 failures in 7 station pairs: two stations that both face north, 100 blocks apart, and two stations that both face east, 80 blocks apart on each axis. Only 19 of the 36 tight points were within 48 blocks of a station. The others are in the U-turn of the route. The longer station run-out (route lengthening plan) does not fix them. Possible fix: let the route search make wider turns (more straight cells after a turn) when a fit fails as "curve too tight", or make the fitter keep the turn waypoints of the grid path.

## Plan 4 final review (living settlements)

Status on 2026-12-20, branch `main`.

- **`citizen_bodies_game_test` fails when run together with tests that add mock players at `(0, 0, 0)`.** When `c*` runs in one server, `civ_commands_game_test` puts mock players at `(0, 0, 0)` while `citizen_bodies_game_test` runs at `(12.9M, -59, 710k)`. `CitizenBodies` keeps at most 80 bodies nearest to overworld players, so bodies far away can be discarded or skipped, failing `tradeUsesSurviveJobChange` and `missingBodyRespawnsAfterDelay`. All 7 tests in `citizen_bodies*` pass when run alone. Fix: give `citizen_bodies_game_test` its own test environment or keep mock players out of shared batches.
- **No dedicated map icon or UI control for `workplaceOverride`.** `MapSpriteRegistry.citizen` falls back to `idle.png` for `Job.STAFF` until `staff.png` exists. `Citizen.workplaceOverride` is saved and used by `Staffing`, with no screen control or command to set it yet.

## Kingdom tick: one tick took 27.9 seconds

Status on 2026-12-20, branch `main`.

- **Measured: the p95 of the mod tick is 4.745 ms** (`kingdomTickCost`, seed 1, 1,200 ticks, 20 kingdoms at start and 32 at the end, 118 villages, 6,447 citizens). The p50 is 0.159 ms. The total p95 with the vanilla tick is 11.383 ms. The target is less than 10 ms for the mod. It passes.
- **Open: one tick took 27,905.6 ms in the same run.** The maximum is not in the p95. The cause is not measured. Suspects: `KingdomActivation.finish` settles every village of a cell in one tick, and the first chunk loads. Next step: time `KingdomActivation.finish` and log the tick number of the maximum.
- **`KingdomActivation` adds kingdoms during the benchmark.** It founds one kingdom each 100 ticks near a player. The benchmark starts with 20 kingdoms and ends with 32. The report shows both counts.
- **Game tests fail in some full runs, on the old commit too.** `./gradlew.bat runGameTest` (267 tests) failed 2 required tests in one run on `9843013` (`guard_game_test_dead_guard_is_removed_from_the_records`, `behaviour_game_test_flees_from_zombie`) and 1 on `917d60c` (`conversion_game_test_villager_outside_radius_stays_vanilla`). The failing test changes from run to run. `rail_route_planner_game_test_build_on_aquote_starts_construction` failed once on `9843013` alone and passed in four later runs of the same group. Next step: record the first failing tick and the chunk state of each failing test over 5 full runs, and find which tests share a chunk or a tick budget.

## Smarter builders

Status on 2026-12-23, branch `feat/smarter-builders`.

- **Railway builders still use the old rules.** Closed on 2026-12-25: `BuildTaskGoal` now also tells the railway queue that a builder reached its item. The game test is `railBuilderTellsTheRailwayThatItReachedItsWork`.
- **A builder can place a block out of its reach as a last resort.** This occurs only after 6 failures on one block. The log then shows "No builder can reach the work at". If this occurs on a real building, find the cause.
- **Some game tests fail only in a full run.** Four full runs on 2026-12-23, two of this branch and two of `main` at `2cbd4bd`, gave different failures each time. Only `upgradeTownHallRaisesRadiusAfterFinish` failed in all four, and it also fails alone. An earlier full run of this branch failed `hurtSleeperStaysUpAndSleepsLater` one time and `fullArmourStopsMostOfASword` one time. We did not see these two fail on `main`. They pass alone. The cause is not known. Since 2026-12-24, a failed test runs again in an empty area, and a full run skips 11 manual tests. See `docs/testing.md`. Two ideas did not help: more space between the guard tests, and a fixed start position near the origin. `retiredThroatBedIsRemoved` can fail in an empty area too, so its cause is probably shared state and not a neighbour. Next step: find which tests disturb each other in a full run.

- **Three tests of the rail route planner fail in some full runs.** On 2026-12-24, branch `war/3`, one full run failed `buildOnAQuoteStartsConstruction`, `planningEdgesResumeOnStart` and `secondLineFromSameNodePlans`, with all their attempts. The status was FAILED and not QUOTED, on tick 5. The three tests then passed in three runs alone and in the next full run (387 of 387). A later full run on the same day failed `buildOnAQuoteStartsConstruction` and `secondLineFromSameNodePlans` in the same way, and the next one passed (389 of 389). **Cause, found on 2026-12-25:** the server sometimes builds the throats of the test stations before the test ends. The clean-up of the test did not remove these throats. One of them went across the place of the next test, so the planner found no route. The clean-up now removes them. After the fix, 8 of 8 full runs passed (493 of 493). Next step: close this item if it does not come back.

## War engine step 6: the behaviour of guards

Status on 2026-12-24, branch `war/3`. The scenes are in `SoldierSceneGameTest`. The limits are in section 14.3 of the soldier AI design. "Too many claims" is the number of ticks in which more than 2 guards attacked one enemy.

Before the new soldier AI:

| Scene | Wasted hits | Too many claims | Same failed path | Longest block (ticks) | Result |
|---|---|---|---|---|---|
| 6 against 3, open ground | 44 to 54 % | 177 to 242 | 0 to 2 | 2 | Fails |
| 8 at one door | 33 to 50 % | 47 to 48 | 0 | 5 to 6 | Fails |
| Bridge of one block | 36 to 42 % | 148 to 149 | 0 | 2 to 6 | Fails |
| Pillar, no archer | 0 % | 0 | 2 | 0 | Fails |
| Pillar, one archer | 0 % | 303 | 2 to 4 | 0 to 2 | Fails |
| Closed wall | 0 % | 299 | 129 | 4 | Fails |
| Guard in a pit | 0 % | 0 | 0 | 0 | Passes, but the guard reports nothing |

With the new soldier AI, 10 runs of all scenes at commit `a30e42f`:

| Scene | Wasted hits | Too many claims | Same failed path | Longest block (ticks) | Time without movement | Result |
|---|---|---|---|---|---|---|
| 6 against 3, open ground | 0 % | 0 | 0 | 1 to 4 | 0.3 to 2.1 % | Passes |
| 8 at one door | 0 % | 0 | 0 | 0 to 4 | 0 to 1.1 % | Passes |
| Bridge of one block | 0 % | 0 | 0 | 1 to 10 | 0.2 to 2.8 % | Passes |
| Pillar, no archer | 0 % | 0 | 0 | 1 to 4 | 0.2 to 1.3 % | Passes |
| Pillar, one archer | 0 % | 0 | 0 | 1 to 9 | 0.1 to 1.5 % | Passes |
| Closed wall | 0 % | 0 | 0 to 1 | 3 to 6 | 0.7 to 2.2 % | Passes, but 2 of 12 attempts were over the limit |
| Guard in a pit | 0 % | 0 | 0 | 0 | 0 % | Passes |

You cannot compare two columns directly, because the new test measures them differently:

- **Too many claims:** the limit is now the room of an enemy. Two swords or four bows fill it. Before, the limit was 2 guards of each type.
- **Same failed path:** a new search is now correct after a block near the way changes. Before, each new search was a sign.

## War engine step 5b: research

Status on 2026-12-24, branch `war/3`.

- **NPC kings stop at the topics of library level 6.** Closed on 2026-12-26: the university and the laboratory have three levels each. The run that shows an NPC kingdom in the modern era is still open (see "War engine step 19: modern era").
- **NPC kings of equal strength start no war.** Kings now upgrade the army camp to level 2, but a trader does not. In a test of 150 days, an aggressive king had 40 soldiers and a trader had 20 soldiers and 10 guards. The chance to win was 64 %. The aggressive king did not attack, because no reason of section 6.1 of the author decisions was there: the army of the trader was at home, and its approval was not low. Next step: the author decides if a much larger army is a reason to attack. If yes, decrease `WarReason.EASY_VICTORY` to 0.6. It was 0.8 in this test, and it is 0.75 now.
- **NPC capitals collect many crowns and do not use them.** After 150 days, a capital had approximately 25,000 crowns. The king now buys metal, but this uses only a small part.
- **A king who buys metal has a shortage of metal less frequently.** A shortage is a reason for a raid, so there can be fewer raids. `KingTrade` now buys from a different kingdom first. If no kingdom has sufficient metal, it still buys metal from nowhere. Next step: the author decides if this last possibility stays.
- **A kingdom cannot train knights in a normal game.** Closed on 2026-12-25. The library now has level 2. In the test `kingUpgradesTheLibraryLearnsCavalryAndTrainsKnights`, a king builds it, learns "Cavalry", builds a stable and trains knights.
- **An NPC army becomes hungry before the siege ends.** An army carries food for one day, and one soldier of each squad leaves each day from the third hungry day. A town surrenders after 4 to 10 days. A king starts a siege only if at least 10 soldiers stay until the end. Closed on 2026-12-25: the home town feeds a besieging army each day (`SiegeSupply`). An enemy army within 64 blocks of the straight line between the two stops the food.
- **Nobody cuts the supply of a siege on purpose.** Closed on 2026-12-26: the armies of a defending king go to the supply route, and `KingWar` examines if the route of its own siege is cut.
- **Wall damage from a blast has no game test.** The flat test world has no settlement plan. The catapult now fires blasts in the game.
- **The towns of kings have no gate that opens or closes.** Closed on 2026-12-26 for new worlds. Each gatehouse gets a gate record (ADR 0075). A settlement in an older world stays as it is.
- **One closed gate protects a town without walls.** Closed on 2026-12-26: `Gates.keepOut` first examines if the town has a wall.
- **Kings do not attack over the sea.** `KingWar` uses land routes only (ADR 0082). A king can order a dock now, if there is deep water within 200 blocks of the town and a path to it is possible.
- **The ghost of a dock shows the aimed height.** Closed on 2026-12-27: the server sends the corrected height, and the ghost uses it. No playtest yet.
- **An army that loses its ships at sea continues at walking speed.** Decided on 2026-12-26 (step 22, task 4): soldiers near a coast swim to it, and a ship of the fleet saves others. `SeaBattles` has a method for this, but no code calls it and no test covers it. Next step: give the nearest coast to `CraftHits` and to the far battle.
- **Nobody tested builders that put blocks under water.** Next step: build a dock in the game.
- **A squad does not follow a ram or a catapult that a player steers away.** Closed on 2026-12-27: `Bands` already gave this order at more than 6 blocks. The rule is now in `OrderTargets.steeredCraft`, and `OrderTargetGoalTest` covers it.
- **A refinery burns lava buckets from the store, and the empty bucket is lost.** Before 2026-12-25, no code stored their energy. Closed on 2026-12-26: the author decided that the bucket is lost.
- **Craft models.** Closed: the author approved them on 2026-12-26. The ram, the catapult, the supply wagon, the cog, the galley and the gate use the models of the agent. See `docs/superpowers/mockups/2026-12-25-craft-models/`.
- **A wreck goes away immediately.** Closed on 2026-12-26: the save has a wreck record, and the wreck stays for one day. Its metal still goes immediately to the village that holds the ground.
- **A crew repairs a craft with metal from its home town at any distance.** Closed on 2026-12-26: `Repair` uses the metal of a town of the kingdom that is near, or of a supply depot with a working link to that town.
- **The reserve and the roles have commands but no screen.** Closed on 2026-12-27: the "Members" tab of the royal screen has a page for the roles and a page "Reserve" for the craft. No playtest yet.
- **A squad ignores some targets of an order.** Closed on 2026-12-27: the game already gives each target a place with `OrderTargets.position`. `OrderTargetGoalTest` now proves it for each type of target.
- **An army waits at sea without a time limit when a wall closes its route** (ADR 0083). Closed on 2026-12-27 (ADR 0092): it lands at a free coast and continues on land, or it goes home. `SeaMarchTest` covers it.
- **Energy sources are not data yet.** Closed on 2026-12-25: `civ_energy/*.json`, and the refinery uses them.
- **An NPC town builds only while its area is loaded.** A king thus gets a library and a camp only when a player stays near the capital. The simulation can finish a building that is already ordered.

## War engine step 13: the Nether road

Status on 2026-12-25, branch `war/13`.

- **Few towns get a road with the default of `npc_portals`.** The value `ruined` needs a ruined portal near the town, and most towns have none. Next step: the author tests both values and selects one.
- **An NPC king builds no portal building.** Closed on 2026-12-27: a king with a settlement or an ally more than 1,000 blocks away builds one in the capital. `KingBuildingsTest` covers it.
- **A Nether road replaces the blocks of a player.** The code does not know who placed a block. Closed on 2026-12-26: the author wants this, because it gives players a reason to fight.
- **`bodies_keep_away_from_aplayer_except_after_alogin` failed in 1 of 3 full runs on 2026-12-25.** All its attempts failed. The last message was "the body appears farther from the player on tick 107". The other two runs passed all 517 tests. The cause is not known. Step 13 changed `SoldierBodies`, which this test uses, so a connection is possible. Next step: run the test many times on `war/3` and on `war/13`, and compare.
- **An old road stays in the Nether.** When a town loses its portal, its road is not used and nobody removes the blocks.
- **Soldiers in the Nether use a simple fight.** They hit back in a range of 10 blocks and do not use formations, bows or shields. Next step: open this if a player finds that an ambush is too easy.
- **Wagons in the Nether are not decided in the code.** Closed on 2026-12-25: an army whose only craft are supply wagons can use the road. The wagon has no body in the Nether. An army with a different craft takes the land.
- **An army waits without a time limit in front of a road that nobody repairs.** Closed on 2026-12-26: an army in the overworld takes the land after one day. An army that is already in the Nether still waits.

## War engine step 7: near battles

Status on 2026-12-24, branch `war/3`.

- **A soldier is "trapped" too early.** The design (`2026-12-23-soldier-ai-design.md`, section 6) says: no path to the squad and no path to the retreat place. The code examines only the retreat place. A trapped soldier does not count as a fighter, so a side can lose while its soldiers live. The retreat place is now always one that a soldier can walk to, so this occurs only when the ground changes. The rule of the design is not safe as it is: if a full squad is in a pit, each soldier has a path to the others, thus nobody is trapped and the battle does not end. Next step: only change this if a player sees a wrong "trapped". Then use the path to a soldier of the squad that has a way back.
- **The second side has a small advantage between equal armies.** In 1,000 far battles of 10 against 10, the first side won 33 % and the second side 49 %. The other battles had no winner. In 100 near battles it was 33 % and 66 %. The soldiers of the two sides come from the same seed. The unit test `equalSidesWinHalf` does not show it. The cause is not known. Next step: make the unit test use one world for all battles, as the check does.
- **Five of the six pairs miss one limit.** See the table in `docs/battle-load-report.md`. Next step: find the advantage of the second side first, because it changes the wins.
- **A battle does not end when the two sides cannot find each other.** If soldiers fall from a cliff and cannot come back, the two sides wait and the battle continues without an end. This occurred in the check `pairs.archersVshields` on a field above water. Closed on 2026-12-26: a near or far battle ends as a stalemate after a long pause (`FarBattle.STALEMATE_TICKS`, 3,600 ticks). The author can change the time.
- **The load of 240 soldiers with the real AI is measured only in a short field battle with swords.** The tick was 12.5 ms at p95. Next step: the full load test with archers, a town and 20 kingdoms, 5 times.

- **A player in the Nether or the End counts as offline for a capture.** Closed on 2026-12-26: the clock at the town hall asks the player list if the player is online (`PlayerPlaces.isOnline`).
- **`two_builders_share_towers_instead_of_building_them_side_by_side` fails in some runs.** On 2026-12-25 it failed in one of two runs of commit `bed7200`, in no run of 8 of commit `82d45b3`, and in 3 of 9 runs after the merge of `main`. The two builders stay near their first place and put down no scaffolding. When it fails, the repeated tries in the same run also fail, at other places. The state of the chunks at the start is not the cause: the same state is in runs that passed. A log of a failure showed that the two builders had a task and did not move. One possible cause is corrected on 2026-12-25: a builder with a task but no claim kept that task without an end. `BuilderDispatch` now removes such a task. The test failed again after that. The new message showed that the two builders were only 4 ticks old after 5,000 ticks of the test. Corrected on 2026-12-25 in the test harness, not in the game. A failed attempt left its village in the state. The next attempt made a second village with the same id, `Villages.byId` returned the old one, and the new builder was removed. `Fixture` now removes its village after each attempt. This explains why all attempts of a run failed. The cause of the first failure is not proven: logs show an idle builder that walks off the raised floor and cannot come back. `Fixture.fenced` now puts a barrier around the floor.
- **Test classes without `Fixture` can keep a village after a failed attempt.** `FlagGameTest` makes five villages with the id 900 in each run. Next step: use `TestCleanup` in each class.
- **`the_settlers_start_to_work` needs a second attempt in full runs.** On 2026-12-25 its first attempt failed in two of two full runs with "a settler has work on tick 1202", and the next attempt passed. The cause is not known. In the second run, one test of `HandoverGameTest` and three tests of `SoldierGunGameTest` also needed a second attempt.

- **The game test of the real town hall failed one time.** The message was "scaffolding removed: 3 on tick 40002", and the next attempt passed. The cause is not known.
- **`builder_under_aroof_stays_below_it` failed in some runs on 2026-12-25.** The message was "backlog applied: 1 on tick 702". The two corrections of the test harness above are also for this test. Next step: open this again if it fails.
- **The last report of a cut-off settlement is not saved.** Closed on 2026-12-27 for the food and the goods: the save has them, and `KnownVillagesTest.reportSurvivesRestartAndUpdatesOnNewMessage` covers it. After a restart, the other data of the panel (for example the citizens) are those of the time of the restart.
- **A message does not change the panel of a cut-off settlement.** Closed on 2026-12-27: `KnownVillages` puts the food and the goods of a newer report into the panel. The same test covers it.
- **A `/civ` command can show the truth about a cut-off settlement.** Only the realm screen and the resource bar use the last report. Next step: examine the commands that a player without operator rights can use.
- **Citizens and soldiers walk through vehicles.** Only players, animals, monsters and items collide with a vehicle. Next step: let `CitizenNodeEvaluator` and the soldiers walk around a parked vehicle, and then make vehicles solid for them.
- **The bridge of a ship is not solid.** Closed on 2026-12-28: `HighParts` has boxes for the high parts of each ship ([ADR 0113](adr/0113-high-parts-of-ships-and-lithium.md)).
- **Game tests can depend on the group that ran before.** The groups run in a random order, and all use one world clock. The guard scenes failed when the group before them left the night. `TestClock.dayShift` corrects this for the guard scenes. Next step: examine the other groups that need the day.

## Plan 7 Task 1: shift-click crafting of flags

Status on 2026-12-20, branch `main`.

- **`builder_under_aroof_stays_below_it` fails in some runs.** On 2026-12-24 it failed three attempts in 1 of 25 runs alone, on code without flag planting. If a run fails, all its attempts fail. The errors are "builder stays under the roof: -60.0" and "backlog applied: 1". The cause is not known. Next step: compare the start of a failed run with a good run.
- **Shift-click does not pay for each flag in the crafting menu.** Closed: commit `00521b9` fixed it. The game test `shiftClickPaysForEachFlag` is back and passes.
