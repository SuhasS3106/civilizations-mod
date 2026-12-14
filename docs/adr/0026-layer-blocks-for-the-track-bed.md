# 0026 Layer blocks for the track bed

## Context

The client draws the rails along the curve of a line. The track bed under the rails must follow the height of the curve. Full blocks and slabs give steps of half a block. At a gentle grade, these steps show under the rails.

## Decision

The mod adds three layer blocks: `ballast_layer`, `stone_brick_layer` and `grass_layer`. Each block has the property `layers` from 1 to 16. Each layer is 1/16 of a block high.

- The block properties use `forceSolidOn()`, so flowing water does not remove a thin block.
- The blocks have no item and drop nothing. Only builders place them.
- `isValidSpawn` returns false.
- All three blocks are in the tag `civilizations:rail_bed`.
- `LayerModelGenerator` writes the 3 blockstate files and the 48 model files. The files are committed. A test fails when a file does not match the generator (the same method as ADR 0003).
- The top of `grass_layer` uses the vanilla grass block tint source, so its colour comes from the biome.

We did not choose a block with an angled top face. It needs a custom model loader. It is possible later.

## Consequences

- The step under the rails is at most 1/16 of a block.
- After a change to the generator, run `./gradlew generateLayerModels`.
- The generated files have LF line ends in `.gitattributes`, so the test also passes on a Windows checkout.
