# 0049. The spawn search reads only loaded chunks

## Context

When the overworld has no player, the server selects the citizens of all villages for a body. This occurs on the death screen and when the player leaves. For each citizen without a bed, `SpawnSpots.near` looked for a spot near the village centre.

In an unloaded chunk, the search read the block below the bottom of the world. Vanilla does not load a chunk for this read. Lithium does: it gets the chunk before it examines the height. Thus, the server made the terrain of each far village in one tick, and then saved it.

We measured this on a copy of a world with 108 villages, with no player:

| | Without the check | With the check |
|---|---|---|
| Longest tick | 50 s | No warning |
| Stop and save | More than 115 s (we stopped the test) | 1 s |

## Decision

`SpawnSpots.near` ignores each column whose chunk is not fully loaded.

## Consequences

- The search does not load chunks, with or without Lithium.
- If no column is loaded, the search gives the given column at the bottom of the world, as before. The caller must examine if the chunk is loaded before it makes a body there.
- `CitizenBodiesGameTest.farVillageDoesNotLoadChunks` detects a break only when Lithium is in the test run. The usual test run does not include Lithium.
