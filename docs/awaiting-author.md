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

## Royal screen look (docs/design/royal-screen-target.webp)

The plan now follows the target image. Two points wait for the author:

1. The map stays a flat top-down map in vanilla map colours. A painted angled view needs art for each building. Is the flat map acceptable for now?
2. The village list shows one card, because the slice has one village. Must the mod support more than one ruled village (a spec change)?

## Plan 7, open question

Open question from the review on 2026-12-13: if no citizen can be a farmer, the FOOD need stays. The village then orders one field after the other until the treasury is at the reserve. Must growth stop the FOOD need when no farmer is available?
