# Rail network, borders and the military complex

Status: approved by the author, 2026-12-31. Step 1 (borders) is built.

The author answered 62 questions on the [decision page](../mockups/2026-12-31-rail-decisions/index.html). Section 16 has all the answers. The mark **[Call]** shows a decision that the author did not make. The author can change each of them.

---

## 1. Intent

### 1.1 Why

The mod has railways, but it has no rail network. Each line is one track between two stations, and one train drives to and fro on it. A train cannot go from A through B to C. Stations at levels 4 and 5 have a centre track for trains that pass, but no train passes. Camps and mines have no trains. The rail links for goods, water, news and troops exist in the code, but nothing makes one.

The author wants one network that connects everything, so that a new line can use the track that is already there. Two more parts belong to this work: the military complex, which takes land, and the borders, which are broken now.

### 1.2 Goals

1. A train goes through many stations, on track that many trains share.
2. A line has 1 to 5 tracks. Lines join, cross, and share bridges.
3. Camps and mines send their goods by train. Towns grow at their stations.
4. Two kingdoms can build and use one railway together. War changes what they can do with it.
5. Troops, vehicles, water and news use the same network.
6. A military complex takes land and gives a reason for war.
7. The land of a kingdom is in one piece, unless another kingdom cuts it.
8. Computer kingdoms do all of this too.

### 1.3 Non-goals

- Signals or switches that a player places.
- Tolls for foreign track.
- Families in a military complex.
- Conversion of old worlds. A new world is necessary.
- Trains in the Nether, and trains on ferries.

### 1.4 Anti-goals (a failure, even if the game works)

- A second route planner, price rule, bridge builder or track builder.
- A private helper that does what an owner in `docs/owners.md` already does.
- A rule that asks "is this a depot?" or "is this a camp?" where data can give the answer.
- Trains that wait for each other and never move again.
- A border that is different on the map, in the screens and in the rules.

---

## 2. Constraints

- The rules of `CLAUDE.md`: no comments in code, one owner for each helper, and lists in `config/architecture/` that only become shorter.
- The rules of the simulation are in `sim/`. Minecraft code is only an adapter.
- The result far from a player is the same as the result near a player.
- Route searches and border calculations run on a worker (`world/Background`). "Not ready yet" is an answer. It never becomes "nobody" or "free".
- The work starts from the `code-health` branch, in the branch `rail-network`.
- I make each new structure. The author approves each one from renders before it goes into the game.
- The author plays each step in the game. The agent does not.

---

## 3. Approaches

| | Approach | Good | Bad |
|---|---|---|---|
| **1 (selected)** | **Line and sections.** A line keeps the route, the bridges, the price and the work. It contains track sections, which signals and switches cut. | One rule for traffic: one train on a section. Signals, passing places, junctions and flat crossings are all only places where the track is cut. | The division must come first, and the player sees nothing new from it. |
| 2 | One line object with a number of tracks, and trains hold parts of it. | The smallest change to saved data. | Each train rule needs a second version for "which track, which part". |
| 3 | Each track is a line of its own. | The train rules stay the same. | Five routes, prices and bridges must agree. This makes copied logic. |

The author selected approach 1 on 2026-12-31.

---

## 4. Words

| Word | Meaning |
|---|---|
| **Line** | One route between two ends. It has a centre curve, 1 to 5 tracks, bridges, a price and building work. |
| **Track** | One pair of rails of a line. Track 1 is the first track. |
| **Section** | A piece of one track that one train at a time can hold. |
| **Gate** | The place where the tracks of a line meet the tracks of a station. |
| **Junction** | A place on a line where another line starts. |
| **Passing place** | A short second track beside a single track. |
| **Waiting place** | A section where a train can stop and does not block trains from the other direction: a station track, a passing place, or a section of a one-direction track. |
| **Service** | The list of stops of one train. |
| **Station** | A building with track ports: a train station or a rail depot. |
| **Seat** | A place from which land spreads: a settlement, a planted flag or a military complex. |
| **Deal** | The agreement of two or more kingdoms about one shared line. |

---

## 5. The model

### 5.1 Present and new

Now, `RailEdge` is the route, the track, the price and the reservation at the same time. `RailNetwork.edgeHolder` says which train holds which edge.

The new model divides it:

