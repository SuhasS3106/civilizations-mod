# Battle load report

Date: 2026-12-24. Plan: [war engine step 2a](superpowers/plans/2026-12-24-war-engine-02a-load-test.md). Budgets: [military master plan](superpowers/specs/2026-12-23-military-master-plan.md), section 8.4.

## Result

- **Server: 240 soldiers are possible.** All p95 limits pass in all runs, with a large margin. 300 soldiers also pass in one run.
- **One limit was exceeded one time.** In 1 of 10 runs of the blast battle, one tick at the start took 468 ms. The limit is 100 ms. The check printed PASS, because it permits one battle tick of any length above 100 ms. The cause is not known.
- **Client: not measured.** The author must see a p95 below 16.7 ms for one frame. Until then, step 2a is not complete.
- The actions of section 8.3 are not necessary for the p95 limits.

## Limits

The worst run is the run with the highest value. The table uses 5 runs of `battleBodies240` and 10 runs of `battleBlasts240`.

| Limit | Value | Worst run, bodies | Worst run, blasts | Result |
|---|---|---|---|---|
| All soldiers, p95 | 13 ms | 3.24 ms | 3.56 ms | Pass |
| Blasts, p95 | 2 ms | no blasts | 1.83 ms | Pass, small margin |
| Total server tick, p95 | 30 ms | 11.99 ms | 12.69 ms | Pass |
| Longest tick in the first 200 ticks | 100 ms | 53 ms | 468 ms | Exceeded in 1 run |
| Network for each player | 100 KB each second | 64 KB | 77 KB | Pass |
| Craft, p95 | 2 ms | not measured | not measured | Step 3 |
| Frame time, p95 | 16.7 ms | not measured | not measured | Open |

## All sizes

All times are in milliseconds. Each row is one run of 12,000 ticks. Rows with "of 5" show the range of runs 1 to 5.

| Check | Soldiers p95 | Movement p95 | Total p50 | Total p95 | Longest tick after the first 200 | KB each second |
|---|---|---|---|---|---|---|
| `battleBodies0` (control) | 0.00 | 0.00 | 3.37 | 9.02 | 93 | 2 |
| `battleBodies80` | 1.13 | 0.89 | 3.61 | 9.59 | 59 | 24 |
| `battleBodies120` | 1.59 | 1.32 | 3.95 | 9.53 | 61 | 35 |
| `battleBodies160` | 2.12 | 1.78 | 4.24 | 10.26 | 117 | 45 |
| `battleBodies200` | 2.52 | 2.14 | 4.63 | 10.35 | 96 | 54 |
| `battleBodies240`, of 5 | 2.93 to 3.24 | 2.50 to 2.76 | 5.46 to 6.07 | 11.21 to 11.99 | 60 to 144 | 63 to 64 |
| `battleBodies300` | 3.87 | 3.36 | 5.69 | 11.57 | 118 | 78 |
| `battleBlasts240`, of 5 | 3.12 to 3.56 | 2.69 to 3.04 | 5.57 to 6.53 | 11.43 to 12.69 | 57 to 117 | 77 |
| `battleCitizens240` | 6.95 | 5.51 | 7.81 | 14.44 | 67 | 65 |

- The cost increases with the number of soldiers in an almost straight line: approximately 0.013 ms of p95 for each soldier. Movement is the largest part.
- A light body costs less than one half of a current citizen. The citizens in this check had no village record, and they made one half of the attacks. The value for citizens is thus a lower bound.
- The control has a p95 of 9.02 ms. Most of the total tick is the world and not the battle.
- The blasts have a p95 between 1.65 and 1.83 ms in 10 runs. This is near the limit of 2 ms. The cost of two blasts in one tick is not measured.

## Slow ticks

Each report lists the ticks above 50 ms with their parts.

- **The world causes most of them.** They occur when the bench adds a kingdom (each 100 ticks) and near tick 11,799. The control has them too: 93 ms at tick 899 with no soldiers. The longest total tick after the first 200 was 144 ms. The limit of 100 ms does not apply to these ticks, but a player can feel them.
- **The soldier code sometimes takes 35 to 60 ms in one tick.** This occurs from 0 to 3 times in a run. In most of these ticks the garbage collector did not work. The cause is not known.
- **The tick of 468 ms** is tick 9 of run 4 of `battleBlasts240`. It is the tick of the first blast. The blast part took 455 ms, and the garbage collector took 6 ms. In runs 6 to 10, which repeat the check, the longest of the first 200 ticks was between 48 and 61 ms.

## Computer and settings

- Processor: AMD64 Family 25 Model 97 Stepping 2. The results are for this processor only.
- World: seed 1, the normal world, 21 kingdoms at the start and 32 at the end.
- Scene for 240 soldiers: 140 for close combat and 100 archers. One half has iron armour and one quarter has shields. All hits are real Minecraft hits.
- Each run uses a new server, 200 warm-up ticks and 12,000 measured ticks. No other work ran on purpose at the same time.
- Commands: see [testing](testing.md), "The battle load test".

