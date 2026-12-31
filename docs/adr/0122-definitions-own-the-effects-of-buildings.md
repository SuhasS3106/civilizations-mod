# 0122. The definitions own the effects of buildings

Date: 2026-12-31. Status: accepted.

## Context

A finished building kept a copy of its effects, beds and job places in the save. A change in the data files had no effect on it. Thus, two equal farms could give different quantities of food, and a correction of the balance did not reach an old world.

## Decision

- The definition of the building is the truth for the effects, the beds and the job places.
- `BuildingEffects.refresh` puts the numbers of the data files into all finished buildings. It runs at the start of a world and after `/reload`.
- The save keeps its copy. The copy is used only when the definition or the level is not in the data files.
- A damaged building stays stopped. It gets the new numbers after the repair.
- An upgrade ends the damage of a building. A refresh does not stop it again.
- The capacity of the stockpile changes only by the difference of the storage numbers. Thus, a flag settlement keeps its first capacity.
- A smaller stockpile does not remove goods. The capacity stays at the quantity of the goods.

## Consequences

- Old worlds get each change of the balance.
- The first buildings of a flag settlement (`Flags.starterBuildings`) have their own numbers in the code. They also get the numbers of the data files after the next start.
- A building that was in construction during `/reload` gets the new numbers at the next start or `/reload`.
