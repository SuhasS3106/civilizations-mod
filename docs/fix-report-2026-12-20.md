# Bug Fix Report, 2026-12-20

This report documents the fixes made for 1 Critical, 9 High, 8 Medium, and 6 Low issues across commits `00521b9` to `e8768d5` on `main`.

## Summary Table

| # | Severity | Issue | Commit | Verification |
|---|---|---|---|---|
| 1 | Critical | Shift-click flag crafting | `00521b9` | `FlagCraftingGameTest` (6/6), `./gradlew.bat check` |
| 2 | High | `Claims.start` free outposts and resource dupe | `5e8ca50` | `ClaimsTest`, `./gradlew.bat check` |
| 3 | High | `Kingdom.copy()` drops 5 persistent fields | `fc3b618` | `KingdomsTest`, `./gradlew.bat check` |
| 4 | High | Citizen ID collisions and stale source references | `8e42c2f` | `FlagsTest`, `CampStepTest`, `./gradlew.bat check` |
| 5 | High | `heldEdges` leak in `RailBuilderDispatch` | `71bab40` | `RailWorkQueueTest`, `./gradlew.bat check` |
| 6 | High | `Trains.turnBack()` distance teleport | `efae03f` | `TrainsTest`, `./gradlew.bat check` |
| 7 | High | Cargo and passenger loss when destination is missing | `f1d86cd` | `TrainsTest`, `./gradlew.bat check` |
| 8 | High | Unbounded `ArrayList` allocation on packet decode | `b052b7b` | `RealmPayloadsTest`, `./gradlew.bat check` |
| 9 | High | `STATION_BUSY` bypassed on overlapping build | `87c15cc` | `ConstructionOrdersTest`, `./gradlew.bat check` |
| 10 | High | `KingdomActivation` cooldown bypass and double dispatch | `bb6d883` | `./gradlew.bat check` |
| 11 | Medium | `Annexation.pay()` divide by zero on dangling IDs | `ec2c8e3` | `AnnexationTest`, `./gradlew.bat check` |
| 12 | Medium | `Simulation.advance` ticks removed outposts | `ed05a8c` | `SimulationTest`, `./gradlew.bat check` |
| 13 | Medium | `DailyAccount.compute` checks empty outpost treasury | `4ac17a4` | `DailyAccountTest`, `./gradlew.bat check` |
| 14 | Medium | `StationTowns.assigned` ignores `workplaceId` and counts dead | `26a9c1d` | `StationTownsTest`, `./gradlew.bat check` |
| 15 | Medium | Key-space collision in `TerritoryService.pending` | `6d9115c` | `./gradlew.bat check` |
| 16 | Medium | Synchronous chunk loading in `PlacementService` | `c5ed821` | `./gradlew.bat check` |
| 17 | Medium | Missing dimension check in `Coronation` | `a335768` | `./gradlew.bat check` |
| 18 | Medium | `WorldExecutor.teardownRemote` gates on one arbitrary element | `dcb0c5f` | `./gradlew.bat check` |
| L1 | Low | `CoronationScreen.onResult` renders translation keys literally | `cc3ff5e` | `compileClientJava`, `checkstyleClient` |
| L2 | Low | Static caches and rate-limit maps not cleared on disconnect/stop | `8a3c412` | `./gradlew.bat check` |
| L3 | Low | `Revolt` dead-citizen weighting and empty-ruler guard | `28bd148` | `RevoltTest`, `./gradlew.bat check` |
| L4 | Low | `CitizenBodies` keeps stale `NearWork` claims on death/discard | `8d0a42e` | `NearWorkTest`, `./gradlew.bat check` |
| L5 | Low | `ScaffoldingSupport` missing `getChunkNow` checks | `b6c5394` | `./gradlew.bat check` |
| L6 | Low | `RealmRequests.setBanner` does not validate `Banner.PATTERNS` | `e8768d5` | `./gradlew.bat check` |

---

## Critical

### 1. Shift-click flag crafting bug (`00521b9`)

