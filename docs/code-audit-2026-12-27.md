# Code audit of 2026-12-27

This report covers commit `e31ff0bc`. No code changed. Paths without a prefix start at `src/main/java/io/github/suhass3106/civilizations/`.

## 1. Summary

1. The full `runGameTest` stops because two test classes use the same village id. The game cannot have this crash.
2. A cancelled rail line blocks its two stations for all time. A paid line that has no builder at the start is never built.
3. A peace vote loses the direction of a demand. The kingdom that demands crowns pays them.
4. A kingdom can buy peace with goods that it does not have, and with goods that do not exist.
5. Water fills the stockpile of a town with farms. This is a probable cause of the known full capital.
6. Far NPC towns put new buildings on top of old buildings.
7. `Village.equals` and `Village.hashCode` read the full content. This one decision causes two bugs and one speed problem.
8. The slow ticks at p95 have a clear pattern: much work for the full world runs in one tick of each 20.
9. The general state is good. `sim` has no Minecraft import, the codecs are complete, and the server checks the rights of network requests.
10. The largest quality problems are repeated helpers, two concepts for membership, and state that is copied by hand in four places.

### Certainty

| Word | Meaning |
|---|---|
| Proven | I ran it: a temporary unit test or a game-test run. The test is deleted. |
| Confirmed | I read the full path in the code from the trigger to the wrong result. |
| Suspected | A part of the proof is missing. The item says which part. |

Effort: S is less than half a day, M is approximately one day, L is more. These are estimates for one developer.

The mark **[guns]** or **[structures]** shows an item in an area that another agent changes now. Examine the code again before you fix it.

### State of the findings

The fixes are on the branch `worktree-agent-ad88c6569a8e06437`. The sections below describe the code before the fixes.

| No. | State | Commit | Remarks |
|---|---|---|---|
| B1, B5 | Fixed | `bd253cb7`, `5bfdf8ee` | A line without a track gives all its crowns back. ADR 0101. |
| B2, B3, B7 | Fixed | `74dd7b0c`, `1b11dec5` | A missed payment gives a warning, and the war starts again after 3 days. ADR 0101. |
| B4 | Fixed | `1f255f68` | See the corrections below. |
| B6 | Fixed for growth and upgrades | `00498a21` | The unit test covers the search for places. No game test covers an unloaded town. `FarOutposts` still uses a fixed distance between its buildings. |
| B8 | Fixed | `5c213668` | |
| B9 | Fixed | `5247ab6c` | ADR 0100. |
| B10 | Fixed | `fb3615d2` | The order is refused. An aircraft on a deck goes home. ADR 0101. |
| B11 | Cause removed | `5e0e08a8` | The key of the map does not change now. `TrapGuard` itself did not change, and S8 is open. |
| B12, Q2 | Fixed | `7d5d0fd5` | Council members are members in each place. Rights stay separate. ADR 0101. |
| B13, B18 | Fixed | `2b7da350` | The full game test run finishes. |
| B14 | Fixed | `1f255f68`, `a08e0cb4` | Refunds and the metal of wrecks stay in a full stockpile. ADR 0101. |
| B15 | Fixed | `420846c2` | |
| B16, B17, Q9 | Partly fixed | `98b4cd99`, `4526ef05` | Annexation is removed. Battle reports are finished. The other unused code of Q9 is still there. |
| S1 | Fixed | `5c213668`, `5e0e08a8` | |
| S2 | Fixed | `07a56d4f` | |
| S3 | Fixed | `4711c056` | |
| S4, S11 | Timers added | `7e2dddad` | The log names each save and each world plan of 50 ms or more. |
| S5 | Fixed | `a704460d` | |
| S6, S7, S9, S10 | Open | | They need larger changes. No measurement shows that they are urgent. |
| S12 | Partly fixed | `8e49f90a` | The centres are saved. The light is still calculated in each frame. |
| S13 | Partly fixed | `8e49f90a` | Only `FortService`, and the early return in `RailConstructionService` (S7). |
| Q1 | Fixed | `5e0e08a8`, `a79f918b` | ADR 0100. |
| Q4 | Fixed | `439c241f` | |
| Q5 | Partly fixed | `217105a7` | Only the length of a day. |
| Q8 | Open | | The readers are static functions that get only the state. A correct fix changes many signatures of the battle code. |
| Q10 | Partly fixed | `1f255f68` | Only `WaterSupply`. The text prefixes of the placement and the English sentences are open. |
| Q12 | Fixed | `c5994742` | |
| S8, Q3, Q6, Q7, Q11 | Open | | Not a part of this work. |

### Measurements of `kingdomTickCost`

One run each, seed 1, 20 kingdoms at the start, 1,200 ticks. The two worlds were not fully equal (95 and 100 villages at the end).

