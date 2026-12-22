# 0052. The map keeps known borders when it moves, and bakes forests

## Context

When the player moved the realm map, the server replaced the territory region with a new, empty region. All borders disappeared until the background work ended (ADR 0047).

The map also drew each tree of a forecast forest separately. One tile had approximately 1,300 trees, and each tree was two draw operations in each frame. The interface of Minecraft compares each new element with earlier elements, so the cost increased faster than the number of trees.

## Decision

- A new territory region starts with the values of the region before it, where the two regions overlap. The background work calculates only the missing chunks.
- The client bakes the trees of a forecast tile into one transparent texture for each map rotation. A background thread does this work.
- The trees of the loaded village stay separate, because buildings can stand in front of them.

## Consequences

- Borders stay visible while the map moves. Only new land at the edge has no border for a short time.
- A forest tile needs one draw operation for its trees.
- A canopy texture uses more memory than separate sprites.
- A change of the owner during a move shows after the next territory update, the same as before.
