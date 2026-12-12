# 0006 Citizen entity without the vanilla brain

## Context

The spec requires that vanilla raids, zombies and iron golems treat a citizen as a villager. The vanilla villager brain also picks jobs, beds, work sites, breeding and golem summons. These behaviours conflict with the simulation. In the simulation, the record is the authority for jobs, homes and population.

## Decision

- `CitizenEntity` extends `Villager`. All vanilla checks for a villager stay true.
- The entity uses an empty brain: no memories, no sensors and no activities. `refreshBrain` does nothing. Our own goals give the behaviour.
- `customServerAiStep` still calls `super`, so that vanilla trade level-up works.
- `canBreed` is false. Citizens do not breed. The simulation makes new citizens.
- Trade data (profession, level, xp, offers) is an opaque SNBT string in the core record. The core has no Minecraft imports. `TradeData` encodes and decodes the string in the adapter.
- A baby body keeps a fixed age. The record decides when a child grows up.

## Consequences

- Citizens do not summon golems. Existing golems still defend them. This is filed in `docs/issues.md`.
- A change in the vanilla brain code can affect the empty brain. The game tests check that the entity still ticks and trades.
