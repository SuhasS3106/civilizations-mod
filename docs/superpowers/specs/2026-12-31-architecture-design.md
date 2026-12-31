# Architecture of the full mod

Status: proposal, 2026-12-31. The author did not approve it yet.

This document answers one question: **if we start again today, and we know all the plans, how do we build the mod so that each rule exists in one place only?**

It was written from the design documents, plans, ADRs, reports and issue lists of the project, without the code. After that, its statements about the present code were compared with the code. Section 24 has the result, with numbers and places in the code. Section 19 shows what was not examined.

How to read it:

- Sections 1 to 5 give the idea, the laws and the map. Read these first.
- Section 6 is the table of owners. Use it each day.
- Sections 7 to 14 describe the modules.
- Sections 15 to 18 tell how to keep the code clean, how to add things, the build order and the future problems.
- Sections 20 and 24 are for the present code: the order of the moves, and the audit.
- The mark **[New]** shows a proposal that no older document contains. All other rules come from a specification or an ADR.

---

## 1. Intent

### 1.1 Why

The mod is a kingdom game with settlements, citizens, construction, economy, politics, railways, research, war in five eras, vehicles that a player drives, and a world that continues when nobody is near.

Each layer was designed after the layer before it. Thus each layer brought its own answer to the same questions: "is this chunk loaded?", "who can do this?", "how far is it?", "pay the price", "find a route", "make the entity follow the record". The audits found the result: the repetition is not in large blocks. It is in small helpers and in rules.

### 1.2 Goals

1. Each concept has one owner. A second copy fails the build.
2. A new building, unit, weapon, good, topic or strategy is a data file, not a code change.
3. A player, an NPC king, a command and a screen use the same path for the same action.
4. The result near a player and the result far from a player come from the same rules.
5. A person can change one module and read only that module and the interfaces to its left (section 5.2).
6. The mod stays in its time limits with 8 players and 240 soldiers in a battle.

### 1.3 Non-goals

- A general engine for other mods.
- A full entity-component framework.
- Support for Forge or NeoForge.
- A new design of the game rules. This document keeps the rules of the author.

### 1.4 Anti-goals (a failure, even if the game works)

- A "manager" or a hub class that knows everything.
- An interface with one implementation and no second one in sight.
- A shared helper that has a flag for each caller.
- A rule in this document that nothing checks.

---

## 2. Constraints

| Subject | Constraint |
|---|---|
| Platform | Fabric, Minecraft 26.2, Java 25, Mojang mappings |
| Dependencies | Fabric API and owo-lib only. Waystones is optional and is known by its block id only. |
| Rendering | Blaze3D and vanilla render types. No direct OpenGL. |
| Authority | The logical server decides. The client sends wishes. |
| World | The mod never loads or forces a chunk for its own work. |
| Code | No comments. Checkstyle and a ratchet check this. Decisions go to `docs/adr/`. |
| Texts | English, in `en_us.json` only. |
| Content | Sounds are CC0. Pictures for the publication are not made by AI. There are no atomic, chemical or biological weapons. |
| Next version | Minecraft 26.3 changes the input layer to SDL and moves parts of the world generation. |

---

## 3. Approaches

| | Approach | Good | Bad |
|---|---|---|---|
| A | **Technical layers.** `sim`, `world`, `network`, `client`. Each feature puts a piece into each layer. | Easy at the start. The core has no Minecraft types. | Nothing stops two features in the same layer from solving the same problem two times. The layer packages grow without a limit, and a hub class connects them. |
| B | **Feature slices.** `rail/`, `war/`, `village/`, each with its own rules, entities, packets and screens. | Each feature is easy to find. | Each slice makes its own claims, work queue, body code and search. This is the largest risk of duplication. |
| C | **Domains in the core, shared engines around them.** The rules are divided into domains with a strict order. The difficult common mechanisms (work, bodies, routes, orders, money, terrain) are engines that exist one time. A feature gives data and small adapters to the engines. | One place for each mechanism and for each rule. | The engines must be correct early. A wrong engine hurts all features. |

**Selected: C.** The project already has most of the engines, but in two or more copies. The risk of C is a wrong engine. Section 17 thus proves each engine with its two most different users before a third feature uses it.

---

## 4. The laws

Each law has a check. Section 15 lists the checks.

**About truth**

1. **The record is the truth. The body shows it.** An entity never owns a number that the save needs. There are two exceptions. While a player steers a craft, its motion comes from the body, and the record follows (ADR 0081). At a building site that a player watches, the labour waits for the builders (ADR 0062).
2. **Near is the truth for combat. Far predicts near.** If the two disagree, change the calibration and not the near battle (ADR 0070).
3. **`advance(n)` equals `n` times `advance(1)`.** The simulation is deterministic. Random numbers come from a key (seed, record id, step), not from a shared generator. The core never reads the clock of the computer. A limit of work is a number of steps, not a number of milliseconds.
4. **Calculate what you can calculate.** Do not save mood, knowledge, districts or approval factors. Save only facts.

**About the world**

5. **No chunk loads for the mod.** Work that needs a chunk waits for it.
6. **Unknown is an answer.** A question about terrain, territory or a plan gives `Ready`, `Pending` or `Failed`. No code changes "not ready yet" into "nobody" or "free" (ADR 0047).
7. **One class writes blocks.** All other code asks it.

**About rules**

8. **One path for each action.** The player, the king, the command and the test use the same order.
9. **The price that you see is the price that you pay.** The preview and the order use the same calculation.
10. **Nothing from nothing.** Goods, crowns and people move between accounts. The list of sources and sinks is closed.
11. **Kings do not cheat.** An NPC king uses the same orders, the same prices and only what it can see.
12. **Code compares capabilities, never names.** No code contains the name of a unit, weapon, building or era.

**About structure**

13. **Dependencies go in one direction.** A module on the right can use a module on the left (section 5.2).
14. **A module on the left tells, it does not call.** It reports a typed happening, and the module on the right reacts.
15. **A feature is complete when a player can reach it** in the live game, and a test proves this through the public path.

---

## 5. The map

### 5.1 The parts

```mermaid
flowchart TB
    subgraph data["Data and content"]
        D1["Definitions (JSON)"]
        D2["Templates, models, sounds"]
    end
    subgraph client["Client"]
        C1["Screens and HUD"]
        C2["Renderers and sound"]
        C3["Input and prediction"]
    end
    subgraph server["Server adapters (Minecraft types)"]
        S1["Wishes and views (network)"]
        S2["Bodies"]
        S3["Block writer"]
        S4["Nearness and ground"]
        S5["World generation"]
        S6["Save"]
        S7["Commands"]
    end
    subgraph core["Core (plain Java)"]
        K5["Clock and views"]
        K4["Ministers (all AI that gives orders)"]
        K3["Order desk"]
        K2["Domains"]
        K1["Engines: ground, route, motion, ballistics"]
        K0["Kernel: ids, places, time, results, events"]
        K5 --> K4 --> K3 --> K2 --> K1 --> K0
    end
    client -->|"wishes"| S1
    S1 -->|"view parts"| client
    server --> core
    client --> K1
    data --> server
```

There are three Gradle projects **[New]**:

| Project | Content | Can use |
|---|---|---|
| `core` | All rules. Plain Java. | The JDK only |
| `mod` | Source sets `main` and `client`. All Minecraft types. | `core`, Fabric API, owo-lib |
| `tools` | Bake tasks, calibration, arena, brain trainer | `core` |

Today a test (`CoreIsolationTest`) protects the core. With a project, the compiler protects it: Minecraft is not on the class path of `core`. The arena and the calibration then use the real rules with no copy.

### 5.2 The order of the domains

A domain can use only the domains above it in this table. In this document, "left" is the top of the table and "right" is the bottom. This order is the most important decision of the document.

The kernel and the engines are left of all domains. The order desk, `ministers`, the views and the clock are right of all domains, in this sequence.

| # | Domain | Owns | Does not own |
|---|---|---|---|
| 1 | `realm` | Kingdoms, members, rights, roles, relations, reputation, alliances, the war record, `Sides` | How a war is fought |
| 2 | `place` | World plan, sites, districts, territory, claims, deposits, placed structures, structure health | Who works there |
| 3 | `economy` | Accounts, goods, prices, recipes, energy, storage | Which building the town wants |
| 4 | `people` | Settlements, citizens, homes, jobs, staff, professions, needs, approval, population, the growth switch and reserve | Soldiers in a battle, the decision what to build (`ministers`) |
| 5 | `work` | Work plans, stages, labour, builder claims, scaffolds, refunds | Block changes in the world |
| 6 | `research` | Topics, knowledge, the era | The effect of a topic (this is in the data) |
| 7 | `rail` | Track network, planner, fit, bridges, reservation, trains | The entity of a train |
| 8 | `craft` | All vehicles, ships and aircraft as records: parts, crew, seats, fuel, production, parking, air bases | The orders of an army |
| 9 | `travel` | Links between settlements, marches, legs (land, sea, portal, train), supply on the way | Battles |
| 10 | `news` | Messages, reports, sight, contacts, what a kingdom knows | The screens |
| 11 | `army` | Armies, squads, soldiers, morale, minds, formations, battles near and far, missions | Why kings fight |
| 12 | `war` | Reasons, raids, sieges, capture, occupation, score, peace, prisoners, votes about war | The war record (this is in `realm`) |

Two points need an explanation:

- **The war record is in `realm`, not in `war`.** Guards, doors, claims, blasts, portals and trains all ask "is this an enemy?". `Sides.relation` must thus be on the far left (ADR 0069).
- **Placed structures are in `place`, not in `work`.** A wall, a gate or a pole exists and has health, also when nobody builds it.

