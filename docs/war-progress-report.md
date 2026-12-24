# War engine: progress report

Date: 2026-12-24. Branch: `war/3`. Nothing of this work is in `main`.

## Summary

Armies now fight in front of you with real soldiers, and as numbers when no player is near. You have not looked at such a battle yet. To start one: `/civ army skirmish civilizations:swordsman civilizations:archer 24`.

Of the 16 build steps with a written plan (1 to 13, with 5a to 5c and 7b, without 10), 9 are built: 2a, 2b, 2c, 3, 4, 5a, 5b, 5c and 6. Step 1 has no plan and is not closed. Step 7 is almost complete: the comparison of near and far battles is not in all limits, and the full load test is open. Step 10 and steps 14 to 21 have no detailed plan yet.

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

## Soldier AI (step 6)

The guards have the new behaviour. Field soldiers get it in step 7. The seven scenes that count stupid behaviour passed in 20 of 20 runs, and then in 10 of 10 runs. The old guards wasted 33 to 54 % of their hits in three scenes. The new guards waste none. The table is in `docs/issues.md`.

The bridge is the weakest scene. In a full run beside other builds, guards stood still for 8.1 % of the time. The limit is 5 %.

## Guns (step 5c)

All parts are written, and their tests pass. You have not seen them in the game.

- Three guns: musket, pistol and blunderbuss, with four attachments and copper barrels.
- A gun table that assembles guns and changes attachments, name and colour.
- Eight enchantments for guns.
- A gunpowder factory. You take the powder on the resources screen.
- A gunsmith who makes and sells guns, repairs them and takes orders. At level 5, he makes a masterwork each 30 days.

## Test results

- **Last full run of the game tests:** 473 of 473 passed, at commit `d959d1b`. Three tests passed only at their second attempt.
- **240 soldiers with the real AI:** the full tick is 12.5 ms at p95 and 26 ms at most, in a short battle in a field.
- **One simulated year, seed 1:** 26 kingdoms, 95 settlements and 17 far battles. The mod uses 4.8 ms of a tick at p95. The limit is 10 ms. An earlier run gave 1.4 ms. The simulation works in 1 of 20 ticks, so p95 is at the border between a quiet tick and a full one.
- **Load test, 240 soldiers:** the soldiers use 3.0 ms of a tick at p95, and the full tick is 11.3 ms at p95.
- **Load test, 240 soldiers with explosions:** the soldiers use 3.4 ms at p95, and the full tick is 12.1 ms at p95. The longest tick was 87 ms, with 74 explosions.
- The two load tests above move the soldiers with a script.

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
6. Build the gunpowder factory (11 × 11, 13 × 13 and 15 × 15) and the gunsmith shop (3 levels, 9 × 11). Nobody can build them before this.
7. Look at the guns, the gun table and the enchantments.

## Next

1. Step 7: near battles. Armies fight in front of you.
2. Step 7b: trained brains.
3. Steps 8, 9 and 11 to 13: army life, messengers, medieval craft, full wars and portals.

Step 10, the command screens, waits until you review concepts 10a to 10d.
