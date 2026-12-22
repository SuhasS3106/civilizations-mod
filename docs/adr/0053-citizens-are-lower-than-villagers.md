# 0053. Citizens are 1.9 blocks high

## Context

A Minecraft villager is 1.95 blocks high. A doorway is 2 blocks high, and a carpet is 0.0625 blocks high. A villager on a carpet needs 2.0125 blocks. Thus, a citizen could not go through a door with a carpet beside it. It stopped at the door frame, and other citizens collected behind it. The town halls and the train stations have carpets.

## Decision

The collision box of a citizen is 1.9 blocks high. The model does not change.

`DoorwayTraffic` also reads a floor cover of 0.125 blocks or less as free floor. Before, a citizen in the middle of three carpets was in a "corridor", and it could not wait on a carpet.

## Consequences

- A citizen on a carpet needs 1.9625 blocks and goes through each doorway of 2 blocks.
- The author can put carpets beside doors.
- Vanilla villagers and zombies still stop at such a door.
