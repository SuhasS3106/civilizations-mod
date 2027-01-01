# 0132 The military complex

## Context

A kingdom needs places for its army near a border or an enemy. A settlement has houses, children and taxes. An outpost stands on resource land only. Section 12 of the rail network design adds a third kind of place.

Many classes asked "is this an outpost?" to find out if a place has citizens, pays taxes or grows. With a third kind, each of these questions has a different answer.

## Decision

**Properties.** `VillageKind` has a set of traits and a centre (a town hall, a flag or nothing). Rules ask for the trait and not for the kind.

**The parent.** The nearest town of the kingdom is the parent of a complex. It pays, and it sends workers, food, recruits and the goods for units. This occurs one time each day and without a carrier. A siege of one of the two places stops it. Fuel, ammunition and the goods of an arsenal must arrive by train. If a complex or its parent changes its owner, the complex gets the nearest town of its own kingdom.

**Size.** The radius is in `Village.buildRadius`. A new complex has 112 blocks and an enlarged complex 144.

**Buildings.** All buildings of the category "military" can stand in a complex. Other buildings need `"serves_soldiers": true` in their file. Each building gets a path to the flag, with the search that docks use. Ground with a height difference of more than 10 blocks is refused.

**The demand.** A complex on the land of a kingdom with a computer king makes a record `Removal`, with 3 days to answer. It is not a `Demand`: a demand for goods ends in a raid, and a removal ends in a war. While the king waits, they do not attack that kingdom. After the limit, the reason for war is `BASE`, and the usual chance of victory decides. When the complex is gone, the anger about it is gone too.

**Capture.** The flag must be held for one full day. The winner gets the complex and each empty vehicle that stands in it.

**Removal.** All people move to the parent and get new numbers there. `Relocation` changes the numbers in squads, crews, training, prisoners and gunsmith records. The buildings stay in the world without an owner.

## Consequences

- A new kind of place needs only a line in `VillageKind`.
- A kingdom with a player as its ruler makes no demand. Its ruler gets a message and decides.
- The anger of a player kingdom about a base does not go away at a removal. It becomes smaller each day.
- A removal is refused while a train is at a station of the complex.
- Computer kings do not build a complex until step 8.
