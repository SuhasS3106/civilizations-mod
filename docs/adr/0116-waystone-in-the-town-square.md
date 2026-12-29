# 0116: Waystone in the centre of the town square

Date: 2026-12-29. Status: accepted.

## Context

Players use the mod Waystones to travel. The author wants a waystone in the centre of each town square if that mod is installed. The mod must not require Waystones.

The centre of the square already has the town bell. The ruler uses the bell for the treasury, a player uses it to be crowned, and it rings the alarm. A waystone keeps its identity in its block entity: if the block is replaced, all players lose its activation.

## Decision

- **Change at load time.** `Templates` calls `SquareWaystone.inCentre` for each square template if the block `waystones:andesite_waystone` exists. World generation, builders and upgrades thus use the same blocks. There is no second set of templates and no dependency on the API of Waystones.
- **The bell moves two blocks behind the waystone**, with the block below it. This place is free at all five levels. The town hall was not selected as the place for the bell, because some settlements have no town hall.
- **One type of waystone for all levels.** An upgrade changes only the blocks that are different. The waystone is the same at all levels, thus an upgrade does not touch it and a temporary place is not necessary.
- **`TownBell` gives the position of the bell.** `village.centre` stays the centre of the square.
- **`SquareConversion` changes existing squares**, in both directions, when the settlement is loaded. It does this only if the original bell and block are there and the new place is empty. It waits while a construction job for the square is in the queue.
- **Double blocks.** `BlockApplier` puts the top half of each double block together with its bottom half, not only for doors.

## Consequences

- A new design of a town square must have one bell, and two free blocks above solid ground two blocks behind it. `SquareWaystoneTest` fails if it does not.
- The type of the waystone must not change between levels.
- If Waystones renames the block `andesite_waystone`, the squares get their bell back in the centre.
- A town square that a player changed gets no waystone.
- Waystones gives the waystone a random name, not the name of the settlement.
