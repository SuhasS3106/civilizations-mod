# Factions, territory and large settlements: design (part 1 of 4)

Status: draft for approval, 2026-12-19. The author agreed the decisions in conversation. Values marked (default) are first values for configuration and playtest.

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
7. annex a second kingdom by reputation.

## 2. Terms

| Term | Meaning |
|---|---|
| Kingdom | A political group with a ruler. "Faction" is a synonym. The code uses `Kingdom`. |
| Settlement | A village or a capital. The code uses `Village`. |
| District | The land of one settlement or one resource area. It is the smallest area that can change owner. |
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

- **Borders that depend on the order of exploration.** The same seed must give the same districts.
- **A settlement that the world generator and the simulation describe differently.** One plan is the source for both.
- **A second template format for generated houses.** The author replaces one file, and all houses change.
- **NPC kingdoms with special rules.** They use the same economy as the player. Section 7.1 has the one exception.

## 4. World plan

The world plan is a set of pure functions of the seed and the biomes. It needs no generated chunks. The simulation core defines it, and an adapter supplies biomes and ground heights.

### 4.1 Settlement sites

- The world is divided into kingdom cells of 1,536 × 1,536 blocks (default).
- Each cell has at most one capital and 2 to 4 villages. A cell with no suitable land has none.
- Capitals and villages stand on farmland biomes: plains, meadow, savanna, desert, snowy plains and taiga.
- The plan tests several candidate sites and selects the flattest one. It refuses a site that needs a cut or fill of more than 12 blocks (default).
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
- Main streets continue as roads to the other settlements of the kingdom. A road crosses a river on a simple bridge.
- A capital has a wall, with a gate at each main street. A village has no wall.

| | Houses | Citizens, approximately | Large fields |
|---|---|---|---|
| Village | 10 to 15 | 30 to 45 | 2 to 3 |
| Capital | 30 to 40 | 90 to 120 | 5 to 6 |

A new large field feeds 20 citizens. Large fields are at the edge of the settlement.

**Limit of the game:** Minecraft finds the pieces of a structure only up to 8 chunks from its start chunk. Thus, all pieces of a settlement, with its fields, must be within 112 blocks of the centre. Roads between settlements cannot be structure pieces. A separate generation step places them from the world plan.

### 5.3 Flat ground

- The height difference in a settlement is at most 3 blocks. Each plot is flat.
- The edge of the flat area joins the natural ground with a slope.
- The structure system of Minecraft shapes the ground only 12 blocks around a piece. This is not sufficient. The mod adds its own step to the terrain density. The step reads the settlement plan.
- Trees and other features must not generate on streets and plots.
- The mod does not use Lithostitched or a custom world preset. It changes the ground only at settlements. Background is in `docs/terrain_generation_modding.md`.

**This is the largest technical risk of part 1.** The first task is a prototype: one flat settlement area in hills, next to a river and over a cave. The prototype must measure the chunk generation time. If the density step fails, the alternative is block levelling after the noise stage. Its slopes look less natural.

### 5.4 Templates

- Generated buildings use the same baked templates as construction (ADR 0003).
- A building level can have a list of template variants. The plan selects one for each plot.
- The current templates stay until the author supplies new models. To change a model, replace its source and run `bakeTemplates`.
- New templates are necessary for: large field, wall segment, wall corner, gate, lumber camp, mining camp, refinery, outpost and road bridge. Simple versions come first.

### 5.5 Citizens from the start

- Citizens live in the settlement from generation. There is no conversion of villagers at the crowning.
- The legacy building scan, the legacy building rules and the villager conversion are removed.
- Generated traders get generated trade data, so that a new player can earn reputation.
- A far settlement is numbers only. Bodies appear near a player, with a maximum number for each player (default 80). The bodies nearest to the player have priority.
- If an NPC settlement grows before its chunks generate, the original plan generates first. The executor then applies the growth as backlog.

### 5.6 Raids

