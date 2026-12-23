# Factions, territory and large settlements: design (part 1 of 4)

Status: approved by the author, 2026-12-19. The author agreed the decisions in conversation. Values marked (default) are first values for configuration and playtest.

## 1. Intent

The mod needs kingdoms that compete before it can have a war engine. This part gives the world large settlements, NPC kingdoms, borders and resources.

The full work has four parts. Each part has its own specification and a playable result.

1. Factions, territory, large settlements, resources (this document).
2. War engine. The agreed decisions are in [war engine decisions](2026-12-19-war-engine-decisions.md).
3. Era progression, paved roads, factories, tanks, aircraft, electricity, oil.
4. Multiplayer.

**Success criteria.** In a new single-player world, a player can do these steps:

1. start inside the territory of a faction and see its name;
2. walk through a capital on flat ground, on connected streets, with citizens at work;
3. hurt citizens, get a warning, then become hostile to the faction, and recover;
4. earn the crown and rule all settlements of the faction;
5. see the borders of other kingdoms on the map;
6. claim resource land, collect ore, move it home and refine it into metal;
7. annex a second kingdom by reputation;
8. plant a flag and start a new settlement.

## 2. Terms

| Term | Meaning |
|---|---|
| Kingdom | A political group with a ruler. "Faction" is a synonym. The code uses `Kingdom`. |
| Settlement | A village or a capital. The code uses `Village`. |
| District | The land of one settlement or one resource area. A conquest moves a full district. A new flag can take single chunks (section 6.6). |
| Territory | All districts of one kingdom. |
| Resource land | A district in a large resource biome. |
| Reputation | What a kingdom thinks of a player who does not rule it. |
| Approval | What citizens think of their ruler. |
| Relation | What one kingdom thinks of another kingdom. |

## 3. Non-goals and anti-goals

### Non-goals

- Armies, battles, conquest and NPC wars (part 2).
- Change of era, electricity, coal power and oil (part 3).
- Votes and more than one ruler (part 4).
- Annexation of a kingdom that a player rules. No part adds this. A player kingdom falls only to war or revolt.
- Support for worlds from before this part. The mod is not public.

### Anti-goals

- **Borders that depend on the order of exploration.** The same seed and the same planted flags must give the same districts.
- **A settlement that the world generator and the simulation describe differently.** One plan is the source for both.
- **A second template format for generated houses.** The author replaces one file, and all houses change.
- **NPC kingdoms with special rules.** They use the same economy as the player. Section 7.1 has the one exception.

## 4. World plan

The world plan is a set of pure functions of the seed and the biomes. It needs no generated chunks. The simulation core defines it, and an adapter supplies biomes and ground heights.

### 4.1 Settlement sites

- The world is divided into kingdom cells of 1,536 × 1,536 blocks (default).
- Each cell has at most one capital and 4 to 5 villages. A cell with no suitable land has none.
- Capitals and villages stand on farmland biomes: plains, meadow, savanna, desert, snowy plains and taiga.
- The generator always changes the ground to make a settlement flat (section 5.3). It does not need flat natural ground, and it does not refuse a site because of hills.
- The plan compares a few candidate positions and prefers the one that needs the least change. It calculates the heights from the seed, before any terrain exists. This is only a preference. It prevents a capital that is cut into a mountain when there is a plain next to it.
- Settlements replace all vanilla villages.

### 4.2 Districts

- Territory is stored for each chunk.
- A chunk belongs to the settlement with the lowest travel cost to it. On equal cost, the lower site key wins. Thus, the result does not depend on order.
- The cost increases at a biome change. Rivers have a very high cost. Oceans stop the search.
- The search stops at a maximum cost. The target is a territory approximately 1,500 blocks across.
- Thus, borders follow rivers and biome edges where these exist. Two kingdoms in one biome meet between their settlements.
- Land outside all districts is wilderness.

### 4.3 Resource lands

| Biomes | Resource |
|---|---|
| Forest types | Wood |
| Jungle types | Wood, at a higher rate |
| Mesa types, windswept hills, stony shore, jagged peaks and similar rocky peaks | Ore |

- Only a connected area of 64 chunks or more (default) is a resource land. A smaller area belongs to the district around it.
- A very large area is divided into more than one district.

