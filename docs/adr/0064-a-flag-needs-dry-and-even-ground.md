# 0064. A flag needs dry and even ground, and its block returns

## Context

A player plants a settlement flag with a right-click. The design says that a flag needs the Overworld, solid dry ground, and a height difference of 8 blocks or less in 24 blocks around it. It does not say how to count water. A player often wants a settlement next to a river. A settlement on a small island has no space for buildings.

The flag block is the seat of the settlement until the town hall exists. If a player breaks the block, the settlement has no seat.

## Decision

`FlagGround` examines each column in a circle with a radius of 24 blocks:

- The flag must stand directly on the ground surface. Trees, plants and snow are not ground. A flag on a wall, in a cave or on a tree is refused.
- The column of the flag must be dry. Ice on water is not dry.
- At most one quarter of the columns can be wet. Thus, a river or a shore next to the flag is permitted, and a small island is not.
- The height difference uses only the dry columns. Thus, a deep river bed does not count as a cliff.

The ground check runs before `Flags.plant`. A refusal changes nothing, shows its reason, and keeps the flag in the hand.

`FlagPlanting` examines all flags each 100 ticks. If the chunk is loaded, the position is empty and the block below is solid, it puts the flag block back. It does not replace a block that somebody put there.

The first building of a settlement does not decrease the stockpile capacity. A flag settlement starts with a capacity of 512, and the usual base capacity is 256. Before this rule, the first building removed goods that the player paid for. Only a demolition decreases the capacity.

## Consequences

- Between one sixth and one third of the dry places on natural terrain accept a flag (seeds 1, 2 and 3). The worldgen check `naturalLandTakesAFlag` measures this. If the rule is too strict, change `FlagGround.MAX_HEIGHT_DIFFERENCE`.
- A broken flag returns after 5 seconds or less. The block drops no item, so a player cannot copy a flag.
- An NPC king selects a position without a terrain check. Its flag block appears only if the position is on solid ground.
- Outposts use the same test for wet ground. They now also refuse kelp, seagrass and ice.