- `RailEdge` stays the **line**. It keeps the centre curve, status, chunk work, bridges and quote. It gets a number of tracks and the side on which more tracks go.
- A **section** is new: an id, its line, its track number, a start and an end along the line, and its two end nodes.
- `edgeHolder` becomes `sectionHolder`. The rule stays: one train at a time holds a section.
- A train route is a list of directed sections. `RouteChain` already joins many curves, so train movement does not change.
- `TrainState.mainEdgeId` goes away. Only five classes read it.

The curve of track *n* is the centre curve of track 1 with a sideways offset. `RailSpline` gets this offset. No other class calculates it.

### 5.2 Things that share space

Some places belong to more than one section: a flat crossing, a switch, and curves that cross in front of a station. Each such place is also something that one train holds. A route takes the place together with its sections. Thus a flat crossing needs no rule of its own.

### 5.3 Finding a way

One search finds the way of a train over the sections (`RailPaths`, new). It is a shortest-path search by travel time. These use it:

- trains, to go to the next stop;
- the screens, to show if a stop can be reached;
- rail links for goods, water, news and troops (section 9.4);
- kings, to decide if two towns are connected already.

The owner replaces `TrainMarch.railPath`, `RailOrders.linked` and the end-to-end logic of `TrainDispatch.chain`. The old code goes away in the same change.

### 5.4 How trains do not block each other

ADR 0029 has a simple rule: a line has at most "platforms of A + platforms of B − 1" trains. This rule is not sufficient for a network. The new rules replace it:

1. A train leaves a waiting place only when no train comes toward it before the next waiting place, and when that waiting place is kept for it. It then takes its sections one after the other. Thus a second train can follow it in the same direction, one section behind.
2. Before the train leaves, the dispatcher examines whether every train can still get to its next stop, one after the other. If not, the train waits. **[Call]**
3. On a line with 2 or more tracks, trains keep to the right. A train uses a different track only when its own track is closed. On a track that trains use in one direction only, each section is a waiting place.
4. When two trains want the same section, this order applies: armoured train, troop train, the train that waited longest. **[Call]**

A test with random networks and trains runs for 1,000 days. Each train must arrive again and again. This test is the proof, and it stays in the build.

---

## 6. Lines with more tracks

### 6.1 Sizes

- Tracks are **4 blocks** apart. **[Call]** A train car is 3.19 blocks wide, so 3 blocks are not sufficient.
- The bed of a line is `4 × (tracks − 1) + 5` blocks wide: 5, 9, 13, 17 or 21.
- A line with 2 or more tracks has curves with a radius of at least 48 blocks on each track. A single track keeps 24. With a smaller radius, long cars touch in the curve. **[Call]**

**A present problem:** at levels 4 and 5, the station tracks are 3 blocks apart in each group. Two trains side by side overlap by 0.19 blocks. I change the station models so that these tracks are 4 blocks apart, and the author approves them again.

### 6.2 How many tracks

A line cannot have more tracks than the smaller of its two stations: 1 at levels 1 and 2, 2 at level 3, 3 at level 4, 5 at level 5. The station screen tells which upgrade gives the next track.

A junction on a line does not change this limit. The branch has its own number of tracks.

### 6.3 Order and upgrade

- The order screen shows the price of each permitted number of tracks. The player selects one. The game asks each time.
- An upgrade adds one or more tracks beside track 1. **Track 1 does not move.** All new tracks go to the same side. The planner selects the cheaper side at the first order.
- Trains use the old tracks during the work.
- An added track costs its real extra work: its own bed, cutting, filling and bridge. It uses the same price rule as a new line (`LineQuote`).
- A new line keeps land free for one more track. **[Call]** If a building stands in the way of more tracks, the quote names the building.

### 6.4 Bridges

- A bridge is always **straight and level**. The track gets straight and level before the first pier. If this is not possible at one place, the planner tries a different place to cross. It never makes a curved or sloped bridge.
- The two present bridge types get a width as input: 7 blocks for one track, and 4 more for each extra track.
- One wide bridge carries all tracks.
- The order screen offers a **wider bridge from the start**, also for a single line.
- When a line gets more tracks and its bridge is too narrow, the player selects one of two offers. **[Call]**
  - *Wide bridge:* the line closes while the builders replace the bridge.
  - *Keep the bridge:* the tracks join in front of the bridge and divide again after it. Signals let one train go at a time.
- A second line can use the bridge if a track on it is free. The planner compares the price of the shared bridge with the price of a new bridge. The player sees the cheaper one first.

### 6.5 Tunnels and cuttings

One wide opening carries all tracks. The width comes from the same number as the bed.

### 6.6 Passing places

