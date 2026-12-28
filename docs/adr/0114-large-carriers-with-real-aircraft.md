# 0114: Large carriers with real aircraft

Date: 2026-12-28. Status: accepted.

## Context

The models of the two carriers had small aircraft on the deck. They were part of the model, and a player could not use them. The carriers were 12 and 14 blocks wide. A real aircraft is 9 to 12 blocks wide, thus it did not fit next to the runway.

## Decision

- **No model aircraft.** The models have no aircraft. They have painted parking places at the places in `civ_unit/*.json`. `ships.py` reads these files, thus the paint and the places agree.
- **Size.** The aircraft carrier is 104 x 32 blocks and the jet carrier is 120 x 38 blocks. The flight deck is 4 blocks above the water.
- **Places.** The aircraft carrier has 5 places on the deck and the jet carrier has 8. The runway in the middle is 10 blocks wide and stays free. `AirWingTest` makes sure that the largest aircraft of the era fits on each place.
- **Real aircraft (`AirWing`).** A carrier from a debug command gets an aircraft on each place: 5 fighters, or 7 jet fighters and 1 helicopter. They are usual craft records in the hangar of the ship. A player can board them and start.
- **A shipyard gives an empty carrier.** The kingdom must pay for each aircraft.
- **Parts to click and hit.** A ship with a flight deck has a grid of parts below the deck. No part covers an aircraft on the deck. Other ships keep one row of parts.
- **Berths.** `DockFront` uses the width of the ships for the distance from the dock and between the ships.

## Consequences

- This replaces the number of places in [ADR 0112](0112-carrier-operations.md) and the deck height in [ADR 0113](0113-high-parts-of-ships-and-lithium.md).
- A carrier in an old world gets the new size. It gets no new aircraft. If it is near the land or a dock, it can touch it.
- A carrier needs more water in front of the dock. The dock examines only the first 23 blocks.
- After a change of a place, run `ships.py`, the export, and the scripts for guns, seats and solid parts.