If a domain needs a fact from a domain to its right, there are three correct solutions:

1. The caller gives the fact as an argument (example: `Market` gets the sellers in reach).
2. The other domain reports the fact, and the domain keeps it (example: `Sight` keeps observations).
3. The question belongs to the domain on the right. Move it (example: the topic check of a building).

A callback from left to right, a static holder or a "service" that both sides know is not a solution.

---

## 6. One owner for each concept

This table is the main tool against duplicate logic. **Before you write a helper, find its row.** If no row exists, add one in the same change.

The last column shows the copies. A number in this column was counted in the code on 2026-12-31. The other entries come from the documents or from a read of the code (section 24).

### 6.1 Basic concepts

| Concept | Owner | Interface | Copies that were found |
|---|---|---|---|
| Distance, area, ring, "in the radius" | `kernel.Places` | `flat(a, b)`, `full(a, b)`, `within(a, b, r)` | About 45 helpers for a distance. At least 13 of them are the same flat distance. |
| Rotation and mirror of positions and block states | `kernel.Turn` | `apply(pos)`, `apply(direction)` | Templates, rail, seats, decks |
| Day, tick, "each n ticks" | `kernel.Time`, `clock.Cadence` | `day(tick)`, `Cadence.every(20)` | 24,000 in 9 classes (some have a different meaning), 6 private `DAY` constants, 47 tick handlers. 19 handlers have an offset in `TickSlot`, the others do not. |
| Random numbers | `kernel.Dice` | `Dice.of(seed, id, step)` | None in the core, which uses seeds. The server uses the generator of the level for hits and mines. |
| Ids | `kernel.Ids` | `next(IdKind)` | Three `newId` (village, rail, military), "maximum + 1" for kingdoms and villages |
| Result of an action | `kernel.Outcome` | `Done(value)` or `Refused(message)` | 13 sealed result types, 10 files with a result enum, `Either<String, …>` in 6 files, `ActionResult`, exceptions |
| Text for a person | `kernel.Message` | key and arguments | English in code, prefixes such as `BLOCKER:`, text list and language file |
| Answer from background work | `kernel.Answer` | `Ready`, `Pending`, `Failed` | Empty values with two meanings |
| Facts that occurred | `kernel.Happening` | sealed records | Chronicle strings, toasts from differences, separate signals |

### 6.2 World and terrain

| Concept | Owner | Interface | Copies that were found |
|---|---|---|---|
| Height, water, biome class at a place | `ground.Ground` | `top(x, z)`, `water(x, z)`, `kind(x, z)` | `TerrainView`, `TerrainProbe`, `RailTerrain`, `WorldSampler`, with two meanings of "ground height" |
| Way through terrain | `route.RouteSearch` | `find(RouteProblem, budget)` | 10 own searches with a priority queue: rail, two roads, reach, march, sea, dock path, vehicle path, way out of a site, rivers |
| Is this place loaded, ticking, near a player | `mod.Nearness` | `state(chunk)`, `playersNear(place, r)` | 56 files ask if land is loaded, with about 27 own helpers and 5 different calls |
| What stands at this block | `place.StructureIndex` | `at(pos)`, `in(area)` | Building footprints, wall ring, station throats, gates, posts, each with its own search |
| Who holds this land | `place.Territory` | `holder(chunk)` gives an `Answer` | Border code, claims, camps, deposits |
| May a structure stand here | `place.SiteRules` | `check(SitePlan, Ground)` | `PlacementService` and `ConstructionOrders`. The second one examines fewer rules. |
| Change of a block | `mod.BlockWriter` | `write(BlockChange)` | 36 calls in 19 files |
| Hooks into world generation | `mod.generation` | one package | Mixins in several packages |

### 6.3 People, money, politics

| Concept | Owner | Interface | Copies that were found |
|---|---|---|---|
| Move of a citizen to a different settlement | `people.Moves` | `move(citizen, from, to, reason)` | Four: `Claims.moveCitizen` (also used by station towns), `CampStep`, `Flags`, `TrainPassengers` |
| Pay, refund, transfer | `economy.Ledger` | `pay`, `giveBack`, `move` | `Cost.payAll` has 4 users. Claims, crafts, recruits, minefields, upgrades, the gunsmith and far growth pay by hand. 5 ways to refund. |
| Where to buy a good | `economy.Market` | `bestSeller(good, sellersInReach)` | Three seller searches (two in `KingTrade`, one in `ForeignHelp`) with different rules |
| Items in the world to goods in an account | `mod.Counter` | `takeFrom(player)`, `giveTo(player)` | Ledger block, powder, loot price, gunsmith |
| Membership | `realm.Members` | `isMember`, `players`, `kingdomOf` | Mostly solved: `Members` and `Roles` exist. `Flags`, `Revolt`, `Votes` and `Crowning` still change or examine `rulers` directly. |
| Permission | `realm.Rights` | `has(player, right)` | Checks in the screen, in the command and in the payload |
| Friend or enemy | `realm.Sides` | `relation(a, b)` | `Wars.atWar` in 42 files, and 6 own `isEnemy` methods |
| End of a kingdom or a settlement | `realm.Endings` | `end(kingdomId)`, `remove(settlementId)` | Clean-up in capture, revolt, annexation, exile |
| Pool of goods of a king | `economy.Pool` | `of(kingdom)` | Capital only, link only, all settlements |

### 6.4 Work and bodies

| Concept | Owner | Interface | Copies that were found |
|---|---|---|---|
| What must be built, in which order | `work.WorkPlan` | `stages()`, `itemsIn(chunk)` | Building jobs, rail work, Nether road, repair, ruins |
| Which builder does which item | `work.WorkBoard` | `claim`, `reached`, `release` | `SiteClaims`, `NearWork`, two builder filters |
| Entity follows a record | `mod.bodies.BodyKeeper` | one adapter for each kind | Citizens, trains, soldiers, crafts, messengers, gates, golems, horses, moving parts |
| Limit of the number of bodies | `mod.bodies.BodyBudget` | `share(requests)` | Three limits in the config, shared out by two different classes |
| Person on a moving thing | `mod.bodies.Carrier` | `seat`, `deck`, `letOff` | Train anchor, deck anchor, seats, dismount |

### 6.5 Motion and combat

| Concept | Owner | Interface | Copies that were found |
|---|---|---|---|
| How a craft moves | `motion.Motion` | `step(state, controls, limits, ground)` | Client, server check, NPC driver, far number |
| Is a move of a client possible | `motion.MoveCheck` | `accepts(before, after, limits, ticks)` | `MotionCheck`, `PilotCheck`, `RotorCheck` |
| Path of a shot | `ballistics.Path` | `step`, `impact` | Bullet, stone, bomb, impact marker, AI aim |
| Health lost by a hit | `army.HitRules` | `apply(hit, target)` | Solved: `HitRules` exists, and the far battle, the arena and the craft parts use it. For a near hit, the game itself calculates. |
| Damage of a blast | `mod.combat.Blasts` with `place.Strength` | `explode(blast)` | War rule, peace rule, crash, crush |
| Places on a model (barrels, seats, exhausts) | `craft.ModelPlaces` | `of(model)` | One file and one loader for each kind |
| What a kingdom can see | `news.Sight` | `knows(kingdom, thing)` | Known enemies, radar, submarine sight, squad statistics, frozen panels |
| Strength of an army | `army.Strength` | `of(army)` | `counts_as` in data that no code read, number of soldiers in the war code |

### 6.6 Client

| Concept | Owner | Interface | Copies that were found |
|---|---|---|---|
| Blocks of a screen: card, row, bar, price, reason | `client.ui.Kit` | builders | Equal blocks in each section |
| Colours, textures, fonts | `client.ui.Theme` | tokens | The name "medieval" is almost solved (3 classes). The same HUD colours are in 5 to 8 classes. |
| Place of each HUD part | `client.hud.HudLayout` | `slot(HudSlot)` | Each HUD part selects its corner |
| Keys and their contexts | `client.input.Keys` | `Context`, `Action` | Number keys for hotbar, horn and seats |
| State of a screen (scroll, focus, typed text) | `client.ui.Kept` | by name | Each section |
| Loop sounds | `client.sound.Voices` | `request(source, priority)` | Craft voices, building sounds |

---

## 7. Kernel

The kernel is small, and all other modules know it. It has no game rules.

### 7.1 Outcome and message

```java
public sealed interface Outcome<T> {
	record Done<T>(T value) implements Outcome<T> {}
	record Refused<T>(Message reason) implements Outcome<T> {}
}

public record Message(String key, List<Object> arguments) {}
```

- Each action that can fail returns an `Outcome`. An exception means a programming error.
- The refusal is a key of the language file. The server never makes an English sentence.
- No code reads a message to make a decision. If the caller must know the cause, the domain gives a sealed type.

### 7.2 Places

One convention for the height of the ground: **`top` is the y of the highest solid block. A person stands at `top + 1`.** The railway once used the second meaning and the settlements used the first. The type `Column(x, z)` is different from `Pos(x, y, z)`, so that nobody passes a height by accident.

### 7.3 Happenings

A domain reports what occurred. It does not know who listens.

```java
public sealed interface Happening {
	record StructureFinished(StructureId structure, int level) implements Happening {}
	record CitizenDied(CitizenId citizen, Cause cause) implements Happening {}
	record ShotFired(CraftId craft, WeaponId weapon) implements Happening {}
	record SettlementLost(SettlementId settlement, KingdomId winner) implements Happening {}
}
```

Rules:

- A happening is a fact in the past. It is never a request.
- Inside the core, the clock calls the reactions in a fixed, written order. Thus the result stays deterministic. A reaction can report a new happening. The clock puts it at the end of the queue.
- Outside the core, the listeners can only read.

