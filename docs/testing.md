# Testing

## Commands

| Command | Use |
|---|---|
| `./gradlew.bat build` | Compile, run unit tests, run Checkstyle. Gradle skips the tasks that are up to date. |
| `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:behaviour*"` | Run only the game tests that match the filter. |
| `./gradlew.bat runGameTest` | Run all game tests, but not the manual tests. |
| `./gradlew.bat runGameTest -PmanualGameTests "-PgameTestFilter=civilizations-gametest:guard*"` | Run the game tests that match the filter, with the manual tests. |
| `./gradlew.bat runGameTest -PwithWaystones "-PgameTestFilter=civilizations-gametest:square_waystone*"` | Run the tests of the town square with the mod Waystones. The files of Waystones, Balm and Shogi must be in `run/mods`. |
| `./gradlew.bat runWorldgenCheck -Pseed=1` | Check the generated terrain in a real world with the seed 1. |
| `./gradlew.bat runWorldgenCheck -Pseed=1 "-PworldgenCheckFilter=kingdomTickCost"` | Measure the mod tick with 20 kingdoms, one far battle for each four kingdoms, and one fake player in a capital. Read the p95 in `build/worldgen-check/1.txt`. |
| `./gradlew.bat runWorldgenCheck -Pseed=1 "-PworldgenCheckFilter=flightSpeed" -Pflights=1` | Measure the highest speed at which new land loads in time. One flight for each speed takes approximately 15 minutes. The default is 5 flights. Run it alone. |
| `./gradlew.bat calibrate -Pbattles=<folder>` | Make the hit chances of far battles from the attack logs in the folder. |
| `./gradlew.bat trainBrains -Plevel=2 -Pbrains=<folder>` | Train a brain level on an NVIDIA card. See "Soldier brains". |
| `./gradlew.bat judgeBrains -Pbrains=<folder> -Psetups=512` | Measure the brains of a folder in the Java arena. |

## The filter

The filter is the Fabric property `fabric-api.gametest.filter`. The build script sets it from `-PgameTestFilter`. The filter matches the test id. The id has the form `civilizations-gametest:<class_name>_<method_name>` in snake case. Use `*` as a wildcard.

Examples:

- `civilizations-gametest:behaviour*` runs `BehaviourGameTest`.
- `civilizations-gametest:builder_dispatch*` runs `BuilderDispatchGameTest`.
- `civilizations-gametest:*rises*` runs the tests with `rises` in the name.

A filter that matches no test makes the run fail with "found no tests". This also occurs if the filter matches only manual tests and `-PmanualGameTests` is absent.

## Automatic retries

Some game tests disturb each other in a full run. Thus, a failed test runs again in an empty area, up to three attempts in total. The run fails only if all the attempts of a test fail.

- The log shows `TESTRETRY` with the test and the error for each retry. A test that passes on a retry is not a failure. Do not investigate it as part of other work.
- If all attempts fail, read the error. The test is probably broken.
- The classes `RetryFailedTestsMixin`, `CountLastAttemptMixin` and `RetryTracking` do this.

## Manual tests

These tests check necessary behaviour, but they fail at random too frequently in a full run. They have `manualOnly = true` in `@GameTest`. A usual run skips them, with or without a filter. Do not investigate them as part of other work.

| Test | Run it after a change to |
|---|---|
| `CitizenBodiesGameTest.tradeUsesSurviveJobChange` | Traders and changes of jobs |
| `RailConstructionGameTest.retiredThroatBedIsRemoved` | The removal of old station tracks |
| `BehaviourGameTest.fleesFromZombie` | How citizens flee |
| `BehaviourGameTest.hurtSleeperStaysUpAndSleepsLater` | How citizens sleep |
| `ConversionGameTest.villagerOutsideRadiusStaysVanilla` | The conversion of villagers |

If a manual test fails, run it again two times. If it fails each time, the behaviour is probably broken. When the cause of the random failure is fixed, remove `manualOnly` and the line in this table.

## The world generation check

