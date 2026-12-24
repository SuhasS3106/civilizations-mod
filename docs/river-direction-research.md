# River direction research, 2026-12-24

Question: how difficult is it to make rivers flow to the ocean, and how can their shape be more like real geography?

**Decision of the author (2026-12-24): step 1 only.** Rivers get a current to the ocean. The mod does not change the shape of rivers. Steps 2 to 4 stay in this document as research.

**Step 1 is in the mod.** ADR 0063 describes how it works. If this document and the ADR differ, the ADR is correct.

The general guide to terrain mods is `docs/terrain_generation_modding.md`.

## Answer

| Step | Result | Difficulty | Changes the terrain |
|---|---|---|---|
| 1. Current | Each river that touches an ocean pushes boats, items and players to that ocean | Low to medium | No |
| 2. Repair | Loops and ocean-to-ocean rivers become separate rivers with a source and one mouth | Medium | Yes, in small places |
| 3. New network | Rivers are trees that grow from the coast, with tributaries, and become wider downstream | High | Yes, all rivers |
| 4. Water that goes downhill | Rivers start high and have rapids and waterfalls | Very high | Yes, all rivers and valleys |

The mod Dynamic Waters already does steps 3 and 4 for Fabric 26.2.

## How vanilla rivers work

- A river is a place where the `ridges` noise is near zero. `ridges_folded` is `-3 * (abs(abs(ridges) - 2/3) - 1/3)`, which has its minimum at zero. The terrain spline makes a valley there. (Source: 26.2 game data, `worldgen/density_function/overworld/`.)
- The lines where a smooth noise is zero are contour lines. A contour line has no start and no end. Thus rivers make closed loops, or go from one ocean to another ocean.
- The noise does not know where the ocean is. The `continents` noise is separate.
- All river water is at the sea level (63 in `noise_settings/overworld.json`). There is no slope.
- River water is made of source blocks. `FlowingFluid.getFlow` compares the water height with the blocks around it. All heights are equal, thus the flow is zero.

