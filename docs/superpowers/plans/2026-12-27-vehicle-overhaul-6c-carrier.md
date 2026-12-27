# Vehicle overhaul 6c: carrier. Implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Planes start from a carrier and land on it, with the player or the computer as the pilot, and the ruler gives air orders from the royal screen.

**Architecture:** `DeckGround` puts the deck of each near carrier on top of the usual `MotionGround`, thus all flight code sees the deck as ground. `AirBase` is one interface for an airfield and a carrier, and `Missions` uses it in place of `Airfield`. The section "Air" is a new part of the royal screen.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, owo-lib screens, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-27-vehicle-overhaul-design.md`, part 6, "Carrier".

**Order:** It does not need 6a or 6b. It needs the weight and collision work of part 2.

## Global Constraints

- No comments in Java code. ADR 0112 records this work and replaces decision 4 of ADR 0101.
- The carrier holds 6 planes. The jet carrier holds 8 planes and 4 helicopters, as in the data.
- A plane starts and lands also while the ship moves. The speed of the ship is added.
- Planes on the ship get fuel, ammunition and repair from the stores of the ship.
- Orders: strike, patrol, escort and return. The section works for airfields and carriers.
- If the carrier sinks, planes in the air go to the nearest airfield of the kingdom.
- The server decides. Each new packet has a rate limit and a check. Old worlds load.

## Decisions of this plan

- **Hangar.** The deck of the carrier is 64×12 blocks and a bomber is 10 blocks wide. Six planes and a free runway do not fit on it. Thus 2 places are on the deck (3 on the jet carrier), and the other planes are below the deck. A plane below the deck has no body (`Craft.stowed`), but it has its own number, and it comes up when it gets an order or a player selects it.
- **Catapult:** the front 24 blocks of the deck. It brings a plane to 1.2 times its lowest flight speed plus the speed of the ship.
- **Cable:** the rear 24 blocks. A plane stops in 16 blocks if it touches the deck there with at most 1.5 times its lowest flight speed. If not, it flies on.
- **Free deck:** only one plane uses the catapult or the cable at a time. `Runway.next` decides the order, and a landing is first.
- **Computer pilots** land on a moving ship because the landing path is calculated from the deck in each tick.

## Review Focus

- The ship turns during a landing: the plane follows the new direction or flies a new circle. It does not land in the sea.
- The ship is in land that is not loaded and its planes are near a player: the planes keep a home and do not fall.
- A player stands on the catapult when a plane starts: the player is pushed away and does not stop the plane.
- The hangar is full and a plane wants to land: it goes to the nearest airfield, and the player gets a message.
- An old world has 6 planes at one point on the deck: they are sorted to the places and the hangar at the first tick.

## Tasks

`J` is `src/main/java/io/github/suhass3106/civilizations`, `C` is `src/client/java/io/github/suhass3106/civilizations/client`. Tests have the same package below `src/test/java` or `src/gametest/java`. Run a unit test with `./gradlew test --tests '*ClassName'`. Run the game tests with `./gradlew runGameTest`, and register each new class in `src/gametest/resources/fabric.mod.json`.

### Task 1: The deck is ground

**Files:** Create `J/sim/military/craft/FlightDeck.java`, `J/sim/military/craft/DeckGround.java`. Modify `UnitType.Body` and `CraftShape` (optional `deck`), `civ_unit/aircraft_carrier.json`, `civ_unit/jet_carrier.json`, `CraftBody.ground()`. Test: `DeckGroundTest`, `CarrierDeckGameTest`.

**Interfaces:**
- Produces: `FlightDeck(double height, double width, double catapult, double cable, List<DeckSpot> places)`
- Produces: `DeckGround(MotionGround base, List<Deck> decks) implements MotionGround`; `Deck(int craftId, CraftShape shape, CraftMotion hull)`; `deckAt(Vec3d place): Optional<Deck>`

- [ ] Write the tests: `theDeckIsHigherThanTheSea`, `besideTheDeckIsTheSea` (0.5 blocks outside the edge), `theDeckTurnsWithTheShip` (yaw 45), `aPlaneBelowTheDeckDoesNotJumpUp` (the deck counts only if the plane is at most 1 block below it), `aParkedPlaneMovesWithTheShip` (game test: the ship goes 50 blocks and turns 90 degrees, the plane has the same place on the deck).
- [ ] Run them. Expected: FAIL. Implement. The height comes from the model with `blocksmith`, as in ADR 0105.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): the deck of a carrier is ground for aircraft`.

### Task 2: Catapult, cable and hangar

**Files:** Create `J/sim/military/air/DeckGear.java`, `J/sim/military/air/Hangar.java`. Modify `CarrierDeck` (delete `moveWithCarrier` and the circle of 12 blocks), `Craft` (`homeShipId`, `deckPlace`, optional in the codec), `CraftBodies`, `PilotMovement`. Test: `DeckGearTest`, `HangarTest`, `CarrierFlightGameTest`.

**Interfaces:**
- Consumes: `FlightDeck`, `DeckGround`.
- Produces: `DeckGear.thrown(CraftMotion plane, CraftMotion ship, double lowestSpeed): CraftMotion`, `DeckGear.caught(CraftMotion plane, CraftMotion ship, FlightDeck deck, double lowestSpeed): boolean`, `DeckGear.stopped(CraftMotion plane, CraftMotion ship): CraftMotion`
- Produces: `Hangar.of(CivWorldState, MilitaryCatalog, Craft ship): Hangar`; `hasRoom(UnitType)`, `store(Craft): boolean`, `bringUp(int craftId): Optional<DeckSpot>`

