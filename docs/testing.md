# Testing

## Commands

| Command | Use |
|---|---|
| `./gradlew.bat build` | Compile, run unit tests, run Checkstyle. Gradle skips the tasks that are up to date. |
| `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:behaviour*"` | Run only the game tests that match the filter. |
| `./gradlew.bat runGameTest` | Run all game tests. |

## The filter

The filter is the Fabric property `fabric-api.gametest.filter`. The build script sets it from `-PgameTestFilter`. The filter matches the test id. The id has the form `civilizations-gametest:<class_name>_<method_name>` in snake case. Use `*` as a wildcard.

Examples:

- `civilizations-gametest:behaviour*` runs `BehaviourGameTest`.
- `civilizations-gametest:builder_dispatch*` runs `BuilderDispatchGameTest`.
- `civilizations-gametest:*flees*` runs one test.

A filter that matches no test makes the run fail with "found no tests".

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