| Listener | Uses it for |
|---|---|
| Chronicle | Text of the settlement log |
| `news` | A message that travels to the ruler |
| `realm` | Reputation, relations, reasons for war |
| `people` | Approval |
| Building show | Smoke, wheels, bells (only a signal that exists, ADR 0096) |
| Sound and toasts | One-time sounds and notes |
| Statistics | The battle report and the year report |

This removes the late "missing signals" (ammunition issued, wagon loading, train at the depot, shot fired). It also makes one place where "far news travels slowly" is true.

---

## 8. Records, saves and definitions

### 8.1 A thing is an id and a set of parts **[New]**

The older classes held all fields of a settlement or a citizen. Each new field needed a change in the class, `copy`, `equals` and the codec. Fields were lost, the codec limit of 16 fields was hit many times, and value equality on mutable objects caused missed days and slow hashing.

The new rule has two types only:

| Type | Form | Equality |
|---|---|---|
| **Thing**: kingdom, settlement, citizen, structure, army, squad, craft, train, war | A class with a final id and parts | Identity |
| **Part**: home, work, looks, treasury, crew, motion | A Java record, immutable, 10 fields or less | Value |

```java
public final class Settlement extends Thing<SettlementId> {
	private Centre centre;
	private Stores stores;
	private Mood mood;
	private Growth growth;
}
```

- To change a thing, replace a part: `settlement.put(stores.with(good, amount))`. `put` increases the revision number of that part.
- The parts belong to one domain each. The `Stores` part changes only through `economy.Ledger`.
- Soldiers and crafts in motion can hold a mutable state for their hot numbers. This is an exception with a list.

The revision numbers give three results with no extra code:

1. **Views:** a screen part is built again only if a source part changed.
2. **Saves:** only changed things are encoded again. The rest comes from the last encoding.
3. **Caches:** a cache keeps the revision that it used, and it knows when it is old.

### 8.2 Shapes: one description for each record **[New]**

`mod.save.Shapes` reads the components of a record one time and makes the codec for the save, the codec for JSON and the codec for the network. No person writes a codec for a normal record.

- A new component must be `Optional`, or have a default in the table of defaults of its record.
- The file `saved-shapes.txt` is generated and committed. It lists each saved record with its fields. The build fails if a field goes away or changes its type and no migration exists. This makes a silent break of the save impossible.
- A special type (a block state, an item stack) registers its own codec.

This is a risk, because reflection can be slow and a strange type can fail. Spike 3 in section 17 proves it. If the spike fails, a small generator at build time makes the codecs from the same records. The rest of the design does not change.

### 8.3 Save rules

| Rule | Source |
|---|---|
| One saved state in the overworld, with one format version | ADR 0001 |
| A file that the mod cannot read stops the server. The mod never writes an empty state over it. | ADR 0001 |
| Unknown military ids stay as text. The unit becomes inactive, and an unknown order becomes `hold`. | ADR 0068 |
| Ids are never used again | ADR 0100 |
| The save contains no numbers of the data files. Health is a part from 0 to 1. | ADR 0068 |
| Encoding is spread over ticks before the save. The save itself only joins the pieces. | **[New]** The measured save tick was 64 to 258 ms |
| Before each migration, the mod makes a copy of the old file. | **[New]** |

### 8.4 Links between things

- A thing refers to a different thing by its id, never by the object.
- `realm.Endings` and `people.Moves` are the only code that ends or moves things. They report one happening, `Ended(id)` or `Moved(citizen, from, to)`. Each domain has one reaction to it that cleans its own records. The clock calls these reactions before the next step. A test makes a world with one thing of each kind, ends each kingdom and settlement, and examines the full state for ids that point to nothing.

### 8.5 Definitions

A definition is a data file that describes a type. All definitions use one loader.

| Folder | Content |
|---|---|
| `civ_building` | Levels, price, staff, effects, recipes, strength, wants of the king |
| `civ_unit`, `civ_weapon`, `civ_attachment` | Units and weapons of all eras |
| `civ_order`, `civ_strategy`, `civ_calibration` | Orders, strategies with phases, hit chances |
| `civ_topic`, `civ_era` | Research, era order, theme, command tool, message speed |
| `civ_good`, `civ_energy`, `civ_deposit` | Goods, fuels, deposits **[New: goods are a file]** |
| `civ_model` | All places on a model in one file for each model **[New]** |

Rules:

- `Catalogue` is one immutable object. A reload makes a new one and replaces the old one in one step. It is passed as an argument. There is no static holder.
- The loader does three checks: the shape, the references (each id in a file exists), and the meaning (for example, the topic tree has no circle). A problem names the file and the field.
- A reload never removes the last correct catalogue. If a file is wrong, the old catalogue stays, and the operator gets the list of errors.
- `Catalogue.with(overrides)` puts the numbers of the author on top (the weapon file in the config folder). There is thus one mechanism for a change of numbers, for all definitions.

**Where does a number go?**

| Number | Place |
|---|---|
| It describes a type (damage, price, staff) | Definition file |
| It changes the balance of the full game (tax base, reputation amounts) | Config, read one time at the server start |
| It is a preference of one person (visible soldiers, HUD) | Client config |
| It is a law of the design (one day is 24,000 ticks) | A constant in its owner |
| It is a size of a structure or a model | The template or the model. Never in code. |

### 8.6 Code kinds

Some behaviour needs code. There are only a few registries, and each entry has a text id that the data uses: `movement`, `mind`, `order`, `condition`, `body`, `effect`, `show`. An unknown id gives a safe default and one message in the log.

The test pack of the project contains a tank, an aircraft, a ship and a unit with an unknown behaviour. It is there from the first day, so that the core never knows only the medieval era.

---

## 9. Engines

### 9.1 Ground

```java
public interface Ground {
	Answer<Integer> top(Column column);
	Answer<Water> water(Column column);
	Answer<LandKind> kind(Column column);
}
```

| Adapter | Reads | Used by |
|---|---|---|
| `LoadedGround` | Loaded chunks, never loads one | Placement, near work, near craft |
| `ForecastGround` | The noise of the generator **with** the pads of the settlements | Rail planner, marches, sea routes, far flight, map |
| `RoughGround` | A cheap estimate for large searches | World plan, first pass of a search |
| `FlatGround` | Numbers in a test | Unit tests |

- The river direction, the depth for docks and the ocean test are part of `water`. No other code reads a biome.
- The forecast includes the changes of the mod. Without this, a railway is planned through a hill that the settlement removed.

### 9.2 Route search

One A* with a budget. A user gives a `RouteProblem`: the grid size, the start and the end, the cost of a step, the closed cells and the permitted turns.

| User | Grid | Cost |
|---|---|---|
| Railway | 16 | Slope, water, turns, bridges, tunnels |
| Road | 8 | Slope, water, existing road |
| March | 16 | Roads are cheap, forest and mountain are expensive |
| Ship | 16 | Depth, distance from known batteries |
| Tank squad | 4 | Width of the vehicle, streets |
| Territory | chunk | Travel cost from each seat (search with no end) |

- The search stops when its budget is used and continues later, or it runs on a worker thread. It never blocks a tick.
- It gives a reason if no way exists: closed start, no land route, too long, no budget.
- The short paths of soldiers and citizens use the path search of Minecraft. `PathBudget` is the only code that starts one: 8 searches in one tick for the server.

### 9.3 Motion

Client, server, NPC driver and far simulation use the same step function.

```java
public interface Motion {
	MotionState step(MotionState now, Controls controls, MotionLimits limits, Ground ground);
}
```

Kinds: tracks, wheels, hull, wing, rotor, rails, dive, tether. Only these names are in code.

**One flight model, two pilots [New].** The project has two models for aircraft and two for helicopters: one for the player and one for the computer. The author accepted this in ADR 0104, so this proposal needs a new decision of the author. The feel for the player does not change: the model of the player is the one that stays. With two models, an NPC aircraft and a player aircraft of the same type do not fly in the same way. In the new design, the difference is the pilot and not the physics: `HandControls` changes mouse and keys into `Controls`, and `Autopilot` changes a target into `Controls`. A far aircraft follows a line with the speed of the same limits.

If a test shows that the autopilot cannot land safely with the full physics, the computer keeps the simple model. Then a test must show that speed, turn and climb of the two models agree within 10 percent.

### 9.4 Ballistics

`Path.step` moves a shot by one tick. The bullet, the shell, the bomb, the impact marker, the aim of the AI and the hit chance of a far battle use it. A missile is the same path with a guidance function.

### 9.5 Order desk

This is the largest protection against two sets of rules.

```java
public interface OrderKind<O extends Order, Q> {
	Right needs();
	Outcome<Quote<Q>> quote(Realm view, Actor actor, O order);
	Happening apply(Realm state, Quote<Q> quote);
}

public final class OrderDesk {
	public Outcome<Quote<?>> preview(Actor actor, Order order) { ... }
	public Outcome<Receipt> submit(Actor actor, Order order) { ... }
}
```

The desk always does the same steps:

```mermaid
flowchart LR
    A["Player screen"] --> D
    B["Command"] --> D
    C["NPC king"] --> D
    T["Test"] --> D
    D["Desk: member and right"] --> E["Order kind: rules and price"]
    E -->|"preview stops here"| P["Ghost, tooltip, quote"]
    E --> F["Desk: pay from the account"] --> G["Order kind: record"] --> H["Happening"]
```

