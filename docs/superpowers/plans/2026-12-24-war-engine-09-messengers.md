# Step 9: Messengers and Sleep Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** In eras 1 and 2, news and far orders travel with a person who can die, and an attack that the player knows about prevents sleep.

**Architecture:** A `Message` is a record with a carrier and a route of plan 8. Each kingdom has a book of reports. The screens read the book for a settlement that is attacked or cut off, and the live state for all others.

**Tech Stack:** Java 25, JUnit, Fabric sleep events, game tests.

**Spec:** D 3, 4; W "Information".

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- A message arrives in a radius of 32 blocks of the player, or inside the walls of the capital. News in the capital arrives at the player at each distance.
- The messenger goes to the player if the player is in the kingdom. If not, to the capital.
- The sender sends a second messenger after two times the normal travel time without an answer.
- In peace, the numbers of the economy are live. The only sign of a cut-off place is "No news from <settlement>".
- Orders with the horn in range work at once. The travel method comes from the era data, so telegraph and radio add data later.
- Rest takes approximately 1 minute (1,200 ticks), removes fatigue, and does not skip the night. Damage from no sleep never goes below 6 health.

## Review Focus

- The player logs out while a messenger is on the way: the message goes to the capital.
- The screen, the map, the HUD and the commands must not show the truth by a different way.
- Two messages arrive in the wrong order: the newer report stays.
- Two rulers: the message arrives at each ruler, and both get the same news.
- One player sleeps and a different player of the server has an attack.

---

### Task 1: Messages

**Files:** Create in `M/sim/military/news/`: `Message.java`, `Messages.java`, `Report.java`, `ReportBook.java`, `TravelMethod.java`; `Job.MESSENGER`; tests; `docs/adr/0074-news-travels.md`. Modify `MilitaryState`, `MilitaryCodecs`, `JobTargets`, `EraType` (`travel_method`), `Simulation`.

**Produces:** `Message(int id, int kingdomId, Kind kind, SoldierId carrier, March march, Report report, Order order, long sentTick, boolean secondTry)` with `ORDER, NEWS, ANSWER`; `Messages.send(state, ...) -> Result`, `advance(state, PlayerPlaces, long ticks)`, `killed(state, SoldierId, PlayerRef killer)`; `record Report(int villageId, long tick, Map<String, Long> goods, int citizens, int soldiers, String event)`; `ReportBook.latest(kingdomId, villageId)`.

- [ ] Tests: `messageArrivesIn32Blocks`; `messageArrivesInsideTheCapital`; `newsInTheCapitalReachesAFarPlayer`; `playerOutsideTheKingdomMeansTheCapital`; `roadAndTrainMakeItFaster`; `deadMessengerLosesTheMessage`; `killerCanReadIt`; `secondMessengerAfterTwoTimesTheTime`; `olderReportDoesNotReplaceANewerOne`; `noMessengerInTheTownHallMeansAReason`; `orderFromTheMapArrivesLate`; `radioArrivesAtOnce` (era `machine`); `offlineRulerGetsTheNewsAtTheNextLogin`; `logoutSendsTheMessengerToTheCapital`; `eachRulerGetsTheSameNews`. Commit.

### Task 2: The messenger in the world

**Files:** Create `M/military/MessengerBodies.java`, `G/military/MessengerGameTest.java`, a message item `civilizations:message`. Modify `CitizenLooks`, `WorkSpots`, `CivItems`.

- [ ] Game tests: `loadedMessengerHasABody`, `unloadedMessengerIsANumber`, `killedMessengerDropsItsMessage`, `alliedPlayerCarriesAMessage` (gives it at the town hall), `enemyReadsTheMessageItem`. Commit.

### Task 3: What the player can know

**Files:** Create `M/realm/KnownState.java`, `M/ui/view/ReportAge.java`; tests `KnownStateTest`, `ViewSyncGameTest` additions. Modify `ViewSync`, `RealmViews`, `ResourceBarSync`, `Notifications`, `Sections`, `en_us.json`.

**Produces:** `KnownState.of(state, PlayerRef, PlayerPlaces) -> CivWorldState` view for the screens: a frozen village for each settlement that is attacked or cut off and has no player at the place; `ReportAge.text(long ticks)`.

- [ ] Tests: `peaceIsLive`; `attackedSettlementShowsTheLastReport`; `panelShowsTheAge`; `playerAtThePlaceSeesTheTruth`; `resourceBarsUseTheReport`; `noNewsIsTheOnlySign` (no toast, no colour, no command output for a player that is not an operator); `settlementIsLiveAgainAfterTheSiege`. Commit.

### Task 4: Statistics of an enemy squad

**Files:** Create `M/sim/military/news/SquadSight.java`, `C/hud/SquadStatsHud.java`; tests. Modify `CivKeys` (`squad_stats`), `CivPayloads`.

- [ ] Tests: `sizeIsApproximate` (rounded to 5), `scoutGivesTheExactSize`, `unseenSquadHasNoStatistics`, `stateIsSteadyShakenOrBroken`, `mapShowsOnlyStatistics`. The server sends the values only when it confirms the line of sight. Commit.

### Task 5: Sleep

**Files:** Create `M/sim/military/Fatigue.java`, `M/village/SleepRules.java`, `C/hud/TiredEdges.java`; tests `FatigueTest`, `G/village/SleepRulesGameTest.java`. Modify `CivilizationsMod`, `WorldTimeFollower` or `TimeDriver`, `en_us.json`.

**Produces:** `Fatigue.stage(long ticksAwake) -> int` with limits 3, 4, 5 and 6 days; `SleepRules.refusal(ServerPlayer) -> Optional<Component>` (empty: the player can sleep).

- [ ] Tests: `knownAttackStopsSleep` and `unknownAttackDoesNot`; `restForOneMinuteRemovesFatigue`; `restDoesNotSkipTheNight`; `messageWakesTheSleeper`; `marchesContinueInASkippedNight`; `battleIgnoresTheSkip`; `townHallClockCountsRealTicksOnly`; one test for each row of the table in D 4; `damageStopsAtSixHealth`; `noNausea`; `creativePlayerGetsNoFatigue`; `attackOnOneKingdomDoesNotStopTheSleepOfOtherPlayers`. Commit.

**Proof:** in a game with two players, one player kills a messenger, reads the message, and the ruler sees "No news from" after that.
