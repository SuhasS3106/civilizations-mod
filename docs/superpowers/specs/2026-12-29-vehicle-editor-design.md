# Vehicle editor in Blender: design

Date: 2026-12-29. Status: accepted by the user.

## Intent

The user corrects the vehicles by hand, because the scripts are not exact enough. The user can change the model, the collision boxes and the seats of a vehicle, and save them into the mod.

## Approaches

| Approach | Result |
|---|---|
| Extend the Blocksmith add-on for Blender | Selected. Blender already has move, turn, scale, undo and a 3D view. |
| An editor on localhost | Not selected. All of that must be made again. |

## What the user sees

The tab "Vehicle" in the side bar of Blender has these parts:

1. **Vehicle.** A list with a search field, and the button Open. The vehicle opens in its own scene.
2. **Model.** Each box of the model is one object. Each bone is one empty object with the name of the bone. Buttons: Add Box, Duplicate, Delete, Add Bone. A box that the user turns gets its own bone on save, because Minecraft can only turn bones. If the size of a box changes, its paint stretches with it.
3. **Collision.** The main box is orange. The extra boxes are red. Each vehicle can have extra boxes.
4. **Seats.** Each seat is a figure with the name of its role. The figure shows the place, the yaw and the pose. The panel has the pose and the `inside` flag.
5. **Z-fighting.** Check finds the visible faces that are in the same plane and overlap. Go To selects the two boxes and marks the place.
6. **Save to Mod.** It writes only the files that change, and gives a list of them. Give Back to Scripts removes the protection.

## Rules

- A save without a change writes no file.
- A save keeps the line endings and the layout of each file.
- If a step of the save fails, all files go back to their earlier contents.
- If a file changed on the disk after Open, the save stops.
- The save warns before it writes if a moving bone is gone or has a new name, if two seats are too near, if a seat is outside, or if a box is not correct for a ship.
- The save runs `gun_places.py` and `exhaust_places.py` after a change of the model.
- The scripts do not change a part that the user edited ([ADR 0117](../../adr/0117-hand-edits-of-vehicles-win.md)).

## Main box

| Vehicle | Box in the editor | Note |
|---|---|---|
| Land | `width`, `height`, `length` | |
| Ship | `width`, `seat_height`, `length` | The panel also has `height`. A carrier gets the same value in `deck.height`. |
| Aircraft | 2 blocks at most, `height`, `length` | The panel has `width`. |

The game rounds the length up to a full block. The box shows this length.

## Seats in the game

The game used only the place and the `inside` flag. Now it also uses the pose and the yaw. The body looks along the seat. The head follows the look of the person. If the look is more than 85 degrees from the seat, the body follows.

## Not in this work

- Animation files, trains, shots and clothes.
- Collision boxes that turn with a turret.
