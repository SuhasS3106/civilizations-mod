# Report of the soldier brains

State on the morning of 2026-12-27. The work is paused. Levels 1 and 2 are a part of the mod. Levels 3 and 4 have no weights in the mod, so soldiers of these levels use the rules.

Level 2 has the necessary 60 percent against level 1 in the arena. Its archers do not win against level 1 in Minecraft. Level 3 does not have 60 percent against level 2. The training of level 4 did not start.

## Minecraft

10 against 10 on open ground. "Rules" is the normal AI. The level 2 lines are from the weights that are in the mod now.

| Battle | Battles | Won | Lost | No winner |
|---|---|---|---|---|
| Rules swordsmen against rules archers | 100 | 72 | 28 | 0 |
| Level 1 swordsmen against rules swordsmen | 100 | 100 | 0 | 0 |
| Level 1 archers against rules archers | 100 | 64 | 29 | 7 |
| Level 1 swordsmen against rules archers | 100 | 74 | 25 | 1 |
| Level 1 archers against rules swordsmen | 100 | 5 | 95 | 0 |
| Level 2 swordsmen against rules swordsmen | 100 | 100 | 0 | 0 |
| Level 2 archers against rules archers | 100 | 75 | 22 | 3 |
| Level 2 swordsmen against level 1 | 100 | 70 | 15 | 15 |
| Level 2 archers against level 1 | 100 | 45 | 51 | 4 |
| Level 3 swordsmen against level 2 (not in the mod) | 30 | 17 | 10 | 3 |
| Level 3 archers against level 2 (not in the mod) | 30 | 14 | 15 | 1 |

The check `brains.archer2v1` fails: "the brain won only 0.45 of the battles". All four level 2 checks also report that the longest tick is too long (143 to 923 ms). The training used the processor and the graphics card at the same time, so these times are not a correct measurement.

Archers lose against swordsmen with shields. This is correct (ADR 0089).

## Training arena

Measured in Java with `judgeBrains` and 1000 setups (2000 battles). This is the measure of `BrainTest`.

| Level | Against | Won | Wins | No winner | Losses | In the mod |
|---|---|---|---|---|---|---|
| 1 | Rules | 77.9 % | 1558 | 65 | 377 | yes |
| 2 | Rules | 88.3 % | 1766 | 59 | 175 | yes |
| 2 | Level 1 | 65.7 % | 1314 | 261 | 425 | yes |
| 3 | Rules | 89.2 % | 1783 | 38 | 179 | no |
| 3 | Level 2 | 47.5 % | 950 | 264 | 786 | no |

## Weights

| File | Source |
|---|---|
| `close_1` | `build/brains/eight` |
| `shooter_1` | `build/brains/seven` |
| `close_2`, `shooter_2` | `build/brains/judge2`: from the older level 2 weights, method `climb`, seed 302, approximately 60 generations |
| Level 3, not in the mod | `build/brains/v3d`: from level 2, method `climb`, seeds 501, 701, 801 and 901 |

The folder `build` is not in the repository.

## What the training showed

- The method `climb` (ADR 0089) is much better than the genetic method. Level 2 went from 52 to 60.7 percent in the C++ arena in 5 minutes.
- Two copies of the same brain win approximately 43 percent each, because approximately 14 percent of the battles have no winner. Thus 60 percent is a large step for level 3. Level 3 sees more of the ground than level 2, but it does not react faster.
- Level 3 increased by less than 1 percentage point in 10 generations. One generation takes 5 to 6 seconds.
- `--noise 0.1 --rate 0.03` is too large for level 3. It went down to 36 percent.
- `--kind close` and `--kind shooter` change the mix of the battles, also for the measurement. Do not compare their percentages with the percentages of `--kind both`.

## Next steps

1. Continue level 3 from the best weights. Two hours is a good first limit:
   `build/brains/trainer.exe --method climb --level 3 --folder build/brains/v3d --resume yes --generations 100000 --seconds 7200 --population 2048 --setups 4 --seed 1001 --noise 0.05 --rate 0.01 --lower 1 --rules 0 --equal 1 --target 64`
2. Measure it with `./gradlew.bat judgeBrains -Pbrains=build/brains/v3d -Psetups=1000`. At 60 percent, copy `close_3.bin` and `shooter_3.bin` into the resources and do the checks `brains.*3v.*` in Minecraft.
3. Train level 4 from level 3 with the same command, with `--level 4`, without `--resume`, and with a new seed.
4. Find out why level 2 archers win against level 1 in the arena but not in Minecraft.
5. Do the game tests. `reactionTimeFollowsTheLevel` fails until level 4 has weights. `BrainTest` fails for levels 3 and 4 until they have weights.
