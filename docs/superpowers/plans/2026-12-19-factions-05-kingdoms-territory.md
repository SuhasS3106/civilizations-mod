# Factions 5: Kingdoms and Territory Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Each kingdom has borders, a name, a colour and an opinion of each player. A player can become hostile, pay a fine, win a raid, take the crown and see all of it on the map.

**Architecture:** `Territory` is a pure function from a chunk to a district. The state stores only the differences from the plan: which kingdom holds which district now. Reputation moves from `Village` to `Kingdom`. Guards and hostile citizens use normal Minecraft goals, and their decisions come from one pure function.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, Mojang codecs, owo-ui, JUnit 6, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-19-factions-territory-design.md`, sections 4.2 to 4.4, 5.6, 6.1 to 6.4 and 6.8.

## Global Constraints

- All shared rules in `2026-12-19-factions-00-progress.md` apply. Plan 4 is merged.
- Friendly: 100 or more. Neutral: above -30. Warned: -30 or less. Hostile: -60 or less. Hurt: -10. Kill: -50.
- Guards: one for each 10 citizens, rounded up.
- A raid defence makes a player with no kingdom eligible immediately. A player who rules a kingdom gets +100 reputation, and no crown.
- A resource land has 64 chunks or more. A very large area is divided.
- Territory search runs on the planner pool. The server thread reads only finished results.

## Review Focus

1. **The player goes through a border on an elytra.** Expected: one title for each new kingdom, with no delay on the server thread and no repeated titles on a border line. Test: `borderTitleDoesNotRepeat` (Task 5).
2. **A hostile player pays the fine while guards attack.** Expected: the guards stop immediately. Test: `fineStopsTheAttack` (Task 3).
3. **A wolf, an arrow or TNT of the player hurts a citizen.** Expected: the player gets the blame, because the damage source names them. Test: `arrowCounts` (Task 2).
4. **Two players defend one raid, and the first takes the crown.** Expected: the second player gets a clear refusal, not a crash. Test: `secondHeroIsRefused` (Task 4).
5. **The bell is broken and placed again.** Expected: raids can still start. Test: `replacedBellIsOccupied` (Task 4).

---

### Task 1: Districts

**Files:**
- Create in `src/main/java/io/github/suhass3106/civilizations/sim/world/`: `Reach.java`, `ResourceLands.java`, `DistrictKey.java`, `FirstOwners.java`
- Create: `sim/world/WorldPlanView.java`, `sim/kingdom/Territory.java`, `world/TerritoryService.java`
- Modify: `worldgen/WorldPlan.java`, `sim/CivWorldState.java`, `sim/kingdom/KingdomSettings.java`, `persist/StateCodecs.java`, `config/CivConfigModel.java`, `config/ConfigMapping.java`
- Test: `ReachTest`, `ResourceLandsTest`, `FirstOwnersTest`, `TerritoryTest`, `StateCodecsTest`

**Interfaces:**
- Consumes: `SettlementSites`, `SiteKey`, `WorldSampler`, `Land` (plan 2), `Kingdoms` (plan 4), `ChunkKey` (`sim.rail`).
- Produces:
  - `record ReachSite(String key, int x, int z)`.
  - `static Map<Long, Integer> Reach.from(ReachSite site, WorldSampler sampler, int maxCost)`: chunk key to cost.
  - `static Optional<String> Reach.owner(long chunk, Map<String, Map<Long, Integer>> reaches)`.
  - `enum Resource { WOOD, RICH_WOOD, ORE }`, `static Optional<Resource> Resource.of(Land land)`.
  - `record ResourceLand(String key, Resource resource, Set<Long> chunks)` and `Optional<ResourceLand> ResourceLands.at(int chunkX, int chunkZ)`.
  - `DistrictKey`: `static String settlement(SiteKey)` (the text of the site key), `static String resource(int tileX, int tileZ, int index)` gives `"r:<tileX>:<tileZ>:<index>"`, `static boolean isResource(String)`.
  - `record District(String key, Resource resource)`, with `resource` `null` for a settlement.
  - `final class FirstOwners(long worldSeed, SettlementSites sites, ResourceLands lands, boolean npcOwnsResourceLand, KingdomSettings settings)` with `Optional<String> siteCell(String resourceKey)`.
  - `interface WorldPlanView { SettlementSites sites(); ResourceLands lands(); FirstOwners firstOwners(); WorldSampler sampler(); }` in `sim/world`. `WorldPlan` (plan 3) implements it.
  - `final class Territory(WorldPlanView plan, CivWorldState state)`: `Optional<District> at(int chunkX, int chunkZ)`, `Optional<Holder> holder(String districtKey)`, `Optional<Holder> holderAt(int chunkX, int chunkZ)`.
  - `record Holder(String siteCell, Integer kingdomId, String name, int colour)`. `kingdomId` is `null` for a kingdom that is not active.
  - `CivWorldState.claimedLands` (`Map<String, Integer>`: resource district key to kingdom id) and `CivWorldState.npcOwnsResourceLand` (`boolean`, written once at world creation).
  - `TerritoryService.at(ServerLevel, BlockPos)` returns `Optional<District>` from the cache. If the value is absent, it starts the calculation and returns empty.

Rules for `Reach`:

- Search over chunks in 4 directions. A step costs 10. If the biome id changes, add 15. A step into a `RIVER` chunk adds 120. An `OCEAN` chunk is closed. Sample the centre of each chunk.
- `maxCost` is 260 (default). In one biome this is 26 chunks, so a kingdom is approximately 1,500 to 1,700 blocks across.
- The lowest cost wins. On equal cost, the lower key wins. Compare settlement keys as `SiteKey` (cell x, cell z, index), not as text.

Rules for `ResourceLands`:

- The world has tiles of 32 × 32 chunks. Each tile has one centre with a random offset. Each chunk belongs to the nearest centre. Thus, a large forest is divided along natural-looking lines.
- In one tile area, connected chunks with the same `Resource` make a land if they are 64 or more. The index is the order of the lowest chunk key.
- A chunk that a settlement pad touches is never resource land.
- A resource land has priority over the reach of a settlement.

Rules for `FirstOwners`:

- A resource land that touches settlement districts goes to the kingdom with the longest common border. On a tie, the lower cell wins. Each kingdom keeps at most its 2 longest (`startResourceLands = 2`).
- For the other lands, with `npcOwnsResourceLand` on: a land belongs to the nearest capital within 4,000 blocks if the hash of the seed and the key is even. Otherwise it is unclaimed.
- The setting is on for an integrated server, and off for a dedicated server. The config value `npcOwnsResourceLand` is `AUTO`, `ON` or `OFF`.

- [ ] **Step 1: Write the failing tests:**
  - `sameOwnerInAllQueryOrders`: 400 chunks asked in three orders give equal results
  - `bordersFollowARiver`: two sites 640 blocks apart, with a river 100 blocks from the second one. All chunks before the river belong to the first site.
  - `oceanStopsTheReach`, `equalCostGoesToTheLowerKey`, `biomeChangeMovesTheBorder`, `farLandIsWilderness`
  - `sixtyThreeChunksAreNotALand` and `sixtyFourAre`, `largeForestIsDivided`, `padIsNotResourceLand`
  - `neighbourLandStartsWithAKingdom`, `settingOffLeavesTheRestUnclaimed`, `settingOnGivesAboutHalf` (40 to 60 percent over 200 lands)
  - `claimReplacesTheFirstOwner`, `mergedKingdomHoldsTheDistrict` (a village moved by `Kingdoms.addVillage` changes the holder)
- [ ] **Step 2: Run** `./gradlew.bat test --tests '*ReachTest' --tests '*ResourceLandsTest' --tests '*FirstOwnersTest' --tests '*TerritoryTest'`. Expected: compile failure.
- [ ] **Step 3: Implement.** Keep the reach of at most 512 sites in the cache.
- [ ] **Step 4: Run again, then the full build.** Expected: PASS.
- [ ] **Step 5: Add the check** `territoryIsFastEnough` to `WorldgenCheck`: the first lookup in a new cell finishes in less than 500 ms on the pool, and a cached lookup in less than 0.1 ms. Write the territory width of 10 kingdoms as a note. Change `maxCost` if the mean is not between 1,200 and 1,800 blocks.
- [ ] **Step 6: Write `docs/adr/0041-districts-are-calculated-not-stored.md` and commit** `feat(kingdom): districts and resource lands`.

### Task 2: Reputation for each kingdom

**Files:**
- Modify: `sim/Kingdom.java`, `sim/Village.java`, `sim/reputation/Reputation.java`, `sim/Simulation.java`, `village/ReputationListeners.java`, `village/HeroWatcher.java`, `persist/StateCodecs.java`, `realm/Notifications.java`, `economy/SeatInteraction.java`
- Create: `sim/reputation/Standing.java`, `village/Fine.java`
- Test: `ReputationTest`, `StandingTest`, `ReputationGameTest`

**Interfaces:**
- Produces:
  - `Kingdom` gets `Map<PlayerRef, Integer> reputation`, `Map<PlayerRef, Long> lastContact`, `Set<PlayerRef> heroes` and `Set<PlayerRef> exiles`. The same fields of `Village` are deleted. `exiles` has no use until plan 7.
  - `Reputation.apply(Kingdom, PlayerRef, int, long day)`, `decay(Kingdom, long day, SimConfig)`, `eligible(Kingdom, PlayerRef, SimConfig)`.
  - `enum Standing { FRIENDLY, NEUTRAL, WARNED, HOSTILE }`, `static Standing Standing.of(int reputation, KingdomSettings settings)`.
  - `static long Fine.cost(int reputation, KingdomSettings settings)`: `-reputation * finePerPoint` (default 2 coins), and 0 for a reputation of 0 or more.
  - `static boolean Fine.pay(ServerPlayer player, Kingdom kingdom)`: takes crown items from the inventory and sets the reputation to 0. It changes nothing if the player has too few.

`ReputationListeners.record` finds the kingdom by the settlement, or by `TerritoryService` for an event outside a settlement. A ruler gets no reputation in their own kingdom. When a ruler hurts or kills their own citizen, the village gets the approval event `ruler_violence` (-15 or -40) instead.

- [ ] **Step 1: Write the failing tests:** `standingHasExactLimits` (100, 99, -29, -30, -59, -60), `oneKillWarnsAndTwoMakeHostile`, `reputationIsSharedByAllSettlements`, `reputationRecoversAfterTenDays`, `fineCostsTwoCoinsForEachPoint`, `fineWithTooFewCoinsChangesNothing`, `rulerHurtsOwnCitizenLosesApproval`, and the game test `arrowCounts`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.** Traders refuse a player who is `WARNED` or `HOSTILE`, with the head shake of a villager. A change of `Standing` sends one chat message: a warning, a hostile message or a peace message.
- [ ] **Step 4: Run** the build and the filter `civilizations-gametest:reputation*`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(kingdom): reputation belongs to the kingdom`.

