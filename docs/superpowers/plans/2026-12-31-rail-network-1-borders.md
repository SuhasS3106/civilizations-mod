# Borders Implementation Plan (step 1 of the rail network)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The land of a kingdom is in one piece, a planted flag takes land, and resource land belongs to the kingdom around it.

**Architecture:** A new pure class `LandMap` calculates the land in tiles of 32 × 32 chunks from an immutable list of seats (`Seats`). `Territory` stays the only place that answers questions about land, and reads the tiles. `TerritoryService` looks for changed seats, calculates the changed tiles on the worker, and then replaces them. `FirstOwners` and its settings go away.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, Gradle, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-31-rail-network-design.md`, section 13. Sections 12.3 (values for taken land) and 15.3 (speed) also apply.

## Global Constraints

- No comments in code.
- Look in `docs/owners.md` before you write a helper. Add no line to a list in `config/architecture/`. If a check fails, repair the code.
- `sim` imports no Minecraft, Mojang or Fabric class.
- Documents are in Simplified Technical English.
- Old worlds do not need a migration. Do not write one.
- The server thread never calculates land. It gets the old answer until the new one is ready (ADR 0047).
- Values of the spec: gap 8 chunks; relation −40 (`land_taken`) and reputation −30 when a flag takes land; a changed seat gives new borders in less than 2 seconds.
- Commit after each task, on the branch `rail-network`. Do not push. A commit has no co-author and no "generated" line.
- Do not start the game to play it.

`J` is `src/main/java/io/github/suhass3106/civilizations`, `T` is `src/test/java/io/github/suhass3106/civilizations`, `G` is `src/gametest/java/io/github/suhass3106/civilizations`.

Unit test: `./gradlew test --tests '*ClassName'`. Game test: `./gradlew runGameTest -PgameTestFilter=<filter>`. World check: `./gradlew runWorldgenCheck -PworldgenCheckFilter=<name>`. Two game tests fail already and are in `docs/issues.md`: `golemRepairCountsOnceForOneClick` and `surfaceKillNearBellGivesReputation`. No other test can fail.

## Review Focus

- Two players look at the map while a flag changes the land. The map shows the old land until the new land is complete. It never becomes empty. (Task 5)
- A town changes its kingdom in a war. The land, the forests around it and the gaps change with it. (Tasks 2 and 5)
- A forest between two kingdoms has an outpost of the kingdom with the shorter border. The claim stays. (Task 2)
- The world stops while the worker calculates. There is no error, and no answer goes to a closed world. (Task 5)
- Two flags are planted in the same second, near each other. Each one gets the correct land, and no kingdom loses relation two times for one chunk. (Task 6)

## Files

| File | Responsibility |
|---|---|
| `J/sim/kingdom/Realm.java` (new) | Who holds land: an active kingdom or a cell of the world plan |
| `J/sim/kingdom/Seats.java` (new) | Immutable picture of all places that spread land, and of the claims |
| `J/sim/world/Reaches.java` (new) | The only cache of `Reach.from` |
| `J/sim/kingdom/LandMap.java` (new) | Calculates one tile: seats, gaps, resource lands, scraps |
| `J/sim/kingdom/LandTile.java` (new) | The result for 32 × 32 chunks |
| `J/sim/kingdom/LandTaken.java` (new) | What a new seat gets, and from whom |
| `J/sim/kingdom/FlagSpots.java` (new) | The best place for the flag of a king |
| `J/sim/kingdom/Territory.java` | Answers questions about land. Loses its own calculation. |
| `J/world/TerritoryService.java` | Worker, cache of tiles, replacement of tiles |
| `J/sim/world/FirstOwners.java`, `J/sim/kingdom/NpcResourceLand.java`, `J/sim/kingdom/FlagPreview.java` | Deleted |
| `T/sim/world/FakePlan.java` (new) | One test plan. It replaces the copies in five tests. |

---

### Task 1: Seats, realms and one cache of reaches

**Files:**
- Create: `J/sim/kingdom/Realm.java`, `J/sim/kingdom/Seats.java`, `J/sim/world/Reaches.java`, `T/sim/world/FakePlan.java`
- Modify: `J/sim/world/DistrictKey.java`, `J/sim/Village.java`, `J/sim/kingdom/Founding.java`, `J/sim/kingdom/Territory.java`, `J/sim/world/FirstOwners.java`, `J/sim/world/Reach.java`, `J/realm/BorderTitles.java`, `J/realm/TerritoryMap.java`, `J/realm/KingdomKnowledge.java`
- Test: `T/sim/kingdom/SeatsTest.java`, `T/sim/world/ReachTest.java`, `T/realm/KingdomKnowledgeTest.java`

**Interfaces:**
- Produces:
  - `record Realm(Integer kingdomId, String siteCell)` with `static Realm of(int kingdomId)`, `static Realm ofCell(String siteCell)` and `String key()` (`"k:5"` or `"c:0:1"`). For an active kingdom, `siteCell` is null.
  - `Territory.Holder.realm()` returns `Realm`.
  - `DistrictKey.planted(int villageId)` returns `"v:" + villageId`; `DistrictKey.isPlanted(String)`.
  - `Village.landKey()` returns `Optional<String>`: `siteKey` if it exists; else `DistrictKey.planted(id)` for `VillageKind.SETTLEMENT`; else empty.
  - `Founding.cellText(SiteKey)` becomes public. It is the owner of the text of a cell.
  - `record Seats(Map<String, Realm> founded, Map<String, Realm> cells, List<Seat> planted, Map<String, Realm> claims)` with `static Seats of(CivWorldState state)`, `Realm realmOf(SettlementSite site)`, `Realm realmOf(String seatKey)`.
  - `record Seats.Seat(String key, GroundPad pad, Realm realm)`; `planted` is sorted by village id.
  - `Reaches(WorldSampler sampler, int maxCost)` with `Map<Long, Integer> of(ReachSite site)`.
  - `Reach.owner(long chunk, Map<String, Map<Long, Integer>> reaches)` accepts keys of planted seats. Equal costs: sites of the world plan first in their present order, then planted seats by village id.
  - `FakePlan(long seed, WorldSampler sampler) implements WorldPlanView`.

- [ ] **Step 1: Write the failing tests**

`SeatsTest`:

```java
@Test
void aPlantedTownIsASeatAndAnOutpostIsNot() {
	assertEquals(List.of("v:2"), Seats.of(state).planted().stream().map(Seat::key).toList());
}

