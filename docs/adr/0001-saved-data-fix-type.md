# 0001 Data fix type of the saved state

## Context

Minecraft 26.2 saves mod data with `SavedDataType`. The type has a `DataFixTypes` value. The game calls `DataFixTypes.update` on every file that it loads. The value `null` is not safe. The load throws a `NullPointerException`. The game catches it, logs it and treats the file as missing. The mod would then start with an empty state and overwrite the real save.

The mod has no data fixer of its own. No vanilla `DataFixTypes` value describes the civilizations state.

## Decision

Use `DataFixTypes.SAVED_DATA_COMMAND_STORAGE`. It is the vanilla type for free-form data from datapacks and commands. The vanilla fixers do not change a tag that has the civilizations layout.

The mod keeps its own schema version in `CivWorldState.schemaVersion`. The mod codec checks that version. Mod upgrades use that version, not the game data fixer.

`CivSavedData.load` also refuses to start when `state.dat` exists but cannot be decoded. It throws an `IllegalStateException` and leaves the file unchanged.

The game accepts a partial decode result. A bad list element is then dropped, and a bad optional field becomes its default. The next save would write the damaged state over the file. For this reason the save codec is strict. Any decode error, even one that has a partial value, gives a plain error. The game then treats the file as unreadable, and the rule above applies.

Every new top-level saved field is optional, with a fresh default object. A fresh default object is a new instance, not a shared one. An old save then loads without the new field. The `clock` field follows this rule. When `clock` is missing, the mod starts a new clock that continues from `state.lastTick`.

## Consequences

- A game upgrade could add a vanilla fixer for command storage. The fixer might change the civilizations tag. Check the fixers for this type at each Minecraft upgrade.
- A save with one bad value stops the server. The player must fix or move the file. The mod does not repair it.
- Plans 3 to 5 must add each new top-level saved field as optional, with a fresh default object.
- A damaged save stops the server with a clear error. The player must fix or move the file. The mod never replaces the file with an empty state.
- `SavedDataStorage.getDataFile` is private in Minecraft 26.2. `CivSavedData.load` builds the path by hand only to find a file that exists but did not load.
