# 0059: A settlement holds the ground it stands on

## Context

`Reach` starts at the centre of a settlement and pays a cost for each chunk (ADR 0041). Rivers, biome changes and resource lands could stop it before the edge of the settlement. Thus, some chunks inside the walls had no owner, and the "Wilderness" title appeared in the middle of a capital. On one seed, 40 of 85 settlements had such chunks.

`BorderTitles` also read the holder of a chunk first and asked if the result was ready second. When the result arrived between the two calls, an empty answer looked like wilderness.

## Decision

- Each chunk that the ground pad of a settlement touches belongs to that settlement at no cost.
- `BorderTitles` asks if the result is ready before it reads the holder.

## Consequences

- The borders of some settlements become a little larger in existing worlds.
- The worldgen check `settlementsHoldTheirOwnGround` fails if a settlement does not hold all its ground.
