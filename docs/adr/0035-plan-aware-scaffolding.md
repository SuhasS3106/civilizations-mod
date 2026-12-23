# 0035 Plan-aware scaffolding

ADR 0062 changes how a builder chooses its work and how far it can reach. The rules for towers and teardown in this record still apply. A builder now waits for an occupied tower for 40 ticks, at most 3 times.

## Context

Builders chose scaffolding towers from the world as it was. Teardown started when the backlog was empty. The backlog only holds work that has labour. A building can still have work in the construction queue when the backlog is empty. Builders then removed towers in the middle of a building and built them again later. Two builders also tried to climb the same 1x1 tower and blocked each other.

## Decision

`ScaffoldPlan` is a view of all remaining work of a village: the backlog and the items that remain in each construction job. It is cached for each village. It changes when the backlog, the queue, the buildings or the scaffolding change.

- Elevated work is a remaining work item 2 or more blocks above the ground of its building footprint.
- The coverage of a column is the number of elevated work items within builder reach of that column, measured horizontally.
- A new tower goes in the free column with the highest coverage. An existing tower is still the first choice.
- A scaffolding structure (a group of connected scaffolding blocks) is retired when no column of the structure serves remaining elevated work. Only retired structures are torn down, by builders or by the remote teardown. Teardown can occur while other work continues.
- When retired scaffolding exists and two or more builders have bodies, the builder with the highest id gets no new work items. It tears down the retired scaffolding.
- A tower that another citizen is on is occupied. A builder does not climb an occupied tower. If an occupied tower is in reach of its target, the builder waits up to 100 ticks for it. After that, it can build a new tower 2 or more blocks away.

- Teardown does not start while a builder stands above a building. There is no time limit, because teardown can only strand that builder.
- A builder above a building that has no path to the ground builds an escape route. A search starts at the existing scaffolding within 12 blocks. It goes up, and sideways while the scaffolding stays stable. It stops at the first new block whose top is next to a place that the builder can walk to. The builder walks to a place in reach of each new block and puts it down, then walks down over the route.

## Consequences

- Scaffolding stays up while the plan still needs it, also when the backlog is empty for some time.
- Scaffolding that the plan does not need is removed earlier than before, because teardown does not wait for the full backlog to be empty.
- If a construction job stops and never continues, its scaffolding stays.
