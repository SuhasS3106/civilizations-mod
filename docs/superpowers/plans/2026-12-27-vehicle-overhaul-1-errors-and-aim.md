# Vehicle overhaul 1: errors and aim. Implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Each shot leaves the correct barrel, never hits its own vehicle, and shows where it will land.

**Architecture:** A script reads the model sources and writes the places of all barrels to a data file. The server and the client read that file, and calculate the muzzle and the direction with the same class. The impact marker uses the same flight steps as the shot.

**Tech Stack:** Java 25, Fabric, JUnit, Fabric game tests, Python for the model scripts.

**Spec:** `docs/superpowers/specs/2026-12-27-vehicle-overhaul-design.md`, part 1.

`J` = `src/main/java/io/github/suhass3106/civilizations`, `C` = `src/client/java/io/github/suhass3106/civilizations/client`.

## Global Constraints

- No comments in Java. Decisions go into an ADR.
- The server decides hits, damage and reload.
- No model is made again. A texture can change.
- Vehicles of the computer keep their balance: reach and damage change only where the spec says it.
- Missile: accelerates to 120 blocks each second (6 blocks each tick) in 20 ticks, plus the speed of the vehicle at the launch.
- Catapult: reach 120.

## Review Focus

- A pilot who fires in a steep dive or upside down: the missile does not hit the pilot or the jet.
- A player who looks at the sky with a gun: the shot still leaves the barrel, and the marker is absent and not wrong.
- A target nearer than the end of the barrel: the shot does not go backwards.
- A second player in the same vehicle: the shot does not hit this person.
- A vehicle without a barrel in the file: it fires from the old place and does not crash the game.

---

### Task 1: A shot does not hit its own vehicle

**Files:** Modify `J/military/craft/StoneProjectile.java`, `MissileProjectile.java`, `J/sim/military/battle/MissileFlight.java`. Test `src/gametest/.../military/craft/OwnShotGameTest.java`, `src/test/.../battle/MissileFlightTest.java`.

**Produces:** `MissileFlight.launch(Vec3d from, Vec3d to, double range, boolean decoyed, Vec3d carried)`.

- [ ] Game test `missileDoesNotHitItsOwnPilot`: a jet with a pilot 60 blocks up fires at the ground ahead. `canHitEntity(pilot)` is false, and the missile is more than 20 blocks away after 10 ticks. It must fail first.
- [ ] Game test `ballDoesNotHitItsOwnGunner` for a tank.
- [ ] `isOnTheShooter` also refuses each entity whose root vehicle is the shooter, and passengers of `DeckAnchor` of that ship.
- [ ] Unit test `missileAcceleratesTo120BlocksEachSecond` and `missileAddsTheSpeedOfItsVehicle`. Then the change in `MissileFlight`.
- [ ] Commit.

### Task 2: The places of the barrels

**Files:** Create `blocksmith/entities/gun_places.py`, `src/main/resources/data/civilizations/craft_guns.json`, `J/sim/military/craft/GunPlaces.java`, `J/sim/military/craft/Muzzle.java`. Test `src/test/.../craft/GunPlacesTest.java`.

**Produces:**
- `record GunPlaces.Barrel(Vec3d turret, Vec3d pivot, double restPitch, double restYaw, List<Vec3d> ends, boolean turns)`, in blocks, x right, y up, z ahead.
- `Muzzle(Vec3d place, Vec3d direction)`; `static Muzzle Muzzle.of(Barrel barrel, Attitude body, Vec3d position, double aimYaw, double aimPitch, int shot)`.
- `List<Barrel> GunPlaces.of(String model, String weaponId)`.

- [ ] The script reads each `*.entity.json`. A bone that starts with `barrel` gives one barrel. The end is the front of its cubes. Vehicles with fixed guns are in a table in the script, with the coordinates of their guns: fighter (x 24.7 and 28.7 on each side, y -17.3, z -32), jet fighter gun and missile rails (x 44), helicopter pylons (x 17, y -16), bomb bays.
- [ ] Test `eachCraftWithAWeaponHasABarrel` for all units.
- [ ] Test `endOfTheBarrelAgreesWithTheModel`: bake each `LayerDefinition`, move it with `MovingParts`, and compare the end with `Muzzle.of`. Tolerance 0.1 blocks. Three yaws and two pitches.
- [ ] Commit.

