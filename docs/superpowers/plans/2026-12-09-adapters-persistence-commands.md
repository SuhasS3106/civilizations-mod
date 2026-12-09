# Minecraft Adapters, Persistence and /civ Commands Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Connect the simulation core to a running Minecraft world. The village state must save with the world, follow the world clock, load balance numbers from config and building definitions from datapacks, find villages, count reputation, move coins in and out at the bell, and obey the `/civ` debug commands.

**Architecture:** The core in `sim/` stays free of Minecraft imports. This plan adds four pure-Java helpers to the core (`SimClock`, `Villages`, `DebugActions`, restore factories) and tests them with JUnit. All Minecraft code is in thin adapter packages next to `sim/`. One object per server, `CivServer`, holds the state, the config, the simulation, the clock and the building definitions. A server tick handler drives the simulation from the overworld clock.

**Tech Stack:** Java 25, Fabric Loom 1.19.7, Minecraft 26.2 (Mojang mappings), Fabric API 0.161.1+26.2 (command-api-v2, lifecycle-events-v1, entity-events-v1, events-interaction-v0, resource-loader-v1, gametest-api-v1), owo-lib 0.13.1+26.2 (owo-config), DFU codecs, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-06-civilizations-slice-design.md` (sections 5.1, 5.2, 5.3, 5.5, 5.6, 5.8, 5.10, 5.11). Plan 1: `docs/superpowers/plans/2026-12-07-sim-core.md`.

This is plan 2 of 5. Plan 3 does the world executor (block changes), templates and the placement preview. Plan 4 does the citizen entities. Plan 5 does the royal screen and the coronation screen.

**Out of scope here (by decision):**
- The open items in `docs/issues.md` (reputation decay timing, nitwit trader override, stockpile capacity at crowning, data-driven food, wider equivalence tests). The author deferred them. Do not fix them in this plan.
- Crowning at the bell with a confirmation screen (plan 5). In this plan, only `/civ crown` crowns a player.
- The approval event for a defended raid (plan 4, with raids on citizens).
- Citizen bodies (plan 4). `crown` and `citizen spawn` make citizen records only. The vanilla villagers stay as they are.

## Global Constraints

- Fabric, Minecraft 26.2, Java 25, Mojang mappings. Dependencies: Fabric API and owo-lib only.
- No Minecraft, Mojang or Fabric imports in `io.github.suhass3106.civilizations.sim` (`CoreIsolationTest` enforces this). DFU (`com.mojang.serialization`) is a Mojang import: codecs go in `persist/`, not in `sim/`.
- All game logic runs on the logical server. Never read or change the state from the client thread.
- Never use raw OpenGL. This plan has no client rendering. The debug overlay uses server-side particles.
- Balance numbers live in owo-config (`config/civilizations.json5`), not in code.
- No code comments (CLAUDE.md). Checkstyle fails the build above `config/checkstyle/comment-baseline.txt` (`0`).
- Mod id `civilizations`. Base package `io.github.suhass3106.civilizations`.
- `/civ` commands need permission level 2: `Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)`.
- Time source: `server.overworld().getOverworldClockTime()`. In 26.2, sleeping and `/time` move this clock. The daily step runs at each multiple of 24000 that sim time crosses.
- Coin item id: `civilizations:crown`.
- Run Gradle with the wrapper. The JDK is set in `gradle.properties`. Do not use the system Java 21.

## Review Focus

1. **The world clock goes back** (`/time set 0` after day 10): sim time must not go back, days must not run twice, and the simulation must not freeze until the clock catches up. Test in Task 1.
2. **The player sleeps through the night:** the daily step runs exactly once for each dawn that passes. Test in Task 4.
3. **An old save without a newer field** (for example no `backlog`, no `clock`): it loads with defaults and does not lose the villages. Test in Task 2.
4. **A command names a village id that does not exist, or no village is near:** the player gets a red message. No stack trace, no state change. Test in Task 8.
5. **Withdrawing at the bell with a small balance or a full inventory:** the player gets at most the balance, coins that do not fit drop at the player's feet, and the treasury goes down by exactly the coins given. Test in Task 7.

---

## File structure

```
src/main/java/io/github/suhass3106/civilizations/
  CivilizationsMod.java          registers everything (modify)
  sim/
    SimClock.java                world clock → monotonic sim time, pause, advance
    Villages.java                find, discover and resolve villages
    debug/DebugActions.java      state changes for /civ commands
    Approval.java, Stockpile.java, construction/ConstructionJob.java  (restore factories)
    Simulation.java              labour multiplier, finishJob (modify)
    reputation/Reputation.java   apply by amount (modify)
  persist/
    StateCodecs.java             codecs for CivWorldState and every part of it
    DefinitionCodecs.java        codecs for BuildingDefinition, Cost, Requirement, Effects
  config/
    CivConfigModel.java          owo-config model (generates CivConfig)
  world/
    CivSavedData.java            SavedData: state + clock
    CivServer.java               per-server holder
    TimeDriver.java              server tick → Simulation.advance
  data/
    BuildingDefinitions.java     datapack reload listener for civ_building/*.json
  village/
    ReputationListeners.java     Fabric events → reputation
    ReputationRules.java         pure rules (surface kill)
    HeroWatcher.java             Hero of the Village → heroes
  mixin/
    AbstractVillagerMixin.java   trade hook
  economy/
    CivItems.java                coin item
    SeatAction.java              pure rule: what a bell use does
    BellInteraction.java         UseBlockCallback on the bell
  command/
    CivCommands.java             brigadier tree
    DebugOverlay.java            particles + action bar
src/main/resources/
  civilizations.mixins.json
  data/civilizations/civ_building/{town_hall,house,wheat_field,storehouse}.json
  assets/civilizations/{items/crown.json, models/item/crown.json, textures/item/crown.png, lang/en_us.json}
src/test/java/io/github/suhass3106/civilizations/   one test class per tested main class
src/gametest/java/io/github/suhass3106/civilizations/  Fabric game tests (Task 4)
```

---

### Task 1: Core additions: clock, restore factories, labour multiplier, village lookup, debug actions

**Files:**
- Create: `sim/SimClock.java`, `sim/Villages.java`, `sim/debug/DebugActions.java`
- Modify: `sim/Approval.java`, `sim/construction/Stockpile.java`, `sim/construction/ConstructionJob.java`, `sim/Simulation.java`, `sim/reputation/Reputation.java`, `sim/reputation/ReputationEvent.java`, callers and tests of `Reputation.apply`
- Test: `sim/SimClockTest.java`, `sim/VillagesTest.java`, `sim/debug/DebugActionsTest.java`, `sim/SimulationTest.java` (add), `sim/construction/RestoreTest.java`

**Interfaces:**
- Produces:
  - `final class SimClock`: `SimClock()` (not started), `SimClock(long offset, long lastWorld, boolean started, boolean paused)`, getters `offset()`, `lastWorld()`, `started()`, `paused()`. `long simTime(long world)`: on the first call set `lastWorld = world`, `started = true`. Then `delta = world − lastWorld`; if `delta < 0` or `paused`, do `offset −= delta`; set `lastWorld = world`; return `world + offset`. `void advance(long ticks)` (`ticks ≥ 0`, else `IllegalArgumentException`): `offset += ticks`. `void pause()`, `void resume()`. Value `equals`.
  - `Approval.restore(double value, Map<String, Double> factors, Map<String, Approval.Event> events) -> Approval`; `Map<String, Approval.Event> events()` (copy).
  - `Stockpile.restore(long capacity, Map<String, Long> counts) -> Stockpile` (no capacity check: it restores what was saved).
  - `ConstructionJob.restore(int id, Type type, Building target, Effects effects, List<WorkItem> items, double labour, int nextIndex) -> ConstructionJob`; `double labour()`.
  - `Simulation.setLabourMultiplier(double m)` (`m > 0`, default `1.0`); continuous-step labour is multiplied by it. `boolean finishJob(Village v, int jobId)`: finds the job in `constructionQueue`, adds all of its remaining items to `backlog`, removes it from the queue and completes it as a normal finish does. Returns false if no job has that id.
  - `Reputation.apply(Village v, PlayerRef p, int amount)` replaces the `ReputationEvent` overload. `ReputationEvent` keeps its constants but loses `amount()` (amounts move to config in Task 3).
  - `final class Villages`: `Optional<Village> byId(CivWorldState s, int id)`; `Optional<Village> nearest(CivWorldState s, Pos p)` (horizontal distance, ties → lowest id); `Optional<Village> containing(CivWorldState s, Pos p, int unclaimedRadius)` (RULED: distance ≤ `buildRadius`; UNCLAIMED: distance ≤ `unclaimedRadius`; several → nearest centre); `Optional<Village> ruledBy(CivWorldState s, PlayerRef p)`; `Village discover(CivWorldState s, Pos bell, long seed)` (returns the village whose centre is `bell` if it exists; else adds a new one with id = max id + 1 and name `"Village " + id`).
  - `final class DebugActions`: `setReputation(Village, PlayerRef, int)`, `addReputation(Village, PlayerRef, int)`, `Kingdom crown(CivWorldState, Village, PlayerRef, List<Citizen> converted, SimConfig)` (raises the player's reputation to at least `reputationThreshold`, then calls `Crowning.crown`; an `IllegalStateException` passes through unchanged), `addTreasury(Village, long)` (`< 0` → `IllegalArgumentException`), `Citizen spawnCitizen(Village, Job jobOrNull, NameGenerator)` (adult, id from `newId()`, `jobOverride = job`, then `JobAssigner.assign`), `setApproval(Village, double)`.

- [ ] **Step 1: Write the failing tests:**
  - `SimClockTest.firstReadingStartsAtWorldTime`: `simTime(500)` → 500.
  - `SimClockTest.clockGoingBackNeverMovesSimTimeBack`: `simTime(240000)`, `simTime(0)` → 240000; `simTime(100)` → 240100.
  - `SimClockTest.pauseHoldsSimTime`: `simTime(0)`, `pause()`, `simTime(5000)` → 0; `resume()`, `simTime(5020)` → 20.
  - `SimClockTest.advanceAddsTicks`: `simTime(0)`, `advance(72000)`, `simTime(0)` → 72000; `advance(-1)` throws.
  - `RestoreTest.jobRestoresProgress`: a job with 3 items after `addLabour(1.5)`, then `restore(...)` with its values → `equals` the original.
  - `SimulationTest.labourMultiplierScalesWork`: two equal states with a builder and a 10-item job; one with multiplier 2. After 100 ticks the multiplied job's `nextIndex()` is about twice the other's (±1).
  - `SimulationTest.finishJobCompletesAnyQueuedJob`: 2 queued jobs; `finishJob(v, secondId)` → true, building registered, its items in `backlog`, first job untouched; `finishJob(v, 999)` → false.
  - `VillagesTest.discoverIsIdempotent`, `nearestPicksClosest`, `containingUsesBuildRadiusWhenRuled`, `ruledByFindsTheRulersVillage`.
  - `DebugActionsTest.crownWorksWithoutReputation`, `crownTwiceThrows`, `negativeTreasuryAddThrows`, `spawnedCitizenKeepsItsJob`.
- [ ] **Step 2: Run** `./gradlew test`. Expected: FAIL (types missing).
- [ ] **Step 3: Implement** the interfaces above. Update all callers and tests of `Reputation.apply` to pass an int.
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL, all tests pass.
- [ ] **Step 5: Commit** `feat(sim): clock, restore factories, village lookup, debug actions`.

### Task 2: State codecs

**Files:**
- Create: `persist/StateCodecs.java`
- Test: `persist/StateCodecsTest.java`

**Interfaces:**
- Consumes: Task 1 restore factories.
- Produces: `public static final Codec<CivWorldState> STATE` and `Codec<SimClock> CLOCK` in `StateCodecs`, plus the part codecs (`POS`, `PLAYER`, `CITIZEN`, `BUILDING`, `WORK_ITEM`, `JOB`, `APPROVAL`, `STOCKPILE`, `VILLAGE`, `KINGDOM`). `Effects` uses `DefinitionCodecs.EFFECTS` (Task 5 owns that file; create `DefinitionCodecs` here with only `EFFECTS` in it).
- Format decisions:
  - `Pos` is an int list `[x, y, z]`. `PlayerRef` is a UUID string. Enums are their lower-case names.
  - Maps with non-string keys (reputation, `jobTargets`, `buildingEffects`) are lists of `{key, value}` objects.
  - Every field after `schemaVersion` uses `optionalFieldOf` with the default of a new object. An older save then loads.
  - `STATE` returns `DataResult.error` when `schemaVersion > CivWorldState.SCHEMA_VERSION`.
  - `Effects` field names are snake_case and all optional: `beds`, `job_slots`, `food_per_day`, `build_radius`, `seat_of_government`, `storage`.
  - `WorkItem.expectedBlock` is optional (null when absent).

- [ ] **Step 1: Write the failing tests:**
  - `fullStateRoundTrips`: build a state with one kingdom and one RULED village in which every field is set: reputation, heroes, approval with a factor and an event, treasury, food, stockpile with counts, a child, a nitwit, a striking citizen, a job override, a home, job targets, a legacy building, a queued job with progress, a backlog item, building effects, a chronicle with 3 entries. Encode with `JsonOps.INSTANCE`, decode, assert `equals`. Do the same with `NbtOps.INSTANCE`.
  - `missingOptionalFieldsUseDefaults`: decode `{"schemaVersion":1,"villages":[{"id":1,"name":"A","centre":[0,64,0],"seed":7}]}` → one UNCLAIMED village with an empty backlog and a `nextId` of 1.
  - `newerSchemaIsRejected`: `schemaVersion` 2 → `result().isEmpty()`.
  - `clockRoundTrips`.
- [ ] **Step 2: Run** `./gradlew test --tests '*StateCodecs*'`. Expected: FAIL.
- [ ] **Step 3: Implement** `StateCodecs` with `RecordCodecBuilder`. A mutable class (Village, Citizen, Kingdom) needs a small private record or a `Codec.of(encoder, decoder)` pair. Pick one per class and keep it the same for all.
- [ ] **Step 4: Run** the same command. Expected: PASS. If `NbtOps` needs a bootstrapped game in JUnit, remove only the NBT half of the test and move it to the game test in Task 4.
- [ ] **Step 5: Commit** `feat(persist): codecs for the world state`.

### Task 3: Config

**Files:**
- Modify: `build.gradle` (add `annotationProcessor "io.wispforest:owo-lib:${project.owo_version}"`)
- Create: `config/CivConfigModel.java`
- Test: `config/CivConfigModelTest.java`

**Interfaces:**
- Produces:
  - `@Config(name = "civilizations", wrapperName = "CivConfig") public class CivConfigModel` with one public field for each `SimConfig` component. The default of each field is the value in `SimConfig.defaults()`. Approval weights are a `@Nest` class. Add the reputation amounts as a `@Nest` class `reputation` with `trade 2`, `golemRepair 5`, `surfaceMobKill 3`, `hurtVillager -10`, `killVillager -50`, `killGolem -30`, `takeFromContainer -5`. Add `discoveryRadius 32` (blocks from a bell in which an event counts for an unclaimed village) and `withdrawStack 64`.
  - `SimConfig toSimConfig()` on the model. `int reputationAmount(ReputationEvent e)` on the model.
  - The generated `CivConfig` is created once in `CivilizationsMod`: `public static final CivConfig CONFIG = CivConfig.createAndLoad();`.

- [ ] **Step 1: Write the failing tests:**
  - `defaultsMatchSimConfigDefaults`: `new CivConfigModel().toSimConfig()` equals `SimConfig.defaults()`.
  - `reputationAmountsMatchSpecStart`: `TRADE` → 2, `KILL_VILLAGER` → -50.
- [ ] **Step 2: Run** `./gradlew test --tests '*CivConfigModel*'`. Expected: FAIL.
- [ ] **Step 3: Implement** the model and add the annotation processor. Run `./gradlew compileJava` and check that `CivConfig` is generated.
- [ ] **Step 4: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `feat(config): balance numbers in owo-config`.

### Task 4: Saved data, server holder, time driver and game tests

**Files:**
- Create: `world/CivSavedData.java`, `world/CivServer.java`, `world/TimeDriver.java`
- Modify: `CivilizationsMod.java`, `build.gradle` (game test source set), `fabric.mod.json` (game test entrypoint if Fabric needs one)
- Test: `src/gametest/java/.../world/TimeDriverGameTest.java`

**Interfaces:**
- Consumes: `StateCodecs.STATE`, `StateCodecs.CLOCK`, `CivilizationsMod.CONFIG`, `Simulation`, `SimClock`.
- Produces:
  - `CivSavedData extends SavedData` with `CivWorldState state()` and `SimClock clock()`. `static final SavedDataType<CivSavedData> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("civilizations", "state"), CivSavedData::new, CODEC, null)`. Use `null` for `DataFixTypes` unless 26.2 refuses it. In that case, pick the closest neutral value and record it in an ADR.
  - `final class CivServer`: `static CivServer get(MinecraftServer)`; `CivWorldState state()`; `SimClock clock()`; `SimConfig config()`; `Simulation simulation()`; `Set<UUID> overlayPlayers()` (runtime only); `void markDirty()`. Create it on `ServerLifecycleEvents.SERVER_STARTED` from `server.getDataStorage().computeIfAbsent(CivSavedData.TYPE)`. Drop it on `SERVER_STOPPED`.
  - `TimeDriver.tick(MinecraftServer)` on `ServerTickEvents.END_SERVER_TICK`: `long t = clock.simTime(server.overworld().getOverworldClockTime()); simulation.advance(state, t); markDirty()` when `state.lastTick` changed.
- Game test setup: follow the Fabric documentation for game tests on 26.2 (`fabric-gametest-api-v1`, a `gametest` source set, Loom's `fabricApi.configureTests`). Add `./gradlew runGameTest` and make `./gradlew check` not depend on it. Game tests need a running server.

- [ ] **Step 1: Set up** the game test source set. Add one empty test that passes. Run `./gradlew runGameTest`. Expected: 1 test passed.
- [ ] **Step 2: Write the failing game tests:**
  - `dawnRunsDailyStepOnce`: put a RULED village with 2 builders and tax rate 1.0 into `CivServer.state()`. Move the overworld clock forward by 24000 ticks with `server.clockManager().addTicks(<overworld clock holder>, 24000)` and wait 2 ticks. The treasury went up by `Taxes.daily` once.
  - `sleepSkipCountsEachDawnOnce`: move the clock forward by 3 × 24000 in one call. Exactly 3 daily steps ran (treasury up by 3 × taxes, wages 0).
  - `stateSurvivesSaveAndLoad`: encode `CivSavedData` to NBT with its `TYPE.codec()`, decode it, assert `state().equals(...)`. This also covers NBT if Task 2 moved it here.
- [ ] **Step 3: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 4: Implement** `CivSavedData`, `CivServer`, `TimeDriver` and register them in `CivilizationsMod`.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: both pass.
- [ ] **Step 6: Manual check:** `./gradlew runClient`, make a world, `/time set 1000`, save and quit, reopen. No errors in the log, and `run/saves/<world>/data/civilizations_state.dat` exists (or the path that 26.2 uses).
- [ ] **Step 7: Commit** `feat(world): saved state, server holder, clock-driven simulation`.

### Task 5: Building definitions from datapacks

**Files:**
- Modify: `persist/DefinitionCodecs.java`
- Create: `data/BuildingDefinitions.java`, `src/main/resources/data/civilizations/civ_building/{town_hall,house,wheat_field,storehouse}.json`
- Modify: `world/CivServer.java` (add `BuildingDefinitions definitions()`), `CivilizationsMod.java`
- Test: `persist/DefinitionCodecsTest.java`

**Interfaces:**
- Produces:
  - `DefinitionCodecs.COST`: dispatch on `"type"`. `"civilizations:coins"` → `CoinsCost` with `amount` (long ≥ 0). Choose the key with an exhaustive `switch` over the sealed `Cost`.
  - `DefinitionCodecs.REQUIREMENT`: dispatch on `"type"`. `"civilizations:building_count"` → `BuildingCountRequirement` with `building`, `min`.
  - `DefinitionCodecs.LEVEL` (`template`, `cost` default `[]`, `requires` default `[]`, `effects` default `Effects.NONE`) and `DefinitionCodecs.BUILDING` (`id`, `category`, `levels` non-empty, `buffer` default 0). The JSON format is spec section 5.3.
  - `final class BuildingDefinitions`: `Optional<BuildingDefinition> get(String id)`, `Collection<BuildingDefinition> all()`. It is a `SimpleJsonResourceReloadListener` over `FileToIdConverter.json("civ_building")` and is registered with `ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(...)`. A bad file logs one error with the file id and is skipped. Other files still load.
- Data values (starting values, `buffer` from the spec for the town hall and 2 for the others):

  | id | category | level cost | requires | effects | buffer |
  |---|---|---|---|---|---|
  | `civilizations:town_hall` | civic | L1 60, L2 120 | L2: 2 × `civilizations:house` | L1 `build_radius 48, seat_of_government true`; L2 `build_radius 64, seat_of_government true` | 3 |
  | `civilizations:house` | housing | 30 | — | `beds 3` | 2 |
  | `civilizations:wheat_field` | food | 15 | — | `job_slots 2, food_per_day 12` | 2 |
  | `civilizations:storehouse` | storage | 40 | — | `storage 512` | 2 |

  Templates: `civilizations:<name>/level_1` (and `town_hall/level_2`). The `.nbt` files come in plan 3.

- [ ] **Step 1: Write the failing tests:**
  - `townHallJsonMatchesSpec`: read `/data/civilizations/civ_building/town_hall.json` from the classpath with Gson, decode with `BUILDING` → level 1 `CoinsCost(60)`, radius 48; level 2 `CoinsCost(120)`, `BuildingCountRequirement("civilizations:house", 2)`, radius 64; buffer 3.
  - `allSliceDefinitionsDecode`: the 4 files decode with no error.
  - `unknownCostTypeFails`: `{"type":"civilizations:gold","amount":1}` → error.
  - `costRoundTrips`.
- [ ] **Step 2: Run** `./gradlew test --tests '*DefinitionCodecs*'`. Expected: FAIL.
- [ ] **Step 3: Implement** the codecs, the 4 JSON files and `BuildingDefinitions`. Connect it to `CivServer.definitions()`.
- [ ] **Step 4: Run** `./gradlew build runGameTest`. Expected: pass. Then `./gradlew runClient`, open a world and run `/reload`. The log shows `Loaded 4 building definitions` and no errors.
- [ ] **Step 5: Commit** `feat(data): building definitions from datapacks`.

### Task 6: Village discovery and reputation listeners

**Files:**
- Create: `village/ReputationRules.java`, `village/ReputationListeners.java`, `village/HeroWatcher.java`, `mixin/AbstractVillagerMixin.java`, `src/main/resources/civilizations.mixins.json`
- Modify: `fabric.mod.json` (`"mixins": ["civilizations.mixins.json"]`), `CivilizationsMod.java`
- Test: `village/ReputationRulesTest.java`, `src/gametest/java/.../village/ReputationGameTest.java`

**Interfaces:**
- Consumes: `Villages.discover`, `Villages.containing`, `Reputation.apply(Village, PlayerRef, int)`, `CivConfigModel.reputationAmount`, `discoveryRadius`.
- Produces:
  - `ReputationRules.isSurface(int y, int surfaceY) -> boolean`: `y >= surfaceY − 3`. `surfaceY` is the `MOTION_BLOCKING_NO_LEAVES` heightmap at the mob's x, z.
  - `ReputationListeners.record(ServerLevel level, ServerPlayer player, BlockPos where, ReputationEvent e)`: only in the overworld. First use `Villages.containing(state, pos, discoveryRadius)`. If no village is found, find the nearest bell with `PoiManager` (`PoiTypes.MEETING`) within `discoveryRadius` and `Villages.discover` it, using seed = `level.getSeed() ^ bellPos.asLong()`. If there is no bell, do nothing. Then call `Reputation.apply` with the configured amount and `markDirty()`.
  - Event sources:

    | Event | Hook |
    |---|---|
    | `TRADE` | `AbstractVillagerMixin` at the head of `notifyTrade(MerchantOffer)`: `getTradingPlayer()` is a `ServerPlayer` |
    | `GOLEM_REPAIR` | `UseEntityCallback`: server side, iron ingot in hand, target `IronGolem` with health < max health |
    | `SURFACE_MOB_KILL` | `ServerLivingEntityEvents.AFTER_DEATH`: a player killed it, the entity is an `Enemy`, and `isSurface` is true |
    | `HURT_VILLAGER` | `ServerLivingEntityEvents.AFTER_DAMAGE`: a player hurt a `Villager` that did not die |
    | `KILL_VILLAGER`, `KILL_GOLEM` | `AFTER_DEATH`: a player killed a `Villager` or an `IronGolem` |
    | `TAKE_FROM_CONTAINER` | on container menu close: the player opened a block container in a village area, and the container holds fewer items than when it opened. Record the count at open with `UseBlockCallback`. Find the close hook in 26.2 (a mixin on the server player's close-container method is acceptable). Apply once for each close, not for each item. |
  - `HeroWatcher.tick(MinecraftServer)` every 100 ticks: each overworld player with `MobEffects.HERO_OF_THE_VILLAGE` inside a village area (`containing`) is added to `village.heroes`.

- [ ] **Step 1: Write the failing unit test** `ReputationRulesTest.surfaceIsWithinThreeBlocks`: `isSurface(64, 64)` true, `isSurface(61, 64)` true, `isSurface(60, 64)` false.
- [ ] **Step 2: Write the failing game test** `surfaceKillNearBellGivesReputation`: place a bell, wait until its POI exists, spawn a zombie at the surface next to it, kill it with `helper.makeMockPlayer(...)` as the attacker. Expected: one village is discovered with that bell as its centre, and the mock player's reputation is 3.
- [ ] **Step 3: Run** `./gradlew test --tests '*ReputationRules*'` and `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 4: Implement** the rules, listeners, mixin and watcher.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(village): discovery and reputation listeners`.

### Task 7: Coins and the seat of government

**Files:**
- Create: `economy/CivItems.java`, `economy/SeatAction.java`, `economy/BellInteraction.java`, `assets/civilizations/items/crown.json`, `assets/civilizations/models/item/crown.json`, `assets/civilizations/textures/item/crown.png`, `assets/civilizations/lang/en_us.json`
- Modify: `CivilizationsMod.java`
- Test: `economy/SeatActionTest.java`, `src/gametest/java/.../economy/BellGameTest.java`

**Interfaces:**
- Produces:
  - `CivItems.CROWN`: the item `civilizations:crown`, stack size 64. Register it with the 26.2 item registration pattern (`Item.Properties().setId(ResourceKey)`). Add it to the ingredients creative tab. Lang: `"item.civilizations.crown": "Crown"`.
  - `enum SeatAction { DEPOSIT, EXCHANGE, WITHDRAW, NONE }` with `static SeatAction of(boolean sneaking, boolean holdsCrowns, boolean holdsEmeralds, boolean mainHandEmpty)`: crowns → `DEPOSIT`; emeralds → `EXCHANGE`; sneaking and empty main hand → `WITHDRAW`; otherwise `NONE`.
  - `static long SeatAction.withdrawAmount(long balance, int stack)` = `min(balance, stack)`.
  - `BellInteraction` (`UseBlockCallback`, server side, main hand only): the block is a bell at the `centre` of a RULED village and the player rules that village (`Villages.ruledBy`). Then:
    - `DEPOSIT` takes the whole held stack into the treasury.
    - `EXCHANGE` takes the whole emerald stack and calls `treasury.exchangeEmeralds`.
    - `WITHDRAW` takes `withdrawAmount(balance, withdrawStack)` coins from the treasury and gives that many crowns. Crowns that do not fit drop at the player's feet.
    - Each action shows the new balance on the action bar and returns `InteractionResult.SUCCESS`.
    - `NONE`, a non-ruler or any other bell → `InteractionResult.PASS`, so the vanilla bell rings.
  - The texture is a 16×16 gold coin PNG. It is binary, so make it with a short throwaway program outside the repository, and say so in the commit body.

- [ ] **Step 1: Write the failing unit tests:**
  - `SeatActionTest.crownsDepositEvenWhenSneaking`, `emeraldsExchange`, `sneakEmptyHandWithdraws`, `otherwiseNone`.
  - `SeatActionTest.withdrawNeverExceedsBalance`: `withdrawAmount(10, 64)` → 10; `withdrawAmount(500, 64)` → 64; `withdrawAmount(0, 64)` → 0.
- [ ] **Step 2: Write the failing game test** `withdrawWithFullInventoryDropsTheRest`: a RULED village ruled by a mock player with treasury 100, and the mock player's inventory full except one slot that holds 60 crowns. Sneak-use the bell with an empty main hand. Expected: treasury 36, the player holds 64 crowns in total, and 60 crowns are on the ground near the player.
- [ ] **Step 3: Run** the tests. Expected: FAIL.
- [ ] **Step 4: Implement** the item, assets, `SeatAction` and `BellInteraction`.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(economy): crown coin and bell deposit, exchange, withdraw`.

### Task 8: /civ commands and the debug overlay

**Files:**
- Create: `command/CivCommands.java`, `command/DebugOverlay.java`, `village/VillagerConversion.java`
- Modify: `CivilizationsMod.java`
- Test: `src/gametest/java/.../command/CivCommandsGameTest.java`

**Interfaces:**
- Consumes: `CivServer`, `Villages`, `DebugActions`, `Simulation.finishJob`, `Simulation.setLabourMultiplier`, `SimClock.advance/pause/resume`.
- Produces:
  - `VillagerConversion.records(ServerLevel, Village, SimConfig, int radius) -> List<Citizen>`: one record for each living `Villager` within `radius` of the centre, in ascending entity id order. `child = isBaby()`; `nitwit` = the profession is nitwit; the job is `TRADER` when the profession is not none and not nitwit, else `IDLE`; the name comes from `NameGenerator(village.seed)`; the ids start at `village.nextId`. The villager entities are not changed (plan 4).
  - Village resolution for every `[village]` argument (`IntegerArgumentType.integer(1)`, suggestions = all village ids): the given id → `byId`; with no id → `ruledBy(player)`, then `nearest(source position)`. If none is found, send a red message (`no village with id N` or `no village nearby`) and return 0.
  - The command tree (`CommandRegistrationCallback`, root `civ`, `.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))`):

    | Command | Action | Reply |
    |---|---|---|
    | `rep set <village> <value>` | `DebugActions.setReputation` for the source player | `reputation in <name>: <value>` |
    | `rep add <village> <value>` | `addReputation` | same |
    | `crown [village]` | `DebugActions.crown` with `VillagerConversion.records(level, v, config, discoveryRadius)` | `crowned ruler of <name> (<n> citizens)`; an `IllegalStateException` message in red |
    | `treasury add <amount>` (`long ≥ 1`), `[village]` | `addTreasury` | `treasury: <balance>` |
    | `sim advance <n> days\|ticks` (`n ≥ 1`) | `clock.advance(n × 24000 or n)`, then one `TimeDriver.tick` | `sim time: <t>` |
    | `sim pause` / `sim resume` | `clock.pause()` / `clock.resume()` | `simulation paused` / `resumed` |
    | `build finish [job]` (`job` int, default = first job in the queue of the resolved village) | `simulation.finishJob` | `finished job <id>`, or red `no such job` |
    | `build speed <multiplier>` (`double > 0`, max 100) | `setLabourMultiplier` (runtime, not saved) | `builder labour × <m>` |
    | `citizen spawn [job]` (`builder\|farmer\|trader\|idle`) | `spawnCitizen` in the resolved village | `<name> joined <village>` |
    | `approval set <value>` (`double 0–100`) | `setApproval` | `approval: <value>` |
    | `debug village` | toggles the source player in `CivServer.overlayPlayers()` | `village overlay on` / `off` |

    Every command that changes state calls `markDirty()`.
  - `DebugOverlay.tick(MinecraftServer)` every 10 ticks, for each player in `overlayPlayers()`, for the village from `nearest(player position)`. It sends particles to that player only (`ServerLevel.sendParticles(player, ...)`):
    - the build radius ring, one particle every 2 blocks at the surface;
    - the centre;
    - the outline of each building footprint;
    - the footprint plus buffer of each queued job (buffer from `definitions().get(definitionId)`).

    The action bar shows `<name> | approval <a> | coins <c> | food <f> | citizens <n> | job <id> <next>/<total>`.

- [ ] **Step 1: Write the failing game tests** (run each command through `server.getCommands().performPrefixedCommand(source, "...")` with a level-2 source for a mock player):
  - `unknownVillageGivesMessageNotCrash`: `/civ treasury add 5 99` → returns 0, state unchanged.
  - `crownThenTreasury`: one discovered village, `/civ crown` → RULED, treasury 100; `/civ treasury add 50` → 150.
  - `simAdvanceOneDayCollectsTaxesOnce`.
  - `pauseStopsDailySteps`: `/civ sim pause`, move the world clock forward 24000 → no taxes; `/civ sim resume` → no catch-up of the paused day.
  - `buildFinishRegistersBuilding`: a queued job → `/civ build finish` → the building is in `village.buildings`.
  - `citizenSpawnAddsBuilder`.
  - `levelZeroSourceIsRefused`: a level-0 source cannot run `/civ crown`.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** `VillagerConversion`, `CivCommands` and `DebugOverlay`. Keep each command handler to one `DebugActions` or clock call plus the reply.
- [ ] **Step 4: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 5: Manual check** in `runClient`: find a vanilla village, `/civ crown`, `/civ debug village` (the ring and the centre show), `/civ sim advance 1 days` (coins go up), save and quit, reopen (the village and coins are still there).
- [ ] **Step 6: Commit** `feat(command): /civ debug commands and village overlay`.