### Task 3: Guards and hostile citizens

**Files:**
- Create: `sim/Hostility.java`, `citizen/goal/PatrolGoal.java`, `citizen/goal/AttackTargetGoal.java`, `citizen/CitizenTargets.java`, `world/GolemSpawns.java`
- Modify: `sim/Job.java` (`GUARD`), `JobAssigner.java`, `JobTargets.java`, `sim/kingdom/Founding.java`, `citizen/CitizenEntity.java`, `CitizenLooks.java`, `FleeHostilesGoal.java`, `CitizenSchedule.java`, `CitizensSection.java`
- Test: `HostilityTest`, `JobAssignerTest`, `src/gametest/java/.../citizen/GuardGameTest.java`

**Interfaces:**
- Produces: `static Reaction Hostility.reaction(Citizen citizen, boolean healthy, Standing standing, boolean exile)` with `enum Reaction { IGNORE, ATTACK, FLEE }`.

| Citizen | Hostile player | Exile |
|---|---|---|
| Guard | Attack | Attack |
| Other adult, health above half | Attack | Ignore |
| Other adult, health half or less | Flee | Ignore |
| Child or nitwit | Flee | Ignore |

Rules:

- `CitizenEntity` gets the attribute `ATTACK_DAMAGE`. The vanilla villager attributes do not have it, and an attack without it crashes.
- A guard holds an iron sword and attacks monsters in 16 blocks, also at night. Other adults hold a stone axe only during an attack. Creepers are attacked only by guards with a bow: each third guard has a bow.
- A guard sees a hostile player at 24 blocks, others at 12 blocks. The target is dropped when the standing changes, when the player leaves the territory by more than 32 blocks, or when the player dies.
- Patrol: day and night, between the gates, the square and the street ends. Half of the guards sleep in the day and half at night.
- `FILL_ORDER` is now builder, farmer, guard, staff, trader. A player can set the guard target.
- Vanilla golems need villager brains, so none would appear. `GolemSpawns` keeps one golem in a village and two in a capital while a player is near. A dead golem returns after 3 days. Store the day in `Village.golemDeathDays`.
- `IronGolem` also attacks a hostile player in the territory.

