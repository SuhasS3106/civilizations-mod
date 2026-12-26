# Report of the soldier brains

State on the night of 2026-12-26. The work is paused. Levels 1 and 2 are a part of the mod. Levels 3 and 4 have no weights in the mod, so soldiers of these levels use the rules.

## Minecraft

10 against 10 on open ground. "Rules" is the normal AI.

| Battle | Battles | Won | Lost | No winner |
|---|---|---|---|---|
| Rules swordsmen against rules archers | 100 | 72 | 28 | 0 |
| Level 1 swordsmen against rules swordsmen | 100 | 100 | 0 | 0 |
| Level 1 archers against rules archers | 100 | 64 | 29 | 7 |
| Level 1 swordsmen against rules archers | 100 | 74 | 25 | 1 |
| Level 1 archers against rules swordsmen | 100 | 5 | 95 | 0 |
| Level 2 swordsmen against rules swordsmen (older weights) | 100 | 98 | 1 | 1 |
| Level 2 archers against rules archers (older weights) | 100 | 74 | 20 | 6 |
| Level 2 swordsmen against level 1 (older weights) | 100 | 43 | 21 | 36 |
| Level 2 archers against level 1 (older weights) | 100 | 46 | 51 | 3 |

**The level 2 weights in the mod are newer than the weights in these four lines.** No check in Minecraft used the newer weights.

Archers lose against swordsmen with shields. This is correct (ADR 0089).

## Training arena

The trainer measured the level 2 weights in the mod: 54.7 percent won against level 1. The runs of this last training had approximately 80 to 86 percent won against the rules.

Level 3 is not complete. After 120 of 300 generations it won 82 percent against the rules, but only 35 percent against level 2. Its weights are in `build/brains/final`, which is not in the repository.

## Weights

| File | Source |
|---|---|
| `close_1` | `build/brains/eight` |
| `shooter_1` | `build/brains/seven` |
| `close_2`, `shooter_2` | `build/brains/final`: seed 2, then `--resume yes` with seed 22 and the present score rules |

## Next steps

1. Do the checks `brains.*` in Minecraft with the present level 2 weights.
2. Continue level 3: `build/brains/trainer.exe --level 3 --kind both --folder build/brains/final --resume yes --generations 300 --setups 64 --seed 33 --target 90`. Then train level 4.
3. Find out why many battles between two trained groups of swordsmen have no winner. They stand with their shields up and wait.
4. Do the game tests. `reactionTimeFollowsTheLevel` fails until level 4 has weights. `BrainTest` needs levels 2, 3 and 4, and 60 percent against the level below.
