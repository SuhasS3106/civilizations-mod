# 0058: The realm map shows only explored land

## Context

ADR 0050 made the full map visible to each player from the first day. The player saw terrain and settlements in all directions immediately after the crown. This removed the reason to explore.

## Decision

- The state stores the explored chunks of each player (`ExploredChunks`). One bit is one chunk. A tile of 16 × 16 chunks is one key and four numbers in `state.dat`.
- The game records exploration from the first join, before the player has a crown. A player reveals all chunks in a radius of 8 chunks.
- The land of the kingdom of the player is always visible.
- Fog covers all other land. The fog moves slowly. It is only on the map, not in the world.
- The fog has no hard edge. It becomes thin across 6 chunks on each side of the edge of the explored land (`SightPart.FADE_CHUNKS`).
- The server sends a terrain tile only if the tile has explored land or is less than 6 chunks from it. The thin fog needs this terrain below it. The server does not send settlements that the player did not explore.
- `MapReach` limits the movement of the map to a box around the settlements of the player, the discovered districts and the explored land, with a margin of 512 blocks.

This replaces two decisions of ADR 0050: that all settlements in the window are visible to all players, and that each tile in the window is sent.

## Consequences

- A tile is approximately 40 bytes. A player who explores 10,000 chunks adds less than 5 KB.
- Chunks that a player visited before this change start with fog. Discovered districts and the own land stay visible.
- The forecast from the seed stays. It draws the explored land that is not loaded.
