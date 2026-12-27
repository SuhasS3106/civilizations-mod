# Report of the soldier brains

State on 2026-12-27 at 11:50. All four levels are a part of the mod.

Level 4 has 56.7 percent against level 3 in the arena. The user accepted a limit of 53 percent for this level (ADR 0103). In Minecraft its swordsmen win clearly against level 3, but its archers are almost equal to level 3. The check `brains.archer4v3` fails for this reason. Against the rules, level 4 is not better than level 3.

Level 2 has the necessary 60 percent against level 1 in the arena. Its archers do not win against level 1 in Minecraft.

Level 3 has 63.8 percent against level 2 in the arena. In Minecraft it wins more battles than it loses against level 2, but it does not have the 60 percent of the checks: swordsmen 56 percent, archers 59 percent. The checks `brains.swordsman3v2` and `brains.archer3v2` fail for this reason. Level 3 is in the mod because it is better than level 2 and much better than the rules in the two measurements.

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
| Level 3 swordsmen against rules swordsmen | 100 | 97 | 2 | 1 |
| Level 3 archers against rules archers | 100 | 79 | 20 | 1 |
| Level 3 swordsmen against level 2 | 100 | 56 | 25 | 19 |
| Level 3 archers against level 2 | 100 | 59 | 36 | 5 |
| Level 4 swordsmen against rules swordsmen | 100 | 91 | 8 | 1 |
| Level 4 archers against rules archers | 100 | 74 | 23 | 3 |
| Level 4 swordsmen against level 3 | 100 | 66 | 16 | 18 |
| Level 4 archers against level 3 | 100 | 51 | 45 | 4 |

The check `brains.archer2v1` fails: "the brain won only 0.45 of the battles". All four level 2 checks also report that the longest tick is too long (143 to 923 ms). The training used the processor and the graphics card at the same time, so these times are not a correct measurement.

Archers lose against swordsmen with shields. This is correct (ADR 0089).

## Training arena

Measured in Java with `judgeBrains` and 1000 setups (2000 battles). This is the measure of `BrainTest`.

| Level | Against | Won | Wins | No winner | Losses | In the mod |
|---|---|---|---|---|---|---|
| 1 | Rules | 77.9 % | 1558 | 65 | 377 | yes |
| 2 | Rules | 88.3 % | 1766 | 59 | 175 | yes |
| 2 | Level 1 | 65.7 % | 1314 | 261 | 425 | yes |
| 3 | Rules | 91.4 % | 1828 | 20 | 152 | yes |
| 3 | Level 2 | 63.8 % | 1276 | 108 | 616 | yes |
| 4 | Rules | 89.9 % | 1797 | 18 | 185 | yes |
| 4 | Level 3 | 56.7 % | 1134 | 99 | 767 | yes |

## Weights

| File | Source |
|---|---|
| `close_1` | `build/brains/eight` |
| `shooter_1` | `build/brains/seven` |
| `close_2`, `shooter_2` | `build/brains/judge2`: from the older level 2 weights, method `climb`, seed 302, approximately 60 generations |
| `close_3`, `shooter_3` | `build/brains/v3d`: from level 2, method `climb`, seeds 501, 701, 801, 901 and 1001 |
| `close_4`, `shooter_4` | `build/brains/v4`: from level 3, method `climb`, seed 1101, 363 generations in two hours |

The folder `build` is not in the repository.

## What the training showed

- The method `climb` (ADR 0089) is much better than the genetic method. Level 2 went from 52 to 60.7 percent in the C++ arena in 5 minutes.
- Two copies of the same brain win approximately 43 percent each, because approximately 14 percent of the battles have no winner. Thus 60 percent is a large step for level 3. Level 3 sees more of the ground than level 2, but it does not react faster.
- Level 3 increased by less than 1 percentage point in 10 generations. One generation takes 5 to 6 seconds.
- `--noise 0.1 --rate 0.03` is too large for level 3. It went down to 36 percent.
- `--kind close` and `--kind shooter` change the mix of the battles, also for the measurement. Do not compare their percentages with the percentages of `--kind both`.

## Next steps

1. Find out why the results of archers in Minecraft are lower than in the arena. Do this before more training.
2. Continue level 4 from its best weights:
   `build/brains/trainer.exe --method climb --level 4 --folder build/brains/v4 --resume yes --generations 100000 --seconds 28800 --population 2048 --setups 4 --seed 1201 --noise 0.05 --rate 0.01 --lower 1 --rules 0 --equal 1 --target 64`
3. Measure it with `./gradlew.bat judgeBrains -Pbrains=build/brains/v4 -Psetups=1000`. At 60 percent, copy `close_4.bin` and `shooter_4.bin` into the resources, do the checks `brains.*4v.*` in Minecraft, and remove the special limit (ADR 0103).
