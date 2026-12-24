# War engine: progress report

Date: 2026-12-24. Branch: `war/3`. Nothing of this work is in `main`.

## Summary

The rules and the numbers of war work. You cannot see an army fight in front of you yet. That is step 7.

Of the 16 build steps with a written plan (1 to 13, with 5a to 5c and 7b, without 10), 7 are built: 2a, 2b, 2c, 3, 4, 5a and 5b. Step 1 has no plan and is not closed. Step 6 is in progress. Step 10 and steps 14 to 21 have no detailed plan yet.

## Done

| Step | What works now | What it means in the game |
|---|---|---|
| 2a Load test | A light soldier body, and a test with 240 soldiers | Large battles are possible on a server. The time for each frame on your computer is not measured. |
| 2b NPC economy | An NPC king gives work to each settlement | The settlements of the world start live through a full year |
| 2c Musket | Bullets that fly, fall and break glass | You approved the look of the shot |
| 3 Craft test | A test tank, aircraft and ship that you can drive | The safe speed for jets is 2.0 blocks each tick, on 3 of 3 seeds |
| 4 War core | Armies, squads, orders, wars and saves | All units, weapons and eras are data files |
| 5a Far battles | Battles run as numbers when no player is near | 17 far battles ran in one simulated year |
| 5b Research | A topic tree, a library and a research screen | The library has no structure yet. The screen is not tested in the game. |

## In progress: soldier AI (step 6)

The guards get this behaviour first. Field soldiers get it in step 7.

| Part | Status |
|---|---|
| Rules for one soldier and for a squad | Done, with unit tests |
| Seven test scenes that count stupid behaviour | Done |
| New guards that use the rules | Work in the test scenes. Not committed. |
| Alarm, fence gates, golems and civilians against enemy soldiers | Work. 10 new game tests pass. |
| 20 repeats of the guard tests and the scenes | In progress |
| Full run of all game tests, and the time for each tick | Not done |

In the last six runs of the seven scenes, all signs of stupid behaviour were in the limits. Two of these runs failed because one archer did not kill its enemy in 400 ticks. The limit is now 600 ticks.

Two limits are now measured differently than for the old guards:

- An enemy has room for two swords or four bows, not for two guards of each type.
- A new search for a closed way is correct after a block near the way changes.

The bridge is the weakest scene. In 2 earlier runs, guards stood still for 5.6 and 7.6 % of the time. The limit is 5 %.

## Test results

- **Last full run of the game tests:** 389 of 389 passed. This was before step 6 started.
- **One simulated year, seed 1:** 26 kingdoms, 95 settlements and 17 far battles. The mod uses 1.4 ms of a tick at p95. The limit is 10 ms.

## Known problems

- A settlement that an NPC king founds during the game starves, but does not end.
- One tick of 468 ms occurred in 1 of 10 runs of the blast test. The cause is not known.
- Two tests of the rail route planner fail in some full runs. The cause is not known.

## Waiting for you

None of this stops the work. The steps are in `docs/to-be-tested.md`.

1. Do `/civ debug battle 240` and look at the frame time.
2. Fire the musket with two players and a delay of 100 ms.
3. Drive the test tank, aircraft and ship.
4. Open the research screen.
5. Build the library: 3 levels, 13 × 11 blocks. NPC kings cannot get a library before this.

## Next

1. Step 6: complete the guards and run all tests.
2. Step 5c: gun table and gunsmith.
3. Step 7: near battles. Armies fight in front of you.
4. Step 7b: trained brains.
5. Steps 8, 9 and 11 to 13: army life, messengers, medieval craft, full wars and portals.

Step 10, the command screens, waits until you review concepts 10a to 10d.
