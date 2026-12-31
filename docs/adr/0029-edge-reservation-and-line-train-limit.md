# 0029 Edge reservation and the line train limit

[ADR 0125](0125-sections-stops-and-the-order-of-trains.md) replaces this decision.

## Context

A line is a single track between two stations. A station has 1 to 5 platform tracks. More than one train can use a line. Two trains that drive toward each other on a single track can never pass. A train that arrives at a station with no free platform blocks the line. The mod has no signals and no passing places.

## Decision

- Each edge is one block section. One train at a time holds an edge. `RailNetwork.edgeHolder` saves the holder of each edge.
- A docked train holds its platform edge (a throat edge).
- Before a train departs, it holds the main edge and a free platform edge at the other station in one step. If one of them is not free, it holds nothing and waits.
- When the rear of the train passes the end of an edge, the train releases that edge. It never releases the destination platform edge while it moves.
- A line has at most `platforms(A) + platforms(B) - 1` trains. The purchase of a train is refused when the line is full.
- A station cannot be upgraded or demolished while a train holds one of its platform edges or is docked there.

## Consequences

- No deadlock: one platform is always free, so the holder of the main edge can always finish its trip.
- No signals are necessary.
- Only one train at a time drives on a line, also a long line. Passing places can come later as new nodes that split a main edge.
- A train whose destination station is gone turns back and docks at its origin station. If the origin station has no free platform, the train shares a platform edge. This case is in `docs/issues.md`.
