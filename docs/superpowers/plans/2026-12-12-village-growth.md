# Village Growth Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A ruled village plans its own new buildings when its economy needs them. When food runs short, it orders a field. When beds run short, it orders a house. When the stockpile is nearly full, it orders a storehouse. It finds a valid site on its own road network, pays from the treasury, and its builders build it through the normal construction pipeline. The player can switch this off for each village and keeps a coin reserve that growth never spends.

**Choice of this feature set:** The vision (`docs/superpowers/specs/2026-12-06-civilizations-vision.md`, "Build order") puts "Village growth and relocation" first after the slice. This plan does village growth only. Reasons:
- Growth uses only parts that the slice already has: `PlacementValidator`, `ConstructionOrders.build`, the road network, building effects and the daily step. The slice spec section 9 names placement validation as the seam for "village self-growth".
- Growth makes pillar 2 ("a living society") visible every day. Relocation is a rare, expensive action.
- Relocation needs new parts (moving the centre, rebuilding at a new site, a choice for the old site, travel speed by era). It gets its own plan after this one.

**No layer design document exists yet.** The vision says that each layer gets a design document before the build. The section "Design decisions" below is that design for this plan. **The author must approve it before Task 1.** If the author changes a decision, change the plan first.

**Architecture:** The pure core decides *what* the village needs (`GrowthNeeds`, daily, deterministic) and *where* a building fits (`SiteSearch`, from a template, the road network and the village). The adapter `GrowthService` connects them: when a village has a need and its area is loaded, it picks the definition, runs the site search with the world templates and roads, and calls `ConstructionOrders.build`. From that point, the job is a normal construction job.

