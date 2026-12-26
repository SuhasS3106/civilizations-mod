# Step 20: Large Multiplayer Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Eight players in shared kingdoms vote, share the command and fight two battles of 200 soldiers on one server, inside the time limits.

**Architecture:** A vote is a record in the save. The simulation closes it and calls the existing services for war, peace and the ruler. The roles of `Roles` become a table of rights that the ruler can change. Simulated clients measure the load before people test it.

**Tech Stack:** Java 25, Fabric, JUnit, game tests, the benchmark commands.

**Spec:** M 8.1, 8.4 and row 18 of M 10 in the [master plan](../specs/2026-12-23-military-master-plan.md); D 10 of the [author decisions](../specs/2026-12-24-war-engine-author-decisions.md); [decision 2](../specs/2026-12-26-author-decisions.md).

**Gate:** Step 19 is complete. Tasks 1, 2, 3 and 5 can start now. Task 4 needs the Army tab of [step 10](2026-12-26-war-engine-10-army-screens.md).

`J` = `src/main/java/io/github/suhass3106/civilizations`, `C` = `src/client/java/io/github/suhass3106/civilizations/client`, `T` = `src/test/java/io/github/suhass3106/civilizations`.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- A vote is only for war, peace and the choice of the ruler. Orders in a battle come from the role.
- If two players give orders to one squad, the higher role wins. With the same role, the newest order wins. The screen shows who gave the order.
- The clock at the town hall stops if no player of a human kingdom is online. The enemy can win battles but cannot take the last settlement. NPC kings do not declare war on an offline kingdom.
- The server decides everything. A client sends wishes only.
- Budgets of M 8.4 on the computer of the author: the p95 of the mod tick is below 16.7 ms, and one tick is never above 100 ms.

## Decisions of the agent

- A kingdom with one member has no vote: the ruler decides. This keeps single-player unchanged.
- A vote is open for one Minecraft day (24,000 ticks) of server time. It closes early when the result cannot change. It needs more yes than no, and at least half of the members who were online in the last three real days. A tie means no.
- Each member has one vote. The ruler has no additional vote, but breaks a tie for peace.
- The ruler can always start a defence. A vote for war is necessary only to attack.
- A ruler who was offline for seven real days can be replaced by a vote without the ruler.
- `governance` gets the value `council`. A kingdom with the value `monarchy` and two or more members changes to it, except if the ruler sets the option "The ruler decides alone" when the kingdom starts.

## Review Focus

- A player votes, leaves the kingdom, and joins again: one vote counts, or none if the player is not a member at the end.
- Two votes for a war against the same kingdom, or a vote for a war that has already started: one result only.
- The only ruler leaves the server for a long time during a siege: the kingdom can still decide, and the last settlement is safe.
- A member loses the role while an order is on its way: the server refuses it.
- The server stops during a vote: the vote continues with the correct time after the start.

---

### Task 1: Members and rights

**Files:** Create `J/sim/kingdom/Right.java`, `Rights.java`, `Members.java`; `T/sim/kingdom/RightsTest.java`. Modify `Kingdom`, `Role`, `J/sim/military/Roles.java`, `J/persist/StateCodecs.java`, each payload handler that changes a kingdom.

**Produces:** `enum Right { BUILD, TAXES, RESEARCH, TRAINS, RECRUIT, ORDER_ALL, ORDER_OWN, DIPLOMACY, SUPPLIES, INVITE, ROLES }`; `Rights.has(CivWorldState state, int kingdomId, PlayerRef player, Right right)`; `Rights.set(state, kingdomId, giver, Role role, Right right, boolean allowed)`; `Members.invite`, `accept`, `leave`, `remove`, `of(state, kingdomId)`; `record Member(PlayerRef player, Role role, long lastSeenMillis)`.

- Default rights: RULER has all. GENERAL has ORDER_ALL, RECRUIT and SUPPLIES. CAPTAIN has ORDER_OWN and SUPPLIES. MEMBER has BUILD.
- The rights ROLES and INVITE of the ruler cannot be removed. A player is a member of one kingdom only. An invitation ends after one day.
- [ ] Tests: `singlePlayerHasAllRights`; `defaultRightsOfEachRole`; `rulerRemovesARight`; `rulerCannotLockItselfOut`; `memberOfOneKingdomOnly`; `lastRulerWhoLeavesGivesTheCrown` (to the highest role, then to the oldest member); `oldSaveHasItsRulers`; `eachPayloadChecksItsRight` (one line for each payload in `RealmPayloads`). Commit.

### Task 2: Votes

**Files:** Create `J/sim/kingdom/vote/Vote.java`, `Votes.java`, `Ballot.java`; `T/sim/kingdom/vote/VotesTest.java`. Modify `CivWorldState`, `StateCodecs`, `Simulation`, `ArmyCommands.declare`, `PeaceCommands`, `Wars`.

