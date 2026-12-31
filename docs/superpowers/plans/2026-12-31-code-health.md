# Code Health Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Repair the errors of the code audit, give each copied helper one owner, and make the build fail when somebody writes a new copy.

**Architecture:** Part A repairs the errors, each with a test that fails first. Part B adds the checks and freezes the copies that exist now, so that no new copy can come in while the work continues. Part C removes the copies, one owner at a time, and the frozen lists become shorter. Part D writes the rules and runs the checks on each push.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, Gradle 9.8.2, JUnit 6.1.3, ArchUnit 1.5.0 (new, only for tests), the Java compiler API of the JDK (no new dependency).

**Spec:** `docs/superpowers/specs/2026-12-31-architecture-design.md`, sections 15 and 24.

## Global Constraints

- No comments in code. The comment baseline stays 0.
- Documents are in Simplified Technical English: short sentences, active voice, no contractions.
- `sim` and `ui/view` import no Minecraft, Mojang or Fabric class (`CoreIsolationTest`).
- Old saves must load. Each new saved field is optional and has a default.
- Commit only after the user permits commits for this plan. Do not push. A commit has no co-author and no "generated" line.
- Delete the old way in the same task that makes the owner. Do not leave a method that only calls the owner.
- A task of Part C does not change behaviour. If two copies do not have the same meaning, keep them separate.
- Do not start the game to play it. For Task 18, start an instance and tell the user what to test.

`J` is `src/main/java/io/github/suhass3106/civilizations`, `C` is `src/client/java/io/github/suhass3106/civilizations/client`, `T` is `src/test/java/io/github/suhass3106/civilizations`, `G` is `src/gametest/java/io/github/suhass3106/civilizations`.

Run a unit test with `./gradlew test --tests '*ClassName'`. Run game tests with `./gradlew runGameTest -PgameTestFilter=<filter>`. Register a new game test class in `src/gametest/resources/fabric.mod.json`. "Run X, it fails" means: the test fails on its assertion or on the missing class, not on a different error.

## Review Focus

- A world has a building whose definition is not in the data pack now. The building keeps its old effects, and the world loads. (Task 5)
- A stockpile holds more than the new capacity after a reload. No goods disappear. (Task 5)
- The server stops while a route search runs. There is no error in the log and no answer to a closed world. (Task 2)
- A damaged building is loaded with new numbers in the data file. It stays stopped, and after the repair it has the new numbers. (Task 5)
- The checks run on Windows and on the Linux computer of GitHub. The frozen lists are the same on both: class names, `/`, sorted lines, LF. (Task 9)

## New files

| File | Responsibility |
|---|---|
| `J/world/Background.java` | Runs work on a different thread. Always answers or logs. |
| `J/world/LoadedLand.java` | Answers "is this land loaded?" |
| `J/construction/DailyLosses.java` | Counts the reputation that a player lost today, for one world |
| `J/sim/military/news/CutOffNews.java` | Writes the last report of a settlement when it is cut off |
| `J/sim/construction/BuildingEffects.java` | Puts the numbers of the definitions into finished buildings |
| `J/sim/Time.java` | The length of a day and a second |
| `J/sim/Citizens.java` | Moves a citizen between settlements |
| `T/rules/SourceTree.java` | Reads the Java sources with the compiler API |
| `T/rules/Baseline.java` | Compares a result with a frozen list that can only become shorter |
| `T/rules/CopiedMethodsTest.java`, `T/rules/SourceRulesTest.java`, `T/rules/ForbiddenCallsTest.java` | The checks |
| `config/architecture/` | The frozen lists |
| `docs/owners.md` | The list of owners |

---

# Part A: the errors

### Task 1: The refund of a cancelled claim keeps the wood

**Files:** Modify `J/sim/kingdom/Claims.java:189`. Test: `T/sim/kingdom/ClaimsTest.java`.

- [ ] **Step 1: Write the failing test** `cancelledClaimGivesTheWoodBackToAFullStockpile`. Use the helpers `settlement` and `outpost` of the class. Put a building into the outpost, and give `LAND` to a second kingdom in `state.claimedLands`. Fill the stockpile of the parent to its capacity with `Goods.METAL`. Then:

```java
Claims.settle(state);
assertEquals(Claims.OUTPOST_WOOD, parent.stockpile.count(Goods.WOOD));
```

- [ ] **Step 2:** Run `*ClaimsTest`. It fails with `expected: 60 but was: 0`.
- [ ] **Step 3:** In `refund`, use `parent.stockpile.giveBack(Goods.WOOD, OUTPOST_WOOD)`.
- [ ] **Step 4:** Run `*ClaimsTest`. It passes.
- [ ] **Step 5:** Commit: `fix(claims): a cancelled claim gives the wood back to a full stockpile`

### Task 2: A failed route search gives an answer

`supplyAsync(...).thenAcceptAsync(...)` drops each exception. The army then waits, and the player gets no message.

**Files:** Create `J/world/Background.java`. Modify `J/world/LandRoutes.java:51-85`, `J/military/craft/SeaWatch.java:55-61`. Test: `T/world/BackgroundTest.java`.

**Interfaces — Produces:**

```java
public static <T> void compute(String what, Executor worker, Executor answers, Supplier<T> work,
		Consumer<T> then, T afterFailure)
```

- [ ] **Step 1: Write the failing tests.** Use `Runnable::run` as both executors.

