# 0088: The settlements of a king work together

## Context

An NPC kingdom reached the gunpowder era, but not the industrial era. A test with a real economy showed these causes:

- The capital got approximately 10 units of wood in a day, and library level 4 costs 700. The other settlements had full wood storage and many crowns that they never used.
- The capital had no place for the arsenal, the steelworks or the next level of the library. The king asked for the same building again and again.
- The king stopped the purchase of metal at 200. `steam_and_steel` costs 250, and later topics cost more.
- A claim of a deposit needs 4 builders. The capital had 2.
- The coal of the mine filled the storage of the capital, and then the capital had no space for metal.
- A dock went on dry land, or the king asked for it for ever.

## Decision

These rules are for NPC kingdoms only.

- Each day, each settlement sends its crowns above 1,000 to the capital, and up to 32 units of wood above 100. The capital takes wood until half of its storage. Nothing is made: what one settlement gets, a different settlement loses.
- A settlement remembers for 30 days that it has no place for a building (`noPlaceSince`). The king then asks a different settlement. If no settlement has a place, the king asks for something else.
- The army camp, the stable, the siege workshop, the portal building and the star fort stay in the capital.
- If the king asks a different settlement, the capital sends the goods and crowns that this settlement does not have. It does this only if it can send all.
- The king buys metal for the next topic at the usual price, up to 50 in a day, and keeps 1,000 crowns.
- The capital has 4 builders while the king wants a deposit.
- A camp sends a good, except wood, only until it fills one eighth of the storage of the capital, and at least 100 units.
- A king can claim a deposit in an area that is not loaded, at the usual price and with the usual rules. The seed gives the heights. The land must be above the sea and almost flat. The outpost then grows without loaded chunks.
- A dock needs water. A settlement that is not loaded does not build one, because its water is not known.

## Consequences

- The crowns and the wood move without a wagon, as in the trade between kings. An enemy cannot take them on the way.
- A settlement of a king is a poorer target, and the capital is a richer one.
- The ground below a far outpost is not prepared, as for the buildings of a far settlement.
- The search for a dock looks at one place only. A king with a coast can be without a dock. See `docs/issues.md`.