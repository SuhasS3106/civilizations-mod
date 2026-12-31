# 0106: The armoured train uses the lines of the railway

Date: 2026-12-27. Status: accepted.

## Context

The armoured train moved as a tank. It turned on the spot and did not need rails. The trains of the towns follow a route of the dispatcher, but a player drives the armoured train by hand.

## Decision

- The armoured train has its own kind of movement, `rail` (`RailMovement`). It moves along the curves of the railway (`RailTrack`), which the server and the client both know.
- It gets its yaw and its pitch from the places of its front wheels and its back wheels.
- It stops when its wheels come to the end of the rails. A and D do not turn it. They select the line at a switch.
- The command makes it only less than 3 blocks from a rail.
- The arsenal makes it only if a rail is less than 48 blocks from the arsenal. The plan said 3 blocks. A building is almost never that near to a rail, because the railway keeps its land free. With 3 blocks, no town could make the train.
- Rails of vanilla Minecraft do not count.

## Consequences

- The computer moves the train to the place on its line that is nearest to its goal. It does not look for a route through switches.
- The armoured train and the trains of the towns did not know about each other. [ADR 0125](0125-sections-stops-and-the-order-of-trains.md) closed this point: they use the same sections, and they can hit each other.
- A train in an old save that is away from the rails stays where it is.
