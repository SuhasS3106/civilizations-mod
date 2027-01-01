# Rail network, step 6: the military complex

**Goal:** A player can plant a military flag and build a military base at any place. Another kingdom can demand its removal, attack it and capture it.

**Architecture:** A complex is a village of a new kind. Each difference between the kinds is a property of `VillageKind`. The planting code of the settlement flag plants both flags. The parent town sends workers and food, and it pays. The land demand uses the demand record of the raids. The capture uses the clock of the town hall.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-31-rail-network-design.md`, section 12. The king who builds a complex is step 8.

## Global constraints

- Keep Minecraft out of the simulation. Keep old saves. Use one owner for each rule.
- A test on a kind asks a property. Do not add a longer `switch` or `if`.
- Put each balance value in the settings.
- Test each commit in a separate worktree. At the end run check and all automatic game tests.

## Review focus

- The payer of a complex is never an enemy, also after a capture.
- The land that a complex gets with a flag goes back after the removal, and only that land.
- A soldier keeps the squad when the citizen moves to a different village.
- A complex never counts as a town that a kingdom can live in.

## Facts about the present code

`Citizens.move` gives the citizen a new id, thus the link of a soldier breaks. `Simulation.refreshRadius` sets the radius again each day. `ConstructionOrders.upgrade` and `demolish` pay from the village itself. `ConstructionPlanner.planNew` makes the ground flat for the footprint of the model. `Raids` owns the demand record.

### Task 1: Properties of the kind

**Files:** VillageKind and each class that tests a kind. Rename the bonus class to MilitaryDistrict.

- [x] Test the properties of the three kinds, the daily step, the claims and the clock.
- [x] Commit: `refactor(villages): each difference between the kinds is a property`

### Task 2: The military flag

**Files:** Flags, FlagRefusal, FlagPlanting, FlagPreviews, FlagItem, block, item, recipe, models and text.

- [x] Test planting on own, free and foreign land, near a settlement, without a town, and a restart.
- [x] Commit: `feat(complex): a military flag starts a military complex`

### Task 3: People, food and pay

**Files:** Complexes, StationTowns, Simulation, Recruitment, Production and ConstructionOrders.

- [x] Test workers from the parent, the limit of beds and jobs, food, pay, recruits and craft goods.
- [x] Commit: `feat(complex): the nearest town sends workers and food, and it pays`

### Task 4: Buildings

**Files:** BuildingDefinition, its codec, five data files, CivServer, PlacementService, PlacementValidator and ConstructionPlanner.

- [x] Test the permitted buildings, steep ground and the path to the flag.
- [x] Commit: `feat(complex): military buildings on flat ground with their own path`

### Task 5: The demand and the war

**Files:** WarRecords, WarCodecs, Raids, LandTaken, WarReason, KingWar and PeaceCommands.

- [x] Test an old save, the demand, the limit, a refusal, a removal in time and the reason for war.
- [x] Commit: `feat(complex): a kingdom demands the removal of a base on its land`

### Task 6: Capture, removal and enlargement

**Files:** TownHallClock, Occupation, Complexes and FlagPlanting.

- [x] Test the clock at a flag, the vehicles that stay, the return of the land, and the 144 blocks.
- [x] Commit: `feat(complex): capture, remove and enlarge a complex`

### Task 7: The realm screen

**Files:** ViewPart, RealmViews, RealmPartCodec, RealmPayloads, RealmRequests, RealmSection and BuildSection.

- [x] Test the codec, the rights and the two requests.
- [x] Commit: `feat(complex): remove and enlarge a complex in the realm screen`

### Task 8: Documents and the full check

**Files:** ADR 0132, owners, to-be-tested and the building list.

- [ ] Run check and all game tests.
- [ ] Commit: `docs(complex): decision record, owners and play checks of step 6`