- **Root cause:** `CraftingMenu.quickMoveStack` moves the count-1 `FlagItem` into the player inventory before `slot.onTake` runs, shrinking both `taken` and slot `0` to `ItemStack.EMPTY`. `ResultSlotMixin.civilizations$readFlagCost` then evaluated `flag = false` and skipped charging `perSlot - 1`. In addition, because `FlagCrafting` places the result without a registered `RecipeType.CRAFTING` entry, `ResultSlot.getRemainingItems` fell back to `copyAllInputItems`, returning full stacks into the grid after removing 1 item.
- **Changes:**
  - Created `src/main/java/io/github/suhass3106/civilizations/economy/FlagResultSlot.java` as a hook interface implemented by `ResultSlotMixin`.
  - Updated `src/main/java/io/github/suhass3106/civilizations/mixin/CraftingMenuMixin.java` with `HEAD` and `RETURN` injections on `quickMoveStack` to mark and clear `pendingFlagTake` on the result slot when a server player shift-clicks `CivItems.FLAG`.
  - Updated `src/main/java/io/github/suhass3106/civilizations/mixin/ResultSlotMixin.java` to recognize `pendingFlagTake` in `onTake`, return empty remainders in `getRemainingItems` when `civilizations$flagPerSlot > 0`, and reset `civilizations$flagPerSlot = 0` at `onTake` tail.
  - Guarded `FlagCrafting.removeFromEach` against `amount <= 0` in `src/main/java/io/github/suhass3106/civilizations/economy/FlagCrafting.java`.
  - Added `shiftClickPaysForEachFlag` and `directTakePaysPerSlot` in `src/gametest/java/io/github/suhass3106/civilizations/economy/FlagCraftingGameTest.java`.

---

## High

### 2. `Claims.start` never charges the parent settlement (`5e8ca50`)

- **Root cause:** `Claims.start` checked that the parent held `OUTPOST_COINS` (120) and `OUTPOST_WOOD` (60), then created the outpost without withdrawing or removing them. A later `Claims.cancel` called `refund()` and duplicated 120 coins and 60 wood.
- **Changes:**
  - Added `parent.treasury.withdraw(OUTPOST_COINS)` and `parent.stockpile.remove(Goods.WOOD, OUTPOST_WOOD)` right after all refusal checks pass in `src/main/java/io/github/suhass3106/civilizations/sim/kingdom/Claims.java`.
  - Added `startChargesParentAndCancelDoesNotDuplicateResources` in `src/test/java/io/github/suhass3106/civilizations/sim/kingdom/ClaimsTest.java`.

### 3. `Kingdom.copy()` drops 5 persistent fields (`fc3b618`)

- **Root cause:** `Kingdom.copy()` omitted `lastFlagDay`, `annexations`, `heldCells`, `unrestDays`, and `pendingNotices`.
- **Changes:**
  - Copied all 5 fields in `src/main/java/io/github/suhass3106/civilizations/sim/Kingdom.java`.
  - Added `kingdomCopyPreservesAllFields` in `src/test/java/io/github/suhass3106/civilizations/sim/kingdom/KingdomsTest.java`.

### 4. Citizen ID collisions and stale source references on creation/transfer (`8e42c2f`)

- **Root cause:** `Flags.newSettlers` hardcoded IDs `1..5` without advancing `village.nextId`. `Flags.takeAdults`, `Claims.moveCitizen`, and `CampStep.recruit` reused source-village citizen IDs without allocating via `to.newId()` and left source-village fields (`railEdgeId`, and in `Flags.takeAdults` also `homeBuildingId`, `workplaceId`, `workplaceOverride`, `job`, `jobOverride`) intact.
- **Changes:**
  - Added `Citizen.copyWithId(int newId)` in `src/main/java/io/github/suhass3106/civilizations/sim/Citizen.java` and delegated `copy()` to it.
  - Updated `Flags.newSettlers` and `Flags.takeAdults` in `src/main/java/io/github/suhass3106/civilizations/sim/kingdom/Flags.java` to allocate IDs via the target village's `newId()` and clear all source-village references and jobs.
  - Updated `Claims.moveCitizen` in `src/main/java/io/github/suhass3106/civilizations/sim/kingdom/Claims.java` and `CampStep.recruit` in `src/main/java/io/github/suhass3106/civilizations/sim/economy/CampStep.java` to reallocate IDs via `to.newId()` / `outpost.newId()` and clear `homeBuildingId`, `workplaceId`, `railEdgeId`, and (in `Claims.moveCitizen`) `workplaceOverride` and `jobOverride`.
  - Added `newSettlersAdvanceNextIdAndTakenAdultsClearOldReferences` in `src/test/java/io/github/suhass3106/civilizations/sim/kingdom/FlagsTest.java` and `recruitReallocatesUniqueIdsAndClearsRailEdge` in `src/test/java/io/github/suhass3106/civilizations/sim/economy/CampStepTest.java`.

### 5. Permanent `heldEdges` leak in `RailBuilderDispatch` blocks repairs (`71bab40`)

