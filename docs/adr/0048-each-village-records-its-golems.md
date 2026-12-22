# 0048. Each village records its golems

## Context

The server counted the iron golems in a box around the village. It made a new golem when the count was too low. A golem outside the box, or in a chunk that was not loaded, was not in the count. Thus, a player could lead golems away and get new golems without limit.

## Decision

Each village saves the id and the last known position of each of its golems. The number of records is the number of golems.

- The server updates the position each time that it checks the village, when it saves, and when the golem unloads.
- The server removes a record when the golem dies or is removed from the world.
- The server also removes a record when the chunk of the last known position is active but the golem is not there. This repairs a record after a crash.

## Consequences

- A golem that is far away still counts. The village does not replace it until it dies.
- A golem that goes to a different dimension leaves the record. The village can then make a new golem.
- Extra golems in old worlds stay. The server records them when they load, and the village makes no new golem while there are too many.
- `GolemSpawnsGameTest` detects a break.
