# Factions 7: Flags and Politics Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Players and NPC kings can plant flags to start settlements, NPC kings make decisions, kingdoms have relations, a kingdom can be annexed, and a bad ruler can lose the crown.

**Architecture:** A planted flag is one more site in `Territory`, with the same cost rule as a generated settlement. Politics is a daily step in the simulation core with pure rules. Minecraft code only supplies the crafting, the block, the settlers and the screens.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, Mixin, Mojang codecs, owo-ui, JUnit 6, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-19-factions-territory-design.md`, sections 6.5 to 6.7 and 7.2. Related: `2026-12-19-war-engine-decisions.md`.

## Global Constraints

- All shared rules in `2026-12-19-factions-00-progress.md` apply. Plans 5 and 6 are merged.
- A flag is 400 blocks or more from each settlement centre and each other flag.
- Each slot of the flag recipe: 16 for a king, 64 for a player with no kingdom. Layout: iron, bread, iron / bread, gold, bread / log, log, log.
- Annexation needs reputation 300 or more, no war, a payment, and an offer at the town hall of the capital. A kingdom that a player rules cannot be annexed.
- Revolt: mean approval below 15 for 5 days, with a warning on each day.
- There is no war and no capture in this plan. Part 2 adds them.

## Review Focus

1. **The player takes the flag with shift-click, with more than one set of items in the grid.** Expected: each flag costs its full amount. Nothing is free and nothing extra is lost. Test: `shiftClickPaysForEachFlag` (Task 1).
2. **A king makes a cheap flag, then loses the crown or gives it away.** Expected: nobody else can plant it. Test: `boundFlagNeedsItsRuler` (Task 2).
3. **The player plants a flag on a cliff, in water or in the Nether.** Expected: a refusal with the reason, and the flag stays in the hand. Test: `badPlaceKeepsTheFlag` (Task 2).
4. **The flag block is broken before the town hall exists.** Expected: the settlement stays, and the flag returns at its position when the chunk is loaded. Test: `brokenFlagReturns` (Task 2).
5. **The ruler is offline while approval is low.** Expected: the days count only when the simulation runs, and the player gets the warnings at the next login. Test: `offlineRulerGetsTheWarnings` (Task 6).

---

### Task 1: Make the flag

**Files:**
- Create: `block/SettlementFlagBlock.java`, `block/FlagItem.java`, `economy/FlagCrafting.java`, `sim/kingdom/FlagRecipe.java`, `mixin/CraftingMenuMixin.java`, `mixin/ResultSlotMixin.java`, block and item assets, `lang` entries
- Modify: `civilizations.mixins.json`, `KingdomSettings.java`, `CivConfigModel.java`, `Hints.java`
- Test: `FlagRecipeTest`, `src/gametest/java/.../economy/FlagCraftingGameTest.java`

**Interfaces:**
- Produces:
  - `static boolean FlagRecipe.matches(List<FlagRecipe.Slot> grid, int perSlot)` with `record Slot(Kind kind, int count)` and `enum Kind { IRON, GOLD, BREAD, LOG, OTHER, EMPTY }`. The grid has 9 slots, from left to right and from top to bottom.
  - Item component `civilizations:flag_kingdom` (`Integer`): the kingdom id, or absent for a player with no kingdom.
  - `KingdomSettings.flagPerSlotKing = 16`, `flagPerSlotKingless = 64`.

The game finds recipes without a player. Thus, the flag is not a recipe file. `CraftingMenuMixin` runs at the end of `slotChangedCraftingGrid`, which has the player. If the grid matches, it puts the flag in the result slot and sends it to the client. `ResultSlotMixin` runs at the start of `onTake`: for a flag, it removes `perSlot - 1` from each slot, and the vanilla code removes the last one. A crafter block has no player and does not use this menu, so it cannot make a flag. This meets the rule of the spec with less code than a new recipe type.

The vanilla code removes the items one slot at a time, and each removal starts a new examination of the grid. The mixin must keep the amount for the full `onTake` call.

Because there is no recipe file, the recipe book does not show the flag. The Realm section and the screen before the crowning show the layout and the amount for this player.

- [ ] **Step 1: Write the failing unit tests:** `sixteenOfEachMatches`, `fifteenInOneSlotDoesNot`, `wrongLayoutDoesNot`, `mixedLogsMatch`, `moreThanNeededMatches`.
- [ ] **Step 2: Write the failing game tests:** `kingPaysSixteen`, `kinglessPaysSixtyFour`, `kingFlagIsBound`, `shiftClickPaysForEachFlag`, `crafterMakesNothing`.
- [ ] **Step 3: Run them.** Expected: FAIL.
- [ ] **Step 4: Implement, and run the build and** `civilizations-gametest:flag_crafting*`. Expected: PASS.
- [ ] **Step 5: Write `docs/adr/0043-the-flag-is-crafted-by-a-menu-hook.md` and commit** `feat(economy): craft a settlement flag`.

### Task 2: Plant the flag

**Files:**
- Create: `sim/kingdom/Flags.java`, `sim/kingdom/FlagPreview.java`, `village/FlagPlanting.java`, `village/Settlers.java`
- Modify: `Territory.java`, `Reach.java`, `CivWorldState.java`, `Village.java`, `SeatLocator.java`, `GrowthService.java`, `StateCodecs.java`
- Test: `FlagsTest`, `TerritoryTest`, `src/gametest/java/.../village/FlagGameTest.java`

**Interfaces:**
- Consumes: `Reach`, `Territory`, `Kingdoms`, `KingdomNames`, `Goods`, `StationTowns` (town settlement change).
- Produces:
  - `FlagResult Flags.plant(CivWorldState state, Territory territory, PlantOrder order, KingdomSettings settings)`, sealed as `Planted(int villageId, FlagPreview preview)` or `Refused(String reason)`. `record PlantOrder(PlayerRef player, Integer npcKingdomId, Integer flagKingdomId, Pos pos, Integer sourceVillageId, int perSlot, long day, long seed)`.
  - `static FlagPreview Flags.preview(CivWorldState, Territory, Pos)`: `record FlagPreview(Set<Long> chunks, Map<Integer, Integer> lostByKingdom)`.
  - `CivWorldState.flags` (`List<FlagSite>`), `record FlagSite(int id, int x, int z, int villageId)`. Its district key is `"f:<id>"`. A settlement key is lower than a flag key on equal cost.

Rules:

- `Reach.owner` now also reads flag sites. A flag does not take a chunk that has a building of another settlement, or a resource land.
- A change of `flags` clears the cached owner values, but not the cached reach values.
- A flag needs the overworld, solid dry ground and a height difference of 8 or less in 24 blocks around it.
- First supplies, from the amount for each slot: gold × 1 gives coins (one ingot is 10 coins), bread × 3 gives food (one bread is 5 food), iron × 2 gives metal, logs × 3 gives wood. Put them in the treasury, the food store and the stockpile. Thus, a king's flag gives 160 coins, 240 food, 32 metal and 48 wood. A kingless flag gives 640, 960, 128 and 192. The first stockpile capacity of a flag settlement is 512, so that all goods fit.
- King: 5 adults leave the selected settlement. The default is the nearest own settlement with 10 or more adults. If there is none, refuse. No kingdom: 5 wandering settlers, and `Kingdoms.create` makes a kingdom with the player as ruler.
- Settlers: bodies appear at the edge of the loaded area, 48 blocks away, and walk to the flag. If the player goes away, they are at the flag as numbers.
- The new village orders a town hall at the flag, then grows as usual. It starts with one builder target for each 2 adults. The flag block is the seat until the town hall exists.
- The three gear professions come when the village has 30 citizens (`guaranteedProfessions` of plan 4).
- The player loses 30 reputation in each kingdom that loses land. Task 3 adds the relation event `land_taken` (-40). Store `Kingdom.landTakenBy` (`Map<Integer, Long>`, kingdom to day). Part 2 uses it to find the aggressor.

- [ ] **Step 1: Write the failing tests:** `distanceIsExact` (399 refused, 400 accepted, for centres and flags), `flagTakesLandAtTheLowestCost`, `builtChunksStay`, `resourceLandStays`, `enclaveIsAllowed`, `boundFlagNeedsItsRuler`, `kingLosesFiveCitizens`, `kinglessPlayerGetsAKingdom`, `goodsBecomeSupplies` (the exact numbers above), `losingKingdomIsAngry`, `previewMatchesTheResult`, `flagRoundTrips`.
- [ ] **Step 2: Write the failing game tests:** `badPlaceKeepsTheFlag`, `settlersBuildATownHall`, `brokenFlagReturns`.
- [ ] **Step 3: Run them.** Expected: FAIL.
- [ ] **Step 4: Implement.** Using the flag item opens the preview screen first. Only the confirm button plants it. The server calculates the preview and examines the order again.
- [ ] **Step 5: Run** the build and the filter `civilizations-gametest:flag*`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(kingdom): plant a flag to start a settlement`.

