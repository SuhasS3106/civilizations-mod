# Placement preview, two-way rotation and stair entrance

## Intent

The player must see the building before they place it. The player must also see where the entrance is, and the entrance must be the stairs of the building. Then the player can put the stairs on the village road and not destroy other buildings.

## Current state

- The ghost shows only the entrance box and the dashed buffer rectangle. The see-through shell of block faces (`GhostRenderer`) does not show in the game. This is a defect.
- The R key turns the building 90 degrees clockwise only.
- The `@entrance` key uses its own cell. A cell holds one key, so the entrance cannot be on a stair block. In the town hall, warehouse and train station, the entrance is in a front corner. The road check uses that corner, so the road rule feels random.

## Goals

1. The ghost shows the real blocks of the building, see-through, with a tint: green when the place is valid, red when it is not valid, amber when the player must confirm a demolition, grey while the server has not answered.
2. The ghost shows the entrance block with a solid outline and an arrow on the ground. The arrow points out of the building.
3. R turns the building 90 degrees clockwise. Shift+R turns it 90 degrees counter-clockwise.
4. In a model file, the entrance key can mark a real block. The block is built as usual.
5. The model baker refuses a model when the entrance is not on the outer edge of the footprint.

## Non-goals

- No change to the road rule. A village road must touch a side of the entrance block, or the block below that side.
- No change to which buildings the player can place, or to costs.
- The author marks the stairs in the models. The baker does not find stairs automatically.

## Anti-goals

- The preview must not cost more frame time than one small chunk. Do not build the mesh again on each frame.
- Old model files must still bake. The old `key E @entrance` form stays valid.

## Approaches

| Approach | Trade-off | Decision |
|---|---|---|
| Real block models, see-through and tinted | Best to read. The mesh is built once for each rotation. Needs the block model render API of this Minecraft version. | Selected. |
| Wireframe of block edges | Cheapest. Hard to read for roofs and stairs. | Not selected. Fallback if the block model API blocks the work. |
| Repair the flat face shell only | Small change. All faces have one colour, so the shape is hard to read. | Not selected. |

## Design

### Model file format

A key line can end with `@entrance` after a block state:

```
key ! minecraft:cobblestone_stairs[facing=north,half=bottom] @entrance
```

The baker writes the block as usual and records its position as the entrance. The old form `key E @entrance` (no block) stays valid. Exactly one cell in the model must use an entrance key. The entrance cell must be on the outer edge of the footprint: at least one of its four horizontal neighbours is outside the footprint columns that have blocks, or outside the model size.

The baked `.nbt` must carry the entrance position and the block. Use a separate entrance record in the structure data, or a data marker next to the block. The builder selects the method. `TemplateLoader` must read it and give one entrance and the block.

### Ghost

- Build the mesh from the real block models once for each start payload and rotation. Draw it see-through with the tint above.
- Draw the entrance outline in the verdict colour (green on road, red with `NOT_ON_ROAD`, white while pending). Draw an arrow on the ground in front of the entrance, in the outward direction.
- Keep the dashed buffer rectangle.
- First find why the current face shell does not show, and record the cause in the plan, so that the new mesh does not have the same defect.

### Rotation

- Add a key mapping "rotate counter-clockwise". Default: Shift+R, or a separate key if the key mapping system cannot use a modifier. The builder selects and records it.
- The rotation stays a value from 0 to 3. Counter-clockwise is `(rotation + 3) % 4`.

### Models

- Fix the entrance in the town hall, warehouse and train station: put it on the middle stair of the front stairs. The player can move it later.

## Left to the builder

- How the baked `.nbt` stores an entrance on a real block.
- The exact render API calls for see-through block models in this Minecraft version.
- The arrow shape.
