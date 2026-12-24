# Civilizations mod: vision

Status: agreed in conversation on 2026-12-06.

This document gives the full picture across all layers. Each layer gets its own design document before the build starts. The first layer is [the playable slice](2026-12-06-civilizations-slice-design.md).

## The idea

Civilizations is a Minecraft mod for Java Edition, on Fabric. The player rules a civilization and does not build everything by hand. NPC citizens do the work: they farm, mine, clear land and forests, and build.

The player is the leader. The player:

- earns the trust of a village;
- is crowned king of the village;
- sets priorities and budgets;
- sees the society grow through the eras.

The eras start with medieval villages. They end with an industrial network of towns, connected by rail and by sea.

With one player, the player is king. With more than one player (a later layer), the players make competing factions. Each faction makes its decisions by a vote.

## Audience

The first user is the author. A public release on Modrinth and CurseForge comes later.

Each layer must be of a quality that is correct for a public release. Configuration, compatibility with many other mods, and licensing come nearer to the release.

## Pillars

1. **Rule, do not grind.** The player decides what to build and where. The citizens do the labour. A construction takes as long as its labour takes. It never uses a countdown timer.
2. **A living society.** Citizens have jobs, needs and opinions (approval). They work together. The player can see them build their town.
3. **The world matters.** Rivers, ore deposits, forests and coasts change where villages grow well and what they can do.
4. **Progress through eras.** The eras go from medieval to industrial and after. Each era unlocks buildings, better mining, trains and docks. The UI changes its appearance with the era. The UI layout and controls never change.
5. **The world keeps going.** A village that is far from all players keeps running as numbers (food, taxes, construction progress). Come back and the work is done.
6. **Finished, not placeholder.** The UI and the visuals are a primary goal.

## Systems across all layers

Each item shows when it occurs: **slice** (the first build) or **later**.

### Kingdom and villages

- The data structure is kingdom → villages → buildings and citizens. This structure exists from the start. (slice)
- The player earns the crown of a village in one of two ways. (slice)
  - Through reputation: trading, repairing iron golems, and killing mobs on the surface in the village area.
  - Immediately, by defending a raid (Hero of the Village).
- Commissions: villagers post tasks. Each completed task increases reputation. (later)
- The player rules more than one village. (later)
- Each village has a village centre: first the bell, then the town hall. Each village also has a build radius. The build radius increases with the level of the town hall. (slice)
- **Relocation:** the player moves a village, for example nearer to a river. (later; the slice data model must permit it)
  - A relocation is expensive and deliberate.
  - Its speed depends on the travel capability of the era (walking, carts, rail) and on the necessary resources.
  - For each relocation, the player selects what happens to the old site. Option 1: the citizens demolish the old site and build it again at the new site. This gives a partial refund of the resources used to build the buildings in the village, and the new construction costs money and labour. Option 2: the old site stays as a ruin.
- Villages grow by themselves when the economy grows. They plan new construction sites. (later; the slice uses placement by the player)

### Construction

- Buildings come from structure templates. Buildings have levels. An upgrade is a construction job. (slice)
- Each new site goes through three stages. (slice)
  1. Clearing. The cleared area includes a buffer around the footprint. The buffer prevents villages that are too crowded.
  2. Levelling.
  3. Building, one block at a time.
- **Every building must connect to a road.** (slice: medieval paths)
  - A building can only be placed where its entrance already touches the road network of the village. No path is made for it.
  - The player can extend the network with path blocks. An extension counts only if it connects to the village network. A few paved blocks next to a template do not count.
  - In the medieval era, roads are paved paths.
  - In the industrial era, they become paved roads. Existing paths are upgraded. (later)
- Demolition is punished. It costs money, labour and approval. It returns only a part of the materials. (slice)
- A cost is a list of requirements. Money is the first type. Materials, labour and other types come later, without changes to the system. (slice: money only)

### Economy

- The treasury is a number. A physical coin item also exists. The player deposits and withdraws coins at the town hall. The player can exchange emeralds for coins. (slice)
- Each citizen pays taxes each day. Employed citizens pay more. A tax-rate setting balances income against approval. (slice)
- **Property value** (later; the slice has the hook):
  - Each x/z position has a value, as in real estate.
  - The value depends on the distance to amenities, power, water, transport and other items.
  - The value is calculated on request, not stored.
  - A surveyor tool examines an area.
  - The world map shows an approximate heat map at low resolution.
  - Property value is an input to taxes.