- **Root cause:** `RailBuilderDispatch.tick()` only iterated `EdgeKind.MAIN` edges with `EdgeStatus.BUILDING`. When an edge transitioned to `ACTIVE`, `BLOCKED`, or `ABANDONED`, it was never unheld, blocking future repair buckets in `RailWorkQueue.drain()`. `RailWorkQueue.removeEdge` and `clear` also left `heldEdges` populated.
- **Changes:**
  - Added `heldEdges()` and cleared `heldEdges` in `removeEdge` and `clear` in `src/main/java/io/github/suhass3106/civilizations/rail/RailWorkQueue.java`.
  - Added `releaseStale` in `src/main/java/io/github/suhass3106/civilizations/rail/RailBuilderDispatch.java` to unhold and clear `railNearWork` and builder tasks for any edge ID no longer in `BUILDING`.
  - Added `removeEdgeAndClearReleaseHeldEdges` in `src/test/java/io/github/suhass3106/civilizations/rail/RailWorkQueueTest.java`.

### 6. `Trains.turnBack()` distance teleports trains past route end (`efae03f`)

- **Root cause:** `turnBack()` summed `origins` + `main` into `back` even though the reversed route starts at `main` without `origins`, causing trains near the origin to clamp beyond `main` and past the new route chain length.
- **Changes:**
  - Computed `originsLength`, evaluated `main.length() - (train.distance - originsLength - train.length())`, and clamped to `[0, newChainLength]` in `src/main/java/io/github/suhass3106/civilizations/sim/rail/train/Trains.java`.
  - Added `turnBackNearOriginStaysWithinNewRoute` in `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/TrainsTest.java`.

### 7. Cargo and passenger loss/stranding when destination village is missing (`f1d86cd`)

- **Root cause:** When `stationVillage(...)` was empty, `Trains.unload()` left cargo and food on the train, left passengers with missing home villages in `train.passengers`, and returned `0`, skipping `ARRIVING` dwell ticks.
- **Changes:**
  - Fallback-unloaded cargo and food to `train.villageId`, added returned passenger count to `unloaded`, and removed/logged passengers whose `originVillageId()` no longer exists in `src/main/java/io/github/suhass3106/civilizations/sim/rail/train/Trains.java`.
  - Added `missingDestinationUnloadsCargoHomeAndClearsLostPassengers` in `src/test/java/io/github/suhass3106/civilizations/sim/rail/train/TrainsTest.java`.

### 8. Unbounded `ArrayList` allocation on packet decode (`b052b7b`)

- **Root cause:** `RealmPartCodec.readList` read an unchecked `VarInt` size and allocated `new ArrayList<>(size)` directly on the Netty IO thread.
- **Changes:**
  - Added `readList(FriendlyByteBuf, Function, int maxSize)` rejecting `size < 0 || size > maxSize` with `DecoderException` and bounding initial allocation capacity (with a `16384` default cap on the 2-argument overload), and bounded `readBanner` with `Banner.MAX_LAYERS` in `src/main/java/io/github/suhass3106/civilizations/network/RealmPartCodec.java`.
  - Bounded `BuyTrain.CODEC` with `RailRequests.MAX_CARS` in `src/main/java/io/github/suhass3106/civilizations/network/RealmPayloads.java`.
  - Added `oversizedAndNegativeListsAreRejectedOnDecode` in `src/test/java/io/github/suhass3106/civilizations/network/RealmPayloadsTest.java`.

### 9. `STATION_BUSY` bypassed on overlapping `PlacementConfirm` (`87c15cc`)

- **Root cause:** `ConstructionOrders.build` and `PlacementService.evaluate` did not check `RailRules.stationBusy` for overlapped buildings when `demolishConfirmed = true`.
- **Changes:**
  - Added `RailNetwork`-accepting `ConstructionOrders.build` overloads that reject with `Invalid.STATION_BUSY` if any overlapped building has a busy station in `src/main/java/io/github/suhass3106/civilizations/sim/construction/ConstructionOrders.java`.
  - Checked `RailRules.stationBusy` for overlapped buildings in `PlacementService.evaluate` and passed `civ.state().rail` in `PlacementService.confirm` in `src/main/java/io/github/suhass3106/civilizations/construction/PlacementService.java`.
  - Extended `upgradeAndDemolishRefuseBusyStation` in `src/test/java/io/github/suhass3106/civilizations/sim/construction/ConstructionOrdersTest.java`.

### 10. `KingdomActivation` cooldown bypass and double dispatch (`bb6d883`)

