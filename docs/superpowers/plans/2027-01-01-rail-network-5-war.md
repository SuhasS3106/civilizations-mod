# Rail network, step 5: railways in war

**Goal:** An army can use trains. Damage stops trains. A town can repair and capture track.

**Architecture:** Keep damage on the line. Use the same limit in the simulation near and far from players. Use the present construction work to put blocks back. Use the land of the towns to check a route. Use the stations of step 4 and the train dispatcher of step 2.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-31-rail-network-design.md`, sections 5, 7.4, 8, 9.4, 10.5, 10.6 and 14 to 17.

## Global constraints

- Keep Minecraft out of the simulation. Keep old saves. Use one owner for each rule.
- Use the station branch when it is ready. Leave goods links with step 4. Keep the depot in a town.
- Test each commit in a separate worktree. At the end run check and all automatic game tests.

## Review focus

- A construction obstacle stays until the player removes it. Damage can occur at more than one place.
- A train that runs in either direction must stop before a gap. A distant train has the same limit.
- A change of owner must not give access to track across enemy land.

## Facts about the present code

`RailMaintenance` clears a construction obstacle when the chunk loads. `Lookahead` checks stamps only for riders. `RailPaths` finds the route. `TrainMarch` moves soldiers without a train.

### Task 1: Damage and movement

**Files:** RailEdge, RailCodecs, RailMaintenance, Lookahead, TrainDispatch, Blasts and the collision and soldier rules.

- [x] Test hits on the bed and bridge, a miss, save and load, and a stop in both directions.
- [x] Commit: `feat(rail): break track and stop trains before gaps`

### Task 2: Repairs

**Files:** RailMaintenance, TimeDriver, RailConstructionService and bridge game tests.

- [x] Test an enemy near the gap, departure of the enemy, repair of bridge blocks and a construction obstacle.
- [x] Commit: `feat(rail): repair track and bridges when enemies leave`

### Task 3: Capture

**Files:** RailPaths, RailMaintenance, the capture rule and ADR 0130.

- [x] Test the capture of one town, both towns and the land between them.
- [x] Commit: `feat(rail): give the winner the railway on captured land`

### Task 4: Depot

**Files:** Depot model, StationRail and station tests. Requires Stations.

- [x] Test two tracks and gates, goods and army use, and refusal of passengers.
- [x] Commit: `feat(rail): connect the two tracks of a town depot`

### Task 5: Troop trains

**Files:** TrainMarch, TrainDispatch, train data, settings, codecs and ADR 0131.

- [x] Test walking to the station, a free train, loans, several loads, vehicles, hits and a broken route. Compare near and far.
- [x] Start with 8 soldiers per coach, one vehicle or gun per wagon and 24 cars per loan.
- [x] Commit: `feat(rail): carry armies on trains`

### Task 6: News and water

**Files:** News and water rules, RailPaths and author checks.

- [x] Test two open lines and the same route after a break.
- [x] Commit: `feat(rail): send news and water over open routes`
