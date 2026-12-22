# 0047. Territory is unknown until the background work ends

## Context

The first query for a district, its neighbours or its holder needs world generation samples. One query can take more than one second. The royal screen and the border titles made these queries on the server thread. The server stopped for that time.

One shared cache held the chunks of all map viewers. Three viewers in different kingdoms filled it. Each viewer then removed the chunks of the others, and the server sent the maps again and again.

## Decision

- The royal screen and the border titles do not compute territory on the server thread. `TerritoryService` computes districts, neighbours and holders on its executor. The debug command for a district still computes on the server thread, because it must give a full answer.
- A query returns an empty value until the result is ready. `holderReady` tells the caller if an empty holder means "no holder" or "not known yet".
- Each viewer holds a `TerritoryRegion`. The service keeps only weak references to the regions.
- The server starts this work when a ruler joins, before the ruler opens the screen.

## Consequences

- The royal screen opens at once. The territory colours can appear some seconds later.
- Code that uses `holder` must accept an empty value. Code that acts on "no holder" must call `holderReady` first.
- The worldgen checks `royalScreenNeverWaitsForTerritory` and `bordersNeverWaitForTerritory` detect a break.
