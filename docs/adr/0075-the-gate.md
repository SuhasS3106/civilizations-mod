# 0075. The gate is one record that many blocks show

Date: 2026-12-25. Status: accepted.

## Context

A gate fills an opening of up to 9 by 9 blocks. All its blocks must open, close and break together, also when a chunk border goes through the gate. The simulation must know the state of the gate when no player is near.

## Decision

- The record in `Gates` is the truth. `GateKeeper` puts the blocks into the world and changes them 4 times each second. No block keeps a state that the record does not know.
- One block, the corner, has a block entity. Its renderer draws the full model and changes its size to the size of the opening.
- `GateOpening` measures the opening. A hole in the frame or an opening larger than 9 by 9 is refused with a reason.
- The gate opens when a friend is within 4 blocks, unless there is an alarm or an enemy is within 16 blocks. A friend can always use it by hand, and it then stays open for 5 seconds. Redstone also opens it.
- The gate closes only when nobody is in it.
- An enemy who digs at a gate damages the full gate. A ram or a stone damages the same health.

## Consequences

- A gate changes up to 5 ticks after its cause.
- An admin command that removes one gate block has no permanent effect, because `GateKeeper` puts it back.
- A settlement of a king gets a gate record for each gatehouse of its wall when the world founds it (2026-12-26). `GateOpening` measures the opening in the template, above the street. The template needs no marker for it.
- A settlement that was founded before this change keeps its old records or has none.