| Value | Before (`e31ff0bc`) | After (`8e49f90a`) |
|---|---|---|
| p50 | 0.37 ms | 0.48 ms |
| p95 | 10.18 ms, more than the limit of 10 ms | 4.77 ms |
| Maximum | 59.0 ms | 55.0 ms |

The timers show one save of 148 ms at the end of the run, and no slow save and no slow world plan in the measured ticks. Thus the cause of the maximum of 55 ms is not known, and C5 is not started.

### Corrections to this report

- **B4:** the probe used building ids with "farm". Such ids do not exist. The real sources were the town hall and the dock (20 water each day for each building), and the oil well by mistake. Only a small town with little use of water fills slowly. The statement that this is the probable cause of the full capital in `docs/issues.md` is withdrawn.
- **C4:** `KingdomActivation` already had timers.

## 2. Bugs

| No. | Title | Severity | Certainty | Effort |
|---|---|---|---|---|
| B1 | A cancelled rail line can never be ordered again | High | Proven | S |
| B2 | A peace vote loses the direction of a demand | High | Proven | S |
| B3 | Peace for goods that do not exist | High | Proven | S |
| B4 | Water fills the stockpile | High | Proven | S |
| B5 | A paid line without builders is never built | High | Proven | S |
| B6 | Far NPC towns build on top of buildings | High | Confirmed | M |
| B7 | A passed peace vote accepts other terms | Medium | Confirmed | S |
| B8 | A parent town can miss its day | Medium | Proven | S |
| B9 | The ids of deleted villages are used again | Medium | Confirmed | M |
| B10 | Aircraft cannot start from a carrier | Medium | Confirmed | M |
| B11 | `TrapGuard` loses its timer and grows without a limit | Medium | Proven | S |
| B12 | Members of the council count as foreigners | Medium | Confirmed | M |
| B13 | The full game-test run stops | Medium, tests only | Proven | S |
| B14 | Goods disappear when a stockpile is full | Low | Confirmed | S |
| B15 | Notification data stays between worlds | Low | Confirmed | S |
| B16 | No code saves a battle report | Low | Confirmed | S |
| B17 | Two finished rules have no caller | Low | Confirmed | M |
| B18 | One view test has an old number | Low, tests only | Proven | S |

### B1. A cancelled rail line can never be ordered again

- **Place:** `sim/rail/RailOrders.java:54-59` (the refusal), `:97-126` (`linked` and `busyNodes`), `:222-246` (`cancel`).
- **What occurs:** a player cancels a line and orders it again. The answer is "These nodes already have a line". The probe got this answer with status `ABANDONED` and `linked=false`. The answer is the same when the town has a different free station node.
- **Cause:** `cancel` sets `ABANDONED`. `linked` and `busyNodes` ignore `ABANDONED`, so the search selects the same pair of nodes. `order` accepts only `FAILED` as a dead line.
- **Fix:** add one method `EdgeStatus.isDead()` for `FAILED` and `ABANDONED`. Use it in all three places.
- **Decision of the user:** `cancel` gives no money back. Is this correct?

### B2. A peace vote loses the direction of a demand

- **Place:** `command/PeaceCommands.java:102-107`, `sim/kingdom/vote/Votes.java:186-190`.
- **What occurs:** a kingdom has two or more members, and its ruler does not decide alone. A member demands 500 crowns. The vote passes. In the probe, the kingdom that demanded had 500 crowns after the vote, and the enemy had 1,500. Both had 1,000 before.
- **Cause:** `openPeaceVote` does not get the value `demand`. `Votes.applyOutcome` always writes the own kingdom as the giver.
- **Fix:** put the giver in the record `Vote`. Save it with an optional codec field.

### B3. Peace for goods that do not exist

- **Place:** `sim/kingdom/war/Peace.java:101` (the check), `:188-194` (`send`).
- **What occurs:** a kingdom offers 100,000 units each day for 30 days of the good `nothing:at_all`. The offer is worth 60,000 points. The NPC king accepts it and the war ends. The enemy gets 0 units.
- **Cause:** for `GOODS`, `possible` checks only the amount and the days. It does not check the good or the stock. `send` moves only what exists, and a missed payment has no effect.
- **Fix:** accept only known goods. Limit the value to the stock and the production of the giver.
- **Decision of the user:** what occurs when a kingdom does not pay? A good rule is that the war can start again without a loss of reputation.

### B4. Water fills the stockpile

- **Place:** `sim/economy/WaterSupply.java:30-52`.
- **What occurs:** each building with "farm", "well", "dock", "pump" or "town_hall" in its id gives water each day. The use is small. In the probe, a town with 5 citizens, 3 farms and a capacity of 1,500 had 550 water on day 10, 1,100 on day 20 and 1,495 from day 30. Then the stockpile accepts almost no other goods.
- **Cause:** `daily` adds the full supply with no upper limit.
- **Effect on a known item:** `docs/issues.md:29` says that the storage of a capital can become full (1,324 of 1,500). This is the probable cause. I did not run seed 2 to prove it.
- **Fix:** keep only a reserve of a few days of water. Replace `String.contains` with an effect in the building data, because a new id such as `farmhouse` also gives water.

