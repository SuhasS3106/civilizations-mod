# 0093. The model of a gun gives its sight line, and the weapon data gives its scope

## Context

When the player aimed, each gun moved by the same distance. This distance was correct for only one height of the sights. On the other guns, the sights were above or below the centre of the screen. The start of the bullet in first person was also one fixed place for all guns.

The sniper rifle needs a view through its scope. To draw the world a second time in the lens is slow.

## Decision

- The generator `blocksmith/items/guns.py` makes the models. It also writes `assets/civilizations/gun_views.json`. For each gun, this file contains the place of the muzzle, the height of the sights, the height of the ring sight, and the movement to the eye.
- The client reads this file for the aim movement and for the start of the bullet in first person.
- The weapon data has the field `scope` in `handling`. When the aim of a gun with a scope is complete, the client hides the gun and draws a round view on the full screen. The field `aimed_view` gives the zoom, and the mouse becomes slower by the same factor.
- The client calculates in each frame if the scope shows. It keeps no state for it.

## Consequences

- A person who changes a gun model must run the generator again. `GunViewTest` fails if the model and the file do not agree.
- A new weapon gets a scope from its data, with no new code.
- The scope cannot stay on the screen after a change of item, a screen, a death or a change to third person, because there is no state to clear.
- The player does not see the area around the scope.
- The rocket launcher has a model and a sight line, but it is not a weapon. It needs a shell that explodes, and the bullets do not have this.
