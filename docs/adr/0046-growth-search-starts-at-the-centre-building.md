# 0046. The road network starts at the centre building

## Context

The growth search puts new houses along the road network. The network started from path blocks near the centre of the village. A large town hall covers the centre, so no path block was near it. The network was empty and the village did not grow.

The search also stopped after a fixed number of tries. Places that a road or a building already used took most of the tries. In a dense village, the search stopped before it found a free place.

## Decision

- The network also starts from path blocks near the footprint of the building that covers the centre.
- Only a free place uses a try. The search rejects an occupied place first, because that check is cheap.
- Each village has its own tick for the growth check. The village id sets the tick.

## Consequences

- Villages with a large centre building grow.
- Two villages do not run a search in the same tick, unless their ids differ by a multiple of the interval.
- The worldgen checks `streetsFormOneNetwork` and `houseFitsBesideAStreet` detect a break.