### B5. A paid line without builders is never built

- **Place:** `sim/rail/build/RailProgress.java:16-22`. Its only callers are `RailOrders.confirm` (`sim/rail/RailOrders.java:171`) and `RailConstructionService.unblock` (`rail/RailConstructionService.java:221`).
- **What occurs:** a town confirms a line while it has no free builder. It pays the cost (200 in the probe). A builder with a fixed job arrives later. After 5 days, the status is `BUILDING`, the progress is 0.0 and the builder has no line. The same applies when all builders of a line die or become soldiers (this second case is Confirmed).
- **Cause:** the game assigns builders one time only.
- **Fix:** call `RailProgress.assign` each day for each line with the status `BUILDING` that has no living builder.

### B6. Far NPC towns build on top of buildings

- **Place:** `growth/GrowthService.java:106-107` (new building), `:89-90` with `:123-135` (upgrade).
- **What occurs:** an unloaded NPC town orders a building. The position is the town centre plus `(count % 5) * 6` and `(count / 5) * 6`, at the height of the centre. The code does not check the terrain, the roads or the other buildings. The first positions are at the bell of the town. The items go to the backlog, and the game writes the blocks when a player comes near.
- **Second case:** an upgrade always uses rotation 0. A building that has a different rotation gets the new level in the wrong direction.
- **Cause:** the far path does not use the checks of the near path.
- **Relation to documents:** `docs/issues.md:67` says only that the result is not measured.
- **Fix:** take a free plot of the settlement plan (`WorldPlan.settlement`), which exists without loaded chunks. If no plot is free, do not build. Use the saved rotation for an upgrade.

### B7. A passed peace vote accepts other terms

- **Place:** `sim/kingdom/vote/Votes.java:180-185`.
- **What occurs:** members vote for peace with specified terms. Before the vote ends, the enemy sends its own offer. The passed vote accepts that offer, although nobody voted for its terms.
- **Cause:** the code looks for each offer of the enemy and does not compare the terms.
- **Fix:** save the id or the terms of the offer in the vote. Accept only that offer.

### B8. A parent town can miss its day

- **Place:** `sim/Simulation.java:200-204`, `sim/Village.java:185-187`, `sim/economy/CampStep.java:60-81`.
- **What occurs:** the day loop goes through the villages in the order of their ids. A camp recruits citizens from its parent town. If the parent has a higher id than the camp, `contains(parent)` is then false and the parent has no day: no food use, no tax, no births. In the probe, the parent had 980 food when it came first and 1,000 when it came second.
- **When:** the parent usually has a lower id. `Claims.followParents` (`sim/kingdom/Claims.java:158`) gives a camp a new parent after a town is lost. That parent can have a higher id.
- **Cause:** a `HashSet` contains objects whose hash changes during the loop.
- **Fix:** collect the ids in a `Set<Integer>`. This also gives the gain of S1.

### B9. The ids of deleted villages are used again

- **Place:** `sim/kingdom/Kingdoms.java:30` and `:38-39` (highest id plus 1), `sim/kingdom/Claims.java:184` (deletes an outpost), `citizen/CitizenBodies.java:77-95` and `:229-248`.
- **What occurs:** the newest outpost disappears and the next claim gets the same id. A saved body of an old citizen loads with its chunk. The code binds it to a citizen of the new village, far from its home. Golem tags `civ_village_<id>` and the data of B15 have the same problem.
- **Cause:** the next id is not saved.
- **Fix:** save a counter for villages and one for kingdoms. Old saves start at the highest id plus 1. Use one id allocator for all types.

### B10. Aircraft cannot start from a carrier

- **Place:** `sim/military/air/Missions.java:137-144` (gives the mission), `:242-249` (removes it), `sim/military/air/Airfield.java:32-37`.
- **What occurs:** an aircraft without an airfield gets a mission from a carrier. The answer is `GIVEN`. In the next step, `Airfield.homeOf` finds no field and the code deletes the mission. The aircraft never starts, although the order had a good result.
- **Cause:** only `give` knows the carrier. `step`, `start` and `finish` know only an airfield. The existing test (`WarOpenItemsTest:131`) checks only `canHost`.
- **Fix:** make one type for "home of an aircraft" with two forms: airfield and carrier deck. Use it in `give` and `step`. Until then, answer `NO_AIRFIELD`.
- **Decision of the user:** build this function now, or refuse the order until later.

### B11. `TrapGuard` loses its timer and grows without a limit

