# 0050. The realm map is forecast from the seed

ADR 0058 replaces a part of this decision: the map shows only explored land.

## Context

The realm map showed only the loaded blocks of one village. At the scales of 64 and 128 chunks it showed only territory colours. The player could not move the map at 128 chunks, and could not see the settlements of other kingdoms.

A map of generated chunks is not possible: the server would have to make thousands of chunks. But terrain is a function of the seed. The `WorldSampler` gives the biome and the height of a column without a chunk, and the `WorldPlan` gives each settlement with its streets and plots.

## Decision

- The server calculates forecast tiles of 256 blocks. A tile has one cell for each 4 blocks. A cell has the same terrain byte as the village map (ADR 0014).
- One to three background threads with low priority calculate tiles and settlement plans. The server thread never waits for them.
- The height of a cell is `roughY`, which reads only the terrain depth noise. The exact height (`naturalY`) needs a full column of noise. On seed 1, a window of 81 tiles took 42 s on one thread with `naturalY` and 8 s with `roughY`. The agreement with generated chunks on water and land was 96% and 97%.
- The client tells the server where the map looks (`MapFocus`). The server sends the tiles of a window of 144 chunks around that point, nearest first, and each tile one time.
- `SettlementsPart` contains each settlement in the window. A settlement that exists comes from the saved state. A settlement that does not exist yet comes from the world plan.
- The settlements of other kingdoms are visible to all players, also when the player does not know the kingdom. Territory colours still show only known districts (ADR 0047).
- The client draws the forecast first, and then the loaded blocks of the village on top.

## Consequences

- The map can move in each scale. `MapReach` sets the limit: a box around the settlements of the player and of each discovered kingdom, with a margin of 64 chunks. The box becomes larger when the player discovers more.
- The map does not load or make a chunk.
- The forecast does not know player changes, caves, trees or small structures. Trees on the forecast are decoration: only the forest is real.
- The height is an estimate. Thus, a coast or a small pond can be different from the real world by some blocks.
- The dark layer over unknown districts is removed, because it hid the forecast. An unknown district now has no colour, the same as a district without a holder.
- `ForecastChecks` in the worldgen check compares the forecast with generated chunks. Run it after each change to the terrain of the mod.