```java
@Test void theResultGoesToTheAnswer()            // work gives "road"; then receives "road"
@Test void aFailureGivesTheAnswerForAFailure()   // work throws IllegalStateException; then receives "none"
@Test void aStoppedWorkerGivesNoAnswerAndNoError() // worker throws RejectedExecutionException; then is not called
@Test void aStoppedServerGivesNoError()          // answers throws RejectedExecutionException; compute returns normally
@Test void aFailureInTheAnswerIsNotAFailureOfTheWork() // then throws; then was called one time only
```

- [ ] **Step 2:** Run `*BackgroundTest`. It fails: the class does not exist.
- [ ] **Step 3: Implement `Background.compute`.** Catch `Throwable` only around `work.get()`, write `LOGGER.error("{} failed", what, broken)`, and use `afterFailure` as the result. Catch `RejectedExecutionException` around the two `execute` calls and write it at debug level.
- [ ] **Step 4:** Run `*BackgroundTest`. It passes.
- [ ] **Step 5: Use it in the three searches.** The worker is `Util.backgroundExecutor()`, the answers go to `server`, and `afterFailure` is `Optional.empty()`. The names are `"The landing search"`, `"The route search"` and `"The sea route search"`. In `SeaWatch.search`, call `then.accept(Optional.empty())` when `WorldPlan.of(level)` is empty. The commands `/civ` already have a text for an empty result (`ArmyLifeCommands.goWith`, `land`), and a ship already shows `sea_route_blocked`.
- [ ] **Step 6:** Run `./gradlew test` and the game tests of `military`. They pass.
- [ ] **Step 7:** Commit: `fix(routes): a failed route search is logged and gets an answer`

### Task 3: The last news of a settlement is written when it is cut off

Now `KnownVillages.update` makes the first report when somebody opens a screen. After this task the simulation makes it, and a view only reads.

**Files:** Create `J/sim/military/news/CutOffNews.java`. Modify `J/sim/military/news/KnownVillages.java`, `J/sim/Simulation.java` (after `Messages.advance`), `J/world/TimeDriver.java`, `J/realm/ViewSync.java:187,272`. Test: `T/sim/military/news/CutOffNewsTest.java`, `KnownVillagesTest.java`, `G/command/CivCommandsGameTest.java:715,753`.

**Interfaces — Produces:** `public static void step(CivWorldState state, long tick)` in `CutOffNews`.

- [ ] **Step 1: Write the failing tests** in `CutOffNewsTest`, with the scene of `KnownVillagesTest`.

```java
@Test void theReportHasTheTimeOfTheCut()
// siege; step(state, 1000); town.food = 20; step(state, 4000)
// -> reports.get(town.id).tick() == 1000 and .food() == 500

@Test void theReportGoesAwayAfterTheSiege()
// siege; step; clear the sieges; step -> reports is empty

@Test void theSimulationWritesTheReportWithNoScreen()
// siege at lastTick 1000; new Simulation(SimConfig.defaults()).advance(state, 1200)
// -> reports.get(town.id).tick() == 1020
// stay in one day: Sieges.daily deletes a siege that has no real army

@Test void lookingDoesNotChangeTheState()
// siege; step; CivWorldState before = state.copy()
// known.update(state); known.inspect(state, town, FAR); -> assertEquals(before, state)
```

- [ ] **Step 2:** Run `*CutOffNewsTest`. It fails: the class does not exist.
- [ ] **Step 3: Implement `CutOffNews.step`.** Move `cutOff(state)` from `KnownVillages` to it. Remove each report whose settlement is not cut off (`retainAll`): a report of an old siege must not become the first news of the next one. For each cut-off settlement with no report, put `Report.of(village, tick)`. Call it in `Simulation.advance` directly after `Messages.advance`, with `tick`.
- [ ] **Step 4: Make `KnownVillages` a reader.** `update` uses `state.military.reports.keySet()` as the set of cut-off settlements and never writes to `state`. `inspect` does not call `update`. Call `civ.knownVillages().update(state)` in `TimeDriver` after `advanceAtMostOneDay`, when `state.lastTick != before`. Delete the two calls in `ViewSync`.
- [ ] **Step 5:** In `KnownVillagesTest` and `CivCommandsGameTest`, call `CutOffNews.step(state, state.lastTick)` before each `update`. Do not change an assertion.
- [ ] **Step 6:** Run `*CutOffNewsTest`, `*KnownVillagesTest` and the game tests of `command` and `realm`. They pass.
- [ ] **Step 7:** Commit: `fix(news): the last report of a cut-off settlement has the time of the cut`

### Task 4: The speed of the computer does not change a battle

**Decision:** the limit counts work, not time. One unit is one fighter in one battle step. All computers then stop at the same step. A very large battle can still continue in the next ticks, as ADR 0070 permits.

**Files:** Modify `J/sim/military/battle/WorkBudget.java`, `Battles.java:146-185`, `J/sim/Simulation.java:69-70,174`. Create `docs/adr/0121-battle-work-has-no-clock.md`; modify `docs/adr/0070-far-battles-predict-near-battles.md:17`. Test: `T/sim/military/battle/FarBattleTest.java:271`, `ZonesTest.java:233`, new `T/sim/military/battle/BattleWorkTest.java`.

**Interfaces — Produces:** `WorkBudget.ofFighterSteps(long)`, `WorkBudget.unlimited()`, `boolean isUsed()`, `void use(long fighterSteps)`. `ofMillis` and `ofNanos` are deleted.