- **Place:** `construction/TrapGuard.java:42` and `:55`.
- **What occurs:** a `WeakHashMap` uses the village as its key. Each change of the village gives a different hash, so the code finds no entry and makes a new one. In the probe, 1,000 changes of one living village gave 1,000 entries. The timer of 200 ticks for a citizen in a closed room starts again and again.
- **Cause:** the same as B8.
- **Fix:** use the village id as the key. Clear the map at `SERVER_STOPPED`. **[structures]**

### B12. Members of the council count as foreigners

- **Place:** the code tests `kingdom.rulers` only. Examples:
  - `construction/BrokenBlocks.java:68-78`: a member loses reputation when he breaks a block of his own town.
  - `village/ReputationListeners.java:72`, `military/body/SoldierBodies.java:196`, `military/craft/CraftBody.java:461`: the same test for damage, soldiers and craft.
  - `realm/Notifications.java:54`, `:77` and `:92`: members get no messages.
  - `military/siege/GateKeeper.java:121`, `sim/rail/train/RailRules.java:82`, `realm/MapSight.java:60`: gate, train and map.
  - `sim/military/tactic/Commander.java:57`: the automatic commander takes an army although its general is online.
- **Cause:** `Roles.kingdomOf` knows members, but the older code uses `Kingdoms.ruledBy`.
- **Fix:** use `Members.isMember` or `Roles.kingdomOf` when the question is "does this player belong to the kingdom". Keep `rulers` for decisions of the ruler. Examine each place, because some are correct (`Crowning`, `Votes`).
- **Decision of the user:** do members count at the town hall clock (`sim/kingdom/war/TownHallClock.java:202`), and can they read the messages of the ruler (`military/MessageItem.java:69`)?

### B13. The full game-test run stops

- **Place:** `BrainGameTest.java:27` and `ParachuteGameTest.java:20` in the `military` package of `src/gametest`. Both have `FIRST_ID = 8871` and the same batch.
- **What occurs:** `Villages.byId` returns the first village with this id. `Armies.enlist` finds no citizens there. `BattleField.army` (`BattleField.java:106` in the same package) throws `NoSuchElementException`. The game catches only `GameTestAssertException`, so the server stops.
- **Proof:** I changed one id in the worktree. All 611 tests then finished in 58.75 s with 3 failures: B18 and two known failures.
- **Can the game have it:** no. The game gets its ids from `Kingdoms.nextVillageId`.
- **Other shared ids:** 9200, 9301, 9400, 9401 and 9601 occur in two test classes each.
- **Fix:** one id allocator for tests. Throw a clear error for a double id. Change runtime exceptions of a test into a test failure.

### B14. Goods disappear when a stockpile is full

- **Place:** `sim/kingdom/war/Raids.java:70-71`, `sim/military/Recruitment.java:224`, `sim/military/Production.java:141`, `sim/military/craft/Wrecks.java:59`.
- **What occurs:** these callers of `stockpile.add` ignore the part that has no space. Loot and refunds are lost with no message. B4 makes this frequent.
- **Fix:** a method that gives the lost amount to the caller. Leave the remaining loot with the raiders, and give refunds the priority over the capacity.

### B15. Notification data stays between worlds

- **Place:** `realm/Notifications.java:38-39` and `:60-62`.
- **What occurs:** `reset()` has no caller in the game. A player closes one world and opens a second one. Village 1 of the new world is compared with village 1 of the old one, and the player gets false building messages. `LAST_HINT` keeps an old game time, so hints can come too late.
- **Fix:** call `reset()` at `SERVER_STOPPED`. Remove the entries of deleted villages and players. `network/PayloadGuard` also never removes players.

### B16. No code saves a battle report

- **Place:** `sim/kingdom/war/WarRecords.java:38-51`, `persist/WarCodecs.java:219` and `:241`.
- **What occurs:** the list `savedReports` is saved and loaded, but only a test calls `addReport`. The list is always empty.
- **Fix:** call it at the end of a battle, or delete the field and its codec part.

### B17. Two finished rules have no caller

- `sim/kingdom/Annexation.java:39`: only tests call `annex`. If you connect it, also move the entries of `claimedLands`. If not, `Claims.settle` cancels the annexed outposts on the next day.
- `sim/military/battle/SeaBattles.java:83-134`: the version of `sink` that lets soldiers swim to a coast. `docs/issues.md:348` knows this. The version without a coast (`:136-150`) repeats its code.
- **Fix:** connect or delete them. See Q9 for more dead code.
- **Decision of the user:** is annexation part of the game?

### B18. One view test has an old number

- **Place:** `openSendsSnapshotThenDeltas` in `ViewSyncGameTest.java:77` (`realm` package of `src/gametest`). It expects 15 parts and gets 16.
- **Fix:** take the number from the list of parts, not from a constant.