### 4.4 First owner of a resource land

- In each world, some resource land next to a kingdom belongs to that kingdom from the start.
- The setting `npcOwnsResourceLand` controls the rest. The world stores the setting at creation.
  - On (default in single player): NPC kingdoms own approximately half of the rest (default). The remainder is unclaimed.
  - Off (default on a dedicated server): all of the rest is unclaimed.

### 4.5 Start position

The world spawn moves to a safe position inside a district, near a village. The player has no kingdom at the start.

### 4.6 Which kingdoms are active

The world has no end, so not all kingdoms can run. A kingdom becomes active when a player comes within 4,000 blocks (default) of its capital. After that, it stays active and is saved.

## 5. Settlement generation

### 5.1 One plan

A settlement plan contains the ground height, streets, plots, wall and buildings. The plan comes from the seed. Two consumers read it:

- the world generator, which shapes the ground and places the templates;
- the simulation, which creates the buildings and citizens of the settlement.

### 5.2 Layout

- A central square holds the town hall and the bell.
- Main streets are 5 blocks wide. Side streets are 3 blocks wide.
- Every building has its entrance on a street. The current road rule stays correct.
- Street lengths vary, so the layout is not a perfect grid.
- Roads between settlements are off by default (`settlementRoads`, ADR 0051). When they are on, main streets continue as roads to the other settlements of the kingdom. A road crosses a river on a simple bridge, and goes through a mountain in a tunnel.
- A capital has a wall, with a gate at each main street. A village has no wall.
- Settlements are green. The plan places:
  - trees in rows beside the main streets, with gaps at doors and street corners;
  - trees and flowers around the central square;
  - one or two small parks in a capital, with trees, grass and paths;
  - small gardens with flowers, bushes or a tree in the free ground between houses.
- The tree and flower types come from the biome. Examples: oak in plains, acacia in savanna, spruce in taiga. A desert settlement has cactus, dry bushes and few trees.
- Planned trees are small types, so that they do not cover roofs or streets.

| | Houses | Citizens, approximately | Large fields |
|---|---|---|---|
| Village | 10 to 15 | 30 to 45 | 2 to 3 |
| Capital | 30 to 40 | 90 to 120 | 5 to 6 |

A new large field feeds 20 citizens. Large fields are at the edge of the settlement.

**Limit of the game:** Minecraft finds the pieces of a structure only up to 8 chunks from its start chunk. Thus, all pieces of a settlement, with its fields, must be within 112 blocks of the centre. Roads between settlements cannot be structure pieces. A separate generation step places them from the world plan.

### 5.3 Flat ground

- The height difference in a settlement is at most 3 blocks. Each plot is flat.
- The edge of the flat area joins the natural ground with a slope. A larger height difference gets a wider slope, so there are no sudden cliffs.
- The structure system of Minecraft shapes the ground only 12 blocks around a piece. This is not sufficient. The mod adds its own step to the terrain density. The step reads the settlement plan.
- Natural trees and other features must not generate on streets and building plots, because they block doors and roads. They can generate in the free ground between plots. The settlement plan adds its own trees (section 5.2).
- The mod does not use Lithostitched or a custom world preset. It changes the ground only at settlements. Background is in `docs/terrain_generation_modding.md`.

**This is the largest technical risk of part 1.** The first task is a prototype: one flat settlement area in hills, next to a river and over a cave. The prototype must measure the chunk generation time. If the density step fails, the alternative is block levelling after the noise stage. Its slopes look less natural.

### 5.4 Templates

- Generated buildings use the same baked templates as construction (ADR 0003).
- A building level can have a list of template variants. The plan selects one for each plot.
- The current templates stay until the author supplies new models. To change a model, replace its source and run `bakeTemplates`.
- New templates are necessary for: large field, wall segment, wall corner, gate, lumber camp, mining camp, refinery, outpost and road bridge. Simple versions come first.

### 5.5 Citizens from the start