- The game adds a passing place on a single track after approximately each 800 blocks between waiting places. **[Call]**
- A passing place holds a train of up to 160 blocks. A longer train goes past it on the main track. **[Call]**
- It follows the curve of the line. It needs a slope of not more than 3 % and a curve radius of at least 48 blocks. It cannot be on a bridge or in a tunnel.
- The planner looks up to 200 blocks to each side of the best place and takes the cheapest place. If there is none, the quote says so.
- A passing place is a second track with a start and an end. It uses the code of section 6.3.

### 6.7 Junctions

- A line can start in the middle of another line. The player selects the two places to connect. The game examines places along the lines near them and shows the cheapest one on the map with its price.
- A junction cuts the old line into sections. The old line stays one line with one owner and one history.
- The place of a junction needs a slope of not more than 3 %, and it cannot be on a bridge or in a tunnel.

### 6.8 Crossings

The planner compares three ways to cross an old line, and takes the cheapest one that is permitted:

- a bridge above it;
- a tunnel below it;
- a **flat crossing**, if both tracks are level at the same height and meet at an angle of 45° or more. **[Call]**

At a flat crossing, a train that comes first holds the crossing, and the other train waits at its signal. Near the crossing, the new line becomes level at the height of the old line.

Now, a new line can go through an old one by accident. This stops, because the planner knows each existing line as an obstacle that has these three solutions.

### 6.9 Gates

Now, all tracks of one side of a station meet in one point 40 blocks in front of it. All trains must go through this one point. This makes a second track useless.

A gate has up to 5 places, 4 blocks apart. Each track of a line has its own place. Each place connects to the station tracks in front of it. Two crossovers on the line before the gate let a train change to another track.

This replaces the single node of ADR 0027. Two rules of ADR 0027 stay: the gate comes from the level 5 model, and an upgrade never moves it.

---

## 7. Trains and signals

### 7.1 Services

- A train has a list of stops. After the last stop, it starts again with the first one.
- The game finds the way. The train goes through other stations without a stop.
- When no way exists, the train stays where it is, and the train screen tells which stop it cannot reach.
- Two stops, A and B, give the present behaviour.

### 7.2 Trains that pass a station

| Station | How a train passes |
|---|---|
| Levels 1 to 3 | At 6 blocks each second, on a free track. If no track is free, it waits outside. **[Call]** for the speed |
| Levels 4 and 5 | On the centre track at full speed |

A centre track is only for passing. A train can wait there for a signal, but it never loads there. Level 3 has no centre track, and this does not change.

The model of the station tells which tracks have a platform. The code does not contain track numbers.

### 7.3 Signals

- The game puts signal posts at the ends of sections. The player sees them. They are red when the next section is not free, and green when it is.
- A long section between two waiting places is cut each 256 blocks, so that trains can follow each other. **[Call]**
- Two trains in the same direction can follow each other on a single track. Two trains in opposite directions cannot meet there (section 5.4).
- I make the signal post. The author approves it.

### 7.4 The armoured train

- The armoured train holds sections as the other trains do. The dispatcher clears its way first.
- At a red signal it brakes by itself. A player who drives it can release the brake and continue.
- If it hits a train, both get damage. The damage grows with the speed and uses the present collision rule for vehicles (ADR 0119). The track below gets broken as in section 10.5.
- The computer never drives past a red signal.

This closes the open issue of ADR 0106.

---

## 8. Stations

### 8.1 One question: what is a station?

A building is a station if its model has track ports. Its definition says **what stops there**:

| Building | Passengers | Goods | Army |
|---|---|---|---|
| Train station | Yes | Yes | Yes |
| Rail depot | No | Yes | Yes |

One owner, `Stations` (new), answers "does this place have a station, and for what?". It replaces `TrainMarch.hasStation`, `StationTowns.hasStation` and the fixed building name in `StationPorts`.

### 8.2 The rail depot

The rail depot is the station of a military complex. Its two tracks get ports, and `StationRail` makes its gate in the same way as for a train station. Troops, vehicles and goods use it. Passenger trains do not stop there.

---

## 9. Camps, goods and station towns

### 9.1 The station of an outpost

- An outpost can order a level 1 train station. The town hall of its parent town is sufficient for the requirement.
- An outpost has a building radius of 32 blocks, which is too small. It becomes **96 blocks** when the player orders the station. **[Call]** The later town needs this space too.
- The parent town pays, as it does for camps now.
- Level 2 and higher need houses, so they come when the place grows.

