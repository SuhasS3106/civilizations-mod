# 0079. The portal guard moves the exit of an enemy

Date: 2026-12-25. Status: accepted.

## Context

A portal guard must prevent that an enemy arrives in a capital through the Nether (section 9.3 of the author decisions). Minecraft looks for an exit portal near the wanted place. If it finds none, it makes one. The fire that makes a portal does not know the player.

## Decision

- `PortalGuards` in `sim/` answers which town guards a place against a player. The radius is 128 blocks. Only rulers of the kingdom and of its allies are friends. An unknown cause counts as an enemy.
- `ServerPlayerGameModeMixin` remembers the player while this player uses an item on a block. `BaseFireBlockMixin` asks the guard before a fire makes a portal.
- `NetherPortalBlockMixin` changes the wanted place before Minecraft looks for an exit. The new place is more than 310 blocks from each guard. Minecraft searches up to 182 blocks from there, so it cannot find a portal in the guarded area.
- If there is no permitted place in 4,096 blocks, the portal does nothing. The player gets a message.

## Consequences

- A ruler cannot light a portal near the own guard with a dispenser or a fireball, because the cause is not known.
- The exit of an enemy is approximately 310 blocks from the guard, not 128.
- Mobs and items without a player use portals as before.
