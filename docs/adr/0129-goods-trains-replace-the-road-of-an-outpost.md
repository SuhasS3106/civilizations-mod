# 0129: Goods trains replace the road of an outpost

## Context

An outpost sends its goods to its parent by road each day. When a train also has the two places in its stops, the two ways compete for the same goods. Before this decision, a train carried only the goods that a player ordered.

## Decision

**Only an outpost gives automatic goods.** A train that loads at an outpost takes what a later stop needs. The road has the same rule. A town of a player has no limit for the goods that it wants. Thus, if towns also gave goods, a train would carry the same goods to the next town and back.

**Orders come first.** Automatic goods use only the space that the orders of the player do not use.

**A stop gets what it needs.** Goods for a later stop stay on the train. If no later stop needs a good, the train unloads it. Else it would stay on the train after a change of the stops.

**Water is not an automatic good.** The road does not carry it either.

**The road stops when a train carries the goods.** `OutpostLinks.trainsCarry` asks two questions. Does a train with a goods wagon have the two places in its stops? Is there an open way between them? If the train is sold or the way closes, the road starts again on the same day.

**An open line gives a link of the kind `RAIL`.** The daily road step sends nothing on it.

## Consequences

- An outpost that became a town no longer gives automatic goods. The player must order them.
- Automatic goods count as goods that moved. A camp with a train can thus grow into a town.
- Other systems that read links now see the rail links: news, water, supply of armies and the telegraph. Step 5 of the rail network decides the rules for these.
