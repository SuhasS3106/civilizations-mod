# 0095: A moving part is an anchor block and a shape file

Date: 2026-12-27

## Context

Structures have parts that must move, for example the radar dish and the water wheel. The author builds full structures and can replace them at any time. A template can keep only block states. Worlds from before this change have buildings with the full wheel and the full dish.

## Decision

- The block `civilizations:moving_part` marks a part. Its state has two properties: `part` and `facing`. Its block entity keeps the `BuildingShow` of the building. The client draws the part.
- A file beside the template gives the pivot and the boxes, for example `radar_station/level_1.parts.txt`. The template of the author does not change.
- The task `bakeTemplates` cuts the blocks of the boxes out of the baked structure and puts the anchor at the pivot. It writes the blocks to `assets/civilizations/moving_part/<part>.json`. The word `copy` adds blocks to the part and also keeps them in the structure.
- New shapes come from `src/main/parts/<part>.txt`. Their anchor needs an empty cell.
- One shape file serves the client and the server. The client draws it. The server uses it to find the old blocks of a building.
- An old building gets its anchors when a player is near. The server step compares the template with the world, removes the old blocks of the part, and puts the anchor. It removes a block only if its id is equal to the id in the shape file. It does nothing while builders work on the building.
- An upgrade or a demolition of an old building that has no anchor uses the old blocks of the part, so no part of a wheel stays in the air.
- The server step looks at each building again after 30 seconds. This also repairs a building that the builders repaired.

## Consequences

- A player can break an anchor. The part goes away, and the server puts the anchor back after some seconds.
- An anchor has a block entity, so a shot does not break it. When the building is broken or a ruin, the client does not draw the part.
- Parts have no collision.
- If the author changes a template, the box can be wrong. The bake task and the contract test then fail with the name of the part.
- If a player built something in the cell of an anchor, the building has no part. The server does not remove blocks of a player.