- [ ] **Step 1: Write the failing tests** in `BattleWorkTest`, with `BattleScene`.

```java
@Test void theBudgetCountsFighters()
// 12 against 12, step 30, ofFighterSteps(24 * 5) -> battle.doneStep == 5

@Test void aStepWithNoFighterStillUsesTheBudget()
// a budget of 3 and use(Math.max(1, 0)) three times -> isUsed()

@Test void oneJumpIsEqualToManySmallSteps()
// two equal states with one battle; one gets advance(state, 2_400), the other 2_400 times advance(lastTick + 1)
// -> assertEquals(jump, steps)
```

- [ ] **Step 2:** Run `*BattleWorkTest`. It fails: `ofFighterSteps` does not exist.
- [ ] **Step 3: Implement.** In `Battles.advance`, call `budget.use(Math.max(1, limit))` after each `FarBattle.step`, and delete the two `System.nanoTime` reads. In `Simulation`, use `LIVE_BATTLE_WORK = 6_400` and `JUMP_BATTLE_WORK = 128_000`. The server limit is 320 fighters, so these are 20 and 400 full steps.
- [ ] **Step 4:** Change the two old tests: `WorkBudget.ofFighterSteps(0)` in `FarBattleTest`, and `WorkBudget.ofFighterSteps(1)` in `ZonesTest`. Their assertions stay.
- [ ] **Step 5:** Run `*BattleWorkTest`, `*FarBattleTest`, `*ZonesTest`, `*SimulationTest`. They pass. If `oneJumpIsEqualToManySmallSteps` fails in a part that is not the battle, stop. Write the part into `docs/issues.md`, compare only `state.military` in the test, and tell the user.
- [ ] **Step 6: Measure.** Add a test with `@Tag("speed")`: a jump with 320 fighters uses the full `JUMP_BATTLE_WORK` in less than 400 ms. If it is slower, divide `JUMP_BATTLE_WORK` by two until it passes, and write the final number into the ADR.
- [ ] **Step 7:** Write ADR 0121 (context, decision, consequences). In ADR 0070, replace the sentence about 200 ms with a link to 0121.
- [ ] **Step 8:** Commit: `fix(battle): the work limit counts fighters and not milliseconds`

### Task 5: Finished buildings get the numbers of the data files

**Decision:** the definition is the truth for the effects, the beds and the job places. The save keeps its copy only for a definition that is missing. The refresh occurs at the start of a world and after `/reload`.

**Files:** Create `J/sim/construction/BuildingEffects.java`, `docs/adr/0122-definitions-own-the-effects-of-buildings.md`. Modify `J/sim/Building.java`, `J/sim/military/siege/StructureHealth.java`, `J/sim/Simulation.java:338-346`, `J/world/CivServer.java` (`start` and `END_DATA_PACK_RELOAD`). Test: `T/sim/construction/BuildingEffectsTest.java`.

**Interfaces — Produces:**

```java
public static boolean refresh(CivWorldState state, Function<String, Optional<BuildingDefinition>> definitions,
		SimConfig config)                                     // BuildingEffects; true if something changed
public Building withPlaces(int beds, int jobSlots)          // Building
public static void replaceEffects(CivWorldState state, Village village, int buildingId, Effects effects) // StructureHealth
public static void applyEffects(Village village, SimConfig config, long keptCapacity)   // Simulation, now public
```

- [ ] **Step 1: Write the failing tests** in `BuildingEffectsTest`. Definition: a field with 12 food in the save and 20 food in the data.

```java
@Test void aFinishedBuildingGetsTheNewNumbers()      // effects.foodPerDay() == 20, beds and jobSlots are new, returns true
@Test void theLevelOfTheBuildingSelectsTheNumbers()  // a level 2 building gets level 2
@Test void aMissingDefinitionKeepsTheOldEffects()    // returns false, effects are equal to before
@Test void aDamagedBuildingStaysStopped()
// after StructureHealth.damage to a stage that stops the work: refresh -> foodPerDay() == 0;
// StructureHealth.finish -> foodPerDay() == 20
@Test void aSmallerWarehouseLosesNoGoods()           // 500 wood, new capacity 100 -> count(WOOD) == 500
@Test void theSecondRefreshChangesNothing()          // returns false, state equals its copy
```

- [ ] **Step 2:** Run `*BuildingEffectsTest`. It fails: the class does not exist.
- [ ] **Step 3: Implement.** For each building, read `definition.level(building.level())`. `replaceEffects` examines the saved damage of the building: if `stopped()` is present, it saves the new effects in `stopped` and puts `effects.withoutWork()` into the village. If not, it puts the effects into the village. After a change in a village, call `applyEffects(village, config, village.stockpile.total())` and `Homes.assign(village)`.
- [ ] **Step 4:** Call `BuildingEffects.refresh(civ.state(), id -> civ.definitions().get(id), civ.config())` in `CivServer.start` and in the reload handler, each time after `replaceUnknownTypes()`. Call `markDirty()` if the result is true.
- [ ] **Step 5:** Run `*BuildingEffectsTest`, `*StructureHealthTest`, `*RepairsTest`, `*FlagsTest` and `./gradlew runGameTest`. They pass. A test that puts its own effects on a real definition is safe: a refresh runs only at the start and at a reload.
- [ ] **Step 6:** Write ADR 0122. State this consequence: the first buildings of a flag settlement (`Flags.starterBuildings`) also get the numbers of the data files after the next start.
- [ ] **Step 7:** Commit: `fix(buildings): finished buildings follow the data files`

