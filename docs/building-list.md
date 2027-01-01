# Buildings that the author must design

Date: 2026-12-24. This list has each structure that the plans need and that has no file today. The sources are the [military master plan](superpowers/specs/2026-12-23-military-master-plan.md) and the [war engine decisions](superpowers/specs/2026-12-24-war-engine-author-decisions.md).

## How to use this list

- **Start with level 1 of each building.** The other levels can come later.
- **Sizes are suggestions, width × depth.** There is no limit. The code reads the real size from the file.
- A size with a star (*) comes from the plans. The other sizes are ideas from the agent.
- An industry lot in a capital has 48 × 40 blocks as a first value. If a factory is larger, the lot becomes larger.
- Each structure needs one `entrance` marker on its outer edge. The layer `y = 0` is the ground. See [template dimensions](template-dimensions.md).
- Keep the entrance on the same side in all levels.
- A structure block saves a maximum of 48 blocks on each side. The export command for larger structures is step 8 of the build order. Do the airfields after that.

## Era 1: Medieval

| # | Building | Levels | Suggested size | What it must have |
|---|---|---|---|---|
| 1 | Library | 3 | 13 × 11 | Bookshelves, desks |
| 2 | Army camp | 3 | 25 × 25 | Training yard, weapon store, beds for the injured |
| 3 | Field camp | 1 | 15 × 15 | Tents, campfire, supply store, low fence. Soldiers build it quickly, so use few blocks. |
| 4 | Stable | 2 | 17 × 11 | Places for horses, space for 2 wagons |
| 5 | Siege workshop | 2 | 19 × 17 | A door and a floor for a catapult |
| 6 | Hospital | 3 | 15 × 13 | Beds |
| 7 | Supply depot | 3 | 15 × 13 | Storage, a place to load wagons |
| 8 | Wall tower | 1 | 7 × 7 | Place for archers at the top, connects to the wall |
| 9 | Dock | 2 | 32 × 24* | One half on land, water depth of 3 blocks |
| 10 | Portal guard | 1 | 9 × 9 | A tower that looks magical |
| 11 | Portal building | 1 | 11 × 9 | An obsidian frame for wagons. It is for the playtest switch. |
| 12 | Nether road, straight part | 1 | 7 × 8 | Closed tunnel. The ends connect to the next part. |
| 13 | Nether road, corner | 1 | 7 × 7 | Connects to the straight part |

## Era 2: Gunpowder

| # | Building | Levels | Suggested size | What it must have |
|---|---|---|---|---|
| 14 | Gunpowder factory | 3 | 11 × 11, 13 × 13, 15 × 15 | Same sizes as the refinery. Mill wheel, barrels, thick stone walls. |
| 15 | Gunsmith shop | 3 | 9 × 11 | Place for the gun table, a counter, guns on the wall |
| 16 | Arsenal | 3 | 21 × 17 | Places for 2 or more gun tables, ammunition store |
| 17 | University | 3 | 21 × 17 | Lecture room, books |
| 18 | Star fort wall | 1 | 8 × 5 | Low and thick. Its ends connect. |
| 19 | Star fort corner | 1 | 13 × 13 | The point of the star, place for a cannon |
| 20 | Star fort gate | 1 | 9 × 5 | Opening of 5 × 6 blocks for the gate item |
| 21 | Cannon post | 1 | 7 × 7 | Floor for one cannon, low wall |

The gunpowder factory and the gunsmith shop are used early, in steps 5c and 14. An army camp of level 2 is necessary to go to era 2.

## Era 3: Industrial

| # | Building | Levels | Suggested size | What it must have |
|---|---|---|---|---|
| 22 | Laboratory | 3 | 17 × 15 | Work tables, glass |
| 23 | Coal mine | 2 | 13 × 11 | Mine entrance, coal heap |
| 24 | Steelworks | 3 | 25 × 19 | Large furnaces, chimneys |
| 25 | Vehicle works | 3 | 31 × 21 | Large door, floor for a tank |
| 26 | Shipyard | 2 | Dock and 70 × 20* | Building place for a ship |
| 27 | Rail depot | 2 | 35 × 15 | Rails for the armoured train |
| 28 | Power station | 3 | 21 × 17 | Chimney, generators |
| 29 | Telegraph office | 1 | 9 × 9 | Mast for the wire |
| 30 | Telegraph pole | 1 | 1 × 1 | Small, repeats along a road |
| 31 | Balloon site | 1 | 24 × 24* | Open field, winch, small hut |
| 32 | Trench, straight part | 1 | 8 × 5 | 2 blocks deep, the ends connect |
| 33 | Trench, corner | 1 | 5 × 5 | Connects to the straight part |

## Era 4: Machine

| # | Building | Levels | Suggested size | What it must have |
|---|---|---|---|---|
| 34 | Oil well | 2 | 11 × 11 | Pump tower |
| 35 | Fuel works | 3 | 27 × 21 | Tanks and pipes |
| 36 | Airfield | 1 | 96 × 48* | Runway of 80 × 9*, 6 aircraft places*, control tower |
| 37 | Aircraft works | 2 | 35 × 27 | Large door, floor for a bomber |
| 38 | Radio mast | 1 | 9 × 9 | High mast |
| 39 | Bunker | 2 | 11 × 9 | Thick walls, narrow windows |
| 40 | Anti-air post | 1 | 9 × 9 | Round floor for one gun, low wall |
| 41 | Coast battery | 1 | 17 × 11 | Floor for a large gun that looks at the sea |

## Era 5: Modern

| # | Building | Levels | Suggested size | What it must have |
|---|---|---|---|---|
| 42 | Electronics factory | 2 | 25 × 19 | Clean rooms |
| 43 | Jet airfield | 1 | 144 × 64* | Runway of 128 × 11*, 8 aircraft places* |
| 44 | Helicopter pad | 1 | 13 × 13 | Flat place with a mark |
| 45 | Radar station | 1 | 13 × 13 | Large dish |
| 46 | Missile site | 1 | 21 × 21 | Launch places, control room |

## Which to build first

1. Library
2. Army camp, level 1 and level 2
3. Gunsmith shop
4. Gunpowder factory
5. Field camp, supply depot, hospital, stable
6. Siege workshop, wall tower, dock
7. Portal guard, portal building, Nether road parts
8. Era 2, then each later era in its turn

## Not on the list

- These have files today: bunkhouse, gate, house, large field, lumber camp, mining camp, outpost, refinery, town hall, town square, train station, wall, wall corner, warehouse and wheat field.
- The military complex has only a flag. The player places the military buildings, the works, the arsenal, the bunkhouse and the warehouse in it ([ADR 0132](adr/0132-the-military-complex.md)).
- The messenger works in the town hall.
- Vehicles, ships, aircraft and guns are models and not buildings. Agents make them, and the author approves them.
- Minefields and barbed wire are blocks.
- Houses and town halls keep their look in each era (first value).
- The list has 46 structures. Some are the idea of the agent, because the plan names the function but no building: supply depot (7), telegraph office (29), telegraph pole (30), oil well (34), electronics factory (42) and helicopter pad (44).