- An order kind has rules and a price. It has no payment, no permission check, no text and no packet.
- The ghost of a building, a grey button with a reason, and a rail quote are all `preview`.
- A long quote (a railway) is saved with its price for 24 hours. `submit` with the number of the quote pays exactly this price, one time.
- An order that needs the ground gives `GROUND_NOT_LOADED` if the land is not loaded. It never loads the land.
- Orders are: build, upgrade, demolish, repair, plan a line, confirm a line, buy a train, claim land, plant a flag, set a tax, set a job, start a topic, recruit, produce a craft, give an army an order, start a mission, declare war, offer peace, vote.

### 9.6 Ledger

All goods and crowns are in accounts: the store of a settlement, its treasury, the war chest, the stores of a ship, the load of a wagon, the cargo of a train.

- `pay` first examines the full price and then takes everything or nothing.
- `giveBack` can go above the capacity, because a refund must never disappear (ADR 0101).
- `move` takes from one account and adds to a different one. If the target is full, the rest stays in the source or waits.
- `make` and `use` are the only operations that change the total. Each has a reason from a closed list: harvest, recipe, meal, pay, trade with the outside, fire, loss.
- One property test runs a world for 100 days. For each good: start + made − used = end.

### 9.7 Clock

`Clock` is the only code that knows the order of the simulation. Each step has a name, a cadence and an offset.

```java
Clock.of(
	each(1, "trains", Trains::step),
	each(20, "labour", Labour::step),
	each(20, "far battles", Battles::step),
	daily("income", Income::step),
	daily("meals", Meals::step),
	daily("people", Population::step),
	daily("approval", Approval::step),
	daily("research", Research::step),
	daily("kings", Ministers::step))
```

- The order is one visible list. The older order was hidden in a method of 100 lines, and it caused real errors (growth cancelled the emigration of the same day).
- A list of days is a queue. A jump of 10 days runs one day for each tick (ADR 0025).
- Work that is too long for one tick returns "not complete" and continues in the next tick. The clock does not go to the next step of the same settlement before it is complete.
- The offsets divide the work. Two kingdoms never decide in the same tick.
- The clock follows the server ticks when the daylight cycle stops (ADR 0024). The research timer and the capture clock declare the time that they use: game time or real ticks.

---

## 10. Domains: the important rules

This section gives only the decisions that prevent duplicates. The game rules are in the specifications.

### 10.1 `realm`

- **Member and right are different questions.** `Members` tells who belongs to a kingdom. `Rights` tells what a person can do. All 11 rights are in one enum: build, taxes, research, trains, recruit, order all, order own, diplomacy, supplies, invite, roles.
- **Single player is a kingdom with one member.** There is no special code for it. A vote with one voter ends at once.
- **A player and an NPC king are both a `Ruler`.** Code asks for the ruler and does not ask which kind it is. Only `ministers` and the notifications know the difference.
- **Reputation and relation are different numbers.** Reputation is between one player and one kingdom. A relation is between two kingdoms. Both change only through happenings and one table of amounts.

### 10.2 `place`

**World plan.** The plan is a pure function of the seed. Cells of 1,536 blocks each have a capital and 4 to 5 villages. The generator, the map, the territory and the start of a kingdom read the same plan.

**The plan of a cell is saved at its first use [New].** ADR 0040 saves nothing in the world, and it tells us not to change the plan code after the first release without a version number. After a change of a plan rule, new chunks of an old world get the new plan, and a settlement at the edge of the explored land is cut. A version number would need all old plan code to stay in the mod. A saved plan does not. Thus: when the first chunk of a cell is generated, the plan of this cell goes into the save. New rules change only cells that nobody saw.

**Placed structures.** One record type for each thing that the mod builds:

```java
public final class Structure extends Thing<StructureId> {
	private Model model;
	private Standing standing;
	private Condition condition;
	private Role role;
}
```

| Structure | Role part |
|---|---|
| House, factory, town hall | Building with staff and effects |
| Wall, corner, tower, star fort part | Part of a ring |
| Gate | Opening with one state |
| Trench, bunker, minefield | Defence |
| Telegraph pole, Nether road part | Part of a line |
| Bridge, tunnel, station throat | Part of a track |

All of them get health, repair, price, damage display, moving parts, reputation for a broken block and protection from new buildings, with no additional code. `StructureIndex` finds them by chunk.

- `Model` contains the template id and its hash (ADR 0085). If a new version of the mod changes the template, the mod sees it and does not calculate a wrong difference.
- Effects come from the definition and not from the save, because old copies in a save keep old numbers.

**Site rules.** One list of checks of the land, with a reason for each: inside the ground of the settlement, no overlap, road contact, slope, water, depth, free of tracks. The ghost, the player order, the growth of the town and the far king use it. For far land, it uses `ForecastGround`.

The topic and the required buildings are not questions about land, and `place` cannot know `research`. The order kind "build" examines them, next to the site rules. All four users go through this order kind, so there is still one path.

### 10.3 `economy`

- **A factory is a recipe in data.** Refinery, powder, steel, electronics, fuel and arsenal are the same code: inputs, energy, outputs, staff, reserve. There is one production step, and it uses the buildings in the order of their ids. The older steps (`FactoryStep`, `PowderStep`, `ArsenalStep`, `RecipeStep`) were four forms of the same idea.
- **A trade is an order.** Goods of the gunsmith, metal for a king, foreign help and the price of a train use `Market` and `Ledger`. `Market` compares the sellers that it gets as input. It does not know which of them are in reach, because the links are in `travel`.
- **Storage limits stop incoming goods.** They never delete goods that are already there.

### 10.4 `people`

- A citizen has one id in the full world **[New]**. The older id was unique in one village only. Thus soldiers needed a pair, and a move gave a citizen a new id.
- An outpost, a hamlet, a camp, a military complex and a capital are all a `Settlement` with a `SettlementKind` in data: which buildings, growth, claim, civilians, who pays. No `switch` on the kind.
- A soldier is a citizen with a job. The army keeps the fight, and `people` keeps the person. Food, home, death and move stay in `people`.
- Population changes only through four functions: `born`, `arrive`, `leave`, `die`.

### 10.5 `work`

One pipeline for all construction:

```
order -> work plan (stages) -> labour makes items due -> builder or budget -> block writer -> structure changes
```

| Source of work | Stages |
|---|---|
| New building | Clear, level, scaffold, build, attach, remove scaffold |
| Upgrade | Difference between two levels |
| Demolition | Remove from the top, refund |
| Repair | Difference between the template and the world |
| Railway | Clear, bed, rails, decoration, for each chunk |
| Nether road, trench, poles | Parts of a line |

- A `WorkPlan` is one of two kinds: **ordered** (a building) or **by chunk** (a line). Both give items to the same `WorkBoard` and the same block writer, and both use the same budget.
- What comes from a template is not saved. What was read from the ground is saved.
- `WorkBoard` gives an item to a builder of any source. It thus needs no filter "town builder" or "rail builder". A priority on the plan replaces it.
- **A site that a player watches waits for its builders** (ADR 0062). Only a builder places a block there. At most 64 items wait, and then the labour stops. A builder that cannot reach an item gives it back. A site that nobody watches builds with the block budget and no bodies. `WorkBoard` owns this difference, and no other code asks if a site is watched. This is the only place where a body can slow a record.
- Refunds, credit and "the block is already correct" are decided in one function.

### 10.6 `rail`

- The network is a graph with main edges and throat edges. Its planner gives a `Quote` through the order desk.
- The geometry of the track (`Spline`, `RouteChain`) is in the core. Train cars, rider places, the client and the armoured train use it.
- `TrackUse` is the only owner of "who is on this section". Town trains and the armoured train both ask it. The older armoured train did not know about the town trains (ADR 0106).

### 10.7 `craft`

- Tanks, ships, aircraft, trucks, siege weapons and drones are one record type. Differences are in the definition and in the motion kind.
- **Seats:** one `SeatPlan` for soldiers and players. The body only shows it.
- **Air base:** an airfield, a helicopter pad and a carrier are the same interface with places, start, landing and stores (ADR 0112).
- **Model places:** barrels, seats, exhausts, solid boxes, gun views and deck are in one file for each model. One script makes it. Edits by hand in Blender win (ADR 0117).

### 10.8 `travel`

- A `Link` between two settlements is a trail, a road, a railway, a sea way or a wire. It answers: is it open, how fast, how much. Goods, messages, supply and the telegraph ask the link.
- A `March` is a list of legs: land, boat, ship, portal, train. The army is always at one place on one leg. There is one kind of march and not one for each way.

### 10.9 `news`

`Sight` answers one question: **what does this kingdom know about this thing, and how old is it?** The sources are: own land, own soldiers, scouts, balloon, radar, radio link of allies, captured messages, reports.

- The sources push. The army, the crafts and the messages report an `Observation` (who saw what, where, when). `Sight` keeps and ages the observations. It does not search the armies, because `army` comes after `news`.
- The commander, the king, the map, the HUD, the squad statistics and the suggested plans read `Sight`. They never read the enemy record.
- The server filters before it sends. A hidden submarine is not in a packet.
- A settlement that is cut off shows its last report. This is one function on the view and not a rule in each screen.

### 10.10 `army`

**Four levels, each with one task:**

| Level | Decides | Interval |
|---|---|---|
| Ruler (`ministers`) | War, peace, recruitment, targets | One day |
| Commander | Strategy, phases, help requests | 5 s near, 60 s far |
| Squad | Enemies, claims, formation, morale | 10 ticks |
| Soldier or crew | Next action | 5 to 20 ticks |

- A mind is rules or a network. Rules always make the list of permitted actions. The network only selects one.
- An army of a player without orders uses the same commander.
- A garrison is an army with a home, and a guard is a soldier in it.

**One battle, two resolvers [New].** The project has separate code for far battles, sea battles, air fights, posts and bombardments. In the new design, there is one `Battle` record with zones (front, support, rear, air, sea) and two resolvers:

- `NearBattle`: bodies, real hits.
- `FarBattle`: numbers, one step each 20 ticks, for all zones.

Each combat rule is one `BattleRule` with a near side and a far side:

```java
public interface BattleRule {
	String id();
	void near(NearScene scene);
	void far(FarScene scene);
	PairCheck proof();
}
```

Armour, protection time, shields, suppression, cover, height, forest, guidance and morale are such rules. A rule with only one side does not compile. The older rules were frequently added on one side only (ADR 0090, bullets in the far battle).

**Two arenas.** The brain trainer has a second arena in C++ for the graphics card. It cannot use the Java code. The build thus makes a file with 1,000 fixed situations and results from the Java arena, and the C++ arena must give the same results before a training starts.

### 10.11 `war`

- Sieges, capture, occupation, raids and peace are records with a daily step. They give orders and happenings only.
- A capture calls `Endings` and `Moves`. It has no own code to change owners.
- The strength in `VictoryChance` comes from `army.Strength`. The commander and the suggested plans use the same number.

### 10.12 `ministers`

All decisions of the computer about a kingdom are here: work of citizens, new buildings, research, trade, war, air missions, station towns.

- A minister reads the state of its own kingdom and `Sight` for all others. It returns orders. It never changes a record.
- Growth of a town of a player is also a minister. The player can stop it.
- A wish has a score and a reason. The king selects one wish each day. There is no second list of "king buildings": the data of a building tells when a king wants it.

---

## 11. Server adapters

### 11.1 Nearness

At the start of each tick, `Nearness` makes one picture: the players, the chunks that are loaded, the chunks where entities tick. All adapters read it. It answers with four states: `UNLOADED`, `LOADED`, `TICKING`, `WATCHED`.

A player in a remote view (drone, missile) has two places: the body and the eye. `Nearness` knows both. No other code needs a special case.

### 11.2 Body keeper

One engine keeps entities and records together. Each kind gives an adapter.

```java
public interface BodyKind<R, E extends Entity> {
	Stream<R> wanted(Realm state, Nearness near);
	Vec3 place(R record);
	E create(ServerLevel level, R record);
	void show(E body, R record);
	void readBack(E body, R record);
	void died(R record, DamageSource cause);
}
```

The engine owns the difficult parts, one time:

- One body for each record. A second body goes away.
- A body is never saved. A body that comes from an old chunk goes away.
- Discard is not death. Only a real death changes the record.
- A new body does not appear in the view of a player, except after a login or a teleport.
- `BodyBudget` divides the bodies: 80 for each player for daily life, 240 for a battle, 320 for the server. It has a margin, so that bodies do not flicker.
- `Truth` tells who leads: `RECORD` or `BODY` (a craft that a player steers). The change is one function with a test.

Kinds: citizen, soldier, horse, messenger, craft, craft part, train car, golem, gate, seat, moving part of a building.

The first three adapters must be the citizen, the soldier and the craft. They are the most different. If the interface is good for these, it is good for the others.

### 11.3 Block writer

The only class that changes blocks of the world for the mod.

| Task | Rule |
|---|---|
| Expected block | It changes a block only if the block is still the expected one |
| Flags | No neighbour updates during work (ADR 0005) |
| Containers | The content drops. It never goes away. |
| Protected | Containers, beds and the settlement flag do not break in a blast |
| Entities | It moves a person who stands in the new block |
| Credit | It reports the removed block. Only `work` gives a credit for it. |
| Budget | One budget for each tick. Order: watched places, blasts, near work, far work. |
| Dimension | It gets the dimension as an argument. No code uses "the overworld" by default. |

`BlockStrain` (damage of a block that is not broken yet) is next to it, in memory only.

### 11.4 World generation

- One package contains all hooks: the pads in the density step, the free space for caves and structures, the river current, the chunk commits.
- It reads `WorldPlan` and changes nothing else. It never changes `noise_settings/overworld.json`.
- A generation cache gives the same result as no cache (ADR 0056).
- A generation thread must not wait for the server thread, and the server thread must not wait for a plan. If the plan is not ready, the answer is `Pending`.
- With Minecraft 26.3, only this package changes.

### 11.5 Threads

| Work | Thread |
|---|---|
| All records | Server thread only |
| World plan, rail search, dock search, map tiles | Worker. It gets immutable input and gives a result. |
| Chunk generation | Threads of the game. They read the plan only. |
| Calculation of a move of the own craft | Client thread, with the core code |

A result comes back through one function, `Background.ask(key, input)`. It drops the result if the server stopped or if a newer question with the same key exists. No code has its own executor, its own flag for "stopping" or its own wait.

### 11.6 Commands

A command reads its arguments and calls `OrderDesk.submit`. It has no rules. Commands for tests (`/civ debug`) are in one package and can change the state directly. No normal code calls them.

---

## 12. Network and views

### 12.1 From the client: wishes

A wish is an order with ids that the client selected. One gate examines each packet: size, number for each second, finite numbers, length of texts. Then the desk examines the right. The kingdom always comes from the sender and never from the packet.

### 12.2 To the client: four streams

| Stream | Content | Who gets it |
|---|---|---|
| View parts | Data of the open screen | The person who has it open |
| World shows | Track, gates, moving parts, wires | Persons near the place |
| Motion | Craft, trains, riders | Persons who track the entity |
| Moments | Shot, sound, toast | Persons in range |

A stream sends changes only. Each stream has a limit in bytes: 5 kB each second in peace and 60 kB in a battle, for each player.

### 12.3 View parts

- A view part is an immutable record in `core.view`. It is built from the state and `Sight`, for one player.
- It is built only if the revision of a source part changed. The older code built the full view and then searched for differences.
- To build a view changes nothing. A test proves this for each part.
- The part contains the previews of the orders of its screen: the price, and the reason if a button is not active. The client thus has no copy of a rule.

---

## 13. Client

### 13.1 Screens

```mermaid
flowchart LR
    V["View parts"] --> M["Client model"] --> S["Section"]
    K["Kit: cards, rows, bars, price, reason"] --> S
    T["Theme of the era"] --> K
    S -->|"wish"| N["Network"]
```

- A section is a list of Kit parts. It has no colours, no texture names and no rules.
- An era changes the theme and never the places or the keys.
- `Kept` holds scroll, focus and typed text by name. An update of the data does not change them.
- One map with layers: land, borders, tracks, armies, radar, targets. The realm tab, the army tab, the raised map and the air section are the same map with different layers and sizes.
- One order bar with nine slots for the army tab, the horn and the raised map.

### 13.2 HUD and keys

- `HudLayout` has named slots: top left, top middle, left middle, above the hotbar, bottom right. A part asks for a slot, and the layout decides who shows if two parts want it. The documents show three groups that use the same corners: resources, battle and craft.
- `Keys` has contexts: walk, place a building, gun, horn, craft, aircraft, remote view, request. Only one owner gets a key in one context. The number keys are for the hotbar, the horn or the seats, but never for two of them.
- `RawKeys` is the only class with raw key codes. It is the only change for SDL in 26.3.

### 13.3 Prediction

The client of the driver uses `Motion.step` from the core. The server uses the same code to check the result. The client never decides a hit, damage, a reload or a price.

### 13.4 Rendering

- One craft renderer with moving parts by the names of the bones (ADR 0086). No renderer for each unit.
- One mesh for the soldiers far away.
- All client stores clear at one place: `ClientSession.end()`. Each store registers there. Old data after a disconnect was an error in several stores.

---

## 14. Content pipeline

| Source (a person edits it) | Bake step | Result (committed) | Check |
|---|---|---|---|
| Template text files | `bakeTemplates` | `.nbt` files | Same entrance on all levels, connected, size read from the file |
| Building parts text | `bakeParts` | Models and shape files | 40 moving parts at most |
| Blocksmith and Blender models | `bakeModels` | Layers and `civ_model/*.json` | Each seat is inside, each weapon has a barrel |
| `containers.txt` | `bakeLoot` | Loot tables | One list for each level |
| Recordings with a licence | `bakeSounds` | Mono OGG | Each file has a row in the licence table |
| Attack log of near battles | `calibrate` | `civ_calibration` | The same input gives the same file |
| Arena | `trainBrains` | `civ_brain/*.bin` | The level wins against the level below |

- One test, `generatedFilesAreFresh`, runs each bake step and compares. It is one test with a list and not one test for each step.
- Work of a person wins over a script. Hand edits are in a list that the scripts read.
- Resource and data files never contain a number two times. If two files need it, one of them is generated.

---

## 15. How we keep it clean

A rule that only a document contains is forgotten. Each rule here fails the build.

### 15.1 Checks

| Check | What it stops |
|---|---|
| **Project border** | A Minecraft type in the core: the compiler refuses it |
| **Order of the domains** | An import from left to right. The table of section 5.2 is the input of the test. |
| **Forbidden calls** | See 15.2 |
| **Saved shapes** | A field of the save that changes with no migration |
| **Texts** | `Component.literal` with a word, a key that does not exist, a definition with no name |
| **Names** | A unit, weapon, building or era name in Java |
| **Generated files** | A result that does not agree with its source |
| **Comments** | More comments than the baseline (CLAUDE.md) |
| **Size ratchet** **[New]** | A class with more than 400 lines. Old classes have a baseline that can only decrease. |
| **Copy detector** **[New]** | A block of 60 or more equal tokens in two places. It has a baseline that can only decrease. |
| **Reachable** **[New]** | An order, a definition or a registry entry that no live path uses |
| **Test data** | A field or a method in the game that only tests use |
| **Full state** **[New]** | A new class that takes the full world state as an argument. The baseline is 157 classes and can only decrease (24.3). |
| **Kept between worlds** **[New]** | A static map or list with data of a world or a player. Such data belongs to an object that ends with the server. |
| **Background work** **[New]** | A task with no answer for a failure |

