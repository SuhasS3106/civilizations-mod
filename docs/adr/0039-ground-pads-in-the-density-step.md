# 0039 Ground pads in the density step

## Context

A settlement needs flat ground in any terrain. The structure system of Minecraft (the "beard") shapes the ground only 12 blocks around a piece. This is not sufficient for a settlement of 224 × 224 blocks with smooth slopes. The alternative is to level the blocks after the noise step, but its slopes look less natural.

## Decision

The mod changes the terrain while the game makes it.

1. **Density.** `ShapedBeardifier` adds the value of `GroundShape` to the density of each block. Ground is solid for 12 blocks below the pad surface or the natural surface, whichever is lower. Lower caves stay. Without the natural surface in this rule, raised ground above a deep sea was hollow.
2. **Preliminary surface.** `NoiseChunk` uses the height of the pad minus 8 blocks as the preliminary surface. Aquifers and surface rules read this value. Thus, a cut in a mountain has grass and no water. The aquifer adds 8 blocks to this value and compares the result with the sea level. With the exact height, a seabed less than 8 blocks below the sea level was inland ground for the aquifer, and the sea got dry holes and walls.
3. **Biomes.** In a cut, the biome comes from the natural surface above it. A cut of 30 blocks is in the range of the underground biomes. Without this step, it got dripstone and water.
4. **Carvers.** Caves and ravines do not start or continue in a chunk that touches a pad.
5. **Features.** A feature does not generate on a pad, up to 8 blocks past its wavy edge, or down to 20 blocks below its surface. Ores are permitted. The margin is 8 blocks because tree crowns and lakes reach that far. The rule applies only to world generation, so saplings of a player grow.
6. **Structures.** Surface structures do not generate within 240 blocks of a pad, because the ground changes there. No other structure can have a piece in the top 12 blocks of a pad.

The shape must not look like a square that is cut into the land. The author refused the first version, which had a straight edge and a slope of 8 to 64 blocks. Thus:

- The flat ground continues past the pad for 0 to 48 blocks. Smooth noise gives the distance, so the edge is wavy. The forest edge follows the same line.
- After the wavy edge, the ground changes to the natural ground across 192 blocks. Two near pads blend with each other.
- The natural height comes from one sample each 16 blocks. A sample is slow, and the blend hides the small detail. With one sample each 8 blocks, the time for each chunk increased by 36 percent on seed 1. With 16 blocks, it increased by 12 percent.

`PlannedLevel` holds the plan of one overworld. `ChunkMapMixin` attaches it to the `RandomState` before the first chunk generates. A superflat overworld and the other dimensions have no plan.

## Consequences

- `runWorldgenCheck` passes for the seeds 1, 2 and 3 with pads in hills, in a mountain, at a river and above a cave. The same checks fail without the pads.
- The wall-clock time for each chunk increases by 14, 2 and 1 percent (seeds 1, 2 and 3). Each measurement uses 392 chunks with pads and the same 392 chunks without pads. The limit is 25 percent.
- One pad changes the land up to 240 blocks from its edge. Steps within 4 blocks of a pad are at most 2 blocks high.
- Caves can open in the flat ground between the pad and its wavy edge. Carvers stop only in the chunks of the pad.
- A small number of hollow columns stay below raised ground at a steep sea cliff, because the natural height has one sample each 16 blocks. `raisedSeabedIsSolid` permits 130 of 6,561 columns.
- A pad on a river fills the river in its area.
- In a grove, the natural surface has powder snow, and a pad there keeps it.
- After a game update, examine these mixins: `ChunkMapMixin`, `RandomStateMixin`, `NoiseBasedChunkGeneratorMixin`, `NoiseChunkMixin`, `ChunkGeneratorMixin`, `ConfiguredFeatureMixin`.
- Pictures: `docs/design/flat-pad-hills.png`, `flat-pad-mountain.png`, `flat-pad-river.png`.
