# Open Items Report (2026-12-26, evening)

This report lists the work that is open after the models, the balance, the sea battles and the economy of the NPC kings. It is newer than [open-items-report-2026-12-26.md](open-items-report-2026-12-26.md).

The column "Source" shows how sure an item is:

- **Checked:** a test, a measurement or a look at the code on 2026-12-26 showed it.
- **Notes:** the item comes from [issues.md](issues.md), an older report or a plan. Nobody checked it again for this report. It is possibly complete.

## Summary

| Area | Most important open item |
|---|---|
| Game progress | No long run shows that an NPC kingdom reaches the modern era |
| Features | The brains of soldiers of levels 2 to 4 are not ready |
| Speed | The multiplayer load is above its limits |
| Tests | 3 unit tests and 1 game test fail |
| Author | More than 463 playtests are open |

**Recommended order:** first the soldier brains. Then a long run of the NPC kingdoms for the modern era and the settlements without food.

**Updated on 2026-12-27.** An item with the word "Closed" in the tables below has code and an automatic test, but no playtest.

**Corrected at 21:30 on 2026-12-26.** The tables below show the state after a second look at the code. A corrected item has code, but this does not prove that it works in the game.

**Closed since the first version (no playtest yet):**

- **Buildings and models:** laboratory levels 2 and 3, the balloon with its site and its rope, the corner of a trench, the structure of the telegraph pole, the models of ten guns, and the width of the trains at a platform.
- **War:** engineers clear mines, NPC kings lay mines, the turrets of NPC craft turn, an enemy does not see a submarine under water, and a craft with an empty tank is slow.
- **Kingdoms:** the gunsmith sells the rifle, the revolver and the machine gun. The royal screen shows war plans. A message shows the result of a vote.

## 1. Items that block a part of the game

| Item | Detail | Source |
|---|---|---|
| Modern era | The laboratory does not block it now. No long run with an NPC kingdom has tested it. Set `CIV_ERA_DAYS=1500`. | Checked |
| Docks of kings | Closed on 2026-12-27 for a coast that a road touches. Open: a king builds no road to a coast, and an area that is not loaded gets no dock. | Checked |
| Settlements without food | A new NPC settlement now starts with two houses and a field. No run of one year shows the result. | Checked |
| Far settlements | An NPC settlement can now order a building in an area that is not loaded. Nobody measured the growth. | Checked |

## 2. Features that are missing or not complete

| Item | Detail | Source |
|---|---|---|
| Soldier brains | Levels 1 and 2 have files. Level 2 loses against level 1. Levels 3 and 4 are not trained. | Checked |
| Professional soldiers | The topic has an effect in far battles only, until the trained brains are the default. | Checked |
| Targets of an order | Closed on 2026-12-27. The code was already complete. Tests now cover each type of target. | Checked |
| Engineers | Closed on 2026-12-27. The engineer already answered. A test now covers it. | Checked |
| Weaker kings | Closed on 2026-12-27. They also buy weapons (ADR 0091), and tests cover allies and purchases. | Checked |
| Lost camps | Closed on 2026-12-27. A lost claim also gives back the price of the jobs in the queue. | Checked |
| Reserve and roles | Closed on 2026-12-27. Both have a page in the "Members" tab. | Checked |
| Telegraph line | Closed on 2026-12-27. Wires hang between the poles. The client drawing has no automatic test. | Checked |
| Armoured train | Closed on 2026-12-27. It is 2.8 blocks wide. | Checked |
| Airfields | An airfield needs a flat area of 96 by 48 blocks. A town on hills possibly never gets one. | Notes |

## 3. Speed

| Item | Measured | Limit | Source |
|---|---|---|---|
| Multiplayer, p95 of the mod tick | 19.783 ms | 16.7 ms | Notes |
| Multiplayer, longest mod tick | 299.045 ms | 100 ms | Notes |
| Multiplayer, data for each player after the join | 9.25 kB/s on 2026-12-27, before 64.91 kB/s. The payloads of the mod are approximately 0.42 kB/s. | 5 kB/s | Checked |
| One tick when many kingdoms started | 27.9 s, cause not known | None | Notes |
| One tick of the test with 240 soldiers | 189 ms, cause not known | The test permits one slow tick | Checked |
| Search for near enemies with many armies | Closed: commit `cb85fe8b` has a grid. `worldOf20KingdomsRuns200Days` took 218 s before this commit and 106 s after it. | None | Checked |

The test with 240 soldiers passes. Its p95 is 15.49 ms, and the limit is 30 ms.

## 4. Tests

In the full run of 21:28 on 2026-12-26, 4 of 2,450 unit tests failed. `SeaSightTest.destroyerFindsASubmarineForItsFleet` passes since 2026-12-27 (ADR 0090). The others are open:

| Test | Failures | Cause |
|---|---|---|
| `BrainTest`, level 2 | 1 | Probable: its files are older than the files of level 1 |
| `BrainTest`, levels 3 and 4 | 2 | They are not trained |

This run does not include the game tests.

Other open items:

- **Checked:** the game test `army_life_game_test_strategy_needs_its_topic` expects 13 strategies, but 14 exist. The author must approve a change of this test.
- **Checked:** the battles of three ships against three have no complete measurement after the last change. `FleetPairsCheck` exists.
- **Checked:** a near battle of two destroyers takes 884 ticks, and a far battle takes 651 ticks. The permitted difference is 25 percent of the near value.
- **Closed on 2026-12-27:** game tests cover the claim of far land and the refusal of a dock on dry land.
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

- The changed files of 2026-12-26 are committed.
- The branch `war/19` has one commit that `main` does not have. It changes one line of `docs/issues.md`.
- 13 old worktrees and the stash `wip-blocksmith-and-models` still exist. The models of the stash are in `main`. Remove them only when the author agrees.