### Task 3: Relations and personality

**Files:**
- Create: `sim/kingdom/Relations.java`, `sim/kingdom/Personality.java`, `sim/kingdom/RelationState.java`
- Modify: `Kingdom.java`, `Founding.java`, `Simulation.java`, `Flags.java`, `StateCodecs.java`
- Test: `RelationsTest`

**Interfaces:**
- Produces:
  - `enum Personality { AGGRESSIVE, TRADER, DEFENSIVE }`, `enum RelationState { WAR, NEUTRAL, TRADE, ALLIANCE }`.
  - `Kingdom.personality`, `Kingdom.relations` (`Map<Integer, Integer>`, -100 to 100), `Kingdom.relationEvents` (`Map<Integer, Map<String, Integer>>`).
  - `Relations`: `int base(Kingdom a, Kingdom b, Borders borders)`, `void daily(CivWorldState, Borders)`, `void event(Kingdom a, int otherId, String cause, int amount)`, `RelationState state(Kingdom a, Kingdom b)`.
  - `record Borders(Map<Long, Integer> commonChunks, Map<Long, Integer> contestedLands)`, calculated on the pool one time each day. The key contains the two kingdom ids.

Rules: the base is 10. Aggressive gives -20, trader +20, defensive 0. Common borders give -1 for each 8 chunks, at most -20. Each resource land that touches both gives -10, at most -30. Events fall by 1 each day to 0. The relation moves 2 points each day to the base plus events. `TRADE` is at 30 or more for both. `ALLIANCE` is at 60 or more for both, and not for two aggressive kingdoms. `WAR` does not occur in this plan. Two kingdoms in `TRADE` or `ALLIANCE` each get 2 coins for each 10 citizens of the smaller one, each day.

