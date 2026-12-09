# 0001 Data fix type of the saved state

## Context

Minecraft 26.2 saves mod data with `SavedDataType`. The type has a `DataFixTypes` value. The game calls `DataFixTypes.update` on every file that it loads. The value `null` is not safe. The load throws a `NullPointerException`. The game catches it, logs it and treats the file as missing. The mod would then start with an empty state and overwrite the real save.

The mod has no data fixer of its own. No vanilla `DataFixTypes` value describes the civilizations state.

## Decision

Use `DataFixTypes.SAVED_DATA_COMMAND_STORAGE`. It is the vanilla type for free-form data from datapacks and commands. The vanilla fixers do not change a tag that has the civilizations layout.

The mod keeps its own schema version in `CivWorldState.schemaVersion`. The mod codec checks that version. Mod upgrades use that version, not the game data fixer.

`CivSavedData.load` also refuses to start when `state.dat` exists but cannot be decoded. It throws an `IllegalStateException` and leaves the file unchanged.

## Consequences

- A game upgrade could add a vanilla fixer for command storage. The fixer might change the civilizations tag. Check the fixers for this type at each Minecraft upgrade.
- A damaged save stops the server with a clear error. The player must fix or move the file. The mod never replaces the file with an empty state.
