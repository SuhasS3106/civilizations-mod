# 0126: Lanes, tracks and gates

## Context

ADR 0027 gave each side of a station one node, and each line one curve. Two lines at one side used the same point, and a line had one track. Trains on two lines could touch in front of the station.

## Decision

**Lanes.** A line has 1 to 5 tracks. Track 1 is the curve of the line and never moves. Each other track is a curve 4 blocks farther to one side (`RailEdge.side`). `RailEdge.spline(lane)` is the one owner of these curves.

**Gates.** The node of ADR 0027 stays. It is now the centre of a gate with 5 places, 4 blocks apart. Each track of each line has its own place. A throat has one curve from each place to its platform. Trains whose ways cross in front of a station wait for each other.

**Number of tracks.** A station of level 1 or 2 permits 1 track, level 3 permits 2, level 4 permits 3 and level 5 permits 5. The smaller station decides. The free places of the two gates also set a limit.

**Upgrade.** The player pays only for the new tracks. The old tracks stay open. If a bridge is too narrow, the player selects one offer:

- *Wide bridge:* the line closes until the bridge is ready.
- *Keep the bridge:* the tracks join on the bridge (ADR 0127).

**Wider bridge from the start.** A new single line with a bridge has one more offer: a bridge with room for two tracks (`RailEdge.bridgeTracks`). The second track then pays for no bridge work, and the line stays open.

**Bridges.** Each bridge is straight, level, and parallel to an axis of the world. A line with more than one track has a curve radius of at least 48 blocks.

This decision replaces the single point of ADR 0027. The other parts of ADR 0027 stay.

## Consequences

- An old save loads. An old line has one track at the middle place.
- A branch line cannot get more tracks.
- A station at a cliff can get no line if no legal track can go down from it. The news on the Realm page gives this reason.
