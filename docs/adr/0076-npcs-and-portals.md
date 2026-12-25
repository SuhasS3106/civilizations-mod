# 0076: NPCs do not use portals on their own

## Context

The records of citizens and soldiers have a place in the overworld. A body that goes through a portal is in a different dimension than its record. A push, water, a boat or a lead can move a body into a portal.

We examined Minecraft 26.2. The Nether portal, the End portal and the End gateway each call `Entity.canUsePortal` before they do anything. `Entity.handlePortal` calls it again before the teleport. `LivingEntity.canUsePortal` calls the version of `Entity`. A lead (`Leashable`) does not call a portal.

A vehicle takes its passengers with it and does not ask them.

## Decision

`EntityPortalMixin` changes `Entity.canUsePortal`. The answer is "no" for a citizen, for a soldier, and for each entity that carries one of them, also indirectly.

A planned journey through the Nether (plan 13, task 2) calls `teleport` direct. This rule does not stop it.

## Consequences

- One rule is sufficient for all three portals.
- A boat with a player and a citizen does not go through. The player can leave the boat and go alone.
- Villagers, animals and empty vehicles of Minecraft are not changed.
- An operator can still move an NPC to a different dimension with `/tp`.
- A portal of a different mod that does not ask `canUsePortal` can still move an NPC.