**Tech Stack:** Java 25, Fabric Loom 1.19.7, Minecraft 26.2 (Mojang mappings), Fabric API 0.161.1+26.2, owo-lib 0.13.1+26.2 (owo-ui, owo-config), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-06-civilizations-vision.md` (Kingdom and villages: "Villages grow by themselves"; pillars 1, 2, 5). `docs/superpowers/specs/2026-12-06-civilizations-slice-design.md` (sections 2 anti-goals, 5.2, 5.3, 5.4, 5.5, 9). Plans 1 to 6 are in `docs/superpowers/plans/`.

This is plan 7. **Plans 4, 5 and 6 must be executed first.** This plan uses the food rule from plan 6 Task 2 (`DailyStep.foodProduction` from building effects), `RealmView`, `RealmRequests` and `BuildSection` (plan 5) and the builder bodies (plan 4).

## Design decisions

1. **What to build is a need, not a building id.** `enum Need { FOOD, BEDS, STORAGE }`. The core never names a definition. The adapter maps a need to the cheapest level-1 definition whose effects give it (`foodPerDay > 0`, `beds > 0`, `storage > 0`), with the id as the tie-break. A datapack can add a new house type, and growth uses it with no code change.
2. **Priority:** FOOD, then BEDS, then STORAGE. Only one need at a time.
   - FOOD: `foodProduction <= foodConsumption` and `food < growthFoodBufferDays × foodConsumption`.
   - BEDS: free beds `< growthFreeBeds` (config, default 2).
   - STORAGE: stockpile total `≥ growthStorageFraction × capacity` (config, default 0.9).
3. **When the village may grow:** the village is RULED, `autoGrowth` is on, a non-legacy town hall exists (the first milestone is the player's), no BUILD job from growth is in the queue (one growth job at a time), and approval is at or above `strikeThreshold` (an unhappy village does not expand).
4. **Money:** growth orders only when `treasury − cost ≥ growthReserve` (config, default 50). The player's own orders ignore the reserve.
5. **Near and far.** The need is decided in the daily step, so it is the same near and far. The *site* needs the world (terrain and roads), so the order waits until the village area is loaded. A far village keeps its need and orders it when the player returns. This is a known difference from approach A: labour for a growth building starts at the order, not at the need. Record it in an ADR. The alternative (a site from cached terrain) is too large for this plan.
6. **Site rule:** the entrance touches the road network (as for the player), the footprint covers no road block, no demolition is needed, and the full `PlacementValidator.validate` list is empty. Candidates are tried from the road block nearest to the centre outward, at most `growthSiteTries` (config, default 2000) placements per attempt, so a search never causes a lag spike.
7. **Switch:** `autoGrowth` is on by default for a new crown, and off for villages in old saves (the codec default is false), so an update never surprises a player.

## Global Constraints

- Fabric, Minecraft 26.2, Java 25, Mojang mappings. Dependencies: Fabric API and owo-lib only.
- No Minecraft, Mojang or Fabric imports in `io.github.suhass3106.civilizations.sim` or `io.github.suhass3106.civilizations.ui.view` (`CoreIsolationTest`).
- All game logic runs on the logical server. The server validates every request again.
- A growth order never loads a chunk. `GrowthService` runs only when every chunk of the road scan area (`buildRadius + 8` around the centre) is loaded, checked with `getChunkNow`.
- The simulation is the authority and is deterministic. `SimulationTest.determinism` and the fast-forward equivalence tests must pass after each task.
- Balance numbers live in owo-config, not in code. A new `SimConfig` component also goes into `CivConfigModel` and `ConfigMapping`.
- A new saved field gets an optional codec field with a default.
- No code comments (CLAUDE.md). Checkstyle fails the build above `config/checkstyle/comment-baseline.txt`. Decisions go in ADRs in `docs/adr/NNNN-short-title.md` (use the next free number).
- Mod id `civilizations`. Base package `io.github.suhass3106.civilizations`. All `/civ` commands need permission level 2.
- Run Gradle with the wrapper (`./gradlew`). The JDK is set in `gradle.properties`.

## Review Focus

1. **Growth spends money that the player needs.** The reserve applies to every growth order, also when the cost changes after a datapack reload. The treasury after a growth order is never below `growthReserve`. Test in Tasks 1 and 4.
2. **Growth builds on the road or blocks the road.** A footprint that covers a road block is never chosen. The buffer of a growth site never removes road blocks (the planner already protects them; a test must show it for a growth site). Test in Tasks 3 and 4.
3. **The search causes a lag spike.** A village with a long road network and no valid site tries at most `growthSiteTries` placements in one tick, then gives up until the next attempt. Test in Tasks 3 and 4.
4. **Growth runs away.** Each new house adds beds, then growth adds citizens, then the need for food, then a field, and so on. Only one growth job at a time, the reserve and the approval rule limit it. Test in Task 1 with a 30-day run.
5. **Near and far disagree on the need.** The need is part of the state and is decided in the daily step only. Three single days equal one three-day advance. Test in Task 1.

---

## File structure

```
src/main/java/io/github/suhass3106/civilizations/
  sim/
    growth/Need.java              FOOD, BEDS, STORAGE
    growth/GrowthNeeds.java       daily need (pure)
    growth/SiteSearch.java        candidate sites from the road network (pure)
    Village.java                  autoGrowth, need, growthJobId (modify)
    DailyStep.java                calls GrowthNeeds (modify)
    SimConfig.java                growth numbers (modify)
    reputation/Crowning.java      autoGrowth on at the crown (modify)
    construction/ConstructionOrders.java  growth flag on the job (modify)
  persist/StateCodecs.java        new fields (modify)
  config/CivConfigModel.java, config/ConfigMapping.java (modify)
  growth/GrowthService.java       need → definition → site → order
  command/CivCommands.java        /civ growth (modify)
  ui/view/RealmViews.java, ui/view/RealmView.java  growth in BuildPart (modify)
  realm/RealmRequests.java        SetAutoGrowth (modify)
  network/RealmPayloads.java      SetAutoGrowth (modify)
