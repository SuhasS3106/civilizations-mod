# ADR 0112: Aircraft on carriers and air orders

Date: 2026-12-28
Status: Accepted. It replaces decision 4 of [ADR 0101](0101-decisions-after-the-code-audit.md).

## Context

Aircraft could stand on a carrier, but no mission could start from it. The deck was not ground for the flight code. The aircraft moved with the ship only because the server put them there again in each tick. Orders for aircraft were possible only with commands.

## Decision

1. **The deck is ground (`FlightDeck`, `DeckGround`).** `civ_unit/*.json` gives the height and width of the deck, the length of the catapult and the cable, and the places for aircraft. `DeckGround` puts the deck of each near carrier on top of the usual ground. Thus all flight code sees the deck as ground. The deck counts only for an aircraft that is at most 1 block below it.
2. **Places and hangar (`Hangar`).** The carrier holds 6 aircraft. The jet carrier holds 8 aircraft and 4 helicopters. Only 5 places (8 on the jet carrier) are on the deck, see [ADR 0114](0114-large-carriers-with-real-aircraft.md). The other aircraft are below the deck (`Craft.stowed`) and have no body. If an aircraft must come up and the deck is full, an aircraft without a mission goes down.
3. **Catapult and cable (`DeckGear`).** The front 24 blocks bring an aircraft to 1.2 times its lowest flight speed plus the speed of the ship. The rear 24 blocks stop an aircraft that is not faster than 1.5 times its lowest flight speed. The speed is compared with the speed of the ship.
4. **One type for the home of an aircraft (`AirBase`).** `Airfield` and `ShipBase` are the two forms. `Missions` uses only `AirBase`. A mission stores the number of the ship in an optional field, thus old worlds load.
5. **The ship supplies its aircraft.** Fuel and ammunition come from the stores of the ship. The ship has no store for metal, thus a repair on a ship uses fuel.
6. **When the home is lost.** If the ship sinks, its aircraft go to the nearest airfield of the kingdom. An aircraft that stands away from its ship without a mission loses the ship as its home. If a player steers an aircraft when its ship sinks, the player keeps the controls.
7. **The section "Air" (`AirViews`, `AirSection`, `AirRequests`).** The royal screen shows this section only if the kingdom has an aircraft or a base. It shows the bases, the aircraft of the selected base, and a map. The orders are strike, patrol, escort and return. Strike, patrol and escort need a target that the player selects on the map. A strike is possible only if the settlement nearest to the target belongs to an enemy.
8. **The server decides.** An order needs the right `ORDER_ALL`. The server limits the number of requests, checks the owner of the aircraft and the numbers of the target, and calculates the height of the target. An aircraft that a player steers takes no order.
9. **Return.** An aircraft that waits stays at its base and its mission ends. An aircraft in the air comes back. An aircraft that takes off at that moment refuses the order until it is in the air.

## Consequences

- `/civ` commands and the section "Air" use the same rules in `Missions`.
- A place on the ship is a place relative to the ship. The server calculates it again in each tick, thus computer pilots can land on a ship that moves.
- A strike or an escort always goes to a place, not to an aircraft or an army.
- The models of the two carriers show the catapult rail and the cables since [ADR 0114](0114-large-carriers-with-real-aircraft.md).
