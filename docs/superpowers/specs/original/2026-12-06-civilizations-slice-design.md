# Civilizations mod: playable slice design

Status: draft for approval, 2026-12-06. The big picture is in the [vision doc](2026-12-06-civilizations-vision.md).

## 1. Intent

Prove the core loop of the mod end to end, in a form that is fun and polished, before building any of the wider world: earn a village's trust, be crowned, fund buildings, watch citizens clear land and build them, manage food, money and approval, and find the work finished when you come back from far away.

The slice is also the foundation every later layer plugs into: kingdoms, eras, factions, relocation, property value, material costs. Those are not built now, but the slice's data and architecture must leave clean room for them (section 9).

**Success looks like this.** In a fresh or existing single-player world, in about 20 minutes, a player can:
1. find a vanilla village and earn its reputation;
2. be crowned;
3. place a town hall and watch it get cleared and built;
4. fund a house and a field, and set job targets;
5. walk 1,000+ blocks away and come back to find construction progressed exactly as the numbers said;
6. upgrade the town hall to level 2 and see the build radius grow.

Every step can also be fast-forwarded with `/civ` commands for testing.

## 2. Goals, non-goals, anti-goals

### Goals
- Reputation and crowning on vanilla villages.
- Citizens (our own entity, vanilla look) with jobs, job targets and manual override.
- A treasury with daily taxes, a coronation grant, coin deposit and withdraw, and emerald exchange.
- Construction from structure templates: placement preview → clearing (footprint plus buffer) → levelling → block-by-block building. The town hall goes up to level 2.
- Demolition with real penalties.
- Food, beds, population growth and approval, with consequences.
- A village centre and a build radius.
- The far-away simulation: villages run as numbers whether anyone is near or not.
- The royal screen (owo-ui) and a rebindable key to open it.
- `/civ` debug commands.

### Non-goals (not in the slice)
- World generation changes: rivers, ore deposits, improved or larger villages.
- Eras beyond medieval, mines, water wheels, trains, docks.
- Multiplayer features: factions, voting, more than one king.
- Ruling more than one village.
- Relocation, and villages planning their own growth.
- Real material supply chains. Costs are money only.
- Starvation, losing the crown, revolts.
- The world map screen, property value calculation, the surveyor tool.
- A custom citizen look.
- A full guided tutorial. The slice has hint pop-ups only.

### Anti-goals (a failure even if it technically works)
- **Blocks popping in while the player watches.** When a player is near, every block must be visibly placed by a citizen (section 5.4).
- **Lag spikes** when a village's chunks load and catch up on missed work.
- **Placeholder-looking UI.**
- **Timer-gated, pay-to-wait feel.** Progress comes from labour, never countdowns.
- **Exploits:** demolition or clearing must never become an infinite item or money source.
- **Near and far disagreeing.** What you find on return must match what you would have seen had you stayed.

## 3. Constraints

- **Platform:** Fabric, Minecraft 26.2, Java 25, Mojang mappings (no Yarn since 26.1).
  - Rendering goes through Blaze3D, never raw OpenGL (26.2 added a Vulkan backend).
  - Move up to 26.3 or later when owo-lib supports it. The 26.3 input layer moved to SDL, so keep raw input-constant handling isolated.
- **Dependencies:** Fabric API and owo-lib only.
- **Single player only,** but all game logic runs on the logical server, so a later multiplayer layer needs no rewrite.
- **Vanilla villages** in both new and existing worlds.
- **Balance numbers** live in config and data files, not code.
- **Local tooling is in the repo:**
  - Java 25 in `.tools/jdk-25.0.5.1+2`. The system Java is 21.
  - A test server in `test-server/` with Fabric API and owo-lib.

## 4. Approaches considered

How the near (citizens physically working) and far (numbers) worlds relate:

| | Approach | Trade-off |
|---|---|---|
| **A** | **Numbers first, citizens act it out.** The village simulation always runs, near or far. Nearby citizens perform what it decides. | Near and far can't disagree. Fast-forwarding is trivial and saves are small. Citizens can feel scripted up close, which pathing and animation hide. |
| B | Citizens decide when near; a separate model estimates when far. | Most "alive" up close, but two systems to keep in sync, with bugs at every load and unload boundary. Fast-forward is messy. |
| C | Hybrid: economy always numbers, construction physical when near. | Construction looks most real, but there are still two code paths for the most complex system. |