- **Now:** a village generates with Minecraft villagers and Minecraft houses. When the player becomes king, the mod changes the villagers into citizens. It also scans the old houses and registers them as "legacy" buildings, which the player cannot upgrade.
- **After this part:** a settlement generates with citizens and with buildings of the mod. The mod knows each citizen and each building from the start. At the crowning, only the ruler changes. The player can upgrade all the buildings.
- Thus, the code that changes villagers at the crowning and the code for legacy buildings have no more use. They are deleted.
- One case stays: if a Minecraft villager comes into a settlement (for example, a cured zombie villager), it becomes a citizen. This applies to all settlements, with a player king or an NPC king.
- **Traders.** Some citizens have the job `TRADER` and one of the 13 Minecraft professions, for example toolsmith. They are citizens, not Minecraft villagers. They have the clothes and the usual trades of the profession. A player can get equipment from them, and each trade gives reputation.
  - Each settlement has at least one toolsmith, one weaponsmith and one armorer.
  - Each village also has three other professions (default), selected from the seed. Thus, villages are different from each other.
  - Each capital has at least one citizen of each of the 13 professions.
  - If the last citizen of a guaranteed profession dies, a different adult learns the profession after 3 days (default). The new trader starts at the lowest trade level.
- The other citizens have the jobs of the mod: builder, farmer, guard, camp worker and building staff (section 5.7).
- A flag settlement (section 6.6) has no traders at first. It gets its toolsmith, weaponsmith and armorer when it grows to the size of a village.
- A far settlement is numbers only. Bodies appear near a player, with a maximum number for each player (default 80). The bodies nearest to the player have priority.
- If an NPC settlement grows before its chunks generate, the original plan generates first. The executor then applies the growth as backlog.

### 5.6 Raids

A vanilla raid starts only where villagers occupy village points (beds, work blocks, bells). Citizens have no villager brain, so they occupy none. Without a change, no raid could start in a generated settlement. The mod must mark the bell of each settlement as occupied. A game test must start a real raid in a generated settlement.

### 5.7 Building staff

An empty building looks dead. Thus, public buildings need people. `STAFF` is a new job. Staff are citizens, so they are a limited resource: a person in a building cannot farm, build or become a soldier.

- **Which buildings:** town hall, warehouse, train station, refinery, and later public buildings. Houses need no staff. Fields, lumber camps and mining camps have their own workers.
- **How many:** each level of a building definition has a staff number. A higher level needs more staff. The author decides the numbers later. Until then, the definitions have simple first values.
- **Assignment:** the player sets a target for staff, as for the other jobs. The mod divides the staff between the buildings. The player can also assign one citizen to one building by hand. A generated settlement starts with full staff.
- **Too few staff:** the effect of the building decreases in proportion, as it does now for a field with too few farmers. Examples: a refinery makes less metal, and trains load more slowly. A building always keeps its beds, its build radius, and the goods that it already stores.
- **Upgrade:** the screen shows the staff number before the player pays. An upgrade is possible with too few staff, but the new level does not give its full effect until it has them.
- **Near a player:** staff walk to their building in the day, stand at work positions, and move between them. At night they go home.
- **Work positions:** a template can have markers with the metadata `staff`. They are optional, as a help for the author of a model. If a template has none, the mod selects free floor positions in the building.

## 6. Kingdoms

### 6.1 Data

- `Kingdom` gets: name, colour, banner, ruler, personality, relations and district owners.
- A ruler is a player or an NPC king. An NPC king is a citizen of the capital.
- Every settlement belongs to a kingdom. The status `UNCLAIMED` is removed.

### 6.2 Reputation and hostility

- Reputation is for each player in each **kingdom**. It is no longer for each village.

| State | Reputation (default) | Effect |
|---|---|---|
| Friendly | 100 or more | The player can take the crown |
| Neutral | Above -30 | Normal |
| Warned | -30 or less | Traders refuse the player. A message gives a warning. |
| Hostile | -60 or less | Guards and able adults attack on sight in all the territory. Children and weak citizens flee. |

- The current amounts stay (hurt: -10, kill: -50). Thus, one kill gives a warning, and two kills make the player hostile.
- Reputation recovers slowly while the player stays away. The player can also pay a fine from the screen before the crowning, in any location. The fine returns the player to neutral. A ruler pays from the treasury of the settlement on the screen, and then from the coins that they carry. A player who rules no settlement pays with the coins that they carry.

### 6.3 Guards

