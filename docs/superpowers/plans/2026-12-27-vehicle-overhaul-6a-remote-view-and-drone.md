# Vehicle overhaul 6a: remote view and drone. Implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player steers a drone from a distance, with its own screen, a gun, an explosion, a signal and a battery.

**Architecture:** `RemoteView` keeps, for each player, the entity that the player looks from. A mixin gives the place of that entity to the chunk and entity tracking of the server. The body of the player does not move. The drone is a `CraftBody` without a passenger. Its operator sends the same motion packets as a pilot, and the server checks them in the same way.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, Mixin, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-27-vehicle-overhaul-design.md`, part 6, "Rules for the remote view" and "Drone".

**Order:** This plan comes before 6b (guided missile), which uses `RemoteView`.

## Global Constraints

- No comments in Java code. Decisions go to an ADR (next number: 0111).
- The body of the player stays where it is. Damage to it ends the view.
- One drone and one missile for each player.
- Range: 300 blocks from the player. Full signal to 200 blocks. Below 25 percent the display flashes red and noise appears. At zero, "Signal lost" shows for 2 seconds and the view ends.
- Charge: 4 minutes of flight (4800 ticks). It charges at its start place in 2 minutes (2400 ticks). Warning at 20 percent.
- Explosion: power 2. Hold the right button for 1 second (20 ticks).
- Shift: the drone flies back by itself. The same key cancels this.
- The user approves each download. Noise sounds are generated, not downloaded.

## Decisions of this plan

- **Not `ServerPlayer.setCamera`.** The code of Minecraft 26.2 moves the body of the player to the camera in each tick (`absSnapTo`). Thus `ChunkMap.updateChunkTracking` and `ChunkMap$TrackedEntity.updatePlayer` get the place from `RemoteView` with a mixin.
- **The land around the body** goes away on the client if the drone is far. The client then does not move its own player, and the server ignores its motion packets. The server keeps the land of the body loaded with a ticket.
- **Signal** = 100 percent to 200 blocks, then a straight line to 0 percent at 300 blocks.
- **Charge** replaces fuel only while a player steers. The missions of the computer keep the fuel.
- **Gun:** a new weapon `drone_gun`, damage 3, 5 shots each second, 60 cartridges, range 60 blocks.
- **Descent:** the drone goes down with Ctrl. The spec uses Shift for the return, thus Shift cannot be used.

## Review Focus

- The player dies, leaves the game or goes through a portal during the view: the view ends, the land around the body is there again, and the drone falls.
- A second player shoots the body while the player looks through the drone: the view ends at the first damage.
- The view distance of the server is 4 chunks: the drone at 300 blocks shows its land, and the way back shows the land around the body.
- A changed client sends motion packets for the drone of a different player: the server refuses them.
- The server stops during a flight: the drone is saved at its place and does not fly after the start.

## Tasks

`J` is `src/main/java/io/github/suhass3106/civilizations`, `C` is `src/client/java/io/github/suhass3106/civilizations/client`. Tests have the same package below `src/test/java` or `src/gametest/java`. Run a unit test with `./gradlew test --tests '*ClassName'`. Run the game tests with `./gradlew runGameTest`, and register each new class in `src/gametest/resources/fabric.mod.json`.

### Task 1: Remote view

**Files:** Create `J/military/craft/RemoteView.java`, `J/mixin/TrackedEntityMixin.java`, `J/network/RemotePayloads.java`, `C/craft/RemoteCamera.java`, `C/mixin/RemoteBodyMixin.java`. Modify `J/mixin/ChunkMapMixin.java`, `J/mixin/ServerGamePacketListenerMixin.java`, the two mixin configuration files. Test: `RemoteViewGameTest`.

**Interfaces:**
- Produces: `RemoteView.start(ServerPlayer, Entity): boolean`, `RemoteView.end(ServerPlayer, End why)`, `RemoteView.eye(ServerPlayer): Optional<Entity>`, `End { KEY, DAMAGE, SIGNAL, CHARGE, DESTROYED, LEFT }`
- Produces: to the client `RemoteStart(int entity)`, `RemoteEnd(End why)`; to the server `RemoteLeave()`
- Produces: `RemoteCamera.isOn(): boolean`, `RemoteCamera.entity(): Optional<Entity>`

- [ ] Write the game tests:
  - `theBodyDoesNotMove`: the place of the player is the same after 100 ticks.
  - `theLandAroundTheEyeIsTracked`: with the eye 280 blocks away, `ChunkMap.isChunkTracked` is true for its chunk.
  - `entitiesNearTheEyeAreTracked`: a pig next to the eye is sent to the player.
  - `damageEndsTheView`, `deathEndsTheView`.
  - `theLandOfTheBodyComesBack`: after the end, the chunk of the body is tracked.
  - `motionPacketsOfTheBodyAreIgnored`.
- [ ] Run them. Expected: FAIL. Implement.
- [ ] Try it by hand before the next task: `/civ debug eye` puts an armour stand 280 blocks away and looks from it for 10 seconds. Give this test to the user. If land is missing, stop and correct this task first.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): a player looks from an entity that is far away`.

