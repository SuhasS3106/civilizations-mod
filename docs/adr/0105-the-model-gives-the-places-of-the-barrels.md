# 0105: The model gives the places of the barrels

Date: 2026-12-27. Status: accepted by the user.

## Context

`CraftGuns` calculated the start of a shot from the size of the vehicle. Bullets of aircraft started at the eyes of the pilot. Thus shots did not come from the guns that the player sees. The server does not know the client models.

## Decision

- `blocksmith/entities/gun_places.py` reads the models and writes `data/civilizations/craft_guns.json`. The file has the axis, the ends, the limits and the turn speed of each barrel, and the place of the sight.
- The server (`GunCrew`, `GunSight`) and the client (`MovingParts`, `GunnerView`) use the same file. `GunPlacesTest` compares it with the models.
- The server turns each turret at a limited speed. A shot of a player goes where the barrel points, not where the player looks.
- The computer waits until its turret points at the target. Its shots start at the barrel, but they still go to the target with the usual spread. Thus the balance of the battles does not change.
- The server calculates the place of impact each 2 ticks and sends it to the driver with the reload times (`CraftSight`). The design said that the client calculates it. The server has the correct angle of the barrel, and one calculation cannot disagree with the shot.
- If a vehicle has two weapons, the turret follows the first weapon that can move.

## Consequences

- If a model with a gun changes, run `gun_places.py` again. The test fails if the author forgets it.
- The marker is later than the view by the delay of the network plus 2 ticks. The client moves it smoothly between two messages.
- The four cannons of a broadside have no marker for each barrel. The marker shows one of them.
