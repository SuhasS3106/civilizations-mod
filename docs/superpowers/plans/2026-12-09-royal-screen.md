# Royal Screen, Coronation and Hints Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The player rules the village from anywhere with one key. The royal screen shows the Realm, Citizens, Build, Treasury and Approval sections and sends requests that the server validates. Before the crowning, the same key shows the reputation screen. The player is crowned at the bell through a coronation screen. Completion toasts and hint toasts guide the first steps.

**Architecture:** The core in `sim/` gets the pure parts that the screen needs: the daily account and its ledger, mood, the job stage and the approval breakdown. A pure view package `ui/view/` builds a `RealmView` from a village and finds the parts that changed. The server sends all parts when the screen opens and only the changed parts while it is open. The client keeps the last view in a `RealmModel` and updates the owo-ui components in place. All screens are owo XML templates. Their colours, textures and fonts come only from theme tokens.

**Tech Stack:** Java 25, Fabric Loom 1.19.7, Minecraft 26.2 (Mojang mappings), Fabric API 0.161.1+26.2 (networking-api-v1, key-binding-api-v1, data-attachment-api-v1, gametest-api-v1, client-gametest-api-v1), owo-lib 0.13.1+26.2 (owo-ui, owo-config), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-06-civilizations-slice-design.md` (sections 2 anti-goals, 5.4 Done toast, 5.5, 5.6 crowning, 5.7 mood, 5.8, 5.9, 5.11). Plan 1: `docs/superpowers/plans/2026-12-07-sim-core.md`. Plan 2: `docs/superpowers/plans/2026-12-09-adapters-persistence-commands.md`. Plan 3: `docs/superpowers/plans/2026-12-09-construction-executor-placement.md`. Plan 4: `docs/superpowers/plans/2026-12-09-citizens.md`.

This is plan 5 of 5. **Plans 2, 3 and 4 must be executed first.** Their classes do not exist in code yet. Check each name against the Interfaces blocks of those plans: `CivServer`, `StateCodecs`, `CivConfigModel`, `Villages`, `DebugActions`, `CivCommands`, `SeatInteraction`, `SeatLocator`, `PlacementService`, `ConstructionOrders`, `PlacementStart`, `CivPayloads`, `CivKeys`, `RawKeys`, `CivilizationsClient`, `CitizenBodies`, `VillagerConversion.prepare/replace`, `LegacyBuildings`, `LegacyScan`, `Homes.assign`, `JobAssigner.allowed`.

**Visual target (author, 2026-12-13):** `docs/design/royal-screen-target.webp`. Tasks 7 to 9 make the layout match this image. The textures can stay placeholders, but the parts, their positions and the theme colours follow the image:

- A title banner on top with a crown and the text `Royal Realm`.
- Left column: a card for each ruled village, with a villager face, the village name and the approval as a percent and a coloured bar (`positive` at or above `strikeThreshold` + 50, `accent` above `strikeThreshold`, `negative` below). The slice has one village, so the column shows one card. The column is a list, so that more villages need no layout change.
- Centre: the map from `MapPart`, with the radius ring as a dashed circle, the building outlines, and the citizen markers. A building under construction shows a tooltip on hover: the building name, `Building...` and a progress bar (`next/total`).
- Right column: the treasury balance with a gold icon; the population as `<living>/<beds>` with villager faces; a food bar (food production as a percent of consumption, capped at 100) with a wheat icon; a beds bar (beds in use as a percent of beds) with a bed icon; the `7 Day Ledger` as a bar chart of the daily net (`positive` bars for a gain, `negative` bars for a loss).
- Bottom bar: buttons `Crown`, `Order Building`, `Deposit` and `Close`, each with an icon. `Crown` opens the coronation or reputation screen when the player is not the ruler, else it is disabled. `Order Building` opens the Build section. `Deposit` shows the deposit hint for the seat.
- Toasts show at the top right, with an icon and one line of text (`A citizen has moved in.`).
- The Citizens, Build, Treasury and Approval sections stay. The screen in the image is the Realm section. The other sections open from ribbon tabs at the side of the frame, or from the bottom bar buttons.
- Colours: dark wood frame, parchment panels, gold accents. Set them in `themes/medieval.json`, never in the layouts.

Differences from the image that stay, until the author decides (see `docs/awaiting-author.md`):
- The map is a flat top-down map in vanilla map colours, not a painted angled view.
- Only one village card shows, because the slice has one village.

**Out of scope here (by decision):**
- The final art (spec 5.9: the author approves the look before the polish). This plan makes the layout of the visual target with simple placeholder textures and ends with screenshots for the author. It does not make the scroll art.
- Editing the trader job target. `JobAssigner` fills a `TRADER` target with any citizen that is not a nitwit, also with no trade data, which gives levy income for nothing. The UI shows the trader target as read-only. Task 1 files this in `docs/issues.md` for the author.
- The world map screen, multiplayer, more than one village (spec non-goals).

## Global Constraints

- Fabric, Minecraft 26.2, Java 25, Mojang mappings. Dependencies: Fabric API and owo-lib only.
- No Minecraft, Mojang or Fabric imports in `io.github.suhass3106.civilizations.sim` or `io.github.suhass3106.civilizations.ui.view`. Task 2 extends `CoreIsolationTest` to the second package.
- All game logic runs on the logical server. The client only renders, reads keys and sends requests. The server validates every request again. It finds the village from the sender with `Villages.ruledBy` and never trusts a village id from the client.
- A request never loads a chunk. Code that reads the world for a screen or a request checks that the chunk is loaded first, without loading it.
- All rendering goes through owo-ui, Blaze3D and vanilla render types. Never call OpenGL directly.
- Raw input constants live only in `client/input/RawKeys.java`.
- Screens never hard-code colours, textures or fonts. Each owo XML layout is a template whose colours, textures and fonts are `{{token}}` parameters. The values come from `assets/civilizations/themes/<era>.json`. The slice has `medieval.json` only.
- Balance numbers live in owo-config, not in code.
- No code comments (CLAUDE.md). Checkstyle fails the build above `config/checkstyle/comment-baseline.txt`. Decisions go in ADRs in `docs/adr/NNNN-short-title.md` (use the next free number).
- Mod id `civilizations`. Base package `io.github.suhass3106.civilizations`. All `/civ` commands need permission level 2.
- Run Gradle with the wrapper (`./gradlew`). The JDK is set in `gradle.properties`.

## Review Focus

1. **A request from far away** (1,000+ blocks from the village): the map shows the last tiles it saw, an upgrade or a demolition is refused with `Go closer: the site is not loaded`, no chunk loads and the state does not change. Test in Tasks 3 and 4.
2. **Building the view changes the state.** `Approval.target` rewrites the factors and a forecast could touch the treasury. Building every part leaves `village.equals(copyBefore)`. Test in Task 2.
3. **A stale request:** the client sends an override for a citizen who died or left, or an upgrade for a building that was demolished. The player gets a red message and nothing changes. Test in Task 4.
4. **The crown is confirmed after eligibility is gone** (reputation went down, or the player now rules another village). The confirm is refused and no villager changes. Test in Task 5.
5. **A delta arrives before the snapshot or after the screen closed,** or the player disconnects with the screen open. The client ignores the delta, and the server forgets the viewer. Test in Tasks 2 and 3.

---

## File structure

```
src/main/java/io/github/suhass3106/civilizations/
  sim/
    DailyAccount.java            DayAccount record, compute (pure)
    DailyStep.java               applies DailyAccount, writes the ledger (modify)
    Village.java                 ledger (modify)
    Mood.java                    derived mood
    ApprovalBreakdown.java       factor and event lines
    Approval.java                Event.current() public (modify)
    SimConfig.java               mood numbers (modify)
    construction/JobStage.java   stage of a job
  ui/view/
    RealmView.java               the parts (records) and ViewPart
    RealmViews.java              village → view (pure)
    ViewDiff.java                changed parts
    RealmModel.java              client-side apply of deltas (pure)
    BuildingChanges.java         finished, upgraded, demolished
    Hints.java                   next hint
    ChronicleText.java           ids → names
  persist/StateCodecs.java       ledger (modify)
  config/CivConfigModel.java     mood numbers (modify)
  network/RealmPayloads.java     payloads, codecs, registration
  realm/
    ViewSync.java                viewers, snapshot and deltas
    MapTiles.java                map colours of loaded columns
    RealmRequests.java           request validation and actions
    BuildActions.java            build, upgrade, demolish (shared with /civ build)
    Notifications.java           completion and hint toasts
    HintsSeen.java               player attachment
  village/CrowningFlow.java      shared crown flow
  economy/SeatInteraction.java   coronation offer at the bell (modify)
  command/CivCommands.java       uses CrowningFlow and BuildActions (modify)
