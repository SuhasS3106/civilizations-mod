# Civilizations mod: playable slice design

Status: draft for approval, 2026-12-06. The full picture is in the [vision document](2026-12-06-civilizations-vision.md).

## 1. Intent

The slice must prove the core loop of the mod from start to end. It must be fun and polished. The wider world comes after the slice.

The core loop is:
- earn the trust of a village;
- be crowned;
- pay for buildings;
- watch citizens clear the land and build them;
- manage food, money and approval;
- return from a far location and find the work complete.

The slice is also the base for all later layers: kingdoms, eras, factions, relocation, property value and material costs. The slice does not include these layers. But its data and architecture must have clear space for them (section 9).

**Success criteria.** In a new or existing single-player world, in approximately 20 minutes, a player can do these steps:
1. find a vanilla village and earn its reputation;
2. be crowned;
3. place a town hall and watch it get cleared and built;
4. pay for a house and a field, and set job targets;
5. walk 1,000+ blocks away, return, and find that construction progressed exactly as the numbers showed;
6. upgrade the town hall to level 2 and see the build radius increase.

For tests, `/civ` commands can make each step go faster.

## 2. Goals, non-goals, anti-goals

### Goals
- Reputation and crowning on vanilla villages.
- Citizens (our own entity, vanilla appearance) with jobs, job targets and manual override.
- A treasury with daily taxes, a coronation grant, coin deposit and withdrawal, and emerald exchange.
- Construction from structure templates. The stages are: placement preview → clearing (footprint plus buffer) → levelling → building one block at a time.
- The town hall has a maximum of level 2.
- Every new building connects to the road network of the village. The player can only place a template where its entrance touches the existing network.
- Demolition with real penalties.
- Food, beds, population growth and approval, with consequences.
- A village centre and a build radius.
- The far simulation: villages operate as numbers when a player is near and when no player is near.
- The royal screen (owo-ui), and a key to open it. The player can change this key.
- `/civ` debug commands.

### Non-goals (not in the slice)
- Changes to world generation: rivers, ore deposits, better or larger villages.
- Eras after medieval, mines, water wheels, trains, docks.
- Multiplayer functions: factions, votes, more than one king.
- Ruling more than one village.
- Relocation, and villages that plan their own growth.
- Real material supply chains. Costs are money only.
- Starvation, losing the crown, revolts.
- The world map screen, property value calculation, the surveyor tool.
- A custom appearance for citizens.
- A full guided tutorial. The slice has hint pop-ups only.

### Anti-goals (these are failures, also if they operate technically)
- **Blocks popping in while the player watches.** When a player is near, a citizen must visibly place each block (section 5.4).
- **Lag spikes** when the chunks of a village load and the village does the work that it missed.
- **A UI that looks like a placeholder.**
- **A pay-to-wait feel with timers.** Progress comes from labour, never from countdowns.
- **Exploits:** demolition and clearing must never become an infinite source of items or money.
- **Near and far disagreeing.** What the player finds on return must match what the player would have seen by staying.

## 3. Constraints

- **Platform:** Fabric, Minecraft 26.2, Java 25, Mojang mappings. (Yarn is not available since 26.1.)
  - All rendering must go through Blaze3D. Never use raw OpenGL, because 26.2 added a Vulkan backend.
  - Change to 26.3 or later when owo-lib supports it. In 26.3, the input layer changed to SDL. Thus, keep the code for raw input constants in a separate location.
- **Dependencies:** Fabric API and owo-lib only.
- **Single player only.** But all game logic operates on the logical server. Thus, a later multiplayer layer does not need a rewrite.
- **Vanilla villages,** in new worlds and in existing worlds.
- **Balance numbers** are in configuration and data files, not in code.
- **The local tools are in the repository:**
  - Java 25 is in `.tools/jdk-25.0.5.1+2`. The system Java is version 21.
  - A test server with Fabric API and owo-lib is in `test-server/`.

## 4. Approaches considered