## 3. Speed

Times are from a warm JVM on a computer with other work, so use them as an order of magnitude. The state had 118 villages and approximately 6,450 citizens. The probe villages had 25 buildings with 156 columns each. A task that runs in 1 of 20 ticks controls the p95 value.

"Proven" in this table means that I measured the time of this code alone. It does not mean that I measured the gain in the game.

| No. | Title | Gain | Certainty | Effort |
|---|---|---|---|---|
| S1 | The hash of all villages, each second | High: 2.0 to 4.5 ms | Proven | S |
| S2 | The body limit sorts all citizens for each player | High: 2 ms (1 player) to 13 ms (8 players) | Proven | M |
| S3 | A search of all columns for each telegraph pole | High: 9.2 ms for one pole | Proven | S |
| S4 | Saving encodes the full state in one tick | High: 64 to 258 ms | Proven (time), Suspected (cause of the 299 ms) | L |
| S5 | Too many services use the same tick | High (estimate) | Confirmed | S |
| S6 | Searches for ids go through lists | Medium (estimate) | Confirmed | M |
| S7 | The builders make the work list again after each block | Medium (estimate) | Confirmed | M |
| S8 | `TrapGuard` fills up to 8,192 cells for each citizen | Medium (estimate) | Confirmed | M |
| S9 | The server builds the complete view and then compares it | Medium (estimate) | Confirmed | M |
| S10 | Soldiers search and test sight again and again | Medium (estimate) | Confirmed | M |
| S11 | The server can wait for a world plan | Possibly high | Suspected | M |
| S12 | The rail renderer calculates each frame | Low to medium (estimate) | Confirmed | S |
| S13 | Small repeated work | Low (estimate) | Confirmed | S |

### S1. The hash of all villages, each second

`sim/Simulation.java:200` puts all villages in a `HashSet` in each step of 20 ticks. The hash reads each citizen, building and column. The first time took 6.3 ms. A set of ids fixes this and B8 together.

### S2. The body limit sorts all citizens for each player

`citizen/CitizenBodies.java:147-174` makes a candidate for each citizen of the world. `sim/BodyLimit.java:28-47` then sorts the full list one time for each player. The measurement is 2.1 ms for 1 player, 7.3 ms for 4 and 13.2 ms for 8. The time to make the candidates is not included.

**Fix:** use only villages that are near a player. Then keep the nearest ones with a heap of the size of the limit. Do not sort the full list.

### S3. A search of all columns for each telegraph pole

`military/news/TelegraphPoles.java:89-93` looks through each column of each building of each village. It does this for each loaded pole each second. One pole that is not in a building took 9.2 ms in the probe. Ten such poles in view need approximately 90 ms in one tick (estimate). This is a candidate for the longest ticks.

**Fix:** test only villages near the pole, and compare the bounds of a building first. Remember the result until a building changes.

### S4. Saving encodes the full state in one tick

`world/CivSavedData.java:28-32` encodes all data on the server thread. The state is marked as changed in almost each step, so each autosave writes all of it. The village part only took 64 to 83 ms warm and 258 ms cold. This is a candidate for the known tick of 299 ms. To prove it, write the time of the save in the log of the load test.

**Fix, first step:** save the columns of a building as a rectangle plus exceptions, or calculate them from the template. **Second step:** copy the state on the server thread and encode the copy in the background.

### S5. Too many services use the same tick

Many services use `tickCount % 20 == 0`, `% 10 == 0` or `% 100 == 0`: `CitizenBodies`, `TimeDriver`, `Notifications`, `NetherRoads`, `VillagerConversion`, `GateKeeper`, `KingdomActivation`, `SquadLooks` and others. Their times add up in one tick.

**Fix:** one scheduler that gives each service its own tick of the 20. `MemberSync` already uses an offset of 3. This lowers p95 but not the average.

### S6. Searches for ids go through lists

`Villages.byId`, `Kingdoms.byId` and `Kingdoms.of` search a list each time. They occur in loops: `Relations.daily`, `Armies.removeDeadLinks`, `TownHallClock`, `CitizenBodies.syncBodies` and `RailProgress`.

**Fix:** an index in `CivWorldState` that changes only when a village or a kingdom is added or removed. No other code must change the lists directly.

### S7. The builders make the work list again after each block

- `construction/BuilderDispatch.java:142-153` makes the open work again after each finished item, up to 64 times in a tick. `backlog.remove(item)` also searches the full list and compares by content.
- `construction/WorldExecutor.java` filters and sorts in each tick.
- `rail/RailConstructionService.java` sorts the lines in each tick, and `repair` goes through all chunk entries when no chunk was loaded.

**Fix:** keep the open work as a queue that changes with the items. Return early when no new chunk is loaded. **[structures]**

