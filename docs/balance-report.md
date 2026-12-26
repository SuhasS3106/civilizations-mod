# Balance report

Date: 2026-12-26. Plan: `docs/superpowers/plans/2026-12-26-war-engine-21-balance-and-texts.md`, tasks 2, 4 and 5.

All numbers come from far battles in the unit tests `EraBalanceTest` and `VictoryChanceBattlesTest`. Each number is the result of 200 battles on open ground. No near battle and no play test is in this report.

## Strength of an army

A king compares two armies before a war, a siege or a landing. The estimate did not include vehicles, guns and ships. Now it includes them.

- A soldier counts the value `counts_as` of the unit, multiplied by the health.
- A craft counts its `counts_as`, multiplied by the health of its body. A craft without its minimum crew counts 0. The soldiers of the crew count 1 each.
- A king does not count an enemy craft that it cannot see.

| Unit | `counts_as` |
|---|---|
| Militia, scout | 0.5 |
| Spearman | 0.75 |
| Archer, swordsman, guard | 1 |
| Pikeman | 1.5 |
| Musketeer, dragoon, knight | 2 |
| Grenadier | 2.5 |
| Rifleman, engineer, sniper, anti-tank crew, rocket crew | 4 |
| Assault infantry, paratrooper | 5.5 |
| Mechanised infantry, special forces | 11 |

A craft has its old value multiplied by the factor of its era: medieval 1, gunpowder 2, industrial 4, machine 5.5, modern 11. The tank has 110.

The estimate and the real part of wins differ by 0.20 at most, in 20 pairs of eras. The estimate is always lower than the real part of wins of the later era. Thus, a king of a later era is careful.

## Infantry of the eras

| Weapon | Value | Old | New | Reason |
|---|---|---|---|---|
| Rifle | Ticks between shots | 20 | 22 | Riflemen of era 3 won against eras 4 and 5. |
| Assault rifle | Damage | 3.5 | 3.2 | The modern era was too strong. |
| Pike | Ticks between hits | 24 | 20 | The pikeman must win against the knight. |

| Battle of 24 against 24 | Later era wins | With 1 gun for each side |
|---|---|---|
| Era 1 against 2 | 100 % | 100 % |
| Era 2 against 3 | 100 % | 100 % |
| Era 3 against 4 | 80 % | 99 % |
| Era 4 against 5 | 100 % | 92 % |

| More soldiers for the older era | Older era wins |
|---|---|
| 48 of era 1 against 24 of era 2 | 98 % |
| 48 of era 2 against 24 of era 3 | 100 % |
| 48 of era 3 against 24 of era 4 | 100 % |
| 48 of era 4 against 24 of era 5 | 100 % |
| Three times the army and the guns, all eras | 90 % to 100 % |

At the same price, 92 % of the battles go to pikemen against knights, and 99 % to anti-tank crews against a tank with 6 riflemen.

## A limit of the plan that changed

The plan says that the later era wins 55 % to 90 % of the battles with equal numbers. This is not possible with the infantry of today. A few more soldiers change the result from 0 % to 100 %. For example, 24 soldiers of a later era are equal to 26 to 42 soldiers of the era before.

The tests use these limits instead:

- Equal numbers: the later era wins at least 55 %.
- Two times the soldiers: the older era wins at least 55 %.
- Three times the soldiers and the guns: the older era wins at least 50 %.

Thus, a better era is an advantage, and numbers can win against it.

## Length of the research

| Era | Old hours | New hours | Maximum |
|---|---|---|---|
| Medieval | 234 | 212 | 216 |
| Gunpowder | 336 | 283 | 288 |
| Industrial | 780 | 424 | 432 |
| Machine | 1,632 | 568 | 576 |
| Modern | 1,392 | 645 | 648 |

An hour is an hour of the game. All topics together take approximately 30 hours of real time, and not 61. Each topic of an era became shorter by the same factor. An active research of an old world keeps its remaining time.

With unlimited money, goods and buildings, the kings reach the modern era on day 103 to 107.

## Not done

- The price of the topics did not change.
- The real economy of the NPC kingdoms is not balanced. A kingdom does not leave the medieval era alone. See `docs/issues.md`, "War engine step 19".
- No test compares each craft with the price of its enemy, except the tank.
