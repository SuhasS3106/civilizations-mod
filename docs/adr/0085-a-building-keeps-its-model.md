# 0085: A building keeps its model

## Context

A level of a building can have more than one model. A generated town uses six models for the house. A building did not record its model, so demolition and upgrades always used the first model. Demolition then left parts of the other models in the world. Demolition also changed the ground layer to air. A large field left a hole of 17 by 17 blocks.

## Decision

- Each building records the template id of its model. Generation, a new order and an upgrade set it.
- The save has an optional field for the model. The schema version does not change. An empty model means that the model is not known.
- For a building with no known model, demolition and upgrades compare the blocks in the world with each model of the level. Models with the same footprint as the building come first. The model with the largest part of equal blocks is used.
- The seat of the ruler, the work positions and the siege damage run frequently. They do not compare blocks. They use the recorded model, or the first model if it is not known.
- Demolition puts dirt in the ground layer of the building. All blocks above it become air.
- A building at the waterside gets no dirt, because its lowest layer is below the water.

## Consequences

- Demolition removes all of a generated house, also in an older world.
- A building in an older world that has much damage can get the wrong model. Some of its blocks then stay.
- A large field with water in its ground layer leaves flat dirt, not a hole.
- In an older world, siege damage on a house uses the first model until an upgrade records the correct model.
