# Railways: track network, construction and trains

## Intent

The player connects the stations of a kingdom with rail lines. The builders of a village build each line through the real terrain. They dig cuttings and tunnels, and they build embankments and bridges. Trains then carry goods, citizens and players between the stations.

A line can be very long. The mod must never load or force a chunk to plan, build or run a line. The simulation keeps the state of the line and of the trains. The world shows that state only where chunks are loaded.

## Current state

- The train station template has 5 levels. Its tracks are vanilla rails on layer 1. They run east-west through the full width of the template. Level 1 and level 2 have 1 track, level 3 has 2, level 4 has 3, and level 5 has 5.
- The track rows move between levels (level 1: row 2; level 5: rows 8, 11, 23, 26 and 29). The width grows from 17 to 53.
- `TrainEntity` is a `PathfinderMob` with the animation states `IDLE`, `WALK`, `RUN` and `BELL`. The state comes from its movement.
- `WorldExecutor` applies the backlog of a village in order. It stops at the first item in a chunk that is not loaded.
- Only a village has a treasury. A kingdom has no treasury.
- The mod registers no custom blocks.

## Goals

1. The player orders a line between two stations of the same kingdom. A planner finds a route that goes around oceans and keeps a gentle grade.
2. Builders build the line. Near a player, the builders do the work in view. Far from players, the line advances in the simulation and the blocks appear when the chunks load.
3. The line changes the terrain smoothly. It uses cuttings, tunnels, embankments and bridges. The track bed rises in steps of 1/16 of a block.
4. The client draws smooth rails along the curve of the line.
5. Trains run in the simulation at all times. A train shows as an entity only where entities tick.
6. Trains carry goods between the stockpiles of villages, and citizens who move house. Players can ride a train.
7. An upgrade of a station never breaks a line.

## Non-goals

- Two tracks on one line. Passing places and signals other than edge reservation.
- Routes with more than two stations. Goods that change trains.
- Fares, freight fees and tolls. Negotiation with other nations.
- A train crew job.
- A kingdom treasury.
- Lines in the Nether or the End.
- A block with an angled top face.
- Visible cargo on wagons.

## Anti-goals

- Do not load or force a chunk for rail work.
- Do not put rail work items into `village.backlog`.
- Do not save train entities to chunk data.
- Do not import Minecraft, Mojang or Fabric types in `sim/`. `CoreIsolationTest` enforces this.
- Do not remove player blocks. A line never opens a container that a player built.
- The track render must not cost more frame time than the placement ghost.

## Approaches

| Question | Approach | Decision |
|---|---|---|
| Network model | A list of routes, each from station to station | Not selected. An upgrade of a station breaks its routes. |
| | A graph of nodes and edges, with fixed junction points outside each station | Selected. |
| Rails | Vanilla rail blocks | Not selected. They turn only in steps of 45 degrees and climb only 1:1. |
| | Rails drawn by the client along the curve | Selected. |
| Track bed height | Full blocks and slabs (steps of 1/2) | Not selected. The steps show at a gentle grade. |
| | A layer block with steps of 1/16 | Selected. |
| | A block with an angled top face | Not selected. It needs a custom model loader. Possible later. |
| Train entity | `PathfinderMob` | Not selected. It brings AI, health, pushing and saving. |
| | Plain `Entity`, not saved | Selected. |
| Trains on one track | One train shuttles on each line | Not selected. It allows too few trains. |
| | Edge reservation | Selected. |

## Design

### Package boundaries

- `sim/rail` contains plain Java only. It holds all saved state and all rules that must be deterministic:
  - value types: `Vec3d`, `CardinalDir`, `ChunkKey`;
  - curve math: `CubicBezier3D`, `RailSpline` and `RailSplineFitter`;
  - state: `RailNetwork`, `RailNode`, `RailEdge`, `TrainState`;
  - rules: building progress, train movement, loading and unloading.
- `rail/` is the world layer:
  - `StationPorts`, `RailRoutePlanner`, `RailVoxelizer`, `RailWorkQueue`, `RailConstructionService`, `RailOrders` and `TrainBodies`;
  - the codecs in `StateCodecs`.
- `client/rail` holds `RailTrackMesh` and `RailTrackRenderer`.

### Network

