# 0039 Ground pads in the density step

## Context

A settlement needs flat ground in any terrain. The structure system of Minecraft (the "beard") shapes the ground only 12 blocks around a piece. This is not sufficient for a settlement of 224 × 224 blocks with smooth slopes. The alternative is to level the blocks after the noise step, but its slopes look less natural.

## Decision

The mod changes the terrain while the game makes it.

1. **Density.** `ShapedBeardifier` adds the value of `GroundShape` to the density of each block. Ground is solid for 12 blocks below the pad surface. Lower caves stay.
2. **Preliminary surface.** `NoiseChunk` uses the height of the pad as the preliminary surface. Aquifers and surface rules read this value. Thus, a cut in a mountain has grass and no water.
3. **Biomes.** In a cut, the biome comes from the natural surface above it. A cut of 30 blocks is in the range of the underground biomes. Without this step, it got dripstone and water.
4. **Carvers.** Caves and ravines do not start or continue in a chunk that touches a pad.
5. **Features.** A feature does not generate on a pad, 8 blocks around it, or down to 20 blocks below its surface. Ores are permitted. The margin is 8 blocks because tree crowns and lakes reach that far. The rule applies only to world generation, so saplings of a player grow.
6. **Structures.** Surface structures do not generate within 10 chunks of a pad centre. No other structure can have a piece in the top 12 blocks of a pad.

`PlannedLevel` holds the plan of one overworld. `ChunkMapMixin` attaches it to the `RandomState` before the first chunk generates. A superflat overworld and the other dimensions have no plan.

## Consequences

- `runWorldgenCheck` passes for the seeds 1, 2 and 3 with pads in hills, in a mountain, at a river and above a cave. The same checks fail without the pads.
- The wall-clock time for each chunk increases by 17, 12 and 13 percent (seeds 1, 2 and 3). Each measurement uses 392 chunks with pads and the same 392 chunks without pads. The limit is 25 percent.
- The slope is at least 8 blocks wide. Where a natural cliff touches a pad, the slope can have a step of 3 blocks. Seed 2 has one.
- A pad on a river fills the river in its area.
- In a grove, the natural surface has powder snow, and a pad there keeps it.
- After a game update, examine these mixins: `ChunkMapMixin`, `RandomStateMixin`, `NoiseBasedChunkGeneratorMixin`, `NoiseChunkMixin`, `ChunkGeneratorMixin`, `ConfiguredFeatureMixin`.
- Pictures: `docs/design/flat-pad-hills.png`, `flat-pad-mountain.png`, `flat-pad-river.png`.