**These checks exist now** (`src/test/java/.../rules`, ADR 0123): the comments, the import of Minecraft in the core, a first list of forbidden calls (chunks, distances, threads, the clock of the computer), copied methods, `24000`, and static collections. The frozen lists are in `config/architecture/`. The copy check compares the form of full methods, not blocks of 60 tokens, because the copies are short. The other checks of the table do not exist.

### 15.2 Forbidden calls **[New]**

The copy detector does not find the real problem of this project, because the copies are three lines long. A list of forbidden calls finds them. Each call is permitted only in its owner.

| Call | Permitted in |
|---|---|
| `setBlock`, `removeBlock`, `destroyBlock` | `BlockWriter` |
| `getChunkNow`, `hasChunk`, `isPositionEntityTicking` | `Nearness`, `LoadedGround` |
| `getBaseHeight`, a read of a biome | `ground`, `mod.generation` |
| `Math.sqrt`, `Math.hypot`, `distSqr` | `Places`, `motion`, `ballistics`, render code |
| `tickCount %`, `24000` | `Clock`, `Time` |
| `new Random`, `Math.random`, `level.random` for rules | `Dice` |
| `System.currentTimeMillis`, `System.nanoTime` | `Members` (last seen), votes, the gate for packets, measurements of speed. Never in a rule of the core. |
| `Executors`, `CompletableFuture`, `join`, `get` on a future | `Background` |
| `addFreshEntity`, `discard` for a body | `BodyKeeper` |
| `teleportTo` | `BodyKeeper`, `Carrier`, `BlockWriter` |
| `server.overworld()` | The start of the mod |
| `END_SERVER_TICK` | `ServerLoop` (one class) |
| `KeyMapping` | `Keys` |

A new exception needs a line in the list and a reason in the change.

### 15.3 Rules for a module

1. **Search first.** Look at the table of section 6 before you write a helper.
2. **Two users make a module, one does not.** Do not make an interface for a possible second user. Make it when the second user comes, and move the first user to it in the same change.
3. **Delete the old way in the same change.** Two ways "for now" is the source of most duplicates.
4. **Test at the interface.** A test that needs a private part shows that the module has the wrong form.
5. **No flag for a caller.** If a shared function needs `isRail`, it has two tasks. Divide it, or let the caller give the difference as data.
6. **An equal line is not always an equal rule.** The guard radius and the messenger radius can both be 32 today. They are two numbers.
7. **A rule asks only for what it needs.** It takes the records of its own domain, not the full state of the world. A function that takes the full state can touch everything, and then each domain depends on each other domain. Section 24.3 shows this result in the present code.

### 15.4 Tests

| Level | Content | Runs |
|---|---|---|
| Core tests | Rules, properties, all five eras through the test pack | Each build, in seconds |
| Property tests | `advance` equality, goods stay equal, no dead ids, view changes nothing | Each build |
| Contract tests | Each adapter of an engine: all body kinds, all grounds, all order kinds use one test class | Each build |
| Game tests | Real blocks and entities | Before a merge, in parallel parts |
| World checks | Seeds, year of a kingdom, 20 kingdoms, load | At night, and before a release |
| Near and far pairs | Each `BattleRule` | After a change of combat |
| Person | Feel, look, two players | `docs/to-be-tested.md` |

Rules for game tests: each test gets its own world state, its own ids and its own place from one `TestWorld`. The older tests shared the state, the ids and forced chunks. Thus full runs failed at random, and tests ran up to three times.

**Contract tests are important.** A new body kind gets the tests "reload makes no double", "discard is not death" and "far and near keep the health" by one line. Nobody writes them again.

### 15.5 Definition of done

A feature is complete when all are true:

- A player can use it in the live game, by a screen or a key.
- An NPC king uses it, or the document tells why not.
- It works near and far, and after save and load.
- It works with two members in a kingdom.
- Each refusal has a text.
- The older way is deleted.
- The tables in this document are correct.

### 15.6 Records of decisions

- One script gives the next ADR number. The numbers had conflicts many times, and 0120 exists two times.
- An ADR has a state: accepted, or replaced by a number. An ADR that replaces a different one changes both files.
- A plan is not a source of rules after it is complete. The specification and the ADR are. Put the rulings of the plans into them.
- One file for open problems: `docs/issues.md`. The other lists are sections or are deleted.

---

## 16. How to add things

| You want to add | You write | You do not write |
|---|---|---|
| A building | One definition, one template for each level, one text | Java |
| A factory | The same, with a recipe | A production step |
| A good | One definition, one text, one icon | A constant in Java |
| A unit or a weapon | One definition, one model with places, one text, a calibration line for a new weapon class | A class, a renderer |
| A vehicle that moves in a new way | One `Motion` kind, one autopilot | A body, a seat, a packet, a check |
| A topic, a strategy | One definition | Java |
| A new action of a player | One `OrderKind`, one text for each refusal, one button | A permission check, a payment, a command rule, a king version |
| A combat rule | One `BattleRule` with two sides and its pair check | Code in the near or far resolver |
| A thing that people build | One `Role` part, one source of a work plan | A queue, a claim, health, repair |
| A thing with an entity | One `BodyKind` | Spawn, discard, save, limit |
| A thing that comes to a person as news | One `Happening`, one line in the news table | A packet, a delay rule |
| A daily rule | One step in the list of the clock | A tick handler |
| A screen | One view part, one section from Kit parts | Colours, a sync rule, a price calculation |
| An era | One definition, one theme | Any change of code |

If a feature needs more than its row says, the engine has a gap. Repair the engine first.

---

## 17. Build order from zero

The full scope is known, and the design covers all eras from the first day. The order below is only the order of the work. It is not a smaller product.

**Step 0: spikes that can stop the design.** Each one is a throwaway test.

| # | Question | Pass |
|---|---|---|
| 1 | Can 240 soldiers with real hits run? | Soldiers below 13 ms, full tick below 30 ms (p95) |
| 2 | How fast can an aircraft fly over new land? | No missing chunk. The measured value is 2.0 blocks each tick. |
| 3 | Can `Shapes` make all codecs? | A save with 6,000 citizens and 2,000 soldiers encodes in small steps of less than 2 ms |
| 4 | Do the pads keep the speed of the generator? | At most 10 percent slower |
| 5 | Can the body keeper hold a citizen, a soldier and a ship with a person on the deck? | One interface for all three |
| 6 | Can an autopilot land with the physics of the player? | 20 landings of 20 |

**Then the steps:**

| Step | Build | Engine that it proves | Proof |
|---|---|---|---|
| 1 | Projects, all checks of section 15, kernel, shapes, catalogue, test pack | The checks | A wrong import and a second `distance` fail the build |
| 2 | Clock, ledger, realm, people, economy with recipes, kings | Ledger, clock | 20 kingdoms live for one year as numbers, and all goods agree |
| 3 | World plan, ground, territory, generation | Ground | Three seeds, map and world agree |
| 4 | Structures, site rules, work, block writer, body keeper with citizens | Work, bodies | A person and a king build the same house by the same order |
| 5 | Order desk, network, view parts, Kit, HUD layout, keys, realm screens | Orders, views | Each button has a price and a reason. No screen has a rule. |
| 6 | Railway: planner, track, trains, riders | The second user of route, work and bodies | A line with a bridge and a tunnel, near and far equal |
| 7 | Army core, minds, near and far battle, calibration, with units of **two** eras (swords and rifles) | Battle rules | Pairs in the limits |
| 8 | Craft core with a tank, a ship and an aircraft at the same time | Motion, seats, model places | A person drives all three. The crew continues. |
| 9 | Travel, news, sight, sieges, war, peace, votes | Happenings, sight | 20 kingdoms, 200 days, each war ends |
| 10 | Army screens, horn, map layers | Map, order bar | A full war with no command |
| 11 | Content of the five eras: data, models, structures, brains | Section 16 | An era needs no change in the core |
| 12 | Load with 8 players, balance, texts, release | Budgets | Limits of section 18.1 |

Three points are different from the real history:

- **Railway before army.** The railway is the second user of the work and body engines. It shows early if they are general.
- **Swords and rifles together, and tank, ship and aircraft together.** An engine that sees only one era or one vehicle gets the form of this one.
- **Screens before the army.** The army then never depends on commands.

---

## 18. Future problems

### 18.1 Speed

All limits are at p95 unless the table says a different thing.

| Part | Limit | Known measurement |
|---|---|---|
| Mod tick, daily life | 10 ms | 4.8 ms with 118 villages |
| Mod tick, 8 players and two battles | 16.7 ms, maximum 100 ms | **19.8 ms, maximum 299 ms: above the limit** |
| Soldiers of a battle of 240 | 13 ms | 3.0 to 3.6 ms with a script |
| Step of a far battle | 0.2 ms | 0.09 ms |
| Generation of a chunk | 10 percent slower | 0.98 to 1.11 times |
| Data for a player in peace | 5 kB each second, all traffic | **9.25 kB: above the limit.** Only 0.42 kB of it are payloads of the mod. |

The design helps with the known large costs: the save spike (8.3), the full view (12.3), all adapters in the same tick (9.7), the wait for the world plan (11.4), searches through lists (one index for each id and for each area), and equality on large objects (8.1).

One start tick of 27.9 seconds has no known cause. Do not guess. Measure it with the profiler before the design depends on an explanation.

### 18.2 The list

