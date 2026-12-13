# 0023 Only a player take costs reputation

## Context

The container watcher compared the item count of a container at open and at close. A hopper or other automatic drain can lower the count while a player has the menu open. The player then lost reputation without a take.

## Decision

The watcher also counts the items in the inventory of the player and in the cursor. Taking from a container costs reputation only when the container has fewer items and the player carries more items than at open.

## Consequences

- A hopper drain, a dropper or any other automatic change does not cost reputation.
- A take that the player puts back in the same container before close costs nothing.
- A player who takes from one container and drops the same count of items elsewhere before close costs nothing. This is an accepted gap.