- A `RailNode` is a fixed point in the world. Each station has two nodes, one at each end of its tracks.
- A `RailEdge` is one curve between two nodes. An edge has one of two kinds:
  - **Main edge.** The player orders it, and builders build it. It can be very long.
  - **Throat edge.** The station owns it. It connects a node of the station to one platform track. Each platform track has one throat edge at each end.
- A switch is the choice of the next edge at a node. The train selects a free platform when it enters the throat.
- A junction in the middle of a line is one more node. The model needs no other change for it.

### Stations and junction points

- `TemplateLoader` finds the track ports of a template. A port is a rail cell on layer 1 whose next cell along the rail is outside the footprint. The loader rotates each port, with its position and its outward direction, in the same way as the entrance. `Template` stores the list of `TrackPort` values.
- `StationPorts` gets the template id from the level definition of the building, as `PlacementService` does. It then calls `Templates.get(id, building.rotation())` and adds `building.origin()`. It does not rotate a second time.
- The two nodes of a station come from the level 5 template. Each node is 40 blocks past the end of the level 5 tracks, on the track axis, at the centre of the level 5 group of tracks. The mod calculates the nodes once, when the player places the station, and saves them. An upgrade never moves a node.
- The throat area between the station and its nodes belongs to the station. `PlacementValidator` treats it as part of the station, so no building or road can be placed in it.
- An upgrade replaces the throat edges with new edges to the new platform tracks. The main edges do not change.
- The mod builds the throat edges automatically when the construction job of the station completes. No builder labour is needed. The cost of the station level pays for them. Their work items go through `RailWorkQueue`, like the items of a main edge, so the work waits for loaded chunks. A throat edge becomes `ACTIVE` when all its chunks are placed.
- At an upgrade, the mod first removes the `rail_bed` blocks of each old throat edge that the new level does not keep. Then it builds the new throat edges. Cuttings, embankments and bridges of the old throat edges stay.
- The mod blocks an upgrade while a train is docked at that station or on one of its throat edges.
- The mod blocks a demolition of a station for the same reasons.
- When the player demolishes a station, the mod removes its throat edges. Its main edges stay as dead track with no owner.

The throat length of 40 blocks is a first value. The first test must confirm that the S-curves to the outer level 5 tracks are not too sharp.

### Orders and cost

- The player orders a main edge between two nodes in the same kingdom. The edge starts with the status `PLANNING`. The mod charges nothing at this point.
- When the planner finishes, the edge becomes one of these:
  - `FAILED` if no route exists, for example because an ocean is in the way. The mod charges nothing and tells the player why.
  - `BUILDING` if the ordering village can pay. The cost comes from the length and from the amount of bridge and tunnel work. The mod charges it through `CoinsCost`.
  - Refused if the village cannot pay. The mod removes the edge and tells the player.
- When the world loads, every edge that is still `PLANNING` goes back to the planner.
- During building, the edge can become `BLOCKED` (see "Terrain shaping"). The edge stores the position of the block in the way.
- When the line is complete, the status becomes `ACTIVE`.

The statuses of a main edge are `PLANNING`, `BUILDING`, `BLOCKED`, `ACTIVE` and `FAILED`.
- A cancelled edge stays as dead track up to its built distance. The mod gives no refund.

### Planner

- `RailRoutePlanner` runs on a pool of 2 daemon threads that `CivServer` owns. Game tests give it an executor that runs the task on the calling thread.
- Before the task starts, the planner takes the `ChunkGenerator`, the `RandomState` and the height accessor. It loads no chunk.
- The route starts and ends with 16 straight blocks out from each node, along the track axis.
- The search is A* on a grid of 16 blocks. For each cell it reads `getBaseHeight` with `WORLD_SURFACE_WG` and `getNoiseBiome`:
  - An ocean cell (`BiomeTags.IS_OCEAN`) is closed.
  - A river cell (`BiomeTags.IS_RIVER`) has an extra cost for a bridge.
  - A grade up to 1:16 has no extra cost. A grade up to 1:10 has an extra cost. A steeper grade needs a cutting, a tunnel, an embankment or a bridge, and that work has a cost.
  - A sharp turn has a cost.
  - The footprints and throat areas of all villages are closed.
  - The cells near every existing edge are closed, so a new line never crosses an existing line.
  - `WORLD_SURFACE_WG` gives the water surface, not the river bed. The planner therefore sees a river at its water level. The voxelizer finds the real depth.
  - A search area limit and a maximum route length stop the search. The edge then becomes `FAILED`.