**Produces:** `record Vote(int id, int kingdomId, Subject subject, int otherKingdomId, Optional<PlayerRef> candidate, List<PeaceTerm> terms, long endsAt, Map<PlayerRef, Ballot> ballots)` with `Subject { WAR, PEACE, RULER }` (use the existing type of the peace terms); `Votes.open(...)`, `Votes.cast(state, voteId, player, ballot)`, `Votes.step(state, tick)`, which returns the closed votes with their results.

- [ ] Tests: `oneMemberDecidesAtOnce`; `moreYesThanNoStartsTheWar`; `tieMeansNoWar`; `rulerBreaksATieForPeace`; `tooFewVotesMeansNo`; `voteEndsEarly`; `changedVoteCountsOnce`; `playerWhoLeftDoesNotCount`; `secondVoteOnTheSameSubjectIsRefused`; `defenceNeedsNoVote`; `absentRulerIsReplaced`; `voteSurvivesSaveAndLoad`. Commit.

### Task 3: Offline kingdoms

**Files:** Modify `PlayerPlaces`, the clock of the town hall (`TownHallClock`), `KingWar`, `Occupation`; tests.

- A player in the Nether or the End counts as online. This closes the open item in `docs/issues.md`.
- When the last member of a kingdom leaves, a siege continues, but the clock stops. The commander AI defends. If a player leaves during a battle within 128 blocks, the clock stops only after five minutes, so that nobody leaves to save a town.
- [ ] Tests: `clockStopsWithoutAMember`; `netherCountsAsOnline`; `leavingInABattleDoesNotStopTheClockAtOnce`; `lastSettlementIsSafe`; `npcKingDoesNotAttackAnOfflineKingdom`; `membersOfAnAllyDoNotCount`. Commit.

### Task 4: Screens

**Files:** Create `C/screen/section/MembersSection.java`, `C/screen/VoteScreen.java`, `C/toast/VoteToast.java`; `J/ui/view/MemberViews.java`; `J/network/MemberPayloads.java`. Modify `ViewPart`, `RoyalScreen`, `ArmySection`, `en_us.json`.

- The Members tab shows each member, the role, the armies and the last time online. The ruler gives roles, selects an army for a captain, and changes the rights in a table of roles and rights.
- A new vote shows a toast. The vote screen shows the subject, the time that remains, the result until now and the two buttons. The Army tab shows who gave the last order.
- [ ] Tests: `memberSeesNoButtonsOfTheRuler`; `voteScreenShowsTheResultAfterMyVote`; `lostRightHidesItsButton`; `eachTextHasATranslation`. Commit.

### Task 5: Load with eight players

**Files:** Create `J/military/bench/ManyPlayersBench.java`; `docs/multiplayer-load-report.md`. Modify the benchmark commands and `RealmDelta` where the measurement shows a need.

- The benchmark makes eight fake players in four kingdoms, 20 NPC kingdoms, two near battles of 200 soldiers 2,000 blocks apart, and 10 far battles. It runs for 6,000 ticks, five times. It measures the mod tick (p50, p95, maximum), bytes for each player and second, and saved size.
- Limits: mod tick p95 below 16.7 ms; maximum below 100 ms; less than 60 kB for each player and second in a battle, and less than 5 kB in peace.
- [ ] Measure first and write the report. Correct only what is above a limit, the largest part first. Probable parts from `docs/issues.md`: the search of `Encounters` and `TownHallClock` through all pairs of armies, and `KingdomActivation`, which took 27.9 seconds in one tick.
- [ ] Unit test `armiesAreFoundByCell`: 200 armies in 40 kingdoms take less than 0.5 ms for each search, with the same result as the old search. Commit.

### Task 6: Abuse and lost connections

**Files:** Create `src/gametest/.../network/HostileClientGameTest.java`. Modify the payload handlers.

- Each payload has a limit of its size and its number for each second. A wrong id, a number that is not finite, a text that is too long and a payload of a player without a kingdom are refused and logged one time each minute.
- [ ] Game tests: `foreignSquadOrderIsRefused`; `infiniteCoordinateIsRefused`; `floodIsRefused`; `voteForAnotherKingdomIsRefused`; `driverWhoDisconnectsLeavesTheCraftSafe`; `playerWhoJoinsInABattleGetsTheFullView`. Commit.

### Task 7: The proof with people

- [ ] Full build and all game tests.
- [ ] Write a test script in `docs/to-be-tested.md` for two players, then for eight: join a kingdom, vote for a war, share an army, leave during a siege, choose a new ruler.
- [ ] Start a server and the clients, and tell the author what to test. The agent does not play the game.
- [ ] Write the results, the rulings and the open parts in the index. Commit.

**Proof:** a server with eight players and two battles of 200 soldiers stays in the limits.