### 9.2 Track to the camps

- Each camp in the outpost can get a **siding**: a track from the outpost station to a loading platform beside the camp. The game offers it with a price after the station is complete.
- A siding is a line with one track, and the camp is its other end. It can be 200 blocks long at most. **[Call]**
- A goods train that stops at this station goes to the siding and loads there. A train with coaches loads at the station.
- If the ground does not permit a siding, the station works without it.
- The camps have different rails now: the coal mine has 12 decorative rail blocks, the mining camp has 5, and the lumber camp has none. I make one loading platform and add rails to the lumber camp. The author approves them.

### 9.3 What trains carry

- Trains fill themselves. At each stop, a train takes goods that a later stop needs.
- Orders of the player come first. The remaining space is for automatic goods.
- "Needs" is the present rule for roads (`KingSupply.wantsFromACamp`) for a town, and food for the workers of an outpost. No second rule is made.

### 9.4 Rail links

Now, `LinkKind.RAIL` exists, but nothing creates it. `OutpostLinks` becomes the owner of both kinds:

- A rail link exists between two places when their stations are next to each other on the network and the way is open.
- When a train has both an outpost and its parent town in its list of stops, the road stops and **trains carry everything**. `LinkStep` sends no goods on a rail link, because the train has the real goods.
- When the train is sold, or the way closes, the road starts again.
- News, water and troops go over many links. They use `RailPaths`.

### 9.5 Station towns

`StationTowns` has almost all of this already. One part is missing: it writes "a house is due at the station" to the log, but nobody builds the house. The new steps are:

1. An outpost with a station, goods and free jobs becomes a hamlet, if it is 400 blocks or more from a settlement.
2. When a house is due, the hamlet orders it through the same growth order as a town. The parent town pays.
3. Citizens without work move in from the parent town.
4. At 15 citizens, the place becomes a town. It gets a name and a town hall. `FlagTownService` builds the town hall. It then works for each settlement without a town hall, and not only for flags.

A new town is a seat. It thus holds land (section 13).

---

## 10. Railways of more than one kingdom

### 10.1 The deal

A deal is one record: the kingdoms, the line, the price shares, the stations that each kingdom opens, and the permission for soldiers.

1. The ruler selects a station of their own and suggests a station of the partner. The partner must not be at war with them.
2. The proposal shows the route on the map, the price and the shares. The shares start at equal parts.
3. The partner accepts, refuses, or changes the station or the shares and sends it back.
4. If the route goes through a third kingdom, that kingdom gets the same proposal. It can ask for a payment. The work starts only when all agree.
5. **Each kingdom pays its share before the work starts.** The money is kept for this line. What remains goes back in the same shares.

A person with the right "diplomacy" can make a deal. A proposal ends after 3 days, or when its quote ends. **[Call]**

The planner now treats foreign land as closed. For a proposal, it gets the land of the partners as open. This is input, not a second planner.

### 10.2 Who owns and repairs what

- Each kingdom owns the track on its own land. If the border moves, the owner changes with it.
- `RailEdge.ownerVillageId` goes away for this question. The owner of a piece of track is the holder of the land below it. `Territory` gives the answer. No one saves it.
- On land that nobody holds, the kingdom that paid the largest share is the owner. **[Call]**
- Each kingdom repairs the track on its own land.

### 10.3 What can use the line

- Trains of both kingdoms use it, as far as each owner opens its stations. A border station is open from the start. **[Call]**
- Goods and passengers cross freely.
- Soldiers cross only if the deal permits it. The permission is set in the proposal. A change later needs the agreement of all partners.
- The owner of a train gets the money that it earns. There is no toll.

**Trains earn nothing now**, so this rule needs a first income: **[Call]**

- Goods that go to a town of another kingdom are a sale. The town pays the price that the market has now (`KingTrade`). The money goes to the owner of the train. The train takes only goods that its own kingdom does not need.
- A passenger to a foreign town is a visitor. The visitor pays 1 coin, stays a citizen of the old town, and goes home with a later train.

### 10.4 Peace, war and the end of a deal

