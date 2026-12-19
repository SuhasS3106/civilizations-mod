# Factions 4: Living Settlements Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Each generated settlement has citizens, traders, staff and an economy from the start, and belongs to an NPC kingdom. The code for vanilla villagers at the crowning and for legacy buildings is gone.

**Architecture:** `KingdomActivation` makes a `Kingdom` and its `Village` records from the world plan when a player comes near. All villages run in the simulation, so `Village.Status` has no more use. `STAFF` is a job that fills building slots, as farmers fill fields now.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, Mojang codecs, owo-ui, JUnit 6, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-19-factions-territory-design.md`, sections 4.6, 5.5, 5.7 and 6.1.

## Global Constraints

- All shared rules in `2026-12-19-factions-00-progress.md` apply. No support for old saves: set `CivWorldState.SCHEMA_VERSION` to 2, and refuse schema 1 with the text "This world is from an older version of Civilizations. Make a new world."
- A kingdom becomes active when a player is within 4,000 blocks of its capital. It stays active.
- Each settlement has at least one toolsmith, one weaponsmith and one armorer. A village has three other professions from the seed. A capital has all 13 professions.
- Body limit: 80 for each player, nearest first.
- Houses need no staff. The staff numbers below are first values. The author decides the final numbers.

## Review Focus

1. **The player arrives fast (elytra, teleport) at a settlement that is not active yet.** Expected: the kingdom is active before the bodies appear, with no empty town and no double citizens. Test: `activationIsIdempotent` (Task 2).
2. **100 citizens and one player in a capital.** Expected: at most 80 bodies, with no flicker at the limit. Test: `bodyLimitHasAMargin` (Task 4).
3. **The only armorer dies.** Expected: a different adult has the profession after 3 days. Test: `lostProfessionReturnsAfterThreeDays` (Task 3).
4. **The player sets the staff target to 0.** Expected: buildings give their minimum effect, with no division by zero. Test: `noStaffGivesZeroNotAnError` (Task 5).
5. **An NPC village grows while its chunks were never generated.** Expected: the original village generates, then the new building. Test: `growthWaitsForGeneratedChunks` (Task 2).

---

### Task 1: Every village has a kingdom

**Files:**
- Modify: `sim/Kingdom.java`, `sim/Village.java`, `sim/Villages.java`, `sim/Simulation.java`, `persist/StateCodecs.java`, and each user of `Village.Status` (list: `grep -rln 'Status.RULED\|UNCLAIMED' src`)
- Create: `sim/kingdom/Kingdoms.java`, `sim/kingdom/KingdomSettings.java`
- Delete: `Village.Status`
- Test: `KingdomsTest`, `StateCodecsTest`, and the tests that use the status

**Interfaces:**
- Produces:
  - `Kingdom` gets `String name`, `int colour`, `Integer npcKingId` (citizen id in the capital, or `null`), `int capitalId`, `String siteCell` (`"<cellX>:<cellZ>"` or `null`). `boolean playerRuled()` is `!rulers.isEmpty()`.
  - `Kingdoms`: `Optional<Kingdom> byId(state, int)`, `Optional<Kingdom> of(state, int villageId)`, `Optional<Kingdom> ruledBy(state, PlayerRef)`, `Kingdom create(state, String name, int colour)`, `void addVillage(state, Kingdom, Village)` (removes it from its old kingdom), `boolean playerRules(state, Village)`.
  - `record KingdomSettings(...)` with `defaults()`, as `RailSettings` is built: one `CivConfigModel` value for each component. First components: `int activationDistance = 4000`, `int bodyLimit = 80`, `int lostProfessionDays = 3`. Later plans add components.
  - `Simulation(SimConfig, RailSettings, KingdomSettings)`.

  - `static void Crowning.crown(CivWorldState state, Kingdom kingdom, PlayerRef player, SimConfig config)`: the player becomes ruler of the full kingdom, and `npcKingId` becomes `null`. It throws `IllegalStateException` if a player rules the kingdom, if the player rules a kingdom, or if the player is not eligible in one of its villages. `Crowning.annex` is deleted. `config.coronationGrant()` goes to the capital.

Rules: `Simulation.advance` runs all villages. Commands, the royal screen, notifications and rail orders that need a ruler use `Kingdoms.playerRules`. `GrowthNeeds.allowed` loses the status check, so NPC villages grow. `Villages.discover` is deleted. A bell outside all villages does nothing.

- [ ] **Step 1: Write the failing tests:** `villageBelongsToOneKingdom` (move a village with `addVillage` and check both lists), `npcVillageRunsInTheSimulation` (an NPC village gets taxes after one day), `npcVillageIsNotRuledByAPlayer`, `crownChangesOnlyTheRuler` (same kingdom id, same villages, same citizens), `schemaOneIsRefused`, `kingdomRoundTrips` (all new fields, in JSON and NBT).
- [ ] **Step 2: Run them.** Expected: compile failure.
- [ ] **Step 3: Implement.** Change the fixtures (`TestVillages`, `Fixture`, `GrowthSite`, `TrainFixtures`) to make a kingdom through `Kingdoms`.
- [ ] **Step 4: Run** `./gradlew.bat build` and the full `runGameTest`. Expected: PASS.
- [ ] **Step 5: Commit** `refactor(kingdom): every village belongs to a kingdom`.

### Task 2: Activate a kingdom from the plan

**Files:**
- Create: `sim/kingdom/Founding.java`, `world/KingdomActivation.java`, `sim/kingdom/KingdomNames.java`
- Modify: `CivilizationsMod.java`, `growth/GrowthService.java`
- Test: `FoundingTest`, check `activeSettlementIsAlive` in `WorldgenCheck`

**Interfaces:**
- Consumes: `WorldPlan` (plan 3), `SettlementPlan` (plan 2).
- Produces:
  - `static Kingdom Founding.found(CivWorldState state, String siteCell, List<SettlementPlan> plans, TemplateShapes shapes, Function<String, LevelDefinition> levels, SimConfig config, KingdomSettings settings)`. `levels` takes `"<definitionId>#<level>"`.
  - `Village` gets `String siteKey` (`null` for a settlement with no generated plan).
  - `KingdomActivation.register()`: each 100 ticks, for each player in the overworld, activates each cell with a capital in range. Work for the plan runs on the planning pool of `CivServer`. The state changes on the server thread.

What `found` makes, for each plan:

- One `Building` with its `Effects` for each plot. Ids come from `village.newId()`.
- Adults and children: living people = beds. 15 percent are children. Names come from `NameGenerator`, variants from the biome.
- Job targets, in this order, until the adults are used: traders (the professions), guards `ceil(people / 10)` (plan 5 adds the job; until then they stay idle), farmers = the job slots of the fields, staff = the slots of Task 5, builders = 2 in a village and 6 in a capital. The rest are idle.
- Treasury 200 (village) or 600 (capital), food for 5 days, `autoGrowth` on, approval 60.
- The king of the capital: the first idle adult. `npcKingId` is that citizen.
- Names and colours: from a list of 60 kingdom names and 16 colours, by the cell seed. Neighbour cells never have the same colour.

`GrowthService` orders a building only if the chunks of the village are loaded (current rule), so it cannot build before generation. Keep that rule and test it.

- [ ] **Step 1: Write the failing tests:** `foundingMatchesThePlan` (buildings, beds, people), `everyoneHasAHome`, `activationIsIdempotent` (two calls for one cell give one kingdom), `foodDoesNotFallInAFoundedSettlement` (simulate 30 days; the food never gets to 0), `foundedKingdomRoundTrips`, `growthWaitsForGeneratedChunks`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.** The check `activeSettlementIsAlive` puts a fake player at a capital and expects 20 or more citizen bodies in 200 ticks.
- [ ] **Step 4: Run the tests and the check for seeds 1 to 3.** Expected: PASS.
- [ ] **Step 5: Commit** `feat(kingdom): settlements start with citizens and an economy`.

### Task 3: Traders

**Files:**
- Create: `citizen/TraderTrades.java`, `sim/Professions.java`
- Modify: `sim/Citizen.java` (`String profession`), `sim/JobAssigner.java`, `sim/DailyStep.java`, `citizen/CitizenBodies.java`, `citizen/CitizenEntity.java`, `persist/StateCodecs.java`
- Test: `ProfessionsTest`, `src/gametest/java/.../citizen/TraderTradesGameTest.java`

**Interfaces:**
- Produces:
  - `Professions.ALL` (13 ids: armorer, butcher, cartographer, cleric, farmer, fisherman, fletcher, leatherworker, librarian, mason, shepherd, toolsmith, weaponsmith), `Professions.GEAR` (toolsmith, weaponsmith, armorer), `static List<String> Professions.guaranteed(boolean capital, long seed)`.
  - `Village.guaranteedProfessions` (`List<String>`) and `Village.missingSince` (`Map<String, Long>`, profession to day).
  - `static String TraderTrades.create(ServerLevel level, String profession, String variant)`: encoded `TradeData` at level 1. It makes a `CitizenEntity` that is not added to the world, sets its `VillagerData`, and reads `getOffers()`.

`JobAssigner.allowed(citizen, TRADER)` is now `citizen.profession != null`. The trade data appears when the body appears for the first time, because offers need a `ServerLevel`. `TradeData` of a vanilla villager that arrives also sets `profession`.

- [ ] **Step 1: Write the failing tests:** `villageHasTheGearTradesAndThreeOthers`, `capitalHasAllThirteen`, `lostProfessionReturnsAfterThreeDays` (kill the only armorer; on day 2 there is none, on day 3 one idle adult has `profession = minecraft:armorer` and no trade data), and the game test `armorerSellsArmour` (the offers are not empty and the profession data is armorer).
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** the build and the filter `civilizations-gametest:trader_trades*`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(citizen): guaranteed trade professions`.