- [ ] **Step 1: Write the failing unit tests:** one test for each cell of the table, and `oneGuardForEachTenCitizens`.
- [ ] **Step 2: Write the failing game tests:** `hostilePlayerIsAttacked`, `neutralPlayerIsNot`, `childFlees`, `guardKillsAZombie`, `fineStopsTheAttack`, `deadGuardIsRemovedFromTheRecords`.
- [ ] **Step 3: Run them.** Expected: FAIL.
- [ ] **Step 4: Implement.**
- [ ] **Step 5: Run** the build and the filter `civilizations-gametest:guard*`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(citizen): guards and hostile citizens`.

### Task 4: Raids and the crown

**Files:**
- Create: `village/BellTickets.java`
- Modify: `village/HeroWatcher.java`, `RaidOutcomes.java`, `Coronation.java`, `CrowningFlow.java`, `sim/reputation/Crowning.java`
- Test: `CrowningTest`, `src/gametest/java/.../village/RaidGameTest.java`, `CoronationGameTest`

**Interfaces:**
- Consumes: `Crowning.crown(CivWorldState, Kingdom, PlayerRef, SimConfig)` (plan 4).
- Produces: `static boolean BellTickets.occupy(ServerLevel level, Village village)`. It takes one `MEETING` ticket with `PoiManager.take` at the bell position, if `getInRange` finds no occupied record there.

Rules:

- `BellTickets` runs each 100 ticks for settlements with a loaded bell chunk. If the bell is absent, it does nothing.
- `HeroWatcher` adds the player to the heroes of the kingdom. If the player already rules a kingdom, it adds 100 reputation (`raidReputation`) one time for each raid, and no hero mark.
- The offer at the bell shows the name of the kingdom and its number of settlements. The crown applies to the whole kingdom. Other heroes stay in the list, but a player cannot take a kingdom that a player rules.

- [ ] **Step 1: Write the failing tests:** `crownTakesAllSettlements`, `oldKingBecomesACitizen`, `rulerWithAKingdomGetsReputationOnly`, `secondHeroIsRefused`, `crownAtAnyBell`.
- [ ] **Step 2: Write the failing game tests:** `raidStartsInAGeneratedSettlement` (a player with Raid Omen in a citizen village; `level.getRaidAt` is not null in 200 ticks), `replacedBellIsOccupied`, `wonRaidGivesTheCrown`.
- [ ] **Step 3: Run them.** Expected: FAIL. `raidStartsInAGeneratedSettlement` must fail before `BellTickets` exists.
- [ ] **Step 4: Implement.**
- [ ] **Step 5: Run** the build and the filters `civilizations-gametest:raid*` and `civilizations-gametest:coronation*`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(village): raids start at citizen settlements and give the crown`.

