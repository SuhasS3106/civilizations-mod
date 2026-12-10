# 0004 Road cache and server-side validity

## Context

A building entrance must touch the road network of the village. The network is made of path blocks that connect to the village centre. The world has no event for "a path block changed". The player also needs to see at once whether a ghost position is valid.

## Decision

The server scans the path blocks in the loaded chunks near the village and keeps the connected network for 20 ticks for each village. The scan does not load chunks. The mod does not use a block-change listener.

The client does not check validity. It sends the ghost position to the server, and the server answers with the list of problems. The server also checks the order again when the player confirms.

## Consequences

- A path change shows in the ghost colour within one second. Confirm always uses the data of the moment, because the server re-checks it.
- A scan for a village with a build radius of 64 reads about 20,000 columns at most once each second for each ghost query stream. Query rate is limited to one query for 2 ticks for each player.
- The ghost can show a valid position that the server then refuses, when the road changes in between. The refusal message names the first problem.
- The client needs no copy of the block rules or the village state. The client code stays small.