### Task 2: Signal, charge and return

**Files:** Create `J/sim/military/craft/DroneLink.java`, `J/sim/military/craft/DroneFlight.java`. Modify `J/sim/military/Craft.java` (`charge`, `startPlace`, optional in the codec). Test: `DroneLinkTest`, `DroneFlightTest`.

**Interfaces:**
- Produces: `DroneLink.signal(double distance): double` (0 to 1), `isWeak(double signal)`, `isLost(double signal)`
- Produces: `DroneLink.charge(int before, boolean flies, boolean atItsStart): int`, `FULL = 4800`, `isLow(int)`
- Produces: `DroneFlight.back(CraftMotion now, Vec3d start, MotionGround ground): CraftMotion`

- [ ] Write the tests: `fullSignalToTwoHundredBlocks` (200: 1.0), `halfSignalAt250` (0.5), `noSignalAt300` (0), `weakBelow25Percent` (276: weak, 274: not weak), `fourMinutesOfFlight` (4800 ticks: 0), `twoMinutesToCharge` (2400 ticks from 0: 4800), `itFliesBackAboveTheHills` (at least 8 blocks above the ground on the way), `itStandsAtItsStartPlace` (less than 0.5 blocks away, speed 0).
- [ ] Run them. Expected: they do not compile. Implement. Run them. Expected: PASS.
- [ ] Commit: `feat(craft): signal, charge and return of the drone`.

### Task 3: Steer the drone

**Files:** Create `J/military/craft/DroneControl.java`, `C/craft/DroneSeat.java`. Modify `CraftBody.interact`, `CraftDriving.move`, `CraftBodies.follow`, `civ_unit/drone.json`, `civ_weapon/drone_gun.json`, `craft_guns.json`, `craft_engines.json`, `en_us.json`. Test: `DroneGameTest`.

**Interfaces:**
- Consumes: `RemoteView`, `DroneLink`, `DroneFlight`, `RotorMovement`, `RotorCheck`, `EmptyFlight`.
- Produces: `DroneControl.start(ServerPlayer, CraftBody): boolean`, `DroneControl.operator(CraftBody): Optional<ServerPlayer>`, packets `DroneReturn()`, `DroneExplode()`

- [ ] Write the game tests: `aRightClickStartsTheView`, `nobodySitsOnADrone`, `oneDroneForEachPlayer`, `aPlayerOfADifferentKingdomIsRefused`, `theGunHitsAndUsesACartridge`, `theExplosionHasPowerTwoAndDestroysTheDrone`, `withoutSignalItFallsAndExplodes`, `withoutChargeItFalls`, `shiftBringsItBack`, `shiftAgainCancels`, `aDroneFromTheSkyCannotBeSteeredByAnOtherPlayer`.
- [ ] Run them. Expected: FAIL. Implement. `mayBoard` gives the rights. The gun and the explosion use the block damage of part 4.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): a player steers a drone`.

### Task 4: Display and noise of the drone

**Files:** Create `C/craft/DroneHud.java`, `C/craft/HoldRing.java`, `C/craft/SignalNoise.java`, `tools/radio_noise.py`, `sounds/craft/radio_noise.ogg`. Modify `CraftVoices`, `sounds.json`, `docs/sound-sources.md`, `en_us.json`. Test: `HoldRingTest`, `CraftSoundTest` (extend).

**Interfaces:**
- Consumes: `DroneLink`. The client calculates the signal from the distance. The server sends the charge one time each second.
- Produces: `HoldRing.share(int ticks): float` (20 ticks = 1), `SignalNoise.strength(double signal): float` (0 above 0.5, 1 at 0)

- [ ] Write the tests: `theRingIsFullAfterOneSecond`, `releasingTheButtonClearsTheRing`, `noNoiseAboveHalfTheSignal`.
- [ ] Implement the display: a cross in the middle, height and speed at the left, distance at the right, signal and battery at the top right with numbers, cartridges below, the keys for 5 seconds after the start. Below 25 percent the signal flashes red. "Signal lost" fills the screen with noise for 2 seconds.
- [ ] Make the noise sound with ffmpeg (`anoisesrc`). It is not a recording, thus the file in `docs/sound-sources.md` says "made by tools/radio_noise.py".
- [ ] Look at a picture of the display in the sizes 1920×1080 and 854×480. Nothing covers the cross.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): display and noise of the drone`.

### Task 5: End of part 6a

- [ ] Fill the row "drone" in `docs/craft-test-report.md`. Write ADR 0111. Add the test list to `docs/to-be-tested.md`.
- [ ] `./gradlew build` and the full `./gradlew runGameTest`. Expected: no failure. Commit. Start the game for the user.