### Task 6: The daily loss of reputation belongs to one world

**Files:** Create `J/construction/DailyLosses.java`. Modify `J/construction/BrokenBlocks.java:36-46,96-108`, `J/world/CivServer.java` (field and method `dailyLosses()`). Test: `T/construction/DailyLossesTest.java`.

**Interfaces — Produces:** `public boolean record(UUID player, int villageId, long day, int loss)`: true if the loss counts today.

- [ ] **Step 1: Write the failing tests.**

```java
@Test void theLossStopsAtTheLimitOfTheDay()      // loss 1: five times true, then false (MAX_DAILY_LOSS = 5)
@Test void theNextDayStartsAgain()               // false on day 1, true on day 2
@Test void eachPlayerAndEachSettlementHasItsOwnCount()
@Test void aNewWorldStartsWithNoLoss()           // a second DailyLosses gives true
```

- [ ] **Step 2:** Run `*DailyLossesTest`. It fails: the class does not exist.
- [ ] **Step 3: Implement**, and move `DailyKey` and the limit to it. Delete the static map. `CivServer` makes one object for each world, so the count ends with the world. A restart also starts the count again. This is accepted: the largest result is 5 more points.
- [ ] **Step 4:** Run `*DailyLossesTest` and the game test `BrokenBlocksGameTest`. They pass.
- [ ] **Step 5:** Commit: `fix(reputation): the daily loss does not go to the next world`

### Task 7: A telegraph pole examines all its land

**Files:** Create `J/world/LoadedLand.java`. Modify `J/military/news/TelegraphPoles.java:84-87`, `J/construction/PlacementService.java:300-322`. Test: `T/world/LoadedLandTest.java`.

**Interfaces — Produces:**

```java
public static boolean isLoaded(ServerLevel level, int minX, int minZ, int maxX, int maxZ)
static boolean allChunks(int minX, int minZ, int maxX, int maxZ, ChunkCheck check)
interface ChunkCheck { boolean test(int chunkX, int chunkZ); }
```

- [ ] **Step 1: Write the failing test.** The area goes over a corner of four chunks: `15, 15` to `17, 17`.

```java
@Test void oneMissingCornerIsEnoughToRefuse()  // only chunk (0, 1) is missing -> false; only chunk (1, 0) -> false
@Test void allFourChunksAreAccepted()          // true, and the check saw exactly 4 chunks
@Test void negativePlacesUseTheCorrectChunk()  // -1,-1 to -1,-1 -> the check sees (-1, -1)
```

- [ ] **Step 2:** Run `*LoadedLandTest`. It fails: the class does not exist.
- [ ] **Step 3: Implement.** Move the loop of `PlacementService.chunksLoaded` to `allChunks`. `isLoaded` uses `level.getChunkSource().getChunkNow(x, z) != null`. Delete `PlacementService.chunksLoaded` and move its users (`DockPaths:64`, `BuildActions:186`, `ClaimActions:95`, `FlagPlanting:88`). `PlacementService.loaded` stays, because it finds the edges of a footprint, and it calls `LoadedLand`. `TelegraphPoles.placeLoaded` calls `LoadedLand.isLoaded` with the place of the pole and `HALF_AN_ARM` on each side. Delete `areaIsLoaded`.
- [ ] **Step 4:** Run `*LoadedLandTest` and `TelegraphPolesGameTest`. They pass.
- [ ] **Step 5:** Commit: `fix(telegraph): a pole examines all chunks of its land`

### Task 8: No saved field is forgotten, and one more packet has a limit

`Village.factoryShare` is not in `sameContent`, **and the save does not have it**. After a restart, the factories of an occupied town work at full output until the next day.

**Files:** Modify `J/sim/Village.java:144`, `J/persist/StateCodecs.java` (`VillageHoldings`, `VILLAGE_HOLDINGS`, `assemble`), `J/military/craft/CraftDriving.java:43`. Test: `T/persist/StateCodecsTest.java`, new `T/sim/StateFieldsTest.java`.

- [ ] **Step 1: Write the failing tests.** In `StateCodecsTest`: `theFactoryShareIsSaved` (a village with `factoryShare = 0.5`, save and load, `assertEquals(0.5, loaded.factoryShare)`) and `aSaveWithNoFactoryShareLoads` (value 1). In `StateFieldsTest`, one parameterized test for each class with a `copy()` method in `J/sim`: each instance field from reflection must have its name in the body of `copy()`, and in the body of `sameContent` or `equals`. Read the bodies from the source file. These fields are permitted exceptions, because they exist only while the game runs:

| Class | Not in `equals` | Not in `copy` |
|---|---|---|
| `Army` | `bodied`, `waitsAtSea` | |
| `Craft` | `playerSeats`, `partShields`, `steered`, `bodied`, `burnedAt`, `boostedWay`, `charge`, `startPlace` | |
| `MilitaryState` | `storm`, `townEvents`, `brainsForTests`, `armiesOfTheLastTest` | `townEvents` |
| `Soldier` | `combat`, `rides` | |
| `Squad` | `aboard`, `rides` | |
| `RailEdge` | `spline` | |
| `TrainState` | `driverNotch`, `ahead` | `driverNotch`, `ahead` |
| `ExploredChunks` | `revision` | uses its packed form |
| `Citizen` | | uses `copyWithId`; examine that body |