@Test
void aCapturedTownBelongsToTheWinner() {
	Kingdoms.addVillage(state, second, townOfTheFirstCell);
	assertEquals(Realm.of(second.id), Seats.of(state).realmOf(townOfTheFirstCell.siteKey));
}

@Test
void aTownThatIsNotFoundedBelongsToItsCell() {
	assertEquals(Realm.ofCell("4:4"), Seats.of(new CivWorldState()).realmOf("s:4:4:1"));
}

@Test
void theSameStateGivesEqualSeats() {
	assertEquals(Seats.of(state), Seats.of(state));
}
```

Add to `ReachTest`: `anOldSeatWinsATie` (a site and `v:7` have cost 40: the site wins; `v:3` and `v:12` have cost 40: `v:3` wins).
Add to `KingdomKnowledgeTest`: `aFlagTownIsKnownLand` (`ownedDistricts` contains `"v:" + id` for a town with no `siteKey`).

- [ ] **Step 2:** Run the three classes. They fail.
- [ ] **Step 3:** Make the classes and methods above. `Seats.of` makes copies, so that the worker never reads the live state. A town of the world plan is in `founded`, not in `planted`.
- [ ] **Step 4:** Use `Reaches` in `Territory` and in `FirstOwners`. Delete both private caches and both `reachOf` methods.
- [ ] **Step 5:** Use `Realm.key()` in `BorderTitles` and `TerritoryMap`. Delete the two expressions that make `"k:"` and `"c:"`. Use `Village.landKey()` in `KingdomKnowledge.ownedDistricts` and `metKingdomIds`.
- [ ] **Step 6:** Use `FakePlan` in `TerritoryTest`, `ClaimsTest`, `DepositClaimTest` and `KingdomKnowledgeTest`, with `FakeSampler` for the land. Delete their private plans.
- [ ] **Step 7:** Add to `docs/owners.md`: "Who holds land, as a key?" → `sim/kingdom/Realm`; "Which places spread land?" → `sim/kingdom/Seats`; "How far does a place reach?" → `sim/world/Reaches`; "What is the land key of a town?" → `Village.landKey`.
- [ ] **Step 8:** Run `./gradlew check`. It passes.
- [ ] **Step 9:** Commit: `refactor(land): seats, realms and one cache of reaches`

---

### Task 2: The land map

**Files:**
- Create: `J/sim/kingdom/LandMap.java`, `J/sim/kingdom/LandTile.java`
- Test: `T/sim/kingdom/LandMapTest.java`

**Interfaces:**
- Consumes: `Seats`, `Realm`, `Reaches`, `Reach.owner`, `FakePlan` (Task 1).
- Produces:
  - `LandMap(WorldPlanView plan, Reaches reaches, Seats seats)` with `LandTile tile(TileKey key)` and `Seats seats()`. It keeps no tiles.
  - `record LandMap.TileKey(int x, int z)` with `static TileKey of(int chunkX, int chunkZ)`; `LandMap.TILE = 32`; `LandMap.GAP = 8`; `LandMap.MARGIN = 32`.
  - `record LandTile(TileKey key, Map<Long, String> seatByChunk, Map<String, String> seatByLand, Map<Long, Integer> commonChunks, Map<Long, Integer> contestedLands)`. `seatByChunk` has the seat key of each owned chunk, also in resource lands. `seatByLand` has the resource lands whose lowest packed chunk is in this tile. The two last maps use `Relations.key`, and only for active kingdoms.

**The calculation.** One tile is calculated in a window: the tile and `MARGIN` chunks on each side. The result of a chunk must not depend on the tile that asks.

1. *Seats.* Each chunk that is not in a resource land gets the seat from `Reach.owner`. The seats are `plan.sites().near(...)` and `seats.planted()`, in the window and the greatest reach around it.
2. *Gaps.* A chunk without a seat, that is not in a resource land and not ocean, looks in the four lines west–east, north–south and the two diagonals. In each direction it goes at most `GAP` chunks, and it stops at ocean and at a chunk of a seat. If both ends of a line have the same realm, the chunk gets the seat of the nearer end. The shortest line wins; then the order above. This step reads only the result of step 1, so the order of the chunks has no effect.
3. *Resource lands.* The land belongs to the realm of its claim. Without a claim, count the sides of its chunks that touch a chunk with a seat outside each resource land. The realm with the highest count wins; for equal counts, the lower `Realm.key()`. The land gets the seat of this realm with the highest count; for equal counts, the lower key. No sides: no owner. For a claim, the seat is the nearest seat of that realm, or the land key itself if the realm has no seat near it. This moves `FirstOwners.borderWinner` here.
4. *Scraps.* Make 4-connected groups of chunks with the same realm, with the resource lands included. A group is **fixed** if it contains the centre chunk of one of its seats, contains a claimed land, or touches the edge of the window. For each group that is not fixed, count its sides that touch fixed groups and its sides that touch free land. If a fixed group of a realm has the highest count, each chunk and each land of the scrap gets the seat of that realm with the highest count. If free land has the highest or an equal count, the scrap becomes free.
5. Count the borders in the tile only: for each chunk, its east side and its south side. A contested land is a resource land without a claim that touches both kingdoms. It counts in the tile of its lowest packed chunk.

- [ ] **Step 1: Write the failing tests**

```java
@Test
void aSmallGapBetweenTwoTownsIsFilled()        // 8 free chunks between two towns of one kingdom: owned
@Test
void aWideGapStaysFree()                       // 17 free chunks: the middle chunk has no seat
@Test
void aGapBetweenTwoKingdomsStaysFree()
@Test
void oceanInAGapStaysFree()
@Test
void aForestInAKingdomBelongsToIt()            // seatByLand gives a seat of the kingdom around it
@Test
void aForestBetweenTwoKingdomsBelongsToTheLongerBorder()
@Test
void aClaimIsStrongerThanTheLongerBorder()
@Test
void aForestThatTouchesNobodyIsFree()
@Test
void anEmptyScrapGoesToTheKingdomAroundIt()
@Test
void aCutPieceWithATownStaysWithItsKingdom()
@Test
void aScrapInTheWildBecomesFree()
@Test
void aPlantedTownTakesLand()                   // the chunk of the flag has "v:<id>", and a town 600 blocks away loses chunks
@Test
void aCaptureMovesTheLandTheForestAndTheGap()
```

Each test puts the seats in the state, makes the land with `FakeSampler`, and asserts `new LandMap(plan, reaches, Seats.of(state)).tile(TileKey.of(cx, cz))` for named chunks. Two tests are for all worlds:

```java
@Test
void neighbourTilesAgree() {
	for (long seed = 0; seed < 20; seed++) {
		LandMap map = noisyWorld(seed);
		assertEquals(ownersFromOneWindow(map, seed), ownersFromFourTiles(map, seed));
	}
}