`GUARD` is a new job. NPC settlements have approximately one guard for each 10 citizens. Guards patrol, and fight monsters and hostile players. They use vanilla weapons. Iron golems stay.

### 6.4 The first crown

- The player uses the bell of any settlement of the kingdom, with sufficient reputation.
- Defence of any settlement in a raid makes the player eligible immediately.
- The player then rules the full kingdom. The old king becomes an ordinary citizen.
- If the player already rules a kingdom, a raid defence gives +100 reputation (default) and no crown.

### 6.5 Annexation

A ruler can join another NPC kingdom to their own without war. All these conditions are necessary:

- reputation of 300 or more (default) in that kingdom;
- no war between the two kingdoms;
- payment of coins that increases with the size of the kingdom;
- a formal offer at the town hall of its capital.

If the conditions are true, the people accept. All districts, settlements and citizens join. Each other NPC kingdom lowers its relation with the player, more for each annexation.

A kingdom that a player rules cannot be annexed.

### 6.6 Flag of a new settlement

A flag is an item. To plant it starts a new settlement. A flag does not replace an outpost: a flag makes a settlement, and an outpost claims resource land (section 8.2).

**Where**

- A flag must be 400 blocks or more from the centre of each settlement and from each other flag.
- A flag can stand in wilderness, in own land, or in the land of another kingdom. This is correct in peace and in war.
- The new settlement can be an enclave, fully inside another kingdom. This is intended. It is a stronghold, and a reason for war.

**Land**

- The new settlement joins the rule of section 4.2. It gets each chunk that it can reach at the lowest cost. Thus, it can take land from another kingdom.
- Two types of land do not change owner: chunks with buildings of another settlement, and resource lands.
- Before the player plants the flag, the map shows the land that the settlement gets and the owners that lose land.

**Who**

- A king plants a flag for their kingdom. Approximately 5 citizens leave a selected settlement and walk to the flag. That settlement loses them.
- A player with no kingdom can also plant a flag. Approximately 5 wandering settlers come, and the player starts a new kingdom.
- NPC kings can plant flags. They pay the king cost in goods of the same value from their treasury and stockpile.

**Cost**

The player makes the flag in a crafting table. The layout is the same for all players, but the quantity is different. A flag is expensive for a player with no kingdom. This is intended: it is easier to become king of a current kingdom.

| | Left | Middle | Right |
|---|---|---|---|
| Top | Iron ingots | Bread | Iron ingots |
| Middle | Bread | Gold ingots | Bread |
| Bottom | Logs | Logs | Logs |

| Player | Each slot | Iron ingots | Gold ingots | Bread | Logs |
|---|---|---|---|---|---|
| King | 16 | 32 | 16 | 48 | 48 |
| No kingdom | 64 | 128 | 64 | 192 | 192 |

- The recipe examines the player at the crafting table. An automatic crafter has no player, so it cannot make a flag.
- A flag that a king makes belongs to that kingdom. Only the ruler of that kingdom can plant it. Thus, a king cannot give a cheap flag to a player with no kingdom.
- If a ruler loses their crown, they cannot plant the flags of that kingdom.

- Logs can be of any type. Each log slot can have a different type.
- A usual Minecraft recipe takes one item from each slot. This recipe takes 16 or 64 from each slot, so the mod needs its own recipe type.
- The goods are the first supplies of the settlement. When the player plants the flag, the gold becomes coins in the treasury, the bread becomes food, the iron becomes metal in the stockpile, and the logs become wood in the stockpile.
- The quantities are in the configuration.

**Growth**

- The flag is the settlement centre until the citizens build the town hall. Then the settlement grows as usual. The flag stays in the settlement.
- The ground already exists, so there is no flattening at generation. Citizens level each plot as they build.

**Result of taking land**

- The relation with each kingdom that loses land decreases by a large amount. The player also loses reputation there.
- For a war that follows, the kingdom that planted the flag is the aggressor (part 2).
- Enemies can attack a flag settlement at any time. The winner gets the settlement and its land. Part 2 adds the capture.

### 6.7 NPC kingdoms

- NPC kingdoms run the same daily simulation, growth and construction as the player.
- An NPC king selects job targets, tax, public buildings and outposts with simple rules.
- The personality is aggressive, trader or defensive.
- The relation depends on personality, common borders, competition for resource land, and past actions.
- The states are war, neutral, trade and alliance. In part 1, only neutral, trade and alliance occur. Part 2 adds war.

