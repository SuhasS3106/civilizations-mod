# Rail route lengthening: detours for steep climbs, longer run-outs for tight curves

## Intent

Today a line fails with "too steep" or "curve too tight" when the planner cannot fit it. The planner never adds track to fix the problem:

- The route search (`RouteSearch`) finds the cheapest grid path. Slope only adds cost. The search has no minimum length.
- The spline fitter (`RailSplineFitter`) only removes waypoints or makes grades flatter. It never makes the route longer.

The player expects the planner to find a longer route when a short one cannot work, as real railways do. With the quote flow (`2026-12-17-rail-line-quote-design.md`), the player sees the higher cost of the longer route before the village pays.

## Facts from the code

- "Too steep" means that the height difference between the two station ends does not fit in the track length. Hills between the stations are handled by earthwork and bridges. `RailSplineFitter.trackToClimb(rise)` gives the track length that a climb needs.
- The search turns at most 45 degrees for each 16-block cell and then goes 2 cells straight. Its own turns are gentle. "Curve too tight" most probably comes from the station ends: the search starts and ends one cell (16 blocks) out from each station, and the fitter must join the straight station exit to the cell path with a radius of 24 blocks or more. The builder must confirm this with the planner debug command (`RailPlanDebug`) before making the change.

## Goals

- A line that fails as "too steep" gets a detour that is long enough for the climb, if the terrain permits it.
- A line that fails as "curve too tight" gets more room at the station ends.
- If no retry fits, the line fails with the last reason, as today.

## Non-goals

- No height-aware route search. This is a possible later change, if detours look wrong in the game.
- No spiral loops that cross over their own track.
- No change to the grade limit, the minimum radius or the cost formula.

## Anti-goals

- The planner must not make a longer route for a line that fits today. The first try is the same as today.
- Planning must not block the server thread. All retries run on the planning executor, as today.

## Approaches

1. **Detour through a via point, and longer run-outs (selected).** It uses the current search and fitter again. It is the smallest change.
2. **Height-aware search.** The search state carries the track height, and the search keeps the grade legal at each step. It gives the best routes (contour lines, switchbacks), but the search space is much larger and long lines can hit the node limit. Not selected now.
3. **Spiral loop near a station.** A 360-degree loop with a bridge over its own track. It needs a new construction case for track over track. Not selected.

## Design

### Failure kinds

`FitOutcome.Unfit` today gives only a text reason. Add a kind (for example `TOO_STEEP`, `CURVE_TOO_TIGHT`, `OTHER`), so the retry logic does not compare text. The text reason stays for the player.

### Retry order

`RailRoutePlanner.compute` does these tries in sequence and stops at the first fit:

1. The normal try, as today (run-out 1 cell).
2. If the result is `CURVE_TOO_TIGHT`: try again with a run-out of 2 cells, then 3 cells.
3. If the result is `TOO_STEEP`: try detours (below). Each detour uses the smallest run-out that fixed a tight curve in step 2, or 1 cell.

### Run-out

The run-out is the number of cells that the search goes straight out of a station before it can turn. Today it is fixed at 1 (`RouteSearch.cellOf`). Make it a parameter of the search. The cells of the run-out must not be closed or ocean. If they are, that try fails and the next try starts.

### Detour

- `D` is the flat distance between the two stations. `L` is `trackToClimb(rise)` plus a margin of 10 percent.
- A via point at offset `h` from the middle of the straight line, at a right angle to it, gives a path of about `2 * sqrt((D/2)^2 + h^2)`. Solve for `h` so that this length is `L`.
- Candidates: both sides of the line, at 1/3, 1/2 and 2/3 of the way along it, with offsets `h`, `1.25 h` and `1.5 h`. That is 18 candidates at most. Skip candidates in ocean or in closed cells.
- For each candidate, search start → via and via → end. The second search starts with the heading of the end of the first search, so the path has no sharp turn at the via point. Join the two paths and fit them with the current fitter.
- Keep the candidate with the lowest route cost of the ones that fit. If no candidate fits, fail with "too steep" and the needed length, as today.
- The total route length must stay under `maxRouteLength`. A candidate that is too long fails like any other candidate.

### Limits

Each try counts against a total number of searched nodes for the line, so that a hard line cannot plan for a long time. The builder sets this total from `maxSearchNodes` (for example 4 times the value) and records it in the code as a named constant.

## Left to the builder

- The exact names, and how the run-out and the via point are passed to `RouteSearch`.
- Whether candidates are tried in order of their straight-line length (shortest first) and stop at the first fit. This is faster but can miss a cheaper candidate. Measure it, and record the choice in an ADR if the result is not obvious.
- Tests: unit tests on synthetic terrain (`TerrainProbe`) for a steep pair of stations that now fits with a detour, a pair of stations that face away from each other and now fits with a longer run-out, and a line that fits today and keeps the same route.