src/client/java/.../client/screen/section/BuildSection.java  growth toggle (modify)
src/main/resources/assets/civilizations/owo_ui/build.xml     growth row (modify)
src/test/java/.../sim/growth/*Test.java
src/gametest/java/.../growth/GrowthGameTest.java
```

---

### Task 1: Core: needs, switch and growth state

**Files:**
- Create: `sim/growth/Need.java`, `sim/growth/GrowthNeeds.java`
- Modify: `sim/Village.java`, `sim/DailyStep.java`, `sim/SimConfig.java`, `sim/reputation/Crowning.java`, `persist/StateCodecs.java`, `config/CivConfigModel.java`, `config/ConfigMapping.java`
- Test: `sim/growth/GrowthNeedsTest.java`, `sim/SimulationTest.java` (add), `persist/StateCodecsTest.java` (extend), `config/CivConfigModelTest.java` (still passes)

**Interfaces:**
- Produces:
  - `Village`: `boolean autoGrowth` (default false), `Need need` (nullable), `Integer growthJobId` (nullable). All in `copy`, `equals`, `hashCode` and `StateCodecs.VILLAGE` (optional fields `auto_growth` default false, `need` absent = null, `growth_job` absent = null).
  - `SimConfig` new components with defaults: `int growthFreeBeds` = 2, `double growthStorageFraction` = 0.9, `int growthFoodBufferDays` = 3, `long growthReserve` = 50, `int growthSiteTries` = 2000.
  - `Crowning.crown` sets `autoGrowth = true`.
  - `GrowthNeeds.allowed(Village v, SimConfig c) -> boolean`: RULED, `autoGrowth`, a non-legacy `Building.TOWN_HALL` exists, `growthJobId` is null or names no job in `constructionQueue`, and `approval.value() >= strikeThreshold`.
  - `GrowthNeeds.need(Village v, SimConfig c) -> Optional<Need>`: empty when not `allowed`. Else the first of FOOD, BEDS, STORAGE whose rule (design decision 2) is true.
  - `DailyStep.run`, as the last step: when `growthJobId` names no queued job, set it to null. Then `v.need = GrowthNeeds.need(v, c).orElse(null)`.

- [ ] **Step 1: Write the failing tests** (`GrowthNeedsTest`):
  - `foodFirst`: production below consumption, food 0, and free beds 0 → FOOD.
  - `bedsWhenFed`: a food surplus, 1 free bed → BEDS.
  - `storageWhenFull`: fed, 5 free beds, stockpile at 95 % → STORAGE.
  - `nothingNeeded`: fed, 5 free beds, stockpile empty → empty.
  - `foodBufferHoldsNeedBack`: production equal to consumption, food `3 × consumption` → not FOOD.
  - `noGrowthWithoutTownHall`, `noGrowthWhenOff`, `noGrowthBelowStrikeThreshold`, `oneGrowthJobAtATime` (a queued job with id `growthJobId` → empty), `unclaimedNeverGrows`.
  - `crownTurnsGrowthOn` (in `CrowningTest`).
  - `SimulationTest.needFastForwardEquivalence`: a RULED village with a town hall and a bed shortage → 3 single days equal one 3-day advance, and `need` is BEDS.
  - `SimulationTest.growthStateIsBoundedOverThirtyDays`: advance 30 days with no adapter (no orders happen) → `need` is set, the treasury is unchanged by growth, and `growthJobId` stays null.
  - `StateCodecsTest.fullStateRoundTrips`: set the three fields. `missingOptionalFieldsUseDefaults`: `autoGrowth` false.
- [ ] **Step 2: Run** `./gradlew test`. Expected: FAIL.
- [ ] **Step 3: Implement** the interfaces.
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `feat(sim): village growth needs`.

### Task 2: Core: definition for a need, and growth orders

**Files:**
- Modify: `sim/growth/GrowthNeeds.java`, `sim/construction/ConstructionOrders.java`
- Test: `sim/growth/GrowthNeedsTest.java` (add), `sim/construction/ConstructionOrdersTest.java` (add)

**Interfaces:**
- Produces:
  - `GrowthNeeds.definitionFor(Need n, Collection<BuildingDefinition> defs) -> Optional<BuildingDefinition>`: the definitions whose level 1 effects give the need (`foodPerDay > 0`, `beds > 0`, `storage > 0`), the lowest level-1 coin cost first, then the lowest id.
  - `GrowthNeeds.affordable(Village v, LevelDefinition level, SimConfig c) -> boolean`: every cost can be paid, and `treasury − coin cost ≥ growthReserve`.
  - `ConstructionOrders.build` gets no new parameter. `GrowthService` (Task 4) sets `v.growthJobId` to the BUILD job id from the `Ordered` result and logs `<definition id> planned by the village`. Do not add a flag to `ConstructionJob`.

- [ ] **Step 1: Write the failing tests:**
  - `definitionForBedsPicksCheapestHouse`: two definitions with beds, costs 40 and 30 → the one with cost 30.
  - `definitionTieBreaksById`.
  - `noDefinitionForNeed`: no definition with storage → empty.
  - `reserveBlocksOrder`: treasury 70, cost 30, reserve 50 → false; treasury 80 → true.
  - `requirementsAreChecked` is not needed here: `ConstructionOrders.build` already rejects with `REQUIREMENTS`.
- [ ] **Step 2: Run** `./gradlew test --tests '*GrowthNeeds*'`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `feat(sim): pick a definition for a growth need`.

### Task 3: Core: site search

**Files:**
- Create: `sim/growth/SiteSearch.java`
- Test: `sim/growth/SiteSearchTest.java`

**Interfaces:**
- Consumes: `Template`, `PlacedTemplate`, `PlacementValidator.validate`, `RoadNetwork.touches`, `Pos.neighbours4`.
- Produces:
  - `record Site(Pos origin, int rotation, PlacedTemplate placed)`.
  - `SiteSearch.find(Village v, LevelDefinition level, int buffer, List<Template> rotations, Set<Pos> network, int maxTries) -> Optional<Site>`. `rotations.get(r)` is the template turned `r` quarter turns (the adapter gives all 4).
    - Road blocks in order: horizontal distance to the centre, then `x`, then `z`, then `y`.
    - For each road block `r`, each rotation `k` in `0..3`, each side `s` of `r.neighbours4()` in that method's order: the entrance is `e = s.offset(0, 1, 0)`, `origin = e − rotations.get(k).entrance()` (all three axes), `placed = rotations.get(k).at(origin)`.
    - Each candidate counts as one try. Stop with empty after `maxTries`.
    - A candidate is valid when `RoadNetwork.touches(placed.entrance(), network)`, no footprint column contains a network column, and `PlacementValidator.validate(v, level, placed.footprint(), placed.entrance(), network, buffer, false)` is empty.
    - Return the first valid candidate.

- [ ] **Step 1: Write the failing tests** (`SiteSearchTest`, with a small 3 × 3 template whose entrance is at `(1, 1, 0)`, and a straight road from the centre):
  - `findsSiteNextToRoad`: a road of 10 blocks east of the centre, radius 48 → a site; its entrance touches the road; its footprint covers no road block.
  - `nearestRoadFirst`: two possible sites at road distance 3 and 8 → the one at 3.
  - `skipsCentreAndBuildings`: an existing building beside the first road blocks → the site is past it.
  - `outsideRadiusIsRejected`: the only free road is beyond `buildRadius` → empty.
  - `triesAreCapped`: a long road with no valid site, `maxTries` 50 → empty, and a counting validator stub shows at most 50 calls. (Make the validate step a package-private seam only if the test needs it; prefer counting candidates through a test-only `Template` with a large footprint that always overlaps.)
  - `deterministic`: the same input twice → the same site.
- [ ] **Step 2: Run** `./gradlew test --tests '*SiteSearch*'`. Expected: FAIL.
- [ ] **Step 3: Implement** `SiteSearch`.
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `feat(sim): site search along the road network`.

### Task 4: Adapter: growth service

**Files:**
- Create: `growth/GrowthService.java`, `docs/adr/NNNN-growth-orders-wait-for-loaded-area.md`
- Modify: `CivilizationsMod.java`
- Test: `src/gametest/java/.../growth/GrowthGameTest.java`

**Interfaces:**
- Consumes: `GrowthNeeds.definitionFor/affordable`, `SiteSearch.find`, `civ.templates().get(id, rotation)`, `civ.roads().network(level, village)`, `ConstructionOrders.build`, `WorldTerrain`, `PlacementService.blocksOf`.
- Produces:
  - `GrowthService.tick(MinecraftServer)` on `END_SERVER_TICK`, every 200 ticks, overworld only, RULED villages in ascending id. For a village with `need != null` and `growthJobId == null`:
    1. Every chunk of the road scan area is loaded (`getChunkNow`, never load). Else skip.
    2. `definitionFor(need, civ.definitions().all())`. None → set `need = null`, log `no building gives <need>`, `markDirty()`.
    3. Not `affordable` → skip (the next daily step decides again).
    4. The four rotations of the level-1 template. A missing template → skip and log a warning once per definition.
    5. `SiteSearch.find(..., civ.config().growthSiteTries())`. Empty → set `need = null`, log `no site for <definition id>`, `markDirty()`.
    6. `ConstructionOrders.build(..., demolishConfirmed = false, ...)`. `Ordered` → `growthJobId` = the BUILD job id, `need = null`, log `<definition id> planned by the village`, `markDirty()`. `Rejected` → `need = null`, log the first problem.
  - `GrowthService.runNow(ServerLevel, Village) -> String` does steps 1 to 6 for one village and returns the result text (for the command in Task 5 and for the tests).

- [ ] **Step 1: Write the failing game tests** (`GrowthGameTest`, a RULED village with a town hall building record, a road of path blocks from the centre, the house and field templates loaded):
  - `bedShortageOrdersHouseOnRoad`: `need` BEDS, enough coins → a BUILD job for the house definition; its entrance touches the road; no road block is in its footprint or its clearing items.
  - `reserveIsKept`: treasury = cost + reserve − 1 → no job, `need` unchanged.
  - `noSiteClearsNeed`: no road (only the centre) → no job, `need` null, the chronicle ends with `no site for ...`.
  - `unloadedAreaWaits`: a village whose road scan area is partly outside the loaded test area → `tick` orders nothing, `need` unchanged.
  - `oneJobAtATime`: after one growth order, set `need` again → no second job while the first is queued.
  - `searchIsBounded`: a 300-block road with no valid site and `growthSiteTries` 50 → `runNow` returns in one call and the job queue is empty.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** `GrowthService`. Register it in `CivilizationsMod`.
- [ ] **Step 4: Write the ADR** (design decision 5): the need is decided in the daily step, near and far; the order waits for the loaded area because the site and the work items need the terrain. Labour for a growth building starts at the order. A site from cached terrain is the later fix.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(growth): villages order their own buildings`.

### Task 5: Commands

**Files:**
- Modify: `command/CivCommands.java`
- Test: `src/gametest/java/.../command/GrowthCommandsGameTest.java`

**Interfaces:**
- Produces commands under `/civ growth` (the `[village]` resolution is as in plan 2):

  | Command | Action | Reply |
  |---|---|---|
  | `on [village]` / `off [village]` | set `autoGrowth`, `markDirty()` | `growth on` / `growth off` |
  | `status [village]` | read only | `growth <on\|off>, need <need\|none>, job <#id\|none>, reserve <n>` |
  | `now [village]` | `GrowthNeeds.need` for the current state, then `GrowthService.runNow` | the result text of `runNow`, or `nothing needed` |

- [ ] **Step 1: Write the failing game tests:** `onOffToggles`, `statusShowsNeed`, `nowOrdersWhenNeeded`, `nowWithoutNeedSaysNothingNeeded`, `unclaimedVillageIsRefused` (red reply, return 0).
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the commands.
- [ ] **Step 4: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat(command): /civ growth on, off, status, now`.

### Task 6: Royal screen: growth switch and status

**Files:**
- Modify: `ui/view/RealmView.java`, `ui/view/RealmViews.java`, `network/RealmPayloads.java`, `realm/RealmRequests.java`, `src/client/java/.../client/screen/section/BuildSection.java`, `src/main/resources/assets/civilizations/owo_ui/build.xml`, `assets/civilizations/lang/en_us.json`
- Test: `ui/view/RealmViewsTest.java` (add), `src/gametest/java/.../realm/RequestsGameTest.java` (add)

**Interfaces:**
- Produces:
  - `BuildPart` gets `GrowthRow growth`: `record GrowthRow(boolean on, Optional<Need> need, Optional<Integer> jobId, long reserve)`. `ViewDiff` sends `BuildPart` when the row changes.
  - C2S `SetAutoGrowth(boolean on)`. `RealmRequests`: village from `ruledBy` (never from the client), set `autoGrowth`, `markDirty()`, `ActionResult` `civilizations.growth.on|off`.
  - `BuildSection`: one row above the work queue: a switch (`growth on` / `growth off`) and a line `Needs: <need>` or `Needs: nothing`. The job planned by the village shows in the work queue with the label `planned by the village`. Colours, textures and fonts come only from theme tokens.

- [ ] **Step 1: Write the failing tests:**
  - `RealmViewsTest.growthRowShowsNeed`; `growthRowChangeIsADelta`; `buildingTheViewChangesNothing` still passes.
  - `RequestsGameTest.setAutoGrowthUsesRuledVillage`: a player who rules village 1 sends `SetAutoGrowth(false)` → village 1 off; another village unchanged.
  - `RequestsGameTest.nonRulerIsRefused`.
- [ ] **Step 2: Run** `./gradlew test runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the view row, the payload, the request and the section row.
- [ ] **Step 4: Manual check** in `runClient`: open the royal screen, Build section. The switch changes the state, and `/civ growth status` agrees.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(ui): growth switch and need in the Build section`.

### Task 7: Hint and slice growth path check

**Files:**
- Modify: `ui/view/Hints.java`, `assets/civilizations/lang/en_us.json`, `docs/issues.md`, `docs/state-of-the-mod.md`
- Test: `ui/view/HintsTest.java` (add)

**Interfaces:**
- Produces: a new hint `growth` after `upgrade_town_hall` in `Hints.next`: the rule is true when the village has `autoGrowth` on and the first growth job exists (`growthJobId != null`). Text: `Your village now plans its own houses and fields. Switch this off in the Build section.`

- [ ] **Step 1: Write the failing test** `HintsTest.growthHintAfterFirstGrowthJob`.
- [ ] **Step 2: Implement** the hint. Run `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 3: Manual run** in `runClient`, new world:
  1. Crown a village, build the town hall (`/civ build finish`). `/civ treasury add 1000`.
  2. `/civ citizen spawn builder` three times, so that free beds run short. `/civ sim advance 1 days`. `/civ growth status` shows `need BEDS`. Within 10 seconds a house job appears at a road, and the hint shows.
  3. Stand near the site. The builders build it. No road block is removed.
  4. `/civ growth off`. `/civ sim advance 3 days`. No new growth job.
  5. Turn it on, set the treasury to just above the reserve. No order happens until the treasury allows it.
  6. Walk 1,000+ blocks away and advance 3 days. Return. A growth job is ordered within 10 seconds of the return, not while away.
  7. Watch the debug screen during step 6. No tick spike from the site search.
- [ ] **Step 4: Fix** the problems that the run shows, each with a test where a test can show it. File the others in `docs/issues.md`. Update `docs/state-of-the-mod.md` with plan 7.
- [ ] **Step 5: Commit** `feat(ui): growth hint` and, only if there were fixes, `fix(growth): issues from the growth run`.
