# 0120: Loot in containers and the price of a broken one

Date: 2026-12-30. Status: accepted. The design is in [2026-12-30-container-loot-design.md](../superpowers/specs/2026-12-30-container-loot-design.md).

## Context

The chests and barrels of a town were empty. A take from one cost 5 reputation, but to break one cost only 1, with a limit for each day. With loot, a player would break each chest.

## Decision

- **Loot tables of Minecraft.** Each building level has a table in `loot_table/containers/`. Minecraft makes the items when a player first opens or breaks the container.
- **One source file.** `src/main/loot/containers.txt` has all lists. The task `bakeLoot` writes the tables. A unit test fails if the two do not agree.
- **One time for each level.** World generation gives loot to the buildings of a new town. `Village.unstocked` keeps the buildings that the builders completed and that have no loot yet. `ContainerLoot` fills their empty containers when the last block is placed and the land is loaded.
- **Price of a broken container.** A player pays the price of a take for each stack in a container of a building. This replaces the price of the block. There is no daily limit.
- **What a stack is.** Minecraft divides a stack of loot into some smaller stacks and puts them in different slots. The price thus counts the stacks after equal items are put together. 7 bread in three slots are one stack.
- **Only containers of the building count.** The template must have a chest or a barrel at that position. A player can break an own chest in a town for the price of one block.
- **Who pays.** Members of the kingdom pay nothing. An ally pays. An enemy in a war pays nothing, and now also pays nothing for a take from an open container (this changes ADR 0023).

## Consequences

- A stranger who breaks a chest with 6 stacks loses 30 reputation and gets the warning of the town.
- Containers that a repair puts back are empty.
- Buildings from before this change get loot only after their next upgrade.
- A template with a new chest or barrel needs a list, or `bakeLoot` fails.
- Hoppers and TNT of a player still take loot without this price.
