# 0060: Buildings cost goods and settlements gather wood

## Context

Most buildings of levels 1 and 2 cost only crowns, from the time before goods existed. Wood came only from trees on building sites. Ore and metal needed an outpost, but the game has no order to claim land yet. Thus, a player could not earn metal at all, and a wood cost on each building could stop a settlement.

## Decision

- Each level of each building costs crowns and wood. Metal starts at level 2 of the refinery and the train station, and at level 3 of most other buildings. No first level costs metal.
- A settlement gathers 8 wood each day, and 1 more for each idle adult without a camp to work in. Gathering stops when wood fills half of the storage.
- A camp in a settlement works with idle adults, at half the speed of a camp at an outpost.
- A new settlement starts with 60 wood. A new capital starts with 120 wood.

## Consequences

- A settlement can always earn the wood for a first level, also without a warehouse. A test compares the costs with the storage.
- An outpost stays better: it works at full speed.
- The citizens who work in a camp of a settlement stay idle in the citizen list. They do not walk to the camp.
- NPC settlements also pay wood for growth. Their growth waits when they have no wood.