| Event | Result |
|---|---|
| The relation becomes hostile (−30 or lower) | Both rulers get a message. After 3 days the line closes. If the relation is better before that, nothing occurs. |
| War between the partners | The line closes at the border at once. |
| Trains on the wrong side when war starts | They have one full day to get home. After that, the enemy can take them with their goods. |
| The partner fights a third kingdom and wants to move soldiers | You get a question for this war, also if the deal permits soldiers. If you agree, the enemy of your partner has a reason for war with you. |
| Another kingdom captures the town of your partner | The line stays open if the new owner is not hostile to you. The new owner takes the place of the partner in the deal. |
| The line closes | Nobody gets money back. Each side keeps its track. **The track continues to work between the stations of its owner.** |
| Peace | The partners can open the line again with a new deal, without building costs. |

The author selected "any two kingdoms that are not at war" for a deal. Thus an alliance is not necessary, and its end cannot close the line. The hostile relation is the trigger instead. **[Call]**

A closed border is a closed node in the network. `RailPaths` does not go through it.

### 10.5 The railway in a war

- Bombs, shells and soldiers can break track and bridges. Trains stop in front of the gap. `Lookahead` does this already for track that is not built.
- Builders repair the track when no enemy is near. `RailMaintenance` already repairs broken beds. It gets the condition "no enemy near", and it learns to repair bridges.
- The winner of a town gets the station and the track on the land that it won.
- Enemy soldiers use the railway only between stations that they captured, when the track between them is also on captured land.

### 10.6 Troops ride trains

- An army that marches between two places with stations, on an open way, can go by train. The present choice of the fastest way stays.
- The soldiers walk to the station and get into coaches. One coach holds 8, as for citizens. A wagon holds one vehicle or one gun. **[Call]**
- The army uses free trains of its kingdom. If there are none, the station or the depot lends a **troop train** of up to 24 cars for this journey. **[Call]** A large army uses more than one train.
- The army gets off at the last open station before its goal.
- A train that is hit loses soldiers. A train that cannot continue lets the soldiers off, and they walk.
- `TrainMarch` now moves the army in a straight line at three times its speed. The real train replaces this, near and far from a player.

---

## 11. Kings of computer kingdoms

All actions are a `KingOrder`, as for flags and trade. The same code then does the action as for a player.

**Own lines.** A king connects first an outpost to its parent town, and then his towns to the capital. He does it if:

- both places can have a station;
- his treasury has the price and a reserve of 1,000 coins (the present reserve of trade);
- he has no other line in work;
- the last line order was 10 days ago or more. **[Call]**

He adds a track when trains on a line wait more than one quarter of their time. **[Call]** He buys one train for each new line, and a second one when goods remain at a station for 3 days. **[Call]**

**Deals.** He accepts a deal if the relation is not hostile, he can pay, and his towns get goods that they need or can sell goods. If only the share is wrong, he sends back the highest share that he accepts. A king with a relation of 30 or higher also makes proposals. **[Call]**

**Bases.** Only an aggressive king puts a military complex on foreign land, and only if he thinks that he can win the war (the present chance of `KingWar`).

The specification of the factions said that kings build no railways in part 1. This design replaces that rule.

---

## 12. The military complex

### 12.1 What it is

A complex is a place with its own kind, `VillageKind.COMPLEX`. It gives the large military buildings the space that a town does not have.

| | Settlement flag | Military complex |
|---|---|---|
| Land | Takes land | Takes land in the same way |
| Place | 400 blocks from other settlements | Anywhere, also on foreign land, but not in the building area of a settlement |
| Centre | Town hall | The military flag |
| People | Citizens | Soldiers and workers only. No houses, children or taxes. |
| Layout | The game | The player places each building |
| Size | Town sizes | 112 blocks from the flag, then 144 after an upgrade |
| Recipe | Settlement flag | A recipe of its own |
| Capture | Hold the town hall for one full day | Hold the flag for one full day |

This replaces the row "Must be on land of the kingdom. Claims nothing." in the decisions of 2026-12-24. That row was an error of the agent, not a decision of the author.

### 12.2 How it works

- The player makes the flag, and plants it. The planting code of the settlement flag does this for both flags. The differences are data of the kind.
- Recipe: 1 settlement flag, 4 iron blocks, 2 gold blocks and 2 gunpowder. **[Call]** Steel is a stored good and not an item, so a recipe cannot use it.
- The nearest town of the kingdom is the parent. It sends workers, food and pay. A rail line to the depot can carry them.
- Buildings: all buildings of the category "military" (the airfields and the rail depot are in it), and also the vehicle works, the aircraft works, the arsenal, the bunkhouse and the warehouse. The workers sleep in the bunkhouse. Builders make the ground flat for the real size of the model. Ground that is too steep is refused with a reason.
- The present bonus for three military buildings together (`MilitaryComplex`) stays. It gets the name `MilitaryDistrict`, because the word "complex" now has another meaning. **[Call]**
- The upgrade to 144 blocks costs 1,500 coins and 100 steel, and it needs three buildings. **[Call]**
- `switch` and `if` on the kind do not become longer. The questions "has civilians?", "grows alone?", "who pays?" and "what is captured?" move to `VillageKind` as properties. The present tests for `OUTPOST` use them too.

