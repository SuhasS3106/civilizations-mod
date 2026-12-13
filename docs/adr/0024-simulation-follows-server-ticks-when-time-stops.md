# 0024 The simulation follows server ticks when time stops

## Context

The simulation clock read the overworld clock time. When the game rule `advance_time` (the daylight cycle) is off, the overworld clock stops. The simulation then stopped too: no daily step, no income, no growth.

## Decision

`WorldTimeFollower` makes the world time for the simulation clock. While `advance_time` is on, it follows the overworld clock, so a sleep skip or a `/time` change counts as before. While `advance_time` is off, it adds one tick for each server tick. The value stays the same inside one server tick. `CivServer.worldTime` gives the value to `TimeDriver` and to the `civ time` command.

## Consequences

- The simulation runs at normal speed with a stopped daylight cycle. Citizen schedules still follow the overworld clock, so citizens keep one time of day.
- When the rule goes on again, the follower continues from its own value. The simulation clock never goes back.
- A test that changes the rule needs its own test environment (ADR 0009).
