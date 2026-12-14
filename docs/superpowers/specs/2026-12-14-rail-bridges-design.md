# Railway bridges: axis-aligned crossings and cantilever bridges

Date: 2026-12-14. This spec adds to `2026-12-14-railways-design.md`. It was reviewed against `main` at `b61ec95`.

## Goal

A bridge crosses on a straight line along the X axis or the Z axis, so its blocks line up with the block grid. A long bridge is a cantilever bridge with piers, a truss and lanterns. The planner must never give a new "no land route" failure because of this change.

## Terms

- **Stretch:** a part of a fitted curve where the track is more than 4 blocks above the ground, or above a river.
- **Locked run:** a straight, axis-aligned piece of track that the fitter must keep. It has an axis, a cross coordinate and two end points.
- **Span:** a locked run that the line keeps after the fit. The edge saves it as a `BridgeSpan`.
- **Cross coordinate:** the integer block index across the run. The centre line of the run is at the centre of that block, `crossCoord + 0.5`.
- **Half width (W):** 3 blocks. The bridge is 7 blocks wide. The deck is 3 blocks wide (`|w| <= 1`). The truss is at `|w| == 3`.

## Route search

The search has no new rule that refuses a step. It has two new costs:

- a cost for a diagonal step into a river cell;
- a cost for a turn when the step starts or ends on a river cell.

These costs make a straight crossing on a cardinal heading cheaper. They never make a route impossible.

## Curve fit

The fit has two passes.

1. **Pass 1** is the current fit.
2. The fitter finds the stretches of the pass-1 curve. It uses the same test as the cost measure: `-gap > 4` or river.
3. For each stretch of 4 blocks or more, the fitter makes a locked run:
   - The axis is the cardinal direction nearest to the direction of the stretch.
   - The cross coordinate is the block of the middle of the stretch.
   - The fitter measures the stretch again along the new line, then adds a land margin of W + 1 = 4 blocks at each end.
   - It drops the run if a block of the run is in a closed cell, or if the run is in a station lead-out (the first or last 16 blocks of the edge).
4. The fitter merges two runs on the same axis and the same cross coordinate when they are 32 blocks apart or less. If two runs are closer than 48 blocks (2 × minimum radius) and cannot merge, it drops the shorter run.
5. **Pass 2** fits a curve through points sampled from the pass-1 curve, with each locked run as two fixed end points:
   - a locked run is one straight curve segment;
   - the land segments next to it leave and join it along its axis;
   - Douglas-Peucker and sharp-point removal never remove a fixed point;
   - a chord on land may not cross a river.
6. **Heights.** Each locked run gets a flat deck at a whole block height first. If the grade between two fixed points cannot be met, that run gets a straight slope instead.
7. **Retry.** If pass 2 fails, the fitter drops the shortest run and tries again. After 3 drops it uses the pass-1 curve with no spans.
8. The span positions `sStart` and `sEnd` come from the final curve.
9. A span longer than `cantileverMinLength` (config, default 16) is a `CANTILEVER` span. A shorter span is a `SIMPLE` span.

## Cost

The cost of a line adds `cantileverLength × coinsPerCantileverBlock` (config, default 4) to the current formula.

## Saved data

`RailEdge` has `List<BridgeSpan> bridges`, saved with a default of an empty list.

```
BridgeSpan(double sStart, double sEnd, CardinalDir axis, int crossCoord, BridgeStyle style)
```

Pier positions, truss heights and the haunch come only from `sStart`, `sEnd` and constants. A change to the config during a build does not change the shape.

When a line is abandoned, the edge drops each span that starts at or after the built distance. A span that the cut goes through stays whole, so its shape does not change.

## Blocks

- The track bed and the deck are made as they are now.
- A `SIMPLE` span uses the current column bridge.
- A `CANTILEVER` span adds abutments, piers, a haunch, a truss, portal beams and hanging lanterns.
- The haunch never goes into water or into the ground.
- The walkways (`|w| == 2`) are cleared like the deck.
- The truss side has a parapet on every column, and posts. It has no single wall blocks in the air.
- Arch stairs under a tall pier have their back against the pier.
- A span with no room between its two margins is built as a column bridge.
- A run with an axis that is not the lead-out axis must start at least 40 blocks (lead-out + minimum radius) from the station node.
- Hanging blocks are placed after every other block of their slice.
- Truss, portal and lantern blocks are decoration. A protected block in their place does not block the line: the block is skipped.
- Repair of the bed does not rebuild a damaged truss.

## Out of scope

Bridges over ocean, bridges for station throat edges, rebuilding a damaged truss, and moving a bridge after the line is planned.