## Rulings that change what the numbers mean

- **One blast each 10 ticks, not two each 20.** With two blasts in 5 percent of the ticks, the p95 was exactly at the edge. That version failed with 2.75 and 2.77 ms.
- **The limit of 100 ms uses the full tick only in the first 200 ticks.** Later, it uses only the battle part. Section 8.4 is about the start of a battle.
- **Other citizens cannot be hurt.** The plan asks for 80 other citizens near the battle. The lowest count in the runs was 72 to 75, and the count at the end was 79 to 83.
- **The bench runs the ticks as fast as possible.** It does not wait 50 ms for each tick. Pauses of the garbage collector can thus be different in a real game.
- **Bytes are counted before compression.** The real network load is lower.

## Near battles against far battles (step 7)

Commit `d959d1b`, seed 1, 100 near and 1,000 far battles for each pair, on open ground. The first number is for the first side. "Alive" is the part of the soldiers that live at the end.

| Pair | Wins near | Wins far | Alive near | Alive far | Ticks near | Ticks far | Out of the limits |
|---|---|---|---|---|---|---|---|
| 5 swords v 5 | 53 / 45 % | 38 / 47 % | 54 / 40 % | 50 / 51 % | 161 | 182 | wins, by a fraction of 1 point |
| 10 swords v 10 | 33 / 66 % | 33 / 49 % | 49 / 50 % | 53 / 51 % | 152 | 182 | wins, by 2 points |
| 10 swords v 6 | 100 / 0 % | 100 / 0 % | 100 / 22 % | 100 / 31 % | 124 | 162 | duration, 31 % |
| 10 archers v 10 shields | 53 / 46 % | 46 / 53 % | 62 / 43 % | 67 / 59 % | 660 | 634 | alive, by 1 point |
| 10 archers v 10 guards | 99 / 1 % | 100 / 0 % | 91 / 29 % | 100 / 41 % | 346 | 376 | ammunition, 28 % |
| 10 swords v 10 guards | 71 / 26 % | 60 / 19 % | 63 / 28 % | 63 / 36 % | 148 | 176 | none |

- Before this work, soldiers with shields won all far battles against archers, and archers won all near ones.
- The six pairs take approximately 5 minutes together.
- **Large battles with the real AI** (commit `44b0f47`, 5 near battles for each pair, all with swords, field only):

| Pair | Total tick p95 | Longest tick | Out of the limits |
|---|---|---|---|
| 100 v 100 | 14.4 ms | 34.7 ms | duration: near 271, far 202 ticks |
| 120 v 80 | 10.5 ms | 34.1 ms | alive on the first side: near 75 %, far 100 % |
| 120 v 120 | 12.5 ms | 25.9 ms | duration: near 281, far 200 ticks |

- The limits are 30 ms at p95 and 100 ms for one tick. These battles are short, and there are no archers, no town and no other kingdoms. The full load test of step 7 (5 runs, field and town) is thus not done.
- Not measured: forest, narrow place, town, a gate, and a change from near to far in the middle of a battle.

## Vehicles that fire at a town (2026-12-27)

The check `vehicleFire`: 30 battle tanks fire 450 shots at a capital in 1,200 ticks. The limit is a p95 of the total tick that is at most 5 ms above the quiet time. The table compares with the lower of the two quiet times. All times are in milliseconds.

| Run | p95 before | p95 with the shots | p95 after | More | Longest tick | Result |
|---|---|---|---|---|---|---|
| Before the change of the paths | 10.53 | 18.03 | 14.11 | 7.50 | 58 | Fail |
| The same, with a profiler | 11.30 | 17.63 | 14.91 | 6.33 | 82 | Fail |
| After the change, run 1 | 9.98 | 14.45 | 10.38 | 4.46 | 70 | Pass, small margin |
| After the change, run 2 | 10.39 | 13.53 | 9.17 | 4.36 | 88 | Pass, small margin |

- **The cause was the citizens and not the explosions.** The explosions used 7 % of the time. Each broken block made the citizens in a wide area calculate their paths again.
- **The change.** A citizen calculates its path again only if the block is at most 1 block beside the rest of its path. A farmer who cannot reach the field searches one time each second and not in each tick.
- One tick with the shots takes 58 to 88 ms. The cause is not known.

## Open items

1. The author measures the client with `/civ debug battle 240`. The steps are in [to be tested](to-be-tested.md), "War engine step 2a".
2. Find the cause of the tick of 468 ms, and of the ticks of 35 to 60 ms in the soldier code.
3. Decide if the check must fail when one battle tick is far above 100 ms.
