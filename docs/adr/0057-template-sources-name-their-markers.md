# 0057: Template sources name their markers

## Context

A template source marks one cell as the entrance with `@entrance`. The original structures also hold other structure-block markers, named `staff` and `work`. The `staff` markers tell the game where workers stand. The `work` markers are for a later feature: no code reads them yet. The source format had no key for them, so baking a converted source dropped them.

## Decision

A key whose state starts with `@` marks a structure-block cell. The name after `@` becomes the marker metadata. For example, `key S @staff` bakes to a structure block with metadata `staff`. `@entrance` keeps its meaning. The entrance rules still apply to `@entrance` only: exactly one per file, on the outer edge.

## Consequences

- Converted structures keep every marker when baked.
- The Python exporter in the add-on does not write named markers yet. A source with `staff` or `work` markers must be edited by hand or produced by another tool.
- A marker name has lowercase letters only. The baker refuses other names. Only `@entrance` can follow a block state.
- The baker does not know which names the game reads. `TemplateLoader` removes only the `entrance` and `staff` markers. A marker with a different name, or with a typo in its name, becomes a visible structure block in the world. This is also true for `work` until the code reads it.
