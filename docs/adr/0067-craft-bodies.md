# 0067. A craft has a body that is not alive, and its driver calculates the movement

Date: 2026-12-24. Status: accepted.

## Context

Tanks, aircraft and ships are faster and longer than a normal Minecraft entity. A player must feel no delay when the player drives. The normal vehicle check of Minecraft permits a jump of 10 blocks, and it does nothing for the owner of a single-player world. A collision box of Minecraft cannot turn, and thus it cannot have the shape of a long ship.

## Decision

- `CraftBody` extends `Entity` and not `LivingEntity`. It is not saved with the chunk. Later, a record holds the state of the craft, as for trains (ADR 0033).
- The movement is plain Java in `sim/military/craft/`. The client of the driver calculates each step and sends the result (`CraftMove`).
- The server checks each step with `MotionCheck`: distance, speed, turn and depth in the ground. It refuses a wrong step and sends the last good motion (`CraftCorrect`).
- `MoveAllowance` permits one step for each 50 ms of real time, with a maximum of 20 steps that can wait. It uses real time and not server ticks. Thus, a slow server does not pull the driver back.
- The craft tells Minecraft that it has no controlling passenger. Minecraft then ignores its own vehicle packet.
- A ship is a line of `CraftPart` entities. Each side calculates the place of a part from the body. The packets for a part do not move it.
- A player on the deck rides a `DeckAnchor`, as ADR 0034. All clients calculate the place of the anchor from the ship.
- When a player disconnects, the player goes to dry ground within 16 blocks. If there is none, the player goes to the surface.

## Consequences

- A client that cheats can choose any movement that the limits permit. For example, it can fly through a narrow gap that the movement code would block.
- An empty test aircraft in the air goes away. Plan 16 gives it a second crew member or a crash.
- The height of the ground is the top block of a column. A tank under a bridge goes up to the top of the bridge. Step 17 needs a vehicle path that knows more than one height.
- A tank can drive on water, because the surface of the water is the top of the column. Step 17 corrects it.