The question is: how do the near world (citizens do physical work) and the far world (numbers) connect?

| | Approach | Trade-off |
|---|---|---|
| **A** | **Numbers first, citizens act it out.** The village simulation always operates, near or far. Near citizens do what the simulation decides. | Near and far cannot be different. Fast-forward is easy and saves are small. Near citizens can look scripted. Pathing and animation hide this. |
| B | Citizens decide when near. A separate model makes an estimate when far. | Near citizens look the most alive. But two systems must stay synchronized, and errors occur at each load and unload boundary. Fast-forward is difficult. |
| C | Hybrid: the economy is always numbers. Construction is physical when near. | Construction looks the most real. But the most complex system still has two code paths. |

**Selected: A.** It is the only approach that guarantees "come back and the work is done" matches reality. It also makes all debug commands easy. The liveliness of approach B can be added later as personality and idle behaviour. That behaviour must never change outcomes.

## 5. Architecture

### 5.1 Layers

```
┌───────────────────────────── client ─────────────────────────────┐
│ UI (owo-ui screens, theme per era) · placement preview · keybind │
│ hint toasts · citizen renderer (vanilla villager model)          │
└──────────────▲──────────────────────────────┬────────────────────┘
               │ S2C snapshots / deltas       │ C2S action requests
┌──────────────┴──────────────────────────────▼──── server ────────┐
│ Network layer: payloads, validation, permission checks           │
├──────────────────────────────────────────────────────────────────┤
│ Minecraft adapters ("the world side")                            │
│  · village discovery (bells, vanilla village structure pieces)   │
│  · reputation event listeners                                    │
│  · citizen entities (actors)                                     │
│  · world executor: applies sim decisions as block changes        │
│  · persistence (SavedData + codecs) · /civ commands · config     │
├──────────────────────────────────────────────────────────────────┤
│ Simulation core: plain Java, no Minecraft classes                │
│  Kingdom · Village · Citizen records · Treasury · Approval       │
│  Food · Jobs · ConstructionJob · Building · Cost · Rules/config  │
│  deterministic step(world-time delta) → emits Decisions          │
└──────────────────────────────────────────────────────────────────┘
```

**Key rule:** the simulation core must have no Minecraft imports.
- Its inputs are: the time that passed, events (for example "player traded"), and block-list templates.
- Its outputs are: state changes and decisions (for example "construction job 7: blocks 30–37 are due").

Because of this rule, plain JUnit can test the core. The core is deterministic, and fast-forward is fast. The code that connects to Minecraft is a thin adapter layer around the core.

### 5.2 Data model (simulation core)

```
CivWorldState
 ├─ kingdoms: Kingdom[]
 │   ├─ id, rulers: PlayerRef[]        (one in slice; list for factions)
 │   ├─ governance: GovernancePolicy   (Monarchy in slice; Voting later)
 │   ├─ era: EraId                     (MEDIEVAL in slice; drives UI theme)
 │   └─ villageIds[]
 ├─ villages: Village[]
 │   ├─ id, name, status (UNCLAIMED | RULED)
 │   ├─ centre: BlockPos-like value    (bell → town hall)
 │   ├─ buildRadius (from town hall level)
 │   ├─ reputation: Map<PlayerRef, Rep>  (pre-crown; becomes approval after)
 │   ├─ approval: Approval (value 0–100 + factor list)
 │   ├─ treasury: long coins, taxRate
 │   ├─ food: stock, production/day, consumption/day
 │   ├─ stockpile: Map<ItemKey, count>  (cleared/demolished materials)
 │   ├─ citizens: Citizen[]  (id, name, job, jobOverride?, home building, entity UUID?, mood)
 │   ├─ jobTargets: Map<Job, int>
 │   ├─ buildings: Building[]  (id, definitionId, level, origin, rotation, footprint, legacy?)
 │   ├─ constructionQueue: ConstructionJob[]
 │   └─ chronicle: recent events (for the Overview screen)
 └─ schemaVersion
```

