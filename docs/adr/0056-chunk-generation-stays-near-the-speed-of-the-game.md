# 0056: Chunk generation stays near the speed of the game

## Context

The profiler (`compareChunkGeneration`, see `docs/testing.md`) showed three costs of the mod during chunk generation:

- The selection of the settlement sites of a cell of 1536 blocks ran in the chunk step that all chunks wait for.
- A height probe (`GeneratorSampler.naturalY`) took approximately 1.5 ms. The game calculates the full column and the surface levels of approximately 120 columns around it. Almost each chunk near a settlement needs one probe.
- The storage thread forced the disk after each small group of chunks. ADR 0055 contains this part.

The sites and the heights come from the seed. If a result changes, the settlements of existing worlds move. Thus all changes must give the same results as before.

## Decision

- `SettlementSites` selects the nine slots of a cell in parallel. `WorldPlan` prepares the cells within 512 blocks of a chunk in the background, before a chunk needs them.
- The selection stops the measurement of a place when its roughness is already too large. The roughness of a part of the points is never more than the roughness of all points, thus the selected place does not change.
- A height probe starts at the top and stops 24 blocks below the approximate surface. If it finds no ground, it calculates the full column.
- `SurfaceLevels` keeps the preliminary surface level of each column. The chunks of the game and the probes use the same values. The game calculated the same column again for each chunk near it.
- `PlannedLevel` remembers for the last chunk of each thread if a settlement or a road is near. The game asks for each tree, plant and lake if the place must stay free. Far from settlements and roads, the answer is now immediate.

## Consequences

- With these changes, the wall time with the mod was not more than the wall time without the mod in each comparison. The processor time was up to 10 percent more. `docs/testing.md` contains the results.

- The sites are the same. A comparison of 40 seeds and 3,240 cells gave no difference.
- The heights are the same. The worldgen check `heightsMatchTheFullColumn` compares 8,100 columns with a dimension that has no plan.
- `SurfaceLevels` uses 2 MB for each world. It keeps an area of 2,048 by 2,048 blocks. A column outside replaces an older one.
- The cache applies only to chunks without blending. Chunks next to terrain from an old version of the game calculate their own values.
- A change to these classes needs a run of `compareChunkGeneration`.
