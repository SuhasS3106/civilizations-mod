# 0109: Block damage and paid repair

Date: 2026-12-27. Status: accepted. It replaces the rules for peace in ADR 0107, point "Crush".

## Context

The guns of vehicles broke blocks only in a war, and only a few blocks. A player who fired at a wall in peace saw no result. The citizens repaired all damage without a payment.

## Decision

- **Blocks break everywhere.** The shots of a player and of a vehicle break blocks in peace and in war, also in the own town. The option `vehiclesBreakBlocksInPeace` limits this to wars. Missiles that the computer fires break nothing in a town that is not at war with them.
- **Strength.** The strength of a block is its explosion resistance multiplied by the factor of its structure. A wall has the factor 3. A building has the factor of its level, or the factor of its category.
- **Strain.** A block keeps the force of the hits that did not break it (`BlockStrain`). It forgets them after 5 minutes. The memory is not saved.
- **Limits.** An explosion breaks at most 40 blocks in a radius of 3. The server runs at most two explosions in one tick. Containers, beds and the flag never break.
- **Hits in peace.** A hit by a player on a town costs reputation with its kingdom: 1 to 10 points, by the number of blocks. A shot also lowers the relation of the two kingdoms, and this can give a reason for war. It costs nothing in a war or for members of that kingdom. A stray shot of a computer vehicle costs nothing.
- **Price of a repair.** The price is the construction price of the current level multiplied by the damage. Each good is rounded up. The damage is the share of the missing blocks, or the share of the lost health if that is higher. If the land is not loaded, only the lost health counts. `wall_prices.json` has the prices of the wall parts.
- **Payment.** The town pays at the start. New damage stops the repair and needs a new one. No repair starts in a siege. A person needs the right to build.
- **Kings.** A king of the computer pays the same price. Each day, each of his towns starts the repair of its most damaged structure that it can pay.
- **Work.** The builders put the missing blocks back from the bottom. A block that the player put in the place of an old block stays, and it does not count as missing.
- **Paths of citizens.** A changed block makes a citizen calculate its path again only if the block is near the rest of that path. The game does this for a much larger area, and this was the largest cost of a town under fire. See the [load report](../battle-load-report.md).

## Consequences

- A citizen does not immediately use a new shorter way through a hole in a wall.
- A town of a player stays damaged until the player pays. There is no free repair each day.
- Gates that have health only, without lost blocks, keep their free repair.
- After a restart of the server, blocks forget their strain, but a paid repair continues.
- If a block cannot be put back, the repair ends without it. The list then no longer shows the building.
