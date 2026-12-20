# 0044. A station grows into a town

## Context

An outpost can have a train station far from every settlement. People can live there and work there. The plan asks for a way for such an outpost to become a settlement.

## Decision

An outpost has a stage: outpost, hamlet or town.

An outpost becomes a hamlet when all these hold: it has a train station, it moved goods in the current week, it has a free job, and it is at least 400 blocks from every settlement.

A hamlet gains growth points each day: 1, plus one for every four free jobs, plus one for every 200 goods moved, at most 4. At 8 points, it is due one house. Idle citizens of the parent move in, at most 2 each day, and only into free beds.

A hamlet with 15 living citizens becomes a town. It becomes a settlement, loses its parent, takes a name from its resource, and receives 100 coins from its old parent. It keeps its land.

A hamlet with no goods and no free job for 14 days stops growing. After that, one citizen moves to the parent every 2 days. It never falls below one citizen.

## Consequences

- A town uses the settlement rules from then on.
- Old links point to the old parent. The link keeps working because it uses the village ids.
- The house order and the town hall order are not wired yet. The hamlet logs them for now.
- The distance, the coins, the citizen count and the idle days are fixed values in code. The author must decide where they belong.
