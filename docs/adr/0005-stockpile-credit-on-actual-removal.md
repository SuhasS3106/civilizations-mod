# 0005 Stockpile credit on actual removal

## Context

The simulation plans work items in advance. The world changes before the items run. A player can break a planned block, or put a chest where a flower was. The stockpile must not grow from blocks that the executor did not remove. Doors and beds also need care: a half that is placed with a neighbour update can break the other half.

## Decision

- Only the world executor credits the stockpile. It credits one item when it removes the block that the plan expected, and the id of the current block equals the id of the expected block. A block that a player broke gives no credit.
- A CLEAR item only acts when the expected block is still there. It never removes another block. A chest that a player put in the buffer stays.
- The salvage split of a demolition is fixed when the demolition is planned. Item `k` is a SALVAGE item when `floor((k + 1) * refund) > floor(k * refund)`. The executor does not roll a random number.
- Before the executor replaces a block that has a container, the container drops its items on the ground.
- The executor sets blocks with the flags `UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE`. It sends no neighbour update. Each half of a door or a bed is a separate item and stays.
- The executor never loads a chunk. It stops at the first item in an unloaded chunk and tries again on the next tick.

## Consequences

- The stockpile can be smaller than the plan promised when players change the site. This is the intended result.
- A block that needs a neighbour update to look right (a fence that joins its neighbours) keeps the state that the template gives. The author must write the connected state in the template.
- A block that cannot survive without support can break later, when a neighbour updates. Templates must place the support first. The planner places the lower layers first.
