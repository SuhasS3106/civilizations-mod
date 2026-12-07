# Civilizations mod: vision

Status: agreed in conversation on 2026-12-06. This is the big picture across every layer. Each layer gets its own design doc before it is built. The first one is [the playable slice](2026-12-06-civilizations-slice-design.md).

## The idea

A Minecraft (Java, Fabric) mod where the player rules a civilization instead of building everything by hand. NPC citizens farm, mine, clear land and forests and build. The player leads: earns a village's trust, is crowned, sets priorities and budgets, and watches the society grow through the eras, from medieval villages to an industrial network of towns linked by rail and sea.

With one player, the player is king. With several players (later), players form competing factions and decide inside each faction by voting.

## Who it's for

Built for the author first, released publicly later (Modrinth/CurseForge). Every layer is polished to a public standard, but configs, broad mod compatibility and licensing come closer to release.

## Pillars

1. **Rule, don't grind.** The player decides what gets built and where. Citizens do the labour. Construction takes as long as the labour takes, never a countdown timer.
2. **A living society.** Citizens have jobs, needs and opinions (approval). They work together and visibly build their town.
3. **The world matters.** Rivers, ore deposits, forests and coasts shape where villages thrive and what they can do.
4. **Progress through eras.** Medieval → industrial and beyond. Eras unlock buildings, better mining, trains, docks. The UI's look changes with the era. Its layout and controls never do.
5. **The world keeps going.** Villages far from any player keep running as numbers (food, taxes, construction progress). Come back and the work is done.
6. **Finished, not placeholder.** UI and visuals are a first-class goal.

## Systems across all layers

Each item says where it lands: **slice** (first build), or **later**.

### Kingdom and villages

- Data shape from day one: kingdom → villages → buildings and citizens. (slice)
- Earn a village's crown through reputation (trade, repairing iron golems, killing mobs on the surface in the village area), or instantly by defending a raid (Hero of the Village). (slice)
- Commissions: tasks villagers post that raise reputation. (later)
- Rule several villages. (later)
- Village centre (the bell, then the town hall) and a build radius that grows with the town hall's level. (slice)
- **Relocation:** move a village, for example closer to a river. It's expensive and deliberate. Its speed depends on the era's travel capability (walking, carts, rail) and on the resources it takes. For each relocation the player chooses whether the old site is demolished and rebuilt at the new one (partial refund, rebuild costs money and labour) or left as a ruin. (later; the slice's data model must allow it)
- Villages grow on their own as the economy grows, by planning new construction sites. (later; the slice uses player placement)

### Construction

- Buildings come from structure templates and have levels. Upgrading is a construction job. (slice)
- Every new site is first cleared, including a buffer around the footprint so villages don't get cramped, then levelled, then built block by block. (slice)
- Demolition is punished: it costs money, labour and approval, and returns only part of the materials. (slice)
- Costs are a list of requirements. Money is the first kind. Materials, labour and more come later without reworking the system. (slice: money only)

### Economy

- Treasury (a number) plus a physical coin item you deposit and withdraw at the town hall. Emeralds can be exchanged for coins. (slice)
- Daily taxes per citizen. Employed citizens pay more. A tax-rate setting trades income against approval. (slice)
- **Property value:** every x/z position has a value, like real estate, based on proximity to amenities, power, water, transport and so on. It's calculated on request, not stored. A surveyor tool checks an area. The world map shows a low-resolution approximate heat map. Property value feeds taxes. (later; the slice has the hook)
- Real material supply chains: stockpiles, hauling, materials as building costs. (later; the slice keeps a stockpile of cleared items)

### Citizens

- Our own citizen entity, converted from vanilla villagers at the crowning. Vanilla look in the slice, swappable for a new look later. (slice)
- Jobs set by targets ("3 builders, 4 farmers"), with manual override per citizen. (slice)
- Approval from food, beds, jobs, taxes and events. Low approval brings strikes, then emigration. Losing the crown to revolt comes later. (slice without revolt)

### World generation (later)

- Rivers with a direction of flow toward the ocean. Water wheels use that flow for power. How "real" the flow is (gentle current vs actual flowing water) is **not yet decided**.
- Ore-rich deposits, each holding a single ore (an iron field, a tin field), including new ores (aluminium, tin, ...).
- Bigger, better villages with farm fields large enough to feed the population.

### Industry and transport (later)

- Mines that start small and inefficient, and grow bigger and more productive with each era.
- Water wheels.
- Trains, track blocks and stations. A station is funded from the budget, becomes a construction site, and citizens flatten and build it. Rails link villages and important places: forests, mines, coasts.
- Docks, boats and sea trade.

### Eras (later)

- The era advances when the average building level reaches a target and certain key buildings exist.
- The slice starts and stays in the medieval era. The era is still stored, so the UI theme can key off it.

### Multiplayer (later)

- Factions: competing civilizations.
- Voting inside a faction replaces the single ruler.

### World map (later)

- Every village in your faction, faction borders, roads and rails, and the property value heat map.
- Optional JourneyMap integration (it has an overlay API). Our own map screen covers the core features.

### Player tools

- A rebindable key opens the royal screen from anywhere. (slice)
- `/civ` debug commands to fast-forward everything. (slice)
- A short guided tutorial on first crowning. (later; the slice has hint pop-ups)

## Technology decisions

- **Loader:** Fabric. **Minecraft:** 26.2 for now, because owo-lib has no 26.3 release yet. Move up when it ships. Java 25.
- **Dependencies:** Fabric API and owo-lib (UI, config, networking helpers). No other gameplay mods. A model library such as GeckoLib may be added later for animated trains and water wheels.
- **Everything else is our own:** trains, tracks, water wheels, citizens. No Create dependency.

## Build order

1. **The playable slice**: see its design doc.
2. Proposal for after the slice, to be confirmed then: village growth and relocation → world generation (deposits, better villages, rivers) → economy depth (property value, supply chains) → eras and mines → trains and stations → factions, docks and sea trade, world map.

## Open questions (not blocking the slice)

- River flow realism (gentle current vs real flowing water).
- UI visual direction. The current lead is the "medieval scroll" concept: wooden rollers, torn parchment, ribbon bookmarks for sections, wax-seal buttons, a hand-inked map. It isn't approved yet. Revisit before UI polish.
- Java package name (for example `io.github.<github-name>.civilizations`) and a public mod name clash check.