@Test
void noScrapsInOneHundredWorlds() {
	for (long seed = 0; seed < 100; seed++) {
		assertEquals(List.of(), scraps(noisyWorld(seed)), "seed " + seed);
	}
}
```

`noisyWorld` uses a `FakeSampler` with patches of forest, rock, river and ocean from a hash of the seed. `ownersFromOneWindow` calculates the four tiles with a package-private `LandMap.window(minChunkX, minChunkZ, size)` that uses the same steps for one window around all four. `scraps` lists the groups of step 4 that are not fixed.

- [ ] **Step 2:** Run `LandMapTest`. It fails.
- [ ] **Step 3:** Implement the five steps, one private method for each step. If `LandMap` becomes longer than 300 lines, move steps 3 and 4 to `LandGroups` in the same package.
- [ ] **Step 4:** Run `LandMapTest`. It passes.
- [ ] **Step 5:** Run `./gradlew check`. Commit: `feat(land): a map with gaps, resource lands and no scraps`

---

### Task 3: Territory reads the land map

**Files:**
- Modify: `J/sim/kingdom/Territory.java`, `J/world/TerritoryService.java`, `J/sim/world/WorldPlanView.java`, `J/worldgen/WorldPlan.java`, `J/config/CivConfigModel.java`, `J/config/ConfigMapping.java`, `J/sim/kingdom/KingdomSettings.java`, `J/sim/CivWorldState.java`, `J/persist/StateCodecs.java`, `J/world/CivSavedData.java`, `J/world/CivServer.java`, `G/command/CivCommandsGameTest.java`, `G/realm/ClaimSite.java`, `G/worldgen/ClaimChecks.java`, `G/worldgen/TerritoryChecks.java`
- Delete: `J/sim/world/FirstOwners.java`, `J/sim/kingdom/NpcResourceLand.java`, `T/sim/world/FirstOwnersTest.java`
- Test: `T/sim/kingdom/TerritoryTest.java`

**Interfaces:**
- Consumes: `LandMap`, `LandTile`, `Seats`.
- Produces: `Territory` keeps `at`, `holder`, `holderAt`, `neighboursOf`, `prepareHolder` and `plan` with the same signatures. New: `LandTile tile(TileKey key)` (keeps up to 1,024 tiles), `boolean isReady(TileKey key)`, `Seats seats()`.

- [ ] **Step 1: Write the failing tests** in `TerritoryTest`:

```java
@Test
void aFlagTownHoldsItsLand()             // holderAt(chunk of the flag) is the kingdom of the flag
@Test
void aForestShowsTheKingdomAroundIt()    // holder(forest key) without a claim is this kingdom
@Test
void aGapGivesTheDistrictOfATown()       // at(gap chunk) has a town key and no resource
@Test
void aDepositFollowsTheLandBelowIt()     // new Territory after a capture: holder(deposit key) is the winner
```

Keep `claimReplacesTheFirstOwner` and `mergedKingdomHoldsTheDistrict`. The first gets the name `claimGivesFreeLandToAKingdom`.

- [ ] **Step 2:** Run it. It fails.
- [ ] **Step 3:** Change `Territory`:
  - `at`: the resource land of the plan first, and then `seatByChunk` of the tile. The key of the district is the land key or the seat key.
  - `holder` of a resource land: the claim, then `seatByLand` of the tile with its lowest chunk, then the holder of this seat.
  - `holder` of a planted key: the kingdom of the village with this id. Do not call `SiteKey.parse` for it.
  - `prepareHolder` calculates the tile that `holder` needs.
  - Delete the permanent cache `landBelowDeposits`. The land below a deposit can change now.
- [ ] **Step 4:** Delete `FirstOwners`, `WorldPlanView.firstOwners()`, `NpcResourceLand`, `startResourceLands` and `npcOwnsResourceLand` in the config, the settings, the state, the codec and the tests. `ClaimChecks` finds a free land with `territory.holder(land.key()).isEmpty()`.
- [ ] **Step 5:** `settlementsHoldTheirOwnGround` still passes. In `TerritoryChecks.fastEnough`, measure the first lookup. The limit is 500 ms now. If one tile needs more, calculate the reaches of its seats in parallel on the territory pool. If it is still slower, stop and tell the user the number. Do not raise the limit.
- [ ] **Step 6:** Run `./gradlew check`, `./gradlew runWorldgenCheck -PworldgenCheckFilter='territoryIsFastEnough|settlementsHoldTheirOwnGround'` and `./gradlew runGameTest -PgameTestFilter=*claim*`. All pass.
- [ ] **Step 7:** Commit: `feat(land): territory reads the land map, first owners by chance are gone`

---

### Task 4: World checks for real terrain

**Files:**
- Modify: `G/worldgen/TerritoryChecks.java`

- [ ] **Step 1:** Add two checks with the same registration as the present ones. They use the 5 × 5 cells of `OWN_GROUND_CELLS`.

```java
WorldgenCheck.register("kingdomsAreInOnePiece", TerritoryChecks::inOnePiece);
WorldgenCheck.register("noForeignForestInAKingdom", TerritoryChecks::noForeignForest);
```

`inOnePiece` fails if a group of chunks of a realm has no town and no claim, and it writes the number of chunks for each realm. `noForeignForest` fails if a resource land, whose sides all touch one realm, has a different holder.

- [ ] **Step 2:** Run both checks on three seeds: `-Pseed=1`, `-Pseed=2` and `-Pseed=3`. They pass. If one fails, the error is in Task 2: write a unit test that shows it, and repair it there.
- [ ] **Step 3:** Write the share of free, own and filled chunks in the note of the check. The user sees these numbers in the report.
- [ ] **Step 4:** Commit: `test(land): kingdoms are in one piece on real terrain`

---

### Task 5: Land that changes in the game

**Files:**
- Modify: `J/world/TerritoryService.java`, `J/world/TerritoryRegion.java`, `J/realm/TerritoryMap.java`, `J/world/TickSlot.java`, `G/worldgen/TerritoryChecks.java`
- Test: `T/world/TerritoryRefreshTest.java`, `G/realm/BorderChangeGameTest.java` (register it in `src/gametest/resources/fabric.mod.json`)

**Interfaces:**
- Consumes: `Seats.of`, `Territory.tile`, `Territory.isReady`.
- Produces:
  - `static Set<TileKey> LandMap.changed(Seats before, Seats after, WorldPlanView plan)`: all tiles whose result can be different. A seat changes the tiles in its greatest reach plus `GAP` plus `MARGIN`. A claim changes the tiles of its land plus `MARGIN`.
  - `TerritoryService.refresh(CivServer civ, ServerLevel level)`: called each 20 ticks from its own `TickSlot`.
  - `TerritoryService.onChange(Consumer<LandChange> listener)` with `record LandChange(Seats before, Seats after, Map<TileKey, LandTile> old, Map<TileKey, LandTile> now)`. The listener runs on the server thread.

- [ ] **Step 1: Write the failing tests.** `TerritoryRefreshTest` uses a worker that the test runs by hand:

```java
@Test
void theOldLandStaysUntilTheNewLandIsReady() {
	refreshAfter(() -> plantTown(400, 0));
	assertEquals(before, holderAt(25, 0));
	worker.runAll();
	assertEquals(planter.id, holderAt(25, 0).orElseThrow().kingdomId());
}