### Task 5: Map, names and screens

**Files:**
- Create: `realm/KingdomKnowledge.java`, `realm/BorderTitles.java`, `sim/kingdom/Banner.java`, `client/map/TerritoryLayer.java`, `client/screen/section/DiplomacySection.java`
- Modify: `ViewPart.java`, `RealmView.java`, `RealmModel.java`, `RealmViews.java`, `RealmPartCodec.java`, `RealmPayloads.java`, `RealmRequests.java`, `ViewSync.java`, `MapComponent.java`, `RealmSection.java`, `PreCrownScreen.java`, `RoyalScreen.java`, `en_us.json`
- Test: `KingdomKnowledgeTest`, `BorderTitlesTest`, `RealmPayloadsTest`, `RealmViewsTest`

**Interfaces:**
- Produces:
  - `Kingdom.banner` (`Banner(int base, List<Layer> layers)`, `Layer(String pattern, int colour)`), from the seed at the founding.
  - `CivWorldState.explored` (`Map<PlayerRef, Set<String>>`): the district keys that a player entered.
  - `KingdomKnowledge.knows(CivWorldState, PlayerRef, String districtKey)`: explored by the player, or next to a district of their kingdom.
  - `ViewPart.TerritoryPart(int minChunkX, int minChunkZ, int size, byte[] holderIndex, List<HolderRow> holders, List<PlaceRow> places)`. `holderIndex` 0 is unknown, 1 is wilderness. `PlaceRow(String name, int x, int z, String kind)`.
  - `ViewPart.KingdomsPart(List<KingdomRow> rows)` with `KingdomRow(Integer id, String name, int colour, Banner banner, int reputation, Standing standing, int settlements, long fine)`. Plan 7 adds relation and personality.
  - Requests: `SelectSettlement(int villageId)`, `RenameKingdom(String name)`, `SetKingdomColour(int colour)`, `SetBanner(Banner banner)`, `PayFine(int kingdomId)`.

