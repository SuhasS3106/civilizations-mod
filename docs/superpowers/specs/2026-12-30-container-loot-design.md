# Loot in the containers of a town: design

Date: 2026-12-30. Status: approved by the author in chat, and built. The decisions are in [ADR 0120](../../adr/0120-loot-in-containers-and-the-price-of-a-broken-one.md).

## Purpose

The buildings of a town have chests and barrels, but they are all empty. A player who takes from a town container loses reputation, but there is nothing to take. Loot makes a town look used, and makes theft a real choice: useful items now, or the trust of the town.

## Goals

- The chests and barrels of a town have items.
- The items agree with the building. A gunsmith has gun parts. A library has books.
- The items, the quantities and the slots are random.
- The loot is worth a theft, but it is worth less than the price of the building.
- A player who breaks a full chest pays more than a player who opens it.

## Not in scope

- Containers do not fill again with time.
- Furnaces, smokers, brewing stands, bookshelves, lecterns and other blocks stay empty.
- The goods of the town (`Stockpile`) stay separate. A theft does not decrease them.
- The structure templates do not change.

## Must not occur

- A player builds cheap houses, empties them and demolishes them for a profit.
- A player loses reputation for the items in a chest that a player put in the town.
- The mod puts loot in a container that has items, or puts it there two times for the same level.

## Decisions of the author

| Subject | Decision |
|---|---|
| Value | Worth the risk of a theft. |
| Own town | A new king can empty the containers of the own town for free. This is a motivation. |
| Type of items | They agree with the building. The gunsmith and the arsenal have gun parts. |
| Random | The items, the quantities and the slots are random. |
| Break a chest | It costs 5 for each item in the chest. This document reads "item" as "stack". The author saw this reading in chat and did not object. |
| Fill again | No. Only once. |

## When a container gets loot

1. **Generated towns.** World generation gives loot to each chest and barrel of each building that it places.
2. **New buildings.** When the builders complete a building, its containers get loot. This applies to towns of players and of computer kings. The rule is necessary, because a generated town has no gunsmith and no arsenal.
3. **Upgrades.** When the builders complete a higher level, each empty container of the building gets the loot of the new level. A container that has items, or loot that no person opened, does not change.

These rules also apply:

- Each level of a building gives loot one time only. The saved data must keep this after a restart.
- The loot arrives after the last block of the building is in the world. If the land is not loaded, the loot waits until it is loaded.
- A container that a repair puts back is empty.
- If an upgrade removes a container, its contents fall on the ground, as they do now.
- Buildings that are complete before this change stay as they are. Their next upgrade gives loot. A part of an old town that the world generates later has loot.
- A template that has no loot list stays empty. This is not an error.
- The commands that show or export structures give no loot.

## Price of a theft

| Act of a player | Price now | New price |
|---|---|---|
| Take items from a town container | 5 for each visit | 5 for each visit |
| Break a container of a building that has items | 1, with a daily limit of 5 | 5 for each stack in the container, without a daily limit |
| Break an empty container of a building | 1, with a daily limit | No change |
| Break a container that is not part of a building | 1, with a daily limit | No change |

- Equal items count together as one stack, up to the usual size of a stack. 32 bread are one stack, in one slot or in some slots. Minecraft divides loot between slots at random, thus a count of the slots gives a price that is too high.
- The price for each stack uses the option `takeFromContainer`. If an owner of a server changes that option, both prices change.
- The price for the stacks replaces the price of the broken block. The player does not pay both.
- A container is part of a building if the template of the building has a chest or a barrel at that position.
- Members of the kingdom pay nothing, as now.
- **War:** a player whose kingdom is at war with the owner pays nothing to take items or to break a container. Now, a take in a war costs reputation. This changes.
- **Alliance:** an ally pays for the stacks and for a take. Without this rule, an ally could break the chests for free. Other blocks stay free for an ally.

A town gives a warning at -30 and becomes hostile at -60. A neutral player who breaks a chest with 6 stacks thus gets the warning immediately.

## Loot

Each building has a loot list for each level. The chest and the barrel use the same list. The variants of a house use the same list.

