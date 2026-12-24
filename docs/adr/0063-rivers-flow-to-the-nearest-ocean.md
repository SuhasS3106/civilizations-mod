# 0063: Rivers flow to the nearest ocean

## Context

Water wheels must make electricity from river water. Vanilla river water is made of still source blocks, so it has no direction. The research is in `docs/river-direction-research.md`. The author decided to add only a current, and not to change the shape of rivers.

## Decision

- `RiverDrainage` calculates the direction from the seed. Each 4 × 4 column of a river biome gets the direction of the shortest way along the river to an ocean.
- The way can have a length of 3,072 blocks at most. A river without an ocean in this distance has still water. The limit gives the same answer for each tile, in each order of calculation.
- `RiverMap` calculates tiles of 256 × 256 blocks in the background, one at a time. It keeps the samples of the land, because adjacent tiles need the same samples. It saves nothing to disk.
- The server sends the tiles near a player to the client, because the client does not know the seed.
- A mixin on `FlowingFluid.getFlow` gives the direction to water source blocks that have no vanilla flow. The game uses this value for the push. The blocks do not change.
- The renderer does not get the direction, so rivers keep the still water texture of vanilla. The flowing texture shows the same lines on each block, and the author rejected it.
- Ripples show the current. They are particles that move downstream on the surface. They use the grey tones, the opacity, the biome colour and the pixel grid of the vanilla water texture. White lines did not match the vanilla water, and the author rejected them.
- The current applies from the sea level to 16 blocks below it.
- The strength is 0.3 of a vanilla flow. Vanilla ignores the strength for all entities other than players, so a second mixin applies it to them in a river.
- Water wheels must call `RiverCurrent.at(level, pos)`. The result is a zero vector in still water. The length of the vector is the strength.
- The current is off when the mod Dynamic Waters is installed.

## Consequences

- The current works in existing worlds.
- Ripples appear at most 40 blocks from the player in each axis. The "Particles" video setting decreases their number. A resource pack that changes the water texture does not change the ripples.
- Boats and items without a player drift downstream. A boat that nobody uses does not stay in its place.
- A river between two oceans flows to both sides from a point between them.
- Chunks do not have to be loaded to read the current. The first call for a tile returns still water, until the background calculation is complete.
- The calculation reads the river biome. It does not see a settlement pad that fills a river (ADR 0039), or a change that a player makes. Water that a player places in the column of a river also gets the current.