- [ ] **Step 1: Write the failing tests:** one for each rule above, `takenLandLowersTheRelation` (a flag from Task 2 gives -40), `relationsAreLimited`, `relationsRoundTrip`, `twoKingdomsOnly` (a kingdom has no relation with itself or a removed kingdom).
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement and run the build.** Expected: PASS.
- [ ] **Step 4: Commit** `feat(kingdom): relations and personality`.

### Task 4: NPC kings

**Files:**
- Create: `sim/kingdom/KingAi.java`, `sim/kingdom/KingOrder.java`, `world/KingOrders.java`
- Modify: `Simulation.java`, `GrowthService.java`, `Founding.java`
- Test: `KingAiTest`, check `kingdomSurvivesAYear` in `WorldgenCheck`

**Interfaces:**
- Produces: `static List<KingOrder> KingAi.decide(CivWorldState state, Kingdom kingdom, KingView view, long day)`. `sealed interface KingOrder` with `SetTargets(int villageId, Map<Job, Integer> targets)`, `SetTax(int villageId, double rate)`, `Build(int villageId, String definitionId)`, `Upgrade(int villageId, int buildingId)`, `Claim(int parentId, String districtKey)`, `PlantFlag(int sourceVillageId, Pos pos)`. `KingView` supplies the free resource lands near the kingdom and possible flag positions.

Rules, one decision for each kingdom on each day, at different ticks:

1. Tax: 0.75 if approval is below 45, 1.25 if it is above 70 and the treasury is below 100, otherwise 1.0.
2. Targets: enough farmers for the food, guards at 1 for each 10 citizens (1 for each 7 for aggressive), full staff, 2 to 6 builders, then camp workers.
3. The first missing public service, if the kingdom can pay it and keep the reserve.
4. One free resource land, if the treasury is above 300 and no outpost is under construction. A trader does this at 200. NPC outposts use road links.
5. A flag, only if the kingdom has fewer than 8 settlements, the treasury is above 800, and the last flag is 40 days ago or more. An aggressive king can use foreign land. The others use only wilderness and own land. The king pays the goods at the king amount: 160 coins for the gold, 240 food, 32 metal and 48 wood. Missing metal costs 10 coins for each unit.

Orders that need loaded chunks wait, as `GrowthService` does now. Far kingdoms continue with numbers only. An NPC king uses the same order functions as the player, so the same costs and refusals apply.

- [ ] **Step 1: Write the failing tests:** one for each rule, `kingNeverSpendsTheReserve`, `kingUsesTheSameOrderRules` (an order that a player cannot pay is refused for the king), `twentyKingdomsDecideOnDifferentTicks`, `decisionIsDeterministic`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run the check** `kingdomSurvivesAYear`: simulate 5 kingdoms for 365 days. No settlement is empty, no treasury is negative, the mean approval is above 35, and no kingdom has more than 8 settlements. Correct the first values if a check fails.
- [ ] **Step 5: Commit** `feat(kingdom): NPC kings make decisions`.

### Task 5: Annexation

**Files:**
- Create: `sim/kingdom/Annexation.java`
- Modify: `economy/SeatInteraction.java`, `RealmRequests.java`, `DiplomacySection.java`, `ViewPart.java`, `Territory.java`
- Test: `AnnexationTest`, `src/gametest/java/.../village/AnnexationGameTest.java`

