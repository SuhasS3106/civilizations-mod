# 0066. Bullets are records, not entities

## Context

Guns fire bullets that fly and fall. In later eras, a battle has machine guns, and thus many bullets in one tick. An entity for each bullet needs a tracker, packets, a chunk section and a normal entity tick.

## Decision

- A bullet is a small record in `sim/`. `Bullets` holds the bullets of one level.
- Each tick, one ray tests the way from the old place to the new place, first against blocks and then against bodies. A maximum of 20 bullets move in one tick for each level. The other bullets wait for the next tick.
- A bullet that enters a chunk that is not loaded disappears. It never loads a chunk.
- Bullets are not saved. A bullet flies for a maximum of 40 ticks.
- A hit goes through `hurtServer` with the damage type `civilizations:bullet`. It has the tag `is_projectile` and not `bypasses_cooldown`.
- Minecraft protects a body for 10 ticks after a hit. `BulletTotals` adds the hits of that time, and sends the new total each time. Minecraft then does only the difference. Thus, each bullet counts.
- The client gets one message for each bullet, and calculates the same flight for the trail.

## Consequences

- If more than 20 bullets fly, they are slower than their speed. The trail on the client is then in front of the bullet.
- The total does not know about hits of other weapons. A sword hit of 6 and a bullet of 14 in 10 ticks do 14 damage, not 20. This is the normal rule of Minecraft.
- The mod has no reputation cost for a player who breaks a block of a settlement. Glass that a bullet breaks thus also costs nothing.
