# Vehicle overhaul 5: seats. Implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Players change seats with a key, as in PUBG. Soldiers change places immediately, and a different player gets a request.

**Architecture:** `Craft.crew` stays the list of the soldiers in the seats. `CraftSeats` on the server adds the players of each `CraftBody`, because players are passengers and are not saved. `SeatPlan` is pure logic and answers who may go where. The client gets the list of seats with one packet and shows it.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-27-vehicle-overhaul-design.md`, part 5.

## Global Constraints

- No comments in Java code. Decisions go to an ADR (next number: 0110).
- The server decides each change of a seat. Each new packet has a rate limit and a check.
- Ctrl + 1 to Ctrl + 9 goes to a seat. One more key goes to the next seat. All keys are in the Controls screen.
- A request ends after 10 seconds. One request at a time for each player, and 5 seconds between requests. "Y" accepts, "N" refuses.
- A loader makes the reload 25 percent faster, but only while a player is in the crew.
- No new models in this part. A seat that needs an interior goes to `docs/issues.md`.
- Vehicles with one seat do not show the list.

## Decisions of this plan

- **A soldier in the seat of the gunner does not block the player.** A player who drives can fire, except while a different player is in the seat of the gunner. The computer gunner fires only if the player does not fire for 3 seconds and there is a war.
- **Weapons of a seat.** The first gunner has the first weapon of the unit. `gunner_2` and `gunner_3` have the next weapons, or the other side of the ship if there is no next weapon. The driver has the machine gun of a tank.
- **A player gets in.** The player takes the first free seat, in the order driver, gunner, others. If all seats have soldiers, the player takes the seat of the driver, and that soldier takes the next free seat or gets out.
- **The key for the next seat** is "B". The request uses "Y" and "N". The two keys act only while a request is on the screen.
- **`DeckAnchor` stays** for persons who walk on a ship. Ctrl + number also works from the deck.

## Review Focus

- Two players press the same key in the same tick: one gets the seat, the other gets a message.
- The player who gets a request leaves the vehicle or the game: the request ends, and nobody moves.
- The driver changes seat at full speed: the vehicle continues with its motion and does not jump.
- The vehicle is destroyed with 3 players in it: each player gets out at a safe place.
- A server and a player with a low connection speed: the seat list shows the state of the server, not a guess.

## Tasks

`J` is `src/main/java/io/github/suhass3106/civilizations`, `C` is `src/client/java/io/github/suhass3106/civilizations/client`. Tests have the same package below `src/test/java` or `src/gametest/java`. Run a unit test with `./gradlew test --tests '*ClassName'`. Run the game tests with `./gradlew runGameTest`, and register each new class in `src/gametest/resources/fabric.mod.json`.

### Task 1: Rules of the seats

**Files:** Create `J/sim/military/craft/SeatPlan.java`, `J/sim/military/craft/SeatRequests.java`. Test: `SeatPlanTest`, `SeatRequestsTest`.

**Interfaces:**
- Produces: `sealed interface Occupant permits Nobody, Npc(SoldierId id), Human(UUID id)`
- Produces: `SeatPlan(List<String> seats, Map<String, Occupant> taken)` with `seatOf(UUID): Optional<String>`, `move(UUID player, String seat): SeatPlan.Change`, `enter(UUID player): Change`, `leave(UUID player): SeatPlan`, `next(UUID player): Optional<String>`
- Produces: `Change(Kind kind, SeatPlan plan, Optional<SoldierId> getsOut)`, `Kind { MOVED, SWAPPED, ASKS, REFUSED }`
- Produces: `SeatRequests.ask(UUID from, UUID to, int craft, String seat, long tick): boolean`, `answer(UUID to, boolean yes, long tick): Optional<Request>`, `drop(UUID player)`, `LASTS = 200`, `PAUSE = 100`

- [ ] Write the tests: `anEmptySeatIsTakenImmediately`, `aSoldierChangesPlaces` (the soldier has the old seat of the player), `aPlayerIsAsked` (`ASKS`, and the plan does not change), `aFullVehiclePutsTheDriverOut`, `nextGoesAroundAndSkipsPlayers`, `aRequestEndsAfterTenSeconds` (answer at tick 201 is empty), `oneRequestInFiveSeconds`, `aPlayerWhoLeavesEndsTheRequest`, `anUnknownSeatIsRefused`.
- [ ] Run them. Expected: they do not compile. Implement. Run them. Expected: PASS.
- [ ] Commit: `feat(craft): rules for seats and seat requests`.

### Task 2: More than one player in a vehicle

**Files:** Create `J/military/craft/CraftSeats.java`. Modify `CraftBody` (`canAddPassenger`, `driver()`, `positionRider`, `isLocalClientAuthoritative`, `getDismountLocationForPassenger`), `CraftDriving.board` and `move`, `CraftBodies.follow`. Test: `CraftSeatsGameTest`.

**Interfaces:**
- Consumes: `SeatPlan`.
- Produces: `CraftBody.seats(): CraftSeats`; `CraftSeats.plan(CivWorldState): SeatPlan`, `seatOf(Entity): Optional<String>`, `apply(SeatPlan.Change)`
- Produces: synchronised field `SEAT_IDS` on `CraftBody`: the entity number of the person in each seat, thus `driver()` gives the same answer on client and server.
- `CraftBody.driver()` returns the player in the seat "driver", not the first passenger.

- [ ] Write the game tests: `threePlayersSitInATank`, `onlyTheDriverSteers` (`CraftDriving.move` from the gunner returns false), `aSoldierTakesTheOldSeat` (`Craft.crew` has it), `destructionPutsAllPlayersOut`, `aSaveDoesNotKeepPlayersInSeats`.
- [ ] Run them. Expected: FAIL. Implement. The `SeatPlan` writes soldiers back to `Craft.crew`. `Crew.moveUp` does not move a soldier into a seat that a player has.
- [ ] Run the tests and all classes `*Helicopter*`, `*Craft*`, `*Vehicle*`. Expected: PASS. Commit: `feat(craft): more than one player sits in a vehicle`.

### Task 3: Keys, list and requests

**Files:** Create `J/network/SeatPayloads.java`, `J/military/craft/SeatChanges.java`, `C/craft/SeatKeys.java`, `C/craft/SeatHud.java`. Modify `C/input/RawKeys.java`, `C/input/CivKeys.java`, `en_us.json`. Test: `SeatChangesGameTest`, `SeatKeysTest`.

**Interfaces:**
- Consumes: `SeatPlan`, `SeatRequests`, `CraftSeats`.
- Produces: to the server `SeatMove(int craft, int seat)`, `SeatAnswer(boolean yes)`; to the client `SeatList(int craft, List<SeatRow> rows, int own)` with `SeatRow(String role, String name, Kind kind)`, and `SeatAsk(String player, String role, int ticks)`
- Produces: `CivKeys.NEXT_SEAT` (B), `SEAT_YES` (Y), `SEAT_NO` (N), `SEATS` (nine keys, 1 to 9, that need Ctrl)

- [ ] Write the tests: `ctrlAndANumberDoesNotChangeTheHotbar`, `seatNumberOutsideTheListIsRefused`, `aPlayerOutsideTheVehicleCannotMove`, `yesSwapsTheTwoPlayers`, `noKeepsThem` (the first player gets "%s refused"), `theListIsSentOnlyWhenItChanges`.
- [ ] Run them. Expected: FAIL. Implement. Minecraft has no key with Ctrl in `KeyMapping`, thus `SeatKeys` reads the nine mappings and the Ctrl key before the hotbar does.
- [ ] The list is at the left edge, in the middle of the height: number, role, name. The own seat is bright, an empty seat is grey. It shows for 5 seconds after a change and while Ctrl is down.
- [ ] The request is above the hotbar: "%s wants your seat (gunner). [Y] Yes [N] No", with a bar that becomes shorter.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): keys, list and requests for seats`.

