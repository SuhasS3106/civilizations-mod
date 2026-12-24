# Larger settlements: design

Status: draft for the approval of the author. The author approved the approach on 2026-12-24: all the space from the first day, and a limit of 10 percent for the time of land generation.

## Intent

Each building must be able to reach level 5 in its town, and nothing around it must be demolished. Later eras add factories, dockyards and airfields. The towns of today have no space for them.

## Causes in the current code

- **Plots have the size of the first level.** A warehouse grows from 11 × 11 to 33 × 27. A train station grows from 17 × 13 to 53 × 52. The next house or street stops the upgrade.
- **An upgrade grows into the street.** An upgrade keeps the origin corner of the building. The entrance of the current structures is on the opposite side. Thus, the front moves towards the street: 12 blocks for the town hall, 16 for the warehouse and 39 for the station, from level 1 to level 5. No rule refuses an upgrade that covers a street. This comes from reading the code. A test must show it first.
- **The flat ground is too small.** A capital has 193 × 193 blocks and a village has 129 × 129. A level 5 town hall permits building to a distance of 144 blocks, which is past the flat ground.
- **A town must be fully loaded.** Growth and upgrades stop if one chunk in the build radius is not loaded.
- **The game reads the full town to find the streets.** With a build radius of 112, one scan reads approximately 58,000 columns. The result is valid for 20 ticks.

## Goals

- Each major building of a new settlement can go from level 1 to level 5 with no demolition and with its entrance on the same street.
- A new capital has free lots for industry.
- Growth and upgrades operate when only the land near the building site is loaded.
- Land generation is at most 10 percent slower than without the mod.

## Non-goals

- Airfields and dockyards. They are outside the walls and need their own rules for ground and water. See "Next designs".
- New structures. The author makes them.
- Walls that move when a town grows.
- More houses or citizens at the start.
- Support for existing worlds. The plan changes, so a new world is necessary.

## Anti-goals

- A capital that looks empty. Each free lot has a use that a player can see.
- A size of a building in the code. The layout reads the sizes from the structure files, as it does now.

## Approaches

1. **All the space from the first day (chosen).** The ground, the walls and the lots have their final size at the start. It is simple, and nothing is demolished. New capitals look spacious.
2. **Walls that move outwards.** The town looks more alive. But walls and streets must be built again, and the ground outside must be flat for each step. Rejected.
3. **Only larger ground, with no lots.** This is the smallest change. But houses fill the space, and the upgrades still fail. Rejected.

## Size

| | Now | New |
|---|---|---|
| Capital, flat ground | 193 × 193 | 321 × 321 |
| Village, flat ground | 129 × 129 | 193 × 193 |

- The distance between two settlement centres is at least 400 blocks. Thus, at least 144 blocks stay between a capital and a village. The distance between settlements does not change.
- The checks for ocean and rough ground use a larger square, in proportion to the settlement. Some places can become impossible. The number of settlements in 40 seeds must not decrease by more than 10 percent.
- The two sizes are in one place in the code. If the time limit fails, they decrease together.

## Lots

A **lot** is ground that the plan keeps for one building at its largest level.

- **Size.** The lot is the smallest rectangle that contains all the levels of the building, with their entrances at the same position, and the buffer.
- **Front.** The front of the lot is on a street. The building stands at the front, in line with its entrance.
- **Owner.** Only the building of the lot, or a building that a player puts there, can use a lot. Automatic growth of houses and fields does not use it.
- **Player.** A player can build on a lot. The preview shows a warning, but it does not refuse. If the player demolishes the building, the lot is free again.

| Lot | Capital | Village |
|---|---|---|
| Town hall | 1 | 1 |
| Town square | 1 | 1 |
| Warehouse | 2 | 1 |
| Refinery | 1 | 0 |
| Train station | 1 | 1 |
| Industry, 48 × 40 | 4 | 1 |

- The town hall, the town square and the first warehouse have a building at the start. The other lots are free.
- The size of the industry lot is a first value. When the first factory structure exists, its largest level sets the size.
- **Station.** The rails need a strip of approximately 133 blocks, because the junctions are 40 blocks past the level 5 tracks (ADR 0027). Thus, the station lot is outside the wall, parallel to it. In a village, the strip uses one full side, and the town is smaller on that side.
- **Industry.** The industry lots are together in one part of the capital, inside the wall. The street there is 5 blocks wide.