### 6.8 Identity

- Each kingdom has a generated name, colour and banner. A player king can change them.
- The map shows territory in the kingdom colour, and settlements by name. A player sees only territory that they explored or that their kingdom knows.
- A title shows the name of the kingdom when the player crosses a border.

## 7. Approval and loss of the crown

### 7.1 Public services

People expect more from a larger settlement. Approval gets a new factor, public services. Houses do not count.

| Citizens (default) | Expected |
|---|---|
| Any | Enough food fields |
| 20 | Warehouse |
| 40 | Town hall level 2 |
| 70 | Train station |
| 100 | Town hall level 3, and a rail line to another settlement |

- If a settlement is behind, its growth stops and its approval decreases.
- Automatic growth continues to build houses, fields and warehouses. The ruler must order the other buildings.
- Generated settlements start with the services for their size, except the rail line. The people accept the missing rail line for 20 days (default) after a crowning.
- NPC kings do not build rail lines in part 1, so their people do not expect one. This is the only exception to the rule of equal economies.

### 7.2 Revolt

- If the mean approval of the kingdom stays below 15 for 5 days (default), the people revolt. The ruler gets a warning on each day.
- The ruler loses the crown. A citizen becomes the NPC king.
- The former ruler becomes an exile of that kingdom. Guards attack an exile. Civilians do not.
- An exile keeps their inventory, and can earn a crown in a different kingdom.
- When a ruler attacks their own citizens, approval decreases immediately.

## 8. Resources

### 8.1 The goods

| Good | Source | Use |
|---|---|---|
| Money | Taxes and trade | All buildings |
| Food | Fields | Citizens |
| Wood | Lumber camp on forest or jungle land | Outposts, large buildings, refinery fuel, army goods (part 2) |
| Ore | Mining camp on rocky or mesa land | Refinery only |
| Metal | Refinery | Large buildings, army goods (part 2) |

- Each building level costs coins and wood. Higher levels also cost metal (ADR 0060).
- A settlement gathers a small quantity of wood each day. A camp in a settlement works at half speed.
- The stockpile keeps goods as counts by type. Cleared logs become wood. Other cleared items stay as they are now.

### 8.2 Claims

- A ruler claims unclaimed land with an outpost. It costs coins and wood. The ruler stands on the land and gives the order in the Resources tab (ADR 0061).
- The land belongs to the kingdom when the citizens finish the outpost. If two kingdoms build, the first finished outpost gets the land. The other kingdom gets a refund.
- NPC kingdoms can also claim land.

### 8.3 Camps and transport

- A camp needs an outpost and workers. It produces goods each day into its own limited store.
- Goods move to the kingdom only through a working link:
  - **trail:** opens when the outpost holds its land. It needs no road blocks (ADR 0061);
  - **road:** carts on a connected road. The quantity and the time depend on the length;
  - **rail:** the current trains and stations, with a station at the outpost.
- If the link breaks, goods stay at the camp. When the store is full, production stops.
- A connected road is one continuous path of road blocks. The simulation stores the link and checks it again when a road block changes in a loaded chunk.

Part 2 uses the same links for army supply.

### 8.4 Station towns

Resources and transport make jobs. People want to live near their jobs. Thus, a station at a resource outpost slowly becomes a town. The player does not place the town.

| Stage | Condition | What occurs |
|---|---|---|
| 1. Outpost | The outpost is complete | Workers sleep in a simple bunkhouse at the outpost |
| 2. Hamlet | A train station operates there, with goods and free jobs | Houses appear near the station, one at a time. Citizens with no job move there from other settlements of the kingdom. |
| 3. Town | 15 citizens (default) | It becomes a settlement with a name, a treasury and a bell. It orders its own town hall, then grows as usual. |