### S8. `TrapGuard` fills up to 8,192 cells for each citizen

`construction/TrapGuard.java` calculates the bounds of all buildings of the town. For each citizen in the box and each placed item, it does two fills of up to 4,096 cells.

**Fix:** calculate the bounds one time for each job. Do one fill from the outside for all citizens together. **[structures]**

### S9. The server builds the complete view and then compares it

`realm/ViewSync.java` builds the full `RealmView` for each open screen each 10 ticks and then finds the difference. The network traffic is small, but the work is not. `realm/MemberSync.java` also makes its state for each player each 10 ticks, with a search of all villages for known kingdoms.

**Fix:** a change counter for each part. Build only the parts that changed. Share parts between members of one kingdom.

### S10. Soldiers search and test sight again and again

- `military/SoldierDriver.java:403` streams all squad members for each mob to find a friend.
- `military/SoldierDriver.java:350-360` does a sight test for each enemy in each decision.
- One decision reads the entities near the soldier several times.
- `military/battle/Handover.java`: `gap` compares each soldier of one side with each soldier of the other side.

The path searches already have a budget, so they are not the probable cause. I did not find a proof for the known 189 ms.

**Fix:** one entity list for each decision, a set of friend ids for each battle, and one budget for sight tests. Then measure the battle of 240 soldiers again. **[guns]**

### S11. The server can wait for a world plan

`worldgen/WorldPlan.java:181` uses a cache that calculates a missing entry. If a background thread calculates the same entry, the caller must wait. Callers on the server thread are `growth/FortService.java:78`, `growth/GrowthService.java:221` and `military/PatrolPoints.java:29`. World generation uses the same cache. This is a candidate for the known tick of 27.9 s (`docs/issues.md:285`). A second candidate is the planning work in `WorldPlan.create`.

**Missing proof:** a thread dump or a timer around `cached`. **Fix after the proof:** server code asks "is it ready" and comes back later, as `KingdomActivation` already does.

### S12. The rail renderer calculates each frame

`RailTrackRenderer.collect` (`client/rail` in `src/client`) samples the curve and makes new light arrays for each piece of track in each frame. It samples the curve before it tests if the piece is visible.

**Fix:** save the centre and the points of each piece. Update the light less frequently.

### S13. Small repeated work

- `village/VillagerConversion.java`: an entity search for each village each second, also for unloaded villages.
- `growth/FortService.java:29`: a map with a complete `SettlementPlan` as its key. Each access calculates a deep hash. Use the site key.
- `sim/military/battle/Encounters.java:49-63` and `:73-88`: builds the same grid two times.
- `sim/military/Garrison.java` (`removeLost`) and `sim/kingdom/StationTowns.java` (`freeJobs`): a list search in a loop.

## 4. Code quality

| No. | Title | Severity | Certainty | Effort |
|---|---|---|---|---|
| Q1 | Content equality for objects that change | High | Proven | M |
| Q2 | Two concepts for membership | High | Confirmed | M |
| Q3 | State is copied by hand in four places | High | Confirmed | L |
| Q4 | The move of a citizen exists three times | Medium | Confirmed | S |
| Q5 | Repeated helpers for distance, day and loaded chunks | Medium | Confirmed | S |
| Q6 | Rules for placement exist two times | Medium | Confirmed | M |
| Q7 | Very large classes and the hub `CivServer` | Medium | Confirmed | L |
| Q8 | Test data in the state of the game | Medium | Confirmed | S |
| Q9 | Dead code | Medium | Confirmed | S |
| Q10 | Rules that read text | Medium | Confirmed | S |
| Q11 | Equal class names | Low | Confirmed | S |
| Q12 | Real time in the simulation | Low | Confirmed | S |

### Q1. Content equality for objects that change

`sim/Village.java:185-187` and `sim/Kingdom.java:126` calculate a hash from fields that change. The village hash causes B8, B11 and S1. The tests of the save system need a content comparison.

**Fix:** give the tests a method `sameContent`. Then remove `equals` and `hashCode` from these classes. Do the same for other state classes that are used as keys.

### Q2. Two concepts for membership

`Kingdoms.ruledBy`, `Villages.ruledBy` and direct tests of `kingdom.rulers` occur in approximately 35 places. `Members`, `Roles` and `Rights` are the newer concept. This causes B12.

**Shared place:** `Roles` and `Members`. Make `rulers` private after the change.

### Q3. State is copied by hand in four places

Each new field of `Village`, `Kingdom`, `TrainState` or `WarRecords` needs a change in the class, in `copy`, in `equals` and in the codec. `persist/WarCodecs.java:219` puts records in deep pairs because a codec group has a limit of 16 fields. I found no missing field that gives a permanent error, but the risk is high.

**Fix:** divide the state into small records of one topic each. A test compares the list of fields with the codec by reflection.

