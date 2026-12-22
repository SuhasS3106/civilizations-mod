# 0054: A blast hits a sleeping citizen at standing height

## Context

The game calculates the damage of an explosion from the part of the body that the explosion can see. The body of a sleeper is only 0.2 blocks high and lies on the mattress. The bed hides it from TNT on the floor. A block below the TNT hides it from TNT that is higher. The visible part is then zero, and the damage is 1. A citizen in bed stayed alive after an explosion beside the bed, but a citizen who stood there died.

## Decision

For the visible part only, a sleeping citizen has the size of a standing citizen. `ServerExplosionMixin` changes the box that `getSeenPercent` uses. The real body does not change. The rule is for citizens only, thus players and vanilla villagers keep the behaviour of the game.

## Consequences

- TNT beside a bed kills the sleeper, by night and by day.
- A full wall continues to protect a sleeper.
- A low wall does not hide a sleeper, although the body is behind it.