- **Building = definition + level + position + rotation.** A building never stores a copy of each block. Because of this, relocation (a new construction from the template at a different location) and upgrades are possible later.
- **Legacy buildings:** at the crowning, the vanilla village houses and farms are registered as buildings with `legacy = true`.
  - Their footprint comes from the bounding boxes of the vanilla village structure pieces.
  - Their beds and job blocks are counted.
  - They are part of the calculations for beds, food, overlap checks and demolition.
  - The player cannot upgrade them.
- **Road network:** the road network of a village is the set of path blocks that connect to the village centre.
  - At the crowning, the network starts with the paths of the vanilla village that connect to the bell.
  - The player can extend the network. The player places path blocks by hand.
  - A path block counts only if it connects to the centre through other path blocks. An isolated patch does not count. For example, 3 paved grass blocks next to a template are not part of the network.
  - The configuration sets which blocks count as path blocks (for example dirt path, gravel and cobblestone).
  - The network is calculated from the world by a flood fill from the centre. The result is cached and updates when path blocks change.
  - If the player breaks the network later, existing buildings continue to operate. The check applies only to new placements.
- **Reputation** is for each player in each village. Thus, later, more than one player can work for one village.

### 5.3 Building definitions and costs (data-driven)

Building definitions are datapack JSON files (`data/civilizations/civ_building/*.json`). Codecs load them. Thus, a new building does not need new code.

```json
{
  "id": "civilizations:town_hall",
  "category": "civic",
  "levels": [
    { "template": "civilizations:town_hall/level_1",
      "cost": [ { "type": "civilizations:coins", "amount": 60 } ],
      "requires": [],
      "effects": { "build_radius": 48, "seat_of_government": true } },
    { "template": "civilizations:town_hall/level_2",
      "cost": [ { "type": "civilizations:coins", "amount": 120 } ],
      "requires": [ { "type": "civilizations:building_count", "building": "civilizations:house", "min": 2 } ],
      "effects": { "build_radius": 64 } }
  ],
  "buffer": 3
}
```

- **Costs are a typed list** (codec dispatch on `type`).
  - The slice has the `coins` type only.
  - Later types, for example `item`, `labour` or `stockpile_item`, connect to the system with no changes to the code that uses it.
  - `requires` works the same way: `building_count` now, and `era` and other types later.
- **Effects** are typed values that the simulation reads: beds, food production, build radius, approval bonus, storage.
- **Slice catalogue:**
  - town hall (levels 1 and 2)
  - house (beds)
  - wheat field (food; it must be a maximum of N blocks from water, as in the existing irrigation idea)
  - warehouse (holds the stockpile)
- **Templates** are vanilla structure `.nbt` files (`data/civilizations/structure/...`). The builder makes simple first versions. Later, the author replaces them with better builds. A template change does not need code.
- **Template conventions:** each template uses standard blocks or data markers to identify these items:
  - its entrance;
  - its seat-of-government block (the ledger block of the town hall, for deposits);
  - its beds and job blocks.

### 5.4 Construction pipeline

```
Placed ─► Clearing ─► Levelling ─► Building ─► Done
```

1. **Placement (client → server).** The player selects a building in the Build section. The client shows a translucent ghost of the template.
   - Controls: a key turns the ghost. Other controls confirm and cancel.
   - Colours: green shows a valid position. Red shows an invalid position. A dashed outline shows the buffer.
   - A position is invalid when:
     - it is outside the build radius;
     - it overlaps a construction job;
     - the requirements are not satisfied;
     - the entrance of the template does not touch the road network of the village (section 5.2).
   - The ghost shows the entrance. It is green only when the entrance touches the road network.
   - An overlap with an existing building is permitted only after the player confirms a **demolition**. The demolition has its own penalties.
   - The server validates all items again and makes a `ConstructionJob`.
