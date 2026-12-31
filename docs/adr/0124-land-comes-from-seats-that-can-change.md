# 0124: Land comes from seats that can change

## Context

ADR 0041 calculated the first owners from the world seed. This had three problems.

- A flag settlement had no land on the map.
- A resource land went to a kingdom by chance. A kingdom had patches of land far from its towns.
- A border did not move when a town changed its owner.

## Decision

A **seat** is a town that can own land: a founded town, a town of the world plan, or a settlement from a flag. `Seats` has the list of the seats and the realm of each seat.

`LandMap` calculates the land from the seats in five steps:

1. Each seat gets the chunks in its reach.
2. A small gap between seats goes to the adjacent land.
3. A resource land goes to the seat with the longest common border, unless it has a claim.
4. A resource land with a settlement from a flag in it belongs to that settlement, unless it has a claim.
5. A piece of land that has no connection to its seat goes to its neighbour.

`LandMap` calculates the land in tiles, and `Territory` keeps the tiles. A `Territory` has fixed seats. When a seat changes, `TerritoryService` calculates a new `Territory` on the worker and then replaces the old one. The old map stays in use until the new map is ready. `LandChange` has the difference between the two maps.

This decision replaces points 3 and 4 of ADR 0041.

## Consequences

- The borders of a seed are different from the borders before this change.
- The save has no new data, except two fields of a flag: the planter, and the mark that shows that the flag took its land.
- A flag can take land from a different kingdom. That kingdom becomes angry one time.
- A flag from an old save makes no kingdom angry.
- A new border shows a short time after the change, not in the same tick.
- Relations and the flags of computer kings use a report that the worker writes one time each day. The report can be one day old.
