# 0080. A Nether journey is a part of a march

Date: 2026-12-25. Status: accepted.

## Context

Soldiers and messengers use a Nether road between two portals of their kingdom (section 9.1 of the author decisions). One block in the Nether is 8 blocks in the overworld. A march was a line of places in the overworld. Sieges, supply, healing, battles and the clock at the town hall read the position of a soldier, and none of them knows a dimension.

## Decision

- A march can contain **portal legs**. A portal leg has no length. The first one goes into the Nether, and the next one goes out. `March.inTheNether()` tells where the march is.
- **The record of a soldier in the Nether keeps the overworld place of the portal that the soldier went into.** Only the march knows the place in the road.
- `PortalLinks` makes one road from the capital to each other town with a permitted portal. If the capital has no portal, the town with the lowest id takes its place. The kingdom needs the topic "Portal messengers". An army also needs "Portal armies".
- An army takes the road only if it is faster than the land. A supply wagon can use the road, and it has no body in the Nether. An army with a different craft takes the land.
- Each builder of the two towns finishes 4 road parts each day. This is a number. No chunk is loaded.
- `NetherRoads` puts a finished part into the world when its chunks are loaded. It fills air also, so lava in the way is removed. It sends no block updates, so lava near an open end does not flow in.
- A road is always an L with one corner. Its height comes from the id of the link, so roads of different links do not touch at the same height.
- Each end has a real portal, so that Minecraft leads a player from the portal in the town to the road.
- A part is broken when 4 or more of its blocks are missing or in the way. A broken part closes the road. Builders repair broken parts first.
- Near a player, soldiers and messengers have bodies in the Nether. `NetherColumn` moves the soldiers along the road and makes them hit back. The battle code of the overworld does not run there.

## Consequences

- No code outside the march needs to know the Nether.
- An army in the Nether cannot meet a different army, because a kingdom uses only its own roads. Only players can ambush it.
- An army that gets the order to stop in the Nether goes to the next portal first.
- If a road breaks with an army in it, the army waits until the repair.
- A road replaces the blocks in its way, also the blocks of a player.
- A town that loses its portal loses its road. The blocks stay in the Nether. An army in the road can still go out.
