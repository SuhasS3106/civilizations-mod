# Testing

## Commands

| Command | Use |
|---|---|
| `./gradlew.bat build` | Compile, run unit tests, run Checkstyle. Gradle skips the tasks that are up to date. |
| `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:behaviour*"` | Run only the game tests that match the filter. |
| `./gradlew.bat runGameTest` | Run all game tests, but not the manual tests. |
| `./gradlew.bat runGameTest -PmanualGameTests "-PgameTestFilter=civilizations-gametest:guard*"` | Run the game tests that match the filter, with the manual tests. |
| `./gradlew.bat runWorldgenCheck -Pseed=1` | Check the generated terrain in a real world with the seed 1. |
| `./gradlew.bat runWorldgenCheck -Pseed=1 "-PworldgenCheckFilter=kingdomTickCost"` | Measure the mod tick with 20 kingdoms and one fake player in a capital. Read the p95 in `build/worldgen-check/1.txt`. |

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
| `GuardGameTest.fullArmourStopsMostOfAnAxe` | The damage of citizens |
| `GuardGameTest.fullArmourStopsMostOfASword` | The damage of guards |
| `GuardGameTest.armourUnderAnElytraStopsAPartOfAnAxe` | The damage of citizens |
| `GuardGameTest.guardKillsAZombie` | The targets and attacks of guards |
| `GuardGameTest.hostilePlayerIsAttacked` | The targets and attacks of guards |
| `GuardGameTest.neutralPlayerIsNot` | The targets and attacks of guards |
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
