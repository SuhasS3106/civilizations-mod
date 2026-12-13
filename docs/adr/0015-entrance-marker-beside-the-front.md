# 0015 Entrance marker beside the front

## Context

The new town hall, warehouse and train station templates put the entrance marker at the back corner `(0, 1, 0)`. The doors are at the front. A player had to build the road behind the building. The agent could not place the town hall near a path.

The entrance of one building must stay at the same cell in all levels (ADR 0003). The door of each level is at a different cell, because each level is bigger. So the entrance cannot be exactly in front of every door.

## Decision

The entrance marker is in the column `x = 0` of the template, at layer 1, on the row of the front of level 1. The row is 11 for the town hall, 10 for the warehouse and 10 for the train station. The cell is the same in all levels of a building. It is free (air) in all levels.

The row is at the front edge of level 1. A road in front of the level 1 building touches the entrance. The road also touches the entrance in the higher levels. No block changed, except that the marker moved.

## Consequences

- Players put the road along the front of the building and extend it to the west edge of the building.
- An upgrade keeps the entrance cell, so an upgrade is valid on the same road.
- The town hall level 5 uses row 11 as well. Its footprint is longer, so the entrance is at the west side of the hall.
- A new template must keep the same entrance cell in all levels of a building.