- [ ] **Step 2:** Run both. `theFactoryShareIsSaved` fails with `expected: 0.5 but was: 1.0`. `StateFieldsTest` fails only for `Village.factoryShare`. If it fails for a different field, decide for each one: a lost value is an error to repair here; a value of the running game goes into the table.
- [ ] **Step 3: Implement.** Add `Codec.DOUBLE.optionalFieldOf("factory_share", 1.0)` to `VILLAGE_HOLDINGS`. It has 13 fields and the limit is 16; the other two groups are full. Add the field to `sameContent`.
- [ ] **Step 4: Packet limit.** `CraftLeave` gets its own `PayloadGuard LEAVE_GUARD = new PayloadGuard()` with the same `allowRate` test as `CraftFire`.
- [ ] **Step 5:** Run `./gradlew test` and the game tests of `military/craft`. They pass.
- [ ] **Step 6:** Commit: `fix(save): keep the factory share, and a test for forgotten fields`

---

# Part B: the checks, before the copies are removed

The checks come now, not at the end. Part C takes time, and new copies must not come in while it runs. This is the method that the comment check already uses: freeze what exists, and permit only a decrease.

| Problem | Check | Why this tool |
|---|---|---|
| The same private helper in two classes | `CopiedMethodsTest`: compares the syntax tree of each method body and ignores the names of variables | Normal copy detectors compare long blocks. Our copies are one to three lines. |
| The same helper in different words (`hypot` or `subtract().horizontalLength()`) | `ForbiddenCallsTest`: only the owner can use the basic call | ArchUnit is the usual Java tool for this, and it has frozen lists. |
| Numbers and static maps | `SourceRulesTest` | The compiler puts a constant into the class file as a number, so ArchUnit cannot see its name. |

A prototype of `CopiedMethodsTest` ran on commit `c2f5e4ec`: 1,265 files, 7,660 methods, **67 groups of copies, 102 methods too many**. Overrides and constructors do not count.

### Task 9: The check for copied methods

**Files:** Create `T/rules/SourceTree.java`, `T/rules/Baseline.java`, `T/rules/CopiedMethodsTest.java`, `T/rules/RulesSelfTest.java`, `config/architecture/copied-methods.txt`. Modify `build.gradle` (`test`), `.gitattributes`.

**Interfaces — Produces:**

```java
record Method(String owner, String name, String shape, int nodes) {}   // owner = "sim/kingdom/Claims"
static List<Method> SourceTree.methods(Path... roots)
static List<Method> SourceTree.methods(String fileName, String source)   // for the self test
static List<String> CopiedMethodsTest.copies(List<Method> methods)       // sorted lines "a/B#x = c/D#y"
static void Baseline.check(String fileName, List<String> found, String advice)
```

- [ ] **Step 1: Write the failing self tests** in `RulesSelfTest`.

```java
@Test void aCopyWithOtherVariableNamesIsFound()
// "flat(Vec3d a, Vec3d b) { return a.subtract(b).horizontalLength(); }" and
// "distance(Vec3d first, Vec3d second) { return first.subtract(second).horizontalLength(); }" in two files -> 1 line
@Test void aDifferentCallIsNotACopy()          // horizontalLength() and length() -> 0 lines
@Test void aDifferentNumberIsNotACopy()        // return x > 32 and return x > 48 -> 0 lines
@Test void anOverrideIsNotACopy()
@Test void aNewLineFailsTheBaseline()          // the message contains the line and the advice
@Test void aLineThatIsGoneFailsTheBaseline()   // the message is "Delete these lines from <file>"
```

- [ ] **Step 2:** Run `*RulesSelfTest`. It fails: the classes do not exist.
- [ ] **Step 3: Implement.** Use `ToolProvider.getSystemJavaCompiler()`, `JavacTask.parse()` and the option `-proc:none`. The shape of a method is: the types of its parameters, then the kind of each node of the body, with the names of members, types and literals. The names of parameters and local variables become `v0`, `v1` in their order. Count a method when it has 8 or more nodes, has a return type, and has no `@Override`. A group is a copy when it is in two or more files. The advice text is:

```
A new copy of a method. Call the method that exists. docs/owners.md shows the owner.
If no class owns it, make one owner and move both users to it in this change.
```

- [ ] **Step 4:** In `build.gradle`, add to `test`: `inputs.dir('src/main/java')`, `inputs.dir('src/client/java')`, `inputs.dir('config/architecture')`. Without this, Gradle can use an old result. Add `config/architecture/** text eol=lf` to `.gitattributes`.
- [ ] **Step 5:** Run `*CopiedMethodsTest` with an empty baseline. It fails and prints the lines. Put them into `copied-methods.txt`. Expect about 67 lines; Part A changes the number a little. This is the only time that lines are added.
- [ ] **Step 6: Prove it.** Copy `Flight.flat` into `Voyages` with a new name. Run the test: it fails and names both methods. Remove the copy.
- [ ] **Step 7:** Commit: `build: a new copy of a method fails the build`

### Task 10: The checks for calls, numbers and static maps

**Files:** Create `T/rules/ForbiddenCallsTest.java`, `T/rules/SourceRulesTest.java`, `src/test/resources/archunit.properties`, `config/architecture/frozen/`, `config/architecture/day-literals.txt`, `config/architecture/static-collections.txt`. Modify `gradle.properties` (`archunit_version=1.5.0`), `build.gradle`.

