# Open Items Report (2026-12-26, evening)

This report lists the work that is open after the models, the balance, the sea battles and the economy of the NPC kings. It is newer than [open-items-report-2026-12-26.md](open-items-report-2026-12-26.md).

The column "Source" shows how sure an item is:

- **Checked:** a test, a measurement or a look at the code on 2026-12-26 showed it.
- **Notes:** the item comes from [issues.md](issues.md), an older report or a plan. Nobody checked it again for this report. It is possibly complete.

## Summary

| Area | Most important open item |
|---|---|
| Game progress | No kingdom and no player can reach the modern era |
| Features | The balloon has no site, and no unit clears mines |
| Speed | The multiplayer load is above its limits |
| Tests | 12 unit tests and 1 game test fail |
| Author | 453 playtests are open |

**Recommended order:** first the 12 unit tests that fail and the settlements without food, because these can hide real defects. Then the laboratory, because it blocks an era.

## 1. Items that block a part of the game

| Item | Detail | Source |
|---|---|---|
| Modern era | The topic `electronics` needs level 2 of the laboratory. Only level 1 exists. The author parked this work on 2026-12-26. | Checked |
| Docks of kings | A king does not search for a coast. A king near water can stay without a dock. | Checked |
| Settlements without food | Some settlements that an NPC king founds have no food, but they do not end. | Notes |
| Far settlements | They do not grow, because growth works only in a loaded area. | Notes |

## 2. Features that are missing or not complete

| Item | Detail | Source |
|---|---|---|
| Balloon | The unit exists. No building file for the balloon site and no code for the flight on a rope exist. | Checked |
| Mines | No unit clears mines. | Checked |
| Mines of kings | NPC kings do not lay mines. | Notes |
| Corner of a trench | The structure `trench_corner` exists, but no building uses it. | Checked |
| Telegraph pole | The structure `telegraph_pole` exists. The game puts two fences and an iron bar in its place. | Checked |
| Professional soldiers | The topic has no effect on the behaviour of soldiers. | Notes |
| Empty tank | A craft that a player drives does not become slow without fuel. | Notes |
| Submarines | A player near a submarine under water can see it. | Notes |
| Gunsmith | The shop does not sell the rifle, the revolver and the machine gun. | Notes |
| Airfields | An airfield needs a flat area of 96 by 48 blocks. A town on hills possibly never gets one. | Notes |
| Weaker kings | They do not look for allies and do not buy weapons. | Notes |
| War plans | They show only as text of a command, not on the war screen. | Notes |
| Closed votes | No message shows the final result. | Checked |
| Turrets | The turrets of the craft of NPC kings always point forward. | Checked |

## 3. Speed

| Item | Measured | Limit | Source |
|---|---|---|---|
| Multiplayer, p95 of the mod tick | 19.783 ms | 16.7 ms | Notes |
| Multiplayer, longest mod tick | 299.045 ms | 100 ms | Notes |
| Multiplayer, data for each player after the join | 64.91 kB/s | 5 kB/s | Notes |
| One tick when many kingdoms started | 27.9 s, cause not known | None | Notes |
| One tick of the test with 240 soldiers | 189 ms, cause not known | The test permits one slow tick | Checked |
| Search for near enemies with many armies | Slow with 20 kingdoms at war | None | Notes |

The test with 240 soldiers passes. Its p95 is 15.49 ms, and the limit is 30 ms.

## 4. Tests

These unit tests fail. All of them failed before this work.

| Test | Failures |
|---|---|
| `UpgradesTest` | 7 |
| `ZonesTest.farAndNearBattleOfAllDomainsAgree` | 1 |
| `ZonesTest.costOf240SoldiersAnd20Craft` | 1 |
| `OutpostEconomyTest.woodOfAForestArrivesHome` | 1 |
| `SeaSightTest.destroyerFindsASubmarineForItsFleet` | 1 |
| `CombinedArenaTest.requestsWinAtLeast65PercentOfTheBattles` | 1 |

Other open items:

- **Checked:** the game test `army_life_game_test_strategy_needs_its_topic` expects 13 strategies, but 14 exist. The author must approve a change of this test.
- **Checked:** the battles of three ships against three have no complete measurement after the last change. `FleetPairsCheck` exists.
- **Checked:** a near battle of two destroyers takes 884 ticks, and a far battle takes 651 ticks. The permitted difference is 25 percent of the near value.
- **Checked:** no test covers the claim of a far king and the refusal of a dock on dry land.
- **Checked:** `EraEconomyTest` runs 200 days, so it does not prove the machine era. Set `CIV_ERA_DAYS=900` for a long run.
- **Notes:** some game tests fail at random in a full run.

The sailing warships agree now: 1,286 ticks in a near battle and 1,251 ticks in a far battle, one ship against one.

## 5. Railways

All items in this part come from the notes.

- A detour on a steep climb is often two times longer than necessary.
- Some tight curves fail in the middle of a route.
- Old tracks and tunnels are too narrow for the larger trains.
- A train can go through the edge of a station platform.

## 6. Work for the author

- **Playtests:** `docs/to-be-tested.md` has 453 open checks. Nobody looked at the new models and the new screens in the game with these checks.
- **Multiplayer:** play with 2 players, and then with 8 players.
- **Eras:** decide between the later days and lower prices for metal and topics.

| Era | Day in the test world | Limit of plan 21 |
|---|---|---|
| Gunpowder | 53 to 57 | 60 |
| Industrial | 145 to 161 | 120 |
| Machine | 415 to 462, measured before the last changes | None |
| Modern | Not reached | 300 |

## 7. Repository

- `main` has commits that are not on GitHub.
- Old worktrees and the stash `wip-blocksmith-and-models` still exist. The models of the stash are in `main`. Remove them only when the author agrees.
