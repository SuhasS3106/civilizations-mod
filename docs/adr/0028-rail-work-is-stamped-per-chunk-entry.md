# 0028 Rail work is stamped per chunk entry

## Context

A main line can be 4000 blocks long. Most of its chunks are not loaded while the builders work. The village backlog stops at its first item in an unloaded chunk. If rail work went into the village backlog, one unloaded chunk would stop all town building of the village. A server can also stop while work items are still in a queue.

## Decision

The rail work has its own queue, `RailWorkQueue`. It is not saved.

- Each edge has a chunk index. An entry is one chunk and one range of the curve distance (`sMin` to `sMax`).
- `stampedTo` is saved for each entry. It is the curve distance up to which the world has the rail work.
- When the chunk of an entry is loaded and the built distance is past `stampedTo`, the voxelizer makes the work items for the window from `stampedTo` to the built distance. The items go into one bucket for that entry.
- The queue uses the rest of the shared budget, after the village backlogs. A bucket in an unloaded chunk is skipped. It does not stop the other buckets.
- `stampedTo` moves only when all items of the bucket are placed.
- When `stampedTo` of an entry reaches its `sMax`, the voxelizer never runs on that entry again. When the chunk loads again, a repair bucket places only the `rail_bed` blocks of the track bed.
- A block that the voxelizer may not remove sets the edge to `BLOCKED` at that position. The edge continues when the block is gone and the chunk loads again, or after `/civ rail resume`.

## Consequences

- An unloaded rail chunk never stops town building.
- After a server restart, the queue is empty. The same window is stamped again, because `stampedTo` did not move. No track is lost.
- A cutting, a tunnel or a bridge stays as a player changed it after the entry is finished. Only the bed is repaired.
- The mod never loads a chunk for rail work.
