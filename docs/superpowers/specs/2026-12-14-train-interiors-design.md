# Railways 11: walking inside trains and driving from the cab

Date: 2026-12-14. This spec adds to `2026-12-14-railways-design.md`. It needs plan 8 (train entities and riding) and the "Car sizes" section of the base spec.

## Goal

A player who boards a train can stand up and walk inside the coaches while the train moves. The player can sit on a bench. A player in the cab of the locomotive can drive the train with a throttle. The simulation stays in charge: the driver can never move a train past its route, its reservations or the safety stop.

## Terms

- **Rider:** a player who is on a train.
- **Spot:** where a rider is on the train: `(trainId, carIndex, localX, localZ, mode)`. `localX` is along the car, from its centre, positive to the front. `localZ` is across the car, positive to the right.
- **Mode:** `WALKING`, `SEATED` or `DRIVING`.
- **Anchor:** an invisible entity that the rider rides. There is one anchor for each rider.
- **Walkable area:** the part of a car where a rider can stand.
- **Gangway:** the opening between two walkable cars.
- **Notch:** a throttle step, from 0 to 4.

## Approach

A rider is always a vanilla passenger. A player cannot stand on a moving entity in Minecraft, so the rider does not walk in the world. The movement keys change the spot, and the mod puts the rider at the world position of the spot each tick.

Two other approaches were rejected:

- Moving block structures with real collision (as in the Create mod). The cost is too high: own collision code, client and server that do not agree at speed, and no physics library on Fabric for Minecraft 26.2.
- A separate interior room that the rider moves to. Movement is easy there, but the rider loses the real view of the world outside.

## The anchor

- Plan 8 puts a rider on the entity of the car. Plan 11 moves the rider to an anchor. The seat data of plan 8 (`TrainRiders`) becomes the spot. `TrainRiders` stays the one owner of rider data.
- The anchor is a plain `Entity`. `shouldBeSaved()` returns false. It has no model and no hit box.
- Each tick, `TrainBodies` moves each anchor to the world position of its spot (see "Spot to world").
- When the rider moves from one car to the next, the anchor stays the same entity. The rider does not dismount and mount again, so the camera does not jump.
- The car that holds the rider is always where entities tick, because the rider keeps the chunks near them active. So `TrainBodies` never removes an anchor because of its chunk. It removes an anchor when its rider leaves the train.

## Spot to world

- The car pose of plan 8 gives the position, the yaw and the pitch of the car.
- The world position of a spot is: the car position, plus `(localX, floor, localZ)` turned by the yaw and the pitch of the car. `floor` is 1 block above the bed top (base spec, "Coach inside").
- The rider stays upright. The pitch moves the rider up or down with the floor. It does not tilt the camera.
- Each tick, the anchor adds the change of the car yaw to the yaw of the rider, as a boat does. On a curve, the rider turns with the car.

## Walking

- **Input.** Vanilla sends the movement keys of a passenger to the server (`ServerboundPlayerInputPacket`). The server reads them with `getLastClientInput()`. There is no new client-to-server payload.
- **Speed.** The walk speed is 0.215 blocks per tick, as on the ground. Sprint and jump do nothing.
- **Direction.** The keys move the spot in the look direction of the rider, relative to the car.
- **Walkable area.** `CarInterior` is a pure class in `sim/rail/train/`. `CarInterior.clamp(kind, localX, localZ)` keeps the spot inside the walkable area:
  - Coach: `|localZ| <= 0.6` (inner half width 0.9375 minus half a player 0.3, rounded down), and `|localX| <= length / 2 - 0.5`.
  - Locomotive: only the cab, a box at the rear of the locomotive in front of the tender. The model author gives the box.
  - Wagon: no walkable area.
- **Gangway.** When a coach spot passes the end of the car, and the next car in that direction is a coach, the spot moves to that car: `carIndex` changes, and `localX` starts at the near end of the new car. Otherwise `clamp` stops the spot. A rider cannot walk from a coach into a wagon, or from a coach into the locomotive.
- **Client prediction.** The client runs the same `CarInterior` code with its own input, so the movement shows at once. The server is in charge. The anchor sends the spot to the client as synched entity data. The client goes back to that spot when the car or the mode changes, or when its own value is more than 0.5 blocks away. There is no separate payload.
- **Pose.** A walking rider stands. Minecraft 26.2 has no `shouldRiderSit()`. A client mixin on `AvatarRenderer.extractRenderState` sets `isPassenger` to false when the vehicle is an anchor in `WALKING` or `DRIVING`. Riding does not change the eye height, so the camera is at standing height.