### Task 4: Remove legacy code and limit bodies

**Files:**
- Delete: `construction/LegacyScan.java`, `sim/LegacyBuildings.java`, their tests, and the crowning part of `village/VillagerConversion.java` (`prepare` for a crowning; keep `admitArrivals`)
- Modify: `sim/Building.java` (no `legacy`), each user of `legacy()`, `village/CrowningFlow.java`, `citizen/CitizenBodies.java`
- Create: `sim/BodyLimit.java`
- Test: `BodyLimitTest`, `ConversionGameTest`

**Interfaces:**
- Produces: `static Set<Long> BodyLimit.select(List<Candidate> candidates, List<Pos> players, Set<Long> current, int limit)` with `record Candidate(long key, Pos pos)`. A citizen that has a body keeps it until it is 8 places past the limit. This margin prevents flicker.

`admitArrivals` runs for all villages, with a player king or an NPC king.

- [ ] **Step 1: Write the failing tests:** `nearestCitizensGetBodies`, `bodyLimitHasAMargin`, `twoPlayersShareBodies` (the union of both sets), and the game test `curedVillagerJoinsAnNpcVillage`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement and delete.** `grep -rni legacy src` then finds nothing.
- [ ] **Step 4: Run** the build and the full `runGameTest`. Expected: PASS.
- [ ] **Step 5: Commit** `refactor(village): remove legacy buildings and crowning conversion`.

