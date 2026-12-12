# 0007 Citizen bodies follow records

## Context

A body can walk into a chunk that unloads. The world can save and reload. A spawn chunk can load before the chunk of a body. The simulation record must stay the source of truth for who lives in a village.

## Decision

- A body registers on entity load. The first known body for a record wins. A later duplicate is discarded on load.
- A body whose record is missing, dead or in a village that is not ruled is discarded.
- A missing body respawns only after `bodyRespawnDelayTicks`, and only while the entities of its spawn chunk are loaded. The spawn spot is the bed of the citizen, or a free spot near the village centre.
- A body that dies marks its record dead. The record never gets a new body.
- A trader body stores its trade data in the record when it unloads and once each second while it lives.

## Consequences

- A body is never duplicated after a save and reload.
- A citizen can be missing for a short time after the world loads. This is the cost of the respawn delay.
- The game tests start from a clean world. A failed test no longer leaves a village in the next run.
