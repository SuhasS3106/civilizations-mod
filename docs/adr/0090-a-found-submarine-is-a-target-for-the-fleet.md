# 0090. A found submarine is a target for the fleet

## Context

The author decided for war engine step 17 that a submarine is hidden from the guns of the enemy. An enemy sees it for 60 seconds after each shot, or when a destroyer is within 64 blocks.

A later change added a second rule to far battles only: a submarine under water was a target only for a ship with depth charges or torpedoes. An enemy sees a submarine under water only when a finder is near. Thus the second rule removed the effect of the destroyer for its fleet. Near battles did not have the second rule.

## Decision

Far battles use the author rule. A submarine that the enemy sees is a target for each ship of that enemy. The second rule is removed from `SeaBattles.enemyOf`.

## Consequences

- Near battles and far battles agree.
- `DiveMovement.canHitSubmerged` has no user in the game. If the author wants only depth charges and torpedoes to hit a submarine under water, the near battle and the far battle must get this rule together. Each gun must then obey it, and a destroyer must go within the reach of its depth charges (40 blocks).
