# 0025 A forward clock jump catches up one day per tick

## Context

A forward jump of the overworld clock (`/time add`) gave `SimClock.simTime` a large value in one tick. The simulation then ran all missed steps in that tick. The server could stop on the watchdog.

## Decision

`SimClock.simTime` reports the true time. `Simulation.advanceAtMostOneDay` moves the simulation at most one day (24000 ticks) toward that time in each server tick. The rest of the jump stays as a gap. Later ticks continue the catch-up until the gap is zero.

The other option was to drop the gap. We did not choose it, because dropped days would give no income and no growth, and the player would see a different result than with sleep.

## Consequences

- A jump of N days takes N server ticks to run. No single tick runs more than one day of steps.
- The simulation never loses time. It never goes back.
- `SimClockTest` and `SimulationTest` cover the cap.