- **Root cause:** `finish()` called `step(server, civ)` immediately (bypassing `INTERVAL_TICKS = 100`), skipped founding on first discovery because `capitalKnown` was `false`, and left `working = true` if `planningExecutor().execute(...)` threw `RejectedExecutionException`.
- **Changes:**
  - Reset `working = false` on `RejectedExecutionException`, removed the tail `step(server, civ)` call in `finish()`, and checked `withinRadius` plus `Founding.founded(...).isEmpty()` directly inside `finish()` in `src/main/java/io/github/suhass3106/civilizations/world/KingdomActivation.java`.

---

## Medium

### 11. `Annexation.pay()` divide by zero on dangling village IDs (`ec2c8e3`)

- **Root cause:** `annex()` withdrew `price` before filtering `target.villageIds` to existing villages (`joined`), throwing `ArithmeticException` when all IDs were dangling; `price()` also counted missing villages and dead citizens.
- **Changes:**
  - Resolved `joined` before charging, refused with `AnnexRefusal.WRONG_PLACE` if `joined.isEmpty()`, and computed `price` from `joined` and `!c.dead` citizens in `src/main/java/io/github/suhass3106/civilizations/sim/kingdom/Annexation.java`.
  - Added `danglingVillageIdsRefuseWithoutWithdrawingAndDeadCitizensDoNotCount` in `src/test/java/io/github/suhass3106/civilizations/sim/kingdom/AnnexationTest.java`.

### 12. `Simulation.advance` continues ticking outposts removed by `Claims.settle` (`ed05a8c`)

- **Root cause:** `Simulation.advance` snapshotted `state.villages` into `all` before the tick loop and did not refresh or check membership after `Claims.settle`.
- **Changes:**
  - Refreshed `all` after the daily kingdom/claims/revolt phase and guarded the village loop with `if (!state.villages.contains(v)) { continue; }` in `src/main/java/io/github/suhass3106/civilizations/sim/Simulation.java`.
  - Added `removedOutpostIsNotTickedAfterClaimsSettle` in `src/test/java/io/github/suhass3106/civilizations/sim/SimulationTest.java`.

### 13. `DailyAccount.compute` checks outpost treasury instead of parent's (`4ac17a4`)

- **Root cause:** `DailyAccount.compute` used `village.treasury.balance()` instead of `funds.treasury.balance()`, preventing outposts from drawing on parent funds beyond daily tax and levy.
- **Changes:**
  - Added `DailyAccount.compute(Village, long treasuryBalance, SimConfig, long day)` in `src/main/java/io/github/suhass3106/civilizations/sim/DailyAccount.java` and passed `funds.treasury.balance()` from `src/main/java/io/github/suhass3106/civilizations/sim/DailyStep.java`.
  - Added `outpostDrawsWagesFromParentFundsTreasury` in `src/test/java/io/github/suhass3106/civilizations/sim/DailyAccountTest.java`.

### 14. `StationTowns.assigned` ignores `workplaceId` and counts dead citizens (`26a9c1d`)

- **Root cause:** `assigned()` checked only `c.workplaceOverride` and did not filter `!c.dead`.
- **Changes:**
  - Filtered `!c.dead` and matched `c.workplaceOverride != null ? c.workplaceOverride : c.workplaceId` in `src/main/java/io/github/suhass3106/civilizations/sim/kingdom/StationTowns.java`.
  - Added `freeJobsCountsWorkplaceIdAndIgnoresDeadCitizens` in `src/test/java/io/github/suhass3106/civilizations/sim/kingdom/StationTownsTest.java`.

### 15. Key-space collision in `TerritoryService.pending` (`6d9115c`)

- **Root cause:** `prefetchRegion()` inserted region batch keys into the same `pending` set used by `at()` for individual chunk keys.
- **Changes:**
  - Separated `pendingBatches` from `pending` and cleared it in `setTestPlan` in `src/main/java/io/github/suhass3106/civilizations/world/TerritoryService.java`.

### 16. Synchronous chunk loading in `PlacementService.evaluate` / `confirm` (`c5ed821`)

- **Root cause:** Neither `evaluate` nor `confirm` verified `getChunkNow` across the footprint + buffer bounding box before reading world blocks/heightmap.
- **Changes:**
  - Added `PlacementService.loaded` and `PlacementService.chunksLoaded` and guarded `evaluate` and `confirm` in `src/main/java/io/github/suhass3106/civilizations/construction/PlacementService.java`.
  - Reused `PlacementService.loaded` / `chunksLoaded` from `src/main/java/io/github/suhass3106/civilizations/realm/BuildActions.java`.

