# 0086: Models move by the names of their bones

## Context

The mod has 44 craft models. Each one has different wheels, turrets, propellers and gear. An animation file for each craft is much work, and it cannot follow the look of the player. Soldiers must show their era and the colour of their kingdom, but no code can contain the name of an era or a unit. The driver of a large ship sat in the middle of the hull, thus inside the deckhouse.

## Decision

- The Blocksmith project in `blocksmith/` is the source of all craft, clothes and shot models. The Java model classes are generated.
- The start of a bone name tells what the bone does: `turret`, `barrel`, `wheel`, `propeller`, `gear`, `ramp` and others. `MovingParts` finds the bones and moves them. A model with its own animation file keeps it.
- `CraftMoves` calculates the movement (distance, turn, power, look) without Minecraft types.
- An era file has an optional field `clothes`. The server sends the clothes and the kingdom colour with the body of the soldier. Bones that start with `dye_` get the kingdom colour.
- Clothes later than the medieval era hide the armour. The armour still protects the soldier.
- A shot sends the id of its weapon. The client selects the model of the shot from this id. A shot with no model shows its item.
- The body of a unit has an optional field `helm`: the position of the driver.

## Consequences

- A new craft needs correct bone names, and no Java code for its movement.
- A data pack can give an era different clothes from the known sets. New sets need a model in the mod.
- A player cannot see the armour of a soldier of a later era.
- A turret of a craft without a player on it looks ahead.