- [ ] Write the tests: `theCatapultGivesTheFlightSpeed`, `theSpeedOfTheShipIsAdded`, `theCableStopsAPlaneInSixteenBlocks`, `aFastPlaneIsNotCaught`, `aPlaneOutsideTheRearIsNotCaught`, `sixPlanesHaveSixPlaces` (2 on the deck, 4 below), `theSeventhPlaneIsRefused`, `helicoptersHaveTheirOwnNumber`, `anOldWorldIsSorted`.
- [ ] Write the game tests `aPlayerStartsAndLandsOnAMovingShip` and `twoPlanesDoNotUseTheDeckTogether`.
- [ ] Run them. Expected: FAIL. Implement. The player starts with full throttle on the catapult. The display shows "Catapult ready".
- [ ] The jet carrier and the carrier get a visible cable and catapult rail only if the current model has them. If not, write it to `docs/issues.md`.
- [ ] Run the tests. Expected: PASS. Commit: `feat(craft): catapult, cable and hangar of the carrier`.

### Task 3: Missions from a ship

**Files:** Create `J/sim/military/air/AirBase.java`, `J/sim/military/air/ShipBase.java`. Modify `Airfield`, `Missions`, `Mission` (`airfieldId` becomes the number of a base, with an optional field for the ship), `AircraftFlight`, `KingAir`, `CarrierDeck.sendHome`, the codec of the mission. Test: `ShipBaseTest`, `MissionsTest` (extend), `CarrierMissionGameTest`.

**Interfaces:**
- Produces: `interface AirBase { CraftMotion place(Craft); Vec3d start(); Vec3d approach(); double yaw(); boolean isDamaged(CivWorldState); boolean isStaffed(); boolean supply(CivWorldState, Craft, UnitType); }`; `Airfield` and `ShipBase` implement it
- Produces: `AirBase.homeOf(CivWorldState, MilitaryCatalog, Craft): Optional<AirBase>`
- `Result.ON_A_CARRIER` is deleted.

- [ ] Write the tests: `aMissionStartsFromAShip`, `thePlaneComesBackToTheShipAtItsNewPlace`, `theShipGivesFuelAndAmmunition` (the stores of the ship decrease), `withoutFuelInTheShipNoMissionStarts`, `aSunkShipSendsItsPlanesToAnAirfield`, `withoutAnAirfieldTheyLandOnTheNearestGround`, `oldMissionsLoad`, `aKingUsesHisCarrier`.
- [ ] Run them. Expected: FAIL. Implement. Repair on the ship uses `sim/military/craft/Repair.java` with the stores of the ship.
- [ ] Run the tests and all tests of the package `sim.military.air`. Expected: PASS. Commit: `feat(air): missions start from a carrier`.

### Task 4: Section "Air" of the royal screen

**Files:** Create `C/screen/section/AirSection.java`, `J/ui/view/AirViews.java`, `J/realm/AirRequests.java`, `J/network/AirPayloads.java`. Modify `ViewPart`, `RoyalScreen`, `MapComponent` (select a target), `en_us.json`. Test: `AirViewsTest`, `AirRequestsGameTest`.

**Interfaces:**
- Consumes: `AirBase`, `Missions.give`, `Missions.support`, `Missions.escort`.
- Produces: `ViewPart.AirPart(List<BaseRow> bases)`; `BaseRow(String name, boolean ship, int places, List<PlaneRow> planes)`; `PlaneRow(int craftId, String typeId, State state, int fuel, int ammunition)`, `State { READY, BELOW_DECK, FLIES, RETURNS, REPAIRS, NO_FUEL }`
- Produces: packets `AirOrder(int craftId, Order order, Optional<Vec3d> target)` with `Order { STRIKE, PATROL, ESCORT, RETURN }`, and `BringUp(int craftId)`; both need `Right.ORDER_ALL`

- [ ] Write the tests: `eachAircraftIsAtItsBase`, `aStrikeNeedsATarget`, `aStrikeOnAFriendIsRefused`, `returnEndsAMission`, `withoutTheRightNoOrder`, `aPlaneThatAPlayerFliesTakesNoOrder`.
- [ ] Run them. Expected: FAIL. Implement. The bases are at the left, the aircraft of the selected base are in the middle, the map is at the right. The order buttons are below the map. A button that is not active has a tooltip with the reason.
- [ ] The section shows only if the kingdom has an aircraft or a base.
- [ ] Look at a picture of the section in the GUI scales 2, 3 and 4.
- [ ] Run the tests. Expected: PASS. Commit: `feat(realm): section for aircraft and their orders`.

### Task 5: End of part 6c and of the vehicle overhaul

- [ ] Write ADR 0112, and put a link to it at decision 4 of ADR 0101. Fill all empty cells of the table in `docs/craft-test-report.md`. Close the related points in `docs/issues.md`.
- [ ] Add the test list to `docs/to-be-tested.md`, with a section for two players (one steers the ship, one lands).
- [ ] `./gradlew build` and the full `./gradlew runGameTest`. Expected: no failure. Commit. Start the game for the user.
