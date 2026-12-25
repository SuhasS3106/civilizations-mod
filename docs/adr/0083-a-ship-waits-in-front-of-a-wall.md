# 0083. A ship waits in front of a wall and looks for a new route

Date: 2026-12-25. Status: accepted.

## Context

A sea route comes from the shape of the world before players change it. A player can build a wall in the sea. `SeaRoute` could find the first blocked cell and a route around it, but no code used this. Thus, ships sailed through walls.

## Decision

- `SeaWatch` looks at the route of each army at sea one time each second. It looks only at loaded chunks.
- A block with a collision shape at the surface of the water is a wall. Ice is not a wall, because frozen seas are normal.
- Blocks in the cell of the ship and in the cell where it lands do not count. There is no route around these cells, so a dock there would hold the ship without a time limit.
- `SeaLookout` keeps the blocked cells of each army until the army lands. A new route goes around all of them.
- The army waits while the search runs. If there is no other route, it waits until the wall is gone. Its squads report `sea_route_blocked`.
- The wait and the blocked cells are not saved. After a restart, the next look finds the wall again.

## Consequences

- A player can close a strait with a wall.
- A wall far from all players does not stop a ship.
- A ship goes through a wall that a player builds very near to it.
- A closed harbour can stop an army at sea without a time limit. There is no order to go home.
- The code checks the line of the route, not the full width of the ship.
