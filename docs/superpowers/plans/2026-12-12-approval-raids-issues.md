# Approval Consequences, Raids and Open Issues Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Close the spec gaps that plans 1 to 5 leave open, and close the open items in `docs/issues.md` that no other plan owns. After this plan, emigration really decreases the population, food comes from building effects, reputation decays, the hero and raid paths have tests, the bell is safe, and the core rejects bad input.

**Architecture:** Most tasks change the pure core in `sim/` and its unit tests. The adapter tasks change small classes in `village/`, `economy/`, `data/` and `command/`, each with a game test. No task adds a new package or a new dependency.

**Tech Stack:** Java 25, Fabric Loom 1.19.7, Minecraft 26.2 (Mojang mappings), Fabric API 0.161.1+26.2, owo-lib 0.13.1+26.2 (owo-config), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-06-civilizations-slice-design.md` (sections 5.5, 5.6, 5.8, 5.10, 6). Plans 1 to 5 are in `docs/superpowers/plans/`. Current state: `docs/state-of-the-mod.md`.

This is plan 6. **Plans 4 and 5 must be executed first.** This plan uses `Homes.assign`, `CitizenArrival`, `VillageEvents.raidDefended`, `RaidOutcomes` (plan 4) and `DailyAccount`, `Mood`, `CrowningFlow` (plan 5). Line numbers in this plan are from commit 39467b1. Find the code by name, not by line.

**Correction to `docs/state-of-the-mod.md`:** section 3 says that strikes, emigration and growth have no logic. That is not correct. `DailyStep.applyApprovalConsequences` sets `striking` below `strikeThreshold` and removes the citizen with the highest id below `emigrationThreshold`. `DailyStep.run` also adds a citizen when there are free beds and a food surplus. The real gaps are in Task 1. Task 10 corrects the state document.

**Out of scope here (by decision):**
- The ghost render with block models (issue "Ghost render"). It waits for a clear 26.2 render API. It stays in `docs/issues.md`.
- `Villages.ruledBy` with `findFirst`. The slice has one village for each ruler (spec non-goal). It stays in `docs/issues.md` for the layer after the slice.
- The items that the author must decide: the container rule, the daylight gamerule. Task 10 lists them again in `docs/issues.md` with a recommendation. No code changes for them.
- The legacy scan test with a generated world. `/place structure` records no structure references. It stays a manual check.

## Global Constraints

- Fabric, Minecraft 26.2, Java 25, Mojang mappings. Dependencies: Fabric API and owo-lib only.
- No Minecraft, Mojang or Fabric imports in `io.github.suhass3106.civilizations.sim` or `io.github.suhass3106.civilizations.ui.view` (`CoreIsolationTest`).
- All game logic runs on the logical server.
- Balance numbers live in owo-config, not in code. A new `SimConfig` component also goes into `CivConfigModel` and `ConfigMapping`. `CivConfigModelTest.defaultsMatchSimConfigDefaults` must pass.
- A new saved field gets an optional codec field with a default, so that old saves still load. `StateCodecsTest.missingOptionalFieldsUseDefaults` must pass.
- The simulation is deterministic. `SimulationTest.determinism` and the fast-forward equivalence tests must pass after each task.
- No code comments (CLAUDE.md). Checkstyle fails the build above `config/checkstyle/comment-baseline.txt`. Decisions go in ADRs in `docs/adr/NNNN-short-title.md` (use the next free number).
- Mod id `civilizations`. Base package `io.github.suhass3106.civilizations`. All `/civ` commands need permission level 2.
- When a task closes an item in `docs/issues.md`, remove that item in the same commit.
- Run Gradle with the wrapper (`./gradlew`). The JDK is set in `gradle.properties`.

## Review Focus

1. **Emigration is cancelled by growth.** At approval 19 with free beds and a food surplus, the current daily step adds a citizen and then removes the citizen with the highest id, which is the new one. The population never decreases. After Task 1, the population at low approval decreases by one each day. Test in Task 1.
2. **Near and far disagree after the food change.** Food production must depend only on the state, never on the order of a map that has no fixed order. Three single days must equal one three-day advance. Test in Tasks 1 and 2.
3. **Reputation decay runs in a village that the simulation skips.** `Simulation.advance` runs only RULED villages, but reputation matters only before the crowning. Decay must run for UNCLAIMED villages. Test in Task 3.
4. **Coins are lost or made at the bell.** A creative player withdraws with a full inventory, or a spectator uses the bell. The treasury change must equal the coins that the player gets. Test in Task 6.
5. **A bad datapack file stops the server or gives a negative buffer.** A bad file is skipped with a log line. The other files still load. Test in Task 8.

---

## File structure

```
src/main/java/io/github/suhass3106/civilizations/
  sim/
    DailyStep.java               growth rule, chronicle lines, food from effects (modify)
    Simulation.java              reputation decay at each day, labour check (modify)
    SimConfig.java               reputationDecayPerDay; foodPerFarmerField removed (modify)
    Village.java                 lastContact, stockpile capacity (modify)
    reputation/Reputation.java   apply with day, decay of a village (modify)
    reputation/Crowning.java     stockpile capacity from config (modify)
    debug/DebugActions.java      reputation with day (modify)
  persist/StateCodecs.java       lastContact, chronicle through log (modify)
  persist/DefinitionCodecs.java  non-negative min and buffer, one key table (modify)
  config/CivConfigModel.java, config/ConfigMapping.java (modify)
  data/BuildingDefinitions.java  sorted map (modify)
  village/HeroWatcher.java       no side effect in filter (modify)
  village/ReputationListeners.java  day of contact (modify)
  village/ContainerWatcher.java  settle on disconnect, menu check (modify)
  economy/SeatInteraction.java   spectators, overworld, overflow (modify)
  command/CivCommands.java       village resolution (modify)
  command/DebugOverlay.java      packet cap (modify)
  world/CivSavedData.java        save path (modify or ADR)