### 17. Missing dimension check in `Coronation` (`a335768`)

- **Root cause:** `Coronation.confirm` checked coordinate distance without verifying `Level.OVERWORLD`.
- **Changes:**
  - Required `player.level().dimension() == Level.OVERWORLD` in both `offer` and `confirm` in `src/main/java/io/github/suhass3106/civilizations/village/Coronation.java`.

### 18. `WorldExecutor.teardownRemote` gates on one arbitrary `HashSet` element (`dcb0c5f`)

- **Root cause:** `teardownRemote` checked `isLoaded(level, village.scaffolding.iterator().next())`, skipping teardown for the whole village when that arbitrary position was unloaded.
- **Changes:**
  - Filtered `ScaffoldingSupport.retired(...)` to loaded positions before checking `nearPlayer` and tearing down in `src/main/java/io/github/suhass3106/civilizations/construction/WorldExecutor.java`.

---

## Low

- **L1 (`cc3ff5e`) — `CoronationScreen.onResult` translation keys:** Replaced `Component.literal(result.message())` with `Component.translatable(result.message())` in `src/client/java/io/github/suhass3106/civilizations/client/screen/CoronationScreen.java`.
- **L2 (`8a3c412`) — Static caches/maps cleared on disconnect and server stop:**
  - Cleared `LAST_REQUEST` on `ServerPlayConnectionEvents.DISCONNECT` and `ServerLifecycleEvents.SERVER_STOPPED` and guarded `now >= last` in `src/main/java/io/github/suhass3106/civilizations/realm/RealmRequests.java`.
  - Cleared `LAST_QUERY` on `ServerPlayConnectionEvents.DISCONNECT` and `ServerLifecycleEvents.SERVER_STOPPED` and guarded `now >= last` in `src/main/java/io/github/suhass3106/civilizations/network/PlacementPayloadHandler.java`.
  - Added `ScaffoldPlan.clear()` in `src/main/java/io/github/suhass3106/civilizations/construction/ScaffoldPlan.java` and invoked it on `SERVER_STOPPED` in `src/main/java/io/github/suhass3106/civilizations/construction/WorldExecutor.java`.
  - Reset `AnchorPrediction.predicted` on `ClientPlayConnectionEvents.DISCONNECT` in `src/client/java/io/github/suhass3106/civilizations/client/train/AnchorPrediction.java`.
- **L3 (`28bd148`) — `Revolt` minor guards:** Excluded dead citizens in `meanApproval`, guarded empty `kingdom.rulers` in `overthrow` and `daily` in `src/main/java/io/github/suhass3106/civilizations/sim/kingdom/Revolt.java`, and added `deadCitizensDoNotWeightApprovalAndEmptyRulersDoNotThrow` in `src/test/java/io/github/suhass3106/civilizations/sim/kingdom/RevoltTest.java`.
- **L4 (`8d0a42e`) — `CitizenBodies` stale `NearWork` claims:** Added `NearWork.release(int citizenId)` in `src/main/java/io/github/suhass3106/civilizations/sim/construction/NearWork.java`, invoked it on death and discard in `src/main/java/io/github/suhass3106/civilizations/citizen/CitizenBodies.java`, and added `releaseUnblocksPrefixWithoutShiftingClaims` in `src/test/java/io/github/suhass3106/civilizations/sim/construction/NearWorkTest.java`.
- **L5 (`b6c5394`) — `ScaffoldingSupport` chunk-loaded guards:** Added `isLoaded` (`getChunkNow`) checks to `towerColumns`, `nextEscapeBridgeBlock`, `nextEscapeStep`, `canHoldScaffolding`, `isStand`, `canCarryBridge`, and `scaffoldingDistance` in `src/main/java/io/github/suhass3106/civilizations/construction/ScaffoldingSupport.java`.
- **L6 (`e8768d5`) — `RealmRequests.setBanner` pattern validation:** Validated layer patterns against `Banner.PATTERNS.contains(layer.pattern())` in `src/main/java/io/github/suhass3106/civilizations/realm/RealmRequests.java`.

---

## Verification

- `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:flag_crafting*"` passed (6/6 tests passed after commit `00521b9`).
- `./gradlew.bat check` passed after the final code commit (`e8768d5`), covering main/client/gametest/test compilation, `checkstyleMain`, `checkstyleClient`, `checkstyleGametest`, `checkstyleTest`, and the full JUnit `:test` suite.