2. **Planning.** The server changes the job into an ordered list of **work items**:
   - Clearing: remove plants, trees and loose blocks in the footprint and the buffer.
   - Levelling: remove and add ground in the footprint until it is at the target height.
   - Building: place the template blocks from the bottom to the top. Place the supports before the attachments. For example, place torches, doors and beds after the walls.

   Each work item has a labour cost.

   Clearing and levelling never remove blocks of the road network. Thus, the entrance stays connected.
3. **Simulation.** At each step, a job gets labour from its builders (`builders × rate × approval modifier`). When labour accumulates, the work items become **due** in sequence. This is numbers only. It is the same near and far.
4. **World execution.**
   - **The chunk is loaded and a player is near:** the executor gives each due item to a builder citizen. The citizen walks to the item and swings or places. Then the block changes.
     - Sometimes the citizen cannot get to the item in a grace window (the citizen is stuck, or the path is blocked). Then the executor applies the item immediately. The result always agrees with the numbers. The citizen only makes the work visible.
     - The near case uses a short delay buffer. Thus, citizens visibly do the work, and the simulation stays the authority.
   - **The chunk is not loaded:** the due items wait in a queue. When the chunk loads, the executor applies the backlog in **budgeted batches per tick** (no lag spike).
     - If no player is near enough to see, the executor applies the backlog first.
     - If the builders are already visible, they do the backlog as fast "catch-up" work.
5. **Clearing output** goes to the village stockpile as item counts (plants, logs, dirt and other items).
   - In the slice, the player **cannot withdraw** items from the stockpile. The Treasury and Realm sections show the stockpile. In the economy layer, it becomes building material.
   - The warehouse increases the capacity of the stockpile. Items above the capacity are discarded.
   - Thus, clearing and demolition can never become a resource farm.
6. **Done.** The building is registered and its effects apply. A chronicle entry and a toast appear.

**Upgrades** are also construction jobs.
- The templates of all levels use the origin and rotation of level 1. A higher level can only make the footprint larger. It can never move the footprint.
- The planner compares level N with level N+1. It does these steps:
  - It clears and levels only the new area (plus the buffer).
  - It removes the blocks that level N+1 does not have.
  - It places the blocks that are new or different.
- Until the upgrade is Done, the building continues to operate with the effects of level N (seat of government, radius 48). After that, the effects of level N+1 apply.

**Player changes to sites and buildings.**
- A job is planned once, at placement.
- Sometimes the executor gets to a work item whose target block is already correct. Then it skips the item, with no labour cost.
- If the player changed a block on the site, the executor puts the block back as the plan shows.
- The effects of a finished building (beds, job slots, food) come from its definition and level. They do not come from the blocks that actually exist. In the slice, damage to your own building does not change the numbers. A later layer can add repair jobs.
- Blocks that the player breaks in the village never go into the stockpile.

**Demolition** is a different job type.
- Its work items remove the blocks of the building from the top to the bottom.
- It costs coins (at the start), labour (builder time) and approval (an immediate decrease).
- It returns only a part of the blocks to the stockpile. This part is configurable. The default is 25%.
- The residents get a new home, or they become homeless. This has an effect on approval.
- No other path changes blocks into resources. Thus, no loops are possible.

### 5.5 Daily and continuous simulation

- **Continuous (each simulation step, approximately once per second of game time):** construction labour, and approval moving toward its target.
- **Daily (at dawn of each Minecraft day):**
  - Taxes for each citizen: `base × taxRate × (employed ? employedMultiplier : 1) × propertyValue()`. In the slice, `propertyValue()` returns 1.0. It is the hook for later.
  - Wages and upkeep.
  - Food production (farmers × fields) minus consumption.
  - Population growth: a new citizen arrives if there are free beds and a food surplus.
  - Approval consequences: below 40, some citizens strike, and labour decreases. Below 20, one citizen leaves each day.
- **Job assignment:** citizens with no job automatically fill the job targets. Manual overrides stay.
- **Approval** is a target value, calculated from factors with weights from the configuration.
  - The factors are food, beds, employment, tax rate, and recent events (raid defended, demolition). The effect of events decreases over time.
  - The current value moves to the target value over time.
  - The factor list is kept for the Approval screen.