### 12.3 A complex on foreign land

1. The flag takes land from the other kingdom at once. The relation falls by 40, and the reputation of the player there falls by 30. These are the values that were planned for each flag that takes land.
2. The other kingdom **demands** that the complex goes. The time limit is 3 days. **[Call]** The message says what the player can do: remove the complex, or stay.
3. If the player removes the complex, the land goes back and there is no war. The ruler does this in the realm screen. The people and the stored goods go to the parent town, the vehicles stay with their kingdom, and the buildings stay empty. Nobody gets the costs back. **[Call]**
4. If the complex is still there after the limit, the other kingdom has the new war reason **"a base on our land"** (`WarReason.BASE`). The king decides as for his other reasons whether he can win.

The demand uses the present record for demands. Its subject becomes "goods" or "remove a complex".

### 12.4 Capture

- `TownHallClock` counts for each place that has a centre to hold. For a town it is the town hall, for a complex it is the flag. Defenders stop the clock.
- The winner gets the complex, its buildings, the vehicles that stay there, and its land (`Occupation.capture`).

---

## 13. Borders

### 13.1 What is wrong now

1. A planted flag owns no land. `Territory` reads only the settlements that the world made at the start.
2. A resource land belongs by chance to nobody, or to the nearest capital up to 4,000 blocks away. This makes holes and lost patches in the kingdoms.
3. Small gaps between two towns of one kingdom belong to nobody.

The second point is the reason why the kingdoms look broken on the map.

### 13.2 The new rule

The land of each chunk comes from these steps, in this order:

1. **Seats.** Land spreads from each seat, with the present costs for distance, rivers and changes of biome. The seat with the lowest cost gets the chunk. When the costs are equal, the older seat gets it.
2. **Gaps.** A free chunk becomes land of a kingdom if land of this kingdom is on two opposite sides, each at most 8 chunks away. Ocean stays free. **[Call]** for the 8 chunks
3. **Resource lands.** A resource land belongs to the kingdom with the longest border around it. If no kingdom touches it, nobody owns it. An outpost is still necessary to get its goods. A claim with an outpost is stronger than this rule.
4. **Scraps.** A piece of a kingdom, with its resource lands, that has no seat and no outpost of this kingdom is a scrap. It goes to the kingdom with the longest border around it. If most of the border is free land, it becomes free. A piece with a town stays with its kingdom. This step is the last one, because forests and mountains cut most of the scraps.

A capital thus gets no free resource lands far away. The rule of the 50 % chance goes away.

### 13.3 In the code

- `Territory` stays the only owner. `Territory.at` gets its seats from the world plan **and** from the state: flags, complexes and new towns.
- `Reach` does not change. `Territory` and `FirstOwners` have the same cache now. One owner keeps it.
- `FirstOwners.borderWinner` becomes the rule for steps 3 and 4. The remaining parts of `FirstOwners` go away if nothing else uses them.
- The borders of an area are calculated again only when a seat near it changes. This runs on a worker. Until it is ready, the old borders apply.
- `Relations.Borders` gets real values: common borders and contested land. Now it is always empty.
- `Flags.preview` shows the real land and the land that others lose. Now it shows a square of 5 × 5 chunks.
- A computer king looks for a good place for his flag. Now he always plants it 401 blocks east of his capital.

---

## 14. What we use again

No row may lead to a copy. If a class needs a change, the change is in the class.

