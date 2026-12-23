# 0008 Builders apply near work in order

ADR 0062 replaces this record for village buildings. It still applies to railway builders.

## Context

A player can stand near a building site. The player expects to see builders do the work. The work backlog of a village is a strict list. The executor must apply the items in that order.

## Decision

- When a player is near the front item and the village has builder bodies, `BuilderDispatch` gives one claim to each idle builder. A claim belongs to the next unclaimed backlog item, in list order.
- A builder walks to its item, swings twice, and then marks the claim as reached.
- The executor applies only the items at the front of the list whose claim is reached, or whose claim is older than a grace time. The grace time is longer when the backlog is large.
- An item that is already correct in the world gets a claim with no builder. It counts as reached.
- When no player is near, or no builder body exists, the old pacing applies. The claims are cleared.

## Consequences

- Blocks appear in backlog order, at the place where a builder works.
- A stuck builder delays the village by at most the grace time.
- Claims are not saved. After a restart, the claims start again from the front of the backlog.
