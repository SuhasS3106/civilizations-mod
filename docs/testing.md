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
4. A test that needs entities to move must force the chunks of its floor. Use `TestVillages.floor`. It also clears the space above the floor, because blocks of other tests can stay in the world.

## Timings

The server needs about 100 seconds to save the world when it stops. This time is the same for a filtered run and for a full run. The cause is slow region file writes on this machine. The tests themselves need 3 to 30 seconds.

| Run | Time |
|---|---|
| `build` with no change | 4 to 7 seconds |
| Full `runGameTest` | 3 to 4.5 minutes |
| Filtered `runGameTest` (6 tests) | 1 to 1.7 minutes |
