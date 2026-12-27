# 0102. Docks far from the town

Date: 2026-12-27. Status: accepted.

## Context

Water is frequently not near the town. A dock had to stand in the town area and touch a road. Thus many towns had no dock. The user wants docks and shipyards near water at a distance from the town, with an automatic path. The path must have the shape of an L, and not a curve.

## Decision

1. **Reach.** A dock or a shipyard can stand up to 200 blocks from the town centre. The number is the field `reach` of the waterside in the building definition.
2. **Path.** The game plans a path from the entrance to the town road (`PathPlanner`). The path has only straight legs along the axes and corners of 90 degrees. One L has priority. If no L is possible, the path has the fewest corners that are possible. If there is no path, the game refuses the dock and shows the reason. Other roads, street plans and rail do not change.
3. **Water on the way.** The path can cross water that is up to 3 blocks deep and 12 blocks wide. It then gets a wooden deck.
4. **Land.** The dock and its path can use free land and land of the own kingdom. Land of a different kingdom is refused. The dock does not claim the land. This is the same as the rule for free land that camps use, but without a claim.
5. **Work.** The builders make the path first, from the road to the dock. Citizens walk along the path in legs of 20 blocks (`PathWalk`), because the path search of the game is not made for such a distance. This applies only to a town that has such a path and to a walk of more than 32 blocks.
6. **Town that is not loaded.** If a player is at the dock and the town is not loaded, no builder can come. The game then does the work without builders, as it does when no player is near.
7. **Kings.** A king uses the same rule. The search is divided: `DockSearches` does one part in each tick, for one town at a time. The limit of a part is a count of work (`WORK_IN_A_TICK`), and not a time. The command of an operator does the full search immediately.
8. **Demolition.** The path stays when the dock is demolished.

## Consequences

- Before, one search of a king could take 96 to 173 ms in one tick. Now a part takes approximately 0.2 ms on average. The first search after a start is slower (approximately 5 ms for its slowest part). In the tests, single parts took up to 12 ms at different places of the search. The probable cause is the load of the computer, but this is not proven.
- A search without a result can continue for more than one minute (1562 ticks in the test). Other kings wait during this time.
- A search is not saved. After a restart, the king starts again.
- A different kingdom can claim the land round a dock later. The dock then stays.
- Old saves load. The field `paths` of a village is optional.