- **Food** is a number. A shortage decreases approval and stops growth. In the slice, no citizen dies of hunger.

**Time source:** the game time of the world.
- The simulation catches up when the game time advances, near or far.
- A closed world does not advance.
- When the player sleeps through the night, the daily step runs once for each day boundary that passes.
- `/civ sim advance <days>` moves the simulation forward directly.

### 5.6 Reputation and crowning

- **Village discovery:** a village record is created the first time a reputation event occurs in range of a bell. The bell becomes the village centre. At the crowning, the vanilla village structure pieces are scanned to register the legacy buildings.
- **Reputation events** (the amounts are in the configuration):
  - Gains: trading with a villager; repairing a damaged iron golem; killing a hostile mob on the surface in the village area. "On the surface" means at or near the surface heightmap, not in caves below.
  - Losses: hurting or killing villagers; killing golems; taking items from containers in the village area.
  - Decay: after a configurable number of days with no contact, reputation moves to neutral.
- **Defending a raid:** the player defends the village from a raid and gets Hero of the Village. Then the player is immediately eligible for the crown.
- **Crowning:** when eligible, the player uses the bell. A coronation screen asks for confirmation. Then these events occur:
  - The vanilla villagers in the village become citizens. Villagers with trade offers keep them and become citizens with the Trader job.
  - A kingdom is created with the player as ruler.
  - A coronation grant goes into the treasury.
  - The first milestone, "build the town hall", appears.

  Until the town hall exists, the bell is the seat of government for deposits and withdrawals. The town hall is intentionally cheap.
- **One crown for each player in the slice.** The player continues to get reputation with other villages.

### 5.7 Citizens (actors)

- **The citizen entity extends the vanilla `Villager`.** It replaces the brain (AI) of the villager with our own behaviours.
  - Thus, the vanilla threats and protections stay with no extra work. Raiders and zombies attack citizens. Zombies can change citizens into zombies. Iron golems defend citizens.
  - Raids still occur. They still count as "raid defended" for approval.
  - Vanilla trading, breeding and gossip are off for citizens. Growth comes from the simulation.
  - This is the easiest method, as the author requested.
- **Jobs in the slice:**

  | Job | Function |
  |---|---|
  | Builder | Gives construction labour |
  | Farmer | Food: farmers × fields |
  | Trader | Keeps the trades it had as a vanilla villager, adds a daily trade levy to the treasury, and counts as employed |
  | Idle | No job |

  When a trader changes to a different job, its record keeps its offers. If it becomes a trader again, the offers return.
- **Which villagers become citizens:** at the crowning, all villagers in the village area change into citizens.
  - Babies become children. They get no job until they are adults.
  - Nitwits become normal citizens. They can be builders or farmers, but not traders.
  - When a vanilla villager enters the territory later, it automatically becomes a citizen.
  - No vanilla villagers spawn or breed in a ruled village.
- Citizens are rendered with the vanilla villager model and textures. Each profession outfit shows a job. Later, a new appearance can replace it. Only the renderer must change.
- The citizen record in the simulation is the source of truth. The entity is the body of the record when the chunk is loaded.
  - If the entity is missing, it respawns at the home of the citizen or at the centre when the chunk loads.
  - If the entity dies, the record is marked dead.
- **Behaviour when near:**
  - Builders do the construction work items.
  - Farmers work in the fields. This is visual only. The simulation calculates the output.
  - Traders offer their kept trades.
  - All citizens sleep at night and run from hostile mobs, as villagers do.
- Names come from a list of medieval names.

### 5.8 Economy

- **Coin item:** `civilizations:crown`. The slice has one denomination only.
- **Deposit and withdrawal** occur at the seat-of-government block. Before the town hall, this is the bell. After the town hall, this is the ledger block of the town hall.
- **Emerald exchange** occurs at the same block, at a configurable rate.
- **The tax rate** is set in the Treasury section. It balances income against approval.

