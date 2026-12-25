# Template dimensions

The author makes all the structures. The settlement layout reads the size, the entrance and the rails from each file. No size of a building is in the code. To change a structure, replace its file.

All sizes are width (x) × height (y) × depth (z). The height includes the ground layer `y = 0`.

## New structures

The mod does not have these yet. `TemplateContractTest` examines their sizes when the files exist.

| File in `structure/` | Size | Rules |
|---|---|---|
| `large_field/level_1` | 17 × 2 × 17 | Entrance in the middle of one side. Water within 4 blocks of all the farmland. |
| `wall/level_1` | 8 × 6 × 3 | The entrance marker is on the side that faces the town. Use a battlement pattern that repeats each 2 or 4 blocks, because the last part of each side overlaps its neighbour by 4 blocks. |
| `wall_corner/level_1` | 5 × 7 × 5 | The outer corner of the town is at `x = 0, z = 0`. The walls connect at the `x = 4` side and at the `z = 4` side. |
| `gate/level_1` | 9 × 8 × 3 | The entrance marker is on the side that faces the town. Keep `x = 2` to `6`, `y = 0` to `5` empty for all `z`. The street goes through. |
| `gunpowder_factory/level_1` | 11 × 11, height free | The same rules as the refinery. The entrance is in the middle of one side. |
| `gunpowder_factory/level_2` | 13 × 13, height free | As level 1. |
| `gunpowder_factory/level_3` | 15 × 15, height free | As level 1. |
| `army_camp/level_1` | 15 × 15, height free | The game uses a box until the file exists. The entrance is in the middle of one side. |
| `army_camp/level_2` | 19 × 19, height free | As level 1. |
| `army_camp/level_3` | 23 × 23, height free | As level 1. |
| `field_camp/level_1` | 9 × 9, height free | As the army camp. |
| `hospital/level_1` | 11 × 13, height free | As the army camp. |
| `supply_depot/level_1` | 9 × 11, height free | As the army camp. |
| `gunsmith_shop/level_1` to `level_3` | 9 × 11, height free | Put one gun table (`civilizations:gun_table`) in each level, with free floor in front of it. The gunsmith works there. |

The layout puts the outer face of the wall 76 blocks from the bell. A corner part is 1 block wider than the wall on each face.

## Structures that exist now

Keep these sizes for a replacement. The entrance is given as `x, y, z`.

| File | Size | Entrance |
|---|---|---|
| `house/level_1` | 7 × 4 × 7 | 3, 1, 0 |
| `wheat_field/level_1` | 9 × 2 × 9 | 4, 1, 0 |
| `town_hall/level_1` | 13 × 10 × 12 | 6, 1, 11 |
| `town_hall/level_2` | 17 × 15 × 14 | 8, 1, 13 |
| `town_hall/level_3` | 21 × 19 × 18 | 10, 0, 17 |
| `town_hall/level_4` | 25 × 23 × 20 | 12, 0, 19 |
| `town_hall/level_5` | 29 × 29 × 24 | 14, 0, 23 |
| `warehouse/level_1` | 11 × 9 × 11 | 5, 1, 10 |
| `warehouse/level_2` | 15 × 12 × 14 | 7, 1, 13 |
| `warehouse/level_3` | 19 × 15 × 16 | 9, 1, 15 |
| `warehouse/level_4` | 25 × 18 × 20 | 12, 1, 19 |
| `warehouse/level_5` | 33 × 25 × 27 | 16, 1, 25 |
| `train_station/level_1` | 17 × 10 × 13 | 8, 1, 12 |
| `train_station/level_2` | 23 × 14 × 15 | 11, 1, 14 |
| `train_station/level_3` | 31 × 25 × 23 | 15, 1, 22 |
| `train_station/level_4` | 41 × 27 × 36 | 20, 0, 35 |
| `train_station/level_5` | 53 × 31 × 52 | 26, 0, 51 |

The height of a building is free. A house can be larger: the tests pass with a footprint of 11 × 11. A station has no free space in the ring outside the wall, so do not move its rails. If a structure does not fit, the planner stops with the name and the size of the structure.

## Rules for each file

- Layer `y = 0` is the ground layer. It goes at street level.
- There is exactly one entrance. In the game, it is a structure block in data mode with the metadata `entrance`. In a `.txt` source, it is `@entrance`. It is on the outer edge of the structure.
- The entrance marker becomes air. To keep a block there in a `.txt` source, write `key S minecraft:oak_stairs[facing=north] @entrance`.
- A wall, a corner and a gate also need an entrance marker. The loader refuses a file without one. Put it in the middle of the side, not at a corner. Its height is free, so you can put it in a gap of the battlements. Then it makes no hole.
- The front of a building is the side with the entrance. The layout turns it to the street.

## How to add or replace a structure

1. Save the structure in the game, or write a `.txt` source in `src/main/templates/`.
2. For a game file, put the `.nbt` in `src/main/resources/data/civilizations/structure/<name>/level_<n>.nbt`. If a `.txt` source with the same name exists, delete it. For a `.txt` source, run `./gradlew.bat bakeTemplates`.
3. Run `./gradlew.bat build`. The tests make 100 settlements with your structures.
4. Run `./gradlew.bat printSettlements -Pseed=1`, and look at `docs/design/settlement-layouts.md`.

To add a second model for a level, save it as `house/level_1_b` (example). Then add `"variants": ["civilizations:house/level_1_b"]` to the level in `civ_building/house.json`. The layout selects one for each plot.
