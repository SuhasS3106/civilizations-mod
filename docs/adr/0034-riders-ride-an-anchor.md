# 0034: Riders ride an anchor

Date: 2026-12-14. Status: accepted.

## Context

Minecraft cannot let a player stand on a moving entity. Riders must walk inside the coaches and change car without a jump of the camera.

## Decision

- Each rider rides its own invisible `TrainAnchor`. The anchor is never saved.
- `TrainRiders` keeps a `RiderSpot` for each rider: train, car, position in the car and mode (`WALKING`, `SEATED` or `DRIVING`).
- The movement keys change the spot through `CarInterior.move`. `TrainBodies` moves the anchor to `CarInterior.world(pose, spot)` each tick.
- A rider who crosses a gangway keeps the same anchor. Only the spot changes.
- The anchor sends the spot as synched entity data. The client predicts its own spot with the same `CarInterior` code and goes back to the server value when they differ by more than 0.5 blocks.
- Plan 8 Task 5 (seated riding on the car entity) was not built. Riding was built in this form at once.

## Consequences

- No collision code and no remount at a gangway.
- A walking rider renders standing through a client mixin on `AvatarRenderer.extractRenderState`.
- The client prediction is only checked in the game, not by a test.