## Seats

- Each coach has 8 seats (`coachSeats`), 4 on each side, 1 block apart. `CarInterior` gives the seat positions.
- A walking rider right-clicks to sit on the nearest free seat within 1.5 blocks. The test is in local car coordinates, not a ray against the car entity.
- Shift while seated: the rider stands up (`WALKING`) at the aisle next to the seat.
- Shift while walking: the rider gets off, only when the train is stopped (plan 8 rule).
- A player boards a coach in `WALKING` mode, at the middle of the aisle of the clicked car.
- The seats of citizen passengers are counts in the simulation. Citizens do not show as entities in the coach.

## Driving

- **Boarding.** A player right-clicks the locomotive of a `DOCKED` train. If no one drives, the player boards in `DRIVING` mode in the cab. If someone drives, the player boards in `WALKING` mode in the cab.
- **Who can drive.** A member of the kingdom that owns the line. Other players can ride in the cab, but cannot drive.
- **Throttle.** Forward and back keys move the notch up and down by one step on each key press. The target speed is `notch / 4 * maxSpeed`.
- **Simulation.** `TrainState` gets `driverNotch`: `-1` means no driver (automatic). It is not saved, so a loaded world has no driver. `TrainMotion` uses `min(maxSpeed, target speed)` as its top speed. All braking for the route end and for `maxDistance` stays automatic. A driver cannot pass a stop.
- **Departure.** With a driver, a docked train departs when loading is done and the notch is above 0. Reservations are made as now (base spec, "Track use"). If they cannot be made, the train waits, and the driver sees the reason.
- **Notch 0 while moving.** The train slows down with `deceleration` and stops on the track. The track reservation does not change.
- **Display.** The action bar of the driver shows the notch, the speed and the distance to the next stop. This uses the vanilla action bar, not a new payload.
- **Leaving.** When the driver leaves the cab (gets off when stopped, disconnects, or the server stops), `driverNotch` becomes `-1` and the train is automatic again.
- **Time jumps.** During a catch-up of more than one step (ADRs 0024 and 0025), `driverNotch` is ignored and the train is automatic.

## Rendering

- The coach model replaces the plain box of plan 8. It has an inner face for each wall, a floor, benches, windows and lamps. It uses the sizes of the base spec ("Car sizes", "Coach inside").
- Window glass uses a cutout or a translucent render type, separate from the solid parts, so the world outside sorts correctly.
- Lamps use the emissive render type `RenderTypes.eyes`, so the coach is lit in a tunnel and at night. Glass uses `RenderTypes.entityTranslucent`.
- The render bounding box of a car covers the whole car, so a car does not disappear when the camera is at one end of it.

## Tests

- Unit tests for `CarInterior`: clamp to the aisle, clamp at a car end, gangway between two coaches, no gangway to a wagon or to the locomotive, seat search.
- Unit tests for `TrainMotion` with a notch: top speed, notch 0 stops the train, a stop is never passed.
- Game tests:
  - A walking rider stays inside the coach on a curve of radius 24 at full speed.
  - A rider who crosses a gangway keeps the same anchor entity.
  - A driven train waits at the station until the notch is above 0.
  - A driver who disconnects makes the train automatic.
- Playtest: walk through the train at full speed and look at a part of the car near the camera. If the car shakes against the camera, the plan 8 check applies (a payload with the train distance and speed).

## Out of scope

Walking on the roof, door animations, walking through the tender to the cab, more than one driver, driving backwards, manual signals or switches, mobs or citizens as entities inside the train, walkable wagons, and a model for the wagon.

## Decisions

The author confirmed these on 2026-12-14:

- Only kingdom members can drive. Anyone can ride.
- The cab is boarded only from the platform, not through the train.
- The throttle has 5 notches (0 to 4), and the train brakes on its own at every stop.
