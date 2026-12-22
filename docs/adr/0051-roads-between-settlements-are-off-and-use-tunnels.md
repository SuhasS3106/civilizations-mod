# 0051. Roads between settlements are off by default and use tunnels

## Context

The world generator made a road from each settlement to the capital of its kingdom. A player who found one settlement could follow the road to the next one. The author wants the player to explore.

A road also followed the ground too closely. At a mountain it climbed on a high bridge, which looked wrong and was not a useful path.

## Decision

- The option `settlementRoads` controls roads between settlements. The default is `false`.
- When the option is on, the height of a road follows the lower side of the ground. The road goes through a mountain in a tunnel. It uses a bridge only over water or a valley.

## Consequences

- Main streets stop inside the settlement. In a capital with a wall, a main street can stop before the gate.
- `runWorldgenCheck` needs `-PsettlementRoads=true` to check the roads.
- A change of the option applies only to new chunks.
