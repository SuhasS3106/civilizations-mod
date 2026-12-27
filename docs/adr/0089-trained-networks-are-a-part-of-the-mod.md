# 0089: Trained networks are a part of the mod, and CUDA trains them

## Context

Soldiers have four brain levels, from `MILITIA` to `PROFESSIONAL`. A small network selects the action of a soldier. The plan (step 7b) used Java only for the training. Each level needs hundreds of generations, and each generation has thousands of battles. A graphics card does one generation of level 2 in 2 to 3 seconds.

A brain that won in the arena lost in Minecraft, because the arena did not agree with the game. These differences had the largest effect:

- In the arena, each fighter took the nearest enemy at each decision. The game uses `TargetScore`, and it keeps a target for some time.
- In the arena, a fighter stepped back from its target. The game steps back from the nearest enemy.
- The speed of a step back was not the same. One value cannot agree with the game for the rules and for the brains.

Two rules of the training also gave bad results:

- The score gave points for living friends in a battle without a winner. Swordsmen learned to stand with their shields up and wait.
- Many battles were archers against swordsmen. The units decide the result of such a battle, not the brain. These battles gave little information.

## Decision

- The files `civ_brain/close_<level>.bin` and `civ_brain/shooter_<level>.bin` are a part of the mod. The game reads them and does not train.
- `tools/brain/trainer.cu` trains them on a graphics card (CUDA). The task `trainBrains` builds and starts it. The mod and its tests do not need CUDA.
- The arena exists two times: in Java (`sim/military/battle/arena`) and in C++ (`tools/brain/arena.h` and `fight.h`). The two must stay equal. The Java arena measures the result of the C++ training (`judgeBrains`).
- The trainer has two methods. `genetic` keeps the best networks and changes them. `climb` (since 2026-12-27) is an evolution strategy: it changes one network in many random directions, two opposite networks for each direction. The battles of the two networks have equal setups. The difference of their scores gives the direction of the next step. Use `climb` for levels 2 to 4. The genetic method did not get level 2 above 55 percent against level 1 in 300 generations. `climb` got it above 60 percent in 50 generations.
- The score of `climb` gives more points for a win (`--winpoints`) and for the difference of the damage of the two sides (`--edgepoints`). A battle without a winner thus has almost no value, and the brain does not learn to wait.
- A level starts from the weights of the level below.
- Each training battle has a random speed for a step back, from 0.8 to 1.06.
- Archers against swordsmen are at most 20 percent of the training battles. They are not a part of the measurement.
- If the order is to attack, living friends give points only after a win.
- The brain has no special rule for a type of enemy. Archers lose against swordsmen with shields in an equal battle. This is correct, and the author confirmed it on 2026-12-26.
- Minecraft has the last word. A level is good only if it wins there also.
- `soldier_brain` stays `rules` until the author changes it.

## Consequences

- A change to the combat rules in the arena needs two changes, one in Java and one in C++. After it, train the levels again, from level 1 to level 4.
- A change to level N makes the measurement of level N+1 old.
- A computer without an NVIDIA card can build and test the mod, but it cannot train a brain.
- The numbers of the arena and of Minecraft are not equal. `docs/brain-report.md` shows the two.