- `RailSplineFitter` simplifies the path, smooths the heights and fits the curve:
  - A simplified chord must not cross an ocean cell.
  - The height of each point moves toward the ground. A deep cut has a higher cost than a low fill.
  - The grade is never more than 1:10.
  - The curve radius is never less than 24 blocks.
  - The grade changes gradually at the top and the bottom of a hill.
  - The segments are C1-continuous cubic Bézier curves from Catmull-Rom points. The first and last tangents follow the track axis at the nodes.
- When the server stops, the pool stops. A result that comes back after the stop is ignored. The callback uses its own `CivServer` reference and never calls `CivServer.get`.

### Terrain shaping

`RailVoxelizer` works on one chunk and one distance window of one edge. It reads the real terrain, because the chunk is loaded.

It works column by column. For each block column in the band near the track:

1. Find the nearest point on the curve, measured horizontally.
2. This gives the side offset `d`, the track height `y` and the distance `s`.
3. Decide every block of the column from `d` and `y`.

This gives no holes and no double work on diagonals and curves.

For each column, `gap` is the ground height minus the track height. Each column then gets one of these cases:

| Case | Condition | Work |
|---|---|---|
| Cutting | ground 1 to 6 blocks above | Open trench. The side slopes go out 1 block for each block up. Grass layer on the slope tops. |
| Tunnel | ground more than 6 blocks above | Clearance 3 wide and 4 high. Stone brick lining, timber ribs, and a lantern every 10 blocks. A portal at each mouth. |
| At grade | ground level with the track | Track bed only. |
| Embankment | ground 1 to 4 blocks below | Fill with a stone core and a dirt and grass layer outside. The side slopes go out 1 block for each block down. |
| Bridge | ground more than 4 blocks below, or water | Stone brick deck with side walls, and a lantern every 10 blocks. A pier every 12 blocks reaches down to solid ground. |

Extra rules:

- The track bed top is `floor(16 * y) / 16`. It is never above the curve.
- Every gravity block next to the clearance becomes lining. Ballast goes only on solid blocks.
- Wherever a fluid touches the clearance, the voxelizer places lining.
- A pier has a maximum height. A gap deeper than that limit gets a cost in the planner. The planner avoids it when it can.
- The planner reads noise heights, so the voxelizer can still find a gap deeper than the limit. Then the pier stops at the maximum height and the deck gets an arch at that point. The edge never stops because of a deep gap.
- The voxelizer may remove only blocks in the new tag `civilizations:rail_removable`. That tag holds:
  - natural ground and `#minecraft:base_stone_overworld` (stone, granite, diorite, andesite, tuff and deepslate);
  - ores;
  - logs, leaves and plants;
  - snow and ice;
  - cave blocks: dripstone, calcite, amethyst and cobwebs.
- The voxelizer may also remove wood blocks, fences and rails that are inside a mineshaft piece. It checks this with `level.structureManager()`. A tag cannot do this, because it cannot tell mineshaft planks from player planks.
- If the voxelizer finds any other block, the edge becomes `BLOCKED`. The edge stores the position of that block, and the notification to the player gives that position. Blocks of strongholds and ancient cities also give `BLOCKED`.
- A `BLOCKED` edge is checked again when the chunk with the stored position loads. The realm screen also has a "resume" button. If the block is gone, the edge goes back to `BUILDING`.
- The work order must look correct:
  - In a tunnel, the work goes forward in `s` order, from the top of each slice down, and then the lining.
  - On a bridge, the deck goes out from the last built part.
  - An embankment fills from the bottom up.

### Layer blocks

The mod adds three blocks, its first custom blocks:

- `civilizations:ballast_layer` for the track bed;
- `civilizations:stone_brick_layer` for tunnel floors and bridge decks;
- `civilizations:grass_layer` for embankment and cutting tops. Its grass colour comes from the biome.

Rules for each block:

- The property `layers` goes from 1 to 16. Each layer is 1/16 of a block high.
- The collision shape is `box(0, 0, 0, 16, layers, 16)`. The collision is the same as the visible shape.
- The block does not fall.
- The block properties use `forceSolidOn()`. Without it, Minecraft treats a thin block as not solid, and flowing water removes it, as it removes snow layers.
- The block cannot hold water. The voxelizer never puts the track bed in water, because water always gives a bridge.
- `isValidSpawn` returns false, so mobs cannot spawn on the track bed.
- At 16 layers the block is full and hides the faces of its neighbours. Below 16 it does not hide them.
- The block has no item. Mining drops nothing. Only builders place it.
- All three blocks are in the tag `civilizations:rail_bed`.