| Need | Present owner | Change |
|---|---|---|
| Route over the land | `LineSurvey`, `RouteSearch`, `RailSplineFitter` | Width, open foreign land and existing lines as input |
| Straight, level bridge | `BridgeRuns` | A firm rule, and not an attempt |
| Bridge blocks | `RailVoxelizer`, `CantileverBridge`, `BridgePier` | Width as input, not a constant |
| Bed, cutting, tunnel | `RailColumns` | Width as input, not a constant |
| Price | `LineQuote` | Number of tracks |
| Route of a train | `RouteChain`, `DirectedEdge` | None, or almost none |
| Leave, hold, release | `TrainDispatch`, `RailRules` | Sections, not edges |
| Stop in front of a gap | `Lookahead` | Also a red signal |
| Tracks of a station | `StationRail`, `StationGeometry` | Gate, and each building with track ports |
| Loading | `TrainCargo`, `TrainPassengers` | Automatic goods, visitors, soldiers |
| Repair | `RailMaintenance` | Bridges, enemy near |
| Land | `Territory`, `Reach` | Seats from the state |
| Planting a flag | `FlagPlanting`, `Flags` | Kind as data |
| Town hall for a new town | `FlagTownService` | Each settlement without a town hall |
| Growth of a camp to a town | `StationTowns` | A real house order |
| Hold and capture | `TownHallClock`, `Occupation` | A centre and not only a town hall |
| Demand, war reason | `KingWar`, `WarReason` | One reason, one demand subject |
| Payment | `Cost.canPayAll`, `payAll`, `giveBackAll` | None |
| Answer to a player | `BuildActions.done`, `fail` | None |

New owners, and nothing else that is general: `RailPaths` (section 5.3), `Stations` (section 8.1), and `RailDeals` (section 10.1). Each gets a row in `docs/owners.md` in the change that makes it.

After each step, `./gradlew check` must pass with no new line in a list of `config/architecture/`.

---

## 15. Order of the work

Each step has its own plan, and the author can play it.

| Step | Contents | The author sees |
|---|---|---|
| 0 | Merge `code-health` into `main`. Start `rail-network` from it. | Nothing new |
| 1 | Borders (section 13) | Kingdoms in one piece. A planted flag takes land. |
| 2 | Line and sections, `RailPaths`, gates, services, signals, passing stations, armoured train (5, 6.9, 7) | A train goes A → C through B. Signals change. |
| 3 | More tracks, wide and level bridges, tunnels, passing places, junctions, crossings (6) | A double line over a wide bridge, and a branch |
| 4 | Outpost stations, sidings, automatic goods, rail links, station towns (8.1, 9) | A mine sends coal by train and grows into a town |
| 5 | Depot, troop trains, news and water, war damage and capture (8.2, 10.5, 10.6) | An army arrives by train. A broken bridge stops trains. |
| 6 | Military complex (12), without the king who builds one | A base takes land, and the king demands that it goes |
| 7 | Shared railways (10.1 to 10.4) | A line to another kingdom, with a deal |
| 8 | Computer kings: lines, deals, bases (11) | Kings build railways |

The depot of step 5 stands in a town until step 6 brings the complex.

### 15.1 Each step is complete when

- the tests of its rules pass, and also the tests of the older rules;
- the result near a player and far from a player is equal;
- `docs/owners.md`, the ADRs and `docs/to-be-tested.md` are correct;
- the author played it.

### 15.2 Tests that the design needs

| Subject | Test |
|---|---|
| Traffic | Random networks and trains for 1,000 days: each train arrives again and again, and no section has two trains |
| Bridges | Random land: each bridge is straight and level, for 1 to 5 tracks |
| Tracks | Two trains side by side never touch, in the smallest permitted curve |
| Upgrade | Track 1 is in the same place before and after |
| Crossings | A new line never goes through an old line without a bridge, a tunnel or a crossing |
| Borders | 100 seeds: no scrap, and no resource land inside a kingdom with a different owner, except for a claim |
| Money | A deal that ends early gives back exactly what was not used |
| War | On the tick when war starts, no train enters the land of the enemy |

### 15.3 Speed limits

- 200 trains and 1,000 sections need less than 1 ms each tick on the server. **[Call]**
- A change of one seat gives new borders in less than 2 seconds, on a worker. **[Call]**

### 15.4 Decision records

New ADRs: line and sections (replaces 0029), gates (replaces a part of 0027), traffic rules, shared railways, borders from seats, the military complex. ADR 0106 gets a note that its open point is closed.

---

## 16. The answers of the author

