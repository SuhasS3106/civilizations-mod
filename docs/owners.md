# Owners of shared helpers

Each question has one owner. Before you write a helper, look here. The rules are in `CLAUDE.md`, and the reason is in ADR 0123.

A path starts at `io/github/suhass3106/civilizations/`. A test examines that each owner exists.

## The core

| Question | Owner | Do not write |
|---|---|---|
| How far is it on the ground? | `sim/rail/Vec3d` `horizontalDistance`, `sim/Pos` `horizontalDistance` | `Math.sqrt` or `Math.hypot` of two differences |
| In which direction is it? | `sim/rail/Vec3d` `yawTo` | `Math.atan2` of two differences |
| Which block, which column, which middle of a block? | `sim/Pos` `containing`, `column`, `columns`, `middle` | `Math.floor` three times, `+ 0.5` |
| Which cell of a grid is it? | `sim/world/Grid` | A private `cellKey` |
| How do I put two numbers into one key? | `sim/world/IntPair` | `<< 32` |
| How long is a day or a second? Which day is it? | `sim/Time` | `24000` |
| Where is the middle of an army? Who are its soldiers? | `sim/military/Armies` `middle`, `soldiers` | A loop that adds positions |
| Is this soldier alive? | `sim/military/Soldier` `isAlive` | A comparison with `DEAD` and `MISSING` |
| Which settlement has this number? | `sim/Villages` `byId` | A filter on `state.villages` |
| Which kingdom has this number? Which kingdom owns this settlement? | `sim/kingdom/Kingdoms` `byId`, `of` | A filter on `state.kingdoms` |
| Which towns does a kingdom have? | `sim/kingdom/war/Occupation` `towns` | A filter on the kind of settlement |
| Does this settlement have this building? How many citizens live in it? | `sim/Village` `hasBuilding`, `livingCitizens` | A filter on `buildings` or `citizens` |
| How does a citizen move to a different settlement? | `sim/Citizens` `move` | `remove` and `add` on two lists |
| Are we at war with the owner of this settlement? | `sim/military/Wars` `isAtWarWithOwner` | A private `isEnemy` |
| Which stores can an army or a craft use here? | `sim/military/march/Supply` `stores` | A search through the links |
| Can this settlement pay? Pay it. Give it back. | `sim/construction/Cost` `canPayAll`, `payAll`, `giveBackAll` | `withdraw` without a look at the balance |
| Which effects does a building have? | `sim/construction/BuildingEffects` | A saved copy of the numbers |
| Which block is in this text? | `sim/construction/BlockNames` `id` | `indexOf('[')` |

## The server

| Question | Owner | Do not write |
|---|---|---|
| Is this land loaded? | `world/LoadedLand` | `hasChunk`, `hasChunkAt` |
| Is the land around a settlement loaded? | `construction/WorldRoads` `isScanAreaLoaded` | A second margin |
| How do I do work on a different thread? | `world/Background` `compute`, `answer`, `pool` | `new Thread`, `Executors`, `CompletableFuture`, `server.execute` |
| How do I change between `Vec3` and `Vec3d`? | `world/Vectors` `of` | A private `toSim` or `toWorld` |
| Which block state is in this text? | `construction/BlockStrings` `parse`, `known` | A call of `BlockStateParser` |
| What is the type of a packet? | `network/CivPayloads` `typeOf` | `new CustomPacketPayload.Type` |
| Which `CivServer` has this command? | `command/CivCommands` `civ` | `CivServer.get(context.getSource().getServer())` |
| What does a request of a player answer? | `realm/BuildActions` `done`, `fail` | `new ActionResult` |

## The client

| Question | Owner | Do not write |
|---|---|---|
| Which colours does a craft or a gun show on the screen? | `client/hud/HudColours` | The number of a colour |
| How do I draw a scope or a cross? | `client/hud/ScopeOverlay`, `client/hud/HudCross` | `fill` four times |
| Does the player type text now? | `client/screen/TextFocus` | A look at the focus handler |
