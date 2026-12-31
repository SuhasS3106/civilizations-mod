# Rail network, step 2: trains that go through stations

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. The author wants native work: no agents. Do not stop between tasks.

**Goal:** A train has a list of stops, finds its way over all lines, goes through stations without a stop, follows other trains, and stops at red signals.

**Architecture:** A line is cut into sections of at most 256 blocks. A section is calculated from its line and is not saved. The network saves only which train holds which section. A train takes one leg (from one station to the next station) at a time. `RailPaths` finds the way, and `RailTraffic` decides if a train can start its next leg.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-31-rail-network-design.md`, sections 5, 7 and 15.

## Global Constraints

- `sim` imports no Minecraft class. No comments in code. Documents are in Simplified Technical English.
- Before each new helper: look in `docs/owners.md`, then search the code for the calls that the helper makes.
- Never add a line to a list in `config/architecture/`.
- An old save must load. A train of an old save gets the two ends of its line as its stops.
- Section length: at most 256 blocks. Speed through a station of level 1 to 3: 6 blocks each second.
- Order at a section: armoured train, troop train, the train that waited longest.
- Two stops, A and B, on one line give the present behaviour.
- The result near a player and far from a player is equal.

## Facts about the present code

- A station has one node for each side. A `THROAT` edge goes from a node to the middle of a platform. The two throats with the same `platformTrack` make one track through the station (`RailRules.farThroat`).
- A docked train always leaves with its locomotive in front (`TrainDispatch.dockedParts`). Thus a train can turn at each platform.
- `edgeHolder` holds full edges. `Trains.turnBack` and `RailLines` find the trains of a line through `mainEdgeId`.
- `TrainState.copy` does not copy `driverNotch`. The notch is not saved. Do not change this.
- `TrainMarch.railPath` searches `state.links`. `RailOrders.linked` examines only a direct line.

## Review Focus

- A line is removed or gets broken while a train is on it or has it in its way: the train must not stay for ever in a place without rails.
- A station is upgraded or demolished while it is a stop, or while a train waits to go through it.
- All platforms of a small network are full: no train may block all the others for ever.
- An old save with a moving train, with a docked train, and with holders in the old format.
- A stop list with one station two times one after the other, with an unknown station, or with fewer than two stations.

---

### Task 1: Sections

**Files:**
- Create: `sim/rail/Section.java`
- Modify: `sim/rail/RailNetwork.java`, `sim/rail/train/RailRules.java`, `sim/rail/train/TrainDispatch.java`, `sim/rail/train/Trains.java`, `persist/RailCodecs.java`
- Test: `SectionTest`, `RailNetworkTest`, `TrainDispatchTest`, the test of `RailCodecs`

**Interfaces:**
- Produces: `record Section(int edgeId, int index)` (comparable) with `static final double LENGTH = 256`, `static int count(RailEdge)`, `static List<Section> of(RailEdge)`, `static Section at(RailEdge, double distance)`, `double start(RailEdge)`, `double end(RailEdge)`. A throat is one section. A main line has `ceil(length / 256)` equal sections.
- Produces: `RailNetwork.sectionHolder: Map<Section, Integer>` replaces `edgeHolder`. `RailNetwork.isHeld(int edgeId)`, `holds(int trainId, Section)`.

- [ ] Tests: `aLineOf600BlocksHasThreeEqualSections`, `aThroatIsOneSection`, `theEndOfALineIsInTheLastSection`, `anOldHolderHoldsAllSectionsOfItsLine`.
- [ ] Move all readers of `edgeHolder`. Delete `edgeHolder`. An old `holders` entry has no `section`: it holds all sections of its edge.
- [ ] Release section by section behind the train.
- [ ] Commit: `refactor(rail): trains hold sections of a line`

### Task 2: One search for the way

**Files:**
- Create: `sim/rail/RailPaths.java`
- Modify: `sim/rail/RailOrders.java`, `sim/military/march/TrainMarch.java`
- Test: `RailPathsTest`

**Interfaces:**
- Produces: `RailPaths.find(RailNetwork, int fromVillage, int toVillage) -> Optional<Path>`; `record Path(List<Leg> legs, double seconds)`; `record Leg(int edgeId, boolean reversed, boolean turnsBefore)`; `Path.villages(network)`; `RailPaths.reachable(network, a, b)`.
- The search is a shortest-path search by time. A state is a station and the side at which the train arrived. To leave from the side of arrival costs one turn: 20 seconds. Only `ACTIVE` lines count.

- [ ] Tests: `aToCGoesThroughB`, `theFasterWayWins`, `aTurnCostsTwentySeconds`, `aBlockedLineIsNoWay`, `noWayGivesNothing`, `theResultDoesNotDependOnTheOrderOfTheLines`.
- [ ] `TrainMarch.railPath` goes away: `planTroopTrain` uses `RailPaths` when the two settlements have stations on the network, with the same condition as `LinkKind.RAIL` links have now. Examine first who makes these links.
- [ ] `RailOrders.linked` stays only as the question "is there a direct line already?" for a new order. Rename it to `hasDirectLine`.
- [ ] Commit: `feat(rail): one search finds the way over all lines`

### Task 3: Services

**Files:**
- Create: `sim/rail/train/Service.java`
- Modify: `TrainState`, `TrainDispatch`, `RailCodecs`, `RailLines`, `CivCommands`
- Test: `ServiceTest`, `TrainDispatchTest`, codec test

**Interfaces:**
- Produces: `record Service(List<Integer> stops, int next)` with `static Service between(int a, int b)`, `Service advance()`, `int nextStop()`, `Optional<String> refusal(CivWorldState, int villageId)`.
- `TrainState.service` replaces `mainEdgeId`. A codec reads the old `mainEdge` and `atNode` and makes the two stops when the network loads.
- `TrainDispatch.setStops(state, trainId, List<Integer>) -> Optional<String>` (the text of the refusal). The train finishes its present leg first.

- [ ] Tests: `afterTheLastStopComesTheFirst`, `aServiceNeedsTwoDifferentStops`, `twoEqualStopsInARowAreRefused`, `anUnknownStationIsRefused`, `aTrainOfAnOldSaveGoesBetweenTheEndsOfItsLine`.
- [ ] Commit: `feat(rail): a train has a list of stops`

### Task 4: Traffic

**Files:**
- Create: `sim/rail/train/RailTraffic.java`
- Modify: `TrainDispatch`, `Trains`, `TrainMotion`, `RailRules`
- Test: `RailTrafficTest`, `TrafficStormTest`

**Interfaces:**
- Produces: `RailTraffic.nextLeg(RailNetwork, TrainState) -> Optional<Leg>`, `RailTraffic.canStart(RailNetwork, TrainState, Leg) -> boolean`, `RailTraffic.signalDistance(RailNetwork, TrainState, RouteChain) -> double`, `RailTraffic.everyoneArrives(RailNetwork) -> boolean`.

Rules:
1. A train starts a leg only if no train comes toward it on this line, a track of the next station is free and kept for it, and `everyoneArrives` is true after the start.
2. A train takes the next section when it is free. It stops at the end of the last section that it holds.
3. On its way into a station that is not a stop, the train tries to add the next leg to its route. If it can, it goes through. If it cannot, it waits on the track of the station and tries again.
4. `everyoneArrives`: put each train on the track that it holds or that is kept for it. Move one train after the other to its next stop, if each station on its way has a free track. True when all trains arrived.
5. When a line in the way goes away, the train goes back to the station that it left, as `turnBack` does now.
6. `RailRules.maxTrains` goes away. A new train is permitted when a platform is free and `everyoneArrives` stays true.

- [ ] Tests: `aTrainGoesThroughBWithoutAStop`, `twoTrainsFollowEachOther`, `trainsNeverMeetOnOneLine`, `aTrainWaitsForAFreeTrack`, `aRemovedLineSendsTheTrainBack`, `theTrainThatWaitedLongestGoesFirst`.
- [ ] `TrafficStormTest.eachTrainArrivesAgainAndAgain`: 20 random networks of 3 to 8 stations, 1,000 days each, seeds fixed. Each train arrives at a stop at least one time in each 20 days. No section has two trains.
- [ ] Commit: `feat(rail): trains follow each other and go through stations`

### Task 5: Passing at the right speed on the right track

**Files:**
- Modify: `RailEdge` (`platform: boolean` for a throat), `StationRail`, `StationPorts`, `RailRules`, `TrainMotion`, `RailCodecs`, `RailSettings`
- Test: `TrackPortsTest`, `RailTrafficTest`, a test over the real station templates

- [ ] The template tells which track has a platform: a track has a platform when a floor block at the height of the platform is beside it. The exact rule from the five templates: go from the rail to each side, at the height of the rails, 3 blocks far. The first block decides. If it is a rail or if there is no block, that side has no platform. A track has a platform when this is true for more than half of its rails. Level 4 (row 11) and level 5 (row 26) then have one track without a platform.
- [ ] A train that stops takes only a track with a platform. The speed limit of 6 blocks each second applies to a track with a platform, only along the platform, and only to a train that passes.
- [ ] Tests: `levelFourAndFiveHaveOneTrackWithoutAPlatform`, `aTrainNeverStopsForGoodsOnAPassingTrack`, `levelsOneToThreeArePassedAtSixBlocksEachSecond`, `theCentreTrackIsPassedAtFullSpeed`.
- [ ] A train that passes takes a track without a platform first.
- [ ] Commit: `feat(rail): trains pass a station on its centre track`

### Task 6: Signals

**Files:**
- Create: the signal block, its model and its texture, `sim/rail/Signals.java`, `rail/SignalLights.java`
- Modify: `RailVoxelizer` or the chunk work of a line, `TickSlot`
- Test: `SignalsTest`, a game test

- [ ] `Signals.of(RailEdge)` gives the places: at the start of each section, for each direction, to the right of the track, outside the clearance of a train.
- [ ] `SignalLights` sets a loaded signal to green when the next section is free, and to red when it is not. It changes only blocks that are wrong.
- [ ] Lines of an old save get their signals through the present repair of lines.
- [ ] Tests: `aSignalIsAtEachSection`, `aSignalDoesNotTouchATrain`, `aHeldSectionIsRed`.
- [ ] Commit: `feat(rail): signals show if the next section is free`

### Task 7: The armoured train

**Files:**
- Modify: `RailMovement` and its driver, `RailTraffic`, `RailNetwork`
- Test: `RailTrafficTest`, a game test

- [ ] An armoured train holds the sections below it. Its key is its own negative number, so that it does not mix with the number of a train.
- [ ] The computer stops at a red signal and gets the next free section first. A player can release the brake and continue.
- [ ] A collision with a train uses the present rule for vehicles (ADR 0119). The broken track of section 10.5 comes with step 5.
- [ ] Remove the issue of ADR 0106 from `docs/issues.md`.
- [ ] Commit: `feat(rail): the armoured train respects signals`

### Task 8: The screen

**Files:**
- Modify: the Rail panel, `RailLines`, `RailRequests`, language file
- Test: view tests, `RightsTest`

- [ ] The train view shows its stops. The player adds, removes and moves stops. Only stations that `RailPaths` reaches can be added.
- [ ] A train with no way shows the stop that it cannot reach.
- [ ] Commit: `feat(rail): the player sets the stops of a train`

### Task 9: Records

- [ ] ADR 0125 (sections and legs, replaces ADR 0029), a note in ADR 0029 and ADR 0106, `docs/owners.md`, `docs/to-be-tested.md`, `docs/to-be-done.md`.
- [ ] Run `check`, all game tests and the world checks.
- [ ] Commit: `docs(rail): decision record, owners and the test list of step 2`
