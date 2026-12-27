# 0103: Level 4 brains need 53 percent

Date: 2026-12-27. Status: accepted by the user.

## Context

`BrainTest` needs 60 percent of the battles for each level against the level below (ADR 0089). After two hours of training, level 4 has 56.7 percent against level 3 in the arena. The training increased the result by only 1 to 2 percentage points in the last hour.

In Minecraft, level 4 swordsmen win 66 and lose 16 of 100 battles against level 3. Level 4 archers win 51 and lose 45, thus they are almost equal to level 3. Without weights, level 4 soldiers use the rules, which are much weaker.

## Decision

- The weights of level 4 are a part of the mod.
- `BrainTest` needs 53 percent for level 4. Levels 2 and 3 keep 60 percent.
- The checks `brains.*` in Minecraft keep 60 percent for all levels.

## Consequences

- The check `brains.archer4v3` fails until the archers are better.
- When new weights of level 4 have 60 percent, remove the special limit.
