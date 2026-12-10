# 0003 Template sources and conventions

## Context

Buildings come from vanilla structure `.nbt` files. A binary file cannot be reviewed in a diff, and the author must be able to edit a template without a structure block in the game. The core also needs a fixed rule for the ground, the door and the seat of government.

## Decision

Each template has an ASCII source in `src/main/templates/<name>/level_<n>.txt`. The Gradle task `bakeTemplates` runs `TemplateBaker` and writes `src/main/resources/data/civilizations/structure/<name>/level_<n>.nbt`. The id of a template is `civilizations:<name>/level_<n>`. Both the source and the baked file are committed. `TemplateBakerTest.bakedFilesMatchSources` fails when a source changes and the baked file does not.

Conventions of every template:

- Layer `y = 0` is the ground layer. The builders place it at the levelled ground height.
- The origin `(0, 0, 0)` is also the pivot of a rotation. A rotation is an int `0..3`: quarter turns clockwise.
- Exactly one data-mode structure block with the metadata `entrance` marks the entrance. It is on layer 1, at the edge of the footprint. The marker becomes air.
- The town hall has exactly one `minecraft:lectern`. It is the ledger, the seat of government.
- A higher level contains the footprint of the lower level, with the same origin and the same entrance.

## Consequences

- A change to a template needs no code change, but it needs a run of `./gradlew bakeTemplates`.
- The baked file carries the data version of the game that ran the baker. After a game update, run the baker again.
- The first templates are simple. The author can replace them. A replacement must keep the conventions above.
- The loader refuses a template with no marker or with more than one marker.
