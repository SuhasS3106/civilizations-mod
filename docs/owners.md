# Owners of shared helpers

Each question has one owner. Before you write a helper, look here. The rules are in `CLAUDE.md`, and the reason is in ADR 0123.

A path starts at `io/github/suhass3106/civilizations/`. A test examines that each owner exists.

## The core

| Question | Owner | Do not write |
|---|---|---|
| How far is it on the ground? | `sim/rail/Vec3d` `horizontalDistance`, `sim/Pos` `horizontalDistance` | `Math.sqrt` or `Math.hypot` of two differences |
| What is this vector without its height? What is to the right of a direction? | `sim/rail/Vec3d` `flat`, `cross` (with the direction up) | `new Vec3d(way.x(), 0, way.z())`, `new Vec3d(-ahead.z(), 0, ahead.x())` |
| How far is a place from a settlement? | `sim/Village` `distanceTo` | A distance to `centre.x()` and `centre.z()` |
| How far is one cell of a search from a different cell? | `sim/world/GridCell` `distance` | A private `distance` in a record `Cell` |
| Is this place in this rectangle? Which rectangle is around these blocks? | `sim/world/Area` `contains`, `covering`, `grown` | A private record `Box` |
| Which angle has the direction of a track, and which direction has this angle? | `sim/rail/plan/TrackPlan` `heading`, `direction` | `Math.atan2(way.z(), way.x())` |
| How long is the route of a line? | `sim/rail/plan/RouteSearch` `length` | A loop that adds distances |
| Does this place have a station, and for what (passengers, goods, army)? | `sim/rail/Stations` `has`, `in`, `stops`. The data is `stops` in the effects of the building | A comparison with the name of the train station or the rail depot |
| Is a station built or ordered here? Does this outpost need the larger building radius? | `sim/rail/Stations` `isBuiltOrOrdered`, `needsRoom` | A search for the station in the construction queue |
| Which camps get a siding, and which sidings must close? | `sim/rail/SidingOrders` `want`, `offer`, `closeLost` | A change of `RailNetwork.sidings` in a different class |
| Where does a siding go, and where does its platform stand? | `sim/rail/plan/SidingSurvey` `cheapest`, `isStillFree` | A second search for a way to a camp |
| Does a train go to a siding, and how does it come back? | `sim/rail/train/SidingTrips` `tryEnter`, `turnBack` | A write to `TrainState.siding` in a different class |
| Which goods does a train take at this stop? | `sim/rail/train/TrainCargo` `goodsToLoad` | A look at the orders and the needs of a stop |
| Do trains carry the goods of this outpost, and not the road? | `sim/economy/OutpostLinks` `trainsCarry` | A search for a train with two stops |
| Which lines go from one settlement to another? | `sim/rail/RailPaths` `find`, `from`, `reachable` | A search over `Link` or `RailEdge` |
| Which railway orders does a king give? | `sim/kingdom/KingRail` `order`, `purchases` | A second check of the reserve, delay or goods in the server |
| Can a king risk a base on foreign land? | `sim/kingdom/war/KingWar` `canEstablishBase` | A second estimate of the chance of victory |
| Can a train go to the next station, and on which track? | `sim/rail/train/RailTraffic` `nextLeg`, `clearance`, `track` | A rule in the train loop or in a screen |
| Do the stations have sufficient tracks for one more train or for new stops? | `sim/rail/train/RailTraffic` `hasRoom`, `everyoneArrives` | A count of trains on a line |
| Which sections does a train hold? | `sim/rail/train/TrainSections` `take`, `release`, `holdBody` | A write to `sectionHolder` in a train class |
| Which sections does an armoured train hold, and is the signal in front of it red? | `sim/rail/train/CraftSections` `update`, `retain`, `limit` | A negative key in `sectionHolder` in a different class |
| Is an armoured train on this line? | `sim/rail/RailNetwork` `isHeldByACraft` | A comparison of a holder with 0 |
| Which free track of a station can a train use? | `sim/rail/train/RailRules` `freePlatform`, `freeTrackToPass` | A filter on the tracks of a node |
| How does an army go by train? | `sim/military/march/TrainMarch` `planTroopTrain`, `step`, `hit` | A faster march between towns |
| Which ports set the gate and its reserve? | `rail/StationPorts` `gate` | A fixed station level |
| Which kingdom can use a line after a capture? Can builders repair it? | `sim/rail/RailMaintenance` `capture`, `checkLand`, `safe` and `sim/rail/RailEdge` `open` | A second check of the land or nearby soldiers |
| Where is track broken? How far can a train go? | `sim/rail/RailMaintenance` `hit`, `sim/rail/train/Lookahead` `gap` | A second search for a hit on a curve |
| What does a deal between kingdoms allow? Who pays, who stops, and who carries soldiers? | `sim/rail/RailDeals` `mayStop`, `isPartnerLine`, `carriesSoldiers` | A look at the parties of a deal in a train class or a screen |
| Which railway deal does a computer king propose? What does it answer to a proposal, a vote or a request for passage? | `sim/kingdom/KingDeals` `propose`, `decide`, `answer`, `vote`, `passage` | A rule for a computer king in `RailDeals`, in the payment code or in a screen |
| Can a train go into the land of an enemy? | `sim/rail/train/BorderWatch` `limit`, `watch` | A check for war in the train loop |
| How far along a line is this place? | `sim/rail/RailSpline` `distanceNear` | A loop with `sampleAt` |
| Which way is right on a line? Where is a second track? | `sim/rail/RailSpline` `right`, `beside` | An offset from `sampleAt` for a track |
| Where is track number n of a line? | `sim/rail/RailEdge` `spline` | A multiplication with 4 |
| Where is a place at the gate of a station? Which places are free, and which of them does a new line get? Do two ways meet in front of a station? | `sim/rail/Gate` `position`, `place`, `placeAt`, `layPlaces`, `freePlaces`, `choose`, `crosses` | An offset from the position of a node |
| Can a train take this section or this way in front of a station? | `sim/rail/RailNetwork` `mayTake` | A comparison of a holder with the number of a train |
| Which curves does an edge have? | `sim/rail/RailEdge` `lanes`, `curves` | A loop over `segments`, or over the number of tracks |
| Which tracks are for a direction? Which is the best one? | `sim/rail/RailEdge` `lanesToKeepRight` | A comparison of a track number with the middle |
| How many tracks can a line have at its two gates? | `sim/rail/Gate` `room`, `tracksWithRoom` | A count of free places |
| How many tracks does a station permit? How many can this line have? | `sim/rail/Gate` `tracksAtLevel`, `sim/rail/RailOrders` `mostTracks` | A table of station levels |
| How much work is one track of a line? | `sim/rail/plan/TrackWork` `of`, `sum` | A loop that counts earthwork or bridge blocks |
| Is there room for more tracks beside a line, and what is in the way? | `sim/rail/plan/TracksBeside` `of` | A look at the footprints of buildings |
| Where are the tracks of a line only one track? How far apart are they at a place? | `sim/rail/Joints` `apart`, `track`, `lanes` | A second curve for the start of a track |
| Which parts of a track does only one train use at a time? | `sim/rail/RailNetwork` `sharedOn` | A loop over crossings and joints |
| Is a place in a part of a track? Do two parts overlap? | `sim/rail/Range` `contains`, `overlaps`, `grown` | A comparison of two starts and two ends |
| How high is the track on its way, and does it need a bridge there? | `sim/rail/plan/TrackClimb` | A grade limit in a search for a route |
| How far can a track climb from a level place? | `sim/rail/plan/TrackHeights` `steepestClimbFromLevel` | A formula with the grade and its change |
| Is a cliff in front of a station? | `sim/rail/plan/Cliffs` `areInFrontOfAStation` | A look at the ground in front of a node |
| Is a line refused because of the land, and not because of the planner? | `sim/rail/plan/FitOutcome` `isForcedByTheLand` | A comparison with a reason |
| How wide is a bridge? | `sim/rail/RailEdge` `bridgeAcross` | A count of tracks on a span |
| Where can trains pass each other on a single line? | `sim/rail/plan/PassingPlaces` `of`, `wanted` | A search for level land |
| Where does a new line meet an old line? Is each crossing safe? Which blocks belong to the old line? | `sim/rail/plan/LineCrossings` `of`, `areCrossedSafely`, `flat`, `toKeep` | A comparison of two curves with a distance |
| Which flat crossings does a line have? How do I remove a line? | `sim/rail/RailNetwork` `crossingsOn`, `setCrossings`, `removeLine` | A loop over `crossings`, `edges.remove` |
| Which tracks of a line can a train use now? How much of a track is built? | `sim/rail/RailEdge` `openLanes`, `isBeingLaid`, `builtShare` | A comparison with `builtDistance` or `laying` |
| On which curves can a train go now? | `sim/rail/RailNetwork` `openCurves` | A loop over `edges` with `segments` |
| Is a block in the bed of a track, or how far outside is it? | `sim/rail/build/RailColumns` `of` | A comparison of an offset with the half width |
| How far does a train go before it stands? | `sim/rail/train/TrainMotion` `brakingDistance` | `v * v / (2 * deceleration)` |
| Where are the signals of a line, and which are red? | `sim/rail/train/Signals` `of`, `isRed` | A read of `sectionHolder` in a block or in a screen |
| Which of the four directions is nearest to this one? | `sim/rail/CardinalDir` `nearest` | A loop over `CardinalDir.values()` with `dot` |
| What are the stops of a train? | `sim/rail/train/Service` `nextStop`, `previousStop`, `refusal`, `listProblem` | The two ends of a line |
| Where is a car on the track, at a station or on a line? | `sim/rail/train/TrainDispatch` `chain`, `front`, `carCentre` | A second calculation for a hit or a rider |
| Does a train have no way to its next stop? | `sim/rail/train/RailTraffic` `hasNoWay` | A route search in a screen |
| Must an armoured train brake for a red signal? | `sim/military/craft/SignalBrake` `obey`, `control` | A look at the red signal in a driver or in the client |
| Which train holds a line or a part of a line? | `sim/rail/RailNetwork` `hold`, `holdIfFree`, `isHeld`, `isHeldBy`, `isFreeFor`, `releaseEdge` | A read of `sectionHolder` |
| How much does a line cost? | `sim/rail/LineQuote` `total` | A sum of the four parts |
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
| Who holds land, as a key? | `sim/kingdom/Realm` | `"k:"` or `"c:"` |
| Which places spread land? | `sim/kingdom/Seats` | A loop over the towns and the claims |
| Who owns this chunk or this resource land? | `sim/kingdom/Territory` `at`, `holder`. The rule is in `sim/kingdom/LandMap` | A second rule for the borders, a search for the nearest town |
| Who owns this place in the running game? | `world/TerritoryService` `at`, `holderAt` | A new `Territory` on the server thread |
| Who has the longest border around a piece of land? | `sim/kingdom/LongestBorder` | A private count and comparison |
| Which chunks are beside this chunk? Where is its middle? | `sim/rail/ChunkKey` `sides`, `moved`, `centreBlockX`, `centreBlockZ` | A private `DIRS`, `(x << 4) + 8` |
| How far does a place reach? | `sim/world/Reaches` | A second cache of `Reach.from` |
| How do I keep the last results of a slow calculation in `sim`? | `sim/world/RecentMap` | A `LinkedHashMap` with `removeEldestEntry` |
| Which blocks are on a circle around a block? | `sim/Pos` `circle` | `Math.cos` and `Math.sin` on the numbers of a `Pos` |
| What is the land key of a town? | `sim/Village` `landKey` | A look at `siteKey` to name the land of a town |
| What is the text of a cell? | `sim/kingdom/Founding` `cellText` | `cellX() + ":" + cellZ()` |
| Which capital does the text of a cell name? | `sim/kingdom/Founding` `capitalKey` | A `split(":")` on the text of a cell |
| What is different between two maps of the land? | `sim/kingdom/LandChange` | A comparison of two `Territory` objects |
| How much land does a flag take, and from whom? | `sim/kingdom/LandTaken` | A count of the chunks around a flag |
| Which land key is this text? | `sim/world/DistrictKey` `isPlanted`, `isResource`, `isDeposit`, `isClaimable` | `startsWith("v:")` |
| Can this player plant a flag here? Is this place too close to a town or a flag? | `sim/kingdom/Flags` `refusal`, `tooClose` | A comparison with `MIN_DISTANCE` |
| Which number does the next settlement or kingdom get? | `sim/kingdom/Kingdoms` `nextVillageId`, `freeVillageId`, `freeKingdomId` | The largest number plus 1 |
| Where can a computer king plant a flag? | `sim/kingdom/FlagSpots` | A fixed distance from the capital |
| What do the daily steps know about the land? | `sim/kingdom/LandNews` | A call to `Territory` from a daily step |
| Does this settlement have this building? Which building has this number? How many citizens live in it? | `sim/Village` `hasBuilding`, `building`, `livingCitizens` | A filter on `buildings` or `citizens` |
| Is this text in the chronicle already? Add it one time only. | `sim/Village` `logOnce` | `chronicle.contains` and then `log` |
| How does a citizen move to a different settlement? | `sim/Citizens` `move` | `remove` and `add` on two lists |
| How do idle citizens of a town go to an outpost or a complex? | `sim/Citizens` `moveIdle` | A loop over idle citizens that calls `move` |
| How do all people and soldiers of a place move to a different place? | `sim/military/Relocation` `moveEverybody` | A change of `SoldierId` in one list |
| Does this kind of place have civilians, pay, grow or have a flag? | `sim/VillageKind` `has`, and its centre | A comparison with `OUTPOST` or `COMPLEX` |
| Is this place a military complex? Which town supplies it? Which goods can it use? How does it become larger, or go away? | `sim/kingdom/Complexes` `isComplex`, `home`, `gather`, `enlarge`, `remove` | A search for the nearest town |
| Must a kingdom remove a complex? Does the other king still wait? | `sim/kingdom/war/Removals` | A look at `records.removals` |
| How does a settlement go out of the world and out of its kingdom? | `sim/kingdom/Kingdoms` `removeVillage` | `state.villages.remove` |
| Can this building stand in this kind of place? | `sim/construction/BuildingDefinition` `canStandIn` | A comparison with the category "military" |
| Is the ground too steep for a building? | `sim/placement/PlacementValidator` `isTooSteep` | The highest block minus the lowest block |
| Are we at war with the owner of this settlement? | `sim/military/Wars` `isAtWarWithOwner` | A private `isEnemy` |
| Which stores can an army or a craft use here? | `sim/military/march/Supply` `stores` | A search through the links |
| Can this settlement pay? Pay it. Give it back. | `sim/construction/Cost` `canPayAll`, `payAll`, `giveBackAll` | `withdraw` without a look at the balance |
| Which effects does a building have? | `sim/construction/BuildingEffects` | A saved copy of the numbers |
| Which block is in this text? | `sim/construction/BlockNames` `id` | `indexOf('[')` |
| What is the text of a block with layers? | `sim/construction/BlockNames` `layers` | `"[layers="` |
| What is an ID without its namespace? | `sim/Ids` `path` | `indexOf(':')` |
| What is the name of a template without its level? | `sim/Ids` `folder` | `indexOf('/')` |

