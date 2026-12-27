# 0104: Pilots have their own flight model

Date: 2026-12-27. Status: accepted by the user.

## Context

The aircraft followed the head of the player with a fixed turn rate. The user wants the feel of the mod Do a Barrel Roll, with loops, rolls and a booster. The missions of the computer aircraft and their tests use `WingMovement`.

Do a Barrel Roll has the licence GPL-3.0. This mod is "All Rights Reserved".

## Decision

- A player flies with `PilotStick` and `PilotMovement`. Aircraft of the computer keep `WingMovement`.
- The client turns the aircraft in each frame and moves it in each tick. The server checks each move with `PilotCheck`.
- `Attitude` keeps the rotation as two vectors, because yaw, pitch and roll jump when the nose goes through the vertical. Clients get the rotation as a quaternion for the same reason.
- No code comes from Do a Barrel Roll.
- An aircraft turns around the middle of its fuselage, not around its wheels.
- The pilot is not drawn. In the cockpit view, the own aircraft is not drawn.
- Shift is the booster. Thus Shift does not remove a pilot from an aircraft with wings. The client sends `CraftLeave`.
- The guard for moves permits 40 moves in one second. A guard with 20 refused correct moves, because the client sends 20 and the time of arrival changes. `MoveAllowance` still limits the mean rate to 20.

## Consequences

- There are two flight models. A change of the speed data applies to both.
- `boost_speed` and `agility` in the movement data apply only to pilots.
- The server does not check the roll, because the roll does not change the path by itself.
