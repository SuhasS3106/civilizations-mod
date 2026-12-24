# Step 7b: Trained Brains Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Small networks, trained before a release, select the actions of soldiers and squads at four levels.

**Architecture:** `NetworkMind` is a second `SoldierMind`. Fixed rules make the list of permitted actions, and the network selects one. A Gradle task trains the networks with a genetic algorithm in the arena of plan 5a.

**Tech Stack:** Java 25 only (no machine learning library), JUnit, Gradle task.

**Spec:** D 12.4 to 12.7.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Hidden layers: level 1 `24, 24`; level 2 `50, 50, 50`; level 3 `80, 80, 80`; level 4 `128, 128, 128`. 48 inputs for a soldier.
- Rules always do: obey the order, find the path, use doors, stay out of lava, fire and deep falls.
- A level is correct only if it wins at least 60 percent of equal battles against the level below. Level 1 plays against the rules and only reports.
- Points: order 40, win 30, living friends 20, damage 10. Less for hits on friends, running without permission, wasted ammunition and doing nothing.
- No learning in the world of a player. A soldier record stores no network. A smarter soldier has no more health or damage.
- The switch `soldier_brain` stays `rules` until the author changes it.

## Review Focus

- A network file is missing or has a wrong size: the soldier uses the rules, and the log says it.
- An input is not a number (a division by zero distance): the result is still a permitted action.
- No action is permitted: the soldier holds.
- The switch changes in the middle of a battle: the next decision uses the new brain.
- Far battles: a brain level has no bodies there. Its effect must come from the calibration, or a player gets a different result near and far.

---

### Task 1: The network

**Files:** Create in `M/sim/military/brain/`: `Network.java`, `Inputs.java`, `BrainLevel.java`, `NetworkMind.java`, `SquadNetwork.java`; `M/data/BrainFiles.java`; tests `NetworkTest`, `InputsTest`, `NetworkMindTest`.

**Produces:** `Network(int[] layers, float[] weights)`, `void run(float[] in, float[] out)` (no allocation, `tanh` in hidden layers), `Network.read(DataInput)`, `write(DataOutput)`; `Inputs.fill(SoldierView, BrainLevel, float[48])`; `NetworkMind(Function<BrainLevel, Network>, RuleMind)`; `BrainLevel.of(kingdom)` from the finished topics (militia, drilled, veteran, professional); binary files `civ_brain/<unit>_<level>.bin`.

- [ ] Tests: `knownWeightsGiveAKnownResult`; `sizeOfLevelFourIsBelow160Kilobytes`; `directionsAreRelativeToTheLook`; `levelOneSeesOnlyItsOwnFight` (squad inputs are 0); `inputsStayBetweenMinusOneAndOne`; `forbiddenActionIsNeverSelected` (10,000 random networks and views); `noNumberInputGivesAPermittedAction`; `missingFileUsesTheRules`.
- [ ] Cost test: 240 decisions each 10 ticks with level 4 are below 0.6 ms at p95 in one tick, with the inputs reported separately. Commit.

### Task 2: The training

**Files:** Create `T/tools/brain/Trainer.java`, `Score.java`, `Population.java`; tests `ScoreTest`, `PopulationTest`; Gradle task `trainBrains` (`-Punit`, `-Plevel`, `-Pgenerations`, `-Pseed`).

**Produces:** `Score.of(ArenaResult, Order) -> double`; `Population.next(List<Scored>, SplittableRandom) -> List<Network>`.

- [ ] First values: population 128, 20 battles for each network and generation, the best 16 stay, crossover plus noise with sigma 0.05. Opponents: one half rules, one half older winners. Random ground, numbers, weapons and orders (`strict` and `flexible`) in each battle.
- [ ] Tests: `perfectSquadGets100Points`; `idleSquadLosesPoints`; `hitOnAFriendLosesPoints`; `sameSeedGivesTheSameNetworks`; `populationLearnsASimpleTask` (walk to a post: score above 90 percent after 50 generations).
- [ ] The task writes a checkpoint for each 10 generations and can continue. It uses all processors except two. Commit.

### Task 3: Squad network and four levels

- [ ] The squad network selects `HOLD, FLANK, FOLLOW, BACK`. Train the squad and the soldiers together after the soldiers alone reach the rules.
- [ ] Train `swordsman` and `archer`, levels 1 to 4. Test with 1,000 battles that were not in the training. Record the shares in `docs/brain-report.md`. Train again if a level is below 60 percent.
- [ ] Commit the `.bin` files with the seed and the command that made them, and ADR 0073.

### Task 4: In the game

**Files:** Modify `SoldierDriver`, `BattlePairsCheck`, `Calibration` (a value for each brain level), `docs/to-be-tested.md`. Test `BrainGameTest`.

- [ ] Game tests: `switchChangesTheBrainInARunningBattle`; `networkSoldierObeysHold`; `networkSoldierStaysOutOfLava`; `reactionTimeFollowsTheLevel` (first values 20, 10, 10 and 5 ticks).
- [ ] Near battles in Minecraft: each level against the level below, 100 battles. At least 60 percent. Run the pairs of plan 7 again with `network`. Commit.
- [ ] Manual check: the author plays the same battle with `rules` and `network` and selects the default.

**Proof:** `docs/brain-report.md` shows at least 60 percent for levels 2, 3 and 4 in the arena and in Minecraft.