## The server

| Question | Owner | Do not write |
|---|---|---|
| Is this land loaded? | `world/LoadedLand` | `hasChunk`, `hasChunkAt` |
| Is the land around a settlement loaded? Load it. | `construction/WorldRoads` `isScanAreaLoaded`, `loadScanArea` | A second margin, or a chunk ticket for a town |
| How do I do work on a different thread? | `world/Background` `compute`, `answer`, `pool` | `new Thread`, `Executors`, `CompletableFuture`, `server.execute` |
| How do I change between `Vec3` and `Vec3d`? | `world/Vectors` `of` | A private `toSim` or `toWorld` |
| Which block state is in this text? | `construction/BlockStrings` `parse`, `known` | A call of `BlockStateParser` |
| What is the type of a packet? | `network/CivPayloads` `typeOf` | `new CustomPacketPayload.Type` |
| Which `CivServer` has this command? | `command/CivCommands` `civ` | `CivServer.get(context.getSource().getServer())` |
| Which part of the map do I show while a new part is not ready? | `world/ShownRegion` | An empty map during the calculation |
| What is the identifier of a thing of this mod? Where is the texture of an entity? | `CivIds` `of`, `text`, `entityTexture` | A private `id` or `identifier` |
| Which craft does this part or this deck place belong to? | `military/craft/CraftAttachment` `craft` | A second synchronised number of the craft |
| What does a request of a player answer? | `realm/BuildActions` `done`, `fail` | `new ActionResult` |

## The client

| Question | Owner | Do not write |
|---|---|---|
| Which colours does a craft or a gun show on the screen? | `client/hud/HudColours` | The number of a colour |
| How do I draw a scope or a cross? | `client/hud/ScopeOverlay`, `client/hud/HudCross` | `fill` four times |
| Which part of a translation key belongs to this enum value? | `client/screen/Sections` `key` | A private `word`, `name` or `key` |
| Which colour shows the condition of a link? | `client/screen/Sections` `linkToken` | A second `switch` on `LinkState` |
| Does the player type text now? | `client/screen/TextFocus` | A look at the focus handler |