### 5.9 Client UI

- **owo-ui** screens use layouts in the owo XML format.
  - Screens never hard-code colours, textures or fonts. They read them from a set of theme tokens.
  - The slice has the **medieval theme**.
  - Later eras add themes. These themes keep the same layout and controls.
- **The royal screen** opens with a key that the player can change. It also opens when the ruler uses the ledger block of the town hall without crowns or emeralds in the hand and without sneaking. The default key is not chosen yet. It must not conflict with vanilla keys. The sections are:
  - **Realm:** a top-down map of the village. The map uses tile data from the server and map colours. It shows the buildings, the construction site, the build radius ring and the citizens. The section also shows the headline numbers, the current construction stage and the chronicle.
  - **Citizens:** job targets, a list of citizens with job and mood, and manual job override.
  - **Build:** catalogue (cost, requirements, effects) → placement mode; work queue; demolition.
  - **Treasury:** balance, daily account (taxes, wages, upkeep), recent income, tax rate, and hints for deposit and withdrawal.
  - **Approval:** the current value, the positive and negative factors, and the limits for strikes and emigration.
- **Before the crowning,** the same key opens a small screen. It shows your reputation in the nearest village and how to get more.
- **Other UI:**
  - the coronation screen;
  - the placement HUD: hints to turn, confirm and cancel, the cost, and the reason for validity;
  - hint toasts for the first steps.
- **The visual direction is not final.**
  - The current best concept is the "medieval scroll": rollers, torn parchment, ribbon bookmarks, wax-seal buttons and a hand-inked map.
  - The author must approve the appearance before the polish work.
  - Functions and layout come first. They use the theme system, so the appearance can change freely.
- **Synchronization:** when the screen opens, the server sends a snapshot of the village. While the screen is open, the server sends deltas. Each client action is a request. The server validates each request.

### 5.10 Persistence and config

- `SavedData` on the overworld holds `CivWorldState`. Codecs serialise it. It has a `schemaVersion` for future migrations.
- **owo-config** holds the balance numbers:
  - reputation amounts and limit, decay;
  - tax base, employed multiplier, wages;
  - food rates, growth rules;
  - approval weights and limits;
  - demolition refund fraction, emerald rate;
  - labour rates, catch-up batch budget.
- **Building definitions** are datapack JSON files (section 5.3).

### 5.11 Debug commands

All commands are under `/civ`, with permission level 2:

| Command | Effect |
|---|---|
| `rep set <village> <value>` / `rep add` | Sets or changes your reputation |
| `crown [village]` | Gives you the crown immediately |
| `treasury add <amount>` | Adds coins to the treasury |
| `sim advance <days\|ticks>` | Moves the village simulation forward |
| `sim pause` / `sim resume` | Stops or starts the simulation time |
| `build finish [job]` | Completes a construction job immediately |
| `build speed <multiplier>` | Multiplies the builder labour |
| `citizen spawn [job]` | Adds a citizen |
| `approval set <value>` | Sets the approval value |
| `debug village` | Shows or hides an overlay for the settlement that the player is in, with the village bounds, buffer zones, job states and live numbers |

## 6. Testing

- **Simulation core:** plain JUnit unit tests for:
  - taxes, food, growth, approval factors
  - job assignment with overrides
  - construction labour → due work items
  - demolition refunds (make sure that no positive loop occurs)
  - determinism: the same inputs give the same state
  - fast-forward equivalence: advancing 3 days in one step equals 3 single days
- **Integration:** Fabric game tests for:
  - placement validation
  - clearing and levelling a small site
  - backlog catch-up on chunk load, in the budget for each tick
  - converting villagers into citizens at the crowning
- **Manual:** the 20-minute success path in section 1. Use `/civ` commands to go faster.

## 7. Decisions made in conversation (by the author)

