# 0133 Shared railways

## Context

A line between two kingdoms needs the agreement of each kingdom that it serves or crosses. Money, ownership, use and war must follow one rule, near and far from a player.

## Decision

### The deal

One deal record (`RailDeal`) belongs to one edge. The network saves it. It has parties, a stage (proposed, running, closed), the number of tracks and the permission for soldiers. The first party is the proposer. The second party is the partner. Each further party is a kingdom that the route crosses.

A change to a proposal removes the agreement of each other party. A proposal ends after 3 days. It ends also when a party loses its station village.

The work starts when each party agrees. Each party pays its share of the price and of the fees. The proposer pays the remainder of the division. If one party cannot pay, nobody pays. The line holds the fee of a crossed kingdom and pays it when the line is complete. A deal that ends early gives back the money that the work did not use, in the shares that the parties paid.

The proposer cannot build a dealt line with the button for an own line. A dealt line cannot get more tracks and cannot have branches.

### The route

The one planner treats the land of a founded kingdom as closed, unless the kingdom is a party of the line. For a proposal, the planner first uses the land of the two ends. If it finds no route, it uses the land of each kingdom that is not at war with the proposer. The kingdoms along the centre of that route become parties.

### Land and capture

The holder of the land below a piece of track owns and repairs that piece. Land that nobody holds belongs to the party with the largest share. Land that the territory service did not yet read keeps its earlier holder. Each main line now records the holder of each chunk.

The design says that no one saves the holder. This step saves it, as ADR 0130 does for divided lines, because the simulation has no access to the territory service and must give the same result far from a player.

The map draws the route of each proposal.

A capture does not divide a dealt line. The deal hands the place of the former kingdom to the new owner of the station village. The deal closes if the new owner is an enemy or is hostile to a party. The deal ends if one kingdom owns the two ends.

### War

A war between two parties closes the line at once. A hostile relation closes it after 3 days. A closed line has `closed = true`, and `RailPaths` does not use it. A new proposal between the same stations opens it again without a price.

A train does not enter the land of an enemy. The limit comes from the war state on each tick, not from the deal. A train that is in the land of an enemy has one day to leave. It uses closed lines to go home. After that day, the holder of the land takes the train. Troop trains are outside this rule. An armoured train is a military vehicle and does not stop at the border of an enemy. The user confirmed this on 2027-01-01.

### Use

A partner can stop at the open stations of a deal and can buy a train at its own end. An owner can close its station. Soldiers use a dealt line only if the deal permits it. If the guest is at war with a third kingdom, each host answers one question for that war. A computer king permits it for a trade partner. An enemy of the guest then has the war reason `passage` against the host.

### Income

A train takes to a foreign town only goods above the stock that the home village keeps, and only if no own stop is short of the good. The foreign town pays the market price. It takes only what it is short of, can pay and can store. No food goes to a foreign town.

A citizen without a job can visit a foreign town. The visitor pays the fare on arrival. A later train takes the visitor home. If no train can do this, the visitor returns home at once.

## Consequences

- `RailNetwork` saves deals and visitors. `RailEdge` saves `closed`. `TrainState` saves `homeBy`. Old saves load.
- The balance values are in the settings (`DealSettings`).
- The fare is new money. The goods money moves from the treasury of the town to the treasury of the train owner.
- The rail screen makes and answers proposals with the right for diplomacy. There is no command for a deal.
- A computer king answers proposals and makes them ([ADR 0136](0136-computer-kings-and-railways.md)).