A vanilla raid starts only where villagers occupy village points (beds, work blocks, bells). Citizens have no villager brain, so they occupy none. Without a change, no raid could start in a generated settlement. The mod must mark the bell of each settlement as occupied. A game test must start a real raid in a generated settlement.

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
- Reputation recovers slowly while the player stays away. The player can also pay a fine from the screen before the crowning, in any location. The fine returns the player to neutral.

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

### 6.6 NPC kingdoms

- NPC kingdoms run the same daily simulation, growth and construction as the player.
- An NPC king selects job targets, tax, public buildings and outposts with simple rules.
- The personality is aggressive, trader or defensive.
- The relation depends on personality, common borders, competition for resource land, and past actions.
- The states are war, neutral, trade and alliance. In part 1, only neutral, trade and alliance occur. Part 2 adds war.

### 6.7 Identity

- Each kingdom has a generated name, colour and banner. A player king can change them.
- The map shows territory in the kingdom colour, and settlements by name. A player sees only territory that they explored or that their kingdom knows.
- A title shows the name of the kingdom when the player crosses a border.

## 7. Approval and loss of the crown

### 7.1 Public services

People expect more from a larger settlement. Approval gets a new factor, public services. Houses do not count.

| Citizens (default) | Expected |
|---|---|
| Any | Enough food fields |
| 20 | Storehouse |
| 40 | Town hall level 2 |
| 70 | Warehouse, train station |
| 100 | Town hall level 3, and a rail line to another settlement |

- If a settlement is behind, its growth stops and its approval decreases.
- Automatic growth continues to build houses, fields and storehouses. The ruler must order the other buildings.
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

- Houses, small fields and storehouses cost only coins.
- The stockpile keeps goods as counts by type. Cleared logs become wood. Other cleared items stay as they are now.

### 8.2 Claims

- A ruler claims unclaimed land with an outpost. It costs coins and wood.
- The land belongs to the kingdom when the citizens finish the outpost. If two kingdoms build, the first finished outpost gets the land. The other kingdom gets a refund.
- NPC kingdoms can also claim land.

### 8.3 Camps and transport

- A camp needs an outpost and workers. It produces goods each day into its own limited store.
- Goods move to the kingdom only through a working link:
  - **road:** carts on a connected road. The quantity and the time depend on the length;
  - **rail:** the current trains and stations, with a station at the outpost.
- If the link breaks, goods stay at the camp. When the store is full, production stops.
- A connected road is one continuous path of road blocks. The simulation stores the link and checks it again when a road block changes in a loaded chunk.

Part 2 uses the same links for army supply.

### 8.4 Refinery and energy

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
| 1a | Flat ground prototype, world plan, settlement plan, generation, streets, walls, citizens from the start | Walk through a capital and villages |
| 1b | Kingdoms, districts, map colours, reputation for each kingdom, hostility, guards, raids, crown | Join, anger or rule a kingdom |
| 1c | Resource lands, outposts, camps, links, refinery, public services | Run a supply economy |
| 1d | NPC king decisions, relations, annexation, revolt and exile | Play between active kingdoms |

## 11. Tests

- **Unit tests (simulation core):** the world plan is the same in all query orders; district borders at rivers, oceans and equal cost; layout rules (each entrance touches a street, no overlap, all pieces within 112 blocks, enough food); reputation states; annexation conditions; public services; links; refinery.
- **Game tests:** a generated settlement matches its plan; a raid starts and gives the crown; a hostile player is attacked; an exile is attacked by guards and not by civilians.
- **Measured:** chunk generation time with and without settlements; server tick time with 20 active kingdoms and one full capital near a player.
- **Manual:** the look of slopes, streets and walls, on at least 10 seeds.

## 12. Current code that changes

- `Crowning` makes one kingdom for each crowned village. It must change to the transfer of an existing kingdom.
- `Crowning.annex` adds one village to the kingdom of a player. The new annexation replaces it.
- `Reputation` moves from `Village` to `Kingdom`.
- `SeatInteraction.ruledBy` uses the first village only. It must use the settlement of the bell.
- `LegacyScan`, `LegacyBuildings` and the first part of `VillagerConversion` are removed.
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
