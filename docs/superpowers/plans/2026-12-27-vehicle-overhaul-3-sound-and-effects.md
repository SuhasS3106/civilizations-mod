# Vehicle overhaul 3: sound and effects. Implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Each vehicle has an engine sound, each weapon has a shot sound, hits and crashes are heard from far away, and jets have real exhaust flames.

**Architecture:** The server plays sounds that occur one time (shot, hit, crash, explosion), thus all players hear them. The client plays the sounds that continue (engine, booster, turret, missile in flight, falling bomb), because it knows the speed of each vehicle in its view. The renderer of the vehicle draws the flames.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, ffmpeg, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-27-vehicle-overhaul-design.md`, part 3. The reload display is already done in part 1.

## Global Constraints

- No comments in Java code. Decisions go to an ADR.
- Real recordings with the licence CC0 only. `docs/sound-sources.md` has the source page and the licence of each file.
- All sound files are mono OGG. Minecraft does not place stereo sounds in the world.
- The pitch stays between 0.5 and 2.0. The engine of the game does not permit other values.
- The model gives the places of the exhausts (ADR 0105).

## Review Focus

- 30 vehicles are near the player: at most 12 of them have an engine sound, and the nearest ones are selected.
- A vehicle goes away while its sound plays: the sound stops.
- A player is far away from an explosion: the player hears only the far sound.
- A machine gun fires 5 times each second: the sounds do not become one loud noise.
- A parked vehicle without people makes no sound, and a parked jet has no flame.

## Tasks

`J` is `src/main/java/io/github/suhass3106/civilizations`, `C` is `src/client/java/io/github/suhass3106/civilizations/client`.

### Task 1: Sound files

**Files:** Create `tools/craft_sounds.py`, `src/main/resources/assets/civilizations/sounds/craft/*.ogg`, `docs/sound-sources.md`. Modify `sounds.json`, `en_us.json`.

- [x] The script cuts each recording, makes the loops without a seam, sets the loudness, and writes mono OGG.
- [x] Commit.

### Task 2: Shot, hit, crash and explosion

**Files:** Create `J/military/craft/CraftSound.java`, `CraftSounds.java`, `CraftEngine.java`, `data/civilizations/craft_engines.json`. Modify `CraftGuns`, `AircraftGunFire`, `CraftHits`, `Crash`, `MissileProjectile`, `Blasts`.

- [x] Test `everySoundHasAFileASubtitleAndItsRange`, `everyCraftHasAnEngineEntry`, `eachWeaponHasItsOwnKindOfShot`.
- [x] Test `farPlayersHearTheFarSound`: at 200 blocks only the far sound, at 20 blocks only the near sound, at 400 blocks no sound.
- [x] Commit.

### Task 3: Engine, booster, turret, missile and bomb

**Files:** Create `J/sim/military/craft/EngineTone.java`, `C/craft/CraftVoices.java`, `C/craft/CraftVoice.java`. Modify `GunnerView` (sound when a weapon is ready).

- [x] Test `pitchRisesWithTheSpeed`, `parkedVehicleIsSilent`, `onlyTheNearestVehiclesAreHeard`, `pitchStaysInTheLimits`.
- [x] Commit.

### Task 4: Flames and muzzle flash

**Files:** Create `J/sim/military/craft/ExhaustFlame.java`, `C/craft/FlameRenderer.java`, `blocksmith/entities/exhaust_places.py`, flame and flash textures. Modify `CraftBody` (delete the flame particles), `CraftRenderer`, `ShotRenderer`, `CraftGuns`.

- [x] Test `flameGrowsWithTheSpeedAndTheThrottle`, `boosterHasRingsAndTheLongestFlame`, `parkedJetHasNoFlame`.
- [x] Commit.

### Task 5: End of part 3

- [ ] `./gradlew build` and the full `runGameTest`.
- [ ] Fill the column "Sound" in `docs/craft-test-report.md`, ADR 0108, test list in `docs/to-be-tested.md`. Start the game for the user.