**Interfaces:**
- Produces: `static long Annexation.price(CivWorldState, Kingdom target)`: 200 coins for each settlement plus 5 for each citizen. `sealed AnnexResult Annexation.annex(CivWorldState, PlayerRef ruler, Kingdom target, KingdomSettings)`: `Annexed(Kingdom kingdom)` or `Refused(AnnexRefusal reason)` with `enum AnnexRefusal { NO_KINGDOM, PLAYER_RULED, WAR, LOW_REPUTATION, TOO_POOR, WRONG_PLACE }`.

Rules: the payment comes from the capital treasury of the player. It goes to the treasuries of the joined settlements in equal parts. All villages, outposts, claimed lands, flags and links join. Then the old kingdom is removed. `siteCell` of the old kingdom goes into `Kingdom.heldCells` (`Set<String>`), so that `Territory` still finds the holder and `KingdomActivation` does not found it again. Each other NPC kingdom that knows the player gets the event `annexation`: -15, then -30, then -45 for each later annexation.

The offer is a button that appears when the player uses the lectern or the bell of the capital of a kingdom that they do not rule.

- [ ] **Step 1: Write the failing tests:** one for each refusal, `allSettlementsJoin`, `landAndLinksJoin`, `annexedCellIsNotFoundedAgain`, `eachAnnexationCostsMoreRelation`, `paymentGoesToTheNewSettlements`, and the game test `offerAtTheCapitalWorks`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement and run the build and** `civilizations-gametest:annexation*`. Expected: PASS.
- [ ] **Step 4: Commit** `feat(kingdom): annex a kingdom by reputation`.

### Task 6: Revolt and exile

**Files:**
- Create: `sim/kingdom/Revolt.java`
- Modify: `Kingdom.java` (`int unrestDays`, `List<String> pendingNotices`), `Simulation.java`, `Notifications.java`, `Hostility` users, `ViewSync.java`, `ApprovalSection.java`
- Test: `RevoltTest`, `src/gametest/java/.../village/ExileGameTest.java`

**Interfaces:**
- Produces: `static Optional<PlayerRef> Revolt.daily(CivWorldState state, Kingdom kingdom, KingdomSettings settings, long day)`: the ruler who lost the crown.

Rules: the mean approval is weighted by citizens. Outposts do not count. A day at 15 or more sets `unrestDays` to 0. On day 5 the oldest adult of the capital becomes the NPC king, the ruler goes into `exiles`, and their reputation becomes -100. The kingdom keeps all settlements and goods. The royal screen closes. An exile keeps the inventory and can earn the crown of a different kingdom. An exile can pay the fine (plan 5) at 4 times the price to leave the list. Bound flags of the old kingdom cannot be planted.

The exile state has priority over the hostile state: guards attack, civilians ignore the player. If an exile hurts a citizen, the normal hostile rule applies to them for 1 day.

- [ ] **Step 1: Write the failing tests:** `fifthDayRemovesTheCrown`, `oneGoodDayStartsAgain`, `exactlyFifteenIsSafe`, `largeSettlementCountsMore`, `exileCanRuleAnotherKingdom`, `npcKingdomDoesNotRevolt`, `offlineRulerGetsTheWarnings`.
- [ ] **Step 2: Write the failing game tests:** `guardsAttackAnExile`, `civiliansIgnoreAnExile`, `inventoryStays`.
- [ ] **Step 3: Run them.** Expected: FAIL.
- [ ] **Step 4: Implement and run the build and** `civilizations-gametest:exile*`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(kingdom): revolt and exile`.

### Task 7: Diplomacy screen and final check

**Files:**
- Modify: `DiplomacySection.java`, `ViewPart.java` (`KingdomRow` gets `Personality personality`, `RelationState relation`, `int relationValue`, `long annexPrice`, `Optional<AnnexRefusal> annexRefusal`), `RealmPartCodec.java`, `RealmViews.java`, `MapComponent.java` (flag preview), `KingdomCommands.java`, `en_us.json`
- Modify: `docs/state-of-the-mod.md`, `docs/to-be-tested.md`, `docs/testing.md`
- Test: `RealmPayloadsTest`, `RealmViewsTest`

- [ ] **Step 1: Write the failing round-trip and view tests** for the new fields, and `refusalIsShownInWords` for each `AnnexRefusal`.
- [ ] **Step 2: Implement.** Add `/civ relation get|set`, `/civ flag give` and `/civ kingdom revolt`.
- [ ] **Step 3: Run** `./gradlew.bat build`, the full `runGameTest`, and `runWorldgenCheck` for seeds 1 to 10. Expected: PASS.
- [ ] **Step 4: Measure the server tick again** (plan 5, Task 6). Expected: less than 10 ms in the 95th percentile.
- [ ] **Step 5: Play the eight success criteria of the spec** in one new world. Write each result in `docs/to-be-tested.md`.
- [ ] **Step 6: Update the progress file and commit** `feat(ui): diplomacy`.
