# 0012. Growth orders wait for the loaded area

## Context

A ruled village decides each day what it needs: food, beds or storage. This decision uses only the village data, so it is the same for a near village and a far village.

A growth order needs a site and work items. The site search needs the road network. The work items need the terrain. Both need loaded chunks. The mod never loads a chunk for a growth order.

## Decision

- The need is decided in the daily step only. A far village keeps its need.
- `GrowthService` orders the building only when every chunk of the road scan area is loaded. A far village orders it when the player returns.
- The labour for a growth building starts at the order, not at the need. This is a known difference from the approach for near work.
- One growth job at a time. The treasury keeps a reserve that growth never spends.

## Consequences

- A far village can wait many days with an open need. It then orders one building.
- The simulation stays deterministic. The adapter is the only part that reads the world.
- A later change can find the site from cached terrain. Then a far village orders at the need. This change is not in this plan.
