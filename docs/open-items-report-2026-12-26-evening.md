# Open Items Report (2026-12-26, evening)

This report lists the work that is open after the models, the balance, the sea battles and the economy of the NPC kings. It is newer than [open-items-report-2026-12-26.md](open-items-report-2026-12-26.md).

The column "Source" shows how sure an item is:

- **Checked:** a test, a measurement or a look at the code on 2026-12-26 showed it.
- **Notes:** the item comes from [issues.md](issues.md), an older report or a plan. Nobody checked it again for this report. It is possibly complete.

## Summary

| Area | Most important open item |
|---|---|
| Repository | 139 changed files and approximately 40 new files are not committed |
| Game progress | No long run shows that an NPC kingdom reaches the modern era |
| Features | A king does not search for a coast, and squads ignore some targets of an order |
| Speed | The multiplayer load is above its limits |
| Tests | 4 unit tests and 1 game test fail |
| Author | 463 playtests are open |

**Recommended order:** first commit the finished work. Then the unit test of the submarine, because it can hide a real defect. Then a long run of the NPC kingdoms for the modern era and the settlements without food.

**Corrected at 21:30 on 2026-12-26.** The tables below show the state after a second look at the code. A corrected item has code, but this does not prove that it works in the game.

**Closed since the first version (no playtest yet):**

- **Buildings and models:** laboratory levels 2 and 3, the balloon with its site and its rope, the corner of a trench, the structure of the telegraph pole, the models of ten guns, and the width of the trains at a platform.
- **War:** engineers clear mines, NPC kings lay mines, the turrets of NPC craft turn, an enemy does not see a submarine under water, and a craft with an empty tank is slow.
- **Kingdoms:** the gunsmith sells the rifle, the revolver and the machine gun. The royal screen shows war plans. A message shows the result of a vote.

## 1. Items that block a part of the game

| Item | Detail | Source |
|---|---|---|
| Modern era | The laboratory does not block it now. No long run with an NPC kingdom has tested it. Set `CIV_ERA_DAYS=1500`. | Checked |
| Docks of kings | A king does not search for a coast. A king near water can stay without a dock. | Checked |
| Settlements without food | A new NPC settlement now starts with two houses and a field. No run of one year shows the result. | Checked |
| Far settlements | An NPC settlement can now order a building in an area that is not loaded. Nobody measured the growth. | Checked |

## 2. Features that are missing or not complete

| Item | Detail | Source |
|---|---|---|
| Soldier brains | Levels 1 and 2 have files. Level 2 loses against level 1. Levels 3 and 4 are not trained. | Checked |
| Professional soldiers | The topic has an effect in far battles only, until the trained brains are the default. | Checked |
| Targets of an order | A squad ignores an order with a squad, a craft, a settlement, a player or a structure as its target. | Checked |
| Engineers | They do not answer a request for help at an obstacle. | Checked |
| Weaker kings | They look for allies and buy metal and ammunition, but no weapons. No test covers this. | Checked |
| Lost camps | A lost claim gives back the price of the outpost, but not the price of the jobs in the queue. | Checked |
| Reserve and roles | They have commands but no screen. | Checked |
| Telegraph line | No wire hangs between the poles. | Checked |
| Armoured train | It is 3.4 blocks wide, and a station has 3.0 blocks between two platforms. | Checked |
| Airfields | An airfield needs a flat area of 96 by 48 blocks. A town on hills possibly never gets one. | Notes |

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

In the full run of 21:28, 4 of 2,450 unit tests fail. The run includes the changes that are not committed.

| Test | Failures | Cause |
|---|---|---|
| `SeaSightTest.destroyerFindsASubmarineForItsFleet` | 1 | Not known |
| `BrainTest`, level 2 | 1 | Probable: its files are older than the files of level 1 |
| `BrainTest`, levels 3 and 4 | 2 | They are not trained |

This run does not include the game tests.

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

## 6. Work for the author

- **Playtests:** `docs/to-be-tested.md` has 463 open checks. Nobody looked at the new models and the new screens in the game with these checks.
- **Multiplayer:** play with 2 players, and then with 8 players.
- **Eras:** decide between the later days and lower prices for metal and topics.

| Era | Day in the test world | Limit of plan 21 |
|---|---|---|
| Gunpowder | 53 to 57 | 60 |
| Industrial | 145 to 161 | 120 |
| Machine | 415 to 462, measured before the last changes | None |
| Modern | Not reached | 300 |

## 7. Repository

- 139 changed files and approximately 40 new files on `main` are not committed.
- All commits of `main` are on GitHub.
- The branch `war/19` has one commit that `main` does not have. It changes one line of `docs/issues.md`.
- 13 old worktrees and the stash `wip-blocksmith-and-models` still exist. The models of the stash are in `main`. Remove them only when the author agrees.