Rules:

- `ViewSync.villageFor(player)` uses the selected settlement. With no selection, it uses the nearest settlement, as it does now. The selection stays until the screen closes.
- The map gets two zoom steps that show territory for 64 × 64 and 128 × 128 chunks. At these steps, it shows the territory colours with 45 percent opacity, border lines, names and resource icons. The terrain picture stays for the area that `MapTiles` has.
- `BorderTitles` runs each 10 ticks. It shows the name of the kingdom, or "Wilderness", only if the holder stays different for 20 ticks.
- The screen before the crowning shows the kingdom of this territory, the reputation, the standing and how to change it. With a negative reputation it has a button for the fine, with the cost. The player can use it in any location, for each known kingdom.
- A name has 3 to 24 characters. Remove format codes. Two active kingdoms cannot have the same colour.

- [ ] **Step 1: Write the failing tests:** `unknownTerritoryIsNotSent`, `neighbourDistrictsAreKnown`, `borderTitleDoesNotRepeat`, `payloadsRoundTrip` for each new record, `foreignSettlementCannotBeSelected`, `badNameIsRefused`, `usedColourIsRefused`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.** The server examines each request again. It does not trust the client.
- [ ] **Step 4: Run** the build and the filter `civilizations-gametest:realm_requests*`. Expected: PASS.
- [ ] **Step 5: Write the manual checks** for the map, the titles, the banner and the two screens in `docs/to-be-tested.md`. Commit `feat(ui): territory map, kingdom names and settlement selection`.

### Task 6: Commands and measurement

**Files:**
- Create: `command/KingdomCommands.java`
- Modify: `command/CivCommands.java`, `docs/testing.md`
- Test: `CivCommandsGameTest`, checks in `WorldgenCheck`

**Interfaces:**
- Produces: `/civ kingdom list|info <id>|crown`, `/civ district here`, `/civ reputation get|set <kingdom> <player> [value]`. All need the permission level of the current debug commands.

- [ ] **Step 1: Write a failing game test** for each command.
- [ ] **Step 2: Implement and run.** Expected: PASS.
- [ ] **Step 3: Measure the server tick** in `WorldgenCheck` with 20 active kingdoms and one fake player in a capital, for 1,200 ticks. Expected: the mod uses less than 10 ms in the 95th percentile. If not, find the cause before plan 6 and write it in `docs/issues.md`.
- [ ] **Step 4: Play success criteria 1 to 5 of the spec** in a new world, and write the result in `docs/to-be-tested.md`.
- [ ] **Step 5: Update the progress file and commit** `feat(command): kingdom, district and reputation commands`.
