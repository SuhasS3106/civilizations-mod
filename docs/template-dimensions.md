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
| `army_camp/level_3` | 27 × 27, height free | The same base as levels 1 and 2. A larger base can touch the buildings next to it. |
| `library/level_2` and `level_3` | 17 × 15, height free | The same base as level 1. |
| `gunpowder_factory/level_2` and `level_3` | 13 × 13, height free | The same base as level 1. |
| `gunsmith_shop/level_2` and `level_3` | 13 × 14, height free | The same base as level 1. Put one gun table (`civilizations:gun_table`) in each level, with free floor in front of it. The gunsmith works there. |

The layout puts the outer face of the wall 76 blocks from the bell. A corner part is 1 block wider than the wall on each face.

## Structures that exist now

Keep these sizes for a replacement. The entrance is given as `x, y, z`.

| File | Size | Entrance |
|---|---|---|
| `house/level_1` | 9 × 11 × 9 | 4, 1, 0 |
| `house/level_1_b` | 9 × 14 × 9 | 4, 1, 0 |
| `house/level_1_c` | 9 × 12 × 9 | 4, 1, 0 |
| `house/level_1_d` | 9 × 11 × 9 | 4, 1, 0 |
| `house/level_1_e` | 11 × 12 × 11 | 5, 1, 0 |
| `house/level_1_f` | 9 × 11 × 9 | 4, 1, 0 |
| `house/level_2` | 11 × 15 × 11 | 5, 1, 0 |
| `wheat_field/level_1` | 9 × 2 × 9 | 4, 1, 0 |
| `town_hall/level_1` | 13 × 15 × 12 | 6, 1, 11 |
| `town_hall/level_2` | 17 × 24 × 14 | 8, 1, 13 |
| `town_hall/level_3` | 21 × 34 × 18 | 10, 1, 17 |
| `town_hall/level_4` | 25 × 38 × 20 | 12, 1, 19 |
| `town_hall/level_5` | 29 × 46 × 24 | 14, 1, 23 |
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
| `loading_platform/level_1` | 24 × 8 × 7 | 11, 1, 6. The track of the siding is in front of the side `z = 0`. Put no rails in this file. |

The height of a building is free. A house can be larger: the tests pass with a footprint of 11 × 11. A station has no free space in the ring outside the wall, so do not move its rails. If a structure does not fit, the planner stops with the name and the size of the structure.

## Structures of the war engine and of later eras

These structures have a definition, and a settlement can build them: `army_camp`, `field_camp`, `hospital`, `supply_depot`, `gunsmith_shop`, `gunpowder_factory`, `stable` and `library`.

For the other files, no file in `civ_building/` uses them. A settlement cannot build them yet. `/civ debug structures` shows them. The war engine plans add the definitions.

The lowest layer of `dock/level_1`, `shipyard/level_1`, `trench_straight/level_1` and `trench_corner/level_1` is below the street level. The height of the entrance marker sets this offset. Both trench structures have the entrance on layer 3.

