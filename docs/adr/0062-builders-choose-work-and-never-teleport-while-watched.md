# 0062 Builders choose their work and never teleport while watched

This record replaces the strict order and the grace time of ADR 0008 for village buildings. Railway builders keep the rules of ADR 0008.

## Context

While a player watched, blocks had to appear in the exact order of the backlog. A builder that was late blocked the others. After a grace time, blocks appeared with no builder near them. A builder that made no progress for a time moved to its block by teleport.

A test of an 11x11 house with two builders measured 8 teleports and 112 blocks that no builder could reach.

## Decision

A site is watched when a player is within the visible radius of its first waiting block and the chunk is loaded.

- **Only builders place blocks at a watched site.** There is no grace time. If no builder has a body, the site waits.
- **Work is open when the work below it is complete.** `OpenWork` divides the backlog into stages. An item waits only for items of an earlier stage in the 3x3 columns around it.
- **A builder chooses its item.** `WorkChooser` prefers items in reach, items near its last item, and items away from other builders.
- **Reach is 4.5 blocks from the eyes** (`builderEyeReach`). `StandFinder` finds places to stand from which the item is in reach. A builder places many blocks from one place.
- **A builder that cannot reach an item gives it back.** The other builders can try it. The same builder tries again after 100 ticks.
- **No teleport.** If a block would land on a citizen or close a citizen in, the block waits and the citizen walks out (`LeaveSiteGoal`). If there is no path, the citizen opens the cheapest way through the building (`WayOut`). The removed blocks go back into the backlog.
- **Roofs give access to other roofs.** If no tower reaches an item directly, `RoofAccess` looks for a tower at an edge of the roof, not more than 8 blocks away, from which the builder can walk to the item.
- **A builder that finds no way goes back to the ground one time** and looks again, before it gives the item back.
- **A jump is not progress.** A builder that jumps in one place counts as a builder that stands still.
- **A citizen goes through a door only along the door.** `CitizenNodeEvaluator` removes the sideways steps. Minecraft lets a path go through the leaf of an open door, and the citizen then pushes against the leaf and does not move.
- **A builder in a chunk that does not tick gets no work.** It loses the item that it has.
- **The clock waits for the builders.** A watched village holds at most 64 waiting blocks. A building is complete only after its last block.
- **Last resort.** After 6 failures on one item, a builder goes to the nearest place that it can reach and places the item from there. The log shows a warning.

A site that no player watches still builds fast and with no builders.

## Consequences

- The same test now measures 0 teleports and 0 blocks out of reach. The house is complete after 2812 ticks. It was 3934 ticks before. The longest time that a builder stands still is 18 ticks. It was 236 ticks before.
- Four real buildings (`house/level_1`, `house/level_1_c`, `town_hall/level_1`, `warehouse/level_1`) have game tests. They fail on a teleport or on a block placed out of reach.
- The config keys `nearTicksPerItem` and `nearCatchUpSpeed` are removed. No code used them after this change.
- The door rule applies to all citizens, not only to builders.
- A watched site can be slower than the labour of the village permits, because the builders must do the work.
- When a player sleeps near a site, construction does not continue past the 64 waiting blocks.
- `/civ build finish` marks the site as rushed. A rushed site builds fast, also when a player watches it.
