# 0096: A part shows only a signal that exists

Date: 2026-12-27

## Context

The design of the living structures gives a motion and a sound to 61 structures. Motion must show the simulation and must not change it. Some rows of the design name a cause that the game does not have.

## Decision

### Signals

- The server makes one `BuildingShow` for each building: activity, pace and pose. `TownShow` is the only place that reads the simulation for this.
- A factory works only if it made goods in the last economy step and its staff is at work. A workshop works only if it has an order. A library works only while research runs.
- Damage stops all parts, also the constant ones. When the building is broken or a ruin, the client does not draw the parts.
- An alarm stops the work. Changed on 2026-12-30: it does not stop the anti-air post, the coast battery, the missile site and the radar station. These structures watch for the enemy, and an attack is their work.
- A redstone lamp follows the work only in the radar station, the laboratory, the electronics factory, the power station and the missile site.
- The missile site has no launch order in the game. Its cause is: a missile is loaded, the crew is there, and an enemy aircraft is in contact. A rail goes up for this cause only. A launch is a decrease of the number of missiles.

### Parts

- A part can have limbs. A limb is a second shape on the same anchor with its own motion. The oil pump is one anchor with five shapes. A clock is one anchor with a face and two hands.
- The clock is drawn to 128 blocks, not to 64. The author painted hands on the clock faces of the town hall. If the moving clock goes away at 64 blocks, the painted hands show a wrong time.
- A clock covers the face of the author. The template does not change.
- The missile rails rest at 60 degrees. A flat rail is 8 blocks long and goes through the next rail or over the fence.
- The hoist keeps its chain in the structure. Only the load moves, and it has its own copy of the chain.

### Sound

- `sounds.json` gives a mod name to each sound, and each name points to the files of a vanilla sound. A recording replaces a sound without a change in the code.
- Changed on 2026-12-30: a name points to files, not to a vanilla event. An event brings its own range and volume. Because of this, the siren had 1% of its volume, and the radar motor stopped after 7 blocks. Each file now has the range of its sound: 24 blocks, or 96 blocks for the sounds of the whole town. A test checks this.
- A loop is a stroke that repeats after a fixed number of ticks. It is not a looping sound instance. A stroke stops by itself when the building stops, and no sound stays after a chunk goes away.
- The client plays the sounds of the parts. It plays the nearest six. Two equal sounds in 12 blocks become one.
- The server plays events: bells, horns, chimes and launches.
- The setting `structureSound` has an effect on the computer that plays the sound. On a client it stops the sounds of the parts. On the server it stops the events for all players.

## Consequences

- A structure whose signal does not exist has no motion for it. `docs/living-structures-progress.md` gives the list.
- The test `onlyTheListedPartsAreConstant` fails if a new part moves without a cause.
- The test `aPartOfWorkRestsInAnIdleBuilding` fails if a part of work moves in an idle building.
- A new part needs a name in `MovingPart`, a line in a parts file, and a shape. The contract test fails if one of them is not there.
