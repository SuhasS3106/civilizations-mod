# Decisions that wait for the author

The agents accepted these decisions provisionally, so that work can continue. Read each decision. Approve it or change it.

## Plan 7, village growth (docs/superpowers/plans/2026-12-12-village-growth.md)

The plan header asks the author to approve the section "Design decisions" before Task 1. The orchestrator accepted all seven decisions provisionally on 2026-12-12:

1. Growth builds for a need (FOOD, BEDS, STORAGE), not for a building id.
2. Priority is FOOD, then BEDS, then STORAGE. Only one need at a time.
3. Growth needs a ruled village, `autoGrowth` on, a non-legacy town hall, no other growth job in the queue, and approval at or above `strikeThreshold`.
4. Growth keeps a treasury reserve (default 50). Player orders ignore the reserve.
5. A far village keeps its need, and orders the building when the area loads. Labour starts at the order (ADR).
6. The site search uses the road network and is capped at 2000 placements for each attempt.
7. `autoGrowth` is on for a new crown and off for villages in old saves.

## Royal screen client (provisional, queue 3)

The agent built the screens in Java with owo components, not XML templates. It used flat theme colours, no textures or icons, and plus and minus buttons for the tax rate. See `docs/issues.md`, "Royal screen client shortcuts". Approve it or ask for the XML and the texture art.

## Royal screen look (docs/design/royal-screen-target.webp)

The plan now follows the target image. Two points wait for the author:

1. The map stays a flat top-down map in vanilla map colours. A painted angled view needs art for each building. Is the flat map acceptable for now?
2. The village list shows one card, because the slice has one village. Must the mod support more than one ruled village (a spec change)?

## Plan 7, open question

Open question from the review on 2026-12-13: if no citizen can be a farmer, the FOOD need stays. The village then orders one field after the other until the treasury is at the reserve. Must growth stop the FOOD need when no farmer is available?

## Town hall, train station and warehouse definitions (provisional)

The agent chose these values on 2026-12-13. Approve them or change them. The files are `src/main/resources/data/civilizations/civ_building/town_hall.json`, `warehouse.json` and `train_station.json`.

| Building | Level | Cost (coins) | Requires | Effect |
|---|---|---|---|---|
| Town hall | 3 | 240 | 4 houses | build radius 112 |
| Town hall | 4 | 480 | 6 houses | build radius 128 |
| Town hall | 5 | 960 | 8 houses | build radius 144 |
| Warehouse | 1 to 5 | 80, 160, 320, 640, 1280 | none, none, 2, 2, 3 warehouses | storage 1024, 2048, 4096, 8192, 16384 |
| Train station | 1 | 200 | 1 town hall | none |
| Train station | 2 to 5 | 400, 800, 1600, 3200 | 4, 6, 8, 10 houses | none |

The train station has no effect yet, because the mod has no transport rule. Buffers: town hall 3, train station 3, warehouse 2.

## Entrance marker of the new templates

All new templates put the entrance marker at the corner `(0, 1, 0)`, behind the building. The door is on the other side. A player must put the road at the back corner of the hall to place it. This is the most probable reason why the author could not place the town hall near a path. The code follows ADR 0003, so it is correct. The agent did not move the markers, because the templates are the art of the author. Decide where each marker goes. ADR 0003 also asks for the same entrance at all levels of a building. The hall doors are at different cells in each level.

## Decided on 2026-12-13 (author away: "go ahead with all the best decisions")

The agent decided these questions. Each has an ADR. The author can still change them.

1. Entrance marker of the new templates: the marker is at the front row of level 1, in the column x = 0, at the same cell in all levels. See ADR 0020. This closes the section "Entrance marker of the new templates".
2. FOOD need with no farmer: growth skips the FOOD need when no living adult non-trader citizen exists. See ADR 0021. This closes the section "Plan 7, open question".
3. Trader rule: a TRADER slot fills only with a citizen that has trade data. See ADR 0022.
4. Container rule: only a player take costs reputation. A hopper drain costs nothing. See ADR 0023.
5. Daylight gamerule: the simulation follows server ticks when `advance_time` is off. See ADR 0024.