- Real material supply chains: stockpiles, hauling, and materials as building costs. (later; the slice keeps a stockpile of cleared items)

### Citizens

- Citizens are our own entity. At the crowning, vanilla villagers change into citizens. In the slice, citizens have the vanilla appearance. A new appearance can replace it later. (slice)
- The player sets jobs by targets, for example "3 builders, 4 farmers". The player can also set the job of each citizen manually. (slice)
- Approval comes from food, beds, jobs, taxes and events. When approval is low, citizens first strike. Then they leave the village. Loss of the crown through a revolt comes later. (slice, without revolt)

### World generation (later)

- Rivers have a direction of flow to the ocean. Water wheels use that flow for power. The flow is a gentle current in the rivers of vanilla. The mod does not change the shape of rivers (decided 2026-12-24, see `docs/river-direction-research.md`).
- Ore deposits contain a large quantity of one ore only, for example an iron field or a tin field. This includes new ores (aluminium, tin, and others).
- Villages are larger and better. Their farm fields are large enough to feed the population.
- Village generation is tuned so that each house connects to a proper paved path.

### Industry and transport (later)

- Mines start small and inefficient. They become larger and more productive in each era.
- Water wheels.
- Trains, track blocks and stations.
  - The budget pays for a station.
  - The station becomes a construction site.
  - Citizens make the ground flat and build the station.
  - Rails connect villages and important locations: forests, mines and coasts.
- **Station towns.** A small specialised town forms automatically around a railway station in a far location. The type of town depends on what is near the station:
  - near a forest: a lumber town;
  - near a mine: a mining town.

  The player does not place these towns. They grow by themselves around the station. Their buildings also connect to roads. In the data model, a station town is a village in the kingdom.
- Docks, boats and sea trade.
  - Shipping towns that form around docks on the ocean or a river are a possible future step. For now, towns form only around railway stations.

### Eras (later)

- The era changes to the next era when two conditions are true:
  - the average building level gets to a target value;
  - specified key buildings exist.
- Each era can change the road style. For example, the industrial era changes paved paths into paved roads.
- The slice starts in the medieval era and stays in it. The era is still stored, so the UI theme can use it.

### Multiplayer (later)

- Factions: competing civilizations.
- In a faction, a vote replaces the single ruler.

### World map (later)

- The map shows all villages in your faction, faction borders, roads, rails and the property value heat map.
- JourneyMap integration is optional. JourneyMap has an overlay API. The mod has its own map screen for the core functions.

### Player tools

- A key opens the royal screen from anywhere. The player can change this key. (slice)
- `/civ` debug commands make all processes go faster. (slice)
- A short guided tutorial starts at the first crowning. (later; the slice has hint pop-ups)

## Technology decisions

- **Loader:** Fabric.
- **Minecraft:** 26.2 at this time, because owo-lib has no release for 26.3. Change to 26.3 when that release is available.
- **Java:** 25.
- **Dependencies:** Fabric API and owo-lib (UI, configuration, network helpers). No other gameplay mods. A model library, for example GeckoLib, can be added later for animated trains and water wheels.
- **All other systems are our own:** trains, tracks, water wheels and citizens. No dependency on Create.

## Build order

1. **The playable slice.** Refer to its design document.
2. After the slice, this is the proposed order. Confirm it at that time.
   1. Village growth and relocation.
   2. World generation (deposits, better villages, rivers).
   3. Economy depth (property value, supply chains).
   4. Eras and mines.
   5. Trains, stations and station towns.
   6. Factions, docks and sea trade, world map.

## Open questions (these do not block the slice)

- The realism of river flow (a gentle current, or real flowing water).
- The visual direction of the UI.
  - The current best concept is the "medieval scroll": wooden rollers, torn parchment, ribbon bookmarks for sections, wax-seal buttons and a hand-inked map.
  - This concept does not have approval at this time. Examine it again before the UI polish.
- The Java package name, for example `io.github.<github-name>.civilizations`. Also, do a check that no public mod has the same name.