### Q4. The move of a citizen exists three times

The places are `sim/kingdom/Claims.java` (`moveCitizen`, near line 209), `sim/economy/CampStep.java:73-80` and `sim/kingdom/Flags.java` (`takeAdults`, near line 141).

**Shared place:** a new class `sim/CitizenMoves` with one method that clears home, work, rail and army.

### Q5. Repeated helpers

- **Distance:** approximately 20 classes have their own `distance`, for example `SeaBattles`, `ShoreFire`, `Landings`, `Voyages`, `KingWar` and `Messages`. **Shared place:** `Vec3d` and `Pos` in `sim`.
- **Length of a day:** the number 24,000 occurs as a constant in approximately 10 classes. **Shared place:** `Simulation.DAY_TICKS`, or better a small class `sim/DayTime`.
- **Loaded chunk:** six services have the same test, for example `WorldExecutor:114`, `BuilderDispatch:195` and `NetherRoads:127`. **Shared place:** one class in `world`.
- **Middle of an army:** `Battles.middle(...)` with the same stream occurs many times. **Shared place:** a method of `Army`.
- **Screens:** `MembersScreen` (near line 112) and `RoyalScreen` (near line 380) have an equal block.

A search for equal blocks of 9 lines found only two pairs outside generated files. Thus the repetition is in small helpers and in rules, not in large copied blocks.

### Q6. Rules for placement exist two times

- `construction/PlacementService.java:246-253` and `sim/construction/ConstructionOrders.java:60-65` both test for an overlap.
- `PlacementService` makes the list of foreign villages two times.
- `realm/BuildActions` checks the right two times.
- `sim/kingdom/KingTrade.java:67-95` and `:98-135` have two searches for a seller.
- The far path of B6 uses none of the placement rules.

**Shared place:** `sim/construction/ConstructionOrders` for placement, and one method `findSeller` in `KingTrade`.

### Q7. Very large classes and the hub `CivServer`

| Class | Lines | A possible division |
|---|---|---|
| `SoldierDriver` [guns] | 886 | choice of target, movement, attack |
| `MapComponent` (client) | 883 | input, layers, labels |
| `RealmPartCodec` | 811 | one codec for each part |
| `CivCommands` | 792 | one class for each topic, as the newer commands do |
| `ScaffoldingSupport` [structures] | 766 | plan, blocks |
| `FarBattle` | 589 | search, attack, result |
| `Missions` | 492 | orders, flight, decisions |

`world/CivServer` has approximately 50 getters. Each service can reach each other service, so the real dependencies are not visible. Give a service only the parts that it needs.

`sim/Simulation` has 5 constructors and one method of approximately 100 lines. A list of daily steps in a fixed order is easier to test.

In `FarBattle` (`:70-78` and `:386-439`), 8 fields that start with `lastWanted` make a cache by hand next to the record `CraftSearch`.

### Q8. Test data in the state of the game

`sim/military/MilitaryState` has `brainsForTests`, `armiesOfTheLastTest` and `storm`. `sim/military/tactic/Commander.java:36` and `military/body/SoldierBodies.java:319-331` read such data in the game.

**Fix:** give these values from the outside, as a parameter or an interface. B13 also shows that tests share one world without protection.

### Q9. Dead code

No code in the game uses these methods. Some have tests, and those tests prove nothing about the game.

- `ui/view/OrderSlots`: seven of its methods, for example `activeSlots`, `prune` and `assignGroup`.
- `sim/economy/WaterSupply.waterTrainCars`. It also has no test.
- `sim/kingdom/vote/Votes.rulerAbsent`, `military/FightCounters.hitOnFriend` and `falseReport`.
- `sim/military/craft/DiveMovement.canHitSubmerged`. ADR 0090 knows this one.
- The items B16 and B17.

**Fix:** connect or delete each one.

### Q10. Rules that read text

- `WaterSupply` finds buildings with `String.contains` (B4).
- `network/PlacementPayloadHandler` uses text with the prefixes `MESSAGE:`, `BLOCKER:` and `CLAIM:`. Use a typed record.
- `PlacementService.describe` (`:221-240`) and `RailOrders` make English sentences for the player. Use translation keys, as the other messages do.

### Q11. Equal class names

`LevelGround`, `Reach`, `RoadRoute` and `ReachTest` exist two times in different packages. Give each one a name that says its topic.

### Q12. Real time in the simulation

`sim/Simulation.java:248` gives `System.currentTimeMillis()` to `Votes.step`. Two runs with the same seed can give different results, and a test of `Simulation` cannot control the time.

**Fix:** give the time as a parameter of `advance`. `Votes` already takes it as a parameter.

## 5. Plan

Do the groups in order. The text below each table says which steps can run in parallel.

### Group A: safe test run and dangerous bugs

