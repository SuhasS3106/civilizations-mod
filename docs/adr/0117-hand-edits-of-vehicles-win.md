# 0117: Hand edits of vehicles win over the scripts

Date: 2026-12-29. Status: accepted.

## Context

Scripts in `blocksmith/entities/` make the vehicle models, the seats and the extra collision boxes. The author now changes them by hand in Blender, with the tab "Vehicle" of the add-on mc-blocksmith. If a script runs again, it writes over the work of the author.

The data of each seat has a yaw and a pose, but the game did not use them. A person in a seat always sat, and looked in the direction of the head.

## Decision

- **A file of marks.** `blocksmith/hand_edits.json` has the vehicles that the author changed. Each vehicle has a list of parts: `model`, `seats`, `solids`. The add-on adds the mark in the same save.
- **The scripts obey the marks.** `kit/hand_edits.py` reads the file. `Craft.save` does not write a marked model. `seat_places.py` keeps the seats of a marked vehicle, and makes only the seats of new roles. `solid_places.py` keeps the boxes of a marked vehicle.
- **Sizes have no mark.** The unit file is the source of the width, height and length. No script writes them.
- **Places of guns and exhausts come from the model.** `gun_places.py` and `exhaust_places.py` have no marks. The add-on runs them after each change of a model.
- **The author can remove the marks** with the button "Give Back to Scripts".
- **The game uses the yaw and the pose.** `SeatTurn` changes only the picture of the person on the client. The body stays in the direction of the seat. If the head turns more than 85 degrees, the body follows it.

## Consequences

- A change in a model script has no effect on a marked model. The script prints a message.
- The marks must be in git together with the models.
- All persons in crafts now stand, sit and turn as the data says. The data has 89 seats with the pose `stands`, and rowers look to the side.
- `gun_places.py` has a fixed table for some guns. The muzzles of these guns do not follow a change of the model.
- An extra collision box does not turn with a turret.