### Task 3: Each shot leaves its barrel

**Files:** Modify `CraftGuns.java`, `AircraftGunFire.java`, `CraftBody.java`, `CraftMoves.java`, `MovingParts.java`. Create `J/sim/military/craft/Turret.java`. Test `BarrelFireGameTest`, `TurretTest`.

**Consumes:** Task 2. **Produces:** `CraftBody.aimYaw()`, `CraftBody.aimPitch()`, `CraftBody.muzzle(WeaponType weapon)`.

- [ ] Test `turretTurnsAtALimitedSpeed`: 6 degrees each tick for light guns, 3 for heavy guns. The server and the client use `Turret`.
- [ ] Test `shotGoesWhereTheBarrelPoints`: a player looks 90 degrees to the side and fires at once. The shot follows the barrel, not the view.
- [ ] Test `barrelsFireInTurn` for the fighter.
- [ ] Shots of a player use the direction of the barrel. High arcs use the distance from the view. Shots of the computer keep their target, but start at the barrel.
- [ ] Commit.

### Task 4: Impact marker and catapult

**Files:** Create `J/sim/military/craft/ShotPath.java`, `C/craft/ImpactMarker.java`, `C/craft/GunnerHud.java`. Modify `CraftGuns.aim`, `civ_weapon/catapult.json`. Test `ShotPathTest`, `ImpactGameTest`.

- [ ] Test `pathAgreesWithTheRealShot`: the calculated place and the real hit differ by less than 1.5 blocks, for a bomb, a tank shell and a stone.
- [ ] Test `lookingUpIsFarther`: for high arcs the distance increases from a view of 20 degrees down to 40 degrees up, and stays at the reach after that.
- [ ] The marker is a ring of the radius of the blast on the ground. The display shows the distance, and a second mark for the barrel.
- [ ] Commit.

### Task 5: Views of the guns

**Files:** Create `C/craft/GunnerView.java`. Modify the camera mixins. Test `GunnerViewTest`.

- [ ] The camera is behind and above the barrel: 0.35 blocks above its top, at the pivot. Test for each turret unit: a line of 3 blocks ahead of the camera does not go through a cube of the model.
- [ ] Right button: zoom factor 3 for guns that do not use it to fire.
- [ ] Commit.

### Task 6: Armoured train

**Files:** Modify `Production.java`, `DebugCraftCommands.java`, `CraftShape.java`, the train texture. Create `J/sim/military/craft/RailMovement.java`. Test `RailMovementTest`, `ArmouredTrainGameTest`.

- [ ] Test `trainNeedsATrack`: the command and the arsenal refuse it more than 3 blocks from a rail, with a message.
- [ ] Test `trainFollowsTheCurve` and `trainStopsAtTheEndOfTheRails`.
- [ ] The windows become transparent, and the driver sits in the cab.
- [ ] Commit.

### Task 7: Tabs of the royal screen

**Files:** Modify `C/screen/KeptScroll.java`, `C/screen/RoyalScreen.java`. Test `KeptScrollTest`.

- [ ] Test `tabsKeepTheirPositionWhenTheSectionChanges` and `eachSectionKeepsItsOwnPosition`. Scroll areas get a name, and positions are kept by name.
- [ ] Commit.

### Task 8: End of part 1

Status on 2026-12-27: tasks 1 to 7 are committed. Some names and values changed during the work. ADR 0105 and ADR 0106 record the changes that are decisions.

- [ ] `./gradlew build` and the full `runGameTest`.
- [ ] Fill the columns barrel, impact marker and camera of the table in `docs/craft-test-report.md`.
- [ ] ADR 0105: the model gives the places of the barrels.
- [ ] Add the test list to `docs/to-be-tested.md` and start the game for the user.