| Step | Work | Files | Test that proves it | Decision |
|---|---|---|---|---|
| A1 | B13, B18 | `src/gametest` only | The full `runGameTest` finishes | No |
| A2 | B1, B5 | `RailOrders`, `RailProgress`, `RailConstructionService` | Cancel and order again. A builder who comes late builds the line | Refund at a cancel |
| A3 | B2, B7, B3 | `PeaceCommands`, `Votes`, `Peace`, war codecs | A vote with a demand moves the money in the correct direction. A false good is refused | Effect of a missed payment |
| A4 | B4, B14 | `WaterSupply`, building data, `Raids`, `Recruitment`, `Production`, `Wrecks` | A town with 3 farms has free space on day 100. The balance test of seed 2 buys the metal | No |

A1 comes first. The other steps then have a complete test run. A2, A3 and A4 can run in parallel.

### Group B: identity

| Step | Work | Files | Test that proves it | Decision |
|---|---|---|---|---|
| B-1 | B8, S1 | `Simulation` | The parent uses food in both orders | No |
| B-2 | B11, S8 | `TrapGuard` | 1,000 changes give one entry. Wait for the structures agent | No |
| B-3 | B9 | `Kingdoms`, `Claims`, `CivWorldState`, codecs | Delete an outpost, claim again, and get a new id. An old save loads | No |
| B-4 | Q1 | `Village`, `Kingdom`, tests | All save tests pass with `sameContent` | No |

B-1, B-2 and B-3 can run in parallel. Do B-3 after A3, because both change codecs. Do B-4 last.

### Group C: speed

| Step | Work | Files | Test that proves it | Decision |
|---|---|---|---|---|
| C1 | S3 | `TelegraphPoles` | A time test with 118 villages and 10 poles | No |
| C2 | S2 | `BodyLimit`, `CitizenBodies` | The same selection as before, and a time test | No |
| C3 | S5 | A new scheduler and the services | `kingdomTickCost`: lower p95 | No |
| C4 | Timers for S4 and S11 | `CivSavedData`, `WorldPlan` | The log names the cause of the longest tick | No |
| C5 | S4 or S11, as C4 shows | The same files | The load test: longest tick | No |
| C6 | S6, S7, S9, S10, S12, S13 | See the items | The load test with 240 soldiers and 8 players | No |

C1, C2 and C4 can run in parallel. Do C3 after C1 and C2, because it changes the same services.

### Group D: missing functions

| Step | Work | Test that proves it | Decision |
|---|---|---|---|
| D1 | B6: use the plots of the settlement plan | An unloaded town grows by 5 buildings, and no footprints overlap | No |
| D2 | B12 with Q2 | One test for each changed place, with a council member | Town hall clock and messages for members |
| D3 | B10: carrier as a home, or refuse the order | An aircraft on a carrier starts and returns, or the order is refused | Build it now or later |
| D4 | B15, B16, B17, Q9 | Two worlds one after the other give no false message | Annexation and battle reports: connect or delete |

D1, D2 and D3 can run in parallel. Do D4 after D2, because both change `Notifications`.

### Group E: structure

Do Q4, Q5, Q8, Q10, Q11 and Q12 as small changes, one item for each change. Do Q6 after D1. Do Q3 and Q7 last, one class at a time. Do not divide `SoldierDriver` and `ScaffoldingSupport` before the other agents finish. The existing unit and game tests prove these steps, because the behaviour must not change.

## 6. Not examined, and open suspicions

### Not examined

- Most client screens and renderers: `MapComponent`, `RoyalScreen`, ghost blocks and the HUDs.
- The gun code and gun models, except `GunActions`.
- Animated structures, templates and the resource files (JSON). Thus I did not look for equal values in the data files.
- The mixins for region files and saving.
- The planners of the world generation in detail, and the brain trainer.
- `Marches`, `Landings`, tactics and siege blocks in detail.
- Cargo and passengers of trains.
- Most ADR texts. I searched them only for the topics of some findings.
- Real multiplayer and real frame times. I did not start the client.

### Suspicions that need more proof

- **Client data after a disconnect.** Some handlers use `client.execute`, others clear a map directly, for example `RailTrackRenderer.java:59`. Missing: on which thread the event runs in this version.
- **Division by zero.** `sim/kingdom/KingOrders.java:63` divides by `unitPrice` before a check. `KingTrade.java:100` has the check, but later. Missing: a path that gives the price 0.
- **Incomplete region.** If a background task of `Territory.fillRows` fails, the region can stay incomplete. Missing: a test with a rejected task.
- **Factory share.** `Village.factoryShare` is not saved and is 1 until the next day. Missing: the size of the effect.
- **Transport food.** `Missions.give` takes the food from the town before the start. If the airfield is lost before the start, the mission ends and the food is probably lost. Missing: a test.