| No. | Subject | Answer | Section |
|---|---|---|---|
| 1 | Two-way line | Single or double at the order, upgrade later. The first track does not move. | 6.3 |
| 2 | Passing on a single track | The game adds passing places. They need not be straight. | 6.6 |
| 3 | Price | Show both prices and ask each time | 6.3 |
| 4 | Branch lines | Yes, at the cheapest place | 6.7 |
| 5 | Crossing | Bridge, tunnel, or flat with signals | 6.8 |
| 6 | Price of the second track | The real extra work | 6.3 |
| 7 | Orders for a train | List of stops | 7.1 |
| 8 | Passing at levels 1 to 3 | Slowly, when a track is free | 7.2 |
| 9 | Centre track | Passing only, full speed | 7.2 |
| 10 | Level 3 | No change | 7.2 |
| 11 | Signals | Automatic, with posts | 7.3 |
| 12 | Armoured train | Has priority. A player can ignore red and crash. | 7.4 |
| 13 | Partners | Any two kingdoms that are not at war | 10.1 |
| 14 | Camps | A separate station near the camp, and track into the camp | 9.1, 9.2 |
| 15 | Cargo | Automatic, own orders first | 9.3 |
| 16 | Road link | Stops. Rail carries everything. | 9.4 |
| 17 | Station towns | Included | 9.5 |
| 18 | Computer kingdoms | Build railways, included | 11 |
| 19 | Troops, news, water | Yes, and troops ride a real train | 9.4, 10.6 |
| 20 | Rail depot | Station of a complex | 8.2 |
| 21 | Place of a complex | Anywhere | 12.1 |
| 22 | Land of a complex | As a settlement flag | 12.1 |
| 23 | Reaction | Demand, then a reason for war | 12.3 |
| 24 | Kings with bases | Only aggressive kings | 11 |
| 25 | Capture | The attacker gets it, with its land | 12.4 |
| 26 | Time to hold | One full day | 12.4 |
| 27 | Size | 112 blocks, then an upgrade | 12.1 |
| 28 | Distance | Not in another settlement | 12.1 |
| 29 | People | Soldiers and workers | 12.1 |
| 30 | Layout | The player places each building | 12.1 |
| 31 | Flag | Crafted, own recipe | 12.2 |
| 32 | Order of the work | The agent decides | 15 |
| 33 | Old worlds | Not converted | 1.3 |
| 34 | Clean code | Merge `code-health` first. Own branch. Fit into the present code. | 2, 14 |
| 35 | Resource land | The kingdom around it | 13.2 |
| 36 | Gaps | Fill small gaps | 13.2 |
| 37 | Cuts | Permitted, no scraps | 13.2 |
| 38 | Computer partner | The king accepts or refuses | 11 |
| 39 | Agreement | A proposal | 10.1 |
| 40 | Stations | Own station, and a suggestion for theirs | 10.1 |
| 41 | Shares | The proposal sets them | 10.1 |
| 42 | Payment | Both before the work | 10.1 |
| 43 | Third kingdom | Must agree | 10.1 |
| 44 | Owner | Each on its own land | 10.2 |
| 45 | Trains | Both, as far as each owner permits | 10.3 |
| 46 | Soldiers | Permission at the start. A change needs both. | 10.3 |
| 47 | Income | Owner of the train, no toll | 10.3 |
| 48 | Repair | Each on its own land | 10.2 |
| 49 | War between partners | Closes at the border at once | 10.4 |
| 50 | Trains in enemy land | One day to get home | 10.4 |
| 51 | End of the friendship | Open for some days, then closes | 10.4 |
| 52 | Refund | None. Each side keeps track that still works. | 10.4 |
| 53 | Enemy use | Only between captured stations | 10.5 |
| 54 | Captured town | Station, and track on the land won | 10.5 |
| 55 | Damage | Yes. Trains stop in front of it. | 10.5 |
| 56 | Partner at war | Only with your permission. It gives a reason for war. | 10.4 |
| 57 | Partner loses the town | Stays open if the new owner is not an enemy | 10.4 |
| 58 | Number of tracks | Up to 5, as a level 5 station | 6.2 |
| 59 | Bridge | One wide, level and straight bridge | 6.4 |
| 60 | Upgrade of a bridge | A wide bridge can be ordered at the start | 6.4 |
| 61 | Shared bridge | Yes, if it has a free track | 6.4 |
| 62 | Tunnels | One wide opening | 6.5 |

The answer to number 52 had a note that was cut off: "This track should still be viable for the between". This design reads it as "the track must continue to work between your own stations".

---

## 17. What the builder decides

- Names of classes that this document does not give, and the format of the saved data.
- The method of rule 2 in section 5.4, if the test of section 15.2 passes.
- The shape of the crossovers in front of a gate, if the radius is at least 48 blocks.
- The layout of the screens. They use the present parts of the realm screen, and the author sees a picture before the work starts.
- All values with **[Call]** are first values. They go into the settings, and the author can change them after a test in the game.
