# 0113: High parts of ships, and solid vehicles with Lithium

Date: 2026-12-28. Status: accepted.

## Context

[ADR 0107](0107-weight-empty-aircraft-and-solid-vehicles.md) made vehicles solid. Two problems stayed:

- The mod Lithium replaces the entity collision of Minecraft. Its code does not call `EntityGetter.getEntityCollisions`, thus `EntityGetterMixin` had no effect. A player with Lithium could walk through each tank and ship.
- A ship was one flat deck. A player could walk through its bridge, its funnels and its turrets.

The data also gave the flight deck of the two carriers a height of 5.5 and 6 blocks. The deck of the models is at 2 blocks.

## Decision

- **Lithium.** `fabric.mod.json` sets the Lithium options `mixin.entity.collisions.movement` and `mixin.entity.collisions.intersection` to `false`. The other parts of Lithium stay active. The game tests load Lithium if its file is in `run/mods`.
- **High parts from the model.** `blocksmith/entities/solid_places.py` reads each ship model and writes `craft_solids.json`. A part is solid if it is at least 0.9 blocks wide, or if it is a post at least 1.2 blocks high. Sails, ropes, rails, yards and oars are not solid. Long parts that lean are not solid. Run the script again after each change of a ship model.
- **`HighParts`** loads the file. The game does not send the parts, because the client and the server have the same file.
- **`HullBoxes`** adds the parts to the flat deck. A person can stand on a roof, and the ship carries the person at that height.
- **Free place.** A person who leaves a seat of a ship goes to the nearest place on the deck that is not in a part. A person who walks on the deck of a moving ship stops at a part, or goes along it.
- **Flight deck.** The flight deck of the two carriers is at the height of the model (4 blocks since [ADR 0114](0114-large-carriers-with-real-aircraft.md)). A test compares it with the solid deck.

## Consequences

- This replaces the sentence "The boxes do not include the bridge" of ADR 0107.
- Entity movement does not get the speed increase of the two Lithium options.
- A turret is solid in its position of rest. Its boxes do not turn with the barrel.
- A new ship must have an entry in `craft_solids.json`. `HighPartsTest` fails if it does not.