**Chosen: A.** It's the only approach that guarantees "come back and it's done" matches reality, and it makes every debug command easy. B's extra liveliness can be layered on later as personality and idle behaviour that never changes outcomes.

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

**Key rule:** the simulation core has no Minecraft imports. It takes inputs (time passed, events such as "player traded", block-list templates) and produces state changes and decisions (such as "construction job 7: blocks 30–37 are due"). That makes it unit-testable with plain JUnit, deterministic, and fast to fast-forward. Minecraft-facing code is a thin adapter layer around it.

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

- **Building = definition + level + position + rotation.** It never stores a block-by-block copy. This is what makes relocation (rebuild elsewhere from template) and upgrades possible later.
- **Legacy buildings:** at crowning, vanilla village houses and farms are registered as buildings with `legacy = true`. Their footprint comes from the vanilla village structure pieces' bounding boxes, and their beds and job blocks are counted. They take part in beds, food, overlap checks and demolition, but can't be upgraded.
- **Reputation** is per player per village, so several players can work for one village later.

### 5.3 Building definitions and costs (data-driven)

Building definitions are datapack JSON (`data/civilizations/civ_building/*.json`), loaded with codecs so new buildings need no code:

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

- **Costs are a typed list** (codec dispatch on `type`). The slice implements `coins`. Later types such as `item`, `labour` or `stockpile_item` plug in without changing any caller. The same goes for `requires` (`building_count`, later `era`, and so on).
- **Effects** are typed values the simulation reads: beds, food production, build radius, approval bonus, storage.
- **Slice catalogue:**
  - town hall (levels 1 and 2)
  - house (beds)
  - wheat field (food; must be within N blocks of water, using the existing irrigation idea)
  - storehouse (holds the stockpile)
