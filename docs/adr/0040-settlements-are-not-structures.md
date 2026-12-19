# 0040 Settlements are not structures

## Context

A new world needs capitals and villages with streets, a wall, fields and roads between them. Minecraft has a structure system for villages. It puts pieces together while the chunks generate, and the player can find them with `/locate`. But the ground must be flat before the first block is placed (ADR 0039), and plan 4 must know each building to put citizens in it.

## Decision

The mod makes a plan from the seed. The generator reads the plan. Settlements and roads are not Minecraft structures.

1. **The plan is a function of the seed.** `WorldPlan` calculates the sites, the settlements and the roads of one cell (1536 × 1536 blocks) when a chunk first needs them. It saves nothing in the world. Two threads always get the same result.
2. **Each chunk places its own part.** `SettlementDecorator` and `RoadDecorator` run before the features of Minecraft. A feature then cannot grow into a building or on a road.
3. **Cells do not read each other.** All settlements and roads stay inside their cell. Thus, the order in which chunks generate has no effect.
4. **Vanilla villages do not generate.** Their biome tags are empty. `/civ world locate` replaces `/locate` for our settlements.
5. **The player starts near a village.** `MinecraftServerMixin` changes only the position at which Minecraft starts its search. Minecraft still finds the dry block and places the bonus chest. If there is no village within 6 cells, the start does not change.

## Consequences

- If a template or the plan code changes, the plan of an old world changes also. Chunks that exist keep their blocks, and new chunks get the new plan. At the edge of the explored land, a settlement or a road can then be cut. Do not change the plan code after the first release without a version number in the world.
- Plan 4 must save the buildings of a settlement when its chunks generate. After that, it must not read them from the plan.
- A world without the large field, the wall, the wall corner or the gate gets no settlements. The log has an error.
- Data packs that add their own villages with the vanilla biome tags do not get them.
- The first chunk in a new cell waits for the plan of that cell: approximately 0.5 seconds for the sites and 0.5 seconds for the roads.
- After a game update, examine `MinecraftServerMixin`, `ChunkGeneratorMixin` and the `depth` function that `GeneratorSampler.roughY` reads.