@Test
void onlyNearTilesAreCalculatedAgain()     // a town 3,000 blocks away keeps the same LandTile object
@Test
void noChangeGivesNoWork()                 // a second refresh with equal seats puts nothing on the worker
@Test
void aSecondChangeDuringTheWorkIsNotLost() // two towns, one refresh for each, then runAll: both hold land
@Test
void aStoppedWorkerGivesNoAnswer()         // the executor refuses: no exception, the old land stays
```

`BorderChangeGameTest.capturedTownChangesTheMap`: plan of `ClaimSite`, move the village with `Kingdoms.addVillage`, wait until `holderAt` gives the new kingdom, at most 100 ticks.

- [ ] **Step 2:** Run them. They fail.
- [ ] **Step 3:** Implement `refresh`:
  1. Make `Seats.of(state)` on the server thread. Stop if it is equal to the seats of the last request.
  2. On the worker, calculate again the tiles in `changed(...)` that are in the cache. Use `Background.compute`.
  3. On the server thread, replace the `Territory` by one with the new seats and all tiles: new ones and unchanged ones. Clear `readyHolders`, `neighbourCache` and the regions that touch a changed tile. Call the listeners.
  4. If the seats changed during the work, start again with the newest seats. Only one calculation runs at a time.
- [ ] **Step 4:** The tiles replace `chunkCache`. `isCached` asks `Territory.isReady`. Delete `chunkCache` and `compute`.
- [ ] **Step 5:** `TerritoryMap.update`: if the service has a different region for the same area, show the old one until the new one is complete. Do not call `fillFrom` with the old region of the same area. Add `aNewRegionReplacesTheOldOneWhenItIsComplete` to `TerritoryRegionTest`, or to a test of `TerritoryMap` if one exists.
- [ ] **Step 6:** Add the world check `aNewSeatIsFastEnough`: it plants a town in a loaded area and fails if the new land needs 2,000 ms or more. Run `./gradlew check` and `./gradlew runGameTest -PgameTestFilter=*border_change*`. Run the world checks `royalScreenNeverWaitsForTerritory` and `bordersNeverWaitForTerritory`. All pass.
- [ ] **Step 7:** Commit: `feat(land): borders change when a town is planted, captured or claimed`

---

### Task 6: A flag takes land from other kingdoms

**Files:**
- Create: `J/sim/kingdom/LandTaken.java`
- Modify: `J/sim/kingdom/Flags.java`, `J/sim/kingdom/FlagResult.java`, `J/sim/FlagSite.java`, `J/persist/StateCodecs.java`, `J/village/FlagPlanting.java`, `src/main/resources/assets/civilizations/lang/en_us.json`
- Delete: `J/sim/kingdom/FlagPreview.java`
- Test: `T/sim/kingdom/LandTakenTest.java`, `T/sim/kingdom/FlagsTest.java`

**Interfaces:**
- Consumes: `LandChange` (Task 5), `LandMap`, `Relations.event`, `Reputation.apply`.
- Produces:
  - `record LandTaken(String seatKey, int chunks, Map<Integer, Integer> lostByKingdom)`.
  - `static LandTaken LandTaken.of(String seatKey, Collection<LandTile> before, Collection<LandTile> after, Seats seatsBefore)`: counts only the chunks whose seat after the change is `seatKey`. `lostByKingdom` has active kingdoms other than the owner of the seat.
  - `static void LandTaken.punish(CivWorldState state, Kingdom taker, Optional<PlayerRef> player, LandTaken taken, long day)`.
  - `Relations.LAND_TAKEN = "land_taken"`, `Relations.LAND_TAKEN_POINTS = -40`, `Reputation.LAND_TAKEN_POINTS = -30`.
  - `FlagSite` gets `Optional<PlayerRef> planter` and `boolean settled`. `settled` becomes true after the points are given.
  - `FlagResult.Planted(int villageId)`.

- [ ] **Step 1: Write the failing tests**

```java
@Test
void aFlagNearAnotherKingdomTakesItsChunks()     // lostByKingdom has the kingdom, with more than 0 chunks
@Test
void ownLandIsNotTaken()                         // a flag beside an own town: lostByKingdom is empty
@Test
void theLoserIsAngryOnce()                       // relation event -40 and reputation -30; a second call for the same flag gives 0
@Test
void twoFlagsInOneChangeAreCountedApart()        // no chunk is in both results
@Test
void aKingWithAFlagLosesOnlyRelation()           // no player: no reputation change
```

Remove `previewMatchesTheResult` from `FlagsTest`, because the preview is not made at that time now.

- [ ] **Step 2:** Run them. They fail.
- [ ] **Step 3:** Implement. The listener of Task 5 looks at each `FlagSite` that is not settled and whose seat is in `after`. It calculates `LandTaken`, calls `punish`, sets `settled`, and tells the planter with `civilizations.flag.land` = `"%s: %s chunks of land"` and, for each loser, `civilizations.flag.land_taken` = `"%s loses %s chunks and is angry with you"`.
- [ ] **Step 4: Preview.** When a player holds the flag, `TerritoryService` calculates the land with one more seat at the chunk of the player, on the worker. The overlay shows `civilizations.flag.preview` = `"This flag takes %s chunks"` and, if another kingdom loses land, `civilizations.flag.preview_taken` = `"This flag takes %s chunks. %s of them belong to %s."` It is calculated again only if the player goes to a different chunk, and at most each 20 ticks. A flag that cannot be planted shows the present reason. Test: `BorderChangeGameTest.previewIsEqualToTheResult`.
- [ ] **Step 5:** Run `./gradlew check` and `./gradlew runGameTest -PgameTestFilter=*flag*`. All pass.
- [ ] **Step 6:** Commit: `feat(flags): a flag takes land and the loser is angry`

---

### Task 7: Relations know the borders, and kings look for a good place

**Files:**
- Create: `J/sim/kingdom/FlagSpots.java`
- Modify: `J/sim/Simulation.java`, `J/sim/kingdom/KingOrders.java`, `J/world/TerritoryService.java`, `J/world/CivServer.java`
- Test: `T/sim/kingdom/FlagSpotsTest.java`, `T/sim/kingdom/RelationsTest.java`, `T/sim/kingdom/KingAiTest.java`

**Interfaces:**
- Consumes: `LandTile.commonChunks`, `LandTile.contestedLands`, `LandTaken`, `KingAi.canPlantFlag`.
- Produces:
  - `interface LandNews { Relations.Borders borders(); Optional<Pos> flagSpot(int kingdomId); LandNews NONE = ...; }` in `J/sim/kingdom/`. `NONE` gives `Borders.none()` and no spot.
  - `Simulation.setLandNews(LandNews news)`, in the same way as `setRoutePlanner`.
  - `static Optional<Pos> FlagSpots.best(LandMap map, WorldSampler sampler, Village capital, List<Pos> places)`.

**Rules for a flag of a king.** Candidates are on circles of 401, 500, 600, 700 and 800 blocks around the capital, with 16 directions each. A candidate must:
- be 400 blocks or more from each village and flag (`Flags.MIN_DISTANCE`; make the present private test available there and use it);
- be on `FARMLAND`, `FOREST` or `OTHER`, with `naturalY` above the sea, and the 8 points at a distance of 16 blocks differ by at most 4 blocks in `naturalY`;
- take no chunk of another kingdom.

The candidate with the most new chunks wins; then the nearest one; then the first direction from east. The height is `naturalY + 1`. No candidate: no flag that day.

- [ ] **Step 1: Write the failing tests**

```java
@Test
void aKingDoesNotPlantInTheSea()              // ocean in the east: the spot is not there
@Test
void aKingDoesNotTakeLandOfOthers()
@Test
void aKingSelectsThePlaceWithTheMostNewLand()
@Test
void noGoodPlaceGivesNoFlag()                 // an island: Optional.empty()
@Test
void neighboursLikeEachOtherLess()            // 80 common chunks: base is 10 lower than with none
@Test
void aForestBetweenTwoKingdomsCostsTenPoints()
```

- [ ] **Step 2:** Run them. They fail.
- [ ] **Step 3:** Implement. `TerritoryService` implements `LandNews`. It adds the borders of all tiles in reach of the active kingdoms, and it calculates the spots of the kings that can plant a flag, one time each day, on the worker. Until the first result is ready, it gives `NONE` values, and after that the result of the day before.
- [ ] **Step 4:** `Simulation` uses `landNews.borders()` in the place of `Relations.Borders.none()`. `KingOrders.daily` gets the spot from `landNews.flagSpot(k.id)`. Delete `KingOrders.flagSpot`.
- [ ] **Step 5:** Run `./gradlew check` and the world check `kingdomSurvivesAYear`. Both pass. If kingdoms go to war much more than before, write the numbers before and after in the report. Do not change the values of `Relations`.
- [ ] **Step 6:** Commit: `feat(kings): borders change relations, and a king looks for land for his flag`

---

### Task 8: Records and the test list

**Files:**
- Create: `docs/adr/0124-land-comes-from-seats-that-can-change.md`
- Modify: `docs/adr/0041-districts-are-calculated-not-stored.md`, `docs/owners.md`, `docs/to-be-done.md`, `docs/to-be-tested.md`, `docs/superpowers/specs/2026-12-19-factions-territory-design.md`

- [ ] **Step 1:** ADR 0124: context (flags without land, land by chance), decision (seats, five steps, tiles, replacement on the worker), consequences (borders of the same seed are different from before; the save has no more data than before, except the two fields of a flag). It replaces points 3 and 4 of ADR 0041. Write this in ADR 0041.
- [ ] **Step 2:** Add `LandMap`, `LandTaken`, `FlagSpots` and `LandNews` to `docs/owners.md`.
- [ ] **Step 3:** In `docs/to-be-done.md`, Plan 7, close: `Territory` reads the flag sites; `Flags.preview`; `Relations.Borders`; NPC kings plant without a terrain check; the reputation loss. The walk of the settlers to the flag stays open.
- [ ] **Step 4:** In the factions specification, replace the rule of `npcOwnsResourceLand` with the new rule.
- [ ] **Step 5:** Add to `docs/to-be-tested.md`, for a new world:
  - Open the realm map near the start. Expected: each kingdom is one piece, or each piece has a town. No patch of a far kingdom is in it.
  - Look at a forest inside a kingdom. Expected: it has the colour of this kingdom. Wood still needs an outpost.
  - Hold a flag and walk toward another kingdom. Expected: the text shows how many chunks the flag takes, and from whom.
  - Plant the flag there. Expected: the border moves in some seconds, and the map does not become empty. A message tells who is angry.
  - Capture a town. Expected: its land and its forests change colour.
  - Wait until a computer king plants a flag. Expected: it is on good ground and not in the sea.
- [ ] **Step 6:** Run `./gradlew check runGameTest` and all world checks. Compare the failures with the two known tests.
- [ ] **Step 7:** Commit: `docs(land): decision record, owners and the test list`

After Task 8, launch an instance and give the user the test list. Do not play it.
