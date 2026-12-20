# 0043. A link moves goods by a daily load

## Context

A camp makes goods. The goods must reach the parent settlement. The move can run by road or by rail. A road can break. A parent can be full.

## Decision

A `Link` joins a camp to its parent. Each link has a kind (road or rail) and a state (working, broken or no route).

Once each day, `LinkStep` loads goods onto each working link. The load size is `max(16, 128 - length / 20)` units. The travel time is `length * 10` ticks. Goods arrive in a shipment. A shipment that finds a full parent waits. A camp sends nothing while a shipment waits.

A camp keeps its goods when the parent has no room for the load. Goods leave the camp only when the parent can take them.

When a working rail link joins the same two villages, the road carries nothing.

## Consequences

- The sum of goods in camps, parents and shipments does not change, except by production and use.
- A broken road stops only its own link. The state is set by the game adapter, which is not yet written.
- The rule is a daily rule. It runs in the simulation core, not in the world.
- Rail uses the same travel time as road. A faster rail rule would need a new decision.