### Task 5: Building staff

**Files:**
- Create: `sim/Staffing.java`, `citizen/goal/WorkInBuildingGoal.java`, `citizen/WorkSpots.java`
- Modify: `sim/Job.java` (`STAFF`, as the last constant), `sim/Citizen.java` (`Integer workplaceId`), `Effects.java` and its codecs (`int staff`), `JobTargets.java`, `JobAssigner.java`, `CitizenSchedule.java`, `CitizenLooks.java`, `TemplateLoader.java` and `Template.java` (staff markers), `civ_building/*.json`, `ViewPart.java`, `RealmViews.java`, `CitizensSection.java`, `BuildSection.java`, `Trains.java`
- Test: `StaffingTest`, `JobAssignerTest`, `RealmViewsTest`, `TemplateGameTest`, `src/gametest/java/.../citizen/StaffGameTest.java`

**Interfaces:**
- Produces:
  - `Effects.staff()`, JSON `"staff"`, default 0.
  - `Staffing`: `void assign(Village)`, `int working(Village, int buildingId)`, `int required(Village)`, `double ratio(Village, int buildingId)`. The ratio is `min(1, working / staff)`, and 1 for a building with `staff` 0.
  - `Citizen.workplaceOverride` (`Integer`): the building that the player selected by hand.
  - `Template.staffSpots()` (`List<Pos>`): markers with the metadata `staff`. They become air.

First values of `staff` for each level:

| Building | Levels |
|---|---|
| Town hall | 2, 3, 4, 6, 8 |
| Storehouse | 1 |
| Warehouse | 1, 2, 3, 4, 6 |
| Train station | 2, 3, 5, 8, 12 |

Rules:

- `assign` gives hand-selected places first. Then it fills the buildings one person at a time, always the building with the lowest ratio, and the lower id on a tie.
- The effect of too few staff in this plan: a storehouse or warehouse accepts new goods only up to its ratio of the daily amount (`Stockpile.add` from hauling; stored goods stay), and a station loads `itemsPerDwellTick * max(0.25, ratio)`. The refinery comes in plan 6.
- `JobTargets` now contains builder, farmer and staff. The clamp rules stay.
- Near a player: from the start of work to the evening, staff walk to a spot in their building, stay for 10 to 30 seconds, then go to a different spot. `WorkSpots` uses the markers. With no marker, it uses free floor cells with two air blocks, inside the footprint.
- The Build section shows "Staff 2 / 3" on a building, and "Needs 5 staff" on the upgrade button.

- [ ] **Step 1: Write the failing tests:** `staffFillTheEmptiestBuildingFirst`, `handSelectedPlaceWins`, `demolishedBuildingFreesItsStaff`, `noStaffGivesZeroNotAnError`, `beddingAndRadiusDoNotNeedStaff`, `stationLoadsSlowlyWithoutStaff`, `upgradeShowsItsStaff`, `twoStaffMarkersAreRead`, and the game test `staffWalkToTheirBuilding`.
- [ ] **Step 2: Run them.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** the build and the filters `civilizations-gametest:staff*` and `civilizations-gametest:template*`. Expected: PASS.
- [ ] **Step 5: Write the manual checks** (a busy town hall by day, empty at night) in `docs/to-be-tested.md`. Update the progress file. Commit `feat(citizen): building staff`.
