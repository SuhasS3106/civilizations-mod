# 0012. Game tests discard world writes

## Context

The game-test server needs a long time to stop. Some stops took 100 seconds or more. The server thread waits for the region file writers (`IOWorker`) to write all pending chunks. The game tests do not use the saved world. The build script deletes the world before each run.

## Decision

The `gametest` source set has a mixin config, `civilizations-gametest.mixins.json`. It has two mixins:

- `SkipWorldSaveMixin` cancels `ChunkMap.saveAllChunks`.
- `DiscardPendingWritesMixin` clears the pending writes of `IOWorker` when the worker closes.

The mixins are in the `gametest` source set only. The mod jar and normal play do not contain them.

## Consequences

- Server shutdown in a game-test run takes 2 to 3 seconds.
- A game-test run never keeps chunk data. A test must not read a world that a previous run saved.
- A failed test still fails the task. The mixins do not touch test results.