build.gradle                     guard for the check dependency (modify)
src/test/java/.../sim/*Test.java, persist/*Test.java
src/gametest/java/.../village/*GameTest.java, economy/BellGameTest.java, command/CivCommandsGameTest.java, data/BuildingDefinitionsGameTest.java
```

---

### Task 1: Core: emigration that works, chronicle lines, low-approval equivalence

**Files:**
- Modify: `sim/DailyStep.java`, `docs/issues.md`
- Test: `sim/DailyStepTest.java` (add), `sim/SimulationTest.java` (add)

**Interfaces:**
- Produces:
  - `DailyStep.run`: growth happens only when `approval.value() >= config.emigrationThreshold()`, there are free beds, and production is more than consumption. The new citizen gets the chronicle line `<name> arrived`.
  - `DailyStep.applyApprovalConsequences`: the strike rule is as before. Count the strikers before and after. When the count goes from 0 to more than 0, log `strike: <n> citizens`. When it goes from more than 0 to 0, log `strike ended`. The emigrant is the living citizen with the highest id, as before. Log `<name> left` before the removal.
  - No change to the order of the steps in `run`, except the growth condition.

- [ ] **Step 1: Write the failing tests:**
  - `DailyStepTest.noGrowthBelowEmigrationThreshold`: 3 idle citizens, a house with 10 beds, a farmer and a field with a surplus, approval 19 → after `run`, 1 citizen less than before.
  - `DailyStepTest.growthAtThreshold`: the same village at approval 20 → 1 citizen more. Use `config.emigrationThreshold()`, not the literal number.
  - `DailyStepTest.emigrantIsLogged`: approval 19 → the chronicle ends with `<name> left`, with the name of the removed citizen.
  - `DailyStepTest.arrivalIsLogged`: growth → the chronicle contains `<name> arrived` for the new citizen.
  - `DailyStepTest.strikeStartAndEndAreLogged`: 4 builders, approval 39 → `strike: 1 citizens`; approval 41 the next day → `strike ended`; a third day at 41 → no new strike line.
  - `SimulationTest.lowApprovalFastForwardEquivalence`: a RULED village with 6 idle citizens, no buildings, food 0 and the tax rate at the maximum, so that the target is below 20 (only the events factor is left); approval set to 15 → `advance` by 3 days in one call equals 3 single-day calls (`CivWorldState.equals`), and the living count went down.
- [ ] **Step 2: Run** `./gradlew test --tests '*DailyStep*' --tests '*SimulationTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement** the growth condition and the chronicle lines.
- [ ] **Step 4: Remove** the "Equivalence tests" item from `docs/issues.md`.
- [ ] **Step 5: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `fix(sim): emigration is not cancelled by growth; log arrivals, strikes and emigrants`.

### Task 2: Core: food from building effects

**Files:**
- Modify: `sim/DailyStep.java`, `sim/SimConfig.java`, `config/CivConfigModel.java`, `config/ConfigMapping.java`, `docs/issues.md`
- Test: `sim/DailyStepTest.java` (add), `sim/SimulationTest.java` and every test that uses `foodPerFarmerField` (update)

**Interfaces:**
- Produces:
  - `DailyStep.foodProduction(Village v, SimConfig c) -> long` keeps its name and signature (plan 5 `DailyAccount` and `Mood` call it). New rule:
    - Food buildings: each building in `v.buildings`, in ascending id, whose `v.buildingEffects.get(id)` has `foodPerDay > 0`. This includes legacy buildings.
    - Working farmers: living adults with job `FARMER` that are not striking. Their count is `f`.
    - Fill the food buildings in ascending id. Building `b` takes `filled = min(f_left, slots)` farmers, where `slots = max(1, effects.jobSlots())`.
    - `production = Σ floor(effects.foodPerDay() × filled / slots)`.
  - `SimConfig.foodPerFarmerField` is removed, with its field in `CivConfigModel` and its line in `ConfigMapping`.
  - `Building.WHEAT_FIELD` stays. Plan 4 `FarmFieldGoal` and `LegacyScan` use it.

- [ ] **Step 1: Write the failing tests** (`DailyStepTest`; the wheat field effects are `job_slots 2`, `food_per_day 12`, as in `wheat_field.json`):
  - `oneFarmerHalfField`: 1 farmer, 1 field → 6.
  - `twoFarmersFullField`: 2 farmers, 1 field → 12.
  - `extraFarmerGivesNothing`: 3 farmers, 1 field → 12.
  - `farmersFillLowestIdFirst`: 3 farmers, fields #4 and #2 → field #2 full, field #4 half → 18.
  - `legacyFieldCounts`: a legacy field with effects in `buildingEffects` → produces.
  - `buildingWithoutFoodGivesNothing`: 2 farmers, a house only → 0.
  - `strikingFarmerGivesNothing`.
- [ ] **Step 2: Run** `./gradlew test --tests '*DailyStep*'`. Expected: FAIL.
- [ ] **Step 3: Implement** the rule. Remove `foodPerFarmerField`. Update the tests that set it. Fixtures that add a field must also put its effects in `buildingEffects`.
- [ ] **Step 4: Remove** the "Food is not data-driven" item from `docs/issues.md`.
- [ ] **Step 5: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL, with the equivalence tests and `CivConfigModelTest`.
- [ ] **Step 6: Commit** `feat(sim): food production from building effects`.

### Task 3: Core: reputation decay with a last contact

**Files:**
- Modify: `sim/Village.java`, `sim/reputation/Reputation.java`, `sim/Simulation.java`, `sim/SimConfig.java`, `sim/debug/DebugActions.java`, `persist/StateCodecs.java`, `config/CivConfigModel.java`, `config/ConfigMapping.java`, `village/ReputationListeners.java`, `docs/issues.md`
- Test: `sim/reputation/ReputationTest.java` (replace the decay tests), `sim/SimulationTest.java` (add), `persist/StateCodecsTest.java` (extend)

**Interfaces:**
- Produces:
  - `Village.lastContact`: `Map<PlayerRef, Long>` (the day of the last reputation event). In `copy`, `equals`, `hashCode` and `StateCodecs.VILLAGE` (optional field `last_contact`, default empty).
  - `SimConfig.reputationDecayPerDay` = 10 (int). `CivConfigModel` gets the same field.
  - `Reputation.apply(Village v, PlayerRef p, int amount, long day)`: as before, and `v.lastContact.put(p, day)`.
  - `Reputation.decay(Village v, long day, SimConfig c)`: for each player in `v.reputation`, in key order of the UUID: when `lastContact` has no entry, put `day` and do nothing more. When `day − lastContact > reputationDecayDays`, move the value toward 0 by `reputationDecayPerDay`, and never past 0. A value of 0 stays. `v.heroes` does not change.
  - The old `Reputation.decay(Village, PlayerRef, long, SimConfig)` is removed.
  - `Simulation.advance`: at each tick where `tick % DAY_TICKS == 0`, for every village in ascending id (all statuses), `Reputation.decay(v, tick / DAY_TICKS, config)`. Do this before the daily step of the RULED villages.
  - `DebugActions` reputation set and add, and `ReputationListeners.record`, pass the day `state.lastTick / Simulation.DAY_TICKS`.

- [ ] **Step 1: Write the failing tests:**
  - `ReputationTest.noDecayInsideWindow`: contact at day 0, `decay` at day `reputationDecayDays` → no change.
  - `ReputationTest.decaysTowardNeutral`: 50 at day 0 → `decay` at day `reputationDecayDays + 1` → 40.
  - `ReputationTest.negativeDecaysUp`: −15 → −5 → 0 → 0.
  - `ReputationTest.contactResetsWindow`: `apply` at day 8 → `decay` at day 12 changes nothing.
  - `ReputationTest.missingContactStartsWindow`: a value with no `lastContact` → the first `decay` stores the day and keeps the value.
  - `ReputationTest.heroStaysEligible`: hero with reputation 0 → still `eligible`.
  - `SimulationTest.reputationDecaysInUnclaimedVillage`: an UNCLAIMED village with reputation 100 at day 0 → after `advance` to day 20, less than 100; one 20-day advance equals 20 single days.
  - `StateCodecsTest.fullStateRoundTrips`: set `lastContact`. `missingOptionalFieldsUseDefaults` still passes.
- [ ] **Step 2: Run** `./gradlew test`. Expected: FAIL.
- [ ] **Step 3: Implement** the interfaces. Update all callers.
- [ ] **Step 4: Remove** the "Reputation decay" item from `docs/issues.md`.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `feat(sim): reputation decays to neutral after days with no contact`.

### Task 4: Hero of the village and raid wiring

**Files:**
- Modify: `village/HeroWatcher.java`, `docs/issues.md`
- Test: `src/gametest/java/.../village/HeroGameTest.java`

**Interfaces:**
- Consumes: `RaidOutcomes.victory` and `RaidMixin` (plan 4 Task 8).
- Produces:
  - `HeroWatcher.markHero`: find the village with `Villages.containing`. Then `if (village.heroes.add(ref)) civ.markDirty()`. No side effect inside `filter`.

- [ ] **Step 1: Check** that `village/RaidOutcomes.java` and `mixin/RaidMixin.java` exist and that `RaidMixin` is in `civilizations.mixins.json`. If they do not exist, do plan 4 Task 8 first, as written there, and then continue here.
- [ ] **Step 2: Write the failing game tests** (`HeroGameTest`):
  - `heroEffectMakesPlayerEligible`: a discovered UNCLAIMED village with its centre in the test area; a mock player in range with `MobEffects.HERO_OF_THE_VILLAGE` → after `HeroWatcher.tick` on a tick that is a multiple of 100, `village.heroes` contains the player and `Reputation.eligible` is true with reputation 0.
  - `heroOutsideVillageIsIgnored`: the player is outside every village → `heroes` is empty for each village.
  - `heroInOtherDimensionIsIgnored`: the player is not in the overworld → no change.
  - `raidVictoryOnlyOnce`: call the mixin path twice for one raid (through `RaidOutcomes.victory` and the `@Unique` flag, as plan 4 Task 8 makes it) → one `raid_defended` event. If the flag cannot be reached from a game test, test `RaidOutcomes.victory` twice and assert that the event amount is the same after both calls (the event key replaces the old event).
- [ ] **Step 3: Run** `./gradlew runGameTest`. Expected: FAIL for the tests that need the fix.
- [ ] **Step 4: Implement** the `HeroWatcher` change.
- [ ] **Step 5: Remove** "`HeroWatcher` has no test" and "`HeroWatcher` has a side effect inside `filter`" from the "Reputation listeners" item in `docs/issues.md`.
- [ ] **Step 6: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 7: Commit** `fix(village): hero watcher without side effect in filter, with tests`.

### Task 5: Reputation listeners: tests and container fixes

**Files:**
- Modify: `village/ContainerWatcher.java`, `docs/issues.md`
- Test: `src/gametest/java/.../village/ReputationGameTest.java` (add)

**Interfaces:**
- Produces:
  - `ContainerWatcher.register`: on `ServerPlayConnectionEvents.DISCONNECT`, call `onMenuClosed(player)` first and then `forget(uuid)`. Thus a player who takes items and disconnects gets the penalty.
  - `ContainerWatcher.onMenuOpened`: accept the target only when the open menu has a slot whose `container` is the block entity at the target position, or is a `CompoundContainer` for which `contains(blockEntity)` is true. Else do not record it. This replaces the same-tick guess as the only check. Keep the tick and dimension check.

- [ ] **Step 1: Write the failing game tests** (in `ReputationGameTest`, with the existing fixture):
  - `tradeGivesReputation`: call the trade path (`ReputationListeners.onTrade` with a villager whose trading player is the mock player) → reputation goes up by the TRADE amount.
  - `wanderingTraderGivesNoReputation`: the same call with a wandering trader → no change. If the current code gives reputation for it, check spec 5.6: only villagers count. Fix the code.
  - `hurtVillagerLosesReputation` and `killGolemLosesReputation`: damage through `DamageSource` from the mock player → the HURT_VILLAGER and KILL_GOLEM amounts.
  - `takeThenDisconnectIsPenalised`: open a chest in the village, remove an item, then call the disconnect handler → the TAKE_FROM_CONTAINER amount.
  - `otherMenuSameTickIsIgnored`: use a chest, then open a menu that is not for that chest in the same tick (for example a crafting menu through `openMenu`), take nothing from the chest → no record, no penalty.
  - `disconnectClearsState`: after the disconnect, `onMenuClosed` for that player does nothing.
  - Change the surface test: compute the surface y with `level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)` in the test area, not a literal.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL for the disconnect and menu tests.
- [ ] **Step 3: Implement** the two `ContainerWatcher` changes.
- [ ] **Step 4: Remove** the closed parts of the "Reputation listeners" item from `docs/issues.md`. If the item has no parts left, remove the item.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `fix(village): container penalty on disconnect, menu check, listener tests`.

### Task 6: Bell: spectators, overworld, coin overflow

**Files:**
- Modify: `economy/SeatInteraction.java`, `docs/issues.md`
- Test: `src/gametest/java/.../economy/BellGameTest.java` (add)

**Interfaces:**
- Produces:
  - `SeatInteraction.useBlock` returns `PASS` with no change when the player is a spectator or the level is not the overworld.
  - `giveCrowns(ServerPlayer p, long coins)`: for each stack, add a copy with `p.getInventory().add`. When the inventory did not take the whole stack, or the player has infinite materials (creative), drop the part that was not stored at the feet of the player. The sum of the stored and dropped coins equals `coins` in every game mode. Find the stored count from the slot counts before and after the add, not from the stack that `add` changed.

- [ ] **Step 1: Write the failing game tests** (`BellGameTest`):
  - `spectatorCannotWithdraw`: a ruler in spectator mode sneaks and uses the bell with an empty hand → the treasury does not change.
  - `bellOutsideOverworldDoesNothing`: if a game test cannot use a second dimension, call `useBlock` with a level whose dimension is not the overworld through the test helper; else skip this test and add a manual check line to Task 10.
  - `creativeWithdrawWithFullInventoryDropsCoins`: a creative ruler with a full inventory withdraws 64 → 64 crowns exist as item entities near the player, and the treasury went down by 64.
  - `smallBalanceWithdraw`: treasury 5 → the player gets 5 crowns, the treasury is 0.
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the checks and the overflow rule.
- [ ] **Step 4: Remove** the closed parts of the "Bell" item from `docs/issues.md`. Keep the `ruledBy` part.
- [ ] **Step 5: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit** `fix(economy): bell refuses spectators and other dimensions, keeps overflow coins`.

### Task 7: Core: input checks, stockpile capacity, chronicle size, missing tests

**Files:**
- Modify: `sim/Simulation.java`, `sim/reputation/Crowning.java`, `persist/StateCodecs.java`, `docs/issues.md`
- Test: `sim/SimulationTest.java`, `sim/reputation/CrowningTest.java`, `persist/StateCodecsTest.java`, `sim/SimClockTest.java`, `sim/VillagesTest.java`, `sim/ApprovalTest.java` or the test that holds the restore cases (add)

**Interfaces:**
- Produces:
  - `Simulation.setLabourMultiplier`: throws `IllegalArgumentException` when the value is not finite or is `<= 0` (`!Double.isFinite(m) || m <= 0`).
  - `Crowning.crown`: sets `village.stockpile.setCapacity(config.stockpileBaseCapacity())`, so that the capacity comes from the loaded config before the first building completes. `Village` keeps its field default for villages that are not crowned.
  - `StateCodecs.VILLAGE` decode: add the chronicle entries through `v.log(entry)`, so that a load never keeps more than `CHRONICLE_SIZE` entries.

- [ ] **Step 1: Write the failing tests:**
  - `SimulationTest.labourMultiplierRejectsNaNAndInfinity`: `NaN`, `POSITIVE_INFINITY` → `IllegalArgumentException`; the old value stays.
  - `CrowningTest.stockpileCapacityFromConfig`: a config with `stockpileBaseCapacity` 999 → after `crown`, capacity 999.
  - `StateCodecsTest.longChronicleIsCut`: encode a village, add 30 chronicle entries to the encoded data (or build the data by hand), decode → 20 entries, the last 20.
  - `SimClockTest.pauseStopsTime` and `SimClockTest.backwardClockDoesNothing` (as the issue names them; read `SimClock` for the exact API).
  - The four-argument restore test (find the `restore` method with four parameters, and round-trip all four values).
  - `VillagesTest.containingPrefersLowerIdOnTie` (two villages at the same distance) and `VillagesTest.severalVillagesPickNearest`.
  - `StateCodecsTest.deadCitizenRoundTrips`: a citizen with `dead = true`.
- [ ] **Step 2: Run** `./gradlew test`. Expected: FAIL for the first three. The others can pass at once: they close missing coverage.
- [ ] **Step 3: Implement** the three changes.
- [ ] **Step 4: Remove** the "Labour multiplier", "Missing tests", "Chronicle size" and "Stockpile base capacity" items from `docs/issues.md`.
- [ ] **Step 5: Run** `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `fix(sim): reject bad labour multiplier, config stockpile at crowning, cut long chronicle`.

### Task 8: Building definitions: validation, order, holder ADR

**Files:**
- Modify: `persist/DefinitionCodecs.java`, `data/BuildingDefinitions.java`, `docs/issues.md`
- Create: `docs/adr/NNNN-static-building-definitions-holder.md`
- Test: `persist/DefinitionCodecsTest.java` (add), `src/gametest/java/.../data/BuildingDefinitionsGameTest.java` (add)

**Interfaces:**
- Produces:
  - `DefinitionCodecs`: a requirement `min` below 0 and a `buffer` below 0 give a codec error. The known type keys are in one place: one `Map<String, String>` from key to kind, or one set for each kind, used by both the `validate` call and the switch. Remove the second list.
  - `BuildingDefinitions`: `byId` is an unmodifiable sorted map (`Collections.unmodifiableSortedMap(new TreeMap<>(next))`), so the order is the id order.

- [ ] **Step 1: Write the failing tests:**
  - `DefinitionCodecsTest.negativeMinIsRejected`, `negativeBufferIsRejected`.
  - `DefinitionCodecsTest.unknownTypeKeyIsRejected` (still passes after the key table change).
  - `BuildingDefinitionsGameTest.badFileIsSkipped`: a reload with one good and one bad JSON → the good one loads, the bad one is absent, and no exception reaches the caller. Use the reload listener's apply method with an in-memory resource map, if the class allows it. Else unit-test the parse step that takes the map.
  - `BuildingDefinitionsGameTest.idMismatchIsSkipped`: a file whose `id` does not match its path.
  - `BuildingDefinitionsGameTest.idsAreInOrder`: the key order of the loaded map is sorted.
- [ ] **Step 2: Run** `./gradlew test runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the checks, the single key table and the sorted map.
- [ ] **Step 4: Write the ADR**: `CivilizationsMod.DEFINITIONS` is a static holder because the Fabric resource reload listener is registered once at mod init, before a server exists. Single player has one server at a time. The holder is replaced as a whole on each reload, so a reader never sees a half-loaded map. Move it to a per-server object when the mod supports more than one server in one JVM.
- [ ] **Step 5: Remove** the "Definitions" item from `docs/issues.md`.
- [ ] **Step 6: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 7: Commit** `fix(data): validate definition numbers, one key table, stable order`.

### Task 9: Commands, overlay, build guard, save path

**Files:**
- Modify: `command/CivCommands.java`, `command/DebugOverlay.java`, `build.gradle`, `world/CivSavedData.java` (only if Step 5 finds an API), `config/CivConfigModel.java`, `docs/issues.md`
- Test: `src/gametest/java/.../command/CivCommandsGameTest.java` (add)

**Interfaces:**
- Produces:
  - `CivCommands.onVillage` catches only `Refusal`. Each place that throws `IllegalStateException` for a user error (for example `Crowning.crown`) is wrapped at the call site, where the message is known, and turned into a `Refusal`. An unexpected `IllegalStateException` reaches the command framework and is logged.
  - `CivCommands.defaultVillage`: the ruled village, else the nearest village within `commandVillageRange` blocks (config, default 128). None → red `no village nearby`.
  - The `crown` command with no village argument uses the nearest village in range, not `ruledBy` first. A player who already rules gets the red reason from the crown flow (`player already rules a kingdom`).
  - `DebugOverlay`: at most `overlayMaxParticlesPerTick` particles for each player in one tick (config, default 256). Stop the outline when the cap is reached.
  - `build.gradle`: the `check` block fails the configuration with a clear message when no dependency name contains `runGameTest`. For example: compute the filtered set; if it has the same size as the original set, `throw new GradleException('check no longer depends on runGameTest: update this block')`.

- [ ] **Step 1: Write the failing game tests** (`CivCommandsGameTest`). Each test sets its own state and removes it at the end, so no test leaks into another (fix the `advance` test that leaks one day: reset `state.lastTick` and the clock at its end, or use a fresh village):
  - `noVillageNearbyIsRed`: no village within range → return 0, the failure text is `no village nearby`.
  - `consoleSourceNeedsExplicitVillage`: the server source with no village argument → red reply, no exception.
  - `repSetAndAdd`, `approvalSet`, `advanceWithTicks`, `advanceOverLimitIsRefused`, `explicitVillageId`.
  - `crownWhileRulingGivesReason`: the player rules village 1 and stands at village 2 → red `player already rules a kingdom`.
  - `overlayIsCapped`: overlay on for a village with a large radius → particles sent in one tick are at most the cap (count through a test hook or the server level's particle packets, whichever the test fixture supports).
- [ ] **Step 2: Run** `./gradlew runGameTest`. Expected: FAIL.
- [ ] **Step 3: Implement** the command, overlay and Gradle changes. Add the two config fields to `CivConfigModel`; they are adapter numbers, not `SimConfig` numbers.
- [ ] **Step 4: Check the guard:** rename `runGameTest` in the filter string to `runGameTestX` locally, run `./gradlew help`, and confirm that it fails with the message. Change it back. Do not commit the broken version.
- [ ] **Step 5: Save path:** read the 26.2 `SavedDataStorage` API. If it has a method that returns the file of a `SavedDataType`, use it in `CivSavedData.load`. If it has none, keep the code and add one line to ADR 0001 (`docs/adr/0001-saved-data-fix-type.md`): the path is built by hand only to detect a file that exists but did not load.
- [ ] **Step 6: Remove** the closed parts of the "Commands", "Build guard" and "Save path" items from `docs/issues.md`. The `VillagerConversion.records` part closes with plan 4 Task 5 (`prepare` uses the config); remove it if `records` no longer exists.
- [ ] **Step 7: Run** `./gradlew build runGameTest`. Expected: PASS.
- [ ] **Step 8: Commit** `fix(command): narrow refusals, village range, overlay cap, build guard`.

### Task 10: Issues and state document

**Files:**
- Modify: `docs/issues.md`, `docs/state-of-the-mod.md`

- [ ] **Step 1: Close** the "Placement HUD" item: ADR 0002 (`docs/adr/0002-config-snapshot-at-server-start.md`) already records that config changes take effect at the next server start. Replace the item with a reference to the ADR, or remove it.
- [ ] **Step 2: Rewrite** the author items, each with the question, the options and one recommendation:
  - Container rule: (a) keep the net count, (b) count only items that the player moves into the player inventory, (c) no penalty for containers that a hopper touches. Recommendation: (b), because it has no false penalty for a hopper drain or for the player's own smelted output.
  - Daylight gamerule: (a) the simulation stops when `advance_time` is off (now), (b) the simulation uses the server tick count when the daylight cycle is off. Recommendation: (a), and write it in an ADR, because a frozen day is a player choice and approach A needs one time source.
  - Strike feedback: strikers count as not employed, so the employment factor drops by at most `strikeFraction × employment weight` (5 points with the defaults). Confirm that this bounded extra drop is wanted (spec 7: "increasing problems at low approval").
- [ ] **Step 3: Update** `docs/state-of-the-mod.md`: section 3 row 5.5 (strikes, emigration and growth exist; emigration works after Task 1; food is data-driven), section 4 (remove the closed items), and the plan table (add plan 6 with its commits).
- [ ] **Step 4: Manual check** in `runClient` (record the result in `docs/state-of-the-mod.md`):
  1. Crown a village. Set the tax rate to the maximum and `/civ approval set 15`, then `/civ sim advance 1 days` three times. `/civ citizen list` shows fewer citizens each day. The chronicle shows `<name> left` three times.
  2. At approval 35, the chronicle shows `strike: <n> citizens`. At approval 60 the next day, `strike ended`.
  3. Earn reputation in a second village, then stay away for more than `reputationDecayDays` (`/civ sim advance`). The reputation in that village goes down.
  4. In creative mode, fill the inventory and withdraw at the bell. The coins drop at your feet.
- [ ] **Step 5: Commit** `docs: close plan 6 issues and update the state of the mod`.