The game test world is flat, so a game test cannot check terrain. `runWorldgenCheck` starts a dedicated server with a normal world in `build/run/worldgenCheck/<seed>`. It deletes the old world first. The checks find their own sites, generate the chunks, and write `build/worldgen-check/<seed>.txt`. The Gradle task fails if a line starts with `FAIL`.

- The default seed is 1. Use the seeds 1, 2 and 3 for a change to the terrain.
- `-PworldgenCheckFilter=<regex>` selects checks by name. The regex must match the full name. Do not use `|` in it: `gradlew.bat` reads it as a pipe. Use character classes, for example `[sn][eto][tNFrV].*` for the settlement checks.
- Runs with different seeds can run at the same time. Compile first with `./gradlew.bat gametestClasses testClasses bakeStandIns`. Do not run more than four at the same time.
- Roads between settlements are off by default. To check them, add `-PsettlementRoads=true`, for example with the check `roadIsWalkable`.
- `bordersStayWhenTheMapMoves` checks that the territory borders stay on the map while the player moves it.
- Run `generationTime` alone. Other work on the computer changes its result.
- The data pack in `src/gametest/worldgen-check-datapack` adds two dimensions with the same seed as the overworld. `civilizations-gametest:natural` has no plan. `generationTime` generates the same chunks in it and in the overworld. `civilizations-gametest:pads` has only the test pads of `PadSites`.
- The author did not make all structures yet. The task `bakeStandIns` makes simple boxes for the missing ones, with the sizes in `docs/template-dimensions.md`. Only `runWorldgenCheck` uses them.
- To add a check, call `WorldgenCheck.register` with a name and a function.

| Run | Time |
|---|---|
| Three seeds at the same time, without `generationTime`: `"-PworldgenCheckFilter=(?!generationTime).*"` | approximately 2 minutes |
| Three seeds at the same time, only `roadIsWalkable` | approximately 60 seconds |
| One seed, only `generationTime` | approximately 80 seconds |

Result of `spawnIsNearAVillage` on 2026-12-19. The time is the start of the server with a new world, with four servers at the same time.

| Seed | Distance from the village centre | All starts |
|---|---|---|
| 1 | 122 blocks | 13 to 29 seconds |
| 2 | 109 blocks | |
| 3 | 121 blocks | |
| 4 | 121 blocks | |
| 5 | 102 blocks | |
| 6 | 113 blocks | |
| 7 | 109 blocks | |
| 8 | 100 blocks | |
| 9 | 93 blocks | |
| 10 | 112 blocks | |

## The chunk generation profiler

`compareChunkGeneration` measures the generation of the same chunks in two dedicated servers, one after the other. The first server has only Fabric API and the profiler. It has no mod and no owo-lib. The second server has the mod. The task fails if the mod is more than 10 percent slower, in wall time or in processor time.

```powershell
./gradlew compareChunkGeneration -Pseed=1 -PchunkProfileLanes=4
```

- A `strip` generates 1,250 chunks as fast as possible. A `flight` moves a fake player through new terrain and waits for the chunks around the player.
- `-PchunkProfileLanes` sets the number of strips. The number of flights is half of it. The default is 2. Use 3 or more for a decision, because a short run contains more one-time work.
- `-PchunkProfilePhases="warm up|flight"` selects phases by name. The regex must match the full name.
- `-PchunkProfileMods=lithium,ferritecore` adds jars from `run/mods` to the two servers.
- `-PchunkProfileLimit=1.05` changes the limit.
- The reports are in `build/chunk-profile/`. The report `<seed>-modded.txt` shows which methods of the mod use the processor and which methods wait. The `.jfr` file next to it opens in JDK Mission Control.
- Run it alone and close the game. The processor time changes by approximately 5 percent between runs. The wall time changes more, because it includes the disk.

Results on 2026-12-23, as the ratio of the time with the mod to the time without the mod:

| Run | Strip, wall | Strip, processor | Flight, wall | Flight, processor |
|---|---|---|---|---|
| Seed 2 | 0.81 | 0.98 | 0.66 | 1.01 |
| Seed 3 with Lithium and FerriteCore, before the last change of ADR 0056 | 0.52 | 1.11 | 0.76 | 1.10 |
| Seed 3 with Lithium and FerriteCore, after it | 0.90 | 1.10 | 0.99 | 1.05 |

Some wall times without the mod contain long disk waits. Thus a ratio far below 1 does not show that the mod makes the game faster.

The profiler is a separate small mod in `src/profiler`. It does not use classes of the mod, thus it also runs without the mod.

## The kingdom tick benchmark

The check `kingdomTickCost` (class `TickBenchCheck`) starts with 20 kingdoms. Each kingdom has the settlements of one cell. A fake player stands in the capital. The check runs 40 warm-up ticks and then measures 1,200 ticks. It records the mod time for each tick. The mod time is the time from the end of the level tick to the end of the server tick. The check passes when the 95th percentile is below 10 ms.

- The report line shows the kingdom count at the start and at the end. `KingdomActivation` founds one more kingdom each 100 ticks near a player, so the end count is higher than 20.
- The report shows the maximum tick too. The maximum is not part of the p95. See `docs/issues.md`.
- Run it alone. Other work on the computer changes the times.

## The battle load test

The checks `battleBodies80`, `120`, `160`, `200`, `240` and `300` put light soldier bodies in a field at the capital of a normal world with 20 kingdoms. `battleBlasts240` adds two blasts each second and 20 rays each tick. `battleCitizens240` uses the current citizen body for a comparison and does not fail. These citizens have no record in a village, thus a real citizen costs more. All hits, arrows, armour and shields are the normal ones of Minecraft. A script replaces each dead body in the next tick, so that the number stays constant.

Run one of them, for example:

`./gradlew.bat runWorldgenCheck -Pseed=1 "-PworldgenCheckFilter=battleBodies240"`

- These checks run only when the filter names them. The default filter does not start them.
- Each check has 200 ticks to settle, 200 warm-up ticks and 12,000 measured ticks. `-PbattleBenchTicks=1200` makes a short trial. A trial is not a result.
- The server runs the ticks without a pause between them. The sent bytes for each second are calculated for 20 ticks each second.
- The sent bytes are the packets before compression. The real network load is lower.
- The report has the time for movement, thinking, hits, arrows and blasts, the total tick, the arrows, the sent bytes and the memory. The check fails when a limit of the master plan (section 8.4) is not met.
- `battleBodies0` is the control. It has no soldiers and shows the cost of the world alone.
- The report lists each tick above 50 ms with the part of the soldiers, the blasts and the garbage collector. The check fails when the battle part is above 100 ms more than one time. In the first 200 ticks it uses the full tick.
- The other citizens near the field cannot be hurt, so that their number stays constant.
- `build/battle-bench/<name>.csv` has one line for each attack.
- If the server stops too early, the report says `not complete`.
- Run it alone. Other work on the computer changes the times.

The client part is manual. See `docs/to-be-tested.md`.

## The vehicle fire test

The check `vehicleFire` (class `VehicleFireCheck`) puts 30 battle tanks around a capital. They fire at the town for 1,200 ticks. The check measures the total tick for 1,200 ticks before the shots, with the shots, and after them. It passes when the p95 with the shots is at most 5 ms above the lower of the other two values. It runs only when the filter names it. Run it alone.

`./gradlew.bat runWorldgenCheck -Pseed=1 "-PworldgenCheckFilter=vehicleFire"`

## Near battles against far battles

The checks `pairs.*` (class `BattlePairsCheck`) fight the same battle in the two ways: near, with bodies and the real soldier AI, and far, with numbers only. Each check has 100 near battles and 1,000 far battles on open ground. `-PbattlePairs=5` makes a short trial. A trial is not a result.

`./gradlew.bat runWorldgenCheck -Pseed=1 "-PworldgenCheckFilter=pairs.*"`