A generator writes the 48 model files and the blockstate files. The generated files are committed. A test fails when a file does not match its generator. This follows the same method as the templates (ADR 0003).

### Construction

- A builder can have a rail assignment on its `Citizen` record. A rail builder works on one main edge.
- `Simulation.advance` gives the labour of rail builders to the built distance of their edge. Town builders keep working on `constructionQueue.get(0)`. These places count only town builders:
  - `Simulation.continuousStep`;
  - `BuilderDispatch.builders`;
  - the builder count in `WorldExecutor`.
- The spawn spot of a rail builder's body is a camp next to the frontier of its edge. Its body near the village is removed. `StayInVillageGoal` does not apply to a rail builder.
- Near a player (`visibleRadius`), the work items at the frontier go to `BuilderDispatch` and `BuildTaskGoal`. The builders stand on the part they built last. A pier that is deeper than `builderReach` uses `ScaffoldingSupport`, or it is built without animation.
- Far from players, the built distance advances in the simulation only.
- The mod clears the rail assignment of a builder in these cases:
  - the edge becomes `ACTIVE`, `FAILED` or `BLOCKED`;
  - the player cancels the edge;
  - the owning village is no longer ruled.

  The camp body of that builder is then removed. A new body appears near the village after the respawn delay.

### Lazy realization

- Each edge stores a chunk index: a list of `(chunkKey, sMin, sMax)`. A chunk can have more than one entry if the curve comes back into it.
- Each edge stores `chunkStampedTo`: for each entry of the chunk index, the distance up to which the blocks are placed. The key is the entry, not the chunk. A chunk that the curve enters twice has two entries, so the second pass through the chunk is never skipped.
- Each tick, `RailConstructionService` finds the loaded chunks where `chunkStampedTo` is less than the built distance inside that chunk. It voxelizes the missing window and puts the items into `RailWorkQueue`.
- `RailWorkQueue` keeps one bucket for each chunk. A bucket of an unloaded chunk blocks nothing else. `WorldExecutor` empties the queue with the same shared budget as the village backlogs.
- The mod updates `chunkStampedTo` only after it places all items of the bucket. The queue is not saved. When the world loads, the mod builds the queue again from `chunkStampedTo` and the built distance.
- The mod never places blocks inside the `CHUNK_LOAD` callback. The callback only marks the chunk for the next tick.
- When `chunkStampedTo` of an entry reaches the `sMax` of that entry, the mod never runs the voxelizer on that entry again. The voxelizer reads the real terrain, so a second run after a player changed the terrain can give different blocks.
- Repair is for the track bed only. When a chunk loads, the mod places the `rail_bed` blocks of the built window again. Their heights come from the curve alone, so this is deterministic. `WorkApplication.decide` skips blocks that are already correct.
- A repair never makes an edge `BLOCKED` and never stops an `ACTIVE` edge. If a repair cannot place a block, it skips that block.

### Track use

- Each edge is a block section. A train may enter an edge only when no other train holds it.
- A station holds as many trains as it has platform tracks.
- A platform track is free only when both of its throat edges are free. A train always holds both throat edges of its platform track, and it releases both.
- Before a train departs, it reserves the main edge and a free platform track at the destination (both throat edges), all in one step. If it cannot reserve all of them, it reserves nothing and waits. The origin platform track stays reserved until the rear of the train passes each throat edge.
- Lines at the two ends of one station share the platform tracks of that station.
- A line between stations A and B has at most `platforms(A) + platforms(B) - 1` trains. Then at least one platform is always free, so a train can always move. Without this limit, two trains at two stations with one platform each wait for each other forever.
- A main line can cross a village road as a level crossing. A line can never cross another line.
- A train pushes mobs, citizens and players out of the way. It does no damage.

### Trains

- The player buys a train at a station and assigns it to a line between two stations. The train shuttles between them.
- A train has a list of cars:
  - one locomotive;
  - wagons, which carry goods;
  - coaches, which carry passengers.
