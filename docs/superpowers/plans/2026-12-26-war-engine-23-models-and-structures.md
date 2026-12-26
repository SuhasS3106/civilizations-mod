# Step 23: Models and Structures Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** No box, no borrowed model and no missing structure stays in the game.

**Architecture:** The agent makes each model and each structure, takes pictures of it, and shows it to the author in small groups. Only an approved group goes into the mod. Tests check the files, and the pictures are for the author.

**Tech Stack:** Java 25, Fabric entity models, JSON item models, template text files, Blender without a window for the pictures.

**Spec:** [Author decisions 16, 17 and 18](../specs/2026-12-26-author-decisions.md); the [building list](../../building-list.md); [template dimensions](../../template-dimensions.md); D 8.

**Gate:** None. Task 5 needs the unit names of the open parts of steps 15 and 17, and can wait for them.

`J` = `src/main/java/io/github/suhass3106/civilizations`, `C` = `src/client/java/io/github/suhass3106/civilizations/client`, `R` = `src/main/resources`.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- **The agent makes all structures and models. The author approves them.** This replaces the older rule in the section "Work of the author" of the index.
- **Do not overwrite work of the author.** The main folder has changes of the author, not committed, in `bunker/level_1.txt`, `coal_mine/level_1.txt` and `missile_site/level_1.txt`. Ask before a change of these three files.
- Placement and generation read the real size of a template. No code contains a size.
- A structure has one `entrance` marker on its outer edge, on the same side in all levels. The layer `y = 0` is the ground.
- A higher level keeps the look of the lower level and adds to it.
- Models use the blocky style of the approved ram, catapult, cog and galley. No real brand, flag or mark.
- The hit box and the seats of a craft come from its data. A model never changes them.

## Decisions of the agent

- One group for a review has a maximum of six models or four structures, so that the author can answer quickly.
- For each structure: pictures from four corners and one from the street, no picture from the top. For each craft: front, side, back and one with a player next to it.
- Work for review stays in `docs/superpowers/mockups/2026-12-26-models/` until the author approves it.

## Review Focus

- A craft at a slope, in water or in the air: the wheels, the hull and the rotor do not go through the ground.
- A player in the seat of a craft can see out of it, and the head is not in the roof.
- A building of level 2 or 3 at a street on a hill has an entrance that a citizen can reach.
- A town with old levels gets an upgrade: no block of the old level stays in the air.
- A slow computer with 20 craft in the view: the models do not decrease the frames below the budget of M 8.4.

---

### Task 1: The base for craft models and the review pictures

**Files:** Create `C/craft/CraftParts3d.java` (shared parts: wheels, tracks, turret, barrel, propeller, rotor, hull), `src/test/.../craft/CraftModelFilesTest.java`; the picture script in `tools/`. Modify `C/craft/CraftModel.java`, `CraftLook.java`, `BoxCraftRenderer.java`.

**Produces:** `CraftLook.of(String unitId)`, which gives the model layer, the texture and the moving parts `TURRET`, `BARREL`, `WHEELS`, `TRACKS`, `PROPELLER`, `ROTOR`, `RUDDER`, `GEAR`; one command that makes the pictures of one group.

- [ ] Test `eachCraftUnitHasAModel`: it reads all units with `crew` and lists each one that still uses a box. Put the present list into the test as a maximum number. Each task below decreases it. Expected at the end: 0.
- [ ] Tests: `modelIsNotLargerThanItsHullByMoreThanHalfABlock`; `seatIsInsideTheModel`; `movingPartHasAPivot`. Commit.

### Task 2: Land and field guns

- [ ] Group A: cannon, mortar, field gun, howitzer, machine gun on its stand, truck.
- [ ] Group B: tank, self-propelled gun, anti-air gun, coast gun, bunker gun.
- [ ] Group C: battle tank, infantry carrier, mobile anti-air, rocket artillery, missile launcher, missile crew.
- [ ] For each group: make the models, run the tests of Task 1, make the pictures, ask the author, correct, and commit after the approval. The barrel must turn to the target and move back after a shot. Wheels and tracks turn with the speed.