src/client/java/io/github/suhass3106/civilizations/client/
  theme/Theme.java, theme/ThemeLoader.java
  realm/ClientRealm.java         RealmModel holder, payload receivers
  screen/RoyalScreen.java, screen/MapComponent.java, screen/PreCrownScreen.java, screen/CoronationScreen.java
  screen/section/{RealmSection,CitizensSection,BuildSection,TreasurySection,ApprovalSection}.java
  toast/CivToast.java
  input/CivKeys.java             royal key (modify)
src/main/resources/assets/civilizations/
  owo_ui/{royal,realm,citizens,build,treasury,approval,pre_crown,coronation}.xml
  themes/medieval.json
  textures/gui/medieval/*.png
src/gametest/java/.../realm/*GameTest.java
src/clientGametest/java/.../client/RoyalScreenshotsTest.java
```

---

### Task 1: Core: daily account and ledger, mood, job stage, approval breakdown

**Files:**
- Create: `sim/DailyAccount.java`, `sim/Mood.java`, `sim/ApprovalBreakdown.java`, `sim/construction/JobStage.java`, `docs/adr/NNNN-mood-is-derived.md`
- Modify: `sim/DailyStep.java`, `sim/Simulation.java`, `sim/Village.java`, `sim/Approval.java`, `sim/SimConfig.java`, `config/CivConfigModel.java`, `persist/StateCodecs.java`, `docs/issues.md`
- Test: `sim/DailyAccountTest.java`, `sim/MoodTest.java`, `sim/ApprovalBreakdownTest.java`, `sim/construction/JobStageTest.java`, `sim/SimulationTest.java` (add), `persist/StateCodecsTest.java` (extend), `config/CivConfigModelTest.java` (still passes)

**Interfaces:**
- Produces:
  - `record DayAccount(long day, long taxes, long levy, long wagesOwed, long upkeepOwed, long paid, long foodProduced, long foodEaten)` with `long net()` = `taxes + levy − paid`.
  - `DailyAccount.compute(Village v, SimConfig c, long day) -> DayAccount`: `taxes = Taxes.daily`; `levy = tradeLevyPerTrader × working traders`; owed wages and upkeep as `DailyStep` counts them now; `paid = min(wagesOwed + upkeepOwed, balance + taxes + levy)`; food from `DailyStep.foodProduction/foodConsumption`. It changes nothing.
  - `DailyStep.run(Village, SimConfig, NameGenerator, long day)`: calls `compute` first, deposits `taxes + levy`, withdraws exactly `paid`, applies food from the account, then the rest as before. It adds the account to `v.ledger`. `Simulation.advance` passes `tick / DAY_TICKS`. Update all callers and tests.
  - `Village.ledger`: `Deque<DayAccount>`, at most `LEDGER_DAYS = 7` entries, oldest first. In `copy`, `equals` and `StateCodecs.VILLAGE` (optional field `ledger`, default empty).
  - `SimConfig` new components with defaults: `double moodHappyThreshold` = 60, `double moodHomelessPenalty` = 15, `double moodIdlePenalty` = 10, `double moodHungryPenalty` = 15. `CivConfigModel` gets the same fields.
  - `enum Mood { HAPPY, CONTENT, UNHAPPY, ANGRY }`, `Mood.of(Citizen c, Village v, SimConfig cfg) -> Mood`: striking → `ANGRY`. Else `score = approval value − (no home ? homeless : 0) − (living adult with job IDLE ? idle : 0) − (food == 0 and production <= consumption ? hungry : 0)`. This is exactly the opposite of `fed` in `Approval.target`. `score ≥ moodHappyThreshold` → `HAPPY`; `≥ strikeThreshold` → `CONTENT`; `≥ emigrationThreshold` → `UNHAPPY`; else `ANGRY`.
  - `Approval.Event.current()` becomes public.
  - `record ApprovalBreakdown(List<Line> factors, List<EventLine> events)`, `record Line(String key, double contribution, double max, boolean positive)`, `record EventLine(String key, double current)`. `ApprovalBreakdown.of(Approval a, SimConfig cfg)`: one line per factor in the order `food, beds, employment, tax, events`, from the stored `factors()` (never call `target`), `max` = the weight, `positive = contribution ≥ max / 2`; one event line per stored event, in key order.
  - `enum JobStage { CLEARING, LEVELLING, BUILDING, DEMOLISHING, DONE }`, `JobStage.of(ConstructionJob j)`: `DEMOLISH` type → `DEMOLISHING`; done → `DONE`; next item kind `CLEAR` → `CLEARING`, `LEVEL` → `LEVELLING`, else `BUILDING`.

- [ ] **Step 1: Write the failing tests:**
  - `DailyAccountTest.forecastEqualsTheDay`: a village with 2 builders, a trader, 1 non-legacy building and treasury 50. `compute(v, c, 3)`, then `DailyStep.run(..., 3)` → `v.ledger.getLast()` equals the forecast, and the treasury changed by `net()`.
  - `DailyAccountTest.paysOnlyWhatItHas`: treasury 0, no income, wages owed 5 → `paid` 0, treasury 0.
  - `DailyAccountTest.computeChangesNothing`: `v.equals(copyBefore)` after `compute`.
  - `DailyAccountTest.ledgerKeepsSevenDays`: 9 daily steps → 7 entries, days 3 to 9.
  - `SimulationTest.ledgerFastForwardEquivalence`: advance 3 days in one call and 3 single days → equal ledgers. The existing determinism and equivalence tests still pass.
  - `MoodTest`: `strikerIsAngry`; `homelessLowersMood` (approval 70: home → `HAPPY`, no home → `CONTENT`); `idleAdultLowersMood`; `childIsNotIdle`; `belowEmigrationIsAngry` (approval 10).
  - `ApprovalBreakdownTest.linesFollowStoredFactors`: factors `food 25, tax 5` with weights `25, 25` → food positive, tax negative; `breakdownChangesNothing`.
  - `JobStageTest`: `clearFirst`, `levelAfterClear`, `placeIsBuilding`, `demolishIsDemolishing`, `finishedIsDone`.
  - `StateCodecsTest.fullStateRoundTrips`: add 2 ledger entries. `missingOptionalFieldsUseDefaults` still passes.
- [ ] **Step 2: Run** `./gradlew test`. Expected: FAIL (types missing).
- [ ] **Step 3: Implement** the interfaces.
- [ ] **Step 4: Write the ADR**: spec 5.2 lists `mood` on the citizen record; it is derived instead, from approval and the citizen's home, job and strike state, so that it never disagrees with them and needs no save field.
- [ ] **Step 5: File** in `docs/issues.md`: "A TRADER job target fills with any citizen that is not a nitwit, also with no trade data. It earns the levy with no trades. The royal screen shows the trader target as read-only until the author decides the rule."
- [ ] **Step 6: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL, including `CivConfigModelTest.defaultsMatchSimConfigDefaults`.
- [ ] **Step 7: Commit** `feat(sim): daily account ledger, mood, job stage, approval breakdown`.

### Task 2: Pure view model, diff and client model

**Files:**
- Create: `ui/view/RealmView.java`, `ui/view/RealmViews.java`, `ui/view/ViewDiff.java`, `ui/view/RealmModel.java`, `ui/view/BuildingChanges.java`, `ui/view/Hints.java`, `ui/view/ChronicleText.java`
- Modify: `sim/placement/PlacementValidator.java` (make the requirement check public if it is not), `src/test/java/.../sim/CoreIsolationTest.java` (add `ui.view`)
- Test: `ui/view/RealmViewsTest.java`, `ViewDiffTest.java`, `RealmModelTest.java`, `BuildingChangesTest.java`, `HintsTest.java`, `ChronicleTextTest.java`

**Interfaces:**
- Consumes: Task 1, `PlacementValidator`, `BuildingDefinition`.
- Produces:
  - `sealed interface ViewPart` with these records:
    - `Header(String villageName, String era, long coins, double approval, long food, long foodDelta, int living, int beds, int radius, Optional<JobStage> stage, List<String> chronicle)`.
    - `CitizensPart(Map<Job, Integer> targets, List<CitizenRow> rows)`, `CitizenRow(int id, String name, Job job, Optional<Job> override, boolean child, boolean striking, Mood mood, Optional<Integer> home)`. Living citizens only, ascending id.
    - `BuildPart(List<CatalogueEntry> catalogue, List<JobRow> jobs, List<BuildingRow> buildings)`. `CatalogueEntry(String id, String category, long cost, List<RequirementRow> requirements, boolean affordable, Effects effects)` for level 1, in id order. `RequirementRow(String building, int min, int have)`. `JobRow(int id, String type, String definitionId, int level, JobStage stage, int next, int total)`. `BuildingRow(int id, String definitionId, int level, boolean legacy, boolean busy, Optional<NextLevel> next, boolean upgradable)`. `NextLevel(long cost, List<RequirementRow> requirements, boolean affordable)` is level `level + 1` when it exists. `upgradable` = not legacy, not busy, `next` present, every requirement met and affordable. Requirements are counted with the same check that `PlacementValidator` uses.
    - `TreasuryPart(long balance, double taxRate, DayAccount forecast, List<DayAccount> ledger, Map<String, Long> stockpile, long capacity, long emeraldRate, boolean seatIsBell)`.
    - `ApprovalPart(double value, ApprovalBreakdown breakdown, double strikeThreshold, double emigrationThreshold)`.
    - `MarkersPart(Pos centre, int radius, List<Outline> buildings, List<Marker> citizens)`, `Outline(int id, String definitionId, int minX, int minZ, int maxX, int maxZ, boolean site)`, `Marker(int x, int z, Job job)`.
    - `MapPart(int revision, int minX, int minZ, int size, byte[] colours)`. `equals` compares `revision`, `minX`, `minZ` and `size` only.
  - `record RealmView(Header header, CitizensPart citizens, BuildPart build, TreasuryPart treasury, ApprovalPart approval, MarkersPart markers, MapPart map)` with `List<ViewPart> parts()`.
  - `RealmViews.build(Village v, String era, SimConfig c, Collection<BuildingDefinition> defs, boolean seatIsBell, List<Marker> citizens, MapPart map, long day) -> RealmView`. It changes nothing. The forecast is `DailyAccount.compute(v, c, day + 1)`. A site outline is the target footprint of each queued job.
  - `ViewDiff.changed(RealmView before, RealmView after) -> List<ViewPart>`: all parts when `before` is null, else the parts that are not `equals`.
  - `RealmModel`: `void apply(boolean full, List<ViewPart> parts)`: a non-full delta before the first full one is ignored; `void close()` clears the model, and later non-full deltas are ignored; `Optional<RealmView> view()`; `long version()` increases for each applied delta.
  - `record Seen(String definitionId, int level)`, `record Change(int id, String definitionId, int level, Kind kind)`, `enum Kind { FINISHED, UPGRADED, DEMOLISHED }`. `BuildingChanges.between(Map<Integer, Seen> before, List<Building> after) -> List<Change>` in ascending id. `BuildingChanges.snapshot(List<Building>) -> Map<Integer, Seen>`.
  - `Hints.next(Village v, Set<String> seen) -> Optional<String>`: the first id in this order that is not in `seen` and whose rule is true. `open_screen`: the village is RULED. `build_town_hall`: no non-legacy town hall and no queued job for one. `builders`: a queued job and no living builder. `seat_moved`: a non-legacy town hall exists. `houses_and_field`: a town hall and no non-legacy house. `upgrade_town_hall`: a town hall at level 1 and at least 2 houses.
  - `ChronicleText.format(String entry, Function<String, String> nameOf) -> String`: replaces each `civilizations:[a-z_]+` token with `nameOf(token)`.

- [ ] **Step 1: Write the failing tests:**
  - `RealmViewsTest.buildChangesNothing`: a village with every kind of data → build the view → `v.equals(copyBefore)`.
  - `RealmViewsTest.headerNumbers`: coins, living, beds, radius, stage `BUILDING` for a job at a `PLACE` item, last chronicle entry.
  - `RealmViewsTest.deadCitizensAreNotListed`; `houseAffordability` (affordable with treasury 30, not with 29); `legacyIsNotUpgradable`; `busyBuildingIsMarked`.
  - `RealmViewsTest.upgradeShowsMissingRequirement`: a level-1 town hall, treasury 200 and 1 house → its row has `RequirementRow("civilizations:house", 2, 1)` and is not upgradable; with 2 houses it is upgradable.
  - `ViewDiffTest.firstViewSendsAll` (7 parts); `onlyChangedPartsAreSent` (treasury change → `[TreasuryPart]`); `mapComparesRevisionOnly`.
  - `RealmModelTest.deltaBeforeSnapshotIsIgnored`, `deltaAfterCloseIsIgnored`, `deltaReplacesOnlyItsPart`.
  - `BuildingChangesTest.finishedUpgradedDemolished`: before `{1: house L1, 2: town hall L1}`, after `[town hall L2, field #3]` → `DEMOLISHED 1`, `UPGRADED 2`, `FINISHED 3`.
  - `HintsTest.orderAfterCrown` (`open_screen`, then `build_town_hall` when it is seen); `buildersHintWhenJobHasNoBuilder`; `noHintForUnclaimed`; `seenHintsAreSkipped`.
  - `ChronicleTextTest.replacesIds`: `"civilizations:house finished"` → `"House finished"`.
  - `CoreIsolationTest` also scans `ui/view`.
- [ ] **Step 2: Run** `./gradlew test`. Expected: FAIL.
- [ ] **Step 3: Implement** the interfaces.
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `feat(ui): pure realm view, diff and client model`.

### Task 3: Payloads, map tiles and view sync

**Files:**
- Create: `network/RealmPayloads.java`, `realm/MapTiles.java`, `realm/ViewSync.java`, `docs/adr/NNNN-realm-view-snapshot-and-part-deltas.md`
- Modify: `world/CivServer.java` (`ViewSync viewSync()`, `MapTiles mapTiles()`), `CivilizationsMod.java`
- Test: `network/RealmPayloadsTest.java`, `src/gametest/java/.../realm/ViewSyncGameTest.java`

**Interfaces:**
- Consumes: `RealmViews`, `ViewDiff`, `CitizenBodies` (plan 4), `SeatLocator` (plan 3), `Villages.ruledBy`.
- Produces:
  - Payloads (`CustomPacketPayload` records with `StreamCodec`s, registered as plan 3 does):
    - C2S `RealmOpen()`, `RealmClose()`.
    - S2C `RealmDelta(boolean full, List<ViewPart> parts)`. One codec per part, dispatched on a part tag byte. `MapPart.colours` is a byte array.
    - S2C `ReputationView(Optional<String> village, int reputation, int threshold, boolean hero, boolean eligible, Map<String, Integer> amounts)` for the pre-crown screen (Task 5 sends it).
    - S2C `ActionResult(boolean ok, String messageKey, List<String> args)` for every request.
  - `MapTiles`: `MapPart capture(ServerLevel level, Village v)`. The grid is centred on the centre, `size = 2 × (buildRadius + 8) + 1`. A column in a loaded chunk (`getChunkSource().getChunkNow(cx, cz) != null`) gets the packed map colour of its top block (`MOTION_BLOCKING`), with the vanilla map shading from the height of the column to the north. A column in an unloaded chunk keeps its last colour when the grid did not move, else `0`. `revision` increases only when the bytes change. Cached per village.
  - `ViewSync`:
    - `open(ServerPlayer p)`: when the player rules a village, register the viewer and send `RealmDelta(true, all parts)`; else Task 5's reputation reply.
    - `close(ServerPlayer p)`; viewers are also removed on disconnect (`ServerPlayConnectionEvents.DISCONNECT`) and when the player no longer rules the village.
    - `tick(MinecraftServer)` every 10 ticks: for each viewer, build the view and send `RealmDelta(false, ViewDiff.changed(last, next))` when the list is not empty. `MapTiles.capture` runs at most every 200 ticks per village. Citizen markers are the positions of the registered bodies.
    - `boolean viewing(UUID player)` for tests.
- [ ] **Step 1: Write the failing tests:**
  - `RealmPayloadsTest.deltaRoundTrips`: a full delta with every part through the codec with `Unpooled.buffer()` → equal parts and equal map bytes. If the codecs need a bootstrapped game in JUnit, move the test to the game tests.
  - `ViewSyncGameTest.openSendsSnapshotThenDeltas`: a mock ruler of a village with no living citizens; `/civ sim pause` first, so that approval does not move. `open` → one full delta with 7 parts; `/civ treasury add 5` → the next sync sends `TreasuryPart` and `Header`, and no `CitizensPart` or `MapPart`; one more sync with no change sends nothing.
  - `ViewSyncGameTest.mapNeverLoadsChunks`: a village whose radius covers chunks that are not loaded → `capture` returns `0` for those columns, and `getChunkNow` is still null for them afterwards.
  - `ViewSyncGameTest.closeAndDisconnectForgetTheViewer`.
- [ ] **Step 2: Run** `./gradlew test` and `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the payloads, `MapTiles` and `ViewSync`.
- [ ] **Step 4: Write the ADR**: the view is split into parts; the server sends all parts on open and the changed parts every 10 ticks; the map is a grid of vanilla map colours from loaded chunks only, refreshed at most every 200 ticks.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(network): realm view snapshot, deltas and map tiles`.

### Task 4: Requests from the royal screen

**Files:**
- Create: `realm/RealmRequests.java`, `realm/BuildActions.java`
- Modify: `network/RealmPayloads.java`, `command/CivCommands.java` (`build upgrade|demolish` use `BuildActions`), `assets/civilizations/lang/en_us.json`
- Test: `src/gametest/java/.../realm/RealmRequestsGameTest.java`

**Interfaces:**
- Consumes: `JobAssigner.assign/allowed`, `Taxes.MAX_TAX_RATE`, `ConstructionOrders.upgrade/demolish`, `PlacementService.blocksOf`, `PlacementStart` (plan 3), `ActionResult`.
- Produces:
  - C2S payloads: `SetJobTarget(Job job, int count)`, `SetJobOverride(int citizenId, Optional<Job> job)`, `SetTaxRate(double rate)`, `BuildRequest(String definitionId)`, `UpgradeRequest(int buildingId)`, `DemolishRequest(int buildingId)`.
  - `RealmRequests` handles each one on the server thread. The server ignores a request from a player who sent one less than 2 ticks before. Each handler resolves the village with `ruledBy` (none → `civilizations.message.no_village`), changes the state, calls `markDirty()` and replies `ActionResult`:
    - `SetJobTarget`: `TRADER` → refused (`trader_target_fixed`); `count` clamped to `0..living adults`; then `JobAssigner.assign`.
    - `SetJobOverride`: unknown or dead citizen → `no_citizen`; not allowed → `nitwit_trader`; else set, `JobAssigner.assign`.
    - `SetTaxRate`: NaN or infinite → refused (`bad_tax_rate`); else `clamp(rate, 0, MAX_TAX_RATE)`, rounded to 0.05.
    - `BuildRequest`: the definition exists → send `PlacementStart` as `/civ build place` does; the client closes the screen.
    - `UpgradeRequest`, `DemolishRequest` → `BuildActions`.
  - `BuildActions`: `ActionResult upgrade(ServerPlayer p, int buildingId)`, `ActionResult demolish(ServerPlayer p, int buildingId)`. Unknown building → `no_building`. These chunks must be loaded (`getChunkNow`), else `site_not_loaded` (`Go closer: the site is not loaded`): for a demolition, the footprint plus buffer; for an upgrade, the next level's footprint plus buffer and every chunk of the road scan area (`buildRadius + 8` around the centre, as `WorldRoads.network` reads it). Then the plan 3 order call; a `Rejected` result → the first problem as `civilizations.invalid.<name>`. The commands reply with the same text.
  - Lang keys `civilizations.message.<key>` for each message above.
- [ ] **Step 1: Write the failing game tests** (call the handlers directly with a mock ruler):
  - `jobTargetIsClampedAndAssigned`: 3 living adults, `SetJobTarget(BUILDER, 9)` → target 3, three builders.
  - `traderTargetIsRefused`.
  - `overrideForDeadCitizenIsRefused`: state unchanged, red result.
  - `nanTaxRateIsRefused`; `taxRateIsClamped` (5.0 → 2.0).
  - `upgradeOfDemolishedBuildingIsRefused`.
  - `farUpgradeLoadsNoChunk`: the town hall chunks are not loaded → `site_not_loaded`, no job, those chunks still not loaded.
  - `upgradeNeedsTheRoadScanArea`: the site is loaded, but one chunk inside `buildRadius + 8` of the centre is not → `site_not_loaded`, and that chunk is still not loaded.
  - `nonRulerIsRefused`: a player who rules no village → `no_village`, no change.
  - `secondRequestInSameTickIsIgnored`.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the payloads, `RealmRequests` and `BuildActions`, and change the commands to use `BuildActions`. Plan 3's command tests must still pass.
- [ ] **Step 4: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(realm): validated requests from the royal screen`.

### Task 5: Crowning at the bell and the reputation reply

**Files:**
- Create: `village/CrowningFlow.java`
- Modify: `economy/SeatInteraction.java`, `command/CivCommands.java`, `network/RealmPayloads.java`, `realm/ViewSync.java`
- Test: `src/gametest/java/.../village/CoronationGameTest.java`

**Interfaces:**
- Consumes: `VillagerConversion.prepare/replace`, `DebugActions.crown`, `Crowning.crown`, `Reputation.eligible`, `LegacyBuildings.register`, `LegacyScan.pieces`, `Homes.assign` (plans 2 to 4), `CivConfigModel.reputationAmount`.
- Produces:
  - `CrowningFlow.crown(ServerLevel level, ServerPlayer p, Village v, boolean skipEligibility) -> Either<String, String>`: the plan 4 crown command steps (prepare → crown → replace → legacy registration → homes), with `Crowning.crown` when `skipEligibility` is false and `DebugActions.crown` when it is true. `Right` is the reply text `crowned ruler of <name> (<n> citizens, <m> buildings)`; `Left` is the message of the `IllegalStateException`. A failure changes no villager. The `crown` command calls it with `true`.
  - S2C `CoronationOffer(int villageId, String name, int villagers, long grant)`; C2S `CoronationConfirm(int villageId)`; S2C `CoronationResult(boolean ok, String message)`.
  - `SeatInteraction`: a bell at the centre of an UNCLAIMED village, used by a player who is eligible and rules no village → send `CoronationOffer` and return `SUCCESS`. Any other case keeps the plan 3 behaviour (`PASS`, so the bell rings).
  - `CoronationConfirm` handler: the village exists and is UNCLAIMED, the player is within 16 blocks of its centre, the player is eligible and rules no village; else `CoronationResult(false, <reason>)`. Then `CrowningFlow.crown(..., false)`.
  - `ViewSync.open` for a player who rules no village sends `ReputationView` for `Villages.nearest(player position)`: reputation, `reputationThreshold`, hero, `Reputation.eligible`, and the configured amount of each gain event (`trade`, `golem_repair`, `surface_mob_kill`).
- [ ] **Step 1: Write the failing game tests:**
  - `eligibleBellUseOffersTheCrown`: a discovered village and a mock player with reputation 100 → `SUCCESS` and one `CoronationOffer` for that village.
  - `ineligibleBellUseRings`: reputation 0 → `PASS`, no offer.
  - `confirmCrownsAndConverts`: confirm → RULED, the villagers are citizens, `CoronationResult(true, ...)`.
  - `confirmAfterReputationDropIsRefused`: offer, then set reputation to 0, then confirm → refused, no villager changed, village UNCLAIMED.
  - `confirmFromFarIsRefused`; `confirmWhileRulingAnotherIsRefused`.
  - `commandStillSkipsEligibility`: the plan 2 and plan 4 crown command tests still pass.
  - `reputationViewForNearestVillage`: rules nothing → `ReputationView` with reputation, threshold 100 and the 3 gain amounts.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** `CrowningFlow`, the payloads, the handler, the `SeatInteraction` change and the reputation reply.
- [ ] **Step 4: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(village): crowning at the bell with a confirmation`.

### Task 6: Completion toasts and hint toasts

**Files:**
- Create: `realm/Notifications.java`, `realm/HintsSeen.java`
- Modify: `network/RealmPayloads.java`, `CivilizationsMod.java`
- Test: `src/gametest/java/.../realm/NotificationsGameTest.java`

**Interfaces:**
- Consumes: `BuildingChanges`, `Hints.next`, `Villages.ruledBy`.
- Produces:
  - S2C `BuildingToast(String definitionId, int level, String kind)`, `HintToast(String hintId)`.
  - `Notifications.tick(MinecraftServer)` every 20 ticks, for each RULED village:
    - The first time it sees a village (server start or a new crowning), it stores `BuildingChanges.snapshot` and sends nothing.
    - Then it sends one `BuildingToast` per change to the online ruler and stores the new snapshot.
    - For the online ruler: `Hints.next(v, seen)`; at most one hint each 600 ticks per player; a sent hint goes into `seen`.
  - `HintsSeen`: a persistent player attachment (`AttachmentRegistry`, codec `Set<String>`, `copyOnDeath`), id `civilizations:hints_seen`.
- [ ] **Step 1: Write the failing game tests:**
  - `crowningSendsNoBuildingToasts`: a crowning that registers 3 legacy buildings → 0 building toasts after 40 ticks; then `/civ build finish` on a queued house → exactly 1 `FINISHED` toast.
  - `upgradeAndDemolitionToasts`.
  - `hintIsSentOnce`: `open_screen` once; after it is seen, the next hint is `build_town_hall`, not before 600 ticks.
  - `hintsSurviveDeath`: kill the mock player and respawn → `seen` is unchanged.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the payloads, `Notifications` and `HintsSeen`.
- [ ] **Step 4: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(realm): completion and hint toasts`.

### Task 7: Client: theme tokens, royal key, client model

**Files:**
- Create: `client/theme/Theme.java`, `client/theme/ThemeLoader.java`, `client/realm/ClientRealm.java`, `assets/civilizations/themes/medieval.json`, `assets/civilizations/textures/gui/medieval/{panel,ribbon,ribbon_active,seal}.png`, `docs/adr/NNNN-theme-tokens-and-royal-key.md`
- Modify: `client/input/RawKeys.java`, `client/input/CivKeys.java`, `client/CivilizationsClient.java`, `assets/civilizations/lang/en_us.json`
- Test: `src/test/java/.../ui/ThemeLintTest.java`

**Interfaces:**
- Consumes: `RealmModel`, `RealmPayloads`.
- Produces:
  - Theme tokens (every theme file defines all of them): colours `ink`, `ink_muted`, `positive`, `negative`, `accent`, `surface`; textures `panel`, `ribbon`, `ribbon_active`, `seal`; fonts `body_font`, `title_font`. JSON format: `{"colours": {...}, "textures": {...}, "fonts": {...}}`, colours as `#RRGGBB` or `#AARRGGBB`.
  - `Theme`: `static Theme forEra(String era)` (an unknown era → medieval); `Map<String, String> params()` (owo template parameters); `int colour(String token)`; `Identifier texture(String token)`; `Identifier font(String token)`. `ThemeLoader` is a client resource reload listener for `themes/*.json`.
  - `CivKeys.ROYAL`: rebindable, default `J` (code in `RawKeys`), category `key.categories.civilizations`. Pressed in the world with no screen open → send `RealmOpen`.
  - `ClientRealm` (client singleton): owns a `RealmModel`; receives `RealmDelta`, `ReputationView`, `ActionResult`, `CoronationOffer`, `CoronationResult`, `BuildingToast` and `HintToast`. The first full delta opens `RoyalScreen` (Task 8). `ReputationView` opens `PreCrownScreen`. `CoronationOffer` opens `CoronationScreen`. Screens register a listener that gets the changed parts. `close()` on screen close, disconnect or dimension change sends `RealmClose`.
  - Placeholder textures: simple parchment nine-slice PNGs made with a short throwaway program outside the repository (as plan 2 makes the crown texture). Say so in the commit body.
- [ ] **Step 1: Write the failing test** `ThemeLintTest` (reads the resources as files):
  - `layoutsHaveNoLiteralColours`: no `#` followed by hex digits and no `0x` in any `owo_ui/*.xml`.
  - `layoutsHaveNoLiteralTextures`: no `textures/` path outside a `{{...}}` parameter.
  - `everyTokenIsDefined`: each `{{token}}` in the layouts exists in every theme file, and each theme file defines all the tokens listed above.
  Add the `royal.xml` frame (the ribbon tabs and the section slot) in this task, so that the test has a layout to check. Task 8 adds the other layouts.
- [ ] **Step 2: Run** `./gradlew test --tests '*ThemeLint*'`. Expected: FAIL.
- [ ] **Step 3: Implement** the theme, the loader, the key and `ClientRealm`.
- [ ] **Step 4: Write the ADR**: the theme token list, templates expanded with the theme params, one theme per era, and the default royal key `J` (not bound by vanilla; Task 9 checks it).
- [ ] **Step 5: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `feat(client): theme tokens, royal key and client realm model`.

### Task 8: Client screens and toasts

**Files:**
- Create: `client/screen/RoyalScreen.java`, `client/screen/MapComponent.java`, `client/screen/section/{RealmSection,CitizensSection,BuildSection,TreasurySection,ApprovalSection}.java`, `client/screen/PreCrownScreen.java`, `client/screen/CoronationScreen.java`, `client/toast/CivToast.java`, `owo_ui/{realm,citizens,build,treasury,approval,pre_crown,coronation}.xml`
- Modify: `owo_ui/royal.xml` (Task 7), `assets/civilizations/lang/en_us.json`
- Test: `ThemeLintTest` (covers the layouts), manual check

**Interfaces:**
- Consumes: `Theme`, `ClientRealm`, the view parts, `ChronicleText`, the request payloads, `CivKeys`.
- Produces:
  - `RoyalScreen extends BaseUIModelScreen<FlowLayout>` (owo 0.13 names: `UIComponent`, `BaseUIComponent`, `OwoUIGraphics`, `UIModel.expandTemplate(Class, String, Map)`). Each section is a template in its XML, expanded with `Theme.forEra(header.era).params()`. Ribbon tabs switch the section; the last section is kept for the session. `void show(Section s)` is public for Task 9.
  - Each section updates its own components when its part changes. It does not rebuild the screen, so scroll position and focus stay.
    - **Realm:** `MapComponent` draws `MapPart` into a `DynamicTexture` (`MapColor.getColorFromPackedId`), then the radius ring, the building outlines (sites in `accent`) and the citizen markers from `MarkersPart`. Next to it: the headline numbers, the stage (`civilizations.stage.<name>`) and the chronicle through `ChronicleText` with `building.civilizations.<name>` names.
    - **Citizens:** a target stepper for builder and farmer; trader read-only. A list of rows: name, job, mood (`civilizations.mood.<name>`, coloured `positive`, `ink`, `negative`), and a job selector (`auto`, builder, farmer, trader, idle) → `SetJobOverride`.
    - **Build:** the catalogue with cost, requirements (`have/min`) and effects; a disabled order button with the reason when it cannot be ordered; order → `BuildRequest` and close. The work queue with stage and `next/total`. The building list with upgrade and demolish buttons; demolish asks once more in the screen (`Demolish? <coins> crowns, approval −<drop>`).
    - **Treasury:** balance; the forecast (taxes, levy, wages, upkeep, net); the ledger of the last 7 days; the tax rate slider in steps of 0.05, sent when the player releases it; the stockpile with its capacity; the hint for deposit, withdrawal and exchange at the bell or the town hall ledger (`seatIsBell`).
    - **Approval:** the value with the two limits marked on a bar, the factor lines (positive in `positive`, negative in `negative`) and the event lines.
    - A status line shows the last `ActionResult` (red when not ok).
  - `PreCrownScreen`: the village name or `No village found yet`, reputation `<r>/<threshold>`, hero, and how to get more (the 3 gain events with amounts). When eligible: `Use the village bell to be crowned`.
  - `CoronationScreen`: village name, villager count, grant; confirm (seal button) → `CoronationConfirm`; cancel closes. It shows `CoronationResult` and closes on success.
  - `CivToast extends BaseOwoToast`, themed: `BuildingToast` → `<Building name> L<level> finished|upgraded|demolished`; `HintToast` → `civilizations.hint.<id>`, with the bound royal key name as `%s` for `open_screen`.
- [ ] **Step 1: Run** `./gradlew test --tests '*ThemeLint*'` after each layout is written. Expected: PASS.
- [ ] **Step 2: Implement** the screens, sections, map component and toast.
- [ ] **Step 3: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Manual check** in `runClient`: before the crowning, `J` opens the reputation screen. Get the reputation (`/civ rep set 1 100`), use the bell: the coronation screen opens; confirm. The `open_screen` hint shows. `J` opens the royal screen. Each section shows its data. Change the builder target: the citizen list updates while the screen is open. Order a house from the Build section: the screen closes and placement starts. Move the tax slider: the forecast changes after release. Leave the screen open while `/civ sim advance 1 days` runs: the ledger gets a new row with no flicker or scroll jump.
- [ ] **Step 5: Commit** `feat(client): royal screen, coronation and pre-crown screens, toasts`.

### Task 9: Screenshots for the author and the slice path check

**Files:**
- Create: `src/clientGametest/java/.../client/RoyalScreenshotsTest.java`
- Modify: `build.gradle` (enable client game tests in the plan 2 test setup), `docs/issues.md`
- Test: the client game test

**Interfaces:**
- Consumes: `RoyalScreen.show`, `ClientGameTestContext`, `TestSingleplayerContext`.
- Produces:
  - `RoyalScreenshotsTest implements FabricClientGameTest`, in this order:
    1. Make a flat singleplayer world. Place a bell and a dirt path from 2 blocks east of it. On the server thread, create the village with `Villages.discover`.
    2. `/civ rep set 1 0`, press the royal key → screenshot `pre_crown`.
    3. `/civ rep set 1 100`, use the bell → screenshot `coronation`. Confirm in the screen (this runs the real crowning flow).
    4. `/civ citizen spawn builder` twice. On the server thread, order a house next to the path with `PlacementService.confirm`.
    5. Press the royal key and take one screenshot per section: `royal_realm`, `royal_citizens`, `royal_build`, `royal_treasury`, `royal_approval`.
  - The same test checks that no vanilla default `KeyMapping` uses the royal key's default code.
- [ ] **Step 1: Write** the client game test. If the 26.2 client game test API cannot run in this project, make the screenshots by hand in `runClient` and file the cause in `docs/issues.md`.
- [ ] **Step 2: Run** `./gradlew runClientGameTest`. Expected: PASS, 7 screenshots at the path that the API reports.
- [ ] **Step 3: Manual run** of the 20-minute success path (spec section 1) in `runClient` with the royal screen instead of the commands where the screen has the action: earn reputation, crown at the bell, order the town hall, set job targets, order a house and a field, go 1,000+ blocks away, open the screen (the map shows the last tiles; upgrade says `Go closer`), return, upgrade the town hall and see the radius ring at 64 on the map.
- [ ] **Step 4: Fix** the problems that the run shows, each with a test where a test can show it. File the others in `docs/issues.md`.
- [ ] **Step 5: Commit** `test(client): screenshots of the royal screen` and, if there were fixes, `fix(ui): issues from the slice run`.
- [ ] **Step 6: Stop.** Give the screenshots to the author for the appearance review (spec 5.9). Do not start the scroll art or other polish before the author approves.
