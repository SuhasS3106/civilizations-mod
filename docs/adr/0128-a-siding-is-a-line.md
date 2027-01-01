# 0128: A siding is a line, and the train keeps its station track

## Context

A camp of an outpost is not at the station. The specification (section 9.2) gives each camp a siding with a loading platform. A siding needs a way over the ground, a price, builders, a picture on the map, and rules for trains. A line already has all of these.

A train that leaves its station track and comes back can lose that track to a different train. The two trains can then wait for each other without an end.

## Decision

**A siding is a usual line.** It is a `RailEdge` of the kind `MAIN` that starts at the gate of the station. It ends beside a loading platform and not at a second gate. A small record `Siding` in `RailNetwork` gives the camp and the platform. The construction, the sections and the renderer of a line do the work.

**The game searches, and the player accepts.** `SidingSurvey` tries the four sides of the camp and two directions for each side. It uses exact arcs from the gate to the platform, and not the search on a grid. The grid has cells of 16 blocks, and it is too coarse between the buildings of a camp. The offer stays open until the player accepts it.

**The platform comes after the track.** The quote includes the price of the platform in crowns. The game orders the platform when the track is open. Thus a platform never stands without a track.

**The train keeps its station track.** A goods train goes to the siding, loads, and comes back to the same track. That track stays held for the full trip.

**A siding is optional for a train.** If a train is on the siding, or if the gate is not free, the next train loads at the station. It does not wait. The same rule applies when the siding has a gap or is on divided land. A troop train never goes to a siding.

**A train takes a crossing only if it can go off it.** The storm test with sidings found two faults in the rule for flat crossings. They also occurred without sidings. The place to wait now includes the length of the train, and a train that stands before a crossing must hold it before it moves.

## Consequences

- A station track is not free while its train is on a siding. A station with one track can serve one goods train at a time.
- One outpost has one store for all its camps. Thus a train goes to one siding at each stop.
- A camp on difficult ground can get no siding. The Rail panel shows the entry, and carts bring the goods to the station as before.
- To demolish the camp or the platform closes the siding.