### Task 3: Aircraft

- [ ] Group D: fighter, bomber, transport plane.
- [ ] Group E: jet fighter, jet bomber, helicopter, drone.
- [ ] The same steps as in Task 2. The propeller and the rotor turn only with fuel and a crew. The gear goes in above 10 blocks. A damaged engine shows smoke.

### Task 4: Ships and submarines

- [ ] Group F: sailing warship, ironclad, gunboat, transport steamer.
- [ ] Group G: destroyer, cruiser, landing ship, submarine.
- [ ] Group H: missile destroyer, modern submarine.
- [ ] The same steps as in Task 2. The water does not show inside a hull. Soldiers on the deck stand on it. The landing ship opens its ramp when soldiers leave it.

### Task 5: Guns, soldiers and small things

- [ ] Item models: assault rifle first (it uses `item/submachine_gun` now), then the horn, the field telephone, the radio and the data link of [step 10](2026-12-26-war-engine-10-army-screens.md), and fabric.
- [ ] Clothes for the soldiers of each era, so that a player can see the era and the kingdom colour from 40 blocks.
- [ ] Missile, bomb, torpedo and parcel. The same steps for the review.
- [ ] When the units exist: sniper rifle, rocket launcher, carrier, jet carrier, armoured train, balloon, armoured car, half-track.

### Task 6: Missing levels of buildings

**Files:** `src/main/templates/<building>/level_<n>.txt`; `R/data/civilizations/civ_building/*.json`.

- [ ] Test `eachLevelHasItsOwnStructure`: for each level in `civ_building`, the template exists, and two levels do not use the same template. Put the present exceptions into a list. The task ends with an empty list.
- [ ] Power station levels 2 and 3. The file uses `power_station/level_1` for all levels now. Each level adds one chimney and one hall.
- [ ] Gunpowder factory levels 2 and 3, gunsmith shop levels 2 and 3, army camp level 3. The files in `civ_building` name these five templates, but the templates do not exist.
- [ ] Dock level 1: move the entrance to the height of the street. The code then does not fill the pit with stone bricks. Remove this code if no other structure needs it.
- [ ] Compare the large field `level_1.txt` with `docs/issues.md`, which says that it has no structure. If the field is correct, permit automatic growth to build it, and close the issue.
- [ ] Review the structures of steps 14 to 19 that are only simple shapes, four in each group: arsenal, coal mine, steelworks, laboratory; shipyard, fuel works, vehicle works, aircraft works; airfield, jet airfield, helicopter pad, radar station; electronics factory, missile site, bunker, coast battery. Bunker, coal mine and missile site need the answer of the author about the open changes first.
- [ ] For each group: pictures, approval, `./gradlew.bat bakeStandIns`, the template tests, commit.

### Task 7: Structures without a building file

- [ ] Look at the templates `balloon_site`, `rail_depot`, `trench_corner`, `trench_straight` and `telegraph_pole`. Improve them in one group. The code that uses them is in the open parts of step 15 and is not part of this plan.
- [ ] Gate records for the gates of the walls of NPC kings (`docs/issues.md`, step 12): each gate structure gets markers for its opening, so that `GateKeeper` can open and close it. Game tests: `gateOfAKingCloses`; `citizensUseTheOpenGate`; `ramBreaksTheGateOfAKing`. Commit.

### Task 8: Proof

- [ ] `eachCraftUnitHasAModel` has the number 0, and `eachLevelHasItsOwnStructure` has no exceptions.
- [ ] Full build and all game tests. New world with three seeds: `/civ world` checks report no settlement that does not fit.
- [ ] Start an instance with one of each craft and building in a gallery (`StructureGallery`), and tell the author what to look at.
- [ ] Change the section "Work of the author" of the index, close the issues, and write the results. Commit.

**Proof:** the author approved each group, and no box is in the game.