The author of the TerraFirmaCraft rivers comes to the same result: vanilla rivers have no direction, frequent cycles, no clear source or drain, no increase in width and no height ([Why Are Rivers So Complicated?](https://alcatrazescapee.com/rivers/)).

## Measurement of vanilla rivers

Method: the 26.2 classes calculated the surface biome on a grid of 8 blocks, in an area of 16,384 × 16,384 blocks, for seeds 1 to 5. A flood started from all ocean cells and moved through river cells.

| Measurement | Seeds 1 to 5 |
|---|---|
| River area that connects to an ocean | 71% to 77% |
| River area in systems that touch no ocean | 21% to 27% |
| River area in systems that touch two or more separate oceans | 26% to 41% |
| River area in systems with more than one mouth | 47% to 56% |
| Areas of land that rivers fully enclose (loops) | 153 to 207 |
| Distance to the ocean along the river, median | 248 to 344 blocks |
| Distance to the ocean along the river, 99th percentile | 2,592 to 3,568 blocks |
| Connected river area within 3,072 blocks of the ocean | 97.4% to 99.7% |

So the idea that rivers only connect two oceans is partly correct. Approximately one half of the river area has more than one mouth. Approximately one quarter has no mouth.

![Drainage on seed 1](design/vanilla-river-drainage-seed-1.png)

Dark blue is ocean. Light blue, green and yellow show an increasing distance to the ocean along the river. Red rivers touch no ocean.

Limits of the measurement:

- A river that is narrower than 8 blocks can look broken. Thus the real number of rivers without an ocean can be lower.
- The rows about systems do not include systems that the edge of the area cuts. The flood does include them, so some red rivers at the edge can connect outside the area.
- "Separate oceans" can connect outside the area. A small inland ocean biome also counts as an ocean.
- The biome shows where a river is. The test did not make chunks or look at water blocks.

## Step 1: a current

One method controls the visible flow and the push. In 26.2, `FluidState.getFlow` is read by `EntityFluidInteraction` (the push on entities) and by the client `FluidRenderer` (the moving texture). A mixin on `FlowingFluid.getFlow` can return a direction for still river water. The water blocks do not change.

Work:

1. Calculate the distance to the ocean along the river, from the seed. The direction is to the neighbour with the smaller distance. Make the direction smooth, or it has only 8 values.
2. Send the directions to the client, because the client does not know the seed. One byte for each 4 × 4 column is 16 bytes for each chunk. Dynamic Waters does this.
3. Stop the current at rivers without an ocean, in ocean water, and in water that a player places outside a river.
4. Give the same direction to water wheels. A wheel must read the map of directions, not the blocks.

**The limit rule.** A search "until it finds an ocean" has no limit, and different chunks could get different answers. Use a fixed limit, for example 3,072 blocks. Each chunk then gets the same answer, if the sampled area always extends that distance past the chunk. A river past the limit is a river without an ocean.

**Cost.** Sampling 4.2 million points took 4.2 to 5.4 seconds on 24 threads. The flood took 33 to 95 ms on one thread. The cost is the sampling, so calculate it in tiles, in the background, and keep the samples. `WorldPlan` and the map forecast (ADR 0050, ADR 0056) already work in this way.

**Existing worlds.** Step 1 works in them, because it does not change blocks.

Two methods to find the direction:

| Method | Used by | Good | Bad |
|---|---|---|---|
| Flood from the ocean | Streams Reflowing (from its description) | Correct each time a connection exists | Needs a large sampled area |
| Follow the river 512 blocks in both directions, and go to the side with the lower `continents` value | Dynamic Waters, `VanillaRiverFlow.java` | Fast and local | An estimate. It can be wrong when the ocean is far |

Use the flood. The mod already samples large areas.

## Step 2: repair the vanilla rivers

This is our own proposal. The numbers are measured, but no code makes the repair yet.

**Make a source.** In a loop or an ocean-to-ocean river, the flood comes from two sides. The place where the two fronts meet is the point farthest from each mouth. This is where a real divide would be. Fill the river there with land for a short distance. The result is two rivers. Each one starts at its own source and goes to its own ocean.

This removes the loops and the ocean-to-ocean rivers with 2.4 to 2.9 fills for each area of 1,024 × 1,024 blocks.

**Connect the rivers without an ocean.** The gap to a river or ocean that drains is small: the median is 72 to 88 blocks, and 90% are below 300 blocks. For 78% to 87% of this river area, the gap is at most 256 blocks and the ground is not higher than y 80. Cut a channel there. Leave the others as lakes, or fill the very small ones.

**Make the size show the direction.** Make the river narrow near the source and wide near the mouth. Put a pond or a spring at the source.

The hooks exist. `ShapedBeardifier` already adds and removes ground in the density step, and `NoiseBasedChunkGeneratorMixin` already changes biomes there (ADR 0039). A test must show that aquifers fill a new channel with water.

Risks:

- **Settlement sites can move.** Sites come from the seed and read the river biome. ADR 0056 requires the same results as before. Thus either the sites continue to read the vanilla rivers, or the repair applies only to new worlds.
- **Old chunks.** A repair makes a visible edge next to chunks that already exist. Apply it only to new worlds.
- **Pads fill rivers** (ADR 0039). The flood must see a pad as land, or the current goes into a bank.
- **The connection of a large river without an ocean** needs information about the full river. The same limit rule is necessary.
- Railways, roads, kingdom reach and the realm map read the river biome. They must all use the repaired rivers.

## Step 3: a new river network

The usual method grows rivers from the mouth, not from the source. Each river then has an ocean by design.

- [Génevaux et al. 2013](https://www.cs.purdue.edu/homes/bbenes/papers/Genevaux13ToG.pdf) puts the mouths on the coast, prefers concave parts of the coast, and grows trees inland. It then makes the terrain fit the rivers.
- TerraFirmaCraft does this in Minecraft ([`AddRiversAndLakes.java`](https://github.com/TerraFirmaCraft/TerraFirmaCraft/blob/1.21.x/src/main/java/net/dries007/tfc/world/region/AddRiversAndLakes.java)). It starts at shore points. A new point must not be nearer to the ocean than the last one. The width goes from 8 to 24 downstream. Some sources get a lake. It works in closed regions, which gives the calculation a limit.

The difficult part is not the network. It is the terrain:

- The vanilla valleys must go, and new valleys must appear in the same place as the new rivers.
- TerraFirmaCraft makes its own continents and heights, so the rivers and the land agree. In vanilla terrain, a new river can meet a mountain, and it then needs a gorge.
- It replaces the rivers for each other terrain mod.

## Step 4: water above the sea level

Water that goes down a slope needs a different water level in each part of the river. The aquifer system does not do this for a river. The banks must hold the water, and each step needs a waterfall. A block of flowing water stops 7 blocks from its source, so the mod needs its own river water or many source blocks.

Dynamic Waters shows the size of this work. Its `HydrologyManager.java` alone has 8,930 lines.

## Mods that already do this

| | Dynamic Waters | Streams Reflowing |
|---|---|---|
| Fabric 26.2 | Yes, 15.0.1 (2026-12-20) | Yes |
| Current in vanilla rivers | Yes | Yes, to the ocean |
| New river network | Yes, main rivers and mountain rivers | Streams that end in rivers and oceans |
| Licence | MPL-2.0, [source](https://github.com/AdamNewGames/dynamicwaters-public) | All rights reserved, no source link |
| Page | [Modrinth](https://modrinth.com/mod/dynamic-waters-realistic-flowing-rivers) | [Modrinth](https://modrinth.com/mod/streams-reflowing) |

- We can read Dynamic Waters to learn. If we copy a file, that file keeps the MPL-2.0 licence. Some of its river files come from TerraFirmaCraft and have the EUPL-1.2 licence. It is better to write our own code.
- We did not test these mods with ours. Dynamic Waters also changes `RandomState`, the chunk generator and the biome source, which our mod changes too.

### Dynamic Waters as a required mod

Source reading of the public repository on 2026-12-24. No test was made with both mods.

**With its own rivers (the default):**

- Our sites, roads, kingdom reach and map do not see its rivers. `GeneratorSampler` reads the biome at the top of the world. Dynamic Waters puts its river biome only near the ground.
- Its rivers can go through settlements. It protects structures (`StructureStart`), and our settlements are not structures (ADR 0040).
- It cuts rivers in `buildSurface` and repairs them in `applyCarvers`. Our mod stops `applyCarvers` in the chunks of a pad (ADR 0039). A river can then have a bad edge at a pad.
- It changes the `ridges` noise. Thus terrain, biomes and probably settlement sites change.
- Its page says that new mountain terrain takes approximately 1.5 times as long to generate.

**With vanilla rivers (`normalRiverMode = VANILLA`, `enableWatersheds = false`):** this gives approximately our step 1, with fewer conflicts. But these are settings of the player. `depends` in `fabric.mod.json` can require the mod, but not its settings.

**In both cases:** we found no public API for the current. A water wheel must call internal code (`HydrologyManager.getRiverFlow`), which can change in each release. The mod had 38 release files from June to December 2026.

Recommendation: do not require it. Make our own current, and switch it off when Dynamic Waters is installed. Two currents must not work at the same time. Full support for its own rivers is separate work.

## Order of work

1. Calculate the drainage map from the seed, with the limit rule. Test it without a world. Show the direction on a debug map.
2. Send the directions to the client, and add the current with a low strength.
3. Test boats, items, citizens that swim, and builders near water.
4. Let water wheels read the map, when the mod has water wheels.

## What the player sees with step 1 only

- Small ripples in the style of the vanilla water move downstream.
- A river that connects two oceans flows away from a point between them, to both sides. No source is visible at that point.
- A loop with a connection to the ocean flows around both sides to the outlet.
- A river without an ocean has still water. This is 23% to 29% of the river area in the measurement.

## Open questions

1. Is the current of 0.3 correct? An item moves approximately 1 block each second. An empty boat moves approximately 0.3 blocks each second.
2. Can a water wheel work in a river with still water?