- [ ] **Step 1: Dependency.** Add `testImplementation "com.tngtech.archunit:archunit:${project.archunit_version}"`. Use the core library, not the JUnit part. Java 25 needs 1.4.1 or later. `test` depends on `clientClasses`, because the rules also read the client classes.
- [ ] **Step 2: Write the rules** in `ForbiddenCallsTest`. Each rule is a `FreezingArchRule.freeze(...)` with `.because("use <owner>, see docs/owners.md")`.

| Rule | Forbidden | Permitted in |
|---|---|---|
| `theCoreReadsNoClock` | `System.nanoTime`, `System.currentTimeMillis` in `sim..` | `Simulation` (the clock of the votes) |
| `onlyBackgroundStartsWork` | `CompletableFuture.supplyAsync` and `runAsync`, `Executors.*`, `Util.backgroundExecutor` | `world.Background`, `mixin..` |
| `onlyVectorsMeasureDistance` | `Math.sqrt`, `Math.hypot` | `sim.rail.Vec3d`, `sim.Pos` |
| `onlyLoadedLandAsksForChunks` | `getChunkNow`, `hasChunk`, `hasChunkAt`, `hasChunksAt`, `isLoaded` of Minecraft classes | `world.LoadedLand` |

A method reference such as `System::nanoTime` must also count.

- [ ] **Step 3: Prove each rule.** Add the package `T/rules/bad` with one class for each rule that breaks it, one of them with a method reference. A test runs each rule without `freeze` on that package and expects a failure. A rule that cannot fail protects nothing.
- [ ] **Step 4: Freeze.** `archunit.properties` has `freeze.store.default.path=config/architecture/frozen`, `freeze.store.default.allowStoreCreation=false` and `freeze.store.default.allowStoreUpdate=true`. Run one time with `allowStoreCreation=true` to make the store, then set it to `false`. In `build.gradle`, when the environment has `CI`, give the test JVM `archunit.freeze.store.default.allowStoreUpdate=false`. Then a forgotten shorter list also fails on GitHub.
- [ ] **Step 5: `SourceRulesTest`**, with `SourceTree` and `Baseline`. `day-literals.txt`: each literal 24000 (all number types) that is not in `sim/Time`. `static-collections.txt`: each static field whose first value is `new HashMap`, `new ConcurrentHashMap`, `new ArrayList`, `new HashSet` or a similar changeable collection. This is the error of Task 6.
- [ ] **Step 6:** Run `./gradlew check` two times. Both pass, and the second run changes no file (`git status`).
- [ ] **Step 7:** Commit: `build: basic calls are permitted only in their owner`

---

# Part C: one owner for each helper

For each task: **(1)** write the test of the owner and see it fail, **(2)** write the owner, **(3)** move all users, **(4)** delete the copies, **(5)** run `./gradlew check`; it fails and names the lines to delete from the frozen lists, **(6)** delete them and run it again, **(7)** run the named game tests, **(8)** commit. Never add a line to a frozen list.

### Task 11: Distance

**Owner:** `Vec3d`. **Produces:** `public double horizontalDistance(Vec3d other)` (the same name as in `Pos`).

- [ ] **Test** in `T/sim/rail/Vec3dTest.java`: `(0, 0, 0)` to `(3, 99, 4)` is 5, and the result is equal in both directions.
- [ ] **Delete** the private methods in `ShoreFire:98`, `Landings:244`, `ShoreThreats:65`, `SoldierSenses:67`, `Flight:139`, `HoverFlight:96`, `VehicleDriver:129`, `Voyages:125`, `SeaBattles:182`, `KingWar:364`, `Messages:75`, `HelpRequests:331`. `HelpRequests` compares squares: change its limits to normal distances in the same step.
- [ ] **Replace** each `a.subtract(b).horizontalLength()` with `a.horizontalDistance(b)` (94 places).
- [ ] **Keep:** `AirFire.distance` and `Gate.distance`. They measure something different.
- [ ] Commit: `refactor: one flat distance`

### Task 12: Loaded land

**Owner:** `LoadedLand` (Task 7). **Produces:** `isLoaded(ServerLevel, Pos)`, `isLoaded(ServerLevel, BlockPos)`, `isChunkLoaded(ServerLevel, int chunkX, int chunkZ)`.

- [ ] **Test** in `G/world/LoadedLandGameTest.java`: the place of the test is loaded, a place 1,000,000 blocks away is not, and the question does not load it (ask two times).
- [ ] **Delete** the methods in `SpawnSpots:91`, `BuilderDispatch:201`, `ScaffoldingSupport:585`, `WorldExecutor:127`, `DockSearch:275`, `KingClaims:75`, `RuinedPortals:86`, `RailConstructionService:282`, `WorldRailTerrain:37`, and the loops in `CitizenBodies:307`, `GrowthService:353`, `NetherRoads:128`. Move each direct use of `getChunkNow(...) == null` and `!= null`.
- [ ] **Keep separate:** `isPositionEntityTicking` (do entities move here?) and `areEntitiesLoaded` (are the entities read?). They are different questions. `MapTiles:81` needs the chunk itself, so it stays in the frozen list.
- [ ] **Careful:** `level.isLoaded` and `level.hasChunk` can give a different answer from `getChunkNow` while a chunk loads. Move those users only if the game tests of their package pass. If not, leave them in the frozen list.
- [ ] Game tests: `citizen`, `construction`, `growth`, `rail`. Commit: `refactor: one question for loaded land`

