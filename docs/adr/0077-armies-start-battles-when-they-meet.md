# 0076. Armies start battles when they meet

Date: 2026-12-25. Status: accepted.

## Context

Before this, only a command started a battle. Two armies at war could walk through each other. The guards of a town existed as soldiers only near a player, so an army could capture a far town with guards.

## Decision

- `Encounters` examines all armies in each step of the simulation. Two enemy armies within 40 blocks start a battle. An army that comes near a battle of its side joins it.
- When an enemy comes within 96 blocks of a town, its guards form a garrison army, with no player near.
- The simulation does not know the terrain. `RoutePlanner` is an interface in `sim/`. `LandRoutes` in `world/` searches a route on a background thread and gives the result on the server thread.
- A raid counts as "enemy" in `Sides`, but it is not a war. A raid cannot capture a town.

## Consequences

- New code must not start a battle for two armies that only come near each other. `Encounters` does this.
- A route arrives some ticks after the request. The army can be in a battle or gone then, so the code must examine it again.
- Tests without terrain use `RoutePlanner.STRAIGHT`.
