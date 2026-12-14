# 0032 Axis-aligned bridge spans

## Context

The planner gave bridges on the line of the fitted curve. A river crossing at an angle gave a diagonal bridge. Its blocks did not line up with the block grid, so the bridge looked like steps. The route search uses cells of 16 blocks, so a river narrower than a cell can be missing from the search. Such a river still needs a bridge.

## Decision

- The route search gets two soft costs: a cost for a diagonal step into a river cell (48) and a cost for each turn step that starts or ends on a river cell (16). The search has no new rule that refuses a step, so the change gives no new "no land route" failure.
- The fitter fits the curve two times. Pass 1 is the old fit. The fitter finds the stretches of the pass-1 curve where the track is more than 4 blocks above the ground or above a river. It does this on the curve, not on the search cells, so a narrow river gets a stretch.
- Each stretch becomes a locked run: a straight line on the nearest cardinal axis, on the centre of a block, with 4 blocks of land margin at each end. The fitter drops a run that goes through a closed cell, that is in a station lead-out, or that needs a turn too near the station.
- Pass 2 fits a curve through samples of the pass-1 curve and the run end points. A run end point is a fixed point. The run gets a flat deck first. If the grade to the next fixed point cannot be met, the run gets a straight slope.
- If pass 2 fails, the fitter drops the shortest run and tries again, at most 3 times. Then it keeps the pass-1 curve with no spans.
- The edge saves each run as a `BridgeSpan`. When a line is abandoned, a span that the cut goes through stays whole, so the built part keeps its shape.

## Consequences

- The planner does more work for a line with bridges. See `docs/issues.md` for the time.
- A crossing that stays diagonal after pass 2 keeps the old column bridge.
- A sloped run joins flat land with a sharp change of grade when the land point next to it is far below the run line. Then the gentle-grade check fails, and the run is dropped.