### Task 13: The middle of an army

**Owner:** `sim/military/Armies`. **Produces:** `static Optional<Vec3d> middle(List<Soldier>)` (moved from `Battles.middle`), `static Optional<Vec3d> middle(Army)`, `static List<Soldier> soldiers(Army)`.

- [ ] **Test** in `T/sim/military/ArmiesTest.java` (it exists): two squads with soldiers at x 0 and x 10 give x 5; an army with no soldier gives an empty result.
- [ ] **Delete** `Raids:197`, `SiegeSupply:108`, `Encounters:163`, `KnownBattlefield:41`, `Landings:240`, `AirDrop.soldiers` and `Battles.middle`. Move all users of `Battles.middle` (35 lines in 25 files, and one test file).
- [ ] Commit: `refactor: one middle of an army`

### Task 14: Time

**Owner:** `sim/Time`. **Produces:** `long DAY = 24_000`, `int SECOND = 20`, `static long day(long tick)`.

- [ ] **Test** in `T/sim/TimeTest.java`: `day(23_999) == 0`, `day(24_000) == 1`.
- [ ] **Delete** `Simulation.DAY_TICKS` (63 uses), the `DAY` constants in `CitizenSchedule`, `Fatigue`, `PartMove`, `WorkHours`, `PeaceCommands`, `KingPeace`, `Occupation`, `Peace`, `WarMood`, `Wars`, and the nine `TICKS_PER_SECOND` constants.
- [ ] **Keep the names with a meaning**, but give them the owner as value: `Members.INVITATION_TICKS`, `TownHallClock.HOLD_TICKS`, `CraftCare.WAKE_TICKS` are `Time.DAY`. `CitizenEntity.HELD_BABY_AGE` is a number of Minecraft and stays in `day-literals.txt`.
- [ ] Commit: `refactor: one length of a day`

### Task 15: Citizens, settlements and enemies

- [ ] **`Citizens.move(Citizen citizen, Village from, Village to)` returns the moved `Citizen`.** Test: it is only in the new settlement, has a new id, no home and no work. Users: `Claims.moveCitizen` (delete), `CampStep:81`, `Flags:136` (the caller then does not add the citizens again), `TrainPassengers.alight`, which uses `movedTo` because the passenger has already left the first settlement, and then sets `Job.IDLE`.
- [ ] **`Villages.byId` and `Kingdoms.byId`** replace the own searches in `RailRoutePlanner:128`, `WarMood:59`, `Repair:93`, `Supply:114`, `TrainPassengers:66`, `VillagerConversion:44`. `Supply.depots` becomes package-visible or public, and `Repair` uses it (delete `Repair.depots`, `otherEnd`, `isNear`).
- [ ] **`Wars.isAtWarWithOwner(CivWorldState state, int kingdomId, int villageId)`** replaces the copies in `GateKeeper:210`, `Missions:268` and `ArmyLifeCommands:192`. Test: war gives true; peace, the own settlement and a settlement with no kingdom give false.
- [ ] **Keep separate:** the other `isEnemy` methods. `Sides.relation` also includes raids, and `Wars.atWar` does not. An equal name is not an equal rule.
- [ ] Commit: `refactor: one way to move a citizen and to find a settlement`

### Task 16: Payment and refund

**Owner:** `sim/construction/Cost`. **Produces:** `static boolean canPayAll(List<Cost>, Village)`, `static boolean payAll(List<Cost>, Village)`, `static void giveBackAll(List<Cost>, Village)`.

- [ ] **Test** in `CostTest`: two costs of 30 wood with 50 wood in the stockpile are refused and nothing is paid; with 60 wood both are paid; `giveBackAll` puts the goods into a full stockpile.
- [ ] **Implement `canPayAll`** with the sum for each good. `payAll` no longer makes a copy of the full settlement.
- [ ] **Users:** `Claims` gets one constant `List<Cost> OUTPOST_COST` for the refusal, the payment and the refund. The error of Task 1 is then not possible. `GrowthService:150` uses `payAll` and stops if it gives false. `Claims:187` uses `giveBackAll`.
- [ ] **Find ignored results:** `treasury.withdraw` in `Claims:97`, `ConstructionOrders:192`, `KingOrders:78`, and `KingTrade.buy:62-65`, which gives the metal before it takes the money. Write a test for each one: a kingdom with too little money gets nothing. If a test fails, repair it here.
- [ ] **Leave for later:** `Production`, `Recruitment`, `CraftHome`, `Minefields`, `Gunsmith` and `Upgrades`. They sell with different rules. The `Ledger` of architecture section 9.6 is for them.
- [ ] Commit: `refactor: one way to pay and to give back`

### Task 17: The other copies

Work through the lines that stay in `copied-methods.txt`.