| File | Size | Entrance |
|---|---|---|
| `aircraft_works/level_1` | 40 × 17 × 31 | 15, 1, 30 |
| `airfield/level_1` | 96 × 25 × 48 | 48, 1, 47 |
| `anti_air_post/level_1` | 15 × 11 × 15 | 6, 1, 14 |
| `army_camp/level_1` | 27 × 15 × 27 | 13, 1, 26 |
| `army_camp/level_2` | 27 × 17 × 27 | 13, 1, 26 |
| `arsenal/level_1` | 25 × 16 × 21 | 11, 1, 20 |
| `balloon_site/level_1` | 24 × 17 × 24 | 12, 1, 23 |
| `bunker/level_1` | 17 × 10 × 15 | 8, 1, 14 |
| `cannon_post/level_1` | 11 × 6 × 11 | 5, 1, 10 |
| `coal_mine/level_1` | 18 × 14 × 16 | 6, 1, 15 |
| `coast_battery/level_1` | 23 × 13 × 17 | 11, 1, 16 |
| `dock/level_1` | 32 × 21 × 24 | 16, 1, 23 |
| `electronics_factory/level_1` | 31 × 18 × 24 | 11, 1, 23 |
| `field_camp/level_1` | 15 × 9 × 15 | 7, 1, 14 |
| `fuel_works/level_1` | 32 × 26 × 26 | 15, 1, 25 |
| `gunpowder_factory/level_1` | 13 × 13 × 13 | 6, 1, 12 |
| `gunsmith_shop/level_1` | 13 × 15 × 14 | 6, 1, 13 |
| `helicopter_pad/level_1` | 18 × 10 × 18 | 7, 1, 17 |
| `hospital/level_1` | 19 × 18 × 16 | 9, 1, 15 |
| `jet_airfield/level_1` | 144 × 33 × 64 | 72, 1, 63 |
| `laboratory/level_1` | 23 × 17 × 19 | 9, 1, 18 |
| `laboratory/level_2` | 29 × 29 × 24 | 14, 1, 23 |
| `laboratory/level_3` | 29 × 29 × 24 | 14, 1, 23 |
| `library/level_1` | 17 × 18 × 15 | 8, 1, 14 |
| `library/level_2` | 21 × 24 × 18 | 10, 1, 17 |
| `library/level_3` | 25 × 31 × 21 | 12, 1, 20 |
| `library/level_4` | 29 × 32 × 24 | 14, 1, 23 |
| `library/level_5` | 33 × 41 × 30 | 16, 1, 29 |
| `missile_site/level_1` | 26 × 13 × 26 | 12, 1, 25 |
| `nether_road_corner/level_1` | 7 × 6 × 7 | 3, 1, 6 |
| `nether_road_straight/level_1` | 7 × 6 × 8 | 3, 1, 7 |
| `oil_well/level_1` | 19 × 21 × 16 | 9, 1, 15 |
| `portal_building/level_1` | 15 × 17 × 13 | 7, 1, 12 |
| `portal_guard/level_1` | 13 × 27 × 13 | 6, 1, 12 |
| `power_station/level_1` | 27 × 27 × 22 | 10, 1, 21 |
| `radar_station/level_1` | 18 × 21 × 18 | 6, 1, 17 |
| `radio_mast/level_1` | 17 × 40 × 14 | 12, 1, 13 |
| `rail_depot/level_1` | 39 × 15 × 20 | 18, 1, 19 |
| `shipyard/level_1` | 70 × 21 × 20 | 35, 1, 19 |
| `siege_workshop/level_1` | 24 × 17 × 20 | 12, 1, 19 |
| `stable/level_1` | 21 × 17 × 15 | 10, 1, 14 |
| `star_fort_corner/level_1` | 13 × 13 × 13 | 6, 5, 12 |
| `star_fort_gate/level_1` | 9 × 12 × 5 | 4, 1, 4 |
| `star_fort_wall/level_1` | 8 × 7 × 5 | 4, 5, 4 |
| `steelworks/level_1` | 31 × 23 × 24 | 15, 1, 23 |
| `supply_depot/level_1` | 19 × 14 × 17 | 9, 1, 16 |
| `telegraph_office/level_1` | 13 × 19 × 13 | 5, 1, 12 |
| `telegraph_pole/level_1` | 3 × 12 × 1 | 1, 11, 0 |
| `trench_corner/level_1` | 5 × 5 × 5 | 2, 3, 4 |
| `trench_straight/level_1` | 8 × 5 × 5 | 4, 3, 4 |
| `university/level_1` | 27 × 22 × 21 | 13, 1, 20 |
| `vehicle_works/level_1` | 36 × 20 × 26 | 13, 1, 25 |
| `wall_tower/level_1` | 7 × 20 × 7 | 3, 10, 6 |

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
