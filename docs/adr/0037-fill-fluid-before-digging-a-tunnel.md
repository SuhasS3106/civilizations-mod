# 0037 Fill fluid before digging a tunnel

## Context

The rail work queue applies work items over many ticks. A `CLEAR` item removes a block only when the block still has the same id as in the plan. When the queue cleared the water cells of a tunnel one at a time, a cleared cell with two water sources next to it became a new source. The queue did not visit the cell again, so water stayed in the tunnel. Cells that get a bed or wall block kept their water until the last stage, and they also fed the flow. The 5-block-wide tunnel made this happen in about one run of four.

## Decision

`RailVoxelizer` makes the work items of a chunk in this order:

1. Solid lining blocks that touch fluid (walls, roof, bed), for all slices.
2. A `PLACE` of stone in each cell that holds fluid and that the plan clears or places a block in, for all slices.
3. For each slice: the clears from the top down, then the placements by stage. A cell that got stone in step 2 is removed with a `REMOVE` item that expects stone.

## Consequences

- When the digging starts, the chunk has no fluid source in the tunnel space. Water from a chunk that is not filled yet can flow in, but it drains when that chunk is filled.
- A tunnel through water or lava has more work items: one more for each fluid cell.
- `REMOVE` does not credit the stone to the village, because the builders placed it.
