# 0033: Train entities mirror the train state

Date: 2026-12-14. Status: accepted.

## Context

The simulation owns the trains (`TrainState`). It moves them also when no player is near and during a clock jump. Minecraft entities unload with their chunks and are saved with them. A saved train entity would be a second copy of the train, and a reload could make duplicates.

## Decision

- `TrainEntity` is a plain `Entity`. `shouldBeSaved()` returns false.
- `TrainBodies` makes one entity for each car, where `isPositionEntityTicking` is true at the car centre. It finds the entity by train id and car index. It removes the entity when the car leaves that area or the train no longer exists.
- Each car takes its position from two bogie points on the route chain, at `s + w` and `s - w`.
- A docked train lies on its platform edge with its rear at the platform end and its front toward the node. A departure starts with `distance = length()`, so the train does not jump.
- Riders are dismounted onto the track at disconnect and at server stop.
- Shift does not dismount a rider while the train moves. A mixin on `Player.wantsToStopRiding` asks `TrainRiders.mayDismount`. Fabric has no event for this.

## Consequences

- No duplicate cars after a reload: a lost entity is made again on the next tick.
- A rider is never saved inside a coach.
- At arrival the train turns: the locomotive moves to the node end of the platform when the train docks.