### What a free lot looks like

A free lot has one of these, selected from the seed: a garden, a small market of stalls, a yard with logs and stone, or a meadow with a fence. Industry lots are yards or meadows. These are blocks that the generator places. They are not buildings, and builders clear them as they clear all other ground.

## Upgrades

- The entrance stays at the same place. The building grows backwards and to the sides.
- The height of the ground layer does not change, also when the entrance of the next level has a different height.
- The town square keeps its current rule, which keeps its centre at the same place.
- A train station keeps the position of its tracks, because the junctions must not move. Its front can move only inside its lot. The street stops at the front of level 5, and a path connects the smaller levels to it.
- An upgrade that covers a street outside its lot is refused, with a message that names the street.

## Build radius

All the lots must be in the build radius of the first town hall. A capital starts at town hall level 3.

| Town hall level | Now | New |
|---|---|---|
| 1 | 80 | 96 |
| 2 | 96 | 112 |
| 3 | 112 | 144 |
| 4 | 128 | 160 |
| 5 | 144 | 176 |

A lot of the plan is always permitted for its building, also if a corner is outside the radius. Two settlements at level 5 do not overlap, because their centres are at least 400 blocks apart.

## Streets and loaded land

- The game remembers the streets of each chunk. It reads a chunk again only after a block in that chunk changes, or after the chunk loads for the first time since the server started.
- The street network of a town uses the remembered chunks. Chunks that are not loaded keep their last result. This result is not saved, because the first load makes it again.
- **Upgrade and manual building:** only the chunks of the building, its buffer and the street at its entrance must be loaded.
- **Automatic growth:** the search uses only the parts of the town that are loaded. If it finds no place there, it waits. It does not report "no site" until the full town was searched.
- An order never loads a chunk (ADR 0012).

## Performance limits

| Measurement | Tool | Limit |
|---|---|---|
| Time of land generation, wall and processor | `compareChunkGeneration`, seeds 1, 2 and 3, 4 lanes | At most 10 percent slower than without the mod |
| Mod tick, p95 | `kingdomTickCost`, seed 1 | Less than 10 ms, and at most 10 percent more than before the change |
| Street update after one block changes | New test | At most one chunk is read |

- Measure before the first change and after each step. Close the game for the measurement.
- If land generation is above the limit, first decrease the cost. If this is not sufficient, decrease the capital in steps of 32 blocks. The smallest capital is 257 × 257. If that size also fails, stop and ask the author.
- The estimate before the measurement is that up to 30 percent more land changes its shape around towns.

## Order of work

Each step can be merged alone.

1. **Upgrades keep the entrance.** This corrects a fault that exists now. It needs no new world.
2. **Streets for each chunk, and orders with only the near land loaded.** This also needs no new world.
3. **Larger ground.** Sizes, checks of the site and the time measurement.
4. **Lots.** The layout, the free lots and the rules for growth.
5. **Tests on real worlds** and a playtest of the author.

## Tests

- In 100 generated settlements, each major building fits at each level in its lot. No lot covers a street, a wall or a different lot.
- For each building with more than one level, an upgrade from level 1 to the last level keeps the entrance on the street and covers no street.
- In a real capital, a warehouse goes from level 1 to level 5, and no other building is removed.
- An upgrade starts when the opposite side of the town is not loaded.
- Automatic growth does not use a free lot.
- After one path block changes, the street network is correct, and only one chunk was read.
- The existing worldgen checks pass for the seeds 1, 2 and 3.
- A larger structure file makes its lot larger with no change in the code.

## Next designs

- **Outer sites: airfields and dockyards.** A jet airfield needs approximately 144 × 64 blocks. A shipyard needs a coast and 70 × 20 blocks for the ship. The sites are outside the wall, with a road to the town. The master plan of the military has this in step 14 (air) and step 10 (dock). This design leaves the four gates free, so a road can start at each gate.
- **Factory structures.** The author gives the largest size, and the industry lots use it.

## Decisions for the builder

- How a lot is stored. A settlement must save its lots when it is founded, because the plan must not be read again after that (ADR 0040).
- The blocks of the gardens, markets, yards and meadows.
- The position of the industry part.

Write an ADR for the lots, one for the entrance rule and one for the streets for each chunk.
