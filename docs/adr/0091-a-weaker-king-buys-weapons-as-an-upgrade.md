# 0091. A weaker king buys weapons as an upgrade of its soldiers

## Context

The master plan says that an alliance or a trade contract can sell weapons to a kingdom of an earlier era. That kingdom can use the weapons, but it cannot make them. A king at war with a kingdom of a later era sent a gift and bought metal and ammunition. It bought no weapons.

The game has no stock of rifles for an army. A soldier has the weapon of its unit type, and `Upgrades` changes the unit type of a squad in an army camp.

## Decision

`ForeignHelp` contains the gift and all purchases. Each day, the king buys weapons for one squad that is at home.

- The seller has a later era, is not at war with the king, and has the relation "trade" or "alliance".
- The seller supplies its newest type of the same unit family. The topics of the seller apply, not the topics of the king.
- The goods come from the store of the seller. The king pays 25 crowns for each unit of goods. This is the price of the metal that the king already bought.
- The upgrade needs a camp and half a day, as each other upgrade does.

## Consequences

- An archer of a medieval kingdom can become a musketeer or a rifleman, but new recruits stay archers.
- A neutral kingdom sells metal and ammunition only.
- The goods that do not fit into the store of the king stay with the seller. Before this change they were lost.