| Problem | What occurs | Answer in this design |
|---|---|---|
| **Minecraft 26.3** | Input and world generation change | Only `RawKeys` and `mod.generation` change. All mixins are in packages with a test for each hook. |
| **owo-lib is late or stops** | The screens cannot move to a new version | Only `client.ui.Kit` and the config adapter use owo-lib. Sections use the Kit. |
| **Old saves after the release** | A change breaks worlds of players | Saved shapes, one migration for each version, a copy of the file, a folder with one real save of each release that the tests load |
| **New plan rules** | Settlements move in old worlds | The plan of a cell is saved at its first use (10.2) |
| **A template changes** | Upgrades and repairs calculate a wrong difference | The hash of the template is in the record |
| **A data pack removes a type** | Units and buildings with no definition | They become inactive and wait. They come back with the data pack. |
| **Other mods** | Claims, chunk loading, faster ticking, other blocks in the world | One `compat` package. The mod asks for blocks by tag. It does not depend on a fixed order of ticks. |
| **Many players** | Eight places are near at the same time | One nearness picture, one body budget, one block budget. The limits are for the server and not for each feature. |
| **Changed clients** | Impossible moves, too many packets | One gate, one move check, one desk |
| **Votes and more rulers** | "The ruler" is not one person | `Ruler`, `Members` and `Rights` from the first day |
| **More dimensions** | Code that uses the overworld | The dimension is a part of each place that can be in the Nether |
| **Relocation of a settlement** (vision) | Everything has a fixed place | A structure is a model with an origin. A move is a demolition and a construction by the same orders. |
| **Value of land** (vision) | A new number for taxes | One function in `economy`, calculated on request |
| **Water wheels, sea trade** (vision) | New energy and links | An energy source and a `Link` kind |
| **More languages** | English words that are joined in code | Messages with arguments only |
| **The name of the publication** | A different mod already has the name and address `civilizations` on Modrinth | Select the public name before the release. The mod id is in saves and data files. Change it now or never. |
| **Trained brains are old** | A new unit or rule makes the training wrong | The brain file contains the hash of its inputs. A wrong hash uses the rules. |
| **The agent works with a short memory** | It writes a helper that already exists | Section 6, forbidden calls and the copy detector |

---

## 19. Conflicts in the documents

The documents have many reversals. This table shows which rule this design uses. The newest decision wins, except where the row tells a reason.

| Subject | Older | Used here |
|---|---|---|
| Builders | Strict order of the work (ADR 0008) | Builders select from open stages (ADR 0062) |
| Scaffolds | `docs/prompt.md` | ADR 0035 |
| Realm map | Forecast of all land (ADR 0050) | Explored land only (ADR 0058) |
| Fleet at a wall | It waits (ADR 0083) | It lands (ADR 0092) |
| Annexation | In the specification and on the overview page | Removed (ADR 0101). **The page `docs/overview/index.html` still offers it.** |
| Carrier | Hidden planes (ADR 0101, 0112) | Real aircraft on the deck (ADR 0114) |
| Repair | Free each day | Paid for each missing block (ADR 0109). Gates keep their free repair. |
| Vehicles and blocks | Only in a war, 12 blocks | Everywhere with an option, 40 blocks (ADR 0109) |
| Ground of a settlement | Radius 48 and 64 | Radius 96 to 176, capital 321², village 193² |
| Vanilla villages | Crown at the bell of a village of the game | The mod generates all settlements |
| Level 4 of the brains | 60 percent | 53 percent (ADR 0103) |
| Kinds of factories | One step for each factory | Recipes in data |
| Flight model | Two models (ADR 0104) | **One model, two pilots. This is a change of a decision, see 9.3.** |
| Version of the world plan | Nothing saved, a version number before a change after the release (ADR 0040). A later report names a saved version. | **The plan of each used cell is saved in place of a version number, see 10.2.** |
| Id of a citizen | Unique in a village | **Unique in the world. This is a change of a decision, see 10.4.** |
| Old saves | "Need not load" in the war plans, "must load" in the vehicle plans | They must load from the first public release |
| Air fights near a player | Calculated and not visible | **The law "near is the truth" is broken here.** The combined battle of 10.10 solves it. |

**What was not examined:**

- The statements about the present code were compared with the code. Section 24 has the result, and 24.5 tells what is still open.
- The code samples in the plans were not used as a source.
- Nothing in this document was built or measured. The mark **[New]** shows the ideas with the largest risk: the parts with revisions, `Shapes`, one flight model, the battle rules with two sides.

---

## 20. Use with the present code

This document describes a new start. A full rewrite is not the recommendation: the mod has about 2,800 unit tests, about 790 game tests and a release, and a rewrite loses many small corrections. The audit supports this. The core has no Minecraft type in 600 classes, and many owners of section 6 already exist in a first form.

Use the document as the target, and move one owner at a time. Each move is one change: make the owner, move all users, delete the copies, add the forbidden call. The order comes from the audit:

1. **The errors of section 24.2.** They are small, and a player can see some of them.
2. **The checks of section 15 with baselines**, so that nothing becomes worse. The most important baselines are the imports between the packages of the core and the classes that take the full state.
3. **Small owners:** `Places`, `Time`, `Nearness`, the middle of an army. This removes the most copies for the least work. Put `Vec3d` and `Pos` into the kernel, and give `Vec3d` a flat distance.
4. **`Ledger`.** All payments and refunds go through it.
5. **`SiteRules`** and the order desk, one order after the other.
6. **`Moves`, `Endings`, `Ids`.**
7. **The full state.** Give each domain its own store, one domain at a time, from the left of table 5.2. This is the longest work, and no short way exists (24.3).
8. `BlockWriter`, `Background`, and one server loop in place of 47 handlers.
9. The body keeper, one kind after the other.
10. Parts with revisions, shapes, and the save in small steps.
11. Structures as one record type, and the battle with one far resolver.

Before each move, read the present code of that part again. The numbers of section 24 are from 2026-12-31.

---

## 21. Words

One word for one thing. Use these words in code, texts and documents.

| Use | Meaning | Do not use |
|---|---|---|
| Settlement | Each place where citizens live | village, town (except for the level of a settlement) |
| Citizen | A person of a settlement | villager |
| Soldier | A citizen in an army | troop, unit |
| Unit type | The definition of a soldier or a craft | unit (for one soldier) |
| Craft | A land vehicle, ship or aircraft as a record | vehicle (in code) |
| Structure | Each thing that the mod builds | building (for walls and poles) |
| Building | A structure with staff or effects | |
| Record | The saved truth | data, state (for one thing) |
| Body | The entity that shows a record | |
| Definition | A type from a data file | type, config |
| Order | An action that a ruler, king or officer asks for | request, action |
| Wish | An order on its way from a client | |
| Quote | The price and the result of an order before it occurs | |
| Happening | A typed fact that occurred | event (this is a Fabric event) |
| Part | An immutable piece of a record | |
| Crowns | Money | coins |
| Link | A connection between two settlements | |
| Relation | A number between two kingdoms | |
| Reputation | A number between a player and a kingdom | |

---

## 22. Coverage

Each feature of the documents has a home. A feature with no row is an error of this document.

| Feature | Home |
|---|---|
| Crowning, reputation, exile, revolt | `realm`, `people` |
| Votes, roles, rights, invitations | `realm`, order desk |
| Jobs, staff, homes, children, traders, strikes, mood | `people` |
| Growth of settlements, station towns, flags, camps, military complex | `people` (kinds), `ministers`, order desk |
| Building, upgrade, demolition, repair, scaffolds, ghost | `work`, `place`, order desk |
| Walls, star forts, gates, trenches, bunkers, mines | `place`, `work` |
| Loot and the price of a broken container | `place`, `mod.Counter`, `realm` |
| Moving buildings and sounds of the day | Happenings, body keeper, `Voices` |
| Taxes, wages, trade, energy, factories, powder, fuel, fabric | `economy` |
| Forests, ore, coal, oil | `place`, `economy` |
| Rivers and their current, docks | `ground`, `mod.generation`, `place` |
| Roads, railways, bridges, tunnels, trains, riders | `rail`, `travel`, `work`, body keeper |
| Research, knowledge, eras, themes | `research`, catalogue, `Theme` |
| Guns, gun table, attachments, enchantments, gunsmith | Catalogue, `ballistics`, `economy.Market`, `mod.combat` |
| Recruitment, pay, supply, hospitals, upgrades of soldiers | `army`, `economy`, `people` |
| Soldier minds, brains, formations, morale, suppression, cover | `army` |
| Tanks, siege weapons, ships, submarines, carriers | `craft`, `motion`, `army` |
| Aircraft, helicopters, missions, paratroopers | `craft` (air base), `army` (missions), `motion` |
| Drone and guided missile with a remote view | `craft`, `Nearness` (two places), `motion` |
| Seats, seat requests, binoculars | `craft.SeatPlan`, `Keys` |
| Engine sounds, flames, impact marker, gunner view | Client, `ModelPlaces`, `ballistics` |
| Messengers, telegraph, radio, radar, data link, frozen panels | `news`, `travel` |
| Sieges, capture, occupation, raids, peace, prisoners | `war` |
| Help requests, battle plans, landings | `army` (commander), catalogue |
| Nether roads, portals, portal guard | `travel` (legs), `place`, `mod.combat` hooks |
| Sleep, fatigue, alarm | `people`, `army`, `clock` |
| Army map, horn, raised map, reports | Client map, order bar, view parts |
| Waystone in the square | `mod.compat` |
| Welcome message, hints, toasts | Happenings, client |
| Vehicle editor, structure export | `tools`, content pipeline |
| Release, version, changelog | `docs/releasing.md`. Not a part of this design. |

---

## 23. Decisions for the author

The document makes a decision for each point. These five have the largest effect, so examine them first:

1. **Three Gradle projects** in place of one with a test (5.1).
2. **Things with immutable parts, and codecs that are made automatically** (8.1, 8.2).
3. **One flight model** for player and computer (9.3).
4. **The plan of a cell is saved** at its first use (10.2).
5. **One battle with zones** in place of separate land, sea and air code (10.10).

After the approval, each of these becomes an ADR.

---

## 24. Audit of the present code

Date: 2026-12-31, commit `c2f5e4ec`. The code was read and counted. No test ran, and no code changed. Paths start at the package `civilizations`.

Size: 1,042 files with 96,200 lines in `main`, 223 files with 28,900 lines in `client`. 34 files have more than 400 lines. The largest hand-written class is `MapComponent` with 927 lines.

### 24.1 Were the statements correct?

| Statement | Result | What the code shows |
|---|---|---|
| Many own distance helpers | Correct, and worse | About 45. The same flat distance is written in `ShoreFire`, `Landings`, `ShoreThreats`, `SoldierSenses`, `Flight`, `HoverFlight`, `VehicleDriver`, `Voyages`, `SeaBattles`, `KingWar` and more. The cause is small: `Vec3d` has no flat distance between two points. |
| 6 tests of a loaded chunk | Correct, and much worse | 56 files. The same line is in 9 classes, and the loop over an area is in 4. The meaning is not always the same: `getChunkNow`, `hasChunk`, `isLoaded`, `hasChunksAt` and `areEntitiesLoaded` are different questions. |
| Several route searches | Correct | 10 searches. There are two classes with the name `RoadRoute` and two with the name `LevelGround`. |
| Two meanings of the ground height | Correct | `TerrainView.surfaceY` is the top block. `RailTerrain.groundY` is one block higher (`rail/WorldRailTerrain`). |
| Rules of a building site exist two times | Correct | `PlacementService.evaluate` examines other villages, rail reserves, foreign land and station tracks. `ConstructionOrders.build` does not. |
| Far kings build with no rules | **Wrong** | `GrowthService.runUnloadedNpc` uses `SiteSearch` and `PlacementValidator`. The difference that stays: it makes its own work list, does not clear the ground, and pays without `Cost.payAll`. |
| Movement checks exist three times | Correct | `MotionCheck`, `PilotCheck`, `RotorCheck` with the same constants and the same `isFinite`. |
| Two flight models for each kind | Correct | `WingMovement` and `PilotMovement`, `HoverMovement` and `RotorMovement`. Their landing, ceiling, fall and missing-land code is written two times. |
| Rules of a hit exist three times | **Wrong now** | `HitRules` is the owner. |
| Membership in 35 places | **Mostly wrong now** | `Members`, `Roles` and `Rights` are used. |
| Era name in six classes | **Wrong now** | 3 classes. |
| Shared random generators in the core | **Wrong** | The core uses seeds. |
| No division of the work over ticks | **Partly wrong** | `TickSlot` gives an offset to 19 handlers. About 20 others use `% INTERVAL` with no offset, and they use two different clocks. |
| Fields are lost in `copy` and `equals` | Partly | The old cases are repaired. One new case exists, see 24.2. |
| Effects of a building in the save become old | Correct | See 24.2. |
| Save in one tick | Correct | `CivSavedData` encodes the full state on the server thread. |
| Full view first, then the differences | Correct | `ViewSync.syncViewers`, each 10 ticks for each player with an open screen. |
| A hub class | Correct | `CivServer` has 61 public methods, and 111 files ask for it. |
| Text prefixes and test data in the game | Correct | `MESSAGE:`, `BLOCKER:`, `CLAIM:` in `PlacementPayloadHandler`. `brainsForTests` and `armiesOfTheLastTest` in `MilitaryState`. |

### 24.2 Errors that no document reports

Each one was found by reading. None was reproduced in the game.

**All eight are repaired** by the plan `docs/superpowers/plans/2026-12-31-code-health.md`, and each one has a test. The table shows the state before the repair. Error 8 was larger than the table says: the save also did not have the value.

The work on the payments found two more errors, and they are repaired also. A king got all the metal that he ordered, but paid only what he had. A king who could not pay for a flag planted it, and the new settlement was free.

| # | Error | Place | Result |
|---|---|---|---|
| 1 | **The first report of a cut-off settlement is made when somebody looks.** Only an open screen or a command updates the reports. | `sim/military/news/KnownVillages:41-45`, called by `realm/ViewSync` | If no messenger came before, a player who opens the screen on day 3 of a siege gets the truth of day 3 as "the last news". Also, a view changes the saved state. |
| 2 | **A failure of a background route search disappears.** There is no log and no answer. | `world/LandRoutes:59-61` and `82-84`, `military/craft/SeaWatch:57-60` | The army stays, and the player gets no message. The rail planner does this correctly (`RailRoutePlanner.compute`). |
| 3 | **A refund of a cancelled claim can lose wood.** It uses `add`, which stops at the capacity. All other refunds use `giveBack`. | `sim/kingdom/Claims:189` | This is against ADR 0101. |
| 4 | **Far battles stop by the clock of the computer**: 10 ms in a live tick, 200 ms in a jump. | `sim/military/battle/Battles:151-173`, `sim/Simulation:174` | With a large load, a battle ends at a different time on a slow computer. Law 3 is broken. The unit tests use no limit, so they do not see it. |
| 5 | **The effects of a finished building never change.** Only the end of a job, the founding of a settlement and damage write them. | `sim/Simulation:319`, `persist/StateCodecs:316` | New numbers in a data file have no effect on the buildings of an old world. |
| 6 | **The daily loss of reputation stays in memory after the world closes.** | `construction/BrokenBlocks:40` | In a single-player game, the count of one world can apply to the next one. A restart also deletes the count of the day. |
| 7 | **The test of the land for a telegraph pole examines two corners of four.** | `military/news/TelegraphPoles:84` | At a corner of four chunks, the code can load a chunk in the server tick. |
| 8 | **`Village.sameContent` forgets `factoryShare`.** | `sim/Village:144` | The effect is small, because the value is calculated each day. It shows that the lists by hand still fail, and no test compares the fields. |

### 24.3 Problems of structure that no document reports

**The core is one knot.** The core has 31 packages. 29 of them, with 587 of 600 classes, depend on each other in a circle. 64 pairs of packages use each other directly. Thus the packages are folders and not modules, and nobody can change one part and read only that part.

The cause is the full state. `CivWorldState` contains the records of all domains, and 157 classes of the core take it as an argument. 230 classes are in one circle of classes. A test on the import graph shows that small moves do not help: with `Simulation`, `Vec3d`, `Pos` and `PlayerRef` in packages of their own, the circle has the same size. Only smaller arguments remove it (rule 7 of 15.3).

**Two small types are at the wrong place.** `Vec3d` is in `sim.rail`, and 141 classes outside the railway use it. 13 classes import `Simulation` only for the length of a day.

**Payment copies the settlement.** `Cost.payAll` makes a full copy of the settlement, with all citizens and buildings, to examine if the price is possible (`sim/construction/Cost:22`). A list of goods is sufficient.

**The caller must remember `markDirty`.** 151 calls in 71 files. In a live world the clock marks the state each time that it advances, so a forgotten call is usually not visible. With parts and `put` (8.1), the mark is automatic.

**State in static fields.** About 50 static maps and lists in the server code hold data of players, levels or bodies. Each class registers its own clean-up for the end of the server. Error 6 is the case that forgot it.

**Each class makes its own gate for packets.** 12 classes make 13 `PayloadGuard`. The limit is thus for each class and not for each player. With gates by hand, one can be forgotten: `CraftLeave` has no limit (`military/craft/CraftDriving:43`). The other packets have one.

**Tools are in the game.** `military/bench` and the arena have 1,950 lines in `main`. They belong to `tools`.

### 24.4 Copies

A scan compared all methods with a body of 60 or more characters. It ignores the names of variables.

- 47 groups of equal methods in different files. 69 methods can be deleted.
- With a limit of 25 characters, it is 106 groups and 178 methods.
- The largest groups: `typeOf` in 8 packet files; the middle of an army in 5 methods and in 9 more places without a method; `columns` in 4 files; `yaw` between two points in 4; the length of a path in 3; the draw code of the gun scope and the binoculars in 2.

**After the plan of 2026-12-31**, the check of the build found 21 groups. It found 67 when it started. An examination of each of the 21 showed that 15 were real copies. They now have one owner each. The 6 that stay only look equal:

- Four groups are one short line that uses a list or a map of its own class: `get` of two registries, `of` of `GunPlaces` and `HighParts`, `register` of the craft and the shots, and `register` of two packets.
- One group gives three angles to a different method, and the results are different things: `CraftRotation.of` and `Attitude.of`.
- One group is the name of an enum value as a key, in 6 enums. An enum cannot have a common base class.

`config/architecture/copied-methods.txt` contains the 6. The check compares full methods. It does not find a copy that is a part of a longer method.

This confirms the first idea of this document: **the copies are small.** No large class exists two times. A copy detector with a limit of 60 tokens finds only a few of them. The forbidden calls of 15.2 find more.

### 24.5 What is correct already

A new design must keep these:

- The core has no import of Minecraft, Fabric or the server code. There is no exception.
- 2,822 unit tests and 788 game tests.
- A file that cannot be read stops the server and stays unchanged (`CivSavedData.load`).
- A late route examines the army again before it starts a march (`KingWar.start`, `Raids`, `Landings`).
- The rail planner gives typed answers and catches its failures.
- `HitRules`, `Members`, `Rights`, `BodyLimit`, `RecipeStep` and `TickSlot` are first forms of the owners of section 6.

**Still open:** the client was scanned for copies and static state, but its screens and renderers were not read in full. The world generation and the mixins were not examined. The end of a kingdom or a settlement was not followed through all records. No speed was measured.
