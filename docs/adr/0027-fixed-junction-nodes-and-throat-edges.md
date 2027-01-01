# 0027 Fixed junction nodes and throat edges

[ADR 0126](0126-lanes-tracks-and-gates.md) replaces the single point of a node with a gate of 5 places.

## Context

A train station has 5 levels. An upgrade moves the track rows and widens the footprint from 17 to 53 blocks. A main line that connects directly to a platform track would break at each upgrade.

## Decision

Each station gets two fixed junction nodes. The mod calculates them once, from the level 5 template, when the station first appears in the network:

- A node is 40 blocks past the end of the level 5 tracks, on the track axis.
- Across the axis, the node is at the centre of the level 5 group of tracks.
- The mod saves the nodes. An upgrade never moves a node.

The station owns its throat edges. A throat edge runs from a node into the station, to the middle of one platform track. It is an S-curve from the node to the track end, then a straight line along the platform. At an upgrade, the old throat edges go to `retiredThroats`, and the mod makes new throat edges for the new level. A throat edge costs no labour.

The columns between the level 5 track ends and each node, 2 blocks wider than the track group, are reserved. Placement and the growth site search refuse a footprint in a reserve of another station.

`StationRail.reconcile` makes the network agree with the station buildings. It runs every 20 ticks. A second run with no change in the buildings changes nothing.

When a station is demolished, its throat edges go to `retiredThroats`. Its nodes stay in place with no station, so the main edges keep their ends.

## Consequences

- Main edges never change at an upgrade.
- The throat area of a station stays free of buildings.
- The S-curve to the outer level 5 track has a minimum radius of at least 24 blocks (`StationGeometryTest`).
- Plan 5 removes the `rail_bed` blocks of retired throat edges.