- The resource gives the type and the name: a lumber town at a forest, a mining town at rocky or mesa land.
- The station is the centre until the town hall is complete. All buildings connect to a road, as in each settlement.
- Food comes by train until the town has sufficient fields. If the rail link breaks, the town can become hungry.
- The speed depends on the number of free jobs and on the goods that move. A busy station grows more quickly.
- If the station has no goods or jobs for a long time, growth stops. Then people slowly move away.
- An outpost with only a road link stays an outpost. This is a reason to build a railway.
- If a station is less than 400 blocks from a settlement, no new town starts. The workers live in that settlement.
- NPC kings do not build rail lines in part 1. Thus, their outposts stay at stage 1.
- A station town keeps the resource land of its outpost. Enemies can capture it as any other settlement.

### 8.5 Refinery and energy

- A refinery changes ore into metal. It needs energy.
- Energy is a number with a list of sources. Thus, part 3 can add coal, water and electricity without a change to the refinery.
- In part 1, the fuels are wood from the stockpile and lava. The player supplies lava in buckets. One bucket gives the energy of many wood units, as in a vanilla furnace.

## 9. User interface

- **Map:** territory colours, settlement names, resource land icons, and links with their state.
- **Realm section:** all settlements of the kingdom. The player selects one to manage.
- **Diplomacy section (new):** known kingdoms, their personality, relation and your reputation, and the annexation offer.
- **Treasury section:** wood, ore, metal and energy.
- **Screen before the crowning:** your reputation in the kingdom of this territory, and how to change it.

The layout and controls of the current royal screen stay.

## 10. Delivery

Each step has its own plan and is playable.

| Step | Content | The player can |
|---|---|---|
| 1a | Flat ground prototype, world plan, settlement plan, generation, streets, walls, citizens from the start, building staff | Walk through a capital and villages |
| 1b | Kingdoms, districts, map colours, reputation for each kingdom, hostility, guards, raids, crown | Join, anger or rule a kingdom |
| 1c | Resource lands, outposts, camps, links, station towns, refinery, public services | Run a supply economy |
| 1d | Settlement flags, NPC king decisions, relations, annexation, revolt and exile | Expand, and play between active kingdoms |

## 11. Tests

- **Unit tests (simulation core):** the world plan is the same in all query orders; district borders at rivers, oceans and equal cost; layout rules (each entrance touches a street, no overlap, all pieces within 112 blocks, enough food); reputation states; annexation conditions; flag distance, land that a flag takes, and land that it cannot take; public services; links; the stages of a station town; refinery.
- **Game tests:** a planted flag gets settlers and a town hall; a generated settlement matches its plan; a raid starts and gives the crown; a hostile player is attacked; an exile is attacked by guards and not by civilians.
- **Measured:** chunk generation time with and without settlements; server tick time with 20 active kingdoms and one full capital near a player.
- **Manual:** the look of slopes, streets and walls, on at least 10 seeds.

## 12. Current code that changes

- `Crowning` makes one kingdom for each crowned village. It must change to the transfer of an existing kingdom.
- `Crowning.annex` adds one village to the kingdom of a player. The new annexation replaces it.
- `Reputation` moves from `Village` to `Kingdom`.
- `SeatInteraction.ruledBy` uses the first village only. It must use the settlement of the bell.
- `LegacyScan` and `LegacyBuildings` are deleted, with the `legacy` flag of a building.
- `VillagerConversion` loses the conversion at the crowning. It keeps `admitArrivals`, which changes a villager that comes into a settlement. `admitArrivals` must operate for NPC settlements also.
- `Job` gets `GUARD`, `STAFF` and the camp worker. The template loader must accept `staff` markers.
- `/civ` commands need new subcommands for kingdoms, districts and reputation.

## 13. Selected by the agent, for review

The author did not decide these items in conversation. Change them if necessary.

1. All default numbers.
2. NPC kingdoms own approximately half of the resource land that is not next to a kingdom.
3. Kingdoms become active only when a player comes near.
4. The population table for public services.
5. Lava comes from the player in buckets.
6. A raid defence by a player who is already king gives reputation.
7. NPC kings do not build rail lines in part 1.
8. A player with no kingdom can plant a flag.
9. A flag cannot take resource lands or chunks with buildings of another settlement.
10. The 5 settlers of a flag, and the use of the flag goods as the first supplies of the settlement.
11. Which professions a village and a capital have, and the replacement of a dead trader.
12. The effect of too few staff, and which buildings need staff. The author decides the staff numbers later.
13. The stages of a station town, and the decline of a town with no jobs.
