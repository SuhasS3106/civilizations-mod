# 0038 Docked train centred on the whole platform

## Context

Each platform track of a station has two throat edges, one from each station node. A throat edge runs from its node, through an S-curve, to the platform end (the port), and then to the middle `M` of the platform. The two throat edges of one track both end at `M`.

A train stopped at the end of its route, which was `M`. The locomotive stood in the middle of the platform and the coaches stood behind it, off the platform, in the S-curve. A level 1 platform is only 13 to 17 blocks long, so most coaches were not on the platform. The fit check used the whole throat length, so a train much longer than the platform was allowed.

## Decision

- A docked or arriving train uses both throat edges of its platform track. The cars behind the locomotive are centred on `M`. The locomotive stands beyond the platform, at one end.
- Let `loco` be the length of car 0 and `rest` the sum of the other cars. Then `dockOffset = loco + rest / 2`.
- An arrival route ends with the near throat forward and the far throat reversed. The train stops at `dockOffset` after the start of the far throat.
- A docked train keeps `platformEdgeId` = the near throat (the one that the main edge attaches to). The far throat comes from `RailRules.farThroat`. The renderer draws the docked train on the far throat forward and the near throat reversed. At docking, only the locomotive changes ends.
- A departure route starts with the far throat forward and the near throat reversed.
- A platform track is free only when both throat edges are free. Every hold and every release applies to both throat edges.
- A train fits when `rest` is at most the platform length `P` of every platform track of the two stations, and `dockOffset` is at most the far throat length minus `NODE_MARGIN`. `TrainDispatch.longestTrain` returns the longest total length, `loco + P`, with the margin rule applied.
- A train on an old save with a route that ends with a forward throat stops at the chain end and docks on that edge, as before. A docked train without a far throat is drawn the old way.

## Consequences

- The coaches of a docked train stand on the platform.
- Lines at the two ends of one station now share the platform tracks of that station. A train on one line can wait for a platform that a train on another line holds.
- A train that is already on a line keeps running when a platform change makes it too long.
- The locomotive faces the other way after docking. Players who ride the locomotive see it change ends.
