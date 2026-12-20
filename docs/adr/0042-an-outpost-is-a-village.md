# 0042. An outpost is a village

## Context

A ruler claims resource land far from the settlements. The land needs buildings, citizens and goods. The code already has a model for villages. It has buildings, citizens, stations and trains. A second model for outposts would copy this code.

## Decision

An outpost is a `Village` with `kind = OUTPOST`. It has a `parentId` and a `districtKey`. The parent pays for its costs. The parent receives its taxes and its goods.

The `Claims` class in `sim/kingdom` owns the claim:

- `start` checks the rules and creates the outpost village. It moves four builders from the parent.
- `finish` writes the claim in `claimedLands`. If another kingdom holds the land, the outpost is cancelled and the parent gets a full refund.
- `settle` runs each day. It finishes each outpost that has a building and has no claim yet.
- `followParents` runs each day. An outpost joins the kingdom of its parent. If the parent is gone, the outpost gets the nearest settlement of its kingdom.

Costs of an outpost building and of its bunkhouse are paid from the parent. `ConstructionOrders` and `PlacementValidator` take a `funds` village for this.

## Consequences

- The buildings, citizens, stations and trains of an outpost use the current code.
- The outpost keeps its own treasury and stockpile, but the parent pays every cost. The outpost treasury stays empty.
- The claim is written one day after the first building is finished, not at the moment of the finish. This is a delay of at most one day.
- A cancelled outpost does not salvage its blocks in the simulation. The world step is not part of this decision.
- Outposts have no approval, no emigration and no growth of their own. This is not yet implemented.
