# Step 12: War and Peace Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Kings have reasons for raids and wars, settlements are besieged and captured, and wars end.

**Architecture:** `KingWar` decides each day, and `Commander` decides each 5 seconds near and each 60 seconds far. Both only give orders of the core. Siege, occupation and peace are steps of the simulation.

**Tech Stack:** Java 25, JUnit, worldgen check harness, game tests.

**Spec:** D 1 (switches), 6, 12.2, 12.3, 13.7 (explosion); M 7.2 to 7.6, 8.1; W "Conquest", "Defeat", "Approval in war", "NPC kings and alliances".

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- A king needs a reason (shortage, land, revenge, weakness, alliance) and a probable victory.
- No NPC attack or raid in the first 10 days of a player king. No NPC declaration against a kingdom with no player online.
- Capture: defeat the defenders, then hold the town hall for one full day of real ticks (24,000). The clock stops when no player of a human kingdom is online. Aircraft and ships cannot hold.
- Peace: minimum 20 days. The war score limits the demands. No player becomes a subject.
- The commander knows only what its side can see.
- Ordinary soldiers do not destroy blocks.

## Review Focus

- The last settlement of a player falls: the player is an exile with the inventory, and no code has a kingdom without a capital.
- The attacker and an ally of the defender both stand at the town hall.
- A kingdom is annexed or revolts in the middle of a war.
- Two wars between the same kingdoms and their allies, with peace in one.
- The capital falls while a train, a messenger and a research timer run.

---

### Task 1: Reasons, demands and raids

**Files:** Create in `M/sim/kingdom/war/`: `WarReason.java`, `KingWar.java`, `VictoryChance.java`, `Demand.java`, `Raids.java`; tests. Modify `KingAi`, `KingOrder`, `KingOrders`, `Kingdom` data through `MilitaryState`.

**Produces:** `KingWar.decide(state, kingdom, KnownWorld, day) -> Optional<WarStep>` (`SendDemand, SendRaid, Declare, AskPeace`); `VictoryChance.of(own, enemy, distance, supply, allies) -> double` (from 50 fast far battles on a copy); `Raids.start`, `Raids.finish`.

- [ ] Tests: one for each of the 5 reasons; `noReasonMeansNoWar`; `lowChanceMeansNoWar` (below 0.6, aggressive below 0.5); `demandWaitsTwoDaysThenRaids`; `raidTakesGoodsAndGoesHome` (maximum 20 percent of one good); `thirdRaidBecomesAWar`; `noRaidInTheFirstTenDays`; `offlineKingdomGetsNoDeclaration`; `trapThatWasSeenIsExpected`; `victoryChanceChangesNoState`. Commit.

### Task 2: The commander

**Files:** Create in `M/sim/military/tactic/`: `Commander.java`, `KnownBattlefield.java`; data `civ_strategy/siege.json`; tests. Modify `Strategies`.

**Produces:** `Commander.decide(Army, KnownBattlefield, Personality, long tick) -> CommanderOrder(String strategyId, Map<Integer, Order>)`.

- [ ] Tests with fixed situations: `aggressiveCharges`, `carefulHolds`, `cleverAmbushes`; `failingStrategyChanges`; `hopelessBattleRetreats`; `unseenReserveIsNotUsed`; `offlinePlayerArmyGetsACommander`; `playerOrderReplacesTheCommander`; `supplyLineIsProtected`. Commit.

### Task 3: Siege

**Files:** Create in `M/sim/military/siege/`: `Siege.java`, `Sieges.java`; tests; `G/military/SiegeGameTest.java`. Modify `LinkStep`, `GunpowderFactory` data (explosive), `Blasts`.

**Produces:** `Sieges.advance(state, long ticks)`; `Siege.closed()` (each road, rail and dock is cut).

- [ ] Tests: `openDockKeepsTheCityFed`; `cityUsesItsFood`; `surrenderAfterFourToTenDays` for stored food of 4 to 10 days; `brokenGateOpensTheFront`; `wallMakesTheFarFrontNarrow`; `damagedBuildingStops`; `storedPowderExplodesWithTheBlockLimits`; `soldiersBreakNoBlocks`; `closedGateGivesAReason`. Commit.

### Task 4: Capture, occupation, rebellion, exile

**Files:** Create in `M/sim/military/siege/`: `TownHallClock.java`, `Occupation.java`; `C/hud/CaptureHud.java`; tests. Modify `Kingdoms`, `Revolt`, `Research.capture`, `Complexes`, `CitizenTargets` (exile).

**Produces:** `TownHallClock.advance(state, Presence, long realTicks)`; `Occupation.capture(state, winner, villageId)`.

- [ ] Tests: `oneFullDayCaptures`; `skippedNightDoesNotCount`; `defenderAtTheHallStopsTheClock` and `allyOfTheDefenderStopsIt`; `annexedKingdomLeavesItsWars`; `lostCapitalKeepsResearchTrainsAndMessengersValid`; `lonePlayerCapturesOnlyWithTheSwitch` (`lone_capture`); `offlineKingdomStopsTheClock`; `soldiersStillWinWhileItIsStopped`; `capturedSettlementHasLowApproval`; `garrisonOfOneForFifteenPreventsRebellion`; `factoriesWorkAt25PercentForFiveDays`; `flagSettlementWithoutAHallFallsAtTheFlag`; `lostCapitalMovesTheSeat`; `lastSettlementMakesAnExileWithItsInventory`; `defeatedNpcKingGoesToAFriend`; `civiliansIgnoreAnExile`. Commit.

### Task 5: Peace

**Files:** Create in `M/sim/kingdom/war/`: `Peace.java`, `WarScore.java`, `PeaceOffer.java`, `Prisoners.java`; `C/screen/section/PeaceView.java`; tests. Modify `DiplomacySection`, `RealmRequests`, `Approval` events.

**Produces:** `WarScore.of(War, kingdomId) -> int` (0 to 100); `Peace.offer(state, PeaceOffer) -> Result`, `accept`, `breakPeace`; terms `Land, Crowns, DailyGoods, FreePrisoners, WeaponLimit`.

- [ ] Tests: `demandAboveTheScoreIsRefused`; `peaceLasts20Days`; `earlyAttackCostsTrustWithAllKingdoms`; `prisonersGoHome`; `trappedBrokenSquadSurrenders`; `weaponLimitEndsAfter30Days`; `winnerAttackerStaysBelowTheOldApproval`; `winnerDefenderGetsAboveIt`; `npcKingAcceptsAFairOffer`; `peaceEndsTheWarForAllies`; `peaceInOneWarKeepsTheOtherWar`. Commit.

### Task 6: Player combat switch

**Files:** Modify `RuleMind`, `SoldierDriver`; test `G/military/PlayerCombatGameTest.java`.

- [ ] Tests: `heroUsesOnlyNormalHits`; `counterUsesAxesAgainstAShield`, `counterUsesShields`, `counterSlowsAStrongPlayer`, `counterCrossbowsShareOneTarget`; `switchChangesARunningFight`. Commit.

### Task 7: The world lives

**Files:** Create `G/worldgen/WarChecks.java`. Modify `docs/testing.md`, `docs/to-be-tested.md`.

- [ ] Check `twentyKingdoms200Days`, seeds 1 to 5: at least one war starts and one ends; no war is longer than 60 days; no kingdom is without a capital; no settlement is empty except after a capture; the median war count and the number of kingdoms are in the report. The mod tick p95 stays below 10 ms.
- [ ] Manual: the author plays one full war as attacker and one as defender, with a second player. Commit.

**Proof:** `twentyKingdoms200Days` passes with 5 seeds, and the author plays a full war.