- `TrainState` holds the id (an `int`), the list of edges of its route, `distance`, `velocity`, `phase`, the cars, the cargo, the passengers and `maxDistance`.
- The phases are `DOCKED`, `DEPARTING`, `ACCELERATING`, `CRUISING`, `BRAKING` and `ARRIVING`.
- `Simulation.advance` moves the trains by elapsed time. It handles arrivals and departures in step order, sorted by train id. A forward clock jump (ADRs 0024 and 0025) gives the same result as normal play.
- The time that a train waits at a station grows with the amount it loads.

### Car sizes

Each `CarKind` has its own length and its own half wheelbase. One length for all cars (`CAR_LENGTH = 6.0`) does not work: the locomotive model with its tender is about 11.3 blocks long, and 8 coach seats at 1 block apart need 8 blocks.

| Kind | Length (blocks) | Half wheelbase `w` (blocks) |
|---|---|---|
| `LOCOMOTIVE` | 11.3 | 4.0 |
| `COACH` | 8.0 | 2.8 |
| `WAGON` | 6.0 | 2.1 |

- `TrainState.length()` is the sum of the car lengths. The centre of car `i` is at `distance - (sum of the lengths of cars 0 to i-1) - length(i) / 2`.
- **Curve throw.** On a curve with radius `R`, the middle of a car moves in by `w² / (2R)` and each end moves out by `(a² - w²) / (2R)`, where `a` is half the car length. When `w = a / √2`, the two values are equal. The outer half width of a car is 1.0625 blocks. At `R = MIN_RADIUS = 24`, half the width plus the larger throw must be at most 1.4 blocks, so a car stays inside a tunnel (half clearance 1.5) with a margin of 0.1. The values in the table give 1.396 (locomotive), 1.233 (coach) and 1.158 (wagon). A unit test checks this for each kind. A locomotive longer than 11.3 blocks cannot meet the limit with any wheelbase, because the smallest throw is `a² / (4R)`.
- **Fit at a station.** A docked train uses the whole platform track: both throat edges of the track. The cars behind the locomotive are centred on the middle `M` of the platform. The locomotive stands beyond the platform, at one end. Let `loco` be the length of car 0 and `rest` the sum of the other cars. Then `dockOffset = loco + rest / 2`. The head of the train stops at `dockOffset` after `M`. `rest` must be at most the platform length `P` of every platform track of the two stations of the line. `P` is the length of the platform part of the near throat plus the same part of the far throat. Also `dockOffset` must be at most the length of the far throat minus `NODE_MARGIN = 8`, so that the locomotive does not touch a train near the node. `TrainDispatch` refuses a train that does not fit. The message tells the player the longest total train length that fits. A train that is already on a line keeps running when it is too long. The decision is in ADR 0038.
- **Coach inside.** The coach floor is 1 block above the bed top. The inside of the roof is at most 3.1 blocks above the bed top. A standing player (1.8 blocks) then fits, and the roof stays below the tunnel clearance of 4 blocks.
- **Models.** Only the locomotive has a model now. Until the coach and wagon models exist, the renderer draws each of them as a plain box with the size of its kind.

### Safety stop

- For each train with a player rider, `TrainBodies` sets `maxDistance` to the end of the track ahead that is placed and where entities tick (`isPositionEntityTicking`). A loaded chunk is not enough, because a car does not show where entities do not tick.
- The simulation never moves the front of the train past `maxDistance`. It brakes in time to stop there.
- The lookahead is longer than the braking distance at full speed.
- A train with no rider has no limit.

### Train entities

