# 0121. The battle work limit has no clock

Date: 2026-12-31. Status: accepted.

## Context

A jump of the world time can contain many battle steps. A limit keeps the server fast (ADR 0070). The limit was 10 ms for one tick and 200 ms for a jump. Thus, a slow computer stopped a battle at a different step than a fast computer. The other parts of the simulation continued, so the same world could get a different result.

## Decision

- The limit counts work. One unit is one fighter in one battle step. A step with no fighter uses one unit.
- One tick can use 6,400 units. This is 20 steps with the server limit of 320 fighters.
- One jump can use 128,000 units. This is 400 steps with 320 fighters.
- When the units are used, `Battle.doneStep` stays behind and the next ticks continue, as before.
- The simulation does not read the time of the computer for battles.

## Consequences

- All computers stop at the same step. `BattleWorkTest` compares one jump with many small steps.
- On a very slow computer, a jump can take more than 200 ms. The speed test measured 48 ms for the full work of a jump on 2026-12-31. The test fails above 400 ms.
