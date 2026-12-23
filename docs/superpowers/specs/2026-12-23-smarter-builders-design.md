# Smarter builders: design

Status: approved by the author in conversation on 2026-12-23. Branch: `feat/smarter-builders`. Do not merge to `main` without the author.

## Intent

A player who watches a building site sees villagers who know what they do. Today the builders look stupid. The author said that the teleport after a timeout is a cop-out, and that the builders must become smarter.

## Causes in the current code

- A village releases about 1 block for each builder each second. A builder needs about 1 second to swing, and more time to walk. The backlog grows. Above 64 items, the executor places each block after 10 ticks, with or without a builder. Builders also stop using scaffolding.
- The backlog is a strict list (ADR 0008). A builder takes the next item, not a near item. Then it waits until all earlier items are placed.
- A builder teleports when the straight distance to its item does not decrease for 120 goal ticks. A walk around a house can cause this.
- The reach is 3.5 blocks from the feet. Builders need scaffolding for blocks that a player can reach from the ground.
- The game tests pass with all of these faults, because no test measures them.

## Goals

- While a player watches, only a builder that is in reach places or removes a block.
- A builder takes near work, stays in its own part of the site, and does not wait for other builders.
- A builder never teleports while a player watches. This includes the timeout, a block that lands on a citizen, and a citizen that a block would seal in.
- A builder that cannot do an item does something sensible: another route, scaffolding, different work, or a new way out.
- While a player watches, construction waits for the builders. A building is finished only after its last block is placed.
- Tests measure teleports, blocks placed with no builder in reach, and idle time.

## Non-goals

- Railway builders keep their claims, order and grace time. They use the same movement code, so they also lose the timeout teleport.
- Sites with no player near keep the fast pacing with no builder.
- Builders do not carry materials.

## Anti-goals

- A timeout that hides a failure to find a path.
- A site that stops for ever because one block is difficult.

## Approaches

1. **Tune the current list.** Increase the reach, the grace time and the teleport time. This is small, but builders still wait for each other and blocks still appear alone. Rejected.
2. **Open work with one claim for each builder (chosen).** The backlog stays an ordered list, so saves do not change. The builders can take any item that is open. Each builder picks the best open item for itself.
3. **A site foreman that plans full routes.** It gives the best routes, but a player who changes the site makes the plan wrong. It costs more and is difficult to test. Rejected.

## Rules

### Open work

- The backlog divides into stages: a run of items with the same kind, and the same height for placed and removed blocks, in column order. Attachments, such as torches and doors, already form their own run.
- An item is open when it is in one of the first three stages, and no item of an earlier stage remains in its column or in the 8 columns around it.
- When terrain is cleared or levelled, only the first item of each column is open.

### Choice

A builder prefers, in this order of weight: items in reach from where it stands, near items, items near its last block, and earlier stages. It avoids items near the current work of a different builder, and the cell in which it stands.

### Reach

The reach is 4.5 blocks from the eyes to the centre of the block. This is a new setting, because saved config files hold the old value.

### Movement

- A builder looks for all standing places from which it reaches the item, and walks to the one with the best path. It does not stand in the cell of the item.
- If no place has a path, it uses scaffolding as in ADR 0035.
- If its position does not change, it makes a new path. After three failures it gives the item back.
- An item that is given back is free for other builders at once. The same builder waits before it tries again.

### Ways out

- A block is not placed while a citizen stands in its cell, or while it would seal a citizen in. The citizen walks away first. The builder does other work.
- If a citizen has no walking route out, it opens a wall: it removes the smallest number of building blocks, walks out, and the removed blocks go back into the backlog. It does not open blocks that hold items.

### Last resort

If all builders fail on an item many times, a builder walks to the nearest place that it can reach and places the block from there. The log gets a warning with the position. This keeps the site alive and shows the fault. It is not a teleport, and the tests require that it does not occur.

### Construction clock

- While a player watches a site, the village releases no new work when 64 or more items wait.
- A job whose work is all released completes only when the backlog is empty.
- If no builder body exists, a watched site waits. Builders of a watched site get bodies before other citizens.

## Left to the implementer

Weights, wait times and class structure. Record the change of ADR 0008 and ADR 0035 in a new ADR.
