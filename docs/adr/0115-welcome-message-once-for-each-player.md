# ADR 0115: The welcome message shows once for each player in each world

Date: 2026-12-28
Status: Accepted

## Context

Nothing told a new player what the mod does. A welcome message must show once for each player in each world. It must not show again after a login or a respawn, and old saves must load.

The message also says that the player starts near a settlement. This is not true in each world: a flat world has no settlements, and a world from before the mod can have its start at a different place.

## Decision

1. **`HintsSeen` keeps the fact.** This set of names is already in the saved data of each player and stays after a death. The welcome adds the name `welcome`. `CivWorldState` and its schema version do not change.
2. **The server decides (`Welcomes`).** It examines the player at each login and sends the packet `Welcome` one time. It writes the name when it sends the packet, not when the player closes the message.
3. **The server says if a settlement is near.** `WorldPlan.isNearASettlement` looks for a settlement within 256 blocks. If there is none, the message tells the player to travel and find one.
4. **A player who serves a kingdom gets no welcome.** The server writes the name also for this player, thus the message does not come later.
5. **The message does not pause the game.** The kingdoms near the player start some seconds after the first login. If the game stopped, the royal screen could show "No village found yet" when the player opens it from the message.

## Consequences

- An old save has no name `welcome`. A player without a kingdom sees the message one time at the next login.
- If the player leaves the game before the world is visible, the message does not come again.
- If the save data of a player is deleted, the message comes again.
- On a server, the world continues while a player reads the message.
