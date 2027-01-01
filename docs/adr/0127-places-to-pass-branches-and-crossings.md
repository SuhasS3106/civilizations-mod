# 0127: Places to pass, branches, crossings and mountain routes

## Context

A single line let only one direction go at a time. A new line could not meet an old line. Lines from mountains got no route: the search for a route did not know the height of the track. The track left the slope and was 20 to 60 blocks in the air, where only a straight and level bridge is permitted.

## Decision

**Joints.** A joint is a part of a line where all tracks are one track. A single line with places to pass has two tracks that are joined almost everywhere. A line that keeps a narrow bridge has tracks that are joined on the bridge.

**One rule for shared track.** A flat crossing, a joint and the shared part of a branch are the same thing for a train: one section that one train holds. A train takes it only if it can go on to the next place to wait.

**Crossings.** For each old line in its way, the planner compares a flat crossing, a way above and a way below. It takes the cheapest permitted way. A flat crossing needs an angle of at least 45 degrees, equal heights, and an old line on the ground.

**Branches.** A branch is a usual line between two stations. Its last part uses the track of the old line. The player pays only for the new part.

**Mountain routes.** The planner first uses the quick search, which follows the ground, and then tries detours. If all fail, a second search (`TrackClimb.WithGrade`) also keeps the height of the track, with a grade of 0.12 and then 0.14. It makes the way longer until the track can go down. The quick search stays first, because it is faster and its lines are good on usual land.

## Consequences

- Two trains never stand nose to nose on a single line.
- A refused line needs more time, because the planner tries both searches.
- `RecordedLandTest` plans 60 lines on recorded land, and the world check `railLinesFitTheLand` plans 40 lines on generated land. They do not count two groups as errors: no way over land, and a station at a cliff. In front of such a station the ground is more than 16 blocks below the lowest possible track. `FitOutcome.Unfit.isForcedByTheLand` is the one owner of this rule. Of the other lines, at most 10 % can be refused. At least 48 of the 60 recorded lines must be possible.