- Fabric.
- owo-lib.
- Standalone (no Create).
- The playable slice first.
- A public release later, but built for the author first.
- Single player for the slice.
- Reputation from trade, golem repair and surface mob kills. An immediate crown for defending a raid.
- Treasury plus coins, so a town hall exists.
- Rule from anywhere with a key.
- Citizens replace villagers (the easiest method). Vanilla appearance in the slice.
- Money-only costs, with a design that can extend to other cost types.
- The UI changes its appearance by era, but never its function. Medieval first.
- The town hall is the first milestone, and it is cheap.
- Building levels. Eras come later, based on the average level plus key buildings.
- Clearing plus a buffer before each site.
- Every building connects to a road. A template must be placed where it already touches the existing road network. No path is made for it. The player can extend the network, but an extension must connect to the network of the village. Paved paths in the medieval era, paved roads in the industrial era.
- Demolition costs money, labour and approval. It refunds only a part.
- Job targets with override.
- Increasing problems at low approval. No losing the crown in the slice.
- One village.
- Village centre plus build radius.
- Relocation later. Its speed depends on travel and resources. For each relocation, the player selects what happens to the old site.
- Approach A for the simulation.

## 8. Decisions made by the builder (shown here so the author can examine them)

- The simulation core is plain Java with no Minecraft imports.
- Legacy registration of vanilla buildings at the crowning.
- Building definitions are datapack JSON, with typed cost and requirement lists.
- A grace window and a delay buffer, so citizens never contradict the simulation.
- Budgeted catch-up on chunk load.
- The default demolition refund is 25%. It is configurable.
- Approval limits are 40 (strike) and 20 (emigration).
- The build radius is 48 → 64 by town hall level.
- The bell is the seat of government until the town hall exists.
- The coin name is `civilizations:crown`.
- A list of medieval names for citizens.
- Upgrades:
  - the templates use the same origin;
  - the footprint can only get larger;
  - the work is a comparison of levels;
  - the building continues to operate until the upgrade is done.
- Jobs are planned once. Blocks that are already correct are skipped. that are already correct. Building effects come from the definition, not from the blocks that exist.
- The citizen entity extends `Villager` with our own AI. Vanilla raids, zombies and golems stay.
- Road network: path blocks connected to the centre by a flood fill; the path block list is in the configuration; the check is only at placement; clearing and levelling never remove road blocks.
- Jobs: Builder, Farmer, Trader (trade levy, keeps its offers), Idle. Rules for babies, nitwits and villagers that arrive later.
- In the slice, the player cannot withdraw from the stockpile. The warehouse increases the capacity. Items above the capacity are discarded.

## 9. Space for later layers

| Later feature | What the slice gives |
|---|---|
| Factions and votes | `Kingdom.rulers` list and `GovernancePolicy` interface |
| More than one village | kingdom → villages |
| Eras and era UI | `Kingdom.era` and the theme token system |
| Material and labour costs | typed cost list; village stockpile |
| Property value | `propertyValue()` hook in the tax formula |
| Relocation | buildings stored as definition + level + origin + rotation; a centre that can move |
| Village self-growth | placement validation that an AI planner can use |
| Station towns (towns that form around far railway stations) | kingdom → villages; placement validation that an AI planner can use |
| World map | village records with centres, radii and building footprints |
| Custom citizen appearance | a change to the renderer only |
| Paved roads in the industrial era | the road network and the path block list in the configuration; a later era adds road blocks and an upgrade job |

## 10. Decisions for the builder

- The exact numbers (start values in the configuration).
- The class and package layout in the architecture above.
- The details of pathfinding and animation.
- How the ghost preview renders.
- The map tile format.
- The default list of path blocks for the medieval era.
- The default key.
- The first versions of the template builds.
- The game test setup.
- The Gradle project setup (Fabric Loom with a Java 25 toolchain, which points to `.tools` or to Gradle toolchains).

## 11. Open items before or during the build

- The Java package name, for example `io.github.<github-name>.civilizations`.
- The final visual direction of the UI (the scroll concept is the current best concept).
