# 0010. Static building definitions holder

## Context

`CivilizationsMod.DEFINITIONS` is a static field. The Fabric resource reload listener is registered one time at mod start. At that time no server exists. The listener must be one object that the server can find later.

Single player has one server at a time. The listener replaces the whole map on each reload. A reader never sees a half-loaded map, because the field is volatile and the new map is complete before the swap.

## Decision

Keep the static holder. The holder is one `BuildingDefinitions` object. Each reload replaces its map as a whole. The map is sorted by id, so the order is stable.

## Consequences

- Two servers in one JVM share the same definitions. This is not a problem in single player.
- When the mod must support more than one server in one JVM, move the holder to a per-server object.
