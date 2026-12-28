# 0107: Weight, empty aircraft and solid vehicles

Date: 2026-12-27. Status: accepted.

## Context

All vehicles moved in the same way. An empty aircraft stayed in the air. The helicopter used the keys of a boat. A player could walk through a tank and could not stand on a carrier.

Minecraft gives each entity one collision box that does not turn. One box for a carrier is much too wide when the ship is diagonal.

## Decision

- **Weight.** The data of a unit gives its weight class: light, medium or heavy. The class sets the time to full speed, the time to stop, the start of a turn and the lean of the body.
- **Empty aircraft.** An aircraft without a pilot and without a mission uses `EmptyFlight`. A plane glides with its nose down. A helicopter falls faster and faster and turns. A fast hit explodes and leaves a wreck. A slow hit does no damage. An aircraft waits if its land is not loaded.
- **Reverse.** A plane goes back at 2 blocks each second, only on the ground.
- **Helicopter.** The player and the computer use different movement. The player has `RotorMovement`: the tilt of the helicopter gives the direction and the speed. The computer keeps `HoverMovement`. The server examines each move with `RotorCheck`.
- **Solid vehicles.** `HullBoxes` divides the area of a vehicle into boxes of at most 1 block that turn with it. `EntityGetterMixin` adds the boxes near a person to the usual collisions. A ship has one flat deck at its seat height. The boxes do not include the bridge. [ADR 0113](0113-high-parts-of-ships-and-lithium.md) replaces this: the high parts of a ship are solid.
- **People on a vehicle.** The vehicle carries each person on it, and pushes a person out if it drives into them. The client does this for its own player, because the client controls the position of the player. The server does not stop the player a second time.
- **Vehicles against vehicles.** `HullPush` moves two vehicles apart. The lighter one moves more. A ship or an aircraft does not move for a ground vehicle.
- **Crush.** A moving heavy tracked vehicle breaks the blocks of the tag `civilizations:crushed_by_tanks`. A player can do this in all places outside a settlement. In a settlement, and for vehicles of the computer, the rules of `Blasts` apply: there must be a war. [ADR 0109](0109-block-damage-and-paid-repair.md) replaces the rules for a settlement in peace.

## Consequences

- The people of the mod (citizens and soldiers) walk through vehicles as before. Their path search does not know vehicles, and a solid tank in a street could stop a town. This is in [issues](../issues.md).
- Aircraft do not collide with other vehicles. The carrier becomes a runway in part 6.
- The drone and the balloon are not solid.
- A changed client can walk through a vehicle, because the server accepts the position from the client.