| Building | Usual items | Rare items |
|---|---|---|
| House | Bread, vegetables, wool, candles, string, a few crowns | A basic tool |
| Town hall | Crowns, paper, books, maps, candles | Gold ingots, a name tag |
| Town square | Bread, apples, vegetables | A few crowns |
| Warehouse | Logs, coal, iron ingots, wheat, leather | A block of iron |
| Library, university | Books, paper, ink, feathers | An enchanted book |
| Laboratory, hospital | Glass bottles, brewing ingredients, bandage items such as wool and paper | Potions, a golden apple |
| Gunsmith | Gun barrels, flintlocks, gun stocks, paper cartridges, iron ingots | A long barrel, a heavy stock, a ring sight, a finished musket or pistol |
| Arsenal | Gunpowder, paper cartridges, iron ingots, bayonets | A gun barrel, a flintlock |
| Gunpowder factory | Gunpowder, charcoal, paper | A block of coal |
| Army camp, field camp, bunkhouse, outpost | Bread, cooked meat, arrows, leather | An iron sword, a shield, a horn |
| Siege workshop, shipyard, dock | Planks, rope items such as string and leads, iron ingots, fish at the dock | A compass, a spyglass |
| Stable | Wheat, apples, leather, leads | A saddle, horse armour |
| Coal mine, lumber camp, mining camp | Coal, logs, raw iron, torches | An iron pickaxe or axe |
| Refinery, steelworks, vehicle works, aircraft works | Iron ingots, copper ingots, redstone, coal | A block of iron. At the aircraft works also a phantom membrane |
| Fuel works, oil well | Coal, buckets, glass bottles | A blaze rod |
| Electronics factory, radio mast, radar station, telegraph office | Redstone, copper ingots, paper, quartz | A comparator, a clock |
| Train station, rail depot, supply depot | Rails, coal, bread, paper | A minecart, a few crowns |
| Airfields, helicopter pad, balloon site | Fabric, leather, iron ingots | A phantom membrane. The parachute of the mod is not an item |
| Guns, forts, trenches, bunker, missile site, anti-aircraft post, wall tower | Paper cartridges, gunpowder, bread | Iron ingots |
| Portal building, portal guard | Obsidian, bread, gold nuggets | An ender pearl |

Rules for the lists:

- A usual container has 2 to 6 stacks. Some have only 1. A lucky one has up to 8.
- A higher level gives more stacks and a better chance of the rare items.
- A finished gun is in approximately 1 of 20 containers at level 1 of the gunsmith, and in 1 of 10 at level 3. It must work the same as a gun that a player makes.
- The average number of crowns in all containers of one new building is at most one quarter of the crowns that its level costs.
- The items that have a price at a trader of the mod also count. Their average value and the crowns together are less than the crowns that the level costs.

**Limit of the current templates:** the library has no chest and no barrel at levels 2, 3 and 5, and the power station has none at any level. They thus get no loot. A level 1 or level 4 library does. If the author wants loot there, a later change can add a barrel to these templates.

## Approaches

1. **One loot list for each building, with the loot system of Minecraft (selected).** The system already makes the items, the quantities and the slots random. It decides the contents at the first use. The lists are data files, thus a change of the odds needs no code.
2. Items in the structure templates. Each copy of a building would have the same loot. The author does not want this. `TemplateLoader` also keeps only the block states and drops other block data.
3. A new loot generator in the mod. It could use the wealth of the town, but it is much more code for a small gain.

The era has no separate rule. The buildings of a later era exist only after the research, thus their lists agree with the era.

## Instructions for the builder

- Put the lists in `data/civilizations/loot_table/containers/<building>/level_<n>.json`. Bake them from `src/main/loot/containers.txt`.
- World generation places the blocks in `SettlementDecorator`. Builders place them with `BlockApplier`. Both must give the loot table to the container. `RandomizableContainer` has the necessary functions.
- `Simulation.complete` ends a job, but the last blocks can still wait in the `backlog` of the village. Do not give the loot before they are placed.
- `sim` code does not use the world. Keep the record of the loot that is due in `sim`, and the change of the container outside it.
- Minecraft drops the contents when the block breaks. Count the stacks before the break. If the break does not occur, there is no price.
- A container that no person opened has a loot table but no items. Make the items before the count, so that the player pays for the items that fall.
- The rule for a war applies in `ContainerWatcher` and in `BrokenBlocks`. Use one function for both.
- Write an ADR for the price of a broken container. It changes the rules around ADR 0023.

## Tests

- Unit test: each template that has a chest or a barrel has a loot list, and each list has a template.
- Unit test: a level gives loot one time, also after the state is saved and loaded.
- Game test: a generated house and a completed gunsmith have loot of the correct list.
- Game test: an upgrade fills an empty container and does not change a full one.
- Game test: a repaired container is empty.
- Game test: the prices of each row in the table above, for a stranger, a member, an ally and an enemy in a war.
- Game test: a player who breaks a chest that a player placed pays only the price of a usual block.
- Game test: each list gives items in 1000 attempts, obeys the limit of the stacks and obeys the limit of the value.
- Game test: a gun from the loot can fire.
- Playtest by the author: a new village, a gunsmith at each level, a theft and a broken chest.

## Accepted gaps

- A hopper that a player puts below a container takes items without a price (ADR 0023).
- TNT that a player places can break a container without the price for the stacks. The weapons of the mod do not break containers (ADR 0109).
- A visitor who puts own items in a town container and takes them later pays for the take, as now.