### Task 4: Work of each seat

**Files:** Create `J/sim/military/craft/SeatWork.java`, `C/craft/Binoculars.java`. Modify `CraftGuns` (`fire`, `ticksLeft`, `showTheSight`), `GunnerView`, `GunCrew`, `VehicleDriving`, `AircraftFlight`. Test: `SeatWorkTest`, `SeatWorkGameTest`.

**Interfaces:**
- Produces: `SeatWork.weapons(UnitType type, String seat, boolean gunnerIsAPlayer): List<String>`, `SeatWork.reload(int interval, boolean loaderIsThere, boolean playerInTheCrew): int`, `SeatWork.looksFar(String seat): boolean`

- [ ] Write the tests:
  - `theGunnerHasTheMainGun` and `theDriverHasTheMachineGun` for the battle tank with a gunner who is a player.
  - `aDriverAloneHasAllWeapons`.
  - `aLoaderMakesTheReloadFaster`: `reload(80, true, true)` is 60, `reload(80, true, false)` is 80.
  - `sailorsSpottersAndGuardsLookFar`.
  - Game test `theVehicleKeepsItsOrder`: the player goes from driver to gunner in a vehicle with an order. The soldier drives on to the same place.
  - Game test `withoutAnOrderItStops`; for an aircraft `withoutAnOrderItCircles`.
- [ ] Run them. Expected: FAIL. Implement. Binoculars use the zoom of `GunnerView` with the factor 8 and the scope picture of the mod.
- [ ] The driver can mark a place on the map of the royal screen for the soldier who drives. This uses the order `move` of the squad.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): each seat has its weapon, its view and its work`.

### Task 5: Place and pose of each seat

**Files:** Create `J/military/craft/SeatPlaces.java`, `data/civilizations/craft_seats.json`, `blocksmith/entities/seat_places.py`. Modify `CraftBody.positionRider`, `HiddenPilotMixin`, the renderer of the soldiers in vehicles. Test: `SeatPlacesTest`.

**Interfaces:**
- Produces: `SeatPlaces.of(String model, String seat): Optional<SeatPlace>`; `SeatPlace(Vec3d place, double yaw, Pose pose, boolean inside)`, `Pose { SITS, STANDS, LIES }`

- [ ] Write the tests: `everySeatOfEveryUnitHasAPlace`, `noSeatIsOutsideTheVehicle` (inside length and width plus 1 block), `twoSeatsAreNotAtTheSamePlace` (at least 0.5 blocks apart).
- [ ] Run them. Expected: FAIL.
- [ ] Write the places with Blender from the models, as in ADR 0105. For an open vehicle, make a picture of each seat with a person in it and look at each one. Persons with `inside` are not drawn from the outside.
- [ ] Write each seat that has no room in its model to `docs/issues.md`, with the name of the vehicle and the seat.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): place and pose of each seat`.

### Task 6: End of part 5

- [ ] Fill the column "Seats" in `docs/craft-test-report.md`. Write ADR 0110. Add the test list to `docs/to-be-tested.md`, with a section for two players.
- [ ] Repeat the battle check of two computer armies (`docs/battle-load-report.md`). Expected: the share of wins changes by at most 2 percent.
- [ ] `./gradlew build` and the full `./gradlew runGameTest`. Expected: no failure. Commit. Start the game for the user.