- `TrainEntity` becomes a plain `Entity`. `shouldBeSaved()` returns false.
- Each car is its own entity. `TrainBodies` checks `isPositionEntityTicking` for each car. It shows a car only where that check is true, finds each entity by train id and car index, and removes the entity when the car leaves that area.
- Each car takes its position from two bogie points: `s + w` and `s - w`, with `w` from "Car sizes". The position is the middle point. The yaw and the pitch come from the line between the two points.
- The mod samples the bogie points along the whole chain of edges in the route of the train, not along one edge. A car can have one bogie on a throat edge and the other on a main edge.
- The entity type uses `updateInterval(1)`. The default sends a position every 3 ticks, so the train would jump.
- The entity uses an `InterpolationHandler` through `getInterpolation()`, so the client moves it smoothly between updates. The client can also calculate the position from the curve, the distance and the speed. The builder selects the method.
- `isPickable()` returns true, so a player can right-click a coach to board. Each coach has fixed seat offsets for its passengers.
- `positionRider` turns each seat offset by the yaw and the pitch of the car. Without the pitch, a seat 3.5 blocks from the centre of a car is 0.35 blocks too high or too low on a 1:10 grade.
- `TrainRiders` keeps the seat of each riding player as `(trainId, carIndex, seat)`. `positionRider` reads it. Walking inside a car (plan 11, `2026-12-14-train-interiors-design.md`) changes the seat to a spot inside the car and moves the rider to an anchor entity. The data in `TrainRiders` stays.
- A player can get off only when the train is stopped. While the train moves, Shift does nothing. The safety stop and the arrival stop the train, so a player can always get off at the next stop.
- `getDismountLocationForPassenger` puts a player who gets off on the centre line of the track. A player never lands inside a tunnel wall or off the side of a bridge.
- The animation comes from the phase, through `forceAnimationState`:
  - `IDLE` for `DOCKED`;
  - `BELL` for `DEPARTING` and `ARRIVING`;
  - `WALK` for `ACCELERATING` and `BRAKING`;
  - `RUN` for `CRUISING`.

### Goods

- When a train departs, it loads:
  - food from the origin village, if the origin has more than its reserve and the destination is below its reserve. The reserve is the one that `GrowthNeeds` uses (`growthFoodBufferDays`);
  - items from the fixed orders that the player sets on the train, for example "64 cobblestone each trip", if the origin has them.
- When a train arrives, it puts the goods into the food and the stockpile of the destination. Goods that do not fit stay on the train and go back.
- If the destination station is demolished, or the destination village is no longer ruled, the train goes back. It loses no goods.

### Passengers

- A player boards a coach when the train is `DOCKED`, and gets off at the platform.
- A citizen moves house when the origin has citizens with no job or no bed and the destination has free beds and jobs:
  1. The record leaves the origin village. The coach holds it while the train travels.
  2. The body in the origin has no record, so the mod discards it (ADR 0007).
  3. On arrival, the record joins the destination village with a new id from `village.nextId`.
  4. The mod clears its home and its job. `Homes.assign` and `JobAssigner` give new ones. The body appears after the respawn delay.
- This is how station towns fill up.
- If the destination station is demolished or the destination village is no longer ruled, the citizens go back to the village they came from. If that village is also gone or no longer ruled, they go to the nearest ruled village of the same kingdom. A citizen never stays on a coach.
- A player who rides a train must not be mounted when the game saves the player, because the train entity is not saved. The mod puts the player on the track bed behind the train at two moments:
  - `ServerPlayConnectionEvents.DISCONNECT`, when one player logs out;
  - `ServerLifecycleEvents.SERVER_STOPPING`, when the server stops or the player leaves a single-player world. `DISCONNECT` is too late here: `MinecraftServer.stopServer` calls `PlayerList.saveAll` before it disconnects the players.

### Ownership

- The ordering village owns a main edge and pays for it.
- A line can connect only stations in the same kingdom.
- If the owning village is no longer ruled, the building of its edges stops. The built track stays.

### Saved state

- `CivWorldState` gets a `RailNetwork`. `copy`, `equals` and `hashCode` include it.
- Every new field uses `optionalFieldOf` with a default value, because `StateCodecs.strict` fails the whole load on any error.
- `StateEqualityTest` and `SaveFileTest` cover the new state.

### Client

- The client receives the edges, their curves and their built distances. Use a part of the realm view (ADR 0014) or a separate payload. The builder selects the method.
- `RailTrackMesh` follows the `GhostMesh` pattern. It builds rails, sleepers and a thin ballast bed for each segment, up to the built distance. It builds a segment again only when the built distance of its edge changes.
- `RailTrackRenderer` registers on `LevelRenderEvents.COLLECT_SUBMITS`. It skips segments outside the view.
- The realm screen lists each line, its trains and their cargo.

## Left to the builder

- The realm view part or a separate payload for the rail state.
- The exact maximum pier height, maximum route length and search area.
- The exact cost formula for a main edge.
- The capacity of a wagon and of a coach.
- The textures of the layer blocks.
- A game test must confirm that `DISCONNECT` fires before `PlayerList.remove` saves the player.
