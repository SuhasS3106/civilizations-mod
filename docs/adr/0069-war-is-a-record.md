# 0069. A war is a record, not a relation value

Date: 2026-12-24. Status: accepted.

## Context

A relation of -30 or less had the state `WAR`. Nobody started that war, and it had no sides, no reason and no end. The war engine needs all of these.

## Decision

- The state `WAR` of a relation is now `HOSTILE`. It is an opinion only.
- `War` is a record in `MilitaryState`: the attackers, the defenders, the reason, the start, the score and the occupied settlements. `Wars.declare` starts it and `Wars.end` ends it.
- Two kingdoms on opposite sides have a maximum of one war.
- The allies of the defender join at the start. The allies of the attacker do not. A kingdom that is an ally of the two sides stays out.
- `Sides.relation` gives `SELF`, `ALLY`, `NEUTRAL` or `ENEMY`. All military code uses it. Only a war makes an enemy.
- A kingdom cannot annex a kingdom that it fights, or a hostile kingdom. These are two different refusals.
- In a war, an attack on an enemy soldier or guard does not cost reputation. An attack on a civilian does.

## Consequences

- When a kingdom ends, the mod removes it from its wars. A war with an empty side ends.
- The NPC kings do not start wars yet. The plan for the kingdom artificial intelligence adds this.