- These checks run only when the filter names them. Run them before each merge that changes combat.
- The permitted difference is 15 points for wins, 15 points for soldiers that are alive, 25 % for the duration and 20 % for the ammunition.
- The near battle is the truth. If a pair is out of the limits, change the calibration and not the AI.
- `build/battle-pairs/<name>.csv` has one line for each attack of a near battle. `./gradlew.bat calibrate -Pbattles=build/battle-pairs` makes the hit chances from it.
- In the game, `/civ debug battle record` starts and stops the same recorder. The file is in the folder `battle-logs` of the server.

The checks `fleets.*` (class `FleetPairsCheck`) do the same for ships: sailing warships and destroyers, one against one and in small fleets. The near fleets hold their position in a basin with a depth of 8 blocks. The limits are the same, with the health of the ships in place of the soldiers that are alive.

`./gradlew.bat runWorldgenCheck -Pseed=1 "-PworldgenCheckFilter=fleets.*"`

## Soldier brains

ADR 0089 tells why the brains are trained this way. `docs/brain-report.md` has the results.

1. **Train.** `trainBrains` needs CUDA and Visual Studio. Options: `-Plevel` (1 to 4), `-Pmethod` (`genetic` or `climb`; use `climb` for levels 2 to 4 and start `build/brains/trainer.exe` directly for its other options, see `docs/brain-report.md`), `-Pkind` (`close`, `shooter` or `both`), `-Pgenerations`, `-Pseed`, `-Presume=yes` (continue from the weights in the folder) and `-Pbrains=<folder>`. Level N needs the weights of level N-1 in the same folder. Without `-Pbrains`, the task writes into the resources of the mod.
2. **Measure in the arena.** `judgeBrains` compares each level with the rules and with the level below. `showBrainActions` shows which actions a level selects.
3. **Measure in Minecraft.** The checks `brains.*` (class `BattlePairsCheck`) fight 10 against 10 on open ground. They change the sides after each battle.

`./gradlew.bat runWorldgenCheck -Pseed=1 "-PworldgenCheckFilter=brains[.].*2v.*" -PbattlePairs=100`

| Check | Battle |
|---|---|
| `brains.<unit><level>vRules` | A level against the rules. Level 0 is the rules. |
| `brains.<unit><level>v<level below>` | A level against the level below. |
| `brains.<unit>AgainstTheOther<level>` | A level against the rules of the other unit. |

Read the lines that start with `BRAINS`. The check uses the weights in the resources of the mod.

## Rule

1. During a task, run `./gradlew.bat build` and the filtered game tests for the areas that you touched.
2. At the end of a queue, run the full game test suite once. Run it before the last commit of the queue.
3. A test that changes the world clock needs its own test environment. See ADR 0009.
4. A test that needs entities to move must force the chunks of its floor. Use `TestVillages.floor`.  Use `ForcedChunks.force` for any other forcing. Never unforce a chunk in a test. The structures of neighbour tests share chunks, and the runner unforces all chunks at the end of each batch. A test that unforces a shared chunk can make a neighbour test wait for its chunks without end. `TestVillages.floor` also clears the space above the floor, because blocks of other tests can stay in the world.
5. If a full run does not end, search the log for `TESTWAIT`. It shows the chunk status of each test that waits for its chunks.

## Timings

Before ADR 0013, the server needed up to 100 seconds to write the world when it stopped. Two mixins in the `gametest` source set now discard the world writes. See ADR 0013. Shutdown takes 2 to 3 seconds. The tests themselves need 3 to 30 seconds. Times change when other Gradle or game-test runs use the disk at the same time.

| Run | Before | After |
|---|---|---|
| `build` with no change | 4 to 7 seconds | 4 to 7 seconds |
| Full `runGameTest` | 3 to 4.5 minutes | 40 to 80 seconds (165 tests, 2 full runs on 2026-12-13) |
| Filtered `runGameTest` (6 tests) | 1 to 1.7 minutes (one run: 25 seconds) | about 20 seconds |