- **Templates** are vanilla structure `.nbt` files (`data/civilizations/structure/...`). The builder makes simple first versions, which the author replaces with nicer builds later. Swapping templates needs no code.
- **Template conventions:** each template marks its entrance, its seat-of-government block (the town hall's ledger block, used for deposits), beds and job blocks with standard blocks or data markers.

### 5.4 Construction pipeline

```
Placed ─► Clearing ─► Levelling ─► Building ─► Done
```

1. **Placement (client → server).** The player picks a building in the Build section, and the client shows a translucent ghost of the template.
   - Controls: rotate with a key, confirm, cancel.
   - Colours: green means valid, red means invalid, and a dashed outline shows the buffer.
   - Invalid when: outside the build radius, overlapping a construction job, or requirements not met.
   - Overlapping an existing building is allowed only after confirming a **demolish**, which carries its own penalties.
   - The server re-validates everything and creates a `ConstructionJob`.
2. **Planning.** The server turns the job into an ordered list of **work items**:
   - Clearing: remove plants, trees and loose blocks in the footprint plus buffer.
   - Levelling: cut and fill the footprint to the target height.
   - Building: place template blocks bottom to top, with supports before attachments (torches, doors, beds after walls).

   Each work item has a labour cost.
3. **Simulation.** Each step, a job gains labour from the builders assigned to it (`builders × rate × approval modifier`). Work items become **due** in order as labour accumulates. This is pure numbers and identical near or far.
4. **World execution.**
   - **Chunk loaded and a player near:** each due item is handed to a builder citizen, who walks to it and swings or places, and then the block changes.
     - If the actor can't get there within a grace window (stuck, path blocked), the item is applied anyway. Outcome always follows the numbers; the actor only adds visibility.
     - The near case uses a short lag-behind buffer, so actors visibly do the work while the sim stays the authority.
   - **Chunk not loaded:** due items queue up. When the chunk loads, the executor applies the backlog in **budgeted batches per tick** (no lag spike). It does so before a player is close enough to see, or as fast "catch-up" work by the builders if they are already in view.
5. **Clearing output** goes to the village stockpile as item counts (plants, logs, dirt and so on).
   - The player **cannot withdraw** from the stockpile in the slice. It's shown in the Treasury and Realm sections and becomes building material in the economy layer.
   - The storehouse raises the stockpile's capacity. Overflow beyond capacity is discarded.
   - This keeps clearing and demolition from ever becoming a resource farm.
6. **Done.** The building is registered, its effects apply, and a chronicle entry and a toast appear.

**Upgrades** are construction jobs too.
- Every level's template shares the level-1 origin and rotation. A higher level may only grow the footprint, never move it.
- The planner diffs level N against level N+1. It clears and levels only the newly covered area (plus buffer), removes blocks that level N+1 no longer has, and places blocks that are new or different.
- The building keeps working at level N's effects (seat of government, radius 48) until the upgrade is Done. Then level N+1's effects apply.

**Player edits to sites and buildings.**
- A job is planned once, at placement. When the executor reaches a work item whose target block is already correct, it skips it at no labour cost. If the player changed a block on the site, the executor puts it back to the plan.
- A finished building's effects (beds, job slots, food) come from its definition and level, not from the blocks actually standing. Damaging your own building changes nothing in the numbers in the slice. A later layer may add repair jobs.
- Blocks the player breaks inside the village are never credited to the stockpile.

**Demolition** is its own job type: work items remove the building's blocks top to bottom. It costs coins (up front), labour (builder time) and approval (an immediate hit). It returns only a fraction of the blocks (configurable, default 25%) to the stockpile. Residents are rehoused, or become homeless, which affects approval. No other path converts blocks to resources, so there are no loops.

### 5.5 Daily and continuous simulation

- **Continuous (every sim step, about once per second of game time):** construction labour, and approval drifting toward its target.
- **Daily (at dawn of each Minecraft day):**
  - Taxes: per citizen `base × taxRate × (employed ? employedMultiplier : 1) × propertyValue()`. `propertyValue()` returns 1.0 in the slice; it's the hook for later.
  - Wages and upkeep.
  - Food production (farmers × fields) minus consumption.
  - Population growth: a new citizen arrives if there are free beds and a food surplus.
  - Approval consequences: below 40, some citizens strike, reducing labour. Below 20, one citizen per day leaves.
- **Job assignment:** unassigned citizens fill job targets automatically. Manual overrides stick.
- **Approval** is a target value computed from factors with weights from config: food, beds, employment, tax rate, recent events (raid defended, demolition) with decay. The current value moves toward the target over time. The factor list is kept for the Approval screen.
- **Food** is a number. A shortage lowers approval and stops growth. Nobody starves in the slice.

**Time source:** the world's game time. The sim catches up whenever game time advances, near or far. A closed world doesn't advance. Sleeping through the night advances the daily step once per day boundary crossed. `/civ sim advance <days>` runs the sim forward directly.

### 5.6 Reputation and crowning

- **Village discovery:** a village record is created lazily the first time a reputation event happens within range of a bell. The bell becomes the village centre. On crowning, vanilla village structure pieces are scanned to register legacy buildings.
- **Reputation events** (amounts in config):
  - Gains: trading with a villager, repairing a damaged iron golem, killing a hostile mob inside the village area while it is on the surface (at or near the surface heightmap, not in caves below).
  - Losses: hurting or killing villagers, killing golems, taking items from containers inside the village area.
  - Decay: reputation drifts toward neutral after a configurable number of days without contact.
- **Defending a raid** (receiving Hero of the Village from that village's raid) makes the player instantly eligible for the crown.
- **Crowning:** when eligible, the player uses the bell. A coronation screen confirms, and then:
  - vanilla villagers within the village become citizens, keeping trader offers as Trader-job citizens;
  - a kingdom is created with the player as ruler;
  - a coronation grant goes into the treasury;
  - the first milestone, "build the town hall", is shown.

  Until the town hall exists, the bell acts as the seat of government for deposits and withdrawals. The town hall is deliberately cheap.
- **One crown per player in the slice.** Reputation with other villages still accrues.

### 5.7 Citizens (actors)

- **The citizen entity extends vanilla `Villager`** and replaces its brain (AI) with our own behaviours. That keeps vanilla threats and protections for free: raiders and zombies target citizens, zombies can convert them, and iron golems defend them. Raids still happen and still count as "raid defended" for approval. Vanilla trading, breeding and gossip are turned off for citizens; growth comes from the sim. This is the easiest route the author asked for.
- **Jobs in the slice:**

  | Job | What it does |
  |---|---|
  | Builder | Supplies construction labour |
  | Farmer | Food: farmers × fields |
  | Trader | Keeps the trades it had as a vanilla villager, adds a daily trade levy to the treasury, and counts as employed |
  | Idle | No job |

  A trader moved to another job keeps its offers stored in its record, and they return if it becomes a trader again.
- **Who becomes a citizen:** at crowning, every villager within the village area converts.
  - Babies convert as children and get no job until they grow up.
  - Nitwits convert as normal citizens who can be builders or farmers, but not traders.
  - A vanilla villager that later enters the territory converts automatically.
  - No vanilla villagers spawn or breed inside a ruled village.
- Rendered with the vanilla villager model and textures. Profession outfits map to jobs. A new look can be swapped in later at the renderer only.
- The citizen record in the sim is the source of truth. The entity is its body when loaded.
  - If the entity is missing, it's respawned at the citizen's home or the centre when the chunk loads.
  - If the entity dies, the record is marked dead.
- **Behaviour when near:**
  - Builders perform construction work items.
  - Farmers tend fields. This is visual; output is from the sim.
  - Traders offer their kept trades.
  - Everyone sleeps at night and flees hostile mobs, as villagers do.
- Names are generated from a medieval name list.

### 5.8 Economy

- **Coin item:** `civilizations:crown`, one denomination in the slice.
- **Deposit and withdraw** happen at the seat-of-government block (the bell before the town hall, the town hall's ledger block after).
- **Emerald exchange** happens at the same block, at a configurable rate.
- **The tax rate** is set in the Treasury section and trades income against approval.

### 5.9 Client UI

- **owo-ui** screens with layouts in owo's XML. Screens never hard-code colours, textures or fonts; they read from a theme token set. The slice ships the **medieval theme**. Later eras add themes that keep the same layout and controls.
- **The royal screen** opens with a rebindable key (default to be chosen to avoid vanilla conflicts). Sections:
  - **Realm:** a top-down village map built from server-sent tile data using map colours, with buildings, the construction site, the build radius ring and citizens. Headline numbers, current construction stage, chronicle.
  - **Citizens:** job targets, a citizen list with job and mood, and manual job override.
  - **Build:** catalogue (cost, requirements, effects) → placement mode; work queue; demolish.
  - **Treasury:** balance, daily account (taxes, wages, upkeep), recent income, tax rate, deposit and withdraw hints.
  - **Approval:** current value, factors for and against, and the strike and emigration thresholds.
- **Before crowning,** the same key opens a small screen with your reputation in the nearest village and how to earn more.
- **Other UI:** the coronation screen, the placement HUD (rotate, confirm and cancel hints, cost, validity reason), and hint toasts for the first steps.
- **Visual direction is not yet final.** The current lead is the "medieval scroll" concept: rollers, torn parchment, ribbon bookmarks, wax-seal buttons, a hand-inked map. The author must approve the look before the polish pass. Functionality and layout come first, built on the theme system so the look can change freely.
- **Syncing:** the server sends a village snapshot when the screen opens and deltas while it is open. Every client action is a request the server validates.

### 5.10 Persistence and config

- `SavedData` on the overworld holds `CivWorldState`, serialised with codecs, with `schemaVersion` for future migrations.
- **owo-config** holds balance numbers: reputation amounts and threshold, decay, tax base, employed multiplier, wages, food rates, growth rules, approval weights and thresholds, demolition refund fraction, emerald rate, labour rates, catch-up batch budget.
- **Building definitions** are datapack JSON (section 5.3).

### 5.11 Debug commands

All under `/civ`, permission level 2:

| Command | Effect |
|---|---|
| `rep set <village> <value>` / `rep add` | Set or adjust your reputation |
| `crown [village]` | Crown yourself instantly |
| `treasury add <amount>` | Add coins to the treasury |
| `sim advance <days\|ticks>` | Run the village simulation forward |
| `sim pause` / `sim resume` | Freeze or unfreeze simulation time |
| `build finish [job]` | Complete a construction job instantly |
| `build speed <multiplier>` | Scale builder labour |
| `citizen spawn [job]` | Add a citizen |
| `approval set <value>` | Force approval |
| `debug village` | Toggle an overlay with village bounds, buffer zones, job states and live numbers |

## 6. Testing

- **Simulation core:** plain JUnit unit tests covering:
  - taxes, food, growth, approval factors
  - job assignment with overrides
  - construction labour → due work items
  - demolition refunds (assert no positive loop)
  - determinism: the same inputs give the same state
  - fast-forward equivalence: advancing 3 days in one go equals 3 single days
- **Integration:** Fabric game tests for:
  - placement validation
  - clearing and levelling a small site
  - backlog catch-up on chunk load within the per-tick budget
  - citizen conversion at crowning
- **Manual:** the 20-minute success path in section 1, using `/civ` commands for speed.

## 7. Decisions made in conversation (the author's)

Fabric; owo-lib; standalone (no Create); playable slice first; public release later but built for the author first; single player for the slice; reputation from trade, golem repair and surface mob kills, plus instant crown via raid defence; treasury plus coins, so a town hall exists; rule from anywhere with a key; citizens replace villagers (easiest route), vanilla look in the slice; money-only costs designed to extend to other cost types; UI changes look by era but never function, medieval first; town hall is the first, cheap milestone; building levels, with eras later based on average level plus key buildings; clearing plus buffer before every site; demolition costs money, labour and approval and refunds only a fraction; job targets with override; escalating trouble at low approval, no losing the crown in the slice; one village; village centre plus build radius; relocation later with speed tied to travel and resources, and a per-relocation choice for the old site; approach A for the simulation.

## 8. The builder's own calls (flagged so the author can check)

- Sim core in plain Java with no Minecraft imports.
- Legacy registration of vanilla buildings at crowning.
- Building definitions as datapack JSON with typed cost and requirement lists.
- Grace window and lag-behind buffer so actors never contradict the sim.
- Budgeted catch-up on chunk load.
- Demolition refund default of 25%, configurable.
- Approval thresholds 40 (strike) and 20 (emigration).
- Build radius 48 → 64 by town hall level.
- Bell acts as the seat of government until the town hall exists.
- `civilizations:crown` coin name.
- Medieval name list for citizens.
- Upgrades: templates share an origin, the footprint only grows, the work is a diff, and the building keeps working until done.
- Jobs are planned once; already-correct blocks are skipped; building effects come from the definition, not the blocks standing.
- The citizen entity extends `Villager` with our own AI, keeping vanilla raids, zombies and golems.
- Jobs: Builder, Farmer, Trader (trade levy, keeps its offers), Idle. Rules for babies, nitwits and latecomers.
- The stockpile can't be withdrawn in the slice; the storehouse raises capacity; overflow is discarded.

## 9. Room left for later layers

| Later feature | What the slice provides |
|---|---|
| Factions and voting | `Kingdom.rulers` list and `GovernancePolicy` interface |
| Several villages | kingdom → villages |
| Eras and era UI | `Kingdom.era` and the theme token system |
| Material and labour costs | typed cost list; village stockpile |
| Property value | `propertyValue()` hook in the tax formula |
| Relocation | buildings stored as definition + level + origin + rotation; movable centre |
| Village self-growth | placement validation usable by an AI planner |
| World map | village records with centres, radii and building footprints |
| Custom citizen look | renderer-only swap |

## 10. Left to the builder

Exact numbers (starting values in config); class and package layout within the architecture above; pathfinding and animation details; how the ghost preview renders; the map tile format; the default keybind; the first-pass template builds; game test setup; the Gradle project setup (Fabric Loom with Java 25 toolchain, pointing at `.tools` or Gradle toolchains).

## 11. Open items before or during the build

- Java package name (for example `io.github.<github-name>.civilizations`).
- Final UI visual direction (the scroll concept is the lead).