- [ ] **Vectors:** `LevelGround.vector` (`J/military`) owns the change between `Vec3` and `Vec3d`. Delete `GunCrew:150,154`, `MissileProjectile:431`, `Bullets:354,358`, `PilotSeat:221`. The yaw between two places (`Flight:131`, `HoverFlight:92`, `Formations:96`) becomes `Vec3d.yawTo(Vec3d)`.
- [ ] **Work lists:** `columns` (`ConstructionOrders:238`, `ConstructionPlanner:145`, `PlacementValidator:198`, `FortWork:47`) goes to the class that owns the work items.
- [ ] **Movement checks:** `isFinite` of `MotionCheck:23`, `PilotCheck:36`, `RotorCheck:30` becomes `CraftMotion.isFinite()`.
- [ ] **Packets:** `typeOf` of the eight payload classes becomes `CivPayloads.typeOf`. The three `civ(context)` of the commands become one.
- [ ] **Routes and grids:** `place` and `pos` of `SeaMarch`, `Passage`, `LandingSearch`; `cellKey` and `pack` of `TownHallClock` and `Encounters`.
- [ ] **Client:** one `ScopeOverlay` for `Binoculars:38` and `GunScope:47`, one `drawCross` for `DroneHud:107` and `MissileHud:101`, one `typing` for `MembersScreen:106` and `RoyalScreen:407`, and `HudColours` for the equal colours of `CraftHealthHud`, `DroneHud`, `GunnerHud`, `MissileHud`, `PilotHud`, `SeatHud` and `GunHud`. `SquadStatsHud`, `PlacementHud` and `GhostRenderer` have other values with the same names, so they keep their own.
- [ ] **Threads:** the three pools of `CivServer:403-435` become `Background.pool(String name, int threads, int priority)`.
- [ ] **Permitted to stay:** `id` and `key` of enums, `register`, `of`, `total`, `get`. They have an equal form and no common meaning. A common class for them makes the code worse. They stay in the list.
- [ ] **Stop at 25 lines or fewer** in `copied-methods.txt`. Write the final number into section 24.4 of the architecture document.
- [ ] Commit for each group: `refactor: one <name>`

### Task 18: Full test and a playtest

- [ ] Run `./gradlew build`, then `./gradlew runGameTest`. No failure. Compare a failure with the known unstable tests in `docs/issues.md` before you call it unstable.
- [ ] Load a world from before Part A. The log has no error.
- [ ] Start the game for the user, and ask them to test: open the screen of a besieged settlement (the news has the time when the siege began), give a march order to a place with no route (a message comes), fly and drive one craft of each kind, build one building, and move through a railway station.

---

# Part D: the rules

### Task 19: The rules in the documents, the skill and GitHub

**Files:** Create `docs/owners.md`, `docs/adr/0123-one-owner-for-each-helper.md`, `.claude/skills/remove-copies/SKILL.md`, `.github/workflows/check.yml`. Modify `CLAUDE.md`, `docs/superpowers/specs/2026-12-31-architecture-design.md`.

- [ ] **Step 1: `docs/owners.md`.** One table: question, owner, forbidden way. The rows are the owners of this plan (distance, loaded land, middle of an army, time, background work, moving a citizen, finding a settlement, war with an owner, payment, vectors, effects of a building). Add a test to `SourceRulesTest`: each class in the table exists. The table then cannot become old without a failure.
- [ ] **Step 2: Add this section to `CLAUDE.md`:**

```markdown
## Shared helpers: one owner

Each question has one owner. `docs/owners.md` is the list.

1. **Before you write a private helper, search.** Look in `docs/owners.md`. Then search the code for the calls that your helper makes, not for its name.
2. **An owner exists: call it.** If it does not do all that you need, extend it. Do not write a second one.
3. **No owner exists, and one class needs the helper:** keep it private.
4. **A second class needs it:** make it an owner, move the first user, and add it to `docs/owners.md`. Do all this in the same change.
5. **Delete the old way in the same change.** Do not leave a method that only calls the owner.
6. **Equal code is not always an equal rule.** Two numbers that are 32 today can have different reasons. Keep them separate, and give them names that show the reason.
7. **No flag for a caller.** If a shared method needs `isRail`, it does two tasks. Divide it.

`./gradlew check` fails on a new copy, on a basic call outside its owner, on a new `24000` and on a new static collection. The lists in `config/architecture/` contain the old cases. Delete lines from them. **Never add a line to make a build pass.** If a new line is really correct, ask the user, and write the reason in an ADR.
```

- [ ] **Step 3: The skill `/remove-copies`**, in the form of `.claude/skills/delete-comment/SKILL.md`: read `copied-methods.txt`; for each line decide "same rule" or "only the same form"; move the users to one owner; delete the line; run `./gradlew build`; report the old and the new number.
- [ ] **Step 4: `check.yml`.** Trigger: `pull_request`, and `push` on `main`. Copy the three setup steps of `release.yml`, then run `bash ./gradlew check -PwithoutSpeedTests --console=plain "-Dorg.gradle.java.home=$JAVA_HOME"`. Permissions: `contents: read`. Cancel an older run of the same branch. Now the tests run only for a release, so an error can stay on `main` for a long time. This uses GitHub minutes: tell the user before the first push.
- [ ] **Step 5: ADR 0123.** Context: 102 copied methods, because the basic types had no such method and nobody saw the other copies. Decision: owners, frozen lists, no new line. Rejected: only a rule in a document (it was there, and the copies came), and a detector for long blocks (it does not see three lines).
- [ ] **Step 6:** In the architecture document, mark the eight errors of section 24.2 as repaired, and correct error 8: the save also did not have the value. In section 15.1, mark the checks that exist now.
- [ ] **Step 7:** Run `./gradlew check`. It passes. Commit: `docs: one owner for each helper`

---

## Not in this plan

These are large changes of the architecture document, not small helpers. Each one needs its own plan: one route search in place of ten, one flight model, one set of rules for a building site, the `Ledger`, and the knot of the core packages.
